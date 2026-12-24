package com.github.avbox.osc.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DetailPlaybackPolicyTest {

    private fun decide(
        entry: DetailPlaybackEntry,
        preference: DetailPlayEntryMode = DetailPlayEntryMode.Fullscreen,
        resumable: Boolean = false,
    ) = DetailPlaybackPolicy.plan(entry, preference, resumable)

    @Test
    fun playCapsuleEntersFullScreenWhenExplicitlyPreferred() {
        val plan = decide(DetailPlaybackEntry.PlayCapsule)
        assertTrue(plan.startPlayback)
        assertEquals(DetailPlayMode.Fullscreen, plan.targetMode)
        assertFalse(plan.stopPlayback)
    }

    @Test
    fun playCapsuleEntersInlineWhenPreferred() {
        val plan = decide(DetailPlaybackEntry.PlayCapsule, DetailPlayEntryMode.Inline)
        assertTrue(plan.startPlayback)
        assertEquals(DetailPlayMode.Inline, plan.targetMode)
        assertFalse(plan.stopPlayback)
    }

    @Test
    fun episodeEntryFollowsPreference() {
        val fullscreen = decide(DetailPlaybackEntry.Episode)
        assertTrue(fullscreen.startPlayback)
        assertEquals(DetailPlayMode.Fullscreen, fullscreen.targetMode)

        val inline = decide(DetailPlaybackEntry.Episode, DetailPlayEntryMode.Inline)
        assertTrue(inline.startPlayback)
        assertEquals(DetailPlayMode.Inline, inline.targetMode)
    }

    @Test
    fun lineAndCastNeverStartOrChangeMode() {
        for (entry in listOf(DetailPlaybackEntry.Line, DetailPlaybackEntry.Cast)) {
            val plan = decide(entry)
            assertFalse(plan.startPlayback)
            assertNull(plan.targetMode)
            assertFalse(plan.stopPlayback)
        }
    }

    @Test
    fun exitFullscreenStopsAndReturnsToDetail() {
        val plan = decide(DetailPlaybackEntry.ExitFullscreen)
        assertTrue(plan.stopPlayback)
        assertFalse(plan.startPlayback)
        assertEquals(DetailPlayMode.Detail, plan.targetMode)
    }

    @Test
    fun rollbackResumesOnlyWhenPlaybackWasRunning() {
        val notPlaying = decide(DetailPlaybackEntry.SwitchRollback)
        assertFalse(notPlaying.startPlayback)
        assertNull(notPlaying.targetMode)

        val wasPlaying = decide(DetailPlaybackEntry.SwitchRollback, resumable = true)
        assertTrue(wasPlaying.startPlayback)
        assertNull(wasPlaying.targetMode)
    }

    @Test
    fun musicReturnResumesOwnedPlaybackWithoutModeChange() {
        val resumed = decide(DetailPlaybackEntry.MusicReturn, resumable = true)
        assertTrue(resumed.startPlayback)
        assertNull(resumed.targetMode)

        val nothingToResume = decide(DetailPlaybackEntry.MusicReturn)
        assertFalse(nothingToResume.startPlayback)
        assertNull(nothingToResume.targetMode)
    }

    @Test
    fun onlyExitFullscreenStopsPlayback() {
        for (entry in DetailPlaybackEntry.entries) {
            for (resumable in listOf(false, true)) {
                val plan = decide(entry, resumable = resumable)
                if (entry == DetailPlaybackEntry.ExitFullscreen) {
                    assertTrue("$entry 应停播", plan.stopPlayback)
                } else {
                    assertFalse("$entry 不应停播", plan.stopPlayback)
                }
            }
        }
    }

    @Test
    fun onlyPlayEntriesChangeMode() {
        for (entry in DetailPlaybackEntry.entries) {
            val plan = decide(entry, resumable = true)
            val expectedMode = when (entry) {
                DetailPlaybackEntry.PlayCapsule,
                DetailPlaybackEntry.Episode -> DetailPlayMode.Fullscreen
                DetailPlaybackEntry.ExitFullscreen -> DetailPlayMode.Detail
                else -> null
            }
            assertEquals("$entry 目标模式", expectedMode, plan.targetMode)
        }
    }

    @Test
    fun missingAndInvalidPreferenceDefaultToInline() {
        assertEquals(DetailPlayMode.Inline, DetailPlaybackPolicy.plan(DetailPlaybackEntry.Episode).targetMode)
        assertEquals(DetailPlayMode.Inline, DetailPlaybackPolicy.plan(DetailPlaybackEntry.PlayCapsule).targetMode)
        assertEquals(DetailPlayEntryMode.Fullscreen, DetailPlayEntryMode.from(0))
        assertEquals(DetailPlayEntryMode.Inline, DetailPlayEntryMode.from(1))
        assertEquals(DetailPlayEntryMode.Inline, DetailPlayEntryMode.from(-1))
        assertEquals(DetailPlayEntryMode.Inline, DetailPlayEntryMode.from(2))
    }

    @Test
    fun doubleClickForcesFullscreenWithoutRestartingTheCurrentEpisode() {
        for (preference in DetailPlayEntryMode.entries) {
            for (alreadyPlaying in listOf(false, true)) {
                val plan = DetailPlaybackPolicy.episodePlan(preference, true, alreadyPlaying)
                assertEquals(DetailPlayMode.Fullscreen, plan.targetMode)
                assertEquals(!alreadyPlaying, plan.startPlayback)
                assertFalse(plan.stopPlayback)
            }
        }
    }

    @Test
    fun singleClickRetainsPreferenceAndReplayBehavior() {
        for (preference in DetailPlayEntryMode.entries) {
            val plan = DetailPlaybackPolicy.episodePlan(preference, false, true)
            assertTrue(plan.startPlayback)
            assertEquals(
                if (preference == DetailPlayEntryMode.Inline) DetailPlayMode.Inline else DetailPlayMode.Fullscreen,
                plan.targetMode,
            )
        }
    }

    @Test
    fun inlineGateOnlyAllowsPortraitPhones() {
        val preference = DetailPlayEntryMode.Inline
        assertEquals(
            DetailPlayEntryMode.Inline,
            DetailInlineGate.effectivePreference(preference, smallestWidthDp = 360, portrait = true),
        )
        assertEquals(
            DetailPlayEntryMode.Fullscreen,
            DetailInlineGate.effectivePreference(preference, smallestWidthDp = 360, portrait = false),
        )
        assertEquals(
            DetailPlayEntryMode.Fullscreen,
            DetailInlineGate.effectivePreference(preference, smallestWidthDp = 600, portrait = true),
        )
        assertEquals(
            DetailPlayEntryMode.Fullscreen,
            DetailInlineGate.effectivePreference(preference, smallestWidthDp = 800, portrait = false),
        )
    }

    @Test
    fun inlineGateNeverOverridesFullscreenPreference() {
        assertEquals(
            DetailPlayEntryMode.Fullscreen,
            DetailInlineGate.effectivePreference(DetailPlayEntryMode.Fullscreen, smallestWidthDp = 360, portrait = true),
        )
    }
}
