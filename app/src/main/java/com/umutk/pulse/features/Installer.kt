package com.umutk.pulse.features

import com.umutk.pulse.LocalOpenTool
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.app.Service
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.os.UserManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.Bitmap
import androidx.core.graphics.drawable.toBitmap
import com.umutk.pulse.WinAlert
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.winButtonLooks
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.umutk.pulse.AppIcon
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCheck
import com.umutk.pulse.PField
import com.umutk.pulse.PCard
import com.umutk.pulse.PChip
import com.umutk.pulse.PDialog
import com.umutk.pulse.PHead
import com.umutk.pulse.PIcon
import com.umutk.pulse.Shell
import com.umutk.pulse.T
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.text.DateFormat
import java.util.Date
import java.util.zip.ZipFile

/** A package read from a picked file: one APK, or the split APKs of an APKS / APKM / XAPK / zip bundle. */
class Picked(
    val type: String, val parts: List<File>, val label: String, val pkg: String, val version: String, val code: Long,
    val minSdk: Int, val targetSdk: Int, val sigs: List<String>, val installedCode: Long?, val installedSigs: List<String>,
    val icon: Bitmap?, val src: String?,
) {
    /** What gets installed: the base first, then the splits that are ticked. */
    var files by mutableStateOf(if (InstallShow.libs) Installer.keepDevice(parts) else parts)
    /** Set for the install that runs: [Installer.dropSource] removes [src] after success. */
    var drop = false
    /** Set when the APK carries Xposed meta-data: the install result offers the LSPosed button. */
    var xposed = false
    fun toggle(f: File) { val on = f in files; files = parts.filter { it == parts[0] || (if (it == f) !on else it in files) } }
    val mismatch get() = installedCode != null && sigs != installedSigs
    val sigShort get() = sigs.firstOrNull()?.take(23)?.plus("...") ?: "no signature"
    /** New, Signature differs, Identical, Upgrade or Downgrade against the installed app. */
    fun kind(): String {
        val ic = installedCode ?: return "New"
        return when {
            mismatch -> "Signature differs"
            code == ic -> "Identical"
            code > ic -> "Upgrade"
            else -> "Downgrade"
        }
    }
}

/** One install setup. mode: dialog, background, auto, silent. auth: root, system, none. */
data class Profile(
    val name: String, val mode: String, val auth: String, val down: Boolean, val uninst: Boolean, val user: Int, val ask: Boolean,
    val dex: Boolean = false, val dropSrc: Boolean = false, val auto: Boolean = false,
) {
    fun enc() = listOf(mode, auth, down, uninst, user, ask, dex, dropSrc, auto).joinToString("\u001f")
}

class Rec(val time: Long, val pkg: String, val label: String, val ver: String) {
    fun enc() = listOf(time, pkg, label, ver).joinToString("\u001f")
}

private const val CH = "installer"
private const val NOTE_ID = 2001
private const val CH_INST = "installs"
/** Silent channel for the install progress and result notifications. */
private const val CH_QUIET = "installer_quiet"
private fun quietChannel(c: Context) = if (android.os.Build.VERSION.SDK_INT >= 26) c.getSystemService(NotificationManager::class.java).createNotificationChannel(com.umutk.pulse.QuietChannel(CH_QUIET, com.umutk.pulse.tr("Installer", "Yükleyici"), NotificationManager.IMPORTANCE_LOW).apply { setSound(null, null); enableVibration(false) }) else Unit
private const val ID_INST = 2002
private const val ID_BUSY = 2003
private const val APK_MIME = "application/vnd.android.package-archive"
private val MODES = listOf("dialog", "background", "auto", "silent")
private val AUTHS = listOf("root", "shizuku", "system", "none")
private val DEFAULTS = listOf(
    Profile("Ask", "dialog", "system", false, false, 0, true),
    Profile("Quick", "auto", "system", false, false, 0, false),
    Profile("Silent", "silent", "root", false, false, 0, false),
)

/**
 * Installs APK, APKS, APKM, XAPK and zip bundles. Root runs `pm`, the system authorizer uses a PackageInstaller
 * session (the system screen asks), "shizuku" runs pm through Shizuku when it is granted, "none" hands one APK to the system installer.
 * Profiles are saved in the "p" file.
 */
/** A finished install: the package, whether the system reported success, and its message. */
data class Outcome(val pkg: String, val ok: Boolean, val msg: String)

/**
 * Where the running install is: the installer page, the multi install window and the install notification draw their bars from it.
 * [total] packages in this run, [done] of them finished (installed or failed), [part] how far the current one is (its files written to the installer, 0..1).
 * The read before an install (picked files copied or unpacked) has its own counters.
 */
object InstallProgress {
    var total by mutableStateOf(0)
    var done by mutableStateOf(0)
    var label by mutableStateOf("")
    var part by mutableStateOf(0f)
    var readTotal by mutableStateOf(0)
    var readDone by mutableStateOf(0)
    var readName by mutableStateOf("")
    var readPart by mutableStateOf(0f)
    val running get() = total > 0 && done < total
    val reading get() = readTotal > 0
    /** The whole run, 0..1: the finished packages and the part of the current one. */
    val fraction get() = if (total <= 0) 0f else ((done + part.coerceIn(0f, 1f)) / total).coerceIn(0f, 1f)
    val readFraction get() = if (readTotal <= 0) 0f else ((readDone + readPart.coerceIn(0f, 1f)) / readTotal).coerceIn(0f, 1f)
    /** Adds [n] packages to the run; a finished run starts again from zero. */
    @Synchronized fun add(n: Int) { if (!running) { total = 0; done = 0 }; total += n }
    fun begin(name: String) { label = name; part = 0f }
    @Synchronized fun step() { done = (done + 1).coerceAtMost(total); part = 0f; if (done >= total) label = "" }
    fun reset() { total = 0; done = 0; part = 0f; label = "" }
}

/** Counts the bytes going through [out] and reports the share of [total] a few times a second. */
private class CountingOut(out: java.io.OutputStream, private val total: Long, private val on: (Float) -> Unit) : java.io.FilterOutputStream(out) {
    private var n = 0L
    private var at = 0L
    override fun write(b: ByteArray, off: Int, len: Int) { out.write(b, off, len); tick(len.toLong()) }
    override fun write(b: Int) { out.write(b); tick(1) }
    private fun tick(k: Long) {
        n += k
        val now = android.os.SystemClock.uptimeMillis()
        if (total > 0 && now - at > 120) { at = now; on((n.toDouble() / total).toFloat().coerceIn(0f, 1f)) }
    }
}

object Installer {
    var profiles by mutableStateOf(DEFAULTS)
    var active by mutableStateOf("Ask")
    var status by mutableStateOf("")
    /** The last session result, read by the install window to stay open until the app is really installed. */
    var outcome by mutableStateOf<Outcome?>(null)
    val recent = mutableStateListOf<Rec>()
    /** The install that is waiting for its result; the result receiver reads it. */
    var pending: Picked? = null
    /** Completed by [finish] for a session install. */
    private var waiter: CompletableDeferred<Boolean>? = null
    /** Completed when the uninstall dialog returns. */
    var delWait: CompletableDeferred<Unit>? = null
    private var bg = false
    /** Package names Pulse refuses to install; kept in the "p" file. */
    val black = mutableStateListOf<String>()
    /** Installs waiting for [InstallService]; it takes them when it starts. */
    val bgQueue = ArrayList<Picked>()

    val cur: Profile get() = profiles.firstOrNull { it.name == active } ?: profiles[0]

    /** root whenever Shell really has root (the profile's "none" keeps the system screen); otherwise the system installer. */
    fun engine(p: Profile) = when {
        Shell.root == true && p.auth != "none" -> "root"
        p.auth == "shizuku" && Shell.shizuku == 2 -> "shizuku"
        p.auth == "none" -> "none"
        else -> "system"
    }

    /** Silent needs root; without it the flow is the dialog flow. */
    fun modeOf(p: Profile, eng: String) = if (p.mode == "silent" && eng != "root" && eng != "shizuku") "dialog" else p.mode

    private fun sp(c: Context) = c.getSharedPreferences("p", Context.MODE_PRIVATE)

    fun load(c: Context) {
        val p = sp(c)
        profiles = DEFAULTS.map { d -> p.getString("prof_${d.name}", null)?.let { decode(d.name, it) } ?: d }
        active = p.getString("inst_active", "Ask") ?: "Ask"
        black.clear(); black.addAll(p.getStringSet("inst_black", null).orEmpty().sorted())
        recent.clear()
        recent.addAll((p.getStringSet("inst_recent", null) ?: emptySet()).mapNotNull { s ->
            s.split('\u001f').takeIf { it.size == 4 }?.let { Rec(it[0].toLongOrNull() ?: 0L, it[1], it[2], it[3]) }
        }.sortedByDescending { it.time }.take(8))
    }

    private fun decode(name: String, s: String): Profile? {
        val f = s.split('\u001f')
        if (f.size < 6 || f[0] !in MODES || f[1] !in AUTHS) return null
        return Profile(name, f[0], f[1], f[2].toBoolean(), f[3].toBoolean(), f[4].toIntOrNull() ?: 0, f[5].toBoolean(),
            f.getOrNull(6)?.toBoolean() ?: false, f.getOrNull(7)?.toBoolean() ?: false, f.getOrNull(8)?.toBoolean() ?: false)
    }

    fun blocked(pkg: String) = pkg in black

