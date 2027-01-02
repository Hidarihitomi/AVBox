package com.github.avbox.osc.ui.music

import com.github.avbox.osc.ui.components.ControlIconTransition
import com.github.avbox.osc.ui.components.couiCapsulePress
import androidx.compose.ui.graphics.lerp
import com.github.avbox.osc.ui.components.selectionProgress
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.github.avbox.osc.ui.components.CouiChoiceRow
import com.github.avbox.osc.ui.components.CouiLoadingIndicator
import com.github.avbox.osc.ui.components.ImagePalette
import com.github.avbox.osc.ui.components.PosterBackdrop
import com.github.avbox.osc.ui.components.SheetHeightFraction
import com.github.avbox.osc.ui.components.couiNavBarCapsule
import com.github.avbox.osc.ui.player.CastSheet
import com.github.avbox.osc.ui.player.PlayerTipState
import com.github.avbox.osc.ui.settings.CouiPosterTheme
import com.github.avbox.osc.ui.settings.currentSharedScheme
import com.github.avbox.osc.ui.theme.DefaultPaletteStyle
import com.github.avbox.osc.ui.theme.customScheme
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon
import com.itos.coui.scroll.couiVerticalScroll
import com.itos.coui.sheet.BottomSheet
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiTheme
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun MusicPlayerScreen(
    state: MusicPlayerState,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectQueue: (Int) -> Unit,
    onCyclePlayMode: () -> Unit,
    onToggleCollect: () -> Unit,
    onCast: () -> Unit,
) {
    val queueVisible = remember { mutableStateOf(false) }
    var seed by remember(state.artwork) { mutableStateOf<Int?>(null) }
    val dark = CouiTheme.isDark
    val palette = seed?.let { remember(it, dark) { customScheme(it, dark, DefaultPaletteStyle) } }
        ?: currentSharedScheme()
    CouiPosterTheme(colorScheme = palette, dark = dark) {
        val couiBackdrop = com.itos.coui.backdrop.rememberCouiBackdrop()
        Box(modifier = Modifier.fillMaxSize().background(CouiTheme.colorScheme.background)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .couiBackdrop(couiBackdrop),
            ) {
                PosterBackdrop(state.artwork)
            }

            MusicPlayerLayout(state, onSeek, onSeed = { seed = it }) { compact, buttonsModifier ->
                MusicWaveProgress(
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    waveSeed = state.waveSeed,
                    playing = state.playing,
                    onSeek = onSeek,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(top = if (compact) 4.dp else 12.dp),
                )

                Column(buttonsModifier) {
                    MusicControls(
                        playing = state.playing,
                        buffering = state.buffering,
                        onTogglePlay = onTogglePlay,
                        onPrevious = onPrevious,
                        onNext = onNext,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (compact) 4.dp else 16.dp),
                    )

                    Spacer(Modifier.height(if (compact) 8.dp else 22.dp))

                    CompositionLocalProvider(
                        com.github.avbox.osc.ui.components.LocalCouiBarCapsuleBackdrop provides couiBackdrop,
                    ) {
                        MusicBottomActions(
                            playMode = state.playMode,
                            collected = state.collected,
                            onCyclePlayMode = onCyclePlayMode,
                            onToggleCollect = onToggleCollect,
                            onCast = onCast,
                            onOpenQueue = { queueVisible.value = true },
                        )
                    }

                    Spacer(Modifier.height(if (compact) 4.dp else 16.dp))
                }
            }

            MusicTipOverlay(state.tip)
        }

        BottomSheet(
            visible = queueVisible,
            showDragHandle = true,
            scrollableContent = false,
            titleContent = { Text(text = stringResource(Res.string.music_queue), kind = CouiTextKind.SheetTitle) },
        ) {
            val queueListState = rememberLazyListState()
            LaunchedEffect(queueVisible.value) {
                if (queueVisible.value && state.queueIndex in state.queue.indices) {
                    queueListState.scrollToItem(state.queueIndex)
                }
            }
            LazyColumn(
                state = queueListState,
                modifier = Modifier.fillMaxWidth().fillMaxHeight(SheetHeightFraction)
                    .padding(horizontal = 16.dp).selectableGroup()
                    .clip(RoundedCornerShape(20.dp)).background(CouiTheme.colorScheme.card),
            ) {
                itemsIndexed(state.queue) { index, name ->
                    CouiChoiceRow(
                        label = name.ifEmpty { stringResource(Res.string.music_song_index, index + 1) },
                        selected = index == state.queueIndex,
                        divider = index > 0,
                        onClick = {
                            queueVisible.value = false
                            onSelectQueue(index)
                        },
                    )
                }
            }
        }

        MusicCastOverlay(state)
    }
}

