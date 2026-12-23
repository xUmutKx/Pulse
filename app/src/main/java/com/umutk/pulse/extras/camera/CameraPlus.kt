package com.umutk.pulse.extras.camera

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.media.FaceDetector
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** How a filter is laid on: its strength, and contrast, saturation, warmth and grain over it (0 leaves the picture as it is). */
internal data class FilterTune(val strength: Float = 1f, val contrast: Float = 0f, val sat: Float = 0f, val warm: Float = 0f, val grain: Float = 0f) {
    val plain get() = strength == 1f && contrast == 0f && sat == 0f && warm == 0f && grain == 0f

    fun over(m: ColorMatrix?): ColorMatrix? {
        if (strength == 1f && contrast == 0f && sat == 0f && warm == 0f) return m
        val out = ColorMatrix()
        if (m != null) { val a = m.array; val o = out.array; for (i in o.indices) o[i] += (a[i] - o[i]) * strength }
        if (sat != 0f) out.postConcat(ColorMatrix().apply { setSaturation(1f + sat) })
        if (contrast != 0f) { val c = 1f + contrast * .5f; val d = 128f * (1f - c); out.postConcat(ColorMatrix(floatArrayOf(c, 0f, 0f, 0f, d, 0f, c, 0f, 0f, d, 0f, 0f, c, 0f, d, 0f, 0f, 0f, 1f, 0f))) }
        if (warm != 0f) out.postConcat(ColorMatrix(floatArrayOf(1f + warm * .16f, 0f, 0f, 0f, 0f, 0f, 1f + warm * .03f, 0f, 0f, 0f, 0f, 0f, 1f - warm * .2f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)))
        return out
    }

    fun text() = listOf(strength, contrast, sat, warm, grain).joinToString(",")
    companion object {
        fun of(s: String?): FilterTune = s?.split(',')?.mapNotNull { it.toFloatOrNull() }?.takeIf { it.size == 5 }?.let { FilterTune(it[0], it[1], it[2], it[3], it[4]) } ?: FilterTune()
    }
}

/** The filters a person makes: the colours of any picture, taken as a look for the next ones. */
internal object MyFilters {
    private fun p(c: Context) = c.getSharedPreferences("camera", Context.MODE_PRIVATE)

    fun list(c: Context): List<CamFilter> = runCatching {
        val a = JSONArray(p(c).getString("my_filters", "[]"))
        List(a.length()) { i -> val o = a.getJSONObject(i); val m = o.getJSONArray("m"); CamFilter(o.getString("n"), o.getString("n"), ColorMatrix(FloatArray(20) { m.getDouble(it).toFloat() })) }
    }.getOrDefault(emptyList())

    private fun put(c: Context, l: List<CamFilter>) {
        val a = JSONArray()
        l.forEach { f -> a.put(JSONObject().put("n", f.en).put("m", JSONArray().also { j -> f.m!!.array.forEach { v -> j.put(v.toDouble()) } })) }
        p(c).edit().putString("my_filters", a.toString()).apply()
    }

    fun remove(c: Context, i: Int): List<CamFilter> { val l = list(c).filterIndexed { k, _ -> k != i }; put(c, l); return l }

