package com.daylight.hub.data

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.app.SearchManager
import android.app.role.RoleManager
import android.appwidget.AppWidgetManager
import android.bluetooth.BluetoothManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Process
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import android.speech.RecognizerIntent
import android.util.DisplayMetrics
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ceil

data class AppShortcutsResult(
    val shortcuts: List<AppShortcutItem> = emptyList(),
    val hasHostPermission: Boolean = true
)

object DeviceHelper {

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()
    private val cacheLock = Any()
    @Volatile
    private var lastCachePackKey: String = "__NONE__"
    private val SAFE_PACKAGE_REGEX = Regex("^[a-zA-Z0-9._]+$")

    @Volatile
    private var torchEnabledState = false

    fun setTorchStateFromCallback(enabled: Boolean) {
        torchEnabledState = enabled
    }

    fun clearIconCache(context: Context? = null) {
        synchronized(cacheLock) {
            iconCache.clear()
            lastCachePackKey = "__NONE__"
        }
        if (context != null) {
            runCatching { File(context.cacheDir, "icon_cache").deleteRecursively() }
        }
    }

    fun clearCustomIconCacheDirs(context: Context) {
        runCatching {
            File(context.cacheDir, "icon_cache").listFiles()?.forEach { dir ->
                if (dir.isDirectory && dir.name.startsWith("__CUSTOM__")) {
                    dir.deleteRecursively()
                }
            }
        }
    }

    private fun diskCacheDir(context: Context, packKey: String): File {
        val safeKey = packKey.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(context.cacheDir, "icon_cache/$safeKey").apply { mkdirs() }
    }

    private fun customOverrideDir(context: Context, tintKey: String = "ORIG"): File =
        File(context.cacheDir, "icon_cache/__CUSTOM__${if (tintKey == "ORIG") "" else "_$tintKey"}").apply { mkdirs() }

    private fun persistentCustomIconDir(context: Context): File =
        File(context.filesDir, "custom_icons").apply { mkdirs() }

    private fun readIconFromDisk(dir: File, pkg: String): ImageBitmap? {
        if (!SAFE_PACKAGE_REGEX.matches(pkg)) return null
        val f = File(dir, "$pkg.png")
        if (!f.exists() || f.length() == 0L) return null
        return runCatching { BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() }.getOrNull()
    }

    private fun writeIconToDisk(dir: File, pkg: String, bmp: Bitmap) {
        if (!SAFE_PACKAGE_REGEX.matches(pkg)) return
        runCatching {
            val target = File(dir, "$pkg.png")
            val tmp = File(dir, "$pkg.png.tmp")
            FileOutputStream(tmp).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
            if (!tmp.renameTo(target)) {
                target.delete()
                tmp.renameTo(target)
            }
        }
    }

    private fun cacheKeyFor(pkg: String, customSpec: String?, tintKey: String = "ORIG", packKey: String = "__SYSTEM__"): String =
        if (!customSpec.isNullOrBlank()) "$pkg|$customSpec|$tintKey" else "$packKey|$pkg|$tintKey"

    private fun packKeyFor(iconPackPackage: String?, iconTint: IconTintColors?): String {
        if (iconPackPackage.isNullOrBlank()) return "__SYSTEM__"
        val suffix = iconTint?.cacheKey ?: "ORIG_v2"
        return "$iconPackPackage|$suffix"
    }

    private fun ensureCacheMatchesPackKey(memCacheKey: String) {
        synchronized(cacheLock) {
            if (memCacheKey != lastCachePackKey) {
                iconCache.clear()
                lastCachePackKey = memCacheKey
            }
        }
    }

    // Synchronous Frame-0 preload for Home shortcut icons (<2ms from fast local flash!)
    fun preloadPriorityIconsSync(
        context: Context,
        iconPackPackage: String?,
        priorityPackages: Set<String>,
        customAppIcons: Map<String, String>,
        iconTint: IconTintColors? = null
    ): Map<String, ImageBitmap> {
        if (priorityPackages.isEmpty()) return emptyMap()
        val tintKey = iconTint?.cacheKey ?: "ORIG"
        val packKey = packKeyFor(iconPackPackage, iconTint)
        ensureCacheMatchesPackKey("$packKey|$tintKey")
        val dir = diskCacheDir(context, packKey)
        val customDir = customOverrideDir(context, tintKey)
        val persistentCustomDir = persistentCustomIconDir(context)
        val pm = context.packageManager
        val result = HashMap<String, ImageBitmap>(priorityPackages.size)

        var lazyLoadedPack: LoadedIconPack? = null
        var attemptedPackLoad = false

        for (pkg in priorityPackages) {
            val customSpec = customAppIcons[pkg]
            val key = cacheKeyFor(pkg, customSpec, tintKey, packKey)
            val mem = iconCache[key]
            if (mem != null) {
                result[pkg] = mem
                continue
            }
            val fromDisk = if (!customSpec.isNullOrBlank()) {
                readIconFromDisk(customDir, pkg)
                    ?: if (iconTint == null) readIconFromDisk(persistentCustomDir, pkg) else null
            } else {
                readIconFromDisk(dir, pkg)
            }
            if (fromDisk != null) {
                iconCache[key] = fromDisk
                result[pkg] = fromDisk
                continue
            }
            // One-time load for Home shortcut icons: resolve through the active icon pack first
            // so native fallback icons never poison a 3rd-party pack's disk cache.
            val rendered = runCatching {
                val bmp = if (!customSpec.isNullOrBlank()) {
                    val parts = customSpec.split("|", limit = 2)
                    if (parts.size == 2) {
                        IconPackManager.loadSingleDrawableBitmap(context, parts[0], parts[1], 128, tint = iconTint)
                    } else null
                } else if (!iconPackPackage.isNullOrBlank()) {
                    if (!attemptedPackLoad) {
                        attemptedPackLoad = true
                        lazyLoadedPack = IconPackManager.loadIconPack(context, iconPackPackage)
                    }
                    val native = pm.getApplicationIcon(pkg)
                    val resolvedCmp = pm.getLaunchIntentForPackage(pkg)?.component?.flattenToString().orEmpty()
                    lazyLoadedPack?.loadIconBitmapFor(resolvedCmp, pkg, native, tint = iconTint)
                } else null
                val usedFallbackNative = bmp == null
                val finalBmp = bmp ?: renderDrawableToBitmap(pm.getApplicationIcon(pkg), 128)
                val shouldCacheDisk = when {
                    !customSpec.isNullOrBlank() -> bmp != null
                    !iconPackPackage.isNullOrBlank() -> bmp != null
                    else -> true
                }
                if (shouldCacheDisk) {
                    writeIconToDisk(if (!customSpec.isNullOrBlank()) customDir else dir, pkg, finalBmp)
                }
                if (usedFallbackNative && !iconPackPackage.isNullOrBlank()) {
                    // Don't lock fallback into memory cache if pack failed to load
                    return@runCatching finalBmp.asImageBitmap() to false
                }
                finalBmp.asImageBitmap() to shouldCacheDisk
            }.getOrNull()
            if (rendered != null) {
                val (imgBmp, cacheable) = rendered
                if (cacheable) iconCache[key] = imgBmp
                result[pkg] = imgBmp
            }
        }
        return result
    }

