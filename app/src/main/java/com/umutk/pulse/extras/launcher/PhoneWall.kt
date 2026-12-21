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

    /** The phone's wallpaper is one the person chose (changed outside Pulse, or brought back): Supernova keeps it instead of its default picture. */
    fun ownPicked(c: Context): Boolean = prefs(c).getBoolean("own", false)

    /** Supernova's default picture again (Look > Default wallpaper, or Supernova's Wallpapers menu): the person's own picture is let go. */
    fun useDefault(c: Context, lookId: String) {
        val app = c.applicationContext
        prefs(app).edit().putBoolean("own", false).remove("key").apply()
        if (LauncherPrefs.wallFile.isNotEmpty()) { LauncherPrefs.wallFile = ""; LauncherPrefs.save(app) }
        if (enabled(app) && isDefaultHome(app)) { sync(app, lookId, forceDefault = true); return }
        // the phone's wallpaper does not follow the launcher here: the picture is put on once, as asked
        Thread { setPhoneWallpaper(app, lookId) }.start()
    }

    fun isDefaultHome(c: Context): Boolean = runCatching {
        c.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == c.packageName
    }.getOrDefault(false)

    /** The upright picture the launcher shows for [lookId]: the person's own, a Linux distribution's (once fetched), else the look's stock phone picture. */
    private fun source(c: Context, lookId: String): Pair<String, () -> Bitmap?>? {
        fun dec(f: File?) = f?.takeIf { it.isFile }?.let { com.umutk.pulse.extras.store.HdWalls.decodeFit(c, it.path) }
        val own = (LauncherPrefs.wallFile.ifEmpty { LauncherPrefs.wallFileLand }).takeIf { it.isNotEmpty() }?.let { File(it) }?.takeIf { it.isFile }
        if (own != null) return ("own|" + own.path + "|" + own.lastModified()) to { dec(own) }
        // Supernova shows the phone's wallpaper: one the person picked (in the phone's settings, in Supernova, or brought back) stays; otherwise the
        // default mountain picture goes on (wallpaperRes, below), never the last look's picture
        if (SupernovaHome.on(lookId) || isSupernovaLook(lookId)) {
            // the "person's own" copy is one of Pulse's own pictures (an older Pulse put the Windows 11 bloom on the phone, then kept it as the
            // person's): it is let go, and Supernova's mountain goes on
            // once: a saved "own" picture from before (the blue bloom Pulse had put on the phone, which the picture check did not recognise) is deleted, so
            // the next sync saves the phone's wallpaper afresh and Supernova starts clean
            if (!prefs(c).getBoolean("bloom_fix_1", false)) {
                prefs(c).edit().putBoolean("bloom_fix_1", true).putBoolean("own", false).remove("key").apply()
                backup(c).delete()
            }
            if (ownPicked(c) && backup(c).isFile && isPulsePicture(c, backup(c))) { prefs(c).edit().putBoolean("own", false).remove("key").apply(); backup(c).delete() }
            else if (ownPicked(c) && backup(c).isFile) return ("backup|" + backup(c).lastModified()) to { BitmapFactory.decodeFile(backup(c).path) }
            if (ownPicked(c)) return null
        }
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
        return null
    }

    /**
     * The launcher is on screen: its picture becomes the phone's when Pulse is the home app (off the main thread). It is the same upright picture the launcher
     * shows, cut to the screen's shape, so the recent apps and the lock screen show what the desktop shows (the wide desktop picture went in before, and phones
     * zoomed it into a different, blurry picture behind the recent apps).
     */
    fun sync(c: Context, lookId: String, forceDefault: Boolean = false) {
        val app = c.applicationContext
        if (!enabled(app) || !isDefaultHome(app)) return
        Thread {
            synchronized(this) {
                runCatching {
                    val wm = WallpaperManager.getInstance(app)
                    val p = prefs(app)
                    val now = if (android.os.Build.VERSION.SDK_INT >= 24) wm.getWallpaperId(WallpaperManager.FLAG_SYSTEM) else -1
                    // the phone's wallpaper is not the one Pulse put there (the first time, or the person picked a new one in the phone's settings):
                    // that one is the person's own, kept so that Supernova and leaving Pulse bring it back
                    val mine = p.getInt("setId", Int.MIN_VALUE)
                    var fresh = false
                    val changed = now != -1 && mine != Int.MIN_VALUE && now != mine
                    if (!backup(app).isFile || changed) {
                        // the person's earlier wallpaper is not lost to a Pulse picture: when the "new" wallpaper turns out to be one of Pulse's own
                        // (the phone gives it a new id after it was set), the saved copy of the person's own stays as it was
                        val old = backup(app).takeIf { it.isFile }?.readBytes()
                        fresh = keep(app, wm)
                        if (fresh && old != null && isPulsePicture(app, backup(app))) { backup(app).writeBytes(old); fresh = false; p.edit().putInt("setId", now).apply() }
                        // a wallpaper set after Pulse's own (in the phone's settings, Supernova's picker, another app) is the person's choice: Supernova keeps it
                        if (fresh) {
                            val e = p.edit().remove("key").putInt("setId", now)
                            if (changed && !isPulsePicture(app, backup(app))) e.putBoolean("own", true)
                            e.apply()
                        }
                    }
                    // a live wallpaper the person runs is theirs too (it cannot be saved as a picture): Supernova leaves it on
                    if (wm.wallpaperInfo != null && (changed || mine == Int.MIN_VALUE)) p.edit().putBoolean("own", true).apply()
                    // marked as the person's own but no copy kept: the phone's picture is copied now, so it can be checked against Pulse's own pictures
                    if (p.getBoolean("own", false) && !backup(app).isFile && wm.wallpaperInfo == null) keep(app, wm)
                    // asked for Supernova's default picture: whatever the phone had is saved above, then the default goes on
                    if (forceDefault) p.edit().putBoolean("own", false).remove("key").apply()
                    val (id, load) = source(app, lookId) ?: return@runCatching
                    val k = "w4|$lookId|$id"
                    // Supernova and the person's own wallpaper is already on the phone (a live one too): it stays as it is
                    if (id.startsWith("backup") && fresh) { p.edit().putString("key", k).apply(); return@runCatching }
                    if (p.getString("key", "") == k && (now == -1 || now == p.getInt("setId", now))) return@runCatching
                    val pic = load() ?: return@runCatching
                    wm.setBitmap(if (id.startsWith("backup")) pic else upright(app, pic), null, true, WallpaperManager.FLAG_SYSTEM)
                    val after = if (android.os.Build.VERSION.SDK_INT >= 24) wm.getWallpaperId(WallpaperManager.FLAG_SYSTEM) else -1
                    p.edit().putString("key", k).putInt("setId", after).apply()
                }
            }
        }.start()
    }

    /** Copies the phone's current wallpaper as the person's own (its file at full size where the phone hands it over, else the picture it shows). */
    private fun keep(app: Context, wm: WallpaperManager): Boolean = runCatching {
        val f = backup(app)
        val tmp = File(app.filesDir, "phone_wall_backup.tmp")
        val ok = if (android.os.Build.VERSION.SDK_INT >= 24) runCatching {
            wm.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)?.use { pfd -> android.os.ParcelFileDescriptor.AutoCloseInputStream(pfd).use { i -> tmp.outputStream().use { o -> i.copyTo(o) } } }
            tmp.length() > 0 && BitmapFactory.decodeFile(tmp.path, BitmapFactory.Options().apply { inJustDecodeBounds = true }).let { true }
        }.getOrDefault(false) else false
        if (!ok) {
            val bmp = wm.drawable?.toBitmap() ?: return false
            tmp.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        tmp.renameTo(f)
    }.getOrDefault(false)

    /** A small picture print (8x8 brightness above or below the mean): the same picture, cropped or scaled a little, prints nearly the same. */
    private fun print(b: Bitmap): Long {
        val s = Bitmap.createScaledBitmap(b, 8, 8, true)
        val px = IntArray(64); s.getPixels(px, 0, 8, 0, 0, 8, 8); if (s !== b) s.recycle()
        val g = px.map { ((it shr 16 and 255) * 30 + (it shr 8 and 255) * 59 + (it and 255) * 11) / 100 }
        val avg = g.average()
        var h = 0L; g.forEachIndexed { i, v -> if (v > avg) h = h or (1L shl i) }
        return h
    }
    private fun small(path: String): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(path, o)
        var ss = 1; while (maxOf(o.outWidth, o.outHeight) / ss > 256) ss *= 2
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = ss })
    }
    private fun smallRes(c: Context, r: Int): Bitmap? = runCatching {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeResource(c.resources, r, o)
        var ss = 1; while (maxOf(o.outWidth, o.outHeight) / ss > 256) ss *= 2
        BitmapFactory.decodeResource(c.resources, r, BitmapFactory.Options().apply { inSampleSize = ss })
    }.getOrNull()
    @Volatile private var known: LongArray? = null
    /** The prints of every stock picture of the Windows looks (worked out once, kept). */
    private fun knownPrints(c: Context): LongArray {
        known?.let { return it }
        val p = prefs(c)
        val v = com.umutk.pulse.BuildConfig.VERSION_CODE + 1000
        p.getString("prints", null)?.takeIf { p.getInt("printsV", 0) == v }?.split(',')?.mapNotNull { it.toLongOrNull() }?.toLongArray()?.let { known = it; return it }
        val res = (listOf("win11", "win10", "win7", "xp", "win95").flatMap { com.umutk.pulse.features.wallsFor(it) } + com.umutk.pulse.R.drawable.splash_win11_wallpaper + com.umutk.pulse.R.drawable.wall_supernova_mountain).distinct()
        val out = res.mapNotNull { r -> smallRes(c, r)?.let { b -> print(b).also { b.recycle() } } }
        // a cut to the screen's shape (upright) prints differently: the middle of each wide picture too
        val mids = res.mapNotNull { r -> smallRes(c, r)?.let { b -> (if (b.width > b.height) upright(c, b) else null)?.let { m -> print(m).also { if (m !== b) m.recycle(); b.recycle() } } } }
        val all = (out + mids).toLongArray()
        p.edit().putString("prints", all.joinToString(",")).putInt("printsV", v).apply()
        known = all
        return all
    }
    /** True when [f] is one of Pulse's own stock pictures (as the phone keeps it: cut to the screen, a little scaled). */
    fun isPulsePicture(c: Context, f: File): Boolean = runCatching {
        val b = small(f.path) ?: return@runCatching false
        val h = print(b); b.recycle()
        knownPrints(c.applicationContext).any { java.lang.Long.bitCount(it xor h) <= 12 }
    }.getOrDefault(false)

    /** Puts the phone's own wallpaper back (and forgets the saved copy). */
    fun restore(c: Context, chosen: Boolean = true) {
        val app = c.applicationContext
        val f = backup(app)
        if (!f.isFile) return
        Thread {
            runCatching {
                val bmp = BitmapFactory.decodeFile(f.path) ?: return@runCatching
                WallpaperManager.getInstance(app).setBitmap(bmp, null, true, WallpaperManager.FLAG_SYSTEM)
                f.delete()
                // brought back on purpose: it is the person's own from now on, Supernova does not cover it with its default (not when Pulse only left the home role)
                prefs(app).edit().remove("key").remove("setId").also { if (chosen) it.putBoolean("own", true) }.apply()
            }
        }.start()
    }

    /** Pulse's own app opens: when another launcher has become the home app, the phone's wallpaper returns. */
    fun restoreIfLeft(c: Context) { if (hasBackup(c) && !isDefaultHome(c)) restore(c, chosen = false) }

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
