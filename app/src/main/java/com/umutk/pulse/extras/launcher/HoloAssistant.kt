package com.umutk.pulse.extras.launcher

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.Voice
import com.umutk.pulse.tr
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A helper of Pulse's own on the Linux desktops: a 3D holographic head over a round platform, on Kali its dragon behind it. A tap and it listens, "open <app>" (or "<app> aç")
 * opens the app, and it answers aloud.
 */
internal object Holo {
    fun on(look: String) = look in LINUX_LOOKS && LauncherPrefs.lxOn("holo.on", false)

    /** The app asked for in [said], by its name: the whole name first, then a name that starts or holds the words. */
    fun <T> pick(said: String, apps: List<T>, label: (T) -> String): T? {
        val tr = Locale("tr")
        val words = said.lowercase(tr).trim().removePrefix("open ").removePrefix("launch ").removeSuffix(" aç").removeSuffix("'yi").removeSuffix("'ı").trim()
        if (words.isEmpty()) return null
        fun name(a: T) = label(a).lowercase(tr)
        return apps.firstOrNull { name(it) == words } ?: apps.firstOrNull { name(it).startsWith(words) } ?: apps.firstOrNull { words in name(it) }
    }
    fun find(said: String, apps: List<LaunchApp>): LaunchApp? = pick(said, apps) { it.label }
}

@Composable
internal fun HoloAssistant(state: LauncherState, look: String, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val glow = Color(0xFF38C8FF)
    // 0 idle, 1 listening, 2 thinking, 3 speaking
    var mood by remember { mutableIntStateOf(0) }
    var line by remember { mutableStateOf("") }
    var ready by remember { mutableStateOf(false) }
    val voice = remember { Voice.make(ctx) { ready = it == android.speech.tts.TextToSpeech.SUCCESS } }
    DisposableEffect(Unit) { onDispose { runCatching { voice.shutdown() } } }
    fun say(text: String) {
        line = text; mood = 3
        if (ready) runCatching { Voice.prepare(ctx, voice, Voice.localeOf(text)); voice.speak(text, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "holo") }
    }
    val hear = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val said = if (r.resultCode == Activity.RESULT_OK) r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() else null
        if (said == null) { mood = 0; line = "" } else {
            mood = 2
            val app = Holo.find(said, state.apps)
            if (app == null) say(tr("I could not find that app", "O uygulamayı bulamadım"))
            else { say(tr("Opening ${app.label}", "${app.label} açılıyor")); if (app.pkg.startsWith("pulse:")) openDesktopItem(ctx, app.pkg, look) else state.open(app) }
        }
    }
    LaunchedEffect(mood, line) { if (mood == 3) { kotlinx.coroutines.delay(1200L + line.length * 70L); mood = 0; line = "" } }
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedVisible(Unit) { val from = withFrameNanos { it }; while (true) { withFrameNanos { t = (it - from) / 1e9f }; kotlinx.coroutines.delay(30) } }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (line.isNotEmpty()) Text(line, color = Color.White, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xCC0C1624)).padding(horizontal = 14.dp, vertical = 8.dp))
        Box(contentAlignment = Alignment.Center) {
        // on Kali, its dragon (from the theme's boot splash) behind the head
        if (look == "kali") remember { KaliArt.bitmap(ctx, "plymouth/kali-logo.png") }?.let { d ->
            androidx.compose.foundation.Image(d, null, Modifier.width(240.dp).offset(y = (-24).dp).graphicsLayer { alpha = .30f + .08f * sin(t * 1.3f) }, colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(glow), contentScale = androidx.compose.ui.layout.ContentScale.FillWidth)
        }
        Canvas(Modifier.size(200.dp, 250.dp).clickable(remember { MutableInteractionSource() }, null) {
            mood = 1
            line = tr("Hello, how can I help?", "Merhaba, nasıl yardım edeyim?")
            val ask = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_PROMPT, line)
            runCatching { hear.launch(ask) }.onFailure { say(tr("No speech service on this phone", "Bu telefonda konuşma tanıma yok")) }
        }) {
            val c = Offset(size.width / 2, size.height * .34f); val r = size.width * .26f
            val pace = when (mood) { 1 -> 4f; 2 -> 7f; 3 -> 5f; else -> 1.4f }
            drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = .22f), Color.Transparent), c, r * 2f), r * 2f, c)
            with(HoloHead) { holoHead(c, r, t, mood, glow) }
            // a ring turning round the neck with two lights on it
            drawOval(glow.copy(alpha = .45f), Offset(c.x - r * 1.35f, c.y + r * .82f), Size(r * 2.7f, r * .55f), style = Stroke(1.2.dp.toPx()))
            for (i in 0..1) { val a = t * pace * .5f + i * PI.toFloat(); drawCircle(Color.White, 2.5.dp.toPx(), Offset(c.x + cos(a) * r * 1.35f, c.y + r * 1.095f + sin(a) * r * .275f)) }
            // its voice: bars under the chest while it speaks or listens
            if (mood == 1 || mood == 3) for (i in -6..6) {
                val tall = r * (.12f + .34f * kotlin.math.abs(sin(t * 9f + i * .9f)) * (1f - kotlin.math.abs(i) / 8f))
                drawLine(glow, Offset(c.x + i * 5.dp.toPx(), c.y + r * 1.75f - tall / 2), Offset(c.x + i * 5.dp.toPx(), c.y + r * 1.75f + tall / 2), 2.5.dp.toPx())
            }
            // the platform
            val foot = size.height * .88f
            for (i in 0..2) {
                val wide = size.width * (.34f + i * .13f)
                drawOval(glow.copy(alpha = .8f - i * .25f), Offset(c.x - wide, foot - wide * .16f), Size(wide * 2, wide * .32f), style = Stroke((2 - i * .5f).dp.toPx()))
            }
            val sweep = (t * 60f) % 360f
            drawArc(Color.White, sweep, 50f, false, Offset(c.x - size.width * .47f, foot - size.width * .47f * .16f), Size(size.width * .94f, size.width * .94f * .16f), style = Stroke(1.5.dp.toPx()))
        }
        }
    }
}
