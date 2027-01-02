package com.github.avbox.osc.ui.page

import android.content.Context
import com.github.avbox.osc.R
import com.github.avbox.osc.api.ApiConfig
import com.github.avbox.osc.boot.AppBootstrap
import com.github.avbox.osc.ui.platform.PlatformToast
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

private const val SWITCH_SUBSCRIBE_TIMEOUT_MS = 20_000L
private val latestOpen = AtomicLong()

// A direct open or a second tap for the same subscription also supersedes earlier waits.
internal fun cancelPendingReopen() {
    latestOpen.incrementAndGet()
}

internal suspend fun reopenViaSubscription(
    context: Context,
    cid: String,
    sourceKey: String?,
    vodId: String?,
    name: String?,
    pic: String?,
    collect: Boolean = false,
) {
    val request = latestOpen.incrementAndGet()
    PlatformToast.show(context.getString(R.string.detail_switching_source))
    val generation = AppBootstrap.switchForNavigation(cid)
    val result = withTimeoutOrNull(SWITCH_SUBSCRIBE_TIMEOUT_MS) {
        AppBootstrap.state.first { it is AppBootstrap.Boot.Ready || it is AppBootstrap.Boot.Error }
    }
    if (request != latestOpen.get() || !AppBootstrap.isCurrentSubscription(cid, generation)) return
    if (result is AppBootstrap.Boot.Ready && result.epoch != generation) return
    if (result is AppBootstrap.Boot.Ready && ApiConfig.get().getSource(sourceKey) != null) {
        context.jumpToDetail(vodId, sourceKey, name, pic, collect)
    } else {
        context.jumpToSearch(name.orEmpty())
    }
}
