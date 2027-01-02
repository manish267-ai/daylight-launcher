package com.daylight.hub.ui.theme

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daylight.hub.data.IconTintColors
import com.daylight.hub.data.ThemeMode
import com.daylight.hub.data.ThemePalette

val LocalHasWallpaper = staticCompositionLocalOf { false }

/**
 * Adds an adaptive protective drop shadow / soft halo when text is drawn directly over
 * a system or custom photo wallpaper so text stays legible across bright and dark areas.
 */
@Composable
fun wallpaperTextShadow(
    textColor: Color = MaterialTheme.colorScheme.onBackground,
    strong: Boolean = false
): Shadow? {
    if (!LocalHasWallpaper.current) return null
    val lightText = !isColorDark(textColor)
    return if (lightText) {
        Shadow(
            color = Color.Black.copy(alpha = if (strong) 0.72f else 0.62f),
            offset = Offset(0f, if (strong) 2f else 1.5f),
            blurRadius = if (strong) 10f else 7f
        )
    } else {
        Shadow(
            color = Color.White.copy(alpha = if (strong) 0.80f else 0.70f),
            offset = Offset(0f, 1f),
            blurRadius = if (strong) 9f else 6f
        )
    }
}

data class DaylightExtraColors(
    val actionNeutralBg: Color,
    val actionNeutralIcon: Color,
    val actionRoseBg: Color,
    val actionRoseIcon: Color,
    val actionMintBg: Color,
    val actionMintIcon: Color,
    val actionStoneBg: Color,
    val actionStoneIcon: Color,
    val searchBarBg: Color,
    val navBarBg: Color,
    val navIndicatorBg: Color,
    val navIconActive: Color,
    val navIconInactive: Color,
    val cardElevatedBg: Color,
    val toggleActiveBg: Color,
    val toggleActiveIcon: Color,
    val toggleInactiveBg: Color,
    val toggleInactiveIcon: Color,
    val sunColor: Color,
    val cloudColor: Color
)

val LocalDaylightColors = staticCompositionLocalOf {
    DaylightExtraColors(
        actionNeutralBg = Color(0xFFFAF8F4),
        actionNeutralIcon = Color(0xFF231F1B),
        actionRoseBg = Color(0xFFF7D7DC),
        actionRoseIcon = Color(0xFF2C171B),
        actionMintBg = Color(0xFFD8ECD5),
        actionMintIcon = Color(0xFF172B17),
        actionStoneBg = Color(0xFFFAF8F4),
        actionStoneIcon = Color(0xFF231F1B),
        searchBarBg = Color(0xFFE4DDD4),
        navBarBg = Color(0xFFFAF7F2),
        navIndicatorBg = Color(0xFFEDE1CE),
        navIconActive = Color(0xFF241A0F),
        navIconInactive = Color(0xFF575047),
        cardElevatedBg = Color(0xFFFCFBF8),
        toggleActiveBg = Color(0xFFEDE1CE),
        toggleActiveIcon = Color(0xFF241A0F),
        toggleInactiveBg = Color(0xFFE9E2D9),
        toggleInactiveIcon = Color(0xFF575047),
        sunColor = Color(0xFFF2C94C),
        cloudColor = Color(0xFFD6DDE6)
    )
}

private val WarmCreamLight = lightColorScheme(
    primary = Color(0xFF7B5E3F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEDE1CE),
    onPrimaryContainer = Color(0xFF241A0F),
    secondary = Color(0xFF5D6A56),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD8ECD5),
    onSecondaryContainer = Color(0xFF172B17),
    tertiary = Color(0xFF8C535E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF7D7DC),
    onTertiaryContainer = Color(0xFF2C171B),
    background = Color(0xFFF5F1EB),
    onBackground = Color(0xFF1C1915),
    surface = Color(0xFFF5F1EB),
    onSurface = Color(0xFF1C1915),
    surfaceVariant = Color(0xFFE6DFD5),
    onSurfaceVariant = Color(0xFF575047),
    surfaceContainerLowest = Color(0xFFFCFBF8),
    surfaceContainerLow = Color(0xFFF9F6F1),
    surfaceContainer = Color(0xFFF2EDE6),
    surfaceContainerHigh = Color(0xFFE9E2D9),
    surfaceContainerHighest = Color(0xFFE1D9CE),
    outline = Color(0xFF7D7469),
    outlineVariant = Color(0xFFD8CFC3)
)

