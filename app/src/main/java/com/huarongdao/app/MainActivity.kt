package com.huarongdao.app

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.huarongdao.app.model.LevelCatalog
import com.huarongdao.app.ui.DataCenterTab
import com.huarongdao.app.ui.GameViewModel
import com.huarongdao.app.ui.Screen
import com.huarongdao.app.ui.components.ConfirmDialog
import com.huarongdao.app.ui.components.ImportCodeDialog
import com.huarongdao.app.ui.components.ImportPreviewDialog
import com.huarongdao.app.ui.components.RulesDialog
import com.huarongdao.app.ui.components.SettingsDialog
import com.huarongdao.app.ui.components.VictoryDialog
import com.huarongdao.app.ui.screens.DataCenterScreen
import com.huarongdao.app.ui.screens.GameScreen
import com.huarongdao.app.ui.screens.LevelSelectScreen
import com.huarongdao.app.ui.theme.HuarongDaoTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private class CreateBackupDocumentContract : ActivityResultContract<String, Uri?>() {
    override fun createIntent(context: Context, input: String): Intent {
        return Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_TITLE, input)
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
        return if (resultCode == Activity.RESULT_OK) intent?.data else null
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: GameViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> viewModel.onAppResumed()
                        Lifecycle.Event.ON_PAUSE -> viewModel.onAppPaused()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            val createBackupLauncher = rememberLauncherForActivityResult(
                contract = CreateBackupDocumentContract()
            ) { uri ->
                if (uri != null) {
                    viewModel.exportBackupToUri(uri)
                }
            }

            val openBackupLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    viewModel.importBackupFromUri(uri)
                }
            }

            var showRulesDialog by remember { mutableStateOf(false) }
            var showSettingsDialog by remember { mutableStateOf(false) }
            var showResetProgressConfirm by remember { mutableStateOf(false) }
            var showRestartLevelConfirm by remember { mutableStateOf(false) }
            var showImportCodeDialog by remember { mutableStateOf(false) }

            BackHandler(
                enabled = showRulesDialog || showSettingsDialog ||
                    showResetProgressConfirm || showRestartLevelConfirm ||
                    showImportCodeDialog || uiState.pendingImportPreview != null ||
                    uiState.screen == Screen.GAME || uiState.screen == Screen.DATA_CENTER
            ) {
                when {
                    uiState.pendingImportPreview != null -> viewModel.dismissImportPreview()
                    showImportCodeDialog -> showImportCodeDialog = false
                    showResetProgressConfirm -> showResetProgressConfirm = false
                    showRestartLevelConfirm -> showRestartLevelConfirm = false
                    showRulesDialog -> showRulesDialog = false
                    showSettingsDialog -> showSettingsDialog = false
                    uiState.screen == Screen.DATA_CENTER -> viewModel.navigateToLevelSelect()
                    uiState.screen == Screen.GAME -> viewModel.navigateToLevelSelect()
                }
            }

            HuarongDaoTheme(themeMode = uiState.settings.themeMode) {
                when (uiState.screen) {
                    Screen.LEVEL_SELECT -> {
                        LevelSelectScreen(
                            selectedTier = uiState.selectedTier,
                            progressMap = uiState.progressMap,
                            savedSession = uiState.savedSession,
                            onSelectTier = viewModel::selectTier,
                            onOpenLevel = { levelId, resume -> viewModel.openLevel(levelId, resume) },
                            onOpenRules = { showRulesDialog = true },
                            onOpenDataCenter = { viewModel.openDataCenter(DataCenterTab.RECORDS) },
                            onOpenSettings = { showSettingsDialog = true }
                        )
                    }

                    Screen.DATA_CENTER -> {
                        DataCenterScreen(
                            state = uiState,
                            onBack = viewModel::navigateToLevelSelect,
                            onSelectTab = viewModel::selectDataCenterTab,
                            onExportFile = {
                                val stamp = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
                                    .format(Date())
                                createBackupLauncher.launch("huarongdao_backup_$stamp.json")
                            },
                            onImportFile = {
                                openBackupLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                            },
                            onUnbindAutoSync = viewModel::unbindAutoSync,
                            onCopyTransferCode = {
                                val code = viewModel.createTransferCode()
                                val clipboard = getSystemService(ClipboardManager::class.java)
                                clipboard?.setPrimaryClip(
                                    ClipData.newPlainText("华容道存档码", code)
                                )
                            },
                            onOpenImportCodeDialog = { showImportCodeDialog = true },
                            onDismissStatus = viewModel::clearStatusMessage
                        )
                    }

                    Screen.GAME -> {
                        GameScreen(
                            state = uiState,
                            onBack = viewModel::navigateToLevelSelect,
                            onPrevLevel = {
                                if (uiState.currentLevel.id > 1) {
                                    viewModel.openLevel(uiState.currentLevel.id - 1, resumeSaved = false)
                                }
                            },
                            onNextLevel = {
                                if (uiState.currentLevel.id < LevelCatalog.levels.size) {
                                    viewModel.openLevel(uiState.currentLevel.id + 1, resumeSaved = false)
                                }
                            },
                            onToggleSound = viewModel::toggleSound,
                            onStepMove = viewModel::commitCellStep,
                            onPieceTap = viewModel::onPieceTapped,
                            onTargetCellTap = viewModel::onTargetCellTapped,
                            onClearSelection = viewModel::clearSelection,
                            onUndo = viewModel::undo,
                            onRequestRestart = {
                                if (uiState.moves >= 5 && !uiState.isWon) {
                                    showRestartLevelConfirm = true
                                } else {
                                    viewModel.restartLevel()
                                }
                            },
                            onRequestHint = viewModel::requestHint,
                            onApplyHintStep = viewModel::applyHintStep,
                            onToggleAutoSolve = viewModel::toggleAutoSolve
                        )
                    }
                }

                if (uiState.isWon && uiState.screen == Screen.GAME) {
                    val hasNext = uiState.currentLevel.id < LevelCatalog.levels.size
                    VictoryDialog(
                        level = uiState.currentLevel,
                        moves = uiState.moves,
                        elapsedSeconds = uiState.elapsedSeconds,
                        stars = uiState.earnedStars,
                        isNewBest = uiState.isNewBest,
                        usedAutoSolve = uiState.usedAutoSolve,
                        hasNextLevel = hasNext,
                        onReplay = viewModel::restartLevel,
                        onBackToLevels = viewModel::navigateToLevelSelect,
                        onNextLevel = {
                            if (hasNext) {
                                viewModel.openLevel(uiState.currentLevel.id + 1, resumeSaved = false)
                            }
                        }
                    )
                }

                if (showRulesDialog) {
                    RulesDialog(onDismiss = { showRulesDialog = false })
                }

                if (showSettingsDialog) {
                    SettingsDialog(
                        settings = uiState.settings,
                        onUpdateSettings = viewModel::updateSettings,
                        onOpenBackupCenter = {
                            showSettingsDialog = false
                            viewModel.openDataCenter(DataCenterTab.BACKUP)
                        },
                        onRequestResetProgress = { showResetProgressConfirm = true },
                        onDismiss = { showSettingsDialog = false }
                    )
                }

                if (showImportCodeDialog) {
                    ImportCodeDialog(
                        onPasteFromClipboard = {
                            val clipboard = getSystemService(ClipboardManager::class.java)
                            val clip = clipboard?.primaryClip
                            if (clip != null && clip.itemCount > 0) {
                                clip.getItemAt(0).coerceToText(this@MainActivity)?.toString().orEmpty()
                            } else {
                                ""
                            }
                        },
                        onValidateAndPreview = viewModel::parseTransferCodeForImport,
                        onDismiss = { showImportCodeDialog = false }
                    )
                }

                val pendingPreview = uiState.pendingImportPreview
                if (pendingPreview != null) {
                    ImportPreviewDialog(
                        preview = pendingPreview,
                        onConfirm = viewModel::confirmImport,
                        onDismiss = viewModel::dismissImportPreview
                    )
                }

                if (showRestartLevelConfirm) {
                    ConfirmDialog(
                        title = "重置本关？",
                        message = "当前已走 ${uiState.moves} 步，重置后将恢复初始阵型并重新计时。",
                        confirmText = "确认重置",
                        isDestructive = true,
                        onConfirm = {
                            showRestartLevelConfirm = false
                            viewModel.restartLevel()
                        },
                        onDismiss = { showRestartLevelConfirm = false }
                    )
                }

                if (showResetProgressConfirm) {
                    ConfirmDialog(
                        title = "清除全部纪录？",
                        message = "将清空所有关卡的最佳步数、星级评定、对局战绩和未完棋局存档，且不可恢复。",
                        confirmText = "确认清除",
                        isDestructive = true,
                        onConfirm = {
                            showResetProgressConfirm = false
                            showSettingsDialog = false
                            viewModel.clearAllProgress()
                        },
                        onDismiss = { showResetProgressConfirm = false }
                    )
                }
            }
        }
    }
}
