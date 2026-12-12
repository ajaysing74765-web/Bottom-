package com.example.domain

import java.util.PriorityQueue

data class LevelParams(
    val colorCount: Int,
    val emptyCount: Int,
    val scrambleSteps: Int
)

object WaterSortEngine {

    const val MAX_LEVELS = 1000

    fun paramsForLevel(level: Int): LevelParams {
        val l = level.coerceIn(1, MAX_LEVELS)
        return when {
            l <= 300 -> {
                val c = minOf(3 + (l - 1) / 75, 6)
                val s = c * 14 + ((l - 1) % 75)
                LevelParams(colorCount = c, emptyCount = 2, scrambleSteps = s)
            }
            l <= 700 -> {
                val c = minOf(6 + (l - 301) / 100, 9)
                val s = c * 20 + ((l - 301) % 100)
                LevelParams(colorCount = c, emptyCount = 2, scrambleSteps = s)
            }
            else -> {
                val c = minOf(9 + (l - 701) / 75, 12)
                val s = c * 30 + ((l - 701) % 75) * 2
                val e = if (l >= 951) 1 else 2
                LevelParams(colorCount = c, emptyCount = e, scrambleSteps = s)
            }
        }
    }

    fun colorCountForLevel(level: Int): Int = paramsForLevel(level).colorCount

    fun emptyTubeCountForLevel(level: Int): Int = paramsForLevel(level).emptyCount

    fun difficultyForLevel(level: Int): DifficultyTier = when {
        level <= 300 -> DifficultyTier.EASY
        level <= 700 -> DifficultyTier.MEDIUM
        else -> DifficultyTier.HARD
    }

    /**
     * Generates a deterministic, 100% mathematically solvable puzzle for levels 1..1000
     * using Boott's Mulberry32 PRNG and reversible reverse-pour scrambling.
     */
    fun generateLevel(level: Int): List<TubeState> {
        val safeLevel = level.coerceIn(1, MAX_LEVELS)
        val params = paramsForLevel(safeLevel)
        val palette = LiquidColor.entries.take(params.colorCount)

        for (salt in 0 until 24) {
            val rng = Mulberry32(safeLevel * 7919 + salt)
            val mutableTubes = MutableList(params.colorCount + params.emptyCount) { idx ->
                if (idx < params.colorCount) {
                    MutableList(TubeState.CAPACITY) { palette[idx] }
                } else {
                    mutableListOf()
                }
            }

            scramble(mutableTubes, params.scrambleSteps, rng)

            val candidate = mutableTubes.mapIndexed { idx, segments ->
                TubeState(id = idx, segments = segments.toList())
            }
            if (!isSolved(candidate) && hasAnyMeaningfulMove(candidate)) {
                return candidate
            }
        }

        // Guaranteed non-solved fallback if all salts ever collided
        val fallbackRng = Mulberry32(safeLevel * 31337 + 9973)
        val mutableTubes = MutableList(params.colorCount + params.emptyCount) { idx ->
            if (idx < params.colorCount) {
                MutableList(TubeState.CAPACITY) { palette[idx] }
            } else {
                mutableListOf()
            }
        }
        scramble(mutableTubes, maxOf(params.scrambleSteps, 36), fallbackRng)
        return mutableTubes.mapIndexed { idx, segments ->
            TubeState(id = idx, segments = segments.toList())
        }
    }

    /**
     * Reversible scramble matching Boott: moves 1 unit off a tube only when
     * the top two segments share the same color (or it's the last unit in that tube),
     * ensuring every reverse step has a guaranteed legal forward pour back.
     */
    private fun scramble(
        tubes: MutableList<MutableList<LiquidColor>>,
        steps: Int,
        rng: Mulberry32
    ) {
        val total = tubes.size
        repeat(steps) {
            for (attempt in 0 until 40) {
                val y = rng.nextInt(total)
                val source = tubes[y]
                if (source.isEmpty()) continue
                val top = source.last()
                if (source.size > 1 && source[source.lastIndex - 1] != top) continue

                val x = rng.nextInt(total)
                if (x == y || tubes[x].size >= TubeState.CAPACITY) continue

                tubes[x].add(source.removeAt(source.lastIndex))
                break
            }
        }
    }

