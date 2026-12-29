package com.github.avbox.osc.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.github.avbox.osc.bean.Movie
import com.github.avbox.osc.bean.VodInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Stable
class VodCardMenuState internal constructor(
    private val scope: CoroutineScope,
    private val lookupCollected: suspend (Movie.Video) -> Boolean,
    private val onCollectToggle: (Movie.Video, Boolean) -> Unit,
) {

    var menu by mutableStateOf<Pair<Movie.Video, Boolean>?>(null)

    fun show(video: Movie.Video) {
        scope.launch {
            menu = video to lookupCollected(video)
        }
    }

    fun collect(video: Movie.Video, toCollect: Boolean) {
        onCollectToggle(video, toCollect)
    }
}

@Composable
fun rememberVodCardMenuState(
    lookupCollected: suspend (Movie.Video) -> Boolean,
    onCollectToggle: (Movie.Video, Boolean) -> Unit,
): VodCardMenuState {
    val scope = rememberCoroutineScope()
    return remember(scope) { VodCardMenuState(scope, lookupCollected, onCollectToggle) }
}

@Composable
expect fun VodCardMenu(state: VodCardMenuState, onSearchSimilar: (String) -> Unit)

fun toVodInfo(video: Movie.Video): VodInfo {
    return VodInfo(id = video.id, name = video.name, pic = video.pic, sourceKey = video.sourceKey)
}
