package com.github.avbox.osc.player

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.view.Gravity
import android.view.SurfaceView
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import coil3.request.Disposable
import com.github.avbox.osc.player.host.EngineSurfaceRenderViewFactory
import com.github.avbox.osc.player.host.EngineTextureRenderViewFactory
import com.github.avbox.osc.player.host.TextureRenderHost
import com.github.avbox.osc.player.core.PlayState
import com.github.avbox.osc.util.ImgUtil
import com.github.avbox.osc.util.AppLog

class PlayerKernelView : BasePlayerView {

    private var artworkView: ImageView? = null

    private var artworkDisposable: Disposable? = null

    private var frameCover: View? = null

    private var exoDiskCacheEnabled: Boolean = false

    private var kernelRebuildRequired: Boolean = false

    private var trackMemoryKey: String = ""

    @JvmOverloads
    constructor(context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0) :
        super(context, attrs, defStyleAttr)

    val exoPlayer: ExoPlayer?
        get() = kernelPlayer as? ExoPlayer

    fun setExoDiskCacheEnabled(enabled: Boolean) {
        exoDiskCacheEnabled = enabled
        applyExoDiskCacheFlag()
    }

    fun setTrackMemoryKey(key: String?) {
        trackMemoryKey = key ?: ""
        applyTrackMemoryKey()
    }

    override fun initPlayer() {
        super.initPlayer()
        applyExoDiskCacheFlag()
        applyTrackMemoryKey()
    }

    private fun applyTrackMemoryKey() {
        exoPlayer?.setContentKey(trackMemoryKey)
    }

    private fun applyExoDiskCacheFlag() {
        exoPlayer?.setUseDiskCache(exoDiskCacheEnabled)
    }

    val playState: PlayState
        get() = kernelPlayer?.playState ?: PlayState.IDLE

    fun isKernelErrored(): Boolean = kernelPlayer != null && playState == PlayState.ERROR

    fun requireKernelRebuild() {
        kernelRebuildRequired = true
    }

    fun consumeKernelRebuildRequired(): Boolean {
        val required = kernelRebuildRequired
        kernelRebuildRequired = false
        return required
    }

    override val renderIsSurface: Boolean
        get() = renderView()?.getView() is SurfaceView

    override fun factoryRenderType(): Int =
        if (renderViewFactory() is EngineTextureRenderViewFactory) 0 else 1

    

    fun isSurfaceRenderMismatch(configRenderType: Int): Boolean {
        val render = renderView() ?: return false
        return (configRenderType == 1) != (render.getView() is SurfaceView)
    }

    

    fun alignRenderViewToConfig(configRenderType: Int) {
        val mismatch = isSurfaceRenderMismatch(configRenderType)
        AppLog.i(
            "echo-render-align: config=$configRenderType"
                + " view=" + (if (renderView() == null) "null" else if (renderIsSurface) "surface" else "texture")
                + " mismatch=$mismatch kernel=" + (kernelPlayer != null),
        )
        if (renderView() == null || kernelPlayer == null) {
            addDisplay()
            return
        }
        if (!mismatch) return
        setRenderViewFactory(
            if (configRenderType == 1) {
                EngineSurfaceRenderViewFactory.create()
            } else {
                EngineTextureRenderViewFactory.create()
            },
        )
        addDisplay()
    }

    fun switchRenderToTexture() {
        setRenderViewFactory(EngineTextureRenderViewFactory.create())
        addDisplay()
    }

    fun rebuildRenderView(renderType: Int) {
        AppLog.i("echo-render-rebuild: type=$renderType")
        setRenderViewFactory(
            if (renderType == 1) {
                EngineSurfaceRenderViewFactory.create()
            } else {
                EngineTextureRenderViewFactory.create()
            },
        )
        addDisplay()
        renderView()?.let { render ->
            render.setScaleType(currentScaleType)
            if (videoSizePx[0] > 0 && videoSizePx[1] > 0) {
                render.setVideoSize(videoSizePx[0], videoSizePx[1])
            }
        }
    }

