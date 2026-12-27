package com.huarongdao.app.engine

import com.huarongdao.app.model.Direction
import com.huarongdao.app.model.GridPos
import com.huarongdao.app.model.Piece
import com.huarongdao.app.model.PieceType
import com.huarongdao.app.model.TurnRecord
import kotlin.math.max

object BoardEngine {
    const val COLS = 4
    const val ROWS = 5
    val GOAL_POS = GridPos(1, 3)

    fun pieceBitMask(col: Int, row: Int, width: Int, height: Int): Int {
        var mask = 0
        for (r in row until (row + height)) {
            for (c in col until (col + width)) {
                mask = mask or (1 shl (r * COLS + c))
            }
        }
        return mask
    }

    fun buildOccupancyMask(pieces: List<Piece>, excludePieceId: String? = null): Int {
        var mask = 0
        for (piece in pieces) {
            if (piece.id == excludePieceId) continue
            mask = mask or pieceBitMask(piece.col, piece.row, piece.width, piece.height)
        }
        return mask
    }

    fun validateLayout(pieces: List<Piece>): Boolean {
        if (pieces.isEmpty()) return false
        val ids = HashSet<String>(pieces.size)
        var caoCaoCount = 0
        var occupied = 0

        for (piece in pieces) {
            if (!ids.add(piece.id)) return false
            if (piece.col < 0 || piece.row < 0) return false
            if (piece.col + piece.width > COLS || piece.row + piece.height > ROWS) return false
            if (piece.type == PieceType.CAO_CAO) caoCaoCount++

            val mask = pieceBitMask(piece.col, piece.row, piece.width, piece.height)
            if ((occupied and mask) != 0) return false
            occupied = occupied or mask
        }

        return caoCaoCount == 1
    }

    fun canPlace(col: Int, row: Int, width: Int, height: Int, occupiedMask: Int): Boolean {
        if (col < 0 || row < 0 || col + width > COLS || row + height > ROWS) return false
        val mask = pieceBitMask(col, row, width, height)
        return (occupiedMask and mask) == 0
    }

    fun canMoveOneCell(pieces: List<Piece>, pieceId: String, direction: Direction): Boolean {
        val piece = pieces.find { it.id == pieceId } ?: return false
        val occupied = buildOccupancyMask(pieces, excludePieceId = pieceId)
        return canPlace(
            col = piece.col + direction.dCol,
            row = piece.row + direction.dRow,
            width = piece.width,
            height = piece.height,
            occupiedMask = occupied
        )
    }

    fun reachablePaths(pieces: List<Piece>, pieceId: String): Map<GridPos, List<GridPos>> {
        val piece = pieces.find { it.id == pieceId } ?: return emptyMap()
        val occupied = buildOccupancyMask(pieces, excludePieceId = pieceId)
        val start = piece.pos
        val queue = ArrayDeque<GridPos>()
        val paths = LinkedHashMap<GridPos, List<GridPos>>()

        queue.addLast(start)
        paths[start] = emptyList()

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            val currentPath = paths.getValue(current)

            for (dir in Direction.entries) {
                val nc = current.col + dir.dCol
                val nr = current.row + dir.dRow
                val next = GridPos(nc, nr)
                if (next !in paths && canPlace(nc, nr, piece.width, piece.height, occupied)) {
                    paths[next] = currentPath + next
                    queue.addLast(next)
                }
            }
        }

        paths.remove(start)
        return paths
    }

    fun reachablePositions(pieces: List<Piece>, pieceId: String): Set<GridPos> {
        return reachablePaths(pieces, pieceId).keys
    }

    fun applyMove(pieces: List<Piece>, pieceId: String, target: GridPos): List<Piece> {
        return pieces.map { piece ->
            if (piece.id == pieceId) piece.copy(col = target.col, row = target.row) else piece
        }
    }

    fun pieceAt(pieces: List<Piece>, col: Int, row: Int): Piece? {
        return pieces.find { piece ->
            col in piece.col until (piece.col + piece.width) &&
                row in piece.row until (piece.row + piece.height)
        }
    }

    fun isWon(pieces: List<Piece>): Boolean {
        val caoCao = pieces.find { it.type == PieceType.CAO_CAO } ?: return false
        return caoCao.col == GOAL_POS.col && caoCao.row == GOAL_POS.row
    }

    /**
     * Classic Klotski turn coalescing:
     * Moving the same piece consecutively without moving another piece counts as 1 turn.
     * Sliding it back to the starting position of the current turn cancels the turn.
     */
    fun commitTurn(
        history: List<TurnRecord>,
        lastMovedPieceId: String?,
        pieceId: String,
        from: GridPos,
        to: GridPos
    ): Pair<List<TurnRecord>, String?> {
        if (from == to) return history to lastMovedPieceId

        if (pieceId == lastMovedPieceId && history.isNotEmpty() && history.last().pieceId == pieceId) {
            val prev = history.last()
            return if (to == prev.from) {
                history.dropLast(1) to null
            } else {
                val updated = history.toMutableList()
                updated[updated.lastIndex] = TurnRecord(pieceId, prev.from, to)
                updated to pieceId
            }
        }

        val updated = history + TurnRecord(pieceId, from, to)
        return updated to pieceId
    }

    fun calculateStars(moves: Int, optimalSteps: Int, usedAutoSolve: Boolean): Int {
        if (usedAutoSolve) return 1
        val threeStarLimit = optimalSteps + max(3, (optimalSteps * 0.15).toInt())
        val twoStarLimit = max(optimalSteps + 6, (optimalSteps * 1.5).toInt())
        return when {
            moves <= threeStarLimit -> 3
            moves <= twoStarLimit -> 2
            else -> 1
        }
    }
}
