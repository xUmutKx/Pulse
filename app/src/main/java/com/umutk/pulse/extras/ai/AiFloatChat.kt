package com.umutk.pulse.extras.ai

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.SweepGradient
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.umutk.pulse.AiLook
import com.umutk.pulse.BubbleCloseButton
import com.umutk.pulse.ExtraToolActivity
import com.umutk.pulse.LookHost
import com.umutk.pulse.R
import com.umutk.pulse.Shell
import com.umutk.pulse.tr
import java.io.File
import kotlin.math.abs

/*
 * Pulse AI's floating chat bubble (the idea of Claude Chat's floating bubble, xUmutKx/ClaudeChat; the code is Pulse's own):
 *  - a round mascot head over every app; it dances and a coloured ring turns around it while the model answers;
 *  - when the answer is done, its first words show in a small speech bubble beside it for a few seconds;
 *  - a tap opens the chat as a panel over the lower part of the screen, the app under it still in sight;
 *  - held down, it takes a picture of the screen under it and opens the chat with that picture attached, to ask about it;
 *  - dragged, it moves and settles at the nearest side.
 * It has its own switch in Pulse AI's settings, apart from the walking mascot; off, nothing of it is on screen.
 */

/** The chat as a panel over the lower part of the screen (opened from the floating bubble). A tap above it, or its X, closes it. */
class AiFloatChatActivity : ExtraToolActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (isFinishing) return
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(0))
        window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, (resources.displayMetrics.heightPixels * .66f).toInt())
        window.setGravity(Gravity.BOTTOM)
        setFinishOnTouchOutside(true)
        AiFloat.panelOpen = true
        setContent {
            LookHost(transparent = true, lookId = AiLook.get(this)) { _ ->
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(AiBg)) {
                    Box(Modifier.fillMaxSize().imePadding()) { AiHub(onBack = { finish() }) }
                    BubbleCloseButton(AiInk, Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 8.dp)) { finish() }
                }
            }
        }
    }

    override fun onDestroy() { AiFloat.panelOpen = false; super.onDestroy() }
}

/** The floating bubble's switch and its place on the screen. */
object AiFloat {
    private fun sp(c: Context) = c.applicationContext.getSharedPreferences("ai_overlay", Context.MODE_PRIVATE)
    fun on(c: Context) = sp(c).getBoolean("bubble", false)
    fun set(c: Context, v: Boolean) { sp(c).edit().putBoolean("bubble", v).apply(); AiBuddyService.live?.refresh(); AiBuddyService.update(c) }
    /** The Island shows the answer as it is written (else only "Working…"). */
    fun islandText(c: Context) = sp(c).getBoolean("island_text", true)
    fun setIslandText(c: Context, v: Boolean) { sp(c).edit().putBoolean("island_text", v).apply() }
    /** A coloured light turns around the Island while the model answers. */
    fun islandRing(c: Context) = sp(c).getBoolean("island_ring", true)
    fun setIslandRing(c: Context, v: Boolean) { sp(c).edit().putBoolean("island_ring", v).apply() }
    internal fun pos(c: Context): Pair<Int, Int>? = sp(c).let { if (it.contains("bx")) it.getInt("bx", 0) to it.getInt("by", 0) else null }
    internal fun savePos(c: Context, x: Int, y: Int) { sp(c).edit().putInt("bx", x).putInt("by", y).apply() }
    @Volatile var panelOpen = false

    /** Opens the chat panel over the app in front. */
    fun openPanel(c: Context) {
        runCatching { c.startActivity(Intent(c, AiFloatChatActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)) }
            .onFailure { AiLive.openChat(c) }
    }
}

