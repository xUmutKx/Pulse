package com.umutk.pulse.extras.music

import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import android.content.ContentValues
import android.content.Context
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.umutk.pulse.PButton
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.tr
import org.json.JSONObject

/**
 * Basic tag editing: title, artist and album. The new values are kept in the app (shown everywhere in the players)
 * and also offered to the media database. Audio files themselves are never rewritten.
 */
/** Counts the edits of songs (tags, cover): what is drawn from a song is read again when it goes up. */
object MusicEdits { val rev = androidx.compose.runtime.mutableIntStateOf(0) }

object MusicTags {
    private fun sp(c: Context) = c.getSharedPreferences("music_tags", Context.MODE_PRIVATE)

    /** Stores the edit of one track; [genre] and [year] stay as they were when not given. */
    fun set(c: Context, path: String, title: String, artist: String, album: String, genre: String? = null, year: Int? = null) {
        val all = runCatching { JSONObject(sp(c).getString("t", "{}")!!) }.getOrDefault(JSONObject())
        val o = all.optJSONObject(path) ?: JSONObject()
        o.put("ti", title).put("ar", artist).put("al", album)
        genre?.let { o.put("ge", it) }; year?.let { o.put("yr", it) }
        all.put(path, o)
        sp(c).edit().putString("t", all.toString()).apply()
        // the song's own file takes the tags too (MP3: its ID3 tag is rewritten through a copy), and the phone's music list reads the file again
        val app = c.applicationContext
        Thread {
            runCatching {
                val fr = LinkedHashMap<String, ByteArray?>()
                if (title.isNotBlank()) fr["TIT2"] = Id3Frames.textBody(title)
                if (artist.isNotBlank()) fr["TPE1"] = Id3Frames.textBody(artist)
                if (album.isNotBlank()) fr["TALB"] = Id3Frames.textBody(album)
                if (!genre.isNullOrBlank()) fr["TCON"] = Id3Frames.textBody(genre)
                if (year != null && year > 0) fr["TYER"] = Id3Frames.textBody(year.toString())
                if (fr.isNotEmpty() && Id3Frames.putFrames(path, fr)) android.media.MediaScannerConnection.scanFile(app, arrayOf(path), null, null)
            }
        }.start()
        // best effort: the media database may refuse files owned by other apps
        runCatching {
            c.contentResolver.update(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                ContentValues().apply { put(MediaStore.Audio.Media.TITLE, title); put(MediaStore.Audio.Media.ARTIST, artist); put(MediaStore.Audio.Media.ALBUM, album) },
                "${MediaStore.Audio.Media.DATA}=?", arrayOf(path),
            )
        }
    }

    /** Only the title of [path], written now (call off the main thread): the app's copy, the file's tag (MP3) and the phone's music list. */
    fun setTitle(c: Context, path: String, title: String) {
        synchronized(this) {
            val all = runCatching { JSONObject(sp(c).getString("t", "{}")!!) }.getOrDefault(JSONObject())
            all.put(path, (all.optJSONObject(path) ?: JSONObject()).put("ti", title))
            sp(c).edit().putString("t", all.toString()).apply()
        }
        if (Id3Frames.putFrames(path, mapOf("TIT2" to Id3Frames.textBody(title)))) android.media.MediaScannerConnection.scanFile(c.applicationContext, arrayOf(path), null, null)
        TagTidy.mediaTitle(c, path, title)
    }

    /** Adds tags found online: only the fields given are written, the others (and the user's own edits) stay. */
    @Synchronized
    fun merge(c: Context, path: String, artist: String? = null, album: String? = null, genre: String? = null, year: Int? = null) {
        val all = runCatching { JSONObject(sp(c).getString("t", "{}")!!) }.getOrDefault(JSONObject())
        val o = all.optJSONObject(path) ?: JSONObject()
        artist?.let { o.put("ar", it) }; album?.let { o.put("al", it) }; genre?.let { o.put("ge", it) }; year?.takeIf { it > 0 }?.let { o.put("yr", it) }
        all.put(path, o)
        sp(c).edit().putString("t", all.toString()).apply()
    }

    fun apply(c: Context, list: List<Track>): List<Track> {
        val all = runCatching { JSONObject(sp(c).getString("t", "{}")!!) }.getOrDefault(JSONObject())
        if (all.length() == 0) return list
        return list.map { t ->
            val o = all.optJSONObject(t.path) ?: return@map t
            t.copy(title = o.optString("ti").ifBlank { t.title }, artist = o.optString("ar").ifBlank { t.artist }, album = o.optString("al").ifBlank { t.album },
                genre = o.optString("ge").ifBlank { t.genre }, year = o.optInt("yr").takeIf { it > 0 } ?: t.year)
        }
    }
}

