package com.umutk.pulse.extras.browser

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.pageBg
import com.umutk.pulse.pageGutter
import com.umutk.pulse.tr
import java.io.ByteArrayInputStream

/**
 * The phone's own WebView, not a bundled Chromium: the whole feature (dark mode, ad blocking) is added on top of the
 * engine Android already ships, so it costs this APK next to nothing — a real Chromium-based browser (Chrome, Vanadium,
 * Firefox) is 150-250 MB because it carries its own engine, V8 and locale data in the APK; this one carries none of that.
 * The trade-off: no Chrome extension support — that API is not exposed to a plain WebView at any size.
 */
object BrowserPrefs {
    private fun p(c: Context) = c.getSharedPreferences("browser", Context.MODE_PRIVATE)
    /** The private tab of this run (not saved): it is never read back from the preferences. */
    var privateNow = false
    fun home(c: Context): String = p(c).getString("home", "https://www.google.com").orEmpty().ifBlank { "https://www.google.com" }
    fun setHome(c: Context, v: String) = p(c).edit().putString("home", v).apply()
    fun darkMode(c: Context): Boolean = p(c).getBoolean("dark", true)
    fun setDarkMode(c: Context, v: Boolean) = p(c).edit().putBoolean("dark", v).apply()
    fun adBlock(c: Context): Boolean = p(c).getBoolean("adblock", true)
    fun setAdBlock(c: Context, v: Boolean) = p(c).edit().putBoolean("adblock", v).apply()
    fun bookmarks(c: Context): List<String> = p(c).getString("bookmarks", "").orEmpty().lines().filter { it.isNotBlank() }
    fun toggleBookmark(c: Context, url: String) {
        val l = bookmarks(c)
        p(c).edit().putString("bookmarks", (if (url in l) l - url else l + url).joinToString("\n")).apply()
    }
    fun full(c: Context): Boolean = p(c).getBoolean("full", false)
    fun setFull(c: Context, v: Boolean) = p(c).edit().putBoolean("full", v).apply()
    fun desktop(c: Context): Boolean = p(c).getBoolean("desktop", false)
    fun setDesktop(c: Context, v: Boolean) = p(c).edit().putBoolean("desktop", v).apply()
    // a small Tampermonkey-style extra: one script, run on every page. Not a userscript manager (no @match rules, no
    // per-site scripts, no script store) — just a single block of JavaScript the page runs after it loads.
    fun userScriptOn(c: Context): Boolean = p(c).getBoolean("userscript_on", false)
    fun setUserScriptOn(c: Context, v: Boolean) = p(c).edit().putBoolean("userscript_on", v).apply()
    fun userScript(c: Context): String = p(c).getString("userscript", "").orEmpty()
    fun setUserScript(c: Context, v: String) = p(c).edit().putString("userscript", v).apply()
}

/**
 * Common ad and tracker domains, not a real filter list with hundreds of thousands of rules (those run tens of MB):
 * 300+ distinct registrable domains, picked from how often each one appears across a well-known community hosts
 * list (anudeepND/blacklist), with the few that are also used for ordinary site hosting or an OEM's own account
 * services (amazonaws.com, cloudfront.net, microsoft.com, xiaomi.com, ...) deliberately left out so real sites and
 * logins do not break. A request is blocked when its host is this domain or a subdomain of it.
 */
