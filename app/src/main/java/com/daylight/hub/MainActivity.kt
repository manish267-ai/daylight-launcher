package com.daylight.hub

import kotlinx.coroutines.CoroutineStart
import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daylight.hub.data.AppTab
import com.daylight.hub.data.DeviceHelper
import com.daylight.hub.data.ThemeMode
import com.daylight.hub.data.WallpaperMode
import com.daylight.hub.data.WidgetProviderItem
import com.daylight.hub.data.WidgetSize
import com.daylight.hub.ui.DaylightViewModel
import com.daylight.hub.ui.components.FloatingPillFooter
import com.daylight.hub.ui.components.LongPressAppWidgetHost
import com.daylight.hub.ui.components.ProvideMotionConfig
import com.daylight.hub.ui.components.rememberExpressiveHaptics
import com.daylight.hub.ui.screens.DiscoverScreen
import com.daylight.hub.ui.screens.HomeScreen
import com.daylight.hub.ui.screens.SettingsScreen
import com.daylight.hub.ui.screens.WidgetsScreen
import com.daylight.hub.ui.sheets.AddEditWebsiteSheet
import com.daylight.hub.ui.sheets.DiscoverSearchSheet
import com.daylight.hub.ui.sheets.HiddenAppsSheet
import com.daylight.hub.ui.sheets.IconPackPickerSheet
import com.daylight.hub.ui.sheets.IconPickerSheet
import com.daylight.hub.ui.sheets.NameSetupSheet
import com.daylight.hub.ui.sheets.SearchAppDrawerSheet
import com.daylight.hub.ui.sheets.SettingsCategorySheet
import com.daylight.hub.ui.sheets.SettingsSearchSheet
import com.daylight.hub.ui.sheets.ShortcutCustomizerSheet
import com.daylight.hub.ui.sheets.WidgetPickerSheet
import com.daylight.hub.ui.theme.DaylightTheme
import com.daylight.hub.ui.theme.isColorDark
import com.daylight.hub.ui.theme.sampleBitmapAverageColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val vm: DaylightViewModel by viewModels()
    private lateinit var appWidgetManager: AppWidgetManager
    private lateinit var appWidgetHost: AppWidgetHost

    private var pendingWidgetId: Int = -1
    private var pendingWidgetItem: WidgetProviderItem? = null

    private lateinit var bindWidgetLauncher: ActivityResultLauncher<Intent>
    private lateinit var configureWidgetLauncher: ActivityResultLauncher<Intent>
    private lateinit var reconfigureWidgetLauncher: ActivityResultLauncher<Intent>
    private lateinit var pickWallpaperLauncher: ActivityResultLauncher<PickVisualMediaRequest>
    private lateinit var createBackupLauncher: ActivityResultLauncher<String>
    private lateinit var openBackupLauncher: ActivityResultLauncher<Array<String>>
    private lateinit var roleHomeLauncher: ActivityResultLauncher<Intent>
    private lateinit var systemStatusMonitor: com.daylight.hub.data.SystemStatusMonitor

    // Proper Home launcher behavior: return to Home after opening another app or locking/unlocking,
    // without resetting while the user is temporarily inside our own wallpaper/widget/role dialogs.
    private var suppressHomeResetOnce: Boolean = false
    private var shouldResetToHomeOnStart: Boolean = false

    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            vm.refreshInstalledApps(forceClearCache = true)
            vm.refreshIconPacks()
        }
    }

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                shouldResetToHomeOnStart = true
            }
        }
    }

    private val timeChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            vm.refreshGreetingTime()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        window.setSoftInputMode(
            android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN or
                android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        )

        appWidgetManager = AppWidgetManager.getInstance(this)
        appWidgetHost = LongPressAppWidgetHost(this, APPWIDGET_HOST_ID)
        systemStatusMonitor = com.daylight.hub.data.SystemStatusMonitor(this) { snapshot ->
            vm.updateDeviceStatus(snapshot)
        }

        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        registerReceiver(packageChangeReceiver, pkgFilter)
        androidx.core.content.ContextCompat.registerReceiver(
            this,
            screenOffReceiver,
            IntentFilter(Intent.ACTION_SCREEN_OFF),
            androidx.core.content.ContextCompat.RECEIVER_EXPORTED
        )
        val timeFilter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        androidx.core.content.ContextCompat.registerReceiver(
            this,
            timeChangeReceiver,
            timeFilter,
            androidx.core.content.ContextCompat.RECEIVER_EXPORTED
        )

        bindWidgetLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            val id = pendingWidgetId
            if (result.resultCode == Activity.RESULT_OK && id != -1) {
                continueConfigureOrFinalize(id)
            } else if (id != -1) {
                cleanupPendingWidget(id)
            }
        }

        configureWidgetLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            val returnedId = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1
            val id = if (returnedId != -1) returnedId else pendingWidgetId
            if (result.resultCode == Activity.RESULT_OK && id != -1) {
                finalizePendingWidget(id)
            } else if (id != -1) {
                cleanupPendingWidget(id)
            }
        }

        // Dedicated launcher for reconfiguring already-placed widgets so canceling never deletes them!
        reconfigureWidgetLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) {
            // Owning app updates its own RemoteViews directly when confirmed; nothing to delete on cancel.
        }

        pickWallpaperLauncher = registerForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri -> if (uri != null) vm.setCustomWallpaperFromUri(uri) }

        createBackupLauncher = registerForActivityResult(
            ActivityResultContracts.CreateDocument("application/json")
        ) { uri -> if (uri != null) vm.backupToUri(uri, appWidgetManager) }

        openBackupLauncher = registerForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri -> if (uri != null) vm.restoreFromUri(uri, appWidgetManager, appWidgetHost) }

        roleHomeLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { vm.refreshDeviceStatus() }

        setContent {
            DaylightApp(
                vm = vm,
                appWidgetHost = appWidgetHost,
                appWidgetManager = appWidgetManager,
                onRequestDefaultLauncher = { requestDefaultLauncherOneTap() },
                onBindSystemWidget = { item -> startBindWidget(item) },
                onConfigureSystemWidget = { appWidgetId, info -> reconfigureWidget(appWidgetId, info) },
                onDeleteWidgetId = { id -> if (id != -1) runCatching { appWidgetHost.deleteAppWidgetId(id) } },
                onPickGalleryWallpaper = {
                    suppressHomeResetOnce = true
                    pickWallpaperLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onBackupToFile = {
                    suppressHomeResetOnce = true
                    runCatching {
                        createBackupLauncher.launch(com.daylight.hub.data.BackupManager.defaultBackupFileName())
                    }.onFailure { suppressHomeResetOnce = false }
                },
                onRestoreFromFile = {
                    suppressHomeResetOnce = true
                    runCatching {
                        openBackupLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                    }.onFailure { suppressHomeResetOnce = false }
                },
                onSetSuppressHomeReset = { suppressHomeResetOnce = it }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Preserve the launcher's currently active page and state when Android sends
        // CATEGORY_HOME during Recent Apps opening/returning (gesture nav & OEM Quickstep).
    }

    override fun onStart() {
        super.onStart()
        runCatching { appWidgetHost.startListening() }
        systemStatusMonitor.start()
        vm.refreshGreetingTime()
        if (shouldResetToHomeOnStart) {
            shouldResetToHomeOnStart = false
            if (!suppressHomeResetOnce) {
                vm.returnToHome()
            }
        }
        suppressHomeResetOnce = false
    }

    override fun onResume() {
        super.onResume()
        vm.refreshDeviceStatus()
        vm.refreshGreetingTime()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            vm.refreshDeviceStatus()
            vm.refreshGreetingTime()
        }
    }

    override fun onStop() {
        super.onStop()
        systemStatusMonitor.stop()
        runCatching { appWidgetHost.stopListening() }
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { unregisterReceiver(packageChangeReceiver) }
        runCatching { unregisterReceiver(screenOffReceiver) }
        runCatching { unregisterReceiver(timeChangeReceiver) }
    }

    private fun requestDefaultLauncherOneTap() {
        val roleIntent = DeviceHelper.createDefaultLauncherRequestIntent(this)
        if (roleIntent != null) {
            suppressHomeResetOnce = true
            runCatching { roleHomeLauncher.launch(roleIntent) }
                .onFailure {
                    suppressHomeResetOnce = false
                    DeviceHelper.openHomeLauncherPickerFallback(this)
                }
        } else {
            DeviceHelper.openHomeLauncherPickerFallback(this)
        }
    }

    private fun startBindWidget(item: WidgetProviderItem) {
        if (pendingWidgetId != -1) {
            cleanupPendingWidget(pendingWidgetId)
        }
        val id = appWidgetHost.allocateAppWidgetId()
        pendingWidgetId = id
        pendingWidgetItem = item

        val options = Bundle().apply {
            val (cellWidthDp, cellHeightDp, gapDp) = DeviceHelper.widgetCellMetrics(resources.configuration.screenWidthDp)
            val cols = 4
            val sx = item.spanX.coerceIn(1, cols)
            val sy = item.spanY.coerceIn(1, 12)
            val widthDp = (cellWidthDp * sx + gapDp * (sx - 1) - 4).coerceAtLeast(36)
            val heightDp = (cellHeightDp * sy + gapDp * (sy - 1) - 4).coerceAtLeast(36)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
        }

        val allowed = runCatching { appWidgetManager.bindAppWidgetIdIfAllowed(id, item.provider, options) }
            .getOrDefault(false)
        if (allowed) {
            continueConfigureOrFinalize(id)
        } else {
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, item.provider)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_OPTIONS, options)
            }
            suppressHomeResetOnce = true
            runCatching { bindWidgetLauncher.launch(bindIntent) }
                .onFailure {
                    suppressHomeResetOnce = false
                    cleanupPendingWidget(id)
                }
        }
    }

    private fun reconfigureWidget(appWidgetId: Int, info: AppWidgetProviderInfo) {
        val cfgComponent = info.configure ?: return
        val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
            component = cfgComponent
            setPackage(info.provider.packageName)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        suppressHomeResetOnce = true
        runCatching { reconfigureWidgetLauncher.launch(cfgIntent) }
            .onFailure {
                suppressHomeResetOnce = false
                // Fallback without explicit package filter in case configure activity is in a helper package
                val fallback = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = cfgComponent
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                suppressHomeResetOnce = true
                runCatching { reconfigureWidgetLauncher.launch(fallback) }
                    .onFailure { suppressHomeResetOnce = false }
            }
    }

    private fun continueConfigureOrFinalize(id: Int) {
        val info = runCatching { appWidgetManager.getAppWidgetInfo(id) }.getOrNull()
        if (info?.configure != null) {
            val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = info.configure
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            }
            suppressHomeResetOnce = true
            runCatching { configureWidgetLauncher.launch(cfgIntent) }
                .onFailure {
                    suppressHomeResetOnce = false
                    finalizePendingWidget(id)
                }
        } else {
            finalizePendingWidget(id)
        }
    }

    private fun finalizePendingWidget(id: Int) {
        val item = pendingWidgetItem
        val info = runCatching { appWidgetManager.getAppWidgetInfo(id) }.getOrNull()
        val label = item?.label ?: info?.loadLabel(packageManager) ?: "Widget"
        val (spanX, spanY) = if (info != null) {
            DeviceHelper.defaultWidgetSpan(this, info, resources.configuration.screenWidthDp)
        } else {
            (item?.spanX ?: 2) to (item?.spanY ?: 2)
        }
        vm.addSystemWidget(id, label, spanX, spanY)
        pendingWidgetId = -1
        pendingWidgetItem = null
    }

    private fun cleanupPendingWidget(id: Int) {
        runCatching { appWidgetHost.deleteAppWidgetId(id) }
        pendingWidgetId = -1
        pendingWidgetItem = null
    }

    companion object {
        private const val APPWIDGET_HOST_ID = 1042
    }
}