    /** Hands [items] to [InstallService], which runs them off the UI; each result is posted by [finish]. */
    fun startBackground(c: Context, items: List<Picked>) {
        // a second batch joins the one that runs: replacing the queue dropped the rest of the first batch, and two runners fought over one result
        val add = synchronized(bgQueue) { items.filter { it !in bgQueue }.also { bgQueue.addAll(it) } }
        if (add.isEmpty()) return
        InstallProgress.add(add.size)
        ContextCompat.startForegroundService(c, Intent(c, InstallService::class.java))
    }

    /** True while installs wait or run: their files in the cache must stay. */
    val busy get() = pending != null || InstallProgress.running || synchronized(bgQueue) { bgQueue.isNotEmpty() }
    fun addBlack(c: Context, pkg: String) { if (pkg.isNotBlank() && pkg !in black) black.add(pkg); saveBlack(c) }
    fun removeBlack(c: Context, pkg: String) { black.remove(pkg); saveBlack(c) }
    private fun saveBlack(c: Context) { sp(c).edit().putStringSet("inst_black", black.toSet()).apply() }

    fun setActive(c: Context, name: String) { active = name; sp(c).edit().putString("inst_active", name).apply() }

    fun edit(c: Context, f: (Profile) -> Profile) {
        val old = cur
        val n = f(old)
        profiles = profiles.map { if (it.name == old.name) n else it }
        sp(c).edit().putString("prof_${old.name}", n.enc()).apply()
    }

    /** Reads every picked file; returns the packages and a message for the ones that failed. */
    fun inspectAll(c: Context, uris: List<Uri>): Pair<List<Picked>, String> {
        if (!(com.umutk.pulse.BuildConfig.APK_INSTALL && !com.umutk.pulse.BuildConfig.SAFE)) return Pair(emptyList(), com.umutk.pulse.tr("This version cannot install apps", "Bu sürüm uygulama kuramaz"))
        // the copies of an earlier pick go, but never while a batch still installs from them (that broke the rest of a big batch)
        if (!busy) com.umutk.pulse.extras.store.StoreInstaller.sweep(c)
        val ok = ArrayList<Picked>()
        val bad = ArrayList<String>()
        val all = joinParts(c, uris)
        InstallProgress.readTotal = all.size; InstallProgress.readDone = 0; InstallProgress.readPart = 0f
        try {
            for (u in all) {
                InstallProgress.readName = displayName(c, u); InstallProgress.readPart = 0f
                try { ok += splitApps(c, inspect(c, u) { InstallProgress.readPart = it }, u) }
                catch (e: OutOfMemoryError) { bad += "${InstallProgress.readName}: out of memory" }
                catch (e: Throwable) { bad += "${InstallProgress.readName}: ${e.message ?: e.javaClass.simpleName}" }
                InstallProgress.readDone++
            }
        } finally { InstallProgress.readTotal = 0; InstallProgress.readName = "" }
        // updates of installed apps first, then new apps, then the rest
        return mergeSplits(ok).sortedBy { rank(it.kind()) } to bad.joinToString("; ")
    }

    fun rank(kind: String) = when (kind) { "Upgrade" -> 0; "New" -> 1; "Identical" -> 2; "Downgrade" -> 3; else -> 4 }

    /**
     * The file behind [u] when Pulse can read it where it is: a file address, or Pulse's own FileProvider address on shared storage
     * (what Pulse's picker hands back). A pick like that is read in place: a big APK is not copied into the cache first, which took
     * as long as the install and filled the storage when several big files were picked at once.
     */
    fun localFile(c: Context, u: Uri): File? = runCatching {
        val f = when {
            u.scheme == "file" -> u.path?.let { File(it) }
            u.scheme == "content" && u.authority == "${c.packageName}.files" -> {
                val seg = u.pathSegments
                if (seg.size >= 2 && seg[0] == "shared") {
                    val root = Environment.getExternalStorageDirectory().canonicalFile
                    File(root, seg.drop(1).joinToString("/")).canonicalFile.takeIf { it.path.startsWith(root.path + File.separator) }
                } else null
            }
            else -> null
        }
        f?.takeIf { it.isFile && it.canRead() }
    }.getOrNull()

    private fun sizeOf(c: Context, u: Uri): Long = localFile(c, u)?.length() ?: runCatching {
        c.contentResolver.query(u, arrayOf(android.provider.OpenableColumns.SIZE), null, null, null)?.use { q -> if (q.moveToFirst()) q.getLong(0) else 0L } ?: 0L
    }.getOrDefault(0L)

    /** A name safe to use for a file in the cache, ending in .apk. */
    private fun cacheName(name: String): String {
        val n = name.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_").take(100)
        return if (n.endsWith(".apk", true) && n.length > 4) n else "base.apk"
    }

    /**
     * Loose split APKs of one app picked together (base.apk + split_config.*.apk) became one install each, and the splits alone crashed or failed:
     * they are joined into one bundle, the base first.
     */
    private fun mergeSplits(list: List<Picked>): List<Picked> = list.groupBy { it.pkg }.flatMap { (pkg, g) ->
        if (pkg.isEmpty() || g.size < 2 || g.any { it.type != "APK" }) return@flatMap g
        fun isSplit(p: Picked) = p.parts.firstOrNull()?.name?.let { n -> n.startsWith("split_") || n.startsWith("config.") } == true
        val base = g.filterNot { isSplit(it) }.maxByOrNull { it.parts.firstOrNull()?.length() ?: 0L } ?: g.maxByOrNull { it.parts.firstOrNull()?.length() ?: 0L }!!
        // two full APKs of one app (two versions) stay apart: only splits join a base
        if (g.count { !isSplit(it) } > 1) return@flatMap g
        val parts = base.parts + g.filter { it !== base }.flatMap { it.parts }
        listOf(Picked("APKS", parts, base.label, base.pkg, base.version, base.code, base.minSdk, base.targetSdk, base.sigs, base.installedCode, base.installedSigs, base.icon, base.src))
    }

    private fun displayName(c: Context, u: Uri): String =
        if (u.scheme == "file") File(u.path.orEmpty()).name
        else runCatching { c.contentResolver.query(u, null, null, null, null)?.use { q -> if (q.moveToFirst()) q.getString(q.getColumnIndexOrThrow(android.provider.OpenableColumns.DISPLAY_NAME)) else null } }.getOrNull() ?: u.lastPathSegment.orEmpty().substringAfterLast('/')

    /** Picked parts of one split archive ("x.zip.001", "x.zip.002", …) are put back together into one file first; other picks pass on as they are. */
    private fun joinParts(c: Context, uris: List<Uri>): List<Uri> {
        val named = uris.map { it to displayName(c, it) }
        val part = Regex("^(.*)\\.(\\d{3})$")
        val groups = named.filter { part.matches(it.second) }.groupBy { part.matchEntire(it.second)!!.groupValues[1] }
        if (groups.isEmpty()) return uris
        val out = named.filter { !part.matches(it.second) }.map { it.first }.toMutableList()
        for ((stem, list) in groups) {
            val joined = File(c.cacheDir, "installer/joined/${System.nanoTime()}/$stem").apply { parentFile?.mkdirs() }
            joined.outputStream().buffered(1 shl 20).use { o -> list.sortedBy { it.second }.forEach { (u, _) -> c.contentResolver.openInputStream(u)?.use { it.copyTo(o, 1 shl 20) } } }
            out += Uri.fromFile(joined)
        }
        return out
    }

    /** Copies the picked file to the cache and reads its package info. The type comes from the entries inside. */
    fun inspect(c: Context, uri: Uri, onPart: (Float) -> Unit = {}): Picked {
        val dir = File(c.cacheDir, "installer/${System.nanoTime()}").apply { mkdirs() }.canonicalFile
        // a file Pulse can read where it is stays there: only bundles are unpacked (their APKs), a plain APK is installed from its own place
        val local = localFile(c, uri)
        val raw = local ?: File(dir, "pick.bin").also { r ->
            val total = sizeOf(c, uri)
            c.contentResolver.openInputStream(uri)?.use { i -> CountingOut(r.outputStream(), total) { onPart(it * if (total > 0) .9f else 1f) }.use { i.copyCapped(it) } } ?: throw IOException("Cannot open the file")
        }
        // a bundle zipped inside one folder (APKMirror style) is read like one at the top
        val names = try { entryNames(raw).let { l -> if (l.any { it.contains('/') }) l.map { it.substringAfterLast('/') } + l else l } } catch (e: IOException) { throw IOException("Not an APK or zip file") }
        val type = when {
            "AndroidManifest.xml" in names -> "APK"
            "manifest.json" in names -> "XAPK"
            "info.json" in names -> "APKM"
            "toc.pb" in names -> "APKS"
            // Play bundles (.apks from a device or bundletool export) have base.apk plus split_*.apk and no toc.pb
            "base.apk" in names && names.size > 1 -> "APKS"
            else -> "ZIP"
        }
        val files = if (type == "APK") {
            if (local != null && !InstallShow.shrink) listOf(local)
            else {
                // the copy keeps the picked name, so loose splits (split_config.*.apk) are still known as splits and join their base
                val apk = File(dir, cacheName(local?.name ?: displayName(c, uri)))
                if (local != null) local.copyTo(apk, true, 1 shl 20) else if (!raw.renameTo(apk)) throw IOException("Cannot prepare the APK")
                listOf(if (InstallShow.shrink) shrinkApk(c, apk, dir) else apk)
            }
        } else unpack(raw, dir) { onPart((if (local == null) .9f else 0f) + it * if (local == null) .1f else 1f) }
        val hint = if (type == "XAPK") xapkPackage(raw) else null
        // the copied bundle is not needed once its APKs are out: a big XAPK took twice its size in the cache
        if (local == null && type != "APK") raw.delete()
        onPart(1f)
        return fromFiles(c, type, files, hint, uri)
    }

