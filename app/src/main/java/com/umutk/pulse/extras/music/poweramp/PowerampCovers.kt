package com.umutk.pulse.extras.music.poweramp

import androidx.compose.runtime.mutableIntStateOf
import android.content.Context
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.umutk.pulse.extras.music.Track
import com.umutk.pulse.extras.music.forgetArt
import com.umutk.pulse.tr
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Album art the user picked online. Saved per track in the files dir and read before the embedded cover. */
internal object PowerampCovers {
    /** One search result: a 100 px thumbnail and the 600 px artwork, with the artist and the album or song name it belongs to (to check a match). */
    class Hit(val thumb: String, val big: String, val artist: String = "", val name: String = "")

    /**
     * The covers are kept once per picture: songs of one album that share the same art point to one file (art/<content hash>.jpg) through a tiny
     * <song hash>.ref note, so twenty songs of an album take one picture, not twenty. The folder lives outside app data (BigFiles, "music_covers").
     * Covers of older builds (covers/<song hash>.jpg in the app's files, one copy per song) are folded in once by [tidy].
     */
    private fun hashOf(s: String) = MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
    private fun hashOf(b: ByteArray) = MessageDigest.getInstance("SHA-1").digest(b).joinToString("") { "%02x".format(it) }
    private fun dir(c: Context) = com.umutk.pulse.BigFiles.dir(c, "music_covers")
    private fun art(c: Context) = File(dir(c), "art")
    private fun legacy(c: Context) = File(c.filesDir, "covers")
    private val SONG = Regex("^[0-9a-f]{40}$")

    /** The cover file of [path], or null when none was picked or found. */
    private fun fileFor(c: Context, path: String): File? {
        val h = hashOf(path)
        File(dir(c), "$h.ref").takeIf { it.isFile }?.let { r -> runCatching { File(art(c), r.readText().trim()) }.getOrNull()?.takeIf { it.isFile }?.let { return it } }
        return File(legacy(c), "$h.jpg").takeIf { it.isFile }
    }

    /** The saved cover picture of [path] as a file, or null when there is none. */
    fun jpgOf(c: Context, path: String): File? = fileFor(c, path)

    /** The saved cover of [path], or null when none was picked (or the file no longer decodes). */
    fun saved(c: Context, path: String): ImageBitmap? =
        fileFor(c, path)?.let { BitmapFactory.decodeFile(it.path)?.asImageBitmap() }

