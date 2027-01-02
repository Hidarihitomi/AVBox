package com.github.avbox.osc.api

import com.github.avbox.osc.bean.SearchRuleResult
import com.github.avbox.osc.bean.SourceBean
import com.github.avbox.osc.data.settings.SearchSettingsStore
import com.github.avbox.osc.data.settings.SearchSiteRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

object SearchSourcesState {

    data class Ui(
        val apiUrl: String,
        val sources: List<SourceBean>,
        val manual: Set<String>,
        val matches: Map<String, Set<String>>,
        val excluded: Set<String>,
    ) {
        val matchedKeys = matches.values.flatMapTo(mutableSetOf()) { it }
        val pickedKeys = manual + (matchedKeys - excluded)
    }

    private val _state = MutableStateFlow(build())
    val state: StateFlow<Ui> = _state.asStateFlow()

    @Synchronized
    fun refresh() {
        _state.value = build(state.value)
    }

    @Synchronized
    fun applySelection(next: Set<String>) {
        val ui = state.value
        val added = next - ui.pickedKeys
        val removed = ui.pickedKeys - next
        save(ui.copy(
            manual = (ui.manual + added) - removed,
            excluded = (ui.excluded + removed.intersect(ui.matchedKeys)) - added,
        ))
    }

    suspend fun addRule(input: String): SearchRuleResult {
        val pattern = input.trim()
        val before = state.value
        if (pattern.isEmpty()) return SearchRuleResult.Invalid
        if (pattern in before.matches) return SearchRuleResult.Duplicate
        val keys = withContext(Dispatchers.Default) { matchSites(pattern, before.sources) }
            ?: return SearchRuleResult.Invalid
        return synchronized(this) {
            // Merge with any individual toggles made while matching in the background.
            val ui = state.value
            if (ui.apiUrl != before.apiUrl || ui.sources !== before.sources) return SearchRuleResult.SourceChanged
            if (pattern in ui.matches) return SearchRuleResult.Duplicate
            if (!save(ui.copy(matches = ui.matches + (pattern to keys)))) return SearchRuleResult.SourceChanged
            if (keys.isEmpty()) SearchRuleResult.NoMatch else SearchRuleResult.Saved
        }
    }

    @Synchronized
    fun removeRule(pattern: String) {
        val ui = state.value
        if (pattern !in ui.matches) return
        val remaining = ui.matches - pattern
        val excluded = ui.excluded.filterTo(mutableSetOf()) { key -> remaining.values.any { key in it } }
        save(ui.copy(matches = remaining, excluded = excluded))
    }

    private fun save(ui: Ui): Boolean {
        if (ui.apiUrl.isEmpty() || ui.apiUrl != ConfigRepository.vodUrl() || ui.sources.isEmpty()) return false
        SearchSettingsStore.putSourcesForSearch(
            ui.apiUrl, ui.manual, ui.sources.map { it.key.orEmpty() }.toSet(),
            SearchSiteRules(ui.matches.keys.toList(), ui.excluded),
        )
        _state.value = ui
        return true
    }

    private fun matchSites(pattern: String, sources: List<SourceBean>): Set<String>? = try {
        val regex = Regex(pattern, RegexOption.IGNORE_CASE)
        sources.mapNotNullTo(mutableSetOf()) { source ->
            val key = source.key.orEmpty()
            val name = source.name?.takeIf { it.isNotBlank() } ?: key
            key.takeIf { regex.containsMatchIn(name) }
        }
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun build(previous: Ui? = null): Ui {
        val apiUrl = ConfigRepository.vodUrl()
        val sources = ApiConfig.get().getSourceBeanList().filter(SourceBean::isSearchable)
        val keys = sources.map { it.key.orEmpty() }.toSet()
        val stored = SearchSettingsStore.currentSelection(apiUrl)
        val rules = SearchSettingsStore.current.siteRules[apiUrl] ?: SearchSiteRules()
        val manual = when {
            rules.patterns.isNotEmpty() -> stored.orEmpty().intersect(keys)
            stored == null -> keys
            stored.isEmpty() -> emptySet()
            else -> stored.intersect(keys).ifEmpty { keys }
        }
        val cached = previous?.takeIf { it.apiUrl == apiUrl && it.sources == sources }?.matches
        val matches = rules.patterns.associateWith { cached?.get(it) ?: matchSites(it, sources).orEmpty() }
        return Ui(apiUrl, sources, manual, matches, rules.excluded)
    }
}
