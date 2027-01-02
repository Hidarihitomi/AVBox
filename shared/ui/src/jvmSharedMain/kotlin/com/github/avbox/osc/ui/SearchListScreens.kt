package com.github.avbox.osc.ui

import com.github.avbox.osc.ui.components.platformClickable
import com.github.avbox.osc.ui.components.ControlIcon
import com.github.avbox.osc.ui.components.controlPainter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.bean.Movie
import com.github.avbox.osc.ui.components.VodCard
import com.github.avbox.osc.ui.components.VodCardStyle
import com.github.avbox.osc.ui.components.clearFocusOnDrag
import com.github.avbox.osc.ui.components.mouseDragScroll
import com.github.avbox.osc.ui.page.SearchSourceResult
import com.github.avbox.osc.ui.platform.PlatformLinearProgress
import com.github.avbox.osc.ui.theme.controlAccent
import com.github.avbox.shared.ui.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun SearchListResults(
    done: List<SearchSourceResult>,
    running: Boolean,
    selectedSource: String?,
    onSelectSource: (String?) -> Unit,
    listState: LazyListState,
    topPad: Dp,
    onCardClick: (Movie.Video) -> Unit,
    onCardLongClick: (Movie.Video) -> Unit,
    onOpenAll: (List<Movie.Video>, String) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val shown = if (selectedSource == null) done else done.filter { it.sourceKey == selectedSource }
    val shownKeys = remember(shown) { shown.uniqueLazyKeys { "results_" + it.sourceKey } }
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .searchResultInsets()
            .clearFocusOnDrag(focusManager),
        contentPadding = PaddingValues(top = topPad - 4.dp, bottom = 12.dp),
    ) {
        if (running || done.size > 1) {
            item(key = "search_leading") {
                Column {
                    val chipRowState = rememberLazyListState()
                    if (running) {
                        PlatformLinearProgress(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                    if (done.size > 1) {
                        val chipKeys = remember(done) { done.uniqueLazyKeys { "filter_source_" + it.sourceKey } }
                        LazyRow(
                            modifier = Modifier
                                .padding(top = if (running) 0.dp else 12.dp)
                                .mouseDragScroll(chipRowState),
                            state = chipRowState,
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item(key = "filter_all") {
                                SearchSourceOption(
                                    name = stringResource(Res.string.common_all),
                                    selected = selectedSource == null,
                                    onClick = { onSelectSource(null) },
                                )
                            }
                            itemsIndexed(done, key = { index, _ -> chipKeys[index] }) { _, result ->
                                val selected = selectedSource == result.sourceKey
                                SearchSourceOption(
                                    name = result.sourceName,
                                    selected = selected,
                                    onClick = { onSelectSource(if (selected) null else result.sourceKey) },
                                )
                            }
                        }
                    }
                }
            }
        }
        itemsIndexed(shown, key = { index, _ -> shownKeys.getOrElse(index) { "__idx_$index" } }) { index, result ->
            Column(modifier = Modifier.animateItem().padding(top = if (index == 0) 8.dp else 16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 12.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = result.sourceName.ifBlank { stringResource(Res.string.common_unnamed) },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(CircleShape)
                            .platformClickable {
                                onOpenAll(result.videos, result.sourceName)
                            }
                            .padding(vertical = 6.dp)
                            .background(controlAccent().color.copy(alpha = 0.09f), CircleShape)
                            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Res.string.common_all) + "  " + result.videos.size,
                            style = MaterialTheme.typography.bodyMedium,
                            color = controlAccent().color,
                        )
                        Icon(
                            painter = controlPainter(ControlIcon.Next),
                            contentDescription = null,
                            tint = controlAccent().color,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                val rowState = rememberLazyListState()
                val videoKeys = remember(result.videos) { result.videos.uniqueLazyKeys { it.id.orEmpty() } }
                LazyRow(
                    state = rowState,
                    modifier = Modifier.mouseDragScroll(rowState),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(
                        result.videos,
                        key = { index, _ -> videoKeys.getOrElse(index) { "__idx_$index" } },
                    ) { _, video ->
                        VodCard(
                            video = video,
                            onClick = { onCardClick(video) },
                            onLongClick = { onCardLongClick(video) },
                            modifier = Modifier.width(110.dp),
                            style = VodCardStyle.Stacked,
                        )
                    }
                }
            }
        }
    }
}
