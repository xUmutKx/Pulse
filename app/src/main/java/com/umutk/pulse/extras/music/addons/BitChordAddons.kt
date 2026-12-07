/*
 * BitChord's addon sources (github.com/kushagrasinghx/BitChord, GPL-3.0, data/sources/addon/AddonClient.kt + AddonModels.kt), ported to Pulse:
 * an addon is a server the person points at. It answers {base}/manifest.json, {base}/search?q= and {base}/stream/{id}, and can hand out
 * lossless (FLAC / ALAC, 16 or 24 bit) streams. The same rules as BitChord's client: the base is taken from either form people paste
 * (with or without manifest.json, token in the path kept), the addon's declared setting defaults go first and `quality` is then set to the
 * addon's own best option (or the tier name when it lists none), ids go in as path segments, and the path is hidden in logs.
 * Pulse adds: play a result in Pulse's player, and download it as a file into Music/Pulse Lossless.
 */
package com.umutk.pulse.extras.music.addons

import android.content.Context
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AddonQuality(val value: String, val label: String)
data class AddonManifest(val id: String, val name: String, val version: String, val resources: List<String>, val defaults: Map<String, String>,
                         val qualities: List<AddonQuality>, val downloadsAllowed: Boolean) {
    val isPlayable get() = resources.isEmpty() || "search" in resources
    val displayName get() = name.ifBlank { id }
}
data class AddonTrack(val id: String, val title: String, val artist: String, val album: String, val durationSec: Int?, val artwork: String?,
                      val format: String, val audioQuality: String, val streamURL: String?) {
    val isHiRes get() = Regex("""hi[-_ ]?res|24[-_ ]?bit""", RegexOption.IGNORE_CASE).containsMatchIn("$audioQuality $format")
    val isLossless get() = isHiRes || Regex("""lossless|flac|alac|16[-_ ]?bit|cd""", RegexOption.IGNORE_CASE).containsMatchIn("$audioQuality $format")
}
data class AddonStream(val url: String, val format: String, val quality: String, val codec: String?, val container: String?, val sampleRate: Double?, val bitDepth: Double?, val bitrate: Double?, val error: String?) {
    /** The file ending a download takes: from the codec or container the addon names, else from the address. */
    val ext: String get() {
        val k = listOfNotNull(codec, container, format).joinToString(" ").lowercase()
        return when {
            "flac" in k -> "flac"; "alac" in k || "m4a" in k || "mp4" in k || "aac" in k -> "m4a"; "opus" in k -> "opus"; "ogg" in k || "vorbis" in k -> "ogg"
            "wav" in k -> "wav"; "mp3" in k -> "mp3"
            else -> url.substringBefore('?').substringAfterLast('.', "").lowercase().takeIf { it.length in 2..4 } ?: "flac"
        }
    }
    val label: String get() = listOfNotNull(bitDepth?.toInt()?.let { "$it-bit" }, sampleRate?.let { if (it > 1000) "%.1f kHz".format(it / 1000) else "%.1f kHz".format(it) }, bitrate?.toInt()?.takeIf { it > 0 }?.let { "$it kbps" })
        .joinToString(" · ").ifBlank { listOf(quality, format).filter { it.isNotBlank() }.joinToString(" · ") }
}

class AddonClient(rawBaseUrl: String, private val picked: String? = null) {
    val baseUrl = normalizeBase(rawBaseUrl)
    private var manifestCache: AddonManifest? = null

    fun manifest(): Result<AddonManifest> = runCatching {
        manifestCache?.let { return@runCatching it }
        val o = JSONObject(body(manifestUrl(baseUrl)))
        val res = o.optJSONArray("resources")?.let { a -> (0 until a.length()).map { a.optString(it) } }.orEmpty()
        val settings = o.optJSONArray("settings") ?: JSONArray()
        val defaults = LinkedHashMap<String, String>()
        var qualities = emptyList<AddonQuality>()
        for (i in 0 until settings.length()) {
            val s = settings.optJSONObject(i) ?: continue
            val key = s.optString("key").takeIf { it.isNotBlank() } ?: continue
            s.opt("default")?.let { d -> if (d != JSONObject.NULL) defaults[key] = d.toString() }
            if (key == QUALITY_KEY) qualities = s.optJSONArray("options")?.let { a -> (0 until a.length()).mapNotNull { j -> a.optJSONObject(j)?.let { op ->
                val v = op.opt("value")?.takeIf { it != JSONObject.NULL }?.toString() ?: return@mapNotNull null
                AddonQuality(v, op.opt("label")?.takeIf { it != JSONObject.NULL }?.toString() ?: v) } } }.orEmpty()
        }
        val m = AddonManifest(o.optString("id"), o.optString("name"), o.optString("version"), res, defaults, qualities, o.opt("allowDownloads").asFlag() ?: true)
        if (m.id.isBlank()) error("That URL answered, but not with an addon manifest")
        if (!m.isPlayable) error("This addon declares ${res.joinToString(", ")}: search is needed")
        manifestCache = m; m
    }

