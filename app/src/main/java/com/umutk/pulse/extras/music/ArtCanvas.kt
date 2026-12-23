package com.umutk.pulse.extras.music

import android.annotation.SuppressLint
import com.umutk.pulse.tr
import kotlinx.coroutines.launch
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.OptIn
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/*
 * The Apple Music catalog route (the web player's own token, editorialVideo) and Spotify's current canvas query (Pathfinder "canvas",
 * client token, the canvaz-cache fallback with a phone client's agent) follow BitChord by Kushagra Singh (github.com/kushagrasinghx/BitChord, GPL-3.0).
 */

/**
 * Moving album art behind the now-playing page, for any song (the phone's own too):
 *  - Apple Music animated artwork: the album is found in the iTunes catalogue and its page's motion video (HLS) is played.
 *  - Spotify Canvas: the short looping video of the track, read with the web player's token (from the sp_dc cookie the person signs in with).
 * Both on by default; each is used only when the song has one. Spotify lyrics use the same token.
 */
object ArtCanvas {
    private fun sp(c: Context) = c.getSharedPreferences("art_canvas", Context.MODE_PRIVATE)
    fun apple(c: Context) = sp(c).getBoolean("apple", true)
    fun setApple(c: Context, v: Boolean) { sp(c).edit().putBoolean("apple", v).apply(); version.intValue++ }
    fun spotify(c: Context) = sp(c).getBoolean("spotify", true)
    fun setSpotify(c: Context, v: Boolean) { sp(c).edit().putBoolean("spotify", v).apply(); version.intValue++ }
    fun spDc(c: Context): String = sp(c).getString("sp_dc", "").orEmpty()
    fun setSpDc(c: Context, v: String) { sp(c).edit().putString("sp_dc", v.trim().removePrefix("sp_dc=")).remove("tok").remove("tok_at").apply(); version.intValue++ }
    /** The web player's access token while it is still fresh (about an hour), or null. */
    fun accessToken(c: Context): String? { val p = sp(c); val t = p.getString("tok", null) ?: return null; return t.takeIf { spDc(c).isNotBlank() && System.currentTimeMillis() - p.getLong("tok_at", 0) < 50 * 60_000L } }

    /**
     * Signing out for real: the saved sp_dc, the cached tokens, the official login's tokens and Spotify's cookies and site data in the app's
     * web jar. Only clearing the saved value was not enough: spotifyToken() puts sp_dc back into the jar on every fetch, and the sign-in
     * window takes a session it finds there at once, so the person came straight back signed in.
     */
    fun signOut(c: Context) {
        clientTok = null
        sp(c).edit().remove("sp_dc").remove("tok").remove("tok_at").remove("ctok").apply()
        runCatching { com.umutk.pulse.extras.spotify.SpotifyAuth.logout(c) }
        val clear = Runnable { clearSpotifyWeb() }
        if (Looper.myLooper() == Looper.getMainLooper()) clear.run() else Handler(Looper.getMainLooper()).post(clear)
        version.intValue++
    }

    /**
     * A sign-in that Spotify turned down: the saved sp_dc and its tokens go, and so do Spotify's cookies in the app's web jar. Without this the
     * dead cookie stayed in the jar (spotifyToken() writes it back on every fetch), the sign-in screen took it again the moment it opened and
     * closed at once, and the sign-in buttons seemed to do nothing.
     */
    fun forgetBadSignIn(c: Context) {
        clientTok = null
        sp(c).edit().remove("sp_dc").remove("tok").remove("tok_at").remove("ctok").apply()
        val clear = Runnable { clearSpotifyWeb() }
        if (Looper.myLooper() == Looper.getMainLooper()) clear.run() else Handler(Looper.getMainLooper()).post(clear)
        version.intValue++
    }

    private val SPOTIFY_SITES = listOf("https://open.spotify.com", "https://accounts.spotify.com", "https://www.spotify.com", "https://spotify.com",
        "https://challenge.spotify.com", "https://login.spotify.com", "https://login5.spotify.com")

    /** Every Spotify cookie in the app's jar is expired (host-only and .spotify.com forms), and the sites' stored data is removed. */
    private fun clearSpotifyWeb() {
        runCatching {
            val cm = CookieManager.getInstance()
            val gone = "Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/; Secure"
            SPOTIFY_SITES.forEach { u ->
                val names = cm.getCookie(u).orEmpty().split(';').map { it.substringBefore('=').trim() }.filter { it.isNotEmpty() }.toSet() + "sp_dc" + "sp_key"
                names.forEach { n ->
                    cm.setCookie(u, "$n=; $gone")
                    cm.setCookie(u, "$n=; Domain=.spotify.com; $gone")
                    cm.setCookie(u, "$n=; Domain=${android.net.Uri.parse(u).host}; $gone")
                }
            }
            cm.flush()
        }
        SPOTIFY_SITES.forEach { u -> runCatching { android.webkit.WebStorage.getInstance().deleteOrigin(u) } }
    }
    val version = androidx.compose.runtime.mutableIntStateOf(0)

    private val http by lazy { OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build() }
    private const val UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"

    private fun get(url: String, auth: String? = null): String? = runCatching {
        val b = Request.Builder().url(url).header("User-Agent", UA)
        auth?.let { b.header("Authorization", "Bearer $it"); b.header("App-Platform", "WebPlayer") }
        http.newCall(b.build()).execute().use { r -> if (r.isSuccessful) r.body?.string() else null }
    }.getOrNull()

    private fun key(title: String, artist: String) = (artist.trim() + "|" + title.trim()).lowercase()

    /** A name made comparable: lower case, no "(…)", "[…]", "feat." part, only letters and digits. */
    private fun cnorm(s: String) = s.lowercase().replace(Regex("""[(\[].*?[)\]]"""), " ").replace(Regex("""\b(feat\.?|ft\.|featuring)\b.*"""), " ")
        .filter { it.isLetterOrDigit() }
    /** The same song name: equal once made comparable, or one is the other with a short addition ("Kaç!" and "Kaç (Live)"). */
    private fun sameName(a: String, b: String): Boolean { val x = cnorm(a); val y = cnorm(b); if (x.isEmpty() || y.isEmpty()) return false
        return x == y || ((x.startsWith(y) || y.startsWith(x)) && minOf(x.length, y.length) >= 0.75 * maxOf(x.length, y.length)) }
    private fun sameArtist(a: String, b: String): Boolean { val x = cnorm(a); val y = cnorm(b); return x.isNotEmpty() && y.isNotEmpty() && (x == y || x.contains(y) || y.contains(x)) }

