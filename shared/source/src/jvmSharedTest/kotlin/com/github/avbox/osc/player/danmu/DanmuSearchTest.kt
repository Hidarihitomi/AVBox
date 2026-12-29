package com.github.avbox.osc.player.danmu

import com.github.avbox.osc.bean.SourceBean
import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.util.LocalAddress
import fi.iki.elonen.NanoHTTPD
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DanmuSearchTest {
    private val original = DanmakuApi.env
    private val address = LocalAddress.provider
    private var config = ""
    private var enabled = true
    private val paths = CopyOnWriteArrayList<String>()
    private val catalog = """{"animes":[{"animeTitle":"云海 S02","episodes":[
        {"episodeId":31,"episodeNumber":1},{"episodeId":32,"episodeNumber":2}
    ]}]}"""
    private val server = object : NanoHTTPD("127.0.0.1", 0) {
        override fun serve(session: IHTTPSession): Response {
            val path = session.uri
            val episode = session.parameters["episode"]?.firstOrNull()
            paths += if (episode == null) path else path + "?episode=" + episode
            val body = when {
                path == "/proxy" && session.parameters["do"]?.firstOrNull() == "dm" &&
                    session.parameters["name"]?.firstOrNull() == "A & B" -> "<i><d p=\"0,1,25,1\">Yes</d></i>"
                path.startsWith("/down/") -> return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/html", "unavailable")
                path.startsWith("/tie/") -> """{"animeTitle":"云海 S02","episodes":[{"id":1,"number":1},{"id":2,"number":1}]}"""
                path == "/remote" -> """[{"name":"云海 S02E02","url":"wrong"},{"name":"云海 S02E01","url":"right"}]"""
                path.endsWith("/search/episodes") -> if (episode != null) """{"animes":[]}""" else catalog
                path.contains("/comment/") -> """{"comments":[{"p":"0,1,16777215,0","m":"$path"}]}"""
                else -> "{}"
            }
            return newFixedLengthResponse(Response.Status.OK, "application/json", body)
        }
    }
    private val base get() = "http://127.0.0.1:" + server.listeningPort
    private val first = DanmuMatch.Request("云海 第二季", "01")

    @Before
    fun start() {
        server.start()
        LocalAddress.provider = { "$base/" }
        config = base
        DanmakuApi.env = object : DanmakuEnv by original {
            override fun configApi() = config
            override fun enabled() = this@DanmuSearchTest.enabled
        }
    }

    @After
    fun stop() {
        DanmakuApi.cancel()
        DanmakuApi.env = original
        LocalAddress.provider = address
        server.stop()
    }

    @Test
    fun cachedCatalogIsRescoredForEveryEpisodeAndScopedToApi() = runBlocking {
        val result = DanmakuApi.search(first)
        assertTrue(result.orEmpty().contains("/comment/31"))
        assertEquals(listOf("/api/v2/search/episodes?episode=1", "/api/v2/search/episodes", "/api/v2/comment/31"), paths.toList())
        paths.clear()
        val next = DanmakuApi.search(DanmuMatch.Request("云海 第二季", "02"))
        assertTrue(next.orEmpty().contains("/comment/32"))
        assertEquals(listOf("/api/v2/comment/32"), paths.toList())
        paths.clear()
        config = "$base/tie"
        assertNull(DanmakuApi.search(first))
        assertEquals(listOf("/tie/api/v2/search/episodes?episode=1"), paths.toList())
    }

    @Test
    fun httpErrorsSkipRepeatedEpisodeQueriesAndNeverBecomeContent() = runBlocking {
        config = "$base/down"
        assertNull(DanmakuApi.search(first))
        assertEquals(listOf("/down/api/v2/search/episodes?episode=1"), paths.toList())
    }

    @Test
    fun onlySubscriptionLoopbackCanProvideSearch() = runBlocking {
        for (bad in listOf("", "https://public.invalid/danmaku", "http://127.0.0.1.example.org", "http://127.0.0.1@else.invalid", "$base\n$base", "malformed")) {
            config = bad
            assertFalse(DanmakuApi.hasSearchApi())
            assertFalse(DanmakuApi.canSearch(null))
            assertNull(DanmakuApi.search(first))
            assertTrue(runCatching { DanmakuApi.searchList("test", "01") }.exceptionOrNull() is DanmakuApi.DanmakuException)
        }
        config = "http://localhost:9978/proxy?do=dm"
        assertTrue(DanmakuApi.canSearch(null))
        assertFalse(DanmakuApi.canSearch(SourceBean().apply { danmaku = 0 }))
        enabled = false
        assertFalse(DanmakuApi.canSearch(null))
        assertTrue(paths.isEmpty())
    }

    @Test
    fun subscriptionProxyPreservesQueryAndUsesTheCurrentPort() = runBlocking {
        config = "proxy://do=dm"
        val result = DanmakuApi.search("A & B", "02")
        assertTrue(result.orEmpty().contains("Yes"))
        assertEquals(result, DanmakuApi.searchList("A & B", "02").single().url)
        assertEquals(listOf("/proxy?episode=02", "/proxy?episode=02"), paths.toList())
        config = ""
        assertNull(DanmakuApi.search(first))
        assertEquals(2, paths.size)
    }

    @Test
    fun perEpisodeProxyIsUsedWithoutSearchingOrChangingItsParameters() = runBlocking {
        config = "$base/down"
        val supplied = "proxy://do=dm&id=6%2F4"
        val resolved = DanmakuApi.searchForPlayback(VodInfo(name = "云海"), "01", supplied, true)
        assertEquals("$base/proxy?do=dm&id=6%2F4", resolved)
        assertEquals(resolved, DanmakuApi.searchForPlayback(VodInfo(name = "云海"), "01", resolved.orEmpty(), true))
        assertTrue(paths.isEmpty())
    }

    @Test
    fun failureDoesNotTryOtherApisOrSuspendTheNextEpisode() = runBlocking {
        config = "$base/down"
        repeat(3) { assertNull(DanmakuApi.search(first)) }
        assertEquals(List(3) { "/down/api/v2/search/episodes?episode=1" }, paths.toList())
        config = "$base/remote?name={name}"
        assertNull(DanmakuApi.search(first) { null })
        assertEquals(4, paths.size)
    }

    @Test
    fun cancellingDuringVerificationStopsTheDownload() = runBlocking {
        config = "$base/remote?name={name}&episode={episode}"
        val started = CompletableDeferred<Unit>()
        val job = launch {
            DanmakuApi.search(first) {
                started.complete(Unit)
                awaitCancellation()
            }
        }
        withTimeout(2_000) { started.await() }
        DanmakuApi.cancel()
        withTimeout(1_000) { job.join() }
        assertTrue(job.isCancelled)
        assertEquals(listOf("/remote?episode=01"), paths.toList())
    }

    @Test
    fun remoteTemplateChecksBothSeasonAndNumber() = runBlocking {
        config = "$base/remote?name={name}&episode={episode}"
        val result = DanmakuApi.search(first)
        assertEquals("right", result)
        assertEquals(listOf("/remote?episode=01"), paths.toList())
    }

    @Test
    fun suppliedXmlAndExtrasTakePriorityWithoutOpeningTheNetwork() = runBlocking {
        val vod = VodInfo(name = "云海", type = "电视剧")
        val xml = "<i><d p=\"0,1,25,1\">Hi</d></i>"
        val payload = JSONObject().put("danmaku", JSONObject.NULL).put("extra", JSONObject().put("danmaku", xml))
        assertEquals(xml, DanmakuApi.searchForPlayback(vod, "01", DanmakuApi.suppliedBy(payload), true))
        assertNull(DanmakuApi.searchForPlayback(vod, "01", "{invalid", false))
        assertTrue(paths.isEmpty())
    }
}
