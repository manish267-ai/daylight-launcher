package com.daylight.hub.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.AirplanemodeInactive
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SignalCellularOff
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.ripple
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daylight.hub.data.AppIconShape
import com.daylight.hub.data.AppTab
import com.daylight.hub.data.DeviceStatusSnapshot
import com.daylight.hub.data.QuickActionType
import com.daylight.hub.data.ShortcutLayoutStyle
import com.daylight.hub.ui.theme.LocalDaylightColors
import com.daylight.hub.ui.theme.LocalHasWallpaper
import com.daylight.hub.ui.theme.wallpaperTextShadow
import kotlin.math.abs
import kotlin.math.roundToInt

data class MotionConfig(
    val hapticsEnabled: Boolean = true,
    val responsiveMotion: Boolean = true
)

val LocalMotionConfig = compositionLocalOf { MotionConfig() }

object CrispMotion {
    fun pressScaleSpec(smooth: Boolean) = if (smooth) {
        spring<Float>(dampingRatio = 0.86f, stiffness = 960f)
    } else {
        tween<Float>(durationMillis = 70)
    }

    fun slideDpSpec(smooth: Boolean) = if (smooth) {
        spring<Dp>(dampingRatio = 0.9f, stiffness = 680f)
    } else {
        tween<Dp>(durationMillis = 120, easing = FastOutSlowInEasing)
    }
}

class ExpressiveHaptics(
    private val view: android.view.View,
    private val enabled: Boolean
) {
    fun tick() {
        if (!enabled) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            HapticFeedbackConstants.CLOCK_TICK
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(constant)
    }

    fun confirm() {
        if (!enabled) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(constant)
    }

    fun longPress() {
        if (!enabled) return
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
}

@Composable
fun rememberExpressiveHaptics(): ExpressiveHaptics {
    val view = LocalView.current
    val motion = LocalMotionConfig.current
    return remember(view, motion.hapticsEnabled) {
        ExpressiveHaptics(view, motion.hapticsEnabled)
    }
}

@Composable
fun ProvideMotionConfig(
    hapticsEnabled: Boolean,
    responsiveMotion: Boolean,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalMotionConfig provides MotionConfig(hapticsEnabled, responsiveMotion),
        content = content
    )
}

private val CachedSquircleShape = RoundedCornerShape(percent = 28)
private val CachedRoundedShape = RoundedCornerShape(percent = 20)
private val CachedTeardropShape = RoundedCornerShape(
    topStartPercent = 50,
    topEndPercent = 50,
    bottomEndPercent = 50,
    bottomStartPercent = 12
)
private val CachedPebbleShape = RoundedCornerShape(
    topStartPercent = 42,
    topEndPercent = 28,
    bottomEndPercent = 42,
    bottomStartPercent = 28
)

fun shapeForAppIcon(shape: AppIconShape): Shape = when (shape) {
    AppIconShape.ORIGINAL -> RectangleShape
    AppIconShape.SQUIRCLE -> CachedSquircleShape
    AppIconShape.CIRCLE -> CircleShape
    AppIconShape.ROUNDED -> CachedRoundedShape
    AppIconShape.TEARDROP -> CachedTeardropShape
    AppIconShape.PEBBLE -> CachedPebbleShape
}

