package com.github.avbox.osc.ui.page

import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import com.github.avbox.osc.ui.components.selectionProgress
import com.github.avbox.osc.ui.components.CouiListActions
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.avbox.osc.bean.TmdbPosterCache
import com.github.avbox.osc.ui.components.CouiCollapsingListScaffold
import com.github.avbox.osc.ui.components.LoadState
import com.github.avbox.osc.ui.components.LoadStateOverlay
import com.github.avbox.osc.ui.components.LoadStateOverlayData
import com.github.avbox.osc.ui.components.ProvideTmdbPosterLookup
import com.github.avbox.osc.ui.components.WeekdayRes
import com.github.avbox.osc.ui.components.motionEffectsSpec
import com.github.avbox.osc.ui.components.motionSpatialSpec
import com.github.avbox.osc.ui.uniqueLazyKeys
import com.github.avbox.osc.util.VodKeys
import com.github.avbox.shared.ui.resources.*
import com.github.avbox.osc.ui.components.CouiCapsuleButton
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.stringResource

private sealed interface CouiFollowingDialog {
    data object DeleteSelected : CouiFollowingDialog
    data object ClearAll : CouiFollowingDialog
    data class DeleteItem(val item: FollowRowModel) : CouiFollowingDialog
}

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
    var dialog by remember { mutableStateOf<CouiFollowingDialog?>(null) }

    val follows = remember(items) { items.map { it.follow } }
    val visible = remember(items, selectedDay) { FollowListRules.visible(items, selectedDay) }

    val followingOverlay = when {
        loading -> LoadStateOverlayData(state = LoadState.Loading)
        items.isEmpty() -> LoadStateOverlayData(
            state = LoadState.Empty,
            emptyText = stringResource(Res.string.following_empty),
            emptyIconRes = Res.drawable.ic_tab_following,
        )

        else -> null
    }

    TabEditBackHandler(editMode, onExitEdit)
    LaunchedEffect(follows) { onPruneSelection(follows.map { it.id }.toSet()) }
    LaunchedEffect(selectedDay) { if (items.isNotEmpty()) listState.scrollToItem(0) }

    CouiCollapsingListScaffold(
        title = stringResource(Res.string.tab_following),
        scrollState = listState,
        startInset = navStart,
        endInset = navEnd,
        actions = {
            CouiListActions(
                visible = items.isNotEmpty() || editMode,
                editing = editMode,
                hasSelection = selected.isNotEmpty(),
                clearLabel = stringResource(Res.string.following_clear),
                onEdit = { onEnterEdit(null) },
                onDone = onExitEdit,
                onDelete = {
                    dialog = if (editMode) CouiFollowingDialog.DeleteSelected else CouiFollowingDialog.ClearAll
                },
            )
        },
    ) { topPad ->
        if (items.isNotEmpty()) BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val emptyPadding = ((maxHeight - topPad - navBottom) * 0.22f).coerceAtLeast(16.dp)
            val gap = 12.dp
            val availableWidth = maxWidth - 32.dp - navStart - navEnd
            val fontScale = LocalDensity.current.fontScale.coerceIn(1f, 1.6f)
            val minWidth = 112.dp + 164.dp * fontScale
            val columns = ((availableWidth + gap) / (minWidth + gap)).toInt().coerceIn(1, 3)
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
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalArrangement = Arrangement.spacedBy(gap),
                ) {
                    item(key = "following_filters", span = { GridItemSpan(maxLineSpan) }) {
                        CouiWeekdayFilterBar(items, today, selectedDay, onSelectDay)
                    }
                    if (!loading && visible.isEmpty()) {
                        item(key = "following_day_empty", span = { GridItemSpan(maxLineSpan) }) {
                            Column(
                                modifier = Modifier.fillMaxWidth().animateItem(
                                    fadeInSpec = effectsSpec, placementSpec = placementSpec, fadeOutSpec = effectsSpec,
                                ).padding(vertical = emptyPadding),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                CouiText(
                                    text = stringResource(Res.string.following_day_empty),
                                    kind = CouiTextKind.ItemSummary,
                                    color = scheme.onSurfaceVariant,
                                )
                                CouiCapsuleButton(onClick = { onSelectDay(null) }, style = CouiButtonStyle.Transparent) {
                                    CouiText(
                                        text = stringResource(Res.string.following_view_week),
                                        kind = CouiTextKind.Button,
                                        color = scheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                    itemsIndexed(if (loading) emptyList() else visible, key = { index, _ -> itemKeys.getOrElse(index) { "__idx_$index" } }) { _, entry ->
                        val follow = entry.follow
                        val key = VodKeys.of(follow.sourceKey, follow.vodId)
                        CouiFollowCard(
                            follow = follow,
                            history = entry.history,
                            totalEpisodes = episodeTotals[key],
                            playedPercent = playedPercents[key],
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
                                if (editMode) onToggleSelected(follow.id)
                                else dialog = CouiFollowingDialog.DeleteItem(follow)
                            },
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
        LoadStateOverlay(
            data = followingOverlay,
            modifier = Modifier.fillMaxSize(),
        )
    }

    val request = when (val current = dialog) {
        null -> null
        CouiFollowingDialog.DeleteSelected -> CouiDeleteRequest(
            title = stringResource(Res.string.common_delete_selected),
            message = stringResource(Res.string.following_delete_selected_message, selected.size),
            onConfirm = onDeleteSelected,
        )
        is CouiFollowingDialog.DeleteItem -> CouiDeleteRequest(
            title = stringResource(Res.string.common_delete),
            message = stringResource(Res.string.following_remove_message, current.item.name.orEmpty()),
            onConfirm = { onDeleteItem(current.item.id) },
        )
        CouiFollowingDialog.ClearAll -> CouiDeleteRequest(
            title = stringResource(Res.string.following_clear),
            message = stringResource(Res.string.following_clear_message),
            onConfirm = onClearAll,
        )
    }
    CouiDeleteDialog(request, onDismiss = { dialog = null })
}

@Composable
internal fun CouiWeekdayFilterBar(
    items: List<FollowEntry>,
    today: Int,
    selectedDay: Int?,
    onSelectDay: (Int?) -> Unit,
) {
    val counts = remember(items) { FollowListRules.dayCounts(items) }
    val colors = CouiTheme.colorScheme
    val weekSelected = selectedDay == null
    val weekProgress = selectionProgress(weekSelected)
    val weekInteraction = remember { MutableInteractionSource() }
    Column(
        Modifier.fillMaxWidth().selectableGroup()
            .background(colors.card, CouiShape(22.dp, 3f))
            .padding(top = 2.dp, bottom = 10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CouiText(
                modifier = Modifier.weight(1f),
                text = stringResource(Res.string.following_section_week, items.size),
                kind = CouiTextKind.ItemSummary,
                color = colors.onSurfaceVariant,
            )
            Box(
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .selectable(weekSelected, weekInteraction, indication = null, role = Role.Tab) { onSelectDay(null) },
                contentAlignment = Alignment.Center,
            ) {
                CouiText(
                    modifier = Modifier.clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.1f + 0.9f * weekProgress))
                        .couiButtonFeedback(interactionSource = weekInteraction)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    text = stringResource(Res.string.following_week),
                    kind = CouiTextKind.GroupTitle,
                    color = lerp(colors.accentOnSurface, colors.onAccent, weekProgress),
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            WeekdayRes.forEachIndexed { day, resource ->
                CouiDayFilter(
                    label = stringResource(resource),
                    selected = day == selectedDay,
                    today = day == today,
                    count = counts[day] ?: 0,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectDay(day) },
                )
            }
        }
    }
}

@Composable
private fun CouiDayFilter(
    label: String,
    selected: Boolean,
    today: Boolean,
    count: Int,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val progress = selectionProgress(selected)
    val textColor = if (today) colors.accentOnSurface else colors.onSurface
    val countColor = if (count == 0) colors.onSurfaceVariant.copy(alpha = 0.55f) else colors.onSurfaceVariant
    val description = stringResource(
        if (today) Res.string.following_today_pending else Res.string.following_day_pending,
        label, count,
    )
    Box(
        modifier = modifier.defaultMinSize(minHeight = 64.dp)
            .semantics { contentDescription = description }
            .selectable(selected, interaction, indication = null, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 1.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Spacer(Modifier.size(4.dp).background(if (today) colors.accent else Color.Transparent, CircleShape))
            Box(
                modifier = Modifier.widthIn(max = 40.dp).fillMaxWidth().aspectRatio(1f)
                    .clip(CircleShape)
                    .drawBehind {
                        if (progress > 0f) drawCircle(
                            color = colors.accent, alpha = progress,
                            radius = size.minDimension * (0.35f + 0.15f * progress),
                        )
                    }
                    .couiButtonFeedback(interactionSource = interaction),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = label,
                    modifier = Modifier.padding(horizontal = 3.dp),
                    style = rememberCouiTextStyle(CouiTextKind.ItemTitle).copy(
                        color = lerp(textColor, colors.onAccent, progress),
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = 14.sp),
                )
            }
            BasicText(
                text = when {
                    count == 0 -> "–"
                    count > 99 -> "99+"
                    else -> count.toString()
                },
                style = rememberCouiTextStyle(CouiTextKind.GroupTitle).copy(
                    color = lerp(countColor, colors.accentOnSurface, progress),
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = 12.sp),
            )
        }
    }
}
