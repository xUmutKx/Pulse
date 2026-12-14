package com.umutk.pulse.extras.studio

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Mini PhotoCraft: two layers (Background and Layer 1), brush, eraser, paint bucket, line, rectangle, ellipse, text, eyedropper and crop
 * tools, live adjustments (brightness, contrast, saturation, hue, warmth), PhotoCraft's Filter Gallery and a few classic filters,
 * rotate / flip / resize, up to 300 steps back, new blank canvases and PNG / JPEG export, in PhotoCraft's "Pro" look.
 */
internal class PLayer(name: String, bmp: Bitmap) {
    var name by mutableStateOf(name)
    var bmp by mutableStateOf(bmp)
    var visible by mutableStateOf(true)
    var alpha by mutableFloatStateOf(1f)
    /** index into [BLENDS] */
    var blend by mutableIntStateOf(0)
}

/** the blend modes of a layer, as in PhotoCraft's Layers panel */
internal val BLENDS = listOf("Normal" to "Normal", "Multiply" to "Çarp", "Screen" to "Ekran", "Overlay" to "Bindirme",
    "Darken" to "Koyulaştır", "Lighten" to "Açıklaştır", "Add" to "Ekle", "Difference" to "Fark")

/** the paint that draws [l] over the layers below it (its opacity and blend mode) */
internal fun layerPaint(l: PLayer): Paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
    alpha = (l.alpha * 255).toInt()
    if (android.os.Build.VERSION.SDK_INT >= 29) {
        when (l.blend) {
            1 -> blendMode = android.graphics.BlendMode.MULTIPLY; 2 -> blendMode = android.graphics.BlendMode.SCREEN
            3 -> blendMode = android.graphics.BlendMode.OVERLAY; 4 -> blendMode = android.graphics.BlendMode.DARKEN
            5 -> blendMode = android.graphics.BlendMode.LIGHTEN; 6 -> blendMode = android.graphics.BlendMode.PLUS
            7 -> blendMode = android.graphics.BlendMode.DIFFERENCE
        }
    } else when (l.blend) {
        1 -> xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY); 2 -> xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        3 -> xfermode = PorterDuffXfermode(PorterDuff.Mode.OVERLAY); 4 -> xfermode = PorterDuffXfermode(PorterDuff.Mode.DARKEN)
        5 -> xfermode = PorterDuffXfermode(PorterDuff.Mode.LIGHTEN); 6 -> xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
}

/** the same blend on the screen */
internal fun layerBlend(l: PLayer): androidx.compose.ui.graphics.BlendMode = when (l.blend) {
    1 -> androidx.compose.ui.graphics.BlendMode.Multiply; 2 -> androidx.compose.ui.graphics.BlendMode.Screen
    3 -> androidx.compose.ui.graphics.BlendMode.Overlay; 4 -> androidx.compose.ui.graphics.BlendMode.Darken
    5 -> androidx.compose.ui.graphics.BlendMode.Lighten; 6 -> androidx.compose.ui.graphics.BlendMode.Plus
    7 -> androidx.compose.ui.graphics.BlendMode.Difference
    else -> androidx.compose.ui.graphics.BlendMode.SrcOver
}

/**
 * The picture and its layers (bottom first: [layers][0] is the Background). 300 steps back: a step keeps only the part of a
 * layer that changed, and when memory is short the oldest steps go to files in [dir] (the editor's cache) instead of being lost.
 */
internal class PhotoDoc(base: Bitmap, private val dir: File? = null) {
    val layers = mutableStateListOf(PLayer("Background", base.mut()), PLayer("Layer 1", Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)))
    var rev by mutableIntStateOf(0)
    var active by mutableIntStateOf(1)
    private var made = 1
    val cur get() = layers[active.coerceIn(0, layers.size - 1)]
    var base: Bitmap get() = layers[0].bmp; set(v) { layers[0].bmp = v }
    /** the layer painted on (the active one, or the first above the Background) */
    private val paintL get() = if (active > 0) cur else layers.getOrElse(1) { layers[0] }
    var paint: Bitmap get() = paintL.bmp; set(v) { paintL.bmp = v }
    var showBase: Boolean get() = layers[0].visible; set(v) { layers[0].visible = v }
    var showPaint: Boolean get() = paintL.visible; set(v) { paintL.visible = v }
    var paintAlpha: Float get() = paintL.alpha; set(v) { paintL.alpha = v }
    val w get() = base.width
    val h get() = base.height

    /** the look of a layer (name, opacity, shown, blend), kept with every step so these go back too */
    class LP(val name: String, val alpha: Float, val visible: Boolean, val blend: Int)
    /** one step: the layer order as it was, the parts of the layers that changed, and the layers' looks */
    class Snap(val name: String, val order: List<PLayer>, val pics: MutableMap<PLayer, UPic>, val act: Int, val props: Map<PLayer, LP>, val key: Any? = null) {
        var fresh = true
        var at = System.currentTimeMillis()
    }
    private val undoS = ArrayDeque<Snap>()
    private val redoS = ArrayDeque<Snap>()
    /** the steps that can be undone (oldest first) and redone (next first), for the History panel */
    val history = mutableStateListOf<String>()
    val future = mutableStateListOf<String>()
    var canUndo by mutableStateOf(false)
    var canRedo by mutableStateOf(false)

    fun target(): Bitmap = cur.bmp
    private fun sync() {
        canUndo = undoS.isNotEmpty(); canRedo = redoS.isNotEmpty()
        history.clear(); history.addAll(undoS.map { it.name })
        future.clear(); future.addAll(redoS.reversed().map { it.name })
        rev++
    }
    private fun propsOf(ls: Collection<PLayer>) = ls.associateWith { LP(it.name, it.alpha, it.visible, it.blend) }
    /** the newest step, now that its change is made, keeps only the part that changed */
    private fun settle() {
        val s = undoS.lastOrNull() ?: return
        if (!s.fresh) return
        s.fresh = false
        for ((l, p) in s.pics.entries.toList()) { val r = PixelUndo.shrink(p, l.bmp); if (r == null) s.pics.remove(l) else s.pics[l] = r }
    }
    private fun clearRedo() { redoS.forEach { s -> s.pics.values.forEach { it.drop() } }; redoS.clear() }
    /** at most 300 steps; the oldest pictures go to files when memory is short, and the oldest steps go when the files are too big */
    private fun trim() {
        val budget = Runtime.getRuntime().maxMemory() / 4
        while (true) {
            val all = undoS.flatMap { it.pics.values }
            val disk = PixelUndo.fit(all, dir, budget)
            val mem = all.sumOf { it.memBytes }
            if (undoS.size > PixelUndo.STEPS || disk > PixelUndo.DISK_MAX || (mem > budget && undoS.size > 2)) undoS.removeFirst().pics.values.forEach { it.drop() } else break
        }
    }

    /** Remembers the layers about to change; [both] for changes of every layer (crop, rotate, resize, merge). */
    fun push(name: String, both: Boolean = false) {
        settle()
        val ch = if (both) layers.toList() else listOf(cur)
        undoS.addLast(Snap(name, layers.toList(), ch.associateWith { PixelUndo.save(it.bmp) }.toMutableMap(), active, propsOf(layers)))
        clearRedo(); trim(); sync()
    }
    /** a change of the layers themselves (added, removed, moved, renamed, hidden, opacity, blend): only their order and looks are kept.
     *  Changes with the same [key] in a row (one slider drag) make one step. */
    fun pushOrder(name: String, key: Any? = null) {
        val top = undoS.lastOrNull()
        if (key != null && top != null && top.key == key && redoS.isEmpty() && System.currentTimeMillis() - top.at < 1500) { top.at = System.currentTimeMillis(); return }
        settle()
        undoS.addLast(Snap(name, layers.toList(), mutableMapOf(), active, propsOf(layers), key)); clearRedo(); trim(); sync()
    }
    private fun swap(from: ArrayDeque<Snap>, to: ArrayDeque<Snap>) {
        if (from === undoS) settle()
        val s = from.removeLastOrNull() ?: return
        val back = HashMap<PLayer, UPic>()
        for ((l, p) in s.pics) { val r = PixelUndo.restore(p, l.bmp) ?: continue; l.bmp = r.first; back[l] = r.second }
        to.addLast(Snap(s.name, layers.toList(), back, active, propsOf(layers)).also { it.fresh = false })
        layers.clear(); layers.addAll(s.order)
        s.props.forEach { (l, p) -> l.name = p.name; l.alpha = p.alpha; l.visible = p.visible; l.blend = p.blend }
        active = s.act.coerceIn(0, layers.size - 1)
        sync()
    }
    fun undo() = swap(undoS, redoS)
    fun redo() = swap(redoS, undoS)
    /** History panel: back to the state after step [i] of [history] (-1: as opened) */
    fun goTo(i: Int) { repeat((history.size - 1 - i).coerceAtLeast(0)) { undo() } }
    /** History panel: forward to the state after step [j] of [future] */
    fun goAhead(j: Int) { repeat(j + 1) { redo() } }
    /** frees the steps' files */
    fun close() { undoS.forEach { s -> s.pics.values.forEach { it.drop() } }; undoS.clear(); clearRedo() }
    fun bump() { rev++ }

    fun setTarget(b: Bitmap) { cur.bmp = b.mut(); rev++ }
    /** every layer through [f] (a turn, a flip, a new size) */
    fun mapAll(f: (Bitmap) -> Bitmap) { layers.forEach { it.bmp = f(it.bmp).mut() }; rev++ }
    fun setBoth(b: Bitmap, p: Bitmap) { val keep = layers[0]; keep.bmp = b.mut(); val top = PLayer(layers.getOrNull(1)?.name ?: "Layer 1", p.mut()); layers.clear(); layers.add(keep); layers.add(top); active = 1; rev++ }

    fun addLayer() { pushOrder("New layer"); made++; layers.add(active + 1, PLayer("Layer $made", Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888))); active += 1; rev++ }
    /** a picture pasted in as a new layer, centred on the page */
    fun addPicture(name: String, b: Bitmap, step: String = "Paste") {
        pushOrder(step); made++
        val l = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val k = min(1f, min(w.toFloat() / b.width, h.toFloat() / b.height))
        val bw = b.width * k; val bh = b.height * k
        android.graphics.Canvas(l).drawBitmap(b, null, RectF((w - bw) / 2f, (h - bh) / 2f, (w + bw) / 2f, (h + bh) / 2f), Paint(Paint.FILTER_BITMAP_FLAG))
        layers.add(active + 1, PLayer(name, l)); active += 1; rev++
    }
    /** the active layer moved by [dx],[dy] pixels */
    fun nudge(dx: Int, dy: Int) {
        val o = cur.bmp; val n = Bitmap.createBitmap(o.width, o.height, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(n).drawBitmap(o, dx.toFloat(), dy.toFloat(), null); cur.bmp = n; rev++
    }
    fun duplicate() { pushOrder("Duplicate"); val l = cur; layers.add(active + 1, PLayer(l.name + " copy", l.bmp.copy(Bitmap.Config.ARGB_8888, true)).also { it.alpha = l.alpha; it.blend = l.blend }); active += 1; rev++ }
    fun deleteLayer() {
        if (layers.size <= 1) return
        pushOrder("Delete layer"); layers.removeAt(active); active = (active - 1).coerceAtLeast(0); if (layers.size == 1) active = 0; rev++
    }
    fun moveLayer(dir: Int) {
        val to = active + dir
        if (to !in layers.indices) return
        pushOrder(if (dir > 0) "Move up" else "Move down"); val l = layers.removeAt(active); layers.add(to, l); active = to; rev++
    }
    fun mergeDown() {
        if (active <= 0) return
        push("Merge down", true)
        val top = cur; val below = layers[active - 1]
        val out = below.bmp.copy(Bitmap.Config.ARGB_8888, true)
        android.graphics.Canvas(out).drawBitmap(top.bmp, 0f, 0f, layerPaint(top))
        below.bmp = out; layers.removeAt(active); active -= 1; rev++
    }

    fun composite(opaque: Boolean = false): Bitmap {
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(out)
        if (opaque) c.drawColor(android.graphics.Color.WHITE)
        layers.forEach { l -> if (l.visible) c.drawBitmap(l.bmp, 0f, 0f, layerPaint(l)) }
        return out
    }
}

