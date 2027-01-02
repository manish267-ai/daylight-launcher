package com.daylight.hub.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.daylight.hub.data.AppIconShape
import com.daylight.hub.data.DaylightState
import com.daylight.hub.data.DiscoverSite
import com.daylight.hub.data.FaviconManager
import com.daylight.hub.data.SearchSuggestionsHelper
import com.daylight.hub.data.ShortcutLayoutStyle
import com.daylight.hub.data.WallpaperMode
import com.daylight.hub.ui.components.CrispMotion
import com.daylight.hub.ui.components.ExpressiveSurfaceCard
import com.daylight.hub.ui.components.LocalMotionConfig
import com.daylight.hub.ui.components.daylightTextFieldColors
import com.daylight.hub.ui.components.rememberExpressiveHaptics
import com.daylight.hub.ui.components.shapeForAppIcon
import com.daylight.hub.ui.sheets.WebsiteContextDialog
import com.daylight.hub.ui.theme.LocalDaylightColors
import com.daylight.hub.ui.theme.adaptiveContentColor
import kotlinx.coroutines.delay

// Browser-style homepage inspired by Google Chrome's New Tab Page.
// IMPORTANT: NOT a browser — contains zero WebView or rendering engine.
// Every link and search opens directly in the user's current default browser.
@Composable
fun DiscoverScreen(
    state: DaylightState,
    isPageActive: Boolean,
    onOpenSite: (DiscoverSite) -> Unit,
    onDirectSearch: (String) -> Unit,
    onEditWebsite: (DiscoverSite) -> Unit,
    onRefreshSiteIcon: (DiscoverSite) -> Unit,
    onCopySiteUrl: (DiscoverSite) -> Unit,
    onMoveSite: (siteId: String, delta: Int) -> Unit,
    onDeleteSite: (DiscoverSite) -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalDaylightColors.current
    val motion = LocalMotionConfig.current
    val haptics = rememberExpressiveHaptics()
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val hasWallpaper = state.wallpaperMode != WallpaperMode.SOLID
    var menuSite by remember { mutableStateOf<DiscoverSite?>(null) }

    // Search bar ONLY mounts an active TextField when the user explicitly taps it on Discover!
    // Guarantees zero auto-focus / zero auto-keyboard on launch or when swiping between tabs.
    var isSearchBarActive by remember { mutableStateOf(false) }
    var searchQueryField by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue("")) }
    val searchQuery = searchQueryField.text
    var webSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }

    fun deactivateSearch(clearText: Boolean = true) {
        keyboard?.hide()
        focusManager.clearFocus(force = true)
        isSearchBarActive = false
        if (clearText) {
            searchQueryField = androidx.compose.ui.text.input.TextFieldValue("")
            webSuggestions = emptyList()
        }
    }

    fun submitDirectSearch(queryOverride: String? = null) {
        val q = (queryOverride ?: searchQuery).trim()
        if (q.isEmpty()) return
        haptics.confirm()
        deactivateSearch(clearText = true)
        onDirectSearch(q)
    }

    // Whenever user navigates away from Discover, immediately deactivate search & hide keyboard
    LaunchedEffect(isPageActive) {
        if (!isPageActive && isSearchBarActive) {
            deactivateSearch(clearText = true)
        }
    }

    // Request focus and pre-warm the active engine's HTTPS suggestion connection strictly after explicit tap
    LaunchedEffect(isSearchBarActive, isPageActive, state.discoverSearchEngine) {
        if (isSearchBarActive && isPageActive) {
            delay(40)
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
            SearchSuggestionsHelper.warmUp(state.discoverSearchEngine)
        }
    }

    // Handle Back button while inline search is open
    BackHandler(enabled = isPageActive && isSearchBarActive) {
        deactivateSearch(clearText = true)
    }

    // Fast live web search suggestions with 0ms cache hits, instant prefix filtering, and 50ms debounce
    LaunchedEffect(searchQuery, state.discoverSearchEngine, isSearchBarActive, isPageActive) {
        val currentQuery = searchQuery.trim()
        if (!isPageActive || !isSearchBarActive || currentQuery.isEmpty() || currentQuery.contains("://")) {
            webSuggestions = emptyList()
            return@LaunchedEffect
        }
        val cached = SearchSuggestionsHelper.getCached(currentQuery, state.discoverSearchEngine)
        if (cached != null) {
            webSuggestions = cached
            return@LaunchedEffect
        }
        // Keep matching suggestions visible immediately while fetching fresh server results
        webSuggestions = webSuggestions.filter {
            it.contains(currentQuery, ignoreCase = true) && !it.equals(currentQuery, ignoreCase = true)
        }
        delay(50)
        val fetched = SearchSuggestionsHelper.fetchSuggestions(currentQuery, state.discoverSearchEngine)
        if (searchQuery.trim() == currentQuery) {
            webSuggestions = fetched
        }
    }

    val searchPlaceholder = "Search ${state.discoverSearchEngine.displayName}"
    val searchBg = extra.searchBarBg.copy(alpha = 1f)
    // Fully opaque solid surface so saved websites underneath never show through
    val suggestionsCardBg = MaterialTheme.colorScheme.surfaceContainerHigh

    val matchingSites = remember(state.discoverSites, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) emptyList()
        else state.discoverSites.filter {
            it.title.contains(q, ignoreCase = true) || it.url.contains(q, ignoreCase = true)
        }.take(2)
    }
    val isUrlQuery = remember(searchQuery) { FaviconManager.looksLikeUrl(searchQuery) }

    // Match Home tab's exact icon sizes, spacing, padding, layout style, and labels
    val cols = (if (state.discoverMatchHomeLayout) state.shortcutColumns else state.discoverColumns).coerceIn(3, 5)
    val layoutStyle = if (state.discoverMatchHomeLayout) state.shortcutLayoutStyle else state.discoverLayoutStyle
    val showLabels = if (state.discoverMatchHomeLayout) state.showShortcutLabels else state.showDiscoverLabels
    val targetIconSize = when {
        layoutStyle == ShortcutLayoutStyle.PILL -> 32.dp
        cols == 5 -> 52.dp
        cols == 4 -> 62.dp
        else -> 68.dp
    }
    val iconSize by androidx.compose.animation.core.animateDpAsState(
        targetValue = targetIconSize,
        animationSpec = CrispMotion.slideDpSpec(motion.responsiveMotion),
        label = "discoverIconSize"
    )
    val rowGap by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (layoutStyle == ShortcutLayoutStyle.PILL) 10.dp else 20.dp,
        animationSpec = CrispMotion.slideDpSpec(motion.responsiveMotion),
        label = "discoverRowGap"
    )
    val colGap by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (layoutStyle == ShortcutLayoutStyle.PILL) 10.dp else 6.dp,
        animationSpec = CrispMotion.slideDpSpec(motion.responsiveMotion),
        label = "discoverColGap"
    )

    val baseTileShape = when (layoutStyle) {
        ShortcutLayoutStyle.CIRCLE -> CircleShape
        ShortcutLayoutStyle.SQUIRCLE -> RoundedCornerShape(percent = 24)
        ShortcutLayoutStyle.MINIMAL -> RoundedCornerShape(14.dp)
        ShortcutLayoutStyle.PILL -> CircleShape
    }
    // Only follow Home's app icon shape when "Match Home layout" is turned on,
    // so Discover's own Layout style setting always works properly.
    val siteIconShape = when {
        layoutStyle == ShortcutLayoutStyle.PILL -> CircleShape
        state.discoverMatchHomeLayout && state.appIconShape != AppIconShape.ORIGINAL -> shapeForAppIcon(state.appIconShape)
        else -> baseTileShape
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                enabled = isSearchBarActive,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { deactivateSearch(clearText = true) }
            )
            .statusBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(top = 18.dp)
    ) {
        // Clean permanent heading (no subtitle underneath, matching Widgets & Settings)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val discoverHeadingColor = MaterialTheme.colorScheme.onBackground
            Text(
                text = "Discover",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 32.sp,
                    shadow = com.daylight.hub.ui.theme.wallpaperTextShadow(discoverHeadingColor, strong = true)
                ),
                color = discoverHeadingColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            AnimatedVisibility(
                visible = state.isSyncingFavicons,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (hasWallpaper) 0.9f else 1f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Syncing icons",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (state.showDiscoverSearchBar) {
            Spacer(modifier = Modifier.height(26.dp))

            val searchActive = isSearchBarActive && isPageActive
            val pillInteraction = remember { MutableInteractionSource() }
            val pillPressed by pillInteraction.collectIsPressedAsState()
            val pillScale by animateFloatAsState(
                targetValue = if (!searchActive && pillPressed) 0.975f else 1f,
                animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
                label = "discoverSearchPillScale"
            )
            // Single shared Surface + Row keeps the leading icon and text pinned in the exact same position
            // when tapping to activate search — zero shift!
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .graphicsLayer {
                        scaleX = pillScale
                        scaleY = pillScale
                    }
                    .clip(CircleShape)
                    .then(
                        if (!searchActive) {
                            Modifier.clickable(
                                interactionSource = pillInteraction,
                                indication = ripple(bounded = true)
                            ) {
                                if (isPageActive) {
                                    haptics.tick()
                                    isSearchBarActive = true
                                }
                            }
                        } else Modifier
                    ),
                shape = CircleShape,
                color = searchBg,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 18.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = if (searchActive) 4.dp else 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        val textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                        if (!searchActive) {
                            Text(
                                text = searchQuery.ifBlank { searchPlaceholder },
                                style = textStyle,
                                color = if (searchQuery.isNotBlank()) MaterialTheme.colorScheme.onSurface else placeholderColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            BasicTextField(
                                value = searchQueryField,
                                onValueChange = { searchQueryField = it },
                                singleLine = true,
                                textStyle = textStyle,
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Search
                                ),
                                keyboardActions = KeyboardActions(onSearch = { submitDirectSearch() }),
                                decorationBox = { innerTextField ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = searchPlaceholder,
                                                style = textStyle,
                                                color = placeholderColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        innerTextField()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = searchActive,
                        enter = fadeIn(tween(130)) + androidx.compose.animation.expandHorizontally(),
                        exit = fadeOut(tween(90)) + androidx.compose.animation.shrinkHorizontally()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    haptics.tick()
                                    if (searchQuery.isNotEmpty()) {
                                        searchQueryField = androidx.compose.ui.text.input.TextFieldValue("")
                                        webSuggestions = emptyList()
                                    } else {
                                        deactivateSearch(clearText = true)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = if (searchQuery.isNotEmpty()) "Clear" else "Close search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            AnimatedVisibility(
                                visible = searchQuery.isNotBlank(),
                                enter = fadeIn(tween(130)) + androidx.compose.animation.expandHorizontally(),
                                exit = fadeOut(tween(90)) + androidx.compose.animation.shrinkHorizontally()
                            ) {
                                IconButton(onClick = { submitDirectSearch() }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Search",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.height(28.dp))
        }

        // Box layers the floating suggestions card OVER the saved websites grid so the
        // underlying layout NEVER shifts down or jumps while typing or dismissing!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = if (state.showDiscoverSearchBar) 30.dp else 0.dp, bottom = 24.dp)
            ) {
                androidx.compose.animation.AnimatedContent(
                    targetState = state.discoverSites.isEmpty(),
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "discoverEmptyOrGrid"
                ) { isEmpty ->
                    if (isEmpty) {
                        ExpressiveSurfaceCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = if (hasWallpaper) extra.cardElevatedBg.copy(alpha = 0.88f) else extra.cardElevatedBg,
                            cornerRadius = 26.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 38.dp, horizontal = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Language,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No websites added yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Use the + button in the footer to add websites",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        val totalItems = state.discoverSites.size
                        val rowCount = (totalItems + cols - 1) / cols
                        val iconBackingBg = MaterialTheme.colorScheme.surfaceContainerHigh

                        Column(verticalArrangement = Arrangement.spacedBy(rowGap)) {
                            for (r in 0 until rowCount) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(colGap),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    for (c in 0 until cols) {
                                        val idx = r * cols + c
                                        if (idx < totalItems) {
                                            val site = state.discoverSites[idx]
                                            val host = site.host
                                            val favicon = if (host != null) state.faviconMap[host] else null

                                            WebsiteShortcutTile(
                                                title = site.title,
                                                host = host ?: site.url,
                                                favicon = favicon,
                                                backingColor = iconBackingBg,
                                                pillContainerColor = iconBackingBg,
                                                layoutStyle = layoutStyle,
                                                iconShape = siteIconShape,
                                                iconSize = iconSize,
                                                showLabel = showLabels,
                                                onClick = {
                                                    if (isSearchBarActive) deactivateSearch(clearText = true)
                                                    onOpenSite(site)
                                                },
                                                onLongClick = {
                                                    if (isSearchBarActive) deactivateSearch(clearText = true)
                                                    menuSite = site
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Floating overlay card directly above saved websites (zero layout shift!)
            val showSuggestions = state.showDiscoverSearchBar &&
                isSearchBarActive &&
                isPageActive &&
                searchQuery.trim().isNotEmpty()
            androidx.compose.animation.AnimatedVisibility(
                visible = showSuggestions,
                enter = fadeIn(tween(durationMillis = 120)) + androidx.compose.animation.expandVertically(tween(140)),
                exit = fadeOut(tween(durationMillis = 90)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .zIndex(10f)
            ) {
                val trimmed = searchQuery.trim()
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = suggestionsCardBg,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .animateContentSize(tween(140))
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 6.dp)
                    ) {
                        var needsDivider = false

                        if (isUrlQuery) {
                            val normalized = FaviconManager.normalizeUrl(trimmed) ?: trimmed
                            val host = FaviconManager.extractHost(normalized) ?: normalized
                            SuggestionRow(
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                text = "Open $host",
                                subtitle = "Open in default browser",
                                tint = MaterialTheme.colorScheme.primary,
                                onClick = {
                                    deactivateSearch(clearText = true)
                                    onDirectSearch(normalized)
                                }
                            )
                            needsDivider = true
                        }

                        if (matchingSites.isNotEmpty()) {
                            if (needsDivider) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                                )
                            }
                            matchingSites.forEach { site ->
                                val host = site.host ?: site.url
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            haptics.tick()
                                            deactivateSearch(clearText = true)
                                            onOpenSite(site)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SiteFaviconBadge(
                                        title = site.title,
                                        host = host,
                                        favicon = site.host?.let { state.faviconMap[it] },
                                        size = 24.dp,
                                        shape = CircleShape,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = site.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = host,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            needsDivider = true
                        }

                        if (needsDivider) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                            )
                        }

                        SuggestionRow(
                            icon = Icons.Rounded.TravelExplore,
                            text = "Search ${state.discoverSearchEngine.displayName} for \"$trimmed\"",
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = { submitDirectSearch(trimmed) }
                        )

                        webSuggestions.forEach { suggestion ->
                            SuggestionRow(
                                icon = Icons.Rounded.Search,
                                text = suggestion,
                                trailingIcon = Icons.Rounded.NorthWest,
                                onTrailingClick = {
                                    haptics.tick()
                                    searchQueryField = androidx.compose.ui.text.input.TextFieldValue(
                                        text = suggestion,
                                        selection = androidx.compose.ui.text.TextRange(suggestion.length)
                                    )
                                },
                                onClick = { submitDirectSearch(suggestion) }
                            )
                        }
                    }
                }
            }
        }
    }

    val activeMenuSite = menuSite
    if (activeMenuSite != null) {
        val currentIndex = state.discoverSites.indexOfFirst { it.id == activeMenuSite.id }
        WebsiteContextDialog(
            site = activeMenuSite,
            favicon = activeMenuSite.host?.let { state.faviconMap[it] },
            canMoveLeft = currentIndex > 0,
            canMoveRight = currentIndex >= 0 && currentIndex < state.discoverSites.lastIndex,
            onOpen = {
                menuSite = null
                onOpenSite(activeMenuSite)
            },
            onEdit = {
                menuSite = null
                onEditWebsite(activeMenuSite)
            },
            onRefreshIcon = {
                menuSite = null
                onRefreshSiteIcon(activeMenuSite)
            },
            onCopyUrl = {
                menuSite = null
                onCopySiteUrl(activeMenuSite)
            },
            onMoveLeft = {
                menuSite = null
                onMoveSite(activeMenuSite.id, -1)
            },
            onMoveRight = {
                menuSite = null
                onMoveSite(activeMenuSite.id, +1)
            },
            onDelete = {
                menuSite = null
                onDeleteSite(activeMenuSite)
            },
            onDismiss = { menuSite = null }
        )
    }
}

@Composable
private fun SuggestionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    subtitle: String? = null,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onTrailingClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val haptics = rememberExpressiveHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptics.tick()
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (subtitle != null) FontWeight.SemiBold else FontWeight.Normal),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailingIcon != null && onTrailingClick != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = "Fill suggestion",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onTrailingClick)
                    .padding(5.dp)
            )
        }
    }
}

