package com.umutk.pulse.extras.music.poweramp

import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ArrowForward
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Subject
import androidx.compose.material3.AlertDialog
import com.umutk.pulse.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.umutk.pulse.extras.music.MusicLibrary
import com.umutk.pulse.extras.music.MusicPlayerEngine
import com.umutk.pulse.extras.music.Playlists
import com.umutk.pulse.extras.music.Track
import com.umutk.pulse.tr
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val SheetBg = Color(0xFF222222)
private val SheetLine = Color.White.copy(alpha = .12f)
private val SheetSub = Color(0xFF9E9E9E)

/**
 * The song menu: a dark sheet over a blurred copy of the track's cover. Header (cover, title, artist or album, duration and
 * format), then Delete, Add to Playlist, Album Art, Info/Tags | Lyrics, Artist | Album, Folder | Genre. Every row acts on the
 * current track; the value rows list the library tracks that share that value and play from there.
 */
@Composable
internal fun TrackSheet(
    track: Track, art: ImageBitmap?, onDismiss: () -> Unit, onLyrics: (() -> Unit)?, onFindArt: (() -> Unit)?, onInfo: () -> Unit, onEditTags: (() -> Unit)? = null,
    /** Opened from a list or the search, not the player: Play next and Add to queue take the tiles of Canvas and Similar. */
    fromList: Boolean = false,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val library by MusicLibrary.tracks.collectAsState()
    // "delete", "playlist", or a value list: "artist", "album", "genre", "folder"
    var pane by remember { mutableStateOf<String?>(null) }
    val edit = com.umutk.pulse.extras.ui.rememberMenuEdit("music")
    val format = track.path.substringAfterLast('.', "").uppercase().takeIf { !track.path.contains("://") && it.length <= 5 }.orEmpty()
    // length, kind and year: the queue's copy of a song has none of them
    val song = com.umutk.pulse.extras.music.SongFacts.remembered(track)
    val duration = song.durationSec.takeIf { it >= 0 }?.let { formatMs(it * 1000) }.orEmpty()
    val close = onDismiss
    // the sub windows (delete, lyrics, playlist, canvas, value lists): blurred and see-through like the menu itself
    val paneBg = remember(art) { com.umutk.pulse.extras.music.blurPanel(art) }

    // the delete the system must confirm (the file is not the app's own): Android 11+ asks once
    val deleteAsk = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == android.app.Activity.RESULT_OK) { Toast.makeText(ctx, tr("Deleted", "Silindi"), Toast.LENGTH_SHORT).show(); scope.launch { MusicLibrary.refresh(ctx) } }
        close()
    }
    Dialog(onDismissRequest = onDismiss) {
        // a darker screen behind the menu
        val dv = androidx.compose.ui.platform.LocalView.current
        // a canvas plays behind: the page is blurred (Android 12+) instead of darkened, and the menu takes the canvas's colour
        val canvasLive = com.umutk.pulse.extras.music.VideoView.live
        // Blended (the default): the menu is the cover's colour over a blurred page, like the player, not a black sheet
        val blend = remember { PowerampPrefs.blended(ctx) }
        val tint = remember(art) { art?.let { a -> runCatching { val b = android.graphics.Bitmap.createScaledBitmap(a.asAndroidBitmap(), 1, 1, true); Color(b.getPixel(0, 0)) }.getOrNull() } }
        androidx.compose.runtime.SideEffect {
            (dv.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.let { w ->
                if ((canvasLive || blend) && android.os.Build.VERSION.SDK_INT >= 31) {
                    w.addFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    w.attributes = w.attributes.apply { blurBehindRadius = 70 }
                    w.setDimAmount(.35f)
                } else w.setDimAmount(if (canvasLive) .6f else .88f)
            }
        }
        val bg = if (canvasLive && tint != null) androidx.compose.ui.graphics.lerp(SheetBg, tint, .12f).copy(alpha = .96f) else if (blend) paneBg else SheetBg
        Box(Modifier.fillMaxWidth(.94f).clip(RoundedCornerShape(28.dp)).background(bg)) {
            if (art != null && !canvasLive && !blend) {
                com.umutk.pulse.features.SoftArt(art, 40.dp, Modifier.matchParentSize().alpha(.45f))
                Box(Modifier.matchParentSize().background(SheetBg.copy(alpha = .82f)))
            }
            Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF333333)), contentAlignment = Alignment.Center) {
                        if (art != null) Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        else Icon(Icons.Rounded.MusicNote, null, tint = SheetSub, modifier = Modifier.size(32.dp))
                    }
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(track.displayName(), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOfNotNull(song.artistTag(), song.album?.takeIf { it.isNotBlank() }).joinToString(" · ").ifEmpty { track.folderName() },
                            color = SheetSub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        val year = song.year.takeIf { it > 0 }?.toString().orEmpty()
                        Text(listOf(year, song.genre?.takeIf { !com.umutk.pulse.extras.music.isVagueGenre(it) }.orEmpty(), duration, format).filter { it.isNotEmpty() }.joinToString(" · "), color = SheetSub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Line()
                val engine = com.umutk.pulse.extras.music.MusicPlayerEngine.get(ctx)
                val current = engine.player.currentMediaItem?.mediaId == track.path
                val online = com.umutk.pulse.extras.music.OnlineArt.isOnline(track.path)
                val local = track.path.startsWith("/") || track.path.startsWith("content:") || com.umutk.pulse.extras.music.OfflineCache.uriFor(com.umutk.pulse.extras.music.Chapters.real(track.path)) != null
                // the sheet goes first: the pages of the song menu are drawn by the same host
                fun page(p: String) { close(); com.umutk.pulse.extras.music.SongMenus.open(track, p) }
                // from a list or the search the queue actions are the big tiles in front, where Canvas and Similar stand in the player
                val queueTiles = fromList && !current
                val rows = buildList<Tile> {
                    // the song already playing cannot be "next"
                    if (!current && !queueTiles) {
                        add(Tile(Icons.Rounded.ArrowForward, tr("Play next", "Sıradaki olarak çal"), "next", fluent = "forward") { close(); engine.playNext(track) })
                        add(Tile(Icons.Rounded.QueueMusic, tr("Add to queue", "Sıraya ekle"), "queue") { close(); engine.addToQueue(track) })
                    }
                    add(Tile(Icons.Rounded.Add, tr("Add to Playlist", "Çalma listesine ekle"), "playlist") { pane = "playlist" })
                    add(Tile(Icons.Rounded.Repeat, tr("Repeat a part", "Bir bölümü tekrarla"), "ab") { com.umutk.pulse.extras.music.playThis(engine, track); page("ab") })
                    add(Tile(Icons.Rounded.Bookmark, tr("Bookmarks", "Yer imleri"), "marks") { page("marks") })
                    if (!com.umutk.pulse.extras.music.Chapters.isChapter(track.path)) add(Tile(Icons.Rounded.ContentCut, tr("Split into songs", "Şarkılara ayır"), "split") { page("split") })
                    if (local) add(Tile(Icons.Rounded.Notifications, tr("Set as ringtone", "Zil sesi yap"), "ring") { page("ring") })
                    add(Tile(Icons.Rounded.Cast, tr("Play on TV or speaker", "TV veya hoparlörde çal"), "cast") { if (!current) com.umutk.pulse.extras.music.playThis(engine, track); page("cast") })
                    add(Tile(Icons.Rounded.Delete, tr("Delete", "Sil"), "delete") { pane = "delete" })
                    // the song into Studio's SoundCraft (local files only)
                    if (com.umutk.pulse.BuildConfig.APP_CORE && !online) add(Tile(Icons.Rounded.GraphicEq, tr("Edit in Studio", "Studio'da düzenle"), "studio") {
                        close(); com.umutk.pulse.extras.studio.studioLaunch(ctx, android.net.Uri.fromFile(java.io.File(track.path)))
                    })
                    // Save an online song through YTXTube's audio downloader so it is tagged and scanned into Music.
                    if (online) add(Tile(Icons.Rounded.Download, tr("Download", "İndir"), "download") { close(); downloadOnlineTrack(ctx, track) })
                    if (onFindArt != null) add(Tile(Icons.Rounded.Image, tr("Album Art", "Albüm kapağı"), "art") { close(); onFindArt() })
                }
                // the rest as one even grid of tiles: icon over a short name
                val tiles = buildList<Tile> {
                    if (queueTiles) {
                        add(Tile(Icons.Rounded.ArrowForward, tr("Play next", "Sonra oynat"), "nextTile") {
                            close(); engine.playNext(track); Toast.makeText(ctx, tr("Plays next", "Sıradaki olarak çalacak"), Toast.LENGTH_SHORT).show()
                        })
                        add(Tile(Icons.Rounded.QueueMusic, tr("Add to queue", "Sıraya ekle"), "queueTile") {
                            close(); engine.addToQueue(track); Toast.makeText(ctx, tr("Added to queue", "Sıraya eklendi"), Toast.LENGTH_SHORT).show()
                        })
                    }
                    add(Tile(Icons.Rounded.Info, tr("Info", "Bilgi"), "info") { close(); onInfo() })
                    if (!queueTiles) add(Tile(Icons.Rounded.Movie, "Canvas", "canvas") { pane = "canvas" })
                    if (online) {
                        add(Tile(Icons.Rounded.Image, tr("Cover", "Kapak"), "cover") { com.umutk.pulse.extras.music.VideoView.off = !com.umutk.pulse.extras.music.VideoView.off; close() })
                    }
                    // songs of the same kind after this one (YouTube Music's radio of it), and the song sent on
                    if (!queueTiles) add(Tile(Icons.Rounded.Shuffle, tr("Similar", "Benzerleri"), "similar") {
                        val app = ctx.applicationContext
                        close(); com.umutk.pulse.extras.music.OnlineMusic.startSimilar(ctx, track.path, track.title ?: track.path.substringAfterLast('/').substringBeforeLast('.'), track.artist.orEmpty()) { ok ->
                            Toast.makeText(app, if (ok) tr("Similar songs come next", "Sıradakiler benzer şarkılar") else tr("No similar song found", "Benzer şarkı bulunamadı"), Toast.LENGTH_SHORT).show()
                        }
                    })
                    add(Tile(Icons.Rounded.Share, tr("Share", "Paylaş"), "share") {
                        close()
                        val id = com.umutk.pulse.extras.music.OnlineMusic.ofUrl(track.path)?.second
                        val send = if (id != null) android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, "${track.title.orEmpty()} – ${track.artist.orEmpty()}\nhttps://music.youtube.com/watch?v=$id")
                            else runCatching { android.content.Intent(android.content.Intent.ACTION_SEND).setType("audio/*").putExtra(android.content.Intent.EXTRA_STREAM, androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", java.io.File(track.path))).addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }.getOrNull()
                        send?.let { runCatching { ctx.startActivity(android.content.Intent.createChooser(it, null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                    })
                    add(Tile(Icons.Rounded.Mic, tr("Artist", "Sanatçı"), "artist") { val v = groupKey(track, 1); if (v.isNullOrBlank()) pane = "artist" else { close(); com.umutk.pulse.extras.music.MusicNav.artist = v } })
                    add(Tile(Icons.Rounded.Album, tr("Album", "Albüm"), "album") { val v = groupKey(com.umutk.pulse.extras.music.AlbumIndex.full(track), 0); if (v.isNullOrBlank()) pane = "album" else { close(); com.umutk.pulse.extras.music.MusicNav.album = v } })
                    if (!online) add(Tile(Icons.Rounded.Folder, tr("Folder", "Klasör"), "folder") { pane = "folder" })
                    add(Tile(Icons.Rounded.LibraryMusic, tr("Genre", "Tür"), "genre") { val v = groupKey(track, 2); if (v.isNullOrBlank()) pane = "genre" else { close(); com.umutk.pulse.extras.music.MusicNav.genre = v } })
                }
                val awayRows = edit.putAway(rows) { it.key }
                val awayTiles = edit.putAway(tiles) { it.key }
                edit.shown(rows) { it.key }.forEach { SheetRow(it, edit) }
                Line()
                Spacer(Modifier.height(10.dp))
                TileGrid(edit.shown(tiles) { it.key }, edit)
                com.umutk.pulse.extras.ui.MenuEditBar(edit, awayRows.size + awayTiles.size, Color.White)
                if (edit.editing || edit.showHidden) {
                    awayRows.forEach { SheetRow(it, edit) }
                    TileGrid(awayTiles, edit)
                }
            }
        }
    }

    when (pane) {
        "canvas" -> CanvasPane(paneBg, track.path, track, onDismiss = { pane = null }, onDone = { pane = null; close() })
        "forgetLyrics" -> com.umutk.pulse.extras.music.BlurAlert(paneBg,
            onDismissRequest = { pane = null },
            title = { Text(tr("Delete these lyrics?", "Bu sözler silinsin mi?")) },
            text = { Text(tr("The downloaded and saved lyrics of this song (and the .lrc / .txt next to the file) are removed. They are not looked up again for a few days.", "Bu şarkının indirilen ve kaydedilen sözleri (ve dosyanın yanındaki .lrc / .txt) silinir. Birkaç gün yeniden aranmaz.")) },
            confirmButton = {
                TextButton(onClick = {
                    pane = null; close()
                    scope.launch {
                        withContext(Dispatchers.IO) { com.umutk.pulse.extras.lyrics.Lyrics.forget(ctx, track.path, track.title ?: track.path.substringAfterLast('/').substringBeforeLast('.'), track.artist.orEmpty()) }
                        Toast.makeText(ctx, tr("Lyrics deleted", "Sözler silindi"), Toast.LENGTH_SHORT).show()
                    }
                }) { Text(tr("Delete", "Sil")) }
            },
            dismissButton = { TextButton(onClick = { pane = null }) { Text(tr("Cancel", "Vazgeç")) } },
        )
        "delete" -> com.umutk.pulse.extras.music.BlurAlert(paneBg,
            onDismissRequest = { pane = null },
            title = { Text(tr("Delete this track?", "Bu parça silinsin mi?")) },
            text = { Text(tr("The file is deleted from the phone. This cannot be undone.", "Dosya telefondan silinir. Bu geri alınamaz.")) },
            confirmButton = {
                TextButton(onClick = {
                    pane = null
                    scope.launch {
                        val f = File(track.path)
                        val ok = withContext(Dispatchers.IO) { !track.path.contains("://") && (f.delete() || !f.exists()) }
                        // the file cannot be removed straight away (it is not the app's own): the system's delete request, with its one confirmation
                        if (!ok && android.os.Build.VERSION.SDK_INT >= 30 && !track.path.contains("://")) {
                            val uri = withContext(Dispatchers.IO) {
                                runCatching {
                                    ctx.contentResolver.query(android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, arrayOf(android.provider.MediaStore.Audio.Media._ID), android.provider.MediaStore.Audio.Media.DATA + "=?", arrayOf(track.path), null)?.use { c ->
                                        if (c.moveToFirst()) android.content.ContentUris.withAppendedId(android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, c.getLong(0)) else null
                                    }
                                }.getOrNull()
                            }
                            if (uri != null) {
                                runCatching { deleteAsk.launch(androidx.activity.result.IntentSenderRequest.Builder(android.provider.MediaStore.createDeleteRequest(ctx.contentResolver, listOf(uri)).intentSender).build()) }
                                    .onSuccess { return@launch }
                            }
                        }
                        Toast.makeText(ctx, if (ok) tr("Deleted", "Silindi") else tr("Could not delete", "Silinemedi"), Toast.LENGTH_SHORT).show()
                        if (ok) { withContext(Dispatchers.IO) { MusicLibrary.forget(ctx, listOf(track.path)) }; MusicLibrary.refresh(ctx) }
                        close()
                    }
                }) { Text(tr("Delete", "Sil")) }
            },
            dismissButton = { TextButton(onClick = { pane = null }) { Text(tr("Cancel", "Vazgeç")) } },
        )
        "playlist" -> {
            val names = remember { Playlists.names(ctx) }
            com.umutk.pulse.extras.music.BlurAlert(paneBg,
                onDismissRequest = { pane = null },
                title = { Text(tr("Add to Playlist", "Çalma listesine ekle")) },
                text = {
                    if (names.isEmpty()) Text(tr("No playlists yet. Make one in Playlists first.", "Henüz çalma listesi yok. Önce Çalma listeleri'nde bir tane oluştur."))
                    else Column {
                        names.forEach { name ->
                            TextButton(onClick = {
                                pane = null; close()
                                scope.launch(Dispatchers.IO) {
                                    Playlists.save(ctx, name, Playlists.load(ctx, name) + track)
                                    withContext(Dispatchers.Main) { Toast.makeText(ctx, tr("Added to $name", "$name listesine eklendi"), Toast.LENGTH_SHORT).show() }
                                }
                            }) { Text(name) }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { pane = null }) { Text(tr("Close", "Kapat")) } },
            )
        }
        "artist", "album", "genre", "folder" -> {
            val group = when (pane) {
                "artist" -> track.artistTag()?.let { v -> library.filter { it.artistTag() == v } }
                "album" -> com.umutk.pulse.extras.music.AlbumIndex.label(com.umutk.pulse.extras.music.AlbumIndex.full(track))?.let { v -> library.filter { com.umutk.pulse.extras.music.AlbumIndex.label(it) == v }.sortedWith(com.umutk.pulse.extras.music.AlbumIndex.order) }
                "genre" -> track.genre?.let { v -> library.filter { it.genre == v } }
                else -> File(track.path).parent?.let { p -> library.filter { File(it.path).parent == p } }
            }.orEmpty()
            Dialog(onDismissRequest = { pane = null }) {
                com.umutk.pulse.extras.music.BlurWindow()
                Column(Modifier.fillMaxWidth(.94f).clip(RoundedCornerShape(28.dp)).background(paneBg).padding(16.dp)) {
                    Text(
                        when (pane) { "artist" -> track.artistTag(); "album" -> track.album; "genre" -> track.genre; else -> track.folderName() }
                            ?.takeIf { it.isNotBlank() } ?: tr("Nothing to show", "Gösterilecek bir şey yok"),
                        color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(8.dp))
                    if (group.isEmpty()) Text(tr("No other tracks here", "Burada başka parça yok"), color = SheetSub, fontSize = 14.sp)
                    else LazyColumn(Modifier.height(360.dp)) {
                        items(group.size) { i ->
                            val t = group[i]
                            Row(Modifier.fillMaxWidth().clickable {
                                pane = null; close()
                                MusicPlayerEngine.get(ctx).playQueue(group, i)
                            }.padding(vertical = 10.dp)) {
                                Text(t.displayName(), color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Line() = Box(Modifier.fillMaxWidth().height(1.dp).background(SheetLine))

private class Tile(val icon: ImageVector, val label: String, val key: String, val fluent: String? = null, val onClick: () -> Unit)

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun SheetRow(t: Tile, edit: com.umutk.pulse.extras.ui.MenuEdit) {
    val closed = t.key in edit.hidden
    Row(
        Modifier.fillMaxWidth().combinedClickable(onLongClick = { edit.editing = true }) { if (edit.editing) edit.toggle(t.key) else t.onClick() }.alpha(if (closed) .55f else 1f).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (t.fluent != null) com.umutk.pulse.PIcon(t.fluent, Color.White, 22.dp) else Icon(t.icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(t.label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        if (edit.editing) com.umutk.pulse.extras.ui.MenuEye(closed, Color.White)
    }
}

@Composable
private fun TileGrid(tiles: List<Tile>, edit: com.umutk.pulse.extras.ui.MenuEdit) {
    tiles.chunked(4).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            row.forEach { t -> SheetTile(t, edit, Modifier.weight(1f).padding(horizontal = 4.dp)) }
            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun SheetTile(t: Tile, edit: com.umutk.pulse.extras.ui.MenuEdit, modifier: Modifier) {
    val closed = t.key in edit.hidden
    Box(modifier) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = .07f))
                .combinedClickable(onLongClick = { edit.editing = true }) { if (edit.editing) edit.toggle(t.key) else t.onClick() }.alpha(if (closed) .55f else 1f).padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(t.icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(6.dp))
            Text(t.label, color = Color.White.copy(alpha = .9f), fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (edit.editing) Box(Modifier.align(Alignment.TopEnd).padding(2.dp)) { com.umutk.pulse.extras.ui.MenuEye(closed, Color.White) }
    }
}

/** Canvas: pick a short video for this song (it loops, muted, in the cover's place) or remove the one it has. */
@Composable
private fun CanvasPane(paneBg: Color, key: String, track: Track, onDismiss: () -> Unit, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenDocument()) { u ->
        if (u != null) { com.umutk.pulse.extras.music.TrackCanvas.keep(ctx, u); com.umutk.pulse.extras.music.TrackCanvas.set(ctx, key, u.toString()); onDone() }
    }
    val has = com.umutk.pulse.extras.music.TrackCanvas.get(ctx, key) != null
    // an online song plays with its own YouTube video as the canvas: it is listed here and can be removed (or brought back)
    val yt = com.umutk.pulse.extras.music.OnlineArt.isOnline(key)
    val removed = com.umutk.pulse.extras.music.VideoCanvas.version.intValue.let { com.umutk.pulse.extras.music.VideoCanvas.removed(ctx, key) }
    // the song's Apple Music motion art or Spotify Canvas, found online: it plays too, so it is named here and can be removed
    val art = com.umutk.pulse.extras.music.rememberArtCanvas(track.title, track.artist, track.album, key, evenOff = true)
    val allOn = com.umutk.pulse.extras.music.MusicSettings.videoCanvas(ctx)
    val artOn = art != null && !has && !removed && allOn
    val ytOn = yt && !has && !removed && art == null && allOn
    com.umutk.pulse.extras.music.BlurAlert(paneBg,
        onDismissRequest = onDismiss,
        title = { Text("Canvas") },
        text = {
            Column {
                // the song's canvas itself, playing here (its own video first, then the Apple Music / Spotify one)
                val show = com.umutk.pulse.extras.music.TrackCanvas.get(ctx, key) ?: art
                if (show != null) {
                    androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().padding(bottom = 10.dp), contentAlignment = Alignment.Center) {
                        androidx.compose.foundation.layout.Box(Modifier.width(150.dp).height(266.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))) {
                            com.umutk.pulse.extras.music.ArtCanvasLayer(show, true, Modifier.fillMaxSize(), dim = false)
                        }
                    }
                } else {
                    Text(tr("A short looping video for this song, shown in place of the cover.", "Bu şarkı için kapağın yerinde dönen kısa bir video."))
                    Spacer(Modifier.height(10.dp))
                }
                Text(
                    when { has -> tr("Now: your video", "Şu an: senin videon"); !allOn -> tr("Now: the cover (canvas is off everywhere)", "Şu an: kapak (canvas her yerde kapalı)")
                        artOn -> tr("Now: the song's canvas (Apple Music / Spotify)", "Şu an: şarkının canvas'ı (Apple Music / Spotify)"); art != null && removed -> tr("Now: the cover (canvas removed)", "Şu an: kapak (canvas kaldırıldı)"); ytOn -> tr("Now: the YouTube video", "Şu an: YouTube videosu"); yt -> tr("Now: the cover (video removed)", "Şu an: kapak (video kaldırıldı)"); else -> tr("Now: the cover", "Şu an: kapak") },
                    fontWeight = FontWeight.Bold,
                )
                // a canvas of another song came: marked wrong, the next match is looked for; or the search is made again
                if (allOn && !has) androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
                    if (art != null && !removed) TextButton(onClick = { com.umutk.pulse.extras.music.ArtCanvas.reject(ctx, track.title.orEmpty(), track.artist.orEmpty()) }) { Text(tr("Wrong canvas", "Yanlış canvas")) }
                    TextButton(onClick = { com.umutk.pulse.extras.music.VideoCanvas.setRemoved(ctx, key, false); com.umutk.pulse.extras.music.ArtCanvas.searchAgain(ctx, track.title.orEmpty(), track.artist.orEmpty()) }) { Text(tr("Search again", "Tekrar ara")) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { picker.launch(arrayOf("video/*")) }) { Text(tr("Choose video", "Video seç")) } },
        dismissButton = {
            when {
                has -> TextButton(onClick = { com.umutk.pulse.extras.music.TrackCanvas.set(ctx, key, null); onDone() }) { Text(tr("Remove", "Kaldır")) }
                !allOn -> TextButton(onClick = { com.umutk.pulse.extras.music.MusicSettings.setVideoCanvas(ctx, true); onDone() }) { Text(tr("Turn canvas on", "Canvas'ı aç")) }
                artOn || ytOn -> TextButton(onClick = { com.umutk.pulse.extras.music.VideoCanvas.setRemoved(ctx, key, true); onDone() }) { Text(tr("Remove video", "Videoyu kaldır")) }
                yt || (art != null && removed) -> TextButton(onClick = { com.umutk.pulse.extras.music.VideoCanvas.setRemoved(ctx, key, false); onDone() }) { Text(tr("Bring video back", "Videoyu geri getir")) }
                else -> TextButton(onClick = onDismiss) { Text(tr("Cancel", "Vazgeç")) }
            }
        },
    )
}



/** An online song saved through YTXTube's audio downloader (tagged and scanned into Music): the track sheet and the player's ⋮ menu. */
internal fun downloadOnlineTrack(ctx: android.content.Context, track: Track) {
                    // the song's video id: from this run's list, else from the history of online songs (the stream address alone does not hold it after a restart)
                    val online = com.umutk.pulse.extras.music.OnlineMusic.ofUrl(track.path)
                        ?: com.umutk.pulse.extras.music.OnlineHistory.all(ctx).firstOrNull { it.title.equals(track.title, true) }?.let { e ->
                            com.umutk.pulse.extras.music.OnlineMusic.Hit(e.title, e.artist, e.thumb, "yt", e.id) to e.id }
                    if (online == null) {
                        Toast.makeText(ctx, tr("This online song is no longer available to download", "Bu çevrimiçi şarkı artık indirilemiyor"), Toast.LENGTH_SHORT).show()
                        return
                    }
                    // queued in YTXTube's own process, so the song shows in its download list and is not lost to a second list here
                    val (hit, id) = online
                    runCatching { com.umutk.pulse.extras.ytx.YtxDownloadReceiver.send(ctx, id, hit.title, hit.artist, hit.thumb, track.durationSec.coerceAtLeast(0).toLong()) }
                        .onSuccess { Toast.makeText(ctx, tr("Song added to downloads", "Şarkı indirmelere eklendi"), Toast.LENGTH_SHORT).show() }
                        .onFailure { e -> Toast.makeText(ctx, tr("Could not download song: ", "Şarkı indirilemedi: ") + (e.message ?: e.javaClass.simpleName), Toast.LENGTH_LONG).show() }
}
