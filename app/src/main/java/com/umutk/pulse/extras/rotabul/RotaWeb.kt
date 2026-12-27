package com.umutk.pulse.extras.rotabul

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebStorage
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.umutk.pulse.PProgress
import com.umutk.pulse.PRadio
import com.umutk.pulse.T
import com.umutk.pulse.ThemedMenu
import com.umutk.pulse.ThemedMenuItem
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import org.json.JSONObject
import org.json.JSONTokener

/** Which site an address belongs to: personal data is filled only on a site Rota Bul works with or one the user added. */
internal object SiteGuard {
    private val SECOND = setOf("com", "co", "org", "net", "gov", "edu", "gen", "web")
    fun host(url: String): String = runCatching { Uri.parse(url).host ?: "" }.getOrDefault("").lowercase().trimEnd('.')
    /** flypgs.com of web.flypgs.com, airbnb.com.tr of www.airbnb.com.tr. */
    fun domain(host: String): String {
        val p = host.split('.'); if (p.size < 3) return host
        return p.takeLast(if (p[p.size - 1].length == 2 && p[p.size - 2] in SECOND) 3 else 2).joinToString(".")
    }
    private fun plain(host: String) = host.removePrefix("www.").removePrefix("web.").removePrefix("m.")

    /** The sites of the source list and of the ready-made accounts. Google's search pages sell nothing, so nothing is filled there. */
    val builtIn: Set<String> by lazy {
        val d = java.time.LocalDate.now().plusDays(7).toString(); val r = java.time.LocalDate.now().plusDays(9).toString()
        val urls = Sources.all.filter { it.id !in setOf("gf", "gbus", "ghotel") }.mapNotNull { s ->
            runCatching { s.url(Query(s.mode, if (s.mode == Mode.BUS) "istanbul" else "IST", if (s.mode == Mode.FLIGHT) "AMS" else "ankara", "İstanbul", "Ankara", d, r)) }.getOrNull()
        } + DEFAULT_ACCOUNTS.map { it.url }
        urls.map { domain(host(it)) }.filter { it.contains('.') && !it.startsWith("google.") }.toSet()
    }

    /** The user's own record of this site: the very host, or a part of it. */
    fun account(url: String): Account? {
        val h = host(url); if (h.isEmpty()) return null
        return Store.accounts.firstOrNull { a -> val ah = host(a.url); ah.isNotEmpty() && (h == ah || domain(h) in builtIn && domain(h) == domain(ah) || plain(ah).let { it.contains('.') && (h == it || h.endsWith(".$it")) }) }
    }
    fun allowed(url: String): Boolean = url.startsWith("https://") && host(url).let { h -> h.isNotEmpty() && (domain(h) in builtIn || account(url) != null) }

    /** Runs [js] only if the page is still the one it was allowed for; -1 if not. */
    fun bound(url: String, js: String) = "(function(){if(location.protocol!='https:'||location.hostname.toLowerCase()!=${JSONObject.quote(host(url))})return -1;return ${js.trim()}})()"
}

/** Signs out of the sites of Rota Bul: only their cookies and page data go, those of Pulse's browser and players stay. */
internal fun signOutAll() {
    val cm = CookieManager.getInstance()
    val hosts = (Store.accounts.map { SiteGuard.host(it.url) } + SiteGuard.builtIn).filter { it.contains('.') }.flatMap { h -> val d = SiteGuard.domain(h); listOf(h, d, "www.$d", "m.$d") }.toSet()
    for (h in hosts) {
        val u = "https://$h/"
        cm.getCookie(u)?.split(';')?.map { it.substringBefore('=').trim() }?.filter { it.isNotEmpty() }?.forEach { n ->
            val gone = "$n=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/; Secure"
            cm.setCookie(u, gone); cm.setCookie(u, "$gone; Domain=$h"); cm.setCookie(u, "$gone; Domain=${SiteGuard.domain(h)}")
        }
        runCatching { WebStorage.getInstance().deleteOrigin("https://$h") }
    }
    cm.flush()
}