    fun ensureRenderViewMatchesConfig() {

        if (renderView() == null || kernelPlayer == null) {
            addDisplay()
            return
        }
        val expectedSurface = renderViewFactory() !is EngineTextureRenderViewFactory
        if (expectedSurface == renderIsSurface) return
        addDisplay()
    }

    override fun addDisplay() {
        super.addDisplay()
        val render = renderView()
        if (render is TextureRenderHost) {
            render.setOnSurfaceReadyListener { pushRenderOutputResolution() }
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        pushRenderOutputResolution()
    }

    override fun onVideoSizeReported(videoWidth: Int, videoHeight: Int) {
        pushRenderOutputResolution()
    }

    private fun pushRenderOutputResolution() {
        val player = exoPlayer ?: return
        if (renderView() == null || renderIsSurface) return
        val width = videoSizePx[0]
        val height = videoSizePx[1]
        if (width <= 0 || height <= 0) return
        val render = renderView()
        if (render is TextureRenderHost) {
            render.setOutputSize(width, height)
        }
        player.notifyVideoOutputResolution(width, height)
    }

    fun setArtwork(url: String?) {
        if (url.isNullOrEmpty()) {
            clearArtwork()
            return
        }
        var view = artworkView
        if (view == null) {
            view = ImageView(context)
            view.setBackgroundColor(Color.BLACK)
            view.scaleType = ImageView.ScaleType.FIT_CENTER
            view.isClickable = false
            view.isFocusable = false
            val index = if (renderView() == null) 0 else Math.min(1, playerFrame.childCount)
            playerFrame.addView(
                view,
                index,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    Gravity.CENTER,
                ),
            )
            artworkView = view
        }
        view.visibility = VISIBLE
        cancelArtworkRequest()
        artworkDisposable = ImgUtil.loadPlayerArtwork(url, view)
    }

    fun clearArtwork() {
        cancelArtworkRequest()
        artworkView?.visibility = GONE
        artworkView?.setImageDrawable(null)
    }

    private fun cancelArtworkRequest() {
        artworkDisposable?.dispose()
        artworkDisposable = null
    }

    fun isPortraitVideo(): Boolean = VideoOrientation.isPortrait(videoSizePx[0], videoSizePx[1])

    fun restoreVideoSize(): Boolean {
        if (videoSizePx[0] > 0 && videoSizePx[1] > 0) return true
        val size = exoPlayer?.reportedVideoSize() ?: return false
        val width = size[0]
        val height = size[1]
        if (width <= 0 || height <= 0) return false
        videoSizePx[0] = width
        videoSizePx[1] = height
        activeRenderView?.let { render ->
            render.setScaleType(currentScaleType)
            render.setVideoSize(width, height)
        }
        pushRenderOutputResolution()
        return true
    }

    fun clearVideoFrame() {
        val player = kernelPlayer
        if (player is ExoPlayer) player.stopForFrameClear() else player?.stop()
        showFrameCover()
    }

    fun coverVideoFrame() {
        showFrameCover()
    }

    private fun showFrameCover() {
        var cover = frameCover
        if (cover == null) {
            cover = View(context)
            cover.setBackgroundColor(Color.BLACK)
            playerFrame.addView(
                cover,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    Gravity.CENTER,
                ),
            )
            frameCover = cover
        }
        cover.visibility = VISIBLE
        bringControllerToFront()
    }

    fun showVideoFrame() {
        hideVideoFrameCover()
        clearArtwork()
    }

    fun hideVideoFrameCover() {
        frameCover?.visibility = GONE
    }

    fun isVideoFrameCleared(): Boolean = frameCover?.visibility == VISIBLE

    override fun release() {
        super.release()
        trackMemoryKey = ""
    }

}
