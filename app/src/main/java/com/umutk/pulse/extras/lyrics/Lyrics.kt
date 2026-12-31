package com.umutk.pulse.extras.lyrics

import android.content.Context
import com.umutk.pulse.extras.music.MusicLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest

/** [timeMs] is the start of the line; -1 for lines of unsynced lyrics. */
data class LyricLine(val timeMs: Long, val text: String, val words: List<LyricWord> = emptyList())

/** [source]: "tag", "lrc", "txt", "saved", "cache", "lrclib", "netease", "ovh" or "hit". */
data class LyricsResult(val lines: List<LyricLine>, val synced: Boolean, val source: String)

/** One phrase match: [line] contains the phrase, [before] / [after] are the neighbouring lyric lines. [id] is opaque, give it to [Lyrics.forHit]. */
data class LyricHit(val title: String, val artist: String, val before: String?, val line: String, val after: String?, val id: String)

/** Public lyrics API. Order for a track: embedded tag, sidecar .lrc/.txt, saved, disk cache, then online (LRCLIB, lyrics.ovh). */
object Lyrics {

    /** Lyrics stored with the file: the embedded tag first, then a sidecar .lrc or .txt. Null when the file has neither. */
    fun localRecord(path: String, title: String, artist: String): LyricsRecord? {
        val r = readEmbedded(path) ?: readSidecar(path) ?: return null
        if (r.lines.isEmpty()) return null
        // synced lines go back to [mm:ss.xx] text so the panel parses them the same way as a downloaded .lrc
        val text = r.lines.joinToString("\n") { l -> lrcLine(l, r.synced) }
        return if (r.synced) LyricsRecord(0, title, artist, null, false, null, text) else LyricsRecord(0, title, artist, null, false, text, null)
    }

    /** Why the last online lookup failed (network error), or null when it got an answer. Shown under "No lyrics" so a blocked network is not mistaken for a missing song. */
    @Volatile var lastError: String? = null

    // what was found for a song in this run, shared by every screen: the player's lyrics page, the notification, the lock screen and the widget
    // take the lyrics the background already found instead of searching again (keyed by the path and by the bare title with the length)
    private val memo = android.util.LruCache<String, LyricsResult>(64)
    private fun core(t: String) = t.substringAfter(" - ").lowercase().replace(Regex("""\(.*?\)|\[.*?]|official|video|audio|lyrics?|hd|4k"""), " ").replace(Regex("[^\\p{L}\\p{N}]+"), "")
    private fun memoKeys(title: String, durationMs: Long, localPath: String?) = listOfNotNull(localPath?.let { "p|$it" }, core(title).takeIf { it.length >= 2 }?.let { "c|$it|${(durationMs + 1500) / 3000}" })
    // songs whose lyrics the person deleted: no screen (player, notification, lock screen, island, widget) shows or finds lyrics for them again,
    // not even ones inside the file's tag, until the person picks or edits lyrics for the song by hand
    private fun hidPrefs(c: Context) = c.applicationContext.getSharedPreferences("lyrics_hidden", Context.MODE_PRIVATE)
    private fun hidKey(title: String) = core(title).take(60).ifEmpty { title.trim().lowercase() }
    fun isHidden(c: Context, title: String): Boolean = hidPrefs(c).getBoolean(hidKey(title), false)
    fun unhide(c: Context, title: String) { if (isHidden(c, title)) hidPrefs(c).edit().remove(hidKey(title)).apply() }
    /** Forgets the found lyrics of a song (the person picked or deleted lyrics). */
    fun forget(title: String, durationMs: Long, localPath: String?) { memoKeys(title, durationMs, localPath).forEach { memo.remove(it) }; changed() }
    /** Goes up whenever lyrics were picked, edited or deleted: every screen that keeps found lyrics looks again (the player, the notification, the lock screen, the island). */
    @Volatile var rev = 0; private set
    fun changed() { rev++; memo.evictAll() }

    /** The file on the phone of a song another screen only knows by name (the island, the lock screen): the same file the player reads, so every screen shows the
     *  same lyrics (its own, a saved pick or an edit) and not a fresh, different find from the net. Null when the song is not on the phone. */
    fun pathOf(ctx: Context, title: String, artist: String, durationMs: Long): String? = runCatching {
        val t = title.trim(); if (t.isEmpty()) return null
        val cr = ctx.contentResolver
        val cols = arrayOf(android.provider.MediaStore.Audio.Media.DATA, android.provider.MediaStore.Audio.Media.ARTIST, android.provider.MediaStore.Audio.Media.DURATION)
        var best: String? = null; var bestScore = Long.MAX_VALUE
        cr.query(android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, cols, "${android.provider.MediaStore.Audio.Media.TITLE} = ? COLLATE NOCASE", arrayOf(t), null)?.use { c ->
            while (c.moveToNext()) {
                val d = c.getLong(2); val a = c.getString(1).orEmpty()
                val score = (if (durationMs > 0) kotlin.math.abs(d - durationMs) else 0L) + (if (artist.isNotBlank() && alike(a, artist) < .5f) 60_000L else 0L)
                if (score < bestScore) { bestScore = score; best = c.getString(0) }
            }
        }
        best?.takeIf { bestScore < 8_000L && java.io.File(it).isFile }
    }.getOrNull()

    /** Title and artist to look for. A video's name often says "Artist - Song (Official Video)" while its artist is only the channel that put it up: then the name is right, not the channel. */
    internal fun real(title: String, artist: String): Pair<String, String> {
        val t = com.umutk.pulse.extras.music.stripVideoWords(title).ifBlank { title }
        val (a, s) = com.umutk.pulse.extras.music.splitArtistTitle(t) ?: return t to artist
        val known = artist.isNotBlank() && !artist.equals("<unknown>", true) && fold(artist).length > 1 && fold(s).contains(fold(artist))
        return if (known) t to artist else s to a
    }

    suspend fun forTrack(ctx: Context, title0: String, artist0: String, album: String?, durationMs: Long, localPath: String?): LyricsResult? {
        val (title, artist) = real(title0, artist0)
        if (isHidden(ctx, title0)) return null
        val keys = memoKeys(title0, durationMs, localPath)
        keys.firstNotNullOfOrNull { memo.get(it) }?.let { return it }
        return forTrackFresh(ctx, title, artist, album, durationMs, localPath)?.also { r -> keys.forEach { memo.put(it, r) } }
    }