    private fun rejects(c: Context) = c.getSharedPreferences("art_canvas_reject", Context.MODE_PRIVATE)
    private fun rejected(c: Context, k: String): Set<String> = rejects(c).getStringSet(k, emptySet()) ?: emptySet()
    /** The canvas found for this song is not this song's: it is never used for it again, and the next match is looked for. */
    fun reject(c: Context, title: String, artist: String) {
        val k = key(title, artist); val cache = c.getSharedPreferences("art_canvas_cache", Context.MODE_PRIVATE)
        val url = cache.getString(k, null)?.substringAfter('|')?.ifEmpty { null }
        if (url != null) { rejects(c).edit().putStringSet(k, rejected(c, k) + url).apply(); clipOf(c, url).delete(); stillOf(c, url).delete() }
        cache.edit().remove(k).apply(); version.intValue++
    }
    /** Looks for the song's canvas again now (also the ones marked wrong before). */
    fun searchAgain(c: Context, title: String, artist: String) {
        val k = key(title, artist)
        c.getSharedPreferences("art_canvas_cache", Context.MODE_PRIVATE).edit().remove(k).apply(); rejects(c).edit().remove(k).apply(); version.intValue++
    }

    /** The video for the song: Apple Music's motion art first, then Spotify's canvas (the YouTube video comes after both, in the player). Cached per song (also "none"). Blocking. */
    fun find(c: Context, title: String, artist: String, album: String?): String? {
        if (title.isBlank() || artist.isBlank() || artist.equals("<unknown>", true)) return null
        val k = key(title, artist)
        val cache = c.getSharedPreferences("art_canvas_cache", Context.MODE_PRIVATE)
        // songs matched by the older, looser search are looked up again once
        if (cache.getInt("_match", 0) < 3) cache.edit().clear().putInt("_match", 3).apply()
        val old = cache.getString(k, null)
        val oldUrl = old?.substringAfter('|')?.ifEmpty { null }
        old?.let { v -> val at = v.substringBefore('|'); if (System.currentTimeMillis() - (at.toLongOrNull() ?: 0) < 7 * 86_400_000L) return local(c, oldUrl) }
        // a song whose short clip is already on the phone plays it at once, online or not
        if (oldUrl != null && clipOf(c, oldUrl).length() > 0) return local(c, oldUrl)
        var url: String? = null
        val skip = rejected(c, k)
        if (apple(c)) url = runCatching { appleMotion(title, artist, album, skip) }.getOrNull()
        if (url == null && spotify(c) && spDc(c).isNotBlank()) url = runCatching { spotifyCanvas(c, title, artist) }.getOrNull()?.takeIf { it !in skip }
        // nothing came back (offline, or the service did not answer): the address known before stays
        if (url == null && oldUrl != null && oldUrl !in skip) return local(c, oldUrl)
        cache.edit().putString(k, "${System.currentTimeMillis()}|${url.orEmpty()}").apply()
        return local(c, url)
    }

    /** The short clip kept on the phone for the canvas at [url] (the first seconds, no sound). */
    fun clipOf(c: Context, url: String): java.io.File = java.io.File(com.umutk.pulse.BigFiles.dir(c, "canvas_clips").apply { mkdirs() }, Integer.toHexString(url.hashCode()) + "_" + url.length + ".mp4")
    /** A canvas that hardly moves is kept as one picture instead of a video (less data, less room). */
    fun stillOf(c: Context, url: String): java.io.File = java.io.File(clipOf(c, url).path.removeSuffix(".mp4") + ".jpg")
    /** The canvas to play: its picture or clip on the phone when it has one, else the address. */
    private fun local(c: Context, url: String?): String? = url?.let { u -> stillOf(c, u).takeIf { it.length() > 0 }?.let { Uri.fromFile(it).toString() } ?: clipOf(c, u).takeIf { it.length() > 0 }?.let { Uri.fromFile(it).toString() } ?: u }

    /**
     * Looks at the kept clip: when its frames barely differ (a colour drifting a little), one frame is kept as a picture and the clip is removed.
     * Blocking; returns true when the clip became a picture.
     */
    fun stillIfStatic(c: Context, url: String): Boolean {
        val f = clipOf(c, url); if (f.length() == 0L) return false
        val r = android.media.MediaMetadataRetriever()
        return runCatching {
            r.setDataSource(f.path)
            val dur = (r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 3000L).coerceAtLeast(500L)
            val small = (0..5).mapNotNull { i -> r.getFrameAtTime(dur * 1000L * i / 6, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { b -> android.graphics.Bitmap.createScaledBitmap(b, 24, 24, true).also { if (it !== b) b.recycle() } } }
            if (small.size < 3) return@runCatching false
            // the largest mean difference between the first frame and any later one, per channel, out of 255
            val px = { b: android.graphics.Bitmap -> IntArray(24 * 24).also { b.getPixels(it, 0, 24, 0, 0, 24, 24) } }
            val a0 = px(small[0])
            val diff = small.drop(1).maxOf { b -> val a = px(b); var s = 0L; for (i in a.indices) { val p = a0[i]; val q = a[i]; s += kotlin.math.abs((p shr 16 and 255) - (q shr 16 and 255)) + kotlin.math.abs((p shr 8 and 255) - (q shr 8 and 255)) + kotlin.math.abs((p and 255) - (q and 255)) }; s / (a.size * 3.0) }
            small.forEach { it.recycle() }
            if (diff > 7.0) return@runCatching false
            val frame = r.getFrameAtTime(dur * 500L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: return@runCatching false
            val out = stillOf(c, url); val tmp = java.io.File(out.path + ".part")
            tmp.outputStream().use { frame.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, it) }; frame.recycle()
            if (tmp.length() > 0 && tmp.renameTo(out)) { f.delete(); true } else { tmp.delete(); false }
        }.getOrDefault(false).also { runCatching { r.release() } }
    }

    private val saving = java.util.Collections.synchronizedSet(HashSet<String>())
    /**
     * Keeps the first three seconds of the canvas at [url] on the phone (H.264, no sound, about a few hundred KB), so it plays from there next time,
     * with no data and offline. Runs once per address; must be called on the main thread (the converter's own thread).
     */
    @OptIn(UnstableApi::class)
    fun saveClip(c: Context, url: String) {
        if (!url.startsWith("http")) return
        val f = clipOf(c, url)
        if (f.length() > 0 || stillOf(c, url).length() > 0 || !saving.add(url)) return
        val tmp = java.io.File(f.path + ".part").apply { delete() }
        runCatching {
            val item = MediaItem.Builder().setUri(url)
                .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setEndPositionMs(3000).build()).build()
            val edited = androidx.media3.transformer.EditedMediaItem.Builder(item).setRemoveAudio(true).build()
            androidx.media3.transformer.Transformer.Builder(c.applicationContext).setVideoMimeType(androidx.media3.common.MimeTypes.VIDEO_H264)
                .addListener(object : androidx.media3.transformer.Transformer.Listener {
                    override fun onCompleted(composition: androidx.media3.transformer.Composition, exportResult: androidx.media3.transformer.ExportResult) {
                        if (tmp.length() > 0) tmp.renameTo(f) else tmp.delete(); saving.remove(url)
                        if (f.length() > 0) Thread { if (stillIfStatic(c.applicationContext, url)) version.intValue++ }.start()
                    }
                    override fun onError(composition: androidx.media3.transformer.Composition, exportResult: androidx.media3.transformer.ExportResult, exportException: androidx.media3.transformer.ExportException) {
                        tmp.delete(); saving.remove(url)
                    }
                }).build().start(edited, tmp.path)
        }.onFailure { tmp.delete(); saving.remove(url) }
    }

