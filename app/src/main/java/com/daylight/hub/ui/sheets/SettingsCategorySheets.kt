package com.daylight.hub.ui.sheets

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Interests
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableRows
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.material3.ripple
import com.daylight.hub.data.AppIconShape
import com.daylight.hub.data.BackupOp
import com.daylight.hub.data.DaylightState
import com.daylight.hub.data.GreetingStyle
import com.daylight.hub.data.IconPackInfo
import com.daylight.hub.data.IconPackManager
import com.daylight.hub.data.InstalledAppInfo
import com.daylight.hub.data.SearchEngine
import com.daylight.hub.data.SettingsCategory
import com.daylight.hub.data.ShortcutLayoutStyle
import com.daylight.hub.data.ThemeMode
import com.daylight.hub.data.ThemePalette
import com.daylight.hub.data.WallpaperEffect
import com.daylight.hub.data.WallpaperMode
import com.daylight.hub.ui.components.ClearDialogBlur
import com.daylight.hub.ui.components.CrispMotion
import com.daylight.hub.ui.components.DaylightSheetOverlay
import com.daylight.hub.ui.components.FullAppIcon
import com.daylight.hub.ui.components.LocalMotionConfig
import com.daylight.hub.ui.components.daylightTextFieldColors
import com.daylight.hub.ui.components.rememberExpressiveHaptics
import com.daylight.hub.ui.components.shapeForAppIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class ActivePicker {
    COLOR_PALETTE,
    THEME_MODE,
    WALLPAPER_MODE,
    WALLPAPER_EFFECT,
    GREETING_STYLE,
    SHORTCUT_LAYOUT,
    SHORTCUT_COLS,
    SHORTCUT_ROWS,
    SEARCH_ENGINE,
    DISCOVER_LAYOUT,
    DISCOVER_COLS,
    ICON_SHAPE
}

private fun m3GroupItemShape(index: Int, count: Int): Shape = when {
    count <= 1 -> RoundedCornerShape(24.dp)
    index == 0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    index == count - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    else -> RoundedCornerShape(6.dp)
}

private fun paletteDisplayLabel(palette: ThemePalette): String = when (palette) {
    ThemePalette.DYNAMIC -> "Dynamic"
    ThemePalette.MONO -> "Mono"
    ThemePalette.WARM_CREAM -> "Cream"
    ThemePalette.SAGE -> "Sage"
    ThemePalette.ROSE -> "Rose"
    ThemePalette.SKY -> "Sky"
    ThemePalette.LAVENDER -> "Lavender"
}

@Composable
private fun M3SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp
        ),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
    )
}

@Composable
private fun M3TonalIconCircle(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun M3PaletteSwatchCircle(palette: ThemePalette, sizeDp: Int) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .then(
                when (palette) {
                    ThemePalette.DYNAMIC -> Modifier.background(
                        Brush.linearGradient(
                            listOf(Color(0xFF7B61FF), Color(0xFFE996A8), Color(0xFFF2CF7B))
                        )
                    )
                    ThemePalette.MONO -> Modifier.background(
                        Brush.linearGradient(
                            listOf(Color(0xFF1A1A1A), Color(0xFF8C8C8C), Color(0xFFF5F5F5))
                        )
                    )
                    else -> Modifier.background(Color(palette.swatchHex))
                }
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (palette == ThemePalette.DYNAMIC && sizeDp >= 28) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size((sizeDp * 0.5f).dp)
            )
        }
    }
}

@Composable
private fun M3ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val haptics = rememberExpressiveHaptics()
    Switch(
        checked = checked,
        onCheckedChange = {
            if (it) haptics.confirm() else haptics.tick()
            onCheckedChange(it)
        },
        thumbContent = if (checked) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize)
                )
            }
        } else null,
        colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            checkedIconColor = MaterialTheme.colorScheme.primary
        )
    )
}

@Composable
private fun M3ListTile(
    icon: ImageVector,
    iconBg: Color,
    iconFg: Color,
    title: String,
    subtitle: String? = null,
    shape: Shape = RoundedCornerShape(24.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    enabled: Boolean = true,
    titleMaxLines: Int = 1,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val motion = LocalMotionConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null && enabled) 0.975f else 1f,
        animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
        label = "m3TileScale"
    )

    val alpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.5f,
        animationSpec = tween(140),
        label = "m3TileAlpha"
    )

    Surface(
        shape = shape,
        color = containerColor.copy(alpha = 1f),
        contentColor = contentColor,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        enabled = enabled,
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true),
                        onClick = onClick
                    )
                } else Modifier
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            M3TonalIconCircle(icon = icon, containerColor = iconBg, contentColor = iconFg)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = contentColor,
                    maxLines = titleMaxLines,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = subtitleColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(10.dp))
                trailing()
            } else if (onClick != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = subtitleColor.copy(alpha = 0.75f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun M3PickerTile(
    icon: ImageVector,
    iconBg: Color,
    iconFg: Color,
    title: String,
    selectedValue: String,
    shape: Shape = RoundedCornerShape(24.dp),
    previewBadge: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val haptics = rememberExpressiveHaptics()
    M3ListTile(
        icon = icon,
        iconBg = iconBg,
        iconFg = iconFg,
        title = title,
        subtitle = selectedValue,
        shape = shape,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (previewBadge != null) {
                    previewBadge()
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Choose $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
            }
        },
        onClick = {
            haptics.tick()
            onClick()
        }
    )
}

@Composable
private fun M3SwitchTile(
    icon: ImageVector? = null,
    iconBg: Color = MaterialTheme.colorScheme.secondaryContainer,
    iconFg: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    shape: Shape = RoundedCornerShape(24.dp),
    onCheckedChange: (Boolean) -> Unit
) {
    val motion = LocalMotionConfig.current
    val haptics = rememberExpressiveHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
        label = "m3SwitchScale"
    )

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true)
            ) {
                if (!checked) haptics.confirm() else haptics.tick()
                onCheckedChange(!checked)
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                M3TonalIconCircle(icon = icon, containerColor = iconBg, contentColor = iconFg)
                Spacer(modifier = Modifier.width(14.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            M3ExpressiveSwitch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun M3RadioIndicator(selected: Boolean) {
    val motion = LocalMotionConfig.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(160),
        label = "radioBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
        animationSpec = tween(160),
        label = "radioBorder"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (motion.responsiveMotion) {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        } else {
            tween(120)
        },
        label = "radioCheckScale"
    )
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(width = 1.5.dp, color = borderColor, shape = CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (checkScale > 0.01f) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(14.dp)
                    .graphicsLayer {
                        scaleX = checkScale
                        scaleY = checkScale
                        alpha = checkScale.coerceIn(0f, 1f)
                    }
            )
        }
    }
}

