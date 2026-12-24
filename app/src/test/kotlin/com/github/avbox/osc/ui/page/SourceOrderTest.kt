package com.github.avbox.osc.ui.page

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceOrderTest {
    @Test fun edgeSpeedHasDirectionAndSaturatesOutsideViewport() {
        fun speed(y: Int) = sourceScrollSpeed(y.toFloat(), 420f, 64f)
        assertEquals(-1f, speed(-1))
        assertEquals(1f, speed(421))
        assertTrue(speed(4) < speed(48) && speed(48) < 0f)
        assertEquals(-speed(4), speed(416))
        assertEquals(0f, speed(64))
        assertEquals(0f, speed(356))
        assertEquals(0f, sourceScrollSpeed(30f, 60f, 64f))
    }

    @Test fun quickMovesOnlyReorderMatchingSlots() {
        val all = (1..7).toList()
        val results = listOf(2, 4, 6)
        assertEquals(listOf(1, 6, 3, 2, 5, 4, 7), moveSourceInResults(all, results, 6, 0))
        assertEquals(listOf(1, 4, 3, 6, 5, 2, 7), moveSourceInResults(all, results, 2, 2))
        assertEquals(listOf(1, 3, 2, 4, 5, 6, 7), moveSourceInResults(all, all, 2, 2))
        assertSame(all, moveSourceInResults(all, results, 1, 0))
        assertSame(all, moveSourceInResults(all, results, 6, 3))
        assertSame(all, moveSourceInResults(all, results, 2, 0))
    }

    @Test fun positionsAreOneBasedAndBounded() {
        assertEquals(0, sourcePosition("1", 300))
        assertEquals(299, sourcePosition("300", 300))
        for (value in listOf("", "0", "301", "-1", "9999999999999")) assertNull(sourcePosition(value, 300))
    }
}
