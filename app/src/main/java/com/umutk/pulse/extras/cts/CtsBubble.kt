package com.umutk.pulse.extras.cts

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

/**
 * A chat bubble that is open while the search starts. The phone folds an open bubble as soon as another screen comes up, and bringing back "the app in front" opened the chat
 * full screen, which took it out of its bubble. So the bubble is noticed first, the app under it is the one to go back to, and the bubble is unfolded again at the close.
 */
internal object CtsBubble {
    private const val UI = "com.android.systemui"
    private val main = Handler(Looper.getMainLooper())
    private var seen = 0L
    private var round = 0
    /** An open bubble belongs to the search that is up now. */
    var open = false; private set
    /** The app under the bubble, null when it cannot be told (then the search just steps aside). */
    var under: String? = null; private set

    private class Stack(val node: AccessibilityNodeInfo, val icon: Rect?)

    private fun has(n: AccessibilityNodeInfo, a: AccessibilityNodeInfo.AccessibilityAction) = n.actionList.any { it.id == a.id }

    /** The bubbles' own window: the phone's interface, with a part named after bubbles or, right at its top, one that folds and can be dismissed. */
    private fun stack(ws: List<AccessibilityWindowInfo>): Stack? {
        for (w in ws) {
            if (w.type == AccessibilityWindowInfo.TYPE_APPLICATION || w.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD) continue
            val root = w.root ?: continue
            if (root.packageName?.toString() != UI) continue
            var budget = 60; var fold: AccessibilityNodeInfo? = null; var named = false; var icon: Rect? = null
            fun walk(n: AccessibilityNodeInfo, depth: Int) {
                if (budget-- <= 0 || depth > 5) return
                val id = n.viewIdResourceName.orEmpty().substringAfter('/')
                if (id.contains("bubble", true)) { named = true; if (icon == null && id.endsWith("bubble_view", true)) icon = Rect().also { n.getBoundsInScreen(it) } }
                if (fold == null && depth <= 2 && has(n, AccessibilityNodeInfo.AccessibilityAction.ACTION_DISMISS) &&
                    (has(n, AccessibilityNodeInfo.AccessibilityAction.ACTION_EXPAND) || has(n, AccessibilityNodeInfo.AccessibilityAction.ACTION_COLLAPSE))) fold = n
                for (i in 0 until n.childCount) n.getChild(i)?.let { walk(it, depth + 1) }
            }
            walk(root, 0)
            if (named || fold != null) return Stack(fold ?: root, icon)
        }
        return null
    }

    /** Called at the very start of a search, before anything of ours is on screen. True when a bubble is open. */
    fun look(s: AccessibilityService): Boolean {
        if (Build.VERSION.SDK_INT < 30) return false
        if (open && SystemClock.uptimeMillis() - seen < 1_500) return true
        open = false
        return runCatching {
            val ws = s.windows
            val apps = ws.filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
            val top = apps.firstOrNull { it.isActive } ?: apps.firstOrNull() ?: return false
            val st = stack(ws) ?: return false
            fun box(w: AccessibilityWindowInfo) = Rect().also { w.getBoundsInScreen(it) }
            val b = box(top)
            val below = apps.filter { it.id != top.id }.maxByOrNull { val r = box(it); r.width() * r.height() }
            // it says so itself, or the window in use is a smaller one lying on a full one
            val on = has(st.node, AccessibilityNodeInfo.AccessibilityAction.ACTION_COLLAPSE) || below != null && box(below).let { it.contains(b) && b.height() < it.height() * .97f }
            if (!on) return false
            under = below?.root?.packageName?.toString()?.takeIf { it != s.packageName }
            seen = SystemClock.uptimeMillis(); open = true; round++
            true
        }.getOrDefault(false)
    }

    /** Whether the search starting now was opened over a bubble. [again]: a search over the open one keeps what the first one found. */
    fun mine(again: Boolean): Boolean {
        if (open && !again && SystemClock.uptimeMillis() - seen > 4_000) open = false
        return open
    }

    fun forget() { open = false; under = null; round++ }

    /** After the close: the bubble is unfolded again, once the app under it is back. */
    fun restore(s: AccessibilityService) {
        if (!open) return
        forget(); val my = round
        fun attempt(left: Int) {
            if (round != my || left == 0) return
            val st = runCatching { stack(s.windows) }.getOrNull()
            if (st != null) {
                if (has(st.node, AccessibilityNodeInfo.AccessibilityAction.ACTION_COLLAPSE)) return
                if (has(st.node, AccessibilityNodeInfo.AccessibilityAction.ACTION_EXPAND)) st.node.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_EXPAND.id)
                else if (left <= 4 && st.icon != null && !st.icon.isEmpty) {
                    // no such word on this phone: a tap on the bubble itself, once (a second one would fold it)
                    val p = Path().apply { moveTo(st.icon.exactCenterX().coerceAtLeast(1f), st.icon.exactCenterY().coerceAtLeast(1f)) }
                    s.dispatchGesture(GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(p, 0, 40)).build(), null, null)
                    return
                }
            }
            main.postDelayed({ attempt(left - 1) }, 260)
        }
        main.postDelayed({ attempt(7) }, 280)
    }
}
