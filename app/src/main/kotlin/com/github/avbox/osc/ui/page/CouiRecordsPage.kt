package com.github.avbox.osc.ui.page

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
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
import com.github.avbox.osc.ui.components.CouiBarIconButton
import com.github.avbox.osc.ui.components.CouiCollapsingListScaffold
import com.github.avbox.osc.ui.components.LoadState
import com.github.avbox.osc.ui.components.LoadStateOverlay
import com.github.avbox.osc.ui.components.LoadStateOverlayData
import com.github.avbox.osc.ui.components.ProvideTmdbPosterLookup
import com.github.avbox.osc.ui.platform.PlatformBackHandler
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.dialog.CouiDialogAction
import com.github.avbox.osc.ui.components.CouiBlurDialog as CouiDialog
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.painterResource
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
) {
    val layoutDirection = LocalLayoutDirection.current
    val navStart = contentPadding.calculateStartPadding(layoutDirection)
    val navEnd = contentPadding.calculateEndPadding(layoutDirection)
    val navBottom = contentPadding.calculateBottomPadding()
    val scheme = CouiTheme.colorScheme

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

    PlatformBackHandler(enabled = editing) { actions.exitEdit() }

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
            AnimatedContent(
                targetState = editing && canEdit,
                transitionSpec = {
                    fadeIn().togetherWith(fadeOut())
                },
                label = "recordsTopAction",
            ) { managing ->
                Row {
                    if (managing) {
                        CouiBarIconButton(
                            onClick = { actions.exitEdit() },
                        ) {
                            CouiIcon(
                                modifier = Modifier.size(22.dp),
                                painter = painterResource(Res.drawable.ic_check),
                                contentDescription = stringResource(Res.string.common_done),
                                tint = scheme.onSurface,
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        CouiBarIconButton(
                            onClick = {
                                dialog = if (isHistory) {
                                    CouiRecordsDialog.DeleteSelectedHistory
                                } else {
                                    CouiRecordsDialog.DeleteSelectedCollect
                                }
                            },
                            enabled = selectedCount > 0,
                        ) {
                            CouiIcon(
                                modifier = Modifier.size(22.dp),
                                painter = painterResource(Res.drawable.ic_delete),
                                contentDescription = stringResource(Res.string.common_delete_selected),
                                tint = scheme.onSurface,
                            )
                        }
                    } else if (canEdit) {
                        CouiBarIconButton(
                            onClick = {
                                if (isHistory) actions.enterHistoryEdit() else actions.enterCollectEdit()
                            },
                        ) {
                            CouiIcon(
                                modifier = Modifier.size(22.dp),
                                painter = painterResource(Res.drawable.ic_edit),
                                contentDescription = stringResource(Res.string.common_edit),
                                tint = scheme.onSurface,
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        CouiBarIconButton(
                            onClick = {
                                dialog = if (isHistory) {
                                    CouiRecordsDialog.ClearHistory
                                } else {
                                    CouiRecordsDialog.ClearCollect
                                }
                            },
                        ) {
                            CouiIcon(
                                modifier = Modifier.size(22.dp),
                                painter = painterResource(Res.drawable.ic_delete),
                                contentDescription = if (isHistory) {
                                    stringResource(Res.string.history_clear)
                                } else {
                                    stringResource(Res.string.collect_clear)
                                },
                                tint = scheme.onSurface,
                            )
                        }
                    }
                }
            }
        },
    ) { topPad ->
        val segments: @Composable () -> Unit = {
            SegmentedControl(
                modifier = Modifier.fillMaxWidth(),
                labels = listOf(
                    stringResource(Res.string.history_title),
                    stringResource(Res.string.common_collect),
                ),
                selectedIndex = if (mode == CouiRecordsMode.History) 0 else 1,
                onSelected = { index ->
                    mode = if (index == 0) CouiRecordsMode.History else CouiRecordsMode.Collect
                },
            )
        }
        if (overlayData != null) {
            Box(Modifier.fillMaxWidth().padding(start = 16.dp + navStart, end = 16.dp + navEnd, top = topPad + 8.dp)) {
                segments()
            }
        } else {
            AnimatedContent(
                targetState = mode,
                transitionSpec = { fadeIn().togetherWith(fadeOut()) },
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
                                topPadding = topPad + 8.dp,
                                header = segments,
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
                                listState = collectListState,
                                editMode = state.collectEdit,
                                selected = state.collectSelected,
                                onToggleSelected = actions.toggleCollectSelected,
                                onRequestDelete = { dialog = CouiRecordsDialog.DeleteCollectItem(it) },
                                onOpenItem = actions.openCollectItem,
                                navStart = navStart,
                                navBottom = navBottom,
                                topPadding = topPad + 8.dp,
                                header = segments,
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
        }
        LoadStateOverlay(
            data = overlayData,
            modifier = Modifier.fillMaxSize(),
        )
    }

    val cancelLabel = stringResource(Res.string.common_cancel)
    val deleteLabel = stringResource(Res.string.common_delete)
    val dismissed: () -> Unit = { dialog = null }

    when (val current = dialog) {
        null -> Unit

        CouiRecordsDialog.ClearHistory -> CouiConfirmDialog(
            title = stringResource(Res.string.history_clear),
            text = stringResource(Res.string.history_clear_message),
            confirmLabel = deleteLabel,
            cancelLabel = cancelLabel,
            onConfirm = { actions.clearHistory() },
            onDismiss = dismissed,
        )

        CouiRecordsDialog.ClearCollect -> CouiConfirmDialog(
            title = stringResource(Res.string.collect_clear),
            text = stringResource(Res.string.collect_clear_message),
            confirmLabel = deleteLabel,
            cancelLabel = cancelLabel,
            onConfirm = { actions.clearCollect() },
            onDismiss = dismissed,
        )

        CouiRecordsDialog.DeleteSelectedHistory -> CouiConfirmDialog(
            title = stringResource(Res.string.common_delete_selected),
            text = stringResource(Res.string.history_delete_selected_message, state.historySelected.size),
            confirmLabel = deleteLabel,
            cancelLabel = cancelLabel,
            onConfirm = {
                val targets = state.historyItems.filter { historyKey(it) in state.historySelected }
                actions.deleteHistoryItems(targets)
                actions.exitEdit()
            },
            onDismiss = dismissed,
        )

        CouiRecordsDialog.DeleteSelectedCollect -> CouiConfirmDialog(
            title = stringResource(Res.string.common_delete_selected),
            text = stringResource(Res.string.collect_delete_selected_message, state.collectSelected.size),
            confirmLabel = deleteLabel,
            cancelLabel = cancelLabel,
            onConfirm = {
                val targets = state.collectItems.filter { it.id in state.collectSelected }
                actions.deleteCollectItems(targets)
                actions.exitEdit()
            },
            onDismiss = dismissed,
        )

        is CouiRecordsDialog.DeleteHistoryItem -> CouiConfirmDialog(
            title = stringResource(Res.string.history_delete_title),
            text = stringResource(
                Res.string.history_delete_message,
                current.item.name ?: stringResource(Res.string.common_unnamed),
            ),
            confirmLabel = deleteLabel,
            cancelLabel = cancelLabel,
            onConfirm = { actions.deleteHistoryItems(listOf(current.item)) },
            onDismiss = dismissed,
        )

        is CouiRecordsDialog.DeleteCollectItem -> CouiConfirmDialog(
            title = stringResource(Res.string.detail_uncollect),
            text = stringResource(
                Res.string.collect_uncollect_message,
                current.item.name ?: stringResource(Res.string.common_unnamed),
            ),
            confirmLabel = deleteLabel,
            cancelLabel = cancelLabel,
            onConfirm = { actions.deleteCollectItems(listOf(current.item)) },
            onDismiss = dismissed,
        )
    }
}

@Composable
private fun CouiConfirmDialog(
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
