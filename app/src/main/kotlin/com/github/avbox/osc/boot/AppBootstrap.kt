package com.github.avbox.osc.boot

import com.github.avbox.osc.ui.platform.PlatformToast
import com.github.catvod.Proxy
import com.github.avbox.osc.R
import com.github.avbox.osc.api.ApiConfig
import com.github.avbox.osc.api.BootGeneration
import com.github.avbox.osc.player.danmu.DanmakuApi
import com.github.avbox.osc.player.danmu.DanmakuEnv
import com.github.avbox.osc.player.danmu.DanmakuMessage
import com.github.avbox.osc.api.SearchSourcesState
import com.github.avbox.osc.api.ConfigRepository
import com.github.avbox.osc.data.CurrentSubscription
import com.github.avbox.osc.data.PlaybackPorts
import com.github.avbox.osc.io.FileUtils
import com.github.avbox.osc.server.ControlManager
import com.github.avbox.osc.server.ServerQueryPort
import com.github.avbox.osc.server.ServerQueryPorts
import com.github.avbox.osc.util.BootGuard
import com.github.avbox.osc.player.PlaybackService
import com.github.avbox.osc.player.PlayerTextFormat
import com.github.avbox.osc.player.thirdparty.PlayerCatalog
import com.github.avbox.osc.ui.platform.DanmuSource
import com.github.avbox.osc.ui.platform.PlaySettingsPort
import com.github.avbox.osc.data.settings.DanmuSettingsStore
import com.github.avbox.osc.data.settings.PlaybackSettingsStore
import com.github.avbox.osc.util.KVKeys

