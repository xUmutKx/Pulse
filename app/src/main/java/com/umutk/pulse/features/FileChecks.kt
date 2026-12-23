package com.umutk.pulse.features

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Shell
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/** The three usual checksums of one file. */
class FileSums(val md5: String, val sha1: String, val sha256: String) {
    fun rows() = listOf("MD5" to md5, "SHA-1" to sha1, "SHA-256" to sha256)
    /** The name of the checksum equal to [pasted] (spaces, colons, capitals and a file name after it do not matter), or null. */
    fun match(pasted: String): String? {
        val t = pasted.trim().lowercase()
        val whole = t.replace(Regex("[\\s:]"), "")
        val first = t.split(Regex("\\s+")).first()
        return rows().firstOrNull { it.second == whole || it.second == first }?.first
    }
}

private suspend fun sums(f: File, onStep: (Float) -> Unit): FileSums {
    val all = listOf("MD5", "SHA-1", "SHA-256").map { MessageDigest.getInstance(it) }
    val len = f.length().coerceAtLeast(1L)
    var done = 0L
    var told = 0L
    f.inputStream().use { ins ->
        val buf = ByteArray(256 * 1024)
        while (true) {
            currentCoroutineContext().ensureActive()
            val n = ins.read(buf)
            if (n < 0) break
            all.forEach { it.update(buf, 0, n) }
            done += n
            if (done - told > 4L * 1024 * 1024) { told = done; onStep(done.toFloat() / len) }
        }
    }
    val hex = all.map { d -> d.digest().joinToString("") { "%02x".format(it) } }
    return FileSums(hex[0], hex[1], hex[2])
}

/**
 * The checksums of [first], a check against a pasted value, and a comparison with a second file: [second] when two were
 * picked, else one chosen from here.
 */
@Composable
fun CompareHashDialog(first: File, second: File?, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var other by remember(first) { mutableStateOf(second) }
    var choosing by remember { mutableStateOf(false) }
    var expected by remember { mutableStateOf("") }
    var a by remember(first) { mutableStateOf<FileSums?>(null) }
    var b by remember(other) { mutableStateOf<FileSums?>(null) }
    var progress by remember { mutableStateOf(0f) }
    var failed by remember(first, other) { mutableStateOf(false) }
    LaunchedEffect(first) {
        progress = 0f
        a = withContext(Dispatchers.IO) { runCatching { sums(first) { progress = it } }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it; failed = true }.getOrNull() }
    }
    LaunchedEffect(other) {
        val o = other ?: return@LaunchedEffect
        progress = 0f
        b = withContext(Dispatchers.IO) { runCatching { sums(o) { progress = it } }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it; failed = true }.getOrNull() }
    }
    fun copy(text: String) {
        ctx.getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(android.content.ClipData.newPlainText("checksum", text))
    }
    com.umutk.pulse.WinAlert(onDismissRequest = onDismiss, title = { Text(tr("Check file", "Dosyayı doğrula")) }, text = {
        Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (choosing) {
                FilePickList(first.parentFile ?: android.os.Environment.getExternalStorageDirectory(), first) { other = it; choosing = false }
                return@Column
            }
            @Composable
            fun Sums(f: File, s: FileSums?) {
                Text(f.name, color = T.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(exSize(f.length()), color = T.sub, fontSize = 12.sp)
                if (s == null) { if (!failed) com.umutk.pulse.Busy(progress) }
                else s.rows().forEach { (name, v) ->
                    Row(Modifier.fillMaxWidth().clickable { copy(v) }, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(name, color = T.sub, fontSize = 11.sp)
                            Text(v, color = T.text, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                        FilesIc("copy", T.sub, 16.dp, Modifier.padding(start = 6.dp))
                    }
                }
            }
            Sums(first, a)
            val o = other
            if (o != null) {
                Sums(o, b)
                val same = a?.let { x -> b?.let { y -> x.sha256 == y.sha256 } }
                if (o.length() != first.length()) Verdict(false, tr("The files differ (sizes are not equal)", "Dosyalar farklı (boyutlar eşit değil)"))
                else if (same != null) Verdict(same, if (same) tr("The files are identical", "Dosyalar birebir aynı") else tr("The files differ", "Dosyalar farklı"))
            }
            if (failed) Text(tr("A file could not be read", "Bir dosya okunamadı"), color = T.sub, fontSize = 13.sp)
            com.umutk.pulse.PField(expected, { expected = it }, tr("Paste a checksum to verify", "Doğrulamak için sağlama yapıştır"), Modifier.fillMaxWidth(), icon = null)
            val s = a
            if (expected.isNotBlank() && s != null) {
                val hit = s.match(expected)
                Verdict(hit != null, if (hit != null) tr("$hit matches", "$hit eşleşiyor") else tr("Does not match", "Eşleşmiyor"))
            }
            com.umutk.pulse.PButton(tr("Compare with another file", "Başka dosyayla karşılaştır"), compact = true) { choosing = true }
        }
    }, confirmButton = { com.umutk.pulse.PButton(tr("Close", "Kapat")) { onDismiss() } })
}

@Composable
private fun Verdict(good: Boolean, text: String) {
    val c = if (good) androidx.compose.ui.graphics.Color(0xFF2E9E4F) else androidx.compose.ui.graphics.Color(0xFFD9363E)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(T.radius)).background(c.copy(alpha = .18f)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        FilesIc(if (good) "check" else "error", c, 18.dp)
        Text(text, color = T.text, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
    }
}

