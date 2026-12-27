package com.huarongdao.app.engine

import com.huarongdao.app.model.MoveStep
import com.huarongdao.app.model.Piece
import com.huarongdao.app.model.PieceType
import kotlin.math.abs

object HuarongSolver {
    private const val COLS = BoardEngine.COLS
    private const val ROWS = BoardEngine.ROWS
    private const val CELLS = COLS * ROWS

    // 3-bit canonical codes per board cell (total 60 bits in Long; bit 63 always 0)
    private const val CODE_EMPTY = 0L
    private const val CODE_CAO = 1L
    private const val CODE_H_LEFT = 2L
    private const val CODE_H_RIGHT = 3L
    private const val CODE_V_TOP = 4L
    private const val CODE_V_BOTTOM = 5L
    private const val CODE_SOLDIER = 6L

    private const val TYPE_CAO = 0
    private const val TYPE_H = 1
    private const val TYPE_V = 2
    private const val TYPE_S = 3

    private val TYPE_WIDTH = intArrayOf(2, 2, 1, 1)
    private val TYPE_HEIGHT = intArrayOf(2, 1, 2, 1)

    // Precompute 20-bit occupancy masks and 60-bit clear/set masks per (type, topLeftPos)
    private val OCC_MASKS = Array(4) { IntArray(CELLS) }
    private val CLEAR_MASKS = Array(4) { LongArray(CELLS) { -1L } }
    private val SET_MASKS = Array(4) { LongArray(CELLS) }

    init {
        for (pos in 0 until CELLS) {
            val c = pos and 3
            val r = pos ushr 2

            // 2x2 Cao Cao
            if (c <= 2 && r <= 3) {
                val cells = intArrayOf(pos, pos + 1, pos + 4, pos + 5)
                var occ = 0
                var clear = 0L
                var set = 0L
                for (cell in cells) {
                    occ = occ or (1 shl cell)
                    val shift = cell * 3
                    clear = clear or (7L shl shift)
                    set = set or (CODE_CAO shl shift)
                }
                OCC_MASKS[TYPE_CAO][pos] = occ
                CLEAR_MASKS[TYPE_CAO][pos] = clear.inv()
                SET_MASKS[TYPE_CAO][pos] = set
            }

            // 2x1 Horizontal
            if (c <= 2) {
                val c0 = pos
                val c1 = pos + 1
                OCC_MASKS[TYPE_H][pos] = (1 shl c0) or (1 shl c1)
                CLEAR_MASKS[TYPE_H][pos] = ((7L shl (c0 * 3)) or (7L shl (c1 * 3))).inv()
                SET_MASKS[TYPE_H][pos] = (CODE_H_LEFT shl (c0 * 3)) or (CODE_H_RIGHT shl (c1 * 3))
            }

            // 1x2 Vertical
            if (r <= 3) {
                val c0 = pos
                val c1 = pos + 4
                OCC_MASKS[TYPE_V][pos] = (1 shl c0) or (1 shl c1)
                CLEAR_MASKS[TYPE_V][pos] = ((7L shl (c0 * 3)) or (7L shl (c1 * 3))).inv()
                SET_MASKS[TYPE_V][pos] = (CODE_V_TOP shl (c0 * 3)) or (CODE_V_BOTTOM shl (c1 * 3))
            }

            // 1x1 Soldier
            OCC_MASKS[TYPE_S][pos] = 1 shl pos
            CLEAR_MASKS[TYPE_S][pos] = (7L shl (pos * 3)).inv()
            SET_MASKS[TYPE_S][pos] = CODE_SOLDIER shl (pos * 3)
        }
    }

    fun encodeCanonical(pieces: List<Piece>): Long {
        var key = 0L
        for (piece in pieces) {
            val pos = piece.row * COLS + piece.col
            val typeIdx = when (piece.type) {
                PieceType.CAO_CAO -> TYPE_CAO
                PieceType.HORIZONTAL -> TYPE_H
                PieceType.VERTICAL -> TYPE_V
                PieceType.SOLDIER -> TYPE_S
            }
            key = key or SET_MASKS[typeIdx][pos]
        }
        return key
    }

    fun solve(pieces: List<Piece>, maxStates: Int = 120_000): List<MoveStep>? {
        if (!BoardEngine.validateLayout(pieces)) return null
        if (BoardEngine.isWon(pieces)) return emptyList()

        val startKey = encodeCanonical(pieces)
        return when (val bfs = solveBfs(startKey, maxStates)) {
            is BfsOutcome.Solved -> bfs.steps
            BfsOutcome.Exhausted -> null
            BfsOutcome.LimitReached -> solveWeightedAStar(startKey, maxStates)
        }
    }

    fun solveNextMove(pieces: List<Piece>): Pair<MoveStep, Int>? {
        val solution = solve(pieces) ?: return null
        if (solution.isEmpty()) return null
        return solution.first() to solution.size
    }

    private sealed class BfsOutcome {
        class Solved(val steps: List<MoveStep>) : BfsOutcome()
        data object Exhausted : BfsOutcome()
        data object LimitReached : BfsOutcome()
    }