@Composable
private fun MusicPlayerLayout(
    state: MusicPlayerState,
    onSeek: (Long) -> Unit,
    onSeed: (Int?) -> Unit,
    playback: @Composable (compact: Boolean, buttonsModifier: Modifier) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        val compact = maxHeight < 480.dp
        // Keep the action capsule reachable first when even the compact controls overflow.
        // The lyrics list stays in a separate, bounded pane, not inside this scroll view.
        val scroll = if (compact) Modifier.verticalScroll(rememberScrollState(), reverseScrolling = true) else Modifier
        if (compact && maxWidth >= PlaybackControlsWidth * 2) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                MusicTrackPane(state, onSeek, onSeed, Modifier.weight(1f).fillMaxHeight())
                Column(Modifier.weight(1f).then(scroll)) { playback(true, Modifier) }
            }
        } else {
            val trackSpace = minOf(maxHeight * 0.4f, if (state.lyrics.isEmpty()) 80.dp else 144.dp)
            val playbackHeight = maxHeight - trackSpace
            // Only scroll the button rows sideways; waveform dragging must still seek.
            val buttons = if (maxWidth < PlaybackControlsWidth) {
                Modifier.horizontalScroll(rememberScrollState()).width(PlaybackControlsWidth)
            } else Modifier
            Column(Modifier.fillMaxSize()) {
                MusicTrackPane(state, onSeek, onSeed, Modifier.weight(1f).fillMaxWidth())
                Column(Modifier.heightIn(max = playbackHeight).then(scroll)) {
                    playback(compact, buttons)
                }
            }
        }
    }
}

@Composable
private fun MusicTrackPane(
    state: MusicPlayerState,
    onSeek: (Long) -> Unit,
    onSeed: (Int?) -> Unit,
    modifier: Modifier,
) {
    BoxWithConstraints(modifier) {
        val hasLyrics = state.lyrics.isNotEmpty()
        val inlineCover = maxHeight < (if (hasLyrics) 224.dp else 136.dp)
        val headerLimit = if (hasLyrics) maxHeight * 0.5f else maxHeight
        val compactLyrics = maxHeight < 320.dp
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            if (inlineCover) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(max = headerLimit)
                        .couiVerticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MusicCover(state.artwork, minOf(56.dp, headerLimit), onSeed)
                    MusicInfo(state.title, state.subtitle, horizontalPadding = 12.dp)
                }
            } else {
                BoxWithConstraints(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 28.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    MusicCover(state.artwork, minOf(maxWidth * 0.84f, maxHeight), onSeed)
                }
                MusicInfo(state.title, state.subtitle)
            }
            if (hasLyrics) {
                MusicLyrics(
                    lines = state.lyrics,
                    positionMs = state.positionMs,
                    onSeekLine = onSeek,
                    compact = compactLyrics,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
                )
            }
        }
    }
}

@Composable
private fun MusicCastOverlay(state: MusicPlayerState) {
    state.castSheet?.let { sheet ->
        CastSheet(sheet) { state.dismissCastSheet() }
    }
}