internal fun Bitmap.mut(): Bitmap = if (isMutable && config == Bitmap.Config.ARGB_8888) this else copy(Bitmap.Config.ARGB_8888, true)

/** The colour matrix of the Adjustments panel (values -100..100, hue in degrees). */
private fun adjMatrix(bright: Float, contrast: Float, sat: Float, hue: Float, warm: Float): android.graphics.ColorMatrix {
    val m = android.graphics.ColorMatrix()
    m.setSaturation(1f + sat / 100f)
    if (hue != 0f) {
        val r = Math.toRadians(hue.toDouble()); val cs = cos(r).toFloat(); val sn = sin(r).toFloat(); val lr = .213f; val lg = .715f; val lb = .072f
        m.postConcat(android.graphics.ColorMatrix(floatArrayOf(
            lr + cs * (1 - lr) + sn * (-lr), lg + cs * (-lg) + sn * (-lg), lb + cs * (-lb) + sn * (1 - lb), 0f, 0f,
            lr + cs * (-lr) + sn * .143f, lg + cs * (1 - lg) + sn * .140f, lb + cs * (-lb) + sn * (-.283f), 0f, 0f,
            lr + cs * (-lr) + sn * (-(1 - lr)), lg + cs * (-lg) + sn * lg, lb + cs * (1 - lb) + sn * lb, 0f, 0f,
            0f, 0f, 0f, 1f, 0f)))
    }
    val k = 1f + contrast / 100f; val t = 128f * (1 - k) + bright * 1.6f
    m.postConcat(android.graphics.ColorMatrix(floatArrayOf(k, 0f, 0f, 0f, t + warm * .5f, 0f, k, 0f, 0f, t, 0f, 0f, k, 0f, t - warm * .5f, 0f, 0f, 0f, 1f, 0f)))
    return m
}

private fun bake(b0: Bitmap, m: android.graphics.ColorMatrix): Bitmap {
    val b = if (android.os.Build.VERSION.SDK_INT >= 26 && b0.config == Bitmap.Config.HARDWARE) b0.copy(Bitmap.Config.ARGB_8888, false) else b0
    val out = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888)
    android.graphics.Canvas(out).drawBitmap(b, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(m) })
    return out
}

private fun transform(b: Bitmap, m: Matrix): Bitmap = Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true).mut()

/** A 3x3 convolution that keeps alpha. */
private fun convolve(b: Bitmap, k: FloatArray, div: Float): Bitmap {
    val w = b.width; val h = b.height; val src = IntArray(w * h); b.getPixels(src, 0, w, 0, 0, w, h); val dst = IntArray(w * h)
    for (y in 0 until h) for (x in 0 until w) {
        var r = 0f; var g = 0f; var bl = 0f; var i = 0
        for (dy in -1..1) for (dx in -1..1) {
            val p = src[min(h - 1, max(0, y + dy)) * w + min(w - 1, max(0, x + dx))]; val f = k[i++]
            r += (p shr 16 and 255) * f; g += (p shr 8 and 255) * f; bl += (p and 255) * f
        }
        val a = src[y * w + x] ushr 24
        dst[y * w + x] = (a shl 24) or ((r / div).toInt().coerceIn(0, 255) shl 16) or ((g / div).toInt().coerceIn(0, 255) shl 8) or (bl / div).toInt().coerceIn(0, 255)
    }
    return Bitmap.createBitmap(dst, w, h, Bitmap.Config.ARGB_8888).mut()
}

/** The classic filters of the Filter menu, next to PhotoCraft's Filter Gallery. */
private val CLASSIC = listOf("blur" to ("Blur" to "Bulanık"), "sharpen" to ("Sharpen" to "Keskinleştir"), "gray" to ("Black & white" to "Siyah beyaz"),
    "sepia" to ("Sepia" to "Sepya"), "invert" to ("Invert" to "Ters çevir"), "emboss" to ("Emboss" to "Kabartma"))

private fun classic(b: Bitmap, key: String): Bitmap = when (key) {
    "blur" -> convolve(convolve(b, floatArrayOf(1f, 2f, 1f, 2f, 4f, 2f, 1f, 2f, 1f), 16f), floatArrayOf(1f, 2f, 1f, 2f, 4f, 2f, 1f, 2f, 1f), 16f)
    "sharpen" -> convolve(b, floatArrayOf(0f, -1f, 0f, -1f, 5f, -1f, 0f, -1f, 0f), 1f)
    "emboss" -> convolve(b, floatArrayOf(-2f, -1f, 0f, -1f, 1f, 1f, 0f, 1f, 2f), 1f)
    "gray" -> bake(b, android.graphics.ColorMatrix().apply { setSaturation(0f) })
    "sepia" -> bake(b, android.graphics.ColorMatrix(floatArrayOf(.393f, .769f, .189f, 0f, 0f, .349f, .686f, .168f, 0f, 0f, .272f, .534f, .131f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)))
    "invert" -> bake(b, android.graphics.ColorMatrix(floatArrayOf(-1f, 0f, 0f, 0f, 255f, 0f, -1f, 0f, 0f, 255f, 0f, 0f, -1f, 0f, 255f, 0f, 0f, 0f, 1f, 0f)))
    else -> b
}

/** A flood fill of the area around (x0, y0) whose colours in [ref] are within [tol] of the one there; returns the mask. */
private fun flood(ref: IntArray, w: Int, h: Int, x0: Int, y0: Int, tol: Int): BooleanArray {
    val mask = BooleanArray(w * h); val c0 = ref[y0 * w + x0]
    fun near(p: Int) = abs((p shr 24 and 255) - (c0 shr 24 and 255)) <= tol && abs((p shr 16 and 255) - (c0 shr 16 and 255)) <= tol &&
        abs((p shr 8 and 255) - (c0 shr 8 and 255)) <= tol && abs((p and 255) - (c0 and 255)) <= tol
    val stack = IntArray(w * h); var sp = 0; stack[sp++] = y0 * w + x0
    while (sp > 0) {
        val i = stack[--sp]; if (mask[i]) continue
        val y = i / w; var l = i % w; var r = l
        while (l > 0 && !mask[y * w + l - 1] && near(ref[y * w + l - 1])) l--
        while (r < w - 1 && !mask[y * w + r + 1] && near(ref[y * w + r + 1])) r++
        for (x in l..r) {
            mask[y * w + x] = true
            if (y > 0) { val j = (y - 1) * w + x; if (!mask[j] && near(ref[j]) && sp < stack.size) stack[sp++] = j }
            if (y < h - 1) { val j = (y + 1) * w + x; if (!mask[j] && near(ref[j]) && sp < stack.size) stack[sp++] = j }
        }
    }
    return mask
}

/**
 * Background removal with no download: the main colours of the picture's border, and every pixel joined to the border
 * within [tol] of one of them, become see-through; the pixels at the edge of what is left are half see-through.
 */
private fun edgeCut(src: Bitmap, tol: Int): Bitmap {
    val w = src.width; val h = src.height; val n = w * h
    val px = IntArray(n); src.getPixels(px, 0, w, 0, 0, w, h)
    val count = HashMap<Int, IntArray>()
    fun border(i: Int) {
        val p = px[i]; val k = (p shr 20 and 0xF shl 8) or (p shr 12 and 0xF shl 4) or (p shr 4 and 0xF)
        val a = count.getOrPut(k) { IntArray(4) }; a[0]++; a[1] += p shr 16 and 255; a[2] += p shr 8 and 255; a[3] += p and 255
    }
    for (x in 0 until w) { border(x); border((h - 1) * w + x) }
    for (y in 0 until h) { border(y * w); border(y * w + w - 1) }
    val total = 2 * (w + h)
    val refs = count.values.sortedByDescending { it[0] }.take(8).filter { it[0] * 100 >= total }.map { intArrayOf(it[1] / it[0], it[2] / it[0], it[3] / it[0]) }
    fun near(p: Int): Boolean {
        if (p ushr 24 < 16) return true
        val r = p shr 16 and 255; val g = p shr 8 and 255; val b = p and 255
        return refs.any { abs(r - it[0]) <= tol && abs(g - it[1]) <= tol && abs(b - it[2]) <= tol }
    }
    val bg = BooleanArray(n); val q = IntArray(n); var head = 0; var tail = 0
    fun add(i: Int) { if (!bg[i] && near(px[i])) { bg[i] = true; q[tail++] = i } }
    for (x in 0 until w) { add(x); add((h - 1) * w + x) }
    for (y in 0 until h) { add(y * w); add(y * w + w - 1) }
    while (head < tail) {
        val i = q[head++]; val x = i % w; val y = i / w
        if (x > 0) add(i - 1); if (x < w - 1) add(i + 1); if (y > 0) add(i - w); if (y < h - 1) add(i + w)
    }
    val out = px.copyOf()
    for (i in 0 until n) {
        if (bg[i]) { out[i] = 0; continue }
        val x = i % w; val y = i / w
        if ((x > 0 && bg[i - 1]) || (x < w - 1 && bg[i + 1]) || (y > 0 && bg[i - w]) || (y < h - 1 && bg[i + w])) out[i] = (((px[i] ushr 24) / 2) shl 24) or (px[i] and 0xFFFFFF)
    }
    return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(out, 0, w, 0, 0, w, h) }
}

private val SWATCHES = listOf(0xFF000000, 0xFFFFFFFF, 0xFF7F7F7F, 0xFFC3C3C3, 0xFFED1C24, 0xFFFF7F27, 0xFFFFF200, 0xFF22B14C,
    0xFF00A2E8, 0xFF3F48CC, 0xFFA349A4, 0xFFFFAEC9, 0xFFB97A57, 0xFFB5E61D, 0xFF99D9EA, 0xFF7092BE).map { Color(it) }

/** what Ctrl+C / Ctrl+X keep for Ctrl+V */
internal object PhotoClip { var bmp: Bitmap? = null }

