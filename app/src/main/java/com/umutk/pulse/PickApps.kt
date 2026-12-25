package com.umutk.pulse

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Another app that can hand over a file: a gallery, a file manager, a cloud drive, the phone's own picker. */
internal class PickApp(val name: String, val icon: ImageBitmap?, val pkg: String, val cls: String)

private var appsCache: Pair<String, List<PickApp>>? = null
private fun kindFor(mimes: List<String>) = mimes.map { it.substringBefore('/') }.distinct().let { g -> if (mimes.size == 1) mimes[0] else if (g.size == 1 && g[0] != "*") g[0] + "/*" else "*/*" }
private fun ask(mimes: List<String>, many: Boolean) = Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType(kindFor(mimes)).putExtra(Intent.EXTRA_ALLOW_MULTIPLE, many)
    .also { if (mimes.size > 1) it.putExtra(Intent.EXTRA_MIME_TYPES, mimes.toTypedArray()) }

private fun findApps(c: Context, mimes: List<String>): List<PickApp> = runCatching {
    val pm = c.packageManager
    pm.queryIntentActivities(ask(mimes, false), 0).map { it.activityInfo }.filter { it.packageName != c.packageName && it.exported }.distinctBy { it.packageName }
        .map { a -> PickApp(a.loadLabel(pm).toString(), runCatching { a.loadIcon(pm).toBitmap(120, 120).asImageBitmap() }.getOrNull(), a.packageName, a.name) }.sortedBy { it.name.lowercase() }
}.getOrDefault(emptyList())

/** The apps that have files of the kind asked for. */
@Composable
internal fun rememberPickApps(mimes: List<String>, on: Boolean): List<PickApp> { val ctx = LocalContext.current; val key = kindFor(mimes)
    val l by produceState(appsCache?.takeIf { it.first == key }?.second ?: emptyList(), key, on) { if (on) value = withContext(Dispatchers.IO) { findApps(ctx, mimes) }.also { appsCache = key to it } }
    return if (on) l else emptyList()
}

/**
 * Opens one of them; what is picked there goes back as it is where the asking app takes it so ([direct]), else as a copy of our own
 * (an app that keeps the address of a document could not keep a foreign one).
 */
@Composable
internal fun rememberPickAppOpen(mimes: List<String>, many: Boolean, direct: ((Intent) -> Unit)?, onFiles: (List<File>) -> Unit): (PickApp) -> Unit {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); val files by rememberUpdatedState(onFiles)
    val go = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val d = r.data; if (r.resultCode != Activity.RESULT_OK || d == null) return@rememberLauncherForActivityResult
        val clip = d.clipData; val uris = (if (clip != null) (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri } else emptyList()).ifEmpty { listOfNotNull(d.data) }.let { if (many) it else it.take(1) }
            // only what another app shares: never an address of a file of Pulse's own that it was merely told of
            .filter { it.scheme == "content" && it.authority?.startsWith(ctx.packageName) != true }
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        if (direct != null) { val out = Intent().setData(uris[0]).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); out.clipData = ClipData.newRawUri("", uris[0]).also { c -> uris.drop(1).forEach { c.addItem(ClipData.Item(it)) } }; direct(out) }
        else scope.launch { val l = withContext(Dispatchers.IO) { uris.mapNotNull { copyIn(ctx, it) } }; if (l.isEmpty()) Toast.makeText(ctx, tr("Could not open", "Açılamadı"), Toast.LENGTH_SHORT).show() else files(l) }
    }
    return { a -> runCatching { go.launch(ask(mimes, many).setClassName(a.pkg, a.cls)) }.onFailure { Toast.makeText(ctx, tr("Could not open", "Açılamadı"), Toast.LENGTH_SHORT).show() } }
}

private fun copyIn(c: Context, u: Uri): File? = runCatching {
    val name = c.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { q -> if (q.moveToFirst()) q.getString(0) else null }
        ?: ("file." + (android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(c.contentResolver.getType(u)) ?: "bin"))
    val dir = File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS), "Pulse/Picked").apply { mkdirs() }
    // the name comes from the other app: only its last part, so that it cannot point out of the folder
    val f = freeName(File(dir, name.replace('\\', '/').substringAfterLast('/').trim().trimStart('.').ifEmpty { "file" }))
    val ok = runCatching { c.contentResolver.openInputStream(u)!!.use { i -> f.outputStream().use { o -> i.copyTo(o) } } }.isSuccess
    if (ok) f else { f.delete(); null }
}.getOrNull()

/** The small row over the recent files: the folder of the screenshots first, then the other apps. */
@Composable
internal fun PickShortcuts(shots: File?, apps: List<PickApp>, onDir: (File) -> Unit, onApp: (PickApp) -> Unit) {
    if (shots == null && apps.isEmpty()) return
    @Composable fun one(name: String, tap: () -> Unit, pic: @Composable () -> Unit) = Column(Modifier.width(68.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = tap).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(11.dp)).background(T.panel), contentAlignment = Alignment.Center) { pic() }
        Text(name, color = T.text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp, start = 3.dp, end = 3.dp))
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp)) {
        if (shots != null) one(tr("Screenshots", "Ekran görüntüleri"), { onDir(shots) }) { PIcon("screenshot", T.accent, 24.dp) }
        apps.forEach { a -> one(a.name, { onApp(a) }) { a.icon?.let { Image(it, null, Modifier.size(32.dp)) } ?: PIcon("apps", T.accent, 24.dp) } }
    }
}

/** The same apps at the foot of the side panel. */
@Composable
internal fun PickAppRows(apps: List<PickApp>, onApp: (PickApp) -> Unit) {
    if (apps.isEmpty()) return
    Text(tr("Other apps", "Diğer uygulamalar"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
    apps.forEach { a -> Row(Modifier.fillMaxWidth().clickable { onApp(a) }.padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        a.icon?.let { Image(it, null, Modifier.size(24.dp)) } ?: PIcon("apps", T.accent, 22.dp); Spacer(Modifier.width(13.dp))
        Text(a.name, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    } }
}
