// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.compose.animation.togetherWith

/** Never cleared: closing the window stopped every download that was running in it. */
private object PunkKept : androidx.lifecycle.ViewModelStoreOwner { override val viewModelStore = androidx.lifecycle.ViewModelStore() }

class PunkActivity : ComponentActivity() {
    private val store by lazy { androidx.lifecycle.ViewModelProvider(PunkKept, androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.getInstance(application))[Store::class.java] }

    private var notifAskedAt = 0L
    private var notifFromSwitch = false
    private val notifPerm = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { ok ->
        // a switch in the settings asked and Android answered at once with no window: the permission was refused for good, so its settings page opens
        if (!ok && notifFromSwitch && android.os.SystemClock.elapsedRealtime() - notifAskedAt < 600) NotifPerm.openSettings(this)
        notifFromSwitch = false
    }
    /** Asks for the notification permission; [fromSwitch] is a settings switch the user just turned on. */
    fun askNotifications(fromSwitch: Boolean) {
        if (android.os.Build.VERSION.SDK_INT < 33 || NotifPerm.granted(this)) return
        notifFromSwitch = fromSwitch; notifAskedAt = android.os.SystemClock.elapsedRealtime()
        runCatching { notifPerm.launch(android.Manifest.permission.POST_NOTIFICATIONS) }.onFailure { if (fromSwitch) NotifPerm.openSettings(this) }
    }
    override fun onStart() { super.onStart(); AppState.foreground = true; AppState.activity = this }
    override fun onStop() { AppState.foreground = false; if (AppState.activity === this) AppState.activity = null; super.onStop() }
    override fun onResume() {
        super.onResume()
        AppState.foreground = true; AppState.activity = this
        // an install confirmation Android could not show while the store was in the background
        window.decorView.post { InstallBus.showNext(this) }
        store.onForeground()
    }

    override fun onNewIntent(intent: android.content.Intent) { super.onNewIntent(intent); setIntent(intent); takeLink(intent) }
    /** A Google Play link (market://details?id=…, play.google.com/store/apps/details?id=…) opens that app's page here. */
    companion object { const val UPDATE_ALL = "com.punkstore.action.UPDATE_ALL" }
    private fun takeLink(i: android.content.Intent?) {
        if (i?.action == UPDATE_ALL) { store.updateAllReq = true; return }
        val u = i?.takeIf { it.action == android.content.Intent.ACTION_VIEW }?.data ?: return
        // punkstore://app/<package> (sale alarm, shares) and punkstore://list?p=a,b,c (QR code of an app list)
        if (u.scheme == "punkstore") {
            when (u.host) {
                "list" -> AppList.linkPkgs(u).takeIf { it.isNotEmpty() }?.let { store.linkList = it }
                "app" -> u.path?.trim('/')?.takeIf { it.isNotBlank() && it.matches(Regex("[A-Za-z0-9_.:]+")) }?.let { store.linkPkg = it }
            }
            return
        }
        val ok = u.scheme == "market" || (u.host ?: "").endsWith("play.google.com")
        val pkg = runCatching { u.getQueryParameter("id") }.getOrNull()?.trim()
        // an app that asks for its own Play page (its update or "get it from Google Play" prompt) goes to the Play Store: opening it here looped back
        if (ok && pkg != null && com.umutk.pulse.features.PlayForward.selfLink(this, pkg)) {
            com.umutk.pulse.features.PlayForward.toPlay(this, u, pkg)
            if (!AppState.foreground) finish()
            return
        }
        if (ok && !pkg.isNullOrBlank() && pkg.matches(Regex("[A-Za-z0-9_.]+"))) store.linkPkg = pkg
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // in recents: the home-screen icon picked for Punk Store (a glass colour), else its black AMOLED icon from the manifest
        runCatching {
            val l = com.umutk.pulse.extras.store.LauncherGlass.lookOf(this, "PunkLauncher")
            if (l != com.umutk.pulse.extras.store.LauncherGlass.LINE) com.umutk.pulse.extras.store.LauncherGlass.variantIcon(this, "PunkLauncher", l)?.let { d ->
                val b = android.graphics.Bitmap.createBitmap(192, 192, android.graphics.Bitmap.Config.ARGB_8888)
                d.setBounds(0, 0, 192, 192); d.draw(android.graphics.Canvas(b))
                @Suppress("DEPRECATION") setTaskDescription(android.app.ActivityManager.TaskDescription("Punk Store", b))
            }
        }
        CrashLog.install(applicationContext)
        Browser.context = applicationContext
        AutoUpdate.apply(this)
        SteamDbWeb.ctx = applicationContext
        // the notification permission is asked once, on the very first start: a "Don't allow", Back or a tap outside is the answer, and it is not asked again by itself
        // (the "Auto-check and notify" and "Sale alarm" switches ask again, or open the settings page when Android no longer shows the window)
        if (savedInstanceState == null && NotifPerm.firstAsk(this)) askNotifications(false)
        if (savedInstanceState == null) takeLink(intent)
        setContent {
            PunkTheme(store.design, store.dark, store.amoled) {
                val d = androidx.compose.ui.platform.LocalDensity.current
                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, d.fontScale * store.fontScale)) { androidx.compose.material3.ProvideTextStyle(androidx.compose.ui.text.TextStyle(fontWeight = if (store.boldText) androidx.compose.ui.text.font.FontWeight.SemiBold else null)) { Root(store) } }
            }
        }
    }
}