    /** A plain zip that holds several different apps (not the splits of one): each app becomes its own install. */
    /**
     * The parts of a bundle without the CPU splits the phone does not use: the one for its first ABI stays (arm64-v8a on most phones), the others (v7, x86) go.
     * A bundle with no split for that ABI is left whole. A single APK cannot be cut down: changing it would break its signature.
     */
    fun keepDevice(parts: List<File>): List<File> {
        val rx = Regex("(?:^|[._-])(arm64_v8a|armeabi_v7a|x86_64|x86)(?:\\.|$)")
        fun abi(f: File) = rx.find(f.name.lowercase().replace('-', '_'))?.groupValues?.get(1)
        val main = android.os.Build.SUPPORTED_ABIS.firstOrNull()?.lowercase()?.replace('-', '_') ?: return parts
        if (parts.none { abi(it) == main }) return parts
        return parts.filter { abi(it) == null || abi(it) == main }
    }

    /**
     * The APK without the CPU libraries the phone does not use, signed again with the bundled key. Changing an APK breaks its signature, so an app that
     * is already installed (it would be refused as an update) and an APK with nothing to cut are returned as they are.
     */
    private fun shrinkApk(c: Context, apk: File, dir: File): File = try {
        val pm = c.packageManager
        val name = pm.getPackageArchiveInfo(apk.path, 0)?.packageName
        val installed = name != null && try { pm.getPackageInfo(name, 0); true } catch (e: PackageManager.NameNotFoundException) { false }
        val abis = android.os.Build.SUPPORTED_ABIS.toList()
        val have = ZipFile(apk).use { z -> z.entries().asSequence().mapNotNull { Regex("^lib/([^/]+)/").find(it.name)?.groupValues?.get(1) }.toSet() }
        // keep the first ABI of the phone that the APK has; an APK without libraries or without that ABI stays whole
        val keep = abis.firstOrNull { it in have }
        if (installed || keep == null || have.size < 2) apk else {
            val raw = File(dir, "shrunk_raw.apk")
            ZipFile(apk).use { zf ->
                java.util.zip.ZipOutputStream(raw.outputStream().buffered(1 shl 20)).use { z ->
                    zf.entries().asSequence().filter { e -> val m = Regex("^lib/([^/]+)/").find(e.name); !e.name.startsWith("META-INF/") && (m == null || m.groupValues[1] == keep) }.forEach { e ->
                        val ne = java.util.zip.ZipEntry(e.name)
                        // stored entries (libraries the app maps straight from the APK, resources.arsc) must stay stored and aligned
                        if (e.method == java.util.zip.ZipEntry.STORED) { ne.method = java.util.zip.ZipEntry.STORED; ne.size = e.size; ne.compressedSize = e.size; ne.crc = e.crc }
                        z.putNextEntry(ne); zf.getInputStream(e).use { it.copyTo(z, 1 shl 20) }; z.closeEntry()
                    }
                }
            }
            val ks = java.security.KeyStore.getInstance("PKCS12").apply { c.assets.open("fontpack.p12").use { load(it, "pulsefont".toCharArray()) } }
            val out = File(dir, "base.shrunk.apk")
            com.android.apksig.ApkSigner.Builder(listOf(com.android.apksig.ApkSigner.SignerConfig.Builder("pulse", ks.getKey("k", "pulsefont".toCharArray()) as java.security.PrivateKey, listOf(ks.getCertificate("k") as java.security.cert.X509Certificate)).build()))
                .setInputApk(raw).setOutputApk(out).setMinSdkVersion(minOf(24, android.os.Build.VERSION.SDK_INT))
                .setV1SigningEnabled(true).setV2SigningEnabled(true).build().sign()
            raw.delete(); apk.delete(); out.renameTo(apk); apk
        }
    } catch (e: Exception) { apk }

    private fun splitApps(c: Context, p: Picked, uri: Uri): List<Picked> {
        if (p.type != "ZIP" || p.parts.size < 2) return listOf(p)
        val pm = c.packageManager
        val byPkg = p.parts.groupBy { f -> pm.getPackageArchiveInfo(f.path, 0)?.packageName ?: "" }
        if (byPkg.size < 2) return listOf(p)
        return byPkg.filterKeys { it.isNotEmpty() }.values.map { fs -> fromFiles(c, if (fs.size > 1) "ZIP" else "APK", fs, null, uri) }
    }

    /** Reads the package info of [files] (the base first, found by name or size) into one install. */
    private fun fromFiles(c: Context, type: String, files: List<File>, hint: String?, uri: Uri): Picked {
        // splits are named split_*.apk or config.*.apk; the base is base.apk, "<package>.apk", or the one APK that is not a split
        val base = files.firstOrNull { it.name.startsWith("base") || (hint != null && it.name == "$hint.apk") }
            ?: files.filterNot { it.name.startsWith("split_") || it.name.startsWith("config.") }.maxByOrNull { it.length() }
            ?: files.maxByOrNull { it.length() } ?: throw IOException("No APK inside")
        val pm = c.packageManager
        val info = pm.getPackageArchiveInfo(base.path, PackageManager.GET_SIGNING_CERTIFICATES) ?: throw IOException("Not a readable package")
        val app = info.applicationInfo ?: throw IOException("Not a readable package")
        app.sourceDir = base.path; app.publicSourceDir = base.path
        val installed = try { pm.getPackageInfo(info.packageName, PackageManager.GET_SIGNING_CERTIFICATES) } catch (e: PackageManager.NameNotFoundException) { null }
        val icon = try { app.loadIcon(pm).toBitmap(96, 96) } catch (e: Exception) { null }
        return Picked(
            type = type, parts = listOf(base) + files.filter { it != base }, label = app.loadLabel(pm).toString(), pkg = info.packageName,
            version = info.versionName.orEmpty(), code = com.umutk.pulse.Compat.longVersion(info), minSdk = if (android.os.Build.VERSION.SDK_INT >= 24) app.minSdkVersion else 0, targetSdk = app.targetSdkVersion,
            sigs = digests(com.umutk.pulse.Compat.signers(info)), installedCode = installed?.let { com.umutk.pulse.Compat.longVersion(it) },
            installedSigs = digests(installed?.let { com.umutk.pulse.Compat.signers(it) }), icon = icon, src = if (uri.scheme == "file") uri.path else null,
        )
    }

    private fun entryNames(zip: File): List<String> = ZipFile(zip).use { z ->
        val out = ArrayList<String>()
        val en = z.entries()
        while (en.hasMoreElements()) out += en.nextElement().name
        out
    }

    /** XAPK manifest.json names the package; its main APK is "<package>.apk". */
    private fun xapkPackage(zip: File): String? = ZipFile(zip).use { z ->
        z.getEntry("manifest.json")?.let { e ->
            Regex("\"package_name\"\\s*:\\s*\"([^\"]+)\"").find(z.getInputStream(e).bufferedReader().readText())?.groupValues?.get(1)
        }
    }

    /** Extracts only the *.apk entries, flat, into [dir]. OBB files of an XAPK are not copied. */
    private fun unpack(zip: File, dir: File, onPart: (Float) -> Unit = {}): List<File> {
        val out = ArrayList<File>()
        ZipFile(zip).use { z ->
            val apks = z.entries().asSequence().filter { e -> !e.isDirectory && e.name.substringAfterLast('/').endsWith(".apk", true) }.toList()
            // the bar counts the bytes of every APK inside; an entry that does not say its size counts as nothing
            val total = apks.sumOf { it.size.coerceAtLeast(0L) }
            var before = 0L
            for (e in apks) {
                val name = e.name.substringAfterLast('/')
                val f = File(dir, name).canonicalFile
                if (f.parentFile != dir) continue   // zip-slip guard
                val size = e.size.coerceAtLeast(0L)
                val start = before
                z.getInputStream(e).use { i -> CountingOut(f.outputStream(), size) { p -> if (total > 0) onPart(((start + p * size) / total).coerceIn(0f, 1f)) }.use { i.copyCapped(it) } }
                before += size
                out += f
            }
        }
        if (out.isEmpty()) throw IOException("No APK inside")
        return out
    }

    private fun digests(s: Array<Signature>?): List<String> =
        s.orEmpty().map { sig -> MessageDigest.getInstance("SHA-256").digest(sig.toByteArray()).joinToString(":") { "%02X".format(it) } }.sorted()

    fun installedCode(c: Context, pkg: String): Long? =
        try { com.umutk.pulse.Compat.longVersion(c.packageManager.getPackageInfo(pkg, 0)) } catch (e: PackageManager.NameNotFoundException) { null }

    /** pm with every split in one call: the first path is the base. */
    fun silentCmd(p: Picked, down: Boolean, user: Int, dex: Boolean = false) =
        "pm install -r" + (if (down) " -d" else "") + InstallShow.srcPkg?.let { " -d -i $it --install-reason 0" }.orEmpty() + (if (dex) " --force-dex-opt" else "") + " --user $user" + p.files.joinToString("") { " '${it.path}'" }

