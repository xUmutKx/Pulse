package com.umutk.pulse.extras.music

import com.umutk.pulse.extras.music.poweramp.songName
import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import com.umutk.pulse.extras.music.poweramp.displayName

/**
 * YouTube Music and Spotify in the music player's search (a setting, off by default): the songs on the phone come first, then YouTube Music's,
 * then Spotify's (when signed in). A song that is already on the phone is not listed again. YouTube Music songs play in the music player itself (their audio stream); a Spotify song
 * is played from YouTube Music too (the same title and artist), since Spotify only lets its own app play its songs.
 */
object OnlineMusic {
    class Hit(val title: String, val artist: String, val thumb: String?, val source: String, val ytId: String?)

    private fun norm(s: String) = s.lowercase().replace(Regex("\\(.*?\\)|\\[.*?\\]|official|audio|video|lyrics|- topic"), "").replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

    private suspend fun ytInit(ctx: Context) = withContext(Dispatchers.Main) {
        if (OnlineArt.app == null) OnlineArt.app = ctx.applicationContext
        runCatching { com.umutk.pulse.extras.ytx.YTXTubeApplication.init(ctx) } }

    /** The versions nobody searched for: sped up, slowed, reverb, nightcore, 8D, karaoke, hour-long loops (each is kept when the search itself asks for it). */
    private val altVersion = Regex("sped\\s*up|speed\\s*up|spedup|slowed|reverb|nightcore|\\b8d\\b|bass\\s*boosted|karaoke|\\b1\\s*hour|\\b10\\s*hours?|\\bloop\\b|tiktok version|hızlandırılmış|yavaşlatılmış", RegexOption.IGNORE_CASE)

    /** A song as it is meant to be heard: six minutes or shorter (a full album, a mix or an hour-long loop is longer), and not an altered version the search did not ask for. */
    fun songLike(title: String, durationSec: Long, query: String): Boolean {
        if (durationSec > 360L || (durationSec in 1L..29L)) return false
        val m = altVersion.findAll(title).map { it.value.lowercase().replace(Regex("\\s+"), "") }.toList()
        return m.isEmpty() || m.all { query.lowercase().replace(Regex("\\s+"), "").contains(it) }
    }

    suspend fun youtube(ctx: Context, q: String): List<Hit> {
        ytInit(ctx)
        // the songs of six minutes or less only (the music player's rule): the first good results were followed by long videos, sped up and slowed copies
        val all = runCatching { com.umutk.pulse.extras.ytx.YouTube.searchMusic(q) }.getOrDefault(emptyList())
        val good = all.filter { songLike(it.title, it.durationSec, q) }
        // YouTube's own order stays (its first results are the right ones); only the long ones and the altered copies leave
        return good.take(15)
            .map { Hit(it.title, it.channel.replace(" - Topic", "", true).trim(), it.thumbnail, "yt", it.id) }
    }

    private fun hits(l: List<com.umutk.pulse.extras.ytx.VideoItem>) = l.map { Hit(it.title, it.channel.replace(" - Topic", "", true).trim(), it.thumbnail, "yt", it.id) }

    /** The YouTube Music account signed in in YTXTube (its own sign-in): its liked songs, what it played lately, its playlists. Empty when not signed in. */
    suspend fun ytSignedIn(ctx: Context): Boolean { ytInit(ctx); return runCatching { com.umutk.pulse.extras.ytx.Account.signedIn }.getOrDefault(false) }
    suspend fun ytLiked(ctx: Context): List<Hit> { ytInit(ctx); return hits(runCatching { com.umutk.pulse.extras.ytx.InnerTube.musicLiked() }.getOrDefault(emptyList())) }
    suspend fun ytHistory(ctx: Context): List<Hit> { ytInit(ctx); return hits(runCatching { com.umutk.pulse.extras.ytx.InnerTube.musicHistory() }.getOrDefault(emptyList())) }
    suspend fun ytPlaylists(ctx: Context): List<com.umutk.pulse.extras.ytx.PlaylistRef> { ytInit(ctx); return runCatching { com.umutk.pulse.extras.ytx.InnerTube.playlists() }.getOrDefault(emptyList()) }
    suspend fun ytPlaylist(ctx: Context, id: String): List<Hit> { ytInit(ctx); return hits(runCatching { com.umutk.pulse.extras.ytx.InnerTube.playlist(id).videos }.getOrDefault(emptyList())) }

