package com.github.avbox.osc.data.settings

import com.github.avbox.osc.bean.MovieSort
import com.github.avbox.osc.util.KV
import com.github.avbox.osc.util.KVKeys

object CategoryFilterStore {

    @Synchronized
    fun save(cid: String, sourceKey: String?, sort: MovieSort.SortData) {
        val key = key(cid, sourceKey, sort.id) ?: return
        val records = load()
        val selection = HashMap(sort.filterSelect)
        if (selection.isEmpty()) {
            if (records.remove(key) == null) return
        } else {
            if (records[key] == selection) return
            records[key] = selection
        }
        if (records.isEmpty()) KV.delete(KVKeys.CATEGORY_FILTER_SELECTIONS)
        else KV.put(KVKeys.CATEGORY_FILTER_SELECTIONS, records)
    }

    @Synchronized
    fun restore(cid: String, sourceKey: String?, sort: MovieSort.SortData) {
        val key = key(cid, sourceKey, sort.id) ?: return
        val selection = load()[key] ?: return
        sort.filterSelect = HashMap(selection.filter { (name, value) ->
            sort.filters.any { it.key == name && it.values?.containsKey(value) == true }
        })
    }

    private fun key(cid: String, sourceKey: String?, sortId: String?): String? {
        if (cid.isEmpty() || sourceKey.isNullOrEmpty() || sortId.isNullOrEmpty()) return null
        return listOf(cid, sourceKey, sortId).joinToString("") { "${it.length}:$it" }
    }

    private fun load(): HashMap<String, HashMap<String, String>> =
        KV.get<HashMap<String, HashMap<String, String>>>(KVKeys.CATEGORY_FILTER_SELECTIONS) ?: HashMap()
}