enum class Tab(private val tr: String, private val en: String, val bottom: Boolean = true) {
    STORE("Mağaza", "Store"), DISCOVER("Keşfet", "Discover"), SEARCH("Ara", "Search", false), LIBRARY("Kütüphane", "Library"), UPDATES("İndirilenler", "Downloads"), PROFILE("Profil", "Profile", false), MENU("Menü", "Menu");
    val label get() = t(tr, en)
}

/** Gezinme anlık görüntüleri: AnimatedContent eski ve yeni ekranı ayrı ayrı çizebilsin diye. */
private data class FullNav(val ach: Boolean, val steamAcc: Boolean, val about: Boolean, val login: Boolean, val pkg: String?, val native: String?) {
    val depth get() = if (pkg != null) 1 else if (ach || steamAcc || about || login || native != null) 2 else 0
}
private data class InnerNav(val pkg: String?, val tab: Tab, val materialSearch: Boolean, val overlay: String?, val wishlist: Boolean, val settings: Boolean, val category: String?)

@Composable
fun Root(s: Store) {
    var tab by remember { mutableStateOf(Tab.STORE) }
    var prevTab by remember { mutableStateOf(Tab.STORE) }
    var openPkg by remember { mutableStateOf<String?>(null) }
    var category by remember { mutableStateOf<String?>(null) }
    var wishlist by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var login by remember { mutableStateOf(false) }
    var about by remember { mutableStateOf(false) }
    var achScreen by remember { mutableStateOf(false) }
    var steamAcc by remember { mutableStateOf(false) }
    var nativePage by remember { mutableStateOf<String?>(null) }
    var overlay by remember { mutableStateOf<String?>(null) }
    var splash by remember { mutableStateOf(s.splash) }
    LaunchedEffect(s.xp, s.apps.size, s.liked, s.seen.size, s.lastCheck, s.design, s.method, s.googleEmail, s.photo, s.userName, s.showcase.size, s.filters, s.steamId, s.updateCount) { s.checkAchievements() }
    LaunchedEffect(s.apps.size, s.steamMap.size) { kotlinx.coroutines.delay(6000); s.prepareSplash() }
    LaunchedEffect(s.achToast) { if (s.achToast != null) { kotlinx.coroutines.delay(4500); s.dismissToast() } }
    fun nav(k: String) {
        category = null; wishlist = false; settings = false; overlay = null; openPkg = null; nativePage = null
        when (k) {
            "store" -> tab = Tab.STORE; "discover" -> tab = Tab.DISCOVER; "library" -> tab = Tab.LIBRARY; "updates" -> tab = Tab.UPDATES; "profile" -> tab = Tab.PROFILE; "menu" -> tab = Tab.MENU; "downloads" -> tab = Tab.UPDATES; "umutk" -> { tab = Tab.STORE; category = UMUTK_CAT };"search" -> { PunkSearch.tap++; if (tab != Tab.SEARCH) prevTab = tab; tab = Tab.SEARCH }
            "wishlist" -> wishlist = true; "settings" -> settings = true; "about" -> about = true; "achievements", "achv" -> achScreen = true; "steam" -> steamAcc = true
            "points", "community", "market", "workshop" -> nativePage = k
            "refresh" -> { s.refresh(); s.checkUpdates(true); s.loadSteamStore() }
            "daily" -> s.apps.filter { it.cover != null }.let { l -> if (l.isNotEmpty()) openPkg = l[((System.currentTimeMillis() / 86400000L) % l.size).toInt()].pkg }
            "random" -> s.apps.filter { it.cover != null }.let { l -> if (l.isNotEmpty()) openPkg = l.random().pkg }
            else -> if (k.startsWith("app:")) openPkg = k.removePrefix("app:") else overlay = "f:$k"
        }
    }
    LaunchedEffect(openPkg) { openPkg?.let { s.noteView(it) } }
    // Google Play link from outside: find the app (catalog, then Play / Aptoide) and open its page
    LaunchedEffect(s.linkPkg) {
        val p = s.linkPkg ?: return@LaunchedEffect
        s.linkPkg = null
        if (s.anyPkg(p) == null) runCatching { s.openByPackage(p) }
        nav("app:$p")
    }
    // the widget's "Update all": wait for the check to finish, then queue every update
    val ctxR = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(s.updateAllReq) {
        if (!s.updateAllReq) return@LaunchedEffect
        tab = Tab.UPDATES; openPkg = null
        kotlinx.coroutines.withTimeoutOrNull(90_000L) { kotlinx.coroutines.delay(1500); while (s.checking) kotlinx.coroutines.delay(500) }
        s.updateItems.forEach { s.getOrUpdate(it, ctxR) }
        s.updateAllReq = false
    }
    s.linkList?.let { l -> ImportListDialog(s, l) { s.linkList = null } }
    val app = openPkg?.let { s.byPkg(it) ?: s.anyPkg(it) }?.takeIf { it.source != "LOCAL" }
    BackHandler(enabled = overlay != null || achScreen || steamAcc || about || login || app != null || category != null || wishlist || settings || nativePage != null) {
        when { overlay != null -> overlay = null; achScreen -> achScreen = false; steamAcc -> steamAcc = false; about -> about = false; login -> login = false; nativePage != null -> nativePage = null; app != null -> openPkg = null; wishlist -> wishlist = false; settings -> settings = false; else -> category = null }
    }

    // Liste ekranlarının kaydırma konumu ayrıntı açılıp kapanınca korunsun: durum burada, liste/ayrıntı geçişinin üstünde tutulur
    val saver = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    val inner = InnerNav(if (app != null && s.design.steam) openPkg else null, if (tab == Tab.SEARCH && s.design.steam) prevTab else tab, tab == Tab.SEARCH && !s.design.steam, overlay, wishlist, settings, category)
    var listKey by remember { mutableStateOf("") }
    // Başka bir liste ekranına geçince eskisinin konumu atılır (sekme değişiminde davranış eskisi gibi)
    LaunchedEffect(inner) { val k = inner.toString(); if (inner.pkg == null && k != listKey) { if (listKey.isNotEmpty()) saver.removeState(listKey); listKey = k } }
    LaunchedEffect(tab) { if (tab != Tab.SEARCH) saver.removeState("steamSearch") }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
    Box(Modifier.fillMaxSize().then(if (s.design.steam && Steam.carbon) Modifier.carbon() else if (s.design.steam && Steam.mica) Modifier.punkWall() else Modifier)) {
        if (splash) SplashOverlayHost(s) { splash = false }
        // Tam ekran sayfalar arası geçiş: ayrıntı sağdan kayarak gelir, diğerleri yumuşak solma + hafif büyüme
        val full = FullNav(achScreen, steamAcc, about, login, if (app != null && !s.design.steam) openPkg else null, nativePage)
        androidx.compose.animation.AnimatedContent(full, transitionSpec = {
            val fwd = targetState.depth > initialState.depth || (targetState.pkg != null && initialState.pkg != null)
            if (targetState.pkg != null || initialState.pkg != null) {
                (androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(280)) { if (fwd) it / 3 else -it / 3 } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220))) togetherWith
                    (androidx.compose.animation.slideOutHorizontally(androidx.compose.animation.core.tween(280)) { if (fwd) -it / 4 else it / 3 } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180)))
            } else (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)) + androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(220), initialScale = .96f)) togetherWith androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(150))
        }, label = "full") { fn ->
        val fApp = fn.pkg?.let { s.byPkg(it) ?: s.anyPkg(it) }
        if (fn.ach) {
            AchievementsScreen(s) { achScreen = false }
        } else if (fn.steamAcc) {
            SteamAccountScreen(s, { steamAcc = false }) { steamAcc = false; nav(it) }
        } else if (fn.about) {
            AboutScreen(s) { about = false }
        } else if (fn.login) {
            GoogleLoginScreen({ mail, tok -> s.googleLogin(mail, tok); login = false }) { login = false }
        } else if (fn.native != null) {
            NativePageScreen(fn.native, s, { nativePage = null; openPkg = it }) { nativePage = null }
        } else if (fApp != null) {
            if (s.design.steam) SteamDetail(s, fApp, { openPkg = null }, onOpen = { openPkg = it }) { openPkg = null; category = it } else DetailScreen(s, fApp) { openPkg = null }
        } else {
            val onTab: (Tab) -> Unit = { if (it == Tab.SEARCH) PunkSearch.tap++; if (it == Tab.SEARCH && tab != Tab.SEARCH) prevTab = tab; tab = it; openPkg = null; category = null; wishlist = false; settings = false }
            val imeUp = androidx.compose.foundation.layout.WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
            Win11Frame(s.design == Design.WIN11, tab, s.updateCount, s.orderedTabs(), onTab) {
            Scaffold(
                containerColor = if (s.design.steam && (Steam.carbon || Steam.mica)) androidx.compose.ui.graphics.Color.Transparent else MaterialTheme.colorScheme.background,
                topBar = { if (s.design.steam && tab == Tab.MENU && app == null && !wishlist && !settings && category == null) SteamMenuTopBar(s) { nav(it) } else if (s.design.steam && app != null) SteamThinTopBar(s, { openPkg = null }) { nav(it) } else if (s.design.steam && !wishlist && !settings && (if (tab == Tab.SEARCH) prevTab else tab) == Tab.STORE && category == null) SteamTopBar2(s) { nav(it) } },
                // the keyboard pushes the window up (adjustResize): the tab bar stays below it instead of riding on top of the keys
                bottomBar = { Column { DownloadDock(s) { openPkg = null; category = null; wishlist = false; settings = false; tab = Tab.UPDATES }; if (!imeUp && s.design != Design.WIN11) BottomBar(s.design, tab, s.updateCount, s.orderedTabs(), s.floatDock && s.design.steam, onTab) } },
            ) { pad ->
                Box(Modifier.padding(pad).fillMaxSize()) {
                    // Sekmeler arası: yöne göre kayma (sağdaki sekmeye geçince sağdan gelir)
                    androidx.compose.animation.AnimatedContent(inner, transitionSpec = {
                        val dir = targetState.tab.ordinal.compareTo(initialState.tab.ordinal)
                        if (dir != 0 && targetState.overlay == null && initialState.overlay == null)
                            (androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(260)) { dir * it / 5 } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200))) togetherWith
                                (androidx.compose.animation.slideOutHorizontally(androidx.compose.animation.core.tween(260)) { -dir * it / 5 } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140)))
                        else (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200)) + androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(240)) { it / 14 }) togetherWith androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120))
                    }, label = "tab") { n ->
                    val body: @Composable () -> Unit = {
                    Box(Modifier.fillMaxSize()) {
                    when {
                        n.pkg != null && s.design.steam -> s.byPkg(n.pkg).let { it ?: s.anyPkg(n.pkg) }?.let { SteamDetail(s, it, { openPkg = null }, onOpen = { openPkg = it }) { openPkg = null; category = it } }
                        n.overlay != null && n.overlay.startsWith("f:") -> FeatureScreen(s, n.overlay.removePrefix("f:"), { openPkg = it }) { overlay = null }
                        n.wishlist -> WishlistScreen(s, { openPkg = it }) { wishlist = false }
                        n.settings -> if (s.design.steam) SteamSettingsScreen(s, { settings = false }, { login = true }, { about = true }, { nav(it) }) else Column { SettingsBar { settings = false }; SettingsScreen(s, { login = true }, { about = true }, { nav(it) }) }
                        n.category != null -> CategoryScreen(s, n.category, { openPkg = it }) { category = null }
                        n.tab == Tab.STORE -> if (s.design.steam) SteamStore(s, { openPkg = it }, { category = it }, { nav(it) })
                                            else MaterialHome(s, { openPkg = it }, { category = it }) { nav("search") }
                        n.materialSearch -> SearchScreen(s) { openPkg = it }
                        n.tab == Tab.LIBRARY -> if (s.design.steam) SteamLibrary(s, { openPkg = it }, { nav(it) }) else LibraryScreen(s) { openPkg = it }
                        n.tab == Tab.UPDATES -> if (s.design.steam) SteamUpdates(s, { openPkg = it }, { nav(it) }) else MaterialUpdates(s) { openPkg = it }
                        n.tab == Tab.DISCOVER -> DiscoverScreen(s) { openPkg = it }
                        n.tab == Tab.MENU -> if (s.design.steam) SteamMenu(s) { nav(it) } else MaterialMenu(s) { nav(it) }
                        n.tab == Tab.PROFILE -> ProfileScreen(s, { openPkg = it }, { wishlist = true }, { settings = true }, { achScreen = true }, { steamAcc = true }, { nav(it) })
                    }
                    }
                    }
                    // Ayrıntı sayfası kendi durumunu tutmaz; yalnız liste ekranları anahtarla saklanır (Bundle için String anahtar)
                    if (n.pkg == null) saver.SaveableStateProvider(n.toString(), body) else body()
                    }
                }
            }
            }
        }
        }
        if (tab == Tab.SEARCH && s.design.steam && app == null && !achScreen && !steamAcc && !about && !login) saver.SaveableStateProvider("steamSearch") { SteamSearch(s, { openPkg = it }, { tab = prevTab }) }
        val webCtx = androidx.compose.ui.platform.LocalContext.current
        // an APK downloaded from a store's page in the store's browser: into the queue as an app of its own (its real package is read from the file)
        LaunchedEffect(Unit) {
            Browser.onApk = { u, name, size ->
                val label = name.removeSuffix(".apk").removeSuffix(".APK").removeSuffix(".xapk").removeSuffix(".apks").replace('_', ' ')
                s.getOrUpdate(AppItem("web:" + Integer.toHexString(u.hashCode()), label, summary = android.net.Uri.parse(u).host.orEmpty(), apkUrl = u, apkSize = if (size > 0) size else 0, source = "WEB", web = u), webCtx)
                s.tell(t("$label indiriliyor", "Downloading $label"))
                Browser.url = null
            }
        }
        Browser.url?.let { u -> Box(Modifier.fillMaxSize().zIndex(8f)) { WebScreen(u) { Browser.url = null } } }
        s.achToast?.let { a ->
            Row(Modifier.align(androidx.compose.ui.Alignment.TopCenter).statusBarsPadding().padding(12.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(Steam.corner.dp)).background(Steam.row).border(1.dp, Steam.btn, androidx.compose.foundation.shape.RoundedCornerShape(Steam.corner.dp)).clickable { s.dismissToast(); achScreen = true }.padding(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Icon(a.icon, null, tint = Steam.btn, modifier = Modifier.size(32.dp)); Spacer(Modifier.width(10.dp))
                Column { Text(t("Başarım açıldı!", "Achievement unlocked!"), color = Steam.dim, style = MaterialTheme.typography.labelSmall); Text(t(a.tr, a.en), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) }
            }
        }
        s.error?.let { e ->
            LaunchedEffect(e) { kotlinx.coroutines.delay(6000); s.dismissError() }
            Snackbar(Modifier.align(androidx.compose.ui.Alignment.BottomCenter).padding(16.dp).padding(bottom = 72.dp), containerColor = if (s.good == e) Steam.row else androidx.compose.ui.graphics.Color(0xFF3A1E1E), contentColor = androidx.compose.ui.graphics.Color.White,
                action = { TextButton({ s.dismissError() }) { Text(if (java.util.Locale.getDefault().language == "tr") "Tamam" else "OK", color = androidx.compose.ui.graphics.Color(0xFF67C1F5)) } }) { Text(e, color = androidx.compose.ui.graphics.Color.White, maxLines = 6) }
        }
    }
    }
}

