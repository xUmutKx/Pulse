package com.umutk.pulse.extras.music

import android.annotation.SuppressLint
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.umutk.pulse.tr

/**
 * Spotify's sign-in page on a whole screen of its own (inside a dialog the page stayed grey). The jar is the app's own, so a Spotify
 * session already open in Pulse's browser is taken at once; otherwise the sp_dc cookie is picked up the moment Spotify sets it,
 * saved, and the screen closes. Nothing is cleared first: other sites stay signed in.
 */
class SpotifyLoginActivity : ComponentActivity() {
    private val main = Handler(Looper.getMainLooper())
    private var done = false

    private fun cookie(): String? {
        val cm = CookieManager.getInstance()
        val ck = listOf("https://open.spotify.com", "https://accounts.spotify.com", "https://www.spotify.com", "https://spotify.com").joinToString(";") { cm.getCookie(it).orEmpty() }
        return Regex("""sp_dc=([^;\s]+)""").find(ck)?.groupValues?.get(1)?.takeIf { it.length > 20 }
    }

    private fun check() {
        if (done) return
        val v = cookie() ?: return
        done = true
        CookieManager.getInstance().flush()
        ArtCanvas.setSpDc(this, v)
        setResult(RESULT_OK)
        finish()
    }

    private val poll = object : Runnable { override fun run() { check(); if (!done) main.postDelayed(this, 800) } }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CookieManager.getInstance().setAcceptCookie(true)
        check()
        if (done) return
        setContent {
            Column(Modifier.fillMaxSize().background(Color(0xFF121212)).statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clickable { finish() }, contentAlignment = Alignment.Center) { com.umutk.pulse.PIcon("back", Color.White, 20.dp) }
                    com.umutk.pulse.PIcon("music", Color(0xFF1DB954), 20.dp)
                    androidx.compose.material3.Text("Spotify", color = Color.White, fontSize = 16.sp, modifier = Modifier.padding(start = 8.dp))
                }
                AndroidView({ c ->
                    WebView(c).apply {
                        settings.javaScriptEnabled = true; settings.domStorageEnabled = true; settings.databaseEnabled = true
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        // the WebView marks ("; wv", "Version/4.0") make Spotify serve an empty page
                        settings.userAgentString = settings.userAgentString.replace("; wv", "").replace(Regex("""Version/[\d.]+ """), "")
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(v: WebView, u: String?) { CookieManager.getInstance().flush(); check() }
                            override fun doUpdateVisitedHistory(v: WebView, u: String?, r: Boolean) { check() }
                        }
                        loadUrl("https://accounts.spotify.com/login?continue=https%3A%2F%2Fopen.spotify.com%2F")
                    }
                }, Modifier.fillMaxWidth().weight(1f), onRelease = { runCatching { it.stopLoading(); it.destroy() } })
            }
        }
        main.postDelayed(poll, 800)
    }

    override fun onDestroy() { main.removeCallbacks(poll); super.onDestroy() }
}
