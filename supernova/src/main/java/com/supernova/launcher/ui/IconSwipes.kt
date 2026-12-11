package com.supernova.launcher.ui

import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherItem
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pulse: an icon's swipes in eight directions. Up and down stay on the item (as before); the other six are kept here by the item's id.
 * Directions: "u", "d", "l", "r", "ul", "ur", "dl", "dr".
 */
object IconSwipes {
    class Bind(val target: String, val label: String?)

    /** Clockwise from up, with the angle of each (degrees, 0 = right, counter-clockwise). */
    val DIRS = listOf("u" to 90.0, "ur" to 45.0, "r" to 0.0, "dr" to -45.0, "d" to -90.0, "dl" to -135.0, "l" to 180.0, "ul" to 135.0)

    private fun sp(c: Context) = c.getSharedPreferences("pulse_icon_swipes", Context.MODE_PRIVATE)

    fun extra(c: Context, itemId: String): Map<String, Bind> = runCatching {
        val o = JSONObject(sp(c).getString(itemId, "{}") ?: "{}")
        o.keys().asSequence().mapNotNull { k -> o.optJSONObject(k)?.let { v -> v.optString("t").takeIf { it.isNotBlank() }?.let { k to Bind(it, v.optString("l").ifBlank { null }) } } }.toMap()
    }.getOrDefault(emptyMap())

    fun setExtra(c: Context, itemId: String, dir: String, target: String?, label: String?) {
        val o = runCatching { JSONObject(sp(c).getString(itemId, "{}") ?: "{}") }.getOrDefault(JSONObject())
        if (target.isNullOrBlank()) o.remove(dir) else o.put(dir, JSONObject().put("t", target).put("l", label.orEmpty()))
        sp(c).edit().apply { if (o.length() == 0) remove(itemId) else putString(itemId, o.toString()) }.apply()
    }

    /** The key a drawer app's swipes are kept under (an app has no placed item in the drawer). */
    fun drawerKey(serial: Long, pkg: String, cls: String) = "drawer:$serial/$pkg/$cls"
    /** The key a drawer folder's swipes are kept under. */
    fun folderKey(groupId: String) = "drawerfolder:$groupId"
    /** The profile of a drawer key's app, for what it runs; null for a folder's. */
    fun serialOf(key: String): Long? = if (key.startsWith("drawer:")) key.removePrefix("drawer:").substringBefore('/').toLongOrNull() else null

    /** All the bound directions of an item: its own up / down and the six kept here. */
    fun of(c: Context, item: LauncherItem): Map<String, Bind> = buildMap {
        putAll(extra(c, item.id))
        item.swipeAction?.let { put("u", Bind(it, item.swipeLabel)) }
        item.swipeActionDown?.let { put("d", Bind(it, item.swipeLabelDown)) }
    }

    /** The direction of a move ([dyUp] is the rise), or null when it is shorter than [min]. */
    fun dirOf(dx: Float, dyUp: Float, min: Float): String? {
        if (hypot(dx, dyUp) < min) return null
        val a = Math.toDegrees(atan2(dyUp.toDouble(), dx.toDouble()))
        return DIRS.minByOrNull { (_, d) -> val e = abs(((a - d) % 360 + 540) % 360 - 180); e }?.first
    }

    /**
     * The bound direction a move goes (null when none is bound that way or it is shorter than [min]): its own of the eight, or,
     * where only its side is bound (a flick a little off straight up for an icon with just a swipe up), that side.
     */
    fun boundDir(dx: Float, dyUp: Float, min: Float, binds: Map<String, *>): String? {
        val d = dirOf(dx, dyUp, min) ?: return null
        if (d in binds) return d
        val side = if (abs(dyUp) >= abs(dx)) (if (dyUp > 0) "u" else "d") else (if (dx > 0) "r" else "l")
        return side.takeIf { it in binds }
    }

    /** The picture of what a swipe runs: the app's or shortcut's own icon, the launcher action's tile, or a link mark. */
    fun iconFor(c: Context, viewModel: LauncherViewModel, target: String): Drawable? {
        com.supernova.launcher.gesture.ActionShortcut.decode(target)?.let { b ->
            return AppCompatResources.getDrawable(c, ActionIcons.of(b.action))?.let { viewModel.appCatalog().renderActionTile(it) }
        }
        if (CreatedShortcuts.isIntentUri(target)) {
            runCatching { android.content.Intent.parseUri(target, android.content.Intent.URI_INTENT_SCHEME) }.getOrNull()?.let { i ->
                runCatching { c.packageManager.resolveActivity(i, 0)?.loadIcon(c.packageManager) }.getOrNull()?.let { return it }
            }
            return AppCompatResources.getDrawable(c, R.drawable.ic_menu_edit)
        }
        return runCatching { CustomCardEditorSheet.iconForTarget(viewModel, target) }.getOrNull()
    }

    /**
     * The eight swipes of an icon, on a live picture of it: an arrow on each side, the chosen app's (or action's) icon in it once set.
     * A tap on an arrow picks what it runs ([pick] calls back with the new label, null when cleared).
     */
    fun showEditor(c: Context, viewModel: LauncherViewModel, item: () -> LauncherItem, icon: Drawable?, pick: (dir: String, done: (String?) -> Unit) -> Unit, onClose: () -> Unit) =
        showEditorFor(c, viewModel, { of(c, item()) }, icon, pick, onClose)

