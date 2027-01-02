package com.daylight.hub.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.daylight.hub.data.DaylightState
import com.daylight.hub.data.DiscoverSite
import com.daylight.hub.data.FaviconManager
import com.daylight.hub.ui.components.ClearDialogBlur
import com.daylight.hub.ui.components.CrispMotion
import com.daylight.hub.ui.components.DaylightSheetOverlay
import com.daylight.hub.ui.components.ExpressivePillButton
import com.daylight.hub.ui.components.ExpressiveSurfaceCard
import com.daylight.hub.ui.components.LocalMotionConfig
import com.daylight.hub.ui.components.daylightTextFieldColors
import com.daylight.hub.ui.components.rememberExpressiveHaptics
import com.daylight.hub.ui.screens.SiteFaviconBadge
import com.daylight.hub.ui.theme.LocalDaylightColors
import kotlinx.coroutines.launch

@Composable
fun AddEditWebsiteSheet(
    existingSite: DiscoverSite?,
    existingFavicon: ImageBitmap? = null,
    onSave: (title: String, normalizedUrl: String) -> Unit,
    onDismiss: () -> Unit
) {
    var urlInput by remember(existingSite) { mutableStateOf(existingSite?.url ?: "") }
    var titleInput by remember(existingSite) { mutableStateOf(existingSite?.title ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val previewNormalized = remember(urlInput) { FaviconManager.normalizeUrl(urlInput) }
    val previewHost = remember(previewNormalized) { previewNormalized?.let { FaviconManager.extractHost(it) } }
    val effectiveTitle = remember(titleInput, previewNormalized) {
        titleInput.trim().ifBlank {
            previewNormalized?.let { FaviconManager.suggestedTitleFromUrl(it) } ?: "Website"
        }
    }

    fun submit() {
        val normalized = FaviconManager.normalizeUrl(urlInput)
        if (normalized == null) {
            errorText = "Enter a valid website address (e.g. youtube.com)"
            return
        }
        errorText = null
        onSave(effectiveTitle, normalized)
    }

    DaylightSheetOverlay(onDismissRequest = onDismiss) { sheet ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 22.dp)
        ) {
            Text(
                text = if (existingSite == null) "Add website" else "Edit website",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Icon syncs from the internet and saves for offline use.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Live Preview Card
            ExpressiveSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                cornerRadius = 20.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SiteFaviconBadge(
                        title = effectiveTitle,
                        host = previewHost ?: "",
                        favicon = if (existingSite != null && previewHost == existingSite.host) existingFavicon else null,
                        size = 46.dp,
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = effectiveTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = previewHost ?: "Opens in your default browser",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = urlInput,
                onValueChange = {
                    urlInput = it
                    errorText = null
                },
                label = { Text("Website URL") },
                placeholder = { Text("e.g. wikipedia.org or https://github.com") },
                leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null) },
                isError = errorText != null,
                supportingText = errorText?.let { err -> { Text(err) } },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = daylightTextFieldColors(borderless = false),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = titleInput,
                onValueChange = { if (it.length <= 28) titleInput = it },
                label = { Text("Name (optional)") },
                placeholder = { Text(previewNormalized?.let { FaviconManager.suggestedTitleFromUrl(it) } ?: "Auto from domain") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = daylightTextFieldColors(borderless = false),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(onClick = sheet.dismiss, modifier = Modifier.weight(0.8f)) {
                    Text("Cancel", color = MaterialTheme.colorScheme.primary)
                }
                ExpressivePillButton(
                    text = if (existingSite == null) "Add website" else "Save",
                    enabled = urlInput.isNotBlank(),
                    onClick = { submit() },
                    modifier = Modifier.weight(1.2f)
                )
            }
        }
    }
}

