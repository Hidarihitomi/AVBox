package com.github.avbox.osc.player.danmu

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DanmuPlaybackRequestTest {
    private val delivered = mutableListOf<String>()
    private var current = true
    private var failure: Runnable? = null
    private var searches = 0

    private fun CoroutineScope.request(result: suspend () -> String? = { "backup" }) = DanmuPlaybackRequest(
        scope = this,
        current = { current },
        resolve = { it.takeUnless { it == "[]" } },
        search = {
            searches++
            result()
        },
        deliver = { source, callback ->
            delivered += source
            failure = callback
        },
    )

    @Test
    fun sourceLoadsBeforeAnySearchAndFailureOnlyStartsOneFallback() = runBlocking {
        val request = request()
        request.start("source")
        yield()
        assertEquals(listOf("source"), delivered)
        assertEquals(0, searches)
        request.rebind("source")
        val notify = requireNotNull(failure)
        notify.run()
        notify.run()
        yield()
        assertEquals(1, searches)
        assertEquals(listOf("source", "source", "backup"), delivered)
        assertNull(failure)
    }

    @Test
    fun rejectedListFallsBackImmediately() = runBlocking {
        request().start("[]")
        yield()
        assertEquals(listOf("", "backup"), delivered)
        assertEquals(1, searches)
    }

    @Test
    fun neverReloadTheUrlThatJustFailed() = runBlocking {
        request { "source" }.start("source")
        yield()
        requireNotNull(failure).run()
        yield()
        assertEquals(1, searches)
        assertEquals(listOf("source"), delivered)
    }

    @Test
    fun staleSourceCannotStartARequestAfterEpisodeChange() = runBlocking {
        request().start("source")
        yield()
        current = false
        requireNotNull(failure).run()
        yield()
        assertEquals(0, searches)
    }

    @Test
    fun manualPickCancelsInFlightFallback() = runBlocking {
        val response = CompletableDeferred<String>()
        val request = request { response.await() }
        request.start("")
        yield()
        assertEquals(1, searches)
        request.cancel()
        response.complete("late")
        yield()
        assertTrue(delivered.none { it == "late" })
    }
}
