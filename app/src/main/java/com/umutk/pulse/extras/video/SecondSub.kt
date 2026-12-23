package com.umutk.pulse.extras.video

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.text.CueGroup
import androidx.media3.exoplayer.ExoPlayer
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.PButton
import com.umutk.pulse.PIcon
import com.umutk.pulse.PRadio
import com.umutk.pulse.WinAlert
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.abs

/** The second subtitle of a video: a track inside the video ([track], its place in the subtitle list) or a file of its own. */
internal class Second(val track: Int = -1, val file: Uri? = null, val name: String = "", val delayMs: Long = 0L) {
    fun delayed(ms: Long) = Second(track, file, name, ms)
}

/** The second subtitle kept for each video, with its own delay. */
internal object SecondStore {
    private fun sp(c: Context) = c.getSharedPreferences("video_sub_second", Context.MODE_PRIVATE)
    private fun dir(c: Context) = com.umutk.pulse.BigFiles.dir(c, "subs").also { it.mkdirs() }

    fun load(c: Context, key: String): Second? {
        val p = sp(c)
        val delay = p.getLong("d:$key", 0L)
        val track = p.getInt("t:$key", -1)
        if (track >= 0) return Second(track = track, delayMs = delay)
        val f = p.getString("f:$key", null)?.let { File(it) }?.takeIf { it.exists() } ?: return null
        return Second(file = Uri.fromFile(f), name = p.getString("n:$key", f.name).orEmpty(), delayMs = delay)
    }

    /** Copies the file so it is still there the next time; the copy's address. */
    fun keepFile(c: Context, v: VideoItem, src: Uri, name: String): Uri? = runCatching {
        val bytes = (if (src.scheme == "file") File(src.path!!).inputStream() else c.contentResolver.openInputStream(src))!!.use { it.readBytes() }
        val ext = name.substringAfterLast('.', "srt").lowercase().takeIf { it in subExts } ?: "srt"
        val out = File(dir(c), "second_" + (v.subKey.hashCode().toLong() and 0xffffffffL).toString() + "." + ext)
        out.writeBytes(bytes)
        Uri.fromFile(out)
    }.getOrNull()

    fun save(c: Context, key: String, s: Second?) {
        val e = sp(c).edit()
        e.remove("t:$key").remove("f:$key").remove("n:$key").remove("d:$key")
        if (s != null) {
            if (s.track >= 0) e.putInt("t:$key", s.track) else s.file?.path?.let { e.putString("f:$key", it).putString("n:$key", s.name) }
            if (s.delayMs != 0L) e.putLong("d:$key", s.delayMs)
        }
        e.apply()
    }
}

/**
 * Shows the second subtitle at the top of the picture. A file is read into lines here. A track inside the video is read by a quiet helper
 * player that opens the same video with picture and sound switched off and follows the first one (a player shows one text track only).
 */