    fun applySingleCustomIcon(
        context: Context,
        appPackage: String,
        customSpec: String?,
        iconPackPackage: String? = null,
        componentName: String? = null,
        iconTint: IconTintColors? = null
    ): ImageBitmap? {
        if (!SAFE_PACKAGE_REGEX.matches(appPackage)) return null
        val tintKey = iconTint?.cacheKey ?: "ORIG"
        val packKey = packKeyFor(iconPackPackage, iconTint)
        val customDir = customOverrideDir(context, tintKey)
        val persistentCustomDir = persistentCustomIconDir(context)
        // Clear old entries for this package across all tint/pack variants
        iconCache.keys.filter { it == appPackage || it.startsWith("$appPackage|") || it.contains("|$appPackage|") }
            .forEach { iconCache.remove(it) }
        runCatching {
            File(persistentCustomDir, "$appPackage.png").delete()
            File(context.cacheDir, "icon_cache").listFiles()?.forEach { dir ->
                if (dir.isDirectory && dir.name.startsWith("__CUSTOM__")) {
                    File(dir, "$appPackage.png").delete()
                }
            }
        }

        if (customSpec.isNullOrBlank()) {
            return runCatching {
                val native = context.packageManager.getApplicationIcon(appPackage)
                val loadedPack = IconPackManager.loadIconPack(context, iconPackPackage)
                val resolvedCmp = componentName ?: context.packageManager.getLaunchIntentForPackage(appPackage)
                    ?.component?.flattenToString().orEmpty()
                val bmp = loadedPack?.loadIconBitmapFor(resolvedCmp, appPackage, native, tint = iconTint)
                    ?: renderDrawableToBitmap(native, 128)
                val shouldCache = iconPackPackage.isNullOrBlank() || loadedPack != null
                if (shouldCache) {
                    writeIconToDisk(diskCacheDir(context, packKey), appPackage, bmp)
                }
                val img = bmp.asImageBitmap()
                if (shouldCache) {
                    iconCache[cacheKeyFor(appPackage, null, tintKey, packKey)] = img
                }
                img
            }.getOrNull()
        }
        val parts = customSpec.split("|", limit = 2)
        if (parts.size != 2) return null
        // Save untinted copy persistently so Backup/Restore works even with theme-matching ON or after cache clear.
        val rawUntinted = IconPackManager.loadSingleDrawableBitmap(context, parts[0], parts[1], 128, tint = null)
        if (rawUntinted != null) {
            writeIconToDisk(persistentCustomDir, appPackage, rawUntinted)
        }
        val bmp = if (iconTint == null) {
            rawUntinted ?: return null
        } else {
            IconPackManager.loadSingleDrawableBitmap(context, parts[0], parts[1], 128, tint = iconTint) ?: return null
        }
        writeIconToDisk(customDir, appPackage, bmp)
        val img = bmp.asImageBitmap()
        iconCache[cacheKeyFor(appPackage, customSpec, tintKey, packKey)] = img
        return img
    }

