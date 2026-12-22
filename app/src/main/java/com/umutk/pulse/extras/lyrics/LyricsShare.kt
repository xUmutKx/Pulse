package com.umutk.pulse.extras.lyrics

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.graphics.ColorUtils
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import java.io.File

/** Sharing a few lines of the lyrics as a picture: the colours come from the cover, the text colour follows the card colour. */
object LyricsShare {
    private fun prefs(c: Context) = c.getSharedPreferences(LiveLyrics.PREFS, Context.MODE_PRIVATE)

    /** Off (the default): any lines can be picked. On: only lines that follow each other. */
    fun consecutive(c: Context) = prefs(c).getBoolean("share_consecutive", false)
    fun setConsecutive(c: Context, v: Boolean) { prefs(c).edit().putBoolean("share_consecutive", v).apply() }

    const val MAX_LINES = 10

    /** The line that plays at [positionMs] (the last one that has started), or the first written line when the lyrics have no times. */
    fun currentLine(res: LyricsResult, positionMs: Long): Int {
        val first = res.lines.indexOfFirst { it.text.isNotBlank() }.coerceAtLeast(0)
        if (!res.synced) return first
        val i = res.lines.indexOfLast { it.timeMs in 0..positionMs }
        if (i < 0) return first
        // an empty line (a pause) gives the next line with words
        return (i until res.lines.size).firstOrNull { res.lines[it].text.isNotBlank() } ?: i
    }
    /** The colour of the cover that stands out most; a calm blue-grey when there is no cover. */
    fun baseColor(art: Bitmap?): Int {
        if (art == null) return 0xFF3A6A78.toInt()
        val p = runCatching { androidx.palette.graphics.Palette.from(art).clearFilters().generate() }.getOrNull()
        return p?.vibrantSwatch?.rgb ?: p?.mutedSwatch?.rgb ?: p?.dominantSwatch?.rgb ?: 0xFF3A6A78.toInt()
    }

    private fun readable(bg: Int) = if (ColorUtils.calculateLuminance(bg) > .5) 0xFF111111.toInt() else 0xFFFFFFFF.toInt()