    /**
     * The same install as a pm session fed through stdin: `pm install <path>` makes the system open the path itself, and the system
     * may not read Pulse's private cache (SELinux), so the install failed without a clear reason. `cat` runs as root (or shell)
     * and hands every APK over a pipe. This copy to Pulse's own folder on shared storage always runs, root included: on some
     * devices (KernelSU / Magisk "isolated" mount namespace, some hardened ROMs) the root shell's own mount view does not
     * reach Pulse's private /data/data cache either, so `cat` on a path there fails there with "Permission denied" and the
     * install session silently gets 0 bytes for that split (INSTALL_PARSE_FAILED_NOT_APK at commit, with no earlier clear
     * error) — shared storage has none of that: every root view and Shizuku's shell user both read it the same way.
     */
    fun silentScript(c: Context, p: Picked, down: Boolean, user: Int): String {
        val d = File(c.externalCacheDir ?: c.cacheDir, "install").apply { deleteRecursively(); mkdirs() }
        val total = p.files.sumOf { it.length() }.coerceAtLeast(1L)
        var before = 0L
        // the copy is the first half of the bar; pm writing and checking the APKs is the rest
        val files = p.files.mapIndexed { n, f ->
            val start = before
            // a file already on shared storage is read where it is: copying it too doubled the space a big batch took
            if (onShared(f)) { before += f.length(); return@mapIndexed f }
            File(d, "${n}_${f.name}").also { t ->
                f.inputStream().use { i -> CountingOut(t.outputStream(), f.length()) { q -> InstallProgress.part = (start + q * f.length()) / total * .5f }.use { i.copyTo(it, 1 shl 20) } }
                before += f.length()
            }
        }
        InstallProgress.part = .6f
        fun q(s: String) = "'" + s.replace("'", "'\\''") + "'"
        val create = "pm install-create -r" + (if (down) " -d" else "") + InstallShow.srcPkg?.let { " -i $it --install-reason 0" }.orEmpty() + " --user $user"
        val sb = StringBuilder()
        sb.append("S=$(").append(create).append(" | sed -n 's/.*\\[\\([0-9]*\\)\\].*/\\1/p'); ")
        sb.append("[ -z \"\$S\" ] && { echo 'Failure: no install session'; exit 1; }; ")
        files.forEachIndexed { n, f ->
            // a read check first: a cat that fails inside the pipe would otherwise hand pm install-write an empty stream without
            // either command reporting it (sh here does not keep a pipe's first exit status), writing a 0-byte split that only
            // fails much later, at commit, as an unreadable "not an APK" with no link back to the real cause
            sb.append("[ -r ${q(f.path)} ] || { pm install-abandon \$S; echo 'Failure: cannot read ${f.name}'; exit 1; }; ")
            sb.append("cat ${q(f.path)} | pm install-write -S ${f.length()} \$S ${n}_${q(f.name)} - >/dev/null || { pm install-abandon \$S; echo 'Failure: could not write ${f.name}'; exit 1; }; ")
        }
        sb.append("pm install-commit \$S")
        return sb.toString()
    }

    /** True for a file on shared storage (the phone's storage or a memory card), which root and Shizuku's shell read the same way. */
    private fun onShared(f: File): Boolean = runCatching {
        val path = f.canonicalPath
        path.startsWith("/storage/") || path.startsWith(Environment.getExternalStorageDirectory().canonicalPath + File.separator)
    }.getOrDefault(false)

    /** The copies [silentScript] made for pm: removed as soon as the install is over (the last one stayed until the next install before). */
    fun dropCopies(c: Context) { runCatching { File(c.externalCacheDir ?: c.cacheDir, "install").deleteRecursively() } }

    /** The copies Pulse made of a package while reading it (picked through a content address, or a bundle unpacked): removed once it is installed, so a big batch frees its space as it goes. */
    fun dropCache(c: Context, p: Picked) {
        val root = runCatching { File(c.cacheDir, "installer").canonicalPath + File.separator }.getOrNull() ?: return
        val dirs = HashSet<File>()
        for (f in p.files) runCatching {
            val cf = f.canonicalFile
            if (cf.path.startsWith(root)) { cf.delete(); cf.parentFile?.let { dirs += it } }
        }
        // the package's own folder (installer/<time>) goes when nothing is left in it
        dirs.forEach { d -> runCatching { if (d.path.startsWith(root) && d.list()?.isEmpty() == true) d.delete() } }
    }

    /** On: with root, an app whose signature differs or a lower version is installed by keeping its data, removing it and putting the data back. */
    fun keepData(c: Context) = sp(c).getBoolean("inst_keepdata", true)
    fun setKeepData(c: Context, v: Boolean) { sp(c).edit().putBoolean("inst_keepdata", v).apply() }

    /** pm's answer for an install it refused because of the signature or a lower version. */
    fun refusedForReplace(out: String) = out.contains("UPDATE_INCOMPATIBLE") || out.contains("VERSION_DOWNGRADE") || out.contains("signatures do not match", true) || out.contains("INCONSISTENT_CERTIFICATES")

    /** Root/Shizuku: makes the installed [pkg] report [src] as its installer. Returns "" on success, else the error. */
    fun setSource(pkg: String, src: String): String {
        if (!PKG_RE.matches(pkg) || !PKG_RE.matches(src)) return "Bad package name"
        val a = Shell.run("cmd package set-installer $pkg $src")
        if (a.isBlank() || a.contains("Success", true)) return ""
        // no set-installer on this build: reinstall the app's own APKs with -i
        val paths = Shell.run("pm path $pkg").lines().filter { it.startsWith("package:") }.map { it.removePrefix("package:").trim() }
        if (paths.isEmpty()) return a.trim()
        val b = Shell.run("pm install -r -d -i $src --install-reason 0" + paths.joinToString("") { " '$it'" })
        return if (b.contains("Success")) "" else b.trim()
    }

    private val PKG_RE = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+")