    suspend fun spotify(ctx: Context, q: String): List<Hit> =
        runCatching { com.umutk.pulse.extras.spotify.SpotifyApi(ctx).search(q) }.getOrDefault(emptyList()).take(10)
            .map { Hit(it.title, it.artist, it.image, "sp", null) }

    /** The online hits that are not already among the [local] songs (title and artist), YouTube Music first, then Spotify; each song once. */
    fun merge(local: List<Track>, yt: List<Hit>, sp: List<Hit>): List<Hit> {
        val have = local.map { norm(it.songName()) }.toHashSet()
        val seen = HashSet<String>()
        return (yt + sp).filter { h -> val k = norm(h.title); k.isNotEmpty() && k !in have && have.none { it.contains(k) } && seen.add(k + "|" + norm(h.artist)) }
    }

    /** The direct audio address of a YouTube Music song (the one the music player's own engine can play), or null. Blocking. */
    private fun streamUrl(id: String): String? = runCatching {
        com.umutk.pulse.extras.ytx.StreamSelection.selectAudio(com.umutk.pulse.extras.ytx.StreamCache.getOrLoad(id))?.content
    }.getOrNull()?.takeIf { it.isNotBlank() }

    /** [streamUrl] for the tapped song: a slow or failed answer is asked again (up to three times, a little apart), so a tap does not just do nothing. */
    private suspend fun streamUrlRetry(id: String): String? {
        repeat(3) { n ->
            val u = kotlinx.coroutines.withTimeoutOrNull(12_000L) { kotlinx.coroutines.runInterruptible(Dispatchers.IO) { streamUrl(id) } }
            if (u != null) return u
            kotlinx.coroutines.delay(400L * (n + 1))
        }
        return null
    }

    /** The song being opened after a tap (its title), or null: the pages show a loading bar for it. */
    val loading = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    /** Set when the tapped song could not be opened at all (the pages show it for a moment). */
    val failed = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    /**
     * A mix of artists like [artist] (or like the song [seedId]): YouTube Music's radio of the seed and of two of the songs it brings by other artists,
     * mixed one artist after another, at most two songs per artist and the seed artist only now and then. No fixed list: the artists come from the seed.
     */
    suspend fun similarMix(ctx: Context, artist: String, seedId: String? = null): List<Hit> = withContext(Dispatchers.IO) {
        ytInit(ctx)
        val seed = seedId ?: youtube(ctx, artist).firstOrNull()?.ytId ?: return@withContext emptyList()
        val own = artistKey(artist)
        val first = runCatching { com.umutk.pulse.extras.ytx.MusicRadio.after(seed) }.getOrDefault(emptyList())
        val others = first.filter { artistKey(it.channel.replace(" - Topic", "", true)) != own }.distinctBy { artistKey(it.channel) }.take(2)
        val more = kotlinx.coroutines.coroutineScope { others.map { v -> async { runCatching { com.umutk.pulse.extras.ytx.MusicRadio.after(v.id) }.getOrDefault(emptyList()) } }.map { it.await() } }
        val all = (first + more.flatten()).filter { !ListenLog.disliked(ctx, it.id, it.channel) }.map { hitOf(it) }.distinctBy { it.ytId }
        val byArtist = LinkedHashMap<String, ArrayDeque<Hit>>()
        all.forEach { h -> byArtist.getOrPut(artistKey(h.artist)) { ArrayDeque() }.add(h) }
        val out = ArrayList<Hit>()
        var round = 0
        while (out.size < 50 && round < 2) {
            byArtist.forEach { (a, q) -> if (out.size < 50 && (a != own || out.size % 6 == 0)) q.removeFirstOrNull()?.let { out += it } }
            round++
        }
        out
    }

    /** The YouTube Music id of [h]: its own, or (a Spotify song) the best match of its title and artist. */
    private suspend fun idOf(ctx: Context, h: Hit): String? = h.ytId ?: youtube(ctx, "${h.artist} ${h.title}").firstOrNull()?.ytId

