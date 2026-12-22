package com.umutk.pulse.extras.music.stats

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin

/**
 * The art of the year story: every opening picks one style (never the same one twice in a row) and its colours.
 * CARD: a collectible card (bright rim, round photo, big name, sparkles). LIQUID: flowing colour bands over the top, the numbers on a dark ground.
 * COLLAGE: tilted covers thrown together over a glow. POSTER: one flat bright colour inside a thick black frame, two columns of lists.
 */
internal enum class ArtStyle { CARD, LIQUID, COLLAGE, POSTER, AURORA, RAYS, BUBBLES, WRAPPED }

/** The styles whose closing page is the grid of cells (the liquid one's) and whose top songs come as a collage. */
internal val ArtStyle.gridSummary get() = this == ArtStyle.LIQUID || this == ArtStyle.AURORA || this == ArtStyle.RAYS || this == ArtStyle.BUBBLES

internal class Art(val style: ArtStyle, val cols: List<Color>, val ground: Color, val ink: Color, val accent: Color, val seed: Int)

private val LIQUID_SETS = listOf(
    listOf(Color(0xFF4C1D95), Color(0xFF22D3EE), Color(0xFFA3E635), Color(0xFFF59E0B), Color(0xFF1E1B4B)),
    listOf(Color(0xFFB91C1C), Color(0xFF10B981), Color(0xFF6366F1), Color(0xFFFDE68A), Color(0xFF111827)),
    listOf(Color(0xFF2563EB), Color(0xFFF472B6), Color(0xFF34D399), Color(0xFFFACC15), Color(0xFF0B1020)),
    listOf(Color(0xFFFF5F6D), Color(0xFF00C9A7), Color(0xFF3A0CA3), Color(0xFFFFC371), Color(0xFF14101F)),
)
private val POSTER_SETS = listOf(
    Color(0xFFD9F45B) to Color.Black, Color(0xFF4B2BFF) to Color.White, Color(0xFF8AF3C6) to Color.Black,
    Color(0xFFFF8AD8) to Color.Black, Color(0xFFFF6A3D) to Color.Black, Color(0xFF1C1C1C) to Color(0xFFD9F45B),
)
/** Wrapped: loud flat colours, big shapes, a ground of one of them (black in AMOLED). */
private val WRAPPED_SETS = listOf(
    Color(0xFF2D46B9) to listOf(Color(0xFF1ED760), Color(0xFFFF6EC7), Color(0xFFF6FF4D), Color(0xFF1ED760)),
    Color(0xFF6B2CF5) to listOf(Color(0xFFF6FF4D), Color(0xFF1ED760), Color(0xFFFF5A1F), Color(0xFFF6FF4D)),
    Color(0xFFE91429) to listOf(Color(0xFFFFC864), Color(0xFF2D46B9), Color(0xFFFF6EC7), Color(0xFFFFC864)),
    Color(0xFF0D7377) to listOf(Color(0xFFCDF564), Color(0xFFFF6EC7), Color(0xFF6B2CF5), Color(0xFFCDF564)),
)
private val ACCENTS = listOf(Color(0xFFB9A8FF), Color(0xFFFF9A8B), Color(0xFF9BE7C4), Color(0xFFFFD27A), Color(0xFF8FD3FF))
private val RIMS = listOf(
    listOf(Color(0xFFFFB547), Color(0xFF8EE3F5), Color(0xFF7B5CFA), Color(0xFFC6F3A0)),
    listOf(Color(0xFFFF7EB3), Color(0xFFFFD36E), Color(0xFF7AF5FF), Color(0xFF9C7BFF)),
    listOf(Color(0xFF00F5A0), Color(0xFF00D9F5), Color(0xFF7B61FF), Color(0xFFFF61D2)),
)

