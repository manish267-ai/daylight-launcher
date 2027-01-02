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
    var hapticsEnabled: Boolean = true

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val longPressTimeoutMs = ViewConfiguration.getLongPressTimeout().toLong().coerceAtLeast(380L)
    private val handler = Handler(Looper.getMainLooper())

    private var downRawX = 0f
    private var downRawY = 0f
    private var downLocalX = 0f
    private var downLocalY = 0f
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
        if (hapticsEnabled) {
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
        onWidgetLongPress?.invoke()
    }

    private fun cancelChildTouches() {
        val now = SystemClock.uptimeMillis()
        val cancelEvent = MotionEvent.obtain(downTime, now, MotionEvent.ACTION_CANCEL, downLocalX, downLocalY, 0)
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

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (!dispatchingSyntheticCancel) {
            if (blockWidgetTouches) {
                cancelPendingLongPress()
                if (longPressTriggered) {
                    longPressTriggered = false
                    parent?.requestDisallowInterceptTouchEvent(false)
                }
            } else {
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        longPressTriggered = false
                        downRawX = ev.rawX
                        downRawY = ev.rawY
                        downLocalX = ev.x
                        downLocalY = ev.y
                        downTime = ev.downTime
                        cancelPendingLongPress()
                        hasPendingLongPress = true
                        handler.postDelayed(longPressRunnable, longPressTimeoutMs)
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (hasPendingLongPress && hypot(ev.rawX - downRawX, ev.rawY - downRawY) > touchSlop) {
                            cancelPendingLongPress()
                        }
                    }
                    MotionEvent.ACTION_POINTER_DOWN -> {
                        cancelPendingLongPress()
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        cancelPendingLongPress()
                    }
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (dispatchingSyntheticCancel) return false
        if (blockWidgetTouches) return true
        if (longPressTriggered) {
            if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) {
                longPressTriggered = false
                parent?.requestDisallowInterceptTouchEvent(false)
            }
            return true
        }
        return false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (blockWidgetTouches) return true
        when (event.actionMasked) {
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                cancelPendingLongPress()
                if (longPressTriggered) {
                    longPressTriggered = false
                    parent?.requestDisallowInterceptTouchEvent(false)
                    return true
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