@Composable
fun DaylightApp(
    vm: DaylightViewModel,
    appWidgetHost: AppWidgetHost?,
    appWidgetManager: AppWidgetManager?,
    onRequestDefaultLauncher: () -> Unit,
    onBindSystemWidget: (WidgetProviderItem) -> Unit,
    onConfigureSystemWidget: (appWidgetId: Int, info: AppWidgetProviderInfo) -> Unit,
    onDeleteWidgetId: (Int) -> Unit,
    onPickGalleryWallpaper: () -> Unit,
    onBackupToFile: () -> Unit,
    onRestoreFromFile: () -> Unit,
    onSetSuppressHomeReset: (Boolean) -> Unit
) {
    val state by vm.state.collectAsState()
    val homeResetToken by vm.homeResetToken.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current

    val tabs = AppTab.entries
    val pagerState = rememberPagerState(initialPage = state.currentTab.ordinal, pageCount = { tabs.size })

    // Smooth GPU-driven App Drawer progress (0f = closed, 1f = open)
    val drawerProgress = remember { Animatable(0f) }
    val defaultDrawerHeightPx = with(density) { (configuration.screenHeightDp.dp * 0.85f).toPx() }.coerceAtLeast(600f)
    var lastDrawerTargetOpen by remember { mutableStateOf(state.showSearchSheet) }
    var drawerSettleJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val isDrawerVisible by remember {
        derivedStateOf { state.showSearchSheet || drawerProgress.value > 0.002f }
    }

    val animateDrawerTo: (Boolean, Float, Float) -> Unit = { open, velocityYPx, heightPx ->
        lastDrawerTargetOpen = open
        if (open) {
            if (!state.showSearchSheet) vm.openSearchSheet(autoFocus = false)
        } else {
            focusManager.clearFocus(force = true)
            keyboard?.hide()
            if (state.showSearchSheet) vm.dismissSearchSheet()
        }
        val initialVel = (-velocityYPx / heightPx.coerceAtLeast(1f)).coerceIn(-8f, 8f)
        drawerSettleJob?.cancel()
        drawerSettleJob = scope.launch {
            drawerProgress.animateTo(
                targetValue = if (open) 1f else 0f,
                animationSpec = if (state.responsiveMotion) {
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = if (open) Spring.StiffnessMediumLow else Spring.StiffnessMedium
                    )
                } else {
                    androidx.compose.animation.core.tween(140)
                },
                initialVelocity = initialVel
            )
        }
    }

    LaunchedEffect(state.showSearchSheet) {
        if (state.showSearchSheet != lastDrawerTargetOpen) {
            lastDrawerTargetOpen = state.showSearchSheet
            drawerSettleJob?.cancel()
            drawerProgress.animateTo(
                targetValue = if (state.showSearchSheet) 1f else 0f,
                animationSpec = if (state.responsiveMotion) {
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = if (state.showSearchSheet) Spring.StiffnessMediumLow else Spring.StiffnessMedium
                    )
                } else {
                    androidx.compose.animation.core.tween(140)
                }
            )
        }
    }

    // Instantly return to Home screen when user opens another app, locks/unlocks, or presses Home
    LaunchedEffect(homeResetToken) {
        if (homeResetToken > 0) {
            focusManager.clearFocus(force = true)
            keyboard?.hide()
            lastDrawerTargetOpen = false
            drawerSettleJob?.cancel()
            drawerProgress.snapTo(0f)
            if (pagerState.currentPage != AppTab.HOME.ordinal) {
                pagerState.scrollToPage(AppTab.HOME.ordinal)
            }
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                focusManager.clearFocus(force = true)
                keyboard?.hide()
                if (state.isEditingShortcuts && page != AppTab.HOME.ordinal) vm.exitShortcutEditMode()
                if (state.isEditingWidgets && page != AppTab.WIDGETS.ordinal) vm.exitWidgetEditMode()
                vm.selectTab(tabs[page])
            }
    }

    val sysDark = isSystemInDarkTheme()
    LaunchedEffect(sysDark) { vm.onSystemDarkChanged(sysDark) }
    val isDark = when (state.themeMode) {
        ThemeMode.SYSTEM -> sysDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // Sample actual background color (custom image or system wallpaper) for adaptive text contrast
    var customWallpaperColor by remember { mutableStateOf<Color?>(null) }
    LaunchedEffect(state.customWallpaperBitmap) {
        val bmp = state.customWallpaperBitmap
        customWallpaperColor = if (bmp != null) {
            withContext(Dispatchers.Default) { sampleBitmapAverageColor(bmp) }
        } else null
    }
    var systemWallpaperColor by remember { mutableStateOf<Color?>(null) }
    var resumeTick by remember { mutableStateOf(0) }
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    var isActivityStarted by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))
    }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_START -> isActivityStarted = true
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    isActivityStarted = true
                    resumeTick++
                }
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> isActivityStarted = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(state.wallpaperMode, homeResetToken, resumeTick) {
        if (state.wallpaperMode == WallpaperMode.SYSTEM && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
            systemWallpaperColor = withContext(Dispatchers.Default) {
                runCatching {
                    val wm = android.app.WallpaperManager.getInstance(context)
                    val colors = wm.getWallpaperColors(android.app.WallpaperManager.FLAG_SYSTEM)
                    if (colors != null) {
                        val supportsDark = (colors.colorHints and android.app.WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
                        if (supportsDark) Color(0xFFECEEEF) else Color(colors.primaryColor.toArgb())
                    } else null
                }.getOrNull()
            }
        }
    }

    val wallpaperBaseColor = when (state.wallpaperMode) {
        WallpaperMode.CUSTOM -> customWallpaperColor
        WallpaperMode.SYSTEM -> systemWallpaperColor
        WallpaperMode.SOLID -> null
    }

    val activity = context as? ComponentActivity

    BackHandler {
        when {
            state.isEditingShortcuts -> vm.exitShortcutEditMode()
            state.isEditingWidgets -> vm.exitWidgetEditMode()
            pagerState.currentPage != AppTab.HOME.ordinal -> scope.launch { pagerState.animateScrollToPage(AppTab.HOME.ordinal) }
        }
    }

    val greetingPair = remember(state.greetingStyle, state.userName, state.currentHour) {
        vm.greetingHeadline(state.greetingStyle, state.userName, state.currentHour)
    }
    val isWallpaperMode = state.wallpaperMode != WallpaperMode.SOLID
    val activeTab = tabs[pagerState.currentPage]
    // Destination tab, so the footer does not flash through in-between pages
    val footerTab = tabs[pagerState.targetPage]

    DaylightTheme(
        palette = state.themePalette,
        themeMode = state.themeMode,
        wallpaperBaseColor = wallpaperBaseColor,
        wallpaperEffect = state.wallpaperEffect,
        wallpaperScrimAlpha = state.wallpaperScrimAlpha,
        hasWallpaper = isWallpaperMode
    ) {
        val density = LocalDensity.current
        var activeDialogCount by remember { androidx.compose.runtime.mutableIntStateOf(0) }
        val onDialogBlurDelta: (Int) -> Unit = remember {
            { delta -> activeDialogCount = (activeDialogCount + delta).coerceAtLeast(0) }
        }
        var isCrossWindowBlurSupported by remember(activity) {
            mutableStateOf(
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    runCatching { activity?.windowManager?.isCrossWindowBlurEnabled == true }.getOrDefault(false)
                } else false
            )
        }
        androidx.compose.runtime.DisposableEffect(activity) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && activity != null) {
                val wm = activity.windowManager
                val listener = java.util.function.Consumer<Boolean> { enabled ->
                    isCrossWindowBlurSupported = enabled
                }
                runCatching { wm.addCrossWindowBlurEnabledListener(activity.mainExecutor, listener) }
                onDispose {
                    runCatching { wm.removeCrossWindowBlurEnabledListener(listener) }
                    activity.window?.let { win ->
                        runCatching {
                            val lp = win.attributes
                            val flagCleared = lp.flags and android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
                            if (lp.flags != flagCleared || lp.blurBehindRadius != 0) {
                                lp.flags = flagCleared
                                lp.blurBehindRadius = 0
                                win.attributes = lp
                            }
                        }
                    }
                }
            } else {
                onDispose {}
            }
        }

        val isAnyModalSheetOpen = state.showNameSheet ||
            state.showSettingsSearchSheet ||
            state.showAddWebsiteSheet ||
            state.activeSettingsCategory != null ||
            state.showHiddenAppsSheet ||
            state.showWidgetPickerSheet ||
            state.showIconPackSheet ||
            state.editingWidget != null ||
            state.editingShortcutSlot != null ||
            state.iconPickerTargetApp != null
        val dialogFallbackBlurActive = activeDialogCount > 0 && !isCrossWindowBlurSupported
        val modalBackdropBlurDp by androidx.compose.animation.core.animateDpAsState(
            targetValue = if (isAnyModalSheetOpen || dialogFallbackBlurActive) 16.dp else 0.dp,
            animationSpec = androidx.compose.animation.core.tween(if (state.responsiveMotion) 180 else 90),
            label = "modalBackdropBlur"
        )
        val drawerBlurDp = (kotlin.math.round(drawerProgress.value * 16f * 2f) / 2f).dp
        val activeOverlayBlurDp = if (modalBackdropBlurDp >= drawerBlurDp) modalBackdropBlurDp else drawerBlurDp
        val userBlurAmountPx = with(density) { (state.wallpaperScrimAlpha * 28f).dp.toPx().toInt() }.coerceIn(0, 140)
        val overlaySystemBlurPx = with(density) { activeOverlayBlurDp.toPx().toInt() }.coerceIn(0, 140)
        LaunchedEffect(state.wallpaperMode, state.wallpaperEffect, userBlurAmountPx, overlaySystemBlurPx, isCrossWindowBlurSupported, isActivityStarted) {
            val win = activity?.window ?: return@LaunchedEffect
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                val userSystemBlur = if (state.wallpaperMode == com.daylight.hub.data.WallpaperMode.SYSTEM &&
                    state.wallpaperEffect == com.daylight.hub.data.WallpaperEffect.BLUR
                ) userBlurAmountPx else 0
                val sheetSystemBlur = if (state.wallpaperMode == com.daylight.hub.data.WallpaperMode.SYSTEM) {
                    overlaySystemBlurPx
                } else 0
                val targetRadius = if (isActivityStarted && isCrossWindowBlurSupported) {
                    maxOf(userSystemBlur, sheetSystemBlur).coerceIn(0, 140)
                } else 0
                val shouldBlurSystem = targetRadius > 0
                runCatching {
                    val lp = win.attributes
                    val targetFlags = if (shouldBlurSystem) {
                        lp.flags or android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                    } else {
                        lp.flags and android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
                    }
                    if (lp.flags != targetFlags || lp.blurBehindRadius != targetRadius) {
                        lp.flags = targetFlags
                        lp.blurBehindRadius = targetRadius
                        win.attributes = lp
                    }
                }
            }
        }

        // Pre-API-31 software blur cache for custom photo wallpapers (API 31+ uses GPU Modifier.blur)
        var legacyBlurredCustomBmp by remember(state.customWallpaperBitmap) {
            mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
        }
        val legacyBlurRadius = ((state.wallpaperScrimAlpha * 10f) + 0.5f).toInt().coerceIn(0, 10)
        LaunchedEffect(state.wallpaperMode, state.wallpaperEffect, state.customWallpaperBitmap, legacyBlurRadius) {
            val bmp = state.customWallpaperBitmap
            if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S &&
                state.wallpaperMode == com.daylight.hub.data.WallpaperMode.CUSTOM &&
                state.wallpaperEffect == com.daylight.hub.data.WallpaperEffect.BLUR &&
                bmp != null &&
                legacyBlurRadius > 0
            ) {
                legacyBlurredCustomBmp = withContext(Dispatchers.Default) {
                    DeviceHelper.blurBitmapFast(bmp, legacyBlurRadius)
                }
            } else {
                legacyBlurredCustomBmp = null
            }
        }

        val effectOverlayColor: Color = when (state.wallpaperEffect) {
            com.daylight.hub.data.WallpaperEffect.DARK -> Color.Black.copy(alpha = state.wallpaperScrimAlpha)
            com.daylight.hub.data.WallpaperEffect.LIGHT -> Color.White.copy(alpha = state.wallpaperScrimAlpha)
            com.daylight.hub.data.WallpaperEffect.AUTO -> {
                val darkBg = wallpaperBaseColor?.let { isColorDark(it) } ?: isDark
                (if (darkBg) Color.Black else Color.White).copy(alpha = state.wallpaperScrimAlpha)
            }
            com.daylight.hub.data.WallpaperEffect.BLUR -> {
                val useFrostedFallback = state.wallpaperMode == com.daylight.hub.data.WallpaperMode.SYSTEM &&
                    !isCrossWindowBlurSupported
                if (useFrostedFallback) {
                    (if (isDark) Color.Black else Color.White).copy(alpha = state.wallpaperScrimAlpha * 0.30f)
                } else {
                    Color.Transparent
                }
            }
        }

        val anySheetOpen = isDrawerVisible || isAnyModalSheetOpen
        val useLightStatusBarIcons = !isColorDark(MaterialTheme.colorScheme.onBackground)
        val useLightNavBarIcons = if (anySheetOpen) {
            isColorDark(MaterialTheme.colorScheme.surfaceContainerLow)
        } else {
            useLightStatusBarIcons
        }
        LaunchedEffect(useLightStatusBarIcons, useLightNavBarIcons) {
            activity?.enableEdgeToEdge(
                statusBarStyle = if (useLightStatusBarIcons) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                navigationBarStyle = if (useLightNavBarIcons) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            )
        }
        val scrubTargetState = remember { mutableStateOf<Float?>(null) }
        LaunchedEffect(pagerState) {
            snapshotFlow { scrubTargetState.value }
                .collectLatest { target ->
                    if (target != null) {
                        val clamped = target.coerceIn(0f, (tabs.size - 1).toFloat())
                        val nearest = kotlin.math.round(clamped).toInt().coerceIn(0, tabs.lastIndex)
                        val offsetFraction = (clamped - nearest).coerceIn(-0.5f, 0.5f)
                        runCatching { pagerState.scrollToPage(nearest, offsetFraction) }
                    }
                }
        }

        androidx.compose.runtime.CompositionLocalProvider(
            com.daylight.hub.ui.components.LocalDialogBlurTracker provides onDialogBlurDelta
        ) {
            ProvideMotionConfig(hapticsEnabled = state.hapticsEnabled, responsiveMotion = state.responsiveMotion) {
                Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                    val userCustomBlurDp = if (state.wallpaperEffect == com.daylight.hub.data.WallpaperEffect.BLUR) {
                        (state.wallpaperScrimAlpha * 28f).dp
                    } else 0.dp
                    val effectiveCustomBlurDp = maxOf(userCustomBlurDp, activeOverlayBlurDp)
                    val scaffoldBlurMod = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && activeOverlayBlurDp >= 0.5.dp) {
                        Modifier.blur(
                            radius = activeOverlayBlurDp,
                            edgeTreatment = androidx.compose.ui.draw.BlurredEdgeTreatment.Rectangle
                        )
                    } else Modifier

                    androidx.compose.animation.Crossfade(
                        targetState = state.wallpaperMode,
                        animationSpec = androidx.compose.animation.core.tween(if (state.responsiveMotion) 220 else 100),
                        modifier = Modifier.fillMaxSize().clipToBounds(),
                        label = "wallpaperModeFade"
                    ) { mode ->
                        when (mode) {
                            WallpaperMode.SOLID -> Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                            WallpaperMode.SYSTEM -> {
                                Box(modifier = Modifier.fillMaxSize().background(effectOverlayColor))
                            }
                            WallpaperMode.CUSTOM -> {
                                val bmp = state.customWallpaperBitmap
                                if (bmp != null) {
                                    val isBlurEffect = state.wallpaperEffect == com.daylight.hub.data.WallpaperEffect.BLUR
                                    val shownBmp = if (isBlurEffect && android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) {
                                        legacyBlurredCustomBmp ?: bmp
                                    } else {
                                        bmp
                                    }
                                    val imgBlurMod = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && effectiveCustomBlurDp >= 0.5.dp) {
                                        Modifier.blur(
                                            radius = effectiveCustomBlurDp,
                                            edgeTreatment = androidx.compose.ui.draw.BlurredEdgeTreatment.Rectangle
                                        )
                                    } else {
                                        Modifier
                                    }
                                    Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                                        Image(
                                            bitmap = shownBmp,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().then(imgBlurMod)
                                        )
                                        Box(modifier = Modifier.fillMaxSize().background(effectOverlayColor))
                                    }
                                } else {
                                    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                                }
                            }
                        }
                    }

                    Scaffold(
                        modifier = Modifier.fillMaxSize().clipToBounds().then(scaffoldBlurMod),
                        containerColor = Color.Transparent,
                        bottomBar = {
                            val isHomeEditing = footerTab == AppTab.HOME && state.isEditingShortcuts
                            FloatingPillFooter(
                                currentTab = footerTab,
                                pagerPositionProvider = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
                                onSelectTab = { tab ->
                                    scrubTargetState.value = null
                                    focusManager.clearFocus(force = true)
                                    keyboard?.hide()
                                    if (state.isEditingShortcuts) vm.exitShortcutEditMode()
                                    if (state.isEditingWidgets) vm.exitWidgetEditMode()
                                    scope.launch { pagerState.animateScrollToPage(tab.ordinal) }
                                },
                                onScrubStart = {
                                    focusManager.clearFocus(force = true)
                                    keyboard?.hide()
                                    if (state.isEditingShortcuts) vm.exitShortcutEditMode()
                                    if (state.isEditingWidgets) vm.exitWidgetEditMode()
                                },
                                onScrubPage = { fractionalPage ->
                                    scrubTargetState.value = fractionalPage
                                },
                                onActionClick = {
                                    focusManager.clearFocus(force = true)
                                    keyboard?.hide()
                                    if (isHomeEditing) {
                                        vm.exitShortcutEditMode()
                                        return@FloatingPillFooter
                                    }
                                    if (state.isEditingShortcuts) vm.exitShortcutEditMode()
                                    if (state.isEditingWidgets) vm.exitWidgetEditMode()
                                    when (footerTab) {
                                        AppTab.HOME -> vm.openSearchSheet(autoFocus = true)
                                        AppTab.WIDGETS -> if (appWidgetManager != null) vm.openWidgetPicker(appWidgetManager)
                                        AppTab.DISCOVER -> vm.openAddWebsiteSheet(null)
                                        AppTab.SETTINGS -> vm.openSettingsSearch()
                                    }
                                },
                                useTranslucentBg = isWallpaperMode,
                                isEditing = isHomeEditing
                            )
                        }
                    ) { innerPadding ->
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        userScrollEnabled = !state.isEditingShortcuts && !state.isEditingWidgets && !isDrawerVisible,
                        key = { it },
                        modifier = Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding())
                    ) { page ->
                        when (tabs[page]) {
                            AppTab.HOME -> HomeScreen(
                                state = state,
                                greetingPair = greetingPair,
                                onEditName = vm::openNameSheet,
                                onDrawerDragDelta = { deltaY ->
                                    drawerSettleJob?.cancel()
                                    val next = (drawerProgress.value - deltaY / defaultDrawerHeightPx).coerceIn(0f, 1f)
                                    scope.launch(start = CoroutineStart.UNDISPATCHED) { drawerProgress.snapTo(next) }
                                },
                                onDrawerDragEnd = { velocityY ->
                                    val shouldOpen = velocityY < -650f ||
                                        (velocityY <= 650f && drawerProgress.value >= 0.24f)
                                    animateDrawerTo(shouldOpen, velocityY, defaultDrawerHeightPx)
                                },
                                onShortcutClick = { slot ->
                                    DeviceHelper.launchShortcut(
                                        context = context,
                                        slot = slot,
                                        currentSoundMode = state.deviceStatus.soundMode,
                                        repo = vm.repository,
                                        onOpenDiscover = { scope.launch { pagerState.animateScrollToPage(AppTab.DISCOVER.ordinal) } },
                                        onOpenSearch = { vm.openSearchSheet(autoFocus = true) },
                                        onEditEmptySlot = { vm.openShortcutEditor(slot.slotIndex) },
                                        onFlashlightToggled = vm::setFlashlightState,
                                        onSoundModeChanged = vm::setSoundMode,
                                        onFeedback = {}
                                    )
                                },
                                onEnterEditMode = vm::enterShortcutEditMode,
                                onExitEditMode = vm::exitShortcutEditMode,
                                onEditSlot = vm::openShortcutEditor,
                                onRemoveSlot = vm::removeShortcut,
                                onSwapSlots = vm::swapShortcuts
                            )

                            AppTab.WIDGETS -> WidgetsScreen(
                                state = state,
                                appWidgetHost = appWidgetHost,
                                appWidgetManager = appWidgetManager,
                                onOpenWidgetPicker = { if (appWidgetManager != null) vm.openWidgetPicker(appWidgetManager) },
                                onEnterEditMode = vm::enterWidgetEditMode,
                                onExitEditMode = vm::exitWidgetEditMode,
                                onUpdateWidgetBounds = vm::updateWidgetBounds,
                                onCommitWidgetLayout = vm::commitWidgetLayout,
                                onConfigureSystemWidget = onConfigureSystemWidget,
                                onDeleteWidget = { widget ->
                                    val removed = vm.removeWidget(widget.id)
                                    if (removed != null && removed.appWidgetId != -1) onDeleteWidgetId(removed.appWidgetId)
                                },
                                onOpenDiscover = { scope.launch { pagerState.animateScrollToPage(AppTab.DISCOVER.ordinal) } },
                                onOpenApp = { pkg -> DeviceHelper.launchAppPackage(context, pkg) },
                                onCycleIconWidgetShape = vm::cycleIconWidgetShape
                            )

                            AppTab.DISCOVER -> DiscoverScreen(
                                state = state,
                                isPageActive = activeTab == AppTab.DISCOVER,
                                onOpenSite = { site ->
                                    DeviceHelper.openUrlInBrowser(context, site.url)
                                },
                                onDirectSearch = { q ->
                                    DeviceHelper.launchWebSearchWithEngine(context, q, state.discoverSearchEngine)
                                },
                                onEditWebsite = { vm.openAddWebsiteSheet(it) },
                                onRefreshSiteIcon = { site ->
                                    if (DeviceHelper.hasInternetConnection(context)) {
                                        vm.syncSingleFavicon(site.url, forceRefresh = true)
                                    }
                                },
                                onCopySiteUrl = { site ->
                                    DeviceHelper.copyToClipboard(context, site.title, site.url)
                                },
                                onMoveSite = vm::moveWebsite,
                                onDeleteSite = { site ->
                                    vm.deleteWebsite(site.id)
                                }
                            )

                            AppTab.SETTINGS -> SettingsScreen(
                                state = state,
                                onSetDefaultLauncher = onRequestDefaultLauncher,
                                onOpenCategory = vm::openSettingsCategory
                            )
                        }
                    }
                }
            }

            // Sheets
            val stackedDialogBlurMod = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && dialogFallbackBlurActive) {
                Modifier.blur(12.dp, edgeTreatment = androidx.compose.ui.draw.BlurredEdgeTreatment.Rectangle)
            } else Modifier

            val activeCategory = state.activeSettingsCategory
            if (activeCategory != null) {
                val settingsBehindBlur = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && state.showIconPackSheet) {
                    Modifier.blur(12.dp, edgeTreatment = androidx.compose.ui.draw.BlurredEdgeTreatment.Rectangle)
                } else stackedDialogBlurMod
                Box(modifier = Modifier.fillMaxSize().clipToBounds().then(settingsBehindBlur)) {
                    SettingsCategorySheet(
                        category = activeCategory,
                        state = state,
                        onEditName = { vm.dismissSettingsCategory(); vm.openNameSheet() },
                        onGreetingStyleChange = vm::setGreetingStyle,
                        onPaletteChange = vm::setThemePalette,
                        onThemeModeChange = vm::setThemeMode,
                        onMatchIconPackToThemeChange = vm::setMatchIconPackToTheme,
                        onWallpaperModeChange = vm::setWallpaperMode,
                        onPickGalleryWallpaper = onPickGalleryWallpaper,
                        onOpenSystemWallpaperPicker = {
                            onSetSuppressHomeReset(true)
                            if (!DeviceHelper.openSystemWallpaperPicker(context)) {
                                onSetSuppressHomeReset(false)
                            }
                        },
                        onWallpaperEffectChange = vm::setWallpaperEffect,
                        onWallpaperScrimChange = vm::setWallpaperScrim,
                        onOpenIconPackPicker = { vm.openIconPackSheet() },
                        onIconShapeChange = vm::setAppIconShape,
                        onDrawerIconSizeChange = vm::setDrawerIconSize,
                        onShowDrawerLabelsChange = vm::setShowDrawerLabels,
                        onOpenHiddenApps = { vm.dismissSettingsCategory(); vm.openHiddenAppsSheet() },
                        onShortcutGridChange = vm::setShortcutGrid,
                        onShortcutLayoutChange = vm::setShortcutLayoutStyle,
                        onShowShortcutLabelsChange = vm::setShowShortcutLabels,
                        onHomeIconSizeChange = vm::setHomeIconSize,
                        onDiscoverSearchEngineChange = vm::setDiscoverSearchEngine,
                        onDiscoverMatchHomeLayoutChange = vm::setDiscoverMatchHomeLayout,
                        onDiscoverColsChange = vm::setDiscoverColumns,
                        onDiscoverLayoutChange = vm::setDiscoverLayoutStyle,
                        onShowDiscoverLabelsChange = vm::setShowDiscoverLabels,
                        onShowDiscoverSearchBarChange = vm::setShowDiscoverSearchBar,
                        onShowDiscoverAddTileChange = vm::setShowDiscoverAddTile,
                        onAutoSyncFaviconsChange = vm::setAutoSyncFavicons,
                        onSyncDiscoverIconsNow = { vm.syncAllDiscoverIconsNow(forceRefresh = true) },
                        onAddDiscoverWebsite = { vm.dismissSettingsCategory(); vm.openAddWebsiteSheet(null) },
                        onResetDiscoverSites = vm::resetDiscoverSites,
                        onHapticsChange = vm::setHapticsEnabled,
                        onResponsiveMotionChange = vm::setResponsiveMotion,
                        onBackupToFile = onBackupToFile,
                        onRestoreFromFile = onRestoreFromFile,
                        onResetDefaults = { vm.resetDefaults(onDeleteWidgetId) },
                        onDismiss = vm::dismissSettingsCategory
                    )
                }
            }

            if (state.showNameSheet) {
                Box(modifier = Modifier.fillMaxSize().clipToBounds().then(stackedDialogBlurMod)) {
                    NameSetupSheet(
                        currentName = state.userName,
                        isFirstLaunch = !state.hasCompletedNameSetup,
                        greetingPrefix = greetingPair.first,
                        onSave = vm::saveUserName,
                        onDismiss = vm::dismissNameSheet
                    )
                }
            }

            if (isDrawerVisible) {
                val drawerBehindBlur = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && state.iconPickerTargetApp != null) {
                    Modifier.blur(12.dp, edgeTreatment = androidx.compose.ui.draw.BlurredEdgeTreatment.Rectangle)
                } else stackedDialogBlurMod
                Box(modifier = Modifier.fillMaxSize().clipToBounds().then(drawerBehindBlur)) {
                    SearchAppDrawerSheet(
                        state = state,
                        progress = drawerProgress,
                        isOpen = state.showSearchSheet,
                        autoFocus = state.autoFocusSearchSheet,
                        onDragDelta = { deltaY, heightPx ->
                            drawerSettleJob?.cancel()
                            val next = (drawerProgress.value - deltaY / heightPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                            scope.launch(start = CoroutineStart.UNDISPATCHED) { drawerProgress.snapTo(next) }
                        },
                        onDragEnd = { velocityY, heightPx ->
                            val shouldOpen = if (state.showSearchSheet) {
                                velocityY < 650f && (velocityY <= -650f || drawerProgress.value >= 0.76f)
                            } else {
                                velocityY < -650f || (velocityY <= 650f && drawerProgress.value >= 0.24f)
                            }
                            animateDrawerTo(shouldOpen, velocityY, heightPx)
                        },
                        onLaunchApp = { app ->
                            vm.dismissSearchSheet()
                            DeviceHelper.launchAppPackage(context, app.packageName)
                        },
                        onEditAppIcon = { app -> vm.openIconPickerForApp(app) },
                        onShareAppApk = { app, label ->
                            scope.launch {
                                DeviceHelper.shareAppApk(context, app.packageName, label)
                            }
                        },
                        appWidgetManager = appWidgetManager,
                        onAddIconWidget = { app, label ->
                            vm.addAppIconWidget(app.packageName, label)
                            vm.dismissSearchSheet()
                            scope.launch { pagerState.animateScrollToPage(AppTab.WIDGETS.ordinal) }
                        },
                        onAddShortcutWidget = { app, sc ->
                            vm.addAppShortcutWidget(app.packageName, sc.id, sc.label)
                            vm.dismissSearchSheet()
                            scope.launch { pagerState.animateScrollToPage(AppTab.WIDGETS.ordinal) }
                        },
                        onAddSystemWidget = { item ->
                            vm.dismissSearchSheet()
                            scope.launch { pagerState.animateScrollToPage(AppTab.WIDGETS.ordinal) }
                            onBindSystemWidget(item)
                        },
                        onHideApp = { app, label -> vm.hideApp(app.packageName, label) },
                        onRenameApp = { pkg, newName -> vm.renameApp(pkg, newName) },
                        onSetDefaultLauncher = onRequestDefaultLauncher,
                        onDismiss = vm::dismissSearchSheet
                    )
                }
            }

            if (state.showAddWebsiteSheet) {
                val editSite = state.editingWebsite
                Box(modifier = Modifier.fillMaxSize().clipToBounds().then(stackedDialogBlurMod)) {
                    AddEditWebsiteSheet(
                        existingSite = editSite,
                        existingFavicon = editSite?.host?.let { state.faviconMap[it] },
                        onSave = { title, normalizedUrl ->
                            vm.upsertWebsite(title, normalizedUrl, editSite?.id)
                        },
                        onDismiss = vm::dismissAddWebsiteSheet
                    )
                }
            }

            val iconTargetApp = state.iconPickerTargetApp
            if (iconTargetApp != null) {
                Box(modifier = Modifier.fillMaxSize().clipToBounds().then(stackedDialogBlurMod)) {
                    IconPickerSheet(
                        app = iconTargetApp,
                        displayLabel = state.customAppLabels[iconTargetApp.packageName] ?: iconTargetApp.label,
                        iconShape = state.appIconShape,
                        availablePacks = state.availableIconPacks,
                        defaultPackPackage = state.selectedIconPackPackage,
                        onApplyCustomIcon = { packPkg, drawableName ->
                            vm.setCustomAppIcon(iconTargetApp.packageName, packPkg, drawableName)
                        },
                        onDismiss = vm::dismissIconPicker
                    )
                }
            }

            if (state.showSettingsSearchSheet) {
                Box(modifier = Modifier.fillMaxSize().clipToBounds().then(stackedDialogBlurMod)) {
                    SettingsSearchSheet(
                        onSelectDestination = { dest ->
                            vm.dismissSettingsSearch()
                            vm.openSettingsCategory(dest.category)
                        },
                        onDismiss = vm::dismissSettingsSearch
                    )
                }
            }

            if (state.showHiddenAppsSheet) {
                Box(modifier = Modifier.fillMaxSize().clipToBounds().then(stackedDialogBlurMod)) {
                    HiddenAppsSheet(
                        hiddenApps = state.hiddenApps,
                        installedApps = state.installedApps,
                        customLabels = state.customAppLabels,
                        iconShape = state.appIconShape,
                        onUnhide = vm::unhideApp,
                        onDismiss = vm::dismissHiddenAppsSheet
                    )
                }
            }

            if (state.showWidgetPickerSheet) {
                Box(modifier = Modifier.fillMaxSize().clipToBounds().then(stackedDialogBlurMod)) {
                    WidgetPickerSheet(
                        state = state,
                        onAddSystemWidget = onBindSystemWidget,
                        onAddFocusWidget = vm::addBuiltinFocusWidget,
                        onDismiss = vm::dismissWidgetPicker
                    )
                }
            }

            if (state.showIconPackSheet) {
                Box(modifier = Modifier.fillMaxSize().clipToBounds().then(stackedDialogBlurMod)) {
                    IconPackPickerSheet(
                        currentPackage = state.selectedIconPackPackage,
                        packs = state.availableIconPacks,
                        onSelect = vm::selectIconPack,
                        onDismiss = vm::dismissIconPackSheet
                    )
                }
            }

            val slotIdx = state.editingShortcutSlot
            if (slotIdx != null) {
                Box(modifier = Modifier.fillMaxSize().clipToBounds().then(stackedDialogBlurMod)) {
                    ShortcutCustomizerSheet(
                        slotIndex = slotIdx,
                        currentSlot = state.shortcuts.find { it.slotIndex == slotIdx },
                        iconShape = state.appIconShape,
                        installedApps = state.installedApps,
                        customLabels = state.customAppLabels,
                        onSelectType = { type, label, pkg -> vm.updateShortcutSlot(slotIdx, type, label, pkg) },
                        onDismiss = vm::dismissShortcutEditor
                    )
                }
            }
            }
        }
    }
}