internal object Fill {
    /** [url]: the member number belongs to one airline, so it goes only to that airline's own site. */
    fun js(p: Passenger, url: String): String {
        val own = SiteGuard.account(url)
        val ff = when (SiteGuard.domain(SiteGuard.host(url))) { "turkishairlines.com", "ajet.com" -> p.miles; "flypgs.com" -> p.bolbol; else -> "" }.ifEmpty { own?.member ?: "" }
        val o = JSONObject().apply {
            put("fn", p.first); put("ln", p.last); put("em", p.email); put("ph", p.phone); put("tc", p.tc)
            put("pp", p.passport); put("pe", p.passportExp); put("bd", p.birth); put("ff", ff); put("g", p.gender)
            put("seat", Store.settings.seat); put("meal", Store.settings.meal)
        }
        return """(function(p){
function iso(d){return d||'';}
function tr(d){if(!d)return '';var a=d.split('-');return a.length==3?a[2]+'.'+a[1]+'.'+a[0]:d;}
function set(el,v){if(!v)return false;try{var pr=el.tagName=='TEXTAREA'?HTMLTextAreaElement.prototype:HTMLInputElement.prototype;Object.getOwnPropertyDescriptor(pr,'value').set.call(el,v);}catch(e){el.value=v;}
el.dispatchEvent(new Event('input',{bubbles:true}));el.dispatchEvent(new Event('change',{bubbles:true}));el.dispatchEvent(new Event('blur',{bubbles:true}));return true;}
var n=0;document.querySelectorAll('input,textarea').forEach(function(el){
 if(el.type=='hidden'||el.type=='checkbox'||el.type=='radio'||el.type=='password')return;
 var k=((el.name||'')+' '+(el.id||'')+' '+(el.placeholder||'')+' '+(el.getAttribute('autocomplete')||'')+' '+(el.getAttribute('aria-label')||'')+' '+(el.getAttribute('formcontrolname')||'')).toLowerCase();
 var lb=el.id?document.querySelector('label[for="'+el.id+'"]'):null;if(lb)k+=' '+lb.innerText.toLowerCase();
 var v=null;
 if(/e-?mail|eposta|e-posta/.test(k))v=p.em;
 else if(/phone|tel|gsm|mobile|cep/.test(k))v=p.ph;
 else if(/passport.*(exp|valid)|expir|son kullan|ge[cç]erlilik/.test(k))v=el.type=='date'?iso(p.pe):tr(p.pe);
 else if(/passport|pasaport|document.?n/.test(k))v=p.pp;
 else if(/birth|do[gğ]um|dob/.test(k))v=el.type=='date'?iso(p.bd):tr(p.bd);
 else if(/tckn|tc.?kimlik|identity|kimlik|citizen|national.?id/.test(k))v=p.tc;
 else if(/miles|ffp|frequent|bolbol|loyalty|[uü]yelik/.test(k))v=p.ff;
 else if(/surname|last.?name|family|soyad|lastname/.test(k))v=p.ln;
 else if(/first.?name|given|firstname|(^|[^a-z])ad([^a-z]|$)|(^|[^a-z])name([^a-z]|$)|isim/.test(k))v=p.fn;
 if(v&&!el.value&&set(el,v))n++;});
document.querySelectorAll('select').forEach(function(s){var k=((s.name||'')+' '+(s.id||'')).toLowerCase();
 if(/gender|cinsiyet|title|unvan/.test(k)){for(var i=0;i<s.options.length;i++){var t=(s.options[i].text+' '+s.options[i].value).toLowerCase();
 if((p.g=='K'&&/(kad[iı]n|female|bayan|mrs|ms|^f$)/.test(t))||(p.g!='K'&&/(erkek|male|bay$|^mr$|^m$|mr\b)/.test(t)&&!/female/.test(t))){s.selectedIndex=i;s.dispatchEvent(new Event('change',{bubbles:true}));n++;break;}}}});
var MR=[null,/veget|vejet|vgml|avml/,/vegan|vgml/,/halal|helal|moml/,/gluten|glutensiz|gfml/,/(no meal|istemiyorum|yok)/][p.meal];
var SR=[null,/(window|cam)/,/(aisle|koridor)/,/(front|[oö]n)/,/(exit|[cç][iı]k[iı][sş])/][p.seat];
document.querySelectorAll('select').forEach(function(s){var k=((s.name||'')+' '+(s.id||'')).toLowerCase();var re=null;
 if(MR&&/meal|yemek|food/.test(k))re=MR;else if(SR&&/seat|koltuk/.test(k))re=SR;if(!re)return;
 for(var i=0;i<s.options.length;i++){if(re.test(s.options[i].text.toLowerCase())){s.selectedIndex=i;s.dispatchEvent(new Event('change',{bubbles:true}));n++;break;}}});
return n;})(${o})"""
    }

