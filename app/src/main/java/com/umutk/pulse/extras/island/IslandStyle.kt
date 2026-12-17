/*
 * The island's look, one set for every Pulse look. The rules of the Material look (near-black body, soft shadow, 17 dp pill and 30 dp card corners,
 * tonal 44 dp buttons, Material You colours, spatial springs with the Material 3 Expressive stiffness and damping values) follow
 * Expressive Cutout by Evan Koehler (github.com/EvanKoe/expressive-cutout, GPL-3.0). Rewritten for Pulse's hand-drawn island.
 */
package com.umutk.pulse.extras.island

import android.content.Context
import android.os.Build
import android.view.animation.Interpolator
import androidx.compose.runtime.mutableIntStateOf
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Everything about how the island looks and moves. Each Pulse look has its own set, stored as "st.<look>.<name>" in the island's preferences,
 * so the Windows 95 island can be grey and square while the Material one is black and round. A value that was never set is the look's default.
 */
data class IslandLookStyle(
    /** look (the look's own window or pill), black, solid, gradient, glass (a see-through tint), clear (nothing but the content), dynamic (Material You) */
    val bg: String = "solid",
    val bgColor: Int = 0xFF0A0A0A.toInt(),
    val bgColor2: Int = 0xFF2A2A35.toInt(),
    /** v / h / d */
    val bgDir: String = "v",
    val bgAlpha: Float = 1f,
    /** same (as the small island), or one of the [bg] modes */
    val openBg: String = "same",
    val openColor: Int = 0xFF141418.toInt(),
    val openColor2: Int = 0xFF2A2A35.toInt(),
    val openDir: String = "v",
    val openAlpha: Float = 1f,
    /** the launcher's blur behind the island (Android 12+); its strength comes from the launcher's own blur unless [blurDp] is set */
    val blur: Boolean = false,
    val blurDp: Float = -1f,
    /** corners of the small island (top-left, top-right, bottom-left, bottom-right); -1 = round (half the height) */
    val rTL: Float = -1f, val rTR: Float = -1f, val rBL: Float = -1f, val rBR: Float = -1f,
    /** corners of the opened card; -1 = the look's own */
    val oTL: Float = -1f, val oTR: Float = -1f, val oBL: Float = -1f, val oBR: Float = -1f,
    /** all / tb (top and bottom) / each: how the corner sliders are shown */
    val cornerMode: String = "all",
    val shadow: Boolean = true,
    val shadowDp: Float = 6f,
    val stroke: Boolean = false,
    val strokeDp: Float = 2f,
    val strokeColor: Int = 0xFFFFFFFF.toInt(),
    val strokeAlpha: Float = 1f,
    /** 0 = readable on the body by itself */
    val textColor: Int = 0,
    /** 0 = Material You (phone looks) or the look's accent (Windows looks) */
    val accent: Int = 0,
    val textScale: Float = 1f,
    val boldTitle: Boolean = true,
    /** circle / squircle / rounded / square / look */
    val iconShape: String = "circle",
    val iconScale: Float = 1f,
    /** app (its own colours) / mono (the text colour) / accent */
    val iconTint: String = "app",
    /** tonal / filled / you / outlined / text / look */
    val btnStyle: String = "tonal",
    /** pill / rounded / square */
    val btnShape: String = "pill",
    val btnH: Float = 44f,
    /** 0 = the alert's own colour, else Material You */
    val btnColor: Int = 0,
    /** left / center / right / full */
    val btnAlign: String = "left",
    /** line / thick / wavy / blocks */
    val bar: String = "line",
    /** spring (Material Expressive) / ease (ease in-out) / classic (Pulse's first motion) */
    val motion: String = "spring",
    /** slow / default / fast */
    val speed: String = "default",
    /** big / normal / small */
    val bounce: String = "normal",
    /** ease: the length of the main move in ms */
    val durMs: Int = 220,
    /** island (a floating card) / notch (the card joins the top edge of the screen) */
    val design: String = "island",
    /** the opened card's width in % of the screen */
    val openW: Float = 90f,
    /** extra height of the opened card, dp */
    val openH: Float = 0f,
) {
    /** The body of the opened card, with "same" resolved. */
    val oBg get() = if (openBg == "same") bg else openBg
    val oColor get() = if (openBg == "same") bgColor else openColor
    val oColor2 get() = if (openBg == "same") bgColor2 else openColor2
    val oDir get() = if (openBg == "same") bgDir else openDir
    val oAlpha get() = if (openBg == "same") bgAlpha else openAlpha
}