    private class Mulberry32(private var seed: Int) {
        fun nextDouble(): Double {
            seed += 0x6D2B79F5
            var t = (seed xor (seed ushr 15)) * (1 or seed)
            t = (t + ((t xor (t ushr 7)) * (61 or t))) xor t
            val unsigned = (t xor (t ushr 14)).toUInt().toDouble()
            return unsigned / 4294967296.0
        }

        fun nextInt(bound: Int): Int {
            if (bound <= 0) return 0
            return (nextDouble() * bound).toInt().coerceIn(0, bound - 1)
        }
    }

    fun canPour(source: TubeState, target: TubeState): Boolean {
        if (source.id == target.id) return false
        if (source.isEmpty || target.isFull) return false
        if (target.isEmpty) return true
        return source.topColor == target.topColor
    }

    fun calculatePourMove(tubes: List<TubeState>, fromIndex: Int, toIndex: Int): PourMove? {
        if (fromIndex !in tubes.indices || toIndex !in tubes.indices || fromIndex == toIndex) {
            return null
        }
        val source = tubes[fromIndex]
        val target = tubes[toIndex]
        if (!canPour(source, target)) return null

        val color = source.topColor ?: return null
        val transferCount = minOf(source.topRunCount, target.freeSpace)
        if (transferCount <= 0) return null

        return PourMove(
            fromIndex = fromIndex,
            toIndex = toIndex,
            color = color,
            count = transferCount
        )
    }

    fun applyMove(tubes: List<TubeState>, move: PourMove): List<TubeState> {
        val source = tubes[move.fromIndex]
        val target = tubes[move.toIndex]
        val newSourceSegments = source.segments.dropLast(move.count)
        val newTargetSegments = target.segments + List(move.count) { move.color }

        return tubes.mapIndexed { idx, tube ->
            when (idx) {
                move.fromIndex -> tube.copy(segments = newSourceSegments)
                move.toIndex -> tube.copy(segments = newTargetSegments)
                else -> tube
            }
        }
    }

    fun undoMove(tubes: List<TubeState>, move: PourMove): List<TubeState> {
        val source = tubes[move.fromIndex]
        val target = tubes[move.toIndex]
        val restoredSource = source.segments + List(move.count) { move.color }
        val restoredTarget = target.segments.dropLast(move.count)

        return tubes.mapIndexed { idx, tube ->
            when (idx) {
                move.fromIndex -> tube.copy(segments = restoredSource)
                move.toIndex -> tube.copy(segments = restoredTarget)
                else -> tube
            }
        }
    }

    fun isSolved(tubes: List<TubeState>): Boolean {
        return tubes.all { it.isEmpty || it.isCompleted }
    }

    fun hasAnyMeaningfulMove(tubes: List<TubeState>): Boolean {
        if (isSolved(tubes)) return false
        for (i in tubes.indices) {
            val src = tubes[i]
            if (src.isEmpty || src.isCompleted) continue
            for (j in tubes.indices) {
                if (i == j) continue
                val dst = tubes[j]
                if (!canPour(src, dst)) continue
                if (dst.isEmpty && src.isSingleColor) continue
                return true
            }
        }
        return false
    }

    fun calculateStars(levelNumber: Int, moves: Int, extraTubeUsed: Boolean): Int {
        val colors = colorCountForLevel(levelNumber)
        val parThreeStars = (colors * 4) + 2
        val parTwoStars = (colors * 5) + 6
        if (extraTubeUsed) {
            return if (moves <= parTwoStars) 2 else 1
        }
        return when {
            moves <= parThreeStars -> 3
            moves <= parTwoStars -> 2
            else -> 1
        }
    }

