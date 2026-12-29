# Daylight Android Launcher — Handoff Guide (`HANDOFF.md`)

This document captures everything another AI or developer needs to recreate, understand, maintain, and extend **Daylight** (`com.daylight.hub`, v9.5.0).

---

## 1. Tech Stack, Frameworks, Package Versions & Folder Tree

### Build & Runtime Stack
| Component | Version / Value |
| --- | --- |
| Language | Kotlin `2.0.21` (JVM target `17`) |
| UI Framework | Jetpack Compose (Compose BOM `2024.12.01`) + Material 3 |
| Android Gradle Plugin (AGP) | `8.5.2` |
| Gradle | `8.8` |
| `compileSdk` / `targetSdk` | `35` (Android 15) |
| `minSdk` | `26` (Android 8.0) |
| `applicationId` / `namespace` | `com.daylight.hub` |
| `versionCode` / `versionName` | `17` / `"9.5.0"` |
| Release build | `isMinifyEnabled = true`, `isShrinkResources = true`, signed with `debug` signing config |
| Deliverable APK | `/home/antigravity/Daylight.apk` (`1.4M`, SHA-256 `6e17694f5ef49ca9feea1b2af495ee6860950d05ef0f05c992cb591266812a4d`) |

### Dependencies (`app/build.gradle.kts`)
```kotlin
val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
implementation(composeBom)
androidTestImplementation(composeBom)

implementation("androidx.core:core-ktx:1.15.0")
implementation("androidx.activity:activity-compose:1.9.3")
implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

implementation("androidx.compose.ui:ui")
implementation("androidx.compose.ui:ui-graphics")
implementation("androidx.compose.ui:ui-tooling-preview")
implementation("androidx.compose.animation:animation")
implementation("androidx.compose.foundation:foundation")
implementation("androidx.compose.material3:material3")
implementation("androidx.compose.material:material-icons-extended")

debugImplementation("androidx.compose.ui:ui-tooling")
```
No third-party networking, JSON, database, or WebView libraries are used. Networking uses `java.net.HttpURLConnection`; JSON uses `org.json`; persistence uses `SharedPreferences` + local files under `filesDir`.

### Complete Project File Tree (`/home/antigravity/daylight-launcher`)
Every non-build, non-cache file in the project:
```text
/home/antigravity/daylight-launcher/
├── build.gradle.kts
├── gradle.properties
├── local.properties
├── settings.gradle.kts
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/daylight/hub/
        │   ├── MainActivity.kt
        │   ├── data/
        │   │   ├── DeviceHelper.kt
        │   │   ├── FaviconManager.kt
        │   │   ├── IconPackManager.kt
        │   │   ├── Models.kt
        │   │   ├── PreferencesRepository.kt
        │   │   ├── SearchSuggestionsHelper.kt
        │   │   └── SystemStatusMonitor.kt
        │   └── ui/
        │       ├── DaylightViewModel.kt
        │       ├── components/
        │       │   ├── DaylightSheetOverlay.kt
        │       │   ├── ExpressiveComponents.kt
        │       │   └── LongPressAppWidgetHost.kt
        │       ├── screens/
        │       │   ├── DiscoverScreen.kt
        │       │   ├── HomeScreen.kt
        │       │   ├── SettingsScreen.kt
        │       │   └── WidgetsScreen.kt
        │       ├── sheets/
        │       │   ├── DiscoverSheets.kt
        │       │   ├── ModalSheets.kt
        │       │   └── SettingsCategorySheets.kt
        │       └── theme/
        │           └── Theme.kt
        └── res/
            ├── drawable/
            │   ├── ic_launcher_foreground.xml
            │   └── ic_launcher_monochrome.xml
            ├── mipmap-anydpi-v26/
            │   ├── ic_launcher.xml
            │   └── ic_launcher_round.xml
            ├── values/
            │   ├── colors.xml
            │   ├── strings.xml
            │   └── themes.xml
            ├── values-night/
            │   └── themes.xml
            └── xml/
                └── file_paths.xml
```

---

## 2. Screens, User Flows, Actions, Edge Cases & Visual Design

### Global Navigation & Shell (`MainActivity.kt`)
- Acts as a real Android `HOME` launcher (`android.intent.category.HOME`, `DEFAULT`), excluded from Recent Apps (`excludeFromRecents="true"`).
- Always returns to `AppTab.HOME` when switching back from another app, pressing Home, or locking/unlocking the device.
- Uses a bounded `HorizontalPager` (no infinite scroll) across 4 tabs: **`Home` | `Widgets` | `Discover` | `Settings`**.
- Synced with a flat, Material You **`FloatingPillFooter`** whose circular action button is context-aware:
  - **Home / Settings:** Search icon → opens App Drawer (Home) or focuses Settings search (Settings).
  - **Widgets / Discover:** `+` icon → opens Widget Selector (Widgets) or Add Website sheet (Discover).
