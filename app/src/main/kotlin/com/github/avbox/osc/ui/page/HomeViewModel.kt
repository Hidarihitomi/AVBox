package com.github.avbox.osc.ui.page

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.avbox.osc.R
import com.github.avbox.osc.boot.AppBootstrap
import com.github.avbox.osc.api.ApiConfig
import com.github.avbox.osc.api.SearchSourcesState
import com.github.avbox.osc.api.SortAdjuster
import com.github.avbox.osc.api.TmdbPoster
import com.github.avbox.osc.bean.AbsSortXml
import com.github.avbox.osc.bean.AbsXml
import com.github.avbox.osc.bean.HomeKind
import com.github.avbox.osc.bean.HomePosterRequest
import com.github.avbox.osc.bean.Movie
import com.github.avbox.osc.bean.MovieSort
import com.github.avbox.osc.bean.SearchRuleResult
import com.github.avbox.osc.bean.SourceBean
import com.github.avbox.osc.bean.TmdbPosterCache
import com.github.avbox.osc.sourcedata.SourceRuntimeState
import com.github.avbox.osc.sourcedata.SourceQueries
import com.github.avbox.osc.util.BootGuard
import com.github.avbox.osc.util.AppContextHolder
import com.github.avbox.osc.util.KVKeys
import com.github.avbox.osc.util.HistoryHelper
import com.github.avbox.osc.util.HomeLayout
import com.github.avbox.osc.util.KV
import com.github.avbox.osc.util.AppLog
import com.github.avbox.osc.util.LanguageManager
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import com.github.avbox.osc.data.CurrentSubscription
import com.github.avbox.osc.data.settings.CategoryFilterStore
import com.github.avbox.osc.data.AppGraph
import com.github.avbox.osc.data.settings.HomeSettingsStore
import com.github.avbox.osc.data.settings.HomeSourceOrderStore
import com.github.avbox.osc.data.settings.SearchSettingsStore
import com.github.avbox.osc.data.settings.UiSettingsStore
import com.github.avbox.osc.ui.components.toVodInfo
import com.github.avbox.osc.ui.settings.SearchSettingsUi
import com.github.avbox.osc.ui.settings.UiSettingsUi
import com.github.avbox.osc.ui.settings.toUi
import kotlinx.coroutines.withContext

class HomeViewModel : ViewModel(), TmdbPosterCache {

    override fun tmdbCachedPoster(name: String?, year: Int, altName: String?): String? =
        TmdbPoster.cachedPoster(name, year, altName)

    private var animationSource = false
    private var categoriesById = emptyMap<String, String?>()

    private fun categoryOf(video: Movie.Video): String? {
        val rawId = video.sourceTypeId
        if (rawId != null) categoriesById[rawId]?.let { return it }
        return if (video.tid > 0) categoriesById[video.tid.toString()] else null
    }

    override fun cachedVideoPoster(video: Movie.Video): String? =
        TmdbPoster.cachedHomePoster(video, TmdbPoster.homeKind(video, categoryOf(video), animationSource))

    fun heroPosters(
        videos: List<Movie.Video>,
        partitions: List<HomePartitionUi>,
    ): List<HomePosterRequest> = videos.take(HERO_VIDEO_COUNT).map { video ->
        val category = categoryOf(video)
        val explicit = TmdbPoster.homeKind(video, category, animationSource = false)
        val kind = if (explicit != HomeKind.Unknown) explicit else {
            partitionKind(video, partitions) ?: TmdbPoster.homeKind(video, category, animationSource)
        }
        HomePosterRequest(video, kind)
    }

    // A recommendation can occur in generic sections before its real category. Match by ID, not title.
    private fun partitionKind(video: Movie.Video, partitions: List<HomePartitionUi>): HomeKind? {
        for (section in partitions) {
            val match = section.videos.firstOrNull { entry ->
                entry === video || (!video.id.isNullOrBlank() && entry.id == video.id && entry.sourceKey == video.sourceKey)
            } ?: continue
            val kind = TmdbPoster.homeKind(match, section.sort.name, animationSource = false)
            if (kind != HomeKind.Unknown) return kind
        }
        return null
    }

