package com.umutk.pulse.extras.launcher

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LaunchedVisible
import kotlinx.coroutines.flow.first
import kotlin.math.PI
import kotlin.math.sin

/*
 * The icons of the Linux desktops as things: every program printed on a disc of its own, or standing as a game case with its cover. With the discs a player
 * stands on the desktop: a disc that is touched rises, turns, goes down into its slot, and the program opens; when it is closed the disc comes back.
 */
internal object DeskShape {
    /** "plain", "disc" or "case". */
    fun of(look: String) = if (look in LINUX_LOOKS) LauncherPrefs.lxStr("desk.shape", "plain") else "plain"
    fun player(look: String) = of(look) == "disc" && LauncherPrefs.lxOn("disc.box", true)
    private fun moves() = LauncherPrefs.lxOn("disc.move", true) && !LauncherPrefs.lxOn("lite", false)

    class Flight(val app: LaunchApp, val from: Offset, val back: Boolean, val run: () -> Unit) { private var done = false; fun go() { if (!done) { done = true; run() } } }
    var flight by mutableStateOf<Flight?>(null)
    /** The disc that is in the player, and where on the desktop it belongs. */
    var inside by mutableStateOf<LaunchApp?>(null); private var home = Offset.Zero
    /** The middle of the slot, in the window. */
    var slot by mutableStateOf<Offset?>(null)
    /** Where the last touched icon's middle is. */
    var from = Offset.Zero
    fun away(pkg: String) = inside?.pkg == pkg || flight?.app?.pkg == pkg

    /** True when the disc takes the program to the player (and opens it itself). */
    fun take(look: String, app: LaunchApp, run: () -> Unit): Boolean {
        if (!player(look) || !moves() || slot == null || flight != null) return false
        inside = null; home = from
        val f = Flight(app, from, false, run); flight = f
        // whatever happens to the drawing, the program opens
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ f.go(); if (flight === f) { flight = null; inside = app } }, 2400)
        return true
    }
    fun out() { val a = inside ?: return; inside = null; if (slot == null || !moves()) return; val f = Flight(a, home, true) { }; flight = f
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ if (flight === f) flight = null }, 2400) }
}

/** The metal of a disc: its edge, the rainbow the light makes, the printed face, the clear middle. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.disc(c: Offset, r: Float, tint: Color) {
    drawCircle(Color(0xFF4A4F58), r, c + Offset(r * .03f, r * .055f))
    drawCircle(Brush.linearGradient(listOf(Color(0xFFF4F6F9), Color(0xFF9AA2AE), Color(0xFFE6E9EE), Color(0xFF7F8794)), c - Offset(r, r), c + Offset(r, r)), r, c)
    val sheen = listOf(Color(0x00FFFFFF), Color(0x66FF5A7A), Color(0x66FFD24A), Color(0x6642E08A), Color(0x6646B4FF), Color(0x66A06BFF), Color(0x00FFFFFF), Color(0x00FFFFFF), Color(0x55FF5A7A), Color(0x55FFD24A), Color(0x5542E08A), Color(0x5546B4FF), Color(0x00FFFFFF))
    drawCircle(Brush.sweepGradient(sheen, c), r * .985f, c)
    drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = .92f), androidx.compose.ui.graphics.lerp(tint, Color.Black, .55f).copy(alpha = .92f)), c - Offset(r * .3f, r * .4f), r * 1.2f), r * .84f, c)
    drawCircle(Color.White.copy(alpha = .35f), r * .84f, c, style = Stroke(r * .015f)); drawCircle(Color(0x66000000), r, c, style = Stroke(r * .02f))
}
/** What lies over the print: a streak of light. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.shine(c: Offset, r: Float) {
    val p = Path().apply { moveTo(c.x - r * .82f, c.y - r * .5f); lineTo(c.x - r * .42f, c.y - r * .88f); lineTo(c.x + r * .9f, c.y + r * .28f); lineTo(c.x + r * .74f, c.y + r * .6f); close() }
    clipPath(Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }) { drawPath(p, Brush.linearGradient(listOf(Color(0x38FFFFFF), Color(0x08FFFFFF)), c - Offset(r, r), c + Offset(r, r))) }
}

/** The colour an app's picture has most of, for the print of its disc and the back of its case. */
private val tints = HashMap<String, Color>()
private fun tintOf(app: LaunchApp, accent: Color): Color = app.icon?.let { b -> tints.getOrPut(app.pkg) { runCatching {
    val n = 12; val px = IntArray(n * n); val from = b.let { it.asSmall(n) }; from.getPixels(px, 0, n, 0, 0, n, n)
    var r = 0f; var g = 0f; var bl = 0f; var w = 0f; val h = FloatArray(3)
    for (p in px) { if (p ushr 24 < 120) continue; android.graphics.Color.colorToHSV(p, h); val k = .05f + h[1] * h[2]; r += (p shr 16 and 255) * k; g += (p shr 8 and 255) * k; bl += (p and 255) * k; w += k }
    if (w < 1f) accent else Color(r / w / 255f, g / w / 255f, bl / w / 255f) }.getOrDefault(accent) } } ?: accent
