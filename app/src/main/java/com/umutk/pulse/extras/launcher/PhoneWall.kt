package com.umutk.pulse.extras.launcher

import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import androidx.core.graphics.drawable.toBitmap
import java.io.File

/**
 * While Pulse is the home app, the launcher's wallpaper is also the phone's wallpaper (so the recent apps and the lock-side previews show the same picture).
 * The wallpaper the phone had is saved first and goes back when Pulse stops being the home app (checked whenever Pulse's own app opens), when the switch is turned
 * off, or with the button in Look. Without a saved copy nothing is changed.
 */
object PhoneWall {
    private fun prefs(c: Context) = c.getSharedPreferences("pulse_phone_wall", Context.MODE_PRIVATE)
    private fun backup(c: Context) = File(c.filesDir, "phone_wall_backup.png")

    // on by default while Pulse is the home app: the recent apps show the launcher's picture, not the old phone wallpaper (the phone's own is saved and restored)
    fun enabled(c: Context): Boolean = prefs(c).getBoolean("sync", true)
    fun setEnabled(c: Context, on: Boolean) { prefs(c).edit().putBoolean("sync", on).apply(); if (!on) restore(c) }
    fun hasBackup(c: Context): Boolean = backup(c).isFile

    fun isDefaultHome(c: Context): Boolean = runCatching {
        c.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == c.packageName
    }.getOrDefault(false)

    // the 4K file once its pack is in counts too: the phone takes the big picture as soon as it is downloaded
    private fun key(c: Context, lookId: String): String = "w2|$lookId|${wallpaperRes(lookId)}|${LauncherPrefs.wallFile}|${LauncherPrefs.wallFileLand}|" +
        (wallpaperRes(lookId)?.let { com.umutk.pulse.extras.store.HdWalls.file(c, it) != null } ?: false) +
        // a Linux look: its own wallpaper (Kali's dragon ...), once it is on the phone
        (if (lookId in LINUX_LOOKS) "|lx${LauncherPrefs.wallIndex(lookId)}:${LinuxWalls.file(c, lookId, true).isFile}" else "")

