package com.github.avbox.osc.player.danmu

import com.github.catvod.crawler.js.Trans
import com.github.avbox.osc.bean.DanmuSearchResult
import com.github.avbox.osc.util.ConfigDefaults
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import com.github.avbox.osc.bean.SourceBean
import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.player.danmu.DanmuCandidates.Episode
import com.github.avbox.osc.player.danmu.DanmuMatch.Request as MatchRequest
import com.github.avbox.osc.net.HttpClients
import com.github.avbox.osc.data.settings.DanmuSettingsStore
import com.github.avbox.osc.util.AppLog
import com.github.avbox.osc.util.RegexUtils

import org.json.JSONArray
import org.json.JSONObject

import java.io.IOException
import java.net.URLEncoder
import java.util.ArrayList
import java.util.concurrent.atomic.AtomicInteger

import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

import okhttp3.Call
import okhttp3.Callback
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

enum class DanmakuMessage {
    DIRECT_RESULT,
    SEARCH_API_EMPTY,
    URL_EMPTY,
    CONTENT_EMPTY,
    SEARCH_FAILED,
}

interface DanmakuEnv {

    fun enabled(): Boolean

    fun configApi(): String

    fun message(key: DanmakuMessage): String
}

private object DefaultDanmakuEnv : DanmakuEnv {

    override fun enabled(): Boolean = DanmuSettingsStore.current.open

    override fun configApi(): String = ""

    override fun message(key: DanmakuMessage): String = when (key) {
        DanmakuMessage.DIRECT_RESULT -> "Danmaku"
        DanmakuMessage.SEARCH_API_EMPTY -> "弹幕搜索接口为空"
        DanmakuMessage.URL_EMPTY -> "弹幕地址为空"
        DanmakuMessage.CONTENT_EMPTY -> "弹幕内容为空"
        DanmakuMessage.SEARCH_FAILED -> "弹幕搜索失败"
    }
}

class DanmakuApi {

    class DanmakuException(message: String) : Exception(message)

