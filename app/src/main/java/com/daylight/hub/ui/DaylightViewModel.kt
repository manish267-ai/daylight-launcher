package com.daylight.hub.ui

import android.app.Application
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.daylight.hub.data.AppIconShape
import com.daylight.hub.data.AppTab
import com.daylight.hub.data.BackupManager
import com.daylight.hub.data.DaylightState
import com.daylight.hub.data.DeviceHelper
import com.daylight.hub.data.DiscoverSite
import com.daylight.hub.data.FaviconManager
import com.daylight.hub.data.GreetingStyle
import com.daylight.hub.data.IconPackManager
import com.daylight.hub.data.IconTintColors
import com.daylight.hub.data.IconWidgetShape
import com.daylight.hub.data.InstalledAppInfo
import com.daylight.hub.data.LauncherWidget
import com.daylight.hub.data.PreferencesRepository
import com.daylight.hub.data.QuickActionSlot
import com.daylight.hub.data.QuickActionType
import com.daylight.hub.data.SearchEngine
import com.daylight.hub.data.SettingsCategory
import com.daylight.hub.data.ShortcutLayoutStyle
import com.daylight.hub.data.SoundMode
import com.daylight.hub.data.ThemeMode
import com.daylight.hub.data.ThemePalette
import com.daylight.hub.data.WallpaperMode
import com.daylight.hub.data.WidgetSize
import com.daylight.hub.data.defaultDiscoverSites
import com.daylight.hub.data.defaultShortcuts
import com.daylight.hub.data.defaultWidgets
import com.daylight.hub.ui.theme.resolveIconPresetColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sign

private const val FIXED_WIDGET_COLUMNS = 4

private fun rectsOverlap(
    aX: Int, aY: Int, aW: Int, aH: Int,
    bX: Int, bY: Int, bW: Int, bH: Int
): Boolean = aX < bX + bW && aX + aW > bX && aY < bY + bH && aY + aH > bY

internal fun isValidWidgetLayout(
    widgets: List<LauncherWidget>,
    cols: Int = FIXED_WIDGET_COLUMNS,
    maxRows: Int = 256
): Boolean {
    for (i in widgets.indices) {
        val a = widgets[i]
        if (a.spanX < 1 || a.spanX > cols || a.spanY < 1 || a.spanY > 12) return false
        if (a.cellX < 0 || a.cellX + a.spanX > cols) return false
        if (a.cellY < 0 || a.cellY + a.spanY > maxRows) return false
        for (j in i + 1 until widgets.size) {
            val b = widgets[j]
            if (rectsOverlap(a.cellX, a.cellY, a.spanX, a.spanY, b.cellX, b.cellY, b.spanX, b.spanY)) {
                return false
            }
        }
    }
    return true
}

/**
 * Pure, deterministic, overlap-free layout solver for live widget rearrangement previews.
 * Always solves relative to [originalWidgets] so dragging across a neighbor and continuing
 * smoothly restores that neighbor to its original spot.
 *
 * Returns null if no valid overlap-free arrangement fits within grid bounds.
 */
internal fun solveWidgetLayout(
    originalWidgets: List<LauncherWidget>,
    activeWidgetId: String,
    targetCellX: Int,
    targetCellY: Int,
    targetSpanX: Int,
    targetSpanY: Int,
    cols: Int = FIXED_WIDGET_COLUMNS
): List<LauncherWidget>? {
    val activeOrig = originalWidgets.find { it.id == activeWidgetId } ?: return null
    val tw = targetSpanX.coerceIn(1, cols)
    val th = targetSpanY.coerceIn(1, 12)
    val tx = targetCellX.coerceIn(0, (cols - tw).coerceAtLeast(0))
    val ty = targetCellY.coerceAtLeast(0)

    val origBottom = originalWidgets.maxOfOrNull { it.cellY + it.spanY } ?: 0
    val maxRows = maxOf(origBottom + th + 16, ty + th + 12, 48)
    if (ty + th > maxRows) return null

    val activePlaced = activeOrig.copy(cellX = tx, cellY = ty, spanX = tw, spanY = th)
    val others = originalWidgets.filter { it.id != activeWidgetId }

    // Fast path: if active widget doesn't collide with any neighbor and neighbors are valid, keep everyone still.
    val fastPath = originalWidgets.map { if (it.id == activeWidgetId) activePlaced else it }
    if (isValidWidgetLayout(fastPath, cols, maxRows)) {
        return fastPath
    }

    val dragDirX = (tx + tw / 2f) - (activeOrig.cellX + activeOrig.spanX / 2f)
    val dragDirY = (ty + th / 2f) - (activeOrig.cellY + activeOrig.spanY / 2f)

    fun overlapsAny(list: List<LauncherWidget>, x: Int, y: Int, w: Int, h: Int): Boolean =
        list.any { rectsOverlap(x, y, w, h, it.cellX, it.cellY, it.spanX, it.spanY) }

    fun layoutCost(candidate: List<LauncherWidget>): Float {
        val byOrig = originalWidgets.associateBy { it.id }
        var total = 0f
        for (w in candidate) {
            if (w.id == activeWidgetId) continue
            val orig = byOrig[w.id] ?: continue
            val dist = abs(w.cellX - orig.cellX) + abs(w.cellY - orig.cellY)
            if (dist > 0) total += dist + 0.5f
        }
        return total
    }

    fun restoreOrder(placed: List<LauncherWidget>): List<LauncherWidget> {
        val byId = placed.associateBy { it.id }
        return originalWidgets.mapNotNull { byId[it.id] }
    }

    // Strategy A: Keep unaffected widgets anchored; shift only colliding widgets to nearest open space.
    fun solveMinimalNearest(): List<LauncherWidget>? {
        val placed = mutableListOf(activePlaced)
        val displaced = mutableListOf<LauncherWidget>()
        for (w in others.sortedWith(compareBy({ it.cellY }, { it.cellX }))) {
            val sx = w.spanX.coerceIn(1, cols)
            val sy = w.spanY.coerceIn(1, 12)
            val cx = w.cellX.coerceIn(0, (cols - sx).coerceAtLeast(0))
            val cy = w.cellY.coerceAtLeast(0)
            val normalized = w.copy(cellX = cx, cellY = cy, spanX = sx, spanY = sy)
            if (!overlapsAny(placed, cx, cy, sx, sy)) {
                placed.add(normalized)
            } else {
                displaced.add(normalized)
            }
        }

        val targetCx = tx + tw / 2f
        val targetCy = ty + th / 2f
        val orderedDisplaced = displaced.sortedBy {
            abs((it.cellX + it.spanX / 2f) - targetCx) + abs((it.cellY + it.spanY / 2f) - targetCy)
        }

        for (w in orderedDisplaced) {
            var bestX = -1
            var bestY = -1
            var bestScore = Float.MAX_VALUE
            val maxCol = (cols - w.spanX).coerceAtLeast(0)
            val maxRow = (maxRows - w.spanY).coerceAtLeast(0)
            val searchLimitRow = minOf(maxRow, maxOf(ty + th + 10, w.cellY + w.spanY + 10, origBottom + 6))

            for (cy in 0..searchLimitRow) {
                for (cx in 0..maxCol) {
                    if (overlapsAny(placed, cx, cy, w.spanX, w.spanY)) continue
                    val dx = cx - w.cellX
                    val dy = cy - w.cellY
                    var score = abs(dx) * 1.12f + abs(dy) + cy * 0.01f
                    // Prefer pushing opposite to the drag direction (clean swaps into vacated space)
                    if (dragDirY != 0f && dy.sign.toFloat() == (-dragDirY).sign) score -= 0.45f
                    if (dragDirX != 0f && dx.sign.toFloat() == (-dragDirX).sign) score -= 0.35f
                    if (rectsOverlap(cx, cy, w.spanX, w.spanY, activeOrig.cellX, activeOrig.cellY, activeOrig.spanX, activeOrig.spanY)) {
                        score -= 0.25f
                    }
                    if (score < bestScore) {
                        bestScore = score
                        bestX = cx
                        bestY = cy
                    }
                }
            }
            if (bestX < 0 || bestY < 0) return null
            placed.add(w.copy(cellX = bestX, cellY = bestY))
        }

        val ordered = restoreOrder(placed)
        return ordered.takeIf { it.size == originalWidgets.size && isValidWidgetLayout(it, cols, maxRows) }
    }

    // Strategy B: Cascade vertical push-down preserving column alignment whenever possible.
    fun solveCascadePush(): List<LauncherWidget>? {
        val placed = mutableListOf(activePlaced)
        val sortedOthers = others.sortedWith(compareBy({ it.cellY }, { it.cellX }))
        for (w in sortedOthers) {
            val sx = w.spanX.coerceIn(1, cols)
            val sy = w.spanY.coerceIn(1, 12)
            val cx = w.cellX.coerceIn(0, (cols - sx).coerceAtLeast(0))
            val maxRow = (maxRows - sy).coerceAtLeast(0)
            var foundY = -1
            for (tryY in w.cellY.coerceAtLeast(0)..maxRow) {
                if (!overlapsAny(placed, cx, tryY, sx, sy)) {
                    foundY = tryY
                    break
                }
            }
            if (foundY >= 0) {
                placed.add(w.copy(cellX = cx, cellY = foundY, spanX = sx, spanY = sy))
            } else {
                var placedAlt = false
                val maxCol = (cols - sx).coerceAtLeast(0)
                outer@ for (tryY in 0..maxRow) {
                    for (tryX in 0..maxCol) {
                        if (!overlapsAny(placed, tryX, tryY, sx, sy)) {
                            placed.add(w.copy(cellX = tryX, cellY = tryY, spanX = sx, spanY = sy))
                            placedAlt = true
                            break@outer
                        }
                    }
                }
                if (!placedAlt) return null
            }
        }
        val ordered = restoreOrder(placed)
        return ordered.takeIf { it.size == originalWidgets.size && isValidWidgetLayout(it, cols, maxRows) }
    }

    val candidateA = solveMinimalNearest()
    val candidateB = solveCascadePush()
    return when {
        candidateA != null && candidateB != null ->
            if (layoutCost(candidateA) <= layoutCost(candidateB)) candidateA else candidateB
        candidateA != null -> candidateA
        else -> candidateB
    }
}