@Composable
fun DiscoverSearchSheet(
    state: DaylightState,
    onOpenSite: (DiscoverSite) -> Unit,
    onSearchWeb: (String) -> Unit,
    onOpenDirectUrl: (String) -> Unit,
    onVoiceSearch: () -> Unit,
    onDismiss: () -> Unit
) {
    val extra = LocalDaylightColors.current
    val haptics = rememberExpressiveHaptics()
    var query by remember { mutableStateOf("") }

    val isUrl = remember(query) { FaviconManager.looksLikeUrl(query) }
    val matchingSites = remember(state.discoverSites, query) {
        if (query.isBlank()) state.discoverSites
        else state.discoverSites.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.url.contains(query, ignoreCase = true)
        }
    }

    val listState = rememberLazyListState()
    DaylightSheetOverlay(
        onDismissRequest = onDismiss,
        maxHeightFraction = 0.82f,
        isContentAtTop = { matchingSites.isEmpty() || !listState.canScrollBackward }
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search ${state.discoverSearchEngine.displayName} or type URL...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    } else {
                        IconButton(onClick = {
                            haptics.tick()
                            onVoiceSearch()
                        }) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Voice search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Go
                ),
                keyboardActions = KeyboardActions(
                    onGo = {
                        when {
                            isUrl -> onOpenDirectUrl(FaviconManager.normalizeUrl(query) ?: query)
                            query.isNotBlank() -> onSearchWeb(query)
                        }
                    }
                ),
                colors = daylightTextFieldColors(containerColor = extra.searchBarBg, borderless = true),
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(visible = query.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
                    if (isUrl) {
                        val normalized = FaviconManager.normalizeUrl(query) ?: query
                        val host = FaviconManager.extractHost(normalized) ?: normalized
                        ExpressiveSurfaceCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            cornerRadius = 18.dp,
                            onClick = { onOpenDirectUrl(normalized) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Open $host",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "In your default browser",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }
                    }
                    ExpressiveSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = if (isUrl) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
                        cornerRadius = 18.dp,
                        onClick = { onSearchWeb(query) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val fg = if (isUrl) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                            Icon(Icons.Rounded.TravelExplore, contentDescription = null, tint = fg)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Search ${state.discoverSearchEngine.displayName} for \"$query\"",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = if (query.isBlank()) "Saved Websites (${matchingSites.size})" else "Matching Websites (${matchingSites.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
            )

            if (matchingSites.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No matching saved websites",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(matchingSites, key = { it.id }) { site ->
                        val host = site.host ?: site.url
                        val favicon = site.host?.let { state.faviconMap[it] }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    haptics.tick()
                                    onOpenSite(site)
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SiteFaviconBadge(
                                title = site.title,
                                host = host,
                                favicon = favicon,
                                size = 38.dp,
                                shape = CircleShape,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = site.title,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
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
                                contentDescription = "Open in browser",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun m3SiteMenuRowShape(index: Int, count: Int): Shape = when {
    count <= 1 -> RoundedCornerShape(18.dp)
    index == 0 -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    index == count - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
    else -> RoundedCornerShape(6.dp)
}

@Composable
fun WebsiteContextDialog(
    site: DiscoverSite,
    favicon: ImageBitmap?,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onRefreshIcon: () -> Unit,
    onCopyUrl: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val host = site.host ?: site.url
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
                shadowElevation = 10.dp,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(min = 256.dp, max = 300.dp)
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
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SiteFaviconBadge(
                            title = site.title,
                            host = host,
                            favicon = favicon,
                            size = 44.dp,
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = site.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = host,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        ContextMenuRow(
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            label = "Open in browser",
                            shape = m3SiteMenuRowShape(0, 4),
                            onClick = onOpen
                        )
                        ContextMenuRow(
                            icon = Icons.Outlined.Edit,
                            label = "Edit website",
                            shape = m3SiteMenuRowShape(1, 4),
                            onClick = onEdit
                        )
                        ContextMenuRow(
                            icon = Icons.Rounded.Refresh,
                            label = "Refresh icon",
                            shape = m3SiteMenuRowShape(2, 4),
                            onClick = onRefreshIcon
                        )
                        ContextMenuRow(
                            icon = Icons.Rounded.ContentCopy,
                            label = "Copy link",
                            shape = m3SiteMenuRowShape(3, 4),
                            onClick = onCopyUrl
                        )
                    }

                    if (canMoveLeft || canMoveRight) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (canMoveLeft) {
                                val leftShape = if (canMoveRight) {
                                    RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                                } else RoundedCornerShape(18.dp)
                                val leftInteraction = remember { MutableInteractionSource() }
                                val leftPressed by leftInteraction.collectIsPressedAsState()
                                val leftScale by animateFloatAsState(
                                    targetValue = if (leftPressed) 0.95f else 1f,
                                    animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
                                    label = "siteMoveLeftScale"
                                )
                                Surface(
                                    shape = leftShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .graphicsLayer {
                                            scaleX = leftScale
                                            scaleY = leftScale
                                        }
                                        .clip(leftShape)
                                        .clickable(
                                            interactionSource = leftInteraction,
                                            indication = ripple(bounded = true)
                                        ) {
                                            haptics.tick()
                                            onMoveLeft()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 12.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Move left", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            if (canMoveRight) {
                                val rightShape = if (canMoveLeft) {
                                    RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 18.dp, bottomEnd = 18.dp)
                                } else RoundedCornerShape(18.dp)
                                val rightInteraction = remember { MutableInteractionSource() }
                                val rightPressed by rightInteraction.collectIsPressedAsState()
                                val rightScale by animateFloatAsState(
                                    targetValue = if (rightPressed) 0.95f else 1f,
                                    animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
                                    label = "siteMoveRightScale"
                                )
                                Surface(
                                    shape = rightShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .graphicsLayer {
                                            scaleX = rightScale
                                            scaleY = rightScale
                                        }
                                        .clip(rightShape)
                                        .clickable(
                                            interactionSource = rightInteraction,
                                            indication = ripple(bounded = true)
                                        ) {
                                            haptics.tick()
                                            onMoveRight()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 12.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Move right", style = MaterialTheme.typography.labelMedium)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    ContextMenuRow(
                        icon = Icons.Outlined.DeleteOutline,
                        label = "Remove website",
                        shape = m3SiteMenuRowShape(0, 1),
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        onClick = onDelete
                    )
                }
            }
        }
    }
}

@Composable
private fun ContextMenuRow(
    icon: ImageVector,
    label: String,
    shape: Shape = RoundedCornerShape(16.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    val motion = LocalMotionConfig.current
    val haptics = rememberExpressiveHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
        label = "siteCtxRowScale_$label"
    )
    Surface(
        shape = shape,
        color = containerColor,
        contentColor = tint,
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
                haptics.tick()
                onClick()
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp, fontWeight = FontWeight.Medium),
                color = tint
            )
        }
    }
}
