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
    fun user(c: Context) = sp(c).getString("user", "").orEmpty()
    fun pass(c: Context) = sp(c).getString("pass", "").orEmpty()
    fun url(c: Context) = sp(c).getString("url", "").orEmpty()
    fun logout(c: Context) = sp(c).getString("logout", "").orEmpty()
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
        val cm = c.getSystemService(ConnectivityManager::class.java) ?: return
        val req = android.net.NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
        val main = Handler(Looper.getMainLooper())
        runCatching {
            cm.registerNetworkCallback(req, object : ConnectivityManager.NetworkCallback() {
                override fun onLost(network: Network) { tried -= network; opened -= network }
                override fun onCapabilitiesChanged(network: Network, nc: NetworkCapabilities) {
                    if (!nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)) return
                    // no account saved: the sign-in page opens by itself, once per network (as a laptop does), unless turned off
                    if ((user(c).isEmpty() || pass(c).isEmpty()) && sp(c).getBoolean("auto_open", true) && network !in opened) {
                        opened += network
                        Thread {
                            val loc = probe(network)
                            if (loc == null || loc == PROBE_FAILED) return@Thread
                            main.post { openPage(c, loc) }
                        }.start()
                        return
                    }
                    if (user(c).isEmpty() || pass(c).isEmpty() || running) return
                    val now = System.currentTimeMillis()
                    if (now - lastRun < 30_000L || network in tried) return
                    lastRun = now; running = true; tried += network
                    main.post {
                        run(c, network, null) { ok ->
                            running = false
                            if (ok) Toast.makeText(c, tr("Wi-Fi: signed in", "Wi-Fi: giriş yapıldı"), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            })
            watching = true
        }
    }

    /** Networks whose sign-in page was opened already. */
    private val opened = java.util.Collections.synchronizedSet(HashSet<Network>())

    /** Opens a Wi-Fi's sign-in page: the phone's own sign-in app when it takes the address, else the browser. */
    private fun openPage(c: Context, url: String) {
        val i = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { c.startActivity(i) }.onFailure {
            Toast.makeText(c, tr("Wi-Fi asks to sign in", "Wi-Fi giriş istiyor"), Toast.LENGTH_SHORT).show()
        }
    }
    fun autoOpen(c: Context) = sp(c).getBoolean("auto_open", true)
    fun setAutoOpen(c: Context, on: Boolean) = sp(c).edit().putBoolean("auto_open", on).apply()

    /** The Wi-Fi network (the one with the portal), or null. */
    fun wifi(c: Context): Network? {
        val cm = c.getSystemService(ConnectivityManager::class.java)
        return cm.allNetworks.firstOrNull { cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true }
    }

    /** Sent back by [probe] when the check itself failed (slow portal, no answer): NOT the same as an open internet. */
    const val PROBE_FAILED = "\u0000failed"

    /**
     * Where the portal sends a plain request (its sign-in page), null only when the internet answered (204), or [PROBE_FAILED].
     * A slow portal used to time out after 2.5 s and the failure read as "the internet is open", so Sign in did nothing (fixed: 6 s and a failure is a failure).
     */
    fun probe(net: Network?): String? = try {
        val u = URL("http://connectivitycheck.gstatic.com/generate_204")
        val conn = (net?.openConnection(u) ?: u.openConnection()) as HttpURLConnection
        conn.instanceFollowRedirects = false; conn.connectTimeout = 6000; conn.readTimeout = 6000; conn.useCaches = false
        val code = conn.responseCode
        val loc = conn.getHeaderField("Location")
        conn.disconnect()
        if (code == 204) null else loc ?: "http://connectivitycheck.gstatic.com/generate_204"
    } catch (e: Exception) { PROBE_FAILED }

    private fun hit(net: Network?, address: String) = runCatching {
        val u = URL(address)
        val conn = (net?.openConnection(u) ?: u.openConnection()) as HttpURLConnection
        conn.connectTimeout = 6000; conn.readTimeout = 6000; conn.responseCode; conn.disconnect()
    }

    private fun js(s: String) = "'" + s.replace("\\", "\\\\").replace("'", "\\'") + "'"

    /** Fills the first name field, the password field and every unchecked box (terms), then presses the send button (or sends the form). */
    private fun fillScript(user: String, pass: String) = """
        (function(){
          var vis=function(e){return e && e.offsetParent!==null && !e.disabled;};
          var ins=[].slice.call(document.querySelectorAll('input'));
          var pw=ins.filter(function(e){return e.type=='password' && vis(e);})[0];
          var txs=ins.filter(function(e){return /^(text|email|tel|number|)$/.test(e.type) && vis(e);});
          // the account field by its name first (TC kimlik no, user name, e-mail, phone: GSBWIFI, KYK and hotel portals), else the first text field
          var tx=txs.filter(function(e){return /tc|kimlik|user|kullan|login|uname|email|e-posta|mail|phone|telefon|gsm|id/i.test((e.name||'')+' '+(e.id||'')+' '+(e.placeholder||'')+' '+(e.getAttribute('aria-label')||''));})[0]||txs[0];
          if(!pw && !tx) return 'none';
          var set=function(e,v){ if(!e) return; e.focus(); e.value=v; e.dispatchEvent(new Event('input',{bubbles:true})); e.dispatchEvent(new Event('change',{bubbles:true})); };
          set(tx, ${js(user)}); set(pw, ${js(pass)});
          ins.filter(function(e){return e.type=='checkbox' && !e.checked && vis(e);}).forEach(function(e){e.click();});
          var f=(pw||tx).form;
          var b=(f?f:document).querySelector('button[type=submit],input[type=submit],button:not([type]),input[type=image],a.btn,button')
            ||[].slice.call(document.querySelectorAll('a,button,div[role=button],span[role=button]')).filter(function(e){return vis(e)&&/giri[sş]|ba[gğ]lan|login|sign in|connect|oturum/i.test(e.innerText||e.value||'');})[0];
          if(b){ b.click(); return 'click'; }
          if(f){ f.submit(); return 'submit'; }
          return 'filled';
        })();
    """.trimIndent()

    /**
     * Signs in: binds the app to the Wi-Fi, calls the log-out address, opens the portal page in an unseen WebView, fills it in and sends it, then checks the internet.
     * [done] gets true when the internet answers afterwards. Call on the main thread.
     */
    @SuppressLint("SetJavaScriptEnabled")
    fun run(ctx: Context, net0: Network? = null, page0: String? = null, done: (Boolean) -> Unit) {
        val c = ctx.applicationContext
        val user = user(c); val pass = pass(c)
        if (user.isEmpty() || pass.isEmpty()) { done(false); return }
        val cm = c.getSystemService(ConnectivityManager::class.java)
        val net = net0 ?: wifi(c)
        val main = Handler(Looper.getMainLooper())
        Thread {
            if (net != null) cm.bindProcessToNetwork(net)
            logout(c).takeIf { it.isNotBlank() }?.let { hit(net, it); Thread.sleep(1200) }
            // the address the system's "Sign in to network" gave comes first when none is saved
            // a check that failed (slow portal) still opens the check address: the WebView follows the portal's own redirect to its page
            val page = url(c).ifBlank { page0?.takeIf { it.startsWith("http") } ?: probe(net)?.let { if (it == PROBE_FAILED) "http://connectivitycheck.gstatic.com/generate_204" else it } ?: "" }
            if (page.isEmpty()) { cm.bindProcessToNetwork(null); main.post { done(true) }; return@Thread }
            main.post {
                val web = WebView(c)
                web.settings.javaScriptEnabled = true
                web.settings.domStorageEnabled = true
                var tries = 0
                var finished = false
                var looking = false
                fun finish() {
                    if (finished) return; finished = true
                    // the internet is checked every 0.6 s and the sign-in ends the moment it answers (it used to wait 3.5 s first)
                    Thread {
                        var open = false
                        val t0 = System.currentTimeMillis()
                        var again = 0
                        while (!open && System.currentTimeMillis() - t0 < 15_000) {
                            Thread.sleep(700); open = probe(net) == null
                            // still closed after a few seconds: the button is pressed again (a page whose script was not ready swallowed the first press)
                            if (!open && again < 2 && System.currentTimeMillis() - t0 > 3500L * (again + 1)) { again++; main.post { runCatching { web.evaluateJavascript(fillScript(user, pass), null) } } }
                        }
                        cm.bindProcessToNetwork(null)
                        main.post { web.destroy(); done(open) }
                    }.start()
                }
                web.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String) {
                        // one search loop only: every redirect of the portal ends in onPageFinished, and two loops pressed the button twice
                        if (finished || looking) return
                        looking = true
                        // the form is filled as soon as it is there: looked for every 0.25 s (a page that draws it late), reloaded only after 3 s without it
                        fun attempt() {
                            if (finished) return
                            view.evaluateJavascript(fillScript(user, pass)) { r ->
                                tries++
                                when {
                                    r?.contains("none") != true -> finish()
                                    tries % 12 == 0 && tries < 36 -> { view.reload(); main.postDelayed({ attempt() }, 1200) }
                                    tries < 36 -> main.postDelayed({ attempt() }, 250)
                                    else -> finish()
                                }
                            }
                        }
                        // a short wait first: pages that build their form with a script ignore a press made before it is ready
                        main.postDelayed({ attempt() }, 700)
                    }
                }
                web.loadUrl(page)
                main.postDelayed({ finish() }, 20_000)
            }
        }.start()
    }
}