/** A new style for this opening. Windows 10 stays flat (the poster); AMOLED keeps a pure black ground (no poster). */
internal fun pickArt(c: Context, look: String): Art {
    val p = c.getSharedPreferences("music_recap_art", Context.MODE_PRIVATE)
    val allowed = when (look) {
        "win10" -> listOf(ArtStyle.POSTER)
        "amoled" -> ArtStyle.values().filter { it != ArtStyle.POSTER }
        else -> ArtStyle.values().toList()
    }
    val last = p.getInt("last", -1)
    val lastSet = p.getInt("lastSet", -1)
    val rnd = java.util.Random()
    val pool = allowed.filter { it.ordinal != last }.ifEmpty { allowed }
    // the Spotify look of the player: the recap is always its Wrapped
    val spotify = c.getSharedPreferences("music_hub", Context.MODE_PRIVATE).getString("look", "") == "SPOTIFY"
    val st = if (spotify && look != "win10") ArtStyle.WRAPPED else pool[rnd.nextInt(pool.size)]
    val black = look == "amoled"
    val accent = ACCENTS[rnd.nextInt(ACCENTS.size)]
    fun idx(n: Int): Int { var i = rnd.nextInt(n); if (n > 1 && i == lastSet) i = (i + 1) % n; return i }
    val art = when (st) {
        ArtStyle.CARD -> { val i = idx(RIMS.size); Art(st, RIMS[i], if (black) Color.Black else Color(0xFF17132E), Color.White, accent, rnd.nextInt()) to i }
        ArtStyle.LIQUID -> { val i = idx(LIQUID_SETS.size); Art(st, LIQUID_SETS[i], if (black) Color.Black else Color(0xFF161616), Color.White, accent, rnd.nextInt()) to i }
        ArtStyle.COLLAGE -> { val i = idx(LIQUID_SETS.size); Art(st, LIQUID_SETS[i], if (black) Color.Black else Color(0xFF1B1B1F), Color.White, accent, rnd.nextInt()) to i }
        ArtStyle.AURORA, ArtStyle.RAYS, ArtStyle.BUBBLES -> { val i = idx(LIQUID_SETS.size); Art(st, LIQUID_SETS[i], if (black) Color.Black else Color(0xFF0E0E14), Color.White, accent, rnd.nextInt()) to i }
        ArtStyle.WRAPPED -> { val i = idx(WRAPPED_SETS.size); val (g, cs) = WRAPPED_SETS[i]; Art(st, cs, if (black) Color.Black else g, Color.White, cs[0], rnd.nextInt()) to i }
        ArtStyle.POSTER -> {
            // Windows 10 keeps to its own flat colours
            val sets = if (look == "win10") listOf(Color(0xFF0078D7) to Color.White, Color(0xFF107C10) to Color.White, Color(0xFFFFB900) to Color.Black, Color(0xFFE81123) to Color.White) else POSTER_SETS
            val i = idx(sets.size); val (bg, ink) = sets[i]; Art(st, listOf(bg), bg, ink, ink, rnd.nextInt()) to i
        }
    }
    p.edit().putInt("last", st.ordinal).putInt("lastSet", art.second).apply()
    return art.first
}

