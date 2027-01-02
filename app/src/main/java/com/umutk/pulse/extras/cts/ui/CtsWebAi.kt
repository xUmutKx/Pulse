package com.umutk.pulse.extras.cts.ui

import android.content.Context
import android.webkit.WebView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine

/** The page now in [w] is being left for another: until the new one stands there, nothing is read from it (the last question's answer came back for the next one). */
internal fun ctsLeave(w: WebView) { runCatching { w.evaluateJavascript("window.__ctsOld=1", null) } }

/** Counts the times the web pages' process died, so a page that worked unseen is made again (several pages die together: counted once). */
internal object CtsDead {
    var count by mutableStateOf(0)
    private var at = 0L
    fun now() { val t = android.os.SystemClock.uptimeMillis(); if (t - at > 1500) { at = t; count++ } }
}

/**
 * ChatGPT, DeepSeek and Gemini asked in the background: their site opens unseen, signed out (ChatGPT and Gemini answer with no account;
 * a kept sign-in still counts), the question is typed into its box and sent, and the reply is read as it grows and shown in CTS's own answer box.
 */
internal object CtsWebAi {
    fun isWeb(src: String) = CtsAiExport.targets.any { it.id == src }
    fun target(src: String) = CtsAiExport.targets.firstOrNull { it.id == src }
    fun title(src: String) = target(src)?.name ?: if (src == "pulse") "Pulse AI" else com.umutk.pulse.tr("Google AI Mode", "Google Yapay Zeka Modu")
    /** The header's name: the chosen AI, and the one that answered when that one only works signed in (DeepSeek). */
    fun label(src: String, via: String) = if (via.isEmpty() || via == src || !isWeb(src)) title(src) else title(src) + " → " + title(via)
    fun startUrl(src: String) = when (src) { "deepseek" -> "https://chat.deepseek.com/"; else -> "https://chatgpt.com/" }
    /** The site that answers with no account (ChatGPT has a signed-out mode; DeepSeek has none), tried after the chosen one when it is switched on. */
    val guests = listOf("chatgpt")
    fun next(tried: Set<String>) = guests.firstOrNull { it !in tried && CtsOpt.aiOn(it) }

