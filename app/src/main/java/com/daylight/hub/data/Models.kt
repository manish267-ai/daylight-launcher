package com.daylight.hub.data

import android.content.ComponentName
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

enum class AppTab(val label: String) {
    HOME("Home"),
    WIDGETS("Widgets"),
    DISCOVER("Discover"),
    SETTINGS("Settings")
}

enum class SettingsCategory(val title: String, val subtitle: String) {
    APPEARANCE("Appearance", "Theme, dark mode & wallpaper"),
    HOME("Home & Shortcuts", "Name, greeting, grid & layout"),
    ICONS("App Drawer", "Labels, shapes, size & hidden apps"),
    DISCOVER("Discover", "Sites, grid, search engine & offline icons"),
    BACKUP("Backup & Restore", "Save or restore your setup as a file"),
    SYSTEM("System & Data", "Haptics, motion & defaults")
}

enum class ThemePalette(val displayName: String, val swatchHex: Long) {
    DYNAMIC("Material You", 0xFF6750A4),
    MONO("Mono", 0xFF6E6E6E),
    WARM_CREAM("Warm Cream", 0xFFEDE1CE),
    SAGE("Sage Meadow", 0xFFD2E5CF),
    ROSE("Rose Clay", 0xFFF4D3DA),
    SKY("Sky Slate", 0xFFD1E2F5),
    LAVENDER("Lavender Mist", 0xFFE3D8F5)
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class WallpaperMode(val displayName: String) {
    SOLID("Theme"),
    SYSTEM("System"),
    CUSTOM("Photo")
}

enum class WallpaperEffect(val displayName: String) {
    AUTO("Auto"),
    LIGHT("Light"),
    DARK("Dark"),
    BLUR("Blur")
}

enum class AppIconShape(val displayName: String) {
    ORIGINAL("Original"),
    SQUIRCLE("Squircle"),
    CIRCLE("Circle"),
    ROUNDED("Rounded"),
    TEARDROP("Teardrop"),
    PEBBLE("Pill")
}

enum class ShortcutLayoutStyle(val displayName: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Square"),
    MINIMAL("Minimal"),
    PILL("Pill")
}

enum class GreetingStyle(val displayName: String) {
    FRIENDLY("Friendly"),
    MINIMAL("Minimal"),
    ENERGETIC("Warm")
}

enum class SoundMode(val label: String) {
    RING("Ring"),
    VIBRATE("Vibrate"),
    SILENT("Silent")
}

enum class TaskCategory(val displayName: String, val tintHex: Long) {
    WORK("Work", 0xFFE4B7A0),
    PERSONAL("Personal", 0xFFB8D4B2),
    HEALTH("Health", 0xFFE6B7C3),
    ERRAND("Errand", 0xFFB5CCE8)
}

enum class SearchEngine(val displayName: String, val shortName: String, val queryPrefix: String) {
    GOOGLE("Google", "Google", "https://www.google.com/search?q="),
    DUCKDUCKGO("DuckDuckGo", "DDG", "https://duckduckgo.com/?q="),
    BING("Bing", "Bing", "https://www.bing.com/search?q="),
    BRAVE("Brave", "Brave", "https://search.brave.com/search?q=");

