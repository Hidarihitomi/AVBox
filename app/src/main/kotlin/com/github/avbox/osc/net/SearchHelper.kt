package com.github.avbox.osc.net

import com.github.avbox.osc.api.SearchSourcesState
import com.github.avbox.osc.bean.SourceBean

object SearchHelper {

    @JvmStatic
    var liveSourcesProvider: (() -> List<SourceBean>?)? = null

    @JvmStatic
    fun getSourcesForSearch(): Set<String> = SearchSourcesState.state.value.pickedKeys

    @JvmStatic
    fun isSelectionStale(checked: HashMap<String, String>?): Boolean {
        val liveKeys = HashSet<String>()
        for (bean in liveSourcesProvider?.invoke().orEmpty()) {
            val key = bean.key ?: continue
            liveKeys.add(key)
        }
        return isSelectionStale(checked, liveKeys)
    }

    @JvmStatic
    fun isSelectionStale(checked: HashMap<String, String>?, liveSourceKeys: Set<String>): Boolean {
        if (checked == null || checked.isEmpty()) return false
        for (checkedKey in checked.keys) {
            if (!liveSourceKeys.contains(checkedKey)) return true
        }
        return false
    }

    @JvmStatic
    fun getSources(): HashMap<String, String> {
        val checkSources = HashMap<String, String>()
        for (bean in liveSourcesProvider?.invoke().orEmpty()) {
            if (!bean.isSearchable()) {
                continue
            }
            val key = bean.key ?: continue
            checkSources[key] = "1"
        }
        return checkSources
    }

}
