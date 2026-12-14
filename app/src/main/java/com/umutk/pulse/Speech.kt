package com.umutk.pulse

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/**
 * Pulse's one choice of speech engine and voice, used everywhere Pulse reads aloud (notes, maps, the search answer and selected text, e-books
 * when the reader has no engine of its own). By default the Samsung engine (com.samsung.SMT, Samsung's own natural voices, which work without
 * the net once downloaded) when the phone has it, else the phone's default engine. Per language the best voice that needs no net is picked,
 * or the voice chosen in Settings > General > Voice.
 */
object Voice {
    const val SAMSUNG = "com.samsung.SMT"
    private fun p(c: Context) = c.getSharedPreferences("speech", Context.MODE_PRIVATE)

    /** "" automatic (Samsung when installed), "system" the phone's default engine, or an engine's package. */
    fun choice(c: Context) = p(c).getString("engine", "") ?: ""
    fun setChoice(c: Context, v: String) = p(c).edit().putString("engine", v).apply()
    fun rate(c: Context) = p(c).getFloat("rate", 1f)
    fun setRate(c: Context, v: Float) = p(c).edit().putFloat("rate", v).apply()
    fun pitch(c: Context) = p(c).getFloat("pitch", 1f)
    fun setPitch(c: Context, v: Float) = p(c).edit().putFloat("pitch", v).apply()
    /** The voice chosen for a language ("tr"), by its name; "" the best one. */
    fun voiceFor(c: Context, lang: String) = p(c).getString("voice_$lang", "") ?: ""
    fun setVoiceFor(c: Context, lang: String, name: String) = p(c).edit().putString("voice_$lang", name).apply()

    /** The engines installed, as (package, name). */
    fun engines(c: Context): List<Pair<String, String>> = runCatching {
        c.packageManager.queryIntentServices(Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE), 0)
            .map { it.serviceInfo.packageName to it.loadLabel(c.packageManager).toString() }.distinctBy { it.first }
    }.getOrDefault(emptyList())

    fun hasSamsung(c: Context) = engines(c).any { it.first == SAMSUNG } || runCatching { c.packageManager.getPackageInfo(SAMSUNG, 0) }.isSuccess

    /** The engine package to use, or null for the phone's default. */
    fun engine(c: Context): String? = when (val ch = choice(c)) {
        "" -> if (hasSamsung(c)) SAMSUNG else null
        "system" -> null
        else -> ch.takeIf { e -> engines(c).any { it.first == e } } ?: if (hasSamsung(c)) SAMSUNG else null
    }

    /** A speech engine: the chosen one, else the phone's default. */
    fun make(c: Context, listener: TextToSpeech.OnInitListener): TextToSpeech {
        val app = c.applicationContext
        val e = engine(app)
        return if (e != null) TextToSpeech(app, listener, e) else TextToSpeech(app, listener)
    }

    /** Sets the language, the voice (chosen, else the best without net) and the speed and pitch. Call after the engine is ready. */
    fun prepare(c: Context, t: TextToSpeech, loc: Locale) {
        runCatching { t.language = loc }
        val vs = runCatching { t.voices }.getOrNull().orEmpty().filter { it.locale.language == loc.language && !it.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) }
        val chosen = voiceFor(c, loc.language).takeIf { it.isNotEmpty() }?.let { n -> vs.firstOrNull { it.name == n } }
        val best = chosen ?: vs.filter { !it.isNetworkConnectionRequired }.sortedWith(compareByDescending<android.speech.tts.Voice> { it.locale.country == loc.country }.thenByDescending { it.quality }).firstOrNull()
        if (best != null) runCatching { t.voice = best }
        runCatching { t.setSpeechRate(rate(c)); t.setPitch(pitch(c)) }
    }

    /** Turkish when the text has Turkish letters (or Pulse is in Turkish and the text says nothing), else the phone's language. */
    fun localeOf(text: String): Locale = when {
        text.any { it in "ğĞşŞıİ" } -> Locale("tr", "TR")
        tr("en", "tr") == "tr" && text.none { it.isLetter() && it.code > 0x24F } -> Locale("tr", "TR")
        else -> Locale.getDefault()
    }

    /** Opens the engine's page that downloads voices (Samsung: its voice list), else the phone's speech settings. */
    fun openVoices(c: Context) {
        val e = engine(c)
        val tries = listOfNotNull(
            e?.let { Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).setPackage(it) },
            Intent("com.android.settings.TTS_SETTINGS"),
        )
        for (i in tries) if (runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
    }
}

