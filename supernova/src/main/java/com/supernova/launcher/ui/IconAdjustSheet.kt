package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.scale
import androidx.core.graphics.withClip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.GalleryIconCodec
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min

// The picture of an icon, moved, sized and turned by hand before it is kept:
// a picked photo used to be cut to its middle square at once, which left it
// far too big in the icon. The part outside the icon's frame stays in sight,
// dimmed, so it is clear what is left out; what the picture doesn't reach
// takes the colour picked under it.
object IconAdjustSheet {

    fun show(
        context: Context,
        picture: Bitmap,
        // The icon's outline in a frame of the given side; null is a plain
        // rounded square, the launcher's own shape being the phone's.
        shape: (Float) -> Path?,
        accent: Int,
        onDone: (Bitmap) -> Unit
    ) {
        val density = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()
        val editor = IconAdjustView(context, picture, shape)
        val body = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), 0)
        }
        val side = min(context.resources.displayMetrics.widthPixels - dp(96), context.resources.displayMetrics.heightPixels / 2)
        body.addView(editor, LinearLayout.LayoutParams(side, side).apply { gravity = Gravity.CENTER_HORIZONTAL })

        val size = SeekBar(context).apply {
            max = STEPS
            contentDescription = context.getString(R.string.icon_adjust_size)
        }
        body.addView(size, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)).apply { topMargin = dp(8) })
        size.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, at: Int, byHand: Boolean) {
                if (byHand) editor.zoomTo(at / STEPS.toFloat())
            }
            override fun onStartTrackingTouch(bar: SeekBar) = Unit
            override fun onStopTrackingTouch(bar: SeekBar) = Unit
        })
        editor.onZoom = { size.progress = (it * STEPS).toInt() }

        val tools = LinearLayout(context).apply { gravity = Gravity.CENTER }
        fun tool(@DrawableRes icon: Int, @StringRes label: Int, act: () -> Unit) {
            tools.addView(
                ImageView(context).apply {
                    setImageResource(icon)
                    setColorFilter(context.getColor(R.color.textPrimary))
                    scaleType = ImageView.ScaleType.CENTER_INSIDE
                    contentDescription = context.getString(label)
                    background = AppCompatResources.getDrawable(context, R.drawable.ripple_icon)
                    setOnClickListener { act() }
                },
                LinearLayout.LayoutParams(0, dp(44), 1f)
            )
        }
        tool(R.drawable.ic_adjust_fit, R.string.icon_adjust_fit) { editor.fit() }
        tool(R.drawable.ic_adjust_fill, R.string.icon_adjust_fill) { editor.fill() }
        tool(R.drawable.ic_adjust_turn, R.string.icon_adjust_turn) { editor.turn() }
        tool(R.drawable.ic_adjust_flip, R.string.icon_adjust_flip) { editor.flip() }
        body.addView(tools)

        val row = LinearLayout(context)
        val dots = mutableListOf<BackDot>()
        backs(picture, accent).forEach { back ->
            val dot = BackDot(context, back).apply {
                isSelected = back == editor.back
                setOnClickListener {
                    editor.back = back
                    dots.forEach { it.isSelected = it === this; it.invalidate() }
                }
            }
            dots += dot
            row.addView(dot, LinearLayout.LayoutParams(dp(40), dp(40)).apply { marginEnd = dp(6) })
        }
        val hue = SeekBar(context).apply {
            max = 360
            progressDrawable = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                IntArray(7) { Color.HSVToColor(floatArrayOf(it * 60f, .8f, .9f)) }
            ).apply { cornerRadius = dp(6).toFloat(); setSize(0, dp(12)) }
            splitTrack = false
            contentDescription = context.getString(R.string.icon_adjust_colour)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, at: Int, byHand: Boolean) {
                    if (!byHand) return
                    editor.back = Back(Color.HSVToColor(floatArrayOf(at.toFloat(), .8f, .9f)), null)
                    dots.forEach { it.isSelected = false; it.invalidate() }
                }
                override fun onStartTrackingTouch(bar: SeekBar) = Unit
                override fun onStopTrackingTouch(bar: SeekBar) = Unit
            })
        }
        body.addView(HorizontalScrollView(context).apply { isHorizontalScrollBarEnabled = false; addView(row) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
        body.addView(hue, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(36)).apply { topMargin = dp(6) })

        MaterialAlertDialogBuilder(context)
            .setView(android.widget.ScrollView(context).apply { addView(FrameLayout(context).apply { addView(body) }) })
            .setPositiveButton(R.string.save) { _, _ -> onDone(editor.result(GalleryIconCodec.ICON_SIZE)) }
            .setNegativeButton(R.string.cancel, null)
            .showTracked()
    }

    // What lies under the picture: a colour (0 is none), or the picture
    // itself, blurred.
    class Back(val colour: Int, val blur: Bitmap?) {
        override fun equals(other: Any?) = other is Back && other.colour == colour && (other.blur == null) == (blur == null)
        override fun hashCode() = colour * 2 + if (blur == null) 0 else 1
    }

    private fun backs(picture: Bitmap, accent: Int): List<Back> {
        val tiny = picture.scale(1, 1)
        val own = ColorUtils.setAlphaComponent(tiny.getPixel(0, 0), 255)
        val soft = picture.scale(6, 6).scale(128, 128)
        return listOf(Back(0, null), Back(Color.BLACK, null), Back(Color.WHITE, null), Back(0, soft), Back(own, null),
            Back(ColorUtils.blendARGB(own, Color.BLACK, .5f), null), Back(accent, null), Back(0xFF1C1C1E.toInt(), null)).distinct()
    }

    private const val STEPS = 1000
}

