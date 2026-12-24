package com.github.avbox.osc.data

import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.data.settings.SearchSettingsStore
import com.github.avbox.osc.data.settings.UiSettingsStore
import com.github.avbox.osc.util.HistoryMerge
import com.github.avbox.osc.util.AppLog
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

    suspend fun deleteVodRecord(sourceKey: String?, vodInfo: VodInfo)

    suspend fun deleteVodRecordAll()

    suspend fun bindEmptyCid(cid: String?)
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
        val dao = records()
        val record = dao.getVodRecord(cid, sourceKey, vodInfo.id) ?: VodRecord()
        record.cid = cid
        record.sourceKey = sourceKey
        record.vodId = vodInfo.id
        record.updateTime = System.currentTimeMillis()
        record.dataJson = vodInfoGson().toJson(vodInfo)
        dao.insert(record)
    }

    override suspend fun touchVodRecord(sourceKey: String, vodId: String): Boolean {
        if (UiSettingsStore.current.incognito) return false
        return records().touch(CurrentSubscription.cid(), sourceKey, vodId, System.currentTimeMillis()) > 0
    }

    override suspend fun deleteVodRecord(sourceKey: String?, vodInfo: VodInfo) {
        val dao = records()
        val cid = CurrentSubscription.cid()
        WatchProgressStore.submitAndAwait {
            val rows = if (SearchSettingsStore.current.historyMerge) {
                dao.getAll(cid, Int.MAX_VALUE).filter { row ->
                    (row.sourceKey == sourceKey && row.vodId == vodInfo.id) ||
                        parseRecord(row)?.let { HistoryMerge.isSameTitle(vodInfo.name, it.name) } == true
                }
            } else listOfNotNull(dao.getVodRecord(cid, sourceKey, vodInfo.id))
            rows.forEach { row ->
                dao.delete(row)
                val owner = row.sourceKey.orEmpty() + "|" + row.vodId.orEmpty()
                MergedWatchState.remove(cid, owner)
                WatchProgressStore.clearOwnerNow(owner)
            }
        }
    }

    override suspend fun deleteVodRecordAll() {
        val cid = CurrentSubscription.cid()
        WatchProgressStore.submitAndAwait {
            records().deleteAll(cid)
            MergedWatchState.clear(cid)
        }
    }

    override suspend fun bindEmptyCid(cid: String?) {
        if (cid.isNullOrEmpty()) return
        records().bindEmptyCid(cid)
    }
}