    /** The look of [b]: how far its colours lean, how strong they are and how far light and dark stand apart, against an even picture. */
    fun add(c: Context, b: Bitmap): List<CamFilter> {
        val s = Bitmap.createScaledBitmap(b, 64, 64, true); val px = IntArray(64 * 64).also { s.getPixels(it, 0, 64, 0, 0, 64, 64) }
        val mean = FloatArray(3); var chroma = 0f; var lum = 0f; var lum2 = 0f
        px.forEach { v ->
            val r = (v shr 16 and 255).toFloat(); val g = (v shr 8 and 255).toFloat(); val bl = (v and 255).toFloat()
            mean[0] += r; mean[1] += g; mean[2] += bl
            chroma += max(r, max(g, bl)) - min(r, min(g, bl)); val l = r * .3f + g * .59f + bl * .11f; lum += l; lum2 += l * l
        }
        val n = px.size.toFloat(); for (i in 0..2) mean[i] /= n
        chroma /= n; lum /= n; val sd = sqrt(max(0f, lum2 / n - lum * lum))
        val grey = (mean[0] + mean[1] + mean[2]) / 3f
        val m = ColorMatrix().apply { setSaturation((chroma / 52f).coerceIn(0f, 1.7f).let { if (it < .12f) 0f else 1f + (it - 1f) * .7f }) }
        val k = 1f + ((sd / 58f).coerceIn(.6f, 1.5f) - 1f) * .55f
        fun gain(i: Int) = k * (1f + ((mean[i] + 24f) / (grey + 24f) - 1f) * .75f)
        val lift = 128f * (1f - k) + (grey - 118f) * .16f
        m.postConcat(ColorMatrix(floatArrayOf(gain(0), 0f, 0f, 0f, lift, 0f, gain(1), 0f, 0f, lift, 0f, 0f, gain(2), 0f, lift, 0f, 0f, 0f, 1f, 0f)))
        val old = list(c); var name = 1; while (old.any { it.en == tr("Mine $name", "Benim $name") }) name++
        return (old + CamFilter(tr("Mine $name", "Benim $name"), tr("Mine $name", "Benim $name"), m)).also { put(c, it) }
    }

    /** Film grain, finer on a big picture. */
    fun grain(b: Bitmap, amount: Float): Bitmap {
        if (amount <= 0f) return b
        val out = if (b.isMutable) b else b.copy(Bitmap.Config.ARGB_8888, true)
        val w = out.width; val row = IntArray(w); val a = amount * 46f; var seed = 0x2545F491
        for (y in 0 until out.height) {
            out.getPixels(row, 0, w, 0, y, w, 1)
            for (x in 0 until w) {
                seed = seed xor (seed shl 13); seed = seed xor (seed ushr 17); seed = seed xor (seed shl 5)
                val d = (((seed ushr 8 and 255) - 127.5f) / 127.5f * a).toInt(); val v = row[x]
                row[x] = -0x1000000 or ((v shr 16 and 255) + d).coerceIn(0, 255).shl(16) or ((v shr 8 and 255) + d).coerceIn(0, 255).shl(8) or ((v and 255) + d).coerceIn(0, 255)
            }
            out.setPixels(row, 0, w, 0, y, w, 1)
        }
        return out
    }
}

/** Face retouching, each 0..8: softer skin, a lighter tone, larger eyes, a slimmer jaw. */
internal data class Beauty(val smooth: Int = 0, val tone: Int = 0, val eyes: Int = 0, val jaw: Int = 0) {
    val on get() = smooth + tone + eyes + jaw > 0
    fun text() = "$smooth,$tone,$eyes,$jaw"

    /** The retouched picture; the same one when nobody is in it. */
    fun apply(src: Bitmap): Bitmap {
        if (!on) return src
        val k = max(1f, max(src.width, src.height) / 640f)
        val mw = ((src.width / k).roundToInt() and 1.inv()).coerceAtLeast(2); val mh = (src.height / k).roundToInt().coerceAtLeast(2)
        val small = Bitmap.createScaledBitmap(src, mw, mh, true).copy(Bitmap.Config.RGB_565, false)
        val arr = arrayOfNulls<FaceDetector.Face>(8)
        val n = runCatching { FaceDetector(mw, mh, arr.size).findFaces(small, arr) }.getOrDefault(0)
        val faces = arr.take(n).filterNotNull().filter { it.confidence() >= .35f }
        if (faces.isEmpty()) return src
        val out = if (src.isMutable) src else src.copy(Bitmap.Config.ARGB_8888, true)
        faces.forEach { f -> val m = android.graphics.PointF().also(f::getMidPoint); runCatching { face(out, m.x * k, m.y * k, f.eyesDistance() * k) } }
        return out
    }