// One background to pick, as a disc; the picked one wears a ring.
private class BackDot(context: Context, val back: IconAdjustSheet.Back) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    override fun onDraw(canvas: Canvas) {
        val c = width / 2f
        val r = c * .74f
        canvas.withClip(Path().apply { addCircle(c, c, r, Path.Direction.CW) }) {
            if (back.blur != null) drawBitmap(back.blur, null, android.graphics.RectF(c - r, c - r, c + r, c + r), paint)
            else if (back.colour == 0) checks(this, width.toFloat(), paint)
            else drawColor(back.colour)
        }
        paint.style = Paint.Style.STROKE
        paint.color = context.getColor(R.color.textPrimary)
        paint.alpha = if (isSelected) 255 else 60
        paint.strokeWidth = c * if (isSelected) .12f else .04f
        canvas.drawCircle(c, c, if (isSelected) c * .9f else r, paint)
        paint.style = Paint.Style.FILL
        paint.alpha = 255
    }
}

private fun checks(canvas: Canvas, side: Float, paint: Paint) {
    val step = side / 8
    for (y in 0 until 8) for (x in 0 until 8) {
        paint.color = if ((x + y) % 2 == 0) 0xFF9A9A9A.toInt() else 0xFFCFCFCF.toInt()
        canvas.drawRect(x * step, y * step, (x + 1) * step, (y + 1) * step, paint)
    }
}

@SuppressLint("ViewConstructor")
private class IconAdjustView(context: Context, private val picture: Bitmap, private val shape: (Float) -> Path?) : View(context) {

    var back = IconAdjustSheet.Back(if (picture.hasAlpha()) 0 else Color.BLACK, null)
        set(value) { field = value; invalidate() }
    var onZoom: (Float) -> Unit = {}

    // Where the picture lies, in a frame of side 1 around its own middle.
    private var zoom = 1f
    private var x = 0f
    private var y = 0f
    private var angle = 0f
    private var mirrored = false
    private var lastTurn = Float.NaN

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val spot = Matrix()

    private val frame get() = width * FRAME
    private val inset get() = (width - frame) / 2

