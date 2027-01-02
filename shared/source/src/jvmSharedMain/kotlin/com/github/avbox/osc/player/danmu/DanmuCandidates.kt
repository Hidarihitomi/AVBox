package com.github.avbox.osc.player.danmu

import org.json.JSONArray
import org.json.JSONObject

/** Only used for automatic selection. Manual search keeps every result. */
internal class DanmuCandidates(private val request: DanmuMatch.Request) {
    data class Episode(val id: String, val title: String, val number: Int)

    private fun JSONObject.text(vararg keys: String): String {
        for (key in keys) {
            if (isNull(key)) continue
            val value = optString(key, "").trim()
            if (value.isNotBlank()) return value
        }
        return ""
    }

    private fun JSONArray.objects() = (0 until length()).mapNotNull { optJSONObject(it) }

    private fun JSONObject.type() = DanmuMatch.simple(
        listOf(text("typeDescription"), text("type", "type_name"), text("animeType", "category")).joinToString(" "),
    )

    private fun JSONObject.season(): Int? {
        val label = text("seasonNumber", "season")
        return label.toIntOrNull()?.takeIf { it > 0 } ?: DanmuMatch.seasonOf(label)
    }

    private fun JSONObject.score(title: String, season: Int? = season()): Int? {
        val year = text("year", "animeYear", "airDate", "startDate", "releaseDate", "vod_year")
            .take(4).toIntOrNull()?.takeIf { it in 1900..2099 }
        return request.showScore(title, year, type(), season)
    }

    private data class Ranked<T>(val value: T, val show: Int, val episode: Int = 0)

    private fun <T> highest(ranked: List<Ranked<T>>): List<T> {
        val best = ranked.maxWithOrNull(compareBy({ it.show }, { it.episode })) ?: return emptyList()
        return ranked.filter { it.show == best.show && it.episode == best.episode }.map { it.value }
    }

    private fun shows(body: String): List<JSONObject> {
        val root = JSONObject(body)
        val list = root.optJSONArray("animes") ?: root.optJSONArray("anime") ?: root.optJSONArray("data")
        return list?.objects() ?: listOf(root.optJSONObject("bangumi") ?: root)
    }

    fun hasCatalog(body: String) = shows(body).any {
        val episodes = it.optJSONArray("episodes") ?: it.optJSONObject("bangumi")?.optJSONArray("episodes")
        (episodes?.length() ?: 0) > 1
    }

    fun animeId(body: String): String? {
        val ranked = shows(body).mapNotNull { show ->
            val id = show.text("animeId", "id").ifEmpty { return@mapNotNull null }
            val score = show.score(show.text("animeTitle", "title", "name")) ?: return@mapNotNull null
            Ranked(id, score)
        }
        return highest(ranked).distinct().singleOrNull()
    }

    fun episodes(body: String, expectedId: String? = null): List<Episode> {
        val ranked = shows(body).flatMap { show ->
            val id = show.text("animeId", "id")
            if (expectedId != null && id.isNotEmpty() && expectedId != id) return@flatMap emptyList()
            val items = show.optJSONArray("episodes") ?: show.optJSONObject("bangumi")?.optJSONArray("episodes")
                ?: return@flatMap emptyList()
            val label = show.text("animeTitle", "title", "name").ifEmpty {
                if (expectedId == null) return@flatMap emptyList()
                request.name
            }
            val season = show.season() ?: DanmuMatch.seasonOf(label)
            val score = show.score(label, season ?: request.season) ?: return@flatMap emptyList()
            val requireSeason = expectedId == null && season == null && request.season != 1
            matchingEpisodes(items, DanmuMatch.isMovie(show.type()), score, requireSeason)
        }
        return highest(ranked).distinctBy { it.id }
    }