    private fun face(b: Bitmap, cx: Float, cy: Float, d: Float) {
        val x0 = (cx - 1.7f * d).toInt().coerceIn(0, b.width - 1); val x1 = (cx + 1.7f * d).toInt().coerceIn(0, b.width - 1)
        val y0 = (cy - 1.5f * d).toInt().coerceIn(0, b.height - 1); val y1 = (cy + 2.5f * d).toInt().coerceIn(0, b.height - 1)
        val w = x1 - x0 + 1; val h = y1 - y0 + 1; if (w < 24 || h < 24) return
        val px = IntArray(w * h).also { b.getPixels(it, 0, w, x0, y0, w, h) }
        val fx = cx - x0; val fy = cy - y0
        if (smooth > 0 || tone > 0) skin(px, w, h, fx, fy, d)
        val o = if (eyes > 0 || jaw > 0) shape(px, w, h, fx, fy, d) else px
        b.setPixels(o, 0, w, x0, y0, w, h)
    }

    // fine differences from the blurred face are held back where they are small (pores, spots) and kept where they are large (eyes, lips, hair)
    private fun skin(px: IntArray, w: Int, h: Int, fx: Float, fy: Float, d: Float) {
        val r = (d * .075f).toInt().coerceIn(2, 60)
        val blur = Array(3) { c -> box(IntArray(w * h) { px[it] shr (16 - 8 * c) and 255 }, w, h, r) }
        val keep = 1f - smooth / 8f * .85f; val limit = 26f; val lift = tone * 2.6f
        for (y in 0 until h) for (x in 0 until w) {
            val ex = (x - fx) / (1.25f * d); val ey = (y - fy - .5f * d) / (1.75f * d)
            val e = ex * ex + ey * ey; if (e >= 1f) continue
            val i = y * w + x; val v = px[i]; val rr = v shr 16 and 255; val gg = v shr 8 and 255; val bb = v and 255
            // skin: red over green over blue, in any light and of any shade
            val sk = ((rr - bb - 4) / 22f).coerceIn(0f, 1f) * ((rr - gg + 6) / 14f).coerceIn(0f, 1f)
            val mask = ((1f - e) * 3f).coerceAtMost(1f) * sk; if (mask <= 0f) continue
            fun ch(s: Int, c: Int): Int {
                val base = blur[c][i].toFloat(); val diff = s - base
                val soft = if (abs(diff) < limit) keep + (1f - keep) * (diff / limit) * (diff / limit) else 1f
                val t = base + diff * soft
                return (s + (t + lift * (1f - t / 300f) - s) * mask).toInt().coerceIn(0, 255)
            }
            px[i] = -0x1000000 or (ch(rr, 0) shl 16) or (ch(gg, 1) shl 8) or ch(bb, 2)
        }
    }

    private fun box(a: IntArray, w: Int, h: Int, r: Int): IntArray {
        val t = IntArray(a.size); val o = IntArray(a.size)
        for (y in 0 until h) { var s = 0; for (x in -r..r) s += a[y * w + x.coerceIn(0, w - 1)]
            for (x in 0 until w) { t[y * w + x] = s / (2 * r + 1); s += a[y * w + (x + r + 1).coerceAtMost(w - 1)] - a[y * w + (x - r).coerceAtLeast(0)] } }
        for (x in 0 until w) { var s = 0; for (y in -r..r) s += t[y.coerceIn(0, h - 1) * w + x]
            for (y in 0 until h) { o[y * w + x] = s / (2 * r + 1); s += t[(y + r + 1).coerceAtMost(h - 1) * w + x] - t[(y - r).coerceAtLeast(0) * w + x] } }
        return o
    }