    /** The card alone as a picture with see-through corners and no background: the cover, the song, the chosen lines and a small mark, on [card]. */
    /** The cover, cropped to [w] x [h] and blurred for real (three box blurs, the same as a wide soft lens), so no blocks show when it is drawn large.
     *  [melt]: the colours run all the way into each other and stand out a little more, only a blend of the cover is left. */
    fun blurred(art: Bitmap, w: Int, h: Int, melt: Boolean = false): Bitmap {
        val scale = maxOf(w.toFloat() / art.width, h.toFloat() / art.height)
        val sw = (w / scale).toInt().coerceIn(1, art.width); val sh = (h / scale).toInt().coerceIn(1, art.height)
        val src = android.graphics.Rect((art.width - sw) / 2, (art.height - sh) / 2, (art.width + sw) / 2, (art.height + sh) / 2)
        val tw = 160; val th = (160f * h / w).toInt().coerceIn(40, 480)
        // down in two steps, so a large cover's fine detail does not turn into noise
        val half = Bitmap.createBitmap(tw * 2, th * 2, Bitmap.Config.ARGB_8888).also { Canvas(it).drawBitmap(art, src, android.graphics.Rect(0, 0, tw * 2, th * 2), Paint(Paint.FILTER_BITMAP_FLAG)) }
        val out = Bitmap.createScaledBitmap(half, tw, th, true).let { if (it.isMutable && it.config == Bitmap.Config.ARGB_8888) it else it.copy(Bitmap.Config.ARGB_8888, true) }
        if (half !== out) half.recycle()
        val px = IntArray(tw * th); out.getPixels(px, 0, tw, 0, 0, tw, th); val tmp = IntArray(px.size)
        val r = if (melt) 30 else 7
        repeat(3) { boxBlur(px, tmp, tw, th, r); boxBlur(tmp, px, th, tw, r) }
        if (melt) { val hsv = FloatArray(3); for (k in px.indices) { android.graphics.Color.colorToHSV(px[k], hsv); hsv[1] = (hsv[1] * 1.35f).coerceAtMost(1f); hsv[2] = (hsv[2] * 1.06f).coerceAtMost(1f); px[k] = android.graphics.Color.HSVToColor(hsv) } }
        out.setPixels(px, 0, tw, 0, 0, tw, th)
        return out
    }
    /** One pass along the rows, written turned by 90 degrees, so two calls make one whole pass. */
    private fun boxBlur(a: IntArray, b: IntArray, w: Int, h: Int, r: Int) {
        val n = 2 * r + 1
        for (y in 0 until h) {
            var rr = 0; var g = 0; var bl = 0; val o = y * w
            for (i in -r..r) { val c = a[o + i.coerceIn(0, w - 1)]; rr += c shr 16 and 255; g += c shr 8 and 255; bl += c and 255 }
            for (x in 0 until w) {
                b[x * h + y] = 0xFF000000.toInt() or (rr / n shl 16) or (g / n shl 8) or (bl / n)
                val c0 = a[o + (x - r).coerceAtLeast(0)]; val c1 = a[o + (x + r + 1).coerceAtMost(w - 1)]
                rr += (c1 shr 16 and 255) - (c0 shr 16 and 255); g += (c1 shr 8 and 255) - (c0 shr 8 and 255); bl += (c1 and 255) - (c0 and 255)
            }
        }
    }
    /** A second colour of the cover, far enough from [base]; a lighter or darker [base] when the cover has only one. */
    fun secondColor(art: Bitmap?, base: Int): Int {
        fun far(a: Int): Boolean { val d = maxOf(kotlin.math.abs((a shr 16 and 255) - (base shr 16 and 255)), kotlin.math.abs((a shr 8 and 255) - (base shr 8 and 255)), kotlin.math.abs((a and 255) - (base and 255))); return d > 60 }
        val p = art?.let { runCatching { androidx.palette.graphics.Palette.from(it).clearFilters().generate() }.getOrNull() }
        val l = p?.swatches.orEmpty().sortedByDescending { it.population * (.35f + it.hsl[1]) }.map { it.rgb }
        return l.firstOrNull { far(it) && ColorUtils.calculateLuminance(it) in .02..0.92 } ?: ColorUtils.blendARGB(base, if (ColorUtils.calculateLuminance(base) > .35) 0xFF000000.toInt() else 0xFFFFFFFF.toInt(), .45f)
    }

