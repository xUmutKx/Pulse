package com.umutk.pulse.features

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * "What is this song?" without the Google app. In order: a song recognition app that is installed (Shazam, SoundHound, Musixmatch, the Google app when it is
 * there), else a short recording sent to an AudD-compatible service with the user's own key (no key is built in), else a web search of the words the user heard.
 */
object SongId {
    /** Known song recognition apps and the screen that starts listening (null: the app's own start screen). */
    private val APPS = listOf(
        Triple("com.shazam.android", "com.shazam.android.intent.actions.START_TAGGING", "Shazam"),
        Triple("com.shazam.encore.android", "com.shazam.android.intent.actions.START_TAGGING", "Shazam"),
        Triple("com.melodis.midomusicsearch", null, "SoundHound"),
        Triple("com.hound.android.app", null, "SoundHound"),
        Triple("com.musixmatch.android.lyrify", null, "Musixmatch"),
        Triple("com.google.android.googlequicksearchbox", "com.google.android.googlequicksearchbox.MUSIC_SEARCH", "Google"),
    )

    private fun p(c: Context) = c.getSharedPreferences("song_id", Context.MODE_PRIVATE)
    /** The key of an AudD-compatible service (audd.io), typed in by the user; empty when none. */
    fun key(c: Context): String = p(c).getString("key", "").orEmpty()
    fun setKey(c: Context, k: String) = p(c).edit().putString("key", k.trim()).apply()
    /** The address of the service (an AudD-compatible one can be put instead). */
    fun endpoint(c: Context): String = p(c).getString("url", "https://api.audd.io/").orEmpty().ifBlank { "https://api.audd.io/" }

