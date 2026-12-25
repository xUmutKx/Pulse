package com.umutk.pulse.extras.tcmini

import android.content.Context
import android.webkit.WebChromeClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.umutk.pulse.PButton
import com.umutk.pulse.PIcon
import com.umutk.pulse.PProgress
import com.umutk.pulse.R
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.extras.ucuzbul.PkBar
import com.umutk.pulse.extras.ucuzbul.PkField
import com.umutk.pulse.extras.ucuzbul.PkIcon
import com.umutk.pulse.extras.ucuzbul.PkSwitch
import com.umutk.pulse.extras.ucuzbul.PkTab
import com.umutk.pulse.extras.ucuzbul.PkTabs
import com.umutk.pulse.extras.ucuzbul.PkTap
import com.umutk.pulse.extras.ucuzbul.pkTabsBelow
import com.umutk.pulse.tr
import com.umutk.pulse.ui.MaxWidthBox
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.json.JSONObject

/** A question before something is taken back or deleted. */
internal class TcAsk(val text: String, val yes: String, val run: () -> Unit)

/** The state of the whole app: the open page, the two web pages, the GSB session. */
internal class TcModel(val app: Context, activity: Context, private val scope: CoroutineScope) {
    val store = TcStore(app)
    val portal = TcPortal(this)
    val web = TcWeb(activity, this)

    var page by mutableStateOf("home")
        private set
    var title by mutableStateOf("")
    /** Goes up to load the open page again. */
    var tick by mutableIntStateOf(0)
    var ask by mutableStateOf<TcAsk?>(null)
    /** The account, as the pages show it; read again after every change. */
    var signedIn by mutableStateOf(store.signedIn)
        private set
    var name by mutableStateOf(store.name)
        private set
    /** The addresses for a leave, kept between the leave and the address page. */
    var homes by mutableStateOf<List<JSONObject>>(emptyList())
    val openSections = mutableStateListOf<String>()
    /** True on a dark look: the web pages are turned dark too. */
    var dark = true
    var query = ""

    fun toast(s: String) = Toast.makeText(app, s, Toast.LENGTH_LONG).show()
    fun go(p: String, t: String) { page = p; title = t; tick++ }
    fun home() { page = "home"; tick++ }

    /** Runs a request of a button. */
    fun act(f: suspend () -> Unit) {
        scope.launch { try { f() } catch (e: CancellationException) { throw e } catch (e: Exception) { toast(e.message ?: tr("Error", "Hata")) } }
    }

    // ---------------------------------------------------------------- GSB

    /** A request to GSB; null when it failed (the user has been told). An ended session opens the sign-in. */
    suspend fun gsb(method: String, path: String, body: JSONObject? = null, auth: Boolean = true, quiet: Boolean = false): Any? {
        val r = http(GSB + path, method, body?.toString(), if (auth) mapOf("Authorization" to "Bearer " + store.token) else emptyMap())
        if (r.code == 401 && auth) { store.signOut(); refresh(); if (!quiet) signIn(); return null }
        if (!r.ok) { if (!quiet) toast(tr("Error ", "Hata ") + r.code + ": " + r.body.take(160)); return null }
        return r.json ?: r.body
    }

    private fun refresh() { signedIn = store.signedIn; name = store.name }