    suspend fun loadInstalledAppsProgressive(
        context: Context,
        iconPackPackage: String?,
        priorityPackages: Set<String>,
        customAppIcons: Map<String, String>,
        iconTint: IconTintColors? = null,
        onBatchReady: (List<InstalledAppInfo>) -> Unit
    ) = withContext(Dispatchers.IO) {
        val tintKey = iconTint?.cacheKey ?: "ORIG"
        val packKey = packKeyFor(iconPackPackage, iconTint)
        ensureCacheMatchesPackKey("$packKey|$tintKey")

        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolveInfos: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        val selfPkg = context.packageName
        val uniqueInfos = resolveInfos
            .filter { it.activityInfo.packageName != selfPkg }
            .distinctBy { it.activityInfo.packageName }

        val dir = diskCacheDir(context, packKey)
        val customDir = customOverrideDir(context, tintKey)
        val persistentCustomDir = persistentCustomIconDir(context)
        val apps = uniqueInfos.map { info ->
            val pkg = info.activityInfo.packageName
            val customSpec = customAppIcons[pkg]
            InstalledAppInfo(
                label = info.loadLabel(pm).toString(),
                packageName = pkg,
                componentName = "$pkg/${info.activityInfo.name}",
                iconBitmap = iconCache[cacheKeyFor(pkg, customSpec, tintKey, packKey)]
            )
        }.sortedBy { it.label.lowercase() }.toMutableList()

        onBatchReady(apps.toList())

        val infoByPkg = uniqueInfos.associateBy { it.activityInfo.packageName }
        val missing = apps.filter { it.iconBitmap == null }
        if (missing.isEmpty()) return@withContext

        val prioritized = missing.sortedByDescending { priorityPackages.contains(it.packageName) }
        val stillMissing = ArrayList<InstalledAppInfo>()
        var updatedCount = 0
        val indexByPkg = apps.withIndex().associate { it.value.packageName to it.index }

        coroutineScope {
            val diskResults = prioritized.map { app ->
                async(Dispatchers.IO) {
                    val customSpec = customAppIcons[app.packageName]
                    val bmp = if (!customSpec.isNullOrBlank()) {
                        readIconFromDisk(customDir, app.packageName)
                            ?: if (iconTint == null) readIconFromDisk(persistentCustomDir, app.packageName) else null
                    } else {
                        readIconFromDisk(dir, app.packageName)
                    }
                    app to bmp
                }
            }.awaitAll()

            for ((app, bmp) in diskResults) {
                if (bmp != null) {
                    val customSpec = customAppIcons[app.packageName]
                    iconCache[cacheKeyFor(app.packageName, customSpec, tintKey, packKey)] = bmp
                    indexByPkg[app.packageName]?.let { idx ->
                        apps[idx] = app.copy(iconBitmap = bmp)
                        updatedCount++
                    }
                } else {
                    stillMissing.add(app)
                }
            }
        }
        if (updatedCount > 0) onBatchReady(apps.toList())
        if (stillMissing.isEmpty()) return@withContext

        val loadedPack = IconPackManager.loadIconPack(context, iconPackPackage)

        stillMissing.chunked(12).forEach { chunk ->
            val rendered = coroutineScope {
                chunk.map { app ->
                    async(Dispatchers.IO) {
                        val ri = infoByPkg[app.packageName] ?: return@async app to null
                        val customSpec = customAppIcons[app.packageName]
                        val imgBmp = runCatching {
                            val rawBmp = if (!customSpec.isNullOrBlank()) {
                                val parts = customSpec.split("|", limit = 2)
                                if (parts.size == 2) {
                                    IconPackManager.loadSingleDrawableBitmap(context, parts[0], parts[1], 128, tint = iconTint)
                                } else null
                            } else null
                            val finalBmp = rawBmp ?: run {
                                val native = ri.loadIcon(pm)
                                loadedPack?.loadIconBitmapFor(app.componentName, app.packageName, native, tint = iconTint)
                                    ?: renderDrawableToBitmap(native, 128)
                            }
                            val shouldCache = when {
                                !customSpec.isNullOrBlank() -> rawBmp != null
                                !iconPackPackage.isNullOrBlank() -> loadedPack != null
                                else -> true
                            }
                            if (shouldCache) {
                                writeIconToDisk(if (!customSpec.isNullOrBlank()) customDir else dir, app.packageName, finalBmp)
                            }
                            finalBmp.asImageBitmap() to shouldCache
                        }.getOrNull()
                        val outBmp = imgBmp?.first
                        if (outBmp != null && imgBmp.second) {
                            iconCache[cacheKeyFor(app.packageName, customSpec, tintKey, packKey)] = outBmp
                        }
                        app to outBmp
                    }
                }.awaitAll()
            }
            var batchChanged = false
            for ((app, imgBmp) in rendered) {
                if (imgBmp != null) {
                    indexByPkg[app.packageName]?.let { idx ->
                        apps[idx] = app.copy(iconBitmap = imgBmp)
                        batchChanged = true
                    }
                }
            }
            if (batchChanged) onBatchReady(apps.toList())
        }
    }

