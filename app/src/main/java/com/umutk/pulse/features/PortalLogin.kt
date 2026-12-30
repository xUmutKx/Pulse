package com.umutk.pulse.features

import androidx.activity.compose.setContent
import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PField
import com.umutk.pulse.T
import com.umutk.pulse.tr
import java.net.HttpURLConnection
import java.net.URL

/**
 * Wi-Fi sign-in pages (captive portals, e.g. the KYK dorm Wi-Fi): the saved name and password are typed into the page and sent, after an optional
 * log-out address is called first (a portal that keeps an old session refuses a new one). Nothing leaves the phone except to the portal itself.
 */
object PortalLogin {
    private fun sp(c: Context) = c.getSharedPreferences("portal_login", Context.MODE_PRIVATE)
    /** The default account: used on a network that has no account of its own ([PortalNets]), and only on portals it has worked on. */
    fun baseUser(c: Context) = sp(c).getString("user", "").orEmpty()
    fun basePass(c: Context) = sp(c).getString("pass", "").orEmpty()
    fun baseUrl(c: Context) = sp(c).getString("url", "").orEmpty()
    fun baseLogout(c: Context) = sp(c).getString("logout", "").orEmpty()
    /** The Wi-Fi name the sign-in going on now is for: its own account is used when it has one. */
    @Volatile var ssidNow: String? = null
    /** The network's own account; one left empty uses the default account. */
    private fun own(c: Context) = PortalNets.get(c, ssidNow)?.takeIf { it.user.isNotEmpty() }
    fun user(c: Context) = own(c)?.user ?: baseUser(c)
    fun pass(c: Context) = own(c)?.pass ?: basePass(c)
    fun url(c: Context) = own(c)?.url ?: baseUrl(c)
    fun logout(c: Context) = own(c)?.logout ?: baseLogout(c)
    fun save(c: Context, user: String, pass: String, url: String, logout: String) =
        sp(c).edit().putString("user", user).putString("pass", pass).putString("url", url).putString("logout", logout).apply()

    @Volatile private var running = false
    private var lastRun = 0L
    private var watching = false
    /** Networks tried once already: a portal that refused the saved account is not tried (and announced) again every 30 s. */
    private val tried = java.util.Collections.synchronizedSet(HashSet<Network>())

