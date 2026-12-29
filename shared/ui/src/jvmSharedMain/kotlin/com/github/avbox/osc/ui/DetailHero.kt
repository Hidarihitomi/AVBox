package com.github.avbox.osc.ui

import com.github.avbox.osc.ui.components.ControlIconTransition
import androidx.compose.ui.graphics.lerp
import com.github.avbox.osc.ui.components.selectionProgress
import com.github.avbox.osc.ui.components.platformClickable
import com.github.avbox.osc.ui.components.platformPressFeedback
import com.github.avbox.osc.ui.components.PlatformFilterChip
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import com.github.avbox.osc.ui.components.motionEffectsSpec
import com.github.avbox.osc.ui.components.motionSpatialSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.Image
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.size.Scale
import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.ui.platform.PlatformLoadingIndicator
import com.github.avbox.osc.ui.components.glassTopBarSurface
import com.github.avbox.osc.ui.platform.PlatformStartedEffect
import com.github.avbox.osc.ui.platform.PlatformToast
import com.github.avbox.osc.ui.platform.statusBarInsetsIgnoringVisibility
import com.github.avbox.osc.ui.platform.platformSmallestWidthDp
import com.github.avbox.osc.ui.platform.screenHeightDp
import com.github.avbox.osc.ui.platform.screenOrientationLandscape
import com.github.avbox.osc.ui.platform.screenWidthDp
import com.github.avbox.osc.ui.player.PLAYER_PRESS_SCALE
import com.github.avbox.osc.ui.components.AVBoxBottomSheet
import com.github.avbox.osc.ui.components.HeroImageSizes
import com.github.avbox.osc.ui.components.LocalSheetDismiss
import com.github.avbox.osc.ui.components.LocalSheetSlideFromEnd
import com.github.avbox.osc.ui.components.LocalTopBarGlassBackdrop
import com.github.avbox.osc.ui.components.LocalGlassSurfaceSlot
import com.github.avbox.osc.ui.components.LocalHeroGlassSourceModifier
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.github.avbox.osc.ui.components.PosterSize
import com.github.avbox.osc.ui.components.SheetHeightFraction
import com.github.avbox.osc.ui.components.TopBarActionBox
import com.github.avbox.osc.ui.components.isTopBarGlassActive
import com.github.avbox.osc.ui.components.VodPoster
import com.github.avbox.osc.ui.components.isRatingNote
import com.github.avbox.osc.ui.components.pressScale
import com.github.avbox.osc.ui.components.rememberHeroImageSizes
import com.github.avbox.osc.ui.components.tmdbUrlOf
import com.github.avbox.osc.ui.page.TmdbPosterStyle
import com.github.avbox.osc.ui.platform.navigationBarInsetsIgnoringVisibility
import com.github.avbox.osc.ui.theme.controlAccent
import com.github.avbox.osc.ui.theme.LocalThemeConfig
import com.github.avbox.osc.ui.theme.isDark
import com.github.avbox.osc.ui.theme.isSystemDarkTheme
import com.github.avbox.osc.util.TmdbImages
import com.github.avbox.shared.ui.resources.*
import java.util.Locale
import kotlin.random.Random
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val HERO_ROLL_INTERVAL_MS = 5000L

// Keep one shader per poster layer, including during the inline player transition.
@Composable
fun rememberDetailHeroFadeMask(): Brush = remember {
    Brush.verticalGradient(
        0.75f to Color.White.copy(alpha = 0.95f),
        0.84f to Color.White.copy(alpha = 0.60f),
        0.90f to Color.White.copy(alpha = 0.28f),
        0.96f to Color.White.copy(alpha = 0.08f),
        1f to Color.Transparent,
    )
}

private const val HERO_TMDB_LOADING_TIMEOUT_MS = 1200L

private const val HeroLogoWidthFraction = 0.85f

private const val HeroFlatLogoWidthFraction = 0.42f

private const val HeroFlatDescriptionWidthFraction = 0.55f

private val HeroFlatBottomPadding = 28.dp

private val HeroContentHorizontalPadding = 16.dp

private val HeroContentTopPadding = 10.dp

private val HeroContentBottomPadding = 4.dp

