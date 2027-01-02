package com.github.avbox.osc.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import coil3.Image
import coil3.request.ImageRequest
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import com.github.avbox.osc.ui.platform.PlatformToast
import com.github.avbox.osc.ui.platform.noTransition
import com.github.avbox.osc.ui.platform.screenOrientationLandscape
import com.github.avbox.osc.ui.platform.statusBarInsetsIgnoringVisibility
import com.github.avbox.osc.player.state.PlayerUiState
import com.github.avbox.osc.ui.player.CastSheet
import com.github.avbox.osc.ui.components.CouiBackButton
import com.github.avbox.osc.ui.components.CouiFollowReminderSheet
import com.github.avbox.osc.ui.components.HomeBackdrop
import com.github.avbox.osc.util.FollowDays
import com.github.avbox.osc.ui.components.GlassSurfaceSlot
import com.github.avbox.osc.ui.settings.CouiPosterTheme
import com.github.avbox.osc.ui.settings.currentSharedScheme
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.TopAppBarSurface
import com.github.avbox.osc.ui.components.LocalCouiBarCapsuleBackdrop
import com.github.avbox.osc.ui.components.LocalGlassSurfaceSlot
import com.github.avbox.osc.ui.components.LocalHeroGlassSourceModifier
import com.github.avbox.osc.ui.components.couiGlass
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.github.avbox.osc.ui.components.PosterBackdrop
import com.github.avbox.osc.ui.components.RegisterOverlayBlurSuppression
import com.github.avbox.osc.ui.components.VodCardMenu
import com.github.avbox.osc.ui.components.motionEffectsSpec
import com.github.avbox.osc.ui.components.motionFastSpatialSpec
import com.github.avbox.osc.ui.components.motionSlowSpatialSpec
import com.github.avbox.osc.ui.components.motionSpatialSpec
import com.github.avbox.osc.ui.components.rememberVodCardMenuState
import com.github.avbox.osc.ui.theme.DefaultPaletteStyle
import com.github.avbox.osc.ui.theme.DefaultThemeConfig
import com.github.avbox.osc.ui.theme.LocalThemeConfig
import com.github.avbox.osc.ui.theme.customScheme
import com.github.avbox.osc.ui.theme.isDark
import com.github.avbox.osc.ui.theme.isSystemDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt
import com.github.avbox.osc.ui.page.jumpToSearch

private const val ContentSlideRatio = 0.2f

private const val MorphPosterFadeIn = DetailHeroImageRetireProgress

