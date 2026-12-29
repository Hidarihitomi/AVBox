package com.github.avbox.osc.data

import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.data.settings.SearchSettingsStore
import com.github.avbox.osc.data.settings.UiSettingsStore
import com.github.avbox.osc.util.EpisodeMatcher
import com.github.avbox.osc.util.HistoryMerge
import com.github.avbox.osc.util.KV
import com.github.avbox.osc.util.MD5
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser

object MergedWatchState {
    private const val PREFIX = "merged_watch_"
    private val gson = Gson()

    internal data class Entry(
        val title: String,
        val owner: String,
        val episode: String,
        val positionMs: Long,
        val at: Long,
    )

    private fun prefix(cid: String) = PREFIX + MD5.string2MD5(cid) + "_"
    private fun key(cid: String, owner: String) = prefix(cid) + MD5.string2MD5(owner)
    private fun enabled() = !UiSettingsStore.current.incognito && SearchSettingsStore.current.historyMerge

    internal fun matches(a: String?, b: String?): Boolean =
        !a.isNullOrBlank() && !b.isNullOrBlank() &&
            EpisodeMatcher.episodeMatchScore(a, EpisodeMatcher.extractEpisodeNumber(a), b) >= 80

    internal fun mergeConfig(local: String, shared: String): String {
        fun parse(raw: String): JsonObject = try {
            if (raw.isBlank()) JsonObject() else JsonParser.parseString(raw).asJsonObject
        } catch (e: Exception) {
            com.github.avbox.osc.util.AppLog.e("MergedWatchState", e)
            JsonObject()
        }
        val target = parse(local)
        val source = parse(shared)
        for (field in listOf("st", "et")) {
            if (source.has(field)) target.add(field, source.get(field))
        }
        return target.toString()
    }

    internal fun selection(target: VodInfo, episode: String): Pair<String, Int>? {
        val flags = EpisodeMatcher.lineFlagsInDisplayOrder(target)
        val preferred = target.playFlag?.let { listOf(it) }.orEmpty()
        for (flag in (preferred + flags).distinct()) {
            val list = target.seriesMap?.get(flag).orEmpty()
            val index = list.indexOfFirst { matches(episode, it.name) }
            if (index >= 0) return flag to index
        }
        return null
    }

    internal fun save(cid: String, owner: String?, vod: VodInfo?, positionMs: Long) {
        if (UiSettingsStore.current.incognito || owner == null || vod == null || WatchProgressStore.ownerOf(vod) != owner) return
        val title = vod.name?.takeIf { it.isNotBlank() } ?: return
        val episode = vod.seriesMap?.get(vod.playFlag)?.getOrNull(vod.playIndex)?.name ?: vod.playNote
        if (episode.isBlank()) return
        KV.put(key(cid, owner), gson.toJson(Entry(title, owner, episode, positionMs, System.currentTimeMillis())))
    }

    private fun latest(cid: String, title: String?): Entry? {
        if (!enabled()) return null
        return KV.keys(prefix(cid)).mapNotNull { key ->
            val raw = KV.get(key, "")
            try {
                gson.fromJson(raw, Entry::class.java)
            } catch (e: Exception) {
                com.github.avbox.osc.util.AppLog.e("MergedWatchState", e)
                null
            }
        }.filter { HistoryMerge.isSameTitle(title, it.title) }.maxByOrNull { it.at }
    }

    fun restoreSelection(target: VodInfo, newerThan: Long): VodInfo {
        val entry = latest(CurrentSubscription.cid(), target.name) ?: return target
        if (entry.at < newerThan) return target
        val selected = selection(target, entry.episode) ?: return target
        return target.copy(playFlag = selected.first, playIndex = selected.second)
    }

    suspend fun position(vod: VodInfo?): Long? {
        if (vod == null || !enabled()) return null
        val cid = CurrentSubscription.cid()
        val entry = latest(cid, vod.name) ?: return null
        val record = AppGraph.historyRepository.latestMergedRecord(vod)
        if (CurrentSubscription.cid() != cid || !enabled()) return null
        if (record != null && record.updateTime > entry.at && !matches(record.playNote, entry.episode)) return 0L
        val episode = vod.seriesMap?.get(vod.playFlag)?.getOrNull(vod.playIndex)?.name ?: return null
        return entry.positionMs.takeIf { matches(entry.episode, episode) }
    }

    internal fun remove(cid: String, owner: String) { KV.delete(key(cid, owner)) }
    internal fun clear(cid: String) { KV.keys(prefix(cid)).forEach { KV.delete(it) } }
}