    fun searchUrl(query: String): String =
        queryPrefix + java.net.URLEncoder.encode(query.trim(), "UTF-8")
}

enum class QuickActionType(val defaultLabel: String, val isSystemToggle: Boolean = false) {
    DISCOVER("Discover"),
    REMINDERS("Calendar"),
    MUSIC("Music"),
    MESSAGES("Messages"),
    PHONE("Phone"),
    SEARCH("Search"),
    CAMERA("Camera"),
    BROWSER("Browser"),
    MAPS("Maps"),
    CLOCK("Clock"),
    CALCULATOR("Calculator"),
    CALENDAR("Calendar"),
    SETTINGS("Settings"),
    WIFI("Wi-Fi", true),
    BLUETOOTH("Bluetooth", true),
    AIRPLANE("Airplane", true),
    DATA("Data", true),
    FLASHLIGHT("Torch", true),
    SOUND("Sound", true),
    DISPLAY("Display", true),
    BATTERY("Battery", true),
    EMPTY("Add", false),
    CUSTOM_APP("App", false)
}

@Immutable
data class QuickActionSlot(
    val slotIndex: Int,
    val type: QuickActionType,
    val customLabel: String? = null,
    val customPackage: String? = null
) {
    val label: String
        get() = customLabel?.takeIf { it.isNotBlank() } ?: type.defaultLabel

    val isEmpty: Boolean
        get() = type == QuickActionType.EMPTY
}

enum class WidgetSize(val displayName: String, val heightDp: Int) {
    COMPACT("Small", 120),
    MEDIUM("Medium", 190),
    LARGE("Tall", 270)
}

enum class IconWidgetShape(val displayName: String) {
    COOKIE_7("Cookie 7"),
    CIRCLE("Circle"),
    CLOVER_4("Clover"),
    ARCH("Arch"),
    COOKIE_9("Cookie 9"),
    SQUIRCLE("Squircle"),
    SOFT_BURST("Burst"),
    FLOWER("Flower"),
    DIAMOND("Gem"),
    PILL("Pill")
}

@Immutable
data class LauncherWidget(
    val id: String,
    val title: String,
    val appWidgetId: Int = -1,
    val size: WidgetSize = WidgetSize.MEDIUM,
    val spanX: Int = 4,
    val spanY: Int = 2,
    val cellX: Int = 0,
    val cellY: Int = 0,
    val iconPackage: String? = null,
    val iconShape: IconWidgetShape = IconWidgetShape.COOKIE_7,
    val shortcutId: String? = null
) {
    val isShortcutWidget: Boolean
        get() = !iconPackage.isNullOrBlank() && !shortcutId.isNullOrBlank()

    val isIconWidget: Boolean
        get() = !iconPackage.isNullOrBlank() && shortcutId.isNullOrBlank()

    val isExpressiveTileWidget: Boolean
        get() = !iconPackage.isNullOrBlank()
}

@Immutable
data class WidgetProviderItem(
    val provider: ComponentName,
    val label: String,
    val appPackage: String,
    val appLabel: String,
    val spanX: Int,
    val spanY: Int,
    val previewBitmap: ImageBitmap? = null,
    val iconBitmap: ImageBitmap? = null
)

@Immutable
data class WidgetProviderGroup(
    val appPackage: String,
    val appLabel: String,
    val appIconBitmap: ImageBitmap? = null,
    val widgets: List<WidgetProviderItem>
)

@Immutable
data class DiscoverSite(
    val id: String,
    val title: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis()
) {
    val host: String?
        get() = FaviconManager.extractHost(url)
}

@Immutable
data class TaskItem(
    val id: String,
    val title: String,
    val timeLabel: String,
    val sourceLabel: String = "Schedule",
    val category: TaskCategory = TaskCategory.WORK,
    val isDone: Boolean = false,
    val showInGlance: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val componentName: String,
    val iconBitmap: ImageBitmap? = null
)

@Immutable
data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val label: String,
    val iconBitmap: ImageBitmap? = null
)

@Immutable
data class DeviceStatusSnapshot(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val isWifiEnabled: Boolean = false,
    val isWifiConnected: Boolean = false,
    val isBluetoothEnabled: Boolean = false,
    val isAirplaneModeOn: Boolean = false,
    val isMobileDataOn: Boolean = false,
    val isFlashlightOn: Boolean = false,
    val isAutoBrightness: Boolean = false,
    val soundMode: SoundMode = SoundMode.RING
)

