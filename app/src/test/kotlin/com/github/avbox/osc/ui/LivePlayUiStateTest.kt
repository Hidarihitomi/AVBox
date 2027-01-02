package com.github.avbox.osc.ui

import com.github.avbox.osc.player.core.PlayState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LivePlayUiStateTest {

    @Test
    fun isFullBox_followsFullScreenWhenNotRotating() {
        assertFalse(LivePageFrame(fullScreen = false, rotating = false, landscapeNow = true).isFullBox)
        assertTrue(LivePageFrame(fullScreen = true, rotating = false, landscapeNow = false).isFullBox)
    }

    @Test
    fun isFullBox_followsLandscapeWhileRotating() {
        assertTrue(LivePageFrame(fullScreen = true, rotating = true, landscapeNow = true).isFullBox)
        assertFalse(LivePageFrame(fullScreen = true, rotating = true, landscapeNow = false).isFullBox)
    }

    @Test
    fun exitInFreeLandscapeImmediatelyRestoresList() {
        val vm = LivePlayViewModel()
        vm.setLandscapeNow(true)
        vm.setFullscreen(true)
        vm.setFullscreen(false, awaitingRotation = true)
        assertTrue(vm.state.value.frame.isFullBox)
        vm.setFullscreen(false)
        assertFalse(vm.state.value.frame.rotating)
        assertFalse(vm.state.value.frame.isFullBox)
    }

    @Test
    fun returnToLiveReleasesSelectedEpisodeWithoutDroppingChannel() {
        val vm = LivePlayViewModel()
        vm.updateEpg { it.copy(channelName = "A", lookBackIndex = 3, canCatchup = true) }
        vm.updateTimeshift { LiveTimeshiftUi(120, 1000, isShiyi = true, isBackState = true) }
        vm.finishCatchup()
        assertEquals(-1, vm.state.value.epg.lookBackIndex)
        assertEquals("A", vm.state.value.epg.channelName)
        assertTrue(vm.state.value.epg.canCatchup)
        assertEquals(LiveTimeshiftUi(), vm.state.value.timeshift)
    }

    @Test
    fun frameUpdates_keepOtherSlices() {
        val vm = LivePlayViewModel()
        vm.updateFrame { it.copy(pageState = PageState.READY, fullScreen = true) }
        vm.updateOverlay { it.copy(visible = true, timeText = "12:00") }
        vm.updatePlayer { it.copy(playState = PlayState.PLAYING) }
        vm.updateTimeshift { it.copy(isBackState = true) }
        val state = vm.state.value
        assertEquals(PageState.READY, state.frame.pageState)
        assertTrue(state.frame.fullScreen)
        assertTrue(state.overlay.visible)
        assertEquals("12:00", state.overlay.timeText)
        assertEquals(PlayState.PLAYING, state.player.playState)
        assertTrue(state.timeshift.isBackState)
        assertEquals(emptyList<LiveListRow>(), state.channelList.rows)
    }

    @Test
    fun passwordDialogTarget_roundTripsThroughState() {
        val vm = LivePlayViewModel()
        vm.updatePasswordDialogTarget(3 to 5)
        assertEquals(3 to 5, vm.state.value.passwordDialogTarget)
        vm.updatePasswordDialogTarget(null)
        assertEquals(null, vm.state.value.passwordDialogTarget)
    }

    @Test
    fun channelInfoAndEpgSlicesAreIndependent() {
        val vm = LivePlayViewModel()
        vm.updateChannelInfo(ChannelInfoUi(name = "CCTV1", num = 1))
        vm.updateEpg { it.copy(channelName = "CCTV1", canCatchup = true) }
        assertEquals("CCTV1", vm.state.value.channelInfo.name)
        assertEquals("CCTV1", vm.state.value.epg.channelName)
        assertTrue(vm.state.value.epg.canCatchup)
    }
}