    // ---------------- Apple Music ----------------
    private const val WEB_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36"
    @Volatile private var appleTok: String? = null
    @Volatile private var appleTokUntil = 0L
    @Volatile private var appleRetryAt = 0L

    private fun webGet(url: String, headers: Map<String, String> = emptyMap()): Pair<Int, String?> = runCatching {
        val b = Request.Builder().url(url).header("User-Agent", WEB_UA); headers.forEach { (k, v) -> b.header(k, v) }
        http.newCall(b.build()).execute().use { r -> r.code to (if (r.isSuccessful) r.body?.string() else null) }
    }.getOrDefault(-1 to null)

    private fun jwtPart(jwt: String, i: Int) = runCatching { String(android.util.Base64.decode(jwt.split(".")[i], android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING)) }.getOrDefault("")

    /** The anonymous token of Apple's web player, read out of its own script (it changes every few weeks). */
    @Synchronized private fun appleToken(): String? {
        val now = System.currentTimeMillis()
        appleTok?.let { if (now < appleTokUntil - 60_000) return it }
        if (now < appleRetryAt) return null
        val html = webGet("https://music.apple.com/us/browse").second.orEmpty()
        for (path in Regex("""/assets/index(?:-legacy)?[~-][A-Za-z0-9_-]+\.js""").findAll(html).map { it.value }.distinct()) {
            val js = webGet("https://music.apple.com$path").second ?: continue
            val c = Regex("""ey[A-Za-z0-9_-]+\.ey[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+""").findAll(js).map { it.value }.distinct()
                .mapNotNull { j -> Regex("\"exp\"\\s*:\\s*(\\d+)").find(jwtPart(j, 1))?.groupValues?.get(1)?.toLongOrNull()?.let { j to it * 1000 } }.filter { it.second > now }.toList()
            val pick = c.firstOrNull { jwtPart(it.first, 0).contains("WebPlayKid") || jwtPart(it.first, 1).contains("AMPWebPlay") } ?: c.firstOrNull() ?: continue
            appleTok = pick.first; appleTokUntil = pick.second
            return pick.first
        }
        appleRetryAt = now + 30 * 60_000L
        return null
    }

    private fun motion(v: JSONObject?): String? {
        if (v == null) return null
        fun link(k: String) = v.optJSONObject(k)?.let { a -> listOf("video", "videoUrl", "hlsUrl", "url").map { a.optString(it) }.firstOrNull { it.startsWith("http") } }
        // the tall one fills a phone's page; the square one is the cover itself moving
        return link("motionDetailTall") ?: link("motionTallVideo3x4") ?: link("motionDetailSquare") ?: link("motionSquareVideo1x1") ?: link("motionDetailRaw")
    }

    private fun appleMotion(title: String, artist: String, album: String?, skip: Set<String> = emptySet()): String? {
        appleToken()?.let { tok ->
            val sf = java.util.Locale.getDefault().country.takeIf { it.length == 2 }?.lowercase() ?: "us"
            val term = URLEncoder.encode(buildString { if (!title.contains(artist, true)) append(artist).append(' '); append(title); if (!album.isNullOrBlank() && !title.contains(album, true)) append(' ').append(album) }, "UTF-8")
            val h = mapOf("Authorization" to "Bearer $tok", "Origin" to "https://music.apple.com", "Referer" to "https://music.apple.com/")
            val (code, body) = webGet("https://amp-api.music.apple.com/v1/catalog/$sf/search?term=$term&types=songs&limit=10&extend=editorialVideo&include=albums", h)
            if (code == 401) synchronized(this) { appleTok = null; appleTokUntil = 0 }
            val songs = body?.let { runCatching { JSONObject(it).optJSONObject("results")?.optJSONObject("songs")?.optJSONArray("data") }.getOrNull() }
            if (songs != null) for (i in 0 until songs.length()) {
                val song = songs.optJSONObject(i) ?: continue
                val at = song.optJSONObject("attributes") ?: continue
                val an = at.optString("artistName"); val sn = at.optString("name")
                if (!sameArtist(an, artist)) continue
                if (!sameName(sn, title)) continue
                motion(at.optJSONObject("editorialVideo"))?.takeIf { it !in skip }?.let { return it }
                val albumId = song.optJSONObject("relationships")?.optJSONObject("albums")?.optJSONArray("data")?.optJSONObject(0)?.optString("id")?.takeIf { it.isNotBlank() } ?: continue
                val ab = webGet("https://amp-api.music.apple.com/v1/catalog/$sf/albums/$albumId?extend=editorialVideo", h).second ?: continue
                motion(runCatching { JSONObject(ab).optJSONArray("data")?.optJSONObject(0)?.optJSONObject("attributes")?.optJSONObject("editorialVideo") }.getOrNull())?.takeIf { it !in skip }?.let { return it }
            }
        }
        // no token: the album's page carries the same video address
        // the song itself is looked up (its own name and artist must match), then its album's page
        val term = URLEncoder.encode("$artist $title", "UTF-8")
        val js = get("https://itunes.apple.com/search?term=$term&entity=song&limit=10") ?: return null
        val res = JSONObject(js).optJSONArray("results") ?: return null
        for (i in 0 until res.length()) {
            val o = res.optJSONObject(i) ?: continue
            if (!sameArtist(o.optString("artistName"), artist) || !sameName(o.optString("trackName"), title)) continue
            val page = o.optString("collectionViewUrl").substringBefore('?').ifBlank { continue }
            val html = get(page) ?: continue
            val m = Regex("""https://mvod\.itunes\.apple\.com/[^"'\s\\]+?\.m3u8""").findAll(html).map { it.value }.toList()
            m.firstOrNull { it !in skip }?.let { return it }
        }
        return null
    }

