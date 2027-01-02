package com.daylight.hub.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import kotlin.math.abs

data class IconTintColors(
    val bgArgb: Int,
    val fgArgb: Int,
    val cacheKey: String
)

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

    fun loadIconBitmapFor(
        componentName: String,
        packageName: String,
        fallbackDrawable: Drawable,
        tint: IconTintColors? = null
    ): Bitmap? {
        val exactKey = "ComponentInfo{$componentName}"
        val drawableName = componentMap[exactKey]
            ?: componentMap[componentName]
            ?: packageMap[packageName]

        if (drawableName != null) {
            val resId = resolveDrawableId(drawableName)
            if (resId != 0) {
                runCatching {
                    val raw = resources.getDrawable(resId, null)
                    val d = raw.constantState?.newDrawable(resources)?.mutate() ?: raw.mutate()
                    return if (tint != null) {
                        IconPackManager.recolorDrawableToPreset(d, tint, 128)
                    } else {
                        renderDrawableToBitmap(d, 128)
                    }
                }
            }
        }

        if (iconBacks.isNotEmpty() || iconMask != null || iconUpon != null) {
            return runCatching {
                val bmp = compositeUnthemedIconToBitmap(packageName, fallbackDrawable, 128)
                if (tint != null) IconPackManager.mapBitmapToPresetDuotone(bmp, tint.bgArgb, tint.fgArgb) else bmp
            }.getOrNull()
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
                val rawBack = resources.getDrawable(backId, null)
                val backDrawable = rawBack.constantState?.newDrawable(resources)?.mutate() ?: rawBack.mutate()
                val backBmp = renderDrawableToBitmap(backDrawable, size)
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
                val rawMask = resources.getDrawable(maskId, null)
                val maskDrawable = rawMask.constantState?.newDrawable(resources)?.mutate() ?: rawMask.mutate()
                val maskBmp = renderDrawableToBitmap(maskDrawable, size)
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
                val rawUpon = resources.getDrawable(uponId, null)
                val uponDrawable = rawUpon.constantState?.newDrawable(resources)?.mutate() ?: rawUpon.mutate()
                val uponBmp = renderDrawableToBitmap(uponDrawable, size)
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
                                scale = parser.getAttributeValue(null, "factor")?.toFloatOrNull()?.takeIf { it.isFinite() } ?: 1.0f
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
            runCatching {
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
            }

            // 2. Also include unique drawables referenced in appfilter.xml
            runCatching {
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
            }

            found.sortedBy { it.lowercase() }
        }.getOrDefault(emptyList())
    }

    fun loadSingleDrawableBitmap(
        context: Context,
        packPackage: String,
        drawableName: String,
        size: Int = 128,
        tint: IconTintColors? = null
    ): Bitmap? {
        return runCatching {
            val res = context.packageManager.getResourcesForApplication(packPackage)
            val id = res.getIdentifier(drawableName, "drawable", packPackage)
            if (id == 0) return null
            val rawDrawable = res.getDrawable(id, null)
            val d = rawDrawable.constantState?.newDrawable(res)?.mutate() ?: rawDrawable.mutate()
            if (tint != null) {
                recolorDrawableToPreset(d, tint, size)
            } else {
                val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                d.setBounds(0, 0, size, size)
                d.draw(canvas)
                bmp
            }
        }.getOrNull()
    }

    fun recolorDrawableToPreset(drawable: Drawable, tint: IconTintColors, size: Int = 128): Bitmap {
        // Always render the exact same composite drawable the icon pack normally displays
        // (never swap in AdaptiveIconDrawable.monochrome, strip backgrounds, or alter bounds).
        val copy = drawable.constantState?.newDrawable()?.mutate() ?: drawable.mutate()
        val raw = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(raw)
        copy.setBounds(0, 0, size, size)
        copy.draw(canvas)
        return mapBitmapToPresetDuotone(raw, tint.bgArgb, tint.fgArgb)
    }

    fun mapBitmapToPresetDuotone(src: Bitmap, bgArgb: Int, fgArgb: Int): Bitmap {
        val w = src.width
        val h = src.height
        val count = w * h
        val pixels = IntArray(count)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        var minLum = 1f
        var maxLum = 0f
        var opaqueCount = 0
        val edgeLums = ArrayList<Float>(w * 2)
        val edgeRs = ArrayList<Int>(w * 2)
        val edgeGs = ArrayList<Int>(w * 2)
        val edgeBs = ArrayList<Int>(w * 2)

        for (y in 0 until h) {
            for (x in 0 until w) {
                val c = pixels[y * w + x]
                val a = Color.alpha(c)
                if (a >= 128) {
                    val r = Color.red(c)
                    val g = Color.green(c)
                    val b = Color.blue(c)
                    val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                    if (lum < minLum) minLum = lum
                    if (lum > maxLum) maxLum = lum
                    opaqueCount++

                    // Sample outer ring of opaque icon pixels as the icon's background plate tone
                    val nearEdge = (x in 4..(w - 5) && y in 4..(h - 5)) &&
                        (Color.alpha(pixels[y * w + (x - 4)]) < 40 ||
                            Color.alpha(pixels[y * w + (x + 4)]) < 40 ||
                            Color.alpha(pixels[(y - 4) * w + x]) < 40 ||
                            Color.alpha(pixels[(y + 4) * w + x]) < 40 ||
                            x <= 8 || x >= w - 9 || y <= 8 || y >= h - 9)
                    if (nearEdge && (x + y) % 3 == 0) {
                        edgeLums.add(lum)
                        edgeRs.add(r)
                        edgeGs.add(g)
                        edgeBs.add(b)
                    }
                }
            }
        }

        if (opaqueCount == 0) return src

        val transparentRatio = 1f - (opaqueCount.toFloat() / count.toFloat())
        // Single-color glyph on transparent background (e.g. Arcticons / Whicons / Lines):
        // tint the glyph directly and keep its original transparent background.
        if (maxLum - minLum < 0.08f && transparentRatio > 0.30f) {
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = PorterDuffColorFilter(fgArgb, PorterDuff.Mode.SRC_IN)
            }
            canvas.drawBitmap(src, 0f, 0f, paint)
            return out
        }

        val bgLum = if (edgeLums.isNotEmpty()) {
            edgeLums.sort()
            edgeLums[edgeLums.size / 2]
        } else {
            maxLum
        }
        val fgLum = if (abs(maxLum - bgLum) >= abs(minLum - bgLum)) maxLum else minLum
        val lumSpan = fgLum - bgLum

        val useColorDistance = abs(lumSpan) < 0.15f && edgeRs.isNotEmpty()
        var bgSampleR = 0f
        var bgSampleG = 0f
        var bgSampleB = 0f
        var maxDist = 0f
        if (useColorDistance) {
            edgeRs.sort()
            edgeGs.sort()
            edgeBs.sort()
            bgSampleR = edgeRs[edgeRs.size / 2].toFloat()
            bgSampleG = edgeGs[edgeGs.size / 2].toFloat()
            bgSampleB = edgeBs[edgeBs.size / 2].toFloat()
            for (i in 0 until count) {
                val c = pixels[i]
                if (Color.alpha(c) < 128) continue
                val dr = Color.red(c) - bgSampleR
                val dg = Color.green(c) - bgSampleG
                val db = Color.blue(c) - bgSampleB
                val dist = kotlin.math.sqrt((dr * dr + dg * dg + db * db).toDouble()).toFloat()
                if (dist > maxDist) maxDist = dist
            }
        }
        val safeLumSpan = if (abs(lumSpan) < 0.08f) (if (bgLum > 0.5f) -0.5f else 0.5f) else lumSpan

        val bgR = Color.red(bgArgb)
        val bgG = Color.green(bgArgb)
        val bgB = Color.blue(bgArgb)
        val fgR = Color.red(fgArgb)
        val fgG = Color.green(fgArgb)
        val fgB = Color.blue(fgArgb)

        val outPixels = IntArray(count)
        for (i in 0 until count) {
            val c = pixels[i]
            val a = Color.alpha(c)
            if (a == 0) {
                outPixels[i] = 0
                continue
            }
            val rIn = Color.red(c)
            val gIn = Color.green(c)
            val bIn = Color.blue(c)
            val t = if (useColorDistance && maxDist > 20f) {
                val dr = rIn - bgSampleR
                val dg = gIn - bgSampleG
                val db = bIn - bgSampleB
                (kotlin.math.sqrt((dr * dr + dg * dg + db * db).toDouble()).toFloat() / maxDist).coerceIn(0f, 1f)
            } else {
                val lum = (0.299f * rIn + 0.587f * gIn + 0.114f * bIn) / 255f
                ((lum - bgLum) / safeLumSpan).coerceIn(0f, 1f)
            }
            val r = (bgR + (fgR - bgR) * t).toInt().coerceIn(0, 255)
            val g = (bgG + (fgG - bgG) * t).toInt().coerceIn(0, 255)
            val b = (bgB + (fgB - bgB) * t).toInt().coerceIn(0, 255)
            outPixels[i] = Color.argb(a, r, g, b)
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(outPixels, 0, w, 0, 0, w, h)
        return out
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
