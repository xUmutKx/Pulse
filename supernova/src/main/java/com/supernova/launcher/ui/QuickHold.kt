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

    fun attach(v: View, swipes: (() -> Map<String, IconSwipes.Bind>)? = null, onSwipe: ((String, IconSwipes.Bind) -> Unit)? = null, onHold: (View) -> Unit) {
        val slop = ViewConfiguration.get(v.context).scaledTouchSlop
        val minSwipe = 44 * v.resources.displayMetrics.density
        var sx = 0f; var sy = 0f; var fired = false
        // a move that starts the way of a bound swipe is the tile's own; it runs once the finger has gone far enough
        var binds: Map<String, IconSwipes.Bind> = emptyMap(); var claimed = false; var swiped = false; var settled = false
        val lift = Runnable {
            fired = true
            v.cancelLongPress()
            v.isPressed = false
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            // lifted, the tile is dragged: the list (its reorder) sees the moves again
            if (binds.isNotEmpty()) v.parent?.requestDisallowInterceptTouchEvent(false)
            onHold(v)
        }
        v.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    sx = e.rawX; sy = e.rawY; fired = false; claimed = false; swiped = false; settled = false
                    binds = if (onSwipe != null) swipes?.invoke().orEmpty() else emptyMap()
                    v.removeCallbacks(lift); v.postDelayed(lift, HOLD_MS)
                    // A tile with swipes holds the list off from the press: the list takes any move past the same slop as
                    // its scroll (and the sheet a pull down at the top as its close), on the very move the tile would have
                    // claimed it, so a swipe up or down never reached the tile. Let go below once the finger's way is known.
                    if (binds.isNotEmpty()) v.parent?.requestDisallowInterceptTouchEvent(true)
                }
                MotionEvent.ACTION_MOVE -> if (!fired && !swiped) {
                    val dx = e.rawX - sx; val dyUp = sy - e.rawY
                    if (abs(dx) > slop || abs(dyUp) > slop) {
                        v.removeCallbacks(lift)
                        if (!settled) {
                            settled = true
                            if (binds.isNotEmpty() && IconSwipes.boundDir(dx, dyUp, slop.toFloat(), binds) != null) {
                                claimed = true
                                v.cancelLongPress(); v.isPressed = false
                                v.parent?.requestDisallowInterceptTouchEvent(true)
                            } else if (binds.isNotEmpty()) {
                                // not a way this tile binds: the list scrolls (or the sheet closes) from where the press was
                                v.parent?.requestDisallowInterceptTouchEvent(false)
                            }
                        }
                        if (claimed) IconSwipes.boundDir(dx, dyUp, minSwipe, binds)?.let { d -> binds[d]?.let { b ->
                            swiped = true
                            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            onSwipe?.invoke(d, b)
                        } }
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.removeCallbacks(lift)
                    if (fired || claimed) { v.isPressed = false; claimed = false; return@setOnTouchListener true }
                }
            }
            (fired || claimed) && e.actionMasked != MotionEvent.ACTION_DOWN
        }
        // the system's long press (and accessibility's) still lifts it, once
        v.setOnLongClickListener { if (!fired) onHold(it); true }
    }
}
