@file:androidx.annotation.OptIn(androidx.media3.common.util.ExperimentalApi::class, androidx.media3.common.util.UnstableApi::class)

package com.github.avbox.osc.player.effect

import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.mediacodec.MediaCodecAdapter
import androidx.media3.exoplayer.video.MediaCodecVideoRenderer
import com.github.avbox.osc.player.core.DecodeKindRule
import com.github.avbox.osc.player.core.VideoCodecObserver
import com.github.avbox.osc.player.core.CodecPreferences
import com.github.avbox.osc.util.AppLog

class ReplayableCacheVideoRenderer(
    builder: MediaCodecVideoRenderer.Builder,
    private val videoCodecObserver: VideoCodecObserver?,
) : MediaCodecVideoRenderer(builder.setEnableReplayableCache(true)) {

    override fun onCodecInitialized(
        name: String,
        configuration: MediaCodecAdapter.Configuration,
        initializedTimestampMs: Long,
        initializationDurationMs: Long,
    ) {
        super.onCodecInitialized(name, configuration, initializedTimestampMs, initializationDurationMs)
        val info = configuration.codecInfo
        val kind = DecodeKindRule.videoKindOf(name, info.softwareOnly)
        videoCodecObserver?.onCodecInitialized(name, kind)
        AppLog.i(
            "echo-exo-codec-init: name=$name kind=$kind hw=${info.hardwareAccelerated}" +
                " swOnly=${info.softwareOnly} preferSoft=${CodecPreferences.preferSoftwareDecode}",
        )
    }

    override fun onEnabled(joining: Boolean, mayRenderFirstFrame: Boolean) {
        super.onEnabled(joining, mayRenderFirstFrame)
        AppLog.i("echo-exo-renderer: enabled joining=$joining firstFrame=$mayRenderFirstFrame")
    }

    override fun onDisabled() {
        AppLog.i("echo-exo-renderer: disabled")
        super.onDisabled()
    }

    override fun onReset() {
        AppLog.i("echo-exo-renderer: reset")
        super.onReset()
    }

    override fun handleMessage(messageType: Int, message: Any?) {
        if (messageType == Renderer.MSG_SET_VIDEO_OUTPUT_RESOLUTION && getSurface() == null) {
            AppLog.i("echo-exo-renderer: drop output-size (surface null)")
            return
        }
        super.handleMessage(messageType, message)
    }
}
