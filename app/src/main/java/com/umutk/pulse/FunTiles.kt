package com.umutk.pulse

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.service.quicksettings.Tile
import com.umutk.pulse.features.FunTools
import android.graphics.drawable.Icon

/** The tile's drawable at [res], white, turned by [angle] and moved by [dx] (a share of the size), as a bitmap. */
private fun ToolkitTile.drawn(res: Int, angle: Float = 0f, dx: Float = 0f, scale: Float = 1f): Bitmap? {
    val d = androidx.core.content.ContextCompat.getDrawable(this, res)?.mutate() ?: return null
    val size = 128
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val cv = Canvas(bmp)
    cv.translate(dx * size, 0f)
    cv.rotate(angle, size / 2f, size / 2f)
    cv.scale(scale, scale, size / 2f, size / 2f)
    val pad = size / 10
    d.setBounds(pad, pad, size - pad, size - pad); d.setTint(android.graphics.Color.WHITE); d.draw(cv)
    return bmp
}

/** The wheel of names: a tap turns the wheel in the panel and the picked name shows, then the names still on the wheel. */
@androidx.annotation.RequiresApi(24)
class WheelTile : ToolkitTile() {
    override val start: String get() = "toolkit:wheel"
    override val trName: String get() = "İsim çarkı"
    override val picture: Int? get() = R.drawable.ic_qs_wheel
    override fun subtitleFor(values: FloatArray?): String? {
        val left = FunTools.wheelNames(this)
        val w = FunTools.wheelLast(this)
        if (left.isEmpty()) return tr("Add names", "İsim ekle")
        return listOfNotNull(w, left.joinToString(", ")).joinToString(" · ")
    }

    /** The wheel cut into [n] slices (every other one dimmed, as the tile has one colour) turned by [angle], the pointer at the top. */
    private fun wheel(n: Int, angle: Float): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val c = size / 2f; val r = size * .4f; val cy = c + size * .05f
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
        val sweep = 360f / n.coerceAtLeast(1)
        for (i in 0 until n) {
            p.alpha = if (i % 2 == 0) 255 else 110
            cv.drawArc(c - r, cy - r, c + r, cy + r, -90f + angle + i * sweep, sweep, true, p)
        }
        p.alpha = 255; p.color = android.graphics.Color.BLACK
        p.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
        cv.drawCircle(c, cy, r * .16f, p)
        p.xfermode = null; p.color = android.graphics.Color.WHITE
        val tip = android.graphics.Path().apply { moveTo(c - size * .08f, cy - r - size * .09f); lineTo(c + size * .08f, cy - r - size * .09f); lineTo(c, cy - r + size * .04f); close() }
        cv.drawPath(tip, p)
        return bmp
    }

    override fun onClick() {
        val names = FunTools.wheelNames(this)
        if (names.size < 2) { openPulse(start); return }
        val i = FunTools.wheelPickIndex(this)
        val n = names.size
        val sweep = 360f / n
        val end = ((360f - (i + .5f) * sweep) % 360f + 360f) % 360f
        val travel = 720f + end
        FunTools.commitWheel(this, i)
        val frames = 18
        playFrames(frames, { k ->
            val t = k / frames.toFloat()
            wheel(n, travel * (1f - (1f - t) * (1f - t) * (1f - t)))
        }, { k -> 90L + (110L * (k / frames.toFloat()) * (k / frames.toFloat())).toLong() }) {
            qsTile?.apply { state = Tile.STATE_ACTIVE; icon = Icon.createWithBitmap(wheel(n, end)); subtitleCompat = subtitleFor(null); updateTile() }
        }
    }
}