    // ---------------- Spotify ----------------
    /** The web player's access token for the signed-in person, read from a hidden web player page (its own requests carry it). Cached ~50 min. Blocking (not on the main thread). */
    @Volatile private var clientTok: String? = null
    @Volatile private var failedDc: String? = null
    @Volatile private var failedAt = 0L
    private fun clientToken(c: Context): String? = clientTok ?: sp(c).getString("ctok", null)

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    fun spotifyToken(c: Context): String? {
        val dc = spDc(c).ifBlank { return null }
        val p = sp(c)
        p.getString("tok", null)?.let { t -> if (System.currentTimeMillis() - p.getLong("tok_at", 0) < 50 * 60_000L) return t }
        // the whole web player is loaded to get a token: after a failure it is not loaded again for every song, only after ten minutes (or a new sign-in)
        if (dc == failedDc && android.os.SystemClock.elapsedRealtime() - failedAt < 600_000L) return null
        if (Looper.myLooper() == Looper.getMainLooper()) return null
        var token: String? = null
        val done = CountDownLatch(1)
        val main = Handler(Looper.getMainLooper())
        var web: WebView? = null
        main.post {
            runCatching {
                CookieManager.getInstance().setCookie("https://open.spotify.com", "sp_dc=$dc; Domain=.spotify.com; Path=/; Secure")
                val w = WebView(c.applicationContext); web = w
                w.settings.javaScriptEnabled = true; w.settings.domStorageEnabled = true; w.settings.userAgentString = UA
                w.addJavascriptInterface(object {
                    @JavascriptInterface fun tok(t: String) { if (token == null && t.length > 40) { token = t; if (clientTok != null) done.countDown() else main.postDelayed({ done.countDown() }, 4000) } }
                    @JavascriptInterface fun ct(t: String) { if (t.length > 20) { clientTok = t; p.edit().putString("ctok", t).apply(); if (token != null) done.countDown() } }
                }, "PulseTok")
                val hook = """
                    (function(){ if (window.__pt) return; window.__pt = 1;
                      function take(h){ try { var a = h && (h.authorization || h.Authorization || (h.get && (h.get('authorization')))); if (a && a.indexOf('Bearer ') == 0) PulseTok.tok(a.substring(7));
                        var ct = h && (h['client-token'] || h['Client-Token'] || (h.get && h.get('client-token'))); if (ct) PulseTok.ct(ct); } catch(e){} }
                      var f = window.fetch; window.fetch = function(u, o){ try { take(o && o.headers); if (u && u.headers) take(u.headers); } catch(e){}
                        var r = f.apply(this, arguments); try { var s = (typeof u == 'string') ? u : (u && u.url); if (s && s.indexOf('/api/token') >= 0) r.then(function(x){ x.clone().json().then(function(j){ if (j.accessToken) PulseTok.tok(j.accessToken); }); }); } catch(e){} return r; };
                      var sh = XMLHttpRequest.prototype.setRequestHeader; XMLHttpRequest.prototype.setRequestHeader = function(k, v){ if (k && k.toLowerCase() == 'authorization' && v && v.indexOf('Bearer ') == 0) PulseTok.tok(v.substring(7)); if (k && k.toLowerCase() == 'client-token' && v) PulseTok.ct(v); return sh.apply(this, arguments); };
                    })();
                """.trimIndent()
                if (androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.DOCUMENT_START_SCRIPT))
                    androidx.webkit.WebViewCompat.addDocumentStartJavaScript(w, hook, setOf("https://open.spotify.com"))
                w.webViewClient = object : WebViewClient() { override fun onPageStarted(v: WebView, u: String?, f: android.graphics.Bitmap?) { v.evaluateJavascript(hook, null) } }
                w.loadUrl("https://open.spotify.com/")
            }.onFailure { done.countDown() }
        }
        done.await(25, TimeUnit.SECONDS)
        main.post { runCatching { web?.stopLoading(); web?.destroy() } }
        token?.let { p.edit().putString("tok", it).putLong("tok_at", System.currentTimeMillis()).apply() }
        if (token == null) { failedDc = dc; failedAt = android.os.SystemClock.elapsedRealtime() } else failedDc = null
        return token
    }

    /** The Spotify id of the song, by search. */
    fun spotifyTrackId(tok: String, title: String, artist: String, strict: Boolean = false): String? {
        val q = URLEncoder.encode("track:$title artist:$artist", "UTF-8")
        val js = get("https://api.spotify.com/v1/search?type=track&limit=5&q=$q", tok) ?: return null
        val items = JSONObject(js).optJSONObject("tracks")?.optJSONArray("items") ?: return null
        for (i in 0 until items.length()) {
            val o = items.optJSONObject(i) ?: continue
            val a = o.optJSONArray("artists")?.optJSONObject(0)?.optString("name").orEmpty()
            // for a canvas the song must be this one: its own name and one of its artists (no nearest guess)
            if (strict) {
                val arts = o.optJSONArray("artists")?.let { ar -> (0 until ar.length()).map { ar.optJSONObject(it)?.optString("name").orEmpty() } } ?: listOf(a)
                if (sameName(o.optString("name"), title) && arts.any { sameArtist(it, artist) }) return o.optString("id")
                continue
            }
            if (a.contains(artist.trim(), true) || artist.contains(a, true) || artist.isBlank()) return o.optString("id")
        }
        if (strict) return null
        return items.optJSONObject(0)?.optString("id")
    }

    private const val CANVAS_HASH = "575138ab27cd5c1b3e54da54d0a7cc8d85485402de26340c2145f0f6bb5e7a9f"
    @Volatile private var liveHash: String? = null
    @Volatile private var hashAt = 0L

    /** The web player's current hash of its "canvas" query, read from its scripts (a rebuild changes it); the last known one otherwise. */
    private fun canvasHash(force: Boolean = false): String {
        val now = System.currentTimeMillis()
        if (!force && hashAt != 0L && now - hashAt < (if (liveHash != null) 12 * 3_600_000L else 30 * 60_000L)) return liveHash ?: CANVAS_HASH
        hashAt = now
        val html = get("https://open.spotify.com/").orEmpty()
        for (u in Regex("""https://open\.spotifycdn\.com/cdn/build/web-player/[A-Za-z0-9._~-]+\.js""").findAll(html).map { it.value }.distinct().take(8)) {
            val js = get(u) ?: continue
            Regex("""["'](\w+)["']\s*,\s*["']query["']\s*,\s*["']([0-9a-f]{64})["']""").findAll(js).firstOrNull { it.groupValues[1] == "canvas" }?.let { liveHash = it.groupValues[2]; return it.groupValues[2] }
        }
        return liveHash ?: CANVAS_HASH
    }

    private fun spotifyCanvas(c: Context, title: String, artist: String): String? {
        val tok = spotifyToken(c) ?: return null
        if (artist.isBlank()) return null
        val id = spotifyTrackId(tok, title, artist, strict = true) ?: return null
        val uri = "spotify:track:$id"
        val ct = clientToken(c)
        // the way today's web player asks: the "canvas" query of Pathfinder
        fun ask(hash: String): Pair<String?, Boolean> {
            val body = JSONObject().put("operationName", "canvas").put("variables", JSONObject().put("trackUri", uri))
                .put("extensions", JSONObject().put("persistedQuery", JSONObject().put("version", 1).put("sha256Hash", hash))).toString()
            val b = Request.Builder().url("https://api-partner.spotify.com/pathfinder/v2/query").header("Authorization", "Bearer $tok").header("App-Platform", "WebPlayer")
                .header("Accept", "application/json").header("User-Agent", WEB_UA).post(body.toByteArray().toRequestBody("application/json".toMediaType()))
            ct?.let { b.header("Client-Token", it) }
            val txt = runCatching { http.newCall(b.build()).execute().use { it.body?.string() } }.getOrNull() ?: return null to false
            val root = runCatching { JSONObject(txt) }.getOrNull() ?: return null to false
            val stale = root.optJSONArray("errors")?.toString()?.contains("PersistedQueryNotFound") == true
            val url = root.optJSONObject("data")?.optJSONObject("trackUnion")?.optJSONObject("canvas")?.optString("url")
            return url?.takeIf { it.startsWith("https://") && Regex("""\.mp4(?:[?#]|$)""", RegexOption.IGNORE_CASE).containsMatchIn(it) } to stale
        }
        val (u1, stale) = ask(canvasHash())
        u1?.let { return it }
        if (stale) ask(canvasHash(force = true)).first?.let { return it }
        // the older route: canvaz-cache takes a protobuf (EntityCanvazRequest { entities = 1 { entity_uri = 1 } }) and answers a phone client
        val ub = uri.toByteArray()
        val inner = byteArrayOf(0x0A, ub.size.toByte()) + ub
        val pb = byteArrayOf(0x0A, inner.size.toByte()) + inner
        val req = Request.Builder().url("https://spclient.wg.spotify.com/canvaz-cache/v0/canvases")
            .header("Authorization", "Bearer $tok").header("Accept", "application/protobuf").header("Accept-Language", "en")
            .header("User-Agent", "Spotify/9.0.34.593 iOS/18.4 (iPhone15,3)").apply { ct?.let { header("Client-Token", it) } }
            .post(pb.toRequestBody("application/x-protobuf".toMediaType())).build()
        val bytes = runCatching { http.newCall(req).execute().use { r -> if (r.isSuccessful) r.body?.bytes() else null } }.getOrNull() ?: return null
        val str = String(bytes, Charsets.ISO_8859_1)
        return Regex("""https://[^"'\s\x00-\x1F]+\.cnvs\.mp4""").find(str)?.value ?: Regex("""https://canvaz\.scdn\.co/[A-Za-z0-9/_\-.]+\.mp4""").find(str)?.value
    }

    /**
     * The song on Spotify itself: played on the account's active Spotify device (Premium, through the Web API) and else opened in the Spotify app, or its web page.
     * Blocking. True when something was started.
     */
    fun playOnSpotify(c: Context, title: String, artist: String): Boolean {
        val tok = spotifyToken(c)
        val id = tok?.let { spotifyTrackId(it, title, artist) }
        if (tok != null && id != null) {
            val req = Request.Builder().url("https://api.spotify.com/v1/me/player/play").header("Authorization", "Bearer $tok")
                .put("{\"uris\":[\"spotify:track:$id\"]}".toRequestBody("application/json".toMediaType())).build()
            if (runCatching { http.newCall(req).execute().use { it.code in 200..204 } }.getOrDefault(false)) return true
        }
        val uri = if (id != null) "spotify:track:$id" else "spotify:search:" + Uri.encode("$artist $title")
        val i = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(uri)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { c.startActivity(i); true }.getOrElse {
            runCatching { c.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(if (id != null) "https://open.spotify.com/track/$id" else "https://open.spotify.com/search/" + Uri.encode("$artist $title"))).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
        }
    }

    /** Spotify's time-synced lyrics for the song (same token), as (time ms, line) pairs; null when there are none. Blocking. */
    /** The signed-in account's playlists (id, name, track count); BitChord-style Spotify library. Blocking. */
    /** The web-player token (cookie login), else the official OAuth login's token: either one reads the playlists. Blocking. */
    private fun anyToken(c: Context): String? = spotifyToken(c) ?: runCatching { kotlinx.coroutines.runBlocking { com.umutk.pulse.extras.spotify.SpotifyAuth.token(c) } }.getOrNull()

    fun spotifyPlaylists(c: Context): List<Triple<String, String, Int>> {
        val tok = anyToken(c) ?: return emptyList()
        val out = ArrayList<Triple<String, String, Int>>()
        var url: String? = "https://api.spotify.com/v1/me/playlists?limit=50"
        var guard = 0
        while (url != null && guard++ < 6) {
            val j = get(url, tok)?.let { runCatching { JSONObject(it) }.getOrNull() } ?: break
            val items = j.optJSONArray("items") ?: break
            for (i in 0 until items.length()) items.optJSONObject(i)?.let { o ->
                out += Triple(o.optString("id"), o.optString("name"), o.optJSONObject("tracks")?.optInt("total") ?: o.optJSONObject("items")?.optInt("total") ?: 0)
            }
            url = j.optString("next").takeIf { it.startsWith("http") }
        }
        return out
    }

    /** The songs (title, artist) of a playlist: an id or an open.spotify.com/playlist link. Liked songs with "liked". Blocking. */
    fun spotifyPlaylistTracks(c: Context, idOrLink: String): List<Pair<String, String>> {
        val tok = anyToken(c) ?: return emptyList()
        val id = Regex("playlist[/:]([A-Za-z0-9]+)").find(idOrLink)?.groupValues?.get(1) ?: idOrLink.trim()
        val out = ArrayList<Pair<String, String>>()
        // Spotify renamed the playlist's /tracks to /items: the new path first, the old one when it answers nothing
        var url: String? = if (id == "liked") "https://api.spotify.com/v1/me/tracks?limit=50" else "https://api.spotify.com/v1/playlists/$id/items?limit=100&additional_types=track"
        if (id != "liked" && get(url!!, tok) == null) url = "https://api.spotify.com/v1/playlists/$id/tracks?limit=100"
        var guard = 0
        while (url != null && guard++ < 30) {
            val j = get(url, tok)?.let { runCatching { JSONObject(it) }.getOrNull() } ?: break
            val items = j.optJSONArray("items") ?: break
            for (i in 0 until items.length()) {
                val t = items.optJSONObject(i)?.let { it.optJSONObject("track") ?: it.optJSONObject("item") } ?: continue
                val a = t.optJSONArray("artists")?.optJSONObject(0)?.optString("name").orEmpty()
                out += t.optString("name") to a
            }
            url = j.optString("next").takeIf { it.startsWith("http") }
        }
        return out
    }

    private fun norm(s: String) = s.lowercase().replace(Regex("\\(.*?\\)|\\[.*?]| - .*|feat\\..*|[^\\p{L}\\p{N} ]"), " ").replace(Regex("\\s+"), " ").trim()

    /** The songs of the phone that match [songs] (title, and the artist when both have one), in the playlist's order. */
    fun matchLocal(songs: List<Pair<String, String>>, library: List<Track>): List<Track> {
        val byTitle = library.groupBy { norm(it.title ?: it.path.substringAfterLast('/').substringBeforeLast('.')) }
        return songs.mapNotNull { (t, a) ->
            val hits = byTitle[norm(t)] ?: return@mapNotNull null
            hits.firstOrNull { h -> val ha = norm(h.artist.orEmpty()); ha.isNotEmpty() && (ha.contains(norm(a)) || norm(a).contains(ha)) } ?: hits.first()
        }
    }

    fun spotifyLyrics(c: Context, title: String, artist: String): List<Pair<Long, String>>? {
        if (spDc(c).isBlank()) return null
        val tok = spotifyToken(c) ?: return null
        val id = spotifyTrackId(tok, title, artist, strict = true) ?: return null
        val js = get("https://spclient.wg.spotify.com/color-lyrics/v2/track/$id?format=json&vocalRemoval=false&market=from_token", tok) ?: return null
        val lines = JSONObject(js).optJSONObject("lyrics")?.optJSONArray("lines") ?: return null
        val out = (0 until lines.length()).mapNotNull { i -> lines.optJSONObject(i)?.let { it.optString("startTimeMs").toLongOrNull()?.let { t -> t to it.optString("words").replace("♪", "").trim() } } }
        return out.takeIf { it.size > 2 }
    }
}

