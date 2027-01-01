package com.umutk.pulse.extras.gamehub

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.widget.Toast
import androidx.compose.ui.graphics.asAndroidPath
import androidx.activity.compose.BackHandler
import androidx.compose.ui.focus.focusRequester
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import com.umutk.pulse.features.BlurBackdrop
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.drawable.toBitmap
import com.umutk.pulse.FluentFilled
import com.umutk.pulse.FluentPaths
import com.umutk.pulse.PField
import com.umutk.pulse.PSwitch
import com.umutk.pulse.extras.blackout.Privilege
import com.umutk.pulse.Compat
import com.umutk.pulse.tr
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PREFS = "gamehub"

/** A look of Game Hub: its colours, its corner radius, and whether it is flat (no gradients, as the Windows looks are). */
internal class Pal(val bg: Color, val card: Color, val text: Color, val sub: Color, val accent: Color, val radius: Dp = 14.dp, val flat: Boolean = false)

/** The looks of Game Hub, in the order they are offered. */
internal val THEMES = listOf("shelf", "shelfc", "amoled", "material", "glass", "win95", "winxp", "win8", "win10", "win11")

internal fun themeName(k: String): String = when (k) {
    "material" -> "Material"
    "glass" -> tr("Material, transparent", "Material, şeffaf")
    "shelf" -> tr("Shelf, dark (default)", "Raf, koyu (varsayılan)")
    "shelfc" -> tr("Shelf, light", "Raf, hafif")
    "win95" -> "Windows 95"
    "winxp" -> "Windows XP"
    "win8" -> "Windows 8"
    "win10" -> "Windows 10"
    "win11" -> "Windows 11"
    else -> "Amoled"
}

/** A colour of the system theme (Android 12 and later: the wallpaper colours), or the fallback on older phones. */
private fun systemColor(c: Context, res: Int, fallback: Color): Color =
    if (Build.VERSION.SDK_INT >= 31) runCatching { Color(c.getColor(res)) }.getOrDefault(fallback) else fallback

internal fun palOf(theme: String, c: Context): Pal = when (theme) {
    // the shelf: a dark room, warm wood-brown cards and an amber accent (the look of a game shelf with the box art standing on it)
    "shelf", "shelfc" -> Pal(Color(0xFF000000), Color(0xFF141414), Color.White, Color(0xFF9A9A9A), Color.White, 14.dp)
    // Material, see-through: a light veil for the ground and frosted cards, over a soft colour wash drawn behind the page
    "glass" -> Pal(Color(0x33000000), Color(0x40FFFFFF), Color.White, Color(0xFFD6D6DC), systemColor(c, android.R.color.system_accent1_200, Color(0xFFD0BCFF)), 20.dp)
    // Material follows the phone's own colours (the wallpaper palette) for the background, the cards and the accent
    "material" -> Pal(
        systemColor(c, android.R.color.system_neutral1_900, Color(0xFF1C1B1F)),
        systemColor(c, android.R.color.system_neutral1_800, Color(0xFF2B2930)),
        systemColor(c, android.R.color.system_neutral1_50, Color(0xFFE6E1E5)),
        systemColor(c, android.R.color.system_neutral2_200, Color(0xFFCAC4D0)),
        systemColor(c, android.R.color.system_accent1_200, Color(0xFFD0BCFF)),
        20.dp,
    )
    "win95" -> Pal(Color(0xFF008080), Color(0xFFC0C0C0), Color.Black, Color(0xFF404040), Color(0xFF000080), 0.dp, true)
    "winxp" -> Pal(Color(0xFFECE9D8), Color(0xFFFFFFFF), Color(0xFF000000), Color(0xFF444444), Color(0xFF316AC5), 6.dp, true)
    "win8" -> Pal(Color(0xFF000000), Color(0xFF1F1F1F), Color.White, Color(0xFFB0B0B0), Color(0xFF1BA1E2), 0.dp, true)
    "win10" -> Pal(Color(0xFFF0F0F0), Color(0xFFFFFFFF), Color(0xFF1A1A1A), Color(0xFF5A5A5A), Color(0xFF0078D4), 4.dp, true)
    "win11" -> Pal(Color(0xFFF3F3F3), Color(0xCCFFFFFF), Color(0xFF1A1A1A), Color(0xFF5A5A5A), Color(0xFF0067C0), 8.dp, true)
    else -> Pal(Color.Black, Color(0xFF111111), Color.White, Color(0xFF9A9A9A), Color.White)
}

internal class GameRow(val pkg: String, val name: String)

/** The ground of a page: the look's colour; the transparent look gets a soft wash of its accent under the veil. */
private fun Modifier.hubGround(theme: String, pal: Pal): Modifier =
    if (theme == "glass") background(Brush.linearGradient(listOf(pal.accent.copy(alpha = .55f), Color(0xFF0A0A12), pal.accent.copy(alpha = .3f)))).background(pal.bg) else background(pal.bg)

internal fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
internal fun hiddenSet(c: Context): Set<String> = prefs(c).getStringSet("hidden", emptySet()) ?: emptySet()
private fun saveHidden(c: Context, s: Set<String>) { prefs(c).edit().putStringSet("hidden", s).apply() }
/** Apps the person added to the library by hand (any app, not only the ones the system marks as games). */
private fun gridDp(c: Context): Int = when (prefs(c).getInt("grid", 0)) { 0 -> 84; 2 -> 128; else -> 100 }
private fun showHiddenInLibrary(c: Context): Boolean = prefs(c).getBoolean("showHidden", true)
/** An uninstalled game is forgotten everywhere: not hidden, not added by hand, no saved name (a hidden one used to stay on the shelf after it was removed). */
internal fun forgetGame(c: Context, pkg: String) {
    saveHidden(c, hiddenSet(c) - pkg); saveCustom(c, customSet(c) - pkg); prefs(c).edit().remove("name_$pkg").apply()
}
internal fun customSet(c: Context): Set<String> = prefs(c).getStringSet("custom", emptySet()) ?: emptySet()
internal fun saveCustom(c: Context, s: Set<String>) { prefs(c).edit().putStringSet("custom", s).apply() }

/** A hidden game has no name or icon for the system: each one without a saved name is shown for a moment (pm unhide), its name and icon are kept, and it is hidden again. */
private fun readHiddenInfo(c: Context) {
    if (!Privilege.mode.let { it == Privilege.Mode.Root || it == Privilege.Mode.Shizuku }) return
    val pm = c.packageManager
    for (pkg in hiddenSet(c)) {
        if (prefs(c).contains("name_$pkg")) continue
        Privilege.run("pm unhide $pkg")
        runCatching {
            val label = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
            prefs(c).edit().putString("name_$pkg", label).apply()
            val bmp = pm.getApplicationIcon(pkg).toBitmap(128, 128)
            iconFile(c, pkg).parentFile?.mkdirs()
            iconFile(c, pkg).outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
        Privilege.run("pm hide $pkg")
    }
}

/** Whether the system still shows the app to Pulse (a hidden app cannot be found by its package name). */
/**
 * Termux and its add-ons (Styling, API, Widget, Boot, X11) and Shizuku are tools, never games: when one of them is hidden (pm hide, by an older Game Hub
 * or from a shell) it is shown again and leaves Game Hub's records. Runs off the main thread; needs root or Shizuku to unhide.
 */
@Volatile private var unhideAt = 0L

fun unhideTools(c: Context, wait: Boolean = false) {
    // App manager, Pulse's start and every opening screen asked for it: once a minute in a process is enough (each pass can loop for half a minute)
    val now = android.os.SystemClock.uptimeMillis()
    if (unhideAt != 0L && now - unhideAt < 60_000L) return
    unhideAt = now
    val app = c.applicationContext
    val job = Runnable {
        runCatching {
            val p = prefs(app)
            p.edit().putStringSet("hidden", hiddenSet(app) - NEVER_HIDE).putStringSet("custom", customSet(app) - NEVER_HIDE).apply()
            val pm = app.packageManager
            val there = NEVER_HIDE.filter { pkg -> runCatching { pm.getApplicationInfo(pkg, android.content.pm.PackageManager.MATCH_UNINSTALLED_PACKAGES) }.isSuccess }
            fun stuck() = there.filter { !visibleTo(app, it) || runCatching { pm.getApplicationInfo(it, 0).let { a -> (a.flags and ApplicationInfo.FLAG_SUSPENDED) != 0 || !a.enabled } }.getOrDefault(false) }
            // after a reboot the shell (Shizuku) comes up later than Pulse: it is looked for again for half a minute, and every way of hiding is undone (hidden, suspended, switched off), for user 0 too
            var tries = 0
            while (stuck().isNotEmpty() && tries < 10) {
                if (Privilege.mode == Privilege.Mode.None) runCatching { Privilege.detect() }
                if (Privilege.mode.let { it == Privilege.Mode.Root || it == Privilege.Mode.Shizuku })
                    Privilege.run(stuck().joinToString("; ") { "pm unhide $it; pm unhide --user 0 $it; pm unsuspend $it; pm unsuspend --user 0 $it; pm enable $it; pm enable --user 0 $it" })
                if (stuck().isEmpty()) break
                tries++; Thread.sleep(3000)
            }
            p.edit().putStringSet("pendingHide", (p.getStringSet("pendingHide", emptySet()) ?: emptySet()) - NEVER_HIDE).apply()
        }
    }
    // wait = the caller is already a background queue (StartupQueue), so the work runs there and nothing else starts beside it
    if (wait) job.run() else Thread(job).start()
}

internal fun visibleTo(c: Context, pkg: String): Boolean = runCatching { c.packageManager.getApplicationInfo(pkg, 0) }.isSuccess

/** Games switched on in the old add list (before a switch meant hiding) are hidden now, once: each one is hidden and leaves that list. */
private fun migrateAdded(c: Context) {
    if (!Privilege.mode.let { it == Privilege.Mode.Root || it == Privilege.Mode.Shizuku }) return
    val left = customSet(c).filter { pkg -> !setGameHidden(c, pkg, true, quiet = true) }.toSet()
    if (left != customSet(c)) saveCustom(c, left)
}

/** The hidden list must match the system: a game listed as hidden that the system still shows is hidden again, and one that
 *  stays visible leaves the list, so the switch never says "hidden" for a game that is on the screen. Needs root or Shizuku. */
private fun reconcileHidden(c: Context) {
    if (!Privilege.mode.let { it == Privilege.Mode.Root || it == Privilege.Mode.Shizuku }) return
    val real = hiddenSet(c).filter { pkg ->
        if (!visibleTo(c, pkg)) true
        else { Privilege.run("pm hide $pkg"); !visibleTo(c, pkg) }
    }.toSet()
    if (real != hiddenSet(c)) saveHidden(c, real)
}

/** Whether the app is on the phone at all (hidden with pm hide still counts; a removed one does not). */
private fun onPhone(c: Context, pkg: String): Boolean =
    runCatching { c.packageManager.getApplicationInfo(pkg, android.content.pm.PackageManager.MATCH_UNINSTALLED_PACKAGES).let { !leftOver(it) } }.getOrDefault(false)

/** Removed, with only its data (or another profile's copy) left behind: the system still names such an app, but it is not installed; a hidden one is. */
private fun leftOver(ai: ApplicationInfo) = (ai.flags and ApplicationInfo.FLAG_INSTALLED) == 0
private fun gone(c: Context, pkg: String) = runCatching { leftOver(c.packageManager.getApplicationInfo(pkg, android.content.pm.PackageManager.MATCH_UNINSTALLED_PACKAGES)) }.getOrDefault(false)
/** Asked to be deleted, and there is nothing (left) to delete: it only leaves the shelf. */
internal fun notThere(c: Context, pkg: String) = !visibleTo(c, pkg) && !onPhone(c, pkg)

/** Apps Game Hub never hides, even when one is added to a list by hand. */
internal val NEVER_HIDE = setOf("com.termux", "com.termux.api", "com.termux.x11", "com.termux.styling", "com.termux.widget", "com.termux.boot", "moe.shizuku.privileged.api")

/** Games the system does not always mark as games (their category is missing), so the list names them. */
private val ALWAYS_GAMES = setOf("com.supercell.clashroyale", "com.supercell.clashofclans", "com.supercell.brawlstars", "com.supercell.hayday", "com.supercell.squad")

/** The games: the installed ones the system marks as games (Android 8 and later), and the hidden ones from the saved name. */
internal fun loadGames(c: Context): List<GameRow> {
    val pm = c.packageManager
    // a game removed from the phone leaves Game Hub's lists too (it stayed in the hidden and the added lists after it was uninstalled)
    // only a game the system really lost leaves the lists: a hidden game can look "not found" to the app, so with root or Shizuku the shell is asked (pm list packages -u keeps
    // the hidden ones), and without them nothing is forgotten (hidden games vanished from the lists when the app could not see them)
    (hiddenSet(c) + customSet(c)).filter { gone(c, it) }.forEach { forgetGame(c, it) }
    val known = (hiddenSet(c) + customSet(c)).filter { !onPhone(c, it) }
    if (known.isNotEmpty() && Privilege.mode.let { it == Privilege.Mode.Root || it == Privilege.Mode.Shizuku }) {
        val all = Privilege.run("pm list packages -u").text
        if (all.contains("package:")) known.filter { !all.contains("package:$it\n") && !all.endsWith("package:$it") }.forEach { forgetGame(c, it) }
    }
    // tools that must never be hidden from the launcher (Termux and the like): if one got hidden, it is shown again and leaves Game Hub's lists
    (hiddenSet(c) + customSet(c)).filter { it in NEVER_HIDE }.forEach { Privilege.run("pm unhide $it"); forgetGame(c, it) }
    val installed = runCatching {
        pm.getInstalledApplications(0)
            .filter { ai -> ai.packageName != c.packageName && Build.VERSION.SDK_INT >= 26 && ai.category == ApplicationInfo.CATEGORY_GAME }
            .map { ai -> GameRow(ai.packageName, prettyName(c, ai.packageName, pm.getApplicationLabel(ai).toString())) }
    }.getOrDefault(emptyList())
    val seen = installed.map { it.pkg }.toSet()
    // games hidden outside Pulse (pm hide from a shell): the system lists them only with MATCH_UNINSTALLED_PACKAGES; they join the hidden games so they show in the lists and can be shown again
    val outside = runCatching {
        pm.getInstalledApplications(android.content.pm.PackageManager.MATCH_UNINSTALLED_PACKAGES)
            .filter { ai -> ai.packageName != c.packageName && ai.packageName !in seen && ai.packageName !in hiddenSet(c) && !leftOver(ai) &&
                (ai.packageName in ALWAYS_GAMES || (Build.VERSION.SDK_INT >= 26 && ai.category == ApplicationInfo.CATEGORY_GAME)) &&
                !visibleTo(c, ai.packageName) }
            .map { it.packageName }
    }.getOrDefault(emptyList())
    if (outside.isNotEmpty()) {
        for (pkg in outside) runCatching { prefs(c).edit().putString("name_$pkg", pm.getApplicationLabel(pm.getApplicationInfo(pkg, android.content.pm.PackageManager.MATCH_UNINSTALLED_PACKAGES)).toString()).apply() }
        saveHidden(c, hiddenSet(c) + outside)
    }
    val hiddenRows = hiddenSet(c).filter { it !in seen && it !in NEVER_HIDE }.map { GameRow(it, prettyName(c, it, prefs(c).getString("name_$it", null) ?: it)) }
    val added = customSet(c).filter { it !in seen && it !in hiddenSet(c) }.mapNotNull { pkg ->
        runCatching { GameRow(pkg, prettyName(c, pkg, pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString())) }.getOrNull()
    }
    return (installed + hiddenRows + added).distinctBy { it.pkg }.sortedBy { it.name.lowercase() }
}

/** The games Game Hub lists, read quickly (no shell): the launcher's drawer leaves them out, they are in Game Hub. */
fun gameHubPackages(c: Context): Set<String> = runCatching {
    val pm = c.packageManager
    val sys = pm.getInstalledApplications(0).filter { ai -> ai.packageName != c.packageName && ai.packageName !in NEVER_HIDE &&
        (ai.packageName in ALWAYS_GAMES || (Build.VERSION.SDK_INT >= 26 && ai.category == ApplicationInfo.CATEGORY_GAME)) }.map { it.packageName }
    // the games hidden by Game Hub and the ones shown again by hand (unhidden from Select games) stay out of the drawer too: a game shown again is visible to the phone, not to our drawer
    val shownAgain = prefs(c).getStringSet("userShown", emptySet()).orEmpty()
    (sys + customSet(c) + hiddenSet(c) + shownAgain).filter { it !in NEVER_HIDE }.toSet()
}.getOrDefault(emptySet())

/** The cover a person picked for a game (at most 3 MB). */
private const val COVER_MAX = 3L * 1024 * 1024
internal fun playCoverFile(c: Context, pkg: String) = java.io.File(com.umutk.pulse.BigFiles.dir(c, "gamehub"), "play_" + pkg.replace('.', '_') + ".jpg")
internal fun favSet(c: Context): Set<String> = prefs(c).getStringSet("favs", emptySet()) ?: emptySet()
internal fun toggleFav(c: Context, pkg: String) {
    prefs(c).edit().putStringSet("favs", if (pkg in favSet(c)) favSet(c) - pkg else favSet(c) + pkg).apply()
    GameHubState.favVersion.intValue++
}

/**
 * The store picture of a game from its Google Play page (its wide feature graphic when the page shows one), kept as the game's cover until the person picks their own.
 * Tried once every two weeks per game; a page that cannot be read (no network, no listing) just leaves the cover as it was.
 */
internal fun fetchPlayCover(c: Context, pkg: String): Boolean {
    val now = System.currentTimeMillis()
    if (now - prefs(c).getLong("pt_$pkg", 0L) < 14 * 86_400_000L) return false
    prefs(c).edit().putLong("pt_$pkg", now).apply()
    return runCatching {
        val html = (java.net.URL("https://play.google.com/store/apps/details?id=$pkg&hl=en&gl=US").openConnection() as java.net.HttpURLConnection).run {
            connectTimeout = 8000; readTimeout = 8000; setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124 Mobile Safari/537.36")
            try { if (responseCode != 200) return@runCatching false; inputStream.bufferedReader().use { it.readText() } } finally { disconnect() }
        }
        val img = Regex("https://play-lh\\.googleusercontent\\.com/([A-Za-z0-9_\\-]+)=w(\\d+)-h(\\d+)").findAll(html).firstOrNull { it.groupValues[2].toInt() >= it.groupValues[3].toInt() * 3 / 2 && it.groupValues[2].toInt() >= 400 }
            ?: return@runCatching false
        val url = "https://play-lh.googleusercontent.com/" + img.groupValues[1] + "=w1024"
        val bytes = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).run {
            connectTimeout = 8000; readTimeout = 12000
            try { if (responseCode != 200) return@runCatching false; inputStream.use { it.readBytes() } } finally { disconnect() }
        }
        if (bytes.size < 4000 || bytes.size > COVER_MAX) return@runCatching false
        playCoverFile(c, pkg).parentFile?.mkdirs(); playCoverFile(c, pkg).writeBytes(bytes)
        true
    }.getOrDefault(false)
}

internal fun coverFile(c: Context, pkg: String) = java.io.File(com.umutk.pulse.BigFiles.dir(c, "gamehub"), "cover_" + pkg.replace('.', '_') + ".jpg")

/** Removes every downloaded or chosen cover source so a later cover search really starts from empty. */
internal fun removeGameCover(c: Context, pkg: String) {
    coverFile(c, pkg).delete()
    playCoverFile(c, pkg).delete()
    steamCoverFile(c, pkg).delete()
    steamHeroFile(c, pkg).delete()
    steamLogoFile(c, pkg).delete()
    (0 until 4).forEach { steamShotFile(c, pkg, it).delete() }
    prefs(c).edit().remove("rating_$pkg").remove("artTry_$pkg").remove("steamId_$pkg").apply()
    GameArt.version.intValue++
}

