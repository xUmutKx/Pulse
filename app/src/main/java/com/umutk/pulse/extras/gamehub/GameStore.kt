package com.umutk.pulse.extras.gamehub

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.umutk.pulse.extras.store.HdWalls
import com.umutk.pulse.extras.store.StoreInstaller
import com.umutk.pulse.extras.store.sha256Hex
import com.umutk.pulse.tr
import java.io.File
import java.util.zip.ZipInputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Every game Game Hub brings with it, one by one: what is on the phone can be deleted (its files go, what was saved in it stays), and what was deleted can be fetched again.
 * Our own games come back alone, from the list of [GameUpdates]; the others are taken out of the whole Arcade pack, which is checked first. The built-in games share one small file:
 * deleting one takes it off the shelf, only VoxelCraft has files of its own.
 */
internal object GameStore {
    class Entry(val pkg: String, val name: String, val kind: Int, val here: Boolean, /** Bytes on the phone, or what it took before it was deleted; 0 when it has no files of its own. */ val size: Long)

    /** Pages and pictures of what is being fetched: package to how far (0 to 1), and what failed. */
    val moving = MutableStateFlow<Map<String, Float>>(emptyMap()); val failed = MutableStateFlow<Set<String>>(emptySet())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO); private val one = Mutex(); private val place = Any()

    fun prefs(c: Context) = c.getSharedPreferences("gamehub_store", Context.MODE_PRIVATE)
    private fun gone(c: Context): JSONObject = runCatching { JSONObject(prefs(c).getString("gone", "{}")!!) }.getOrDefault(JSONObject())
    private fun goneCover(c: Context, id: String) = File(com.umutk.pulse.BigFiles.dir(c, "gamehub"), "gone/$id.jpg")
    private fun folders(c: Context, id: String) = listOf(ArcadePack.TABLE, ArcadePack.ID).map { it to File(StoreInstaller.dataDir(c, it), id.removePrefix("arc")) }
    private fun bytes(d: File) = d.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    /** Nothing is swept away while the files of a game are being put in their place. */
    fun placing(f: () -> Unit) = synchronized(place) { f() }

    /** Takes the files of the deleted games [ids] off the phone, after their name, size and picture were noted for the store. A pack that is still being unpacked is left alone. */
    fun sweep(c: Context, ids: Set<String>) = synchronized(place) {
        val now = ArcadePack.hidden(c); val packs = listOf(ArcadePack.TABLE, ArcadePack.ID).associateWith { ArcadePack.current(c, it) }; var notes: JSONObject? = null
        for (id in ids) { if (id !in now || !ArcadePack.owns(id) || id.length < 4) continue
            val l = folders(c, id).filter { (p, d) -> packs[p] == true && d.isDirectory }.map { it.second }; if (l.isEmpty()) continue
            val d = l.firstOrNull { File(it, "index.html").isFile } ?: l[0]
            val o = notes ?: gone(c).also { notes = it }
            val item = ArcadePack.every(c).firstOrNull { it.id == id }
            if (item != null) o.put(id, JSONObject().put("n", item.name).put("d", item.desc).put("s", bytes(d)))
            runCatching { val p = File(d, "cover.jpg"); if (p.isFile) { val t = goneCover(c, id); t.parentFile?.mkdirs(); p.copyTo(t, true) } }
            l.forEach { it.deleteRecursively() } }
        notes?.let { prefs(c).edit().putString("gone", it.toString()).commit() }; Unit }

    /** Deletes the web game [id] of the packs: off the shelf at once, its files right after. */
    fun erase(c: Context, id: String) { val app = c.applicationContext; ArcadePack.hide(app, id); scope.launch { runCatching { sweep(app, setOf(id)) }; StoreInstaller.rev.update { it + 1 } } }

    /** Deletes any game of ours or of the packs; one the person added is gone for good. */
    fun delete(c: Context, pkg: String) { val app = c.applicationContext
        if (MegaGames.isMega(pkg)) { MegaGames.remove(app, pkg); if (pkg == MegaGames.PREFIX + "voxel") HdWalls.fallback(VoxelPack.ID)?.let { m -> scope.launch { StoreInstaller.cancel(m.id); StoreInstaller.remove(app, m) } } }
        else HtmlGames.remove(app, pkg)
        ShelfSync.bump() }

    /** Whether [pkg] can be fetched again after it was deleted. */
    fun returns(pkg: String) = MegaGames.isMega(pkg) || HtmlGames.idOf(pkg).let { ArcadePack.owns(it) || HtmlGames.Online.owns(it) }

    /** Fetches a deleted game again, one after the other. */
    fun get(c: Context, pkg: String) { val app = c.applicationContext
        if (MegaGames.isMega(pkg)) { MegaGames.restore(app, pkg.removePrefix(MegaGames.PREFIX)); if (pkg == MegaGames.PREFIX + "voxel" && !VoxelPack.ready(app)) VoxelPack.fetch(app); ShelfSync.bump(); return }
        val id = HtmlGames.idOf(pkg); if (HtmlGames.Online.owns(id)) { HtmlGames.Online.show(app, id); ShelfSync.bump(); return }
        if (!ArcadePack.owns(id)) return
        var mine = false; moving.update { m -> if (pkg in m) { mine = false; m } else { mine = true; m + (pkg to 0f) } }; if (!mine) return; failed.update { it - pkg }
        scope.launch { val ok = runCatching { one.withLock { bring(app, id) } }.isSuccess; moving.update { it - pkg }
            if (ok) { StoreInstaller.rev.update { it + 1 }; ShelfSync.bump() } else failed.update { it + pkg } } }

    private suspend fun bring(c: Context, id: String) {
        // still there (deleted a moment ago): it only comes back on the shelf
        if (File(ArcadePack.dir(c, id), "index.html").isFile) { placing { ArcadePack.show(c, id) }; if (File(ArcadePack.dir(c, id), "index.html").isFile) return }
        val own = GameUpdates.named(c, id.removePrefix("arc")); if (own != null) { GameUpdates.bring(c, own); return }
        val zip = pack(c) { p -> moving.update { m -> m.mapValues { (k, v) -> if (HtmlGames.idOf(k) == id) p else v } } }
        val name = id.removePrefix("arc"); val base = StoreInstaller.dataDir(c, ArcadePack.ID); require(ArcadePack.current(c, ArcadePack.ID) && base.isDirectory) { "pack" }
        val tmp = File(base.parentFile, ".arcade-$name"); tmp.deleteRecursively(); tmp.mkdirs(); val root = tmp.canonicalPath + File.separator; var all = 0L
        try { ZipInputStream(zip.inputStream().buffered()).use { z -> while (true) { val e = z.nextEntry ?: break; if (e.isDirectory || !e.name.startsWith("$name/")) continue
                val f = File(tmp, e.name.substringAfter('/')).canonicalFile; if (!f.path.startsWith(root)) continue; f.parentFile?.mkdirs(); f.outputStream().use { all += z.copyTo(it) }; require(all < 200_000_000L) } }
            require(File(tmp, "index.html").isFile) { "game" }
            placing { val at = File(base, name); at.deleteRecursively(); require(tmp.renameTo(at)) { "rename" }; ArcadePack.show(c, id) }
        } finally { tmp.deleteRecursively() } }

    // the whole pack, kept for a day so that several games are fetched once: beside Game Hub's other files (Download/Pulse/Data), not in app data
    private fun packFile(c: Context) = File(com.umutk.pulse.BigFiles.dir(c, "gamehub"), "cache/arcade.zip").also { f ->
        File(c.cacheDir, "gamestore").takeIf { it.isDirectory }?.deleteRecursively()
        if (f.isFile && System.currentTimeMillis() - f.lastModified() > 86_400_000L) f.delete() }
    private suspend fun pack(c: Context, say: (Float) -> Unit): File { val m = HdWalls.fallback(ArcadePack.ID) ?: error("pack"); val f = packFile(c)
        if (f.isFile && f.length() == m.boyut && sha256Hex(f) == m.sha256) return f
        f.parentFile?.mkdirs(); val t = File(f.path + ".new"); t.delete()
        StoreInstaller.fetchTo(c, m, t, say); if (sha256Hex(t) != m.sha256) { t.delete(); error("checksum") }
        f.delete(); require(t.renameTo(f)) { "rename" }; return f }
    /** What fetching [pkg] costs when it comes out of the whole pack; 0 when it comes alone or the pack is at hand. */
    fun packCost(c: Context, pkg: String): Long { val id = HtmlGames.idOf(pkg); if (!HtmlGames.isHtml(pkg) || !ArcadePack.owns(id)) return 0L
        val own = runCatching { JSONObject(File(com.umutk.pulse.BigFiles.dir(c, "gamehub"), "games.json").readText()).getJSONObject("games").has(id.removePrefix("arc")) }.getOrDefault(false)
        return if (own || packFile(c).isFile) 0L else HdWalls.fallback(ArcadePack.ID)?.boyut ?: 0L }

    /** What the game is, in a few words. */
    fun about(c: Context, pkg: String): String = if (MegaGames.isMega(pkg)) MegaGames.desc(pkg) else HtmlGames.idOf(pkg).let { id ->
        GameTexts.of(id).takeIf { ArcadePack.owns(id) } ?: HtmlGames.Online.of(id)?.desc ?: gone(c).optJSONObject(id)?.optString("d") ?: HtmlGames.get(c, pkg)?.desc.orEmpty() }

    /** The picture of a deleted game, from before. */
    fun oldCover(c: Context, pkg: String): File? = if (HtmlGames.isHtml(pkg)) goneCover(c, HtmlGames.idOf(pkg)).takeIf { it.isFile } else null

    /** All of them: on the phone or not. */
    fun all(c: Context): List<Entry> { val out = LinkedHashMap<String, Entry>(); val hid = ArcadePack.hidden(c)
        fun add(pkg: String, name: String, here: Boolean, size: Long) { if (pkg !in out) out[pkg] = Entry(pkg, name, WebRacks.of(pkg), here, size) }
        for (m in HtmlGames.list(c)) add(HtmlGames.PREFIX + m.id, m.name, true, if (HtmlGames.Online.owns(m.id)) 0L else bytes(HtmlGames.dir(c, m.id)))
        for (m in ArcadePack.every(c)) if (m.id in hid) add(HtmlGames.PREFIX + m.id, m.name, false, bytes(ArcadePack.dir(c, m.id)))
        gone(c).let { g -> for (id in g.keys()) if (id in hid) { val o = g.getJSONObject(id); add(HtmlGames.PREFIX + id, o.getString("n"), false, o.optLong("s")) } }
        for (g in HtmlGames.Online.ALL) add(HtmlGames.PREFIX + g.id, g.name, false, 0L)
        if (MegaGames.enabled(c)) { val off = MegaGames.removed(c); for (m in MegaGames.LIST) add(MegaGames.PREFIX + m.id, m.name, m.id !in off, if (m.id == "voxel") HdWalls.fallback(VoxelPack.ID)?.let { p -> StoreInstaller.installedBytes(c, p).takeIf { it > 0 } ?: p.boyut } ?: 0L else 0L) }
        return out.values.sortedBy { it.name.lowercase() } }

    fun mb(b: Long) = if (b >= 1_000_000) "%.1f MB".format(b / 1e6) else if (b > 0) "${(b / 1000).coerceAtLeast(1)} KB" else ""

    /** The rooms of the games in 3D: the hall where every game stands, and the room with the shelves in front of it. The room was deleted: its page in the store opens. */
    fun hall(c: Context, all: Boolean) { val room = HtmlGames.PREFIX + "arcsalon"
        if (HtmlGames.get(c, room) != null) HtmlGames.open(c, room, if (all) "lib=1" else "") else ShelfAsk.store.value = room }

    /** AMOLED black by itself; the store can wear Game Hub's own colours instead. */
    val BLACK = Pal(Color.Black, Color(0xFF111111), Color.White, Color(0xFF9A9A9A), Color.White, 14.dp)
}