    private suspend fun forTrackFresh(ctx: Context, title: String, artist: String, album: String?, durationMs: Long, localPath: String?): LyricsResult? =
        withContext(Dispatchers.IO) {
            val app = ctx.applicationContext
            runCatching { LyricsStore(app).purgeUnlinkedOnce(app) }
            // the phone first: the tag, a lyrics file named like the song, then any lyrics file that carries the song's title; the net comes after
            val local = localPath?.let { readEdit(app, it) } ?: (localPath?.let { readEmbedded(it) }) ?: readSidecar(localPath.orEmpty(), title, artist) ?: LyricsStore(app).load(localPath, artist, title)?.let { r -> toResult(r, "saved") }
            if (local != null) {
                // lyrics with the times of lines only get their words' times in the background, for the next time the song is played
                if (localPath != null) upgradeInBackground(app, localPath, local, title, artist, durationMs)
                return@withContext local
            }
            val key = "t|${artist.trim().lowercase()}|${title.trim().lowercase()}"
            // a song that had no lyrics online is not asked again for three days; a song whose lyrics were deleted twice waits for a search by hand
            if (missed(app, "2$key") || manualOnly(app, title, artist)) return@withContext null
            val client = LrclibClient(LyricsCache(null))
            val sec = (durationMs / 1000).toInt().takeIf { it > 0 }
            val asked = runCatching { smartFind(client, title, artist, album, sec)?.let { it to (if (it.second) "ovh" else "lrclib") }?.let { it.first.first to it.second } }
            // a network error is not "no lyrics": nothing is remembered then; an answer without lyrics is remembered
            // a search given up on (another song, the page closed) is no error of the net and says nothing about the song
            asked.exceptionOrNull()?.let { if (it is kotlinx.coroutines.CancellationException) throw it }
            lastError = asked.exceptionOrNull()?.let { "${it.javaClass.simpleName}: ${it.message}" }
            var found = asked.getOrNull()
            // the words' times: a word-synced record of LRCLIB's when the one found has none, else NetEase's (which also has songs LRCLIB lacks)
            val f0 = found
            if (f0 != null && f0.second != "ovh" && !f0.first.hasWords) {
                val up = wordUpgrade(client, title, artist, sec)
                if (up != null) found = up to "lrclib"
            }
            val f1 = found
            if (netease(app) && (f1 == null || f1.second == "ovh" || !f1.first.hasWords)) {
                val n = runCatching { NeteaseClient.find(title, artist, durationMs) }.getOrNull()
                if (n != null && (n.hasWords || f1 == null || f1.second == "ovh" || f1.first.syncedLyrics == null)) found = n to "netease"
            }
            // more sources (BetterLyrics, LyricsPlus, Unison, SimpMusic, QQ, KuGou): word-timed lyrics when the ones found have none, or any for a song still without
            val f2 = found
            if (f2 == null || f2.second == "ovh" || !f2.first.hasWords) {
                val vid = localPath?.let { com.umutk.pulse.extras.music.OnlineMusic.ofUrl(it)?.second }
                runCatching { MoreLyrics.find(title, artist, album, durationMs, vid) }.getOrNull()?.let { (lrc, src) ->
                    val rec = LyricsRecord(0, title, artist, album, false, null, lrc)
                    if (f2 == null || f2.second == "ovh" || rec.hasWords || f2.first.syncedLyrics == null) found = rec to src
                }
            }
            // Spotify's own synced lyrics (with the token of the Spotify sign-in) for a song nobody else has
            if (found == null) runCatching { com.umutk.pulse.extras.music.ArtCanvas.spotifyLyrics(app, title, artist) }.getOrNull()?.let { l ->
                return@withContext LyricsResult(l.map { LyricLine(it.first, it.second) }, true, "spotify")
            }
            // an online song nobody has: the words somebody wrote in its description or under the video
            if (found == null && localPath != null && !com.umutk.pulse.extras.music.Chapters.isChapter(localPath)) {
                val vid = com.umutk.pulse.extras.music.OnlineMusic.ofUrl(localPath)?.second
                if (vid != null) runCatching { fromVideo(vid) }.getOrNull()?.let { found = LyricsRecord(0, title, artist, album, false, it, null) to "youtube" }
            }
            // no source has it: Musixmatch's own page, opened out of sight (no key)
            if (found == null && MusixWeb.on(app)) runCatching { MusixWeb.find(app, title, artist) }.getOrNull()?.let { found = it to "musixmatch" }
            // lyrics the person deleted are not given again: the next likeliest find comes instead
            if (found != null && fingerprint(found.first) in rejectedSet(app, key)) found = candidates(app, title, artist, album, durationMs).firstOrNull { LyricsFit.fits(title, artist, durationMs, it) }?.let { it to "lrclib" }
            // with auto-pick off nothing is taken from the net on its own: the finds are offered, and what is chosen is kept beside the song (found above next time)
            if (found != null && !autoPick(app)) return@withContext null
            val rec = found ?: return@withContext null.also { if (asked.isSuccess) markMiss(app, "2$key") }
            val r = toResult(rec.first, rec.second) ?: return@withContext null
            // the found lyrics are kept with the song, not in the app's data or cache
            val kept = localPath?.takeIf { !it.contains("://") }?.let { keep(it, r) || File(it.substringBeforeLast('.') + ".lrc").exists() } == true
            // and a copy by artist and title in the app, so the song (a content address, a folder that cannot be written) is never searched for again;
            // a YouTube / online stream keeps its lyrics only while the app runs (the memo above): nothing of it stays on the phone after closing
            val stream = localPath == null || localPath.startsWith("http") || localPath.startsWith("yt") || com.umutk.pulse.extras.music.OnlineMusic.ofUrl(localPath) != null
            // only when the song could not take them: lyrics kept with the song are not copied into the app's data
            if (!stream && !kept) runCatching { LyricsStore(app).save(rec.first, null) }
            r
        }

