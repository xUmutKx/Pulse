package com.umutk.pulse.extras.ai

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.umutk.pulse.QuietChannel
import com.umutk.pulse.R
import com.umutk.pulse.extras.island.IslandItem
import com.umutk.pulse.extras.island.IslandService
import com.umutk.pulse.tr

/*
 * Pulse AI's mascot outside the app. Two parts, both of them showing the one original orange mascot:
 *  - the pill: Pulse's own Island (extras/island) shows "Pulse AI - Working..." while the model answers and "Done" for a moment after (size, place and
 *    gestures are the Island's own settings, their defaults);
 *  - the floating mascot: a small mascot over every app that dances while the model works; drag it, it settles at the nearest edge; a tap opens Pulse AI.
 * The idea (the mascot on top of every app, the pill) is from Claude Chat (xUmutKx/ClaudeChat); the code here is Pulse's own.
 */
object AiLive {
    @Volatile var working = false; private set
    /** The last answer (the speech bubble of the floating mascot shows it when the model is done). */
    @Volatile var lastAnswer = ""
    /** A screenshot taken by the floating bubble, waiting for the chat to attach it (its name and JPEG bytes). */
    var pendingShot by androidx.compose.runtime.mutableStateOf<Pair<String, ByteArray>?>(null)

    fun openChat(c: Context) { com.umutk.pulse.launchExtra(c, "com.umutk.pulse.ExtraToolActivity", "ai") }

    /** The model starts or stops answering: the floating mascot and the bubble dance, the Island shows it. */
    fun set(c: Context, w: Boolean) {
        val app = c.applicationContext
        working = w
        lastPost = 0L
        AiBuddyService.live?.setWorking(w, lastAnswer)
        island(app, w, if (w) tr("Working…", "Çalışıyor…") else lastAnswer.let(::oneLine).take(90).ifEmpty { tr("Done", "Bitti") })
    }

    private var lastPost = 0L

    /** The answer as it is written: the Island shows its newest words (or "Thinking…"), a few times a second at most. */
    internal fun progress(c: Context, sp: AiSplit) {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastPost < 400L) return
        lastPost = now
        val app = c.applicationContext
        val line = if (sp.thinkingNow || sp.answer.isBlank()) tr("Thinking…", "Düşünüyor…")
            else oneLine(sp.answer).let { if (it.length > 64) "…" + it.takeLast(64).trimStart() else it }
        island(app, true, if (AiFloat.islandText(app)) line else tr("Working…", "Çalışıyor…"))
    }

    /** Markdown marks and line breaks out, for one short line. */
    private fun oneLine(s: String) = s.replace(Regex("""[`*#>|_~]+"""), "").replace(Regex("""\s+"""), " ").trim()

    private fun island(app: Context, w: Boolean, sub: String) {
        // the bar: Pulse's Island unless another bar style (Claude Chat's pill, line, curtain) is chosen
        if (AiBuddyService.barStyle(app) != "island") return
        val island = IslandService.live ?: return
        val orange = 0xFFD97757.toInt()
        island.post(IslandItem("ai", "ai", "Pulse AI", sub, icon = mascot ?: mascotBitmap(app).also { mascot = it }, color = orange, prio = 3,
            ttl = if (w) 0L else 4000L, playing = w, glow = w && AiFloat.islandRing(app), onTap = { if (AiFloat.on(app)) AiFloat.openPanel(app) else openChat(app) }))
    }

    private var mascot: Bitmap? = null

    fun mascotBitmap(c: Context, closed: Boolean = false): Bitmap {
        val d = ContextCompat.getDrawable(c, if (closed) R.drawable.cc_mascot_sleep18 else R.drawable.cc_mascot18)!!.mutate()
        val b = Bitmap.createBitmap(120, 108, Bitmap.Config.ARGB_8888); d.setBounds(0, 0, 120, 108); d.draw(Canvas(b)); return b
    }
}

