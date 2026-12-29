package com.github.avbox.osc.player.danmu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DanmuMatchTest {
    @Test
    fun numbersAreNotSubstringsOrConcatenatedWithOtherMetadata() {
        assertFalse(DanmuMatch.sameEpisode("1", "第10集", 10))
        assertFalse(DanmuMatch.sameEpisode("01", "第101集", -1))
        assertTrue(DanmuMatch.sameEpisode("01", "第1集", -1))
        assertTrue(DanmuMatch.sameEpisode("第2季第3集", "S02E03", 3))
        assertEquals(3, DanmuMatch.number("第2季第03集 1080P"))
        assertEquals(3, DanmuMatch.number("S02E03"))
        assertEquals(-1, DanmuMatch.number("1080P"))
        assertFalse(DanmuMatch.sameEpisode("第2集", "第2集", 12))
    }

    @Test
    fun rejectDifferentWorksAndSeasons() {
        assertFalse(DanmuMatch.sameShow("Example", "01", "Example II"))
        assertFalse(DanmuMatch.sameShow("Example 第二季", "01", "Example"))
        assertTrue(DanmuMatch.sameShow("Example 第二季", "01", "Example S02"))
        assertFalse(DanmuMatch.sameShow("Example", "S02E01", "Example S01"))
        assertTrue(DanmuMatch.sameShow("Example", "S02E01", "Example 第二季"))
    }
}