    /** What each online stream address in the queue is: its song and YouTube id (the radio and the history need them). */
    private val byUrl = java.util.concurrent.ConcurrentHashMap<String, Pair<Hit, String>>()
    /** The song and the YouTube id of an online stream address of the queue, or null for a song of the phone. */
    fun ofUrl(path: String): Pair<Hit, String>? = Chapters.real(path).let { byUrl[it] ?: OfflineCache.hit(it) }
    private var radioJob: kotlinx.coroutines.Job? = null

    private fun namesFile(c: Context) = java.io.File(c.filesDir, "resume_online.json")
    /** The online songs of the kept queue: which address is which song. Without it a queue that came back after a restart had addresses nobody knew (no cover, no lyrics, no new address once they ran out, and nothing joined the queue). */
    fun keepNames(c: Context, queue: List<Track>) { runCatching {
        val o = org.json.JSONObject()
        queue.forEach { t -> val u = Chapters.real(t.path); byUrl[u]?.let { (h, id) -> o.put(u, org.json.JSONObject().put("t", h.title).put("a", h.artist).put("p", h.thumb ?: "").put("id", id)) } }
        if (o.length() == 0) namesFile(c).delete() else namesFile(c).writeText(o.toString())
    } }
    fun loadNames(c: Context) { runCatching {
        val f = namesFile(c); if (!f.exists()) return
        if (OnlineArt.app == null) OnlineArt.app = c.applicationContext
        val o = org.json.JSONObject(f.readText())
        o.keys().forEach { u -> val m = o.getJSONObject(u); val p = m.optString("p").ifEmpty { null }; byUrl.putIfAbsent(u, Hit(m.optString("t"), m.optString("a"), p, "yt", m.getString("id")) to m.getString("id")) }
    } }
    /** The artist of a song of the kept queue (the list file has room for its name only). */
    fun named(t: Track): Track = byUrl[Chapters.real(t.path)]?.first?.let { h -> t.copy(artist = t.artist ?: h.artist) } ?: t
    /** The queue came back with an online song in it: once it plays, new songs go on joining it as before. */
    fun goOn(c: Context, engine: MusicPlayerEngine) { val app = c.applicationContext
        playScope.launch {
            if (engine.state.value.queue.none { ofUrl(it.path) != null }) return@launch
            val st = engine.state.first { it.isPlaying && it.current != null }
            val id = ofUrl(st.current!!.path)?.second ?: return@launch
            if (radioJob?.isActive == true || startJob?.isActive == true) return@launch
            ytInit(app); startRadio(app, engine, id)
        }
    }

    private fun track(h: Hit, url: String, id: String): Track { OnlineArt.put(url, h.thumb); byUrl[url] = h to id; return Track(path = url, title = h.title, artist = h.artist) }

    private fun hitOf(v: com.umutk.pulse.extras.ytx.VideoItem) = Hit(v.title, v.channel.replace(" - Topic", "", true).trim(), v.thumbnail, "yt", v.id)

    /** The songs the station refills from: the seed and what YouTube placed closest to it (Flow's MusicRadioPlanner, GPL-3.0: refilling from the newest tail instead drifts away from the seed's genre). */
    private var radioAnchors: List<String> = emptyList()
    private val usedAnchors = HashSet<String>()
    private const val MAX_PER_ARTIST = 2

    private fun artistKey(a: String) = a.lowercase().substringBefore(",").substringBefore("&").substringBefore(" feat").trim()