private val HeroLogoBottomPadding = 16.dp

private val HeroPlayButtonHeight = 52.dp

private val HeroPlayButtonMaxWidth = 240.dp

private val HeroActionSpacing = 16.dp

private val DetailActionGroupMaxWidth = 360.dp

private val HeroButtonRowSpacing = 8.dp

private val HeroRouteButtonSize = 52.dp


private val HeroLogoHeight = 84.dp

private val HeroRatingIconSize = 14.dp

private val HeroRatingStarColor = Color(0xFFFFC107)

private val HeroDescriptionSpacing = 10.dp

private const val HeroDescriptionAlpha = 0.86f

private const val HeroDescriptionCollapsedLines = 3

private val MetaSeparator = " · "

private val TypeSeparators = Regex("[,，、/|;；]+")

@Composable
internal fun DetailHero(
    title: String,
    altTitle: String?,
    picture: String?,
    year: Int,
    area: String?,
    type: String?,
    note: String?,
    description: String?,
    collected: Boolean,
    onPosterPic: (String) -> Unit,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onMusic: () -> Unit,
    onCast: () -> Unit,
    onCollect: () -> Unit,
    onFollow: () -> Unit,
    state: DetailUiState,
    host: DetailHost,
    rollPaused: Boolean = false,
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
    sourceCapsule: (@Composable RowScope.() -> Unit)? = null,
) {
    val playProgress = LocalDetailPlayProgress.current
    val heroGlassActive by remember {
        derivedStateOf { playProgress() <= DetailHeroImageRetireProgress }
    }
    val circleColor = DetailTopBarFallbackColor
    val detail = rememberTmdbDetail(state, host, title, altTitle, year)
    val ratingText = detail?.rating
        ?.takeIf { it > 0.0 }
        ?.let { String.format(Locale.US, "%.1f", it) }
    val types = type.orEmpty()
        .split(TypeSeparators)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .joinToString(MetaSeparator)
    val metaTail = listOfNotNull(
        note?.trim().orEmpty().takeIf { it.isNotEmpty() && !isRatingNote(it) },
        year.takeIf { it > 0 }?.toString(),
        area?.takeIf { it.isNotBlank() },
        types.takeIf { it.isNotEmpty() },
    ).distinct().joinToString(MetaSeparator)
    val descriptionText = detail?.overview?.takeIf { it.isNotBlank() }
        ?: description?.takeIf { it.isNotBlank() }
    var descriptionExpanded by rememberSaveable(title) { mutableStateOf(false) }
    val screenHeight = screenHeightDp()
    val imageHeight = detailHeroImageHeight(screenHeight)
    val flat = flatHeroLayout(
        platformSmallestWidthDp(),
        screenWidthDp(),
        screenHeight,
    )
    val captionColor = if (flat) Color.White else heroCaptionColor()
    if (flat) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = screenHeight.dp)
                .clipToBounds(),
        ) {
            DetailHeroTopActions(
                onBack = onBack,
                fallbackColor = circleColor,
                topInset = topInset,
                sourceCapsule = sourceCapsule,
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                    .padding(
                        start = HeroContentHorizontalPadding,
                        end = HeroContentHorizontalPadding,
                        bottom = HeroFlatBottomPadding,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                DetailHeroTitle(
                    state = state,
                    host = host,
                    title = title,
                    altTitle = altTitle,
                    year = year,
                    widthFraction = HeroFlatLogoWidthFraction,
                    color = captionColor,
                )
                DetailHeroInfoBlock(
                    ratingText = ratingText,
                    metaTail = metaTail,
                    descriptionText = descriptionText,
                    descriptionExpanded = descriptionExpanded,
                    onToggleDescription = { descriptionExpanded = !descriptionExpanded },
                    onPlay = onPlay,
                    collected = collected,
                    followed = state.followed,
                    onCollect = onCollect,
                    onMusic = onMusic,
                    onCast = onCast,
                    onFollow = onFollow,
                    captionColor = captionColor,
                    info = state.info,
                    onLineClick = host::onFlagClick,
                    flat = true,
                    modifier = Modifier.padding(top = HeroContentTopPadding),
                )
            }
        }
        return
    }
    // Android already records the hero into its COUI backdrop.
    val glassBackdrop = if (LocalGlassSurfaceSlot.current == null) rememberLayerBackdrop(onDraw = { drawContent() }) else null
    val fadeMask = rememberDetailHeroFadeMask()
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(imageHeight)
                .clipToBounds(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        if (playProgress() <= DetailHeroImageRetireProgress) drawContent()
                    }
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(brush = fadeMask, blendMode = BlendMode.DstIn)
                    },
            ) {
                val source = Modifier.fillMaxSize().then(LocalHeroGlassSourceModifier.current)
                Box(modifier = if (glassBackdrop != null) source.layerBackdrop(glassBackdrop) else source) {
                    DetailHeroPoster(
                        state = state,
                        host = host,
                        title = title,
                        altTitle = altTitle,
                        picture = picture,
                        year = year,
                        onBackdropPic = onPosterPic,
                        paused = rollPaused,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            CompositionLocalProvider(LocalTopBarGlassBackdrop provides glassBackdrop.takeIf { heroGlassActive }) {
                DetailHeroTopActions(
                    onBack = onBack,
                    fallbackColor = circleColor,
                    sourceCapsule = sourceCapsule,
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(
                        start = HeroContentHorizontalPadding,
                        end = HeroContentHorizontalPadding,
                        bottom = HeroLogoBottomPadding,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                DetailHeroTitle(
                    state = state,
                    host = host,
                    title = title,
                    altTitle = altTitle,
                    year = year,
                    widthFraction = HeroLogoWidthFraction,
                    color = captionColor,
                )
            }
        }
        DetailHeroInfoBlock(
            ratingText = ratingText,
            metaTail = metaTail,
            descriptionText = descriptionText,
            descriptionExpanded = descriptionExpanded,
            onToggleDescription = { descriptionExpanded = !descriptionExpanded },
            onPlay = onPlay,
            collected = collected,
            followed = state.followed,
            onCollect = onCollect,
            onMusic = onMusic,
            onCast = onCast,
            onFollow = onFollow,
            captionColor = captionColor,
            info = state.info,
            onLineClick = host::onFlagClick,
            modifier = Modifier.padding(
                start = HeroContentHorizontalPadding,
                end = HeroContentHorizontalPadding,
                top = HeroContentTopPadding,
                bottom = HeroContentBottomPadding,
            ),
        )
    }
}

val LocalDetailExternalBack = staticCompositionLocalOf { false }

@Composable
private fun DetailHeroTopActions(
    onBack: () -> Unit,
    fallbackColor: Color,
    topInset: Dp = 0.dp,
    sourceCapsule: (@Composable RowScope.() -> Unit)? = null,
) {
    val externalBar = LocalDetailExternalBack.current
    if (externalBar && sourceCapsule == null) return
    val actionTint = if (isTopBarGlassActive()) MaterialTheme.colorScheme.onSurface else Color.White
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(statusBarInsetsIgnoringVisibility())
            .padding(start = 16.dp, end = 16.dp, top = 6.dp + topInset, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!externalBar) {
            TopBarActionBox(
                iconRes = Res.drawable.ic_arrow_left,
                contentDescription = stringResource(Res.string.common_back),
                onClick = onBack,
                tint = actionTint,
                fallbackColor = fallbackColor,
            )
        }
        if (sourceCapsule != null) {
            Spacer(Modifier.weight(1f))
            sourceCapsule()
        }
    }
}

@Composable
private fun DetailHeroInfoBlock(
    ratingText: String?,
    metaTail: String,
    descriptionText: String?,
    descriptionExpanded: Boolean,
    onToggleDescription: () -> Unit,
    onPlay: () -> Unit,
    collected: Boolean,
    followed: Boolean,
    onCollect: () -> Unit,
    onMusic: () -> Unit,
    onCast: () -> Unit,
    onFollow: () -> Unit,
    captionColor: Color,
    info: VodInfo?,
    onLineClick: (String) -> Unit,
    flat: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var lineSheetOpen by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = motionSpatialSpec<IntSize>())
            .clipToBounds(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (ratingText != null || metaTail.isNotEmpty()) {
            DetailHeroRatingLine(rating = ratingText, tail = metaTail, color = captionColor)
        }
        if (!descriptionText.isNullOrEmpty()) {
            DetailHeroDescription(
                text = descriptionText,
                expanded = descriptionExpanded,
                onToggle = onToggleDescription,
                color = captionColor,
                flat = flat,
            )
        }
        val playInteraction = remember { MutableInteractionSource() }
        val playForeground = if (LocalThemeConfig.current.isDark(isSystemDarkTheme())) Color.White else Color.Black
        Row(
            modifier = Modifier.widthIn(max = HeroPlayButtonMaxWidth).fillMaxWidth()
                .padding(top = HeroActionSpacing)
                .height(HeroPlayButtonHeight)
                .pressScale(playInteraction, PLAYER_PRESS_SCALE)
                .clip(CircleShape)
                .then(Modifier.glassTopBarSurface(CircleShape, MaterialTheme.colorScheme.surface))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.46f))
                .platformPressFeedback(playInteraction)
                .clickable(
                    interactionSource = playInteraction,
                    indication = null,
                    role = Role.Button,
                    onClick = onPlay,
                ),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(Res.drawable.player_ic_play),
                contentDescription = null,
                tint = playForeground,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(Res.string.common_play),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = playForeground,
            )
        }
        val hasLines = !info?.seriesFlags.isNullOrEmpty()
        val noLineText = stringResource(Res.string.detail_line_empty)
        Row(
            modifier = Modifier.widthIn(max = DetailActionGroupMaxWidth).fillMaxWidth()
                .padding(top = HeroButtonRowSpacing),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeroIconAction(
                iconRes = Res.drawable.ic_detail_line,
                label = stringResource(Res.string.detail_line),
                tint = captionColor,
                onClick = {
                    if (hasLines) {
                        lineSheetOpen = true
                    } else {
                        PlatformToast.show(noLineText)
                    }
                },
            )
            DetailSecondaryActions(onMusic, onCast, onFollow, followed, captionColor)
            HeroIconAction(
                iconRes = if (collected) Res.drawable.ic_tab_collect_filled else Res.drawable.ic_tab_collect,
                label = stringResource(if (collected) Res.string.detail_saved else Res.string.detail_save),
                actionLabel = stringResource(if (collected) Res.string.detail_uncollect else Res.string.detail_collect),
                tint = captionColor,
                onClick = onCollect,
                checked = collected,
            )
        }
    }
    val lineInfo = info
    if (lineSheetOpen && lineInfo != null && !lineInfo.seriesFlags.isNullOrEmpty()) {
        LineSwitchSheet(
            info = lineInfo,
            onSelect = onLineClick,
            onDismiss = { lineSheetOpen = false },
        )
    }
}

