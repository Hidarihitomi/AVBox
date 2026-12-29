package com.github.avbox.osc.ui.page

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontWeight
import com.github.avbox.osc.ui.theme.controlAccent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import com.github.avbox.osc.ui.components.platformCombinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.WindowSize
import com.github.avbox.osc.ui.components.VodPoster
import com.github.avbox.osc.ui.components.motionEffectsSpec
import com.github.avbox.osc.ui.components.motionSpatialSpec
import com.github.avbox.osc.ui.uniqueLazyKeys
import com.github.avbox.shared.ui.resources.*
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CollectTab(
    items: List<CollectRowModel>,
    loading: Boolean,
    placementAnim: Boolean,
    unavailableKeys: Set<String>,
    columns: Int,
    listState: LazyGridState,
    editMode: Boolean,
    selected: Set<Int>,
    onToggleSelected: (Int) -> Unit,
    onRequestDelete: (CollectRowModel) -> Unit,
    onOpenItem: (CollectRowModel) -> Unit,
    navStart: Dp,
    navBottom: Dp,
    topPadding: Dp = 12.dp,
    header: (@Composable () -> Unit)? = null,
    progressFor: (CollectRowModel) -> Int? = { null },
) {
    val effectsSpec = motionEffectsSpec<Float>()
    val spatialSpec = motionSpatialSpec<IntOffset>()
    when {
        loading -> Box(modifier = Modifier.fillMaxSize())

        else -> AnimatedContent(
            targetState = items,
            contentKey = { it.isEmpty() },
            transitionSpec = {
                fadeIn(animationSpec = effectsSpec) togetherWith
                    fadeOut(animationSpec = effectsSpec)
            },
            label = "collectContent",
        ) { list ->
            val itemKeys = remember(list) { list.uniqueLazyKeys { it.id.toString() } }
            if (list.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize())
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val gridColumns = WindowSize.gridColumns(
                        availableWidthDp = (maxWidth - 32.dp - navStart).value.toInt(),
                        minColumns = columns,
                    )
                    LazyVerticalGrid(
                        state = listState,
                        columns = GridCells.Fixed(gridColumns),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp + navStart,
                            end = 16.dp,
                            top = topPadding,
                            bottom = 8.dp + navBottom,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (header != null) item(key = "records_header", span = { GridItemSpan(maxLineSpan) }) { header() }
                        itemsIndexed(list, key = { index, _ -> itemKeys.getOrElse(index) { "__idx_$index" } }) { _, item ->
                            CollectCard(
                                item = item,
                                playedPercent = progressFor(item),
                                unavailable = item.sourceKey?.let { unavailableKeys.contains(it) } == true,
                                editMode = editMode,
                                selected = item.id in selected,
                                modifier = Modifier.animateItem(
                                    fadeInSpec = effectsSpec,
                                    placementSpec = if (placementAnim) spatialSpec else null,
                                    fadeOutSpec = effectsSpec,
                                ),
                                onClick = {
                                    if (editMode) {
                                        onToggleSelected(item.id)
                                    } else {
                                        onOpenItem(item)
                                    }
                                },
                                onLongClick = {
                                    if (editMode) onToggleSelected(item.id) else onRequestDelete(item)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CollectCard(
    item: CollectRowModel,
    playedPercent: Int?,
    unavailable: Boolean,
    editMode: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .platformCombinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(16.dp)),
        ) {
            VodPoster(name = item.name, pic = item.pic, sourceKey = item.sourceKey, tmdbCacheOnly = true, modifier = Modifier.fillMaxSize())
            if (playedPercent != null && playedPercent > 0) {
                Box(
                    Modifier.align(Alignment.BottomCenter).padding(horizontal = 10.dp, vertical = 9.dp)
                        .fillMaxWidth().height(4.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.48f)),
                ) {
                    Box(Modifier.fillMaxWidth(playedPercent.coerceAtMost(100) / 100f).height(4.dp)
                        .background(controlAccent().color, CircleShape))
                }
            }
            SelectCircle(selected, Modifier.align(Alignment.TopEnd).padding(8.dp), visible = editMode)
            if (unavailable && !editMode) {
                Text(
                    text = stringResource(Res.string.source_unavailable),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.64f), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        Text(
            text = item.name?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.common_unnamed),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 2.dp, end = 2.dp, top = 8.dp),
        )
    }
}