enum class SettingsDestination(
    val title: String,
    val subtitle: String,
    val keywords: String,
    val category: SettingsCategory
) {
    DEFAULT_LAUNCHER("Set as default launcher", "Make Daylight your Home app", "home default role", SettingsCategory.HOME),
    NAME("Your name on device", "Change greeting name", "profile greeting user", SettingsCategory.HOME),
    GREETING_STYLE("Greeting style", "Friendly, Minimal, Warm", "text message hello", SettingsCategory.HOME),
    SHORTCUT_LAYOUT("Layout style", "Circle, Square, Minimal, Pill", "home shortcut grid", SettingsCategory.HOME),
    HOME_ICON_SIZE("Home icon size", "Resize shortcut icons on Home", "size scale resize home shortcut", SettingsCategory.HOME),
    SHORTCUT_GRID("Shortcut grid size", "Columns and rows on Home", "3 4 5 columns rows", SettingsCategory.HOME),
    HOME_LABELS("Show labels on Home", "Toggle Home shortcut text", "label name text home", SettingsCategory.HOME),
    DISCOVER_SEARCH_ENGINE("Search engine", "Google, DuckDuckGo, Bing, Brave", "discover browser web search", SettingsCategory.DISCOVER),
    DISCOVER_GRID("Discover layout & grid", "Columns, style & labels", "discover websites shortcuts grid", SettingsCategory.DISCOVER),
    DISCOVER_SEARCH_BAR("Discover search bar", "Toggle homepage search pill", "discover bar chrome ntp", SettingsCategory.DISCOVER),
    DISCOVER_OFFLINE_ICONS("Offline website icons", "Auto-sync & refresh cached icons", "discover favicon sync offline internet", SettingsCategory.DISCOVER),
    DRAWER_LABELS("Show labels in Search", "Toggle All Apps text", "label name drawer search", SettingsCategory.ICONS),
    DRAWER_ICON_SIZE("All Apps icon size", "Resize icons in app drawer", "size scale resize drawer", SettingsCategory.ICONS),
    ICON_PACK("3rd-party icon pack", "ADW, Nova, Lawnchair themes", "theme icons lawnicons", SettingsCategory.APPEARANCE),
    ICON_SHAPE("App icon shape", "Original, Squircle, Circle, Pill", "round mask shape", SettingsCategory.ICONS),
    HIDDEN_APPS("Hidden apps", "View or restore hidden apps", "hide unhide visibility privacy", SettingsCategory.ICONS),
    WALLPAPER("Wallpaper", "Theme, System, or Photo", "background image dim scrim overlay effect blur light dark auto", SettingsCategory.APPEARANCE),
    THEME_PALETTE("Color palette", "Material You, Mono & presets", "color accent dynamic mono monochrome grayscale black white", SettingsCategory.APPEARANCE),
    APPEARANCE("Appearance mode", "System, Light, or Dark", "dark light night", SettingsCategory.APPEARANCE),
    BACKUP("Backup & Restore", "Save or restore settings, icons, widgets & sites", "backup restore export import save load file", SettingsCategory.BACKUP),
    HAPTICS("Haptic feedback", "Vibration tick on taps", "touch vibrate", SettingsCategory.SYSTEM),
    MOTION("Responsive press motion", "Fast GPU button scale", "animation speed", SettingsCategory.SYSTEM),
    RESET("Restore defaults", "Reset shortcuts, widgets & Discover", "clear reset data", SettingsCategory.SYSTEM)
}

