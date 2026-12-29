package com.daylight.hub.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.daylight.hub.data.AppIconShape
import com.daylight.hub.data.AppShortcutItem
import com.daylight.hub.data.AppShortcutsResult
import com.daylight.hub.data.DaylightState
import com.daylight.hub.data.DeviceHelper
import com.daylight.hub.data.IconPackInfo
import com.daylight.hub.data.InstalledAppInfo
import com.daylight.hub.data.LauncherWidget
import com.daylight.hub.data.QuickActionSlot
import com.daylight.hub.data.QuickActionType
import com.daylight.hub.data.SettingsDestination
import com.daylight.hub.data.WidgetProviderItem
import com.daylight.hub.ui.components.DaylightSheetOverlay
import com.daylight.hub.ui.components.ExpressivePillButton
import com.daylight.hub.ui.components.ExpressiveSegmentedControl
import com.daylight.hub.ui.components.ExpressiveSurfaceCard
import com.daylight.hub.ui.components.FullAppIcon
import com.daylight.hub.ui.components.daylightTextFieldColors
import com.daylight.hub.ui.components.quickActionIcon
import com.daylight.hub.ui.components.rememberExpressiveHaptics
import com.daylight.hub.ui.components.rememberTopPullDismissModifier
import com.daylight.hub.ui.theme.LocalDaylightColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@Composable
fun NameSetupSheet(
    currentName: String,
    isFirstLaunch: Boolean,
    greetingPrefix: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var nameInput by remember(currentName) {
        mutableStateOf(if (isFirstLaunch) "" else currentName)
    }
    val previewName = nameInput.trim().ifEmpty { currentName.ifEmpty { "Friend" } }

    DaylightSheetOverlay(onDismissRequest = onDismiss) { sheet ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 22.dp)
        ) {
            Text(
                text = if (isFirstLaunch) "Welcome to Daylight" else "Set up your name",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "What should your Home screen call you?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            ExpressiveSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                cornerRadius = 22.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Text(
                        text = "PREVIEW",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                    )
                    Text(
                        text = "$greetingPrefix\n$previewName",
                        style = MaterialTheme.typography.headlineMedium.copy(lineHeight = 30.sp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = nameInput,
                onValueChange = { if (it.length <= 28) nameInput = it },
                label = { Text("Your name") },
                placeholder = { Text("e.g. Alex, Aarav, Maya") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = daylightTextFieldColors(borderless = false),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onSave(previewName) }),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Stored locally on this device only.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(onClick = sheet.dismiss, modifier = Modifier.weight(0.8f)) {
                    Text(
                        text = if (isFirstLaunch) "Skip" else "Cancel",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                ExpressivePillButton(
                    text = "Save name",
                    onClick = { onSave(previewName) },
                    modifier = Modifier.weight(1.2f)
                )
            }
        }
    }
}