/** A small walk through the folders to pick the second file. */
@Composable
private fun FilePickList(start: File, not: File, onPick: (File) -> Unit) {
    var dir by remember { mutableStateOf(start) }
    var rows by remember { mutableStateOf(emptyList<File>()) }
    val top = remember { android.os.Environment.getExternalStorageDirectory() }
    LaunchedEffect(dir) {
        rows = withContext(Dispatchers.IO) {
            dir.listFiles().orEmpty().filter { it.path != not.path && (FilesPrefs.hidden || !it.name.startsWith(".")) && FilesLock.listed(it.path) }
                .sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        ToolButton("up", dir.path != top.path, size = 36) { dir.parentFile?.let { dir = it } }
        Text(dir.path.removePrefix(top.path).ifEmpty { "/" }, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    rows.take(500).forEach { f ->
        Row(Modifier.fillMaxWidth().clickable { if (f.isDirectory) dir = f else onPick(f) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilesIc(if (f.isDirectory) "folder" else "document", T.sub, 20.dp)
            Text(f.name, color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp))
        }
    }
}

/** Permissions are changed with root only: no root (or a build without it) and the choice is not offered at all. */
fun chmodAvailable(): Boolean = com.umutk.pulse.BuildConfig.ROOT_ALLOWED && Shell.root == true

/** The permission bits of one file or folder as ticks and as a number, applied with root. */
@Composable
fun ChmodDialog(f: File, onDismiss: () -> Unit, note: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf<Int?>(null) }
    var text by remember { mutableStateOf("") }
    var owner by remember { mutableStateOf("") }
    var view by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var recursive by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    fun quoted(p: String) = "'" + p.replace("'", "'\\''") + "'"
    LaunchedEffect(f) {
        withContext(Dispatchers.IO) {
            // /data is only seen through one of root's mount views
            val seen = if (f.path.startsWith("/data")) Shell.rootSee(listOf(f.path)) else 0 to f.path
            if (seen == null) { error = tr("Root cannot see this file", "Root bu dosyayı göremiyor"); return@withContext }
            val out = Shell.runRoot("stat -c '%a %U:%G' -- ${quoted(seen.second)}", seen.first).trim().lines().lastOrNull().orEmpty()
            val bits = out.substringBefore(' ').toIntOrNull(8)
            if (bits == null) { error = tr("Could not read the permissions", "İzinler okunamadı"); return@withContext }
            view = seen; mode = bits; text = Integer.toOctalString(bits).padStart(3, '0'); owner = out.substringAfter(' ', "")
        }
    }
    fun set(bits: Int) { mode = bits; text = Integer.toOctalString(bits).padStart(3, '0') }
    fun apply() {
        val bits = mode ?: return
        val at = view ?: return
        busy = true
        scope.launch {
            val octal = Integer.toOctalString(bits).padStart(3, '0')
            val done = withContext(Dispatchers.IO) {
                Shell.runRoot("chmod ${if (recursive) "-R " else ""}$octal -- ${quoted(at.second)} 2>&1", at.first)
                Shell.runRoot("stat -c '%a' -- ${quoted(at.second)}", at.first).trim().lines().lastOrNull()?.toIntOrNull(8)
            }
            busy = false
            if (done == bits) { note(tr("Permissions set to $octal", "İzinler $octal yapıldı")); onDismiss() }
            else error = tr("The system did not keep the change", "Sistem değişikliği kabul etmedi")
        }
    }
    com.umutk.pulse.WinAlert(onDismissRequest = onDismiss, title = { Text(tr("Permissions", "İzinler")) }, text = {
        Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(f.name, color = T.text, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (owner.isNotEmpty()) Text(owner, color = T.sub, fontSize = 12.sp)
            val m = mode
            if (m != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("", Modifier.width(76.dp))
                    listOf(tr("Read", "Oku"), tr("Write", "Yaz"), tr("Run", "Çalıştır")).forEach { Text(it, color = T.sub, fontSize = 11.sp, maxLines = 1, modifier = Modifier.weight(1f)) }
                }
                listOf(tr("Owner", "Sahip") to 6, tr("Group", "Grup") to 3, tr("Others", "Diğer") to 0).forEach { (who, shift) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(who, color = T.text, fontSize = 13.sp, modifier = Modifier.width(76.dp))
                        listOf(4, 2, 1).forEach { bit ->
                            val v = bit shl shift
                            Column(Modifier.weight(1f)) { com.umutk.pulse.PCheck(m and v != 0, { on -> set(if (on) m or v else m and v.inv()) }) }
                        }
                    }
                }
                com.umutk.pulse.PField(text, { t ->
                    text = t.filter { it in '0'..'7' }.take(4)
                    if (text.length >= 3) mode = text.toInt(8)
                }, "755", Modifier.fillMaxWidth(), icon = null)
                if (f.isDirectory) Row(verticalAlignment = Alignment.CenterVertically) {
                    com.umutk.pulse.PCheck(recursive, { recursive = it })
                    Text(tr("Everything inside too", "İçindekiler de"), color = T.text, fontSize = 13.sp)
                }
                if (f.path.startsWith("/storage") || f.path.startsWith("/sdcard")) Text(tr("Shared storage ignores permissions.", "Ortak depolama izinleri yok sayar."), color = T.sub, fontSize = 12.sp)
            } else if (error.isEmpty()) com.umutk.pulse.Busy()
            if (error.isNotEmpty()) Text(error, color = T.sub, fontSize = 13.sp)
        }
    }, confirmButton = { com.umutk.pulse.PButton(tr("Apply", "Uygula")) { if (!busy) apply() } },
        dismissButton = { com.umutk.pulse.PButton(tr("Cancel", "İptal")) { onDismiss() } })
}