    suspend fun resolveHomePoster(request: HomePosterRequest): String? = TmdbPoster.homePoster(request)

    private fun str(resId: Int, vararg args: Any): String {
        val context = AppContextHolder.context() ?: return ""
        return LanguageManager.localized(context).getString(resId, *args)
    }

    data class Rec(val state: HomePartitionState, val videos: List<Movie.Video>)

    companion object {
        const val HERO_VIDEO_COUNT = 5
    }

    private val _currentSource = MutableStateFlow<SourceBean?>(null)
    val searchSources = SearchSourcesState.state

    val searchSettings: StateFlow<SearchSettingsUi> = SearchSettingsStore.state
        .map { it.toUi() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SearchSettingsStore.current.toUi())

    val uiSettings: StateFlow<UiSettingsUi> = UiSettingsStore.state
        .map { it.toUi() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, UiSettingsStore.current.toUi())

    val homeLayout: StateFlow<HomeLayout> = HomeSettingsStore.state
        .map { it.layout }
        .stateIn(viewModelScope, SharingStarted.Eagerly, HomeSettingsStore.current.layout)

    fun applySourceSelection(keys: Set<String>) = SearchSourcesState.applySelection(keys)

    fun addSearchRule(pattern: String, onResult: (SearchRuleResult) -> Unit) {
        viewModelScope.launch { onResult(SearchSourcesState.addRule(pattern)) }
    }

    fun removeSearchRule(pattern: String) = SearchSourcesState.removeRule(pattern)

    fun setExactMatch(value: Boolean) = SearchSettingsStore.setExactMatch(value)

    fun setHomeLayout(value: HomeLayout) = HomeSettingsStore.setLayout(value)

    val subscriptionCid = AppBootstrap.subscriptionCid
    val currentSource = _currentSource.asStateFlow()
    private val _sources = MutableStateFlow<List<SourceBean>>(emptyList())
    val sources = _sources.asStateFlow()
    private val _subscribeItems = MutableStateFlow<List<SubscribeSource>>(emptyList())
    val subscribeItems = _subscribeItems.asStateFlow()
    private val _activeSubscribeIndex = MutableStateFlow(-1)
    val activeSubscribeIndex = _activeSubscribeIndex.asStateFlow()
    private val _allSorts = MutableStateFlow<List<MovieSort.SortData>>(emptyList())
    val allSorts = _allSorts.asStateFlow()
    private val _sorts = MutableStateFlow<List<MovieSort.SortData>>(emptyList())
    val sorts = _sorts.asStateFlow()
    private val _rec = MutableStateFlow(Rec(HomePartitionState.Loading, emptyList()))
    val rec = _rec.asStateFlow()
    private val _partitions = MutableStateFlow<List<HomePartitionUi>>(emptyList())
    val partitions = _partitions.asStateFlow()

    private val _pageLoading = MutableStateFlow(true)
    val pageLoading = _pageLoading.asStateFlow()
    private val sortsLoaded = MutableStateFlow(false)
    private val bootReady = MutableStateFlow(false)
    private val _pageErrorEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val pageErrorEvents: SharedFlow<String> = _pageErrorEvents.asSharedFlow()

    private val _sortLoadFailed = MutableStateFlow(false)
    val sortLoadFailed = _sortLoadFailed.asStateFlow()
    private var sortRetried = false
    private val listRetried = HashSet<String>()

    private val scope = viewModelScope
    private val sortViewModel = SourceQueries.create()
    private val actionViewModel = SourceQueries.create()
    private val recViewModel = SourceQueries.create()
    private val loaders = HashMap<String, PartitionLoader>()
    private val loadSemaphore = Semaphore(2)
    private var loadGeneration = 0
    private var loadingSourceKey: String? = null
    private var filterCid = ""
    private var configReloading = false
    private var watchdogJob: Job? = null

