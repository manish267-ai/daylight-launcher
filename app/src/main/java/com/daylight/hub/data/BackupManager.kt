package com.daylight.hub.data

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.BitmapFactory
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RestoreSummary(
    val settingsRestored: Boolean,
    val customIconsCount: Int,
    val widgetsRestored: Int,
    val widgetsSkipped: Int,
    val websitesCount: Int,
    val shortcuts: List<QuickActionSlot>,
    val widgets: List<LauncherWidget>,
    val discoverSites: List<DiscoverSite>,
    val unusedOldWidgetIds: List<Int>
)

object BackupManager {

    private const val FORMAT_NAME = "daylight-backup"
    private const val FORMAT_VERSION = 1
    private const val MAX_BACKUP_BYTES = 25 * 1024 * 1024 // 25 MB safety limit
    private const val MAX_ICON_BYTES = 2 * 1024 * 1024
    private val SAFE_PACKAGE_REGEX = Regex("^[a-zA-Z0-9._]+$")

    fun defaultBackupFileName(): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return "daylight-backup-$stamp.json"
    }

    private fun customIconDir(context: Context): File =
        File(context.cacheDir, "icon_cache/__CUSTOM__")

    private fun persistentCustomIconDir(context: Context): File =
        File(context.filesDir, "custom_icons").apply { mkdirs() }

    fun exportBackup(
        context: Context,
        state: DaylightState,
        appWidgetManager: AppWidgetManager?,
        outputStream: OutputStream
    ): Result<Unit> = runCatching {
        val root = JSONObject()
        root.put("format", FORMAT_NAME)
        root.put("version", FORMAT_VERSION)
        root.put("createdAt", System.currentTimeMillis())

        val settings = JSONObject().apply {
            put("userName", state.userName)
            put("hasCompletedNameSetup", state.hasCompletedNameSetup)
            put("themePalette", state.themePalette.name)
            put("themeMode", state.themeMode.name)
            put("wallpaperMode", state.wallpaperMode.name)
            put("wallpaperEffect", state.wallpaperEffect.name)
            put("wallpaperScrimAlpha", state.wallpaperScrimAlpha.toDouble())
            put("appIconShape", state.appIconShape.name)
            put("selectedIconPackPackage", state.selectedIconPackPackage ?: "")
            put("matchIconPackToTheme", state.matchIconPackToTheme)
            put("shortcutColumns", state.shortcutColumns)
            put("shortcutRows", state.shortcutRows)
            put("shortcutLayoutStyle", state.shortcutLayoutStyle.name)
            put("showShortcutLabels", state.showShortcutLabels)
            put("homeIconSizeDp", state.homeIconSizeDp)
            put("discoverMatchHomeLayout", state.discoverMatchHomeLayout)
            put("discoverColumns", state.discoverColumns)
            put("discoverLayoutStyle", state.discoverLayoutStyle.name)
            put("showDiscoverLabels", state.showDiscoverLabels)
            put("showDiscoverSearchBar", state.showDiscoverSearchBar)
            put("showDiscoverAddTile", state.showDiscoverAddTile)
            put("autoSyncFavicons", state.autoSyncFavicons)
            put("discoverSearchEngine", state.discoverSearchEngine.name)
            put("showDrawerLabels", state.showDrawerLabels)
            put("drawerIconSizeDp", state.drawerIconSizeDp)
            put("hiddenApps", JSONArray(state.hiddenApps.toList()))
            put("customAppLabels", JSONObject().apply {
                state.customAppLabels.forEach { (k, v) -> if (v.isNotBlank()) put(k, v) }
            })
            put("greetingStyle", state.greetingStyle.name)
            put("hapticsEnabled", state.hapticsEnabled)
            put("responsiveMotion", state.responsiveMotion)
            put("widgetGridRows", state.widgetGridRows)
        }
        root.put("settings", settings)

        val shortcutsArr = JSONArray()
        state.shortcuts.forEach { slot ->
            shortcutsArr.put(
                JSONObject()
                    .put("slotIndex", slot.slotIndex)
                    .put("type", slot.type.name)
                    .put("customLabel", slot.customLabel ?: "")
                    .put("customPackage", slot.customPackage ?: "")
            )
        }
        root.put("shortcuts", shortcutsArr)

        val customIconsObj = JSONObject()
        val customIconImagesObj = JSONObject()
        val persistentDir = persistentCustomIconDir(context)
        val legacyCacheDir = customIconDir(context)
        state.customAppIcons.forEach { (pkg, spec) ->
            if (pkg.isNotBlank() && spec.isNotBlank()) {
                customIconsObj.put(pkg, spec)
                if (SAFE_PACKAGE_REGEX.matches(pkg)) {
                    val file = File(persistentDir, "$pkg.png").takeIf { it.exists() && it.length() in 1..MAX_ICON_BYTES }
                        ?: File(legacyCacheDir, "$pkg.png").takeIf { it.exists() && it.length() in 1..MAX_ICON_BYTES }
                    if (file != null) {
                        val bytes = runCatching { file.readBytes() }.getOrNull()
                        if (bytes != null && bytes.isNotEmpty()) {
                            customIconImagesObj.put(pkg, Base64.encodeToString(bytes, Base64.NO_WRAP))
                        }
                    }
                }
            }
        }
        root.put("customAppIcons", customIconsObj)
        root.put("customAppIconImages", customIconImagesObj)

        val widgetsArr = JSONArray()
        state.widgets.forEach { w ->
            val providerStr = if (w.appWidgetId != -1) {
                runCatching { appWidgetManager?.getAppWidgetInfo(w.appWidgetId)?.provider?.flattenToString() }
                    .getOrNull()
            } else null
            widgetsArr.put(
                JSONObject()
                    .put("id", w.id)
                    .put("title", w.title)
                    .put("appWidgetId", w.appWidgetId)
                    .put("provider", providerStr ?: "")
                    .put("size", w.size.name)
                    .put("spanX", w.spanX)
                    .put("spanY", w.spanY)
                    .put("cellX", w.cellX)
                    .put("cellY", w.cellY)
                    .put("iconPackage", w.iconPackage ?: "")
                    .put("iconShape", w.iconShape.name)
                    .put("shortcutId", w.shortcutId ?: "")
            )
        }
        root.put("widgets", widgetsArr)

        val sitesArr = JSONArray()
        val faviconsObj = JSONObject()
        val savedHosts = HashSet<String>()
        state.discoverSites.forEach { site ->
            sitesArr.put(
                JSONObject()
                    .put("id", site.id)
                    .put("title", site.title)
                    .put("url", site.url)
                    .put("createdAt", site.createdAt)
            )
            val host = site.host
            if (host != null && savedHosts.add(host)) {
                val bytes = FaviconManager.readFaviconBytes(context, host)
                if (bytes != null && bytes.isNotEmpty()) {
                    faviconsObj.put(host, Base64.encodeToString(bytes, Base64.NO_WRAP))
                }
            }
        }
        root.put("discoverSites", sitesArr)
        root.put("discoverFavicons", faviconsObj)

        outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(root.toString())
            writer.flush()
        }
    }

    fun restoreBackup(
        context: Context,
        repository: PreferencesRepository,
        appWidgetManager: AppWidgetManager?,
        appWidgetHost: AppWidgetHost?,
        currentWidgets: List<LauncherWidget>,
        inputStream: InputStream
    ): Result<RestoreSummary> = runCatching {
        val raw = readStreamBounded(inputStream)
        val root = JSONObject(raw)
        if (root.optString("format") != FORMAT_NAME) {
            error("Not a valid Daylight backup file")
        }

        // 1. Settings
        val settings = root.optJSONObject("settings")
        if (settings != null) {
            val userName = settings.optString("userName", "Friend")
            val setupDone = settings.optBoolean("hasCompletedNameSetup", true)
            repository.saveUserName(userName, completedSetup = setupDone)

            runCatching { ThemePalette.valueOf(settings.optString("themePalette")) }
                .getOrNull()?.let { repository.savePalette(it) }
            runCatching { ThemeMode.valueOf(settings.optString("themeMode")) }
                .getOrNull()?.let { repository.saveThemeMode(it) }

            val restoredWallpaperMode = runCatching {
                WallpaperMode.valueOf(settings.optString("wallpaperMode"))
            }.getOrDefault(WallpaperMode.SOLID)
            val safeWallpaperMode = if (restoredWallpaperMode == WallpaperMode.CUSTOM && !repository.customWallpaperFile.exists()) {
                WallpaperMode.SOLID
            } else {
                restoredWallpaperMode
            }
            repository.saveWallpaperMode(safeWallpaperMode)

            runCatching { WallpaperEffect.valueOf(settings.optString("wallpaperEffect")) }
                .getOrNull()?.let { repository.saveWallpaperEffect(it) }

            if (settings.has("wallpaperScrimAlpha")) {
                val scrim = settings.optDouble("wallpaperScrimAlpha", 0.25).toFloat()
                    .takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0.25f
                repository.saveWallpaperScrim(scrim)
            }
            runCatching { AppIconShape.valueOf(settings.optString("appIconShape")) }
                .getOrNull()?.let { repository.saveIconShape(it) }
            if (settings.has("selectedIconPackPackage")) {
                repository.saveIconPack(settings.optString("selectedIconPackPackage", "").ifBlank { null })
            }
            if (settings.has("matchIconPackToTheme")) {
                repository.saveMatchIconPackToTheme(settings.optBoolean("matchIconPackToTheme", false))
            }

            val cols = settings.optInt("shortcutColumns", 4).coerceIn(3, 5)
            val rows = settings.optInt("shortcutRows", 1).coerceIn(1, 4)
            repository.saveShortcutGrid(cols, rows)
            runCatching { ShortcutLayoutStyle.valueOf(settings.optString("shortcutLayoutStyle")) }
                .getOrNull()?.let { repository.saveShortcutLayout(it) }
            if (settings.has("showShortcutLabels")) {
                repository.saveShowShortcutLabels(settings.optBoolean("showShortcutLabels", true))
            }
            if (settings.has("homeIconSizeDp")) {
                repository.saveHomeIconSize(settings.optInt("homeIconSizeDp", 62))
            }

            if (settings.has("discoverMatchHomeLayout")) {
                repository.saveDiscoverMatchHomeLayout(settings.optBoolean("discoverMatchHomeLayout", true))
            }
            if (settings.has("discoverColumns")) {
                repository.saveDiscoverCols(settings.optInt("discoverColumns", 4))
            }
            runCatching { ShortcutLayoutStyle.valueOf(settings.optString("discoverLayoutStyle")) }
                .getOrNull()?.let { repository.saveDiscoverLayout(it) }
            if (settings.has("showDiscoverLabels")) {
                repository.saveShowDiscoverLabels(settings.optBoolean("showDiscoverLabels", true))
            }
            if (settings.has("showDiscoverSearchBar")) {
                repository.saveShowDiscoverSearchBar(settings.optBoolean("showDiscoverSearchBar", true))
            }
            if (settings.has("showDiscoverAddTile")) {
                repository.saveShowDiscoverAddTile(settings.optBoolean("showDiscoverAddTile", true))
            }
            if (settings.has("autoSyncFavicons")) {
                repository.saveAutoSyncFavicons(settings.optBoolean("autoSyncFavicons", true))
            }
            runCatching { SearchEngine.valueOf(settings.optString("discoverSearchEngine")) }
                .getOrNull()?.let { repository.saveDiscoverSearchEngine(it) }

            if (settings.has("showDrawerLabels")) {
                repository.saveShowDrawerLabels(settings.optBoolean("showDrawerLabels", true))
            }
            if (settings.has("drawerIconSizeDp")) {
                repository.saveDrawerIconSize(settings.optInt("drawerIconSizeDp", 50))
            }

            settings.optJSONArray("hiddenApps")?.let { arr ->
                val hidden = buildSet {
                    for (i in 0 until arr.length()) {
                        val pkg = arr.optString(i)
                        if (pkg.isNotBlank()) add(pkg)
                    }
                }
                repository.saveHiddenApps(hidden)
            }
            settings.optJSONObject("customAppLabels")?.let { obj ->
                val labels = buildMap {
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = obj.optString(k)
                        if (k.isNotBlank() && v.isNotBlank()) put(k, v)
                    }
                }
                repository.saveCustomAppLabels(labels)
            }

            runCatching { GreetingStyle.valueOf(settings.optString("greetingStyle")) }
                .getOrNull()?.let { repository.saveGreetingStyle(it) }
            if (settings.has("hapticsEnabled")) {
                repository.saveHaptics(settings.optBoolean("hapticsEnabled", true))
            }
            if (settings.has("responsiveMotion")) {
                repository.saveResponsiveMotion(settings.optBoolean("responsiveMotion", true))
            }
            if (settings.has("widgetGridRows")) {
                repository.saveWidgetGridSize(4, settings.optInt("widgetGridRows", 6))
            }
        }

        // 2. Home shortcuts
        val restoredShortcuts = root.optJSONArray("shortcuts")?.let { arr ->
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val type = runCatching {
                        QuickActionType.valueOf(obj.optString("type", QuickActionType.EMPTY.name))
                    }.getOrDefault(QuickActionType.EMPTY)
                    add(
                        QuickActionSlot(
                            slotIndex = obj.optInt("slotIndex", i),
                            type = type,
                            customLabel = obj.optString("customLabel").ifBlank { null },
                            customPackage = obj.optString("customPackage").ifBlank { null }
                        )
                    )
                }
            }.sortedBy { it.slotIndex }
        }?.ifEmpty { defaultShortcuts() } ?: defaultShortcuts()
        repository.saveShortcuts(restoredShortcuts)

        // 3. Manually set app icons (+ embedded PNG images validated before replacing disk files)
        val customIconsMap = buildMap {
            val obj = root.optJSONObject("customAppIcons")
            if (obj != null) {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val pkg = keys.next()
                    val spec = obj.optString(pkg)
                    if (pkg.isNotBlank() && spec.isNotBlank() && SAFE_PACKAGE_REGEX.matches(pkg)) {
                        put(pkg, spec)
                    }
                }
            }
        }
        val validatedIconBytes = HashMap<String, ByteArray>()
        val iconImagesObj = root.optJSONObject("customAppIconImages")
        customIconsMap.keys.forEach { pkg ->
            val encoded = iconImagesObj?.optString(pkg).orEmpty()
            if (encoded.isNotBlank()) {
                val bytes = runCatching { Base64.decode(encoded, Base64.DEFAULT) }.getOrNull()
                if (bytes != null && bytes.size in 1..MAX_ICON_BYTES) {
                    val validBmp = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
                    if (validBmp != null) {
                        validatedIconBytes[pkg] = bytes
                        validBmp.recycle()
                    }
                }
            }
        }
        val persistentDir = persistentCustomIconDir(context).apply {
            runCatching { deleteRecursively() }
            mkdirs()
        }
        val overrideDir = customIconDir(context).apply {
            runCatching { deleteRecursively() }
            mkdirs()
        }
        validatedIconBytes.forEach { (pkg, bytes) ->
            runCatching { File(persistentDir, "$pkg.png").writeBytes(bytes) }
            runCatching { File(overrideDir, "$pkg.png").writeBytes(bytes) }
        }
        DeviceHelper.clearCustomIconCacheDirs(context)
        repository.saveCustomAppIcons(customIconsMap)
        // Clear only in-memory icon cache (and tinted __CUSTOM__* dirs above) so restored icons load cleanly.
        DeviceHelper.clearIconCache(null)

        // 4. Widgets (reuse still-bound widget IDs on same install; auto-rebind when OS allows)
        val installedProviders = runCatching { appWidgetManager?.installedProviders.orEmpty() }.getOrDefault(emptyList())
        val widgetsArr = root.optJSONArray("widgets")
        val restoredWidgets = mutableListOf<LauncherWidget>()
        val reusedIds = HashSet<Int>()
        var skippedWidgets = 0
        if (widgetsArr != null) {
            for (i in 0 until widgetsArr.length()) {
                val obj = widgetsArr.optJSONObject(i) ?: continue
                val oldId = obj.optInt("appWidgetId", -1)
                val iconPackage = obj.optString("iconPackage", "").ifBlank { null }
                val iconShape = runCatching {
                    IconWidgetShape.valueOf(obj.optString("iconShape", IconWidgetShape.COOKIE_7.name))
                }.getOrDefault(IconWidgetShape.COOKIE_7)
                val shortcutId = obj.optString("shortcutId", "").ifBlank { null }
                val providerStr = obj.optString("provider", "").ifBlank { null }
                val providerCmp = providerStr?.let { ComponentName.unflattenFromString(it) }
                val size = runCatching {
                    WidgetSize.valueOf(obj.optString("size", WidgetSize.MEDIUM.name))
                }.getOrDefault(WidgetSize.MEDIUM)
                val spanX = obj.optInt("spanX", 2).coerceIn(1, 4)
                val spanY = obj.optInt("spanY", 2).coerceIn(1, 12)
                val cellX = obj.optInt("cellX", 0).coerceIn(0, (4 - spanX).coerceAtLeast(0))
                val cellY = obj.optInt("cellY", 0).coerceAtLeast(0)
                val widgetIdKey = obj.optString("id").ifBlank { "widget-$i-${System.currentTimeMillis()}" }
                val title = obj.optString("title", "Widget")

                if (iconPackage != null) {
                    restoredWidgets.add(
                        LauncherWidget(
                            id = widgetIdKey,
                            title = title,
                            appWidgetId = -1,
                            size = size,
                            spanX = spanX,
                            spanY = spanY,
                            cellX = cellX,
                            cellY = cellY,
                            iconPackage = iconPackage,
                            iconShape = iconShape,
                            shortcutId = shortcutId
                        )
                    )
                    continue
                }

                val existingInfo = if (oldId != -1) {
                    runCatching { appWidgetManager?.getAppWidgetInfo(oldId) }.getOrNull()
                } else null

                val resolvedId = when {
                    existingInfo != null && (providerCmp == null || existingInfo.provider == providerCmp) && reusedIds.add(oldId) -> {
                        oldId
                    }
                    providerCmp != null && appWidgetHost != null && appWidgetManager != null &&
                        installedProviders.any { it.provider == providerCmp } -> {
                        val allocated = runCatching { appWidgetHost.allocateAppWidgetId() }.getOrDefault(-1)
                        if (allocated != -1) {
                            val bound = runCatching {
                                appWidgetManager.bindAppWidgetIdIfAllowed(allocated, providerCmp)
                            }.getOrDefault(false)
                            if (bound) {
                                reusedIds.add(allocated)
                                allocated
                            } else {
                                runCatching { appWidgetHost.deleteAppWidgetId(allocated) }
                                -1
                            }
                        } else -1
                    }
                    else -> -1
                }

                if (resolvedId != -1) {
                    restoredWidgets.add(
                        LauncherWidget(
                            id = widgetIdKey,
                            title = title,
                            appWidgetId = resolvedId,
                            size = size,
                            spanX = spanX,
                            spanY = spanY,
                            cellX = cellX,
                            cellY = cellY
                        )
                    )
                } else {
                    skippedWidgets++
                }
            }
        }
        repository.saveWidgets(restoredWidgets)
        val unusedOldWidgetIds = currentWidgets
            .map { it.appWidgetId }
            .filter { it != -1 && !reusedIds.contains(it) }

        // 5. Saved websites (+ embedded cached icons)
        val restoredSites = root.optJSONArray("discoverSites")?.let { arr ->
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val url = FaviconManager.normalizeUrl(obj.optString("url", "")) ?: continue
                    add(
                        DiscoverSite(
                            id = obj.optString("id").ifBlank { "site-$i-${System.currentTimeMillis()}" },
                            title = obj.optString("title", FaviconManager.suggestedTitleFromUrl(url)),
                            url = url,
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        } ?: defaultDiscoverSites()
        repository.saveDiscoverSites(restoredSites)

        FaviconManager.clearMemoryCache()
        root.optJSONObject("discoverFavicons")?.let { favObj ->
            val keys = favObj.keys()
            while (keys.hasNext()) {
                val host = keys.next()
                val encoded = favObj.optString(host)
                if (host.isNotBlank() && encoded.isNotBlank()) {
                    val bytes = runCatching { Base64.decode(encoded, Base64.DEFAULT) }.getOrNull()
                    if (bytes != null) {
                        FaviconManager.writeFaviconBytes(context, host, bytes)
                    }
                }
            }
        }

        RestoreSummary(
            settingsRestored = settings != null,
            customIconsCount = customIconsMap.size,
            widgetsRestored = restoredWidgets.size,
            widgetsSkipped = skippedWidgets,
            websitesCount = restoredSites.size,
            shortcuts = restoredShortcuts,
            widgets = restoredWidgets,
            discoverSites = restoredSites,
            unusedOldWidgetIds = unusedOldWidgetIds
        )
    }

    private fun readStreamBounded(inputStream: InputStream): String {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0
        inputStream.use { input ->
            while (true) {
                val n = input.read(buf)
                if (n == -1) break
                total += n
                if (total > MAX_BACKUP_BYTES) {
                    error("Backup file is too large")
                }
                out.write(buf, 0, n)
            }
        }
        return out.toString(Charsets.UTF_8.name())
    }
}
