package com.github.avbox.osc.data.settings

import com.github.avbox.osc.util.KV
import com.github.avbox.osc.util.KVKeys
import com.github.avbox.osc.util.SearchLayout
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.flow.StateFlow

data class SearchSiteRules(
    @SerializedName("patterns") val patterns: List<String> = emptyList(),
    @SerializedName("excluded") val excluded: Set<String> = emptySet(),
)

data class SearchSettingsSnapshot(
    val searchThreads: Int = KVKeys.SEARCH_THREADS_DEFAULT,
    val historyNumIndex: Int = 2,
    val historyMerge: Boolean = false,
    val exactMatch: Boolean = false,
    val resultLayout: SearchLayout = SearchLayout.Vertical,
    val sourcesForSearch: HashMap<String, HashMap<String, String>> = HashMap(),
    val emptySources: String = "",
    val siteRules: Map<String, SearchSiteRules> = emptyMap(),
)

object SearchSettingsStore {

    private const val LAYOUT_HORIZONTAL = "horizontal"
    private const val LAYOUT_VERTICAL = "vertical"

    private val slot = SettingsSlot(load())

    val state: StateFlow<SearchSettingsSnapshot> = slot.state

    val current: SearchSettingsSnapshot
        get() = slot.current

    fun setSearchThreads(value: Int) =
        slot.set(
            persist = { KV.put(KVKeys.SEARCH_THREADS, it.searchThreads) },
            transform = { it.copy(searchThreads = value) },
        )

    fun setHistoryNumIndex(value: Int) =
        slot.set(
            persist = { KV.put(KVKeys.HISTORY_NUM, it.historyNumIndex) },
            transform = { it.copy(historyNumIndex = value) },
        )

    fun setHistoryMerge(value: Boolean) =
        slot.set(
            persist = { KV.put(KVKeys.HISTORY_MERGE, it.historyMerge) },
            transform = { it.copy(historyMerge = value) },
        )

    fun setExactMatch(value: Boolean) =
        slot.set(
            persist = { KV.put(KVKeys.SEARCH_EXACT_MATCH, it.exactMatch) },
            transform = { it.copy(exactMatch = value) },
        )

    fun setResultLayout(value: SearchLayout) =
        slot.set(
            persist = {
                KV.put(
                    KVKeys.SEARCH_RESULT_LAYOUT,
                    if (it.resultLayout == SearchLayout.Vertical) LAYOUT_VERTICAL else LAYOUT_HORIZONTAL,
                )
            },
            transform = { it.copy(resultLayout = value) },
        )

    fun isSourcesEmpty(apiUrl: String): Boolean =
        apiUrl.isNotEmpty() && emptyApis(current.emptySources).contains(apiUrl)

    fun currentSelection(apiUrl: String): Set<String>? {
        if (apiUrl.isEmpty()) return null
        if (isSourcesEmpty(apiUrl)) return emptySet()
        val picked = current.sourcesForSearch[apiUrl] ?: return null
        return if (picked.isEmpty()) null else picked.keys.toSet()
    }

    // Keep manual picks separate so removing a rule never removes a hand-picked site.
    fun putSourcesForSearch(
        apiUrl: String,
        checked: Set<String>,
        searchable: Set<String>,
        rules: SearchSiteRules = SearchSiteRules(),
    ) {
        if (apiUrl.isEmpty()) return
        val picked = checked.filter { it in searchable }
        slot.set(
            persist = {
                if (it.siteRules != current.siteRules) {
                    if (it.siteRules.isEmpty()) KV.delete(KVKeys.SEARCH_SITE_RULES)
                    else KV.put(KVKeys.SEARCH_SITE_RULES, it.siteRules)
                }
                if (it.sourcesForSearch.isEmpty()) {
                    KV.delete(KVKeys.SOURCES_FOR_SEARCH)
                } else {
                    KV.put(KVKeys.SOURCES_FOR_SEARCH, it.sourcesForSearch)
                }
                if (it.emptySources.isEmpty()) {
                    KV.delete(KVKeys.SEARCH_SOURCES_EMPTY)
                } else {
                    KV.put(KVKeys.SEARCH_SOURCES_EMPTY, it.emptySources)
                }
            },
            transform = { prev ->
                val all = HashMap(prev.sourcesForSearch)
                val byApi = HashMap(prev.siteRules)
                if (rules.patterns.isEmpty()) byApi.remove(apiUrl) else byApi[apiUrl] = rules
                // While rules are active, new sites must match a rule to be added automatically.
                if (picked.isEmpty() || (rules.patterns.isEmpty() && picked.containsAll(searchable))) {
                    all.remove(apiUrl)
                } else {
                    all[apiUrl] = HashMap<String, String>().apply { picked.forEach { this[it] = "1" } }
                }
                val empty = emptyApis(prev.emptySources).toMutableSet()
                if (picked.isEmpty() && searchable.isNotEmpty()) empty.add(apiUrl) else empty.remove(apiUrl)
                prev.copy(sourcesForSearch = all, emptySources = empty.joinToString("\n"), siteRules = byApi)
            },
        )
    }

    internal fun reloadForTest() = slot.reload { load() }

    private fun load(): SearchSettingsSnapshot = SearchSettingsSnapshot(
        searchThreads = KV.get(KVKeys.SEARCH_THREADS, KVKeys.SEARCH_THREADS_DEFAULT),
        historyNumIndex = KV.get(KVKeys.HISTORY_NUM, 2),
        historyMerge = KV.get(KVKeys.HISTORY_MERGE, false),
        exactMatch = KV.get(KVKeys.SEARCH_EXACT_MATCH, false),
        resultLayout = if (KV.get(KVKeys.SEARCH_RESULT_LAYOUT, LAYOUT_VERTICAL) == LAYOUT_HORIZONTAL) {
            SearchLayout.Horizontal
        } else {
            SearchLayout.Vertical
        },
        sourcesForSearch = KV.get<HashMap<String, HashMap<String, String>>>(KVKeys.SOURCES_FOR_SEARCH) ?: HashMap(),
        emptySources = KV.get(KVKeys.SEARCH_SOURCES_EMPTY, ""),
        siteRules = KV.get<HashMap<String, SearchSiteRules>>(KVKeys.SEARCH_SITE_RULES) ?: emptyMap(),
    )

    private fun emptyApis(raw: String): Set<String> =
        raw.split('\n').filter { it.isNotEmpty() }.toSet()
}
