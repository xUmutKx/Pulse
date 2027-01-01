package com.umutk.pulse.extras.store

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.T
import com.umutk.pulse.tr
import java.io.File
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * A pack of the Extra store, offered where it is used: a line with its size and a Download button, the progress while it comes, and [onInstalled] when it is there.
 * Nothing is drawn once the pack is installed (the caller shows what it holds) or while the store's list cannot be read (offline and never opened).
 */
@Composable
fun InlinePackRow(id: String, title: String, auto: Boolean = false, onInstalled: () -> Unit = {}, ask: Boolean = true) {
    val ctx = LocalContext.current
    // the packs under 1 MB are one download ("small"): the pack asked for is that one
    val rid = SmallPack.real(id)
    var module by remember(rid) { mutableStateOf(StoreCatalog.load(ctx).firstOrNull { it.id == rid }) }
    // the list is asked for when this pack is not in the saved one yet (a manifest older than the pack)
    LaunchedEffect(rid) {
        if (module == null) { StoreCatalog.refresh(ctx, force = true); module = StoreCatalog.load(ctx).firstOrNull { it.id == rid } ?: HdWalls.fallback(rid) }
    }
    // [auto]: the first time the pack is wanted it is asked once ("Download it?"); when yes it comes by itself (the row shows how far it is), when no the row keeps its button
    if (auto && ask) PackAsk(id, title)
    if (auto && (!ask || PackConsent.state(ctx, rid) == 1)) LaunchedEffect(id) { PackAuto.ensure(ctx, id) }
    val progress by StoreInstaller.progress.collectAsState()
    val errors by StoreInstaller.errors.collectAsState()
    val rev by StoreInstaller.rev.collectAsState()
    val m = module ?: return
    val state = remember(m, progress, rev) { StoreInstaller.state(ctx, m) }
    var wasInstalled by remember(id) { mutableStateOf(state == ModuleState.INSTALLED) }
    LaunchedEffect(state) { if (state == ModuleState.INSTALLED && !wasInstalled) { wasInstalled = true; onInstalled() } }
    if (state == ModuleState.INSTALLED) return
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = when {
                state == ModuleState.DOWNLOADING -> tr("Downloading ", "İndiriliyor ") + "${((progress[rid] ?: 0f) * 100).toInt()}%"
                state == ModuleState.FAILED -> errors[rid] ?: tr("Could not download", "İndirilemedi")
                else -> formatMb(m.boyut)
            }
            Text(sub, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (state != ModuleState.DOWNLOADING) PButton(if (state == ModuleState.FAILED) tr("Try again", "Tekrar dene") else tr("Download", "İndir"), compact = true) { StoreInstaller.download(ctx, m) }
    }
}

/** What the person answered when a pack was first wanted: 0 not asked, 1 yes, 2 no. */
object PackConsent {
    private fun sp(c: Context) = c.getSharedPreferences("pack_consent", Context.MODE_PRIVATE)
    fun state(c: Context, id: String): Int = sp(c).getInt(id, 0)
    fun set(c: Context, id: String, yes: Boolean) { sp(c).edit().putInt(id, if (yes) 1 else 2).apply() }
}

/** The question the first time a pack is wanted: "Download it?" with its size. Not asked when the pack is on the phone or was answered before. */
@Composable
fun PackAsk(id: String, title: String) {
    val ctx = LocalContext.current
    val rid = SmallPack.real(id)
    var show by remember(id) { mutableStateOf(!PackAuto.installed(ctx, id) && PackConsent.state(ctx, rid) == 0) }
    var module by remember(rid) { mutableStateOf(StoreCatalog.load(ctx).firstOrNull { it.id == rid }) }
    LaunchedEffect(rid, show) {
        if (show && module == null) { StoreCatalog.refresh(ctx, force = true); module = StoreCatalog.load(ctx).firstOrNull { it.id == rid } }
    }
    if (show) com.umutk.pulse.PDialog(
        title = title,
        text = tr("Download it now" + (module?.let { " (" + formatMb(it.boyut) + ")" } ?: "") + "? It is kept on the phone and can be removed in Settings > About > Downloaded packs.",
            "Şimdi indirilsin mi" + (module?.let { " (" + formatMb(it.boyut) + ")" } ?: "") + "? Telefonda saklanır, Ayarlar > Hakkında > İndirilen paketler'den kaldırılabilir."),
        confirm = tr("Download", "İndir"),
        onConfirm = { PackConsent.set(ctx, rid, true); show = false; PackAuto.ensure(ctx, id) },
        onDismiss = { PackConsent.set(ctx, rid, false); show = false },
    )
}