    /** One PackageInstaller session with every file written into it; the system screen or [InstallReceiver] takes it from there. */
    fun commit(c: Context, p: Picked) {
        val inst = c.packageManager.packageInstaller
        val sp = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        // best effort without root: only the "package source" changes, the installer name stays Pulse
        if (InstallShow.srcPkg == "com.android.vending" && Build.VERSION.SDK_INT >= 33) runCatching { sp.setPackageSource(PackageInstaller.PACKAGE_SOURCE_STORE) }
        runCatching { sp.setSize(p.files.sumOf { it.length() }) }
        val id = inst.createSession(sp)
        val total = p.files.sumOf { it.length() }.coerceAtLeast(1L)
        var before = 0L
        InstallProgress.part = 0f
        inst.openSession(id).use { s ->
            // every file gets its own name in the session: two parts with the same file name (base.apk from two folders) overwrote each other
            p.files.forEachIndexed { n, f ->
                val start = before
                f.inputStream().use { i ->
                    s.openWrite("${n}_${f.name}", 0, f.length()).use { o ->
                        val c2 = CountingOut(o, f.length()) { q -> val all = (start + q * f.length()) / total; InstallProgress.part = all * .9f; s.setStagingProgress(all) }
                        i.copyTo(c2, 1 shl 20); c2.flush(); s.fsync(o)
                    }
                }
                before += f.length()
            }
            InstallProgress.part = .9f
            val cb = PendingIntent.getBroadcast(c, id, Intent(c, InstallReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
            s.commit(cb.intentSender)
        }
    }

    /** Installs started in the window run here, so they outlive it. */
    val work = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    /** The app a window is installing right now. */
    @Volatile var windowBusy: String? = null
    /** The window is hidden while it installs: Pulse is kept alive (with the "Installing" notification) until the result is in. */
    fun hold(c: Context) { if (windowBusy != null) runCatching { androidx.core.content.ContextCompat.startForegroundService(c.applicationContext, Intent(c.applicationContext, InstallService::class.java)) } }

    /** Installs one package with [eng]. Root and "none" return at once; a session returns when its result arrives. */
    suspend fun run(c: Context, pk: Picked, eng: String, down: Boolean, user: Int, background: Boolean, dex: Boolean = false, drop: Boolean = false): Boolean {
        if (pk.pkg in black) { status = "Blacklisted, not installed: ${pk.pkg}"; return false }
        bg = background
        pending = pk
        pk.drop = drop
        if (!background) notifyInstalling(c, pk.label)
        // a bundle with splits can't go through the single-APK hand-off: it always uses the session (root/Shizuku keep their own path)
        val engine = if (eng == "none" && pk.files.size > 1) "system" else eng
        return when (engine) {
            "root", "shizuku" -> {
                var out = withContext(Dispatchers.IO) { try { Shell.run(silentScript(c, pk, down, user)) } finally { dropCopies(c) } }
                // refused for the signature or a lower version: with root the data is kept, the app removed and the APK put in its place (what CorePatch allows, without a hook)
                if (!out.contains("Success") && engine == "root" && user == 0 && keepData(c) && refusedForReplace(out)) {
                    status = com.umutk.pulse.tr("Signature or version refused; replacing ${pk.label} and keeping its data", "İmza ya da sürüm reddedildi; ${pk.label} verisi korunarak değiştiriliyor")
                    val msg = withContext(Dispatchers.IO) { removeAndRestore(pk, c) }
                    out = if (msg.startsWith("Restored")) "Success ($msg)" else "$out\n$msg"
                }
                val ok = out.contains("Success")
                finish(c, ok, out.trim())
                ok
            }
            "none" -> {
                pending = null
                // an APK read in place on a memory card is outside the shared paths: the system installer gets a copy in the cache
                val src = pk.files[0]
                val uri = runCatching { FileProvider.getUriForFile(c, "${c.packageName}.files", src) }.getOrElse {
                    val t = File(c.cacheDir, "installer/hand/${cacheName(src.name)}").apply { parentFile?.mkdirs() }
                    withContext(Dispatchers.IO) { src.copyTo(t, true, 1 shl 20) }
                    FileProvider.getUriForFile(c, "${c.packageName}.files", t)
                }
                c.startActivity(Intent(Intent.ACTION_INSTALL_PACKAGE).setDataAndType(uri, APK_MIME)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
                status = "Opened in the system installer; its result is not reported back"
                cancelInstalling(c)
                true
            }
            else -> {
                val d = CompletableDeferred<Boolean>()
                waiter = d
                status = "Confirm in the system install screen"
                withContext(Dispatchers.IO) { commit(c, pk) }
                d.await()
            }
        }
    }

    /** Called on the main thread with the final result of an install. */
    fun finish(c: Context, ok: Boolean, msg: String) {
        cancelInstalling(c); windowBusy = null
        val p = pending; pending = null
        val by = if (ok && p != null) runCatching { c.packageManager.getInstallerPackageName(p.pkg) }.getOrNull() else null
        status = if (ok) "Installed ${p?.label.orEmpty()}" + (by?.let { " (installer: $it)" }.orEmpty()) else "Failed: ${msg.ifEmpty { "no message from the installer" }}"
        if (ok && p != null) {
            dropCache(c, p)
            if (p.drop) dropSource(c, p)
            recent.removeAll { it.pkg == p.pkg }
            recent.add(0, Rec(System.currentTimeMillis(), p.pkg, p.label, p.version))
            while (recent.size > 8) recent.removeAt(recent.lastIndex)
            sp(c).edit().putStringSet("inst_recent", recent.map { it.enc() }.toSet()).apply()
        }
        notify(c, if (ok) p?.label.orEmpty().let { l -> com.umutk.pulse.tr("Installed $l", "$l kuruldu") } else com.umutk.pulse.tr("Install failed", "Kurulum başarısız"), if (ok) p?.pkg.orEmpty() else msg, ok)
        if (ok && p?.xposed == true) notifyModule(c, p.label)
        outcome = Outcome(p?.pkg.orEmpty(), ok, msg)
        waiter?.complete(ok)
        waiter = null
    }

    /** Removes the install source only when Pulse made the copy: a file in the cache or in Downloads. Content picks have no path and are kept. */
    fun dropSource(c: Context, pk: Picked) {
        val src = pk.src?.let { File(it).canonicalFile } ?: return
        val dl = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).path).canonicalFile
        val cache = c.cacheDir.canonicalFile
        if (src.path.startsWith(cache.path + File.separator) || src.path.startsWith(dl.path + File.separator)) src.delete()
    }

    @SuppressLint("MissingPermission")
    /** A module installed: the notification opens LSPosed so it can be turned on. */
    private fun notifyModule(c: Context, label: String) {
        val i = lsposedIntent(c) ?: return
        if (android.os.Build.VERSION.SDK_INT >= 26) c.getSystemService(NotificationManager::class.java).createNotificationChannel(com.umutk.pulse.QuietChannel(CH, com.umutk.pulse.tr("Installer", "Yükleyici"), NotificationManager.IMPORTANCE_DEFAULT)) else Unit
        val open = PendingIntent.getActivity(c, 1, i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(c, CH).setSmallIcon(com.umutk.pulse.R.drawable.ic_notif_download_done)
            .setContentTitle(com.umutk.pulse.tr("$label installed", "$label kuruldu")).setContentText(com.umutk.pulse.tr("Turn it on in LSPosed", "LSPosed içinde aç")).setAutoCancel(true)
            .setContentIntent(open).addAction(0, com.umutk.pulse.tr("Open LSPosed", "LSPosed'i aç"), open).build()
        NotificationManagerCompat.from(c).notify(NOTE_ID + 1, n)
    }

    /** Ongoing "Installing" notification while a window install runs; [finish] swaps it for the result. */
    private fun notifyInstalling(c: Context, label: String) {
        quietChannel(c)
        val n = NotificationCompat.Builder(c, CH_QUIET).setSmallIcon(com.umutk.pulse.R.drawable.ic_notif_download)
            .setContentTitle(com.umutk.pulse.tr("Installing", "Kuruluyor")).setContentText(label).setOngoing(true).setOnlyAlertOnce(true).setSilent(true)
            .setProgress(0, 0, true)
            // a tap opens Pulse's downloads
            .setContentIntent(android.app.PendingIntent.getActivity(c, ID_BUSY, android.content.Intent(c, com.umutk.pulse.MainActivity::class.java).putExtra("downloads", true)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP), android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT))
            .build()
        NotificationManagerCompat.from(c).notify(ID_BUSY, n)
    }

    private fun cancelInstalling(c: Context) = NotificationManagerCompat.from(c).cancel(ID_BUSY)

    /** The result, silent; a success clears itself 3 seconds later. */
    private fun notify(c: Context, title: String, text: String, ok: Boolean = false) {
        quietChannel(c)
        // a success drops in from the top (a high-importance channel with no sound or vibration), says "Installed <app>" and goes by itself; a failure stays quietly
        if (ok && android.os.Build.VERSION.SDK_INT >= 26) c.getSystemService(NotificationManager::class.java).createNotificationChannel(com.umutk.pulse.QuietChannel("installer_done", com.umutk.pulse.tr("Installed", "Kurulanlar"), NotificationManager.IMPORTANCE_HIGH).apply { setSound(null, null); enableVibration(false) })
        val b = NotificationCompat.Builder(c, if (ok) "installer_done" else CH_QUIET).setSmallIcon(com.umutk.pulse.R.drawable.ic_notif_download_done)
            .setContentTitle(title).setContentText(text).setAutoCancel(true).setSilent(true).setPriority(if (ok) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_LOW)
        if (ok) b.setTimeoutAfter(4000)
        NotificationManagerCompat.from(c).notify(NOTE_ID, b.build())
    }
}

/** Foreground service for the "background" install mode: runs the queued installs and posts each result as a notification. */
class InstallService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (android.os.Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java).createNotificationChannel(com.umutk.pulse.QuietChannel(CH_INST, com.umutk.pulse.tr("Installs", "Kurulumlar"), NotificationManager.IMPORTANCE_LOW)) else Unit
        val n = NotificationCompat.Builder(this, CH_INST).setSmallIcon(com.umutk.pulse.R.drawable.ic_notif_download)
            .setContentTitle(com.umutk.pulse.tr("Installing", "Kuruluyor")).setContentText(Installer.windowBusy).setProgress(0, 0, Installer.windowBusy != null).setSilent(true).setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(ID_INST, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(ID_INST, n)
        lastStart = startId
        // one runner takes the queue one package at a time; a batch added while it runs joins the queue instead of starting a second runner
        if (worker?.isActive == true) return START_NOT_STICKY
        worker = scope.launch {
            // root not checked yet in this process (the installer opened on its own): checked first, so root installs are not sent to the system screen
            if (com.umutk.pulse.Shell.root == null) withContext(Dispatchers.IO) { runCatching { com.umutk.pulse.Shell.detectRoot() } }
            val ticker = launch { while (true) { showProgress(); kotlinx.coroutines.delay(700) } }
            try {
                while (true) {
                    val pk = synchronized(Installer.bgQueue) { if (Installer.bgQueue.isEmpty()) null else Installer.bgQueue.removeAt(0) } ?: break
                    val p = Installer.cur
                    InstallProgress.begin(pk.label)
                    // one failed package (a big bundle that ran out of space, a refused signature) no longer ends the rest of the batch
                    try { Installer.run(this@InstallService, pk, Installer.engine(p), p.down, p.user, true, dex = p.dex, drop = p.dropSrc) }
                    catch (e: Throwable) { if (e is kotlinx.coroutines.CancellationException) throw e; Installer.pending = pk; Installer.finish(this@InstallService, false, e.message ?: e.javaClass.simpleName) }
                    InstallProgress.step()
                }
                // a hidden window's install (ten minutes at most, for a system screen nobody answered)
                var n = 0; while (Installer.windowBusy != null && n++ < 1200) kotlinx.coroutines.delay(500)
            } finally {
                ticker.cancel()
                InstallProgress.reset()
                // a start that came in after the last package keeps the service (its own runner starts then)
                stopSelf(lastStart)
            }
        }
        return START_NOT_STICKY
    }

    private var worker: kotlinx.coroutines.Job? = null
    private var lastStart = 0

    /** The ongoing notification with the bar of the whole batch: "2 / 5 · App name". */
    private fun showProgress() {
        val pr = InstallProgress
        if (pr.total <= 0) return
        val n = NotificationCompat.Builder(this, CH_INST).setSmallIcon(com.umutk.pulse.R.drawable.ic_notif_download)
            .setContentTitle(com.umutk.pulse.tr("Installing ${minOf(pr.done + 1, pr.total)} / ${pr.total}", "Kuruluyor ${minOf(pr.done + 1, pr.total)} / ${pr.total}"))
            .setContentText(pr.label).setOngoing(true).setOnlyAlertOnce(true).setSilent(true)
            .setProgress(1000, (pr.fraction * 1000).toInt(), false).build()
        runCatching { NotificationManagerCompat.from(this).notify(ID_INST, n) }
    }

    override fun onDestroy() { scope.cancel(); InstallProgress.reset(); super.onDestroy() }
}

/** Gets the result of a PackageInstaller session: starts the system confirm screen when it asks, else reports the result. */
class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            @Suppress("DEPRECATION")
            val confirm = i.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
            confirm?.let { c.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            return
        }
        Installer.finish(c, st == PackageInstaller.STATUS_SUCCESS, i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty())
    }
}

