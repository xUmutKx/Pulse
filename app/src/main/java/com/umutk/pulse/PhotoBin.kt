package com.umutk.pulse

import com.umutk.pulse.features.FilesPrefs
import androidx.compose.runtime.produceState
import androidx.compose.material3.TextButton
import android.app.Activity
import android.content.ContentUris
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.umutk.pulse.features.FilesKeep
import com.umutk.pulse.features.RecycleBin
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The question before a delete: what goes, how much room that makes, and whether it goes to the bin or for good (the bin is off). It stands beside the bin's own button and leaves
 * that button free: a second tap on it is the answer yes.
 */
@Composable
internal fun BinAsk(list: List<ImgSrc>, onCancel: () -> Unit, onDelete: () -> Unit) {
    val ctx = LocalContext.current; val n = list.size; val bin = FilesPrefs.recycle || Opt.recycle
    val films = remember(list) { list.count { it.name.substringAfterLast('.', "").lowercase() in FILMS } }
    val size by produceState(-1L, list) { value = withContext(Dispatchers.IO) { list.sumOf { s -> s.file?.length()?.takeIf { it > 0 } ?: runCatching { ctx.contentResolver.openAssetFileDescriptor(s.uri, "r")?.use { it.length } }.getOrNull()?.coerceAtLeast(0L) ?: 0L } } }
    val en = (if (n == 1) "this " else "$n ") + (if (films == 0) "image" else if (films == n) "video" else "item") + (if (n == 1) "" else "s")
    val tur = (if (n == 1) "Bu " else "$n ") + (if (films == 0) "resim" else if (films == n) "video" else "öğe")
    val gap = with(LocalDensity.current) { 10.dp.roundToPx() }
    val place = remember(gap) { object : PopupPositionProvider {
        override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
            val x = (anchorBounds.right - popupContentSize.width).coerceAtMost(windowSize.width - popupContentSize.width - gap).coerceAtLeast(gap)
            // a button at the bottom has it above itself, one at the top below
            return IntOffset(x, if (anchorBounds.top + anchorBounds.bottom > windowSize.height) (anchorBounds.top - popupContentSize.height - gap).coerceAtLeast(gap) else anchorBounds.bottom + gap) } } }
    androidx.activity.compose.BackHandler { onCancel() }
    Popup(popupPositionProvider = place, properties = PopupProperties(focusable = false, dismissOnBackPress = false, dismissOnClickOutside = false)) {
        val shape = RoundedCornerShape(if (T.material) 22.dp else T.radius)
        Column(Modifier.widthIn(max = 320.dp).clip(shape).background(T.panel).border(1.dp, T.line, shape).padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 8.dp)) {
            Text(if (bin) tr("Move $en to the Trash?", "$tur çöp kutusuna taşınsın mı?") else tr("Delete $en for good?", "$tur kalıcı olarak silinsin mi?"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (size < 0) "…" else android.text.format.Formatter.formatFileSize(ctx, size), color = T.sub, fontSize = 13.sp, modifier = Modifier.weight(1f, false).padding(end = 12.dp))
                TextButton(onClick = onCancel) { Text(tr("Cancel", "İptal"), color = T.text) }
                TextButton(onClick = onDelete) { Text(if (bin) tr("Move to Trash", "Çöpe taşı") else tr("Delete", "Sil"), color = if (bin) T.text else Color(0xFFD93A40), fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}
private val FILMS = setOf("mp4", "mkv", "webm", "3gp", "mov", "avi", "m4v", "ts")

/** Deletes pictures and videos: at once where Pulse may (into the recycle bin when that is on), through Android's own question for the others. What is gone comes back. */
@Composable
internal fun rememberPhotoRemover(gone: (List<ImgSrc>) -> Unit): (List<ImgSrc>) -> Unit {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); val done by rememberUpdatedState(gone)
    var asked by remember { mutableStateOf<List<ImgSrc>>(emptyList()) }
    fun failed() = Toast.makeText(ctx, tr("Could not delete", "Silinemedi"), Toast.LENGTH_SHORT).show()
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        val l = asked; asked = emptyList(); if (r.resultCode == Activity.RESULT_OK && l.isNotEmpty()) done(l)
    }
    return { list ->
        scope.launch {
            val left = ArrayList<Pair<ImgSrc, Uri>>(); val ok = ArrayList<ImgSrc>(); var kept = 0
            withContext(Dispatchers.IO) {
                for (s in list) { val f = s.file
                    if (f != null && FilesKeep.blocked(listOf(f)).isNotEmpty()) { kept++; continue }
                    val row = if (f != null) mediaRow(ctx, f) else s.uri
                    if (runCatching { if (f != null) !f.exists() || RecycleBin.trash(f) else ctx.contentResolver.delete(s.uri, null, null) > 0 }.getOrDefault(false)) ok += s
                    else if (row != null && row.scheme == "content") left += s to row else kept++
                }
                val paths = ok.mapNotNull { it.file?.absolutePath }; if (paths.isNotEmpty()) MediaScannerConnection.scanFile(ctx, paths.toTypedArray(), null, null)
            }
            if (ok.isNotEmpty()) done(ok)
            if (left.isEmpty()) { if (kept > 0) failed(); return@launch }
            val sender = if (Build.VERSION.SDK_INT < 30) null else runCatching { MediaStore.createDeleteRequest(ctx.contentResolver, left.map { it.second }).intentSender }.getOrNull()
            if (sender == null) failed() else { asked = left.map { it.first }; runCatching { ask.launch(IntentSenderRequest.Builder(sender).build()) }.onFailure { asked = emptyList(); failed() } }
        }
    }
}

/** The media store's own address of [f], null when it does not know it. */
private fun mediaRow(ctx: Context, f: File): Uri? = runCatching {
    ctx.contentResolver.query(MediaStore.Files.getContentUri("external"), arrayOf(MediaStore.Files.FileColumns._ID, MediaStore.Files.FileColumns.MEDIA_TYPE), MediaStore.MediaColumns.DATA + "=?", arrayOf(f.absolutePath), null)?.use { c ->
        if (!c.moveToFirst()) null else ContentUris.withAppendedId(when (c.getInt(1)) { MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI; MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI; else -> MediaStore.Files.getContentUri("external") }, c.getLong(0))
    }
}.getOrNull()
