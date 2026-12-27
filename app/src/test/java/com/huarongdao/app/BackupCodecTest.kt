package com.huarongdao.app

import com.huarongdao.app.data.BackupCodec
import com.huarongdao.app.data.BackupDecodeResult
import com.huarongdao.app.engine.BoardEngine
import com.huarongdao.app.model.AppSettings
import com.huarongdao.app.model.BattleRecord
import com.huarongdao.app.model.GameBackupData
import com.huarongdao.app.model.GridPos
import com.huarongdao.app.model.LevelCatalog
import com.huarongdao.app.model.LevelProgress
import com.huarongdao.app.model.PlayerStats
import com.huarongdao.app.model.SavedSession
import com.huarongdao.app.model.ThemeMode
import com.huarongdao.app.model.TurnRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BackupCodecTest {

    private fun sampleBackup(): GameBackupData {
        val level1 = LevelCatalog.getById(1)
        val movedPieces = BoardEngine.applyMove(level1.pieces, "s3", GridPos(1, 4))
        return GameBackupData(
            progressMap = mapOf(
                1 to LevelProgress(cleared = true, bestMoves = 9, bestTimeSeconds = 22, stars = 3),
                19 to LevelProgress(cleared = true, bestMoves = 88, bestTimeSeconds = 305, stars = 2)
            ),
            battleHistory = listOf(
                BattleRecord(
                    id = "1700000002_19_88",
                    levelId = 19,
                    levelName = "横刀立马",
                    moves = 88,
                    optimalSteps = 81,
                    elapsedSeconds = 305,
                    stars = 2,
                    usedAutoSolve = false,
                    completedAtEpochMs = 1_700_000_002_000L
                ),
                BattleRecord(
                    id = "1700000001_1_9",
                    levelId = 1,
                    levelName = "初出茅庐",
                    moves = 9,
                    optimalSteps = 9,
                    elapsedSeconds = 22,
                    stars = 3,
                    usedAutoSolve = false,
                    completedAtEpochMs = 1_700_000_001_000L
                )
            ),
            stats = PlayerStats(
                totalGamesCompleted = 2,
                totalMovesTaken = 97L,
                totalPlaySeconds = 327L,
                perfectClears = 1,
                lastUpdatedEpochMs = 1_700_000_002_000L
            ),
            settings = AppSettings(
                soundEnabled = false,
                hapticsEnabled = true,
                themeMode = ThemeMode.ROSEWOOD
            ),
            savedSession = SavedSession(
                levelId = 1,
                pieces = movedPieces,
                moves = 1,
                elapsedSeconds = 12,
                history = listOf(TurnRecord("s3", GridPos(0, 4), GridPos(1, 4))),
                lastMovedPieceId = "s3",
                usedAutoSolve = false,
                savedAtEpochMs = 1_700_000_003_000L
            )
        )
    }

    @Test
    fun jsonRoundTrip_preservesAllFields() {
        val original = sampleBackup()
        val exportTime = 1_700_000_100_000L
        val json = BackupCodec.encodeToJson(original, exportedAtEpochMs = exportTime)

        val result = BackupCodec.decodeAny(json)
        assertTrue("Expected Success, got $result", result is BackupDecodeResult.Success)
        val success = result as BackupDecodeResult.Success
        assertEquals(exportTime, success.exportedAtEpochMs)
        assertEquals(original.progressMap, success.data.progressMap)
        assertEquals(original.battleHistory, success.data.battleHistory)
        assertEquals(original.stats, success.data.stats)
        assertEquals(original.settings, success.data.settings)
        assertEquals(original.savedSession, success.data.savedSession)
    }

    @Test
    fun transferCodeRoundTrip_handlesInjectedWhitespace() {
        val original = sampleBackup()
        val exportTime = 1_700_000_200_000L
        val code = BackupCodec.encodeToTransferCode(original, exportedAtEpochMs = exportTime)
        assertTrue(code.startsWith(BackupCodec.CODE_PREFIX))

        // Inject line breaks and spaces like a chat app would
        val wrapped = code.chunked(32).joinToString("\n  ")
        val result = BackupCodec.decodeAny("  $wrapped\n")
        assertTrue("Expected Success, got $result", result is BackupDecodeResult.Success)
        val success = result as BackupDecodeResult.Success
        assertEquals(exportTime, success.exportedAtEpochMs)
        assertEquals(original.progressMap, success.data.progressMap)
        assertEquals(original.battleHistory, success.data.battleHistory)
        assertEquals(original.stats, success.data.stats)
        assertEquals(original.settings, success.data.settings)
        assertEquals(original.savedSession, success.data.savedSession)
    }

    @Test
    fun decodeAny_rejectsTamperedWrongAppAndMalformedInputs() {
        val original = sampleBackup()
        val json = BackupCodec.encodeToJson(original, 1_700_000_300_000L)

        // Tamper JSON payload without updating checksum
        val tamperedJson = json.replace("\"stars\": 3", "\"stars\": 1")
        val tamperedResult = BackupCodec.decodeAny(tamperedJson)
        assertTrue(tamperedResult is BackupDecodeResult.Error)

        // Tamper transfer code
        val code = BackupCodec.encodeToTransferCode(original, 1_700_000_300_000L)
        val mid = code.length / 2
        val flippedChar = if (code[mid] == 'A') 'B' else 'A'
        val tamperedCode = code.substring(0, mid) + flippedChar + code.substring(mid + 1)
        assertTrue(BackupCodec.decodeAny(tamperedCode) is BackupDecodeResult.Error)

        // Wrong app id
        val wrongAppJson = json.replace("\"huarongdao\"", "\"otherapp\"")
        assertTrue(BackupCodec.decodeAny(wrongAppJson) is BackupDecodeResult.Error)

        // Empty and garbage inputs
        assertTrue(BackupCodec.decodeAny("") is BackupDecodeResult.Error)
        assertTrue(BackupCodec.decodeAny("   \n  ") is BackupDecodeResult.Error)
        assertTrue(BackupCodec.decodeAny("not json at all") is BackupDecodeResult.Error)
        assertTrue(BackupCodec.decodeAny("HRD1:%%%invalid%%%") is BackupDecodeResult.Error)
    }

    @Test
    fun merge_keepsBestRecordsDeduplicatesAndIsIdempotent() {
        val local = sampleBackup()
        val level2 = LevelCatalog.getById(2)
        val incoming = GameBackupData(
            progressMap = mapOf(
                1 to LevelProgress(cleared = true, bestMoves = 12, bestTimeSeconds = 18, stars = 2),
                2 to LevelProgress(cleared = true, bestMoves = 13, bestTimeSeconds = 30, stars = 3)
            ),
            battleHistory = listOf(
                // Duplicate of local record
                local.battleHistory.first(),
                BattleRecord(
                    id = "1700000009_2_13",
                    levelId = 2,
                    levelName = "声东击西",
                    moves = 13,
                    optimalSteps = 13,
                    elapsedSeconds = 30,
                    stars = 3,
                    usedAutoSolve = false,
                    completedAtEpochMs = 1_700_000_009_000L
                )
            ),
            stats = PlayerStats(
                totalGamesCompleted = 5,
                totalMovesTaken = 120L,
                totalPlaySeconds = 400L,
                perfectClears = 2,
                lastUpdatedEpochMs = 1_700_000_009_000L
            ),
            settings = AppSettings(soundEnabled = true, hapticsEnabled = false, themeMode = ThemeMode.PARCHMENT),
            savedSession = SavedSession(
                levelId = 2,
                pieces = level2.pieces,
                moves = 2,
                elapsedSeconds = 19,
                history = emptyList(),
                lastMovedPieceId = null,
                usedAutoSolve = false,
                savedAtEpochMs = 1_700_000_010_000L
            )
        )

        val merged = BackupCodec.merge(local, incoming)

        // Level 1: keeps better moves (9), better time (18), max stars (3)
        assertEquals(
            LevelProgress(cleared = true, bestMoves = 9, bestTimeSeconds = 18, stars = 3),
            merged.progressMap[1]
        )
        // Level 2 & 19 both present
        assertNotNull(merged.progressMap[2])
        assertNotNull(merged.progressMap[19])
        // Deduplicated history has 3 items (19, 1, 2), newest first
        assertEquals(3, merged.battleHistory.size)
        assertEquals("1700000009_2_13", merged.battleHistory.first().id)
        // Local settings preserved during merge
        assertEquals(local.settings, merged.settings)
        // Newer savedSession wins
        assertEquals(2, merged.savedSession?.levelId)
        assertEquals(1_700_000_010_000L, merged.savedSession?.savedAtEpochMs)
        // Stats take maxOf
        assertEquals(5, merged.stats.totalGamesCompleted)
        assertEquals(120L, merged.stats.totalMovesTaken)
        assertEquals(400L, merged.stats.totalPlaySeconds)
        assertEquals(2, merged.stats.perfectClears)

        // Re-merging same incoming is 100% idempotent
        val reMerged = BackupCodec.merge(merged, incoming)
        assertEquals(merged, reMerged)
    }

    @Test
    fun base64Url_roundTripAcrossEdgeLengths() {
        val rng = Random(42)
        val lengths = listOf(0, 1, 2, 3, 4, 255, 1024)
        for (len in lengths) {
            val bytes = rng.nextBytes(len)
            val encoded = BackupCodec.Base64Url.encode(bytes)
            assertTrue("Should not contain +", '+' !in encoded)
            assertTrue("Should not contain /", '/' !in encoded)
            val decoded = BackupCodec.Base64Url.decode(encoded)
            assertNotNull("Decode failed for length $len", decoded)
            assertTrue("Mismatch for length $len", bytes.contentEquals(decoded!!))
        }
    }
}