@Composable
private fun MusicBottomActions(
    playMode: MusicPlayMode,
    collected: Boolean,
    onCyclePlayMode: () -> Unit,
    onToggleCollect: () -> Unit,
    onCast: () -> Unit,
    onOpenQueue: () -> Unit,
) {
    val modeIcon = when (playMode) {
        MusicPlayMode.SINGLE -> Res.drawable.ic_repeat_one
        MusicPlayMode.LIST -> Res.drawable.ic_repeat
        MusicPlayMode.ORDER -> Res.drawable.ic_order_play
    }
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(PlaybackControlsWidth)
                .height(66.dp)
                .couiNavBarCapsule()
                .padding(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BottomActionItem(
                    iconRes = modeIcon,
                    label = stringResource(playMode.labelRes),
                    active = playMode != MusicPlayMode.ORDER,
                    activeColor = CouiTheme.colorScheme.accent,
                    onActiveColor = CouiTheme.colorScheme.onAccent,
                    onClick = onCyclePlayMode,
                    modifier = Modifier.weight(1f),
                )
                BottomActionItem(
                    iconRes = if (collected) Res.drawable.ic_tab_collect_filled else Res.drawable.ic_tab_collect,
                    label = stringResource(if (collected) Res.string.detail_uncollect else Res.string.common_collect),
                    active = collected,
                    activeColor = if (CouiTheme.isDark) CouiColor.Night.RED else CouiColor.Day.RED,
                    onActiveColor = Color.White,
                    onClick = onToggleCollect,
                    modifier = Modifier.weight(1f),
                )
                BottomActionItem(
                    iconRes = Res.drawable.ic_detail_cast,
                    label = stringResource(Res.string.common_cast),
                    active = false,
                    activeColor = CouiTheme.colorScheme.accent,
                    onActiveColor = CouiTheme.colorScheme.onAccent,
                    onClick = onCast,
                    modifier = Modifier.weight(1f),
                )
                BottomActionItem(
                    iconRes = Res.drawable.ic_music_queue,
                    label = stringResource(Res.string.music_episodes),
                    active = false,
                    activeColor = CouiTheme.colorScheme.accent,
                    onActiveColor = CouiTheme.colorScheme.onAccent,
                    onClick = onOpenQueue,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BottomActionItem(
    iconRes: DrawableResource,
    label: String,
    active: Boolean,
    activeColor: Color,
    onActiveColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CouiTheme.colorScheme
    val progress = selectionProgress(active)
    val background = lerp(colors.card.compositeOver(colors.background), activeColor, progress)
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(CircleShape)
            .background(background)
            .semantics { contentDescription = label }
            .musicAction(onClick),
        contentAlignment = Alignment.Center,
    ) {
        ControlIconTransition(iconRes, Modifier.size(24.dp)) { current ->
            Icon(
                painter = painterResource(current),
                contentDescription = null,
                tint = lerp(colors.onSurfaceVariant, onActiveColor, progress),
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun Modifier.musicAction(onClick: () -> Unit, capsule: Boolean = true): Modifier {
    val source = remember { MutableInteractionSource() }
    return (if (capsule) couiCapsulePress() else this).couiButtonFeedback(interactionSource = source)
        .clickable(source, indication = null, role = Role.Button, onClick = onClick)
}

@Composable
private fun MusicCover(artwork: String, side: Dp, onSeed: (Int?) -> Unit) {
    val scope = rememberCoroutineScope()
    Box(
        modifier = Modifier
            .size(side)
            .clip(RoundedCornerShape(16.dp))
            .background(CouiTheme.colorScheme.container),
        contentAlignment = Alignment.Center,
    ) {
        if (artwork.isNotEmpty()) {
            AsyncImage(
                model = artwork,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onSuccess = { result ->
                    val image = result.result.image
                    scope.launch {
                        val argb = withContext(Dispatchers.Default) { ImagePalette.seedOf(image) }
                        onSeed(argb)
                    }
                },
                onError = { onSeed(null) },
            )
        } else {
            Icon(
                painter = painterResource(Res.drawable.ic_music_page),
                contentDescription = null,
                tint = CouiTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(72.dp),
            )
        }
    }
}

@Composable
private fun MusicInfo(title: String, subtitle: String, horizontalPadding: Dp = 28.dp) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            kind = CouiTextKind.SheetTitle,
            color = CouiTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotEmpty()) {
            Text(
                text = subtitle,
                kind = CouiTextKind.ItemSummary,
                color = CouiTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun MusicLyrics(
    lines: List<LyricLine>,
    positionMs: Long,
    onSeekLine: (Long) -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val current = remember(lines, positionMs) { lyricIndex(lines, positionMs) }
    LaunchedEffect(current, compact) {
        if (current >= 0) {
            // In a one-line viewport, showing the previous line would hide the active one.
            listState.animateScrollToItem(if (compact) current else (current - 1).coerceAtLeast(0))
        }
    }
    LazyColumn(
        state = listState,
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        itemsIndexed(lines) { index, line ->
            val active = index == current
            Text(
                text = line.text,
                kind = if (active) CouiTextKind.ItemTitle else CouiTextKind.ItemSummary,
                color = lerp(CouiTheme.colorScheme.onSurfaceVariant, CouiTheme.colorScheme.accent, selectionProgress(active)),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .musicAction(onClick = { onSeekLine(line.timeMs) }, capsule = false)
                    .padding(vertical = 6.dp),
            )
        }
    }
}

private const val MUSIC_SEEK_STEP_MS = 10_000L

@Composable
private fun MusicWaveProgress(
    positionMs: Long,
    durationMs: Long,
    waveSeed: Int,
    playing: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var widthPx by remember { mutableFloatStateOf(1f) }
    val amplitudes = remember { WaveAmplitudeCache() }
    val seekable = durationMs > 0
    val currentMs = when {
        !seekable -> positionMs.coerceAtLeast(0L)
        dragging -> (dragFraction * durationMs).toLong().coerceIn(0L, durationMs)
        else -> positionMs.coerceIn(0L, durationMs)
    }
    val fraction = if (seekable) currentMs.toFloat() / durationMs else 0f
    val elapsed = formatDuration(currentMs)
    val total = formatDuration(durationMs)
    val label = stringResource(Res.string.music_default_name)
    var focused by remember { mutableStateOf(false) }
    val focusRing = if (focused) Modifier.border(1.dp, CouiTheme.colorScheme.accent, RoundedCornerShape(6.dp)) else Modifier

    fun seekTo(targetMs: Long): Boolean {
        if (!seekable) return false
        val target = targetMs.coerceIn(0L, durationMs)
        if (target == currentMs) return false
        onSeek(target)
        return true
    }

    val phaseState = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) {
        if (!playing) {
            phaseState.value = 0f
            return@LaunchedEffect
        }
        var startNanos = 0L
        var lastEmitNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (startNanos == 0L) {
                    startNanos = now
                    lastEmitNanos = now
                }
                if (now - lastEmitNanos >= WAVE_FRAME_INTERVAL_NANOS) {
                    lastEmitNanos = now
                    val elapsed = (now - startNanos) % WAVE_PERIOD_NANOS
                    phaseState.value = elapsed.toFloat() / WAVE_PERIOD_NANOS.toFloat() * TWO_PI
                }
            }
        }
    }

    val playedColor = CouiTheme.colorScheme.onSurface
    val idleColor = CouiTheme.colorScheme.onSurface.copy(alpha = 0.22f)

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .semantics {
                    contentDescription = label
                    if (seekable) {
                        stateDescription = "$elapsed / $total"
                        progressBarRangeInfo = ProgressBarRangeInfo(currentMs.toFloat(), 0f..durationMs.toFloat())
                        setProgress { target -> target.isFinite() && seekTo(target.toLong()) }
                    } else {
                        progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                        disabled()
                    }
                }
                .onKeyEvent { event ->
                    if (!seekable || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                    when (event.key) {
                        Key.DirectionLeft -> seekTo(currentMs - MUSIC_SEEK_STEP_MS)
                        Key.DirectionRight -> seekTo(currentMs + MUSIC_SEEK_STEP_MS)
                        else -> return@onKeyEvent false
                    }
                    true
                }
                .onFocusChanged { focused = it.isFocused }
                .focusable(enabled = seekable)
                .then(focusRing)
                .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(durationMs, onSeek) {
                    if (!seekable) return@pointerInput
                    detectTapGestures { offset ->
                        val target = (offset.x / size.width).coerceIn(0f, 1f)
                        onSeek((target * durationMs).toLong())
                    }
                }
                .draggable(
                    enabled = seekable,
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        dragFraction = (dragFraction + delta / widthPx).coerceIn(0f, 1f)
                    },
                    onDragStarted = { offset ->
                        dragging = true
                        dragFraction = (offset.x / widthPx).coerceIn(0f, 1f)
                    },
                    onDragStopped = {
                        dragging = false
                        if (durationMs > 0) onSeek((dragFraction * durationMs).toLong())
                    },
                ),
        ) {
            val barWidth = 3.dp.toPx()
            val step = barWidth + 1.5.dp.toPx()
            val count = (size.width / step).toInt().coerceAtLeast(1)
            val centerY = size.height / 2f
            val minHeight = 4.dp.toPx()
            val maxHeight = (size.height - 2.dp.toPx()).coerceAtLeast(minHeight)
            val playedX = size.width * fraction
            val phase = phaseState.value
            val amplitudeValues = amplitudes.get(count, waveSeed)

            for (index in 0 until count) {
                val amplitude = amplitudeValues[index] *
                    (0.84f + 0.16f * sin(phase + index * 0.35f))
                val barHeight = (minHeight + (maxHeight - minHeight) * amplitude)
                    .coerceIn(minHeight, maxHeight)
                val x = index * step + barWidth / 2f
                drawRoundRect(
                    color = if (x <= playedX) playedColor else idleColor,
                    topLeft = Offset(x - barWidth / 2f, centerY - barHeight / 2f),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = elapsed,
                kind = CouiTextKind.GroupTitle,
                color = CouiTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = total,
                kind = CouiTextKind.GroupTitle,
                color = CouiTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val SkipButtonSize = 64.dp

private val PlayButtonWidth = 84.dp

private val PlayButtonHeight = 76.dp

private val SkipToPlayGap = 20.dp

private val PlayToSkipGap = 22.dp

private val PlaybackControlsWidth = SkipButtonSize * 2 + PlayButtonWidth + SkipToPlayGap + PlayToSkipGap

@Composable
private fun MusicControls(
    playing: Boolean,
    buffering: Boolean,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkipControlButton(
            iconRes = Res.drawable.player_ic_prev,
            label = stringResource(Res.string.music_previous),
            onClick = onPrevious,
        )
        Spacer(Modifier.width(SkipToPlayGap))
        val dark = CouiTheme.isDark
        val playBackground = if (dark) Color.White else Color.Black
        val playContentColor = if (dark) Color.Black else Color.White
        val playLabel = stringResource(if (playing) Res.string.common_pause else Res.string.common_play)
        Box(
            modifier = Modifier
                .size(width = PlayButtonWidth, height = PlayButtonHeight)
                .clip(CircleShape)
                .background(playBackground)
                .musicAction(onTogglePlay)
                .semantics { contentDescription = playLabel },
            contentAlignment = Alignment.Center,
        ) {
            if (buffering) {
                CouiLoadingIndicator(
                    color = playContentColor,
                    modifier = Modifier.size(34.dp),
                )
            } else {
                ControlIconTransition(if (playing) Res.drawable.player_ic_pause else Res.drawable.player_ic_play) { current ->
                    Icon(
                        painter = painterResource(current),
                        contentDescription = null,
                        tint = playContentColor,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
        }
        Spacer(Modifier.width(PlayToSkipGap))
        SkipControlButton(
            iconRes = Res.drawable.player_ic_next,
            label = stringResource(Res.string.music_next),
            onClick = onNext,
        )
    }
}

@Composable
private fun SkipControlButton(
    iconRes: DrawableResource,
    label: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(SkipButtonSize)
            .clip(CircleShape)
            .background(CouiTheme.colorScheme.card.compositeOver(CouiTheme.colorScheme.background).copy(alpha = 0.5f))
            .musicAction(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = label,
            tint = CouiTheme.colorScheme.onSurface,
            modifier = Modifier.size(28.dp),
        )
    }
}

private val TWO_PI = (2f * PI).toFloat()

private const val WAVE_PERIOD_NANOS = 2_000_000_000L

private const val WAVE_FRAME_INTERVAL_NANOS = 1_000_000_000L / 30

@Composable
private fun MusicTipOverlay(tip: PlayerTipState) {
    if (tip.msg.isEmpty()) return
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(Modifier.background(CouiTheme.colorScheme.container.copy(alpha = 0.94f), RoundedCornerShape(16.dp))) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (tip.loading) {
                    CouiLoadingIndicator(modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = tip.msg,
                    kind = CouiTextKind.ItemSummary,
                    color = when {
                        !tip.err -> CouiTheme.colorScheme.onSurface
                        CouiTheme.isDark -> CouiColor.Night.RED
                        else -> CouiColor.Day.RED
                    },
                )
            }
        }
    }
}

private class WaveAmplitudeCache {
    private var seed = Int.MIN_VALUE
    private var count = -1
    private var values = FloatArray(0)

    fun get(count: Int, seed: Int): FloatArray {
        if (count != this.count || seed != this.seed) {
            this.count = count
            this.seed = seed
            values = FloatArray(count) { waveAmplitude(it, seed) }
        }
        return values
    }
}

private fun waveAmplitude(index: Int, seed: Int): Float {
    val fine = waveNoise(index, seed)
    val coarse = waveNoise(index / 5, seed + 17)
    return (0.35f + 0.65f * (0.6f * fine + 0.4f * coarse)).coerceIn(0.15f, 1f)
}

private fun waveNoise(value: Int, seed: Int): Float {
    var x = value * 374761393 + seed * 668265263
    x = (x xor (x shr 13)) * 1274126177
    x = x xor (x shr 16)
    return (x and 0x7FFFFFFF).toFloat() / 0x7FFFFFFF.toFloat()
}

internal fun lyricIndex(lines: List<LyricLine>, positionMs: Long): Int {
    if (lines.isEmpty()) return -1
    var low = 0
    var high = lines.size - 1
    var result = -1
    while (low <= high) {
        val mid = (low + high) / 2
        if (lines[mid].timeMs <= positionMs) {
            result = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    return result
}

internal fun formatDuration(ms: Long): String {
    val safe = ms.coerceAtLeast(0L) / 1000
    val minute = safe / 60
    val second = safe % 60
    return "%d:%02d".format(minute, second)
}