    private fun solveBfs(startKey: Long, maxStates: Int): BfsOutcome {
        val visited = LongOpenHashSet(32_768)
        visited.add(startKey)

        val states = LongBuffer(16_384)
        val parents = IntBuffer(16_384)
        val moves = IntBuffer(16_384)

        states.add(startKey)
        parents.add(-1)
        moves.add(0)

        val piecePos = IntArray(16)
        val pieceType = IntArray(16)
        val localQueue = IntArray(CELLS)

        var head = 0
        while (head < states.size) {
            val key = states[head]
            forEachNextState(key, piecePos, pieceType, localQueue) { nextKey, type, startPos, np ->
                if (visited.add(nextKey)) {
                    val nextIdx = states.size
                    states.add(nextKey)
                    parents.add(head)
                    moves.add(packMove(startPos, np))
                    if (type == TYPE_CAO && np == 13) {
                        return BfsOutcome.Solved(reconstructPath(nextIdx, parents, moves))
                    }
                    if (states.size >= maxStates) {
                        return BfsOutcome.LimitReached
                    }
                }
            }
            head++
        }
        return BfsOutcome.Exhausted
    }

    private fun solveWeightedAStar(startKey: Long, maxStates: Int): List<MoveStep>? {
        val visited = LongOpenHashSet(32_768)
        visited.add(startKey)

        val states = LongBuffer(16_384)
        val parents = IntBuffer(16_384)
        val moves = IntBuffer(16_384)
        val gScores = IntBuffer(16_384)
        val heap = MinScoreHeap(16_384)

        states.add(startKey)
        parents.add(-1)
        moves.add(0)
        gScores.add(0)
        heap.push(stateIdx = 0, fScore = heuristic(startKey) * 3)

        val piecePos = IntArray(16)
        val pieceType = IntArray(16)
        val localQueue = IntArray(CELLS)

        while (heap.isNotEmpty()) {
            val head = heap.pop()
            val key = states[head]
            val nextG = gScores[head] + 1

            forEachNextState(key, piecePos, pieceType, localQueue) { nextKey, type, startPos, np ->
                if (visited.add(nextKey)) {
                    val nextIdx = states.size
                    states.add(nextKey)
                    parents.add(head)
                    moves.add(packMove(startPos, np))
                    gScores.add(nextG)
                    if (type == TYPE_CAO && np == 13) {
                        return reconstructPath(nextIdx, parents, moves)
                    }
                    if (states.size >= maxStates) {
                        return null
                    }
                    val fScore = nextG * 2 + heuristic(nextKey) * 3
                    heap.push(stateIdx = nextIdx, fScore = fScore)
                }
            }
        }
        return null
    }

    private fun heuristic(key: Long): Int {
        var caoCol = 1
        var caoRow = 0
        var seenCao = false

        for (idx in 0 until CELLS) {
            val code = (key ushr (idx * 3)) and 7L
            if (code == CODE_CAO && !seenCao) {
                seenCao = true
                caoCol = idx and 3
                caoRow = idx ushr 2
                break
            }
        }

        var exitBlockers = 0
        for (idx in 0 until CELLS) {
            val code = (key ushr (idx * 3)) and 7L
            if (code != CODE_EMPTY && code != CODE_CAO) {
                val c = idx and 3
                val r = idx ushr 2
                val inExitZone = c in 1..2 && r in 3..4
                val belowCao = c in caoCol..(caoCol + 1) && r > caoRow + 1
                if (inExitZone || belowCao) {
                    exitBlockers++
                }
            }
        }

        val manhattan = abs(caoCol - 1) + abs(caoRow - 3)
        return manhattan * 3 + exitBlockers * 2
    }

    private inline fun forEachNextState(
        key: Long,
        piecePos: IntArray,
        pieceType: IntArray,
        localQueue: IntArray,
        onCandidate: (nextKey: Long, type: Int, startPos: Int, nextPos: Int) -> Unit
    ) {
        var occ = 0
        var count = 0
        var seenCao = false

        for (idx in 0 until CELLS) {
            val code = (key ushr (idx * 3)) and 7L
            if (code != CODE_EMPTY) {
                occ = occ or (1 shl idx)
                when (code) {
                    CODE_CAO -> if (!seenCao) {
                        seenCao = true
                        piecePos[count] = idx
                        pieceType[count] = TYPE_CAO
                        count++
                    }
                    CODE_H_LEFT -> {
                        piecePos[count] = idx
                        pieceType[count] = TYPE_H
                        count++
                    }
                    CODE_V_TOP -> {
                        piecePos[count] = idx
                        pieceType[count] = TYPE_V
                        count++
                    }
                    CODE_SOLDIER -> {
                        piecePos[count] = idx
                        pieceType[count] = TYPE_S
                        count++
                    }
                }
            }
        }

        for (p in 0 until count) {
            val startPos = piecePos[p]
            val type = pieceType[p]
            val maxCol = COLS - TYPE_WIDTH[type]
            val maxRow = ROWS - TYPE_HEIGHT[type]
            val baseOcc = occ and OCC_MASKS[type][startPos].inv()
            val baseKey = key and CLEAR_MASKS[type][startPos]
            val occMaskArr = OCC_MASKS[type]
            val setMaskArr = SET_MASKS[type]

            var localVisited = 1 shl startPos
            localQueue[0] = startPos
            var lHead = 0
            var lTail = 1

            while (lHead < lTail) {
                val cur = localQueue[lHead++]
                val c = cur and 3
                val r = cur ushr 2

                for (dir in 0..3) {
                    val np = when (dir) {
                        0 -> if (c > 0) cur - 1 else -1
                        1 -> if (c < maxCol) cur + 1 else -1
                        2 -> if (r > 0) cur - 4 else -1
                        else -> if (r < maxRow) cur + 4 else -1
                    }
                    if (np < 0) continue
                    val bit = 1 shl np
                    if ((localVisited and bit) == 0 && (baseOcc and occMaskArr[np]) == 0) {
                        localVisited = localVisited or bit
                        localQueue[lTail++] = np
                        val nextKey = baseKey or setMaskArr[np]
                        onCandidate(nextKey, type, startPos, np)
                    }
                }
            }
        }
    }

