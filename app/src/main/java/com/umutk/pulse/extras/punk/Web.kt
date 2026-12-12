// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

/** Uygulama içi tarayıcı: bağlantılar harici tarayıcıyı açmak yerine bu sayfada açılır. */
object Browser {
    var url by mutableStateOf<String?>(null)
    /** Kept for callers that set it; pages open inside the store (a store's APK download then lands in the queue). */
    @Volatile var context: android.content.Context? = null
    fun open(u: String) { val x = u.trim(); if (x.startsWith("http://") || x.startsWith("https://")) url = x }
    /** An APK a page started to download (Uptodown, APKPure, APKMirror ... after their check): handed to the download queue and installed. */
    var onApk: ((url: String, name: String, size: Long) -> Unit)? = null

    /** Ad and pop-up hosts the store's browser never loads (the APK sites are full of them). */
    private val ADS = listOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com", "adservice.google.", "googletagservices.com", "google-analytics.com",
        "googletagmanager.com", "amazon-adsystem.com", "adnxs.com", "criteo.com", "criteo.net", "taboola.com", "outbrain.com", "popads.net",
        "popcash.net", "propellerads.com", "adsterra.com", "exoclick.com", "juicyads.com", "hilltopads.net", "onclickads.net", "adcash.com",
        "mgid.com", "revcontent.com", "pubmatic.com", "rubiconproject.com", "openx.net", "smartadserver.com", "yandex.ru/ads", "an.yandex.ru",
        "adskeeper.com", "clickadu.com", "monetag.com", "highperformanceformat.com", "profitablegatecpm.com", "effectivegatecpm.com",
        "a-ads.com", "bidvertiser.com", "zeropark.com", "admaven.com", "ad-maven.com", "galaksion.com", "richads.com", "pushame.com",
        "onesignal.com", "pushwoosh.com", "scorecardresearch.com", "quantserve.com", "moatads.com", "adform.net", "teads.tv", "media.net",
    )
    /**
     * Run in every page (like a userscript): AMOLED dark mode the way Dark Reader's filter mode does it (a light page is inverted, its
     * pictures and videos inverted back, the background made pure black; a page that is already dark is left alone, only its background
     * made black), ad boxes hidden and removed as they appear, and no pop-up windows or ad redirects opened by scripts.
     */
    val USERSCRIPT = """
(function(){
  if (window.__punk) return; window.__punk = 1;
  try { window.open = function(){ return null; }; } catch(e) {}
  var d = document, de = d.documentElement;
  function lum(c){ var m = (c||'').match(/\d+(\.\d+)?/g); if (!m || m.length < 3) return -1; if (m.length > 3 && +m[3] === 0) return -1;
    return (0.2126*m[0] + 0.7152*m[1] + 0.0722*m[2]) / 255; }
  function bg(){ var l = -1; [d.body, de].forEach(function(e){ if (e && l < 0) l = lum(getComputedStyle(e).backgroundColor); }); return l < 0 ? 1 : l; }
  var css = 'ins.adsbygoogle,[id^="google_ads"],[id^="div-gpt-ad"],[class*="adsbox"],[class*="ad-container"],[class*="ad-slot"],[class*="adsense"],' +
    '[id*="banner-ad"],[class*="banner-ad"],iframe[src*="ads"],iframe[src*="doubleclick"],iframe[id*="google_ads"],[data-ad-slot],[aria-label="Advertisement"],' +
    '.popup-overlay,[class*="interstitial"]{display:none!important}';
  var light = bg() > 0.5;
  if (light) css += 'html{filter:invert(1) hue-rotate(180deg)!important;background:#fff!important}' +
    'img,video,picture,canvas,iframe,embed,object,svg image,[style*="background-image"]{filter:invert(1) hue-rotate(180deg)!important}' +
    'html,body{background-color:#fff!important}';
  else css += 'html,body{background:#000!important}';
  var st = d.createElement('style'); st.id = '__punk_dark'; st.textContent = css; (d.head || de).appendChild(st);
  function clean(root){ try { (root.querySelectorAll ? root : d).querySelectorAll('iframe').forEach(function(f){
      var s = (f.src||'') + ' ' + (f.id||''); if (/ads|doubleclick|googlesyndication|adservice|popads|propeller|adsterra|exoclick/i.test(s)) f.remove(); }); } catch(e) {} }
  // grey panels become pure black too: on a dark page every dark-grey background is set to black, on an inverted page every
  // light-grey one to white (which the inversion turns into black)
  function blacken(root){ try { var els = (root.querySelectorAll ? root : d).querySelectorAll('*'), n = Math.min(els.length, 4000);
      for (var i = 0; i < n; i++) { var e = els[i], l = lum(getComputedStyle(e).backgroundColor); if (l < 0) continue;
        if (!light && l < 0.3) e.style.setProperty('background-color', '#000', 'important');
        else if (light && l > 0.7) e.style.setProperty('background-color', '#fff', 'important'); } } catch(e) {} }
  blacken(d); clean(d);
  try { new MutationObserver(function(ms){ ms.forEach(function(m){ m.addedNodes.forEach(function(n){ if (n.nodeType === 1) { clean(n); blacken(n); } }); }); })
    .observe(de, {childList:true, subtree:true}); } catch(e) {}
})();
""".trimIndent()

    fun isAd(host: String?, path: String? = null): Boolean {
        val h = host?.lowercase() ?: return false
        return ADS.any { a -> if (a.contains('/')) (h + path.orEmpty()).contains(a) else h == a || h.endsWith(".$a") || (a.endsWith(".") && h.contains(a)) }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebScreen(url: String, onClose: () -> Unit) {
    var title by remember(url) { mutableStateOf(url) }
    var progress by remember(url) { mutableIntStateOf(0) }
    var view by remember { mutableStateOf<WebView?>(null) }
    var failed by remember(url) { mutableStateOf<String?>(null) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val external: () -> Unit = { runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(view?.url ?: url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    val back: () -> Unit = { if (view?.canGoBack() == true) view?.goBack() else onClose() }
    DisposableEffect(Unit) { onDispose { view?.destroy() } }
    BackHandler(onBack = back)
    Column(Modifier.fillMaxSize().background(Steam.detailBg)) {
        Row(Modifier.fillMaxWidth().background(Steam.topBrush).statusBarsPadding().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t("Geri", "Back"), tint = androidx.compose.ui.graphics.Color.White) }
            Text(title, Modifier.weight(1f), color = androidx.compose.ui.graphics.Color.White, fontSize = 14.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            IconButton(external) { Icon(Icons.AutoMirrored.Filled.OpenInNew, t("Tarayıcıda aç", "Open in browser"), tint = androidx.compose.ui.graphics.Color.White) }
            IconButton(onClose) { Icon(Icons.Filled.Close, t("Kapat", "Close"), tint = androidx.compose.ui.graphics.Color.White) }
        }
        if (progress in 1..99) LinearProgressIndicator(progress = { progress / 100f }, Modifier.fillMaxWidth().height(2.dp), color = Steam.btn)
        Box(Modifier.weight(1f).fillMaxWidth()) {
        AndroidView<WebView>(factory = { c ->
            WebView(c).apply {
                settings.javaScriptEnabled = true; settings.domStorageEnabled = true
                // the sites' checks for people (Cloudflare) turn an app's WebView away by its "wv" mark: it shows as plain Chrome
                settings.userAgentString = settings.userAgentString.replace("; wv)", ")").replace(Regex("""Version/[\d.]+ """), "")
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                // AMOLED black: no white flash while loading, pages drawn dark
                setBackgroundColor(android.graphics.Color.BLACK)
                // pages are made dark by Browser.USERSCRIPT (AMOLED black, like Dark Reader); the system's grey darkening would fight it
                if (android.os.Build.VERSION.SDK_INT >= 33) settings.isAlgorithmicDarkeningAllowed = false
                // no pop-up windows (the ad tabs these sites open on every tap)
                settings.javaScriptCanOpenWindowsAutomatically = false; settings.setSupportMultipleWindows(false)
                // Yaş doğrulamasını geç (VR / olgun içerik sayfaları giriş istemesin)
                CookieManager.getInstance().apply {
                    setAcceptCookie(true)
                    listOf("https://store.steampowered.com", "https://steamcommunity.com").forEach { h ->
                        setCookie(h, "birthtime=631152001; path=/"); setCookie(h, "lastagecheckage=1-January-1990; path=/"); setCookie(h, "wants_mature_content=1; path=/"); setCookie(h, "mature_content=1; path=/")
                    }
                }
                // a page's download of an APK (once its check is passed) goes to the store's own queue: fetched, checked and installed there
                setDownloadListener { u, _, cd, mime, len ->
                    val name = android.webkit.URLUtil.guessFileName(u, cd, mime)
                    if (mime == "application/vnd.android.package-archive" || Regex("\\.(apk|xapk|apks|apkm)$", RegexOption.IGNORE_CASE).containsMatchIn(name)) Browser.onApk?.invoke(u, name, len)
                    else runCatching { c.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(u)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
                webViewClient = object : WebViewClient() {
                    override fun onPageStarted(v: WebView, u: String?, f: android.graphics.Bitmap?) { failed = null }
                    // the page itself could not be had (no connection, the site down or refusing): said so, never a silent black screen
                    override fun onReceivedError(v: WebView, r: android.webkit.WebResourceRequest, e: android.webkit.WebResourceError) {
                        if (r.isForMainFrame) failed = e.description?.toString() ?: t("Sayfa açılamadı", "The page did not open")
                    }
                    override fun onReceivedHttpError(v: WebView, r: android.webkit.WebResourceRequest, e: android.webkit.WebResourceResponse) {
                        // 403/503 is usually the site's check, which draws its own page; other errors mean the site is down
                        if (r.isForMainFrame && e.statusCode >= 500 && e.statusCode != 503) failed = t("Site yanıt vermiyor (HTTP ${e.statusCode})", "The site is not answering (HTTP ${e.statusCode})")
                    }
                    override fun shouldOverrideUrlLoading(v: WebView, r: android.webkit.WebResourceRequest) = !r.url.scheme.orEmpty().startsWith("http") || Browser.isAd(r.url.host, r.url.path)
                    // ads are answered with nothing
                    override fun shouldInterceptRequest(v: WebView, r: android.webkit.WebResourceRequest): android.webkit.WebResourceResponse? =
                        if (Browser.isAd(r.url.host, r.url.path)) android.webkit.WebResourceResponse("text/plain", "utf-8", java.io.ByteArrayInputStream(ByteArray(0))) else null
                    // the userscript goes in as soon as the page is drawn and again when it has loaded (it runs once per page)
                    override fun onPageCommitVisible(v: WebView, u: String?) { v.evaluateJavascript(Browser.USERSCRIPT, null) }
                    override fun onPageFinished(v: WebView, u: String?) { v.evaluateJavascript(Browser.USERSCRIPT, null) }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(v: WebView, p: Int) { progress = p }
                    override fun onReceivedTitle(v: WebView, tt: String?) { if (!tt.isNullOrBlank()) title = tt }
                }
                loadUrl(url); view = this
            }
        }, modifier = Modifier.fillMaxSize())
        val msg = failed
        when {
            msg != null -> Column(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black).padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(msg, color = androidx.compose.ui.graphics.Color.White, fontSize = 15.sp)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button({ failed = null; view?.reload() }) { Text(t("Tekrar dene", "Retry")) }
                    OutlinedButton(external) { Text(t("Tarayıcıda aç", "Open in browser")) }
                }
            }
            progress in 0..40 -> Column(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = Steam.btn)
                Spacer(Modifier.height(12.dp))
                Text(t("Yükleniyor…", "Loading…"), color = Steam.dim, fontSize = 13.sp)
            }
        }
        }
    }
}
