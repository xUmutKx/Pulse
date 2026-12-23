package com.umutk.pulse.extras.ai

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import android.widget.LinearLayout
import android.widget.TextView
import com.umutk.pulse.tr
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Pulse AI's eyes and hands: an accessibility service that reads what is on a screen and taps, types and scrolls there, only while a chat with phone
 * control runs. It reads nothing by itself: the events it gets are ignored. It also draws the small pill (what the agent is doing, Stop) and the
 * question cards over the other apps; the agent never sees nor can tap those.
 */
class AiHands : AccessibilityService() {
    companion object {
        @Volatile var live: AiHands? = null
        const val CLS = "com.umutk.pulse.extras.ai.AiHands"
        private const val MAX_LINES = 220
    }

    private val main = Handler(Looper.getMainLooper())

    override fun onServiceConnected() { live = this }
    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    override fun onUnbind(i: android.content.Intent?): Boolean { gone(); return super.onUnbind(i) }
    override fun onDestroy() { gone(); super.onDestroy() }
    private fun gone() { if (live === this) live = null; main.post { pill?.let(::drop); pill = null; card?.let(::drop); card = null } }

    // ---- reading

    /** What was found on a screen: the text for the model and the things in it by number. */
    class Snap(val text: String, val app: String, val nodes: List<AccessibilityNodeInfo>)

    private fun windowsOf(display: Int): List<AccessibilityWindowInfo> =
        (if (display > 0 && Build.VERSION.SDK_INT >= 30) windowsOnAllDisplays.get(display).orEmpty() else windows).sortedByDescending { it.layer }

    fun snap(display: Int): Snap {
        val nodes = ArrayList<AccessibilityNodeInfo>(); val sb = StringBuilder()
        var app = ""; var lines = 0; var keyboard = false
        fun label(n: AccessibilityNodeInfo): String = (n.text?.takeIf { it.isNotBlank() } ?: n.contentDescription?.takeIf { it.isNotBlank() } ?: "").toString().replace(Regex("\\s+"), " ").trim()
        fun inner(n: AccessibilityNodeInfo, out: StringBuilder, depth: Int) {
            if (out.length > 160 || depth > 8) return
            for (i in 0 until n.childCount) {
                val k = n.getChild(i) ?: continue
                if (!k.isVisibleToUser) continue
                label(k).let { if (it.isNotEmpty()) { if (out.isNotEmpty()) out.append(" · "); out.append(it) } }
                inner(k, out, depth + 1)
            }
        }
        fun walk(n: AccessibilityNodeInfo, inside: Boolean, depth: Int) {
            if (lines >= MAX_LINES || depth > 40 || !n.isVisibleToUser) return
            val own = label(n)
            val acts = n.isClickable || n.isEditable || n.isCheckable || n.isLongClickable
            var within = inside
            if (acts || n.isScrollable || (own.isNotEmpty() && !inside)) {
                val says = if (own.isEmpty() && acts && !n.isEditable) StringBuilder().also { inner(n, it, 0) }.toString().take(160) else own.take(400)
                val kind = when {
                    n.isPassword -> "password field"
                    n.isEditable -> "field"
                    n.isCheckable -> if (n.isChecked) "on" else "off"
                    n.isClickable -> "button"
                    n.isScrollable -> "list"
                    n.isLongClickable -> "item"
                    else -> "text"
                }
                val id = n.viewIdResourceName?.substringAfterLast('/')?.takeIf { it.length in 2..40 }
                if (says.isNotEmpty() || acts || n.isScrollable) {
                    val num = nodes.size + 1
                    nodes += n; lines++
                    sb.append('[').append(num).append("] ").append(kind)
                    if (n.isPassword) sb.append(" (hidden)") else if (says.isNotEmpty()) sb.append(" \"").append(says).append('"') else if (id != null) sb.append(" #").append(id)
                    if (n.isEditable && Build.VERSION.SDK_INT >= 26) n.hintText?.takeIf { it.isNotBlank() && it.toString() != own }?.let { sb.append(" hint \"").append(it.take(80)).append('"') }
                    if (n.isFocused && n.isEditable) sb.append(" focused")
                    if (n.isSelected) sb.append(" selected")
                    if (!n.isEnabled) sb.append(" disabled")
                    sb.append('\n')
                }
                if (n.isClickable && !n.isScrollable) within = true
            }
            for (i in 0 until n.childCount) n.getChild(i)?.let { walk(it, within, depth + 1) }
        }
        for (w in windowsOf(display)) {
            // Pulse AI's own pill and cards are not part of what it sees: it can never answer its own question
            if (w.type == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY) continue
            if (w.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD) { keyboard = true; continue }
            val root = w.root ?: continue
            val pkg = root.packageName?.toString().orEmpty()
            // the status and navigation bars say nothing useful; the notification shade does, and it takes the focus when open
            if (pkg == "com.android.systemui" && !w.isActive && !w.isFocused) continue
            if (w.type == AccessibilityWindowInfo.TYPE_APPLICATION && app.isEmpty()) app = pkg
            sb.append("-- ").append(name(pkg)).append(" (").append(pkg).append(")\n")
            walk(root, false, 0)
        }
        if (keyboard) sb.append("(the keyboard is open)\n")
        if (lines >= MAX_LINES) sb.append("(more below: scroll)\n")
        return Snap(sb.toString().ifEmpty { "(nothing readable on the screen)\n" }, app, nodes)
    }

