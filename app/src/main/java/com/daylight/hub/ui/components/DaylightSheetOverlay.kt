package com.daylight.hub.ui.components

import kotlinx.coroutines.CoroutineStart
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class DaylightSheetScope(
    val dismiss: () -> Unit,
    val progress: Animatable<Float, AnimationVector1D>
)

/**
 * Shared state-aware helper that distinguishes normal scrolling from pulling down a sheet at the top.
 *
 * A downward swipe lowers/dismisses the sheet ONLY when:
 * 1. The touch gesture STARTED while the scrollable content was already at the very top, AND
 * 2. The content is still at the very top when the downward drag delta arrives.
 *
 * Scrolling up from the middle of a list all the way to item 0 in one continuous drag will NEVER dismiss.
 */
@Composable
fun rememberTopPullDismissModifier(
    isContentAtTop: () -> Boolean,
    getProgress: () -> Float,
    onDragStart: () -> Unit = {},
    onDragDelta: (Float) -> Unit,
    onDragEnd: (Float) -> Unit
): Modifier {
    val latestAtTop by rememberUpdatedState(isContentAtTop)
    val latestGetProgress by rememberUpdatedState(getProgress)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragDelta by rememberUpdatedState(onDragDelta)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)

    val tracker = remember { VelocityTracker() }
    val gestureState = remember {
        object {
            var startedAtTop: Boolean = false
            var isPullingSheet: Boolean = false
            var settledForGesture: Boolean = false
        }
    }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (gestureState.isPullingSheet) {
                    if (available.y < 0f && latestGetProgress() >= 0.999f) {
                        // Hand scroll back to content when pushed all the way back open
                        gestureState.isPullingSheet = false
                        return Offset.Zero
                    }
                    latestOnDragDelta(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (available.y > 0f && gestureState.startedAtTop && latestAtTop()) {
                    if (!gestureState.isPullingSheet) {
                        gestureState.isPullingSheet = true
                        gestureState.settledForGesture = false
                        latestOnDragStart()
                    }
                    latestOnDragDelta(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (gestureState.isPullingSheet && !gestureState.settledForGesture) {
                    gestureState.isPullingSheet = false
                    gestureState.settledForGesture = true
                    latestOnDragEnd(available.y)
                    return Velocity(0f, available.y)
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (gestureState.isPullingSheet && !gestureState.settledForGesture) {
                    gestureState.isPullingSheet = false
                    gestureState.settledForGesture = true
                    latestOnDragEnd(available.y)
                }
                return Velocity.Zero
            }
        }
    }

    return Modifier
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    when (event.type) {
                        PointerEventType.Press -> {
                            val activeCount = event.changes.count { it.pressed }
                            if (activeCount == 1) {
                                tracker.resetTracking()
                                gestureState.startedAtTop = latestAtTop()
                                gestureState.isPullingSheet = false
                                gestureState.settledForGesture = false
                            }
                            event.changes.firstOrNull()?.let { c ->
                                tracker.addPosition(c.uptimeMillis, c.position)
                            }
                        }
                        PointerEventType.Move -> {
                            if (gestureState.isPullingSheet) {
                                event.changes.firstOrNull()?.let { c ->
                                    tracker.addPosition(c.uptimeMillis, c.position)
                                }
                            }
                        }
                        PointerEventType.Release -> {
                            if (event.changes.none { it.pressed }) {
                                if (gestureState.isPullingSheet && !gestureState.settledForGesture) {
                                    val vy = tracker.calculateVelocity().y
                                    gestureState.isPullingSheet = false
                                    gestureState.settledForGesture = true
                                    latestOnDragEnd(vy)
                                }
                                gestureState.startedAtTop = false
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }
        .nestedScroll(nestedScrollConnection)
}

/**
 * Unified in-window GPU-accelerated bottom sheet overlay used by all launcher menus and selectors.
 *
 * Guarantees:
 * - Normal scrolling/flinging inside the menu body NEVER accidentally dismisses the menu.
 * - Optional [isContentAtTop] enables pulling down to dismiss ONLY when a fresh downward gesture
 *   starts with the menu content already scrolled to the very top.
 * - Tapping anywhere outside the menu (on the scrim) dismisses smoothly.
 * - Swiping down from the dedicated top-edge handle bar always lowers and dismisses smoothly.
 * - System Back dismisses smoothly.
 */
@Composable
fun DaylightSheetOverlay(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    maxHeightFraction: Float = 0.90f,
    fillHeightFraction: Float? = null,
    useImePadding: Boolean = true,
    isContentAtTop: (() -> Boolean)? = null,
    content: @Composable ColumnScope.(DaylightSheetScope) -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val motion = LocalMotionConfig.current
    val latestOnDismiss by rememberUpdatedState(onDismissRequest)

    val progress = remember { Animatable(0f) }
    var isClosing by remember { mutableStateOf(false) }
    var animJob by remember { mutableStateOf<Job?>(null) }
    var measuredHeightPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        animJob = scope.launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = if (motion.responsiveMotion) {
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                } else {
                    androidx.compose.animation.core.tween(140)
                }
            )
        }
    }

    val dismissWithVelocity: (Float, Float) -> Unit = { velocityYPx, heightPx ->
        if (!isClosing) {
            isClosing = true
            focusManager.clearFocus(force = true)
            keyboard?.hide()
            animJob?.cancel()
            val initialVel = (-velocityYPx / heightPx.coerceAtLeast(1f)).coerceIn(-8f, 8f)
            animJob = scope.launch {
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = if (motion.responsiveMotion) {
                        spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    } else {
                        androidx.compose.animation.core.tween(120)
                    },
                    initialVelocity = initialVel
                )
                latestOnDismiss()
            }
        }
    }

    val settleOpenWithVelocity: (Float, Float) -> Unit = { velocityYPx, heightPx ->
        val initialVel = (-velocityYPx / heightPx.coerceAtLeast(1f)).coerceIn(-8f, 8f)
        animJob?.cancel()
        animJob = scope.launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = if (motion.responsiveMotion) {
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                } else {
                    androidx.compose.animation.core.tween(120)
                },
                initialVelocity = initialVel
            )
        }
    }

    val dismiss: () -> Unit = {
        dismissWithVelocity(0f, measuredHeightPx.coerceAtLeast(600f))
    }

    val sheetScope = remember(progress) {
        DaylightSheetScope(dismiss = dismiss, progress = progress)
    }

    BackHandler(enabled = !isClosing) {
        dismiss()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(if (useImePadding) Modifier.imePadding() else Modifier)
    ) {
        val fallbackHeightDp = maxHeight * (fillHeightFraction ?: maxHeightFraction)
        val fallbackHeightPx = with(density) { fallbackHeightDp.toPx() }.coerceAtLeast(400f)
        val effectiveHeightPx = if (measuredHeightPx > 1f) measuredHeightPx else fallbackHeightPx

        val topPullMod = if (isContentAtTop != null) {
            rememberTopPullDismissModifier(
                isContentAtTop = isContentAtTop,
                getProgress = { progress.value },
                onDragStart = {
                    if (!isClosing) {
                        animJob?.cancel()
                        focusManager.clearFocus(force = true)
                        keyboard?.hide()
                    }
                },
                onDragDelta = { dragAmount ->
                    if (!isClosing) {
                        val next = (progress.value - dragAmount / effectiveHeightPx).coerceIn(0f, 1f)
                        scope.launch(start = CoroutineStart.UNDISPATCHED) { progress.snapTo(next) }
                    }
                },
                onDragEnd = { vy ->
                    if (!isClosing) {
                        val shouldDismiss = vy > 650f || (vy >= -650f && progress.value < 0.78f)
                        if (shouldDismiss) dismissWithVelocity(vy, effectiveHeightPx)
                        else settleOpenWithVelocity(vy, effectiveHeightPx)
                    }
                }
            )
        } else {
            Modifier
        }

        // Scrim backdrop: consumes outside taps and fades smoothly on GPU
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) * 0.34f }
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { dismiss() }
                )
        )

        val sizeModifier = if (fillHeightFraction != null) {
            Modifier.fillMaxHeight(fillHeightFraction)
        } else {
            Modifier.heightIn(max = maxHeight * maxHeightFraction)
        }

        // In-window GPU-translated sheet surface (zero Dialog flicker)
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 12.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .then(sizeModifier)
                .onSizeChanged { if (it.height > 0) measuredHeightPx = it.height.toFloat() }
                .graphicsLayer {
                    val p = progress.value.coerceIn(0f, 1f)
                    translationY = (1f - p) * effectiveHeightPx
                }
                // Consume empty-space taps inside sheet so they never leak through to the scrim
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (fillHeightFraction != null) Modifier.fillMaxHeight() else Modifier)
                    .then(topPullMod)
                    .navigationBarsPadding()
            ) {
                // Dedicated top-edge swipe-to-dismiss handle bar (always lowers & dismisses)
                val latestHeightPx by rememberUpdatedState(effectiveHeightPx)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .pointerInput(Unit) {
                            val tracker = VelocityTracker()
                            var totalDragY = 0f
                            detectVerticalDragGestures(
                                onDragStart = {
                                    if (isClosing) return@detectVerticalDragGestures
                                    tracker.resetTracking()
                                    totalDragY = 0f
                                    animJob?.cancel()
                                    focusManager.clearFocus(force = true)
                                    keyboard?.hide()
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    if (isClosing) return@detectVerticalDragGestures
                                    change.consume()
                                    totalDragY += dragAmount
                                    tracker.addPosition(change.uptimeMillis, Offset(0f, totalDragY))
                                    val h = latestHeightPx.coerceAtLeast(1f)
                                    val next = (progress.value - dragAmount / h).coerceIn(0f, 1f)
                                    scope.launch(start = CoroutineStart.UNDISPATCHED) { progress.snapTo(next) }
                                },
                                onDragEnd = {
                                    if (isClosing) return@detectVerticalDragGestures
                                    val vy = tracker.calculateVelocity().y
                                    val h = latestHeightPx.coerceAtLeast(1f)
                                    val shouldDismiss = vy > 650f || (vy >= -650f && progress.value < 0.78f)
                                    if (shouldDismiss) dismissWithVelocity(vy, h)
                                    else settleOpenWithVelocity(vy, h)
                                },
                                onDragCancel = {
                                    if (isClosing) return@detectVerticalDragGestures
                                    settleOpenWithVelocity(0f, latestHeightPx.coerceAtLeast(1f))
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f))
                    )
                }

                content(sheetScope)
            }
        }
    }
}