    private val _activeSortId = MutableStateFlow<String?>(null)
    val activeSortId: StateFlow<String?> = _activeSortId.asStateFlow()

    var defaultLiveLaunched = false
        private set

    var lastBackTime = 0L
        private set

    fun markDefaultLiveLaunched() {
        defaultLiveLaunched = true
    }

    fun onBackPressedOnce(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastBackTime < 2000) return true
        lastBackTime = now
        return false
    }

    suspend fun isVideoCollected(video: Movie.Video): Boolean = withContext(Dispatchers.IO) {
        AppGraph.collectRepository.isVodCollect(video.sourceKey, video.id)
    }

    fun toggleVideoCollect(video: Movie.Video, toCollect: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (toCollect) {
                AppGraph.collectRepository.insertVodCollect(video.sourceKey, toVodInfo(video))
            } else {
                AppGraph.collectRepository.deleteVodCollect(video.sourceKey, toVodInfo(video))
            }
        }
    }

    private val _actionMessages = MutableSharedFlow<String>(
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val actionMessages: SharedFlow<String> = _actionMessages.asSharedFlow()

    init {
        scope.launch { sortViewModel.sortResult.flow.collect { onSortResult(it) } }
        scope.launch { recViewModel.sortResult.flow.collect { onRecResult(it) } }
        scope.launch {
            actionViewModel.actionResult.flow.collect { json ->
                val msg = json?.optString("msg").orEmpty()
                if (msg.isNotEmpty()) _actionMessages.tryEmit(msg)
            }
        }
        scope.launch {
            subscriptionCid.drop(1).collect {
                configReloading = true
                reload()
            }
        }
        filterCid = CurrentSubscription.cid()
        _sources.value = HomeSourceOrderStore.restore(filterCid, defaultSourceOrder())
        _currentSource.value = ApiConfig.get().homeSourceBean()
        refreshSubscribes()
        scope.launch {
            AppBootstrap.state.collect {
                bootReady.value = it is AppBootstrap.Boot.Ready
                if (it is AppBootstrap.Boot.Ready) {
                    configReloading = false
                    loadHome()
                }
            }
        }
        scope.launch {
            combine(bootReady, rec, sortsLoaded) { ready, r, loaded ->
                ready && loaded && r.state != HomePartitionState.Loading
            }.collect { ready ->
                if (ready && _pageLoading.value) {
                    _pageLoading.value = false
                }
            }
        }
    }

    override fun onCleared() {
        val staleLoaders = ArrayList(loaders.values)
        loaders.clear()
        staleLoaders.forEach { it.release() }
    }

    fun reload() {
        AppLog.i("echo--sort-reload")
        SourceRuntimeState.clearRuntimeCache()
        loadHome()
    }

    fun defaultSourceOrder(): List<SourceBean> = ApiConfig.get().switchSourceBeanList()

    fun saveSourceOrder(ordered: List<SourceBean>) {
        val current = _sources.value
        if (filterCid != CurrentSubscription.cid()) return
        if (ordered.size != current.size || ordered.toSet() != current.toSet()) return
        val original = defaultSourceOrder()
        if (original.size != current.size || original.toSet() != current.toSet()) return
        if (ordered == original) HomeSourceOrderStore.reset(filterCid)
        else if (ordered != current) HomeSourceOrderStore.save(filterCid, ordered)
        _sources.value = ordered
    }

    fun switchSource(bean: SourceBean) {
        AppLog.i("echo--sort-switch: key=${bean.key}")
        ApiConfig.get().setSourceBean(bean)
        _currentSource.value = bean
        loadHome()
    }

    fun isSubscribeDisabled(item: SubscribeSource): Boolean = BootGuard.isDisabledSource(item.url)

    fun switchSubscribe(item: SubscribeSource) {
        AppBootstrap.switchVodSubscription(item.url)
    }

    fun refreshSubscribes() {
        val items = vodSubscribes()
        val active = KV.get(KVKeys.API_URL, "")
        _subscribeItems.value = items
        _activeSubscribeIndex.value = items.indexOfFirst {
            it.url == active || HistoryHelper.isApiLineSourceOf(it.url, active)
        }
    }

    fun loadHome() {
        filterCid = CurrentSubscription.cid()
        _sources.value = HomeSourceOrderStore.restore(filterCid, defaultSourceOrder())
        refreshSubscribes()
        val home = ApiConfig.get().homeSourceBean()
        loadingSourceKey = if (home.key.isNullOrEmpty()) null else home.key
        AppLog.i("echo--sort-loadHome: key=${loadingSourceKey} name=${home.name} srcCount=${_sources.value.size}")
        _currentSource.value = home
        categoriesById = emptyMap()
        animationSource = false
        _pageLoading.value = true
        sortsLoaded.value = false
        _sortLoadFailed.value = false
        sortRetried = false
        listRetried.clear()
        _rec.value = Rec(HomePartitionState.Loading, emptyList())
        _partitions.value = emptyList()
        val staleLoaders = ArrayList(loaders.values)
        loaders.clear()
        staleLoaders.forEach { it.release() }
        loadGeneration++
        armWatchdog()
        sortViewModel.getSort(loadingSourceKey, HomeSettingsStore.current.layout == HomeLayout.Horizontal)
    }

    private fun onHomeLoadTimeout() {
        val recLoading = _rec.value.state == HomePartitionState.Loading
        val partitionLoading = _partitions.value.any { it.state == HomePartitionState.Loading }
        if (!recLoading && !partitionLoading) return
        if (recLoading) {
            _rec.value = Rec(HomePartitionState.Error, emptyList())
        }
        if (partitionLoading) {
            _partitions.value = _partitions.value.map { p ->
                if (p.state == HomePartitionState.Loading) p.copy(state = HomePartitionState.Error) else p
            }
        }
        _pageErrorEvents.tryEmit(
            if (recLoading) str(R.string.home_load_failed)
            else str(R.string.home_load_partial_timeout)
        )
        _pageLoading.value = false
    }

    

    private fun enableDisabledSubscribeAndReload(): Boolean {
        val active = KV.get(KVKeys.API_URL, "")
        val candidates = ArrayList<String>()
        if (active.isNotEmpty()) candidates.add(active)
        _subscribeItems.value
            .filter { it.url == active || HistoryHelper.isApiLineSourceOf(it.url, active) }
            .forEach { if (it.url !in candidates) candidates.add(it.url) }
        val disabled = candidates.firstOrNull { BootGuard.isDisabledSource(it) } ?: return false
        AppLog.i("echo--sort-retry-enable-disabled: url=$disabled")
        BootGuard.enableSource(disabled)
        refreshSubscribes()
        _sortLoadFailed.value = false
        _pageLoading.value = true
        AppBootstrap.retry()
        return true
    }

     
    fun retryHome() {
        if (enableDisabledSubscribeAndReload()) return
        loadHome()
    }

    fun retryPartition(partition: HomePartitionUi) {
        if (partition.state != HomePartitionState.Error) return
        if (enableDisabledSubscribeAndReload()) return
        listRetried.remove(partition.sort.id)
        _partitions.value = _partitions.value.map {
            if (it.sort.id == partition.sort.id) it.copy(state = HomePartitionState.Loading) else it
        }
        requestPartition(partition, HomePartitionUi.FIRST_PAGE)
    }

    fun retrySort() {
        if (enableDisabledSubscribeAndReload()) return
        val key = loadingSourceKey ?: return
        AppLog.i("echo--sort-manual-retry: key=$key")
        _sortLoadFailed.value = false
        sortRetried = true
        _rec.value = Rec(HomePartitionState.Loading, emptyList())
        sortsLoaded.value = false
        _pageLoading.value = true
        armWatchdog()
        sortViewModel.getSort(key, HomeSettingsStore.current.layout == HomeLayout.Horizontal)
    }

    fun ensureLoaded(sortId: String) {
        _activeSortId.value = sortId
        val current = _partitions.value.firstOrNull { it.sort.id == sortId } ?: return
        if (current.state != HomePartitionState.Idle) return
        _partitions.value = _partitions.value.map {
            if (it.sort.id == sortId) it.copy(state = HomePartitionState.Loading) else it
        }
        requestPartition(current, HomePartitionUi.FIRST_PAGE)
    }

    fun onLayoutChanged() {
        if (HomeSettingsStore.current.layout != HomeLayout.Horizontal) return
        val idle = _partitions.value.filter { it.state == HomePartitionState.Idle }
        if (idle.isNotEmpty()) {
            _partitions.value = _partitions.value.map {
                if (it.state == HomePartitionState.Idle) it.copy(state = HomePartitionState.Loading) else it
            }
            idle.forEach { p -> requestPartition(p, HomePartitionUi.FIRST_PAGE) }
        }
        val key = loadingSourceKey
        val hasRecSort = _allSorts.value.any { it.id == "my0" }
        if (key != null && hasRecSort && _rec.value.videos.isEmpty() &&
            _rec.value.state != HomePartitionState.Loading
        ) {
            _rec.value = Rec(HomePartitionState.Loading, emptyList())
            recViewModel.getSort(key, true)
        }
    }

    private fun onSortResult(absXml: AbsSortXml?) {
        val key = loadingSourceKey
        if (key == null) {
            AppLog.i("echo--sort-null-key: srcName=${_currentSource.value?.name} srcCount=${_sources.value.size} absXml=${absXml != null} reloading=$configReloading")
            if (configReloading) return
            _rec.value = Rec(HomePartitionState.Empty, emptyList())
            _partitions.value = emptyList()
            _sorts.value = emptyList()
            _allSorts.value = emptyList()
            sortsLoaded.value = true
            return
        }
        if (absXml?.sourceKey != null && absXml.sourceKey != key) {
            AppLog.i("echo--sort-stale-drop: key=$key absKey=${absXml.sourceKey}")
            return
        }

        if (absXml != null && absXml.loadFailed) {
            if (!sortRetried) {
                sortRetried = true
                AppLog.i("echo--sort-retry: src=$key")
                sortViewModel.getSort(key, HomeSettingsStore.current.layout == HomeLayout.Horizontal)
                return
            }
            AppLog.i("echo--sort-failed: src=$key")
            _sortLoadFailed.value = true
            _rec.value = Rec(HomePartitionState.Empty, emptyList())
            _partitions.value = emptyList()
            _sorts.value = emptyList()
            _allSorts.value = emptyList()
            sortsLoaded.value = true
            return
        }

        AppLog.i("echo--sort-result: src=$key hasClasses=${absXml?.classes?.sortList != null} sortSize=${absXml?.classes?.sortList?.size}")
        val sortList = absXml?.classes?.sortList
        val adjusted = if (sortList != null) {
            SortAdjuster.adjustSort(key, sortList, true)
        } else {
            SortAdjuster.adjustSort(key, ArrayList(), true)
        }
        adjusted.forEach { CategoryFilterStore.restore(filterCid, key, it) }
        _allSorts.value = adjusted
        categoriesById = adjusted.associate { it.id.orEmpty() to it.name }
        animationSource = TmdbPoster.isAnimationSource(_currentSource.value?.name, key, adjusted.mapNotNull { it.name })

        val recSort = adjusted.firstOrNull { it.id == "my0" }
        if (recSort != null) {
            loadRec(absXml)
        } else {
            _rec.value = Rec(HomePartitionState.Empty, emptyList())
        }

        val visible = adjusted.filter { it.id != "my0" }
        if (visible.isEmpty() && absXml != null && absXml.videoList.isNullOrEmpty()) {
            if (!sortRetried) {
                sortRetried = true
                AppLog.i("echo--sort-empty-retry: src=$key sortSize=${absXml.classes?.sortList?.size}")
                val gen = loadGeneration
                scope.launch {
                    delay(2000)
                    if (loadingSourceKey == key && loadGeneration == gen) {
                        sortViewModel.getSort(key, HomeSettingsStore.current.layout == HomeLayout.Horizontal)
                    }
                }
                return
            }
            AppLog.i("echo--sort-empty-final: src=$key sortSize=${absXml.classes?.sortList?.size}")
            _sortLoadFailed.value = true
            _rec.value = Rec(HomePartitionState.Empty, emptyList())
            _partitions.value = emptyList()
            _sorts.value = emptyList()
            _allSorts.value = emptyList()
            sortsLoaded.value = true
            return
        }
        _sorts.value = visible
        val vertical = HomeSettingsStore.current.layout == HomeLayout.Vertical
        val active = _activeSortId.value?.takeIf { id -> visible.any { it.id == id } } ?: visible.firstOrNull()?.id
        _activeSortId.value = active
        val newPartitions = visible.map { sort ->
            if (vertical && sort.id != active) {
                HomePartitionUi(sort, HomePartitionState.Idle, emptyList(), HomePartitionUi.FIRST_PAGE, 0)
            } else {
                HomePartitionUi(sort, HomePartitionState.Loading, emptyList(), HomePartitionUi.FIRST_PAGE, 0)
            }
        }
        _partitions.value = newPartitions
        AppLog.i("echo--sort-partitions: n=${newPartitions.size}")
        sortsLoaded.value = true
        newPartitions
            .filter { it.state == HomePartitionState.Loading }
            .forEach { p -> requestPartition(p, HomePartitionUi.FIRST_PAGE) }
    }

    private fun loadRec(absXml: AbsSortXml?) {
        val videos = absXml?.videoList ?: emptyList()
        _rec.value = if (videos.isEmpty()) Rec(HomePartitionState.Empty, videos) else Rec(HomePartitionState.Ready, videos)
    }

    private fun onRecResult(absXml: AbsSortXml?) {
        val key = loadingSourceKey ?: return
        if (absXml?.sourceKey != null && absXml.sourceKey != key) return
        loadRec(absXml)
    }

    private class LoaderResult(val stale: Boolean, val absXml: AbsXml?)

    private fun armWatchdog() {
        watchdogJob?.cancel()
        watchdogJob = scope.launch {
            delay(20_000)
            onHomeLoadTimeout()
        }
    }

    private fun requestPartition(current: HomePartitionUi, page: Int) {
        val generation = loadGeneration
        val sourceKey = loadingSourceKey
        val loader = loaders.getOrPut(current.sort.id.orEmpty()) { PartitionLoader(sourceKey, current.sort) }
        scope.launch {
            loadSemaphore.withPermit {
                if (generation != loadGeneration || loader.released || loader.sourceKey != loadingSourceKey) return@withPermit
                armWatchdog()
                val result = suspendCancellableCoroutine<LoaderResult> { cont ->
                    loader.request(page) { r -> if (cont.isActive) cont.resume(r) }
                }
                if (!result.stale) {
                    applyPartitionResult(current.sort.id.orEmpty(), page, result.absXml)
                }
            }
        }
    }

    private fun applyPartitionResult(sortId: String, page: Int, absXml: AbsXml?) {
        if (absXml == null && page == HomePartitionUi.FIRST_PAGE) {
            if (listRetried.add(sortId)) {
                AppLog.i("echo--list-retry: sort=$sortId pg=$page")
                val current = _partitions.value.firstOrNull { it.sort.id == sortId } ?: return
                requestPartition(current, HomePartitionUi.FIRST_PAGE)
            } else {
                AppLog.i("echo--list-failed: sort=$sortId pg=$page")
                _partitions.value = _partitions.value.map { p ->
                    if (p.sort.id == sortId) p.copy(state = HomePartitionState.Error) else p
                }
            }
            return
        }
        val videos = absXml?.movie?.videoList ?: emptyList()
        AppLog.i("echo--list-result: src=${loadingSourceKey} sort=$sortId pg=$page n=${videos.size}")
        val maxPage = absXml?.movie?.pagecount ?: 0
        _partitions.value = _partitions.value.map { p ->
            if (p.sort.id != sortId) {
                p
            } else if (videos.isEmpty() && page == HomePartitionUi.FIRST_PAGE) {
                HomePartitionUi(p.sort, HomePartitionState.Empty, emptyList(), HomePartitionUi.FIRST_PAGE, maxPage)
            } else {
                val merged = if (page == 0) videos else p.videos + videos
                HomePartitionUi(p.sort, HomePartitionState.Ready, merged, page + 1, maxPage)
            }
        }
        fillRecFromPartition()
    }

    private fun fillRecFromPartition() {
        if (_rec.value.videos.isNotEmpty()) return
        val first = _partitions.value.firstOrNull {
            it.state == HomePartitionState.Ready && it.videos.isNotEmpty()
        } ?: return
        _rec.value = Rec(HomePartitionState.Ready, first.videos.take(HERO_VIDEO_COUNT))
    }

    fun loadMorePartition(partition: HomePartitionUi) {
        if (partition.state != HomePartitionState.Ready || !partition.hasMore) return
        val loader = loaders[partition.sort.id] ?: return
        if (loader.busy) return
        requestPartition(partition, partition.nextPage)
    }

    fun applyFilter(partition: HomePartitionUi, filterSelect: Map<String, String>) {
        // State updates can copy a partition; its sort identity still belongs to this load.
        if (_partitions.value.none { it.sort === partition.sort }) return
        partition.sort.filterSelect = HashMap(filterSelect)
        CategoryFilterStore.save(filterCid, loadingSourceKey, partition.sort)
        _partitions.value = _partitions.value.map {
            if (it.sort.id == partition.sort.id) {
                HomePartitionUi(it.sort, HomePartitionState.Loading, emptyList(), HomePartitionUi.FIRST_PAGE, 0)
            } else {
                it
            }
        }
        requestPartition(partition.copy(sort = partition.sort), HomePartitionUi.FIRST_PAGE)
    }

    fun handleAction(video: Movie.Video) {
        actionViewModel.action(video.sourceKey, video.action)
    }

    fun refreshPartitions() {
        val vertical = HomeSettingsStore.current.layout == HomeLayout.Vertical
        val active = _activeSortId.value
        val targets = if (vertical) {
            _partitions.value.filter { it.sort.id == active }
        } else {
            _partitions.value
        }
        _partitions.value = _partitions.value.map { p ->
            if (targets.any { it.sort.id == p.sort.id }) {
                HomePartitionUi(p.sort, HomePartitionState.Loading, emptyList(), HomePartitionUi.FIRST_PAGE, 0)
            } else {
                p
            }
        }
        targets.forEach { p -> requestPartition(p, HomePartitionUi.FIRST_PAGE) }
    }

    private inner class PartitionLoader(val sourceKey: String?, val sort: MovieSort.SortData) {
        private val svm = SourceQueries.create()
        @Volatile
        private var pending: ((LoaderResult) -> Unit)? = null

        @Volatile
        var busy: Boolean = false
            private set

        @Volatile
        var released: Boolean = false
            private set

        private val observeScope = CoroutineScope(
            SupervisorJob(viewModelScope.coroutineContext[Job]) + Dispatchers.Main.immediate
        )

        init {
            observeScope.launch {
                svm.listResult.flow.collect { abs ->
                    val current = pending
                    pending = null
                    busy = false
                    current?.invoke(LoaderResult(stale = false, absXml = abs))
                }
            }
        }

        fun request(page: Int, onDone: (LoaderResult) -> Unit) {
            pending?.invoke(LoaderResult(stale = true, absXml = null))
            pending = onDone
            busy = true
            svm.getList(sourceKey, sort, page)
        }

        fun release() {
            released = true
            pending?.invoke(LoaderResult(stale = true, absXml = null))
            pending = null
            busy = false
            observeScope.cancel()
        }
    }
}