    private val upgrading = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val background = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)

    /**
     * Lyrics kept beside a song with the times of lines only: a word-synced find of the same lyrics (LRCLIB, then NetEase) is kept by the app, where it is read before the song's own file
     * (the file is left as it is). Only when at least four in five of the lines are the same words, so a lyrics file someone timed by hand is never replaced by other lyrics.
     * Asked once per song in three days; the network is only used with the word setting on.
     */
    private fun upgradeInBackground(app: Context, path: String, local: LyricsResult, title: String, artist: String, durationMs: Long) {
        if (!LiveLyrics.wordSync(app) || path.contains("://")) return
        val key = "w2|${artist.trim().lowercase()}|${title.trim().lowercase()}"
        if (!upgrading.add(key)) return
        background.launch { try { upgradeWords(app, path, local, title, artist, durationMs) } finally { upgrading.remove(key) } }
    }

    /**
     * The upgrade itself, for one song, now (the background pass of [LyricsWordWorker] calls it too). True when the song got word times. A song asked about and without a find is
     * not asked again for three days.
     */
    suspend fun upgradeWords(app: Context, path: String, local: LyricsResult, title: String, artist: String, durationMs: Long): Boolean {
        if (!local.synced || local.source !in setOf("lrc", "tag", "cache", "lrclib", "netease", "betterlyrics", "lyricsplus", "unison", "simpmusic", "qq", "kugou") || local.lines.any { it.words.isNotEmpty() } || path.contains("://")) return false
        val key = "w2|${artist.trim().lowercase()}|${title.trim().lowercase()}"
        if (missed(app, key, 24L * 3600 * 1000)) return false
        val sec = (durationMs / 1000).toInt().takeIf { it > 0 }
        // each source in turn (LRCLIB, NetEase, then BetterLyrics / LyricsPlus / Unison / SimpMusic / QQ / KuGou with their Apple-style TTML and syllable times):
        // the first word-timed find whose lines are the song's lines is kept
        val tries = ArrayList<suspend () -> LyricsRecord?>()
        tries.add { wordUpgrade(LrclibClient(LyricsCache(null)), title, artist, sec) }
        if (netease(app)) tries.add { NeteaseClient.find(title, artist, durationMs)?.takeIf { it.hasWords } }
        tries.add { MoreLyrics.find(title, artist, null, durationMs)?.first?.takeIf { WordLyrics.hasWordTags(it) }?.let { LyricsRecord(0, title, artist, null, false, null, it) } }
        var res: LyricsResult? = null
        for (f in tries) {
            val r = runCatching { f() }.getOrNull()?.let { toResult(it, "lrclib") } ?: continue
            if (r.lines.any { it.words.isNotEmpty() } && sameWords(local, r)) { res = r; break }
        }
        if (res == null) { markMiss(app, key); return false }
        // the word times go into the song and its .lrc; the app's data only when the song cannot take them
        val ok = writeToSong(path, res).also { if (it) runCatching { editFile(app, path).delete() } } || runCatching { editFile(app, path).apply { parentFile?.mkdirs() }.writeText(lrcText(res)) }.isSuccess
        // the song gets its word times now, not only the next time it is played: what was kept in memory for it is dropped
        if (ok) { forget(title, durationMs, path); LiveLyrics.dropped() }
        return ok
    }

    /** The lyrics kept on the phone for a song (its tag, a .lrc beside it), without any search; null when it has none. */
    fun localOnly(path: String, title: String): LyricsResult? = runCatching { readEmbedded(path) ?: readSidecar(path, title) }.getOrNull()

    /** Whether at least three in five of [a]'s lines are lines of [b] too (compared by their letters). */
    private fun sameWords(a: LyricsResult, b: LyricsResult): Boolean {
        val have = b.lines.map { fold(it.text) }.filter { it.isNotEmpty() }.toSet()
        val mine = a.lines.map { fold(it.text) }.filter { it.isNotEmpty() }
        return mine.isNotEmpty() && mine.count { it in have }.toFloat() / mine.size >= .6f
    }

    /** One more search of LRCLIB for the same song: a record whose words have times, when the title and the artist are close. Null when there is none. */
    private suspend fun wordUpgrade(client: LrclibClient, title: String, artist: String, sec: Int?): LyricsRecord? {
        val titles = listOf(title, cleanTitle(title)).filter { it.isNotBlank() }.distinct()
        val artists = (listOf(artist) + splitArtists(artist)).filter { it.isNotBlank() }.distinct()
        val q = (artists.firstOrNull().orEmpty() + " " + titles.last()).trim()
        return runCatching { client.search(q) }.getOrDefault(emptyList()).filter { it.hasWords }.mapNotNull { r -> LyricsFit.score(title, artist, (sec ?: 0) * 1000L, r.trackName, r.artistName, r.durationMs)?.let { r to it } }.maxByOrNull { it.second }?.first
    }

    // ---- the finds: choose, try against the song, and do not give back what was deleted ----

    /** Lyrics written out in the description of video [id] or in one of its first comments: many short lines, no links, hardly any times. Blocking (network). */
    private fun fromVideo(id: String): String? {
        fun lyric(raw: String): String? {
            val text = androidx.core.text.HtmlCompat.fromHtml(raw.replace("\n", "<br>"), androidx.core.text.HtmlCompat.FROM_HTML_MODE_LEGACY).toString()
            if (text.contains("http", true) || text.contains("www.", true) || text.contains("Provided to YouTube", true) || text.contains("Auto-generated", true)) return null
            val lines = text.lines().map { it.trim() }
            val words = lines.filter { it.isNotEmpty() }
            if (words.size < 8) return null
            if (words.count { Regex("\\d{1,2}:\\d{2}").containsMatchIn(it) } > 2) return null
            val avg = words.sumOf { it.length } / words.size
            if (avg !in 6..70 || words.any { it.length > 140 }) return null
            return lines.joinToString("\n").trim()
        }
        val info = runCatching { com.umutk.pulse.extras.ytx.StreamCache.getOrLoad(id) }.getOrNull()
        info?.description?.content?.let { lyric(it) }?.let { return it }
        val comments = runCatching { kotlinx.coroutines.runBlocking { kotlinx.coroutines.withTimeoutOrNull(15_000L) { com.umutk.pulse.extras.ytx.CommentFeed.first(id).comments } } }.getOrNull().orEmpty()
        return comments.take(30).mapNotNull { lyric(it.text) }.maxByOrNull { it.lines().size }
    }

    internal fun livePrefs(c: Context) = c.getSharedPreferences("lyrics_live", Context.MODE_PRIVATE)
    /** On (the default): the first lyrics found online are taken and kept at once. Off: the finds are offered and the person chooses. */
    fun autoPick(c: Context) = livePrefs(c).getBoolean("auto_pick", true)
    fun setAutoPick(c: Context, v: Boolean) = livePrefs(c).edit().putBoolean("auto_pick", v).apply()
    /** On (the default): NetEase is asked too, for the words' times and for songs LRCLIB does not have. */
    fun netease(c: Context) = livePrefs(c).getBoolean("netease", true)
    fun setNetease(c: Context, v: Boolean) = livePrefs(c).edit().putBoolean("netease", v).apply()

    private fun rejPrefs(c: Context) = c.getSharedPreferences("lyrics_rejected", Context.MODE_PRIVATE)
    private fun rejectedSet(c: Context, key: String): Set<String> = rejPrefs(c).getStringSet(sha(key), emptySet()).orEmpty()
    /** The text of some lyrics boiled down to its letters, so the same lyrics are known again whichever site they came from. */
    private fun fingerprint(r: LyricsRecord): String = sha(fold(stripStamps(r.syncedLyrics ?: r.plainLyrics ?: "").replace(Regex("<\\d+:\\d{1,2}(?:[.:]\\d{1,3})?>"), "")))

    /** The finds online for a song, the likeliest first, without the lyrics that were deleted before. Up to eight. */
    suspend fun candidates(ctx: Context, title0: String, artist0: String, album: String?, durationMs: Long): List<LyricsRecord> = withContext(Dispatchers.IO) {
        val (title, artist) = real(title0, artist0)
        val app = ctx.applicationContext
        val client = LrclibClient(LyricsCache(null))
        val sec = (durationMs / 1000).toInt().takeIf { it > 0 }
        val titles = listOf(title, cleanTitle(title)).filter { it.isNotBlank() }.distinct()
        val artists = (listOf(artist) + splitArtists(artist)).filter { it.isNotBlank() }.distinct()
        val pool = LinkedHashMap<Long, LyricsRecord>()
        for (t in titles) for (a in artists.take(2)) runCatching { client.get(t, a, album, sec) }.getOrNull()?.takeIf { it.hasLyrics }?.let { pool.putIfAbsent(it.id, it) }
        val queries = buildList { for (t in titles) { for (a in artists.take(3)) add("$a $t"); add(t) } }.distinct().take(6)
        for (q in queries) {
            runCatching { client.search(q.trim()) }.getOrDefault(emptyList()).filter { it.hasLyrics }.forEach { pool.putIfAbsent(it.id, it) }
            if (pool.size >= 12) break
        }
        val rejected = rejectedSet(app, "t|${artist.trim().lowercase()}|${title.trim().lowercase()}")
        val seen = HashSet<String>()
        pool.values.filter { fingerprint(it) !in rejected && seen.add(fingerprint(it)) }.map { r ->
            val ts = titles.maxOf { alike(it, r.trackName) }
            val ars = if (artists.isEmpty()) .5f else artists.maxOf { a -> maxOf(alike(a, r.artistName), splitArtists(r.artistName).maxOfOrNull { alike(a, it) } ?: 0f) }
            r to (ts * 0.65f + ars * 0.35f + (if (r.hasWords) .08f else if (r.syncedLyrics != null) .03f else 0f) + (LyricsFit.score(title, artist, durationMs, r.trackName, r.artistName, r.durationMs) ?: 0f))
        }.sortedByDescending { it.second }.map { it.first }.take(7).let { list ->
            // NetEase's find (when that source is on) is offered too, after the ones of LRCLIB unless it has the words' times
            val net = if (netease(app)) runCatching { NeteaseClient.find(title, artist, durationMs) }.getOrNull()?.takeIf { fingerprint(it) !in rejected && seen.add(fingerprint(it)) } else null
            val all = if (net == null) list else if (net.hasWords && list.none { it.hasWords }) listOf(net) + list else list + net
            // none of them is really this song: Musixmatch's page is asked, its find comes first
            if (all.any { LyricsFit.fits(title, artist, durationMs, it) } || !MusixWeb.on(app)) all
            else runCatching { MusixWeb.find(app, title, artist) }.getOrNull()?.takeIf { fingerprint(it) !in rejected }?.let { listOf(it) + all } ?: all
        }
    }

    /** The lyrics the person chose from the finds: kept beside the song like any lyrics found online. */
    suspend fun choose(ctx: Context, r: LyricsRecord, localPath: String?): LyricsResult? = withContext(Dispatchers.IO) {
        val res = toResult(r, "lrclib") ?: return@withContext null
        unhide(ctx, r.trackName)
        // the person's own choice: it takes the place of what the song had (an older .lrc is written over, and the app keeps it too, so it is what shows)
        localPath?.takeIf { !it.contains("://") }?.let { saveEdited(it, res, ctx) }
        changed()
        res
    }

    /** What the lyrics lookup sees for [path], as a few short lines: the song file, the same-name .lrc / .txt and whether the folder can be read. */
    fun diag(path: String?): String {
        if (path == null) return "no file path (online stream)"
        val f = File(path)
        val dir = f.parentFile
        val lrc = sidecarFile(path, "lrc"); val txt = sidecarFile(path, "txt")
        return "file: ${f.name} (${if (f.isFile) "readable" else "not readable"})\n" +
            "folder listed: ${dir?.list()?.size ?: "no"} files\n" +
            "lrc: ${lrc?.name ?: "none"}  txt: ${txt?.name ?: "none"}\n" +
            "tag lyrics: ${if (runCatching { readEmbedded(path) }.getOrNull() != null) "yes" else "none"}  root: ${com.umutk.pulse.Shell.root == true}"
    }

    /** The lyrics as .lrc text: stamped lines when they are synced, plain lines otherwise. */
    private fun lrcText(r: LyricsResult) = r.lines.joinToString("\n") { l -> lrcLine(l, r.synced) }

    private fun stampOf(ms: Long) = "%02d:%02d.%02d".format(ms / 60000, ms / 1000 % 60, ms / 10 % 100)

    /** One line as LRC: stamped when synced, with a tag before each word when the words have their own times, plain otherwise. */
    private fun lrcLine(l: LyricLine, synced: Boolean): String =
        if (synced && l.timeMs >= 0) "[" + stampOf(l.timeMs) + "]" + (if (l.words.size >= 2) l.words.joinToString("") { "<" + stampOf(it.timeMs) + ">" + it.text } + (l.words.last().endMs.takeIf { it > 0 }?.let { "<" + stampOf(it) + ">" } ?: "") else l.text) else l.text

    // ---- fuzzy lookup: spelling, several artists, decorations in the title ----

    internal fun fold(s: String) = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase().replace('ı', 'i')
        .filter { it.isLetterOrDigit() }

    /** The title without "(feat. ..)", "[..]", "- Remastered", "- Live" and similar tails. */
    internal fun cleanTitle(t: String): String = t.replace(Regex("[\\(\\[][^\\)\\]]*[\\)\\]]"), " ").replace(Regex("(?i)\\s+-\\s+(remaster\\w*|live|radio edit|mono|stereo|version).*$"), "")
        .replace(Regex("(?i)\\s(feat\\.?|ft\\.?|featuring)\\s.*$"), "").trim()

    /** "A, B & C feat. D" -> A, B, C, D. */
    internal fun splitArtists(a: String): List<String> = a.split(Regex("(?i)\\s*(,|&|;|/|\\bfeat\\.?\\b|\\bft\\.?\\b|\\band\\b|\\bve\\b| x )\\s*")).map { it.trim() }.filter { it.length > 1 }

    /** 0..1: how alike two names are (edit distance on letters and digits only). */
    internal fun alike(a: String, b: String): Float {
        val x = fold(a); val y = fold(b)
        if (x.isEmpty() || y.isEmpty()) return 0f
        if (x == y) return 1f
        if (x.contains(y) || y.contains(x)) return .85f
        val d = Array(x.length + 1) { IntArray(y.length + 1) }
        for (i in 0..x.length) d[i][0] = i
        for (j in 0..y.length) d[0][j] = j
        for (i in 1..x.length) for (j in 1..y.length) d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + if (x[i - 1] == y[j - 1]) 0 else 1)
        return 1f - d[x.length][y.length].toFloat() / maxOf(x.length, y.length)
    }

    /**
     * The best hit for a song, trying in turn: the names as they are, the clean title with each artist alone, the title alone, then the best look-alike
     * among the search results (title and artist compared by spelling). Returns the record and whether it came from lyrics.ovh.
     */
    private suspend fun smartFind(client: LrclibClient, title: String, artist: String, album: String?, sec: Int?): Pair<LyricsRecord, Boolean>? {
        val titles = listOf(title, cleanTitle(title)).filter { it.isNotBlank() }.distinct()
        val artists = (listOf(artist) + splitArtists(artist)).filter { it.isNotBlank() }.distinct()
        for (t in titles) for (a in artists) client.get(t, a, album, sec)?.takeIf { it.hasLyrics && LyricsFit.fits(title, artist, (sec ?: 0) * 1000L, it) }?.let { return it to false }
        // searches: artist + title, then the title alone; the results are ranked by how alike they are
        val pool = LinkedHashMap<Long, LyricsRecord>()
        val queries = buildList {
            for (t in titles) { for (a in artists.take(3)) add("$a $t"); add(t) }
        }.distinct().take(6)
        for (q in queries) {
            client.search(q.trim()).filter { it.hasLyrics }.forEach { pool.putIfAbsent(it.id, it) }
            if (pool.values.count { LyricsFit.fits(title, artist, (sec ?: 0) * 1000L, it) } >= 3) break
        }
        val best = pool.values.mapNotNull { r ->
            LyricsFit.score(title, artist, (sec ?: 0) * 1000L, r.trackName, r.artistName, r.durationMs)?.let { r to it + (if (r.hasWords) .08f else if (r.syncedLyrics != null) .06f else 0f) }
        }.maxByOrNull { it.second }
        if (best != null) return best.first to false
        for (a in artists) for (t in titles) ovhLyrics(a, t)?.let { return it to true }
        return null
    }

    /**
     * Keeps the lyrics with the song: inside its tag when the file takes it (MP3), else as a .lrc beside it (also for plain,
     * untimed lyrics: the lines without times). True when they are kept.
     */
    fun keep(path: String, r: LyricsResult): Boolean {
        // both: inside the song (MP3 tag) and as a real .lrc file beside it, so other players find them too
        val inTag = embedMp3(path, r)
        val lrc = saveSidecar(path, r)
        return inTag || lrc
    }

    /**
     * Writes [r] into the song itself (an MP3's tag) and into its .lrc file beside it (written over). True when the song now shows [r]:
     * the tag took it, or the .lrc did and no lyrics inside the file (a FLAC's own) would win over it.
     */
    fun writeToSong(path: String, r: LyricsResult): Boolean {
        if (path.contains("://") || !File(path).isFile) return false
        val text = lrcText(r)
        // MP3: its ID3 tag; FLAC: its Vorbis comment (LYRICS)
        val inTag = embedMp3(path, r) || FlacTags.putLyrics(path, text)
        val lrc = runCatching {
            val song = File(path)
            // a .lrc of the song that is already beside it (another letter case, "Artist - Title") is written over; otherwise one named like the song
            val f = sidecarFile(path, "lrc")?.takeIf { it.parentFile?.path == song.parent } ?: File(path.substringBeforeLast('.') + ".lrc")
            f.writeText(text)
            dirNames.remove(f.parent)
            true
        }.getOrDefault(false)
        return inTag || (lrc && runCatching { readEmbedded(path) }.getOrNull() == null)
    }

    /** The lyrics edits that were kept in the app's data: each is written into its song and its .lrc, and the app's copy goes. Returns how many moved. */
    fun moveEditsToSongs(app: Context, tracks: List<com.umutk.pulse.extras.music.Track>): Int {
        if (!File(app.filesDir, "lyrics_edits").isDirectory) return 0
        var n = 0
        tracks.filter { !it.path.contains("://") }.forEach { t ->
            val f = editFile(app, t.path).takeIf { it.isFile } ?: return@forEach
            val r = runCatching { fromText(f.readText(), "saved") }.getOrNull() ?: return@forEach
            if (writeToSong(t.path, r)) { f.delete(); n++ }
        }
        if (n > 0) changed()
        return n
    }

    /** The lyrics are kept with the song already (its tag, a .lrc or .txt beside it, or the lyrics chosen for it): no search and no listening needed. */
    fun hasLocal(ctx: Context, path: String, artist: String, title: String): Boolean = runCatching {
        readEmbedded(path) != null || readSidecar(path, title) != null || LyricsStore(ctx.applicationContext).load(path, artist, title) != null
    }.getOrDefault(false)

    /** Lyrics the person edited or made: they replace what the song had (its tag for an MP3, else a .lrc beside it). True when they are kept. */
    fun saveEdited(path: String?, r: LyricsResult, ctx: Context? = null): Boolean {
        if (path == null || path.contains("://")) return false
        changed()
        // the edit goes into the song: its tag (MP3) and its .lrc file. Only when the song cannot take it (no access to the folder, lyrics inside a FLAC
        // that would still win) the app keeps it in its own data, so the edit is not lost; once the song took it, that copy goes
        val ok = writeToSong(path, r)
        ctx?.let { c -> runCatching { val f = editFile(c, path); if (ok) f.delete() else { f.parentFile?.mkdirs(); f.writeText(lrcText(r)) } } }
        return ok
    }

    /** Where the person's own edit of a song's lyrics is kept by the app (it is read before the song's tag and the files beside it). */
    private fun editFile(c: Context, path: String) = File(File(c.applicationContext.filesDir, "lyrics_edits"), sha(path) + ".lrc")
    private fun readEdit(c: Context, path: String): LyricsResult? = runCatching { editFile(c, path).takeIf { it.isFile }?.readText()?.let { fromText(it, "saved") } }.getOrNull()

    /** [keep] for lyrics given as text (a saved record, a cache entry); true when they are kept, or a .lrc is there already. */
    fun keepText(path: String, text: String, source: String): Boolean {
        val r = fromText(text, source) ?: return false
        return keep(path, r) || File(path.substringBeforeLast('.') + ".lrc").exists()
    }

    /** Writes [r] as a .lrc next to the song (synced or not), unless one is there already. True when a file was written. */
    fun saveSidecar(path: String, r: LyricsResult): Boolean = runCatching {
        val f = File(path.substringBeforeLast('.') + ".lrc")
        if (f.exists() || sidecarFile(path, "lrc") != null) return@runCatching false
        f.writeText(lrcText(r))
        dirNames.remove(f.parent)
        true
    }.getOrDefault(false)

    /**
     * Puts the lyrics into an MP3's ID3v2 tag (a USLT frame), keeping every other frame. The file is rewritten through a temp copy and swapped in only when
     * the copy is complete. Only plain ID3v2.3 / 2.4 tags are touched (no unsynchronisation, no extended header); anything else returns false and leaves the file alone.
     */
    fun embedMp3(path: String, r: LyricsResult): Boolean =
        com.umutk.pulse.extras.music.Id3Frames.putFrame(path, "USLT", com.umutk.pulse.extras.music.Id3Frames.lyricsBody(lrcText(r)))

    /** Reads the lyrics that are on the phone once, in the background, so the first lyrics search is instant (see [LyricsIndex]). */
    suspend fun warmIndex(ctx: Context, tracks: List<com.umutk.pulse.extras.music.Track>) {
        runCatching { LyricsIndex.ensure(ctx.applicationContext, tracks) { p -> sidecarText(p)?.let { stripStamps(it) } ?: embeddedText(p) } }
    }

    /** Songs whose lyrics contain [query] (LrcLrc rules: plain text is a phrase, commas are AND, words under 3 letters are ignored). */
    /**
     * [online] false: only the lyrics on the phone (the index, instant); true: also the online catalogue (slower, a second pass).
     */
    suspend fun searchByText(ctx: Context, query: String, online: Boolean = true): List<LyricHit> {
        val key = query.trim().lowercase() + if (online) "|net" else "|local"
        // the same phrase is not searched again (the online part is slow): kept for ten minutes
        searchMemo[key]?.takeIf { System.currentTimeMillis() - it.first < 10 * 60_000L }?.let { return it.second }
        // only the online pass is kept: the phone's part can still grow while the index is being read
        return searchByTextNow(ctx, query, online).also { if (online && it.isNotEmpty()) searchMemo[key] = System.currentTimeMillis() to it }
    }

    private val searchMemo = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, List<LyricHit>>>()

    private suspend fun searchByTextNow(ctx: Context, query: String, online: Boolean): List<LyricHit> = withContext(Dispatchers.IO) {
        val app = ctx.applicationContext
        val q = LyricsSearchLogic.parse(query)
        if (q.isEmpty()) return@withContext emptyList()
        val out = ArrayList<LyricHit>()
        fun test(title: String, artist: String, text: String, id: String): Boolean {
            val h = LyricsSearchLogic.firstHit(text.lines(), q) ?: return false
            out += LyricHit(title, artist, h.before, h.line, h.after, id); return true
        }
        val seen = HashSet<String>()
        // device: lyrics files beside the music, then the lyrics saved from Pulse
        // the index (LyricsIndex) is read in the background after each scan; a search takes what is indexed now, at once
        val tracks = MusicLibrary.tracks.value
        val idx = LyricsIndex.snapshot(app)
        val job = kotlin.coroutines.coroutineContext
        tracks.forEach { t ->
            job.ensureActive()   // the text changed: this search stops at once
            val text = idx[t.path]?.takeIf { it.isNotEmpty() } ?: return@forEach
            val (a, ti) = t.artist.orEmpty() to (t.title ?: t.path.substringAfterLast('/').substringBeforeLast('.'))
            if (test(ti, a, text, "file:${t.path}")) seen += "${a.lowercase()}|${ti.lowercase()}"
        }
        runCatching {
            LyricsStore(app).list().forEach { r ->
                if (!seen.add("${r.artistName.lowercase()}|${r.trackName.lowercase()}")) return@forEach
                val text = stripStamps(r.syncedLyrics ?: r.plainLyrics ?: return@forEach)
                if (test(r.trackName, r.artistName, text, hitId(app, r))) Unit
            }
        }
        // online: LRCLIB searches titles and artists, so this finds a song when the phrase is part of its name or the artist is typed too
        if (online) runCatching {
            LrclibClient(LyricsCache(null)).search(query.trim()).filter { it.hasLyrics }.forEach { r ->
                if (!seen.add("${r.artistName.lowercase()}|${r.trackName.lowercase()}")) return@forEach
                test(r.trackName, r.artistName, stripStamps(r.syncedLyrics ?: r.plainLyrics ?: return@forEach), hitId(app, r))
            }
        }
        out
    }

    suspend fun forHit(ctx: Context, hit: LyricHit): LyricsResult? = withContext(Dispatchers.IO) {
        val app = ctx.applicationContext
        when {
            hit.id.startsWith("file:") -> hit.id.removePrefix("file:").let { readEmbedded(it) ?: readSidecar(it) }
            hit.id.startsWith("rec:") -> hitRecords[hit.id.removePrefix("rec:")]?.let { toResult(it, "hit") }
            else -> null
        }
    }

    // ---- helpers ----

    internal fun toResult(r: LyricsRecord, source: String): LyricsResult? {
        if (r.instrumental) return null
        return fromText(r.syncedLyrics?.takeIf { it.isNotBlank() } ?: r.plainLyrics ?: return null, source)
    }

    /** LRC text gives synced lines, anything else becomes unsynced lines. */
    internal fun fromText(text: String, source: String): LyricsResult? {
        if (text.isBlank() || text.trim().equals("null", true)) return null
        // the other word-timed shapes become an enhanced LRC first: Apple-style TTML (a span per word or syllable), and NetEase / QQ's "[start,length]word(start,length,0)"
        val asLrc = when {
            Regex("""<tt[\s>]""", RegexOption.IGNORE_CASE).containsMatchIn(text) || text.contains("&lt;tt", true) -> MoreLyrics.toLrc(text)
            Regex("""^\s*\[\d+,\d+]""", RegexOption.MULTILINE).containsMatchIn(text) -> WordLyrics.fromYrc(text)
            else -> null
        } ?: text
        val timed = parseLrc(asLrc)
        if (timed.isNotEmpty()) return LyricsResult(timed.map { LyricLine(it.timeMs, it.text, it.words) }, true, source)
        return LyricsResult(text.lines().map { LyricLine(-1, it.trim()) }, false, source)
    }

    private val stampRe = Regex("""\[\d+:\d{1,2}(?:[.:]\d{1,3})?]""")
    private val tagRe = Regex("""^\s*\[[a-zA-Z]+:[^\]]*]\s*$""")

    private fun stripStamps(t: String) = t.lines().filterNot { tagRe.matches(it) }.joinToString("\n") { it.replace(stampRe, "").trim() }

    private fun sidecarText(path: String): String? {
        return listOf("lrc", "txt").firstNotNullOfOrNull { e -> sidecarFile(path, e)?.let { f -> runCatching { f.readText() }.getOrNull() }?.takeIf { it.isNotBlank() } }
    }

    private fun readSidecar(path: String, title: String? = null, artist: String = ""): LyricsResult? {
        for (e in listOf("lrc", "txt")) {
            val t = sidecarFile(path, e, title, artist)?.let { runCatching { it.readText() }.getOrNull() } ?: rootSidecar(path, e) ?: continue
            fromText(t, e)?.let { return it }
        }
        return null
    }

    /** When the app may not read the folder (no all-files access), root lists it and reads the same-name file. */
    private fun rootSidecar(path: String, ext: String): String? {
        if (path.isEmpty()) return null
        if (com.umutk.pulse.Shell.root != true) return null
        val song = File(path)
        val want = norm(song.name.substringBeforeLast('.'))
        val names = com.umutk.pulse.Shell.runRoot("ls -1 '${song.parent}' 2>/dev/null").lines()
        val hit = names.firstOrNull { it.endsWith(".$ext", true) && norm(it.substringBeforeLast('.')) == want } ?: return null
        val out = com.umutk.pulse.Shell.runRoot("cat '${song.parent}/${hit.replace("'", "'\\''")}'")
        return out.takeIf { it.isNotBlank() && it.length < 1_000_000 }
    }

    private fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

    /** Folders other than the song's own where lyrics files are usually kept. */
    private val lyricDirs = listOf("Lyrics", "lyrics", "Music/Lyrics", "Music/lyrics", "Download/Lyrics", "Download", "Documents/Lyrics", "Documents", "LRC", "Music")

    private val dirNames = HashMap<String, Pair<Long, List<File>>>()

    private fun filesIn(dir: File): List<File> {
        val now = System.currentTimeMillis()
        synchronized(dirNames) {
            dirNames[dir.path]?.takeIf { now - it.first < 60_000 }?.let { return it.second }
            val l = dir.listFiles()?.filter { it.isFile }.orEmpty()
            dirNames[dir.path] = now to l
            return l
        }
    }

    /**
     * The lyrics file of a song: same name next to it (any letter case, spaces and dashes ignored), then the usual
     * lyrics folders by the same rule. Only files below 1 MB count.
     */
    /** Whether a lyrics file's name is this song's: its title alone, or "Artist - Title" (either way round) with this artist. "Son Defa.lrc" is not the file of "Defa". */
    private fun named(base: String, t: String, title: String, artist: String): Boolean {
        if (norm(base) == t) return true
        val p = base.split(Regex("""\s+[-–—]\s+"""), 2).takeIf { it.size == 2 } ?: base.split('-', limit = 2).takeIf { it.size == 2 } ?: return false
        if (artist.isBlank()) return norm(p[1]) == t || norm(p[0]) == t
        return LyricsFit.score(title, artist, 0L, p[1], p[0], 0L) != null || LyricsFit.score(title, artist, 0L, p[0], p[1], 0L) != null
    }

    private fun sidecarFile(path: String, ext: String, title: String? = null, artist: String = ""): File? {
        val song = File(path)
        val base = song.name.substringBeforeLast('.')
        val want = norm(base)
        fun ok(f: File) = f.length() < 1_000_000 && f.extension.equals(ext, true)
        File(song.parentFile, "$base.$ext").takeIf { it.isFile && it.length() < 1_000_000 }?.let { return it }
        song.parentFile?.let { d -> filesIn(d).firstOrNull { ok(it) && norm(it.name.substringBeforeLast('.')) == want }?.let { return it } }
        val root = android.os.Environment.getExternalStorageDirectory()
        for (d in lyricDirs) {
            val dir = File(root, d)
            if (dir.path == song.parent) continue
            filesIn(dir).firstOrNull { ok(it) && norm(it.name.substringBeforeLast('.')) == want }?.let { return it }
        }
        // no file named like the song: one whose name holds the song's title ("Artist - Title.lrc"), next to the song or in the usual folders
        val t = title?.let { norm(it) }?.takeIf { it.length >= 3 }
        if (t != null) {
            val dirs = listOfNotNull(song.parentFile?.takeIf { path.isNotEmpty() }) + lyricDirs.map { File(root, it) }
            for (dir in dirs) filesIn(dir).firstOrNull { ok(it) && named(it.name.substringBeforeLast('.'), t, title.orEmpty(), artist) }?.let { return it }
        }
        return null
    }

    private fun embeddedText(path: String): String? =
        readEmbedded(path)?.lines?.joinToString("\n") { it.text }?.takeIf { it.isNotBlank() }

    private fun readEmbedded(path: String): LyricsResult? = runCatching {
        val f = File(path).takeIf { it.isFile } ?: return null
        val tag = when (f.extension.lowercase()) {
            "mp3" -> Id3.lyrics(f)
            "flac" -> flacLyrics(f)
            else -> null // shortcut: m4a / ogg / opus tags are not read, add atom and Ogg comment parsing if needed
        } ?: return null
        tag.synced?.let { return LyricsResult(it, true, "tag") }
        fromText(tag.text ?: return null, "tag")
    }.getOrNull()

    // ---- disk cache: filesDir/lyrics-cache/<sha>.txt, first line "source", rest the text ----

    private fun sha(s: String) = MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }.take(32)
    /** The lyrics of a song that were wrong: the downloaded copy, the saved one and the .lrc / .txt beside the file go, and it is not looked up again for a while. */
    fun forget(ctx: Context, path: String?, title: String, artist: String) {
        val app = ctx.applicationContext
        hidPrefs(app).edit().putBoolean(hidKey(title), true).apply()
        val key = "t|${artist.trim().lowercase()}|${title.trim().lowercase()}"
        // these lyrics are remembered as refused, wherever they came from (beside the file, or the copy kept in the app for a stream): a new search does not give them back
        val st = LyricsStore(app)
        val saved = runCatching { st.load(path, artist, title) }.getOrNull()
        val r0 = path?.let { p -> runCatching { localRecord(p, title, artist) }.getOrNull() } ?: saved
        val refused = rejectedSet(app, key) + listOfNotNull(r0?.let { fingerprint(it) })
        // how many times the lyrics of this song were deleted: after the second, the song asks for a search by hand instead of finding lyrics by itself
        rejPrefs(app).edit().putStringSet(sha(key), refused).putInt("n_" + sha(key), rejPrefs(app).getInt("n_" + sha(key), 0) + 1).apply()
        path?.let { runCatching { editFile(app, it).delete() } }
        // the copy kept in the app goes for every song (it was kept for a stream too, and came straight back the next time)
        saved?.let { runCatching { st.delete(it, path?.takeIf { p -> !p.contains("://") }) } }
        if (path != null && !path.contains("://")) {
            runCatching { File(path.substringBeforeLast('.') + ".lrc").delete(); File(path.substringBeforeLast('.') + ".txt").delete() }
        }
        // not marked as a miss any more: the next search gives the next likeliest find (the refused one is left out), or nothing
        missPrefs(app).edit().remove(sha(key)).apply()
        changed(); LiveLyrics.dropped()
        // the copy held in memory goes too, and the line over the player, the notification and the lock screen let go of the old lyrics at once
        memo.evictAll()
        android.os.Handler(android.os.Looper.getMainLooper()).post { LiveLyrics.dropped() }
    }

    /** One source for every place that shows lyrics: the result the lyrics button finds, as the record the lyrics pages draw. */
    fun asRecord(r: LyricsResult, title: String, artist: String): LyricsRecord =
        LyricsRecord(0L, title, artist, null, false, if (r.synced) null else r.lines.joinToString("\n") { it.text }, if (r.synced) lrcText(r) else null)

    /** The lyrics of this song were deleted twice: no lyrics are taken from the net by themselves any more, the search by hand opens instead. */
    fun manualOnly(ctx: Context, title: String, artist: String): Boolean =
        rejPrefs(ctx.applicationContext).getInt("n_" + sha("t|${artist.trim().lowercase()}|${title.trim().lowercase()}"), 0) >= 2

    private fun missPrefs(c: Context) = c.getSharedPreferences("lyrics_miss", Context.MODE_PRIVATE)
    private fun missed(c: Context, key: String, ttlMs: Long = 3L * 24 * 3600 * 1000) = System.currentTimeMillis() - missPrefs(c).getLong(sha(key), 0L) < ttlMs
    private fun markMiss(c: Context, key: String) = missPrefs(c).edit().putLong(sha(key), System.currentTimeMillis()).apply()

    // the lyrics of the search hits of this session, by hit id: kept in memory only, not on the phone
    private val hitRecords = java.util.concurrent.ConcurrentHashMap<String, LyricsRecord>()

    private fun hitId(c: Context, r: LyricsRecord): String {
        val id = sha("${r.artistName}|${r.trackName}|${r.id}".lowercase())
        hitRecords[id] = r
        return "rec:$id"
    }
}

