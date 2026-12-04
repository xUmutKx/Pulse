package com.umutk.pulse.features

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import com.umutk.pulse.tr
import java.util.Calendar

/**
 * The small games and counters of the Toolkit (wheel of names, Magic 8 ball, rock paper scissors, glasses of water, a counter):
 * their state lives here, in the same preferences as the other Toolkit tools, so the Toolkit page and the Quick Settings tiles show the same thing.
 */
object FunTools {
    private fun p(c: Context) = c.getSharedPreferences("p", Context.MODE_PRIVATE)

    /**
     * Asks the quick panel to call the tiles in [names] again, so a change made in the Toolkit page (or by the tile itself, after its panel was folded)
     * is on the tile the next time it is seen: its picture and its line, not the old ones.
     */
    fun poke(c: Context, vararg names: String) {
        if (android.os.Build.VERSION.SDK_INT < 24) return
        names.forEach { n -> runCatching { android.service.quicksettings.TileService.requestListeningState(c, android.content.ComponentName(c.packageName, "com.umutk.pulse.$n")) } }
    }

    /** Opens the quick settings panel again (the system folds it up when a tile's long press starts an activity). */
    fun reopenQuickPanel(c: Context) {
        val done = runCatching {
            @android.annotation.SuppressLint("WrongConstant") val sb = c.getSystemService("statusbar")
            sb!!.javaClass.getMethod("expandSettingsPanel").invoke(sb); true
        }.getOrDefault(false)
        if (!done) android.util.Log.w("FunTools", "the quick panel could not be opened again")
    }

    // ---- wheel of names --------------------------------------------------------------------------------
    /** Every name typed in (the wheel is filled again from these). */
    fun wheelAll(c: Context): List<String> = p(c).getString("wheel_all", "").orEmpty().split('\n').filter { it.isNotBlank() }
    /** The names still on the wheel (the picked ones leave it when "remove the picked name" is on). */
    fun wheelNames(c: Context): List<String> = p(c).getString("wheel_names", null)?.split('\n')?.filter { it.isNotBlank() } ?: wheelAll(c)
    fun setWheel(c: Context, all: List<String>, left: List<String> = all) {
        p(c).edit().putString("wheel_all", all.joinToString("\n")).putString("wheel_names", left.joinToString("\n")).apply()
        poke(c, "WheelTile")
    }
    fun wheelElim(c: Context) = p(c).getBoolean("wheel_elim", false)
    fun setWheelElim(c: Context, on: Boolean) = p(c).edit().putBoolean("wheel_elim", on).apply()
    fun wheelLast(c: Context): String? = p(c).getString("wheel_last", null)
    /** Splits what was typed or pasted into names (one per line, or separated by commas). */
    fun splitNames(s: String): List<String> = s.split('\n', ',', ';').map { it.trim() }.filter { it.isNotEmpty() }
    /** Chooses the index that wins (the caller turns the wheel to it), then [commitWheel] saves it. */
    fun wheelPickIndex(c: Context): Int = wheelNames(c).let { if (it.isEmpty()) -1 else it.indices.random() }
    /** The name at [index] won: remembered, and taken off the wheel when names are removed (a wheel with one name left fills up again). */
    fun commitWheel(c: Context, index: Int): String? {
        val names = wheelNames(c)
        val w = names.getOrNull(index) ?: return null
        val left = if (wheelElim(c)) names.toMutableList().apply { removeAt(index) }.ifEmpty { wheelAll(c) } else names
        p(c).edit().putString("wheel_last", w).putString("wheel_names", left.joinToString("\n")).apply()
        poke(c, "WheelTile")
        return w
    }
    fun refillWheel(c: Context) { p(c).edit().putString("wheel_names", wheelAll(c).joinToString("\n")).apply(); poke(c, "WheelTile") }

    // ---- Magic 8 ball ----------------------------------------------------------------------------------
    val ANSWERS = listOf(
        "It is certain" to "Kesinlikle", "Without a doubt" to "Hiç şüphesiz", "Yes, definitely" to "Evet, kesin", "You may rely on it" to "Güvenebilirsin",
        "As I see it, yes" to "Bence evet", "Most likely" to "Büyük ihtimalle", "Outlook good" to "Gidişat iyi", "Yes" to "Evet",
        "Signs point to yes" to "İşaretler evet diyor", "Reply hazy, try again" to "Belirsiz, tekrar sor", "Ask again later" to "Sonra tekrar sor",
        "Better not tell you now" to "Şimdi söylemesem iyi", "Cannot predict now" to "Şu an bilemem", "Concentrate and ask again" to "Odaklan ve yine sor",
        "Don't count on it" to "Pek sanmam", "My reply is no" to "Cevabım hayır", "My sources say no" to "Kaynaklarım hayır diyor",
        "Outlook not so good" to "Gidişat pek iyi değil", "Very doubtful" to "Çok şüpheli", "No" to "Hayır",
    )
    /** 0 yes, 1 maybe, 2 no: the colour of the answer. */
    fun ballMood(i: Int) = when { i < 9 -> 0; i < 14 -> 1; else -> 2 }
    fun ballLast(c: Context): Int = p(c).getInt("ball8_last", -1)
    fun shakeBall(c: Context): Int = ANSWERS.indices.random().also { p(c).edit().putInt("ball8_last", it).apply(); poke(c, "EightBallTile") }
    fun ballText(i: Int): String? = ANSWERS.getOrNull(i)?.let { tr(it.first, it.second) }