@Composable
fun SettingsSearchSheet(
    onSelectDestination: (SettingsDestination) -> Unit,
    onDismiss: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var query by remember { mutableStateOf("") }
    val results = remember(query) {
        val all = SettingsDestination.entries
        if (query.isBlank()) all
        else all.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.subtitle.contains(query, ignoreCase = true) ||
                it.keywords.contains(query, ignoreCase = true)
        }
    }

    val listState = rememberLazyListState()
    DaylightSheetOverlay(
        onDismissRequest = onDismiss,
        maxHeightFraction = 0.80f,
        isContentAtTop = { results.isEmpty() || !listState.canScrollBackward }
    ) { sheet ->
        LaunchedEffect(Unit) {
            snapshotFlow { sheet.progress.value }.first { it >= 0.96f }
            delay(16)
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search settings...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                colors = daylightTextFieldColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    borderless = true
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                items(results, key = { it.name }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectDestination(item) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppContextMenuDialog(
    app: InstalledAppInfo,
    displayLabel: String,
    iconShape: AppIconShape,
    onEditIcon: () -> Unit,
    onShareApk: () -> Unit,
    onUninstall: () -> Unit,
    onPinToHome: () -> Unit,
    onAppInfo: () -> Unit,
    onHide: () -> Unit,
    onRenameRequest: () -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberExpressiveHaptics()
    var result by remember(app.packageName) { mutableStateOf(AppShortcutsResult()) }
    val enterProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        enterProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    LaunchedEffect(app.packageName) {
        result = withContext(Dispatchers.IO) {
            DeviceHelper.loadAppShortcuts(context, app.packageName)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shadowElevation = 10.dp,
                tonalElevation = 0.dp,
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val p = enterProgress.value.coerceIn(0f, 1f)
                        scaleX = 0.94f + 0.06f * p
                        scaleY = 0.94f + 0.06f * p
                        alpha = p
                    }
                    // Prevent empty taps inside the popup card from dismissing it
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    // Header row: editable app icon + title on left, tonal APK Share & Uninstall chips on right
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    haptics.tick()
                                    onEditIcon()
                                }
                        ) {
                            FullAppIcon(
                                bitmap = app.iconBitmap,
                                fallbackLabel = displayLabel,
                                iconShape = iconShape,
                                size = 46.dp
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Change icon",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayLabel,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Tap icon to edit",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable {
                                    haptics.tick()
                                    onShareApk()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            ApkBadgeIcon(tint = MaterialTheme.colorScheme.onSurface)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.errorContainer)
                                .clickable {
                                    haptics.tick()
                                    onUninstall()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Uninstall",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 4 rounded Material You tonal action pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ContextMenuActionTile(
                            icon = Icons.Outlined.GridView,
                            label = "Home",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.confirm()
                                onPinToHome()
                            }
                        )
                        ContextMenuActionTile(
                            icon = Icons.Outlined.Info,
                            label = "Info",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.tick()
                                onAppInfo()
                            }
                        )
                        ContextMenuActionTile(
                            icon = Icons.Outlined.VisibilityOff,
                            label = "Hide",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.tick()
                                onHide()
                            }
                        )
                        ContextMenuActionTile(
                            icon = Icons.Outlined.Edit,
                            label = "Rename",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.tick()
                                onRenameRequest()
                            }
                        )
                    }

                    // Rounded tonal shortcut cards (zero harsh separator lines)
                    if (result.shortcuts.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            result.shortcuts.forEach { shortcut ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .clickable {
                                            haptics.tick()
                                            onLaunchShortcut(shortcut)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (shortcut.iconBitmap != null) {
                                            Image(
                                                bitmap = shortcut.iconBitmap,
                                                contentDescription = shortcut.label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Apps,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = shortcut.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    } else if (!result.hasHostPermission) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .clickable {
                                    haptics.tick()
                                    onSetDefaultLauncher()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Set as default launcher to load app shortcuts",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextMenuActionTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(21.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ApkBadgeIcon(tint: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.width(18.dp).height(9.dp)) {
            val stroke = 1.5.dp.toPx()
            val w = size.width
            val h = size.height
            drawLine(
                color = tint,
                start = Offset(w * 0.28f, h * 0.42f),
                end = Offset(w * 0.14f, 0f),
                strokeWidth = stroke
            )
            drawLine(
                color = tint,
                start = Offset(w * 0.72f, h * 0.42f),
                end = Offset(w * 0.86f, 0f),
                strokeWidth = stroke
            )
            drawArc(
                color = tint,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.12f, h * 0.18f),
                size = androidx.compose.ui.geometry.Size(w * 0.76f, h * 1.4f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
            )
            drawCircle(color = tint, radius = 1.2.dp.toPx(), center = Offset(w * 0.36f, h * 0.68f))
            drawCircle(color = tint, radius = 1.2.dp.toPx(), center = Offset(w * 0.64f, h * 0.68f))
        }
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = Color.Transparent,
            border = androidx.compose.foundation.BorderStroke(1.2.dp, tint)
        ) {
            Text(
                text = "APK",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp
                ),
                color = tint,
                modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun FourDotsTrailingIcon(tint: Color) {
    Canvas(modifier = Modifier.size(14.dp)) {
        val r = 2.dp.toPx()
        val inset = 3.dp.toPx()
        val w = size.width
        val h = size.height
        drawCircle(color = tint, radius = r, center = Offset(inset, inset))
        drawCircle(color = tint, radius = r, center = Offset(w - inset, inset))
        drawCircle(color = tint, radius = r, center = Offset(inset, h - inset))
        drawCircle(color = tint, radius = r, center = Offset(w - inset, h - inset))
    }
}

@Composable
private fun ContextMenuIconBtn(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(23.dp)
        )
    }
}

@Composable
fun HiddenAppsSheet(
    hiddenApps: Set<String>,
    installedApps: List<InstalledAppInfo>,
    customLabels: Map<String, String>,
    iconShape: AppIconShape,
    onUnhide: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val hiddenList = remember(hiddenApps, installedApps) {
        installedApps.filter { hiddenApps.contains(it.packageName) }
    }

    val listState = rememberLazyListState()
    DaylightSheetOverlay(
        onDismissRequest = onDismiss,
        maxHeightFraction = 0.78f,
        isContentAtTop = { hiddenList.isEmpty() || !listState.canScrollBackward }
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp)
        ) {
            Text("Hidden Apps", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tap the eye icon to restore an app to Search / All Apps.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            if (hiddenList.isEmpty()) {
                Text(
                    text = "No apps are currently hidden.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(hiddenList, key = { it.packageName }) { app ->
                        val label = customLabels[app.packageName] ?: app.label
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FullAppIcon(bitmap = app.iconBitmap, fallbackLabel = label, iconShape = iconShape, size = 38.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            IconButton(onClick = { onUnhide(app.packageName) }) {
                                Icon(Icons.Rounded.Visibility, contentDescription = "Unhide", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WidgetPickerSheet(
    state: DaylightState,
    onAddSystemWidget: (WidgetProviderItem) -> Unit,
    onAddFocusWidget: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = rememberExpressiveHaptics()
    var query by remember { mutableStateOf("") }
    val expandedApps = remember { mutableStateMapOf<String, Boolean>() }
    val listState = rememberLazyListState()

    val filteredGroups = remember(state.widgetGroups, query) {
        if (query.isBlank()) state.widgetGroups
        else state.widgetGroups.mapNotNull { group ->
            val appMatches = group.appLabel.contains(query, ignoreCase = true)
            val matchingWidgets = if (appMatches) group.widgets
            else group.widgets.filter { it.label.contains(query, ignoreCase = true) }
            if (matchingWidgets.isEmpty()) null else group.copy(widgets = matchingWidgets)
        }
    }

    DaylightSheetOverlay(
        onDismissRequest = onDismiss,
        fillHeightFraction = 0.86f,
        isContentAtTop = {
            state.isLoadingWidgets || filteredGroups.isEmpty() || !listState.canScrollBackward
        }
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp)
        ) {
            Text("Add Widget", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search apps or widgets...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    { IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, contentDescription = "Clear") } }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = daylightTextFieldColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, borderless = true),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            ExpressiveSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                cornerRadius = 20.dp,
                onClick = onAddFocusWidget
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Widgets, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Discover Links Card", style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp), color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text("Shows your saved websites count", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f))
                    }
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (state.isLoadingWidgets) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(strokeWidth = 3.dp)
                }
            } else if (filteredGroups.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text("No matching widgets found", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    filteredGroups.forEach { group ->
                        val isExpanded = if (query.isNotBlank()) true else (expandedApps[group.appPackage] == true)
                        item(key = "hdr_${group.appPackage}", contentType = "widgetGroupHdr") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .clickable {
                                        haptics.tick()
                                        expandedApps[group.appPackage] = !isExpanded
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FullAppIcon(bitmap = group.appIconBitmap, fallbackLabel = group.appLabel, iconShape = state.appIconShape, size = 36.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(group.appLabel, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp), color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(if (group.widgets.size == 1) "1 widget" else "${group.widgets.size} widgets", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (isExpanded) {
                            items(
                                items = group.widgets,
                                key = { "w_${it.provider.flattenToShortString()}" },
                                contentType = { "widgetPreview" }
                            ) { widgetItem ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 4.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                        .clickable {
                                            haptics.confirm()
                                            onAddSystemWidget(widgetItem)
                                        }
                                        .padding(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(108.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val preview = widgetItem.previewBitmap
                                        if (preview != null) {
                                            Image(bitmap = preview, contentDescription = widgetItem.label, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().padding(8.dp))
                                        } else {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                FullAppIcon(bitmap = widgetItem.iconBitmap, fallbackLabel = widgetItem.label, iconShape = state.appIconShape, size = 48.dp)
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text("${widgetItem.spanX} × ${widgetItem.spanY}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(widgetItem.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${widgetItem.spanX} × ${widgetItem.spanY}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        ExpressivePillButton(
                                            text = "Add",
                                            onClick = { onAddSystemWidget(widgetItem) },
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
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

@Composable
fun IconPackPickerSheet(
    currentPackage: String?,
    packs: List<IconPackInfo>,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val listState = rememberLazyListState()
    DaylightSheetOverlay(
        onDismissRequest = onDismiss,
        maxHeightFraction = 0.78f,
        isContentAtTop = { packs.isEmpty() || !listState.canScrollBackward }
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp)
        ) {
            Text("Icon Pack", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            Text("Supports ADW, Nova, Lawnchair & Apex icon packs", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(14.dp))
            IconPackRow("System Default", "Native app icons", null, currentPackage.isNullOrBlank()) { onSelect(null) }
            Spacer(modifier = Modifier.height(8.dp))
            if (packs.isEmpty()) {
                Text(
                    text = "No 3rd-party icon packs detected on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp, horizontal = 4.dp)
                )
            } else {
                LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(packs, key = { it.packageName }) { pack ->
                        IconPackRow(pack.label, pack.packageName, pack.iconBitmap, currentPackage == pack.packageName) { onSelect(pack.packageName) }
                    }
                }
            }
        }
    }
}

@Composable
private fun IconPackRow(
    label: String,
    subtitle: String,
    iconBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FullAppIcon(bitmap = iconBitmap, fallbackLabel = label, iconShape = AppIconShape.ROUNDED, size = 40.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchAppDrawerSheet(
    state: DaylightState,
    progress: Animatable<Float, AnimationVector1D>,
    isOpen: Boolean,
    autoFocus: Boolean = false,
    onDragDelta: (deltaYPx: Float, sheetHeightPx: Float) -> Unit,
    onDragEnd: (velocityYPx: Float, sheetHeightPx: Float) -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onEditAppIcon: (InstalledAppInfo) -> Unit,
    onShareAppApk: (InstalledAppInfo, String) -> Unit,
    onPinAppToHome: (InstalledAppInfo, String) -> Unit,
    onHideApp: (InstalledAppInfo, String) -> Unit,
    onRenameApp: (String, String?) -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val extra = LocalDaylightColors.current
    val haptics = rememberExpressiveHaptics()
    val density = LocalDensity.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val gridState = rememberLazyGridState()
    var query by remember { mutableStateOf("") }
    var menuApp by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var renameTarget by remember { mutableStateOf<InstalledAppInfo?>(null) }

    val latestOnDragDelta by rememberUpdatedState(onDragDelta)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)

    // Pre-sort once whenever installed/hidden/renamed apps change so typing and dragging never re-sort
    val sortedBaseApps = remember(state.installedApps, state.hiddenApps, state.customAppLabels) {
        state.installedApps
            .filterNot { state.hiddenApps.contains(it.packageName) }
            .sortedBy { (state.customAppLabels[it.packageName] ?: it.label).lowercase() }
    }
    val visibleApps = remember(sortedBaseApps, state.customAppLabels, query) {
        if (query.isBlank()) sortedBaseApps
        else sortedBaseApps.filter { app ->
            val shown = state.customAppLabels[app.packageName] ?: app.label
            shown.contains(query, ignoreCase = true) || app.packageName.contains(query, ignoreCase = true)
        }
    }

    // Clear search & focus cleanly when drawer closes
    LaunchedEffect(isOpen) {
        if (!isOpen) {
            focusManager.clearFocus(force = true)
            keyboard?.hide()
            menuApp = null
            renameTarget = null
            if (query.isNotEmpty()) query = ""
        }
    }

    // Only focus + open keyboard AFTER the slide-up animation settles so IME never fights the transition!
    LaunchedEffect(isOpen, autoFocus) {
        if (isOpen && autoFocus) {
            snapshotFlow { progress.value }.first { it >= 0.98f }
            delay(16)
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
        }
    }

    BackHandler(enabled = isOpen && menuApp == null && renameTarget == null) {
        focusManager.clearFocus(force = true)
        keyboard?.hide()
        onDismiss()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val sheetHeightDp = (maxHeight * 0.85f).coerceAtLeast(360.dp)
        val sheetHeightPx = with(density) { sheetHeightDp.toPx() }.coerceAtLeast(1f)

        val topPullMod = rememberTopPullDismissModifier(
            isContentAtTop = {
                visibleApps.isEmpty() || !gridState.canScrollBackward
            },
            getProgress = { progress.value },
            onDragStart = {
                focusManager.clearFocus(force = true)
                keyboard?.hide()
            },
            onDragDelta = { dragAmount ->
                latestOnDragDelta(dragAmount, sheetHeightPx)
            },
            onDragEnd = { vy ->
                latestOnDragEnd(vy, sheetHeightPx)
            }
        )

        // GPU-faded scrim backdrop (zero recomposition per frame)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) * 0.44f }
                .background(Color.Black)
                .then(
                    if (isOpen) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            focusManager.clearFocus(force = true)
                            keyboard?.hide()
                            onDismiss()
                        }
                    } else Modifier
                )
        )

        // GPU-translated in-window App Drawer surface (zero Dialog window creation stutter!)
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 12.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(sheetHeightDp)
                .graphicsLayer {
                    val p = progress.value.coerceIn(0f, 1f)
                    translationY = (1f - p) * sheetHeightPx
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(topPullMod)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
            ) {
                // Dedicated top-edge drag handle & header pull region (normal grid scrolling never dismisses!)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(sheetHeightPx) {
                            val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                            detectVerticalDragGestures(
                                onDragStart = {
                                    tracker.resetTracking()
                                    focusManager.clearFocus(force = true)
                                    keyboard?.hide()
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    tracker.addPosition(change.uptimeMillis, change.position)
                                    latestOnDragDelta(dragAmount, sheetHeightPx)
                                },
                                onDragEnd = {
                                    latestOnDragEnd(tracker.calculateVelocity().y, sheetHeightPx)
                                },
                                onDragCancel = {
                                    latestOnDragEnd(0f, sheetHeightPx)
                                }
                            )
                        }
                        .padding(top = 10.dp, bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f))
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search Apps") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear")
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(26.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                keyboard?.hide()
                                focusManager.clearFocus()
                                if (visibleApps.size == 1) onLaunchApp(visibleApps.first())
                            }
                        ),
                        colors = daylightTextFieldColors(containerColor = extra.searchBarBg, borderless = true),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                }

                Text(
                    text = "Apps (${visibleApps.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 6.dp, top = 2.dp, bottom = 8.dp)
                )
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(4),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .imePadding()
                ) {
                    items(visibleApps, key = { it.packageName }, contentType = { "app" }) { app ->
                        val shownLabel = state.customAppLabels[app.packageName] ?: app.label
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .animateItem()
                                .clip(RoundedCornerShape(14.dp))
                                .combinedClickable(
                                    onClick = {
                                        haptics.tick()
                                        onLaunchApp(app)
                                    },
                                    onLongClick = {
                                        haptics.longPress()
                                        menuApp = app
                                    }
                                )
                                .padding(vertical = 6.dp, horizontal = 4.dp)
                        ) {
                            FullAppIcon(
                                bitmap = app.iconBitmap,
                                fallbackLabel = shownLabel,
                                iconShape = state.appIconShape,
                                size = state.drawerIconSizeDp.dp
                            )
                            if (state.showDrawerLabels) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = shownLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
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
    }

    val activeMenuApp = menuApp
    if (activeMenuApp != null) {
        val shownLabel = state.customAppLabels[activeMenuApp.packageName] ?: activeMenuApp.label
        AppContextMenuDialog(
            app = activeMenuApp,
            displayLabel = shownLabel,
            iconShape = state.appIconShape,
            onEditIcon = {
                menuApp = null
                onEditAppIcon(activeMenuApp)
            },
            onShareApk = {
                menuApp = null
                onShareAppApk(activeMenuApp, shownLabel)
            },
            onUninstall = {
                menuApp = null
                DeviceHelper.uninstallApp(context, activeMenuApp.packageName)
            },
            onPinToHome = {
                menuApp = null
                onPinAppToHome(activeMenuApp, shownLabel)
            },
            onAppInfo = {
                menuApp = null
                DeviceHelper.openAppInfo(context, activeMenuApp.packageName)
            },
            onHide = {
                menuApp = null
                onHideApp(activeMenuApp, shownLabel)
            },
            onRenameRequest = {
                renameTarget = activeMenuApp
                menuApp = null
            },
            onLaunchShortcut = { shortcut ->
                menuApp = null
                onDismiss()
                DeviceHelper.launchAppShortcut(context, shortcut)
            },
            onSetDefaultLauncher = {
                menuApp = null
                onSetDefaultLauncher()
            },
            onDismiss = { menuApp = null }
        )
    }

    val appToRename = renameTarget
    if (appToRename != null) {
        var nameInput by remember(appToRename.packageName) {
            mutableStateOf(state.customAppLabels[appToRename.packageName] ?: appToRename.label)
        }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text("Rename app") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 28) nameInput = it },
                    label = { Text("Display name") },
                    singleLine = true,
                    colors = daylightTextFieldColors(borderless = false),
                    shape = RoundedCornerShape(16.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = nameInput.trim()
                    onRenameApp(appToRename.packageName, if (trimmed == appToRename.label) null else trimmed)
                    renameTarget = null
                }) { Text("Save", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = {
                    onRenameApp(appToRename.packageName, null)
                    renameTarget = null
                }) { Text("Reset", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        )
    }
}

@Composable
fun ShortcutCustomizerSheet(
    slotIndex: Int,
    currentSlot: QuickActionSlot?,
    iconShape: AppIconShape,
    installedApps: List<InstalledAppInfo>,
    customLabels: Map<String, String>,
    onSelectType: (QuickActionType, String?, String?) -> Unit,
    onDismiss: () -> Unit
) {
    var category by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }

    val actionsList = QuickActionType.entries.filter {
        !it.isSystemToggle && it != QuickActionType.CUSTOM_APP && it != QuickActionType.EMPTY
    }
    val togglesList = QuickActionType.entries.filter { it.isSystemToggle }
    val filteredApps = remember(installedApps, customLabels, query) {
        if (query.isBlank()) installedApps
        else installedApps.filter { (customLabels[it.packageName] ?: it.label).contains(query, ignoreCase = true) }
    }

    DaylightSheetOverlay(onDismissRequest = onDismiss, fillHeightFraction = 0.80f) { _ ->
        Column(modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Shortcut ${slotIndex + 1}", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                if (currentSlot != null && !currentSlot.isEmpty) {
                    TextButton(onClick = { onSelectType(QuickActionType.EMPTY, null, null) }) { Text("Clear", color = MaterialTheme.colorScheme.primary) }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = category == 0,
                    onClick = { category = 0 },
                    label = { Text("Quick Actions") },
                    colors = FilterChipDefaults.filterChipColors(labelColor = MaterialTheme.colorScheme.onSurface, selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer),
                    shape = RoundedCornerShape(14.dp)
                )
                FilterChip(
                    selected = category == 1,
                    onClick = { category = 1 },
                    label = { Text("System Toggles") },
                    colors = FilterChipDefaults.filterChipColors(labelColor = MaterialTheme.colorScheme.onSurface, selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer),
                    shape = RoundedCornerShape(14.dp)
                )
                FilterChip(
                    selected = category == 2,
                    onClick = { category = 2 },
                    label = { Text("Apps (${installedApps.size})") },
                    colors = FilterChipDefaults.filterChipColors(labelColor = MaterialTheme.colorScheme.onSurface, selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer),
                    shape = RoundedCornerShape(14.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (category == 2) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filter apps...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    colors = daylightTextFieldColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, borderless = true),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(4), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f, fill = false)) {
                    items(filteredApps, key = { it.packageName }, contentType = { "pickerApp" }) { app ->
                        val shown = customLabels[app.packageName] ?: app.label
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { onSelectType(QuickActionType.CUSTOM_APP, shown, app.packageName) }.padding(vertical = 6.dp, horizontal = 4.dp)
                        ) {
                            FullAppIcon(bitmap = app.iconBitmap, fallbackLabel = shown, iconShape = iconShape, size = 48.dp)
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(shown, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                        }
                    }
                }
            } else {
                val itemsList = if (category == 0) actionsList else togglesList
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f, fill = false)) {
                    items(itemsList) { type ->
                        val selected = currentSlot?.type == type
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent).clickable { onSelectType(type, type.defaultLabel, null) }.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = quickActionIcon(type),
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = type.defaultLabel,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal),
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