@Composable
fun DetailScreen(activity: DetailActivity, vm: DetailViewModel) {
    val menuContext = LocalContext.current
    val pageState by vm.pageState.collectAsState()
    val full by vm.fullScreen.collectAsState()
    val playMode by vm.playMode.collectAsState()
    val fullscreenOrigin by vm.fullscreenOrigin.collectAsState()
    val rotating by vm.rotating.collectAsState()
    val playSignal by vm.playSignal.collectAsState()
    val enteringFullscreen by vm.enteringFullscreen.collectAsState()
    val exitingFullscreen by vm.exitingFullscreen.collectAsState()
    val vodMenu = rememberVodCardMenuState(
        lookupCollected = vm::isVideoCollected,
        onCollectToggle = vm::toggleVideoCollect,
    )

    val listState = rememberLazyListState()
    val configuration = LocalConfiguration.current
    val flatHero = flatHeroLayout(
        configuration.smallestScreenWidthDp,
        configuration.screenWidthDp,
        configuration.screenHeightDp,
    )

    val isLandscapeNow = screenOrientationLandscape()
    val fullBox = DetailFullScreenFrame.fullBox(rotating, full, isLandscapeNow)
    val inTransition = enteringFullscreen || exitingFullscreen
    val inlineFullEnter = enteringFullscreen && fullscreenOrigin == DetailPlayMode.Inline
    val fullFromInline = fullscreenOrigin == DetailPlayMode.Inline && (enteringFullscreen || full || fullBox)
    val playerInline = playMode == DetailPlayMode.Inline && !fullBox && !inTransition
    val statusTop = with(LocalDensity.current) { statusBarInsetsIgnoringVisibility().getTop(this).toDp() }

    val morph = remember { Animatable(if (playMode == DetailPlayMode.Inline) 1f else 0f) }
    val morphProgress: () -> Float = remember(morph) { { morph.value.coerceIn(0f, 1f) } }
    var lastPlayMode by remember { mutableStateOf(playMode) }

    val playerHeight = minOf(configuration.screenWidthDp, configuration.screenHeightDp).dp * 9f / 16f
    val inlineInset = statusTop + playerHeight
    val exitPlayerBox by remember(playMode, fullBox, inTransition) {
        derivedStateOf {
            playMode == DetailPlayMode.Detail && !fullBox && !inTransition && morph.value > 0f
        }
    }
    val playerBoxActive = playerInline || exitPlayerBox || inlineFullEnter
    val inlineInsetPx = with(LocalDensity.current) { inlineInset.toPx() }

    val playerSlideOffset: () -> IntOffset = remember(inlineInsetPx, morph) {
        {
            val slide = inlineSettleProgress(morph.value)
            IntOffset(0, -(inlineInsetPx * (1f - slide)).roundToInt())
        }
    }

    val sourceRect = DpRect(
        left = 0f,
        top = 0f,
        width = configuration.screenWidthDp.toFloat(),
        height = detailHeroImageHeight(configuration.screenHeightDp).value,
    )

    val targetTop = with(LocalDensity.current) {
        (inlineInset.roundToPx() + DetailInlineHeaderVerticalPadding.roundToPx()).toDp().value
    }
    val targetRect = DpRect(
        left = DetailInlineHeaderHorizontalPadding.value,
        top = targetTop,
        width = DetailInlinePosterWidth.value,
        height = DetailInlinePosterHeight.value,
    )
    var slideWidthPx by remember { mutableFloatStateOf(0f) }

    val container = activity.playContainer
    val scope = rememberCoroutineScope()
    val follow by vm.follow.collectAsState()
    val uiState = detailUiState(vm, follow.saved, pageState, full, playMode)
    val poster = remember(vm, pageState, uiState.info?.name, uiState.info?.pic) { DetailPosterState(scope) }
    val pendingPic = vm.pendingPicture
    val backdropSource = poster.picture.ifEmpty { pendingPic }
    val backdropSeedArgb = poster.seed ?: remember(pendingPic) { HomeBackdrop.seedOf(pendingPic) }
    val themeConfig = LocalThemeConfig.current
    val darkTheme = themeConfig.isDark(isSystemDarkTheme()) || flatHero
    val heroHeight = if (flatHero) configuration.screenHeightDp.dp else sourceRect.height.dp
    val heroHeightPx = with(LocalDensity.current) { heroHeight.toPx().coerceAtLeast(1f) }
    val coverLimit = with(LocalDensity.current) {
        if (flatHero) HeroScrollFadeDistance.toPx() else heroHeightPx * 0.75f - statusTop.toPx()
    }
    val overPoster by remember(listState, coverLimit) {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < coverLimit }
    }
    DetailStatusBar(
        activity = activity,
        poster = poster,
        listState = listState,
        detailVisible = playMode == DetailPlayMode.Detail && !playerBoxActive && !fullBox && !inTransition,
        overPoster = overPoster,
        darkTheme = darkTheme,
        flatHero = flatHero,
        heroHeightPx = heroHeightPx,
        heroAspect = configuration.screenWidthDp / heroHeight.value.coerceAtLeast(1f),
        statusFraction = statusTop.value / heroHeight.value.coerceAtLeast(1f),
    )
    val schemeSeed = backdropSeedArgb ?: DefaultThemeConfig.seedArgb.takeIf { flatHero }
    val colorScheme = schemeSeed?.let { argb ->
        remember(argb, darkTheme) {
            customScheme(argb, darkTheme, DefaultPaletteStyle)
        }
    } ?: currentSharedScheme()

    // Only observe the active slide during playback so a roll never invalidates the whole page.
    val activeSlide = if (!flatHero && (playerInline || exitPlayerBox || fullFromInline)) poster.currentUrl else ""
    val morphImage = activeSlide.ifEmpty { backdropSource }.ifEmpty { uiState.info?.pic.orEmpty() }

    val morphVisible by remember(playMode, flatHero, morphImage) {
        derivedStateOf {
            !flatHero && morphImage.isNotEmpty() && when (playMode) {
                DetailPlayMode.Inline -> morph.value < DetailInlineSettleProgress
                DetailPlayMode.Detail -> morph.value > 0f
                DetailPlayMode.Fullscreen -> false
            }
        }
    }
    val host = rememberDetailHost(activity, vm, poster)
    val fastSpatialSpec = motionFastSpatialSpec<Float>()
    val spatialSpec = motionSpatialSpec<Float>()
    val slowSpatialSpec = motionSlowSpatialSpec<Float>()

    LaunchedEffect(pageState) {
        if (pageState is DetailPageState.Ready) {
            withFrameNanos { }
            withFrameNanos { }
            activity.preheatWebView()
        }
    }

    suspend fun awaitInlineLanding(): Boolean {
        if (vm.playMode.value != DetailPlayMode.Inline) return vm.playMode.value == DetailPlayMode.Fullscreen
        snapshotFlow { morph.value }.first { it >= DetailInlineSettleProgress }
        return vm.playMode.value != DetailPlayMode.Detail
    }

    LaunchedEffect(full, playSignal) {
        if (activity.playContainer == null && (full || playSignal > 0)) {
            if (!awaitInlineLanding()) return@LaunchedEffect
            activity.ensurePlayContainer()
        }
    }

    LaunchedEffect(playMode) {
        activity.applyPlayMode()
        val from = lastPlayMode
        lastPlayMode = playMode
        val atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        val animate = atTop && !flatHero
        when {
            playMode == DetailPlayMode.Inline && morph.value < 1f -> {
                if (from == DetailPlayMode.Detail && !atTop) listState.scrollToItem(0)
                if (animate) {
                    morph.animateTo(
                        targetValue = 1f,
                        animationSpec = slowSpatialSpec,
                    )
                } else {
                    morph.snapTo(1f)
                }
            }

            playMode == DetailPlayMode.Detail && morph.value > 0f -> {
                if (from == DetailPlayMode.Inline && !atTop) listState.scrollToItem(0)
                if (animate) {
                    morph.animateTo(
                        targetValue = 0f,
                        animationSpec = spatialSpec,
                    )
                } else {
                    morph.snapTo(0f)
                }
            }

            playMode == DetailPlayMode.Fullscreen -> {
                val target = if (from == DetailPlayMode.Inline) 1f else 0f
                if (morph.value != target) {
                    morph.animateTo(target, fastSpatialSpec)
                }
            }
        }
    }

    LaunchedEffect(vm) {
        vm.playbackCommands.collect { command ->
            val c = activity.playContainer ?: return@collect
            when (command) {
                is PlaybackCommand.StopForContentSwitch -> {
                    c.stopForContentSwitch()
                    vm.collapseInline()
                }
                is PlaybackCommand.StopForSourceSwitch -> c.stopForSourceSwitch(command.tip)
                is PlaybackCommand.ClearSourceSwitchTip -> c.clearSourceSwitchTip()
                is PlaybackCommand.SetEpisodeSheetOpen -> c.setEpisodeSheetOpen(command.open)
                is PlaybackCommand.SelectQuality -> c.selectQuality(command.position)
            }
        }
    }

    LaunchedEffect(playSignal) {
        if (playSignal > 0) {
            if (!awaitInlineLanding()) return@LaunchedEffect
            if (playSignal == vm.playSignal.value) activity.playCurrent()
        }
    }

    var musicWatch by remember { mutableStateOf(false) }
    var musicArmed by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { musicWatch = true }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { musicWatch = false }
    LaunchedEffect(playSignal) {
        if (playSignal > 0) musicArmed = true
    }
    val musicAutoOpenPage by vm.musicAutoOpenPage.collectAsState()
    LaunchedEffect(musicWatch, musicArmed, musicAutoOpenPage) {
        if (!musicWatch || !musicArmed || !musicAutoOpenPage) return@LaunchedEffect
        while (musicArmed) {
            snapshotFlow { activity.playContainer?.uiState()?.playState }
                .first { activity.musicPlaybackDetected() }
            if (activity.handOffToMusicPlayer()) {
                musicArmed = false
            } else {
                delay(300)
            }
        }
    }

    val slideAnim = remember { Animatable(0f) }

    fun slideProgress(): Float = if (inTransition) slideAnim.value.coerceIn(0f, 1f) else if (full) 1f else 0f

    LaunchedEffect(playMode, full, exitingFullscreen) {
        if (playMode == DetailPlayMode.Inline && !full && !exitingFullscreen) slideAnim.snapTo(0f)
    }

    androidx.compose.runtime.DisposableEffect(activity, full, enteringFullscreen) {
        if (enteringFullscreen) activity.settleRotationAfterExit()
        activity.applyFullscreen(full || enteringFullscreen)
        onDispose { }
    }

    LaunchedEffect(rotating, full, enteringFullscreen) {
        if (rotating && !full && !enteringFullscreen) {
            delay(1200L)
            if (!vm.fullScreen.value && !vm.enteringFullscreen.value) activity.settleRotationAfterExit()
        }
    }

    LaunchedEffect(enteringFullscreen, exitingFullscreen) {
        when {
            exitingFullscreen -> {
                slideAnim.animateTo(0f, slowSpatialSpec)
                try {
                    vm.onExitSlideFinished()
                } finally {
                    activity.settleRotationAfterExit()
                }
            }

            enteringFullscreen -> {
                slideAnim.snapTo(1f)
                vm.onEntrySlideFinished()
            }
        }
    }

    LaunchedEffect(inTransition, container) {
        activity.setPlayerTouchBlocked(inTransition)
    }

    LaunchedEffect(Unit) {
        vm.toastEvent.collect { message ->
            PlatformToast.show(message)
        }
    }

    LaunchedEffect(Unit) {
        vm.finishEvent.collect {
            activity.finish()
        }
    }

    val couiGlassBackdrop = rememberCouiBackdrop(diagnosticName = "detailHeroGlass")
    val pageBackdrop = rememberCouiBackdrop(diagnosticName = "detailScrolledPage")
    val showDetailBar = playMode == DetailPlayMode.Detail && !fullBox && !inTransition &&
        uiState.pageState == DetailPageState.Ready && uiState.info != null
    val couiGlassSlot = remember {
        val active = derivedStateOf { morph.value <= DetailHeroImageRetireProgress }
        GlassSurfaceSlot(isActive = { active.value }) { shape, color ->
            Modifier.couiGlass(shape, fallbackColor = color)
        }
    }
    CouiPosterTheme(colorScheme = colorScheme, dark = darkTheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { slideWidthPx = it.width.toFloat() }
                .background(CouiTheme.colorScheme.background),
        ) {
            if (flatHero) {
                DetailFlatBackdrop(
                    state = uiState,
                    host = host,
                    listState = listState,
                    layerModifier = Modifier.couiBackdrop(couiGlassBackdrop),
                    onBackdropPic = host::onPosterPicture,
                )
            } else {
                PosterBackdrop(pic = backdropSource)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset {
                        val x = if (fullFromInline) 0f else -slideProgress() * slideWidthPx * ContentSlideRatio
                        IntOffset(x.toInt(), 0)
                    }
                    .then(
                        if (fullFromInline) {
                            Modifier.graphicsLayer { alpha = (1f - slideProgress()).coerceIn(0f, 1f) }
                        } else {
                            Modifier
                        }
                    ),
            ) {
                CompositionLocalProvider(
                    LocalGlassSurfaceSlot provides couiGlassSlot,
                    LocalDetailExternalBack provides true,
                    LocalCouiBarCapsuleBackdrop provides couiGlassBackdrop,
                    LocalHeroGlassSourceModifier provides Modifier.couiBackdrop(couiGlassBackdrop),
                    LocalDetailPlayProgress provides morphProgress,
                    LocalDetailHeroImage provides morphImage,
                ) {
                    DetailPage(
                        onFollowClick = vm::openFollow,
                        state = uiState,
                        host = host,
                        listState = listState,
                        inlineInset = inlineInset,
                        detailSeed = schemeSeed,
                        modifier = Modifier
                            .then(if (showDetailBar && android.os.Build.VERSION.SDK_INT >= 31) Modifier.couiBackdrop(pageBackdrop) else Modifier)
                            .drawWithContent {
                                if (!fullBox || exitingFullscreen) drawContent()
                            },
                    )
                    if (showDetailBar) {
                        DetailBackBar(
                            host = host,
                            listState = listState,
                            heroBackdrop = couiGlassBackdrop,
                            pageBackdrop = pageBackdrop,
                            flatHero = flatHero,
                            overPoster = overPoster,
                            statusTop = statusTop,
                        )
                    }
                }
            }

            val playerContainer = container

            if (playerBoxActive || playerContainer != null) {
                Box(
                    modifier = if (playerBoxActive) {
                        Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(top = statusTop)
                            .height(playerHeight)
                            .offset { playerSlideOffset() }
                    } else {
                        Modifier
                            .fillMaxSize()
                            .offset {
                                val x = if (fullFromInline) 0f else (1f - slideProgress()) * slideWidthPx
                                IntOffset(x.toInt(), 0)
                            }
                    }.background(Color.Black),
                ) {
                    if (playerContainer != null) {
                        if (playerBoxActive || fullBox || inTransition || full) {
                            RegisterOverlayBlurSuppression()
                        }
                        AndroidView(
                            factory = { playerContainer },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            if (playerBoxActive) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(statusTop)
                        .drawBehind {
                            val t = inlineSettleProgress(morphProgress())
                            val eased = t * t * (3f - 2f * t)
                            if (eased <= 0f) return@drawBehind
                            val soft = 1f - eased
                            val drawnHeight = size.height * eased
                            drawRect(
                                brush = Brush.verticalGradient(
                                    *arrayOf(
                                        0f to Color.Black.copy(alpha = eased),
                                        (1f - 0.4f * soft) to Color.Black.copy(alpha = eased),
                                        1f to Color.Black.copy(alpha = eased * (1f - 0.45f * soft)),
                                    ),
                                ),
                                size = Size(size.width, drawnHeight),
                            )
                        },
                )
            }

            container?.uiState()?.let { PlayerCastOverlay(it, fullBox) }

            if (morphVisible) {
                DetailMorphPoster(
                    progress = morphProgress,
                    source = sourceRect,
                    target = targetRect,
                    imageUrl = morphImage,
                    entering = playMode == DetailPlayMode.Inline,
                )
            }

            if (inTransition) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent().changes.forEach { it.consume() }
                                }
                            }
                        },
                )
            }
        }

        EpisodeSheet(uiState, host, slideFromEnd = fullBox && isLandscapeNow, showQuality = full)
        VodCardMenu(vodMenu) { menuContext.jumpToSearch(it) }
    }
    CouiFollowReminderSheet(
        state = follow,
        info = uiState.info,
        onChange = vm::changeFollow,
        onSave = vm::saveFollow,
        onDismiss = vm::dismissFollow,
        onRetry = vm::readFollow,
    )
}

