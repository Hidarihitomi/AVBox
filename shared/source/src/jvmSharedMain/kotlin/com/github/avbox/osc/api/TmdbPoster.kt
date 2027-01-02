package com.github.avbox.osc.api

import com.github.avbox.osc.api.TmdbApi
import com.github.avbox.osc.bean.HomeKind
import com.github.avbox.osc.bean.HomePosterRequest
import com.github.avbox.osc.bean.Movie
import com.github.avbox.osc.bean.TmdbDetail
import com.github.avbox.osc.bean.TmdbEpisode
import com.github.avbox.osc.bean.TmdbPerson
import com.github.avbox.osc.bean.TmdbSearchHit
import com.github.avbox.osc.util.KVKeys
import com.github.avbox.osc.util.KV
import com.github.avbox.osc.util.AppLog
import com.github.avbox.osc.util.MD5
import com.github.avbox.osc.util.TmdbImages
import com.github.avbox.osc.util.net.HttpException
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.lang.reflect.Type
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

object TmdbPoster {

    private const val CACHE_KEY_PREFIX = "cache_tmdb_"
    private const val HITS_CACHE_PREFIX = "cache_tmdb_hits_"
    private const val IMAGES_CACHE_PREFIX = "cache_tmdb_images_"
    private const val LOGOS_CACHE_PREFIX = "cache_tmdb_logos_"
    private const val DETAIL_CACHE_PREFIX = "cache_tmdb_detail2_"


    private const val EPISODES_CACHE_PREFIX = "cache_tmdb_episodes3_"
    private const val SEASON_CACHE_PREFIX = "cache_tmdb_season2_"
    private const val STILLS_CACHE_PREFIX = "cache_tmdb_stills_"
    private const val PERSON_CACHE_PREFIX = "cache_tmdb_person_"
    private const val ALIAS_HIT_CACHE_PREFIX = "cache_tmdb_alias_"
    private const val ALTS_CACHE_PREFIX = "cache_tmdb_alts_"
    private const val MAX_ALIAS_CANDIDATES = 2
    private const val NEGATIVE_MARK = "-"
    private const val NEGATIVE_TTL_MS = 7L * 24 * 60 * 60 * 1000


    private const val EXPIRY_PREFIX = "exp:"
    private const val INCOMPLETE_TTL_MS = 12L * 60 * 60 * 1000

    private const val DETAIL_TTL_MS = 24L * 60 * 60 * 1000
    private const val BACKOFF_MS = 60_000L
    private const val MAX_MEMORY_ENTRIES = 512
    private const val MAX_CONCURRENT_REQUESTS = 4
    private const val LIST_SEPARATOR = ","

    private val hitsType: Type = object : TypeToken<List<TmdbSearchHit>>() {}.type

    private val detailType: Type = object : TypeToken<TmdbDetail>() {}.type

    private val personType: Type = object : TypeToken<TmdbPerson>() {}.type

    private val aliasHitType: Type = object : TypeToken<TmdbSearchHit>() {}.type

    private val titlesType: Type = object : TypeToken<List<String>>() {}.type

    private val episodeListType: Type = object : TypeToken<List<TmdbEpisode>>() {}.type

    private val gson = Gson()

    internal var clientFactory: () -> TmdbApi.TmdbClient = { TmdbApi.DefaultTmdbClient() }

    @Volatile
    private var backoffUntil = 0L