- Keyboard never opens automatically when launching the app or switching tabs; it only opens when the user explicitly taps a search input or a search button.
- No in-app notification/toast/snackbar spam system (`statusMessage` / `Snackbar` completely removed).

### 1. Home Screen (`HomeScreen.kt`)
- **Header:** Live, time-based greeting driven by device clock (`ACTION_TIME_TICK`, `ACTION_TIME_CHANGED`, `ACTION_TIMEZONE_CHANGED`, plus lifecycle resume hooks):
  - `05:00–11:59` → Morning
  - `12:00–16:59` → Afternoon
  - `17:00–20:59` → Evening
  - `21:00–04:59` → Night
  - Displays optional user-configured device name.
- **Shortcut Grid:** Customizable `3–5` columns, `1–4` rows. Supports both installed apps and system quick-action toggles (Torch, Wi-Fi, Bluetooth, Airplane Mode, Mobile Data, 3-mode Sound `Ring / Vibrate / Silent`, Auto-Brightness, Battery, Clock).
- **Icon Shapes:** `CIRCLE`, `SQUIRCLE`, `MINIMAL`, `PILL`. Full app icons shown without unwanted background boxes.
- **Theme-Aware Toggle Colors:** Every shortcut toggle uses consistent theme-derived tokens:
  - Active/ON: `toggleActiveBg` / `toggleActiveIcon`
  - Default/OFF: `toggleInactiveBg` / `toggleInactiveIcon`
- **Live System Status (`SystemStatusMonitor.kt`):** Automatically tracks and reflects real system state even when changed outside the launcher.
- **Sound Toggle:** Cycles `Ring → Vibrate → Silent` without turning on Do Not Disturb (uses `ACCESS_NOTIFICATION_POLICY` only when required to set ringer mode to silent).
- **Clock Shortcut:** Opens the device's Clock app reliably.
- **Edit Mode:** Long-pressing an icon enters edit mode to rearrange (drag-and-drop), add, or remove icons. `verticalScroll` is enabled so all 4 rows and all labels remain visible regardless of row count.
- **Swipe Up:** Opens the App Drawer (`SearchAppDrawerSheet`) with a 1:1 pull-up gesture synced with the launcher's smooth transition physics.

### 2. Widgets Screen (`WidgetsScreen.kt` + `LongPressAppWidgetHost.kt`)
- Permanent `"Widgets"` header (not editable).
- **Invisible Grid:** Fixed `4` columns, infinite rows. Normal mode stops scrolling at the bottom of the last widget.
- **Spacing:** `WIDGET_BORDER_INSET = 2.dp` inside allocated grid cells, no unnecessary background cards or borders.
- **Widget Addition:** Initially placed at the provider's original `AppWidgetProviderInfo` default size via `DeviceHelper.defaultWidgetSpan`.
- **Editing Mode:** Long-pressing any widget (intercepted by `LongPressAppWidgetHost` / `LongPressAppWidgetHostView`) enters edit mode. Users can reposition and resize widgets while respecting provider `RESIZE_HORIZONTAL`/`VERTICAL`, `minResize*`, and (API 31+) `maxResize*` constraints.
- **Configure Action:** Provider-native settings button is only shown for widgets that actually expose a configuration activity (`reconfigureWidgetLauncher`).
- **Widget Selector (`ModalSheets.kt`):** Uses widget previews, groups multiple widgets from the same app under a collapsible drop-down, and uses `DaylightSheetOverlay`.

### 3. Discover Screen (`DiscoverScreen.kt` + `DiscoverSheets.kt`)
- Chrome New-Tab-Page style homepage — **NO WebView or embedded browser**. Tapping any website opens it in the user's default external browser.
- **Saved Websites Grid:** Matches Home icon size and layout by default. Website icons show full icons with a subtle background only behind the icon for transparent favicons. Favicons are cached offline in `filesDir/discover_favicons/` (`FaviconManager.kt`).
- **Search Bar:** Inline non-focusable pill until explicitly tapped. Placeholder dynamically reads `"Search [selected search engine]"`. No microphone icon.
- **Search Suggestions Overlay:** Live OpenSearch suggestions rendered in a **fully opaque** overlay (`surfaceContainerHigh`) floating above the saved websites (never pushes them down).
- **Footer `+` Button:** Opens the Add Website dialog directly (no intermediate FAB menu).

