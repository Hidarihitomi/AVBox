package com.github.avbox.osc.data.settings

import com.github.avbox.osc.bean.SourceBean
import com.github.avbox.osc.util.KV
import com.github.avbox.osc.util.KVKeys

object HomeSourceOrderStore {
    private fun load() = KV.get<HashMap<String, List<String>>>(KVKeys.HOME_SOURCE_ORDER) ?: HashMap()

    fun restore(cid: String, sources: List<SourceBean>): List<SourceBean> {
        val order = load()[cid] ?: return sources
        val positions = order.withIndex().associate { it.value to it.index }
        return sources.sortedBy { positions[it.key] ?: Int.MAX_VALUE }
    }

    @Synchronized
    fun reset(cid: String) {
        if (cid.isBlank()) return
        val records = load()
        if (records.remove(cid) != null) KV.put(KVKeys.HOME_SOURCE_ORDER, records)
    }

    @Synchronized
    fun save(cid: String, sources: List<SourceBean>) {
        if (cid.isBlank()) return
        val records = load()
        val order = sources.mapNotNull { it.key }.distinct()
        if (order.isEmpty() || records[cid] == order) return
        records[cid] = order
        KV.put(KVKeys.HOME_SOURCE_ORDER, records)
    }
}