class DaylightViewModel(application: Application) : AndroidViewModel(application) {
    val repository = PreferencesRepository(application.applicationContext)

    private val _state: MutableStateFlow<DaylightState>
    val state: StateFlow<DaylightState>

    private var lastSystemDark: Boolean? = null

    private fun activeIconTint(s: DaylightState): IconTintColors? {
        if (!s.matchIconPackToTheme) return null
        return resolveIconPresetColors(getApplication(), s.themePalette, s.themeMode)
    }

    init {
        val ctx = application.applicationContext
        val initial = repository.loadState()
        val initialTint = activeIconTint(initial)
        val priorityPkgs = initial.shortcuts.mapNotNull { it.customPackage }.toSet()
        // Synchronously preload Home shortcut icons from fast disk cache (<2ms!) so Frame 0 has ZERO flash!
        val preloadedIcons = DeviceHelper.preloadPriorityIconsSync(
            context = ctx,
            iconPackPackage = initial.selectedIconPackPackage,
            priorityPackages = priorityPkgs,
            customAppIcons = initial.customAppIcons,
            iconTint = initialTint
        )
        // Synchronously preload offline-saved Discover favicons for instant display!
        val preloadedFavicons = FaviconManager.preloadFaviconsSync(ctx, initial.discoverSites)
        val offlineCount = FaviconManager.countSavedIcons(ctx, initial.discoverSites)
        val initialStatus = DeviceHelper.readDeviceStatus(ctx)
        _state = MutableStateFlow(
            initial.copy(
                priorityIconMap = preloadedIcons,
                faviconMap = preloadedFavicons,
                offlineFaviconCount = offlineCount,
                deviceStatus = initialStatus
            )
        )
        state = _state.asStateFlow()

        refreshInstalledApps()
        refreshIconPacks()
        loadCustomWallpaperIfPresent()
    }

    private var refreshAppsJob: Job? = null

