package com.github.avbox.osc.ui

import android.content.Intent
import android.os.Looper
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.api.ApiConfig
import com.github.avbox.osc.api.SearchSourcesState
import com.github.avbox.osc.bean.AbsXml
import com.github.avbox.osc.bean.Movie
import com.github.avbox.osc.data.settings.LiveSettingsStore
import com.github.avbox.osc.sourcedata.SourceQueries
import com.github.avbox.osc.sourcedata.SourceViewModel
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.util.AppContextHolder
import com.github.avbox.osc.util.KV
import com.github.avbox.osc.util.KVKeys
import com.github.avbox.shared.core.KeyValueStore
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestApplication::class, qualifiers = "w360dp-h800dp-port-mdpi")
class DetailAndConfigRegressionTest {
    private val sites = """[{"key":"a","name":"A","type":1,"api":"a"},{"key":"b","name":"B","type":1,"api":"b"}]"""

    @Before
    fun setup() {
        AppContextHolder.install(ApplicationProvider.getApplicationContext<TestApplication>())
        KV.install(object : KeyValueStore {
            private val items = mutableMapOf<String, String>()
            override fun encode(key: String, value: String): Boolean {
                items[key] = value
                return true
            }
            override fun decodeString(key: String) = items[key]
            override fun containsKey(key: String) = key in items
            override fun allKeys() = items.keys.toTypedArray()
            override fun removeValueForKey(key: String) { items.remove(key) }
        })
        KV.put(KVKeys.API_URL, "test")
        SourceQueries.install { SourceViewModel() }
    }

    @Test
    fun emptyLiveGroupsDoNotBreakVodOrStandaloneLiveParsing() {
        val api = ApiConfig.get()
        for (lives in listOf("[]", "null", "{}", "[null, 5]")) {
            api.parseJson("test", """{"sites":$sites,"lives":$lives}""")
            assertNotNull(api.getSource("b"))
            assertEquals(0, LiveSettingsStore.current.groupList.size())
            api.parseLiveConfigContent("test", """{"lives":$lives}""")
            assertEquals(0, LiveSettingsStore.current.groupList.size())
        }
    }

    @Test
    fun invalidLiveIndexFallsBackToFirstUsableGroup() {
        for (index in listOf(-1, 99)) {
            ApiConfig.liveGroupIndex = index
            ApiConfig.get().parseJson("test", """{"sites":$sites,"lives":[null,{"name":"one","url":"demo"}]}""")
            assertEquals(1, LiveSettingsStore.current.groupList.size())
            assertEquals(0, ApiConfig.liveGroupIndex)
        }
    }

    @Test
    fun detailSearchCollectsCandidatesFromRequestChannelAndRejectsLateResults() {
        ApiConfig.get().parseJson("test", """{"sites":$sites}""")
        SearchSourcesState.refresh()
        val requests = mutableListOf<Triple<SourceQueries, String, String>>()
        SourceQueries.install {
            object : SourceQueries by SourceViewModel() {
                override fun getDetail(sourceKey: String?, urlid: String, fallback: Boolean, requestToken: Int?) = Unit
                override fun getSearch(sourceKey: String?, wd: String?, searchToken: String?) {
                    requests.add(Triple(this, requireNotNull(sourceKey), requireNotNull(searchToken)))
                }
            }
        }
        val vm = DetailViewModel()
        try {
            vm.initFromIntent(Intent().putExtra("title", "Example").putExtra("id", "1").putExtra("sourceKey", "a"))
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(setOf("a", "b"), requests.map { it.second }.toSet())
            for ((caller, key, token) in requests) {
                val video = Movie.Video().apply { id = "2"; name = "Example"; sourceKey = key }
                val data = AbsXml().apply {
                    sourceKey = key
                    searchToken = token
                    movie = Movie().apply { videoList = mutableListOf(video) }
                }
                caller.searchResult.postValue(data)
            }
            shadowOf(Looper.getMainLooper()).idle()
            assertFalse(vm.sourcesSearching.value)
            assertEquals(listOf("b"), vm.sourceChips.value.map { it.key })
            val stale = Movie.Video().apply { id = "3"; name = "Example"; sourceKey = "c" }
            requests.last().first.searchResult.postValue(AbsXml().apply {
                sourceKey = "c"
                searchToken = "old"
                movie = Movie().apply { videoList = mutableListOf(stale) }
            })
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(listOf("b"), vm.sourceChips.value.map { it.key })
        } finally {
            vm.viewModelScope.cancel()
        }
    }

    @Test
    fun collapseAndResetInvalidatePlaybackWithoutReusingOldCommands() {
        val vm = DetailViewModel()
        try {
            vm.applyPlaybackEntry(DetailPlaybackEntry.Episode)
            val previous = vm.playSignal.value
            assertTrue(previous > 0)
            if (vm.playMode.value == DetailPlayMode.Fullscreen) {
                vm.onEntrySlideFinished()
                vm.onFullScreenToggleRequested(false, DetailPlaybackFacts(false))
            }
            assertTrue(vm.collapseInline())
            assertEquals(0, vm.playSignal.value)
            vm.applyPlaybackEntry(DetailPlaybackEntry.Episode)
            assertTrue(vm.playSignal.value > previous)
            vm.resetPlayMode()
            assertEquals(0, vm.playSignal.value)
        } finally {
            vm.viewModelScope.cancel()
        }
    }
}