private val WarmCreamDark = darkColorScheme(
    primary = Color(0xFFE6C8A5),
    onPrimary = Color(0xFF3E2A14),
    primaryContainer = Color(0xFF523C25),
    onPrimaryContainer = Color(0xFFF8E7D2),
    secondary = Color(0xFFB5D0B1),
    onSecondary = Color(0xFF21361F),
    secondaryContainer = Color(0xFF344C32),
    onSecondaryContainer = Color(0xFFD7EBD3),
    tertiary = Color(0xFFF0B7C1),
    onTertiary = Color(0xFF4C222B),
    tertiaryContainer = Color(0xFF63353E),
    onTertiaryContainer = Color(0xFFFFD9DF),
    background = Color(0xFF171411),
    onBackground = Color(0xFFEAE3DA),
    surface = Color(0xFF171411),
    onSurface = Color(0xFFEAE3DA),
    surfaceVariant = Color(0xFF332D26),
    onSurfaceVariant = Color(0xFFBDB3A6),
    surfaceContainerLowest = Color(0xFF120F0D),
    surfaceContainerLow = Color(0xFF1F1B17),
    surfaceContainer = Color(0xFF25201B),
    surfaceContainerHigh = Color(0xFF2F2923),
    surfaceContainerHighest = Color(0xFF3A332C),
    outline = Color(0xFF857B6E),
    outlineVariant = Color(0xFF443C34)
)

private fun sageLight() = WarmCreamLight.copy(
    primary = Color(0xFF406646),
    primaryContainer = Color(0xFFD2E8D0),
    onPrimaryContainer = Color(0xFF122715),
    secondary = Color(0xFF52634F),
    secondaryContainer = Color(0xFFD5E8D0),
    onSecondaryContainer = Color(0xFF111F10),
    tertiary = Color(0xFF39656C),
    tertiaryContainer = Color(0xFFBCEBF2),
    onTertiaryContainer = Color(0xFF001F24),
    background = Color(0xFFF2F5F0),
    surface = Color(0xFFF2F5F0),
    surfaceVariant = Color(0xFFDFE5DB),
    onSurfaceVariant = Color(0xFF474E45),
    surfaceContainerLowest = Color(0xFFFAFBF9),
    surfaceContainerLow = Color(0xFFF5F8F3),
    surfaceContainer = Color(0xFFECF1E9),
    surfaceContainerHigh = Color(0xFFE2E9DE),
    surfaceContainerHighest = Color(0xFFD9E1D4),
    outline = Color(0xFF747D71),
    outlineVariant = Color(0xFFC4CEC0)
)

private fun sageDark() = WarmCreamDark.copy(
    primary = Color(0xFFA9D3AC),
    onPrimary = Color(0xFF15381A),
    primaryContainer = Color(0xFF28482C),
    onPrimaryContainer = Color(0xFFD2EBD4),
    secondary = Color(0xFFB9CCB4),
    onSecondary = Color(0xFF253423),
    secondaryContainer = Color(0xFF394A36),
    onSecondaryContainer = Color(0xFFD5E8D0),
    tertiary = Color(0xFFA0CFD6),
    onTertiary = Color(0xFF00363C),
    tertiaryContainer = Color(0xFF1F4D53),
    onTertiaryContainer = Color(0xFFBCEBF2),
    background = Color(0xFF121612),
    surface = Color(0xFF121612),
    surfaceVariant = Color(0xFF2A312A),
    onSurfaceVariant = Color(0xFFC0C9BD),
    surfaceContainerLowest = Color(0xFF0D110D),
    surfaceContainerLow = Color(0xFF1A201A),
    surfaceContainer = Color(0xFF202720),
    surfaceContainerHigh = Color(0xFF2A322A),
    surfaceContainerHighest = Color(0xFF343D34),
    outline = Color(0xFF8A9387),
    outlineVariant = Color(0xFF424A40)
)