    /** The editor over any set of swipes (a drawer app's or folder's, kept by [drawerKey] / [folderKey]). */
    fun showEditorFor(c: Context, viewModel: LauncherViewModel, bindsNow: () -> Map<String, Bind>, icon: Drawable?, pick: (dir: String, done: (String?) -> Unit) -> Unit, onClose: () -> Unit) {
        val d = c.resources.displayMetrics.density
        val size = (300 * d).toInt()
        val box = FrameLayout(c).apply { layoutParams = LinearLayout.LayoutParams(size, size).apply { gravity = Gravity.CENTER_HORIZONTAL } }
        val center = ImageView(c).apply { setImageDrawable(icon); layoutParams = FrameLayout.LayoutParams((76 * d).toInt(), (76 * d).toInt(), Gravity.CENTER) }
        box.addView(center)
        val caption = TextView(c, null, 0, R.style.SheetRowValue).apply { gravity = Gravity.CENTER; setPadding(0, (6 * d).toInt(), 0, (12 * d).toInt()) }
        val arrows = mutableMapOf<String, ArrowView>()
        fun refresh() {
            val binds = bindsNow()
            for ((dir, v) in arrows) { val b = binds[dir]; v.icon = b?.let { iconFor(c, viewModel, it.target) }; v.on = b != null; v.invalidate() }
            caption.text = binds.size.takeIf { it > 0 }?.let { "$it / 8" } ?: c.getString(R.string.swipe_none)
        }
        val r = 112 * d
        for ((dir, deg) in DIRS) {
            val a = Math.toRadians(deg)
            val v = ArrowView(c, deg.toFloat())
            val s = (58 * d).toInt()
            v.layoutParams = FrameLayout.LayoutParams(s, s, Gravity.CENTER).apply { leftMargin = 0 }
            v.translationX = (cos(a) * r).toFloat(); v.translationY = (-sin(a) * r).toFloat()
            v.setOnClickListener {
                // the icon leans that way, as the swipe will
                val dx = (cos(a) * 18 * d).toFloat(); val dy = (-sin(a) * 18 * d).toFloat()
                ObjectAnimator.ofFloat(center, View.TRANSLATION_X, 0f, dx, 0f).setDuration(320).start()
                ObjectAnimator.ofFloat(center, View.TRANSLATION_Y, 0f, dy, 0f).setDuration(320).start()
                pick(dir) { center.postDelayed({ refresh() }, 250) }
            }
            arrows[dir] = v; box.addView(v)
        }
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(0, (8 * d).toInt(), 0, 0); addView(box); addView(caption) }
        refresh()
        val sheet = Sheets.open(c)
        sheet.setContentView(root)
        sheet.setOnDismissListener { onClose() }
        sheet.show()
    }

    /** One arrow of the editor: an arrow pointing its way, or the icon of what it runs with a small arrow at its edge. */
    class ArrowView(c: Context, private val deg: Float) : View(c) {
        var icon: Drawable? = null
        var on = false
        private val dens = c.resources.displayMetrics.density
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        private val tip = Paint(Paint.ANTI_ALIAS_FLAG)
        init { isClickable = true; isFocusable = true }
        override fun onDraw(cv: Canvas) {
            val w = width.toFloat(); val h = height.toFloat(); val cx = w / 2; val cy = h / 2; val rad = minOf(w, h) / 2 - 2 * dens
            val txt = context.getColor(R.color.textPrimary)
            val accent = com.supernova.launcher.ui.theme.CustomAccent.of(this)
            fill.color = (if (on) accent else txt) and 0x00FFFFFF or (if (on) 0x40000000 else 0x1F000000)
            cv.drawCircle(cx, cy, rad, fill)
            val ic = icon
            if (ic != null) {
                val s = (rad * 1.15f).roundToInt(); ic.setBounds((cx - s / 2).toInt(), (cy - s / 2).toInt(), (cx + s / 2).toInt(), (cy + s / 2).toInt()); ic.draw(cv)
                // a small arrow tip on the rim, pointing the swipe's way
                val a = Math.toRadians(deg.toDouble()); val px = cx + (cos(a) * rad).toFloat(); val py = cy - (sin(a) * rad).toFloat()
                tip.color = accent
                cv.save(); cv.rotate(-deg + 90f, px, py)
                cv.drawPath(Path().apply { moveTo(px, py - 6 * dens); lineTo(px + 5 * dens, py + 3 * dens); lineTo(px - 5 * dens, py + 3 * dens); close() }, tip)
                cv.restore()
                return
            }
            ink.color = txt; ink.strokeWidth = 2.4f * dens
            cv.save(); cv.rotate(-deg + 90f, cx, cy)
            val l = rad * .5f
            cv.drawLine(cx, cy + l, cx, cy - l, ink)
            cv.drawPath(Path().apply { moveTo(cx - l * .55f, cy - l * .45f); lineTo(cx, cy - l); lineTo(cx + l * .55f, cy - l * .45f) }, ink)
            cv.restore()
        }
    }
}