    private fun name(pkg: String) = runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)

    /** The words on a thing, its own or those in it, and its id: what decides if a tap on it needs the person's yes. */
    fun words(n: AccessibilityNodeInfo): Pair<String, String> {
        val b = StringBuilder((n.text ?: n.contentDescription ?: "").toString())
        if (b.isBlank()) for (i in 0 until n.childCount) n.getChild(i)?.let { k -> (k.text ?: k.contentDescription)?.let { b.append(' ').append(it) } }
        return b.toString().trim() to n.viewIdResourceName.orEmpty()
    }

    /** The thing a tap at (x, y) would hit, the smallest one that takes taps. */
    fun at(s: Snap, x: Int, y: Int): AccessibilityNodeInfo? {
        val r = Rect()
        return s.nodes.filter { it.isClickable && run { it.getBoundsInScreen(r); r.contains(x, y) } }.minByOrNull { it.getBoundsInScreen(r); r.width().toLong() * r.height() }
    }

    // ---- acting

    fun centre(n: AccessibilityNodeInfo): Pair<Int, Int> = Rect().let { n.getBoundsInScreen(it); it.centerX() to it.centerY() }

    /** Taps the thing: its own click (or its parent's), else a touch on its middle. */
    suspend fun tap(n: AccessibilityNodeInfo, long: Boolean, display: Int): Boolean {
        var k: AccessibilityNodeInfo? = n
        var up = 0
        while (k != null && up < 5) {
            if (if (long) k.isLongClickable else k.isClickable) {
                if (k.performAction(if (long) AccessibilityNodeInfo.ACTION_LONG_CLICK else AccessibilityNodeInfo.ACTION_CLICK)) return true
                break
            }
            k = k.parent; up++
        }
        val (x, y) = centre(n)
        return touch(x, y, x, y, if (long) 700 else 60, display)
    }

    /** A finger from one point to another (the same point: a tap or a hold). */
    suspend fun touch(x1: Int, y1: Int, x2: Int, y2: Int, ms: Long, display: Int): Boolean {
        if (display > 0) { AiScreens.sh("input -d $display swipe $x1 $y1 $x2 $y2 $ms"); return true }
        val path = Path().apply { moveTo(x1.coerceAtLeast(0).toFloat(), y1.coerceAtLeast(0).toFloat()); if (x1 != x2 || y1 != y2) lineTo(x2.coerceAtLeast(0).toFloat(), y2.coerceAtLeast(0).toFloat()) }
        val g = GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, ms.coerceIn(1, 5000))).build()
        return withTimeoutOrNull(8000) {
            suspendCancellableCoroutine { k ->
                val ok = dispatchGesture(g, object : GestureResultCallback() {
                    override fun onCompleted(d: GestureDescription?) { if (k.isActive) k.resume(true) }
                    override fun onCancelled(d: GestureDescription?) { if (k.isActive) k.resume(false) }
                }, main)
                if (!ok && k.isActive) k.resume(false)
            }
        } ?: false
    }

    fun type(n: AccessibilityNodeInfo, text: String): Boolean {
        n.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        return n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text) })
    }

    /** The keyboard's action key in a field (search, send, go). */
    fun enter(n: AccessibilityNodeInfo, display: Int): Boolean =
        if (Build.VERSION.SDK_INT >= 30 && n.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)) true
        else if (display > 0) { AiScreens.sh("input -d $display keyevent 66"); true } else false

    fun scroll(s: Snap, n: AccessibilityNodeInfo?, down: Boolean): Boolean {
        val r = Rect()
        val list = n?.takeIf { it.isScrollable } ?: s.nodes.filter { it.isScrollable }.maxByOrNull { it.getBoundsInScreen(r); r.width().toLong() * r.height() } ?: return false
        return list.performAction(if (down) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
    }

    fun key(k: String, display: Int): Boolean {
        if (display > 0) { val code = when (k) { "back" -> 4; "home" -> 3; else -> return false }; AiScreens.sh("input -d $display keyevent $code"); return true }
        return performGlobalAction(when (k) { "back" -> GLOBAL_ACTION_BACK; "home" -> GLOBAL_ACTION_HOME; "recents" -> GLOBAL_ACTION_RECENTS; "notifications" -> GLOBAL_ACTION_NOTIFICATIONS; else -> return false })
    }

    /** A picture of the person's screen (JPEG, at most 1024 pixels tall); the hidden screen has its own ([AiScreens.shot]). */
    suspend fun picture(): ByteArray? {
        if (Build.VERSION.SDK_INT < 30) return null
        return withTimeoutOrNull(6000) {
            suspendCancellableCoroutine { k ->
                takeScreenshot(android.view.Display.DEFAULT_DISPLAY, { it.run() }, object : TakeScreenshotCallback {
                    override fun onSuccess(r: ScreenshotResult) {
                        val out = runCatching {
                            val hard = Bitmap.wrapHardwareBuffer(r.hardwareBuffer, r.colorSpace)!!
                            val b = hard.copy(Bitmap.Config.ARGB_8888, false); r.hardwareBuffer.close()
                            val f = (1024f / maxOf(b.width, b.height)).coerceAtMost(1f)
                            java.io.ByteArrayOutputStream().also { Bitmap.createScaledBitmap(b, (b.width * f).toInt(), (b.height * f).toInt(), true).compress(Bitmap.CompressFormat.JPEG, 72, it) }.toByteArray()
                        }.getOrNull()
                        if (k.isActive) k.resume(out)
                    }
                    override fun onFailure(code: Int) { if (k.isActive) k.resume(null) }
                })
            }
        }
    }

    // ---- the pill and the cards (black, white ink: Pulse AI's own look)

    private val wm get() = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val d get() = resources.displayMetrics.density
    private fun dp(v: Int) = (v * d).toInt()
    private var pill: View? = null
    private var pillText: TextView? = null
    private var card: View? = null

    private fun drop(v: View) { runCatching { wm.removeView(v) } }
    private fun black(r: Int) = GradientDrawable().apply { cornerRadius = dp(r).toFloat(); setColor(Color.BLACK); setStroke(dp(1), 0x44FFFFFF) }
    private fun lp(w: Int, extra: Int, g: Int, yy: Int) = WindowManager.LayoutParams(w, WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or extra, PixelFormat.TRANSLUCENT).apply { gravity = g; y = yy; title = "Pulse AI" }

    /** The pill at the top while the agent works on the person's screen; null takes it away. */
    fun pill(text: String?) = main.post {
        if (text == null) { pill?.let(::drop); pill = null; pillText = null; return@post }
        pillText?.let { it.text = text; return@post }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; background = black(22); setPadding(dp(16), dp(6), dp(6), dp(6)) }
        val t = TextView(this).apply { this.text = text; setTextColor(Color.WHITE); textSize = 13f; maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END; maxWidth = dp(230) }
        row.addView(t)
        row.addView(android.widget.ImageView(this).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.WHITE) }
            setImageDrawable(GradientDrawable().apply { setColor(Color.BLACK); cornerRadius = dp(2).toFloat(); setSize(dp(10), dp(10)) }); scaleType = android.widget.ImageView.ScaleType.CENTER
            contentDescription = tr("Stop", "Durdur"); setOnClickListener { AiRuns.stopAll() }
        }, LinearLayout.LayoutParams(dp(32), dp(32)).apply { marginStart = dp(12) })
        if (runCatching { wm.addView(row, lp(WindowManager.LayoutParams.WRAP_CONTENT, 0, Gravity.TOP or Gravity.CENTER_HORIZONTAL, dp(44))) }.isSuccess) { pill = row; pillText = t }
    }

    /** A question over the app in front: its choices as buttons, the first one white. Null takes it away. */
    fun card(q: AiQuestion?) = main.post {
        card?.let(::drop); card = null
        if (q == null) return@post
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = black(26); setPadding(dp(20), dp(18), dp(20), dp(14)) }
        col.addView(TextView(this).apply { text = q.title; setTextColor(Color.WHITE); textSize = 17f; typeface = android.graphics.Typeface.create("sans-serif-medium", 0) })
        if (q.detail.isNotBlank()) col.addView(TextView(this).apply { text = q.detail; setTextColor(0xFFBDBDBD.toInt()); textSize = 14f; maxLines = 9; ellipsize = android.text.TextUtils.TruncateAt.END; setPadding(0, dp(6), 0, 0) })
        q.choices.forEachIndexed { i, s ->
            col.addView(TextView(this).apply {
                text = s; textSize = 15f; gravity = Gravity.CENTER; setTextColor(if (i == 0) Color.BLACK else Color.WHITE)
                background = GradientDrawable().apply { cornerRadius = dp(22).toFloat(); setColor(if (i == 0) Color.WHITE else 0xFF222222.toInt()) }
                setPadding(dp(12), dp(11), dp(12), dp(11)); setOnClickListener { q.answer(s) }
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(if (i == 0) 14 else 8) })
        }
        val w = minOf(resources.displayMetrics.widthPixels - dp(24), dp(420))
        if (runCatching { wm.addView(col, lp(w, WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL, dp(60))) }.isSuccess) card = col
    }
}
