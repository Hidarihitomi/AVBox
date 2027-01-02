package com.github.avbox.osc.player.danmu

import com.github.catvod.crawler.js.Trans
import java.text.Normalizer

internal object DanmuMatch {
    private const val DIGITS = "一二三四五六七八九十百千零〇两" // i18n: keep
    private val units = Regex("[十百千]") // i18n: keep
    private val numberTag = Regex(
        """第\s*([0-9$DIGITS]{1,7})\s*[集话話回期]|(?<![\d.])([0-9]{1,4})\s*[集话話回期]|(?<![a-z])(?:ep(?:isode)?|e)\s*[.#_-]?\s*(\d{1,4})(?!\d)""", // i18n: keep
        RegexOption.IGNORE_CASE,
    )
    private val leadingNumber = Regex("""^(?:第\s*|#\s*)?(\d{1,4})(?=$|[\s._:、-])(?!\.\d)(?!\s*(?:季|部|年|[pPkK]|[MmGg][Bb]))""") // i18n: keep
    private val seasonTag = Regex("""第\s*([0-9$DIGITS]{1,6})\s*季|(?<![a-z])(?:season\s*|s)(\d{1,2})(?=ep?\d|[^a-z0-9]|$)""", RegexOption.IGNORE_CASE) // i18n: keep
    private val yearTag = Regex("""[(\[【]\s*((?:19|20)\d{2})\s*[)\]】]""")
    private val quality = Regex("""(?<![a-z0-9])(?:[\[(【]\s*)?(?:(?:480|720|1080|2160)p|[48]k|uhd|hdr(?:10)?|蓝光|超清|高清)(?![a-z0-9])(?:\s*[)\]】])?""", RegexOption.IGNORE_CASE) // i18n: keep
    private val separators = Regex("""[\s\p{P}]+""")
    private val special = Regex("""特别篇|特别集|番外|特典|花絮|预告|先导片|总集篇|幕后|彩蛋|加更|抢先看|(?<![a-z])(?:ova|oad|sp|special|pv|trailer)(?![a-z])""", RegexOption.IGNORE_CASE) // i18n: keep
    private val fractional = Regex("""\d+\.\d+\s*[集话話回期]|(?:^|第|ep?\.?\s*)\d+\.\d+(?!\d|[a-z])""", RegexOption.IGNORE_CASE)
    private val range = Regex("""(?:^|第|ep?\.?\s*)\d{1,4}\s*(?:[集话話回期]\s*)?[-~至–]\s*(?:第|ep?)?\s*\d{1,4}(?!\d|[a-z])""", RegexOption.IGNORE_CASE) // i18n: keep
    private val part = Regex("""(?:[集话話期回]\s*|[\[(【]\s*|\d\s*)([上中下])(?=\s*(?:[)\]】]|篇|半|$))""") // i18n: keep
    private val plainSuffix = Regex("""(?:^|[\s_-])(\d{1,4})$""")
    private val animated = Regex("动漫|动画|番剧|新番|国漫|日漫|美漫|韩漫|动态漫|卡通|anime|animation|dongman|donghua|bangumi", RegexOption.IGNORE_CASE) // i18n: keep
    private val live = Regex("tv[ -]?series|真人|电视剧|连续剧|国产剧|美剧|日剧|韩剧|港剧|台剧|网剧|特摄|特撮|drama|live[ -]?action", RegexOption.IGNORE_CASE) // i18n: keep
    private val movie = Regex("电影|剧场版|movie|film", RegexOption.IGNORE_CASE) // i18n: keep
    private val variety = Regex("综艺|真人秀|variety", RegexOption.IGNORE_CASE) // i18n: keep

    fun simple(text: String?): String = Trans.t2s(text.orEmpty()).orEmpty().trim()

    private fun normalize(text: String?) = Normalizer.normalize(simple(text), Normalizer.Form.NFKC)

    private fun parseNumber(value: String): Int? {
        value.toIntOrNull()?.let { return it }
        val digits = value.replace('两', '二').replace('〇', '零')
        if (!units.containsMatchIn(digits)) {
            return digits.fold(0) { result, ch ->
                val digit = "零一二三四五六七八九".indexOf(ch).takeIf { it >= 0 } ?: return null // i18n: keep
                result * 10 + digit
            }
        }
        var total = 0
        var digit = 0
        for (ch in digits) {
            val unit = when (ch) {
                '十' -> 10
                '百' -> 100
                '千' -> 1000
                else -> 0
            }
            if (unit != 0) {
                total += digit.coerceAtLeast(1) * unit
                digit = 0
            } else {
                digit = "零一二三四五六七八九".indexOf(ch).takeIf { it >= 0 } ?: return null // i18n: keep
            }
        }
        return total + digit
    }

    private fun clean(text: String?) = quality.replace(normalize(text), " ").trim()

    fun number(text: String?): Int {
        val label = clean(text)
        if (fractional.containsMatchIn(label) || range.containsMatchIn(label)) return -1
        val tag = numberTag.find(label)?.groupValues?.drop(1)?.firstOrNull { it.isNotEmpty() }
        if (tag != null) return parseNumber(tag) ?: -1
        val plain = leadingNumber.find(label)?.groupValues?.get(1)?.toIntOrNull() ?: return -1
        return if (plain in 1900..2099) -1 else plain
    }

