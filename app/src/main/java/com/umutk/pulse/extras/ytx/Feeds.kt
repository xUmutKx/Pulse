package com.umutk.pulse.extras.ytx

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.launch


/** The ids a feed has shown, with the hour they were shown; forgotten after three days (and only the last 3000 are kept). */
internal object SeenFeed {
    private const val KEEP_HOURS = 72L
    private val prefs by lazy { YTXTubeApplication.appContext.getSharedPreferences("ytx_seen_feed", android.content.Context.MODE_PRIVATE) }
    private fun now() = System.currentTimeMillis() / 3_600_000L
    @Synchronized fun load(key: String): HashSet<String> {
        val cut = now() - KEEP_HOURS
        return prefs.getString(key, "").orEmpty().lineSequence().mapNotNull { l ->
            val id = l.substringBefore(':'); val h = l.substringAfter(':', "0").toLongOrNull() ?: 0L
            id.takeIf { it.isNotBlank() && h >= cut }
        }.toHashSet()
    }
    @Synchronized fun add(key: String, ids: List<String>) {
        if (ids.isEmpty()) return
        val cut = now() - KEEP_HOURS; val h = now()
        val kept = prefs.getString(key, "").orEmpty().lineSequence().filter { l -> (l.substringAfter(':', "0").toLongOrNull() ?: 0L) >= cut && l.substringBefore(':') !in ids }
        val all = (kept + ids.map { "$it:$h" }).toList().takeLast(3000)
        prefs.edit().putString(key, all.joinToString("\n")).apply()
    }
}

/** Home leaves out what was already watched here (the history kept on the phone, and videos with a saved place), so new ones come up. On by default. */
object HideWatched {
    private val prefs by lazy { YTXTubeApplication.appContext.getSharedPreferences("ytx_home_feed", android.content.Context.MODE_PRIVATE) }
    var on by mutableStateOf(runCatching { prefs.getBoolean("hide_watched", true) }.getOrDefault(true))
        private set
    fun set(v: Boolean) { on = v; prefs.edit().putBoolean("hide_watched", v).apply() }
    /** The watched ids (read on the main thread: the resume places are Compose state). */
    fun ids(): Set<String> = if (!on) emptySet() else HashSet<String>(WatchedLog.recentIds(200)).apply { addAll(ResumeStore.positions.keys) }
}

