package com.umutk.pulse.extras.ttlite

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.os.Bundle
import android.widget.RemoteViews
import com.umutk.pulse.R
import com.umutk.pulse.tr
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** The home-screen widgets. Each style is a provider of its own, so each one stands by itself in the widget list. */
open class TtWidget : AppWidgetProvider() {
    internal open val style: Int get() = LIST

    class Rings : TtWidget() { override val style get() = RINGS }
    class Bars : TtWidget() { override val style get() = BARS }
    class Mini : TtWidget() { override val style get() = MINI }

    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        for (id in ids) draw(c, m, id, style)
        TtCheck.now(c)
    }

    override fun onAppWidgetOptionsChanged(c: Context, m: AppWidgetManager, id: Int, b: Bundle) = draw(c, m, id, style)

    override fun onDeleted(c: Context, ids: IntArray) { val s = TtStore(c); ids.forEach { WidgetOpt.drop(s, it) } }

    internal companion object {
        const val LIST = 0
        const val RINGS = 1
        const val BARS = 2
        const val MINI = 3
        val ALL = listOf(TtWidget::class.java, Rings::class.java, Bars::class.java, Mini::class.java)
        fun styleName(i: Int) = when (i) { RINGS -> tr("Rings", "Halkalar"); BARS -> tr("Bars", "Çubuklar"); MINI -> tr("Small ring", "Mini halka"); else -> tr("List", "Liste") }

        /** The size of each style as it is first placed, in dp. */
        fun defSize(style: Int) = when (style) { BARS -> 250 to 140; MINI -> 110 to 110; else -> 250 to 110 }

        fun update(c: Context) {
            val m = AppWidgetManager.getInstance(c) ?: return
            ALL.forEachIndexed { k, cls -> runCatching { m.getAppWidgetIds(ComponentName(c, cls)) }.getOrNull()?.forEach { draw(c, m, it, k) } }
        }

        fun draw(c: Context, m: AppWidgetManager, id: Int, style: Int) {
            runCatching {
                val s = TtStore(c)
                val b = runCatching { m.getAppWidgetOptions(id) }.getOrNull()
                val w = b?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)?.takeIf { it > 0 } ?: defSize(style).first
                val h = b?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)?.takeIf { it > 0 } ?: defSize(style).second
                m.updateAppWidget(id, RemoteViews(c.packageName, R.layout.widget_face).apply {
                    setImageViewBitmap(R.id.face, WidgetDraw.render(c, s, WidgetOpt.load(s, id), style, w, h))
                    setOnClickPendingIntent(R.id.root, TtCheck.open(c))
                })
            }
        }
    }
}

/** What one widget shows: background, colour, the lines (mask), the line of the small ring, the time. */
internal data class WidgetOpt(val bg: Int = 0, val acc: Int = 0, val one: Int = 0, val mask: Int = 7, val time: Boolean = true) {
    fun save(s: TtStore, id: Int) {
        val p = "w${id}_"
        s.putInt(p + "bg", bg); s.putInt(p + "acc", acc); s.putInt(p + "one", one); s.putInt(p + "mask", mask); s.setFlag(p + "time", time)
    }

    companion object {
        val bgNames get() = listOf(tr("AMOLED black", "AMOLED siyah"), tr("App look", "Uygulama görünümü"), tr("Half see-through", "Yarı saydam"), tr("Clear", "Şeffaf"))
        val accNames get() = listOf(tr("Gradient", "Gradyan"), tr("White", "Beyaz"), tr("Blue", "Mavi"), tr("Green", "Yeşil"), tr("Orange", "Turuncu"))

        fun load(s: TtStore, id: Int): WidgetOpt {
            val p = "w${id}_"
            return WidgetOpt(s.int(p + "bg", 0), s.int(p + "acc", 0), s.int(p + "one", 0).coerceIn(0, 2), s.int(p + "mask", 7).let { if (it and 7 == 0) 7 else it and 7 }, s.flag(p + "time", true))
        }

        fun drop(s: TtStore, id: Int) = listOf("bg", "acc", "one", "mask", "time").forEach { s.remove("w${id}_$it") }
    }
}

/** The colours of the app's look, kept so the widget can wear them while the app is closed. */
internal object WidgetLook {
    fun card(s: TtStore) = s.int("th_card", 0xFF111111.toInt())
    fun fg(s: TtStore) = s.int("th_fg", -1)
    fun dim(s: TtStore) = s.int("th_dim", 0xFF9AA0A6.toInt())
    fun line(s: TtStore) = s.int("th_line", 0xFF2A2A2A.toInt())