### 4. Settings Screen (`SettingsScreen.kt` + `SettingsCategorySheets.kt`)
- Clean, categorized Material You layout (no noisy sub-labels under top titles).
- Search button filters settings and auto-focuses the input when tapped.
- Categories cover: Theme & Colors, Home Grid & Labels, App Drawer (icon resize, labels), Icon Packs (3rd-party icon pack picker), Discover (search engine selection & settings), Device Name, and Default Home Launcher toggle.

### 5. App Drawer & Long-Press Menu (`ModalSheets.kt`)
- **App Drawer (`SearchAppDrawerSheet`):** In-window GPU-accelerated overlay.
  - Searches installed apps only (never websites), placeholder `"Search Apps"`, no mic icon.
  - Resizable icons (all apps drawer only) and optional label toggle.
  - Smooth pull-up to open and scroll-to-top downward swipe dismissal (`rememberTopPullDismissModifier`). Normal scrolling inside the drawer never dismisses it.
- **Overhaul-style `AppContextMenuDialog`:** Long-pressing an app opens a rounded, themed dialog featuring:
  - Editable app icon (supports 3rd-party icon packs, applied to both Home and App Drawer).
  - APK badge share action (via `FileProvider` using `res/xml/file_paths.xml`).
  - Native **Uninstall** action using `ACTION_DELETE` / `ACTION_UNINSTALL_PACKAGE` fallback (`REQUEST_DELETE_PACKAGES`).
  - 4 quick action icons (App Info, etc.).
  - Flush list of Android App Shortcuts (if the app provides any) with a 4-dot trailing icon.

### 6. Unified Sheet Overlay (`DaylightSheetOverlay.kt`)
- Replaced every Material `ModalBottomSheet` across `ModalSheets.kt`, `DiscoverSheets.kt`, and `SettingsCategorySheets.kt`.
- Rules:
  - Normal scrolling inside any sheet **never** dismisses it.
  - Tapping the outside scrim dismisses it.
  - Swiping down on the top handle bar dismisses it.
  - Back button dismisses it.
  - For App Drawer and Widget Selector, an additional fresh downward drag when scrolled to the very top smoothly lowers and dismisses the overlay.

### Visual System (`ui/theme/Theme.kt`)
- **Themes:** `DYNAMIC` (Android 12+ Material You wallpaper colors), `WARM_CREAM`, `SAGE`, `ROSE`, `SKY`, `LAVENDER` — each with light and dark palettes and full `surfaceContainer*`, `surfaceVariant`, `outline`, and `outlineVariant` tokens.
- **Typography:** Material 3 expressive defaults with consistent contrast across light/dark modes (no dark-on-dark or white-on-white inputs).
- **Motion:** Subtle, responsive GPU-accelerated spring/tween transitions without jank or flicker.

---

## 3. Data Models, Persistence, API Routes & Permissions

### Data Models (`data/Models.kt`) & Persistence (`data/PreferencesRepository.kt`)
All launcher state is persisted locally in `SharedPreferences` (as primitives and JSON strings via `org.json`) and cached favicons under `filesDir/discover_favicons/`. State survives app restarts and device reboots:
- **User & UI Settings:** Device name, active theme preset (`DYNAMIC`, `WARM_CREAM`, `SAGE`, `ROSE`, `SKY`, `LAVENDER`), dark/light mode preference, Home grid columns (`3–5`), Home grid rows (`1–4`), icon shape (`CIRCLE`/`SQUIRCLE`/`MINIMAL`/`PILL`), show labels (Home / Search), App Drawer icon size, active 3rd-party icon pack package, selected Discover search engine.
- **Home Shortcuts:** Ordered JSON list of app shortcuts (package name, component, optional custom icon pack drawable override) and system toggles (type, position).
- **Widgets:** JSON list of placed `AppWidget` entries (`appWidgetId`, `provider`, grid `col`, `row`, `colSpan`, `rowSpan`).
- **Discover Websites:** JSON list of saved sites (`id`, `title`, `url`, cached favicon filename).

### External Network Endpoints (No Backend Server)
- **Web Search Suggestions (`SearchSuggestionsHelper.kt`):** Queries the selected search engine's OpenSearch/autocomplete HTTP endpoint using `HttpURLConnection` (no API keys required).
- **Favicons (`FaviconManager.kt`):** Fetches site favicon candidates over HTTPS and caches them to `filesDir/discover_favicons/` for offline use.
- **Search / Navigation:** Launches external browser intents (`ACTION_VIEW`) with the target URL or search query.

