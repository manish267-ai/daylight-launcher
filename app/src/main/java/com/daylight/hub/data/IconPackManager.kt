package com.daylight.hub.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import kotlin.math.abs

data class IconPackInfo(
    val packageName: String,
    val label: String,
    val iconBitmap: ImageBitmap? = null
)

class LoadedIconPack(
    val packageName: String,
    private val resources: Resources,
    private val componentMap: Map<String, String>,
    private val packageMap: Map<String, String>,
    private val iconBacks: List<String>,
    private val iconMask: String?,
    private val iconUpon: String?,
    private val scale: Float
) {
    private val resIdCache = java.util.concurrent.ConcurrentHashMap<String, Int>()

    private fun resolveDrawableId(name: String): Int =
        resIdCache.getOrPut(name) { resources.getIdentifier(name, "drawable", packageName) }

    fun loadIconBitmapFor(componentName: String, packageName: String, fallbackDrawable: Drawable): Bitmap? {
        val exactKey = "ComponentInfo{$componentName}"
        val drawableName = componentMap[exactKey]
            ?: componentMap[componentName]
            ?: packageMap[packageName]

        if (drawableName != null) {
            val resId = resolveDrawableId(drawableName)
            if (resId != 0) {
                runCatching {
                    val d = resources.getDrawable(resId, null)
                    return renderDrawableToBitmap(d, 128)
                }
            }
        }

        if (iconBacks.isNotEmpty() || iconMask != null || iconUpon != null) {
            return runCatching { compositeUnthemedIconToBitmap(packageName, fallbackDrawable, 128) }.getOrNull()
        }
        return null
    }

    fun loadIconFor(componentName: String, packageName: String, fallbackDrawable: Drawable): ImageBitmap? =
        loadIconBitmapFor(componentName, packageName, fallbackDrawable)?.asImageBitmap()

    private fun compositeUnthemedIcon(seedPkg: String, fallback: Drawable, size: Int): ImageBitmap =
        compositeUnthemedIconToBitmap(seedPkg, fallback, size).asImageBitmap()

    private fun compositeUnthemedIconToBitmap(seedPkg: String, fallback: Drawable, size: Int): Bitmap {
        val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // Draw iconback
        if (iconBacks.isNotEmpty()) {
            val backName = iconBacks[abs(seedPkg.hashCode()) % iconBacks.size]
            val backId = resources.getIdentifier(backName, "drawable", packageName)
            if (backId != 0) {
                val backBmp = renderDrawableToBitmap(resources.getDrawable(backId, null), size)
                canvas.drawBitmap(backBmp, 0f, 0f, paint)
            }
        }

        // Prepare scaled app icon
        val appLayer = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val appCanvas = Canvas(appLayer)
        val innerSize = (size * scale.coerceIn(0.45f, 1.0f)).toInt()
        val offset = (size - innerSize) / 2
        val safeFallback = fallback.constantState?.newDrawable()?.mutate() ?: fallback.mutate()
        safeFallback.setBounds(offset, offset, offset + innerSize, offset + innerSize)
        safeFallback.draw(appCanvas)

        // Apply iconmask if present
        if (iconMask != null) {
            val maskId = resources.getIdentifier(iconMask, "drawable", packageName)
            if (maskId != 0) {
                val maskBmp = renderDrawableToBitmap(resources.getDrawable(maskId, null), size)
                val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
                }
                appCanvas.drawBitmap(maskBmp, 0f, 0f, maskPaint)
            }
        }

        canvas.drawBitmap(appLayer, 0f, 0f, paint)

        // Draw iconupon overlay
        if (iconUpon != null) {
            val uponId = resources.getIdentifier(iconUpon, "drawable", packageName)
            if (uponId != 0) {
                val uponBmp = renderDrawableToBitmap(resources.getDrawable(uponId, null), size)
                canvas.drawBitmap(uponBmp, 0f, 0f, paint)
            }
        }
        return result
    }

    private fun renderDrawable(drawable: Drawable, size: Int): ImageBitmap =
        renderDrawableToBitmap(drawable, size).asImageBitmap()

    private fun renderDrawableToBitmap(drawable: Drawable, size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        return bmp
    }
}

object IconPackManager {

    private val ICON_PACK_ACTIONS = listOf(
        "org.adw.launcher.THEMES",
        "com.novalauncher.THEME",
        "com.anddoes.launcher.THEME",
        "com.gau.go.launcherex.theme",
        "org.adw.launcher.icons.ACTION_PICK_ICON"
    )

    fun discoverIconPacks(context: Context): List<IconPackInfo> {
        val pm = context.packageManager
        val found = LinkedHashMap<String, IconPackInfo>()

        for (action in ICON_PACK_ACTIONS) {
            val intent = Intent(action)
            val infos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            for (info in infos) {
                val pkg = info.activityInfo.packageName
                if (pkg == context.packageName || found.containsKey(pkg)) continue
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
                val iconBmp = runCatching {
                    val d = info.loadIcon(pm)
                    val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
                    val c = Canvas(bmp)
                    d.setBounds(0, 0, 96, 96)
                    d.draw(c)
                    bmp.asImageBitmap()
                }.getOrNull()
                found[pkg] = IconPackInfo(pkg, label, iconBmp)
            }
        }
        return found.values.sortedBy { it.label.lowercase() }
    }

