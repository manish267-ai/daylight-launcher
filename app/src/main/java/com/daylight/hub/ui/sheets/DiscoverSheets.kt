package com.daylight.hub.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.daylight.hub.data.DaylightState
import com.daylight.hub.data.DiscoverSite
import com.daylight.hub.data.FaviconManager
import com.daylight.hub.ui.components.DaylightSheetOverlay
import com.daylight.hub.ui.components.ExpressivePillButton
import com.daylight.hub.ui.components.ExpressiveSurfaceCard
import com.daylight.hub.ui.components.daylightTextFieldColors
import com.daylight.hub.ui.components.rememberExpressiveHaptics
import com.daylight.hub.ui.screens.SiteFaviconBadge
import com.daylight.hub.ui.theme.LocalDaylightColors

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

    DaylightSheetOverlay(onDismissRequest = onDismiss, maxHeightFraction = 0.82f) { _ ->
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
                            isUrl -> onOpenDirectUrl(query)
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
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = 12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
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
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = host,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                ContextMenuRow(Icons.AutoMirrored.Rounded.OpenInNew, "Open in browser", onClick = onOpen)
                ContextMenuRow(Icons.Outlined.Edit, "Edit website", onClick = onEdit)
                ContextMenuRow(Icons.Rounded.Refresh, "Refresh icon", onClick = onRefreshIcon)
                ContextMenuRow(Icons.Rounded.ContentCopy, "Copy link", onClick = onCopyUrl)

                if (canMoveLeft || canMoveRight) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (canMoveLeft) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(onClick = onMoveLeft)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp),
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
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(onClick = onMoveRight)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp),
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

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                ContextMenuRow(
                    icon = Icons.Outlined.DeleteOutline,
                    label = "Remove website",
                    tint = MaterialTheme.colorScheme.error,
                    onClick = onDelete
                )
            }
        }
    }
}

@Composable
private fun ContextMenuRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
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
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp),
            color = tint
        )
    }
}