/** The page's ground in the chosen style; [drift] moves it slowly. */
@Composable
internal fun ArtGround(a: Art, drift: Float) {
    val grain = remember(a.seed) { val r = java.util.Random(a.seed.toLong()); List(900) { Offset(r.nextFloat(), r.nextFloat()) } }
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        drawRect(a.ground)
        when (a.style) {
            ArtStyle.CARD -> {
                val c1 = Offset(w * (.25f + .45f * drift), h * .25f)
                drawCircle(Brush.radialGradient(listOf(a.cols[2].copy(alpha = .5f), Color.Transparent), c1, w * .9f), w * .9f, c1)
                val c2 = Offset(w * (.85f - .3f * drift), h * .85f)
                drawCircle(Brush.radialGradient(listOf(a.cols[1].copy(alpha = .28f), Color.Transparent), c2, w * .7f), w * .7f, c2)
                sparkles(grain, drift)
            }
            ArtStyle.LIQUID -> liquid(a.cols, drift, 0f, h * .55f, a.ground)
            ArtStyle.COLLAGE -> {
                liquid(a.cols, drift, h * .12f, h * .62f, a.ground, fadeTop = true)
            }
            // soft curtains of light that sway across the top
            ArtStyle.AURORA -> for (k in 0 until a.cols.size - 1) {
                val cx = w * (.5f + .45f * sin((drift * 2 * PI + k * 1.9f).toFloat()))
                val cy = h * (.18f + .1f * k)
                drawOval(Brush.radialGradient(listOf(a.cols[k].copy(alpha = .55f), Color.Transparent), Offset(cx, cy), w * .7f),
                    Offset(cx - w * .7f, cy - h * .12f), androidx.compose.ui.geometry.Size(w * 1.4f, h * .24f))
            }
            // a slowly turning sunburst from below the top edge
            ArtStyle.RAYS -> {
                val c0 = Offset(w / 2, h * .12f); val n = 18
                for (i in 0 until n) {
                    val a0 = (i.toFloat() / n + drift * .08f) * 2f * PI.toFloat(); val a1 = a0 + PI.toFloat() / n
                    val rr = h * 1.2f
                    val path = Path().apply { moveTo(c0.x, c0.y); lineTo(c0.x + kotlin.math.cos(a0) * rr, c0.y + sin(a0) * rr); lineTo(c0.x + kotlin.math.cos(a1) * rr, c0.y + sin(a1) * rr); close() }
                    drawPath(path, a.cols[i % (a.cols.size - 1)].copy(alpha = .22f))
                }
                drawCircle(Brush.radialGradient(listOf(a.cols[0].copy(alpha = .7f), Color.Transparent), c0, w * .5f), w * .5f, c0)
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, a.ground), h * .35f, h * .7f), Offset(0f, h * .35f), androidx.compose.ui.geometry.Size(w, h * .65f))
            }
            // coloured bubbles rising and swaying
            ArtStyle.BUBBLES -> grain.take(36).forEachIndexed { i, p ->
                val y = ((p.y - drift * (.4f + (i % 5) * .12f)) % 1f + 1f) % 1f
                val x = p.x + .03f * sin((drift * 2 * PI + i).toFloat())
                val rad = (10f + (i % 7) * 9f) * density
                val col = a.cols[i % (a.cols.size - 1)]
                drawCircle(Brush.radialGradient(listOf(col.copy(alpha = .75f), col.copy(alpha = .1f)), Offset(x * w - rad * .3f, y * h - rad * .3f), rad * 1.2f), rad, Offset(x * w, y * h))
            }
            // Wrapped: a huge ring, a stack of thick stripes and a zigzag, in loud flat colours that slide slowly
            ArtStyle.WRAPPED -> {
                val sw = w * .09f
                drawCircle(a.cols[0], w * .42f, Offset(w * (.95f - .15f * drift), h * .16f), style = Stroke(sw))
                for (k in 0 until 4) {
                    val y = h * (.78f + k * .055f) + drift * h * .02f
                    drawLine(a.cols[k % a.cols.size], Offset(-w * .1f + drift * w * .08f, y), Offset(w * (.55f + k * .1f), y - w * .25f), sw * .55f, StrokeCap.Butt)
                }
                val zig = Path().apply {
                    val y0 = h * (.08f + .02f * drift); moveTo(-10f, y0)
                    var x = 0f; var up = true
                    while (x < w * .6f) { x += w * .07f; lineTo(x, if (up) y0 - w * .06f else y0); up = !up }
                }
                drawPath(zig, a.cols[1], style = Stroke(sw * .35f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                drawCircle(a.cols[2], w * .07f, Offset(w * .12f, h * (.62f - .04f * drift)))
            }
            ArtStyle.POSTER -> {
                val inset = 10.dp.toPx()
                drawRoundRect(Color.Black, Offset(inset, inset), androidx.compose.ui.geometry.Size(w - inset * 2, h - inset * 2),
                    androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()), style = Stroke(7.dp.toPx()))
            }
        }
        if (a.style == ArtStyle.LIQUID || a.style == ArtStyle.COLLAGE || a.style == ArtStyle.AURORA) {
            // film grain over the colour
            drawPoints(grain.map { Offset(it.x * w, it.y * h) }, PointMode.Points, Color.White.copy(alpha = .10f), strokeWidth = 2.5f)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.sparkles(pts: List<Offset>, drift: Float) {
    pts.take(70).forEachIndexed { i, p ->
        val a = (.25f + .75f * ((sin((drift * 2 * PI + i).toFloat()) + 1f) / 2f)) * .7f
        drawCircle(Color.White.copy(alpha = a), (1.2f + (i % 3)) * density, Offset(p.x * size.width, p.y * size.height))
    }
}

/** Flowing bands of colour between [top] and [bottom], fading into the ground at the bottom (and the top with [fadeTop]). */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.liquid(cols: List<Color>, drift: Float, top: Float, bottom: Float, ground: Color, fadeTop: Boolean = false) {
    val w = size.width
    val band = bottom - top
    drawRect(cols.last(), Offset(0f, top), androidx.compose.ui.geometry.Size(w, band))
    val n = cols.size - 1
    for (k in 0 until n) {
        val base = top + band * (k + .3f) / n
        val amp = band * .09f
        val ph = drift * 2f * PI.toFloat() + k * 1.7f
        val path = Path().apply {
            moveTo(0f, bottom)
            var x = 0f
            while (x <= w + 8f) {
                val y = base + amp * sin(x / w * 2.6f * PI.toFloat() + ph) + amp * .5f * sin(x / w * 5.3f * PI.toFloat() - ph * 1.3f)
                lineTo(x, y); x += 8f
            }
            lineTo(w, bottom); close()
        }
        drawPath(path, Brush.verticalGradient(listOf(cols[k], cols[(k + 1) % cols.size].copy(alpha = .85f)), base - amp, bottom))
    }
    val fade = 90.dp.toPx()
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, ground), bottom - fade, bottom), Offset(0f, bottom - fade), androidx.compose.ui.geometry.Size(w, fade))
    if (fadeTop) drawRect(Brush.verticalGradient(listOf(ground, Color.Transparent), top, top + fade), Offset(0f, top), androidx.compose.ui.geometry.Size(w, fade))
}