    fun render(title: String, artist: String, art: Bitmap?, lines: List<String>, card: Int, w: Int = 1080, photo: Boolean = false, blend: List<Int>? = null, blur: Boolean = false, blurDeep: Boolean = false): Bitmap {
        val onBlur = blur && art != null
        val onPhoto = photo && art != null
        // on the cover photo itself: a light cover gets a pale veil and dark writing, a dark cover a dark veil and white writing
        val lightPhoto = onPhoto && ColorUtils.calculateLuminance(Bitmap.createScaledBitmap(art!!, 1, 1, true).getPixel(0, 0)) > .5
        // the blended card: the cover's colours run into each other, darkened a little so white writing always reads
        val mix = blend?.takeIf { it.size >= 2 }?.map { ColorUtils.blendARGB(it, 0xFF000000.toInt(), .28f) }
        val ink = if (onBlur) 0xFFFFFFFF.toInt() else if (onPhoto) (if (lightPhoto) 0xFF111111.toInt() else 0xFFFFFFFF.toInt()) else if (mix != null) readable(ColorUtils.blendARGB(mix[0], mix[1], .5f)) else readable(card)
        val pad = 64f
        val text = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 62f * w / 1080f; typeface = Typeface.create("sans-serif", Typeface.BOLD) }
        val k = w / 1080f
        val textW = (w - 2 * pad * k).toInt()
        val layouts = lines.map { StaticLayout.Builder.obtain(it, 0, it.length, text, textW).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(0f, 1.08f).build() }
        val gap = 34f * k
        val head = (150f + 56f) * k
        val body = layouts.sumOf { it.height.toDouble() }.toFloat() + gap * (layouts.size - 1).coerceAtLeast(0)
        val foot = (40f + 56f) * k
        val h = (pad * k + head + body + foot + pad * k).toInt()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), 56f * k, 56f * k, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = card
            if (mix != null) shader = android.graphics.LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), mix.toIntArray(), null, android.graphics.Shader.TileMode.CLAMP)
        })
        if (mix != null && mix.size >= 3) {
            // a soft glow of a third colour from the top right, so the card is not a plain two-colour ramp
            val g = android.graphics.RadialGradient(w * .85f, h * .15f, maxOf(w, h) * .7f, intArrayOf(ColorUtils.setAlphaComponent(mix[2], 200), ColorUtils.setAlphaComponent(mix[2], 0)), null, android.graphics.Shader.TileMode.CLAMP)
            c.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), 56f * k, 56f * k, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = g })
        }
        if (onPhoto) {
            // the cover fills the card (centre crop), then the veil keeps the writing readable
            val full = RectF(0f, 0f, w.toFloat(), h.toFloat())
            val clip = android.graphics.Path().apply { addRoundRect(full, 56f * k, 56f * k, android.graphics.Path.Direction.CW) }
            val scale = maxOf(w.toFloat() / art!!.width, h.toFloat() / art.height)
            val sw = (w / scale).toInt().coerceAtMost(art.width); val sh = (h / scale).toInt().coerceAtMost(art.height)
            val src = android.graphics.Rect((art.width - sw) / 2, (art.height - sh) / 2, (art.width + sw) / 2, (art.height + sh) / 2)
            c.save(); c.clipPath(clip)
            c.drawBitmap(art, src, full, Paint(Paint.FILTER_BITMAP_FLAG))
            c.drawRect(full, Paint().apply { color = if (lightPhoto) 0x99FFFFFF.toInt() else 0x99000000.toInt() })
            c.restore()
        }
        if (onBlur) {
            // the cover blurred over the whole card, darkened so the white writing reads; the sharp cover stays as the small picture beside the song
            val full = RectF(0f, 0f, w.toFloat(), h.toFloat())
            val clip = android.graphics.Path().apply { addRoundRect(full, 56f * k, 56f * k, android.graphics.Path.Direction.CW) }
            val soft = blurred(art!!, w, h, blurDeep)
            c.save(); c.clipPath(clip)
            c.drawBitmap(soft, null, full, Paint(Paint.FILTER_BITMAP_FLAG))
            c.drawRect(full, Paint().apply { color = if (blurDeep) 0x4D000000 else 0x66000000 })
            c.restore()
            soft.recycle()
        }
        var y = pad * k
        val left = pad * k
        if (art != null && !onPhoto) {
            val r = RectF(left, y, left + 150f * k, y + 150f * k)
            val clip = android.graphics.Path().apply { addRoundRect(r, 18f * k, 18f * k, android.graphics.Path.Direction.CW) }
            c.save(); c.clipPath(clip); c.drawBitmap(art, null, r, Paint(Paint.FILTER_BITMAP_FLAG)); c.restore()
        }
        val tx = left + (if (art != null && !onPhoto) (150f + 28f) * k else 0f)
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 50f * k; typeface = Typeface.create("sans-serif", Typeface.BOLD) }
        val ap = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = ColorUtils.setAlphaComponent(ink, 170); textSize = 42f * k; typeface = Typeface.create("sans-serif", Typeface.BOLD) }
        val room = w - pad * k - tx
        c.drawText(android.text.TextUtils.ellipsize(com.umutk.pulse.extras.music.shownTitle(title), tp, room, android.text.TextUtils.TruncateAt.END).toString(), tx, y + 66f * k, tp)
        c.drawText(android.text.TextUtils.ellipsize(artist, ap, room, android.text.TextUtils.TruncateAt.END).toString(), tx, y + 124f * k, ap)
        y += head
        for (l in layouts) { c.save(); c.translate(left, y); l.draw(c); c.restore(); y += l.height + gap }
        val mp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = ColorUtils.setAlphaComponent(ink, 150); textSize = 40f * k; typeface = Typeface.create("sans-serif", Typeface.BOLD) }
        c.drawText("Pulse", left, h - pad * k - 4f * k, mp)
        return bmp
    }

    /** Hands the picture to the share sheet. */
    fun share(ctx: Context, bmp: Bitmap) = shareWith(ctx, bmp, null, null)

    private fun shareWith(ctx: Context, bmp: Bitmap, text: String?, audio: android.net.Uri?) {
        val f = File(ctx.cacheDir, "lyrics-share/lyrics-${System.currentTimeMillis()}.png").apply { parentFile?.mkdirs() }
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val u = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
        val send = if (audio != null) Intent(Intent.ACTION_SEND_MULTIPLE).setType("*/*").putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf(u, audio))
            else Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, u)
        if (text != null) send.putExtra(Intent.EXTRA_TEXT, text)
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** The song's own address: Spotify first, YouTube Music when Spotify has none (null when neither finds it). */
    suspend fun songLink(ctx: Context, title: String, artist: String): String? = kotlinx.coroutines.withTimeoutOrNull(8000) {
        fun n(s: String) = s.lowercase().replace(Regex("\\(.*?\\)|\\[.*?\\]"), "").replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
        val t = n(title); val a = n(artist)
        fun same(tt: String, aa: String) = n(tt).let { it == t || it.startsWith(t) || t.startsWith(it) } && (a.isEmpty() || n(aa).let { it.contains(a) || a.contains(it) })
        val q = listOf(artist, title).filter { it.isNotBlank() }.joinToString(" ")
        val sp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { com.umutk.pulse.extras.spotify.SpotifyApi(ctx).search(q) }.getOrDefault(emptyList())
        }.firstOrNull { same(it.title, it.artist) }
        val spUrl = sp?.url?.takeIf { it.startsWith("https://") } ?: sp?.uri?.substringAfter("spotify:track:", "")?.takeIf { it.isNotBlank() && !it.contains(':') }?.let { "https://open.spotify.com/track/$it" }
        if (spUrl != null) return@withTimeoutOrNull spUrl
        val yt = runCatching { com.umutk.pulse.extras.music.OnlineMusic.youtube(ctx, q) }.getOrDefault(emptyList())
        (yt.firstOrNull { same(it.title, it.artist) } ?: yt.firstOrNull())?.ytId?.let { "https://music.youtube.com/watch?v=$it" }
    }

    /** The playing song's audio file, as an address another app may read (null for a song that is not on the phone). */
    private fun audioUri(ctx: Context, path: String?): android.net.Uri? {
        if (path.isNullOrBlank()) return null
        if (path.startsWith("content://")) return android.net.Uri.parse(path)
        val f = File(path.removePrefix("file://")).takeIf { it.isFile } ?: return null
        return runCatching { FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f) }.getOrNull()
    }

    /** The card with the song: its Spotify (or YouTube Music) address when one is found, otherwise the song's own file from the phone. */
    suspend fun shareSong(ctx: Context, bmp: Bitmap, title: String, artist: String, localPath: String?) {
        val link = runCatching { songLink(ctx, title, artist) }.getOrNull()
        val text = listOf(title, artist).filter { it.isNotBlank() }.joinToString(" - ").let { if (link != null) "$it\n$link" else it }.ifBlank { null }
        val audio = if (link == null) audioUri(ctx, localPath) else null
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { shareWith(ctx, bmp, text, audio) }
    }
}

