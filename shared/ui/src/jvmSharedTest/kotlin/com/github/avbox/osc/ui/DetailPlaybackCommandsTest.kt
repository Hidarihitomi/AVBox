package com.github.avbox.osc.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetailPlaybackCommandsTest {

    @Test
    fun freeOrientationDoesNotWaitForRotationEvenInLandscape() {
        val (full, rotating) = DetailPlaybackCommands.exitFullScreenState(DetailPlaybackFacts(landscape = true))
        assertFalse(full)
        assertFalse(rotating)
    }

    @Test
    fun exitFromLandscapeRotatesBackWhenPortraitIsRequired() {
        val (full, rotating) = DetailPlaybackCommands.exitFullScreenState(
            DetailPlaybackFacts(landscape = true, returnToPortrait = true),
        )
        assertFalse(full)
        assertTrue(rotating)
    }

    @Test
    fun exitFromPortraitDoesNotRotate() {
        val (full, rotating) = DetailPlaybackCommands.exitFullScreenState(DetailPlaybackFacts(landscape = false))
        assertFalse(full)
        assertFalse(rotating)
    }
}
