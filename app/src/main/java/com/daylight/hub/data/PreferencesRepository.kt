package com.daylight.hub.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class PreferencesRepository(private val context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val customWallpaperFile: File
        get() = File(context.filesDir, "custom_wallpaper.jpg")

    fun loadState(): DaylightState {
        val name = prefs.getString(KEY_USER_NAME, "Alex") ?: "Alex"
        val setupDone = prefs.getBoolean(KEY_NAME_SETUP_DONE, false)
        val palette = runCatching {
            ThemePalette.valueOf(prefs.getString(KEY_PALETTE, ThemePalette.DYNAMIC.name)!!)
        }.getOrDefault(ThemePalette.DYNAMIC)
        val mode = runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)!!)
        }.getOrDefault(ThemeMode.SYSTEM)
        val wallpaperMode = runCatching {
            WallpaperMode.valueOf(prefs.getString(KEY_WALLPAPER_MODE, WallpaperMode.SOLID.name)!!)
        }.getOrDefault(WallpaperMode.SOLID)
        val scrim = prefs.getFloat(KEY_WALLPAPER_SCRIM, 0.25f).coerceIn(0f, 1f)
        val iconShape = runCatching {
            AppIconShape.valueOf(prefs.getString(KEY_ICON_SHAPE, AppIconShape.ORIGINAL.name)!!)
        }.getOrDefault(AppIconShape.ORIGINAL)
        val iconPackPkg = prefs.getString(KEY_ICON_PACK_PKG, null)?.ifBlank { null }
        val matchIconPackTheme = prefs.getBoolean(KEY_MATCH_ICON_PACK_THEME, false)

        val shortcutCols = prefs.getInt(KEY_SHORTCUT_COLS, 4).coerceIn(3, 5)
        val shortcutRows = prefs.getInt(KEY_SHORTCUT_ROWS, 1).coerceIn(1, 4)
        val layoutStyle = runCatching {
            ShortcutLayoutStyle.valueOf(prefs.getString(KEY_SHORTCUT_LAYOUT, ShortcutLayoutStyle.CIRCLE.name)!!)
        }.getOrDefault(ShortcutLayoutStyle.CIRCLE)
        val showLabels = prefs.getBoolean(KEY_SHOW_SHORTCUT_LABELS, true)
        val homeIconSize = prefs.getInt(KEY_HOME_ICON_SIZE, 62).coerceIn(38, 72)
        val showDrawerLabels = prefs.getBoolean(KEY_SHOW_DRAWER_LABELS, true)
        val drawerIconSize = prefs.getInt(KEY_DRAWER_ICON_SIZE, 50).coerceIn(38, 72)

        val discoverMatchHome = prefs.getBoolean(KEY_DISCOVER_MATCH_HOME, true)
        val discoverCols = prefs.getInt(KEY_DISCOVER_COLS, 4).coerceIn(3, 5)
        val discoverLayout = runCatching {
            ShortcutLayoutStyle.valueOf(prefs.getString(KEY_DISCOVER_LAYOUT, ShortcutLayoutStyle.CIRCLE.name)!!)
        }.getOrDefault(ShortcutLayoutStyle.CIRCLE)
        val showDiscoverLabels = prefs.getBoolean(KEY_DISCOVER_SHOW_LABELS, true)
        val showDiscoverSearchBar = prefs.getBoolean(KEY_DISCOVER_SHOW_SEARCH_BAR, true)
        val showDiscoverAddTile = prefs.getBoolean(KEY_DISCOVER_SHOW_ADD_TILE, true)
        val autoSyncFavicons = prefs.getBoolean(KEY_DISCOVER_AUTO_SYNC, true)
        val searchEngine = runCatching {
            SearchEngine.valueOf(prefs.getString(KEY_DISCOVER_SEARCH_ENGINE, SearchEngine.GOOGLE.name)!!)
        }.getOrDefault(SearchEngine.GOOGLE)

        val widgetGridCols = 4
        val widgetGridRows = prefs.getInt(KEY_WIDGET_GRID_ROWS, 6).coerceAtLeast(1)

        val greeting = runCatching {
            GreetingStyle.valueOf(prefs.getString(KEY_GREETING_STYLE, GreetingStyle.FRIENDLY.name)!!)
        }.getOrDefault(GreetingStyle.FRIENDLY)
        val haptics = prefs.getBoolean(KEY_HAPTICS, true)
        val motion = prefs.getBoolean(KEY_MOTION, true)

        return DaylightState(
            userName = name,
            hasCompletedNameSetup = setupDone,
            themePalette = palette,
            themeMode = mode,
            wallpaperMode = wallpaperMode,
            wallpaperScrimAlpha = scrim,
            hasCustomWallpaper = customWallpaperFile.exists(),
            appIconShape = iconShape,
            selectedIconPackPackage = iconPackPkg,
            matchIconPackToTheme = matchIconPackTheme,
            shortcutColumns = shortcutCols,
            shortcutRows = shortcutRows,
            shortcutLayoutStyle = layoutStyle,
            showShortcutLabels = showLabels,
            homeIconSizeDp = homeIconSize,
            shortcuts = loadShortcuts(),
            discoverSites = loadDiscoverSites(),
            discoverMatchHomeLayout = discoverMatchHome,
            discoverColumns = discoverCols,
            discoverLayoutStyle = discoverLayout,
            showDiscoverLabels = showDiscoverLabels,
            showDiscoverSearchBar = showDiscoverSearchBar,
            showDiscoverAddTile = showDiscoverAddTile,
            autoSyncFavicons = autoSyncFavicons,
            discoverSearchEngine = searchEngine,
            showDrawerLabels = showDrawerLabels,
            drawerIconSizeDp = drawerIconSize,
            hiddenApps = loadStringSet(KEY_HIDDEN_APPS),
            customAppLabels = loadStringMap(KEY_CUSTOM_APP_LABELS),
            customAppIcons = loadStringMap(KEY_CUSTOM_APP_ICONS),
            widgets = loadWidgets(widgetGridCols),
            widgetGridColumns = widgetGridCols,
            widgetGridRows = widgetGridRows,
            greetingStyle = greeting,
            hapticsEnabled = haptics,
            responsiveMotion = motion,
            showNameSheet = !setupDone
        )
    }

    fun saveUserName(name: String, completedSetup: Boolean = true) {
        prefs.edit()
            .putString(KEY_USER_NAME, name.trim().ifEmpty { "Friend" })
            .putBoolean(KEY_NAME_SETUP_DONE, completedSetup)
            .apply()
    }

    fun savePalette(palette: ThemePalette) = prefs.edit().putString(KEY_PALETTE, palette.name).apply()
    fun saveThemeMode(mode: ThemeMode) = prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    fun saveWallpaperMode(mode: WallpaperMode) = prefs.edit().putString(KEY_WALLPAPER_MODE, mode.name).apply()
    fun saveWallpaperScrim(alpha: Float) = prefs.edit().putFloat(KEY_WALLPAPER_SCRIM, alpha.coerceIn(0f, 1f)).apply()
    fun saveIconShape(shape: AppIconShape) = prefs.edit().putString(KEY_ICON_SHAPE, shape.name).apply()
    fun saveIconPack(packageName: String?) = prefs.edit().putString(KEY_ICON_PACK_PKG, packageName ?: "").apply()
    fun saveMatchIconPackToTheme(enabled: Boolean) = prefs.edit().putBoolean(KEY_MATCH_ICON_PACK_THEME, enabled).apply()

    fun saveShortcutGrid(cols: Int, rows: Int) {
        prefs.edit()
            .putInt(KEY_SHORTCUT_COLS, cols.coerceIn(3, 5))
            .putInt(KEY_SHORTCUT_ROWS, rows.coerceIn(1, 4))
            .apply()
    }

    fun saveShortcutLayout(style: ShortcutLayoutStyle) = prefs.edit().putString(KEY_SHORTCUT_LAYOUT, style.name).apply()
    fun saveShowShortcutLabels(show: Boolean) = prefs.edit().putBoolean(KEY_SHOW_SHORTCUT_LABELS, show).apply()
    fun saveHomeIconSize(dp: Int) = prefs.edit().putInt(KEY_HOME_ICON_SIZE, dp.coerceIn(38, 72)).apply()
    fun saveShowDrawerLabels(show: Boolean) = prefs.edit().putBoolean(KEY_SHOW_DRAWER_LABELS, show).apply()
    fun saveDrawerIconSize(dp: Int) = prefs.edit().putInt(KEY_DRAWER_ICON_SIZE, dp.coerceIn(38, 72)).apply()

    fun saveHiddenApps(pkgs: Set<String>) {
        prefs.edit().putStringSet(KEY_HIDDEN_APPS, pkgs.toSet()).apply()
    }

    fun saveCustomAppLabels(map: Map<String, String>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> if (v.isNotBlank()) obj.put(k, v) }
        prefs.edit().putString(KEY_CUSTOM_APP_LABELS, obj.toString()).apply()
    }

    fun saveCustomAppIcons(map: Map<String, String>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> if (v.isNotBlank()) obj.put(k, v) }
        prefs.edit().putString(KEY_CUSTOM_APP_ICONS, obj.toString()).apply()
    }

    fun saveRingVolume(volume: Int) {
        if (volume > 0) prefs.edit().putInt(KEY_SAVED_RING_VOLUME, volume).apply()
    }

    fun getSavedRingVolume(defaultVol: Int): Int =
        prefs.getInt(KEY_SAVED_RING_VOLUME, defaultVol).coerceAtLeast(1)

    fun saveNormalVolumes(volumes: Map<Int, Int>) {
        val obj = JSONObject()
        volumes.forEach { (stream, vol) ->
            if (vol >= 0) obj.put(stream.toString(), vol)
        }
        prefs.edit().putString(KEY_SAVED_NORMAL_VOLUMES, obj.toString()).apply()
    }

    fun loadNormalVolumes(): Map<Int, Int> {
        val raw = prefs.getString(KEY_SAVED_NORMAL_VOLUMES, null).orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { key ->
                    val stream = key.toIntOrNull() ?: return@forEach
                    val vol = obj.optInt(key, -1)
                    if (vol >= 0) put(stream, vol)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun clearSavedVolumes() {
        prefs.edit().remove(KEY_SAVED_NORMAL_VOLUMES).apply()
    }

    fun setSilentModeActive(active: Boolean) {
        prefs.edit().putBoolean(KEY_SILENT_MODE_ACTIVE, active).apply()
    }

    fun isSilentModeActive(): Boolean =
        prefs.getBoolean(KEY_SILENT_MODE_ACTIVE, false)

    fun saveShortcuts(slots: List<QuickActionSlot>) {
        val array = JSONArray()
        slots.forEach { slot ->
            array.put(
                JSONObject()
                    .put("slotIndex", slot.slotIndex)
                    .put("type", slot.type.name)
                    .put("customLabel", slot.customLabel ?: "")
                    .put("customPackage", slot.customPackage ?: "")
            )
        }
        prefs.edit().putString(KEY_SHORTCUTS_JSON, array.toString()).apply()
    }

    fun saveGreetingStyle(style: GreetingStyle) = prefs.edit().putString(KEY_GREETING_STYLE, style.name).apply()
    fun saveHaptics(enabled: Boolean) = prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply()
    fun saveResponsiveMotion(enabled: Boolean) = prefs.edit().putBoolean(KEY_MOTION, enabled).apply()

    fun saveWidgetGridSize(cols: Int, rows: Int) {
        prefs.edit()
            .putInt(KEY_WIDGET_GRID_COLS, 4)
            .putInt(KEY_WIDGET_GRID_ROWS, rows.coerceAtLeast(1))
            .apply()
    }

    fun saveWidgets(widgets: List<LauncherWidget>) {
        val arr = JSONArray()
        widgets.forEach { w ->
            arr.put(
                JSONObject()
                    .put("id", w.id)
                    .put("title", w.title)
                    .put("appWidgetId", w.appWidgetId)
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
        prefs.edit().putString(KEY_WIDGETS_JSON, arr.toString()).apply()
    }

    fun saveDiscoverMatchHomeLayout(match: Boolean) = prefs.edit().putBoolean(KEY_DISCOVER_MATCH_HOME, match).apply()
    fun saveDiscoverCols(cols: Int) = prefs.edit().putInt(KEY_DISCOVER_COLS, cols.coerceIn(3, 5)).apply()
    fun saveDiscoverLayout(style: ShortcutLayoutStyle) = prefs.edit().putString(KEY_DISCOVER_LAYOUT, style.name).apply()
    fun saveShowDiscoverLabels(show: Boolean) = prefs.edit().putBoolean(KEY_DISCOVER_SHOW_LABELS, show).apply()
    fun saveShowDiscoverSearchBar(show: Boolean) = prefs.edit().putBoolean(KEY_DISCOVER_SHOW_SEARCH_BAR, show).apply()
    fun saveShowDiscoverAddTile(show: Boolean) = prefs.edit().putBoolean(KEY_DISCOVER_SHOW_ADD_TILE, show).apply()
    fun saveAutoSyncFavicons(enabled: Boolean) = prefs.edit().putBoolean(KEY_DISCOVER_AUTO_SYNC, enabled).apply()
    fun saveDiscoverSearchEngine(engine: SearchEngine) = prefs.edit().putString(KEY_DISCOVER_SEARCH_ENGINE, engine.name).apply()

    fun saveDiscoverSites(sites: List<DiscoverSite>) {
        val array = JSONArray()
        sites.forEach { site ->
            array.put(
                JSONObject()
                    .put("id", site.id)
                    .put("title", site.title)
                    .put("url", site.url)
                    .put("createdAt", site.createdAt)
            )
        }
        prefs.edit().putString(KEY_DISCOVER_SITES_JSON, array.toString()).apply()
    }

    private fun loadStringSet(key: String): Set<String> =
        prefs.getStringSet(key, emptySet())?.toSet() ?: emptySet()

    private fun loadStringMap(key: String): Map<String, String> {
        val raw = prefs.getString(key, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optString(k)
                    if (v.isNotBlank()) put(k, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun loadWidgets(gridCols: Int): List<LauncherWidget> {
        val raw = prefs.getString(KEY_WIDGETS_JSON, null) ?: return defaultWidgets()
        return runCatching {
            val arr = JSONArray(raw)
            var fallbackY = 0
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val size = runCatching {
                        WidgetSize.valueOf(obj.optString("size", WidgetSize.MEDIUM.name))
                    }.getOrDefault(WidgetSize.MEDIUM)
                    val defaultSpanY = when (size) {
                        WidgetSize.COMPACT -> 1
                        WidgetSize.MEDIUM -> 2
                        WidgetSize.LARGE -> 3
                    }
                    val hasGridCoords = obj.has("cellX") && obj.has("cellY") && obj.has("spanX") && obj.has("spanY")
                    val spanX = obj.optInt("spanX", gridCols).coerceIn(1, gridCols)
                    val spanY = obj.optInt("spanY", defaultSpanY).coerceIn(1, 12)
                    val cellX = if (hasGridCoords) obj.optInt("cellX", 0).coerceIn(0, (gridCols - spanX).coerceAtLeast(0)) else 0
                    val cellY = if (hasGridCoords) obj.optInt("cellY", fallbackY).coerceAtLeast(0) else fallbackY
                    fallbackY = maxOf(fallbackY + spanY, cellY + spanY)
                    val appWidgetId = obj.optInt("appWidgetId", -1)
                    val iconPackage = obj.optString("iconPackage", "").ifBlank { null }
                    if (appWidgetId == -1 && iconPackage == null) continue
                    val iconShape = runCatching {
                        IconWidgetShape.valueOf(obj.optString("iconShape", IconWidgetShape.COOKIE_7.name))
                    }.getOrDefault(IconWidgetShape.COOKIE_7)
                    val shortcutId = obj.optString("shortcutId", "").ifBlank { null }
                    add(
                        LauncherWidget(
                            id = obj.getString("id"),
                            title = obj.optString("title", "Widget"),
                            appWidgetId = appWidgetId,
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
                }
            }
        }.getOrDefault(defaultWidgets())
    }

    private fun loadDiscoverSites(): List<DiscoverSite> {
        val raw = prefs.getString(KEY_DISCOVER_SITES_JSON, null) ?: return defaultDiscoverSites()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val url = FaviconManager.normalizeUrl(obj.optString("url", "")) ?: continue
                    add(
                        DiscoverSite(
                            id = obj.getString("id"),
                            title = obj.optString("title", FaviconManager.suggestedTitleFromUrl(url)),
                            url = url,
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(defaultDiscoverSites())
    }

    private fun loadShortcuts(): List<QuickActionSlot> {
        val raw = prefs.getString(KEY_SHORTCUTS_JSON, null) ?: return defaultShortcuts()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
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
            }.sortedBy { it.slotIndex }.ifEmpty { defaultShortcuts() }
        }.getOrDefault(defaultShortcuts())
    }

    companion object {
        private const val PREFS_NAME = "daylight_hub_prefs"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_NAME_SETUP_DONE = "name_setup_done"
        private const val KEY_PALETTE = "palette"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_WALLPAPER_MODE = "wallpaper_mode"
        private const val KEY_WALLPAPER_SCRIM = "wallpaper_scrim"
        private const val KEY_ICON_SHAPE = "icon_shape"
        private const val KEY_ICON_PACK_PKG = "icon_pack_pkg"
        private const val KEY_MATCH_ICON_PACK_THEME = "match_icon_pack_theme"
        private const val KEY_SHORTCUT_COLS = "shortcut_cols"
        private const val KEY_SHORTCUT_ROWS = "shortcut_rows"
        private const val KEY_SHORTCUT_LAYOUT = "shortcut_layout"
        private const val KEY_SHOW_SHORTCUT_LABELS = "show_shortcut_labels"
        private const val KEY_HOME_ICON_SIZE = "home_icon_size"
        private const val KEY_DISCOVER_SITES_JSON = "discover_sites_json"
        private const val KEY_DISCOVER_MATCH_HOME = "discover_match_home"
        private const val KEY_DISCOVER_COLS = "discover_cols"
        private const val KEY_DISCOVER_LAYOUT = "discover_layout"
        private const val KEY_DISCOVER_SHOW_LABELS = "discover_show_labels"
        private const val KEY_DISCOVER_SHOW_SEARCH_BAR = "discover_show_search_bar"
        private const val KEY_DISCOVER_SHOW_ADD_TILE = "discover_show_add_tile"
        private const val KEY_DISCOVER_AUTO_SYNC = "discover_auto_sync"
        private const val KEY_DISCOVER_SEARCH_ENGINE = "discover_search_engine"
        private const val KEY_SHOW_DRAWER_LABELS = "show_drawer_labels"
        private const val KEY_DRAWER_ICON_SIZE = "drawer_icon_size"
        private const val KEY_HIDDEN_APPS = "hidden_apps"
        private const val KEY_CUSTOM_APP_LABELS = "custom_app_labels"
        private const val KEY_CUSTOM_APP_ICONS = "custom_app_icons"
        private const val KEY_SAVED_RING_VOLUME = "saved_ring_volume"
        private const val KEY_SAVED_NORMAL_VOLUMES = "saved_normal_volumes_json"
        private const val KEY_SILENT_MODE_ACTIVE = "silent_mode_active"
        private const val KEY_SHORTCUTS_JSON = "shortcuts_v3_json"
        private const val KEY_GREETING_STYLE = "greeting_style"
        private const val KEY_HAPTICS = "haptics"
        private const val KEY_MOTION = "responsive_motion"
        private const val KEY_WIDGETS_JSON = "widgets_json"
        private const val KEY_WIDGET_GRID_COLS = "widget_grid_cols"
        private const val KEY_WIDGET_GRID_ROWS = "widget_grid_rows"
    }
}