    /**
     * The hidden page the question is typed into: its own WebView (not the results' one, whose dark and banner scripts broke these
     * sites' layout), the phone's real Chrome version without the WebView marks (a mismatch made the sites' bot checks loop),
     * no X-Requested-With header (Google turns away pages that carry an app's name), and drawn while offscreen so the page keeps running.
     */
    fun view(c: Context): WebView = WebView(c).apply {
        setBackgroundColor(android.graphics.Color.BLACK)
        val s = settings
        s.javaScriptEnabled = true; s.domStorageEnabled = true
        @Suppress("DEPRECATION") runCatching { s.databaseEnabled = true }
        s.blockNetworkImage = true
        s.mediaPlaybackRequiresUserGesture = true
        s.offscreenPreRaster = true
        s.useWideViewPort = true; s.loadWithOverviewMode = true
        s.userAgentString = runCatching { android.webkit.WebSettings.getDefaultUserAgent(c) }.getOrDefault(s.userAgentString)
            .replace("; wv)", ")").replace(Regex("""Version/[\d.]+ """), "")
        runCatching {
            if (androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST))
                androidx.webkit.WebSettingsCompat.setRequestedWithHeaderOriginAllowList(s, emptySet())
        }
        runCatching { val cm = android.webkit.CookieManager.getInstance(); cm.setAcceptCookie(true); cm.setAcceptThirdPartyCookies(this, true) }
        webViewClient = object : android.webkit.WebViewClient() {
            // every step of the site stays in this hidden page (an app link or a new window would leave it)
            override fun shouldOverrideUrlLoading(v: WebView?, r: android.webkit.WebResourceRequest?): Boolean {
                val u = r?.url ?: return false
                return u.scheme != "https" && u.scheme != "http"
            }
            override fun onRenderProcessGone(v: WebView?, d: android.webkit.RenderProcessGoneDetail?): Boolean = true
        }
        webChromeClient = android.webkit.WebChromeClient()
    }

    /**
     * One step of the flow, run again and again on the page: closes the "log in" prompts, puts the picture in the site's own file field (when there is one to
     * send), types the question once, sends it, then reports the newest reply. With a picture the question never goes without it: the page says "pic" until
     * [picture] has given it, and "nopic" when the site would not take it.
     */
    fun script(src: String, prompt: String, pic: Boolean = false): String =
        STEP.replace("__PIC__", pic.toString()).replace("__T__", org.json.JSONObject.quote(src)).replace("__P__", org.json.JSONObject.quote(prompt))

    /** Hands the page the picture (JPEG, base64) once; [script] attaches it. */
    fun picture(b64: String) = "window.__ctsPic='$b64';1"

    /**
     * The picture [b64] and the question put into Google's own AI Mode page in [w], as a person adds a photo there; true once it is sent. The page's
     * own upload makes the picture part of the question (an address with only the picture's number gave answers that never saw it).
     */
    suspend fun askGoogle(w: WebView, prompt: String, b64: String, turkish: Boolean): Boolean {
        runCatching { w.onResume(); w.resumeTimers(); w.visibility = android.view.View.VISIBLE }
        ctsLeave(w)
        w.loadUrl("https://www.google.com/search?udm=50&hl=" + (if (turkish) "tr" else "en"))
        val js = script("google", prompt, true)
        repeat(130) { n ->
            delay(if (n == 0) 350 else 250)
            // the page before this one is still up for a moment: nothing is typed into it
            if (w.url?.contains("udm=50") != true && w.url?.contains("/sorry/") != true) return@repeat
            val got = kotlinx.coroutines.withTimeoutOrNull(3000) { suspendCancellableCoroutine<String> { cont ->
                runCatching { w.evaluateJavascript(js) { raw -> if (cont.isActive) cont.resumeWith(Result.success(runCatching { org.json.JSONArray("[" + raw + "]").getString(0) }.getOrDefault(""))) } }
                    .onFailure { if (cont.isActive) cont.resumeWith(Result.success("")) }
            } } ?: ""
            when (runCatching { org.json.JSONObject(got).optString("s") }.getOrDefault("")) {
                "pic" -> w.evaluateJavascript(picture(b64), null)
                "sent" -> return true
                "login", "nopic" -> return false
            }
        }
        return false
    }

    private const val STEP = """(function(){var P=__P__,T=__T__,PIC=__PIC__;
if(window.__ctsOld)return JSON.stringify({s:'wait'});
var S=window.__ctsAi||(window.__ctsAi={sent:false,base:-1,at:0,t0:Date.now()});
var C={chatgpt:{box:'#prompt-textarea,div.ProseMirror[contenteditable=true],textarea[name=prompt-textarea],textarea',send:'#composer-submit-button,button[data-testid="send-button"],button[aria-label*="Send" i],button[aria-label*="önder" i]',ans:'[data-message-author-role="assistant"]',busy:'button[data-testid="stop-button"],#composer-submit-button[aria-label*="Stop" i],button[aria-label*="Stop streaming" i],button[aria-label*="durdur" i]'},
google:{box:'textarea,[contenteditable=true]',send:'button[aria-label="Send"],button[aria-label*="önder" i],button[data-xid*="send" i]',ans:'#ctsNoAnswer',busy:''},
deepseek:{box:'textarea#chat-input,textarea',send:'div[role=button][aria-disabled="false"],button[type=submit]',ans:'.ds-markdown',busy:''}}[T];
function q(s){try{return document.querySelector(s)}catch(e){return null}}
function qa(s){try{return Array.prototype.slice.call(document.querySelectorAll(s))}catch(e){return []}}
function seen(e){return !!(e&&(e.offsetWidth||e.offsetHeight||e.getClientRects().length))}
function say(o){return JSON.stringify(o)}
var no=/^(stay logged out|oturumu kapal. tut|[çc].k.[şs] yapm[ıi][şs] olarak kal|oturum açmadan devam et|continue (without|as guest)|not now|[şs]imdi de[ğg]il|maybe later|daha sonra|no thanks|hay[ıi]r,? te[şs]ekk[üu]rler|dismiss|try without signing in|use without (an )?account|hesap olmadan (dene|kullan))$/i;
qa('[role=dialog] a,[role=dialog] button,[role=dialog] [role=button],a,button').some(function(x){var w=(x.innerText||x.getAttribute('aria-label')||'').trim().replace(/\s+/g,' ');if(w.length<40&&no.test(w)&&seen(x)){x.click();return true}return false});
if(/\/auth\/(login|signin)|auth\.openai\.com|sign_in|\/log-?in|accounts\.google\.com\/(v3\/)?signin|ServiceLogin|google\.[a-z.]+\/sorry/i.test(location.href))return say({s:'login'});
function send(){return qa(C.send).filter(function(x){return seen(x)&&!x.disabled&&x.getAttribute('aria-disabled')!='true'&&!(C.busy&&(function(){try{return x.matches(C.busy)}catch(e){return false}})())})[0]}
function enter(b){var o={key:'Enter',code:'Enter',keyCode:13,which:13,bubbles:true,cancelable:true};b.dispatchEvent(new KeyboardEvent('keydown',o));b.dispatchEvent(new KeyboardEvent('keypress',o));b.dispatchEvent(new KeyboardEvent('keyup',o))}
function thumbs(){return qa('img').filter(function(i){return /^(blob:|data:image\/(jpe?g|png|webp))/.test(i.src||'')&&seen(i)}).length+qa('[style*="blob:"]').filter(seen).length}
function data(){var s=atob(window.__ctsPic),y=new Uint8Array(s.length);for(var k=0;k<s.length;k++)y[k]=s.charCodeAt(k);var d=new DataTransfer();d.items.add(new File([y],'picture.jpg',{type:'image/jpeg'}));return d}
function field(){var l=qa('input[type=file]').filter(function(i){return !i.disabled});return l.filter(function(i){return /image/.test(i.accept)&&!i.capture})[0]||l.filter(function(i){return !i.accept})[0]}
function attach(b){var i=field();if(i&&!S.paste){i.files=data().files;i.dispatchEvent(new Event('input',{bubbles:true}));i.dispatchEvent(new Event('change',{bubbles:true}))}
else{b.focus();b.dispatchEvent(new ClipboardEvent('paste',{clipboardData:data(),bubbles:true,cancelable:true}))}}
if(!S.sent){var b=qa(C.box).filter(seen)[0]||q(C.box);
if(!b){if(Date.now()-S.t0>15000&&q('input[type=password],input[type=email]'))return say({s:'login'});return say({s:'wait'})}
if(PIC&&!S.has){
if(!window.__ctsPic)return say({s:'pic'});
if(!S.att){if(!field()&&Date.now()-S.t0<5000)return say({s:'wait'});S.th=thumbs();S.att=S.a0=Date.now();attach(b);return say({s:'pic+'})}
if(thumbs()>S.th){S.has=Date.now();return say({s:'pic+'})}
if(Date.now()-S.a0>24000)return say({s:'nopic'});
if(Date.now()-S.att>6000){S.att=Date.now();S.paste=!S.paste;attach(b)}
return say({s:'pic+'})}
if(!S.typed){if(S.base<0)S.base=qa(C.ans).length;b.focus();
if(b.tagName=='TEXTAREA'){Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype,'value').set.call(b,P);b.dispatchEvent(new Event('input',{bubbles:true}))}
else{document.execCommand('selectAll',false,null);document.execCommand('insertText',false,P);if(!(b.innerText||'').trim()){b.textContent=P}b.dispatchEvent(new InputEvent('input',{bubbles:true,data:P,inputType:'insertText'}))}
S.typed=Date.now();return say({s:'typed'})}
if(Date.now()-S.typed<(PIC?1300:500))return say({s:'typed'});
var sb=send();
if(PIC&&(!sb||qa('[role=progressbar]').some(seen))&&Date.now()-S.typed<20000)return say({s:'typed'});
if(sb)sb.click();else enter(b);
S.sent=true;S.at=Date.now();return say({s:'sent'})}
var a=qa(C.ans);
if(a.length<=S.base){if(T!='google'&&Date.now()-S.at>12000&&S.retry!=1){S.retry=1;var s2=send();if(s2)s2.click();else{var b3=q(C.box);if(b3)enter(b3)}}return say({s:'sent'})}
var l=a[a.length-1];var tx=(l.innerText||'').trim().replace(/^(ChatGPT said:|ChatGPT dedi ki:)\s*/i,'');
return say({s:'read',t:tx,busy:C.busy?!!qa(C.busy).filter(seen)[0]:false})})()"""
}