/**
 * The higher-quality versions of the stock wallpapers, one pack per look, all in 4K (3840 on the long side; 1.2.0: Windows 10 and 7 raised to 4K, so every phone fetches them again): the same pictures as the ones in the app, from the
 * same sources, under the same names. A pack, once installed, takes the place of the small picture wherever that one is drawn.
 */
object HdWalls {
    /** Each pack and the names of the pictures it holds bigger (the desktop wallpapers, the phone ones, the wide Windows 11 opening). */
    private val FAMILIES = listOf("wallpapers-hd-win11" to listOf("win11_wall_", "mw11_", "splash_win11_wallpaper"), "wallpapers-hd-win10" to listOf("wall_w10_", "mw10_"), "wallpapers-hd-win7" to listOf("wall_w7_"))
    val PACKS = FAMILIES.map { it.first }

    /** The big file of the stock wallpaper [resId] when its pack is installed, else null (the picture inside the app is used). */
    fun file(c: Context, resId: Int): File? {
        val name0 = runCatching { c.resources.getResourceEntryName(resId) }.getOrNull() ?: return null
        val pack = FAMILIES.firstOrNull { f -> f.second.any { name0.startsWith(it) } }?.first ?: return null
        // a picture with a wide version of its own (drawable-land): the wide file when the screen is turned sideways
        val land = c.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val dir = File(StoreInstaller.dataDir(c, pack), "files")
        return (if (land) File(dir, "${name0}_land.webp").takeIf { it.isFile } else null) ?: File(dir, "$name0.webp").takeIf { it.isFile }
    }

    /**
     * A big picture read no bigger than the screen needs: halved while both sides stay at least the screen's long side. A 4K picture on a
     * 1080p phone is read at a quarter of its pixels (faster, and 3/4 less memory); a picture already near the screen is read whole.
     */
    fun decodeFit(c: Context, path: String): android.graphics.Bitmap? = runCatching {
        val b = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(path, b)
        val dm = c.resources.displayMetrics
        val need = maxOf(dm.widthPixels, dm.heightPixels).coerceAtLeast(720)
        var step = 1
        while (b.outWidth / (step * 2) >= need && b.outHeight / (step * 2) >= need) step *= 2
        android.graphics.BitmapFactory.decodeFile(path, android.graphics.BitmapFactory.Options().apply { inSampleSize = step })
    }.getOrNull()

    /** The picture [resId] at its best: the big file when its pack is in, else the one inside the app. */
    fun bitmap(c: Context, resId: Int): android.graphics.Bitmap? =
        file(c, resId)?.let { decodeFit(c, it.path) } ?: runCatching { android.graphics.BitmapFactory.decodeResource(c.resources, resId) }.getOrNull()

