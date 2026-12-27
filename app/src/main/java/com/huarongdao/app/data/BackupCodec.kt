package com.huarongdao.app.data

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.huarongdao.app.engine.BoardEngine
import com.huarongdao.app.model.AppSettings
import com.huarongdao.app.model.BattleRecord
import com.huarongdao.app.model.GameBackupData
import com.huarongdao.app.model.GridPos
import com.huarongdao.app.model.LevelCatalog
import com.huarongdao.app.model.LevelProgress
import com.huarongdao.app.model.Piece
import com.huarongdao.app.model.PieceType
import com.huarongdao.app.model.PlayerStats
import com.huarongdao.app.model.SavedSession
import com.huarongdao.app.model.ThemeMode
import com.huarongdao.app.model.TurnRecord
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.TreeMap
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

sealed class BackupDecodeResult {
    data class Success(
        val data: GameBackupData,
        val exportedAtEpochMs: Long
    ) : BackupDecodeResult()

    data class Error(val message: String) : BackupDecodeResult()
}

object BackupCodec {
    const val APP_ID = "huarongdao"
    const val SCHEMA_VERSION = 1
    const val CODE_PREFIX = "HRD1:"
    const val MAX_HISTORY_ITEMS = 200
    const val MAX_DECOMPRESSED_BYTES = 2 * 1024 * 1024

    private val compactGson: Gson = GsonBuilder().create()
    private val prettyGson: Gson = GsonBuilder().setPrettyPrinting().create()

    fun encodeToJson(
        data: GameBackupData,
        exportedAtEpochMs: Long = System.currentTimeMillis()
    ): String {
        val envelope = buildEnvelope(data, exportedAtEpochMs)
        return prettyGson.toJson(envelope)
    }

    fun encodeToTransferCode(
        data: GameBackupData,
        exportedAtEpochMs: Long = System.currentTimeMillis()
    ): String {
        val envelope = buildEnvelope(data, exportedAtEpochMs)
        val compactJson = compactGson.toJson(envelope)
        val compressed = gzipCompress(compactJson.toByteArray(StandardCharsets.UTF_8))
        return CODE_PREFIX + Base64Url.encode(compressed)
    }

