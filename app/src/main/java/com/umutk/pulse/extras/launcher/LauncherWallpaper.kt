package com.umutk.pulse.extras.launcher

import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.clickable
import android.app.WallpaperManager
import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.umutk.pulse.features.wallsFor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import com.umutk.pulse.LaunchedVisible

/** The looks Supernova draws (and Pulse's own Material look where Supernova cannot run): they show the phone's wallpaper. */
fun isSupernovaLook(lookId: String): Boolean = lookId == "material" || lookId == "amoled"

/** The stock picture this look's wallpaper shows: the launcher's pick for the look, else its first picture. */
fun wallpaperRes(lookId: String, landscape: Boolean = false): Int? {
    // Supernova (Material / AMOLED): the dark mountain under the stars is the default; a wallpaper the person sets (in the phone's settings, in Supernova
    // or as Look > Custom wallpaper) takes its place (PhoneWall)
    if (isSupernovaLook(lookId)) return com.umutk.pulse.R.drawable.wall_supernova_mountain
    val all = wallsFor(lookId)
    if (all.isEmpty()) return null
    // "a different wallpaper every day": the day of the year picks the picture
    var i = (if (LauncherPrefs.wallDaily) java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR) % all.size else LauncherPrefs.wallIndex(lookId)).coerceIn(0, all.lastIndex)
    // a phone picture is tall: a rotated screen takes the first desktop picture of the look instead
    // Windows 11: a turned screen shows the same artwork in the other shape (phone <-> desktop); the blue bloom, the default, has its wide version too
    if (lookId == "win11" && landscape == com.umutk.pulse.features.isMobileWall(lookId, i)) com.umutk.pulse.features.win11Pair(i)?.let { return all[it] }
    if (landscape && lookId == "win11" && com.umutk.pulse.features.isMobileWall(lookId, i)) return com.umutk.pulse.R.drawable.win11_wall_17
    if (landscape && com.umutk.pulse.features.isMobileWall(lookId, i)) i = all.indices.firstOrNull { !com.umutk.pulse.features.isMobileWall(lookId, it) } ?: i
    // a desktop picture is wide: a portrait screen takes the first phone picture instead
    else if (!landscape && !com.umutk.pulse.features.isMobileWall(lookId, i)) i = all.indices.firstOrNull { com.umutk.pulse.features.isMobileWall(lookId, it) } ?: i
    return all[i]
}

/** Decode the wallpaper currently behind the launcher, including a custom portrait/landscape file. */
fun launcherWallpaperBitmap(ctx: Context, lookId: String, landscape: Boolean): androidx.compose.ui.graphics.ImageBitmap? = runCatching {
    val ownPath = (if (landscape) LauncherPrefs.wallFileLand.ifEmpty { LauncherPrefs.wallFile } else LauncherPrefs.wallFile.ifEmpty { LauncherPrefs.wallFileLand })
    val own = ownPath.takeIf { it.isNotEmpty() }?.let { java.io.File(it) }?.takeIf { it.isFile }
    val hd = own?.let { com.umutk.pulse.extras.store.HdWalls.decodeFit(ctx, it.path) }
        ?: wallpaperRes(lookId, landscape)?.let { r ->
            com.umutk.pulse.extras.store.HdWalls.file(ctx, r)?.let { com.umutk.pulse.extras.store.HdWalls.decodeFit(ctx, it.path) }
                ?: android.graphics.BitmapFactory.decodeResource(ctx.resources, r)
        }
    hd?.asImageBitmap()
}.getOrNull()

