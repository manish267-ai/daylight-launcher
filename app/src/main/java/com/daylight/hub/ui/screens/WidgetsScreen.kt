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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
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
import com.daylight.hub.data.DaylightState
import com.daylight.hub.data.LauncherWidget
import com.daylight.hub.ui.components.ExpressivePillButton
import com.daylight.hub.ui.components.LongPressAppWidgetHostView
import com.daylight.hub.ui.components.rememberExpressiveHaptics
import kotlin.math.roundToInt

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
    onConfigureSystemWidget: (appWidgetId: Int, info: AppWidgetProviderInfo) -> Unit,
    onDeleteWidget: (LauncherWidget) -> Unit,
    onOpenDiscover: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberExpressiveHaptics()
    val isEditing = state.isEditingWidgets
    var selectedWidgetId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isEditing) {
        if (!isEditing) selectedWidgetId = null
        else if (selectedWidgetId == null) selectedWidgetId = state.widgets.firstOrNull()?.id
    }

    val cols = WIDGET_GRID_COLUMNS
    val maxWidgetBottom = state.widgets.maxOfOrNull { it.cellY + it.spanY } ?: 0
    // In normal mode: exact height up to the last widget (stops scrolling cleanly at the last widget).
    // In edit mode: show extra buffer rows underneath so users can freely drag/resize downward infinitely!
    val visibleRows = if (isEditing) {
        maxOf(maxWidgetBottom + 3, 5)
    } else {
        maxOf(maxWidgetBottom, 1)
    }
    val cellGap = 8.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .then(if (isEditing) Modifier else Modifier.verticalScroll(rememberScrollState()))
            .statusBarsPadding()
            .padding(top = 18.dp, bottom = 18.dp)
    ) {
        // Header row keeps consistent horizontal breathing room
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Widgets",
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 32.sp),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isEditing) {
                    ExpressivePillButton(
                        text = "Done",
                        leadingIcon = Icons.Rounded.Check,
                        onClick = {
                            selectedWidgetId = null
                            onExitEditMode()
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    )
                } else {
                    IconButton(
                        onClick = {
                            haptics.tick()
                            onEnterEditMode()
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit widgets",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    ExpressivePillButton(
                        text = "Add",
                        leadingIcon = Icons.Rounded.Add,
                        onClick = onOpenWidgetPicker,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (state.widgets.isEmpty() && !isEditing) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp, horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.Widgets,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f),
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "No widgets added yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tap + to add widgets, long-press any widget to edit",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val density = LocalDensity.current
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .then(if (isEditing) Modifier.weight(1f).verticalScroll(rememberScrollState()) else Modifier)
            ) {
                val cellWidth = ((maxWidth - cellGap * (cols - 1)) / cols).coerceAtLeast(48.dp)
                val cellHeight = cellWidth.coerceIn(72.dp, 102.dp)
                val gridTotalHeight = cellHeight * visibleRows + cellGap * (visibleRows - 1)
                val cellStepXPx = with(density) { (cellWidth + cellGap).toPx() }
                val cellStepYPx = with(density) { (cellHeight + cellGap).toPx() }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(gridTotalHeight)
                ) {
                    // Invisible during normal use; subtle guide cells appear ONLY while editing!
                    if (isEditing) {
                        for (r in 0 until visibleRows) {
                            for (c in 0 until cols) {
                                val cellX = (cellWidth + cellGap) * c
                                val cellY = (cellHeight + cellGap) * r
                                Box(
                                    modifier = Modifier
                                        .offset(x = cellX, y = cellY)
                                        .width(cellWidth)
                                        .height(cellHeight)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            val selId = selectedWidgetId ?: return@clickable
                                            val sel = state.widgets.find { it.id == selId } ?: return@clickable
                                            val clampedSpanX = sel.spanX.coerceIn(1, cols)
                                            val targetX = c.coerceIn(0, cols - clampedSpanX)
                                            haptics.tick()
                                            onUpdateWidgetBounds(sel.id, targetX, r, clampedSpanX, sel.spanY)
                                        }
                                )
                            }
                        }
                    }

                    state.widgets.forEach { widget ->
                        key(widget.id) {
                            GridWidgetItem(
                                widget = widget,
                                state = state,
                                cols = cols,
                                cellWidth = cellWidth,
                                cellHeight = cellHeight,
                                cellGap = cellGap,
                                cellStepXPx = cellStepXPx,
                                cellStepYPx = cellStepYPx,
                                isEditing = isEditing,
                                isSelected = isEditing && selectedWidgetId == widget.id,
                                appWidgetHost = appWidgetHost,
                                appWidgetManager = appWidgetManager,
                                onSelect = { selectedWidgetId = widget.id },
                                onLongPress = {
                                    selectedWidgetId = widget.id
                                    if (!isEditing) onEnterEditMode()
                                },
                                onBoundsChanged = { newX, newY, newW, newH ->
                                    onUpdateWidgetBounds(widget.id, newX, newY, newW, newH)
                                },
                                onConfigureSystemWidget = onConfigureSystemWidget,
                                onDelete = {
                                    if (selectedWidgetId == widget.id) selectedWidgetId = null
                                    onDeleteWidget(widget)
                                },
                                onOpenDiscover = onOpenDiscover
                            )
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
    isEditing: Boolean,
    isSelected: Boolean,
    appWidgetHost: AppWidgetHost?,
    appWidgetManager: AppWidgetManager?,
    onSelect: () -> Unit,
    onLongPress: () -> Unit,
    onBoundsChanged: (cellX: Int, cellY: Int, spanX: Int, spanY: Int) -> Unit,
    onConfigureSystemWidget: (appWidgetId: Int, info: AppWidgetProviderInfo) -> Unit,
    onDelete: () -> Unit,
    onOpenDiscover: () -> Unit
) {
    val context = LocalContext.current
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
    val resizeConstraints = remember(info, cellWidthDpInt, cellHeightDpInt, cellGapDpInt, context) {
        if (info != null) {
            com.daylight.hub.data.DeviceHelper.widgetResizeConstraints(
                context = context,
                info = info,
                cellWidthDp = cellWidthDpInt,
                cellHeightDp = cellHeightDpInt,
                gapDp = cellGapDpInt
            )
        } else {
            // Built-in Discover Links card can resize freely
            com.daylight.hub.data.DeviceHelper.WidgetResizeConstraints(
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

    val xDp = (cellWidth + cellGap) * liveCellX
    val yDp = (cellHeight + cellGap) * liveCellY
    val widthDp = cellWidth * liveSpanX + cellGap * (liveSpanX - 1)
    val heightDp = cellHeight * liveSpanY + cellGap * (liveSpanY - 1)

    Box(
        modifier = Modifier
            .offset(x = xDp, y = yDp)
            .width(widthDp)
            .height(heightDp)
            .zIndex(if (isDraggingMove || isResizing || isSelected) 10f else 1f)
            .then(
                if (isEditing && isSelected) {
                    Modifier.border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(16.dp)
                    )
                } else if (isEditing) {
                    Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(16.dp)
                    )
                } else Modifier
            )
            .combinedClickable(
                onClick = {
                    if (isEditing) {
                        haptics.tick()
                        onSelect()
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
            .then(
                if (isEditing) {
                    Modifier.pointerInput(widget.id, baseCellX, baseCellY, baseSpanX, baseSpanY, cellStepXPx, cellStepYPx) {
                        detectDragGestures(
                            onDragStart = {
                                onSelect()
                                isDraggingMove = true
                                dragX = 0f
                                dragY = 0f
                                haptics.tick()
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                dragX += amount.x
                                dragY += amount.y
                            },
                            onDragEnd = {
                                val nextX = if (cellStepXPx > 1f) (baseCellX + (dragX / cellStepXPx).roundToInt()).coerceIn(0, cols - baseSpanX) else baseCellX
                                val nextY = if (cellStepYPx > 1f) (baseCellY + (dragY / cellStepYPx).roundToInt()).coerceAtLeast(0) else baseCellY
                                isDraggingMove = false
                                dragX = 0f
                                dragY = 0f
                                if (nextX != baseCellX || nextY != baseCellY) {
                                    haptics.confirm()
                                    onBoundsChanged(nextX, nextY, baseSpanX, baseSpanY)
                                }
                            },
                            onDragCancel = {
                                isDraggingMove = false
                                dragX = 0f
                                dragY = 0f
                            }
                        )
                    }
                } else Modifier
            )
    ) {
        // Widgets sit 2dp inside their allocated grid border, with zero extra launcher background or card framing.
        if (widget.appWidgetId != -1 && appWidgetHost != null && appWidgetManager != null) {
            if (info != null) {
                val innerInset = WIDGET_BORDER_INSET
                val wInt = (widthDp - innerInset * 2).value.toInt().coerceAtLeast(36)
                val hInt = (heightDp - innerInset * 2).value.toInt().coerceAtLeast(36)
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
                    Text(
                        text = "Widget unavailable",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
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
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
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
                if (liveSpanX >= 2) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        val siteCount = state.discoverSites.size
                        Text(
                            text = if (siteCount == 1) "1 website" else "$siteCount websites",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.offlineFaviconCount} icons offline",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Transparent touch-intercept layer ONLY in Edit Mode so widgets don't swallow drag/select taps!
        if (isEditing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
                    .clickable {
                        haptics.tick()
                        onSelect()
                    }
            )
        }

        // Edit Mode controls when selected
        if (isEditing && isSelected) {
            val isTightCell = liveSpanX == 1
            val isTinyCell = liveSpanX == 1 && liveSpanY == 1
            val btnSize = if (isTightCell) 24.dp else 28.dp
            val btnIconSize = if (isTightCell) 13.dp else 15.dp

            // Compact size badge (e.g. "2×2", "4×2"); hidden on 1×1 so action icons have breathing room
            if (!isTinyCell) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(if (isTightCell) 4.dp else 6.dp)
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
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(if (isTightCell) 3.dp else 4.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isTightCell) 3.dp else 4.dp)
            ) {
                if (hasAppSettings && info != null) {
                    Box(
                        modifier = Modifier
                            .size(btnSize)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable {
                                haptics.tick()
                                onConfigureSystemWidget(widget.appWidgetId, info)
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
                Box(
                    modifier = Modifier
                        .size(btnSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .clickable {
                            haptics.tick()
                            onDelete()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove widget",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(btnIconSize)
                    )
                }
            }

            // Draggable bottom-right corner handle for resizing (only shown if provider allows resizing!)
            if (resizeConstraints.canResizeHorizontal || resizeConstraints.canResizeVertical) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(if (isTightCell) 3.dp else 4.dp)
                        .size(if (isTightCell) 26.dp else 30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .pointerInput(
                            widget.id, baseCellX, baseCellY, baseSpanX, baseSpanY,
                            cellStepXPx, cellStepYPx, minAllowedSpanX, maxAllowedSpanX,
                            minAllowedSpanY, maxAllowedSpanY, resizeConstraints
                        ) {
                            detectDragGestures(
                                onDragStart = {
                                    isResizing = true
                                    resizeDx = 0f
                                    resizeDy = 0f
                                    haptics.tick()
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    if (resizeConstraints.canResizeHorizontal) resizeDx += amount.x
                                    if (resizeConstraints.canResizeVertical) resizeDy += amount.y
                                },
                                onDragEnd = {
                                    val nextW = if (resizeConstraints.canResizeHorizontal && cellStepXPx > 1f) {
                                        (baseSpanX + (resizeDx / cellStepXPx).roundToInt()).coerceIn(minAllowedSpanX, maxAllowedSpanX)
                                    } else baseSpanX
                                    val nextH = if (resizeConstraints.canResizeVertical && cellStepYPx > 1f) {
                                        (baseSpanY + (resizeDy / cellStepYPx).roundToInt()).coerceIn(minAllowedSpanY, maxAllowedSpanY)
                                    } else baseSpanY
                                    isResizing = false
                                    resizeDx = 0f
                                    resizeDy = 0f
                                    if (nextW != baseSpanX || nextH != baseSpanY) {
                                        haptics.confirm()
                                        onBoundsChanged(baseCellX, baseCellY, nextW, nextH)
                                    }
                                },
                                onDragCancel = {
                                    isResizing = false
                                    resizeDx = 0f
                                    resizeDy = 0f
                                }
                            )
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
}
