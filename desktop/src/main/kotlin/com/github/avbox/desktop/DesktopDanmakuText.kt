package com.github.avbox.desktop

import com.github.avbox.osc.player.danmu.DanmakuApi
import com.github.avbox.osc.bean.SourceBean
import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.player.danmu.DanmuSourceText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal object DesktopDanmakuText {

    suspend fun fetch(input: String?, fromSource: Boolean): String = withContext(Dispatchers.IO) {
        if (fromSource) DanmuSourceText.fetchForPlayback(input) else DanmuSourceText.fetch(input)
    }

    suspend fun searchOnce(vod: VodInfo, episode: String, source: SourceBean?, failed: String): String? {
        if (!DanmakuApi.canSearch(source)) return null
        return DanmakuApi.searchForPlayback(vod, episode, "", allowSearch = true) { raw ->
            if (raw == failed) null else DanmuSourceText.verified(raw)
        }.orEmpty()
    }

    fun cancel() {
        DanmuSourceText.cancel()
    }
}