    /** True when something changed. */
    fun save(s: TtStore, card: Int, fg: Int, dim: Int, line: Int): Boolean {
        if (card(s) == card && fg(s) == fg && dim(s) == dim && line(s) == line) return false
        s.putInt("th_card", card); s.putInt("th_fg", fg); s.putInt("th_dim", dim); s.putInt("th_line", line)
        return true
    }
}

/** Draws a widget as one picture, always whole: what does not fit a small size gets smaller or is left out. */
internal object WidgetDraw {
    private class Item(val label: String, val value: String, val sub: String, val left: Float, val unl: Boolean)

    private fun items(s: TtStore): List<Item> {
        val rows = runCatching { s.get("snap").let { if (it.isEmpty()) emptyList() else TtRow.parse(JSONObject(it), s.flag("porder", false)) } }.getOrDefault(emptyList())
        return (0..2).map { i ->
            val r = rows.firstOrNull { it.key == TtRow.KEYS[i] } ?: return@map Item(TtRow.label(i), "—", "", 0f, false)
            val sub = if (r.unl) tr("Unlimited", "Sınırsız") else if (r.packs.size > 1) tr("${r.packs.size} packages", "${r.packs.size} paket") else if (r.total.isEmpty()) "" else "/ " + r.total
            Item(r.name, if (r.unl) TtRow.INF else r.left.ifEmpty { r.packs.firstOrNull()?.left.orEmpty() }.ifEmpty { "—" }, sub, r.leftFrac, r.unl)
        }
    }

    private fun accent(i: Int): IntArray = when (i) {
        1 -> intArrayOf(-1, -1)
        2 -> intArrayOf(0xFF4FC3F7.toInt(), 0xFF1E88E5.toInt())
        3 -> intArrayOf(0xFF69F0AE.toInt(), 0xFF00C853.toInt())
        4 -> intArrayOf(0xFFFFD180.toInt(), 0xFFFF6D00.toInt())
        else -> intArrayOf(0xFF00C2E0.toInt(), 0xFF5B4FCF.toInt(), 0xFFE0245E.toInt())
    }

    fun render(c: Context, s: TtStore, o: WidgetOpt, style: Int, wdp: Int, hdp: Int): Bitmap {
        // u: one dp, kept low enough for the size limit of a widget's picture
        val u = max(1f, min(c.resources.displayMetrics.density, min(1100f / wdp.coerceAtLeast(1), 700f / hdp.coerceAtLeast(1))))
        val w = (wdp * u).coerceIn(60f, 1600f)
        val h = (hdp * u).coerceIn(60f, 1600f)
        val b = Bitmap.createBitmap(w.roundToInt(), h.roundToInt(), Bitmap.Config.ARGB_8888)
        val cv = Canvas(b)
        val look = o.bg == 1
        val fg = if (look) WidgetLook.fg(s) else -1
        val dim = if (look) WidgetLook.dim(s) else 0xFFB0B6BC.toInt()
        val track = if (look) WidgetLook.line(s) else 0x33FFFFFF
        val face = when (o.bg) { 1 -> WidgetLook.card(s); 2 -> 0x99000000.toInt(); 3 -> 0; else -> 0xFF000000.toInt() }
        cv.drawRoundRect(RectF(0f, 0f, w, h), 22 * u, 22 * u, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = face })
        // over a wallpaper the text gets a soft shadow
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { if (o.bg >= 2) setShadowLayer(3 * u, 0f, u, 0xAA000000.toInt()) }

        val all = items(s)
        val its = if (style == TtWidget.MINI) listOf(all[o.one]) else all.filterIndexed { i, _ -> o.mask and (1 shl i) != 0 }.ifEmpty { all.take(1) }
        val n = its.size
        val pad = min(14 * u, h * .1f)
        var top = pad
        if (style != TtWidget.MINI && h >= 92 * u) {
            val t = if (!s.loggedIn()) tr("Sign in", "Giriş yap") else if (o.time) time(s) else ""
            text(cv, tp, "TT Lite • " + tr("Left", "Kalan"), pad, top + 13 * u, 13 * u, fg, true, Paint.Align.LEFT, w * .6f)
            text(cv, tp, t, w - pad, top + 13 * u, 11 * u, dim, false, Paint.Align.RIGHT, w * .3f)
            top += 24 * u
        }
        val area = h - top - pad
        val ac = accent(o.acc)