    /**
     * Signs in by itself the moment a Wi-Fi with a sign-in page is joined (it does not wait for Android's "Sign in to network" notification).
     * Only with an account saved; once per network, at most once every 30 s. Safe to call more than once.
     */
    fun watch(ctx: Context) {
        val c = ctx.applicationContext
        if (watching) return
        if (now == null) Thread { runCatching { if (now == null) dnsBack(c) } }.start()
        val cm = c.getSystemService(ConnectivityManager::class.java) ?: return
        val req = android.net.NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
        val main = Handler(Looper.getMainLooper())
        runCatching {
            // with the location flag the callback carries the Wi-Fi's name (Android 12 and later hide it otherwise)
            val cb = if (android.os.Build.VERSION.SDK_INT >= 31) object : ConnectivityManager.NetworkCallback(ConnectivityManager.NetworkCallback.FLAG_INCLUDE_LOCATION_INFO) {
                override fun onLost(network: Network) { tried -= network; opened -= network }
                override fun onCapabilitiesChanged(network: Network, nc: NetworkCapabilities) {
                    if (!nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)) return
                    if (!busy.add(network)) return
                    Thread { try { onCaptive(c, network, nc, main) } finally { busy -= network } }.start()
                }
            } else object : ConnectivityManager.NetworkCallback() {
                override fun onLost(network: Network) { tried -= network; opened -= network }
                override fun onCapabilitiesChanged(network: Network, nc: NetworkCapabilities) {
                    if (!nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)) return
                    if (!busy.add(network)) return
                    // the network's name may need the shell: not on the callback's thread
                    Thread { try { onCaptive(c, network, nc, main) } finally { busy -= network } }.start()
                }
            }
            cm.registerNetworkCallback(req, cb)
            watching = true
        }
    }

    /** Networks being looked at now (a callback comes many times for one network). */
    private val busy = java.util.Collections.synchronizedSet(HashSet<Network>())

    /** A Wi-Fi with a sign-in page was joined: its own account (by its name) or the default one is sent, or the page is opened when there is none or it is not to sign in by itself. */
    private fun onCaptive(c: Context, network: Network, nc: NetworkCapabilities, main: Handler) {
        val ssid = PortalNets.ssidOf(c, network, nc)
        PortalNets.markSeen(c, ssid)
        val n = PortalNets.get(c, ssid); val a = n?.takeIf { it.user.isNotEmpty() }
        val u = a?.user ?: baseUser(c); val p = a?.pass ?: basePass(c); val auto = n?.auto ?: true
        val none = u.isEmpty() || p.isEmpty() || !auto
        // no account (or not to sign in by itself): the sign-in page opens by itself, once per network (as a laptop does), unless turned off
        if (none && sp(c).getBoolean("auto_open", true) && network !in opened) {
            opened += network
            val loc = probe(network)
            if (loc == null || loc == PROBE_FAILED) return
            main.post { if (now == null) ssidNow = ssid; openPage(c) }
            return
        }
        if (none || running || now != null) return
        val at = System.currentTimeMillis()
        if (at - lastRun < 30_000L || network in tried) return
        lastRun = at; running = true; tried += network
        main.post {
            ssidNow = ssid
            run(c, network, null) { ok ->
                running = false
                if (ok) Toast.makeText(c, tr("Wi-Fi: signed in", "Wi-Fi: giriş yapıldı") + (ssid?.let { " ($it)" } ?: ""), Toast.LENGTH_SHORT).show()
            }
        }
    }

    /** Networks whose sign-in page was opened already. */
    private val opened = java.util.Collections.synchronizedSet(HashSet<Network>())

    /** Opens the sign-in page in Pulse: straight away when Pulse is on the screen, else through root (Android stops an app in the background from opening a page). */
    fun openPage(c: Context) {
        val i = android.content.Intent(c, PortalActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        if (c is android.app.Activity || com.umutk.pulse.Shell.root != true) { runCatching { c.startActivity(i) }; return }
        Thread { runCatching { com.umutk.pulse.Shell.runRoot("am start -f 0x10000000 -n '${i.component!!.flattenToString()}'") } }.start()
    }
    fun autoOpen(c: Context) = sp(c).getBoolean("auto_open", true)
    fun setAutoOpen(c: Context, on: Boolean) = sp(c).edit().putBoolean("auto_open", on).apply()

    /** The Wi-Fi network (the one with the portal), or null. */
    fun wifi(c: Context): Network? {
        val cm = c.getSystemService(ConnectivityManager::class.java)
        return cm.allNetworks.firstOrNull { cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true }
    }

    // the sign-in going on now, unseen or on the page: only one at a time
    @Volatile internal var now: PortalRun? = null
    /** Set by the Sign in button: the account may be typed into whatever page this Wi-Fi shows. */
    @Volatile internal var anywhere = false

    /** The portals the account has worked on. It is typed by itself only there, so another Wi-Fi's page does not get the password. */
    internal fun knows(c: Context, host: String): Boolean {
        own(c)?.let { a -> val o = runCatching { android.net.Uri.parse(a.url).host }.getOrNull(); return a.hosts.isEmpty() && o == null || host in a.hosts || host == o }
        val known = sp(c).getStringSet("hosts", null).orEmpty(); val own = runCatching { android.net.Uri.parse(url(c)).host }.getOrNull()
        return known.isEmpty() && own == null || host in known || host == own
    }
    internal fun learn(c: Context, host: String) { own(c)?.let { PortalNets.learn(c, it.ssid, host); return }; if (host.isNotEmpty()) sp(c).edit().putStringSet("hosts", sp(c).getStringSet("hosts", null).orEmpty() + host).apply() }
    /** Certificates the user let through on a portal's page (many portals sign their own). */
    internal fun certOk(c: Context, id: String) = id in sp(c).getStringSet("certs", null).orEmpty()
    internal fun allowCert(c: Context, id: String) = sp(c).edit().putStringSet("certs", sp(c).getStringSet("certs", null).orEmpty() + id).apply()

    /** A strict Private DNS cannot be reached before the sign-in, so no portal page opens with it: off for the sign-in, then back as it was (kept in the settings, so a killed app puts it back too). */
    internal fun dnsAside(c: Context) { val (m, h) = Dns.current(c); if (m == "hostname" && !DnsPerNet.on(c)) { sp(c).edit().putString("dns_was", h).commit(); Dns.write(c, "off") } }
    internal fun dnsBack(c: Context) { val h = sp(c).getString("dns_was", null) ?: return; if (Dns.current(c).first != "off" || Dns.write(c, "hostname", h).isEmpty()) sp(c).edit().remove("dns_was").apply() }

    /** A plain address every portal answers with its own page. */
    const val CHECK = "http://connectivitycheck.gstatic.com/generate_204"
    /** Sent back by [probe] when the check itself failed (slow portal, no answer): NOT the same as an open internet. */
    const val PROBE_FAILED = "\u0000failed"

    /**
     * Where the portal sends a plain request (its sign-in page), null only when the internet answered (204), or [PROBE_FAILED].
     * A slow portal used to time out after 2.5 s and the failure read as "the internet is open", so Sign in did nothing (fixed: 6 s and a failure is a failure).
     */
    fun probe(net: Network?, wait: Int = 6000): String? = try {
        val u = URL("http://connectivitycheck.gstatic.com/generate_204")
        val conn = (net?.openConnection(u) ?: u.openConnection()) as HttpURLConnection
        conn.instanceFollowRedirects = false; conn.connectTimeout = wait; conn.readTimeout = wait; conn.useCaches = false
        val code = conn.responseCode
        val loc = conn.getHeaderField("Location")
        conn.disconnect()
        if (code == 204) null else loc ?: CHECK
    } catch (e: Exception) { PROBE_FAILED }

    internal fun hit(net: Network?, address: String) = runCatching {
        val u = URL(address)
        val conn = (net?.openConnection(u) ?: u.openConnection()) as HttpURLConnection
        conn.connectTimeout = 6000; conn.readTimeout = 6000; conn.responseCode; conn.disconnect()
    }

    private fun js(s: String) = "'" + s.replace("\\", "\\\\").replace("'", "\\'") + "'"

    /**
     * One look at the page: 'load' (not there yet), 'none' (nothing to do), 'wait' (the form is there, its scripts are not), 'form' (an account is asked and none may be typed) or 'go' (sent).
     * Values go in through the field's own setter: pages made with React and the like ignore a plain e.value = v and sent an empty form.
     * A page without any field (hotels, cafés) has its boxes ticked and its Connect / Accept button pressed when [free] is set.
     */
    internal fun script(user: String, pass: String, fill: Boolean, free: Boolean) = """
        (function(){
          if(document.readyState=='loading'||!document.body||location.protocol.indexOf('http')!=0) return 'load';
          var vis=function(e){return e && e.offsetParent!==null && !e.disabled;};
          var all=function(q,f){return [].slice.call((f||document).querySelectorAll(q)).filter(vis);};
          var txt=function(e){return ((e.innerText||'')+' '+(e.value||'')+' '+(e.getAttribute('aria-label')||'')).trim();};
          var ins=all('input');
          var pw=ins.filter(function(e){return e.type=='password';})[0];
          var txs=ins.filter(function(e){return /^(text|email|tel|number|)$/.test(e.type)&&!e.readOnly;});
          // the account field by its name first (TC kimlik no, user name, e-mail, phone: GSBWIFI, KYK and hotel portals), else the first text field
          var tx=txs.filter(function(e){return /tc|kimlik|user|kullan|login|uname|email|e-posta|mail|phone|telefon|gsm|id/i.test((e.name||'')+' '+(e.id||'')+' '+(e.placeholder||'')+' '+(e.getAttribute('aria-label')||''));})[0]||txs[0];
          window.__pt=window.__pt||Date.now(); var age=Date.now()-window.__pt, done=document.readyState=='complete';
          var tick=function(){all('input[type=checkbox]').forEach(function(e){if(!e.checked)e.click();});};
          var B='button,a,input[type=submit],input[type=button],input[type=image],[role=button]';
          var go=/giri[sş]|ba[gğ]lan|log ?[io]n|sign ?in|connect|oturum/i;
          if(!pw&&!tx){
            if(!$free||!done||age<900) return 'none';
            var a=all(B).filter(function(e){return /ba[gğ]lan|connect|kabul|accept|agree|onayla|devam|continue|free|[uü]cretsiz|get online|internet/i.test(txt(e))&&!/facebook|google|apple|twitter|instagram/i.test(txt(e));})[0];
            if(!a) return 'none'; tick(); a.click(); return 'go';
          }
          if(!$fill) return 'form';
          if(done?age<300:age<1300) return 'wait';
          var set=function(e,v){ if(!e) return; e.focus(); var p=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value'); if(p&&p.set) p.set.call(e,v); else e.value=v;
            ['input','change','keyup','blur'].forEach(function(n){e.dispatchEvent(new Event(n,{bubbles:true}));}); };
          set(tx,${js(user)}); set(pw,${js(pass)}); tick();
          var f=(pw||tx).form;
          var b=(f?all('button[type=submit],input[type=submit],button:not([type]),input[type=image]',f)[0]:null)
            ||(f?all(B,f).filter(function(e){return go.test(txt(e));})[0]:null)||all('button,input[type=submit],input[type=button],[role=button],a').filter(function(e){return go.test(txt(e));})[0];
          if(b){ setTimeout(function(){b.click();},30); return 'go'; }
          if(f){ if(f.requestSubmit) f.requestSubmit(); else f.submit(); return 'go'; }
          return 'form';
        })();
    """.trimIndent()

    /** What stands in the page's account fields now, as a JSON pair. */
    internal val TYPED = """(function(){var i=[].slice.call(document.querySelectorAll('input')).filter(function(e){return e.offsetParent!==null;});var p=i.filter(function(e){return e.type=='password'})[0];
        var t=i.filter(function(e){return /^(text|email|tel|number|)$/.test(e.type)})[0];return JSON.stringify([t?t.value:'',p?p.value:'']);})();""".trimIndent()

    /** Signs in unseen with the saved account; [done] gets true when the internet answers. Call on the main thread. */
    fun run(ctx: Context, net0: Network? = null, page0: String? = null, done: (Boolean) -> Unit) {
        val c = ctx.applicationContext
        if (user(c).isEmpty() || pass(c).isEmpty() || now != null) { done(false); return }
        val web = runCatching { WebView(c) }.getOrNull() ?: run { done(false); return }
        // never on the screen: it still gets a size, so the page lays its form out, and leaves the pictures
        web.layout(0, 0, 1080, 1920); web.settings.blockNetworkImage = true
        PortalRun(c, web, net0, page0, seen = false) { ok -> web.destroy(); done(ok) }.start()
    }
}