/** The button of a game that is fetched, being fetched or there. */
@Composable
private fun StoreMark(icon: String, pal: Pal, name: String, tint: Color = pal.text, onClick: () -> Unit) =
    Box(Modifier.size(44.dp).clip(CircleShape).border(1.dp, pal.sub.copy(alpha = .4f), CircleShape).clickable(onClick = onClick).semantics { contentDescription = name }, contentAlignment = Alignment.Center) { FluentIcon(icon, tint, 20.dp) }

@Composable
private fun StoreCover(pkg: String, pal: Pal, here: Boolean, modifier: Modifier) { val ctx = LocalContext.current
    Box(modifier.clip(RoundedCornerShape(8.dp)).background(pal.card).graphicsLayer { alpha = if (here) 1f else .55f }) {
        val old by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, pkg, here) { value = if (here) null else withContext(Dispatchers.IO) { GameStore.oldCover(ctx, pkg)?.let { readArt(it, 480) } } }
        old?.let { androidx.compose.foundation.Image(it, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) } ?: GameCover(pkg, pal, wide = false) } }

/** How far the download of [pkg] is, or null. */
@Composable
private fun fetching(pkg: String): Float? { val a by GameStore.moving.collectAsState(); val b by GameUpdates.moving.collectAsState(); val p by StoreInstaller.progress.collectAsState()
    if (pkg == MegaGames.PREFIX + "voxel") return p[VoxelPack.ID]
    return a[pkg]?.let { maxOf(it, b[HtmlGames.idOf(pkg).removePrefix("arc")] ?: 0f) } }