### Android Permissions & Queries (`AndroidManifest.xml`)
- `REQUEST_DELETE_PACKAGES` — required for native app uninstallation.
- `ACCESS_NOTIFICATION_POLICY` — used to switch ringer to Silent mode.
- `SET_ALARM` — clock/alarm shortcut integration.
- `INTERNET` & `ACCESS_NETWORK_STATE` — Discover search suggestions & favicon caching.
- `ACCESS_WIFI_STATE` — live Wi-Fi status display.
- `BLUETOOTH` (`maxSdkVersion="30"`) — legacy Bluetooth status display.
- `<queries>` — package visibility for installed apps, browsers, and 3rd-party icon packs.
- **No auth layer / no user accounts / no backend database.**

---

## 4. Environment Variables

Names only (no secrets or API keys required):
- `ANDROID_HOME` — path to Android SDK (with platform `android-35` and build-tools)
- `JAVA_HOME` — path to JDK 17
- *(Optional in offline/mirror environments)* Gradle init script path passed via `--init-script` (in this VM: `/home/antigravity/.gemini/jetski/brain/v1/default/jetski_remote_agents_3p_devbox/421e6c0e-1515-4d53-af35-11d4636ad606/scratch/mirror-init.gradle`).

---

## 5. Status: Finished, Half-Built & Recommended Next Edits

### Finished (v9.5.0)
- Complete `HOME` launcher lifecycle, Recent Apps exclusion, return-to-Home behavior.
- All 4 tabs (`Home`, `Widgets`, `Discover`, `Settings`) + `FloatingPillFooter`.
- Live time-based greetings, Home edit mode (all 4 rows & labels visible), theme-aware shortcut toggles, live `SystemStatusMonitor`, 3-mode Sound without DND, Clock shortcut.
- 4-column infinite-row invisible widget grid, `2.dp` inset, long-press edit mode, provider-original default sizing, provider-native configure action.
- Zero-WebView Discover homepage, opaque search suggestions overlay, dynamic search placeholder, offline favicon cache.
- Unified `DaylightSheetOverlay` across all sheets, App Drawer scroll-to-top dismissal, Overhaul-style `AppContextMenuDialog`, native Uninstall, icon pack editing.
- R8-minified, shrunk, signed release APK verified at `/home/antigravity/Daylight.apk`.

### Half-Built / Minor Cleanup
- **`WidgetEditSheet` in `ModalSheets.kt`:** Unused legacy sheet left over from earlier widget editing iterations.
- **Automated Tests:** No unit tests or instrumented UI tests exist yet; this VM has no attached Android emulator/device, so runtime verification must be done on a physical device or emulator.
- **Two harmless deprecation warnings:**
  - `SOFT_INPUT_ADJUST_RESIZE` (kept intentionally for API 26–29 compatibility).
  - `ACTION_UNINSTALL_PACKAGE` (kept as fallback in `uninstallApp`).

### Suggested Next Edits
1. Remove unused `WidgetEditSheet` from `ModalSheets.kt` to reduce dead code.
2. Add a release signing config (keystore via env vars) before publishing outside debug testing.
3. Add unit tests for greeting time-range calculation, `DeviceHelper.defaultWidgetSpan`, and `PreferencesRepository` JSON serialization.
4. Test on a physical Android 12–15 device: verify gesture navigation with the App Drawer pull-up/down, widget resizing with diverse providers (e.g., Pinterest, Clock, Keep), and Silent mode behavior on OEM skins.

---

## 6. Commands to Install, Run Locally & Build

### Prerequisites
- JDK `17`
- Android SDK with `platforms;android-35` and `build-tools;35.0.0` (configured via `ANDROID_HOME` or `local.properties`)
- Gradle `8.8` (installed on PATH or via wrapper)

### Build Release APK (Online)
```bash
cd /home/antigravity/daylight-launcher
gradle assembleRelease
```

### Build Release APK (This VM's Offline Mirror)
```bash
gradle -p /home/antigravity/daylight-launcher \
  --init-script /home/antigravity/.gemini/jetski/brain/v1/default/jetski_remote_agents_3p_devbox/421e6c0e-1515-4d53-af35-11d4636ad606/scratch/mirror-init.gradle \
  --offline assembleRelease
cp /home/antigravity/daylight-launcher/app/build/outputs/apk/release/app-release.apk /home/antigravity/Daylight.apk
```

### Verify & Install on a Connected Device/Emulator
```bash
# Inspect APK metadata
aapt2 dump badging /home/antigravity/Daylight.apk | head -n 5

# Verify signature
apksigner verify --verbose /home/antigravity/Daylight.apk

# Install & launch via adb
adb install -r /home/antigravity/Daylight.apk
adb shell am start -n com.daylight.hub/.MainActivity
```
