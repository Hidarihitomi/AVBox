package com.github.avbox.osc.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.pager.PagerState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import com.github.avbox.osc.ui.platform.screenHeightDp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.avbox.osc.api.TmdbPoster.HomePosterRequest
import com.github.avbox.osc.bean.Movie
import com.github.avbox.osc.bean.TMDB_SOURCE_KEY
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

private const val HERO_SPOTLIGHT_PAGES_PER_SET = 100_000

@Composable
fun HeroSpotlight(
    items: List<HomePosterRequest>,
    resolvePoster: suspend (HomePosterRequest) -> String?,
    backdropColor: Color,
    onBackdropSeed: (Int?) -> Unit,
    onPosterPic: (String) -> Unit,
    onCardClick: (Movie.Video) -> Unit,
    modifier: Modifier = Modifier,
    fadeToBackdrop: Boolean = false,
) {
    if (items.isEmpty()) return
    val count = items.size
    val pagerState = rememberPagerState(
        initialPage = count * (HERO_SPOTLIGHT_PAGES_PER_SET / 2),
        pageCount = { count * HERO_SPOTLIGHT_PAGES_PER_SET },
    )
    val heroHeight = heroSpotlightHeight(screenHeightDp())
    val current = items[pagerState.currentPage % count].video
    val scope = rememberCoroutineScope()
    val settledPage = pagerState.settledPage
    val settledItem = items[settledPage % count]
    val heroSize = PosterSize.FULL
    // Each request includes the media kind. A later category match invalidates only that item.
    val resolvedTmdbPaths = remember { mutableStateMapOf<HomePosterRequest, String?>() }
    LaunchedEffect(items) {
        resolvedTmdbPaths.keys.filterNot { it in items }.forEach { resolvedTmdbPaths.remove(it) }
        for (item in items) {
            val video = item.video
            if (item in resolvedTmdbPaths || video.sourceKey == TMDB_SOURCE_KEY || video.name.isNullOrBlank()) continue
            resolvedTmdbPaths[item] = resolvePoster(item)?.takeIf { it.isNotBlank() }
        }
    }
    fun artworkOf(item: HomePosterRequest): String? =
        resolvedTmdbPaths[item]?.let { tmdbUrlOf(it, heroSize) } ?: item.video.pic

    val settledUrl = artworkOf(settledItem)
    val currentArtwork by rememberUpdatedState(settledUrl)
    LaunchedEffect(settledPage, settledUrl) {
        onPosterPic(settledUrl.orEmpty())
        onBackdropSeed(HomeBackdrop.seedOf(settledUrl))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heroHeight),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1,
        ) { page ->
            val item = items[page % count]
            val video = item.video
            val artwork = artworkOf(item)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (fadeToBackdrop) {
                            Modifier
                                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            *HeroSpotlightFadeStops
                                                .map { (position, alpha) ->
                                                    position to Color.White.copy(alpha = 1f - alpha)
                                                }
                                                .toTypedArray(),
                                        ),
                                        blendMode = BlendMode.DstIn,
                                    )
                                }
                        } else {
                            Modifier
                        },
                    )
                    .platformClickable { onCardClick(video) },
            ) {
                VodPoster(
                    name = video.name,
                    pic = video.pic,
                    modifier = Modifier.fillMaxSize(),
                    size = heroSize,
                    year = video.year,
                    sourceKey = video.sourceKey,
                    tmdbCacheOnly = false,
                    altName = video.en,
                    tmdbPath = resolvedTmdbPaths[item],
                    onImage = { image ->
                        if (!artwork.isNullOrBlank() && !HomeBackdrop.has(artwork)) {
                            scope.launch {
                                val seed = withContext(Dispatchers.Default) { ImagePalette.seedOf(image) }
                                HomeBackdrop.put(artwork, seed)
                                if (artwork == currentArtwork) onBackdropSeed(seed)
                            }
                        }
                    },
                )
                if (!fadeToBackdrop) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    *HeroSpotlightFadeStops
                                        .map { (position, alpha) ->
                                            position to backdropColor.copy(alpha = alpha)
                                        }
                                        .toTypedArray(),
                                ),
                            ),
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedContent(
                targetState = current,
                contentAlignment = Alignment.BottomCenter,
                transitionSpec = { fadeIn(tween(165, delayMillis = 55)) togetherWith fadeOut(tween(110)) },
                label = "homePosterCaption",
            ) { video ->
                Column { HeroSpotlightCaption(video) }
            }
            if (count > 1) {
                HeroSpotlightDots(
                    count = count,
                    pager = pagerState,
                )
            }
        }
    }
}

@Composable
private fun HeroSpotlightCaption(video: Movie.Video) {
    BasicText(
        text = video.name.orEmpty(),
        style = rememberCouiTextStyle(CouiTextKind.HomeTitle).copy(
            fontSize = 24.sp,
            lineHeight = 32.sp,
            color = CouiTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp),
    )
    val rating = ratingBadgeText(video.note)
    if (!rating.isNullOrBlank()) {
        Text(
            text = if (rating != video.note?.trim()) stringResource(Res.string.detail_rating, rating) else rating,
            kind = CouiTextKind.ItemTitle,
            color = CouiTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, start = 24.dp, end = 24.dp),
        )
    }
}

@Composable
private fun HeroSpotlightDots(count: Int, pager: PagerState) {
    val tint = CouiTheme.colorScheme.onSurface
    // Read the offset in draw only. The two dots share the extra width, including across the loop.
    Canvas(Modifier.padding(top = 12.dp).size(width = (12 * count + 12).dp, height = 6.dp)) {
        val offset = pager.currentPageOffsetFraction
        val current = pager.currentPage % count
        val next = (current + (if (offset < 0f) count - 1 else 1)) % count
        val fraction = abs(offset).coerceIn(0f, 1f)
        val unit = size.width / (2 * count + 2)
        var x = unit / 2
        repeat(count) { index ->
            val weight = when (index) {
                current -> 1f - fraction
                next -> fraction
                else -> 0f
            }
            val width = unit * (1f + 2f * weight)
            val left = if (layoutDirection == LayoutDirection.Rtl) size.width - x - width else x
            drawRoundRect(
                color = tint,
                topLeft = Offset(left, 0f),
                size = Size(width, size.height),
                cornerRadius = CornerRadius(size.height / 2),
                alpha = 0.24f + 0.76f * weight,
            )
            x += width + unit
        }
    }
}