/** The store: every game, what it is and how large, deleted or fetched again with one button. */
@Composable
internal fun GameStoreScreen(theme: Pal, first: String, onClose: () -> Unit, onPlay: (String) -> Unit) {
    val ctx = LocalContext.current; val sp = remember { GameStore.prefs(ctx) }
    var black by remember { mutableStateOf(sp.getBoolean("black", true)) }; val pal = if (black) GameStore.BLACK else theme
    val rev by StoreInstaller.rev.collectAsState(); val moving by GameStore.moving.collectAsState()
    val list by produceState<List<GameStore.Entry>?>(null, rev, ShelfSync.rev.intValue) { value = withContext(Dispatchers.IO) { runCatching { GameStore.all(ctx) }.getOrDefault(emptyList()) } }
    var tab by remember { mutableIntStateOf(0) }; var kind by remember { mutableIntStateOf(WebRacks.ALL) }; var query by remember { mutableStateOf("") }; var searching by remember { mutableStateOf(false) }; var kinds by remember { mutableStateOf(false) }
    var page by remember(first) { mutableStateOf(first.takeIf { it.isNotEmpty() }) }; var ask by remember { mutableStateOf<GameStore.Entry?>(null) }
    val all = list.orEmpty(); val shown = remember(all, tab, kind, query) { all.filter { (tab == 0 || (tab == 1) == it.here) && (kind == WebRacks.ALL || it.kind == kind) && (query.isBlank() || it.name.contains(query.trim(), true)) } }
    BackHandler { if (searching) { searching = false; query = "" } else onClose() }
    Column(Modifier.fillMaxSize().background(Color.Black).background(pal.bg).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) {}.statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClose), contentAlignment = Alignment.Center) { FluentIcon("back", pal.text, 22.dp) }
            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                Text(tr("Game store", "Oyun mağazası"), color = pal.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                if (list != null) Text("${all.count { it.here }} / ${all.size}  ·  " + GameStore.mb(all.filter { it.here }.sumOf { it.size }), color = pal.sub, fontSize = 12.sp, maxLines = 1)
            }
            for ((ic, name, f) in listOf<Triple<String, String, () -> Unit>>(Triple("search", tr("Search", "Ara")) { searching = !searching; if (!searching) query = "" }, Triple("palette", tr("AMOLED black", "AMOLED siyah")) { black = !black; sp.edit().putBoolean("black", black).apply() }))
                Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = f).semantics { contentDescription = name }, contentAlignment = Alignment.Center) { FluentIcon(ic, pal.text, 21.dp) }
        }
        if (searching) com.umutk.pulse.PField(query, { query = it }, tr("Search games", "Oyun ara"), Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            @Composable fun pill(label: String, on: Boolean, f: () -> Unit) = Text(label, color = if (on) (if (pal.accent.luminance() > .5f) Color.Black else Color.White) else pal.text, fontSize = 13.sp, maxLines = 1, modifier = Modifier.clip(CircleShape).background(if (on) pal.accent else Color.Transparent).border(1.dp, pal.sub.copy(alpha = .4f), CircleShape).clickable(onClick = f).padding(horizontal = 14.dp, vertical = 8.dp))
            listOf(tr("All", "Tümü"), tr("On the phone", "Telefonda"), tr("Deleted", "Silinen")).forEachIndexed { i, t -> pill(t, tab == i) { tab = i } }
            Box { pill(if (kind == WebRacks.ALL) tr("Kinds", "Türler") else WebRacks.name(kind), kind != WebRacks.ALL) { kinds = true }
                com.umutk.pulse.ThemedMenu(kinds, { kinds = false }) { for (k in listOf(WebRacks.ALL) + (WebRacks.TABLE..WebRacks.CALM)) com.umutk.pulse.ThemedMenuItem(WebRacks.name(k), { kinds = false; kind = k }, checked = k == kind) } }
        }
        val missing = all.filter { !it.here && GameStore.returns(it.pkg) }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 90.dp)) {
            if (tab == 2 && missing.size > 1) item(key = "all") { Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(pal.radius)).background(pal.card).clickable(enabled = moving.isEmpty()) { missing.forEach { GameStore.get(ctx, it.pkg) } }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                FluentIcon("download", pal.text, 20.dp); Text(tr("Download all", "Hepsini indir"), color = pal.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 12.dp)); Text(if (moving.isEmpty()) "${missing.size}" else "${moving.size}…", color = pal.sub, fontSize = 13.sp) } }
            items(shown, key = { it.pkg }) { g -> StoreRow(g, pal, { page = g.pkg }, { ask = g }) }
            if (list != null && shown.isEmpty()) item(key = "none") { Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) { FluentIcon(if (tab == 2) "check" else "search", pal.sub, 40.dp) } }
        }
    }
    page?.let { p -> WebGamePage(p, pal, all.firstOrNull { it.pkg == p }?.name.orEmpty(), { if (first.isNotEmpty()) onClose() else page = null }, { onPlay(p) }) }
    ask?.let { g -> DeleteAsk(g.pkg, g.name, { ask = null }) {} }
}