    fun search(query: String, tier: String = TIER_LOSSLESS): Result<List<AddonTrack>> = runCatching {
        val q = query.trim(); if (q.isEmpty()) return@runCatching emptyList()
        val o = JSONObject(body(endpoint(listOf("search"), settingsFor(tier) + ("q" to q))))
        val a = o.optJSONArray("tracks") ?: JSONArray()
        (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let { t ->
            AddonTrack(t.optString("id"), t.optString("title"), t.optString("artist"), t.optString("album"), t.optDouble("duration").takeIf { !it.isNaN() && it > 0 }?.toInt(),
                t.optString("artworkURL").ifBlank { t.optString("albumArtworkURL") }.ifBlank { null }, t.optString("format"), t.optString("audioQuality"), t.optString("streamURL").ifBlank { null })
        } }.filter { it.id.isNotBlank() }
    }

    fun stream(trackId: String, tier: String = TIER_LOSSLESS): Result<AddonStream> = runCatching {
        val o = JSONObject(body(endpoint(listOf("stream", trackId), settingsFor(tier))))
        fun d(k: String) = o.optDouble(k).takeIf { !it.isNaN() }
        val s = AddonStream(o.optString("url"), o.optString("format"), listOf(o.optString("quality"), o.optString("streamQuality"), o.optString("audioQuality")).firstOrNull { it.isNotBlank() }.orEmpty(),
            o.optString("codec").ifBlank { o.optString("fileCodec") }.ifBlank { null }, o.optString("container").ifBlank { o.optString("containerFormat") }.ifBlank { null },
            d("sampleRate"), d("bitDepth"), d("bitrate"), o.optString("error").ifBlank { null })
        if (s.url.isBlank()) error(s.error ?: "The addon gave no stream for this track")
        s
    }

    /** The addon's declared defaults first, then `quality`: the person's pick, the addon's first (best) option, or the tier name. */
    private fun settingsFor(tier: String): Map<String, String> {
        val m = manifest().getOrNull()
        val p = LinkedHashMap<String, String>(m?.defaults.orEmpty())
        val opts = m?.qualities.orEmpty().map { it.value }
        p[QUALITY_KEY] = when {
            tier != TIER_LOSSLESS -> opts.firstOrNull { it.equals(tier, true) } ?: opts.firstOrNull { o -> (if (tier == TIER_LOW) listOf("low", "96", "128") else listOf("high", "320", "normal")).any { it in o.lowercase() } } ?: opts.firstOrNull() ?: tier
            m == null -> picked ?: tier
            else -> picked?.takeIf { it in opts } ?: opts.firstOrNull() ?: tier
        }
        return p
    }

    private fun endpoint(segments: List<String>, params: Map<String, String>): String {
        val b = baseUrl.toHttpUrlOrNull()?.newBuilder() ?: error("That is not a usable address")
        segments.forEach { b.addPathSegment(it) }
        params.forEach { (k, v) -> b.addQueryParameter(k, v) }
        return b.build().toString()
    }

    private fun body(url: String): String = http.newCall(Request.Builder().url(url).header("Accept", "application/json").build()).execute().use { r ->
        if (r.code == 404) error("Not found at ${redact(url)}")
        if (!r.isSuccessful) error("HTTP ${r.code} from ${redact(url)}")
        r.body?.string().orEmpty()
    }