private fun roseLight() = WarmCreamLight.copy(
    primary = Color(0xFF8C4C59),
    primaryContainer = Color(0xFFF7D6DC),
    onPrimaryContainer = Color(0xFF331118),
    secondary = Color(0xFF75565B),
    secondaryContainer = Color(0xFFF5DCDF),
    onSecondaryContainer = Color(0xFF2B1519),
    tertiary = Color(0xFF7A5934),
    tertiaryContainer = Color(0xFFFFDCC0),
    onTertiaryContainer = Color(0xFF2C1700),
    background = Color(0xFFF7F2F2),
    surface = Color(0xFFF7F2F2),
    surfaceVariant = Color(0xFFECDFE0),
    onSurfaceVariant = Color(0xFF534446),
    surfaceContainerLowest = Color(0xFFFDFBFB),
    surfaceContainerLow = Color(0xFFFAF5F5),
    surfaceContainer = Color(0xFFF2EBEB),
    surfaceContainerHigh = Color(0xFFE9E0E0),
    surfaceContainerHighest = Color(0xFFE1D6D6),
    outline = Color(0xFF867375),
    outlineVariant = Color(0xFFD6C2C4)
)

private fun roseDark() = WarmCreamDark.copy(
    primary = Color(0xFFF2B6C2),
    onPrimary = Color(0xFF4B202A),
    primaryContainer = Color(0xFF5A2B36),
    onPrimaryContainer = Color(0xFFFFD8E0),
    secondary = Color(0xFFE5BEC3),
    onSecondary = Color(0xFF43292D),
    secondaryContainer = Color(0xFF5B3F43),
    onSecondaryContainer = Color(0xFFF5DCDF),
    tertiary = Color(0xFFEAC194),
    onTertiary = Color(0xFF452B0B),
    tertiaryContainer = Color(0xFF5F411F),
    onTertiaryContainer = Color(0xFFFFDCC0),
    background = Color(0xFF171314),
    surface = Color(0xFF171314),
    surfaceVariant = Color(0xFF33292B),
    onSurfaceVariant = Color(0xFFD6C2C4),
    surfaceContainerLowest = Color(0xFF120E0F),
    surfaceContainerLow = Color(0xFF211A1C),
    surfaceContainer = Color(0xFF282022),
    surfaceContainerHigh = Color(0xFF33292B),
    surfaceContainerHighest = Color(0xFF3E3335),
    outline = Color(0xFF9F8C8E),
    outlineVariant = Color(0xFF534446)
)

private fun skyLight() = WarmCreamLight.copy(
    primary = Color(0xFF3D6184),
    primaryContainer = Color(0xFFD2E4F7),
    onPrimaryContainer = Color(0xFF10253A),
    secondary = Color(0xFF52606F),
    secondaryContainer = Color(0xFFD5E3F3),
    onSecondaryContainer = Color(0xFF0E1D2A),
    tertiary = Color(0xFF695879),
    tertiaryContainer = Color(0xFFF0DBFF),
    onTertiaryContainer = Color(0xFF241632),
    background = Color(0xFFF2F5F8),
    surface = Color(0xFFF2F5F8),
    surfaceVariant = Color(0xFFDFE3EA),
    onSurfaceVariant = Color(0xFF43484F),
    surfaceContainerLowest = Color(0xFFFAFCFE),
    surfaceContainerLow = Color(0xFFF5F8FC),
    surfaceContainer = Color(0xFFECF1F7),
    surfaceContainerHigh = Color(0xFFE1E8F1),
    surfaceContainerHighest = Color(0xFFD6DFE9),
    outline = Color(0xFF737880),
    outlineVariant = Color(0xFFC3C8D0)
)

private fun skyDark() = WarmCreamDark.copy(
    primary = Color(0xFFA9CAEE),
    onPrimary = Color(0xFF0C3152),
    primaryContainer = Color(0xFF254360),
    onPrimaryContainer = Color(0xFFD4E6FA),
    secondary = Color(0xFFB9C7D8),
    onSecondary = Color(0xFF24323F),
    secondaryContainer = Color(0xFF3A4857),
    onSecondaryContainer = Color(0xFFD5E3F3),
    tertiary = Color(0xFFD4BFE6),
    onTertiary = Color(0xFF392B48),
    tertiaryContainer = Color(0xFF504160),
    onTertiaryContainer = Color(0xFFF0DBFF),
    background = Color(0xFF121519),
    surface = Color(0xFF121519),
    surfaceVariant = Color(0xFF2A3038),
    onSurfaceVariant = Color(0xFFC3C8D0),
    surfaceContainerLowest = Color(0xFF0D1014),
    surfaceContainerLow = Color(0xFF1A1F26),
    surfaceContainer = Color(0xFF20262E),
    surfaceContainerHigh = Color(0xFF2A313B),
    surfaceContainerHighest = Color(0xFF353D49),
    outline = Color(0xFF8D929A),
    outlineVariant = Color(0xFF43484F)
)

