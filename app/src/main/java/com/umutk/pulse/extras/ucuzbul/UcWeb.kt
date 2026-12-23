package com.umutk.pulse.extras.ucuzbul

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONTokener
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit

/** At most four hidden pages at a time: each one is a whole browser page. */
private val gate = Semaphore(4)

@SuppressLint("SetJavaScriptEnabled")
private fun setup(w: WebView) {
    w.settings.javaScriptEnabled = true
    w.settings.domStorageEnabled = true
    w.settings.allowFileAccess = false
    w.settings.allowContentAccess = false
    CookieManager.getInstance().setAcceptCookie(true)
    CookieManager.getInstance().setAcceptThirdPartyCookies(w, true)
}

/** Only https pages stay in the app's own browser; app links and plain http are not followed. */
private open class HttpsOnly : WebViewClient() {
    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = request.url.scheme != "https"
    @Deprecated("Deprecated in Java") override fun shouldOverrideUrlLoading(view: WebView, url: String) = !url.startsWith("https://") // Android 5 and 6 call this one
}

/**
 * Loads a shop page that builds itself with JavaScript in a hidden WebView and waits until [js] gives a steady answer ("count\u0001data").
 * Never from the main thread.
 */
internal fun render(url: String, js: String, timeoutMs: Long = 14_000): String {
    val ctx = Uc.app ?: throw Exception(tr("browser not ready", "tarayıcı hazır değil"))
    gate.acquire()
    try {
        val main = Handler(Looper.getMainLooper())
        val latch = CountDownLatch(1)
        var result = ""
        var web: WebView? = null
        var done = false
        fun finish() {
            if (done) return
            done = true
            web?.destroy()
            web = null
            latch.countDown()
        }
        main.post {
            // the wait below already gave up: no page is opened for nobody
            if (done) return@post
            try {
                val w = WebView(ctx)
                web = w
                setup(w)
                w.settings.blockNetworkImage = true
                w.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(4000, View.MeasureSpec.EXACTLY))
                w.layout(0, 0, 1080, 4000)
                w.webViewClient = HttpsOnly()
                w.loadUrl(url)
                val start = System.currentTimeMillis()
                var last = -1
                var stable = 0
                val poll = object : Runnable {
                    override fun run() {
                        val cur = web ?: return
                        cur.evaluateJavascript("(function(){try{window.scrollBy(0,900);$js}catch(e){return '0\\u0001'}})()") { raw ->
                            val s = runCatching { JSONTokener(raw).nextValue() as? String }.getOrNull() ?: ""
                            val n = s.substringBefore('\u0001').toIntOrNull() ?: 0
                            if (n > 0) result = s.substringAfter('\u0001')
                            stable = if (n > 0 && n == last) stable + 1 else 0
                            last = n
                            val age = System.currentTimeMillis() - start
                            if (stable >= 1 && age > 2500 || age > timeoutMs || n == 0 && age > 7_500) finish() else main.postDelayed(this, 600)
                        }
                    }
                }
                main.postDelayed(poll, 800)
            } catch (e: Exception) { finish() }
        }
        // given up from outside (the search is over, another one began): the page closes too
        try { if (!latch.await(timeoutMs + 6000, TimeUnit.MILLISECONDS)) main.post { finish() } } catch (e: InterruptedException) { main.post { finish() }; throw e }
        return result
    } finally { gate.release() }
}

