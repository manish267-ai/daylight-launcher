package com.daylight.hub.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import android.appwidget.AppWidgetManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AddToHomeScreen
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
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.daylight.hub.R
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
import com.daylight.hub.ui.components.ClearDialogBlur
import com.daylight.hub.ui.components.CrispMotion
import com.daylight.hub.ui.components.DaylightSheetOverlay
import com.daylight.hub.ui.components.ExpressivePillButton
import com.daylight.hub.ui.components.ExpressiveSegmentedControl
import com.daylight.hub.ui.components.ExpressiveSurfaceCard
import com.daylight.hub.ui.components.FullAppIcon
import com.daylight.hub.ui.components.LocalMotionConfig
import com.daylight.hub.ui.components.daylightTextFieldColors
import com.daylight.hub.ui.components.quickActionIcon
import com.daylight.hub.ui.components.rememberExpressiveHaptics
import com.daylight.hub.ui.components.rememberTopPullDismissModifier
import com.daylight.hub.ui.theme.LocalDaylightColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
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
            if (results.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No matching settings",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(results, key = { it.name }) { item ->
                        val idx = results.indexOf(item)
                        val rowShape = m3StackShape(isFirst = idx == 0, isLast = idx == results.lastIndex)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { onSelectDestination(item) }
                                .padding(horizontal = 16.dp, vertical = 13.dp),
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
}

private fun m3MenuRowShape(index: Int, count: Int) = when {
    count <= 1 -> RoundedCornerShape(20.dp)
    index == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    index == count - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
    else -> RoundedCornerShape(6.dp)
}

private fun m3MenuSegmentShape(index: Int, count: Int) = when {
    count <= 1 -> RoundedCornerShape(20.dp)
    index == 0 -> RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp)
    index == count - 1 -> RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp)
    else -> RoundedCornerShape(6.dp)
}