private fun lavenderLight() = WarmCreamLight.copy(
    primary = Color(0xFF67528B),
    primaryContainer = Color(0xFFE6DCF7),
    onPrimaryContainer = Color(0xFF22153A),
    secondary = Color(0xFF615B70),
    secondaryContainer = Color(0xFFE7DEF6),
    onSecondaryContainer = Color(0xFF1D182A),
    tertiary = Color(0xFF7C5264),
    tertiaryContainer = Color(0xFFFFD8E6),
    onTertiaryContainer = Color(0xFF30111F),
    background = Color(0xFFF4F2F7),
    surface = Color(0xFFF4F2F7),
    surfaceVariant = Color(0xFFE6E0EC),
    onSurfaceVariant = Color(0xFF494550),
    surfaceContainerLowest = Color(0xFFFCFBFE),
    surfaceContainerLow = Color(0xFFF7F4FB),
    surfaceContainer = Color(0xFFEFEBF4),
    surfaceContainerHigh = Color(0xFFE6E0EE),
    surfaceContainerHighest = Color(0xFFDDD6E6),
    outline = Color(0xFF7A7581),
    outlineVariant = Color(0xFFCAC4D1)
)

private fun lavenderDark() = WarmCreamDark.copy(
    primary = Color(0xFFCBB9F0),
    onPrimary = Color(0xFF372459),
    primaryContainer = Color(0xFF433262),
    onPrimaryContainer = Color(0xFFE8DFFC),
    secondary = Color(0xFFCBC2DA),
    onSecondary = Color(0xFF332D40),
    secondaryContainer = Color(0xFF494358),
    onSecondaryContainer = Color(0xFFE7DEF6),
    tertiary = Color(0xFFECB8CD),
    onTertiary = Color(0xFF492535),
    tertiaryContainer = Color(0xFF623B4B),
    onTertiaryContainer = Color(0xFFFFD8E6),
    background = Color(0xFF151319),
    surface = Color(0xFF151319),
    surfaceVariant = Color(0xFF2E2936),
    onSurfaceVariant = Color(0xFFCAC4D1),
    surfaceContainerLowest = Color(0xFF100E14),
    surfaceContainerLow = Color(0xFF1E1A24),
    surfaceContainer = Color(0xFF24202C),
    surfaceContainerHigh = Color(0xFF2E2938),
    surfaceContainerHighest = Color(0xFF383344),
    outline = Color(0xFF948E9B),
    outlineVariant = Color(0xFF494550)
)

// Material You Monochrome (pure achromatic grayscale, chroma = 0)
private val MonoLight = lightColorScheme(
    primary = Color(0xFF000000),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF3B3B3B),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFF5E5E5E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD4D4D4),
    onSecondaryContainer = Color(0xFF1B1B1B),
    tertiary = Color(0xFF3B3B3B),
    onTertiary = Color(0xFFE2E2E2),
    tertiaryContainer = Color(0xFFDCDCDC),
    onTertiaryContainer = Color(0xFF1B1B1B),
    background = Color(0xFFF9F9F9),
    onBackground = Color(0xFF1B1B1B),
    surface = Color(0xFFF9F9F9),
    onSurface = Color(0xFF1B1B1B),
    surfaceVariant = Color(0xFFE2E2E2),
    onSurfaceVariant = Color(0xFF474747),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F3F3),
    surfaceContainer = Color(0xFFEEEEEE),
    surfaceContainerHigh = Color(0xFFE8E8E8),
    surfaceContainerHighest = Color(0xFFE2E2E2),
    outline = Color(0xFF777777),
    outlineVariant = Color(0xFFC6C6C6)
)