    private fun packMove(fromPos: Int, toPos: Int): Int {
        return (fromPos shl 8) or toPos
    }

    private fun reconstructPath(
        goalIdx: Int,
        parents: IntBuffer,
        moves: IntBuffer
    ): List<MoveStep> {
        val reversed = ArrayList<MoveStep>()
        var idx = goalIdx
        while (idx > 0) {
            val packed = moves[idx]
            val fromPos = packed ushr 8
            val toPos = packed and 0xFF
            reversed.add(
                MoveStep(
                    fromCol = fromPos and 3,
                    fromRow = fromPos ushr 2,
                    toCol = toPos and 3,
                    toRow = toPos ushr 2
                )
            )
            idx = parents[idx]
        }
        reversed.reverse()
        return reversed
    }

    private class MinScoreHeap(initialCapacity: Int) {
        private var indices = IntArray(initialCapacity)
        private var scores = IntArray(initialCapacity)
        private var size = 0

        fun isNotEmpty(): Boolean = size > 0

        fun push(stateIdx: Int, fScore: Int) {
            if (size == indices.size) {
                val newCap = indices.size shl 1
                indices = indices.copyOf(newCap)
                scores = scores.copyOf(newCap)
            }
            var i = size++
            while (i > 0) {
                val parent = (i - 1) ushr 1
                if (scores[parent] <= fScore) break
                indices[i] = indices[parent]
                scores[i] = scores[parent]
                i = parent
            }
            indices[i] = stateIdx
            scores[i] = fScore
        }

        fun pop(): Int {
            val top = indices[0]
            val lastIdx = --size
            if (lastIdx > 0) {
                val movedIndex = indices[lastIdx]
                val movedScore = scores[lastIdx]
                var i = 0
                val half = lastIdx ushr 1
                while (i < half) {
                    var child = (i shl 1) + 1
                    val right = child + 1
                    if (right < lastIdx && scores[right] < scores[child]) {
                        child = right
                    }
                    if (movedScore <= scores[child]) break
                    indices[i] = indices[child]
                    scores[i] = scores[child]
                    i = child
                }
                indices[i] = movedIndex
                scores[i] = movedScore
            }
            return top
        }
    }

    private class LongOpenHashSet(initialCapacity: Int) {
        private var table = LongArray(initialCapacity) { -1L }
        private var mask = initialCapacity - 1
        private var size = 0

        fun add(key: Long): Boolean {
            if ((size + 1) * 2 >= table.size) {
                rehash()
            }
            var slot = mix64(key) and mask
            while (true) {
                val existing = table[slot]
                if (existing == -1L) {
                    table[slot] = key
                    size++
                    return true
                }
                if (existing == key) return false
                slot = (slot + 1) and mask
            }
        }

        private fun rehash() {
            val old = table
            val newCap = old.size shl 1
            table = LongArray(newCap) { -1L }
            mask = newCap - 1
            for (k in old) {
                if (k != -1L) {
                    var slot = mix64(k) and mask
                    while (table[slot] != -1L) {
                        slot = (slot + 1) and mask
                    }
                    table[slot] = k
                }
            }
        }

        private fun mix64(x: Long): Int {
            var h = x
            h = (h xor (h ushr 33)) * -0xae502812aa7333L
            h = (h xor (h ushr 33)) * -0x3b314601e57a13adL
            h = h xor (h ushr 33)
            return h.toInt()
        }
    }

    private class LongBuffer(initialCapacity: Int) {
        private var data = LongArray(initialCapacity)
        var size = 0
            private set

        fun add(value: Long) {
            if (size == data.size) {
                data = data.copyOf(data.size shl 1)
            }
            data[size++] = value
        }

        operator fun get(index: Int): Long = data[index]
    }

    private class IntBuffer(initialCapacity: Int) {
        private var data = IntArray(initialCapacity)
        var size = 0
            private set

        fun add(value: Int) {
            if (size == data.size) {
                data = data.copyOf(data.size shl 1)
            }
            data[size++] = value
        }

        operator fun get(index: Int): Int = data[index]
    }
}