/** The card on the Network page: the saved account, the portal address (empty = found by itself), an optional log-out address, Sign in. */
@Composable
fun PortalLoginCard() {
    val ctx = LocalContext.current
    var user by remember { mutableStateOf(PortalLogin.user(ctx)) }
    var pass by remember { mutableStateOf(PortalLogin.pass(ctx)) }
    var url by remember { mutableStateOf(PortalLogin.url(ctx)) }
    var out by remember { mutableStateOf(PortalLogin.logout(ctx)) }
    var busy by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf(false) }
    PCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            com.umutk.pulse.PIcon("wifi", Look.accent, 20.dp)
            Text(tr("Wi-Fi sign-in page (any network: dorm, hotel, café…)", "Wi-Fi giriş sayfası (her ağ: yurt, otel, kafe…)"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 8.dp))
            com.umutk.pulse.PIcon(if (open) "chevronUp" else "chevronDown", T.sub, 20.dp, Modifier.clickable { open = !open }.padding(4.dp))
        }
        if (open) {
            PField(user, { user = it }, tr("User name / ID", "Kullanıcı adı / TC"), Modifier.fillMaxWidth(), icon = "person")
            PField(pass, { pass = it }, tr("Password", "Şifre"), Modifier.fillMaxWidth(), icon = "lock")
            PField(url, { url = it }, tr("Portal address (empty: automatic)", "Portal adresi (boş: otomatik)"), Modifier.fillMaxWidth(), icon = "globe")
            PField(out, { out = it }, tr("Log-out address (optional)", "Çıkış adresi (isteğe bağlı)"), Modifier.fillMaxWidth(), icon = "power")
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PButton(if (busy) "…" else tr("Sign in", "Giriş yap"), Modifier.weight(1f)) {
                if (busy) return@PButton
                PortalLogin.save(ctx, user.trim(), pass, url.trim(), out.trim())
                if (user.isBlank() || pass.isBlank()) { open = true; return@PButton }
                busy = true
                PortalLogin.run(ctx) { ok ->
                    busy = false
                    Toast.makeText(ctx, if (ok) tr("Connected", "Bağlandı") else tr("Sign-in did not open the internet", "Giriş interneti açmadı"), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

/** Android's "Sign in to network" can open Pulse: with a saved account it signs in unseen and tells the system the portal is done.
 *  Nothing pops up: with no account saved the request goes on to the phone's own sign-in app, and a failed sign-in only shows a short note
 *  (it used to open a Pulse window or the browser by itself every time a portal Wi-Fi was joined). */
class PortalActivity : ComponentActivity() {
    private var net: Network? = null
    private var portal: android.net.CaptivePortal? = null
    private var page: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        net = if (android.os.Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(ConnectivityManager.EXTRA_NETWORK, Network::class.java)
            else @Suppress("DEPRECATION") intent.getParcelableExtra(ConnectivityManager.EXTRA_NETWORK)
        portal = if (android.os.Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(ConnectivityManager.EXTRA_CAPTIVE_PORTAL, android.net.CaptivePortal::class.java)
            else @Suppress("DEPRECATION") intent.getParcelableExtra(ConnectivityManager.EXTRA_CAPTIVE_PORTAL)
        page = intent.getStringExtra(ConnectivityManager.EXTRA_CAPTIVE_PORTAL_URL)
        if (PortalLogin.user(this).isEmpty() || PortalLogin.pass(this).isEmpty()) { handOn(); finish(); return }
        signIn()
    }

    /** The same request to the phone's own sign-in app (Android's CaptivePortalLogin), never back to Pulse. */
    private fun handOn() {
        val i = android.content.Intent(intent).setComponent(null).setPackage(null)
        val other = runCatching {
            @Suppress("DEPRECATION") packageManager.queryIntentActivities(i, 0)
        }.getOrNull().orEmpty().firstOrNull { it.activityInfo.packageName != packageName } ?: return
        runCatching { startActivity(i.setClassName(other.activityInfo.packageName, other.activityInfo.name)) }
    }

    private fun signIn() {
        PortalLogin.run(this, net, page) { ok ->
            if (ok) runCatching { portal?.reportCaptivePortalDismissed() }
            Toast.makeText(this, if (ok) tr("Wi-Fi: signed in", "Wi-Fi: giriş yapıldı") else tr("Wi-Fi sign-in did not open the internet", "Wi-Fi girişi interneti açmadı"), Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