private val MonoDark = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF1B1B1B),
    primaryContainer = Color(0xFFD4D4D4),
    onPrimaryContainer = Color(0xFF000000),
    secondary = Color(0xFFC6C6C6),
    onSecondary = Color(0xFF1B1B1B),
    secondaryContainer = Color(0xFF474747),
    onSecondaryContainer = Color(0xFFE2E2E2),
    tertiary = Color(0xFFE2E2E2),
    onTertiary = Color(0xFF1B1B1B),
    tertiaryContainer = Color(0xFF525252),
    onTertiaryContainer = Color(0xFFF3F3F3),
    background = Color(0xFF131313),
    onBackground = Color(0xFFE2E2E2),
    surface = Color(0xFF131313),
    onSurface = Color(0xFFE2E2E2),
    surfaceVariant = Color(0xFF474747),
    onSurfaceVariant = Color(0xFFC6C6C6),
    surfaceContainerLowest = Color(0xFF0E0E0E),
    surfaceContainerLow = Color(0xFF1B1B1B),
    surfaceContainer = Color(0xFF1F1F1F),
    surfaceContainerHigh = Color(0xFF2A2A2A),
    surfaceContainerHighest = Color(0xFF353535),
    outline = Color(0xFF919191),
    outlineVariant = Color(0xFF474747)
)

private val DaylightTypography = Typography(
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 38.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.5.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.5.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

private val DaylightShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val AdaptiveLightText = Color(0xFFF6F4F1)
private val AdaptiveDarkText = Color(0xFF1B1917)

private fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

/**
 * Returns [preferred] if it already meets WCAG AA 4.5:1 contrast on [background];
 * otherwise picks whichever of light or dark text has higher contrast.
 */
fun adaptiveContentColor(
    background: Color,
    preferred: Color? = null,
    lightFallback: Color = AdaptiveLightText,
    darkFallback: Color = AdaptiveDarkText
): Color {
    if (preferred != null && contrastRatio(preferred, background) >= 4.5f) {
        return preferred
    }
    return if (contrastRatio(lightFallback, background) >= contrastRatio(darkFallback, background)) {
        lightFallback
    } else {
        darkFallback
    }
}

fun isColorDark(background: Color): Boolean =
    contrastRatio(AdaptiveLightText, background) >= contrastRatio(AdaptiveDarkText, background)

fun compositeOver(foreground: Color, background: Color, alpha: Float): Color {
    val a = alpha.coerceIn(0f, 1f)
    val inv = 1f - a
    return Color(
        red = foreground.red * a + background.red * inv,
        green = foreground.green * a + background.green * inv,
        blue = foreground.blue * a + background.blue * inv,
        alpha = 1f
    )
}

fun sampleBitmapAverageColor(imageBitmap: ImageBitmap?): Color? {
    if (imageBitmap == null) return null
    return runCatching {
        val raw = imageBitmap.asAndroidBitmap()
        val software = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && raw.config == Bitmap.Config.HARDWARE) {
            raw.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            raw
        } ?: return@runCatching null
        val scaled = Bitmap.createScaledBitmap(software, 12, 12, true)
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        val count = scaled.width * scaled.height
        val pixels = IntArray(count)
        scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)
        for (px in pixels) {
            rSum += (px shr 16) and 0xFF
            gSum += (px shr 8) and 0xFF
            bSum += px and 0xFF
        }
        if (scaled !== software) scaled.recycle()
        if (software !== raw) software.recycle()
        Color(
            red = (rSum / count.toFloat()) / 255f,
            green = (gSum / count.toFloat()) / 255f,
            blue = (bSum / count.toFloat()) / 255f,
            alpha = 1f
        )
    }.getOrNull()
}