@Composable
private fun SettingsBar(onBack: () -> Unit) {
    Row(Modifier.statusBarsPadding().padding(4.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        IconButton(onBack) { Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack, t("Geri", "Back")) }
        Text(t("Ayarlar", "Settings"), style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun SplashOverlayHost(s: Store, onDone: () -> Unit) { Box(Modifier.fillMaxSize().zIndex(10f)) { SplashOverlay(s, onDone) } }

/** The notification permission (Android 13+): asked once at the first start, then only from a switch that needs it. */
object NotifPerm {
    fun granted(c: android.content.Context) = android.os.Build.VERSION.SDK_INT < 33 ||
        androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED

    /** True only the first time the store starts without the permission; marks it as asked. */
    fun firstAsk(c: android.content.Context): Boolean {
        if (android.os.Build.VERSION.SDK_INT < 33 || granted(c)) return false
        val p = c.getSharedPreferences("punk", android.content.Context.MODE_PRIVATE)
        if (p.getBoolean("notifAsked", false)) return false
        p.edit().putBoolean("notifAsked", true).apply()
        return true
    }

    /** A switch that sends notifications was turned on: asks (or opens the settings page) when they are off. */
    fun askFromSwitch() { (AppState.activity as? PunkActivity)?.let { a -> a.runOnUiThread { a.askNotifications(true) } } }

    fun openSettings(c: android.content.Context) {
        val i = android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, c.packageName)
        runCatching { c.startActivity(i) }.onFailure {
            runCatching { c.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", c.packageName, null))) }
        }
    }
}