@Composable
private fun RowScope.DetailSecondaryActions(
    onMusic: () -> Unit,
    onCast: () -> Unit,
    onFollow: () -> Unit,
    followed: Boolean,
    tint: Color,
) {
    if (LocalDetailMusicCast.current) {
        HeroIconAction(
            iconRes = Res.drawable.ic_detail_listen,
            label = stringResource(Res.string.detail_listen),
            actionLabel = stringResource(Res.string.detail_music_player),
            tint = tint,
            onClick = onMusic,
        )
        HeroIconAction(Res.drawable.ic_detail_cast, stringResource(Res.string.common_cast), tint, onCast)
    }
    HeroIconAction(
        iconRes = Res.drawable.ic_tab_following,
        label = stringResource(if (followed) Res.string.detail_following else Res.string.detail_follow),
        actionLabel = stringResource(if (followed) Res.string.following_edit_schedule else Res.string.following_add_schedule),
        tint = tint,
        onClick = onFollow,
        checked = followed,
    )
}

@Composable
private fun RowScope.HeroIconAction(
    iconRes: DrawableResource,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    actionLabel: String = label,
    checked: Boolean? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val accent = controlAccent()
    val progress = selectionProgress(checked == true)
    Column(
        modifier = Modifier.weight(1f).heightIn(min = 62.dp)
            .pressScale(interaction, PLAYER_PRESS_SCALE)
            .clip(RoundedCornerShape(18.dp))
            .semantics { if (checked != null) selected = checked }
            .platformPressFeedback(interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = actionLabel,
                onClick = onClick,
            )
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier.size(44.dp, 30.dp)
                .background(accent.color.copy(alpha = progress), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            ControlIconTransition(iconRes, Modifier.size(22.dp)) { current ->
                Icon(
                    painterResource(current), null, Modifier.size(22.dp),
                    tint = lerp(tint, accent.contentColor, progress),
                )
            }
        }
        BasicText(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = tint,
                fontWeight = if (checked == true) FontWeight.SemiBold else FontWeight.Medium,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 12.sp),
        )
    }
}

