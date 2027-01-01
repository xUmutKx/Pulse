package com.umutk.pulse.extras.gamehub

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.extras.store.StoreInstaller
import com.umutk.pulse.extras.store.openHttps
import com.umutk.pulse.extras.store.sha256Hex
import com.umutk.pulse.tr
import java.io.ByteArrayInputStream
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
import kotlinx.coroutines.sync.withPermit
import org.json.JSONObject

/**
 * Games brought up to date one by one, without a new Pulse. The branch "games" of the project holds every game as a small zip and games.json, which names the files of each with their SHA-256
 * (scripts/gamelive.py puts them there whenever a game changes). What is on the phone is held against that list; a game that differs is offered, fetched, checked and put in the place of the old one.
 * It is played from the phone afterwards as before. What was saved in a game lies in the page's own store and stays.
 */
internal object GameUpdates {
    private const val BASE = "https://raw.githubusercontent.com/xUmutKx/Pulse/games/"
    private const val EVERY = 6 * 3_600_000L
    private val ID = Regex("[a-z0-9]{1,40}")

    class One(val id: String, val name: String, val size: Long, val sha: String, val kind: String, val files: Map<String, String>, /** Not on the phone yet. */ val fresh: Boolean, /** Only its cover differs (a frame of the game was put in its place): fetched back by itself. */ val coverOnly: Boolean = false)
    /** A game as it was before its last update. */
    class Spare(val id: String, val name: String)

