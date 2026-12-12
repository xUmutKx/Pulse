package com.umutk.pulse.extras.panels

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap

/** An app that can be started: its launcher entry ("pkg/cls"), its name, and when it was installed and last updated. */
data class LaunchApp(val comp: String, val label: String, val installed: Long, val updated: Long) {
    val pkg get() = comp.substringBefore('/')
}

/**
 * The pictures of the apps on the panels: the app's own icon, or the icon pack's one, cut to the chosen shape; with themed icons on,
 * Android 13's one-colour picture in the accent on a dark ground. Kept in a small cache, so a panel opens at once the second time.
 */
object PanelsIcons {
    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) { override fun sizeOf(key: String, value: Bitmap) = value.byteCount }
    private var packFilter: Map<String, String> = emptyMap()
    private var packFor = "\u0000"

    fun clear() { cache.evictAll(); packFor = "\u0000" }

    /** Every app with a launcher entry, sorted as asked (name / installed / updated). */
    fun apps(c: Context, sort: String = PanelsCfg.appSort): List<LaunchApp> {
        val pm = c.packageManager
        val list = runCatching { pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0) }.getOrDefault(emptyList())
            .mapNotNull { r ->
                val ai = r.activityInfo ?: return@mapNotNull null
                val pi = runCatching { pm.getPackageInfo(ai.packageName, 0) }.getOrNull()
                LaunchApp("${ai.packageName}/${ai.name}", r.loadLabel(pm).toString(), pi?.firstInstallTime ?: 0L, pi?.lastUpdateTime ?: 0L)
            }.distinctBy { it.comp }
        return when (sort) {
            "installed" -> list.sortedByDescending { it.installed }
            "updated" -> list.sortedByDescending { it.updated }
            "used" -> {
                val used = runCatching { PanelsActions.recentPackages(c, 30, 200) }.getOrDefault(emptyList())
                list.sortedWith(compareBy<LaunchApp> { used.indexOf(it.pkg).let { i -> if (i < 0) Int.MAX_VALUE else i } }.thenBy { it.label.lowercase() })
            }
            else -> list.sortedBy { it.label.lowercase() }
        }
    }

    fun label(c: Context, comp: String): String = PanelsCfg.customLabels[comp] ?: PanelsCfg.customLabels[comp.substringBefore('/')] ?: ownLabel(c, comp)

    /** The app's own name, whatever the person named it on the panels. */
    fun ownLabel(c: Context, comp: String): String = runCatching {
        // a bare package (the recent apps) has no activity part: its app's own name (the package itself was shown before)
        val cn = ComponentName.unflattenFromString(comp) ?: return@runCatching c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(comp, 0)).toString()
        c.packageManager.getActivityInfo(cn, 0).loadLabel(c.packageManager).toString()
    }.getOrElse { runCatching { c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(comp.substringBefore('/'), 0)).toString() }.getOrDefault(comp) }

    /** The icon of an app ("pkg/cls" or a bare package), [px] pixels wide, in the look of the settings. */
    fun app(c: Context, comp: String, px: Int): Bitmap? {
        val key = "$comp|$px|${PanelsCfg.iconShape}|${PanelsCfg.iconPack}|${PanelsCfg.themedIcons}|${PanelsCfg.accentColor}|${PanelsCfg.iconTick}"
        cache.get(key)?.let { return it }
        // a picture the person chose for this app comes first, cut to the panels' shape
        customFile(c, comp).takeIf { it.isFile }?.let { f ->
            val src = runCatching { android.graphics.BitmapFactory.decodeFile(f.path) }.getOrNull()
            if (src != null) {
                val b = shaped(android.graphics.drawable.BitmapDrawable(c.resources, src), px, PanelsCfg.iconShape.takeIf { it != "original" } ?: "squircle", false, 0)
                cache.put(key, b); return b
            }
        }
        val pm = c.packageManager
        val d: Drawable = packIcon(c, comp) ?: runCatching {
            val cn = ComponentName.unflattenFromString(comp)
            if (cn != null) pm.getActivityIcon(cn) else pm.getApplicationIcon(comp)
        }.getOrNull() ?: runCatching { pm.getApplicationIcon(comp.substringBefore('/')) }.getOrNull() ?: return null
        val b = shaped(d, px, PanelsCfg.iconShape, PanelsCfg.themedIcons, PanelsCfg.accentColor)
        cache.put(key, b)
        return b
    }

    private fun customFile(c: Context, comp: String): java.io.File {
        val h = java.security.MessageDigest.getInstance("SHA-1").digest(comp.toByteArray()).joinToString("") { "%02x".format(it) }
        return java.io.File(c.filesDir, "panel_icons/$h.png")
    }

    /** Keeps the picture at [u] as [comp]'s icon (made square, 256 px). Blocking: call off the main thread. */
    fun setCustom(c: Context, comp: String, u: android.net.Uri) {
        val src = runCatching { c.contentResolver.openInputStream(u)?.use { android.graphics.BitmapFactory.decodeStream(it) } }.getOrNull() ?: return
        val side = minOf(src.width, src.height)
        val sq = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
        val out = Bitmap.createScaledBitmap(sq, 256, 256, true)
        val f = customFile(c, comp); f.parentFile?.mkdirs()
        runCatching { f.outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        clear(); PanelsCfg.iconTick++
    }

    fun clearCustom(c: Context, comp: String) { customFile(c, comp).delete(); clear(); PanelsCfg.iconTick++ }

    private fun packIcon(c: Context, comp: String): Drawable? {
        val pack = PanelsCfg.iconPack
        if (pack.isEmpty() || !comp.contains('/')) return null
        if (packFor != pack) { packFilter = runCatching { com.umutk.pulse.extras.launcher.IconPacks.filter(c, pack) }.getOrDefault(emptyMap()); packFor = pack }
        val cn = ComponentName.unflattenFromString(comp) ?: return null
        val name = packFilter[cn.flattenToString()] ?: packFilter["${cn.packageName}/${cn.className}"] ?: return null
        return runCatching {
            val res = c.packageManager.getResourcesForApplication(pack)
            val id = res.getIdentifier(name, "drawable", pack)
            if (id == 0) null else androidx.core.content.res.ResourcesCompat.getDrawable(res, id, null)
        }.getOrNull()
    }

    /** The outline of a shape inside a square of [s] pixels. */
    fun shapePath(shape: String, s: Float): Path? = when (shape) {
        "circle" -> Path().apply { addCircle(s / 2, s / 2, s / 2, Path.Direction.CW) }
        "square" -> Path().apply { addRect(0f, 0f, s, s, Path.Direction.CW) }
        "rounded" -> Path().apply { addRoundRect(RectF(0f, 0f, s, s), s * .22f, s * .22f, Path.Direction.CW) }
        "teardrop" -> Path().apply {
            addRoundRect(RectF(0f, 0f, s, s), floatArrayOf(s / 2, s / 2, s / 2, s / 2, s * .12f, s * .12f, s / 2, s / 2), Path.Direction.CW)
        }
        "squircle" -> Path().apply {
            // a superellipse like the rounded squares of One UI: the same curve as the extra apps' own icons
            val k = s / 108f
            moveTo(54 * k, 0f); cubicTo(96 * k, 0f, 108 * k, 12 * k, 108 * k, 54 * k); cubicTo(108 * k, 96 * k, 96 * k, 108 * k, 54 * k, 108 * k)
            cubicTo(12 * k, 108 * k, 0f, 96 * k, 0f, 54 * k); cubicTo(0f, 12 * k, 12 * k, 0f, 54 * k, 0f); close()
        }
        else -> null
    }

    /** [d] drawn [px] wide, cut to [shape]; an adaptive icon's two layers are laid out as the launcher would. */
    fun shaped(d: Drawable, px: Int, shape: String, themed: Boolean, accent: Int): Bitmap {
        val out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val cv = Canvas(out)
        val path = shapePath(shape, px.toFloat())
        val ad = d as? AdaptiveIconDrawable
        if (themed && ad != null && android.os.Build.VERSION.SDK_INT >= 33 && ad.monochrome != null) {
            // themed: the one-colour picture in the accent on a dark tint of it
            val ground = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blend(accent, 0xFF000000.toInt(), .78f) }
            if (path != null) cv.drawPath(path, ground) else cv.drawCircle(px / 2f, px / 2f, px / 2f, ground)
            val m = ad.monochrome!!
            val inset = (px * -.25f).toInt()
            m.setBounds(inset, inset, px - inset, px - inset)
            m.colorFilter = PorterDuffColorFilter(blend(accent, 0xFFFFFFFF.toInt(), .35f), PorterDuff.Mode.SRC_IN)
            if (path != null) { cv.save(); cv.clipPath(path); m.draw(cv); cv.restore() } else m.draw(cv)
            return out
        }
        if (path == null) { d.setBounds(0, 0, px, px); d.draw(cv); return out }
        if (ad == null) {
            // a plain picture that already has its own outline (a phone theme's icons, an icon pack): drawn whole, as it is. A white ground under it
            // and a smaller copy on top made a thick white ring around every icon when the phone's theme gives shaped icons
            val bmp = d.toBitmap(px, px)
            val hasCorners = bmp.getPixel(1, 1) ushr 24 < 40 || bmp.getPixel(px - 2, px - 2) ushr 24 < 40
            if (hasCorners) { cv.drawBitmap(bmp, 0f, 0f, null); return out }
            cv.save(); cv.clipPath(path); cv.drawBitmap(bmp, 0f, 0f, null); cv.restore(); return out
        }
        cv.save(); cv.clipPath(path)
        // the layers are 108 dp wide with the 72 dp middle shown: drawn a quarter bigger on each side, then cut
        val inset = (px * -.25f).toInt()
        ad.background?.let { it.setBounds(inset, inset, px - inset, px - inset); it.draw(cv) }
        ad.foreground?.let { it.setBounds(inset, inset, px - inset, px - inset); it.draw(cv) }
        cv.restore()
        return out
    }

    fun blend(a: Int, b: Int, t: Float): Int {
        fun ch(x: Int, s: Int) = (x shr s) and 0xFF
        fun mix(s: Int) = (ch(a, s) + (ch(b, s) - ch(a, s)) * t).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
    }
}
