package com.umutk.pulse

import android.app.Activity
import android.content.ContentUris
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.features.FilesKeep
import com.umutk.pulse.features.RecycleBin
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The question before a delete: Delete lies exactly where the bin was pressed ([at]), Cancel beside it; a tap elsewhere cancels. [count] is shown when there is more than one. */
@Composable
internal fun BinConfirm(at: Offset, count: Int, onCancel: () -> Unit, onDelete: () -> Unit) {
    BackHandler(onBack = onCancel)
    val sh = RoundedCornerShape(T.radius.coerceIn(0.dp, 24.dp))
    Layout({
        Box(Modifier.pointerInput(Unit) { detectTapGestures { onCancel() } })
        Row(Modifier.shadow(if (T.radius > 0.dp) 8.dp else 0.dp, sh).clip(sh).background(T.panel).border(1.dp, T.line, sh).clickable(onClick = onCancel).height(48.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            ImgIc("close", Icons.Outlined.Close, T.text, 18.dp); Spacer(Modifier.width(8.dp)); Text(tr("Cancel", "İptal"), color = T.text, fontSize = 14.sp, maxLines = 1)
        }
        Row(Modifier.shadow(if (T.radius > 0.dp) 8.dp else 0.dp, sh).clip(sh).background(Color(0xFFD93A40)).clickable(onClick = onDelete).height(48.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            ImgIc("delete", Icons.Outlined.Delete, Color.White, 18.dp); Spacer(Modifier.width(8.dp)); Text(tr("Delete", "Sil") + if (count > 1) " ($count)" else "", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }, Modifier.fillMaxSize()) { m, c ->
        val w = c.maxWidth; val h = c.maxHeight; val back = m[0].measure(Constraints.fixed(w, h)); val no = m[1].measure(Constraints()); val yes = m[2].measure(Constraints())
        val gap = 8.dp.roundToPx(); val edge = 10.dp.roundToPx()
        val y = (at.y - yes.height / 2f).toInt().coerceIn(edge, (h - yes.height - edge).coerceAtLeast(edge)); var x = (at.x - yes.width / 2f).toInt().coerceIn(edge, (w - yes.width - edge).coerceAtLeast(edge))
        // Cancel on the side with room for it
        val left = x - gap - no.width >= edge || x > w / 2
        if (left) x = x.coerceAtLeast(edge + no.width + gap) else x = x.coerceAtMost((w - edge - no.width - gap - yes.width).coerceAtLeast(edge))
        layout(w, h) { back.place(0, 0); yes.place(x, y); no.place(if (left) x - gap - no.width else x + yes.width + gap, y) }
    }
}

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
