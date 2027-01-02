package com.github.avbox.osc.ui.player

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.onNodeWithContentDescription
import com.github.avbox.osc.player.core.PlayState
import com.github.avbox.osc.ui.theme.LocalThemeAccent
import com.github.avbox.osc.ui.theme.ThemeAccent
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.common_pause
import com.github.avbox.shared.ui.resources.common_play
import org.jetbrains.compose.resources.stringResource
import org.robolectric.annotation.GraphicsMode
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.down
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.up
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.ui.ComposeTestActivity
import com.github.avbox.osc.player.state.PlayerActions
import com.github.avbox.osc.player.state.PlayerUiState
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.player.gesture.VideoGestureActions
import com.github.avbox.osc.player.gesture.VideoGestureHandler
import com.github.avbox.osc.player.gesture.VideoGestureSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestApplication::class)
class PlayerControlsAnimationWiringTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComposeTestActivity>()

    private class NoopActions : PlayerActions {
        var playPause = 0
        override fun toggleControls() = Unit
        override fun keepControlsAlive() = Unit
        override fun onNextClicked() = Unit
        override fun onPreClicked() = Unit
        override fun onPlayPauseClicked() { playPause++ }
        override fun onScaleClicked() = Unit
        override fun onScaleLongClicked() = Unit
        override fun onSpeedClicked() = Unit
        override fun onSpeedLongClicked() = Unit
        override fun onPlayerClicked() = Unit
        override fun onPlayerLongClicked() = Unit
        override fun onTimeStartClicked() = Unit
        override fun onTimeStartLongClicked() = Unit
        override fun onTimeEndClicked() = Unit
        override fun onTimeEndLongClicked() = Unit
        override fun onTimeResetClicked() = Unit
        override fun onEpisodeClicked() = Unit
        override fun onCastClicked() = Unit
        override fun onSubtitleClicked() = Unit
        override fun onAudioTrackClicked() = Unit
        override fun onVideoTrackClicked() = Unit
        override fun onDanmuSettingClicked() = Unit
        override fun onDanmuSettingLongClicked() = Unit
        override fun onDanmuSearchClicked() = Unit
        override fun onDanmuSearchLongClicked() = Unit
        override fun onRotateClicked() = Unit
        override fun onParamsClicked() = Unit
        override fun onInfoOsdClicked() = Unit
        override fun onBackClicked() = Unit
        override fun onLockClicked() = Unit
        override fun onParseSelected(position: Int) = Unit
        var seekStarts = 0
        val previews = mutableListOf<Int>()
        val commits = mutableListOf<Int>()
        override fun onSeekStarted() { seekStarts++ }
        override fun onSeekPreview(progress: Int) { previews += progress }
        override fun onSeekFinished(progress: Int) { commits += progress }
        override fun onSeekCancelled() = Unit
        override fun onSeekStep(dir: Int) = Unit
        override fun onSeekRelative(deltaMs: Long) = Unit
        override fun refreshSystemInfo() = Unit
        override fun hideSeekHint() = Unit
        override fun hideSlideHint() = Unit
    }

    private class Recorder : VideoGestureActions {
        val calls = mutableListOf<String>()
        override fun inPlayback(): Boolean = true
        override fun onSingleTap() { calls += "singleTap" }
        override fun onDoubleTapTogglePlay() { calls += "doubleTap" }
        override fun onLongPressStart() { calls += "longPressStart" }
        override fun onLongPressEnd() { calls += "longPressEnd" }
        override fun onSeekPreview(totalDeltaX: Float) { calls += "seekPreview" }
        override fun onSeekCommit() { calls += "seekCommit" }
        override fun onSeekCancel() { calls += "seekCancel" }
        override fun onBrightnessSlide(totalDeltaY: Float) { calls += "brightness" }
        override fun onVolumeSlide(totalDeltaY: Float) { calls += "volume" }
    }

    private fun alwaysClaim(): (IntSize, Float) -> VideoGestureSession = { _, _ ->
        VideoGestureSession(
            inPlayback = true,
            canChangePosition = true,
            enableInNormal = true,
            fullScreen = true,
            locked = false,
            previewMode = false,
            paused = false,
            gestureEnabled = true,
            verticalSlidingDisabled = false,
            width = 1000,
            height = 600,
            screenWidth = 1000,
            edge = false,
        )
    }

    private fun composeBottomOverlay(
        state: PlayerUiState,
        actions: PlayerActions,
        recorder: Recorder,
    ) {
        val handler = VideoGestureHandler(recorder)
        rule.setContent {
            Box(
                Modifier
                    .fillMaxSize()
                    .testTag("overlay")
                    .videoGestureLayer(
                        handler = handler,
                        sessionProvider = alwaysClaim(),
                        onTapPending = { handler.markSingleTapConfirmed() },
                    ),
            ) {
                PlayerSlideVisibility(
                    visible = state.controlsVisible,
                    fromTop = false,
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    Box(Modifier.padding(bottom = 8.dp)) {
                        PlayerBottomBar(state, actions)
                    }
                }
            }
        }
    }

    private fun settle() {
        rule.mainClock.advanceTimeBy(1000)
        rule.waitForIdle()
    }

    private fun tapBottomBand() {
        rule.onNodeWithTag("overlay").performTouchInput {
            down(Offset(centerX, bottom - 40f))
            up()
        }
        settle()
    }

    @Test
    fun hiddenControlsKeepTheBottomBandClickable() {
        val state = PlayerUiState()
        val recorder = Recorder()
        state.updateControlsVisible(false)
        composeBottomOverlay(state, NoopActions(), recorder)
        settle()
        tapBottomBand()
        assertTrue(
            "控件收起时底部区域必须仍能唤出控件, 实际派发: ${recorder.calls}",
            recorder.calls.contains("singleTap"),
        )
    }

    @Test
    fun shownControlsDoNotLeakTheBottomBandToTheGestureLayer() {
        val state = PlayerUiState()
        val recorder = Recorder()
        state.updateControlsVisible(true)
        composeBottomOverlay(state, NoopActions(), recorder)
        settle()
        recorder.calls.clear()
        tapBottomBand()
        assertTrue(
            "控件在屏时不该再派发单击唤出, 实际派发: ${recorder.calls}",
            recorder.calls.none { it == "singleTap" },
        )
    }

    @Test
    fun collapsingControlsMovesTheBarOffScreen() {
        val state = PlayerUiState()
        state.updateControlsVisible(true)
        composeBottomOverlay(state, NoopActions(), Recorder())
        settle()
        rule.onNodeWithTag(TRANSPORT_PLAY_PAUSE_TAG).assertExists()
        state.updateControlsVisible(false)
        settle()
        val screenHeight = rule.onNodeWithTag("overlay").fetchSemanticsNode().size.height
        val bounds = rule.onNodeWithTag(TRANSPORT_PLAY_PAUSE_TAG).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "收起后控件必须整体移出屏幕, 实际 top=${bounds.top} / 屏高=$screenHeight",
            bounds.top >= screenHeight,
        )
    }

    @Test
    @Config(qualifiers = "w860dp-h390dp-land-mdpi")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun playPauseIconsStayWhiteAgainstVideoWithCustomAccent() {
        val state = PlayerUiState().apply { updateControlsVisible(true) }
        val actions = NoopActions()
        lateinit var view: android.view.View
        lateinit var label: String
        rule.setContent {
            view = LocalView.current
            label = stringResource(if (state.playbackActive) Res.string.common_pause else Res.string.common_play)
            CompositionLocalProvider(LocalThemeAccent provides ThemeAccent(Color.Magenta, Color.Black)) {
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    PlayerBottomBar(state, actions, Modifier.align(Alignment.BottomCenter))
                }
            }
        }
        for (mode in 0..2) for (play in listOf(PlayState.PAUSED, PlayState.PLAYING)) {
            rule.runOnIdle {
                state.updatePreviewMode(mode == 1)
                state.updateInlineMode(mode == 2)
                state.updatePlayState(play)
            }
            settle()
            val button = rule.onNodeWithContentDescription(label)
            val area = button.fetchSemanticsNode().boundsInRoot
            rule.runOnIdle {
                val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(image))
                var white = 0
                for (y in area.top.toInt() until area.bottom.toInt()) {
                    for (x in area.left.toInt() until area.right.toInt()) {
                        val pixel = image.getPixel(x, y)
                        if (android.graphics.Color.red(pixel) > 210) {
                            assertTrue("accent leaked: mode=$mode play=$play", android.graphics.Color.green(pixel) > 210)
                            white++
                        }
                    }
                }
                assertTrue("missing icon: mode=$mode play=$play", white > 8)
            }
            button.performClick()
        }
        rule.runOnIdle { assertEquals(6, actions.playPause) }
    }

    @Test
    fun transportButtonStillFiresItsAction() {
        val state = PlayerUiState()
        val actions = NoopActions()
        state.updateControlsVisible(true)
        composeBottomOverlay(state, actions, Recorder())
        settle()
        rule.onNodeWithTag(TRANSPORT_PLAY_PAUSE_TAG).performClick()
        rule.waitForIdle()
        assertEquals(1, actions.playPause)
    }

    @Test
    @Config(qualifiers = "w840dp-h1280dp-port-xxhdpi")
    fun visibleBarLetsItsButtonsAndSeekDragHandleTouchBeforeTheGestureLayer() {
        val state = PlayerUiState().apply {
            updateControlsVisible(true)
            updateDuration(120_000)
        }
        val actions = NoopActions()
        val recorder = Recorder()
        composeBottomOverlay(state, actions, recorder)
        settle()
        rule.onNodeWithTag(TRANSPORT_PLAY_PAUSE_TAG).performTouchInput {
            down(center)
            up()
        }
        rule.onNodeWithTag(PLAYER_SEEK_BAR_TAG).performTouchInput {
            swipe(Offset(width * 0.2f, centerY), Offset(width * 0.8f, centerY))
        }
        settle()
        assertEquals(1, actions.playPause)
        assertEquals(1, actions.seekStarts)
        assertTrue(actions.previews.size > 1)
        assertTrue(actions.commits.single() in 700..900)
        assertEquals(actions.previews.last(), actions.commits.single())
        assertTrue(recorder.calls.isEmpty())
    }

    @Test
    fun topBarContentSitsAtTheTopEdgeNotBelowTheScrim() {
        val state = PlayerUiState()
        state.updateTopLeftVisible(true)
        state.updateTopRightVisible(true)
        state.updateTitle("兰香如故 1")
        state.updateVideoSize("1920 X 1080")
        state.updateVideoQuality("1080P")
        rule.setContent {
            Box(
                Modifier
                    .fillMaxSize()
                    .testTag("overlay"),
            ) {
                PlayerTopBar(state, NoopActions())
            }
        }
        settle()
        val screenHeight = rule.onNodeWithTag("overlay").fetchSemanticsNode().size.height
        val backBounds = rule.onNodeWithTag(TOP_BAR_BACK_TAG).fetchSemanticsNode().boundsInRoot
        val backCenter = backBounds.top + backBounds.height / 2f
        assertTrue(
            "返回键必须贴顶, 实际中心=$backCenter / 屏高=$screenHeight",
            backCenter <= screenHeight * 0.15f,
        )
    }

    @Test
    fun topBarStaysAnchoredToTheTopEdge() {
        val state = PlayerUiState()
        state.updateTopLeftVisible(true)
        state.updateTopRightVisible(true)
        rule.setContent {
            Box(
                Modifier
                    .fillMaxSize()
                    .testTag("overlay"),
            ) {
                PlayerTopBar(state, NoopActions())
            }
        }
        settle()
        val screenHeight = rule.onNodeWithTag("overlay").fetchSemanticsNode().size.height
        val barBounds = rule.onNodeWithTag(TOP_BAR_ROOT_TAG).fetchSemanticsNode().boundsInRoot
        assertTrue("顶栏必须锚在顶边, 实际 top=${barBounds.top}", barBounds.top <= screenHeight * 0.1f)
        assertTrue(
            "顶栏不该长到占满屏幕, 实际 bottom=${barBounds.bottom} / screen=$screenHeight",
            barBounds.bottom <= screenHeight * 0.6f,
        )
    }
}