/** Hosts the Claude Chat overlay (cc/Overlay.kt: the pill, line and curtain, and the walking buddy in it) for Pulse AI. */
class AiBuddyService : Service() {
    companion object {
        @Volatile var live: AiBuddyService? = null
        private fun sp(c: Context) = c.applicationContext.getSharedPreferences("ai_overlay", Context.MODE_PRIVATE)
        fun enabled(c: Context) = sp(c).getBoolean("buddy", false)
        /** island (Pulse's own), pill, line, curtain (Claude Chat's), off. */
        fun barStyle(c: Context) = sp(c).getString("bar", "island") ?: "island"
        fun setBarStyle(c: Context, v: String) { sp(c).edit().putString("bar", v).apply(); live?.refresh() }
        /** The service runs when the floating mascot or the floating bubble is on, or a Claude Chat bar style is chosen. */
        fun update(c: Context) {
            if (enabled(c) || AiFloat.on(c) || barStyle(c) in setOf("pill", "line", "curtain")) { val i = Intent(c, AiBuddyService::class.java); if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i) }
            else c.stopService(Intent(c, AiBuddyService::class.java))
        }
        fun setEnabled(c: Context, on: Boolean) { sp(c).edit().putBoolean("buddy", on).apply(); if (live != null) live?.refresh(); update(c) }
    }

    private val main = Handler(Looper.getMainLooper())
    private var overlay: com.umutk.pulse.extras.ai.cc.Overlay? = null
    private var bubble: AiFloatBubble? = null
    private val ch = "ai_buddy"
    private var lastSt = com.umutk.pulse.extras.ai.cc.Status.Idle
    private var lastDet = ""
    private var lastText = ""
    private val settle = Runnable { show(com.umutk.pulse.extras.ai.cc.Status.Idle, "", "") }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        live = this
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(QuietChannel(ch, tr("Pulse AI mascot", "Pulse AI maskotu"), NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 1, Intent(this, AiBuddyService::class.java).setAction("stop"), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n: Notification = NotificationCompat.Builder(this, ch).setSmallIcon(android.R.drawable.stat_notify_chat).setOngoing(true).setSilent(true)
            .setContentTitle(tr("Pulse AI mascot", "Pulse AI maskotu")).addAction(0, tr("Stop", "Durdur"), stop).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(7461, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(7461, n)
        if (!com.umutk.pulse.Compat.canOverlay(this)) { applicationContext.getSharedPreferences("ai_overlay", Context.MODE_PRIVATE).edit().putBoolean("buddy", false).putBoolean("bubble", false).apply(); stopSelf(); return }
        com.umutk.pulse.extras.ai.cc.Prefs.init(this)
        overlay = com.umutk.pulse.extras.ai.cc.Overlay(this)
        bubble = AiFloatBubble(this)
        refresh()
        if (AiLive.working) setWorking(true, "")
    }

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        if (i?.action == "stop") {
            applicationContext.getSharedPreferences("ai_overlay", Context.MODE_PRIVATE).edit().putBoolean("buddy", false).putBoolean("bubble", false).putString("bar", "island").apply()
            stopSelf()
        }
        return START_STICKY
    }

    /** The overlay's style from the choices: the bar style of Claude Chat (or none when Pulse's Island is the bar), and the floating mascot on or off. */
    private fun style(): String = barStyle(this).let { if (it in setOf("pill", "line", "curtain")) it else "off" }

    private fun show(st: com.umutk.pulse.extras.ai.cc.Status, det: String, last: String) {
        lastSt = st; lastDet = det; lastText = last
        com.umutk.pulse.extras.ai.cc.Prefs.buddyOn.value = enabled(this)
        syncLook()
        overlay?.render(style(), st, det, last)
    }

    /** The chosen look (hat, colour, clothes, scene, move) reaches the parts of the overlay that read their own settings. */
    private fun syncLook() {
        val l = MascotStyle.load(this); val P = com.umutk.pulse.extras.ai.cc.Prefs
        P.mascotSkin.value = l.skin; P.mascotPose.value = if (l.move == "none") "idle" else l.move; P.sceneInPill.value = if (l.scene == "none") "0" else "1"
    }

    /** Settings (the look, the style) changed: the overlay is drawn again. */
    fun refresh() {
        main.post {
            com.umutk.pulse.extras.ai.cc.Prefs.init(this); com.umutk.pulse.extras.ai.cc.Prefs.buddyOn.value = enabled(this); overlay?.hide(); show(lastSt, lastDet, lastText)
            // the floating bubble has its own switch
            bubble?.let { b -> if (AiFloat.on(this)) { b.show(); b.setWorking(AiLive.working) } else b.hide() }
        }
    }

    /** The model starts answering (the mascot works and says so) or is done (happy, the answer in a speech bubble), then settles back to idle. */
    fun setWorking(w: Boolean, last: String) {
        main.post {
            main.removeCallbacks(settle)
            if (w) show(com.umutk.pulse.extras.ai.cc.Status.Working, tr("Working…", "Çalışıyor…"), "")
            else { show(com.umutk.pulse.extras.ai.cc.Status.Done, "", last); main.postDelayed(settle, 6000) }
            bubble?.setWorking(w)
            if (!w) bubble?.speak(last.replace(Regex("""[`*#>|_~]+"""), "").replace(Regex("""\s+"""), " ").trim().take(160))
        }
    }

    override fun onDestroy() {
        main.removeCallbacksAndMessages(null)
        overlay?.hide(); overlay = null; bubble?.hide(); bubble = null; live = null
        super.onDestroy()
    }
}
