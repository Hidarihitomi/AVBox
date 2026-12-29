package com.github.avbox.osc.data

import com.github.avbox.osc.event.UiChange
import com.github.avbox.osc.event.UiEvents

import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.util.AppLog
import com.github.avbox.osc.data.settings.UiSettingsStore

object HistoryWriter {

    fun write(sourceKey: String, info: VodInfo) {
        if (UiSettingsStore.current.incognito) return
        val cid = CurrentSubscription.cid()
        WatchProgressStore.enqueue {
            if (UiSettingsStore.current.incognito || CurrentSubscription.cid() != cid) return@enqueue
            writeNow(sourceKey, info)
        }
    }

    fun touch(sourceKey: String?, info: VodInfo?) {
        if (UiSettingsStore.current.incognito) return
        val vod = info ?: return
        val vodId = vod.id?.takeIf { it.isNotEmpty() }
        val key = resolveWriteKey(sourceKey, vod)
        if (vodId == null || key.isEmpty()) {
            AppLog.i("echo-history touch skipped key=" + key + " id=" + vod.id)
            return
        }
        val cid = CurrentSubscription.cid()
        WatchProgressStore.enqueue {
            if (UiSettingsStore.current.incognito || CurrentSubscription.cid() != cid) return@enqueue
            touchNow(key, vodId)
        }
    }

    internal fun resolveWriteKey(sourceKey: String?, info: VodInfo): String =
        sourceKey?.takeIf { it.isNotEmpty() } ?: info.sourceKey.orEmpty()

    private suspend fun touchNow(sourceKey: String, vodId: String) {
        val updated = try {
            AppGraph.historyRepository.touchVodRecord(sourceKey, vodId)
        } catch (th: Throwable) {
            AppLog.e("HistoryWriter", "echo-history touch failed: " + th, th)
            return
        }
        if (!updated) {
            AppLog.i("echo-history touch no-row key=" + sourceKey + "|" + vodId)
            return
        }
        AppLog.i("echo-history touch key=" + sourceKey + "|" + vodId)
        UiEvents.post(UiChange.HistoryChanged)
    }

    private suspend fun writeNow(sourceKey: String, info: VodInfo) {
        try {
            AppGraph.historyRepository.insertVodRecord(sourceKey, info)
        } catch (th: Throwable) {
            AppLog.e("HistoryWriter", "echo-history insert failed: " + th, th)
            return
        }
        UiEvents.post(UiChange.HistoryChanged)
    }
}