/**
 * One sign-in in [web]: the page is loaded, looked at five times a second, filled in and sent as soon as it is ready, while the internet is tried beside it;
 * it ends the moment the internet answers. On the page ([seen]) it goes on until then or until [stop]; unseen it gives up after 20 seconds.
 */
internal class PortalRun(private val c: Context, private val web: WebView, private val net0: Network?, private val page0: String?, private val seen: Boolean, private val done: (Boolean) -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private val cm = c.getSystemService(ConnectivityManager::class.java)
    private var net: Network? = null
    @Volatile private var over = false
    @Volatile private var sentAt = 0L
    private var sent = 0; private var seenForm = false; private var host = ""
    private var held: android.webkit.SslErrorHandler? = null; private var heldId = ""
    /** The Wi-Fi's name this sign-in is for. */
    var ssid by mutableStateOf<String?>(null); private set
    /** What was typed into the page by hand, to be remembered after it worked. */
    var typed: Pair<String, String>? = null; private set
    var progress by mutableStateOf(0); private set
    var title by mutableStateOf(""); private set
    /** The page asks for an account Pulse has but was not told to use here. */
    var offer by mutableStateOf(false); private set
    /** The host whose certificate Android does not trust; the page waits for [trust]. */
    var untrusted by mutableStateOf(""); private set
    @Volatile var free = seen

    @SuppressLint("SetJavaScriptEnabled")
    fun start() {
        PortalLogin.now?.stop(); PortalLogin.now = this
        web.settings.javaScriptEnabled = true; web.settings.domStorageEnabled = true
        web.webChromeClient = object : android.webkit.WebChromeClient() { override fun onProgressChanged(v: WebView, p: Int) { progress = p } }
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, q: android.webkit.WebResourceRequest) = !q.url.scheme.orEmpty().startsWith("http")
            override fun onPageStarted(v: WebView, url: String, icon: android.graphics.Bitmap?) { title = android.net.Uri.parse(url).host.orEmpty() }
            override fun onReceivedSslError(v: WebView, h: android.webkit.SslErrorHandler, e: android.net.http.SslError) {
                val at = android.net.Uri.parse(e.url).host.orEmpty(); val id = at + "|" + e.certificate.toString()
                if (PortalLogin.certOk(c, id)) h.proceed() else if (seen) { held?.cancel(); held = h; heldId = id; untrusted = at } else h.cancel()
            }
        }
        Thread {
            net = net0 ?: PortalLogin.wifi(c)
            // the network's own account goes in when it has one
            (PortalNets.ssidOf(c, net) ?: PortalLogin.ssidNow)?.let { PortalLogin.ssidNow = it; ssid = it; PortalNets.markSeen(c, it) }
            runCatching { PortalLogin.dnsAside(c) }
            if (over) { runCatching { PortalLogin.dnsBack(c) }; return@Thread }
            net?.let { cm.bindProcessToNetwork(it) }
            PortalLogin.logout(c).takeIf { it.isNotBlank() }?.let { PortalLogin.hit(net, it); Thread.sleep(1200) }
            // no separate question for the portal's address first: the check address itself leads the page there, one round trip less
            val page = PortalLogin.url(c).ifBlank { page0?.takeIf { it.startsWith("http") } ?: PortalLogin.CHECK }
            main.post { if (!over) { web.loadUrl(page); main.postDelayed(look, 150) } }
            if (!seen) main.postDelayed({ end(false) }, 20_000)
            var n = 0
            val t0 = android.os.SystemClock.uptimeMillis()
            while (!over) {
                // a page left open in the background is not watched for ever: slower after a minute, given up after ten
                val age = android.os.SystemClock.uptimeMillis() - t0
                if (age > 600_000L) { main.post { end(false) }; break }
                // short waits so a portal that swallows requests does not hold the answer back; every third one is patient, for a slow line
                if (PortalLogin.probe(net, if (n++ % 3 == 2) 6000 else 1500) == null) { main.post { end(true) }; break }
                Thread.sleep(if (sentAt > 0 && android.os.SystemClock.uptimeMillis() - sentAt < 15_000) 300 else if (age > 60_000) 5000 else 1200)
            }
        }.start()
    }

    private var looks = 0
    private val look = object : Runnable {
        override fun run() {
            if (over) return
            val now = android.os.SystemClock.uptimeMillis(); looks++
            // sent once; sent again when the page still shows its form and nothing opened after 3.5 s, then it is left to the person
            val may = if (sent == 0) true else sent < 3 && now - sentAt > 3500
            val at = runCatching { android.net.Uri.parse(web.url.orEmpty()).host }.getOrNull().orEmpty()
            val u = PortalLogin.user(c); val p = PortalLogin.pass(c); val have = u.isNotEmpty() && p.isNotEmpty()
            val fill = have && typed == null && (PortalLogin.anywhere || PortalLogin.knows(c, at))
            if (seen) web.evaluateJavascript(PortalLogin.TYPED) { r -> runCatching {
                val a = org.json.JSONArray(org.json.JSONTokener(r).nextValue() as String); val now2 = a.getString(0) to a.getString(1)
                if (now2.first.isNotBlank() && now2.second.isNotEmpty() && now2 != (u to p)) { typed = now2; host = at }
            } }
            if (may) web.evaluateJavascript(PortalLogin.script(u, p, fill, free)) { r ->
                if (over) return@evaluateJavascript
                val got = r.orEmpty().trim('"')
                if (got == "form" || got == "wait" || got == "go") seenForm = true
                offer = got == "form" && have && !fill && typed == null
                if (got == "go") { sent++; sentAt = android.os.SystemClock.uptimeMillis(); host = at }
                // unseen and still nothing to fill in after 5 s: loaded once more
                if (!seen && !seenForm && looks == 25) web.reload()
            }
            main.postDelayed(this, if (looks < 150) 200 else 1500)
        }
    }

    fun useSaved() { PortalLogin.anywhere = true; offer = false }
    fun trust(yes: Boolean) { val h = held ?: return; held = null; untrusted = ""; if (yes) { PortalLogin.allowCert(c, heldId); h.proceed() } else h.cancel() }
    /** Given up (the page was closed, or another sign-in begins). */
    fun stop() = end(false)

    private fun end(ok: Boolean) {
        if (over) return; over = true
        main.removeCallbacks(look); held?.cancel(); held = null
        runCatching { web.stopLoading() }
        cm.bindProcessToNetwork(null)
        if (PortalLogin.now === this) PortalLogin.now = null
        PortalLogin.anywhere = false
        if (ok) { if (sent > 0 && typed == null) PortalLogin.learn(c, host)
            // Android looks at the network again at once, instead of minutes later: the "no internet" mark and the mobile data go
            net?.let { runCatching { cm.reportNetworkConnectivity(it, true) } } }
        if (PortalLogin.now == null) PortalLogin.ssidNow = null
        Thread { runCatching { PortalLogin.dnsBack(c) } }.start()
        done(ok)
    }
    /** Keeps the account typed by hand, for the next time on this portal. */
    fun remember() {
        val (u, p) = typed ?: return; val s = ssid
        // kept for this network by its name, so another Wi-Fi's page never gets it
        if (!s.isNullOrEmpty()) { val a = PortalNets.get(c, s); PortalNets.save(c, s, u.trim(), p, a?.url.orEmpty(), a?.logout.orEmpty(), a?.auto ?: true); PortalNets.learn(c, s, host) }
        else { PortalLogin.save(c, u.trim(), p, PortalLogin.baseUrl(c), PortalLogin.baseLogout(c)); PortalLogin.learn(c, host) }
    }
}