/** The icon file of a hidden game (kept, because a hidden app has no icon for the system any more). */
private fun iconFile(c: Context, pkg: String): java.io.File {
    // the icons of other apps are not Pulse's own data: they live in the folder that is private and left out of every backup (noBackupFilesDir)
    val n = "gamehub/icon_" + pkg.replace('.', '_') + ".png"
    val f = java.io.File(c.noBackupFilesDir, n)
    val old = java.io.File(c.filesDir, n)
    // an icon kept by an older version moves over once
    if (!f.exists() && old.exists()) runCatching { f.parentFile?.mkdirs(); old.copyTo(f, overwrite = true); old.delete() }
    return f
}

/** Hides or shows a game in every launcher through the root or Shizuku shell (pm hide / pm unhide). */
internal fun setGameHidden(c: Context, pkg: String, hide: Boolean, quiet: Boolean = false): Boolean {
    if (hide && pkg in NEVER_HIDE) { if (!quiet) toast(c, tr("This app is not hidden", "Bu uygulama gizlenmez")); return false }
    // the name and the icon are kept while the game is still visible to the system: afterwards it cannot be found by the system
    if (hide) runCatching {
        val pm = c.packageManager
        val label = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        prefs(c).edit().putString("name_$pkg", label).apply()
        val bmp = pm.getApplicationIcon(pkg).toBitmap(128, 128)
        iconFile(c, pkg).parentFile?.mkdirs()
        iconFile(c, pkg).outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }
    val out = Privilege.run(if (hide) "pm hide $pkg" else "pm unhide $pkg")
    // success: the shell ran and printed no error (the wording of pm differs between Android versions)
    val ok = out.code >= 0 && !Regex("(?i)error|exception|failure|unknown|denied").containsMatchIn(out.text)
    if (ok) saveHidden(c, if (hide) hiddenSet(c) + pkg else hiddenSet(c) - pkg)
    else if (!quiet) toast(c, tr("Not changed: ", "Değişmedi: ") + (out.text.ifBlank { tr("no answer from root or Shizuku", "root ya da Shizuku yanıt vermedi") }).take(140))
    return ok
}

/** A shortcut of the game for the home screen: a tap starts it through [GameLaunch], which shows a hidden game for its start. */
internal fun pinGame(c: Context, pkg: String): Boolean {
    val live = MegaGames.isMega(pkg) || HtmlGames.isHtml(pkg)
    val name = (if (MegaGames.isMega(pkg)) MegaGames.LIST.firstOrNull { MegaGames.PREFIX + it.id == pkg }?.name else if (HtmlGames.isHtml(pkg)) HtmlGames.get(c, pkg)?.name else null)
        ?: prefs(c).getString("name_$pkg", null) ?: runCatching { c.packageManager.let { it.getApplicationLabel(it.getApplicationInfo(pkg, 0)).toString() } }.getOrDefault(pkg)
    // a game of our own has an icon of its own (assets/gameicons, drawn by docs/site/icons.js); it fills the shape the launcher cuts
    val own = if (!live) null else runCatching { c.assets.open("gameicons/${pkg.substringAfter(':')}.webp").use { android.graphics.BitmapFactory.decodeStream(it) } }.getOrNull()?.let { i ->
        android.graphics.Bitmap.createBitmap(216, 216, android.graphics.Bitmap.Config.ARGB_8888).also { o ->
            // the middle two thirds of an adaptive icon are always seen: the drawing goes on 172 of 216, its own edge colours go on under it
            val cv = android.graphics.Canvas(o); val pt = android.graphics.Paint(3)
            cv.drawBitmap(i, android.graphics.Rect(0, 0, 6, i.height), android.graphics.Rect(0, 22, 24, 194), pt); cv.drawBitmap(i, android.graphics.Rect(i.width - 6, 0, i.width, i.height), android.graphics.Rect(192, 22, 216, 194), pt)
            cv.drawBitmap(i, null, android.graphics.Rect(22, 22, 194, 194), pt)
            cv.drawBitmap(o, android.graphics.Rect(0, 23, 216, 25), android.graphics.Rect(0, 0, 216, 23), pt); cv.drawBitmap(o, android.graphics.Rect(0, 191, 216, 193), android.graphics.Rect(0, 193, 216, 216), pt)
        }
    }
    // a built-in or web game: its cover, cut to a rounded square, is the icon
    val cover = if (!live || own != null) null else runCatching {
        val art = if (MegaGames.isMega(pkg)) MegaGames.cover(c, pkg.removePrefix(MegaGames.PREFIX))
            else HtmlGames.coverFile(c, HtmlGames.idOf(pkg)).takeIf { it.isFile }?.let { android.graphics.BitmapFactory.decodeFile(it.absolutePath) }
        art?.let { a ->
            val side = minOf(a.width, a.height); val sq = android.graphics.Bitmap.createBitmap(a, (a.width - side) / 2, (a.height - side) / 2, side, side)
            android.graphics.Bitmap.createScaledBitmap(sq, 192, 192, true)
        }
    }.getOrNull()
    val bmp = cover ?: runCatching { android.graphics.BitmapFactory.decodeFile(iconFile(c, pkg).path) }.getOrNull()
        ?: runCatching { c.packageManager.getApplicationIcon(pkg).toBitmap(128, 128) }.getOrNull()
    val info = androidx.core.content.pm.ShortcutInfoCompat.Builder(c, "game_$pkg").setShortLabel(name)
        .setIntent(android.content.Intent(c, GameLaunch::class.java).setAction(android.content.Intent.ACTION_VIEW).putExtra("pkg", pkg))
        .also { b -> if (own != null) b.setIcon(androidx.core.graphics.drawable.IconCompat.createWithAdaptiveBitmap(own)) else bmp?.let { b.setIcon(androidx.core.graphics.drawable.IconCompat.createWithBitmap(it)) } }.build()
    val ok = androidx.core.content.pm.ShortcutManagerCompat.isRequestPinShortcutSupported(c) && androidx.core.content.pm.ShortcutManagerCompat.requestPinShortcut(c, info, null)
    if (!ok) toast(c, tr("This launcher cannot pin shortcuts", "Bu başlatıcı kısayol sabitleyemiyor"))
    return ok
}

/** Frees the memory the background apps hold (the cleanup of a game boost). */
private fun freeMemory(c: Context) {
    val out = Privilege.run("am kill-all")
    toast(c, if (out.code >= 0) tr("Background apps closed", "Arka plan uygulamaları kapatıldı") else tr("Needs root or Shizuku", "Root ya da Shizuku gerekir"))
}

/** Opens the game itself (its launch activity). */
/** A short notification when a game starts from Game Hub: its name and icon, gone after a few seconds (a quiet one: no sound, no pop-up). */
private fun launchNote(c: Context, pkg: String) {
    // no "Started from Game Hub" notification any more (it came back on every start); the old one that is still showing is removed
    runCatching { c.getSystemService(android.app.NotificationManager::class.java).cancel(4120) }
    if (true) return
    if (android.os.Build.VERSION.SDK_INT >= 33 && androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return
    val nm = c.getSystemService(android.app.NotificationManager::class.java)
    if (android.os.Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel("pulse_gamehub", "Game Hub", android.app.NotificationManager.IMPORTANCE_LOW).apply { setSound(null, null); enableVibration(false) })
    val pm = c.packageManager
    val name = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
    val icon = runCatching { pm.getApplicationIcon(pkg).toBitmap(96, 96) }.getOrNull()
    nm.notify(4120, androidx.core.app.NotificationCompat.Builder(c, "pulse_gamehub").setSmallIcon(com.umutk.pulse.R.drawable.ic_notif_music).setLargeIcon(icon)
        .setContentTitle(name).setContentText(tr("Started from Game Hub", "Game Hub'dan başlatıldı")).setAutoCancel(true).setTimeoutAfter(8000)
        .setPriority(androidx.core.app.NotificationCompat.PRIORITY_LOW).build())
}

/** The game started last: the shelves open on it. */
internal fun lastGame(c: Context): String? = prefs(c).getString("lastGame", null)

/** The game started last on one rack: the web games (Mega and HTML) or the games on the phone. */
internal fun lastGame(c: Context, web: Boolean): String? = prefs(c).getString(if (web) "lastWebGame" else "lastAppGame", null)

/** The games opened last, the newest first. */
internal fun recentGames(c: Context): List<String> = prefs(c).getString("recentGames", null)?.split('\n')?.filter { it.isNotEmpty() } ?: listOfNotNull(prefs(c).getString("lastGame", null))

internal fun isWebGame(pkg: String) = MegaGames.isMega(pkg) || HtmlGames.isHtml(pkg)

internal fun openGame(c: Context, pkg: String) {
    prefs(c).edit().putString("recentGames", (listOf(pkg) + recentGames(c).filter { it != pkg }).take(12).joinToString("\n")).putString("lastGame", pkg).putString(if (isWebGame(pkg)) "lastWebGame" else "lastAppGame", pkg).apply()
    if (MegaGames.isMega(pkg)) { MegaGames.open(c, pkg); return }
    if (HtmlGames.isHtml(pkg)) { HtmlGames.open(c, pkg); return }
    runCatching { prepareGame(c, pkg) }
    val pm = c.packageManager
    // the launch activity; when the system gives none, the launcher activity of the package; else the root or Shizuku shell starts it
    val launcher = android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER).setPackage(pkg)
    val activity = pm.queryIntentActivities(launcher, 0).firstOrNull()?.activityInfo?.name
    val intent = pm.getLaunchIntentForPackage(pkg)
        ?: activity?.let { android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER).setClassName(pkg, it) }
    val started = intent != null && runCatching {
        c.startActivity(android.content.Intent(intent).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)
    if (started) { runCatching { launchNote(c, pkg) }; return }
    val out = Privilege.run("monkey -p $pkg -c android.intent.category.LAUNCHER 1")
    val ok = out.code >= 0 && !Regex("(?i)aborted|error|no activities|exception").containsMatchIn(out.text)
    if (ok) return
    // a hidden game: shown for the start only (pm unhide), and hidden again when Game Hub comes back to the screen
    if (pkg in hiddenSet(c)) {
        Privilege.run("pm unhide $pkg")
        val again = pm.getLaunchIntentForPackage(pkg)
        if (again != null && runCatching { c.startActivity(android.content.Intent(again).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) {
            val pending = prefs(c).getStringSet("pendingHide", emptySet()) ?: emptySet()
            prefs(c).edit().putStringSet("pendingHide", pending + pkg).apply()
            GameRehideService.start(c)
            return
        }
        Privilege.run("pm hide $pkg")
    }
    toast(c, tr("This app cannot be opened from here", "Bu uygulama buradan açılamıyor") + if (out.text.isBlank()) "" else ": " + out.text.take(100))
}

/**
 * Hides a game again once it has closed, without Game Hub having to come back to the screen. A hidden app is stopped by `pm hide`, so it cannot be hidden while it
 * runs: this service looks every few seconds whether the game's process is still there and hides it the moment it is gone. A game that never showed up within
 * 40 seconds (it did not start) is hidden at once; the wait ends after 12 hours.
 */
class GameRehideService : android.app.Service() {
    companion object {
        @Volatile private var running = false
        fun start(c: Context) {
            val i = android.content.Intent(c, GameRehideService::class.java)
            runCatching { if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i) }
        }
    }

    override fun onBind(i: android.content.Intent?): android.os.IBinder? = null

    override fun onStartCommand(i: android.content.Intent?, f: Int, id: Int): Int {
        val nm = getSystemService(android.app.NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel("game_rehide", "Game Hub", android.app.NotificationManager.IMPORTANCE_MIN))
        val n = androidx.core.app.NotificationCompat.Builder(this, "game_rehide").setSmallIcon(android.R.drawable.stat_notify_sync).setContentTitle("Game Hub").setContentText(tr("A game is open; its settings go back when it closes", "Bir oyun açık; kapanınca ayarlar eski hâline döner")).setOngoing(true).setSilent(true).build()
        runCatching { if (Build.VERSION.SDK_INT >= 34) startForeground(21, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(21, n) }
        if (running) return START_NOT_STICKY
        running = true
        val ctx = applicationContext
        Thread {
            try {
                if (Privilege.mode == Privilege.Mode.None) runCatching { Privilege.detect() }
                val seen = HashSet<String>()
                val t0 = System.currentTimeMillis()
                while (System.currentTimeMillis() - t0 < 12 * 3600_000L) {
                    val hide = prefs(ctx).getStringSet("pendingHide", emptySet()) ?: emptySet()
                    val prof = prefs(ctx).getStringSet("profileOn", emptySet()) ?: emptySet()
                    if (hide.isEmpty() && prof.isEmpty()) break
                    for (pkg in hide + prof) {
                        val up = Privilege.run("pidof $pkg").text.trim().let { it.isNotEmpty() && it.first().isDigit() }
                        if (up) seen += pkg
                        // the game has closed (or never started within 40 seconds): its settings go back and it is hidden again
                        if (up || !(pkg in seen || System.currentTimeMillis() - t0 > 40_000L)) continue
                        if (pkg in prof) revertProfile(ctx, pkg)
                        if (pkg in hide && setGameHidden(ctx, pkg, true, quiet = true)) prefs(ctx).edit().putStringSet("pendingHide", (prefs(ctx).getStringSet("pendingHide", emptySet()) ?: emptySet()) - pkg).apply()
                    }
                    Thread.sleep(4000)
                }
            } finally { running = false; stopSelf() }
        }.start()
        return START_NOT_STICKY
    }
}

/** Hides again the hidden games that were shown for their start; the ones that still cannot be hidden stay in the list. */
private fun rehideLaunched(c: Context) {
    val pending = prefs(c).getStringSet("pendingHide", emptySet()) ?: emptySet()
    if (pending.isEmpty()) return
    val left = pending.filter { pkg -> !setGameHidden(c, pkg, true, quiet = true) }.toSet()
    prefs(c).edit().putStringSet("pendingHide", left).apply()
}

internal fun toast(c: Context, s: String) = Toast.makeText(c, s, Toast.LENGTH_SHORT).show()

/** Decoded pictures of the games, kept in memory: each picture is decoded once, at the size it is drawn (no decode on every scroll or return). */
internal object GameArt {
    /** Raised when a cover has arrived from the store, so the pictures on the screen are read again. */
    val version = androidx.compose.runtime.mutableIntStateOf(0)

    private val cache = android.util.LruCache<String, ImageBitmap>(120)

    private fun cached(key: String, make: () -> ImageBitmap?): ImageBitmap? {
        synchronized(cache) { cache.get(key)?.let { return it } }
        val made = runCatching { make() }.getOrNull() ?: return null
        synchronized(cache) { cache.put(key, made) }
        return made
    }

    private fun decodeFile(path: String, px: Int): ImageBitmap? {
        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(path, o)
        val opts = android.graphics.BitmapFactory.Options().apply {
            inSampleSize = Integer.highestOneBit((maxOf(o.outWidth, o.outHeight) / px).coerceAtLeast(1))
        }
        return android.graphics.BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
    }

    /** The picture the person chose (at most 3 MB), decoded at [px] wide. */
    fun cover(c: Context, pkg: String, px: Int): ImageBitmap? {
        val f = coverFile(c, pkg).takeIf { it.isFile } ?: steamCoverFile(c, pkg).takeIf { it.isFile } ?: playCoverFile(c, pkg).takeIf { it.isFile } ?: return null
        return cached("c/$pkg/${f.path.takeLast(14)}/${f.lastModified()}/$px") { decodeFile(f.path, px) }
    }

    /** The drawn box of a game that is a web page or built in. */
    fun webCover(c: Context, pkg: String): ImageBitmap? = CdArt.cache[pkg] ?: runCatching { (if (MegaGames.isMega(pkg)) MegaGames.cover(c, pkg.removePrefix(MegaGames.PREFIX))
        else HtmlGames.coverFile(c, HtmlGames.idOf(pkg)).takeIf { it.isFile }?.let { android.graphics.BitmapFactory.decodeFile(it.absolutePath) })?.asImageBitmap() }.getOrNull()?.also { CdArt.cache[pkg] = it }

    /** The game's own banner from its APK (the art its developer made for the store), when the APK has one. */
    fun banner(c: Context, pkg: String, px: Int): ImageBitmap? = cached("b/$pkg/$px") {
        val pm = c.packageManager
        val d = pm.getApplicationInfo(pkg, 0).loadBanner(pm) ?: return@cached null
        val w = px
        val h = (px * (d.intrinsicHeight.coerceAtLeast(1).toFloat() / d.intrinsicWidth.coerceAtLeast(1))).toInt().coerceAtLeast(1)
        d.toBitmap(w, h).asImageBitmap()
    }

    /** The game's icon from its APK (or the one kept when it was hidden). */
    fun icon(c: Context, pkg: String, px: Int): ImageBitmap? = cached("i/$pkg/$px") {
        val f = iconFile(c, pkg)
        if (f.isFile) decodeFile(f.path, px)
        else c.packageManager.getApplicationIcon(pkg).toBitmap(px, px).asImageBitmap()
    }
}

/** The game's icon, drawn small; an empty square when the system gives none. */
@Composable
private fun GameIcon(pkg: String, pal: Pal) {
    val ctx = LocalContext.current
    val img by produceState<ImageBitmap?>(null, pkg) {
        value = withContext(Dispatchers.IO) { GameArt.icon(ctx, pkg, 96) }
    }
    Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(pal.card), contentAlignment = Alignment.Center) {
        img?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}

/** The usage record of each app over the last [days] days: total time in the foreground and the last time it was used. */
internal fun usageOf(c: Context, days: Int): Map<String, android.app.usage.UsageStats> {
    if (Build.VERSION.SDK_INT < 22) return emptyMap()
    val usm = c.getSystemService(Context.USAGE_STATS_SERVICE) as? android.app.usage.UsageStatsManager ?: return emptyMap()
    val end = System.currentTimeMillis()
    return runCatching { usm.queryAndAggregateUsageStats(end - days * 86_400_000L, end) }.getOrDefault(emptyMap())
}

/** Time in the foreground of each game over the last [days] days (Android usage statistics; needs the usage access, granted by root or Shizuku). */
internal fun playTimes(c: Context, days: Int): Map<String, Long> {
    if (Build.VERSION.SDK_INT < 22) return emptyMap()
    val usm = c.getSystemService(Context.USAGE_STATS_SERVICE) as? android.app.usage.UsageStatsManager ?: return emptyMap()
    val end = System.currentTimeMillis()
    val begin = end - days * 86_400_000L
    return runCatching { usm.queryAndAggregateUsageStats(begin, end).mapValues { it.value.totalTimeInForeground } }.getOrDefault(emptyMap())
}

/** Asks the usage access for Pulse through the root or Shizuku shell, so the play time can be read. */
internal fun grantUsageAccess(c: Context) {
    Privilege.run("appops set ${c.packageName} GET_USAGE_STATS allow")
}

internal fun hm(ms: Long): String {
    val m = ms / 60_000
    return if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m"
}


/** A Fluent glyph for the Game Hub's own pages: the same vector paths the rest of Pulse uses (Windows 11 looks). */
@Composable
internal fun FluentIcon(key: String, tint: Color, size: androidx.compose.ui.unit.Dp) {
    val paths = remember(key) { ((FluentPaths.map[key] ?: FluentPaths.map["info"]!!)).map { PathParser().parsePathString(it).toPath() } }
    Canvas(Modifier.size(size)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) { paths.forEach { drawPath(it, tint) } }
    }
}

/**
 * A game's cover, filling its card: the picture the person picked, else the APK's own banner (the art of its store page), else its icon on the card.
 * "APK only" in the settings skips the picked picture.
 */
@Composable
internal fun GameCover(pkg: String, pal: Pal, wide: Boolean = true, title: String? = null) {
    val ctx = LocalContext.current
    val apkOnly = prefs(ctx).getInt("iconMode", 0) == 1
    val px = if (wide) 960 else 600
    val ver = GameArt.version.intValue
    val art by produceState<ImageBitmap?>(null, pkg, apkOnly, wide, ver) {
        value = withContext(Dispatchers.IO) { if (isWebGame(pkg)) GameArt.webCover(ctx, pkg) else (if (apkOnly) null else GameArt.cover(ctx, pkg, px)) ?: GameArt.banner(ctx, pkg, px) }
    }
    val icon by produceState<ImageBitmap?>(null, pkg) {
        value = if (isWebGame(pkg)) null else withContext(Dispatchers.IO) { GameArt.icon(ctx, pkg, 256) }
    }
    val bg = if (pal.flat) Modifier.background(pal.card) else Modifier.background(Brush.verticalGradient(listOf(pal.card, pal.bg)))
    Box(Modifier.fillMaxSize().then(bg), contentAlignment = Alignment.Center) {
        val a = art
        val ic = icon
        // the tile's ambient glow: its icon, blurred and under a black veil, so the colours show but the icon is not read (the crisp icon is on top)
        if (!wide && ic != null) {
            com.umutk.pulse.features.SoftArt(ic, 48.dp, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .5f)))
        }
        // a wide banner (a landscape store picture) is shown whole on a tile, so its logo is not cut off; covers still fill the card
        val wideArt = a != null && !wide && a.width > a.height * 1.2f
        if (a != null) Image(a, null, Modifier.fillMaxSize(), contentScale = if (wideArt) ContentScale.Fit else ContentScale.Crop)
        else ic?.let { Image(it, null, Modifier.fillMaxSize(0.6f), contentScale = ContentScale.Fit) }
        // no cover picture: the name stands on the bottom, like the printed title of a case
        if (a == null && title != null) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .75f)))).padding(horizontal = 8.dp, vertical = 10.dp)) {
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** One game as a store card: a tall cover (2:3, like a Steam library), the name under it, a small info line and a mark when it is hidden. */
@Composable
private fun GameTile(g: GameRow, pal: Pal, hidden: Boolean, info: String?, onClick: () -> Unit) {
    Column(Modifier.padding(6.dp).clickable(onClick = onClick), horizontalAlignment = Alignment.Start) {
        Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(pal.radius))) { GameCover(g.pkg, pal, wide = false) }
        // the info line always takes its place, so a tile keeps its height when the sort changes
        Box(Modifier.padding(top = 4.dp).heightIn(min = 20.dp)) { if (info != null) Text(info, color = pal.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
        Text(g.name, color = pal.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, lineHeight = 17.sp)
        if (hidden) Text(tr("hidden", "gizli"), color = pal.text.copy(alpha = .8f), fontSize = 12.sp)
    }
}

/** One game as a wide card: the cover across, the name and the info over its bottom edge, a star for a favourite. */
@Composable
private fun GameBanner(g: GameRow, pal: Pal, hidden: Boolean, fav: Boolean, info: String?, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(pal.radius)).clickable(onClick = onClick)) {
        GameCover(g.pkg, pal)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .78f)))))
        Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
            Text(g.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            val sub = listOfNotNull(info, if (hidden) tr("hidden", "gizli") else null).joinToString("  ·  ")
            if (sub.isNotEmpty()) Text(sub, color = Color.White.copy(alpha = .8f), fontSize = 12.sp)
        }
        if (fav) Text("★", color = Color(0xFFFFD54F), fontSize = 20.sp, modifier = Modifier.align(Alignment.TopEnd).padding(10.dp))
    }
}