    /** The HD wallpaper packs as the app knows them, so the download button shows even when the list from GitHub could not be read (offline, an old saved list). */
    // the pack is read at the commit this app was built from (PACK_REF), so its size and checksum always fit, also after main has a newer one or before it has this one
    fun fallback(id: String): ExtraModule? {
        val (en, tr, size, sha) = when (id) {
            "wallpapers-hd-win11" -> listOf("Windows 11 wallpapers in 4K", "Windows 11 duvar kağıtları 4K", "7348397", "2ad743d9737eb4d99ba92e02f347596061b7a75a989140626ddd2d28d35e192d")
            "wallpapers-hd-win10" -> listOf("Windows 10 wallpapers in 4K", "Windows 10 duvar kağıtları 4K", "8588701", "ff504af45f3499966505d0b53435a64980bb379b0a9538e81769fa855964dba2")
            "wallpapers-hd-win7" -> listOf("Windows 7 wallpapers in 4K", "Windows 7 duvar kağıtları 4K", "5075756", "a6e072d455f1ffdb76059a2142fee60707d50ae13101d913db3de3bd2cd87fe4")
            // Boxshelf's web shelf (the shelf drawn in a page): Game Hub's native shelf is the default, so the page comes only when it is wanted
            "boxshelf-web" -> return ExtraModule(id, "Boxshelf web shelf", "Boxshelf web rafı", "veri", "oyun", 1534481L, "1.1.0", "https://raw.githubusercontent.com/xUmutKx/Pulse/${com.umutk.pulse.BuildConfig.PACK_REF}/extras/packs/$id.zip",
                "415b0f31b17198638ee3df3837a4015e35e86030a899446a219a4e8efb9094e6", null, null, null, null, "GPL-3.0-only", null, null, "Boxshelf web shelf", "Boxshelf web rafı", 121L, "2026-12-25T00:00:00Z")
            // VoxelCraft (the block world of the games): not in the APK, downloaded by itself the first time it is played and whenever this version is newer; built by scripts/voxelpack.py
            "arcade" -> return ExtraModule(id, "Arcade games", "Arcade oyunları", "veri", "oyun", 32691688L, "1.6.1", "https://raw.githubusercontent.com/xUmutKx/Pulse/${com.umutk.pulse.BuildConfig.PACK_REF}/extras/packs/$id.zip",
                "ed725a1a58d45fe9885d619d8e160979aa6e59522d6c1c876ed91c0160532da3", null, null, null, null, "LicenseRef-Pulse", null, null, "Arcade games", "Arcade oyunları", 143L, "2026-12-29T00:00:00Z")
            // our own card and tile games (101 Okey, Batak, Pişti...): a small pack of their own, so they are there at once; built by scripts/arcadepack.py --tables
            "tables" -> return ExtraModule(id, "Table games", "Masa oyunları", "veri", "oyun", 10884347L, "1.9.0", "https://raw.githubusercontent.com/xUmutKx/Pulse/${com.umutk.pulse.BuildConfig.PACK_REF}/extras/packs/$id.zip",
                "a46d80fb0e03bc99802f248e992f6076f593f36fdd5dea1d618907b84323a4af", null, null, null, null, "LicenseRef-Pulse", null, null, "Table games", "Masa oyunları", 121L, "2026-12-29T00:00:00Z")
            "voxelcraft" -> return ExtraModule(id, "VoxelCraft", "VoxelCraft", "veri", "oyun", 592042L, "1.6.1", "https://raw.githubusercontent.com/xUmutKx/Pulse/${com.umutk.pulse.BuildConfig.PACK_REF}/extras/packs/$id.zip",
                "350fc211a2c49856f34b859888c832a0ba38df559312d87a88a02ca8b6e59e19", null, null, null, null, "LicenseRef-Pulse", null, null, "VoxelCraft", "VoxelCraft", 121L, "2026-12-27T00:00:00Z")
            // out of the APK to make it lighter, fetched on their first use (PackAssets); built by scripts/srcpack.py
            "megagames" -> return ExtraModule(id, "Built-in games", "Yerleşik oyunlar", "veri", "oyun", 1410641L, "1.0.0", "https://raw.githubusercontent.com/xUmutKx/Pulse/${com.umutk.pulse.BuildConfig.PACK_REF}/extras/packs/$id.zip",
                "d391ec306db2bd518a782bfc2e67b61c0a687d515dfc072d47e10dcc27c0c1d6", null, null, null, null, "LicenseRef-Pulse", null, null, "Built-in games", "Yerleşik oyunlar", 121L, "2026-12-26T00:00:00Z")
            "streetart" -> return ExtraModule(id, "Street game surfaces", "Sokak oyunu yüzeyleri", "veri", "oyun", 8488122L, "1.2.0", "https://raw.githubusercontent.com/xUmutKx/Pulse/${com.umutk.pulse.BuildConfig.PACK_REF}/extras/packs/$id.zip",
                "5ab7e5651a7628f45c58a38525b6aff3cc26cc7aa0b00bdef788c86472654c1b", null, null, null, null, "CC0-1.0", null, null, "Street game surfaces", "Sokak oyunu yüzeyleri", 121L, "2026-12-26T00:00:00Z")
            // real places for the street game, plans and words only (extras/src/places, scripts/streetplaces.py); listed on the game's telephone under Places
            "street-nku" -> return ExtraModule(id, "Street game: Namık Kemal University", "Sokak oyunu: Namık Kemal Üniversitesi", "veri", "oyun", 39763L, "1.0.0", "https://raw.githubusercontent.com/xUmutKx/Pulse/${com.umutk.pulse.BuildConfig.PACK_REF}/extras/packs/$id.zip",
                "69f417d4846c4b8cbadb3e61545585586b1440504879612f6f655ea315186428", null, null, null, null, "ODbL-1.0", null, null, "Hospital, medical faculty, campus and Değirmenaltı", "Hastane, Tıp Fakültesi, kampüs ve Değirmenaltı", 121L, "2026-12-28T00:00:00Z")
            "consoleart" -> return ExtraModule(id, "Game Hub pictures and films", "Game Hub resim ve filmleri", "veri", "oyun", 2195720L, "1.0.0", "https://raw.githubusercontent.com/xUmutKx/Pulse/${com.umutk.pulse.BuildConfig.PACK_REF}/extras/packs/$id.zip",
                "0d2f970ba604b4b801c417c0a9935bd2920e2aa1605f7682962914b6e181bcc9", null, null, null, null, "LicenseRef-Pulse", null, null, "Game Hub pictures and films", "Game Hub resim ve filmleri", 121L, "2026-12-29T00:00:00Z")
            "linuxart" -> return ExtraModule(id, "Linux desktop icons", "Linux masaüstü simgeleri", "veri", "gorsel", 1615592L, "1.0.0", "https://raw.githubusercontent.com/xUmutKx/Pulse/${com.umutk.pulse.BuildConfig.PACK_REF}/extras/packs/$id.zip",
                "bfc3e24f90ba39cb2409b39036530156c5e186a8a0c5367ac387067af82b6887", null, null, null, null, "GPL-3.0-or-later AND CC-BY-SA-4.0", null, null, "Linux desktop icons", "Linux masaüstü simgeleri", 121L, "2026-12-26T00:00:00Z")
            else -> return null
        }
        return ExtraModule(id, en, tr, "veri", "gorsel", size.toLong(), "1.2.0", "https://raw.githubusercontent.com/xUmutKx/Pulse/${com.umutk.pulse.BuildConfig.PACK_REF}/extras/packs/$id.zip", sha, null, null, null, null,
            "LicenseRef-Microsoft-default-wallpapers", null, null, en, tr, 120L, "2026-11-17T00:00:00Z")
    }