@Composable
internal fun PhotoCraft(u: Uri?, blank: IntArray?, onHome: () -> Unit, onOpen: () -> Unit, onNew: () -> Unit) {
    val c = LocalContext.current
    val pal = craftPal(CRAFT_PHOTO)
    val scope = rememberCoroutineScope()
    val doc by produceState<PhotoDoc?>(null, u, blank) {
        value = withContext(Dispatchers.IO) {
            val b = if (u != null) runCatching {
                val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                c.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, o) }
                var s = 1; while (max(o.outWidth, o.outHeight) / s > 4096) s *= 2
                c.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) }?.let { r ->
                    val k = min(1f, 2048f / max(r.width, r.height)); if (k < 1f) Bitmap.createScaledBitmap(r, (r.width * k).toInt(), (r.height * k).toInt(), true) else r }
            }.getOrNull() else null
            (b ?: run {
                // a big page (A3, 4K) is made smaller in the same shape when memory is short, never a different shape
                var bw = blank?.getOrNull(0) ?: 1080; var bh = blank?.getOrNull(1) ?: 1080
                var out: Bitmap? = null
                while (out == null) {
                    out = try { Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888) } catch (_: OutOfMemoryError) { null }
                    if (out == null) { bw = max(1, bw * 3 / 4); bh = max(1, bh * 3 / 4) }
                }
                out.apply { eraseColor(blank?.getOrNull(2) ?: android.graphics.Color.WHITE) }
            })
                .let { PhotoDoc(it, PixelUndo.dir(c.cacheDir, "photo")) }
        }
    }
    androidx.compose.runtime.DisposableEffect(doc) { val k = doc; onDispose { k?.close() } }
    var tool by remember { mutableStateOf("brush") }
    var fg by remember { mutableStateOf(Color.Black) }
    var bg by remember { mutableStateOf(Color.White) }
    var brush by remember { mutableFloatStateOf(12f) }
    var opacity by remember { mutableFloatStateOf(1f) }
    var fillShape by remember { mutableStateOf(false) }
    var tol by remember { mutableFloatStateOf(32f) }
    var textSize by remember { mutableFloatStateOf(64f) }
    var tFont by remember { mutableIntStateOf(0) }
    var tBold by remember { mutableStateOf(false) }; var tItalic by remember { mutableStateOf(false) }
    var tUnder by remember { mutableStateOf(false) }; var tStrike by remember { mutableStateOf(false) }
    var tShadow by remember { mutableStateOf(false) }; var tAlign by remember { mutableIntStateOf(0) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var moveBy by remember { mutableStateOf(Offset.Zero) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var busy by remember { mutableStateOf(false) }
    // adjustments (live until applied)
    var aB by remember { mutableFloatStateOf(0f) }; var aC by remember { mutableFloatStateOf(0f) }; var aS by remember { mutableFloatStateOf(0f) }
    var aH by remember { mutableFloatStateOf(0f) }; var aW by remember { mutableFloatStateOf(0f) }
    val adjOn = aB != 0f || aC != 0f || aS != 0f || aH != 0f || aW != 0f
    // the stroke or shape being drawn, in image pixels
    val pts = remember { mutableStateListOf<Offset>() }
    var crop by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }
    var textAt by remember { mutableStateOf<Offset?>(null) }
    var penErase by remember { mutableStateOf(false) }
    var brushKind by remember { mutableStateOf("brush") }
    var eraserKind by remember { mutableStateOf("hard") }
    var newDlg by remember { mutableStateOf(false) }
    var adjDlg by remember { mutableStateOf<PhotoAdjust.A?>(null) }
    var bgDlg by remember { mutableStateOf(false) }
    var magicDlg by remember { mutableStateOf(false) }
    var bgNew by remember { mutableStateOf(false) }
    var propDlg by remember { mutableStateOf(false) }
    var layerMenu by remember { mutableIntStateOf(-1) }
    var blendMenu by remember { mutableStateOf(false) }
    var sizeDlg by remember { mutableStateOf(false) }

    val d = doc
    if (d == null) { Box(Modifier.fillMaxSize().background(pal.canvas), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = pal.accent, strokeWidth = 2.dp, modifier = Modifier.size(28.dp)) }; return }

    fun runFx(name: String, both: Boolean = false, f: (Bitmap) -> Bitmap) {
        busy = true
        scope.launch {
            val src = d.target()
            val out = withContext(Dispatchers.Default) { runCatching { f(src) }.getOrNull() }
            if (out != null) { d.push(name, both); d.setTarget(out) }
            busy = false
        }
    }
    fun both(name: String, f: (Bitmap) -> Bitmap) {
        d.push(name, true); d.mapAll(f); zoom = 1f; pan = Offset.Zero
    }
    fun applyAdj() {
        if (!adjOn) return
        val m = adjMatrix(aB, aC, aS, aH, aW)
        // baked off the main thread and guarded: a big picture (or a hardware bitmap) closed the app here
        aB = 0f; aC = 0f; aS = 0f; aH = 0f; aW = 0f
        runFx(tr("Adjustments", "Ayarlamalar")) { bake(it, m) }
    }
    fun export(png: Boolean) {
        busy = true
        scope.launch {
            val ext = if (png) "png" else "jpg"
            val name = (StudioFile.name.substringBeforeLast('.').ifBlank { "Untitled" }) + "_craft." + ext
            val msg = withContext(Dispatchers.IO) {
                val out = File(c.cacheDir, "studio_" + System.currentTimeMillis() + "." + ext)
                val bm = d.composite(opaque = !png).let { if (adjOn) bake(it, adjMatrix(aB, aC, aS, aH, aW)) else it }
                out.outputStream().use { bm.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 95, it) }
                runCatching { com.umutk.pulse.extras.mediatools.saveFile(c, name, if (png) "image/png" else "image/jpeg", out) }.getOrNull() ?: name
            }
            busy = false
            android.widget.Toast.makeText(c, msg, android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    /** the magic eraser: what was painted is filled in from around it (MI-GAN on the phone) */
    fun magicErase() {
        val stroke = pts.map { android.graphics.PointF(it.x, it.y) }; pts.clear()
        if (!MagicErase.installed(c)) { magicDlg = true; return }
        busy = true
        scope.launch {
            val src = d.target()
            val out = withContext(Dispatchers.Default) { runCatching { MagicErase.erase(c, src, stroke, brush) }.getOrNull() }
            if (out != null) { d.push(tr("Magic eraser", "Sihirli silgi")); d.setTarget(out) }
            else android.widget.Toast.makeText(c, tr("Could not run", "Çalıştırılamadı"), android.widget.Toast.LENGTH_SHORT).show()
            busy = false
        }
    }
    fun commitStroke() {
        if (pts.isEmpty()) return
        if ((tool == "eraser" || penErase) && eraserKind == "magic") { magicErase(); return }
        val t = d.target()
        val erase = tool == "eraser" || penErase
        val kind = if (erase) eraserKind else brushKind
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = brush; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
            color = fg.copy(alpha = opacity).toArgb()
            // the kinds of brush, as in the OS's Paint: each draws its own way
            when (kind) {
                "pencil" -> { isAntiAlias = false; strokeWidth = brush.coerceAtMost(6f) }
                "marker" -> { strokeCap = Paint.Cap.SQUARE; strokeJoin = Paint.Join.BEVEL; color = fg.copy(alpha = opacity * .85f).toArgb() }
                "highlighter" -> { strokeCap = Paint.Cap.BUTT; color = fg.copy(alpha = opacity * .35f).toArgb(); xfermode = PorterDuffXfermode(PorterDuff.Mode.DARKEN) }
                "airbrush", "soft" -> maskFilter = android.graphics.BlurMaskFilter(max(1f, brush / 2.2f), android.graphics.BlurMaskFilter.Blur.NORMAL)
                "crayon" -> pathEffect = android.graphics.DiscretePathEffect(max(2f, brush / 3f), max(1f, brush / 6f))
                "calligraphy" -> { strokeCap = Paint.Cap.BUTT; strokeJoin = Paint.Join.MITER }
                "block" -> { strokeCap = Paint.Cap.SQUARE; strokeJoin = Paint.Join.MITER; isAntiAlias = false }
            }
            if (erase) { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT); color = android.graphics.Color.argb((opacity * 255).toInt(), 0, 0, 0) }
        }
        if (kind == "calligraphy") {
            // a flat nib held at 45°: the stroke is thick one way and thin the other
            d.push(tr("Brush", "Fırça")); val cv = android.graphics.Canvas(t); val n = (brush / 2).coerceAtLeast(1f)
            val fill = Paint(p).apply { style = Paint.Style.FILL }
            for (i in 1 until pts.size) { val a = pts[i - 1]; val b = pts[i]
                val q = android.graphics.Path().apply { moveTo(a.x - n, a.y + n); lineTo(a.x + n, a.y - n); lineTo(b.x + n, b.y - n); lineTo(b.x - n, b.y + n); close() }
                cv.drawPath(q, fill) }
            pts.clear(); d.bump(); return
        }
        val path = android.graphics.Path(); path.moveTo(pts[0].x, pts[0].y)
        if (pts.size == 1) path.lineTo(pts[0].x + .1f, pts[0].y)
        for (i in 1 until pts.size) { val a = pts[i - 1]; val b = pts[i]; path.quadTo(a.x, a.y, (a.x + b.x) / 2, (a.y + b.y) / 2) }
        d.push(if (erase) tr("Eraser", "Silgi") else tr("Brush", "Fırça"))
        android.graphics.Canvas(t).drawPath(path, p); pts.clear(); d.bump()
    }
    fun commitShape() {
        if (pts.size < 2) { pts.clear(); return }
        val a = pts.first(); val b = pts.last()
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = if (fillShape && tool != "line") Paint.Style.FILL else Paint.Style.STROKE; strokeWidth = brush; strokeCap = Paint.Cap.ROUND
            color = fg.copy(alpha = opacity).toArgb()
        }
        val r = RectF(min(a.x, b.x), min(a.y, b.y), max(a.x, b.x), max(a.y, b.y))
        d.push(when (tool) { "line" -> tr("Line", "Çizgi"); "rect" -> tr("Rectangle", "Dikdörtgen"); else -> tr("Ellipse", "Elips") })
        val cv = android.graphics.Canvas(d.target())
        when (tool) { "line" -> cv.drawLine(a.x, a.y, b.x, b.y, p); "rect" -> cv.drawRect(r, p); else -> cv.drawOval(r, p) }
        pts.clear(); d.bump()
    }
    fun pick(at: Offset) {
        val x = at.x.toInt(); val y = at.y.toInt(); if (x !in 0 until d.w || y !in 0 until d.h) return
        fg = Color(d.composite(opaque = true).getPixel(x, y)).copy(alpha = 1f)
    }
    fun fill(at: Offset) {
        val x = at.x.toInt(); val y = at.y.toInt(); if (x !in 0 until d.w || y !in 0 until d.h) return
        busy = true
        scope.launch {
            val t = d.target(); val col = fg.copy(alpha = opacity).toArgb()
            val px = withContext(Dispatchers.Default) {
                val comp = d.composite(); val w = d.w; val h = d.h
                val ref = IntArray(w * h); comp.getPixels(ref, 0, w, 0, 0, w, h)
                val mask = flood(ref, w, h, x, y, tol.toInt())
                val px = IntArray(w * h); t.getPixels(px, 0, w, 0, 0, w, h)
                for (i in px.indices) if (mask[i]) px[i] = col
                px
            }
            d.push(tr("Paint bucket", "Boya kovası")); t.setPixels(px, 0, d.w, 0, 0, d.w, d.h); d.bump(); busy = false
        }
    }
    fun applyCrop() {
        val (a, b) = crop ?: return
        val l = min(a.x, b.x).toInt().coerceIn(0, d.w - 1); val t = min(a.y, b.y).toInt().coerceIn(0, d.h - 1)
        val r = max(a.x, b.x).toInt().coerceIn(l + 1, d.w); val bt = max(a.y, b.y).toInt().coerceIn(t + 1, d.h)
        both(tr("Crop", "Kırp")) { Bitmap.createBitmap(it, l, t, r - l, bt - t).mut() }
        crop = null
    }

    // PhotoCraft's toolbar (panels/toolbar.rs TOOL_SECTIONS): move | marquee, crop, eyedropper | brush, eraser, bucket | type, shapes | hand, zoom
    val sections = listOf(
        listOf("move" to "move"),
        listOf("square-dashed" to "marquee", "crop" to "crop", "pipette" to "picker"),
        listOf("brush" to "brush", "eraser" to "eraser", "paint-bucket" to "fill"),
        listOf("type" to "text", "rectangle-horizontal" to "rect", "circle" to "ellipse", "slash" to "line"),
        listOf("hand" to "hand", "zoom-in" to "zoom"),
    )
    val toolKey = sections.flatten().toMap()

    /** the cut-out goes onto the layer, or onto a new layer above it with the original hidden below */
    fun placeCut(out: Bitmap, toNew: Boolean, name: String) {
        if (toNew) { val src = d.cur; d.addPicture(src.name + " " + tr("cut-out", "dekupe"), out, name); src.visible = false; d.bump() }
        else { d.push(name); d.setTarget(out) }
    }
    fun removeBg(toNew: Boolean = false) {
        bgNew = toNew
        if (!BgRemove.installed(c)) { bgDlg = true; return }
        busy = true
        scope.launch {
            val src = d.target()
            val out = withContext(Dispatchers.Default) { runCatching { BgRemove.cut(c, src) }.getOrNull() }
            if (out != null) placeCut(out, toNew, tr("Remove background", "Arka planı kaldır"))
            else android.widget.Toast.makeText(c, tr("Could not run", "Çalıştırılamadı"), android.widget.Toast.LENGTH_SHORT).show()
            busy = false
        }
    }
    /** no download: the colours joined to the picture's edges are taken away */
    fun quickBg(toNew: Boolean = false) {
        busy = true
        scope.launch {
            val src = d.target()
            val out = withContext(Dispatchers.Default) { runCatching { edgeCut(src, max(24, tol.toInt())) }.getOrNull() }
            if (out != null) placeCut(out, toNew, tr("Quick background removal", "Hızlı arka plan silme"))
            busy = false
        }
    }
    fun toggleHide(l: PLayer) { d.pushOrder(if (l.visible) tr("Hide layer", "Katmanı gizle") else tr("Show layer", "Katmanı göster")); l.visible = !l.visible; d.bump() }
    fun setBlend(i: Int) { if (d.cur.blend != i) { d.pushOrder(tr("Blend mode", "Karışım modu")); d.cur.blend = i; d.bump() } }
    /** a layer's ⋮ menu, the Layer menu and the Layers panel share these */
    fun layerItems(): List<CrItem> = listOf(
        CrItem(tr("Layer properties…", "Katman özellikleri…"), "pencil") { propDlg = true },
        CrItem(tr("Duplicate layer", "Katmanı çoğalt"), "copy") { d.duplicate() },
        CrItem(tr("Delete layer", "Katmanı sil"), "trash", enabled = d.layers.size > 1) { d.deleteLayer() },
        CrItem(tr("Move up", "Yukarı taşı"), "arrow-up", enabled = d.active < d.layers.size - 1) { d.moveLayer(1) },
        CrItem(tr("Move down", "Aşağı taşı"), "arrow-down", enabled = d.active > 0) { d.moveLayer(-1) },
        CrItem(if (d.cur.visible) tr("Hide layer", "Katmanı gizle") else tr("Show layer", "Katmanı göster"), if (d.cur.visible) "eye-off" else "eye") { toggleHide(d.cur) },
        CrItem(tr("Merge Down", "Aşağı birleştir"), "layers", enabled = d.active > 0) { d.mergeDown() },
        CrItem(tr("Remove background", "Arka planı kaldır"), "wand-sparkles") { removeBg() },
        CrItem(tr("Remove background to new layer", "Arka planı yeni katmana kaldır"), "wand-sparkles") { removeBg(true) },
        CrItem(tr("Quick background removal", "Hızlı arka plan silme"), "wand") { quickBg() },
        CrItem(tr("Clear layer", "Katmanı temizle"), "x") { d.push(tr("Clear", "Temizle")); d.target().eraseColor(0); d.bump() },
    )
    val menus = listOf(
        CrMenu(tr("File", "Dosya"), listOf(
            CrItem(tr("New…", "Yeni…"), "file-plus") { newDlg = true },
            CrItem(tr("Open…", "Aç…"), "folder-open") { onOpen() },
            CrItem(tr("Export PNG", "PNG olarak dışa aktar"), "save") { export(true) },
            CrItem(tr("Export JPEG", "JPEG olarak dışa aktar"), "image") { export(false) },
            CrItem(tr("Close", "Kapat"), "x") { onHome() },
        )),
        CrMenu(tr("Edit", "Düzen"), listOf(
            CrItem(tr("Undo", "Geri al"), "undo-2", enabled = d.canUndo) { d.undo() },
            CrItem(tr("Redo", "Yinele"), "redo-2", enabled = d.canRedo) { d.redo() },
            CrItem(tr("Fill…", "Doldur…"), "paint-bucket") { d.push(tr("Fill", "Doldur")); android.graphics.Canvas(d.target()).drawColor(fg.toArgb()); d.bump() },
            CrItem(tr("Clear", "Temizle"), "trash") { d.push(tr("Clear", "Temizle")); d.target().eraseColor(0); d.bump() },
        )),
        CrMenu(tr("Image", "Görüntü"), listOf(
            CrItem(tr("Rotate 90° right", "90° sağa döndür"), "rotate-cw") { both(tr("Rotate", "Döndür")) { transform(it, Matrix().apply { postRotate(90f) }) } },
            CrItem(tr("Rotate 90° left", "90° sola döndür"), "rotate-cw") { both(tr("Rotate", "Döndür")) { transform(it, Matrix().apply { postRotate(-90f) }) } },
            CrItem(tr("Rotate 180°", "180° döndür"), "rotate-cw") { both(tr("Rotate", "Döndür")) { transform(it, Matrix().apply { postRotate(180f) }) } },
            CrItem(tr("Flip horizontal", "Yatay çevir"), "arrow-left-right") { both(tr("Flip", "Çevir")) { transform(it, Matrix().apply { preScale(-1f, 1f) }) } },
            CrItem(tr("Flip vertical", "Dikey çevir"), "arrow-left-right") { both(tr("Flip", "Çevir")) { transform(it, Matrix().apply { preScale(1f, -1f) }) } },
            CrItem(tr("Image size…", "Görüntü boyutu…"), "scan-line") { sizeDlg = true },
            CrItem(tr("Crop", "Kırp"), "crop", enabled = crop != null) { applyCrop() },
            CrItem(tr("Remove background", "Arka planı kaldır"), "wand-sparkles") { removeBg() },
            CrItem(tr("Quick background removal", "Hızlı arka plan silme"), "wand") { quickBg() },
        ) + PhotoAdjust.ALL.filter { !it.filter }.map { a -> CrItem(tr(a.en, a.tr) + if (a.ps.isEmpty()) "" else "…", a.icon) { if (a.ps.isEmpty()) runFx(tr(a.en, a.tr)) { PhotoAdjust.apply(it, a.key, FloatArray(0)) } else adjDlg = a } }),
        CrMenu(tr("Layer", "Katman"), listOf(CrItem(tr("New layer", "Yeni katman"), "plus") { d.addLayer() }) + layerItems() + listOf(
            CrItem(tr("Flatten Image", "Görüntüyü düzleştir"), "layers") { d.push(tr("Flatten", "Düzleştir"), true); d.setBoth(d.composite(opaque = true), Bitmap.createBitmap(d.w, d.h, Bitmap.Config.ARGB_8888)) },
        )),
        CrMenu(tr("Select", "Seç"), listOf(
            CrItem(tr("All", "Tümü"), "square-dashed") { tool = "marquee"; crop = Offset.Zero to Offset(d.w.toFloat(), d.h.toFloat()) },
            CrItem(tr("Deselect", "Seçimi kaldır"), "x", enabled = crop != null) { crop = null },
            CrItem(tr("Clear selection", "Seçimi sil"), "trash", enabled = crop != null) {
                val (a, b) = crop!!; d.push(tr("Clear", "Temizle"))
                android.graphics.Canvas(d.target()).drawRect(RectF(min(a.x, b.x), min(a.y, b.y), max(a.x, b.x), max(a.y, b.y)), Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }); d.bump()
            },
            CrItem(tr("Fill selection", "Seçimi doldur"), "paint-bucket", enabled = crop != null) {
                val (a, b) = crop!!; d.push(tr("Fill", "Doldur"))
                android.graphics.Canvas(d.target()).drawRect(RectF(min(a.x, b.x), min(a.y, b.y), max(a.x, b.x), max(a.y, b.y)), Paint().apply { color = fg.toArgb() }); d.bump()
            },
        )),
        CrMenu(tr("Filter", "Filtre"), CLASSIC.map { (k, n) -> CrItem(tr(n.first, n.second), "sparkles") { runFx(tr(n.first, n.second)) { classic(it, k) } } } +
            PhotoCraftFx.ALL.map { f -> CrItem(tr(f.en, f.tr), "wand") { runFx(tr(f.en, f.tr)) { PhotoCraftFx.apply(it, f.key, 4096).mut() } } } +
            PhotoAdjust.ALL.filter { it.filter }.map { a -> CrItem(tr(a.en, a.tr) + "…", a.icon) { adjDlg = a } }),
        CrMenu(tr("View", "Görünüm"), listOf(
            CrItem(tr("Zoom in", "Yakınlaştır"), "zoom-in") { zoom = (zoom * 1.5f).coerceAtMost(32f) },
            CrItem(tr("Zoom out", "Uzaklaştır"), "minus") { zoom = (zoom / 1.5f).coerceAtLeast(.1f) },
            CrItem(tr("Fit on screen", "Ekrana sığdır"), "scan-line") { zoom = 1f; pan = Offset.Zero },
        )),
        CrMenu(tr("Window", "Pencere"), listOf(
            CrItem(tr("Color", "Renk"), "palette", checked = CraftView.panels) { CraftView.panels = !CraftView.panels },
            CrItem(tr("Tools", "Araçlar"), "brush", checked = CraftView.tools) { CraftView.tools = !CraftView.tools },
        )),
    )

    val adjTab = CrTab("sliders-horizontal", tr("Adjustments", "Ayarlamalar")) {
        CrSlider(pal, tr("Brightness", "Parlaklık"), aB, -100f..100f) { aB = it }
        CrSlider(pal, tr("Contrast", "Kontrast"), aC, -100f..100f) { aC = it }
        CrSlider(pal, tr("Saturation", "Doygunluk"), aS, -100f..100f) { aS = it }
        CrSlider(pal, tr("Hue", "Ton"), aH, -180f..180f, { "${it.toInt()}°" }) { aH = it }
        CrSlider(pal, tr("Warmth", "Sıcaklık"), aW, -100f..100f) { aW = it }
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CrText(pal, tr("Apply", "Uygula"), primary = true, icon = "check") { applyAdj() }
            CrText(pal, tr("Reset", "Sıfırla"), icon = "undo-2") { aB = 0f; aC = 0f; aS = 0f; aH = 0f; aW = 0f }
        }
        // the rest of Image > Adjustments and the Filter menu, each with its own window
        PhotoAdjust.ALL.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { a ->
                    Row(Modifier.weight(1f).clip(RoundedCornerShape(pal.round.coerceAtMost(8.dp))).background(pal.field).clickable { if (a.ps.isEmpty()) runFx(tr(a.en, a.tr)) { PhotoAdjust.apply(it, a.key, FloatArray(0)) } else adjDlg = a }
                        .padding(horizontal = 8.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        CrIcon(a.icon, pal.dim, 16.dp); Spacer(Modifier.width(6.dp))
                        Text(tr(a.en, a.tr), color = pal.text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    val layersTab = CrTab("layers", tr("Layers", "Katmanlar")) {
        // the blend mode and opacity of the active layer, as at the top of PhotoCraft's Layers panel
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(pal.round.coerceAtMost(8.dp))).background(pal.field).clickable { blendMenu = true }.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(BLENDS[d.cur.blend.coerceIn(0, BLENDS.lastIndex)].let { tr(it.first, it.second) }, color = pal.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    CrIcon("arrow-down", pal.dim, 14.dp)
                }
                CrPopup(pal, blendMenu, { blendMenu = false }, BLENDS.mapIndexed { i, (en, t) -> CrItem(tr(en, t), checked = d.cur.blend == i) { setBlend(i) } })
            }
            Spacer(Modifier.width(6.dp))
            CrBtn(pal, "ellipsis", size = 32.dp) { layerMenu = d.active }
        }
        CrSlider(pal, tr("Opacity", "Opaklık"), d.cur.alpha * 100, 0f..100f, { "${it.toInt()}%" }) { d.pushOrder(tr("Opacity", "Opaklık"), "alpha" to d.cur); d.cur.alpha = it / 100f; d.bump() }
        // the tools of the layers: add, copy, up, down, merge, cut out, delete
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            CrBtn(pal, "plus", size = 32.dp) { d.addLayer() }
            CrBtn(pal, "copy", size = 32.dp) { d.duplicate() }
            CrBtn(pal, "arrow-up", size = 32.dp, enabled = d.active < d.layers.size - 1) { d.moveLayer(1) }
            CrBtn(pal, "arrow-down", size = 32.dp, enabled = d.active > 0) { d.moveLayer(-1) }
            CrBtn(pal, "layers", size = 32.dp, enabled = d.active > 0) { d.mergeDown() }
            CrBtn(pal, "wand-sparkles", size = 32.dp) { removeBg() }
            Spacer(Modifier.weight(1f))
            CrBtn(pal, "trash", size = 32.dp, enabled = d.layers.size > 1) { d.deleteLayer() }
        }
        // the stack, top layer first, as in PhotoCraft; each layer has its own ⋮ menu
        for (i in d.layers.indices.reversed()) {
            val l = d.layers[i]
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(pal.round.coerceAtMost(8.dp))).background(if (d.active == i) pal.sel else pal.field).clickable { d.active = i; d.bump() }.padding(6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                CrBtn(pal, if (l.visible) "eye" else "eye-off", size = 30.dp) { toggleHide(l) }
                Box(Modifier.size(40.dp).background(Color.White).border(1.dp, pal.border)) {
                    val bm = l.bmp
                    Image(remember(bm, d.rev) { Bitmap.createScaledBitmap(bm, 80, max(1, 80 * bm.height / max(1, bm.width)), true).asImageBitmap() }, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                }
                Column(Modifier.padding(start = 10.dp).weight(1f)) {
                    Text(if (i == 0) tr("Background", "Arka plan") else l.name.replace("Layer", tr("Layer", "Katman")), color = if (l.visible) pal.text else pal.faint, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (l.blend != 0 || l.alpha < 1f) Text(listOfNotNull(BLENDS[l.blend.coerceIn(0, BLENDS.lastIndex)].let { tr(it.first, it.second) }.takeIf { l.blend != 0 }, "${(l.alpha * 100).toInt()}%".takeIf { l.alpha < 1f }).joinToString("  ·  "),
                        color = pal.dim, fontSize = 11.sp, maxLines = 1)
                }
                Box {
                    CrBtn(pal, "ellipsis", size = 30.dp) { d.active = i; d.bump(); layerMenu = i }
                    CrPopup(pal, layerMenu == i, { layerMenu = -1 }, layerItems())
                }
            }
        }
    }
    val colorTab = CrTab("palette", tr("Color", "Renk")) {
        val hsv = remember(fg) { FloatArray(3).also { android.graphics.Color.colorToHSV(fg.toArgb(), it) } }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).background(fg).border(1.dp, pal.border))
            Spacer(Modifier.width(10.dp))
            Text("#%06X".format(fg.toArgb() and 0xFFFFFF), color = pal.text, fontSize = 13.sp)
        }
        CrSlider(pal, tr("Hue", "Ton"), hsv[0], 0f..360f, { "${it.toInt()}°" }) { fg = Color(android.graphics.Color.HSVToColor(floatArrayOf(it, hsv[1], hsv[2]))) }
        CrSlider(pal, tr("Saturation", "Doygunluk"), hsv[1] * 100, 0f..100f) { fg = Color(android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], it / 100f, hsv[2]))) }
        CrSlider(pal, tr("Brightness", "Parlaklık"), hsv[2] * 100, 0f..100f) { fg = Color(android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], hsv[1], it / 100f))) }
    }
    val swatchTab = CrTab("swatch-book", tr("Swatches", "Renk örnekleri")) {
        SWATCHES.chunked(8).forEach { row ->
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { s -> Box(Modifier.size(28.dp).background(s).border(1.dp, if (s == fg) pal.accent else pal.border).clickable { fg = s }) }
            }
        }
    }
    val thumbs by produceState<Map<String, Bitmap>>(emptyMap(), d) {
        val small = withContext(Dispatchers.Default) {
            val b = d.composite(opaque = true); val k = 120f / max(b.width, b.height); val sm = Bitmap.createScaledBitmap(b, max(1, (b.width * k).toInt()), max(1, (b.height * k).toInt()), true)
            // a blank page shows nothing of a filter: the previews are made from a small sample picture then (sky, sun, hills)
            val px = IntArray(sm.width * sm.height).also { sm.getPixels(it, 0, sm.width, 0, 0, sm.width, sm.height) }
            if (px.distinct().size > 24) sm else Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888).also { o ->
                val cv = android.graphics.Canvas(o); val pt = Paint(Paint.ANTI_ALIAS_FLAG)
                pt.shader = android.graphics.LinearGradient(0f, 0f, 0f, 120f, 0xFF3A7BD5.toInt(), 0xFFF5C26B.toInt(), android.graphics.Shader.TileMode.CLAMP); cv.drawRect(0f, 0f, 120f, 120f, pt); pt.shader = null
                pt.color = 0xFFFFE08A.toInt(); cv.drawCircle(84f, 40f, 16f, pt)
                pt.color = 0xFF2E7D32.toInt(); cv.drawOval(-30f, 70f, 80f, 150f, pt); pt.color = 0xFF1B5E20.toInt(); cv.drawOval(40f, 80f, 160f, 160f, pt)
                pt.color = 0xFF5D4037.toInt(); cv.drawRect(26f, 62f, 32f, 84f, pt); pt.color = 0xFF43A047.toInt(); cv.drawCircle(29f, 58f, 12f, pt)
            }
        }
        val m = linkedMapOf<String, Bitmap>()
        CLASSIC.forEach { (k, _) -> m[k] = withContext(Dispatchers.Default) { classic(small, k) }; value = m.toMap() }
        PhotoCraftFx.ALL.forEach { f -> m[f.key] = withContext(Dispatchers.Default) { PhotoCraftFx.apply(small, f.key, 120) }; value = m.toMap() }
    }
    val fxTab = CrTab("sparkles", tr("Filter Gallery", "Filtre galerisi")) {
        val all = CLASSIC.map { (k, n) -> Triple(k, tr(n.first, n.second), true) } + PhotoCraftFx.ALL.map { Triple(it.key, tr(it.en, it.tr), false) }
        all.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { (k, n, cl) ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(3.dp)).background(pal.field).clickable {
                        runFx(n) { if (cl) classic(it, k) else PhotoCraftFx.apply(it, k, 4096).mut() }
                    }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth().aspectRatio(1f).background(pal.canvas)) {
                            thumbs[k]?.let { Image(remember(it) { it.asImageBitmap() }, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                        }
                        Text(n, color = pal.dim, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    val histTab = CrTab("clock", tr("History", "Geçmiş")) {
        // every step (up to 300); a tap goes back, or forward again, to it
        Text("${d.history.size} / ${PixelUndo.STEPS}", color = pal.faint, fontSize = 11.sp, modifier = Modifier.padding(bottom = 4.dp))
        @Composable fun step(n: String, on: Boolean, ahead: Boolean, click: () -> Unit) = Text(n, color = if (on) pal.text else if (ahead) pal.faint else pal.dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(if (on) pal.sel else Color.Transparent).clickable { click() }.padding(horizontal = 6.dp, vertical = 4.dp))
        step(tr("Open", "Açılış"), d.history.isEmpty(), false) { d.goTo(-1) }
        d.history.forEachIndexed { i, n -> step(n, i == d.history.lastIndex, false) { d.goTo(i) } }
        d.future.forEachIndexed { j, n -> step(n, false, true) { d.goAhead(j) } }
    }

    fun selRect(): android.graphics.Rect? = crop?.let { (a, b) ->
        android.graphics.Rect(min(a.x, b.x).toInt().coerceIn(0, d.w), min(a.y, b.y).toInt().coerceIn(0, d.h), max(a.x, b.x).toInt().coerceIn(0, d.w), max(a.y, b.y).toInt().coerceIn(0, d.h))
    }?.takeIf { it.width() > 0 && it.height() > 0 }
    fun copySel(): Boolean {
        val r = selRect(); val t = d.target()
        PhotoClip.bmp = if (r != null) Bitmap.createBitmap(t, r.left, r.top, r.width(), r.height()) else t.copy(Bitmap.Config.ARGB_8888, false)
        return true
    }
    fun clearSel() {
        val r = selRect(); d.push(tr("Clear", "Temizle"))
        if (r != null) android.graphics.Canvas(d.target()).drawRect(android.graphics.RectF(r), Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) })
        else d.target().eraseColor(android.graphics.Color.TRANSPARENT)
        d.bump()
    }
    fun paste() {
        PhotoClip.bmp?.let { d.addPicture(tr("Pasted", "Yapıştırılan"), it); return }
        val cm = c.getSystemService(android.content.ClipboardManager::class.java)
        val uri = runCatching { cm?.primaryClip?.getItemAt(0)?.uri }.getOrNull() ?: return
        scope.launch {
            val b = withContext(Dispatchers.IO) { runCatching { c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } }.getOrNull() }
            if (b != null) d.addPicture(tr("Pasted", "Yapıştırılan"), b)
        }
    }
    fun onKey(e: androidx.compose.ui.input.key.KeyEvent): Boolean {
        if (textAt != null || e.type != androidx.compose.ui.input.key.KeyEventType.KeyDown) return false
        val ctrl = e.isCtrlPressed; val sh = e.isShiftPressed
        val step = if (sh) 10 else 1
        fun nudge(x: Int, y: Int): Boolean { d.push(tr("Move", "Taşı")); d.nudge(x, y); return true }
        return when (e.key) {
            Key.Z -> if (ctrl) { if (sh) d.redo() else d.undo(); true } else false
            Key.Y -> if (ctrl) { d.redo(); true } else false
            Key.A -> if (ctrl) { tool = "marquee"; crop = Offset.Zero to Offset(d.w.toFloat(), d.h.toFloat()); true } else false
            Key.D -> if (ctrl) { crop = null; true } else false
            Key.S -> if (ctrl) { export(true); true } else false
            Key.C -> if (ctrl) copySel() else false
            Key.X -> if (ctrl) { copySel(); clearSel(); true } else false
            Key.V -> if (ctrl) { paste(); true } else false
            Key.J -> if (ctrl) { d.duplicate(); true } else false
            Key.N -> if (ctrl && sh) { d.addLayer(); true } else false
            Key.Delete, Key.Backspace -> { clearSel(); true }
            Key.Escape -> if (crop != null) { crop = null; true } else false
            Key.DirectionLeft -> nudge(-step, 0)
            Key.DirectionRight -> nudge(step, 0)
            Key.DirectionUp -> nudge(0, -step)
            Key.DirectionDown -> nudge(0, step)
            Key.LeftBracket -> { brush = (brush - 2f).coerceAtLeast(1f); true }
            Key.RightBracket -> { brush = (brush + 2f).coerceAtMost(400f); true }
            Key.B -> if (!ctrl) { tool = "brush"; true } else false
            Key.E -> if (!ctrl) { tool = "eraser"; true } else false
            Key.M -> if (!ctrl) { tool = "marquee"; true } else false
            else -> false
        }
    }

    val k = toolKey.entries.firstOrNull { it.value == tool }?.key
    CraftShell(
        pal, "PhotoCraft", (StudioFile.name.ifBlank { tr("Untitled", "Adsız") }) + "  ${d.w}×${d.h}", menus, onHome,
        undo = { d.undo() }, canUndo = d.canUndo, redo = { d.redo() }, canRedo = d.canRedo,
        actions = { CrBtn(pal, "save") { export(true) } },
        keys = { onKey(it) },
        rail = {
            sections.forEachIndexed { si, sec ->
                if (si > 0) Box(Modifier.padding(vertical = 3.dp).width(26.dp).height(1.dp).background(pal.border))
                sec.forEach { (ic, key) -> CrBtn(pal, ic, on = tool == key) { tool = key; if (key != "crop" && key != "marquee") crop = null } }
            }
            Spacer(Modifier.height(8.dp))
            // the colour chips as PhotoCraft draws them in Pro: default-colours and swap icons over two round chips, foreground over background
            Row(Modifier.width(38.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.size(14.dp).clickable { fg = Color.Black; bg = Color.White }) { Box(Modifier.size(8.dp).align(Alignment.BottomEnd).background(Color.White)); Box(Modifier.size(8.dp).background(Color.Black).border(1.dp, pal.icon)) }
                Box(Modifier.size(14.dp).clickable { val t = fg; fg = bg; bg = t }) { CrIcon("arrow-left-right", pal.icon, 13.dp) }
            }
            Box(Modifier.size(40.dp).padding(top = 2.dp)) {
                Box(Modifier.size(24.dp).align(Alignment.BottomEnd).clip(androidx.compose.foundation.shape.CircleShape).background(bg).border(1.dp, pal.border, androidx.compose.foundation.shape.CircleShape))
                Box(Modifier.size(26.dp).align(Alignment.TopStart).clip(androidx.compose.foundation.shape.CircleShape).background(pal.panel).padding(2.dp).clip(androidx.compose.foundation.shape.CircleShape).background(fg).border(1.dp, pal.text.copy(alpha = .9f), androidx.compose.foundation.shape.CircleShape))
            }
        },
        options = {
            CrIcon(k ?: "brush", pal.text, 18.dp); Spacer(Modifier.width(10.dp))
            if (tool == "marquee") { CrText(pal, tr("Select all", "Tümünü seç"), icon = "square-dashed") { crop = Offset.Zero to Offset(d.w.toFloat(), d.h.toFloat()) }; Spacer(Modifier.width(6.dp))
                CrText(pal, tr("Crop", "Kırp"), icon = "crop", primary = crop != null) { applyCrop() }; Spacer(Modifier.width(6.dp)); CrText(pal, tr("Deselect", "Seçimi kaldır"), icon = "x") { crop = null } }
            when (tool) {
                "brush", "eraser", "line", "rect", "ellipse" -> {
                    if (tool == "brush" || tool == "eraser") {
                        val kinds = if (tool == "brush") BRUSH_KINDS else ERASER_KINDS
                        kinds.forEach { (key, ic, n) ->
                            val on = (if (tool == "brush") brushKind else eraserKind) == key
                            Row(Modifier.padding(end = 4.dp).clip(RoundedCornerShape(6.dp)).background(if (on) pal.sel else Color.Transparent).clickable {
                                if (tool == "brush") { brushKind = key; BRUSH_SIZES[key]?.let { brush = it } } else eraserKind = key
                            }.padding(horizontal = 6.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                CrIcon(ic, if (on) pal.accent else pal.dim, 16.dp)
                                if (on) Text(tr(n.first, n.second), color = pal.text, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    CrBarSlider(pal, tr("Size", "Boyut"), brush, 1f..200f, { "${it.toInt()} px" }) { brush = it }
                    CrBarSlider(pal, tr("Opacity", "Opaklık"), opacity * 100, 1f..100f, { "${it.toInt()}%" }) { opacity = it / 100f }
                    if (tool == "rect" || tool == "ellipse") CrText(pal, tr("Fill", "Dolgu"), on = fillShape, icon = "paint-bucket") { fillShape = !fillShape }
                }
                "fill" -> { CrBarSlider(pal, tr("Tolerance", "Tolerans"), tol, 0f..255f) { tol = it }; CrBarSlider(pal, tr("Opacity", "Opaklık"), opacity * 100, 1f..100f, { "${it.toInt()}%" }) { opacity = it / 100f } }
                "text" -> CrBarSlider(pal, tr("Size", "Boyut"), textSize, 8f..400f, { "${it.toInt()} px" }) { textSize = it }
                "crop" -> {
                    CrText(pal, tr("Crop", "Kırp"), primary = true, icon = "check") { applyCrop() }; Spacer(Modifier.width(6.dp))
                    CrText(pal, tr("Cancel", "Vazgeç"), icon = "x") { crop = null }; Spacer(Modifier.width(6.dp))
                    CrText(pal, "1:1", icon = "square") { val s = min(d.w, d.h).toFloat(); crop = Offset((d.w - s) / 2, (d.h - s) / 2) to Offset((d.w + s) / 2, (d.h + s) / 2) }
                }
                "hand" -> { CrText(pal, "100%", icon = "zoom-in") { zoom = 1f; pan = Offset.Zero } }
                else -> Text(tr("Layer: ", "Katman: ") + (if (d.active == 0) tr("Background", "Arka plan") else d.cur.name.replace("Layer", tr("Layer", "Katman"))), color = pal.dim, fontSize = 12.sp)
            }
            if (busy) CircularProgressIndicator(color = pal.accent, strokeWidth = 2.dp, modifier = Modifier.padding(start = 8.dp).size(18.dp))
        },
        // the dock as in PhotoCraft's Essentials: Color | Swatches, Properties | Adjustments, History, Layers
        groups = listOf(listOf(colorTab, swatchTab), listOf(adjTab, fxTab), listOf(histTab), listOf(layersTab)),
        status = "${(zoom * 100).toInt()}%  ·  ${d.w} × ${d.h} px  ·  " + (if (d.active == 0) tr("Background", "Arka plan") else d.cur.name.replace("Layer", tr("Layer", "Katman"))),
    ) {
        fun geo(cw: Float, ch: Float): Pair<Offset, Float> {
            val s = min(cw / d.w, ch / d.h) * .92f * zoom
            return Offset((cw - d.w * s) / 2 + pan.x, (ch - d.h * s) / 2 + pan.y) to s
        }
        val adjFilter = if (adjOn) ColorFilter.colorMatrix(ColorMatrix(adjMatrix(aB, aC, aS, aH, aW).array)) else null
        Canvas(Modifier.fillMaxSize().pointerInput(d, tool) {
            awaitEachGesture {
                val first = awaitFirstDown(requireUnconsumed = false)
                // the S Pen's side button (or the pen's eraser end) rubs out while held
                penErase = first.type == androidx.compose.ui.input.pointer.PointerType.Eraser ||
                    (first.type == androidx.compose.ui.input.pointer.PointerType.Stylus && (currentEvent.buttons.isPrimaryPressed || currentEvent.buttons.isSecondaryPressed))
                fun img(p: Offset): Offset { val (o, s) = geo(size.width.toFloat(), size.height.toFloat()); return (p - o) / s }
                var multi = false
                val drawTool = tool != "hand"
                if (drawTool) when (tool) {
                    "picker" -> pick(img(first.position))
                    "fill" -> fill(img(first.position))
                    "text" -> textAt = img(first.position)
                    "crop", "marquee" -> crop = img(first.position) to img(first.position)
                    "zoom" -> { zoom = (zoom * 1.6f).coerceAtMost(32f) }
                    "move" -> moveBy = Offset.Zero
                    else -> { pts.clear(); pts.add(img(first.position)) }
                }
                while (true) {
                    val ev = awaitPointerEvent()
                    val down = ev.changes.filter { it.pressed }
                    if (down.isEmpty()) break
                    if (down.size >= 2 || !drawTool) {
                        if (down.size >= 2 && !multi) { multi = true; pts.clear() }
                        zoom = (zoom * ev.calculateZoom()).coerceIn(.1f, 32f); pan += ev.calculatePan()
                    } else if (!multi) {
                        val p = img(down[0].position)
                        when (tool) {
                            "brush", "eraser" -> pts.add(p)
                            "line", "rect", "ellipse" -> { if (pts.size > 1) pts[1] = p else pts.add(p) }
                            "crop", "marquee" -> crop = crop?.first?.let { it to p }
                            "move" -> { val (_, s) = geo(size.width.toFloat(), size.height.toFloat()); moveBy += down[0].positionChange() / s }
                            "picker" -> pick(p)
                        }
                    }
                    ev.changes.forEach { it.consume() }
                }
                if (!multi) when (tool) {
                    "brush", "eraser" -> commitStroke(); "line", "rect", "ellipse" -> commitShape()
                    "move" -> if (moveBy != Offset.Zero) {
                        // Move tool: shifts the active layer
                        d.push(tr("Move", "Taşı")); val t = d.target(); val out = Bitmap.createBitmap(t.width, t.height, Bitmap.Config.ARGB_8888)
                        android.graphics.Canvas(out).drawBitmap(t, moveBy.x, moveBy.y, null); d.setTarget(out); moveBy = Offset.Zero
                    }
                }
            }
        }) {
            @Suppress("UNUSED_VARIABLE") val r = d.rev
            val (o, s) = geo(size.width, size.height)
            // transparency checkerboard
            val cell = 12f
            val iw = d.w * s; val ih = d.h * s
            drawRect(Color.White, o, Size(iw, ih))
            val x0 = max(0f, -o.x); val x1 = min(iw, size.width - o.x); val y0 = max(0f, -o.y); val y1 = min(ih, size.height - o.y)
            var cy = (y0 / cell).toInt()
            while (cy * cell < y1) { var cx = (x0 / cell).toInt()
                while (cx * cell < x1) { if ((cx + cy) % 2 == 1) drawRect(Color(0xFFCCCCCC), Offset(o.x + cx * cell, o.y + cy * cell), Size(min(cell, iw - cx * cell), min(cell, ih - cy * cell))); cx++ }
                cy++ }
            translate(o.x, o.y) {
                scale(s, pivot = Offset.Zero) {
                    d.layers.forEachIndexed { li, l -> if (l.visible) drawImage(l.bmp.asImageBitmap(), if (d.active == li) moveBy else Offset.Zero, alpha = l.alpha, colorFilter = if (li == 0) adjFilter else null, blendMode = layerBlend(l)) }
                    val col = fg.copy(alpha = opacity)
                    if (pts.isNotEmpty()) when (tool) {
                        "brush", "eraser" -> {
                            val path = androidx.compose.ui.graphics.Path().apply { moveTo(pts[0].x, pts[0].y); for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y); if (pts.size == 1) lineTo(pts[0].x + .1f, pts[0].y) }
                            drawPath(path, if (tool == "eraser" || penErase) Color.White.copy(alpha = .6f) else col, style = Stroke(brush, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                        "line" -> if (pts.size > 1) drawLine(col, pts[0], pts[1], brush, StrokeCap.Round)
                        "rect", "ellipse" -> if (pts.size > 1) {
                            val tl = Offset(min(pts[0].x, pts[1].x), min(pts[0].y, pts[1].y)); val sz = Size(abs(pts[1].x - pts[0].x), abs(pts[1].y - pts[0].y))
                            val st = if (fillShape) androidx.compose.ui.graphics.drawscope.Fill else Stroke(brush)
                            if (tool == "rect") drawRect(col, tl, sz, style = st) else drawOval(col, tl, sz, style = st)
                        }
                    }
                    crop?.let { (a, b) ->
                        val tl = Offset(min(a.x, b.x), min(a.y, b.y)); val br = Offset(max(a.x, b.x), max(a.y, b.y))
                        val dim = Color.Black.copy(alpha = if (tool == "crop") .55f else 0f)
                        drawRect(dim, Offset.Zero, Size(d.w.toFloat(), tl.y)); drawRect(dim, Offset(0f, br.y), Size(d.w.toFloat(), d.h - br.y))
                        drawRect(dim, Offset(0f, tl.y), Size(tl.x, br.y - tl.y)); drawRect(dim, Offset(br.x, tl.y), Size(d.w - br.x, br.y - tl.y))
                        drawRect(Color.White, tl, Size(br.x - tl.x, br.y - tl.y), style = Stroke(2f / s))
                        if (tool == "marquee") drawRect(Color.Black, tl, Size(br.x - tl.x, br.y - tl.y), style = Stroke(1f / s, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6f / s, 6f / s))))
                        if (tool == "crop") for (i in 1..2) {
                            val x = tl.x + (br.x - tl.x) * i / 3; val y = tl.y + (br.y - tl.y) * i / 3
                            drawLine(Color.White.copy(alpha = .5f), Offset(x, tl.y), Offset(x, br.y), 1f / s); drawLine(Color.White.copy(alpha = .5f), Offset(tl.x, y), Offset(br.x, y), 1f / s)
                        }
                    }
                }
            }
            drawRect(Color.Black.copy(alpha = .5f), o, Size(iw, ih), style = Stroke(1f))
        }
    }

    textAt?.let { at ->
        var txt by remember { mutableStateOf("") }
        var pad by remember { mutableStateOf(false) }
        fun face(): android.graphics.Typeface {
            val base = android.graphics.Typeface.create(TEXT_FONTS.getOrNull(tFont)?.first ?: "sans-serif", android.graphics.Typeface.NORMAL)
            val st = (if (tBold) android.graphics.Typeface.BOLD else 0) or (if (tItalic) android.graphics.Typeface.ITALIC else 0)
            return android.graphics.Typeface.create(base, st)
        }
        fun paintOf(): Paint { val ts = textSize; return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fg.copy(alpha = opacity).toArgb(); textSize = ts; typeface = face()
            isUnderlineText = tUnder; isStrikeThruText = tStrike
            textAlign = when (tAlign) { 1 -> Paint.Align.CENTER; 2 -> Paint.Align.RIGHT; else -> Paint.Align.LEFT }
            if (tShadow) setShadowLayer(ts * .08f, ts * .05f, ts * .05f, android.graphics.Color.argb(160, 0, 0, 0))
        } }
        CrDialog(pal, tr("Text", "Metin"), { textAt = null }) {
            BasicTextField(txt, { txt = it }, textStyle = TextStyle(color = pal.text, fontSize = 16.sp), cursorBrush = androidx.compose.ui.graphics.SolidColor(pal.accent),
                modifier = Modifier.fillMaxWidth().background(pal.field).border(1.dp, pal.border).padding(10.dp))
            // the type: font, style, alignment and the size (typed on its own number pad)
            Row(Modifier.fillMaxWidth().padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TEXT_FONTS.forEachIndexed { i, (fam, n) ->
                    Box(Modifier.clip(RoundedCornerShape(pal.round.coerceAtMost(8.dp))).background(if (tFont == i) pal.sel else pal.field).border(1.dp, if (tFont == i) pal.accent else pal.border, RoundedCornerShape(pal.round.coerceAtMost(8.dp)))
                        .clickable { tFont = i }.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text(n, color = pal.text, fontSize = 13.sp, fontFamily = androidx.compose.ui.text.font.FontFamily(android.graphics.Typeface.create(fam, android.graphics.Typeface.NORMAL)))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                @Composable fun tog(label: String, on: Boolean, style: TextStyle, click: () -> Unit) = Box(Modifier.size(34.dp).clip(RoundedCornerShape(6.dp)).background(if (on) pal.sel else Color.Transparent).clickable { click() }, contentAlignment = Alignment.Center) { Text(label, color = if (on) pal.accent else pal.text, style = style) }
                tog("B", tBold, TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold)) { tBold = !tBold }
                tog("I", tItalic, TextStyle(fontSize = 15.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)) { tItalic = !tItalic }
                tog("U", tUnder, TextStyle(fontSize = 15.sp, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)) { tUnder = !tUnder }
                tog("S", tStrike, TextStyle(fontSize = 15.sp, textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough)) { tStrike = !tStrike }
                tog("◐", tShadow, TextStyle(fontSize = 15.sp)) { tShadow = !tShadow }
                Spacer(Modifier.width(4.dp))
                listOf("⇤", "≡", "⇥").forEachIndexed { i, g -> tog(g, tAlign == i, TextStyle(fontSize = 15.sp)) { tAlign = i } }
                Spacer(Modifier.weight(1f))
                Box {
                    Row(Modifier.clip(RoundedCornerShape(6.dp)).background(pal.field).border(1.dp, if (pad) pal.accent else pal.border, RoundedCornerShape(6.dp)).clickable { pad = !pad }.padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Text("${textSize.toInt()} px", color = pal.text, fontSize = 13.sp)
                    }
                    if (pad) NumPadPopup(pal, textSize.toInt(), 4..1000, { pad = false }) { textSize = it.toFloat() }
                }
            }
            // how it will look, in the chosen colour
            val prevBmp = remember(txt, tFont, tBold, tItalic, tUnder, tStrike, tShadow, tAlign, fg) {
                val p = paintOf().apply { textSize = 42f; textAlign = Paint.Align.LEFT }
                val line = txt.lines().firstOrNull()?.ifBlank { null } ?: "Aa Bb 123"
                val w = (p.measureText(line) + 24).toInt().coerceIn(40, 1400); val bm = Bitmap.createBitmap(w, 64, Bitmap.Config.ARGB_8888)
                android.graphics.Canvas(bm).drawText(line, 12f, 46f, p); bm.asImageBitmap()
            }
            Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(56.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF808080)), contentAlignment = Alignment.CenterStart) {
                Image(prevBmp, null, Modifier.fillMaxHeight().padding(4.dp), contentScale = ContentScale.FillHeight, alignment = Alignment.CenterStart)
            }
            Row(Modifier.padding(top = 8.dp)) {
                Spacer(Modifier.weight(1f))
                CrText(pal, "OK", primary = true, icon = "check") {
                    if (txt.isNotBlank()) {
                        // every text is its own layer, named after its words
                        d.addLayer(); d.cur.name = txt.lines().first().take(24)
                        val p = paintOf()
                        val cv = android.graphics.Canvas(d.target())
                        txt.lines().forEachIndexed { i, line -> cv.drawText(line, at.x, at.y + i * textSize * 1.2f, p) }
                        d.bump()
                    }
                    textAt = null
                }
            }
        }
    }
    if (magicDlg) {
        var prog by remember { mutableStateOf<Float?>(null) }
        var failed by remember { mutableStateOf(false) }
        CrDialog(pal, tr("Magic eraser", "Sihirli silgi"), { if (prog == null) magicDlg = false }) {
            Text(tr("Paint over what should go; it is filled in from around it, on the phone. The model is downloaded once (about 40 MB).",
                "Gitmesini istediğin yeri boya; çevresinden doldurulur, telefonda. Model bir kez indirilir (yaklaşık 40 MB)."), color = pal.dim, fontSize = 12.sp)
            prog?.let { androidx.compose.material3.LinearProgressIndicator(progress = { it }, color = pal.accent, trackColor = pal.field, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) }
            if (failed) Text(tr("Download failed", "İndirme başarısız"), color = Color(0xFFE57373), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                if (prog == null) CrText(pal, tr("Cancel", "Vazgeç"), icon = "x") { magicDlg = false }
                if (prog == null) CrText(pal, tr("Download", "İndir"), primary = true, icon = "arrow-down") {
                    prog = 0f; failed = false
                    scope.launch {
                        val ok = MagicErase.download(c) { v -> prog = v }
                        prog = null
                        if (ok) magicDlg = false else failed = true
                    }
                }
            }
        }
    }
    if (bgDlg) {
        var prog by remember { mutableStateOf<Float?>(null) }
        var failed by remember { mutableStateOf(false) }
        CrDialog(pal, tr("Remove background", "Arka planı kaldır"), { if (prog == null) bgDlg = false }) {
            var net by remember { mutableStateOf(BgRemove.choice(c)) }
            Text(tr("The subject finder works on the phone. It is downloaded once (about ${BgRemove.sizeText(c)}).", "Konu bulucu telefonda çalışır. Bir kez indirilir (yaklaşık ${BgRemove.sizeText(c)})."), color = pal.dim, fontSize = 12.sp)
            // Sharp (IS-Net) finds the right subject with clean edges; Fast (U²-NetP) is small and quick but rough
            if (prog == null) Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CrText(pal, tr("Sharp", "Net"), on = net == "sharp") { net = "sharp"; BgRemove.setChoice(c, "sharp"); if (BgRemove.installed(c)) { bgDlg = false; removeBg(bgNew) } }
                CrText(pal, tr("Fast", "Hızlı"), on = net == "fast") { net = "fast"; BgRemove.setChoice(c, "fast"); if (BgRemove.installed(c)) { bgDlg = false; removeBg(bgNew) } }
            }
            prog?.let { androidx.compose.material3.LinearProgressIndicator(progress = { it }, color = pal.accent, trackColor = pal.field, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) }
            if (failed) Text(tr("Download failed", "İndirme başarısız"), color = Color(0xFFE57373), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                if (prog == null) CrText(pal, tr("Cancel", "Vazgeç"), icon = "x") { bgDlg = false }
                if (prog == null) CrText(pal, tr("Simple", "Basit"), icon = "wand") { bgDlg = false; quickBg(bgNew) }
                if (prog == null) CrText(pal, tr("Download", "İndir"), primary = true, icon = "arrow-down") {
                    prog = 0f; failed = false
                    scope.launch {
                        val ok = BgRemove.download(c) { v -> prog = v }
                        prog = null
                        if (ok) { bgDlg = false; removeBg(bgNew) } else failed = true
                    }
                }
            }
        }
    }
    if (propDlg) {
        val l = d.cur
        var name by remember { mutableStateOf(l.name) }
        CrDialog(pal, tr("Layer properties", "Katman özellikleri"), { propDlg = false }) {
            BasicTextField(name, { name = it.take(60) }, singleLine = true, textStyle = TextStyle(color = pal.text, fontSize = 14.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(pal.accent),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(pal.round.coerceAtMost(8.dp))).background(pal.field).padding(horizontal = 10.dp, vertical = 10.dp))
            CrHeader(pal, tr("Blend mode", "Karışım modu"))
            BLENDS.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { (en, t) -> val i = BLENDS.indexOfFirst { it.first == en }
                        Text(tr(en, t), color = if (l.blend == i) pal.accent else pal.text, fontSize = 12.sp,
                            modifier = Modifier.weight(1f).padding(vertical = 2.dp).clip(RoundedCornerShape(6.dp)).background(if (l.blend == i) pal.sel else pal.field).clickable { setBlend(i) }.padding(8.dp))
                    }
                }
            }
            CrSlider(pal, tr("Opacity", "Opaklık"), l.alpha * 100, 0f..100f, { "${it.toInt()}%" }) { d.pushOrder(tr("Opacity", "Opaklık"), "alpha" to l); l.alpha = it / 100f; d.bump() }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                CrText(pal, "OK", primary = true, icon = "check") {
                    val n = name.trim()
                    if (n.isNotEmpty() && n != l.name) { d.pushOrder(tr("Rename layer", "Katmanı yeniden adlandır")); l.name = n; d.bump() }
                    propDlg = false
                }
            }
        }
    }
    adjDlg?.let { a -> AdjustDialog(pal, a, d.target(), { adjDlg = null }) { vals -> adjDlg = null; runFx(tr(a.en, a.tr)) { PhotoAdjust.apply(it, a.key, vals) } } }
    if (newDlg) NewCanvasDialog(pal, { newDlg = false }) { w, h, col -> newDlg = false; StudioFile.newBlank(w, h, col); onNew() }
    if (sizeDlg) {
        var pct by remember { mutableFloatStateOf(100f) }
        CrDialog(pal, tr("Image size", "Görüntü boyutu"), { sizeDlg = false }) {
            CrSlider(pal, "${(d.w * pct / 100).toInt()} × ${(d.h * pct / 100).toInt()}", pct, 10f..200f, { "${it.toInt()}%" }) { pct = it }
            Row(Modifier.padding(top = 8.dp)) {
                Spacer(Modifier.weight(1f))
                CrText(pal, "OK", primary = true, icon = "check") {
                    sizeDlg = false
                    val nw = max(1, (d.w * pct / 100).toInt()); val nh = max(1, (d.h * pct / 100).toInt())
                    if (nw != d.w) both(tr("Image size", "Görüntü boyutu")) { Bitmap.createScaledBitmap(it, nw, nh, true).mut() }
                }
            }
        }
    }
}

