package com.github.avbox.osc.ui.components

import androidx.compose.runtime.Composable
import com.github.avbox.shared.ui.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
actual fun VodCardMenu(state: VodCardMenuState, onSearchSimilar: (String) -> Unit) {
    state.menu?.let { (video, collected) ->
        val collectLabel = stringResource(Res.string.detail_collect)
        val uncollectLabel = stringResource(Res.string.detail_uncollect)
        val searchSimilarLabel = stringResource(Res.string.vodcard_search_similar)
        AVBoxOptionSheet(
            onDismissRequest = { state.menu = null },
            title = video.name,
            options = if (collected) {
                listOf(uncollectLabel, searchSimilarLabel)
            } else {
                listOf(collectLabel, searchSimilarLabel)
            },
            selected = null,
            onSelect = { option ->
                when (option) {
                    collectLabel -> state.collect(video, true)
                    uncollectLabel -> state.collect(video, false)
                    searchSimilarLabel -> onSearchSimilar(video.name ?: "")
                }
            },
        )
    }
}
