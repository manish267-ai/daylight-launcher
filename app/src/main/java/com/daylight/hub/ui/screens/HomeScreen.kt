package com.daylight.hub.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.unit.Density
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.daylight.hub.data.DaylightState
import com.daylight.hub.data.QuickActionSlot
import com.daylight.hub.data.QuickActionType
import com.daylight.hub.data.ShortcutLayoutStyle
import com.daylight.hub.data.WallpaperMode
import com.daylight.hub.ui.components.ExpressivePillButton
import com.daylight.hub.ui.components.ShortcutTile
import com.daylight.hub.ui.components.isShortcutToggleActive
import com.daylight.hub.ui.components.quickActionIcon
import com.daylight.hub.ui.components.rememberExpressiveHaptics
import com.daylight.hub.ui.theme.LocalDaylightColors
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    state: DaylightState,
    greetingPair: Pair<String, String>,
    onEditName: () -> Unit,
    onDrawerDragDelta: (Float) -> Unit,
    onDrawerDragEnd: (Float) -> Unit,
    onShortcutClick: (QuickActionSlot) -> Unit,
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit,
    onEditSlot: (Int) -> Unit,
    onRemoveSlot: (Int) -> Unit,
    onSwapSlots: (Int, Int) -> Unit,
    onAddRow: () -> Unit,
    onRemoveRow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalDaylightColors.current
    val haptics = rememberExpressiveHaptics()
    val hasWallpaper = state.wallpaperMode != WallpaperMode.SOLID
    val isEditing = state.isEditingShortcuts

    val appMap = remember(state.installedApps) {
        state.installedApps.associateBy { it.packageName }
    }
    val shortcutMap = remember(state.shortcuts) {
        state.shortcuts.associateBy { it.slotIndex }
    }

    // Track slot bounds in root coordinates for smooth drag-and-drop rearranging
    val slotBounds = remember { mutableStateMapOf<Int, Rect>() }
    var draggingSlot by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var hoveredTargetSlot by remember { mutableStateOf<Int?>(null) }

    // 1:1 finger-tracking swipe-up gesture to pull up the App Drawer smoothly
    val latestOnDragDelta = androidx.compose.runtime.rememberUpdatedState(onDrawerDragDelta)
    val latestOnDragEnd = androidx.compose.runtime.rememberUpdatedState(onDrawerDragEnd)
    val scrollState = rememberScrollState()
    val swipeUpConnection = remember(isEditing) {
        var isDraggingDrawer = false
        var crossedHapticThreshold = false
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (isEditing || source != NestedScrollSource.UserInput) return Offset.Zero
                if (isDraggingDrawer && available.y != 0f) {
                    latestOnDragDelta.value(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (isEditing || source != NestedScrollSource.UserInput) {
                    return Offset.Zero
                }
                if (available.y < 0f && !scrollState.canScrollForward) {
                    if (!isDraggingDrawer) {
                        isDraggingDrawer = true
                        if (!crossedHapticThreshold) {
                            crossedHapticThreshold = true
                            haptics.tick()
                        }
                    }
                    latestOnDragDelta.value(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (isDraggingDrawer) {
                    isDraggingDrawer = false
                    crossedHapticThreshold = false
                    latestOnDragEnd.value(available.y)
                    return Velocity(0f, available.y)
                }
                if (!isEditing && !scrollState.canScrollForward && available.y < -1200f) {
                    haptics.tick()
                    latestOnDragEnd.value(available.y)
                    return Velocity(0f, available.y)
                }
                crossedHapticThreshold = false
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (isDraggingDrawer) {
                    isDraggingDrawer = false
                    crossedHapticThreshold = false
                    latestOnDragEnd.value(available.y)
                }
                return Velocity.Zero
            }
        }
    }

    // Glide between centered and top-aligned layouts instead of jumping
    val verticalBias by animateFloatAsState(if (isEditing) 0f else 0.5f, label = "homeBias")
    val topPadding by animateDpAsState(if (isEditing) 18.dp else 36.dp, label = "homeTop")
    val arrangement = remember(verticalBias) {
        object : Arrangement.Vertical {
            override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
                var y = ((totalSize - sizes.sum()) * verticalBias).roundToInt().coerceAtLeast(0)
                sizes.forEachIndexed { index, size ->
                    outPositions[index] = y
                    y += size
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .then(if (isEditing) Modifier else Modifier.nestedScroll(swipeUpConnection))
            .verticalScroll(scrollState)
            .statusBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(top = topPadding, bottom = 28.dp),
        verticalArrangement = arrangement
    ) {
        // Edit Mode Toolbar (appears cleanly when long-pressing any shortcut)
        AnimatedVisibility(
            visible = isEditing,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (hasWallpaper) 0.92f else 1f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Edit Shortcuts",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 4.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (state.shortcutRows > 1) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                .clickable {
                                    haptics.tick()
                                    onRemoveRow()
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Remove row",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (state.shortcutRows < 4) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                .clickable {
                                    haptics.tick()
                                    onAddRow()
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add row",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    ExpressivePillButton(
                        text = "Done",
                        leadingIcon = Icons.Rounded.Check,
                        onClick = {
                            draggingSlot = null
                            hoveredTargetSlot = null
                            dragOffset = Offset.Zero
                            onExitEditMode()
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (!isEditing) {
            Spacer(modifier = Modifier.weight(0.55f, fill = true))
        }

        // Clean calm Greeting Header (tap to edit name on device)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(
                    enabled = !isEditing,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false),
                    onClick = {
                        haptics.tick()
                        onEditName()
                    }
                )
                .padding(vertical = 4.dp)
        ) {
            Text(
                text = greetingPair.first,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 40.sp,
                    lineHeight = 46.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = greetingPair.second,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 40.sp,
                    lineHeight = 46.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(if (isEditing) 18.dp else 52.dp))

        // Unified Customizable Shortcut Grid with Drag-to-Rearrange Edit Mode
        val cols = state.shortcutColumns
        val rows = state.shortcutRows
        val iconSize = when {
            state.shortcutLayoutStyle == ShortcutLayoutStyle.PILL -> 32.dp
            cols == 5 -> 52.dp
            cols == 4 -> 62.dp
            else -> 68.dp
        }
        val rowGap = when {
            state.shortcutLayoutStyle == ShortcutLayoutStyle.PILL -> 10.dp
            isEditing && rows >= 4 -> 10.dp
            else -> 20.dp
        }
        val colGap = if (state.shortcutLayoutStyle == ShortcutLayoutStyle.PILL) 10.dp else 6.dp

        Column(verticalArrangement = Arrangement.spacedBy(rowGap)) {
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(colGap),
                    verticalAlignment = Alignment.Top
                ) {
                    for (c in 0 until cols) {
                        val slotIndex = r * cols + c
                        val slot = shortcutMap[slotIndex] ?: QuickActionSlot(slotIndex, QuickActionType.EMPTY, "Add")
                        val isActiveToggle = isShortcutToggleActive(slot.type, state.deviceStatus)

                        val (rawBg, fg) = when {
                            slot.isEmpty -> extra.toggleInactiveBg to MaterialTheme.colorScheme.onSurfaceVariant
                            isActiveToggle -> extra.toggleActiveBg to extra.toggleActiveIcon
                            else -> extra.toggleInactiveBg to extra.toggleInactiveIcon
                        }
                        val displayBg = if (hasWallpaper && !isActiveToggle && !slot.isEmpty) rawBg.copy(alpha = 0.88f) else rawBg
                        val appIconBmp = if (slot.type == QuickActionType.CUSTOM_APP && slot.customPackage != null) {
                            state.priorityIconMap[slot.customPackage] ?: appMap[slot.customPackage]?.iconBitmap
                        } else null
                        val labelText = when {
                            slot.type == QuickActionType.BATTERY && state.deviceStatus.batteryPercent > 0 ->
                                "${state.deviceStatus.batteryPercent}%"
                            slot.type == QuickActionType.SOUND ->
                                com.daylight.hub.ui.components.soundModeLabel(state.deviceStatus)
                            else -> slot.label
                        }

                        val isBeingDragged = draggingSlot == slotIndex
                        val isDropTarget = hoveredTargetSlot == slotIndex && draggingSlot != null && draggingSlot != slotIndex

                        val lift by animateFloatAsState(if (isBeingDragged) 1.12f else 1f, label = "slotLift")

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .zIndex(if (isBeingDragged) 20f else 1f)
                                .then(
                                    if (isEditing && !isBeingDragged) {
                                        Modifier.onGloballyPositioned { coords ->
                                            slotBounds[slotIndex] = coords.boundsInRoot()
                                        }
                                    } else Modifier
                                )
                                .then(
                                    if (isDropTarget) {
                                        Modifier
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                                            .border(
                                                width = 2.dp,
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(22.dp)
                                            )
                                    } else if (isEditing && !isBeingDragged) {
                                        Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .border(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                shape = RoundedCornerShape(20.dp)
                                            )
                                    } else Modifier
                                )
                                .offset {
                                    if (draggingSlot == slotIndex) IntOffset(dragOffset.x.roundToInt(), dragOffset.y.roundToInt())
                                    else IntOffset.Zero
                                }
                                .graphicsLayer {
                                    scaleX = lift
                                    scaleY = lift
                                    alpha = if (isBeingDragged) 0.92f else 1f
                                }
                                .then(
                                    if (isEditing && !slot.isEmpty) {
                                        Modifier
                                            .pointerInput(slotIndex) {
                                                detectDragGestures(
                                                    onDragStart = {
                                                        haptics.tick()
                                                        draggingSlot = slotIndex
                                                        dragOffset = Offset.Zero
                                                        hoveredTargetSlot = slotIndex
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        dragOffset += dragAmount
                                                        val originRect = slotBounds[slotIndex]
                                                        if (originRect != null) {
                                                            val center = originRect.center + dragOffset
                                                            val hit = slotBounds.entries.firstOrNull { (idx, rect) ->
                                                                idx < cols * rows && rect.contains(center)
                                                            }?.key
                                                            if (hit != hoveredTargetSlot) {
                                                                if (hit != null && hit != slotIndex) haptics.tick()
                                                                hoveredTargetSlot = hit
                                                            }
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        val target = hoveredTargetSlot
                                                        if (target != null && target != slotIndex) {
                                                            haptics.confirm()
                                                            onSwapSlots(slotIndex, target)
                                                        }
                                                        draggingSlot = null
                                                        dragOffset = Offset.Zero
                                                        hoveredTargetSlot = null
                                                    },
                                                    onDragCancel = {
                                                        draggingSlot = null
                                                        dragOffset = Offset.Zero
                                                        hoveredTargetSlot = null
                                                    }
                                                )
                                            }
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = {
                                                    haptics.tick()
                                                    onEditSlot(slotIndex)
                                                }
                                            )
                                    } else if (isEditing && slot.isEmpty) {
                                        Modifier.clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = {
                                                haptics.tick()
                                                onEditSlot(slotIndex)
                                            }
                                        )
                                    } else Modifier
                                )
                                .padding(vertical = if (isEditing) 6.dp else 0.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            ShortcutTile(
                                label = labelText,
                                icon = quickActionIcon(slot.type, state.deviceStatus),
                                containerColor = displayBg,
                                contentColor = fg,
                                layoutStyle = state.shortcutLayoutStyle,
                                showLabel = state.showShortcutLabels,
                                iconSizeDp = iconSize,
                                appIconBitmap = appIconBmp,
                                appIconShape = state.appIconShape,
                                isEmptySlot = slot.isEmpty,
                                enableClick = !isEditing,
                                onClick = {
                                    if (slot.isEmpty) onEditSlot(slotIndex)
                                    else onShortcutClick(slot)
                                },
                                onLongClick = { onEnterEditMode() },
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Corner Remove '×' badge in Edit Mode on occupied slots
                            if (isEditing && !slot.isEmpty && !isBeingDragged) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 0.dp, end = 4.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.errorContainer)
                                        .clickable {
                                            haptics.tick()
                                            onRemoveSlot(slotIndex)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove shortcut",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isEditing) {
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Drag icons to rearrange • Tap to change • × to remove • + / − rows",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.68f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Spacer(modifier = Modifier.weight(0.45f, fill = true))
        }
    }
}