private fun ImageBitmap.asSmall(n: Int): android.graphics.Bitmap { val o = android.graphics.Bitmap.createBitmap(n, n, android.graphics.Bitmap.Config.ARGB_8888); val cv = android.graphics.Canvas(o)
    val src = (this as Any).let { val b = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888); val px = IntArray(width * height); readPixels(px); b.setPixels(px, 0, width, 0, 0, width, height); b }
    cv.drawBitmap(src, null, android.graphics.Rect(0, 0, n, n), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)); src.recycle(); return o }

@Composable
private fun DiscPicture(app: LaunchApp, s: androidx.compose.ui.unit.Dp, accent: Color, modifier: Modifier = Modifier) {
    val tint = remember(app.pkg, app.icon != null, accent) { tintOf(app, accent) }
    Box(modifier.size(s)) {
        Canvas(Modifier.fillMaxSize()) { disc(center, size.width * .48f, tint) }
        // the program's own picture is the print, over the middle: a hole there left it too small to be told
        LaunchAppPicture(app, s * .56f, accent.copy(alpha = .85f), Color.White, Modifier.align(Alignment.Center))
        Canvas(Modifier.fillMaxSize()) { shine(center, size.width * .48f) }
    }
}

/** A standing case: the spine turned away, the cover, the clear plastic over it. */
@Composable
private fun CasePicture(app: LaunchApp, s: androidx.compose.ui.unit.Dp, accent: Color) {
    val ctx = LocalContext.current; val tint = remember(app.pkg, app.icon != null, accent) { tintOf(app, accent) }
    val art by produceState<ImageBitmap?>(null, app.pkg) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching {
        com.umutk.pulse.extras.gamehub.CaseCover.source(ctx, app.pkg)?.let { f -> val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }; android.graphics.BitmapFactory.decodeFile(f.path, o)
            var k = 1; while (minOf(o.outWidth, o.outHeight) / (k * 2) >= 200) k *= 2; android.graphics.BitmapFactory.decodeFile(f.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = k })?.asImageBitmap() } }.getOrNull() } }
    val w = s * .88f; val h = s * 1.14f
    Box(Modifier.size(w, h)) {
        Canvas(Modifier.fillMaxSize()) {
            val sp = size.width * .13f; val dy = size.height * .035f; val fw = size.width - sp; val fh = size.height - 1f
            drawOval(Brush.radialGradient(listOf(Color(0x88000000), Color.Transparent), Offset(size.width / 2, size.height * .985f), size.width * .6f), Offset(-size.width * .06f, size.height * .93f), Size(size.width * 1.12f, size.height * .11f))
            val spine = Path().apply { moveTo(0f, dy); lineTo(sp, 0f); lineTo(sp, fh); lineTo(0f, fh - dy); close() }
            drawPath(spine, Brush.horizontalGradient(listOf(Color(0xFF0B0E14), androidx.compose.ui.graphics.lerp(tint, Color.Black, .45f)), 0f, sp)); drawPath(spine, Color(0x55FFFFFF), style = Stroke(1f))
            val band = size.height * .1f; val r = CornerRadius(size.width * .03f)
            drawRoundRect(Color(0xFF10131A), Offset(sp, 0f), Size(fw, fh), r)
            val a = art
            if (a != null) { val dw = fw - 4f; val dh = fh - band - 3f; val k = maxOf(dw / a.width, dh / a.height); val cw = (dw / k).toInt().coerceIn(1, a.width); val ch = (dh / k).toInt().coerceIn(1, a.height)
                drawImage(a, IntOffset((a.width - cw) / 2, (a.height - ch) / 2), IntSize(cw, ch), IntOffset((sp + 2f).toInt(), band.toInt()), IntSize(dw.toInt(), dh.toInt())) }
            else drawRect(Brush.verticalGradient(listOf(tint, androidx.compose.ui.graphics.lerp(tint, Color.Black, .7f)), band, fh), Offset(sp + 2f, band), Size(fw - 4f, fh - band - 3f))
            drawRect(Brush.horizontalGradient(listOf(Color(0xFFF2F5F9), Color(0xFFC9D0DA)), sp, sp + fw), Offset(sp + 2f, 2f), Size(fw - 4f, band - 2f)); drawRect(accent, Offset(sp + fw * .08f, band * .38f), Size(fw * .3f, band * .3f))
        }
        if (art == null) LaunchAppPicture(app, s * .46f, accent.copy(alpha = .85f), Color.White, Modifier.align(Alignment.Center).offset(x = s * .055f, y = s * .03f))
        Canvas(Modifier.fillMaxSize()) { val sp = size.width * .13f; val p = Path().apply { moveTo(sp, size.height * .5f); lineTo(size.width, size.height * .06f); lineTo(size.width, size.height * .34f); lineTo(sp, size.height * .82f); close() }
            drawPath(p, Brush.linearGradient(listOf(Color(0x30FFFFFF), Color(0x06FFFFFF)))); drawRoundRect(Color(0x66FFFFFF), Offset(sp, 0f), Size(size.width - sp, size.height - 1f), CornerRadius(size.width * .03f), style = Stroke(1f)) }
    }
}