/** The small info under a banner for the chosen sort: the play time of the week, or the size of the app. */
private fun infoOf(g: GameRow, sort: Int, usage: Map<String, android.app.usage.UsageStats>, sizes: Map<String, Long>): String? = when (sort) {
    1 -> usage[g.pkg]?.totalTimeInForeground?.takeIf { it > 0 }?.let { hm(it) }
    2 -> sizes[g.pkg]?.takeIf { it > 0 }?.let { if (it >= 1_073_741_824L) "%.2f GB".format(it / 1_073_741_824.0) else "%.1f MB".format(it / 1_048_576.0) }
    else -> null
}

/** A row with a label, its value and a chevron, which opens a dialog. */
@Composable
private fun ValueRow(pal: Pal, label: String, value: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(pal.radius)).clickable(onClick = onClick).padding(vertical = 12.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = pal.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(value, color = pal.sub, fontSize = 14.sp)
        Spacer(Modifier.width(6.dp))
        FluentIcon("right", pal.sub, 14.dp)
    }
}

/** A small picture of a look: its desktop, a title bar in its accent, a window with a card and a sample of text. */
@Composable
private fun ThemePreview(tp: Pal) {
    Column(Modifier.size(112.dp, 66.dp).clip(RoundedCornerShape(tp.radius / 2)).background(tp.bg).padding(6.dp)) {
        Box(Modifier.fillMaxWidth().height(14.dp).background(tp.accent))
        Spacer(Modifier.height(4.dp))
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(tp.radius / 2)).background(tp.card).padding(6.dp)) {
            Box(Modifier.size(16.dp).clip(RoundedCornerShape(tp.radius / 2)).background(tp.accent))
            Spacer(Modifier.height(4.dp))
            Text("Aa", color = tp.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** The look chooser: each look as a row with its preview; the chosen one is marked. */
@Composable
private fun ThemeDialog(current: String, ctx: Context, onPick: (String) -> Unit, onClose: () -> Unit) {
    val p = palOf(current, ctx)
    Dialog(onDismissRequest = onClose) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.card).padding(16.dp).verticalScroll(rememberScrollState())) {
            Text(tr("Look", "Görünüm"), color = p.text, fontSize = 18.sp, modifier = Modifier.padding(bottom = 6.dp))
            THEMES.forEach { k ->
                val tp = palOf(k, ctx)
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(12.dp)).background(p.bg).clickable { onPick(k) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    ThemePreview(tp)
                    Spacer(Modifier.width(12.dp))
                    Text(themeName(k), color = p.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    if (k == current) FluentIcon("check", p.accent, 18.dp)
                }
            }
        }
    }
}

/** A game's page, like a store page: the banner with the cover, the name, a big Play button, the play time and the last played day, and the settings of the game. */
@Composable
internal fun GamePanel(g: GameRow, pal: Pal, can: Boolean, total: Long, lastUsed: Long, compact: Boolean = false, onHidden: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    var coverTick by remember(g.pkg) { mutableStateOf(0) }
    var askAd by remember(g.pkg) { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.GetContent()) { uri ->
        if (uri != null) {
            val size = runCatching { ctx.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L }.getOrDefault(-1L)
            if (size > COVER_MAX) toast(ctx, tr("The picture is bigger than 3 MB", "Resim 3 MB'tan büyük"))
            else runCatching {
                val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching
                if (bytes.size > COVER_MAX) toast(ctx, tr("The picture is bigger than 3 MB", "Resim 3 MB'tan büyük"))
                else { coverFile(ctx, g.pkg).parentFile?.mkdirs(); coverFile(ctx, g.pkg).writeBytes(bytes); coverTick++ }
            }
        }
    }
    if (askAd) com.umutk.pulse.ads.RewardAdDialog(
        title = tr("Change the cover", "Kapağı değiştir"),
        text = tr("Watch a short ad to change the cover. It is given only when the ad is watched to the end.", "Kapağı değiştirmek için kısa bir reklam izle. Reklam sonuna kadar izlenirse verilir."),
        watch = tr("Watch", "İzle"), cancel = tr("Cancel", "İptal"),
        onWatch = {
            askAd = false
            val act = ctx as? android.app.Activity
            if (act == null) toast(ctx, tr("No ad now, try again", "Şu an reklam yok, tekrar dene"))
            else com.umutk.pulse.ads.PulseAds.showRewarded(act,
                onReward = { pick.launch("image/*") },
                onFail = { toast(ctx, tr("No ad now, try again", "Şu an reklam yok, tekrar dene")) })
        },
        onCancel = { askAd = false },
    )
    // the page's ground is the game's own cover, blurred and laid under the page (the flat colour when there is no cover)
    val blurCtx = LocalContext.current
    val blurred by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, g.pkg, coverTick) {
        value = withContext(Dispatchers.IO) {
            GameArt.cover(blurCtx, g.pkg, 240)?.let { img -> BlurBackdrop.blur(img.asAndroidBitmap(), 14f, pal.bg.toArgb()).asImageBitmap() }
        }
    }
    Box(Modifier.fillMaxWidth()) {
    if (!compact) blurred?.let { Image(it, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop) }
    if (!compact && blurred != null) Box(Modifier.matchParentSize().background(pal.bg.copy(alpha = .72f)))
    Column(Modifier.fillMaxWidth()) {
        // the banner: the cover across the top, the icon and the name over its bottom edge
        if (!compact) key(coverTick) {
            Box(Modifier.fillMaxWidth().height(230.dp).background(pal.bg)) {
                GameCover(g.pkg, pal)
                if (!pal.flat) Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, pal.bg))))
            }
        }
        if (!compact) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).offset(y = (-30).dp), verticalAlignment = Alignment.Bottom) {
            Box(Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(pal.card), contentAlignment = Alignment.Center) { GameIcon(g.pkg, pal) }
            Spacer(Modifier.width(12.dp))
            Text(g.name, color = pal.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, modifier = Modifier.padding(bottom = 6.dp))
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = if (compact) 0.dp else 16.dp).offset(y = if (compact) 0.dp else (-18).dp)) {
            if (!can) Text(tr("Root or Shizuku is not connected: the hide and background switches are off. Press Check again in Settings.", "Root ya da Shizuku bağlı değil: gizleme ve arka plan anahtarları kapalı. Ayarlar'da Yeniden kontrol et'e bas."), color = pal.sub, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
            // the big Play button, and a shortcut of the game for the home screen (a hidden game starts from it too)
            if (!compact) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(pal.accent).clickable { openGame(ctx, g.pkg) }.padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FluentIcon("play", pal.bg, 22.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Play", "Oyna"), color = pal.bg, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Box(Modifier.size(50.dp).clip(RoundedCornerShape(12.dp)).background(pal.card).clickable { pinGame(ctx, g.pkg) }, contentAlignment = Alignment.Center) { FluentIcon("add", pal.text, 22.dp) }
            }
            if (!compact) Spacer(Modifier.height(16.dp))
            // the facts: total time, last played
            if (!compact) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(pal, Modifier.weight(1f), tr("Total played", "Toplam oynama"), if (total > 0) hm(total) else "-")
                StatCard(pal, Modifier.weight(1f), tr("Last played", "Son oynama"), if (lastUsed > 0) java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(lastUsed)) else "-")
            }
            val favNow = GameHubState.favVersion.intValue.let { g.pkg in favSet(ctx) }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(pal, if (favNow) "★ " + tr("Favourite", "Favori") else "☆ " + tr("Favourite", "Favori")) { toggleFav(ctx, g.pkg) }
            }
            GamePerformance(pal, g.pkg, can)
            GameProfile(pal, g.pkg, can)
            SectionTitle(pal, tr("Cover", "Kapak"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(pal, tr("Change cover", "Kapağı değiştir")) { if (com.umutk.pulse.ads.PulseAds.ENABLED) askAd = true else pick.launch("image/*") }
                Chip(pal, tr("Remove cover", "Kapağı kaldır")) { removeGameCover(ctx, g.pkg); coverTick++ }
            }
            // the game does not report achievements: these are Pulse's own marks, counted from the time played
            GameMilestones(pal, g.pkg, total)
            GameHistory(pal, g.pkg)
            SectionTitle(pal, tr("Community", "Topluluk"))
            Text(tr("No community for an Android app here.", "Bir Android uygulaması için burada topluluk yok."), color = pal.sub, fontSize = 13.sp)
            Spacer(Modifier.height(24.dp))
        }
    }
    }
}

/** A row with a label and a switch. */
@Composable
internal fun SettingRow(pal: Pal, label: String, on: Boolean, enabled: Boolean, icon: String? = null, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { com.umutk.pulse.PIcon(icon, pal.sub, 20.dp); Spacer(Modifier.width(14.dp)) }
        Text(label, color = pal.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        PSwitch(on, onChange, enabled = enabled)
    }
}

/** A small pill button. */
@Composable
private fun Chip(pal: Pal, label: String, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(20.dp)).background(pal.card).border(1.dp, pal.sub.copy(alpha = .35f), RoundedCornerShape(20.dp)).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp)) {
        Text(label, color = pal.text, fontSize = 13.sp)
    }
}

/** The apps that open, and the hidden ones: a switch on an app hides it at once (it leaves every launcher and moves to the hidden list at the top), a switch on a hidden app shows it again. One scrolling list, so the hidden list never runs off the dialog. */
@Composable
private fun AddGamesDialog(pal0: Pal, onClose: () -> Unit, onChanged: () -> Unit) {
    // the menu is AMOLED black with light text, whatever the look of the shelf
    val pal = remember(pal0) { Pal(Color.Black, Color(0xFF0E0E0E), Color.White, Color(0xFFA8A8A8), pal0.accent, pal0.radius, true) }
    val ctx = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    var hiddenPkgs by remember { mutableStateOf(hiddenSet(ctx)) }
    val apps by produceState<List<GameRow>>(emptyList(), tick) {
        value = withContext(Dispatchers.IO) {
            val pm = ctx.packageManager
            runCatching {
                pm.getInstalledApplications(0)
                    .filter { it.packageName != ctx.packageName && pm.getLaunchIntentForPackage(it.packageName) != null }
                    .map { GameRow(it.packageName, pm.getApplicationLabel(it).toString()) }
                    .sortedBy { it.name.lowercase() }
            }.getOrDefault(emptyList())
        }
    }
    var query by remember { mutableStateOf("") }
    var hiddenOpen by remember { mutableStateOf(true) }
    // apps hidden outside Pulse (pm hide from a shell, by another tool): the system still lists them with the "uninstalled" flag; they show here too, so they can be seen without root
    val outsideHidden by produceState<List<GameRow>>(emptyList(), tick) {
        value = withContext(Dispatchers.IO) {
            val pm = ctx.packageManager
            runCatching {
                @Suppress("DEPRECATION")
                pm.getInstalledApplications(android.content.pm.PackageManager.MATCH_UNINSTALLED_PACKAGES)
                    .filter { ai -> ai.packageName != ctx.packageName && ai.packageName !in NEVER_HIDE && (ai.flags and 0x00800000) != 0 && ai.packageName !in hiddenSet(ctx) && !visibleTo(ctx, ai.packageName) }
                    .map { ai -> GameRow(ai.packageName, runCatching { pm.getApplicationLabel(ai).toString() }.getOrDefault(ai.packageName)) }
            }.getOrDefault(emptyList())
        }
    }
    val hiddenList = (hiddenPkgs.filter { it !in NEVER_HIDE }.map { GameRow(it, prefs(ctx).getString("name_$it", null) ?: it) } + outsideHidden).distinctBy { it.pkg }.sortedBy { it.name.lowercase() }
    val q = query.trim()
    val visible = apps.filter { it.pkg !in hiddenPkgs && (it.name.contains(q, true) || it.pkg.contains(q, true)) }
    val hiddenShown = hiddenList.filter { q.isEmpty() || it.name.contains(q, true) || it.pkg.contains(q, true) }
    fun changed() { hiddenPkgs = hiddenSet(ctx); tick++; onChanged() }
    Dialog(onDismissRequest = onClose, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        // AMOLED black with a thin line, as the + button
        LazyColumn(Modifier.fillMaxWidth().fillMaxHeight(0.85f).padding(horizontal = 12.dp).clip(RoundedCornerShape(20.dp)).background(Color.Black).border(1.dp, Color.White.copy(alpha = .3f), RoundedCornerShape(20.dp)).padding(16.dp)) {
            item { Text(tr("Add to the library", "Kütüphaneye ekle"), color = pal.text, fontSize = 18.sp) }
            // one search above both lists: it filters the hidden games too, and opens them while something is typed
            item(key = "q") { GhField(query, { query = it }, tr("Search", "Ara"), pal, Modifier.fillMaxWidth().padding(top = 10.dp)) }
            item(key = "hh") {
                val open = hiddenOpen || q.isNotEmpty()
                val turn by androidx.compose.animation.core.animateFloatAsState(if (open) 180f else 0f, label = "hc")
                Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(12.dp)).background(pal.bg).clickable { hiddenOpen = !hiddenOpen }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Hidden", "Gizli") + " (" + hiddenShown.size + ")", color = pal.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Box(Modifier.graphicsLayer { rotationZ = turn }) { FluentIcon("down", pal.sub, 16.dp) }
                }
            }
            if (hiddenOpen || q.isNotEmpty()) items(hiddenShown, key = { "h_" + it.pkg }) { h ->
                Row(Modifier.animateItem().fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    GameIcon(h.pkg, pal)
                    Spacer(Modifier.width(10.dp))
                    Text(h.name, color = pal.text, fontSize = 14.sp, maxLines = 1, modifier = Modifier.weight(1f))
                    GhSwitch(true, pal) { want -> if (!want && setGameHidden(ctx, h.pkg, false)) changed() }
                }
            }
            item(key = "sp") { Spacer(Modifier.height(8.dp)) }
            items(visible, key = { it.pkg }) { a ->
                Row(Modifier.animateItem().fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    GameIcon(a.pkg, pal)
                    Spacer(Modifier.width(10.dp))
                    Text(a.name, color = pal.text, fontSize = 14.sp, maxLines = 1, modifier = Modifier.weight(1f))
                    GhSwitch(false, pal) { want -> if (want && setGameHidden(ctx, a.pkg, true)) changed() }
                }
            }
        }
    }
}

/** A switch in the Game Hub look: on = the look's text colour, the thumb in the look's ground colour. */
@Composable
private fun GhSwitch(on: Boolean, pal: Pal, onChange: (Boolean) -> Unit) {
    androidx.compose.material3.Switch(checked = on, onCheckedChange = onChange, colors = androidx.compose.material3.SwitchDefaults.colors(
        checkedThumbColor = pal.bg, checkedTrackColor = pal.text, checkedBorderColor = pal.text,
        uncheckedThumbColor = pal.sub, uncheckedTrackColor = pal.card, uncheckedBorderColor = pal.sub))
}

/** A text field in the Game Hub look (its text, its line and its cursor follow the look). */
@Composable
private fun GhField(value: String, onChange: (String) -> Unit, label: String, pal: Pal, modifier: Modifier = Modifier) {
    androidx.compose.material3.OutlinedTextField(value, onChange, modifier, singleLine = true, label = { Text(label, color = pal.sub) },
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedTextColor = pal.text, unfocusedTextColor = pal.text,
            focusedBorderColor = pal.text, unfocusedBorderColor = pal.sub, cursorColor = pal.text, focusedContainerColor = pal.bg, unfocusedContainerColor = pal.bg))
}

private val PAGE_TITLES = listOf("Home", "Library", "Settings")

/** What Game Hub showed last time, kept while the app runs: the screen opens with it, then it is refreshed. */
private object GameHubState {
    var checked = false
    var games: List<GameRow>? = null
    var times: Map<String, Long>? = null
    var usage: Map<String, android.app.usage.UsageStats>? = null
    var sizes: Map<String, Long>? = null
    /** Raised when a favourite is switched, so the library re-sorts. */
    val favVersion = androidx.compose.runtime.mutableIntStateOf(0)
}

