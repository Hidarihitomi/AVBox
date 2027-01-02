package com.github.avbox.osc.api

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchDiscoveryApiTest {
    private fun body(words: List<String>): String = JSONObject()
        .put("data", JSONArray(words.map { JSONObject().put("title", it) })).toString()
    private val ten = (1..10).map { "Title $it" }
    private val today = "2027-01-01"

    @Test fun parsingSkipsBlankAndDuplicateTitlesBeforeTakingTen() {
        val words = listOf("", " ", "  Title 1  ", "Title 1") + ten.drop(1) + "Title 11"
        assertEquals(ten, SearchDiscoveryApi.parseHotTitles(body(words)))
        assertEquals(emptyList<String>(), SearchDiscoveryApi.parseHotTitles("not json"))
    }

    @Test fun sameDayShortYearFilteredCacheFetchesAndSavesTheFullRanking() = runBlocking {
        val old = body(ten.take(3))
        val fresh = body(ten)
        var fetched = 0
        var saved: String? = null
        val actual = SearchDiscoveryApi.loadHotSearch(today, today, old, { fetched++; fresh }, { saved = it })
        assertEquals(ten, actual)
        assertEquals(1, fetched)
        assertEquals(fresh, saved)
    }

    @Test fun sameDayFullCacheReturnsTenWithoutANetworkRequest() = runBlocking {
        val actual = SearchDiscoveryApi.loadHotSearch(today, today, body(ten + "Title 11"),
            { error("must not fetch") }, { error("must not save") })
        assertEquals(ten, actual)
    }

    @Test fun yesterdayFullCacheStillRefreshes() = runBlocking {
        val fresh = ten.reversed()
        var saved = false
        val actual = SearchDiscoveryApi.loadHotSearch(today, "2026-12-31", body(ten), { body(fresh) }, { saved = true })
        assertEquals(fresh, actual)
        assertTrue(saved)
    }

    @Test fun emptyAndMalformedResponsesKeepOldTitlesWithoutSaving() = runBlocking {
        val old = ten.take(3)
        for (fresh in listOf("", "{}", "{\"data\":[]}")) {
            assertEquals(old, SearchDiscoveryApi.loadHotSearch(today, today, body(old), { fresh }, { error("must not save") }))
        }
    }

    @Test fun failedRequestKeepsCacheWithoutSaving() = runBlocking {
        assertEquals(ten, SearchDiscoveryApi.loadHotSearch(today, "2026-12-31", body(ten),
            { throw java.io.IOException("offline") }, { error("must not save") }))
    }

    @Test(expected = CancellationException::class)
    fun cancellationPropagates() { runBlocking {
        SearchDiscoveryApi.loadHotSearch(today, today, "", { throw CancellationException("cancel") }, {})
    } }
}
