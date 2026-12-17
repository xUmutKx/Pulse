package com.umutk.pulse

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.Signature
import android.os.Build
import android.os.Environment
import android.provider.Settings
import java.io.File
import java.net.URLConnection

/** Small switches for the calls that older Androids (5 and up) do not have: each gives the same answer as the new call, or the nearest old one. */
object Compat {
    /** "Display over other apps" is a permission from Android 6; before it every app may draw. */
    fun canOverlay(c: Context) = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c)

    /** All-files access exists from Android 11; before it the storage permission is the nearest thing. */
    fun isStorageManager() = if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager() else legacyStorage()

    /** Android 10 and older: the read and write storage permissions (Android 5 grants them at install). */
    var app: Context? = null
    fun legacyStorage(c: Context? = app): Boolean {
        if (Build.VERSION.SDK_INT < 23) return true
        val ctx = c ?: return false
        return ctx.checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED &&
            (Build.VERSION.SDK_INT >= 30 || ctx.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED)
    }

    /** Asked once per start, from the first Pulse screen that comes up (no file or folder could be read or made without it on a 32-bit phone: issue #52). */
    private var askedLegacy = false
    fun askLegacyStorage(a: android.app.Activity) {
        if (Build.VERSION.SDK_INT !in 23..29 || askedLegacy || legacyStorage(a)) return
        askedLegacy = true
        runCatching { a.requestPermissions(arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE, android.Manifest.permission.WRITE_EXTERNAL_STORAGE), 4052) }
    }

    @Suppress("DEPRECATION")
    fun longVersion(i: PackageInfo): Long = if (Build.VERSION.SDK_INT >= 28) i.longVersionCode else i.versionCode.toLong()

    @Suppress("DEPRECATION")
    fun signers(i: PackageInfo): Array<Signature>? = if (Build.VERSION.SDK_INT >= 28) i.signingInfo?.apkContentsSigners else i.signatures

    fun contentLength(c: URLConnection): Long = if (Build.VERSION.SDK_INT >= 24) c.contentLengthLong else c.contentLength.toLong()

    /** A symbolic link: its canonical path is not where its name says it is. */
    fun isLink(f: File): Boolean = runCatching { f.canonicalPath != File(f.absoluteFile.parentFile?.canonicalFile ?: return false, f.name).path }.getOrDefault(false)

    /** Tile subtitles exist from Android 10; before it nothing is shown under the name. */
}

var android.service.quicksettings.Tile.subtitleCompat: CharSequence?
    @androidx.annotation.RequiresApi(24) get() = if (Build.VERSION.SDK_INT >= 29) subtitle else null
    @androidx.annotation.RequiresApi(24) set(v) { if (Build.VERSION.SDK_INT >= 29) subtitle = v }

/** InputStream.readNBytes is Java 11 (Android 13+ only; older phones crash with NoSuchMethodError): reads up to [n] bytes the old way. */
fun java.io.InputStream.readUpTo(n: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream(minOf(n, 64 * 1024))
    val buf = ByteArray(8192)
    var left = n
    while (left > 0) {
        val r = read(buf, 0, minOf(buf.size, left))
        if (r < 0) break
        out.write(buf, 0, r); left -= r
    }
    return out.toByteArray()
}

/**
 * RemoteViews.setColorStateList, setViewLayoutWidth and setViewLayoutHeight are Android 12+ (an older phone crashed with NoSuchMethodError in a widget's onUpdate).
 * Before Android 12 a background tint becomes the plain colour, a progress tint and a layout size are left as the layout has them.
 */
fun android.widget.RemoteViews.tintList(viewId: Int, method: String, csl: android.content.res.ColorStateList?) {
    if (android.os.Build.VERSION.SDK_INT >= 31) { setColorStateList(viewId, method, csl); return }  // api-ok
    if (csl != null && method == "setBackgroundTintList") setInt(viewId, "setBackgroundColor", csl.defaultColor)
}
fun android.widget.RemoteViews.layoutWidth(viewId: Int, size: Float, unit: Int) { if (android.os.Build.VERSION.SDK_INT >= 31) setViewLayoutWidth(viewId, size, unit) }  // api-ok
fun android.widget.RemoteViews.layoutHeight(viewId: Int, size: Float, unit: Int) { if (android.os.Build.VERSION.SDK_INT >= 31) setViewLayoutHeight(viewId, size, unit) }  // api-ok

/**
 * True while the screen that draws this is in front (started). Location, sensors and other live updates are keyed on it, so they stop when the app goes to
 * the background even if the page is still composed (the GPS stayed on behind a page left open).
 */
@androidx.compose.runtime.Composable
fun rememberInFront(): Boolean {
    @Suppress("DEPRECATION") val owner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    val on = androidx.compose.runtime.remember(owner) { androidx.compose.runtime.mutableStateOf(owner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) }
    androidx.compose.runtime.DisposableEffect(owner) {
        val o = androidx.lifecycle.LifecycleEventObserver { _, _ -> on.value = owner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED) }
        owner.lifecycle.addObserver(o)
        onDispose { owner.lifecycle.removeObserver(o) }
    }
    return on.value
}
