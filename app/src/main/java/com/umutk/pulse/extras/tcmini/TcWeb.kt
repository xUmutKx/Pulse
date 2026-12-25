package com.umutk.pulse.extras.tcmini

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Base64
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.webkit.CookieManagerCompat
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** The host is [domain] or below it; the address must be https. */
private fun isBelow(url: String?, vararg domain: String): Boolean {
    val u = Uri.parse(url ?: return false)
    val h = u.host?.lowercase() ?: return false
    return u.scheme == "https" && domain.any { h == it || h.endsWith(".$it") }
}

/** The pages TC mini reads and that may save a document: the portal and GSB. */
internal fun ownPage(url: String?) = isBelow(url, "turkiye.gov.tr", "gsb.gov.tr", "enabiz.gov.tr", "muze.gov.tr")

/** The pages where the portal asks who the user is once more. */
internal fun checkPage(u: String) = listOf("kimlikdogrulama", "KimlikDogrulama", "mobilonay", "MobilOnay", "otp", "OtpDogrula").any { it in u }

/** A question of a page (alert, confirm, prompt), shown in the window of the look. */
internal class PageAsk(val text: String, val cancel: Boolean, val prompt: String?, private val result: JsResult) {
    fun answer(yes: Boolean, value: String = "") { if (!yes) result.cancel() else if (result is JsPromptResult) result.confirm(value) else result.confirm() }
}

/** A frame that lets no touch through to its page while the page only works in the background. */
internal class Shield(c: Context) : FrameLayout(c) {
    var live = false
        set(x) {
            field = x
            importantForAccessibility = if (x) View.IMPORTANT_FOR_ACCESSIBILITY_AUTO else View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            descendantFocusability = if (x) ViewGroup.FOCUS_AFTER_DESCENDANTS else ViewGroup.FOCUS_BLOCK_DESCENDANTS
        }
    override fun dispatchTouchEvent(e: MotionEvent) = live && super.dispatchTouchEvent(e)
}

/** The two pages of the app: [front], which the user sees (signing in), and [hidden], which opens the portal while the app draws its content itself. */
internal class TcWeb(private val c: Context, private val m: TcModel) {
    private val main = Handler(Looper.getMainLooper())

    /** "" nothing in front, "gsb" and "portal" signing in, "check" the hidden page shown because it asks who the user is. */
    var shown by mutableStateOf("")
        private set
    var title by mutableStateOf("")
    var host by mutableStateOf("")
    var progress by mutableIntStateOf(100)
    var ask by mutableStateOf<PageAsk?>(null)
    var chooser by mutableStateOf<Intent?>(null)
    private var chosen: ValueCallback<Array<Uri>>? = null
    /** A download that waits for the storage permission of Android 9 and older. */
    var waitingForStorage by mutableStateOf<(() -> Unit)?>(null)

    private val frontMaker = lazy { create(true).also { it.webViewClient = FrontClient() } }
    private val hiddenMaker = lazy { create(false).also { it.webViewClient = HiddenClient() } }
    val front: WebView by frontMaker
    val hidden: WebView by hiddenMaker
    val shield: Shield by lazy { Shield(c).also { it.live = false; it.addView(hidden, FrameLayout.LayoutParams(-1, -1)) } }
    /** The sign-in page works behind the app's own sign-in screen, and is touched only when it is shown itself ([pageOnly]). */
    val frontShield: Shield by lazy { Shield(c).also { it.live = false; it.addView(front, FrameLayout.LayoutParams(-1, -1)) } }
    private var pageOnlyState by mutableStateOf(false)
    var pageOnly: Boolean
        get() = pageOnlyState
        set(x) { pageOnlyState = x; frontShield.live = x }
    /** The sign-in page did not come (no network). */
    var failed by mutableStateOf(false)
        private set
    private var last = ""
    /** The hidden page is made when the first page of the portal is asked for. */
    var hiddenOn by mutableStateOf(false)

    // ---------------------------------------------------------------- the pages