/** Text turned on its side (the card's edge label). */
private fun Modifier.sideways() = this.layout { m, _ ->
    val p = m.measure(Constraints())
    layout(p.height, p.width) { p.place(-(p.width / 2 - p.height / 2), -(p.height / 2 - p.width / 2)) }
}.rotate(90f)

/** The path of a song by [artist] (its cover stands for the artist): one of the year's top songs first, else any song of the library. */
internal fun artistPath(r: YearRecap, artist: String?): String? {
    if (artist.isNullOrBlank()) return null
    val ts = com.umutk.pulse.extras.music.MusicLibrary.tracks.value
    val byPath = ts.associateBy { it.path }
    return r.songPaths.firstOrNull { byPath[it]?.artist == artist } ?: ts.firstOrNull { it.artist == artist }?.path
}

@Composable
internal fun ArtCover(path: String?, size: Dp, page: Int, shape: Shape = RoundedCornerShape(6.dp), tilt: Float = 0f, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val t = remember(path) { path?.let { p -> com.umutk.pulse.extras.music.MusicLibrary.tracks.value.firstOrNull { it.path == p } } }
    val img by produceState<ImageBitmap?>(null, t) { value = t?.let { withContext(Dispatchers.IO) { runCatching { com.umutk.pulse.extras.music.trackArt(ctx, it) }.getOrNull() } } }
    val pop = remember(page, path) { Animatable(0f) }
    LaunchedEffect(page, path) { pop.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
    Box(modifier.size(size).graphicsLayer { rotationZ = tilt * pop.value; scaleX = .7f + .3f * pop.value; scaleY = scaleX; alpha = pop.value }
        .clip(shape).background(Color(0xFF2A2A2A)), contentAlignment = Alignment.Center) {
        val i = img
        if (i != null) Image(i, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else OwnCover(path ?: "", size)
    }
}

/**
 * A song with no picture anywhere: a cover drawn here from the song's own name (the same name always gives the same colours), so the page never shows a bare note.
 */
@Composable
internal fun OwnCover(key: String, size: Dp) {
    val h = key.hashCode()
    fun col(n: Int, l: Float) = Color.hsv(Math.floorMod(h ushr n, 360).toFloat(), .62f, l)
    val a = col(0, .85f); val b = col(9, .55f); val c = col(17, .95f)
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
        drawRect(androidx.compose.ui.graphics.Brush.linearGradient(listOf(a, b), androidx.compose.ui.geometry.Offset.Zero, androidx.compose.ui.geometry.Offset(this.size.width, this.size.height)))
        val w = this.size.width
        drawCircle(c.copy(alpha = .35f), w * (.25f + ((h ushr 5) % 20) / 100f), androidx.compose.ui.geometry.Offset(w * (.2f + ((h ushr 3) % 60) / 100f), w * .3f))
        drawCircle(Color.White.copy(alpha = .14f), w * .38f, androidx.compose.ui.geometry.Offset(w * .75f, w * .8f))
    }
    PIcon("music", Color.White.copy(alpha = .9f), size / 3)
}

/** The small mark at the foot of every page (the app's own, not a borrowed logo). */
@Composable
internal fun ArtFoot(a: Art) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(a.accent), contentAlignment = Alignment.Center) {
            PIcon("music", if (a.style == ArtStyle.POSTER) a.ground else Color.Black, 18.dp)
        }
        Spacer(Modifier.weight(1f))
        Text("PULSE · RECAP", color = a.accent, fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
    }
}

