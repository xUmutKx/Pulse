package com.umutk.pulse.extras.island

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.GestureDetector
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The island itself, drawn by hand: a black pill that rests over the camera, widens for what is going on (a small picture on the left, a sign on the right)
 * and, on a tap, opens into a card with the song controls or the buttons of the alert. A swipe up closes it again. Its size is reported through [onSize]
 * every frame, so the window around it is never bigger than the island (touches outside it go to the app below).
 */
class IslandView(ctx: Context) : View(ctx) {
    private val d = resources.displayMetrics.density
    private val main = Handler(Looper.getMainLooper())
    private var items: List<IslandItem> = emptyList()
    private var cur: IslandItem? = null
    private var expanded = false
    private var act = 0f       // 0 resting, 1 widened for an item
    private var exp = 0f       // 0 closed, 1 opened
    var calibrating = false
    var onSize: (Int, Int) -> Unit = { _, _ -> }
    var onTransport: (String) -> Unit = {}
    var onLong: () -> Unit = {}
    var onClosed: () -> Unit = {}
    /** A sideways slide took the alert away (the service forgets it). */
    var onDismiss: (String) -> Unit = {}
    private var line = 0f      // 0 pill, 1 the wide one-line peek of a new alert
    private var lineAnim: ValueAnimator? = null
    private val endPeek = Runnable { animLine(0f) }
    private var downX = 0f; private var downY = 0f; private var slid = false
    private var wide = false
    private var cur0Lyric: String? = null
    private val clockTick = object : Runnable { override fun run() { if (cur == null && pinned()) { apply(); main.postDelayed(this, 20_000) } } }
    private var softArt: android.graphics.Bitmap? = null; private var softFor: android.graphics.Bitmap? = null
    private val hits = ArrayList<Pair<RectF, () -> Unit>>()
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fg }
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fg }
    private val rect = RectF()
    private var actAnim: ValueAnimator? = null
    private var expAnim: ValueAnimator? = null
    private val tick = object : Runnable { override fun run() { if (cur?.playing == true && cur?.kind == "music") { invalidate(); main.postDelayed(this, 90) } } }
    private val autoClose = Runnable { collapse() }

    private fun dp(v: Float) = v * d
    private val restW get() = dp(IslandPrefs.w)
    private val restH get() = dp(IslandPrefs.h)
    private val sideW get() = dp(44f)
    private fun pinned() = IslandPrefs.pinClock || IslandPrefs.pinBattery
    private val maxW get() = min(dp(340f), resources.displayMetrics.widthPixels - dp(24f))
    private fun openH(k: String?) = dp(when (k) { "music" -> 124f; "volume", "charge" -> 92f; "shot" -> 112f; else -> 100f })

    private val gestures = GestureDetector(ctx, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent) = true
        override fun onSingleTapUp(e: MotionEvent): Boolean {
            if (expanded) {
                hits.firstOrNull { it.first.contains(e.x, e.y) }?.let { it.second(); return true }
                // a tap on the card itself opens what it is about (the song's app, the notification)
                cur?.onTap?.let { it(); collapse(); return true }
                collapse(); return true
            }
            if (cur != null) expand() else onLong()
            return true
        }
        override fun onLongPress(e: MotionEvent) { if (IslandPrefs.haptic) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); onLong() }
        override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
            if (e1 != null && expanded && e2.y < e1.y - dp(24f)) { collapse(); return true }
            if (e1 != null && !expanded && cur != null && e2.y > e1.y + dp(24f)) { expand(); return true }
            return false
        }
    })

    /** Called with everything the island has to show now; the one in front is chosen here. */
    fun setItems(list: List<IslandItem>) {
        items = list
        val next = list.maxWithOrNull(compareBy<IslandItem> { it.prio }.thenBy { it.at })
        val changed = next?.id != cur?.id
        cur = next
        if (next == null && expanded) { expanded = false; animExp(0f) }
        animAct(if (next != null) 1f else 0f)
        if (changed && next != null && next.kind != "music" && !expanded && IslandPrefs.haptic) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        // a new alert (not a song, which stays) peeks as one wide line first, then settles into the pill
        if (changed && next != null && next.kind != "music" && !expanded && IslandPrefs.peek) { animLine(1f); main.removeCallbacks(endPeek); main.postDelayed(endPeek, 2600) }
        // a song with a line being sung stays wide, the line across it; when the lyrics pause it settles back into the pill
        if (next?.kind == "music" && !expanded) { if (next.lyric != null) { main.removeCallbacks(endPeek); animLine(1f) } else if (line > 0f && lineAnim?.isRunning != true) animLine(0f) }
        if (next?.kind == "music" && next.lyric != null && next.lyric != cur0Lyric) invalidate()
        cur0Lyric = next?.lyric
        if (next == null) { main.removeCallbacks(endPeek); animLine(0f); main.removeCallbacks(clockTick); if (pinned()) main.post(clockTick) }
        main.removeCallbacks(tick); if (next?.kind == "music" && next.playing) main.post(tick)
        apply()
    }

    fun expand() { if (cur == null || expanded) return; expanded = true; main.removeCallbacks(endPeek); animLine(0f); animExp(1f); armClose() }
    fun collapse() { if (!expanded) return; expanded = false; animExp(0f); main.removeCallbacks(autoClose); onClosed() }
    private fun armClose() { main.removeCallbacks(autoClose); if (IslandPrefs.collapse > 0 && cur?.kind != "music") main.postDelayed(autoClose, IslandPrefs.collapse * 1000L) }

    private fun animAct(to: Float) {
        if (abs(act - to) < .001f && actAnim?.isRunning != true) return
        actAnim?.cancel()
        actAnim = ValueAnimator.ofFloat(act, to).apply { duration = 260; interpolator = OvershootInterpolator(.8f); addUpdateListener { act = it.animatedValue as Float; apply() }; start() }
    }
    private fun animLine(to: Float) {
        if (abs(line - to) < .001f) return
        lineAnim?.cancel()
        lineAnim = ValueAnimator.ofFloat(line, to).apply { duration = if (to > line) 320 else 240; interpolator = if (to > line) OvershootInterpolator(.7f) else DecelerateInterpolator(); addUpdateListener { line = it.animatedValue as Float; apply() }; start() }
    }
    private fun animExp(to: Float) {
        expAnim?.cancel()
        expAnim = ValueAnimator.ofFloat(exp, to).apply { duration = if (to > exp) 360 else 260; interpolator = if (to > exp) OvershootInterpolator(.9f) else DecelerateInterpolator(); addUpdateListener { exp = it.animatedValue as Float; apply() }; start() }
    }

    private fun curW(): Float {
        val idle = if (cur == null && pinned()) restW + 2 * sideW else restW
        val pill = lerp(idle, restW + 2 * sideW, act.coerceIn(0f, 1.2f))
        return lerp(lerp(pill, maxW * .92f, line), maxW, exp)
    }
    private fun curH() = lerp(lerp(restH, restH + dp(6f), line), openH(cur?.kind), exp)
    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    private fun apply() {
        val showRest = IslandPrefs.rest || calibrating
        val visible = !wide && (cur != null || showRest || pinned() || exp > 0.01f)
        visibility = if (visible) VISIBLE else GONE
        onSize(max(1, curW().toInt()), max(1, curH().toInt()))
        invalidate()
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration?) {
        super.onConfigurationChanged(newConfig)
        wide = IslandPrefs.hideWide && newConfig?.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        apply()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        // a sideways slide on the pill: the next / previous song, or the alert goes away; any touch holds the peek and the closing
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { downX = e.rawX; downY = e.rawY; slid = false; main.removeCallbacks(endPeek) }
            MotionEvent.ACTION_MOVE -> if (!expanded && !slid && IslandPrefs.slide && cur != null && abs(e.rawX - downX) > dp(56f) && abs(e.rawX - downX) > 2 * abs(e.rawY - downY)) {
                slid = true
                val it = cur!!
                if (IslandPrefs.haptic) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                if (it.kind == "music") onTransport(if (e.rawX > downX) "next" else "prev")
                else { animLine(0f); onDismiss(it.id) }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (line > 0f && !expanded) main.postDelayed(endPeek, 1500)
        }
        if (slid) return true
        if (e.actionMasked == MotionEvent.ACTION_DOWN && expanded) main.removeCallbacks(autoClose)
        if (e.actionMasked == MotionEvent.ACTION_UP || e.actionMasked == MotionEvent.ACTION_CANCEL) { if (expanded) armClose() }
        return gestures.onTouchEvent(e)
    }

    /** The look of Pulse the island is drawn in (the pill of the phone looks; a window of the Windows looks). */
    // read from Pulse's own saved look (not the live one: an extra app open in front puts its own look there for a while)
    private var lookAt = 0L; private var lookId = "material"
    private val look: String get() {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lookAt > 2000L) { lookAt = now; lookId = runCatching { com.umutk.pulse.ownPrefs(context, "pulse_settings").getString("theme", "win11") }.getOrNull() ?: "win11" }
        return lookId
    }
    /** The colour of the words and signs: black on the grey Windows 95 face, white on the dark ones. */
    private val fg: Int get() = if (look == "win95") 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
    private fun fgA(a: Int): Int = (fg and 0x00FFFFFF) or (a shl 24)

    /** The island's body, as each look draws a small window or a pill. */
    private fun drawFrame(c: Canvas, w: Float, h: Float, r: Float) {
        val p = bg
        when (look) {
            "win95" -> {
                // the grey face with the raised bevel; opened, a navy title bar across the top
                p.shader = null; p.color = 0xFFC0C0C0.toInt(); c.drawRect(0f, 0f, w, h, p)
                val e = dp(1.5f)
                p.color = 0xFFFFFFFF.toInt(); c.drawRect(0f, 0f, w, e, p); c.drawRect(0f, 0f, e, h, p)
                p.color = 0xFF808080.toInt(); c.drawRect(0f, h - e * 2, w, h - e, p); c.drawRect(w - e * 2, 0f, w - e, h, p)
                p.color = 0xFF000000.toInt(); c.drawRect(0f, h - e, w, h, p); c.drawRect(w - e, 0f, w, h, p)
                if (exp > .05f) { p.shader = android.graphics.LinearGradient(0f, 0f, w, 0f, 0xFF000080.toInt(), 0xFF1084D0.toInt(), android.graphics.Shader.TileMode.CLAMP); p.alpha = (255 * exp).toInt(); c.drawRect(e * 2, e * 2, w - e * 2, e * 2 + dp(4f), p); p.shader = null; p.alpha = 255 }
            }
            "xp" -> {
                // Luna blue, the rounded top of an XP window and its light edge
                val rr = dp(8f)
                p.shader = android.graphics.LinearGradient(0f, 0f, 0f, h, intArrayOf(0xFF3D95FF.toInt(), 0xFF0058E6.toInt(), 0xFF0046C0.toInt()), floatArrayOf(0f, .45f, 1f), android.graphics.Shader.TileMode.CLAMP)
                c.drawRoundRect(0f, 0f, w, h, rr, rr, p); p.shader = null
                p.style = Paint.Style.STROKE; p.strokeWidth = dp(1f); p.color = 0xFF002B8F.toInt(); c.drawRoundRect(0f, 0f, w, h, rr, rr, p); p.style = Paint.Style.FILL
                p.color = 0x55FFFFFF; c.drawRect(rr, dp(1.5f), w - rr, dp(2.5f), p)
            }
            "win7" -> {
                // Aero glass: dark see-through with a white edge and a sheen over the top half
                val rr = dp(7f)
                p.shader = null; p.color = 0xD91B2836.toInt(); c.drawRoundRect(0f, 0f, w, h, rr, rr, p)
                p.shader = android.graphics.LinearGradient(0f, 0f, 0f, h / 2f, 0x55FFFFFF, 0x08FFFFFF, android.graphics.Shader.TileMode.CLAMP); c.drawRoundRect(0f, 0f, w, h / 2f, rr, rr, p); p.shader = null
                p.style = Paint.Style.STROKE; p.strokeWidth = dp(1f); p.color = 0x99FFFFFF.toInt(); c.drawRoundRect(dp(.5f), dp(.5f), w - dp(.5f), h - dp(.5f), rr, rr, p); p.style = Paint.Style.FILL
            }
            "win10" -> {
                // flat and square, with the accent along the left edge
                p.shader = null; p.color = 0xFF1F1F1F.toInt(); c.drawRect(0f, 0f, w, h, p)
                p.color = runCatching { com.umutk.pulse.Look.accent.let { a -> android.graphics.Color.argb(255, (a.red * 255).toInt(), (a.green * 255).toInt(), (a.blue * 255).toInt()) } }.getOrDefault(0xFF0078D7.toInt())
                c.drawRect(0f, 0f, dp(3f), h, p)
            }
            "win11" -> {
                // Mica: a softly see-through dark body, the small Windows 11 corner, a thin light edge
                val rr = minOf(r, dp(12f))
                p.shader = null; p.color = 0xE6202020.toInt(); c.drawRoundRect(0f, 0f, w, h, rr, rr, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = dp(1f); p.color = 0x33FFFFFF; c.drawRoundRect(dp(.5f), dp(.5f), w - dp(.5f), h - dp(.5f), rr, rr, p); p.style = Paint.Style.FILL
            }
            else -> { p.shader = null; p.color = bgColor(); c.drawRoundRect(0f, 0f, w, h, r, r, p) }
        }
    }
    /** The corner the content is clipped to, as the frame above draws it. */
    private fun frameCorner(h: Float, r: Float): Float = when (look) { "win95", "win10" -> 0f; "xp" -> dp(8f); "win7" -> dp(7f); "win11" -> minOf(r, dp(12f)); else -> r }

    private fun bgColor(): Int {
        val it = cur
        return when (IslandPrefs.style) {
            "accent" -> 0xFF1B1B22.toInt()
            "art" -> if (it != null && it.color != 0) darken(it.color) else 0xFF000000.toInt()
            else -> 0xFF000000.toInt()
        }
    }
    private fun darken(c: Int): Int { val f = .45f; return (0xFF shl 24) or (((c shr 16 and 255) * f).toInt() shl 16) or (((c shr 8 and 255) * f).toInt() shl 8) or ((c and 255) * f).toInt() }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val r = lerp(h / 2f, dp(30f), exp).coerceAtMost(h / 2f)
        rect.set(0f, 0f, w, h)
        drawFrame(c, w, h, r)
        if (calibrating) { bg.style = Paint.Style.STROKE; bg.strokeWidth = dp(1.5f); bg.color = 0xFF8C9EFF.toInt(); rect.inset(dp(.75f), dp(.75f)); c.drawRoundRect(rect, r, r, bg); bg.style = Paint.Style.FILL }
        val it = cur
        if (it == null) { if (pinned() && exp < .05f) drawPinned(c, w, h); return }
        hits.clear()
        // clip to the pill so nothing is drawn outside the rounded shape while it grows
        val fc = frameCorner(h, r)
        val clip = Path().apply { addRoundRect(0f, 0f, w, h, fc, fc, Path.Direction.CW) }
        c.save(); c.clipPath(clip)
        if (exp > .05f && it.kind == "music" && it.icon != null && IslandPrefs.artBack) drawSoftArt(c, it.icon, w, h, ((exp - .2f) / .8f).coerceIn(0f, 1f))
        if (line > .05f && exp < .5f) drawLine(c, it, w, h, (line * (1f - exp * 2f)).coerceIn(0f, 1f))
        if (exp < .98f) drawCompact(c, it, w, h, ((1f - exp * 1.4f) * (1f - line * 1.6f)).coerceIn(0f, 1f))
        if (exp > .05f) drawOpen(c, it, w, h, ((exp - .25f) / .75f).coerceIn(0f, 1f))
        c.restore()
    }

    private fun icon(c: Canvas, it: IslandItem, cx: Float, cy: Float, size: Float, alpha: Float, corner: Float = .26f) {
        val b = it.icon
        ink.alpha = (255 * alpha).toInt()
        if (b != null) {
            val s = size / 2f
            val p = Path().apply { addRoundRect(cx - s, cy - s, cx + s, cy + s, size * corner, size * corner, Path.Direction.CW) }
            c.save(); c.clipPath(p); c.drawBitmap(b, null, RectF(cx - s, cy - s, cx + s, cy + s), ink); c.restore()
        } else glyph(c, it.kind, cx, cy, size * .5f, alpha)
    }

    /** Small drawn signs for the alerts that come without a picture. */
    private fun glyph(c: Canvas, kind: String, cx: Float, cy: Float, s: Float, alpha: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = when (kind) { "charge" -> 0xFF4CD964.toInt(); "torch" -> 0xFFFFD60A.toInt(); "uninstall" -> 0xFFFF453A.toInt(); "bt", "headset" -> 0xFF0A84FF.toInt(); else -> fg }; this.alpha = (255 * alpha).toInt(); style = Paint.Style.FILL }
        val path = Path()
        when (kind) {
            "charge" -> { path.moveTo(cx + s * .15f, cy - s); path.lineTo(cx - s * .6f, cy + s * .12f); path.lineTo(cx - s * .05f, cy + s * .12f); path.lineTo(cx - s * .2f, cy + s); path.lineTo(cx + s * .6f, cy - s * .15f); path.lineTo(cx + s * .05f, cy - s * .15f); path.close() }
            "torch" -> { path.addRoundRect(cx - s * .5f, cy - s, cx + s * .5f, cy - s * .2f, s * .15f, s * .15f, Path.Direction.CW); path.addRect(cx - s * .3f, cy - s * .2f, cx + s * .3f, cy + s, Path.Direction.CW) }
            "volume" -> { path.moveTo(cx - s, cy - s * .35f); path.lineTo(cx - s * .4f, cy - s * .35f); path.lineTo(cx + s * .2f, cy - s * .85f); path.lineTo(cx + s * .2f, cy + s * .85f); path.lineTo(cx - s * .4f, cy + s * .35f); path.lineTo(cx - s, cy + s * .35f); path.close() }
            "bt", "headset" -> { p.style = Paint.Style.STROKE; p.strokeWidth = s * .28f; path.addArc(RectF(cx - s * .85f, cy - s * .9f, cx + s * .85f, cy + s * .6f), 180f, 180f); path.moveTo(cx - s * .85f, cy - s * .15f); path.lineTo(cx - s * .85f, cy + s * .7f); path.moveTo(cx + s * .85f, cy - s * .15f); path.lineTo(cx + s * .85f, cy + s * .7f) }
            "uninstall" -> { p.style = Paint.Style.STROKE; p.strokeWidth = s * .28f; path.moveTo(cx - s * .7f, cy - s * .7f); path.lineTo(cx + s * .7f, cy + s * .7f); path.moveTo(cx + s * .7f, cy - s * .7f); path.lineTo(cx - s * .7f, cy + s * .7f) }
            "music" -> { path.addCircle(cx - s * .35f, cy + s * .55f, s * .4f, Path.Direction.CW); path.addRect(cx - s * .0f, cy - s * .9f, cx + s * .3f, cy + s * .55f, Path.Direction.CW); path.addRect(cx, cy - s * .9f, cx + s * .9f, cy - s * .5f, Path.Direction.CW) }
            else -> path.addCircle(cx, cy, s * .7f, Path.Direction.CW)
        }
        c.drawPath(path, p)
    }

    // ---- the widened pill: a picture or sign at the left end, a live sign at the right end ----------------------------------------------------
    private fun drawCompact(c: Canvas, it: IslandItem, w: Float, h: Float, a: Float) {
        if (a <= 0f) return
        val pad = (h - dp(22f)) / 2f
        icon(c, it, pad + dp(11f), h / 2f, dp(22f), a, .5f)
        val rx = w - pad - dp(11f)
        ink.alpha = (255 * a).toInt()
        when {
            it.kind == "music" -> {
                // three bars that move with the song
                val t = System.currentTimeMillis() / 150.0
                for (i in 0..2) {
                    val hh = dp(if (it.playing) 5f + 7f * (0.5f + 0.5f * Math.sin(t + i * 1.7).toFloat()) else 5f)
                    val x = rx - dp(8f) + i * dp(6f)
                    ink.color = 0xFF30D158.toInt(); ink.alpha = (255 * a).toInt()
                    c.drawRoundRect(x - dp(2f), h / 2f - hh / 2f, x + dp(2f), h / 2f + hh / 2f, dp(2f), dp(2f), ink)
                }
                ink.color = fg
            }
            it.kind == "charge" -> { txt.textSize = dp(13f); txt.typeface = Typeface.DEFAULT_BOLD; txt.color = 0xFF4CD964.toInt(); txt.alpha = (255 * a).toInt(); txt.textAlign = Paint.Align.RIGHT; c.drawText(it.sub, w - pad - dp(2f), h / 2f + dp(4.5f), txt); txt.textAlign = Paint.Align.LEFT; txt.color = fg }
            it.level >= 0f -> { ink.color = fgA(0x55); ink.alpha = (110 * a).toInt(); val bx = w - pad - dp(40f); c.drawRoundRect(bx, h / 2f - dp(2f), bx + dp(40f), h / 2f + dp(2f), dp(2f), dp(2f), ink); ink.color = fg; ink.alpha = (255 * a).toInt(); c.drawRoundRect(bx, h / 2f - dp(2f), bx + dp(40f) * it.level, h / 2f + dp(2f), dp(2f), dp(2f), ink) }
            else -> { ink.color = 0xFF0A84FF.toInt(); ink.alpha = (255 * a).toInt(); c.drawCircle(rx, h / 2f, dp(3.5f), ink); ink.color = fg }
        }
    }

    // ---- the time and the battery beside the camera while nothing else is shown ----
    private fun drawPinned(c: Canvas, w: Float, h: Float) {
        txt.textSize = dp(13f); txt.typeface = Typeface.DEFAULT_BOLD; txt.color = fg; txt.alpha = 255
        val y = h / 2f + dp(4.5f); val pad = (h - dp(22f)) / 2f + dp(4f)
        if (IslandPrefs.pinClock) { txt.textAlign = Paint.Align.LEFT; c.drawText(android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date()), pad, y, txt) }
        if (IslandPrefs.pinBattery) {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager
            val pct = bm.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
            // a small ring that fills with the charge, the number inside it
            val cx = w - pad - dp(9f); val cy = h / 2f; val rr = dp(9f)
            ink.style = Paint.Style.STROKE; ink.strokeWidth = dp(2.2f); ink.color = fgA(0x44); c.drawCircle(cx, cy, rr, ink)
            ink.color = if (bm.isCharging) 0xFF4CD964.toInt() else if (pct <= 15) 0xFFFF453A.toInt() else fg
            c.drawArc(cx - rr, cy - rr, cx + rr, cy + rr, -90f, 360f * pct / 100f, false, ink); ink.style = Paint.Style.FILL; ink.color = fg
            txt.textSize = dp(8f); txt.textAlign = Paint.Align.CENTER; c.drawText("$pct", cx, cy + dp(3f), txt)
        }
        txt.textAlign = Paint.Align.LEFT
    }

    // ---- the one-line peek of a new alert: picture, title, then the text, as wide as the screen allows ----
    private fun drawLine(c: Canvas, it: IslandItem, w: Float, h: Float, a: Float) {
        if (a <= 0f) return
        val pad = (h - dp(24f)) / 2f
        icon(c, it, pad + dp(12f), h / 2f, dp(24f), a, .5f)
        val tx = pad + dp(32f); val room = w - tx - pad - dp(6f)
        if (it.kind == "music" && it.lyric != null) { drawLyric(c, it.lyric, it.sung, tx, h / 2f + dp(4.5f), room, dp(13.5f), a); return }
        txt.typeface = Typeface.DEFAULT_BOLD; txt.textSize = dp(13.5f); txt.color = fg; txt.alpha = (255 * a).toInt()
        val title = ellipsized(it.title, txt, room * .55f)
        c.drawText(title, tx, h / 2f + dp(4.5f), txt)
        val used = txt.measureText(title) + dp(8f)
        if (it.sub.isNotEmpty() && room - used > dp(30f)) {
            txt.typeface = Typeface.DEFAULT; txt.color = fgA(0xB3); txt.alpha = (180 * a).toInt()
            c.drawText(ellipsized(it.sub, txt, room - used), tx + used, h / 2f + dp(4.5f), txt)
        }
        txt.color = fg
    }

    /**
     * A lyric line: the letters sung are full colour, the rest dim (with word times); a whole line without word times is full colour.
     * A line too long for the room is shrunk a little first, then slides so the word being sung stays in sight.
     */
    private fun drawLyric(c: Canvas, s: String, sung: Int, x: Float, y: Float, room: Float, size: Float, a: Float) {
        txt.typeface = Typeface.DEFAULT_BOLD; txt.textSize = size
        var full = txt.measureText(s)
        if (full > room) { txt.textSize = max(size * .82f, size * room / full); full = txt.measureText(s) }
        val k = sung.coerceIn(0, s.length)
        val litW = if (sung >= 0) txt.measureText(s, 0, k) else full
        val shift = if (full <= room) 0f else (litW - room * .6f).coerceIn(0f, full - room)
        c.save(); c.clipRect(x, 0f, x + room, height.toFloat())
        if (sung < 0) { txt.color = fg; txt.alpha = (255 * a).toInt(); c.drawText(s, x - shift, y, txt) }
        else {
            txt.color = fgA(0x66); txt.alpha = (110 * a).toInt(); c.drawText(s, x - shift, y, txt)
            txt.color = fg; txt.alpha = (255 * a).toInt()
            c.save(); c.clipRect(x - shift, 0f, x - shift + litW, height.toFloat()); c.drawText(s, x - shift, y, txt); c.restore()
        }
        c.restore(); txt.color = fg
    }

    // ---- the opened song card's backdrop: its cover made soft (drawn tiny and stretched), darkened so the text stays clear ----
    private fun drawSoftArt(c: Canvas, b: android.graphics.Bitmap, w: Float, h: Float, a: Float) {
        if (softFor !== b) { softFor = b; softArt = runCatching { android.graphics.Bitmap.createScaledBitmap(b, 12, 12, true) }.getOrNull() }
        val s = softArt ?: return
        val p = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = (150 * a).toInt() }
        val side = max(w, h)
        c.drawBitmap(s, null, RectF(w / 2f - side / 2f, h / 2f - side / 2f, w / 2f + side / 2f, h / 2f + side / 2f), p)
        bg.color = 0x99000000.toInt(); c.drawRect(0f, 0f, w, h, bg)
    }

    // ---- the opened card -----------------------------------------------------------------------------------------------------------------------
    private fun ellipsized(s: String, p: Paint, room: Float) = TextUtils.ellipsize(s, android.text.TextPaint(p), room, TextUtils.TruncateAt.END).toString()

    private fun drawOpen(c: Canvas, it: IslandItem, w: Float, h: Float, a: Float) {
        val pad = dp(16f); val top = dp(14f)
        val ia = a.coerceIn(0f, 1f)
        val artS = if (it.kind == "music") dp(52f) else dp(44f)
        icon(c, it, pad + artS / 2f, top + artS / 2f, artS, ia)
        // the number of a bar (volume, charge) stands at the right end of the title row
        var right = w - pad
        if (it.level >= 0f && it.kind != "music") {
            txt.alpha = (255 * ia).toInt(); txt.typeface = Typeface.DEFAULT_BOLD; txt.textSize = dp(22f); txt.color = if (it.kind == "charge") 0xFF4CD964.toInt() else fg; txt.textAlign = Paint.Align.RIGHT
            val pct = "${(it.level.coerceIn(0f, 1f) * 100).toInt()}%"
            c.drawText(pct, right, top + artS / 2f + dp(8f), txt); txt.textAlign = Paint.Align.LEFT
            right -= txt.measureText(pct) + dp(10f)
        } else if (it.kind == "music") {
            // three bars that move with the song, at the right end of the title row
            val t = System.currentTimeMillis() / 150.0
            for (i in 0..2) {
                val hh = dp(if (it.playing) 6f + 12f * (0.5f + 0.5f * Math.sin(t + i * 1.7).toFloat()) else 6f)
                val x = w - pad - dp(14f) + i * dp(7f)
                ink.color = 0xFF30D158.toInt(); ink.alpha = (255 * ia).toInt()
                c.drawRoundRect(x - dp(2f), top + artS / 2f - hh / 2f, x + dp(2f), top + artS / 2f + hh / 2f, dp(2f), dp(2f), ink)
            }
            ink.color = fg
            right -= dp(26f)
        }
        val tx = pad + artS + dp(12f); val room = right - tx
        txt.alpha = (255 * ia).toInt(); txt.typeface = Typeface.DEFAULT_BOLD; txt.textSize = dp(16f); txt.color = fg
        val hasSub = it.sub.isNotEmpty()
        c.drawText(ellipsized(it.title, txt, room), tx, top + artS / 2f + (if (hasSub) -dp(2f) else dp(6f)), txt)
        txt.typeface = Typeface.DEFAULT; txt.textSize = dp(13f); txt.color = fgA(0xB3); txt.alpha = (180 * ia).toInt()
        if (it.kind == "music" && it.lyric != null) drawLyric(c, it.lyric, it.sung, tx, top + artS / 2f + dp(16f), room, dp(13f), ia)
        else if (hasSub) c.drawText(ellipsized(it.sub, txt, room), tx, top + artS / 2f + dp(16f), txt)
        txt.color = fg
        when {
            it.kind == "music" -> {
                // progress, then previous / play-pause / next
                val py = top + artS + dp(11f)
                ink.color = fgA(0x44); ink.alpha = (70 * ia).toInt()
                c.drawRoundRect(pad, py, w - pad, py + dp(4f), dp(2f), dp(2f), ink)
                if (it.progress >= 0f) { ink.color = fg; ink.alpha = (255 * ia).toInt(); c.drawRoundRect(pad, py, pad + (w - 2 * pad) * it.progress.coerceIn(0f, 1f), py + dp(4f), dp(2f), dp(2f), ink) }
                val cy = py + dp(27f); val cx = w / 2f
                ink.color = fg; ink.alpha = (255 * ia).toInt()
                tri(c, cx - dp(70f), cy, dp(11f), false); tri(c, cx - dp(70f) + dp(9f), cy, dp(11f), false)
                hits.add(RectF(cx - dp(96f), cy - dp(24f), cx - dp(44f), cy + dp(24f)) to { onTransport("prev") })
                if (it.playing) { c.drawRoundRect(cx - dp(9f), cy - dp(11f), cx - dp(2.5f), cy + dp(11f), dp(2f), dp(2f), ink); c.drawRoundRect(cx + dp(2.5f), cy - dp(11f), cx + dp(9f), cy + dp(11f), dp(2f), dp(2f), ink) } else tri(c, cx - dp(7f), cy, dp(13f), true)
                hits.add(RectF(cx - dp(32f), cy - dp(26f), cx + dp(32f), cy + dp(26f)) to { onTransport("toggle") })
                tri(c, cx + dp(52f), cy, dp(11f), true); tri(c, cx + dp(61f), cy, dp(11f), true)
                hits.add(RectF(cx + dp(44f), cy - dp(24f), cx + dp(96f), cy + dp(24f)) to { onTransport("next") })
            }
            it.level >= 0f -> {
                val py = top + artS + dp(11f)
                ink.color = fgA(0x44); ink.alpha = (70 * ia).toInt(); c.drawRoundRect(pad, py, w - pad, py + dp(8f), dp(4f), dp(4f), ink)
                ink.color = if (it.kind == "charge") 0xFF4CD964.toInt() else fg; ink.alpha = (255 * ia).toInt()
                c.drawRoundRect(pad, py, pad + (w - 2 * pad) * it.level.coerceIn(0f, 1f), py + dp(8f), dp(4f), dp(4f), ink); ink.color = fg
            }
            it.acts.isNotEmpty() -> {
                var x = w - pad
                txt.typeface = Typeface.DEFAULT_BOLD; txt.textSize = dp(14f)
                it.acts.reversed().forEach { ac ->
                    val tw = txt.measureText(ac.label); val bw = tw + dp(28f); val by = h - dp(14f) - dp(36f)
                    val r = RectF(x - bw, by, x, by + dp(36f))
                    ink.color = fgA(0x33); ink.alpha = (60 * ia).toInt(); c.drawRoundRect(r, dp(18f), dp(18f), ink)
                    txt.color = fg; txt.alpha = (255 * ia).toInt(); c.drawText(ac.label, r.left + dp(14f), r.centerY() + dp(5f), txt)
                    hits.add(r to { ac.run(); collapse() })
                    x -= bw + dp(8f)
                }
                ink.color = fg
            }
        }
    }

    private fun tri(c: Canvas, cx: Float, cy: Float, s: Float, right: Boolean) {
        val p = Path()
        if (right) { p.moveTo(cx - s * .5f, cy - s); p.lineTo(cx + s * .7f, cy); p.lineTo(cx - s * .5f, cy + s) } else { p.moveTo(cx + s * .5f, cy - s); p.lineTo(cx - s * .7f, cy); p.lineTo(cx + s * .5f, cy + s) }
        p.close(); c.drawPath(p, ink)
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); if (pinned()) main.post(clockTick) }
    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); main.removeCallbacksAndMessages(null); actAnim?.cancel(); expAnim?.cancel(); lineAnim?.cancel() }
}
