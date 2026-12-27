package com.huarongdao.app.model

enum class PieceType(val width: Int, val height: Int) {
    CAO_CAO(2, 2),
    HORIZONTAL(2, 1),
    VERTICAL(1, 2),
    SOLDIER(1, 1)
}

data class GridPos(val col: Int, val row: Int)

enum class Direction(val dCol: Int, val dRow: Int, val label: String) {
    UP(0, -1, "向上"),
    DOWN(0, 1, "向下"),
    LEFT(-1, 0, "向左"),
    RIGHT(1, 0, "向右")
}

data class Piece(
    val id: String,
    val label: String,
    val type: PieceType,
    val col: Int,
    val row: Int
) {
    val width: Int get() = type.width
    val height: Int get() = type.height
    val pos: GridPos get() = GridPos(col, row)
}

data class MoveStep(
    val fromCol: Int,
    val fromRow: Int,
    val toCol: Int,
    val toRow: Int
)

data class TurnRecord(
    val pieceId: String,
    val from: GridPos,
    val to: GridPos
)

enum class DifficultyTier(val title: String, val subtitle: String) {
    BEGINNER("初窥门径", "轻松上手"),
    INTERMEDIATE("小试牛刀", "经典巧局"),
    ADVANCED("运筹帷幄", "步步为营"),
    MASTER("登峰造极", "传世名局")
}

data class LevelDefinition(
    val id: Int,
    val name: String,
    val tier: DifficultyTier,
    val description: String,
    val optimalSteps: Int,
    val pieces: List<Piece>
)

data class LevelProgress(
    val cleared: Boolean = false,
    val bestMoves: Int? = null,
    val bestTimeSeconds: Int? = null,
    val stars: Int = 0
)

enum class ThemeMode(val label: String) {
    PARCHMENT("古宣昼"),
    ROSEWOOD("沉香夜"),
    SYSTEM("跟随系统")
}

data class AppSettings(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.PARCHMENT
)

data class SavedSession(
    val levelId: Int,
    val pieces: List<Piece>,
    val moves: Int,
    val elapsedSeconds: Int,
    val history: List<TurnRecord>,
    val lastMovedPieceId: String?,
    val usedAutoSolve: Boolean,
    val savedAtEpochMs: Long = 0L
)

data class BattleRecord(
    val id: String,
    val levelId: Int,
    val levelName: String,
    val moves: Int,
    val optimalSteps: Int,
    val elapsedSeconds: Int,
    val stars: Int,
    val usedAutoSolve: Boolean,
    val completedAtEpochMs: Long
)

data class PlayerStats(
    val totalGamesCompleted: Int = 0,
    val totalMovesTaken: Long = 0L,
    val totalPlaySeconds: Long = 0L,
    val perfectClears: Int = 0,
    val lastUpdatedEpochMs: Long = 0L
)

data class GameBackupData(
    val progressMap: Map<Int, LevelProgress> = emptyMap(),
    val battleHistory: List<BattleRecord> = emptyList(),
    val stats: PlayerStats = PlayerStats(),
    val settings: AppSettings = AppSettings(),
    val savedSession: SavedSession? = null
)

enum class ImportMode {
    MERGE,
    OVERWRITE
}