    private fun shape(px: IntArray, w: Int, h: Int, fx: Float, fy: Float, d: Float): IntArray {
        val o = px.copyOf(); val er = d * .36f; val ek = eyes / 8f * .24f; val jk = jaw / 8f * .16f
        for (y in 0 until h) for (x in 0 until w) {
            var sx = x.toFloat(); var sy = y.toFloat()
            if (ek > 0f) for (s in intArrayOf(-1, 1)) {
                val dx = x - (fx + s * d / 2); val dy = y - fy; val q = (dx * dx + dy * dy) / (er * er)
                if (q < 1f) { val t = 1f - ek * (1f - q) * (1f - q); sx = fx + s * d / 2 + dx * t; sy = fy + dy * t }
            }
            if (jk > 0f) {
                val v = (y - fy - .45f * d) / (1.7f * d)
                if (v > 0f && v < 1f) { val u = (x - fx) / (1.6f * d); if (abs(u) < 1f) sx += (x - fx) * jk * kotlin.math.sin(v * 3.1416f) * (1f - u * u) }
            }
            if (sx == x.toFloat() && sy == y.toFloat()) continue
            val ix = sx.toInt().coerceIn(0, w - 2); val iy = sy.toInt().coerceIn(0, h - 2); val ax = (sx - ix).coerceIn(0f, 1f); val ay = (sy - iy).coerceIn(0f, 1f)
            val a = px[iy * w + ix]; val b = px[iy * w + ix + 1]; val c = px[(iy + 1) * w + ix]; val e = px[(iy + 1) * w + ix + 1]
            fun m(s: Int) = ((((a shr s and 255) * (1 - ax) + (b shr s and 255) * ax) * (1 - ay) + ((c shr s and 255) * (1 - ax) + (e shr s and 255) * ax) * ay)).toInt()
            o[y * w + x] = -0x1000000 or (m(16) shl 16) or (m(8) shl 8) or m(0)
        }
        return o
    }

    companion object {
        fun of(s: String?): Beauty = s?.split(',')?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 4 }?.let { Beauty(it[0], it[1], it[2], it[3]) } ?: Beauty()
    }
}

/** What a code in the picture holds, and what opens it. */
internal class CamCode(val raw: String, val label: String, val icon: String, val open: (Context) -> Unit) {
    companion object {
        private val reader by lazy { com.google.zxing.MultiFormatReader() }

        /** The code in [b] (a QR, a bar code …), or null. */
        fun read(b: Bitmap): String? = runCatching {
            val px = IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }
            val src = com.google.zxing.RGBLuminanceSource(b.width, b.height, px)
            try { reader.decode(com.google.zxing.BinaryBitmap(com.google.zxing.common.HybridBinarizer(src))).text } finally { reader.reset() }
        }.getOrNull()?.takeIf { it.isNotBlank() }