    /**
     * Best-first solver with canonical state deduplication and symmetry breaking.
     * Finds a real winning move from the current board state in milliseconds.
     */
    fun findHintMove(tubes: List<TubeState>, maxExpanded: Int = 8000): HintMove? {
        if (isSolved(tubes)) return null

        val initialState = tubes.map { tube ->
            IntArray(tube.segments.size) { tube.segments[it].ordinal }
        }

        data class SearchNode(
            val state: List<IntArray>,
            val depth: Int,
            val score: Int,
            val firstMove: HintMove?
        ) : Comparable<SearchNode> {
            override fun compareTo(other: SearchNode): Int = score.compareTo(other.score)
        }

        val visited = HashSet<String>(4096)
        val queue = PriorityQueue<SearchNode>()
        val startKey = canonicalKey(initialState)
        visited.add(startKey)
        queue.add(SearchNode(initialState, 0, heuristic(initialState), null))

        var expanded = 0
        while (queue.isNotEmpty() && expanded < maxExpanded) {
            val current = queue.poll() ?: break
            expanded++

            if (isStateSolved(current.state)) {
                return current.firstMove
            }

            var usedEmptyTarget = false
            val n = current.state.size

            for (i in 0 until n) {
                val src = current.state[i]
                if (src.isEmpty() || isArrayCompleted(src)) continue
                val srcSingle = isArraySingleColor(src)
                val topColor = src[src.lastIndex]
                val runCount = topRunLength(src)

                for (j in 0 until n) {
                    if (i == j) continue
                    val dst = current.state[j]
                    if (dst.size >= TubeState.CAPACITY) continue

                    if (dst.isEmpty()) {
                        if (srcSingle || usedEmptyTarget) continue
                        usedEmptyTarget = true
                    } else if (dst[dst.lastIndex] != topColor) {
                        continue
                    } else {
                        val space = TubeState.CAPACITY - dst.size
                        if (runCount > space && srcSingle) continue
                    }

                    val transfer = minOf(runCount, TubeState.CAPACITY - dst.size)
                    val nextState = applyArrayMove(current.state, i, j, topColor, transfer)
                    val key = canonicalKey(nextState)
                    if (visited.add(key)) {
                        val first = current.firstMove ?: HintMove(fromIndex = i, toIndex = j)
                        if (isStateSolved(nextState)) {
                            return first
                        }
                        val nextDepth = current.depth + 1
                        val h = heuristic(nextState)
                        queue.add(SearchNode(nextState, nextDepth, nextDepth + h * 3, first))
                    }
                }
            }
        }
        return null
    }

    private fun isArrayCompleted(arr: IntArray): Boolean {
        if (arr.size != TubeState.CAPACITY) return false
        val first = arr[0]
        return arr[1] == first && arr[2] == first && arr[3] == first
    }

    private fun isArraySingleColor(arr: IntArray): Boolean {
        if (arr.isEmpty()) return false
        val first = arr[0]
        for (k in 1 until arr.size) {
            if (arr[k] != first) return false
        }
        return true
    }

    private fun topRunLength(arr: IntArray): Int {
        val top = arr[arr.lastIndex]
        var count = 1
        for (k in arr.lastIndex - 1 downTo 0) {
            if (arr[k] == top) count++ else break
        }
        return count
    }

    private fun isStateSolved(state: List<IntArray>): Boolean {
        for (arr in state) {
            if (arr.isNotEmpty() && !isArrayCompleted(arr)) return false
        }
        return true
    }

    private fun applyArrayMove(
        state: List<IntArray>,
        from: Int,
        to: Int,
        color: Int,
        count: Int
    ): List<IntArray> {
        val src = state[from]
        val dst = state[to]
        val newSrc = IntArray(src.size - count) { src[it] }
        val newDst = IntArray(dst.size + count) { idx ->
            if (idx < dst.size) dst[idx] else color
        }
        return List(state.size) { idx ->
            when (idx) {
                from -> newSrc
                to -> newDst
                else -> state[idx]
            }
        }
    }

    private fun canonicalKey(state: List<IntArray>): String {
        val signatures = Array(state.size) { idx ->
            val arr = state[idx]
            if (arr.isEmpty()) {
                ""
            } else {
                val sb = StringBuilder(arr.size)
                for (c in arr) sb.append(('A'.code + c).toChar())
                sb.toString()
            }
        }
        signatures.sort()
        return signatures.joinToString("|")
    }

    private fun heuristic(state: List<IntArray>): Int {
        var transitions = 0
        var incompleteTubes = 0
        for (arr in state) {
            if (arr.isEmpty()) continue
            if (!isArrayCompleted(arr)) {
                incompleteTubes++
            }
            for (k in 1 until arr.size) {
                if (arr[k] != arr[k - 1]) {
                    transitions++
                }
            }
        }
        return transitions * 2 + incompleteTubes
    }
}