    fun promoJs(code: String): String = """(function(c){var n=0;document.querySelectorAll('input').forEach(function(el){var k=((el.name||'')+' '+(el.id||'')+' '+(el.placeholder||'')+' '+(el.getAttribute('aria-label')||'')).toLowerCase();
if(/promo|kupon|coupon|kampanya|voucher|discount|indirim|code|kod/.test(k)&&!/(post|zip|posta|country|phone)/.test(k)){try{Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set.call(el,c);}catch(e){el.value=c;}
el.dispatchEvent(new Event('input',{bubbles:true}));el.dispatchEvent(new Event('change',{bubbles:true}));n++;}});return n;})(${JSONObject.quote(code)})"""

    const val DARK_CSS = """(function(){if(document.getElementById('rota-dark'))return;var s=document.createElement('style');s.id='rota-dark';
s.textContent='html{filter:invert(1) hue-rotate(180deg)!important;background:#fff!important}img,video,picture,svg image,[style*="background-image"]{filter:invert(1) hue-rotate(180deg)!important}';document.documentElement.appendChild(s);})()"""
}

/** [secret]: the keyboard and the clipboard list do not show it. */
internal fun copy(ctx: Context, s: String, secret: Boolean = false) {
    val clip = ClipData.newPlainText("rota", s)
    if (secret && Build.VERSION.SDK_INT >= 24) clip.description.extras = android.os.PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
    runCatching { (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(clip) }
    Toast.makeText(ctx, tr("Copied", "Kopyalandı"), Toast.LENGTH_SHORT).show()
}

/** A page or a deep link in the app it belongs to; a web page can only open what a browser may. */
internal fun openExternal(ctx: Context, url: String) {
    val i = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { ctx.startActivity(i) }
}

/** A site inside Rota Bul: the passenger, a code or a card is filled into its form; the sign-in stays. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun WebScreen(url: String, title: String) {
    val ctx = LocalContext.current
    var wv by remember { mutableStateOf<WebView?>(null) }
    var rev by remember { mutableIntStateOf(0) }
    var progress by remember { mutableIntStateOf(0) }
    var cur by rememberSaveable { mutableStateOf(url) }
    var pageTitle by remember { mutableStateOf(title) }
    var menu by remember { mutableStateOf(false) }
    var dark by rememberSaveable { mutableStateOf(false) }
    var pop by remember { mutableStateOf("") } // pax, code, pay
    val lookDark = T.dark

    BackHandler { val w = wv; if (w != null && w.canGoBack()) w.goBack() else Nav.back() }
    fun say(en: String, trT: String) = Toast.makeText(ctx, tr(en, trT), Toast.LENGTH_SHORT).show()
    /** Personal data: asked again for the page that is open now, and once more inside the page. */
    fun fill(js: (String) -> String, done: (String?) -> Unit) {
        val w = wv ?: return
        val now = w.url ?: return
        if (!SiteGuard.allowed(now)) { say("Not filled on this site", "Bu sitede doldurulmaz"); return }
        w.evaluateJavascript(SiteGuard.bound(now, js(now))) { r -> if (r == "-1") say("The page changed", "Sayfa değişti") else done(r) }
    }

    // TCDD's own page of a trip: the fares standing on it are kept
    if (Rail.site(url)) LaunchedEffect(wv) {
        val w = wv ?: return@LaunchedEffect
        Rail.warm(ctx)
        var done = false
        while (!done) {
            delay(1500)
            val now = w.url.orEmpty()
            // the front page: another trip is being asked for there
            if (Rail.site(now) && Uri.parse(now).path.orEmpty().trim('/').isEmpty()) break
            if (now.contains("/sefer-listesi")) w.evaluateJavascript(Rail.READ) { r -> if (!done) done = Rail.take(ctx, url, r) }
        }
    }

    RPage(pageTitle, SiteGuard.host(cur), actions = {
        RIconBtn("personAdd", tr("Fill a passenger", "Yolcu doldur"), box = 38.dp) { pop = "pax" }
        RIconBtn("tag", tr("Promo code", "Promosyon kodu"), box = 38.dp) { pop = "code" }
        RIconBtn("card", tr("Fill a card", "Kartla doldur"), box = 38.dp) { pop = "pay" }
        Box {
            RIconBtn("more", tr("More", "Diğer"), box = 38.dp) { menu = true }
            ThemedMenu(menu, { menu = false }) {
                ThemedMenuItem(tr("Refresh", "Yenile"), { menu = false; wv?.reload() }, "refresh")
                ThemedMenuItem(if (dark) tr("Normal colours", "Normal renkler") else tr("Darken the page", "Sayfayı koyulaştır"), {
                    menu = false; dark = !dark
                    wv?.evaluateJavascript(if (dark) Fill.DARK_CSS else "(function(){var s=document.getElementById('rota-dark');if(s)s.remove();})()", null)
                }, "palette")
                ThemedMenuItem(tr("Copy link", "Bağlantıyı kopyala"), { menu = false; copy(ctx, cur) }, "link")
                ThemedMenuItem(tr("Open in browser", "Tarayıcıda aç"), { menu = false; openExternal(ctx, cur) }, "globe")
            }
        }
    }) {
        if (progress in 1..99) PProgress(progress / 100f, Modifier.fillMaxWidth())
        key(rev) {
            AndroidView(modifier = Modifier.weight(1f).fillMaxWidth(), factory = { c ->
                val w = runCatching { WebView(c) }.getOrNull()
                if (w == null) android.widget.TextView(c).apply { text = tr("WebView is not available", "WebView kullanılamıyor"); setTextColor(if (lookDark) -1 else 0xFF000000.toInt()); gravity = android.view.Gravity.CENTER }
                else w.apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    settings.allowFileAccess = false; settings.allowContentAccess = false
                    settings.setSupportMultipleWindows(false)
                    // TCDD checks that the browser is what it says it is
                    if (!Rail.site(url)) settings.userAgentString = WebEngine.UA
                    setBackgroundColor(if (lookDark) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                    if (lookDark) {
                        if (Build.VERSION.SDK_INT >= 33) settings.isAlgorithmicDarkeningAllowed = true
                        else if (Build.VERSION.SDK_INT >= 29) { @Suppress("DEPRECATION") settings.forceDark = android.webkit.WebSettings.FORCE_DARK_ON }
                    }
                    webViewClient = object : SafeWebClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val u = request.url.toString()
                            if (u.startsWith("http://") || u.startsWith("https://")) return false
                            if (request.url.scheme !in setOf("intent", "file", "content", "javascript", "data", "about", "blob")) openExternal(c, u)
                            return true
                        }
                        override fun onPageStarted(view: WebView, u: String, favicon: Bitmap?) { cur = u }
                        override fun doUpdateVisitedHistory(view: WebView, u: String, isReload: Boolean) { cur = u }
                        override fun onPageFinished(view: WebView, u: String) {
                            CookieManager.getInstance().flush()
                            if (dark) view.evaluateJavascript(Fill.DARK_CSS, null)
                        }
                        // the page was killed for memory: a new one opens where it was
                        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean { wv = null; if (rev < 3) rev++ else Nav.back(); return true }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView, p: Int) { progress = p }
                        override fun onReceivedTitle(view: WebView, t: String?) { if (!t.isNullOrBlank()) pageTitle = t }
                    }
                    // a boarding pass or an invoice: the browser saves it
                    setDownloadListener { u, _, _, _, _ -> if (u.startsWith("http")) openExternal(c, u) }
                    loadUrl(cur)
                    wv = this
                }
            }, onRelease = { v -> (v as? WebView)?.let { if (wv === it) wv = null; it.stopLoading(); it.destroy() } })
        }
        val st = Store.settings
        val prefs = listOfNotNull(if (st.seat > 0) "seat" to SEATS[st.seat] else null, if (st.meal > 0) "food" to MEALS[st.meal] else null, "luggage" to BAGS[st.bag], if (st.busSeat > 0) "bus" to BUS_SEATS[st.busSeat] else null)
        LazyRow(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)) {
            items(prefs) { (ic, t) -> Row(verticalAlignment = Alignment.CenterVertically) { RIcon(ic, T.sub, 14.dp); Tx(t, Modifier.padding(start = 5.dp), size = 12, color = T.sub, lines = 1) } }
        }
    }

    val ok = SiteGuard.allowed(cur)
    if (pop == "pax" || pop == "pay") {
        if (!ok) {
            val h = SiteGuard.host(cur); val safe = cur.startsWith("https://") && h.isNotEmpty() && SiteGuard.domain(h).let { !it.startsWith("google.") }
            RDialog(tr("Not one of your sites", "Kayıtlı bir site değil"), tr("Add this site", "Bu siteyi ekle"), {
                Store.accounts.add(Account("u_${System.currentTimeMillis()}", h.removePrefix("www."), "https://$h/")); Store.saveVault()
            }, { pop = "" }, enabled = safe) {
                Tx(h, bold = true, color = rt().text)
                Tx(if (safe) tr("Your details are filled only on sites you know.", "Bilgilerin sadece tanıdığın sitelerde doldurulur.") else tr("This page is not secure or takes no bookings.", "Bu sayfa güvenli değil ya da satış sitesi değil."), size = 13, color = rt().sub)
            }
        } else if (pop == "pax") RDialog(tr("Fill a passenger", "Yolcu doldur"), tr("Add", "Ekle"), { pop = ""; Nav.go(Screen.PaxEdit(Passenger(isDefault = Store.passengers.isEmpty()))) }, { pop = "" }) {
            if (Store.passengers.isEmpty()) Tx(tr("No passengers yet", "Kayıtlı yolcu yok"), color = rt().sub)
            Store.passengers.forEach { p ->
                RRow("person", "${p.first} ${p.last}", listOfNotNull(if (p.isDefault) tr("Default", "Varsayılan") else null, if (p.student) tr("Student", "Öğrenci") else null, if (p.passport.isNotEmpty()) tr("Passport", "Pasaport") else null).joinToString(" · "), trailing = {}) {
                    pop = ""
                    fill({ now -> Fill.js(p, now) }) { r -> val n = r?.toIntOrNull() ?: 0; say("$n fields filled", "$n alan dolduruldu") }
                }
            }
        } else PayFillDialog({ js ->
            fill({ js }) { r ->
                val o = runCatching { JSONObject(JSONTokener(r ?: "").nextValue() as String) }.getOrNull()
                val n = o?.optInt("n") ?: 0; val f = o?.optInt("f") ?: 0
                if (n > 0) say("$n card fields filled", "$n kart alanı dolduruldu") else if (f > 0) say("The card fields are inside the bank's own frame", "Kart alanları bankanın kendi çerçevesinde") else say("No card fields on this page", "Bu sayfada kart alanı yok")
            }
        }) { pop = "" }
    }
    if (pop == "code") {
        val own = SiteGuard.account(cur)
        val codes = own?.codes.orEmpty().split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() }
        var manual by remember { mutableStateOf("") }
        fun apply(c: String) { pop = ""; copy(ctx, c); wv?.evaluateJavascript(SiteGuard.bound(wv?.url ?: "", Fill.promoJs(c)), null) }
        RDialog(tr("Promo / student code", "Promosyon / öğrenci kodu"), tr("Apply", "Uygula"), { if (manual.isNotBlank()) apply(manual.trim()) }, { pop = "" }, enabled = manual.isNotBlank()) {
            if (own != null) Tx(own.name + if (own.student) " · " + tr("student account", "öğrenci hesabı") else "", color = rt().sub)
            codes.forEach { c -> RRow("ticket", c, trailing = {}) { apply(c) } }
            RField(manual, tr("Code", "Kod"), "edit") { manual = it }
        }
    }
}

