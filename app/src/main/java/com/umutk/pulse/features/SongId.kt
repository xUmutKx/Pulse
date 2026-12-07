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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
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

    /**
     * Listens like Shazam: the microphone runs up to 13 s and the song is asked for after 4, 7, 10 and 13 s with all heard so far;
     * stops as soon as one matches. [stop] ends it early. Runs on the calling thread.
     */
    @Suppress("MissingPermission")
    fun listenFree(turkish: Boolean, stop: () -> Boolean, level: (Float) -> Unit): ShazamSig.Song? {
        val rate = 16_000
        val min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)
        val rec = runCatching { AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, min * 4) }.getOrNull() ?: return null
        if (rec.state != AudioRecord.STATE_INITIALIZED) { rec.release(); return null }
        val all = ShortArray(rate * 13); var n = 0
        val buf = ShortArray(min / 2)
        val checks = ArrayDeque(listOf(4, 7, 10, 13))
        try {
            rec.startRecording()
            while (n < all.size && !stop()) {
                val r = rec.read(buf, 0, buf.size)
                if (r <= 0) break
                val c = minOf(r, all.size - n)
                System.arraycopy(buf, 0, all, n, c); n += c
                var peak = 0
                for (k in 0 until c) peak = maxOf(peak, kotlin.math.abs(buf[k].toInt()))
                level(peak / 32768f)
                if (checks.isNotEmpty() && n >= checks.first() * rate) {
                    checks.removeFirst()
                    // at most the last 12 seconds go into one signature (the longest the service takes)
                    runCatching { ShazamSig.identify(all.copyOfRange(maxOf(0, n - rate * 12), n), turkish) }.getOrNull()?.let { return it }
                }
            }
        } finally { runCatching { rec.stop() }; rec.release() }
        return null
    }

    /** Plays the found song in Pulse's music player (the first online hit for it). */
    suspend fun playFound(c: Context, q: String) {
        val h = runCatching { com.umutk.pulse.extras.music.OnlineMusic.youtube(c, q) }.getOrDefault(emptyList()).firstOrNull() ?: return
        com.umutk.pulse.extras.music.OnlineMusic.play(c, h)
    }

    class Match(val title: String, val artist: String, val album: String, val link: String, val cover: String = "")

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
    var level by remember { mutableStateOf(0f) }
    var cancel by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<SongId.Match?>(null) }
    var note by remember { mutableStateOf("") }
    var mic by remember { mutableStateOf(ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    val turkish = tr("en", "tr") == "tr"
    // like Shazam: one tap listens and recognises with no key (the fingerprint is made here); an AudD key, when given, is a second try
    fun listen() {
        if (busy) { cancel = true; return }
        busy = true; cancel = false; note = ""; result = null
        scope.launch {
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    SongId.listenFree(turkish, { cancel }) { level = it }?.let { SongId.Match(it.title, it.artist, it.album, it.link, it.cover) }
                        ?: if (key.isNotBlank() && !cancel) SongId.record(8)?.let { SongId.identify(ctx, key, it) } else null
                }
            }
            busy = false; level = 0f
            r.onSuccess { m -> result = m; if (m == null && !cancel) note = tr("No match", "Eşleşme yok") }
                .onFailure { note = tr("No connection", "Bağlantı yok") }
        }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { mic = it; if (it) listen() }
    val wave by rememberInfiniteTransition(label = "listen").animateFloat(0f, 1f, infiniteRepeatable(tween(1400), RepeatMode.Restart), label = "w")
    PCard {
        Box(Modifier.fillMaxWidth().padding(vertical = 22.dp), contentAlignment = Alignment.Center) {
            // rings spread out while listening; the button breathes with what it hears
            if (busy) for (k in 0..1) Box(
                Modifier.size(120.dp).graphicsLayer { val f = (wave + k * .5f) % 1f; val sc = 1f + f * .8f; scaleX = sc; scaleY = sc; alpha = (1f - f) * .45f }
                    .clip(CircleShape).background(Look.accent)
            )
            Box(
                Modifier.size(120.dp).graphicsLayer { val sc = 1f + (if (busy) level.coerceIn(0f, 1f) * .22f else 0f); scaleX = sc; scaleY = sc }
                    .clip(CircleShape).background(Look.accent).clickable { if (mic) listen() else ask.launch(Manifest.permission.RECORD_AUDIO) },
                contentAlignment = Alignment.Center,
            ) { PIcon(if (busy) "close" else "music", androidx.compose.ui.graphics.Color.White, 52.dp) }
        }
        Text(if (busy) tr("Listening…", "Dinleniyor…") else tr("What's this song?", "Bu şarkı ne?"), color = T.sub, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        result?.let { m ->
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (m.cover.isNotBlank()) coil.compose.AsyncImage(m.cover, null, Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(m.title, color = T.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(listOf(m.artist, m.album).filter { it.isNotBlank() }.joinToString(" · "), color = T.sub, fontSize = 14.sp)
                }
            }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PButton(tr("Play", "Çal"), compact = true) { scope.launch { SongId.playFound(ctx, "${m.artist} ${m.title}") } }
                if (m.link.isNotBlank()) PButton(tr("Open", "Aç"), compact = true) { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(m.link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                PButton(tr("Lyrics", "Sözler"), compact = true) { SongId.searchLyrics(ctx, "${m.artist} ${m.title}") }
            }
        }
        if (note.isNotEmpty()) Text(note, color = T.sub, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
    if (app != null) PCard {
        PButton(tr("Listen with ${app.first}", "${app.first} ile dinle"), Modifier.fillMaxWidth()) { runCatching { ctx.startActivity(app.second) } }
    }
    PCard {
        PField(words, { words = it }, tr("Words you heard", "Duyduğun sözler"), Modifier.fillMaxWidth()) { if (words.isNotBlank()) SongId.searchLyrics(ctx, words) }
        // the user's own key of an AudD-compatible service (audd.io), stored on the phone only: a second try when the free one finds nothing
        PField(key, { key = it; SongId.setKey(ctx, it) }, tr("AudD key (optional)", "AudD anahtarı (isteğe bağlı)"), Modifier.fillMaxWidth())
    }
}