/** An icon of the desktop as a disc or a case, with its name. */
@Composable
internal fun ShapedCell(shape: String, app: LaunchApp, iconDp: Int, accent: Color, modifier: Modifier) {
    Column(modifier.padding(horizontal = 2.dp, vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size((iconDp + 14).dp, (iconDp + 14).dp), contentAlignment = Alignment.Center) {
            if (shape == "disc") DiscPicture(app, (iconDp + 14).dp, accent, Modifier.graphicsLayer { alpha = if (DeskShape.away(app.pkg)) .12f else 1f }) else CasePicture(app, (iconDp + 12).dp / 1.14f, accent)
        }
        if (LauncherPrefs.labels && LauncherPrefs.lxOn("desk.names", true)) Text(app.label, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            style = TextStyle(shadow = Shadow(Color.Black, blurRadius = 4f)), modifier = Modifier.padding(top = 2.dp))
    }
}

/** The player on the desktop: moved with the finger, its slot shines while a disc goes in, a touch gives the disc back. */
@Composable
internal fun DiscPlayer(look: String) {
    if (!DeskShape.player(look)) { LaunchedEffect(Unit) { DeskShape.slot = null; DeskShape.inside = null }; return }
    val ctx = LocalContext.current; val den = LocalDensity.current.density; val accent = distro(look).accent
    val k = when (LauncherPrefs.lxStr("disc.size", "m")) { "s" -> .75f; "l" -> 1.35f; else -> 1f }; val tower = LauncherPrefs.lxStr("disc.kind", "console") == "console"; val w = (if (tower) 96 else 132) * k; val h = (if (tower) 156 else 78) * k
    val inside = DeskShape.inside
    // a closed window, or the desktop in view again after a program of the phone, brings the disc back
    LaunchedVisible(inside) { val a = inside ?: return@LaunchedVisible; kotlinx.coroutines.delay(1100)
        androidx.compose.runtime.snapshotFlow { DesktopWindows.list.any { "pulse:x:" + it.start == a.pkg || it.title == a.label } }.first { !it }; DeskShape.out() }
    val lit = DeskShape.flight != null; val glow by androidx.compose.animation.core.animateFloatAsState(if (lit) 1f else if (inside != null) .6f else .28f, tween(420), label = "slot")
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val mw = maxWidth.value; val mh = maxHeight.value
        val saved = LauncherPrefs.lxStr("disc.at", "").split(',').mapNotNull { it.toFloatOrNull() }.takeIf { it.size == 2 }
        var x by remember(saved, mw, k) { mutableStateOf((saved?.get(0) ?: (mw - w - 14)).coerceIn(0f, (mw - w).coerceAtLeast(0f))) }; var y by remember(saved, mh, k) { mutableStateOf((saved?.get(1) ?: (mh - h - 18 - linuxDockH(look).value)).coerceIn(0f, (mh - h).coerceAtLeast(0f))) }
        Canvas(Modifier.offset(x.dp, y.dp).size(w.dp, h.dp).onGloballyPositioned { val p = it.positionInRoot(); val s = Offset(p.x + it.size.width * .5f, p.y + it.size.height * (if (tower) .07f else .16f)); if (DeskShape.slot != s) DeskShape.slot = s }
            .pointerInput(Unit) { detectTapGestures { DeskShape.out() } }
            .pointerInput(mw, mh) { detectDragGestures(onDragEnd = { LauncherPrefs.setLx(ctx, "disc.at", "${x.toInt()},${y.toInt()}") }) { c, d -> c.consume(); x = (x + d.x / den).coerceIn(0f, (mw - w).coerceAtLeast(0f)); y = (y + d.y / den).coerceIn(0f, (mh - h).coerceAtLeast(0f)) } }) {
            if (tower) { console(accent, glow, den, inside != null); return@Canvas }
            val sw = size.width; val sh = size.height; val lid = sh * .26f
            drawOval(Brush.radialGradient(listOf(Color(0xAA000000), Color.Transparent), Offset(sw / 2, sh * .96f), sw * .52f), Offset(0f, sh * .84f), Size(sw, sh * .24f))
            drawOval(Brush.radialGradient(listOf(accent.copy(alpha = .5f * glow), Color.Transparent), Offset(sw / 2, sh * .94f), sw * .5f), Offset(0f, sh * .8f), Size(sw, sh * .3f))
            // the lid seen from above, its slot, then the front with the strip of light
            val top = Path().apply { moveTo(sw * .13f, 0f); lineTo(sw * .87f, 0f); lineTo(sw * .97f, lid); lineTo(sw * .03f, lid); close() }
            drawPath(top, Brush.verticalGradient(listOf(Color(0xFF3B404A), Color(0xFF20242C)), 0f, lid)); drawPath(top, Color(0x44FFFFFF), style = Stroke(1f))
            drawRoundRect(accent.copy(alpha = .75f * glow), Offset(sw * .19f, lid * .5f), Size(sw * .62f, lid * .34f), CornerRadius(lid)); drawRoundRect(Color(0xFF050608), Offset(sw * .21f, lid * .57f), Size(sw * .58f, lid * .2f), CornerRadius(lid))
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF2B3038), Color(0xFF15181E), Color(0xFF0B0D11)), lid, sh * .92f), Offset(sw * .03f, lid), Size(sw * .94f, sh * .92f - lid), CornerRadius(sw * .03f))
            drawRect(Brush.verticalGradient(listOf(Color(0x30FFFFFF), Color.Transparent), lid, lid + sh * .16f), Offset(sw * .04f, lid), Size(sw * .92f, sh * .16f))
            val ly = sh * .58f; drawRoundRect(accent.copy(alpha = .25f * glow), Offset(sw * .08f, ly - sh * .05f), Size(sw * .84f, sh * .13f), CornerRadius(sh)); drawRoundRect(androidx.compose.ui.graphics.lerp(accent, Color.White, .55f).copy(alpha = .35f + .65f * glow), Offset(sw * .1f, ly), Size(sw * .8f, sh * .03f), CornerRadius(sh))
            drawCircle(Color(0xFF05070A), sh * .06f, Offset(sw * .88f, sh * .78f)); drawCircle(accent.copy(alpha = .4f + .6f * glow), sh * .06f, Offset(sw * .88f, sh * .78f), style = Stroke(1.4f * den))
            for (i in 0 until 9) drawRoundRect(Color(0xFF05070A), Offset(sw * (.1f + i * .035f), sh * .73f), Size(sw * .016f, sh * .1f), CornerRadius(sw))
        }
    }
}