    /** The installed recognition app: its name and the intent that opens it listening, or null. */
    fun installed(c: Context): Pair<String, Intent>? {
        val pm = c.packageManager
        for ((pkg, action, name) in APPS) {
            if (runCatching { pm.getPackageInfo(pkg, 0) }.isFailure) continue
            if (action != null) {
                val i = Intent(action).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (i.resolveActivity(pm) != null) return name to i
            }
            pm.getLaunchIntentForPackage(pkg)?.let { return name to it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        }
        return null
    }

    /** Records [seconds] of the microphone as a 16 kHz mono WAV (needs the microphone permission). Runs on the calling thread. */
    @Suppress("MissingPermission")
    fun record(seconds: Int = 8): ByteArray? {
        val rate = 16_000
        val min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)
        val rec = runCatching { AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, min * 2) }.getOrNull() ?: return null
        if (rec.state != AudioRecord.STATE_INITIALIZED) { rec.release(); return null }
        val pcm = ByteArrayOutputStream()
        val buf = ByteArray(min)
        try {
            rec.startRecording()
            val want = rate * 2 * seconds
            while (pcm.size() < want) {
                val n = rec.read(buf, 0, buf.size)
                if (n <= 0) break
                pcm.write(buf, 0, n)
            }
        } finally { runCatching { rec.stop() }; rec.release() }
        return wav(pcm.toByteArray(), rate)
    }

    private fun wav(pcm: ByteArray, rate: Int): ByteArray {
        val out = ByteArrayOutputStream()
        fun i32(v: Int) { out.write(v and 255); out.write((v shr 8) and 255); out.write((v shr 16) and 255); out.write((v shr 24) and 255) }
        fun i16(v: Int) { out.write(v and 255); out.write((v shr 8) and 255) }
        out.write("RIFF".toByteArray()); i32(36 + pcm.size); out.write("WAVEfmt ".toByteArray())
        i32(16); i16(1); i16(1); i32(rate); i32(rate * 2); i16(2); i16(16)
        out.write("data".toByteArray()); i32(pcm.size); out.write(pcm)
        return out.toByteArray()
    }

    class Match(val title: String, val artist: String, val album: String, val link: String)

    /** Sends [wav] to the service with [key]; the song, or null when it was not recognised. Runs on the calling thread. */
    fun identify(c: Context, key: String, wav: ByteArray): Match? {
        val boundary = "pulse" + System.nanoTime()
        val con = (URL(endpoint(c)).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true; connectTimeout = 15_000; readTimeout = 30_000
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }
        try {
            con.outputStream.use { o ->
                fun field(name: String, value: String) = o.write("--$boundary\r\nContent-Disposition: form-data; name=\"$name\"\r\n\r\n$value\r\n".toByteArray())
                field("api_token", key); field("return", "spotify")
                o.write("--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"clip.wav\"\r\nContent-Type: audio/wav\r\n\r\n".toByteArray())
                o.write(wav); o.write("\r\n--$boundary--\r\n".toByteArray())
            }
            val body = (if (con.responseCode in 200..299) con.inputStream else con.errorStream)?.bufferedReader()?.readText().orEmpty()
            val j = org.json.JSONObject(body)
            if (j.optString("status") != "success") throw IllegalStateException(j.optJSONObject("error")?.optString("error_message") ?: "error")
            val r = j.optJSONObject("result") ?: return null
            return Match(r.optString("title"), r.optString("artist"), r.optString("album"), r.optString("song_link"))
        } finally { con.disconnect() }
    }

    /** A web search for the song with these words of its lyrics. */
    fun searchLyrics(c: Context, words: String) {
        val q = Uri.encode("\"${words.trim()}\" " + tr("song lyrics", "şarkı sözleri"))
        runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$q")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}

/** The song search tool: the installed recognition app when there is one, else the microphone and the user's own service key, else the words heard. */
@Composable
internal fun SongIdTool() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val app = remember { SongId.installed(ctx) }
    var key by remember { mutableStateOf(SongId.key(ctx)) }
    var words by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<SongId.Match?>(null) }
    var note by remember { mutableStateOf("") }
    var mic by remember { mutableStateOf(ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    fun listen() {
        if (busy || key.isBlank()) return
        busy = true; note = ""; result = null
        scope.launch {
            val r = withContext(Dispatchers.IO) {
                runCatching { SongId.record(8)?.let { SongId.identify(ctx, key, it) } }
            }
            busy = false
            r.onSuccess { m -> result = m; if (m == null) note = tr("Not recognised", "Tanınmadı") }
                .onFailure { e -> note = tr("The service did not answer", "Servis yanıt vermedi") + (e.message?.let { " ($it)" } ?: "") }
        }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { mic = it; if (it) listen() }
    val pulse by rememberInfiniteTransition(label = "listen").animateFloat(1f, 1.18f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "p")
    if (app != null) PCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PIcon("music", Look.accent, 28.dp)
            Text(app.first, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 10.dp))
        }
        PButton(tr("Listen with ${app.first}", "${app.first} ile dinle"), Modifier.fillMaxWidth()) { runCatching { ctx.startActivity(app.second) } }
    }
    PCard {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.graphicsLayer { val k = if (busy) pulse else 1f; scaleX = k; scaleY = k }) { PIcon("voice", if (busy) Look.accent else T.sub, 56.dp) }
        }
        if (key.isNotBlank()) PButton(if (busy) tr("Listening…", "Dinleniyor…") else tr("Listen", "Dinle"), Modifier.fillMaxWidth()) {
            if (mic) listen() else ask.launch(Manifest.permission.RECORD_AUDIO)
        }
        result?.let { m ->
            Text(m.title, color = T.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(listOf(m.artist, m.album).filter { it.isNotBlank() }.joinToString(" · "), color = T.sub, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (m.link.isNotBlank()) PButton(tr("Open", "Aç"), compact = true) { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(m.link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                PButton(tr("Lyrics", "Sözler"), compact = true) { SongId.searchLyrics(ctx, "${m.artist} ${m.title}") }
            }
        }
        if (note.isNotEmpty()) Text(note, color = T.sub, fontSize = 13.sp)
        // the user's own key of an AudD-compatible service (audd.io): stored on the phone only, nothing is built in
        PField(key, { key = it; SongId.setKey(ctx, it) }, tr("AudD key", "AudD anahtarı"), Modifier.fillMaxWidth())
    }
    PCard {
        PField(words, { words = it }, tr("Words you heard", "Duyduğun sözler"), Modifier.fillMaxWidth()) { if (words.isNotBlank()) SongId.searchLyrics(ctx, words) }
        PButton(tr("Search", "Ara"), Modifier.fillMaxWidth()) { if (words.isNotBlank()) SongId.searchLyrics(ctx, words) }
    }
}
