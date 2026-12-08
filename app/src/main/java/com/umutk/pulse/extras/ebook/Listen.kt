package com.umutk.pulse.extras.ebook

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Listening in the Book reader: audiobooks (a folder of chapters, or one long file) found on the phone or added by hand, and podcasts (searched in the
 * public podcast directory or added by their RSS address). An audiobook can be tied to the same book as text: the player opens it, the reader has a
 * listen button. Everything is kept on the phone (positions, subscriptions, downloads under Podcasts/).
 */

/** One file of an audiobook (a chapter) or one podcast episode. */
data class LTrack(val title: String, val uri: String, val durMs: Long = 0)

/** Something to listen to: an audiobook (its chapters) or one podcast episode (one track). */
data class LItem(val id: String, val title: String, val author: String, val cover: String?, val tracks: List<LTrack>, val podcast: Boolean = false) {
    val totalMs: Long get() = tracks.sumOf { it.durMs }
}

/** A podcast followed: its feed and how it shows. */
data class LShow(val feed: String, val title: String, val author: String, val image: String)

/** One episode of a podcast feed. */
data class LEpisode(val guid: String, val title: String, val url: String, val date: Long, val durMs: Long, val desc: String, val image: String?)

private val AUDIO_EXT = setOf("mp3", "m4a", "m4b", "aac", "ogg", "opus", "flac", "wav", "mka", "wma")

object ListenStore {
    private fun sp(c: Context) = c.getSharedPreferences("listen", Context.MODE_PRIVATE)

    // ---- audiobooks ----

    private fun itemJson(i: LItem) = JSONObject().put("id", i.id).put("t", i.title).put("a", i.author).put("c", i.cover ?: "").put("p", i.podcast)
        .put("k", JSONArray().apply { i.tracks.forEach { put(JSONObject().put("t", it.title).put("u", it.uri).put("d", it.durMs)) } })
    private fun itemOf(o: JSONObject) = LItem(o.optString("id"), o.optString("t"), o.optString("a"), o.optString("c").ifBlank { null },
        o.optJSONArray("k")?.let { a -> (0 until a.length()).map { a.getJSONObject(it).let { t -> LTrack(t.optString("t"), t.optString("u"), t.optLong("d")) } } } ?: emptyList(), o.optBoolean("p"))

    fun books(c: Context): List<LItem> = runCatching { JSONArray(sp(c).getString("books", "[]")).let { a -> (0 until a.length()).map { itemOf(a.getJSONObject(it)) } } }.getOrDefault(emptyList())
    fun saveBooks(c: Context, l: List<LItem>) { sp(c).edit().putString("books", JSONArray().apply { l.forEach { put(itemJson(it)) } }.toString()).apply() }
    fun removeBook(c: Context, id: String) { saveBooks(c, books(c).filter { it.id != id }); sp(c).edit().remove("pos_$id").remove("link_$id").apply() }

    /** The folders audiobooks usually live in: each folder with audio files is one book (its files the chapters), a lone long file is one too. */
    fun scan(c: Context): List<LItem> {
        val root = Environment.getExternalStorageDirectory()
        val dirs = listOf("Audiobooks", "Audiobook", "Sesli kitaplar", "Download/Audiobooks", "Music/Audiobooks", "Books/Audiobooks", "Documents/Audiobooks")
            .map { File(root, it) } + Environment.getExternalStoragePublicDirectory("Audiobooks")
        val found = LinkedHashMap<String, LItem>()
        fun audio(f: File) = f.isFile && f.extension.lowercase() in AUDIO_EXT
        fun walk(d: File, depth: Int) {
            val files = d.listFiles()?.sortedWith(compareBy(NaturalOrder) { it.name }) ?: return
            val audios = files.filter(::audio)
            // a folder of chapters is one book; single big files (m4b, or a folder holding several whole books) are a book each
            if (audios.size == 1 || audios.isNotEmpty() && audios.all { it.extension.equals("m4b", true) }) audios.forEach { f -> found[f.absolutePath] = bookOf(c, f.nameWithoutExtension, listOf(f), d) }
            else if (audios.isNotEmpty()) found[d.absolutePath] = bookOf(c, d.name, audios, d)
            if (depth < 3) files.filter { it.isDirectory && !it.name.startsWith(".") }.forEach { walk(it, depth + 1) }
        }
        dirs.distinctBy { it.absolutePath }.filter { it.isDirectory }.forEach { walk(it, 0) }
        // books added by hand stay; the found ones keep their place and their known lengths
        val old = books(c).associateBy { it.id }
        val merged = old.values.filter { it.id.startsWith("pick:") } + found.values.map { n -> old[n.id]?.takeIf { it.tracks.size == n.tracks.size } ?: n }
        saveBooks(c, merged)
        return merged
    }