/** Users and profiles from UserManager, through reflection because the method is not public on every SDK. The id is the UserHandle hash (shortcut: no public id getter, check with a second user). 0 alone when unreadable. */
fun userIds(c: Context): List<Int> {
    val ids = runCatching {
        val um = c.getSystemService(UserManager::class.java)
        (UserManager::class.java.getMethod("getUserProfiles").invoke(um) as List<*>).map { it.hashCode() }
    }.getOrDefault(emptyList())
    return (listOf(0) + ids).distinct().sorted()
}

/** Ticks for the splits of an APKS, APKM or XAPK; the base is always on. */
@Composable
fun SplitList(pk: Picked) {
    if (pk.type !in listOf("APKS", "APKM", "XAPK") || pk.parts.size < 2) return
    Text("Splits", color = Look.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    pk.parts.forEachIndexed { i, f ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PCheck(i == 0 || f in pk.files, { pk.toggle(f) }, enabled = i > 0)
            Text(f.name, color = T.text, fontSize = 13.sp, maxLines = 1)
        }
    }
}

private val MIMES = arrayOf(APK_MIME, "application/zip", "application/octet-stream")
private class Dlg(val title: String, val text: String, val label: String, val go: () -> Unit)
private val MODES_LABEL = listOf("dialog", "background", "auto", "silent")
private val AUTH_LABEL = listOf("root" to "Root", "shizuku" to "Shizuku", "system" to "System", "none" to "None")