internal class TagLyrics(val text: String?, val synced: List<LyricLine>?)

private fun flacLyrics(f: File): TagLyrics? {
  RandomAccessFile(f, "r").use { r ->
    val head = ByteArray(4); r.readFully(head)
    if (String(head, Charsets.ISO_8859_1) != "fLaC") return null
    while (true) {
        val h = r.read(); if (h < 0) return null
        val len = (r.read() shl 16) or (r.read() shl 8) or r.read()
        if (h and 0x7F == 4) {
            if (len > 8_000_000) return null
            val b = ByteArray(len); r.readFully(b)
            fun le(o: Int) = (b[o].toInt() and 255) or ((b[o + 1].toInt() and 255) shl 8) or ((b[o + 2].toInt() and 255) shl 16) or ((b[o + 3].toInt() and 255) shl 24)
            var p = 4 + le(0)
            val n = le(p); p += 4
            repeat(n) {
                val l = le(p); p += 4
                if (l < 0 || p + l > b.size) return null
                val kv = String(b, p, l, Charsets.UTF_8); p += l
                val k = kv.substringBefore('=').uppercase()
                if (k == "LYRICS" || k == "UNSYNCEDLYRICS" || k == "SYNCEDLYRICS") return TagLyrics(kv.substringAfter('='), null)
            }
            return null
        }
        if (h and 0x80 != 0) return null
        r.seek(r.filePointer + len)
    }
  }
  return null
}