    companion object {

        @Volatile
        var env: DanmakuEnv = DefaultDanmakuEnv

        private fun str(key: DanmakuMessage): String = env.message(key)

        private fun isEmpty(text: CharSequence?): Boolean = text.isNullOrEmpty()

        private val TAG = DanmakuApi::class.java.simpleName
        private const val SEARCH_TIMEOUT_MS = 8_000L
        private val catalogCache = DanmuCatalogCache()
        private val searchSeq = AtomicInteger()
        private var automatic: Job? = null

        @JvmStatic
        fun canSearch(sourceBean: SourceBean?): Boolean {
            if (sourceBean != null && !sourceBean.isDanmakuEnabled()) return false
            return env.enabled() && hasSearchApi()
        }

        fun hasSearchApi(): Boolean = subscriptionApi() != null

        fun episodeIndex(label: String): String {
            val number = DanmuMatch.number(label)
            return if (number >= 0 && !DanmuMatch.isSpecial(label)) number.toString() else label
        }

        private fun subscriptionApi(): String? {
            val value = env.configApi().trim()
            if (value.isEmpty() || '\n' in value || '\r' in value) return null
            val api = ConfigDefaults.checkReplaceProxy(value)
            return when (api.toHttpUrlOrNull()?.host) {
                "127.0.0.1", "localhost", "::1" -> api
                else -> null
            }
        }

        @JvmStatic
        suspend fun search(name: String?, episode: String?): String? = search(MatchRequest(name, episode))

        fun suppliedBy(info: JSONObject): String {
            fun JSONObject.value() = optString("danmaku", "").trim().takeUnless { it == "null" }.orEmpty()
            return info.value().ifEmpty { info.optJSONObject("extra")?.value().orEmpty() }
        }

        suspend fun searchForPlayback(
            vod: VodInfo,
            episode: String?,
            supplied: String,
            allowSearch: Boolean,
            verify: suspend (String) -> String? = { it },
        ): String? {
            val raw = ConfigDefaults.checkReplaceProxy(supplied.trim())
            if (raw.startsWith("<") || raw.startsWith("http") || raw.startsWith("file")) return raw
            val request = MatchRequest(vod.name, episode, vod.year, vod.type, vod.sourceName + " " + vod.sourceKey.orEmpty())
            if (raw.isNotEmpty()) {
                val matched = withContext(Dispatchers.Default) {
                    try {
                        DanmuCandidates(request).url(raw)
                    } catch (e: org.json.JSONException) {
                        AppLog.i("echo-danmaku invalid source list: " + e.javaClass.simpleName)
                        null
                    }
                }
                if (matched != null) return ConfigDefaults.checkReplaceProxy(matched)
            }
            return if (allowSearch) search(request, verify = verify) else null
        }

        internal suspend fun search(
            request: MatchRequest,
            verify: suspend (String) -> String? = { it },
        ): String? {
            val api = subscriptionApi() ?: return null
            if (request.name.isBlank()) return null
            val seq = nextSearch()
            return withContext(Dispatchers.IO) {
                val job = coroutineContext.job
                bindAutomatic(seq, job)
                try {
                    withTimeoutOrNull(SEARCH_TIMEOUT_MS) {
                        val catalog = usesCatalog(api)
                        val raw = if (catalog) searchCatalog(api, request, seq) else searchRemote(api, request, seq)
                        ensureCurrent(seq)
                        val result = raw?.let { verify(ConfigDefaults.checkReplaceProxy(it)) }
                        ensureCurrent(seq)
                        if (catalog && result.isNullOrBlank()) catalogCache.invalidate(catalogKey(api, request))
                        result
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    ensureCurrent(seq)
                    AppLog.i("echo-danmaku subscription search failed: " + e.javaClass.simpleName)
                    null
                } finally {
                    releaseAutomatic(job)
                }
            }
        }

        @Synchronized
        private fun bindAutomatic(seq: Int, job: Job) {
            ensureCurrent(seq)
            automatic = job
        }

        @Synchronized
        private fun releaseAutomatic(job: Job) {
            if (automatic === job) automatic = null
        }

        @JvmStatic
        suspend fun searchList(name: String?, episode: String?): List<DanmuSearchResult> {
            val apiUrl = subscriptionApi() ?: throw DanmakuException(str(DanmakuMessage.SEARCH_API_EMPTY))
            val seq = nextSearch()
            return withContext(Dispatchers.IO) {
                try {
                    if (usesCatalog(apiUrl)) {
                        searchCatalogList(apiUrl, name, seq)
                    } else {
                        parseSearchList(requestText(newCall(apiUrl, name, episode), seq))
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (th: Throwable) {
                    ensureCurrent(seq)
                    throw DanmakuException(errorMessage(th))
                }
            }
        }

        @JvmStatic
        suspend fun loadSearchResult(result: DanmuSearchResult?): String {
            val seq = nextSearch()
            if (result == null || isEmpty(result.url)) throw DanmakuException(str(DanmakuMessage.URL_EMPTY))
            if (!result.isBuiltIn) return ConfigDefaults.checkReplaceProxy(result.url)
            return withContext(Dispatchers.IO) {
                val body = try {
                    requestText(DanmakuHttp.call(result.url, TAG), seq)
                } catch (e: CancellationException) {
                    throw e
                } catch (th: Throwable) {
                    ensureCurrent(seq)
                    throw DanmakuException(errorMessage(th))
                }
                val danmu = try {
                    commentJsonToXml(body)
                } catch (th: Throwable) {
                    ensureCurrent(seq)
                    throw DanmakuException(errorMessage(th))
                }
                if (isEmpty(danmu)) throw DanmakuException(str(DanmakuMessage.CONTENT_EMPTY))
                danmu
            }
        }

        private suspend fun searchRemote(apiUrl: String, request: MatchRequest, seq: Int): String? {
            val body = requestText(newCall(apiUrl, request.name, request.episode), seq).trim()
            if (body.startsWith("<") || body.startsWith("proxy://")) return body
            return DanmuCandidates(request).url(body)
        }

        @JvmStatic
        fun cancel() {
            nextSearch()
        }

        private suspend fun searchCatalogList(apiUrl: String, name: String?, seq: Int): List<DanmuSearchResult> {
            val baseUrl = normalizeBaseUrl(apiUrl)
            val searchUrl = baseUrl + "/api/v2/search/episodes?anime=" + encode(Trans.t2s(name ?: ""))
            val body = requestText(DanmakuHttp.call(searchUrl, TAG), seq)
            return parseCatalogSearchList(body, baseUrl)
        }

        private fun catalogKey(api: String, request: MatchRequest) = normalizeBaseUrl(api) + "|" + request.showKey

        private suspend fun searchCatalog(apiUrl: String, request: MatchRequest, seq: Int): String? {
            val baseUrl = normalizeBaseUrl(apiUrl)
            val key = catalogKey(apiUrl, request)
            val whole = baseUrl + "/api/v2/search/episodes?anime=" + encode(request.searchTitle)
            val candidates = DanmuCandidates(request)
            val cached = catalogCache.catalog(key)
            if (cached != null) {
                val matches = candidates.episodes(cached.body, cached.animeId)
                if (matches.size > 1) return null
                matches.singleOrNull()?.let { return loadCatalogComment(baseUrl, it, seq) }
            }
            val queries = buildList {
                if (request.number > 0 && !DanmuMatch.isSpecial(request.episode)) add(whole + "&episode=" + request.number)
                add(whole)
            }
            for (query in queries) {
                val body = requestText(DanmakuHttp.call(query, TAG), seq)
                val matches = try {
                    candidates.episodes(body)
                } catch (e: org.json.JSONException) {
                    AppLog.i("echo-danmaku invalid episode list")
                    continue
                }
                if (matches.size > 1) return null
                matches.singleOrNull()?.let {
                    val comment = loadCatalogComment(baseUrl, it, seq) ?: return null
                    ensureCurrent(seq)
                    if (query == whole || candidates.hasCatalog(body)) catalogCache.store(key, body)
                    return comment
                }
            }
            val searchUrl = baseUrl + "/api/v2/search/anime?keyword=" + encode(request.baseTitle)
            val animeId = candidates.animeId(requestText(DanmakuHttp.call(searchUrl, TAG), seq)) ?: return null
            val body = requestText(DanmakuHttp.call(baseUrl + "/api/v2/bangumi/" + animeId, TAG), seq)
            val match = candidates.episodes(body, animeId).singleOrNull() ?: return null
            val comment = loadCatalogComment(baseUrl, match, seq) ?: return null
            ensureCurrent(seq)
            catalogCache.store(key, body, animeId)
            return comment
        }

        private suspend fun loadCatalogComment(baseUrl: String, episode: Episode, seq: Int): String? {
            val url = baseUrl + "/api/v2/comment/" + episode.id + "?format=json"
            val text = requestText(DanmakuHttp.call(url, TAG), seq)
            return commentJsonToXml(text).ifEmpty { null }
        }

        @Synchronized
        private fun nextSearch(): Int {
            val seq = searchSeq.incrementAndGet()
            automatic?.cancel()
            automatic = null
            DanmakuHttp.cancel(TAG)
            return seq
        }

        private fun ensureCurrent(seq: Int) {
            if (seq != searchSeq.get()) throw CancellationException("danmaku search superseded")
        }

        private suspend fun requestText(call: Call, seq: Int): String {
            ensureCurrent(seq)
            val text = suspendCancellableCoroutine<String> { cont ->
                cont.invokeOnCancellation { call.cancel() }
                call.enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        cont.resumeWithException(e)
                    }

                    override fun onResponse(call: Call, response: Response) {
                        try {
                            val body = response.use {
                                if (!cont.isActive) return
                                if (!it.isSuccessful) throw IOException("HTTP " + it.code)
                                it.body.string()
                            }
                            cont.resume(body)
                        } catch (e: Exception) {
                            cont.resumeWithException(e)
                        }
                    }
                })
            }
            ensureCurrent(seq)
            return text
        }

        private fun newCall(apiUrl: String, name: String?, episode: String?): Call {
            val title = Trans.t2s(name ?: "").orEmpty()
            val label = Trans.t2s(episode ?: "").orEmpty()
            if (hasPlaceholder(apiUrl)) {
                return DanmakuHttp.call(fillPlaceholders(apiUrl, title, label), TAG)
            }
            val url = requireNotNull(apiUrl.toHttpUrlOrNull())
            if (url.encodedPath.trimEnd('/').endsWith("/danmaku")) {
                return DanmakuHttp.formCall(apiUrl, mapOf("name" to title, "episode" to label), TAG)
            }
            val query = url.newBuilder()
            val proxy = url.queryParameter("do") == "danmu" && url.encodedPath in setOf("/", "/proxy")
            val titleKey = if (proxy) "vodName" else "name"
            val episodeKey = if (proxy) "vodIndex" else "episode"
            if (url.queryParameter(titleKey).isNullOrBlank()) query.setQueryParameter(titleKey, title)
            if (url.queryParameter(episodeKey).isNullOrBlank()) query.setQueryParameter(episodeKey, label)
            return DanmakuHttp.call(query.build().toString(), TAG)
        }

        @JvmStatic
        fun fillPlaceholders(apiUrl: String, name: String, episode: String): String {
            return apiUrl.replace("{name}", encodePlaceholder(name)).replace("{episode}", encodePlaceholder(episode))
        }

        private fun encodePlaceholder(text: String): String {
            return encode(text).replace("+", "%20")
        }

        private fun usesCatalog(apiUrl: String): Boolean {
            if (hasPlaceholder(apiUrl)) return false
            val url = apiUrl.toHttpUrlOrNull() ?: return false
            val path = url.encodedPath.trimEnd('/')
            return url.query == null && !path.endsWith("/danmaku") && !path.endsWith("/proxy")
        }

        private fun hasPlaceholder(apiUrl: String?): Boolean {
            val text = apiUrl ?: return false
            return text.contains("{name}") || text.contains("{episode}")
        }

        private fun normalizeBaseUrl(apiUrl: String): String = apiUrl.trimEnd('/')

        private fun encode(text: String?): String {
            try {
                return URLEncoder.encode(text ?: "", "UTF-8")
            } catch (th: Throwable) {
                return text ?: ""
            }
        }

        private fun commentJsonToXml(body: String): String {
            val obj = JSONObject(body)
            var comments = obj.optJSONArray("comments")
            if (comments == null) comments = obj.optJSONArray("data")
            if (comments == null || comments.length() <= 0) return ""
            val builder = StringBuilder()
            builder.append("<i>")
            for (i in 0 until comments.length()) {
                val item = comments.optJSONObject(i) ?: continue
                val param = item.optString("p", "")
                var text = item.optString("m", "")
                if (isEmpty(text)) text = item.optString("text", "")
                if (isEmpty(param) || isEmpty(text)) continue
                builder.append("<d p=\"").append(escapeXml(normalizeDanmakuParam(param))).append("\">")
                        .append(escapeXml(text)).append("</d>")
            }
            builder.append("</i>")
            val xml = builder.toString()
            AppLog.i("echo-danmaku catalog xml length: " + xml.length)
            return xml
        }

        private fun normalizeDanmakuParam(param: String): String {
            val values = RegexUtils.getPattern(",").split(param)
            if (values.size < 4) return param
            val time = values[0]
            val type = values[1]
            var size = values[2]
            var color = values[3]
            if (isColorValue(size)) {
                color = size
                size = "25"
            } else if (!isColorValue(color)) {
                color = "16777215"
            }
            return time + "," + type + "," + size + "," + normalizeColor(color)
        }

        private fun isColorValue(value: String?): Boolean {
            try {
                if (value.isNullOrEmpty()) return false
                val text = value.trim { it <= ' ' }
                if (text.startsWith("#")) return true
                if (text.startsWith("0x") || text.startsWith("0X")) return true
                val color = text.toLong()
                return color >= 0 && color <= 0x00ffffffL
            } catch (th: Throwable) {
                return false
            }
        }

        private fun normalizeColor(color: String?): String {
            if (color.isNullOrEmpty()) return "16777215"
            val text = color.trim { it <= ' ' }
            try {
                if (text.startsWith("#")) return text.substring(1).toLong(16).toString()
                if (text.startsWith("0x") || text.startsWith("0X")) return text.substring(2).toLong(16).toString()
            } catch (ignored: Throwable) {
                AppLog.d("DanmakuApi", "color '" + text + "' parse failed, keep raw")
            }
            return text
        }

        private fun firstString(obj: JSONObject, vararg keys: String): String {
            for (key in keys) {
                val value = obj.optString(key, "")
                if (!isEmpty(value)) return value
            }
            return ""
        }

        private fun parseSearchList(body: String?): List<DanmuSearchResult> {
            val results: MutableList<DanmuSearchResult> = ArrayList()
            if (body.isNullOrEmpty()) return results
            val text = body.trim { it <= ' ' }
            if (text.startsWith("<i>") || text.contains("<d p=") || text.startsWith("http") || text.startsWith("proxy://") || text.startsWith("file")) {
                return listOf(DanmuSearchResult(str(DanmakuMessage.DIRECT_RESULT), text, false))
            }
            if (text.startsWith("[")) {
                appendSearchResults(results, JSONArray(text))
                return results
            }
            if (!text.startsWith("{")) return results
            val obj = JSONObject(text)
            var items = obj.optJSONArray("data")
            if (items == null) items = obj.optJSONArray("list")
            if (items == null) items = obj.optJSONArray("results")
            if (items != null) {
                appendSearchResults(results, items)
                return results
            }
            val url = obj.optString("url", "").trim { it <= ' ' }
            if (!isEmpty(url)) {
                results.add(DanmuSearchResult(firstString(obj, "name", "title"), url, false))
            }
            return results
        }

        private fun appendSearchResults(results: MutableList<DanmuSearchResult>, items: JSONArray) {
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val url = item.optString("url", "").trim { it <= ' ' }
                if (isEmpty(url)) continue
                val name = firstString(item, "name", "title", "episode", "vod_name")
                results.add(DanmuSearchResult(name, url, false))
            }
        }

