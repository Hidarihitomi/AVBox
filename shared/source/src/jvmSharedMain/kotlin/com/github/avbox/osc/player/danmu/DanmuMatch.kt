package com.github.avbox.osc.player.danmu

internal object DanmuMatch {
    private val episode = Regex("""(?:第\s*|(?i:ep(?:isode)?|e)\s*|^\s*|(?=\d+\s*[集话話回期]))(\d{1,4})(?![\d.]|\s*(?:季|部|年|[pPkK]))(?:\s*[集话話回期]|\b|$)""")
    private val season = Regex("""第\s*([一二三四五六七八九十\d]+)\s*季|(?i:\bseason\s*|s)(\d{1,2})(?=e\d|\b|$)""", RegexOption.IGNORE_CASE)
    private val separators = Regex("""[\s\p{P}]+""")
    private val year = Regex("""[（(](?:19|20)\d{2}[)）]$""")

    fun number(text: String?): Int = episode.find(text.orEmpty())?.groupValues?.get(1)?.toIntOrNull() ?: -1

    private fun seasonOf(text: String): Int? {
        val match = season.find(text) ?: return null
        val value = match.groupValues[1].ifEmpty { match.groupValues[2] }
        return value.toIntOrNull() ?: "一二三四五六七八九十".indexOf(value).takeIf { value.length == 1 && it >= 0 }?.plus(1)
    }

    private fun base(title: String): String = separators.replace(season.replace(year.replace(title.trim(), ""), ""), "").lowercase()

    fun sameShow(request: String, episode: String, candidate: String): Boolean {
        val expected = seasonOf(episode) ?: seasonOf(request) ?: 1
        return base(request).isNotEmpty() && base(request) == base(candidate) && expected == (seasonOf(candidate) ?: 1)
    }

    fun sameEpisode(request: String, title: String, declared: Int): Boolean {
        if (request.isBlank()) return false
        val season = seasonOf(title)
        if (season != null && seasonOf(request) != null && season != seasonOf(request)) return false
        val target = number(request)
        if (target <= 0) return request.trim().equals(title.trim(), ignoreCase = true)
        if (declared > 0) return declared == target
        return number(title) == target
    }
}
