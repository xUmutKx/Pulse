package com.umutk.pulse.extras.launcher

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp

/**
 * The Flat Remix icon theme (Flat-Remix-Blue-Dark, by Daniel Ruiz de Alegría, GPL-3.0, github.com/daniruiz/flat-remix) that the Linux looks draw their
 * items with: assets/flatremix/<key>.png, drawn on their own with nothing behind them, like a Plasma desktop.
 */
object FlatRemix {
    private val cache = HashMap<String, ImageBitmap?>()

    /**
     * The icon theme of the desktop in view: Debian's GNOME draws GNOME's own app icons and Adwaita's folders (assets/adwaita); Mint its Mint-Y; the others Flat Remix.
     * On Debian's GNOME an app GNOME has no icon of its own for keeps its own Android icon, as it would on Debian; only the distribution logos and the menu groups fall back.
     */
    fun theme(): String = (LauncherPrefs.lxStr("mix.icons", "") + "/" + LinuxMix.now()?.id + "/" + if (isDebGnome(LauncherPrefs.look)) "adwaita" else if (LauncherPrefs.look == "kali") "kali" + KaliConf.iconColour() else LauncherPrefs.look) + "/" + com.umutk.pulse.extras.store.PackAssets.came.intValue

    fun bitmap(ctx: Context, key: String): ImageBitmap? {
        val look = LauncherPrefs.look
        if (key == look) LinuxMix.of(look)?.let { m -> LinuxMix.logo(ctx, m.id)?.let { return it } }
        // the icon theme picked in Linux Mix stands before the desktop's own
        if (look in LINUX_LOOKS) when (LauncherPrefs.lxStr("mix.icons", "")) { "flatremix" -> flat(ctx, key)?.let { return it }; "minty" -> return Minty.bitmap(ctx, key) ?: flat(ctx, key); "adwaita" -> return synchronized(cache) { cache.getOrPut("adwaita/$key") { load(ctx, "adwaita", key) } } ?: flat(ctx, key) }
        // Linux Mint draws its own Mint-Y pictures; the ones Mint-Y has no match for stay Flat Remix
        if (LauncherPrefs.look == "linuxmint") Minty.bitmap(ctx, key)?.let { return it }
        if (isDebGnome(LauncherPrefs.look)) return synchronized(cache) {
            cache.getOrPut("adwaita/$key") { load(ctx, "adwaita", key) ?: if (key.startsWith("cat_") || key in DISTROS) load(ctx, "flatremix", key) else null }
        }
        // Kali: the folders of the picked Flat Remix colour (Appearance, Icons)
        if (LauncherPrefs.look == "kali" && kaliXfce()) KaliConf.iconColour().let { col -> if (col.isNotEmpty()) coloured(ctx, col, key)?.let { return it } }
        return flat(ctx, key)
    }
    private fun coloured(ctx: Context, col: String, key: String): ImageBitmap? = synchronized(cache) {
        cache.getOrPut("$col/$key") { runCatching { com.umutk.pulse.extras.store.PackAssets.open(ctx, com.umutk.pulse.extras.store.PackAssets.LINUX, "flatremix/${col.lowercase()}/$key.webp").use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull() }
    }
    /** The home folder in [col] ("" the blue one), for the list in Appearance. */
    internal fun sample(ctx: Context, col: String) = if (col.isEmpty()) flat(ctx, "folder") else coloured(ctx, col, "folder")

    private fun flat(ctx: Context, key: String): ImageBitmap? = synchronized(cache) {
        cache.getOrPut(key) { load(ctx, "flatremix", key) }
    }

    private val DISTROS = setOf("kali", "debian", "ubuntu", "linuxmint")
    private fun load(ctx: Context, dir: String, key: String): ImageBitmap? =
        runCatching { (if (dir == "flatremix") com.umutk.pulse.extras.store.PackAssets.open(ctx, com.umutk.pulse.extras.store.PackAssets.LINUX, "$dir/$key.png") else ctx.assets.open("$dir/$key.png")).use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull()

    /** Pulse's own items, by the address the launcher opens them with. */
    private val own = mapOf(
        "pulse:files" to "home", "pulse:recycle" to "trash", "pulse:pc" to "drive", "pulse:paint" to "paint", "pulse:cmd" to "terminal", "pulse:taskmgr" to "sysmon",
        "pulse:perf" to "sysmon", "pulse:settings" to "settings", "pulse:winsettings" to "settings", "pulse:control" to "settings", "pulse:store" to "store",
        "pulse:games" to "games", "pulse:mines" to "games", "pulse:solitaire" to "games", "pulse:freecell" to "games",
        "pulse:x:linux:kali" to "kali", "pulse:x:page:terminal" to "terminal", "pulse:x:page:filestabs" to "filemanager", "pulse:x:win:notepad" to "editor",
        "pulse:x:linux:sysmon" to "sysmon", "pulse:x:linux:store" to "store", "pulse:x:linux:updates" to "packages", "pulse:x:linux:edit" to "editor", "pulse:x:win:pc" to "desktop", "pulse:x:linux:deck" to "recorder", "pulse:x:linux:disk" to "drive", "pulse:x:linux:shot" to "pictures", "pulse:x:linux:clip" to "notes", "pulse:x:linux:notify" to "bookmarks", "pulse:x:linux:apps" to "packages", "pulse:x:linux:x" to "desktop", "pulse:x:music" to "musicapp", "pulse:x:video" to "videoapp", "pulse:x:notes" to "notes", "pulse:x:weather" to "weather",
        "pulse:x:calculator" to "calculator", "pulse:x:voice" to "recorder", "pulse:x:screenrec" to "recorder", "pulse:x:whitenoise" to "musicapp",
        "pulse:x:notifhist" to "bookmarks", "pulse:x:messages" to "chat", "pulse:x:toolkit" to "packages", "pulse:x:localsend" to "network",
    )

    /** Android apps, by their exact package. */
    private val pkgs = mapOf(
        "com.android.chrome" to "chrome", "com.whatsapp" to "whatsapp", "com.whatsapp.w4b" to "whatsapp", "com.spotify.music" to "spotify",
        "com.google.android.youtube" to "youtube", "com.discord" to "discord", "org.thoughtcrime.securesms" to "signal",
        "com.valvesoftware.android.steam.community" to "steam", "com.google.android.gm" to "mail", "com.android.settings" to "settings",
        "com.android.vending" to "store", "com.google.android.apps.maps" to "maps", "com.google.android.calendar" to "calendar",
        "com.google.android.contacts" to "contacts", "com.google.android.dialer" to "phoneapp", "com.google.android.apps.messaging" to "chat",
        "com.google.android.apps.photos" to "gallery", "com.google.android.deskclock" to "clock", "com.google.android.calculator" to "calculator",
        "com.termux" to "terminal", "com.google.android.documentsui" to "filemanager", "com.android.documentsui" to "filemanager",
        "com.google.android.apps.docs" to "documents", "com.google.android.keep" to "notes", "com.google.android.apps.fitness" to "health",
    )

    /** Words in a package that tell what kind of app it is, for the apps without an exact entry. */
    private val words = listOf(
        "telegram" to "telegram", "whatsapp" to "whatsapp", "youtube" to "youtube", "newpipe" to "youtube", "spotify" to "spotify", "discord" to "discord",
        "signal" to "signal", "firefox" to "browser", "ironfox" to "browser", "browser" to "browser", "chrome" to "chrome", "termux" to "terminal",
        "camera" to "camera", "gallery" to "gallery", "photos" to "gallery", "calculator" to "calculator", "deskclock" to "clock", "clock" to "clock",
        "contacts" to "contacts", "calendar" to "calendar", "maps" to "maps", "dialer" to "phoneapp", "messaging" to "chat", "mms" to "chat",
        "mail" to "mail", "weather" to "weather", "recorder" to "recorder", "notes" to "notes", "music" to "musicapp", "player" to "videoapp", "video" to "videoapp",
        "files" to "filemanager", "filemanager" to "filemanager", "pdf" to "reader", "reader" to "reader", "zip" to "archive", "rar" to "archive",
        "code" to "code", "editor" to "editor", "health" to "health", "fit" to "health", "store" to "store", "market" to "store", "settings" to "settings",
    )

    /** The Flat Remix picture of [pkg], or null when the theme has none for it. */
    fun keyOf(pkg: String): String? {
        own[pkg]?.let { return it }
        if (pkg.startsWith("pulse:x:win:")) return "games"
        if (pkg.startsWith("pulse:")) return null
        val p = pkg.lowercase()
        pkgs[p.substringBefore('/')]?.let { return it }
        // Pulse itself keeps its own picture; its extra apps (Files, Photos ...) are told apart by their activity
        if (p.substringBefore('/') == "com.umutk.pulse" && '/' !in p) return null
        val parts = p.split('.', '_', '/')
        return words.firstOrNull { (w, _) -> parts.any { it == w || (w.length > 4 && it.contains(w)) } }?.second
    }

    /** The picture of each group of the Kali menu. */
    fun groupKey(g: StartGroup): String = "cat_" + when (g) {
        StartGroup.GAMES -> "games"; StartGroup.MEDIA -> "media"; StartGroup.TALK -> "talk"; StartGroup.PRODUCTIVITY -> "productivity"
        StartGroup.MAPS -> "maps"; StartGroup.SYSTEM -> "system"; StartGroup.OTHER -> "other"; StartGroup.FUN -> "fun"
    }
}

/** A Flat Remix picture on its own, at [size]. */
@Composable
fun FlatRemixIcon(key: String, size: Dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val b = remember(key, LauncherPrefs.look, FlatRemix.theme()) { FlatRemix.bitmap(ctx, key) }
    if (b != null) Image(b, null, modifier.size(size))
}
