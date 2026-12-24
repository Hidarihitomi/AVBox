package com.github.avbox.osc.ui.page

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.bean.TmdbPosterCache
import com.github.avbox.osc.ui.WindowSize
import com.github.avbox.osc.ui.components.CouiBarIconButton
import com.github.avbox.osc.ui.components.CouiCollapsingListScaffold
import com.github.avbox.osc.ui.components.LoadState
import com.github.avbox.osc.ui.components.LoadStateOverlay
import com.github.avbox.osc.ui.components.LoadStateOverlayData
import com.github.avbox.osc.ui.components.ProvideTmdbPosterLookup
import com.github.avbox.osc.ui.components.WeekdayChip
import com.github.avbox.osc.ui.components.WeekdayRes
import com.github.avbox.osc.ui.components.motionEffectsSpec
import com.github.avbox.osc.ui.components.motionSpatialSpec
import com.github.avbox.osc.ui.platform.PlatformBackHandler
import com.github.avbox.osc.ui.uniqueLazyKeys
import com.github.avbox.osc.util.VodKeys
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.github.avbox.osc.ui.components.CouiBlurDialog as CouiDialog
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource



@Composable
fun CouiFollowingPage(
    items: List<FollowEntry>,
    loading: Boolean,
    today: Int,
    selectedDay: Int?,
    editMode: Boolean,
    selected: Set<Int>,
    episodeTotals: Map<String, Int>,
    playedPercents: Map<String, Int>,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    tmdbLookup: TmdbPosterCache? = null,
    onSelectDay: (Int?) -> Unit,
    onEnterEdit: (Int?) -> Unit,
    onExitEdit: () -> Unit,
    onToggleSelected: (Int) -> Unit,
    onPruneSelection: (Set<Int>) -> Unit,
    onSetWatched: (Int, Boolean) -> Unit,
    onDeleteSelected: () -> Unit,
    onDeleteItem: (Int) -> Unit,
    onClearAll: () -> Unit,
    onOpenItem: (FollowRowModel) -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current
    val navStart = contentPadding.calculateStartPadding(layoutDirection)
    val navEnd = contentPadding.calculateEndPadding(layoutDirection)
    val navBottom = contentPadding.calculateBottomPadding()
    val effectsSpec = motionEffectsSpec<Float>()
    val placementSpec = motionSpatialSpec<IntOffset>()
    val scheme = CouiTheme.colorScheme

    val listState = rememberLazyGridState()
    var deleteDialog by remember { mutableStateOf(false) }
    var singleDelete by remember { mutableStateOf<FollowRowModel?>(null) }
    var clearDialog by remember { mutableStateOf(false) }

    val follows = remember(items) { items.map { it.follow } }
    val visible = remember(items, selectedDay) { FollowListRules.visible(items, selectedDay) }
    val dayLabels = WeekdayRes.map { stringResource(it) }

    val followingOverlay = when {
        loading -> LoadStateOverlayData(state = LoadState.Loading)
        items.isEmpty() -> LoadStateOverlayData(
            state = LoadState.Empty,
            emptyText = stringResource(Res.string.following_empty),
            emptyIconRes = Res.drawable.ic_tab_following,
        )

        else -> null
    }

    PlatformBackHandler(enabled = editMode) { onExitEdit() }
    LaunchedEffect(follows) { onPruneSelection(follows.map { it.id }.toSet()) }
    LaunchedEffect(selectedDay) { if (visible.isNotEmpty()) listState.scrollToItem(0) }

    CouiCollapsingListScaffold(
        title = stringResource(Res.string.tab_following),
        scrollState = listState,
        startInset = navStart,
        endInset = navEnd,
        actions = {
            AnimatedContent(
                targetState = editMode,
                transitionSpec = { fadeIn().togetherWith(fadeOut()) },
                label = "followingTopAction",
            ) { managing ->
                Row {
                    if (managing) {
                        CouiBarIconButton(onClick = { onExitEdit() }) {
                            CouiIcon(
                                modifier = Modifier.size(22.dp),
                                painter = painterResource(Res.drawable.ic_check),
                                contentDescription = stringResource(Res.string.common_done),
                                tint = scheme.onSurface,
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        CouiBarIconButton(
                            onClick = { deleteDialog = true },
                            enabled = selected.isNotEmpty(),
                        ) {
                            CouiIcon(
                                modifier = Modifier.size(22.dp),
                                painter = painterResource(Res.drawable.ic_delete),
                                contentDescription = stringResource(Res.string.common_delete_selected),
                                tint = scheme.onSurface,
                            )
                        }
                    } else if (items.isNotEmpty()) {
                        CouiBarIconButton(onClick = { onEnterEdit(null) }) {
                            CouiIcon(
                                modifier = Modifier.size(22.dp),
                                painter = painterResource(Res.drawable.ic_edit),
                                contentDescription = stringResource(Res.string.common_edit),
                                tint = scheme.onSurface,
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        CouiBarIconButton(onClick = { clearDialog = true }) {
                            CouiIcon(
                                modifier = Modifier.size(22.dp),
                                painter = painterResource(Res.drawable.ic_delete),
                                contentDescription = stringResource(Res.string.following_clear),
                                tint = scheme.onSurface,
                            )
                        }
                    }
                }
            }
        },
    ) { topPad ->
        val filters: @Composable () -> Unit = {
            Column {
                CouiWeekdayFilterBar(
                    items = items,
                    today = today,
                    selectedDay = selectedDay,
                    onSelectDay = onSelectDay,
                )
                val currentDay = selectedDay
                CouiText(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 4.dp),
                    text = if (currentDay == null) {
                        stringResource(Res.string.following_section_week, visible.size)
                    } else {
                        stringResource(Res.string.following_section_day, dayLabels[currentDay], visible.size)
                    },
                    kind = CouiTextKind.GroupTitle,
                )
            }
        }
        Column(modifier = Modifier.fillMaxSize()) {
            if (items.isNotEmpty() && (loading || visible.isEmpty())) {
                Box(Modifier.fillMaxWidth().padding(start = 16.dp + navStart, end = 16.dp + navEnd, top = topPad + 8.dp)) {
                    filters()
                }
            }
            when {
                loading -> Box(modifier = Modifier.fillMaxSize())

                items.isEmpty() -> Box(modifier = Modifier.fillMaxSize())

                visible.isEmpty() -> Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CouiText(
                        text = stringResource(Res.string.following_day_empty),
                        kind = CouiTextKind.ItemSummary,
                        color = scheme.onSurfaceVariant,
                    )
                    CouiButton(
                        onClick = { onSelectDay(null) },
                        style = CouiButtonStyle.Transparent,
                    ) {
                        CouiText(
                            text = stringResource(Res.string.following_view_week),
                            kind = CouiTextKind.Button,
                            color = scheme.onSurface,
                        )
                    }
                }

                else -> BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val columns = WindowSize.rowColumns((maxWidth - 32.dp - navStart).value.toInt(), 3)
                    val itemKeys = remember(visible) { visible.uniqueLazyKeys { it.follow.id.toString() } }
                    val body: @Composable () -> Unit = {
                        LazyVerticalGrid(
                            state = listState,
                            columns = GridCells.Fixed(columns),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp + navStart,
                                end = 16.dp + navEnd,
                                top = topPad + 8.dp,
                                bottom = 8.dp + navBottom,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item(key = "following_filters", span = { GridItemSpan(maxLineSpan) }) { filters() }
                            itemsIndexed(visible, key = { index, _ -> itemKeys.getOrElse(index) { "__idx_$index" } }) { _, entry ->
                                val follow = entry.follow
                                FollowRow(
                                    follow = follow,
                                    history = entry.history,
                                    totalEpisodes = episodeTotals[VodKeys.of(follow.sourceKey, follow.vodId)],
                                    playedPercent = playedPercents[VodKeys.of(follow.sourceKey, follow.vodId)],
                                    watched = FollowListRules.isWatched(entry, selectedDay),
                                    editMode = editMode,
                                    selected = follow.id in selected,
                                    selectedDay = selectedDay,
                                    today = today,
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = effectsSpec,
                                        placementSpec = placementSpec,
                                        fadeOutSpec = effectsSpec,
                                    ),
                                    onClick = {
                                        if (editMode) {
                                            onToggleSelected(follow.id)
                                        } else {
                                            onOpenItem(follow)
                                        }
                                    },
                                    onLongClick = {
                                        if (editMode) onToggleSelected(follow.id) else singleDelete = follow
                                    },
                                    onWatchedChange = { onSetWatched(follow.id, it) },
                                )
                            }
                        }
                    }
                    if (tmdbLookup != null) {
                        ProvideTmdbPosterLookup(tmdbLookup) { body() }
                    } else {
                        body()
                    }
                }
            }
        }
        LoadStateOverlay(
            data = followingOverlay,
            modifier = Modifier.fillMaxSize(),
        )
    }

    val deleteLabel = stringResource(Res.string.common_delete)
    val cancelLabel = stringResource(Res.string.common_cancel)

    if (deleteDialog) {
        CouiFollowingConfirmDialog(
            title = stringResource(Res.string.common_delete_selected),
            text = stringResource(Res.string.following_delete_selected_message, selected.size),
            confirmLabel = deleteLabel,
            cancelLabel = cancelLabel,
            onConfirm = {
                onDeleteSelected()
                deleteDialog = false
            },
            onDismiss = { deleteDialog = false },
        )
    }

    val removing = singleDelete
    if (removing != null) {
        CouiFollowingConfirmDialog(
            title = stringResource(Res.string.common_delete),
            text = stringResource(Res.string.following_remove_message, removing.name.orEmpty()),
            confirmLabel = deleteLabel,
            cancelLabel = cancelLabel,
            onConfirm = {
                onDeleteItem(removing.id)
                singleDelete = null
            },
            onDismiss = { singleDelete = null },
        )
    }

    if (clearDialog) {
        CouiFollowingConfirmDialog(
            title = stringResource(Res.string.following_clear),
            text = stringResource(Res.string.following_clear_message),
            confirmLabel = deleteLabel,
            cancelLabel = cancelLabel,
            onConfirm = {
                onClearAll()
                clearDialog = false
            },
            onDismiss = { clearDialog = false },
        )
    }
}

@Composable
private fun CouiWeekdayFilterBar(
    items: List<FollowEntry>,
    today: Int,
    selectedDay: Int?,
    onSelectDay: (Int?) -> Unit,
) {
    val counts = remember(items) { FollowListRules.dayCounts(items) }
    val labels = WeekdayRes.map { stringResource(it) }
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        WeekdayChip(
            label = stringResource(Res.string.following_week),
            selected = selectedDay == null,
            onClick = { onSelectDay(null) },
            modifier = Modifier.weight(1f),
        )
        labels.forEachIndexed { index, label ->
            WeekdayChip(
                label = label,
                selected = selectedDay == index,
                badgeCount = counts[index] ?: 0,
                todayOutline = index == today,
                onClick = { onSelectDay(index) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CouiFollowingConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    CouiDialog(
        visible = true,
        title = title,
        message = text,
        confirmAction = CouiDialogAction(
            text = confirmLabel,
            onClick = {
                onConfirm()
                onDismiss()
            },
        ),
        dismissAction = CouiDialogAction(
            text = cancelLabel,
            onClick = onDismiss,
        ),
        onDismissRequest = onDismiss,
    )
}