@Composable
internal fun SecondSubLayer(player: ExoPlayer, sub: Second, prefs: VideoPrefs, slow: Boolean, remote: Boolean, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var line by remember(sub.track, sub.file) { mutableStateOf("") }
    if (sub.track < 0) {
        val cues = remember(sub.file) {
            runCatching {
                val f = File(sub.file!!.path!!)
                parseCues(decodeSubBytes(f.readBytes(), prefs.subEnc), sub.name.ifBlank { f.name })
            }.getOrDefault(emptyList())
        }
        LaunchedEffect(cues, sub.delayMs) {
            while (true) { line = cueAt(cues, player.currentPosition - sub.delayMs); delay(if (slow) 250L else 100L) }
        }
    } else {
        val item = player.currentMediaItem
        val helper = remember(item?.mediaId, sub.track) {
            if (item == null) null else runCatching {
                ExoPlayer.Builder(ctx).net(ctx, prefs, remote).build().apply {
                    trackSelectionParameters = trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true).setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true).build()
                    setMediaItem(item, player.currentPosition)
                    prepare()
                }
            }.getOrNull()
        }
        DisposableEffect(helper) {
            val l = object : Player.Listener {
                override fun onTracksChanged(tracks: Tracks) {
                    val h = helper ?: return
                    val all = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }.flatMap { g -> (0 until g.length).filter { g.isTrackSupported(it) }.map { g to it } }
                    val (g, i) = all.getOrNull(sub.track) ?: return
                    if (g.isTrackSelected(i)) return
                    h.trackSelectionParameters = h.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .clearOverridesOfType(C.TRACK_TYPE_TEXT).addOverride(TrackSelectionOverride(g.mediaTrackGroup, i)).build()
                }
                override fun onCues(cueGroup: CueGroup) { line = cueGroup.cues.mapNotNull { it.text?.toString() }.joinToString("\n") }
            }
            helper?.addListener(l)
            onDispose { helper?.removeListener(l); helper?.release() }
        }
        LaunchedEffect(helper, sub.delayMs) {
            val h = helper ?: return@LaunchedEffect
            while (true) {
                val target = (player.currentPosition - sub.delayMs).coerceAtLeast(0L)
                h.playbackParameters = player.playbackParameters
                h.playWhenReady = player.isPlaying
                // a small drift is left alone: every seek makes the helper read again
                if (abs(h.currentPosition - target) > if (player.isPlaying) 600 else 150) h.seekTo(target)
                delay(if (slow) 600L else 250L)
            }
        }
    }
    if (line.isEmpty()) return
    val color = Color(subColors[prefs.subColor.coerceIn(subColors.indices)])
    val family = listOf(FontFamily.SansSerif, FontFamily.Serif, FontFamily.Monospace, FontFamily.Cursive, FontFamily.Cursive)[prefs.subFont.coerceIn(0, 4)]
    val shadow = if (prefs.subEdge) Shadow(Color.Black, if (prefs.subEdgeKind == 2) Offset(3f, 3f) else Offset.Zero, 6f) else null
    val size = (subTextSp(prefs) * .6f).coerceIn(14f, 34f)
    Box(modifier.fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.TopCenter) {
        Text(
            line, Modifier.background(if (prefs.subBg) Color.Black.copy(alpha = prefs.subBgAlpha / 100f) else Color.Transparent).padding(horizontal = 6.dp),
            textAlign = TextAlign.Center,
            style = TextStyle(color = color, fontSize = size.sp, lineHeight = (size * 1.25f).sp, fontFamily = family, fontWeight = if (prefs.subBold) FontWeight.Bold else FontWeight.Normal, shadow = shadow),
        )
    }
}

/** Picks the second subtitle: off, a track of the video, a file, a search online; and its delay. */
@Composable
internal fun SecondSubDialog(
    tracks: List<String>, current: Second?, onPick: (Second?) -> Unit, onFile: () -> Unit, onSearch: () -> Unit, onDismiss: () -> Unit,
) {
    val w = LocalWindowLook.current
    @Composable fun row(n: String, on: Boolean, click: () -> Unit) {
        Row(Modifier.fillMaxWidth().clickable(onClick = click).padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            PRadio(on, click); Spacer(Modifier.width(8.dp)); Text(n, color = w.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    WinAlert(
        onDismissRequest = onDismiss, containerColor = Color.Black,
        title = { Text(tr("Second subtitle", "İkinci altyazı"), color = w.text) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                row(tr("Off", "Kapalı"), current == null) { onPick(null) }
                tracks.forEachIndexed { i, n -> row(n, current?.track == i) { onPick(Second(track = i, delayMs = current?.delayMs ?: 0L)) } }
                if (current != null && current.track < 0) row(current.name, true) { }
                Row(Modifier.fillMaxWidth().clickable(onClick = onFile).padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("folder", w.text, 20.dp); Spacer(Modifier.width(10.dp)); Text(tr("File", "Dosya"), color = w.text, fontSize = 14.sp)
                }
                Row(Modifier.fillMaxWidth().clickable(onClick = onSearch).padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("search", w.text, 20.dp); Spacer(Modifier.width(10.dp)); Text(tr("Search", "Ara"), color = w.text, fontSize = 14.sp)
                }
                if (current != null) Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Delay", "Gecikme"), Modifier.weight(1f), color = w.text, fontSize = 14.sp)
                    PButton("-", compact = true) { onPick(current.delayed(current.delayMs - 100)) }
                    Text("%+.1f s".format(current.delayMs / 1000f), Modifier.width(72.dp), color = w.text, fontSize = 14.sp, textAlign = TextAlign.Center)
                    PButton("+", compact = true) { onPick(current.delayed(current.delayMs + 100)) }
                }
            }
        },
        confirmButton = { PButton(tr("OK", "Tamam"), compact = true, onClick = onDismiss) },
    )
}
