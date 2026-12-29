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
import com.umutk.pulse.FluentIcon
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

    class One(val id: String, val name: String, val size: Long, val sha: String, val kind: String, val files: Map<String, String>, /** Not on the phone yet. */ val fresh: Boolean)

    /** What there is to fetch, and how far each one being fetched is (0 to 1). */
    val waiting = MutableStateFlow<List<One>>(emptyList()); val moving = MutableStateFlow<Map<String, Float>>(emptyMap()); val failed = MutableStateFlow<Set<String>>(emptySet())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO); private val lock = Mutex()

    private var seenRev = -1; private var seenAt = 0L
    private fun prefs(c: Context) = c.getSharedPreferences("gamehub_updates", Context.MODE_PRIVATE)
    private fun listFile(c: Context) = File(c.filesDir, "gamehub/games.json")

    /** Where the files of a game are, or go. */
    private fun place(c: Context, id: String, kind: String): File? {
        if (kind == "pack") return StoreInstaller.dataDir(c, id).takeIf { it.isDirectory && VoxelPack.ready(c, id) }
        val now = ArcadePack.dir(c, "arc$id"); if (File(now, "index.html").isFile) return now
        val pack = if (ArcadePack.table("arc$id")) ArcadePack.TABLE else ArcadePack.ID
        return if (ArcadePack.current(c, pack)) StoreInstaller.dataDir(c, pack).takeIf { it.isDirectory }?.let { File(it, id) } else null
    }

    private fun read(text: String, c: Context): List<One> { val g = JSONObject(text).getJSONObject("games"); val l = ArrayList<One>()
        for (id in g.keys()) runCatching { require(ID.matches(id)); val o = g.getJSONObject(id); val kind = o.getString("k"); val at = place(c, id, kind) ?: return@runCatching; val f = o.getJSONObject("f"); val files = f.keys().asSequence().associateWith { f.getString(it) }
            require(files.isNotEmpty() && files.keys.none { it.startsWith("/") || '\\' in it || it.split('/').any { p -> p == ".." || p.isEmpty() } })
            // the size of each file is not in the list, so each is read; a few megabytes, twice a day at most
            if (files.any { (n, h) -> File(at, n).let { !it.isFile || sha256Hex(it) != h } }) l += One(id, o.getString("n").take(60), o.getLong("size"), o.getString("sha"), kind, files, !at.isDirectory) }
        return l.sortedBy { it.name.lowercase() } }

    /** Looks for newer games: asks at most every six hours unless [force]; between that what is on the phone is held against the list kept. */
    suspend fun look(c: Context, force: Boolean = false) { val app = c.applicationContext; lock.withLock { runCatching { val p = prefs(app); val now = System.currentTimeMillis(); val f = listFile(app); val r = StoreInstaller.rev.value; if (!force && seenRev == r && now - seenAt in 0..600_000L) return; seenRev = r; seenAt = now
        if (force || now - p.getLong("at", 0L) !in 0..EVERY || !f.isFile) runCatching { val cn = openHttps(BASE + "games.json"); try { p.getString("etag", null)?.takeIf { f.isFile }?.let { cn.setRequestProperty("If-None-Match", it) }
                when (cn.responseCode) { 200 -> { val t = cn.inputStream.bufferedReader().use { it.readText() }; JSONObject(t).getJSONObject("games"); f.parentFile?.mkdirs(); f.writeText(t); p.edit().putString("etag", cn.getHeaderField("ETag")).putLong("at", now).apply() }; 304 -> p.edit().putLong("at", now).apply() } } finally { cn.disconnect() } }
        waiting.value = if (f.isFile) read(f.readText(), app) else emptyList() } } }

    fun all(c: Context) = waiting.value.forEach { get(c, it) }
    /** Fetches one game and puts it in the old one's place. */
    fun get(c: Context, g: One) { val app = c.applicationContext; var mine = false; moving.update { m -> if (g.id in m) { mine = false; m } else { mine = true; m + (g.id to 0f) } }; if (!mine) return; failed.update { it - g.id }
        scope.launch { val ok = runCatching { val b = load(g); put(app, g, b) }.isSuccess; moving.update { it - g.id }
            if (ok) { waiting.update { l -> l.filter { it.id != g.id } }; StoreInstaller.rev.update { it + 1 } } else failed.update { it + g.id } } }

    private fun load(g: One): ByteArray { require(g.size in 1..60_000_000L); val cn = openHttps(BASE + g.id + ".zip"); try { require(cn.responseCode == 200); val out = java.io.ByteArrayOutputStream(g.size.toInt()); val buf = ByteArray(32 * 1024); cn.inputStream.use { s -> while (true) { val n = s.read(buf); if (n < 0) break; out.write(buf, 0, n); require(out.size() <= g.size); moving.update { m -> m + (g.id to out.size() / g.size.toFloat()) } } }
            return out.toByteArray().also { require(it.size.toLong() == g.size && sha256Hex(it) == g.sha) { "checksum" } } } finally { cn.disconnect() } }

    private fun put(c: Context, g: One, b: ByteArray) { val at = place(c, g.id, g.kind) ?: error("no place"); val tmp = File(at.parentFile, ".new-${g.id}"); tmp.deleteRecursively(); tmp.mkdirs()
        try { ZipInputStream(ByteArrayInputStream(b)).use { z -> while (true) { val e = z.nextEntry ?: break; val h = g.files[e.name] ?: continue; val f = File(tmp, e.name); f.parentFile?.mkdirs(); f.outputStream().use { z.copyTo(it) }; require(sha256Hex(f) == h) { "file" } } }
            require(g.files.keys.all { File(tmp, it).isFile })
            // a pack keeps what the list does not name (VoxelCraft's pictures); a game keeps only a cover drawn on the phone
            if (g.kind != "pack" && at.isDirectory) { File(at, "cover.jpg").let { o -> if (o.isFile && "cover.jpg" !in g.files) o.copyTo(File(tmp, "cover.jpg"), true) }; val old = File(at.parentFile, ".old-${g.id}"); old.deleteRecursively(); require(at.renameTo(old)); if (!tmp.renameTo(at)) { old.renameTo(at); error("rename") }; old.deleteRecursively() }
            else if (g.kind != "pack") require(tmp.renameTo(at))
            else for (n in g.files.keys) { val t = File(at, n); t.parentFile?.mkdirs(); val s = File(tmp, n); if (!s.renameTo(t)) s.copyTo(t, true) }
        } finally { tmp.deleteRecursively() } }

    /** The button beside the kinds of games: how many have a newer version; touched, they all come. Not there when there is none. */
    @Composable fun Pill(modifier: Modifier = Modifier) { val ctx = LocalContext.current; val l by waiting.collectAsState(); val m by moving.collectAsState(); val rev by StoreInstaller.rev.collectAsState()
        LaunchedEffect(rev) { kotlinx.coroutines.withContext(Dispatchers.IO) { look(ctx) } }
        if (l.isEmpty()) return
        val text = if (m.isEmpty()) tr("Update", "Güncelle") + "  ${l.size}" else "%${(m.values.sum() / m.size * 100).toInt()}"
        Row(modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFF2F7BE8)).clickable(enabled = m.isEmpty()) { all(ctx) }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { FluentIcon("download", Color.White, 15.dp); Text(text, color = Color.White, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 7.dp)) } }
}