    // ---- rock paper scissors -----------------------------------------------------------------------------
    val RPS_KEYS = listOf("rock", "paper", "scissors")
    fun rpsName(i: Int) = when (i) { 0 -> tr("Rock", "Taş"); 1 -> tr("Paper", "Kâğıt"); else -> tr("Scissors", "Makas") }
    fun rpsLast(c: Context): Int = p(c).getInt("rps_last", -1)
    fun throwRps(c: Context): Int = (0..2).random().also { p(c).edit().putInt("rps_last", it).apply(); poke(c, "RpsTile") }
    /** 1 the player wins, 0 a draw, -1 the phone wins. */
    fun rpsResult(you: Int, phone: Int) = when ((you - phone + 3) % 3) { 0 -> 0; 1 -> 1; else -> -1 }
    fun rpsScore(c: Context): Pair<Int, Int> = p(c).getInt("rps_you", 0) to p(c).getInt("rps_phone", 0)
    fun addRpsScore(c: Context, r: Int) { if (r != 0) p(c).edit().apply { if (r > 0) putInt("rps_you", rpsScore(c).first + 1) else putInt("rps_phone", rpsScore(c).second + 1) }.apply() }
    fun resetRpsScore(c: Context) = p(c).edit().putInt("rps_you", 0).putInt("rps_phone", 0).apply()

    // ---- glasses of water (today's, starts again at midnight) ---------------------------------------------
    private fun today(): Int = Calendar.getInstance().let { it.get(Calendar.YEAR) * 1000 + it.get(Calendar.DAY_OF_YEAR) }
    fun water(c: Context): Int = if (p(c).getInt("water_day", 0) == today()) p(c).getInt("water_n", 0) else 0
    fun setWater(c: Context, n: Int) { p(c).edit().putInt("water_day", today()).putInt("water_n", n.coerceIn(0, 99)).apply(); poke(c, "WaterTile") }
    fun waterGoal(c: Context): Int = p(c).getInt("water_goal", 8)
    fun setWaterGoal(c: Context, n: Int) { p(c).edit().putInt("water_goal", n.coerceIn(1, 30)).apply(); poke(c, "WaterTile") }
    /** Millilitres in one glass. */
    fun glassMl(c: Context): Int = p(c).getInt("water_ml", 250)
    fun setGlassMl(c: Context, n: Int) = p(c).edit().putInt("water_ml", n.coerceIn(100, 1000)).apply()

    // ---- counter -------------------------------------------------------------------------------------
    fun count(c: Context): Int = p(c).getInt("tally_n", 0)
    fun setCount(c: Context, n: Int) { p(c).edit().putInt("tally_n", n.coerceAtLeast(0)).apply(); poke(c, "CounterTile") }

    // ---- pictures of the tiles --------------------------------------------------------------------------
    /** A glass filled to [frac] (0..1), white, for the water tile. */
    fun glassBitmap(frac: Float, size: Int = 128): Bitmap {
        val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val cv = Canvas(b)
        val s = size / 24f
        cv.scale(s, s)
        val outline = androidx.core.graphics.PathParser.createPathFromPathData("M5 3h14l-1.6 17.2A2 2 0 0 1 15.4 22H8.6a2 2 0 0 1-2-1.8Z M6.7 4.5l1.4 15.4a.6.6 0 0 0 .6.6h6.6a.6.6 0 0 0 .6-.6L17.3 4.5Z")
        val inside = androidx.core.graphics.PathParser.createPathFromPathData("M6.7 4.5l1.4 15.4a.6.6 0 0 0 .6.6h6.6a.6.6 0 0 0 .6-.6L17.3 4.5Z")
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
        cv.drawPath(outline, paint)
        val f = frac.coerceIn(0f, 1f)
        if (f > 0f) {
            cv.save(); cv.clipPath(inside)
            val top = 20.5f - (20.5f - 4.5f) * f
            cv.drawRect(0f, top, 24f, 24f, paint)
            cv.restore()
        }
        return b
    }

