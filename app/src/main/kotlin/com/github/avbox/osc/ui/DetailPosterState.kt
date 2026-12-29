package com.github.avbox.osc.ui

import android.util.LruCache
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import coil3.Image
import com.github.avbox.osc.ui.components.ImagePalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One detail page owns the palette of the first poster and a small sample of each slide. */
internal class DetailPosterState(private val scope: CoroutineScope) {
    private val samples = LruCache<String, ImagePalette.PosterSample>(8)
    private var sampling: Job? = null
    var picture by mutableStateOf("")
    var currentUrl by mutableStateOf("")
        private set
    var seed by mutableStateOf<Int?>(null)
        private set
    var current by mutableStateOf<ImagePalette.PosterSample?>(null)
        private set

    fun onImage(url: String, image: Image) {
        currentUrl = url
        sampling?.cancel()
        val cached = samples.get(url)
        if (cached != null) {
            current = cached
            return
        }
        sampling = scope.launch {
            val sample = withContext(Dispatchers.Default) { ImagePalette.posterSampleOf(image) }
            if (sample != null) {
                samples.put(url, sample)
                if (seed == null) seed = sample.seedArgb
            }
            current = sample
        }
    }
}

@Composable
internal fun DetailStatusBar(
    activity: DetailActivity,
    poster: DetailPosterState,
    listState: LazyListState,
    detailVisible: Boolean,
    overPoster: Boolean,
    darkTheme: Boolean,
    flatHero: Boolean,
    heroHeightPx: Float,
    heroAspect: Float,
    statusFraction: Float,
) {
    LaunchedEffect(
        activity, poster, listState, detailVisible, overPoster, darkTheme,
        flatHero, heroHeightPx, heroAspect, statusFraction,
    ) {
        if (!detailVisible || !overPoster) {
            activity.setDarkStatusBarIcons(detailVisible && !darkTheme)
            return@LaunchedEffect
        }
        var darkIcons = !darkTheme
        // Read scroll state outside composition. The flat backdrop stays fixed behind the list.
        snapshotFlow {
            val offset = if (flatHero) 0f else listState.firstVisibleItemScrollOffset / heroHeightPx
            poster.current?.bandLuminance(heroAspect, offset, statusFraction)
        }.collect { brightness ->
            // Leave a dead band around mid-grey to avoid flashing between adjacent rows.
            darkIcons = when {
                brightness == null -> !darkTheme
                brightness >= 0.56f -> true
                brightness <= 0.46f -> false
                else -> darkIcons
            }
            activity.setDarkStatusBarIcons(darkIcons)
        }
    }
}