@Composable
fun TagEditDialog(track: Track, onDone: (Track) -> Unit, onClose: () -> Unit, panel: androidx.compose.ui.graphics.Color? = null, ink: androidx.compose.ui.graphics.Color? = null, accent: androidx.compose.ui.graphics.Color? = null) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var ti by remember { mutableStateOf(track.title.orEmpty()) }
    var ar by remember { mutableStateOf(track.artist.orEmpty()) }
    var al by remember { mutableStateOf(track.album.orEmpty()) }
    var ge by remember { mutableStateOf(track.genre.orEmpty()) }
    var yr by remember { mutableStateOf(track.year.takeIf { it > 0 }?.toString().orEmpty()) }
    var busy by remember { mutableStateOf(false) }
    fun save() {
        MusicTags.set(ctx, track.path, ti, ar, al, ge, yr.toIntOrNull() ?: 0)
        val now = track.copy(title = ti.ifBlank { null }, artist = ar.ifBlank { null }, album = al.ifBlank { null }, genre = ge.ifBlank { null }, year = yr.toIntOrNull() ?: 0)
        MusicLibrary.reapplyTags(ctx)
        runCatching { MusicPlayerEngine.get(ctx).retag(now) }
        MusicEdits.rev.intValue++
        onDone(now); onClose()
    }
    fun find() {
        if (busy) return
        busy = true
        scope.launch {
            val f = withContext(Dispatchers.IO) { OnlineTags.lookup(track.copy(title = ti.ifBlank { null }, artist = ar.ifBlank { null })) }
            busy = false
            if (f == null) Toast.makeText(ctx, tr("Nothing found", "Bulunamadı"), Toast.LENGTH_SHORT).show()
            else { f.artist?.let { ar = it }; f.album?.let { al = it }; f.genre?.let { ge = it }; if (f.year > 0) yr = f.year.toString() }
        }
    }
    // inside a player (Poweramp and its looks): the same see-through panel as its Audio info, the player showing through, not an opaque window
    if (panel != null) {
        val fg = ink ?: androidx.compose.ui.graphics.Color.White
        val ac = accent ?: fg
        androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
            Column(Modifier.fillMaxWidth(.92f).clip(androidx.compose.foundation.shape.RoundedCornerShape(22.dp)).background(panel).padding(16.dp)) {
                Text(tr("Tags", "Etiketler"), color = fg, fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                @Composable fun field(label: String, v: String, digits: Boolean = false, on: (String) -> Unit) {
                    Text(label, color = fg.copy(alpha = .6f), fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
                    androidx.compose.foundation.text.BasicTextField(v, { on(if (digits) it.filter { c -> c.isDigit() }.take(4) else it) }, singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = fg, fontSize = 15.sp), cursorBrush = androidx.compose.ui.graphics.SolidColor(ac),
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).background(fg.copy(alpha = .08f)).padding(horizontal = 12.dp, vertical = 10.dp))
                }
                field(tr("Title", "Başlık"), ti) { ti = it }
                field(tr("Artist", "Sanatçı"), ar) { ar = it }
                field(tr("Album", "Albüm"), al) { al = it }
                field(tr("Genre", "Tür"), ge) { ge = it }
                field(tr("Year", "Yıl"), yr, true) { yr = it }
                androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(if (busy) "…" else tr("Find online", "İnternetten bul"), color = ac, fontSize = 14.sp, modifier = Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp)).clickable { find() }.padding(horizontal = 12.dp, vertical = 8.dp))
                    androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                    Text(tr("Cancel", "Vazgeç"), color = fg.copy(alpha = .7f), fontSize = 14.sp, modifier = Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp)).clickable { onClose() }.padding(horizontal = 12.dp, vertical = 8.dp))
                    Text(tr("OK", "Tamam"), color = if (ac.luminance() > .5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        modifier = Modifier.padding(start = 6.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp)).background(ac).clickable { save() }.padding(horizontal = 18.dp, vertical = 8.dp))
                }
            }
        }
        return
    }
    WinAlert(
        onDismissRequest = onClose,
        title = { Text(tr("Tags", "Etiketler"), color = T.text) },
        text = {
            Column {
                OutlinedTextField(ti, { ti = it }, singleLine = true, label = { Text(tr("Title", "Başlık")) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(ar, { ar = it }, singleLine = true, label = { Text(tr("Artist", "Sanatçı")) }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                OutlinedTextField(al, { al = it }, singleLine = true, label = { Text(tr("Album", "Albüm")) }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                OutlinedTextField(ge, { ge = it }, singleLine = true, label = { Text(tr("Genre", "Tür")) }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                OutlinedTextField(yr, { yr = it.filter { c -> c.isDigit() }.take(4) }, singleLine = true, label = { Text(tr("Year", "Yıl")) }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                // looks the song up online (iTunes catalogue, no account) and fills what it finds into the fields; nothing is saved until OK
                PButton(if (busy) "…" else tr("Find online", "İnternetten bul"), Modifier.padding(top = 8.dp)) {
                    if (busy) return@PButton
                    busy = true
                    scope.launch {
                        val f = withContext(Dispatchers.IO) { OnlineTags.lookup(track.copy(title = ti.ifBlank { null }, artist = ar.ifBlank { null })) }
                        busy = false
                        if (f == null) Toast.makeText(ctx, tr("Nothing found", "Bulunamadı"), Toast.LENGTH_SHORT).show()
                        else {
                            f.artist?.let { ar = it }; f.album?.let { al = it }; f.genre?.let { ge = it }; if (f.year > 0) yr = f.year.toString()
                        }
                    }
                }
            }
        },
        confirmButton = {
            PButton("OK") {
                MusicTags.set(ctx, track.path, ti, ar, al, ge, yr.toIntOrNull() ?: 0)
                val now = track.copy(title = ti.ifBlank { null }, artist = ar.ifBlank { null }, album = al.ifBlank { null }, genre = ge.ifBlank { null }, year = yr.toIntOrNull() ?: 0)
                // every list and the playing song show the new tags at once
                MusicLibrary.reapplyTags(ctx)
                runCatching { MusicPlayerEngine.get(ctx).retag(now) }
                MusicEdits.rev.intValue++
                onDone(now)
                onClose()
            }
        },
    )
}
