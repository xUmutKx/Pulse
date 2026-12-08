package com.supernova.launcher.ui

import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import kotlin.math.abs

/**
 * Pulse: the drawer's hold, as quick as the home screen's. A tile is lifted after a short hold (not the system's half-second long press),
 * if the finger has not moved yet (a move first is a scroll of the list); once lifted, letting go does not open the app.
 */
object QuickHold {
    const val HOLD_MS = 260L

    fun attach(v: View, onHold: (View) -> Unit) {
        val slop = ViewConfiguration.get(v.context).scaledTouchSlop
        var sx = 0f; var sy = 0f; var fired = false
        val lift = Runnable {
            fired = true
            v.cancelLongPress()
            v.isPressed = false
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            onHold(v)
        }
        v.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; fired = false; v.removeCallbacks(lift); v.postDelayed(lift, HOLD_MS) }
                MotionEvent.ACTION_MOVE -> if (!fired && (abs(e.rawX - sx) > slop || abs(e.rawY - sy) > slop)) v.removeCallbacks(lift)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { v.removeCallbacks(lift); if (fired) { v.isPressed = false; return@setOnTouchListener true } }
            }
            fired && e.actionMasked != MotionEvent.ACTION_DOWN
        }
        // the system's long press (and accessibility's) still lifts it, once
        v.setOnLongClickListener { if (!fired) onHold(it); true }
    }
}