@Stable
class FeedState(
    private val scope: CoroutineScope,
    private val freshOnRefresh: Boolean = false,
    /** When set, the last feed is kept on the phone and shown at once at the next start, while the new one loads (as Flow's home feed cache). */
    private val cacheKey: String? = null,
    private val loader: suspend (next: String?) -> FeedPage,
) {
    var videos by mutableStateOf<List<VideoItem>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    var generation by mutableStateOf(0)
        private set

    var refreshing by mutableStateOf(false)
        private set

    /**
     * The new feed that came in while the kept one of the last time was on screen and being looked at. It is not swapped in under the finger
     * (that made the list jump to its top and every card change mid-scroll): the list puts it in when it rests at its top, or adds it below
     * the kept cards when they run out ([loadMore]).
     */
    var staged by mutableStateOf<FeedPage?>(null)
        private set
    private var next: String? = null
    private var loaded = false
    /** What is on screen is the kept feed of the last time (not yet replaced by a fresh one). */
    private var showingCache = false

    // the videos the feed already showed: kept on the phone for the home feed (a few days), so the next start and every refresh bring new ones.
    // Read off the main thread the first time a page is asked for (it is a few thousand lines).
    private val shown = HashSet<String>()
    private var shownRead = false
    private suspend fun readShown() {
        if (shownRead) return
        shownRead = true
        if (freshOnRefresh && cacheKey != null) shown += withContext(Dispatchers.IO) { SeenFeed.load(cacheKey) }
    }
    private suspend fun markShown(ids: List<String>) {
        shown += ids
        if (freshOnRefresh && cacheKey != null) withContext(Dispatchers.IO) { SeenFeed.add(cacheKey, ids) }
    }
    private var job: Job? = null
    val hasMore get() = next != null || staged != null
    /** Takes out what was just marked "not interested" (or its channel) without loading again. */
    fun dropHidden() { videos = videos.filter(Taste::ok) }

    /** Home: the watched ids to leave out (empty for the other feeds, or with the setting off). Reads the phone's history: call off the main thread. */
    private fun watched(): Set<String> = if (cacheKey == "home") HideWatched.ids() else emptySet()

    fun ensureLoaded() {
        if (loaded || loading) return
        // the feed of the last time shows at once: read and filtered on its own thread while the activity was being made ([FeedCache.prefetch])
        if (cacheKey != null && videos.isEmpty()) FeedCache.ready(cacheKey)?.takeIf { it.size >= 6 }?.let { videos = it; showingCache = true; generation++ }
        if (cacheKey != null && videos.isEmpty()) scope.launch {
            val cached = withContext(Dispatchers.IO) { FeedCache.read(cacheKey) }
            if (videos.isEmpty() && cached.size >= 6) { videos = cached; showingCache = true; generation++ }
        }
        load(background = true)
    }

    /** A new feed asked for by the person (pull down, a new account): it replaces the list now. */
    fun refresh() = load(background = false)

    private fun load(background: Boolean) {
        loaded = true
        loading = true
        refreshing = !background && videos.isNotEmpty()
        error = null
        job?.cancel()
        job = scope.launch {
            val skip = withContext(Dispatchers.IO) { watched() }
            readShown()
            runCatching { if (freshOnRefresh && (shown.isNotEmpty() || skip.isNotEmpty())) loadFresh(skip) else loader(null) }
                .onSuccess {
                    // the ranking by taste is work for the processor: done off the main thread, so the list does not stutter while the page arrives
                    val list = withContext(Dispatchers.Default) {
                        val kept = if (skip.isEmpty()) it.videos else it.videos.filter { v -> v.id !in skip }.ifEmpty { it.videos }
                        if (freshOnRefresh) Taste.rank(kept) else kept.filter(Taste::ok)
                    }
                    if (background && showingCache && videos.isNotEmpty()) {
                        // the kept feed is on screen: the new one waits for the list to rest at its top
                        staged = FeedPage(list, it.next)
                        next = null
                    } else {
                        put(list, it.next)
                    }
                    if (freshOnRefresh) markShown(it.videos.map { v -> v.id })
                    cacheKey?.let { k -> withContext(Dispatchers.IO) { FeedCache.write(k, list.take(40)) } }
                }
                .onFailure { e -> if (e is kotlinx.coroutines.CancellationException) throw e; error = if (videos.isEmpty()) friendly(e) else null }
            loading = false
            refreshing = false
        }
    }

    private fun put(list: List<VideoItem>, token: String?) {
        staged = null
        showingCache = false
        videos = list
        next = token
        generation++
    }

    /** The waiting new feed replaces the kept one (the list is at its top and still). */
    fun applyStaged() {
        val s = staged ?: return
        put(s.videos, s.next)
    }

    fun loadMore() {
        if (loading) return
        // the kept cards ran out while the new feed waited: it goes on below them, without what is already in the list
        staged?.let { s ->
            staged = null
            showingCache = false
            loading = true
            job = scope.launch {
                val current = videos
                val added = withContext(Dispatchers.Default) { val seen = current.mapTo(HashSet()) { it.id }; s.videos.filter { seen.add(it.id) } }
                videos = current + added
                next = s.next
                loading = false
            }
            return
        }
        val token = next ?: return
        loading = true
        error = null
        job = scope.launch {
            val skip = withContext(Dispatchers.IO) { watched() }
            runCatching { loader(token) }
                .onSuccess { page ->
                    val current = videos
                    val added = withContext(Dispatchers.Default) {
                        val seen = current.mapTo(HashSet()) { it.id }
                        val all = page.videos.filter { seen.add(it.id) && Taste.ok(it) && it.id !in skip }
                        // seen at an earlier time: left out, unless that would leave the page empty
                        val pick = if (freshOnRefresh) all.filter { it.id !in shown }.ifEmpty { all } else all
                        if (cacheKey == "home") FeedMix.diversify(pick, before = current, hot = FeedMix.hotChannels()) else pick
                    }
                    // the page goes on below the cards already there: the list keeps its rows (same keys), only the new ones are laid out
                    if (added.isNotEmpty()) videos = videos + added
                    if (freshOnRefresh) markShown(added.map { v -> v.id })
                    next = page.next
                }
                .onFailure { e -> if (e is kotlinx.coroutines.CancellationException) throw e; error = friendly(e) }
            loading = false
        }
    }

    private suspend fun loadFresh(skip: Set<String> = emptySet()): FeedPage = kotlinx.coroutines.coroutineScope {
        // as Flow's home: next to the feed, the videos related to the last ones watched (asked at the same time), so a refresh always brings new ones
        // (on its own, not a child of this load: a slow answer that is given up on would still have been waited for at the end)
        val near = CoroutineScope(Dispatchers.IO).async { runCatching { relatedToWatched() }.getOrDefault(emptyList()) }
        val first = loader(null)
        val fresh = LinkedHashMap<String, VideoItem>()
        var token = first.next
        first.videos.filter { it.id !in shown && it.id !in skip }.forEach { fresh[it.id] = it }
        var pages = 1
        // nothing on the screen yet: a few cards now are better than more of them later (the rest comes as the list goes down)
        val target = if (videos.isEmpty()) 5 else FRESH_TARGET
        while (fresh.size < target && token != null && pages < FRESH_PAGES) {
            val page = loader(token)
            page.videos.filter { it.id !in shown && it.id !in skip }.forEach { fresh.putIfAbsent(it.id, it) }
            token = page.next
            pages++
        }
        // the related ones are an extra: the feed does not wait long for them
        val related = kotlinx.coroutines.withTimeoutOrNull(if (videos.isEmpty()) 500L else 2_500L) { near.await() }.orEmpty()
        near.cancel()
        // the mixing reads the phone's history and the taste: off the main thread
        val mixed = withContext(Dispatchers.Default) {
            val watched = WatchedLog.recentIds(200)
            val extra = related.filter { it.id !in shown && it.id !in fresh && it.id !in watched && it.id !in skip && Taste.ok(it) }
            // one related video after every two of the feed
            val out = ArrayList<VideoItem>(fresh.size + extra.size)
            val ex = extra.iterator()
            fresh.values.forEachIndexed { i, v -> out += v; if (i % 2 == 1 && ex.hasNext()) out += ex.next() }
            ex.forEachRemaining { out += it }
            // spread out: the channel just watched gets one card, no channel more than two, no run of the same subject
            if (cacheKey == "home") FeedMix.diversify(out, hot = FeedMix.hotChannels()) else out
        }
        if (mixed.isEmpty()) first else FeedPage(mixed, token)
    }

    /** The related videos of the three last watched (in parallel; nothing when nothing was watched or the network fails). */
    private suspend fun relatedToWatched(): List<VideoItem> = kotlinx.coroutines.coroutineScope {
        if (cacheKey != "home") return@coroutineScope emptyList()
        // seeds from several different channels (the last ten watched, one per channel), and from each only what is NOT by that same channel:
        // the related list of a video is mostly the same channel, and that filled the home with one channel after one video
        val seeds = WatchedLog.all().take(10).distinctBy { it.channel.lowercase() }.take(4)
        val lists = seeds.map { v -> async { runCatching { YouTube.relatedOnly(v).filter { r -> !r.channel.equals(v.channel, true) }.shuffled().take(6) }.getOrDefault(emptyList()) } }
            .map { it.await() }
        // taken in turns from each seed, so the newest one does not lead the whole list
        val out = ArrayList<VideoItem>(); val seen = HashSet<String>()
        for (i in 0 until (lists.maxOfOrNull { it.size } ?: 0)) lists.forEach { l -> l.getOrNull(i)?.let { if (seen.add(it.id)) out += it } }
        out
    }

    fun reset() {
        job?.cancel()
        shown.clear()
        videos = emptyList(); next = null; staged = null; showingCache = false; loaded = false; loading = false; error = null
    }

    private companion object {
        const val FRESH_TARGET = 16
        const val FRESH_PAGES = 3
    }

    private fun friendly(t: Throwable) = when (t) {
        is NotSignedInException -> "You're signed out."
        else -> t.message?.takeIf { it.startsWith("YouTube") } ?: YouTube.friendlyError(t)
    }
}