    fun refreshInstalledApps(forceClearCache: Boolean = false) {
        refreshAppsJob?.cancel()
        refreshAppsJob = viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            if (forceClearCache) DeviceHelper.clearIconCache(ctx)
            if (!isActive) return@launch
            val current = _state.value
            val packPkg = current.selectedIconPackPackage
            val tint = activeIconTint(current)
            val priorityPkgs = current.shortcuts.mapNotNull { it.customPackage }.toSet()
            DeviceHelper.loadInstalledAppsProgressive(
                context = ctx,
                iconPackPackage = packPkg,
                priorityPackages = priorityPkgs,
                customAppIcons = current.customAppIcons,
                iconTint = tint,
                onBatchReady = { batch ->
                    if (!isActive) return@loadInstalledAppsProgressive
                    val newPriority = if (priorityPkgs.isEmpty()) emptyMap() else {
                        batch.filter { priorityPkgs.contains(it.packageName) && it.iconBitmap != null }
                            .associate { it.packageName to it.iconBitmap!! }
                    }
                    _state.update { s ->
                        s.copy(
                            installedApps = batch,
                            priorityIconMap = if (newPriority.isNotEmpty()) s.priorityIconMap + newPriority else s.priorityIconMap
                        )
                    }
                }
            )
        }
    }

    fun refreshIconPacks() {
        viewModelScope.launch(Dispatchers.IO) {
            val packs = runCatching { IconPackManager.discoverIconPacks(getApplication()) }
                .getOrDefault(emptyList())
            _state.update { it.copy(availableIconPacks = packs) }
        }
    }

    fun loadWidgetProviders(appWidgetManager: AppWidgetManager) {
        if (_state.value.isLoadingWidgets) return
        viewModelScope.launch(Dispatchers.IO) {
            _state.update { it.copy(isLoadingWidgets = true) }
            val groups = runCatching {
                DeviceHelper.loadWidgetGroups(getApplication(), appWidgetManager)
            }.getOrDefault(emptyList())
            _state.update { it.copy(widgetGroups = groups, isLoadingWidgets = false) }
        }
    }

    fun refreshDeviceStatus() {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val status = DeviceHelper.readDeviceStatus(ctx)
            val isDefault = DeviceHelper.isDefaultLauncher(ctx)
            _state.update { it.copy(deviceStatus = status, isDefaultLauncher = isDefault) }
        }
    }

    fun updateDeviceStatus(status: com.daylight.hub.data.DeviceStatusSnapshot) {
        _state.update { current ->
            if (current.deviceStatus == status) current else current.copy(deviceStatus = status)
        }
    }

    fun setFlashlightState(on: Boolean) {
        _state.update { it.copy(deviceStatus = it.deviceStatus.copy(isFlashlightOn = on)) }
    }

    fun setSoundMode(mode: SoundMode) {
        _state.update { it.copy(deviceStatus = it.deviceStatus.copy(soundMode = mode)) }
    }

    private fun loadCustomWallpaperIfPresent() {
        viewModelScope.launch(Dispatchers.IO) {
            val bmp = DeviceHelper.loadBitmapFromFile(repository.customWallpaperFile)
            _state.update { it.copy(hasCustomWallpaper = bmp != null, customWallpaperBitmap = bmp) }
        }
    }

    fun setCustomWallpaperFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val bmp = DeviceHelper.copyCustomWallpaper(getApplication(), uri, repository.customWallpaperFile)
            if (bmp != null) {
                repository.saveWallpaperMode(WallpaperMode.CUSTOM)
                _state.update {
                    it.copy(
                        wallpaperMode = WallpaperMode.CUSTOM,
                        hasCustomWallpaper = true,
                        customWallpaperBitmap = bmp
                    )
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        if (_state.value.currentTab != tab) {
            _state.update { it.copy(currentTab = tab) }
        }
    }

    fun openNameSheet() = _state.update { it.copy(showNameSheet = true) }

    fun dismissNameSheet() {
        _state.update { current ->
            if (!current.hasCompletedNameSetup) repository.saveUserName(current.userName, completedSetup = true)
            current.copy(showNameSheet = false, hasCompletedNameSetup = true)
        }
    }

    fun saveUserName(newName: String) {
        val cleaned = newName.trim().ifEmpty { "Friend" }
        repository.saveUserName(cleaned, completedSetup = true)
        _state.update { it.copy(userName = cleaned, hasCompletedNameSetup = true, showNameSheet = false) }
    }

    fun setThemePalette(palette: ThemePalette) {
        repository.savePalette(palette)
        val shouldRefresh = _state.value.matchIconPackToTheme &&
            (!_state.value.selectedIconPackPackage.isNullOrBlank() || _state.value.customAppIcons.isNotEmpty())
        _state.update { it.copy(themePalette = palette) }
        if (shouldRefresh) refreshInstalledApps(forceClearCache = false)
    }

    fun setThemeMode(mode: ThemeMode) {
        repository.saveThemeMode(mode)
        val shouldRefresh = _state.value.matchIconPackToTheme &&
            (!_state.value.selectedIconPackPackage.isNullOrBlank() || _state.value.customAppIcons.isNotEmpty())
        _state.update { it.copy(themeMode = mode) }
        if (shouldRefresh) refreshInstalledApps(forceClearCache = false)
    }

    fun setMatchIconPackToTheme(enabled: Boolean) {
        repository.saveMatchIconPackToTheme(enabled)
        val hasPackIcons = !_state.value.selectedIconPackPackage.isNullOrBlank() || _state.value.customAppIcons.isNotEmpty()
        _state.update { it.copy(matchIconPackToTheme = enabled) }
        if (hasPackIcons) refreshInstalledApps(forceClearCache = false)
    }

    fun onSystemDarkChanged(isDark: Boolean) {
        val prev = lastSystemDark
        lastSystemDark = isDark
        if (prev != null && prev != isDark) {
            val s = _state.value
            if (s.matchIconPackToTheme && s.themeMode == ThemeMode.SYSTEM &&
                (!s.selectedIconPackPackage.isNullOrBlank() || s.customAppIcons.isNotEmpty())
            ) {
                refreshInstalledApps(forceClearCache = false)
            }
        }
    }

    fun setWallpaperMode(mode: WallpaperMode) {
        repository.saveWallpaperMode(mode)
        _state.update { it.copy(wallpaperMode = mode) }
    }

    fun setWallpaperEffect(effect: com.daylight.hub.data.WallpaperEffect) {
        repository.saveWallpaperEffect(effect)
        _state.update { it.copy(wallpaperEffect = effect) }
    }

    fun setWallpaperScrim(alpha: Float) {
        val clamped = alpha.coerceIn(0f, 1f)
        repository.saveWallpaperScrim(clamped)
        _state.update { it.copy(wallpaperScrimAlpha = clamped) }
    }

    fun setAppIconShape(shape: AppIconShape) {
        repository.saveIconShape(shape)
        _state.update { it.copy(appIconShape = shape) }
    }

    fun openIconPackSheet() {
        refreshIconPacks()
        _state.update { it.copy(showIconPackSheet = true) }
    }

    fun dismissIconPackSheet() = _state.update { it.copy(showIconPackSheet = false) }

    fun selectIconPack(packageName: String?) {
        repository.saveIconPack(packageName)
        _state.update { current ->
            val retainedPriority = current.priorityIconMap.filterKeys { current.customAppIcons.containsKey(it) }
            current.copy(
                selectedIconPackPackage = packageName,
                priorityIconMap = retainedPriority,
                showIconPackSheet = false
            )
        }
        refreshInstalledApps(forceClearCache = false)
    }

    // Per-app custom icon picker (updates BOTH Home shortcuts and All Apps drawer instantly!)
    fun openIconPickerForApp(app: InstalledAppInfo) {
        refreshIconPacks()
        _state.update { it.copy(iconPickerTargetApp = app) }
    }

    fun dismissIconPicker() = _state.update { it.copy(iconPickerTargetApp = null) }

    fun setCustomAppIcon(appPackage: String, packPackage: String?, drawableName: String?) {
        val customSpec = if (!packPackage.isNullOrBlank() && !drawableName.isNullOrBlank()) {
            "$packPackage|$drawableName"
        } else null

        refreshAppsJob?.cancel()
        viewModelScope.launch(Dispatchers.IO) {
            var latestCustomMap: Map<String, String> = emptyMap()
            var selectedPack: String? = null
            var targetCmp: String? = null
            var tintSnapshot: IconTintColors? = null
            _state.update { current ->
                val updatedMap = current.customAppIcons.toMutableMap()
                if (customSpec == null) updatedMap.remove(appPackage) else updatedMap[appPackage] = customSpec
                latestCustomMap = updatedMap
                selectedPack = current.selectedIconPackPackage
                targetCmp = current.installedApps.find { it.packageName == appPackage }?.componentName
                tintSnapshot = activeIconTint(current)
                current.copy(customAppIcons = updatedMap, iconPickerTargetApp = null)
            }
            repository.saveCustomAppIcons(latestCustomMap)

            val newBmp = DeviceHelper.applySingleCustomIcon(
                context = getApplication(),
                appPackage = appPackage,
                customSpec = customSpec,
                iconPackPackage = selectedPack,
                componentName = targetCmp,
                iconTint = tintSnapshot
            )
            _state.update { current ->
                if (current.customAppIcons[appPackage] != customSpec) return@update current
                val updatedApps = current.installedApps.map { app ->
                    if (app.packageName == appPackage) app.copy(iconBitmap = newBmp) else app
                }
                val updatedPriority = if (newBmp != null) {
                    current.priorityIconMap + (appPackage to newBmp)
                } else {
                    current.priorityIconMap - appPackage
                }
                current.copy(
                    installedApps = updatedApps,
                    priorityIconMap = updatedPriority
                )
            }
        }
    }

    fun setShortcutGrid(cols: Int, rows: Int) {
        val c = cols.coerceIn(3, 5)
        val r = rows.coerceIn(1, 4)
        repository.saveShortcutGrid(c, r)
        _state.update { it.copy(shortcutColumns = c, shortcutRows = r) }
    }

    fun setShortcutLayoutStyle(style: ShortcutLayoutStyle) {
        repository.saveShortcutLayout(style)
        _state.update { it.copy(shortcutLayoutStyle = style) }
    }

    fun setShowShortcutLabels(show: Boolean) {
        repository.saveShowShortcutLabels(show)
        _state.update { it.copy(showShortcutLabels = show) }
    }

    fun setHomeIconSize(dp: Int) {
        val clamped = dp.coerceIn(38, 72)
        repository.saveHomeIconSize(clamped)
        _state.update { it.copy(homeIconSizeDp = clamped) }
    }

    fun setShowDrawerLabels(show: Boolean) {
        repository.saveShowDrawerLabels(show)
        _state.update { it.copy(showDrawerLabels = show) }
    }

    fun setDrawerIconSize(dp: Int) {
        val clamped = dp.coerceIn(38, 72)
        repository.saveDrawerIconSize(clamped)
        _state.update { it.copy(drawerIconSizeDp = clamped) }
    }

    // Hidden Apps & Rename
    fun openHiddenAppsSheet() = _state.update { it.copy(showHiddenAppsSheet = true) }
    fun dismissHiddenAppsSheet() = _state.update { it.copy(showHiddenAppsSheet = false) }

    fun hideApp(packageName: String, label: String) {
        _state.update { current ->
            val updated = current.hiddenApps + packageName
            repository.saveHiddenApps(updated)
            current.copy(hiddenApps = updated)
        }
    }

    fun unhideApp(packageName: String) {
        _state.update { current ->
            val updated = current.hiddenApps - packageName
            repository.saveHiddenApps(updated)
            current.copy(hiddenApps = updated)
        }
    }

    fun renameApp(packageName: String, newLabel: String?) {
        _state.update { current ->
            val map = current.customAppLabels.toMutableMap()
            val cleaned = newLabel?.trim()
            if (cleaned.isNullOrBlank()) map.remove(packageName) else map[packageName] = cleaned
            repository.saveCustomAppLabels(map)
            current.copy(customAppLabels = map)
        }
    }

    fun pinAppToHomeShortcut(packageName: String, label: String) {
        val current = _state.value
        val displayLabel = current.customAppLabels[packageName] ?: label
        val total = current.totalShortcutSlots
        val map = current.shortcuts.associateBy { it.slotIndex }.toMutableMap()
        val emptyIdx = (0 until total).firstOrNull { map[it] == null || map[it]!!.isEmpty }
        val targetIdx = if (emptyIdx != null) emptyIdx
        else if (current.shortcutRows < 4) {
            repository.saveShortcutGrid(current.shortcutColumns, current.shortcutRows + 1)
            total
        } else {
            return
        }
        map[targetIdx] = QuickActionSlot(targetIdx, QuickActionType.CUSTOM_APP, displayLabel, packageName)
        val updated = map.values.sortedBy { it.slotIndex }
        repository.saveShortcuts(updated)
        val appBmp = current.installedApps.find { it.packageName == packageName }?.iconBitmap
        _state.update {
            it.copy(
                shortcutRows = maxOf(it.shortcutRows, if (targetIdx >= total) it.shortcutRows + 1 else it.shortcutRows),
                shortcuts = updated,
                priorityIconMap = if (appBmp != null) it.priorityIconMap + (packageName to appBmp) else it.priorityIconMap,
                showSearchSheet = false,
                autoFocusSearchSheet = false
            )
        }
    }

    // Settings categories & search
    fun openSettingsCategory(category: SettingsCategory) =
        _state.update { it.copy(activeSettingsCategory = category, backupStatusMessage = null) }

    fun dismissSettingsCategory() =
        _state.update { it.copy(activeSettingsCategory = null, backupStatusMessage = null) }

    fun openSettingsSearch() = _state.update { it.copy(showSettingsSearchSheet = true) }
    fun dismissSettingsSearch() = _state.update { it.copy(showSettingsSearchSheet = false) }

    fun setGreetingStyle(style: GreetingStyle) {
        repository.saveGreetingStyle(style)
        _state.update { it.copy(greetingStyle = style) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        repository.saveHaptics(enabled)
        _state.update { it.copy(hapticsEnabled = enabled) }
    }

    fun setResponsiveMotion(enabled: Boolean) {
        repository.saveResponsiveMotion(enabled)
        _state.update { it.copy(responsiveMotion = enabled) }
    }

    // Shortcuts & Edit Mode
    fun enterShortcutEditMode() = _state.update { it.copy(isEditingShortcuts = true) }
    fun exitShortcutEditMode() = _state.update { it.copy(isEditingShortcuts = false, editingShortcutSlot = null) }

    fun swapShortcuts(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        _state.update { current ->
            val map = current.shortcuts.associateBy { it.slotIndex }.toMutableMap()
            val fromSlot = map.remove(fromIndex)
            val toSlot = map.remove(toIndex)
            if (fromSlot != null) map[toIndex] = fromSlot.copy(slotIndex = toIndex)
            if (toSlot != null) map[fromIndex] = toSlot.copy(slotIndex = fromIndex)
            val updated = map.values.sortedBy { it.slotIndex }
            repository.saveShortcuts(updated)
            current.copy(shortcuts = updated)
        }
    }

    fun moveShortcut(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        _state.update { current ->
            val maxSlots = current.shortcutColumns * current.shortcutRows
            if (fromIndex !in 0 until maxSlots || toIndex !in 0 until maxSlots) return@update current
            val updated = current.shortcuts.map { slot ->
                when {
                    slot.slotIndex == fromIndex -> slot.copy(slotIndex = toIndex)
                    toIndex > fromIndex && slot.slotIndex in (fromIndex + 1)..toIndex ->
                        slot.copy(slotIndex = slot.slotIndex - 1)
                    toIndex < fromIndex && slot.slotIndex in toIndex until fromIndex ->
                        slot.copy(slotIndex = slot.slotIndex + 1)
                    else -> slot
                }
            }.sortedBy { it.slotIndex }
            repository.saveShortcuts(updated)
            current.copy(shortcuts = updated)
        }
    }

    fun removeShortcut(slotIndex: Int) {
        _state.update { current ->
            val updated = current.shortcuts.filterNot { it.slotIndex == slotIndex }
            repository.saveShortcuts(updated)
            current.copy(shortcuts = updated)
        }
    }

    fun openShortcutEditor(slotIndex: Int) = _state.update { it.copy(editingShortcutSlot = slotIndex) }
    fun dismissShortcutEditor() = _state.update { it.copy(editingShortcutSlot = null) }

    fun updateShortcutSlot(slotIndex: Int, type: QuickActionType, customLabel: String? = null, customPackage: String? = null) {
        _state.update { current ->
            val map = current.shortcuts.associateBy { it.slotIndex }.toMutableMap()
            if (type == QuickActionType.EMPTY) map.remove(slotIndex)
            else map[slotIndex] = QuickActionSlot(slotIndex, type, customLabel?.ifBlank { null } ?: type.defaultLabel, customPackage)
            val updated = map.values.sortedBy { it.slotIndex }
            repository.saveShortcuts(updated)
            val bmp = customPackage?.let { p -> current.installedApps.find { it.packageName == p }?.iconBitmap }
            current.copy(
                shortcuts = updated,
                priorityIconMap = if (customPackage != null && bmp != null) current.priorityIconMap + (customPackage to bmp) else current.priorityIconMap,
                editingShortcutSlot = null
            )
        }
    }

    // Widgets (frameless invisible customizable grid)
    private val _homeResetToken = MutableStateFlow(0)
    val homeResetToken: StateFlow<Int> = _homeResetToken.asStateFlow()

    fun returnToHome() {
        _state.update { current ->
            current.copy(
                currentTab = AppTab.HOME,
                isEditingShortcuts = false,
                isEditingWidgets = false,
                showSearchSheet = false,
                autoFocusSearchSheet = false,
                showSettingsSearchSheet = false,
                showAddWebsiteSheet = false,
                editingWebsite = null,
                activeSettingsCategory = null,
                showHiddenAppsSheet = false,
                showWidgetPickerSheet = false,
                showIconPackSheet = false,
                editingWidget = null,
                editingShortcutSlot = null,
                iconPickerTargetApp = null,
                showNameSheet = if (!current.hasCompletedNameSetup) true else false
            )
        }
        _homeResetToken.update { it + 1 }
    }

    fun enterWidgetEditMode() = _state.update { it.copy(isEditingWidgets = true) }
    fun exitWidgetEditMode() = _state.update { it.copy(isEditingWidgets = false, editingWidget = null) }

    fun setWidgetGridSize(cols: Int, rows: Int) {
        val c = FIXED_WIDGET_COLUMNS
        val r = rows.coerceAtLeast(1)
        repository.saveWidgetGridSize(c, r)
        _state.update { current ->
            val clamped = current.widgets.map { w ->
                val newSpanX = w.spanX.coerceIn(1, c)
                val newCellX = w.cellX.coerceIn(0, (c - newSpanX).coerceAtLeast(0))
                w.copy(spanX = newSpanX, cellX = newCellX)
            }
            repository.saveWidgets(clamped)
            current.copy(widgetGridColumns = c, widgetGridRows = r, widgets = clamped)
        }
    }

    private fun widgetsOverlap(aX: Int, aY: Int, aW: Int, aH: Int, b: LauncherWidget): Boolean =
        aX < b.cellX + b.spanX && aX + aW > b.cellX && aY < b.cellY + b.spanY && aY + aH > b.cellY

    private fun findFreeWidgetCell(existing: List<LauncherWidget>, cols: Int, spanX: Int, spanY: Int): Pair<Int, Int> {
        val maxY = (existing.maxOfOrNull { it.cellY + it.spanY } ?: 0) + 12
        for (y in 0..maxY) {
            for (x in 0..(cols - spanX).coerceAtLeast(0)) {
                if (existing.none { widgetsOverlap(x, y, spanX, spanY, it) }) {
                    return x to y
                }
            }
        }
        return 0 to (existing.maxOfOrNull { it.cellY + it.spanY } ?: 0)
    }

    fun openWidgetPicker(appWidgetManager: AppWidgetManager) {
        _state.update { it.copy(showWidgetPickerSheet = true) }
        if (_state.value.widgetGroups.isEmpty()) loadWidgetProviders(appWidgetManager)
    }

    fun dismissWidgetPicker() = _state.update { it.copy(showWidgetPickerSheet = false) }
    fun openWidgetEdit(widget: LauncherWidget) = _state.update { it.copy(editingWidget = widget) }
    fun dismissWidgetEdit() = _state.update { it.copy(editingWidget = null) }

    fun updateWidget(widgetId: String, newTitle: String, spanX: Int, spanY: Int) {
        val clean = newTitle.trim().ifEmpty { "Widget" }
        _state.update { current ->
            val cols = FIXED_WIDGET_COLUMNS
            val updated = current.widgets.map { w ->
                if (w.id == widgetId) {
                    val sx = spanX.coerceIn(1, cols)
                    val sy = spanY.coerceIn(1, 12)
                    val cx = w.cellX.coerceIn(0, (cols - sx).coerceAtLeast(0))
                    val sizeEnum = when {
                        sy <= 1 -> WidgetSize.COMPACT
                        sy >= 3 -> WidgetSize.LARGE
                        else -> WidgetSize.MEDIUM
                    }
                    w.copy(title = clean, spanX = sx, spanY = sy, cellX = cx, size = sizeEnum)
                } else w
            }
            val neededRows = maxOf(1, updated.maxOfOrNull { it.cellY + it.spanY } ?: 0)
            repository.saveWidgets(updated)
            if (neededRows != current.widgetGridRows) repository.saveWidgetGridSize(cols, neededRows)
            current.copy(widgets = updated, widgetGridColumns = cols, widgetGridRows = neededRows, editingWidget = null)
        }
    }

    fun updateWidgetBounds(widgetId: String, cellX: Int, cellY: Int, spanX: Int, spanY: Int) {
        _state.update { current ->
            val cols = FIXED_WIDGET_COLUMNS
            val sx = spanX.coerceIn(1, cols)
            val sy = spanY.coerceIn(1, 12)
            val cx = cellX.coerceIn(0, (cols - sx).coerceAtLeast(0))
            val cy = cellY.coerceAtLeast(0)
            val updated = current.widgets.map { w ->
                if (w.id == widgetId) {
                    val sizeEnum = when {
                        sy <= 1 -> WidgetSize.COMPACT
                        sy >= 3 -> WidgetSize.LARGE
                        else -> WidgetSize.MEDIUM
                    }
                    w.copy(cellX = cx, cellY = cy, spanX = sx, spanY = sy, size = sizeEnum)
                } else w
            }
            val neededRows = maxOf(1, updated.maxOfOrNull { it.cellY + it.spanY } ?: 0)
            repository.saveWidgets(updated)
            if (neededRows != current.widgetGridRows) repository.saveWidgetGridSize(cols, neededRows)
            current.copy(widgets = updated, widgetGridColumns = cols, widgetGridRows = neededRows)
        }
    }

    fun commitWidgetLayout(updatedWidgets: List<LauncherWidget>) {
        _state.update { current ->
            val cols = FIXED_WIDGET_COLUMNS
            val sanitized = updatedWidgets.map { w ->
                val sx = w.spanX.coerceIn(1, cols)
                val sy = w.spanY.coerceIn(1, 12)
                val cx = w.cellX.coerceIn(0, (cols - sx).coerceAtLeast(0))
                val cy = w.cellY.coerceAtLeast(0)
                val sizeEnum = when {
                    sy <= 1 -> WidgetSize.COMPACT
                    sy >= 3 -> WidgetSize.LARGE
                    else -> WidgetSize.MEDIUM
                }
                w.copy(cellX = cx, cellY = cy, spanX = sx, spanY = sy, size = sizeEnum)
            }
            if (!isValidWidgetLayout(sanitized, cols)) return@update current
            val neededRows = maxOf(1, sanitized.maxOfOrNull { it.cellY + it.spanY } ?: 0)
            repository.saveWidgets(sanitized)
            if (neededRows != current.widgetGridRows) repository.saveWidgetGridSize(cols, neededRows)
            current.copy(widgets = sanitized, widgetGridColumns = cols, widgetGridRows = neededRows)
        }
    }

    fun addSystemWidget(appWidgetId: Int, label: String, spanX: Int = 4, spanY: Int = 2) {
        _state.update { current ->
            val cols = FIXED_WIDGET_COLUMNS
            val sx = spanX.coerceIn(1, cols)
            val sy = spanY.coerceIn(1, 12)
            val (cx, cy) = findFreeWidgetCell(current.widgets, cols, sx, sy)
            val sizeEnum = when {
                sy <= 1 -> WidgetSize.COMPACT
                sy >= 3 -> WidgetSize.LARGE
                else -> WidgetSize.MEDIUM
            }
            val newWidget = LauncherWidget(
                id = UUID.randomUUID().toString(),
                title = label.ifBlank { "Widget" },
                appWidgetId = appWidgetId,
                size = sizeEnum,
                spanX = sx,
                spanY = sy,
                cellX = cx,
                cellY = cy
            )
            val updated = current.widgets + newWidget
            val neededRows = maxOf(1, updated.maxOfOrNull { it.cellY + it.spanY } ?: 0)
            repository.saveWidgets(updated)
            if (neededRows != current.widgetGridRows) repository.saveWidgetGridSize(cols, neededRows)
            current.copy(
                widgets = updated,
                widgetGridColumns = cols,
                widgetGridRows = neededRows,
                showWidgetPickerSheet = false
            )
        }
    }

    fun addAppIconWidget(packageName: String, label: String) {
        _state.update { current ->
            val cols = FIXED_WIDGET_COLUMNS
            val (cx, cy) = findFreeWidgetCell(current.widgets, cols, 1, 1)
            val newWidget = LauncherWidget(
                id = UUID.randomUUID().toString(),
                title = label.ifBlank { "App" },
                appWidgetId = -1,
                size = WidgetSize.COMPACT,
                spanX = 1,
                spanY = 1,
                cellX = cx,
                cellY = cy,
                iconPackage = packageName,
                iconShape = IconWidgetShape.COOKIE_7
            )
            val updated = current.widgets + newWidget
            val neededRows = maxOf(1, updated.maxOfOrNull { it.cellY + it.spanY } ?: 0)
            repository.saveWidgets(updated)
            if (neededRows != current.widgetGridRows) repository.saveWidgetGridSize(cols, neededRows)
            current.copy(
                widgets = updated,
                widgetGridColumns = cols,
                widgetGridRows = neededRows
            )
        }
    }

    fun addAppShortcutWidget(packageName: String, shortcutId: String, label: String) {
        _state.update { current ->
            val cols = FIXED_WIDGET_COLUMNS
            val (cx, cy) = findFreeWidgetCell(current.widgets, cols, 1, 1)
            val newWidget = LauncherWidget(
                id = UUID.randomUUID().toString(),
                title = label.ifBlank { "Shortcut" },
                appWidgetId = -1,
                size = WidgetSize.COMPACT,
                spanX = 1,
                spanY = 1,
                cellX = cx,
                cellY = cy,
                iconPackage = packageName,
                iconShape = IconWidgetShape.COOKIE_7,
                shortcutId = shortcutId
            )
            val updated = current.widgets + newWidget
            val neededRows = maxOf(1, updated.maxOfOrNull { it.cellY + it.spanY } ?: 0)
            repository.saveWidgets(updated)
            if (neededRows != current.widgetGridRows) repository.saveWidgetGridSize(cols, neededRows)
            current.copy(
                widgets = updated,
                widgetGridColumns = cols,
                widgetGridRows = neededRows
            )
        }
    }

    fun cycleIconWidgetShape(widgetId: String) {
        val shapes = IconWidgetShape.entries
        _state.update { current ->
            val updated = current.widgets.map { w ->
                if (w.id == widgetId && w.isExpressiveTileWidget) {
                    val nextIdx = (shapes.indexOf(w.iconShape) + 1) % shapes.size
                    w.copy(iconShape = shapes[nextIdx])
                } else w
            }
            if (updated == current.widgets) return@update current
            repository.saveWidgets(updated)
            current.copy(widgets = updated)
        }
    }

    fun addBuiltinFocusWidget() {
        _state.update { current ->
            val cols = FIXED_WIDGET_COLUMNS
            val sx = cols
            val sy = 1
            val (cx, cy) = findFreeWidgetCell(current.widgets, cols, sx, sy)
            val updated = current.widgets + LauncherWidget(
                id = UUID.randomUUID().toString(),
                title = "Discover Links",
                appWidgetId = -1,
                size = WidgetSize.COMPACT,
                spanX = sx,
                spanY = sy,
                cellX = cx,
                cellY = cy
            )
            val neededRows = maxOf(1, updated.maxOfOrNull { it.cellY + it.spanY } ?: 0)
            repository.saveWidgets(updated)
            if (neededRows != current.widgetGridRows) repository.saveWidgetGridSize(cols, neededRows)
            current.copy(
                widgets = updated,
                widgetGridColumns = cols,
                widgetGridRows = neededRows,
                showWidgetPickerSheet = false
            )
        }
    }

    fun removeWidget(widgetId: String): LauncherWidget? {
        var removed: LauncherWidget? = null
        _state.update { current ->
            removed = current.widgets.find { it.id == widgetId }
            val updated = current.widgets.filterNot { it.id == widgetId }
            val neededRows = maxOf(1, updated.maxOfOrNull { it.cellY + it.spanY } ?: 0)
            repository.saveWidgets(updated)
            if (neededRows != current.widgetGridRows) repository.saveWidgetGridSize(FIXED_WIDGET_COLUMNS, neededRows)
            current.copy(widgets = updated, widgetGridColumns = FIXED_WIDGET_COLUMNS, widgetGridRows = neededRows, editingWidget = null)
        }
        return removed
    }

    // Search & Discover
    fun openSearchSheet(autoFocus: Boolean = true) =
        _state.update { it.copy(showSearchSheet = true, autoFocusSearchSheet = autoFocus) }

    fun dismissSearchSheet() =
        _state.update { it.copy(showSearchSheet = false, autoFocusSearchSheet = false) }

    fun openAddWebsiteSheet(siteToEdit: DiscoverSite? = null) = _state.update {
        it.copy(showAddWebsiteSheet = true, editingWebsite = siteToEdit)
    }

    fun dismissAddWebsiteSheet() = _state.update { it.copy(showAddWebsiteSheet = false, editingWebsite = null) }

    fun upsertWebsite(title: String, normalizedUrl: String, existingId: String? = null) {
        val cleanTitle = title.trim().ifBlank { FaviconManager.suggestedTitleFromUrl(normalizedUrl) }
        val newSite = if (existingId != null) {
            null
        } else {
            DiscoverSite(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                url = normalizedUrl
            )
        }

        var previousUrl: String? = null
        _state.update { current ->
            previousUrl = if (existingId != null) current.discoverSites.find { it.id == existingId }?.url else null
            val updatedList = if (existingId != null) {
                current.discoverSites.map { site ->
                    if (site.id == existingId) site.copy(title = cleanTitle, url = normalizedUrl) else site
                }
            } else {
                current.discoverSites + newSite!!
            }
            repository.saveDiscoverSites(updatedList)
            val offlineCount = FaviconManager.countSavedIcons(getApplication(), updatedList)
            current.copy(
                discoverSites = updatedList,
                offlineFaviconCount = offlineCount,
                showAddWebsiteSheet = false,
                editingWebsite = null
            )
        }

        if ((existingId == null || previousUrl != normalizedUrl) && _state.value.autoSyncFavicons) {
            syncSingleFavicon(normalizedUrl, forceRefresh = false)
        }
    }

    fun deleteWebsite(siteId: String): DiscoverSite? {
        var removed: DiscoverSite? = null
        _state.update { current ->
            removed = current.discoverSites.find { it.id == siteId }
            val updated = current.discoverSites.filterNot { it.id == siteId }
            repository.saveDiscoverSites(updated)
            val offlineCount = FaviconManager.countSavedIcons(getApplication(), updated)
            current.copy(discoverSites = updated, offlineFaviconCount = offlineCount)
        }
        return removed
    }

    fun restoreWebsite(site: DiscoverSite) {
        _state.update { current ->
            val updated = current.discoverSites.filterNot { it.id == site.id } + site
            repository.saveDiscoverSites(updated)
            val offlineCount = FaviconManager.countSavedIcons(getApplication(), updated)
            current.copy(discoverSites = updated, offlineFaviconCount = offlineCount)
        }
    }

    fun moveWebsite(siteId: String, delta: Int) {
        _state.update { current ->
            val list = current.discoverSites.toMutableList()
            val idx = list.indexOfFirst { it.id == siteId }
            val target = idx + delta
            if (idx == -1 || target !in list.indices) return@update current
            val item = list.removeAt(idx)
            list.add(target, item)
            repository.saveDiscoverSites(list)
            current.copy(discoverSites = list)
        }
    }

    fun setDiscoverMatchHomeLayout(match: Boolean) {
        repository.saveDiscoverMatchHomeLayout(match)
        _state.update { it.copy(discoverMatchHomeLayout = match) }
    }

    fun setDiscoverColumns(cols: Int) {
        val clamped = cols.coerceIn(3, 5)
        repository.saveDiscoverCols(clamped)
        _state.update { it.copy(discoverColumns = clamped) }
    }

    fun setDiscoverLayoutStyle(style: ShortcutLayoutStyle) {
        repository.saveDiscoverLayout(style)
        _state.update { it.copy(discoverLayoutStyle = style) }
    }

    fun setShowDiscoverLabels(show: Boolean) {
        repository.saveShowDiscoverLabels(show)
        _state.update { it.copy(showDiscoverLabels = show) }
    }

    fun setShowDiscoverSearchBar(show: Boolean) {
        repository.saveShowDiscoverSearchBar(show)
        _state.update { it.copy(showDiscoverSearchBar = show) }
    }

    fun setShowDiscoverAddTile(show: Boolean) {
        repository.saveShowDiscoverAddTile(show)
        _state.update { it.copy(showDiscoverAddTile = show) }
    }

    fun setAutoSyncFavicons(enabled: Boolean) {
        repository.saveAutoSyncFavicons(enabled)
        _state.update { it.copy(autoSyncFavicons = enabled) }
    }

    fun setDiscoverSearchEngine(engine: SearchEngine) {
        repository.saveDiscoverSearchEngine(engine)
        _state.update { it.copy(discoverSearchEngine = engine) }
    }

    fun syncSingleFavicon(url: String, forceRefresh: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            if (!DeviceHelper.hasInternetConnection(ctx)) return@launch
            val pair = FaviconManager.fetchAndSaveFavicon(ctx, url, forceRefresh = forceRefresh)
            if (pair != null) {
                val count = FaviconManager.countSavedIcons(ctx, _state.value.discoverSites)
                _state.update { current ->
                    current.copy(
                        faviconMap = current.faviconMap + pair,
                        offlineFaviconCount = count
                    )
                }
            }
        }
    }

    fun syncMissingFavicons() {
        var claimed = false
        _state.update { current ->
            if (current.isSyncingFavicons) current
            else {
                claimed = true
                current.copy(isSyncingFavicons = true)
            }
        }
        if (!claimed) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val ctx = getApplication<Application>()
                if (!DeviceHelper.hasInternetConnection(ctx)) return@launch
                val sites = _state.value.discoverSites
                val missing = sites.filter { site ->
                    val host = site.host ?: return@filter false
                    !_state.value.faviconMap.containsKey(host) || !FaviconManager.hasOfflineIcon(ctx, site.url)
                }
                if (missing.isEmpty()) return@launch
                val synced = FaviconManager.syncAllFavicons(ctx, missing, forceRefresh = false)
                val count = FaviconManager.countSavedIcons(ctx, _state.value.discoverSites)
                _state.update { current ->
                    current.copy(
                        faviconMap = if (synced.isNotEmpty()) current.faviconMap + synced else current.faviconMap,
                        offlineFaviconCount = count
                    )
                }
            } finally {
                _state.update { it.copy(isSyncingFavicons = false) }
            }
        }
    }

    fun syncAllDiscoverIconsNow(forceRefresh: Boolean = true) {
        val ctx = getApplication<Application>()
        if (!DeviceHelper.hasInternetConnection(ctx)) return
        var claimed = false
        _state.update { current ->
            if (current.isSyncingFavicons) current
            else {
                claimed = true
                current.copy(isSyncingFavicons = true)
            }
        }
        if (!claimed) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val sites = _state.value.discoverSites
                val synced = FaviconManager.syncAllFavicons(ctx, sites, forceRefresh = forceRefresh)
                val count = FaviconManager.countSavedIcons(ctx, _state.value.discoverSites)
                _state.update { current ->
                    current.copy(
                        faviconMap = if (synced.isNotEmpty()) current.faviconMap + synced else current.faviconMap,
                        offlineFaviconCount = count
                    )
                }
            } finally {
                _state.update { it.copy(isSyncingFavicons = false) }
            }
        }
    }

    fun resetDiscoverSites() {
        val defaults = defaultDiscoverSites()
        repository.saveDiscoverSites(defaults)
        val ctx = getApplication<Application>()
        val preloaded = FaviconManager.preloadFaviconsSync(ctx, defaults)
        val offlineCount = FaviconManager.countSavedIcons(ctx, defaults)
        _state.update {
            it.copy(
                discoverSites = defaults,
                faviconMap = it.faviconMap + preloaded,
                offlineFaviconCount = offlineCount
            )
        }
    }

    fun resetDefaults(onDeleteWidgetId: (Int) -> Unit = {}) {
        _state.value.widgets
            .map { it.appWidgetId }
            .filter { it != -1 }
            .forEach { onDeleteWidgetId(it) }
        val sampleSites = defaultDiscoverSites()
        val sampleShortcuts = defaultShortcuts()
        val sampleWidgets = defaultWidgets()
        repository.saveDiscoverSites(sampleSites)
        repository.saveDiscoverMatchHomeLayout(true)
        repository.saveDiscoverCols(4)
        repository.saveDiscoverLayout(ShortcutLayoutStyle.CIRCLE)
        repository.saveShowDiscoverLabels(true)
        repository.saveShowDiscoverSearchBar(true)
        repository.saveShowDiscoverAddTile(true)
        repository.saveAutoSyncFavicons(true)
        repository.saveDiscoverSearchEngine(SearchEngine.GOOGLE)
        repository.saveShortcuts(sampleShortcuts)
        repository.saveWidgets(sampleWidgets)
        repository.saveWidgetGridSize(4, 6)
        repository.saveShortcutGrid(4, 1)
        repository.saveShortcutLayout(ShortcutLayoutStyle.CIRCLE)
        repository.saveShowShortcutLabels(true)
        repository.saveHomeIconSize(62)
        repository.saveShowDrawerLabels(true)
        repository.saveDrawerIconSize(50)
        repository.saveHiddenApps(emptySet())
        repository.saveCustomAppLabels(emptyMap())
        repository.saveCustomAppIcons(emptyMap())
        DeviceHelper.clearIconCache(getApplication())
        val offlineCount = FaviconManager.countSavedIcons(getApplication(), sampleSites)
        _state.update {
            it.copy(
                discoverSites = sampleSites,
                discoverMatchHomeLayout = true,
                discoverColumns = 4,
                discoverLayoutStyle = ShortcutLayoutStyle.CIRCLE,
                showDiscoverLabels = true,
                showDiscoverSearchBar = true,
                showDiscoverAddTile = true,
                autoSyncFavicons = true,
                discoverSearchEngine = SearchEngine.GOOGLE,
                offlineFaviconCount = offlineCount,
                shortcuts = sampleShortcuts,
                widgets = sampleWidgets,
                widgetGridColumns = 4,
                widgetGridRows = 6,
                isEditingWidgets = false,
                isEditingShortcuts = false,
                shortcutColumns = 4,
                shortcutRows = 1,
                shortcutLayoutStyle = ShortcutLayoutStyle.CIRCLE,
                showShortcutLabels = true,
                homeIconSizeDp = 62,
                showDrawerLabels = true,
                drawerIconSizeDp = 50,
                hiddenApps = emptySet(),
                customAppLabels = emptyMap(),
                customAppIcons = emptyMap(),
                activeSettingsCategory = null
            )
        }
        refreshInstalledApps(forceClearCache = true)
    }

    fun backupToUri(uri: Uri, appWidgetManager: AppWidgetManager?) {
        val ctx = getApplication<Application>()
        val snapshot = _state.value
        if (snapshot.isBackupBusy) return
        _state.update {
            it.copy(
                isBackupBusy = true,
                backupActiveOp = com.daylight.hub.data.BackupOp.BACKUP,
                backupStatusMessage = null,
                backupStatusIsError = false
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val stream = ctx.contentResolver.openOutputStream(uri)
                    ?: error("Could not open file for saving")
                BackupManager.exportBackup(ctx, snapshot, appWidgetManager, stream).getOrThrow()
            }
            val msg = if (result.isSuccess) {
                "Backup saved."
            } else {
                "Could not save backup file."
            }
            _state.update {
                it.copy(
                    isBackupBusy = false,
                    backupActiveOp = com.daylight.hub.data.BackupOp.NONE,
                    backupStatusMessage = msg,
                    backupStatusIsError = result.isFailure
                )
            }
        }
    }

    fun restoreFromUri(
        uri: Uri,
        appWidgetManager: AppWidgetManager?,
        appWidgetHost: AppWidgetHost?
    ) {
        val ctx = getApplication<Application>()
        val currentSnapshot = _state.value
        if (currentSnapshot.isBackupBusy) return
        _state.update {
            it.copy(
                isBackupBusy = true,
                backupActiveOp = com.daylight.hub.data.BackupOp.RESTORE,
                backupStatusMessage = null,
                backupStatusIsError = false
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val stream = ctx.contentResolver.openInputStream(uri)
                    ?: error("Could not open backup file")
                BackupManager.restoreBackup(
                    context = ctx,
                    repository = repository,
                    appWidgetManager = appWidgetManager,
                    appWidgetHost = appWidgetHost,
                    currentWidgets = currentSnapshot.widgets,
                    inputStream = stream
                ).getOrThrow()
            }
            result.onSuccess { summary ->
                summary.unusedOldWidgetIds.forEach { oldId ->
                    runCatching { appWidgetHost?.deleteAppWidgetId(oldId) }
                }
                val reloaded = repository.loadState()
                val priorityPkgs = reloaded.shortcuts.mapNotNull { it.customPackage }.toSet()
                val preloadedIcons = DeviceHelper.preloadPriorityIconsSync(
                    context = ctx,
                    iconPackPackage = reloaded.selectedIconPackPackage,
                    priorityPackages = priorityPkgs,
                    customAppIcons = reloaded.customAppIcons,
                    iconTint = activeIconTint(reloaded)
                )
                val preloadedFavicons = FaviconManager.preloadFaviconsSync(ctx, reloaded.discoverSites)
                val offlineCount = FaviconManager.countSavedIcons(ctx, reloaded.discoverSites)
                val widgetNote = if (summary.widgetsSkipped > 0) {
                    ", ${summary.widgetsRestored} widgets (${summary.widgetsSkipped} need to be re-added)"
                } else {
                    ", ${summary.widgetsRestored} widgets"
                }
                val msg = "Restored settings, ${summary.customIconsCount} custom icons$widgetNote, and ${summary.websitesCount} websites."

                _state.update { current ->
                    reloaded.copy(
                        currentTab = current.currentTab,
                        activeSettingsCategory = current.activeSettingsCategory,
                        showNameSheet = false,
                        isEditingWidgets = false,
                        isEditingShortcuts = false,
                        customWallpaperBitmap = if (reloaded.wallpaperMode == WallpaperMode.CUSTOM) current.customWallpaperBitmap else null,
                        installedApps = current.installedApps,
                        availableIconPacks = current.availableIconPacks,
                        widgetGroups = current.widgetGroups,
                        deviceStatus = current.deviceStatus,
                        isDefaultLauncher = current.isDefaultLauncher,
                        currentHour = current.currentHour,
                        priorityIconMap = preloadedIcons,
                        faviconMap = preloadedFavicons,
                        offlineFaviconCount = offlineCount,
                        isBackupBusy = false,
                        backupActiveOp = com.daylight.hub.data.BackupOp.NONE,
                        backupStatusMessage = msg,
                        backupStatusIsError = false
                    )
                }
                if (reloaded.wallpaperMode == WallpaperMode.CUSTOM && _state.value.customWallpaperBitmap == null) {
                    val bmp = DeviceHelper.loadBitmapFromFile(repository.customWallpaperFile)
                    if (bmp != null) _state.update { it.copy(customWallpaperBitmap = bmp) }
                }
                refreshInstalledApps(forceClearCache = false)
            }.onFailure {
                _state.update {
                    it.copy(
                        isBackupBusy = false,
                        backupActiveOp = com.daylight.hub.data.BackupOp.NONE,
                        backupStatusMessage = "Could not read that file. Please choose a valid Daylight backup.",
                        backupStatusIsError = true
                    )
                }
            }
        }
    }

    fun refreshGreetingTime() {
        val nowHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        _state.update { current ->
            if (current.currentHour == nowHour) current else current.copy(currentHour = nowHour)
        }
    }

    /**
     * Authoritative 24-hour time-based greetings used consistently across Home and setup screens:
     * - Morning:   05:00 – 11:59 (5..11)
     * - Afternoon: 12:00 – 16:59 (12..16)
     * - Evening:   17:00 – 20:59 (17..20)
     * - Night:     21:00 – 04:59 (21..23, 0..4)
     */
    fun greetingHeadline(
        style: GreetingStyle,
        name: String,
        hour: Int = _state.value.currentHour
    ): Pair<String, String> {
        val h = ((hour % 24) + 24) % 24
        val period = when (h) {
            in 5..11 -> "morning"
            in 12..16 -> "afternoon"
            in 17..20 -> "evening"
            else -> "night"
        }
        return when (style) {
            GreetingStyle.FRIENDLY -> "Good $period," to name
            GreetingStyle.MINIMAL -> "${period.replaceFirstChar { it.uppercase() }}," to name
            GreetingStyle.ENERGETIC -> when (h) {
                in 5..11 -> "Ready for today," to "$name?"
                in 12..16 -> "Keep going," to "$name!"
                in 17..20 -> "Unwind nicely," to "$name"
                else -> "Rest easy," to "$name"
            }
        }
    }
}