    /** [text] drawn big and white, for a tile that shows a number. */
    fun numberBitmap(text: String, size: Int = 128): Bitmap {
        val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val cv = Canvas(b)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE; textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            textSize = size * when (text.length) { 1 -> .82f; 2 -> .7f; 3 -> .5f; else -> .38f }
        }
        val fm = paint.fontMetrics
        cv.drawText(text, size / 2f, size / 2f - (fm.ascent + fm.descent) / 2f, paint)
        return b
    }
}

/**
 * The flashlight's ways of shining: the plain torch, SOS in Morse, a strobe, or the screen itself lit in a chosen colour.
 * The blinking runs on its own thread, so it goes on after the panel or the Toolkit is closed, until it is switched off.
 */
object TorchModes {
    val MODES = listOf("torch", "sos", "strobe", "screen")
    fun label(m: String) = when (m) { "sos" -> "SOS"; "strobe" -> tr("Strobe", "Çakar"); "screen" -> tr("Screen", "Ekran"); else -> tr("Torch", "Fener") }
    private fun p(c: Context) = c.getSharedPreferences("p", Context.MODE_PRIVATE)
    fun mode(c: Context): String = p(c).getString("torch_mode", "torch") ?: "torch"
    fun setMode(c: Context, m: String) { p(c).edit().putString("torch_mode", m).apply(); if (blinking != null && m != blinking) stop(c) }
    /** The colour of the screen light (ARGB). */
    fun color(c: Context): Int = p(c).getInt("screenlight_color", android.graphics.Color.WHITE)
    fun setColor(c: Context, v: Int) = p(c).edit().putInt("screenlight_color", v).apply()
    val COLORS = listOf(0xFFFFFFFF, 0xFFFFE9C4, 0xFFFF3B30, 0xFFFF9500, 0xFFFFCC00, 0xFF34C759, 0xFF00C7BE, 0xFF0A84FF, 0xFF5E5CE6, 0xFFFF2D92).map { it.toInt() }

    /** The blink running now ("sos" / "strobe"), null when none. */
    @Volatile var blinking: String? = null
        private set
    private var thread: android.os.HandlerThread? = null
    private var handler: android.os.Handler? = null
    private val listeners = java.util.concurrent.CopyOnWriteArrayList<() -> Unit>()
    fun listen(l: () -> Unit) { listeners += l }
    fun unlisten(l: () -> Unit) { listeners -= l }

    private fun camId(c: Context): String? {
        val cm = c.getSystemService(android.hardware.camera2.CameraManager::class.java) ?: return null
        return runCatching { cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } }.getOrNull()
    }
    private fun torch(c: Context, on: Boolean) {
        val id = camId(c) ?: return
        runCatching { c.getSystemService(android.hardware.camera2.CameraManager::class.java).setTorchMode(id, on) }
    }

    /** SOS: · · · — — — · · · then a pause; the strobe: short flashes. Each pair is (on, milliseconds). */
    private fun pattern(kind: String): List<Pair<Boolean, Long>> = if (kind == "sos") {
        val dot = 200L; val dash = 600L
        fun letter(len: Long) = (0 until 3).flatMap { listOf(true to len, false to dot) }
        letter(dot).dropLast(1) + (false to dash) + letter(dash).dropLast(1) + (false to dash) + letter(dot).dropLast(1) + (false to 1400L)
    } else listOf(true to 70L, false to 90L)

    fun start(c0: Context, kind: String) {
        val c = c0.applicationContext
        stop(c)
        val t = android.os.HandlerThread("torch-blink").apply { start() }
        val h = android.os.Handler(t.looper)
        thread = t; handler = h; blinking = kind
        val steps = pattern(kind)
        var i = 0
        h.post(object : Runnable {
            override fun run() {
                if (blinking != kind) return
                val (on, ms) = steps[i % steps.size]; i++
                torch(c, on)
                h.postDelayed(this, ms)
            }
        })
        listeners.forEach { runCatching { it() } }
    }

    fun stop(c: Context) {
        val was = blinking
        blinking = null
        handler?.removeCallbacksAndMessages(null)
        thread?.quitSafely(); thread = null; handler = null
        if (was != null) torch(c.applicationContext, false)
        listeners.forEach { runCatching { it() } }
    }

    /** The screen light: the whole screen in the chosen colour at full brightness. */
    fun openScreen(c: Context) {
        c.startActivity(android.content.Intent(c, ScreenLightActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** The screen as a light: one colour over the whole screen, brightness at full, the screen kept on; a tap closes it. */
class ScreenLightActivity : android.app.Activity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        val colour = TorchModes.color(this)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        window.attributes = window.attributes.apply { screenBrightness = 1f }
        window.decorView.setBackgroundColor(colour)
        val v = android.view.View(this).apply { setBackgroundColor(colour); setOnClickListener { finish() } }
        setContentView(v)
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { it.hide(android.view.WindowInsets.Type.systemBars()); it.systemBarsBehavior = android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE }
        } else @Suppress("DEPRECATION") { window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_FULLSCREEN or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY }
    }
}
