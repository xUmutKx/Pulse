package com.umutk.pulse.extras.camera

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Where the camera's photos and videos go: DCIM/Pulse, so the phone's gallery and Pulse Photos list them. */
object CameraStore {
    private const val DIR = "Pulse"
    /** Pictures and videos go to the memory card (Android 10+, while one is in). */
    @Volatile var card = false
    @androidx.annotation.RequiresApi(29)
    private fun volume(c: Context): String = (if (card) cardName(c) else null) ?: MediaStore.VOLUME_EXTERNAL_PRIMARY
    @androidx.annotation.RequiresApi(29)
    private fun cardName(c: Context) = runCatching { MediaStore.getExternalVolumeNames(c).firstOrNull { it != MediaStore.VOLUME_EXTERNAL_PRIMARY } }.getOrNull()
    fun hasCard(c: Context) = Build.VERSION.SDK_INT >= 29 && cardName(c) != null

    /** A picture as HEIF (Android 9+, half the size of a JPEG); null when this phone can't encode it. */
    fun heif(c: Context, b: Bitmap, tag: String, q: Int): Uri? {
        if (Build.VERSION.SDK_INT < 28) return null
        val f = File(c.cacheDir, "h_${System.nanoTime()}.heic")
        return try {
            androidx.heifwriter.HeifWriter.Builder(f.absolutePath, b.width, b.height, androidx.heifwriter.HeifWriter.INPUT_MODE_BITMAP).setQuality(q).setMaxImages(1).build().use { w -> w.start(); w.addBitmap(b); w.stop(20_000) }
            if (f.length() == 0L) null else save(c, "PULSE_${stamp()}${if (tag.isEmpty()) "" else "_$tag"}.heic", "image/heic") { o -> f.inputStream().use { it.copyTo(o) } }
        } catch (e: Throwable) { null } finally { f.delete() }
    }
    fun stamp(): String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