/** The song's moving art (Spotify Canvas or Apple Music motion art), silent and looping, filling the page behind the player and dimmed. Nothing when the song has none. */
@OptIn(UnstableApi::class)
@Composable
fun ArtCanvasLayer(u: String, playing: Boolean, modifier: Modifier = Modifier, dim: Boolean = true, fade: Boolean = false) {
    val ctx = LocalContext.current
    // a canvas kept as a picture: shown still, drifting very slowly while the song plays
    if (u.endsWith(".jpg")) {
        val bmp by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, u) { value = withContext(Dispatchers.IO) { runCatching { android.graphics.BitmapFactory.decodeFile(Uri.parse(u).path)?.asImageBitmap() }.getOrNull() } }
        val tr = androidx.compose.animation.core.rememberInfiniteTransition(label = "still")
        val z by tr.animateFloat(1f, 1.08f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(14000), androidx.compose.animation.core.RepeatMode.Reverse), label = "z")
        Box(modifier.fillMaxSize().then(if (fade) Modifier.canvasFade() else Modifier)) {
            bmp?.let { androidx.compose.foundation.Image(it, null, Modifier.fillMaxSize().graphicsLayer { val k = if (playing) z else 1f; scaleX = k; scaleY = k }, contentScale = androidx.compose.ui.layout.ContentScale.Crop) }
            if (dim) Box(Modifier.fillMaxSize().background(CANVAS_SHADE))
        }
        return
    }
    val player = remember(ctx) { ExoPlayer.Builder(ctx).build().apply { volume = 0f; repeatMode = Player.REPEAT_MODE_ONE } }
    DisposableEffect(player) { onDispose { player.release() } }
    val seen = com.umutk.pulse.rememberVisible()
    LaunchedEffect(u) {
        player.stop(); player.setMediaItem(MediaItem.fromUri(u)); player.prepare(); player.playWhenReady = playing && seen
        // a canvas from the web is kept as a short clip after a moment, and the next time it plays from the phone
        if (u.startsWith("http")) { kotlinx.coroutines.delay(1500); ArtCanvas.saveClip(ctx, u) }
    }
    // off the screen nothing is decoded (the clip used to loop on with the screen off, two threads busy all the time)
    LaunchedEffect(playing, seen) { player.playWhenReady = playing && seen }
    // a TextureView, not PlayerView's SurfaceView: a surface ignores the page's rounded sheet corners, its fade and its alpha
    val vs = remember { mutableStateOf(androidx.media3.common.VideoSize.UNKNOWN) }
    DisposableEffect(player) {
        val l = object : Player.Listener { override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) { vs.value = videoSize } }
        player.addListener(l); onDispose { player.removeListener(l) }
    }
    Box(modifier.fillMaxSize().then(if (fade) Modifier.canvasFade() else Modifier)) {
        AndroidView({ c -> android.view.TextureView(c).also { v -> player.setVideoTextureView(v); v.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> cropZoom(v, vs.value) } } },
            Modifier.fillMaxSize(), update = { v -> cropZoom(v, vs.value) })
        if (dim) Box(Modifier.fillMaxSize().background(CANVAS_SHADE))
    }
}