private val AD_HOSTS = setOf(
    "1rx.io", "2mdn.net", "2o7.net", "33across.com", "360yield.com", "3lift.com", "7eer.net", "a-ads.com", "act-on.com", "actnx.com",
    "actonsoftware.com", "ad4game.com", "adacts.com", "adcolony.com", "addapptr.com", "addthis.com", "adform.net", "adgear.com", "adgrx.com",
    "adhigh.net", "adiquity.com", "adjust.com", "adk2x.com", "adkmob.com", "adlegend.com", "adlooxtracking.com", "admitad.com", "admob.com",
    "adnxs.com", "adomik.com", "adoric-om.com", "adotmob.com", "adreactor.com", "adriver.ru", "adroll.com", "ads.linkedin.com", "ads.pinterest.com",
    "adsafeprotected.com", "adsame.com", "adservice.google.com", "adskeeper.co.uk", "adsnative.com", "adsplay.in", "adsrvr.org", "adsupply.com",
    "adswizz.com", "adsymptotic.com", "adtdp.com", "adtech.de", "adtechus.com", "adtelligent.com", "advertising.com", "adx1.com", "adxxx.com",
    "aimtell.com", "akstat.io", "alphonso.tv", "amazon-adsystem.com", "amobee.com", "amplitude.com", "analytics.tiktok.com", "andbeyond.media",
    "appier.io", "appier.net", "applovin.com", "appnext.com", "appnexus.com", "appsflyer.com", "apptimize.com", "apxor.com", "aralego.com",
    "atdmt.com", "atlassolutions.com", "atomex.net", "atwola.com", "auditude.com", "automatad.com", "auxml.com", "bapb.gdn", "bat.bing.com",
    "batmobi.net", "beemray.com", "bfmio.com", "bidswitch.net", "blismedia.com", "bounceexchange.com", "branch.io", "brandreachsys.com",
    "brealtime.com", "brightroll.com", "btrll.com", "btttag.com", "buysellads.com", "carambo.la", "casalemedia.com", "chartbeat.net",
    "chartboost.com", "clarity.ms", "clickability.com", "clicktale.net", "clksite.com", "cnzz.com", "connatix.com", "connect.facebook.net",
    "connectad.io", "connexity.net", "content-ad.net", "contentabc.com", "contentdef.com", "contextweb.com", "coremetrics.com", "cpmstar.com",
    "crazyegg.com", "criteo.com", "criteo.net", "crittercism.com", "crwdcntrl.net", "ctnsnet.com", "datafirst.io", "demandbase.com", "demdex.net",
    "digitru.st", "districtm.io", "districtm.net", "domdex.com", "dotomi.com", "doubleclick.net", "doublepimp.com", "duapps.com", "dynamicyield.com",
    "ensighten.com", "ero-advertising.com", "everesttech.net", "evergage.com", "evyy.net", "exelator.com", "exoclick.com", "fitanalytics.com",
    "flurry.com", "free-counters.co.uk", "fwmrm.net", "fyber.com", "g2afse.com", "gameanalytics.com", "getclicky.com", "getui.com", "go-mpulse.net",
    "go2affise.com", "google-analytics.com", "googleadservices.com", "googlesyndication.com", "googletagmanager.com", "googletagservices.com",
    "hiido.com", "hotjar.com", "hoverr.media", "hyprmx.com", "igexin.com", "impactradius.com", "imrworldwide.com", "inclk.com", "inmobi.com",
    "inmobicdn.net", "inner-active.mobi", "inq.com", "insert.io", "insightexpressai.com", "intellitxt.com", "intentmedia.net", "ironbeast.io",
    "ironsrc.com", "juicyads.com", "justpremium.com", "kameleoon.com", "kameleoon.eu", "keywordblocks.com", "kissmetrics.com", "kochava.com",
    "ksapisrv.com", "ksmobile.com", "leanplum.com", "lemnisk.co", "lgsmartad.com", "liadm.com", "lijit.com", "linkury.com", "liveclicker.net",
    "liveperson.net", "localytics.com", "lpsnmedia.net", "m-pathy.com", "magnetic.com", "marfeel.com", "marinsm.com", "marketo.com", "mathtag.com",
    "measurementapi.com", "media.net", "mediaplex.com", "mediavine.com", "mgid.com", "mirtesen.ru", "mixpanel.com", "mktoresp.com", "mmstat.com",
    "moatads.com", "mobileapptracking.com", "mobvista.com", "moengage.com", "mookie1.com", "mopub.com", "mouseflow.com", "mpstat.us",
    "mtraction.com", "naiadsystems.com", "netcoresmartech.com", "news-subscribe.com", "offerstrack.net", "ojrq.net", "omtrdc.net",
    "online-metrix.net", "onthe.io", "openx.net", "optimizely.com", "optimonk.com", "optimove.net", "outbrain.com", "parsely.com", "perimeterx.net",
    "petametrics.com", "polarmobile.com", "presage.io", "propellerads.com", "pubmatic.com", "pubnative.net", "puserving.com", "pxf.io", "qgr.ph",
    "qualaroo.com", "quantserve.com", "redtrack.io", "reporo.net", "revcontent.com", "rtk.io", "rubiconproject.com", "scorecardresearch.com",
    "segment.com", "segment.io", "sharethrough.com", "singular.net", "skimresources.com", "smaato.com", "smaato.net", "smartadserver.com",
    "smartlook.com", "smi2.net", "smi2.ru", "smrtb.com", "snigelweb.com", "sokrati.com", "solocpm.com", "sonobi.com", "spotad.co",
    "startappservice.com", "stickyadstv.com", "supersonicads.com", "switchadhub.com", "taboola.com", "tapjoy.com", "teads.tv", "tealiumiq.com",
    "technoratimedia.com", "themoneytizer.com", "tlnk.io", "touchcommerce.com", "trafficjunky.net", "treasuredata.com", "tremorhub.com",
    "tribalfusion.com", "tubeadvertising.eu", "tubemogul.com", "tynt.com", "ucweb.com", "umeng.com", "unityads.unity3d.com", "unoadsrv.com",
    "urbanairship.com", "veinteractive.com", "vertamedia.com", "veruta.com", "videoplaza.tv", "vidible.tv", "viglink.com", "vizury.com",
    "voluumtrk.com", "voodoo-ads.io", "voodoo-tech.io", "vrtzads.com", "vungle.com", "w55c.net", "webengage.co", "webengage.com", "webtrekk.net",
    "wshareit.com", "xapads.com", "xpanama.net", "yieldmo.com", "yieldoptimizer.com", "youboranqs01.com", "zapr.in", "zedo.com", "zeotap.com",
    "zog.link",
)

