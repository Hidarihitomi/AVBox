package com.github.avbox.osc.player.danmu

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class DanmuPlaybackRequest(
    private val scope: CoroutineScope,
    private val current: () -> Boolean,
    private val resolve: suspend (String) -> String?,
    private val search: suspend (String?) -> String?,
    private val deliver: (String, Runnable?) -> Unit,
) {
    private var job: Job? = null
    private var cancelled = false
    private var onFailure: Runnable? = null
    private var searched = false

    fun start(supplied: String) {
        if (supplied.isEmpty() || supplied.startsWith("[") || supplied.startsWith("{")) deliver("", null)
        job = scope.launch {
            val source = if (supplied.isEmpty()) null else resolve(supplied)
            if (cancelled || !current()) return@launch
            if (source.isNullOrBlank()) {
                fallback(null)
                return@launch
            }
            onFailure = Runnable {
                if (!cancelled && !searched && current()) job = scope.launch { fallback(source) }
            }
            deliver(source, onFailure)
        }
    }

    private suspend fun fallback(failed: String?) {
        if (cancelled || searched || !current()) return
        searched = true
        onFailure = null
        val result = search(failed)
        if (!cancelled && current() && !result.isNullOrBlank() && result != failed) deliver(result, null)
    }

    fun rebind(source: String) {
        if (!cancelled && current()) deliver(source, onFailure)
    }

    fun cancel() {
        cancelled = true
        onFailure = null
        job?.cancel()
        job = null
    }
}