    private val memory = object : LinkedHashMap<String, String>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
            size > MAX_MEMORY_ENTRIES
    }

    private val inflight = HashMap<String, Deferred<String?>>()

    private val semaphore: Semaphore by lazy { Semaphore(MAX_CONCURRENT_REQUESTS) }

    private val scope: CoroutineScope by lazy { CoroutineScope(SupervisorJob() + Dispatchers.IO) }

    fun notifyConfigChanged() {
        synchronized(memory) { memory.clear() }
        try {
            for (key in KV.keys(CACHE_KEY_PREFIX)) KV.delete(key)
        } catch (e: Exception) {
            AppLog.e("TmdbPoster", e)
        }
        TmdbImages.notifyConfigChanged()
    }

    fun clearCachedPosters() {
        notifyConfigChanged()
    }

    private fun isActive(): Boolean = TmdbImages.isActive()

    internal fun nameCandidates(name: String?, altName: String?): List<String> {
        val primary = name.orEmpty().trim()
        val alt = altName.orEmpty().trim()
        return when {
            primary.isEmpty() -> if (alt.isEmpty()) emptyList() else listOf(alt)
            alt.isEmpty() || alt == primary -> listOf(primary)
            else -> listOf(primary, alt)
        }
    }

    fun cachedPoster(name: String?, year: Int, altName: String? = null): String? {
        if (!isActive()) return null
        var known = false
        for (candidate in nameCandidates(name, altName)) {
            val hits = cachedHits(candidate) ?: continue
            known = true
            val best = bestHit(hits, candidate, year) ?: cachedAliasHit(candidate) ?: continue
            return best.posterPath
        }
        return if (known) "" else null
    }

    fun cachedImages(name: String?, year: Int, altName: String? = null): List<String>? {
        if (!isActive()) return null
        var known = false
        for (candidate in nameCandidates(name, altName)) {
            val hits = cachedHits(candidate) ?: continue
            known = true
            val best = bestHit(hits, candidate, year) ?: cachedAliasHit(candidate) ?: continue
            return cachedImagesById(best.mediaType, best.id)
        }
        return if (known) emptyList() else null
    }

    fun cachedBackdrops(name: String?, year: Int, altName: String? = null): List<String>? {
        if (!isActive()) return null
        var known = false
        for (candidate in nameCandidates(name, altName)) {
            val hits = cachedHits(candidate) ?: continue
            known = true
            val best = bestHit(hits, candidate, year) ?: cachedAliasHit(candidate) ?: continue
            return cachedStillsById(best.mediaType, best.id)
        }
        return if (known) emptyList() else null
    }

    fun cachedLogo(name: String?, year: Int, altName: String? = null): String? {
        if (!isActive()) return ""
        var known = false
        for (candidate in nameCandidates(name, altName)) {
            val hits = cachedHits(candidate) ?: continue
            known = true
            val best = bestHit(hits, candidate, year) ?: cachedAliasHit(candidate) ?: continue
            val logos = cachedLogosById(best.mediaType, best.id) ?: return null
            return logos.firstOrNull().orEmpty()
        }
        return if (known) "" else null
    }

    private val animationLabel = Regex(
        "动漫|動漫|动画|動畫|番剧|番劇|国漫|國漫|日漫|美漫|韩漫|韓漫|动态漫|動態漫|新番|追番|卡通|anime|animation|dongman|donghua|bangumi", // i18n: keep
        RegexOption.IGNORE_CASE,
    )
    private val liveVersion = Regex("真人版|真人剧|真人劇|电视剧版|電視劇版|剧版|劇版|live[ -]?action", RegexOption.IGNORE_CASE) // i18n: keep
    private val liveCategory = Regex("电视剧|電視劇|连续剧|連續劇|国产剧|國產劇|美剧|美劇|日剧|日劇|韩剧|韓劇|港剧|港劇|台剧|台劇|综艺|綜藝|特摄|特攝|特撮|真人") // i18n: keep

    fun isAnimationSource(name: String?, key: String?, categories: List<String>): Boolean {
        val labelled = animationLabel.containsMatchIn(name.orEmpty()) || animationLabel.containsMatchIn(key.orEmpty())
        if (labelled) return true
        return categories.count { animationLabel.containsMatchIn(it) } >= 2 &&
            categories.none { liveCategory.containsMatchIn(it) || it == "电影" || it == "電影" } // i18n: keep
    }

    fun homeKind(video: Movie.Video, category: String?, animationSource: Boolean): HomeKind {
        val title = video.name.orEmpty()
        if (liveVersion.containsMatchIn(title)) return HomeKind.LiveAction
        val labels = listOfNotNull(video.type, video.tag, video.sourceGenres, video.sourceTypeId, category)
        return when {
            animationLabel.containsMatchIn(title) || labels.any { animationLabel.containsMatchIn(it) } -> HomeKind.Animation
            labels.any { liveCategory.containsMatchIn(it) } -> HomeKind.LiveAction
            animationSource -> HomeKind.Animation
            else -> HomeKind.Unknown
        }
    }

    internal fun animationHit(hits: List<TmdbSearchHit>, title: String?, year: Int): TmdbSearchHit? =
        bestHit(hits.filter { it.animation == true }, title, year)

    fun cachedHomePoster(video: Movie.Video, kind: HomeKind): String? =
        matchHomePoster(video, kind, ::cachedHits) { hits, title, year ->
            bestHit(hits, title, year) ?: cachedAliasHit(title)
        }

    suspend fun homePoster(request: HomePosterRequest): String? =
        matchHomePoster(request.video, request.kind, { ensureHits(it, requireGenres = true) }) { hits, title, year ->
            pickBestWithAlias(hits, title, year)
        }

    // Apply the same version check to cached cards and newly fetched carousel artwork.
    private inline fun matchHomePoster(
        video: Movie.Video,
        kind: HomeKind,
        lookup: (String) -> List<TmdbSearchHit>?,
        pick: (List<TmdbSearchHit>, String, Int) -> TmdbSearchHit?,
    ): String? {
        if (!isActive()) return null
        for (title in nameCandidates(video.name, video.en)) {
            val hits = lookup(title) ?: continue
            val hit = when (kind) {
                // Never use an unfiltered alias from another adaptation for an animated title.
                HomeKind.Animation -> animationHit(hits, title, video.year)
                HomeKind.LiveAction -> bestHit(hits.filter { it.animation == false }, title, video.year)
                    ?: cachedAliasHit(title)?.takeIf { it.animation == false }
                HomeKind.Unknown -> {
                    // If both versions match, keep the provider's picture until the category is known.
                    if (!video.pic.isNullOrBlank() && hits.any { it.animation == true } &&
                        animationHit(hits, title, video.year) != null &&
                        bestHit(hits.filter { it.animation == false }, title, video.year) != null
                    ) return null
                    pick(hits, title, video.year)
                }
            }
            if (hit != null) return hit.posterPath
        }
        return null
    }

    suspend fun resolvePoster(name: String?, year: Int, altName: String? = null): String? {
        for (candidate in nameCandidates(name, altName)) {
            val hits = ensureHits(candidate) ?: continue
            val best = pickBestWithAlias(hits, candidate, year)
            val tvOnly = TmdbApi.parseSeasonHint(candidate) != null
            AppLog.i("echo-tmdb pick q=${TmdbApi.searchQuery(candidate)} tvOnly=$tvOnly -> ${best?.posterPath ?: "none"}")
            best?.let { return it.posterPath }
        }
        return ""
    }

    suspend fun resolveImages(name: String?, year: Int, altName: String? = null): List<String> {
        for (candidate in nameCandidates(name, altName)) {
            val hits = ensureHits(candidate) ?: continue
            val best = pickBestWithAlias(hits, candidate, year) ?: continue
            return ensureImages(best.mediaType, best.id)
        }
        return emptyList()
    }

    suspend fun resolveBackdrops(name: String?, year: Int, altName: String? = null): List<String> {
        for (candidate in nameCandidates(name, altName)) {
            val hits = ensureHits(candidate) ?: continue
            val best = pickBestWithAlias(hits, candidate, year) ?: continue
            return ensureStills(best.mediaType, best.id)
        }
        return emptyList()
    }

    suspend fun resolveLogo(name: String?, year: Int, altName: String? = null): String {
        if (!isActive()) return ""
        for (candidate in nameCandidates(name, altName)) {
            val hits = ensureHits(candidate) ?: continue
            val best = pickBestWithAlias(hits, candidate, year) ?: continue
            return ensureLogos(best.mediaType, best.id).firstOrNull().orEmpty()
        }
        return ""
    }

    fun cachedDetail(name: String?, year: Int, altName: String? = null): TmdbDetail? {
        if (!isActive()) return null
        for (candidate in nameCandidates(name, altName)) {
            val hits = cachedHits(candidate) ?: continue
            val best = bestHit(hits, candidate, year) ?: cachedAliasHit(candidate) ?: continue
            val raw = readCached(detailKey(best.mediaType, best.id)) ?: return null
            return decodeDetailValue(raw)
        }
        return null
    }

    fun cachedPerson(id: Int): TmdbPerson? {
        if (id <= 0 || !isActive()) return null
        val raw = readCached(personKey(id)) ?: return null
        return decodePersonValue(raw)
    }

    suspend fun resolvePerson(id: Int): TmdbPerson? {
        if (id <= 0) return null
        val key = personKey(id)
        val cachedRaw = readCached(key)
        if (cachedRaw != null) return decodePersonValue(cachedRaw)
        if (!isActive() || onBackoff()) return null
        val raw = requestShared(key) { fetchPerson(id) } ?: return null
        writeCached(key, raw)
        return decodePersonValue(raw)
    }

    suspend fun resolveDetail(name: String?, year: Int, altName: String? = null): TmdbDetail? {
        for (candidate in nameCandidates(name, altName)) {
            val hits = ensureHits(candidate) ?: continue
            val best = pickBestWithAlias(hits, candidate, year) ?: continue
            return ensureDetail(best.mediaType, best.id)
        }
        return null
    }

    fun cachedEpisodeMeta(
        name: String?,
        episodeCount: Int,
        seasonHint: Int?,
        episodeNumbers: List<Int>?,
        altName: String? = null,
    ): List<TmdbEpisode>? {
        if (!isActive() || episodeCount <= 0) return null
        for (candidate in nameCandidates(name, altName)) {
            val key = episodesKey(candidate, episodeCount, seasonHint, episodeNumbers) ?: continue
            val raw = readCached(key) ?: continue
            return decodeEpisodesValue(raw)
        }
        return null
    }

    suspend fun resolveEpisodeMeta(
        name: String?,
        year: Int,
        episodeCount: Int,
        seasonHint: Int?,
        episodeNumbers: List<Int>?,
        altName: String? = null,
    ): List<TmdbEpisode>? {
        if (episodeCount <= 0) return null
        val candidates = nameCandidates(name, altName)
        var staleFallback: List<TmdbEpisode>? = null
        for (candidate in candidates) {
            val key = episodesKey(candidate, episodeCount, seasonHint, episodeNumbers) ?: continue
            val cachedRaw = readCached(key)
            if (cachedRaw != null) {
                decodeEpisodesValue(cachedRaw)?.let { return it }

                if (staleFallback == null) {
                    staleFallback = decodeEpisodesValue(cachedRaw, allowExpired = true)
                }
            }
            val resolved = resolveEpisodeMetaForName(candidate, year, episodeCount, seasonHint, episodeNumbers)
            if (resolved != null) return resolved
        }
        if (staleFallback != null) return staleFallback
        AppLog.i("echo-tmdb episodes names=${candidates.joinToString("|")} count=$episodeCount")
        return null
    }

    private suspend fun resolveEpisodeMetaForName(
        name: String,
        year: Int,
        episodeCount: Int,
        seasonHint: Int?,
        episodeNumbers: List<Int>?,
    ): List<TmdbEpisode>? {
        val key = episodesKey(name, episodeCount, seasonHint, episodeNumbers) ?: return null
        val query = TmdbApi.searchQuery(name)
        val hits = ensureHits(name) ?: return null
        val best = pickBestWithAlias(hits, name, year)
        if (best == null) {
            AppLog.i("echo-tmdb episodes skip q=$query reason=nomatch count=$episodeCount")
            return null
        }
        if (best.mediaType != TmdbApi.MEDIA_TV) {
            AppLog.i("echo-tmdb episodes movie=${best.id} count=$episodeCount thumbs=off")
            writeCached(key, encodeEpisodesValue(emptyList(), System.currentTimeMillis()))
            return emptyList()
        }
        val detail = ensureDetail(best.mediaType, best.id)
        if (detail == null) {
            AppLog.i("echo-tmdb episodes skip q=$query reason=detail count=$episodeCount")
            return null
        }
        val byNumber = episodeNumbers?.let {
            TmdbApi.mapEpisodesByNumber(detail.seasons, episodeCount, seasonHint, it)
        }
        val refs = byNumber ?: TmdbApi.mapEpisodes(detail.seasons, episodeCount, seasonHint)
        if (refs == null) {
            AppLog.i(
                "echo-tmdb episodes skip q=$query reason=map count=$episodeCount hint=$seasonHint " +
                    "seasons=${detail.seasons.joinToString("|") { it.seasonNumber.toString() + ":" + it.episodeCount }}",
            )
            return null
        }
        val seasonCache = HashMap<Int, List<TmdbEpisode>>()
        val episodes = ArrayList<TmdbEpisode>(episodeCount)
        for (ref in refs) {
            val seasonEpisodes = seasonCache.getOrPut(ref.seasonNumber) {
                ensureSeason(best.id, ref.seasonNumber)
            }
            episodes.add(seasonEpisodes.getOrNull(ref.episodeNumber - 1) ?: TmdbEpisode("", ""))
        }
        val fold = TmdbApi.foldSegmentsPerEpisode(detail.seasons, episodeCount, seasonHint)
        AppLog.i("echo-tmdb episodes tv=${best.id} count=$episodeCount hint=$seasonHint fold=$fold byNumber=${byNumber != null}")
        writeCached(key, encodeEpisodesValue(episodes, System.currentTimeMillis()))
        return episodes
    }

    internal fun encodeHitsValue(hits: List<TmdbSearchHit>, now: Long): String =
        if (hits.isEmpty()) NEGATIVE_MARK + (now + NEGATIVE_TTL_MS) else gson.toJson(hits, hitsType)

    internal fun decodeHitsValue(raw: String, now: Long): List<TmdbSearchHit>? {
        if (raw.startsWith(NEGATIVE_MARK)) {
            val expireAt = raw.substring(1).toLongOrNull() ?: return null
            return if (expireAt > now) emptyList() else null
        }
        return try {
            gson.fromJson<List<TmdbSearchHit>>(raw, hitsType).orEmpty()
        } catch (e: Exception) {
            AppLog.e("TmdbPoster", e)
            null
        }
    }

    internal fun decodeImagesValue(raw: String, now: Long): List<String>? {
        if (!raw.startsWith(NEGATIVE_MARK)) return splitPaths(raw)
        val expireAt = raw.substring(1).toLongOrNull() ?: return null
        return if (expireAt > now) emptyList() else null
    }

    internal fun bestHit(
        hits: List<TmdbSearchHit>,
        name: String?,
        year: Int,
    ): TmdbSearchHit? {
        val tvOnly = TmdbApi.parseSeasonHint(name) != null
        TmdbApi.pickBest(hits, name, year, tvOnly)?.let { return it }
        val variant = TmdbApi.qualityTagVariant(name)
        if (variant.isEmpty()) return null
        return TmdbApi.pickBest(hits, variant, year, tvOnly)
    }

    private suspend fun pickBestWithAlias(
        hits: List<TmdbSearchHit>,
        name: String?,
        year: Int,
    ): TmdbSearchHit? {
        bestHit(hits, name, year)?.let { return it }
        cachedAliasHit(name)?.let { return it }
        return findHitByAlias(hits, name)
    }

    private fun cachedAliasHit(name: String?): TmdbSearchHit? {
        val key = aliasHitKey(name) ?: return null
        val raw = readCached(key) ?: return null
        val hit = decodeAliasHitValue(raw) ?: return null
        if (TmdbApi.parseSeasonHint(name) != null && hit.mediaType != TmdbApi.MEDIA_TV) return null
        return hit
    }

    private suspend fun findHitByAlias(
        hits: List<TmdbSearchHit>,
        name: String?,
    ): TmdbSearchHit? {
        val target = TmdbApi.normalizeForMatch(name)
        if (target.isEmpty()) return null
        val tvOnly = TmdbApi.parseSeasonHint(name) != null
        val candidates = hits.filter { it.posterPath.isNotEmpty() && (!tvOnly || it.mediaType == TmdbApi.MEDIA_TV) }
        for (hit in candidates.take(MAX_ALIAS_CANDIDATES)) {
            val titles = ensureAlternativeTitles(hit.mediaType, hit.id) ?: continue
            if (titles.any { TmdbApi.normalizeForMatch(it) == target }) {
                AppLog.i("echo-tmdb alias hit id=${hit.id} media=${hit.mediaType} title=${hit.title}")
                writeAliasHit(name, hit)
                return hit
            }
        }
        return null
    }

    private fun writeAliasHit(name: String?, hit: TmdbSearchHit) {
        val key = aliasHitKey(name) ?: return
        writeCached(key, gson.toJson(hit, aliasHitType))
    }

    private suspend fun ensureAlternativeTitles(mediaType: String, id: Int): List<String>? {
        val key = altsKey(mediaType, id)
        val cachedRaw = readCached(key)
        if (cachedRaw != null) return decodeTitlesValue(cachedRaw)
        if (!isActive() || onBackoff()) return null
        val raw = requestShared(key) { fetchAlternativeTitles(mediaType, id) } ?: return null
        writeCached(key, raw)
        return decodeTitlesValue(raw)
    }

    private fun aliasHitKey(name: String?): String? {
        val normalized = TmdbApi.normalizeForMatch(name)
        if (normalized.isEmpty()) return null
        return ALIAS_HIT_CACHE_PREFIX + MD5.encode(normalized)
    }

    private fun altsKey(mediaType: String, id: Int): String = ALTS_CACHE_PREFIX + mediaType + "_" + id

    private fun episodesKey(
        name: String?,
        episodeCount: Int,
        seasonHint: Int?,
        episodeNumbers: List<Int>?,
    ): String? {
        val normalized = TmdbApi.normalizeForMatch(name)
        if (normalized.isEmpty()) return null
        val numbers = episodeNumbers?.joinToString(",").orEmpty()
        return EPISODES_CACHE_PREFIX + MD5.encode(
            normalized + "|" + episodeCount + "|" + (seasonHint ?: 0) + "|" + numbers,
        )
    }

    private fun seasonKey(tvId: Int, seasonNumber: Int): String = SEASON_CACHE_PREFIX + tvId + "_" + seasonNumber

    internal fun decodeAliasHitValue(raw: String): TmdbSearchHit? = try {
        gson.fromJson(raw, aliasHitType)
    } catch (e: Exception) {
        AppLog.e("TmdbPoster", e)
        null
    }

    internal fun decodeTitlesValue(raw: String): List<String>? = try {
        gson.fromJson<List<String>>(raw, titlesType).orEmpty()
    } catch (e: Exception) {
        AppLog.e("TmdbPoster", e)
        null
    }

    private fun cachedHits(name: String?): List<TmdbSearchHit>? {
        val key = hitsKey(name) ?: return emptyList()
        val raw = readCached(key) ?: return null
        return decodeHitsValue(raw, System.currentTimeMillis())
    }

    private suspend fun ensureHits(name: String?, requireGenres: Boolean = false): List<TmdbSearchHit>? {
        val key = hitsKey(name) ?: return emptyList()
        val cached = cachedHits(name)
        // Older positive results have no genre metadata. Refresh them when home artwork needs to distinguish adaptations.
        if (cached != null && (!requireGenres || cached.none { it.animation == null })) return cached
        if (!isActive() || onBackoff()) return null
        val raw = requestShared(key) { fetchHits(name.orEmpty()) } ?: return null
        writeCached(key, raw)
        return decodeFreshHits(raw)
    }

    private fun cachedImagesById(mediaType: String, id: Int): List<String>? {
        val raw = readCached(imagesKey(mediaType, id)) ?: return null
        return decodeImagesValue(raw, System.currentTimeMillis())
    }

    private fun cachedStillsById(mediaType: String, id: Int): List<String>? {
        val raw = readCached(stillsKey(mediaType, id)) ?: return null
        return decodeImagesValue(raw, System.currentTimeMillis())
    }

    private fun cachedLogosById(mediaType: String, id: Int): List<String>? {
        val raw = readCached(logosKey(mediaType, id)) ?: return null
        return decodeImagesValue(raw, System.currentTimeMillis())
    }

    private suspend fun ensureImages(mediaType: String, id: Int): List<String> {
        val key = imagesKey(mediaType, id)
        val cached = cachedImagesById(mediaType, id)
        if (cached != null) return cached
        if (!isActive() || onBackoff()) return emptyList()
        val raw = requestShared(key) { fetchImages(mediaType, id) } ?: return emptyList()
        writeCached(key, raw)
        return decodeFreshImages(raw)
    }

    private suspend fun ensureDetail(mediaType: String, id: Int): TmdbDetail? {
        val key = detailKey(mediaType, id)
        val cachedRaw = readCached(key)
        if (cachedRaw != null) decodeDetailValue(cachedRaw)?.let { return it }
        val stale = cachedRaw?.let { decodeDetailValue(it, allowExpired = true) }
        if (!isActive() || onBackoff()) return stale
        val raw = requestShared(key) { fetchDetail(mediaType, id) } ?: return stale
        writeCached(key, encodeDetailValue(raw, System.currentTimeMillis()))
        return decodeDetailValue(raw) ?: stale
    }

    private suspend fun ensureStills(mediaType: String, id: Int): List<String> {
        val key = stillsKey(mediaType, id)
        val cachedRaw = readCached(key)
        if (cachedRaw != null) return decodeImagesValue(cachedRaw, System.currentTimeMillis()).orEmpty()
        if (!isActive() || onBackoff()) return emptyList()
        val raw = requestShared(key) { fetchStills(mediaType, id) } ?: return emptyList()
        writeCached(key, raw)
        return decodeFreshImages(raw)
    }

    private suspend fun ensureLogos(mediaType: String, id: Int): List<String> {
        val key = logosKey(mediaType, id)
        val cached = cachedLogosById(mediaType, id)
        if (cached != null) return cached
        if (!isActive() || onBackoff()) return emptyList()
        val raw = requestShared(key) { fetchLogos(mediaType, id) } ?: return emptyList()
        writeCached(key, raw)
        return decodeFreshImages(raw)
    }

    private suspend fun ensureSeason(tvId: Int, seasonNumber: Int): List<TmdbEpisode> {
        val key = seasonKey(tvId, seasonNumber)
        val cachedRaw = readCached(key)
        if (cachedRaw != null) decodeEpisodesValue(cachedRaw)?.let { return it }
        val stale = cachedRaw?.let { decodeEpisodesValue(it, allowExpired = true) }
        if (!isActive() || onBackoff()) return stale.orEmpty()
        val raw = requestShared(key) { fetchSeason(tvId, seasonNumber) } ?: return stale.orEmpty()
        writeCached(key, raw)
        return decodeEpisodesValue(raw) ?: stale.orEmpty()
    }

    internal fun encodeDetailValue(rawJson: String, now: Long): String =
        EXPIRY_PREFIX + (now + DETAIL_TTL_MS) + ":" + rawJson

    internal fun decodeDetailValue(
        raw: String,
        now: Long = System.currentTimeMillis(),
        allowExpired: Boolean = false,
    ): TmdbDetail? {
        val body = unwrapExpiry(raw, now, allowExpired) ?: return null
        return try {
            gson.fromJson(body, detailType)
        } catch (e: Exception) {
            AppLog.e("TmdbPoster", e)
            null
        }
    }

    internal fun encodeEpisodesValue(episodes: List<TmdbEpisode>, now: Long): String {
        val json = gson.toJson(episodes, episodeListType)
        val complete = episodes.isNotEmpty() &&
            episodes.all { it.name.isNotBlank() && it.stillPath.isNotBlank() }
        return if (complete) json else EXPIRY_PREFIX + (now + INCOMPLETE_TTL_MS) + ":" + json
    }

    internal fun decodeEpisodesValue(
        raw: String,
        now: Long = System.currentTimeMillis(),
        allowExpired: Boolean = false,
    ): List<TmdbEpisode>? {
        val body = unwrapExpiry(raw, now, allowExpired) ?: return null
        return try {

            gson.fromJson<List<TmdbEpisode>>(body, episodeListType).orEmpty().map {
                TmdbEpisode(it.name.orEmpty(), it.stillPath.orEmpty(), it.overview.orEmpty())
            }
        } catch (e: Exception) {
            AppLog.e("TmdbPoster", e)
            null
        }
    }

    private fun unwrapExpiry(raw: String, now: Long, allowExpired: Boolean): String? {
        if (!raw.startsWith(EXPIRY_PREFIX)) return raw
        val rest = raw.substring(EXPIRY_PREFIX.length)
        val separator = rest.indexOf(':')
        if (separator <= 0) return null
        val expireAt = rest.substring(0, separator).toLongOrNull() ?: return null
        if (expireAt <= now && !allowExpired) return null
        return rest.substring(separator + 1)
    }

    internal fun decodePersonValue(raw: String): TmdbPerson? = try {
        gson.fromJson(raw, personType)
    } catch (e: Exception) {
        AppLog.e("TmdbPoster", e)
        null
    }

    private fun detailKey(mediaType: String, id: Int): String = DETAIL_CACHE_PREFIX + mediaType + "_" + id

    private fun personKey(id: Int): String = PERSON_CACHE_PREFIX + id

    private fun hitsKey(name: String?): String? {
        val normalized = TmdbApi.normalizeForMatch(name)
        if (normalized.isEmpty()) return null
        return HITS_CACHE_PREFIX + MD5.encode(normalized)
    }

    private fun imagesKey(mediaType: String, id: Int): String = IMAGES_CACHE_PREFIX + mediaType + "_" + id

    private fun stillsKey(mediaType: String, id: Int): String = STILLS_CACHE_PREFIX + mediaType + "_" + id

    private fun logosKey(mediaType: String, id: Int): String = LOGOS_CACHE_PREFIX + mediaType + "_" + id

    private fun decodeFreshHits(raw: String): List<TmdbSearchHit> =
        decodeHitsValue(raw, System.currentTimeMillis()).orEmpty()

    private fun decodeFreshImages(raw: String): List<String> =
        if (raw.startsWith(NEGATIVE_MARK)) emptyList() else splitPaths(raw)

    private fun splitPaths(raw: String): List<String> =
        if (raw.isEmpty()) emptyList() else raw.split(LIST_SEPARATOR).filter { it.isNotEmpty() }

    private fun readCached(key: String): String? {
        synchronized(memory) { memory[key] }?.let { return it }
        val raw = kvGetString(key) ?: return null
        synchronized(memory) { memory[key] = raw }
        return raw
    }

    private fun writeCached(key: String, value: String) {
        synchronized(memory) { memory[key] = value }
        kvPutString(key, value)
    }

    private suspend fun requestShared(key: String, fetch: suspend () -> String?): String? {
        val deferred = synchronized(inflight) {
            inflight.getOrPut(key) { scope.async { fetch() } }
        }
        return try {
            deferred.await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.e("TmdbPoster", e)
            null
        } finally {
            synchronized(inflight) { if (inflight[key] === deferred) inflight.remove(key) }
        }
    }

    private suspend fun fetchHits(name: String): String? = semaphore.withPermit {
        val query = TmdbApi.searchQuery(name)
        try {
            var hits = clientFactory().search(readApiKey(), readApiBase(), query)
            AppLog.i("echo-tmdb search q=$query hits=${hits.size} top=${describeHits(hits)}")
            if (hits.isEmpty()) {
                val variant = TmdbApi.qualityTagVariant(name)
                if (variant.isNotEmpty() && variant != query) {
                    hits = clientFactory().search(readApiKey(), readApiBase(), variant)
                    AppLog.i("echo-tmdb search retry q=$variant hits=${hits.size} top=${describeHits(hits)}")
                }
            }
            encodeHitsValue(hits, System.currentTimeMillis())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.i("echo-tmdb fail q=$query code=${httpCodeOf(e)} msg=${e.message}")
            markBackoff(e)
            null
        }
    }

    private suspend fun fetchImages(mediaType: String, id: Int): String? = semaphore.withPermit {
        try {
            val paths = clientFactory().images(readApiKey(), readApiBase(), mediaType, id)
            AppLog.i("echo-tmdb images id=$id media=$mediaType count=${paths.size}")
            if (paths.isEmpty()) negativeValue() else paths.joinToString(LIST_SEPARATOR)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.i("echo-tmdb fail path=images id=$id code=${httpCodeOf(e)} msg=${e.message}")
            markBackoff(e)
            null
        }
    }

    private suspend fun fetchStills(mediaType: String, id: Int): String? = semaphore.withPermit {
        try {
            val paths = clientFactory().stills(readApiKey(), readApiBase(), mediaType, id)
            AppLog.i("echo-tmdb stills id=$id media=$mediaType count=${paths.size}")
            if (paths.isEmpty()) negativeValue() else paths.joinToString(LIST_SEPARATOR)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.i("echo-tmdb fail path=stills id=$id code=${httpCodeOf(e)} msg=${e.message}")
            markBackoff(e)
            null
        }
    }

    private suspend fun fetchLogos(mediaType: String, id: Int): String? = semaphore.withPermit {
        try {
            val paths = clientFactory().logos(readApiKey(), readApiBase(), mediaType, id)
            AppLog.i("echo-tmdb logos id=$id media=$mediaType count=${paths.size}")
            if (paths.isEmpty()) negativeValue() else paths.joinToString(LIST_SEPARATOR)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.i("echo-tmdb fail path=logos id=$id code=${httpCodeOf(e)} msg=${e.message}")
            markBackoff(e)
            null
        }
    }

    private suspend fun fetchDetail(mediaType: String, id: Int): String? = semaphore.withPermit {
        try {
            val detail = clientFactory().detail(readApiKey(), readApiBase(), mediaType, id)
                ?: return@withPermit null
            AppLog.i("echo-tmdb detail id=$id media=$mediaType cast=${detail.cast.size} genres=${detail.genres.size}")
            gson.toJson(detail, detailType)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.i("echo-tmdb fail path=detail id=$id code=${httpCodeOf(e)} msg=${e.message}")
            markBackoff(e)
            null
        }
    }

    private suspend fun fetchPerson(id: Int): String? = semaphore.withPermit {
        try {
            val person = clientFactory().person(readApiKey(), readApiBase(), id) ?: return@withPermit null
            AppLog.i("echo-tmdb person id=$id bio=${person.biography.length}")
            gson.toJson(person, personType)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.i("echo-tmdb fail path=person id=$id code=${httpCodeOf(e)} msg=${e.message}")
            markBackoff(e)
            null
        }
    }

    private suspend fun fetchAlternativeTitles(mediaType: String, id: Int): String? = semaphore.withPermit {
        try {
            val titles = clientFactory().alternativeTitles(readApiKey(), readApiBase(), mediaType, id)
            AppLog.i("echo-tmdb alts id=$id media=$mediaType count=${titles.size}")
            gson.toJson(titles, titlesType)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.i("echo-tmdb fail path=alts id=$id code=${httpCodeOf(e)} msg=${e.message}")
            markBackoff(e)
            null
        }
    }

    private suspend fun fetchSeason(tvId: Int, seasonNumber: Int): String? = semaphore.withPermit {
        try {
            val episodes = clientFactory().season(readApiKey(), readApiBase(), tvId, seasonNumber)
            AppLog.i("echo-tmdb season tv=$tvId s=$seasonNumber count=${episodes.size}")
            encodeEpisodesValue(episodes, System.currentTimeMillis())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.i("echo-tmdb fail path=season tv=$tvId s=$seasonNumber code=${httpCodeOf(e)} msg=${e.message}")
            markBackoff(e)
            null
        }
    }

    private fun describeHits(hits: List<TmdbSearchHit>): String =
        hits.take(3).joinToString("|") { it.title + "#" + it.year }

    private fun httpCodeOf(e: Exception): Int = (e as? HttpException)?.code ?: -1

    private fun negativeValue(): String = NEGATIVE_MARK + (System.currentTimeMillis() + NEGATIVE_TTL_MS)

    private fun markBackoff(e: Exception) {
        if (e is HttpException && e.code == TmdbApi.HTTP_TOO_MANY_REQUESTS) {
            backoffUntil = System.currentTimeMillis() + BACKOFF_MS
        }
        AppLog.e("TmdbPoster", e)
    }

    private fun onBackoff(): Boolean = System.currentTimeMillis() < backoffUntil

    private fun readApiKey(): String = TmdbImages.effectiveApiKey()

    private fun readApiBase(): String = try {
        KV.get(KVKeys.TMDB_API_BASE, "")
    } catch (e: Exception) {
        AppLog.e("TmdbPoster", e)
        ""
    }

    private fun kvGetString(key: String): String? {
        return try {
            val value: String? = KV.get(key)
            value
        } catch (e: Exception) {
            AppLog.e("TmdbPoster", e)
            null
        }
    }

    private fun kvPutString(key: String, value: String) {
        try {
            KV.put(key, value)
        } catch (e: Exception) {
            AppLog.e("TmdbPoster", e)
        }
    }
}