/** The Magic 8 ball: a tap shakes the ball and its answer shows on the tile. */
@androidx.annotation.RequiresApi(24)
class EightBallTile : ToolkitTile() {
    override val start: String get() = "toolkit:ball8"
    override val trName: String get() = "Sihirli 8 topu"
    override val picture: Int? get() = R.drawable.ic_qs_8ball
    override fun subtitleFor(values: FloatArray?): String? = FunTools.ballText(FunTools.ballLast(this))
    override fun onClick() {
        FunTools.shakeBall(this)
        val frames = 10
        playFrames(frames, { k ->
            val damp = 1f - k / frames.toFloat()
            val sx = kotlin.math.sin(k * 1.9f) * .12f * damp
            drawn(R.drawable.ic_qs_8ball, sx * 120f, sx)
        }, { 95L }) { paint() }
    }
}

/** Rock paper scissors: a tap throws a hand; the tile shows it. */
@androidx.annotation.RequiresApi(24)
class RpsTile : ToolkitTile() {
    override val start: String get() = "toolkit:scissors"
    override val trName: String get() = "Taş kâğıt makas"
    private val pics = intArrayOf(R.drawable.ic_qs_rock, R.drawable.ic_qs_paper, R.drawable.ic_qs_scissors)
    override val picture: Int? get() = FunTools.rpsLast(this).takeIf { it in 0..2 }?.let { pics[it] }
    override fun subtitleFor(values: FloatArray?): String? = FunTools.rpsLast(this).takeIf { it in 0..2 }?.let { FunTools.rpsName(it) }
    override fun onClick() {
        FunTools.throwRps(this)
        playFrames(9, { k -> drawn(pics[k % 3], 0f, 0f, .85f + .15f * (k % 2)) }, { k -> 90L + k * 10L }) { paint() }
    }
}

/** Glasses of water today: a tap adds one; the glass on the tile fills toward the goal. */
@androidx.annotation.RequiresApi(24)
class WaterTile : ToolkitTile() {
    override val start: String get() = "toolkit:water"
    override val trName: String get() = "Su"
    override fun subtitleFor(values: FloatArray?): String? = "${FunTools.water(this)} / ${FunTools.waterGoal(this)}"
    override fun active(): Boolean = FunTools.water(this) >= FunTools.waterGoal(this)
    private fun frac(n: Int) = n / FunTools.waterGoal(this).toFloat()
    private fun show() { qsTile?.apply { icon = Icon.createWithBitmap(FunTools.glassBitmap(frac(FunTools.water(this@WaterTile)))); subtitleCompat = subtitleFor(null); updateTile() } }
    override fun onStartListening() { super.onStartListening(); if (!animating) show() }
    override fun repaint() { paint(); show() }
    override fun onClick() {
        val from = FunTools.water(this)
        FunTools.setWater(this, from + 1)
        val frames = 6
        playFrames(frames, { k -> FunTools.glassBitmap(frac(from) + (frac(from + 1) - frac(from)) * (k + 1) / frames) }, { 95L }) { paint(); show() }
    }
}

/** A counter: a tap adds one and the number is the tile's picture; a long press on the tile sets it back to nought. */
@androidx.annotation.RequiresApi(24)
class CounterTile : ToolkitTile() {
    override val start: String get() = "toolkit:tally"
    override val trName: String get() = "Sayaç"
    override fun subtitleFor(values: FloatArray?): String? = FunTools.count(this).toString()
    private fun show() {
        val n = FunTools.count(this)
        qsTile?.apply {
            icon = if (n == 0) Icon.createWithResource(this@CounterTile, R.drawable.ic_qs_counter) else Icon.createWithBitmap(FunTools.numberBitmap(n.toString()))
            subtitleCompat = n.toString(); updateTile()
        }
    }
    override fun onStartListening() { super.onStartListening(); if (!animating) show() }
    override fun repaint() { paint(); show() }
    override fun onClick() {
        val n = FunTools.count(this) + 1
        FunTools.setCount(this, n)
        playFrames(3, { k -> val b = FunTools.numberBitmap(n.toString()); if (k == 0) Bitmap.createScaledBitmap(b, 104, 104, true).let { s -> Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888).also { Canvas(it).drawBitmap(s, 12f, 12f, null) } } else b }, { 90L }) { paint(); show() }
    }
}