/** The card on the Network page: the saved account, the portal address (empty = found by itself), an optional log-out address, Sign in. */
@Composable
fun PortalLoginCard() {
    val ctx = LocalContext.current
    var user by remember { mutableStateOf(PortalLogin.baseUser(ctx)) }
    var pass by remember { mutableStateOf(PortalLogin.basePass(ctx)) }
    var url by remember { mutableStateOf(PortalLogin.baseUrl(ctx)) }
    var out by remember { mutableStateOf(PortalLogin.baseLogout(ctx)) }
    var open by remember { mutableStateOf(false) }
    PCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            com.umutk.pulse.PIcon("wifi", Look.accent, 20.dp)
            Text(tr("Wi-Fi sign-in page (any network: dorm, hotel, café…)", "Wi-Fi giriş sayfası (her ağ: yurt, otel, kafe…)"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 8.dp))
            com.umutk.pulse.PIcon(if (open) "chevronUp" else "chevronDown", T.sub, 20.dp, Modifier.clickable { open = !open }.padding(4.dp))
        }
        if (open) {
            Text(tr("Default account (networks without their own)", "Varsayılan hesap (kendi hesabı olmayan ağlar)"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp, bottom = 2.dp))
            PField(user, { user = it }, tr("User name / ID", "Kullanıcı adı / TC"), Modifier.fillMaxWidth(), icon = "person")
            PField(pass, { pass = it }, tr("Password", "Şifre"), Modifier.fillMaxWidth(), icon = "lock")
            PField(url, { url = it }, tr("Portal address (empty: automatic)", "Portal adresi (boş: otomatik)"), Modifier.fillMaxWidth(), icon = "globe")
            PField(out, { out = it }, tr("Log-out address (optional)", "Çıkış adresi (isteğe bağlı)"), Modifier.fillMaxWidth(), icon = "power")
            PortalNetsPart()
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // the page opens at once and signs in by itself; without a saved account it is filled in there
            PButton(tr("Sign in", "Giriş yap"), Modifier.weight(1f)) {
                PortalLogin.save(ctx, user.trim(), pass, url.trim(), out.trim())
                PortalLogin.anywhere = true
                PortalLogin.openPage(ctx)
            }
        }
    }
}