/** Settings > General: which engine and voice Pulse reads aloud with. */
@Composable
fun VoiceCard() {
    val ctx = LocalContext.current
    val engines = remember { Voice.engines(ctx) }
    var choice by remember { mutableStateOf(Voice.choice(ctx)) }
    var rate by remember { mutableStateOf(Voice.rate(ctx)) }
    var pitch by remember { mutableStateOf(Voice.pitch(ctx)) }
    val lang = remember { if (tr("en", "tr") == "tr") "tr" else Locale.getDefault().language }
    var voice by remember { mutableStateOf(Voice.voiceFor(ctx, lang)) }
    var voices by remember { mutableStateOf<List<String>>(emptyList()) }
    val test = remember { arrayOfNulls<TextToSpeech>(1) }
    // the voices of the chosen engine for the app's language, read once per engine
    DisposableEffect(choice) {
        var t: TextToSpeech? = null
        t = Voice.make(ctx) { ok ->
            if (ok == TextToSpeech.SUCCESS) {
                val loc = Locale(lang)
                runCatching { t?.language = loc }
                voices = runCatching { t?.voices }.getOrNull().orEmpty()
                    .filter { it.locale.language == lang && !it.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) }
                    .sortedWith(compareBy<android.speech.tts.Voice> { it.isNetworkConnectionRequired }.thenByDescending { it.quality }).map { it.name }
            }
        }
        test[0] = t
        onDispose { runCatching { t?.stop(); t?.shutdown() }; test[0] = null }
    }
    PCard {
        Text(tr("Voice", "Ses (okuma)"), color = Look.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(tr("What Pulse reads aloud with: notes, maps, answers, selected text and books.", "Pulse'un sesli okuduğu motor: notlar, haritalar, cevaplar, seçili metin ve kitaplar."), color = T.sub, fontSize = 12.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PChip(choice == "", tr("Automatic", "Otomatik") + if (Voice.hasSamsung(ctx)) " (Samsung)" else "") { choice = ""; Voice.setChoice(ctx, "") }
            PChip(choice == "system", tr("Phone default", "Telefonun varsayılanı")) { choice = "system"; Voice.setChoice(ctx, "system") }
            engines.forEach { (pkg, name) -> PChip(choice == pkg, name) { choice = pkg; Voice.setChoice(ctx, pkg) } }
        }
        if (voices.isNotEmpty()) {
            Text(tr("Voice", "Ses"), color = T.text, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PChip(voice.isEmpty(), tr("Best", "En iyisi")) { voice = ""; Voice.setVoiceFor(ctx, lang, "") }
                voices.forEachIndexed { i, n -> PChip(voice == n, "${i + 1} · " + n.substringAfterLast('-').take(14)) { voice = n; Voice.setVoiceFor(ctx, lang, n) } }
            }
        }
        Text(tr("Speed", "Hız"), color = T.text, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0.75f, 0.9f, 1f, 1.2f, 1.5f).forEach { v -> PChip(rate == v, "${v}x") { rate = v; Voice.setRate(ctx, v) } }
        }
        Text(tr("Pitch", "Ton"), color = T.text, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0.8f to tr("Low", "Kalın"), 1f to tr("Normal", "Normal"), 1.2f to tr("High", "İnce")).forEach { (v, l) -> PChip(pitch == v, l) { pitch = v; Voice.setPitch(ctx, v) } }
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PButton(tr("Try", "Dene")) {
                val t = test[0] ?: return@PButton
                val text = tr("Hello, this is how Pulse sounds.", "Merhaba, Pulse böyle konuşuyor.")
                Voice.prepare(ctx, t, Voice.localeOf(text))
                t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "try")
            }
            PButton(tr("Download voices", "Ses indir")) { Voice.openVoices(ctx) }
        }
    }
}