@Composable
fun InstallerPage() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf(listOf<Picked>()) }
    var sel by remember { mutableStateOf(setOf<Picked>()) }
    var busy by remember { mutableStateOf(false) }
    var dlg by remember { mutableStateOf<Dlg?>(null) }
    var win by remember { mutableStateOf<Picked?>(null) }
    var refused by remember { mutableStateOf(false) }
    val users = remember { userIds(ctx) }
    val prof = Installer.cur
    val eng = Installer.engine(prof)
    val mode = Installer.modeOf(prof, eng)
    val root = Shell.root == true

    // the uninstall dialog of the system returns here
    val deleter = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        Installer.delWait?.complete(Unit); Installer.delWait = null
    }

    suspend fun uninstall(pkg: String, e: String, user: Int): Boolean {
        if (e == "root" || e == "shizuku") return withContext(Dispatchers.IO) { Shell.run("pm uninstall --user $user $pkg") }.contains("Success")
        val d = CompletableDeferred<Unit>()
        Installer.delWait = d
        deleter.launch(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")))
        d.await()
        return withContext(Dispatchers.IO) { Installer.installedCode(ctx, pkg) } == null
    }

    fun installAll(items: List<Picked>, uninst: Boolean, forceDown: Boolean = false) {
        scope.launch {
            busy = true
            if (Shell.root == null) withContext(Dispatchers.IO) { runCatching { Shell.detectRoot() } }
            val p = Installer.cur
            val e = Installer.engine(p)
            val m = Installer.modeOf(p, e)
            if (m != p.mode) Installer.status = "Silent needs root; using the system installer"
            // root installs run in the install service, so leaving the window does not stop them
            if ((m == "background" || e == "root") && !uninst) {
                Installer.startBackground(ctx, items); win = null; busy = false
                return@launch
            }
            InstallProgress.add(items.size)
            for (pk in items) {
                InstallProgress.begin(pk.label)
                try {
                    if (uninst && pk.mismatch && !uninstall(pk.pkg, e, p.user)) { Installer.status = "Not uninstalled: ${pk.pkg}"; InstallProgress.step(); continue }
                    Installer.run(ctx, pk, e, p.down || forceDown, p.user, m == "background", dex = p.dex, drop = p.dropSrc)
                    refused = Installer.status.contains("DOWNGRADE", ignoreCase = true)
                } catch (ex: Throwable) { if (ex is kotlinx.coroutines.CancellationException) { InstallProgress.reset(); throw ex }; Installer.pending = pk; Installer.finish(ctx, false, ex.message ?: ex.javaClass.simpleName) }
                InstallProgress.step()
            }
            // a refused downgrade keeps the window open so the restore option can be used
            if (!refused) win = null
            busy = false
        }
    }

    // root only: back up the data folder, remove the app keeping its data, install the APK, copy the data back
    fun removeRestore(pk: Picked) {
        scope.launch {
            busy = true
            val u = Installer.cur.user
            val data = "/data/user/$u/${pk.pkg}"
            val bak = "${ctx.filesDir.path}/restore/${pk.pkg}"
            Installer.status = "Backing up the app data"
            val b = withContext(Dispatchers.IO) { Shell.run("rm -rf '$bak' && mkdir -p '$bak' && cp -a '$data/.' '$bak/' && echo OK") }
            if (!b.contains("OK")) { Installer.status = "Backup failed, nothing was removed: ${b.trim()}"; busy = false; return@launch }
            Installer.status = "Removing the app, keeping its data"
            val r = withContext(Dispatchers.IO) { Shell.run("pm uninstall -k --user $u ${pk.pkg}") }
            if (!r.contains("Success")) { Installer.status = "Remove failed: ${r.trim()}"; busy = false; return@launch }
            Installer.status = "Installing the APK"
            if (!Installer.run(ctx, pk, "root", true, u, false, drop = Installer.cur.dropSrc)) {
                Installer.status = "Install failed; the data backup is kept in $bak"; busy = false; return@launch
            }
            Installer.status = "Restoring the app data"
            val rs = withContext(Dispatchers.IO) {
                Shell.run("U=\$(stat -c %u:%g '$data') && cp -a '$bak/.' '$data/' && chown -R \$U '$data' && { restorecon -R '$data' 2>/dev/null; rm -rf '$bak'; echo OK; }")
            }
            Installer.status = if (rs.contains("OK")) "Installed ${pk.label} and restored its data" else "Restore failed; the backup is kept in $bak"
            win = null
            busy = false
        }
    }

    // the blacklist, the signature gate and the ask-first step; a single package opens the install window
    fun start(all: List<Picked>) {
        if (busy || all.isEmpty()) return
        val black = all.filter { it.pkg in Installer.black }
        if (black.isNotEmpty()) Installer.status = "Blacklisted, not installed: ${black.joinToString { it.pkg }}"
        val items = all - black.toSet()
        if (items.isEmpty()) return
        val p = Installer.cur
        if (items.size == 1 && (items[0].type == "APK" || p.ask || items[0].mismatch || items[0].kind() == "Downgrade")) {
            refused = false; win = items[0]; return
        }
        // with root and "keep data" the root install replaces a differently signed app itself, keeping its data: no uninstall step
        val bad = if (Shell.root == true && Installer.keepData(ctx)) emptyList() else items.filter { it.mismatch }
        if (bad.isNotEmpty() && !p.uninst) Installer.status = "Signature differs: ${bad.joinToString { it.pkg }}. Turn on uninstall on mismatch in the profile to replace it."
        val go = if (bad.isEmpty() || !p.uninst) items - bad.toSet() else items
        if (go.isEmpty()) return
        when {
            bad.isNotEmpty() && p.uninst -> dlg = Dlg("Uninstall first?",
                "The signature of ${bad.joinToString { it.pkg }} differs from the installed app, so it cannot be installed over it. Uninstalling deletes the app's data.",
                "Uninstall and install") { installAll(go, true) }
            p.ask -> dlg = Dlg("Install", "Install ${go.joinToString { it.label }}?", "Install") { installAll(go, false) }
            else -> installAll(go, false)
        }
    }

    // [go]: the files were chosen to install now (the device list), so the install starts as soon as they are read
    fun loadUris(uris: List<Uri>, go: Boolean = false) {
        if (uris.isNotEmpty() && !busy) scope.launch {
            busy = true
            val (items, bad) = withContext(Dispatchers.IO) { Installer.inspectAll(ctx, uris) }
            list = items
            sel = items.filter { !it.mismatch && it.pkg !in Installer.black }.toSet()
            Installer.status = if (bad.isEmpty()) "" else "Could not read: $bad"
            busy = false
            if (go || (Installer.cur.mode == "auto" && uris.size == 1)) start(items)
        }
    }
    // the APK files on the phone: read when the page opens (only the folders are walked again, files read before are remembered)
    val storageOk = remember { mutableStateOf(com.umutk.pulse.Compat.isStorageManager()) }
    androidx.compose.runtime.LaunchedEffect(Unit) { if (storageOk.value) ApkScan.scan(ctx) }
    // after an install the device list reads the installed versions again: an update that went in leaves the top
    androidx.compose.runtime.LaunchedEffect(Installer.outcome) { if (Installer.outcome != null) ApkScan.refreshInstalled(ctx) }
    // back from the all-files access screen: the list is read when access was given there
    val life = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(life) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME && !storageOk.value && com.umutk.pulse.Compat.isStorageManager()) { storageOk.value = true; scope.launch { ApkScan.scan(ctx) } }
        }
        life.lifecycle.addObserver(obs)
        onDispose { life.lifecycle.removeObserver(obs) }
    }
    val picker = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenMultipleDocuments()) { uris -> loadUris(uris) }
    // several APKs picked in Files arrive here as paths: they are read like a pick, and shown as one multi install
    androidx.compose.runtime.LaunchedEffect(Unit) {
        val ps = InstallerPreload.paths
        if (ps.isNotEmpty()) { InstallerPreload.paths = emptyList(); loadUris(ps.map { Uri.fromFile(java.io.File(it)) }) }
    }

    val openTool = LocalOpenTool.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // the settings gear sits in the page corner: installer settings are reached from here too, not only from the menu
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PHead("Installer")
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(40.dp).clickable { openTool("installer_settings") }, contentAlignment = Alignment.Center) { PIcon("settings", T.text, 22.dp) }
        }
        PCard {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PButton("Pick files", icon = Icons.Outlined.FolderOpen) { picker.launch(MIMES) }
                if (list.isNotEmpty()) {
                    PButton("All") { sel = list.toSet() }
                    PButton("None") { sel = emptySet() }
                    PButton("Install selected (${list.count { it in sel }})") { start(list.filter { it in sel }) }
                }
            }
            if (Installer.status.isNotEmpty()) Text(Installer.status, color = Look.accent, fontSize = 13.sp)
            InstallBars()
        }
        DeviceApks(storageOk.value, busy) { files -> loadUris(files.map { Uri.fromFile(it) }, go = true) }
        if (list.size >= 2) MultiInstallHeader(list)
        list.forEach { pk ->
            PCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PCheck(pk in sel, { sel = if (pk in sel) sel - pk else sel + pk })
                    PIcon("extract", Look.accent, 28.dp)
                    Column(Modifier.weight(1f)) {
                        Text(pk.label, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(pk.pkg, color = T.sub, fontSize = 12.sp)
                    }
                }
                Text("${pk.type} / ${pk.version} (${pk.code}) / ${pk.files.size} part(s) / SDK ${pk.minSdk}-${pk.targetSdk}", color = T.sub, fontSize = 12.sp)
                Text("Installed: ${pk.installedCode?.let { "code $it" } ?: "no"}", color = T.sub, fontSize = 12.sp)
                Text("SHA-256 ${pk.sigShort}", color = T.sub, fontSize = 12.sp)
                if (pk.mismatch) Text("Signature differs from the installed app", color = Color(0xFFC42B1C), fontSize = 13.sp)
                val ic = pk.installedCode
                if (ic != null && pk.code < ic) Text("Older than the installed version", color = T.sub, fontSize = 13.sp)
                SplitList(pk)
                PButton("Install") { start(listOf(pk)) }
            }
        }
        if (Installer.recent.isNotEmpty()) PCard {
            Text("Recent", color = Look.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Installer.recent.forEach { r ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppIcon(r.pkg, 28.dp)
                    Column(Modifier.weight(1f)) {
                        Text(r.label, color = T.text, fontSize = 14.sp, maxLines = 1)
                        Text("${r.pkg} ${r.ver}", color = T.sub, fontSize = 12.sp, maxLines = 1)
                    }
                    Text(DateFormat.getDateInstance().format(Date(r.time)), color = T.sub, fontSize = 12.sp)
                }
            }
        }
        PCard {
            Text("Profile", color = Look.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Installer.profiles.forEach { x -> PChip(x.name == prof.name, x.name) { Installer.setActive(ctx, x.name) } }
            }
            Text("Install mode", color = T.sub, fontSize = 12.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MODES_LABEL.forEach { m -> PChip(prof.mode == m, m.replaceFirstChar { it.uppercase() }) { Installer.edit(ctx) { it.copy(mode = m) } } }
            }
            if (mode != prof.mode) Text("Silent needs root; this profile installs with the system dialog", color = T.sub, fontSize = 12.sp)
            Text("Authorizer", color = T.sub, fontSize = 12.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AUTH_LABEL.forEach { (a, label) -> PChip(prof.auth == a, label) { Installer.edit(ctx) { it.copy(auth = a) } } }
            }
            Text(if (root) "Root: available" else "Root: not available", color = T.sub, fontSize = 12.sp)
            Row(Modifier.clickable { Shell.askShizuku(ctx) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PIcon("power", T.sub, 16.dp)
                Text(when (Shell.shizuku) { 2 -> "Shizuku: running, granted"; 1 -> "Shizuku: running, not granted"; else -> "Shizuku: not running" }, color = T.sub, fontSize = 12.sp)
            }
            if (prof.auth == "root" && eng != "root") Text("Root is not available, the system installer is used", color = T.sub, fontSize = 12.sp)
            if (prof.auth == "shizuku" && eng != "shizuku") Text("Shizuku is not granted, the system installer is used", color = T.sub, fontSize = 12.sp)
            Text("Allow downgrade", color = T.sub, fontSize = 12.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PChip(prof.down, "On") { Installer.edit(ctx) { it.copy(down = true) } }
                PChip(!prof.down, "Off") { Installer.edit(ctx) { it.copy(down = false) } }
            }
            Text("Uninstall on signature mismatch (deletes app data, asked first)", color = T.sub, fontSize = 12.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PChip(prof.uninst, "On") { Installer.edit(ctx) { it.copy(uninst = true) } }
                PChip(!prof.uninst, "Off") { Installer.edit(ctx) { it.copy(uninst = false) } }
            }
            Text("Ask before installing", color = T.sub, fontSize = 12.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PChip(prof.ask, "On") { Installer.edit(ctx) { it.copy(ask = true) } }
                PChip(!prof.ask, "Off") { Installer.edit(ctx) { it.copy(ask = false) } }
            }
            Text("Target user (root installs; system sessions go to the current user)", color = T.sub, fontSize = 12.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                users.forEach { u -> PChip(prof.user == u, "User $u") { Installer.edit(ctx) { it.copy(user = u) } } }
            }
            Text("Dexopt (root only)", color = T.sub, fontSize = 12.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PChip(prof.dex, "On") { Installer.edit(ctx) { it.copy(dex = true) } }
                PChip(!prof.dex, "Off") { Installer.edit(ctx) { it.copy(dex = false) } }
            }
            if (prof.dex && eng != "root") Text("Dexopt needs root; the system installer does not take it, so it is skipped", color = T.sub, fontSize = 12.sp)
            Text("Delete the install source after success (only copies Pulse made in the cache or Downloads)", color = T.sub, fontSize = 12.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PChip(prof.dropSrc, "On") { Installer.edit(ctx) { it.copy(dropSrc = true) } }
                PChip(!prof.dropSrc, "Off") { Installer.edit(ctx) { it.copy(dropSrc = false) } }
            }
            Text("Install on open (New or Upgrade only, in the install window)", color = T.sub, fontSize = 12.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PChip(prof.auto, "On") { Installer.edit(ctx) { it.copy(auto = true) } }
                PChip(!prof.auto, "Off") { Installer.edit(ctx) { it.copy(auto = false) } }
            }
        }
        PCard {
            Text("Blacklist", color = Look.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            var name by remember { mutableStateOf("") }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PField(name, { name = it.trim() }, "package name", Modifier.weight(1f))
                PButton("Add") { Installer.addBlack(ctx, name); name = "" }
            }
            Installer.black.forEach { pkg ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(pkg, color = T.text, fontSize = 13.sp, maxLines = 1, modifier = Modifier.weight(1f))
                    PIcon("delete", T.sub, 20.dp, Modifier.clickable { Installer.removeBlack(ctx, pkg) })
                }
            }
        }
    }

    // the installer's own look (Settings > Installer) for its window and confirm boxes
    CompositionLocalProvider(LocalWindowLook provides installLook()) {
        win?.let { w ->
            // a single APK opens the same floating window as an APK opened from outside; bundles keep this dialog (it lists the splits)
            val single = if (w.type == "APK") w.parts.firstOrNull()?.takeIf { it.isFile } else null
            if (single != null) Box(Modifier.fillMaxSize()) { com.umutk.pulse.features.InstallWindow(single, null) { win = null } }
            else InstallWindow(w, root = root, refused = refused, uninstOk = prof.uninst, busy = busy,
                onInstall = { win = null; installAll(listOf(w), false) },
                onDowngrade = { installAll(listOf(w), false, forceDown = true) },
                onRestore = { removeRestore(w) },
                onUninstall = { win = null; installAll(listOf(w), true) },
                onCancel = { win = null })
        }
        dlg?.let { d -> PDialog(d.title, d.text, d.label, onConfirm = { dlg = null; d.go() }, onDismiss = { dlg = null }) }
    }
}