/**
 * Game Hub: a side menu (Home, Library with its filters, Settings), the home page with the week's play time, the library as a
 * grid of covers with a round add button, and the settings.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun GameHubHub(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawer = rememberDrawerState(DrawerValue.Closed)
    // nothing saved yet: Game Hub is used for the first time (read before anything below saves a choice)
    val firstUse = remember { prefs(ctx).all.isEmpty() }
    // the shelf is the look for everyone, once; the other looks stay in the list and are chosen again from there
    var theme by remember {
        val p = prefs(ctx)
        if (!p.getBoolean("shelfDefault", false)) p.edit().putString("theme", "shelf").putBoolean("shelfDefault", true).apply()
        // the shelf is the default view (once for everyone: the shelf look, the library as the start page, the shelf's covers rather than banners)
        if (!p.getBoolean("shelfView_v2", false)) p.edit().putString("theme", "shelf").putString("ghLook", "boxshelf").putInt("start", 1).putInt("view", 0).putBoolean("shelfView_v2", true).apply()
        mutableStateOf(p.getString("theme", "shelf") ?: "shelf")
    }
    var themeOpen by remember { mutableStateOf(false) }
    val pal = palOf(theme, ctx)
    // 0 home, 1 library, 2 settings. The start page is only what the Settings chip says: going Back from the shelf to Home used to save Home as the start, so
    // every later start stopped at the welcome page and the library had to be opened again (one reset of the old saved value)
    var page by remember {
        val p = prefs(ctx)
        if (!p.getBoolean("startFix", false)) p.edit().putInt("start", 1).putBoolean("startFix", true).apply()
        mutableStateOf(p.getInt("start", 1))
    }
    var games by remember { mutableStateOf(GameHubState.games ?: emptyList()) }
    var kind by WebRacks.chosen(games)
    var filter by remember { mutableStateOf(0) }                              // library: 0 all, 1 installed, 2 hidden
    var hidden by remember { mutableStateOf(hiddenSet(ctx)) }
    var mode by remember { mutableStateOf(Privilege.mode) }
    var profile by remember { mutableStateOf<GameRow?>(null) }
    var addOpen by remember { mutableStateOf(false) }
    // "Add a game" in the shelf's own settings: the list of the phone's apps opens from here, whatever page or layout is showing
    LaunchedEffect(ShelfAsk.add.value) { if (ShelfAsk.add.value) { ShelfAsk.add.value = false; addOpen = true } }
    // Boxshelf's screen needs the phone's WebView with WebGL; without it the Compose shelf is shown
    var caseStyle by remember { mutableStateOf(prefs(ctx).getString("caseStyle", "pc") ?: "pc") }
    // the look of the shelf: the CD rack (jewel cases on the rails of a rack, the default) or Boxshelf's 3D shelf; chosen in the settings
    // the CD shelf marks itself as "being tried" for its first seconds: if the app died in them (a phone whose graphics cannot take it), the next start goes back to Boxshelf by itself
    var ghLook by remember {
        // Boxshelf's 3D shelf is the default (once moved to it for everyone; the shelf's settings can change it back)
        if (!prefs(ctx).getBoolean("ghLook_box_v1", false)) prefs(ctx).edit().putString("ghLook", "boxshelf").putBoolean("ghLook_box_v1", true).apply()
        // the shelf drawn by the Rust renderer (wgpu) is Boxshelf's default; the CD rack a grid button left behind is put back once
        if (!prefs(ctx).getBoolean("ghLook_native_v1", false)) prefs(ctx).edit().putString("ghLook", "boxshelf").putBoolean("nativeShelf", true).putBoolean("ghLook_native_v1", true).apply()
        mutableStateOf(prefs(ctx).getString("ghLook", "boxshelf").let { k ->
            if (k == "cdrack" && prefs(ctx).getBoolean("cdrack_try", false)) { prefs(ctx).edit().putString("ghLook", "boxshelf").putBoolean("cdrack_try", false).apply(); "boxshelf" } else k ?: "boxshelf"
        })
    }
    // Boxshelf's interface sounds on Game Hub's own shelves too (the switch is in the shelf's settings)
    LaunchedEffect(Unit) { com.umutk.pulse.extras.gamehub.cdshelf.ShelfSound.enabled = prefs(ctx).getBoolean("shelfSounds", true); com.umutk.pulse.extras.gamehub.cdshelf.ShelfSound.init(ctx) }
    androidx.compose.runtime.LaunchedEffect(ghLook) {
        if (ghLook == "cdrack") { prefs(ctx).edit().putBoolean("cdrack_try", true).commit(); try { kotlinx.coroutines.delay(6000) } finally { prefs(ctx).edit().putBoolean("cdrack_try", false).apply() } }
    }
    // the views follow one another from the grid button of each: Boxshelf's shelf -> the CD rack -> the classic grid -> Boxshelf's shelf
    fun setLook(k: String) { ghLook = k; prefs(ctx).edit().putString("ghLook", k).apply() }
    LaunchedEffect(ShelfAsk.look.value) { ShelfAsk.look.value?.let { setLook(it); ShelfAsk.look.value = null } }
    // the web shelf needs a WebView and its pages (a pack, downloaded the first time it is wanted: the native shelf is the default)
    val webViewOk = remember { runCatching { android.webkit.WebView.getCurrentWebViewPackage() != null }.getOrDefault(false) }
    val packRev by com.umutk.pulse.extras.store.StoreInstaller.rev.collectAsState()
    val webShelfOk = remember(packRev) { webViewOk && BoxshelfPack.ready(ctx) }
    // the setup: by itself the first time Game Hub is ever used (nothing saved yet), and from Settings at any time
    var setupOpen by remember { mutableStateOf(firstUse) }
    var times by remember { mutableStateOf(GameHubState.times ?: emptyMap()) }
    var usage by remember { mutableStateOf(GameHubState.usage ?: emptyMap()) }
    var sort by remember { mutableStateOf(prefs(ctx).getInt("sort", 0)) }   // 0 name, 1 play time, 2 size
    var sizes by remember { mutableStateOf(GameHubState.sizes ?: emptyMap()) }
    var tileSize by remember { mutableStateOf(prefs(ctx).getInt("grid", 0)) }
    var showHidden by remember { mutableStateOf(showHiddenInLibrary(ctx)) }
    var selectOpen by remember { mutableStateOf(false) }
    // the games that come as packs are fetched by themselves
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { runCatching { WebRacks.fetch(ctx) } } }
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { autoHideGames(ctx) }; ShelfSync.bump() }
    // the native shelf marks its first seconds as "being tried" too: a phone whose graphics driver took the app down goes back to the web shelf on the next start
    var nativeShelf by remember {
        if (prefs(ctx).getBoolean("native_try", false)) prefs(ctx).edit().putBoolean("nativeShelf", false).putBoolean("native_try", false).apply()
        mutableStateOf(prefs(ctx).getBoolean("nativeShelf", true))
    }
    androidx.compose.runtime.LaunchedEffect(nativeShelf, ghLook) {
        if (nativeShelf && ghLook == "boxshelf" && NativeShelf.AVAILABLE) { prefs(ctx).edit().putBoolean("native_try", true).commit(); try { kotlinx.coroutines.delay(6000) } finally { prefs(ctx).edit().putBoolean("native_try", false).apply() } }
    }
    var viewMode by remember { mutableStateOf(prefs(ctx).getInt("view", 0)) }   // library: 0 tiles, 1 banners
    val favs = remember(GameHubState.favVersion.intValue) { favSet(ctx) }
    // the library's own search: a floating button on the right opens the field under the sort row
    var libSearch by remember { mutableStateOf(false) }
    var libQuery by remember { mutableStateOf("") }
    val libFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    // the search opens with the keyboard up
    LaunchedEffect(libSearch) { if (libSearch) { kotlinx.coroutines.delay(120); runCatching { libFocus.requestFocus() } } }
    val gridState = rememberLazyGridState()
    LaunchedEffect(Unit) {
        // the lists of the last visit are on the screen at once; the shell checks run once per start of the app, not on every return
        if (!GameHubState.checked) {
            withContext(Dispatchers.IO) {
                Privilege.detect()
                readHiddenInfo(ctx); migrateAdded(ctx); reconcileHidden(ctx)
                if (Privilege.mode != Privilege.Mode.None) grantUsageAccess(ctx)
            }
            GameHubState.checked = true
        }
        mode = Privilege.mode
        val g = withContext(Dispatchers.IO) { loadGames(ctx) }
        games = g; GameHubState.games = g
        hidden = hiddenSet(ctx)
        val t = withContext(Dispatchers.IO) { playTimes(ctx, 7) }
        times = t; GameHubState.times = t
        val u = withContext(Dispatchers.IO) { usageOf(ctx, 3650) }
        usage = u; GameHubState.usage = u
        val z = withContext(Dispatchers.IO) { g.associate { it.pkg to appSize(ctx, it.pkg) } }
        sizes = z; GameHubState.sizes = z
    }
    val can = mode != Privilege.Mode.None
    // the store pictures of the games that have no cover yet are fetched one by one in the background
    LaunchedEffect(games.size) {
        if (!prefs(ctx).getBoolean("playCovers", false)) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            var got = 0
            for (g in games) {
                // a cover the person chose, or Steam's art, is final; a game with only the Google Play picture asks Steam once more (a week apart)
                if (coverFile(ctx, g.pkg).isFile || steamCoverFile(ctx, g.pkg).isFile) continue
                if (fetchBestCover(ctx, g)) { got++; GameArt.version.intValue++ }
                kotlinx.coroutines.delay(600)
                if (got >= 40) break
            }
        }
    }
    fun setHidden(pkg: String, want: Boolean) { if (setGameHidden(ctx, pkg, want)) hidden = hiddenSet(ctx) }
    fun go(p: Int) { page = p; scope.launch { drawer.close() } }
    fun setTheme(k: String) { theme = k; prefs(ctx).edit().putString("theme", k).apply() }
    // back on the screen: the games shown for their start are hidden again
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                scope.launch { withContext(Dispatchers.IO) { rehideLaunched(ctx) }; hidden = hiddenSet(ctx) }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // the system back: first closes what is open (the game page, the side menu), then goes to the library, and only then leaves Game Hub
    BackHandler(enabled = profile != null || drawer.isOpen || page != 1) {
        when {
            profile != null -> profile = null
            drawer.isOpen -> scope.launch { drawer.close() }
            else -> page = 1
        }
    }

    // Game Hub is the shelf: its old pages (the welcome page, the old settings page with its side menu, the other looks) are not opened any more;
    // everything they held is in the shelf's own settings
    // the native shelf (wgpu) or the web one: either is "the shelf"; the web pages are fetched only when the native one cannot be used
    val shelfOk = webShelfOk || (nativeShelf && NativeShelf.AVAILABLE)
    androidx.compose.runtime.LaunchedEffect(nativeShelf, ghLook, webViewOk) { if (webViewOk && ghLook == "boxshelf" && !(nativeShelf && NativeShelf.AVAILABLE)) BoxshelfPack.ensure(ctx) }
    val boxOn = shelfOk && ghLook == "boxshelf"
    if (shelfOk) { if (theme != "shelf") theme = "shelf"; if (boxOn) { if (page == 0) page = 1; if (page == 1 && filter != 0) filter = 0 } else if (page == 0) page = 1 }
    ModalNavigationDrawer(
        drawerState = drawer,
        // the shelf's own swipes (between the games, turning a case) are not taken by the side menu
        gesturesEnabled = !(page == 1 && ghLook == "console") && !(page == 1 && theme == "shelf" && ghLook == "boxshelf" && (webShelfOk || (nativeShelf && NativeShelf.AVAILABLE))) || drawer.isOpen,
        drawerContent = {
            // a dark look's side menu is AMOLED black (no grey sheet), the picked row a soft tint of the accent
            val dark = pal.bg.red + pal.bg.green + pal.bg.blue < 1.2f
            val sheetBg = if (dark) Color.Black else pal.card
            val itemColors = androidx.compose.material3.NavigationDrawerItemDefaults.colors(
                selectedContainerColor = pal.accent.copy(alpha = if (dark) .22f else .18f), unselectedContainerColor = Color.Transparent,
                selectedTextColor = pal.text, unselectedTextColor = pal.text.copy(alpha = .8f))
            ModalDrawerSheet(drawerContainerColor = sheetBg, drawerContentColor = pal.text, drawerShape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp)) {
                Text("Game Hub", color = pal.text, fontSize = 20.sp, modifier = Modifier.padding(start = 24.dp, top = 24.dp, bottom = 12.dp))
                NavigationDrawerItem(label = { Text(tr("Home", "Ana sayfa")) }, selected = page == 0, onClick = { go(0) },
                    icon = { FluentIcon("home", pal.text, 22.dp) }, colors = itemColors, modifier = Modifier.padding(horizontal = 12.dp))
                NavigationDrawerItem(label = { Text(tr("All games", "Tüm oyunlar")) }, selected = page == 1 && filter == 0,
                    onClick = { filter = 0; go(1) }, icon = { FluentIcon("play", pal.text, 22.dp) }, colors = itemColors, modifier = Modifier.padding(horizontal = 12.dp))
                NavigationDrawerItem(label = { Text(tr("Installed", "Yüklü")) }, selected = page == 1 && filter == 1,
                    onClick = { filter = 1; go(1) }, icon = { FluentIcon("download", pal.text, 22.dp) }, colors = itemColors, modifier = Modifier.padding(horizontal = 12.dp))
                NavigationDrawerItem(label = { Text(tr("Hidden", "Gizli")) }, selected = page == 1 && filter == 2,
                    onClick = { filter = 2; go(1) }, icon = { FluentIcon("eyeOff", pal.text, 22.dp) }, colors = itemColors, modifier = Modifier.padding(horizontal = 12.dp))
                // the Steam games stay apart from the phone's games, on a page of their own
                NavigationDrawerItem(label = { Text("Steam") }, selected = page == 3, onClick = { go(3) },
                    icon = { FluentIcon("extraGameHub", pal.text, 22.dp) }, colors = itemColors, modifier = Modifier.padding(horizontal = 12.dp))
                NavigationDrawerItem(label = { Text(tr("Game store", "Oyun mağazası")) }, selected = false, onClick = { scope.launch { drawer.close() }; ShelfAsk.store.value = "" },
                    icon = { FluentIcon("shop", pal.text, 22.dp) }, colors = itemColors, modifier = Modifier.padding(horizontal = 12.dp))
                NavigationDrawerItem(label = { Text(tr("Settings", "Ayarlar")) }, selected = page == 2, onClick = { go(2) },
                    icon = { FluentIcon("settings", pal.text, 22.dp) }, colors = itemColors, modifier = Modifier.padding(horizontal = 12.dp))
            }
        },
    ) {
        Column(Modifier.fillMaxSize().hubGround(theme, pal)) {
            if (!(page == 1 && (ghLook == "console" || theme == "shelf" && boxOn))) Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clickable { scope.launch { drawer.open() } }, contentAlignment = Alignment.Center) { FluentIcon("menu", pal.text, 24.dp) }
                Text(
                    when (page) { 0 -> tr("Home", "Ana sayfa"); 2 -> tr("Settings", "Ayarlar"); 3 -> "Steam"; else -> when (filter) { 1 -> tr("Installed", "Yüklü"); 2 -> tr("Hidden", "Gizli"); else -> tr("Library", "Kütüphane") } },
                    color = pal.text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 4.dp),
                )
                // (no view button: the CD rack is the library; the other shelves are in Settings > Shelf)
            }
            when (page) {
                0 -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                    val week = times.filterKeys { k -> games.any { it.pkg == k } }
                    val total = week.values.sum()
                    Text(tr("Welcome to Game Hub", "Game Hub'a hoş geldin"), color = pal.text, fontSize = 26.sp, modifier = Modifier.padding(top = 8.dp))
                    Text(tr("Your games, in one place", "Oyunların, tek yerde"), color = pal.sub, fontSize = 14.sp, modifier = Modifier.padding(bottom = 16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard(pal, Modifier.weight(1f), tr("Games", "Oyun"), games.size.toString())
                        StatCard(pal, Modifier.weight(1f), tr("Hidden", "Gizli"), hidden.size.toString())
                        StatCard(pal, Modifier.weight(1f), tr("This week", "Bu hafta"), if (total > 0) hm(total) else "-")
                    }
                    // the game played last, to start again at once
                    games.filter { (usage[it.pkg]?.lastTimeUsed ?: 0L) > 0L }.maxByOrNull { usage[it.pkg]?.lastTimeUsed ?: 0L }?.let { last ->
                        Text(tr("Continue playing", "Oynamaya devam et"), color = pal.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(pal.radius)).clickable { profile = last }) {
                            GameCover(last.pkg, pal)
                            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .75f)))))
                            // removes the cover picture kept for the game (the one chosen or fetched); the game's own banner from its app stays
                            Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(32.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color.Black.copy(alpha = .5f))
                                .clickable { removeGameCover(ctx, last.pkg) }, contentAlignment = Alignment.Center) {
                                FluentIcon("delete", Color.White, 16.dp)
                            }
                            Row(Modifier.align(Alignment.BottomStart).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(last.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f))
                                Box(Modifier.clip(RoundedCornerShape(20.dp)).background(pal.accent).clickable { openGame(ctx, last.pkg) }.padding(horizontal = 16.dp, vertical = 8.dp)) { Text(tr("Play", "Oyna"), color = pal.bg, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                    SteamRow(pal) { go(3) }
                    val top = games.map { it to (week[it.pkg] ?: 0L) }.filter { it.second > 0 }.sortedByDescending { it.second }.take(7)
                    Text(tr("Most played this week", "Bu hafta en çok oynanan"), color = pal.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                    if (top.isNotEmpty()) {
                        val max = top.first().second.toFloat()
                        Canvas(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(16.dp)).background(pal.card)) {
                            val bw = size.width / (top.size * 1.6f)
                            top.forEachIndexed { i, (_, t) ->
                                val h = size.height * 0.8f * (t / max)
                                drawRect(pal.accent, topLeft = Offset(i * bw * 1.6f + bw * 0.3f, size.height - h - 12f), size = Size(bw, h))
                            }
                        }
                        top.forEach { (g, t) ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(pal.card), contentAlignment = Alignment.Center) { GameIcon(g.pkg, pal) }
                                Spacer(Modifier.width(12.dp))
                                Text(g.name, color = pal.text, fontSize = 15.sp, maxLines = 1, modifier = Modifier.weight(1f))
                                Text(hm(t), color = pal.sub, fontSize = 13.sp)
                            }
                        }
                    } else Text(tr("Play a game and its time shows here.", "Bir oyun oynayın, süresi burada görünür."), color = pal.sub, fontSize = 13.sp)
                    if (!can) Text(tr("Hiding, profiles and play time need root or Shizuku.", "Gizleme, profiller ve oynama süresi root ya da Shizuku ister."), color = pal.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 18.dp))
                    Spacer(Modifier.height(24.dp))
                }
                1 -> Box(Modifier.fillMaxSize()) {
                    // a new order starts at the top, so the list does not jump to a row that moved
                    LaunchedEffect(sort, filter, kind) { gridState.scrollToItem(0) }
                    // the classic page holds every game too, one kind of them at a time when asked for
                    val classic = ghLook == "classic"; val more by WebRacks.extras(); val everything = WebRacks.pick(if (classic) kind else WebRacks.ALL, games, if ((classic || ghLook == "console") && filter == 0) more else emptyList())
                    val shown = everything.filter { g ->
                        (libQuery.isBlank() || ghLook == "cdrack" || ghLook == "console" || g.name.contains(libQuery, true)) && when (filter) {
                            1 -> g.pkg !in hidden
                            2 -> g.pkg in hidden
                            else -> showHidden || g.pkg !in hidden
                        }
                    }
                    // (nothing says "no games" while the list is still being read: it is only said once the list is there and is empty)
                    if (shown.isEmpty() && (classic || filter != 0 || more.isEmpty())) { if (GameHubState.games != null || games.isNotEmpty()) Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(tr("No games here yet", "Burada henüz oyun yok"), color = pal.sub, fontSize = 15.sp, modifier = Modifier.padding(top = 40.dp))
                        Text(tr("Add a game in Boxshelf's settings", "Boxshelf ayarlarında oyun ekle"), color = pal.sub, fontSize = 13.sp)
                    } } else if (ghLook == "console") ConsoleShelf(
                        remember(shown, sort, usage, sizes, favs) { sortGames(shown.filter { !isWebGame(it.pkg) }, sort, usage, sizes).sortedByDescending { it.pkg in favs } + shown.filter { isWebGame(it.pkg) } },
                        onPlay = { g -> openGame(ctx, g.pkg) }, onDetails = { g -> profile = g }, onMenu = { scope.launch { drawer.open() } }, onSettings = { go(2) },
                    ) else if (ghLook == "cdrack") CdShelf(
                        sortGames(shown, sort, usage, sizes).sortedByDescending { it.pkg in favs }, hidden, pal,
                        onPlay = { g -> openGame(ctx, g.pkg) }, onDetails = { g -> profile = g }, query = libQuery, onSelect = { selectOpen = true },
                    ) else if (ghLook != "classic" && theme == "shelf" && nativeShelf && NativeShelf.AVAILABLE) androidx.compose.runtime.key(ShelfSync.rev.intValue, shown.size) { NativeShelfScreen(
                        shown.sortedBy { it.name.lowercase() }, Modifier.background(Color.Black),
                        onLaunch = { pkg -> com.umutk.pulse.extras.launcher.LauncherSounds.clickAlways(ctx, "win11"); openGame(ctx, pkg) },
                        onDetails = { pkg -> (games + more).firstOrNull { it.pkg == pkg }?.let { profile = it } },
                        // no graphics interface of this phone draws it: the web shelf takes its place
                        onBroken = { nativeShelf = false; prefs(ctx).edit().putBoolean("nativeShelf", false).apply() },
                        onSettings = { go(2) },
                    ) } else if (ghLook != "classic" && theme == "shelf" && webShelfOk) androidx.compose.runtime.key(caseStyle, ShelfSync.rev.intValue) { BoxshelfWeb(
                        // a phone with a navigation bar: the shelf ends above it (the insets are used up here, so nothing is added twice)
                        // black under the page until it is painted (the screen behind is white, and it showed before the shelf)
                        Modifier.fillMaxSize().background(Color.Black).navigationBarsPadding(),
                        // the Windows 11 click of the launcher's sounds when a game starts or its settings open
                        onLaunch = { pkg -> com.umutk.pulse.extras.launcher.LauncherSounds.clickAlways(ctx, "win11"); openGame(ctx, pkg) },
                        onDetails = { pkg -> com.umutk.pulse.extras.launcher.LauncherSounds.clickAlways(ctx, "win11"); (games + more).firstOrNull { it.pkg == pkg }?.let { profile = it } },
                        onExit = { },
                        onSettings = { go(2) },
                    ) } else if (ghLook != "classic" && (theme == "shelf" || theme == "shelfc") && viewMode != 1) ShelfView(
                        sortGames(shown, sort, usage, sizes).sortedByDescending { it.pkg in favs }, hidden, pal,
                        onPlay = { g -> openGame(ctx, g.pkg) }, onDetails = { g -> profile = g },
                    ) else if (viewMode == 1) androidx.compose.foundation.lazy.LazyColumn(
                        Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = if (classic && filter == 0) 100.dp else 56.dp, bottom = 90.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(sortGames(shown, sort, usage, sizes).sortedByDescending { it.pkg in favs }, key = { it.pkg }) { g -> GameBanner(g, pal, g.pkg in hidden, g.pkg in favs, infoLine(g, usage, sizes)) { profile = g } }
                    } else LazyVerticalGrid(
                        GridCells.Adaptive(gridDpOf(tileSize).dp),
                        Modifier.fillMaxSize().padding(horizontal = 10.dp),
                        state = gridState,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = if (classic && filter == 0) 100.dp else 56.dp, bottom = 90.dp),
                    ) {
                        items(sortGames(shown, sort, usage, sizes).sortedByDescending { it.pkg in favs }, key = { it.pkg }) { g -> GameTile(g, pal, g.pkg in hidden, infoLine(g, usage, sizes)) { profile = g } }
                    }
                    // Boxshelf's own screen has its own sort and search: Game Hub's bar and search are for the other shelves
                    val webShelf = theme == "shelf" && boxOn
                    // the sort row, like the library bar of a store: name, play time, size
                    // the CD shelf is a rack of cases of its own: no sort row over it
                    if (!webShelf && ghLook != "cdrack" && ghLook != "console") Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to tr("Name", "Ad"), 1 to tr("Play time", "Süre"), 2 to tr("Size", "Boyut")).forEach { (k, label) ->
                            Chip(pal, if (sort == k) "● $label" else label) { sort = k; prefs(ctx).edit().putInt("sort", k).apply() }
                        }
                        Spacer(Modifier.weight(1f))
                        Chip(pal, if (viewMode == 0) tr("Banners", "Bannerlar") else tr("Tiles", "Kartlar")) { viewMode = 1 - viewMode; prefs(ctx).edit().putInt("view", viewMode).apply() }
                    }
                    if (classic && filter == 0) WebRacks.Switch(kind, Modifier.align(Alignment.TopCenter).padding(start = 12.dp, end = 12.dp, top = 52.dp)) { kind = it }
                    // the search: a round button on the right; the field opens under the sort row
                    val caseOut = ghLook == "console" || ghLook == "cdrack" && CdShelfUi.inspecting.value
                    if (libSearch && !webShelf && !caseOut) PField(libQuery, { libQuery = it }, tr("Search games", "Oyun ara"),
                        Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = if (classic && filter == 0) 98.dp else 56.dp).focusRequester(libFocus))
                    // AMOLED black round buttons with a thin line and line icons
                    val lineFab = androidx.compose.foundation.shape.CircleShape
                    // held, it shows the ways to the games in 3D and to the store
                    var held by remember { mutableStateOf(false) }
                    if (!webShelf && !caseOut) Box(Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 20.dp, bottom = 96.dp)) {
                        Box(Modifier.size(56.dp).clip(lineFab).background(Color.Black).border(1.dp, Color.White.copy(alpha = .45f), lineFab)
                            .combinedClickable(onLongClick = { held = true }) { libSearch = !libSearch; if (!libSearch) libQuery = "" }, contentAlignment = Alignment.Center) { FluentIcon("search", Color.White, 22.dp) }
                        HubShortcuts(held) { held = false }
                    }
                    // the + waits for Boxshelf's opening animation to end (it is not drawn over the animation)
                    // (the shelf has no button of Pulse's over it: "Add a game" is in the shelf's own settings and asks for the same list)
                    if (!webShelf && !caseOut) FloatingActionButton(
                        onClick = { addOpen = true },
                        containerColor = Color.Black,
                        contentColor = Color.White,
                        shape = lineFab,
                        elevation = androidx.compose.material3.FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
                        modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(20.dp).border(1.dp, Color.White.copy(alpha = .45f), lineFab),
                    ) { FluentIcon("add", Color.White, 24.dp) }
                }
                3 -> SteamShelf(pal)
                else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                    // every setting is a row with its icon, its name and its value; a list of choices opens as a dialog of radio rows (no rows of pills)
                    SectionTitle(pal, tr("Look", "Görünüm"))
                    ChoiceRow(pal, "view", tr("Shelf", "Raf"), listOf("boxshelf" to tr("Boxshelf 3D (default)", "Boxshelf 3B (varsayılan)"), "console" to tr("Console", "Konsol"), "cdrack" to tr("CD shelf", "CD rafı"), "classic" to tr("Classic grid", "Klasik ızgara")), ghLook) { k ->
                        ghLook = k; prefs(ctx).edit().putString("ghLook", k).apply(); ShelfSync.bump()
                    }
                    if (ghLook == "console") { var tone by remember { mutableStateOf(consoleTone(ctx)) }
                        ChoiceRow(pal, "extraBlackOut", tr("Console background", "Konsol arka planı"), listOf("amoled" to tr("AMOLED black", "AMOLED siyah"), "soft" to tr("Soft black", "Yumuşak siyah"), "night" to tr("Night blue", "Gece mavisi")), tone) { k -> tone = k; prefs(ctx).edit().putString("consoleTone", k).apply() } }
                    IconRow(pal, "palette", tr("Colours", "Renkler"), themeName(theme)) { themeOpen = true }
                    ChoiceRow(pal, "archive", tr("Case style", "Kutu stili"), listOf("pc" to "PC / Steam", "custom" to tr("Custom", "Özel"), "ps5" to "PS5", "ps4" to "PS4", "x360" to "Xbox 360", "sw" to "Switch"), caseStyle) { k ->
                        caseStyle = k; prefs(ctx).edit().putString("caseStyle", k).apply()
                    }
                    // SteamGridDB, the cover source Boxshelf uses besides Steam: the person's own free key (steamgriddb.com > Preferences > API)
                    var sgKey by remember { mutableStateOf(sgdbKey(ctx)) }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        com.umutk.pulse.PIcon("download", pal.sub, 20.dp)
                        Text(tr("SteamGridDB key (more covers)", "SteamGridDB anahtarı (daha çok kapak)"), color = pal.text, fontSize = 14.sp, modifier = Modifier.padding(start = 14.dp))
                    }
                    // the key is typed in memory and saved when the typing is done (or the page is left): no write on every key
                    DisposableEffect(Unit) { onDispose { prefs(ctx).edit().putString("sgdbKey", sgKey.trim()).apply() } }
                    PField(sgKey, { sgKey = it }, "API key", Modifier.fillMaxWidth().padding(bottom = 8.dp), onDone = { prefs(ctx).edit().putString("sgdbKey", sgKey.trim()).apply() })
                    IconRow(pal, "tune", tr("Open the setup", "Kurulumu aç"), null) { setupOpen = true }
                    SectionTitle(pal, tr("Library", "Kütüphane"))
                    // the games kept on the shelf: the phone's games, the hidden ones, every other app
                    IconRow(pal, "filetypes", tr("Select games", "Oyunları seç"), tr("${hidden.size} hidden", "${hidden.size} gizli")) { selectOpen = true }
                    ChoiceRow(pal, "height", tr("Tile size", "Kart boyutu"), listOf(0 to tr("Small", "Küçük"), 1 to tr("Medium", "Orta"), 2 to tr("Large", "Büyük")), tileSize) { k -> tileSize = k; prefs(ctx).edit().putInt("grid", k).apply() }
                    ChoiceRow(pal, "table", tr("View", "Görünüm biçimi"), listOf(0 to tr("Tiles", "Kartlar"), 1 to tr("Banners", "Bannerlar")), viewMode) { k -> viewMode = k; prefs(ctx).edit().putInt("view", k).apply() }
                    SettingRow(pal, tr("Show hidden games in All games", "Tüm oyunlarda gizlileri göster"), showHidden, true, icon = "block") { on ->
                        showHidden = on; prefs(ctx).edit().putBoolean("showHidden", on).apply()
                    }
                    // the shelf drawn natively by the Rust renderer (wgpu) instead of the web page; the web one stays the default until this is chosen
                    if (NativeShelf.AVAILABLE) SettingRow(pal, tr("Native shelf (wgpu)", "Yerel raf (wgpu)"), nativeShelf, true, icon = "speed") { on ->
                        nativeShelf = on; prefs(ctx).edit().putBoolean("nativeShelf", on).apply(); ShelfSync.bump()
                    }
                    ChoiceRow(pal, "photos", tr("Icons", "Simgeler"), listOf(0 to tr("Cover, else APK icon", "Kapak, yoksa APK simgesi"), 1 to tr("APK icon only", "Yalnız APK simgesi")), prefs(ctx).getInt("iconMode", 0)) { k -> prefs(ctx).edit().putInt("iconMode", k).apply(); page = page }
                    ChoiceRow(pal, "home", tr("Start page", "Açılış sayfası"), listOf(0 to tr("Home", "Ana sayfa"), 1 to tr("Library", "Kütüphane")), prefs(ctx).getInt("start", 1)) { k -> prefs(ctx).edit().putInt("start", k).apply(); page = page }
                    PackRows(pal)
                    SectionTitle(pal, tr("Game saves", "Oyun kayıtları"))
                    GameSaveRows(pal)
                    SectionTitle(pal, tr("In-game menu", "Oyun içi menü"))
                    var menuOn by remember { mutableStateOf(GameMenuService.enabled(ctx)) }
                    SettingRow(pal, tr("Show the menu over a game", "Oyunun üstünde menüyü göster"), menuOn, true, icon = "more") { on ->
                        if (on && !Compat.canOverlay(ctx)) {
                            runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:" + ctx.packageName)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        } else if (on && !usageAllowed(ctx)) {
                            runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        } else {
                            menuOn = on; prefs(ctx).edit().putBoolean("menu", on).apply()
                            if (on) GameMenuService.start(ctx) else GameMenuService.stop(ctx)
                        }
                    }
                    var coverIdle by remember { mutableStateOf(prefs(ctx).getInt("coverIdle2", 0)) }
                    ChoiceRow(pal, "lock", tr("Screen cover when idle", "Boşta ekran kapağı"), listOf(0 to tr("Off", "Kapalı"), 15 to "15 s", 30 to "30 s", 60 to "1 min", 120 to "2 min", 300 to "5 min"), coverIdle) { k -> coverIdle = k; prefs(ctx).edit().putInt("coverIdle2", k).apply() }
                    var hideSecs by remember { mutableStateOf(prefs(ctx).getInt("menuHideSecs", 5)) }
                    ChoiceRow(pal, "eyeOff", tr("Hide the handle after", "Tutamacı gizle"), listOf(0 to tr("Never", "Hiç"), 3 to "3 s", 5 to "5 s", 10 to "10 s", 30 to "30 s"), hideSecs) { k -> hideSecs = k; prefs(ctx).edit().putInt("menuHideSecs", k).apply() }
                    var coverHold by remember { mutableStateOf(prefs(ctx).getInt("coverHoldMs", 800)) }
                    ChoiceRow(pal, "extraBlackOut", tr("Screen cover on hold", "Basılı tutunca ekran perdesi"), listOf(0 to tr("Off", "Kapalı"), 500 to "0.5 s", 800 to "0.8 s", 1500 to "1.5 s", 3000 to "3 s"), coverHold) { k -> coverHold = k; prefs(ctx).edit().putInt("coverHoldMs", k).apply() }
                    SectionTitle(pal, tr("Access", "Erişim"))
                    Text(
                        when (mode) {
                            Privilege.Mode.Root -> tr("Root is on", "Root açık")
                            Privilege.Mode.Shizuku -> tr("Shizuku is on", "Shizuku açık")
                            Privilege.Mode.None -> tr("No root and no Shizuku", "Root ve Shizuku yok")
                        },
                        color = pal.text, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp),
                    )
                    Chip(pal, tr("Check again", "Yeniden kontrol et")) {
                        scope.launch { withContext(Dispatchers.IO) { Privilege.detect() }; mode = Privilege.mode }
                    }
                    SectionTitle(pal, tr("Covers", "Kapaklar"))
                    var playCov by remember { mutableStateOf(prefs(ctx).getBoolean("playCovers", false)) }
                    SettingRow(pal, tr("Fetch covers from Google Play", "Kapakları Google Play'den getir"), playCov, true, icon = "download") { on -> playCov = on; prefs(ctx).edit().putBoolean("playCovers", on).apply() }
                    Text(tr("A cover picture can be set on each game from its page (at most 3 MB).", "Her oyunun sayfasından kapak resmi konabilir (en fazla 3 MB)."), color = pal.sub, fontSize = 13.sp)
                    // the box style: the Steam cover (the default), or the game's picture in a console's case (the frame and its logo come with it)
                    var boxStyle by remember { mutableStateOf(CaseCover.style(ctx)) }
                    var boxBusy by remember { mutableStateOf(false) }
                    Text(tr("Box style", "Kutu tarzı"), color = pal.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("steam" to tr("Steam", "Steam"), "ps5" to "PS5", "ps4" to "PS4", "ps3" to "PS3", "switch" to "Switch", "switch2" to "Switch 2",
                            "xbox360" to "Xbox 360", "xboxone" to "Xbox One", "xboxseries" to "Xbox Series", "mix" to tr("Mix (even)", "Karışık (eşit)")).forEach { (st, label) ->
                            Chip(pal, (if (boxStyle == st) "✓ " else "") + label) {
                                if (!boxBusy && boxStyle != st) {
                                    boxStyle = st; CaseCover.setStyle(ctx, st); boxBusy = true
                                    scope.launch {
                                        withContext(Dispatchers.IO) { CaseCover.applyAll(ctx, games.map { it.pkg }, st) }
                                        GameArt.version.intValue++; ShelfSync.bump(); boxBusy = false
                                    }
                                }
                            }
                        }
                    }
                    if (boxBusy) Text(tr("Making the boxes…", "Kutular hazırlanıyor…"), color = pal.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                    // the covers of every game that has none: from SteamGridDB (with the key above) and Steam, by the game's name; it runs in the background (CoverJob)
                    var lookMsg by remember { mutableStateOf("") }
                    val lookRunning by CoverJob.running.collectAsState()
                    val lookDone by CoverJob.done.collectAsState()
                    val lookTotal by CoverJob.total.collectAsState()
                    val lookFound by CoverJob.found.collectAsState()
                    Chip(pal, if (lookRunning) tr("Stop", "Durdur") else tr("Look for covers", "Kapak ara")) {
                        if (lookRunning) CoverJob.cancel()
                        else if (sgdbKey(ctx).isEmpty()) lookMsg = tr("Enter the SteamGridDB key first (it adds more covers)", "Önce SteamGridDB anahtarını gir (daha çok kapak için)")
                        else {
                            lookMsg = ""
                            CoverJob.start(ctx, games, force = true)
                        }
                    }
                    if (lookRunning) {
                        Text(tr("Looking… $lookDone of $lookTotal · $lookFound covers", "Aranıyor… $lookDone / $lookTotal · $lookFound kapak"), color = pal.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                        Box(Modifier.fillMaxWidth().padding(top = 6.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(pal.sub.copy(alpha = .25f))) {
                            Box(Modifier.fillMaxWidth(if (lookTotal > 0) lookDone.toFloat() / lookTotal else 0f).height(4.dp).background(pal.accent))
                        }
                    }
                    if (!lookRunning && lookTotal > 0) Text(tr("$lookFound covers found", "$lookFound kapak bulundu"), color = pal.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                    if (lookMsg.isNotEmpty()) Text(lookMsg, color = pal.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                    // the mini games' covers from the games themselves: each is opened for a few seconds, plays itself, and a busy frame becomes its cover
                    val shotLeft = remember(GameArt.version.intValue) { if (MegaGames.enabled(ctx)) MegaGames.shootQueue(ctx).size else 0 }
                    if (shotLeft > 0) Box(Modifier.padding(top = 8.dp)) {
                        Chip(pal, tr("Take covers from the games ($shotLeft)", "Kapakları oyunlardan çek ($shotLeft)")) { MegaGames.shootAll(ctx) }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
    if (themeOpen) ThemeDialog(theme, ctx, onPick = { k -> setTheme(k); themeOpen = false }, onClose = { themeOpen = false })
    if (addOpen) AddGamesDialog(pal, onClose = { addOpen = false }, onChanged = { games = loadGames(ctx) })
    // the first time the shelf look opens: a short setup (games found, box art, play time, more apps)
    if (setupOpen) ShelfSetup(pal, theme, onTheme = { setTheme(it) }, onAddMore = { addOpen = true }, onDone = { prefs(ctx).edit().putBoolean("shelfSetup", true).apply(); setupOpen = false })
    // a game opens as its own page: the back arrow at the top left returns to the library
    if (selectOpen) SelectGamesDialog(ctx, pal, { selectOpen = false }, { hidden = hiddenSet(ctx); ShelfSync.bump() })
    ShelfAsk.store.value?.let { at -> GameStoreScreen(pal, at, { ShelfAsk.store.value = null }) { openGame(ctx, it) } }
    DisposableEffect(Unit) { onDispose { ShelfAsk.store.value = null } }
    profile?.let { g ->
        if (isWebGame(g.pkg)) WebGamePage(g.pkg, if (theme == "shelf" || theme == "shelfc") GameStore.BLACK else pal, g.name, { profile = null }) { openGame(ctx, g.pkg) }
        else if (theme == "shelf" || theme == "shelfc") {
            val u = usage[g.pkg]
            ShelfDetails(g, pal, u?.totalTimeInForeground ?: 0L, u?.lastTimeUsed ?: 0L, sizes[g.pkg] ?: 0L, g.pkg in hidden, onBack = { profile = null }, onPlay = { openGame(ctx, g.pkg) }) {
                GamePanel(g, pal, can, u?.totalTimeInForeground ?: 0L, u?.lastTimeUsed ?: 0L, compact = true) { want -> setHidden(g.pkg, want) }
            }
        } else Column(Modifier.fillMaxSize().hubGround(theme, pal).statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clickable { profile = null }, contentAlignment = Alignment.Center) { FluentIcon("back", pal.text, 22.dp) }
            }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                val u = usage[g.pkg]
                GamePanel(g, pal, can, u?.totalTimeInForeground ?: 0L, u?.lastTimeUsed ?: 0L) { want -> setHidden(g.pkg, want) }
                // deleting the game: the system's uninstall dialog asks first
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).clip(RoundedCornerShape(14.dp)).background(pal.card)
                    .clickable { uninstallGame(ctx, g.pkg) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Delete game", "Oyunu sil"), color = Color(0xFFFF5A5F), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                GameSaves.idFor(g.pkg)?.let { Column(Modifier.padding(horizontal = 16.dp)) { GameSaveRows(pal, it) } }
                HtmlGames.source(ctx, g.pkg)?.let { Text(tr("From $it", "Kaynak: $it"), color = pal.sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) }
                // the size of the app, and its data folder opened straight in Pulse's Files
                Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Size", "Boyut"), color = pal.sub, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text(sizes[g.pkg]?.takeIf { it > 0 }?.let { "%.1f MB".format(it / 1_048_576.0) } ?: "-", color = pal.text, fontSize = 14.sp)
                }
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).clip(RoundedCornerShape(14.dp)).background(pal.card)
                    .clickable { openDataFolder(ctx, g.pkg) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    FluentIcon("folder", pal.accent, 20.dp); Spacer(Modifier.width(10.dp))
                    Text(tr("Open data folder", "Data klasörünü aç"), color = pal.text, fontSize = 15.sp)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/** Play time and size of a game under its banner, both when known (the sort order does not hide either). */