internal fun adHost(host: String?): Boolean {
    if (host.isNullOrEmpty()) return false
    return AD_HOSTS.any { host == it || host.endsWith(".$it") }
}

/** A page to open instead of the home page, for the one time another screen (Download manager's "open in Browser
 *  instead") starts this tool wanting a specific address rather than whatever the home page is set to. */
/** An address for the browser to open: read when it starts, and taken up by a browser that is already open (a link from a desktop's menu). */
object BrowserNav { var pendingUrl by mutableStateOf<String?>(null) }

/** A forced-dark stylesheet for the stubborn bits WebView's own force-dark leaves alone (a header painted through an
 *  image or a gradient, a fixed top bar coloured by inline JS): common header/nav/top-bar class and id names, and the
 *  page root as a fallback, all painted pure black. Re-injected on every page load; an existing style tag is replaced
 *  so navigating within a page (or a reload) never stacks duplicate rules. */
private const val FORCE_DARK_CSS_JS = """(function(){
var css = 'html,body{background:#000!important}'+
'header,nav,[class*=header],[class*=Header],[class*=navbar],[class*=Navbar],[class*=topbar],[class*=top-bar],[class*=appbar],[id*=header],[id*=navbar]'+
'{background:#000!important;background-color:#000!important;background-image:none!important}';
var old = document.getElementById('__pulse_force_dark');
if (old) old.remove();
var s = document.createElement('style');
s.id = '__pulse_force_dark';
s.textContent = css;
document.documentElement.appendChild(s);
})();"""