    private fun matchingEpisodes(items: JSONArray, movie: Boolean, showScore: Int, requireSeason: Boolean): List<Ranked<Episode>> =
        items.objects().mapNotNull { item ->
            val id = item.text("episodeId", "id").ifBlank { return@mapNotNull null }
            val number = item.declaredNumber() ?: return@mapNotNull null
            if (request.number > 0 && number >= 0 && number != request.number) return@mapNotNull null
            val title = DanmuMatch.simple(item.text("episodeTitle", "title", "name"))
            val season = item.season() ?: DanmuMatch.seasonOf(title)
            if (season?.let { it != request.season } ?: requireSeason) return@mapNotNull null
            val score = when {
                request.matchesEpisode(title, number) -> 3
                DanmuMatch.isSpecial(title) || DanmuMatch.isSpecial(request.episode) -> return@mapNotNull null
                DanmuMatch.seasonOf(title)?.let { it != request.season } == true -> return@mapNotNull null
                movie && request.number <= 0 -> when {
                    "粤语" in request.episode -> if ("粤语" in title) 2 else 0 // i18n: keep
                    "国语" in title || "普通话" in title -> 2 // i18n: keep
                    else -> 0
                }
                request.episode.isBlank() && items.length() == 1 -> 0
                else -> return@mapNotNull null
            }
            Ranked(Episode(id, title, number), showScore, score)
        }

    private fun JSONObject.declaredNumber(): Int? {
        val label = text("episodeNumber", "number", "sort")
        if (label.isEmpty()) return -1
        val value = label.toDoubleOrNull() ?: return if (DanmuMatch.isSpecial(label)) null else DanmuMatch.number(label)
        return value.toInt().takeIf { it.toDouble() == value }
    }

    fun url(body: String): String? {
        val text = body.trim()
        if (text.startsWith("http") || text.startsWith("file")) return text
        val items = when {
            text.startsWith("[") -> JSONArray(text).objects()
            text.startsWith("{") -> {
                val root = JSONObject(text)
                val results = root.optJSONArray("data") ?: root.optJSONArray("list") ?: root.optJSONArray("results")
                results?.objects() ?: listOf(root)
            }
            else -> return null
        }
        val ranked = items.mapNotNull { item ->
            val url = item.text("url").ifBlank { return@mapNotNull null }
            val score = remoteScore(item, items.size == 1) ?: return@mapNotNull null
            Ranked(url, score)
        }
        return highest(ranked).distinct().singleOrNull()
    }

    private fun remoteScore(item: JSONObject, single: Boolean): Int? {
        val show = item.text("animeTitle", "vod_name", "showTitle")
        val label = DanmuMatch.simple(item.text("name", "title"))
        val episode = DanmuMatch.simple(item.text("episodeTitle", "episodeName"))
        val explicit = DanmuMatch.simple(item.text("episode"))
        val declared = item.declaredNumber() ?: return null
        val (prefix, suffix) = if (request.sameTitle(label)) label to "" else DanmuMatch.splitEpisode(label)
        val title = show.ifEmpty { prefix }
        val labels = listOf(episode, explicit, suffix).filter { it.isNotBlank() }
        val hasEpisode = labels.isNotEmpty() || declared >= 0
        if (title.isEmpty() && !single && !hasEpisode) return null
        val season = item.season() ?: labels.firstNotNullOfOrNull { DanmuMatch.seasonOf(it) }
            ?: request.season.takeIf { title.isEmpty() }
        val score = item.score(title.ifEmpty { request.name }, season) ?: return null
        if (show.isNotEmpty() && prefix.isNotEmpty() && (suffix.isNotEmpty() || request.sameTitle(prefix))) {
            if (item.score(prefix, season) == null) return null
        }
        if (hasEpisode) {
            val number = if (declared >= 0) declared else labels.firstNotNullOfOrNull { label ->
                DanmuMatch.number(label).takeIf { it >= 0 }
            } ?: -1
            if (labels.ifEmpty { listOf("") }.any { !request.matchesEpisode(it, number) }) return null
        } else if (request.number > 0 && (!single || title.isNotEmpty())) return null
        return score + (if (title.isNotEmpty()) 1 else 0) + (if (hasEpisode) 1 else 0)
    }
}