@Composable
private fun <T> M3OptionPickerDialog(
    title: String,
    options: List<T>,
    selectedOption: T,
    labelFor: (T) -> String,
    leadingPreview: (@Composable (T, Boolean) -> Unit)? = null,
    note: String? = null,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val motion = LocalMotionConfig.current
    val haptics = rememberExpressiveHaptics()
    val enterProgress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var isDismissing by remember { mutableStateOf(false) }

    fun animateDismiss(after: () -> Unit = onDismiss) {
        if (isDismissing) return
        isDismissing = true
        scope.launch {
            enterProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = if (motion.responsiveMotion) 110 else 60)
            )
            after()
        }
    }

    LaunchedEffect(Unit) {
        enterProgress.animateTo(
            targetValue = 1f,
            animationSpec = if (motion.responsiveMotion) {
                spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium)
            } else {
                tween(durationMillis = 120)
            }
        )
    }

    Dialog(
        onDismissRequest = { animateDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ClearDialogBlur()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { animateDismiss() }
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 0.dp,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 32.dp)
                    .widthIn(max = 330.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val p = enterProgress.value.coerceIn(0f, 1.08f)
                        scaleX = 0.90f + 0.10f * p
                        scaleY = 0.90f + 0.10f * p
                        alpha = enterProgress.value.coerceIn(0f, 1f)
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 6.dp, bottom = 14.dp)
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        options.forEachIndexed { idx, option ->
                            val isSelected = option == selectedOption
                            val itemInteraction = remember { MutableInteractionSource() }
                            val itemPressed by itemInteraction.collectIsPressedAsState()
                            val itemScale by animateFloatAsState(
                                targetValue = if (itemPressed) 0.96f else 1f,
                                animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
                                label = "pickerItemScale_$idx"
                            )
                            val itemShape = m3GroupItemShape(idx, options.size)
                            val itemBg by animateColorAsState(
                                targetValue = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                animationSpec = tween(160),
                                label = "pickerItemBg_$idx"
                            )
                            val itemFg by animateColorAsState(
                                targetValue = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                animationSpec = tween(160),
                                label = "pickerItemFg_$idx"
                            )
                            Surface(
                                shape = itemShape,
                                color = itemBg,
                                contentColor = itemFg,
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = itemScale
                                        scaleY = itemScale
                                    }
                                    .clip(itemShape)
                                    .clickable(
                                        interactionSource = itemInteraction,
                                        indication = ripple(bounded = true)
                                    ) {
                                        if (!isSelected) haptics.confirm() else haptics.tick()
                                        onSelect(option)
                                        animateDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (leadingPreview != null) {
                                        leadingPreview(option, isSelected)
                                        Spacer(modifier = Modifier.width(12.dp))
                                    }
                                    Text(
                                        text = labelFor(option),
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontSize = 15.5.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = itemFg,
                                        modifier = Modifier.weight(1f)
                                    )
                                    M3RadioIndicator(selected = isSelected)
                                }
                            }
                        }
                    }

                    if (!note.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = note,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { animateDismiss() }) {
                            Text("Cancel", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperEffectDialog(
    selectedEffect: WallpaperEffect,
    amount: Float,
    onSelectEffect: (WallpaperEffect) -> Unit,
    onAmountChange: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val motion = LocalMotionConfig.current
    val haptics = rememberExpressiveHaptics()
    val enterProgress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var isDismissing by remember { mutableStateOf(false) }

    fun animateDismiss(after: () -> Unit = onDismiss) {
        if (isDismissing) return
        isDismissing = true
        scope.launch {
            enterProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = if (motion.responsiveMotion) 110 else 60)
            )
            after()
        }
    }

    LaunchedEffect(Unit) {
        enterProgress.animateTo(
            targetValue = 1f,
            animationSpec = if (motion.responsiveMotion) {
                spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium)
            } else {
                tween(durationMillis = 120)
            }
        )
    }

    // Exact order: Auto, Light, Dark, Blur, then Slider at bottom
    val effects = remember {
        listOf(
            WallpaperEffect.AUTO,
            WallpaperEffect.LIGHT,
            WallpaperEffect.DARK,
            WallpaperEffect.BLUR
        )
    }
    val pct = ((amount * 100f) + 0.5f).toInt().coerceIn(0, 100)
    val sliderLabel = when (selectedEffect) {
        WallpaperEffect.AUTO -> "Auto overlay"
        WallpaperEffect.LIGHT -> "Light overlay"
        WallpaperEffect.DARK -> "Dark overlay"
        WallpaperEffect.BLUR -> "Blur amount"
    }

    Dialog(
        onDismissRequest = { animateDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        // Lighten default dialog dim so the user can clearly see live wallpaper changes behind it
        ClearDialogBlur(dimAmount = 0.18f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { animateDismiss() }
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 0.dp,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 32.dp)
                    .widthIn(max = 330.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val p = enterProgress.value.coerceIn(0f, 1.08f)
                        scaleX = 0.90f + 0.10f * p
                        scaleY = 0.90f + 0.10f * p
                        alpha = enterProgress.value.coerceIn(0f, 1f)
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Text(
                        text = "Wallpaper effect",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 6.dp, bottom = 14.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        effects.forEachIndexed { idx, effect ->
                            val isSelected = effect == selectedEffect
                            val itemInteraction = remember { MutableInteractionSource() }
                            val itemPressed by itemInteraction.collectIsPressedAsState()
                            val itemScale by animateFloatAsState(
                                targetValue = if (itemPressed) 0.96f else 1f,
                                animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
                                label = "wpEffectScale_${effect.name}"
                            )
                            val itemShape = m3GroupItemShape(idx, effects.size)
                            val itemBg by animateColorAsState(
                                targetValue = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                animationSpec = tween(160),
                                label = "wpEffectBg_${effect.name}"
                            )
                            val itemFg by animateColorAsState(
                                targetValue = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                animationSpec = tween(160),
                                label = "wpEffectFg_${effect.name}"
                            )
                            val effectIcon = when (effect) {
                                WallpaperEffect.AUTO -> Icons.Rounded.BrightnessAuto
                                WallpaperEffect.LIGHT -> Icons.Rounded.LightMode
                                WallpaperEffect.DARK -> Icons.Rounded.DarkMode
                                WallpaperEffect.BLUR -> Icons.Rounded.BlurOn
                            }
                            Surface(
                                shape = itemShape,
                                color = itemBg,
                                contentColor = itemFg,
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = itemScale
                                        scaleY = itemScale
                                    }
                                    .clip(itemShape)
                                    .clickable(
                                        interactionSource = itemInteraction,
                                        indication = ripple(bounded = true)
                                    ) {
                                        if (!isSelected) haptics.confirm() else haptics.tick()
                                        onSelectEffect(effect)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = effectIcon,
                                        contentDescription = null,
                                        tint = itemFg,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = effect.displayName,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontSize = 15.5.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = itemFg,
                                        modifier = Modifier.weight(1f)
                                    )
                                    M3RadioIndicator(selected = isSelected)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Adaptive amount slider at bottom
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AnimatedContent(
                                    targetState = sliderLabel,
                                    transitionSpec = { fadeIn(tween(130)) togetherWith fadeOut(tween(90)) },
                                    label = "wpEffectSliderLabel"
                                ) { label ->
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Slider(
                                value = amount,
                                onValueChange = onAmountChange,
                                valueRange = 0f..1f
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { animateDismiss() }) {
                            Text("Done", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsCategorySheet(
    category: SettingsCategory,
    state: DaylightState,
    onEditName: () -> Unit,
    onGreetingStyleChange: (GreetingStyle) -> Unit,
    onPaletteChange: (ThemePalette) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onMatchIconPackToThemeChange: (Boolean) -> Unit,
    onWallpaperModeChange: (WallpaperMode) -> Unit,
    onPickGalleryWallpaper: () -> Unit,
    onOpenSystemWallpaperPicker: () -> Unit,
    onWallpaperEffectChange: (WallpaperEffect) -> Unit,
    onWallpaperScrimChange: (Float) -> Unit,
    onOpenIconPackPicker: () -> Unit,
    onIconShapeChange: (AppIconShape) -> Unit,
    onDrawerIconSizeChange: (Int) -> Unit,
    onShowDrawerLabelsChange: (Boolean) -> Unit,
    onOpenHiddenApps: () -> Unit,
    onShortcutGridChange: (Int, Int) -> Unit,
    onShortcutLayoutChange: (ShortcutLayoutStyle) -> Unit,
    onShowShortcutLabelsChange: (Boolean) -> Unit,
    onHomeIconSizeChange: (Int) -> Unit,
    onDiscoverSearchEngineChange: (SearchEngine) -> Unit,
    onDiscoverMatchHomeLayoutChange: (Boolean) -> Unit,
    onDiscoverColsChange: (Int) -> Unit,
    onDiscoverLayoutChange: (ShortcutLayoutStyle) -> Unit,
    onShowDiscoverLabelsChange: (Boolean) -> Unit,
    onShowDiscoverSearchBarChange: (Boolean) -> Unit,
    onShowDiscoverAddTileChange: (Boolean) -> Unit,
    onAutoSyncFaviconsChange: (Boolean) -> Unit,
    onSyncDiscoverIconsNow: () -> Unit,
    onAddDiscoverWebsite: () -> Unit,
    onResetDiscoverSites: () -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onResponsiveMotionChange: (Boolean) -> Unit,
    onBackupToFile: () -> Unit,
    onRestoreFromFile: () -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = rememberExpressiveHaptics()
    var showResetDialog by remember { mutableStateOf(false) }
    var showResetSitesDialog by remember { mutableStateOf(false) }
    var showRestoreBackupDialog by remember { mutableStateOf(false) }
    var activePicker by remember(category) { mutableStateOf<ActivePicker?>(null) }

    val scrollState = rememberScrollState()
    DaylightSheetOverlay(
        onDismissRequest = onDismiss,
        maxHeightFraction = 0.88f,
        isContentAtTop = { !scrollState.canScrollBackward }
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
        ) {
            Text(
                text = category.title,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Normal),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
        ) {
            when (category) {
                SettingsCategory.APPEARANCE -> {
                    val activePackName = if (state.selectedIconPackPackage.isNullOrBlank()) "System Default"
                    else state.availableIconPacks.find { it.packageName == state.selectedIconPackPackage }?.label ?: "Custom"
                    val hasThirdPartyPack = !state.selectedIconPackPackage.isNullOrBlank()
                    val themeCardCount = if (hasThirdPartyPack) 4 else 3

                    M3SectionTitle("Theme")
                    val iconPackBottomRadius by animateDpAsState(
                        targetValue = if (hasThirdPartyPack) 6.dp else 24.dp,
                        animationSpec = tween(180),
                        label = "iconPackBottomRadius"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        M3PickerTile(
                            icon = Icons.Rounded.Palette,
                            iconBg = MaterialTheme.colorScheme.primaryContainer,
                            iconFg = MaterialTheme.colorScheme.onPrimaryContainer,
                            title = "Color palette",
                            selectedValue = state.themePalette.displayName,
                            shape = m3GroupItemShape(0, themeCardCount),
                            previewBadge = {
                                M3PaletteSwatchCircle(palette = state.themePalette, sizeDp = 22)
                            },
                            onClick = { activePicker = ActivePicker.COLOR_PALETTE }
                        )
                        M3PickerTile(
                            icon = Icons.Rounded.Contrast,
                            iconBg = MaterialTheme.colorScheme.secondaryContainer,
                            iconFg = MaterialTheme.colorScheme.onSecondaryContainer,
                            title = "Theme mode",
                            selectedValue = state.themeMode.displayName,
                            shape = m3GroupItemShape(1, themeCardCount),
                            onClick = { activePicker = ActivePicker.THEME_MODE }
                        )
                        M3ListTile(
                            icon = Icons.Rounded.Category,
                            iconBg = MaterialTheme.colorScheme.primaryContainer,
                            iconFg = MaterialTheme.colorScheme.onPrimaryContainer,
                            title = "3rd-party icon pack",
                            subtitle = "$activePackName • ${state.availableIconPacks.size} found",
                            shape = RoundedCornerShape(
                                topStart = 6.dp,
                                topEnd = 6.dp,
                                bottomStart = iconPackBottomRadius,
                                bottomEnd = iconPackBottomRadius
                            ),
                            onClick = {
                                haptics.tick()
                                onOpenIconPackPicker()
                            }
                        )
                        AnimatedVisibility(
                            visible = hasThirdPartyPack,
                            enter = fadeIn(tween(180)) + expandVertically(spring(dampingRatio = 0.85f, stiffness = 520f)),
                            exit = fadeOut(tween(120)) + shrinkVertically(tween(160))
                        ) {
                            M3SwitchTile(
                                icon = Icons.Rounded.AutoAwesome,
                                iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                                iconFg = MaterialTheme.colorScheme.onTertiaryContainer,
                                title = "Unify icon colors",
                                checked = state.matchIconPackToTheme,
                                shape = m3GroupItemShape(3, 4),
                                onCheckedChange = onMatchIconPackToThemeChange
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    M3SectionTitle("Wallpaper")
                    val showOverlayCard = state.wallpaperMode != WallpaperMode.SOLID
                    val wallpaperBottomRadius by animateDpAsState(
                        targetValue = if (showOverlayCard) 6.dp else 24.dp,
                        animationSpec = tween(180),
                        label = "wallpaperBottomRadius"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        M3PickerTile(
                            icon = Icons.Rounded.Wallpaper,
                            iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                            iconFg = MaterialTheme.colorScheme.onTertiaryContainer,
                            title = "Wallpaper source",
                            selectedValue = state.wallpaperMode.displayName,
                            shape = RoundedCornerShape(
                                topStart = 24.dp,
                                topEnd = 24.dp,
                                bottomStart = wallpaperBottomRadius,
                                bottomEnd = wallpaperBottomRadius
                            ),
                            onClick = { activePicker = ActivePicker.WALLPAPER_MODE }
                        )
                        AnimatedVisibility(
                            visible = showOverlayCard,
                            enter = fadeIn(tween(180)) + expandVertically(spring(dampingRatio = 0.85f, stiffness = 520f)),
                            exit = fadeOut(tween(120)) + shrinkVertically(tween(160))
                        ) {
                            val pct = ((state.wallpaperScrimAlpha * 100f) + 0.5f).toInt().coerceIn(0, 100)
                            M3PickerTile(
                                icon = when (state.wallpaperEffect) {
                                    WallpaperEffect.AUTO -> Icons.Rounded.BrightnessAuto
                                    WallpaperEffect.LIGHT -> Icons.Rounded.LightMode
                                    WallpaperEffect.DARK -> Icons.Rounded.DarkMode
                                    WallpaperEffect.BLUR -> Icons.Rounded.BlurOn
                                },
                                iconBg = MaterialTheme.colorScheme.secondaryContainer,
                                iconFg = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = "Wallpaper effect",
                                selectedValue = "${state.wallpaperEffect.displayName} • $pct%",
                                shape = m3GroupItemShape(1, 2),
                                onClick = { activePicker = ActivePicker.WALLPAPER_EFFECT }
                            )
                        }
                    }
                }

                SettingsCategory.HOME -> {
                    M3SectionTitle("Greeting")
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        M3ListTile(
                            icon = Icons.Rounded.Person,
                            iconBg = MaterialTheme.colorScheme.primaryContainer,
                            iconFg = MaterialTheme.colorScheme.onPrimaryContainer,
                            title = "Your name on device",
                            subtitle = state.userName,
                            shape = m3GroupItemShape(0, 2),
                            trailing = {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(16.dp))
                                }
                            },
                            onClick = {
                                haptics.tick()
                                onEditName()
                            }
                        )
                        M3PickerTile(
                            icon = Icons.Rounded.WavingHand,
                            iconBg = MaterialTheme.colorScheme.secondaryContainer,
                            iconFg = MaterialTheme.colorScheme.onSecondaryContainer,
                            title = "Greeting style",
                            selectedValue = state.greetingStyle.displayName,
                            shape = m3GroupItemShape(1, 2),
                            onClick = { activePicker = ActivePicker.GREETING_STYLE }
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    M3SectionTitle("Shortcut grid")
                    val extraColors = com.daylight.hub.ui.theme.LocalDaylightColors.current
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        M3PickerTile(
                            icon = Icons.Rounded.GridView,
                            iconBg = MaterialTheme.colorScheme.primaryContainer,
                            iconFg = MaterialTheme.colorScheme.onPrimaryContainer,
                            title = "Shortcut layout",
                            selectedValue = state.shortcutLayoutStyle.displayName,
                            shape = m3GroupItemShape(0, 5),
                            onClick = { activePicker = ActivePicker.SHORTCUT_LAYOUT }
                        )
                        Surface(
                            shape = m3GroupItemShape(1, 5),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            tonalElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Icon size",
                                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp, fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            "${state.homeIconSizeDp} dp • Home screen only",
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    val previewSize = state.homeIconSizeDp.dp
                                    val previewShape = when (state.shortcutLayoutStyle) {
                                        ShortcutLayoutStyle.CIRCLE, ShortcutLayoutStyle.PILL -> CircleShape
                                        ShortcutLayoutStyle.SQUIRCLE -> RoundedCornerShape(percent = 30)
                                        ShortcutLayoutStyle.MINIMAL -> RoundedCornerShape(16.dp)
                                    }
                                    Box(
                                        modifier = Modifier.size(72.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(previewSize)
                                                .then(
                                                    if (state.shortcutLayoutStyle == ShortcutLayoutStyle.MINIMAL) Modifier
                                                    else Modifier
                                                        .clip(previewShape)
                                                        .background(extraColors.toggleInactiveBg)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = extraColors.toggleInactiveIcon,
                                                modifier = Modifier.size((state.homeIconSizeDp * 0.42f).coerceIn(18f, 30f).dp)
                                            )
                                        }
                                    }
                                }
                                Slider(
                                    value = state.homeIconSizeDp.toFloat(),
                                    onValueChange = { onHomeIconSizeChange(it.toInt()) },
                                    valueRange = 38f..72f,
                                    steps = 16
                                )
                            }
                        }
                        M3PickerTile(
                            icon = Icons.Rounded.ViewColumn,
                            iconBg = MaterialTheme.colorScheme.secondaryContainer,
                            iconFg = MaterialTheme.colorScheme.onSecondaryContainer,
                            title = "Columns",
                            selectedValue = "${state.shortcutColumns} cols",
                            shape = m3GroupItemShape(2, 5),
                            onClick = { activePicker = ActivePicker.SHORTCUT_COLS }
                        )
                        M3PickerTile(
                            icon = Icons.Rounded.TableRows,
                            iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                            iconFg = MaterialTheme.colorScheme.onTertiaryContainer,
                            title = "Rows",
                            selectedValue = "${state.shortcutRows}",
                            shape = m3GroupItemShape(3, 5),
                            onClick = { activePicker = ActivePicker.SHORTCUT_ROWS }
                        )
                        M3SwitchTile(
                            icon = Icons.AutoMirrored.Rounded.Label,
                            iconBg = MaterialTheme.colorScheme.secondaryContainer,
                            iconFg = MaterialTheme.colorScheme.onSecondaryContainer,
                            title = "Show labels on Home",
                            checked = state.showShortcutLabels,
                            shape = m3GroupItemShape(4, 5),
                            onCheckedChange = onShowShortcutLabelsChange
                        )
                    }
                }

                SettingsCategory.DISCOVER -> {
                    M3SectionTitle("Search")
                    M3PickerTile(
                        icon = Icons.Rounded.Search,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconFg = MaterialTheme.colorScheme.onPrimaryContainer,
                        title = "Search engine",
                        selectedValue = state.discoverSearchEngine.displayName,
                        onClick = { activePicker = ActivePicker.SEARCH_ENGINE }
                    )

                    Spacer(modifier = Modifier.height(20.dp))
                    M3SectionTitle("Layout & display")
                    val layoutItemsCount = if (state.discoverMatchHomeLayout) 3 else 6
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        M3SwitchTile(
                            icon = Icons.Rounded.GridView,
                            iconBg = MaterialTheme.colorScheme.primaryContainer,
                            iconFg = MaterialTheme.colorScheme.onPrimaryContainer,
                            title = "Match Home layout",
                            subtitle = "Same columns, style, shape & labels",
                            checked = state.discoverMatchHomeLayout,
                            shape = m3GroupItemShape(0, layoutItemsCount),
                            onCheckedChange = onDiscoverMatchHomeLayoutChange
                        )
                        AnimatedVisibility(
                            visible = !state.discoverMatchHomeLayout,
                            enter = fadeIn(tween(180)) + expandVertically(spring(dampingRatio = 0.85f, stiffness = 520f)),
                            exit = fadeOut(tween(120)) + shrinkVertically(tween(160))
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                M3PickerTile(
                                    icon = Icons.Rounded.GridView,
                                    iconBg = MaterialTheme.colorScheme.secondaryContainer,
                                    iconFg = MaterialTheme.colorScheme.onSecondaryContainer,
                                    title = "Layout style",
                                    selectedValue = state.discoverLayoutStyle.displayName,
                                    shape = m3GroupItemShape(1, 6),
                                    onClick = { activePicker = ActivePicker.DISCOVER_LAYOUT }
                                )
                                M3PickerTile(
                                    icon = Icons.Rounded.ViewColumn,
                                    iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                                    iconFg = MaterialTheme.colorScheme.onTertiaryContainer,
                                    title = "Columns",
                                    selectedValue = "${state.discoverColumns} cols",
                                    shape = m3GroupItemShape(2, 6),
                                    onClick = { activePicker = ActivePicker.DISCOVER_COLS }
                                )
                                M3SwitchTile(
                                    icon = Icons.AutoMirrored.Rounded.Label,
                                    iconBg = MaterialTheme.colorScheme.secondaryContainer,
                                    iconFg = MaterialTheme.colorScheme.onSecondaryContainer,
                                    title = "Show website labels",
                                    checked = state.showDiscoverLabels,
                                    shape = m3GroupItemShape(3, 6),
                                    onCheckedChange = onShowDiscoverLabelsChange
                                )
                            }
                        }
                        M3SwitchTile(
                            icon = Icons.Rounded.Search,
                            iconBg = MaterialTheme.colorScheme.secondaryContainer,
                            iconFg = MaterialTheme.colorScheme.onSecondaryContainer,
                            title = "Show search bar",
                            checked = state.showDiscoverSearchBar,
                            shape = m3GroupItemShape(if (state.discoverMatchHomeLayout) 1 else 4, layoutItemsCount),
                            onCheckedChange = onShowDiscoverSearchBarChange
                        )
                        M3SwitchTile(
                            icon = Icons.Rounded.Sync,
                            iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                            iconFg = MaterialTheme.colorScheme.onTertiaryContainer,
                            title = "Auto-sync site icons",
                            subtitle = "Syncs icon only when adding a new website",
                            checked = state.autoSyncFavicons,
                            shape = m3GroupItemShape(if (state.discoverMatchHomeLayout) 2 else 5, layoutItemsCount),
                            onCheckedChange = onAutoSyncFaviconsChange
                        )
                    }
                }

                SettingsCategory.ICONS -> {
                    M3SectionTitle("Style")
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        M3PickerTile(
                            icon = Icons.Rounded.Interests,
                            iconBg = MaterialTheme.colorScheme.secondaryContainer,
                            iconFg = MaterialTheme.colorScheme.onSecondaryContainer,
                            title = "Icon shape",
                            selectedValue = state.appIconShape.displayName,
                            shape = m3GroupItemShape(0, 1),
                            previewBadge = {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(shapeForAppIcon(state.appIconShape))
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            },
                            onClick = { activePicker = ActivePicker.ICON_SHAPE }
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    M3SectionTitle("App drawer")
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Surface(
                            shape = m3GroupItemShape(0, 3),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            tonalElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Icon size", style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp, fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface)
                                        Text("${state.drawerIconSizeDp} dp • All Apps only", style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    val previewApp = state.installedApps.firstOrNull()
                                    Box(
                                        modifier = Modifier.size(72.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        FullAppIcon(
                                            bitmap = previewApp?.iconBitmap,
                                            fallbackLabel = previewApp?.label ?: "A",
                                            iconShape = state.appIconShape,
                                            size = state.drawerIconSizeDp.dp
                                        )
                                    }
                                }
                                Slider(
                                    value = state.drawerIconSizeDp.toFloat(),
                                    onValueChange = { onDrawerIconSizeChange(it.toInt()) },
                                    valueRange = 38f..72f,
                                    steps = 16
                                )
                            }
                        }
                        M3SwitchTile(
                            icon = Icons.AutoMirrored.Rounded.Label,
                            iconBg = MaterialTheme.colorScheme.secondaryContainer,
                            iconFg = MaterialTheme.colorScheme.onSecondaryContainer,
                            title = "Show labels in Search",
                            checked = state.showDrawerLabels,
                            shape = m3GroupItemShape(1, 3),
                            onCheckedChange = onShowDrawerLabelsChange
                        )
                        M3ListTile(
                            icon = Icons.Rounded.VisibilityOff,
                            iconBg = MaterialTheme.colorScheme.surfaceContainerHighest,
                            iconFg = MaterialTheme.colorScheme.onSurfaceVariant,
                            title = "Hidden apps",
                            subtitle = if (state.hiddenApps.isEmpty()) "None hidden" else "${state.hiddenApps.size} hidden",
                            shape = m3GroupItemShape(2, 3),
                            onClick = {
                                haptics.tick()
                                onOpenHiddenApps()
                            }
                        )
                    }
                }

                SettingsCategory.BACKUP -> {
                    M3SectionTitle("Included in your backup")
                    M3ListTile(
                        icon = Icons.Rounded.Backup,
                        iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                        iconFg = MaterialTheme.colorScheme.onTertiaryContainer,
                        title = "Settings, icons, widgets & sites",
                        subtitle = "${state.customAppIcons.size} custom icons • ${state.widgets.size} widgets • ${state.discoverSites.size} websites",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )

                    Spacer(modifier = Modifier.height(18.dp))
                    M3SectionTitle("Actions")
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        M3ListTile(
                            icon = Icons.Rounded.Download,
                            iconBg = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                            iconFg = MaterialTheme.colorScheme.onPrimary,
                            title = "Back up to file",
                            subtitle = "Save everything as one file",
                            shape = m3GroupItemShape(0, 2),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            subtitleColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            enabled = !state.isBackupBusy,
                            trailing = if (state.isBackupBusy && state.backupActiveOp == BackupOp.BACKUP) {
                                {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.5.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            } else null,
                            onClick = {
                                haptics.confirm()
                                onBackupToFile()
                            }
                        )
                        M3ListTile(
                            icon = Icons.Rounded.Upload,
                            iconBg = MaterialTheme.colorScheme.secondaryContainer,
                            iconFg = MaterialTheme.colorScheme.onSecondaryContainer,
                            title = "Restore from file",
                            subtitle = "Load a saved Daylight backup",
                            shape = m3GroupItemShape(1, 2),
                            enabled = !state.isBackupBusy,
                            trailing = if (state.isBackupBusy && state.backupActiveOp == BackupOp.RESTORE) {
                                {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.5.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            } else null,
                            onClick = {
                                haptics.tick()
                                showRestoreBackupDialog = true
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = !state.backupStatusMessage.isNullOrBlank(),
                        enter = fadeIn(tween(180)) + expandVertically(spring(dampingRatio = 0.85f, stiffness = 520f)),
                        exit = fadeOut(tween(120)) + shrinkVertically(tween(160))
                    ) {
                        val isErr = state.backupStatusIsError
                        val statusBg = if (isErr) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
                        val statusFg = if (isErr) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
                        Column {
                            Spacer(modifier = Modifier.height(14.dp))
                            M3ListTile(
                                icon = if (isErr) Icons.Rounded.ErrorOutline else Icons.Rounded.Check,
                                iconBg = statusFg.copy(alpha = 0.12f),
                                iconFg = statusFg,
                                title = state.backupStatusMessage.orEmpty(),
                                titleMaxLines = 4,
                                containerColor = statusBg,
                                contentColor = statusFg
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Tip: If you move to a different phone, some widgets may need to be added again because Android ties widgets to each device.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }

                SettingsCategory.SYSTEM -> {
                    M3SectionTitle("Feel & motion")
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        M3SwitchTile(
                            icon = Icons.Rounded.Vibration,
                            iconBg = MaterialTheme.colorScheme.primaryContainer,
                            iconFg = MaterialTheme.colorScheme.onPrimaryContainer,
                            title = "Haptic feedback",
                            subtitle = "Subtle vibration on taps",
                            checked = state.hapticsEnabled,
                            shape = m3GroupItemShape(0, 2),
                            onCheckedChange = onHapticsChange
                        )
                        M3SwitchTile(
                            icon = Icons.Rounded.TouchApp,
                            iconBg = MaterialTheme.colorScheme.secondaryContainer,
                            iconFg = MaterialTheme.colorScheme.onSecondaryContainer,
                            title = "Responsive press motion",
                            subtitle = "Smooth button scale effect",
                            checked = state.responsiveMotion,
                            shape = m3GroupItemShape(1, 2),
                            onCheckedChange = onResponsiveMotionChange
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    M3SectionTitle("Reset")
                    M3ListTile(
                        icon = Icons.Rounded.Refresh,
                        iconBg = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.12f),
                        iconFg = MaterialTheme.colorScheme.onErrorContainer,
                        title = "Restore defaults",
                        subtitle = "Keeps your name, wallpaper, icon pack & theme",
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        subtitleColor = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                        onClick = { showResetDialog = true }
                    )
                }
            }
        }
    }

    // Selectable menu overlays for multi-choice options
    when (activePicker) {
        ActivePicker.COLOR_PALETTE -> M3OptionPickerDialog(
            title = "Color palette",
            options = ThemePalette.entries,
            selectedOption = state.themePalette,
            labelFor = { it.displayName },
            leadingPreview = { palette, _ -> M3PaletteSwatchCircle(palette = palette, sizeDp = 28) },
            note = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) "Dynamic colors require Android 12+" else null,
            onSelect = onPaletteChange,
            onDismiss = { activePicker = null }
        )

        ActivePicker.THEME_MODE -> M3OptionPickerDialog(
            title = "Theme mode",
            options = ThemeMode.entries,
            selectedOption = state.themeMode,
            labelFor = { it.displayName },
            onSelect = onThemeModeChange,
            onDismiss = { activePicker = null }
        )

        ActivePicker.WALLPAPER_MODE -> M3OptionPickerDialog(
            title = "Wallpaper source",
            options = WallpaperMode.entries,
            selectedOption = state.wallpaperMode,
            labelFor = { it.displayName },
            onSelect = { mode ->
                when (mode) {
                    WallpaperMode.CUSTOM -> {
                        if (state.hasCustomWallpaper) {
                            onWallpaperModeChange(WallpaperMode.CUSTOM)
                        }
                        onPickGalleryWallpaper()
                    }
                    WallpaperMode.SYSTEM -> {
                        onWallpaperModeChange(WallpaperMode.SYSTEM)
                        onOpenSystemWallpaperPicker()
                    }
                    WallpaperMode.SOLID -> onWallpaperModeChange(WallpaperMode.SOLID)
                }
            },
            onDismiss = { activePicker = null }
        )

        ActivePicker.WALLPAPER_EFFECT -> WallpaperEffectDialog(
            selectedEffect = state.wallpaperEffect,
            amount = state.wallpaperScrimAlpha,
            onSelectEffect = onWallpaperEffectChange,
            onAmountChange = onWallpaperScrimChange,
            onDismiss = { activePicker = null }
        )

        ActivePicker.GREETING_STYLE -> M3OptionPickerDialog(
            title = "Greeting style",
            options = GreetingStyle.entries,
            selectedOption = state.greetingStyle,
            labelFor = { it.displayName },
            onSelect = onGreetingStyleChange,
            onDismiss = { activePicker = null }
        )

        ActivePicker.SHORTCUT_LAYOUT -> M3OptionPickerDialog(
            title = "Shortcut layout",
            options = ShortcutLayoutStyle.entries,
            selectedOption = state.shortcutLayoutStyle,
            labelFor = { it.displayName },
            onSelect = onShortcutLayoutChange,
            onDismiss = { activePicker = null }
        )

        ActivePicker.SHORTCUT_COLS -> M3OptionPickerDialog(
            title = "Columns",
            options = listOf(3, 4, 5),
            selectedOption = state.shortcutColumns,
            labelFor = { "$it columns" },
            onSelect = { onShortcutGridChange(it, state.shortcutRows) },
            onDismiss = { activePicker = null }
        )

        ActivePicker.SHORTCUT_ROWS -> M3OptionPickerDialog(
            title = "Rows",
            options = listOf(1, 2, 3, 4),
            selectedOption = state.shortcutRows,
            labelFor = { if (it == 1) "1 row" else "$it rows" },
            onSelect = { onShortcutGridChange(state.shortcutColumns, it) },
            onDismiss = { activePicker = null }
        )

        ActivePicker.SEARCH_ENGINE -> M3OptionPickerDialog(
            title = "Search engine",
            options = SearchEngine.entries,
            selectedOption = state.discoverSearchEngine,
            labelFor = { it.displayName },
            onSelect = onDiscoverSearchEngineChange,
            onDismiss = { activePicker = null }
        )

        ActivePicker.DISCOVER_LAYOUT -> M3OptionPickerDialog(
            title = "Layout style",
            options = ShortcutLayoutStyle.entries,
            selectedOption = state.discoverLayoutStyle,
            labelFor = { it.displayName },
            onSelect = onDiscoverLayoutChange,
            onDismiss = { activePicker = null }
        )

        ActivePicker.DISCOVER_COLS -> M3OptionPickerDialog(
            title = "Columns",
            options = listOf(3, 4, 5),
            selectedOption = state.discoverColumns,
            labelFor = { "$it columns" },
            onSelect = onDiscoverColsChange,
            onDismiss = { activePicker = null }
        )

        ActivePicker.ICON_SHAPE -> M3OptionPickerDialog(
            title = "Icon shape",
            options = AppIconShape.entries,
            selectedOption = state.appIconShape,
            labelFor = { it.displayName },
            leadingPreview = { shape, isSelected ->
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(shapeForAppIcon(shape))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                )
            },
            onSelect = onIconShapeChange,
            onDismiss = { activePicker = null }
        )

        null -> Unit
    }

    if (showRestoreBackupDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreBackupDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Restore from backup?") },
            text = {
                ClearDialogBlur()
                Text("This will replace your current settings, manually set app icons, widgets, and saved websites with the ones inside the file you pick.")
            },
            confirmButton = {
                TextButton(onClick = { showRestoreBackupDialog = false; haptics.confirm(); onRestoreFromFile() }) {
                    Text("Choose file", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreBackupDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Restore defaults?") },
            text = {
                ClearDialogBlur()
                Text("Resets shortcuts, widgets, hidden apps, custom names, custom icons, and Discover websites. Your name, wallpaper, icon pack, and theme stay saved.")
            },
            confirmButton = {
                TextButton(onClick = { showResetDialog = false; haptics.confirm(); onResetDefaults() }) {
                    Text("Restore", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showResetSitesDialog) {
        AlertDialog(
            onDismissRequest = { showResetSitesDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Reset starter sites?") },
            text = {
                ClearDialogBlur()
                Text("Replaces your Discover links with the default popular websites and re-syncs their icons.")
            },
            confirmButton = {
                TextButton(onClick = { showResetSitesDialog = false; haptics.confirm(); onResetDiscoverSites() }) {
                    Text("Reset", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetSitesDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

// Per-App Custom Icon Picker Sheet from ANY installed 3rd-party icon pack!
@Composable
fun IconPickerSheet(
    app: InstalledAppInfo,
    displayLabel: String,
    iconShape: AppIconShape,
    availablePacks: List<IconPackInfo>,
    defaultPackPackage: String?,
    onApplyCustomIcon: (packPackage: String?, drawableName: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val motion = LocalMotionConfig.current
    val haptics = rememberExpressiveHaptics()
    var selectedPack by remember(defaultPackPackage) {
        mutableStateOf(
            defaultPackPackage?.takeIf { p -> availablePacks.any { it.packageName == p } }
                ?: availablePacks.firstOrNull()?.packageName
        )
    }
    LaunchedEffect(availablePacks) {
        if (selectedPack == null || availablePacks.none { it.packageName == selectedPack }) {
            selectedPack = defaultPackPackage?.takeIf { p -> availablePacks.any { it.packageName == p } }
                ?: availablePacks.firstOrNull()?.packageName
        }
    }
    var drawableNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(selectedPack) {
        val pack = selectedPack
        if (pack.isNullOrBlank()) {
            drawableNames = emptyList()
            return@LaunchedEffect
        }
        isLoading = true
        drawableNames = withContext(Dispatchers.IO) {
            IconPackManager.listDrawableNames(context, pack)
        }
        isLoading = false
    }

    val filteredNames = remember(drawableNames, query) {
        if (query.isBlank()) drawableNames.take(180)
        else drawableNames.filter { it.contains(query, ignoreCase = true) }.take(180)
    }

    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    LaunchedEffect(selectedPack, query) {
        gridState.scrollToItem(0)
    }
    DaylightSheetOverlay(
        onDismissRequest = onDismiss,
        fillHeightFraction = 0.84f,
        isContentAtTop = {
            availablePacks.isEmpty() || isLoading || filteredNames.isEmpty() || !gridState.canScrollBackward
        }
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    FullAppIcon(bitmap = app.iconBitmap, fallbackLabel = displayLabel, iconShape = iconShape, size = 40.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Change icon", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text(displayLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                TextButton(onClick = {
                    haptics.tick()
                    onApplyCustomIcon(null, null)
                }) {
                    Text("Reset", color = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (availablePacks.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No 3rd-party icon packs found on this device. Install any ADW/Nova/Lawnchair icon pack to pick custom icons.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availablePacks.forEach { pack ->
                        val selected = selectedPack == pack.packageName
                        FilterChip(
                            selected = selected,
                            onClick = {
                                haptics.tick()
                                selectedPack = pack.packageName
                                query = ""
                            },
                            label = { Text(pack.label, maxLines = 1) },
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            shape = CircleShape
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search icon names...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = if (query.isNotEmpty()) {
                        { IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, contentDescription = "Clear") } }
                    } else null,
                    singleLine = true,
                    colors = daylightTextFieldColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, borderless = true),
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                val activePack = selectedPack
                AnimatedContent(
                    targetState = when {
                        isLoading || activePack == null -> 0
                        filteredNames.isEmpty() -> 1
                        else -> 2
                    },
                    transitionSpec = { fadeIn(tween(170)) togetherWith fadeOut(tween(100)) },
                    label = "iconPickerContent",
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) { viewState ->
                    when (viewState) {
                        0 -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(strokeWidth = 3.dp)
                            }
                        }
                        1 -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    "No matching icons found",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        else -> {
                            val packKey = activePack ?: return@AnimatedContent
                            val previewCache = remember(packKey) { android.util.LruCache<String, ImageBitmap>(180) }
                            LazyVerticalGrid(
                                state = gridState,
                                columns = GridCells.Fixed(4),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 16.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(filteredNames, key = { "$packKey|$it" }, contentType = { "iconItem" }) { name ->
                                    val cacheKey = "$packKey|$name"
                                    var previewBmp by remember(cacheKey) { mutableStateOf(previewCache.get(cacheKey)) }
                                    LaunchedEffect(cacheKey) {
                                        if (previewBmp == null) {
                                            val loaded = withContext(Dispatchers.IO) {
                                                IconPackManager.loadSingleDrawableBitmap(context, packKey, name, 96)?.asImageBitmap()
                                            }
                                            if (loaded != null) {
                                                previewCache.put(cacheKey, loaded)
                                                previewBmp = loaded
                                            }
                                        }
                                    }
                                    val tileInteraction = remember { MutableInteractionSource() }
                                    val tilePressed by tileInteraction.collectIsPressedAsState()
                                    val tileScale by animateFloatAsState(
                                        targetValue = if (tilePressed) 0.91f else 1f,
                                        animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
                                        label = "iconPickScale"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .graphicsLayer {
                                                scaleX = tileScale
                                                scaleY = tileScale
                                            }
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .clickable(
                                                interactionSource = tileInteraction,
                                                indication = ripple(bounded = true)
                                            ) {
                                                haptics.confirm()
                                                onApplyCustomIcon(packKey, name)
                                            }
                                            .padding(10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Crossfade(
                                            targetState = previewBmp,
                                            animationSpec = tween(160),
                                            label = "iconPickFade"
                                        ) { bmp ->
                                            if (bmp != null) {
                                                Image(
                                                    bitmap = bmp,
                                                    contentDescription = name,
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.size(46.dp)
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