    /** The saved cover at most about 512 px, for the song lists: a full-size picture takes megabytes for each row on screen. */
    fun savedSmall(c: Context, path: String): ImageBitmap? {
        val f = fileFor(c, path) ?: return null
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, o)
        var s = 1
        while (o.outWidth / (s * 2) >= 512) s *= 2
        return BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s })?.asImageBitmap()
    }

    /** A picture at most 512 px, as a JPEG of quality 80 (the lists never show more); the bytes as they are when that is not smaller. */
    private fun small(jpg: ByteArray): ByteArray = runCatching {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpg, 0, jpg.size, o)
        var ss = 1; while (maxOf(o.outWidth, o.outHeight) / (ss * 2) >= 512) ss *= 2
        val bmp = BitmapFactory.decodeByteArray(jpg, 0, jpg.size, BitmapFactory.Options().apply { inSampleSize = ss }) ?: return@runCatching null
        val side = maxOf(bmp.width, bmp.height)
        val out = if (side > 512) android.graphics.Bitmap.createScaledBitmap(bmp, bmp.width * 512 / side, bmp.height * 512 / side, true) else bmp
        val bo = java.io.ByteArrayOutputStream(); out.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, bo)
        bo.toByteArray().takeIf { it.size < jpg.size }
    }.getOrNull() ?: jpg

    /** Keeps [bytes] once (art/<content hash>.jpg) and points [h] (a song's hash) at it. */
    @Synchronized
    private fun keep(c: Context, h: String, bytes: ByteArray) {
        val name = hashOf(bytes) + ".jpg"
        val blob = File(art(c), name)
        if (!blob.isFile) { blob.parentFile?.mkdirs(); val tmp = File(blob.path + ".part"); tmp.writeBytes(bytes); tmp.renameTo(blob) }
        File(dir(c), "$h.ref").apply { parentFile?.mkdirs() }.writeText(name)
        File(legacy(c), "$h.jpg").delete()
    }

    fun save(c: Context, path: String, jpg: ByteArray) {
        // the pictures found online come at 600 px and 100-200 KB each: they are kept at 512 px, a JPEG of about 50 KB
        keep(c, hashOf(path), small(jpg))
        forgetArt(path)
        // the cover goes into the song itself (MP3s that can be written); the app keeps its copy only for a song that cannot take it
        runCatching { com.umutk.pulse.extras.music.CoverEmbed.embedSaved(c, path) }
    }

    /**
     * Once per start (off the main thread): the one-copy-per-song covers of older builds become one shared picture each (and shrink to 512 px),
     * their "found nothing" marks move along, and pictures no song points to any more are deleted. The book covers in the same old folder stay.
     */
    @Synchronized
    fun tidy(c: Context) = runCatching {
        val old = legacy(c)
        old.listFiles()?.forEach { f ->
            val h = f.nameWithoutExtension
            if (!SONG.matches(h)) return@forEach
            when (f.extension) {
                "jpg" -> runCatching { keep(c, h, small(f.readBytes())) }
                "miss" -> runCatching { val d = File(dir(c), f.name); d.parentFile?.mkdirs(); if (!d.exists()) d.writeText(""); d.setLastModified(f.lastModified()); f.delete() }
            }
        }
        val used = dir(c).listFiles { f -> f.name.endsWith(".ref") }?.mapNotNull { runCatching { it.readText().trim() }.getOrNull() }?.toHashSet() ?: return@runCatching
        art(c).listFiles()?.forEach { if (it.name !in used) it.delete() }
    }

    /** Deletes every saved cover (the ones picked and the ones downloaded) and the "found nothing" marks; the embedded pictures stay. Returns how many songs lost one. */
    fun clearAll(c: Context): Int {
        val d = dir(c)
        var n = d.listFiles { f -> f.name.endsWith(".ref") }?.size ?: 0
        d.deleteRecursively()
        legacy(c).listFiles { f -> SONG.matches(f.nameWithoutExtension) }?.forEach { if (it.extension == "jpg") n++; it.delete() }
        com.umutk.pulse.extras.music.forgetAllArt()
        return n
    }

    /** [path] lets go of its saved cover (the shared picture goes at the next [tidy] when no other song points to it). */
    fun forget(c: Context, path: String) {
        val h = hashOf(path)
        File(dir(c), "$h.ref").delete()
        File(legacy(c), "$h.jpg").delete()
    }

    private fun missFile(c: Context, path: String) = File(dir(c), hashOf(path) + ".miss")

    /** Marker that an online lookup for [path] found nothing; [CoverFetch] retries after a week. */
    internal fun markMiss(c: Context, path: String) {
        val f = missFile(c, path)
        f.parentFile?.mkdirs()
        f.writeText("")
    }

    internal fun missTime(c: Context, path: String): Long =
        missFile(c, path).takeIf { it.isFile }?.lastModified() ?: File(legacy(c), hashOf(path) + ".miss").takeIf { it.isFile }?.lastModified() ?: 0L

    /** The pictures the picker has downloaded: each one is fetched once, Apply saves this copy, and closing the picker drops the rest. */
    private val fetched = LinkedHashMap<String, ByteArray>()

    fun fetch(url: String): ByteArray {
        synchronized(fetched) { fetched[url] }?.let { return it }
        val con = URL(url).openConnection() as HttpURLConnection
        val bytes = try {
            con.connectTimeout = 10_000
            con.readTimeout = 10_000
            // MusicBrainz and the Cover Art Archive ask every program to say who it is
            con.setRequestProperty("User-Agent", "Pulse/1.0 (github.com/xUmutKx/Pulse)")
            con.inputStream.use { it.readBytes() }
        } finally {
            con.disconnect()
        }
        synchronized(fetched) { fetched[url] = bytes; while (fetched.size > 40) fetched.remove(fetched.keys.first()) }
        return bytes
    }

    /** Forgets the downloaded pictures of the picker (the ones not applied are removed). */
    fun dropFetched() = synchronized(fetched) { fetched.clear() }

    fun image(url: String): ImageBitmap? = runCatching {
        val b = fetch(url)
        BitmapFactory.decodeByteArray(b, 0, b.size)?.asImageBitmap()
    }.getOrNull()

    /** Every service that has covers, one after the other (iTunes, Deezer, MusicBrainz with the Cover Art Archive; none needs a key); the same record from two of them is listed once. */
    fun search(term: String, entity: String): List<Hit> {
        // the three services are asked at the same time (not one after the other): the wait is the slowest one, not the three added up
        val pool = java.util.concurrent.Executors.newFixedThreadPool(3)
        val all = try {
            val i = pool.submit(java.util.concurrent.Callable { searchItunes(term, entity) })
            val d = pool.submit(java.util.concurrent.Callable { searchDeezer(term, entity) })
            val m = pool.submit(java.util.concurrent.Callable { if (entity == "album") searchBrainz(term) else emptyList() })
            runCatching { i.get() }.getOrDefault(emptyList()) + runCatching { d.get() }.getOrDefault(emptyList()) + runCatching { m.get() }.getOrDefault(emptyList())
        } finally { pool.shutdown() }
        fun key(h: Hit) = (h.artist + h.name).lowercase().filter { it.isLetterOrDigit() }
        return all.distinctBy { key(it) }.take(24)
    }

    /** Deezer search (no key): albums, or songs with the cover of their album. */
    private fun searchDeezer(term: String, entity: String): List<Hit> = runCatching {
        val q = URLEncoder.encode(term, "UTF-8")
        val data = JSONObject(String(fetch(if (entity == "album") "https://api.deezer.com/search/album?q=$q&limit=10" else "https://api.deezer.com/search?q=$q&limit=10"))).getJSONArray("data")
        (0 until data.length()).mapNotNull { i ->
            val o = data.getJSONObject(i)
            val alb = if (entity == "album") o else o.optJSONObject("album") ?: return@mapNotNull null
            val big = alb.optString("cover_xl").ifBlank { alb.optString("cover_big") }
            if (big.isBlank() || big.contains("/images/cover//")) return@mapNotNull null
            Hit(alb.optString("cover_medium").ifBlank { big }, big, o.optJSONObject("artist")?.optString("name").orEmpty(), if (entity == "album") o.optString("title") else o.optString("title"))
        }
    }.getOrDefault(emptyList())

    /** MusicBrainz release groups with the Cover Art Archive's front picture (no key). A group without a picture shows as a failed download, so these come last. */
    private fun searchBrainz(term: String): List<Hit> = runCatching {
        val res = JSONObject(String(fetch("https://musicbrainz.org/ws/2/release-group/?query=${URLEncoder.encode(term, "UTF-8")}&fmt=json&limit=5"))).getJSONArray("release-groups")
        (0 until res.length()).mapNotNull { i ->
            val o = res.getJSONObject(i)
            val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val artist = o.optJSONArray("artist-credit")?.optJSONObject(0)?.optString("name").orEmpty()
            Hit("https://coverartarchive.org/release-group/$id/front-250", "https://coverartarchive.org/release-group/$id/front-500", artist, o.optString("title"))
        }
    }.getOrDefault(emptyList())

    /** iTunes Search API (no key). Empty on any failure. */
    private fun searchItunes(term: String, entity: String): List<Hit> = runCatching {
        val url = "https://itunes.apple.com/search?term=${URLEncoder.encode(term, "UTF-8")}&entity=$entity&limit=10"
        val res = JSONObject(String(fetch(url))).getJSONArray("results")
        (0 until res.length()).mapNotNull { i ->
            val o = res.getJSONObject(i)
            o.optString("artworkUrl100").takeIf { it.isNotBlank() }
                ?.let { Hit(it, it.replace("100x100bb", "600x600bb"), o.optString("artistName"), if (entity == "song") o.optString("trackName") else o.optString("collectionName")) }
        }
    }.getOrDefault(emptyList())
}