    private val pinch = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(d: ScaleGestureDetector): Boolean {
            val to = (zoom * d.scaleFactor).coerceIn(MIN, MAX)
            val by = to / zoom
            val fx = (d.focusX - width / 2f) / frame
            val fy = (d.focusY - height / 2f) / frame
            x = fx + (x - fx) * by
            y = fy + (y - fy) * by
            zoom = to
            moved()
            return true
        }
    })
    private val drag = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent) = true
        override fun onScroll(e1: MotionEvent?, e2: MotionEvent, dx: Float, dy: Float): Boolean {
            x -= dx / frame
            y -= dy / frame
            moved()
            return true
        }
        override fun onDoubleTap(e: MotionEvent): Boolean { if (zoom > 1.01f) fit() else fill(); return true }
    })

    init { post { fit() } }

    // Whole in the frame / covering it. zoom 1 is the picture's long side
    // against the frame's.
    fun fit() { zoom = 1f; x = 0f; y = 0f; moved() }
    fun fill() {
        zoom = (max(picture.width, picture.height) / min(picture.width, picture.height).toFloat()).coerceIn(MIN, MAX)
        x = 0f; y = 0f
        moved()
    }
    fun turn() { angle = (Math.round(angle / 90f) * 90f + 90f) % 360f; moved() }
    fun flip() { mirrored = !mirrored; moved() }

    // The slider is even to the eye: each step multiplies.
    fun zoomTo(at: Float) {
        val to = MIN * Math.pow((MAX / MIN).toDouble(), at.toDouble()).toFloat()
        x *= to / zoom
        y *= to / zoom
        zoom = to
        keep()
        invalidate()
    }

    private fun moved() {
        keep()
        onZoom((Math.log((zoom / MIN).toDouble()) / Math.log((MAX / MIN).toDouble())).toFloat())
        invalidate()
    }

    // Never wholly out of the frame.
    private fun keep() {
        val reach = zoom / 2 + .35f
        x = x.coerceIn(-reach, reach)
        y = y.coerceIn(-reach, reach)
        if (kotlin.math.abs(x) < .012f) x = 0f
        if (kotlin.math.abs(y) < .012f) y = 0f
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        parent.requestDisallowInterceptTouchEvent(true)
        pinch.onTouchEvent(e)
        if (e.pointerCount == 2 && e.actionMasked == MotionEvent.ACTION_MOVE) {
            val now = Math.toDegrees(atan2((e.getY(1) - e.getY(0)).toDouble(), (e.getX(1) - e.getX(0)).toDouble())).toFloat()
            if (!lastTurn.isNaN()) angle += ((now - lastTurn + 540f) % 360f) - 180f
            lastTurn = now
            invalidate()
        } else if (e.pointerCount < 2 && !lastTurn.isNaN()) {
            lastTurn = Float.NaN
            // near a right angle it stands straight
            val near = Math.round(angle / 90f) * 90f
            if (kotlin.math.abs(angle - near) < 6f) { angle = near; invalidate() }
        }
        if (!pinch.isInProgress) drag.onTouchEvent(e)
        return true
    }

    private fun lay(canvas: Canvas, side: Float, left: Float, top: Float, alpha: Int) {
        val s = side * zoom / max(picture.width, picture.height)
        spot.setTranslate(-picture.width / 2f, -picture.height / 2f)
        spot.postScale(if (mirrored) -s else s, s)
        spot.postRotate(angle)
        spot.postTranslate(left + side / 2 + x * side, top + side / 2 + y * side)
        paint.alpha = alpha
        canvas.drawBitmap(picture, spot, paint)
        paint.alpha = 255
    }

    private fun under(canvas: Canvas, side: Float, left: Float, top: Float) {
        val blur = back.blur
        if (blur != null) canvas.drawBitmap(blur, null, android.graphics.RectF(left, top, left + side, top + side), paint)
        else if (back.colour != 0) {
            paint.color = back.colour
            canvas.drawRect(left, top, left + side, top + side, paint)
        }
    }

    override fun onDraw(canvas: Canvas) {
        val side = frame
        val at = inset
        val outline = (shape(side) ?: Path().apply { addRoundRect(0f, 0f, side, side, side * .22f, side * .22f, Path.Direction.CW) })
            .let { Path(it).apply { offset(at, at) } }
        lay(canvas, side, at, at, 70)
        canvas.withClip(outline) {
            if (back.colour == 0 && back.blur == null) { translate(at, at); checks(this, side, paint); translate(-at, -at) }
            under(this, side, at, at)
            lay(this, side, at, at, 255)
        }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = width * .006f
        paint.color = context.getColor(R.color.textPrimary)
        canvas.drawPath(outline, paint)
        paint.style = Paint.Style.FILL
    }

    fun result(side: Int): Bitmap = createBitmap(side, side).also {
        val canvas = Canvas(it)
        under(canvas, side.toFloat(), 0f, 0f)
        lay(canvas, side.toFloat(), 0f, 0f, 255)
    }

    private companion object {
        const val FRAME = .68f
        const val MIN = .2f
        const val MAX = 6f
    }
}

// The picture of a drawable (an app's icon) for the editor.
internal fun android.graphics.drawable.Drawable.forAdjust(): Bitmap {
    val side = GalleryIconCodec.ICON_SIZE * 2
    return toBitmap(side, side)
}