object IslandStyle {
    /** The looks that have a set, in the order the hub lists them. */
    val LOOKS = listOf("material", "amoled", "oneui", "coloros", "win11", "win10", "win7", "xp", "win95")

    fun lookName(id: String): String = when (id) {
        "material" -> "Material"; "amoled" -> "AMOLED"; "oneui" -> "One UI"; "coloros" -> "ColorOS"; "win11" -> "Windows 11"; "win10" -> "Windows 10"
        "win7" -> "Windows 7"; "xp" -> "Windows XP"; "win95" -> "Windows 95"; else -> id
    }

    /** Raised on every change, so the hub and the island read the new values at once. */
    val ver = mutableIntStateOf(0)

    /** Each look's own island. Material is Expressive Cutout's island; the Windows looks are small windows of their own kind. */
    fun defaults(look: String): IslandLookStyle = when (look) {
        "amoled" -> IslandLookStyle(bg = "black", bgColor = 0xFF000000.toInt(), openColor = 0xFF000000.toInt(), shadow = false, stroke = true, strokeDp = 1f, strokeColor = 0xFFFFFFFF.toInt(), strokeAlpha = .18f)
        "oneui" -> IslandLookStyle(bg = "black", bgColor = 0xFF000000.toInt(), oTL = 26f, oTR = 26f, oBL = 26f, oBR = 26f, btnStyle = "filled", iconShape = "squircle", bounce = "small")
        "coloros" -> IslandLookStyle(bg = "black", bgColor = 0xFF000000.toInt(), oTL = 24f, oTR = 24f, oBL = 24f, oBR = 24f, btnStyle = "you", iconShape = "squircle", bounce = "small")
        "win11" -> IslandLookStyle(bg = "look", bgColor = 0xFF202020.toInt(), bgAlpha = .9f, blur = true, oTL = 12f, oTR = 12f, oBL = 12f, oBR = 12f, rTL = 8f, rTR = 8f, rBL = 8f, rBR = 8f,
            shadow = true, btnStyle = "look", btnShape = "rounded", btnH = 36f, btnAlign = "full", iconShape = "rounded", motion = "spring", bounce = "small", boldTitle = true)
        "win10" -> IslandLookStyle(bg = "look", bgColor = 0xFF1F1F1F.toInt(), oTL = 0f, oTR = 0f, oBL = 0f, oBR = 0f, rTL = 0f, rTR = 0f, rBL = 0f, rBR = 0f,
            shadow = true, btnStyle = "look", btnShape = "square", btnH = 34f, btnAlign = "full", iconShape = "square", motion = "ease", durMs = 200)
        "win7" -> IslandLookStyle(bg = "look", bgColor = 0xFF1B2836.toInt(), bgAlpha = .85f, blur = true, oTL = 7f, oTR = 7f, oBL = 7f, oBR = 7f, rTL = 7f, rTR = 7f, rBL = 7f, rBR = 7f,
            shadow = true, btnStyle = "look", btnShape = "rounded", btnH = 32f, btnAlign = "right", iconShape = "rounded", motion = "ease", durMs = 240)
        "xp" -> IslandLookStyle(bg = "look", bgColor = 0xFF0058E6.toInt(), oTL = 8f, oTR = 8f, oBL = 8f, oBR = 8f, rTL = 8f, rTR = 8f, rBL = 8f, rBR = 8f,
            shadow = true, btnStyle = "look", btnShape = "rounded", btnH = 30f, btnAlign = "right", iconShape = "rounded", bar = "blocks", motion = "ease", durMs = 240)
        "win95" -> IslandLookStyle(bg = "look", bgColor = 0xFFC0C0C0.toInt(), oTL = 0f, oTR = 0f, oBL = 0f, oBR = 0f, rTL = 0f, rTR = 0f, rBL = 0f, rBR = 0f,
            shadow = false, btnStyle = "look", btnShape = "square", btnH = 30f, btnAlign = "right", iconShape = "square", bar = "blocks", motion = "ease", durMs = 160, boldTitle = true)
        else -> IslandLookStyle(oTL = 30f, oTR = 30f, oBL = 30f, oBR = 30f)
    }