    /** The pack of a look and what it is called, or null for a look without one. */
    fun packFor(lookId: String): Pair<String, String>? = when (lookId) {
        "win11" -> "wallpapers-hd-win11" to tr("Windows 11 wallpapers in 4K", "Windows 11 duvar kağıtları 4K")
        "win10", "win10black" -> "wallpapers-hd-win10" to tr("Windows 10 wallpapers in 4K", "Windows 10 duvar kağıtları 4K")
        "win7" -> "wallpapers-hd-win7" to tr("Windows 7 wallpapers in 4K", "Windows 7 duvar kağıtları 4K")
        else -> null
    }
}

/** Under a look's wallpapers: the download of their higher-quality versions (a look with none shows nothing). */
@Composable
fun HdWallpaperRow(lookId: String) {
    val (id, title) = HdWalls.packFor(lookId) ?: return
    InlinePackRow(id, title)
}

/**
 * A pack that comes by itself the first time something needs it (an icon pack of a look, the sounds of the birds, the exercises of the gym): no question asked, one try per run.
 * What is not there yet is drawn without it (the vector icons, an empty list) until the pack is installed; [StoreInstaller.rev] changes then, so screens can read again.
 */
object PackAuto {
    private val asked = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** True when the pack's files are unzipped on the phone. */
    fun installed(c: Context, id: String): Boolean = StoreInstaller.dataDir(c, id).let { d -> d.isDirectory && !d.list().isNullOrEmpty() }