/** Minimal ID3v2 reader: USLT (text, may hold LRC stamps) and SYLT (millisecond timestamps). */
internal object Id3 {
    fun lyrics(f: File): TagLyrics? {
        val d = RandomAccessFile(f, "r").use { r ->
            val h = ByteArray(10); r.readFully(h)
            if (String(h, 0, 3, Charsets.ISO_8859_1) != "ID3") return null
            val size = (h[6].toInt() shl 21) or (h[7].toInt() shl 14) or (h[8].toInt() shl 7) or h[9].toInt()
            val b = ByteArray(size.coerceIn(0, 6_000_000)); r.readFully(b)
            Triple(h[3].toInt(), h[5].toInt(), b)
        }
        val (ver, flags, b) = d
        if (ver !in 2..4) return null
        var p = 0
        if (ver >= 3 && flags and 0x40 != 0 && b.size >= 4) p = (if (ver == 4) synchsafe(b, 0) else be(b, 0, 4) + 4)
        var uslt: String? = null
        var sylt: List<LyricLine>? = null
        val idLen = if (ver == 2) 3 else 4
        val hdr = if (ver == 2) 6 else 10
        while (p + hdr <= b.size && b[p].toInt() != 0) {
            val id = String(b, p, idLen, Charsets.ISO_8859_1)
            val sz = when (ver) { 2 -> be(b, p + 3, 3); 4 -> synchsafe(b, p + 4); else -> be(b, p + 4, 4) }
            val s = p + hdr
            if (sz < 0 || s + sz > b.size) break
            if (id == "USLT" || id == "ULT") uslt = uslt ?: unsyncText(b, s, sz)
            if (id == "SYLT" || id == "SLT") sylt = sylt ?: syncText(b, s, sz)
            p = s + sz
        }
        return if (uslt == null && sylt == null) null else TagLyrics(uslt, sylt)
    }

