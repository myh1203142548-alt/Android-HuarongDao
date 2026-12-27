package com.huarongdao.app.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.huarongdao.app.audio.SoundEngine
import com.huarongdao.app.data.BackupCodec
import com.huarongdao.app.data.BackupDecodeResult
import com.huarongdao.app.data.GameStorage
import com.huarongdao.app.engine.BoardEngine
import com.huarongdao.app.engine.HuarongSolver
import com.huarongdao.app.model.AppSettings
import com.huarongdao.app.model.BattleRecord
import com.huarongdao.app.model.DifficultyTier
import com.huarongdao.app.model.Direction
import com.huarongdao.app.model.GameBackupData
import com.huarongdao.app.model.GridPos
import com.huarongdao.app.model.ImportMode
import com.huarongdao.app.model.LevelCatalog
import com.huarongdao.app.model.LevelDefinition
import com.huarongdao.app.model.LevelProgress
import com.huarongdao.app.model.MoveStep
import com.huarongdao.app.model.Piece
import com.huarongdao.app.model.PlayerStats
import com.huarongdao.app.model.SavedSession
import com.huarongdao.app.model.ThemeMode
import com.huarongdao.app.model.TurnRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Screen {
    LEVEL_SELECT,
    GAME,
    DATA_CENTER
}

enum class DataCenterTab(val title: String) {
    RECORDS("对局战绩"),
    BACKUP("备份迁移")
}

data class PendingImportPreview(
    val data: GameBackupData,
    val exportedAtEpochMs: Long,
    val sourceLabel: String
)

