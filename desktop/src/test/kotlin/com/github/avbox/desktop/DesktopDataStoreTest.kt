package com.github.avbox.desktop

import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.data.AppDataManager
import com.github.avbox.osc.data.AppGraph
import com.github.avbox.osc.data.CurrentSubscription
import com.github.avbox.osc.data.EpisodeTotals
import com.github.avbox.osc.data.PlaybackProgress
import com.github.avbox.osc.data.WatchProgressIndex
import com.github.avbox.osc.data.WatchProgressStore
import com.github.avbox.osc.util.KV
import com.github.avbox.osc.util.KVKeys
import com.github.avbox.osc.util.MD5
import com.github.avbox.shared.core.PlatformEnv
import java.io.File
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

class DesktopDataStoreTest {

    private val root = File(System.getProperty("java.io.tmpdir"), "avbox-s1b-data-" + System.nanoTime())

    @Before
    fun setUp() {
        DesktopPlatformEnv.install(root)
        KV.install(PlatformEnv.current().store)
        val dir = File(PlatformEnv.current().files.filesDir, "databases")
        dir.mkdirs()
        AppDataManager.init(dir)
    }

    @After
    fun tearDown() {
        AppDataManager.close()
        root.deleteRecursively()
    }

    @Test
    fun historyRoundTrip() = runBlocking {
        val info = VodInfo(id = "vod-1", name = "s1b-history", pic = "https://example.com/a.jpg")
        AppGraph.historyRepository.insertVodRecord("site-a", info)
        val loaded = AppGraph.historyRepository.getVodInfo("site-a", "vod-1")
        assertNotNull(loaded)
        assertEquals("s1b-history", loaded?.name)
        val list = AppGraph.historyRepository.observeVodRecords(CurrentSubscription.cid(), 30).first()
        assertEquals(1, list.size)
        assertEquals("vod-1", list.first().id)
    }

    @Test
    fun clearHistoryUsesConfirmedSubscriptionAndKeepsSharedProgressAndTracks() = runBlocking {
        val history = AppGraph.historyRepository
        val cache = AppGraph.cacheRepository
        val source = "history-test"
        val ids = listOf("only-a", "shared", "only-b")
        fun vod(id: String) = VodInfo(sourceKey = source, id = id, name = id, playNote = "Episode 1")
        fun owner(id: String) = PlaybackProgress.key(source, id)
        fun key(id: String) = DesktopTrackMemory.contentKey(source, id)
        val audio = "A/en/aac/2"
        KV.put(KVKeys.API_URL, "B")
        history.insertVodRecord(source, vod("shared"))
        history.insertVodRecord(source, vod("only-b"))
        KV.put(KVKeys.API_URL, "A")
        history.insertVodRecord(source, vod("shared"))
        history.insertVodRecord(source, vod("only-a"))
        for (id in ids) {
            KV.put(KVKeys.API_URL, if (id == "only-a") "A" else "B")
            EpisodeTotals.put(source, id, 12)
            PlaybackProgress.onProgress(vod(id), 40_000, 100_000)
            DesktopTrackMemory.save(key(id), DesktopTrackMemory.AUDIO, audio)
            DesktopSubtitleMemory.save(key(id), DesktopSubtitleMemory.offRecord())
            DesktopSkipMarks.setStart(owner(id), 5)
            DesktopContentPrefs.setSpeed(owner(id), 1.5f)
            WatchProgressStore.onPlayStart(id)
            WatchProgressStore.save(owner(id), id, 40_000, 100_000)
            if (id != "shared") {
                WatchProgressStore.onPlayStart("shared-episode")
                WatchProgressStore.save(owner(id), "shared-episode", 40_000, 100_000)
            }
            WatchProgressStore.submitAndAwait { Unit }
        }
        WatchProgressStore.submitAndAwait { cache.save("unindexed", 123L) }
        KV.put(KVKeys.API_URL, "A")
        coroutineScope {
            DesktopLibraryController(this).clearHistory()
            KV.put(KVKeys.API_URL, "B")
        }
        assertEquals(0, AppDataManager.get().getVodRecordDao().getCount("A"))
        assertEquals(2, AppDataManager.get().getVodRecordDao().getCount("B"))
        assertEquals(123L, cache.get("unindexed"))
        assertEquals(40_000L, cache.get(MD5.string2MD5("shared-episode")))
        assertEquals(true, WatchProgressStore.canRecord("shared-episode"))
        for (id in ids) {
            val keep = id != "only-a"
            assertEquals(keep, WatchProgressStore.canRecord(id))
            assertEquals(keep, KV.contains(WatchProgressIndex.keyOf(owner(id))))
            assertEquals(if (keep) 40_000L else null, cache.get(MD5.string2MD5(id)))
            assertEquals(if (keep) 100_000L else 0L, WatchProgressStore.durationOf(owner(id)))
            assertEquals(if (keep) 40 else null, PlaybackProgress.percents.value[owner(id)])
            assertEquals(if (keep) 12 else null, EpisodeTotals.snapshot()[owner(id)])
            assertEquals(if (keep) audio else null, DesktopTrackMemory.load(key(id), DesktopTrackMemory.AUDIO))
            assertEquals(if (keep) DesktopSubtitleMemory.offRecord() else null, DesktopSubtitleMemory.load(key(id)))
            assertEquals(if (keep) 5 else 0, DesktopSkipMarks.startSeconds(owner(id)))
            assertEquals(if (keep) 1.5f else null, DesktopContentPrefs.speed(owner(id)))
        }
        WatchProgressStore.onPlayStart("only-a")
    }

    @Test
    fun collectRoundTrip() = runBlocking {
        AppGraph.collectRepository.insertVodCollect("site-a", VodInfo(id = "vod-2", name = "s1b-collect"))
        val list = AppGraph.collectRepository.observeAll().first()
        assertEquals(1, list.size)
        assertEquals("s1b-collect", list.first().name)
    }

    @Test
    fun followRoundTrip() = runBlocking {
        AppGraph.followRepository.upsert("site-a", VodInfo(id = "vod-3", name = "s1b-follow"), setOf(1, 3), 20, 7)
        val list = AppGraph.followRepository.observeAll().first()
        assertEquals(1, list.size)
        assertEquals("vod-3", list.first().vodId)
        val saved = list.single()
        assertEquals(20, saved.updateHour)
        assertEquals(7, saved.updateMinute)
        AppGraph.followRepository.upsert("site-a", VodInfo(id = "vod-3", name = "s1b-follow"), setOf(1, 3), 20, 59)
        AppDataManager.close()
        val updated = AppGraph.followRepository.observeAll().first().single()
        assertEquals(saved.id, updated.id)
        assertEquals(saved.addedTime, updated.addedTime)
        assertEquals(saved.updateDays, updated.updateDays)
        assertEquals(20, updated.updateHour)
        assertEquals(59, AppGraph.followRepository.find("site-a", "vod-3")?.updateMinute)
    }
}