        private fun go(i: Intent): (Context) -> Unit = { c -> runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
        private fun copy(t: String): (Context) -> Unit = { c ->
            (c.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("", t))
            android.widget.Toast.makeText(c, tr("Copied", "Kopyalandı"), android.widget.Toast.LENGTH_SHORT).show()
        }

        fun of(t: String): CamCode {
            val low = t.lowercase()
            fun field(k: String) = Regex("(?:^|[;:])$k:((?:\\\\.|[^;\\\\])*)", RegexOption.IGNORE_CASE).find(t)?.groupValues?.get(1)?.replace(Regex("\\\\(.)"), "$1").orEmpty()
            return when {
                low.startsWith("http://") || low.startsWith("https://") -> CamCode(t, Uri.parse(t).host?.removePrefix("www.") ?: t, "globe", go(Intent(Intent.ACTION_VIEW, Uri.parse(t))))
                low.startsWith("wifi:") -> CamCode(t, field("S").ifEmpty { "Wi-Fi" }, "wifi") { c ->
                    // the phone's own "add this network" question (Android 11+); before it the password is copied and the Wi-Fi page opens
                    val ssid = field("S"); val pw = field("P")
                    val done = android.os.Build.VERSION.SDK_INT >= 30 && runCatching {
                        val s = android.net.wifi.WifiNetworkSuggestion.Builder().setSsid(ssid).setIsHiddenSsid(field("H").equals("true", true))
                        if (pw.isNotEmpty()) { if (field("T").equals("SAE", true)) s.setWpa3Passphrase(pw) else s.setWpa2Passphrase(pw) }
                        c.startActivity(Intent(Settings.ACTION_WIFI_ADD_NETWORKS).putParcelableArrayListExtra(Settings.EXTRA_WIFI_NETWORK_LIST, arrayListOf(s.build())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
                    }.getOrDefault(false)
                    if (!done) { if (pw.isNotEmpty()) copy(pw)(c); go(Intent(Settings.ACTION_WIFI_SETTINGS))(c) }
                }
                low.startsWith("tel:") -> CamCode(t, t.drop(4), "phone", go(Intent(Intent.ACTION_DIAL, Uri.parse(t))))
                low.startsWith("mailto:") -> CamCode(t, t.drop(7).substringBefore('?'), "mail", go(Intent(Intent.ACTION_SENDTO, Uri.parse(t))))
                low.startsWith("smsto:") || low.startsWith("sms:") -> { val r = t.substringAfter(':'); CamCode(t, r.substringBefore(':'), "chat", go(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + r.substringBefore(':'))).putExtra("sms_body", r.substringAfter(':', "")))) }
                low.startsWith("geo:") -> CamCode(t, tr("Place", "Konum"), "map", go(Intent(Intent.ACTION_VIEW, Uri.parse(t))))
                low.startsWith("mecard:") || low.startsWith("begin:vcard") -> {
                    val v = low.startsWith("begin"); fun line(k: String) = Regex("(?im)^$k[^:\\n]*:(.+)$").find(t)?.groupValues?.get(1)?.trim().orEmpty()
                    val name = if (v) line("FN") else field("N"); val tel = if (v) line("TEL") else field("TEL"); val mail = if (v) line("EMAIL") else field("EMAIL")
                    CamCode(t, name.ifEmpty { tel }, "person", go(Intent(ContactsContract.Intents.Insert.ACTION).setType(ContactsContract.RawContacts.CONTENT_TYPE).putExtra(ContactsContract.Intents.Insert.NAME, name)
                        .putExtra(ContactsContract.Intents.Insert.PHONE, tel).putExtra(ContactsContract.Intents.Insert.EMAIL, mail)))
                }
                Regex("^[a-z][a-z0-9+.-]*://.+").matches(low) || low.startsWith("otpauth:") || low.startsWith("market:") -> CamCode(t, t.substringBefore(':'), "open", go(Intent(Intent.ACTION_VIEW, Uri.parse(t))))
                else -> CamCode(t, t.lineSequence().first(), "copy", copy(t))
            }
        }
    }
}

/** Keeps the focus on a thing that moves: a small patch of the picture looked for again in every new one. [x], [y] are 0..1 across the preview. */
internal class CamTracker(var x: Float, var y: Float) {
    private var patch: FloatArray? = null
    private var lost = 0
    private val r = 8

    private fun cut(g: FloatArray, w: Int, h: Int, cx: Int, cy: Int): FloatArray {
        val o = FloatArray((2 * r + 1) * (2 * r + 1)); var k = 0; var sum = 0f
        for (dy in -r..r) for (dx in -r..r) { val v = g[(cy + dy).coerceIn(0, h - 1) * w + (cx + dx).coerceIn(0, w - 1)]; o[k++] = v; sum += v }
        // against its own brightness, so a change of light is no loss
        val m = sum / k; for (i in o.indices) o[i] -= m
        return o
    }