/** File > New, as Photoshop's: presets by kind (social, screen, paper at 300 dpi, photo, icon), width and height of its own, portrait or landscape,
 *  the background, and a preview of the page at its real proportions. */
@Composable
internal fun NewCanvasDialog(pal: CraftPal, dismiss: () -> Unit, create: (Int, Int, Int) -> Unit) {
    val groups = listOf(
        tr("Social", "Sosyal") to listOf(Triple(1080, 1080, tr("Post", "Gönderi")), Triple(1080, 1350, tr("Portrait post", "Dikey gönderi")), Triple(1080, 1920, tr("Story", "Hikâye")), Triple(1280, 720, tr("Thumbnail", "Küçük resim"))),
        tr("Screen", "Ekran") to listOf(Triple(1920, 1080, "HD"), Triple(2560, 1440, "QHD"), Triple(3840, 2160, "4K"), Triple(1080, 2400, tr("Phone", "Telefon"))),
        tr("Paper", "Kâğıt") to listOf(Triple(2480, 3508, "A4"), Triple(1748, 2480, "A5"), Triple(3508, 4961, "A3"), Triple(2550, 3300, "Letter"), Triple(2550, 4200, "Legal")),
        tr("Photo", "Fotoğraf") to listOf(Triple(1200, 1800, "10×15"), Triple(1500, 2100, "13×18"), Triple(2048, 1536, "4:3"), Triple(1800, 1200, "3:2")),
        tr("Icon", "Simge") to listOf(Triple(512, 512, "512"), Triple(1024, 1024, "1024"), Triple(192, 192, "192")),
    )
    var g by remember { mutableIntStateOf(0) }
    var w by remember { mutableIntStateOf(1080) }
    var h by remember { mutableIntStateOf(1080) }
    var wt by remember { mutableStateOf("1080") }
    var ht by remember { mutableStateOf("1080") }
    var bgc by remember { mutableIntStateOf(0) }
    val bgs = listOf(android.graphics.Color.WHITE to tr("White", "Beyaz"), android.graphics.Color.BLACK to tr("Black", "Siyah"), 0 to tr("Transparent", "Saydam"))
    fun set(nw: Int, nh: Int) { w = nw.coerceIn(1, 8192); h = nh.coerceIn(1, 8192); wt = w.toString(); ht = h.toString() }
    CrDialog(pal, tr("New document", "Yeni belge"), dismiss) {
        Column(Modifier.heightIn(max = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * .72f).dp).verticalScroll(rememberScrollState())) {
            // the page as it will be: its proportions, its background (a checkerboard for transparent) and its size
            Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(pal.round)).background(pal.canvas), contentAlignment = Alignment.Center) {
                val ar = w.toFloat() / h.coerceAtLeast(1)
                Box(Modifier.padding(14.dp).then(if (ar >= 1f) Modifier.fillMaxWidth() else Modifier.fillMaxHeight()).aspectRatio(ar.coerceIn(.2f, 5f)).border(1.dp, pal.border)) {
                    if (bgc == 2) androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                        val k = 8.dp.toPx(); var y = 0f; var row = 0
                        while (y < size.height) { var x = if (row % 2 == 0) 0f else k; while (x < size.width) { drawRect(Color(0xFF9E9E9E), androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Size(k, k)); x += 2 * k }; y += k; row++ }
                    } else Box(Modifier.fillMaxSize().background(Color(bgs[bgc].first)))
                }
                Text("$w × $h px", color = pal.dim, fontSize = 11.sp, modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp))
            }
            Row(Modifier.padding(top = 10.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                groups.forEachIndexed { i, (n, _) -> CrText(pal, n, on = g == i) { g = i } }
            }
            groups[g].second.chunked(2).forEach { row ->
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { (pw, ph, n) -> CrText(pal, "$n  $pw×$ph", on = (w == pw && h == ph) || (w == ph && h == pw), icon = if (pw > ph) "rectangle-horizontal" else "square") { set(pw, ph) } }
                }
            }
            CrHeader(pal, tr("Size", "Boyut"))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                @Composable fun num(v: String, on: (String) -> Unit) = androidx.compose.foundation.text.BasicTextField(v, { t -> on(t.filter { it.isDigit() }.take(4)) }, singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = pal.text, fontSize = 14.sp), cursorBrush = androidx.compose.ui.graphics.SolidColor(pal.accent),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    modifier = Modifier.width(76.dp).clip(RoundedCornerShape(pal.round)).background(pal.field).border(1.dp, pal.border, RoundedCornerShape(pal.round)).padding(horizontal = 10.dp, vertical = 8.dp))
                num(wt) { wt = it; it.toIntOrNull()?.let { v -> if (v > 0) w = v.coerceAtMost(8192) } }
                Text("×", color = pal.dim, fontSize = 14.sp)
                num(ht) { ht = it; it.toIntOrNull()?.let { v -> if (v > 0) h = v.coerceAtMost(8192) } }
                // portrait / landscape
                CrBtn(pal, "rotate-cw") { set(h, w) }
            }
            CrHeader(pal, tr("Background", "Arka plan"))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { bgs.forEachIndexed { i, (_, n) -> CrText(pal, n, on = bgc == i) { bgc = i } } }
        }
        Row(Modifier.padding(top = 12.dp)) {
            Spacer(Modifier.weight(1f))
            CrText(pal, tr("Create", "Oluştur"), primary = true, icon = "file-plus") { create(w, h, bgs[bgc].first) }
        }
    }
}