    fun seasonOf(text: String): Int? {
        val match = seasonTag.find(normalize(text)) ?: return null
        return parseNumber(match.groupValues[1].ifEmpty { match.groupValues[2] })
    }

    fun splitEpisode(text: String): Pair<String, String> {
        val label = clean(text)
        val tag = numberTag.find(label) ?: plainSuffix.find(label) ?: return label to ""
        val start = tag.range.first
        val prefix = label.take(start).trimEnd(' ', '.', '-', '_')
        val season = seasonTag.find(label)?.takeIf { it.range.last == start - 1 }
        if (season != null) return label.take(season.range.first).trimEnd() to label.drop(season.range.first)
        return prefix to label.drop(start).trimStart(' ', '-', '_')
    }

    private fun yearOf(title: String) = yearTag.find(normalize(title))?.groupValues?.get(1)?.toIntOrNull()
    private fun base(title: String) = separators.replace(seasonTag.replace(yearTag.replace(clean(title), ""), ""), "").lowercase()
    fun isMovie(type: String) = movie.containsMatchIn(type)
    fun isSpecial(title: String): Boolean {
        val label = normalize(title)
        return special.containsMatchIn(label) || fractional.containsMatchIn(label) || range.containsMatchIn(label)
    }

    private enum class Kind { Animation, Drama, Variety }

    private fun kind(type: String): Kind? = when {
        variety.containsMatchIn(type) -> Kind.Variety
        animated.containsMatchIn(type) -> Kind.Animation
        live.containsMatchIn(type) -> Kind.Drama
        else -> null
    }

    class Request(name: String?, episode: String?, year: Int = 0, type: String? = null, source: String? = null) {
        val name = simple(name)
        val episode = simple(episode)
        val searchTitle = yearTag.replace(clean(this.name), "").trim().ifEmpty { this.name }
        val baseTitle = seasonTag.replace(searchTitle, "").trim().ifEmpty { searchTitle }
        val number = DanmuMatch.number(this.episode)
        private val nameSeason = seasonOf(this.name)
        private val episodeSeason = seasonOf(this.episode)
        val season = episodeSeason ?: nameSeason ?: 1
        private val title = base(this.name)
        private val expectedYear = yearOf(this.name) ?: year.takeIf { it in 1900..2099 }
        private val expectedKind = kind(simple(type)) ?: kind(simple(source))?.takeIf { it == Kind.Animation }
        private val movie = isMovie(simple(type))

        val showKey = listOf(title, season, expectedYear, expectedKind, movie).joinToString("|")

        fun matchesEpisode(title: String, declared: Int) = sameEpisode(episode, number, title, declared, season)

        fun sameTitle(candidate: String) = title.isNotEmpty() && title == base(candidate)

        fun showScore(candidate: String, year: Int? = null, type: String = "", seasonNumber: Int? = null): Int? {
            val label = simple(candidate)
            if (nameSeason != null && episodeSeason != null && nameSeason != episodeSeason) return null
            if (!sameTitle(label)) return null
            val taggedSeason = seasonOf(label)
            if (seasonNumber != null && seasonNumber != season) return null
            if ((taggedSeason ?: seasonNumber ?: 1) != season) return null
            val taggedYear = yearOf(label)
            if (expectedYear != null && ((year != null && year != expectedYear) ||
                    (taggedYear != null && taggedYear != expectedYear))) return null
            val candidateKind = kind(type)
            if (expectedKind != null && candidateKind != null && candidateKind != expectedKind) return null
            if (isMovie(type) && (number > 0 || (!movie && expectedKind == Kind.Drama))) return null
            if (movie && !isMovie(type) && candidateKind == Kind.Drama) return null
            var score = 0
            if (expectedYear != null && (year == expectedYear || taggedYear == expectedYear)) score++
            if (expectedKind != null && expectedKind == candidateKind) score++
            if (movie && isMovie(type)) score++
            return score
        }
    }

    fun sameShow(request: String, episode: String, candidate: String): Boolean =
        Request(request, episode).showScore(candidate) != null

    fun sameEpisode(request: String, title: String, declared: Int, season: Int = seasonOf(request) ?: 1): Boolean =
        sameEpisode(request, number(request), title, declared, season)

    private fun sameEpisode(request: String, target: Int, title: String, declared: Int, season: Int): Boolean {
        if (request.isBlank()) return false
        val label = simple(title)
        if (seasonOf(label)?.let { it != season } == true) return false
        if (declared >= 0 && target > 0 && declared != target) return false
        if (target <= 0 || isSpecial(request) || isSpecial(label)) return normalize(request).equals(normalize(label), ignoreCase = true)
        if (part.find(normalize(request))?.groupValues?.get(1) != part.find(normalize(label))?.groupValues?.get(1)) return false
        val fromTitle = number(label)
        if (fromTitle >= 0 && fromTitle != target) return false
        return declared == target || fromTitle == target
    }
}