data class GameUiState(
    val screen: Screen = Screen.LEVEL_SELECT,
    val dataCenterTab: DataCenterTab = DataCenterTab.RECORDS,
    val selectedTier: DifficultyTier? = null,
    val currentLevel: LevelDefinition = LevelCatalog.levels.first(),
    val pieces: List<Piece> = LevelCatalog.levels.first().pieces,
    val history: List<TurnRecord> = emptyList(),
    val lastMovedPieceId: String? = null,
    val selectedPieceId: String? = null,
    val elapsedSeconds: Int = 0,
    val hintMove: MoveStep? = null,
    val hintPieceId: String? = null,
    val hintPieceLabel: String? = null,
    val hintDirectionText: String? = null,
    val hintRemainingSteps: Int? = null,
    val hintError: String? = null,
    val isSolvingHint: Boolean = false,
    val isAutoSolving: Boolean = false,
    val usedAutoSolve: Boolean = false,
    val isWon: Boolean = false,
    val isNewBest: Boolean = false,
    val earnedStars: Int = 0,
    val boardVersion: Int = 0,
    val progressMap: Map<Int, LevelProgress> = emptyMap(),
    val battleHistory: List<BattleRecord> = emptyList(),
    val playerStats: PlayerStats = PlayerStats(),
    val settings: AppSettings = AppSettings(),
    val savedSession: SavedSession? = null,
    val lastBackupEpochMs: Long = 0L,
    val autoSyncUri: String? = null,
    val autoSyncFileName: String? = null,
    val pendingImportPreview: PendingImportPreview? = null,
    val statusMessage: String? = null
) {
    val moves: Int get() = history.size
    val canUndo: Boolean get() = history.isNotEmpty() && !isWon && !isAutoSolving
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = GameStorage(application)
    private val soundEngine = SoundEngine()
    private val initialBinding = storage.loadAutoSyncBinding()

    private val _uiState = MutableStateFlow(
        GameUiState(
            progressMap = storage.loadProgress(),
            battleHistory = storage.loadBattleHistory(),
            playerStats = storage.loadPlayerStats(),
            settings = storage.loadSettings(),
            savedSession = storage.loadSavedSession(),
            lastBackupEpochMs = storage.loadLastBackupEpochMs(),
            autoSyncUri = initialBinding.first,
            autoSyncFileName = initialBinding.second
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var solverJob: Job? = null
    private var isAppResumed: Boolean = true

    init {
        startTimerLoop()
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val state = _uiState.value
                if (isAppResumed && state.screen == Screen.GAME && !state.isWon) {
                    _uiState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
                }
            }
        }
    }

    fun onAppResumed() {
        isAppResumed = true
    }

    fun onAppPaused() {
        isAppResumed = false
        val state = _uiState.value
        if (state.screen == Screen.GAME && !state.isWon && state.moves > 0) {
            persistCurrentSession(state)
        }
    }

    fun selectTier(tier: DifficultyTier?) {
        _uiState.update { it.copy(selectedTier = tier) }
    }

    fun openDataCenter(tab: DataCenterTab = DataCenterTab.RECORDS) {
        stopSolverJobs()
        val state = _uiState.value
        if (state.screen == Screen.GAME && !state.isWon && state.moves > 0) {
            persistCurrentSession(state)
        }
        _uiState.update {
            it.copy(
                screen = Screen.DATA_CENTER,
                dataCenterTab = tab,
                selectedPieceId = null,
                isAutoSolving = false,
                isSolvingHint = false
            )
        }
    }

    fun selectDataCenterTab(tab: DataCenterTab) {
        _uiState.update { it.copy(dataCenterTab = tab) }
    }

    fun navigateToLevelSelect() {
        stopSolverJobs()
        val state = _uiState.value
        if (state.screen == Screen.GAME && !state.isWon && state.moves > 0) {
            persistCurrentSession(state)
        }
        _uiState.update {
            it.copy(
                screen = Screen.LEVEL_SELECT,
                selectedPieceId = null,
                hintMove = null,
                hintPieceId = null,
                hintPieceLabel = null,
                hintDirectionText = null,
                hintRemainingSteps = null,
                hintError = null,
                isAutoSolving = false,
                isSolvingHint = false
            )
        }
    }

    fun openLevel(levelId: Int, resumeSaved: Boolean = false) {
        stopSolverJobs()
        val level = LevelCatalog.getById(levelId)
        val saved = _uiState.value.savedSession
        if (resumeSaved && saved != null && saved.levelId == levelId && BoardEngine.validateLayout(saved.pieces)) {
            _uiState.update {
                it.copy(
                    screen = Screen.GAME,
                    currentLevel = level,
                    pieces = saved.pieces,
                    history = saved.history,
                    lastMovedPieceId = saved.lastMovedPieceId,
                    selectedPieceId = null,
                    elapsedSeconds = saved.elapsedSeconds,
                    hintMove = null,
                    hintPieceId = null,
                    hintPieceLabel = null,
                    hintDirectionText = null,
                    hintRemainingSteps = null,
                    hintError = null,
                    isSolvingHint = false,
                    isAutoSolving = false,
                    usedAutoSolve = saved.usedAutoSolve,
                    isWon = false,
                    isNewBest = false,
                    earnedStars = 0,
                    boardVersion = it.boardVersion + 1
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    screen = Screen.GAME,
                    currentLevel = level,
                    pieces = level.pieces,
                    history = emptyList(),
                    lastMovedPieceId = null,
                    selectedPieceId = null,
                    elapsedSeconds = 0,
                    hintMove = null,
                    hintPieceId = null,
                    hintPieceLabel = null,
                    hintDirectionText = null,
                    hintRemainingSteps = null,
                    hintError = null,
                    isSolvingHint = false,
                    isAutoSolving = false,
                    usedAutoSolve = false,
                    isWon = false,
                    isNewBest = false,
                    earnedStars = 0,
                    boardVersion = it.boardVersion + 1
                )
            }
        }
    }

    fun restartLevel() {
        stopSolverJobs()
        val state = _uiState.value
        val clearedSession = if (state.savedSession?.levelId == state.currentLevel.id) null else state.savedSession
        if (clearedSession == null && state.savedSession != null) {
            storage.saveSavedSession(null)
        }
        _uiState.update {
            it.copy(
                pieces = it.currentLevel.pieces,
                history = emptyList(),
                lastMovedPieceId = null,
                selectedPieceId = null,
                elapsedSeconds = 0,
                hintMove = null,
                hintPieceId = null,
                hintPieceLabel = null,
                hintDirectionText = null,
                hintRemainingSteps = null,
                hintError = null,
                isSolvingHint = false,
                isAutoSolving = false,
                usedAutoSolve = false,
                isWon = false,
                isNewBest = false,
                earnedStars = 0,
                boardVersion = it.boardVersion + 1,
                savedSession = clearedSession
            )
        }
    }

    fun commitCellStep(pieceId: String, from: GridPos, to: GridPos) {
        val state = _uiState.value
        if (state.isWon || state.isAutoSolving) return
        applyMoveInternal(pieceId = pieceId, from = from, to = to, bumpBoardVersion = false)
    }

    fun onPieceTapped(pieceId: String) {
        val state = _uiState.value
        if (state.isWon || state.isAutoSolving) return
        val piece = state.pieces.find { it.id == pieceId } ?: return
        val validDirs = Direction.entries.filter { BoardEngine.canMoveOneCell(state.pieces, pieceId, it) }

        when {
            validDirs.size == 1 -> {
                val dir = validDirs.first()
                val target = GridPos(piece.col + dir.dCol, piece.row + dir.dRow)
                applyMoveInternal(pieceId = pieceId, from = piece.pos, to = target, bumpBoardVersion = true)
            }
            validDirs.size > 1 -> {
                _uiState.update {
                    it.copy(
                        selectedPieceId = if (it.selectedPieceId == pieceId) null else pieceId,
                        hintError = null
                    )
                }
            }
            else -> {
                _uiState.update { it.copy(selectedPieceId = null) }
            }
        }
    }

    fun onTargetCellTapped(cell: GridPos) {
        val state = _uiState.value
        if (state.isWon || state.isAutoSolving) return
        val selectedId = state.selectedPieceId ?: return
        val piece = state.pieces.find { it.id == selectedId } ?: return

        val matchedDir = Direction.entries.firstOrNull { dir ->
            if (!BoardEngine.canMoveOneCell(state.pieces, selectedId, dir)) return@firstOrNull false
            val nc = piece.col + dir.dCol
            val nr = piece.row + dir.dRow
            val insideShifted = cell.col in nc until (nc + piece.width) && cell.row in nr until (nr + piece.height)
            val insideOriginal = cell.col in piece.col until (piece.col + piece.width) &&
                cell.row in piece.row until (piece.row + piece.height)
            insideShifted && !insideOriginal
        }

        if (matchedDir != null) {
            val target = GridPos(piece.col + matchedDir.dCol, piece.row + matchedDir.dRow)
            applyMoveInternal(pieceId = selectedId, from = piece.pos, to = target, bumpBoardVersion = true)
        } else {
            _uiState.update { it.copy(selectedPieceId = null) }
        }
    }

    fun clearSelection() {
        if (_uiState.value.selectedPieceId != null) {
            _uiState.update { it.copy(selectedPieceId = null) }
        }
    }

    fun undo() {
        val state = _uiState.value
        if (!state.canUndo) return
        val last = state.history.last()
        val piece = state.pieces.find { it.id == last.pieceId } ?: return
        val revertedPieces = BoardEngine.applyMove(state.pieces, piece.id, last.from)
        val nextHistory = state.history.dropLast(1)
        val nextLastMoved = nextHistory.lastOrNull()?.pieceId

        if (state.settings.soundEnabled) soundEngine.playUndo()

        val updatedState = state.copy(
            pieces = revertedPieces,
            history = nextHistory,
            lastMovedPieceId = nextLastMoved,
            selectedPieceId = null,
            hintMove = null,
            hintPieceId = null,
            hintPieceLabel = null,
            hintDirectionText = null,
            hintRemainingSteps = null,
            hintError = null,
            boardVersion = state.boardVersion + 1
        )
        _uiState.value = updatedState
        if (nextHistory.isEmpty()) {
            storage.saveSavedSession(null)
            _uiState.update { it.copy(savedSession = null) }
        } else {
            persistCurrentSession(updatedState)
        }
    }

    fun requestHint() {
        val state = _uiState.value
        if (state.isWon || state.isAutoSolving || state.isSolvingHint) return

        // If hint is already shown, clear it or keep? Let's re-compute cleanly
        solverJob?.cancel()
        _uiState.update { it.copy(isSolvingHint = true, hintError = null, selectedPieceId = null) }

        val snapshotPieces = state.pieces
        val snapshotVersion = state.boardVersion
        val snapshotMoves = state.moves

        solverJob = viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                HuarongSolver.solveNextMove(snapshotPieces)
            }
            val current = _uiState.value
            if (current.screen != Screen.GAME || current.boardVersion != snapshotVersion || current.moves != snapshotMoves) {
                _uiState.update { it.copy(isSolvingHint = false) }
                return@launch
            }
            if (result == null) {
                _uiState.update {
                    it.copy(
                        isSolvingHint = false,
                        hintError = "当前局面暂未找到可解路径，可尝试悔棋或重置。"
                    )
                }
            } else {
                val (step, remaining) = result
                val piece = current.pieces.find { it.col == step.fromCol && it.row == step.fromRow }
                if (current.settings.soundEnabled) soundEngine.playHint()
                _uiState.update {
                    it.copy(
                        isSolvingHint = false,
                        hintMove = step,
                        hintPieceId = piece?.id,
                        hintPieceLabel = piece?.label ?: "棋子",
                        hintDirectionText = describeStep(step),
                        hintRemainingSteps = remaining,
                        hintError = null
                    )
                }
            }
        }
    }

    fun applyHintStep() {
        val state = _uiState.value
        val step = state.hintMove ?: return
        if (state.isWon || state.isAutoSolving) return
        val piece = state.pieces.find { it.col == step.fromCol && it.row == step.fromRow } ?: return
        val target = GridPos(step.toCol, step.toRow)
        val subPath = BoardEngine.reachablePaths(state.pieces, piece.id)[target] ?: listOf(target)

        solverJob?.cancel()
        solverJob = viewModelScope.launch {
            for (subTarget in subPath) {
                val cur = _uiState.value
                val curPiece = cur.pieces.find { it.id == piece.id } ?: break
                applyMoveInternal(
                    pieceId = curPiece.id,
                    from = curPiece.pos,
                    to = subTarget,
                    bumpBoardVersion = true
                )
                if (_uiState.value.isWon) break
                if (subPath.size > 1) delay(150L)
            }
        }
    }

    fun toggleAutoSolve() {
        val state = _uiState.value
        if (state.isWon) return
        if (state.isAutoSolving) {
            stopSolverJobs()
            _uiState.update { it.copy(isAutoSolving = false, boardVersion = it.boardVersion + 1) }
            return
        }

        stopSolverJobs()
        _uiState.update {
            it.copy(
                isAutoSolving = true,
                usedAutoSolve = true,
                isSolvingHint = false,
                selectedPieceId = null,
                hintMove = null,
                hintPieceId = null,
                hintPieceLabel = null,
                hintDirectionText = null,
                hintRemainingSteps = null,
                hintError = null
            )
        }

        val snapshotPieces = state.pieces
        solverJob = viewModelScope.launch {
            val solution = withContext(Dispatchers.Default) {
                HuarongSolver.solve(snapshotPieces)
            }
            if (solution == null) {
                _uiState.update {
                    it.copy(
                        isAutoSolving = false,
                        hintError = "当前局面步数过深或无解，请尝试悔棋后演示。"
                    )
                }
                return@launch
            }

            for ((turnIndex, step) in solution.withIndex()) {
                val curBefore = _uiState.value
                if (!curBefore.isAutoSolving || curBefore.screen != Screen.GAME || curBefore.isWon) break
                val piece = curBefore.pieces.find { it.col == step.fromCol && it.row == step.fromRow } ?: break
                val target = GridPos(step.toCol, step.toRow)
                val subPath = BoardEngine.reachablePaths(curBefore.pieces, piece.id)[target] ?: listOf(target)
                val remaining = solution.size - turnIndex

                _uiState.update {
                    it.copy(
                        hintMove = step,
                        hintPieceId = piece.id,
                        hintPieceLabel = piece.label,
                        hintDirectionText = describeStep(step),
                        hintRemainingSteps = remaining
                    )
                }

                for (subTarget in subPath) {
                    val cur = _uiState.value
                    if (!cur.isAutoSolving || cur.screen != Screen.GAME || cur.isWon) break
                    val curPiece = cur.pieces.find { it.id == piece.id } ?: break
                    applyMoveInternal(
                        pieceId = curPiece.id,
                        from = curPiece.pos,
                        to = subTarget,
                        bumpBoardVersion = true,
                        clearHintAfter = false
                    )
                    if (_uiState.value.isWon) break
                    delay(if (subPath.size > 1) 180L else 280L)
                }
            }

            _uiState.update {
                it.copy(
                    isAutoSolving = false,
                    hintMove = null,
                    hintPieceId = null,
                    hintPieceLabel = null,
                    hintDirectionText = null,
                    hintRemainingSteps = null
                )
            }
        }
    }

    private fun applyMoveInternal(
        pieceId: String,
        from: GridPos,
        to: GridPos,
        bumpBoardVersion: Boolean,
        clearHintAfter: Boolean = true
    ) {
        val state = _uiState.value
        val piece = state.pieces.find { it.id == pieceId } ?: return
        if (from == to || piece.pos != from) return
        val occupied = BoardEngine.buildOccupancyMask(state.pieces, excludePieceId = pieceId)
        if (!BoardEngine.canPlace(to.col, to.row, piece.width, piece.height, occupied)) return

        val nextPieces = BoardEngine.applyMove(state.pieces, pieceId, to)
        val (nextHistory, nextLastMoved) = BoardEngine.commitTurn(
            history = state.history,
            lastMovedPieceId = state.lastMovedPieceId,
            pieceId = pieceId,
            from = from,
            to = to
        )

        val won = BoardEngine.isWon(nextPieces)
        if (state.settings.soundEnabled) {
            if (won) soundEngine.playWin() else soundEngine.playSlide()
        }

        if (won) {
            val level = state.currentLevel
            val finalMoves = nextHistory.size
            val stars = BoardEngine.calculateStars(finalMoves, level.optimalSteps, state.usedAutoSolve)
            val prevProgress = state.progressMap[level.id]
            val prevBestMoves = prevProgress?.bestMoves
            val isNewBest = !state.usedAutoSolve && (prevBestMoves == null || finalMoves < prevBestMoves)

            val updatedProgress = LevelProgress(
                cleared = true,
                bestMoves = if (state.usedAutoSolve) {
                    prevBestMoves
                } else {
                    if (prevBestMoves == null) finalMoves else minOf(prevBestMoves, finalMoves)
                },
                bestTimeSeconds = if (state.usedAutoSolve) {
                    prevProgress?.bestTimeSeconds
                } else {
                    val prevTime = prevProgress?.bestTimeSeconds
                    if (prevTime == null) state.elapsedSeconds else minOf(prevTime, state.elapsedSeconds)
                },
                stars = maxOf(prevProgress?.stars ?: 0, stars)
            )
            val nextProgressMap = state.progressMap + (level.id to updatedProgress)
            val now = System.currentTimeMillis()
            val newRecord = BattleRecord(
                id = "${now}_${level.id}_${finalMoves}",
                levelId = level.id,
                levelName = level.name,
                moves = finalMoves,
                optimalSteps = level.optimalSteps,
                elapsedSeconds = state.elapsedSeconds,
                stars = stars,
                usedAutoSolve = state.usedAutoSolve,
                completedAtEpochMs = now
            )
            val nextHistoryList = (listOf(newRecord) + state.battleHistory)
                .take(BackupCodec.MAX_HISTORY_ITEMS)
            val nextStats = PlayerStats(
                totalGamesCompleted = state.playerStats.totalGamesCompleted + 1,
                totalMovesTaken = state.playerStats.totalMovesTaken + finalMoves,
                totalPlaySeconds = state.playerStats.totalPlaySeconds + state.elapsedSeconds,
                perfectClears = state.playerStats.perfectClears + if (!state.usedAutoSolve && finalMoves == level.optimalSteps) 1 else 0,
                lastUpdatedEpochMs = now
            )

            storage.saveProgressMap(nextProgressMap)
            storage.saveBattleHistory(nextHistoryList)
            storage.savePlayerStats(nextStats)
            storage.saveSavedSession(null)

            _uiState.update {
                it.copy(
                    pieces = nextPieces,
                    history = nextHistory,
                    lastMovedPieceId = nextLastMoved,
                    selectedPieceId = null,
                    hintMove = null,
                    hintPieceId = null,
                    hintPieceLabel = null,
                    hintDirectionText = null,
                    hintRemainingSteps = null,
                    hintError = null,
                    isAutoSolving = false,
                    isWon = true,
                    isNewBest = isNewBest,
                    earnedStars = stars,
                    progressMap = nextProgressMap,
                    battleHistory = nextHistoryList,
                    playerStats = nextStats,
                    savedSession = null,
                    boardVersion = if (bumpBoardVersion) it.boardVersion + 1 else it.boardVersion
                )
            }
            if (state.autoSyncUri != null) {
                syncBackupToBoundUri()
            }
        } else {
            val nextState = state.copy(
                pieces = nextPieces,
                history = nextHistory,
                lastMovedPieceId = nextLastMoved,
                selectedPieceId = null,
                hintMove = if (clearHintAfter) null else state.hintMove,
                hintPieceId = if (clearHintAfter) null else state.hintPieceId,
                hintPieceLabel = if (clearHintAfter) null else state.hintPieceLabel,
                hintDirectionText = if (clearHintAfter) null else state.hintDirectionText,
                hintRemainingSteps = if (clearHintAfter) null else state.hintRemainingSteps,
                hintError = null,
                boardVersion = if (bumpBoardVersion) state.boardVersion + 1 else state.boardVersion
            )
            _uiState.value = nextState
            if (!state.isAutoSolving) {
                persistCurrentSession(nextState)
            }
        }
    }

    private fun persistCurrentSession(state: GameUiState) {
        val session = if (state.history.isEmpty()) {
            null
        } else {
            SavedSession(
                levelId = state.currentLevel.id,
                pieces = state.pieces,
                moves = state.history.size,
                elapsedSeconds = state.elapsedSeconds,
                history = state.history,
                lastMovedPieceId = state.lastMovedPieceId,
                usedAutoSolve = state.usedAutoSolve,
                savedAtEpochMs = System.currentTimeMillis()
            )
        }
        storage.saveSavedSession(session)
        _uiState.update { it.copy(savedSession = session) }
    }

    fun toggleSound() {
        val current = _uiState.value.settings
        updateSettings(current.copy(soundEnabled = !current.soundEnabled))
    }

    fun updateSettings(newSettings: AppSettings) {
        storage.saveSettings(newSettings)
        _uiState.update { it.copy(settings = newSettings) }
    }

    fun setThemeMode(themeMode: ThemeMode) {
        updateSettings(_uiState.value.settings.copy(themeMode = themeMode))
    }

    fun buildCurrentBackupData(): GameBackupData {
        val state = _uiState.value
        return GameBackupData(
            progressMap = state.progressMap,
            battleHistory = state.battleHistory,
            stats = state.playerStats,
            settings = state.settings,
            savedSession = state.savedSession
        )
    }

    fun createTransferCode(): String {
        val now = System.currentTimeMillis()
        val code = BackupCodec.encodeToTransferCode(buildCurrentBackupData(), exportedAtEpochMs = now)
        storage.saveLastBackupEpochMs(now)
        _uiState.update {
            it.copy(
                lastBackupEpochMs = now,
                statusMessage = "存档码已复制到剪贴板！请粘贴至备忘录或微信保存，换机后可一键恢复。"
            )
        }
        return code
    }

    fun exportBackupToUri(uri: Uri) {
        val now = System.currentTimeMillis()
        val json = BackupCodec.encodeToJson(buildCurrentBackupData(), exportedAtEpochMs = now)
        viewModelScope.launch {
            val writeResult = withContext(Dispatchers.IO) {
                storage.writeTextToUri(uri, json)
            }
            if (writeResult.isSuccess) {
                runCatching {
                    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    getApplication<Application>().contentResolver.takePersistableUriPermission(uri, flags)
                }
                val displayName = withContext(Dispatchers.IO) { storage.queryDisplayName(uri) }
                    ?: "huarongdao_backup.json"
                val uriString = uri.toString()
                storage.saveAutoSyncBinding(uriString, displayName)
                storage.saveLastBackupEpochMs(now)
                _uiState.update {
                    it.copy(
                        autoSyncUri = uriString,
                        autoSyncFileName = displayName,
                        lastBackupEpochMs = now,
                        statusMessage = "存档已导出至「$displayName」，且已开启通关自动同步。"
                    )
                }
            } else {
                val err = writeResult.exceptionOrNull()?.message ?: "写入失败"
                _uiState.update { it.copy(statusMessage = "导出存档失败：$err") }
            }
        }
    }

    fun unbindAutoSync() {
        storage.saveAutoSyncBinding(null, null)
        _uiState.update {
            it.copy(
                autoSyncUri = null,
                autoSyncFileName = null,
                statusMessage = "已解除存档文件自动同步绑定（已导出的文件不会被删除）。"
            )
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val readResult = withContext(Dispatchers.IO) {
                storage.readTextFromUri(uri)
            }
            val displayName = withContext(Dispatchers.IO) {
                storage.queryDisplayName(uri)
            } ?: "存档文件"

            if (readResult.isFailure) {
                val err = readResult.exceptionOrNull()?.message ?: "读取失败"
                _uiState.update { it.copy(statusMessage = "读取存档失败：$err") }
                return@launch
            }

            when (val decoded = BackupCodec.decodeAny(readResult.getOrThrow())) {
                is BackupDecodeResult.Success -> {
                    _uiState.update {
                        it.copy(
                            pendingImportPreview = PendingImportPreview(
                                data = decoded.data,
                                exportedAtEpochMs = decoded.exportedAtEpochMs,
                                sourceLabel = displayName
                            ),
                            statusMessage = null
                        )
                    }
                }
                is BackupDecodeResult.Error -> {
                    _uiState.update { it.copy(statusMessage = decoded.message) }
                }
            }
        }
    }

    fun parseTransferCodeForImport(rawText: String): String? {
        return when (val decoded = BackupCodec.decodeAny(rawText)) {
            is BackupDecodeResult.Success -> {
                _uiState.update {
                    it.copy(
                        pendingImportPreview = PendingImportPreview(
                            data = decoded.data,
                            exportedAtEpochMs = decoded.exportedAtEpochMs,
                            sourceLabel = "存档码 / 粘贴文本"
                        ),
                        statusMessage = null
                    )
                }
                null
            }
            is BackupDecodeResult.Error -> decoded.message
        }
    }

    fun confirmImport(mode: ImportMode) {
        val preview = _uiState.value.pendingImportPreview ?: return
        val local = buildCurrentBackupData()
        val finalData = when (mode) {
            ImportMode.MERGE -> BackupCodec.merge(local, preview.data)
            ImportMode.OVERWRITE -> preview.data
        }
        val applySettings = mode == ImportMode.OVERWRITE
        storage.applySnapshot(finalData, applySettings = applySettings)

        val message = if (mode == ImportMode.MERGE) {
            "对战数据已智能合并恢复！"
        } else {
            "对战数据已完全覆盖恢复！"
        }
        _uiState.update {
            it.copy(
                progressMap = finalData.progressMap,
                battleHistory = finalData.battleHistory,
                playerStats = finalData.stats,
                savedSession = finalData.savedSession,
                settings = if (applySettings) finalData.settings else it.settings,
                pendingImportPreview = null,
                statusMessage = message
            )
        }
        if (_uiState.value.autoSyncUri != null) {
            syncBackupToBoundUri()
        }
    }

    fun dismissImportPreview() {
        _uiState.update { it.copy(pendingImportPreview = null) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun syncBackupToBoundUri() {
        val uriString = _uiState.value.autoSyncUri ?: return
        val now = System.currentTimeMillis()
        val json = BackupCodec.encodeToJson(buildCurrentBackupData(), exportedAtEpochMs = now)
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                storage.writeTextToUri(Uri.parse(uriString), json)
            }
            if (result.isSuccess) {
                storage.saveLastBackupEpochMs(now)
                _uiState.update { it.copy(lastBackupEpochMs = now) }
            }
        }
    }

    fun clearAllProgress() {
        stopSolverJobs()
        storage.clearAllProgress()
        _uiState.update {
            it.copy(
                progressMap = emptyMap(),
                battleHistory = emptyList(),
                playerStats = PlayerStats(),
                savedSession = null
            )
        }
    }

    private fun stopSolverJobs() {
        solverJob?.cancel()
        solverJob = null
    }

    private fun describeStep(step: MoveStep): String {
        val dx = step.toCol - step.fromCol
        val dy = step.toRow - step.fromRow
        return when {
            dx > 0 && dy == 0 -> if (dx > 1) "向右连移${dx}格" else "向右"
            dx < 0 && dy == 0 -> if (dx < -1) "向左连移${-dx}格" else "向左"
            dy > 0 && dx == 0 -> if (dy > 1) "向下连移${dy}格" else "向下"
            dy < 0 && dx == 0 -> if (dy < -1) "向上连移${-dy}格" else "向上"
            else -> "移至(${step.toCol + 1},${step.toRow + 1})"
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        solverJob?.cancel()
        soundEngine.release()
    }
}