fun quickActionIcon(type: QuickActionType, status: DeviceStatusSnapshot = DeviceStatusSnapshot()): ImageVector = when (type) {
    QuickActionType.EMPTY -> Icons.Rounded.Add
    QuickActionType.DISCOVER -> Icons.Rounded.Explore
    QuickActionType.REMINDERS -> Icons.Rounded.CalendarToday
    QuickActionType.MUSIC -> Icons.Rounded.MusicNote
    QuickActionType.MESSAGES -> Icons.Rounded.ChatBubbleOutline
    QuickActionType.PHONE -> Icons.Rounded.Call
    QuickActionType.SEARCH -> Icons.Rounded.Search
    QuickActionType.CAMERA -> Icons.Rounded.CameraAlt
    QuickActionType.BROWSER -> Icons.Rounded.Language
    QuickActionType.MAPS -> Icons.Rounded.Map
    QuickActionType.CLOCK -> Icons.Rounded.Alarm
    QuickActionType.CALCULATOR -> Icons.Rounded.Calculate
    QuickActionType.CALENDAR -> Icons.Rounded.CalendarToday
    QuickActionType.SETTINGS -> Icons.Rounded.Settings
    QuickActionType.WIFI -> if (status.isWifiEnabled || status.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff
    QuickActionType.BLUETOOTH -> if (status.isBluetoothEnabled) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothDisabled
    QuickActionType.AIRPLANE -> if (status.isAirplaneModeOn) Icons.Rounded.AirplanemodeActive else Icons.Rounded.AirplanemodeInactive
    QuickActionType.DATA -> if (status.isMobileDataOn) Icons.Rounded.SignalCellularAlt else Icons.Rounded.SignalCellularOff
    QuickActionType.FLASHLIGHT -> if (status.isFlashlightOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff
    QuickActionType.SOUND -> when (status.soundMode) {
        com.daylight.hub.data.SoundMode.VIBRATE -> Icons.Rounded.Vibration
        com.daylight.hub.data.SoundMode.SILENT -> Icons.AutoMirrored.Rounded.VolumeOff
        com.daylight.hub.data.SoundMode.RING -> Icons.AutoMirrored.Rounded.VolumeUp
    }
    QuickActionType.DISPLAY -> if (status.isAutoBrightness) Icons.Rounded.BrightnessAuto else Icons.Rounded.Brightness6
    QuickActionType.BATTERY -> if (status.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd
    QuickActionType.CUSTOM_APP -> Icons.Rounded.Apps
}

fun soundModeLabel(status: DeviceStatusSnapshot): String = status.soundMode.label

@Composable
fun daylightTextFieldColors(
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    borderless: Boolean = false
): TextFieldColors {
    val cs = MaterialTheme.colorScheme
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = cs.onSurface,
        unfocusedTextColor = cs.onSurface,
        disabledTextColor = cs.onSurface.copy(alpha = 0.5f),
        focusedContainerColor = if (borderless) containerColor else Color.Transparent,
        unfocusedContainerColor = if (borderless) containerColor else Color.Transparent,
        cursorColor = cs.primary,
        focusedBorderColor = if (borderless) Color.Transparent else cs.primary,
        unfocusedBorderColor = if (borderless) Color.Transparent else cs.outline,
        focusedLabelColor = cs.primary,
        unfocusedLabelColor = cs.onSurfaceVariant,
        focusedPlaceholderColor = cs.onSurfaceVariant.copy(alpha = 0.78f),
        unfocusedPlaceholderColor = cs.onSurfaceVariant.copy(alpha = 0.78f),
        focusedLeadingIconColor = cs.onSurfaceVariant,
        unfocusedLeadingIconColor = cs.onSurfaceVariant,
        focusedTrailingIconColor = cs.onSurfaceVariant,
        unfocusedTrailingIconColor = cs.onSurfaceVariant
    )
}

fun isShortcutToggleActive(type: QuickActionType, status: DeviceStatusSnapshot): Boolean = when (type) {
    QuickActionType.WIFI -> status.isWifiEnabled || status.isWifiConnected
    QuickActionType.BLUETOOTH -> status.isBluetoothEnabled
    QuickActionType.AIRPLANE -> status.isAirplaneModeOn
    QuickActionType.DATA -> status.isMobileDataOn
    QuickActionType.FLASHLIGHT -> status.isFlashlightOn
    QuickActionType.SOUND -> status.soundMode != com.daylight.hub.data.SoundMode.RING
    QuickActionType.DISPLAY -> status.isAutoBrightness
    QuickActionType.BATTERY -> status.isCharging
    else -> false
}

// Full native or 3rd-party icon-pack icon with ZERO extra background box behind it!
@Composable
fun FullAppIcon(
    bitmap: ImageBitmap?,
    fallbackLabel: String,
    iconShape: AppIconShape,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val clipShape = shapeForAppIcon(iconShape)
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = fallbackLabel,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .then(if (iconShape == AppIconShape.ORIGINAL) Modifier else Modifier.clip(clipShape))
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(if (iconShape == AppIconShape.ORIGINAL) CircleShape else clipShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = fallbackLabel.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShortcutTile(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    layoutStyle: ShortcutLayoutStyle,
    showLabel: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSizeDp: Dp = 60.dp,
    appIconBitmap: ImageBitmap? = null,
    appIconShape: AppIconShape = AppIconShape.ORIGINAL,
    isEmptySlot: Boolean = false,
    enableClick: Boolean = true
) {
    val motion = LocalMotionConfig.current
    val haptics = rememberExpressiveHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
        label = "shortcutScale"
    )

    val animatedContainerColor by animateColorAsState(
        targetValue = containerColor,
        animationSpec = tween(durationMillis = 180),
        label = "shortcutBg"
    )
    val animatedContentColor by animateColorAsState(
        targetValue = contentColor,
        animationSpec = tween(durationMillis = 180),
        label = "shortcutFg"
    )

    val isCustomApp = appIconBitmap != null
    val animIconSize by androidx.compose.animation.core.animateDpAsState(
        targetValue = iconSizeDp,
        animationSpec = CrispMotion.slideDpSpec(motion.responsiveMotion),
        label = "shortcutIconSize"
    )

    androidx.compose.animation.AnimatedContent(
        targetState = layoutStyle == ShortcutLayoutStyle.PILL,
        transitionSpec = {
            androidx.compose.animation.fadeIn(tween(180)) togetherWith
                androidx.compose.animation.fadeOut(tween(130))
        },
        modifier = modifier,
        label = "shortcutLayoutSwitch"
    ) { isPill ->
        if (isPill) {
            val pillIconSize = animIconSize.coerceIn(22.dp, 38.dp)
            // Horizontal pill layout (compact side-by-side icon + label!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(CircleShape)
                    .background(animatedContainerColor)
                    .then(
                        if (enableClick) {
                            Modifier.combinedClickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = true, color = animatedContentColor.copy(alpha = 0.18f)),
                                onClick = {
                                    haptics.tick()
                                    onClick()
                                },
                                onLongClick = {
                                    haptics.longPress()
                                    onLongClick()
                                }
                            )
                        } else Modifier
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (showLabel) Arrangement.Start else Arrangement.Center
            ) {
                androidx.compose.animation.AnimatedContent(
                    targetState = isCustomApp to icon,
                    transitionSpec = {
                        androidx.compose.animation.fadeIn(tween(150)) togetherWith
                            androidx.compose.animation.fadeOut(tween(110))
                    },
                    label = "pillIconSwap"
                ) { (custom, vec) ->
                    if (custom) {
                        FullAppIcon(
                            bitmap = appIconBitmap,
                            fallbackLabel = label,
                            iconShape = appIconShape,
                            size = pillIconSize
                        )
                    } else {
                        Icon(
                            imageVector = vec,
                            contentDescription = label,
                            tint = animatedContentColor,
                            modifier = Modifier.size((pillIconSize.value * 0.68f).coerceIn(18f, 24f).dp)
                        )
                    }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = showLabel,
                    enter = androidx.compose.animation.fadeIn(tween(150)) + androidx.compose.animation.expandHorizontally(),
                    exit = androidx.compose.animation.fadeOut(tween(110)) + androidx.compose.animation.shrinkHorizontally()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = animatedContentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            val tileShape = when (layoutStyle) {
                ShortcutLayoutStyle.CIRCLE -> CircleShape
                ShortcutLayoutStyle.SQUIRCLE -> RoundedCornerShape(percent = 30)
                ShortcutLayoutStyle.MINIMAL -> RoundedCornerShape(16.dp)
                ShortcutLayoutStyle.PILL -> CircleShape
            }
            val effectiveIconTint = if (layoutStyle == ShortcutLayoutStyle.MINIMAL && !isEmptySlot) {
                MaterialTheme.colorScheme.onBackground
            } else {
                animatedContentColor
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(animIconSize)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .then(
                            when {
                                isCustomApp -> Modifier // Zero background box behind real app icons!
                                layoutStyle == ShortcutLayoutStyle.MINIMAL && !isEmptySlot -> Modifier
                                else -> Modifier
                                    .clip(tileShape)
                                    .background(animatedContainerColor)
                            }
                        )
                        .then(
                            if (enableClick) {
                                Modifier.combinedClickable(
                                    interactionSource = interactionSource,
                                    indication = if (isCustomApp || layoutStyle == ShortcutLayoutStyle.MINIMAL) null
                                    else ripple(bounded = true, color = animatedContentColor.copy(alpha = 0.2f)),
                                    onClick = {
                                        haptics.tick()
                                        onClick()
                                    },
                                    onLongClick = {
                                        haptics.longPress()
                                        onLongClick()
                                    }
                                )
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.animation.AnimatedContent(
                        targetState = isCustomApp to icon,
                        transitionSpec = {
                            androidx.compose.animation.fadeIn(tween(150)) togetherWith
                                androidx.compose.animation.fadeOut(tween(110))
                        },
                        label = "gridIconSwap"
                    ) { (custom, vec) ->
                        if (custom) {
                            FullAppIcon(
                                bitmap = appIconBitmap,
                                fallbackLabel = label,
                                iconShape = appIconShape,
                                size = animIconSize
                            )
                        } else {
                            Icon(
                                imageVector = vec,
                                contentDescription = label,
                                tint = effectiveIconTint,
                                modifier = Modifier.size(if (layoutStyle == ShortcutLayoutStyle.MINIMAL) 27.dp else 25.dp)
                            )
                        }
                    }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = showLabel,
                    enter = androidx.compose.animation.fadeIn(tween(150)) + androidx.compose.animation.expandVertically(),
                    exit = androidx.compose.animation.fadeOut(tween(110)) + androidx.compose.animation.shrinkVertically()
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(modifier = Modifier.height(6.dp))
                        val labelColor = if (isEmptySlot) {
                            MaterialTheme.colorScheme.onBackground.copy(alpha = if (LocalHasWallpaper.current) 0.82f else 0.62f)
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.5.sp,
                                shadow = wallpaperTextShadow(labelColor)
                            ),
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExpressivePillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
) {
    val motion = LocalMotionConfig.current
    val haptics = rememberExpressiveHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
        label = "pillBtnScale"
    )
    val bg by animateColorAsState(
        targetValue = if (enabled) containerColor else containerColor.copy(alpha = 0.45f),
        animationSpec = tween(140),
        label = "pillBtnBg"
    )
    val fg by animateColorAsState(
        targetValue = if (enabled) contentColor else contentColor.copy(alpha = 0.7f),
        animationSpec = tween(140),
        label = "pillBtnFg"
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = contentColor.copy(alpha = 0.2f)),
                onClick = {
                    haptics.confirm()
                    onClick()
                }
            ),
        shape = CircleShape,
        color = bg,
        contentColor = fg
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExpressiveSurfaceCard(
    modifier: Modifier = Modifier,
    containerColor: Color = LocalDaylightColors.current.cardElevatedBg,
    cornerRadius: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val motion = LocalMotionConfig.current
    val haptics = rememberExpressiveHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isInteractive = onClick != null || onLongClick != null

    val scale by animateFloatAsState(
        targetValue = if (isPressed && isInteractive) 0.975f else 1f,
        animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
        label = "cardScale"
    )

    val shape = RoundedCornerShape(cornerRadius)
    val clickMod = if (isInteractive) {
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            onClick = {
                if (onClick != null) {
                    haptics.tick()
                    onClick()
                }
            },
            onLongClick = onLongClick?.let { cb ->
                {
                    haptics.longPress()
                    cb()
                }
            }
        )
    } else Modifier

    val resolvedContentColor = MaterialTheme.colorScheme.contentColorFor(containerColor).let {
        if (it != Color.Unspecified) it
        else com.daylight.hub.ui.theme.adaptiveContentColor(containerColor)
    }

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .then(clickMod),
        shape = shape,
        color = containerColor,
        contentColor = resolvedContentColor
    ) {
        content()
    }
}

@Composable
fun ExpressiveCheckbox(
    checked: Boolean,
    tintColor: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = LocalMotionConfig.current
    val haptics = rememberExpressiveHaptics()

    val bgColor by animateColorAsState(
        targetValue = if (checked) tintColor else Color.Transparent,
        animationSpec = tween(140),
        label = "checkBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) tintColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
        animationSpec = tween(140),
        label = "checkBorder"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
        label = "checkMark"
    )
    val checkTint = MaterialTheme.colorScheme.contentColorFor(tintColor).let {
        if (it != Color.Unspecified) it
        else com.daylight.hub.ui.theme.adaptiveContentColor(tintColor)
    }

    Box(
        modifier = modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 20.dp),
                onClick = {
                    if (checked) haptics.tick() else haptics.confirm()
                    onToggle()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 2.dp.toPx()
            drawCircle(
                color = borderColor,
                radius = (size.minDimension - stroke) / 2f,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
            )
        }
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = if (checked) "Completed" else "Mark done",
            tint = checkTint,
            modifier = Modifier
                .size(15.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
    }
}

@Composable
fun <T> ExpressiveSegmentedControl(
    options: List<T>,
    selectedOption: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    val motion = LocalMotionConfig.current
    val haptics = rememberExpressiveHaptics()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val dirSign = if (androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl) -1f else 1f
    val selectedIndex = options.indexOf(selectedOption).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / options.size
        val segmentWidthPx = with(density) { segmentWidth.toPx() }
        val indicatorTx by animateFloatAsState(
            targetValue = segmentWidthPx * selectedIndex * dirSign,
            animationSpec = if (motion.responsiveMotion) {
                spring(dampingRatio = 0.9f, stiffness = 680f)
            } else {
                tween(durationMillis = 120, easing = FastOutSlowInEasing)
            },
            label = "segOffsetPx"
        )

        Box(
            modifier = Modifier
                .graphicsLayer { translationX = indicatorTx }
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            options.forEach { option ->
                val isSelected = option == selectedOption
                val segInteraction = remember { MutableInteractionSource() }
                val segPressed by segInteraction.collectIsPressedAsState()
                val segScale by animateFloatAsState(
                    targetValue = if (segPressed) 0.94f else 1f,
                    animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
                    label = "segScale"
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(140),
                    label = "segText"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = segScale
                            scaleY = segScale
                        }
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(
                            interactionSource = segInteraction,
                            indication = null,
                            onClick = {
                                if (!isSelected) {
                                    haptics.tick()
                                    onSelect(option)
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = labelFor(option),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private enum class FooterAction { SEARCH, ADD, DONE }

// Flat Material You Floating Pill Dock + Context-Aware Search / Plus / Done Button
@Composable
fun FloatingPillFooter(
    currentTab: AppTab,
    pagerPositionProvider: () -> Float,
    onSelectTab: (AppTab) -> Unit,
    onActionClick: () -> Unit,
    onScrubStart: (() -> Unit)? = null,
    onScrubPage: ((Float) -> Unit)? = null,
    useTranslucentBg: Boolean = false,
    isEditing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val motion = LocalMotionConfig.current
    val haptics = rememberExpressiveHaptics()
    val extra = LocalDaylightColors.current
    val dirSign = if (androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl) -1f else 1f
    val tabs = AppTab.entries
    var isDraggingPill by remember { mutableStateOf(false) }
    val dragPos = remember { mutableFloatStateOf(Float.NaN) }
    var hoveredDragIndex by remember { mutableStateOf(-1) }
    val displayTab = if (isDraggingPill && hoveredDragIndex in tabs.indices) tabs[hoveredDragIndex] else currentTab

    val capsuleBg = extra.navBarBg.copy(alpha = 1f)
    val activePillBg = extra.navIndicatorBg
    val activeContent = extra.navIconActive
    val inactiveContent = extra.navIconInactive

    val footerAction = when {
        isEditing -> FooterAction.DONE
        currentTab == AppTab.HOME || currentTab == AppTab.SETTINGS -> FooterAction.SEARCH
        else -> FooterAction.ADD
    }
    val targetActionBg = if (isEditing) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val targetActionFg = if (isEditing) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val actionBg by animateColorAsState(
        targetValue = targetActionBg,
        animationSpec = tween(durationMillis = 160),
        label = "footerActionBg"
    )
    val actionFg by animateColorAsState(
        targetValue = targetActionFg,
        animationSpec = tween(durationMillis = 160),
        label = "footerActionFg"
    )

    val donePopScale = remember { androidx.compose.animation.core.Animatable(1f) }
    val wasEditingRef = remember { androidx.compose.runtime.mutableStateOf(isEditing) }
    androidx.compose.runtime.LaunchedEffect(isEditing) {
        if (wasEditingRef.value != isEditing) {
            wasEditingRef.value = isEditing
            if (motion.responsiveMotion) {
                donePopScale.animateTo(
                    targetValue = 1.10f,
                    animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing)
                )
                donePopScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                        stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                    )
                )
            } else {
                donePopScale.snapTo(1f)
            }
        }
    }

    val latestPagerPos = rememberUpdatedState(pagerPositionProvider)
    val latestOnSelectTab = rememberUpdatedState(onSelectTab)
    val latestOnScrubStart = rememberUpdatedState(onScrubStart)
    val latestOnScrubPage = rememberUpdatedState(onScrubPage)
    val latestHaptics = rememberUpdatedState(haptics)
    val latestCurrentTab = rememberUpdatedState(currentTab)

    val pillScaleX by animateFloatAsState(
        targetValue = if (isDraggingPill) 1.05f else 1f,
        animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
        label = "footerPillScaleX"
    )
    val pillScaleY by animateFloatAsState(
        targetValue = if (isDraggingPill) 1.07f else 1f,
        animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
        label = "footerPillScaleY"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(capsuleBg)
                .padding(5.dp)
        ) {
            val tabWidthDp = maxWidth / tabs.size
            val tabWidthPx = with(androidx.compose.ui.platform.LocalDensity.current) {
                tabWidthDp.toPx()
            }
            val latestTabWidthPx = rememberUpdatedState(tabWidthPx)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(tabs.size, dirSign) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                val w = latestTabWidthPx.value.coerceAtLeast(1f)
                                val maxIdx = (tabs.size - 1).toFloat()
                                val currentPos = latestPagerPos.value().coerceIn(0f, maxIdx)
                                val pointerSlot = if (dirSign >= 0f) {
                                    (offset.x / w) - 0.5f
                                } else {
                                    ((tabs.size * w - offset.x) / w) - 0.5f
                                }
                                val startPos = if (abs(pointerSlot - currentPos) <= 0.65f) {
                                    currentPos
                                } else {
                                    pointerSlot.coerceIn(0f, maxIdx)
                                }
                                latestOnScrubStart.value?.invoke()
                                dragPos.floatValue = startPos
                                isDraggingPill = true
                                hoveredDragIndex = startPos.roundToInt().coerceIn(0, tabs.lastIndex)
                                latestOnScrubPage.value?.invoke(startPos)
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                if (dragPos.floatValue.isNaN()) return@detectHorizontalDragGestures
                                val w = latestTabWidthPx.value.coerceAtLeast(1f)
                                val maxIdx = (tabs.size - 1).toFloat()
                                val next = (dragPos.floatValue + (dragAmount / w) * dirSign).coerceIn(0f, maxIdx)
                                dragPos.floatValue = next
                                latestOnScrubPage.value?.invoke(next)
                                val nextIdx = next.roundToInt().coerceIn(0, tabs.lastIndex)
                                if (nextIdx != hoveredDragIndex) {
                                    hoveredDragIndex = nextIdx
                                    latestHaptics.value.tick()
                                }
                            },
                            onDragEnd = {
                                val raw = dragPos.floatValue
                                val landIdx = (if (!raw.isNaN()) raw.roundToInt() else latestCurrentTab.value.ordinal)
                                    .coerceIn(0, tabs.lastIndex)
                                isDraggingPill = false
                                hoveredDragIndex = -1
                                dragPos.floatValue = Float.NaN
                                latestHaptics.value.confirm()
                                latestOnSelectTab.value(tabs[landIdx])
                            },
                            onDragCancel = {
                                val raw = dragPos.floatValue
                                val landIdx = (if (!raw.isNaN()) raw.roundToInt() else latestCurrentTab.value.ordinal)
                                    .coerceIn(0, tabs.lastIndex)
                                isDraggingPill = false
                                hoveredDragIndex = -1
                                dragPos.floatValue = Float.NaN
                                latestOnSelectTab.value(tabs[landIdx])
                            }
                        )
                    }
            ) {
                // Directly tracks finger drag or HorizontalPager position via graphicsLayer (zero recomposition lag!)
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            val rawPos = if (!dragPos.floatValue.isNaN()) dragPos.floatValue else pagerPositionProvider()
                            translationX = rawPos.coerceIn(0f, (tabs.size - 1).toFloat()) * tabWidthPx * dirSign
                            scaleX = pillScaleX
                            scaleY = pillScaleY
                        }
                        .width(tabWidthDp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(27.dp))
                        .background(activePillBg)
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    tabs.forEach { tab ->
                        val isSelected = tab == displayTab
                        val tint by animateColorAsState(
                            targetValue = if (isSelected) activeContent else inactiveContent,
                            animationSpec = tween(durationMillis = if (isDraggingPill) 80 else 160),
                            label = "tabTint_${tab.name}"
                        )

                        val icon = when (tab) {
                            AppTab.HOME -> if (isSelected) Icons.Rounded.Home else Icons.Outlined.Home
                            AppTab.WIDGETS -> if (isSelected) Icons.Rounded.GridView else Icons.Outlined.GridView
                            AppTab.DISCOVER -> if (isSelected) Icons.Rounded.Explore else Icons.Outlined.Explore
                            AppTab.SETTINGS -> if (isSelected) Icons.Rounded.Settings else Icons.Outlined.Settings
                        }

                        val tabInteraction = remember { MutableInteractionSource() }
                        val tabPressed by tabInteraction.collectIsPressedAsState()
                        val tabScale by animateFloatAsState(
                            targetValue = if (tabPressed && !isDraggingPill) 0.90f else 1f,
                            animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
                            label = "tabScale_${tab.name}"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    scaleX = tabScale
                                    scaleY = tabScale
                                }
                                .clip(RoundedCornerShape(27.dp))
                                .clickable(
                                    interactionSource = tabInteraction,
                                    indication = null,
                                    onClick = {
                                        haptics.tick()
                                        onSelectTab(tab)
                                    }
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    fontSize = 10.5.sp
                                ),
                                color = tint,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Right floating context-aware action button
        val actionInteraction = remember { MutableInteractionSource() }
        val actionPressed by actionInteraction.collectIsPressedAsState()
        val actionScale by animateFloatAsState(
            targetValue = if (actionPressed) 0.92f else 1f,
            animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
            label = "actionScale"
        )
        Box(
            modifier = Modifier
                .size(64.dp)
                .graphicsLayer {
                    val s = actionScale * donePopScale.value
                    scaleX = s
                    scaleY = s
                }
                .clip(CircleShape)
                .background(actionBg)
                .clickable(
                    interactionSource = actionInteraction,
                    indication = ripple(bounded = true, color = actionFg.copy(alpha = 0.2f)),
                    onClick = {
                        haptics.confirm()
                        onActionClick()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.animation.AnimatedContent(
                targetState = footerAction,
                transitionSpec = {
                    if (motion.responsiveMotion) {
                        androidx.compose.animation.ContentTransform(
                            targetContentEnter = androidx.compose.animation.fadeIn(tween(140)) +
                                androidx.compose.animation.scaleIn(
                                    initialScale = 0.65f,
                                    animationSpec = spring(dampingRatio = 0.6f, stiffness = 560f)
                                ),
                            initialContentExit = androidx.compose.animation.fadeOut(tween(90)) +
                                androidx.compose.animation.scaleOut(targetScale = 0.65f)
                        )
                    } else {
                        androidx.compose.animation.ContentTransform(
                            targetContentEnter = androidx.compose.animation.fadeIn(tween(90)),
                            initialContentExit = androidx.compose.animation.fadeOut(tween(70))
                        )
                    }
                },
                label = "footerActionIcon"
            ) { action ->
                when (action) {
                    FooterAction.DONE -> Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Done",
                        tint = actionFg,
                        modifier = Modifier.size(27.dp)
                    )
                    FooterAction.SEARCH -> Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = actionFg,
                        modifier = Modifier.size(26.dp)
                    )
                    FooterAction.ADD -> Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add",
                        tint = actionFg,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

val LocalDialogBlurTracker = compositionLocalOf<((Int) -> Unit)?> { null }

private fun findDialogWindow(view: android.view.View): android.view.Window? =
    generateSequence(view.parent) { it.parent }
        .filterIsInstance<androidx.compose.ui.window.DialogWindowProvider>()
        .firstOrNull()
        ?.window

/**
 * Blurs everything behind every Compose Dialog / AlertDialog window on Android 12+
 * using FLAG_BLUR_BEHIND + blurBehindRadius, listens for live cross-window blur
 * changes (e.g. Battery Saver), and falls back to stronger dim + parent in-window
 * blur (via [LocalDialogBlurTracker]) when cross-window blurs are unavailable.
 */
@Composable
fun ClearDialogBlur(dimAmount: Float? = null, blurRadiusDp: Float = 16f) {
    val view = LocalView.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val tracker = LocalDialogBlurTracker.current

    androidx.compose.runtime.DisposableEffect(tracker) {
        tracker?.invoke(1)
        onDispose { tracker?.invoke(-1) }
    }

    var isCrossWindowBlurSupported by remember(context) {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching {
                    val wm = context.getSystemService(android.view.WindowManager::class.java)
                    wm?.isCrossWindowBlurEnabled == true
                }.getOrDefault(false)
            } else false
        )
    }

    androidx.compose.runtime.DisposableEffect(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val wm = context.getSystemService(android.view.WindowManager::class.java)
            val listener = java.util.function.Consumer<Boolean> { enabled ->
                isCrossWindowBlurSupported = enabled
            }
            if (wm != null) {
                runCatching { wm.addCrossWindowBlurEnabledListener(context.mainExecutor, listener) }
            }
            onDispose {
                if (wm != null) {
                    runCatching { wm.removeCrossWindowBlurEnabledListener(listener) }
                }
            }
        } else {
            onDispose {}
        }
    }

    val blurPx = with(density) { blurRadiusDp.dp.toPx().toInt() }.coerceIn(0, 120)
    val lastAppliedKey = remember { mutableStateOf<Triple<android.view.Window, Int, Float>?>(null) }

    fun applyNow(win: android.view.Window) {
        val wantBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isCrossWindowBlurSupported && blurPx > 0
        val targetRadius = if (wantBlur) blurPx else 0
        val targetDim = dimAmount ?: if (wantBlur) 0.34f else 0.52f
        runCatching {
            val lp = win.attributes
            val targetFlags = if (wantBlur) {
                lp.flags or android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            } else {
                lp.flags and android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
            }
            val needsUpdate = lp.flags != targetFlags ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && lp.blurBehindRadius != targetRadius)
            if (needsUpdate) {
                lp.flags = targetFlags
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    lp.blurBehindRadius = targetRadius
                }
                win.attributes = lp
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                win.setBackgroundBlurRadius(0)
            }
            if (lp.dimAmount != targetDim) {
                win.setDimAmount(targetDim)
            }
        }
    }

    androidx.compose.runtime.SideEffect {
        val win = findDialogWindow(view)
        if (win != null) {
            val wantBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isCrossWindowBlurSupported && blurPx > 0
            val targetRadius = if (wantBlur) blurPx else 0
            val targetDim = dimAmount ?: if (wantBlur) 0.34f else 0.52f
            val key = Triple(win, targetRadius, targetDim)
            if (lastAppliedKey.value != key) {
                applyNow(win)
                lastAppliedKey.value = key
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(view, dimAmount, blurPx, isCrossWindowBlurSupported) {
        findDialogWindow(view)?.let { win ->
            applyNow(win)
            val wantBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isCrossWindowBlurSupported && blurPx > 0
            val targetRadius = if (wantBlur) blurPx else 0
            val targetDim = dimAmount ?: if (wantBlur) 0.34f else 0.52f
            lastAppliedKey.value = Triple(win, targetRadius, targetDim)
        }
    }

    androidx.compose.runtime.DisposableEffect(view) {
        val win = findDialogWindow(view)
        onDispose {
            val target = win ?: findDialogWindow(view)
            if (target != null) {
                runCatching {
                    val lp = target.attributes
                    val clearedFlags = lp.flags and android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
                    if (lp.flags != clearedFlags || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && lp.blurBehindRadius != 0)) {
                        lp.flags = clearedFlags
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            lp.blurBehindRadius = 0
                        }
                        target.attributes = lp
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        target.setBackgroundBlurRadius(0)
                    }
                }
            }
        }
    }
}

