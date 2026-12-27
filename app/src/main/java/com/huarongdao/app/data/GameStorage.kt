package com.huarongdao.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.huarongdao.app.model.AppSettings
import com.huarongdao.app.model.BattleRecord
import com.huarongdao.app.model.GameBackupData
import com.huarongdao.app.model.GridPos
import com.huarongdao.app.model.LevelProgress
import com.huarongdao.app.model.Piece
import com.huarongdao.app.model.PieceType
import com.huarongdao.app.model.PlayerStats
import com.huarongdao.app.model.SavedSession
import com.huarongdao.app.model.ThemeMode
import com.huarongdao.app.model.TurnRecord
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

class GameStorage(private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadProgress(): Map<Int, LevelProgress> {
        val raw = prefs.getString(KEY_PROGRESS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = LinkedHashMap<Int, LevelProgress>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val levelId = key.toIntOrNull() ?: continue
                val item = obj.getJSONObject(key)
                result[levelId] = LevelProgress(
                    cleared = item.optBoolean("cleared", false),
                    bestMoves = if (item.has("bestMoves") && !item.isNull("bestMoves")) {
                        item.getInt("bestMoves")
                    } else null,
                    bestTimeSeconds = if (item.has("bestTime") && !item.isNull("bestTime")) {
                        item.getInt("bestTime")
                    } else null,
                    stars = item.optInt("stars", 0)
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun saveProgressMap(progressMap: Map<Int, LevelProgress>) {
        prefs.edit().putString(KEY_PROGRESS, encodeProgressJson(progressMap)).apply()
    }

    fun loadBattleHistory(): List<BattleRecord> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val result = ArrayList<BattleRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                result.add(
                    BattleRecord(
                        id = obj.getString("id"),
                        levelId = obj.getInt("levelId"),
                        levelName = obj.optString("levelName", "第${obj.getInt("levelId")}关"),
                        moves = obj.getInt("moves"),
                        optimalSteps = obj.optInt("optimalSteps", obj.getInt("moves")),
                        elapsedSeconds = obj.optInt("elapsedSeconds", 0),
                        stars = obj.optInt("stars", 1).coerceIn(0, 3),
                        usedAutoSolve = obj.optBoolean("usedAutoSolve", false),
                        completedAtEpochMs = obj.optLong("completedAtEpochMs", 0L)
                    )
                )
            }
            result
        }.getOrDefault(emptyList())
    }

    fun saveBattleHistory(history: List<BattleRecord>) {
        prefs.edit().putString(KEY_HISTORY, encodeHistoryJson(history)).apply()
    }

    fun loadPlayerStats(): PlayerStats {
        val raw = prefs.getString(KEY_STATS, null) ?: return PlayerStats()
        return runCatching {
            val obj = JSONObject(raw)
            PlayerStats(
                totalGamesCompleted = obj.optInt("totalGamesCompleted", 0),
                totalMovesTaken = obj.optLong("totalMovesTaken", 0L),
                totalPlaySeconds = obj.optLong("totalPlaySeconds", 0L),
                perfectClears = obj.optInt("perfectClears", 0),
                lastUpdatedEpochMs = obj.optLong("lastUpdatedEpochMs", 0L)
            )
        }.getOrDefault(PlayerStats())
    }

    fun savePlayerStats(stats: PlayerStats) {
        prefs.edit().putString(KEY_STATS, encodeStatsJson(stats)).apply()
    }

    fun loadLastBackupEpochMs(): Long = prefs.getLong(KEY_LAST_BACKUP_MS, 0L)

    fun saveLastBackupEpochMs(epochMs: Long) {
        prefs.edit().putLong(KEY_LAST_BACKUP_MS, epochMs).apply()
    }

    fun loadAutoSyncBinding(): Pair<String?, String?> {
        val uri = prefs.getString(KEY_AUTO_SYNC_URI, null)
        val name = prefs.getString(KEY_AUTO_SYNC_NAME, null)
        return uri to name
    }

    fun saveAutoSyncBinding(uri: String?, displayName: String?) {
        val editor = prefs.edit()
        if (uri == null) {
            editor.remove(KEY_AUTO_SYNC_URI).remove(KEY_AUTO_SYNC_NAME)
        } else {
            editor.putString(KEY_AUTO_SYNC_URI, uri)
            if (displayName != null) {
                editor.putString(KEY_AUTO_SYNC_NAME, displayName)
            } else {
                editor.remove(KEY_AUTO_SYNC_NAME)
            }
        }
        editor.apply()
    }

    fun loadSettings(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return AppSettings()
        return runCatching {
            val obj = JSONObject(raw)
            val modeName = obj.optString("themeMode", ThemeMode.PARCHMENT.name)
            val themeMode = ThemeMode.entries.firstOrNull { it.name == modeName } ?: ThemeMode.PARCHMENT
            AppSettings(
                soundEnabled = obj.optBoolean("soundEnabled", true),
                hapticsEnabled = obj.optBoolean("hapticsEnabled", true),
                themeMode = themeMode
            )
        }.getOrDefault(AppSettings())
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit().putString(KEY_SETTINGS, encodeSettingsJson(settings)).apply()
    }

    fun loadSavedSession(): SavedSession? {
        val raw = prefs.getString(KEY_SESSION, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val levelId = obj.getInt("levelId")
            val piecesArr = obj.getJSONArray("pieces")
            val pieces = ArrayList<Piece>(piecesArr.length())
            for (i in 0 until piecesArr.length()) {
                val p = piecesArr.getJSONObject(i)
                pieces.add(
                    Piece(
                        id = p.getString("id"),
                        label = p.getString("label"),
                        type = PieceType.valueOf(p.getString("type")),
                        col = p.getInt("col"),
                        row = p.getInt("row")
                    )
                )
            }
            val histArr = obj.getJSONArray("history")
            val history = ArrayList<TurnRecord>(histArr.length())
            for (i in 0 until histArr.length()) {
                val h = histArr.getJSONObject(i)
                history.add(
                    TurnRecord(
                        pieceId = h.getString("pieceId"),
                        from = GridPos(h.getInt("fc"), h.getInt("fr")),
                        to = GridPos(h.getInt("tc"), h.getInt("tr"))
                    )
                )
            }
            SavedSession(
                levelId = levelId,
                pieces = pieces,
                moves = obj.optInt("moves", history.size),
                elapsedSeconds = obj.optInt("elapsedSeconds", 0),
                history = history,
                lastMovedPieceId = if (obj.has("lastMovedPieceId") && !obj.isNull("lastMovedPieceId")) {
                    obj.getString("lastMovedPieceId")
                } else null,
                usedAutoSolve = obj.optBoolean("usedAutoSolve", false),
                savedAtEpochMs = obj.optLong("savedAtEpochMs", 0L)
            )
        }.getOrNull()
    }

    fun saveSavedSession(session: SavedSession?) {
        if (session == null) {
            prefs.edit().remove(KEY_SESSION).apply()
            return
        }
        prefs.edit().putString(KEY_SESSION, encodeSessionJson(session)).apply()
    }

    fun applySnapshot(data: GameBackupData, applySettings: Boolean) {
        val editor = prefs.edit()
            .putString(KEY_PROGRESS, encodeProgressJson(data.progressMap))
            .putString(KEY_HISTORY, encodeHistoryJson(data.battleHistory))
            .putString(KEY_STATS, encodeStatsJson(data.stats))
        if (data.savedSession != null) {
            editor.putString(KEY_SESSION, encodeSessionJson(data.savedSession))
        } else {
            editor.remove(KEY_SESSION)
        }
        if (applySettings) {
            editor.putString(KEY_SETTINGS, encodeSettingsJson(data.settings))
        }
        editor.commit()
    }

    fun clearAllProgress() {
        prefs.edit()
            .remove(KEY_PROGRESS)
            .remove(KEY_HISTORY)
            .remove(KEY_STATS)
            .remove(KEY_SESSION)
            .apply()
    }

    fun writeTextToUri(uri: Uri, content: String): Result<Unit> = runCatching {
        val resolver = context.contentResolver
        val stream = runCatching {
            resolver.openOutputStream(uri, "wt")
        }.getOrNull() ?: resolver.openOutputStream(uri)
            ?: throw IllegalStateException("无法打开目标文件进行写入")
        stream.use { out ->
            out.write(content.toByteArray(StandardCharsets.UTF_8))
            out.flush()
        }
    }

    fun readTextFromUri(uri: Uri): Result<String> = runCatching {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("无法读取所选文件")
        stream.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(4096)
            var total = 0
            while (true) {
                val read = input.read(buf)
                if (read == -1) break
                total += read
                if (total > BackupCodec.MAX_DECOMPRESSED_BYTES) {
                    throw IllegalStateException("文件过大（超过 2MB），不是有效的华容道存档")
                }
                out.write(buf, 0, read)
            }
            String(out.toByteArray(), StandardCharsets.UTF_8)
        }
    }

    fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }

    private fun encodeProgressJson(progressMap: Map<Int, LevelProgress>): String {
        val root = JSONObject()
        for ((levelId, prog) in progressMap) {
            val item = JSONObject().apply {
                put("cleared", prog.cleared)
                if (prog.bestMoves != null) put("bestMoves", prog.bestMoves) else put("bestMoves", JSONObject.NULL)
                if (prog.bestTimeSeconds != null) put("bestTime", prog.bestTimeSeconds) else put("bestTime", JSONObject.NULL)
                put("stars", prog.stars)
            }
            root.put(levelId.toString(), item)
        }
        return root.toString()
    }

    private fun encodeHistoryJson(history: List<BattleRecord>): String {
        val arr = JSONArray()
        for (rec in history.take(BackupCodec.MAX_HISTORY_ITEMS)) {
            arr.put(
                JSONObject().apply {
                    put("id", rec.id)
                    put("levelId", rec.levelId)
                    put("levelName", rec.levelName)
                    put("moves", rec.moves)
                    put("optimalSteps", rec.optimalSteps)
                    put("elapsedSeconds", rec.elapsedSeconds)
                    put("stars", rec.stars)
                    put("usedAutoSolve", rec.usedAutoSolve)
                    put("completedAtEpochMs", rec.completedAtEpochMs)
                }
            )
        }
        return arr.toString()
    }

    private fun encodeStatsJson(stats: PlayerStats): String {
        return JSONObject().apply {
            put("totalGamesCompleted", stats.totalGamesCompleted)
            put("totalMovesTaken", stats.totalMovesTaken)
            put("totalPlaySeconds", stats.totalPlaySeconds)
            put("perfectClears", stats.perfectClears)
            put("lastUpdatedEpochMs", stats.lastUpdatedEpochMs)
        }.toString()
    }

    private fun encodeSettingsJson(settings: AppSettings): String {
        return JSONObject().apply {
            put("soundEnabled", settings.soundEnabled)
            put("hapticsEnabled", settings.hapticsEnabled)
            put("themeMode", settings.themeMode.name)
        }.toString()
    }

    private fun encodeSessionJson(session: SavedSession): String {
        val piecesArr = JSONArray()
        for (p in session.pieces) {
            piecesArr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("label", p.label)
                    put("type", p.type.name)
                    put("col", p.col)
                    put("row", p.row)
                }
            )
        }
        val histArr = JSONArray()
        for (h in session.history) {
            histArr.put(
                JSONObject().apply {
                    put("pieceId", h.pieceId)
                    put("fc", h.from.col)
                    put("fr", h.from.row)
                    put("tc", h.to.col)
                    put("tr", h.to.row)
                }
            )
        }
        return JSONObject().apply {
            put("levelId", session.levelId)
            put("pieces", piecesArr)
            put("moves", session.moves)
            put("elapsedSeconds", session.elapsedSeconds)
            put("history", histArr)
            if (session.lastMovedPieceId != null) {
                put("lastMovedPieceId", session.lastMovedPieceId)
            } else {
                put("lastMovedPieceId", JSONObject.NULL)
            }
            put("usedAutoSolve", session.usedAutoSolve)
            put("savedAtEpochMs", session.savedAtEpochMs)
        }.toString()
    }

    companion object {
        private const val PREFS_NAME = "huarongdao_prefs"
        private const val KEY_PROGRESS = "progress"
        private const val KEY_HISTORY = "battle_history"
        private const val KEY_STATS = "player_stats"
        private const val KEY_SETTINGS = "settings"
        private const val KEY_SESSION = "saved_session"
        private const val KEY_LAST_BACKUP_MS = "last_backup_ms"
        private const val KEY_AUTO_SYNC_URI = "auto_sync_uri"
        private const val KEY_AUTO_SYNC_NAME = "auto_sync_name"
    }
}
