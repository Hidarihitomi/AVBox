package com.github.avbox.osc.data

import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.data.settings.InMemoryKeyValueStore
import com.github.avbox.osc.data.settings.SearchSettingsStore
import com.github.avbox.osc.data.settings.UiSettingsStore
import com.github.avbox.osc.util.KV
import com.github.avbox.osc.util.KVKeys
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class HistoryRepositoryLimitTest {

    @Before
    fun setUp() {
        KV.install(InMemoryKeyValueStore())
        KV.put(KVKeys.API_URL, "subscription")
        SearchSettingsStore.reloadForTest()
        UiSettingsStore.reloadForTest()
    }

    @Test
    fun limitsOnlyDisplayAndUnlimitedRestoresAllRows() = runBlocking {
        val dao = ReadOnlyDao((0 until 140).map { record("Title $it", it) })
        val repository = RoomHistoryRepository { dao }
        for (limit in listOf(30, 50, Int.MAX_VALUE)) {
            val visible = repository.observeVodRecords("subscription", limit).first()
            assertEquals(minOf(limit, 140), visible.size)
            assertEquals("Title 0", visible.first().name)
        }
        assertEquals(140, dao.rows.size)
        assertEquals(0, repository.observeVodRecords("subscription", 0).first().size)
        assertEquals(0, repository.observeVodRecords("subscription", -1).first().size)
    }

    @Test
    fun mergesBeforeLimitingWithoutDroppingStoredDuplicates() = runBlocking {
        val rows = (0 until 80).flatMap { index ->
            listOf(record("Title $index", index * 2), record("Title $index", index * 2 + 1))
        }
        val dao = ReadOnlyDao(rows)
        val repository = RoomHistoryRepository { dao }
        SearchSettingsStore.setHistoryMerge(true)
        val visible = repository.observeVodRecords("subscription", 30).first()
        assertEquals(30, visible.size)
        assertEquals("Title 29", visible.last().name)
        assertEquals(80, repository.observeVodRecords("subscription", Int.MAX_VALUE).first().size)
        SearchSettingsStore.setHistoryMerge(false)
        assertEquals(160, repository.observeVodRecords("subscription", Int.MAX_VALUE).first().size)
        assertEquals(160, dao.rows.size)
    }

    @Test
    fun hiddenAndNamelessRowsDoNotConsumeVisibleLimit() = runBlocking {
        val rows = listOf(record(null, 0)) + (1..55).map { record("Title $it", it) }
        val dao = ReadOnlyDao(rows)
        val repository = RoomHistoryRepository { dao }
        assertEquals(50, repository.observeVodRecords("subscription", 50).first().size)
        UiSettingsStore.setIncognito(true)
        assertTrue(repository.observeVodRecords("subscription", Int.MAX_VALUE).first().isEmpty())
        UiSettingsStore.setIncognito(false)
        assertEquals(55, repository.observeVodRecords("subscription", Int.MAX_VALUE).first().size)
        assertEquals(56, dao.rows.size)
    }

    @Test
    fun sharedHistoryLookupStillFindsRowsOutsideDisplayLimit() = runBlocking {
        val dao = ReadOnlyDao((0 until 140).map { record("Title $it", it) })
        val repository = RoomHistoryRepository { dao }
        SearchSettingsStore.setHistoryMerge(true)
        SearchSettingsStore.setHistoryNumIndex(0)
        assertEquals(30, repository.observeVodRecords("subscription", 30).first().size)
        val shared = repository.latestMergedRecord(VodInfo(name = "Title 139"))
        assertEquals("Title 139", shared?.name)
        assertEquals(Int.MAX_VALUE, dao.lastReadLimit)
        assertEquals(140, dao.rows.size)
    }

    @Test
    fun clearSubscriptionIncludesHiddenAndMergedOwnersAndPreservesSharedKeys() = runBlocking {
        val rows = (0..40).map { record("Title $it", it) }.toMutableList()
        rows += record("Title 0", 41)
        rows += record(null, 42).apply { dataJson = null }
        rows += record("Other", 0).apply { cid = "other" }
        rows += record("Legacy", 1).apply { cid = null }
        rows += record("Other", 2).apply { cid = "other"; sourceKey = " source-2 " }
        val dao = object : VodRecordDao by ReadOnlyDao(rows) {
            override suspend fun deleteAll(cid: String?) {
                rows.removeAll { it.cid == cid }
            }
        }
        val repository = RoomHistoryRepository { dao }
        SearchSettingsStore.setHistoryMerge(true)
        assertEquals(30, repository.observeVodRecords("subscription", 30).first().size)
        val cid = CurrentSubscription.cid()
        val shared = VodInfo(sourceKey = "source-0", id = "0", name = "Shared", playNote = "Episode 1")
        MergedWatchState.save("other", "source-0|0", shared, 40_000L)
        val otherKeys = KV.keys("merged_watch_")
        assertEquals(1, otherKeys.size)
        MergedWatchState.save(cid, "source-0|0", shared, 60_000L)
        assertEquals(2, KV.keys("merged_watch_").size)
        KV.put(KVKeys.API_URL, "other")
        repository.deleteVodRecordAll(cid) { removed ->
            assertEquals((2..42).map { "source-$it|$it" }.toSet(), removed.owners)
            val tracks = removed.unreferencedKeys { source, id -> "${source?.trim()}@$id" }
            assertEquals((3..42).map { "source-$it@$it" }.toSet(), tracks)
        }
        assertEquals(otherKeys, KV.keys("merged_watch_"))
        assertEquals(0, dao.getCount("subscription"))
        assertEquals(2, dao.getCount("other"))
        assertEquals(1, dao.getCount(null))
    }

    @Test
    fun deletingMergedSelectionRetainsOwnersUntilLastSubscriptionIsRemoved() = runBlocking {
        val rows = mutableListOf(
            record("Show", 1), record("Show", 2), record("Other", 3),
            record("Show", 1).apply { cid = "other" },
        )
        val dao = object : VodRecordDao by ReadOnlyDao(rows) {
            override suspend fun delete(record: VodRecord): Int = if (rows.remove(record)) 1 else 0
        }
        val repository = RoomHistoryRepository { dao }
        SearchSettingsStore.setHistoryMerge(true)
        val selected = repository.observeVodRecords("subscription", 1).first()
        repository.deleteVodRecords("subscription", selected) { assertEquals(setOf("source-2|2"), it.owners) }
        assertEquals(listOf("Other"), repository.observeVodRecords("subscription", 30).first().map { it.name })
        assertEquals(1, dao.getCount("other"))
        repository.deleteVodRecords("other", selected) { assertEquals(setOf("source-1|1"), it.owners) }
        assertEquals(0, dao.getCount("other"))
    }

    private fun record(title: String?, index: Int): VodRecord = VodRecord().apply {
        id = index
        cid = "subscription"
        sourceKey = "source-$index"
        vodId = index.toString()
        updateTime = 1_000L - index
        dataJson = Gson().toJson(VodInfo(id = vodId, name = title, sourceKey = sourceKey))
    }

    private class ReadOnlyDao(val rows: List<VodRecord>) : VodRecordDao {
        var lastReadLimit: Int? = null

        override suspend fun getOwners() = rows.map { HistoryOwner(it.cid, it.sourceKey, it.vodId) }.distinct()

        override fun observeAll(cid: String?): Flow<List<VodRecord>> = flowOf(rows.filter { it.cid == cid })

        override suspend fun getAll(cid: String?, size: Int): List<VodRecord> {
            lastReadLimit = size
            return rows.filter { it.cid == cid }.take(size)
        }

        override suspend fun getVodRecord(cid: String?, sourceKey: String?, vodId: String?): VodRecord? =
            rows.firstOrNull { it.cid == cid && it.sourceKey == sourceKey && it.vodId == vodId }

        override suspend fun getCount(cid: String?): Int = rows.count { it.cid == cid }
        override suspend fun insert(record: VodRecord): Long = error("Display must not write history")
        override suspend fun touch(cid: String?, sourceKey: String?, vodId: String?, updateTime: Long): Int = error("Display must not touch history")
        override suspend fun delete(record: VodRecord): Int = error("Display must not delete history")
        override suspend fun deleteAll(cid: String?): Unit = error("Display must not delete history")
        override suspend fun reserver(cid: String?, size: Int): Int = error("Display must not trim history")
        override suspend fun bindEmptyCid(target: String?): Int = error("Display must not rebind history")
    }
}