@Stable
class LibraryData(scope: CoroutineScope) {

    // the home asks for the new feed as soon as the data is made, not after the first frame is drawn
    val home = FeedState(scope, freshOnRefresh = true, cacheKey = "home") { InnerTube.homeFeed(it) }.also { it.ensureLoaded() }
    val subscriptions = FeedState(scope) { InnerTube.subscriptionsFeed(it) }
    // what is watched here is always kept (on the phone) and shown first; signed in, the account's history follows (YouTube may not record plays from here)
    val history = FeedState(scope) { next ->
        if (!Account.signedIn) FeedPage(WatchedLog.all(), null)
        else {
            val acc = runCatching { InnerTube.history(next) }.getOrNull()
            if (next != null) acc ?: FeedPage(emptyList(), null)
            else { val local = WatchedLog.all(); val ids = local.mapTo(HashSet()) { it.id }; FeedPage(local + acc?.videos.orEmpty().filter { it.id !in ids }, acc?.next) }
        }
    }
    var channels by mutableStateOf<List<ChannelRef>>(emptyList())
        private set
    var playlists by mutableStateOf<List<PlaylistRef>>(emptyList())
        private set
    private val scope = scope

    fun loadChannels() = scope.launch { runCatching { InnerTube.channels() }.onSuccess { channels = it } }
    fun loadPlaylists() = scope.launch { runCatching { InnerTube.playlists() }.onSuccess { playlists = it } }