@Composable
private fun StoreRow(g: GameStore.Entry, pal: Pal, open: () -> Unit, delete: () -> Unit) { val ctx = LocalContext.current; val at = fetching(g.pkg); val bad by GameStore.failed.collectAsState()
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = open).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        StoreCover(g.pkg, pal, g.here, Modifier.width(54.dp).aspectRatio(2f / 3f))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(g.name, color = pal.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(listOf(WebRacks.name(g.kind), GameStore.mb(g.size)).filter { it.isNotEmpty() }.joinToString("  ·  "), color = pal.sub, fontSize = 12.sp, maxLines = 1)
            val about = remember(g.pkg) { GameTexts.of(HtmlGames.idOf(g.pkg)).takeIf { HtmlGames.isHtml(g.pkg) } ?: if (MegaGames.isMega(g.pkg)) MegaGames.desc(g.pkg) else "" }
            if (about.isNotEmpty()) Text(about, color = pal.sub, fontSize = 13.sp, lineHeight = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
        }
        when { at != null -> Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { Text("%${(at * 100).toInt()}", color = pal.text, fontSize = 12.sp) }
            g.here -> StoreMark("delete", pal, tr("Delete game", "Oyunu sil"), pal.sub, delete)
            else -> StoreMark(if (g.pkg in bad) "refresh" else "download", pal, tr("Download", "İndir")) { GameStore.get(ctx, g.pkg) } }
    } }

