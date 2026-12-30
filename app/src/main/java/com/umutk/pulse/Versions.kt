package com.umutk.pulse

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.extras.store.sha256Hex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The way back from a whole APK that turned out bad. Before Pulse installs a new one over itself the APK that runs is copied beside it; the older releases can be fetched too. With root an older
 * one goes over the newer one and everything Pulse keeps stays; without root Android allows no older version over a newer one, so Pulse has to be removed first.
 */
object Versions {
    /** Pulse's own folder in the shared storage: a root shell reads it from every mount view. */
    private fun dir(c: Context) = File(c.getExternalFilesDir(null) ?: c.filesDir, "back")
    private fun mark(c: Context) = File(dir(c), "up"); private fun returned(c: Context) = File(dir(c), "returned")

    /** The APK kept from before the last install, with its version. */
    fun kept(c: Context): Pair<String, File>? = dir(c).listFiles().orEmpty().firstOrNull { it.name.startsWith("Pulse-") && it.name.endsWith(".apk") }?.let { it.name.removePrefix("Pulse-").removeSuffix(".apk") to it }

    /** Copies the APK that is installed; the one kept before goes only when the new copy is right. Null when there is no room, or Pulse came in several APKs. Blocking. */
    fun keep(c: Context): File? = runCatching {
        val i = c.applicationInfo; if (!i.splitSourceDirs.isNullOrEmpty()) return@runCatching null
        val src = File(i.sourceDir); val d = dir(c).apply { mkdirs() }; if (d.usableSpace < src.length() + 150_000_000L) return@runCatching null
        val t = File(d, "new.tmp"); src.copyTo(t, true); if (t.length() != src.length() || sha256Hex(t) != sha256Hex(src)) { t.delete(); return@runCatching null }
        d.listFiles().orEmpty().filter { it.name.startsWith("Pulse-") }.forEach { it.delete() }
        File(d, "Pulse-${Updates.installed(c)}.apk").takeIf { t.renameTo(it) }
    }.getOrNull()

    /** An APK is only installed when it came whole ([size], [sha] as GitHub gives them), is Pulse and carries the same signature. Throws with the reason. Blocking. */
    fun check(c: Context, f: File, size: Long, sha: String) {
        require(size <= 0 || f.length() == size) { tr("the download was cut off", "indirme yarım kaldı") }
        require(sha.isEmpty() || sha256Hex(f).equals(sha, true)) { tr("the checksum is wrong", "hash tutmuyor") }
        val pm = c.packageManager
        @Suppress("DEPRECATION") val flag = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val p = requireNotNull(pm.getPackageArchiveInfo(f.path, flag)) { tr("not a whole APK", "APK bozuk") }
        require(p.packageName == c.packageName) { tr("another app", "başka bir uygulama") }
        @Suppress("DEPRECATION") fun certs(i: android.content.pm.PackageInfo) = (if (Build.VERSION.SDK_INT >= 28) i.signingInfo?.apkContentsSigners else i.signatures).orEmpty().map { it.toCharsString() }.toSet()
        val theirs = certs(p); val mine = certs(pm.getPackageInfo(c.packageName, flag))
        // some phones do not read the signature of a file; Android compares it itself when it installs
        require(theirs.isEmpty() || theirs == mine) { tr("the signature is not Pulse's", "imza Pulse'ın değil") }
    }

    /**
     * What the root shell does after an update went in: Pulse is opened, and when no process of it stands within a minute and a half, three starts long, the APK [old] goes back over it.
     * A process that stands leaves the mark ([stood]).
     */
    fun guard(c: Context, old: File?, main: String, q: (String) -> String): String {
        if (old == null) return "am start -n $main >/dev/null 2>&1"
        val m = q(mark(c).path)
        return "rm -f $m; for k in 1 2 3; do am start -n $main >/dev/null 2>&1; for i in 1 2 3 4 5 6 7 8 9 10; do sleep 3; [ -f $m ] && exit 0; done; done; " +
            "cat ${q(old.path)} | pm install -r -d -S ${old.length()} > /data/local/tmp/pulse_back.log 2>&1 && grep -q Success /data/local/tmp/pulse_back.log && { echo 1 > ${q(returned(c).path)}; am start -n $main >/dev/null 2>&1; }"
    }

