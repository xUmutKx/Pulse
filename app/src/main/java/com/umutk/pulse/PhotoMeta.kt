package com.umutk.pulse

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.extras.cts.utils.QrResult
import com.umutk.pulse.extras.cts.utils.QrResultWithBounds
import com.umutk.pulse.extras.cts.utils.QrScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** What a picture says about itself: its file, and what the camera wrote in it (EXIF). */
internal class ImgMeta(val name: String, val path: String, val date: String, val size: String, val camera: String, val lens: String, val shot: List<String>, val place: Pair<Double, Double>?)

/** "5400/1000" or "5.4" as a number; null when it is neither. */
internal fun exifNumber(s: String?): Double? {
    val t = s?.trim().orEmpty()
    if ('/' !in t) return t.toDoubleOrNull()
    val a = t.substringBefore('/').toDoubleOrNull() ?: return null
    val b = t.substringAfter('/').toDoubleOrNull() ?: return null
    return if (b == 0.0) null else a / b
}

private fun plain(v: Double, digits: Int): String = String.format(Locale.US, "%.${digits}f", v).let { if ('.' in it) it.trimEnd('0').trimEnd('.') else it }

/** The exposure time as a camera writes it: 1/120 s, 0.5 s, 4 s. */
internal fun exifShutter(t: Double): String = if (t >= .3) plain(t, 1) + " s" else "1/" + Math.round(1 / t) + " s"

/** Reads the details of [s]; it opens the picture, so it is called off the main thread. */
internal fun imgMeta(ctx: Context, s: ImgSrc): ImgMeta {
    val len = runCatching { s.file?.length() ?: ctx.contentResolver.query(s.uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { if (it.moveToFirst()) it.getLong(0) else -1L } ?: -1L }.getOrDefault(-1L)
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching { imgStream(ctx, s)?.use { BitmapFactory.decodeStream(it, null, o) } }
    val size = listOfNotNull(
        if (len >= 0) Formatter.formatFileSize(ctx, len) else null,
        if (o.outWidth > 0) "${o.outWidth} × ${o.outHeight}" else null,
        if (o.outWidth > 0) plain(o.outWidth.toDouble() * o.outHeight / 1_000_000.0, 1) + " MP" else null,
    ).joinToString("   ")
    // (a picture that is no JPEG, HEIF, PNG or WebP simply has no such data)
    val x = runCatching {
        if (s.file != null) ExifInterface(s.file.path) else if (Build.VERSION.SDK_INT >= 24) imgStream(ctx, s)?.use { ExifInterface(it) } else null
    }.getOrNull()
    fun get(k: String) = x?.getAttribute(k)?.trim()?.takeIf { it.isNotEmpty() }
    val taken = (get("DateTimeOriginal") ?: get("DateTime"))?.let { d -> runCatching { SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).parse(d) }.getOrNull() }
        ?: s.file?.lastModified()?.takeIf { it > 0 }?.let { Date(it) }
        ?: runCatching { ctx.contentResolver.query(s.uri, arrayOf(MediaStore.MediaColumns.DATE_MODIFIED), null, null, null)?.use { if (it.moveToFirst()) Date(it.getLong(0) * 1000) else null } }.getOrNull()
    val loc = if (tr("en", "tr") == "tr") Locale("tr") else Locale.ENGLISH
    val make = get("Make").orEmpty(); val model = get("Model").orEmpty()
    val shot = listOfNotNull(
        (get("PhotographicSensitivity") ?: get("ISOSpeedRatings"))?.substringBefore(',')?.trim()?.toIntOrNull()?.takeIf { it > 0 }?.let { "ISO $it" },
        (exifNumber(get("FocalLengthIn35mmFilm"))?.takeIf { it > 0 } ?: exifNumber(get("FocalLength"))?.takeIf { it > 0 })?.let { plain(it, 1) + " mm" },
        exifNumber(get("ExposureBiasValue"))?.let { (if (it > 0) "+" else "") + plain(it, 1).let { v -> if (v == "-0") "0" else v } + " ev" },
        exifNumber(get("FNumber"))?.takeIf { it > 0 }?.let { "F" + plain(it, 1) },
        exifNumber(get("ExposureTime"))?.takeIf { it > 0 }?.let { exifShutter(it) },
    )
    val ll = FloatArray(2)
    @Suppress("DEPRECATION") val place = if (x != null && runCatching { x.getLatLong(ll) }.getOrDefault(false) && (ll[0] != 0f || ll[1] != 0f)) ll[0].toDouble() to ll[1].toDouble() else null
    return ImgMeta(s.name, s.file?.absolutePath ?: s.uri.toString(), taken?.let { SimpleDateFormat("d MMMM yyyy, EEEE  HH:mm", loc).format(it) }.orEmpty(), size,
        if (model.startsWith(make, true)) model else "$make $model".trim(), get("LensModel").orEmpty(), shot, place)
}

