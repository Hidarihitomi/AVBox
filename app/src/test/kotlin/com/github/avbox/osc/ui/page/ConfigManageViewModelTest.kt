package com.github.avbox.osc.ui.page

import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.util.HistoryHelper
import com.github.avbox.osc.util.KV
import com.github.avbox.osc.util.KVKeys
import com.github.avbox.shared.core.KeyValueStore
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestApplication::class)
class ConfigManageViewModelTest {
    private val vodSwitches = mutableListOf<String>()
    private val liveSwitches = mutableListOf<String>()
    private lateinit var vm: ConfigManageViewModel

    @Before
    fun setUp() {
        KV.install(object : KeyValueStore {
            private val data = mutableMapOf<String, String>()
            override fun encode(key: String, value: String): Boolean {
                data[key] = value
                return true
            }
            override fun decodeString(key: String) = data[key]
            override fun containsKey(key: String) = key in data
            override fun removeValueForKey(key: String) { data.remove(key) }
            override fun allKeys() = data.keys.toTypedArray()
        })
        KV.put(KVKeys.SUBSCRIBE_LIST, arrayListOf("VOD\tvod-parent", "Other\tother"))
        KV.put(KVKeys.API_LINE_SOURCE, "vod-parent")
        KV.put(KVKeys.API_LINE_LIST, arrayListOf(HistoryHelper.buildApiLine("V", "vod-child")))
        KV.put(KVKeys.API_URL, "vod-child")
        KV.put(KVKeys.LIVE_SUBSCRIBE_LIST, arrayListOf("Live\tlive-parent"))
        KV.put(KVKeys.LIVE_API_LINE_SOURCE, "live-parent")
        KV.put(KVKeys.LIVE_API_LINE_LIST, arrayListOf(HistoryHelper.buildApiLine("L", "live-child")))
        KV.put(KVKeys.LIVE_API_URL, "live-child")
        vm = ConfigManageViewModel(
            tmdbClientFactory = { error("Unexpected TMDB request") },
            applyVodSource = { vodSwitches.add(it); false },
            applyLiveSource = { liveSwitches.add(it) },
        )
    }

    @After
    fun tearDown() {
        vm.viewModelScope.cancel()
    }

    @Test
    fun editingActiveParentsSwitchesOnlyTheChangedAddress() {
        vm.commitEdit(true, parseSubscribe(vm.vodItems.value.first()), "New", "new-vod")
        assertEquals(listOf("new-vod"), vodSwitches)
        assertEquals("new-vod", vm.activeUrl.value)
        assertEquals("live-child", vm.liveActiveUrl.value)
        vm.commitEdit(false, parseSubscribe(vm.liveItems.value.single()), "New", "new-live")
        assertEquals(listOf("new-live"), liveSwitches)
        assertEquals("new-live", vm.liveActiveUrl.value)
        assertEquals("new-vod", vm.activeUrl.value)
    }

    @Test
    fun renamingActiveParentsOrChangingInactiveSubscriptionKeepsCurrentChildren() {
        vm.commitEdit(true, parseSubscribe(vm.vodItems.value.first()), "Renamed", "vod-parent")
        vm.commitEdit(false, parseSubscribe(vm.liveItems.value.single()), "Renamed", "live-parent")
        vm.commitEdit(true, parseSubscribe(vm.vodItems.value.last()), "Other", "new-other")
        assertEquals(listOf("Renamed\tvod-parent", "Other\tnew-other"), vm.vodItems.value)
        assertEquals(listOf("Renamed\tlive-parent"), vm.liveItems.value)
        assertEquals(emptyList<String>(), vodSwitches)
        assertEquals(emptyList<String>(), liveSwitches)
        assertEquals("vod-child", vm.activeUrl.value)
        assertEquals("live-child", vm.liveActiveUrl.value)
    }
}
