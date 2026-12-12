package com.example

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
    fun `generated levels 1 through 10 are valid and solver-verifiable`() {
        for (level in 1..10) {
            val tubes = WaterSortEngine.generateLevel(level)
            val expectedColors = WaterSortEngine.colorCountForLevel(level)
            assertEquals(expectedColors + 2, tubes.size)
            assertFalse("Level $level should not start solved", WaterSortEngine.isSolved(tubes))
            assertTrue("Level $level should have meaningful moves", WaterSortEngine.hasAnyMeaningfulMove(tubes))

            val counts = tubes.flatMap { it.segments }.groupingBy { it }.eachCount()
            assertEquals(expectedColors, counts.size)
            counts.values.forEach { count -> assertEquals(TubeState.CAPACITY, count) }

            val hint = WaterSortEngine.findHintMove(tubes)
            assertNotNull("Level $level should return a valid solver hint", hint)
        }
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
