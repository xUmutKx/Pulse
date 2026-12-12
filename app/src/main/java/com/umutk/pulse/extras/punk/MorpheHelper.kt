// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Helper for Morphe (github.com/rushiranpise/helper-for-morphe): a separate app that fetches an app's original APK from APKMirror and
 * the other sites (it gets past their check for people itself) and hands the file back. Punk Store asks it with the helper's open
 * "download original APK" request, copies the file it returns and installs it through the usual queue (one notification, the
 * installer opens at 100%).
 */
object MorpheHelper {
    const val PKG = "dev.rushi.apkdownloadhelper"
    const val ACTION = "app.morphe.manager.action.DOWNLOAD_ORIGINAL_APK"
    const val RELEASES = "https://github.com/rushiranpise/helper-for-morphe/releases/latest"
    private const val X = "app.morphe.manager.extra."

    fun installed(c: Context): Boolean = runCatching { c.packageManager.getPackageInfo(PKG, 0); true }.getOrDefault(false)

    /** The request for [pkg] (any version; a split bundle is fine, Punk Store unpacks it). */
    fun request(c: Context, pkg: String, name: String): Intent = Intent(ACTION).setPackage(PKG)
        .putExtra(X + "PROTOCOL_VERSION", 1)
        .putExtra(X + "CALLER_PACKAGE", c.packageName)
        .putExtra(X + "PACKAGE_NAME", pkg)
        .putExtra(X + "APP_NAME", name)
        .putExtra(X + "SUPPORTED_ABIS", Build.SUPPORTED_ABIS)
        .putExtra(X + "ALLOW_SPLIT_ARCHIVE", true)
        .putExtra(X + "FALLBACK_WEB_URL", "https://www.apkmirror.com/?post_type=app_release&searchtype=app&s=" + Uri.encode(pkg))

    /** Copies the file the helper returned into the store's cache and gives back the queue item that installs it. */
    suspend fun take(c: Context, a: AppItem, pkg: String, data: Intent): AppItem? = withContext(Dispatchers.IO) {
        val uri = data.data ?: return@withContext null
        val realPkg = data.getStringExtra(X + "RESULT_PACKAGE_NAME")?.takeIf { it.isNotBlank() } ?: pkg
        val ver = data.getStringExtra(X + "RESULT_VERSION_NAME").orEmpty()
        val from = data.getStringExtra(X + "RESULT_SOURCE_NAME").orEmpty()
        val dir = File(c.cacheDir, "helper/$realPkg").apply { deleteRecursively(); mkdirs() }
        val out = File(dir, "helper-" + System.currentTimeMillis() + ".bin")
        c.contentResolver.openInputStream(uri)?.use { i -> out.outputStream().buffered(256 * 1024).use { o -> i.copyTo(o, 256 * 1024) } } ?: return@withContext null
        if (out.length() < 1024) { out.delete(); return@withContext null }
        a.copy(pkg = realPkg, source = "MORPHE", versionName = ver, versionCode = 0, apkSize = out.length(), apkSha256 = "",
            apkUrl = "file://" + out.absolutePath, extra = mapOf("via" to from))
    }
}