    /** A book made of the files picked by hand. */
    fun addPicked(c: Context, uris: List<Uri>): LItem? {
        if (uris.isEmpty()) return null
        uris.forEach { runCatching { c.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) } }
        val names = uris.map { u -> nameOf(c, u) }
        val sorted = uris.zip(names).sortedWith(compareBy(NaturalOrder) { it.second })
        val title = if (sorted.size == 1) sorted[0].second.substringBeforeLast('.') else commonTitle(sorted.map { it.second.substringBeforeLast('.') })
        val tracks = sorted.map { (u, n) -> LTrack(n.substringBeforeLast('.'), u.toString(), durOf(c, u.toString())) }
        val meta = metaOf(c, tracks.first().uri)
        val item = LItem("pick:" + sorted.first().first, meta.first?.takeIf { sorted.size > 1 } ?: title, meta.second ?: "", artOf(c, tracks.first().uri, null), tracks)
        saveBooks(c, books(c).filter { it.id != item.id } + item)
        return item
    }

    private fun commonTitle(n: List<String>): String {
        var p = n.first(); for (s in n) while (!s.startsWith(p) && p.isNotEmpty()) p = p.dropLast(1)
        return p.trim(' ', '-', '_', '.', '0', '1', '2', '3', '4', '5', '6', '7', '8', '9').ifBlank { n.first() }
    }

    private fun nameOf(c: Context, u: Uri): String = runCatching {
        c.contentResolver.query(u, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
    }.getOrNull() ?: u.lastPathSegment?.substringAfterLast('/') ?: "Audio"

    private fun bookOf(c: Context, name: String, files: List<File>, dir: File): LItem {
        val first = files.first().absolutePath
        val (album, artist) = metaOf(c, first)
        val coverFile = dir.listFiles()?.firstOrNull { it.isFile && it.nameWithoutExtension.lowercase() in setOf("cover", "folder", "front", "kapak") && it.extension.lowercase() in setOf("jpg", "jpeg", "png", "webp") }
        return LItem(if (files.size == 1) first else dir.absolutePath, (if (files.size > 1) album else null) ?: name, artist ?: "",
            coverFile?.absolutePath ?: artOf(c, first, null), files.map { LTrack(it.nameWithoutExtension, it.absolutePath, durOf(c, it.absolutePath)) })
    }

    private fun retriever(c: Context, src: String): android.media.MediaMetadataRetriever? = runCatching {
        android.media.MediaMetadataRetriever().apply { if (src.startsWith("content:")) setDataSource(c, Uri.parse(src)) else setDataSource(src) }
    }.getOrNull()

    fun durOf(c: Context, src: String): Long {
        val r = retriever(c, src) ?: return 0
        return try { r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0 } catch (_: Throwable) { 0 } finally { runCatching { r.release() } }
    }

    private fun metaOf(c: Context, src: String): Pair<String?, String?> {
        val r = retriever(c, src) ?: return null to null
        return try {
            r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() } to
                (r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_AUTHOR) ?: r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ARTIST))?.takeIf { it.isNotBlank() }
        } catch (_: Throwable) { null to null } finally { runCatching { r.release() } }
    }

    /** The picture inside the file, kept once as a small JPEG in the cache. */
    private fun artOf(c: Context, src: String, fallback: String?): String? {
        val out = File(c.cacheDir, "listen/" + src.hashCode().toUInt().toString(16) + ".jpg")
        if (out.isFile) return out.absolutePath
        val r = retriever(c, src) ?: return fallback
        return try {
            val pic = r.embeddedPicture ?: return fallback
            out.parentFile?.mkdirs(); out.writeBytes(pic); out.absolutePath
        } catch (_: Throwable) { fallback } finally { runCatching { r.release() } }
    }

    // ---- where each book was left, its speed, the text book tied to it ----

    fun position(c: Context, id: String): Pair<Int, Long> = sp(c).getString("pos_$id", null)?.split(':')?.let { (it.getOrNull(0)?.toIntOrNull() ?: 0) to (it.getOrNull(1)?.toLongOrNull() ?: 0L) } ?: (0 to 0L)
    fun savePosition(c: Context, id: String, index: Int, ms: Long) { sp(c).edit().putString("pos_$id", "$index:$ms").putLong("at_$id", System.currentTimeMillis()).apply() }
    fun lastPlayed(c: Context, id: String) = sp(c).getLong("at_$id", 0L)
    /** How far through the whole book (0..1). */
    fun progress(c: Context, i: LItem): Float {
        val (ix, ms) = position(c, i.id); val tot = i.totalMs
        if (tot <= 0) return if (i.tracks.isEmpty()) 0f else ix.toFloat() / i.tracks.size
        return ((i.tracks.take(ix).sumOf { it.durMs } + ms).toFloat() / tot).coerceIn(0f, 1f)
    }
    fun speed(c: Context, id: String) = sp(c).getFloat("speed_$id", sp(c).getFloat("speed", 1f))
    fun setSpeed(c: Context, id: String, s: Float) { sp(c).edit().putFloat("speed_$id", s).putFloat("speed", s).apply() }

    fun linkedBook(c: Context, id: String): String? = sp(c).getString("link_$id", null)
    fun link(c: Context, id: String, bookUri: String?) { sp(c).edit().apply { if (bookUri == null) remove("link_$id") else putString("link_$id", bookUri) }.apply() }
    /** The audiobook tied to a text book (for the reader's listen button). */
    fun audioFor(c: Context, bookUri: String): LItem? {
        val id = sp(c).all.entries.firstOrNull { it.key.startsWith("link_") && it.value == bookUri }?.key?.removePrefix("link_") ?: return null
        return books(c).firstOrNull { it.id == id }
    }

    /** A text book on the shelf with nearly the same name, offered first when tying one. */
    fun guessBook(title: String, shelf: List<Pair<String, String>>): String? {
        fun norm(s: String) = s.lowercase().replace(Regex("[^\\p{L}\\p{N} ]"), " ").split(' ').filter { it.length > 2 }.toSet()
        val a = norm(title); if (a.isEmpty()) return null
        return shelf.maxByOrNull { (_, t) -> norm(t).intersect(a).size.toFloat() / a.size }?.takeIf { (_, t) -> norm(t).intersect(a).size.toFloat() / a.size >= .6f }?.first
    }

    /** The look of the player: the cover blurred behind a see-through layer, or the reader's plain colour. */
    fun blended(c: Context) = sp(c).getBoolean("blended", true)
    fun setBlended(c: Context, v: Boolean) { sp(c).edit().putBoolean("blended", v).apply() }

    // ---- podcasts ----

    fun shows(c: Context): List<LShow> = runCatching { JSONArray(sp(c).getString("subs", "[]")).let { a -> (0 until a.length()).map { a.getJSONObject(it).let { o -> LShow(o.optString("f"), o.optString("t"), o.optString("a"), o.optString("i")) } } } }.getOrDefault(emptyList())
    private fun saveShows(c: Context, l: List<LShow>) { sp(c).edit().putString("subs", JSONArray().apply { l.forEach { put(JSONObject().put("f", it.feed).put("t", it.title).put("a", it.author).put("i", it.image)) } }.toString()).apply() }
    fun follow(c: Context, s: LShow) = saveShows(c, shows(c).filter { it.feed != s.feed } + s)
    fun unfollow(c: Context, feed: String) = saveShows(c, shows(c).filter { it.feed != feed })
    fun follows(c: Context, feed: String) = shows(c).any { it.feed == feed }
    fun played(c: Context, guid: String) = sp(c).getBoolean("done_${guid.hashCode()}", false)
    fun setPlayed(c: Context, guid: String, v: Boolean) { sp(c).edit().putBoolean("done_${guid.hashCode()}", v).apply() }

    private fun get(url: String): String {
        val con = URL(url).openConnection() as HttpURLConnection
        con.connectTimeout = 12_000; con.readTimeout = 20_000; con.instanceFollowRedirects = true
        con.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) Pulse")
        return con.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
    }

    /** The public podcast directory (no key): shows for [q]. */
    fun search(q: String): List<LShow> {
        val j = JSONObject(get("https://itunes.apple.com/search?media=podcast&limit=40&term=" + URLEncoder.encode(q, "UTF-8")))
        val a = j.optJSONArray("results") ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            val o = a.getJSONObject(i); val f = o.optString("feedUrl")
            if (f.isBlank()) null else LShow(f, o.optString("collectionName"), o.optString("artistName"), o.optString("artworkUrl600").ifBlank { o.optString("artworkUrl100") })
        }
    }

    /** The most listened shows of the country set on the phone. */
    fun top(): List<LShow> {
        val cc = java.util.Locale.getDefault().country.lowercase().ifBlank { "us" }
        val ids = runCatching {
            val e = JSONObject(get("https://itunes.apple.com/$cc/rss/toppodcasts/limit=30/json")).getJSONObject("feed").getJSONArray("entry")
            (0 until e.length()).map { e.getJSONObject(it).getJSONObject("id").getJSONObject("attributes").getString("im:id") }
        }.getOrDefault(emptyList())
        if (ids.isEmpty()) return emptyList()
        val a = JSONObject(get("https://itunes.apple.com/lookup?id=" + ids.joinToString(","))).optJSONArray("results") ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            val o = a.getJSONObject(i); val f = o.optString("feedUrl")
            if (f.isBlank()) null else LShow(f, o.optString("collectionName"), o.optString("artistName"), o.optString("artworkUrl600"))
        }
    }

    /** Reads a podcast feed: the show and its episodes, newest first (kept in the cache for when there is no connection). */
    fun feed(c: Context, url: String, fresh: Boolean = true): Pair<LShow, List<LEpisode>>? {
        val cache = File(c.cacheDir, "listen/feed_" + url.hashCode().toUInt().toString(16) + ".xml")
        val xml = (if (fresh) runCatching { get(url).also { cache.parentFile?.mkdirs(); cache.writeText(it) } }.getOrNull() else null)
            ?: runCatching { cache.readText() }.getOrNull() ?: return null
        return runCatching { parse(url, xml) }.getOrNull()
    }

    private fun parse(feedUrl: String, xml: String): Pair<LShow, List<LEpisode>> {
        val p = android.util.Xml.newPullParser()
        p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        p.setInput(xml.reader())
        var title = ""; var author = ""; var image = ""
        val eps = ArrayList<LEpisode>()
        var inItem = false; var inImage = false
        var t = ""; var g = ""; var u = ""; var d = 0L; var dur = 0L; var desc = ""; var img: String? = null
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            val n = p.name
            if (ev == XmlPullParser.START_TAG) when {
                n == "item" -> { inItem = true; t = ""; g = ""; u = ""; d = 0; dur = 0; desc = ""; img = null }
                n == "image" && !inItem -> inImage = true
                n == "enclosure" && inItem -> u = p.getAttributeValue(null, "url") ?: u
                n == "itunes:image" -> { val h = p.getAttributeValue(null, "href"); if (inItem) img = h else if (image.isBlank() && h != null) image = h }
                n == "title" -> { val s = runCatching { p.nextText() }.getOrDefault("").trim(); if (inItem) t = s else if (!inImage && title.isBlank()) title = s }
                n == "url" && inImage -> { val s = runCatching { p.nextText() }.getOrDefault("").trim(); if (image.isBlank()) image = s }
                n == "itunes:author" -> { val s = runCatching { p.nextText() }.getOrDefault("").trim(); if (!inItem && author.isBlank()) author = s }
                n == "guid" && inItem -> g = runCatching { p.nextText() }.getOrDefault("").trim()
                n == "pubDate" && inItem -> d = date(runCatching { p.nextText() }.getOrDefault(""))
                n == "itunes:duration" && inItem -> dur = duration(runCatching { p.nextText() }.getOrDefault(""))
                (n == "description" || n == "itunes:summary") && inItem && desc.isBlank() -> desc = runCatching { p.nextText() }.getOrDefault("").replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim().take(600)
            } else if (ev == XmlPullParser.END_TAG) {
                if (n == "image") inImage = false
                if (n == "item") { inItem = false; if (u.isNotBlank()) eps += LEpisode(g.ifBlank { u }, t, u, d, dur, desc, img) }
            }
            ev = runCatching { p.next() }.getOrDefault(XmlPullParser.END_DOCUMENT)
        }
        return LShow(feedUrl, title, author, image) to eps.sortedByDescending { it.date }
    }

    private fun date(s: String): Long = listOf("EEE, dd MMM yyyy HH:mm:ss Z", "EEE, d MMM yyyy HH:mm:ss Z", "dd MMM yyyy HH:mm:ss Z", "EEE, dd MMM yyyy HH:mm Z", "EEE, dd MMM yyyy HH:mm:ss zzz")
        .firstNotNullOfOrNull { f -> runCatching { java.text.SimpleDateFormat(f, java.util.Locale.US).parse(s.trim())?.time }.getOrNull() } ?: 0L

    private fun duration(s: String): Long {
        val p = s.trim().split(':').mapNotNull { it.trim().toDoubleOrNull() }
        if (p.isEmpty()) return 0
        return (p.fold(0.0) { a, x -> a * 60 + x } * 1000).toLong()
    }

    /** Where a downloaded episode is kept: Podcasts/<show>/<episode>.<ext>. */
    fun episodeFile(show: LShow, e: LEpisode): File {
        fun clean(s: String) = s.replace(Regex("[\\\\/:*?\"<>|]"), " ").trim().take(80).ifBlank { "episode" }
        val ext = e.url.substringBefore('?').substringAfterLast('.', "mp3").lowercase().takeIf { it in AUDIO_EXT } ?: "mp3"
        return File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PODCASTS), clean(show.title) + "/" + clean(e.title) + "." + ext)
    }

    fun download(c: Context, show: LShow, e: LEpisode) {
        val f = episodeFile(show, e)
        runCatching {
            val dm = c.getSystemService(android.app.DownloadManager::class.java)
            dm.enqueue(android.app.DownloadManager.Request(Uri.parse(e.url)).setTitle(e.title).setDescription(show.title)
                .setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_PODCASTS, f.parentFile!!.name + "/" + f.name))
        }
    }

    /** An episode as something to play: the downloaded file when there is one, else the stream. */
    fun episodeItem(show: LShow, e: LEpisode): LItem {
        val f = episodeFile(show, e)
        return LItem("ep:" + e.guid.hashCode().toUInt().toString(16), e.title, show.title, e.image ?: show.image,
            listOf(LTrack(e.title, if (f.isFile && f.length() > 0) f.absolutePath else e.url, e.durMs)), podcast = true)
    }
}

