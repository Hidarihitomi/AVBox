package com.github.avbox.osc.data

import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.data.settings.SearchSettingsStore
import com.github.avbox.osc.data.settings.UiSettingsStore
import com.github.avbox.osc.event.UiChange
import com.github.avbox.osc.event.UiEvents
import com.github.avbox.osc.util.AppLog
import com.github.avbox.osc.util.HistoryMerge
import com.github.avbox.osc.util.VodKeys
import com.google.gson.ExclusionStrategy
import com.google.gson.FieldAttributes
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import java.lang.reflect.Type
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface HistoryRepository {

    suspend fun getVodInfo(sourceKey: String, vodId: String): VodInfo?

    suspend fun restoreMerged(target: VodInfo): VodInfo = target

    suspend fun latestMergedRecord(target: VodInfo): VodInfo? = null

    fun observeVodRecords(cid: String?, limit: Int): Flow<List<VodInfo>>

    suspend fun sweepDuplicates()

    suspend fun insertVodRecord(sourceKey: String, vodInfo: VodInfo)

    suspend fun touchVodRecord(sourceKey: String, vodId: String): Boolean

    suspend fun deleteVodRecords(cid: String, items: List<VodInfo>, onRemoved: (HistoryRemoval) -> Unit)

    suspend fun deleteVodRecordAll(cid: String, onRemoved: (HistoryRemoval) -> Unit)

    suspend fun bindEmptyCid(cid: String?)
}

class HistoryRemoval internal constructor(
    private val removed: List<HistoryOwner>,
    private val remaining: List<HistoryOwner>,
) {
    val owners: Set<String> = unreferencedKeys(VodKeys::of)

    fun unreferencedKeys(keyOf: (String?, String?) -> String): Set<String> {
        val keys = removed.mapNotNullTo(mutableSetOf()) {
            if (it.sourceKey.isNullOrEmpty() || it.vodId.isNullOrEmpty()) null else keyOf(it.sourceKey, it.vodId)
        }
        keys.remove("")
        remaining.forEach { keys.remove(keyOf(it.sourceKey, it.vodId)) }
        return keys
    }
}