fun resolveIconPresetColors(
    context: Context,
    palette: ThemePalette,
    themeMode: ThemeMode
): IconTintColors {
    val isMono = palette == ThemePalette.MONO
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> {
            val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            night == Configuration.UI_MODE_NIGHT_YES
        }
    }
    if (isMono) {
        val scheme = if (darkTheme) MonoDark else MonoLight
        val bgColor = scheme.secondaryContainer
        val fgColor = adaptiveContentColor(bgColor, preferred = scheme.primary)
        val key = "MONO_${if (darkTheme) "D" else "L"}_v4"
        return IconTintColors(
            bgArgb = bgColor.toArgb(),
            fgArgb = fgColor.toArgb(),
            cacheKey = key
        )
    }
    val baseKey = "${palette.name}_${if (darkTheme) "D" else "L"}_v4"
    if (palette == ThemePalette.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val bg = context.getColor(
            if (darkTheme) android.R.color.system_accent2_800 else android.R.color.system_accent1_100
        )
        val rawFg = context.getColor(
            if (darkTheme) android.R.color.system_accent1_200 else android.R.color.system_accent1_700
        )
        val fg = adaptiveContentColor(Color(bg), preferred = Color(rawFg)).toArgb()
        val key = "${palette.name}_${if (darkTheme) "D" else "L"}_${Integer.toHexString(bg)}_${Integer.toHexString(fg)}_v4"
        return IconTintColors(bgArgb = bg, fgArgb = fg, cacheKey = key)
    }
    val key = baseKey
    val scheme = when (palette) {
        ThemePalette.DYNAMIC, ThemePalette.MONO, ThemePalette.WARM_CREAM -> if (darkTheme) WarmCreamDark else WarmCreamLight
        ThemePalette.SAGE -> if (darkTheme) sageDark() else sageLight()
        ThemePalette.ROSE -> if (darkTheme) roseDark() else roseLight()
        ThemePalette.SKY -> if (darkTheme) skyDark() else skyLight()
        ThemePalette.LAVENDER -> if (darkTheme) lavenderDark() else lavenderLight()
    }
    val bgColor = if (darkTheme) scheme.secondaryContainer else scheme.primaryContainer
    val fgColor = adaptiveContentColor(bgColor, preferred = scheme.primary)
    return IconTintColors(
        bgArgb = bgColor.toArgb(),
        fgArgb = fgColor.toArgb(),
        cacheKey = key
    )
}