    /** False when it is out of sight. */
    fun step(b: Bitmap): Boolean {
        val w = b.width; val h = b.height; val px = IntArray(w * h).also { b.getPixels(it, 0, w, 0, 0, w, h) }
        val g = FloatArray(w * h) { val v = px[it]; (v shr 16 and 255) * .3f + (v shr 8 and 255) * .59f + (v and 255) * .11f }
        val cx = (x * w).toInt(); val cy = (y * h).toInt()
        val p = patch ?: run { patch = cut(g, w, h, cx, cy); return true }
        var best = Float.MAX_VALUE; var bx = cx; var by = cy; val reach = if (lost > 0) 26 else 14
        for (dy in -reach..reach step 2) for (dx in -reach..reach step 2) {
            val qx = cx + dx; val qy = cy + dy; if (qx !in 0 until w || qy !in 0 until h) continue
            val q = cut(g, w, h, qx, qy); var e = 0f; for (i in q.indices) e += abs(q[i] - p[i])
            e += (abs(dx) + abs(dy)) * 6f; if (e < best) { best = e; bx = qx; by = qy }
        }
        for (dy in -1..1) for (dx in -1..1) { val q = cut(g, w, h, bx + dx, by + dy); var e = 0f; for (i in q.indices) e += abs(q[i] - p[i]); if (e < best) { best = e; bx += dx; by += dy } }
        if (best / p.size > 24f) return ++lost < 14
        lost = 0; x = (bx + .5f) / w; y = (by + .5f) / h
        val now = cut(g, w, h, bx, by); for (i in p.indices) p[i] += (now[i] - p[i]) * .12f
        return true
    }
}

/** An open hand held up to the selfie camera: a patch of skin beside the face with four or five fingers around its palm. */
internal object CamPalm {
    fun seen(b: Bitmap): Boolean {
        val w = b.width; val h = b.height; val px = IntArray(w * h).also { b.getPixels(it, 0, w, 0, 0, w, h) }
        val skin = BooleanArray(w * h) { val v = px[it]; val r = v shr 16 and 255; val g = v shr 8 and 255; val bl = v and 255
            val cr = .5f * r - .419f * g - .081f * bl; val cb = -.169f * r - .331f * g + .5f * bl; r > 50 && cr in 6f..48f && cb in -48f..4f && r > bl }
        // how deep each skin point lies: the palm is the deepest point of a hand
        val deep = IntArray(w * h)
        for (y in 0 until h) for (x in 0 until w) { val i = y * w + x; deep[i] = if (!skin[i]) 0 else 1 + min(if (x > 0) deep[i - 1] else 0, if (y > 0) deep[i - w] else 0) }
        for (y in h - 1 downTo 0) for (x in w - 1 downTo 0) { val i = y * w + x; deep[i] = min(deep[i], 1 + min(if (x < w - 1) deep[i + 1] else 0, if (y < h - 1) deep[i + w] else 0)) }
        repeat(3) {
            var at = 0; for (i in deep.indices) if (deep[i] > deep[at]) at = i
            val r = deep[at]; if (r < w / 16) return false
            val cx = at % w; val cy = at / w
            if (r < w / 5 && fingers(skin, w, h, cx, cy, r)) return true
            // the face, most often: put aside, and the next deepest patch is looked at
            val q = (r * 2.4f).toInt(); for (y in max(0, cy - q)..min(h - 1, cy + q)) for (x in max(0, cx - q)..min(w - 1, cx + q)) deep[y * w + x] = 0
        }
        return false
    }

    private fun fingers(s: BooleanArray, w: Int, h: Int, cx: Int, cy: Int, r: Int): Boolean {
        var good = 0
        for (k in floatArrayOf(1.9f, 2.2f, 2.5f)) {
            var runs = 0; var prev = false; var len = 0; var wide = false; val n = 120
            // the upper half only: the wrist leaves below
            for (i in 0..n) {
                val a = Math.PI * (1.0 + i / n.toDouble() * 1.16 - .08); val x = (cx + kotlin.math.cos(a) * r * k).toInt(); val y = (cy + kotlin.math.sin(a) * r * k).toInt()
                val on = x in 0 until w && y in 0 until h && s[y * w + x]
                if (on) { len++; if (len > n / 4) wide = true }
                if (on && !prev) runs++
                if (!on) len = 0
                prev = on
            }
            if (runs in 4..5 && !wide) good++
        }
        return good >= 2
    }
}

