package com.github.avbox.osc.data

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.google.gson.JsonParser
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FollowMigrationTest {
    @Test
    fun versionOneKeepsFavoritesAndAllowsNewSchedules() = verifyUpgrade(1)

    @Test
    fun versionTwoKeepsExistingSchedulesAtTheTopOfTheHour() = verifyUpgrade(2)

    private fun verifyUpgrade(version: Int) = runBlocking {
        val directory = Files.createTempDirectory("follow-migration").toFile()
        AppDataManager.init(directory)
        try {
            val file = File("schemas/com.github.avbox.osc.data.AppDataBase/$version.json")
            val schema = JsonParser.parseString(file.readText()).asJsonObject.getAsJsonObject("database")
            BundledSQLiteDriver().open(AppDataManager.dbFile().absolutePath).use { db ->
                for (entry in schema.getAsJsonArray("entities")) {
                    val entity = entry.asJsonObject
                    db.execSQL(entity["createSql"].asString.replace("\${TABLE_NAME}", entity["tableName"].asString))
                }
                for (query in schema.getAsJsonArray("setupQueries")) db.execSQL(query.asString)
                db.execSQL("PRAGMA user_version = $version")
                db.execSQL("INSERT INTO vodCollect (id, name, updateTime) VALUES (42, 'preserved', 21)")
                if (version == 2) {
                    db.execSQL("INSERT INTO vodFollow (id, cid, sourceKey, vodId, addedTime, updateDays, updateHour) " +
                        "VALUES (8, 'cid', 'src', 'vod', 123, '0,5', 19)")
                }
            }
            val database = AppDataManager.get()
            assertEquals("preserved", database.getVodCollectDao().getVodCollect(42)?.name)
            val dao = database.getVodFollowDao()
            val existing = dao.getVodFollow("cid", "src", "vod")
            if (version == 2) {
                val saved = requireNotNull(existing)
                assertEquals(8, saved.id)
                assertEquals(123L, saved.addedTime)
                assertEquals("0,5", saved.updateDays)
                assertEquals(19, saved.updateHour)
                assertEquals(0, saved.updateMinute)
            }
            val follow = existing ?: VodFollow().apply {
                cid = "cid"
                sourceKey = "src"
                vodId = "vod"
            }
            follow.updateMinute = 37
            assertTrue(dao.insert(follow) > 0)
            AppDataManager.close()
            val restored = AppDataManager.get().getVodFollowDao().getVodFollow("cid", "src", "vod")
            assertEquals(37, restored?.updateMinute)
        } finally {
            AppDataManager.close()
            directory.deleteRecursively()
        }
    }
}