    /** Adds the next songs of YouTube Music's radio for [seed] to the queue: none that was played lately or is queued, and no artist more than twice (as Flow's stations). */
    private suspend fun addRadio(ctx: Context, engine: MusicPlayerEngine, seed: String, artistHint: String, next: Boolean = false) {
        // [next]: the songs go right after the playing one instead of the end of the queue
        var put = 0
        val played = OnlineHistory.all(ctx).take(60).map { it.id }.toSet()
        val state = engine.state.value
        val queue = state.queue
        val queued = queue.mapNotNull { ofUrl(it.path)?.second }.toMutableSet()
        val counts = HashMap<String, Int>()
        queue.forEach { t -> ofUrl(t.path)?.first?.artist?.let { counts.merge(artistKey(it), 1, Int::plus) } }
        val all = com.umutk.pulse.extras.ytx.Neuro.rank(com.umutk.pulse.extras.ytx.MusicRadio.after(seed).filter { it.id !in played && it.id !in queued && !ListenLog.disliked(ctx, it.id, it.channel) })
        if (radioAnchors.isEmpty() && all.isNotEmpty()) { radioAnchors = (listOf(seed) + all.map { it.id }).distinct().take(8); usedAnchors.clear(); usedAnchors.add(seed) }
        val added = HashSet<String>()
        // the songs are picked first (no network), then all their audio addresses are found at the same time: the queue fills at once, in order,
        // instead of one song every second or two
        suspend fun append(candidates: List<Hit>) {
            val pick = ArrayList<Pair<Hit, String>>()
            val c2 = HashMap(counts)
            for (hit in candidates) {
                if (added.size + pick.size >= 8) break
                val id = hit.ytId ?: continue
                if (id in played || id in queued || id in added || pick.any { it.second == id } || ListenLog.disliked(ctx, id, hit.artist)) continue
                val artist = artistKey(hit.artist)
                if (artist.isNotEmpty() && c2.getOrDefault(artist, 0) >= MAX_PER_ARTIST) continue
                if (artist.isNotEmpty()) c2.merge(artist, 1, Int::plus)
                pick += hit to id
            }
            val urls = kotlinx.coroutines.coroutineScope { pick.map { (_, id) -> async(Dispatchers.IO) { kept(ctx, id) ?: streamUrl(id) } }.map { it.await() } }
            pick.forEachIndexed { i, (hit, id) ->
                val url = urls[i] ?: return@forEachIndexed
                withContext(Dispatchers.Main) {
                    // another list was started meanwhile (songs of the phone): these belong to the old one
                    if (engine.player.currentMediaItem?.mediaId?.let { ofUrl(it) } == null) return@withContext
                    val t = track(hit, url, id)
                    val p = engine.player
                    if (next && p.mediaItemCount > 0) { val at = (p.currentMediaItemIndex + 1 + put).coerceAtMost(p.mediaItemCount); p.addMediaItem(at, engine.itemOf(t)); put++ }
                    else engine.addToQueue(t)
                }
                added += id
                queued += id
                artistKey(hit.artist).takeIf { it.isNotEmpty() }?.let { counts.merge(it, 1, Int::plus) }
            }
        }
        // the songs of the same kind in a shuffled order (a setting), the radio's own order otherwise
        append(all.map(::hitOf).let { if (MusicSettings.similarShuffle(ctx)) it.shuffled() else it })
        // A radio may return entries whose audio URLs have expired. Keep the queue moving with a fresh search in that case.
        if (added.size < 4) {
            val title = queue.getOrNull(state.index)?.title.orEmpty()
            // the artist's mix brings the artists like them too (the same scene, the same mood), not only their own songs
            val query = artistHint.takeIf { it.isNotBlank() }?.let { "$it mix" }
                ?: title.takeIf { it.isNotBlank() }?.let { "$it similar songs" }
            if (query != null) append(runCatching { youtube(ctx, query) }.getOrDefault(emptyList()))
        }
    }

    /**
     * Keeps the queue going while online songs play: every song that starts is written to the history, and when fewer than four are left the queue is filled from
     * YouTube Music's radio of the last one. It stops by itself when a song of the phone starts.
     */
    private fun startRadio(ctx: Context, engine: MusicPlayerEngine, seedId: String) {
        radioJob?.cancel()
        radioAnchors = emptyList(); usedAnchors.clear()
        radioJob = kotlinx.coroutines.CoroutineScope(Dispatchers.Default).launch {
            var fetching = false
            // the queue is set on the main thread a moment after this starts: the state of the song before (a song of the phone) came first, and the radio stopped
            // at once, so one online song played and the player went back to the phone's songs. The radio waits for the first online song, then goes on while online songs play
            engine.state.dropWhile { st -> st.current?.path?.let { ofUrl(it) == null } ?: true }
                .takeWhile { st -> st.current == null || ofUrl(st.current.path) != null }.collect { st ->
                st.current?.path?.let { ofUrl(it) }?.let { (hit, id) -> OnlineHistory.record(ctx, id, hit.title, hit.artist, hit.thumb) }
                val left = st.queue.size - st.index - 1
                if (!fetching && st.queue.isNotEmpty() && left < 4) {
                    fetching = true
                    try {
                        val last = st.queue.lastOrNull()?.path?.let { ofUrl(it) }
                        // the next anchor not used yet; with none left (or none known yet) the last queued song
                        val anchor = (if (radioAnchors.isEmpty()) null else radioAnchors.firstOrNull { it !in usedAnchors }?.also { usedAnchors.add(it) }) ?: last?.second ?: seedId
                        addRadio(ctx, engine, anchor, last?.first?.artist.orEmpty())
                    } finally { fetching = false }
                }
            }
        }
    }