/** FilmCraft's File > New project: the frame first (landscape, vertical, square…) shown as a preview, then the video to put in it. */
@Composable
internal fun NewFilmDialog(pal: CraftPal, dismiss: () -> Unit, create: (String) -> Unit) {
    val frames = listOf(
        Triple("16:9", "1920 × 1080", tr("Landscape · YouTube", "Yatay · YouTube")),
        Triple("9:16", "1080 × 1920", tr("Vertical · Reels, Shorts, TikTok", "Dikey · Reels, Shorts, TikTok")),
        Triple("1:1", "1080 × 1080", tr("Square · post", "Kare · gönderi")),
        Triple("4:5", "1080 × 1350", tr("Portrait · post", "Dikey gönderi")),
        Triple("orig", tr("As the video", "Video gibi"), tr("Keep the video's own frame", "Videonun kendi karesi")),
    )
    var sel by remember { mutableIntStateOf(0) }
    CrDialog(pal, tr("New project", "Yeni proje"), dismiss) {
        Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(pal.round)).background(pal.canvas), contentAlignment = Alignment.Center) {
            val ar = when (frames[sel].first) { "9:16" -> 9f / 16f; "1:1" -> 1f; "4:5" -> .8f; else -> 16f / 9f }
            Box(Modifier.padding(14.dp).then(if (ar >= 1f) Modifier.fillMaxWidth() else Modifier.fillMaxHeight()).aspectRatio(ar).clip(RoundedCornerShape(4.dp)).background(Color(0xFF1A1A1A)).border(1.dp, pal.accent, RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
                CrIcon("film", pal.faint, 28.dp)
            }
            Text(frames[sel].second, color = pal.dim, fontSize = 11.sp, modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp))
        }
        frames.forEachIndexed { i, (k, size, what) ->
            Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(pal.round)).background(if (sel == i) pal.sel else pal.field).clickable { sel = i }.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(if (k == "orig") "—" else k, color = pal.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(52.dp))
                Column(Modifier.weight(1f)) {
                    Text(what, color = pal.text, fontSize = 13.sp)
                    Text(size, color = pal.faint, fontSize = 11.sp)
                }
                if (sel == i) CrIcon("check", pal.accent, 16.dp)
            }
        }
        Row(Modifier.padding(top = 12.dp)) {
            Spacer(Modifier.weight(1f))
            CrText(pal, tr("Create", "Oluştur"), primary = true, icon = "file-plus") { create(frames[sel].first) }
        }
    }
}