    /** What there is to fetch, and how far each one being fetched is (0 to 1). */
    val waiting = MutableStateFlow<List<One>>(emptyList()); val moving = MutableStateFlow<Map<String, Float>>(emptyMap()); val failed = MutableStateFlow<Set<String>>(emptySet())
    /** The games that can go back one step, and the updates that were taken back (offered in the list, never by the button for all). */
    val spares = MutableStateFlow<List<Spare>>(emptyList()); val held = MutableStateFlow<List<One>>(emptyList())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO); private val lock = Mutex(); private val gate = kotlinx.coroutines.sync.Semaphore(3)

    private var seenRev = -1; private var seenAt = 0L
    private fun prefs(c: Context) = c.getSharedPreferences("gamehub_updates", Context.MODE_PRIVATE)
    private fun listFile(c: Context) = File(com.umutk.pulse.BigFiles.dir(c, "gamehub"), "games.json")

    // ---- the version before: gamehub/spare/<id>/f holds the files, about.json what replaced them
    private fun spareDir(c: Context, id: String) = File(com.umutk.pulse.BigFiles.dir(c, "gamehub"), "spare/$id")
    private fun JSONObject.map(k: String): Map<String, String> = getJSONObject(k).let { o -> o.keys().asSequence().associateWith { o.getString(it) } }

    /** Copies what [g] is about to replace; made whole beside the place first, so half a copy is never taken for one. */
    private fun keep(c: Context, g: One, at: File) { val d = spareDir(c, g.id); if (!at.isDirectory) { d.deleteRecursively(); return }
        val t = File(d.parentFile, ".new-${g.id}"); t.deleteRecursively(); val to = File(t, "f"); to.mkdirs(); val was = JSONObject(); val added = org.json.JSONArray()
        val names = if (g.kind == "pack") g.files.keys.toList() else at.walkTopDown().filter { it.isFile }.map { it.relativeTo(at).path }.toList()
        for (n in names) { val f = File(at, n); if (!f.isFile) { added.put(n); continue }; val o = File(to, n); o.parentFile?.mkdirs(); f.copyTo(o, true); val h = sha256Hex(f); require(sha256Hex(o) == h) { "spare" }; was.put(n, h) }
        File(t, "about.json").writeText(JSONObject().put("name", g.name).put("kind", g.kind).put("sha", g.sha).put("was", was).put("added", added).put("now", JSONObject(g.files as Map<*, *>)).toString())
        d.deleteRecursively(); require(t.renameTo(d)) { "spare" } }

    /** Only while the game is still what that update made of it: after a whole new pack the old files would not fit any more, and they go. */
    private fun readSpares(c: Context): List<Spare> = File(com.umutk.pulse.BigFiles.dir(c, "gamehub"), "spare").listFiles().orEmpty().filter { ID.matches(it.name) }.mapNotNull { d -> if (d.name in moving.value) return@mapNotNull null
        val ok = runCatching { val o = JSONObject(File(d, "about.json").readText()); val at = place(c, d.name, o.getString("kind"))!!
            require(o.map("now").all { (n, h) -> File(at, n).let { it.isFile && sha256Hex(it) == h } } && o.map("was").all { (n, h) -> File(d, "f/$n").let { it.isFile && sha256Hex(it) == h } }); Spare(d.name, o.getString("name")) }.getOrNull()
        if (ok == null) d.deleteRecursively(); ok }.sortedBy { it.name.lowercase() }

    /** Puts the files kept back in their place. */
    private fun restore(c: Context, id: String) { val d = spareDir(c, id); val o = JSONObject(File(d, "about.json").readText()); val was = o.map("was"); val at = place(c, id, o.getString("kind")) ?: error("no place")
        require(was.isNotEmpty() && was.all { (n, h) -> File(d, "f/$n").let { it.isFile && sha256Hex(it) == h } }) { "spare" }
        if (o.getString("kind") == "pack") { for (n in was.keys) { val t = File(at, n); val s = File(t.parentFile, t.name + ".new"); t.parentFile?.mkdirs(); File(d, "f/$n").copyTo(s, true); if (!s.renameTo(t)) { s.copyTo(t, true); s.delete() } }
            val a = o.getJSONArray("added"); for (i in 0 until a.length()) File(at, a.getString(i)).delete() }
        else { val t = File(at.parentFile, ".new-$id"); t.deleteRecursively(); File(d, "f").copyRecursively(t, true); swap(at, t, id) }
        require(was.all { (n, h) -> sha256Hex(File(at, n)) == h }) { "file" } }
    private fun swap(at: File, tmp: File, id: String) { val old = File(at.parentFile, ".old-$id"); old.deleteRecursively(); require(!at.isDirectory || at.renameTo(old)) { "rename" }; if (!tmp.renameTo(at)) { old.renameTo(at); error("rename") }; old.deleteRecursively() }

    /** Back to the version before. What was saved in the game stays; the update left is not offered again until a newer one comes, only in the list. */
    fun back(c: Context, s: Spare) { val app = c.applicationContext; var mine = false; moving.update { m -> if (s.id in m) { mine = false; m } else { mine = true; m + (s.id to 0f) } }; if (!mine) return; failed.update { it - s.id }
        scope.launch { val ok = runCatching { val sha = JSONObject(File(spareDir(app, s.id), "about.json").readText()).getString("sha"); restore(app, s.id); prefs(app).edit().putString("held_" + s.id, sha).commit(); spareDir(app, s.id).deleteRecursively() }.isSuccess
            moving.update { it - s.id }; if (ok) { spares.update { l -> l.filter { it.id != s.id } }; StoreInstaller.rev.update { it + 1 } } else failed.update { it + s.id } } }

    /** Where the files of a game are, or go. */
    private fun place(c: Context, id: String, kind: String): File? {
        if (kind == "pack") return StoreInstaller.dataDir(c, id).takeIf { it.isDirectory && VoxelPack.ready(c, id) }
        val now = ArcadePack.dir(c, "arc$id"); if (File(now, "index.html").isFile) return now
        val pack = if (ArcadePack.table("arc$id")) ArcadePack.TABLE else ArcadePack.ID
        return if (ArcadePack.current(c, pack)) StoreInstaller.dataDir(c, pack).takeIf { it.isDirectory }?.let { File(it, id) } else null
    }

    /** The sum of a file, read again only when its size or time changed: the list is held against the phone after every game that came. */
    private val sums = java.util.concurrent.ConcurrentHashMap<String, Triple<Long, Long, String>>()
    private fun sum(f: File): String { val l = f.length(); val m = f.lastModified(); sums[f.path]?.let { if (it.first == l && it.second == m) return it.third }; return sha256Hex(f).also { sums[f.path] = Triple(l, m, it) } }

    private fun read(text: String, c: Context): List<One> { val g = JSONObject(text).getJSONObject("games"); val l = ArrayList<One>(); /* what was deleted waits in the store, it is no update */ val gone = ArcadePack.hidden(c)
        for (id in g.keys()) runCatching { require(ID.matches(id)); val o = g.getJSONObject(id); val kind = o.getString("k"); if (kind != "pack" && "arc$id" in gone) return@runCatching; val at = place(c, id, kind) ?: return@runCatching; val f = o.getJSONObject("f"); val files = f.keys().asSequence().associateWith { f.getString(it) }
            require(files.isNotEmpty() && files.keys.none { it.startsWith("/") || '\\' in it || it.split('/').any { p -> p == ".." || p.isEmpty() } })
            // the size of each file is not in the list, so each is read; a few megabytes, twice a day at most
            val off = files.filter { (n, h) -> File(at, n).let { !it.isFile || sum(it) != h } }.keys
            if (off.isNotEmpty()) l += One(id, o.getString("n").take(60), o.getLong("size"), o.getString("sha"), kind, files, !at.isDirectory, kind != "pack" && at.isDirectory && off == setOf("cover.jpg")) }
        return l.sortedBy { it.name.lowercase() } }

    /** Looks for newer games: asks at most every six hours unless [force]; between that what is on the phone is held against the list kept. */
    suspend fun look(c: Context, force: Boolean = false) { val app = c.applicationContext; lock.withLock { runCatching { val p = prefs(app); val now = System.currentTimeMillis(); val f = listFile(app); val r = StoreInstaller.rev.value; if (!force && seenRev == r && now - seenAt in 0..600_000L) return; seenRev = r; seenAt = now
        if (force || now - p.getLong("at", 0L) !in 0..EVERY || !f.isFile) runCatching { val cn = openHttps(BASE + "games.json"); try { p.getString("etag", null)?.takeIf { f.isFile }?.let { cn.setRequestProperty("If-None-Match", it) }
                when (cn.responseCode) { 200 -> { val t = cn.inputStream.bufferedReader().use { it.readText() }; JSONObject(t).getJSONObject("games"); f.parentFile?.mkdirs(); f.writeText(t); p.edit().putString("etag", cn.getHeaderField("ETag")).putLong("at", now).apply() }; 304 -> p.edit().putLong("at", now).apply() } } finally { cn.disconnect() } }
        val (no, yes) = (if (f.isFile) read(f.readText(), app) else emptyList()).partition { p.getString("held_" + it.id, null) == it.sha }
        // a cover that a frame of the game took the place of comes back by itself, with no button
        val (back, rest) = yes.partition { it.coverOnly }
        waiting.value = rest; held.value = no; spares.value = readSpares(app)
        own(app, rest)
        back.forEach { g -> runCatching { try { cover(app, g, load(g)) } finally { moving.update { it - g.id } } } } } } }

    /** Puts back only the cover the game came with, read out of its zip and checked. */
    private fun cover(c: Context, g: One, b: ByteArray) { val at = place(c, g.id, g.kind) ?: error("no place"); val h = g.files["cover.jpg"] ?: error("no cover"); val t = File(at, ".cover.new")
        ZipInputStream(ByteArrayInputStream(b)).use { z -> while (true) { val e = z.nextEntry ?: break; if (e.name != "cover.jpg") continue; t.outputStream().use { z.copyTo(it) }; break } }
        try { require(t.isFile && sha256Hex(t) == h) { "file" }; val f = File(at, "cover.jpg"); if (!t.renameTo(f)) { t.copyTo(f, true) } } finally { t.delete() }
        val pkg = HtmlGames.PREFIX + "arc" + g.id
        c.getSharedPreferences("gameshots", Context.MODE_PRIVATE).edit().remove(pkg).apply(); GameShot.forget(pkg) }

    /** The game with this id as the list names it, whatever is on the phone; null when the list does not have it. */
    suspend fun named(c: Context, id: String): One? { val f = listFile(c); if (!f.isFile) look(c, true)
        return runCatching { val o = JSONObject(f.readText()).getJSONObject("games").getJSONObject(id); val files = o.map("f")
            require(o.getString("k") != "pack" && files.isNotEmpty() && files.keys.none { it.startsWith("/") || '\\' in it || it.split('/').any { p -> p == ".." || p.isEmpty() } })
            One(id, o.getString("n").take(60), o.getLong("size"), o.getString("sha"), o.getString("k"), files, true) }.getOrNull() }
    /** Fetches a deleted game back into its place; how far it is stands in [moving]. */
    fun bring(c: Context, g: One) { val b = try { load(g) } finally { moving.update { it - g.id } }; GameStore.placing { put(c, g, b); ArcadePack.show(c, "arc" + g.id) } }

    /** The games open now: their files are not changed under them. */
    val open: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()
    private const val FREE = 2_500_000L; private const val FREE_ALL = 15_000_000L
    /** What is newer comes by itself, like the rest of Pulse: all of it on Wi-Fi, a few small games where data is counted. One that failed waits for the button, one taken back stays taken back. */
    private fun own(c: Context, l: List<One>) { if (l.isEmpty() || prefs(c).getBoolean("byhand", false)) return
        val cm = c.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return; val paid = cm.isActiveNetworkMetered; var sum = 0L
        for (g in l.sortedBy { it.size }) { if (g.id in open || g.id in failed.value) continue; if (paid) { sum += g.size; if (g.kind == "pack" || g.size > FREE || sum > FREE_ALL) continue }; get(c, g) } }
    /** Asked when a game is closed: the next time it is opened it is the newest. */
    fun soon(c: Context) { val app = c.applicationContext; scope.launch { look(app) } }

    fun all(c: Context) = waiting.value.forEach { get(c, it) }
    /** Fetches one game and puts it in the old one's place. */
    fun get(c: Context, g: One) { val app = c.applicationContext; var mine = false; moving.update { m -> if (g.id in m) { mine = false; m } else { mine = true; m + (g.id to 0f) } }; if (!mine) return; failed.update { it - g.id }
        scope.launch { val ok = gate.withPermit { runCatching { val b = load(g); put(app, g, b); GameShot.forget(HtmlGames.PREFIX + "arc" + g.id) }.isSuccess }; moving.update { it - g.id }
            if (ok) { prefs(app).edit().remove("held_" + g.id).apply(); waiting.update { l -> l.filter { it.id != g.id } }; held.update { l -> l.filter { it.id != g.id } }; if (spareDir(app, g.id).isDirectory) spares.update { l -> (l.filter { it.id != g.id } + Spare(g.id, g.name)).sortedBy { it.name.lowercase() } }; StoreInstaller.rev.update { it + 1 } } else failed.update { it + g.id } } }

    private fun load(g: One): ByteArray { require(g.size in 1..60_000_000L); val cn = openHttps(BASE + g.id + ".zip"); try { require(cn.responseCode == 200); val out = java.io.ByteArrayOutputStream(g.size.toInt()); val buf = ByteArray(32 * 1024); cn.inputStream.use { s -> while (true) { val n = s.read(buf); if (n < 0) break; out.write(buf, 0, n); require(out.size() <= g.size); moving.update { m -> m + (g.id to out.size() / g.size.toFloat()) } } }
            return out.toByteArray().also { require(it.size.toLong() == g.size && sha256Hex(it) == g.sha) { "checksum" } } } finally { cn.disconnect() } }

    private fun put(c: Context, g: One, b: ByteArray) { val at = place(c, g.id, g.kind) ?: error("no place"); val tmp = File(at.parentFile, ".new-${g.id}"); tmp.deleteRecursively(); tmp.mkdirs()
        try { ZipInputStream(ByteArrayInputStream(b)).use { z -> while (true) { val e = z.nextEntry ?: break; val h = g.files[e.name] ?: continue; val f = File(tmp, e.name); f.parentFile?.mkdirs(); f.outputStream().use { z.copyTo(it) }; require(sha256Hex(f) == h) { "file" } } }
            require(g.files.keys.all { File(tmp, it).isFile })
            keep(c, g, at)
            // a pack keeps what the list does not name (VoxelCraft's pictures); a game keeps only a cover drawn on the phone
            if (g.kind != "pack" && at.isDirectory) { File(at, "cover.jpg").let { o -> if (o.isFile && "cover.jpg" !in g.files) o.copyTo(File(tmp, "cover.jpg"), true) }; swap(at, tmp, g.id) }
            else if (g.kind != "pack") require(tmp.renameTo(at))
            else try { for (n in g.files.keys) { val t = File(at, n); t.parentFile?.mkdirs(); val s = File(tmp, n); if (!s.renameTo(t)) s.copyTo(t, true) } } catch (e: Throwable) { runCatching { restore(c, g.id) }; throw e }
            require(g.files.all { (n, h) -> sha256Hex(File(at, n)) == h }) { "file" }
        } finally { tmp.deleteRecursively() } }

    /** The button beside the kinds of games: how many have a newer version; touched, they all come. Not there when there is none. */
    @Composable fun Pill(modifier: Modifier = Modifier) { val ctx = LocalContext.current; val l by waiting.collectAsState(); val m by moving.collectAsState(); val rev by StoreInstaller.rev.collectAsState()
        LaunchedEffect(rev) { kotlinx.coroutines.withContext(Dispatchers.IO) { look(ctx) } }
        if (l.isEmpty()) return
        val text = if (m.isEmpty()) tr("Update", "Güncelle") + "  ${l.size}" else "%${(m.values.sum() / m.size * 100).toInt()}"
        Row(modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFF2F7BE8)).clickable(enabled = m.isEmpty()) { all(ctx) }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { FluentIcon("download", Color.White, 15.dp); Text(text, color = Color.White, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 7.dp)) } }
}