/** The shutter by voice: the phone's own speech recogniser listens while the camera is open and the switch is on. */
internal class CamVoice(private val c: Context, private val photo: () -> Unit, private val video: () -> Unit) {
    private var sr: SpeechRecognizer? = null
    private val h = android.os.Handler(android.os.Looper.getMainLooper())
    private var alive = false
    private val shoot = listOf("cheese", "smile", "capture", "shoot", "peynir", "gülümse", "çek", "deklanşör")
    private val film = listOf("record video", "video kaydet", "video çek", "kayda başla")

    fun start() { if (alive || !SpeechRecognizer.isRecognitionAvailable(c)) return; alive = true; listen() }
    fun stop() { alive = false; h.removeCallbacksAndMessages(null); runCatching { sr?.destroy() }; sr = null }

    private fun heard(b: Bundle?): Boolean {
        val said = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty().joinToString(" ").lowercase()
        val f = film.any { it in said }
        if (!f && shoot.none { it in said }) return false
        runCatching { sr?.cancel() }
        if (f) video() else photo()
        again(3500); return true
    }
    private fun again(ms: Long) { h.removeCallbacksAndMessages(null); if (alive) h.postDelayed({ if (alive) listen() }, ms) }

    private fun listen() {
        runCatching {
            sr?.destroy()
            sr = SpeechRecognizer.createSpeechRecognizer(c).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onResults(b: Bundle?) { if (!heard(b)) again(150) }
                    override fun onPartialResults(b: Bundle?) { heard(b) }
                    override fun onError(e: Int) { if (e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) stop() else again(if (e == SpeechRecognizer.ERROR_NO_MATCH || e == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) 200 else 1500) }
                    override fun onReadyForSpeech(p: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(v: Float) {}
                    override fun onBufferReceived(b: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onEvent(t: Int, p: Bundle?) {}
                })
                startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
                    .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true).putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true).putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, c.packageName))
            }
        }
    }
}

/** The exposure pictures of Pro and Pro video, from a small copy of the preview. */
internal object CamAids {
    const val NONE = 0; const val ZEBRA = 1; const val FALSE = 2; const val WAVE = 3

    /** Stripes over what is burnt out. */
    fun zebra(l: IntArray, w: Int, h: Int): Bitmap = Bitmap.createBitmap(IntArray(w * h) { i -> if (l[i] >= 243 && (i % w + i / w) / 3 % 2 == 0) 0xFFFFFFFF.toInt() else if (l[i] >= 243) 0xFF000000.toInt() else 0 }, w, h, Bitmap.Config.ARGB_8888)

    /** Each step of light its own colour: violet is lost in the dark, green a middle grey, pink a skin in good light, red is burnt out. */
    fun falseColour(l: IntArray, w: Int, h: Int): Bitmap = Bitmap.createBitmap(IntArray(w * h) { i -> val v = l[i]
        when { v < 8 -> 0xFF5B1A8B.toInt(); v < 26 -> 0xFF1F5FD0.toInt(); v < 98 -> grey(v); v < 118 -> 0xFF39A845.toInt(); v < 138 -> grey(v); v < 158 -> 0xFFF08FA8.toInt(); v < 235 -> grey(v); v < 250 -> 0xFFF2D21B.toInt(); else -> 0xFFE02A1E.toInt() } }, w, h, Bitmap.Config.ARGB_8888)
    private fun grey(v: Int) = -0x1000000 or (v shl 16) or (v shl 8) or v

    /** The light of every column of the picture, dark at the foot and bright at the top. */
    fun wave(l: IntArray, w: Int, h: Int): Bitmap {
        val ow = 120; val oh = 64; val n = IntArray(ow * oh)
        for (y in 0 until h step 2) for (x in 0 until w) n[(oh - 1 - l[y * w + x] * (oh - 1) / 255) * ow + x * ow / w]++
        val top = max(1, h / 14)
        return Bitmap.createBitmap(IntArray(ow * oh) { i -> val a = (n[i] * 255 / top).coerceAtMost(255); if (n[i] == 0) 0x66000000 else -0x1000000 or (a / 2 shl 16) or (110 + a * 145 / 255 shl 8) or (a / 2) }, ow, oh, Bitmap.Config.ARGB_8888)
    }
}
