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

    /** The upright picture the launcher shows for [lookId]: the person's own, a Linux distribution's (once fetched), else the look's stock phone picture. */
    private fun source(c: Context, lookId: String): Pair<String, () -> Bitmap?>? {
        fun dec(f: File?) = f?.takeIf { it.isFile }?.let { com.umutk.pulse.extras.store.HdWalls.decodeFit(c, it.path) }
        val own = (LauncherPrefs.wallFile.ifEmpty { LauncherPrefs.wallFileLand }).takeIf { it.isNotEmpty() }?.let { File(it) }?.takeIf { it.isFile }
        if (own != null) return ("own|" + own.path + "|" + own.lastModified()) to { dec(own) }
        if (LinuxWalls.has(lookId)) {
            // the tall picture of the distribution, else its wide one; not fetched yet: nothing now (the next return home tries again)
            val f = LinuxWalls.file(c, lookId, false).takeIf { it.isFile } ?: LinuxWalls.file(c, lookId, true).takeIf { it.isFile } ?: return null
            return ("linux|" + f.path) to { dec(f) }
        }
        val r = wallpaperRes(lookId, false)
        if (r != null) {
            val hd = com.umutk.pulse.extras.store.HdWalls.file(c, r)
            return ("res|$r|" + (hd != null)) to { dec(hd) ?: runCatching { BitmapFactory.decodeResource(c.resources, r) }.getOrNull() }
        }
        // Supernova with no picture of its own: the phone's own wallpaper (saved before Pulse changed it) comes back, not the last Windows picture
        if (SupernovaHome.on(lookId) && backup(c).isFile) return "backup" to { dec(backup(c)) }
        return null
    }

    /**
     * The launcher is on screen: its picture becomes the phone's when Pulse is the home app (off the main thread). It is the same upright picture the launcher
     * shows, cut to the screen's shape, so the recent apps and the lock screen show what the desktop shows (the wide desktop picture went in before, and phones
     * zoomed it into a different, blurry picture behind the recent apps).
     */
    fun sync(c: Context, lookId: String) {
        val app = c.applicationContext
        if (!enabled(app) || !isDefaultHome(app)) return
        val (id, load) = source(app, lookId) ?: return
        val k = "w3|$lookId|$id"
        if (prefs(app).getString("key", "") == k) return
        Thread {
            runCatching {
                val wm = WallpaperManager.getInstance(app)
                // the phone's own wallpaper is kept before the first change
                if (!backup(app).isFile) {
                    val bmp = runCatching { wm.drawable?.toBitmap() }.getOrNull() ?: return@runCatching
                    backup(app).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
                val pic = load() ?: return@runCatching
                wm.setBitmap(upright(app, pic), null, true, WallpaperManager.FLAG_SYSTEM)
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

/** While the launcher shows: a new picture (one picked, or a distribution's picture that has just been fetched) becomes the phone's at once. */
@androidx.compose.runtime.Composable
internal fun PhoneWallKeeper(c: Context) {
    val look = LauncherPrefs.look
    val idx = LauncherPrefs.wallIndex(look)
    androidx.compose.runtime.LaunchedEffect(look, LauncherPrefs.wallFile, LauncherPrefs.wallFileLand, LinuxWalls.rev, idx) { PhoneWall.sync(c, look) }
}
