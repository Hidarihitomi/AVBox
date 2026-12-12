package com.github.avbox.osc.data

import com.github.avbox.osc.bean.VodInfo
import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

class MergedWatchStateTest {
    @Test
    fun nestedProgressQueueDoesNotDeadlockAfterDispatcherSwitch() = runBlocking {
        withTimeout(3_000) {
            val result = WatchProgressStore.submitAndAwait {
                withContext(Dispatchers.Default) {
                    WatchProgressStore.submitAndAwait { 42 }
                }
            }
            assertEquals(42, result)
        }
    }

    @Test
    fun onlySkipFieldsAreSharedAndZeroOverrides() {
        val result = JsonParser.parseString(MergedWatchState.mergeConfig(
            """{"st":90,"et":60,"pl":2,"sp":1.5}""",
            """{"st":0,"et":0,"pl":4,"sp":2}""",
        )).asJsonObject
        assertEquals(0, result.get("st").asInt)
        assertEquals(0, result.get("et").asInt)
        assertEquals(2, result.get("pl").asInt)
        assertEquals(1.5, result.get("sp").asDouble, 0.0)
    }

    @Test
    fun uncertainEpisodeDoesNotUseIndexFallback() {
        val target = VodInfo(seriesMap = linkedMapOf("line" to mutableListOf(VodInfo.VodSeries("预告"))))
        assertNull(MergedWatchState.selection(target, "第12集"))
        assertFalse(MergedWatchState.matches("预告", "预告片"))
        assertTrue(MergedWatchState.matches("第12集", "EP12"))
    }

    @Test
    fun episodeSelectionFindsMatchingLineWithoutSharingFlags() {
        val target = VodInfo(seriesMap = linkedMapOf(
            "other" to mutableListOf(VodInfo.VodSeries("第1集")),
            "target" to mutableListOf(VodInfo.VodSeries("EP11"), VodInfo.VodSeries("EP12")),
        ))
        assertEquals("target" to 1, MergedWatchState.selection(target, "第12集"))
    }

    @Test
    fun episodeIndexStillKeepsOnlyThreeHundred() {
        var raw = ""
        repeat(350) { raw = WatchProgressIndex.withEp(raw, "episode-$it", it.toLong()) }
        assertEquals(300, WatchProgressIndex.decode(raw)?.eps?.size)
        assertEquals("episode-50", WatchProgressIndex.decode(raw)?.eps?.first())
    }
}