/** one adjustment's window: its sliders over a small live preview of the layer */
@Composable
internal fun AdjustDialog(pal: CraftPal, a: PhotoAdjust.A, src: Bitmap, dismiss: () -> Unit, apply: (FloatArray) -> Unit) {
    val vals = remember(a.key) { mutableStateListOf(*a.ps.map { it.def }.toTypedArray()) }
    val small = remember(src) { val k = min(1f, 360f / max(src.width, src.height)); if (k < 1f) Bitmap.createScaledBitmap(src, max(1, (src.width * k).toInt()), max(1, (src.height * k).toInt()), true) else src }
    val prev by produceState<Bitmap?>(null, a.key, vals.toList()) {
        delay(60)
        // blur sizes are in pixels of the page: the preview's are made smaller in the same measure
        val k = small.width.toFloat() / src.width
        val v = FloatArray(vals.size) { i -> if (a.filter && a.ps[i].en in setOf("Radius", "Distance")) max(a.ps[i].min.coerceAtMost(.5f), vals[i] * k) else vals[i] }
        value = withContext(Dispatchers.Default) { runCatching { PhotoAdjust.apply(small, a.key, v) }.getOrNull() } ?: value
    }
    CrDialog(pal, tr(a.en, a.tr), dismiss) {
        Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(pal.round)).background(pal.canvas), contentAlignment = Alignment.Center) {
            val b = prev ?: small
            Image(remember(b) { b.asImageBitmap() }, null, Modifier.fillMaxSize().padding(6.dp), contentScale = ContentScale.Fit)
        }
        a.ps.forEachIndexed { i, p ->
            CrSlider(pal, tr(p.en, p.tr), vals[i], p.min..p.max, { if (p.max - p.min <= 4f) String.format("%.2f", it) else it.toInt().toString() }) { vals[i] = it }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            CrText(pal, tr("Reset", "Sıfırla"), icon = "undo-2") { a.ps.forEachIndexed { i, p -> vals[i] = p.def } }
            CrText(pal, tr("Cancel", "Vazgeç"), icon = "x") { dismiss() }
            CrText(pal, "OK", primary = true, icon = "check") { apply(vals.toFloatArray()) }
        }
    }
}