        private fun parseCatalogSearchList(body: String, baseUrl: String): List<DanmuSearchResult> {
            val results: MutableList<DanmuSearchResult> = ArrayList()
            val obj = JSONObject(body)
            appendCatalogResults(results, baseUrl, obj, "")
            val bangumi = obj.optJSONObject("bangumi")
            if (bangumi != null) appendCatalogResults(results, baseUrl, bangumi, firstString(bangumi, "animeTitle", "title", "name"))
            appendCatalogAnimeResults(results, baseUrl, obj.optJSONArray("animes"))
            appendCatalogAnimeResults(results, baseUrl, obj.optJSONArray("anime"))
            appendCatalogAnimeResults(results, baseUrl, obj.optJSONArray("data"))
            return results
        }

        private fun appendCatalogAnimeResults(results: MutableList<DanmuSearchResult>, baseUrl: String, animes: JSONArray?) {
            if (animes == null) return
            for (i in 0 until animes.length()) {
                val anime = animes.optJSONObject(i) ?: continue
                appendCatalogResults(results, baseUrl, anime, firstString(anime, "animeTitle", "title", "name"))
                val bangumi = anime.optJSONObject("bangumi")
                if (bangumi != null) {
                    appendCatalogResults(results, baseUrl, bangumi, firstString(anime, "animeTitle", "title", "name"))
                }
            }
        }