/** Step one of the share: the lines as a list; tap the ones to share (a picked line turns dark), then Continue. */
@Composable
fun LyricsSelect(res: LyricsResult, selected: Set<Int>, onToggle: (Int) -> Unit, onContinue: () -> Unit, modifier: Modifier = Modifier, startAt: Int = 0) {
    // the list opens at the line that plays now, not at the top of the song
    val list = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = startAt.coerceIn(0, (res.lines.size - 1).coerceAtLeast(0)))
    Box(modifier) {
        Column(Modifier.fillMaxSize()) {
            Text(
                if (selected.isEmpty()) tr("Select lyrics", "Söz seç") else tr("${selected.size} lines selected", "${selected.size} satır seçildi"),
                color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 14.dp, bottom = 8.dp),
            )
            LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp), state = list, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(res.lines) { i, l ->
                    if (l.text.isNotBlank()) {
                        val on = i in selected
                        Text(
                            l.text, color = if (on) Color.White else Color.White.copy(alpha = .8f), fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 26.sp,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (on) Color.Black else Color.White.copy(alpha = .1f)).clickable { onToggle(i) }.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
                item { Box(Modifier.size(90.dp)) }
            }
        }
        Text(
            tr("Continue", "Devam"), color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp).clip(RoundedCornerShape(26.dp)).background(if (selected.isEmpty()) Color.White.copy(alpha = .4f) else Color.White)
                .clickable(enabled = selected.isNotEmpty()) { onContinue() }.padding(horizontal = 40.dp, vertical = 13.dp),
        )
    }
}