@Composable
private fun HeroCircleButton(
    iconRes: DrawableResource,
    contentDescription: String,
    tint: Color,
    shape: Shape,
    onClick: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.secondary,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(HeroRouteButtonSize)
            .pressScale(interaction, PLAYER_PRESS_SCALE)
            .clip(shape)
            .background(containerColor)
            .platformPressFeedback(interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun LineSwitchSheet(
    info: VodInfo,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val lines = info.seriesFlags.orEmpty()
    val current = info.playFlag
    val slideFromEnd = LocalSheetSlideFromEnd.current
    AVBoxBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.detail_line),
        isScrollable = false,
        slideFromEnd = slideFromEnd,
        modifier = if (slideFromEnd) {
            Modifier
        } else {
            Modifier.fillMaxHeight(SheetHeightFraction)
        },
    ) {
        val dismissAnimated = LocalSheetDismiss.current
        val lineKeys = remember(lines) { lines.uniqueLazyKeys { it.name.orEmpty() } }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = navigationBarInsetsIgnoringVisibility().asPaddingValues().calculateBottomPadding() + 16.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            gridItemsIndexed(
                lines,
                key = { index, _ -> lineKeys.getOrElse(index) { "__idx_$index" } },
            ) { _, flag ->
                val name = flag.name.orEmpty()
                PlatformFilterChip(
                    selected = name == current,
                    onClick = {
                        onSelect(name)
                        dismissAnimated()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(
                                    Res.string.detail_line_video_count,
                                    info.seriesMap?.get(name)?.size ?: 0,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = LocalContentColor.current.copy(alpha = LineSheetCountAlpha),
                                maxLines = 1,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    },
                    cornerRadius = 16.dp,
                )
            }
        }
    }
}