private fun infoLine(g: GameRow, usage: Map<String, android.app.usage.UsageStats>, sizes: Map<String, Long>): String? {
    val parts = listOfNotNull(
        usage[g.pkg]?.totalTimeInForeground?.takeIf { it > 0 }?.let { hm(it) },
        sizes[g.pkg]?.takeIf { it > 0 }?.let { "%.0f MB".format(it / 1_048_576.0) },
    )
    return parts.joinToString(" · ").ifEmpty { null }
}

/** The app's data folder in Pulse's Files, opened at once. */
internal fun openDataFolder(c: Context, pkg: String) {
    val dir = "/storage/emulated/0/Android/data/$pkg"
    runCatching { c.startActivity(Intent(c, com.umutk.pulse.FilesActivity::class.java).putExtra("open_dir", dir).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private fun gridDpOf(size: Int): Int = when (size) { 0 -> 150; 2 -> 240; else -> 190 }

/** A small number card on the home page. */
@Composable
private fun StatCard(pal: Pal, modifier: Modifier, label: String, value: String) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(pal.card).padding(12.dp)) {
        Text(value, color = pal.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(label, color = pal.sub, fontSize = 12.sp, maxLines = 1)
    }
}

/** A section heading on the settings page. */
@Composable
private fun SectionTitle(pal: Pal, label: String) {
    Text(label, color = pal.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 22.dp, bottom = 8.dp))
}

/**
 * The size of a game on the phone: its program files, its data and its extra files (the OBB). It is worked out from the best source there is:
 * with root or Shizuku the folders of the game are counted (this also works for a game that is hidden, which the package manager no longer shows),
 * else the system's own count (needs the usage access), else the APK files (base and splits). The last good number is kept, and shown while a
 * game cannot be measured; a fresh one is made at most every twelve hours, so the library opens fast.
 */
private fun appSize(c: Context, pkg: String): Long {
    val p = prefs(c)
    val cached = p.getLong("size2_$pkg", 0L)
    val age = System.currentTimeMillis() - p.getLong("sizet2_$pkg", 0L)
    if (cached > 0 && age in 0..43_200_000L) return cached
    var best = 0L
    // the program files: the base APK and every split
    runCatching {
        @Suppress("DEPRECATION") val ai = c.packageManager.getApplicationInfo(pkg, android.content.pm.PackageManager.MATCH_UNINSTALLED_PACKAGES)
        var apk = java.io.File(ai.sourceDir).length()
        ai.splitSourceDirs?.forEach { apk += java.io.File(it).length() }
        best = maxOf(best, apk)
    }
    // the system's count: program, data and cache
    if (android.os.Build.VERSION.SDK_INT >= 26) runCatching {
        val ssm = c.getSystemService(Context.STORAGE_STATS_SERVICE) as android.app.usage.StorageStatsManager
        val st = ssm.queryStatsForPackage(android.os.storage.StorageManager.UUID_DEFAULT, pkg, android.os.Process.myUserHandle())
        best = maxOf(best, st.appBytes + st.dataBytes)
    }
    // root or Shizuku: the folders of the game, hidden or not (program, data, the OBB and the media folder)
    if (Privilege.mode != Privilege.Mode.None) runCatching {
        val out = Privilege.run(
            "du -sk /data/app/*/$pkg-* /data/app/$pkg-* /data/data/$pkg /data/user_de/0/$pkg /storage/emulated/0/Android/data/$pkg /storage/emulated/0/Android/obb/$pkg /storage/emulated/0/Android/media/$pkg 2>/dev/null " +
                "| awk '{ if (!seen[\$2]++) s += \$1 } END { print s * 1024 }'"
        ).text.lines().lastOrNull { it.isNotBlank() }?.trim()?.toDoubleOrNull()?.toLong() ?: 0L
        best = maxOf(best, out)
    }
    if (best > 0) { p.edit().putLong("size2_$pkg", best).putLong("sizet2_$pkg", System.currentTimeMillis()).apply(); return best }
    return cached
}

/** The library in the chosen order: name, the play time of the last years, or the size of the app. */
private fun sortGames(list: List<GameRow>, sort: Int, usage: Map<String, android.app.usage.UsageStats>, sizes: Map<String, Long>): List<GameRow> = when (sort) {
    1 -> list.sortedByDescending { usage[it.pkg]?.totalTimeInForeground ?: 0L }
    2 -> list.sortedByDescending { sizes[it.pkg] ?: 0L }
    else -> list
}

// ---- performance of a game ----------------------------------------------------------------------------------------------------------------------
/**
 * Per game: the performance mode (standard, performance, battery), the resolution scale (percent) and a frame-rate cap (0 = the game's own). They are set through
 * Android's own game manager in the root or Shizuku shell (`cmd game`), and again before each start from Game Hub. What a game takes of them is up to the game
 * and the phone: a game that does not support game modes ignores them.
 */
private fun tuneOf(c: Context, pkg: String) = Triple(prefs(c).getString("tm_$pkg", "performance") ?: "performance", prefs(c).getInt("td_$pkg", 100), prefs(c).getInt("tf_$pkg", 0))

private fun applyTune(c: Context, pkg: String): Boolean {
    val (mode, down, fps) = tuneOf(c, pkg)
    val cmds = if (mode == "standard" && down == 100 && fps == 0) listOf("cmd game reset $pkg")
    else listOf("cmd game set --mode $mode --downscale ${if (down >= 100) "disable" else "%.2f".format(java.util.Locale.US, down / 100f)} --fps ${if (fps <= 0) "disable" else fps} $pkg")
    return cmds.all { cmd ->
        val out = Privilege.run(cmd)
        out.code >= 0 && !Regex("(?i)error|exception|unknown|denied|not supported|unsupported").containsMatchIn(out.text)
    }
}

/** Before a start: the saved tuning of the game is set again, and the background apps are closed when that is switched on for the game. Needs root or Shizuku. */
private fun prepareGame(c: Context, pkg: String) {
    if (GameMenuService.enabled(c) && Compat.canOverlay(c)) GameMenuService.start(c)
    if (Privilege.mode == Privilege.Mode.None) return
    val (mode, down, fps) = tuneOf(c, pkg)
    if (mode != "standard" || down != 100 || fps != 0) applyTune(c, pkg)
    if (prefs(c).getBoolean("tb_$pkg", false)) Privilege.run("am kill-all")
    if (applyProfile(c, pkg)) GameRehideService.start(c)
}

// ---- the profile of a game: brightness, volume, do not disturb and the network, set when it starts and put back when it closes ----
private fun profileOf(c: Context, pkg: String) = listOf(prefs(c).getInt("pb_$pkg", -1), prefs(c).getInt("pv_$pkg", -1), if (prefs(c).getBoolean("pd_$pkg", false)) 1 else 0, when (prefs(c).getString("pn_$pkg", "")) { "wifi" -> 1; "mobile" -> 2; else -> 0 })

/** Sets the profile of [pkg]; what each value was is kept first. False when the game has no profile. */
private fun applyProfile(c: Context, pkg: String): Boolean {
    val (b, v, d, n) = profileOf(c, pkg)
    if (b < 0 && v < 0 && d == 0 && n == 0) return false
    val p = prefs(c).edit()
    val am = c.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
    if (v >= 0) {
        p.putInt("old_v_$pkg", am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC))
        runCatching { am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, (am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC) * v / 100).coerceAtLeast(0), 0) }
    }
    if (Privilege.mode != Privilege.Mode.None) {
        if (b >= 0) {
            p.putString("old_b_$pkg", Privilege.run("settings get system screen_brightness").text.trim()).putString("old_bm_$pkg", Privilege.run("settings get system screen_brightness_mode").text.trim())
            Privilege.run("settings put system screen_brightness_mode 0; settings put system screen_brightness ${(255 * b / 100).coerceIn(1, 255)}")
        }
        if (d == 1) {
            p.putInt("old_d_$pkg", (c.getSystemService(android.app.NotificationManager::class.java)).currentInterruptionFilter)
            Privilege.run("cmd notification set_dnd on")
        }
        if (n != 0) {
            p.putString("old_md_$pkg", Privilege.run("settings get global mobile_data").text.trim()).putString("old_wf_$pkg", Privilege.run("settings get global wifi_on").text.trim())
            Privilege.run(if (n == 1) "svc data disable" else "svc wifi disable")
        }
    }
    p.putStringSet("profileOn", (prefs(c).getStringSet("profileOn", emptySet()) ?: emptySet()) + pkg).apply()
    return true
}