/** The look's wallpaper behind the launcher, or [fallback] when the look has no stock picture. */
@Composable
fun LauncherWallpaper(lookId: String, fallback: Brush, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val land = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val res = wallpaperRes(lookId, land)
    // the picture is decoded at its own size: only one at least twice as big as the screen is made smaller (the half-size decode it had made a 1280 x 800 picture 640 x 400 and then stretched it over the screen, which is what looked blurry)
    // a downloaded pack of higher-quality wallpapers (4K for Windows 11) takes the place of the small stock picture
    val packs by com.umutk.pulse.extras.store.StoreInstaller.rev.collectAsState()
    // the higher-quality pictures of the look come by themselves, no question asked
    androidx.compose.runtime.LaunchedEffect(lookId) { com.umutk.pulse.extras.store.HdWalls.packFor(lookId)?.let { com.umutk.pulse.extras.store.PackAuto.ensure(ctx, it.first) } }
    // the launcher runs in a process of its own: a pack downloaded from Pulse (another process) does not reach [packs], so the big file is looked for again
    // whenever the launcher comes back to the screen, and every few seconds while the pack is not there yet
    var hdPath by remember(res) { androidx.compose.runtime.mutableStateOf(res?.let { com.umutk.pulse.extras.store.HdWalls.file(ctx, it)?.path }) }
    val owner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(owner, res) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) hdPath = res?.let { com.umutk.pulse.extras.store.HdWalls.file(ctx, it)?.path } }
        owner.lifecycle.addObserver(obs); onDispose { owner.lifecycle.removeObserver(obs) }
    }
    androidx.compose.runtime.LaunchedEffect(res, hdPath) {
        if (res == null || hdPath != null || com.umutk.pulse.extras.store.HdWalls.packFor(lookId) == null) return@LaunchedEffect
        repeat(40) { delay(3000); com.umutk.pulse.extras.store.HdWalls.file(ctx, res)?.let { hdPath = it.path; return@LaunchedEffect } }
    }
    val bmp = remember(res, packs, hdPath, LauncherPrefs.wallFile, LauncherPrefs.wallFileLand, land) {
        // a picture of the person's own (Look > Custom wallpaper) or a file chosen in "more wallpapers" wins over the stock picture, and shows on a look that has no stock one too;
        // the turned phone has its own picture, and with only one chosen it serves both ways
        val ownPath = (if (land) LauncherPrefs.wallFileLand.ifEmpty { LauncherPrefs.wallFile } else LauncherPrefs.wallFile.ifEmpty { LauncherPrefs.wallFileLand })
        val own = ownPath.takeIf { it.isNotEmpty() }?.let { java.io.File(it) }?.takeIf { it.isFile }
        if (res == null && own == null) null else {
            val hd = own ?: res?.let { com.umutk.pulse.extras.store.HdWalls.file(ctx, it) }
            val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            if (hd != null) BitmapFactory.decodeFile(hd.path, b) else BitmapFactory.decodeResource(ctx.resources, res!!, b)
            val dm = ctx.resources.displayMetrics
            val need = maxOf(dm.widthPixels, dm.heightPixels)
            var step = 1
            while (b.outWidth / (step * 2) >= need && b.outHeight / (step * 2) >= need) step *= 2
            val o = BitmapFactory.Options().apply { inSampleSize = step }
            (if (hd != null) BitmapFactory.decodeFile(hd.path, o) else BitmapFactory.decodeResource(ctx.resources, res!!, o))?.asImageBitmap()
        }
    }
    Box(modifier.fillMaxSize()) {
        val live = LauncherPrefs.wallLive.takeIf { it.isNotEmpty() && java.io.File(it).isFile }
        if (live != null) LiveWallpaper(live, Modifier.fillMaxSize())
        else if (bmp != null) Image(bmp, null, Modifier.fillMaxSize().then(if (LauncherPrefs.wallBlur > 0) Modifier.blur(LauncherPrefs.wallBlur.dp) else Modifier), contentScale = ContentScale.Crop, filterQuality = androidx.compose.ui.graphics.FilterQuality.High)
        else Box(Modifier.fillMaxSize().background(fallback))
        if (LauncherPrefs.wallDim > 0) Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = LauncherPrefs.wallDim / 100f)))
        content()
    }
}

/** Same, for a looks whose fallback is a plain colour. */
@Composable
fun LauncherWallpaper(lookId: String, fallback: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    LauncherWallpaper(lookId, SolidColor(fallback), modifier, content)

/** Clock and date for the right end of a taskbar; refreshes every 15 s. */
@Composable
fun TaskbarClock(color: Color, modifier: Modifier = Modifier) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedVisible(Unit) { while (true) { delay(15_000L); now = System.currentTimeMillis() } }
    val time = SimpleDateFormat(if (LauncherPrefs.clock24) "HH:mm" else "h:mm a", Locale.getDefault()).format(Date(now))
    val date = SimpleDateFormat(when (LauncherPrefs.dateFmt) { "mdy" -> "MM/dd/yy"; "ymd" -> "yyyy-MM-dd"; else -> "dd/MM/yy" }, Locale.getDefault()).format(Date(now))
    Text("$time\n$date", color = color, fontSize = 12.sp, lineHeight = 14.sp, textAlign = TextAlign.End, modifier = modifier.clickable { LauncherSession.clockOpen = !LauncherSession.clockOpen })
}

/** Sets the look's picture as the phone wallpaper. False when there is no picture or the system refuses. */
fun setPhoneWallpaper(c: Context, lookId: String): Boolean = runCatching {
    val res = wallpaperRes(lookId) ?: return false
    val full = (com.umutk.pulse.extras.store.HdWalls.file(c, res)?.let { com.umutk.pulse.extras.store.HdWalls.decodeFit(c, it.path) } ?: BitmapFactory.decodeResource(c.resources, res)) ?: return false
    WallpaperManager.getInstance(c).setBitmap(full)
    true
}.getOrDefault(false)