/** Asks before a game goes. */
@Composable
private fun DeleteAsk(pkg: String, name: String, close: () -> Unit, done: () -> Unit) { val ctx = LocalContext.current
    com.umutk.pulse.PDialog(tr("Delete game", "Oyunu sil"), if (GameStore.returns(pkg)) tr("$name will be deleted from the phone. Its saves stay, and it can be downloaded again.", "$name telefondan silinecek. Kayıtları kalır, oyun yeniden indirilebilir.")
        else tr("$name will be deleted from the phone. You added it yourself, so it cannot be downloaded again.", "$name telefondan silinecek. Bunu sen eklemiştin, yeniden indirilemez."), tr("Delete", "Sil"), { close(); GameStore.delete(ctx, pkg); done() }, close) }

/** The page of a built-in or a web game: its picture, what it is, what it takes on the phone, its saves, and its button to delete it or fetch it again. */
@Composable
internal fun WebGamePage(pkg: String, pal: Pal, known: String, onBack: () -> Unit, onPlay: () -> Unit) {
    val ctx = LocalContext.current; val rev by StoreInstaller.rev.collectAsState(); val at = fetching(pkg); val bad by GameStore.failed.collectAsState()
    val e by produceState<GameStore.Entry?>(null, pkg, rev, ShelfSync.rev.intValue) { value = withContext(Dispatchers.IO) { runCatching { GameStore.all(ctx) }.getOrDefault(emptyList()).firstOrNull { it.pkg == pkg } } }
    val about by produceState("", pkg, rev) { value = withContext(Dispatchers.IO) { GameStore.about(ctx, pkg) } }
    val cost by produceState(0L, pkg, rev) { value = withContext(Dispatchers.IO) { GameStore.packCost(ctx, pkg) } }
    val wip by produceState(false, pkg, rev) { value = withContext(Dispatchers.IO) { underConstruction(ctx, pkg) } }
    val shots by produceState<List<File>>(emptyList(), pkg, rev) { value = withContext(Dispatchers.IO) { promo(ctx, pkg) } }
    val from = remember(pkg, rev) { HtmlGames.source(ctx, pkg) }
    var ask by remember { mutableStateOf(false) }; var fav by remember(pkg) { mutableStateOf(pkg in favSet(ctx)) }
    val here = e?.here ?: true; val name = e?.name ?: known; val own = !GameStore.returns(pkg)
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(Color.Black).background(pal.bg).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) {}.verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(bottom = 28.dp)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) { FluentIcon("back", pal.text, 22.dp) }
            Spacer(Modifier.weight(1f))
            if (here) { Box(Modifier.size(44.dp).clip(CircleShape).clickable { pinGame(ctx, pkg) }.semantics { contentDescription = tr("Add to home", "Ana ekrana ekle") }, contentAlignment = Alignment.Center) { FluentIcon("pin", pal.text, 21.dp) }
                Box(Modifier.size(44.dp).clip(CircleShape).clickable { toggleFav(ctx, pkg); fav = pkg in favSet(ctx) }.semantics { contentDescription = tr("Favourite", "Favori") }, contentAlignment = Alignment.Center) { FluentIcon(if (fav) "starOn" else "star", if (fav) Color(0xFFFFD54F) else pal.text, 21.dp) } }
        }
        Row(Modifier.padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            StoreCover(pkg, pal, here, Modifier.width(132.dp).aspectRatio(2f / 3f))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(name, color = pal.text, fontSize = 25.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold, maxLines = 4, overflow = TextOverflow.Ellipsis)
                Text(WebRacks.name(WebRacks.of(pkg)), color = pal.sub, fontSize = 13.sp)
                if (wip) WipMark(13.sp)
                val ink = if (pal.accent.luminance() > .5f) Color.Black else Color.White
                Row(Modifier.clip(RoundedCornerShape(8.dp)).background(pal.accent).clickable(enabled = e != null && at == null) { if (here) onPlay() else GameStore.get(ctx, pkg) }.padding(horizontal = 18.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    FluentIcon(if (here && at == null) "play" else if (pkg in bad && at == null) "refresh" else "download", ink, 18.dp); Spacer(Modifier.width(8.dp))
                    Text(if (at != null) "%${(at * 100).toInt()}" else if (here) tr("Play", "Oyna") else if (pkg in bad) tr("Try again", "Tekrar dene") else tr("Download", "İndir"), color = ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (shots.isNotEmpty()) PromoStrip(shots)
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text(about.ifBlank { if (own) tr("A web game of your own.", "Kendi eklediğin bir web oyunu.") else "" }, color = pal.text, fontSize = 15.sp, lineHeight = 22.sp, modifier = Modifier.padding(top = 14.dp, bottom = 16.dp))
            val size = GameStore.mb(e?.size ?: 0L)
            InfoRow(pal, tr("On the phone", "Telefonda"), if (e == null) "…" else if (here) size.ifEmpty { if (HtmlGames.isHtml(pkg)) tr("Played online", "İnternetten oynanır") else tr("Comes with the built-in games", "Yerleşik oyunlarla birlikte") } else tr("Deleted", "Silindi"))
            if (!here && size.isNotEmpty()) InfoRow(pal, tr("Size", "Boyut"), size)
            if (!here && cost > 0) InfoRow(pal, tr("Download", "İndirme"), GameStore.mb(cost))
            from?.let { InfoRow(pal, tr("From", "Kaynak"), it) }
            if (here) { Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(pal.radius)).background(pal.card).clickable { ask = true }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { FluentIcon("delete", Color(0xFFFF5A5F), 20.dp); Text(tr("Delete game", "Oyunu sil"), color = Color(0xFFFF5A5F), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp)) }
                Spacer(Modifier.height(8.dp)); GameSaves.idFor(pkg)?.let { GameSaveRows(pal, it) } }
        }
    }
    if (ask) DeleteAsk(pkg, name, { ask = false }) { if (own) onBack() }
}