/** The collectible card: a bright rim, the round photo, the big name, two numbers and the side label. */
@Composable
internal fun ArtTradingCard(a: Art, page: Int, drift: Float, photo: String?, name: String, kicker: String, side: String, stats: List<Pair<String, String>>) {
    val shape = RoundedCornerShape(topStart = 84.dp, topEnd = 22.dp, bottomEnd = 22.dp, bottomStart = 22.dp)
    val grain = remember(a.seed) { val r = java.util.Random(a.seed.toLong() + 7); List(70) { Offset(r.nextFloat(), r.nextFloat()) } }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(kicker, color = a.accent, fontSize = 22.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(bottom = 14.dp))
        Box(Modifier.fillMaxWidth().aspectRatio(.7f).clip(shape)
            .background(Brush.linearGradient(a.cols, Offset(0f, 0f), Offset(900f, 1500f)))
            .padding(4.dp).clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF2A2163), Color(0xFF3E2FB0), Color(0xFF6A4BD9)), Offset(0f, 1400f * drift), Offset(1000f, 1600f)))) {
            Canvas(Modifier.fillMaxSize()) { sparkles(grain, drift) }
            Row(Modifier.fillMaxSize()) {
                Column(Modifier.weight(1f).fillMaxHeight().padding(start = 18.dp, top = 22.dp, bottom = 18.dp)) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        ArtCover(photo, 190.dp, page, CircleShape, modifier = Modifier.border(3.dp, Color.White.copy(alpha = .85f), CircleShape))
                    }
                    Text(name, color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Black, lineHeight = 46.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, letterSpacing = (-1).sp)
                    Box(Modifier.padding(vertical = 10.dp).fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = .8f)))
                    Row {
                        stats.take(2).forEach { (k, v) ->
                            Column(Modifier.weight(1f)) {
                                Text(k.uppercase(), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black, lineHeight = 12.sp)
                                Text(v, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
                Box(Modifier.width(40.dp).fillMaxHeight().padding(vertical = 18.dp), contentAlignment = Alignment.Center) {
                    Text(side, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp, maxLines = 1, modifier = Modifier.sideways())
                }
            }
        }
    }
}