    fun decodeAny(rawInput: String): BackupDecodeResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return BackupDecodeResult.Error("存档内容为空，请粘贴存档码或选择存档文件。")
        }

        val jsonText = if (trimmed.startsWith(CODE_PREFIX, ignoreCase = true)) {
            val body = trimmed.substring(CODE_PREFIX.length).filterNot { it.isWhitespace() }
            if (body.isEmpty()) {
                return BackupDecodeResult.Error("存档码内容为空。")
            }
            val compressed = Base64Url.decode(body)
                ?: return BackupDecodeResult.Error("存档码格式损坏，请确认是否完整复制。")
            val decompressed = gzipDecompress(compressed, MAX_DECOMPRESSED_BYTES)
                ?: return BackupDecodeResult.Error("存档码解压失败，数据可能已损坏或超出大小限制。")
            String(decompressed, StandardCharsets.UTF_8)
        } else {
            trimmed
        }

        val envelope = runCatching {
            compactGson.fromJson(jsonText, BackupEnvelopeDto::class.java)
        }.getOrNull() ?: return BackupDecodeResult.Error("存档格式无效，无法解析 JSON 内容。")

        if (envelope.app != APP_ID) {
            return BackupDecodeResult.Error("不是华容道的存档文件（应用标识不匹配）。")
        }
        if (envelope.schemaVersion !in 1..SCHEMA_VERSION) {
            return BackupDecodeResult.Error("不支持的存档版本：v${envelope.schemaVersion}。")
        }
        val rawPayload = envelope.payload
            ?: return BackupDecodeResult.Error("存档缺少核心数据内容。")

        val normalizedPayload = normalizePayloadDto(rawPayload)
        val expectedChecksum = sha256HexPrefix(compactGson.toJson(normalizedPayload), 16)
        if (!expectedChecksum.equals(envelope.checksum, ignoreCase = true)) {
            return BackupDecodeResult.Error("存档校验失败，内容可能被修改或复制不完整。")
        }

        val backupData = payloadDtoToDomain(normalizedPayload)
        return BackupDecodeResult.Success(
            data = backupData,
            exportedAtEpochMs = envelope.exportedAtEpochMs.coerceAtLeast(0L)
        )
    }

    fun merge(local: GameBackupData, incoming: GameBackupData): GameBackupData {
        // 1. Progress map: union by levelId; keep cleared OR, max stars, min bestMoves/bestTime
        val mergedProgress = TreeMap<Int, LevelProgress>()
        val allLevelIds = (local.progressMap.keys + incoming.progressMap.keys).sorted()
        for (levelId in allLevelIds) {
            val a = local.progressMap[levelId]
            val b = incoming.progressMap[levelId]
            mergedProgress[levelId] = when {
                a == null -> b!!
                b == null -> a
                else -> LevelProgress(
                    cleared = a.cleared || b.cleared,
                    bestMoves = minNonNull(a.bestMoves, b.bestMoves),
                    bestTimeSeconds = minNonNull(a.bestTimeSeconds, b.bestTimeSeconds),
                    stars = maxOf(a.stars, b.stars)
                )
            }
        }

        // 2. Battle history: deduplicate by id and composite fallback key, sort newest-first, cap 200
        val mergedHistory = deduplicateHistory(local.battleHistory + incoming.battleHistory)

        // 3. Stats: monotonic max so re-importing the same backup is 100% idempotent
        val perfectInHistory = mergedHistory.count { !it.usedAutoSolve && it.moves == it.optimalSteps }
        val mergedStats = PlayerStats(
            totalGamesCompleted = maxOf(
                local.stats.totalGamesCompleted,
                incoming.stats.totalGamesCompleted,
                mergedHistory.size
            ),
            totalMovesTaken = maxOf(local.stats.totalMovesTaken, incoming.stats.totalMovesTaken),
            totalPlaySeconds = maxOf(local.stats.totalPlaySeconds, incoming.stats.totalPlaySeconds),
            perfectClears = maxOf(
                local.stats.perfectClears,
                incoming.stats.perfectClears,
                perfectInHistory
            ),
            lastUpdatedEpochMs = maxOf(
                local.stats.lastUpdatedEpochMs,
                incoming.stats.lastUpdatedEpochMs
            )
        )

        // 4. Saved session: keep newer one by savedAtEpochMs (tie-break: local)
        val mergedSession = when {
            local.savedSession == null -> incoming.savedSession
            incoming.savedSession == null -> local.savedSession
            incoming.savedSession.savedAtEpochMs > local.savedSession.savedAtEpochMs -> incoming.savedSession
            else -> local.savedSession
        }

        return GameBackupData(
            progressMap = mergedProgress,
            battleHistory = mergedHistory,
            stats = mergedStats,
            settings = local.settings,
            savedSession = mergedSession
        )
    }

    private fun buildEnvelope(data: GameBackupData, exportedAtEpochMs: Long): BackupEnvelopeDto {
        val sortedProgress = TreeMap<String?, LevelProgressDto?>(compareBy { it?.toIntOrNull() ?: Int.MAX_VALUE })
        data.progressMap.toSortedMap().forEach { (levelId, prog) ->
            sortedProgress[levelId.toString()] = LevelProgressDto(
                cleared = prog.cleared,
                bestMoves = prog.bestMoves,
                bestTimeSeconds = prog.bestTimeSeconds,
                stars = prog.stars.coerceIn(0, 3)
            )
        }

        val historyDtos = deduplicateHistory(data.battleHistory).map { rec ->
            BattleRecordDto(
                id = rec.id,
                levelId = rec.levelId,
                levelName = rec.levelName,
                moves = rec.moves,
                optimalSteps = rec.optimalSteps,
                elapsedSeconds = rec.elapsedSeconds,
                stars = rec.stars.coerceIn(0, 3),
                usedAutoSolve = rec.usedAutoSolve,
                completedAtEpochMs = rec.completedAtEpochMs
            )
        }

        val statsDto = PlayerStatsDto(
            totalGamesCompleted = data.stats.totalGamesCompleted.coerceAtLeast(0),
            totalMovesTaken = data.stats.totalMovesTaken.coerceAtLeast(0L),
            totalPlaySeconds = data.stats.totalPlaySeconds.coerceAtLeast(0L),
            perfectClears = data.stats.perfectClears.coerceAtLeast(0),
            lastUpdatedEpochMs = data.stats.lastUpdatedEpochMs.coerceAtLeast(0L)
        )

        val settingsDto = AppSettingsDto(
            soundEnabled = data.settings.soundEnabled,
            hapticsEnabled = data.settings.hapticsEnabled,
            themeMode = data.settings.themeMode.name
        )

        val sessionDto = data.savedSession?.takeIf { BoardEngine.validateLayout(it.pieces) }?.let { s ->
            SavedSessionDto(
                levelId = s.levelId,
                pieces = s.pieces.map { p ->
                    PieceDto(
                        id = p.id,
                        label = p.label,
                        type = p.type.name,
                        col = p.col,
                        row = p.row
                    )
                },
                moves = s.moves,
                elapsedSeconds = s.elapsedSeconds,
                history = s.history.map { h ->
                    TurnRecordDto(
                        pieceId = h.pieceId,
                        fc = h.from.col,
                        fr = h.from.row,
                        tc = h.to.col,
                        tr = h.to.row
                    )
                },
                lastMovedPieceId = s.lastMovedPieceId,
                usedAutoSolve = s.usedAutoSolve,
                savedAtEpochMs = s.savedAtEpochMs
            )
        }

        val payload = BackupPayloadDto(
            progress = sortedProgress,
            battleHistory = historyDtos,
            stats = statsDto,
            settings = settingsDto,
            savedSession = sessionDto
        )
        val checksum = sha256HexPrefix(compactGson.toJson(payload), 16)
        return BackupEnvelopeDto(
            app = APP_ID,
            schemaVersion = SCHEMA_VERSION,
            exportedAtEpochMs = exportedAtEpochMs,
            checksum = checksum,
            payload = payload
        )
    }

    private fun normalizePayloadDto(raw: BackupPayloadDto): BackupPayloadDto {
        val sortedProgress = TreeMap<String?, LevelProgressDto?>(compareBy { it?.toIntOrNull() ?: Int.MAX_VALUE })
        raw.progress?.forEach { (k, v) ->
            if (k != null && v != null) {
                sortedProgress[k] = v
            }
        }
        return BackupPayloadDto(
            progress = sortedProgress,
            battleHistory = raw.battleHistory ?: emptyList(),
            stats = raw.stats ?: PlayerStatsDto(),
            settings = raw.settings ?: AppSettingsDto(),
            savedSession = raw.savedSession
        )
    }

    private fun payloadDtoToDomain(payload: BackupPayloadDto): GameBackupData {
        val validLevelIds = LevelCatalog.levels.map { it.id }.toSet()

        val progressMap = TreeMap<Int, LevelProgress>()
        payload.progress?.forEach { (key, dto) ->
            val levelId = key?.toIntOrNull() ?: return@forEach
            if (dto == null || levelId !in validLevelIds) return@forEach
            progressMap[levelId] = LevelProgress(
                cleared = dto.cleared,
                bestMoves = dto.bestMoves?.takeIf { it > 0 },
                bestTimeSeconds = dto.bestTimeSeconds?.takeIf { it >= 0 },
                stars = dto.stars.coerceIn(0, 3)
            )
        }

        val sanitizedHistory = deduplicateHistory(
            (payload.battleHistory ?: emptyList()).mapNotNull { dto ->
                if (dto.levelId !in validLevelIds || dto.moves <= 0) return@mapNotNull null
                val fallbackName = LevelCatalog.getById(dto.levelId).name
                BattleRecord(
                    id = dto.id.ifBlank { "${dto.completedAtEpochMs}_${dto.levelId}_${dto.moves}" },
                    levelId = dto.levelId,
                    levelName = dto.levelName.ifBlank { fallbackName },
                    moves = dto.moves,
                    optimalSteps = dto.optimalSteps.coerceAtLeast(1),
                    elapsedSeconds = dto.elapsedSeconds.coerceAtLeast(0),
                    stars = dto.stars.coerceIn(0, 3),
                    usedAutoSolve = dto.usedAutoSolve,
                    completedAtEpochMs = dto.completedAtEpochMs.coerceAtLeast(0L)
                )
            }
        )

        val statsDto = payload.stats ?: PlayerStatsDto()
        val stats = PlayerStats(
            totalGamesCompleted = statsDto.totalGamesCompleted.coerceAtLeast(0),
            totalMovesTaken = statsDto.totalMovesTaken.coerceAtLeast(0L),
            totalPlaySeconds = statsDto.totalPlaySeconds.coerceAtLeast(0L),
            perfectClears = statsDto.perfectClears.coerceAtLeast(0),
            lastUpdatedEpochMs = statsDto.lastUpdatedEpochMs.coerceAtLeast(0L)
        )

        val settingsDto = payload.settings ?: AppSettingsDto()
        val themeMode = ThemeMode.entries.firstOrNull { it.name == settingsDto.themeMode }
            ?: ThemeMode.PARCHMENT
        val settings = AppSettings(
            soundEnabled = settingsDto.soundEnabled,
            hapticsEnabled = settingsDto.hapticsEnabled,
            themeMode = themeMode
        )

        val session = payload.savedSession?.let { s ->
            if (s.levelId !in validLevelIds) return@let null
            val pieces = s.pieces?.mapNotNull { p ->
                val type = PieceType.entries.firstOrNull { it.name == p.type } ?: return@mapNotNull null
                Piece(
                    id = p.id,
                    label = p.label,
                    type = type,
                    col = p.col,
                    row = p.row
                )
            } ?: return@let null
            if (!BoardEngine.validateLayout(pieces)) return@let null

            val history = s.history?.map { h ->
                TurnRecord(
                    pieceId = h.pieceId,
                    from = GridPos(h.fc, h.fr),
                    to = GridPos(h.tc, h.tr)
                )
            } ?: emptyList()

            SavedSession(
                levelId = s.levelId,
                pieces = pieces,
                moves = s.moves.coerceAtLeast(history.size),
                elapsedSeconds = s.elapsedSeconds.coerceAtLeast(0),
                history = history,
                lastMovedPieceId = s.lastMovedPieceId,
                usedAutoSolve = s.usedAutoSolve,
                savedAtEpochMs = s.savedAtEpochMs.coerceAtLeast(0L)
            )
        }

        return GameBackupData(
            progressMap = progressMap,
            battleHistory = sanitizedHistory,
            stats = stats,
            settings = settings,
            savedSession = session
        )
    }

    private fun deduplicateHistory(records: List<BattleRecord>): List<BattleRecord> {
        val seenIds = HashSet<String>()
        val seenComposite = HashSet<String>()
        val result = ArrayList<BattleRecord>()
        for (rec in records.sortedByDescending { it.completedAtEpochMs }) {
            val composite = "${rec.completedAtEpochMs}_${rec.levelId}_${rec.moves}_${rec.elapsedSeconds}"
            if (seenIds.add(rec.id) && seenComposite.add(composite)) {
                result.add(rec)
                if (result.size >= MAX_HISTORY_ITEMS) break
            }
        }
        return result
    }

    private fun minNonNull(a: Int?, b: Int?): Int? = when {
        a == null -> b
        b == null -> a
        else -> minOf(a, b)
    }

    private fun sha256HexPrefix(text: String, length: Int): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(StandardCharsets.UTF_8))
        val hex = CharArray(length)
        val digits = "0123456789abcdef"
        for (i in 0 until (length / 2)) {
            val b = digest[i].toInt() and 0xFF
            hex[i * 2] = digits[b ushr 4]
            hex[i * 2 + 1] = digits[b and 0x0F]
        }
        return String(hex)
    }

    private fun gzipCompress(input: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(input) }
        return out.toByteArray()
    }

    private fun gzipDecompress(input: ByteArray, maxBytes: Int): ByteArray? {
        return runCatching {
            GZIPInputStream(ByteArrayInputStream(input)).use { gz ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(4096)
                var total = 0
                while (true) {
                    val read = gz.read(buf)
                    if (read == -1) break
                    total += read
                    if (total > maxBytes) return null
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        }.getOrNull()
    }

    /**
     * Pure-Kotlin URL-safe Base64 encoder/decoder compatible with Android API 24+ and JVM tests.
     */
    internal object Base64Url {
        private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
        private val DECODE_TABLE = IntArray(128) { -1 }.apply {
            for (i in ALPHABET.indices) {
                this[ALPHABET[i].code] = i
            }
        }

        fun encode(bytes: ByteArray): String {
            if (bytes.isEmpty()) return ""
            val sb = StringBuilder(((bytes.size + 2) / 3) * 4)
            var i = 0
            while (i < bytes.size) {
                val b0 = bytes[i].toInt() and 0xFF
                val hasB1 = i + 1 < bytes.size
                val hasB2 = i + 2 < bytes.size
                val b1 = if (hasB1) bytes[i + 1].toInt() and 0xFF else 0
                val b2 = if (hasB2) bytes[i + 2].toInt() and 0xFF else 0

                sb.append(ALPHABET[b0 ushr 2])
                sb.append(ALPHABET[((b0 and 0x03) shl 4) or (b1 ushr 4)])
                if (hasB1) {
                    sb.append(ALPHABET[((b1 and 0x0F) shl 2) or (b2 ushr 6)])
                }
                if (hasB2) {
                    sb.append(ALPHABET[b2 and 0x3F])
                }
                i += 3
            }
            return sb.toString()
        }

        fun decode(input: String): ByteArray? {
            val cleaned = input.trimEnd('=')
            if (cleaned.isEmpty()) return ByteArray(0)
            val out = ByteArrayOutputStream((cleaned.length * 3) / 4)
            var buffer = 0
            var bits = 0
            for (ch in cleaned) {
                val code = ch.code
                val value = if (code < 128) DECODE_TABLE[code] else -1
                if (value < 0) return null
                buffer = (buffer shl 6) or value
                bits += 6
                if (bits >= 8) {
                    bits -= 8
                    out.write((buffer ushr bits) and 0xFF)
                }
            }
            return out.toByteArray()
        }
    }

    private data class BackupEnvelopeDto(
        val app: String = "",
        val schemaVersion: Int = 0,
        val exportedAtEpochMs: Long = 0L,
        val checksum: String = "",
        val payload: BackupPayloadDto? = null
    )

    private data class BackupPayloadDto(
        val progress: Map<String?, LevelProgressDto?>? = emptyMap(),
        val battleHistory: List<BattleRecordDto>? = emptyList(),
        val stats: PlayerStatsDto? = PlayerStatsDto(),
        val settings: AppSettingsDto? = AppSettingsDto(),
        val savedSession: SavedSessionDto? = null
    )

    private data class LevelProgressDto(
        val cleared: Boolean = false,
        val bestMoves: Int? = null,
        val bestTimeSeconds: Int? = null,
        val stars: Int = 0
    )

    private data class BattleRecordDto(
        val id: String = "",
        val levelId: Int = 0,
        val levelName: String = "",
        val moves: Int = 0,
        val optimalSteps: Int = 0,
        val elapsedSeconds: Int = 0,
        val stars: Int = 0,
        val usedAutoSolve: Boolean = false,
        val completedAtEpochMs: Long = 0L
    )

    private data class PlayerStatsDto(
        val totalGamesCompleted: Int = 0,
        val totalMovesTaken: Long = 0L,
        val totalPlaySeconds: Long = 0L,
        val perfectClears: Int = 0,
        val lastUpdatedEpochMs: Long = 0L
    )

    private data class AppSettingsDto(
        val soundEnabled: Boolean = true,
        val hapticsEnabled: Boolean = true,
        val themeMode: String = ThemeMode.PARCHMENT.name
    )

    private data class SavedSessionDto(
        val levelId: Int = 0,
        val pieces: List<PieceDto>? = emptyList(),
        val moves: Int = 0,
        val elapsedSeconds: Int = 0,
        val history: List<TurnRecordDto>? = emptyList(),
        val lastMovedPieceId: String? = null,
        val usedAutoSolve: Boolean = false,
        val savedAtEpochMs: Long = 0L
    )

    private data class PieceDto(
        val id: String = "",
        val label: String = "",
        val type: String = "",
        val col: Int = 0,
        val row: Int = 0
    )

    private data class TurnRecordDto(
        val pieceId: String = "",
        val fc: Int = 0,
        val fr: Int = 0,
        val tc: Int = 0,
        val tr: Int = 0
    )
}
