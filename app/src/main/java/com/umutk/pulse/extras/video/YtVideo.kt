package com.umutk.pulse.extras.video

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.stream.DeliveryMethod

/**
 * YouTube inside the video player: a video found here plays in the player itself (its controls, skins, gestures, mini window), at the quality picked in the
 * player's menu. The address of such a video is "ytv:<id>"; its picture and sound are fetched as two streams and played together.
 */
object YtVideo {
    const val SCHEME = "ytv"
    fun uriOf(id: String): Uri = Uri.parse("$SCHEME:$id")
    fun isYt(u: Uri) = u.scheme == SCHEME
    fun idOf(u: Uri): String = u.schemeSpecificPart

    /** YouTube's extractor is set up by YTX; the video player starts it too (opened on its own, it was never set up and every YouTube request failed). */
    fun init(ctx: android.content.Context) { runCatching { com.umutk.pulse.extras.ytx.YTXTubeApplication.init(ctx) } }

    private fun usable(info: org.schabi.newpipe.extractor.stream.StreamInfo) = info.videoOnlyStreams
        .filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && it.height > 0 }
        .let { all -> all.filter { com.umutk.pulse.extras.ytx.HwDecode.ok(it.codec) }.ifEmpty { all } }

    /** The heights the video comes in (1080, 720 ...), highest first. */
    suspend fun heights(id: String): List<Int> = withContext(Dispatchers.IO) {
        runCatching { usable(com.umutk.pulse.extras.ytx.StreamCache.getOrLoad(id)).map { it.height }.distinct().sortedDescending() }.getOrDefault(emptyList())
    }

    /** The picture at [height] (or the nearest below it; 720 when none is asked) and the sound, played together. */
    suspend fun source(id: String, height: Int?, title: String = ""): MediaSource? = withContext(Dispatchers.IO) {
        runCatching {
            val info = com.umutk.pulse.extras.ytx.StreamCache.getOrLoad(id)
            val vids = usable(info)
            val want = height ?: 720
            val v = vids.filter { it.height <= want }.maxByOrNull { it.height } ?: vids.minByOrNull { it.height }
            val a = com.umutk.pulse.extras.ytx.StreamSelection.selectAudio(info)
            val f = ProgressiveMediaSource.Factory(DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true))
            fun item(uri: String) = MediaItem.Builder().setUri(uri).setMediaId(uriOf(id).toString())
                .setMediaMetadata(androidx.media3.common.MediaMetadata.Builder().setTitle(title).build()).build()
            when {
                v != null && a != null -> MergingMediaSource(true, true, f.createMediaSource(item(v.content)), f.createMediaSource(item(a.content)))
                else -> info.videoStreams.firstOrNull { it.isUrl }?.let { f.createMediaSource(item(it.content)) }
                    ?: info.hlsUrl?.takeIf { it.isNotBlank() }?.let { HlsMediaSource.Factory(DefaultHttpDataSource.Factory()).createMediaSource(item(it)) }
            }
        }.getOrNull()
    }

    /**
     * What the YouTube page shows first: YTX's home feed (the account's own feed when signed in to YTX, else popular topics mixed; YouTube's Trending page is gone,
     * so it alone came back empty). Fetched once when the video player opens, so the page is full the moment it is opened; [more] goes on down the page.
     */
    var trending by mutableStateOf<List<com.umutk.pulse.extras.ytx.VideoItem>>(emptyList())
    var loading by mutableStateOf(false)
        private set
    private var next: String? = null
    suspend fun preload() {
        if (trending.isNotEmpty() || loading) return
        loading = true
        val page = runCatching { com.umutk.pulse.extras.ytx.InnerTube.homeFeed(null) }.getOrNull()
        trending = page?.videos?.distinctBy { it.id }.orEmpty().ifEmpty { runCatching { com.umutk.pulse.extras.ytx.YouTube.search("music").take(30) }.getOrDefault(emptyList()) }
        next = page?.next
        loading = false
    }
    suspend fun more() {
        val n = next ?: return
        if (loading) return
        loading = true
        val page = runCatching { com.umutk.pulse.extras.ytx.InnerTube.homeFeed(n) }.getOrNull()
        if (page != null) { val seen = trending.map { it.id }.toHashSet(); trending = trending + page.videos.filter { seen.add(it.id) }; next = page.next }
        loading = false
    }
}

/** The YouTube page of the video player: a search box, and the videos (trending until something is searched) with their pictures. */
@Composable
internal fun YouTubeTab(sk: VSkin, onPlay: (com.umutk.pulse.extras.ytx.VideoItem) -> Unit) {
    var q by remember { mutableStateOf("") }
    var found by remember { mutableStateOf<List<com.umutk.pulse.extras.ytx.VideoItem>?>(null) }
    var busy by remember { mutableStateOf(false) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) { YtVideo.init(ctx); YtVideo.preload() }
    LaunchedEffect(q) {
        if (q.trim().length < 2) { found = null; return@LaunchedEffect }
        delay(500)
        busy = true
        found = runCatching { com.umutk.pulse.extras.ytx.YouTube.search(q.trim()) }.getOrDefault(emptyList())
        busy = false
    }
    val list = found ?: YtVideo.trending
    Column(Modifier.fillMaxSize()) {
        BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = sk.fg, fontSize = 16.sp), cursorBrush = SolidColor(sk.accent),
            modifier = Modifier.fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(22.dp)).background(sk.fg.copy(alpha = .08f)).padding(horizontal = 16.dp, vertical = 12.dp),
            decorationBox = { inner -> Row(verticalAlignment = Alignment.CenterVertically) { PIcon("search", sk.sub, 20.dp); Spacer(Modifier.width(8.dp)); Box { if (q.isEmpty()) Text(tr("Search YouTube", "YouTube'da ara"), color = sk.sub, fontSize = 16.sp); inner() } } })
        val scope = rememberCoroutineScope()
        if (list.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when {
                busy || (found == null && YtVideo.loading) -> com.umutk.pulse.PLoader()
                found == null -> Box(Modifier.size(56.dp).clip(RoundedCornerShape(28.dp)).background(sk.fg.copy(alpha = .08f)).clickable { scope.launch { YtVideo.preload() } }, contentAlignment = Alignment.Center) { PIcon("refresh", sk.fg, 26.dp) }
                else -> Text(tr("Nothing found", "Bir şey bulunamadı"), color = sk.sub)
            }
        }
        else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(list, key = { _, it -> it.id }) { i, v ->
                // near the end of the home feed: the next page comes
                if (found == null && i >= list.size - 4) LaunchedEffect(list.size) { YtVideo.more() }
                Column(Modifier.fillMaxWidth().clickable { onPlay(v) }) {
                    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp)).background(sk.fg.copy(alpha = .08f))) {
                        coil.compose.AsyncImage(v.thumbnail, v.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        if (v.durationSec > 0) Text(miniTime(v.durationSec), color = androidx.compose.ui.graphics.Color.White, fontSize = 11.sp,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).background(androidx.compose.ui.graphics.Color(0xCC000000), RoundedCornerShape(4.dp)).padding(horizontal = 5.dp, vertical = 1.dp))
                    }
                    Text(v.title, color = sk.fg, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                    Text(v.channel, color = sk.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

private fun miniTime(s: Long): String = if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