import com.github.avbox.osc.util.KV
import com.github.avbox.osc.util.AppLog
import com.github.avbox.osc.util.MD5
import com.github.avbox.osc.util.Probe
import com.github.avbox.osc.util.AppContextHolder
import com.github.avbox.osc.player.PlaybackDashSlot
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object AppBootstrap {

    sealed interface Boot {
        data object Loading : Boot
        data class Ready(val epoch: Long) : Boot
        data class Error(val msg: String) : Boot
    }

    private val _state = MutableStateFlow<Boot>(Boot.Loading)
    val state: StateFlow<Boot> = _state

    private val subscriptionCidFlow: MutableStateFlow<String> by lazy {
        MutableStateFlow(CurrentSubscription.cid())
    }

    val subscriptionCid: StateFlow<String> get() = subscriptionCidFlow

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val settingsScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val bootGeneration = BootGeneration()
    private val initMutex = Mutex()
    private val invalidationMutex = Mutex()
    private var started = false

    // Generation changes and state publication must be atomic with respect to each
    // other. Never hold this monitor across loading, parsing or search refresh.
    @Synchronized
    private fun beginLoad(): Long {
        val generation = bootGeneration.next()
        _state.value = Boot.Loading
        return generation
    }

    @Synchronized
    private fun publishIfCurrent(generation: Long, error: String? = null, refreshed: Boolean = false): Boolean {
        if (!bootGeneration.isLatest(generation)) return false
        _state.value = when {
            error != null -> Boot.Error(error)
            refreshed -> Boot.Ready(bootGeneration.next())
            else -> Boot.Ready(generation)
        }
        return true
    }

    private fun installServerPorts() {
        ServerQueryPorts.ports = object : ServerQueryPort {
            override fun danmuEpisodeIndex(label: String): String = DanmakuApi.episodeIndex(label)

            override fun dashData(): String? = PlaybackDashSlot.data

            override fun proxyLocal(params: MutableMap<String, String>): Array<Any?>? =
                ApiConfig.get().proxyLocal(params)
        }
        ControlManager.onProxyPortReady = { Proxy.set(it) }
        val startedPort = ControlManager.get().startedPort()
        if (startedPort > 0) Proxy.set(startedPort)
    }

    private fun installUiPorts() {
        DanmakuApi.env = object : DanmakuEnv {
            override fun enabled(): Boolean = DanmuSettingsStore.current.open

            override fun configApi(): String = ApiConfig.get().getDanmaku()

            override fun message(key: DanmakuMessage): String {
                val resId = when (key) {
                    DanmakuMessage.DIRECT_RESULT -> R.string.danmu_online
                    DanmakuMessage.SEARCH_API_EMPTY -> R.string.danmu_search_api_empty
                    DanmakuMessage.URL_EMPTY -> R.string.danmu_url_empty
                    DanmakuMessage.CONTENT_EMPTY -> R.string.danmu_content_empty
                    DanmakuMessage.SEARCH_FAILED -> R.string.danmu_search_failed
                }
                return AppContextHolder.context()?.getString(resId).orEmpty()
            }
        }
        DanmuSource.canSearch = { DanmakuApi.hasSearchApi() }
        DanmuSource.search = { word, episode ->
            runCatching { DanmakuApi.searchList(word, episode) }
        }
        DanmuSource.load = { item -> runCatching { DanmakuApi.loadSearchResult(item) } }
        DanmuSource.cancel = { DanmakuApi.cancel() }
        PlaySettingsPort.playerTypes = { PlayerCatalog.all() }
        PlaySettingsPort.playerName = { PlayerCatalog.name(it) }
        PlaySettingsPort.renderName = { PlayerTextFormat.renderName(it) }
        PlaySettingsPort.scaleName = { PlayerTextFormat.scaleName(it) }
    }

    private fun installSettingsEffects() {
        settingsScope.launch {
            PlaybackSettingsStore.state
                .map { it.kernelPrewarm }
                .drop(1)
                .distinctUntilChanged()
                .collect { enabled ->
                    AppContextHolder.context()?.let { PlaybackService.onPrewarmPreferenceChanged(it, enabled) }
                }
        }
    }

    fun start() {
        if (started) return
        started = true
        installServerPorts()
        installUiPorts()
        installSettingsEffects()
        val generation = beginLoad()
        scope.launch {
            Probe.trace("boot:bootstrapRepair") { FileUtils.repairBogusNativeLibs() }
            Probe.trace("boot:bootstrapBootGuard") { BootGuard.disableBootLoopingSource() }
            Probe.trace("boot:bootstrapServer") { ControlManager.get().startServer() }
            startInit(forceFresh = false, offline = false, generation = generation)
        }
    }

    fun retry() {
        val generation = beginLoad()
        ApiConfig.get().cancelPendingLoads()
        startInit(forceFresh = true, offline = false, generation = generation)
    }

    fun continueOffline() {
        startInit(forceFresh = false, offline = true, generation = beginLoad())
    }

    fun onApiUrlChanged() {
        val generation = beginLoad()
        ApiConfig.get().cancelPendingLoads()
        AppLog.debugI("echo-switch: request")
        scope.launch {
            invalidationMutex.withLock {
                if (!bootGeneration.isLatest(generation)) return@launch
                val startedAt = System.currentTimeMillis()
                ApiConfig.get().invalidateVodConfig()
                AppLog.debugI("echo-switch: invalidate dt=" + (System.currentTimeMillis() - startedAt) + "ms")
                SearchSourcesState.refresh()
                if (!bootGeneration.isLatest(generation)) return@launch
                subscriptionCidFlow.value = CurrentSubscription.cid()
            }
            startInit(forceFresh = true, offline = false, generation = generation)
        }
    }

    @Synchronized
    internal fun switchForNavigation(cid: String): Long {
        if (cid != CurrentSubscription.cid()) switchVodSubscription(cid)
        return bootGeneration.current()
    }

    @Synchronized
    internal fun isCurrentSubscription(cid: String, generation: Long): Boolean =
        bootGeneration.isLatest(generation) && CurrentSubscription.cid() == cid

    @Synchronized
    fun switchVodSubscription(url: String): Boolean {
        val followLive = ApiConfig.isLiveFollowVod()
        if (ConfigRepository.switchVodSource(url)) {
            ApiConfig.get().invalidateLiveConfig()
            return followLive
        }
        onApiUrlChanged()
        return followLive
    }

    private fun startInit(forceFresh: Boolean, offline: Boolean, generation: Long) {
        scope.launch {
            initMutex.withLock {
                if (!bootGeneration.isLatest(generation)) {
                    return@withLock
                }
                var dataInitOk = offline
                var jarInitOk = offline
                if (!dataInitOk) {
                    val err = awaitLoadConfig(forceFresh)
                    if (err != null) {
                        if (err == "-1") {
                            dataInitOk = true
                            jarInitOk = true
                        } else {
                            publishIfCurrent(generation, error = err)
                            return@withLock
                        }
                    } else {
                        if (!bootGeneration.isLatest(generation)) return@withLock
                        dataInitOk = true
                        if (ApiConfig.get().getSpider().isNullOrEmpty()) jarInitOk = true
                    }
                }
                if (dataInitOk && !jarInitOk) {
                    val err = awaitLoadJar()
                    jarInitOk = true
                    if (!err.isNullOrEmpty() && bootGeneration.isLatest(generation)) toast(err)
                }
                if (dataInitOk && jarInitOk && bootGeneration.isLatest(generation)) {
                    ApiConfig.get().warmSearchSpiders()
                    SearchSourcesState.refresh()
                    if (!publishIfCurrent(generation)) return@withLock
                    if (!offline && !forceFresh) {
                        scheduleConfigRefresh(generation)
                        scheduleLiveConfigRefresh(generation)
                    }
                }
            }
        }
    }

    private const val CONFIG_CACHE_TTL_MS = 12 * 60 * 60 * 1000L

    private const val CONFIG_REFRESH_DELAY_MS = 4_000L

    private fun scheduleConfigRefresh(generation: Long) {
        scope.launch {
            delay(CONFIG_REFRESH_DELAY_MS)
            if (!bootGeneration.isLatest(generation)) return@launch
            ApiConfig.get().refreshConfigIfChanged { newBody, oldBody ->
                applyRefreshedConfig(newBody, oldBody, generation)
            }
        }
    }

    private fun scheduleLiveConfigRefresh(generation: Long) {
        scope.launch {
            delay(CONFIG_REFRESH_DELAY_MS)
            if (!bootGeneration.isLatest(generation)) return@launch
            ApiConfig.get().refreshLiveConfigIfChanged()
        }
    }

    private fun applyRefreshedConfig(newBody: String, oldBody: String, generation: Long) {
        scope.launch {
            initMutex.withLock {
                if (!bootGeneration.isLatest(generation)) return@withLock
                if (PlaybackPorts.ports?.hasAttachedPage() == true) {
                    AppLog.debugI("echo-config-refresh: deferred")
                    return@withLock
                }
                if (oldBody.isEmpty()) {
                    AppLog.debugI("echo-config-refresh: no baseline")
                    return@withLock
                }
                val apiUrl = synchronized(this@AppBootstrap) {
                    if (!bootGeneration.isLatest(generation)) return@withLock
                    ConfigRepository.vodUrl()
                }
                fun stillCurrent() = bootGeneration.isLatest(generation) && ConfigRepository.vodUrl() == apiUrl
                try {
                    ApiConfig.get().applyRefreshedConfig(apiUrl, newBody)
                } catch (th: Throwable) {
                    AppLog.e("AppBootstrap", th)
                    if (stillCurrent()) rollbackConfig(apiUrl, oldBody)
                    return@withLock
                }
                if (!stillCurrent()) return@withLock
                if (!ApiConfig.get().getSpider().isNullOrEmpty()) {
                    val jarErr = try {
                        awaitLoadJar()
                    } catch (th: Throwable) {
                        AppLog.e("AppBootstrap", th)
                        "jar load failed"
                    }
                    if (!stillCurrent()) return@withLock
                    if (jarErr != null) {
                        rollbackConfig(apiUrl, oldBody)
                        return@withLock
                    }
                }
                ApiConfig.get().warmSearchSpiders()
                SearchSourcesState.refresh()
                if (stillCurrent() && publishIfCurrent(generation, refreshed = true)) {
                    AppLog.debugI("echo-config-refresh: applied")
                }
            }
        }
    }

    private fun rollbackConfig(apiUrl: String, oldBody: String) {
        if (oldBody.isEmpty()) return
        try {
            ApiConfig.get().restoreConfigCache(apiUrl, oldBody)
            ApiConfig.get().applyRefreshedConfig(apiUrl, oldBody)
            AppLog.debugI("echo-config-refresh: rollback")
        } catch (th: Throwable) {
            AppLog.e("AppBootstrap", th)
        }
    }

    private fun useCachedConfig(): Boolean {
        val apiUrl = KV.get(KVKeys.API_URL, "")
        if (!apiUrl.startsWith("http://") && !apiUrl.startsWith("https://")) return false
        val app = AppContextHolder.context() ?: return false
        val cache = File(app.filesDir, requireNotNull(MD5.encode(apiUrl)) { "md5 of api url failed" })
        return cache.exists() &&
            System.currentTimeMillis() - cache.lastModified() < CONFIG_CACHE_TTL_MS
    }

    private suspend fun awaitLoadConfig(forceFresh: Boolean): String? {
        return ApiConfig.get().loadConfig(!forceFresh && useCachedConfig())
    }

    private suspend fun awaitLoadJar(): String? {
        return ApiConfig.get().loadJar(false, ApiConfig.get().getSpider())
    }

    private fun toast(msg: String?) {
        if (msg.isNullOrEmpty()) return
        PlatformToast.show(msg)
    }
}