private const val LineSheetCountAlpha = 0.7f

val LocalDetailSeed = staticCompositionLocalOf<Int?> { null }

internal val LocalDetailMusicCast = staticCompositionLocalOf { true }

@Composable
internal fun DetailActionRow(
    onMusic: () -> Unit,
    onCast: () -> Unit,
    onFollow: () -> Unit,
    followed: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.widthIn(max = DetailActionGroupMaxWidth).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DetailSecondaryActions(onMusic, onCast, onFollow, followed, MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun DetailHeroTitle(state: DetailUiState, host: DetailHost, title: String, altTitle: String?, year: Int,
                            widthFraction: Float, color: Color) {
    val epoch by TmdbImages.configEpoch.collectAsState()
    LaunchedEffect(host, title, altTitle, year, epoch) {
        host.ensureTmdbLogo(title, altTitle, year)
    }
    val logo = state.tmdbLogoPath?.takeIf { it.isNotBlank() }
    var logoReady by remember(title, logo, epoch) { mutableStateOf(false) }
    Box(
        modifier = Modifier.fillMaxWidth(widthFraction).height(HeroLogoHeight),
        contentAlignment = Alignment.Center,
    ) {
        if (!logoReady) DetailHeroTitleText(title, color, Modifier)
        if (logo != null) {
            AsyncImage(
                model = TmdbImages.logoUrl(logo),
                contentDescription = if (logoReady) title else null,
                contentScale = ContentScale.Fit,
                onSuccess = { logoReady = true },
                onError = { logoReady = false },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun DetailHeroTitleText(title: String, color: Color, modifier: Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight(800),
        color = color,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun DetailHeroRatingLine(rating: String?, tail: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (rating != null) {
            Icon(
                painter = painterResource(Res.drawable.ic_tab_collect_filled),
                contentDescription = null,
                tint = HeroRatingStarColor,
                modifier = Modifier.size(HeroRatingIconSize),
            )
            Text(
                text = rating,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = color,
                maxLines = 1,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
        if (tail.isNotEmpty()) {
            Text(
                text = if (rating != null) MetaSeparator + tail else tail,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = color.copy(alpha = 0.90f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

@Composable
private fun DetailHeroDescription(
    text: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    color: Color,
    flat: Boolean,
) {
    var truncated by remember(text, flat) { mutableStateOf(false) }
    val toggleLabel = stringResource(if (expanded) Res.string.detail_collapse else Res.string.detail_expand)
    Row(
        modifier = Modifier.fillMaxWidth(if (flat) HeroFlatDescriptionWidthFraction else 1f)
            .padding(top = HeroDescriptionSpacing)
            .clip(RoundedCornerShape(10.dp))
            .then(if (expanded || truncated) Modifier.platformClickable(onClickLabel = toggleLabel, onClick = onToggle) else Modifier),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = color.copy(alpha = HeroDescriptionAlpha),
            textAlign = if (flat) TextAlign.Center else TextAlign.Start,
            maxLines = if (expanded) Int.MAX_VALUE else HeroDescriptionCollapsedLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!expanded) truncated = it.hasVisualOverflow },
            modifier = Modifier.weight(1f),
        )
        if (expanded || truncated) {
            val rotation = 180f * selectionProgress(expanded)
            Icon(
                painter = painterResource(Res.drawable.ic_arrow_down),
                contentDescription = null,
                tint = color,
                modifier = Modifier.padding(start = 6.dp).size(20.dp)
                    .graphicsLayer { rotationZ = rotation },
            )
        }
    }
}

@Composable
private fun heroCaptionColor(): Color =
    if (LocalThemeConfig.current.isDark(isSystemDarkTheme())) {
        Color.White
    } else {
        Color.Black
    }

@Composable
fun DetailHeroPoster(
    state: DetailUiState,
    host: DetailHost,
    title: String,
    altTitle: String?,
    picture: String?,
    year: Int,
    onBackdropPic: (String) -> Unit,
    paused: Boolean = false,
    forceBackdrop: Boolean = false,
    sizesOverride: HeroImageSizes? = null,
    onCurrentImage: (Image) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val epoch by TmdbImages.configEpoch.collectAsState()
    val posterStyleCode = state.posterStyleCode
    val style = remember(posterStyleCode) { TmdbPosterStyle.of(posterStyleCode) }
    val wide = forceBackdrop || (screenOrientationLandscape() && state.fullScreen)
    val sizes = sizesOverride ?: rememberHeroImageSizes()
    val tmdbActive = TmdbImages.isActive()
    val source = heroImageSource(style, wide, tmdbActive)
    val heroKey = remember(title, altTitle, year, epoch) { listOf<Any?>(title, altTitle, year, epoch) }
    LaunchedEffect(host, source, title, altTitle, year, epoch) {
        host.ensureTmdbPosterPath(title, altTitle, year)
        when (source) {
            HeroImageSource.POSTER -> host.ensureTmdbHeroImages(title, altTitle, year)
            HeroImageSource.BACKDROP -> host.ensureTmdbHeroBackdrops(title, altTitle, year)
            HeroImageSource.NONE -> Unit
        }
    }
    val posterState = state.tmdbHeroImages
    val backdropState = state.tmdbHeroBackdrops
    val posterPathState = state.tmdbPosterPath
    val images = when (source) {
        HeroImageSource.POSTER -> posterState?.takeIf { it.key == heroKey }?.paths
        HeroImageSource.BACKDROP -> backdropState?.takeIf { it.key == heroKey }?.paths
        HeroImageSource.NONE -> null
    }
    val urls = remember(images, source, sizes) { heroUrls(images, source, sizes) }
    if (urls.isEmpty()) {
        val fixedPath = if (tmdbActive) posterPathState?.takeIf { it.key == heroKey }?.path else ""
        val resolving = (source != HeroImageSource.NONE && images == null) || fixedPath == null
        var waitExpired by remember(title, year, epoch) { mutableStateOf(false) }
        LaunchedEffect(title, year, epoch, resolving) {
            waitExpired = false
            if (resolving) {
                delay(HERO_TMDB_LOADING_TIMEOUT_MS)
                waitExpired = true
            }
        }
        val fixedUrl = fixedPath?.takeIf { it.isNotEmpty() }?.let { tmdbUrlOf(it, sizes.poster) }
        LaunchedEffect(fixedUrl, picture) {
            val url = fixedUrl ?: picture
            if (!url.isNullOrEmpty()) onBackdropPic(url)
        }
        if (resolving && !waitExpired) {
            DetailHeroPosterLoading(modifier)
            return
        }
        VodPoster(
            name = title,
            pic = picture,
            size = sizes.poster,
            year = year,
            altName = altTitle,
            tmdbPath = fixedPath,
            modifier = modifier,
            onImage = { image ->
                host.onPosterImage(fixedUrl ?: picture.orEmpty(), image)
                onCurrentImage(image)
            },
        )
        return
    }
    val seedIndex = remember(title, urls, style) {
        if (style == TmdbPosterStyle.Random) Random.nextInt(urls.size) else 0
    }
    var index by remember(title, urls, style) { mutableIntStateOf(seedIndex) }
    val rolling = style == TmdbPosterStyle.Roll && urls.size > 1 && !paused
    if (rolling) {
        PlatformStartedEffect(urls) {
            while (true) {
                delay(HERO_ROLL_INTERVAL_MS)
                index = (index + 1) % urls.size
            }
        }
    }
    val context = LocalPlatformContext.current
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    if (rolling && viewport.width > 0 && viewport.height > 0) {
        LaunchedEffect(context, index, urls, viewport) {
            // Match the visible Crop request instead of decoding a full-resolution original.
            val request = ImageRequest.Builder(context)
                .data(urls[(index + 1) % urls.size])
                .size(viewport.width, viewport.height)
                .scale(Scale.FILL)
                .build()
            SingletonImageLoader.get(context).execute(request)
        }
    }
    LaunchedEffect(urls, seedIndex) { onBackdropPic(urls[seedIndex]) }
    val rollSpatialSpec = motionSpatialSpec<IntOffset>()
    val rollEffectsSpec = motionEffectsSpec<Float>()
    AnimatedContent(
        targetState = urls[index],
        transitionSpec = {
            (slideInHorizontally(rollSpatialSpec) { it } + fadeIn(rollEffectsSpec))
                .togetherWith(
                    slideOutHorizontally(rollSpatialSpec) { -it } + fadeOut(rollEffectsSpec),
                )
        },
        label = "heroPosterRoll",
        modifier = modifier.onSizeChanged { viewport = it },
    ) { targetUrl ->
        VodPoster(
            name = title,
            pic = targetUrl,
            size = PosterSize.LARGE,
            resolveTmdb = false,
            modifier = Modifier.fillMaxSize(),
            onImage = { image ->
                // AnimatedContent keeps the outgoing image alive until its slide finishes.
                if (targetUrl == urls[index]) {
                    host.onPosterImage(targetUrl, image)
                    onCurrentImage(image)
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailHeroPosterLoading(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        PlatformLoadingIndicator(Modifier.size(64.dp))
    }
}

private enum class HeroImageSource { NONE, POSTER, BACKDROP }

private fun heroImageSource(style: TmdbPosterStyle, wide: Boolean, active: Boolean): HeroImageSource = when {
    !active -> HeroImageSource.NONE
    wide -> HeroImageSource.BACKDROP
    style == TmdbPosterStyle.Random || style == TmdbPosterStyle.Roll -> HeroImageSource.POSTER
    else -> HeroImageSource.NONE
}

private fun heroUrls(images: List<String>?, source: HeroImageSource, sizes: HeroImageSizes): List<String> =
    images.orEmpty().map {
        tmdbUrlOf(it, if (source == HeroImageSource.BACKDROP) sizes.backdrop else sizes.poster)
    }
