package com.github.avbox.osc.server

import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.data.PlaybackDataPorts
import com.github.avbox.osc.data.PlaybackPorts
import com.github.avbox.osc.player.danmu.DanmakuApi
import com.github.avbox.osc.player.danmu.DanmakuEnv
import com.github.avbox.osc.util.LocalAddress
import java.util.concurrent.LinkedBlockingQueue
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class DanmuProxyTest {
    private val server = RemoteServer(0, "127.0.0.1")
    private val client = OkHttpClient()
    private val base get() = "http://127.0.0.1:" + server.listeningPort
    private val originalEnv = DanmakuApi.env
    private val originalPlayback = PlaybackPorts.ports
    private val originalServer = ServerQueryPorts.ports
    private val originalAddress = LocalAddress.provider
    private val received = LinkedBlockingQueue<Map<String, String>>()
    private val xml = """<i><d p="1,1,25,1">OK</d></i>"""
    private var episode = "S02E03 1080p"

    @Before
    fun start() {
        server.start()
        LocalAddress.provider = { "$base/" }
        DanmakuApi.env = object : DanmakuEnv by originalEnv {
            override fun configApi() = "proxy://do=danmu&token=example"
        }
        PlaybackPorts.ports = object : PlaybackDataPorts {
            override fun currentVod() = VodInfo(
                name = "云海 第二季",
                playFlag = "line",
                seriesMap = linkedMapOf("line" to mutableListOf(VodInfo.VodSeries(episode))),
            )
            override fun isLiveMode() = false
            override fun hasAttachedPage() = true
            override fun discardStartedContentOf(owners: List<String>) = Unit
            override fun onProgressKeysCleared(keys: List<String>) = Unit
        }
        ServerQueryPorts.ports = object : ServerQueryPort {
            override fun danmuEpisodeIndex(label: String): String = DanmakuApi.episodeIndex(label)

            override fun dashData(): String? = null
            override fun proxyLocal(params: MutableMap<String, String>): Array<Any?> {
                received.add(params.toMap())
                return arrayOf(200, "application/xml", xml.byteInputStream())
            }
        }
    }

    @After
    fun stop() {
        server.stop()
        DanmakuApi.env = originalEnv
        PlaybackPorts.ports = originalPlayback
        ServerQueryPorts.ports = originalServer
        LocalAddress.provider = originalAddress
    }

    private fun proxy(query: String = ""): Map<String, String> {
        val request = Request.Builder().url("$base/proxy?do=danmu$query").build()
        client.newCall(request).execute().use { assertEquals(xml, it.body.string()) }
        return received.remove()
    }

    @Test
    fun missingIndexUsesEpisodeInsteadOfSeasonYearOrResolution() {
        val params = proxy()
        assertEquals("云海 第二季", params["vodName"])
        assertEquals("3", params["vodIndex"])
        episode = "2024 第2季 第十二集 1080P"
        assertEquals("12", proxy()["vodIndex"])
        episode = "SP01 特别篇"
        assertEquals(episode, proxy()["vodIndex"])
    }

    @Test
    fun explicitSubscriptionFieldsAreKept() {
        val params = proxy("&vodName=Alias&vodIndex=007&siteKey=original")
        assertEquals("007", params["vodIndex"])
        assertEquals("Alias", params["vodName"])
        assertEquals("original", params["siteKey"])
    }

    @Test
    fun localSearchSendsProxyFieldsAndHonorsManualTitle() = runBlocking {
        assertEquals(xml, DanmakuApi.search("A & B", "S02E05"))
        val params = received.remove()
        assertEquals("A & B", params["vodName"])
        assertEquals("5", params["vodIndex"])
        assertEquals("example", params["token"])
        assertEquals(xml, DanmakuApi.searchList("Other", "第六集").single().url)
        assertEquals("Other", received.remove()["vodName"])
    }
}