    private var returned = 0L
    /** The session is over and the way back needs nothing from the user: the sign-in opens by itself, not more than once in a minute. */
    fun returns(gsb: Boolean) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (web.shown.isNotEmpty() || (returned != 0L && now - returned < 60_000)) return
        if (store.login() == null && !(gsb && store.token.isNotEmpty() && store.portal.isNotEmpty())) return
        returned = now
        if (gsb) signIn() else web.openPortal()
    }

    /** The page on the screen, as a favourite. */
    fun star() {
        val u = portal.at
        if (u.isEmpty()) return
        store.star(title, u)
        stars++
    }
    var stars by mutableIntStateOf(0)
    fun openFav(t: String, u: String) = portal.open(u, via = "enabiz.gov.tr" in u, name = t)

    /** The museums opened one after another. */
    private val museums = ArrayList<Museum>()
    val museum: Museum? get() = museums.lastOrNull()
    fun openMuseum(x: Museum) { if (page != "museumView") museums.clear(); museums.add(x); go("museumView", x.name) }

    fun signIn(own: Boolean = true) {
        if (web.shown.isNotEmpty()) return // several requests can find the session over at once
        web.openGsb(own)
        act {
            val u = find(gsb("GET", "/Account/GetLoginData", auth = false, quiet = true), "loginUrl")
            if (web.shown != "gsb") return@act
            // the first request of a cold start may fail: the address has been the same for years
            web.signIn(u ?: "https://giris.gsb.gov.tr/?appid=F9611508-EE31-4A1F-8C79-C289C0C47218")
        }
    }

    fun verify(token: String) = act {
        val a = gsb("POST", "/Account/VerifyToken", JSONObject().put("token", token), auth = false)
        val t = find(a, "token")
        if (t == null) { if (a != null) toast(tr("The sign-in was not accepted", "Giriş kabul edilmedi")); web.close(); return@act }
        store.token = t
        store.name = find(a, "fullName").orEmpty()
        store.tc = find(a, "identityNumber").orEmpty()
        store.portal = "1"
        store.saveAccount()
        web.keepCookies()
        refresh()
        web.close()
        home()
        loadHomes(true)
    }

    fun portalOpen() {
        store.portal = "1"
        toast(tr("Signed in to e-Devlet", "e-Devlet girişi tamam"))
        if (page == "portal") portal.again() else home()
    }

    suspend fun loadHomes(quiet: Boolean = false) { gsb("GET", "/KYK/OgrenciDetay", quiet = quiet)?.let { a -> listNamed(a, "evci")?.let { homes = it.objects() } } }

    fun addAccount() { store.saveAccount(); closePortal(); signIn(own = false) }

    fun use(o: JSONObject) {
        store.useAccount(o)
        web.forget()
        homes = emptyList()
        refresh()
        home()
    }

    fun remove(id: String) {
        store.dropAccount(id)
        if (id == store.tc) {
            store.signOut()
            closePortal()
            homes = emptyList()
            refresh()
            store.accounts.firstOrNull()?.let { use(it) } ?: home()
        } else tick++
    }

    fun closePortal() { web.forget(); store.portal = "" }

    fun back(leave: () -> Unit) {
        when {
            web.shown.isNotEmpty() -> web.back()
            page == "portal" && portal.from == "museumCard" -> go("museumCard", "MüzeKart")
            page == "portal" && portal.canGoBack() -> portal.goBack()
            page == "portal" && portal.from == "health" -> go("health", "e-Nabız")
            page == "portal" && portal.from == "museum" -> go("museum", tr("Museums", "Müzeler"))
            page == "museumCard" -> go("museum", tr("Museums", "Müzeler"))
            page == "museumView" -> { museums.removeLastOrNull(); if (museums.isEmpty()) go("museum", tr("Museums", "Müzeler")) else go("museumView", museums.last().name) }
            page == "leaveForm" -> go("leave", tr("Leave", "İzin"))
            page != "home" -> home()
            else -> leave()
        }
    }
}

