package com.github.avbox.osc.player.danmu

import android.text.TextUtils
import com.github.avbox.osc.data.settings.DanmuSettingsStore
import com.github.avbox.osc.io.FileUtils
import com.github.avbox.osc.player.controller.PlayerControlApi
import com.github.avbox.osc.ui.settings.toUi
import com.github.avbox.osc.util.AppLog
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withContext
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class DanmuLoadController(private val controller: PlayerControlApi?) {

    fun interface LoadCallback {
        fun onFailed()
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val loadSeq = AtomicInteger()

    private var loadJob: Job? = null

    private var items: List<DanmuItem> = emptyList()

    private var danmuText: String = ""

    private var danmuTitle: String = ""

    private var danmuEpisode: String = ""

    private var temporarilyClosed: Boolean = false

    private var overlayHidden: Boolean = false

    private var parseFailed: Boolean = false

    private var loadCallback: LoadCallback? = null

    init {
        applySettings(false)
        scope.launch {
            DanmuSettingsStore.state.collect { publish() }
        }
        scope.launch {
            DanmuSettingsStore.state
                .map { it.open }
                .distinctUntilChanged()
                .drop(1)
                .filter { it }
                .collect { applySettings(false) }
        }
    }

    @Suppress("UNUSED_PARAMETER")
    fun applySettings(reload: Boolean) {
        if (DanmuSettingsStore.current.open && items.isEmpty() && !parseFailed && danmuText.isNotEmpty()) {
            parse(danmuText)
            return
        }
        publish()
    }

    fun check(danmu: String?) {
        check(danmu, "", "")
    }

    fun check(danmu: String?, title: String?, episode: String?) {
        check(danmu, title, episode, null)
    }

    fun check(danmu: String?, title: String?, episode: String?, callback: LoadCallback?) {
        loadJob?.cancel()
        DanmuSourceText.cancel()
        loadCallback = callback
        temporarilyClosed = false
        parseFailed = false
        danmuText = if (danmu.isNullOrEmpty()) "" else danmu.trim { it <= ' ' }
        danmuTitle = if (title.isNullOrEmpty()) "" else title
        danmuEpisode = if (episode.isNullOrEmpty()) "" else episode
        loadSeq.incrementAndGet()
        items = emptyList()
        val hasDanmu = !TextUtils.isEmpty(danmuText)
        controller?.setHasDanmu(hasDanmu)
        publish()
        if (!hasDanmu || !DanmuSettingsStore.current.open) return
        parse(danmuText)
    }

    fun reset() {
        DanmakuApi.cancel()
        loadSeq.incrementAndGet()
        loadJob?.cancel()
        DanmuSourceText.cancel()
        temporarilyClosed = false
        parseFailed = false
        danmuText = ""
        danmuTitle = ""
        danmuEpisode = ""
        items = emptyList()
        loadCallback = null
        controller?.setHasDanmu(false)
        publish()
    }

    fun reloadForPlayback() {
        publish()
    }

    fun toggle(): Boolean {
        temporarilyClosed = !temporarilyClosed
        if (!temporarilyClosed && items.isEmpty() && danmuText.isNotEmpty() && DanmuSettingsStore.current.open) {
            parseFailed = false
            parse(danmuText)
        }
        publish()
        return !temporarilyClosed
    }

    fun setOverlayHidden(hidden: Boolean) {
        if (overlayHidden == hidden) return
        overlayHidden = hidden
        publish()
    }

    fun destroy() {
        scope.cancel()
        reset()
    }

    private fun parse(danmu: String) {
        val seq = loadSeq.incrementAndGet()
        AppLog.i("echo-danmu load title: " + danmuTitle + ", episode: " + danmuEpisode + ", source: " + sourceSummary(danmu))
        val fromSource = loadCallback != null
        loadJob?.cancel()
        loadJob = scope.launch {
            val parsed = withContext(Dispatchers.IO) {
                val text = when {
                    danmu.startsWith("file") -> FileUtils.read(danmu)
                    fromSource -> DanmuSourceText.fetchForPlayback(danmu)
                    else -> DanmuSourceText.fetch(danmu) { seq != loadSeq.get() }
                }
                DanmuSourceText.parseForDisplay(text)
            }
            if (seq != loadSeq.get()) return@launch
            items = parsed
            parseFailed = parsed.isEmpty()
            AppLog.i("echo-danmu parsed count: " + parsed.size)
            if (parseFailed) notifyLoadFailed(seq) else clearLoadCallback(seq)
            publish()
        }
    }

    private fun publish() {
        val state = controller?.getUiState() ?: return
        val visible = DanmuSettingsStore.current.open &&
            !temporarilyClosed &&
            !overlayHidden &&
            items.isNotEmpty()
        state.updateDanmuItems(items)
        state.updateDanmuSettings(DanmuSettingsStore.current.toUi())
        state.updateDanmuVisible(visible)
    }

    private fun clearLoadCallback(seq: Int) {
        if (seq == loadSeq.get()) loadCallback = null
    }

    private fun notifyLoadFailed(seq: Int) {
        if (seq != loadSeq.get() || loadCallback == null) return
        val callback = loadCallback
        loadCallback = null
        callback?.onFailed()
    }

    private fun sourceSummary(danmu: String?): String {
        if (danmu.isNullOrEmpty()) return ""
        if (danmu.startsWith("http") || danmu.startsWith("file")) return danmu.substringBefore(':')
        return "inline xml length=" + danmu.length
    }
}
