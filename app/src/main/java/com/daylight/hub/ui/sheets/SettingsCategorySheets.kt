package com.daylight.hub.ui.sheets

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.daylight.hub.data.AppIconShape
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
import com.daylight.hub.data.WallpaperMode
import com.daylight.hub.ui.components.DaylightSheetOverlay
import com.daylight.hub.ui.components.ExpressivePillButton
import com.daylight.hub.ui.components.ExpressiveSegmentedControl
import com.daylight.hub.ui.components.FullAppIcon
import com.daylight.hub.ui.components.daylightTextFieldColors
import com.daylight.hub.ui.components.rememberExpressiveHaptics
import com.daylight.hub.ui.components.shapeForAppIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SettingsCategorySheet(
    category: SettingsCategory,
    state: DaylightState,
    onEditName: () -> Unit,
    onGreetingStyleChange: (GreetingStyle) -> Unit,
    onPaletteChange: (ThemePalette) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onWallpaperModeChange: (WallpaperMode) -> Unit,
    onPickGalleryWallpaper: () -> Unit,
    onOpenSystemWallpaperPicker: () -> Unit,
    onWallpaperScrimChange: (Float) -> Unit,
    onOpenIconPackPicker: () -> Unit,
    onIconShapeChange: (AppIconShape) -> Unit,
    onDrawerIconSizeChange: (Int) -> Unit,
    onShowDrawerLabelsChange: (Boolean) -> Unit,
    onOpenHiddenApps: () -> Unit,
    onShortcutGridChange: (Int, Int) -> Unit,
    onShortcutLayoutChange: (ShortcutLayoutStyle) -> Unit,
    onShowShortcutLabelsChange: (Boolean) -> Unit,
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
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = rememberExpressiveHaptics()
    var showResetDialog by remember { mutableStateOf(false) }
    var showResetSitesDialog by remember { mutableStateOf(false) }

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
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(scrollState)
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp)
        ) {

            when (category) {
                SettingsCategory.APPEARANCE -> {
                    Text("Color Palette", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ThemePalette.entries.forEach { palette ->
                            val selected = palette == state.themePalette
                            val corner = if (selected) 16.dp else 26.dp
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    haptics.tick()
                                    onPaletteChange(palette)
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(corner))
                                        .then(
                                            if (palette == ThemePalette.DYNAMIC) {
                                                Modifier.background(Brush.linearGradient(listOf(Color(0xFF7B61FF), Color(0xFFE996A8), Color(0xFFF2CF7B))))
                                            } else Modifier.background(Color(palette.swatchHex))
                                        )
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(corner)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = if (palette == ThemePalette.DYNAMIC) Color.White else Color(0xFF1F1A14), modifier = Modifier.size(20.dp))
                                    } else if (palette == ThemePalette.DYNAMIC) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = when (palette) {
                                        ThemePalette.DYNAMIC -> "Dynamic"
                                        ThemePalette.WARM_CREAM -> "Cream"
                                        ThemePalette.SAGE -> "Sage"
                                        ThemePalette.ROSE -> "Rose"
                                        ThemePalette.SKY -> "Sky"
                                        ThemePalette.LAVENDER -> "Lavender"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (state.themePalette == ThemePalette.DYNAMIC && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Dynamic wallpaper colors require Android 12+", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    Text("Mode", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(8.dp))
                    ExpressiveSegmentedControl(options = ThemeMode.entries, selectedOption = state.themeMode, labelFor = { it.displayName }, onSelect = onThemeModeChange)

                    Spacer(modifier = Modifier.height(20.dp))
                    Text("Wallpaper", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(8.dp))
                    ExpressiveSegmentedControl(options = WallpaperMode.entries, selectedOption = state.wallpaperMode, labelFor = { it.displayName }, onSelect = onWallpaperModeChange)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExpressivePillButton(
                            text = "Pick photo",
                            leadingIcon = Icons.Rounded.Image,
                            onClick = onPickGalleryWallpaper,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        ExpressivePillButton(
                            text = "System",
                            leadingIcon = Icons.Rounded.Wallpaper,
                            onClick = {
                                onWallpaperModeChange(WallpaperMode.SYSTEM)
                                onOpenSystemWallpaperPicker()
                            },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (state.wallpaperMode != WallpaperMode.SOLID) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Dim overlay (${(state.wallpaperScrimAlpha * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(value = state.wallpaperScrimAlpha, onValueChange = onWallpaperScrimChange, valueRange = 0f..0.75f)
                    }
                }

                SettingsCategory.HOME -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable {
                                haptics.tick()
                                onEditName()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Your name on device", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface)
                            Text(state.userName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    Text("Greeting Style", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(8.dp))
                    ExpressiveSegmentedControl(options = GreetingStyle.entries, selectedOption = state.greetingStyle, labelFor = { it.displayName }, onSelect = onGreetingStyleChange)

                    Spacer(modifier = Modifier.height(18.dp))
                    Text("Shortcut Layout", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(8.dp))
                    ExpressiveSegmentedControl(options = ShortcutLayoutStyle.entries, selectedOption = state.shortcutLayoutStyle, labelFor = { it.displayName }, onSelect = onShortcutLayoutChange)

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Columns (${state.shortcutColumns})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(8.dp))
                    ExpressiveSegmentedControl(options = listOf(3, 4, 5), selectedOption = state.shortcutColumns, labelFor = { "$it cols" }, onSelect = { onShortcutGridChange(it, state.shortcutRows) })

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Rows (${state.shortcutRows})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(8.dp))
                    ExpressiveSegmentedControl(options = listOf(1, 2, 3, 4), selectedOption = state.shortcutRows, labelFor = { "$it" }, onSelect = { onShortcutGridChange(state.shortcutColumns, it) })

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Show labels on Home", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Switch(checked = state.showShortcutLabels, onCheckedChange = { haptics.tick(); onShowShortcutLabelsChange(it) })
                    }
                }

                SettingsCategory.DISCOVER -> {
                    Text("Search Engine", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Used when searching from Discover — opens in your current browser", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    ExpressiveSegmentedControl(
                        options = SearchEngine.entries,
                        selectedOption = state.discoverSearchEngine,
                        labelFor = { it.shortName },
                        onSelect = onDiscoverSearchEngineChange
                    )

                    Spacer(modifier = Modifier.height(18.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Match Home layout & size", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                            Text("Uses Home's columns, style, icon shape & labels", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = state.discoverMatchHomeLayout, onCheckedChange = { haptics.tick(); onDiscoverMatchHomeLayoutChange(it) })
                    }

                    if (!state.discoverMatchHomeLayout) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Layout Style", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(modifier = Modifier.height(8.dp))
                        ExpressiveSegmentedControl(
                            options = ShortcutLayoutStyle.entries,
                            selectedOption = state.discoverLayoutStyle,
                            labelFor = { it.displayName },
                            onSelect = onDiscoverLayoutChange
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Columns (${state.discoverColumns})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(modifier = Modifier.height(8.dp))
                        ExpressiveSegmentedControl(
                            options = listOf(3, 4, 5),
                            selectedOption = state.discoverColumns,
                            labelFor = { "$it cols" },
                            onSelect = onDiscoverColsChange
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Show website labels", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                            Switch(checked = state.showDiscoverLabels, onCheckedChange = { haptics.tick(); onShowDiscoverLabelsChange(it) })
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Show search bar", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Switch(checked = state.showDiscoverSearchBar, onCheckedChange = { haptics.tick(); onShowDiscoverSearchBarChange(it) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-sync site icons", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                            Text("Download & save icons for offline use", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = state.autoSyncFavicons, onCheckedChange = { haptics.tick(); onAutoSyncFaviconsChange(it) })
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Offline website icons",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (state.isSyncingFavicons) "Syncing from internet..."
                                else "${state.offlineFaviconCount} of ${state.discoverSites.size} saved offline",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (state.isSyncingFavicons) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                        } else {
                            ExpressivePillButton(
                                text = "Sync",
                                leadingIcon = Icons.Rounded.Sync,
                                onClick = onSyncDiscoverIconsNow,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExpressivePillButton(
                            text = "Add website",
                            leadingIcon = Icons.Rounded.Add,
                            onClick = onAddDiscoverWebsite,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        ExpressivePillButton(
                            text = "Reset sites",
                            leadingIcon = Icons.Rounded.Refresh,
                            onClick = { showResetSitesDialog = true },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                SettingsCategory.ICONS -> {
                    val activePackName = if (state.selectedIconPackPackage.isNullOrBlank()) "System Default"
                    else state.availableIconPacks.find { it.packageName == state.selectedIconPackPackage }?.label ?: "Custom"

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable {
                                haptics.tick()
                                onOpenIconPackPicker()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Category, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("3rd-party icon pack", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface)
                            Text("$activePackName • ${state.availableIconPacks.size} found", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    Text("Icon Shape", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AppIconShape.entries.forEach { shape ->
                            val selected = shape == state.appIconShape
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    haptics.tick()
                                    onIconShapeChange(shape)
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(shapeForAppIcon(shape))
                                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(shape.displayName, style = MaterialTheme.typography.labelSmall, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("All Apps icon size (${state.drawerIconSizeDp} dp)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Only inside Search / All Apps drawer", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        val previewApp = state.installedApps.firstOrNull()
                        FullAppIcon(bitmap = previewApp?.iconBitmap, fallbackLabel = previewApp?.label ?: "A", iconShape = state.appIconShape, size = state.drawerIconSizeDp.dp)
                    }
                    Slider(value = state.drawerIconSizeDp.toFloat(), onValueChange = { onDrawerIconSizeChange(it.toInt()) }, valueRange = 38f..72f, steps = 16)

                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Show labels in Search / All Apps", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Switch(checked = state.showDrawerLabels, onCheckedChange = { haptics.tick(); onShowDrawerLabelsChange(it) })
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable {
                                haptics.tick()
                                onOpenHiddenApps()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hidden apps", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface)
                            Text(if (state.hiddenApps.isEmpty()) "None hidden" else "${state.hiddenApps.size} hidden", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                SettingsCategory.SYSTEM -> {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Vibration, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Haptic feedback", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface)
                            Text("Subtle tick on taps", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.hapticsEnabled,
                            onCheckedChange = { onHapticsChange(it); if (it) haptics.confirm() },
                            colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary)
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Responsive press motion", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface)
                            Text("Fast GPU scale on buttons", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.responsiveMotion,
                            onCheckedChange = { haptics.tick(); onResponsiveMotionChange(it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f))
                            .clickable { showResetDialog = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Restore defaults", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Restore defaults?") },
            text = { Text("Resets shortcuts, widgets, hidden apps, custom names, custom icons, and Discover websites. Your name, wallpaper, icon pack, and theme stay saved.") },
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
            text = { Text("Replaces your Discover links with the default popular websites and re-syncs their icons.") },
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
    var selectedPack by remember(defaultPackPackage, availablePacks) {
        mutableStateOf(defaultPackPackage ?: availablePacks.firstOrNull()?.packageName)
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
                    FullAppIcon(bitmap = app.iconBitmap, fallbackLabel = displayLabel, iconShape = iconShape, size = 38.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Change Icon", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text(displayLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                TextButton(onClick = { onApplyCustomIcon(null, null) }) {
                    Text("Reset", color = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (availablePacks.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No 3rd-party icon packs found on this device. Install any ADW/Nova/Lawnchair icon pack to pick custom icons.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            onClick = { selectedPack = pack.packageName; query = "" },
                            label = { Text(pack.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search icon names (e.g. camera, mail)...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = if (query.isNotEmpty()) {
                        { IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, contentDescription = "Clear") } }
                    } else null,
                    singleLine = true,
                    colors = daylightTextFieldColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, borderless = true),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(strokeWidth = 3.dp)
                    }
                } else if (filteredNames.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("No matching icons found", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    val activePack = selectedPack ?: return@Column
                    val previewCache = remember(activePack) { android.util.LruCache<String, ImageBitmap>(180) }
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(4),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.fillMaxWidth().weight(1f)
                    ) {
                        items(filteredNames, key = { "$activePack|$it" }, contentType = { "iconItem" }) { name ->
                            val cacheKey = "$activePack|$name"
                            var previewBmp by remember(cacheKey) { mutableStateOf(previewCache.get(cacheKey)) }
                            LaunchedEffect(cacheKey) {
                                if (previewBmp == null) {
                                    val loaded = withContext(Dispatchers.IO) {
                                        IconPackManager.loadSingleDrawableBitmap(context, activePack, name, 96)?.asImageBitmap()
                                    }
                                    if (loaded != null) {
                                        previewCache.put(cacheKey, loaded)
                                        previewBmp = loaded
                                    }
                                }
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onApplyCustomIcon(activePack, name) }
                                    .padding(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(50.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val bmp = previewBmp
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = name,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(48.dp)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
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