/** Orders "Chapter 2" before "Chapter 10". */
private object NaturalOrder : Comparator<String> {
    private val re = Regex("(\\d+)|(\\D+)")
    override fun compare(a: String, b: String): Int {
        val x = re.findAll(a.lowercase()).map { it.value }.toList(); val y = re.findAll(b.lowercase()).map { it.value }.toList()
        for (i in 0 until minOf(x.size, y.size)) {
            val p = x[i]; val q = y[i]
            val r = if (p[0].isDigit() && q[0].isDigit()) (p.trimStart('0').length - q.trimStart('0').length).takeIf { it != 0 } ?: p.trimStart('0').compareTo(q.trimStart('0')) else p.compareTo(q)
            if (r != 0) return r
        }
        return x.size - y.size
    }
}

/**
 * The one player of the listening part: plays an audiobook's chapters one after the other (or an episode), remembers where it stopped,
 * keeps its speed, and stops by itself with the sleep timer. The system's media controls drive it through [ListenService].
 */
object ListenEngine {
    var item by mutableStateOf<LItem?>(null); private set
    var playing by mutableStateOf(false); private set
    var index by mutableIntStateOf(0); private set
    var speed by mutableFloatStateOf(1f); private set
    /** When the sleep timer stops playback (elapsed realtime), 0 off; -1 at the end of the chapter. */
    var sleepAt by mutableLongStateOf(0L); private set

