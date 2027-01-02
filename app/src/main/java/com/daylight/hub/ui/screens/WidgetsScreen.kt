package com.daylight.hub.ui.screens

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.daylight.hub.data.AppShortcutItem
import com.daylight.hub.data.DaylightState
import com.daylight.hub.data.DeviceHelper
import com.daylight.hub.data.IconWidgetShape
import com.daylight.hub.data.LauncherWidget
import com.daylight.hub.ui.components.CrispMotion
import com.daylight.hub.ui.components.ExpressivePillButton
import com.daylight.hub.ui.components.LocalMotionConfig
import com.daylight.hub.ui.components.LongPressAppWidgetHostView
import com.daylight.hub.ui.components.rememberExpressiveHaptics
import com.daylight.hub.ui.solveWidgetLayout
import com.daylight.hub.ui.theme.LocalDaylightColors
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private const val WIDGET_GRID_COLUMNS = 4
private val WIDGET_BORDER_INSET = 2.dp

private fun isWidgetConfigurable(info: AppWidgetProviderInfo?): Boolean {
    if (info == null) return false
    if (info.configure != null) return true
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
        (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0
}

private fun applyWidgetHostSize(hostView: AppWidgetHostView, widthDp: Int, heightDp: Int) {
    // Remove Android's automatic default widget padding so widgets occupy 100% of their allocated grid cells,
    // respecting only the widget provider's own internal margins/borders.
    hostView.setPadding(0, 0, 0, 0)
    val opts = Bundle().apply {
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching {
            hostView.updateAppWidgetSize(opts, listOf(SizeF(widthDp.toFloat(), heightDp.toFloat())))
        }
    } else {
        @Suppress("DEPRECATION")
        runCatching {
            hostView.updateAppWidgetSize(opts, widthDp, heightDp, widthDp, heightDp)
        }
    }
}

private fun polarShape(lobes: Int, amplitude: Float, phaseRad: Double = 0.0): Shape =
    GenericShape { size, _ ->
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = minOf(cx, cy)
        val steps = maxOf(96, lobes * 12)
        for (i in 0..steps) {
            val theta = (2.0 * PI * i) / steps
            val r = maxR * ((1f - amplitude) + amplitude * cos(lobes * theta + phaseRad).toFloat())
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

private val ExpressiveCookie7Shape = polarShape(lobes = 7, amplitude = 0.09f, phaseRad = -PI / 2.0)
private val ExpressiveCookie9Shape = polarShape(lobes = 9, amplitude = 0.08f, phaseRad = -PI / 2.0)
private val ExpressiveClover4Shape = polarShape(lobes = 4, amplitude = 0.16f, phaseRad = PI)
private val ExpressiveBurstShape = polarShape(lobes = 12, amplitude = 0.10f)
private val ExpressiveFlowerShape = polarShape(lobes = 6, amplitude = 0.14f, phaseRad = -PI / 2.0)
private val ExpressiveSquircleShape = RoundedCornerShape(percent = 28)
private val ExpressivePillShape = RoundedCornerShape(percent = 50)
private val ExpressiveArchShape: Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val topR = minOf(w / 2f, h * 0.55f)
    val bottomR = minOf(w, h) * 0.22f
    moveTo(0f, h - bottomR)
    lineTo(0f, topR)
    arcTo(
        rect = Rect(0f, 0f, w, topR * 2f),
        startAngleDegrees = 180f,
        sweepAngleDegrees = 180f,
        forceMoveTo = false
    )
    lineTo(w, h - bottomR)
    quadraticTo(w, h, w - bottomR, h)
    lineTo(bottomR, h)
    quadraticTo(0f, h, 0f, h - bottomR)
    close()
}
private val ExpressiveDiamondShape: Shape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val rx = cx * 0.96f
    val ry = cy * 0.96f
    val c = 0.26f
    val tx = rx * c
    val ty = ry * c
    moveTo(cx - tx, cy - ry + ty)
    quadraticTo(cx, cy - ry, cx + tx, cy - ry + ty)
    lineTo(cx + rx - tx, cy - ty)
    quadraticTo(cx + rx, cy, cx + rx - tx, cy + ty)
    lineTo(cx + tx, cy + ry - ty)
    quadraticTo(cx, cy + ry, cx - tx, cy + ry - ty)
    lineTo(cx - rx + tx, cy + ty)
    quadraticTo(cx - rx, cy, cx - rx + tx, cy - ty)
    close()
}

private fun shapeForIconWidget(shape: IconWidgetShape): Shape = when (shape) {
    IconWidgetShape.COOKIE_7 -> ExpressiveCookie7Shape
    IconWidgetShape.CIRCLE -> CircleShape
    IconWidgetShape.CLOVER_4 -> ExpressiveClover4Shape
    IconWidgetShape.ARCH -> ExpressiveArchShape
    IconWidgetShape.COOKIE_9 -> ExpressiveCookie9Shape
    IconWidgetShape.SQUIRCLE -> ExpressiveSquircleShape
    IconWidgetShape.SOFT_BURST -> ExpressiveBurstShape
    IconWidgetShape.FLOWER -> ExpressiveFlowerShape
    IconWidgetShape.DIAMOND -> ExpressiveDiamondShape
    IconWidgetShape.PILL -> ExpressivePillShape
}

private data class WidgetGridTarget(
    val widgetId: String,
    val cellX: Int,
    val cellY: Int,
    val spanX: Int,
    val spanY: Int
)

// Frameless Widgets Page on a fixed 4-column, infinite-row INVISIBLE grid.
// Zero background containers behind widgets, zero visible grid lines during normal use,
// and scrolling stops cleanly right after the last widget!
@Composable
fun WidgetsScreen(
    state: DaylightState,
    appWidgetHost: AppWidgetHost?,
    appWidgetManager: AppWidgetManager?,
    onOpenWidgetPicker: () -> Unit,
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit,
    onUpdateWidgetBounds: (widgetId: String, cellX: Int, cellY: Int, spanX: Int, spanY: Int) -> Unit,
    onCommitWidgetLayout: (List<LauncherWidget>) -> Unit,
    onConfigureSystemWidget: (appWidgetId: Int, info: AppWidgetProviderInfo) -> Unit,
    onDeleteWidget: (LauncherWidget) -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenApp: (String) -> Unit,
    onCycleIconWidgetShape: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberExpressiveHaptics()
    val motion = LocalMotionConfig.current
    val isEditing = state.isEditingWidgets
    var selectedWidgetId by remember { mutableStateOf<String?>(null) }
    var activeGhostTarget by remember { mutableStateOf<WidgetGridTarget?>(null) }
    var previewWidgets by remember { mutableStateOf<List<LauncherWidget>?>(null) }
    var dragOriginWidgets by remember { mutableStateOf<List<LauncherWidget>?>(null) }
    var activeInteractionWidgetId by remember { mutableStateOf<String?>(null) }
    val scrollState = rememberScrollState()

    fun clearPreviewState() {
        activeGhostTarget = null
        previewWidgets = null
        dragOriginWidgets = null
        activeInteractionWidgetId = null
    }

    LaunchedEffect(isEditing) {
        if (!isEditing) {
            selectedWidgetId = null
            clearPreviewState()
        }
    }

    val cols = WIDGET_GRID_COLUMNS
    val displayWidgets = if (isEditing) (previewWidgets ?: state.widgets) else state.widgets
    val displayWidgetMap = remember(displayWidgets) { displayWidgets.associateBy { it.id } }
    val maxWidgetBottom = displayWidgets.maxOfOrNull { it.cellY + it.spanY } ?: 0
    // In normal mode: exact height up to the last widget (stops scrolling cleanly at the last widget).
    // In edit mode: show extra buffer rows underneath so users can freely drag/resize downward without clipping.
    val visibleRows = if (isEditing) {
        maxOf(maxWidgetBottom + 3, 5)
    } else {
        maxOf(maxWidgetBottom, 1)
    }
    val cellGap = 8.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 18.dp)
    ) {
        // Header row keeps consistent horizontal breathing room
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val headingColor = MaterialTheme.colorScheme.onBackground
            Text(
                text = "Widgets",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 32.sp,
                    shadow = com.daylight.hub.ui.theme.wallpaperTextShadow(headingColor, strong = true)
                ),
                color = headingColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            val selectedWidget = selectedWidgetId?.let { selId -> state.widgets.find { it.id == selId } }
            val leftTargetBg = when {
                !isEditing -> MaterialTheme.colorScheme.primary
                selectedWidget != null -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
            }
            val leftTargetFg = when {
                !isEditing -> MaterialTheme.colorScheme.onPrimary
                selectedWidget != null -> MaterialTheme.colorScheme.onError
                else -> MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.58f)
            }
            val leftBg by animateColorAsState(
                targetValue = leftTargetBg,
                animationSpec = tween(durationMillis = 150),
                label = "widgetLeftBg"
            )
            val leftFg by animateColorAsState(
                targetValue = leftTargetFg,
                animationSpec = tween(durationMillis = 150),
                label = "widgetLeftFg"
            )
            val editBg by animateColorAsState(
                targetValue = if (isEditing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                animationSpec = tween(durationMillis = 150),
                label = "widgetEditBg"
            )
            val editFg by animateColorAsState(
                targetValue = if (isEditing) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                animationSpec = tween(durationMillis = 150),
                label = "widgetEditFg"
            )
            val donePopScale = remember { Animatable(1f) }
            var wasEditing by remember { mutableStateOf(isEditing) }
            LaunchedEffect(isEditing, motion.responsiveMotion) {
                val enteredEdit = isEditing && !wasEditing
                wasEditing = isEditing
                if (enteredEdit) {
                    if (motion.responsiveMotion) {
                        donePopScale.snapTo(0.92f)
                        donePopScale.animateTo(
                            targetValue = 1.08f,
                            animationSpec = tween(durationMillis = 95, easing = FastOutSlowInEasing)
                        )
                        donePopScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    } else {
                        donePopScale.snapTo(1f)
                    }
                } else if (!isEditing && donePopScale.value != 1f) {
                    donePopScale.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
                    )
                }
            }

            // Connected split-pill pair matching the reference shape (rounded outer ends, soft flat inner seam)
            val leftShape = RoundedCornerShape(
                topStart = 21.dp,
                bottomStart = 21.dp,
                topEnd = 8.dp,
                bottomEnd = 8.dp
            )
            val rightShape = RoundedCornerShape(
                topStart = 8.dp,
                bottomStart = 8.dp,
                topEnd = 21.dp,
                bottomEnd = 21.dp
            )

            val leftEnabled = !isEditing || selectedWidget != null
            val leftInteraction = remember { MutableInteractionSource() }
            val leftPressed by leftInteraction.collectIsPressedAsState()
            val leftScale by animateFloatAsState(
                targetValue = if (leftPressed && leftEnabled) 0.92f else 1f,
                animationSpec = com.daylight.hub.ui.components.CrispMotion.pressScaleSpec(motion.responsiveMotion),
                label = "widgetLeftScale"
            )
            val rightInteraction = remember { MutableInteractionSource() }
            val rightPressed by rightInteraction.collectIsPressedAsState()
            val rightPressScale by animateFloatAsState(
                targetValue = if (rightPressed) 0.92f else 1f,
                animationSpec = com.daylight.hub.ui.components.CrispMotion.pressScaleSpec(motion.responsiveMotion),
                label = "widgetRightScale"
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                // Left split-pill: Add (+) normally, red Remove (trash) in edit mode
                Box(
                    modifier = Modifier
                        .width(52.dp)
                        .height(42.dp)
                        .graphicsLayer {
                            scaleX = leftScale
                            scaleY = leftScale
                        }
                        .clip(leftShape)
                        .background(leftBg)
                        .clickable(
                            enabled = leftEnabled,
                            interactionSource = leftInteraction,
                            indication = ripple(bounded = true, color = leftFg.copy(alpha = 0.22f))
                        ) {
                            if (isEditing) {
                                val target = selectedWidget
                                if (target != null) {
                                    haptics.confirm()
                                    selectedWidgetId = null
                                    clearPreviewState()
                                    onDeleteWidget(target)
                                }
                            } else {
                                haptics.tick()
                                onOpenWidgetPicker()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = isEditing,
                        transitionSpec = {
                            if (motion.responsiveMotion) {
                                (fadeIn(tween(140)) + scaleIn(
                                    initialScale = 0.65f,
                                    animationSpec = spring(
                                        dampingRatio = 0.6f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )) togetherWith (fadeOut(tween(90)) + scaleOut(targetScale = 0.65f))
                            } else {
                                fadeIn(tween(100)) togetherWith fadeOut(tween(80))
                            }
                        },
                        label = "widgetLeftIcon"
                    ) { editing ->
                        Icon(
                            imageVector = if (editing) Icons.Outlined.DeleteOutline else Icons.Rounded.Add,
                            contentDescription = if (editing) "Remove selected widget" else "Add widget",
                            tint = leftFg,
                            modifier = Modifier.size(if (editing) 20.dp else 21.dp)
                        )
                    }
                }

                // Right split-pill: Edit (pencil) normally, Done (check) in edit mode
                Box(
                    modifier = Modifier
                        .zIndex(1f)
                        .width(52.dp)
                        .height(42.dp)
                        .graphicsLayer {
                            val combined = donePopScale.value * rightPressScale
                            scaleX = combined
                            scaleY = combined
                        }
                        .clip(rightShape)
                        .background(editBg)
                        .clickable(
                            interactionSource = rightInteraction,
                            indication = ripple(bounded = true, color = editFg.copy(alpha = 0.22f))
                        ) {
                            haptics.tick()
                            if (isEditing) {
                                selectedWidgetId = null
                                clearPreviewState()
                                onExitEditMode()
                            } else {
                                onEnterEditMode()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = isEditing,
                        transitionSpec = {
                            if (motion.responsiveMotion) {
                                (fadeIn(tween(140)) + scaleIn(
                                    initialScale = 0.65f,
                                    animationSpec = spring(
                                        dampingRatio = 0.6f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )) togetherWith (fadeOut(tween(90)) + scaleOut(targetScale = 0.65f))
                            } else {
                                fadeIn(tween(100)) togetherWith fadeOut(tween(80))
                            }
                        },
                        label = "widgetEditIcon"
                    ) { editing ->
                        Icon(
                            imageVector = if (editing) Icons.Rounded.Check else Icons.Outlined.Edit,
                            contentDescription = if (editing) "Done editing" else "Edit widgets",
                            tint = editFg,
                            modifier = Modifier.size(if (editing) 21.dp else 19.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        AnimatedContent(
            targetState = state.widgets.isEmpty() && !isEditing,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            modifier = Modifier.fillMaxWidth().weight(1f),
            label = "widgetsEmptyOrGrid"
        ) { isEmpty ->
            if (isEmpty) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val emptyHasWall = com.daylight.hub.ui.theme.LocalHasWallpaper.current
                        val emptyBase = MaterialTheme.colorScheme.onBackground
                        val emptyTitleColor = emptyBase.copy(alpha = if (emptyHasWall) 0.94f else 0.8f)
                        val emptyBodyColor = emptyBase.copy(alpha = if (emptyHasWall) 0.82f else 0.55f)
                        Icon(
                            imageVector = Icons.Outlined.Widgets,
                            contentDescription = null,
                            tint = emptyBase.copy(alpha = if (emptyHasWall) 0.78f else 0.45f),
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No widgets added yet",
                            style = MaterialTheme.typography.titleMedium.copy(
                                shadow = com.daylight.hub.ui.theme.wallpaperTextShadow(emptyBase)
                            ),
                            color = emptyTitleColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap + to add widgets, long-press any widget to edit",
                            style = MaterialTheme.typography.bodySmall.copy(
                                shadow = com.daylight.hub.ui.theme.wallpaperTextShadow(emptyBase)
                            ),
                            color = emptyBodyColor,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                val density = LocalDensity.current
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 18.dp)
            ) {
                val cellWidth = ((maxWidth - cellGap * (cols - 1)) / cols).coerceAtLeast(48.dp)
                val cellHeight = cellWidth.coerceIn(72.dp, 102.dp)
                val gridTotalHeight = cellHeight * visibleRows + cellGap * (visibleRows - 1)
                val cellStepXPx = with(density) { (cellWidth + cellGap).toPx() }
                val cellStepYPx = with(density) { (cellHeight + cellGap).toPx() }
                val gridWidthPx = with(density) { maxWidth.toPx() }
                val gridHeightPx = with(density) { gridTotalHeight.toPx() }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(gridTotalHeight)
                ) {
                    // Keep the grid fully invisible in both normal and editing modes;
                    // mount invisible tap-to-move cell targets only while a widget is selected.
                    if (isEditing && selectedWidgetId != null) {
                        for (r in 0 until visibleRows) {
                            for (c in 0 until cols) {
                                val cellX = (cellWidth + cellGap) * c
                                val cellY = (cellHeight + cellGap) * r
                                Box(
                                    modifier = Modifier
                                        .offset(x = cellX, y = cellY)
                                        .width(cellWidth)
                                        .height(cellHeight)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            val selId = selectedWidgetId ?: return@clickable
                                            val sel = state.widgets.find { it.id == selId } ?: return@clickable
                                            val clampedSpanX = sel.spanX.coerceIn(1, cols)
                                            val targetX = c.coerceIn(0, cols - clampedSpanX)
                                            if (targetX != sel.cellX || r != sel.cellY) {
                                                val solved = solveWidgetLayout(
                                                    originalWidgets = state.widgets,
                                                    activeWidgetId = sel.id,
                                                    targetCellX = targetX,
                                                    targetCellY = r,
                                                    targetSpanX = clampedSpanX,
                                                    targetSpanY = sel.spanY,
                                                    cols = cols
                                                )
                                                if (solved != null && solved != state.widgets) {
                                                    haptics.tick()
                                                    onCommitWidgetLayout(solved)
                                                }
                                            }
                                        }
                                )
                            }
                        }
                    }

                    // Subtle snap-target preview showing where the dragged/resized widget will land
                    val ghost = if (isEditing) activeGhostTarget else null
                    androidx.compose.animation.AnimatedVisibility(
                        visible = ghost != null,
                        enter = fadeIn(tween(durationMillis = 120)),
                        exit = fadeOut(tween(durationMillis = 120)),
                        modifier = Modifier.zIndex(0.5f)
                    ) {
                        val lastGhost = remember { mutableStateOf(ghost) }
                        if (ghost != null) lastGhost.value = ghost
                        val g = lastGhost.value
                        if (g != null) {
                            val ghostSpec = if (motion.responsiveMotion) {
                                spring<Dp>(dampingRatio = 0.92f, stiffness = 560f)
                            } else {
                                tween<Dp>(durationMillis = 140, easing = FastOutSlowInEasing)
                            }
                            val gx by animateDpAsState((cellWidth + cellGap) * g.cellX, ghostSpec, label = "ghostX")
                            val gy by animateDpAsState((cellHeight + cellGap) * g.cellY, ghostSpec, label = "ghostY")
                            val gw by animateDpAsState(cellWidth * g.spanX + cellGap * (g.spanX - 1), ghostSpec, label = "ghostW")
                            val gh by animateDpAsState(cellHeight * g.spanY + cellGap * (g.spanY - 1), ghostSpec, label = "ghostH")
                            Box(
                                modifier = Modifier
                                    .offset(x = gx, y = gy)
                                    .width(gw)
                                    .height(gh)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f))
                                    .border(
                                        width = 1.5.dp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                            )
                        }
                    }

                    state.widgets.forEach { widget ->
                        key(widget.id) {
                            val itemWidget = when {
                                isEditing && activeInteractionWidgetId == widget.id ->
                                    dragOriginWidgets?.find { it.id == widget.id } ?: widget
                                isEditing -> displayWidgetMap[widget.id] ?: widget
                                else -> widget
                            }
                            GridWidgetItem(
                                widget = itemWidget,
                                state = state,
                                cols = cols,
                                cellWidth = cellWidth,
                                cellHeight = cellHeight,
                                cellGap = cellGap,
                                cellStepXPx = cellStepXPx,
                                cellStepYPx = cellStepYPx,
                                gridWidthPx = gridWidthPx,
                                gridHeightPx = gridHeightPx,
                                isEditing = isEditing,
                                isSelected = isEditing && selectedWidgetId == widget.id,
                                appWidgetHost = appWidgetHost,
                                appWidgetManager = appWidgetManager,
                                onSelect = { selectedWidgetId = widget.id },
                                onDeselect = {
                                    if (selectedWidgetId == widget.id) selectedWidgetId = null
                                    if (activeInteractionWidgetId == widget.id || activeGhostTarget?.widgetId == widget.id) {
                                        clearPreviewState()
                                    }
                                },
                                onLongPress = {
                                    if (!isEditing) onEnterEditMode()
                                },
                                onLiveTargetChanged = { target ->
                                    if (target != null) {
                                        val origin = dragOriginWidgets ?: state.widgets.also { dragOriginWidgets = it }
                                        activeInteractionWidgetId = target.widgetId
                                        val solved = solveWidgetLayout(
                                            originalWidgets = origin,
                                            activeWidgetId = target.widgetId,
                                            targetCellX = target.cellX,
                                            targetCellY = target.cellY,
                                            targetSpanX = target.spanX,
                                            targetSpanY = target.spanY,
                                            cols = cols
                                        )
                                        if (solved != null) {
                                            previewWidgets = solved
                                            activeGhostTarget = target
                                        } else {
                                            previewWidgets = origin
                                            activeGhostTarget = null
                                        }
                                    } else if (activeInteractionWidgetId == widget.id) {
                                        clearPreviewState()
                                    }
                                },
                                onCommitTarget = { target ->
                                    val origin = dragOriginWidgets ?: state.widgets
                                    val solved = solveWidgetLayout(
                                        originalWidgets = origin,
                                        activeWidgetId = target.widgetId,
                                        targetCellX = target.cellX,
                                        targetCellY = target.cellY,
                                        targetSpanX = target.spanX,
                                        targetSpanY = target.spanY,
                                        cols = cols
                                    )
                                    clearPreviewState()
                                    if (solved != null && solved != origin) {
                                        haptics.confirm()
                                        onCommitWidgetLayout(solved)
                                    }
                                },
                                onConfigureSystemWidget = onConfigureSystemWidget,
                                onDelete = {
                                    if (selectedWidgetId == widget.id) selectedWidgetId = null
                                    clearPreviewState()
                                    onDeleteWidget(widget)
                                },
                                onOpenDiscover = onOpenDiscover,
                                onOpenApp = onOpenApp,
                                onCycleIconShape = { onCycleIconWidgetShape(widget.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GridWidgetItem(
    widget: LauncherWidget,
    state: DaylightState,
    cols: Int,
    cellWidth: Dp,
    cellHeight: Dp,
    cellGap: Dp,
    cellStepXPx: Float,
    cellStepYPx: Float,
    gridWidthPx: Float,
    gridHeightPx: Float,
    isEditing: Boolean,
    isSelected: Boolean,
    appWidgetHost: AppWidgetHost?,
    appWidgetManager: AppWidgetManager?,
    onSelect: () -> Unit,
    onDeselect: () -> Unit,
    onLongPress: () -> Unit,
    onLiveTargetChanged: (WidgetGridTarget?) -> Unit,
    onCommitTarget: (WidgetGridTarget) -> Unit,
    onConfigureSystemWidget: (appWidgetId: Int, info: AppWidgetProviderInfo) -> Unit,
    onDelete: () -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenApp: (String) -> Unit,
    onCycleIconShape: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val motion = LocalMotionConfig.current
    val scope = rememberCoroutineScope()
    val haptics = rememberExpressiveHaptics()

    val info = remember(widget.appWidgetId, appWidgetManager) {
        if (widget.appWidgetId != -1 && appWidgetManager != null) {
            runCatching { appWidgetManager.getAppWidgetInfo(widget.appWidgetId) }.getOrNull()
        } else null
    }
    val hasAppSettings = remember(info) { isWidgetConfigurable(info) }
    val cellWidthDpInt = cellWidth.value.toInt().coerceAtLeast(48)
    val cellHeightDpInt = cellHeight.value.toInt().coerceAtLeast(48)
    val cellGapDpInt = cellGap.value.toInt().coerceAtLeast(0)
    val resizeConstraints = remember(info, widget.isExpressiveTileWidget, cellWidthDpInt, cellHeightDpInt, cellGapDpInt, context) {
        when {
            info != null -> com.daylight.hub.data.DeviceHelper.widgetResizeConstraints(
                context = context,
                info = info,
                cellWidthDp = cellWidthDpInt,
                cellHeightDp = cellHeightDpInt,
                gapDp = cellGapDpInt
            )
            widget.isExpressiveTileWidget -> com.daylight.hub.data.DeviceHelper.WidgetResizeConstraints(
                canResizeHorizontal = true,
                canResizeVertical = true,
                minSpanX = 1,
                minSpanY = 1,
                maxSpanX = cols,
                maxSpanY = 4
            )
            else -> com.daylight.hub.data.DeviceHelper.WidgetResizeConstraints(
                canResizeHorizontal = true,
                canResizeVertical = true,
                minSpanX = 1,
                minSpanY = 1,
                maxSpanX = cols,
                maxSpanY = 12
            )
        }
    }

    var dragX by remember(widget.id) { mutableFloatStateOf(0f) }
    var dragY by remember(widget.id) { mutableFloatStateOf(0f) }
    var resizeDx by remember(widget.id) { mutableFloatStateOf(0f) }
    var resizeDy by remember(widget.id) { mutableFloatStateOf(0f) }
    var isDraggingMove by remember(widget.id) { mutableStateOf(false) }
    var isResizing by remember(widget.id) { mutableStateOf(false) }
    var overlayCoords by remember(widget.id) { mutableStateOf<LayoutCoordinates?>(null) }
    var resizeHandleCoords by remember(widget.id) { mutableStateOf<LayoutCoordinates?>(null) }

    val baseSpanX = widget.spanX.coerceIn(1, cols)
    val baseSpanY = widget.spanY.coerceAtLeast(1)
    val baseCellX = widget.cellX.coerceIn(0, cols - baseSpanX)
    val baseCellY = widget.cellY.coerceAtLeast(0)

    val maxAllowedSpanX = minOf(resizeConstraints.maxSpanX, cols - baseCellX).coerceAtLeast(1)
    val minAllowedSpanX = resizeConstraints.minSpanX.coerceIn(1, maxAllowedSpanX)
    val maxAllowedSpanY = resizeConstraints.maxSpanY.coerceAtLeast(1)
    val minAllowedSpanY = resizeConstraints.minSpanY.coerceIn(1, maxAllowedSpanY)

    val liveSpanX = if (isResizing && resizeConstraints.canResizeHorizontal && cellStepXPx > 1f) {
        (baseSpanX + (resizeDx / cellStepXPx).roundToInt()).coerceIn(minAllowedSpanX, maxAllowedSpanX)
    } else baseSpanX
    val liveSpanY = if (isResizing && resizeConstraints.canResizeVertical && cellStepYPx > 1f) {
        (baseSpanY + (resizeDy / cellStepYPx).roundToInt()).coerceIn(minAllowedSpanY, maxAllowedSpanY)
    } else baseSpanY

    val liveCellX = if (isDraggingMove && cellStepXPx > 1f) {
        (baseCellX + (dragX / cellStepXPx).roundToInt()).coerceIn(0, cols - baseSpanX)
    } else baseCellX
    val liveCellY = if (isDraggingMove && cellStepYPx > 1f) {
        (baseCellY + (dragY / cellStepYPx).roundToInt()).coerceAtLeast(0)
    } else baseCellY

    // Ensure interaction states clear cleanly if deselected or edit mode exits
    val currentOnLiveTargetChanged by rememberUpdatedState(onLiveTargetChanged)
    LaunchedEffect(isEditing, isSelected) {
        if (!isEditing || !isSelected) {
            isDraggingMove = false
            isResizing = false
            dragX = 0f
            dragY = 0f
            resizeDx = 0f
            resizeDy = 0f
            currentOnLiveTargetChanged(null)
        }
    }

    LaunchedEffect(isEditing, isSelected, isDraggingMove, isResizing, liveCellX, liveCellY, liveSpanX, liveSpanY) {
        if (isEditing && isSelected && (isDraggingMove || isResizing)) {
            currentOnLiveTargetChanged(
                WidgetGridTarget(widget.id, liveCellX, liveCellY, liveSpanX, liveSpanY)
            )
        } else {
            currentOnLiveTargetChanged(null)
        }
    }

    val baseXPx = with(density) { ((cellWidth + cellGap) * baseCellX).toPx() }
    val baseYPx = with(density) { ((cellHeight + cellGap) * baseCellY).toPx() }
    val targetWidthDp = cellWidth * liveSpanX + cellGap * (liveSpanX - 1)
    val targetHeightDp = cellHeight * liveSpanY + cellGap * (liveSpanY - 1)
    val baseWidthPx = with(density) { (cellWidth * baseSpanX + cellGap * (baseSpanX - 1)).toPx() }
    val baseHeightPx = with(density) { (cellHeight * baseSpanY + cellGap * (baseSpanY - 1)).toPx() }

    // Smooth non-bouncy GPU translation for moving and repositioning widgets
    val posX = remember(widget.id) { Animatable(baseXPx) }
    val posY = remember(widget.id) { Animatable(baseYPx) }
    val lastMetrics = remember(widget.id) { floatArrayOf(0f, 0f, 0f) } // initialized, stepX, stepY

    LaunchedEffect(baseXPx, baseYPx, cellStepXPx, cellStepYPx, isDraggingMove, motion.responsiveMotion) {
        val initialized = lastMetrics[0] == 1f
        val metricsChanged = lastMetrics[1] != cellStepXPx || lastMetrics[2] != cellStepYPx
        lastMetrics[0] = 1f
        lastMetrics[1] = cellStepXPx
        lastMetrics[2] = cellStepYPx
        if (!initialized || (metricsChanged && !isDraggingMove)) {
            posX.snapTo(baseXPx)
            posY.snapTo(baseYPx)
        } else if (!isDraggingMove) {
            val moveSpec = if (motion.responsiveMotion) {
                spring<Float>(dampingRatio = 0.92f, stiffness = 480f)
            } else {
                tween<Float>(durationMillis = 160, easing = FastOutSlowInEasing)
            }
            launch { posX.animateTo(baseXPx, moveSpec) }
            launch { posY.animateTo(baseYPx, moveSpec) }
        }
    }

    val sizeSpec = if (motion.responsiveMotion) {
        spring<Dp>(dampingRatio = 0.92f, stiffness = 540f)
    } else {
        tween<Dp>(durationMillis = 160, easing = FastOutSlowInEasing)
    }
    val animatedWidthDp by animateDpAsState(targetValue = targetWidthDp, animationSpec = sizeSpec, label = "widgetWidth")
    val animatedHeightDp by animateDpAsState(targetValue = targetHeightDp, animationSpec = sizeSpec, label = "widgetHeight")

    // Subtle pickup/release feedback (no heavy shadows, no excessive scale, no bounce)
    val pickupScale by animateFloatAsState(
        targetValue = when {
            isDraggingMove -> 1.022f
            isResizing -> 1.012f
            else -> 1f
        },
        animationSpec = if (motion.responsiveMotion) {
            spring(dampingRatio = 0.9f, stiffness = 620f)
        } else {
            tween(durationMillis = 110)
        },
        label = "widgetPickupScale"
    )
    val pickupAlpha by animateFloatAsState(
        targetValue = when {
            isDraggingMove -> 0.94f
            isResizing -> 0.96f
            else -> 1f
        },
        animationSpec = tween(durationMillis = if (motion.responsiveMotion) 140 else 90),
        label = "widgetPickupAlpha"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isEditing && isSelected) 2.dp else 1.dp,
        animationSpec = tween(durationMillis = 150),
        label = "widgetBorderWidth"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isEditing && isSelected -> MaterialTheme.colorScheme.primary
            isEditing -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 150),
        label = "widgetBorderColor"
    )

    // Latest refs for long-lived gesture coroutines
    val currentOnDeselect by rememberUpdatedState(onDeselect)
    val currentBaseCellX by rememberUpdatedState(baseCellX)
    val currentBaseCellY by rememberUpdatedState(baseCellY)
    val currentBaseSpanX by rememberUpdatedState(baseSpanX)
    val currentBaseSpanY by rememberUpdatedState(baseSpanY)
    val currentBaseXPx by rememberUpdatedState(baseXPx)
    val currentBaseYPx by rememberUpdatedState(baseYPx)
    val currentCellStepXPx by rememberUpdatedState(cellStepXPx)
    val currentCellStepYPx by rememberUpdatedState(cellStepYPx)
    val currentMaxXPosPx by rememberUpdatedState((gridWidthPx - baseWidthPx).coerceAtLeast(0f))
    val currentMaxYPosPx by rememberUpdatedState((gridHeightPx - baseHeightPx).coerceAtLeast(0f))
    val currentMinAllowedSpanX by rememberUpdatedState(minAllowedSpanX)
    val currentMaxAllowedSpanX by rememberUpdatedState(maxAllowedSpanX)
    val currentMinAllowedSpanY by rememberUpdatedState(minAllowedSpanY)
    val currentMaxAllowedSpanY by rememberUpdatedState(maxAllowedSpanY)
    val currentOnCommitTarget by rememberUpdatedState(onCommitTarget)

    Box(
        modifier = Modifier
            .zIndex(if (isDraggingMove || isResizing) 12f else if (isSelected) 6f else 1f)
            .graphicsLayer {
                translationX = if (isDraggingMove) baseXPx + dragX else posX.value
                translationY = if (isDraggingMove) baseYPx + dragY else posY.value
                scaleX = pickupScale
                scaleY = pickupScale
                alpha = pickupAlpha
            }
            .width(animatedWidthDp)
            .height(animatedHeightDp)
            .then(
                if (borderColor.alpha > 0.01f) {
                    Modifier.border(
                        width = borderWidth,
                        color = borderColor,
                        shape = RoundedCornerShape(16.dp)
                    )
                } else Modifier
            )
            .then(
                if (!isEditing) {
                    Modifier.combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            val iconPkg = widget.iconPackage
                            val scId = widget.shortcutId
                            if (!iconPkg.isNullOrBlank() && !scId.isNullOrBlank()) {
                                haptics.tick()
                                val launched = DeviceHelper.launchAppShortcut(
                                    context,
                                    AppShortcutItem(id = scId, packageName = iconPkg, label = widget.title)
                                )
                                if (!launched) onOpenApp(iconPkg)
                            } else if (!iconPkg.isNullOrBlank()) {
                                haptics.tick()
                                onOpenApp(iconPkg)
                            } else if (widget.appWidgetId == -1) {
                                haptics.tick()
                                onOpenDiscover()
                            }
                        },
                        onLongClick = {
                            haptics.longPress()
                            onLongPress()
                        }
                    )
                } else Modifier
            )
    ) {
        // Widgets sit 2dp inside their allocated grid border, with zero extra launcher background or card framing.
        if (widget.isExpressiveTileWidget && widget.iconPackage != null) {
            val extra = LocalDaylightColors.current
            val appPkg = widget.iconPackage
            val scId = widget.shortcutId
            val isShortcut = widget.isShortcutWidget && scId != null
            val fallbackIconBmp = remember(state.priorityIconMap, state.installedApps, appPkg) {
                state.priorityIconMap[appPkg]
                    ?: state.installedApps.find { it.packageName == appPkg }?.iconBitmap
            }
            var shortcutIconBmp by remember(appPkg, scId) { mutableStateOf<ImageBitmap?>(null) }
            LaunchedEffect(appPkg, scId, isShortcut) {
                if (isShortcut && scId != null) {
                    shortcutIconBmp = withContext(Dispatchers.IO) {
                        DeviceHelper.loadSingleShortcutIcon(context, appPkg, scId)
                    }
                } else {
                    shortcutIconBmp = null
                }
            }
            val displayBmp = if (isShortcut) (shortcutIconBmp ?: fallbackIconBmp) else fallbackIconBmp
            val expressiveShape = remember(widget.iconShape) { shapeForIconWidget(widget.iconShape) }
            val shapePop = remember(widget.id) { Animatable(1f) }
            val lastShapeRef = remember(widget.id) { mutableStateOf(widget.iconShape) }
            LaunchedEffect(widget.iconShape) {
                if (lastShapeRef.value != widget.iconShape) {
                    lastShapeRef.value = widget.iconShape
                    if (motion.responsiveMotion) {
                        shapePop.snapTo(0.86f)
                        shapePop.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    } else {
                        shapePop.snapTo(1f)
                    }
                }
            }
            val badgeBg = if (isShortcut && displayBmp == null) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                extra.toggleInactiveBg
            }
            val badgeFg = if (isShortcut && displayBmp == null) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                extra.toggleInactiveIcon
            }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(WIDGET_BORDER_INSET),
                contentAlignment = Alignment.Center
            ) {
                if (isShortcut && liveSpanX >= 2) {
                    val side = (maxHeight * 0.80f).coerceIn(32.dp, 68.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        val badgeMod = if (widget.iconShape == IconWidgetShape.PILL) {
                            Modifier.width(side * 1.16f).height(side * 0.82f)
                        } else {
                            Modifier.size(side)
                        }
                        Box(
                            modifier = badgeMod
                                .graphicsLayer {
                                    scaleX = shapePop.value
                                    scaleY = shapePop.value
                                }
                                .clip(expressiveShape)
                                .background(badgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.animation.Crossfade(
                                targetState = displayBmp,
                                animationSpec = tween(160),
                                label = "shortcutWidgetBmp"
                            ) { bmp ->
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = widget.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = widget.title.take(1).uppercase(),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = badgeFg
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        val widgetTitleColor = MaterialTheme.colorScheme.onBackground
                        Text(
                            text = widget.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                shadow = com.daylight.hub.ui.theme.wallpaperTextShadow(widgetTitleColor)
                            ),
                            color = widgetTitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    val badgeModifier = if (widget.iconShape == IconWidgetShape.PILL) {
                        Modifier
                            .width(maxWidth * 0.92f)
                            .height(maxHeight * 0.88f)
                    } else {
                        val side = minOf(maxWidth, maxHeight) * 0.90f
                        Modifier.size(side)
                    }
                    Box(
                        modifier = badgeModifier
                            .graphicsLayer {
                                scaleX = shapePop.value
                                scaleY = shapePop.value
                            }
                            .clip(expressiveShape)
                            .background(badgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.animation.Crossfade(
                            targetState = displayBmp,
                            animationSpec = tween(160),
                            label = "iconWidgetBmp"
                        ) { bmp ->
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = widget.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = widget.title.take(1).uppercase(),
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = badgeFg
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (widget.appWidgetId != -1 && appWidgetHost != null && appWidgetManager != null) {
            if (info != null) {
                val innerInset = WIDGET_BORDER_INSET
                // Use target snapped dimensions so updateAppWidgetSize runs once per cell change, not per animation frame
                val wInt = (targetWidthDp - innerInset * 2).value.toInt().coerceAtLeast(36)
                val hInt = (targetHeightDp - innerInset * 2).value.toInt().coerceAtLeast(36)
                val currentOnLongPress by rememberUpdatedState(onLongPress)
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerInset),
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            setPadding(0, 0, 0, 0)
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            runCatching {
                                val hostView = appWidgetHost.createView(context, widget.appWidgetId, info)
                                hostView.setAppWidget(widget.appWidgetId, info)
                                hostView.setPadding(0, 0, 0, 0)
                                hostView.layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                if (hostView is LongPressAppWidgetHostView) {
                                    hostView.blockWidgetTouches = isEditing
                                    hostView.hapticsEnabled = motion.hapticsEnabled
                                    hostView.onWidgetLongPress = { currentOnLongPress() }
                                }
                                addView(hostView)
                                applyWidgetHostSize(hostView, wInt, hInt)
                            }
                            tag = "${widget.appWidgetId}|${wInt}x$hInt"
                        }
                    },
                    update = { container ->
                        val newTag = "${widget.appWidgetId}|${wInt}x$hInt"
                        val existing = container.getChildAt(0) as? AppWidgetHostView
                        if (existing != null) {
                            if (existing is LongPressAppWidgetHostView) {
                                existing.blockWidgetTouches = isEditing
                                existing.hapticsEnabled = motion.hapticsEnabled
                                existing.onWidgetLongPress = { currentOnLongPress() }
                            }
                            if (container.tag != newTag) {
                                applyWidgetHostSize(existing, wInt, hInt)
                                container.tag = newTag
                            }
                        } else {
                            container.removeAllViews()
                            runCatching {
                                val hostView = appWidgetHost.createView(context, widget.appWidgetId, info)
                                hostView.setAppWidget(widget.appWidgetId, info)
                                hostView.setPadding(0, 0, 0, 0)
                                hostView.layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                if (hostView is LongPressAppWidgetHostView) {
                                    hostView.blockWidgetTouches = isEditing
                                    hostView.hapticsEnabled = motion.hapticsEnabled
                                    hostView.onWidgetLongPress = { currentOnLongPress() }
                                }
                                container.addView(hostView)
                                applyWidgetHostSize(hostView, wInt, hInt)
                            }
                            container.tag = newTag
                        }
                    }
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(WIDGET_BORDER_INSET),
                    contentAlignment = Alignment.Center
                ) {
                    val unavailableHasWall = com.daylight.hub.ui.theme.LocalHasWallpaper.current
                val unavailableBase = MaterialTheme.colorScheme.onBackground
                Text(
                    text = "Widget unavailable",
                    style = MaterialTheme.typography.bodySmall.copy(
                        shadow = com.daylight.hub.ui.theme.wallpaperTextShadow(unavailableBase)
                    ),
                    color = unavailableBase.copy(alpha = if (unavailableHasWall) 0.84f else 0.6f),
                    textAlign = TextAlign.Center
                )
                }
            }
        } else {
            // Built-in Discover Links widget — frameless directly on the wallpaper
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(WIDGET_BORDER_INSET)
                    .padding(horizontal = if (liveSpanX >= 2) 6.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (liveSpanX >= 2) Arrangement.Start else Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Explore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(21.dp)
                    )
                }
                AnimatedVisibility(
                    visible = liveSpanX >= 2,
                    enter = fadeIn(tween(150)) + androidx.compose.animation.expandHorizontally(),
                    exit = fadeOut(tween(110)) + androidx.compose.animation.shrinkHorizontally()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            val siteCount = state.discoverSites.size
                            val discoverWidgetBase = MaterialTheme.colorScheme.onBackground
                            val discoverWidgetHasWall = com.daylight.hub.ui.theme.LocalHasWallpaper.current
                            val discoverWidgetShadow = com.daylight.hub.ui.theme.wallpaperTextShadow(discoverWidgetBase)
                            Text(
                                text = if (siteCount == 1) "1 website" else "$siteCount websites",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    shadow = discoverWidgetShadow
                                ),
                                color = discoverWidgetBase,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${state.offlineFaviconCount} icons offline",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    shadow = discoverWidgetShadow
                                ),
                                color = discoverWidgetBase.copy(alpha = if (discoverWidgetHasWall) 0.86f else 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Touch-intercept layer ONLY in Edit Mode so widgets never swallow taps/scrolls.
        // - Unselected widgets: tap-only (NO drag detector), so vertical scrolling passes right through!
        // - Selected widget: clean tap cycles shape for icon widgets (deselects others); drag moves smoothly.
        val currentIsIconWidget by rememberUpdatedState(widget.isExpressiveTileWidget)
        val currentOnCycleIconShape by rememberUpdatedState(onCycleIconShape)
        if (isEditing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { overlayCoords = it }
                    .then(
                        if (!isSelected) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptics.tick()
                                onSelect()
                            }
                        } else {
                            Modifier.pointerInput(widget.id) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = true)
                                    val startCoords = overlayCoords
                                    val startRoot = startCoords?.takeIf { it.isAttached }?.localToRoot(down.position)
                                    var dragged = false
                                    var latestDragX = 0f
                                    var latestDragY = 0f
                                    val originCellX = currentBaseCellX
                                    val originCellY = currentBaseCellY
                                    val originSpanX = currentBaseSpanX
                                    val originSpanY = currentBaseSpanY
                                    val originPxX = currentBaseXPx
                                    val originPxY = currentBaseYPx
                                    val stepX = currentCellStepXPx
                                    val stepY = currentCellStepYPx
                                    val slop = viewConfiguration.touchSlop

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) {
                                            if (dragged) {
                                                val nextX = if (stepX > 1f) {
                                                    (originCellX + (latestDragX / stepX).roundToInt()).coerceIn(0, cols - originSpanX)
                                                } else originCellX
                                                val nextY = if (stepY > 1f) {
                                                    (originCellY + (latestDragY / stepY).roundToInt()).coerceAtLeast(0)
                                                } else originCellY
                                                val dropPxX = originPxX + latestDragX
                                                val dropPxY = originPxY + latestDragY
                                                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                                    posX.snapTo(dropPxX)
                                                    posY.snapTo(dropPxY)
                                                }
                                                dragged = false
                                                isDraggingMove = false
                                                dragX = 0f
                                                dragY = 0f
                                                if (nextX != originCellX || nextY != originCellY) {
                                                    currentOnCommitTarget(
                                                        WidgetGridTarget(widget.id, nextX, nextY, originSpanX, originSpanY)
                                                    )
                                                } else {
                                                    currentOnLiveTargetChanged(null)
                                                }
                                                change.consume()
                                            } else if (!change.isConsumed) {
                                                haptics.tick()
                                                if (currentIsIconWidget) {
                                                    currentOnCycleIconShape()
                                                } else {
                                                    currentOnDeselect()
                                                }
                                            }
                                            break
                                        }

                                        if (change.isConsumed && !dragged) {
                                            break
                                        }

                                        val currentCoords = overlayCoords
                                        val currRoot = if (startRoot != null && currentCoords != null && currentCoords.isAttached) {
                                            currentCoords.localToRoot(change.position)
                                        } else null
                                        val dx = if (currRoot != null && startRoot != null) currRoot.x - startRoot.x else 0f
                                        val dy = if (currRoot != null && startRoot != null) currRoot.y - startRoot.y else 0f

                                        if (!dragged && hypot(dx, dy) > slop) {
                                            dragged = true
                                            isDraggingMove = true
                                            haptics.tick()
                                        }

                                        if (dragged) {
                                            val minDx = -originPxX
                                            val maxDx = (currentMaxXPosPx - originPxX).coerceAtLeast(minDx)
                                            val minDy = -originPxY
                                            val maxDy = (currentMaxYPosPx - originPxY).coerceAtLeast(minDy)
                                            latestDragX = dx.coerceIn(minDx, maxDx)
                                            latestDragY = dy.coerceIn(minDy, maxDy)
                                            dragX = latestDragX
                                            dragY = latestDragY
                                            change.consume()
                                        }
                                    }

                                    if (dragged) {
                                        val cancelPxX = originPxX + latestDragX
                                        val cancelPxY = originPxY + latestDragY
                                        scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                            posX.snapTo(cancelPxX)
                                            posY.snapTo(cancelPxY)
                                        }
                                        isDraggingMove = false
                                        dragX = 0f
                                        dragY = 0f
                                        currentOnLiveTargetChanged(null)
                                    }
                                }
                            }
                        }
                    )
            )
        }

        // Selection badges and controls
        val isTightCell = liveSpanX == 1
        val isTinyCell = liveSpanX == 1 && liveSpanY == 1
        val btnSize = if (isTightCell) 24.dp else 28.dp
        val btnIconSize = if (isTightCell) 13.dp else 15.dp

        // Compact size badge (e.g. "2×2", "4×2"); hidden on 1×1 so action icons have breathing room
        AnimatedVisibility(
            visible = isEditing && isSelected && !isTinyCell,
            enter = fadeIn(tween(durationMillis = 130)) + scaleIn(initialScale = 0.7f),
            exit = fadeOut(tween(durationMillis = 100)) + scaleOut(targetScale = 0.7f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .zIndex(2f)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(if (isTightCell) 4.dp else 6.dp)
            ) {
                Text(
                    text = "${liveSpanX}×${liveSpanY}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (isTightCell) 9.5.sp else 10.5.sp
                    ),
                    modifier = Modifier.padding(horizontal = if (isTightCell) 6.dp else 8.dp, vertical = 2.dp)
                )
            }
        }

        // Top-right actions:
        // Show app-native widget settings icon ONLY if the widget provider actually has configurable settings!
        // Widget removal is now handled by the red Remove button in the Widgets header.
        AnimatedVisibility(
            visible = isEditing && isSelected && !isDraggingMove && !isResizing && hasAppSettings && info != null,
            enter = fadeIn(tween(durationMillis = 130)) + scaleIn(initialScale = 0.7f),
            exit = fadeOut(tween(durationMillis = 100)) + scaleOut(targetScale = 0.7f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .zIndex(2f)
        ) {
            Box(
                modifier = Modifier
                    .padding(if (isTightCell) 3.dp else 4.dp)
                    .size(btnSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(enabled = isSelected) {
                        if (!isSelected) return@clickable
                        val cfgInfo = info ?: return@clickable
                        haptics.tick()
                        onConfigureSystemWidget(widget.appWidgetId, cfgInfo)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Widget settings",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(btnIconSize)
                )
            }
        }

        // Draggable bottom-right corner handle for resizing (only shown if provider allows resizing!)
        AnimatedVisibility(
            visible = isEditing && isSelected && !isDraggingMove &&
                (resizeConstraints.canResizeHorizontal || resizeConstraints.canResizeVertical),
            enter = fadeIn(tween(durationMillis = 130)) + scaleIn(initialScale = 0.7f),
            exit = fadeOut(tween(durationMillis = 100)) + scaleOut(targetScale = 0.7f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .zIndex(2f)
        ) {
            Box(
                modifier = Modifier
                    .padding(if (isTightCell) 3.dp else 4.dp)
                    .size(if (isTightCell) 26.dp else 30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .onGloballyPositioned { resizeHandleCoords = it }
                    .pointerInput(widget.id, resizeConstraints) {
                        awaitEachGesture {
                            if (!isSelected) return@awaitEachGesture
                            val down = awaitFirstDown(requireUnconsumed = true)
                            down.consume()
                            val startCoords = resizeHandleCoords
                            val startRoot = startCoords?.takeIf { it.isAttached }?.localToRoot(down.position)
                            val originCellX = currentBaseCellX
                            val originCellY = currentBaseCellY
                            val originSpanX = currentBaseSpanX
                            val originSpanY = currentBaseSpanY
                            val minW = currentMinAllowedSpanX
                            val maxW = currentMaxAllowedSpanX
                            val minH = currentMinAllowedSpanY
                            val maxH = currentMaxAllowedSpanY
                            val stepX = currentCellStepXPx
                            val stepY = currentCellStepYPx
                            var latestDx = 0f
                            var latestDy = 0f
                            var completed = false

                            isResizing = true
                            resizeDx = 0f
                            resizeDy = 0f
                            haptics.tick()
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    change.consume()
                                    if (!change.pressed) break

                                    val currentCoords = resizeHandleCoords
                                    val currRoot = if (startRoot != null && currentCoords != null && currentCoords.isAttached) {
                                        currentCoords.localToRoot(change.position)
                                    } else null
                                    if (currRoot != null && startRoot != null) {
                                        latestDx = if (resizeConstraints.canResizeHorizontal) currRoot.x - startRoot.x else 0f
                                        latestDy = if (resizeConstraints.canResizeVertical) currRoot.y - startRoot.y else 0f
                                        resizeDx = latestDx
                                        resizeDy = latestDy
                                    }
                                }
                                completed = true
                            } finally {
                                isResizing = false
                                resizeDx = 0f
                                resizeDy = 0f
                                if (completed) {
                                    val nextW = if (resizeConstraints.canResizeHorizontal && stepX > 1f) {
                                        (originSpanX + (latestDx / stepX).roundToInt()).coerceIn(minW, maxW)
                                    } else originSpanX
                                    val nextH = if (resizeConstraints.canResizeVertical && stepY > 1f) {
                                        (originSpanY + (latestDy / stepY).roundToInt()).coerceIn(minH, maxH)
                                    } else originSpanY
                                    if (nextW != originSpanX || nextH != originSpanY) {
                                        currentOnCommitTarget(
                                            WidgetGridTarget(widget.id, originCellX, originCellY, nextW, nextH)
                                        )
                                    } else {
                                        currentOnLiveTargetChanged(null)
                                    }
                                } else {
                                    currentOnLiveTargetChanged(null)
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenInFull,
                    contentDescription = "Drag to resize widget",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