/** TC mini: a light shell for the user's own e-Devlet, dormitory (GSB), museum card and e-Nabız accounts. */
@Composable
fun TcMiniHub(back: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val m = remember { TcModel(ctx.applicationContext, ctx, scope) }
    val dark = T.dark
    // the arrow does what the back key does, inside a page too
    val keys = LocalOnBackPressedDispatcherOwner.current
    SideEffect { m.dark = dark }
    val life = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(life) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) m.web.resumed() }
        life.addObserver(o)
        onDispose { life.removeObserver(o) }
    }
    DisposableEffect(Unit) { onDispose { m.portal.close(); m.web.destroy() } }
    LaunchedEffect(Unit) { if (m.store.open) m.openSections.addAll(sections.map { it.id }); if (m.signedIn) m.loadHomes(true) else m.returns(true) }
    BackHandler { m.back(back) }

    MaxWidthBox {
        Hidden(m)
        Column(Modifier.fillMaxSize().zIndex(1f).background(T.bg)) {
            PkBar(if (m.page == "home") "TC mini" else m.title, { keys?.onBackPressedDispatcher?.onBackPressed() ?: m.back(back) }) {
                PkTap(tr("Refresh", "Yenile"), onClick = { if (m.page == "portal") m.portal.reload() else m.tick++ }) { PIcon("refresh", T.text, 22.dp) }
                if (m.page == "portal" && m.web.hiddenOn) {
                    if (m.portal.rows?.isNotEmpty() == true) {
                        val on = remember(m.stars, m.title, m.portal.pageNo) { m.store.isStar(m.portal.at) }
                        PkTap(tr("Favourite", "Favori"), onClick = { m.star() }) { PkIcon(if (on) R.drawable.tcmini_ic_star_on else R.drawable.tcmini_ic_star, if (on) Color(0xFFF5B301) else T.text, 22.dp) }
                    }
                    PkTap(tr("The page itself", "Sayfanın kendisi"), onClick = { m.web.reveal(m.title, byUser = true) }) { PkIcon(R.drawable.tcmini_ic_web, T.text, 22.dp) }
                }
            }
            val tabs = listOf(
                PkTab(tr("Home", "Ana sayfa")) { PkIcon(R.drawable.tcmini_ic_home, it, 20.dp) },
                PkTab(tr("Search", "Ara")) { PkIcon(R.drawable.tcmini_ic_search, it, 20.dp) },
                PkTab(tr("Profile", "Profil")) { PkIcon(R.drawable.tcmini_ic_person, it, 20.dp) },
            )
            val sel = when (m.page) { "home" -> 0; "search" -> 1; "profile" -> 2; else -> -1 }
            val pick = { i: Int -> when (i) { 0 -> m.home(); 1 -> { m.query = ""; m.go("search", tr("Search e-Devlet", "e-Devlet'te ara")) }; else -> m.go("profile", tr("Profile", "Profil")) } }
            if (!pkTabsBelow) PkTabs(tabs, sel, pick)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                // the portal's page is changed by itself, not made again
                if (m.page == "portal") PortalPage(m) else key(m.page, m.tick) {
                    when (m.page) {
                        "home" -> HomePage(m)
                        "search" -> SearchPage(m)
                        "profile" -> ProfilePage(m)
                        "leave" -> LeavePage(m)
                        "leaveForm" -> LeaveForm(m)
                        "address" -> AddressPage(m)
                        "transfer" -> RequestPage(m, "/KYK/OgrencininNakilTalebiveNakilOlabilecegiYurtListesi", "/KYK/OgrencininNakilTalebiniSil", tr("Cancel the transfer request", "Nakil talebini iptal et"))
                        "leaving" -> RequestPage(m, "/KYK/GetirOgrencininKayitSilmeTalebini", "/KYK/OgrencininKayitSilmeTalebiniSil", tr("Cancel the request to leave", "Kayıt silme talebini iptal et"))
                        "wish" -> WishPage(m)
                        "events" -> EventsPage(m)
                        "health" -> HealthPage(m)
                        "museum" -> MuseumPage(m)
                        "museumView" -> MuseumView(m)
                        "museumCard" -> CardPage(m)
                    }
                }
            }
            if (pkTabsBelow) PkTabs(tabs, sel, pick)
        }
        if (m.web.shown.isNotEmpty() && m.web.shown != "check") { Front(m); if (!m.web.pageOnly) SignScreen(m) }
    }
    Questions(m)
}

