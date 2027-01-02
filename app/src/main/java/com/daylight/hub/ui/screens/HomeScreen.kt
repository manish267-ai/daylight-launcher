package com.daylight.hub.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.unit.Density
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.positionInRoot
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
import com.daylight.hub.ui.components.CrispMotion
import com.daylight.hub.ui.components.ExpressivePillButton
import com.daylight.hub.ui.components.LocalMotionConfig
import com.daylight.hub.ui.components.ShortcutTile
import com.daylight.hub.ui.components.isShortcutToggleActive
import com.daylight.hub.ui.components.quickActionIcon
import com.daylight.hub.ui.components.rememberExpressiveHaptics
import com.daylight.hub.ui.theme.LocalDaylightColors
import kotlinx.coroutines.launch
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
    modifier: Modifier = Modifier
) {
    val extra = LocalDaylightColors.current
    val motion = LocalMotionConfig.current
    val haptics = rememberExpressiveHaptics()
    val isEditing = state.isEditingShortcuts

    val appMap = remember(state.installedApps) {
        state.installedApps.associateBy { it.packageName }
    }
    val shortcutMap = remember(state.shortcuts) {
        state.shortcuts.associateBy { it.slotIndex }
    }

    // Track slot bounds in root coordinates for smooth free whole-screen drag-and-drop
    val density = LocalDensity.current
    val slotBounds = remember { mutableStateMapOf<Int, Rect>() }
    var homeRootPos by remember { mutableStateOf(Offset.Zero) }
    var draggingSlot by remember { mutableStateOf<Int?>(null) }
    var dragOriginRect by remember { mutableStateOf<Rect?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var hoveredTargetSlot by remember { mutableStateOf<Int?>(null) }
    var lastDropCommitted by remember { mutableStateOf(false) }

    LaunchedEffect(isEditing) {
        if (!isEditing) {
            draggingSlot = null
            dragOriginRect = null
            hoveredTargetSlot = null
            dragOffset = Offset.Zero
            lastDropCommitted = false
        }
    }

    // 1:1 finger-tracking swipe-up gesture to pull up the App Drawer smoothly
    val latestOnDragDelta = androidx.compose.runtime.rememberUpdatedState(onDrawerDragDelta)
    val latestOnDragEnd = androidx.compose.runtime.rememberUpdatedState(onDrawerDragEnd)
    val latestHaptics = androidx.compose.runtime.rememberUpdatedState(haptics)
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
                            latestHaptics.value.tick()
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
                    latestHaptics.value.tick()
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

    // Keep shortcuts pinned at their exact normal positions when entering/exiting edit mode
    val verticalBias = 0.5f
    val topPadding = 36.dp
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

    val cols = state.shortcutColumns
    val rows = state.shortcutRows
    val latestOnSwapSlots = androidx.compose.runtime.rememberUpdatedState(onSwapSlots)

    val iconSize = if (state.shortcutLayoutStyle == ShortcutLayoutStyle.PILL) {
        (state.homeIconSizeDp * 0.52f).coerceIn(22f, 38f).dp
    } else {
        state.homeIconSizeDp.dp
    }
    val rowGap by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (state.shortcutLayoutStyle == ShortcutLayoutStyle.PILL) 10.dp else 20.dp,
        animationSpec = CrispMotion.slideDpSpec(motion.responsiveMotion),
        label = "homeRowGap"
    )
    val colGap by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (state.shortcutLayoutStyle == ShortcutLayoutStyle.PILL) 10.dp else 6.dp,
        animationSpec = CrispMotion.slideDpSpec(motion.responsiveMotion),
        label = "homeColGap"
    )

    LaunchedEffect(cols, rows) {
        val total = cols * rows
        slotBounds.keys.filter { it >= total }.forEach { slotBounds.remove(it) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                homeRootPos = coords.positionInRoot()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isEditing) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onExitEditMode
                        )
                    } else {
                        Modifier.nestedScroll(swipeUpConnection)
                    }
                )
                .statusBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(top = topPadding)
        ) {
            // Greeting stays visible during edit mode; Done lives in the footer.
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
                val greetingColor = MaterialTheme.colorScheme.onBackground
                val greetingShadow = com.daylight.hub.ui.theme.wallpaperTextShadow(greetingColor, strong = true)
                Text(
                    text = greetingPair.first,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 40.sp,
                        lineHeight = 46.sp,
                        fontWeight = FontWeight.Normal,
                        shadow = greetingShadow
                    ),
                    color = greetingColor
                )
                Text(
                    text = greetingPair.second,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 40.sp,
                        lineHeight = 46.sp,
                        fontWeight = FontWeight.Normal,
                        shadow = greetingShadow
                    ),
                    color = greetingColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            val activeFrom = draggingSlot
            val activeTarget = hoveredTargetSlot

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scrollState, enabled = !isEditing)
                    .padding(bottom = 28.dp),
                verticalArrangement = arrangement
            ) {
                Spacer(modifier = Modifier.weight(0.45f, fill = true))

                Column(verticalArrangement = Arrangement.spacedBy(rowGap)) {
                    for (r in 0 until rows) {
                        val rowHasSlidingItem = activeFrom != null && activeTarget != null && activeTarget != activeFrom &&
                            (activeTarget / cols) == r
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (rowHasSlidingItem) 5f else 0f),
                            horizontalArrangement = Arrangement.spacedBy(colGap),
                            verticalAlignment = Alignment.Top
                        ) {
                            for (c in 0 until cols) {
                                val slotIndex = r * cols + c
                                val slot = shortcutMap[slotIndex] ?: QuickActionSlot(slotIndex, QuickActionType.EMPTY, "Add")
                                val isActiveToggle = isShortcutToggleActive(slot.type, state.deviceStatus)

                                val (bg, fg) = when {
                                    slot.isEmpty -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
                                    isActiveToggle -> extra.toggleActiveBg to extra.toggleActiveIcon
                                    else -> extra.toggleInactiveBg to extra.toggleInactiveIcon
                                }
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

                                val isBeingDragged = activeFrom == slotIndex
                                val displaySlot = if (activeFrom != null && activeTarget != null && activeTarget != activeFrom && slotIndex == activeTarget) {
                                    activeFrom
                                } else {
                                    slotIndex
                                }
                                val isSliding = displaySlot != slotIndex
                                val myRect = slotBounds[slotIndex]
                                val destRect = slotBounds[displaySlot]
                                val targetTx = if (activeFrom != null && !isBeingDragged && myRect != null && destRect != null) {
                                    destRect.left - myRect.left
                                } else 0f
                                val targetTy = if (activeFrom != null && !isBeingDragged && myRect != null && destRect != null) {
                                    destRect.top - myRect.top
                                } else 0f

                                // Smooth non-bouncy GPU slide matching WidgetsScreen's widget motion
                                val slideX = remember(slotIndex) { Animatable(0f) }
                                val slideY = remember(slotIndex) { Animatable(0f) }
                                LaunchedEffect(activeFrom != null, targetTx, targetTy, motion.responsiveMotion) {
                                    if (activeFrom == null) {
                                        if (lastDropCommitted) {
                                            slideX.snapTo(0f)
                                            slideY.snapTo(0f)
                                        } else {
                                            val returnSpec = if (motion.responsiveMotion) {
                                                spring<Float>(dampingRatio = 0.92f, stiffness = 480f)
                                            } else {
                                                tween<Float>(durationMillis = 160, easing = FastOutSlowInEasing)
                                            }
                                            launch { slideX.animateTo(0f, returnSpec) }
                                            launch { slideY.animateTo(0f, returnSpec) }
                                        }
                                    } else if (!isBeingDragged) {
                                        val moveSpec = if (motion.responsiveMotion) {
                                            spring<Float>(dampingRatio = 0.92f, stiffness = 480f)
                                        } else {
                                            tween<Float>(durationMillis = 160, easing = FastOutSlowInEasing)
                                        }
                                        launch { slideX.animateTo(targetTx, moveSpec) }
                                        launch { slideY.animateTo(targetTy, moveSpec) }
                                    } else {
                                        slideX.snapTo(0f)
                                        slideY.snapTo(0f)
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .zIndex(if (isSliding) 5f else 1f)
                                        .onGloballyPositioned { coords ->
                                            slotBounds[slotIndex] = coords.boundsInRoot()
                                        }
                                        .then(
                                            if (isEditing && !slot.isEmpty) {
                                                Modifier
                                                    .pointerInput(slotIndex, cols, rows) {
                                                        detectDragGestures(
                                                            onDragStart = {
                                                                haptics.tick()
                                                                lastDropCommitted = false
                                                                draggingSlot = slotIndex
                                                                dragOriginRect = slotBounds[slotIndex]
                                                                dragOffset = Offset.Zero
                                                                hoveredTargetSlot = slotIndex
                                                            },
                                                            onDrag = { change, dragAmount ->
                                                                change.consume()
                                                                dragOffset += dragAmount
                                                                val originRect = dragOriginRect ?: slotBounds[slotIndex]
                                                                if (originRect != null) {
                                                                    val center = originRect.center + dragOffset
                                                                    val validEntries = slotBounds.entries.filter { it.key < cols * rows }
                                                                    if (validEntries.isNotEmpty()) {
                                                                        val padX = with(density) { 18.dp.toPx() }
                                                                        val padY = with(density) { 26.dp.toPx() }
                                                                        val minL = validEntries.minOf { it.value.left } - padX
                                                                        val maxR = validEntries.maxOf { it.value.right } + padX
                                                                        val minT = validEntries.minOf { it.value.top } - padY
                                                                        val maxB = validEntries.maxOf { it.value.bottom } + padY
                                                                        val insideGrid = center.x in minL..maxR && center.y in minT..maxB
                                                                        val hit = if (insideGrid) {
                                                                            validEntries.minByOrNull { (_, rect) ->
                                                                                val dx = center.x - rect.center.x
                                                                                val dy = center.y - rect.center.y
                                                                                dx * dx + dy * dy
                                                                            }?.key
                                                                        } else {
                                                                            null
                                                                        }
                                                                        if (hit != hoveredTargetSlot) {
                                                                            if (hit != null && hit != slotIndex) haptics.tick()
                                                                            hoveredTargetSlot = hit
                                                                        }
                                                                    }
                                                                }
                                                            },
                                                            onDragEnd = {
                                                                val target = hoveredTargetSlot
                                                                if (target != null && target != slotIndex) {
                                                                    lastDropCommitted = true
                                                                    haptics.confirm()
                                                                    latestOnSwapSlots.value(slotIndex, target)
                                                                } else {
                                                                    lastDropCommitted = false
                                                                }
                                                                draggingSlot = null
                                                                dragOriginRect = null
                                                                dragOffset = Offset.Zero
                                                                hoveredTargetSlot = null
                                                            },
                                                            onDragCancel = {
                                                                lastDropCommitted = false
                                                                draggingSlot = null
                                                                dragOriginRect = null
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
                                        ),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    val editInteraction = remember(slotIndex) { MutableInteractionSource() }
                                    val editPressed by editInteraction.collectIsPressedAsState()
                                    val editPressScale by animateFloatAsState(
                                        targetValue = if (isEditing && editPressed && !isBeingDragged) 0.93f else 1f,
                                        animationSpec = CrispMotion.pressScaleSpec(motion.responsiveMotion),
                                        label = "homeEditPress_$slotIndex"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .graphicsLayer {
                                                translationX = slideX.value
                                                translationY = slideY.value
                                                scaleX = editPressScale
                                                scaleY = editPressScale
                                                alpha = if (isBeingDragged) 0f else 1f
                                            }
                                            .then(
                                                if (isEditing) {
                                                    Modifier.clickable(
                                                        interactionSource = editInteraction,
                                                        indication = null,
                                                        onClick = {
                                                            haptics.tick()
                                                            onEditSlot(slotIndex)
                                                        }
                                                    )
                                                } else Modifier
                                            ),
                                        contentAlignment = Alignment.TopCenter
                                    ) {
                                        ShortcutTile(
                                            label = labelText,
                                            icon = quickActionIcon(slot.type, state.deviceStatus),
                                            containerColor = bg,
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

                                        // Corner Remove '×' badge anchored cleanly to the icon bounds (or pill end)
                                        val isPillMode = state.shortcutLayoutStyle == ShortcutLayoutStyle.PILL
                                        Box(
                                            modifier = if (isPillMode) {
                                                Modifier.matchParentSize()
                                            } else {
                                                Modifier.width((iconSize + 10.dp).coerceAtLeast(48.dp))
                                            }
                                        ) {
                                            androidx.compose.animation.AnimatedVisibility(
                                                visible = isEditing && !slot.isEmpty && !isBeingDragged,
                                                enter = fadeIn(tween(130)) + scaleIn(
                                                    initialScale = 0.5f,
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                                        stiffness = Spring.StiffnessMedium
                                                    )
                                                ),
                                                exit = fadeOut(tween(90)) + scaleOut(targetScale = 0.5f),
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(top = 0.dp, end = if (isPillMode) 4.dp else 0.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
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
                    }
                }

                Spacer(modifier = Modifier.weight(0.45f, fill = true))
            }
        }

        // Unclipped screen-wide drag overlay so icons move freely across the entire screen
        val activeDragSlot = draggingSlot
        val origin = dragOriginRect
        if (activeDragSlot != null && origin != null) {
            val slot = shortcutMap[activeDragSlot] ?: QuickActionSlot(activeDragSlot, QuickActionType.EMPTY, "Add")
            val isActiveToggle = isShortcutToggleActive(slot.type, state.deviceStatus)
            val (bg, fg) = when {
                slot.isEmpty -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
                isActiveToggle -> extra.toggleActiveBg to extra.toggleActiveIcon
                else -> extra.toggleInactiveBg to extra.toggleInactiveIcon
            }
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
            val dragWidthDp = with(density) { origin.width.toDp() }
            val liftAnim = remember(activeDragSlot) { Animatable(1f) }
            LaunchedEffect(activeDragSlot, motion.responsiveMotion) {
                if (motion.responsiveMotion) {
                    liftAnim.snapTo(1f)
                    liftAnim.animateTo(
                        targetValue = 1.08f,
                        animationSpec = spring(dampingRatio = 0.7f, stiffness = 620f)
                    )
                } else {
                    liftAnim.snapTo(1.04f)
                }
            }
            Box(
                modifier = Modifier
                    .zIndex(50f)
                    .offset {
                        IntOffset(
                            (origin.left - homeRootPos.x + dragOffset.x).roundToInt(),
                            (origin.top - homeRootPos.y + dragOffset.y).roundToInt()
                        )
                    }
                    .size(width = dragWidthDp, height = with(density) { origin.height.toDp() })
                    .graphicsLayer {
                        scaleX = liftAnim.value
                        scaleY = liftAnim.value
                    },
                contentAlignment = Alignment.TopCenter
            ) {
                ShortcutTile(
                    label = labelText,
                    icon = quickActionIcon(slot.type, state.deviceStatus),
                    containerColor = bg,
                    contentColor = fg,
                    layoutStyle = state.shortcutLayoutStyle,
                    showLabel = state.showShortcutLabels,
                    iconSizeDp = iconSize,
                    appIconBitmap = appIconBmp,
                    appIconShape = state.appIconShape,
                    isEmptySlot = slot.isEmpty,
                    enableClick = false,
                    onClick = {},
                    onLongClick = {},
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