    /** A new file in DCIM/Pulse; [write] fills it, and the gallery is told. Returns its address, or null when it could not be written. */
    fun save(c: Context, name: String, mime: String, write: (OutputStream) -> Unit): Uri? = runCatching {
        val video = mime.startsWith("video/")
        if (Build.VERSION.SDK_INT >= 29) {
            val v = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name); put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DCIM}/$DIR"); put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val coll = if (video) MediaStore.Video.Media.getContentUri(volume(c)) else MediaStore.Images.Media.getContentUri(volume(c))
            val uri = c.contentResolver.insert(coll, v) ?: return null
            c.contentResolver.openOutputStream(uri)!!.use(write)
            c.contentResolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            uri
        } else {
            val f = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), DIR).apply { mkdirs() }.let { File(it, name) }
            FileOutputStream(f).use(write)
            MediaScannerConnection.scanFile(c, arrayOf(f.absolutePath), arrayOf(mime), null)
            Uri.fromFile(f)
        }
    }.getOrNull()

    /**
     * Location tags: the phone's last known place written into the picture's EXIF (GPS), before the motion-photo video is added.
     * Returns the bytes unchanged when there is no permission or no place.
     */
    @android.annotation.SuppressLint("MissingPermission")
    fun geotag(c: Context, jpeg: ByteArray): ByteArray = runCatching {
        if (androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED &&
            androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.ACCESS_COARSE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) return jpeg
        val lm = c.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager
        val loc = lm.getProviders(true).mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time } ?: return jpeg
        val f = File(c.cacheDir, "geo_${System.nanoTime()}.jpg")
        try {
            f.writeBytes(jpeg)
            android.media.ExifInterface(f.absolutePath).apply {
                // degrees, minutes and seconds as EXIF rationals, with the hemisphere in the Ref tags
                fun dms(v: Double): String { val a = kotlin.math.abs(v); val d = a.toInt(); val m = ((a - d) * 60).toInt(); val s = ((a - d - m / 60.0) * 3600 * 1000).toLong(); return "$d/1,$m/1,$s/1000" }
                setAttribute(android.media.ExifInterface.TAG_GPS_LATITUDE, dms(loc.latitude))
                setAttribute(android.media.ExifInterface.TAG_GPS_LATITUDE_REF, if (loc.latitude >= 0) "N" else "S")
                setAttribute(android.media.ExifInterface.TAG_GPS_LONGITUDE, dms(loc.longitude))
                setAttribute(android.media.ExifInterface.TAG_GPS_LONGITUDE_REF, if (loc.longitude >= 0) "E" else "W")
                if (loc.hasAltitude()) setAttribute(android.media.ExifInterface.TAG_GPS_ALTITUDE_REF, if (loc.altitude >= 0) "0" else "1")
                if (loc.hasAltitude()) setAttribute(android.media.ExifInterface.TAG_GPS_ALTITUDE, "${(kotlin.math.abs(loc.altitude) * 100).toLong()}/100")
                saveAttributes()
            }
            f.readBytes()
        } finally { f.delete() }
    }.getOrDefault(jpeg)

    private val DETAILS = arrayOf("Make", "Model", "DateTime", "DateTimeOriginal", "DateTimeDigitized", "SubSecTime", "OffsetTime", "OffsetTimeOriginal", "ExposureTime", "FNumber", "ISOSpeedRatings", "PhotographicSensitivity",
        "FocalLength", "FocalLengthIn35mmFilm", "Flash", "WhiteBalance", "MeteringMode", "ExposureProgram", "ExposureBiasValue", "ApertureValue", "ShutterSpeedValue", "LensModel", "DigitalZoomRatio")
    /** What the camera wrote about the shot (time, exposure, lens), from the file it gave into the finished one; the picture is upright already, so not its turn. */
    fun details(c: Context, from: ByteArray, to: ByteArray): ByteArray = if (Build.VERSION.SDK_INT < 24) to else runCatching {
        val a = android.media.ExifInterface(java.io.ByteArrayInputStream(from)); val f = File(c.cacheDir, "exif_${System.nanoTime()}.jpg")
        try {
            f.writeBytes(to)
            android.media.ExifInterface(f.absolutePath).apply { DETAILS.forEach { k -> a.getAttribute(k)?.let { setAttribute(k, it) } }; setAttribute(android.media.ExifInterface.TAG_ORIENTATION, "1"); saveAttributes() }
            f.readBytes()
        } finally { f.delete() }
    }.getOrDefault(to)

    fun jpeg(c: Context, b: Bitmap, tag: String, q: Int = 95): Uri? = save(c, "PULSE_${stamp()}_$tag.jpg", "image/jpeg") { b.compress(Bitmap.CompressFormat.JPEG, q, it) }
    fun jpegBytes(c: Context, bytes: ByteArray, tag: String): Uri? = save(c, "PULSE_${stamp()}_$tag.jpg", "image/jpeg") { it.write(bytes) }

    /**
     * A video file for MediaRecorder or the encoder. On Android 10+ it is a pending gallery entry written through a file descriptor;
     * [done] makes it visible (or removes it when nothing was recorded).
     */
    class VideoOut(val fd: java.io.FileDescriptor?, val path: String?, val uri: Uri? = null, val close: (Boolean) -> Unit)

    fun video(c: Context, tag: String): VideoOut? = runCatching {
        val name = "PULSE_${stamp()}_$tag.mp4"
        if (Build.VERSION.SDK_INT >= 29) {
            val v = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name); put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DCIM}/$DIR"); put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = c.contentResolver.insert(MediaStore.Video.Media.getContentUri(volume(c)), v) ?: return null
            val pfd = c.contentResolver.openFileDescriptor(uri, "rw") ?: return null
            VideoOut(pfd.fileDescriptor, null, uri) { ok ->
                runCatching { pfd.close() }
                if (ok) c.contentResolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
                else c.contentResolver.delete(uri, null, null)
            }
        } else {
            val f = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), DIR).apply { mkdirs() }.let { File(it, name) }
            VideoOut(null, f.absolutePath, Uri.fromFile(f)) { ok -> if (ok) MediaScannerConnection.scanFile(c, arrayOf(f.absolutePath), arrayOf("video/mp4"), null) else f.delete() }
        }
    }.getOrNull()
}
