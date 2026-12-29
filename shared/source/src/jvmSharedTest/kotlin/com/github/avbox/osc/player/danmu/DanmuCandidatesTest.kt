package com.github.avbox.osc.player.danmu

import com.github.avbox.osc.bean.VodInfo
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DanmuCandidatesTest {
    private val request = DanmuMatch.Request("云海", "第3集", 2024, "电视剧")
    private val matcher = DanmuCandidates(request)

    @Test
    fun rankOnlyShowsThatHaveTheRequestedEpisode() {
        val body = """{"animes":[
            {"animeTitle":"云海","year":2024,"episodes":[{"episodeId":101,"episodeTitle":"第1集"}]},
            {"animeTitle":"云海","episodes":[{"episodeId":203,"episodeTitle":"第3集"}]}
        ]}"""
        assertEquals("203", matcher.episodes(body).singleOrNull()?.id)
    }

    @Test
    fun requireMatchingYearKindAndSeasonWhenPresent() {
        val body = """{"animes":[
            {"animeTitle":"云海","year":2023,"episodes":[{"episodeId":1,"episodeNumber":3}]},
            {"animeTitle":"云海","typeDescription":"动画","episodes":[{"episodeId":2,"episodeNumber":3}]},
            {"animeTitle":"云海 第二季","episodes":[{"episodeId":3,"episodeNumber":3}]},
            {"animeTitle":"云海","episodes":[{"episodeId":4,"episodeNumber":3}]},
            {"animeTitle":"云海 (2024)","episodes":[{"episodeId":5,"episodeNumber":3}]}
        ]}"""
        assertEquals("5", matcher.episodes(body).singleOrNull()?.id)
    }

    @Test
    fun episodeCanIdentifySeasonWhenParentHasNoSeason() {
        val second = DanmuCandidates(DanmuMatch.Request("云海 第二季", "03"))
        val body = """{"animes":[{"animeTitle":"云海","episodes":[
            {"episodeId":1,"episodeTitle":"S01E03"},
            {"episodeId":2,"episodeTitle":"S02E03"},
            {"episodeId":3,"episodeTitle":"第3集"}
        ]}]}"""
        assertEquals("2", second.episodes(body).singleOrNull()?.id)
        assertTrue(second.episodes(body.replace("云海", "云海 第一季")).isEmpty())
    }

    @Test
    fun skipSpecialsAndDisagreeingNumbersEvenWithAnExactDeclaredNumber() {
        val body = """{"animeTitle":"云海","episodes":[
            {"episodeId":1,"episodeNumber":3,"episodeTitle":"第3集 预告"},
            {"episodeId":2,"episodeNumber":3,"episodeTitle":"EP03.5"},
            {"episodeId":3,"episodeNumber":3,"episodeTitle":"第30集"},
            {"episodeId":4,"episodeNumber":3.5,"episodeTitle":"第3集"},
            {"episodeId":5,"episodeNumber":3,"episodeTitle":"第3集-第4集"},
            {"episodeId":6,"episodeNumber":3,"episodeTitle":"S01E04.mkv"},
            {"episodeId":7,"episodeNumber":3,"episodeTitle":"初见"}
        ]}"""
        assertEquals(listOf("7"), matcher.episodes(body).map { it.id })
    }

    @Test
    fun handleFullWidthAndCommonFileNamesWithoutUsingQualityOrYearAsEpisode() {
        assertEquals(3, DanmuMatch.number("Ｓ０２Ｅ０３.1080p.mkv"))
        assertEquals(3, DanmuMatch.number("[1080P]03_4K.mp4"))
        assertEquals(3, DanmuMatch.number("EP.03 - 初见"))
        assertEquals(103, DanmuMatch.number("第一百零三话"))
        for (text in listOf("1080P", "4K", "2024-03-01", "1.3GB", "S02E03.5", "第3-4集")) {
            assertEquals(text, -1, DanmuMatch.number(text))
        }
    }

    @Test
    fun normalizeFormattingWithoutMergingSequels() {
        assertTrue(DanmuMatch.sameShow("云海 第二季 [1080P]", "03", "云海 S02"))
        assertFalse(DanmuMatch.sameShow("云海2", "03", "云海"))
        assertFalse(DanmuMatch.sameShow("云海 第二季", "S01E03", "云海 第一季"))
    }

    @Test
    fun checkAllEpisodeFieldsOfACombinedResult() {
        val body = """{"data":[
            {"name":"云海 第3集 预告","episode":3,"url":"trailer"},
            {"name":"云海 第30集","episode":3,"url":"wrong"},
            {"name":"云海 第3集 初见","url":"right"}
        ]}"""
        assertEquals("right", matcher.url(body))
        assertNull(matcher.url("""{"animeTitle":"云海","title":"第30集","episodeNumber":3,"url":"conflict"}"""))
    }

    @Test
    fun duplicatesAreHarmlessButDifferentTargetsRemainAmbiguousInEitherOrder() {
        val a = """{"name":"云海 第三集","url":"a"}"""
        val b = """{"name":"云海 EP03","url":"b"}"""
        assertEquals("a", matcher.url("[$a,$a]"))
        assertNull(matcher.url("[$a,$b]"))
        assertNull(matcher.url("[$b,$a]"))
        val body = """{"animeTitle":"云海","episodes":[
            {"id":1,"number":3},{"id":1,"number":3},{"id":2,"number":3}
        ]}"""
        assertEquals(setOf("1", "2"), matcher.episodes(body).map { it.id }.toSet())
    }

    @Test
    fun bangumiDetailsMustBelongToVerifiedId() {
        val body = """{"bangumi":{"animeId":88,"episodes":[{"id":5,"episodeNumber":3}]}}"""
        assertTrue(matcher.episodes(body, "89").isEmpty())
        assertEquals("5", matcher.episodes(body, "88").singleOrNull()?.id)
        assertTrue(matcher.episodes(body).isEmpty())
    }

    @Test
    fun playbackAcceptsSuppliedCandidatesWithoutNetwork() = runBlocking {
        val vod = VodInfo(name = "云海 第二季", year = 2024, type = "电视剧")
        val body = """[{"name":"云海 S01E03","url":"other"},{"name":"云海 S02E03 初见","url":"right"}]"""
        assertEquals("right", DanmakuApi.searchForPlayback(vod, "03", body, allowSearch = false))
        assertNull(DanmakuApi.searchForPlayback(vod, "04", body, allowSearch = false))
        assertEquals("file:///local.xml", DanmakuApi.searchForPlayback(vod, "03", "file:///local.xml", false))
    }

    @Test
    fun doNotMixSplitEpisodesOrGuessFromOneShowName() {
        assertFalse(DanmuMatch.sameEpisode("第3期（上）", "第3期（下）", 3))
        assertTrue(DanmuMatch.sameEpisode("第3期（上）", "第三期上", 3))
        assertFalse(DanmuMatch.sameEpisode("第3期", "第三期上", 3))
        assertNull(matcher.url("""{"name":"云海","url":"episode-unknown"}"""))
        assertNull(matcher.url("""{"animeTitle":"云海","name":"云海 第二季","episode":3,"url":"wrong"}"""))
        assertEquals("direct", matcher.url("""{"url":"direct"}"""))
    }
}