    @SuppressLint("SetJavaScriptEnabled")
    private fun create(front: Boolean): WebView = WebView(c).apply {
        // a store of its own where the phone's WebView has one: the sessions are not shared with Pulse's browser
        if (OWN_STORE) runCatching { WebViewCompat.setProfile(this, PROFILE) }
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            userAgentString = userAgentString.replace("; wv", "")
            if (front) { useWideViewPort = true; loadWithOverviewMode = true; javaScriptCanOpenWindowsAutomatically = true }
        }
        cookies().setAcceptCookie(true)
        bringBack()
        if (front) cookies().setAcceptThirdPartyCookies(this, true)
        addJavascriptInterface(Saver(), "BZ")
        webChromeClient = Chrome(front)
        setDownloadListener { url, ua, cd, mime, _ -> download(this, url, ua, cd, mime.orEmpty()) }
    }

    private fun open(what: String, name: String) { failed = false; if (what != "check") pageOnly = false; shown = what; title = name; host = "" }

    /** Signing in to GSB through the portal; the address comes from GSB itself. */
    fun signIn(url: String) { last = url; failed = false; load(front, url) }
    fun again() { failed = false; if (last.isNotEmpty()) load(front, last) }
    fun sign(js: String, then: ((String?) -> Unit)? = null) { if (isBelow(front.url, LOGIN_HOST)) front.evaluateJavascript(js) { then?.invoke(it) } }
    /** What was typed into the app's own sign-in screen goes into the page and is sent there. */
    fun password(id: String, pass: String) { filled = id; m.store.keepLogin(id, pass); sign(LOGIN_JS + "(" + JSONObject.quote(id) + "," + JSONObject.quote(pass) + ")") }
    /** The portal's own app, where the sign-in is approved; null when it is not on the phone. */
    fun portalApp(): Intent? = c.packageManager.getLaunchIntentForPackage("tr.gov.turkiye.edevlet.kapisi")?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    /** Filling the sign-in page in is tried once for each opening; [fill] off: another account is wanted. */
    private var fill = true
    private var filled = ""
    val fills get() = fill && filled.isEmpty()
    private val nonce = UUID.randomUUID().toString()
    fun openGsb(own: Boolean = true) { fill = own; filled = ""; open("gsb", tr("e-Devlet sign-in", "e-Devlet girişi")); front.loadUrl("about:blank") }
    fun openPortal() { fill = true; filled = ""; open("portal", tr("e-Devlet sign-in", "e-Devlet girişi")); signIn("https://giris.turkiye.gov.tr/Giris/gir") }

    /** Signing in to a service that asks e-Devlet itself (e-Nabız): its own page starts the sign-in and is where e-Devlet comes back to, so all of it is one way through one page. */
    fun openSite(url: String, name: String) { fill = true; filled = ""; vias = 2; site = Uri.parse(url).host.orEmpty().removePrefix("www."); open("site", name); signIn(url) }
    private var site = ""
    private var vias = 0
    /** Counts the pages of the sign-in: one that has settled away from e-Devlet's sign-in is the end of it. */
    private var turn = 0
    private fun signedIn() { if (shown != "portal" && shown != "site") return; keepCookies(); close(); m.portalOpen() }
    /** The sign-in screen has waited long with nothing to draw: the page itself is shown, never an endless wait. */
    fun stuck() { if (shown == "gsb" || shown == "portal" || shown == "site") pageOnly = true }

    fun close() {
        if (shown == "check") { shown = ""; shield.live = false; return }
        shown = ""
        front.loadUrl("about:blank")
    }

    fun back() {
        // the app's own sign-in screen has nothing to go back to; the page behind it does
        if (shown != "check" && pageOnly && !front.url.isNullOrEmpty() && !front.canGoBack()) { pageOnly = false; return }
        val w = if (shown == "check") hidden else front
        if ((shown == "check" || pageOnly) && w.canGoBack()) { w.goBack(); return }
        val check = shown == "check"
        close()
        if (check) m.portal.stopped()
    }

    fun reload() = (if (shown == "check") hidden else front).reload()

    /** Shows the hidden page itself: for an identity check, or when the user asks for it (a picture with a security code is not in the app's own drawing). */
    fun reveal(name: String = tr("Identity check", "Kimlik doğrulama"), byUser: Boolean = false) {
        open("check", name)
        host = Uri.parse(hidden.url ?: "").host.orEmpty()
        shield.live = true
        asked = byUser
    }
    private var asked = false

    /** Back from the bank's or the operator's app: the page looks again whether the user has approved. */
    fun resumed() {
        val w = when (shown) { "" -> return; "check" -> hidden; else -> front }
        w.evaluateJavascript("(function(){try{window.dispatchEvent(new Event('focus'));document.dispatchEvent(new Event('visibilitychange'))}catch(e){}})()", null)
    }

    fun destroy() {
        chosen?.onReceiveValue(null)
        chosen = null
        ask?.answer(false)
        main.removeCallbacksAndMessages(null)
        if (frontMaker.isInitialized()) { (front.parent as? ViewGroup)?.removeView(front); front.destroy() }
        if (hiddenMaker.isInitialized()) { (hidden.parent as? ViewGroup)?.removeView(hidden); hidden.destroy() }
    }

    /** App links of the portal (approving in another app). Never a window of Pulse itself, and no rights handed on. */
    private fun outside(w: WebView, url: String) {
        runCatching {
            val i = if (url.startsWith("intent:")) Intent.parseUri(url, Intent.URI_INTENT_SCHEME) else Intent(Intent.ACTION_VIEW, Uri.parse(url))
            i.addCategory(Intent.CATEGORY_BROWSABLE)
            i.component = null
            i.selector = null
            i.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            if (i.`package` == c.packageName) return
            if (runCatching { c.startActivity(i) }.isSuccess) return
            val fallback = i.getStringExtra("browser_fallback_url")
            if (fallback != null && fallback.startsWith("https://")) w.loadUrl(fallback)
            else i.`package`?.let { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$it")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }.onFailure { m.toast(tr("It could not be opened", "Açılamadı")) }
    }

    private fun stays(u: String) = u.startsWith("http") || u.startsWith("about:") || u.startsWith("blob:") || u.startsWith("data:")

    /** True on the sign-in page, where "Stay signed in" is offered. */
    val signing get() = (shown == "gsb" || shown == "portal" || shown == "site") && host == LOGIN_HOST
    fun stay(on: Boolean) { m.store.stay = on; if (on) front.evaluateJavascript(KEEP_JS + "('$nonce')", null) }

    private fun loginPage(w: WebView) {
        val l = m.store.login()
        if (filled.isNotEmpty()) {
            // the page is back with its password box: the password was refused, and is not sent a second time
            val id = filled
            w.evaluateJavascript("!!document.querySelector('input[type=password]')") { r -> if (r == "true" && filled == id) { m.store.dropLogin(id); filled = "-" } }
        } else if (fill && l != null) {
            w.evaluateJavascript(LOGIN_JS + "(" + JSONObject.quote(l.first) + "," + JSONObject.quote(l.second) + ")") { r -> if (r == "true") filled = l.first }
            return
        }
        if (m.store.stay) w.evaluateJavascript(KEEP_JS + "('$nonce')", null)
    }

    private inner class FrontClient : WebViewClient() {
        /** GSB sends the user back with a token in the address: the page is not opened, the token is checked with GSB. */
        private fun caught(u: String): Boolean {
            if (shown != "gsb" || ("edevlet/?token" !in u && "edevlet?token" !in u)) return false
            val t = runCatching { Uri.parse(u).getQueryParameter("token") }.getOrNull() ?: Regex("token=([^&#]+)").find(u)?.groupValues?.get(1)?.let { Uri.decode(it) } ?: return false
            front.stopLoading()
            title = tr("Checking…", "Doğrulanıyor…")
            shown = "gsb-check"
            m.verify(t)
            return true
        }

        private fun go(w: WebView, u: String): Boolean { if (!stays(u)) { outside(w, u); return true }; return caught(u) }
        override fun shouldOverrideUrlLoading(w: WebView, r: WebResourceRequest) = go(w, r.url.toString())
        @Deprecated("Deprecated in Java") override fun shouldOverrideUrlLoading(w: WebView, u: String) = go(w, u) // Android 5 and 6 call this one

        override fun onPageStarted(w: WebView, u: String, icon: Bitmap?) {
            if (caught(u)) return
            turn++
            host = if (u.startsWith("about:")) "" else (if (u.startsWith("https://")) "" else "http: ") + Uri.parse(u).host.orEmpty()
            if (m.dark) w.evaluateJavascript(DARK_JS, null)
        }

        override fun onReceivedError(w: WebView, r: WebResourceRequest, e: android.webkit.WebResourceError) { if (r.isForMainFrame) failed = true }

        override fun onPageFinished(w: WebView, u: String) {
            cookies().flush()
            if (!u.startsWith("about:") && m.dark) w.evaluateJavascript(DARK_JS, null)
            if (signing && isBelow(u, LOGIN_HOST)) loginPage(w)
            val at = ++turn
            if (shown == "portal" && isBelow(u, "turkiye.gov.tr") && !isBelow(u, LOGIN_HOST)) {
                // the portal's page after the sign-in; an address on the way there ("…/giris…") moves on by itself, and counts when it does not
                if ("giris" !in u.lowercase()) signedIn() else main.postDelayed({ if (at == turn) signedIn() }, 2500)
            }
            if (shown == "site" && isBelow(u, site)) {
                // the service's own page: its e-Devlet form is sent; with no such form the user is inside
                w.evaluateJavascript(IN_JS) { r ->
                    if (at != turn || shown != "site") return@evaluateJavascript
                    if (r == "true") signedIn()
                    else if (vias-- > 0) w.evaluateJavascript(VIA_JS) { x -> if (x != "true" && at == turn) main.postDelayed({ if (at == turn) signedIn() }, 1500) }
                    else pageOnly = true
                }
            }
        }
    }

    private inner class HiddenClient : WebViewClient() {
        private fun go(w: WebView, u: String): Boolean { if (!stays(u)) { outside(w, u); return true }; return false }
        override fun shouldOverrideUrlLoading(w: WebView, r: WebResourceRequest) = go(w, r.url.toString())
        @Deprecated("Deprecated in Java") override fun shouldOverrideUrlLoading(w: WebView, u: String) = go(w, u)

        override fun onReceivedError(w: WebView, r: WebResourceRequest, e: android.webkit.WebResourceError) { if (r.isForMainFrame) main.post { m.portal.failed() } }

        override fun onPageStarted(w: WebView, u: String, icon: Bitmap?) {
            if (shown == "check") host = Uri.parse(u).host.orEmpty()
            m.portal.started()
        }

        override fun onPageFinished(w: WebView, u: String) {
            cookies().flush()
            if (u.startsWith("about:")) return
            if (shown == "check" && !asked && ownPage(u) && "giris.turkiye.gov.tr" !in u && !checkPage(u)) close()
            if (ownPage(u) && "giris.turkiye.gov.tr" !in u) keepCookies()
            // the app reads and fills only pages of the portal; any other one is shown to the user as it is
            if ("giris.turkiye.gov.tr" !in u && "/Giris" !in u && (checkPage(u) || !ownPage(u))) { if (shown.isEmpty() && m.portal.active) reveal() }
            else m.portal.finished(u)
        }
    }

    private inner class Chrome(val front: Boolean) : WebChromeClient() {
        private fun put(a: PageAsk): Boolean { ask?.answer(false); ask = a; return true }
        override fun onJsAlert(w: WebView, u: String?, t: String?, r: JsResult) = put(PageAsk(t.orEmpty(), false, null, r))
        override fun onJsConfirm(w: WebView, u: String?, t: String?, r: JsResult) = put(PageAsk(t.orEmpty(), true, null, r))
        override fun onJsPrompt(w: WebView, u: String?, t: String?, d: String?, r: JsPromptResult) = put(PageAsk(t.orEmpty(), true, d.orEmpty(), r))
        override fun onProgressChanged(w: WebView, p: Int) { if (front || shown == "check") progress = p }
        override fun onShowFileChooser(w: WebView, cb: ValueCallback<Array<Uri>>, p: FileChooserParams): Boolean {
            chosen?.onReceiveValue(null)
            chosen = cb
            chooser = p.createIntent()
            return true
        }
    }

    fun picked(uris: Array<Uri>?) { chosen?.onReceiveValue(uris); chosen = null }

    // ---------------------------------------------------------------- documents

    /** The downloads the user started: a number used once, the name and the kind of the file. */
    private val waiting = ConcurrentHashMap<String, Pair<String, String>>()

    private fun download(w: WebView, url: String, ua: String, cd: String?, mime: String) {
        val name = URLUtil.guessFileName(url, cd, mime.ifEmpty { "application/pdf" })
        if (Build.VERSION.SDK_INT < 29 && ContextCompat.checkSelfPermission(c, android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) { waitingForStorage = { download(w, url, ua, cd, mime) }; return }
        if (url.startsWith("blob:") || url.startsWith("data:")) {
            if (!ownPage(w.url)) { m.toast(tr("It could not be downloaded", "İndirilemedi")); return }
            val id = UUID.randomUUID().toString()
            waiting[id] = name to mime.ifEmpty { "application/pdf" }
            w.evaluateJavascript("(function(){fetch(" + JSONObject.quote(url) + ").then(function(r){return r.blob()}).then(function(b){var f=new FileReader();f.onload=function(){BZ.save('$id',f.result.split(',')[1])};f.readAsDataURL(b)}).catch(function(e){BZ.err('$id')})})()", null)
            return
        }
        if (!url.startsWith("https://")) { m.toast(tr("It could not be downloaded", "İndirilemedi")); return }
        runCatching {
            val r = DownloadManager.Request(Uri.parse(url)).addRequestHeader("User-Agent", ua).setTitle(name)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED).setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
            if (mime.isNotEmpty()) r.setMimeType(mime)
            cookies().getCookie(url)?.let { r.addRequestHeader("Cookie", it) }
            w.url?.let { r.addRequestHeader("Referer", it) }
            (c.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(r)
        }.onSuccess { m.toast(tr("Downloading: ", "İndiriliyor: ") + name) }.onFailure { m.toast(tr("It could not be downloaded", "İndirilemedi")) }
    }

    /** A picture of the page the app drew itself is asked for (the museum card's code): [then] gets it once. */
    fun picture(js: String, then: (ByteArray?) -> Unit) {
        val w = hidden
        if (!ownPage(w.url)) { then(null); return }
        val id = UUID.randomUUID().toString()
        shots[id] = then
        w.evaluateJavascript("$js('$id')", null)
        main.postDelayed({ shots.remove(id)?.invoke(null) }, 9000)
    }
    private val shots = ConcurrentHashMap<String, (ByteArray?) -> Unit>()

    /** The one thing a page can call. It answers only to a download started above on a page of the portal or GSB, once. */
    inner class Saver {
        @JavascriptInterface fun shot(id: String?, data: String?) { val f = shots.remove(id ?: return) ?: return; val b = runCatching { Base64.decode(data.orEmpty(), Base64.DEFAULT) }.getOrNull()?.takeIf { it.size in 60..4_000_000 }; main.post { f(b) } }
        @JavascriptInterface fun save(id: String?, data: String?) {
            val (name, mime) = waiting.remove(id ?: return) ?: return
            runCatching { store(name, mime, Base64.decode(data.orEmpty(), Base64.DEFAULT)) }
                .onSuccess { u -> main.post { m.toast(tr("Saved: ", "İndirildi: ") + name); if (u != null) runCatching { c.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(u, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)) } } }
                .onFailure { main.post { m.toast(tr("It could not be downloaded", "İndirilemedi")) } }
        }
        /** The sign-in page's number and password, when "Stay signed in" is on; [n] is known only to the script put into that page. */
        @JavascriptInterface fun keep(n: String?, id: String?, pass: String?) { if (n == nonce) main.post { if (isBelow(front.url, LOGIN_HOST)) m.store.keepLogin(id.orEmpty().trim(), pass.orEmpty()) } }
        @JavascriptInterface fun err(id: String?) { if (waiting.remove(id ?: return) != null) main.post { m.toast(tr("It could not be downloaded", "İndirilemedi")) } }
    }

    private fun store(name: String, mime: String, bytes: ByteArray): Uri? {
        if (Build.VERSION.SDK_INT >= 29) {
            val v = ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, name); put(MediaStore.MediaColumns.MIME_TYPE, mime) }
            val u = c.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v) ?: throw Exception()
            (c.contentResolver.openOutputStream(u) ?: throw Exception()).use { it.write(bytes) }
            return u
        }
        @Suppress("DEPRECATION") val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        dir.mkdirs()
        File(dir, File(name).name).writeBytes(bytes)
        return null
    }

    // ---------------------------------------------------------------- the portal's session

    private val canKeep by lazy { runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.GET_COOKIE_INFO) }.getOrDefault(false) }

    /** The session's cookies have no date, so the WebView forgets them when the app is closed or updated; they are kept with everything they came with. */
    fun keepCookies() {
        if (!canKeep) return
        val all = JSONArray()
        for (u in COOKIE_PAGES) runCatching { CookieManagerCompat.getCookieInfo(cookies(), u).forEach { all.put(JSONArray().put(u).put(it)) } }
        if (all.length() > 0) m.store.cookies = all.toString()
    }

    private var brought = false
    private var isReady = false
    private val queue = LinkedHashMap<WebView, String>()
    private fun ready() { if (isReady) return; isReady = true; queue.forEach { (w, u) -> w.loadUrl(u) }; queue.clear() }
    /** Opens an address once the kept session is back in place. */
    fun load(w: WebView, u: String) { if (isReady) w.loadUrl(u) else queue[w] = u }
    private fun bringBack() {
        if (brought) return
        brought = true
        val cm = cookies()
        val a = if (canKeep) runCatching { JSONArray(m.store.cookies) }.getOrNull() else null
        if (a == null || a.length() == 0) { ready(); return }
        // the cookies are written in the background: a page asked for before they are there would open signed out
        var left = a.length()
        main.postDelayed({ ready() }, 1500)
        for (i in 0 until a.length()) {
            val u = a.getJSONArray(i).getString(0); val line = a.getJSONArray(i).getString(1)
            val name = line.substringBefore('=').trim()
            // what is there already is newer
            if (cm.getCookie(u).orEmpty().split(';').none { it.substringBefore('=').trim() == name }) cm.setCookie(u, line) { if (--left == 0) ready() } else if (--left == 0) ready()
        }
        cm.flush()
    }

    /** Ends the portal's session on this phone. Without an own store only the cookies of these services go, never the ones of Pulse's browser. */
    fun forget() {
        val cm = cookies()
        m.store.cookies = ""
        if (OWN_STORE) { cm.removeAllCookies(null); cm.flush(); return }
        for (h in listOf("www.turkiye.gov.tr", "giris.turkiye.gov.tr", "m.turkiye.gov.tr", "gsbbizapi.gsb.gov.tr", "gsbbiz.gsb.gov.tr", "enabiz.gov.tr", "muze.gov.tr")) {
            val names = listOf("https://$h/", "https://$h/Giris/gir", "https://$h/Giris/").flatMap { u -> cm.getCookie(u).orEmpty().split(";").map { it.substringBefore('=').trim() } }.filter { it.isNotEmpty() }.toSet()
            val parent = h.substringAfter('.')
            for (n in names) for (path in listOf("/", "/Giris", "/Giris/")) for (d in listOf("", "; Domain=$h", "; Domain=.$h", "; Domain=.$parent"))
                cm.setCookie("https://$h$path", "$n=; Max-Age=0; Path=$path; Secure$d")
        }
        cm.flush()
        if (listOf("https://www.turkiye.gov.tr/", "https://giris.turkiye.gov.tr/Giris/gir").any { !cm.getCookie(it).isNullOrBlank() })
            m.toast(tr("Some of the portal's cookies stayed; clear them in the browser's settings", "Portalın bazı çerezleri kaldı; tarayıcı ayarlarından temizle"))
    }

    private companion object {
        const val PROFILE = "tcmini"
        const val LOGIN_HOST = "giris.turkiye.gov.tr"
        val COOKIE_PAGES = listOf("https://www.turkiye.gov.tr/", "https://giris.turkiye.gov.tr/Giris/gir", "https://gsbbiz.gsb.gov.tr/", "https://gsbbizapi.gsb.gov.tr/",
            "https://enabiz.gov.tr/", "https://muze.gov.tr/")
        val OWN_STORE by lazy { runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE) }.getOrDefault(false) }
        fun cookies(): CookieManager = if (OWN_STORE) ProfileStore.getInstance().getOrCreateProfile(PROFILE).cookieManager else CookieManager.getInstance()
    }
}
