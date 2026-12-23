package com.umutk.pulse.extras.video

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo

/**
 * What an address points at, made playable: a video file or stream as it is; a YouTube page plays through [YtVideo] (the quality menu works);
 * a page of another site the extractor knows (PeerTube, SoundCloud, Bandcamp, media.ccc.de) gives its video (or sound) stream.
 */
internal object LinkResolve {
    data class Found(val uri: Uri, val title: String)

    private fun yt(u: Uri): String? {
        val h = u.host?.lowercase().orEmpty()
        return when {
            h.endsWith("youtu.be") -> u.lastPathSegment
            h.contains("youtube.com") -> u.getQueryParameter("v") ?: u.pathSegments.let { p -> if (p.size >= 2 && p[0] in setOf("shorts", "live", "embed")) p[1] else null }
            else -> null
        }?.takeIf { it.isNotBlank() }
    }

    fun isMedia(u: Uri): Boolean {
        val p = u.path?.lowercase().orEmpty()
        return u.scheme?.lowercase() in setOf("rtsp", "rtmp", "udp") || listOf(".mp4", ".mkv", ".webm", ".m3u8", ".mpd", ".mov", ".avi", ".ts", ".mp3", ".m4a", ".flv", ".3gp").any { p.endsWith(it) }
    }

    suspend fun resolve(u: Uri): Found? = withContext(Dispatchers.IO) {
        yt(u)?.let { id -> return@withContext Found(YtVideo.uriOf(id), runCatching { com.umutk.pulse.extras.ytx.StreamCache.getOrLoad(id).name }.getOrDefault("YouTube")) }
        if (isMedia(u)) return@withContext Found(u, u.lastPathSegment ?: u.toString())
        runCatching {
            val service = NewPipe.getServiceByUrl(u.toString())
            val info = StreamInfo.getInfo(service, u.toString())
            val v = (info.videoStreams.filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }.maxByOrNull { it.height }?.content)
                ?: info.hlsUrl?.takeIf { it.isNotBlank() }
                ?: info.audioStreams.firstOrNull { it.isUrl }?.content
            v?.let { Found(Uri.parse(it), info.name) }
        }.getOrNull() ?: Found(u, u.lastPathSegment ?: u.toString())   // left to the player: some addresses are streams without a file name
    }
}

/** The Link page of the video player: an address (pasted, or one of the last ones), played in the player; pages of video sites are opened to their stream. */
@Composable
internal fun LinkTab(sk: VSkin, prefs: VideoPrefs, onList: (List<VideoItem>, Int) -> Unit, onPlay: (Uri, String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var recent by remember { mutableStateOf(prefs.urls()) }
    fun go(s: String) {
        val t = s.trim().let { if (!it.contains("://") && it.contains('.')) "https://$it" else it }
        if (!(t.startsWith("http", true) || t.startsWith("rtsp", true) || t.startsWith("rtmp", true))) { failed = true; return }
        busy = true; failed = false
        YtVideo.init(ctx)
        scope.launch {
            val f = LinkResolve.resolve(Uri.parse(t))
            busy = false
            if (f == null) { failed = true; return@launch }
            prefs.addUrl(t); recent = prefs.urls()
            // a playlist file: its entries in order
            if (f.uri.path?.lowercase()?.let { it.endsWith(".m3u") || it.endsWith(".pls") } == true) {
                val l = withContext(Dispatchers.IO) { readPlaylist(ctx, f.uri) }
                l.firstOrNull()?.let { onPlay(it, it.lastPathSegment ?: f.title) }
            } else onPlay(f.uri, f.title)
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(text, { text = it; failed = false }, singleLine = true, textStyle = TextStyle(color = sk.fg, fontSize = 16.sp), cursorBrush = SolidColor(sk.accent),
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(sk.fg.copy(alpha = .08f)).padding(horizontal = 16.dp, vertical = 12.dp),
                decorationBox = { inner -> Row(verticalAlignment = Alignment.CenterVertically) { PIcon("globe", sk.sub, 20.dp); Spacer(Modifier.width(8.dp)); Box(Modifier.weight(1f)) { if (text.isEmpty()) Text("https://", color = sk.sub, fontSize = 16.sp); inner() } } })
            Spacer(Modifier.width(8.dp))
            // paste: the address on the clipboard
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).background(sk.fg.copy(alpha = .08f)).clickable {
                val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                cm.primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString()?.trim()?.let { text = it }
            }, contentAlignment = Alignment.Center) { PIcon("copy", sk.fg, 20.dp) }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).background(sk.accent).clickable(enabled = !busy && text.isNotBlank()) { go(text) }, contentAlignment = Alignment.Center) {
                if (busy) com.umutk.pulse.PLoader() else PIcon("play", androidx.compose.ui.graphics.Color.White, 22.dp)
            }
        }
        if (failed) Text(tr("This address cannot be played", "Bu adres oynatılamıyor"), color = sk.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp, start = 6.dp))
        // the sites whose pages open here, as a reminder of what works
        Text("YouTube · PeerTube · SoundCloud · Bandcamp · media.ccc.de · mp4 · m3u8 · rtsp", color = sk.sub, fontSize = 11.sp, modifier = Modifier.padding(top = 10.dp, start = 6.dp))
        if (prefs.netServers) NetServers(sk, onList)
        if (recent.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 4.dp, start = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("history", sk.sub, 18.dp); Spacer(Modifier.width(8.dp))
                Text(tr("Recent", "Son kullanılanlar"), color = sk.sub, fontSize = 13.sp)
            }
            LazyColumn(Modifier.fillMaxSize()) {
                items(recent, key = { it }) { u ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { text = u; go(u) }.padding(horizontal = 6.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon("play", sk.accent, 18.dp); Spacer(Modifier.width(10.dp))
                        Text(u, color = sk.fg, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