@Composable
fun AppContextMenuDialog(
    app: InstalledAppInfo,
    displayLabel: String,
    iconShape: AppIconShape,
    appWidgetManager: AppWidgetManager?,
    onEditIcon: () -> Unit,
    onShareApk: () -> Unit,
    onUninstall: () -> Unit,
    onAddIconWidget: () -> Unit,
    onAddShortcutWidget: (AppShortcutItem) -> Unit,
    onAddSystemWidget: (WidgetProviderItem) -> Unit,
    onAppInfo: () -> Unit,
    onHide: () -> Unit,
    onRenameRequest: () -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val motion = LocalMotionConfig.current
    val haptics = rememberExpressiveHaptics()
    var result by remember(app.packageName) { mutableStateOf(AppShortcutsResult()) }
    var shortcutsLoading by remember(app.packageName) { mutableStateOf(true) }
    var showWidgetOptions by remember(app.packageName) { mutableStateOf(false) }
    var appWidgets by remember(app.packageName, appWidgetManager) { mutableStateOf<List<WidgetProviderItem>>(emptyList()) }
    var widgetsLoading by remember(app.packageName, appWidgetManager) { mutableStateOf(false) }
    var widgetsLoaded by remember(app.packageName, appWidgetManager) { mutableStateOf(false) }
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

    val appVersion = remember(app.packageName) {
        runCatching {
            val pm = context.packageManager
            val info = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    app.packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(app.packageName, 0)
            }
            info.versionName?.takeIf { it.isNotBlank() }?.let { "v$it" } ?: "App"
        }.getOrDefault("App")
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

    LaunchedEffect(app.packageName) {
        shortcutsLoading = true
        result = withContext(Dispatchers.IO) {
            DeviceHelper.loadAppShortcuts(context, app.packageName)
        }
        shortcutsLoading = false
    }

    LaunchedEffect(showWidgetOptions, app.packageName, appWidgetManager) {
        if (showWidgetOptions && !widgetsLoaded) {
            if (appWidgetManager == null) {
                appWidgets = emptyList()
                widgetsLoaded = true
            } else {
                widgetsLoading = true
                appWidgets = withContext(Dispatchers.IO) {
                    DeviceHelper.loadWidgetItemsForApp(context, appWidgetManager, app.packageName)
                }
                widgetsLoading = false
                widgetsLoaded = true
            }
        }
    }

    Dialog(
        onDismissRequest = {
            if (showWidgetOptions) showWidgetOptions = false else animateDismiss()
        },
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
                shadowElevation = 10.dp,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(min = 248.dp, max = 280.dp)
                    .graphicsLayer {
                        val p = enterProgress.value.coerceIn(0f, 1.08f)
                        scaleX = 0.90f + 0.10f * p
                        scaleY = 0.90f + 0.10f * p
                        alpha = enterProgress.value.coerceIn(0f, 1f)
                    }
                    // Prevent empty taps inside the popup card from dismissing it
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                AnimatedContent(
                    targetState = showWidgetOptions,
                    transitionSpec = {
                        if (motion.responsiveMotion) {
                            (fadeIn(tween(150)) + scaleIn(initialScale = 0.96f, animationSpec = tween(170))) togetherWith
                                (fadeOut(tween(110)) + scaleOut(targetScale = 0.97f, animationSpec = tween(110)))
                        } else {
                            fadeIn(tween(80)) togetherWith fadeOut(tween(80))
                        }
                    },
                    label = "ctxMenuView"
                ) { inWidgetPicker ->
                    if (!inWidgetPicker) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            // Header: Icon (with corner pencil badge), Name + inline pencil (rename), Version, tonal Uninstall badge
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val iconBtnInteraction = remember { MutableInteractionSource() }
                                val iconBtnPressed by iconBtnInteraction.collectIsPressedAsState()
                                val iconBtnScale by animateFloatAsState(
                                    targetValue = if (iconBtnPressed) 0.92f else 1f,
                                    animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
                                    label = "ctxIconBtnScale"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .graphicsLayer {
                                            scaleX = iconBtnScale
                                            scaleY = iconBtnScale
                                        }
                                        .clickable(
                                            interactionSource = iconBtnInteraction,
                                            indication = null
                                        ) {
                                            haptics.tick()
                                            onEditIcon()
                                        }
                                ) {
                                    FullAppIcon(
                                        bitmap = app.iconBitmap,
                                        fallbackLabel = displayLabel,
                                        iconShape = iconShape,
                                        size = 48.dp,
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(19.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                            .border(
                                                width = 1.5.dp,
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                shape = CircleShape
                                            ),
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

                                Spacer(modifier = Modifier.width(11.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                haptics.tick()
                                                onRenameRequest()
                                            }
                                            .padding(vertical = 1.dp, horizontal = 2.dp)
                                    ) {
                                        Text(
                                            text = displayLabel,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Rename app",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = appVersion,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(start = 2.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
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
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            // Middle: Material You stacked rounded shortcut cards (no border, no dividers)
                            AnimatedContent(
                                targetState = when {
                                    shortcutsLoading -> 0
                                    result.shortcuts.isNotEmpty() -> 1
                                    !result.hasHostPermission -> 2
                                    else -> 3
                                },
                                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
                                label = "ctxShortcutsState"
                            ) { stateKey ->
                                when (stateKey) {
                                    0 -> {
                                        Surface(
                                            shape = m3MenuRowShape(0, 1),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            tonalElevation = 0.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 20.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp
                                                )
                                            }
                                        }
                                    }
                                    1 -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 216.dp)
                                                .verticalScroll(rememberScrollState()),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            result.shortcuts.forEachIndexed { idx, shortcut ->
                                                val rowShape = m3MenuRowShape(idx, result.shortcuts.size)
                                                ContextMenuCardRow(
                                                    shape = rowShape,
                                                    label = "ctxShortcutScale_$idx",
                                                    onClick = {
                                                        haptics.tick()
                                                        onLaunchShortcut(shortcut)
                                                    }
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(30.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (shortcut.iconBitmap != null) {
                                                            Image(
                                                                bitmap = shortcut.iconBitmap,
                                                                contentDescription = shortcut.label,
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier.size(30.dp)
                                                            )
                                                        } else {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Apps,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Text(
                                                        text = shortcut.label,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontSize = 13.5.sp,
                                                            fontWeight = FontWeight.Medium
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    2 -> {
                                        Surface(
                                            shape = m3MenuRowShape(0, 1),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            tonalElevation = 0.dp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(m3MenuRowShape(0, 1))
                                                .clickable {
                                                    haptics.tick()
                                                    onSetDefaultLauncher()
                                                }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 16.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "Set as default launcher for shortcuts",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                    else -> {
                                        Surface(
                                            shape = m3MenuRowShape(0, 1),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            tonalElevation = 0.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 22.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "No shortcuts",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Bottom connected Material You tonal icon button group (centered icons, no labels)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ContextMenuBottomButton(
                                    icon = Icons.Outlined.Info,
                                    label = "Info",
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    shape = m3MenuSegmentShape(0, 4),
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptics.tick()
                                        onAppInfo()
                                    }
                                )
                                ContextMenuBottomButton(
                                    icon = Icons.Outlined.VisibilityOff,
                                    label = "Hide",
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    shape = m3MenuSegmentShape(1, 4),
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptics.tick()
                                        onHide()
                                    }
                                )
                                val apkInteraction = remember { MutableInteractionSource() }
                                val apkPressed by apkInteraction.collectIsPressedAsState()
                                val apkScale by animateFloatAsState(
                                    targetValue = if (apkPressed) 0.94f else 1f,
                                    animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
                                    label = "ctxApkScale"
                                )
                                val apkShape = m3MenuSegmentShape(2, 4)
                                Surface(
                                    shape = apkShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .graphicsLayer {
                                            scaleX = apkScale
                                            scaleY = apkScale
                                        }
                                        .clip(apkShape)
                                        .clickable(
                                            interactionSource = apkInteraction,
                                            indication = ripple(bounded = true)
                                        ) {
                                            haptics.tick()
                                            onShareApk()
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        ApkBadgeIcon(tint = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                                ContextMenuBottomButton(
                                    icon = Icons.Outlined.GridView,
                                    label = "Add to Widgets",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    shape = m3MenuSegmentShape(3, 4),
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptics.tick()
                                        showWidgetOptions = true
                                    }
                                )
                            }
                        }
                    } else {
                        // In-place Material You picker: Icon, Shortcuts, and App Widgets
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainer)
                                        .clickable {
                                            haptics.tick()
                                            showWidgetOptions = false
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Add to Widgets",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = displayLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 328.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Section 1: App Icon
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "ICON",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.6.sp
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(start = 6.dp)
                                    )
                                    ContextMenuCardRow(
                                        shape = m3MenuRowShape(0, 1),
                                        label = "ctxAddIconWidget",
                                        onClick = {
                                            haptics.confirm()
                                            onAddIconWidget()
                                        }
                                    ) {
                                        FullAppIcon(
                                            bitmap = app.iconBitmap,
                                            fallbackLabel = displayLabel,
                                            iconShape = iconShape,
                                            size = 32.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "App icon",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Tap in edit mode to change shape",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Add icon",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                // Section 2: App Shortcuts
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "SHORTCUTS",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.6.sp
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(start = 6.dp)
                                    )
                                    AnimatedContent(
                                        targetState = when {
                                            shortcutsLoading -> 0
                                            result.shortcuts.isNotEmpty() -> 1
                                            !result.hasHostPermission -> 2
                                            else -> 3
                                        },
                                        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
                                        label = "ctxPickerShortcutsState"
                                    ) { stateKey ->
                                        when (stateKey) {
                                            0 -> {
                                                Surface(
                                                    shape = m3MenuRowShape(0, 1),
                                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                                    tonalElevation = 0.dp,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 12.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(18.dp),
                                                            strokeWidth = 2.dp
                                                        )
                                                    }
                                                }
                                            }
                                            1 -> {
                                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    result.shortcuts.forEachIndexed { idx, shortcut ->
                                                        ContextMenuCardRow(
                                                            shape = m3MenuRowShape(idx, result.shortcuts.size),
                                                            label = "ctxAddSc_$idx",
                                                            onClick = {
                                                                haptics.confirm()
                                                                onAddShortcutWidget(shortcut)
                                                            }
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(30.dp)
                                                                    .clip(CircleShape)
                                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                if (shortcut.iconBitmap != null) {
                                                                    Image(
                                                                        bitmap = shortcut.iconBitmap,
                                                                        contentDescription = shortcut.label,
                                                                        contentScale = ContentScale.Crop,
                                                                        modifier = Modifier.size(30.dp)
                                                                    )
                                                                } else {
                                                                    Icon(
                                                                        imageVector = Icons.Rounded.Apps,
                                                                        contentDescription = null,
                                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                        modifier = Modifier.size(16.dp)
                                                                    )
                                                                }
                                                            }
                                                            Spacer(modifier = Modifier.width(10.dp))
                                                            Text(
                                                                text = shortcut.label,
                                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                                    fontSize = 13.5.sp,
                                                                    fontWeight = FontWeight.Medium
                                                                ),
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            Icon(
                                                                imageVector = Icons.Rounded.Add,
                                                                contentDescription = "Add shortcut",
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            2 -> {
                                                Surface(
                                                    shape = m3MenuRowShape(0, 1),
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    tonalElevation = 0.dp,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(m3MenuRowShape(0, 1))
                                                        .clickable {
                                                            haptics.tick()
                                                            onSetDefaultLauncher()
                                                        }
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = "Set as default launcher for shortcuts",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            textAlign = TextAlign.Center
                                                        )
                                                    }
                                                }
                                            }
                                            else -> {
                                                Surface(
                                                    shape = m3MenuRowShape(0, 1),
                                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    tonalElevation = 0.dp,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 12.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = "No shortcuts available",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Section 3: App Widgets
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "WIDGETS",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.6.sp
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(start = 6.dp)
                                    )
                                    AnimatedContent(
                                        targetState = when {
                                            widgetsLoading || !widgetsLoaded -> 0
                                            appWidgets.isEmpty() -> 1
                                            else -> 2
                                        },
                                        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
                                        label = "ctxPickerWidgetsState"
                                    ) { stateKey ->
                                        when (stateKey) {
                                            0 -> {
                                                Surface(
                                                    shape = m3MenuRowShape(0, 1),
                                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                                    tonalElevation = 0.dp,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 14.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(18.dp),
                                                            strokeWidth = 2.dp
                                                        )
                                                    }
                                                }
                                            }
                                            1 -> {
                                                Surface(
                                                    shape = m3MenuRowShape(0, 1),
                                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    tonalElevation = 0.dp,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 12.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = "No app widgets available",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                                        )
                                                    }
                                                }
                                            }
                                            else -> {
                                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    appWidgets.forEachIndexed { idx, item ->
                                                        ContextMenuCardRow(
                                                            shape = m3MenuRowShape(idx, appWidgets.size),
                                                            label = "ctxAddWidget_$idx",
                                                            onClick = {
                                                                haptics.confirm()
                                                                onAddSystemWidget(item)
                                                            }
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .width(52.dp)
                                                                    .height(38.dp)
                                                                    .clip(RoundedCornerShape(10.dp))
                                                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                when {
                                                                    item.previewBitmap != null -> {
                                                                        Image(
                                                                            bitmap = item.previewBitmap,
                                                                            contentDescription = item.label,
                                                                            contentScale = ContentScale.Fit,
                                                                            modifier = Modifier
                                                                                .fillMaxSize()
                                                                                .padding(2.dp)
                                                                        )
                                                                    }
                                                                    item.iconBitmap != null -> {
                                                                        Image(
                                                                            bitmap = item.iconBitmap,
                                                                            contentDescription = item.label,
                                                                            contentScale = ContentScale.Fit,
                                                                            modifier = Modifier.size(26.dp)
                                                                        )
                                                                    }
                                                                    else -> {
                                                                        Icon(
                                                                            imageVector = Icons.Outlined.Widgets,
                                                                            contentDescription = null,
                                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                            modifier = Modifier.size(18.dp)
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                            Spacer(modifier = Modifier.width(10.dp))
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = item.label,
                                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                                        fontSize = 13.sp,
                                                                        fontWeight = FontWeight.Medium
                                                                    ),
                                                                    color = MaterialTheme.colorScheme.onSurface,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Text(
                                                                    text = "${item.spanX} × ${item.spanY}",
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    maxLines = 1
                                                                )
                                                            }
                                                            Icon(
                                                                imageVector = Icons.Rounded.Add,
                                                                contentDescription = "Add widget",
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(18.dp)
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
        }
    }
}

@Composable
private fun ContextMenuCardRow(
    shape: androidx.compose.ui.graphics.Shape,
    label: String,
    onClick: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    val motion = LocalMotionConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
        label = label
    )
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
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
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
private fun ContextMenuBottomButton(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    shape: androidx.compose.ui.graphics.Shape,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val motion = LocalMotionConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
        label = "ctxBtnScale_$label"
    )
    Surface(
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = 0.dp,
        modifier = modifier
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(21.dp)
            )
        }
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
            AnimatedContent(
                targetState = hiddenList.isEmpty(),
                transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(110)) },
                label = "hiddenAppsEmptyOrList"
            ) { isEmpty ->
                if (isEmpty) {
                    Text(
                        text = "No apps are currently hidden.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        itemsIndexed(hiddenList, key = { _, it -> it.packageName }) { idx, app ->
                            val label = customLabels[app.packageName] ?: app.label
                            val rowShape = m3StackShape(isFirst = idx == 0, isLast = idx == hiddenList.lastIndex)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .clip(rowShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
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
}

private fun m3StackShape(isFirst: Boolean, isLast: Boolean) = RoundedCornerShape(
    topStart = if (isFirst) 24.dp else 6.dp,
    topEnd = if (isFirst) 24.dp else 6.dp,
    bottomStart = if (isLast) 24.dp else 6.dp,
    bottomEnd = if (isLast) 24.dp else 6.dp
)

@Composable
fun WidgetPickerSheet(
    state: DaylightState,
    onAddSystemWidget: (WidgetProviderItem) -> Unit,
    onAddFocusWidget: () -> Unit,
    onDismiss: () -> Unit
) {
    val motion = LocalMotionConfig.current
    val haptics = rememberExpressiveHaptics()
    var query by remember { mutableStateOf("") }
    val expandedApps = remember { mutableStateMapOf<String, Boolean>() }
    val collapsedDuringSearch = remember { mutableStateMapOf<String, Boolean>() }
    val listState = rememberLazyListState()

    LaunchedEffect(query) {
        collapsedDuringSearch.clear()
    }

    val appIconMap = remember(state.installedApps) {
        state.installedApps.associate { it.packageName to it.iconBitmap }
    }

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
            Text(
                text = "Add Widget",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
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
                colors = daylightTextFieldColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    borderless = true
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            AnimatedContent(
                targetState = when {
                    state.isLoadingWidgets -> 0
                    filteredGroups.isEmpty() -> 1
                    else -> 2
                },
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(110)) },
                label = "widgetPickerContent",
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
                                text = "No matching widgets found",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    else -> {
                        val isSearching = query.isNotBlank()
                        LazyColumn(
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            filteredGroups.forEachIndexed { groupIdx, group ->
                                val isExpanded = if (isSearching) {
                                    collapsedDuringSearch[group.appPackage] != true
                                } else {
                                    expandedApps[group.appPackage] == true
                                }
                                val isFirstGroup = groupIdx == 0
                                val isLastGroup = groupIdx == filteredGroups.lastIndex
                                item(key = "hdr_${group.appPackage}", contentType = "widgetGroupHdr") {
                                    val headerShape = m3StackShape(
                                        isFirst = isFirstGroup,
                                        isLast = !isExpanded && isLastGroup
                                    )
                                    val hdrInteraction = remember { MutableInteractionSource() }
                                    val hdrPressed by hdrInteraction.collectIsPressedAsState()
                                    val hdrScale by animateFloatAsState(
                                        targetValue = if (hdrPressed) 0.975f else 1f,
                                        animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
                                        label = "widgetGrpScale_${group.appPackage}"
                                    )
                                    val hdrContainer by animateColorAsState(
                                        targetValue = if (isExpanded) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        animationSpec = tween(180),
                                        label = "widgetGrpBg_${group.appPackage}"
                                    )
                                    val hdrContent by animateColorAsState(
                                        targetValue = if (isExpanded) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        animationSpec = tween(180),
                                        label = "widgetGrpFg_${group.appPackage}"
                                    )
                                    val hdrSubtitle by animateColorAsState(
                                        targetValue = if (isExpanded) {
                                            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        animationSpec = tween(180),
                                        label = "widgetGrpSub_${group.appPackage}"
                                    )
                                    val chevronRotation by animateFloatAsState(
                                        targetValue = if (isExpanded) 180f else 0f,
                                        animationSpec = if (motion.responsiveMotion) {
                                            spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
                                        } else {
                                            tween(140)
                                        },
                                        label = "widgetGrpChevron_${group.appPackage}"
                                    )
                                    Surface(
                                        shape = headerShape,
                                        color = hdrContainer.copy(alpha = 1f),
                                        contentColor = hdrContent,
                                        tonalElevation = 0.dp,
                                        modifier = Modifier
                                            .animateItem()
                                            .fillMaxWidth()
                                            .graphicsLayer {
                                                scaleX = hdrScale
                                                scaleY = hdrScale
                                            }
                                            .clip(headerShape)
                                            .clickable(
                                                interactionSource = hdrInteraction,
                                                indication = ripple(bounded = true)
                                            ) {
                                                haptics.tick()
                                                if (isSearching) {
                                                    collapsedDuringSearch[group.appPackage] = isExpanded
                                                } else {
                                                    expandedApps[group.appPackage] = !isExpanded
                                                }
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 13.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            FullAppIcon(
                                                bitmap = appIconMap[group.appPackage] ?: group.appIconBitmap,
                                                fallbackLabel = group.appLabel,
                                                iconShape = state.appIconShape,
                                                size = 40.dp
                                            )
                                            Spacer(modifier = Modifier.width(14.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = group.appLabel,
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        fontSize = 15.5.sp,
                                                        fontWeight = FontWeight.Medium
                                                    ),
                                                    color = hdrContent,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (group.widgets.size == 1) "1 widget" else "${group.widgets.size} widgets",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                                    color = hdrSubtitle
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Rounded.ExpandMore,
                                                contentDescription = null,
                                                tint = hdrSubtitle,
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .graphicsLayer { rotationZ = chevronRotation }
                                            )
                                        }
                                    }
                                }
                                if (isExpanded) {
                                    itemsIndexed(
                                        items = group.widgets,
                                        key = { _, it -> "w_${it.provider.flattenToShortString()}" },
                                        contentType = { _, _ -> "widgetPreview" }
                                    ) { wIdx, widgetItem ->
                                        val itemShape = m3StackShape(
                                            isFirst = false,
                                            isLast = isLastGroup && wIdx == group.widgets.lastIndex
                                        )
                                        val itemInteraction = remember { MutableInteractionSource() }
                                        val itemPressed by itemInteraction.collectIsPressedAsState()
                                        val itemScale by animateFloatAsState(
                                            targetValue = if (itemPressed) 0.98f else 1f,
                                            animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
                                            label = "widgetItemScale_$wIdx"
                                        )
                                        Surface(
                                            shape = itemShape,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 1f),
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            tonalElevation = 0.dp,
                                            modifier = Modifier
                                                .animateItem()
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
                                                    haptics.confirm()
                                                    onAddSystemWidget(widgetItem)
                                                }
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(108.dp)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(MaterialTheme.colorScheme.surfaceContainerLow),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    val preview = widgetItem.previewBitmap
                                                    if (preview != null) {
                                                        Image(
                                                            bitmap = preview,
                                                            contentDescription = widgetItem.label,
                                                            contentScale = ContentScale.Fit,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(8.dp)
                                                        )
                                                    } else {
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            FullAppIcon(
                                                                bitmap = appIconMap[widgetItem.appPackage] ?: widgetItem.iconBitmap,
                                                                fallbackLabel = widgetItem.label,
                                                                iconShape = state.appIconShape,
                                                                size = 48.dp
                                                            )
                                                            Spacer(modifier = Modifier.height(6.dp))
                                                            Text(
                                                                text = "${widgetItem.spanX} × ${widgetItem.spanY}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(10.dp))
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 4.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = widgetItem.label,
                                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                                fontWeight = FontWeight.SemiBold
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "${widgetItem.spanX} × ${widgetItem.spanY}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    ExpressivePillButton(
                                                        text = "Add",
                                                        onClick = {
                                                            haptics.confirm()
                                                            onAddSystemWidget(widgetItem)
                                                        },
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
    val haptics = rememberExpressiveHaptics()
    val listState = rememberLazyListState()
    val totalCount = 1 + packs.size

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
            Text(
                text = "Icon Pack",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Supports ADW, Nova, Lawnchair & Apex icon packs",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                contentPadding = PaddingValues(bottom = 4.dp)
            ) {
                item(key = "__SYSTEM_DEFAULT__") {
                    IconPackRow(
                        label = "System Default",
                        subtitle = "Native app icons",
                        iconBitmap = null,
                        selected = currentPackage.isNullOrBlank(),
                        shape = m3StackShape(isFirst = true, isLast = packs.isEmpty()),
                        onClick = {
                            if (!currentPackage.isNullOrBlank()) haptics.confirm() else haptics.tick()
                            onSelect(null)
                        }
                    )
                }
                itemsIndexed(packs, key = { _, pack -> pack.packageName }) { idx, pack ->
                    val isSelected = currentPackage == pack.packageName
                    IconPackRow(
                        label = pack.label,
                        subtitle = pack.packageName,
                        iconBitmap = pack.iconBitmap,
                        selected = isSelected,
                        shape = m3StackShape(isFirst = false, isLast = idx == totalCount - 2),
                        onClick = {
                            if (!isSelected) haptics.confirm() else haptics.tick()
                            onSelect(pack.packageName)
                        }
                    )
                }
            }
            if (packs.isEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No 3rd-party icon packs detected on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    )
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
    shape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit
) {
    val motion = LocalMotionConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
        label = "iconPackRowScale_$label"
    )
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val titleColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val subtitleColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = shape,
        color = containerColor.copy(alpha = 1f),
        contentColor = titleColor,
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
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FullAppIcon(bitmap = iconBitmap, fallbackLabel = label, iconShape = AppIconShape.ROUNDED, size = 40.dp)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Spacer(modifier = Modifier.width(10.dp))
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = titleColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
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
    appWidgetManager: AppWidgetManager? = null,
    onAddIconWidget: (InstalledAppInfo, String) -> Unit,
    onAddShortcutWidget: (InstalledAppInfo, AppShortcutItem) -> Unit,
    onAddSystemWidget: (WidgetProviderItem) -> Unit,
    onHideApp: (InstalledAppInfo, String) -> Unit,
    onRenameApp: (String, String?) -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val extra = LocalDaylightColors.current
    val motion = LocalMotionConfig.current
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

    // Clear search & focus cleanly when drawer closes (wait for slide-down so grid never flashes)
    LaunchedEffect(isOpen) {
        if (!isOpen) {
            focusManager.clearFocus(force = true)
            keyboard?.hide()
            menuApp = null
            renameTarget = null
            if (query.isNotEmpty()) {
                snapshotFlow { progress.value }.first { it <= 0.01f }
                query = ""
            }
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

                Spacer(modifier = Modifier.height(6.dp))
                if (visibleApps.isEmpty()) {
                    val isDarkDrawer = MaterialTheme.colorScheme.surfaceContainerLow.luminance() < 0.5f
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Top,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(start = 24.dp, end = 24.dp, top = 28.dp)
                    ) {
                        Image(
                            painter = painterResource(
                                id = if (isDarkDrawer) R.drawable.empty_search_lady_dark else R.drawable.empty_search_lady
                            ),
                            contentDescription = "Search on Play Store",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.width(232.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Search on Play Store",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Light,
                                letterSpacing = 0.2.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    haptics.tick()
                                    focusManager.clearFocus(force = true)
                                    keyboard?.hide()
                                    DeviceHelper.searchPlayStore(context, query)
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                } else {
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
                            val tileInteraction = remember { MutableInteractionSource() }
                            val tilePressed by tileInteraction.collectIsPressedAsState()
                            val tileScale by animateFloatAsState(
                                targetValue = if (tilePressed) 0.93f else 1f,
                                animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
                                label = "drawerTileScale_${app.packageName}"
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .animateItem()
                                    .graphicsLayer {
                                        scaleX = tileScale
                                        scaleY = tileScale
                                    }
                                    .clip(RoundedCornerShape(14.dp))
                                    .combinedClickable(
                                        interactionSource = tileInteraction,
                                        indication = ripple(bounded = true),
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
    }

    val activeMenuApp = menuApp
    if (activeMenuApp != null) {
        val shownLabel = state.customAppLabels[activeMenuApp.packageName] ?: activeMenuApp.label
        AppContextMenuDialog(
            app = activeMenuApp,
            displayLabel = shownLabel,
            iconShape = state.appIconShape,
            appWidgetManager = appWidgetManager,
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
            onAddIconWidget = {
                menuApp = null
                onAddIconWidget(activeMenuApp, shownLabel)
            },
            onAddShortcutWidget = { shortcut ->
                menuApp = null
                onAddShortcutWidget(activeMenuApp, shortcut)
            },
            onAddSystemWidget = { item ->
                menuApp = null
                onAddSystemWidget(item)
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
        fun saveRename() {
            val trimmed = nameInput.trim()
            onRenameApp(appToRename.packageName, if (trimmed == appToRename.label) null else trimmed)
            renameTarget = null
        }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text("Rename app") },
            text = {
                ClearDialogBlur()
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 28) nameInput = it },
                    label = { Text("Display name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { saveRename() }),
                    colors = daylightTextFieldColors(borderless = false),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = { saveRename() }) { Text("Save", color = MaterialTheme.colorScheme.primary) }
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

private fun m3ShortcutGroupShape(index: Int, count: Int) = when {
    count <= 1 -> RoundedCornerShape(24.dp)
    index == 0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    index == count - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    else -> RoundedCornerShape(6.dp)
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
    val motion = LocalMotionConfig.current
    val haptics = rememberExpressiveHaptics()
    var category by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()

    val actionsList = remember {
        QuickActionType.entries.filter {
            !it.isSystemToggle &&
                it != QuickActionType.CUSTOM_APP &&
                it != QuickActionType.EMPTY &&
                it != QuickActionType.REMINDERS
        }
    }
    val togglesList = remember { QuickActionType.entries.filter { it.isSystemToggle } }
    val filteredApps = remember(installedApps, customLabels, query) {
        if (query.isBlank()) installedApps
        else installedApps.filter { (customLabels[it.packageName] ?: it.label).contains(query, ignoreCase = true) }
    }

    DaylightSheetOverlay(
        onDismissRequest = onDismiss,
        fillHeightFraction = 0.80f,
        isContentAtTop = {
            if (category == 2) filteredApps.isEmpty() || !gridState.canScrollBackward
            else !listState.canScrollBackward
        }
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Shortcut ${slotIndex + 1}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (currentSlot != null && !currentSlot.isEmpty) {
                    TextButton(
                        onClick = {
                            haptics.tick()
                            onSelectType(QuickActionType.EMPTY, null, null)
                        }
                    ) {
                        Text("Clear", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val chipLabels = listOf("Quick Actions", "System Toggles", "Apps (${installedApps.size})")
                chipLabels.forEachIndexed { idx, chipLabel ->
                    FilterChip(
                        selected = category == idx,
                        onClick = {
                            haptics.tick()
                            category = idx
                        },
                        label = { Text(chipLabel) },
                        border = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            AnimatedContent(
                targetState = category,
                transitionSpec = {
                    if (motion.responsiveMotion) {
                        (fadeIn(tween(170)) + scaleIn(initialScale = 0.98f, animationSpec = tween(170))) togetherWith
                            fadeOut(tween(100))
                    } else {
                        fadeIn(tween(90)) togetherWith fadeOut(tween(90))
                    }
                },
                label = "scCustomizerTab",
                modifier = Modifier.weight(1f)
            ) { tab ->
                if (tab == 2) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Filter apps...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = if (query.isNotEmpty()) {
                                {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear")
                                    }
                                }
                            } else null,
                            singleLine = true,
                            colors = daylightTextFieldColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                borderless = true
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 1f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                        ) {
                            if (filteredApps.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 36.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No matching apps",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                LazyVerticalGrid(
                                    state = gridState,
                                    columns = GridCells.Fixed(4),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp)
                                ) {
                                    items(filteredApps, key = { it.packageName }, contentType = { "pickerApp" }) { app ->
                                        val shown = customLabels[app.packageName] ?: app.label
                                        val isSelected = currentSlot?.type == QuickActionType.CUSTOM_APP &&
                                            currentSlot.customPackage == app.packageName
                                        val appInteraction = remember { MutableInteractionSource() }
                                        val appPressed by appInteraction.collectIsPressedAsState()
                                        val appScale by animateFloatAsState(
                                            targetValue = if (appPressed) 0.92f else 1f,
                                            animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
                                            label = "scPickerAppScale_${app.packageName}"
                                        )
                                        val tileBg by animateColorAsState(
                                            targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                            animationSpec = tween(160),
                                            label = "scPickerAppBg_${app.packageName}"
                                        )
                                        val tileFg by animateColorAsState(
                                            targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                            animationSpec = tween(160),
                                            label = "scPickerAppFg_${app.packageName}"
                                        )
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .animateItem()
                                                .graphicsLayer {
                                                    scaleX = appScale
                                                    scaleY = appScale
                                                }
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(tileBg)
                                                .clickable(
                                                    interactionSource = appInteraction,
                                                    indication = ripple(bounded = true)
                                                ) {
                                                    if (!isSelected) haptics.confirm() else haptics.tick()
                                                    onSelectType(QuickActionType.CUSTOM_APP, shown, app.packageName)
                                                }
                                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                        ) {
                                            FullAppIcon(
                                                bitmap = app.iconBitmap,
                                                fallbackLabel = shown,
                                                iconShape = iconShape,
                                                size = 48.dp
                                            )
                                            Spacer(modifier = Modifier.height(5.dp))
                                            Text(
                                                text = shown,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                                ),
                                                color = tileFg,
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
                } else {
                    val itemsList = if (tab == 0) actionsList else togglesList
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        contentPadding = PaddingValues(bottom = 8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(itemsList, key = { _, type -> type.name }) { idx, type ->
                            val selected = currentSlot?.type == type
                            val rowShape = m3ShortcutGroupShape(idx, itemsList.size)
                            val rowInteraction = remember { MutableInteractionSource() }
                            val rowPressed by rowInteraction.collectIsPressedAsState()
                            val rowScale by animateFloatAsState(
                                targetValue = if (rowPressed) 0.975f else 1f,
                                animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
                                label = "scPickerScale_${type.name}"
                            )
                            val containerColor by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                animationSpec = tween(160),
                                label = "scPickerBg_${type.name}"
                            )
                            val contentColor by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                animationSpec = tween(160),
                                label = "scPickerFg_${type.name}"
                            )
                            val iconBg by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                animationSpec = tween(160),
                                label = "scPickerIconBg_${type.name}"
                            )
                            val iconFg by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                animationSpec = tween(160),
                                label = "scPickerIconFg_${type.name}"
                            )
                            Surface(
                                shape = rowShape,
                                color = containerColor.copy(alpha = 1f),
                                contentColor = contentColor,
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = rowScale
                                        scaleY = rowScale
                                    }
                                    .clip(rowShape)
                                    .clickable(
                                        interactionSource = rowInteraction,
                                        indication = ripple(bounded = true)
                                    ) {
                                        if (!selected) haptics.confirm() else haptics.tick()
                                        onSelectType(type, type.defaultLabel, null)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(iconBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = quickActionIcon(type),
                                            contentDescription = null,
                                            tint = iconFg,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Text(
                                        text = type.defaultLabel,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontSize = 15.5.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = contentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    AnimatedVisibility(
                                        visible = selected,
                                        enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.6f),
                                        exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.6f)
                                    ) {
                                        Row {
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected",
                                                tint = contentColor,
                                                modifier = Modifier.size(20.dp)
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
