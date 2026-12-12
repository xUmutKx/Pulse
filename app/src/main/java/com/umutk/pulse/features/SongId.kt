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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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

    /** Pulse's own recogniser first (off by default: Shazam, else Google listens; Pulse's is the backup when neither is on the phone). */
    fun ownFirst(c: Context) = p(c).getBoolean("own_first", true)
    fun setOwnFirst(c: Context, v: Boolean) = p(c).edit().putBoolean("own_first", v).apply()
    /** Set by the quick panel tile when no app can listen: the page starts listening as soon as it opens. */
    @Volatile var autoListen = false

    /** Who listens when Pulse found nothing: Shazam first, then Google's song search (the Google app, else the system's music search), then any other recogniser. */
    fun fallback(c: Context): Pair<String, Intent>? {
        val pm = c.packageManager
        fun has(pkg: String) = runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
        for (pkg in listOf("com.shazam.android", "com.shazam.encore.android")) if (has(pkg)) {
            val i = Intent("com.shazam.android.intent.actions.START_TAGGING").setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (i.resolveActivity(pm) != null) return "Shazam" to i
            pm.getLaunchIntentForPackage(pkg)?.let { return "Shazam" to it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        }
        val g = "com.google.android.googlequicksearchbox"
        if (has(g)) {
            val i = Intent("com.google.android.googlequicksearchbox.MUSIC_SEARCH").setPackage(g).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (i.resolveActivity(pm) != null) return "Google" to i
        }
        val any = Intent("com.google.android.googlequicksearchbox.MUSIC_SEARCH").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (any.resolveActivity(pm) != null) return "Google" to any
        return installed(c)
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
        // the voice-recognition input has no noise suppression or level control that eat the music (the plain one is the fallback)
        val rec = listOf(MediaRecorder.AudioSource.VOICE_RECOGNITION, MediaRecorder.AudioSource.MIC).firstNotNullOfOrNull { src ->
            runCatching { AudioRecord(src, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, min * 4) }.getOrNull()
                ?.takeIf { r -> (r.state == AudioRecord.STATE_INITIALIZED).also { ok -> if (!ok) r.release() } }
        } ?: return null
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
        } finally { runCatching { rec.stop() }; rec.release(); lastPcm = all.copyOfRange(maxOf(0, n - rate * 10), n); heard = all.copyOf(n) }
        return null
    }

    /** What the last listen heard (up to its last 10 s, 16 kHz mono): the second, free service is asked with it. */
    @Volatile var lastPcm: ShortArray = ShortArray(0)
    /** All the last listen heard (up to 13 s): kept for the tries in the background (see [SongRetry]). */
    @Volatile var heard: ShortArray = ShortArray(0)

    /** The heard samples as a 16 kHz mono WAV. */
    fun wavOf(pcm: ShortArray): ByteArray {
        val b = java.nio.ByteBuffer.allocate(pcm.size * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        pcm.forEach { b.putShort(it) }
        return wav(b.array(), 16_000)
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
                // no key: AudD answers a few searches a day for free without one
                if (key.isNotBlank()) field("api_token", key)
                field("return", "spotify,apple_music")
                o.write("--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"clip.wav\"\r\nContent-Type: audio/wav\r\n\r\n".toByteArray())
                o.write(wav); o.write("\r\n--$boundary--\r\n".toByteArray())
            }
            val body = (if (con.responseCode in 200..299) con.inputStream else con.errorStream)?.bufferedReader()?.readText().orEmpty()
            val j = org.json.JSONObject(body)
            if (j.optString("status") != "success") throw IllegalStateException(j.optJSONObject("error")?.optString("error_message") ?: "error")
            val r = j.optJSONObject("result") ?: return null
            val cover = r.optJSONObject("spotify")?.optJSONObject("album")?.optJSONArray("images")?.optJSONObject(0)?.optString("url")
                ?: r.optJSONObject("apple_music")?.optJSONObject("artwork")?.optString("url")?.replace("{w}", "600")?.replace("{h}", "600") ?: ""
            return Match(r.optString("title"), r.optString("artist"), r.optString("album"), r.optString("song_link"), cover)
        } finally { con.disconnect() }
    }

    // ACRCloud (acrcloud.com, a free account gives a project's host, access key and secret): typed in by the user, kept on the phone
    fun acrHost(c: Context): String = p(c).getString("acr_host", "").orEmpty()
    fun acrKey(c: Context): String = p(c).getString("acr_key", "").orEmpty()
    fun acrSecret(c: Context): String = p(c).getString("acr_secret", "").orEmpty()
    fun setAcr(c: Context, host: String, key: String, secret: String) = p(c).edit().putString("acr_host", host.trim().removePrefix("https://").removePrefix("http://").trimEnd('/')).putString("acr_key", key.trim()).putString("acr_secret", secret.trim()).apply()

    /** Asks ACRCloud about [wav] (its signed identify call); the song, or null when nothing matched. Throws with the service's message on an error. */
    fun identifyAcr(c: Context, wav: ByteArray): Match? {
        val host = acrHost(c); val key = acrKey(c); val secret = acrSecret(c)
        if (host.isBlank() || key.isBlank() || secret.isBlank()) return null
        val ts = (System.currentTimeMillis() / 1000).toString()
        val toSign = "POST\n/v1/identify\n$key\naudio\n1\n$ts"
        val mac = javax.crypto.Mac.getInstance("HmacSHA1").apply { init(javax.crypto.spec.SecretKeySpec(secret.toByteArray(), "HmacSHA1")) }
        val sig = android.util.Base64.encodeToString(mac.doFinal(toSign.toByteArray()), android.util.Base64.NO_WRAP)
        val boundary = "pulse" + System.nanoTime()
        val con = (URL("https://$host/v1/identify").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true; connectTimeout = 15_000; readTimeout = 30_000
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }
        try {
            con.outputStream.use { o ->
                fun field(name: String, value: String) = o.write("--$boundary\r\nContent-Disposition: form-data; name=\"$name\"\r\n\r\n$value\r\n".toByteArray())
                field("access_key", key); field("data_type", "audio"); field("signature_version", "1"); field("signature", sig); field("timestamp", ts); field("sample_bytes", wav.size.toString())
                o.write("--$boundary\r\nContent-Disposition: form-data; name=\"sample\"; filename=\"clip.wav\"\r\nContent-Type: audio/wav\r\n\r\n".toByteArray())
                o.write(wav); o.write("\r\n--$boundary--\r\n".toByteArray())
            }
            val body = (if (con.responseCode in 200..299) con.inputStream else con.errorStream)?.bufferedReader()?.readText().orEmpty()
            val j = org.json.JSONObject(body)
            val st = j.optJSONObject("status")
            val code = st?.optInt("code", -1) ?: -1
            if (code == 1001) return null // no result
            if (code != 0) throw IllegalStateException(st?.optString("msg").orEmpty().ifBlank { "error $code" })
            val m = j.optJSONObject("metadata")?.optJSONArray("music")?.optJSONObject(0) ?: return null
            val artist = m.optJSONArray("artists")?.let { a -> (0 until a.length()).joinToString(", ") { a.optJSONObject(it)?.optString("name").orEmpty() } }.orEmpty()
            return Match(m.optString("title"), artist, m.optJSONObject("album")?.optString("name").orEmpty(), "")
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
    var history by remember { mutableStateOf(SongHistory.all(ctx)) }
    var key by remember { mutableStateOf(SongId.key(ctx)) }
    var acrHost by remember { mutableStateOf(SongId.acrHost(ctx)) }
    var acrKey by remember { mutableStateOf(SongId.acrKey(ctx)) }
    var acrSecret by remember { mutableStateOf(SongId.acrSecret(ctx)) }
    var keysOpen by remember { mutableStateOf(false) }
    // what each source answered on the last try (no match, or the service's error)
    var srcNote by remember { mutableStateOf("") }
    var words by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var level by remember { mutableStateOf(0f) }
    var cancel by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<SongId.Match?>(null) }
    var note by remember { mutableStateOf("") }
    var mic by remember { mutableStateOf(ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    val turkish = tr("en", "tr") == "tr"
    // like Shazam: one tap listens and recognises with no key (the fingerprint is made here); AudD and ACRCloud are the next tries
    var ownFirst by remember { mutableStateOf(SongId.ownFirst(ctx)) }
    fun listen() {
        if (busy) { cancel = true; return }
        // the fast way by default: Shazam (else Google's song search) listens at once; Pulse's own recogniser is the backup
        if (!ownFirst) SongId.fallback(ctx)?.let { h -> if (runCatching { ctx.startActivity(h.second) }.isSuccess) { note = tr("Listening with ", "Dinliyor: ") + h.first; return } }
        busy = true; cancel = false; note = ""; result = null; srcNote = ""
        scope.launch {
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    // first Shazam (the fingerprint made here, no key); when it finds nothing the same sound goes to AudD (the key when given, else its few free
                    // searches) and to ACRCloud (when its keys are given), both at once; what each one answered is shown under the button
                    val said = ArrayList<String>()
                    val shz = runCatching { SongId.listenFree(turkish, { cancel }) { level = it } }
                    shz.exceptionOrNull()?.let { said += "Shazam: " + (it.message ?: it.javaClass.simpleName) }
                    shz.getOrNull()?.let { return@runCatching SongId.Match(it.title, it.artist, it.album, it.link, it.cover) to "Shazam" }
                    if (shz.isSuccess) said += "Shazam: " + tr("no match", "eşleşme yok")
                    if (cancel || SongId.lastPcm.size < 16_000 * 3) { srcNote = said.joinToString("\n"); return@runCatching null }
                    val wav = SongId.wavOf(SongId.lastPcm)
                    val pool = java.util.concurrent.Executors.newFixedThreadPool(2)
                    try {
                        val aud = pool.submit<Result<SongId.Match?>> { runCatching { SongId.identify(ctx, key, wav) } }
                        val acr = pool.submit<Result<SongId.Match?>> { runCatching { SongId.identifyAcr(ctx, wav) } }
                        val a = aud.get(40, java.util.concurrent.TimeUnit.SECONDS)
                        a.getOrNull()?.let { return@runCatching it to "AudD" }
                        said += "AudD: " + (a.exceptionOrNull()?.message ?: tr("no match", "eşleşme yok"))
                        if (SongId.acrKey(ctx).isNotBlank()) {
                            val b = acr.get(40, java.util.concurrent.TimeUnit.SECONDS)
                            b.getOrNull()?.let { return@runCatching it to "ACRCloud" }
                            said += "ACRCloud: " + (b.exceptionOrNull()?.message ?: tr("no match", "eşleşme yok"))
                        }
                    } finally { pool.shutdown() }
                    srcNote = said.joinToString("\n")
                    null
                }.map { it?.first }
            }
            r.getOrNull()?.let { m -> SongHistory.add(ctx, m); history = SongHistory.all(ctx) }
            busy = false; level = 0f
            r.onSuccess { m ->
                result = m
                if (m == null && !cancel) {
                    // nothing found here: the phone's own recogniser listens next, Shazam when it is installed, else Google's song search
                    val hand = if (ownFirst) SongId.fallback(ctx) else null
                    val kept = SongRetry.afterMiss(ctx)
                    if (hand != null && runCatching { ctx.startActivity(hand.second) }.isSuccess) note = tr("No match, asking ", "Eşleşme yok, soruluyor: ") + hand.first
                    else note = kept
                }
            }
                .onFailure { note = SongRetry.afterMiss(ctx) }
        }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { mic = it; if (it) listen() }
    // opened from the quick panel tile with no app to listen: Pulse listens at once
    LaunchedEffect(Unit) { if (SongId.autoListen) { SongId.autoListen = false; if (mic) listen() else ask.launch(Manifest.permission.RECORD_AUDIO) } }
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
        if (srcNote.isNotEmpty() && result == null && !busy) Text(srcNote, color = T.sub, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (note.isNotEmpty()) Text(note, color = T.sub, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
    if (app != null) PCard {
        PButton(tr("Listen with ${app.first}", "${app.first} ile dinle"), Modifier.fillMaxWidth()) { runCatching { ctx.startActivity(app.second) } }
    }
    PCard {
        PField(words, { words = it }, tr("Words you heard", "Duyduğun sözler"), Modifier.fillMaxWidth()) { if (words.isNotBlank()) SongId.searchLyrics(ctx, words) }
    }
    // the other services: AudD (audd.io) and ACRCloud (acrcloud.com), each with the user's own free account's keys; tried when Shazam finds nothing
    PCard {
        Row(Modifier.fillMaxWidth().clickable { keysOpen = !keysOpen }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Other sources", "Diğer kaynaklar"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            PIcon("chevron", T.sub, 16.dp, Modifier.graphicsLayer { rotationZ = if (keysOpen) 180f else 0f })
        }
        if (keysOpen) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Pulse's own first", "Önce Pulse'un kendisi"), color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                com.umutk.pulse.PSwitch(ownFirst, { ownFirst = it; SongId.setOwnFirst(ctx, it) })
            }
            PField(key, { key = it; SongId.setKey(ctx, it) }, tr("AudD key", "AudD anahtarı"), Modifier.fillMaxWidth().padding(top = 6.dp))
            PField(acrHost, { acrHost = it; SongId.setAcr(ctx, acrHost, acrKey, acrSecret) }, tr("ACRCloud host", "ACRCloud host"), Modifier.fillMaxWidth().padding(top = 6.dp))
            PField(acrKey, { acrKey = it; SongId.setAcr(ctx, acrHost, acrKey, acrSecret) }, tr("ACRCloud access key", "ACRCloud erişim anahtarı"), Modifier.fillMaxWidth().padding(top = 6.dp))
            PField(acrSecret, { acrSecret = it; SongId.setAcr(ctx, acrHost, acrKey, acrSecret) }, tr("ACRCloud secret", "ACRCloud gizli anahtar"), Modifier.fillMaxWidth().padding(top = 6.dp))
        }
    }
    // every song found, newest first: a tap plays it, the cross takes it off the list
    if (history.isNotEmpty()) PCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Found songs", "Bulunan şarkılar"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Box(Modifier.size(32.dp).clip(CircleShape).clickable { SongHistory.clear(ctx); history = emptyList() }, contentAlignment = Alignment.Center) { com.umutk.pulse.PIcon("delete", T.sub, 18.dp) }
        }
        history.forEach { m ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { scope.launch { SongId.playFound(ctx, "${m.artist} ${m.title}") } }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(T.panel), contentAlignment = Alignment.Center) {
                    if (m.cover.isNotBlank()) coil.compose.AsyncImage(m.cover, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                    else com.umutk.pulse.PIcon("music", T.sub, 20.dp)
                }
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(m.title, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    Text(m.artist, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
                Box(Modifier.size(32.dp).clip(CircleShape).clickable { SongHistory.remove(ctx, m); history = SongHistory.all(ctx) }, contentAlignment = Alignment.Center) { com.umutk.pulse.PIcon("close", T.sub, 16.dp) }
            }
        }
    }
}

