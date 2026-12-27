package com.umutk.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Matrix
import android.graphics.Rect
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.max

/** A part of a picture in full sharpness; its place in the whole picture as it is shown, 0 to 1. */
internal class ImgPart(val img: ImageBitmap, val l: Float, val t: Float, val r: Float, val b: Float)

/** Reads parts of a picture's file without reading all of it (a 50-megapixel photo would not fit). Files Android cannot read in parts give nothing, and the picture stays as it was. */
internal class ImgRegion(private val ctx: Context, private val s: ImgSrc) {
    private var dec: BitmapRegionDecoder? = null; private var asked = false; private var shut = false; private var turn = 0
    private fun open(): BitmapRegionDecoder? { if (shut) return null; if (asked) return dec; asked = true
        // turned pictures (the camera notes how the phone was held); mirrored ones are left alone
        turn = if (Build.VERSION.SDK_INT < 24) 0 else runCatching { imgStream(ctx, s)?.use { when (android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) { 0, 1 -> 0; 6 -> 90; 3 -> 180; 8 -> 270; else -> -1 } } }.getOrNull() ?: 0
        if (turn >= 0) dec = runCatching { imgStream(ctx, s)?.use { @Suppress("DEPRECATION") BitmapRegionDecoder.newInstance(it, false) } }.getOrNull()
        return dec }

    /** The long edge of the file in pixels; 0 when it cannot be read in parts. */
    @Synchronized fun long(): Int = open()?.let { max(it.width, it.height) } ?: 0

    /** The part between ([u0], [v0]) and ([u1], [v1]) of the picture as it is shown, about [want] pixels long. */
    @Synchronized fun read(u0: Float, v0: Float, u1: Float, v1: Float, want: Int): ImgPart? = runCatching { val d = open() ?: return null
        val a = u0.coerceIn(0f, 1f); val b = v0.coerceIn(0f, 1f); val c = u1.coerceIn(0f, 1f); val e = v1.coerceIn(0f, 1f); if (c <= a || e <= b) return null
        val p = when (turn) { 90 -> floatArrayOf(b, 1 - c, e, 1 - a); 180 -> floatArrayOf(1 - c, 1 - e, 1 - a, 1 - b); 270 -> floatArrayOf(1 - e, a, 1 - b, c); else -> floatArrayOf(a, b, c, e) }
        val w = d.width; val h = d.height
        val q = Rect((p[0] * w).toInt() - 1, (p[1] * h).toInt() - 1, (p[2] * w).toInt() + 2, (p[3] * h).toInt() + 2); if (!q.intersect(0, 0, w, h) || q.isEmpty) return null
        var n = 1; while (max(q.width(), q.height()) / (n * 2) >= want || q.width().toLong() * q.height() / (n * n) > 9_000_000L) n *= 2
        val raw = d.decodeRegion(q, BitmapFactory.Options().apply { inSampleSize = n; inPreferredConfig = Bitmap.Config.ARGB_8888 }) ?: return null
        val out = if (turn == 0) raw else Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, Matrix().apply { postRotate(turn.toFloat()) }, true)
        val x0 = q.left.toFloat() / w; val x1 = q.right.toFloat() / w; val y0 = q.top.toFloat() / h; val y1 = q.bottom.toFloat() / h
        when (turn) { 90 -> ImgPart(out.asImageBitmap(), 1 - y1, x0, 1 - y0, x1); 180 -> ImgPart(out.asImageBitmap(), 1 - x1, 1 - y1, 1 - x0, 1 - y0); 270 -> ImgPart(out.asImageBitmap(), y0, 1 - x1, y1, 1 - x0); else -> ImgPart(out.asImageBitmap(), x0, y0, x1, y1) }
    }.getOrNull()

    @Synchronized fun close() { shut = true; dec?.recycle(); dec = null }
}