    companion object {
        const val TIER_LOSSLESS = "LOSSLESS"; const val TIER_HIGH = "HIGH"; const val TIER_LOW = "LOW"
        private const val QUALITY_KEY = "quality"
        val http: OkHttpClient by lazy { OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).followRedirects(true).build() }
        /** Both forms people paste: https://host/ and https://host/manifest.json (any .json name); a token in the path is kept. */
        fun normalizeBase(raw: String): String {
            val t = raw.trim().trimEnd('/')
            val last = t.substringAfterLast('/', "")
            return if (last.endsWith(".json", true) && t.contains("://")) t.dropLast(last.length).trimEnd('/') else t
        }
        fun manifestUrl(base: String) = "$base/manifest.json"
        /** The path carries the person's token: logs show only the host. */
        fun redact(url: String) = url.toHttpUrlOrNull()?.let { "${it.scheme}://${it.host}/***" } ?: "***"
    }
}

private fun Any?.asFlag(): Boolean? = when (this) { is Boolean -> this; is Number -> toInt() != 0; is String -> when (lowercase()) { "true", "1", "yes" -> true; "false", "0", "no" -> false; else -> null }; else -> null }

/** The addons the person added (their URLs, token and all, kept in the app's private settings) and the quality picked for each. */
object AddonStore {
    private fun sp(c: Context) = c.getSharedPreferences("bitchord_addons", Context.MODE_PRIVATE)
    fun list(c: Context): List<String> = sp(c).getString("urls", "").orEmpty().split('\n').filter { it.isNotBlank() }
    fun add(c: Context, url: String) { val n = AddonClient.normalizeBase(url); if (n !in list(c)) sp(c).edit().putString("urls", (list(c) + n).joinToString("\n")).apply() }
    fun remove(c: Context, url: String) { sp(c).edit().putString("urls", (list(c) - url).joinToString("\n")).apply() }
    fun name(c: Context, url: String) = sp(c).getString("name|$url", null)
    fun setName(c: Context, url: String, n: String) = sp(c).edit().putString("name|$url", n).apply()
    fun quality(c: Context, url: String) = sp(c).getString("q|$url", null)
    fun setQuality(c: Context, url: String, q: String?) = sp(c).edit().putString("q|$url", q).apply()
    fun client(c: Context, url: String) = AddonClient(url, quality(c, url))
}

/** Saves an addon's stream as a file in Music/Pulse Lossless (named "Artist - Title.ext") and adds it to the phone's media library. */
object AddonDownload {
    fun dir(): java.io.File = java.io.File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_MUSIC), "Pulse Lossless").apply { mkdirs() }
    private fun safe(s: String) = s.replace(Regex("""[\\/:*?"<>|]"""), "_").trim().take(120)

    fun save(c: Context, t: AddonTrack, s: AddonStream, progress: (Float) -> Unit = {}): Result<java.io.File> = runCatching {
        if (s.url.contains(".m3u8") || s.url.contains(".mpd")) error("This stream is in pieces (HLS / DASH): it plays, but is not saved as one file")
        val out = java.io.File(dir(), safe(listOf(t.artist, t.title).filter { it.isNotBlank() }.joinToString(" - ").ifBlank { t.id }) + "." + s.ext)
        val part = java.io.File(out.path + ".part")
        AddonClient.http.newCall(Request.Builder().url(s.url).build()).execute().use { r ->
            if (!r.isSuccessful) error("HTTP ${r.code}")
            val b = r.body ?: error("Empty answer")
            val total = b.contentLength()
            b.byteStream().use { inp -> part.outputStream().use { o ->
                val buf = ByteArray(64 * 1024); var done = 0L
                while (true) { val n = inp.read(buf); if (n < 0) break; o.write(buf, 0, n); done += n; if (total > 0) progress(done.toFloat() / total) }
            } }
        }
        if (!part.renameTo(out)) { part.copyTo(out, true); part.delete() }
        // the cover beside the song (folder.jpg is what players look for), when the addon gave one
        t.artwork?.let { a -> runCatching { AddonClient.http.newCall(Request.Builder().url(a).build()).execute().use { r -> if (r.isSuccessful) r.body?.bytes()?.let { java.io.File(out.parentFile, safe(out.nameWithoutExtension) + ".jpg").writeBytes(it) } } } }
        android.media.MediaScannerConnection.scanFile(c, arrayOf(out.path), null, null)
        out
    }
}