        when (style) {
            TtWidget.LIST -> {
                val cw = (w - 2 * pad) / n
                val small = min(12 * u, area * .26f)
                val vs = min(22 * u, min(area * .38f, cw * .24f))
                val y0 = top + (area - (vs + small * 2.4f)) / 2
                its.forEachIndexed { i, it ->
                    val x = pad + i * cw
                    text(cv, tp, it.label, x, y0 + small, small, dim, false, Paint.Align.LEFT, cw - 6 * u)
                    text(cv, tp, it.value, x, y0 + small * 1.15f + vs, vs, fg, true, Paint.Align.LEFT, cw - 6 * u)
                    text(cv, tp, it.sub, x, y0 + small * 2.35f + vs, small * .92f, dim, false, Paint.Align.LEFT, cw - 6 * u)
                }
            }
            TtWidget.BARS -> {
                val rowH = area / n
                its.forEachIndexed { i, it ->
                    val y = top + i * rowH
                    val ts = min(15 * u, rowH * .42f)
                    text(cv, tp, it.label, pad, y + ts, ts * .85f, dim, false, Paint.Align.LEFT, w * .32f)
                    text(cv, tp, it.value + (if (it.sub.isEmpty() || it.unl) "" else "  " + it.sub), w - pad, y + ts, ts, fg, true, Paint.Align.RIGHT, w * .6f)
                    val bh = min(10 * u, rowH * .18f)
                    val by = y + ts + min(6 * u, rowH * .18f)
                    cv.drawRoundRect(RectF(pad, by, w - pad, by + bh), bh / 2, bh / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = track })
                    if (it.left > 0) cv.drawRoundRect(RectF(pad, by, pad + max((w - 2 * pad) * it.left.coerceAtMost(1f), bh), by + bh), bh / 2, bh / 2,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(pad, 0f, w - pad, 0f, ac, null, Shader.TileMode.CLAMP) })
                }
            }
            else -> {
                val cw = (w - 2 * pad) / n
                val labelH = min(16 * u, area * .24f)
                val dia = min(cw - 4 * u, area - labelH)
                val cy = top + (area - labelH) / 2
                its.forEachIndexed { i, it ->
                    val cx = pad + cw * i + cw / 2
                    val sw = max(2 * u, dia * .085f)
                    val r = (dia - sw) / 2
                    val box = RectF(cx - r, cy - r, cx + r, cy + r)
                    val rp = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.STROKE; strokeWidth = sw; color = track }
                    cv.drawArc(box, 0f, 360f, false, rp)
                    if (it.left > 0) {
                        rp.shader = SweepGradient(cx, cy, ac + ac[0], null).apply { setLocalMatrix(Matrix().apply { setRotate(-90f, cx, cy) }) }
                        rp.strokeCap = Paint.Cap.ROUND
                        cv.drawArc(box, -90f, 360f * it.left.coerceAtMost(1f), false, rp)
                    }
                    val inner = dia - 2 * sw - 6 * u
                    val vs = if (it.unl) inner * .5f else min(inner * .28f, 22 * u)
                    if (style == TtWidget.MINI && !it.unl) {
                        text(cv, tp, tr("Left", "Kalan"), cx, cy - vs * .35f, max(8 * u, vs * .5f), dim, false, Paint.Align.CENTER, inner)
                        text(cv, tp, it.value, cx, cy + vs * .85f, vs, fg, true, Paint.Align.CENTER, inner)
                    } else text(cv, tp, it.value, cx, cy + vs * .36f, vs, fg, true, Paint.Align.CENTER, inner)
                    text(cv, tp, it.label, cx, cy + dia / 2 + labelH * .9f, labelH * .75f, dim, false, Paint.Align.CENTER, cw)
                }
            }
        }
        return b
    }

    private fun time(s: TtStore): String {
        val t = s.get("snapT").toLongOrNull() ?: return ""
        val k = Calendar.getInstance().apply { timeInMillis = t }
        return String.format(Locale.US, "%02d:%02d", k.get(Calendar.HOUR_OF_DAY), k.get(Calendar.MINUTE))
    }

    /** A line of text, made smaller until it fits [maxW]. */
    private fun text(c: Canvas, p: Paint, t: String, x: Float, y: Float, size: Float, color: Int, bold: Boolean, a: Paint.Align, maxW: Float) {
        if (t.isEmpty()) return
        p.color = color
        p.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        p.textAlign = a
        p.textSize = size
        val w = p.measureText(t)
        if (w > maxW && w > 0) p.textSize = size * (maxW / w).coerceAtLeast(.2f)
        c.drawText(t, x, y, p)
    }
}
