package com.umutk.pulse.extras.gamehub

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.PathParser

/**
 * Game Hub's icon as Pulse itself shows it: the white line gamepad on the black rounded square, like every other app of Pulse. Drawn here from the same paths as
 * drawable/launch_gamehub.xml, because a small update brings code but no pictures: an APK that still has the purple one shows the right icon all the same.
 */
class GameHubIcon : Drawable() {
    private val ground = PathParser.createPathFromPathData("M54,0 C96,0 108,12 108,54 C108,96 96,108 54,108 C12,108 0,96 0,54 C0,12 12,0 54,0 Z")
    private val line = PathParser.createPathFromPathData("M35,37 H73 C83,37 88,44 90,54 L93,69 C94.5,77 89,82 83,80 C79,79 76.5,75 73.5,70 H34.5 C31.5,75 29,79 25,80 C19,82 13.5,77 15,69 L18,54 C20,44 25,37 35,37 Z M37,49 V61 M31,55 H43")
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun draw(c: Canvas) {
        val b = bounds; if (b.isEmpty) return
        c.save(); c.translate(b.left.toFloat(), b.top.toFloat()); c.scale(b.width() / 108f, b.height() / 108f)
        p.style = Paint.Style.FILL; p.color = 0xFF000000.toInt(); c.drawPath(ground, p)
        p.color = 0xFFFFFFFF.toInt(); c.drawCircle(69f, 50f, 3.5f, p); c.drawCircle(77f, 58f, 3.5f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 5.5f; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND; c.drawPath(line, p)
        c.restore()
    }
    override fun getIntrinsicWidth() = 288
    override fun getIntrinsicHeight() = 288
    override fun setAlpha(a: Int) { p.alpha = a }
    override fun setColorFilter(f: ColorFilter?) { p.colorFilter = f }
    @Deprecated("Deprecated in Java") override fun getOpacity() = PixelFormat.TRANSLUCENT

    companion object {
        /** The same as a picture for a screen of Pulse. */
        fun picture(): ImageBitmap = Bitmap.createBitmap(288, 288, Bitmap.Config.ARGB_8888).also { b -> GameHubIcon().apply { setBounds(0, 0, 288, 288); draw(Canvas(b)) } }.asImageBitmap()
        /** The icon for a launcher entry, when it is Game Hub's own plain one; null for every other. */
        fun of(c: Context, pkg: String?, activity: String?): Drawable? = if (pkg == c.packageName && activity?.endsWith(".GameHubLauncher") == true) GameHubIcon() else null
    }
}