    /** "For you": the radio of what was played lately (and of the liked songs when signed in), mixed, without what was played already. */
    // "For you" is fetched once in the background when the music player opens and kept for half an hour, so the online page is full the moment it opens
    @Volatile private var fyCache: Pair<Long, List<Hit>>? = null
    suspend fun forYou(ctx: Context): List<Hit> {
        fyCache?.let { (t, l) -> if (System.currentTimeMillis() - t < 30 * 60_000L && l.isNotEmpty()) return l }
        return forYouFresh(ctx).also { if (it.isNotEmpty()) fyCache = System.currentTimeMillis() to it }
    }
    /** Fetches "For you" ahead, off the main thread (the music player calls it when it opens). */
    fun prefetch(ctx: Context) {
        if (fyCache != null || OnlineHistory.all(ctx).isEmpty()) return
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch { runCatching { forYou(ctx.applicationContext) } }
    }
    private suspend fun forYouFresh(ctx: Context): List<Hit> {
        ytInit(ctx)
        val hist = OnlineHistory.all(ctx)
        // the taste of the person comes first: for each artist the listening log scored highest, the song of theirs played last is a seed (then the last songs and the liked ones)
        val loved = ListenLog.topArtists(ctx, 4)
        val lovedSeeds = loved.mapNotNull { a -> hist.firstOrNull { artistKey(it.artist) == a }?.id }
        val seeds = (lovedSeeds + hist.take(2).map { it.id } + (if (ytSignedIn(ctx)) ytLiked(ctx).take(2).mapNotNull { it.ytId } else emptyList())).distinct().take(7)
        if (seeds.isEmpty()) return youtube(ctx, "top hits this week")
        val played = hist.take(80).map { it.id }.toSet()
        // what the person gave up (stars, skips) is not offered again
        // each radio is put in the order of YTXTube's taste engine (what is watched, searched and turned down there), so the music and the videos learn from one another
        val lists = seeds.map { s -> com.umutk.pulse.extras.ytx.Neuro.rank(com.umutk.pulse.extras.ytx.MusicRadio.after(s).filter { it.id !in played && !ListenLog.disliked(ctx, it.id, it.channel) }).map { hitOf(it) } }
        val out = LinkedHashMap<String, Hit>()
        var i = 0
        while (out.size < 40 && lists.any { i < it.size }) { lists.forEach { l -> l.getOrNull(i)?.let { h -> h.ytId?.let { id -> out.putIfAbsent(id, h) } } }; i++ }
        // songs of the artists the person likes most go first, the rest keep their order
        return out.values.toList().sortedBy { h -> if (artistKey(h.artist) in loved) 0 else 1 }.ifEmpty { youtube(ctx, "top hits this week") }
    }

    /** The online songs played lately (newest first). */
    fun history(ctx: Context): List<Hit> = OnlineHistory.all(ctx).map { Hit(it.title, it.artist, it.thumb, "yt", it.id) }