    fun ensure(c: Context, id0: String, update: Boolean = false) {
        val app = c.applicationContext
        // the packs under 1 MB are one download ("small")
        val id = SmallPack.real(id0)
        // [update]: an installed pack is fetched again when the list has a newer version of it
        if (installed(app, id0) && (!update || StoreCatalog.load(app).firstOrNull { it.id == id }?.let { StoreInstaller.state(app, it) != ModuleState.UPDATE } != false)) return
        if (!asked.add(id)) return
        scope.launch {
            var m = StoreCatalog.load(app).firstOrNull { it.id == id }
            // the saved list may be older than the pack (or never read): it is asked for once
            if (m == null) { StoreCatalog.refresh(app, force = true); m = StoreCatalog.load(app).firstOrNull { it.id == id } ?: HdWalls.fallback(id) }
            if (m != null && StoreInstaller.state(app, m).let { it != ModuleState.INSTALLED && it != ModuleState.DOWNLOADING }) StoreInstaller.download(app, m)
            else if (m == null) asked.remove(id)   // offline: tried again next time
        }
    }

    /** At the start nothing is fetched: a pack comes when what it is for is opened. Only those already on the phone follow their updates. */
    fun firstRun(c: Context) {
        PackConsent.set(c, SmallPack.ID, true)
        (listOf("icons-xp") + HdWalls.PACKS).forEach { if (installed(c, it)) ensure(c, it, update = true) }
    }
}

/** More pictures of a look (Windows XP, Windows 10): a pack of the store, listed under the stock pictures; a tap gives the file to use as the wallpaper. */
object MoreWalls {
    fun packFor(lookId: String): Pair<String, String>? = when (lookId) {
        "xp" -> "wallpapers-more-xp" to tr("More Windows XP wallpapers", "Daha fazla Windows XP duvar kağıdı")
        "win10", "win10black" -> "wallpapers-more-win10" to tr("More Windows 10 wallpapers", "Daha fazla Windows 10 duvar kağıdı")
        else -> null
    }

    fun files(c: Context, lookId: String): List<File> {
        val (id, _) = packFor(lookId) ?: return emptyList()
        return File(StoreInstaller.dataDir(c, id), "files").listFiles { f -> f.isFile && f.extension.equals("webp", true) }?.sortedBy { it.name }.orEmpty()
    }
}

@Composable
fun MoreWallpapersStrip(lookId: String, onPick: (File) -> Unit) {
    val (id, title) = MoreWalls.packFor(lookId) ?: return
    val ctx = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    val files = remember(tick, lookId) { MoreWalls.files(ctx, lookId) }
    Column(Modifier.fillMaxWidth()) {
        InlinePackRow(id, title, auto = true, onInstalled = { tick++ })
        if (files.isNotEmpty()) {
            Text(title, color = T.sub, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                files.forEach { f ->
                    val thumb = remember(f.path) { runCatching { android.graphics.BitmapFactory.decodeFile(f.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = 4 })?.asImageBitmap() }.getOrNull() }
                    Column(Modifier.width(110.dp).clickable { onPick(f) }) {
                        Box(Modifier.width(110.dp).height(66.dp).clip(RoundedCornerShape(6.dp))) {
                            if (thumb != null) Image(thumb, f.nameWithoutExtension, Modifier.width(110.dp).height(66.dp), contentScale = ContentScale.Crop)
                        }
                        Text(f.nameWithoutExtension, color = T.text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
