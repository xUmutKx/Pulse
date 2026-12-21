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
import androidx.compose.foundation.horizontalScroll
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

    /** Four colours of the cover, then black and white (with the photo and the blend all of them fit in one row, every circle whole). */
    const val STYLES = 6
    private const val COVER = 4

    /** The six card colours: four from the cover (vivid ones first, never two that look alike), black, white. */
    fun palette(art: Bitmap?): List<Int> {
        val out = ArrayList<Int>()
        fun add(c: Int?) {
            if (c == null || out.size >= COVER) return
            val hsl = FloatArray(3).also { ColorUtils.colorToHSL(c, it) }
            // a near-black or near-white swatch is left to the black and white circles
            if (hsl[2] < .08f || hsl[2] > .94f) return
            if (out.none { o -> rgbDist(o, c) < 46 }) out.add(c or 0xFF000000.toInt())
        }
        if (art != null) {
            val p = runCatching { androidx.palette.graphics.Palette.from(art).maximumColorCount(24).clearFilters().generate() }.getOrNull()
            if (p != null) {
                add(p.vibrantSwatch?.rgb); add(p.darkVibrantSwatch?.rgb); add(p.lightVibrantSwatch?.rgb)
                add(p.mutedSwatch?.rgb); add(p.darkMutedSwatch?.rgb); add(p.lightMutedSwatch?.rgb); add(p.dominantSwatch?.rgb)
                p.swatches.sortedByDescending { it.population }.forEach { add(it.rgb) }
            }
        }
        // a cover with few colours (or none): tints of the base colour fill the rest
        val base = baseColor(art)
        var k = 0
        while (out.size < COVER && k < 12) { add(ColorUtils.blendARGB(base, if (k % 2 == 0) 0xFF000000.toInt() else 0xFFFFFFFF.toInt(), .18f + .12f * (k / 2))); k++ }
        while (out.size < COVER) out.add(base)
        return out + 0xFF000000.toInt() + 0xFFFFFFFF.toInt()
    }

    private fun rgbDist(a: Int, b: Int): Int {
        val dr = android.graphics.Color.red(a) - android.graphics.Color.red(b)
        val dg = android.graphics.Color.green(a) - android.graphics.Color.green(b)
        val db = android.graphics.Color.blue(a) - android.graphics.Color.blue(b)
        return Math.sqrt((dr * dr + dg * dg + db * db).toDouble()).toInt()
    }

    /** The card alone as a picture with see-through corners and no background: the cover, the song, the chosen lines and a small mark, on [card]. */
    /** The cover, cropped to [w] x [h] and blurred: drawn down to a few dozen pixels and back up twice, so the colours run into each other. */
    fun blurred(art: Bitmap, w: Int, h: Int): Bitmap {
        val scale = maxOf(w.toFloat() / art.width, h.toFloat() / art.height)
        val sw = (w / scale).toInt().coerceIn(1, art.width); val sh = (h / scale).toInt().coerceIn(1, art.height)
        val src = android.graphics.Rect((art.width - sw) / 2, (art.height - sh) / 2, (art.width + sw) / 2, (art.height + sh) / 2)
        val f = Paint(Paint.FILTER_BITMAP_FLAG)
        val tw = 24; val th = (24f * h / w).toInt().coerceAtLeast(8)
        val tiny = Bitmap.createBitmap(tw, th, Bitmap.Config.ARGB_8888).also { Canvas(it).drawBitmap(art, src, android.graphics.Rect(0, 0, tw, th), f) }
        val mid = Bitmap.createBitmap(tw * 3, th * 3, Bitmap.Config.ARGB_8888).also { Canvas(it).drawBitmap(tiny, null, android.graphics.Rect(0, 0, tw * 3, th * 3), f) }
        val small = Bitmap.createBitmap(tw * 2, th * 2, Bitmap.Config.ARGB_8888).also { Canvas(it).drawBitmap(mid, null, android.graphics.Rect(0, 0, tw * 2, th * 2), f) }
        tiny.recycle(); mid.recycle()
        return small
    }

    fun render(title: String, artist: String, art: Bitmap?, lines: List<String>, card: Int, w: Int = 1080, photo: Boolean = false, blend: List<Int>? = null, blur: Boolean = false): Bitmap {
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
            val soft = blurred(art!!, w, h)
            c.save(); c.clipPath(clip)
            c.drawBitmap(soft, null, full, Paint(Paint.FILTER_BITMAP_FLAG))
            c.drawRect(full, Paint().apply { color = 0x73000000 })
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
        c.drawText(android.text.TextUtils.ellipsize(title, tp, room, android.text.TextUtils.TruncateAt.END).toString(), tx, y + 66f * k, tp)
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

/** The card's backgrounds, in the order of the circles: the blurred cover (the first, chosen when the page opens), black, the cover photo, the cover's colours blended. */
/** The card backgrounds: the blurred cover, or one of five flat colours of the cover (FLAT + 0..4). BLACK, PHOTO and BLEND are kept for older saved picks and fall back to the flat ones. */
object ShareLook { const val BLUR = 0; const val BLACK = 1; const val PHOTO = 2; const val BLEND = 3; const val FLAT = 10; const val GRAD = 30 }

/** Step two: the card alone, its background (the blurred cover, black, the cover photo, the blend), and Share. */
@Composable
fun LyricsSharePage(title: String, artist: String, art: androidx.compose.ui.graphics.ImageBitmap?, lines: List<String>, style: Int, onStyle: (Int) -> Unit, onShare: (Bitmap) -> Unit, modifier: Modifier = Modifier, busy: Boolean = false) {
    // a hardware bitmap cannot be read for its colours (the palette fell back to the blue-green): a software copy can
    val artBmp = remember(art) { art?.asAndroidBitmap()?.let { b -> if (android.os.Build.VERSION.SDK_INT >= 26 && b.config == Bitmap.Config.HARDWARE) b.copy(Bitmap.Config.ARGB_8888, false) else b } }
    val colors = remember(artBmp) { LyricsShare.palette(artBmp) }
    // the blurred cover, or one of five flat colours: the cover's two strongest, a dark and a light one of it, and black
    val flats = remember(colors) { listOf(colors[0], colors.getOrElse(1) { colors[0] }, androidx.core.graphics.ColorUtils.blendARGB(colors[0], 0xFF000000.toInt(), .62f), androidx.core.graphics.ColorUtils.blendARGB(colors[0], 0xFFFFFFFF.toInt(), .55f), 0xFF000000.toInt()) }
    // two-colour runs: the cover's colours into each other, or into black
    val grads = remember(colors) { val c1 = colors.getOrElse(1) { colors[0] }; val c2 = colors.getOrElse(2) { c1 }; listOf(listOf(colors[0], c1), listOf(colors[0], c2), listOf(c1, c2), listOf(colors[0], 0xFF000000.toInt())) }
    val look = when (style) { ShareLook.BLUR -> ShareLook.BLUR; in ShareLook.FLAT until ShareLook.FLAT + 5 -> style; in ShareLook.GRAD until ShareLook.GRAD + 4 -> style; ShareLook.BLACK -> ShareLook.FLAT + 4; else -> ShareLook.FLAT }
    val blur = look == ShareLook.BLUR
    val photo = false
    val blend: List<Int>? = if (look >= ShareLook.GRAD) grads[look - ShareLook.GRAD] else null
    val card = if (blur) LyricsShare.baseColor(artBmp) else if (blend != null) blend[0] else flats[look - ShareLook.FLAT]
    val bmp = remember(title, artist, artBmp, lines, look) { LyricsShare.render(title, artist, artBmp, lines, card, 720, photo, blend, blur) }
    val img = remember(bmp) { bmp.asImageBitmap() }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 28.dp, vertical = 14.dp), contentAlignment = Alignment.Center) {
            Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        }
        val thumb = remember(artBmp) { artBmp?.let { LyricsShare.blurred(it, 96, 96).asImageBitmap() } }
        @Composable fun circle(s: Int, content: @Composable () -> Unit) = Box(Modifier.size(40.dp).clip(CircleShape).border(if (s == look) 3.dp else 1.dp, if (s == look) Color.White else Color.White.copy(alpha = .4f), CircleShape).clickable { onStyle(s) }) { content() }
        Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            circle(ShareLook.BLUR) {
                if (thumb != null) Image(thumb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Box(Modifier.fillMaxSize().background(Color(LyricsShare.baseColor(null))))
            }
            flats.forEachIndexed { i, c -> circle(ShareLook.FLAT + i) { Box(Modifier.fillMaxSize().background(Color(c))) } }
            grads.forEachIndexed { i, g -> circle(ShareLook.GRAD + i) { Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(g[0]), Color(g[1]))))) } }
        }
        Row(Modifier.padding(vertical = 18.dp).clip(RoundedCornerShape(26.dp)).background(Color.White.copy(alpha = if (busy) .6f else 1f)).clickable(enabled = !busy) { onShare(LyricsShare.render(title, artist, artBmp, lines, card, photo = photo, blend = blend, blur = blur)) }.padding(horizontal = 34.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("share", Color.Black, 20.dp)
            Text(tr("Share", "Paylaş"), color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 10.dp))
        }
    }
}
