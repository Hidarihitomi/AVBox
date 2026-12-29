package com.github.avbox.osc.player.danmu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DanmuCatalogCacheTest {
    private var clock = 0L
    private val policy = DanmuCatalogCache(now = { clock })

    @Test
    fun catalogsAreIndependentBoundedAndExpire() {
        policy.store("a", "catalogA")
        policy.store("b", "catalogB", "id")
        assertEquals("catalogA", policy.catalog("a")?.body)
        assertEquals("id", policy.catalog("b")?.animeId)
        policy.invalidate("a")
        assertNull(policy.catalog("a"))
        repeat(9) { policy.store("series$it", "xml") }
        assertNull(policy.catalog("series0"))
        assertEquals("xml", policy.catalog("series1")?.body)
        policy.store("b", "catalogB", "id")
        clock = 600_000
        assertNull(policy.catalog("b"))
        policy.store("large", "x".repeat(512_001))
        assertNull(policy.catalog("large"))
        assertTrue(DanmuMatch.Request("云海", "S01E01").showKey != DanmuMatch.Request("云海", "S02E01").showKey)
    }
}
