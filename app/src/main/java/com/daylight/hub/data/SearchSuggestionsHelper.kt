package com.daylight.hub.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.Charset
import java.util.concurrent.ConcurrentHashMap

// Fast, lightweight OpenSearch autocomplete fetcher for the Discover search bar.
// Uses HTTPS JSON calls with HTTP keep-alive connection pooling, pre-warming,
// in-memory LRU caching, and engine fallbacks — NO WebView or browser engine.
object SearchSuggestionsHelper {

    private const val MAX_SUGGESTIONS = 6
    private const val MAX_BYTES = 128 * 1024
    private const val MAX_CACHE_ENTRIES = 64
    private const val CACHE_TTL_MS = 5 * 60 * 1000L
    private const val WARMUP_COOLDOWN_MS = 30_000L
    private const val CONNECT_TIMEOUT_MS = 2000
    private const val READ_TIMEOUT_MS = 2000
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private data class CacheEntry(val items: List<String>, val timestampMs: Long)

    private val cacheLock = Any()
    private val cache = object : LinkedHashMap<String, CacheEntry>(MAX_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CacheEntry>?): Boolean =
            size > MAX_CACHE_ENTRIES
    }
    private val lastWarmupByHost = ConcurrentHashMap<String, Long>()

    private fun cacheKey(query: String, engine: SearchEngine): String =
        "${engine.name}:${query.trim().lowercase()}"

    fun getCached(query: String, engine: SearchEngine): List<String>? {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val key = cacheKey(trimmed, engine)
        val now = System.currentTimeMillis()
        synchronized(cacheLock) {
            val entry = cache[key] ?: return null
            if (now - entry.timestampMs > CACHE_TTL_MS) {
                cache.remove(key)
                return null
            }
            return entry.items
        }
    }

    private fun putCached(query: String, engine: SearchEngine, items: List<String>) {
        if (items.isEmpty()) return
        val key = cacheKey(query, engine)
        val entry = CacheEntry(items, System.currentTimeMillis())
        synchronized(cacheLock) {
            cache[key] = entry
        }
    }

    /**
     * Pre-warms DNS + TCP + TLS for the selected engine's suggestion host
     * when the user taps the search bar, so the first keystroke responds quickly.
     */
    suspend fun warmUp(engine: SearchEngine) = withContext(Dispatchers.IO) {
        val warmUrl = when (engine) {
            SearchEngine.GOOGLE -> "https://suggestqueries.google.com/complete/search?client=firefox&ie=utf-8&oe=utf-8&q="
            SearchEngine.BING -> "https://api.bing.com/qsonhs.aspx?type=json&q="
            SearchEngine.DUCKDUCKGO, SearchEngine.BRAVE -> "https://duckduckgo.com/ac/?q=&type=list"
        }
        val host = runCatching { URL(warmUrl).host }.getOrNull() ?: return@withContext
        val now = System.currentTimeMillis()
        val prev = lastWarmupByHost[host] ?: 0L
        if (now - prev < WARMUP_COOLDOWN_MS) return@withContext
        lastWarmupByHost[host] = now

        runCatching {
            val conn = (URL(warmUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "HEAD"
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "*/*")
                setRequestProperty("Connection", "keep-alive")
            }
            // Read response code and close stream WITHOUT calling disconnect() so pool keeps TLS alive.
            conn.responseCode
            runCatching { conn.inputStream?.close() }
            runCatching { conn.errorStream?.close() }
        }
    }

    suspend fun fetchSuggestions(query: String, engine: SearchEngine): List<String> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@withContext emptyList()

            getCached(trimmed, engine)?.let { return@withContext it }

            val encoded = runCatching { URLEncoder.encode(trimmed, "UTF-8") }.getOrElse {
                return@withContext emptyList()
            }

            // Ordered primary + fallback endpoints for each search engine.
            // Bing's osjson.aspx can return HTTP 204 for some markets/UAs; qsonhs.aspx is reliable.
            // Brave's public suggest endpoint can return HTTP 429; fall back to privacy-friendly DuckDuckGo.
            val endpoints = when (engine) {
                SearchEngine.GOOGLE -> listOf(
                    "https://suggestqueries.google.com/complete/search?client=firefox&ie=utf-8&oe=utf-8&q=$encoded",
                    "https://suggestqueries.google.com/complete/search?client=chrome&ie=utf-8&oe=utf-8&q=$encoded"
                )
                SearchEngine.BING -> listOf(
                    "https://api.bing.com/qsonhs.aspx?type=json&q=$encoded",
                    "https://api.bing.com/osjson.aspx?query=$encoded"
                )
                SearchEngine.DUCKDUCKGO -> listOf(
                    "https://duckduckgo.com/ac/?q=$encoded&type=list",
                    "https://duckduckgo.com/ac/?q=$encoded"
                )
                SearchEngine.BRAVE -> listOf(
                    "https://search.brave.com/api/suggest?q=$encoded",
                    "https://duckduckgo.com/ac/?q=$encoded&type=list"
                )
            }

            for (endpoint in endpoints) {
                val body = fetchBody(endpoint) ?: continue
                val parsed = parseSuggestions(body, trimmed)
                if (parsed.isNotEmpty()) {
                    putCached(trimmed, engine, parsed)
                    return@withContext parsed
                }
            }
            emptyList()
        }

    private fun fetchBody(rawUrl: String): String? = runCatching {
        val url = URL(rawUrl)
        if (url.protocol != "https") return null
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            requestMethod = "GET"
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "*/*")
            setRequestProperty("Connection", "keep-alive")
        }
        val code = conn.responseCode
        if (code !in 200..299 || code == HttpURLConnection.HTTP_NO_CONTENT) {
            runCatching {
                conn.errorStream?.use { err ->
                    val skipBuf = ByteArray(4096)
                    err.read(skipBuf)
                }
            }
            conn.disconnect()
            return null
        }
        val charset = extractCharset(conn.contentType)
        // Closing inputStream WITHOUT calling conn.disconnect() returns the socket to the HTTP keep-alive pool.
        conn.inputStream.use { input ->
            val buffer = ByteArrayOutputStream(2048)
            val chunk = ByteArray(4096)
            var total = 0
            while (true) {
                val read = input.read(chunk)
                if (read == -1) break
                total += read
                if (total > MAX_BYTES) {
                    conn.disconnect()
                    return null
                }
                buffer.write(chunk, 0, read)
            }
            buffer.toString(charset.name())
        }
    }.getOrNull()

    private fun extractCharset(contentType: String?): Charset {
        if (contentType.isNullOrBlank()) return Charsets.UTF_8
        val marker = contentType.split(';').firstOrNull {
            it.trim().startsWith("charset=", ignoreCase = true)
        } ?: return Charsets.UTF_8
        val name = marker.substringAfter('=').trim().trim('"', '\'')
        return runCatching { Charset.forName(name) }.getOrDefault(Charsets.UTF_8)
    }

    private fun parseSuggestions(raw: String, originalQuery: String): List<String> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        val lowerOriginal = originalQuery.lowercase()
        val seen = HashSet<String>(MAX_SUGGESTIONS + 2).apply { add(lowerOriginal) }
        val results = ArrayList<String>(MAX_SUGGESTIONS)

        fun addCandidate(value: String?) {
            if (results.size >= MAX_SUGGESTIONS) return
            val clean = value?.trim().orEmpty()
            if (clean.isNotEmpty() && seen.add(clean.lowercase())) {
                results.add(clean)
            }
        }

        // Format 1: OpenSearch array ["q", ["s1", ...]] OR DuckDuckGo object array [{"phrase":"s1"}, ...]
        if (trimmed.startsWith('[')) {
            runCatching {
                val root = JSONArray(trimmed)
                if (root.length() >= 2 && root.optJSONArray(1) != null) {
                    val arr = root.optJSONArray(1)!!
                    for (i in 0 until arr.length()) {
                        addCandidate(arr.optString(i))
                        if (results.size >= MAX_SUGGESTIONS) break
                    }
                } else {
                    for (i in 0 until root.length()) {
                        val obj = root.optJSONObject(i)
                        if (obj != null) addCandidate(obj.optString("phrase"))
                        else addCandidate(root.optString(i))
                        if (results.size >= MAX_SUGGESTIONS) break
                    }
                }
            }
            return results
        }

        // Format 2: Bing qsonhs JSON object {"AS":{"Results":[{"Suggests":[{"Txt":"s1"}, ...]}]}}
        if (trimmed.startsWith('{')) {
            runCatching {
                val root = JSONObject(trimmed)
                val asObj = root.optJSONObject("AS") ?: return@runCatching
                val resultsArr = asObj.optJSONArray("Results") ?: return@runCatching
                for (r in 0 until resultsArr.length()) {
                    val suggests = resultsArr.optJSONObject(r)?.optJSONArray("Suggests") ?: continue
                    for (i in 0 until suggests.length()) {
                        addCandidate(suggests.optJSONObject(i)?.optString("Txt"))
                        if (results.size >= MAX_SUGGESTIONS) return@runCatching
                    }
                }
            }
            return results
        }

        return emptyList()
    }
}
