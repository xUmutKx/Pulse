package com.umutk.pulse.extras.island

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.GestureDetector
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The island itself, drawn by hand: a pill that rests over the camera, widens for what is going on (a small picture on the left, a sign on the right)
 * and opens into a card with the song controls or the buttons of the alert. How it looks and moves comes from the look's [IslandLookStyle]:
 * the Material look follows Expressive Cutout (near-black, a soft shadow, tonal buttons, springs), the Windows looks are small windows of their own kind,
 * and every part of it can be changed for every look. Its size is reported through [onSize] every frame, so the window around it is never bigger than
 * the island (touches outside it go to the app below). With [preview] it draws in the middle of its own box instead (the settings page shows it so).
 */
class IslandView(ctx: Context, val preview: Boolean = false) : View(ctx) {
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
    /** A slide or a gesture took the alert away (the service forgets it). */
    var onDismiss: (String) -> Unit = {}

    /** The look the preview is drawn in (null: Pulse's own look). */
    var previewLook: String? = null
        set(v) { field = v; apply() }
    /** Privacy dots: 1 camera, 2 microphone, 4 location. */
    var dots = 0
        set(v) { if (field != v) { field = v; apply() } }
    /** wifi / cell / none, and the number of unread notifications, for the resting pill. */
    var net = ""
        set(v) { if (field != v) { field = v; if (cur == null) invalidate() } }
    var unread = 0
        set(v) { if (field != v) { field = v; if (cur == null) invalidate() } }
    /** The lock screen is up. */
    var locked = false
        set(v) { if (field != v) { field = v; apply() } }
    /** The window behind the island blurs what is under it (the service hosts it so); the shadow then stays off, the blur has its own edge. */
    var blurHost = false
        set(v) { if (field != v) { field = v; apply() } }
    /** How far an opened notch-style card has pulled up to the top edge (0..1); the service moves the window by it. */
    val notchPull get() = if (st.design == "notch") exp else 0f
    /** Whether the island is opened now. */
    val isOpen get() = expanded

    private var line = 0f      // 0 pill, 1 the wide one-line peek of a new alert
    private var lineAnim: ValueAnimator? = null
    private val endPeek = Runnable { animLine(0f) }
    private var downX = 0f; private var downY = 0f; private var slid = false
    private var wide = false
    private var cur0Lyric: String? = null
    private val clockTick = object : Runnable { override fun run() { if (cur == null && IslandPrefs.pinned()) { apply(); main.postDelayed(this, 20_000) } } }
    private var softArt: Bitmap? = null; private var softFor: Bitmap? = null
    private val hits = ArrayList<Pair<RectF, () -> Unit>>()
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bmp = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val body = Path()
    private var actAnim: ValueAnimator? = null
    private var expAnim: ValueAnimator? = null
    private val tick = object : Runnable { override fun run() { if (cur?.playing == true && (cur?.kind == "music" || cur?.kind == "ai")) { invalidate(); main.postDelayed(this, 60) } } }
    private val autoClose = Runnable { collapse() }

    private fun dp(v: Float) = v * d