@Composable
private fun DetailBackBar(
    host: DetailHost,
    listState: LazyListState,
    heroBackdrop: CouiBackdrop,
    pageBackdrop: CouiBackdrop,
    flatHero: Boolean,
    overPoster: Boolean,
    statusTop: Dp,
) {
    val blur = android.os.Build.VERSION.SDK_INT >= 31
    val scrolled = listState.canScrollBackward
    val opacity by animateFloatAsState(
        targetValue = if (overPoster) {
            if (blur) 0.12f else 0f
        } else {
            if (blur) 0.64f else 0.94f
        },
        animationSpec = motionEffectsSpec(),
        label = "detailBarBackground",
    )
    TopAppBarSurface(
        modifier = Modifier.fillMaxWidth(),
        backdrop = if (flatHero && !scrolled) heroBackdrop else pageBackdrop,
        fadeHeight = 32.dp,
        bottomExtension = 8.dp,
        backgroundAlpha = opacity,
        gradientColor = CouiTheme.colorScheme.background,
        useCouiBlur = blur,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(top = statusTop, start = 16.dp).height(60.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            CompositionLocalProvider(LocalCouiBarCapsuleBackdrop provides if (scrolled) pageBackdrop else heroBackdrop) {
                CouiBackButton(onClick = host::onBack)
            }
        }
    }
}

