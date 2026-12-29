package com.github.avbox.osc.ui.page

import com.github.avbox.osc.boot.AppBootstrap
import com.github.avbox.osc.api.TmdbPoster
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.avbox.osc.bean.TmdbPosterCache
import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.data.AppGraph
import com.github.avbox.osc.data.EpisodeTotals
import com.github.avbox.osc.util.FollowDays
import com.github.avbox.osc.data.FollowRepository
import com.github.avbox.osc.data.HistoryRepository
import com.github.avbox.osc.data.PlaybackProgress
import com.github.avbox.osc.data.VodFollow
import com.github.avbox.osc.event.UiChange
import com.github.avbox.osc.event.UiEvents
import com.github.avbox.osc.data.settings.UiSettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal fun VodFollow.toRowModel(): FollowRowModel = FollowRowModel(
    id = id,
    cid = cid,
    sourceKey = sourceKey,
    vodId = vodId,
    name = name,
    pic = pic,
    updateDays = updateDays,
    updateHour = updateHour,
    updateMinute = updateMinute,
    addedTime = addedTime,
)

internal class FollowingViewModel(
    private val follows: FollowRepository = AppGraph.followRepository,
    private val history: HistoryRepository = AppGraph.historyRepository,
) : ViewModel(), TmdbPosterCache {

    val currentCid: String get() = AppGraph.followRepository.currentCid()

    override fun tmdbCachedPoster(name: String?, year: Int, altName: String?): String? =
        TmdbPoster.cachedPoster(name, year, altName)

    private val _loading = MutableStateFlow(true)
    val loading = _loading.asStateFlow()
    private val _items = MutableStateFlow<List<FollowEntry>>(emptyList())
    val items = _items.asStateFlow()
    private val _episodeTotals = MutableStateFlow<Map<String, Int>>(emptyMap())
    val episodeTotals = _episodeTotals.asStateFlow()
    private val _playedPercents = MutableStateFlow<Map<String, Int>>(emptyMap())
    val playedPercents = _playedPercents.asStateFlow()
    private val _today = MutableStateFlow(FollowDays.todayIndex())
    val today = _today.asStateFlow()

    private val _selectedDay = MutableStateFlow<Int?>(_today.value)
    val selectedDay = _selectedDay.asStateFlow()
    private val _editMode = MutableStateFlow(false)
    val editMode = _editMode.asStateFlow()
    private val _selected = MutableStateFlow<Set<Int>>(emptySet())
    val selected = _selected.asStateFlow()

    private val historyTick = MutableStateFlow(0)

    init {
        observeHistoryChanges()
        viewModelScope.launch(Dispatchers.IO) {
            combine(follows.observeAll(), historyTick) { list, _ -> list }
                .map { list -> list.map { follow -> FollowEntry(follow.toRowModel(), resolveHistory(follow), emptySet()) } }
                .collect {
                    _items.value = it
                    _episodeTotals.value = EpisodeTotals.snapshot()
                    _loading.value = false
                }
        }
        viewModelScope.launch(Dispatchers.IO) {
            PlaybackProgress.percents.collect { map ->
                _playedPercents.value = if (UiSettingsStore.current.incognito) emptyMap() else map
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            AppBootstrap.subscriptionCid.drop(1).collect { historyTick.value++ }
        }
        viewModelScope.launch {
            AppBootstrap.state.collect { boot ->
                if (boot is AppBootstrap.Boot.Ready) historyTick.value++
            }
        }
    }

    private fun observeHistoryChanges() {
        viewModelScope.launch {
            UiEvents.changes.collect { change ->
                if (change is UiChange.HistoryChanged) historyTick.value++
            }
        }
    }

    fun enterPage() {
        val today = FollowDays.todayIndex()
        _today.value = today
        selectDay(today)
    }

    fun refresh() {
        _today.value = FollowDays.todayIndex()
        historyTick.value++
    }

    private suspend fun resolveHistory(follow: VodFollow): VodInfo? =
        if (UiSettingsStore.current.incognito) {
            null
        } else {
            history.getVodInfo(follow.sourceKey.orEmpty(), follow.vodId.orEmpty())
        }

    fun selectDay(day: Int?) {
        _selectedDay.value = day
    }

    fun enterEdit(id: Int? = null) {
        _editMode.value = true
        _selected.value = if (id == null) emptySet() else setOf(id)
    }

    fun exitEdit() {
        _editMode.value = false
        _selected.value = emptySet()
    }

    fun toggleSelected(id: Int) {
        _selected.value = if (id in _selected.value) _selected.value - id else _selected.value + id
    }

    fun pruneSelection(ids: Set<Int>) {
        val pruned = _selected.value.intersect(ids)
        if (pruned.size != _selected.value.size) _selected.value = pruned
        if (ids.isEmpty()) _editMode.value = false
    }

    fun deleteSelected() {
        val ids = _selected.value.toList()
        if (ids.isEmpty()) return
        exitEdit()
        viewModelScope.launch(Dispatchers.IO) {
            follows.deleteSelected(ids)
        }
    }

    fun delete(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            follows.deleteSelected(listOf(id))
        }
    }

    fun clearAll() {
        viewModelScope.launch(Dispatchers.IO) {
            val ids = follows.observeAll().first().map { it.id }
            if (ids.isNotEmpty()) follows.deleteSelected(ids)
        }
    }
}