    // ---- the look ---------------------------------------------------------------------------------------------------------------------------------
    // read from Pulse's own saved look (not the live one: an extra app open in front puts its own look there for a while)
    private var lookAt = 0L; private var lookId = "material"
    val look: String get() {
        previewLook?.let { return it }
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lookAt > 2000L) { lookAt = now; lookId = IslandStyle.currentLook(context) }
        return lookId
    }
    private val st: IslandLookStyle get() = IslandStyle.of(context, look)
    private val phone get() = look in setOf("material", "amoled", "oneui", "coloros")
    private val motion get() = IslandMotion(st)

    /** Re-reads the look (its set was changed in the settings). */
    fun restyle() { lookAt = 0L; apply() }

    // ---- sizes ------------------------------------------------------------------------------------------------------------------------------------
    private val screenW get() = if (preview && width > 0) width.toFloat() else resources.displayMetrics.widthPixels.toFloat()
    private val restW get() = dp(IslandPrefs.w)
    private val restH get() = dp(IslandPrefs.h)
    private val sideW get() = dp(44f)
    private val maxW get() = min(dp(340f), screenW - dp(24f))
    private val openW get() = if (st.design == "notch") screenW else (screenW * st.openW / 100f).coerceIn(min(dp(220f), screenW), max(dp(220f), screenW - dp(8f)))
    private val dotsW get() = if (dots == 0 || !IslandPrefs.dots) 0f else if (IslandPrefs.dotStack == "column") dp(14f) else dp(6f + 9f * Integer.bitCount(dots))
    private fun hdr(it: IslandItem?) = it != null && ((IslandPrefs.showApp && it.app.isNotEmpty()) || (IslandPrefs.showTime && it.kind == "notif"))
    private fun openH(it: IslandItem?): Float {
        val k = it?.kind
        val base = when {
            it == null -> 92f
            k == "music" -> 124f + (if (IslandPrefs.appTime && it.dur > 0) 14f else 0f)
            it.acts.isNotEmpty() -> 14f + 44f + 12f + st.btnH + 14f
            k == "shot" -> 112f
            else -> 92f
        }
        return dp(base + (if (hdr(it)) 14f else 0f) + st.openH)
    }
    /** The room the shadow needs around the body (none on top: the island hangs from there). */
    private val margin get() = if (preview) 0f else if (st.shadow && !blurHost && st.bg != "clear" && st.oBg != "clear") dp(st.shadowDp * 1.6f) else 0f

    private fun curW(): Float {
        val idle = (if (cur == null && IslandPrefs.pinned()) restW + 2 * sideW else restW) + dotsW * (1f - exp)
        val pill = lerp(idle, restW + 2 * sideW + dotsW, act.coerceIn(0f, 1.2f))
        return lerp(lerp(pill, maxW * .92f, line), openW, exp)
    }
    private fun curH() = lerp(lerp(restH, restH + dp(6f), line), openH(cur), exp)
    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    /** The body's corners now: top-left, top-right, bottom-right, bottom-left. */
    fun corners(w: Float = curW(), h: Float = curH()): FloatArray {
        val s = st; val cap = min(w, h) / 2f
        fun closed(v: Float) = if (v < 0f) h / 2f else dp(v)
        fun open(v: Float) = if (v < 0f) dp(30f) else dp(v)
        val notch = s.design == "notch"
        val tl = lerp(closed(s.rTL), if (notch) 0f else open(s.oTL), exp)
        val tr = lerp(closed(s.rTR), if (notch) 0f else open(s.oTR), exp)
        val br = lerp(closed(s.rBR), open(s.oBR), exp)
        val bl = lerp(closed(s.rBL), open(s.oBL), exp)
        return floatArrayOf(tl.coerceIn(0f, cap), tr.coerceIn(0f, cap), br.coerceIn(0f, cap), bl.coerceIn(0f, cap))
    }

    // ---- gestures ---------------------------------------------------------------------------------------------------------------------------------
    private var ox = 0f; private var oy = 0f

    private fun run(a: String, dir: Int = 0) {
        val it = cur
        when (a) {
            "expand" -> if (it != null) expand() else if (!preview) onLong()
            "shrink" -> collapse()
            "open" -> { val tap = it?.onTap; if (tap != null && !preview) { tap(); collapse() } else if (it != null && !expanded) expand() else collapse() }
            "dismiss" -> if (it != null) { animLine(0f); if (expanded) collapse(); onDismiss(it.id) }
            "skip" -> if (it != null) { if (it.kind == "music") onTransport(if (dir > 0) "next" else "prev") else run("dismiss") }
            "settings" -> if (!preview) onLong()
        }
    }

    private val gestures = GestureDetector(ctx, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent) = true
        override fun onSingleTapUp(e: MotionEvent): Boolean {
            if (expanded) {
                hits.firstOrNull { it.first.contains(e.x - ox, e.y - oy) }?.let { it.second(); return true }
                // a tap on the card itself opens what it is about (the song's app, the notification), as set
                run(IslandPrefs.gTapOpen); return true
            }
            if (cur != null) run(IslandPrefs.gTap) else if (!preview) onLong()
            return true
        }
        override fun onLongPress(e: MotionEvent) { if (IslandPrefs.haptic && !preview) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); run(IslandPrefs.gLong) }
        override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
            if (e1 == null || slid) return false
            if (abs(e2.y - e1.y) < dp(24f) || abs(e2.y - e1.y) < abs(e2.x - e1.x)) return false
            run(if (e2.y < e1.y) IslandPrefs.gUp else IslandPrefs.gDown); return true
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
        if (changed && next != null && next.kind != "music" && !expanded && IslandPrefs.haptic && !preview) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        val quiet = next != null && next.pkg.isNotEmpty() && next.pkg in IslandPrefs.quietApps
        // a new notification may open the card at once (after Expressive Cutout); else a new alert (not a song, which stays) peeks as one wide line first
        if (changed && next != null && next.kind == "notif" && IslandPrefs.autoExpand && !quiet && !preview) expand()
        else if (changed && next != null && next.kind != "music" && !expanded && IslandPrefs.peek) { animLine(1f); main.removeCallbacks(endPeek); main.postDelayed(endPeek, 2600) }
        // a song with a line being sung stays wide, the line across it; when the lyrics pause it settles back into the pill
        if (next?.kind == "music" && !expanded) { if (next.lyric != null) { main.removeCallbacks(endPeek); animLine(1f) } else if (line > 0f && lineAnim?.isRunning != true) animLine(0f) }
        if (next?.kind == "music" && next.lyric != null && next.lyric != cur0Lyric) invalidate()
        cur0Lyric = next?.lyric
        if (next == null) { main.removeCallbacks(endPeek); animLine(0f); main.removeCallbacks(clockTick); if (IslandPrefs.pinned()) main.post(clockTick) }
        // Pulse AI at work: the island stays wide with the answer as it is written; when it is done it settles back after a moment
        if (next?.kind == "ai" && !expanded) {
            if (next.playing && next.sub.isNotEmpty()) { main.removeCallbacks(endPeek); animLine(1f) }
            else if (!next.playing && line > 0f) { main.removeCallbacks(endPeek); main.postDelayed(endPeek, 3200) }
        }
        main.removeCallbacks(tick); if (next != null && next.playing && (next.kind == "music" || next.kind == "ai")) main.post(tick)
        apply()
    }

    fun expand() {
        val it = cur ?: return
        if (expanded || (it.pkg.isNotEmpty() && it.pkg in IslandPrefs.quietApps)) return
        expanded = true; main.removeCallbacks(endPeek); animLine(0f); animExp(1f); armClose()
    }
    fun collapse() { if (!expanded) return; expanded = false; animExp(0f); main.removeCallbacks(autoClose); onClosed() }
    private fun armClose() { main.removeCallbacks(autoClose); if (!preview && IslandPrefs.collapse > 0 && cur?.kind != "music") main.postDelayed(autoClose, IslandPrefs.collapse * 1000L) }

    private fun animAct(to: Float) {
        if (abs(act - to) < .001f && actAnim?.isRunning != true) return
        actAnim?.cancel()
        val (ip, len) = motion.spec(to > act)
        actAnim = ValueAnimator.ofFloat(act, to).apply { duration = len; interpolator = ip; addUpdateListener { act = it.animatedValue as Float; apply() }; start() }
    }
    private fun animLine(to: Float) {
        if (abs(line - to) < .001f) return
        lineAnim?.cancel()
        val (ip, len) = motion.spec(to > line)
        lineAnim = ValueAnimator.ofFloat(line, to).apply { duration = len; interpolator = ip; addUpdateListener { line = it.animatedValue as Float; apply() }; start() }
    }
    private fun animExp(to: Float) {
        expAnim?.cancel()
        // a card that joins the screen's edge moves firmly (no bounce past the edge)
        val (ip, len) = motion.spec(to > exp, firm = st.design == "notch")
        expAnim = ValueAnimator.ofFloat(exp, to).apply { duration = len; interpolator = ip; addUpdateListener { exp = it.animatedValue as Float; apply() }; start() }
    }

    private fun apply() {
        val showRest = IslandPrefs.rest || calibrating || preview
        val hidden = !preview && (wide || (locked && IslandPrefs.hideLock))
        val visible = !hidden && (cur != null || showRest || IslandPrefs.pinned() || exp > 0.01f || (dots != 0 && IslandPrefs.dots))
        visibility = if (visible) VISIBLE else GONE
        val m = margin
        if (!preview) onSize(max(1, (curW() + 2 * m).toInt()), max(1, (curH() + m).toInt()))
        invalidate()
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration?) {
        super.onConfigurationChanged(newConfig)
        wide = IslandPrefs.hideWide && newConfig?.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        apply()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        // a sideways slide: the next / previous song, or the alert goes away (as set); any touch holds the peek and the closing
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { downX = e.rawX; downY = e.rawY; slid = false; main.removeCallbacks(endPeek) }
            MotionEvent.ACTION_MOVE -> if (!slid && cur != null && abs(e.rawX - downX) > dp(56f) && abs(e.rawX - downX) > 2 * abs(e.rawY - downY)) {
                val a = if (e.rawX > downX) IslandPrefs.gRight else IslandPrefs.gLeft
                if (a != "none") {
                    slid = true
                    if (IslandPrefs.haptic && !preview) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    run(a, if (e.rawX > downX) 1 else -1)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (line > 0f && !expanded) main.postDelayed(endPeek, 1500)
        }
        if (slid) return true
        if (e.actionMasked == MotionEvent.ACTION_DOWN && expanded) main.removeCallbacks(autoClose)
        if (e.actionMasked == MotionEvent.ACTION_UP || e.actionMasked == MotionEvent.ACTION_CANCEL) { if (expanded) armClose() }
        return gestures.onTouchEvent(e)
    }

    // ---- colours ----------------------------------------------------------------------------------------------------------------------------------
    private fun lookAccent(): Int = runCatching {
        val a = com.umutk.pulse.Look.accent
        android.graphics.Color.argb(255, (a.red * 255).toInt(), (a.green * 255).toInt(), (a.blue * 255).toInt())
    }.getOrDefault(0xFF0078D7.toInt())

    /** The accent of buttons and bars: the set's own, else Material You on the phone looks, the look's accent on the Windows ones. */
    private fun accent(): Int = st.accent.takeIf { it != 0 } ?: if (phone) IslandStyle.primary(context) else lookAccent()

    /** The main colour a body mode stands for (what the text has to read on). */
    private fun baseOf(mode: String, c1: Int, c2: Int): Int = when (mode) {
        "black", "clear" -> 0xFF000000.toInt()
        "gradient" -> IslandStyle.mix(c1, c2, .5f)
        "dynamic" -> IslandStyle.surfaceHigh(context)
        "art" -> cur?.color?.takeIf { it != 0 }?.let { darken(it) } ?: 0xFF000000.toInt()
        else -> c1
    }
    private val openNow get() = exp > .5f
    /** The colour of the words and signs: the set's own, else black or white, whichever reads on the body. */
    private val fg: Int get() {
        val s = st
        if (s.textColor != 0) return s.textColor or (0xFF shl 24)
        val mode = if (openNow) s.oBg else s.bg
        val base = if (openNow) baseOf(s.oBg, s.oColor, s.oColor2) else baseOf(s.bg, s.bgColor, s.bgColor2)
        val a = if (openNow) s.oAlpha else s.bgAlpha
        // a see-through body shows the app below: white words (with a shadow) read best there unless the tint is strong and light
        val see = mode == "clear" || ((blurHost || mode == "glass") && a < .6f)
        return if (see) 0xFFFFFFFF.toInt() else IslandStyle.readableOn(base)
    }
    private fun fgA(a: Int): Int = (fg and 0x00FFFFFF) or (a shl 24)
    private fun tone(it: IslandItem, own: Int): Int = IslandPrefs.colorOf(it.kind).takeIf { it != 0 } ?: own
    private fun darken(c: Int): Int { val f = .45f; return (0xFF shl 24) or (((c shr 16 and 255) * f).toInt() shl 16) or (((c shr 8 and 255) * f).toInt() shl 8) or ((c and 255) * f).toInt() }

    // ---- the body -------------------------------------------------------------------------------------------------------------------------------
    private fun fillFor(p: Paint, mode: String, c1: Int, c2: Int, dir: String, alpha: Float, w: Float, h: Float) {
        p.shader = null; p.style = Paint.Style.FILL
        val a = alpha.coerceIn(0f, 1f)
        when (mode) {
            "black" -> p.color = IslandStyle.withAlpha(0xFF000000.toInt(), a)
            "gradient" -> {
                p.color = 0xFF000000.toInt()
                val x1 = if (dir == "v") 0f else w; val y1 = if (dir == "h") 0f else h
                p.shader = LinearGradient(0f, 0f, x1, y1, IslandStyle.withAlpha(c1, a), IslandStyle.withAlpha(c2, a), Shader.TileMode.CLAMP)
            }
            "glass" -> p.color = IslandStyle.withAlpha(c1, a * .6f)
            "clear" -> p.color = 0
            "dynamic" -> p.color = IslandStyle.withAlpha(IslandStyle.surfaceHigh(context), a)
            "art" -> p.color = IslandStyle.withAlpha(baseOf("art", c1, c2), a)
            else -> p.color = IslandStyle.withAlpha(c1, a)
        }
    }

    /** The body of one state (closed or opened): its fill, and for "look" each look's own window. */
    private fun drawBody(c: Canvas, w: Float, h: Float, mode: String, c1: Int, c2: Int, dir: String, alpha: Float, fade: Float, shadow: Boolean) {
        val p = bg
        if (mode == "look") { drawLookFrame(c, w, h, c1, alpha, fade, shadow); return }
        fillFor(p, mode, c1, c2, dir, alpha, w, h)
        val paintA = if (p.shader != null) 255 else android.graphics.Color.alpha(p.color)
        p.alpha = (paintA * fade).toInt()
        if (shadow) shadowOn(p)
        if (paintA > 0) c.drawPath(body, p)
        p.clearShadowLayer(); p.shader = null
        if (mode == "glass") {
            // a see-through body: a faint sheen over the top and a light edge, so it still reads as a thing over the app below
            c.save(); c.clipPath(body)
            p.shader = LinearGradient(0f, 0f, 0f, h * .6f, 0x22FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP); p.color = 0xFF000000.toInt(); p.alpha = (255 * fade).toInt(); c.drawRect(0f, 0f, w, h, p); p.shader = null
            c.restore()
            p.style = Paint.Style.STROKE; p.strokeWidth = dp(1f); p.color = 0x40FFFFFF; p.alpha = (0x40 * fade).toInt(); c.drawPath(body, p); p.style = Paint.Style.FILL
        }
    }

    private fun shadowOn(p: Paint) {
        // a soft shadow under the body (hardware canvases draw it from Android 9 on)
        if (Build.VERSION.SDK_INT >= 28) p.setShadowLayer(dp(st.shadowDp), 0f, dp(st.shadowDp * .35f), 0x73000000)
    }

    /** "look": the island as each look draws a small window or a pill, in the set's colour. */
    private fun drawLookFrame(c: Canvas, w: Float, h: Float, col: Int, alpha: Float, fade: Float, shadow: Boolean) {
        val p = bg; p.shader = null; p.style = Paint.Style.FILL
        val a = (alpha * fade).coerceIn(0f, 1f)
        fun fill(color: Int) { p.color = color; p.alpha = (android.graphics.Color.alpha(color) * a).toInt(); if (shadow) shadowOn(p); c.drawPath(body, p); p.clearShadowLayer() }
        fun solid(color: Int) { p.color = color; p.alpha = (255 * a).toInt() }
        when (look) {
            "win95" -> {
                // the grey face with the raised bevel; opened, a navy title bar across the top
                fill(col or (0xFF shl 24))
                c.save(); c.clipPath(body)
                val e = dp(1.5f)
                solid(0xFFFFFFFF.toInt()); c.drawRect(0f, 0f, w, e, p); c.drawRect(0f, 0f, e, h, p)
                solid(0xFF808080.toInt()); c.drawRect(0f, h - e * 2, w, h - e, p); c.drawRect(w - e * 2, 0f, w - e, h, p)
                solid(0xFF000000.toInt()); c.drawRect(0f, h - e, w, h, p); c.drawRect(w - e, 0f, w, h, p)
                if (exp > .05f) { p.shader = LinearGradient(0f, 0f, w, 0f, 0xFF000080.toInt(), 0xFF1084D0.toInt(), Shader.TileMode.CLAMP); solid(0xFF000000.toInt()); p.alpha = (255 * exp * a).toInt(); c.drawRect(e * 2, e * 2, w - e * 2, e * 2 + dp(4f), p); p.shader = null }
                c.restore()
            }
            "xp" -> {
                // Luna blue (the set's colour in the middle), the light edge of an XP window
                p.shader = LinearGradient(0f, 0f, 0f, h, intArrayOf(IslandStyle.mix(col, 0xFFFFFFFF.toInt(), .25f), col, IslandStyle.mix(col, 0xFF000000.toInt(), .18f)), floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP)
                solid(0xFF000000.toInt()); if (shadow) shadowOn(p); c.drawPath(body, p); p.clearShadowLayer(); p.shader = null
                p.style = Paint.Style.STROKE; p.strokeWidth = dp(1f); solid(IslandStyle.mix(col, 0xFF000000.toInt(), .5f)); c.drawPath(body, p); p.style = Paint.Style.FILL
                p.color = 0x55FFFFFF; p.alpha = (0x55 * a).toInt(); c.drawRect(dp(8f), dp(1.5f), w - dp(8f), dp(2.5f), p)
            }
            "win7" -> {
                // Aero glass: dark see-through with a white edge and a sheen over the top half
                fill(col)
                c.save(); c.clipPath(body)
                p.shader = LinearGradient(0f, 0f, 0f, h / 2f, 0x55FFFFFF, 0x08FFFFFF, Shader.TileMode.CLAMP); solid(0xFF000000.toInt()); c.drawRect(0f, 0f, w, h / 2f, p); p.shader = null
                c.restore()
                p.style = Paint.Style.STROKE; p.strokeWidth = dp(1f); p.color = 0x99FFFFFF.toInt(); p.alpha = (0x99 * a).toInt(); c.drawPath(body, p); p.style = Paint.Style.FILL
            }
            "win10" -> {
                // flat, with the accent along the left edge
                fill(col)
                c.save(); c.clipPath(body); solid(accent()); c.drawRect(0f, 0f, dp(3f), h, p); c.restore()
            }
            "win11" -> {
                // Mica: a softly see-through dark body and a thin light edge
                fill(col)
                p.style = Paint.Style.STROKE; p.strokeWidth = dp(1f); p.color = 0x33FFFFFF; p.alpha = (0x33 * a).toInt(); c.drawPath(body, p); p.style = Paint.Style.FILL
            }
            else -> fill(col)
        }
    }

    private fun drawStroke(c: Canvas) {
        val s = st
        if (!s.stroke) return
        bg.shader = null; bg.style = Paint.Style.STROKE; bg.strokeWidth = dp(s.strokeDp) * 2f; bg.color = IslandStyle.withAlpha(s.strokeColor, s.strokeAlpha)
        c.save(); c.clipPath(body); c.drawPath(body, bg); c.restore()   // inside the edge only, so the window never cuts it
        bg.style = Paint.Style.FILL
    }

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val glowColors = intArrayOf(0xFFD97757.toInt(), 0xFFFFC857.toInt(), 0xFF7EE787.toInt(), 0xFF58A6FF.toInt(), 0xFFBC8CFF.toInt(), 0xFFD97757.toInt())

    /** A ring of light turning around the inside of the edge (Claude Chat's ring), soft and wide under a thin bright line. */
    private fun drawGlow(c: Canvas, w: Float, h: Float) {
        val turn = (System.currentTimeMillis() % 2400L) / 2400f * 360f
        val g = android.graphics.SweepGradient(w / 2f, h / 2f, glowColors, null)
        g.setLocalMatrix(android.graphics.Matrix().apply { postRotate(turn, w / 2f, h / 2f) })
        glowPaint.shader = g
        c.save(); c.clipPath(body)   // inside the edge only, so the window never cuts it
        glowPaint.strokeWidth = dp(7f); glowPaint.alpha = 70; c.drawPath(body, glowPaint)
        glowPaint.strokeWidth = dp(3f); glowPaint.alpha = 255; c.drawPath(body, glowPaint)
        c.restore()
    }

    override fun onDraw(c: Canvas) {
        val s = st
        val w = curW(); val h = curH()
        ox = (width - w) / 2f; oy = if (preview) ((height - h) / 2f).coerceIn(0f, dp(18f)) else 0f
        c.save(); c.translate(ox, oy)
        val r = corners(w, h)
        body.reset(); body.addRoundRect(RectF(0f, 0f, w, h), floatArrayOf(r[0], r[0], r[1], r[1], r[2], r[2], r[3], r[3]), Path.Direction.CW)
        val shadow = margin > 0f || (preview && s.shadow && s.bg != "clear")
        // the closed body, and the opened one fading in over it when the two differ
        val differs = s.openBg != "same"
        drawBody(c, w, h, s.bg, s.bgColor, s.bgColor2, s.bgDir, s.bgAlpha, if (differs) 1f - exp * .999f else 1f, shadow)
        if (differs && exp > .001f) drawBody(c, w, h, s.oBg, s.oColor, s.oColor2, s.oDir, s.oAlpha, exp, false)
        drawStroke(c)
        cur?.let { if (it.glow && it.playing) drawGlow(c, w, h) }
        if (calibrating) { bg.style = Paint.Style.STROKE; bg.strokeWidth = dp(1.5f); bg.color = 0xFF8C9EFF.toInt(); c.drawPath(body, bg); bg.style = Paint.Style.FILL }
        // words on a body that is not there (clear) get a shadow of their own
        val clear = (if (openNow) s.oBg else s.bg) == "clear"
        if (clear && Build.VERSION.SDK_INT >= 28) txt.setShadowLayer(dp(3f), 0f, dp(1f), 0xCC000000.toInt()) else txt.clearShadowLayer()
        txt.color = fg; ink.color = fg
        val it = cur
        hits.clear()
        c.save(); c.clipPath(body)
        val dw = dotsW * (1f - exp); val dl = if (IslandPrefs.dotSide == "left") dw else 0f
        if (it == null) {
            if (IslandPrefs.pinned() && exp < .05f) { c.save(); c.translate(dl, 0f); drawEmpty(c, w - dw, h); c.restore() }
        } else {
            if (exp > .05f && it.kind == "music" && it.icon != null && IslandPrefs.artBack) drawSoftArt(c, it.icon, w, h, ((exp - .2f) / .8f).coerceIn(0f, 1f))
            c.save(); c.translate(dl, 0f)
            if (line > .05f && exp < .5f) drawLine(c, it, w - dw, h, (line * (1f - exp * 2f)).coerceIn(0f, 1f))
            if (exp < .98f) drawCompact(c, it, w - dw, h, ((1f - exp * 1.4f) * (1f - line * 1.6f)).coerceIn(0f, 1f))
            c.restore()
            if (exp > .05f) drawOpen(c, it, w, h, ((exp - .25f) / .75f).coerceIn(0f, 1f))
        }
        if (dw > 0f) drawDots(c, if (IslandPrefs.dotSide == "left") 0f else w - dw, dw, h, (1f - exp * 2f).coerceIn(0f, 1f))
        c.restore()
        c.restore()
    }

    // ---- privacy dots: the camera, the microphone and the location in use (after Expressive Cutout) ----------------------------------------------
    private fun drawDots(c: Canvas, x: Float, w: Float, h: Float, a: Float) {
        if (a <= 0f) return
        val on = listOf(1 to IslandPrefs.dotCamColor, 2 to IslandPrefs.dotMicColor, 4 to IslandPrefs.dotLocColor).filter { dots and it.first != 0 }
        val rr = dp(3.2f)
        val col = IslandPrefs.dotStack == "column"
        on.forEachIndexed { i, (_, color) ->
            ink.color = color; ink.alpha = (255 * a).toInt()
            if (col) { val step = dp(8f); val y0 = h / 2f - step * (on.size - 1) / 2f; c.drawCircle(x + w / 2f, y0 + i * step, rr, ink) }
            else { val step = dp(9f); val x0 = x + w / 2f - step * (on.size - 1) / 2f; c.drawCircle(x0 + i * step, h / 2f, rr, ink) }
        }
        ink.color = fg; ink.alpha = 255
    }

    // ---- pictures ---------------------------------------------------------------------------------------------------------------------------------
    private fun iconCorner(): Float = when (st.iconShape) {
        "circle" -> .5f; "squircle" -> .36f; "rounded" -> .22f; "square" -> 0f
        else -> when (look) { "win95", "win10" -> 0f; "xp", "win7", "win11" -> .2f; else -> .5f }
    }
    private fun iconFilter(): android.graphics.ColorFilter? = when (st.iconTint) {
        "mono" -> PorterDuffColorFilter(fg, PorterDuff.Mode.SRC_IN)
        "accent" -> PorterDuffColorFilter(accent(), PorterDuff.Mode.SRC_IN)
        else -> null
    }

    private fun icon(c: Canvas, it: IslandItem, cx: Float, cy: Float, size0: Float, alpha: Float, spin: Boolean = false) {
        // Pulse AI's mascot hops and sways while the model answers
        if (it.kind == "ai" && it.playing) {
            val t = (System.currentTimeMillis() % 900L) / 900f * 2f * Math.PI.toFloat()
            c.save(); c.translate(0f, -abs(kotlin.math.sin(t)) * size0 * .14f); c.rotate(kotlin.math.sin(t) * 9f, cx, cy)
            iconBody(c, it, cx, cy, size0, alpha, spin)
            c.restore()
        } else iconBody(c, it, cx, cy, size0, alpha, spin)
    }

    private fun iconBody(c: Canvas, it: IslandItem, cx: Float, cy: Float, size0: Float, alpha: Float, spin: Boolean) {
        val size = size0 * st.iconScale.coerceIn(.6f, 1.6f)
        val b = it.icon
        if (b != null) {
            val s = size / 2f
            val turning = spin && IslandPrefs.spinArt && it.kind == "music" && it.playing
            val corner = if (turning) .5f else iconCorner()
            bmp.alpha = (255 * alpha).toInt(); bmp.colorFilter = if (it.kind == "music") null else iconFilter()
            val p = Path().apply { addRoundRect(cx - s, cy - s, cx + s, cy + s, size * corner, size * corner, Path.Direction.CW) }
            c.save(); c.clipPath(p)
            if (turning) c.rotate((System.currentTimeMillis() % 9000L) / 9000f * 360f, cx, cy)
            c.drawBitmap(b, null, RectF(cx - s, cy - s, cx + s, cy + s), bmp)
            c.restore()
            if (turning) { ink.color = 0xFF000000.toInt(); ink.alpha = (200 * alpha).toInt(); c.drawCircle(cx, cy, size * .09f, ink); ink.color = fg }
            bmp.colorFilter = null
        } else glyph(c, it, cx, cy, size * .5f, alpha)
    }

    /** Small drawn signs for the alerts that come without a picture. */
    private fun glyph(c: Canvas, it: IslandItem, cx: Float, cy: Float, s: Float, alpha: Float) {
        val kind = it.kind
        val own = when (kind) { "charge" -> 0xFF4CD964.toInt(); "unplug" -> 0xFFFF9F0A.toInt(); "torch" -> 0xFFFFD60A.toInt(); "uninstall" -> 0xFFFF453A.toInt(); "bt", "headset" -> 0xFF0A84FF.toInt(); "usb" -> 0xFF64D2FF.toInt(); "unlock" -> 0xFF30D158.toInt(); else -> fg }
        val color = when (st.iconTint) { "mono" -> fg; "accent" -> accent(); else -> tone(it, own) }
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; this.alpha = (255 * alpha).toInt(); style = Paint.Style.FILL }
        val path = Path()
        when (kind) {
            "charge", "unplug" -> { path.moveTo(cx + s * .15f, cy - s); path.lineTo(cx - s * .6f, cy + s * .12f); path.lineTo(cx - s * .05f, cy + s * .12f); path.lineTo(cx - s * .2f, cy + s); path.lineTo(cx + s * .6f, cy - s * .15f); path.lineTo(cx + s * .05f, cy - s * .15f); path.close() }
            "torch" -> { path.addRoundRect(cx - s * .5f, cy - s, cx + s * .5f, cy - s * .2f, s * .15f, s * .15f, Path.Direction.CW); path.addRect(cx - s * .3f, cy - s * .2f, cx + s * .3f, cy + s, Path.Direction.CW) }
            "volume" -> { path.moveTo(cx - s, cy - s * .35f); path.lineTo(cx - s * .4f, cy - s * .35f); path.lineTo(cx + s * .2f, cy - s * .85f); path.lineTo(cx + s * .2f, cy + s * .85f); path.lineTo(cx - s * .4f, cy + s * .35f); path.lineTo(cx - s, cy + s * .35f); path.close() }
            "bt", "headset" -> { p.style = Paint.Style.STROKE; p.strokeWidth = s * .28f; path.addArc(RectF(cx - s * .85f, cy - s * .9f, cx + s * .85f, cy + s * .6f), 180f, 180f); path.moveTo(cx - s * .85f, cy - s * .15f); path.lineTo(cx - s * .85f, cy + s * .7f); path.moveTo(cx + s * .85f, cy - s * .15f); path.lineTo(cx + s * .85f, cy + s * .7f) }
            "uninstall" -> { p.style = Paint.Style.STROKE; p.strokeWidth = s * .28f; path.moveTo(cx - s * .7f, cy - s * .7f); path.lineTo(cx + s * .7f, cy + s * .7f); path.moveTo(cx + s * .7f, cy - s * .7f); path.lineTo(cx - s * .7f, cy + s * .7f) }
            "music" -> { path.addCircle(cx - s * .35f, cy + s * .55f, s * .4f, Path.Direction.CW); path.addRect(cx - s * .0f, cy - s * .9f, cx + s * .3f, cy + s * .55f, Path.Direction.CW); path.addRect(cx, cy - s * .9f, cx + s * .9f, cy - s * .5f, Path.Direction.CW) }
            "usb" -> { p.style = Paint.Style.STROKE; p.strokeWidth = s * .22f; path.moveTo(cx, cy + s); path.lineTo(cx, cy - s * .8f); path.moveTo(cx, cy + s * .1f); path.lineTo(cx - s * .6f, cy - s * .3f); path.moveTo(cx, cy + s * .4f); path.lineTo(cx + s * .6f, cy) }
            "unlock" -> { p.style = Paint.Style.STROKE; p.strokeWidth = s * .24f; path.addRoundRect(cx - s * .7f, cy - s * .1f, cx + s * .7f, cy + s * .9f, s * .15f, s * .15f, Path.Direction.CW); path.addArc(RectF(cx - s * .45f, cy - s * .9f, cx + s * .45f, cy + s * .1f), 180f, 160f) }
            else -> path.addCircle(cx, cy, s * .7f, Path.Direction.CW)
        }
        c.drawPath(path, p)
    }

    // ---- the widened pill: a picture or sign at the left end, a live sign at the right end ----------------------------------------------------
    private fun bars(c: Canvas, it: IslandItem, rx: Float, cy: Float, big: Boolean, a: Float) {
        // three bars that move with the song
        val t = System.currentTimeMillis() / 150.0
        val col = tone(it, if (st.accent != 0) st.accent else if (phone) IslandStyle.primary(context) else 0xFF30D158.toInt())
        for (i in 0..2) {
            val lo = if (big) 6f else 5f; val hi = if (big) 12f else 7f
            val hh = dp(if (it.playing) lo + hi * (0.5f + 0.5f * Math.sin(t + i * 1.7).toFloat()) else lo)
            val x = rx + i * dp(if (big) 7f else 6f)
            ink.color = col; ink.alpha = (255 * a).toInt()
            c.drawRoundRect(x - dp(2f), cy - hh / 2f, x + dp(2f), cy + hh / 2f, dp(2f), dp(2f), ink)
        }
        ink.color = fg
    }

    /** Three dots that bounce one after the other while Pulse AI answers. */
    private fun aiDots(c: Canvas, it: IslandItem, rx: Float, cy: Float, a: Float) {
        val t = System.currentTimeMillis() / 160.0
        ink.color = tone(it, if (it.color != 0) it.color else accent())
        for (i in 0..2) {
            val y = cy - dp(3.5f) * abs(Math.sin(t - i * .9).toFloat())
            ink.alpha = (255 * a).toInt()
            c.drawCircle(rx - dp(12f) + i * dp(6f), y, dp(2.4f), ink)
        }
        ink.color = fg
    }

    private fun drawCompact(c: Canvas, it: IslandItem, w: Float, h: Float, a: Float) {
        if (a <= 0f) return
        val pad = (h - dp(22f)) / 2f
        icon(c, it, pad + dp(11f), h / 2f, dp(22f), a, spin = true)
        val rx = w - pad - dp(11f)
        ink.alpha = (255 * a).toInt()
        when {
            it.kind == "music" -> bars(c, it, rx - dp(8f), h / 2f, false, a)
            it.kind == "ai" && it.playing -> aiDots(c, it, rx, h / 2f, a)
            it.kind == "charge" -> { txt.textSize = dp(13f); txt.typeface = Typeface.DEFAULT_BOLD; txt.color = tone(it, 0xFF4CD964.toInt()); txt.alpha = (255 * a).toInt(); txt.textAlign = Paint.Align.RIGHT; c.drawText(it.sub, w - pad - dp(2f), h / 2f + dp(4.5f), txt); txt.textAlign = Paint.Align.LEFT; txt.color = fg }
            it.level >= 0f -> { val bx = w - pad - dp(40f); bar(c, bx, bx + dp(40f), h / 2f - dp(2f), it.level, tone(it, fg), false, a, small = true) }
            else -> { ink.color = tone(it, if (it.color != 0 && st.iconTint == "app") it.color else accent()); ink.alpha = (255 * a).toInt(); c.drawCircle(rx, h / 2f, dp(3.5f), ink); ink.color = fg }
        }
    }

    // ---- the resting pill: a clock, the date, the battery, the network, unread notifications or words, beside the camera ----
    private fun drawEmpty(c: Canvas, w: Float, h: Float) {
        val pad = (h - dp(22f)) / 2f + dp(4f)
        widget(c, IslandPrefs.emptyLeft, pad, h, false)
        widget(c, IslandPrefs.emptyRight, w - pad, h, true)
        txt.textAlign = Paint.Align.LEFT
    }

    private fun widget(c: Canvas, kind: String, x: Float, h: Float, right: Boolean) {
        val y = h / 2f + dp(4.5f)
        txt.textSize = dp(13f) * st.textScale; txt.typeface = Typeface.DEFAULT_BOLD; txt.color = fg; txt.alpha = 255
        txt.textAlign = if (right) Paint.Align.RIGHT else Paint.Align.LEFT
        fun words(s: String) { c.drawText(ellipsized(s, txt, sideW + dp(10f)), x, y, txt) }
        when (kind) {
            "clock" -> words(android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date()))
            "date" -> words(android.text.format.DateFormat.format("EEE d", java.util.Date()).toString())
            "text" -> words(IslandPrefs.emptyText)
            "battery" -> battery(c, x, h, right)
            "network" -> network(c, if (right) x - dp(9f) else x + dp(9f), h / 2f)
            "unread" -> if (unread > 0) {
                val s = if (unread > 99) "99+" else "$unread"
                txt.textSize = dp(11f); val tw = txt.measureText(s) + dp(12f); val l = if (right) x - tw else x
                ink.color = accent(); c.drawRoundRect(l, h / 2f - dp(8f), l + tw, h / 2f + dp(8f), dp(8f), dp(8f), ink)
                txt.color = IslandStyle.readableOn(accent()); txt.textAlign = Paint.Align.CENTER; c.drawText(s, l + tw / 2f, h / 2f + dp(4f), txt); txt.color = fg; ink.color = fg
            }
        }
    }

    private fun battery(c: Canvas, x: Float, h: Float, right: Boolean) {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager
        val pct = bm.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
        val charging = Build.VERSION.SDK_INT >= 23 && bm.isCharging
        val col = if (charging) 0xFF4CD964.toInt() else if (pct <= 15) 0xFFFF453A.toInt() else fg
        val cy = h / 2f
        val next = IslandPrefs.batPct == "next"; val inside = IslandPrefs.batPct == "inside"
        txt.textSize = dp(11f); val nw = if (next) txt.measureText("$pct%") + dp(4f) else 0f
        if (IslandPrefs.batLook == "pill") {
            // a battery on its side that fills with the charge
            val bw = dp(if (inside) 26f else 22f); val bh = dp(12f)
            val l = if (right) x - bw - dp(3f) - nw else x + nw
            ink.style = Paint.Style.STROKE; ink.strokeWidth = dp(1.3f); ink.color = fgA(0x88); c.drawRoundRect(l, cy - bh / 2f, l + bw, cy + bh / 2f, dp(3.5f), dp(3.5f), ink); ink.style = Paint.Style.FILL
            c.drawRoundRect(l + bw + dp(1f), cy - dp(2.5f), l + bw + dp(2.6f), cy + dp(2.5f), dp(1f), dp(1f), ink)
            ink.color = col; c.drawRoundRect(l + dp(2f), cy - bh / 2f + dp(2f), l + dp(2f) + (bw - dp(4f)) * pct / 100f, cy + bh / 2f - dp(2f), dp(2f), dp(2f), ink)
            if (inside) { txt.textSize = dp(8.5f); txt.textAlign = Paint.Align.CENTER; txt.color = IslandStyle.readableOn(col); c.drawText("$pct", l + bw / 2f, cy + dp(3f), txt) }
        } else {
            // a small ring that fills with the charge, the number inside it
            val rr = dp(9f)
            val cx = if (right) x - rr - nw else x + rr + nw
            ink.style = Paint.Style.STROKE; ink.strokeWidth = dp(2.2f); ink.color = fgA(0x44); c.drawCircle(cx, cy, rr, ink)
            ink.color = col; c.drawArc(cx - rr, cy - rr, cx + rr, cy + rr, -90f, 360f * pct / 100f, false, ink); ink.style = Paint.Style.FILL
            if (inside) { txt.textSize = dp(8f); txt.textAlign = Paint.Align.CENTER; txt.color = fg; c.drawText("$pct", cx, cy + dp(3f), txt) }
        }
        if (next) { txt.textSize = dp(11f); txt.color = fg; txt.textAlign = if (right) Paint.Align.RIGHT else Paint.Align.LEFT; c.drawText("$pct%", x, cy + dp(4f), txt) }
        ink.color = fg; txt.color = fg
    }

    private fun network(c: Canvas, cx: Float, cy: Float) {
        ink.color = fg
        fun steps(color: Int) { ink.color = color; for (i in 0..3) { val bh = dp(3f + 2.5f * i); val x = cx - dp(7f) + i * dp(4.2f); c.drawRoundRect(x, cy + dp(5f) - bh, x + dp(2.8f), cy + dp(5f), dp(1f), dp(1f), ink) } }
        when (net) {
            "wifi" -> { ink.style = Paint.Style.STROKE; ink.strokeWidth = dp(1.8f); ink.strokeCap = Paint.Cap.ROUND
                for (i in 1..3) { val r = dp(3.2f * i); c.drawArc(cx - r, cy + dp(5f) - r, cx + r, cy + dp(5f) + r, 225f, 90f, false, ink) }
                ink.style = Paint.Style.FILL; c.drawCircle(cx, cy + dp(5f), dp(1.4f), ink) }
            "cell" -> steps(fg)
            else -> { steps(fgA(0x77)); ink.color = 0xFFFF453A.toInt(); ink.style = Paint.Style.STROKE; ink.strokeWidth = dp(1.6f); c.drawLine(cx - dp(8f), cy - dp(6f), cx + dp(8f), cy + dp(6f), ink); ink.style = Paint.Style.FILL }
        }
        ink.color = fg; ink.strokeCap = Paint.Cap.BUTT
    }

    // ---- the one-line peek of a new alert: picture, title, then the text, as wide as the screen allows ----
    private fun drawLine(c: Canvas, it: IslandItem, w: Float, h: Float, a: Float) {
        if (a <= 0f) return
        val pad = (h - dp(24f)) / 2f
        icon(c, it, pad + dp(12f), h / 2f, dp(24f), a, spin = true)
        val tx = pad + dp(32f); val room = w - tx - pad - dp(6f)
        if (it.kind == "music" && it.lyric != null) { drawLyric(c, it.lyric, it.sung, tx, h / 2f + dp(4.5f), room, dp(13.5f), a); return }
        txt.typeface = Typeface.DEFAULT_BOLD; txt.textSize = dp(13.5f) * st.textScale; txt.color = fg; txt.alpha = (255 * a).toInt()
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
    private fun drawLyric(c: Canvas, s0: String, sung0: Int, x: Float, y: Float, room: Float, size: Float, a: Float) {
        txt.typeface = Typeface.DEFAULT_BOLD; txt.textSize = size * st.textScale
        var s = s0; var sung = sung0
        var full = txt.measureText(s)
        if (full > room) { txt.textSize = max(txt.textSize * .82f, txt.textSize * room / full); full = txt.measureText(s) }
        // still too long: only the words that fit around the one being sung, a page at a time (no sliding line)
        if (full > room) {
            val words = Regex("\\S+\\s*").findAll(s).toList()
            var start = 0; var pageStart = 0; var pageEnd = s.length
            val at = if (sung >= 0) sung.coerceIn(0, s.length) else 0
            while (start < words.size) {
                var end = start; var w = 0f
                while (end < words.size && (end == start || w + txt.measureText(words[end].value.trimEnd()) <= room)) { w += txt.measureText(words[end].value); end++ }
                val from = words[start].range.first; val to = if (end < words.size) words[end].range.first else s.length
                pageStart = from; pageEnd = to
                if (at < to || end >= words.size) break
                start = end
            }
            s = s.substring(pageStart, pageEnd).trimEnd(); sung = if (sung >= 0) (sung - pageStart).coerceIn(0, s.length) else -1
            full = txt.measureText(s)
        }
        val k = sung.coerceIn(0, s.length)
        val litW = if (sung >= 0) txt.measureText(s, 0, k) else full
        val hh = curH()
        c.save(); c.clipRect(x, 0f, x + room, hh)
        // white letters with a thin black outline: clear over any wallpaper or app colour
        txt.style = Paint.Style.STROKE; txt.strokeWidth = dp(2.2f); txt.strokeJoin = Paint.Join.ROUND; txt.color = 0xFF000000.toInt(); txt.alpha = (200 * a).toInt()
        c.drawText(s, x, y, txt)
        txt.style = Paint.Style.FILL
        if (sung < 0) { txt.color = 0xFFFFFFFF.toInt(); txt.alpha = (255 * a).toInt(); c.drawText(s, x, y, txt) }
        else {
            txt.color = 0xFFFFFFFF.toInt(); txt.alpha = (120 * a).toInt(); c.drawText(s, x, y, txt)
            txt.alpha = (255 * a).toInt()
            c.save(); c.clipRect(x, 0f, x + litW, hh); c.drawText(s, x, y, txt); c.restore()
        }
        c.restore(); txt.color = fg
    }

    // ---- the opened song card's backdrop: its cover made soft (drawn tiny and stretched), darkened so the text stays clear ----
    private fun drawSoftArt(c: Canvas, b: Bitmap, w: Float, h: Float, a: Float) {
        if (softFor !== b) { softFor = b; softArt = runCatching { Bitmap.createScaledBitmap(b, 12, 12, true) }.getOrNull() }
        val s = softArt ?: return
        val p = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = (150 * a).toInt() }
        val side = max(w, h)
        c.drawBitmap(s, null, RectF(w / 2f - side / 2f, h / 2f - side / 2f, w / 2f + side / 2f, h / 2f + side / 2f), p)
        bg.shader = null; bg.color = 0x99000000.toInt(); bg.alpha = (0x99 * a).toInt(); c.drawRect(0f, 0f, w, h, bg)
    }

    // ---- bars: a song's progress, a volume, a charge ----------------------------------------------------------------------------------------------
    /** A bar from [x0] to [x1] whose top is [y]: a line, a thick one, a wave (the played part moves while a song plays) or XP's blocks. */
    private fun bar(c: Canvas, x0: Float, x1: Float, y: Float, frac: Float, color: Int, moving: Boolean, a: Float, small: Boolean = false) {
        val f = frac.coerceIn(0f, 1f)
        val track = fgA(0x44)
        val style = if (small && st.bar == "wavy") "line" else st.bar
        val th = dp(when (style) { "thick" -> if (small) 5f else 8f; "blocks" -> if (small) 6f else 10f; else -> 4f })
        ink.style = Paint.Style.FILL
        when (style) {
            "blocks" -> {
                ink.style = Paint.Style.STROKE; ink.strokeWidth = dp(1f); ink.color = fgA(0x88); ink.alpha = (0x88 * a).toInt(); c.drawRect(x0, y, x1, y + th, ink); ink.style = Paint.Style.FILL
                val bw = dp(if (small) 4f else 7f); val gap = dp(2f); var x = x0 + dp(2f); val end = x0 + (x1 - x0) * f
                ink.color = color; ink.alpha = (255 * a).toInt()
                while (x + bw <= end - dp(1f)) { c.drawRect(x, y + dp(2f), x + bw, y + th - dp(2f), ink); x += bw + gap }
            }
            "wavy" -> {
                val mid = y + th / 2f; val px = x0 + (x1 - x0) * f
                ink.color = track; ink.alpha = (0x44 * a).toInt(); c.drawRoundRect(px, mid - dp(2f), x1, mid + dp(2f), dp(2f), dp(2f), ink)
                ink.style = Paint.Style.STROKE; ink.strokeWidth = dp(3.5f); ink.strokeCap = Paint.Cap.ROUND; ink.color = color; ink.alpha = (255 * a).toInt()
                val phase = if (moving) (System.currentTimeMillis() % 1200L) / 1200f * 2f * Math.PI.toFloat() else 0f
                val wl = dp(18f); val amp = dp(3f)
                fun yy(x: Float) = mid + amp * kotlin.math.sin((x - x0) / wl * 2f * Math.PI.toFloat() - phase)
                if (px > x0) {
                    val p = Path(); var x = x0; p.moveTo(x, yy(x))
                    while (x < px) { x = min(px, x + dp(2f)); p.lineTo(x, yy(x)) }
                    c.drawPath(p, ink)
                }
                ink.style = Paint.Style.FILL; ink.strokeCap = Paint.Cap.BUTT
                c.drawRoundRect(px - dp(2f), mid - dp(7f), px + dp(2f), mid + dp(7f), dp(2f), dp(2f), ink)
            }
            else -> {
                val r = th / 2f
                ink.color = track; ink.alpha = (0x44 * a).toInt(); c.drawRoundRect(x0, y, x1, y + th, r, r, ink)
                ink.color = color; ink.alpha = (255 * a).toInt(); if (f > 0f) c.drawRoundRect(x0, y, x0 + (x1 - x0) * f, y + th, r, r, ink)
            }
        }
        ink.color = fg; ink.alpha = 255
    }

    // ---- buttons -----------------------------------------------------------------------------------------------------------------------------------
    private fun button(c: Canvas, r: RectF, label: String, a: Float) {
        val s = st
        val style = if (s.btnStyle == "look" && phone) "tonal" else s.btnStyle
        val rad = when (s.btnShape) { "square" -> 0f; "rounded" -> min(r.height() / 2f, dp(if (look == "win11") 4f else 10f)); else -> r.height() / 2f }
        val base = s.btnColor.takeIf { it != 0 } ?: accent()
        var textColor = fg
        val p = ink; p.shader = null; p.style = Paint.Style.FILL
        fun fill(color: Int) { p.color = color; p.alpha = (android.graphics.Color.alpha(color) * a).toInt(); c.drawRoundRect(r, rad, rad, p) }
        fun edge(color: Int, wd: Float = 1f) { p.style = Paint.Style.STROKE; p.strokeWidth = dp(wd); p.color = color; p.alpha = (android.graphics.Color.alpha(color) * a).toInt(); c.drawRoundRect(r, rad, rad, p); p.style = Paint.Style.FILL }
        fun solid(color: Int) { p.color = color; p.alpha = (255 * a).toInt() }
        when (style) {
            "filled" -> { fill(base); textColor = IslandStyle.readableOn(base) }
            "you" -> {
                val bc = if (s.btnColor != 0) s.btnColor else IslandStyle.primaryContainer(context)
                fill(bc); textColor = if (s.btnColor != 0) IslandStyle.readableOn(bc) else IslandStyle.onPrimaryContainer(context)
            }
            "outlined" -> { edge(if (s.btnColor != 0) s.btnColor else IslandStyle.withAlpha(fg, .45f), 1.2f); textColor = if (s.btnColor != 0) s.btnColor else fg }
            "text" -> textColor = base
            "look" -> when (look) {
                "win95" -> {
                    // a raised grey button
                    fill(0xFFC0C0C0.toInt()); val e = dp(1.2f)
                    solid(0xFFFFFFFF.toInt()); c.drawRect(r.left, r.top, r.right, r.top + e, p); c.drawRect(r.left, r.top, r.left + e, r.bottom, p)
                    solid(0xFF808080.toInt()); c.drawRect(r.left, r.bottom - e * 2, r.right, r.bottom - e, p); c.drawRect(r.right - e * 2, r.top, r.right - e, r.bottom, p)
                    solid(0xFF000000.toInt()); c.drawRect(r.left, r.bottom - e, r.right, r.bottom, p); c.drawRect(r.right - e, r.top, r.right, r.bottom, p)
                    textColor = 0xFF000000.toInt()
                }
                "xp" -> {
                    p.shader = LinearGradient(0f, r.top, 0f, r.bottom, 0xFFFFFFFF.toInt(), 0xFFECE9D8.toInt(), Shader.TileMode.CLAMP); solid(0xFF000000.toInt()); c.drawRoundRect(r, rad, rad, p); p.shader = null
                    edge(0xFF003C74.toInt()); textColor = 0xFF000000.toInt()
                }
                "win7" -> {
                    p.shader = LinearGradient(0f, r.top, 0f, r.bottom, intArrayOf(0xFFF2F2F2.toInt(), 0xFFEBEBEB.toInt(), 0xFFDDDDDD.toInt(), 0xFFCFCFCF.toInt()), floatArrayOf(0f, .49f, .5f, 1f), Shader.TileMode.CLAMP)
                    solid(0xFF000000.toInt()); c.drawRoundRect(r, rad, rad, p); p.shader = null
                    edge(0xFF707070.toInt()); textColor = 0xFF000000.toInt()
                }
                "win10" -> { fill(0xFF333333.toInt()); edge(0x33FFFFFF, 2f); textColor = 0xFFFFFFFF.toInt() }
                "win11" -> { fill(0x14FFFFFF); edge(0x1FFFFFFF); textColor = fg }
                else -> fill(IslandStyle.withAlpha(fg, .2f))
            }
            else -> {
                // tonal: Material 3's secondary container, or the set's colour made soft on the body
                if (s.btnColor != 0) { fill(IslandStyle.mix(0xFF1C1C1E.toInt(), s.btnColor, .35f)); textColor = IslandStyle.mix(s.btnColor, 0xFFFFFFFF.toInt(), .55f) }
                else if (phone) { fill(IslandStyle.secondaryContainer(context)); textColor = IslandStyle.onSecondaryContainer(context) }
                else { fill(IslandStyle.withAlpha(fg, .16f)); textColor = fg }
            }
        }
        txt.typeface = Typeface.DEFAULT_BOLD; txt.textSize = min(dp(14f) * s.textScale, r.height() * .42f); txt.color = textColor; txt.alpha = (255 * a).toInt()
        txt.textAlign = Paint.Align.CENTER
        c.drawText(ellipsized(label, txt, r.width() - dp(12f)), r.centerX(), r.centerY() + txt.textSize * .36f, txt)
        txt.textAlign = Paint.Align.LEFT; txt.color = fg; p.color = fg
    }

    // ---- the opened card -----------------------------------------------------------------------------------------------------------------------
    private fun ellipsized(s: String, p: Paint, room: Float) = TextUtils.ellipsize(s, android.text.TextPaint(p), max(1f, room), TextUtils.TruncateAt.END).toString()

    private fun clock(ms: Long): String { val s = (ms / 1000).coerceAtLeast(0); return "%d:%02d".format(java.util.Locale.ROOT, s / 60, s % 60) }

    private fun drawOpen(c: Canvas, it: IslandItem, w: Float, h: Float, a: Float) {
        val s = st
        val pad = dp(16f)
        val ia = a.coerceIn(0f, 1f)
        // a header with the app's name (and when it came)
        var top = dp(14f)
        if (hdr(it)) {
            val parts = ArrayList<String>()
            if (IslandPrefs.showApp && it.app.isNotEmpty()) parts.add(it.app)
            if (IslandPrefs.showTime && it.kind == "notif") parts.add(android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date(it.at)))
            txt.typeface = Typeface.DEFAULT_BOLD; txt.textSize = dp(11f) * s.textScale; txt.color = fgA(0xA0); txt.alpha = (0xA0 * ia).toInt()
            c.drawText(ellipsized(parts.joinToString("  ·  "), txt, w - 2 * pad), pad, top + dp(9f), txt)
            top += dp(14f)
        }
        val artS = if (it.kind == "music") dp(52f) else dp(44f)
        icon(c, it, pad + artS / 2f, top + artS / 2f, artS, ia)
        // the number of a bar (volume, charge) stands at the right end of the title row
        var right = w - pad
        if (it.level >= 0f && it.kind != "music") {
            txt.alpha = (255 * ia).toInt(); txt.typeface = Typeface.DEFAULT_BOLD; txt.textSize = dp(22f) * s.textScale; txt.color = tone(it, if (it.kind == "charge") 0xFF4CD964.toInt() else fg); txt.alpha = (255 * ia).toInt(); txt.textAlign = Paint.Align.RIGHT
            val pct = "${(it.level.coerceIn(0f, 1f) * 100).toInt()}%"
            c.drawText(pct, right, top + artS / 2f + dp(8f), txt); txt.textAlign = Paint.Align.LEFT
            right -= txt.measureText(pct) + dp(10f)
        } else if (it.kind == "music") {
            bars(c, it, w - pad - dp(14f), top + artS / 2f, true, ia)
            right -= dp(26f)
        }
        val tx = pad + artS + dp(12f); val room = right - tx
        txt.typeface = if (s.boldTitle) Typeface.DEFAULT_BOLD else Typeface.DEFAULT; txt.textSize = dp(16f) * s.textScale; txt.color = fg; txt.alpha = (255 * ia).toInt()
        val hasSub = it.sub.isNotEmpty() || (it.kind == "music" && it.lyric != null)
        c.drawText(ellipsized(it.title, txt, room), tx, top + artS / 2f + (if (hasSub) -dp(2f) else dp(6f)), txt)
        txt.typeface = Typeface.DEFAULT; txt.textSize = dp(13f) * s.textScale; txt.color = fgA(0xB3); txt.alpha = (180 * ia).toInt()
        if (it.kind == "music" && it.lyric != null) drawLyric(c, it.lyric, it.sung, tx, top + artS / 2f + dp(16f), room, dp(13f), ia)
        else if (it.sub.isNotEmpty()) c.drawText(ellipsized(it.sub, txt, room), tx, top + artS / 2f + dp(16f), txt)
        txt.color = fg
        val barCol = tone(it, if (s.accent != 0) s.accent else if (phone && it.kind == "music") IslandStyle.primary(context) else fg)
        when {
            it.kind == "music" -> {
                // progress (and the time played and left), then previous / play-pause / next
                var py = top + artS + dp(11f)
                bar(c, pad, w - pad, py, if (it.progress >= 0f) it.progress else 0f, barCol, it.playing, ia)
                if (IslandPrefs.appTime && it.dur > 0) {
                    txt.textSize = dp(10.5f); txt.typeface = Typeface.DEFAULT; txt.color = fgA(0x99); txt.alpha = (0x99 * ia).toInt()
                    val pos = if (it.pos >= 0) it.pos else (it.progress.coerceIn(0f, 1f) * it.dur).toLong()
                    c.drawText(clock(pos), pad, py + dp(22f), txt)
                    txt.textAlign = Paint.Align.RIGHT; c.drawText("-" + clock(it.dur - pos), w - pad, py + dp(22f), txt); txt.textAlign = Paint.Align.LEFT; txt.color = fg
                    py += dp(14f)
                }
                val cy = py + dp(27f); val cx = w / 2f
                ink.color = fg; ink.alpha = (255 * ia).toInt()
                tri(c, cx - dp(70f), cy, dp(11f), false); tri(c, cx - dp(70f) + dp(9f), cy, dp(11f), false)
                hits.add(RectF(cx - dp(96f), cy - dp(24f), cx - dp(44f), cy + dp(24f)) to { onTransport("prev") })
                // the play button sits on a disc on the phone looks (Expressive), bare on the Windows ones
                if (phone && s.btnStyle != "text") {
                    val filled = s.btnStyle == "filled" || s.btnStyle == "you"
                    val disc = if (s.btnStyle == "you") IslandStyle.primaryContainer(context) else if (filled) accent() else IslandStyle.withAlpha(fg, .14f)
                    ink.color = disc; ink.alpha = (android.graphics.Color.alpha(disc) * ia).toInt(); c.drawCircle(cx, cy, dp(22f), ink)
                    ink.color = if (s.btnStyle == "you") IslandStyle.onPrimaryContainer(context) else if (filled) IslandStyle.readableOn(accent()) else fg; ink.alpha = (255 * ia).toInt()
                }
                if (it.playing) { c.drawRoundRect(cx - dp(8f), cy - dp(10f), cx - dp(2.5f), cy + dp(10f), dp(2f), dp(2f), ink); c.drawRoundRect(cx + dp(2.5f), cy - dp(10f), cx + dp(8f), cy + dp(10f), dp(2f), dp(2f), ink) } else tri(c, cx + dp(1.5f), cy, dp(11f), true)
                ink.color = fg; ink.alpha = (255 * ia).toInt()
                hits.add(RectF(cx - dp(32f), cy - dp(26f), cx + dp(32f), cy + dp(26f)) to { onTransport("toggle") })
                tri(c, cx + dp(52f), cy, dp(11f), true); tri(c, cx + dp(61f), cy, dp(11f), true)
                hits.add(RectF(cx + dp(44f), cy - dp(24f), cx + dp(96f), cy + dp(24f)) to { onTransport("next") })
            }
            it.level >= 0f -> bar(c, pad, w - pad, top + artS + dp(11f), it.level, tone(it, if (it.kind == "charge") 0xFF4CD964.toInt() else barCol), false, ia)
            it.acts.isNotEmpty() -> {
                // the buttons along the bottom, as tall as set, lined up as set (all the width: each takes an equal share)
                val bh = dp(s.btnH); val by = h - dp(14f) - bh; val gap = dp(8f)
                txt.typeface = Typeface.DEFAULT_BOLD; txt.textSize = min(dp(14f) * s.textScale, bh * .42f)
                val acts = it.acts.take(3)
                if (s.btnAlign == "full") {
                    val bw = (w - 2 * pad - gap * (acts.size - 1)) / acts.size
                    acts.forEachIndexed { i, ac -> val r = RectF(pad + i * (bw + gap), by, pad + i * (bw + gap) + bw, by + bh); button(c, r, ac.label, ia); hits.add(r to { ac.run(); collapse() }) }
                } else {
                    val share = (w - 2 * pad - gap * (acts.size - 1)) / acts.size
                    val widths = acts.map { (txt.measureText(it.label) + dp(32f)).coerceAtMost(share) }
                    val total = widths.sum() + gap * (acts.size - 1)
                    var x = when (s.btnAlign) { "center" -> (w - total) / 2f; "right" -> w - pad - total; else -> pad }
                    acts.forEachIndexed { i, ac -> val r = RectF(x, by, x + widths[i], by + bh); button(c, r, ac.label, ia); hits.add(r to { ac.run(); collapse() }); x += widths[i] + gap }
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

    override fun onAttachedToWindow() { super.onAttachedToWindow(); if (IslandPrefs.pinned()) main.post(clockTick); if ((cur?.kind == "music" || cur?.kind == "ai") && cur?.playing == true) main.post(tick) }
    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); main.removeCallbacksAndMessages(null); actAnim?.cancel(); expAnim?.cancel(); lineAnim?.cancel() }
}