/** Puts back what [applyProfile] changed. */
private fun revertProfile(c: Context, pkg: String) {
    val sp = prefs(c)
    val (b, v, d, n) = profileOf(c, pkg)
    val am = c.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
    if (v >= 0 && sp.contains("old_v_$pkg")) runCatching { am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, sp.getInt("old_v_$pkg", 0), 0) }
    if (Privilege.mode != Privilege.Mode.None) {
        if (b >= 0) {
            sp.getString("old_b_$pkg", null)?.takeIf { it.isNotEmpty() && it != "null" }?.let { Privilege.run("settings put system screen_brightness $it") }
            sp.getString("old_bm_$pkg", null)?.takeIf { it.isNotEmpty() && it != "null" }?.let { Privilege.run("settings put system screen_brightness_mode $it") }
        }
        if (d == 1 && sp.getInt("old_d_$pkg", android.app.NotificationManager.INTERRUPTION_FILTER_ALL) == android.app.NotificationManager.INTERRUPTION_FILTER_ALL) Privilege.run("cmd notification set_dnd off")
        if (n == 1 && sp.getString("old_md_$pkg", "1") != "0") Privilege.run("svc data enable")
        if (n == 2 && sp.getString("old_wf_$pkg", "1") != "0") Privilege.run("svc wifi enable")
    }
    sp.edit().putStringSet("profileOn", (sp.getStringSet("profileOn", emptySet()) ?: emptySet()) - pkg).apply()
}

@Composable
private fun GameProfile(pal: Pal, pkg: String, can: Boolean) {
    val ctx = LocalContext.current
    var b by remember(pkg) { mutableStateOf(prefs(ctx).getInt("pb_$pkg", -1)) }
    var v by remember(pkg) { mutableStateOf(prefs(ctx).getInt("pv_$pkg", -1)) }
    var d by remember(pkg) { mutableStateOf(prefs(ctx).getBoolean("pd_$pkg", false)) }
    var n by remember(pkg) { mutableStateOf(prefs(ctx).getString("pn_$pkg", "") ?: "") }
    SectionTitle(pal, tr("Profile", "Profil"))
    Text(tr("Brightness", "Parlaklık"), color = pal.text, fontSize = 14.sp, modifier = Modifier.padding(bottom = 4.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(-1 to tr("As is", "Aynı"), 30 to "30%", 60 to "60%", 100 to "100%").forEach { (k, l) -> Chip(pal, if (b == k) "● $l" else l) { if (can || k < 0) { b = k; prefs(ctx).edit().putInt("pb_$pkg", k).apply() } } }
    }
    Text(tr("Volume", "Ses"), color = pal.text, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(-1 to tr("As is", "Aynı"), 0 to tr("Mute", "Sessiz"), 50 to "50%", 100 to "100%").forEach { (k, l) -> Chip(pal, if (v == k) "● $l" else l) { v = k; prefs(ctx).edit().putInt("pv_$pkg", k).apply() } }
    }
    SettingRow(pal, tr("Do not disturb while playing", "Oynarken rahatsız etme"), d, can) { on -> d = on; prefs(ctx).edit().putBoolean("pd_$pkg", on).apply() }
    Text(tr("Network", "Ağ"), color = pal.text, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp, bottom = 4.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("" to tr("As is", "Aynı"), "wifi" to tr("Wi-Fi only", "Yalnız Wi-Fi"), "mobile" to tr("Mobile only", "Yalnız mobil")).forEach { (k, l) -> Chip(pal, if (n == k) "● $l" else l) { if (can || k.isEmpty()) { n = k; prefs(ctx).edit().putString("pn_$pkg", k).apply() } } }
    }
}

internal fun usageAllowed(c: Context): Boolean = runCatching {
    val ops = c.getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
    ops.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), c.packageName) == android.app.AppOpsManager.MODE_ALLOWED
}.getOrDefault(false)

@Composable
private fun GamePerformance(pal: Pal, pkg: String, can: Boolean) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember(pkg) { mutableStateOf(tuneOf(ctx, pkg).first) }
    var down by remember(pkg) { mutableStateOf(tuneOf(ctx, pkg).second) }
    var fps by remember(pkg) { mutableStateOf(tuneOf(ctx, pkg).third) }
    var boost by remember(pkg) { mutableStateOf(prefs(ctx).getBoolean("tb_$pkg", false)) }
    fun apply() {
        prefs(ctx).edit().putString("tm_$pkg", mode).putInt("td_$pkg", down).putInt("tf_$pkg", fps).apply()
        scope.launch(Dispatchers.IO) {
            val ok = applyTune(ctx, pkg)
            if (!ok) withContext(Dispatchers.Main) { toast(ctx, tr("The phone did not take this setting", "Telefon bu ayarı kabul etmedi")) }
        }
    }
    SectionTitle(pal, tr("Performance", "Performans"))
    if (!can) Text(tr("Needs root or Shizuku", "Root ya da Shizuku gerekir"), color = pal.sub, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("standard" to tr("Standard", "Standart"), "performance" to tr("Performance", "Performans"), "battery" to tr("Battery", "Pil")).forEach { (k, label) ->
            Chip(pal, if (mode == k) "● $label" else label) { if (can) { mode = k; apply() } }
        }
    }
    Text(tr("Resolution", "Çözünürlük"), color = pal.text, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(100, 85, 70, 50).forEach { v ->
            Chip(pal, if (down == v) "● $v%" else "$v%") { if (can) { down = v; apply() } }
        }
    }
    Text("FPS", color = pal.text, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0, 30, 60, 90, 120).forEach { v ->
            val label = if (v == 0) tr("Game's own", "Oyunun") else "$v"
            Chip(pal, if (fps == v) "● $label" else label) { if (can) { fps = v; apply() } }
        }
    }
    SettingRow(pal, tr("Close background apps before play", "Oynamadan önce arka plan uygulamalarını kapat"), boost, can) { on ->
        boost = on; prefs(ctx).edit().putBoolean("tb_$pkg", on).apply()
    }
}

/** The time played on each of the last [days] days, oldest first (milliseconds). */
private fun dailyUsage(c: Context, pkg: String, days: Int): List<Long> = runCatching {
    val usm = c.getSystemService(Context.USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager
    val fmt = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US)
    val end = System.currentTimeMillis()
    val per = HashMap<String, Long>()
    usm.queryUsageStats(android.app.usage.UsageStatsManager.INTERVAL_DAILY, end - days * 86_400_000L, end).filter { it.packageName == pkg }.forEach { u ->
        val k = fmt.format(java.util.Date(u.firstTimeStamp)); per[k] = (per[k] ?: 0L) + u.totalTimeInForeground
    }
    (days - 1 downTo 0).map { per[fmt.format(java.util.Date(end - it * 86_400_000L))] ?: 0L }
}.getOrDefault(List(days) { 0L })