/** Grid of online album art for [track]; tapping one saves it as the track's cover. */
@Composable
internal fun CoverArtDialog(track0: Track, style: PowerampStyle, onSaved: () -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    // the names follow the song handed in: after a tag edit the caller passes the edited song, and the search starts again with its new names
    val track = track0
    val scope = rememberCoroutineScope()
    val album = track.album?.takeIf { it.isNotBlank() }
    // the names the search uses; the fields under "No results" change them for another try
    var qArtist by remember(track.artist) { mutableStateOf(track.artist.orEmpty()) }
    // the song's own name first (not the album, which is often the folder's name); the album is tried after the song
    var qName by remember(track.album, track.title) { mutableStateOf(track.displayName()) }
    var attempt by remember { mutableIntStateOf(0) }
    var hits by remember { mutableStateOf<List<PowerampCovers.Hit>?>(null) }
    var saving by remember { mutableStateOf(false) }
    // a tap on a picture opens it large first; Apply puts it on the song
    var chosen by remember { mutableStateOf<PowerampCovers.Hit?>(null) }
    // the downloaded pictures stay only while the picker is open
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { PowerampCovers.dropFetched() } }
    LaunchedEffect(track.path, attempt, track.artist, track.album, track.title) {
        hits = null
        hits = withContext(Dispatchers.IO) {
            // the song first: artist and name, the name alone, the artist and the song title, the song title alone; then the album (with its artist, then alone)
            val songTries = listOf(listOf(qArtist, qName), listOf(qName), listOf(qArtist, track.displayName()), listOf(track.displayName()))
                .map { it.filter { w -> w.isNotBlank() }.joinToString(" ") }.filter { it.isNotBlank() }.distinct()
            val albumTries = listOfNotNull(album?.let { "$qArtist $it".trim() }, album).distinct()
            songTries.firstNotNullOfOrNull { t -> PowerampCovers.search(t, "song").takeIf { it.isNotEmpty() } }
                ?: albumTries.firstNotNullOfOrNull { t -> PowerampCovers.search(t, "album").takeIf { it.isNotEmpty() } }
                ?: songTries.firstNotNullOfOrNull { t -> PowerampCovers.search(t, "album").takeIf { it.isNotEmpty() } }
                ?: emptyList()
        }
    }
    Dialog(onDismissRequest = { if (!saving) onClose() }) {
        Column(
            Modifier.fillMaxWidth(.92f).clip(RoundedCornerShape(22.dp)).background(Color(0xFF161616)).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(tr("Album art", "Albüm kapağı"), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            // a cover drawn by the app (CoverArt): a background, about ten things from the song's genre and its name; Another draws a new one, Use this keeps it
            var variant by remember { mutableIntStateOf(0) }
            // the pencil opens hand choices: genre, background, layout, title (each "Auto" leaves it to chance)
            var editing by remember { mutableStateOf(false) }
            var pGenre by remember { mutableIntStateOf(-1) }
            var pBack by remember { mutableIntStateOf(-1) }
            var pLay by remember { mutableIntStateOf(-1) }
            var pTitle by remember { mutableStateOf(true) }
            var pScene by remember { mutableIntStateOf(-1) }
            // people on or off (starts as in Settings): off leaves only graphics, patterns and instruments
            var pPeople by remember { mutableStateOf(com.umutk.pulse.extras.music.MusicSettings.coverPeople(ctx)) }
            val made = remember(track.path, variant, pGenre, pBack, pLay, pTitle, pScene, pPeople) { runCatching {
                com.umutk.pulse.extras.music.CoverArt.make(track, 512, variant, com.umutk.pulse.extras.music.CoverArt.Pick(
                    com.umutk.pulse.extras.music.CoverArt.Genre.values().getOrNull(pGenre), pBack.takeIf { it >= 0 }, pLay.takeIf { it >= 0 }, pTitle, pScene.takeIf { it >= 0 }?.let { if (it < 40) it else 100 + it - 40 }, pPeople))
            }.getOrNull() }
            Column(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                made?.let { androidx.compose.foundation.Image(it.asImageBitmap(), null, Modifier.fillMaxWidth(.72f).aspectRatio(1f).clip(RoundedCornerShape(14.dp))) }
                if (editing) Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    val auto = tr("Auto", "Otomatik")
                    @Composable fun cyc(icon: String, name: String, value: String, on: () -> Unit) = Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = on).padding(horizontal = 8.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        com.umutk.pulse.PIcon(icon, Color.White.copy(alpha = .7f), 18.dp)
                        Text(name, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(start = 10.dp))
                        Text(value, color = Color.White.copy(alpha = .6f), fontSize = 13.sp)
                    }
                    val genres = com.umutk.pulse.extras.music.CoverArt.Genre.values()
                    cyc("music", tr("Style", "Tarz"), genres.getOrNull(pGenre)?.name?.lowercase()?.replaceFirstChar { it.uppercase() } ?: auto) { pGenre = if (pGenre + 1 >= genres.size) -1 else pGenre + 1 }
                    val scenes = listOf(tr("Graphic", "Grafik"), tr("Smoke", "Duman"), tr("Stage", "Sahne"), tr("Horizon", "Ufuk"), tr("Concert", "Konser"), tr("Instruments", "Enstrümanlar"), tr("Classic", "Klasik"), tr("Graffiti", "Grafiti"),
                        tr("Swiss poster", "İsviçre afişi"), tr("Retro sun", "Retro güneş"), tr("Torn paper", "Yırtık kâğıt"), tr("Contours", "Eş yükselti"), tr("Pop art", "Pop art"), tr("Watercolour", "Suluboya"),
                        tr("Sky", "Gökyüzü"), tr("Mountains", "Dağlar"), tr("Waves", "Dalgalar"), tr("Forest", "Orman"), tr("Painting", "Tablo"), tr("Oil paint", "Yağlı boya"), "Bauhaus", tr("Minimal", "Minimal"),
                        tr("Drips", "Damlalar"), tr("Desert", "Çöl"), tr("Skyline", "Şehir silueti"), tr("Meadow", "Çayır"), tr("Vinyl", "Plak"), tr("Neon", "Neon"), tr("Bokeh", "Bokeh"), tr("Colour bands", "Renk bantları"),
                        tr("Aurora", "Kutup ışığı"), tr("Bubbles", "Baloncuklar"), tr("Chair in the sea", "Denizde sandalye"), tr("Citrus sun", "Narenciye güneş"), tr("Balloon and stone", "Balon ve taş"),
                        tr("Door in a field", "Tarlada kapı"), tr("Stair to the moon", "Aya merdiven"), tr("Cactus moon", "Kaktüs ve ay"), tr("Fruit grid", "Meyve ızgarası"), tr("Paper plane", "Kâğıt uçak")) +
                        com.umutk.pulse.extras.music.CoverStyles.NAMES.map { (en, t) -> tr(en, t) }
                    cyc("users", tr("People", "İnsanlar"), if (pPeople) tr("On", "Açık") else tr("Off", "Kapalı")) { pPeople = !pPeople; if (!pPeople && pScene in 1..4) pScene = -1 }
                    cyc("image", tr("Scene", "Sahne"), scenes.getOrNull(pScene) ?: auto) { pScene = if (pScene + 1 >= scenes.size) -1 else pScene + 1 }
                    cyc("palette", tr("Background", "Arka plan"), if (pBack < 0) auto else "${pBack + 1}") { pBack = if (pBack + 1 >= 9) -1 else pBack + 1 }
                    cyc("view", tr("Layout", "Düzen"), if (pLay < 0) auto else "${pLay + 1}") { pLay = if (pLay + 1 >= 3) -1 else pLay + 1 }
                    cyc("rename", tr("Title", "Başlık"), if (pTitle) tr("On", "Açık") else tr("Off", "Kapalı")) { pTitle = !pTitle }
                }
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Another", "Başka"), color = Color.White, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0x33FFFFFF)).clickable { variant++ }.padding(horizontal = 16.dp, vertical = 8.dp))
                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).background(if (editing) Color.White.copy(alpha = .4f) else Color(0x33FFFFFF)).clickable { editing = !editing }, Alignment.Center) {
                        com.umutk.pulse.PIcon("edit", Color.White, 18.dp)
                    }
                    Text(tr("Use this", "Bunu kullan"), color = Color.Black, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(Color.White).clickable {
                        val b = made ?: return@clickable
                        saving = true
                        scope.launch {
                            withContext(Dispatchers.IO) { runCatching { val o = java.io.ByteArrayOutputStream(); b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, o); PowerampCovers.save(ctx, track.path, o.toByteArray()) } }
                            saving = false; onSaved(); onClose()
                        }
                    }.padding(horizontal = 16.dp, vertical = 8.dp))
                }
            }
            // the names can always be spelled another way: artist and song (or album), then search again
            if (hits?.isNotEmpty() == true) Column(Modifier.padding(bottom = 10.dp)) {
                @Composable fun f2(v: String, hint: String, on: (String) -> Unit) = androidx.compose.foundation.text.BasicTextField(
                    v, on, singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = .1f)).padding(horizontal = 12.dp, vertical = 8.dp),
                    decorationBox = { inner -> if (v.isEmpty()) Text(hint, color = Color.White.copy(alpha = .4f), fontSize = 14.sp); inner() })
                f2(qArtist, tr("Artist", "Sanatçı")) { qArtist = it }
                f2(qName, tr("Song or album", "Şarkı ya da albüm")) { qName = it }
                Text(tr("Search again", "Tekrar ara"), color = Color.Black, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp).align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(20.dp)).background(Color.White).clickable { attempt++ }.padding(horizontal = 18.dp, vertical = 7.dp))
            }
            val list = hits
            val pick = chosen
            when {
                pick != null && !saving -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    val big by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, pick.big) { value = withContext(Dispatchers.IO) { PowerampCovers.image(pick.big) } }
                    Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .08f)), Alignment.Center) {
                        big?.let { androidx.compose.foundation.Image(it, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) }
                            ?: CircularProgressIndicator(Modifier.size(28.dp), color = style.accent, strokeWidth = 2.dp)
                    }
                    Text(listOf(pick.name, pick.artist).filter { it.isNotBlank() }.joinToString(" · "), color = style.textDim, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(tr("Back", "Geri"), color = Color.White, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = .14f)).clickable { chosen = null }.padding(horizontal = 22.dp, vertical = 9.dp))
                        Text(tr("Apply", "Uygula"), color = Color.Black, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(Color.White).clickable(enabled = big != null) {
                            saving = true
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { runCatching { PowerampCovers.save(ctx, track.path, PowerampCovers.fetch(pick.big)) }.isSuccess }
                                // the picture goes into the song's own file too (MP3; checked against a copy, see CoverEmbed), and every screen reads the cover again
                                if (ok) {
                                    withContext(Dispatchers.IO) { runCatching { if (com.umutk.pulse.extras.music.CoverEmbed.embed(ctx, track)) android.media.MediaScannerConnection.scanFile(ctx.applicationContext, arrayOf(track.path), null, null) } }
                                    com.umutk.pulse.extras.music.dropArt(track.path)
                                    com.umutk.pulse.extras.music.MusicEdits.rev.intValue++
                                }
                                saving = false
                                PowerampCovers.dropFetched()
                                if (ok) { onSaved(); onClose() } else Toast.makeText(ctx, tr("Could not download", "İndirilemedi"), Toast.LENGTH_SHORT).show()
                            }
                        }.padding(horizontal = 22.dp, vertical = 9.dp))
                    }
                }
                list == null || saving -> Box(Modifier.fillMaxWidth().height(160.dp), Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp), color = style.accent, strokeWidth = 2.dp)
                }
                list.isEmpty() -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(tr("No results", "Sonuç yok"), color = style.textDim, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                    @Composable fun field(v: String, hint: String, on: (String) -> Unit) = androidx.compose.foundation.text.BasicTextField(
                        v, on, singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 15.sp),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = .1f)).padding(horizontal = 12.dp, vertical = 10.dp),
                        decorationBox = { inner -> if (v.isEmpty()) Text(hint, color = Color.White.copy(alpha = .4f), fontSize = 15.sp); inner() })
                    field(qArtist, tr("Artist", "Sanatçı")) { qArtist = it }
                    field(qName, tr("Song or album", "Şarkı ya da albüm")) { qName = it }
                    Text(tr("Search again", "Tekrar ara"), color = Color.Black, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp)
                        .clip(RoundedCornerShape(20.dp)).background(Color.White).clickable { attempt++ }.padding(horizontal = 20.dp, vertical = 9.dp))
                }
                else -> Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    list.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { h ->
                                CoverThumb(h.thumb, Modifier.weight(1f)) { chosen = h }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverThumb(url: String, modifier: Modifier, onClick: () -> Unit) {
    val img by produceState<ImageBitmap?>(null, url) { value = withContext(Dispatchers.IO) { PowerampCovers.image(url) } }
    Box(
        modifier.aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(Color(0xFF2A2A2A)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        img?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}