internal class RoomHistoryRepository(
    private val records: () -> VodRecordDao,
) : HistoryRepository {

    private val vodInfoStrategy: ExclusionStrategy = object : ExclusionStrategy {
        override fun shouldSkipField(field: FieldAttributes): Boolean {
            if (field.declaringClass == VodInfo::class.java && field.name == "seriesFlags") {
                return true
            }
            if (field.declaringClass == VodInfo::class.java && field.name == "seriesMap") {
                return true
            }
            if (field.declaringClass == VodInfo::class.java && field.name == "updateTime") {
                return true
            }
            return false
        }

        override fun shouldSkipClass(clazz: Class<*>): Boolean = false
    }

    private fun vodInfoGson(): Gson =
        GsonBuilder().addSerializationExclusionStrategy(vodInfoStrategy).create()

    private fun vodInfoType(): Type = object : TypeToken<VodInfo>() {}.type

    override suspend fun getVodInfo(sourceKey: String, vodId: String): VodInfo? {
        if (UiSettingsStore.current.incognito) return null
        val record = records().getVodRecord(CurrentSubscription.cid(), sourceKey, vodId)
        try {
            if (record != null && !record.dataJson.isNullOrEmpty()) {
                val vodInfo = vodInfoGson().fromJson<VodInfo>(record.dataJson, vodInfoType())
                if (vodInfo.name == null) return null
                return vodInfo
            }
        } catch (e: Exception) {
            AppLog.e("RoomHistoryRepository", e)
        }
        return null
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeVodRecords(cid: String?, limit: Int): Flow<List<VodInfo>> =
        combine(UiSettingsStore.state, SearchSettingsStore.state) { ui, search ->
            ui.incognito to search.historyMerge
        }.flatMapLatest { (hidden, merge) ->
            if (hidden) flowOf(emptyList()) else records().observeAll(cid).map { recordList ->
                val all = recordList.mapNotNull { parseRecord(it) }
                val visible = if (merge) HistoryMerge.dedupe(all) { it.name }.first else all
                visible.take(limit.coerceAtLeast(0))
            }
        }

    private fun parseRecord(record: VodRecord): VodInfo? {
        try {
            if (!record.dataJson.isNullOrEmpty()) {
                val parsed = vodInfoGson().fromJson<VodInfo>(record.dataJson, vodInfoType())
                if (parsed.name != null) {
                    return parsed.copy(sourceKey = record.sourceKey, updateTime = record.updateTime)
                }
            }
        } catch (e: Exception) {
            AppLog.e("RoomHistoryRepository", e)
        }
        return null
    }

    override suspend fun sweepDuplicates() = Unit

    override suspend fun latestMergedRecord(target: VodInfo): VodInfo? {
        if (UiSettingsStore.current.incognito || !SearchSettingsStore.current.historyMerge) return null
        val cid = CurrentSubscription.cid()
        val latest = records().getAll(cid, Int.MAX_VALUE).asSequence().mapNotNull { parseRecord(it) }
            .firstOrNull { HistoryMerge.isSameTitle(target.name, it.name) }
        return latest.takeIf { CurrentSubscription.cid() == cid && !UiSettingsStore.current.incognito && SearchSettingsStore.current.historyMerge }
    }

    override suspend fun restoreMerged(target: VodInfo): VodInfo {
        if (UiSettingsStore.current.incognito || !SearchSettingsStore.current.historyMerge) return target
        val cid = CurrentSubscription.cid()
        val latest = latestMergedRecord(target)
        if (CurrentSubscription.cid() != cid || UiSettingsStore.current.incognito || !SearchSettingsStore.current.historyMerge) return target
        var restored = target
        if (latest != null) {
            restored = target.copy(playerCfg = MergedWatchState.mergeConfig(target.playerCfg, latest.playerCfg))
            val selected = MergedWatchState.selection(restored, latest.playNote)
            if (selected != null && (latest.sourceKey != target.sourceKey || latest.id != target.id)) {
                restored = restored.copy(playFlag = selected.first, playIndex = selected.second)
            }
        }
        return MergedWatchState.restoreSelection(restored, latest?.updateTime ?: 0L)
    }

    override suspend fun insertVodRecord(sourceKey: String, vodInfo: VodInfo) {
        if (UiSettingsStore.current.incognito) return
        val cid = CurrentSubscription.cid()
        WatchProgressStore.submitAndAwait {
            val dao = records()
            val record = dao.getVodRecord(cid, sourceKey, vodInfo.id) ?: VodRecord()
            record.cid = cid
            record.sourceKey = sourceKey
            record.vodId = vodInfo.id
            record.updateTime = System.currentTimeMillis()
            record.dataJson = vodInfoGson().toJson(vodInfo)
            dao.insert(record)
        }
    }

    override suspend fun touchVodRecord(sourceKey: String, vodId: String): Boolean {
        if (UiSettingsStore.current.incognito) return false
        return records().touch(CurrentSubscription.cid(), sourceKey, vodId, System.currentTimeMillis()) > 0
    }

    override suspend fun deleteVodRecords(cid: String, items: List<VodInfo>, onRemoved: (HistoryRemoval) -> Unit) {
        if (items.isEmpty()) return
        val merge = SearchSettingsStore.current.historyMerge
        WatchProgressStore.submitAndAwait {
            val dao = records()
            val rows = if (merge) {
                val selected = items.mapTo(hashSetOf()) { it.sourceKey to it.id }
                dao.getAll(cid, Int.MAX_VALUE).filter { row ->
                    (row.sourceKey to row.vodId) in selected || parseRecord(row)?.let { record ->
                        items.any { HistoryMerge.isSameTitle(it.name, record.name) }
                    } == true
                }
            } else {
                items.mapNotNull { dao.getVodRecord(cid, it.sourceKey, it.id) }
            }
            val removed = rows.filter { dao.delete(it) > 0 }.map { HistoryOwner(cid, it.sourceKey, it.vodId) }
            if (removed.isEmpty()) return@submitAndAwait
            val remaining = dao.getOwners()
            val local = HistoryRemoval(removed, remaining.filter { it.cid == cid })
            local.owners.forEach { MergedWatchState.remove(cid, it) }
            finishRemoval(cid, HistoryRemoval(removed, remaining), onRemoved)
        }
    }

    override suspend fun deleteVodRecordAll(cid: String, onRemoved: (HistoryRemoval) -> Unit) {
        WatchProgressStore.submitAndAwait {
            val dao = records()
            val (removed, remaining) = dao.getOwners().partition { it.cid == cid }
            dao.deleteAll(cid)
            MergedWatchState.clear(cid)
            finishRemoval(cid, HistoryRemoval(removed, remaining), onRemoved)
        }
    }

    private suspend fun finishRemoval(cid: String, removal: HistoryRemoval, onRemoved: (HistoryRemoval) -> Unit) {
        WatchProgressStore.clearOwnersNow(cid, removal.owners)
        onRemoved(removal)
        UiEvents.post(UiChange.HistoryChanged)
    }

    override suspend fun bindEmptyCid(cid: String?) {
        if (cid.isNullOrEmpty()) return
        WatchProgressStore.submitAndAwait { records().bindEmptyCid(cid) }
    }
}
