package com.example

import com.example.domain.DifficultyTier
import com.example.domain.LiquidColor
import com.example.domain.TubeState
import com.example.domain.WaterSortEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaterSortEngineTest {

    @Test
    fun `boott 1000-level progression tiers and tube counts match spec`() {
        assertEquals(DifficultyTier.EASY, WaterSortEngine.difficultyForLevel(1))
        assertEquals(DifficultyTier.EASY, WaterSortEngine.difficultyForLevel(300))
        assertEquals(DifficultyTier.MEDIUM, WaterSortEngine.difficultyForLevel(301))
        assertEquals(DifficultyTier.MEDIUM, WaterSortEngine.difficultyForLevel(700))
        assertEquals(DifficultyTier.HARD, WaterSortEngine.difficultyForLevel(701))
        assertEquals(DifficultyTier.HARD, WaterSortEngine.difficultyForLevel(1000))

        assertEquals(3, WaterSortEngine.colorCountForLevel(1))
        assertEquals(2, WaterSortEngine.emptyTubeCountForLevel(1))
        assertEquals(6, WaterSortEngine.colorCountForLevel(300))
        assertEquals(9, WaterSortEngine.colorCountForLevel(700))
        assertEquals(12, WaterSortEngine.colorCountForLevel(1000))
        assertEquals(2, WaterSortEngine.emptyTubeCountForLevel(950))
        assertEquals(1, WaterSortEngine.emptyTubeCountForLevel(951))
        assertEquals(1, WaterSortEngine.emptyTubeCountForLevel(1000))
    }

    @Test
    fun `generated levels across all tiers are deterministic, valid, and playable`() {
        val sampleLevels = listOf(1, 2, 10, 76, 300, 301, 500, 700, 701, 950, 951, 1000)
        for (level in sampleLevels) {
            val tubes = WaterSortEngine.generateLevel(level)
            val params = WaterSortEngine.paramsForLevel(level)
            assertEquals(params.colorCount + params.emptyCount, tubes.size)
            assertFalse("Level $level should not start solved", WaterSortEngine.isSolved(tubes))
            assertTrue("Level $level should have meaningful moves", WaterSortEngine.hasAnyMeaningfulMove(tubes))

            // Deterministic check
            assertEquals(tubes, WaterSortEngine.generateLevel(level))

            val counts = tubes.flatMap { it.segments }.groupingBy { it }.eachCount()
            assertEquals(params.colorCount, counts.size)
            counts.values.forEach { count -> assertEquals(TubeState.CAPACITY, count) }
        }

        // Verify solver finds a valid hint on early levels
        assertNotNull(WaterSortEngine.findHintMove(WaterSortEngine.generateLevel(1)))
        assertNotNull(WaterSortEngine.findHintMove(WaterSortEngine.generateLevel(5)))
    }

    @Test
    fun `pour and undo preserve exact state symmetry`() {
        val initial = listOf(
            TubeState(0, listOf(LiquidColor.CORAL, LiquidColor.CYAN, LiquidColor.CYAN)),
            TubeState(1, listOf(LiquidColor.GOLD, LiquidColor.CYAN)),
            TubeState(2, emptyList())
        )

        val move = WaterSortEngine.calculatePourMove(initial, 0, 1)
        assertNotNull(move)
        assertEquals(2, move!!.count)
        assertEquals(LiquidColor.CYAN, move.color)

        val afterPour = WaterSortEngine.applyMove(initial, move)
        assertEquals(listOf(LiquidColor.CORAL), afterPour[0].segments)
        assertEquals(
            listOf(LiquidColor.GOLD, LiquidColor.CYAN, LiquidColor.CYAN, LiquidColor.CYAN),
            afterPour[1].segments
        )

        val afterUndo = WaterSortEngine.undoMove(afterPour, move)
        assertEquals(initial, afterUndo)
    }

    @Test
    fun `detects solved and stuck boards accurately`() {
        val solved = listOf(
            TubeState(0, List(4) { LiquidColor.CORAL }),
            TubeState(1, List(4) { LiquidColor.CYAN }),
            TubeState(2, emptyList())
        )
        assertTrue(WaterSortEngine.isSolved(solved))

        val stuck = listOf(
            TubeState(0, listOf(LiquidColor.CORAL, LiquidColor.CYAN, LiquidColor.GOLD, LiquidColor.EMERALD)),
            TubeState(1, listOf(LiquidColor.CYAN, LiquidColor.GOLD, LiquidColor.EMERALD, LiquidColor.CORAL))
        )
        assertFalse(WaterSortEngine.isSolved(stuck))
        assertFalse(WaterSortEngine.hasAnyMeaningfulMove(stuck))
    }
}