/** The install window: icon, name, package, version, status chip and the actions that fit the status. */
@Composable
private fun InstallWindow(
    pk: Picked, root: Boolean, refused: Boolean, uninstOk: Boolean, busy: Boolean,
    onInstall: () -> Unit, onDowngrade: () -> Unit, onRestore: () -> Unit, onUninstall: () -> Unit, onCancel: () -> Unit,
) {
    val t = LocalWindowLook.current
    val kind = pk.kind()
    val chip = when (kind) {
        "Signature differs" -> Color(0xFFC42B1C)
        "Downgrade" -> Color(0xFFCA5010)
        "Identical" -> t.sub
        else -> Look.accent
    }
    val ic = pk.icon
    // Windows looks: the title bar holds one line, so the header moves into the body
    val winLook = t.id in winButtonLooks
    val winTitle: @Composable () -> Unit = { Text(pk.label) }
    val header: @Composable () -> Unit = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (ic != null) Image(ic.asImageBitmap(), null, Modifier.size(72.dp)) else PIcon("extract", Look.accent, 56.dp)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(pk.label, color = t.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.background(Color(0xFF3DDC84), RoundedCornerShape(4.dp)).padding(horizontal = 5.dp, vertical = 1.dp)) {
                        Text("Android", color = Color(0xFF073D1E), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(pk.pkg, color = t.sub, fontSize = 12.sp)
                Text("Version: ${pk.version} (${pk.code})", color = t.sub, fontSize = 12.sp)
                Box(Modifier.padding(top = 6.dp).background(chip, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 3.dp)) {
                    Text(kind, color = Color.White, fontSize = 12.sp)
                }
            }
    }
    WinAlert(onDismissRequest = onCancel,
        title = if (winLook) winTitle else header,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (winLook) header()
                if (pk.mismatch) Text(
                    "The signature differs from the installed app, so it cannot be installed over it. " +
                        (if (root) "Remove and restore data deletes the app and copies its data back. The data may not work with the new signature."
                        else if (uninstOk) "Uninstalling deletes the app's data."
                        else "Turn on uninstall on mismatch in the profile to replace it."),
                    color = t.sub, fontSize = 13.sp)
                if (refused) Text("The downgrade was refused by the system. Remove and restore data is risky: the app is removed, the older APK is installed and the data is copied back. If a step fails, the backup stays on the device.",
                    color = Color(0xFFC42B1C), fontSize = 13.sp)
                Text("SHA-256 ${pk.sigShort}", color = t.sub, fontSize = 12.sp)
            }
        },
        confirmButton = {
            if (busy) Text("Working...", color = t.sub, fontSize = 13.sp)
            else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!pk.mismatch) when (kind) {
                    "Downgrade" -> InstButton("Downgrade", onClick = onDowngrade)
                    "Identical" -> InstButton("Reinstall", onClick = onInstall)
                    else -> InstButton("Install", onClick = onInstall)
                }
                if (kind == "Downgrade" && refused && root) InstButton("Remove and restore data", danger = true, onClick = onRestore)
                if (pk.mismatch && root) InstButton("Remove and restore data", danger = true, onClick = onRestore)
                if (pk.mismatch && !root && uninstOk) InstButton("Uninstall and install", danger = true, onClick = onUninstall)
            }
        },
        dismissButton = { InstButton("Cancel", onClick = onCancel) },
    )
}

/** A button of the install window in the look of the window: the Windows push buttons in the Windows looks, a plain text button in Material, AMOLED and the others (the app's own look can be another one). */
@Composable
private fun InstButton(text: String, danger: Boolean = false, onClick: () -> Unit) {
    val t = LocalWindowLook.current
    if (t.id in winButtonLooks) PButton(text, danger = danger, onClick = onClick)
    else androidx.compose.material3.TextButton(onClick) { Text(text, color = if (danger) Color(0xFFC42B1C) else t.accent, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
}


/** APK paths another page hands to the installer (several files picked in Files), read once when the installer opens. */
object InstallerPreload { @Volatile var paths: List<String> = emptyList() }

/** The icon of an APK that is not installed yet, read from the file itself. */
private fun apkIcon(ctx: Context, f: java.io.File): android.graphics.Bitmap? = runCatching {
    val pm = ctx.packageManager
    val info = pm.getPackageArchiveInfo(f.path, 0)?.applicationInfo ?: return@runCatching null
    info.sourceDir = f.path; info.publicSourceDir = f.path
    info.loadIcon(pm).toBitmap(160, 160)
}.getOrNull()

/** Several apps at once: their icons lie on each other, a little turned, where a single app would show its one icon; the title says Multi install. */
@Composable
private fun MultiInstallHeader(list: List<Picked>) {
    val ctx = LocalContext.current
    val icons = remember(list) { list.take(6).map { pk -> pk to (pk.files.firstOrNull()?.let { apkIcon(ctx, it) }) } }
    PCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                icons.forEachIndexed { i, (pk, bmp) ->
                    val t = i - (icons.size - 1) / 2f
                    Box(Modifier.offset(x = (t * 13).dp, y = (if (i % 2 == 0) -4 else 5).dp).rotate(t * 9f).size(46.dp).clip(RoundedCornerShape(11.dp)).background(T.panel).border(1.dp, T.line, RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) {
                        if (bmp != null) androidx.compose.foundation.Image(bmp.asImageBitmap(), null, Modifier.fillMaxSize())
                        else AppIcon(pk.pkg, 40.dp)
                    }
                }
            }
            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                Text("Multi install", color = T.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text("${list.size} apps", color = T.sub, fontSize = 13.sp)
            }
        }
    }
}

/** The bars of the installer page: the picked files being read, then the batch being installed (count, app name, percent). */
@Composable
private fun InstallBars() {
    val pr = InstallProgress
    if (pr.reading) {
        Text(com.umutk.pulse.tr("Reading ${minOf(pr.readDone + 1, pr.readTotal)} / ${pr.readTotal}", "Okunuyor ${minOf(pr.readDone + 1, pr.readTotal)} / ${pr.readTotal}") +
            (if (pr.readName.isNotEmpty()) " · ${pr.readName}" else ""), color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        com.umutk.pulse.PProgress(pr.readFraction)
    }
    if (pr.running) {
        Text(com.umutk.pulse.tr("Installing ${minOf(pr.done + 1, pr.total)} / ${pr.total}", "Kuruluyor ${minOf(pr.done + 1, pr.total)} / ${pr.total}") +
            (if (pr.label.isNotEmpty()) " · ${pr.label}" else "") + "  ${(pr.fraction * 100).toInt()}%", color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        com.umutk.pulse.PProgress(pr.fraction)
    }
}

/** Upgrade, New, Identical, Downgrade in the words the device list shows. */
private fun kindWord(kind: String) = when (kind) {
    "Upgrade" -> com.umutk.pulse.tr("Update", "Güncelleme")
    "New" -> com.umutk.pulse.tr("New", "Yeni")
    "Identical" -> com.umutk.pulse.tr("Installed", "Kurulu")
    else -> com.umutk.pulse.tr("Older", "Eski")
}

/**
 * The APK files on the phone, at the top of the installer: updates of installed apps first, then new apps. Each row has a tick and its own
 * install button; "Update all" installs every update, the other button the ticked ones, all through the same multi install as picked files.
 */
@Composable
private fun DeviceApks(storageOk: Boolean, busy: Boolean, install: (List<File>) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val items = ApkScan.items
    var sel by remember { mutableStateOf(setOf<String>()) }
    var all by remember { mutableStateOf(false) }
    val off = busy || InstallProgress.running
    PCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(com.umutk.pulse.tr("On this device", "Bu cihazda"), color = Look.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (items.isNotEmpty()) Text("  ${items.size}", color = T.sub, fontSize = 13.sp)
            Spacer(Modifier.weight(1f))
            if (storageOk && !ApkScan.scanning) Box(Modifier.size(36.dp).clickable { scope.launch { ApkScan.scan(ctx) } }, contentAlignment = Alignment.Center) { PIcon("convert", T.text, 20.dp) }
        }
        if (!storageOk) {
            Text(com.umutk.pulse.tr("Needs access to all files", "Tüm dosyalara erişim gerekli"), color = T.sub, fontSize = 13.sp)
            PButton(com.umutk.pulse.tr("Allow", "İzin ver")) {
                runCatching {
                    ctx.startActivity(if (Build.VERSION.SDK_INT >= 30) Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${ctx.packageName}"))
                        else Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
                }
            }
            return@PCard
        }
        if (ApkScan.scanning) com.umutk.pulse.PProgress(null)
        if (items.isEmpty()) {
            if (ApkScan.scanned && !ApkScan.scanning) Text(com.umutk.pulse.tr("No APK files found", "APK dosyası bulunamadı"), color = T.sub, fontSize = 13.sp)
            return@PCard
        }
        val updates = items.filter { it.kind == "Upgrade" && it.pkg !in Installer.black }
        // every update shows; the rest folds after a few rows
        val shown = if (all) items else items.take(maxOf(6, updates.size))
        shown.forEach { f ->
            val on = f.file.path in sel
            val up = f.kind == "Upgrade"
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(enabled = !off) { sel = if (on) sel - f.file.path else sel + f.file.path }.padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PCheck(on, { sel = if (on) sel - f.file.path else sel + f.file.path }, enabled = !off)
                val ic = f.icon
                if (ic != null) Image(ic.asImageBitmap(), null, Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))) else PIcon("apkPackage", T.sub, 30.dp)
                Column(Modifier.weight(1f)) {
                    Text(f.label, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    Text(listOf(f.version.ifEmpty { f.code.toString() }, f.file.extension.uppercase(), android.text.format.Formatter.formatShortFileSize(ctx, f.file.length())).joinToString(" · "),
                        color = T.sub, fontSize = 11.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
                Text(kindWord(f.kind), color = if (up) Look.accent else T.sub, fontSize = 12.sp, fontWeight = if (up) FontWeight.SemiBold else FontWeight.Normal)
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).clickable(enabled = !off) { install(listOf(f.file)) }, contentAlignment = Alignment.Center) {
                    PIcon("download", if (off) T.sub else Look.accent, 20.dp)
                }
            }
        }
        if (items.size > maxOf(6, updates.size)) PButton(if (all) com.umutk.pulse.tr("Show less", "Daha az") else com.umutk.pulse.tr("Show all (${items.size})", "Tümü (${items.size})"), compact = true) { all = !all }
        val picked = items.filter { it.file.path in sel }
        if (updates.isNotEmpty() || picked.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (updates.isNotEmpty()) PButton(com.umutk.pulse.tr("Update all (${updates.size})", "Hepsini güncelle (${updates.size})")) { if (!off) install(updates.map { it.file }) }
            if (picked.isNotEmpty()) PButton(com.umutk.pulse.tr("Install selected (${picked.size})", "Seçilenleri kur (${picked.size})")) { if (!off) { install(picked.map { it.file }); sel = emptySet() } }
        }
    }
}