@Composable
fun DaylightTheme(
    palette: ThemePalette,
    themeMode: ThemeMode,
    wallpaperBaseColor: Color? = null,
    wallpaperEffect: com.daylight.hub.data.WallpaperEffect = com.daylight.hub.data.WallpaperEffect.AUTO,
    wallpaperScrimAlpha: Float = 0f,
    hasWallpaper: Boolean = wallpaperBaseColor != null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isMono = palette == ThemePalette.MONO
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current

    val isDynamicActive = palette == ThemePalette.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val baseScheme: ColorScheme = when (palette) {
        ThemePalette.DYNAMIC -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (darkTheme) WarmCreamDark else WarmCreamLight
            }
        }
        ThemePalette.MONO -> if (darkTheme) MonoDark else MonoLight
        ThemePalette.WARM_CREAM -> if (darkTheme) WarmCreamDark else WarmCreamLight
        ThemePalette.SAGE -> if (darkTheme) sageDark() else sageLight()
        ThemePalette.ROSE -> if (darkTheme) roseDark() else roseLight()
        ThemePalette.SKY -> if (darkTheme) skyDark() else skyLight()
        ThemePalette.LAVENDER -> if (darkTheme) lavenderDark() else lavenderLight()
    }

    // Automatically compute high-contrast text color against the actual rendered background
    // (including custom/system wallpaper blended with the active wallpaper effect).
    val effectiveBg = if (wallpaperBaseColor != null) {
        when (wallpaperEffect) {
            com.daylight.hub.data.WallpaperEffect.DARK -> compositeOver(Color.Black, wallpaperBaseColor, wallpaperScrimAlpha)
            com.daylight.hub.data.WallpaperEffect.LIGHT -> compositeOver(Color.White, wallpaperBaseColor, wallpaperScrimAlpha)
            com.daylight.hub.data.WallpaperEffect.AUTO -> {
                val autoScrim = if (isColorDark(wallpaperBaseColor)) Color.Black else Color.White
                compositeOver(autoScrim, wallpaperBaseColor, wallpaperScrimAlpha)
            }
            com.daylight.hub.data.WallpaperEffect.BLUR -> wallpaperBaseColor
        }
    } else {
        baseScheme.background
    }
    val surfaceCheckBg = if (darkTheme) baseScheme.surfaceContainerHighest else baseScheme.surfaceContainerHigh
    val colorScheme = baseScheme.copy(
        onBackground = adaptiveContentColor(effectiveBg, preferred = baseScheme.onBackground),
        onSurface = adaptiveContentColor(surfaceCheckBg, preferred = baseScheme.onSurface),
        onSurfaceVariant = adaptiveContentColor(surfaceCheckBg, preferred = baseScheme.onSurfaceVariant),
        onPrimary = adaptiveContentColor(baseScheme.primary, preferred = baseScheme.onPrimary),
        onSecondary = adaptiveContentColor(baseScheme.secondary, preferred = baseScheme.onSecondary),
        onTertiary = adaptiveContentColor(baseScheme.tertiary, preferred = baseScheme.onTertiary),
        onPrimaryContainer = adaptiveContentColor(baseScheme.primaryContainer, preferred = baseScheme.onPrimaryContainer),
        onSecondaryContainer = adaptiveContentColor(baseScheme.secondaryContainer, preferred = baseScheme.onSecondaryContainer),
        onTertiaryContainer = adaptiveContentColor(baseScheme.tertiaryContainer, preferred = baseScheme.onTertiaryContainer),
        onError = adaptiveContentColor(baseScheme.error, preferred = baseScheme.onError),
        onErrorContainer = adaptiveContentColor(baseScheme.errorContainer, preferred = baseScheme.onErrorContainer)
    )

    // Properly harmonize EVERY icon & container tint with dynamic Material You tokens + contrast checks!
    val rawExtra = if (isMono) {
        DaylightExtraColors(
            actionNeutralBg = colorScheme.surfaceContainerHigh,
            actionNeutralIcon = colorScheme.onSurface,
            actionRoseBg = colorScheme.tertiaryContainer,
            actionRoseIcon = colorScheme.onTertiaryContainer,
            actionMintBg = colorScheme.secondaryContainer,
            actionMintIcon = colorScheme.onSecondaryContainer,
            actionStoneBg = colorScheme.primaryContainer,
            actionStoneIcon = colorScheme.onPrimaryContainer,
            searchBarBg = colorScheme.surfaceContainerHighest,
            navBarBg = colorScheme.surfaceContainerLow,
            navIndicatorBg = colorScheme.primaryContainer,
            navIconActive = colorScheme.onPrimaryContainer,
            navIconInactive = colorScheme.onSurfaceVariant,
            cardElevatedBg = if (darkTheme) colorScheme.surfaceContainer else colorScheme.surfaceContainerLowest,
            toggleActiveBg = colorScheme.primary,
            toggleActiveIcon = colorScheme.onPrimary,
            toggleInactiveBg = colorScheme.secondaryContainer,
            toggleInactiveIcon = colorScheme.onSecondaryContainer,
            sunColor = if (darkTheme) Color(0xFFE2E2E2) else Color(0xFF3B3B3B),
            cloudColor = if (darkTheme) Color(0xFF919191) else Color(0xFF777777)
        )
    } else if (isDynamicActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val shortcutBg = Color(
            context.getColor(
                if (darkTheme) android.R.color.system_accent2_800 else android.R.color.system_accent1_100
            )
        )
        val shortcutFg = Color(
            context.getColor(
                if (darkTheme) android.R.color.system_accent1_200 else android.R.color.system_accent1_700
            )
        )
        DaylightExtraColors(
            actionNeutralBg = colorScheme.surfaceContainerHigh,
            actionNeutralIcon = colorScheme.onSurface,
            actionRoseBg = colorScheme.tertiaryContainer,
            actionRoseIcon = colorScheme.onTertiaryContainer,
            actionMintBg = colorScheme.secondaryContainer,
            actionMintIcon = colorScheme.onSecondaryContainer,
            actionStoneBg = colorScheme.primaryContainer,
            actionStoneIcon = colorScheme.onPrimaryContainer,
            searchBarBg = colorScheme.surfaceContainerHighest,
            navBarBg = colorScheme.surfaceContainerLow,
            navIndicatorBg = colorScheme.secondaryContainer,
            navIconActive = colorScheme.onSecondaryContainer,
            navIconInactive = colorScheme.onSurfaceVariant,
            cardElevatedBg = colorScheme.surfaceContainerLow,
            toggleActiveBg = colorScheme.primary,
            toggleActiveIcon = colorScheme.onPrimary,
            toggleInactiveBg = shortcutBg,
            toggleInactiveIcon = shortcutFg,
            sunColor = colorScheme.tertiary,
            cloudColor = colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        )
    } else if (darkTheme) {
        DaylightExtraColors(
            actionNeutralBg = colorScheme.surfaceContainerHigh,
            actionNeutralIcon = colorScheme.onSurface,
            actionRoseBg = colorScheme.tertiaryContainer,
            actionRoseIcon = colorScheme.onTertiaryContainer,
            actionMintBg = colorScheme.secondaryContainer,
            actionMintIcon = colorScheme.onSecondaryContainer,
            actionStoneBg = colorScheme.primaryContainer,
            actionStoneIcon = colorScheme.onPrimaryContainer,
            searchBarBg = colorScheme.surfaceContainerHighest,
            navBarBg = colorScheme.surfaceContainerLow,
            navIndicatorBg = colorScheme.primaryContainer,
            navIconActive = colorScheme.onPrimaryContainer,
            navIconInactive = colorScheme.onSurfaceVariant,
            cardElevatedBg = colorScheme.surfaceContainer,
            toggleActiveBg = colorScheme.primary,
            toggleActiveIcon = colorScheme.onPrimary,
            toggleInactiveBg = colorScheme.secondaryContainer,
            toggleInactiveIcon = colorScheme.onSecondaryContainer,
            sunColor = Color(0xFFF5D160),
            cloudColor = Color(0xFFCBD4E0)
        )
    } else {
        DaylightExtraColors(
            actionNeutralBg = colorScheme.surfaceContainerLowest,
            actionNeutralIcon = colorScheme.onSurface,
            actionRoseBg = if (palette == ThemePalette.WARM_CREAM) Color(0xFFF7D7DC) else colorScheme.tertiaryContainer,
            actionRoseIcon = if (palette == ThemePalette.WARM_CREAM) Color(0xFF2C171B) else colorScheme.onTertiaryContainer,
            actionMintBg = if (palette == ThemePalette.WARM_CREAM) Color(0xFFD8ECD5) else colorScheme.secondaryContainer,
            actionMintIcon = if (palette == ThemePalette.WARM_CREAM) Color(0xFF172B17) else colorScheme.onSecondaryContainer,
            actionStoneBg = colorScheme.primaryContainer,
            actionStoneIcon = colorScheme.onPrimaryContainer,
            searchBarBg = if (palette == ThemePalette.WARM_CREAM) Color(0xFFE4DDD4) else colorScheme.surfaceContainerHigh,
            navBarBg = if (palette == ThemePalette.WARM_CREAM) Color(0xFFFAF7F2) else colorScheme.surfaceContainerLowest,
            navIndicatorBg = colorScheme.primaryContainer,
            navIconActive = colorScheme.onPrimaryContainer,
            navIconInactive = colorScheme.onSurfaceVariant,
            cardElevatedBg = colorScheme.surfaceContainerLowest,
            toggleActiveBg = colorScheme.primary,
            toggleActiveIcon = colorScheme.onPrimary,
            toggleInactiveBg = colorScheme.primaryContainer,
            toggleInactiveIcon = colorScheme.primary,
            sunColor = Color(0xFFF2C94C),
            cloudColor = Color(0xFFD3DCE6)
        )
    }

    val extraColors = rawExtra.copy(
        actionNeutralIcon = adaptiveContentColor(rawExtra.actionNeutralBg, preferred = rawExtra.actionNeutralIcon),
        actionRoseIcon = adaptiveContentColor(rawExtra.actionRoseBg, preferred = rawExtra.actionRoseIcon),
        actionMintIcon = adaptiveContentColor(rawExtra.actionMintBg, preferred = rawExtra.actionMintIcon),
        actionStoneIcon = adaptiveContentColor(rawExtra.actionStoneBg, preferred = rawExtra.actionStoneIcon),
        navIconActive = adaptiveContentColor(rawExtra.navIndicatorBg, preferred = rawExtra.navIconActive),
        navIconInactive = adaptiveContentColor(rawExtra.navBarBg, preferred = rawExtra.navIconInactive),
        toggleActiveIcon = adaptiveContentColor(rawExtra.toggleActiveBg, preferred = rawExtra.toggleActiveIcon),
        toggleInactiveIcon = adaptiveContentColor(rawExtra.toggleInactiveBg, preferred = rawExtra.toggleInactiveIcon)
    )

    CompositionLocalProvider(
        LocalDaylightColors provides extraColors,
        LocalHasWallpaper provides hasWallpaper
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DaylightTypography,
            shapes = DaylightShapes,
            content = content
        )
    }
}