private data class DpRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
)

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

@Composable
private fun DetailMorphPoster(
    progress: () -> Float,
    source: DpRect,
    target: DpRect,
    imageUrl: String,
    entering: Boolean,
) {
    val density = LocalDensity.current
    val context = LocalPlatformContext.current
    val sourceWidthPx = with(density) { source.width.dp.roundToPx() }
    val sourceHeightPx = with(density) { source.height.dp.roundToPx() }
    val fadeMask = rememberDetailHeroFadeMask()
    val heroRequest = remember(context, imageUrl, sourceWidthPx, sourceHeightPx) {
        ImageRequest.Builder(context)
            .data(imageUrl)
            .size(sourceWidthPx, sourceHeightPx)
            .noTransition()
            .build()
    }

    Box(
        modifier = Modifier
            .layout { measurable, constraints ->

                val p = inlineSettleProgress(progress())
                val widthPx = lerpFloat(source.width, target.width, p).dp.roundToPx()
                val heightPx = lerpFloat(source.height, target.height, p).dp.roundToPx()
                val leftPx = lerpFloat(source.left, target.left, p).dp.roundToPx()
                val topPx = lerpFloat(source.top, target.top, p).dp.roundToPx()
                val placeable = measurable.measure(Constraints.fixed(widthPx, heightPx))
                val nodeWidth = if (constraints.maxWidth == Constraints.Infinity) widthPx else constraints.maxWidth
                val nodeHeight = if (constraints.maxHeight == Constraints.Infinity) heightPx else constraints.maxHeight
                layout(nodeWidth, nodeHeight) {
                    placeable.place(leftPx, topPx)
                }
            }
            .graphicsLayer {
                val p = progress().coerceIn(0f, 1f)
                alpha = when {
                    p >= DetailInlineSettleProgress -> 0f
                    entering -> 1f
                    else -> (p / MorphPosterFadeIn).coerceIn(0f, 1f)
                }
                clip = true
                shape = RoundedCornerShape(10.dp * inlineSettleProgress(p))
                compositingStrategy = if (p < DetailHeroFadeOutProgress) {
                    CompositingStrategy.Offscreen
                } else {
                    CompositingStrategy.Auto
                }
            }
            .drawWithContent {
                drawContent()
                val fade = (1f - progress() / DetailHeroFadeOutProgress).coerceIn(0f, 1f)
                if (fade > 0f) {
                    drawRect(brush = fadeMask, alpha = fade, blendMode = BlendMode.DstIn)
                }
            },
    ) {
        AsyncImage(
            model = heroRequest,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun detailUiState(
    vm: DetailViewModel,
    follow: DetailSchedule?,
    pageState: DetailPageState,
    fullScreen: Boolean,
    playMode: DetailPlayMode,
): DetailUiState {
    val vodUi by vm.vodUi.collectAsState()
    val collected by vm.collected.collectAsState()
    val sourceChips by vm.sourceChips.collectAsState()
    val sourcesSearching by vm.sourcesSearching.collectAsState()
    val qualityOptions by vm.qualityOptions.collectAsState()
    val qualitySelected by vm.qualitySelected.collectAsState()
    val episodeSheet by vm.episodeSheet.collectAsState()
    val posterStyleCode by vm.tmdbPosterStyleCode.collectAsState()
    val tmdbDetail by vm.tmdbDetail.collectAsState()
    val tmdbLogoPath by vm.tmdbLogoPath.collectAsState()
    val tmdbEpisodeMeta by vm.tmdbEpisodeMeta.collectAsState()
    val heroImages by vm.tmdbHeroImages.collectAsState()
    val heroBackdrops by vm.tmdbHeroBackdrops.collectAsState()
    val posterPath by vm.tmdbPosterPath.collectAsState()
    val person by vm.tmdbPerson.collectAsState()
    return DetailUiState(
        pageState = pageState,
        info = vodUi?.info,
        collected = collected,
        followed = follow != null,
        followUpdateDays = follow?.let { FollowDays.encode(it.days) },
        followUpdateHour = follow?.hour ?: 21,
        followUpdateMinute = follow?.minute ?: 0,
        currentSourceName = vm.currentSource?.name ?: vm.firstsourceKey,
        sourceChips = remember(sourceChips) { sourceChips.map { DetailSourceChip(it.key, it.name) } },
        sourcesSearching = sourcesSearching,
        qualityOptions = qualityOptions,
        qualitySelected = qualitySelected,
        episodeSheetOpen = episodeSheet,
        fullScreen = fullScreen,
        playMode = playMode,
        posterStyleCode = posterStyleCode,
        tmdbDetail = tmdbDetail,
        tmdbLogoPath = tmdbLogoPath,
        tmdbEpisodeMeta = tmdbEpisodeMeta,
        tmdbHeroImages = heroImages,
        tmdbHeroBackdrops = heroBackdrops,
        tmdbPosterPath = posterPath,
        tmdbPerson = person,
    )
}

@Composable
private fun rememberDetailHost(
    activity: DetailActivity,
    vm: DetailViewModel,
    poster: DetailPosterState,
): DetailHost = remember(activity, vm, poster) {
    object : DetailHost {
        override fun onBack() {
            activity.onBackPressedDispatcher.onBackPressed()
        }

        override fun onPlay() {
            vm.onPlayRequested(DetailPlaybackEntry.PlayCapsule)
        }

        override fun onMusic() {
            activity.openMusicPlayer()
        }

        override fun onCast() {
            activity.openCast()
        }

        override fun onCollectToggle() {
            vm.toggleCollect()
        }

        override fun onEpisodeClick(index: Int) {
            vm.onEpisodeClick(index)
        }

        override fun onEpisodeDoubleClick(index: Int) {
            vm.onEpisodeDoubleClick(index)
        }

        override fun onEpisodeSheetOpen() {
            vm.showEpisodeSheet()
        }

        override fun onEpisodeSheetDismiss() {
            vm.dismissEpisodeSheet()
        }

        override fun onFlagClick(flag: String) {
            vm.onFlagClick(flag)
        }

        override fun onQualitySwitch(index: Int) {
            vm.switchQuality(index)
        }

        override fun onSourceSwitch(sourceKey: String) {
            vm.candidateForKey(sourceKey)?.let { vm.switchSource(it) }
        }

        override fun onToggleReverse() {
            vm.toggleReverse()
        }

        override fun onPosterPicture(url: String) {
            poster.picture = url
        }

        override fun onPosterImage(url: String, image: Image) {
            poster.onImage(url, image)
        }

        override fun seasonHintFor(name: String?, flag: String?): Int? = vm.seasonHintFor(name, flag)

        override fun ensureTmdbDetail(name: String?, altName: String?, year: Int) {
            vm.ensureTmdbDetail(name, altName, year)
        }

        override fun ensureTmdbLogo(title: String?, altTitle: String?, year: Int) {
            vm.ensureTmdbLogo(title, altTitle, year)
        }

        override fun ensureTmdbEpisodeMeta(
            name: String?,
            altName: String?,
            year: Int,
            episodeCount: Int,
            seasonHint: Int?,
            episodeNumbers: List<Int>,
        ) {
            vm.ensureTmdbEpisodeMeta(name, altName, year, episodeCount, seasonHint, episodeNumbers)
        }

        override fun ensureTmdbHeroImages(title: String?, altTitle: String?, year: Int) {
            vm.ensureTmdbHeroImages(title, altTitle, year)
        }

        override fun ensureTmdbHeroBackdrops(title: String?, altTitle: String?, year: Int) {
            vm.ensureTmdbHeroBackdrops(title, altTitle, year)
        }

        override fun ensureTmdbPerson(id: Int) {
            vm.ensureTmdbPerson(id)
        }

        override fun ensureTmdbPosterPath(title: String?, altTitle: String?, year: Int) {
            vm.ensureTmdbPosterPath(title, altTitle, year)
        }
    }
}

@Composable
private fun PlayerCastOverlay(state: PlayerUiState, fullscreen: Boolean) {
    state.castSheet?.let { sheet ->
        CastSheet(sheet, slideFromEnd = fullscreen) { state.dismissCastSheet() }
    }
}