    private fun sp(c: Context) = c.getSharedPreferences("pulse_island", Context.MODE_PRIVATE)
    private val cache = HashMap<String, Pair<Int, IslandLookStyle>>()

    /** The set of [look], read once per change. */
    fun of(c: Context, look: String): IslandLookStyle {
        val v = ver.intValue
        cache[look]?.let { if (it.first == v) return it.second }
        val s = read(c, look)
        cache[look] = v to s
        return s
    }

    private fun read(c: Context, look: String): IslandLookStyle {
        val p = sp(c); val d = defaults(look); val k = "st.$look."
        fun s(n: String, def: String) = p.getString(k + n, def) ?: def
        fun i(n: String, def: Int) = p.getInt(k + n, def)
        fun f(n: String, def: Float) = p.getFloat(k + n, def)
        fun b(n: String, def: Boolean) = p.getBoolean(k + n, def)
        return IslandLookStyle(
            bg = s("bg", d.bg), bgColor = i("bgColor", d.bgColor), bgColor2 = i("bgColor2", d.bgColor2), bgDir = s("bgDir", d.bgDir), bgAlpha = f("bgAlpha", d.bgAlpha),
            openBg = s("openBg", d.openBg), openColor = i("openColor", d.openColor), openColor2 = i("openColor2", d.openColor2), openDir = s("openDir", d.openDir), openAlpha = f("openAlpha", d.openAlpha),
            blur = b("blur", d.blur), blurDp = f("blurDp", d.blurDp),
            rTL = f("rTL", d.rTL), rTR = f("rTR", d.rTR), rBL = f("rBL", d.rBL), rBR = f("rBR", d.rBR),
            oTL = f("oTL", d.oTL), oTR = f("oTR", d.oTR), oBL = f("oBL", d.oBL), oBR = f("oBR", d.oBR), cornerMode = s("cornerMode", d.cornerMode),
            shadow = b("shadow", d.shadow), shadowDp = f("shadowDp", d.shadowDp),
            stroke = b("stroke", d.stroke), strokeDp = f("strokeDp", d.strokeDp), strokeColor = i("strokeColor", d.strokeColor), strokeAlpha = f("strokeAlpha", d.strokeAlpha),
            textColor = i("textColor", d.textColor), accent = i("accent", d.accent), textScale = f("textScale", d.textScale), boldTitle = b("boldTitle", d.boldTitle),
            iconShape = s("iconShape", d.iconShape), iconScale = f("iconScale", d.iconScale), iconTint = s("iconTint", d.iconTint),
            btnStyle = s("btnStyle", d.btnStyle), btnShape = s("btnShape", d.btnShape), btnH = f("btnH", d.btnH), btnColor = i("btnColor", d.btnColor), btnAlign = s("btnAlign", d.btnAlign),
            bar = s("bar", d.bar), motion = s("motion", d.motion), speed = s("speed", d.speed), bounce = s("bounce", d.bounce), durMs = i("durMs", d.durMs),
            design = s("design", d.design), openW = f("openW", d.openW), openH = f("openH", d.openH),
        )
    }

