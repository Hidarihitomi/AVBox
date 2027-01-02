package com.github.avbox.osc.ui.page

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.avbox.osc.boot.AppBootstrap
import com.github.avbox.osc.util.SubscribeList
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

@Composable
fun FollowingPageHost(active: Boolean, contentPadding: PaddingValues = PaddingValues(0.dp)) {
    val vm: FollowingViewModel = viewModel()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val items by vm.items.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val selectedDay by vm.selectedDay.collectAsStateWithLifecycle()
    val editMode by vm.editMode.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val episodeTotals by vm.episodeTotals.collectAsStateWithLifecycle()
    val playedPercents by vm.playedPercents.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()

    LaunchedEffect(vm, active) {
        if (active) vm.enterPage()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refresh() }

    CouiFollowingPage(
        items = items,
        loading = loading,
        today = today,
        selectedDay = selectedDay,
        editMode = editMode,
        selected = selected,
        episodeTotals = episodeTotals,
        playedPercents = playedPercents,
        contentPadding = contentPadding,
        tmdbLookup = vm,
        onSelectDay = { vm.selectDay(it) },
        onEnterEdit = { vm.enterEdit(it) },
        onExitEdit = { vm.exitEdit() },
        onToggleSelected = { vm.toggleSelected(it) },
        onPruneSelection = { vm.pruneSelection(it) },
        onDeleteSelected = { vm.deleteSelected() },
        onDeleteItem = { vm.delete(it) },
        onClearAll = { vm.clearAll() },
        onOpenItem = { follow ->
            cancelPendingReopen()
            val cid = follow.cid.orEmpty()
            when {
                cid.isEmpty() || (cid == vm.currentCid && AppBootstrap.state.value !is AppBootstrap.Boot.Loading) ->
                    context.jumpToDetail(follow.vodId, follow.sourceKey, follow.name, follow.pic)

                SubscribeList.vodUrls().contains(cid) ->
                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        reopenViaSubscription(
                            context = context,
                            cid = cid,
                            sourceKey = follow.sourceKey,
                            vodId = follow.vodId,
                            name = follow.name,
                            pic = follow.pic,
                        )
                    }

                else -> context.jumpToSearch(follow.name.orEmpty())
            }
        },
    )
}
