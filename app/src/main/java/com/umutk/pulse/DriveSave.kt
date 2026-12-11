package com.umutk.pulse

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*
 * A backup (Pulse's zip, the contacts' .vcf) saved to Google Drive through the Drive app's own "Upload to Drive" window: no Google library, no sign-in in
 * Pulse and no size added to the APK. The Drive app has the account; Pulse only hands it the file. Without the Drive app the button is not shown.
 */
object DriveSave {
    private const val PKG = "com.google.android.apps.docs"

    fun ready(c: Context): Boolean = runCatching { c.packageManager.getPackageInfo(PKG, 0); true }.getOrDefault(false)

    /** "name-2026-12-11.ext": a new file each day, so an older one on Drive is not replaced. */
    fun dated(base: String, ext: String) = base + "-" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) + "." + ext

    /** Writes the file into the cache (call off the main thread); its address for [open]. */
    fun prepare(c: Context, name: String, write: (OutputStream) -> Unit): Uri {
        val dir = File(c.cacheDir, "drive").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val f = File(dir, name)
        f.outputStream().use(write)
        return androidx.core.content.FileProvider.getUriForFile(c, c.packageName + ".files", f)
    }

    /** Opens the Drive app's upload window with the file; false when it could not be opened. */
    fun open(c: Context, uri: Uri, mime: String, name: String): Boolean = runCatching {
        val i = Intent(Intent.ACTION_SEND).setType(mime).setPackage(PKG)
            .putExtra(Intent.EXTRA_STREAM, uri).putExtra(Intent.EXTRA_TITLE, name).putExtra(Intent.EXTRA_SUBJECT, name)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        i.clipData = ClipData.newRawUri(name, uri)
        c.startActivity(i); true
    }.getOrDefault(false)
}
