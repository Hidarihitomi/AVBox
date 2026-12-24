package com.github.avbox.osc.data.settings

import com.github.avbox.osc.bean.MovieSort
import com.github.avbox.osc.util.KV
import com.github.avbox.osc.util.KVKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CategoryFilterStoreTest {

    private lateinit var storage: InMemoryKeyValueStore

    @Before
    fun setUp() {
        storage = InMemoryKeyValueStore()
        KV.install(storage)
    }

    @Test
    fun completeMapRoundTripsAndOnlyValidKeysAndValuesRestore() {
        val original = category().apply {
            filterSelect = hashMapOf("order" to "time", "year" to "2026", "removed" to "old")
        }
        CategoryFilterStore.save("cid", "source", original)
        assertEquals(original.filterSelect, records().values.single())
        val current = category()
        CategoryFilterStore.restore("cid", "source", current)
        assertEquals(mapOf("order" to "time", "year" to "2026"), current.filterSelect)
        current.filters.first().values = linkedMapOf("score" to "Score")
        CategoryFilterStore.restore("cid", "source", current)
        assertEquals(mapOf("year" to "2026"), current.filterSelect)
    }

    @Test
    fun subscriptionSourceAndCategoryAreIsolated() {
        val original = category().apply { filterSelect["order"] = "time" }
        CategoryFilterStore.save("a|b", "c", original)
        for ((cid, source, id) in listOf(Triple("a", "b|c", "1"), Triple("other", "c", "1"), Triple("a|b", "other", "1"), Triple("a|b", "c", "2"))) {
            val current = category(id)
            CategoryFilterStore.restore(cid, source, current)
            assertTrue(current.filterSelect.isEmpty())
        }
    }

    @Test
    fun clearingDeletesOnlyMatchingRecordAndFinalClearDeletesStorageKey() {
        val selected = category().apply { filterSelect["order"] = "time" }
        CategoryFilterStore.save("cid", "a", selected)
        CategoryFilterStore.save("cid", "b", selected)
        CategoryFilterStore.save("cid", "a", category())
        assertEquals(1, records().size)
        val remaining = category()
        CategoryFilterStore.restore("cid", "b", remaining)
        assertEquals(selected.filterSelect, remaining.filterSelect)
        CategoryFilterStore.save("cid", "b", category())
        assertFalse(KV.contains(KVKeys.CATEGORY_FILTER_SELECTIONS))
    }

    @Test
    fun sameSelectionAndUnknownClearDoNotWrite() {
        val selected = category().apply { filterSelect["order"] = "time" }
        CategoryFilterStore.save("cid", "a", selected)
        val writes = storage.writes.size
        CategoryFilterStore.save("cid", "a", selected)
        CategoryFilterStore.save("cid", "missing", category())
        CategoryFilterStore.restore("cid", "a", category())
        assertEquals(writes, storage.writes.size)
        assertTrue(storage.removals.isEmpty())
    }

    @Test
    fun emptyIdentityDoesNotCreateSharedFallbackRecord() {
        val selected = category().apply { filterSelect["order"] = "time" }
        CategoryFilterStore.save("", "a", selected)
        CategoryFilterStore.save("cid", null, selected)
        CategoryFilterStore.save("cid", "a", selected.apply { id = "" })
        assertTrue(storage.writes.isEmpty())
    }

    @Test
    fun restoreDoesNotMutateStoredMapOrExistingDefaultsWhenAbsent() {
        val selected = category().apply { filterSelect["order"] = "time" }
        CategoryFilterStore.save("cid", "a", selected)
        val current = category()
        CategoryFilterStore.restore("cid", "a", current)
        current.filterSelect.clear()
        assertEquals(mapOf("order" to "time"), records().values.single())
        CategoryFilterStore.restore("cid", "missing", selected)
        assertEquals(mapOf("order" to "time"), selected.filterSelect)
    }

    private fun records(): HashMap<String, HashMap<String, String>> =
        requireNotNull(KV.get(KVKeys.CATEGORY_FILTER_SELECTIONS))

    private fun category(id: String = "1") = MovieSort.SortData(id, "Category").apply {
        filters.add(MovieSort.SortFilter().apply {
            key = "order"
            values = linkedMapOf("time" to "Time", "score" to "Score")
        })
        filters.add(MovieSort.SortFilter().apply {
            key = "year"
            values = linkedMapOf("2026" to "2026")
        })
    }
}