    /** Writes the whole set of [look] (only the values that differ from the look's default are kept, so a later default change still reaches it). */
    fun save(c: Context, look: String, s: IslandLookStyle) {
        val d = defaults(look); val k = "st.$look."
        val e = sp(c).edit()
        // every stored value of this look goes first, then the ones that differ come back
        sp(c).all.keys.filter { it.startsWith(k) }.forEach { e.remove(it) }
        fun put(n: String, v: Any, def: Any) { if (v != def) when (v) { is String -> e.putString(k + n, v); is Int -> e.putInt(k + n, v); is Float -> e.putFloat(k + n, v); is Boolean -> e.putBoolean(k + n, v) } }
        put("bg", s.bg, d.bg); put("bgColor", s.bgColor, d.bgColor); put("bgColor2", s.bgColor2, d.bgColor2); put("bgDir", s.bgDir, d.bgDir); put("bgAlpha", s.bgAlpha, d.bgAlpha)
        put("openBg", s.openBg, d.openBg); put("openColor", s.openColor, d.openColor); put("openColor2", s.openColor2, d.openColor2); put("openDir", s.openDir, d.openDir); put("openAlpha", s.openAlpha, d.openAlpha)
        put("blur", s.blur, d.blur); put("blurDp", s.blurDp, d.blurDp)
        put("rTL", s.rTL, d.rTL); put("rTR", s.rTR, d.rTR); put("rBL", s.rBL, d.rBL); put("rBR", s.rBR, d.rBR)
        put("oTL", s.oTL, d.oTL); put("oTR", s.oTR, d.oTR); put("oBL", s.oBL, d.oBL); put("oBR", s.oBR, d.oBR); put("cornerMode", s.cornerMode, d.cornerMode)
        put("shadow", s.shadow, d.shadow); put("shadowDp", s.shadowDp, d.shadowDp)
        put("stroke", s.stroke, d.stroke); put("strokeDp", s.strokeDp, d.strokeDp); put("strokeColor", s.strokeColor, d.strokeColor); put("strokeAlpha", s.strokeAlpha, d.strokeAlpha)
        put("textColor", s.textColor, d.textColor); put("accent", s.accent, d.accent); put("textScale", s.textScale, d.textScale); put("boldTitle", s.boldTitle, d.boldTitle)
        put("iconShape", s.iconShape, d.iconShape); put("iconScale", s.iconScale, d.iconScale); put("iconTint", s.iconTint, d.iconTint)
        put("btnStyle", s.btnStyle, d.btnStyle); put("btnShape", s.btnShape, d.btnShape); put("btnH", s.btnH, d.btnH); put("btnColor", s.btnColor, d.btnColor); put("btnAlign", s.btnAlign, d.btnAlign)
        put("bar", s.bar, d.bar); put("motion", s.motion, d.motion); put("speed", s.speed, d.speed); put("bounce", s.bounce, d.bounce); put("durMs", s.durMs, d.durMs)
        put("design", s.design, d.design); put("openW", s.openW, d.openW); put("openH", s.openH, d.openH)
        e.apply()
        cache.remove(look); ver.intValue++
        IslandService.restyle()
    }

    fun reset(c: Context, look: String) = save(c, look, defaults(look))

    /** The same set for every look (each look keeps nothing of its own afterwards). */
    fun copyToAll(c: Context, from: String) { val s = of(c, from); LOOKS.forEach { if (it != from) save(c, it, s) } }

    /** The look the island is drawn in: Pulse's own saved look (an extra app open in front changes the live one for a while). */
    fun currentLook(c: Context): String =
        runCatching { com.umutk.pulse.ownPrefs(c, "pulse_settings").getString("theme", "amoled") }.getOrNull()?.takeIf { it in LOOKS } ?: "material"

    /** The launcher's blur strength (Settings > Look > Blur), in px for a window blur. */
    fun launcherBlurPx(c: Context): Int {
        val dp = runCatching { com.umutk.pulse.ownPrefs(c, "pulse_settings").getFloat("blurDp2", 8f) }.getOrDefault(8f)
        return (dp * c.resources.displayMetrics.density * 3f).toInt().coerceIn(12, 150)
    }

