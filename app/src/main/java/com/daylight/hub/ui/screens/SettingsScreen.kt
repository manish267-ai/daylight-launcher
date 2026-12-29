package com.daylight.hub.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daylight.hub.data.DaylightState
import com.daylight.hub.data.SettingsCategory
import com.daylight.hub.data.WallpaperMode
import com.daylight.hub.ui.components.ExpressiveSurfaceCard
import com.daylight.hub.ui.theme.LocalDaylightColors

// Ultra-clean, spacious Material You Settings Category Hub (zero clutter!)
@Composable
fun SettingsScreen(
    state: DaylightState,
    onSetDefaultLauncher: () -> Unit,
    onOpenCategory: (SettingsCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalDaylightColors.current
    val cardBg = extra.cardElevatedBg.copy(alpha = 1f)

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
        Text(
            text = "Settings",
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 32.sp),
            color = MaterialTheme.colorScheme.onBackground,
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
        ExpressiveSurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = if (state.isDefaultLauncher) extra.actionMintBg else MaterialTheme.colorScheme.primaryContainer,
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
                        .background(
                            if (state.isDefaultLauncher) extra.actionMintIcon.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = null,
                        tint = if (state.isDefaultLauncher) extra.actionMintIcon else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.isDefaultLauncher) "Default Launcher" else "Set as Default Launcher",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (state.isDefaultLauncher) extra.actionMintIcon else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = if (state.isDefaultLauncher) "Daylight is active" else "Tap for one-tap switch",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        color = (if (state.isDefaultLauncher) extra.actionMintIcon else MaterialTheme.colorScheme.onPrimaryContainer).copy(alpha = 0.78f)
                    )
                }
                Icon(
                    imageVector = if (state.isDefaultLauncher) Icons.Rounded.Check else Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = if (state.isDefaultLauncher) extra.actionMintIcon else MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Grouped clean category hub card
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsCategoryCard(
                icon = Icons.Rounded.Palette,
                iconBg = extra.actionRoseBg,
                iconFg = extra.actionRoseIcon,
                title = SettingsCategory.APPEARANCE.title,
                summary = "${state.themePalette.displayName} • ${state.themeMode.displayName} • ${state.wallpaperMode.displayName}",
                cardBg = cardBg,
                onClick = { onOpenCategory(SettingsCategory.APPEARANCE) }
            )
            SettingsCategoryCard(
                icon = Icons.Rounded.Widgets,
                iconBg = extra.actionStoneBg,
                iconFg = extra.actionStoneIcon,
                title = SettingsCategory.HOME.title,
                summary = "${state.userName} • ${state.shortcutLayoutStyle.displayName} ${state.shortcutColumns}×${state.shortcutRows}",
                cardBg = cardBg,
                onClick = { onOpenCategory(SettingsCategory.HOME) }
            )
            SettingsCategoryCard(
                icon = Icons.Rounded.Category,
                iconBg = extra.actionMintBg,
                iconFg = extra.actionMintIcon,
                title = SettingsCategory.ICONS.title,
                summary = "$activePackName • ${state.appIconShape.displayName} • ${state.drawerIconSizeDp}dp",
                cardBg = cardBg,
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
                onClick = { onOpenCategory(SettingsCategory.DISCOVER) }
            )
            SettingsCategoryCard(
                icon = Icons.Rounded.Backup,
                iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                iconFg = MaterialTheme.colorScheme.onTertiaryContainer,
                title = SettingsCategory.BACKUP.title,
                summary = "Settings, ${state.customAppIcons.size} custom icons, ${state.widgets.size} widgets, ${state.discoverSites.size} sites",
                cardBg = cardBg,
                onClick = { onOpenCategory(SettingsCategory.BACKUP) }
            )
            SettingsCategoryCard(
                icon = Icons.Rounded.Tune,
                iconBg = MaterialTheme.colorScheme.surfaceContainerHighest,
                iconFg = MaterialTheme.colorScheme.onSurface,
                title = SettingsCategory.SYSTEM.title,
                summary = "Haptics, motion & restore defaults",
                cardBg = cardBg,
                onClick = { onOpenCategory(SettingsCategory.SYSTEM) }
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "Daylight v9.6",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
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
    onClick: () -> Unit
) {
    ExpressiveSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = cardBg,
        cornerRadius = 24.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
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