    /** The launcher is on screen: its picture becomes the phone's when Pulse is the home app (off the main thread). */
    fun sync(c: Context, lookId: String) {
        val app = c.applicationContext
        if (!enabled(app) || !isDefaultHome(app)) return
        val k = key(app, lookId)
        if (prefs(app).getString("key", "") == k) return
        Thread {
            runCatching {
                val wm = WallpaperManager.getInstance(app)
                // the phone's own wallpaper is kept before the first change
                if (!backup(app).isFile) {
                    val bmp = runCatching { wm.drawable?.toBitmap() }.getOrNull() ?: return@runCatching
                    backup(app).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
                // the phone's wallpaper is made for the phone held upright: the upright picture, else the turned-phone one
                // the wide picture goes in whole, with the upright middle as the part to show: the phone held upright shows that part, and turned on its side it shows the
                // same picture wide (an upright cut was stretched over the turned screen, which looked like another, broken wallpaper)
                fun dec(f: File?) = f?.takeIf { it.isFile }?.let { com.umutk.pulse.extras.store.HdWalls.decodeFit(app, it.path) }
                fun decRes(r: Int) = com.umutk.pulse.extras.store.HdWalls.file(app, r)?.let { dec(it) } ?: runCatching { BitmapFactory.decodeResource(app.resources, r) }.getOrNull()
                val ownWide = LauncherPrefs.wallFileLand.takeIf { it.isNotEmpty() }?.let { File(it) }
                val ownUp = LauncherPrefs.wallFile.takeIf { it.isNotEmpty() }?.let { File(it) }
                val lx = lookId in LINUX_LOOKS
                val wide = dec(ownWide) ?: (if (ownUp == null) (wallpaperRes(lookId, true)?.let { decRes(it) } ?: (if (lx) dec(LinuxWalls.file(app, lookId, true)) else null)) else dec(ownUp))
                // Supernova with no picture of its own: the phone's own wallpaper (saved before Pulse changed it) comes back, not the last Windows picture
                val full = wide?.takeIf { it.width > it.height } ?: dec(ownUp) ?: wallpaperRes(lookId)?.let { decRes(it) } ?: (if (lx) dec(LinuxWalls.file(app, lookId, false)) else null)
                    ?: (if (SupernovaHome.on(lookId)) dec(backup(app)) else null) ?: return@runCatching
                if (full.width > full.height) {
                    val dm = app.resources.displayMetrics
                    val aspect = minOf(dm.widthPixels, dm.heightPixels).toFloat() / maxOf(dm.widthPixels, dm.heightPixels)
                    val w = (full.height * aspect).toInt().coerceIn(1, full.width)
                    wm.setBitmap(full, android.graphics.Rect((full.width - w) / 2, 0, (full.width - w) / 2 + w, full.height), true, WallpaperManager.FLAG_SYSTEM)
                } else wm.setBitmap(upright(app, full), null, true, WallpaperManager.FLAG_SYSTEM)
                prefs(app).edit().putString("key", k).apply()
            }
        }.start()
    }

    /** Puts the phone's own wallpaper back (and forgets the saved copy). */
    fun restore(c: Context) {
        val app = c.applicationContext
        val f = backup(app)
        if (!f.isFile) return
        Thread {
            runCatching {
                val bmp = BitmapFactory.decodeFile(f.path) ?: return@runCatching
                WallpaperManager.getInstance(app).setBitmap(bmp, null, true, WallpaperManager.FLAG_SYSTEM)
                f.delete()
                prefs(app).edit().remove("key").apply()
            }
        }.start()
    }

    /** Pulse's own app opens: when another launcher has become the home app, the phone's wallpaper returns. */
    fun restoreIfLeft(c: Context) { if (hasBackup(c) && !isDefaultHome(c)) restore(c) }

    /**
     * A wide picture is cut to the shape of the screen straight from its middle (no zoom, no stretching: what the phone would show of it anyway, but at its real size);
     * a picture that is already as tall as the screen is left alone.
     */
    private fun upright(c: Context, bm: Bitmap): Bitmap {
        val dm = c.resources.displayMetrics
        val aspect = minOf(dm.widthPixels, dm.heightPixels).toFloat() / maxOf(dm.widthPixels, dm.heightPixels)   // width / height of the upright screen
        val cur = bm.width.toFloat() / bm.height
        if (cur <= aspect * 1.02f) return bm
        val w = (bm.height * aspect).toInt().coerceIn(1, bm.width)
        return Bitmap.createBitmap(bm, (bm.width - w) / 2, 0, w, bm.height)
    }
}

/**
 * The launcher's look changes to [id]. Each Windows look comes with its own wallpaper, but going to Supernova (Material / AMOLED, which shows the phone's
 * wallpaper) carries the picture that was on screen along: it is kept as the launcher's own picture and becomes the phone's wallpaper.
 */
fun switchLauncherLook(ctx: Context, id: String) {
    val old = LauncherPrefs.look
    if (id == old) return
    val app = ctx.applicationContext
    // each look keeps its own picture: the one chosen for the look being left is remembered, the one of the new look comes back
    // (Supernova used to take the Windows picture along, then lose its own)
    fun group(l: String) = if (SupernovaHome.on(l)) "supernova" else l
    val mem = app.getSharedPreferences("launcher_look_walls", Context.MODE_PRIVATE)
    mem.edit().putString("up_" + group(old), LauncherPrefs.wallFile).putString("land_" + group(old), LauncherPrefs.wallFileLand).apply()
    fun ok(p: String?) = p?.takeIf { it.isNotEmpty() && File(it).isFile }.orEmpty()
    LauncherPrefs.wallFile = ok(mem.getString("up_" + group(id), ""))
    LauncherPrefs.wallFileLand = ok(mem.getString("land_" + group(id), ""))
    LauncherPrefs.look = id; LauncherPrefs.save(app)
    PhoneWall.sync(app, id)
}