    fun loadAppShortcuts(context: Context, packageName: String): AppShortcutsResult {
        return runCatching {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
                ?: return AppShortcutsResult(emptyList(), hasHostPermission = false)
            val hasPerm = runCatching { launcherApps.hasShortcutHostPermission() }.getOrDefault(false)
            if (!hasPerm) return AppShortcutsResult(emptyList(), hasHostPermission = false)

            var flags = LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                flags = flags or LauncherApps.ShortcutQuery.FLAG_MATCH_CACHED
            }
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(packageName)
                setQueryFlags(flags)
            }
            val list = launcherApps.getShortcuts(query, Process.myUserHandle()) ?: emptyList()
            val density = context.resources.displayMetrics.densityDpi
            val items = list
                .filter { it.isEnabled }
                .sortedWith(compareByDescending<android.content.pm.ShortcutInfo> { it.isDeclaredInManifest }.thenBy { it.rank })
                .take(5)
                .map { sc ->
                    val label = (sc.shortLabel ?: sc.longLabel ?: sc.id).toString()
                    val iconBmp = runCatching {
                        val d = launcherApps.getShortcutIconDrawable(sc, density)
                        if (d != null) drawableToImageBitmap(d, 72) else null
                    }.getOrNull()
                    AppShortcutItem(sc.id, sc.`package`, label, iconBmp)
                }
            AppShortcutsResult(items, hasHostPermission = true)
        }.getOrElse {
            AppShortcutsResult(emptyList(), hasHostPermission = false)
        }
    }

    fun launchAppShortcut(context: Context, item: AppShortcutItem): Boolean = runCatching {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            ?: return false
        launcherApps.startShortcut(item.packageName, item.id, null, null, Process.myUserHandle())
        true
    }.getOrDefault(false)

    fun loadSingleShortcutIcon(context: Context, packageName: String, shortcutId: String): ImageBitmap? = runCatching {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            ?: return null
        if (!runCatching { launcherApps.hasShortcutHostPermission() }.getOrDefault(false)) return null
        var flags = LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
            LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
            LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            flags = flags or LauncherApps.ShortcutQuery.FLAG_MATCH_CACHED
        }
        val query = LauncherApps.ShortcutQuery().apply {
            setPackage(packageName)
            setShortcutIds(listOf(shortcutId))
            setQueryFlags(flags)
        }
        val info = launcherApps.getShortcuts(query, Process.myUserHandle())?.firstOrNull() ?: return null
        val density = context.resources.displayMetrics.densityDpi
        val d = launcherApps.getShortcutIconDrawable(info, density) ?: return null
        drawableToImageBitmap(d, 144)
    }.getOrNull()

    // 3-Mode Sound Cycle: Ring -> Vibrate -> Silent (DND) -> Ring
    fun cycleSoundMode(context: Context, currentMode: SoundMode, repo: PreferencesRepository): Pair<SoundMode, String> {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return currentMode to "Audio unavailable"
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

        val actualCurrent = readSoundMode(am)
        val next = when (actualCurrent) {
            SoundMode.RING -> SoundMode.VIBRATE
            SoundMode.VIBRATE -> SoundMode.SILENT
            SoundMode.SILENT -> SoundMode.RING
        }

        return runCatching {
            when (next) {
                SoundMode.VIBRATE -> {
                    val currentVol = am.getStreamVolume(AudioManager.STREAM_RING)
                    if (currentVol > 0) repo.saveRingVolume(currentVol)
                    am.ringerMode = AudioManager.RINGER_MODE_VIBRATE
                    val verified = readSoundMode(am)
                    verified to if (verified == SoundMode.VIBRATE) "Sound: Vibrate" else "Sound: ${verified.label}"
                }
                SoundMode.SILENT -> {
                    val hasPolicyAccess = nm?.isNotificationPolicyAccessGranted == true
                    if (!hasPolicyAccess) {
                        tryStart(context, Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                        return actualCurrent to "Grant Do Not Disturb access for Silent mode"
                    }
                    val currentVol = am.getStreamVolume(AudioManager.STREAM_RING)
                    if (currentVol > 0) repo.saveRingVolume(currentVol)
                    am.ringerMode = AudioManager.RINGER_MODE_SILENT
                    val verified = readSoundMode(am)
                    verified to if (verified == SoundMode.SILENT) "Sound: Silent" else "Sound: ${verified.label}"
                }
                SoundMode.RING -> {
                    val hasPolicyAccess = nm?.isNotificationPolicyAccessGranted == true
                    if (am.ringerMode == AudioManager.RINGER_MODE_SILENT && !hasPolicyAccess) {
                        tryStart(context, Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                        return actualCurrent to "Grant access to exit Silent mode"
                    }
                    if (hasPolicyAccess && nm != null &&
                        nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
                    ) {
                        runCatching { nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL) }
                    }
                    am.ringerMode = AudioManager.RINGER_MODE_NORMAL
                    runCatching { am.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_UNMUTE, 0) }
                    runCatching { am.adjustStreamVolume(AudioManager.STREAM_NOTIFICATION, AudioManager.ADJUST_UNMUTE, 0) }
                    val maxRing = am.getStreamMaxVolume(AudioManager.STREAM_RING).coerceAtLeast(1)
                    val restoreVol = repo.getSavedRingVolume((maxRing * 2) / 3).coerceIn(1, maxRing)
                    runCatching { am.setStreamVolume(AudioManager.STREAM_RING, restoreVol, 0) }
                    val verified = readSoundMode(am)
                    verified to if (verified == SoundMode.RING) "Sound: Ring" else "Sound: ${verified.label}"
                }
            }
        }.getOrElse {
            readSoundMode(am) to "Unable to switch sound mode"
        }
    }

    private fun readSoundMode(am: AudioManager?): SoundMode {
        if (am == null) return SoundMode.RING
        return when (am.ringerMode) {
            AudioManager.RINGER_MODE_VIBRATE -> SoundMode.VIBRATE
            AudioManager.RINGER_MODE_SILENT -> SoundMode.SILENT
            else -> {
                val ringVol = runCatching { am.getStreamVolume(AudioManager.STREAM_RING) }.getOrDefault(1)
                val ringMuted = runCatching { am.isStreamMute(AudioManager.STREAM_RING) }.getOrDefault(false)
                if (ringMuted || ringVol == 0) SoundMode.SILENT else SoundMode.RING
            }
        }
    }

    fun openAppInfo(context: Context, packageName: String) {
        tryStart(
            context,
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply { data = Uri.parse("package:$packageName") }
        )
    }

    fun searchPlayStore(context: Context, rawQuery: String) {
        val q = rawQuery.trim()
        if (q.isEmpty()) {
            tryStart(
                context,
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps"))
            )
            return
        }
        val encoded = Uri.encode(q)
        val playStoreIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=$encoded&c=apps"))
            .setPackage("com.android.vending")
        val anyMarketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=$encoded&c=apps"))
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=$encoded&c=apps"))
        tryStart(context, playStoreIntent, anyMarketIntent, webIntent)
    }

    fun uninstallApp(context: Context, packageName: String): Boolean {
        val pkgUri = Uri.parse("package:$packageName")
        val deleteIntent = Intent(Intent.ACTION_DELETE, pkgUri)
        val uninstallIntent = Intent(Intent.ACTION_UNINSTALL_PACKAGE, pkgUri).apply {
            putExtra(Intent.EXTRA_RETURN_RESULT, false)
        }
        val started = if (context is android.app.Activity) {
            runCatching { context.startActivity(deleteIntent); true }.getOrDefault(false) ||
                runCatching { context.startActivity(uninstallIntent); true }.getOrDefault(false)
        } else {
            tryStart(context, deleteIntent, uninstallIntent)
        }
        if (started) return true
        // Fallback for non-uninstallable system apps or restricted profiles: open App Info
        openAppInfo(context, packageName)
        return false
    }

    data class WidgetResizeConstraints(
        val canResizeHorizontal: Boolean,
        val canResizeVertical: Boolean,
        val minSpanX: Int,
        val minSpanY: Int,
        val maxSpanX: Int,
        val maxSpanY: Int
    )

    fun widgetCellMetrics(screenWidthDp: Int): Triple<Int, Int, Int> {
        val cols = 4
        val gapDp = 8
        val cellWidthDp = ((screenWidthDp - 24 - gapDp * (cols - 1)) / cols).coerceAtLeast(48)
        val cellHeightDp = cellWidthDp.coerceIn(72, 102)
        return Triple(cellWidthDp, cellHeightDp, gapDp)
    }

    private fun pxToDp(context: Context, px: Int): Float {
        val density = context.resources.displayMetrics.density.coerceAtLeast(0.5f)
        return px / density
    }

    private fun dpToSpanCeil(dp: Float, cellDp: Int, gapDp: Int): Int {
        if (dp <= 0f) return 1
        return ceil(((dp + gapDp) / (cellDp + gapDp)).toDouble()).toInt().coerceAtLeast(1)
    }

    private fun dpToSpanFloor(dp: Float, cellDp: Int, gapDp: Int): Int {
        if (dp <= 0f) return 12
        return kotlin.math.floor(((dp + gapDp) / (cellDp + gapDp)).toDouble()).toInt().coerceAtLeast(1)
    }

    fun defaultWidgetSpan(
        context: Context,
        info: android.appwidget.AppWidgetProviderInfo,
        screenWidthDp: Int = context.resources.configuration.screenWidthDp
    ): Pair<Int, Int> {
        val (cellWidthDp, cellHeightDp, gapDp) = widgetCellMetrics(screenWidthDp)
        val cols = 4
        val targetW = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) info.targetCellWidth else 0
        val targetH = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) info.targetCellHeight else 0

        val rawSpanX = if (targetW > 0) {
            targetW
        } else if (info.minWidth > 0) {
            dpToSpanCeil(pxToDp(context, info.minWidth), cellWidthDp, gapDp)
        } else {
            1
        }
        val rawSpanY = if (targetH > 0) {
            targetH
        } else if (info.minHeight > 0) {
            dpToSpanCeil(pxToDp(context, info.minHeight), cellHeightDp, gapDp)
        } else {
            1
        }
        return rawSpanX.coerceIn(1, cols) to rawSpanY.coerceIn(1, 12)
    }

    fun widgetResizeConstraints(
        context: Context,
        info: android.appwidget.AppWidgetProviderInfo,
        cellWidthDp: Int,
        cellHeightDp: Int,
        gapDp: Int
    ): WidgetResizeConstraints {
        val cols = 4
        val canH = (info.resizeMode and android.appwidget.AppWidgetProviderInfo.RESIZE_HORIZONTAL) != 0
        val canV = (info.resizeMode and android.appwidget.AppWidgetProviderInfo.RESIZE_VERTICAL) != 0
        val minWPx = if (info.minResizeWidth > 0) info.minResizeWidth else info.minWidth
        val minHPx = if (info.minResizeHeight > 0) info.minResizeHeight else info.minHeight
        val minSpanX = if (minWPx > 0) dpToSpanCeil(pxToDp(context, minWPx), cellWidthDp, gapDp).coerceIn(1, cols) else 1
        val minSpanY = if (minHPx > 0) dpToSpanCeil(pxToDp(context, minHPx), cellHeightDp, gapDp).coerceIn(1, 12) else 1
        val maxWPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) info.maxResizeWidth else 0
        val maxHPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) info.maxResizeHeight else 0
        val maxSpanX = if (maxWPx > 0) dpToSpanFloor(pxToDp(context, maxWPx), cellWidthDp, gapDp).coerceIn(minSpanX, cols) else cols
        val maxSpanY = if (maxHPx > 0) dpToSpanFloor(pxToDp(context, maxHPx), cellHeightDp, gapDp).coerceIn(minSpanY, 12) else 12
        return WidgetResizeConstraints(canH, canV, minSpanX, minSpanY, maxSpanX, maxSpanY)
    }

    suspend fun shareAppApk(context: Context, packageName: String, label: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val appInfo = context.packageManager.getApplicationInfo(packageName, 0)
                val sourceApk = File(appInfo.sourceDir)
                val shareDir = File(context.cacheDir, "shared_apks").apply { mkdirs() }
                shareDir.listFiles()?.forEach { runCatching { it.delete() } }

                val safeName = label.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { packageName }
                val destApk = File(shareDir, "$safeName.apk")
                FileInputStream(sourceApk).use { input -> FileOutputStream(destApk).use { output -> input.copyTo(output) } }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", destApk)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/vnd.android.package-archive"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TITLE, "$label APK")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share $label APK").apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
                true
            }.getOrElse {
                runCatching {
                    val textIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "$label — https://play.google.com/store/apps/details?id=$packageName")
                    }
                    context.startActivity(Intent.createChooser(textIntent, "Share $label").apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
                    true
                }.getOrDefault(false)
            }
        }

    fun loadWidgetGroups(context: Context, appWidgetManager: AppWidgetManager): List<WidgetProviderGroup> {
        val pm = context.packageManager
        val densityDpi = context.resources.displayMetrics.densityDpi.coerceAtLeast(DisplayMetrics.DENSITY_MEDIUM)
        val providers = runCatching { appWidgetManager.installedProviders }.getOrDefault(emptyList())

        val appLabelCache = HashMap<String, String>()
        val appIconCache = HashMap<String, ImageBitmap?>()

        val items = providers.mapNotNull { info ->
            val pkg = info.provider.packageName
            if (pkg == context.packageName) return@mapNotNull null
            val appLabel = appLabelCache.getOrPut(pkg) {
                runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
            }
            val appIcon = appIconCache.getOrPut(pkg) {
                runCatching { drawableToImageBitmap(pm.getApplicationIcon(pkg), 84) }.getOrNull()
            }
            val widgetLabel = runCatching { info.loadLabel(pm) }.getOrDefault(appLabel)
            val previewBmp = runCatching {
                val preview = info.loadPreviewImage(context, densityDpi)
                if (preview != null) drawableToPreviewBitmap(preview, 360, 180) else null
            }.getOrNull()
            val iconBmp = runCatching {
                val icon = info.loadIcon(context, densityDpi)
                if (icon != null) drawableToImageBitmap(icon, 84) else appIcon
            }.getOrDefault(appIcon)
            val (spanX, spanY) = defaultWidgetSpan(context, info)
            WidgetProviderItem(info.provider, widgetLabel, pkg, appLabel, spanX, spanY, previewBmp, iconBmp)
        }

        return items.groupBy { it.appPackage }
            .map { (pkg, list) ->
                WidgetProviderGroup(pkg, list.first().appLabel, appIconCache[pkg], list.sortedBy { it.label.lowercase() })
            }
            .sortedBy { it.appLabel.lowercase() }
    }

    fun loadWidgetItemsForApp(
        context: Context,
        appWidgetManager: AppWidgetManager,
        packageName: String
    ): List<WidgetProviderItem> {
        val pm = context.packageManager
        val densityDpi = context.resources.displayMetrics.densityDpi.coerceAtLeast(DisplayMetrics.DENSITY_MEDIUM)
        val providers = runCatching { appWidgetManager.installedProviders }.getOrDefault(emptyList())
            .filter { it.provider.packageName == packageName }
        if (providers.isEmpty()) return emptyList()
        val appLabel = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString() }
            .getOrDefault(packageName)
        val appIcon = runCatching {
            drawableToImageBitmap(pm.getApplicationIcon(packageName), 84)
        }.getOrNull()
        return providers.map { info ->
            val widgetLabel = runCatching { info.loadLabel(pm) }.getOrDefault(appLabel)
            val previewBmp = runCatching {
                val preview = info.loadPreviewImage(context, densityDpi)
                if (preview != null) drawableToPreviewBitmap(preview, 280, 140) else null
            }.getOrNull()
            val iconBmp = runCatching {
                val icon = info.loadIcon(context, densityDpi)
                if (icon != null) drawableToImageBitmap(icon, 84) else appIcon
            }.getOrDefault(appIcon)
            val (spanX, spanY) = defaultWidgetSpan(context, info)
            WidgetProviderItem(info.provider, widgetLabel, packageName, appLabel, spanX, spanY, previewBmp, iconBmp)
        }.sortedBy { it.label.lowercase() }
    }

    private fun renderDrawableToBitmap(drawable: Drawable, targetSize: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            return if (bmp.width > targetSize + 32 || bmp.height > targetSize + 32) {
                Bitmap.createScaledBitmap(bmp, targetSize, targetSize, true)
            } else bmp
        }
        val bmp = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, targetSize, targetSize)
        drawable.draw(canvas)
        return bmp
    }

    private fun drawableToImageBitmap(drawable: Drawable, targetSize: Int): ImageBitmap =
        renderDrawableToBitmap(drawable, targetSize).asImageBitmap()

    private fun drawableToPreviewBitmap(drawable: Drawable, maxW: Int, maxH: Int): ImageBitmap {
        val rawW = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxW
        val rawH = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxH
        val scale = minOf(maxW.toFloat() / rawW, maxH.toFloat() / rawH, 1.5f)
        val w = (rawW * scale).toInt().coerceIn(64, maxW)
        val h = (rawH * scale).toInt().coerceIn(64, maxH)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(canvas)
        return bmp.asImageBitmap()
    }

    fun isDefaultLauncher(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) return rm.isRoleHeld(RoleManager.ROLE_HOME)
        }
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val res = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return res?.activityInfo?.packageName == context.packageName
    }

    fun createDefaultLauncherRequestIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                return runCatching { rm.createRequestRoleIntent(RoleManager.ROLE_HOME) }.getOrNull()
            }
        }
        return null
    }

    fun openHomeLauncherPickerFallback(context: Context) {
        tryStart(context, Intent(Settings.ACTION_HOME_SETTINGS), Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS), Intent(Settings.ACTION_SETTINGS))
    }

    fun openSystemWallpaperPicker(context: Context): Boolean {
        return tryStart(context, Intent(Intent.ACTION_SET_WALLPAPER), Intent(Settings.ACTION_DISPLAY_SETTINGS))
    }

    fun copyCustomWallpaper(context: Context, uri: Uri, destFile: File): ImageBitmap? = runCatching {
        val stream = context.contentResolver.openInputStream(uri) ?: return null
        val tmp = File(destFile.parentFile, "${destFile.name}.tmp")
        stream.use { input ->
            FileOutputStream(tmp).use { output -> input.copyTo(output) }
        }
        if (tmp.length() <= 0L) {
            tmp.delete()
            return null
        }
        if (!tmp.renameTo(destFile)) {
            destFile.delete()
            if (!tmp.renameTo(destFile)) {
                tmp.delete()
                return null
            }
        }
        loadBitmapFromFile(destFile)
    }.getOrNull()

    fun loadBitmapFromFile(file: File): ImageBitmap? {
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
            BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
        }.getOrNull()
    }

    /** Fast downscaled 2-pass box blur for custom wallpapers on Android 8–11 (API < 31). */
    fun blurBitmapFast(source: ImageBitmap, radius: Int): ImageBitmap = runCatching {
        val r = radius.coerceIn(1, 12)
        val raw = source.asAndroidBitmap()
        val software = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && raw.config == Bitmap.Config.HARDWARE) {
            raw.copy(Bitmap.Config.ARGB_8888, false)
        } else raw
        val maxSide = 180
        val aspect = if (software.height > 0) software.width.toFloat() / software.height.toFloat() else 1f
        val w = if (software.width >= software.height) maxSide else (maxSide * aspect).toInt().coerceAtLeast(24)
        val h = if (software.height > software.width) maxSide else (maxSide / aspect).toInt().coerceAtLeast(24)
        val scaled = Bitmap.createScaledBitmap(software, w, h, true)
        val mutable = if (scaled.isMutable) scaled else scaled.copy(Bitmap.Config.ARGB_8888, true)
        if (software !== raw) software.recycle()
        if (mutable !== scaled) scaled.recycle()

        val pix = IntArray(w * h)
        val tmp = IntArray(w * h)
        mutable.getPixels(pix, 0, w, 0, 0, w, h)
        val div = r * 2 + 1
        repeat(2) {
            // Horizontal pass
            for (y in 0 until h) {
                val rowOff = y * w
                var rSum = 0; var gSum = 0; var bSum = 0
                for (dx in -r..r) {
                    val p = pix[rowOff + dx.coerceIn(0, w - 1)]
                    rSum += (p shr 16) and 0xFF
                    gSum += (p shr 8) and 0xFF
                    bSum += p and 0xFF
                }
                for (x in 0 until w) {
                    tmp[rowOff + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                    val addP = pix[rowOff + (x + r + 1).coerceIn(0, w - 1)]
                    val remP = pix[rowOff + (x - r).coerceIn(0, w - 1)]
                    rSum += ((addP shr 16) and 0xFF) - ((remP shr 16) and 0xFF)
                    gSum += ((addP shr 8) and 0xFF) - ((remP shr 8) and 0xFF)
                    bSum += (addP and 0xFF) - (remP and 0xFF)
                }
            }
            // Vertical pass
            for (x in 0 until w) {
                var rSum = 0; var gSum = 0; var bSum = 0
                for (dy in -r..r) {
                    val p = tmp[dy.coerceIn(0, h - 1) * w + x]
                    rSum += (p shr 16) and 0xFF
                    gSum += (p shr 8) and 0xFF
                    bSum += p and 0xFF
                }
                for (y in 0 until h) {
                    pix[y * w + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                    val addP = tmp[(y + r + 1).coerceIn(0, h - 1) * w + x]
                    val remP = tmp[(y - r).coerceIn(0, h - 1) * w + x]
                    rSum += ((addP shr 16) and 0xFF) - ((remP shr 16) and 0xFF)
                    gSum += ((addP shr 8) and 0xFF) - ((remP shr 8) and 0xFF)
                    bSum += (addP and 0xFF) - (remP and 0xFF)
                }
            }
        }
        mutable.setPixels(pix, 0, w, 0, 0, w, h)
        mutable.asImageBitmap()
    }.getOrDefault(source)

    @SuppressLint("MissingPermission")
    fun readDeviceStatus(context: Context): DeviceStatusSnapshot {
        val batteryIntent = runCatching { context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }.getOrNull()
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeCaps = runCatching { cm?.getNetworkCapabilities(cm.activeNetwork) }.getOrNull()

        val wifiEnabled = runCatching {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
            wm?.isWifiEnabled == true
        }.getOrDefault(false)
        val wifiConnected = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

        val btEnabled = runCatching {
            (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter?.isEnabled == true
        }.getOrDefault(false)

        val airplaneOn = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }.getOrDefault(false)

        val mobileDataOn = runCatching {
            val cellularActive = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
            val setting = Settings.Global.getInt(context.contentResolver, "mobile_data", -1)
            when {
                airplaneOn -> false
                cellularActive -> true
                setting == 1 -> true
                setting == 0 -> false
                else -> false
            }
        }.getOrElse {
            !airplaneOn && activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        }

        val autoBrightness = runCatching {
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        }.getOrDefault(false)

        val soundMode = readSoundMode(
            context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        )

        return DeviceStatusSnapshot(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            isWifiEnabled = wifiEnabled || wifiConnected,
            isWifiConnected = wifiConnected,
            isBluetoothEnabled = btEnabled,
            isAirplaneModeOn = airplaneOn,
            isMobileDataOn = mobileDataOn,
            isFlashlightOn = torchEnabledState,
            isAutoBrightness = autoBrightness,
            soundMode = soundMode
        )
    }

    fun findTorchCameraId(cm: CameraManager): String? = runCatching {
        val ids = cm.cameraIdList
        // Prefer back-facing camera with flash unit
        ids.firstOrNull { id ->
            val chars = cm.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        } ?: ids.firstOrNull { id ->
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrNull()

    fun toggleFlashlight(context: Context): Result<Boolean> = runCatching {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = findTorchCameraId(cm) ?: error("No flashlight available")
        val next = !torchEnabledState
        cm.setTorchMode(cameraId, next)
        torchEnabledState = next
        next
    }

    private fun openClockApp(context: Context): Boolean {
        // 1. Standard AlarmClock intents
        if (tryStart(
                context,
                Intent(AlarmClock.ACTION_SHOW_ALARMS),
                Intent(AlarmClock.ACTION_SHOW_TIMERS)
            )
        ) {
            return true
        }

        // 2. Well-known OEM & Google Clock packages
        val knownClockPackages = listOf(
            "com.google.android.deskclock",
            "com.sec.android.app.clockpackage",
            "com.android.deskclock",
            "com.oneplus.deskclock",
            "com.oplus.alarmclock",
            "com.coloros.alarmclock",
            "com.miui.clock",
            "com.vivo.alarmclock",
            "com.asus.deskclock",
            "com.huawei.deskclock",
            "com.htc.android.worldclock",
            "com.lge.clock"
        )
        for (pkg in knownClockPackages) {
            if (launchAppPackage(context, pkg)) return true
        }

        // 3. Fallback: scan installed launcher apps for any clock app
        return runCatching {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            val match = resolved.firstOrNull { ri ->
                val pkg = ri.activityInfo.packageName.lowercase()
                pkg != context.packageName && (
                    pkg.contains("deskclock") ||
                        pkg.contains("alarmclock") ||
                        pkg.contains("clockpackage") ||
                        pkg.endsWith(".clock")
                    )
            }
            if (match != null) launchAppPackage(context, match.activityInfo.packageName) else false
        }.getOrDefault(false)
    }

    fun launchAppPackage(context: Context, packageName: String): Boolean = try {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }

    fun launchShortcut(
        context: Context,
        slot: QuickActionSlot,
        currentSoundMode: SoundMode,
        repo: PreferencesRepository,
        onOpenDiscover: () -> Unit,
        onOpenSearch: () -> Unit,
        onEditEmptySlot: () -> Unit,
        onFlashlightToggled: (Boolean) -> Unit,
        onSoundModeChanged: (SoundMode) -> Unit,
        onFeedback: (String) -> Unit
    ) {
        when (slot.type) {
            QuickActionType.EMPTY -> onEditEmptySlot()
            QuickActionType.DISCOVER -> onOpenDiscover()
            QuickActionType.REMINDERS -> {
                val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").appendPath(System.currentTimeMillis().toString())
                if (!tryStart(context, Intent(Intent.ACTION_VIEW).setData(builder.build()), Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR))) {
                    onOpenDiscover()
                }
            }
            QuickActionType.SEARCH -> onOpenSearch()
            QuickActionType.MUSIC -> if (!tryStart(context, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC))) onFeedback("No music app found")
            QuickActionType.MESSAGES -> if (!tryStart(context, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING), Intent(Intent.ACTION_VIEW, Uri.parse("sms:")))) onFeedback("No messaging app found")
            QuickActionType.PHONE -> if (!tryStart(context, Intent(Intent.ACTION_DIAL))) onFeedback("Dialer unavailable")
            QuickActionType.CAMERA -> if (!tryStart(context, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), Intent(MediaStore.ACTION_IMAGE_CAPTURE))) onFeedback("No camera app found")
            QuickActionType.BROWSER -> tryStart(context, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER), Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")))
            QuickActionType.MAPS -> if (!tryStart(context, Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")))) onFeedback("No maps app found")
            QuickActionType.CLOCK -> if (!openClockApp(context)) onFeedback("No clock app found")
            QuickActionType.CALCULATOR -> if (!tryStart(context, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR))) onFeedback("No calculator app found")
            QuickActionType.CALENDAR -> {
                val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").appendPath(System.currentTimeMillis().toString())
                if (!tryStart(context, Intent(Intent.ACTION_VIEW).setData(builder.build()), Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR))) onFeedback("No calendar app found")
            }
            QuickActionType.SETTINGS -> tryStart(context, Intent(Settings.ACTION_SETTINGS))
            QuickActionType.WIFI -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) tryStart(context, Intent(Settings.Panel.ACTION_WIFI), Intent(Settings.ACTION_WIFI_SETTINGS))
                else tryStart(context, Intent(Settings.ACTION_WIFI_SETTINGS))
            }
            QuickActionType.BLUETOOTH -> tryStart(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            QuickActionType.AIRPLANE -> tryStart(context, Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
            QuickActionType.DATA -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) tryStart(context, Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY), Intent(Settings.ACTION_DATA_ROAMING_SETTINGS), Intent(Settings.ACTION_WIRELESS_SETTINGS))
                else tryStart(context, Intent(Settings.ACTION_DATA_ROAMING_SETTINGS))
            }
            QuickActionType.FLASHLIGHT -> toggleFlashlight(context).onSuccess { onFlashlightToggled(it) }.onFailure { onFeedback(it.message ?: "Torch unavailable") }
            QuickActionType.SOUND -> {
                val (newMode, message) = cycleSoundMode(context, currentSoundMode, repo)
                onSoundModeChanged(newMode)
                onFeedback(message)
            }
            QuickActionType.DISPLAY -> tryStart(context, Intent(Settings.ACTION_DISPLAY_SETTINGS))
            QuickActionType.BATTERY -> tryStart(context, Intent(Intent.ACTION_POWER_USAGE_SUMMARY), Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
            QuickActionType.CUSTOM_APP -> {
                val pkg = slot.customPackage
                if (pkg.isNullOrBlank() || !launchAppPackage(context, pkg)) onFeedback("App unavailable — long-press to change")
            }
        }
    }

    fun launchVoiceSearch(context: Context, onFallback: () -> Unit) {
        val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search...")
        }
        if (!tryStart(context, speechIntent, Intent(Intent.ACTION_VOICE_COMMAND))) onFallback()
    }

    fun launchWebSearch(context: Context, query: String): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return false
        return tryStart(
            context,
            Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, trimmed),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${URLEncoder.encode(trimmed, "UTF-8")}"))
        )
    }

    // Strictly opens in user's current external browser (NO WebView / built-in browser engine)
    fun openUrlInBrowser(context: Context, rawUrl: String): Boolean {
        val normalized = FaviconManager.normalizeUrl(rawUrl) ?: return false
        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        return tryStart(context, viewIntent)
    }

    fun launchWebSearchWithEngine(context: Context, query: String, engine: SearchEngine): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return false
        if (FaviconManager.looksLikeUrl(trimmed)) {
            return openUrlInBrowser(context, trimmed)
        }
        val url = engine.searchUrl(trimmed)
        return openUrlInBrowser(context, url)
    }

    fun hasInternetConnection(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)

    fun copyToClipboard(context: Context, label: String, text: String) {
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            cm?.setPrimaryClip(android.content.ClipData.newPlainText(label, text))
        }
    }

    private fun tryStart(context: Context, vararg intents: Intent): Boolean {
        for (intent in intents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return true
            } catch (_: ActivityNotFoundException) {
                continue
            } catch (_: SecurityException) {
                continue
            } catch (_: Exception) {
                continue
            }
        }
        return false
    }
}