    fun playlistFeed(id: String) = FeedState(scope) {
        if (id == "MDL") {
            val items = Downloads.musicDownloads.map { it.toVideoItem() }
            FeedPage(items, null)
        } else if (id == "DL") {
            FeedPage(emptyList(), null)
        } else {
            InnerTube.playlist(id, it)
        }
    }

    fun reset() {
        home.reset(); subscriptions.reset(); history.reset()
        channels = emptyList(); playlists = emptyList()
    }
}






@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun rememberScrollToTop(signal: Int): LazyListState {
    // the next cards are built ahead in the quiet part of earlier frames (see FeedAheadPrefetch): a slow scroll no longer jumps as each one comes in
    val state = rememberLazyListState(prefetchStrategy = remember { FeedAheadPrefetch() })
    val initial = remember { signal }
    LaunchedEffect(signal) { if (signal != initial) state.animateScrollToItem(0) }
    return state
}


@Composable
fun FeedList(
    feed: FeedState,
    contentPadding: PaddingValues,
    onOpen: (VideoItem) -> Unit,
    header: LazyListScope.() -> Unit = {},
    scrollToTop: Int = 0,
    pullToRefresh: Boolean = true,

    indicatorTop: Dp = 0.dp,

    videos: List<VideoItem>? = null,

    filterScrollKey: Any? = null,

    channelAvatarSeed: Map<String, String?> = emptyMap(),
    /** Compact rows (a small picture at the left) instead of the big cards: the playlist page. */
    compact: Boolean = false,
    /** Home: the card in the upper part of the screen plays muted over its picture (see HomePreview). */
    preview: Boolean = false,
) {
    // "not interested": the video (or its channel) leaves the list at once
    LaunchedEffect(Taste.rev) { if (Taste.rev > 0) feed.dropHidden() }
    // the filter of what the person gave up runs when the list or the choices change, not on every redraw of the screen
    val listVideos = remember(videos, feed.videos, Taste.rev) { (videos ?: feed.videos).let { l -> if (videos != null) l.filter(Taste::ok) else l } }
    val scope = rememberCoroutineScope()
    LaunchedEffect(listVideos, channelAvatarSeed) {
        ChannelAvatars.resolve(scope, listVideos, channelAvatarSeed)
        // cards that came with only a channel id or handle: their names are looked up (once per channel, kept on the phone)
        val keys = withContext(Dispatchers.IO) { ChannelNames.loadStored(); listVideos.mapNotNullTo(LinkedHashSet()) { it.channelNameKey() } }
        if (keys.isNotEmpty()) ChannelNames.resolve(scope, keys)
    }
    val list = rememberScrollToTop(scrollToTop)
    // the new feed that came while the kept one was on screen goes in once the list rests at its top (never under the finger)
    val hasStaged = feed.staged != null
    LaunchedEffect(hasStaged) {
        if (!hasStaged) return@LaunchedEffect
        snapshotFlow { !list.isScrollInProgress && list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset == 0 }.first { it }
        feed.applyStaged()
    }
    // one click handler for every row (the rows get the same lambda each time, so they skip when nothing of theirs changed)
    val openNow by androidx.compose.runtime.rememberUpdatedState(onOpen)
    val open = remember { { v: VideoItem -> openNow(v) } }

    // a new feed or filter: the list goes to its top (no slide: a layer over the whole list cost every frame of the scroll)
    LaunchedEffect(feed.generation, filterScrollKey) {
        if (list.firstVisibleItemIndex != 0 || list.firstVisibleItemScrollOffset != 0) list.scrollToItem(0)
    }
    val nearEnd by remember {
        derivedStateOf {
            val info = list.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= info.totalItemsCount - 4
        }
    }
    // asked again when a load ends with the end still in view (a short page, or the new feed waiting below the kept one). After a failed page
    // it waits for the end to leave the screen and come back, so a lost network is not asked again and again.
    var retryOpen by remember { mutableStateOf(true) }
    LaunchedEffect(feed.error) { if (feed.error != null) retryOpen = false }
    LaunchedEffect(nearEnd) { if (!nearEnd) retryOpen = true }
    LaunchedEffect(feed.generation) { retryOpen = true }
    LaunchedEffect(nearEnd, listVideos.size, feed.loading, hasStaged, retryOpen) {
        if (nearEnd && retryOpen && listVideos.isNotEmpty() && !feed.loading) feed.loadMore()
    }
    // cards side by side, never one card over a wide screen: a phone lying down 3 across, a tablet 2 upright and 4 lying down
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    val wide = cfg.screenWidthDp > cfg.screenHeightDp
    val cols = if (compact) 1 else if (cfg.smallestScreenWidthDp < 600) (if (wide) 3 else 1) else if (wide) 4 else 2
    // the rows of a grid are made once per list, not on every pass of the list's content
    val gridRows = remember(listVideos, cols) { if (cols > 1) listVideos.chunked(cols) else emptyList() }
    if (preview && !compact && cols == 1) HomePreviewEffects(list, listVideos)
    PullToRefresh(enabled = pullToRefresh, refreshing = feed.refreshing, onRefresh = feed::refresh, topPadding = indicatorTop) {
    LazyColumn(
        state = list,
        contentPadding = contentPadding,
    ) {
        header()
        // one kind of row per list, stable keys, no item animation: the list reuses its rows as it scrolls and nothing is measured twice
        if (compact) items(listVideos, key = { it.id }, contentType = { "row" }) { video ->
            Box(Modifier.padding(horizontal = 16.dp)) { VideoRow(video, onClick = { open(video) }) }
        } else if (cols > 1) items(gridRows, key = { r -> "g_" + r.first().id }, contentType = { "grid" }) { row ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { video -> Box(Modifier.weight(1f)) { FastFeedCard(video, open, false) } }
                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
            }
        } else items(listVideos, key = { it.id }, contentType = { "card" }) { video ->
            FastFeedCard(video, open, preview)
        }
        val error = feed.error
        when {
            error != null && listVideos.isEmpty() -> item(key = "feed_error", contentType = "state") {
                EmptyState(
                    icon = Icons.Rounded.CloudOff,
                    title = "Couldn't load this",
                    body = error,
                    action = { PillButton("Try again", { feed.refresh() }) },
                )
            }
            feed.loading || feed.hasMore -> item(key = "feed_more", contentType = "state") { FeedSpinner() }
        }
    }
    }
}