/** Tilted covers thrown together (top songs or the album and the songs). */
@Composable
internal fun ArtCollage(paths: List<String?>, page: Int, height: Dp) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(height)) {
        val w = maxWidth
        val spots = listOf(Triple(.02f, .05f, -4f), Triple(.45f, .0f, 5f), Triple(.18f, .42f, 3f), Triple(.58f, .5f, -6f), Triple(.38f, .62f, 8f))
        paths.take(5).forEachIndexed { i, p ->
            val (x, y, t) = spots[i]
            val s = if (i == 0) w * .5f else w * .38f
            Box(Modifier.offset(w * x, height * y)) {
                val d = remember(page) { Animatable(0f) }
                LaunchedEffect(page) { delay(i * 140L); d.animateTo(1f, tween(500)) }
                Box(Modifier.graphicsLayer { alpha = d.value; translationY = (1f - d.value) * 80f }) { ArtCover(p, s, page, RoundedCornerShape(3.dp), t) }
            }
        }
    }
}

/** A grid cell of the summary: a small label, a big value and a line under it. */
@Composable
internal fun ArtCell(a: Art, label: String, value: String, sub: String?, modifier: Modifier = Modifier) {
    Column(modifier.padding(bottom = 18.dp)) {
        Text(label, color = a.ink.copy(alpha = .8f), fontSize = 13.sp)
        Text(value, color = a.accent, fontSize = 26.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (sub != null) Text(sub, color = a.ink.copy(alpha = .85f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A numbered column (the poster's and the collage's lists). */
@Composable
internal fun ArtNumbered(a: Art, title: String, rows: List<String>, modifier: Modifier = Modifier, big: Boolean = false) {
    Column(modifier) {
        Text(title, color = a.ink.copy(alpha = .8f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp))
        rows.take(5).forEachIndexed { i, s ->
            Row(Modifier.padding(vertical = 2.dp)) {
                Text("${i + 1}", color = a.accent, fontSize = if (big) 18.sp else 15.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(22.dp))
                Text(s, color = a.accent, fontSize = if (big) 18.sp else 15.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (rows.isEmpty()) Text("—", color = a.accent, fontSize = 18.sp, fontWeight = FontWeight.Black)
    }
}

/**
 * The closing page in the style's own form: the card, the liquid grid, the collage list or the poster.
 */
@Composable
internal fun ArtSummary(r: YearRecap, a: Art, page: Int, drift: Float) {
    val topArtist = r.artists.firstOrNull()?.first
    val topSong = r.songs.firstOrNull()
    val min = "%,d".format(r.minutes)
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        when (a.style) {
            ArtStyle.CARD -> ArtTradingCard(a, page, drift, artistPath(r, topArtist) ?: r.songPaths.firstOrNull(), topArtist ?: "${r.year}",
                tr("Your year in music", "Müzikle geçen yılın"), "${r.year} RECAP · #1",
                listOf(tr("Minutes", "Dakika") to min, tr("Plays", "Dinleme") to "${r.plays}"))
            ArtStyle.LIQUID, ArtStyle.AURORA, ArtStyle.RAYS, ArtStyle.BUBBLES -> {
                ArtCollage(listOf(r.albumPath) + r.songPaths.take(3), page, 250.dp)
                Spacer(Modifier.height(18.dp))
                Row { ArtCell(a, tr("Top artist", "En çok dinlenen sanatçı"), topArtist ?: "—", r.artists.firstOrNull()?.let { "${it.second / 60_000L} " + tr("min", "dk") }, Modifier.weight(1f))
                    ArtCell(a, tr("Top song", "En çok dinlenen şarkı"), topSong?.first ?: "—", topSong?.let { "${it.third} " + tr("plays", "çalma") }, Modifier.weight(1f)) }
                Row { ArtCell(a, tr("Top album", "En çok dinlenen albüm"), r.album?.first ?: "—", r.album?.let { "${it.third / 60_000L} " + tr("min", "dakika") }, Modifier.weight(1f))
                    ArtCell(a, tr("Minutes", "Dinlenen dakika"), min, r.genres.firstOrNull()?.first?.replaceFirstChar { it.uppercase() }, Modifier.weight(1f)) }
            }
            ArtStyle.WRAPPED -> WrappedSummary(r, a, page)
            ArtStyle.COLLAGE -> {
                Text(tr("Your top songs", "En çok dinlediğin şarkılar"), color = a.accent, fontSize = 24.sp, fontWeight = FontWeight.Black, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
                ArtCollage(r.songPaths.take(5), page, 270.dp)
                Spacer(Modifier.height(16.dp))
                r.songs.take(5).forEachIndexed { i, (t, ar, _) ->
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Text("${i + 1}", color = a.ink.copy(alpha = .8f), fontSize = 15.sp, modifier = Modifier.width(26.dp))
                        Column {
                            Text(t.uppercase(), color = a.accent, fontSize = 17.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(ar, color = a.ink.copy(alpha = .8f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            ArtStyle.POSTER -> {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    ArtCover(artistPath(r, topArtist) ?: r.songPaths.firstOrNull(), 200.dp, page, RoundedCornerShape(2.dp))
                }
                Spacer(Modifier.height(18.dp))
                Row {
                    ArtNumbered(a, tr("Top artists", "Sanatçılar"), r.artists.map { it.first }, Modifier.weight(1f))
                    ArtNumbered(a, tr("Top songs", "Şarkılar"), r.songs.map { it.first }, Modifier.weight(1f))
                }
                Spacer(Modifier.height(16.dp))
                Row {
                    Column(Modifier.weight(1f)) { Text(tr("Minutes listened", "Dinlenen dakika"), color = a.ink.copy(alpha = .8f), fontSize = 13.sp); Text(min, color = a.ink, fontSize = 34.sp, fontWeight = FontWeight.Black) }
                    Column(Modifier.weight(1f)) { Text(tr("Top genre", "En çok dinlenen tür"), color = a.ink.copy(alpha = .8f), fontSize = 13.sp); Text(r.genres.firstOrNull()?.first?.replaceFirstChar { it.uppercase() } ?: "—", color = a.ink, fontSize = 34.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
        ArtFoot(a)
    }
}

/** Wrapped's closing card: the top cover big, top artists and top songs side by side, the minutes and the top genre in huge type. */
@Composable
private fun WrappedSummary(r: YearRecap, a: Art, page: Int) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(a.ground.copy(alpha = .92f)).padding(18.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ArtCover(artistPath(r, r.artists.firstOrNull()?.first) ?: r.albumPath ?: r.songPaths.firstOrNull(), 170.dp, page, RoundedCornerShape(4.dp))
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text(tr("Top Artists", "En İyi Sanatçılar"), color = a.ink.copy(alpha = .75f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                r.artists.take(5).forEachIndexed { i, (n, _) -> Text("${i + 1} $n", color = a.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Top Songs", "En İyi Şarkılar"), color = a.ink.copy(alpha = .75f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                r.songs.take(5).forEachIndexed { i, (t, _, _) -> Text("${i + 1} $t", color = a.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text(tr("Minutes Listened", "Dinlenen Dakika"), color = a.ink.copy(alpha = .75f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("%,d".format(r.minutes), color = a.cols[0], fontSize = 30.sp, fontWeight = FontWeight.Black)
            }
            Column(Modifier.weight(1f)) {
                Text(tr("Top Genre", "En İyi Tür"), color = a.ink.copy(alpha = .75f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(r.genres.firstOrNull()?.first?.replaceFirstChar { it.uppercase() } ?: "—", color = a.cols[0], fontSize = 24.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("PULSE WRAPPED · ${r.year}", color = a.ink.copy(alpha = .8f), fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
    }
}