/** the fonts every phone has */
internal val TEXT_FONTS = listOf(
    "sans-serif" to "Sans", "sans-serif-light" to "Light", "sans-serif-medium" to "Medium", "sans-serif-black" to "Black", "sans-serif-condensed" to "Condensed",
    "serif" to "Serif", "monospace" to "Mono", "serif-monospace" to "Typewriter", "casual" to "Casual", "cursive" to "Cursive", "sans-serif-smallcaps" to "Small Caps",
)

/** a small number pad that floats over a value: digits, delete, − / + and OK */
@Composable
internal fun NumPadPopup(pal: CraftPal, start: Int, range: IntRange, dismiss: () -> Unit, set: (Int) -> Unit) {
    var s by remember { mutableStateOf("") }
    fun cur() = (s.toIntOrNull() ?: start)
    androidx.compose.ui.window.Popup(alignment = Alignment.BottomEnd, onDismissRequest = dismiss, properties = androidx.compose.ui.window.PopupProperties(focusable = true)) {
        Column(Modifier.width(196.dp).clip(RoundedCornerShape(10.dp)).background(pal.panel).border(1.dp, pal.border, RoundedCornerShape(10.dp)).padding(6.dp)) {
            Text(s.ifEmpty { start.toString() }, color = if (s.isEmpty()) pal.dim else pal.text, fontSize = 20.sp, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
            listOf(listOf("7", "8", "9", "⌫"), listOf("4", "5", "6", "−"), listOf("1", "2", "3", "+"), listOf("", "0", "", "✓")).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { k ->
                        Box(Modifier.weight(1f).height(40.dp).padding(vertical = 2.dp).clip(RoundedCornerShape(6.dp)).background(if (k == "✓") pal.accent else if (k.isEmpty()) Color.Transparent else pal.field)
                            .then(if (k.isEmpty()) Modifier else Modifier.clickable {
                                when (k) {
                                    "⌫" -> s = s.dropLast(1)
                                    "−" -> { val v = (cur() - 1).coerceIn(range); s = v.toString(); set(v) }
                                    "+" -> { val v = (cur() + 1).coerceIn(range); s = v.toString(); set(v) }
                                    "✓" -> { set(cur().coerceIn(range)); dismiss() }
                                    else -> if (s.length < 5) { s += k; s.toIntOrNull()?.takeIf { it in range }?.let(set) }
                                }
                            }), contentAlignment = Alignment.Center) {
                            Text(k, color = if (k == "✓") Color.White else pal.text, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
}

/** the brushes and erasers of the options bar: key, icon, name */
internal val BRUSH_KINDS = listOf(
    Triple("brush", "brush", "Brush" to "Fırça"), Triple("pencil", "pencil", "Pencil" to "Kalem"), Triple("pen", "pen-line", "Pen" to "Mürekkep"),
    Triple("marker", "highlighter", "Marker" to "Keçeli"), Triple("highlighter", "highlighter", "Highlighter" to "Fosforlu"), Triple("airbrush", "spray-can", "Airbrush" to "Sprey"),
    Triple("crayon", "waves", "Crayon" to "Pastel"), Triple("calligraphy", "pen-line", "Calligraphy" to "Hat"),
)
internal val BRUSH_SIZES = mapOf("pencil" to 2f, "pen" to 4f, "marker" to 18f, "highlighter" to 26f, "airbrush" to 40f, "crayon" to 14f, "calligraphy" to 16f)
internal val ERASER_KINDS = listOf(Triple("hard", "eraser", "Hard" to "Sert"), Triple("soft", "circle-dot", "Soft" to "Yumuşak"), Triple("block", "square", "Block" to "Blok"), Triple("magic", "wand", "Magic" to "Sihirli"))