    // ---- Material You ----------------------------------------------------------------------------------------------------------------------
    /** A colour of the phone's own Material You palette (Android 12+), else [fallback]. */
    fun you(c: Context, res: Int, fallback: Int): Int = if (Build.VERSION.SDK_INT >= 31) runCatching { c.getColor(res) }.getOrDefault(fallback) else fallback
    fun primary(c: Context) = you(c, android.R.color.system_accent1_200, 0xFFB4C5FF.toInt())
    fun onPrimary(c: Context) = you(c, android.R.color.system_accent1_800, 0xFF00297A.toInt())
    fun primaryContainer(c: Context) = you(c, android.R.color.system_accent1_700, 0xFF2F4578.toInt())
    fun onPrimaryContainer(c: Context) = you(c, android.R.color.system_accent1_100, 0xFFDBE1FF.toInt())
    fun secondaryContainer(c: Context) = you(c, android.R.color.system_accent2_700, 0xFF3F4759.toInt())
    fun onSecondaryContainer(c: Context) = you(c, android.R.color.system_accent2_100, 0xFFDCE2F9.toInt())
    fun surfaceHigh(c: Context) = you(c, android.R.color.system_neutral1_800, 0xFF282A2F.toInt())
    fun outline(c: Context) = you(c, android.R.color.system_neutral2_400, 0xFF8E9099.toInt())

    /** Black or white, whichever reads on [bg]. */
    fun readableOn(bg: Int): Int {
        val r = (bg shr 16 and 255) / 255f; val g = (bg shr 8 and 255) / 255f; val b = (bg and 255) / 255f
        val l = .2126f * lin(r) + .7152f * lin(g) + .0722f * lin(b)
        return if (l > .45f) 0xFF111111.toInt() else 0xFFFFFFFF.toInt()
    }
    private fun lin(v: Float) = if (v <= .04045f) v / 12.92f else Math.pow(((v + .055f) / 1.055f).toDouble(), 2.4).toFloat()

    fun withAlpha(c: Int, a: Float) = (c and 0x00FFFFFF) or ((a.coerceIn(0f, 1f) * 255).toInt() shl 24)
    fun mix(a: Int, b: Int, t: Float): Int {
        fun ch(s: Int) = ((a shr s and 255) + ((b shr s and 255) - (a shr s and 255)) * t).toInt().coerceIn(0, 255)
        return (ch(24) shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }
}

/**
 * The island's motion: a spatial spring (Material 3 Expressive: stiffness 170 / 380 / 800 for slow / default / fast, damping 0.45 / 0.6 / 0.8 for
 * a big / normal / small bounce), or a standard ease in-out stretched by a length. Played by a ValueAnimator from 0 to 1.
 */
class IslandMotion(val style: IslandLookStyle) {
    val stiffness = when (style.speed) { "slow" -> 170f; "fast" -> 800f; else -> 380f }
    private val damping = when (style.bounce) { "big" -> .45f; "small" -> .8f; else -> .6f }

    /** The interpolator and the length of one move; [firm] has no overshoot (a card closing, or one joined to the screen's edge). */
    fun spec(opening: Boolean, firm: Boolean = false): Pair<Interpolator, Long> = when (style.motion) {
        "ease" -> android.view.animation.PathInterpolator(.42f, 0f, .58f, 1f) to (style.durMs.coerceIn(0, 1000) * (if (opening) 1.3f else 1f)).toLong()
        "classic" -> (if (opening) android.view.animation.OvershootInterpolator(.9f) else android.view.animation.DecelerateInterpolator()) to (if (opening) 360L else 260L)
        else -> { val z = if (firm || !opening) maxOf(damping, .9f) else damping; val sp = SpringInterpolator(stiffness, z); sp to sp.lengthMs }
    }
}

/** A damped spring from 0 to 1 (unit mass), as an interpolator over the time it takes to settle. */
class SpringInterpolator(stiffness: Float, private val zeta: Float) : Interpolator {
    private val w0 = sqrt(stiffness.toDouble())
    private val settle: Double = (ln(1000.0) / (zeta.coerceAtMost(1f) * w0)).coerceIn(.12, 1.4)
    val lengthMs: Long = (settle * 1000).toLong()
    override fun getInterpolation(f: Float): Float {
        val t = f * settle
        if (f >= 1f) return 1f
        return if (zeta < 1f) {
            val wd = w0 * sqrt(1.0 - zeta * zeta)
            (1.0 - exp(-zeta * w0 * t) * (cos(wd * t) + (zeta * w0 / wd) * sin(wd * t))).toFloat()
        } else (1.0 - exp(-w0 * t) * (1.0 + w0 * t)).toFloat()
    }
}