/** The last 30 days as bars, and the goal for the week: a number of hours the person sets, with how far this week has got. */
@Composable
internal fun GameHistory(pal: Pal, pkg: String) {
    val ctx = LocalContext.current
    val daily by produceState(List(30) { 0L }, pkg) { value = withContext(Dispatchers.IO) { dailyUsage(ctx, pkg, 30) } }
    var goal by remember(pkg) { mutableStateOf(prefs(ctx).getInt("gw_$pkg", 0)) }
    val week = daily.takeLast(7).sum()
    SectionTitle(pal, tr("Last 30 days", "Son 30 gün"))
    val max = (daily.maxOrNull() ?: 0L).coerceAtLeast(60_000L)
    Canvas(Modifier.fillMaxWidth().height(90.dp).clip(RoundedCornerShape(12.dp)).background(pal.card)) {
        val bw = size.width / (daily.size * 1.5f)
        daily.forEachIndexed { i, t ->
            val h = (size.height - 16f) * (t.toFloat() / max)
            drawRect(if (i == daily.lastIndex) pal.accent else pal.accent.copy(alpha = .55f), topLeft = Offset(i * bw * 1.5f + bw * .5f, size.height - 8f - h), size = Size(bw, h.coerceAtLeast(if (t > 0) 3f else 1f)))
        }
    }
    Text(tr("Most in a day", "Bir günde en çok") + ": " + hm(max.takeIf { daily.any { it > 0 } } ?: 0L), color = pal.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
    SectionTitle(pal, tr("Weekly goal", "Haftalık hedef"))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0 to tr("None", "Yok"), 2 to "2 " + tr("h", "sa"), 5 to "5 " + tr("h", "sa"), 10 to "10 " + tr("h", "sa"), 20 to "20 " + tr("h", "sa")).forEach { (k, l) ->
            Chip(pal, if (goal == k) "● $l" else l) { goal = k; prefs(ctx).edit().putInt("gw_$pkg", k).apply() }
        }
    }
    if (goal > 0) {
        val frac = (week / (goal * 3_600_000f)).coerceIn(0f, 1f)
        Box(Modifier.fillMaxWidth().padding(top = 10.dp).height(10.dp).clip(RoundedCornerShape(5.dp)).background(pal.card)) { Box(Modifier.fillMaxWidth(frac).height(10.dp).background(pal.accent)) }
        Text(hm(week) + " / $goal " + tr("h", "sa") + if (frac >= 1f) "  ✓" else "", color = if (frac >= 1f) pal.accent else pal.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

/** Marks for the time played (Pulse's own, since the game reports none), and the days played in the last 30. */
@Composable
internal fun GameMilestones(pal: Pal, pkg: String, total: Long) {
    val ctx = LocalContext.current
    val days by produceState(0, pkg) { value = withContext(Dispatchers.IO) { daysPlayed(ctx, pkg, 30) } }
    val marks = listOf(1, 5, 10, 25, 50, 100, 250, 500)
    val hours = total / 3_600_000.0
    val got = marks.count { hours >= it }
    SectionTitle(pal, tr("Achievements", "Başarımlar") + "  $got/${marks.size}")
    marks.chunked(4).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { m ->
                val on = hours >= m
                Box(Modifier.weight(1f).clip(RoundedCornerShape(pal.radius.coerceAtLeast(6.dp))).background(if (on) pal.accent else pal.card).padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (on) { FluentIcon("check", pal.bg, 14.dp); Spacer(Modifier.width(4.dp)) }
                        Text("$m " + tr("h", "sa"), color = if (on) pal.bg else pal.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
    Text(tr("Days played in the last 30", "Son 30 günde oynanan gün") + ": $days", color = pal.sub, fontSize = 13.sp)
}

private fun daysPlayed(c: Context, pkg: String, days: Int): Int = runCatching {
    val usm = c.getSystemService(Context.USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager
    val end = System.currentTimeMillis()
    usm.queryUsageStats(android.app.usage.UsageStatsManager.INTERVAL_DAILY, end - days * 86_400_000L, end).count { it.packageName == pkg && it.totalTimeInForeground > 0 }
}.getOrDefault(0)

// ---- the menu over a game ----------------------------------------------------------------------------------------------------------------------
/**
 * While a game of the library is on the screen, a small tab sits on the right edge; a tap opens a panel over the game: the battery, the heat and the free memory,
 * do not disturb, the performance mode, a screenshot and closing the background apps. It looks at the foreground app every few seconds (usage access) and draws over
 * other apps; the actions use root or Shizuku.
 */
/** After a restart or an update the in-game menu waits for games again, so its button is over the first game without opening Game Hub. */
class GameMenuBoot : android.content.BroadcastReceiver() {
    override fun onReceive(c: Context, i: android.content.Intent?) {
        if (GameMenuService.enabled(c) && Compat.canOverlay(c) && usageAllowed(c)) GameMenuService.start(c)
    }
}

class GameMenuService : android.app.Service() {
    companion object {
        private const val CHANNEL = "game_menu4"
        private const val ACTION_MENU = "com.umutk.pulse.gamehub.MENU"
        fun enabled(c: Context) = prefs(c).getBoolean("menu", true)
        fun start(c: Context) { runCatching { val i = android.content.Intent(c, GameMenuService::class.java)
            // plainly while Pulse is on the screen: started as a foreground service it must answer within seconds, and one switched off again at once took Pulse down with it
            runCatching { c.startService(i) }.onFailure { if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) } } }
        fun stop(c: Context) { c.stopService(android.content.Intent(c, GameMenuService::class.java)) }
        /** True while the service runs (it stops itself when no game has been in front for a while). */
        @Volatile var running = false
        /** An accessibility service of Pulse is up to see a game come to the front, so the menu need not keep watching by itself. */
        fun watcherUp(): Boolean = com.umutk.pulse.extras.cts.CircleToSearchAccessibilityService.instance != null
        /** Called by Pulse's accessibility service when an app comes to the front: a known game starts the menu again. Cheap (one prefs read). */
        fun wake(c: Context, pkg: String?) {
            if (running || pkg == null || pkg == c.packageName) return
            val gs = prefs(c).getStringSet("menuGames", null) ?: return
            if (pkg in gs && enabled(c) && Compat.canOverlay(c)) start(c)
        }
    }

    private val h = android.os.Handler(android.os.Looper.getMainLooper())
    private lateinit var wm: android.view.WindowManager
    private var handle: android.view.View? = null
    private var panel: android.view.View? = null
    private var shown: String? = null
    private var fg: String? = null
    private var lastTs = 0L
    private var nullStreak = 0
    private var games = emptySet<String>()
    private var gamesAt = 0L
    private var lastGameAt = android.os.SystemClock.elapsedRealtime()
    private val poll = object : Runnable {
        override fun run() {
            val now = android.os.SystemClock.elapsedRealtime()
            val pm = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
            // screen off: nothing to watch, so no usage look-up and a long wait (it ran every 2.5 s all day)
            if (!pm.isInteractive) { h.postDelayed(this, 30_000); return }
            runCatching { check() }
            if (shown != null) lastGameAt = now
            runCatching { idleCheck(now) }
            // no game for 2 minutes and Pulse's accessibility service is there to start it again when a game opens: the service ends
            // (it was kept for hours, waking every few seconds; now it comes back only with a game)
            if (shown == null && now - lastGameAt > 2 * 60_000L && watcherUp()) { stopSelf(); return }
            // no game on the screen: it keeps waiting (slower), so the button comes up by itself when a game opens
            h.postDelayed(this, if (shown != null) 2500 else if (now - lastGameAt > 10 * 60_000L) 8000 else 4000)
        }
    }
    // the frame counter, the recording and the warnings
    private var fpsView: android.widget.TextView? = null
    private var fpsLayer: String? = null
    private var fpsBusy = false
    private var recordingSince = 0L
    private var warnHeatAt = 0L
    private var warnBatAt = 0L
    private val fpsPoll = object : Runnable {
        override fun run() {
            val pkg = shown
            if (pkg != null && fpsView != null && !fpsBusy) {
                fpsBusy = true
                Thread {
                    val fps = runCatching { measureFps(pkg) }.getOrNull()
                    h.post { fpsView?.text = if (fps == null) "FPS –" else "FPS $fps"; fpsBusy = false }
                }.start()
            }
            if (fpsView != null) h.postDelayed(this, 1000)
        }
    }

    /** The frame rate of the game's window from SurfaceFlinger (root or Shizuku): the frames shown in the last second. Null when the window cannot be found. */
    private fun measureFps(pkg: String): Int? {
        var layer = fpsLayer
        if (layer == null) {
            val list = Privilege.run("dumpsys SurfaceFlinger --list").text.lines()
            layer = list.firstOrNull { it.contains(pkg) && it.contains("SurfaceView") } ?: list.firstOrNull { it.contains(pkg) && !it.contains("Background") } ?: return null
            fpsLayer = layer.trim()
        }
        val rows = Privilege.run("dumpsys SurfaceFlinger --latency '$layer'").text.lines().drop(1).mapNotNull { l -> l.trim().split(Regex("\\s+")).getOrNull(1)?.toLongOrNull() }.filter { it > 0 && it < Long.MAX_VALUE / 2 }
        if (rows.size < 2) { fpsLayer = null; return null }
        val last = rows.max()
        return rows.count { it > last - 1_000_000_000L }
    }

    private fun showFps() {
        if (fpsView != null) return
        val d = resources.displayMetrics.density
        val v = android.widget.TextView(this).apply {
            text = "FPS …"; textSize = 13f; setTextColor(0xFF7CFC00.toInt()); setPadding((8 * d).toInt(), (3 * d).toInt(), (8 * d).toInt(), (3 * d).toInt())
            background = android.graphics.drawable.GradientDrawable().apply { setColor(0x99000000.toInt()); cornerRadius = 8 * d }
        }
        val l = android.view.WindowManager.LayoutParams(-2, -2, android.view.WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, android.graphics.PixelFormat.TRANSLUCENT)
            .apply { gravity = android.view.Gravity.TOP or android.view.Gravity.START; x = (8 * d).toInt(); y = (8 * d).toInt() }
        if (runCatching { wm.addView(v, l) }.isSuccess) { fpsView = v; h.post(fpsPoll) }
    }

    private fun hideFps() { fpsView?.let { v -> runCatching { wm.removeView(v) } }; fpsView = null; fpsLayer = null }

    /** A warning, at most every ten minutes each: the phone is hot, or the battery is low and not charging. */
    private fun warn() {
        val bat = registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED)) ?: return
        val temp = bat.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
        val pct = 100 * bat.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, 0) / bat.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val charging = bat.getIntExtra(android.os.BatteryManager.EXTRA_PLUGGED, 0) != 0
        val now = android.os.SystemClock.elapsedRealtime()
        if (temp >= 43f && now - warnHeatAt > 600_000L) { warnHeatAt = now; toast(this, tr("The phone is hot", "Telefon ısındı") + ": %.1f \u00B0C".format(temp)) }
        if (pct <= 15 && !charging && now - warnBatAt > 600_000L) { warnBatAt = now; toast(this, tr("Battery is low", "Pil azaldı") + ": $pct%") }
    }

    override fun onBind(i: android.content.Intent?): android.os.IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true
        val nm = getSystemService(android.app.NotificationManager::class.java)
        // a visible notification (the old channel was "minimum", which most phones fold away so it looked like none): the game's name and a Menu button
        // the menu is the button over the game; the notification Android asks for is kept folded away (minimum importance)
        if (Build.VERSION.SDK_INT >= 26) { runCatching { listOf("game_menu", "game_menu2", "game_menu3").forEach { nm.deleteNotificationChannel(it) } }; runCatching { nm.createNotificationChannel(android.app.NotificationChannel(CHANNEL, "Game Hub", android.app.NotificationManager.IMPORTANCE_NONE).apply { setShowBadge(false); setSound(null, null) }) }.onFailure { nm.createNotificationChannel(com.umutk.pulse.QuietChannel(CHANNEL, "Game Hub", android.app.NotificationManager.IMPORTANCE_MIN)) } }
        runCatching { if (Build.VERSION.SDK_INT >= 34) startForeground(22, note(null), android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(22, note(null)) }
        if (!Compat.canOverlay(this)) { stopSelf(); return }
        wm = getSystemService(android.view.WindowManager::class.java)
        Thread { if (Privilege.mode == Privilege.Mode.None) runCatching { Privilege.detect() } }.start()
        h.post(poll)
    }

    override fun onStartCommand(i: android.content.Intent?, f: Int, id: Int): Int {
        // the notification's Menu button: the panel opens over the game on the screen (or closes when it is open)
        if (i?.action == ACTION_MENU) h.post { shown?.let { pkg -> runCatching { togglePanel(pkg) }.onFailure { android.util.Log.e("GameMenu", "panel", it) } } }
        return START_STICKY
    }

    private fun note(pkg: String?): android.app.Notification {
        return androidx.core.app.NotificationCompat.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("Game Hub").setContentText(tr("In-game menu", "Oyun içi menü"))
            .setOngoing(true).setSilent(true).setShowWhen(false).setPriority(androidx.core.app.NotificationCompat.PRIORITY_MIN).build()
    }

    override fun onDestroy() { running = false; h.removeCallbacksAndMessages(null); hide(); super.onDestroy() }

    private fun check() {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? android.app.usage.UsageStatsManager ?: return
        val now = System.currentTimeMillis()
        val ev = usm.queryEvents(maxOf(lastTs, now - 20_000L), now) ?: return
        val e = android.app.usage.UsageEvents.Event()
        while (ev.hasNextEvent()) {
            ev.getNextEvent(e)
            lastTs = maxOf(lastTs, e.timeStamp + 1)
            // only another app coming to the front ends the game: a pause of the game alone (the notification shade, a system
            // dialog, an ad, the game's own activities) sent "background" and the button came and went
            if (e.eventType == android.app.usage.UsageEvents.Event.MOVE_TO_FOREGROUND && e.packageName != packageName && e.packageName != "com.android.systemui") fg = e.packageName
            // Pulse's own screens: the launcher or Game Hub in front ends the game (the home screen, a game swiped out of the recents); Circle to Search and the like
            // opened over the game do not (the handle stays, the game is only paused behind them)
            else if (e.eventType == android.app.usage.UsageEvents.Event.MOVE_TO_FOREGROUND && e.packageName == packageName && e.className.orEmpty().let { it.contains("Launcher") || it.contains("GameHub") }) fg = packageName
            if (e.eventType == android.app.usage.UsageEvents.Event.SCREEN_NON_INTERACTIVE) fg = null
        }
        if (now - gamesAt > 60_000L) {
            games = loadGames(this).map { it.pkg }.toSet(); gamesAt = now
            if (prefs(this).getStringSet("menuGames", null) != games) prefs(this).edit().putStringSet("menuGames", games).apply()
        }
        val g = fg?.takeIf { it in games }
        if (g == null) { if (++nullStreak >= 2) hide() } else { nullStreak = 0; if (shown != g) show(g); warn() }
    }

    /** The side of the screen the handle sits on (true = right) and its height from the middle, in pixels; both are remembered. */
    private fun onRight() = prefs(this).getBoolean("menuRight", true)
    private fun handleY() = prefs(this).getInt("menuY", 0)

    private fun lp(w: Int, hgt: Int, x: Int = 0, y: Int = 0) = android.view.WindowManager.LayoutParams(w, hgt, android.view.WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or android.view.WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH, android.graphics.PixelFormat.TRANSLUCENT).apply {
        gravity = (if (onRight()) android.view.Gravity.END else android.view.Gravity.START) or android.view.Gravity.CENTER_VERTICAL; this.x = x; this.y = y
    }

    /** How long the button is held before the screen cover comes up, in ms (0: holding does nothing). */
    private fun holdMs() = prefs(this).getInt("coverHoldMs", 800)
    /** Seconds before the handle turns invisible (0: always shown). */
    private fun hideSecs() = prefs(this).getInt("menuHideSecs", 5)

    private fun show(pkg: String) {
        hide()
        shown = pkg
        val d = resources.displayMetrics.density
        val size = (28 * d).toInt()
        // a taller strip: easy to catch with a thumb that pulls in from the edge
        val tall = (140 * d).toInt()
        // the handle: a line leaning on the screen's edge (a wider strip around it takes the touch); it slides along the edge, a pull or a tap opens the panel,
        // and after the seconds set in the settings it turns fully invisible (still there to touch)
        val line = android.view.View(this).apply {
            background = android.graphics.drawable.GradientDrawable().apply { setColor(0xEEFFFFFF.toInt()); cornerRadius = 3 * d; setStroke((1 * d).toInt(), 0xFF000000.toInt()) }
        }
        val v = android.widget.FrameLayout(this).apply {
            addView(line, android.widget.FrameLayout.LayoutParams((5 * d).toInt(), (52 * d).toInt(), (if (onRight()) android.view.Gravity.END else android.view.Gravity.START) or android.view.Gravity.CENTER_VERTICAL).apply { marginEnd = (2 * d).toInt(); marginStart = (2 * d).toInt() })
        }
        fadeOut = Runnable { if (panel == null) v.animate().alpha(0f).setDuration(450).start() }
        fun scheduleFade() { h.removeCallbacks(fadeOut); val s = hideSecs(); if (s > 0) h.postDelayed(fadeOut, s * 1000L) }
        scheduleFade()
        // a tap opens the menu; a drag moves it anywhere and it settles on the nearer side; held, the screen cover comes up
        var downX = 0f; var downY = 0f; var startY = 0; var moved = false; var held = false
        val hold = Runnable {
            if (!moved) {
                held = true
                runCatching { (getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator)?.let { vb -> if (Build.VERSION.SDK_INT >= 26) vb.vibrate(android.os.VibrationEffect.createOneShot(30, 120)) } }
                closePanel(); showCover()
            }
        }
        v.setOnTouchListener { view, ev ->
            val l = view.layoutParams as android.view.WindowManager.LayoutParams
            val w = resources.displayMetrics.widthPixels
            when (ev.actionMasked) {
                // a touch anywhere in the game (the button watches outside touches): the game is in use, the idle cover waits
                android.view.MotionEvent.ACTION_OUTSIDE -> { lastTouchAt = android.os.SystemClock.elapsedRealtime(); false }
                android.view.MotionEvent.ACTION_DOWN -> {
                    lastTouchAt = android.os.SystemClock.elapsedRealtime()
                    downX = ev.rawX; downY = ev.rawY; startY = l.y; moved = false; held = false
                    h.removeCallbacks(hold); if (holdMs() > 0) h.postDelayed(hold, holdMs().toLong())
                    view.animate().alpha(1f).setDuration(120).start(); scheduleFade(); true
                }
                android.view.MotionEvent.ACTION_MOVE -> {
                    if (Math.abs(ev.rawX - downX) > 10 * d || Math.abs(ev.rawY - downY) > 10 * d) { if (!moved) { moved = true; h.removeCallbacks(hold); closePanel() } }
                    if (moved && !held) {
                        // pulled away from the edge: the panel opens; along the edge: the handle slides up and down
                        val pull = if (onRight()) downX - ev.rawX else ev.rawX - downX
                        if (pull > 18 * d && Math.abs(ev.rawY - downY) < pull) { if (panel == null) runCatching { openPanel(pkg) }; held = true; return@setOnTouchListener true }
                        l.y = startY + (ev.rawY - downY).toInt()
                        runCatching { wm.updateViewLayout(view, l) }
                    }
                    true
                }
                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                    h.removeCallbacks(hold)
                    if (held) { /* the cover or the panel is up */ }
                    else if (!moved) { if (ev.actionMasked == android.view.MotionEvent.ACTION_UP) runCatching { togglePanel(pkg) }.onFailure { android.util.Log.e("GameMenu", "panel", it); closePanel() } }
                    else {
                        val half = resources.displayMetrics.heightPixels / 2 - tall / 2
                        prefs(this).edit().putInt("menuY", l.y.coerceIn(-half, half)).apply()
                    }
                    true
                }
                else -> false
            }
        }
        if (runCatching { wm.addView(v, lp(size, tall, 0, handleY())) }.isSuccess) handle = v
        if (prefs(this).getBoolean("menuFps", false)) showFps()
    }

    private fun hide() {
        closePanel(); hideFps(); hideCover()
        handle?.let { v -> runCatching { wm.removeView(v) } }
        handle = null; shown = null
    }

    /** The panel slides back into the edge it came from, then its window goes. */
    private fun closePanel() {
        panel?.let { v ->
            panelClosedAt = android.os.SystemClock.uptimeMillis()
            val dx = (if (onRight()) 1 else -1) * (v.width.takeIf { it > 0 } ?: (300 * resources.displayMetrics.density).toInt()).toFloat()
            v.animate().cancel()
            v.animate().translationX(dx).alpha(0f).setDuration(170).setInterpolator(android.view.animation.AccelerateInterpolator())
                .withEndAction { runCatching { wm.removeView(v) } }.start()
            // if the animation never ends (the view left the screen first), the window still goes
            h.postDelayed({ if (v.isAttachedToWindow && panel !== v) runCatching { wm.removeView(v) } }, 400)
        }
        panel = null; h.removeCallbacks(fadeOut); h.postDelayed(fadeOut, 10_000L)
    }
    /** When the panel last closed: a tap on the line closes it through the panel's outside touch first, and must not open it again at once. */
    private var panelClosedAt = 0L
    /** Fades the handle out (set in show for the handle of the moment). */
    private var fadeOut: Runnable = Runnable {}

    private fun togglePanel(pkg: String) { if (panel != null) closePanel() else if (android.os.SystemClock.uptimeMillis() - panelClosedAt > 400) openPanel(pkg) }

    private fun sh(cmd: String, done: (Privilege.Out) -> Unit = {}) { Thread { val o = Privilege.run(cmd); h.post { done(o) } }.start() }

    /** A Fluent icon (the 24 px outlines of FluentPaths) drawn as a plain view for the overlay. */
    private class GlyphView(c: Context, key: String, var tint: Int) : android.view.View(c) {
        private val paths = (com.umutk.pulse.FluentPaths.map[key] ?: emptyList()).mapNotNull { runCatching { androidx.compose.ui.graphics.vector.PathParser().parsePathString(it).toPath().asAndroidPath() }.getOrNull() }
        private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { style = android.graphics.Paint.Style.FILL }
        override fun onDraw(canvas: android.graphics.Canvas) {
            paint.color = tint
            val sc = minOf(width, height) / 24f
            canvas.save(); canvas.translate((width - 24 * sc) / 2f, (height - 24 * sc) / 2f); canvas.scale(sc, sc)
            paths.forEach { canvas.drawPath(it, paint) }
            canvas.restore()
        }
    }

    private var cover: android.view.View? = null
    /** The Pulse screen cover was opened by the game menu (so its closing restarts the idle wait). */
    private var standByOurs = false
    private var lastTouchAt = android.os.SystemClock.elapsedRealtime()

    /** Seconds without a touch in a game before the screen cover comes up (0: never, the default: a touch in the game is not always seen
     *  by the overlay, so the cover came up by itself in the middle of a game). */
    private fun idleSecs() = prefs(this).getInt("coverIdle2", 0)

    private fun idleCheck(now: Long) {
        // the cover was closed (double tap): the wait starts again from now
        if (standByOurs && !com.umutk.pulse.features.StandBy.showing) { standByOurs = false; lastTouchAt = now }
        val secs = idleSecs()
        if (shown == null || secs <= 0 || cover != null || standByOurs || panel != null) { if (shown == null) lastTouchAt = now; return }
        if (now - lastTouchAt > secs * 1000L) showCover()
    }

    /** The screen cover: the whole screen turns black (saves an OLED screen's power) and ignores touches; a double tap takes it off. */
    private fun showCover() {
        if (cover != null || standByOurs) return
        // the real Pulse screen cover (clock, music, neofetch … as chosen in Settings > Screen cover); the plain black one only when it cannot open
        if (prefs(this).getBoolean("coverReal", true) && runCatching { com.umutk.pulse.features.StandBy.show(this) }.getOrDefault(false)) { standByOurs = true; return }
        val d = resources.displayMetrics.density
        val hint = android.widget.TextView(this).apply { text = tr("Double tap to turn the screen back on", "Ekranı geri açmak için çift dokun"); setTextColor(0x55FFFFFF); textSize = 12f; gravity = android.view.Gravity.CENTER }
        val box = android.widget.FrameLayout(this).apply { setBackgroundColor(0xFF000000.toInt()); addView(hint, android.widget.FrameLayout.LayoutParams(-1, -1)) }
        val gd = android.view.GestureDetector(this, object : android.view.GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: android.view.MotionEvent) = true
            override fun onDoubleTap(e: android.view.MotionEvent): Boolean { hideCover(); return true }
        })
        box.setOnTouchListener { _, ev -> gd.onTouchEvent(ev); true }
        hint.postDelayed({ hint.animate().alpha(0f).setDuration(600).start() }, 3000)
        val l = android.view.WindowManager.LayoutParams(-1, -1, android.view.WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, android.graphics.PixelFormat.OPAQUE)
        if (runCatching { wm.addView(box, l) }.isSuccess) cover = box
        handle?.visibility = android.view.View.INVISIBLE
    }

    private fun hideCover() {
        cover?.let { v -> runCatching { wm.removeView(v) } }; cover = null; handle?.visibility = android.view.View.VISIBLE
        if (standByOurs) { runCatching { com.umutk.pulse.features.StandBy.hide(this) }; standByOurs = false }
        lastTouchAt = android.os.SystemClock.elapsedRealtime()
    }

    private fun openPanel(pkg: String) {
        val d = resources.displayMetrics.density
        fun px(v: Int) = (v * d).toInt()
        val white = 0xFFFFFFFF.toInt(); val dim = 0xFFB0B0B0.toInt(); val tile = 0xFF262628.toInt(); val accent = 0xFF4CC2FF.toInt()
        val col = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(px(12), px(12), px(12), px(12))
            background = android.graphics.drawable.GradientDrawable().apply { setColor(0xFF000000.toInt()); cornerRadius = 20 * d; setStroke((1 * d).toInt(), 0xFF2A2A2A.toInt()) }
        }
        fun label(t: String, size: Float, c: Int = white) = android.widget.TextView(this).apply { text = t; textSize = size; setTextColor(c) }
        fun round(c: Int, r: Float = 14f) = android.graphics.drawable.GradientDrawable().apply { setColor(c); cornerRadius = r * d }
        /** A square tile: an icon over a short caption; [on] tints it with the accent. Returns the tile and lets the caller change both later. */
        class Tile(val box: android.widget.LinearLayout, val icon: GlyphView, val cap: android.widget.TextView) {
            fun set(text: String, active: Boolean) { cap.text = text; icon.tint = if (active) accent else white; icon.invalidate(); box.background = round(if (active) 0xFF1F3A4A.toInt() else tile) }
        }
        fun tile(key: String, text: String, active: Boolean = false, on: () -> Unit): Tile {
            val g = GlyphView(this, key, white).apply { layoutParams = android.widget.LinearLayout.LayoutParams(px(26), px(26)) }
            val cap = label(text, 11f, dim).apply { gravity = android.view.Gravity.CENTER; maxLines = 2; setPadding(0, px(4), 0, 0) }
            val b = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.VERTICAL; gravity = android.view.Gravity.CENTER
                setPadding(px(4), px(10), px(4), px(8))
                layoutParams = android.widget.LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(px(3), px(3), px(3), px(3)) }
                addView(g); addView(cap); setOnClickListener { on() }
            }
            return Tile(b, g, cap).also { it.set(text, active) }
        }
        fun rowOf(vararg t: Tile) { col.addView(android.widget.LinearLayout(this).apply { orientation = android.widget.LinearLayout.HORIZONTAL; t.forEach { addView(it.box) } }) }

        // the title and the phone's state, as small chips
        val name = runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
        col.addView(label(name, 16f).apply { setPadding(px(4), 0, px(4), px(6)); maxLines = 1 })
        val bat = registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
        val pct = bat?.let { 100 * it.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, 0) / it.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1) } ?: 0
        val temp = (bat?.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
        val mi = android.app.ActivityManager.MemoryInfo().also { (getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager).getMemoryInfo(it) }
        val chips = android.widget.LinearLayout(this).apply { orientation = android.widget.LinearLayout.HORIZONTAL }
        fun chip(key: String, t: String, warn: Boolean) {
            val r = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(px(8), px(5), px(8), px(5)); background = round(0xFF1C1C1E.toInt(), 10f)
                layoutParams = android.widget.LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(px(3), 0, px(3), px(4)) }
            }
            r.addView(GlyphView(this, key, if (warn) 0xFFFF6E6E.toInt() else dim).apply { layoutParams = android.widget.LinearLayout.LayoutParams(px(16), px(16)) })
            r.addView(label(t, 12f, if (warn) 0xFFFF6E6E.toInt() else dim).apply { setPadding(px(4), 0, 0, 0); maxLines = 1 })
            chips.addView(r)
        }
        chip("battery", "$pct%", pct <= 15)
        chip("thermal", "%.0f\u00B0".format(temp), temp >= 43f)
        chip("memory", "%.1f GB".format(mi.availMem / 1_073_741_824.0), false)
        col.addView(chips)

        // the performance mode: three icon tiles
        val cur = tuneOf(this, pkg).first
        fun mode(k: String, key: String, t: String) = tile(key, t, cur == k) {
            prefs(this).edit().putString("tm_$pkg", k).apply()
            sh("cmd game mode $k $pkg") { o -> toast(this, if (o.code >= 0 && !Regex("(?i)error|exception|unknown|denied").containsMatchIn(o.text)) t else tr("The phone did not take this setting", "Telefon bu ayarı kabul etmedi")); closePanel() }
        }
        rowOf(mode("standard", "settings", tr("Standard", "Standart")), mode("performance", "speed", tr("Performance", "Performans")), mode("battery", "battery", tr("Battery", "Pil")))

        // do not disturb, the frame counter, the rotation
        val dndOn = { getSystemService(android.app.NotificationManager::class.java).currentInterruptionFilter != android.app.NotificationManager.INTERRUPTION_FILTER_ALL }
        lateinit var dnd: Tile
        dnd = tile("notifications", "DND", dndOn()) { sh("cmd notification set_dnd ${if (dndOn()) "off" else "on"}") { h.postDelayed({ dnd.set(dnd.cap.text.toString(), dndOn()) }, 300) } }
        lateinit var fpsT: Tile
        fpsT = tile("stopwatch", "FPS", fpsView != null) {
            val on = fpsView == null
            prefs(this).edit().putBoolean("menuFps", on).apply()
            if (on) showFps() else hideFps()
            fpsT.set("FPS", on)
        }
        fun rotOn() = android.provider.Settings.System.getInt(contentResolver, android.provider.Settings.System.ACCELEROMETER_ROTATION, 1) == 1
        lateinit var rot: Tile
        rot = tile("rotate", tr("Auto-rotate", "Döndürme"), rotOn()) { sh("settings put system accelerometer_rotation ${if (rotOn()) 0 else 1}") { h.postDelayed({ rot.set(rot.cap.text.toString(), rotOn()) }, 300) } }
        rowOf(dnd, fpsT, rot)

        // the screen cover, the screenshot, the recording
        lateinit var recT: Tile
        fun recing() = recordingSince > 0L && android.os.SystemClock.elapsedRealtime() - recordingSince < 180_000L
        recT = tile("record", if (recing()) tr("Stop", "Durdur") else tr("Record", "Kaydet"), recing()) {
            if (recing()) {
                recordingSince = 0L
                sh("pkill -2 screenrecord") { toast(this, tr("Saved in Movies", "Movies klasörüne kaydedildi")) }
            } else {
                recordingSince = android.os.SystemClock.elapsedRealtime()
                closePanel()
                sh("mkdir -p /sdcard/Movies && (nohup screenrecord --time-limit 180 /sdcard/Movies/Game_${System.currentTimeMillis()}.mp4 >/dev/null 2>&1 &)") { toast(this, tr("Recording", "Kayıt başladı")) }
            }
        }
        val shot = tile("screenshot", tr("Screenshot", "Ekran görüntüsü")) {
            closePanel(); handle?.visibility = android.view.View.INVISIBLE
            h.postDelayed({
                val f = "/sdcard/Pictures/Screenshots/Game_" + (fg?.let { "${it}_" } ?: "") + System.currentTimeMillis() + ".png"
                sh("mkdir -p /sdcard/Pictures/Screenshots && screencap -p $f") { o ->
                    handle?.visibility = android.view.View.VISIBLE
                    toast(this, if (o.code == 0 || o.text.isBlank()) tr("Saved", "Kaydedildi") else o.text.take(80))
                }
            }, 450)
        }
        val cov = tile("extraBlackOut", tr("Screen cover", "Ekran perdesi")) { closePanel(); showCover() }
        rowOf(cov, shot, recT)

        // the brightness and the volume: an icon, a slider at the real level and its percentage
        fun slider(key: String, max: Int, now: Int, live: (Int) -> Unit, done: (Int) -> Unit) {
            val r = android.widget.LinearLayout(this).apply { orientation = android.widget.LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL; setPadding(px(12), px(6), px(10), px(6)); layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { setMargins(px(3), px(3), px(3), px(3)) }; background = round(tile) }
            val pctOf = { p: Int -> "${Math.round(100f * p / max.coerceAtLeast(1))}%" }
            val value = label(pctOf(now), 12f, dim).apply { gravity = android.view.Gravity.END; minWidth = px(38) }
            val bar = android.widget.SeekBar(this).apply {
                this.max = max; progress = now.coerceIn(0, max)
                progressTintList = android.content.res.ColorStateList.valueOf(accent); thumbTintList = android.content.res.ColorStateList.valueOf(white)
                progressBackgroundTintList = android.content.res.ColorStateList.valueOf(0xFF4A4A4E.toInt())
                layoutParams = android.widget.LinearLayout.LayoutParams(0, -2, 1f)
                setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: android.widget.SeekBar, p: Int, user: Boolean) { value.text = pctOf(p); if (user) live(p) }
                    override fun onStartTrackingTouch(sb: android.widget.SeekBar) {}
                    override fun onStopTrackingTouch(sb: android.widget.SeekBar) { done(sb.progress) }
                })
            }
            r.addView(GlyphView(this, key, white).apply { layoutParams = android.widget.LinearLayout.LayoutParams(px(22), px(22)) })
            r.addView(bar); r.addView(value)
            col.addView(r)
        }
        val cr = contentResolver
        val canWrite = android.provider.Settings.System.canWrite(this)
        val bNow = android.provider.Settings.System.getInt(cr, android.provider.Settings.System.SCREEN_BRIGHTNESS, 128)
        fun putBright(v: Int, final: Boolean) {
            val b = v.coerceIn(5, 255)
            if (canWrite) runCatching {
                android.provider.Settings.System.putInt(cr, android.provider.Settings.System.SCREEN_BRIGHTNESS_MODE, 0)
                android.provider.Settings.System.putInt(cr, android.provider.Settings.System.SCREEN_BRIGHTNESS, b)
            } else if (final) sh("settings put system screen_brightness_mode 0; settings put system screen_brightness $b")
        }
        slider("light", 255, bNow, { putBright(it, false) }, { putBright(it, true) })
        val am = getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        val vMax = am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC)
        val setVol = { v: Int -> runCatching { am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, v.coerceIn(0, vMax), 0) }; Unit }
        slider("volume", vMax, am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC), setVol, setVol)

        // the cleaning, the handle's side, the game's end
        // without root / Shizuku the tiles still answer: the background apps are ended the normal way, the rest says what it needs
        val noPriv = { Privilege.mode == Privilege.Mode.None }
        val clean = tile("clean", tr("Free memory", "Belleği boşalt")) {
            if (noPriv()) {
                val amg = getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
                Thread { runCatching { packageManager.getInstalledApplications(0).forEach { a -> if (a.packageName != pkg && a.packageName != packageName) amg.killBackgroundProcesses(a.packageName) } }; h.post { toast(this, tr("Done", "Tamam")); closePanel() } }.start()
            } else sh("am kill-all") { toast(this, tr("Done", "Tamam")); closePanel() }
        }
        val side = tile("pin", tr("Other side", "Diğer taraf")) { prefs(this).edit().putBoolean("menuRight", !onRight()).apply(); show(pkg) }
        val quit = tile("close", tr("Close game", "Oyunu kapat")) {
            if (noPriv()) { closePanel(); runCatching { startActivity(android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_HOME).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
            else sh("am force-stop $pkg") { closePanel() }
        }
        rowOf(clean, side, quit)

        // the panel scrolls when the screen is low (landscape)
        val scroll = android.widget.ScrollView(this).apply { addView(col); isVerticalScrollBarEnabled = false }
        val maxH = (resources.displayMetrics.heightPixels * 0.9f).toInt()
        val wPanel = px(300)
        val lpPanel = lp(wPanel, -2, px(34), handleY())
        col.measure(android.view.View.MeasureSpec.makeMeasureSpec(wPanel, android.view.View.MeasureSpec.EXACTLY), android.view.View.MeasureSpec.UNSPECIFIED)
        if (col.measuredHeight > maxH) lpPanel.height = maxH
        scroll.setOnTouchListener { _, ev -> if (ev.actionMasked == android.view.MotionEvent.ACTION_OUTSIDE) { closePanel(); true } else false }
        lastTouchAt = android.os.SystemClock.elapsedRealtime()
        // it comes in from the edge, following the pull
        scroll.translationX = (if (onRight()) 1 else -1) * wPanel.toFloat(); scroll.alpha = .6f
        val added = runCatching { wm.addView(scroll, lpPanel) }
        if (added.isSuccess) { panel = scroll; scroll.animate().translationX(0f).alpha(1f).setDuration(230).setInterpolator(android.view.animation.DecelerateInterpolator(1.6f)).start() }
        else android.util.Log.e("GameMenu", "panel window", added.exceptionOrNull())
    }
}


