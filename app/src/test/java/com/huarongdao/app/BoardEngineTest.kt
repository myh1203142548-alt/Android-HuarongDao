package com.huarongdao.app

import com.huarongdao.app.engine.BoardEngine
import com.huarongdao.app.model.Direction
import com.huarongdao.app.model.GridPos
import com.huarongdao.app.model.Piece
import com.huarongdao.app.model.PieceType
import com.huarongdao.app.model.TurnRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardEngineTest {

    @Test
    fun validateLayout_validAndInvalidCases() {
        val valid = listOf(
            Piece("caocao", "曹操", PieceType.CAO_CAO, 1, 0),
            Piece("s1", "卒", PieceType.SOLDIER, 0, 0),
            Piece("guanyu", "关羽", PieceType.HORIZONTAL, 1, 2)
        )
        assertTrue(BoardEngine.validateLayout(valid))

        // Overlapping pieces
        val overlap = listOf(
            Piece("caocao", "曹操", PieceType.CAO_CAO, 1, 0),
            Piece("s1", "卒", PieceType.SOLDIER, 2, 1)
        )
        assertFalse(BoardEngine.validateLayout(overlap))

        // Out of bounds
        val outOfBounds = listOf(
            Piece("caocao", "曹操", PieceType.CAO_CAO, 3, 0)
        )
        assertFalse(BoardEngine.validateLayout(outOfBounds))

        // Missing Cao Cao
        val missingCaoCao = listOf(
            Piece("s1", "卒", PieceType.SOLDIER, 0, 0)
        )
        assertFalse(BoardEngine.validateLayout(missingCaoCao))
    }

    @Test
    fun reachability_supportsOneCellTwoCellAndLTurn() {
        // Soldier at (1, 4) with empty cells at (2, 4) and (2, 3) -> can reach (2, 4) and L-turn to (2, 3)
        val pieces = listOf(
            Piece("caocao", "曹操", PieceType.CAO_CAO, 0, 0),
            Piece("s1", "卒", PieceType.SOLDIER, 1, 4),
            Piece("v1", "张飞", PieceType.VERTICAL, 0, 3),
            Piece("h1", "关羽", PieceType.HORIZONTAL, 0, 2),
            Piece("s2", "卒", PieceType.SOLDIER, 3, 3),
            Piece("s3", "卒", PieceType.SOLDIER, 3, 4),
            Piece("s4", "卒", PieceType.SOLDIER, 1, 3)
        )
        assertTrue(BoardEngine.validateLayout(pieces))
        assertTrue(BoardEngine.canMoveOneCell(pieces, "s1", Direction.RIGHT))
        assertFalse(BoardEngine.canMoveOneCell(pieces, "s1", Direction.LEFT))
        assertFalse(BoardEngine.canMoveOneCell(pieces, "s1", Direction.UP))

        val reachable = BoardEngine.reachablePositions(pieces, "s1")
        assertTrue(GridPos(2, 4) in reachable)
        assertTrue(GridPos(2, 3) in reachable)
        assertTrue(GridPos(2, 2) in reachable)
        assertFalse(GridPos(1, 3) in reachable)

        // Straight 2-cell check: remove s4 at (1,3) so vertical slide up by 2 is possible
        val straightPieces = listOf(
            Piece("caocao", "曹操", PieceType.CAO_CAO, 0, 0),
            Piece("s1", "卒", PieceType.SOLDIER, 1, 4)
        )
        val straightReachable = BoardEngine.reachablePositions(straightPieces, "s1")
        assertTrue(GridPos(1, 2) in straightReachable)
        assertTrue(GridPos(3, 4) in straightReachable)
    }

    @Test
    fun commitTurn_coalescesSamePieceAndCancelsOnReturn() {
        var history = emptyList<TurnRecord>()
        var lastMoved: String? = null

        // First step of piece A: (1, 4) -> (2, 4)
        val r1 = BoardEngine.commitTurn(history, lastMoved, "s1", GridPos(1, 4), GridPos(2, 4))
        history = r1.first
        lastMoved = r1.second
        assertEquals(1, history.size)
        assertEquals("s1", lastMoved)
        assertEquals(TurnRecord("s1", GridPos(1, 4), GridPos(2, 4)), history.last())

        // Second consecutive step of piece A: (2, 4) -> (2, 3) => still 1 turn!
        val r2 = BoardEngine.commitTurn(history, lastMoved, "s1", GridPos(2, 4), GridPos(2, 3))
        history = r2.first
        lastMoved = r2.second
        assertEquals(1, history.size)
        assertEquals(TurnRecord("s1", GridPos(1, 4), GridPos(2, 3)), history.last())

        // Moving back to turn origin (2, 3) -> (1, 4) cancels the turn!
        val r3 = BoardEngine.commitTurn(history, lastMoved, "s1", GridPos(2, 3), GridPos(1, 4))
        history = r3.first
        lastMoved = r3.second
        assertEquals(0, history.size)
        assertNull(lastMoved)

        // Switching pieces starts a new turn
        val r4 = BoardEngine.commitTurn(history, lastMoved, "s1", GridPos(1, 4), GridPos(2, 4))
        history = r4.first
        lastMoved = r4.second
        val r5 = BoardEngine.commitTurn(history, lastMoved, "s2", GridPos(0, 4), GridPos(1, 4))
        history = r5.first
        lastMoved = r5.second
        assertEquals(2, history.size)
        assertEquals("s2", lastMoved)
    }

    @Test
    fun isWon_detectsCaoCaoAtExitOnly() {
        val wonPieces = listOf(Piece("caocao", "曹操", PieceType.CAO_CAO, 1, 3))
        assertTrue(BoardEngine.isWon(wonPieces))

        val nearLeft = listOf(Piece("caocao", "曹操", PieceType.CAO_CAO, 0, 3))
        assertFalse(BoardEngine.isWon(nearLeft))

        val nearTop = listOf(Piece("caocao", "曹操", PieceType.CAO_CAO, 1, 2))
        assertFalse(BoardEngine.isWon(nearTop))
    }
}
