package com.github.avbox.desktop

import com.github.avbox.osc.data.settings.DanmuSettingsStore
import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.player.danmu.DanmakuApi
import com.github.avbox.osc.player.danmu.DanmuSourceText
import com.github.avbox.osc.util.AppLog
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.toast_danmu_not_found
import org.jetbrains.compose.resources.getString
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger

internal class DesktopDanmakuController(private val host: DesktopPlaybackSession) {

    private val seq = AtomicInteger()

    @Volatile
    private var job: Job? = null

    @Volatile
    private var lastRaw = ""

    @Volatile
    private var fallbackTried = false

    private var lastFromSource = false

    private fun currentVod() = host.vod ?: VodInfo(name = host.ui.title)

    fun load(raw: String, origin: String) {
        val source = raw.trim()
        if (source.isEmpty()) return
        lastRaw = source
        lastFromSource = origin == "source"
        if (!DanmuSettingsStore.current.open) {
            AppLog.i("echo-danmaku $origin skipped: disabled")
            return
        }
        if (!host.ui.danmuSessionOpen) {
            AppLog.i("echo-danmaku $origin skipped: session closed")
            return
        }
        val current = seq.incrementAndGet()
        val generation = host.playGeneration
        job?.cancel()
        DesktopDanmakuText.cancel()
        val episode = host.ui.episode
        val vod = currentVod()
        job = host.scope.launch {
            val startedAt = System.currentTimeMillis()
            val fromSource = origin == "source"
            val resolved = if (fromSource) {
                DanmakuApi.searchForPlayback(vod, episode, source, allowSearch = false).orEmpty()
            } else source
            if (current != seq.get() || generation != host.playGeneration) return@launch
            val text = DesktopDanmakuText.fetch(resolved, fromSource)
            val items = DanmuSourceText.parseForDisplay(text)
            val count = items.size
            if (current != seq.get() || generation != host.playGeneration) return@launch
            AppLog.i(
                "echo-danmaku $origin: length=" + text.length
                    + " count=" + count
                    + " cost=" + (System.currentTimeMillis() - startedAt) + "ms"
            )
            if (count == 0 && text.isNotEmpty()) {
                AppLog.i("echo-danmaku empty-sample: " + text.take(160).replace('\n', ' ').replace('\r', ' '))
            }
            host.postToUi {
                if (current != seq.get() || generation != host.playGeneration) return@postToUi
                host.ui.danmuItems = items
                if (count > 0 && !host.ui.tipLoading) {
                    host.ui.showTip("弹幕已加载（$count 条）", false)
                } else if (count == 0 && origin == "search") {
                    host.ui.showTip("未获取到弹幕内容", true)
                }
                if (count == 0 && fromSource) searchFallback(resolved)
            }
        }
    }

    fun resume() {
        if (host.ui.danmuItems.isNotEmpty()) return
        val raw = lastRaw
        if (raw.isNotEmpty()) {
            load(raw, if (lastFromSource) "source" else "resume")
            return
        }
        fallbackTried = false
        searchFallback()
    }

    fun clear() {
        seq.incrementAndGet()
        job?.cancel()
        job = null
        lastRaw = ""
        fallbackTried = false
        DesktopDanmakuText.cancel()
        host.ui.danmuSessionOpen = true
        host.ui.danmuItems = emptyList()
    }

    fun searchFallback(failed: String = "") {
        if (fallbackTried) return
        if (!DanmuSettingsStore.current.open || !host.ui.danmuSessionOpen) return
        fallbackTried = true
        val generation = host.playGeneration
        val key = host.sourceKey
        val current = seq.incrementAndGet()
        val vod = currentVod()
        val episode = host.ui.episode
        job?.cancel()
        job = host.scope.launch {
            val url = DesktopDanmakuText.searchOnce(
                vod = vod,
                episode = episode,
                source = DesktopConfigStore.current().source(key),
                failed = failed,
            ) ?: return@launch
            val missing = if (url.isEmpty()) getString(Res.string.toast_danmu_not_found) else null
            host.postToUi {
                if (current != seq.get() || generation != host.playGeneration) return@postToUi
                if (!DanmuSettingsStore.current.open || !host.ui.danmuSessionOpen) return@postToUi
                if (missing != null) host.ui.showTip(missing, true) else load(url, "auto")
            }
        }
    }
}
