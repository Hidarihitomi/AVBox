package com.github.avbox.osc.ui.player

import androidx.compose.foundation.shape.CircleShape
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.github.avbox.osc.player.controller.VideoPlayerController
import com.github.avbox.osc.player.core.PlayState
import com.github.avbox.osc.player.state.VideoRect
import com.github.avbox.osc.ui.components.CouiTrackList
import com.github.avbox.osc.ui.settings.AppThemeHost
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.player_danmu_opened
import com.github.avbox.shared.ui.resources.player_danmu_temp_closed
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PlayerSurfaceHost(controller: VideoPlayerController) {
    val cfg = controller.playerConfig
    val codecFlow = controller.videoCodecFlow
    val decodeFlow = remember(cfg, codecFlow) { controller.config.decodeChoiceFlow(cfg) }
    val decodeChoice by decodeFlow.collectAsState(
        initial = remember(cfg) { controller.config.decodeChoiceNow(cfg) },
    )
    AppThemeHost(manageStatusBarIcons = false, hostToasts = false) {
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged { controller.onHostSizeChanged(it.width, it.height) },
        ) {
            PlayerDanmuLayer(controller)
            Box(Modifier.videoRectLayout(controller.state.videoRect)) {
                AndroidView(
                    factory = { adopt(controller.subtitleView) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                )
            }
            AndroidView(
                factory = { adopt(controller.exoSubtitleView) },
                modifier = Modifier.videoRectLayout(controller.state.videoRect),
            )
            AndroidView(
                factory = { adopt(controller.lyricView) },
                modifier = Modifier.fillMaxSize(),
            )
            CompositionLocalProvider(LocalTrackChoiceList provides { labels, selected, onSelect ->
                CouiTrackList(labels, selected, onSelect)
            }) {
                PlayerOverlay(
                    state = controller.state,
                    actions = controller.actions,
                    decodeChoice = decodeChoice,
                    gestureHandler = controller.gestureHandler,
                    gestureSession = { w, h, sw, y ->
                        controller.gestureActions.beginSession(w, h, sw, y)
                    },
                    onTapPending = { controller.onGestureTapPending() },
                    subtitleSheet = { sheet, onDismiss -> SubtitleSheet(sheet, onDismiss) },
                    subtitleSearchSheet = { sheet, onDismiss -> SubtitleSearchSheet(sheet, onDismiss) },
                )
            }
            DanmuToggleHint(controller, Modifier.align(Alignment.Center))
        }
    }
}

@Composable
private fun PlayerDanmuLayer(controller: VideoPlayerController) {
    val videoRect = controller.state.videoRect
    val danmuAspect = if (videoRect.empty) 0f else videoRect.width.toFloat() / videoRect.height
    DanmuCanvas(
        items = controller.state.danmuItems,
        contentAspect = danmuAspect,
        clock = {
            DanmuClockSample(
                positionMs = controller.danmuPositionMs(),
                advancing = controller.state.playState == PlayState.PLAYING,
                speed = controller.danmuSpeed(),
            )
        },
        settings = controller.state.danmuSettings,
        visible = controller.state.danmuVisible && !controller.state.inlineMode,
        modifier = Modifier.fillMaxSize(),
    )
}

// Keep toggle feedback in the player window so it never samples the video surface for blur.
@Composable
private fun DanmuToggleHint(controller: VideoPlayerController, modifier: Modifier) {
    var opened by remember(controller) { mutableStateOf(false) }
    var shown by remember(controller) { mutableStateOf(false) }
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(controller, accessibility) {
        controller.actions.danmuNotices.collectLatest { active ->
            opened = active
            shown = true
            delay(accessibility?.calculateRecommendedTimeoutMillis(1500L, containsText = true) ?: 1500L)
            shown = false
        }
    }
    val state = controller.state
    Box(modifier) {
        PlayerHintVisibility(
            visible = shown && !state.inlineMode && !state.tipVisible && !state.overlayPanelOpen &&
                !state.seekHintVisible && !state.slideHintVisible && !state.speedBoostVisible,
        ) {
            CouiText(
                text = stringResource(if (opened) Res.string.player_danmu_opened else Res.string.player_danmu_temp_closed),
                kind = CouiTextKind.ItemValue,
                color = Color.White,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .background(Color.Black.copy(alpha = 0.68f), CircleShape)
                    .padding(horizontal = 18.dp, vertical = 8.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

private fun <T : View> adopt(view: T): T {
    (view.parent as? ViewGroup)?.removeView(view)
    return view
}

private fun Modifier.videoRectLayout(rect: VideoRect): Modifier = layout { measurable, constraints ->
    val hostWidth = constraints.maxWidth
    val hostHeight = constraints.maxHeight
    if (rect.empty) {
        val placeable = measurable.measure(constraints)
        return@layout layout(hostWidth, hostHeight) { placeable.place(0, 0) }
    }
    val placeable = measurable.measure(Constraints.fixed(rect.width, rect.height))
    layout(hostWidth, hostHeight) { placeable.place(rect.left, rect.top) }
}
