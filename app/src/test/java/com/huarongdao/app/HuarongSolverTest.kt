package com.huarongdao.app

import com.huarongdao.app.engine.BoardEngine
import com.huarongdao.app.engine.HuarongSolver
import com.huarongdao.app.model.GridPos
import com.huarongdao.app.model.LevelCatalog
import com.huarongdao.app.model.Piece
import com.huarongdao.app.model.PieceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HuarongSolverTest {

    @Test
    fun allLevels_areValidUniqueSolvableAndHaveExactOptimalSteps() {
        assertEquals(24, LevelCatalog.levels.size)
        val seenKeys = HashSet<Long>()
        val report = StringBuilder("\n=== LEVEL SOLVER REPORT ===\n")
        var anyMismatch = false
        var anyUnsolved = false
        var prevSteps = 0

        for ((index, level) in LevelCatalog.levels.withIndex()) {
            assertEquals("Level id should be sequential", index + 1, level.id)
            assertTrue("Level ${level.id} (${level.name}) layout invalid", BoardEngine.validateLayout(level.pieces))

            val key = HuarongSolver.encodeCanonical(level.pieces)
            assertTrue("Level ${level.id} (${level.name}) duplicates another level", seenKeys.add(key))

            val solution = HuarongSolver.solve(level.pieces)
            report.append("Level ${level.id} [${level.tier.name}] ${level.name}: catalog=${level.optimalSteps}, solved=${solution?.size}\n")
            if (solution == null) {
                anyUnsolved = true
                continue
            }

            assertTrue(
                "Level ${level.id} optimalSteps (${solution.size}) should be >= previous ($prevSteps)",
                solution.size >= prevSteps
            )
            prevSteps = solution.size

            var board = level.pieces
            for ((idx, step) in solution.withIndex()) {
                val piece = board.find { it.col == step.fromCol && it.row == step.fromRow }
                assertNotNull("Step $idx in level ${level.id}: no piece at (${step.fromCol},${step.fromRow})", piece)
                val target = GridPos(step.toCol, step.toRow)
                val reachable = BoardEngine.reachablePositions(board, piece!!.id)
                assertTrue(
                    "Step $idx in level ${level.id}: ${piece.id} cannot reach $target from ${piece.pos}",
                    target in reachable
                )
                board = BoardEngine.applyMove(board, piece.id, target)
            }
            assertTrue("Level ${level.id} replay did not reach win state", BoardEngine.isWon(board))

            if (level.optimalSteps != solution.size) {
                anyMismatch = true
            }
        }

        println(report.toString())
        assertTrue("Some levels unsolvable or optimalSteps mismatch:\n$report", !anyUnsolved && !anyMismatch)
    }

    @Test
    fun hengDaoLiMa_solvesInExact81Steps() {
        val hengDaoLiMa = LevelCatalog.levels.firstOrNull { it.name == "横刀立马" }
        assertNotNull("横刀立马 must exist in LevelCatalog", hengDaoLiMa)
        val solution = HuarongSolver.solve(hengDaoLiMa!!.pieces)
        assertNotNull(solution)
        assertEquals(81, solution!!.size)
    }

    @Test
    fun solveNextMove_andAlreadyWonBehavior() {
        val wonBoard = listOf(Piece("caocao", "曹操", PieceType.CAO_CAO, 1, 3))
        assertEquals(0, HuarongSolver.solve(wonBoard)?.size)

        val l1 = LevelCatalog.getById(1).pieces
        val next = HuarongSolver.solveNextMove(l1)
        assertNotNull(next)
        val (move, remaining) = next!!
        assertEquals(LevelCatalog.getById(1).optimalSteps, remaining)
        val piece = l1.first { it.col == move.fromCol && it.row == move.fromRow }
        val moved = BoardEngine.applyMove(l1, piece.id, GridPos(move.toCol, move.toRow))
        val nextSolution = HuarongSolver.solve(moved)
        assertNotNull(nextSolution)
        assertEquals(remaining - 1, nextSolution!!.size)

        // Exact position from emulator test: move s3 from (0,4) to (1,4)
        val afterS3 = BoardEngine.applyMove(l1, "s3", GridPos(1, 4))
        assertTrue(BoardEngine.validateLayout(afterS3))
        val afterS3Sol = HuarongSolver.solve(afterS3)
        assertNotNull("Expected afterS3 to be solvable with default maxStates!", afterS3Sol)
        assertWinReplay(afterS3, afterS3Sol!!)

        // 3-move wandered position in sparse Level 1
        var wandered = afterS3
        wandered = BoardEngine.applyMove(wandered, "s4", GridPos(2, 4))
        wandered = BoardEngine.applyMove(wandered, "guanyu", GridPos(1, 3))
        val wanderedSol = HuarongSolver.solve(wandered)
        assertNotNull("Expected wandered sparse board to be solvable with default maxStates!", wanderedSol)
        assertWinReplay(wandered, wanderedSol!!)
    }

    private fun assertWinReplay(start: List<Piece>, steps: List<com.huarongdao.app.model.MoveStep>) {
        var board = start
        for ((idx, step) in steps.withIndex()) {
            val piece = board.find { it.col == step.fromCol && it.row == step.fromRow }
            assertNotNull("Step $idx: no piece at (${step.fromCol},${step.fromRow})", piece)
            val target = GridPos(step.toCol, step.toRow)
            assertTrue(
                "Step $idx: ${piece!!.id} cannot reach $target from ${piece.pos}",
                target in BoardEngine.reachablePositions(board, piece.id)
            )
            board = BoardEngine.applyMove(board, piece.id, target)
        }
        assertTrue("Replay did not reach win state", BoardEngine.isWon(board))
    }
}