    fun loadIconPack(context: Context, packPackage: String?): LoadedIconPack? {
        if (packPackage.isNullOrBlank()) return null
        return runCatching {
            val pm = context.packageManager
            val res = pm.getResourcesForApplication(packPackage)

            val componentMap = HashMap<String, String>(512)
            val packageMap = HashMap<String, String>(256)
            val iconBacks = ArrayList<String>()
            var iconMask: String? = null
            var iconUpon: String? = null
            var scale = 1.0f

            var parsedAny = false
            withXmlOrAssetParser(res, packPackage, "appfilter") { parser ->
                parsedAny = true
                var eventType = parser.eventType
                while (eventType != XmlPullParser.END_DOCUMENT) {
                    if (eventType == XmlPullParser.START_TAG) {
                        when (parser.name) {
                            "item" -> {
                                val component = parser.getAttributeValue(null, "component")
                                val drawable = parser.getAttributeValue(null, "drawable")
                                if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                                    componentMap[component] = drawable
                                    val inner = component.removePrefix("ComponentInfo{").removeSuffix("}")
                                    val pkg = inner.substringBefore("/")
                                    if (pkg.isNotBlank() && !packageMap.containsKey(pkg)) {
                                        packageMap[pkg] = drawable
                                    }
                                }
                            }
                            "iconback" -> {
                                for (i in 0 until parser.attributeCount) {
                                    if (parser.getAttributeName(i).startsWith("img")) {
                                        parser.getAttributeValue(i)?.takeIf { it.isNotBlank() }?.let { iconBacks.add(it) }
                                    }
                                }
                            }
                            "iconmask" -> {
                                iconMask = parser.getAttributeValue(null, "img1")
                                    ?: parser.getAttributeValue(null, "img")
                            }
                            "iconupon" -> {
                                iconUpon = parser.getAttributeValue(null, "img1")
                                    ?: parser.getAttributeValue(null, "img")
                            }
                            "scale" -> {
                                scale = parser.getAttributeValue(null, "factor")?.toFloatOrNull() ?: 1.0f
                            }
                        }
                    }
                    eventType = parser.next()
                }
            }
            if (!parsedAny) return null

            LoadedIconPack(
                packageName = packPackage,
                resources = res,
                componentMap = componentMap,
                packageMap = packageMap,
                iconBacks = iconBacks,
                iconMask = iconMask,
                iconUpon = iconUpon,
                scale = scale
            )
        }.getOrNull()
    }

    fun listDrawableNames(context: Context, packPackage: String): List<String> {
        return runCatching {
            val res = context.packageManager.getResourcesForApplication(packPackage)
            val found = LinkedHashSet<String>()

            // 1. Try res/xml/drawable.xml or assets/drawable.xml
            withXmlOrAssetParser(res, packPackage, "drawable") { drawableXmlParser ->
                var event = drawableXmlParser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && drawableXmlParser.name == "item") {
                        val name = drawableXmlParser.getAttributeValue(null, "drawable")
                        if (!name.isNullOrBlank()) found.add(name)
                    }
                    event = drawableXmlParser.next()
                }
            }

            // 2. Also include unique drawables referenced in appfilter.xml
            withXmlOrAssetParser(res, packPackage, "appfilter") { filterParser ->
                var event = filterParser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && filterParser.name == "item") {
                        val name = filterParser.getAttributeValue(null, "drawable")
                        if (!name.isNullOrBlank()) found.add(name)
                    }
                    event = filterParser.next()
                }
            }

            found.sortedBy { it.lowercase() }
        }.getOrDefault(emptyList())
    }

    fun loadSingleDrawableBitmap(context: Context, packPackage: String, drawableName: String, size: Int = 128): Bitmap? {
        return runCatching {
            val res = context.packageManager.getResourcesForApplication(packPackage)
            val id = res.getIdentifier(drawableName, "drawable", packPackage)
            if (id == 0) return null
            val d = res.getDrawable(id, null)
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            d.setBounds(0, 0, size, size)
            d.draw(canvas)
            bmp
        }.getOrNull()
    }

    private inline fun withXmlOrAssetParser(
        res: Resources,
        packPackage: String,
        baseName: String,
        block: (XmlPullParser) -> Unit
    ) {
        val xmlId = res.getIdentifier(baseName, "xml", packPackage)
        if (xmlId != 0) {
            val parser = runCatching { res.getXml(xmlId) }.getOrNull() ?: return
            try {
                block(parser)
            } finally {
                runCatching { parser.close() }
            }
            return
        }
        val stream = runCatching { res.assets.open("$baseName.xml") }.getOrNull() ?: return
        stream.use { input ->
            val parser = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
                .newPullParser().apply { setInput(input, "UTF-8") }
            block(parser)
        }
    }
}
