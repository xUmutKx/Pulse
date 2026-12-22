package com.umutk.pulse.extras.aone

import android.content.ComponentName
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.content.pm.PackageItemInfo
import android.graphics.Canvas
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Animatable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.DrawableWrapper
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import java.nio.ByteBuffer

/** A'da seçilen uygulama ikonlarını launcher / SystemUI'de değiştirir (PNG, WebP, GIF + hareket efektleri). */
internal object IconHooks {
    private var map: Map<String, Pair<String, String>> = emptyMap() // pkg -> (effect, ext)
    private var loadedAt = 0L
    private val bytes = HashMap<String, ByteArray?>()
    private var stamp = 0L
    private var installed = false

    private fun refresh(prefs: SharedPreferences) {
        val now = SystemClock.uptimeMillis()
        if (now - loadedAt < 3000) return
        loadedAt = now
        runCatching {
            prefs.fresh()
            val st = prefs.getLong("icon_stamp", 0L)
            if (st != stamp) { stamp = st; bytes.clear() }
            map = (prefs.getString("icon_over", "") ?: "").split(',').mapNotNull {
                val p = it.split('|'); if (p.size == 3) p[0] to (p[1] to p[2]) else null
            }.toMap()
        }
    }

    private fun load(pkg: String): ByteArray? = synchronized(bytes) {
        if (bytes.containsKey(pkg)) return bytes[pkg]
        val b = runCatching {
            val app = currentApp() ?: return null
            app.contentResolver.openFileDescriptor(Uri.parse("content://$PKG.aone.icons/${Uri.encode(pkg)}"), "r")?.use { fd ->
                java.io.FileInputStream(fd.fileDescriptor).readBytes()
            }
        }.getOrNull()
        bytes[pkg] = b
        b
    }

    private fun make(pkg: String, prefs: SharedPreferences): Drawable? {
        refresh(prefs)
        val (fx, _) = map[pkg] ?: return null
        val b = load(pkg) ?: return null
        if (map[pkg]?.second == "vid") return vidDrawable(b)
        val d: Drawable = (if (Build.VERSION.SDK_INT >= 28) runCatching { ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(b))) }.getOrNull()
            else android.graphics.BitmapFactory.decodeByteArray(b, 0, b.size)?.let { @Suppress("DEPRECATION") BitmapDrawable(it) }) ?: return null
        if (Build.VERSION.SDK_INT >= 28 && d is AnimatedImageDrawable) { d.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE; d.start() }
        return if (fx == "none") d else FxDrawable(d, fx)
    }

    private fun vidDrawable(b: ByteArray): Drawable? = runCatching {
        val r = java.io.DataInputStream(java.io.ByteArrayInputStream(b))
        if (r.readInt() != 0x56494431) return null
        val ms = r.readInt(); val n = r.readInt()
        val ad = android.graphics.drawable.AnimationDrawable()
        repeat(n) { val l = r.readInt(); val x = ByteArray(l); r.readFully(x)
            ad.addFrame(BitmapDrawable(android.graphics.BitmapFactory.decodeByteArray(x, 0, l)), ms) }
        ad.isOneShot = false; ad.start(); ad
    }.getOrNull()

    private val names = HashMap<Int, String>()
    /** Sistem çizgelerini (stat_sys_*, sec_ic_settings_* …) kaynak adına göre değiştirir: anahtar "res.<ad>". */
    private fun installRes(prefs: SharedPreferences) {
        val cb = object : AHook() {
            override fun after(p: HP) {
                val id = p.args[0] as? Int ?: return
                if (p.result !is Drawable) return
                runCatching {
                    refresh(prefs)
                    if (map.isEmpty()) return
                    val res = p.self as android.content.res.Resources
                    val nm = names.getOrPut(id) { runCatching { res.getResourceEntryName(id) }.getOrDefault("") }
                    if (nm.isNotEmpty() && map.containsKey("res.$nm")) make("res.$nm", prefs)?.let { p.result = it }
                }
            }
        }
        val rc = android.content.res.Resources::class.java
        X.all(rc, "getDrawable", cb)
        X.all(rc, "getDrawableForDensity", cb)
    }

    fun install(prefs: SharedPreferences) {
        if (installed || prefs.fresh().getString("icon_over", "").isNullOrBlank()) return
        installed = true
        fun hook(c: Class<*>, name: String, pkgOf: (HP) -> String?) {
            X.all(c, name, object : AHook() {
                override fun after(p: HP) {
                    if (p.result !is Drawable) return
                    runCatching { pkgOf(p)?.let { pk -> make(pk, prefs)?.let { p.result = it } } }
                }
            })
        }
        runCatching { installRes(prefs) }
        runCatching {
            val la = android.content.pm.LauncherActivityInfo::class.java
            for (n in listOf("getIcon", "getBadgedIcon")) hook(la, n) { (it.self as android.content.pm.LauncherActivityInfo).componentName.packageName }
        }
        runCatching {
            hook(PackageItemInfo::class.java, "loadIcon") { (it.self as PackageItemInfo).packageName }
        }
        runCatching {
            val pm = Class.forName("android.app.ApplicationPackageManager")
            for (n in listOf("getActivityIcon", "getApplicationIcon", "getUserBadgedIcon")) hook(pm, n) { p ->
                when (val a = p.args.firstOrNull()) {
                    is ComponentName -> a.packageName
                    is android.content.Intent -> a.component?.packageName ?: a.`package`
                    is ApplicationInfo -> a.packageName
                    is String -> a
                    else -> null
                }
            }
        }
    }
}

/** Hareketli ikon: nabız, zıplama, titreme, dönme, süzülme. */
internal class FxDrawable(d: Drawable, private val fx: String) : DrawableWrapper(d), Animatable, Runnable {
    private var running = false
    private val t0 = SystemClock.uptimeMillis()

    override fun draw(c: Canvas) {
        val b = bounds
        if (b.isEmpty) return super.draw(c)
        val t = (SystemClock.uptimeMillis() - t0) / 1000f
        val cx = b.exactCenterX(); val cy = b.exactCenterY(); val h = b.height().toFloat()
        c.save()
        when (fx) {
            "pulse" -> { val s = 1f + 0.08f * Math.sin(t * 4.0).toFloat(); c.scale(s, s, cx, cy) }
            "bounce" -> c.translate(0f, -Math.abs(Math.sin(t * 3.0)).toFloat() * h * 0.12f)
            "shake" -> c.rotate((Math.sin(t * 18.0) * 6.0 * (if ((t % 2.5f) < 0.6f) 1.0 else 0.0)).toFloat(), cx, cy)
            "spin" -> c.rotate((t * 90f) % 360f, cx, cy)
            "float" -> { c.translate(0f, Math.sin(t * 2.0).toFloat() * h * 0.05f) }
        }
        super.draw(c)
        c.restore()
        if (running) scheduleSelf(this, SystemClock.uptimeMillis() + 33)
    }

    override fun run() { invalidateSelf() }
    override fun start() { if (!running) { running = true; scheduleSelf(this, SystemClock.uptimeMillis() + 33) } }
    override fun stop() { running = false; unscheduleSelf(this) }
    override fun isRunning() = running
    override fun setVisible(visible: Boolean, restart: Boolean): Boolean {
        val r = super.setVisible(visible, restart)
        if (visible) start() else stop()
        return r
    }
    override fun getConstantState(): ConstantState? = null
}