    /**
     * Plays [list] from [index] in the music player itself (its engine, its queue, its notification, whichever look is on): nothing else opens.
     * The tapped song starts first; the next ones are found in the background and join the queue as they are ready.
     */
    suspend fun playHere(ctx: Context, list: List<Hit>, index: Int, max: Int = 30, similar: Boolean = false, /** An address already found (YTXTube's own, when the song comes from there). */ ready: String? = null, fromMs: Int = 0): Boolean {
        val h = list.getOrNull(index) ?: return false
        ytInit(ctx)
        radioJob?.cancel()
        loading.value = h.title.ifBlank { "…" }; failed.value = null
        val seedId = try { withContext(Dispatchers.IO) { idOf(ctx, h) } ?: idOf(ctx, h) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Throwable) { null }
        if (seedId == null) { loading.value = null; failed.value = h.title; return false }
        // a song kept on the phone starts from there
        val first = kept(ctx, seedId) ?: ready ?: streamUrlRetry(seedId)
        if (first == null) { loading.value = null; failed.value = h.title; return false }
        val engine = MusicPlayerEngine.get(ctx)
        withContext(Dispatchers.Main) { engine.playQueue(listOf(track(h, first, seedId)), 0); if (fromMs > 0) engine.seekTo(fromMs) }
        // the song may still not start (an address that has expired, a stall): after a few seconds it is asked again once with a fresh address
        val started = kotlinx.coroutines.withTimeoutOrNull(if (ready != null) 5_000L else 9_000L) { engine.state.first { it.isPlaying } } != null
        if (!started && engine.state.value.current?.path == first) {
            runCatching { com.umutk.pulse.extras.ytx.StreamCache.invalidate(seedId) }
            streamUrlRetry(seedId)?.takeIf { it != first }?.let { again -> withContext(Dispatchers.Main) { engine.playQueue(listOf(track(h, again, seedId)), 0); if (fromMs > 0) engine.seekTo(fromMs) } }
        }
        loading.value = null
        // the radio runs from the first song on (it fills the queue behind the rest of the list and goes on for as long as online songs play)
        // a song tapped in a search plays on its own (as YouTube Music's search); the menu's Similar starts its songs of the same kind
        if (similar && !MusicSettings.similarNext(ctx)) return true
        startRadio(ctx, engine, seedId)
        // the rest of the list is found at the same time (a few at once), then joins the queue in its order
        // a song tapped among search results goes on with songs of its own kind (the radio above), not with the other results of the search (a setting)
        val rest = if (similar && MusicSettings.similarNext(ctx)) emptyList() else list.drop(index + 1).take(max)
        val found = kotlinx.coroutines.coroutineScope {
            rest.map { n -> async(Dispatchers.IO) { idOf(ctx, n)?.let { id -> (kept(ctx, id) ?: streamUrl(id))?.let { u -> Triple(n, u, id) } } } }.map { it.await() }
        }
        withContext(Dispatchers.Main) {
            if (engine.player.currentMediaItem?.mediaId?.let { ofUrl(it) } == null) return@withContext
            // the list's own songs come right behind the one that plays, before what the radio has put there meanwhile
            val p = engine.player; val have = HashSet<String>(); for (i in 0 until p.mediaItemCount) ofUrl(p.getMediaItemAt(i).mediaId)?.second?.let { have += it }
            val mine = found.filterNotNull()
            val twice = mine.map { it.third }.toHashSet()
            for (i in p.mediaItemCount - 1 downTo p.currentMediaItemIndex + 1) if (ofUrl(p.getMediaItemAt(i).mediaId)?.second in twice) { ofUrl(p.getMediaItemAt(i).mediaId)?.second?.let { have -= it }; p.removeMediaItem(i) }
            engine.playNext(mine.filter { it.third !in have }.map { (n, u, id) -> track(n, u, id) })
        }
        return true
    }

    /** The queue path of a song kept on the phone, or null. */
    private fun kept(ctx: Context, id: String): String? = if (OfflineCache.file(ctx, id) != null) OfflineCache.PREFIX + id else null

    /**
     * Songs of the same kind as [title] by [artist] come next: they are put right after the playing song, not at the far end of the queue.
     * For a song of the phone they are picked from the phone itself (no internet needed); an online song gets YouTube Music's radio of it, which goes on.
     * [done] is called on the main thread with false when nothing could be found.
     */
    fun startSimilar(ctx: Context, path: String, title: String, artist: String, done: (Boolean) -> Unit = {}) {
        val app = ctx.applicationContext
        playScope.launch {
            val ok = runCatching {
                val engine = MusicPlayerEngine.get(app)
                val online = ofUrl(path)
                if (online == null) {
                    val lib = MusicLibrary.tracks.value
                    val seed = AlbumIndex.byPath(Chapters.real(path)) ?: Track(path, title, artist = artist)
                    val queued = engine.state.value.let { st -> st.queue.take(st.index + 1).map { it.path } }.toHashSet()
                    val local = withContext(Dispatchers.Default) { LocalSimilar.of(app, lib.filter { it.path !in queued }, seed, 25) }
                    if (local.size >= 3) {
                        // the same songs further down the queue move up instead of playing twice
                        val paths = local.mapTo(HashSet()) { it.path }
                        val p = engine.player
                        for (i in p.mediaItemCount - 1 downTo p.currentMediaItemIndex + 1) if (p.getMediaItemAt(i).mediaId in paths) p.removeMediaItem(i)
                        engine.playNext(local)
                        return@runCatching true
                    }
                }
                ytInit(app)
                val id = online?.second ?: withContext(Dispatchers.IO) { youtube(app, "$artist $title").firstOrNull()?.ytId } ?: return@runCatching false
                val before = engine.player.mediaItemCount
                withContext(Dispatchers.IO) { addRadio(app, engine, id, artist, next = true) }
                if (online != null) startRadio(app, engine, id)
                engine.player.mediaItemCount > before
            }.getOrDefault(false)
            done(ok)
        }
    }