/** Collects the product cards that show a price, on any shop's result page. */
internal const val CARDS_JS = """
var re=/(?:₺\s*(\d[\d.]*(?:,\d{1,2})?))|(\d[\d.]*(?:,\d{1,2})?)\s*(?:TL|tl|₺)(?!\s*\/)/g;
var out=[],seen={};
var as=document.querySelectorAll('a[href]');
for(var i=0;i<as.length&&out.length<30;i++){
 var a=as[i],h=a.href;
 if(!h||h.indexOf('http')!==0||seen[h])continue;
 var box=a;
 for(var k=0;k<4;k++){
  re.lastIndex=0;
  if(re.test(box.textContent.replace(/(\d)\s*,\s*(\d\d)/g,'$1,$2'))&&box.querySelector('img'))break;
  var p=box.parentElement;
  if(!p)break;
  var l=p.querySelectorAll('a[href]'),same=true;
  for(var j=0;j<l.length;j++)if(l[j].href!==h){same=false;break;}
  if(!same)break;
  box=p;
 }
 var t=box.innerText||box.textContent||'',m,pr=[];
 t=t.replace(/(\d)\s*,\s*(\d{2})(?!\d)/g,'$1,$2').toLocaleLowerCase('tr').replace(/\d+\s*x\s*[\d.,]+\s*TL/gi,'').replace(/[\d.,]+\s*(?:TL|₺)['’]?(?:ye|ya)?\s*(?:kupon|üzeri|indirim|kazan|puan)/gi,'').replace(/(?:kupon|plus ile)\s*:?\s*[\d.,]+\s*TL/gi,'');
 re.lastIndex=0;
 while((m=re.exec(t))){var v=parseFloat((m[1]||m[2]).replace(/\./g,'').replace(',','.'));if(v>0)pr.push(v);}
 var all=Array.prototype.slice.call(box.querySelectorAll('img')).filter(function(x){return !/rozet|badge|kampanya|logo|damga/i.test((x.alt||'')+' '+(x.className||''))});
 var img=all.sort(function(x,y){var f=function(z){return (z.closest('figure')?1e9:0)+z.clientWidth*z.clientHeight};return f(y)-f(x)})[0];
 if(!pr.length||!img)continue;
 var hd=box.querySelector('h2,h3')||box.querySelector('h1,h4,h5,h6')||box.querySelector('[class*=name],[class*=title],[class*=Name],[class*=Title]');
 var n=(hd&&hd.innerText.trim().length>5?hd.innerText:'')||a.getAttribute('title')||(img.alt&&img.alt.length>8&&img.alt!=='product-thumb'?img.alt:'');
 if(!n)n=t.split('\n').map(function(x){return x.trim()}).filter(function(x){return x.length>8&&!/tl|₺|%|kargo|sepete/i.test(x)}).sort(function(x,y){return y.length-x.length})[0]||'';
 n=n.trim().replace(/\s+/g,' ');
 if(/^(bugün|yarın) kargoda$|^kargo bedava$/i.test(n))n=img.alt||'';
 if(n.length<4)continue;
 seen[h]=1;
 var src=img.currentSrc||img.getAttribute('data-src')||img.src||'';
 out.push({n:n,p:Math.min.apply(null,pr),u:h,i:src.indexOf('http')===0?src:''});
}
return out.length+'\u0001'+JSON.stringify(out);
"""

/** The sellers' offers on a Cimri product page (sponsored cards are skipped). */
internal const val CIMRI_JS = """
var out=[],bs=document.querySelectorAll('button');
for(var i=0;i<bs.length;i++){
 var b=bs[i],l=(b.getAttribute('aria-label')||b.getAttribute('title')||b.textContent||'');
 if(l.indexOf('teklife git')<0)continue;
 var c=b.parentElement,t=c.innerText||'';
 if(/(^|\n)\s*Reklam\s*(\n|$)/.test(t))continue;
 var img=c.querySelector('img[alt]'),n=img?img.alt.trim():'';
 if(!n)n=(t.split('\n').map(function(x){return x.trim()}).filter(function(x){return x.length>2&&!/^[\d.,]+$/.test(x)})[0]||'');
 var re=/(\d[\d.]*(?:,\d{1,2})?)\s*TL(?!\s*\/)/g,m,p=0;
 while((m=re.exec(t)))p=parseFloat(m[1].replace(/\./g,'').replace(',','.'));
 if(n&&p>0)out.push({n:n,p:p,s:/Ücretsiz Kargo/.test(t)?'Ücretsiz kargo':''});
}
return out.length+'\u0001'+JSON.stringify(out);
"""

