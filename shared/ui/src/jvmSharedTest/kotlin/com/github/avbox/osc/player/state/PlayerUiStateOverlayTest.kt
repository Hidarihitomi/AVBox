package com.github.avbox.osc.player.state

import com.github.avbox.osc.bean.CastVideo
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.player_anime4k_title
import com.github.avbox.osc.player.effect.PictureEffectUnavailableReason
import com.github.avbox.osc.player.effect.PicturePreset
import com.github.avbox.osc.player.effect.PictureProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerUiStateOverlayTest {

    @Test
    fun dismissingTrackPreviewAndConfirmingOriginalLeavePlaybackAlone() {
        val state = PlayerUiState()
        val dialog = SelectDialogState("Track", listOf("A", "B"), 0, confirmOnSubmit = true) {
            error("Unexpected track change")
        }
        state.openSelectDialog(dialog)
        val preview = PendingTrackSelection(dialog)
        preview.select(1)
        assertEquals(1, preview.index)
        state.dismissSelectDialog()
        assertNull(state.selectDialog)
        val reopened = PendingTrackSelection(dialog)
        assertEquals(0, reopened.index)
        reopened.select(1)
        reopened.select(0)
        reopened.confirm()
    }

    @Test
    fun onlyLastValidTrackCommitsOnce() {
        val applied = mutableListOf<Int>()
        val dialog = SelectDialogState("Track", listOf("A", "B"), -1, confirmOnSubmit = true) { applied.add(it) }
        PendingTrackSelection(dialog).confirm()
        val preview = PendingTrackSelection(dialog)
        preview.select(0)
        preview.select(1)
        preview.select(2)
        assertTrue(applied.isEmpty())
        preview.confirm()
        preview.confirm()
        assertEquals(listOf(1), applied)
    }

    private fun pictureParams() = PictureParamsState(
        preset = PicturePreset.Original,
        tuning = PictureProfile(),
        unavailableReason = PictureEffectUnavailableReason.None,
        anime4kTierText = Res.string.player_anime4k_title,
        anime4kEnabled = false,
        anime4kUnavailable = false,
        anime4kSharpen = 0f,
        anime4kDeblur = false,
        onAnime4kToggled = {},
        onAnime4kSharpenChanged = {},
        onAnime4kDeblurToggled = {},
        onPresetSelected = {},
        onTuningChanged = {},
        onReset = {},
        onCompareChanged = {},
    )

    private fun paramsSheet() = ParamsSheetState(
        speed = ParamsChoice(emptyList(), 0) {},
        player = ParamsChoice(emptyList(), 0) {},
        scale = ParamsChoice(emptyList(), 0) {},
        picture = pictureParams(),
        timeStartText = "",
        timeEndText = "",
        onSetTimeStart = {},
        onSetTimeEnd = {},
        onResetTime = {},
        onSearchDanmu = null,
    )

    @Test
    fun clearOverlays_closesEveryOverlay() {
        val state = PlayerUiState()
        state.openSelectDialog(SelectDialogState("选择", listOf("A"), 0) {})
        state.openParamsSheet(paramsSheet())
        state.openDanmuSettingSheet(DanmuSettingSheetState(onOpenSearch = {}))
        state.openDanmuSearchSheet(DanmuSearchSheetState("第1集", "片名") {})
        state.openSubtitleSheet(
            SubtitleSheetState(
                exoInternal = false,
                hasInternal = false,
                onSelectInternal = {},
                onSelectLocal = {},
                onSelectRemote = {},
            ),
        )
        state.openSubtitleSearchSheet(SubtitleSearchSheetState("片名") { _, _ -> })
        state.openCastSheet(CastSheetState(CastVideo("http://example.com/v.mp4", "片名", null, 0L)) {})
        state.episodeSheetOpen = true
        assertTrue(state.overlayPanelOpen)

        state.clearOverlays()

        assertFalse(state.overlayPanelOpen)
        assertNull(state.selectDialog)
        assertNull(state.paramsSheet)
        assertNull(state.danmuSettingSheet)
        assertNull(state.danmuSearchSheet)
        assertNull(state.subtitleSheet)
        assertNull(state.subtitleSearchSheet)
        assertNull(state.castSheet)
        assertFalse(state.episodeSheetOpen)
    }

    @Test
    fun clearOverlays_keepsParamsTab() {
        val state = PlayerUiState()
        state.selectParamsTab(ParamsTab.Picture)

        state.clearOverlays()

        assertEquals(ParamsTab.Picture, state.paramsTab)
    }
}