    /** The scope the online songs are started in: it outlives the page that was tapped (a search that closes as the song starts no longer cancels it). */
    private val playScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.Main)
    private var startJob: kotlinx.coroutines.Job? = null
    /** Starts [list] from [index] in the music player (YTXTube's player when it cannot be opened here), whatever happens to the page that asked. */
    fun start(ctx: Context, list: List<Hit>, index: Int, max: Int = 30, similar: Boolean = false, ready: String? = null, fromMs: Int = 0, begun: () -> Unit = {}) {
        val app = ctx.applicationContext
        // one start at a time: a song tapped while another was still being opened kept the first one's list and radio running, and both filled the queue
        startJob?.cancel()
        startJob = playScope.launch {
            val ok = try { playHere(app, list, index, max, similar, ready, fromMs) } catch (e: kotlinx.coroutines.CancellationException) { begun(); throw e } catch (e: Throwable) { false }
            loading.value = null
            begun()
            if (!ok) list.getOrNull(index)?.let { runCatching { play(app, it) } }
        }
    }

    /**
     * Puts the online song [h] in the queue without stopping the one that plays: right after it ([next]) or at the end.
     * Its audio address is found first; [done] is called on the main thread with false when the song could not be opened.
     */
    fun enqueue(ctx: Context, h: Hit, next: Boolean, done: (Boolean) -> Unit = {}) = enqueue(ctx, listOf(h), next) { done(it > 0) }

    /** A new address for the online song now at [url] (the old one ran out); [done] on the main thread, null when there is none. */
    fun freshUrl(ctx: Context, url: String, done: (String?) -> Unit) {
        val app = ctx.applicationContext
        val (h, id) = ofUrl(url) ?: return done(null)
        playScope.launch {
            val fresh = runCatching {
                runCatching { com.umutk.pulse.extras.ytx.StreamCache.invalidate(id) }
                streamUrlRetry(id)?.takeIf { it != url }?.also { track(h, it, id) }
            }.getOrNull()
            done(fresh)
        }
    }

    /** [list] in the queue, in its order, after the playing song ([next]) or at the end; [done] gets how many could be opened. */
    fun enqueue(ctx: Context, list: List<Hit>, next: Boolean, done: (Int) -> Unit = {}) {
        val app = ctx.applicationContext
        playScope.launch {
            val n = runCatching {
                ytInit(app)
                // all addresses are found at the same time, then the songs go in together, in their order
                val tracks = kotlinx.coroutines.coroutineScope {
                    list.map { h -> async(Dispatchers.IO) { idOf(app, h)?.let { id -> (kept(app, id) ?: streamUrlRetry(id))?.let { u -> Triple(h, u, id) } } } }.map { it.await() }
                }.filterNotNull().map { (h, u, id) -> track(h, u, id) }
                if (tracks.isEmpty()) return@runCatching 0
                val engine = MusicPlayerEngine.get(app)
                if (engine.player.mediaItemCount == 0) engine.playQueue(tracks)
                else if (next) engine.playNext(tracks) else tracks.forEach { engine.addToQueue(it) }
                tracks.size
            }.getOrDefault(0)
            done(n)
        }
    }

    /** Plays [h] in YTXTube's music player: the fallback when the song could not be opened in the music player (a Spotify song is looked up on YouTube Music first). */
    suspend fun play(ctx: Context, h: Hit) {
        val id = h.ytId ?: youtube(ctx, "${h.artist} ${h.title}").firstOrNull()?.ytId ?: return
        withContext(Dispatchers.Main) {
            runCatching {
                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/watch?v=$id"))
                    .setClassName(ctx, "com.umutk.pulse.extras.ytx.YtxActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }
}