// Full edge-to-edge website icon with NO extra padded ring behind it.
// Background stays strictly behind the main icon image itself (same clipped shape),
// so opaque icons fill 100% cleanly and transparent icons stay legible.
@Composable
fun SiteFaviconBadge(
    title: String,
    host: String,
    favicon: ImageBitmap?,
    size: Dp,
    shape: Shape = CircleShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier: Modifier = Modifier
) {
    val isDarkBg = MaterialTheme.colorScheme.background.luminance() < 0.45f
    val paletteColors = remember(isDarkBg) {
        if (isDarkBg) {
            listOf(
                Color(0xFF283952) to Color(0xFFD0E3FF),
                Color(0xFF4C2B35) to Color(0xFFFFD8E0),
                Color(0xFF26402B) to Color(0xFFCCECCF),
                Color(0xFF4B3A1E) to Color(0xFFFFE5B4),
                Color(0xFF392B52) to Color(0xFFE8DDFF),
                Color(0xFF1F4247) to Color(0xFFC2ECF2)
            )
        } else {
            listOf(
                Color(0xFFDCE7F7) to Color(0xFF1F4E8C),
                Color(0xFFF6DFE2) to Color(0xFF8A2E44),
                Color(0xFFD7ECDA) to Color(0xFF215E34),
                Color(0xFFF3E7CE) to Color(0xFF6B4C13),
                Color(0xFFE7DFF5) to Color(0xFF4F3482),
                Color(0xFFD7ECEF) to Color(0xFF155B66)
            )
        }
    }
    val tintPair = remember(host, title, paletteColors) {
        val seed = (host.ifBlank { title }).hashCode().let { if (it < 0) -it else it }
        paletteColors[seed % paletteColors.size]
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(if (favicon != null) containerColor else tintPair.first),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.animation.Crossfade(
            targetState = favicon,
            animationSpec = tween(160),
            label = "faviconFade"
        ) { bmp ->
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = (title.ifBlank { host }).take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (size.value * 0.38f).sp
                        ),
                        color = tintPair.second
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WebsiteShortcutTile(
    title: String,
    host: String,
    favicon: ImageBitmap?,
    backingColor: Color,
    pillContainerColor: Color,
    layoutStyle: ShortcutLayoutStyle,
    iconShape: Shape,
    iconSize: Dp,
    showLabel: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = LocalMotionConfig.current
    val haptics = rememberExpressiveHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
        label = "siteTileScale"
    )

    androidx.compose.animation.AnimatedContent(
        targetState = layoutStyle == ShortcutLayoutStyle.PILL,
        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(130)) },
        modifier = modifier,
        label = "siteLayoutSwitch"
    ) { isPill ->
        if (isPill) {
            val pillLabelColor = adaptiveContentColor(pillContainerColor, preferred = MaterialTheme.colorScheme.onSurface)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(CircleShape)
                    .background(pillContainerColor)
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(bounded = true, color = pillLabelColor.copy(alpha = 0.18f)),
                        onClick = {
                            haptics.tick()
                            onClick()
                        },
                        onLongClick = {
                            haptics.longPress()
                            onLongClick()
                        }
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (showLabel) Arrangement.Start else Arrangement.Center
            ) {
                SiteFaviconBadge(
                    title = title,
                    host = host,
                    favicon = favicon,
                    size = iconSize.coerceIn(22.dp, 38.dp),
                    shape = iconShape,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                )
                AnimatedVisibility(
                    visible = showLabel,
                    enter = fadeIn(tween(150)) + androidx.compose.animation.expandHorizontally(),
                    exit = fadeOut(tween(110)) + androidx.compose.animation.shrinkHorizontally()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = pillLabelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(iconSize)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .combinedClickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = {
                                haptics.tick()
                                onClick()
                            },
                            onLongClick = {
                                haptics.longPress()
                                onLongClick()
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val isMinimal = layoutStyle == ShortcutLayoutStyle.MINIMAL
                    SiteFaviconBadge(
                        title = title,
                        host = host,
                        favicon = favicon,
                        size = if (isMinimal) iconSize * 0.78f else iconSize,
                        shape = iconShape,
                        containerColor = if (isMinimal) Color.Transparent else backingColor
                    )
                }
                AnimatedVisibility(
                    visible = showLabel,
                    enter = fadeIn(tween(150)) + androidx.compose.animation.expandVertically(),
                    exit = fadeOut(tween(110)) + androidx.compose.animation.shrinkVertically()
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(modifier = Modifier.height(6.dp))
                        val siteLabelColor = MaterialTheme.colorScheme.onBackground
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.5.sp,
                                shadow = com.daylight.hub.ui.theme.wallpaperTextShadow(siteLabelColor)
                            ),
                            color = siteLabelColor,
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