/** The details as the look draws them: the date, the file, the camera with its settings in a card, and where it was taken. */
@Composable
internal fun ImgMetaBody(m: ImgMeta) {
    val ctx = LocalContext.current
    val t = T
    val card = RoundedCornerShape(if (t.material) 18.dp else t.radius.coerceAtMost(8.dp))
    if (m.date.isNotEmpty()) Text(m.date, color = t.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
    @Composable fun line(key: String, v: androidx.compose.ui.graphics.vector.ImageVector, a: String, b: String, onClick: (() -> Unit)? = null) =
        Row(Modifier.fillMaxWidth().clip(card).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            ImgIc(key, v, t.sub, 22.dp)
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                Text(a, color = t.text, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (b.isNotEmpty()) Text(b, color = t.sub, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    line("image", Icons.Outlined.Image, m.name, m.size)
    line("folder", Icons.Outlined.Folder, m.path.substringBeforeLast('/').substringAfterLast('/').ifEmpty { m.path }, m.path)
    if (m.camera.isNotEmpty() || m.shot.isNotEmpty()) Column(Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(card).background(t.text.copy(alpha = .06f)).then(if (t.material) Modifier else Modifier.border(1.dp, t.line, card)).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ImgIc("camera", Icons.Outlined.PhotoCamera, t.sub, 20.dp)
            Column(Modifier.padding(start = 12.dp)) {
                Text(m.camera.ifEmpty { tr("Camera", "Kamera") }, color = t.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (m.lens.isNotEmpty()) Text(m.lens, color = t.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (m.shot.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            m.shot.forEachIndexed { i, v ->
                if (i > 0) Box(Modifier.width(1.dp).height(12.dp).background(t.line))
                Text(v, color = t.text, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f))
            }
        }
    }
    m.place?.let { (la, lo) ->
        val at = String.format(Locale.US, "%.5f, %.5f", la, lo)
        line("location", Icons.Outlined.Place, tr("Location", "Konum"), at) {
            val co = String.format(Locale.US, "%.6f,%.6f", la, lo)
            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:$co?q=$co")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }
}

/** The square codes read in the pictures looked at lately ("" is not kept: null in [found] means none), so turning back does not read again. */
private object PhotoCodes {
    private val seen = object : LinkedHashMap<String, QrResultWithBounds?>(32, .75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<String, QrResultWithBounds?>) = size > 60 }
    @Synchronized fun has(k: String) = seen.containsKey(k)
    @Synchronized fun get(k: String) = seen[k]
    @Synchronized fun put(k: String, v: QrResultWithBounds?) { seen[k] = v }
}

// (lines of a picture are often misread as a barcode, so only the square kinds are offered)
private val SQUARE = setOf(com.google.zxing.BarcodeFormat.QR_CODE, com.google.zxing.BarcodeFormat.DATA_MATRIX, com.google.zxing.BarcodeFormat.AZTEC, com.google.zxing.BarcodeFormat.PDF_417)

/** A QR code in the picture on screen: a small button with what it holds. A link, a number or a place opens; a Wi-Fi password, a contact or a text is copied. */
@Composable
internal fun PhotoCodeChip(s: ImgSrc?, rev: Int, modifier: Modifier) {
    val ctx = LocalContext.current
    val key = s?.let { it.uri.toString() + "|" + rev }.orEmpty()
    val code by produceState<QrResultWithBounds?>(null, key) {
        value = null
        if (s == null || !PhotosPrefs.codes) return@produceState
        if (!PhotoCodes.has(key)) {
            // only a picture that is looked at, not the ones swiped past
            delay(450)
            val c = withContext(Dispatchers.Default) {
                runCatching { imgDecode(ctx, s, 1200)?.let { b -> QrScanner.scanFast(b).firstOrNull { it.format in SQUARE }.also { b.recycle() } } }.getOrNull()
            }
            PhotoCodes.put(key, c)
        }
        value = PhotoCodes.get(key)
    }
    val c = code ?: return
    val shape = RoundedCornerShape(if (T.material) 22.dp else T.radius.coerceAtMost(8.dp))
    val label = when (val r = c.result) { is QrResult.Url -> r.displayUrl; is QrResult.WiFi -> r.ssid; is QrResult.VCard -> r.name ?: r.raw; else -> c.rawText }.lineSequence().firstOrNull().orEmpty()
    Row(modifier.widthIn(max = 300.dp).height(42.dp).clip(shape).background(T.panel).border(1.dp, T.line, shape).clickable {
        if (!QrScanner.open(ctx, c.result)) {
            val text = (c.result as? QrResult.WiFi)?.password?.takeIf { it.isNotEmpty() } ?: c.rawText
            (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("code", text))
            android.widget.Toast.makeText(ctx, tr("Copied", "Kopyalandı"), android.widget.Toast.LENGTH_SHORT).show()
        }
    }.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        ImgIc("qr", Icons.Outlined.QrCode2, T.text, 20.dp)
        Text(label, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp))
    }
}
