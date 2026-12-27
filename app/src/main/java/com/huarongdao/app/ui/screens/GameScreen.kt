package com.huarongdao.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huarongdao.app.model.GridPos
import com.huarongdao.app.model.LevelCatalog
import com.huarongdao.app.ui.GameUiState
import com.huarongdao.app.ui.components.HuarongBoard
import com.huarongdao.app.ui.components.formatDuration
import com.huarongdao.app.ui.theme.LocalHuarongPalette

@Composable
fun GameScreen(
    state: GameUiState,
    onBack: () -> Unit,
    onPrevLevel: () -> Unit,
    onNextLevel: () -> Unit,
    onToggleSound: () -> Unit,
    onStepMove: (pieceId: String, from: GridPos, to: GridPos) -> Unit,
    onPieceTap: (pieceId: String) -> Unit,
    onTargetCellTap: (GridPos) -> Unit,
    onClearSelection: () -> Unit,
    onUndo: () -> Unit,
    onRequestRestart: () -> Unit,
    onRequestHint: () -> Unit,
    onApplyHintStep: () -> Unit,
    onToggleAutoSolve: () -> Unit
) {
    val palette = LocalHuarongPalette.current
    val level = state.currentLevel
    val progress = state.progressMap[level.id]
    val (tierBg, tierFg) = palette.tierColors(level.tier)
    val totalLevels = LevelCatalog.levels.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        // 1. Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.cardSurface)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回选关",
                    tint = palette.inkPrimary
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "第${level.id}关 · ${level.name}",
                        color = palette.inkPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Serif,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(tierBg)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = level.tier.title,
                            color = tierFg,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = level.description,
                    color = palette.inkSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onPrevLevel,
                enabled = level.id > 1,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "上一关",
                    tint = if (level.id > 1) palette.inkPrimary else palette.inkSecondary.copy(alpha = 0.3f)
                )
            }

            IconButton(
                onClick = onNextLevel,
                enabled = level.id < totalLevels,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "下一关",
                    tint = if (level.id < totalLevels) palette.inkPrimary else palette.inkSecondary.copy(alpha = 0.3f)
                )
            }

            IconButton(
                onClick = onToggleSound,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(palette.cardSurface)
            ) {
                Icon(
                    imageVector = if (state.settings.soundEnabled) {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    },
                    contentDescription = "音效开关",
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2. 4-Column Stat Strip
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatColumn(
                    label = "当前步数",
                    value = "${state.moves}",
                    highlight = true
                )
                StatDivider()
                StatColumn(
                    label = "最少步数",
                    value = "${level.optimalSteps}"
                )
                StatDivider()
                StatColumn(
                    label = "最佳纪录",
                    value = progress?.bestMoves?.let { "${it}步" } ?: "--"
                )
                StatDivider()
                StatColumn(
                    label = "用时",
                    value = formatDuration(state.elapsedSeconds)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 3. Contextual Hint / Auto-solve Banner
        val showBanner = state.isSolvingHint || state.isAutoSolving ||
            state.hintMove != null || state.hintError != null
        AnimatedVisibility(
            visible = showBanner,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.cardSurfaceAlt,
                border = BorderStroke(1.dp, palette.accentGold.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.isSolvingHint) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = palette.accentCrimson
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "正在推算最优走法...",
                            color = palette.inkPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    } else if (state.hintError != null) {
                        Text(
                            text = state.hintError,
                            color = palette.accentCrimson,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    } else if (state.isAutoSolving) {
                        Text(
                            text = "演示中：移动【${state.hintPieceLabel ?: "棋子"}】${state.hintDirectionText ?: ""} · 剩余 ${state.hintRemainingSteps ?: 0} 步",
                            color = palette.inkPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    } else if (state.hintMove != null) {
                        Text(
                            text = "提示：移动【${state.hintPieceLabel ?: "棋子"}】${state.hintDirectionText ?: ""} · 距通关还需 ${state.hintRemainingSteps ?: 0} 步",
                            color = palette.inkPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = onApplyHintStep,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = palette.accentCrimson,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text("代走一步", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 4. Main Interactive 4x5 Huarong Board
        HuarongBoard(
            levelId = level.id,
            boardVersion = state.boardVersion,
            pieces = state.pieces,
            selectedPieceId = state.selectedPieceId,
            hintMove = state.hintMove,
            hintPieceId = state.hintPieceId,
            isWon = state.isWon,
            isAutoSolving = state.isAutoSolving,
            hapticsEnabled = state.settings.hapticsEnabled,
            onStepMove = onStepMove,
            onPieceTap = onPieceTap,
            onTargetCellTap = onTargetCellTap,
            onClearSelection = onClearSelection,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // 5. Bottom 4-Button Action Dock
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DockActionButton(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    label = "悔棋",
                    enabled = state.canUndo,
                    onClick = onUndo,
                    modifier = Modifier.weight(1f)
                )
                DockActionButton(
                    icon = Icons.Rounded.Refresh,
                    label = "重置",
                    enabled = !state.isAutoSolving,
                    onClick = onRequestRestart,
                    modifier = Modifier.weight(1f)
                )
                DockActionButton(
                    icon = Icons.Rounded.Lightbulb,
                    label = "提示",
                    enabled = !state.isWon && !state.isAutoSolving && !state.isSolvingHint,
                    highlighted = state.hintMove != null,
                    onClick = onRequestHint,
                    modifier = Modifier.weight(1f)
                )
                DockActionButton(
                    icon = if (state.isAutoSolving) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    label = if (state.isAutoSolving) "停止" else "演示",
                    enabled = !state.isWon,
                    highlighted = state.isAutoSolving,
                    isAccent = state.isAutoSolving,
                    onClick = onToggleAutoSolve,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatColumn(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    val palette = LocalHuarongPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = palette.inkSecondary,
            fontSize = 11.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = if (highlight) palette.accentCrimson else palette.inkPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun StatDivider() {
    val palette = LocalHuarongPalette.current
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(28.dp)
            .background(palette.cardBorder.copy(alpha = 0.7f))
    )
}

@Composable
private fun DockActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    highlighted: Boolean = false,
    isAccent: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHuarongPalette.current
    val bgColor = when {
        isAccent -> palette.accentCrimson
        highlighted -> palette.accentGold.copy(alpha = 0.22f)
        else -> palette.cardSurfaceAlt
    }
    val contentColor = when {
        isAccent -> Color.White
        highlighted -> palette.accentCrimson
        else -> palette.inkPrimary
    }

    Column(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.40f)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(
                width = 1.dp,
                color = if (highlighted) palette.accentGold else palette.cardBorder.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
