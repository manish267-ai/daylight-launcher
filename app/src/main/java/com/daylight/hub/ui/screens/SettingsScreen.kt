package com.daylight.hub.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daylight.hub.data.DaylightState
import com.daylight.hub.data.SettingsCategory
import com.daylight.hub.ui.components.CrispMotion
import com.daylight.hub.ui.components.ExpressiveSurfaceCard
import com.daylight.hub.ui.components.LocalMotionConfig
import com.daylight.hub.ui.theme.LocalDaylightColors

private fun m3SettingsHubShape(index: Int, count: Int): Shape = when {
    count <= 1 -> RoundedCornerShape(24.dp)
    index == 0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    index == count - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    else -> RoundedCornerShape(6.dp)
}

// Ultra-clean, spacious Material You Settings Category Hub (zero clutter!)
@Composable
fun SettingsScreen(
    state: DaylightState,
    onSetDefaultLauncher: () -> Unit,
    onOpenCategory: (SettingsCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extra = LocalDaylightColors.current
    val cardBg = extra.cardElevatedBg.copy(alpha = 1f)

    val appVersionLabel = remember(context) {
        runCatching {
            val pm = context.packageManager
            val info = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    context.packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            "Daylight v${info.versionName ?: "9.6"}"
        }.getOrDefault("Daylight")
    }

    val activePackName = if (state.selectedIconPackPackage.isNullOrBlank()) {
        "System"
    } else {
        state.availableIconPacks.find { it.packageName == state.selectedIconPackPackage }?.label ?: "Custom"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 18.dp)
    ) {
        // Fixed title pinned cleanly in place while scrolling (no separator line)
        val settingsHeadingColor = MaterialTheme.colorScheme.onBackground
        Text(
            text = "Settings",
            style = MaterialTheme.typography.displayMedium.copy(
                fontSize = 32.sp,
                shadow = com.daylight.hub.ui.theme.wallpaperTextShadow(settingsHeadingColor, strong = true)
            ),
            color = settingsHeadingColor,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 16.dp)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(top = 4.dp, bottom = 24.dp)
        ) {

            // Compact Default Launcher Status Card
            val launcherCardBg by androidx.compose.animation.animateColorAsState(
                targetValue = if (state.isDefaultLauncher) extra.actionMintBg else MaterialTheme.colorScheme.primaryContainer,
                animationSpec = androidx.compose.animation.core.tween(220),
                label = "defaultLauncherBg"
            )
            val launcherContentColor by androidx.compose.animation.animateColorAsState(
                targetValue = if (state.isDefaultLauncher) extra.actionMintIcon else MaterialTheme.colorScheme.onPrimaryContainer,
                animationSpec = androidx.compose.animation.core.tween(220),
                label = "defaultLauncherFg"
            )
            ExpressiveSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = launcherCardBg,
                cornerRadius = 24.dp,
                onClick = onSetDefaultLauncher
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(launcherContentColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = null,
                            tint = launcherContentColor,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        androidx.compose.animation.AnimatedContent(
                            targetState = state.isDefaultLauncher,
                            label = "launcherTitle"
                        ) { isDef ->
                            Column {
                                Text(
                                    text = if (isDef) "Default Launcher" else "Set as Default Launcher",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = launcherContentColor
                                )
                                Text(
                                    text = if (isDef) "Daylight is active" else "Tap for one-tap switch",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    color = launcherContentColor.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                    androidx.compose.animation.AnimatedContent(
                        targetState = state.isDefaultLauncher,
                        label = "launcherTrail"
                    ) { isDef ->
                        Icon(
                            imageVector = if (isDef) Icons.Rounded.Check else Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = launcherContentColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Material You rounded stacked boxes for Settings categories
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                SettingsCategoryCard(
                    icon = Icons.Rounded.Palette,
                    iconBg = extra.actionRoseBg,
                    iconFg = extra.actionRoseIcon,
                    title = SettingsCategory.APPEARANCE.title,
                    summary = "${state.themePalette.displayName} • ${state.themeMode.displayName} • $activePackName",
                    cardBg = cardBg,
                    shape = m3SettingsHubShape(0, 6),
                    onClick = { onOpenCategory(SettingsCategory.APPEARANCE) }
                )
                SettingsCategoryCard(
                    icon = Icons.Rounded.Widgets,
                    iconBg = extra.actionStoneBg,
                    iconFg = extra.actionStoneIcon,
                    title = SettingsCategory.HOME.title,
                    summary = "${state.userName} • ${state.shortcutLayoutStyle.displayName} ${state.shortcutColumns}×${state.shortcutRows}",
                    cardBg = cardBg,
                    shape = m3SettingsHubShape(1, 6),
                    onClick = { onOpenCategory(SettingsCategory.HOME) }
                )
                SettingsCategoryCard(
                    icon = Icons.Rounded.Category,
                    iconBg = extra.actionMintBg,
                    iconFg = extra.actionMintIcon,
                    title = SettingsCategory.ICONS.title,
                    summary = "${state.appIconShape.displayName} • ${state.drawerIconSizeDp}dp • ${if (state.showDrawerLabels) "Labels on" else "Labels off"}",
                    cardBg = cardBg,
                    shape = m3SettingsHubShape(2, 6),
                    onClick = { onOpenCategory(SettingsCategory.ICONS) }
                )
                SettingsCategoryCard(
                    icon = Icons.Rounded.Explore,
                    iconBg = MaterialTheme.colorScheme.secondaryContainer,
                    iconFg = MaterialTheme.colorScheme.onSecondaryContainer,
                    title = SettingsCategory.DISCOVER.title,
                    summary = if (state.discoverMatchHomeLayout) {
                        "${state.discoverSearchEngine.displayName} • ${state.discoverSites.size} sites • Matches Home"
                    } else {
                        "${state.discoverSearchEngine.displayName} • ${state.discoverLayoutStyle.displayName} • ${state.discoverColumns} cols"
                    },
                    cardBg = cardBg,
                    shape = m3SettingsHubShape(3, 6),
                    onClick = { onOpenCategory(SettingsCategory.DISCOVER) }
                )
                SettingsCategoryCard(
                    icon = Icons.Rounded.Backup,
                    iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                    iconFg = MaterialTheme.colorScheme.onTertiaryContainer,
                    title = SettingsCategory.BACKUP.title,
                    summary = "Settings, ${state.customAppIcons.size} custom icons, ${state.widgets.size} widgets, ${state.discoverSites.size} sites",
                    cardBg = cardBg,
                    shape = m3SettingsHubShape(4, 6),
                    onClick = { onOpenCategory(SettingsCategory.BACKUP) }
                )
                SettingsCategoryCard(
                    icon = Icons.Rounded.Tune,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHighest,
                    iconFg = MaterialTheme.colorScheme.onSurface,
                    title = SettingsCategory.SYSTEM.title,
                    summary = "Haptics, motion & restore defaults",
                    cardBg = cardBg,
                    shape = m3SettingsHubShape(5, 6),
                    onClick = { onOpenCategory(SettingsCategory.SYSTEM) }
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            val versionBase = MaterialTheme.colorScheme.onBackground
            val versionHasWall = com.daylight.hub.ui.theme.LocalHasWallpaper.current
            Text(
                text = appVersionLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    shadow = com.daylight.hub.ui.theme.wallpaperTextShadow(versionBase)
                ),
                color = versionBase.copy(alpha = if (versionHasWall) 0.80f else 0.5f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun SettingsCategoryCard(
    icon: ImageVector,
    iconBg: Color,
    iconFg: Color,
    title: String,
    summary: String,
    cardBg: Color,
    shape: Shape,
    onClick: () -> Unit
) {
    val motion = LocalMotionConfig.current
    val haptics = com.daylight.hub.ui.components.rememberExpressiveHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
        label = "settingsHubScale_$title"
    )

    Surface(
        shape = shape,
        color = cardBg.copy(alpha = 1f),
        contentColor = MaterialTheme.colorScheme.onSurface,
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
                indication = ripple(bounded = true),
                onClick = {
                    haptics.tick()
                    onClick()
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconFg,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.5.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}
