package com.daylight.hub.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

// Lightweight OpenSearch autocomplete fetcher for the Discover search bar.
// Uses simple HTTPS JSON calls only — NO WebView or browser engine.
object SearchSuggestionsHelper {

    private const val MAX_SUGGESTIONS = 6
    private const val MAX_BYTES = 128 * 1024

    suspend fun fetchSuggestions(query: String, engine: SearchEngine): List<String> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.length < 2) return@withContext emptyList()
            val encoded = runCatching { URLEncoder.encode(trimmed, "UTF-8") }.getOrElse {
                return@withContext emptyList()
            }

            val endpoint = when (engine) {
                SearchEngine.GOOGLE -> "https://suggestqueries.google.com/complete/search?client=firefox&q=$encoded"
                SearchEngine.DUCKDUCKGO -> "https://duckduckgo.com/ac/?q=$encoded&type=list"
                SearchEngine.BING -> "https://api.bing.com/osjson.aspx?query=$encoded"
                SearchEngine.BRAVE -> "https://search.brave.com/api/suggest?q=$encoded"
            }

            val body = fetchBody(endpoint) ?: return@withContext emptyList()
            parseOpenSearchJson(body, trimmed)
        }

    private fun fetchBody(rawUrl: String): String? {
        var conn: HttpURLConnection? = null
        return runCatching {
            val url = URL(rawUrl)
            if (url.protocol != "https") return null
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 3000
                readTimeout = 3000
                requestMethod = "GET"
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) DaylightLauncher/9.3")
                setRequestProperty("Accept", "application/json")
            }
            if (conn!!.responseCode !in 200..299) return null
            conn!!.inputStream.use { input ->
                val buffer = java.io.ByteArrayOutputStream()
                val chunk = ByteArray(4096)
                var total = 0
                while (true) {
                    val read = input.read(chunk)
                    if (read == -1) break
                    total += read
                    if (total > MAX_BYTES) return null
                    buffer.write(chunk, 0, read)
                }
                buffer.toString("UTF-8")
            }
        }.getOrNull().also {
            runCatching { conn?.disconnect() }
        }
    }

    private fun parseOpenSearchJson(json: String, originalQuery: String): List<String> = runCatching {
        val root = JSONArray(json)
        if (root.length() < 2) return emptyList()
        val arr = root.optJSONArray(1) ?: return emptyList()
        val results = ArrayList<String>(MAX_SUGGESTIONS)
        val seen = HashSet<String>()
        seen.add(originalQuery.lowercase())
        for (i in 0 until arr.length()) {
            val item = arr.optString(i)?.trim().orEmpty()
            if (item.isNotEmpty() && seen.add(item.lowercase())) {
                results.add(item)
                if (results.size >= MAX_SUGGESTIONS) break
            }
        }
        results
    }.getOrDefault(emptyList())
}