/** A console of our own, standing upright: two white shells round a black middle, the slot in its top, blue light where they meet, on a round foot. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.console(accent: Color, glow: Float, den: Float, loaded: Boolean) {
    val w = size.width; val h = size.height
    drawOval(Brush.radialGradient(listOf(Color(0xAA000000), Color.Transparent), Offset(w / 2, h * .96f), w * .6f), Offset(-w * .1f, h * .9f), Size(w * 1.2f, h * .1f))
    drawOval(Brush.radialGradient(listOf(accent.copy(alpha = .55f * glow), Color.Transparent), Offset(w / 2, h * .95f), w * .55f), Offset(0f, h * .88f), Size(w, h * .14f))
    // the foot
    drawOval(Color(0xFF101216), Offset(w * .17f, h * .9f), Size(w * .66f, h * .075f)); drawOval(Color(0x33FFFFFF), Offset(w * .17f, h * .9f), Size(w * .66f, h * .075f), style = Stroke(den))
    // the black middle
    drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF07080B), Color(0xFF262A32), Color(0xFF07080B)), w * .24f, w * .76f), Offset(w * .24f, h * .045f), Size(w * .52f, h * .875f), CornerRadius(w * .07f))
    // the two shells: a straight outer side that leans out a little, rounded at the shoulders
    for (side in 0..1) {
        fun x(v: Float) = if (side == 0) w * v else w * (1f - v)
        val shell = Path().apply { moveTo(x(.30f), h * .075f); quadraticBezierTo(x(.04f), h * .04f, x(.07f), h * .17f); lineTo(x(.16f), h * .84f); quadraticBezierTo(x(.18f), h * .915f, x(.31f), h * .915f); close() }
        drawPath(shell, Brush.horizontalGradient(listOf(Color(0xFFC9CDD6), Color(0xFFFFFFFF), Color(0xFFD5D9E1)), x(if (side == 0) .04f else .31f), x(if (side == 0) .31f else .04f)))
        drawPath(shell, Color(0x55000000), style = Stroke(den))
        drawLine(accent.copy(alpha = .35f * glow), Offset(x(.315f), h * .11f), Offset(x(.315f), h * .88f), w * .055f)
        drawLine(androidx.compose.ui.graphics.lerp(accent, Color.White, .5f).copy(alpha = .35f + .65f * glow), Offset(x(.315f), h * .11f), Offset(x(.315f), h * .88f), w * .014f)
    }
    // the slot in the top, and the lights of the front
    drawRoundRect(accent.copy(alpha = .75f * glow), Offset(w * .3f, h * .05f), Size(w * .4f, h * .04f), CornerRadius(h)); drawRoundRect(Color(0xFF030405), Offset(w * .32f, h * .058f), Size(w * .36f, h * .024f), CornerRadius(h))
    drawCircle(Color(0xFF05070A), w * .035f, Offset(w * .5f, h * .8f)); drawCircle(if (loaded) Color(0xFF6CF0A0) else accent.copy(alpha = .5f + .5f * glow), w * .018f, Offset(w * .5f, h * .8f))
    for (i in 0 until 7) drawRoundRect(Color(0xFF05070A), Offset(w * .4f, h * (.62f + i * .018f)), Size(w * .2f, h * .007f), CornerRadius(w))
}

/** The disc on its way, over everything on the desktop. */
@Composable
internal fun DiscFlight(look: String) {
    val f = DeskShape.flight ?: return; val slot = DeskShape.slot ?: return; val den = LocalDensity.current.density; val accent = distro(look).accent
    val t = remember(f) { Animatable(if (f.back) 1f else 0f) }; var at by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(f) { t.animateTo(if (f.back) 0f else 1f, tween(if (f.back) 1000 else 1350, easing = LinearEasing)); if (!f.back) { DeskShape.inside = f.app; f.go() }; if (DeskShape.flight === f) DeskShape.flight = null }
    val s = 92f; val half = s * den / 2
    fun ease(v: Float) = v * v * (3 - 2 * v)
    Box(Modifier.fillMaxSize().onGloballyPositioned { at = it.positionInRoot() }.drawWithContent {
        val v = t.value
        // from the moment it goes down, what is under the slot is inside the player
        if (v > .74f) clipRect(bottom = slot.y - at.y) { this@drawWithContent.drawContent() } else drawContent()
        if (v > .8f) { val g = sin(((v - .8f) / .2f) * PI.toFloat()); val c = slot - at; drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = .75f * g), Color.Transparent), c, 90 * den), 90 * den, c) }
    }) {
        DiscPicture(f.app, s.dp, accent, Modifier.graphicsLayer {
            val v = t.value; val lift = ease((v / .2f).coerceIn(0f, 1f)); val go = ease(((v - .2f) / .54f).coerceIn(0f, 1f)); val down = ease(((v - .74f) / .26f).coerceIn(0f, 1f))
            val a = f.from - at + Offset(0f, -46 * den * lift); val over = slot - at + Offset(0f, -half * 1.12f)
            val p = a + (over - a) * go + Offset(0f, -70 * den * sin(go * PI.toFloat())) + Offset(0f, half * 2.3f * down)
            translationX = p.x - half; translationY = p.y - half; val z = .62f + .55f * lift - .22f * go; scaleX = z; scaleY = z; cameraDistance = 14 * den
            rotationY = 720f * go; rotationX = 24f * sin(go * PI.toFloat()); rotationZ = -18f * lift * (1 - go) })
    }
}