/**
 * The sign-in page itself, on the screen: opened by Android's "Sign in to network" or by the Sign in button. A saved account is typed in and sent by itself, a page with only a Connect
 * button has it pressed, and it closes the moment the internet answers. (It used to hand the request on to the phone's own sign-in app, which it often could not find: then nothing opened.)
 */
class PortalActivity : ComponentActivity() {
    private var portal: android.net.CaptivePortal? = null
    private var web: WebView? = null
    private var job: PortalRun? = null
    private var keep by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.umutk.pulse.Cfg.load(this); com.umutk.pulse.Opt.load(this)
        val net = if (android.os.Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(ConnectivityManager.EXTRA_NETWORK, Network::class.java)
            else @Suppress("DEPRECATION") intent.getParcelableExtra(ConnectivityManager.EXTRA_NETWORK)
        portal = if (android.os.Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(ConnectivityManager.EXTRA_CAPTIVE_PORTAL, android.net.CaptivePortal::class.java)
            else @Suppress("DEPRECATION") intent.getParcelableExtra(ConnectivityManager.EXTRA_CAPTIVE_PORTAL)
        // an address is taken only from Android itself, never from another app that opens this page
        val page = if (portal != null) intent.getStringExtra(ConnectivityManager.EXTRA_CAPTIVE_PORTAL_URL) else null
        if (net == null && PortalLogin.wifi(this) == null) { Toast.makeText(this, tr("Wi-Fi is not connected", "Wi-Fi bağlı değil"), Toast.LENGTH_SHORT).show(); PortalLogin.anywhere = false; finish(); return }
        val any = PortalLogin.anywhere
        val w = runCatching { WebView(this) }.getOrNull() ?: run { finish(); return }
        web = w
        val r = PortalRun(applicationContext, w, net, page, seen = true) { ok -> ended(ok) }
        job = r; r.start(); PortalLogin.anywhere = any
        setContent { com.umutk.pulse.LookHost { Page(w, r) } }
    }

    private fun ended(ok: Boolean) {
        if (!ok) return
        if (keep) job?.remember()
        runCatching { portal?.reportCaptivePortalDismissed() }
        Toast.makeText(this, tr("Wi-Fi: connected", "Wi-Fi: bağlandı"), Toast.LENGTH_SHORT).show()
        finish()
    }

    override fun onDestroy() { super.onDestroy(); job?.stop(); web?.let { w -> (w.parent as? android.view.ViewGroup)?.removeView(w); w.destroy() }; web = null }

    @Composable
    private fun Page(w: WebView, r: PortalRun) {
        androidx.activity.compose.BackHandler { if (w.canGoBack()) w.goBack() else finish() }
        Column(Modifier.fillMaxSize().background(T.bg).systemBarsPadding().imePadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                com.umutk.pulse.PIcon("close", T.text, 22.dp, Modifier.clickable { finish() }.padding(4.dp))
                Text(r.title, color = T.text, fontSize = 15.sp, maxLines = 1, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
                // the saved account on a portal it was not used on yet
                if (r.offer) com.umutk.pulse.PIcon("person", Look.accent, 22.dp, Modifier.clickable { r.useSaved() }.padding(4.dp))
                com.umutk.pulse.PIcon("refresh", T.text, 22.dp, Modifier.padding(start = 8.dp).clickable { w.reload() }.padding(4.dp))
            }
            Box(Modifier.fillMaxWidth().height(2.dp)) { if (r.progress in 1..99) Box(Modifier.fillMaxWidth(r.progress / 100f).height(2.dp).background(Look.accent)) }
            if (r.untrusted.isNotEmpty()) Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("The certificate of ${r.untrusted} is not trusted. Many Wi-Fi portals sign their own.", "${r.untrusted} sertifikası güvenilir değil. Birçok Wi-Fi sayfası kendi sertifikasını kullanır."), color = T.text, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { PButton(tr("Open anyway", "Yine de aç")) { r.trust(true) }; PButton(tr("Cancel", "İptal")) { r.trust(false); finish() } }
            }
            androidx.compose.ui.viewinterop.AndroidView({ w }, Modifier.weight(1f).fillMaxWidth())
            Row(Modifier.fillMaxWidth().clickable { keep = !keep }.padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                com.umutk.pulse.PCheck(keep, { keep = it })
                Text(r.ssid?.let { tr("Remember the account for $it", "$it için hesabı hatırla") } ?: tr("Remember the account", "Hesabı hatırla"), color = T.text, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
