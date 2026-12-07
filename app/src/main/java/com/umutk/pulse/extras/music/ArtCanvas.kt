package com.umutk.pulse.extras.music

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
    val version = androidx.compose.runtime.mutableIntStateOf(0)

    private val http by lazy { OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build() }
    private const val UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"

    private fun get(url: String, auth: String? = null): String? = runCatching {
        val b = Request.Builder().url(url).header("User-Agent", UA)
        auth?.let { b.header("Authorization", "Bearer $it"); b.header("App-Platform", "WebPlayer") }
        http.newCall(b.build()).execute().use { r -> if (r.isSuccessful) r.body?.string() else null }
    }.getOrNull()

    private fun key(title: String, artist: String) = (artist.trim() + "|" + title.trim()).lowercase()

    /** The video for the song: Apple Music's motion art first, then Spotify's canvas (the YouTube video comes after both, in the player). Cached per song (also "none"). Blocking. */
    fun find(c: Context, title: String, artist: String, album: String?): String? {
        if (title.isBlank()) return null
        val k = key(title, artist)
        val cache = c.getSharedPreferences("art_canvas_cache", Context.MODE_PRIVATE)
        cache.getString(k, null)?.let { v -> val (at, u) = v.substringBefore('|') to v.substringAfter('|'); if (System.currentTimeMillis() - (at.toLongOrNull() ?: 0) < 7 * 86_400_000L) return u.ifEmpty { null } }
        var url: String? = null
        if (apple(c)) url = runCatching { appleMotion(title, artist, album) }.getOrNull()
        if (url == null && spotify(c) && spDc(c).isNotBlank()) url = runCatching { spotifyCanvas(c, title, artist) }.getOrNull()
        cache.edit().putString(k, "${System.currentTimeMillis()}|${url.orEmpty()}").apply()
        return url
    }

    // ---------------- Apple Music ----------------
    private fun appleMotion(title: String, artist: String, album: String?): String? {
        val term = URLEncoder.encode("$artist ${album?.takeIf { it.isNotBlank() } ?: title}", "UTF-8")
        val js = get("https://itunes.apple.com/search?term=$term&entity=${if (album.isNullOrBlank()) "song" else "album"}&limit=5") ?: return null
        val res = JSONObject(js).optJSONArray("results") ?: return null
        for (i in 0 until res.length()) {
            val o = res.optJSONObject(i) ?: continue
            if (!o.optString("artistName").contains(artist.trim(), true) && !artist.contains(o.optString("artistName"), true)) continue
            val page = o.optString("collectionViewUrl").substringBefore('?').ifBlank { continue }
            val html = get(page) ?: continue
            val m = Regex("""https://mvod\.itunes\.apple\.com/[^"'\s\\]+?\.m3u8""").findAll(html).map { it.value }.toList()
            // the square one (the cover itself moving) before the tall one
            m.firstOrNull { !it.contains("tall", true) }?.let { return it }
            m.firstOrNull()?.let { return it }
        }
        return null
    }

    // ---------------- Spotify ----------------
    /** The web player's access token for the signed-in person, read from a hidden web player page (its own requests carry it). Cached ~50 min. Blocking (not on the main thread). */
    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    fun spotifyToken(c: Context): String? {
        val dc = spDc(c).ifBlank { return null }
        val p = sp(c)
        p.getString("tok", null)?.let { t -> if (System.currentTimeMillis() - p.getLong("tok_at", 0) < 50 * 60_000L) return t }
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
                w.addJavascriptInterface(object { @JavascriptInterface fun tok(t: String) { if (token == null && t.length > 40) { token = t; done.countDown() } } }, "PulseTok")
                val hook = """
                    (function(){ if (window.__pt) return; window.__pt = 1;
                      function take(h){ try { var a = h && (h.authorization || h.Authorization || (h.get && (h.get('authorization')))); if (a && a.indexOf('Bearer ') == 0) PulseTok.tok(a.substring(7)); } catch(e){} }
                      var f = window.fetch; window.fetch = function(u, o){ try { take(o && o.headers); if (u && u.headers) take(u.headers); } catch(e){}
                        var r = f.apply(this, arguments); try { var s = (typeof u == 'string') ? u : (u && u.url); if (s && s.indexOf('/api/token') >= 0) r.then(function(x){ x.clone().json().then(function(j){ if (j.accessToken) PulseTok.tok(j.accessToken); }); }); } catch(e){} return r; };
                      var sh = XMLHttpRequest.prototype.setRequestHeader; XMLHttpRequest.prototype.setRequestHeader = function(k, v){ if (k && k.toLowerCase() == 'authorization' && v && v.indexOf('Bearer ') == 0) PulseTok.tok(v.substring(7)); return sh.apply(this, arguments); };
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
        return token
    }

    /** The Spotify id of the song, by search. */
    fun spotifyTrackId(tok: String, title: String, artist: String): String? {
        val q = URLEncoder.encode("track:$title artist:$artist", "UTF-8")
        val js = get("https://api.spotify.com/v1/search?type=track&limit=5&q=$q", tok) ?: return null
        val items = JSONObject(js).optJSONObject("tracks")?.optJSONArray("items") ?: return null
        for (i in 0 until items.length()) {
            val o = items.optJSONObject(i) ?: continue
            val a = o.optJSONArray("artists")?.optJSONObject(0)?.optString("name").orEmpty()
            if (a.contains(artist.trim(), true) || artist.contains(a, true) || artist.isBlank()) return o.optString("id")
        }
        return items.optJSONObject(0)?.optString("id")
    }

    private fun spotifyCanvas(c: Context, title: String, artist: String): String? {
        val tok = spotifyToken(c) ?: return null
        val id = spotifyTrackId(tok, title, artist) ?: return null
        // canvaz-cache takes a protobuf: EntityCanvazRequest { repeated Entity entities = 1 { string entity_uri = 1 } }
        val uri = "spotify:track:$id".toByteArray()
        val inner = byteArrayOf(0x0A, uri.size.toByte()) + uri
        val body = byteArrayOf(0x0A, inner.size.toByte()) + inner
        val req = Request.Builder().url("https://spclient.wg.spotify.com/canvaz-cache/v0/canvases")
            .header("Authorization", "Bearer $tok").header("Accept", "application/protobuf").header("App-Platform", "WebPlayer").header("User-Agent", UA)
            .post(body.toRequestBody("application/x-protobuf".toMediaType())).build()
        val bytes = runCatching { http.newCall(req).execute().use { r -> if (r.isSuccessful) r.body?.bytes() else null } }.getOrNull() ?: return null
        val s = String(bytes, Charsets.ISO_8859_1)
        return Regex("""https://canvaz\.scdn\.co/[A-Za-z0-9/_\-.]+\.mp4""").find(s)?.value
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
    fun spotifyLyrics(c: Context, title: String, artist: String): List<Pair<Long, String>>? {
        if (spDc(c).isBlank()) return null
        val tok = spotifyToken(c) ?: return null
        val id = spotifyTrackId(tok, title, artist) ?: return null
        val js = get("https://spclient.wg.spotify.com/color-lyrics/v2/track/$id?format=json&vocalRemoval=false&market=from_token", tok) ?: return null
        val lines = JSONObject(js).optJSONObject("lyrics")?.optJSONArray("lines") ?: return null
        val out = (0 until lines.length()).mapNotNull { i -> lines.optJSONObject(i)?.let { it.optString("startTimeMs").toLongOrNull()?.let { t -> t to it.optString("words").replace("♪", "").trim() } } }
        return out.takeIf { it.size > 2 }
    }
}

