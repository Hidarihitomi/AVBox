package com.github.avbox.osc.ui.page

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import org.jetbrains.compose.resources.StringResource
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.ui.WindowSize
import com.github.avbox.osc.ui.components.motionEffectsSpec
import com.github.avbox.osc.ui.components.motionSpatialSpec
import com.github.avbox.osc.ui.uniqueLazyKeys
import com.github.avbox.osc.util.VodKeys
import com.github.avbox.shared.ui.resources.*
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

private data class HistoryContent(
    val items: List<VodInfo>,
    val episodeTotals: Map<String, Int>,
    val playedPercents: Map<String, Int>,
)

private enum class HistoryDay(val title: StringResource) {
    Today(Res.string.history_today),
    Yesterday(Res.string.history_yesterday),
    Earlier(Res.string.history_earlier),
}

// Calendar boundaries respect local midnight, including 23- and 25-hour days.
private fun dayBoundaries(now: Long): Pair<Long, Long> {
    val calendar = Calendar.getInstance().apply {
        timeInMillis = now
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val today = calendar.timeInMillis
    calendar.add(Calendar.DAY_OF_MONTH, -1)
    return today to calendar.timeInMillis
}

fun historyKey(item: VodInfo): String = item.sourceKey + "|" + item.id

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryTab(
    items: List<VodInfo>,
    loading: Boolean,
    episodeTotals: Map<String, Int>,
    playedPercents: Map<String, Int>,
    incognito: Boolean,
    placementAnim: Boolean,
    listState: LazyGridState,
    editMode: Boolean,
    selected: Set<String>,
    onToggleSelected: (String) -> Unit,
    onRequestDelete: (VodInfo) -> Unit,
    onOpenItem: (VodInfo) -> Unit,
    navStart: Dp,
    navBottom: Dp,
    topPadding: Dp = 12.dp,
    header: (@Composable () -> Unit)? = null,
) {
    val now = rememberMinuteTickState().value
    val boundaries = remember(now) { dayBoundaries(now) }
    val clock = remember(boundaries) { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val date = remember(boundaries) { SimpleDateFormat("yyyy/MM/dd", Locale.getDefault()) }
    val effectsSpec = motionEffectsSpec<Float>()
    val spatialSpec = motionSpatialSpec<IntOffset>()

    when {
        incognito -> Box(modifier = Modifier.fillMaxSize())

        loading -> Box(modifier = Modifier.fillMaxSize())

        else -> AnimatedContent(
            targetState = HistoryContent(items, episodeTotals, playedPercents),
            contentKey = { it.items.isEmpty() },
            transitionSpec = {
                fadeIn(animationSpec = effectsSpec) togetherWith
                    fadeOut(animationSpec = effectsSpec)
            },
            label = "historyContent",
        ) { content ->
            val itemKeys = remember(content.items) { content.items.uniqueLazyKeys(::historyKey) }
            val groups = remember(content.items, boundaries) {
                val (today, yesterday) = boundaries
                content.items.indices.groupBy { index ->
                    val updated = content.items[index].updateTime
                    when {
                        updated >= today -> HistoryDay.Today
                        updated >= yesterday -> HistoryDay.Yesterday
                        else -> HistoryDay.Earlier
                    }
                }
            }
            if (content.items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize())
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val columns = WindowSize.rowColumns((maxWidth - 32.dp - navStart).value.toInt(), 3)
                    LazyVerticalGrid(
                        state = listState,
                        columns = GridCells.Fixed(columns),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp + navStart,
                            end = 16.dp,
                            top = topPadding,
                            bottom = 8.dp + navBottom,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (header != null) item(key = "records_header", span = { GridItemSpan(maxLineSpan) }) { header() }
                        HistoryDay.entries.forEach { day ->
                            val indices = groups[day] ?: return@forEach
                            item(key = "records_day_" + day.name, span = { GridItemSpan(maxLineSpan) }) {
                                Text(
                                    text = stringResource(day.title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp, top = 4.dp).semantics { heading() },
                                )
                            }
                            items(count = indices.size, key = { itemKeys[indices[it]] }) { offset ->
                                val item = content.items[indices[offset]]
                                val itemKey = historyKey(item)
                                HistoryRow(
                                    item = item,
                                    totalEpisodes = content.episodeTotals[
                                        VodKeys.of(item.sourceKey, item.id),
                                    ],
                                    playedPercent = content.playedPercents[
                                        VodKeys.of(item.sourceKey, item.id),
                                    ],
                                    timeText = if (item.updateTime > 0L) {
                                        (if (day == HistoryDay.Earlier) date else clock).format(Date(item.updateTime))
                                    } else "",
                                    editMode = editMode,
                                    selected = itemKey in selected,
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = effectsSpec,
                                        placementSpec = if (placementAnim) spatialSpec else null,
                                        fadeOutSpec = effectsSpec,
                                    ),
                                    onClick = {
                                        if (editMode) {
                                            onToggleSelected(itemKey)
                                        } else {
                                            onOpenItem(item)
                                        }
                                    },
                                    onLongClick = {
                                        if (editMode) onToggleSelected(itemKey) else onRequestDelete(item)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberMinuteTickState(): State<Long> {
    val nowMs = remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(MINUTE_MS - System.currentTimeMillis() % MINUTE_MS)
            nowMs.value = System.currentTimeMillis()
        }
    }
    return nowMs
}

private const val MINUTE_MS = 60_000L
