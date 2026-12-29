package com.github.avbox.osc.player

import android.text.TextUtils
import android.util.Base64
import com.github.avbox.osc.R
import com.github.avbox.osc.player.danmu.DanmakuApi
import com.github.avbox.osc.player.danmu.DanmuPlaybackRequest
import com.github.avbox.osc.player.danmu.DanmuSourceText
import com.github.avbox.osc.ui.platform.PlatformToast
import com.github.avbox.osc.io.FileUtils
import com.github.avbox.osc.player.engine.MediaSources
import com.github.avbox.osc.player.engine.SourcePolicy
import com.github.avbox.osc.sourcedata.SourceQueries
import com.github.avbox.osc.util.AppLog
import com.github.avbox.osc.sourcedata.ApiQueries
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class PlaybackFetch(private val controller: PlaybackController) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var sourceViewModel: SourceQueries? = null
    private var collectJob: Job? = null
    private var danmuRequest: DanmuPlaybackRequest? = null
    private var danmuSearchTried = 0
    private var danmuSearchKey: String? = null

    fun init() {
        val vm = SourceQueries.create()
        sourceViewModel = vm
        collectJob = scope.launch {
            vm.playResult.flow.collect { info -> handlePlayResult(info) }
        }
    }

    fun release() {
        collectJob?.cancel()
        collectJob = null
        cancelDanmuSearch()
    }

    fun cancelDanmuSearch() {
        danmuRequest?.cancel()
        danmuRequest = null
    }

    fun rebindDanmu() {
        val source = controller.playDanmu().orEmpty()
        danmuRequest?.rebind(source) ?: checkDanmu(source, null)
    }

    fun deliver(info: JSONObject?) {
        if (collectJob?.isActive != true) return
        handlePlayResult(info)
    }

    fun sourceViewModel(): SourceQueries? = sourceViewModel

    fun cancelPlayRequest() {
        cancelDanmuSearch()
        sourceViewModel?.cancelPlayRequest()
    }

    private fun handlePlayResult(info: JSONObject?) {
        val prepareOnly = controller.isCastPrepareOnly()
        if (info == null) {
            if (!prepareOnly) controller.publishQuality(null)
        }
        if (info != null) {
            try {
                if (controller.isStalePlayResult(info)) {
                    AppLog.i("echo-ignore stale play result")
                    return
                }
                val view = controller.viewBridge()
                if (view != null && controller.isSwitchStopPending()) {
                    AppLog.i("echo-ignore play result while source switching")
                    return
                }
                controller.cancelResolvePlayUrlTimeout()
                if (!prepareOnly) controller.publishQuality(info)
                controller.setWebPlayUrl(null)
                controller.setProgressKey(info.optString("proKey", null))
                val parse = info.optString("parse", "0") == "1"
                val jx = info.optString("jx", "0") == "1"
                controller.setPlaySubtitle(info.optString("subt", ""))
                controller.setPlayLyric(info.optString("lyric", ""))
                controller.setLyricCacheKey(info.optString("lyricKey", null))
                if (TextUtils.isEmpty(controller.lyricCacheKey()) && !TextUtils.isEmpty(controller.progressKey())) {
                    controller.setLyricCacheKey(controller.progressKey() + "-lyric")
                }
                val lyrics = info.optJSONArray("lyrics")
                if (lyrics != null && lyrics.length() > 0) {
                    controller.setPlayLyric(getSubtitleUrl(lyrics.optJSONObject(0)))
                }
                val subtitles = info.optJSONArray("subs")
                if (subtitles != null) {
                    for (i in 0 until subtitles.length()) {
                        val obj = subtitles.optJSONObject(i) ?: continue
                        val url = getSubtitleUrl(obj)
                        val name = obj.optString("name", "")
                        if (isLyricSubtitle(name)) {
                            if (TextUtils.isEmpty(controller.playLyric())) controller.setPlayLyric(url)
                        } else if (TextUtils.isEmpty(controller.playSubtitle())) {
                            controller.setPlaySubtitle(url)
                        }
                    }
                }
                controller.setSubtitleCacheKey(info.optString("subtKey", null))
                val lyricPick = controller.playLyric()
                AppLog.i(
                    "echo-lyric pick: " + if (lyricPick.isNullOrEmpty()) {
                        "none"
                    } else if (lyricPick.startsWith("data:")) {
                        "inline len=" + lyricPick.length
                    } else {
                        lyricPick
                    }
                )
                val playUrl = info.optString("playUrl", "")
                val flag = info.optString("flag")
                val rawUrl = info.opt("url")
                var url = if (rawUrl is JSONArray) rawUrl.toString() else rawUrl?.toString() ?: "null"
                if (url.startsWith("[") && view != null) {
                    url = view.firstUrlByArray(url)
                }
                var artwork = info.optString("artwork", "")
                if (TextUtils.isEmpty(artwork)) artwork = info.optString("cover", "")
                val vod = controller.vod()
                if (TextUtils.isEmpty(artwork) && !TextUtils.isEmpty(controller.playLyric()) && vod != null) {
                    artwork = vod.pic ?: ""
                }
                controller.setCurrentArtwork(artwork)
                if (view != null) view.setArtwork(artwork)
                val msg = info.optString("msg", "")
                if (!TextUtils.isEmpty(msg)) {
                    controller.handleResolvePlayUrlFailed(msg)
                    return
                }
                val iso = MediaSources.isIsoFormat(info.optString("format", "")) || MediaSources.isIsoUri(url)
                if (iso) AppLog.i("echo-iso-play: format=" + info.optString("format", ""))
                controller.setUserPickedLine(false)
                val danmaku = DanmakuApi.suppliedBy(info)
                val danmuProgressKey = controller.currentSession()?.playbackKey() ?: controller.progressKey()
                if (danmuProgressKey != danmuSearchKey) {
                    danmuSearchKey = danmuProgressKey
                    danmuSearchTried = 0
                }
                controller.setWebUserAgent(null)
                controller.setWebHeaderMap(null)
                val extracted = PlaybackController.extractHeaders(info)
                val headers = if (iso) MediaSources.withIsoHeader(extracted) else extracted
                if (headers != null) {
                    controller.setWebHeaderMap(headers)
                    val ua = PlaybackController.headerValue(headers, "user-agent")
                    controller.setWebUserAgent(if (ua == null) null else ua.trim { it <= ' ' })
                }
                if (parse || jx) {
                    val userJxList = (playUrl.isEmpty() && ApiQueries.vipParseFlags().contains(flag)) || jx
                    controller.initParse(flag, userJxList, playUrl, url)
                } else {
                    if (view != null) view.showParse(false)
                    if (view != null) controller.playUrl(playUrl + url, headers)
                }
                loadDanmu(danmaku)
            } catch (th: Throwable) {
                controller.handleResolvePlayUrlFailed(PlaybackController.str(R.string.player_get_info_error))
            }
        } else {
            controller.handleResolvePlayUrlFailed(PlaybackController.str(R.string.player_get_info_error))
        }
    }

    private fun getSubtitleUrl(obj: JSONObject?): String {
        if (obj == null) return ""
        val format = obj.optString("format", "")
        val name = obj.optString("name", PlaybackController.str(R.string.player_menu_subtitle))
        var ext = ".srt"
        if ("text/x-ssa" == format) {
            ext = ".ass"
        } else if ("text/vtt" == format) {
            ext = ".vtt"
        } else if ("text/lrc" == format) {
            ext = ".lrc"
        }
        val filename = name + if (name.lowercase(Locale.ROOT).endsWith(ext)) "" else ext
        var url = obj.optString("url", "")
        val data = obj.optString("data", "")
        if (!TextUtils.isEmpty(data) && (TextUtils.isEmpty(url) || SourcePolicy.isLocalProxyUrl(url))) {
            url = "data:text/plain;base64," + Base64.encodeToString(data.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
            val view = controller.viewBridge()
            return if (view == null) url else "$url#" + view.encodeUrl(filename)
        }
        if (TextUtils.isEmpty(url) || FileUtils.hasExtension(url)) return url
        val view = controller.viewBridge()
        return if (view == null) url else "$url#" + view.encodeUrl(filename)
    }

    private fun isLyricSubtitle(name: String?): Boolean {
        if (name.isNullOrEmpty()) return false
        val value = name.lowercase(Locale.ROOT)
        return value.contains("lyric") || value.contains("lrc") || name.contains("歌词") // i18n: keep
    }

    private fun loadDanmu(supplied: String) {
        cancelDanmuSearch()
        val vod = controller.vod()
        if (vod == null) {
            checkDanmu(supplied, null)
            return
        }
        val flag = vod.playFlag
        val index = vod.playIndex
        val episode = controller.currentSeries(flag, index)?.name
        val key = controller.progressKey()
        val request = DanmuPlaybackRequest(
            scope = scope,
            current = {
                !controller.isSwitchStopPending() && controller.vod() === vod && flag == vod.playFlag &&
                    index == vod.playIndex && key == controller.progressKey()
            },
            resolve = { DanmakuApi.searchForPlayback(vod, episode, it, allowSearch = false) },
            search = { failed ->
                if (danmuSearchTried >= DANMU_SEARCH_MAX_TRIES || !DanmakuApi.canSearch(controller.sourceBean())) {
                    null
                } else {
                    danmuSearchTried++
                    val result = DanmakuApi.searchForPlayback(vod, episode, "", allowSearch = true) { raw ->
                        if (raw == failed) null else DanmuSourceText.verified(raw)
                    }
                    if (result == null && controller.viewBridge() != null && controller.progressKey() == key &&
                        !controller.isSwitchStopPending() && DanmakuApi.canSearch(controller.sourceBean())) {
                        PlatformToast.show(PlaybackController.str(R.string.toast_danmu_not_found))
                    }
                    result?.takeIf { DanmakuApi.canSearch(controller.sourceBean()) }
                }
            },
            deliver = ::checkDanmu,
        )
        danmuRequest = request
        request.start(supplied)
    }

    private fun checkDanmu(danmaku: String, onFailed: Runnable?) {
        controller.viewBridge()?.checkDanmu(danmaku, onFailed)
    }

    companion object {
        private const val DANMU_SEARCH_MAX_TRIES = 2
    }
}