/** The song's moving art (Spotify Canvas or Apple Music motion art), silent and looping, filling the page behind the player and dimmed. Nothing when the song has none. */
@OptIn(UnstableApi::class)
@Composable
fun ArtCanvasLayer(u: String, playing: Boolean, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val player = remember(ctx) { ExoPlayer.Builder(ctx).build().apply { volume = 0f; repeatMode = Player.REPEAT_MODE_ONE } }
    DisposableEffect(player) { onDispose { player.release() } }
    LaunchedEffect(u) { player.stop(); player.setMediaItem(MediaItem.fromUri(u)); player.prepare(); player.playWhenReady = playing }
    LaunchedEffect(playing) { player.playWhenReady = playing }
    Box(modifier.fillMaxSize()) {
        AndroidView({ c -> PlayerView(c).apply { useController = false; this.player = player; resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM; setShutterBackgroundColor(android.graphics.Color.TRANSPARENT) } },
            Modifier.fillMaxSize(), update = { it.player = player })
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .45f)))
    }
}

/** The art video of the song (Apple first, then Spotify), read in the background; null while unknown or when there is none. */
@Composable
fun rememberArtCanvas(title: String?, artist: String?, album: String?): String? {
    val ctx = LocalContext.current
    val v = ArtCanvas.version.intValue
    val url by produceState<String?>(null, title, artist, v) { value = null; val t = title?.takeIf { it.isNotBlank() } ?: return@produceState; value = withContext(Dispatchers.IO) { ArtCanvas.find(ctx, t, artist.orEmpty(), album) } }
    return url
}

/** Signing in to Spotify in a page of its own; the sp_dc cookie is taken as soon as the account page is reached. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SpotifyLoginDialog(onDone: (String?) -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = { onDone(null) }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView({ c ->
                CookieManager.getInstance().setAcceptCookie(true)
                WebView(c).apply {
                    settings.javaScriptEnabled = true; settings.domStorageEnabled = true
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        fun check() {
                            val ck = CookieManager.getInstance().getCookie("https://open.spotify.com").orEmpty() + ";" + CookieManager.getInstance().getCookie("https://accounts.spotify.com").orEmpty()
                            Regex("""sp_dc=([^;\s]+)""").find(ck)?.groupValues?.get(1)?.let { onDone(it) }
                        }
                        override fun onPageFinished(v: WebView, u: String?) { check() }
                    }
                    loadUrl("https://accounts.spotify.com/login?continue=https%3A%2F%2Fopen.spotify.com%2F")
                }
            }, Modifier.fillMaxSize())
        }
    }
}