    /** Called by each process at its start: after four seconds it stands. Says once when the version before had to be put back. */
    fun stood(app: Context, tell: (String) -> Unit) {
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ Thread { runCatching {
            val d = dir(app); if (!d.isDirectory) return@Thread
            mark(app).writeText("1")
            if (returned(app).delete()) tell(tr("The new version did not start; the one before was put back.", "Yeni sürüm açılmadı, önceki sürüm geri kuruldu."))
        } }.start() }, 4000)
    }

    /** For a phone without root: the APK goes into Downloads, where it survives, then Android asks whether Pulse may be removed. */
    fun removeFirst(c: Context, f: File, version: String) {
        val name = "Pulse-$version.apk"
        if (Build.VERSION.SDK_INT >= 29) {
            val r = c.contentResolver; val v = android.content.ContentValues().apply { put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, name); put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/vnd.android.package-archive") }
            val u = requireNotNull(r.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, v)); requireNotNull(r.openOutputStream(u)).use { o -> f.inputStream().use { it.copyTo(o) } }
        } else @Suppress("DEPRECATION") f.copyTo(File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS).apply { mkdirs() }, name), true)
        c.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${c.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** The older versions: the one kept on the phone first, then those that are out. */
@Composable
fun VersionsDialog(onDone: () -> Unit) {
    val ctx = LocalContext.current; val w = LocalWindowLook.current
    val root by produceState<Boolean?>(null) { value = BuildConfig.ROOT_ALLOWED && withContext(Dispatchers.IO) { Shell.root == true || runCatching { Shell.detectRoot() }.getOrDefault(false) } }
    val list by produceState<List<Pair<Updates.Release, File?>>?>(null) { value = withContext(Dispatchers.IO) {
        val have = Updates.installed(ctx); val k = Versions.kept(ctx)?.takeIf { Updates.newer(have, it.first) }
        listOfNotNull(k?.let { Updates.Release(it.first, emptyList(), "", it.second.length()) to it.second }) + Updates.older(ctx).filter { it.version != k?.first }.map { it to null } } }
    var pick by remember { mutableStateOf<Pair<Updates.Release, File?>?>(null) }
    val progress by SelfUpdate.progress.collectAsState(); val msg by SelfUpdate.message.collectAsState()
    WinAlert(onDismissRequest = onDone, warn = pick != null && root == false,
        title = { Text(pick?.let { "Pulse ${it.first.version}" } ?: tr("Older versions", "Eski sürümler"), color = w.text) },
        text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
            val l = list; val p = pick
            if (p != null) {
                Text(if (root == true) tr("It goes over this version. Settings and saves stay.", "Bu sürümün üstüne kurulur. Ayarlar ve kayıtlar kalır.")
                    else tr("Android allows this only after Pulse is removed. All settings and saves of Pulse are deleted. The APK is put into Downloads.", "Android buna ancak Pulse kaldırılınca izin veriyor. Pulse'ın tüm ayarları ve kayıtları silinir. APK, İndirilenler'e konur."), color = w.text, fontSize = 14.sp)
                progress?.let { Text("%${(it * 100).toInt()}", color = w.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp)) }
                if (msg.isNotEmpty()) Text(msg, color = w.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
            } else if (l == null) Text("…", color = w.sub)
            else if (l.isEmpty()) Text(tr("Could not check", "Denetlenemedi"), color = w.sub)
            else l.forEach { x -> Row(Modifier.fillMaxWidth().clickable { SelfUpdate.message.value = ""; pick = x }.padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon(if (x.second != null) "history" else "download", w.sub, 20.dp); Text(x.first.version, color = w.text, fontSize = 16.sp, modifier = Modifier.weight(1f).padding(start = 14.dp)); Text(Updates.kb(x.first.sizeBytes), color = w.sub, fontSize = 13.sp) } }
        } },
        confirmButton = { val p = pick; if (p != null && progress == null && root != null) PButton(tr("Install", "Kur")) { SelfUpdate.back(ctx, p.first, p.second, root == true) } },
        dismissButton = { PButton(tr("Close", "Kapat")) { if (pick != null && progress == null) pick = null else onDone() } })
}
