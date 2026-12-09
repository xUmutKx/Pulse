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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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

    private var web: WebView? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CookieManager.getInstance().setAcceptCookie(true)
        check()
        if (done) return
        // "desktop": the computer version of the page (opened from "Sign in in the browser"); the phone page is the default
        val desktopStart = intent.getBooleanExtra(EXTRA_DESKTOP, false)
        setContent {
            var desktop by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(desktopStart) }
            var progress by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(0) }
            Column(Modifier.fillMaxSize().background(Color(0xFF121212)).statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clickable { finish() }, contentAlignment = Alignment.Center) { com.umutk.pulse.PIcon("back", Color.White, 20.dp) }
                    com.umutk.pulse.PIcon("music", Color(0xFF1DB954), 20.dp)
                    androidx.compose.material3.Text("Spotify", color = Color.White, fontSize = 16.sp, modifier = Modifier.padding(start = 8.dp).weight(1f))
                    // the page came out grey or empty: the other version of it (phone / computer), or the same one again
                    Box(Modifier.size(44.dp).clickable { desktop = !desktop; web?.let { w -> setup(w, desktop); w.loadUrl(LOGIN) } }, contentAlignment = Alignment.Center) {
                        com.umutk.pulse.PIcon(if (desktop) "phone" else "tablet", Color.White, 20.dp)
                    }
                    Box(Modifier.size(44.dp).clickable { web?.reload() }, contentAlignment = Alignment.Center) { com.umutk.pulse.PIcon("refresh", Color.White, 20.dp) }
                }
                if (progress in 1..99) androidx.compose.material3.LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth(), color = Color(0xFF1DB954), trackColor = Color.Transparent)
                AndroidView({ c ->
                    WebView(c).apply {
                        setBackgroundColor(0xFF121212.toInt())
                        setup(this, desktop)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(v: WebView, u: String?) { CookieManager.getInstance().flush(); check() }
                            override fun doUpdateVisitedHistory(v: WebView, u: String?, r: Boolean) { check() }
                        }
                        webChromeClient = object : android.webkit.WebChromeClient() {
                            override fun onProgressChanged(v: WebView, p: Int) { progress = p }
                            // a page that opens a new window (a sign-in step, a consent page) opens it here, in the same view
                            override fun onCreateWindow(v: WebView, dialog: Boolean, user: Boolean, msg: android.os.Message): Boolean {
                                val tmp = WebView(v.context)
                                tmp.webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(t: WebView, r: android.webkit.WebResourceRequest): Boolean { v.loadUrl(r.url.toString()); runCatching { t.destroy() }; return true }
                                }
                                (msg.obj as? WebView.WebViewTransport)?.webView = tmp
                                msg.sendToTarget()
                                return true
                            }
                        }
                        loadUrl(LOGIN)
                        web = this
                    }
                }, Modifier.fillMaxWidth().weight(1f), onRelease = { runCatching { it.stopLoading(); it.destroy() }; web = null })
            }
        }
        main.postDelayed(poll, 800)
    }

    /** The page is told it is in Chrome: no WebView marks in the user agent, no app name in X-Requested-With (Spotify served a grey, empty page to a WebView). */
    @SuppressLint("SetJavaScriptEnabled")
    private fun setup(w: WebView, desktop: Boolean) {
        val s = w.settings
        s.javaScriptEnabled = true; s.domStorageEnabled = true; @Suppress("DEPRECATION") run { s.databaseEnabled = true }
        s.javaScriptCanOpenWindowsAutomatically = true; s.setSupportMultipleWindows(true)
        s.loadWithOverviewMode = desktop; s.useWideViewPort = true
        val chrome = Regex("""Chrome/[\d.]+""").find(android.webkit.WebSettings.getDefaultUserAgent(this))?.value ?: "Chrome/131.0.0.0"
        s.userAgentString = if (desktop) "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) $chrome Safari/537.36"
            else "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) $chrome Mobile Safari/537.36"
        runCatching {
            if (androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST))
                androidx.webkit.WebSettingsCompat.setRequestedWithHeaderOriginAllowList(s, emptySet())
        }
    }

    override fun onDestroy() { main.removeCallbacks(poll); super.onDestroy() }

    companion object {
        const val EXTRA_DESKTOP = "desktop"
        const val LOGIN = "https://accounts.spotify.com/login?continue=https%3A%2F%2Fopen.spotify.com%2F"
    }
}
