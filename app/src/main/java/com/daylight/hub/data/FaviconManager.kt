package com.daylight.hub.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

object FaviconManager {

    private val memoryCache = ConcurrentHashMap<String, ImageBitmap>()
    private const val MAX_DOWNLOAD_BYTES = 512 * 1024 // 512 KB cap per favicon
    private const val TARGET_ICON_SIZE = 128

    private fun faviconDir(context: Context): File =
        File(context.filesDir, "discover_favicons").apply { mkdirs() }

    private fun hostKey(host: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(host.lowercase().toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    private fun fileForHost(context: Context, host: String): File =
        File(faviconDir(context), "${hostKey(host)}.png")

    fun normalizeUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase()
        if (lower.startsWith("javascript:") || lower.startsWith("file:") || lower.startsWith("data:") || lower.startsWith("content:")) {
            return null
        }
        val candidate = if (lower.startsWith("http://") || lower.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return runCatching {
            val uri = URI(candidate)
            val scheme = uri.scheme?.lowercase()
            val host = uri.host
            if ((scheme == "http" || scheme == "https") && !host.isNullOrBlank() && host.contains('.')) {
                candidate
            } else {
                null
            }
        }.getOrNull()
    }

    fun extractHost(url: String): String? {
        val normalized = normalizeUrl(url) ?: return null
        return runCatching {
            URI(normalized).host?.lowercase()?.removePrefix("www.")
        }.getOrNull()
    }

    fun looksLikeUrl(input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || trimmed.contains(' ')) return false
        val lower = trimmed.lowercase()
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return normalizeUrl(trimmed) != null
        }
        if (!trimmed.contains('.')) return false
        val hostPart = trimmed.substringBefore('/').substringBefore('?').substringBefore('#')
        val tld = hostPart.substringAfterLast('.', "")
        return tld.length in 2..12 && tld.all { it.isLetter() } && normalizeUrl(trimmed) != null
    }

    fun suggestedTitleFromUrl(url: String): String {
        val host = extractHost(url) ?: return "Website"
        val base = host.substringBefore('.')
        return base.replaceFirstChar { it.uppercase() }.ifBlank { host }
    }

    fun preloadFaviconsSync(context: Context, sites: List<DiscoverSite>): Map<String, ImageBitmap> {
        if (sites.isEmpty()) return emptyMap()
        val result = HashMap<String, ImageBitmap>(sites.size)
        for (site in sites) {
            val host = site.host ?: continue
            val mem = memoryCache[host]
            if (mem != null) {
                result[host] = mem
                continue
            }
            val file = fileForHost(context, host)
            if (file.exists() && file.length() > 0L) {
                val bmp = runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
                if (bmp != null) {
                    memoryCache[host] = bmp
                    result[host] = bmp
                }
            }
        }
        return result
    }

    fun countSavedIcons(context: Context, sites: List<DiscoverSite>): Int {
        return sites.mapNotNull { it.host }.distinct().count { host ->
            val file = fileForHost(context, host)
            file.exists() && file.length() > 0L
        }
    }

    fun hasOfflineIcon(context: Context, url: String): Boolean {
        val host = extractHost(url) ?: return false
        val file = fileForHost(context, host)
        return file.exists() && file.length() > 0L
    }

