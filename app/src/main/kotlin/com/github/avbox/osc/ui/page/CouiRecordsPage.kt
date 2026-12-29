package com.github.avbox.osc.ui.page

import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.LayoutDirection
import com.github.avbox.osc.ui.components.CouiListActions
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import com.github.avbox.osc.util.VodKeys
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.bean.TmdbPosterCache
import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.ui.components.CouiCollapsingListScaffold
import com.github.avbox.osc.ui.components.LoadState
import com.github.avbox.osc.ui.components.LoadStateOverlay
import com.github.avbox.osc.ui.components.LoadStateOverlayData
import com.github.avbox.osc.ui.components.ProvideTmdbPosterLookup
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.segmentbutton.SegmentedControl
import org.jetbrains.compose.resources.stringResource

private enum class CouiRecordsMode {
    History,
    Collect,
}

private sealed interface CouiRecordsDialog {
    data object ClearHistory : CouiRecordsDialog
    data object ClearCollect : CouiRecordsDialog
    data object DeleteSelectedHistory : CouiRecordsDialog
    data object DeleteSelectedCollect : CouiRecordsDialog
    data class DeleteHistoryItem(val item: VodInfo) : CouiRecordsDialog
    data class DeleteCollectItem(val item: CollectRowModel) : CouiRecordsDialog
}



