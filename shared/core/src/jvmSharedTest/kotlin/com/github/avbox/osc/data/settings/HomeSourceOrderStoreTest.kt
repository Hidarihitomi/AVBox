package com.github.avbox.osc.data.settings

import com.github.avbox.osc.bean.SourceBean
import com.github.avbox.osc.util.KV
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeSourceOrderStoreTest {
    @Test
    fun isolationAndChangedSources() {
        val storage = InMemoryKeyValueStore()
        KV.install(storage)
        fun site(id: String) = SourceBean().apply { key = id }
        val a = site("a")
        val b = site("b")
        val c = site("c")
        val d = site("d")
        HomeSourceOrderStore.save("one", listOf(c, b, a))
        HomeSourceOrderStore.save("one", listOf(c, b, a))
        assertEquals(1, storage.writes.size)
        val latest = listOf(d, a, c)
        assertEquals(listOf(c, a, d), HomeSourceOrderStore.restore("one", latest))
        assertEquals(latest, HomeSourceOrderStore.restore("two", latest))
        HomeSourceOrderStore.save("two", listOf(a, d, c))
        assertEquals(listOf(c, a, d), HomeSourceOrderStore.restore("one", latest))
        assertEquals(listOf(a, d, c), HomeSourceOrderStore.restore("two", latest))
        HomeSourceOrderStore.reset("one")
        HomeSourceOrderStore.reset("one")
        assertEquals(3, storage.writes.size)
        assertEquals(latest, HomeSourceOrderStore.restore("one", latest))
        assertEquals(listOf(b, a, d), HomeSourceOrderStore.restore("one", listOf(b, a, d)))
        assertEquals(listOf(a, d, c), HomeSourceOrderStore.restore("two", latest))
    }
}