    suspend fun fetchAndSaveFavicon(
        context: Context,
        url: String,
        forceRefresh: Boolean = false
    ): Pair<String, ImageBitmap>? = withContext(Dispatchers.IO) {
        val host = extractHost(url) ?: return@withContext null
        val file = fileForHost(context, host)

        if (!forceRefresh) {
            memoryCache[host]?.let { return@withContext host to it }
            if (file.exists() && file.length() > 0L) {
                val disk = runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
                if (disk != null) {
                    memoryCache[host] = disk
                    return@withContext host to disk
                }
            }
        }

        val encodedHost = runCatching { URLEncoder.encode(host, "UTF-8") }.getOrDefault(host)
        val candidates = listOf(
            "https://www.google.com/s2/favicons?domain=$encodedHost&sz=128",
            "https://$host/apple-touch-icon.png",
            "https://$host/apple-touch-icon-precomposed.png",
            "https://icons.duckduckgo.com/ip3/$encodedHost.ico",
            "https://$host/favicon.ico"
        )

        for (candidate in candidates) {
            val bitmap = downloadBitmap(candidate) ?: continue
            val scaled = if (bitmap.width > TARGET_ICON_SIZE || bitmap.height > TARGET_ICON_SIZE) {
                val ratio = minOf(
                    TARGET_ICON_SIZE.toFloat() / bitmap.width.coerceAtLeast(1),
                    TARGET_ICON_SIZE.toFloat() / bitmap.height.coerceAtLeast(1)
                )
                val w = (bitmap.width * ratio).toInt().coerceAtLeast(16)
                val h = (bitmap.height * ratio).toInt().coerceAtLeast(16)
                Bitmap.createScaledBitmap(bitmap, w, h, true)
            } else {
                bitmap
            }
            val saved = runCatching {
                val tmp = java.io.File(file.parentFile, "${file.name}.tmp")
                FileOutputStream(tmp).use { out ->
                    scaled.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                if (!tmp.renameTo(file)) {
                    file.delete()
                    tmp.renameTo(file)
                } else true
            }.getOrDefault(false)
            val img = scaled.asImageBitmap()
            if (saved) memoryCache[host] = img
            return@withContext host to img
        }
        null
    }

    suspend fun syncAllFavicons(
        context: Context,
        sites: List<DiscoverSite>,
        forceRefresh: Boolean = false
    ): Map<String, ImageBitmap> = withContext(Dispatchers.IO) {
        val hosts = sites.mapNotNull { site -> site.host?.let { it to site.url } }.distinctBy { it.first }
        if (hosts.isEmpty()) return@withContext emptyMap()
        coroutineScope {
            val pairs = hosts.map { (_, url) ->
                async(Dispatchers.IO) {
                    runCatching { fetchAndSaveFavicon(context, url, forceRefresh) }.getOrNull()
                }
            }.awaitAll()
            buildMap {
                for (pair in pairs) {
                    if (pair != null) put(pair.first, pair.second)
                }
            }
        }
    }

    fun readFaviconBytes(context: Context, host: String): ByteArray? {
        val file = fileForHost(context, host)
        if (!file.exists() || file.length() == 0L || file.length() > MAX_DOWNLOAD_BYTES) return null
        return runCatching { file.readBytes() }.getOrNull()
    }

    fun writeFaviconBytes(context: Context, host: String, bytes: ByteArray): Boolean {
        if (bytes.isEmpty() || bytes.size > MAX_DOWNLOAD_BYTES) return false
        val bmp = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull() ?: return false
        if (bmp.width < 1 || bmp.height < 1) return false
        val file = fileForHost(context, host)
        val ok = runCatching {
            FileOutputStream(file).use { out -> out.write(bytes) }
            memoryCache[host] = bmp.asImageBitmap()
            true
        }.getOrDefault(false)
        return ok
    }

    fun clearMemoryCache() {
        memoryCache.clear()
    }

    fun clearAllFavicons(context: Context) {
        memoryCache.clear()
        runCatching { faviconDir(context).deleteRecursively() }
    }

    private fun downloadBitmap(rawUrl: String): Bitmap? {
        var conn: HttpURLConnection? = null
        return runCatching {
            val parsed = URL(rawUrl)
            if (parsed.protocol != "https" && parsed.protocol != "http") return null
            conn = (parsed.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 6000
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) DaylightLauncher/9.3")
            }
            val code = conn!!.responseCode
            if (code !in 200..299) return null
            val finalProto = conn!!.url.protocol
            if (finalProto != "https" && finalProto != "http") return null

            val buffer = ByteArrayOutputStream()
            conn!!.inputStream.use { input ->
                val chunk = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(chunk)
                    if (read == -1) break
                    total += read
                    if (total > MAX_DOWNLOAD_BYTES) return null
                    buffer.write(chunk, 0, read)
                }
            }
            val bytes = buffer.toByteArray()
            if (bytes.isEmpty()) return null
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            // Ignore tiny 1x1 tracking pixels
            if (bmp.width < 12 || bmp.height < 12) null else bmp
        }.getOrNull().also {
            runCatching { conn?.disconnect() }
        }
    }
}