/** The page that works in the background: full size but behind everything and closed to touches, or in front when it asks who the user is. */
@Composable
private fun Hidden(m: TcModel) {
    if (!m.web.hiddenOn) return
    val check = m.web.shown == "check"
    BoxWithConstraints(Modifier.fillMaxSize().zIndex(if (check) 3f else 0f)) {
        val w = maxWidth
        val h = maxHeight
        Column(Modifier.fillMaxSize().then(if (check) Modifier.background(T.bg) else Modifier)) {
            if (check) WebBar(m)
            AndroidView({ m.web.shield }, if (check) Modifier.fillMaxWidth().weight(1f) else Modifier.requiredSize(minOf(w, 360.dp), minOf(h, 780.dp)).alpha(0f))
        }
    }
}

@Composable
private fun Front(m: TcModel) {
    val open = m.web.pageOnly
    Column(Modifier.fillMaxSize().zIndex(if (open) 2f else 0f).then(if (open) Modifier.background(T.bg) else Modifier)) {
        if (open) WebBar(m)
        AndroidView({ m.web.frontShield.also { (it.parent as? android.view.ViewGroup)?.removeView(it) } }, Modifier.fillMaxWidth().weight(1f).alpha(if (open) 1f else 0f))
    }
}

/** The title of a web page with the address it really is at. */
@Composable
private fun WebBar(m: TcModel) {
    PkBar(m.web.title, { m.web.back() }, m.web.host) {
        PkTap(tr("Refresh", "Yenile"), onClick = { m.web.reload() }) { PIcon("refresh", T.text, 22.dp) }
        PkTap(tr("Close", "Kapat"), onClick = { val check = m.web.shown == "check"; m.web.close(); if (check) m.portal.stopped() }) { PIcon("close", T.text, 20.dp) }
    }
    if (m.web.signing) {
        var stay by remember { mutableStateOf(m.store.stay) }
        PkSwitch("key", tr("Stay signed in (password encrypted on this phone)", "Oturum açık kalsın (şifre bu telefonda şifreli saklanır)"), stay) { stay = it; m.web.stay(it) }
    }
    if (m.web.progress < 100) PProgress(m.web.progress / 100f, Modifier.fillMaxWidth())
}

/** The questions of a page and of the app, the file picker, the storage permission. */
@Composable
private fun Questions(m: TcModel) {
    m.web.ask?.let { a ->
        var v by remember(a) { mutableStateOf(a.prompt.orEmpty()) }
        fun end(yes: Boolean) { m.web.ask = null; a.answer(yes, v) }
        WinAlert({ end(false) }, title = { Text("e-Devlet") }, text = {
            Column {
                Text(a.text)
                if (a.prompt != null) PkField(v, { v = it }, "", Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        }, confirmButton = { PButton(tr("OK", "Tamam")) { end(true) } }, dismissButton = if (a.cancel) ({ PButton(tr("Cancel", "Vazgeç")) { end(false) } }) else null, iconKey = "question")
    }
    m.ask?.let { a ->
        WinAlert({ m.ask = null }, title = { Text("TC mini") }, text = { Text(a.text) }, confirmButton = { PButton(a.yes, danger = true) { m.ask = null; a.run() } },
            dismissButton = { PButton(tr("Cancel", "Vazgeç")) { m.ask = null } }, warn = true, iconKey = "question")
    }
    val files = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r -> m.web.picked(WebChromeClient.FileChooserParams.parseResult(r.resultCode, r.data)) }
    val pick = m.web.chooser
    LaunchedEffect(pick) { if (pick != null) { m.web.chooser = null; runCatching { files.launch(pick) }.onFailure { m.web.picked(null) } } }
    var again by remember { mutableStateOf<(() -> Unit)?>(null) }
    val storage = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) again?.invoke(); again = null }
    val wait = m.web.waitingForStorage
    LaunchedEffect(wait) { if (wait != null) { again = wait; m.web.waitingForStorage = null; storage.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) } }
}