/** Pages come as a computer gets them: a computer's name for the browser, and room for the wide layout. */
private fun asComputer(w: WebView, on: Boolean) {
    val own = android.webkit.WebSettings.getDefaultUserAgent(w.context); val v = Regex("Chrome/[\\d.]+").find(own)?.value ?: "Chrome/140.0.0.0"
    w.settings.userAgentString = if (on) "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) $v Safari/537.36" else null
    w.settings.useWideViewPort = on; w.settings.loadWithOverviewMode = on
}
/** A page made to fit a phone says so itself: on a computer's view that is taken back. */
private const val WIDE_JS = "(function(){var m=document.querySelector('meta[name=viewport]');if(!m){m=document.createElement('meta');m.name='viewport';(document.head||document.documentElement).appendChild(m)}m.setAttribute('content','width=1280')})();"

/** A private (incognito) tab: nothing it does is kept after it is closed or switched off. Only the open page lives on. */
private fun wipePrivate() {
    runCatching {
        android.webkit.CookieManager.getInstance().removeAllCookies(null)
        android.webkit.WebStorage.getInstance().deleteAllData()
    }
}

@Composable
fun BrowserHub(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var priv by remember { mutableStateOf(BrowserPrefs.privateNow) }
    DisposableEffect(Unit) { onDispose { if (BrowserPrefs.privateNow) { wipePrivate(); BrowserPrefs.privateNow = false } } }
    val startUrl = remember { BrowserNav.pendingUrl?.also { BrowserNav.pendingUrl = null } ?: BrowserPrefs.home(ctx) }
    var addr by remember { mutableStateOf(startUrl) }
    var pageUrl by remember { mutableStateOf(startUrl) }
    var title by remember { mutableStateOf("") }
    var progress by remember { mutableFloatStateOf(1f) }
    var loading by remember { mutableStateOf(false) }
    var canBack by remember { mutableStateOf(false) }
    var canForward by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf(false) }
    var dark by remember { mutableStateOf(BrowserPrefs.darkMode(ctx)) }
    var adBlock by remember { mutableStateOf(BrowserPrefs.adBlock(ctx)) }
    var bookmarks by remember { mutableStateOf(BrowserPrefs.bookmarks(ctx)) }
    var showBookmarks by remember { mutableStateOf(false) }
    var userScriptOn by remember { mutableStateOf(BrowserPrefs.userScriptOn(ctx)) }
    var userScript by remember { mutableStateOf(BrowserPrefs.userScript(ctx)) }
    var showScript by remember { mutableStateOf(false) }
    val webRef = remember { mutableStateOf<WebView?>(null) }
    fun setPrivate(on: Boolean) {
        priv = on; BrowserPrefs.privateNow = on
        // cookies and the stored page data stay out while private; they are dropped again when it is switched off
        android.webkit.CookieManager.getInstance().setAcceptCookie(!on)
        webRef.value?.let { it.settings.domStorageEnabled = !on; it.settings.cacheMode = if (on) android.webkit.WebSettings.LOAD_NO_CACHE else android.webkit.WebSettings.LOAD_DEFAULT }
        if (!on) { wipePrivate(); webRef.value?.clearCache(true) }
        webRef.value?.reload()
    }
    val darkState = rememberUpdatedState(dark)
    val adBlockState = rememberUpdatedState(adBlock)
    val userScriptState = rememberUpdatedState(userScriptOn to userScript)
    // a page's own HTML5 video fullscreen (the expand icon on an embedded player): WebView hands over a view of its own
    // for as long as the video stays fullscreen; without this callback pair that button silently does nothing at all
    var fullscreenView by remember { mutableStateOf<android.view.View?>(null) }
    var fullscreenCb by remember { mutableStateOf<android.webkit.WebChromeClient.CustomViewCallback?>(null) }
    val activity = ctx as? android.app.Activity
    // full screen: the page has all of it, the bar comes up from the lower edge and goes again by itself
    var full by remember { mutableStateOf(BrowserPrefs.full(ctx)) }
    var barUp by remember { mutableStateOf(false) }
    var typing by remember { mutableStateOf(false) }
    var touched by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var desktop by remember { mutableStateOf(BrowserPrefs.desktop(ctx)) }
    val desktopState = rememberUpdatedState(desktop)
    // a page's upload button: Pulse Files is the picker (the asked kinds and "several files" passed on), the answer goes back to the page
    var fileCb by remember { mutableStateOf<android.webkit.ValueCallback<Array<Uri>>?>(null) }
    val pickFiles = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { r ->
        val data = r.data
        val uris = if (r.resultCode != android.app.Activity.RESULT_OK || data == null) null else {
            val clip = data.clipData
            if (clip != null && clip.itemCount > 0) Array(clip.itemCount) { clip.getItemAt(it).uri } else data.data?.let { arrayOf(it) }
        }
        fileCb?.onReceiveValue(uris); fileCb = null
    }
    fun setImmersive(hide: Boolean) {
        val w = activity?.window ?: return
        val c = WindowCompat.getInsetsController(w, w.decorView)
        if (hide) { c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE; c.hide(WindowInsetsCompat.Type.systemBars()) }
        else c.show(WindowInsetsCompat.Type.systemBars())
    }
    fun exitFullscreenVideo() {
        fullscreenCb?.onCustomViewHidden()
        fullscreenView = null; fullscreenCb = null
        setImmersive(full)
    }

    @Suppress("DEPRECATION") // FORCE_DARK is the only option pre-Android 13's WebView; ALGORITHMIC_DARKENING above covers the newer ones
    fun applyDark(web: WebView) {
        val s = web.settings
        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) WebSettingsCompat.setAlgorithmicDarkeningAllowed(s, darkState.value)
        else if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) WebSettingsCompat.setForceDark(s, if (darkState.value) WebSettingsCompat.FORCE_DARK_ON else WebSettingsCompat.FORCE_DARK_OFF)
    }

    fun go(target: String) {
        val t = target.trim()
        val url = when {
            t.isEmpty() -> return
            t.contains("://") -> t
            // a bare word or words with no dot: treat it as a search, not a broken address
            !t.contains('.') || t.contains(' ') -> "https://www.google.com/search?q=" + Uri.encode(t)
            else -> "https://$t"
        }
        addr = url
        webRef.value?.loadUrl(url)
    }

    // a link opened while this browser is already open (a desktop's menu, a launcher link)
    androidx.compose.runtime.LaunchedEffect(BrowserNav.pendingUrl, webRef.value) {
        val u = BrowserNav.pendingUrl ?: return@LaunchedEffect
        if (webRef.value != null) { BrowserNav.pendingUrl = null; go(u) }
    }

    fun fill(on: Boolean) { full = on; BrowserPrefs.setFull(ctx, on); barUp = on; touched++; setImmersive(on) }
    fun computer(on: Boolean) { desktop = on; BrowserPrefs.setDesktop(ctx, on); webRef.value?.let { asComputer(it, on); it.reload() } }
    androidx.compose.runtime.LaunchedEffect(Unit) { if (full) { setImmersive(true); barUp = true } }
    androidx.compose.runtime.LaunchedEffect(barUp, typing, touched, sheet) { if (full && barUp && !typing && !sheet) { kotlinx.coroutines.delay(4000); barUp = false } }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    BackHandler { if (typing) focus.clearFocus() else if (canBack) webRef.value?.goBack() else if (full) fill(false) else onBack() }

    val bar: @Composable (Modifier) -> Unit = { m ->
        Row(m.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PIcon("back", T.text, 22.dp, Modifier.clickable { touched++; if (canBack) webRef.value?.goBack() else if (full) fill(false) else onBack() })
            if (canForward) PIcon("forward", T.text, 20.dp, Modifier.clickable { touched++; webRef.value?.goForward() })
            Box(Modifier.weight(1f).onFocusChanged { typing = it.hasFocus }) { PField(addr, { addr = it }, tr("Search or type a web address", "Ara veya web adresi yaz"), Modifier.fillMaxWidth(), onDone = { focus.clearFocus(); go(addr) }) }
            PIcon(if (loading) "close" else "refresh", T.text, 22.dp, Modifier.clickable { touched++; if (loading) webRef.value?.stopLoading() else webRef.value?.reload() })
            PIcon("bookmark", if (pageUrl in bookmarks) com.umutk.pulse.Look.accent else T.text, 22.dp, Modifier.clickable { touched++; BrowserPrefs.toggleBookmark(ctx, pageUrl); bookmarks = BrowserPrefs.bookmarks(ctx) })
            PIcon("fullscreen", if (full) com.umutk.pulse.Look.accent else T.text, 22.dp, Modifier.clickable { fill(!full) })
            PIcon("more", T.text, 22.dp, Modifier.clickable { sheet = true })
        }
    }

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().background(pageBg)) {
        if (!full) bar(Modifier.padding(horizontal = pageGutter, vertical = 8.dp))
        if (loading) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(2.dp))
        Box(Modifier.weight(1f)) {
            AndroidView(modifier = Modifier.fillMaxSize(), factory = { c ->
                WebView(c).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = !BrowserPrefs.privateNow
                    settings.setSupportZoom(true); settings.builtInZoomControls = true; settings.displayZoomControls = false
                    settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    // passkeys on web pages, through the phone's own sheet (Pulse, Samsung Pass, Google ...)
                    if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_AUTHENTICATION)) runCatching { WebSettingsCompat.setWebAuthenticationSupport(settings, WebSettingsCompat.WEB_AUTHENTICATION_SUPPORT_FOR_BROWSER) }
                    applyDark(this)
                    if (desktopState.value) asComputer(this, true)
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                            if (adBlockState.value && adHost(request.url.host)) return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                            return super.shouldInterceptRequest(view, request)
                        }
                        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                            loading = true; pageUrl = url ?: pageUrl; addr = url ?: addr
                            canBack = view.canGoBack(); canForward = view.canGoForward()
                        }
                        override fun onPageFinished(view: WebView, url: String?) {
                            loading = false; title = view.title ?: ""; pageUrl = url ?: pageUrl
                            canBack = view.canGoBack(); canForward = view.canGoForward()
                            // WebView's own dark mode (force-dark / algorithmic darkening) recolours ordinary text and
                            // backgrounds, but a header/top-bar painted through an image, a gradient or JS often survives
                            // it as-is and stays a plain white strip; force it black too, the same instinct as BlackOut's
                            // forced dark, just done in CSS since there is no app view tree to walk inside a WebView
                            if (desktopState.value) view.evaluateJavascript(WIDE_JS, null)
                            if (darkState.value) view.evaluateJavascript(FORCE_DARK_CSS_JS, null)
                            val (on, script) = userScriptState.value
                            if (on && script.isNotBlank()) view.evaluateJavascript(script, null)
                        }
                    }
                    webChromeClient = object : android.webkit.WebChromeClient() {
                        override fun onProgressChanged(view: WebView, p: Int) { progress = p / 100f }
                        override fun onShowCustomView(view: android.view.View, callback: CustomViewCallback) {
                            fullscreenView = view; fullscreenCb = callback; setImmersive(true)
                        }
                        override fun onHideCustomView() { exitFullscreenVideo() }
                        override fun onShowFileChooser(wv: WebView?, cb: android.webkit.ValueCallback<Array<Uri>>?, params: FileChooserParams?): Boolean {
                            fileCb?.onReceiveValue(null)
                            fileCb = cb
                            val types = params?.acceptTypes?.flatMap { it.split(',') }?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
                                .map { t -> if (t.startsWith(".")) (android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(t.drop(1).lowercase()) ?: "*/*") else t }.distinct()
                            val i = android.content.Intent(android.content.Intent.ACTION_GET_CONTENT).setClass(ctx, com.umutk.pulse.FilePickActivity::class.java)
                                .addCategory(android.content.Intent.CATEGORY_OPENABLE)
                                .setType(types.singleOrNull() ?: "*/*")
                                .putExtra(android.content.Intent.EXTRA_ALLOW_MULTIPLE, params?.mode == FileChooserParams.MODE_OPEN_MULTIPLE)
                            if (types.size > 1) i.putExtra(android.content.Intent.EXTRA_MIME_TYPES, types.toTypedArray())
                            return runCatching { pickFiles.launch(i); true }.getOrElse { fileCb = null; false }
                        }
                    }
                    webRef.value = this
                    loadUrl(pageUrl)
                }
            }, update = { web -> applyDark(web) })
            if (full) {
                // the lower edge: a tap or a swipe up on it, or a mouse that comes to it, brings the bar
                if (!barUp) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(18.dp)
                    .pointerInput(Unit) { awaitPointerEventScope { while (true) if (awaitPointerEvent().type == PointerEventType.Enter) barUp = true } }
                    .pointerInput("tap") { detectTapGestures { barUp = true } }
                    .pointerInput("drag") { detectVerticalDragGestures { _, d -> if (d < -2f) barUp = true } }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(56.dp, 4.dp).background(T.sub.copy(alpha = .55f), androidx.compose.foundation.shape.RoundedCornerShape(2.dp)))
                }
                androidx.compose.animation.AnimatedVisibility(barUp, Modifier.align(Alignment.BottomCenter).imePadding(), enter = androidx.compose.animation.slideInVertically { it }, exit = androidx.compose.animation.slideOutVertically { it }) {
                    Column(Modifier.fillMaxWidth().background(pageBg)) { Box(Modifier.fillMaxWidth().height(1.dp).background(T.line)); bar(Modifier.padding(horizontal = pageGutter, vertical = 8.dp)) }
                }
            }
        }
    }
    val fv = fullscreenView
    if (fv != null) {
        BackHandler { exitFullscreenVideo() }
        key(fv) { Box(Modifier.fillMaxSize().background(Color.Black)) { AndroidView(modifier = Modifier.fillMaxSize(), factory = { fv }) } }
    }
        if (priv) com.umutk.pulse.extras.IncognitoGlyph(T.sub.copy(alpha = .5f), 26.dp, Modifier.align(Alignment.Center))
    }

    if (sheet) WinAlert(
        onDismissRequest = { sheet = false },
        title = { Text(title.ifBlank { tr("Browser", "Tarayıcı") }, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth().clickable { go(BrowserPrefs.home(ctx)); sheet = false }, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Home, null, Modifier.size(20.dp), T.sub); Spacer(Modifier.width(10.dp))
                    Text(tr("Home", "Ana sayfa"), color = T.text, fontSize = 15.sp)
                }
                Row(Modifier.fillMaxWidth().clickable { BrowserPrefs.setHome(ctx, pageUrl); sheet = false }, verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Set current page as home", "Bu sayfayı ana sayfa yap"), color = T.text, fontSize = 14.sp)
                }
                Row(Modifier.fillMaxWidth().clickable { setPrivate(!priv); sheet = false }, verticalAlignment = Alignment.CenterVertically) {
                    com.umutk.pulse.extras.IncognitoGlyph(if (priv) com.umutk.pulse.Look.accent else T.sub, 20.dp); Spacer(Modifier.width(10.dp))
                    Text(tr("Private tab", "Gizli sekme") + if (priv) " ✓" else "", color = T.text, fontSize = 15.sp)
                }
                Row(Modifier.fillMaxWidth().clickable { showBookmarks = true; sheet = false }, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Bookmark, null, Modifier.size(20.dp), T.sub); Spacer(Modifier.width(10.dp))
                    Text(tr("Bookmarks", "Yer imleri") + " (${bookmarks.size})", color = T.text, fontSize = 15.sp)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("fullscreen", T.sub, 20.dp); Spacer(Modifier.width(10.dp))
                    Text(tr("Full screen", "Tam ekran"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    PSwitch(full, { fill(it) })
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("laptop", T.sub, 20.dp); Spacer(Modifier.width(10.dp))
                    Text(tr("Desktop site", "Masaüstü sitesi"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    PSwitch(desktop, { computer(it) })
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Dark mode", "Koyu mod"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    PSwitch(dark, { dark = it; BrowserPrefs.setDarkMode(ctx, it); webRef.value?.let(::applyDark) })
                }
                Column {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Block ads and trackers", "Reklam ve izleyicileri engelle"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        PSwitch(adBlock, { adBlock = it; BrowserPrefs.setAdBlock(ctx, it) })
                    }
                    Text(tr("A built-in list of 300+ domains, not a full filter list", "Yerleşik 300'den fazla alan adı listesi; tam bir filtre listesi değil"), color = T.sub, fontSize = 11.sp)
                }
                Column(Modifier.fillMaxWidth().clickable { showScript = true; sheet = false }) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Run a script on every page", "Her sayfada bir betik çalıştır"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        PSwitch(userScriptOn, { userScriptOn = it; BrowserPrefs.setUserScriptOn(ctx, it) })
                    }
                    Text(tr("Edit the script", "Betiği düzenle"), color = T.sub, fontSize = 11.sp)
                }
                com.umutk.pulse.features.WebEngineRow()
                com.umutk.pulse.ExtraLookRow()
            }
        },
        confirmButton = { androidx.compose.material3.TextButton({ sheet = false }) { Text(tr("Close", "Kapat")) } },
    )

    if (showBookmarks) WinAlert(
        onDismissRequest = { showBookmarks = false },
        title = { Text(tr("Bookmarks", "Yer imleri")) },
        text = {
            if (bookmarks.isEmpty()) Text(tr("No bookmarks yet — tap the star next to a page", "Henüz yer imi yok — bir sayfanın yanındaki yıldıza dokun"), color = T.sub, fontSize = 13.sp)
            else LazyColumn(Modifier.height((bookmarks.size.coerceAtMost(6) * 48).dp)) {
                items(bookmarks) { b ->
                    Row(Modifier.fillMaxWidth().clickable { go(b); showBookmarks = false }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(b, Modifier.weight(1f), color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Icon(Icons.Outlined.Close, null, Modifier.size(18.dp).clickable { BrowserPrefs.toggleBookmark(ctx, b); bookmarks = BrowserPrefs.bookmarks(ctx) }, tint = T.sub)
                    }
                }
            }
        },
        confirmButton = { androidx.compose.material3.TextButton({ showBookmarks = false }) { Text(tr("Close", "Kapat")) } },
    )

    if (showScript) {
        var draft by remember { mutableStateOf(userScript) }
        WinAlert(
            onDismissRequest = { showScript = false },
            title = { Text(tr("Script for every page", "Her sayfa için betik")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Plain JavaScript, run after each page loads. Not a userscript manager: one script, no @match rules, no script store.",
                        "Düz JavaScript, her sayfa yüklendikten sonra çalışır. Bir userscript yöneticisi değil: tek betik, @match kuralı yok, betik mağazası yok."),
                        color = T.sub, fontSize = 12.sp)
                    androidx.compose.material3.OutlinedTextField(
                        value = draft, onValueChange = { draft = it }, modifier = Modifier.fillMaxWidth().height(180.dp),
                        placeholder = { Text("document.body.style... ", color = T.sub) },
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 12.sp, color = T.text),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedTextColor = T.text, unfocusedTextColor = T.text, focusedBorderColor = com.umutk.pulse.Look.accent, unfocusedBorderColor = T.line, cursorColor = com.umutk.pulse.Look.accent),
                    )
                }
            },
            confirmButton = { androidx.compose.material3.TextButton({ userScript = draft; BrowserPrefs.setUserScript(ctx, draft); showScript = false }) { Text(tr("Save", "Kaydet")) } },
            dismissButton = { androidx.compose.material3.TextButton({ showScript = false }) { Text(tr("Cancel", "Vazgeç")) } },
        )
    }

    DisposableEffect(Unit) { onDispose { setImmersive(false); webRef.value?.destroy() } }
}