/** The card's six backgrounds, in the order of the circles: the cover blurred, the cover melted into a blend of its colours, the cover itself,
 *  then three flat ones: the cover's main colour, its second colour and black. */
object ShareLook { const val BLUR = 0; const val BLEND = 1; const val PHOTO = 2; const val BASE = 3; const val SECOND = 4; const val BLACK = 5 }

/** Step two: the card alone, its background (one of the six above), and Share — one row, every circle in view, no scrolling. */
@Composable
fun LyricsSharePage(title: String, artist: String, art: androidx.compose.ui.graphics.ImageBitmap?, lines: List<String>, style: Int, onStyle: (Int) -> Unit, onShare: (Bitmap) -> Unit, modifier: Modifier = Modifier, busy: Boolean = false) {
    // a hardware bitmap cannot be read for its colours: a software copy can
    val artBmp = remember(art) { art?.asAndroidBitmap()?.let { b -> if (android.os.Build.VERSION.SDK_INT >= 26 && b.config == Bitmap.Config.HARDWARE) b.copy(Bitmap.Config.ARGB_8888, false) else b } }
    // the one colour every circle is built from, so the picker always matches the cover shown above it
    val base = remember(artBmp) { LyricsShare.baseColor(artBmp) }
    val second = remember(artBmp, base) { LyricsShare.secondColor(artBmp, base) }
    val look = style.coerceIn(ShareLook.BLUR, ShareLook.BLACK)
    val blur = look == ShareLook.BLUR || look == ShareLook.BLEND
    val deep = look == ShareLook.BLEND; val photo = look == ShareLook.PHOTO
    val card = when (look) { ShareLook.SECOND -> second; ShareLook.BLACK -> 0xFF000000.toInt(); else -> base }
    val bmp = remember(title, artist, artBmp, lines, look) { LyricsShare.render(title, artist, artBmp, lines, card, 720, photo = photo, blur = blur, blurDeep = deep) }
    val img = remember(bmp) { bmp.asImageBitmap() }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 28.dp, vertical = 14.dp), contentAlignment = Alignment.Center) {
            Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        }
        val thumb = remember(artBmp) { artBmp?.let { LyricsShare.blurred(it, 96, 96).asImageBitmap() } }
        val melt = remember(artBmp) { artBmp?.let { LyricsShare.blurred(it, 96, 96, true).asImageBitmap() } }
        @Composable fun circle(s: Int, content: @Composable () -> Unit) = Box(Modifier.size(44.dp).clip(CircleShape).border(if (s == look) 3.dp else 1.dp, if (s == look) Color.White else Color.White.copy(alpha = .4f), CircleShape).clickable { onStyle(s) }) { content() }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            circle(ShareLook.BLUR) { if (thumb != null) Image(thumb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Box(Modifier.fillMaxSize().background(Color(base))) }
            circle(ShareLook.BLEND) { if (melt != null) Image(melt, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Box(Modifier.fillMaxSize().background(Color(second))) }
            circle(ShareLook.PHOTO) { if (art != null) Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = .2f))) }
            circle(ShareLook.BASE) { Box(Modifier.fillMaxSize().background(Color(base))) }
            circle(ShareLook.SECOND) { Box(Modifier.fillMaxSize().background(Color(second))) }
            circle(ShareLook.BLACK) { Box(Modifier.fillMaxSize().background(Color.Black)) }
        }
        Row(Modifier.padding(vertical = 18.dp).clip(RoundedCornerShape(26.dp)).background(Color.White.copy(alpha = if (busy) .6f else 1f)).clickable(enabled = !busy) { onShare(LyricsShare.render(title, artist, artBmp, lines, card, photo = photo, blur = blur, blurDeep = deep)) }.padding(horizontal = 34.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("share", Color.Black, 20.dp)
            Text(tr("Share", "Paylaş"), color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 10.dp))
        }
    }
}