/** Apps hidden from the system's lists (pm hide, from Pulse or from elsewhere): the ones Game Hub knows, the ones the system still lists with the "uninstalled" flag, and with root or Shizuku
 *  the shell's own list (`pm list packages -u` minus the visible ones). Name and package; never Termux and the like. */
internal fun hiddenAppsAll(c: Context): List<GameRow> {
    val pm = c.packageManager
    val out = LinkedHashMap<String, String>()
    hiddenSet(c).forEach { out[it] = prefs(c).getString("name_$it", null) ?: it }
    runCatching {
        @Suppress("DEPRECATION")
        pm.getInstalledApplications(android.content.pm.PackageManager.MATCH_UNINSTALLED_PACKAGES)
            .filter { ai -> ai.packageName != c.packageName && (ai.flags and 0x00800000) != 0 && !visibleTo(c, ai.packageName) }
            .forEach { ai -> out.putIfAbsent(ai.packageName, runCatching { pm.getApplicationLabel(ai).toString() }.getOrDefault(ai.packageName)) }
    }
    if (Privilege.mode.let { it == Privilege.Mode.Root || it == Privilege.Mode.Shizuku }) runCatching {
        val all = Privilege.run("pm list packages -u").text.lines().mapNotNull { it.trim().removePrefix("package:").takeIf { l -> l.isNotEmpty() && it.trim().startsWith("package:") } }.toSet()
        val live = Privilege.run("pm list packages").text.lines().mapNotNull { it.trim().removePrefix("package:").takeIf { l -> l.isNotEmpty() && it.trim().startsWith("package:") } }.toSet()
        // only the ones that are still on the phone for this user (an uninstalled app with kept data is in the first list too: `pm path` answers for a hidden one)
        (all - live).filter { it != c.packageName }.forEach { pkg ->
            if (pkg !in out && Privilege.run("pm path $pkg").text.contains("package:")) out[pkg] = prettyName(c, pkg, pkg)
        }
    }
    return out.filterKeys { it !in NEVER_HIDE }.map { (k, v) -> GameRow(k, v) }.sortedBy { it.name.lowercase() }
}


/** A setting row: its icon, its name and (when there is one) its value, full width; a tap opens it. */
@Composable
private fun IconRow(pal: Pal, icon: String, label: String, value: String?, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(pal.radius)).clickable(onClick = onClick).padding(vertical = 12.dp, horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        com.umutk.pulse.PIcon(icon, pal.sub, 20.dp)
        Text(label, color = pal.text, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(start = 14.dp))
        if (value != null) Text(value, color = pal.sub, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
        Spacer(Modifier.width(6.dp))
        FluentIcon("right", pal.sub, 14.dp)
    }
}

/** The packs of games Game Hub fetches by itself: how far each is, and a tap fetches one that is missing or old. */
@Composable
private fun PackRows(pal: Pal) {
    val ctx = LocalContext.current
    val moving by com.umutk.pulse.extras.store.StoreInstaller.progress.collectAsState()
    val rev by com.umutk.pulse.extras.store.StoreInstaller.rev.collectAsState()
    SectionTitle(pal, tr("Game packs", "Oyun paketleri"))
    IconRow(pal, "shop", tr("Game store", "Oyun mağazası"), null) { ShelfAsk.store.value = "" }
    WebRacks.packs.forEach { m ->
        val st = remember(rev, moving.containsKey(m.id)) { com.umutk.pulse.extras.store.StoreInstaller.state(ctx, m) }
        val size = if (m.boyut >= 1_000_000) "%.1f MB".format(m.boyut / 1e6) else "${m.boyut / 1000} KB"
        val done = st == com.umutk.pulse.extras.store.ModuleState.INSTALLED
        IconRow(pal, if (done) "check" else "download", tr(m.adEn, m.adTr), moving[m.id]?.let { "%${(it * 100).toInt()}" } ?: if (done) tr("Installed", "Kurulu") else size) {
            if (!done && st != com.umutk.pulse.extras.store.ModuleState.DOWNLOADING) com.umutk.pulse.extras.store.StoreInstaller.download(ctx, m)
        }
    }
    // games that are newer than the ones on the phone, one by one
    val waiting by GameUpdates.waiting.collectAsState(); val coming by GameUpdates.moving.collectAsState(); val failed by GameUpdates.failed.collectAsState(); val scope = androidx.compose.runtime.rememberCoroutineScope(); var looking by remember { mutableStateOf(false) }
    IconRow(pal, "refresh", tr("Game updates", "Oyun güncellemeleri"), if (looking) "…" else if (waiting.isEmpty()) tr("Up to date", "Güncel") else "${waiting.size}") { if (!looking) { looking = true; scope.launch { withContext(Dispatchers.IO) { GameUpdates.look(ctx, true) }; looking = false } } }
    if (waiting.size > 1) IconRow(pal, "download", tr("Update all", "Tümünü güncelle"), "%.1f MB".format(waiting.sumOf { it.size } / 1e6)) { GameUpdates.all(ctx) }
    waiting.forEach { g -> IconRow(pal, "download", g.name, coming[g.id]?.let { "%${(it * 100).toInt()}" } ?: if (g.id in failed) tr("Try again", "Tekrar dene") else if (g.fresh) tr("New", "Yeni") else tr("Update", "Güncelle")) { GameUpdates.get(ctx, g) } }
    // back to the version before, and the updates that were taken back
    val spares by GameUpdates.spares.collectAsState(); val held by GameUpdates.held.collectAsState()
    spares.forEach { s -> IconRow(pal, "history", s.name, if (s.id in coming) "…" else if (s.id in failed) tr("Try again", "Tekrar dene") else tr("Version before", "Önceki sürüm")) { GameUpdates.back(ctx, s) } }
    held.forEach { g -> IconRow(pal, "download", g.name, coming[g.id]?.let { "%${(it * 100).toInt()}" } ?: if (g.id in failed) tr("Try again", "Tekrar dene") else tr("Newer version", "Yeni sürüm")) { GameUpdates.get(ctx, g) } }
}

/** A setting with a few choices: a row with the choice made, and a tap opens the choices as radio rows. */
@Composable
private fun <K> ChoiceRow(pal: Pal, icon: String, label: String, options: List<Pair<K, String>>, current: K, onPick: (K) -> Unit) {
    var open by remember { mutableStateOf(false) }
    IconRow(pal, icon, label, options.firstOrNull { it.first == current }?.second) { open = true }
    if (open) com.umutk.pulse.WinAlert(
        onDismissRequest = { open = false },
        title = { Text(label) },
        text = {
            Column {
                options.forEach { (k, name) ->
                    Row(Modifier.fillMaxWidth().clickable { onPick(k); open = false }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        com.umutk.pulse.PRadio(k == current, { onPick(k); open = false })
                        Text(name, fontSize = 15.sp, modifier = Modifier.padding(start = 10.dp))
                    }
                }
            }
        },
        confirmButton = { com.umutk.pulse.PButton(tr("Close", "Kapat"), onClick = { open = false }) },
    )
}