/** A circle with a turning rainbow light while the model works (Claude Chat's ring), a faint still edge when it rests. */
private class RingGlow(c: Context) : View(c) {
    private val d = c.resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val box = RectF()
    private var turn = 0f
    private var on = false
    private val colors = intArrayOf(0xFFD97757.toInt(), 0xFFFFC857.toInt(), 0xFF7EE787.toInt(), 0xFF58A6FF.toInt(), 0xFFBC8CFF.toInt(), 0xFFD97757.toInt())
    private val anim = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 1400; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
        addUpdateListener { turn = it.animatedValue as Float; invalidate() }
    }

    fun set(working: Boolean) { on = working; if (working) { if (!anim.isStarted) anim.start() } else { anim.cancel(); invalidate() } }

    override fun onDetachedFromWindow() { anim.cancel(); super.onDetachedFromWindow() }

    override fun onDraw(cv: Canvas) {
        val sw = 3f * d
        box.set(sw / 2f, sw / 2f, width - sw / 2f, height - sw / 2f)
        if (on) {
            val g = SweepGradient(width / 2f, height / 2f, colors, null)
            g.setLocalMatrix(Matrix().apply { postRotate(turn, width / 2f, height / 2f) })
            p.shader = g; p.strokeWidth = sw; p.alpha = 255
        } else { p.shader = null; p.color = 0x33FFFFFF; p.strokeWidth = 1.2f * d }
        cv.drawOval(box, p)
    }
}

/** The bubble itself, put on screen by [AiBuddyService] while its switch is on. All its calls come on the main thread. */
internal class AiFloatBubble(private val ctx: Context) {
    private val wm = ctx.getSystemService(WindowManager::class.java)
    private val d = ctx.resources.displayMetrics.density
    private fun dp(v: Int) = (v * d).toInt()
    private val main = Handler(Looper.getMainLooper())
    private val size get() = dp(56)
    private var head: FrameLayout? = null
    private var ring: RingGlow? = null
    private var face: ImageView? = null
    private var say: TextView? = null
    private var dance: ValueAnimator? = null
    private var working = false
    private val lp = WindowManager.LayoutParams(dp(56), dp(56), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT).apply {
        gravity = Gravity.TOP or Gravity.START; title = "Pulse AI bubble"
    }
    private val hideSay = Runnable { removeSay() }

    private fun screenW() = ctx.resources.displayMetrics.widthPixels
    private fun screenH() = ctx.resources.displayMetrics.heightPixels

    val shown get() = head != null

