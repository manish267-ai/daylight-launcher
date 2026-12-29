package com.daylight.hub.ui.components

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import kotlin.math.hypot

class LongPressAppWidgetHost(
    context: Context,
    hostId: Int
) : AppWidgetHost(context, hostId) {
    override fun onCreateView(
        context: Context,
        appWidgetId: Int,
        appWidget: AppWidgetProviderInfo?
    ): AppWidgetHostView {
        return LongPressAppWidgetHostView(context)
    }
}

class LongPressAppWidgetHostView(context: Context) : AppWidgetHostView(context) {

    var onWidgetLongPress: (() -> Unit)? = null
    var blockWidgetTouches: Boolean = false

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val longPressTimeoutMs = ViewConfiguration.getLongPressTimeout().toLong().coerceAtLeast(380L)
    private val handler = Handler(Looper.getMainLooper())

    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var hasPendingLongPress = false
    private var longPressTriggered = false
    private var dispatchingSyntheticCancel = false

    private val longPressRunnable = Runnable {
        if (!hasPendingLongPress || !isAttachedToWindow || blockWidgetTouches) return@Runnable
        hasPendingLongPress = false
        longPressTriggered = true
        parent?.requestDisallowInterceptTouchEvent(true)
        cancelChildTouches()
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        onWidgetLongPress?.invoke()
    }

    private fun cancelChildTouches() {
        val now = SystemClock.uptimeMillis()
        val cancelEvent = MotionEvent.obtain(downTime, now, MotionEvent.ACTION_CANCEL, downX, downY, 0)
        dispatchingSyntheticCancel = true
        try {
            for (i in 0 until childCount) {
                getChildAt(i).dispatchTouchEvent(cancelEvent)
            }
        } finally {
            dispatchingSyntheticCancel = false
            cancelEvent.recycle()
        }
    }

    private fun cancelPendingLongPress() {
        if (hasPendingLongPress) {
            hasPendingLongPress = false
            handler.removeCallbacks(longPressRunnable)
        }
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (dispatchingSyntheticCancel) return false
        if (blockWidgetTouches) {
            cancelPendingLongPress()
            if (longPressTriggered) {
                longPressTriggered = false
                parent?.requestDisallowInterceptTouchEvent(false)
            }
            return true
        }

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                longPressTriggered = false
                downX = ev.rawX
                downY = ev.rawY
                downTime = ev.downTime
                cancelPendingLongPress()
                hasPendingLongPress = true
                handler.postDelayed(longPressRunnable, longPressTimeoutMs)
            }
            MotionEvent.ACTION_MOVE -> {
                if (longPressTriggered) return true
                if (hasPendingLongPress && hypot(ev.rawX - downX, ev.rawY - downY) > touchSlop) {
                    cancelPendingLongPress()
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                cancelPendingLongPress()
                if (longPressTriggered) {
                    longPressTriggered = false
                    parent?.requestDisallowInterceptTouchEvent(false)
                    return true
                }
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                cancelPendingLongPress()
            }
        }
        return false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (blockWidgetTouches) {
            cancelPendingLongPress()
            if (longPressTriggered) {
                longPressTriggered = false
                parent?.requestDisallowInterceptTouchEvent(false)
            }
            return true
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (hasPendingLongPress) return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                cancelPendingLongPress()
                if (longPressTriggered) {
                    longPressTriggered = false
                    parent?.requestDisallowInterceptTouchEvent(false)
                    return true
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (hasPendingLongPress && hypot(event.rawX - downX, event.rawY - downY) > touchSlop) {
                    cancelPendingLongPress()
                }
            }
        }
        return if (longPressTriggered || hasPendingLongPress) true else super.onTouchEvent(event)
    }

    override fun onDetachedFromWindow() {
        cancelPendingLongPress()
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        if (visibility != VISIBLE) {
            cancelPendingLongPress()
        }
        super.onWindowVisibilityChanged(visibility)
    }
}
