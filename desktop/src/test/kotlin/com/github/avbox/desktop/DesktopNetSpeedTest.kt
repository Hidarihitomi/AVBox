package com.github.avbox.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopNetSpeedTest {

    @Test
    fun totalReceivedBytesIsPlausible() {
        val total = DesktopNetSpeed.readTotalBytes()
        if (System.getProperty("os.name").startsWith("Windows", ignoreCase = true)) {
            assertNotNull(total)
            assertEquals(0L, requireNotNull(total) / UPPER_BOUND)
            assertTrue("total=$total", requireNotNull(total) > 0L)
        } else {
            assertNull(total)
            assertEquals(0L, DesktopNetSpeed.sample())
        }
    }

    @Test
    fun sampleStaysNonNegativeAndBounded() {
        DesktopNetSpeed.sample()
        Thread.sleep(SAMPLE_GAP_MS)
        val rate = DesktopNetSpeed.sample()
        assertTrue("rate=$rate", rate >= 0L)
        assertTrue("rate=$rate", rate < UPPER_BOUND)
    }

    private companion object {

        private const val SAMPLE_GAP_MS = 100L

        private const val UPPER_BOUND = 10_000_000_000_000L
    }
}
