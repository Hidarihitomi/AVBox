package com.github.avbox.osc.player.danmu

import com.sun.net.httpserver.HttpServer
import java.io.IOException
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class DanmuDownloadTest {
    @Test
    fun pendingLocalResponseRetriesOnceAndEpisodeChangeCancelsRetry() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val ready = AtomicInteger()
        val pending = AtomicInteger()
        val empty = AtomicInteger()
        val stale = AtomicInteger()
        val started = CompletableDeferred<Unit>()
        val xml = """<i><d p="1,1,25,16777215">OK</d></i>"""
        server.createContext("/") { exchange ->
            val text = when (exchange.requestURI.toString()) {
                "/proxy?do=danmu&id=6%2F4" -> if (ready.incrementAndGet() == 1) "正在加载弹幕" else "OK"
                "/pending" -> "弹幕匹配中".also { pending.incrementAndGet() }
                "/empty" -> "暂无弹幕".also { empty.incrementAndGet() }
                else -> "弹幕加载中".also { stale.incrementAndGet(); started.complete(Unit) }
            }
            val data = xml.replace("OK", text).toByteArray()
            exchange.sendResponseHeaders(200, data.size.toLong())
            exchange.responseBody.use { it.write(data) }
        }
        server.start()
        try {
            val base = "http://127.0.0.1:" + server.address.port
            assertEquals(xml, DanmuSourceText.fetchForPlayback("$base/proxy?do=danmu&id=6%2F4"))
            assertEquals(2, ready.get())
            assertEquals("", DanmuSourceText.fetchForPlayback("$base/pending"))
            assertEquals(2, pending.get())
            assertEquals("", DanmuSourceText.fetchForPlayback("$base/empty"))
            assertEquals(1, empty.get())
            val old = launch { DanmuSourceText.fetchForPlayback("$base/stale") }
            withTimeout(2_000) { started.await() }
            delay(100)
            old.cancelAndJoin()
            delay(650)
            assertEquals(1, stale.get())
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun downloadedPayloadIsCheckedBeforeDisplay() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val xml = """<i><d p="1,1,25,16777215">OK</d></i>"""
        server.createContext("/") { exchange ->
            val path = exchange.requestURI.path
            val data = if (path == "/pending") xml.replace("OK", "正在加载弹幕") else xml
            val bytes = data.toByteArray()
            exchange.sendResponseHeaders(if (path == "/bad") 502 else 200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            val base = "http://127.0.0.1:" + server.address.port
            assertThrows(IOException::class.java) { runBlocking { DanmuSourceText.verified("$base/bad") } }
            assertNull(runBlocking { DanmuSourceText.verified("$base/pending") })
            assertEquals(xml, runBlocking { DanmuSourceText.verified("$base/good") })
        } finally {
            server.stop(0)
        }
    }
}