/** The songs Song search found, newest first (kept on the phone, at most 200). */
object SongHistory {
    private fun p(c: Context) = c.getSharedPreferences("song_history", Context.MODE_PRIVATE)
    fun all(c: Context): List<SongId.Match> = runCatching {
        val a = org.json.JSONArray(p(c).getString("list", "[]"))
        (0 until a.length()).map { a.getJSONObject(it).let { o -> SongId.Match(o.optString("t"), o.optString("a"), o.optString("al"), o.optString("l"), o.optString("c")) } }
    }.getOrDefault(emptyList())
    private fun save(c: Context, l: List<SongId.Match>) {
        val a = org.json.JSONArray()
        l.take(200).forEach { m -> a.put(org.json.JSONObject().put("t", m.title).put("a", m.artist).put("al", m.album).put("l", m.link).put("c", m.cover)) }
        p(c).edit().putString("list", a.toString()).apply()
    }
    fun add(c: Context, m: SongId.Match) { if (m.title.isNotBlank()) save(c, listOf(m) + all(c).filterNot { it.title.equals(m.title, true) && it.artist.equals(m.artist, true) }) }
    fun remove(c: Context, m: SongId.Match) = save(c, all(c).filterNot { it.title == m.title && it.artist == m.artist })
    fun clear(c: Context) = save(c, emptyList())
}