/** Fills the view with the video and crops the rest (zoom), keeping the video's own shape. */
internal fun cropZoom(v: android.view.TextureView, z: androidx.media3.common.VideoSize) {
    val w = v.width.toFloat(); val h = v.height.toFloat()
    if (w <= 0f || h <= 0f || z.width <= 0 || z.height <= 0) return
    val vw = z.width * z.pixelWidthHeightRatio; val vh = z.height.toFloat()
    val k = maxOf(w / vw, h / vh)
    v.setTransform(android.graphics.Matrix().apply { setScale(vw * k / w, vh * k / h, w / 2f, h / 2f) })
}

/** Blended: the canvas is whole at the top and fades out toward the bottom, into the blurred cover under it. */
fun Modifier.canvasFade(): Modifier = this.graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color.Black, .5f to Color.Black, .82f to Color.Transparent), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
    }

/** The art video of the song (Apple first, then Spotify), read in the background; null while unknown or when there is none. */
@Composable
fun rememberArtCanvas(title: String?, artist: String?, album: String?, path: String? = null, evenOff: Boolean = false): String? {
    val ctx = LocalContext.current
    val v = ArtCanvas.version.intValue
    val url by produceState<String?>(null, title, artist, v) { value = null; val t = title?.takeIf { it.isNotBlank() } ?: return@produceState; value = withContext(Dispatchers.IO) { ArtCanvas.find(ctx, t, artist.orEmpty(), album) } }
    if (evenOff) return url
    // canvas turned off (everywhere), or removed for this song in the ⋮ Canvas pane: the cover stays
    if (!MusicSettings.videoCanvas(ctx)) return null
    if (VideoCanvas.version.intValue.let { VideoCanvas.removed(ctx, path) }) return null
    return url
}

