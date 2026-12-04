package com.supernova.launcher.ui

import android.app.Activity
import android.app.KeyguardManager
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout

// A black sheet over the window that fades away: the launcher coming out of
// black when it opens, and a short smooth blend where the lock screen hands
// over to it, so no half-drawn frame shows between the two.
object BlackFade {

    const val OPEN_MS = 380L
    const val UNLOCK_MS = 200L

    // Whether the device is behind its lock screen now (false when unknown).
    fun locked(activity: Activity): Boolean =
        runCatching { activity.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true }
            .getOrDefault(false)

    fun run(activity: Activity, durationMs: Long) {
        val decor = activity.window?.decorView as? ViewGroup ?: return
        val sheet = FrameLayout(activity).apply {
            setBackgroundColor(Color.BLACK)
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        decor.addView(sheet, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        sheet.animate().alpha(0f).setDuration(durationMs).setStartDelay(30)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction { runCatching { decor.removeView(sheet) } }
            .start()
    }
}