@Composable
fun CouiRecordsPage(
    state: RecordsUiState,
    actions: RecordsUiActions,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    historyLookup: TmdbPosterCache? = null,
    collectLookup: TmdbPosterCache? = null,
    scrollToTopSignal: Int = 0,
    currentCid: String? = null,
) {
    val layoutDirection = LocalLayoutDirection.current
    val navStart = contentPadding.calculateStartPadding(layoutDirection)
    val navEnd = contentPadding.calculateEndPadding(layoutDirection)
    val navBottom = contentPadding.calculateBottomPadding()

    var mode by rememberSaveable { mutableStateOf(CouiRecordsMode.History) }
    var dialog by remember { mutableStateOf<CouiRecordsDialog?>(null) }

    val historyListState = rememberLazyGridState()
    val collectListState = rememberLazyGridState()

    val isHistory = mode == CouiRecordsMode.History
    val editing = if (isHistory) state.historyEdit else state.collectEdit
    val canEdit = if (isHistory) {
        !state.historyIncognito && state.historyItems.isNotEmpty()
    } else {
        state.collectItems.isNotEmpty()
    }
    val selectedCount = if (isHistory) state.historySelected.size else state.collectSelected.size

    val overlayData = when {
        isHistory && state.historyIncognito -> LoadStateOverlayData(
            state = LoadState.Empty,
            emptyText = stringResource(Res.string.history_incognito),
            emptyIconRes = Res.drawable.ic_empty_record,
        )

        isHistory && state.historyLoading -> LoadStateOverlayData(state = LoadState.Loading)

        isHistory && state.historyItems.isEmpty() -> LoadStateOverlayData(
            state = LoadState.Empty,
            emptyText = stringResource(Res.string.history_empty),
            emptyIconRes = Res.drawable.ic_empty_record,
        )

        !isHistory && state.collectLoading -> LoadStateOverlayData(state = LoadState.Loading)

        !isHistory && state.collectItems.isEmpty() -> LoadStateOverlayData(
            state = LoadState.Empty,
            emptyText = stringResource(Res.string.collect_empty),
            emptyIconRes = Res.drawable.ic_empty_record,
        )

        else -> null
    }

    TabEditBackHandler(editing, actions.exitEdit)

    LaunchedEffect(mode) {
        actions.exitEdit()
        dialog = null
    }

    LaunchedEffect(state.historyItems) {
        actions.pruneHistorySelection(state.historyItems.map { historyKey(it) }.toSet())
    }

    LaunchedEffect(state.collectItems) {
        actions.pruneCollectSelection(state.collectItems.map { it.id }.toSet())
    }

    var historyScrollPending by remember { mutableStateOf(false) }

    LaunchedEffect(scrollToTopSignal) {
        if (scrollToTopSignal > 0) historyScrollPending = true
    }

    LaunchedEffect(mode, historyScrollPending) {
        if (mode == CouiRecordsMode.History && historyScrollPending) {
            historyScrollPending = false
            if (state.historyItems.isNotEmpty()) historyListState.animateScrollToItem(0)
        }
    }

    CouiCollapsingListScaffold(
        title = stringResource(Res.string.tab_records),
        scrollState = if (isHistory) historyListState else collectListState,
        startInset = navStart,
        endInset = navEnd,
        actions = {
            CouiListActions(
                visible = canEdit,
                editing = editing,
                hasSelection = selectedCount > 0,
                clearLabel = stringResource(if (isHistory) Res.string.history_clear else Res.string.collect_clear),
                onEdit = { if (isHistory) actions.enterHistoryEdit() else actions.enterCollectEdit() },
                onDone = { actions.exitEdit() },
                onDelete = {
                    dialog = when {
                        editing && isHistory -> CouiRecordsDialog.DeleteSelectedHistory
                        editing -> CouiRecordsDialog.DeleteSelectedCollect
                        isHistory -> CouiRecordsDialog.ClearHistory
                        else -> CouiRecordsDialog.ClearCollect
                    }
                },
            )
        },
    ) { topPad ->
        Column(Modifier.fillMaxSize().padding(top = topPad, end = navEnd)) {
            Box(
                Modifier.fillMaxWidth().padding(start = navStart + 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                SegmentedControl(
                    modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                    labels = listOf(stringResource(Res.string.history_title), stringResource(Res.string.common_collect)),
                    selectedIndex = if (isHistory) 0 else 1,
                    onSelected = { mode = if (it == 0) CouiRecordsMode.History else CouiRecordsMode.Collect },
                )
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(
                    targetState = mode,
                    transitionSpec = {
                        val towardsEnd = targetState == CouiRecordsMode.Collect
                        val sign = if (towardsEnd == (layoutDirection == LayoutDirection.Ltr)) 1 else -1
                        (fadeIn(tween(175)) + slideInHorizontally(tween(220)) { sign * it / 10 }) togetherWith
                            (fadeOut(tween(125)) + slideOutHorizontally(tween(180)) { -sign * it / 10 })
                    },
                    label = "recordsSegment",
                ) { m ->
                    when (m) {
                        CouiRecordsMode.History -> {
                            val body: @Composable () -> Unit = {
                                HistoryTab(
                                    items = state.historyItems,
                                    loading = state.historyLoading,
                                    episodeTotals = state.episodeTotals,
                                    playedPercents = state.playedPercents,
                                    incognito = state.historyIncognito,
                                    placementAnim = state.historyPlacementAnim,
                                    listState = historyListState,
                                    editMode = state.historyEdit,
                                    selected = state.historySelected,
                                    onToggleSelected = actions.toggleHistorySelected,
                                    onRequestDelete = { dialog = CouiRecordsDialog.DeleteHistoryItem(it) },
                                    onOpenItem = actions.openHistoryItem,
                                    navStart = navStart,
                                    navBottom = navBottom,
                                    topPadding = 4.dp,
                                )
                            }
                            if (historyLookup != null) {
                                ProvideTmdbPosterLookup(historyLookup) { body() }
                            } else {
                                body()
                            }
                        }

                        CouiRecordsMode.Collect -> {
                            val body: @Composable () -> Unit = {
                                CollectTab(
                                    items = state.collectItems,
                                    loading = state.collectLoading,
                                    placementAnim = state.collectPlacementAnim,
                                    unavailableKeys = state.collectUnavailable,
                                    columns = state.collectColumns,
                                    progressFor = { item ->
                                        val local = item.cid.isNullOrEmpty() || item.cid == currentCid
                                        if (local && !state.historyIncognito && !item.vodId.isNullOrBlank()) {
                                            state.playedPercents[VodKeys.of(item.sourceKey, item.vodId)]
                                        } else null
                                    },
                                    listState = collectListState,
                                    editMode = state.collectEdit,
                                    selected = state.collectSelected,
                                    onToggleSelected = actions.toggleCollectSelected,
                                    onRequestDelete = { dialog = CouiRecordsDialog.DeleteCollectItem(it) },
                                    onOpenItem = actions.openCollectItem,
                                    navStart = navStart,
                                    navBottom = navBottom,
                                    topPadding = 4.dp,
                                )
                            }
                            if (collectLookup != null) {
                                ProvideTmdbPosterLookup(collectLookup) { body() }
                            } else {
                                body()
                            }
                        }
                    }
                }
                LoadStateOverlay(data = overlayData, modifier = Modifier.fillMaxSize().padding(start = navStart, bottom = navBottom))
            }
        }
    }

    val request = when (val current = dialog) {
        null -> null

        CouiRecordsDialog.ClearHistory -> CouiDeleteRequest(
            title = stringResource(Res.string.history_clear),
            message = stringResource(Res.string.history_clear_message),
            onConfirm = { actions.clearHistory() },
        )

        CouiRecordsDialog.ClearCollect -> CouiDeleteRequest(
            title = stringResource(Res.string.collect_clear),
            message = stringResource(Res.string.collect_clear_message),
            onConfirm = { actions.clearCollect() },
        )

        CouiRecordsDialog.DeleteSelectedHistory -> CouiDeleteRequest(
            title = stringResource(Res.string.common_delete_selected),
            message = stringResource(Res.string.history_delete_selected_message, state.historySelected.size),
            onConfirm = {
                val targets = state.historyItems.filter { historyKey(it) in state.historySelected }
                actions.deleteHistoryItems(targets)
                actions.exitEdit()
            },
        )

        CouiRecordsDialog.DeleteSelectedCollect -> CouiDeleteRequest(
            title = stringResource(Res.string.common_delete_selected),
            message = stringResource(Res.string.collect_delete_selected_message, state.collectSelected.size),
            onConfirm = {
                val targets = state.collectItems.filter { it.id in state.collectSelected }
                actions.deleteCollectItems(targets)
                actions.exitEdit()
            },
        )

        is CouiRecordsDialog.DeleteHistoryItem -> CouiDeleteRequest(
            title = stringResource(Res.string.history_delete_title),
            message = stringResource(
                Res.string.history_delete_message,
                current.item.name ?: stringResource(Res.string.common_unnamed),
            ),
            onConfirm = { actions.deleteHistoryItems(listOf(current.item)) },
        )

        is CouiRecordsDialog.DeleteCollectItem -> CouiDeleteRequest(
            title = stringResource(Res.string.detail_uncollect),
            message = stringResource(
                Res.string.collect_uncollect_message,
                current.item.name ?: stringResource(Res.string.common_unnamed),
            ),
            onConfirm = { actions.deleteCollectItems(listOf(current.item)) },
        )
    }
    CouiDeleteDialog(request, onDismiss = { dialog = null })
}
