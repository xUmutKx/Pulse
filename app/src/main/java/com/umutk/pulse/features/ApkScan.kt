package com.umutk.pulse.features

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Environment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipFile

/** An app package file found on the phone's storage: an APK or a bundle (XAPK, APKS, APKM), with the app it holds. */
class FoundApk(val file: File, val label: String, val pkg: String, val version: String, val code: Long, val icon: Bitmap?) {
    /** The version code of the installed app, null when it is not installed; read again after every install. */
    var installed by mutableStateOf<Long?>(null)
    /** Upgrade, New, Identical or Downgrade, the same words as [Picked.kind]. */
    val kind: String get() = installed?.let { when { code > it -> "Upgrade"; code == it -> "Identical"; else -> "Downgrade" } } ?: "New"
}

/**
 * The APK files on the phone's storage for the installer page: updates of installed apps first, then new apps, then the ones that are
 * already installed. A file read once is remembered by its path, size and time, so opening the installer again only walks the folders.
 */
object ApkScan {
    var items by mutableStateOf<List<FoundApk>>(emptyList())
    var scanning by mutableStateOf(false)
    var scanned by mutableStateOf(false)
    private val memo = HashMap<String, FoundApk?>()
    private val EXT = setOf("apk", "xapk", "apks", "apkm")
    private const val MAX = 400

    suspend fun scan(c: Context) {
        if (scanning) return
        scanning = true
        try {
            items = withContext(Dispatchers.IO) { sorted(find(c)) }
            scanned = true
        } finally { scanning = false }
    }

    /** After an install: the installed versions are read again, so an update that went in moves down. */
    suspend fun refreshInstalled(c: Context) {
        val now = items
        if (now.isEmpty()) return
        withContext(Dispatchers.IO) { now.forEach { it.installed = Installer.installedCode(c, it.pkg) } }
        items = sorted(now)
    }

    private fun sorted(l: List<FoundApk>) = l.sortedWith(compareBy<FoundApk> { Installer.rank(it.kind) }.thenByDescending { it.file.lastModified() })

    private fun find(c: Context): List<FoundApk> {
        val root = Environment.getExternalStorageDirectory()
        // other apps' private folders and hidden folders (caches, thumbnails, trash) hold no APK the user put there
        val skip = setOf(File(root, "Android/data").path, File(root, "Android/obb").path)
        val files = root.walkTopDown().maxDepth(7)
            .onEnter { d -> d == root || (!d.name.startsWith(".") && d.path !in skip) }
            .filter { it.isFile && it.extension.lowercase() in EXT && it.length() > 0 }
            .take(MAX).toList()
        val seen = HashSet<String>()
        return files.mapNotNull { f ->
            val key = "${f.path}|${f.length()}|${f.lastModified()}"
            val got = if (synchronized(memo) { memo.containsKey(key) }) synchronized(memo) { memo[key] }
                else runCatching { read(c, f) }.getOrNull().also { r -> synchronized(memo) { memo[key] = r } }
            got?.also { it.installed = Installer.installedCode(c, it.pkg) }
        }
            // the same version of one app saved twice shows once (the newest file)
            .sortedByDescending { it.file.lastModified() }.filter { seen.add("${it.pkg}|${it.code}") }
    }

    private fun read(c: Context, f: File): FoundApk? = when (f.extension.lowercase()) {
        "apk" -> fromApk(c, f, f)
        else -> fromBundle(c, f)
    }

    private fun fromApk(c: Context, apk: File, shown: File, label: String? = null, icon: Bitmap? = null): FoundApk? {
        val pm = c.packageManager
        val info = pm.getPackageArchiveInfo(apk.path, 0) ?: return null
        val app = info.applicationInfo
        app?.sourceDir = apk.path; app?.publicSourceDir = apk.path
        val name = label ?: app?.loadLabel(pm)?.toString() ?: info.packageName
        val ic = icon ?: runCatching { app?.loadIcon(pm)?.toBitmap(72, 72) }.getOrNull()
        return FoundApk(shown, name, info.packageName, info.versionName.orEmpty(), com.umutk.pulse.Compat.longVersion(info), ic)
    }

    /** A bundle: its manifest.json (XAPK) or info.json (APKM) when it has one, otherwise its base APK read from a short-lived copy. */
    private fun fromBundle(c: Context, f: File): FoundApk? = ZipFile(f).use { z ->
        val icon = (z.getEntry("icon.png") ?: z.getEntry("icon.webp"))?.let { e -> runCatching {
            z.getInputStream(e).use { BitmapFactory.decodeStream(it) }?.let { b -> Bitmap.createScaledBitmap(b, 72, 72, true) }
        }.getOrNull() }
        z.getEntry("manifest.json")?.let { e ->
            runCatching {
                val j = org.json.JSONObject(z.getInputStream(e).bufferedReader().readText())
                val pkg = j.optString("package_name")
                if (pkg.isNotEmpty()) return@use FoundApk(f, j.optString("name", pkg), pkg, j.optString("version_name"), j.optString("version_code").toLongOrNull() ?: j.optLong("version_code"), icon)
            }
        }
        z.getEntry("info.json")?.let { e ->
            runCatching {
                val j = org.json.JSONObject(z.getInputStream(e).bufferedReader().readText())
                val pkg = j.optString("pname")
                if (pkg.isNotEmpty()) return@use FoundApk(f, j.optString("app_name", pkg), pkg, j.optString("release_version", j.optString("versionname")),
                    j.optString("versioncode").toLongOrNull() ?: j.optLong("versioncode"), icon)
            }
        }
        // a Play bundle: base.apk, or the one APK that is not a split
        val apks = z.entries().asSequence().filter { !it.isDirectory && it.name.endsWith(".apk", true) }.toList()
        val base = apks.firstOrNull { it.name.substringAfterLast('/') == "base.apk" }
            ?: apks.filterNot { val n = it.name.substringAfterLast('/'); n.startsWith("split_") || n.startsWith("config.") }.maxByOrNull { it.size }
            ?: return@use null
        val tmp = File(c.cacheDir, "apkscan/one.apk").apply { parentFile?.mkdirs() }
        try {
            z.getInputStream(base).use { i -> tmp.outputStream().use { i.copyTo(it, 1 shl 20) } }
            fromApk(c, tmp, f, icon = icon)?.let { FoundApk(f, it.label, it.pkg, it.version, it.code, it.icon) }
        } finally { tmp.delete() }
    }
}