@Immutable
data class DaylightState(
    val userName: String = "Alex",
    val hasCompletedNameSetup: Boolean = false,
    val currentTab: AppTab = AppTab.HOME,
    val themePalette: ThemePalette = ThemePalette.DYNAMIC,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val wallpaperMode: WallpaperMode = WallpaperMode.SOLID,
    val wallpaperEffect: WallpaperEffect = WallpaperEffect.AUTO,
    val wallpaperScrimAlpha: Float = 0.25f,
    val hasCustomWallpaper: Boolean = false,
    val customWallpaperBitmap: ImageBitmap? = null,
    val appIconShape: AppIconShape = AppIconShape.ORIGINAL,
    val selectedIconPackPackage: String? = null,
    val matchIconPackToTheme: Boolean = false,
    val availableIconPacks: List<IconPackInfo> = emptyList(),
    // Home shortcuts grid & labels
    val shortcutColumns: Int = 4,
    val shortcutRows: Int = 1,
    val shortcutLayoutStyle: ShortcutLayoutStyle = ShortcutLayoutStyle.CIRCLE,
    val showShortcutLabels: Boolean = true,
    val homeIconSizeDp: Int = 62,
    val shortcuts: List<QuickActionSlot> = defaultShortcuts(),
    // Discover homepage (links & offline icons — opens in current browser, NO WebView)
    val discoverSites: List<DiscoverSite> = defaultDiscoverSites(),
    val faviconMap: Map<String, ImageBitmap> = emptyMap(),
    val discoverMatchHomeLayout: Boolean = true,
    val discoverColumns: Int = 4,
    val discoverLayoutStyle: ShortcutLayoutStyle = ShortcutLayoutStyle.CIRCLE,
    val showDiscoverLabels: Boolean = true,
    val showDiscoverSearchBar: Boolean = true,
    val showDiscoverAddTile: Boolean = true,
    val autoSyncFavicons: Boolean = true,
    val discoverSearchEngine: SearchEngine = SearchEngine.GOOGLE,
    val isSyncingFavicons: Boolean = false,
    val offlineFaviconCount: Int = 0,
    // All Apps Drawer & per-app customization
    val showDrawerLabels: Boolean = true,
    val drawerIconSizeDp: Int = 50,
    val hiddenApps: Set<String> = emptySet(),
    val customAppLabels: Map<String, String> = emptyMap(),
    // pkg -> "packPkg|drawableName"
    val customAppIcons: Map<String, String> = emptyMap(),
    // Fast preloaded icons keyed by packageName for 0ms Frame-0 Home shortcut rendering!
    val priorityIconMap: Map<String, ImageBitmap> = emptyMap(),
    // Widgets (frameless invisible customizable grid)
    val widgets: List<LauncherWidget> = defaultWidgets(),
    val widgetGridColumns: Int = 4,
    val widgetGridRows: Int = 6,
    val isEditingWidgets: Boolean = false,
    val widgetGroups: List<WidgetProviderGroup> = emptyList(),
    val isLoadingWidgets: Boolean = false,
    // Greeting & motion
    val greetingStyle: GreetingStyle = GreetingStyle.FRIENDLY,
    val currentHour: Int = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY),
    val hapticsEnabled: Boolean = true,
    val responsiveMotion: Boolean = true,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val deviceStatus: DeviceStatusSnapshot = DeviceStatusSnapshot(),
    val isDefaultLauncher: Boolean = false,
    val isEditingShortcuts: Boolean = false,
    // Modal sheets & menus
    val showNameSheet: Boolean = false,
    val showSearchSheet: Boolean = false,
    val autoFocusSearchSheet: Boolean = false,
    val showSettingsSearchSheet: Boolean = false,
    val showAddWebsiteSheet: Boolean = false,
    val editingWebsite: DiscoverSite? = null,
    val activeSettingsCategory: SettingsCategory? = null,
    val showHiddenAppsSheet: Boolean = false,
    val showWidgetPickerSheet: Boolean = false,
    val showIconPackSheet: Boolean = false,
    val editingWidget: LauncherWidget? = null,
    val editingShortcutSlot: Int? = null,
    val iconPickerTargetApp: InstalledAppInfo? = null,
    val isBackupBusy: Boolean = false,
    val backupStatusMessage: String? = null,
    val backupStatusIsError: Boolean = false,
    val backupActiveOp: BackupOp = BackupOp.NONE
) {
    val totalShortcutSlots: Int
        get() = shortcutColumns * shortcutRows
}

enum class BackupOp { NONE, BACKUP, RESTORE }

fun defaultShortcuts(): List<QuickActionSlot> = listOf(
    QuickActionSlot(0, QuickActionType.DISCOVER, "Discover"),
    QuickActionSlot(1, QuickActionType.MUSIC, "Music"),
    QuickActionSlot(2, QuickActionType.MESSAGES, "Messages"),
    QuickActionSlot(3, QuickActionType.PHONE, "Phone")
)

fun defaultDiscoverSites(): List<DiscoverSite> = listOf(
    DiscoverSite(id = "site-google", title = "Google", url = "https://www.google.com"),
    DiscoverSite(id = "site-youtube", title = "YouTube", url = "https://www.youtube.com"),
    DiscoverSite(id = "site-wikipedia", title = "Wikipedia", url = "https://www.wikipedia.org"),
    DiscoverSite(id = "site-github", title = "GitHub", url = "https://github.com"),
    DiscoverSite(id = "site-reddit", title = "Reddit", url = "https://www.reddit.com"),
    DiscoverSite(id = "site-gmail", title = "Gmail", url = "https://mail.google.com"),
    DiscoverSite(id = "site-maps", title = "Maps", url = "https://maps.google.com"),
    DiscoverSite(id = "site-news", title = "News", url = "https://news.google.com")
)

fun defaultWidgets(): List<LauncherWidget> = emptyList()