    @SuppressLint("ClickableViewAccessibility")
    fun show() {
        if (head != null) return
        val frame = FrameLayout(ctx).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.BLACK) }
            elevation = dp(6).toFloat()
            contentDescription = "Pulse AI"
        }
        val r = RingGlow(ctx); frame.addView(r, FrameLayout.LayoutParams(-1, -1))
        val f = ImageView(ctx).apply { setImageResource(R.drawable.cc_mascot18) }
        frame.addView(f, FrameLayout.LayoutParams(dp(34), dp(30), Gravity.CENTER))
        ring = r; face = f
        val (x0, y0) = AiFloat.pos(ctx) ?: ((screenW() - size - dp(6)) to screenH() / 3)
        lp.x = x0.coerceIn(0, (screenW() - size).coerceAtLeast(0)); lp.y = y0.coerceIn(0, (screenH() - size).coerceAtLeast(0))
        var downX = 0f; var downY = 0f; var sx = 0; var sy = 0; var moved = false; var held = false
        val slop = ViewConfiguration.get(ctx).scaledTouchSlop
        val hold = Runnable { held = true; frame.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); shot() }
        frame.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downX = e.rawX; downY = e.rawY; sx = lp.x; sy = lp.y; moved = false; held = false; main.postDelayed(hold, ViewConfiguration.getLongPressTimeout().toLong()); true }
                MotionEvent.ACTION_MOVE -> {
                    if (!held && (abs(e.rawX - downX) > slop || abs(e.rawY - downY) > slop)) { moved = true; main.removeCallbacks(hold); removeSay() }
                    if (moved) { lp.x = (sx + (e.rawX - downX)).toInt(); lp.y = (sy + (e.rawY - downY)).toInt(); runCatching { wm.updateViewLayout(v, lp) } }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    main.removeCallbacks(hold)
                    if (moved) {
                        // it settles at the nearest side, inside the screen
                        lp.x = if (lp.x + size / 2 < screenW() / 2) dp(4) else screenW() - size - dp(4)
                        lp.y = lp.y.coerceIn(dp(24), screenH() - size - dp(24))
                        runCatching { wm.updateViewLayout(v, lp) }
                        AiFloat.savePos(ctx, lp.x, lp.y)
                    } else if (!held && e.actionMasked == MotionEvent.ACTION_UP) { removeSay(); AiFloat.openPanel(ctx) }
                    true
                }
                else -> false
            }
        }
        if (runCatching { wm.addView(frame, lp) }.isFailure) return
        head = frame
        setWorking(working)
    }

    fun hide() {
        main.removeCallbacksAndMessages(null)
        removeSay()
        dance?.cancel(); dance = null
        head?.let { v -> runCatching { wm.removeView(v) } }
        head = null; ring = null; face = null
    }

    /** The model starts or stops answering: the ring turns and the mascot dances, or both rest. */
    fun setWorking(w: Boolean) {
        working = w
        ring?.set(w)
        val f = face ?: return
        if (w) {
            if (dance == null) dance = ValueAnimator.ofFloat(0f, (2 * Math.PI).toFloat()).apply {
                duration = 900; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
                addUpdateListener { val t = it.animatedValue as Float; f.translationY = -abs(kotlin.math.sin(t)) * dp(4); f.rotation = kotlin.math.sin(t) * 10f }
                start()
            }
        } else { dance?.cancel(); dance = null; f.translationY = 0f; f.rotation = 0f }
    }

    /** A short line beside the bubble: the answer's first words when it is done (gone after a few seconds, or with a tap that opens the chat). */
    fun speak(text: String, ms: Long = 6000L) {
        val h = head ?: return
        if (text.isBlank() || AiFloat.panelOpen) return
        removeSay()
        val right = lp.x + size / 2 > screenW() / 2
        val tv = TextView(ctx).apply {
            this.text = text; setTextColor(Color.WHITE); textSize = 13f; maxLines = 3; ellipsize = android.text.TextUtils.TruncateAt.END
            maxWidth = dp(230); setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply { cornerRadius = dp(16).toFloat(); setColor(0xF0202020.toInt()); setStroke(dp(1), 0x33FFFFFF) }
            elevation = dp(4).toFloat()
            setOnClickListener { removeSay(); AiFloat.openPanel(ctx) }
        }
        val slp = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT).apply {
            title = "Pulse AI bubble text"
            // beside the bubble, on the side with room
            gravity = Gravity.TOP or if (right) Gravity.END else Gravity.START
            x = if (right) screenW() - lp.x + dp(6) else lp.x + size + dp(6)
            y = lp.y + dp(4)
        }
        if (runCatching { wm.addView(tv, slp) }.isFailure) return
        say = tv
        tv.alpha = 0f; tv.animate().alpha(1f).setDuration(180).start()
        if (h.isAttachedToWindow) main.postDelayed(hideSay, ms)
    }

    private fun removeSay() { main.removeCallbacks(hideSay); say?.let { v -> runCatching { wm.removeView(v) } }; say = null }

    /** A picture of the screen under the bubble (the bubble hidden for it), then the chat panel opens with it attached. */
    private fun shot() {
        val h = head ?: return
        removeSay()
        h.visibility = View.INVISIBLE
        val app = ctx.applicationContext
        main.postDelayed({
            Thread {
                val file = File(app.cacheDir, "ai_shot.png")
                var ok = false
                if (Shell.root == null) runCatching { Shell.detectRoot() }
                if (Shell.root == true) {
                    file.delete()
                    val out = Shell.runRoot("screencap -p '${file.path}' && chmod 666 '${file.path}' && echo __OK")
                    ok = out.contains("__OK") && file.length() > 0
                }
                main.post {
                    head?.visibility = View.VISIBLE
                    if (ok) attach(app, Uri.fromFile(file))
                    else com.umutk.pulse.extras.screenrec.ScreenShot.take(app) { path ->
                        // without root the phone's own screenshot (kept in the gallery) is used
                        if (path != null) attach(app, Uri.fromFile(File(path)))
                        else android.widget.Toast.makeText(app, tr("Could not take a screenshot", "Ekran görüntüsü alınamadı"), android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }.start()
        }, 220)
    }

    private fun attach(c: Context, u: Uri) {
        Thread {
            val pic = runCatching { pictureFrom(c, u) }.getOrNull()
            main.post {
                if (pic != null) AiLive.pendingShot = tr("Screenshot", "Ekran görüntüsü") to pic.second
                AiFloat.openPanel(c)
            }
        }.start()
    }
}
