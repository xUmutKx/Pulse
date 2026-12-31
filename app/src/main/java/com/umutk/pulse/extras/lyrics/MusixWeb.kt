package com.umutk.pulse.extras.lyrics

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

/**
 * Musixmatch's own lyrics page, opened in a web page nobody sees: no key and no account. Asked last, only for a song no other source has. The page's search needs an
 * account, so the song's address is made from its names; when that is not it, the artist's page is looked at for the song. The page is closed as soon as it was read.
 */
object MusixWeb {
    private const val SITE = "https://www.musixmatch.com"
    private val one = Mutex()
    @Volatile private var lastAt = 0L

    // the page carries its song as data (__NEXT_DATA__): "" while it loads, else the song, or the lyric links of the page
    private const val READ = """(function(){try{var e=document.getElementById('__NEXT_DATA__');if(!e)return document.readyState==='complete'?'{"none":1}':'';
var d=(((JSON.parse(e.textContent).props||{}).pageProps||{}).data)||{},x=(d.trackInfo||{}).data;
if(x&&x.track)return JSON.stringify({t:x.track.name||'',a:x.track.artistName||'',al:x.track.albumName||'',i:!!x.track.isInstrumental,b:(x.lyrics||{}).body||''});
if(document.readyState!=='complete')return '';
var l=[],s=document.querySelectorAll('a[href*="/lyrics/"]');for(var k=0;k<s.length&&k<300;k++){var h=s[k].getAttribute('href')||'';if(h.indexOf('/translation')<0)l.push(h)}
return JSON.stringify({l:l})}catch(e){return '{"none":1}'}})()"""

    // on for everyone once again (an "off" saved before this build is dropped once); a later switch off stays
    fun on(c: Context): Boolean {
        val p = Lyrics.livePrefs(c)
        if (!p.getBoolean("musixmatch_on_v2", false)) p.edit().putBoolean("musixmatch_on_v2", true).putBoolean("musixmatch", true).apply()
        return p.getBoolean("musixmatch", true)
    }
    fun setOn(c: Context, v: Boolean) = Lyrics.livePrefs(c).edit().putBoolean("musixmatch", v).apply()

    /** A name as it stands in an address of the site: words joined by a dash, its letters kept. */
    internal fun slug(s: String) = s.replace(Regex("""[^\p{L}\p{M}\p{N}]+"""), "-").trim('-')
    private fun plain(s: String) = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replace(Regex("""\p{M}+"""), "").replace('ı', 'i')
    private fun url(kind: String, vararg p: String) = "$SITE/$kind/" + p.joinToString("/") { android.net.Uri.encode(it) }

    suspend fun find(ctx: Context, title: String, artist: String): LyricsRecord? {
        val names = LyricsFit.names(title, artist).filter { it.second.isNotEmpty() }.sortedByDescending { if (it.first.contains(" - ")) 0 else 1 }.take(2)
        if (names.isEmpty()) return null
        return one.withLock {
            val gap = 1_500 - (System.currentTimeMillis() - lastAt); if (gap > 0) delay(gap)
            try { withTimeoutOrNull(45_000) { withContext(Dispatchers.Main) { look(ctx.applicationContext, names, title, artist) } } } finally { lastAt = System.currentTimeMillis() }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun look(app: Context, names: List<Pair<String, List<String>>>, title: String, artist: String): LyricsRecord? {
        var gone = false
        // a phone without a working WebView has no such source
        val w = runCatching { WebView(app) }.getOrNull() ?: return null
        try {
            w.settings.apply { javaScriptEnabled = true; domStorageEnabled = true; blockNetworkImage = true; allowFileAccess = false; allowContentAccess = false; mediaPlaybackRequiresUserGesture = true }
            w.webViewClient = object : WebViewClient() {
                // the page stays on the site: no store, app or sign-in page is opened from here
                @Deprecated("Deprecated in Java") override fun shouldOverrideUrlLoading(v: WebView, u: String) = !u.startsWith("$SITE/")
                @androidx.annotation.RequiresApi(26) override fun onRenderProcessGone(v: WebView, d: RenderProcessGoneDetail): Boolean { gone = true; return true }
            }
            w.layout(0, 0, 720, 1280)
            fun take(o: JSONObject?): LyricsRecord? {
                val body = o?.optString("b").orEmpty().trim()
                if (o == null || body.isEmpty() || o.optBoolean("i")) return null
                val r = LyricsRecord(0, o.optString("t"), o.optString("a"), o.optString("al").takeIf { it.isNotBlank() }, false, body, null)
                return r.takeIf { LyricsFit.fits(title, artist, 0L, it) }
            }
            val seen = HashSet<String>()
            for ((t, artists) in names) {
                val a = artists.first(); val first = artists.getOrNull(1) ?: a
                for ((x, y) in listOf(slug(a) to slug(t), slug(first) to slug(plain(t)))) {
                    if (x.isEmpty() || y.isEmpty() || gone || !seen.add("$x/$y")) continue
                    take(read(w, url("lyrics", x, y)) { gone })?.let { return it }
                }
            }
            for ((t, artists) in names) {
                val x = slug(artists.getOrNull(1) ?: artists.first())
                if (x.isEmpty() || gone || !seen.add(x)) continue
                val links = read(w, url("artist", x)) { gone }?.optJSONArray("l") ?: JSONArray()
                val hit = (0 until links.length()).map { links.optString(it) }.distinct().map { it to LyricsFit.title(t, android.net.Uri.decode(it.trimEnd('/').substringAfterLast('/')).replace('-', ' ')) }
                    .filter { it.second >= .8f }.maxByOrNull { it.second }?.first ?: continue
                val u = if (hit.startsWith("/")) SITE + hit else hit
                if (u.startsWith("$SITE/")) take(read(w, u) { gone })?.let { return it }
            }
            return null
        } finally {
            runCatching { w.stopLoading(); w.webViewClient = WebViewClient(); w.destroy() }
        }
    }

    /** Opens [u] and waits until it can be read; null when it did not come in time. */
    private suspend fun read(w: WebView, u: String, gone: () -> Boolean): JSONObject? {
        w.loadUrl("about:blank"); delay(60)
        w.loadUrl(u)
        val end = System.currentTimeMillis() + 12_000
        while (System.currentTimeMillis() < end) {
            delay(300)
            if (gone()) return null
            if (w.url?.startsWith("$SITE/") != true) continue
            val raw = withTimeoutOrNull(3_000) {
                kotlinx.coroutines.suspendCancellableCoroutine<String?> { k -> w.evaluateJavascript(READ) { v -> if (k.isActive) k.resumeWith(Result.success(v)) } }
            } ?: continue
            val s = runCatching { JSONTokener(raw).nextValue() as? String }.getOrNull().orEmpty()
            if (s.isNotEmpty()) return runCatching { JSONObject(s) }.getOrNull()
        }
        return null
    }
}