/** A saved card and its CVV (which is not kept) for the payment page; the pay button and the bank's check stay with the user. */
@Composable
private fun PayFillDialog(onFill: (String) -> Unit, onDismiss: () -> Unit) {
    var sel by remember { mutableStateOf(Store.cards.singleOrNull()) }
    var cvv by remember { mutableStateOf("") }
    RDialog(tr("Fill a card", "Kartla doldur"), tr("Fill", "Doldur"), {
        val num = sel?.let { Vault.dec(it.numEnc) }
        if (num != null) onFill(Cards.fillJs(num, sel!!.holder, sel!!.exp, cvv))
        onDismiss()
    }, onDismiss, enabled = sel != null && cvv.length >= 3) {
        if (Store.cards.isEmpty()) Tx(tr("No cards yet", "Kayıtlı kart yok"), color = rt().sub)
        Store.cards.forEach { c ->
            Row(Modifier.fillMaxWidth().clickable { sel = c }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                PRadio(sel?.id == c.id) { sel = c }
                Tx("${c.label} •••• ${c.last4}", Modifier.weight(1f).padding(start = 8.dp)); Tx(c.exp, size = 12, color = rt().sub)
            }
        }
        if (sel != null) RField(cvv, "CVV", "shield", KeyboardType.NumberPassword, secret = true) { v -> cvv = v.filter { it.isDigit() }.take(4) }
    }
}