    private var player: ExoPlayer? = null
    private var app: Context? = null
    private val main = Handler(Looper.getMainLooper())
    private val saver = object : Runnable {
        override fun run() { save(); checkSleep(); if (player != null) main.postDelayed(this, if (sleepAt > 0) 1000L else 5000L) }
    }

    val positionMs: Long get() = player?.currentPosition ?: 0L
    val durationMs: Long get() = player?.duration?.takeIf { it > 0 } ?: item?.tracks?.getOrNull(index)?.durMs ?: 0L
    internal val sessionPlayer: Player? get() = player

    private fun ensure(c: Context): ExoPlayer {
        player?.let { return it }
        val a = c.applicationContext; app = a
        val p = ExoPlayer.Builder(a)
            .setAudioAttributes(androidx.media3.common.AudioAttributes.Builder().setUsage(androidx.media3.common.C.USAGE_MEDIA).setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_SPEECH).build(), true)
            .setHandleAudioBecomingNoisy(true).setSeekBackIncrementMs(15_000).setSeekForwardIncrementMs(30_000).build()
        p.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying; if (!isPlaying) save() }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                // the sleep timer set to "end of chapter" stops when the next one starts
                if (sleepAt == -1L && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) { p.pause(); sleepAt = 0L }
                index = p.currentMediaItemIndex; save()
            }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) item?.let { i -> if (i.podcast) app?.let { ListenStore.setPlayed(it, i.id, true) } }
            }
        })
        player = p
        return p
    }

    /** Starts [i] where it was left (or at [startIndex]). */
    fun play(c: Context, i: LItem, startIndex: Int? = null) {
        val p = ensure(c)
        if (item?.id == i.id && startIndex == null) { p.play(); startService(c); return }
        save()
        item = i
        val (ix0, ms0) = ListenStore.position(c, i.id)
        val ix = (startIndex ?: ix0).coerceIn(0, (i.tracks.size - 1).coerceAtLeast(0))
        val art = i.cover?.let { if (it.startsWith("http")) Uri.parse(it) else Uri.fromFile(File(it)) }
        p.setMediaItems(i.tracks.mapIndexed { n, t ->
            MediaItem.Builder().setMediaId(i.id + "#" + n).setUri(if (t.uri.startsWith("/")) Uri.fromFile(File(t.uri)) else Uri.parse(t.uri))
                .setMediaMetadata(MediaMetadata.Builder().setTitle(if (i.tracks.size > 1) t.title else i.title).setArtist(i.author).setAlbumTitle(i.title).setArtworkUri(art).build()).build()
        }, ix, if (startIndex == null) ms0 else 0L)
        speed = ListenStore.speed(c, i.id)
        p.playbackParameters = PlaybackParameters(speed)
        p.prepare(); p.play()
        index = ix
        startService(c)
        main.removeCallbacks(saver); main.postDelayed(saver, 5000L)
    }

    private fun startService(c: Context) { runCatching { c.startService(Intent(c, ListenService::class.java)) } }

    fun toggle() { player?.let { if (it.isPlaying) it.pause() else it.play() } }
    fun pause() { player?.pause() }
    fun seekTo(ms: Long) { player?.seekTo(ms.coerceAtLeast(0)) }
    fun back15() { player?.let { it.seekTo((it.currentPosition - 15_000).coerceAtLeast(0)) } }
    fun fwd30() { player?.let { it.seekTo(it.currentPosition + 30_000) } }
    fun chapter(ix: Int) { player?.let { if (ix in 0 until it.mediaItemCount) { it.seekTo(ix, 0); it.play() } } }
    fun next() = chapter(index + 1)
    fun prev() { player?.let { if (it.currentPosition > 4000) it.seekTo(0) else chapter(index - 1) } }
    fun setSpeed(c: Context, s: Float) { speed = s; player?.playbackParameters = PlaybackParameters(s); item?.let { ListenStore.setSpeed(c, it.id, s) } }

    /** [min] minutes from now; -1 the end of this chapter; 0 off. */
    fun sleep(min: Int) {
        sleepAt = when { min > 0 -> android.os.SystemClock.elapsedRealtime() + min * 60_000L; min < 0 -> -1L; else -> 0L }
        main.removeCallbacks(saver); main.post(saver)
    }
    private fun checkSleep() {
        if (sleepAt > 0 && android.os.SystemClock.elapsedRealtime() >= sleepAt) { player?.pause(); sleepAt = 0L }
    }

    private fun save() {
        val c = app ?: return; val i = item ?: return; val p = player ?: return
        ListenStore.savePosition(c, i.id, p.currentMediaItemIndex, p.currentPosition)
    }

    /** Stops and lets go of everything (the notification goes too). */
    fun stop(c: Context) {
        save(); main.removeCallbacks(saver)
        player?.release(); player = null; item = null; playing = false; sleepAt = 0L
        runCatching { c.stopService(Intent(c, ListenService::class.java)) }
    }
}

/** Hands the listening player to the system's media controls: the notification, the lock screen, headphone buttons; playback goes on in the background. */
class ListenService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val p = ListenEngine.sessionPlayer ?: run { stopSelf(); return }
        val open = android.app.PendingIntent.getActivity(this, 0,
            Intent(this, com.umutk.pulse.ExtraToolActivity::class.java).putExtra("route", "ebook").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
        session = MediaSession.Builder(this, p).setId("pulse_listen").setSessionActivity(open).build().also { addSession(it) }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (ListenEngine.sessionPlayer?.isPlaying != true) { ListenEngine.stop(this); stopSelf() }
    }

    override fun onDestroy() {
        session?.release(); session = null
        super.onDestroy()
    }
}