@Composable
private fun FeedSpinner() {
    Box(Modifier.fillMaxWidth().padding(28.dp), Alignment.Center) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 4.dp, modifier = Modifier.size(32.dp))
    }
}





@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun PullToRefresh(enabled: Boolean, refreshing: Boolean, onRefresh: () -> Unit, topPadding: Dp = 0.dp, content: @Composable () -> Unit) {
    if (!enabled) { content(); return }
    val c = MaterialTheme.colorScheme
    val pull = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        state = pull,
        indicator = {
            androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator(
                state = pull, isRefreshing = refreshing,
                containerColor = c.primaryContainer, color = c.onPrimaryContainer,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = topPadding),
            )
        },
    ) { content() }
}


/** The last feed of a page kept on the phone (a small JSON file): shown at once at the next start while the new one loads. */
internal object FeedCache {
    private fun file(key: String) = java.io.File(YTXTubeApplication.appContext.filesDir, "ytx_feed_$key.json")

    private val early = java.util.concurrent.ConcurrentHashMap<String, java.util.concurrent.FutureTask<List<VideoItem>>>()

    /** Starts reading the feed of the last time while the activity is still being made, so the home has it for its first frame. */
    fun prefetch(key: String) {
        if (early.containsKey(key)) return
        val t = java.util.concurrent.FutureTask { prepared(key) }
        if (early.putIfAbsent(key, t) == null) Thread(t, "ytx-feed-cache").apply { priority = Thread.MAX_PRIORITY }.start()
    }