/** Gives the address the person typed to the site's own "use my location" step and presses its buttons. */
internal fun locationJs(lat: Double, lon: Double): String = """
(function(){
if(window.__ub)return;window.__ub=1;
var pos={coords:{latitude:$lat,longitude:$lon,accuracy:10},timestamp:Date.now()};
try{navigator.geolocation.getCurrentPosition=function(ok){setTimeout(function(){ok(pos)},200)};
navigator.geolocation.watchPosition=function(ok){setTimeout(function(){ok(pos)},200);return 1};}catch(e){}
function byText(re){var l=document.querySelectorAll('button,[role=button],a,div,span');
 for(var i=0;i<l.length;i++){var t=(l[i].innerText||'').trim();if(t.length<60&&re.test(t)&&l[i].offsetParent!==null&&!l[i].disabled)return l[i];}}
var step=0,n=0,id=setInterval(function(){
 if(++n>60)return clearInterval(id);
 var inp=document.querySelector('input[placeholder^="Mahalle"]');
 if(step===0){
  if(inp){step=1;return}
  var home=document.querySelector('nav a[href="/"]');
  var chip=byText(/^Adresinizi seçin$/i)||(home&&home.parentElement&&home.parentElement.children[1]);
  if(chip)chip.click();
  if(!location.host.match(/tgoyemek/)&&chip)step=1;
 }else if(step===1){
  var b=inp?inp.parentElement.querySelector('button'):byText(/konumumu kullan|mevcut konum|konumumu bul/i);
  if(b){b.click();step=2}
 }else{
  var ok=byText(/^(bu konumu kullan|konumu onayla|onayla|kaydet|adresi kullan|teslimat adresini onayla)$/i);
  if(ok){ok.click();clearInterval(id)}
 }
},900);
})()
"""

/** Puts the dishes of the cart into the restaurant's basket one by one (Trendyol Go). */
internal fun addToCartJs(names: List<Pair<String, Int>>): String {
    val arr = JSONArray()
    names.forEach { (n, q) -> repeat(q) { arr.put(n) } }
    return """
(function(){
if(window.__ubc)return;window.__ubc=1;
var want=$arr,i=0,wait=0,id=setInterval(function(){
 if(i>=want.length||++wait>80)return clearInterval(id);
 var d=document.querySelector('[role=dialog]');
 if(d){var b=Array.prototype.slice.call(d.querySelectorAll('button')).filter(function(x){return /sepete ekle/i.test(x.innerText)&&!x.disabled})[0];if(b){b.click();i++;}return}
 var hs=document.querySelectorAll('h6');
 for(var k=0;k<hs.length;k++)if(hs[k].innerText.trim()===want[i]){var c=hs[k].closest('button');if(c){c.click();return}}
 window.scrollBy(0,700);
},1200);
})()
"""
}

/**
 * A shop's own site inside the app: signing in, choosing the address (its cookie stays, so the hidden pages use the same address) and paying happen there.
 * The bar shows the host the page is on. [auto] runs after each page load.
 */
@Composable
internal fun SiteDialog(url: String, auto: String? = null, hint: String? = null, onClose: () -> Unit) {
    var host by remember { mutableStateOf(android.net.Uri.parse(url).host.orEmpty()) }
    var web by remember { mutableStateOf<WebView?>(null) }
    // back walks through the site first, then closes it
    fun back() { val w = web; if (w != null && w.canGoBack()) w.goBack() else onClose() }
    Dialog(onDismissRequest = { back() }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(T.panel.copy(alpha = 1f)).systemBarsPadding().imePadding()) {
            PkBar(host, back = { back() }) {
                PkTap(tr("Close", "Kapat"), onClick = onClose) { PIcon("close", T.text, 20.dp) }
            }
            if (hint != null) PkNote(hint, Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
            AndroidView(factory = { c ->
                WebView(c).also { w ->
                    setup(w)
                    w.webViewClient = object : HttpsOnly() {
                        override fun onPageStarted(view: WebView, u: String, favicon: android.graphics.Bitmap?) { host = android.net.Uri.parse(u).host.orEmpty() }
                        override fun onPageFinished(view: WebView, u: String) { if (auto != null) view.evaluateJavascript(auto, null) }
                    }
                    web = w
                    w.loadUrl(url)
                }
            }, modifier = Modifier.fillMaxWidth().weight(1f), onRelease = { web = null; CookieManager.getInstance().flush(); it.destroy() })
        }
    }
}
