package com.github.avbox.osc.player.danmu

import java.util.concurrent.TimeUnit

internal class DanmuCatalogCache(
    private val now: () -> Long = { TimeUnit.NANOSECONDS.toMillis(System.nanoTime()) },
) {
    private class BoundedMap<V>(private val limit: Int) : LinkedHashMap<String, V>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, V>) = size > limit
    }

    data class Catalog(val body: String, val animeId: String?, val savedAt: Long)

    private val catalogs = BoundedMap<Catalog>(8)

    @Synchronized
    fun catalog(key: String): Catalog? = catalogs[key]?.takeIf { now() - it.savedAt < CATALOG_MS }

    @Synchronized
    fun store(key: String, body: String, animeId: String? = null) {
        if (body.length <= 512_000) catalogs[key] = Catalog(body, animeId, now())
    }

    @Synchronized
    fun invalidate(key: String) {
        catalogs.remove(key)
    }

    private companion object {
        private const val CATALOG_MS = 10 * 60_000L
    }
}