    /** The kept feed, ready to show: what was given up and (on Home) what was watched since are left out. Call off the main thread. */
    fun read(key: String): List<VideoItem> = early.remove(key)?.let { runCatching { it.get(2, java.util.concurrent.TimeUnit.SECONDS) }.getOrNull() } ?: prepared(key)

    /** Read and filtered on the reading thread (the taste and the phone's history are loaded there too), so the main thread only shows it. */
    private fun prepared(key: String): List<VideoItem> {
        val list = readFile(key)
        if (list.isEmpty()) return list
        ChannelNames.loadStored()
        val skip = if (key == "home") runCatching { HideWatched.ids() }.getOrDefault(emptySet()) else emptySet()
        return list.filter { Taste.ok(it) && it.id !in skip }
    }

    /** The early read when it is already done (no waiting on the main thread), else null. */
    fun ready(key: String): List<VideoItem>? = early[key]?.takeIf { it.isDone }?.let { early.remove(key); runCatching { it.get() }.getOrNull() }

    private fun readFile(key: String): List<VideoItem> = runCatching {
        val a = org.json.JSONArray(file(key).readText())
        (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id"); if (id.isBlank()) return@mapNotNull null
            // a feed kept by an older version may hold a channel id where the name goes: left out, the card finds the name
            VideoItem(id, o.optString("t"), cleanChannelName(o.optString("c")), o.optString("cu").ifBlank { null }, o.optString("th").ifBlank { null }, o.optString("av").ifBlank { null },
                o.optLong("d"), o.optLong("v", -1), o.optString("u").ifBlank { null }, isLive = o.optBoolean("l"))
        }
    }.getOrDefault(emptyList())

    fun write(key: String, list: List<VideoItem>) {
        runCatching {
            val a = org.json.JSONArray()
            list.filter { it.localUri == null }.forEach { v ->
                a.put(org.json.JSONObject().put("id", v.id).put("t", v.title).put("c", v.displayChannel()).put("cu", v.channelUrl ?: "").put("th", v.thumbnail ?: "").put("av", v.avatar ?: "")
                    .put("d", v.durationSec).put("v", v.views).put("u", v.uploaded ?: "").put("l", v.isLive))
            }
            val f = file(key); val tmp = java.io.File(f.path + ".tmp"); tmp.writeText(a.toString()); tmp.renameTo(f)
        }
    }
}