/**
 * The reply of [src] to [prompt], read from its page opened unseen (no account needed for ChatGPT and Gemini). A site that only works
 * signed in (DeepSeek), or that gives nothing (or does not take [pic], the picture asked about; [wait]: it is still being made), hands the question to the next one that works signed out; the answer says which one answered.
 */
@Composable
internal fun rememberWebAiAnswer(src: String, prompt: String, retry: Int, pic: String? = null, wait: Boolean = false): CtsAnswer {
    var text by remember(src, prompt, retry) { mutableStateOf("") }
    var failed by remember(src, prompt, retry) { mutableStateOf(false) }
    var done by remember(src, prompt, retry) { mutableStateOf(false) }
    var site by remember(src, prompt, retry) { mutableStateOf(src) }
    var tried by remember(src, prompt, retry) { mutableStateOf(setOf(src)) }
    var view by remember(src, prompt, retry) { mutableStateOf<WebView?>(null) }
    val on = CtsWebAi.isWeb(src) && prompt.isNotBlank() && !done && !wait
    // drawn in a 1 dp corner at almost no opacity: a page that is never drawn (alpha 0, height 0) stops its animation frames and the
    // reply never appeared; this one runs like a page on screen and still cannot be seen
    if (on) Box(Modifier.size(1.dp).clipToBounds()) {
        key(site) {
            AndroidView(factory = { c -> CtsWebAi.view(c).also { w -> w.loadUrl(CtsWebAi.startUrl(site)); view = w } },
                onRelease = { w -> runCatching { w.stopLoading(); w.destroy() } },
                modifier = Modifier.requiredSize(412.dp, 760.dp).graphicsLayer { alpha = 0.01f })
        }
    }
    LaunchedEffect(view, site, prompt, retry, pic) {
        val w = view ?: return@LaunchedEffect
        if (!CtsWebAi.isWeb(src) || prompt.isBlank() || wait) return@LaunchedEffect
        runCatching { w.onResume(); w.resumeTimers() }
        val js = CtsWebAi.script(site, prompt, pic != null)
        var last = ""; var seenAny = false
        // the next site that works signed out, or the end (then Pulse's own answer is shown)
        fun giveUp() {
            runCatching { w.stopLoading(); w.onPause() }
            val n = CtsWebAi.next(tried)
            if (n != null && !seenAny) { tried = tried + n; view = null; site = n } else { failed = text.isEmpty(); done = true }
        }
        val t0 = android.os.SystemClock.uptimeMillis(); var stable = 0L
        repeat(400) { n ->
            delay(if (n == 0) 700 else 400)
            val now = android.os.SystemClock.uptimeMillis()
            // a page that was let go (the source changed) never answers its script: the wait ends after 3 s instead of hanging
            val got = kotlinx.coroutines.withTimeoutOrNull(3000) { suspendCancellableCoroutine<String> { cont ->
                runCatching { w.evaluateJavascript(js) { raw -> if (cont.isActive) cont.resumeWith(Result.success(runCatching { org.json.JSONArray("[" + raw + "]").getString(0) }.getOrDefault(""))) } }
                    .onFailure { if (cont.isActive) cont.resumeWith(Result.success("")) }
            } } ?: ""
            val o = runCatching { org.json.JSONObject(got) }.getOrNull()
            when (o?.optString("s")) {
                "pic" -> pic?.let { w.evaluateJavascript(CtsWebAi.picture(it), null) }
                "login", "nopic" -> { giveUp(); return@LaunchedEffect }
                "read" -> {
                    val t = ctsDropEcho(o.optString("t"), prompt)
                    if (t.isNotEmpty()) { seenAny = true; if (t != text) text = t; if (t != last || o.optBoolean("busy")) stable = now; last = t }
                    if (seenAny && now - stable >= 3000) { done = true; runCatching { w.stopLoading(); w.onPause() }; return@LaunchedEffect }
                }
            }
            // a slow site: after 15 s (45 with a picture to upload) with no word of an answer the next source is asked
            if (now - t0 >= (if (pic != null) 45_000 else 16_000) && !seenAny) { giveUp(); return@LaunchedEffect }
        }
        failed = text.isEmpty()
        done = true
    }
    return CtsAnswer(text, failed, emptyList(), done, if (CtsWebAi.isWeb(src)) site else "")
}