/** The promo pictures of a game side by side; a tap shows one over the whole screen, a swipe the next. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PromoStrip(shots: List<File>) { var open by remember(shots) { mutableIntStateOf(-1) }
    @Composable fun picture(f: File, px: Int, modifier: Modifier, whole: Boolean) { val b by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, f.path, px) { value = withContext(Dispatchers.IO) { readArt(f, px) } }
        b?.let { androidx.compose.foundation.Image(it, null, if (whole) modifier else modifier.aspectRatio(it.width.toFloat() / it.height), contentScale = androidx.compose.ui.layout.ContentScale.Fit) } ?: Box(modifier.then(if (whole) Modifier else Modifier.aspectRatio(16f / 9f)).background(Color(0xFF1A1A1C))) }
    Row(Modifier.fillMaxWidth().padding(top = 14.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        shots.forEachIndexed { i, f -> picture(f, 640, Modifier.height(124.dp).clip(RoundedCornerShape(10.dp)).clickable { open = i }.semantics { contentDescription = tr("Picture", "Resim") + " ${i + 1}" }, false) } }
    if (open >= 0) androidx.compose.ui.window.Dialog({ open = -1 }, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        androidx.compose.foundation.pager.HorizontalPager(androidx.compose.foundation.pager.rememberPagerState(open) { shots.size }, Modifier.fillMaxSize().background(Color.Black)) { i -> picture(shots[i], 1280, Modifier.fillMaxSize().clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { open = -1 }, true) } } }

/** What the search button opens when it is held: the hall with every game and the room with the shelves (both in 3D), and the store. [below] hangs them under the button, else they stand beside it. */
@Composable
internal fun HubShortcuts(open: Boolean, below: Boolean = false, onClose: () -> Unit) {
    if (!open) return
    val ctx = LocalContext.current; val gap = with(LocalDensity.current) { 64.dp.roundToPx() }
    Popup(alignment = if (below) Alignment.TopCenter else Alignment.CenterEnd, offset = if (below) IntOffset(0, gap * 3 / 4) else IntOffset(-gap, 0), onDismissRequest = onClose, properties = PopupProperties(focusable = true)) {
        Row(Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf<Triple<String, String, () -> Unit>>(Triple("cube", tr("All games in 3D", "Tüm oyunlar, 3B")) { GameStore.hall(ctx, true) }, Triple("library", tr("Games Room shelves", "Oyun Odası rafları")) { GameStore.hall(ctx, false) },
                Triple("shop", tr("Game store", "Oyun mağazası")) { ShelfAsk.store.value = "" }).forEachIndexed { i, (icon, name, go) ->
                val k = remember { Animatable(0f) }; LaunchedEffect(Unit) { kotlinx.coroutines.delay((2 - i) * 35L); k.animateTo(1f, spring(dampingRatio = .62f, stiffness = 520f)) }
                Box(Modifier.graphicsLayer { scaleX = k.value; scaleY = k.value; alpha = k.value.coerceIn(0f, 1f) }.size(54.dp).clip(CircleShape).background(Color.Black).border(1.dp, Color.White.copy(alpha = .45f), CircleShape).clickable { onClose(); go() }.semantics { contentDescription = name }, contentAlignment = Alignment.Center) { FluentIcon(icon, Color.White, 24.dp) }
            }
        }
    }
}
