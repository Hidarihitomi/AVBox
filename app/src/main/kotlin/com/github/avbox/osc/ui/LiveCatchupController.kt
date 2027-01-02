package com.github.avbox.osc.ui

import android.text.TextUtils
import com.github.avbox.osc.api.ApiConfig
import com.github.avbox.osc.bean.EpgInfo
import com.github.avbox.osc.data.settings.LiveSettingsStore
import com.github.avbox.osc.player.PlayerKernelView
import com.github.avbox.osc.player.PlaybackTimes
import com.github.avbox.osc.util.ConfigDefaults
import com.github.avbox.osc.util.AppLog
import com.google.gson.JsonObject
import java.util.Date
import java.util.regex.Pattern

internal class LiveCatchupController(
    private val vm: LivePlayViewModel,
    private val host: Host,
    private val overlay: LiveOverlayController,
) {

    internal interface Host {
        fun updateLogoUrl(url: String?)

        fun videoView(): PlayerKernelView?

        fun releasePlayerKernel()

        fun liveChannelHeader(): HashMap<String, String>?

        fun loadEpgAfterChannelStarted()
    }

    private var catchup: JsonObject? = null

    fun initLiveObj() {
        catchup = null
        vm.updateLogoUrl(null)
        val position = ApiConfig.liveGroupIndex
        val liveGroups = LiveSettingsStore.current.groupList
        if (liveGroups.size() == 0 || position < 0 || position >= liveGroups.size()) {
            return
        }
        val livesOBJ = liveGroups.get(position).asJsonObject
        val type = if (livesOBJ.has("type")) livesOBJ.get("type").asString else "0"
        if (livesOBJ.has("catchup") && livesOBJ.get("catchup").isJsonObject) {
            catchup = livesOBJ.getAsJsonObject("catchup")
            AppLog.i("echo-catchup :$catchup")
        }
        if (livesOBJ.has("logo")) {
            vm.updateLogoUrl(livesOBJ.get("logo").asString)
        }
        if (type == "3") {
            var pyJar = ""
            if (livesOBJ.has("jar")) {
                pyJar = livesOBJ.get("jar").asString
            } else if (livesOBJ.has("api")) {
                pyJar = livesOBJ.get("api").asString
                val ext = if (livesOBJ.has("ext") &&
                    (livesOBJ.get("ext").isJsonObject || livesOBJ.get("ext").isJsonArray)
                ) {
                    livesOBJ.get("ext").toString()
                } else {
                    ConfigDefaults.safeJsonString(livesOBJ, "ext", "")
                }
                AppLog.i("echo-ext:$ext")
                if (ext.isNotEmpty()) pyJar = "$pyJar?extend=$ext"
            }
            ApiConfig.get().setLiveJar(pyJar)
        }
    }

    fun onEpgRowClicked(position: Int): Boolean {
        val state = vm.state.value
        val epg = state.epg.epgList.getOrNull(position) ?: return false
        val start = epg.startdateTime ?: return false
        val end = epg.enddateTime ?: return false
        val now = Date()
        if (now.before(start)) return false
        if (!now.after(end)) return backToLiveFromEpg()
        if (state.timeshift.isBackState && position == state.epg.lookBackIndex) return false
        if (!canCurrentChannelCatchup()) return false
        val item = state.channelList.playingChannel ?: return false
        val videoView = host.videoView() ?: return false
        val url = buildCatchupUrl(item.urlAt(vm.currentSourceIndex()), epg)
        if (url.isBlank()) return false
        host.releasePlayerKernel()
        videoView.setUrl(url, host.liveChannelHeader())
        videoView.start()
        val duration = PlaybackTimes.safeTimeMs(LiveEpgParser.catchupDurationSeconds(epg).toLong() * 1000)
        val elapsed = PlaybackTimes.safeTimeMs(videoView.currentPosition)
        vm.updateTimeshift { it.copy(duration = duration, position = elapsed, isShiyi = true, isBackState = true) }
        vm.setLookBackIndex(position)
        vm.updateOverlay { it.copy(visible = true) }
        overlay.startTimeshiftTicker()
        overlay.scheduleOverlayHide()
        return true
    }

    fun backToLiveFromEpg(): Boolean {
        val item = vm.state.value.channelList.playingChannel ?: return false
        val videoView = host.videoView() ?: return false
        val url = item.urlAt(vm.currentSourceIndex())
        if (url.isBlank()) return false
        overlay.stopTimeshiftTicker()
        host.releasePlayerKernel()
        vm.finishCatchup()
        vm.updateOverlay { it.copy(visible = false) }
        videoView.setUrl(url, host.liveChannelHeader())
        videoView.start()
        return true
    }

    private fun currentChannelHasCatchup(): Boolean {
        val item = vm.state.value.channelList.playingChannel ?: return false
        return LiveEpgParser.hasCatchupSource(item.channelCatchup)
    }

    private fun currentCatchup(): JsonObject? {
        val channel = vm.state.value.channelList.playingChannel
        if (channel != null && currentChannelHasCatchup()) return channel.channelCatchup
        return catchup
    }

    fun canCurrentChannelCatchup(): Boolean {
        val item = vm.state.value.channelList.playingChannel ?: return false
        val url = item.urlAt(vm.currentSourceIndex())
        val catchupObj = currentCatchup()
        if (LiveEpgParser.hasCatchupSource(catchupObj)) {
            val regex = LiveEpgParser.catchupValue(catchupObj, "regex")
            if (TextUtils.isEmpty(regex)) return true
            return try {
                url.contains(regex) || Pattern.compile(regex).matcher(url).find()
            } catch (ignored: Throwable) {
                false
            }
        }
        return url.contains("/PLTV/")
    }

    private fun buildCatchupUrl(url: String, epg: EpgInfo?): String {
        if (TextUtils.isEmpty(url) || epg == null || epg.startdateTime == null || epg.enddateTime == null) return ""
        val catchupObj = currentCatchup()
        if (catchupObj != null && LiveEpgParser.hasCatchupSource(catchupObj)) {
            return LiveEpgParser.formatCatchupUrl(url, catchupObj, epg)
        }
        if (!url.contains("/PLTV/")) return ""
        val startTime = epg.startdateTime ?: return ""
        val endTime = epg.enddateTime ?: return ""
        val source = "?playseek=" + LiveEpgParser.formatCatchupTime(startTime, "yyyyMMddHHmmss") +
                "-" + LiveEpgParser.formatCatchupTime(endTime, "yyyyMMddHHmmss")
        return LiveEpgParser.appendCatchupUrl(url, "/PLTV/,/TVOD/", source)
    }

    fun loadEpgAfterChannelStarted() {
        host.loadEpgAfterChannelStarted()
    }
}