        private fun appendCatalogResults(results: MutableList<DanmuSearchResult>, baseUrl: String, obj: JSONObject, animeName: String) {
            val episodes = obj.optJSONArray("episodes") ?: return
            for (i in 0 until episodes.length()) {
                val episode = episodes.optJSONObject(i) ?: continue
                val id = firstString(episode, "episodeId", "id")
                if (isEmpty(id)) continue
                val episodeName = firstString(episode, "episodeTitle", "title", "name")
                var name = if (isEmpty(animeName)) episodeName else animeName + " " + episodeName
                if (isEmpty(name)) name = id
                val url = baseUrl + "/api/v2/comment/" + id + "?format=json"
                results.add(DanmuSearchResult(name, url, true))
            }
        }

        private fun errorMessage(th: Throwable?): String {
            val message = if (th == null) "" else th.message
            return if (isEmpty(message)) str(DanmakuMessage.SEARCH_FAILED) else message ?: ""
        }

        private fun escapeXml(text: String?): String {
            if (text.isNullOrEmpty()) return ""
            return text.replace("&", "&amp;")
                    .replace("\"", "&quot;")
                    .replace("'", "&apos;")
                    .replace(">", "&gt;")
                    .replace("<", "&lt;")
        }
    }
}

private object DanmakuHttp {

    private fun client() = HttpClients.defaultClient ?: OkHttpClient.Builder().build()

    fun call(url: String, tag: String): Call = client().newCall(Request.Builder().url(url).tag(tag).build())

    fun formCall(url: String, params: Map<String, String>, tag: String): Call {
        val body = FormBody.Builder().apply {
            for ((key, value) in params) add(key, value)
        }.build()
        return client().newCall(Request.Builder().url(url).post(body).tag(tag).build())
    }

    fun cancel(tag: String) {
        val dispatcher = HttpClients.defaultClient?.dispatcher ?: return
        for (call in dispatcher.queuedCalls()) if (tag == call.request().tag()) call.cancel()
        for (call in dispatcher.runningCalls()) if (tag == call.request().tag()) call.cancel()
    }
}