    private fun be(b: ByteArray, o: Int, n: Int): Int { var v = 0; for (i in 0 until n) v = (v shl 8) or (b[o + i].toInt() and 255); return v }
    private fun synchsafe(b: ByteArray, o: Int) = (b[o].toInt() shl 21) or (b[o + 1].toInt() shl 14) or (b[o + 2].toInt() shl 7) or b[o + 3].toInt()

    private fun charset(enc: Int) = when (enc) { 1 -> Charsets.UTF_16; 2 -> Charsets.UTF_16BE; 3 -> Charsets.UTF_8; else -> Charsets.ISO_8859_1 }

    /** Index after the terminator of the string that starts at [from]. */
    private fun skipTerm(b: ByteArray, from: Int, end: Int, enc: Int): Int {
        var i = from
        if (enc == 1 || enc == 2) { while (i + 1 < end && !(b[i].toInt() == 0 && b[i + 1].toInt() == 0)) i += 2; return i + 2 }
        while (i < end && b[i].toInt() != 0) i++
        return i + 1
    }

    private fun unsyncText(b: ByteArray, s: Int, sz: Int): String? {
        if (sz < 5) return null
        val enc = b[s].toInt()
        val t = skipTerm(b, s + 4, s + sz, enc)
        return if (t >= s + sz) null else String(b, t, s + sz - t, charset(enc))
    }

    private fun syncText(b: ByteArray, s: Int, sz: Int): List<LyricLine>? {
        if (sz < 7 || b[s + 4].toInt() != 2) return null // only millisecond stamps
        val enc = b[s].toInt()
        val end = s + sz
        var p = skipTerm(b, s + 6, end, enc)
        val out = ArrayList<LyricLine>()
        while (p < end) {
            val q = skipTerm(b, p, end, enc)
            if (q + 4 > end) break
            val txtEnd = q - (if (enc == 1 || enc == 2) 2 else 1)
            out += LyricLine(be(b, q, 4).toLong() and 0xFFFFFFFFL, String(b, p, (txtEnd - p).coerceAtLeast(0), charset(enc)).trim('\n', '\r'))
            p = q + 4
        }
        return out.takeIf { it.isNotEmpty() }?.sortedBy { it.timeMs }
    }
}