/**
 * Signing in to Spotify, three ways: (1) the sign-in page inside Pulse, whose sp_dc cookie is picked up by itself as soon as it is there
 * (checked every second, as Spotify moves on without loading a new page); (2) the cookie pasted, with the steps to copy it from a browser;
 * (3) the browser, then the cookie pasted. A cookie is checked against Spotify before it counts: "connected" only when a token comes back.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SpotifyLoginDialog(onDone: (String?) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var page by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("menu") } // menu, web, help
    var typed by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    var state by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") } // "", checking, fail
    val green = Color(0xFF1DB954)
    fun fromClip(): String? = runCatching {
        val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val t = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty().trim()
        Regex("""sp_dc=([^;\s]+)""").find(t)?.groupValues?.get(1) ?: t.takeIf { it.length in 80..400 && !it.contains(' ') && !it.contains('/') }
    }.getOrNull()
    // a cookie that Spotify turned down: never taken again while this window is open (it was taken from the jar over and over)
    var rejected by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    // a cookie found: tried against Spotify first; only a working one closes the window. [quiet]: a check made by itself on opening,
    // whose failure clears the dead session without a red message (the person has not done anything yet)
    fun tryCookie(v0: String, quiet: Boolean = false) {
        val v = v0.trim().removePrefix("sp_dc=").trim()
        if (v.isEmpty() || state == "checking" || v == rejected) return
        state = "checking"
        scope.launch {
            val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                ArtCanvas.setSpDc(ctx, v)
                runCatching { ArtCanvas.spotifyToken(ctx) }.getOrNull() != null
            }
            if (ok) { state = ""; onDone(v) }
            else {
                rejected = v
                // the dead cookie leaves the jar and the settings, so the sign-in page opens on a clean sign-in, not on the old session
                ArtCanvas.forgetBadSignIn(ctx)
                state = if (quiet) "" else "fail"; if (!quiet) typed = v; page = "menu"
            }
        }
    }
    fun cookieNow(): String? {
        val cm = CookieManager.getInstance()
        val ck = listOf("https://open.spotify.com", "https://accounts.spotify.com", "https://www.spotify.com").joinToString(";") { cm.getCookie(it).orEmpty() }
        return Regex("""sp_dc=([^;\s]+)""").find(ck)?.groupValues?.get(1)
    }
    // the in-app page: the cookie is looked for every second while it is open
    LaunchedEffect(page) {
        if (page != "web") return@LaunchedEffect
        while (page == "web") { cookieNow()?.let { tryCookie(it); return@LaunchedEffect }; kotlinx.coroutines.delay(1000) }
    }
    // a Spotify session the app already holds (signed in in Pulse's browser or on the sign-in screen): taken as it is, no second sign-in
    val start = androidx.compose.runtime.remember { ArtCanvas.spDc(ctx) }
    fun takeSession(quiet: Boolean = false): Boolean {
        val v = (cookieNow() ?: ArtCanvas.spDc(ctx).takeIf { it.isNotBlank() && it != start })?.takeIf { it != rejected } ?: return false
        // checked against Spotify like any other cookie: a session that only looks signed in closed the window and the sign-in came back
        tryCookie(v, quiet = quiet); return true
    }
    LaunchedEffect(Unit) { takeSession(quiet = true) }
    // back from the sign-in screen or the browser: the session (or a copied cookie) is taken at once
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(owner) {
        // the first resume comes as the window opens (the check on opening covers it); later ones are the way back from the sign-in screen
        var first = true
        val o = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e != androidx.lifecycle.Lifecycle.Event.ON_RESUME) return@LifecycleEventObserver
            if (first) { first = false; return@LifecycleEventObserver }
            if (page == "menu" && state != "checking" && !takeSession()) fromClip()?.takeIf { it != rejected }?.let { typed = it; tryCookie(it) }
        }
        owner.lifecycle.addObserver(o); onDispose { owner.lifecycle.removeObserver(o) }
    }
    androidx.activity.compose.BackHandler(enabled = page != "menu") { page = "menu" }
    androidx.compose.ui.window.Dialog(onDismissRequest = { onDone(null) }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            when (page) {
                "web" -> androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
                    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().background(Color(0xFF121212)).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clickable { page = "menu" }, contentAlignment = Alignment.Center) { com.umutk.pulse.PIcon("back", Color.White, 20.dp) }
                        androidx.compose.material3.Text(if (state == "checking") tr("Connecting…", "Bağlanıyor…") else tr("Sign in with e-mail and password", "E-posta ve şifre ile giriş yap"), color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(start = 4.dp))
                        if (state == "checking") androidx.compose.material3.CircularProgressIndicator(Modifier.size(20.dp), color = green, strokeWidth = 2.dp)
                    }
                    AndroidView({ c ->
                        CookieManager.getInstance().setAcceptCookie(true)
                        WebView(c).apply {
                            settings.javaScriptEnabled = true; settings.domStorageEnabled = true
                            // the WebView marks ("; wv", "Version/4.0") make Spotify serve an empty page
                            settings.userAgentString = settings.userAgentString.replace("; wv", "").replace(Regex("""Version/[\d.]+ """), "")
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(v: WebView, u: String?) { CookieManager.getInstance().flush(); cookieNow()?.let { tryCookie(it) } }
                                override fun doUpdateVisitedHistory(v: WebView, u: String?, r: Boolean) { cookieNow()?.let { tryCookie(it) } }
                            }
                            loadUrl("https://accounts.spotify.com/login?continue=https%3A%2F%2Fopen.spotify.com%2F")
                        }
                    }, Modifier.fillMaxWidth().weight(1f))
                }
                "help" -> androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(22.dp)) {
                    androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clickable { page = "menu" }, contentAlignment = Alignment.Center) { com.umutk.pulse.PIcon("back", Color.White, 20.dp) }
                        androidx.compose.material3.Text(tr("Getting the sp_dc cookie", "sp_dc çerezini alma"), color = Color.White, fontSize = 20.sp, modifier = Modifier.padding(start = 6.dp))
                    }
                    @Composable fun step(n: String, t: String) = androidx.compose.foundation.layout.Row(Modifier.padding(top = 14.dp)) {
                        Box(Modifier.size(26.dp).clip(androidx.compose.foundation.shape.CircleShape).background(green), contentAlignment = Alignment.Center) { androidx.compose.material3.Text(n, color = Color.Black, fontSize = 13.sp) }
                        androidx.compose.material3.Text(t, color = Color.White.copy(alpha = .85f), fontSize = 14.sp, modifier = Modifier.padding(start = 12.dp))
                    }
                    androidx.compose.material3.Text(tr("On a computer (Chrome, Edge or Firefox)", "Bilgisayarda (Chrome, Edge ya da Firefox)"), color = green, fontSize = 15.sp, modifier = Modifier.padding(top = 18.dp))
                    step("1", tr("Open open.spotify.com and sign in.", "open.spotify.com'u aç ve giriş yap."))
                    step("2", tr("Press F12 (or Ctrl+Shift+I) to open the developer tools.", "Geliştirici araçlarını açmak için F12'ye (ya da Ctrl+Shift+I) bas."))
                    step("3", tr("Chrome/Edge: Application tab → Storage → Cookies → https://open.spotify.com. Firefox: Storage tab → Cookies.", "Chrome/Edge: Application (Uygulama) sekmesi → Storage → Cookies → https://open.spotify.com. Firefox: Storage (Depolama) sekmesi → Cookies."))
                    step("4", tr("Find the row named sp_dc and copy its Value (a long text, about 150 characters).", "sp_dc adlı satırı bul ve Value (Değer) kısmını kopyala (yaklaşık 150 karakterlik uzun bir yazı)."))
                    step("5", tr("Send it to the phone (e-mail, notes, Phone Link …), copy it there and come back: Pulse takes it from the clipboard by itself, or paste it into the box.", "Telefona gönder (e-posta, not, Phone Link …), orada kopyala ve geri gel: Pulse panodan kendisi alır, ya da kutuya yapıştır."))
                    androidx.compose.material3.Text(tr("On the phone", "Telefonda"), color = green, fontSize = 15.sp, modifier = Modifier.padding(top = 22.dp))
                    step("1", tr("The easiest: \"Sign in inside Pulse\" on the previous page. The cookie is taken by itself.", "En kolayı: önceki sayfadaki \"Pulse içinde giriş yap\". Çerez kendiliğinden alınır."))
                    step("2", tr("Google, Facebook and Apple sign-in buttons do not work inside apps: use your e-mail (or username) and Spotify password. No password? On the Spotify sign-in page choose \"Log in without password\" and use the code sent to your e-mail.", "Google, Facebook ve Apple ile giriş uygulama içinde çalışmaz: e-posta (ya da kullanıcı adı) ve Spotify şifreni kullan. Şifren yoksa Spotify giriş sayfasında \"Şifresiz giriş yap\" seç ve e-postana gelen kodu kullan."))
                    step("3", tr("A browser with developer tools on Android (Kiwi, Firefox with a cookie add-on) can show the cookie too, then copy sp_dc as above.", "Android'de geliştirici araçlı bir tarayıcı (Kiwi, çerez eklentili Firefox) da çerezi gösterebilir; sonra yukarıdaki gibi sp_dc'yi kopyala."))
                    androidx.compose.material3.Text(tr("The cookie is your Spotify sign-in: keep it to yourself. It stays valid for about a year; signing out of Spotify everywhere ends it.", "Çerez senin Spotify girişindir: kimseyle paylaşma. Yaklaşık bir yıl geçerlidir; Spotify'da her yerden çıkış yapınca biter."), color = Color.White.copy(alpha = .55f), fontSize = 12.sp, modifier = Modifier.padding(top = 22.dp))
                }
                else -> androidx.compose.foundation.layout.Column(Modifier.align(Alignment.Center).fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    com.umutk.pulse.PIcon("music", green, 48.dp)
                    androidx.compose.material3.Text("Spotify", color = Color.White, fontSize = 24.sp, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
                    androidx.compose.material3.Text(
                        when (state) { "checking" -> tr("Connecting…", "Bağlanıyor…"); "fail" -> tr("Signed in, but Spotify did not give a token with this cookie. Sign in again, or copy a fresh sp_dc.", "Giriş yapıldı ama Spotify bu çerezle jeton vermedi. Yeniden giriş yap ya da yeni bir sp_dc kopyala."); else -> tr("Canvas, lyrics and your lists need your Spotify sign-in", "Canvas, sözler ve listelerin için Spotify girişi gerekir") },
                        color = if (state == "fail") Color(0xFFFF8A80) else Color.White.copy(alpha = .6f), fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(bottom = 20.dp))
                    @Composable fun big(icon: String, label: String, fill: Boolean, on: () -> Unit) = androidx.compose.foundation.layout.Row(Modifier.padding(top = 10.dp).fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp)).background(if (fill) green else Color.White.copy(alpha = .12f)).clickable(onClick = on),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
                        com.umutk.pulse.PIcon(icon, if (fill) Color.Black else Color.White, 20.dp)
                        androidx.compose.material3.Text(label, color = if (fill) Color.Black else Color.White, fontSize = 15.sp, modifier = Modifier.padding(start = 8.dp))
                    }
                    big("person", tr("Sign in inside Pulse", "Pulse içinde giriş yap"), true) { state = ""; runCatching { ctx.startActivity(android.content.Intent(ctx, SpotifyLoginActivity::class.java)) } }
                    // the computer version of the sign-in page, on the same screen of its own (a FOSS browser of the phone keeps its cookies to itself, and Pulse's browser froze here)
                    big("globe", tr("Sign in in the browser", "Tarayıcıda giriş yap"), false) { state = ""; runCatching { ctx.startActivity(android.content.Intent(ctx, SpotifyLoginActivity::class.java).putExtra(SpotifyLoginActivity.EXTRA_DESKTOP, true)) } }
                    big("info", tr("How do I get the cookie?", "Çerez nasıl alınır?"), false) { page = "help" }
                    androidx.compose.foundation.text.BasicTextField(typed, { typed = it }, singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp), cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White),
                        modifier = Modifier.padding(top = 22.dp).fillMaxWidth().clip(RoundedCornerShape(25.dp)).background(Color.White.copy(alpha = .1f)).padding(horizontal = 18.dp, vertical = 14.dp),
                        decorationBox = { inner -> Box { if (typed.isEmpty()) androidx.compose.material3.Text(tr("sp_dc cookie", "sp_dc çerezi"), color = Color.White.copy(alpha = .4f), fontSize = 14.sp); inner() } })
                    androidx.compose.foundation.layout.Row(Modifier.padding(top = 14.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = .14f)).clickable { fromClip()?.let { typed = it } }.padding(horizontal = 16.dp, vertical = 10.dp)) { com.umutk.pulse.PIcon("paste", Color.White, 18.dp) }
                        Box(Modifier.clip(RoundedCornerShape(20.dp)).background(if (typed.isNotBlank()) Color.White else Color.White.copy(alpha = .14f)).clickable(enabled = typed.isNotBlank() && state != "checking") { tryCookie(typed) }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            if (state == "checking") androidx.compose.material3.CircularProgressIndicator(Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                            else com.umutk.pulse.PIcon("check", if (typed.isNotBlank()) Color.Black else Color.White, 18.dp)
                        }
                    }
                }
            }
        }
    }
}


/** Opens [url] in the phone's own browser: the default one unless that is Pulse itself, else the first other browser. */
fun openDeviceBrowser(ctx: android.content.Context, url: String) {
    val pm = ctx.packageManager
    val view = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addCategory(android.content.Intent.CATEGORY_BROWSABLE)
    val probe = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://example.com")).addCategory(android.content.Intent.CATEGORY_BROWSABLE)
    val def = runCatching { pm.resolveActivity(probe, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName }.getOrNull()
    val all = runCatching { pm.queryIntentActivities(probe, android.content.pm.PackageManager.MATCH_ALL).map { it.activityInfo.packageName }.distinct() }.getOrDefault(emptyList())
        .filter { it != ctx.packageName && it != "android" }
    val pkg = def?.takeIf { it != ctx.packageName && it != "android" } ?: all.firstOrNull { it == "com.android.chrome" || it == "com.sec.android.app.sbrowser" } ?: all.firstOrNull()
    runCatching { ctx.startActivity(view.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK).also { if (pkg != null) it.setPackage(pkg) }) }
        .onFailure { runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
}

/** The shade over a canvas: light at the top, darker towards the bottom where the title, the bar and the buttons sit, so they read on a bright video too. */
private val CANVAS_SHADE = androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color.Black.copy(alpha = .40f), .35f to Color.Black.copy(alpha = .30f), .6f to Color.Black.copy(alpha = .55f), 1f to Color.Black.copy(alpha = .88f))
