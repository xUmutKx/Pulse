package com.umutk.pulse.extras.cts

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.AppLookGuard
import com.umutk.pulse.Cfg
import com.umutk.pulse.Look
import com.umutk.pulse.LookFade
import com.umutk.pulse.LookHost
import com.umutk.pulse.Opt
import com.umutk.pulse.PSwitch
import com.umutk.pulse.SetLookDialog
import com.umutk.pulse.SetRow
import com.umutk.pulse.SetSection
import com.umutk.pulse.T
import com.umutk.pulse.Themes
import com.umutk.pulse.ownPrefs
import com.umutk.pulse.paintWindow
import com.umutk.pulse.tr
import com.umutk.pulse.extras.cts.ui.CIc
import com.umutk.pulse.extras.cts.ui.OverlaySettingsScreen
import com.umutk.pulse.extras.cts.ui.theme.CircleToSearchTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Choices of the Circle to Search app (its own look, never Pulse's Cfg / Opt). Material is the default. */
internal object CtsPrefs {
    var look by mutableStateOf("material")
    var amoled by mutableStateOf(false)
    val looks = listOf("material" to "Material", "oneui" to "Samsung", "coloros" to "ColorOS", "win11" to "Windows 11", "win10" to "Windows 10", "win7" to "Windows 7", "xp" to "Windows XP", "win95" to "Windows 95")
    private fun sp(c: Context) = ownPrefs(c, "cts_prefs") { it.startsWith("cts_") }
    fun load(c: Context) { val p = sp(c); look = p.getString("cts_look", "material") ?: "material"; amoled = p.getBoolean("cts_amoled", false) }
    fun save(c: Context) { sp(c).edit().putString("cts_look", look).putBoolean("cts_amoled", amoled).apply() }
    fun lookId() = if (amoled && look == "material") "amoled" else look
    /** Pushes this app's look into the process-wide look while its window is in front. */
    fun apply() {
        Look.theme = Themes.firstOrNull { it.id == look } ?: Themes.first { it.id == "material" }
        Look.mode = if (amoled) "dark" else "system"
        Look.windowTheme = windowTheme()
        // its own colours: Pulse's accent (an orange swatch picked for Pulse) is not this app's
        Look.accentIdx = -1; Look.resolved = null
    }
    /** AMOLED black dialogs only with the Material look: a Windows look keeps its own windows (an XP dialog stays an XP dialog, readable). */
    fun windowTheme() = if (amoled && look == "material") "amoled" else "win"
}

/** "Circle to Search" (ported from AKS-Labs/CircleToSearch, GPL-3.0): its own launcher entry, the set-up and the settings. */
class CtsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (com.umutk.pulse.StandaloneSetup.gate(this)) return
        Cfg.load(this); Opt.load(this)
        CtsPrefs.load(this); CtsPrefs.apply()
        @Suppress("DEPRECATION") overridePendingTransition(0, 0) // standalone start: no open animation
        paint()
        setContent {
            // something else of Pulse (its own look loaded back on another window's stop) must not leave this app in Pulse's look (it came back as Windows):
            // while this window is in front (resumed), its own look is put back at once; once Pulse is coming back (this window only paused or stopping)
            // it must not write its look again, or Pulse came back in Material after Circle to Search
            LaunchedEffect(Unit) {
                androidx.compose.runtime.snapshotFlow { Look.theme.id to Look.windowTheme }.collect { (id, w) ->
                    val want = Themes.firstOrNull { it.id == CtsPrefs.look }?.id ?: "material"
                    if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED) && (id != want || w != CtsPrefs.windowTheme())) { CtsPrefs.apply(); paint() }
                }
            }
            LookHost(transparent = false, lookId = CtsPrefs.lookId()) { th -> LookFade { Box(Modifier.fillMaxSize().background(if (CtsPrefs.amoled) androidx.compose.ui.graphics.Color.Black else th.bg)) {
                // opened as an app: the camera and the recent photos (like Lens); the gear opens the settings
                var settings by remember { mutableStateOf(intent?.getBooleanExtra("settings", false) == true) }
                // root / Shizuku: the first opening of the app takes the navigation bar's hold for Pulse (as the settings page did), and it is kept Pulse's
                LaunchedEffect(Unit) {
                    withContext(Dispatchers.IO) {
                        val sp = getSharedPreferences("pulse_cts_system", Context.MODE_PRIVATE)
                        if (CtsSystem.privileged() && !sp.getBoolean("auto_done", false) && !CtsSystem.isAssistant(this@CtsActivity)) {
                            sp.edit().putBoolean("auto_done", true).apply()
                            CtsSystem.takeOver(this@CtsActivity)
                        }
                        runCatching { CtsSystem.ensureHold(this@CtsActivity, force = true) }
                    }
                }
                if (settings) CtsHome { settings = false }
                else { BackHandler { finish() }; com.umutk.pulse.extras.cts.ui.CtsLensHome(CtsPrefs.amoled, onSettings = { settings = true }, onClose = { finish() }) }
            } } }
        }
    }

    private fun paint() = paintWindow(CtsPrefs.amoled || (Look.mode != "light" && (resources.configuration.uiMode and 0x30) == 0x20), CtsPrefs.amoled, if (CtsPrefs.look != "material") Look.theme else null)
    private fun enter() = AppLookGuard.enter({ CtsPrefs.apply() }, { paint() })
    override fun onStart() { enter(); super.onStart() }
    override fun onResume() { enter(); super.onResume() }
    // back (finish): Pulse's look is given back on pause, before Pulse comes to the front, not on stop (too late: Pulse drew this app's look)
    override fun onPause() { super.onPause(); if (isFinishing) AppLookGuard.leave(this) }
    override fun onStop() { super.onStop(); AppLookGuard.leave(this) }
    override fun onDestroy() { super.onDestroy(); AppLookGuard.leave(this) }
}

@Composable
private fun CtsHome(close: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf<String?>(null) }
    var dlg by remember { mutableStateOf("") }
    var rev by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    // the states are read again when the window comes back (from the system's settings)
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) { rev++; onPauseOrDispose { } }
    val a11y = remember(rev) { CtsSystem.isA11yOn(ctx) }
    val assistant = remember(rev) { CtsSystem.isAssistant(ctx) }
    val taken = remember(rev) { CtsSystem.takenOver(ctx) }
    var root by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        root = withContext(Dispatchers.IO) { CtsSystem.privileged() }
        // root / Shizuku: the first opening takes the home bar's hold at once, so holding the bar opens Pulse's search (the phone's own values are kept for "Put the phone back")
        val sp = ctx.getSharedPreferences("pulse_cts_system", Context.MODE_PRIVATE)
        if (root && !sp.getBoolean("auto_done", false) && !CtsSystem.isAssistant(ctx)) {
            sp.edit().putBoolean("auto_done", true).apply()
            busy = true
            withContext(Dispatchers.IO) { CtsSystem.takeOver(ctx) }
            busy = false; rev++
        }
    }

    // the original app's own settings pages (triggers, zones, search engines), Material
    if (page != null) {
        BackHandler { page = null }
        CircleToSearchTheme(darkTheme = CtsPrefs.amoled || androidx.compose.foundation.isSystemInDarkTheme()) { Surface(Modifier.fillMaxSize(), color = if (CtsPrefs.amoled) androidx.compose.ui.graphics.Color.Black else MaterialTheme.colorScheme.background) {
            OverlaySettingsScreen(onBack = { page = null }, initialPage = page!!.ifEmpty { null })
        } }
        return
    }
    BackHandler { close() }
    fun ic(k: String): @Composable () -> Unit = { CIc(k, T.text, 22.dp) }
    fun takeOver() {
        if (busy) return
        busy = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) { CtsSystem.takeOver(ctx) }
            busy = false; rev++
            if (!ok) { Toast.makeText(ctx, tr("Pick Pulse as the assistant app", "Asistan uygulaması olarak Pulse'u seç"), Toast.LENGTH_LONG).show(); CtsSystem.openAssistantPicker(ctx) }
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clickable { close() }, contentAlignment = Alignment.Center) { CIc("back", T.text, 22.dp) }
            Text("Circle to Search", fontSize = 22.sp, bold = true)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SetSection(tr("Start", "Başlat"), ic("search"), startOpen = true) {
                SetRow(ic("search"), tr("Search the screen now", "Ekranı şimdi ara"), null, {
                    if (!CtsSystem.open(ctx)) Toast.makeText(ctx, tr("Turn on the screenshot service or the home-bar hold first", "Önce ekran görüntüsü hizmetini ya da ana çubuk tutmayı aç"), Toast.LENGTH_LONG).show()
                })
            }
            SetSection(tr("Hold the home bar", "Ana çubuğu basılı tut"), ic("touch"), startOpen = true) {
                // root / Shizuku: Pulse takes the hold at once (the phone's own Circle to Search is switched off, every value kept); without: the system's picker
                SetRow(ic("touch"), tr("Hold anywhere opens Pulse", "Her yerde basılı tutunca Pulse açılır"),
                    if (assistant) tr("On", "Açık") else if (root) tr("Off · root", "Kapalı · root") else tr("Off", "Kapalı"),
                    { if (assistant && !taken) CtsSystem.openAssistantPicker(ctx) else if (!assistant) takeOver() }) {
                    PSwitch(assistant, { on -> if (on) takeOver() else if (taken) scope.launch { withContext(Dispatchers.IO) { CtsSystem.restore(ctx) }; rev++ } else CtsSystem.openAssistantPicker(ctx) })
                }
                SetRow(ic("lock"), tr("Screenshot service", "Ekran görüntüsü hizmeti"), if (a11y) tr("On", "Açık") else tr("Off", "Kapalı"), { CtsSystem.openA11ySettings(ctx) }) {
                    PSwitch(a11y, { CtsSystem.openA11ySettings(ctx) })
                }
                if (taken) SetRow(ic("restore"), tr("Put the phone back as it was", "Telefonu eski haline getir"), tr("Assistant, gestures and search hold", "Asistan, hareketler ve arama tutuşu"), {
                    scope.launch { withContext(Dispatchers.IO) { CtsSystem.restore(ctx) }; rev++ }
                })
            }
            // Pulse's screenshot toolbar and its place instead of Samsung's: its own section, open, so it is found at once
            SetSection(tr("Screenshots", "Ekran görüntüleri"), { com.umutk.pulse.PIcon("screenshot", T.text, 22.dp) }, startOpen = true) {
                com.umutk.pulse.extras.screenrec.ShotSettings(appIcon = false)
            }
            SetSection(tr("Triggers and search", "Tetikleyiciler ve arama"), ic("settings")) {
                SetRow(ic("touch"), tr("Triggers", "Tetikleyiciler"), tr("Keys, edges, status bar, bubble", "Tuşlar, kenarlar, durum çubuğu, balon"), { page = "triggers" })
                SetRow(ic("search"), tr("Search engines", "Arama motorları"), null, { page = "search" })
                SetRow(ic("settings"), tr("All settings", "Tüm ayarlar"), null, { page = "" })
            }
            SetSection(tr("Landscape", "Yatay"), ic("rotate")) {
                LaunchedEffect(Unit) { com.umutk.pulse.extras.cts.ui.CtsOpt.load(ctx) }
                val o = com.umutk.pulse.extras.cts.ui.CtsOpt
                SetRow(ic("light"), tr("Dim the game", "Oyunu karart"), null, { o.landDim = !o.landDim; o.save(ctx) }) {
                    PSwitch(o.landDim, { o.landDim = it; o.save(ctx) })
                }
                SetRow(ic("keyboard"), tr("Floating keyboard", "Yüzen klavye"), null, { o.landFloatKb = !o.landFloatKb; o.save(ctx) }) {
                    PSwitch(o.landFloatKb, { o.landFloatKb = it; o.save(ctx) })
                }
            }
            SetSection(tr("AI answer", "Yapay zekâ cevabı"), ic("chat")) {
                LaunchedEffect(Unit) { com.umutk.pulse.extras.cts.ui.CtsOpt.load(ctx) }
                val o = com.umutk.pulse.extras.cts.ui.CtsOpt
                // which AI answers in the search (Google AI Mode by default, Pulse AI on this phone, ChatGPT, DeepSeek) and what it is asked
                SetRow(ic("chat"), tr("AI", "Yapay zekâ"), com.umutk.pulse.extras.cts.ui.CtsWebAi.title(o.aiSource), { dlg = "aisrc" })
                SetRow(ic("chat"), tr("Instruction", "Talimat"), if (o.aiPrompt.isBlank()) tr("Default", "Varsayılan") else o.aiPrompt.take(28) + "…", { dlg = "aiprompt" })
                SetRow(ic("account"), if (o.googleSignedIn) tr("Signed in to Google", "Google'a giriş yapıldı") else tr("Sign in to Google", "Google'a giriş yap"),
                    if (o.googleSignedIn) tr("Sign out", "Çıkış yap") else null, {
                        if (o.googleSignedIn) { CtsCookies.signOut(); o.googleSignedIn = false; o.save(ctx) } else dlg = "glogin"
                    })
                // ChatGPT and DeepSeek answer only when switched on here (off by default); Google's AI answer is the one used otherwise
                com.umutk.pulse.extras.cts.ui.CtsAiExport.targets.forEach { t ->
                    val on = o.aiOn(t.id)
                    fun flip(v: Boolean) {
                        if (t.id == "chatgpt") o.chatgptOn = v else o.deepseekOn = v
                        if (!v && o.aiSource == t.id) o.aiSource = "google"
                        o.save(ctx)
                    }
                    SetRow(ic("chat"), t.name, null, { flip(!on) }) { PSwitch(on, { flip(it) }) }
                    if (on) SetRow(ic("account"), tr("Sign in to ", "Giriş yap: ") + t.name, null, { com.umutk.pulse.extras.cts.ui.ctsOpenInBrowser(ctx, com.umutk.pulse.extras.cts.ui.CtsAiExport.loginUrl(t)) })
                }
                SetRow(ic("account"), tr("YTXTube account", "YTXTube hesabı"), null, { o.ytxLogin = !o.ytxLogin; o.save(ctx) }) {
                    PSwitch(o.ytxLogin, { o.ytxLogin = it; o.save(ctx) })
                }
                SetRow(ic("search"), tr("Search with", "Şununla ara"), null, { o.searchWith = !o.searchWith; o.save(ctx) }) {
                    PSwitch(o.searchWith, { o.searchWith = it; o.save(ctx) })
                }
                SetRow(ic("globe"), tr("Open results in the search", "Sonuçları aramanın içinde aç"), null, { o.openInSheet = !o.openInSheet; o.save(ctx) }) {
                    PSwitch(o.openInSheet, { o.openInSheet = it; o.save(ctx) })
                }
                SetRow(ic("phone"), tr("Phone and app in the question", "Soruda telefon ve uygulama"), null, { o.aiDeviceInfo = !o.aiDeviceInfo; o.save(ctx) }) {
                    PSwitch(o.aiDeviceInfo, { o.aiDeviceInfo = it; o.save(ctx) })
                }
            }
            SetSection(tr("Look", "Görünüm"), ic("palette")) {
                SetRow(ic("palette"), tr("Look", "Görünüm"), CtsPrefs.looks.first { it.first == CtsPrefs.look }.second, { dlg = "look" })
                SetRow(ic("light"), "AMOLED", null, { CtsPrefs.amoled = !CtsPrefs.amoled; CtsPrefs.save(ctx); CtsPrefs.apply() }) {
                    PSwitch(CtsPrefs.amoled, { CtsPrefs.amoled = it; CtsPrefs.save(ctx); CtsPrefs.apply() })
                }
            }
            SetSection(tr("Translate", "Çeviri"), ic("globe")) {
                var lang by remember { mutableStateOf(CtsTranslate.target(ctx)) }
                if (dlg == "") lang = CtsTranslate.target(ctx)
                SetRow(ic("globe"), tr("Translate to", "Çevrilecek dil"), CtsTranslate.LANGS.firstOrNull { it.first == lang }?.second ?: lang, { dlg = "lang" })
                val o = com.umutk.pulse.extras.cts.ui.CtsOpt
                LaunchedEffect(Unit) { o.load(ctx) }
                SetRow(ic("globe"), tr("Every language at once", "Tüm diller aynı anda"), null, { o.translateAll = !o.translateAll; o.save(ctx) }) {
                    PSwitch(o.translateAll, { o.translateAll = it; o.save(ctx) })
                }
                // other languages than English and Turkish are translated as soon as the screen opens (the text stays selectable)
                val L = com.umutk.pulse.extras.cts.ui.CtsLocalTr
                var autoOn by remember { mutableStateOf(L.auto(ctx)) }
                SetRow(ic("translate"), tr("Translate other languages at once", "Diğer dilleri hemen çevir"), null, { autoOn = !autoOn; L.setAuto(ctx, autoOn) }) {
                    PSwitch(autoOn, { autoOn = it; L.setAuto(ctx, it) })
                }
                var eng by remember { mutableStateOf(L.engine(ctx)) }
                SetRow(ic("globe"), tr("Translate with", "Çeviri"), if (eng == "local") tr("On the phone (language packs)", "Telefonda (dil paketleri)") else tr("Online", "Çevrimiçi"),
                    { eng = if (eng == "local") "online" else "local"; L.setEngine(ctx, eng) })
                if (eng == "local") {
                    if (!L.available) SetRow(ic("info"), tr("Language packs are not in this build: online is used", "Bu sürümde dil paketi yok: çevrimiçi kullanılır"), null, null)
                    else {
                        var have by remember { mutableStateOf<Set<String>?>(null) }
                        var busy by remember { mutableStateOf("") }
                        val scope = androidx.compose.runtime.rememberCoroutineScope()
                        LaunchedEffect(Unit) { have = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { L.downloaded() } }
                        L.LANGS.forEach { code ->
                            val name = java.util.Locale(code).let { it.getDisplayLanguage(it).replaceFirstChar { c -> c.uppercase() } }
                            val on = have?.contains(code) == true
                            SetRow(ic(if (on) "check" else "save"), name, when { busy == code -> tr("Downloading…", "İndiriliyor…"); on -> tr("On the phone", "Telefonda"); else -> "≈30 MB" }, {
                                if (busy.isNotEmpty()) return@SetRow
                                busy = code
                                scope.launch {
                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { if (on) L.delete(code) else L.download(code) }
                                    have = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { L.downloaded() }
                                    busy = ""
                                }
                            })
                        }
                    }
                }
            }
            SetSection(tr("About", "Hakkında"), ic("info")) {
                SetRow(ic("info"), "AKS-Labs/CircleToSearch", "GPL-3.0", null)
            }
        }
    }
    if (dlg == "lang") SetLookDialog(tr("Translate to", "Çevrilecek dil"), CtsTranslate.LANGS.map { it.first }, CtsTranslate.target(ctx), { id -> CtsTranslate.LANGS.first { it.first == id }.second },
        { id -> CtsTranslate.setTarget(ctx, id) }) { dlg = "" }
    if (dlg == "glogin") GoogleLoginDialog { ok ->
        val o = com.umutk.pulse.extras.cts.ui.CtsOpt
        if (ok) { o.googleSignedIn = true; o.save(ctx) }
        dlg = ""
    }
    if (dlg == "aisrc") {
        val o = com.umutk.pulse.extras.cts.ui.CtsOpt
        val ids = listOf("google", "pulse") + com.umutk.pulse.extras.cts.ui.CtsAiExport.targets.map { it.id }
        SetLookDialog(tr("AI", "Yapay zekâ"), ids, o.aiSource, { com.umutk.pulse.extras.cts.ui.CtsWebAi.title(it) }, { id ->
            // ChatGPT or DeepSeek picked here is switched on with it
            if (id == "chatgpt") o.chatgptOn = true; if (id == "deepseek") o.deepseekOn = true
            o.aiSource = id; if (id == "google") o.googleBlockedUntil = 0L; o.save(ctx)
        }) { dlg = "" }
    }
    if (dlg == "aiprompt") CtsPromptDialog { dlg = "" }
    if (dlg == "look") CtsLookDialog(CtsPrefs.look, { id -> CtsPrefs.look = id; CtsPrefs.save(ctx); CtsPrefs.apply() }) { dlg = "" }
}

@Composable
private fun Text(s: String, fontSize: androidx.compose.ui.unit.TextUnit, bold: Boolean = false) =
    androidx.compose.material3.Text(s, color = T.text, fontSize = fontSize, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.padding(start = 6.dp))

/**
 * The look chooser of Circle to Search. Every row is drawn in a colour read against the dialog's own body: the classic Windows message boxes
 * (95 grey, XP beige, 7 white) always get black text, whatever dark mode or AMOLED made the page's text; the other dialogs use their window's text colour.
 */
@Composable
private fun CtsLookDialog(cur: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val w = com.umutk.pulse.LocalWindowLook.current
    val lightBody = w.id in setOf("win95", "xp", "win7")
    val ink = if (lightBody) androidx.compose.ui.graphics.Color.Black else w.text
    val titleInk = if (w.id == "win7") androidx.compose.ui.graphics.Color.Black else null
    com.umutk.pulse.WinAlert(onDismissRequest = onDismiss,
        title = { androidx.compose.material3.Text(tr("Look", "Görünüm"), color = titleInk ?: androidx.compose.ui.graphics.Color.Unspecified) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                CtsPrefs.looks.forEach { (id, name) ->
                    Row(Modifier.fillMaxWidth().clickable { onPick(id); onDismiss() }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        com.umutk.pulse.PRadio(id == cur) { onPick(id); onDismiss() }
                        com.umutk.pulse.Themes.firstOrNull { it.id == id }?.let { com.umutk.pulse.LookThumb(it) }
                        androidx.compose.material3.Text(name, color = ink, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 10.dp))
                    }
                }
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onDismiss) { CIc("check", if (lightBody) androidx.compose.ui.graphics.Color.Black else com.umutk.pulse.Look.accent, 20.dp) } })
}

/** The instruction sent with a picture: the person's own, or empty for the built-in English one (shown faint in the box). */
@Composable
private fun CtsPromptDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val o = com.umutk.pulse.extras.cts.ui.CtsOpt
    val w = com.umutk.pulse.LocalWindowLook.current
    val lightBody = w.id in setOf("win95", "xp", "win7")
    val ink = if (lightBody) androidx.compose.ui.graphics.Color.Black else w.text
    var text by remember { mutableStateOf(o.aiPrompt) }
    com.umutk.pulse.WinAlert(onDismissRequest = onDismiss,
        title = { androidx.compose.material3.Text(tr("Instruction", "Talimat"), color = if (w.id == "win7") androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.Unspecified) },
        text = {
            Box(Modifier.fillMaxWidth().height(200.dp).border(1.dp, ink.copy(alpha = .35f), androidx.compose.foundation.shape.RoundedCornerShape(8.dp)).padding(10.dp)) {
                if (text.isEmpty()) androidx.compose.material3.Text(com.umutk.pulse.extras.cts.ui.CtsImageAsk.DEFAULT_PROMPT, color = ink.copy(alpha = .45f), fontSize = 13.sp)
                androidx.compose.foundation.text.BasicTextField(text, { text = it }, textStyle = androidx.compose.ui.text.TextStyle(color = ink, fontSize = 13.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(ink), modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()))
            }
        },
        confirmButton = { androidx.compose.material3.TextButton({ o.aiPrompt = text.trim(); o.save(ctx); onDismiss() }) { CIc("check", if (lightBody) androidx.compose.ui.graphics.Color.Black else Look.accent, 20.dp) } },
        dismissButton = { androidx.compose.material3.TextButton({ text = "" }) { CIc("restore", if (lightBody) androidx.compose.ui.graphics.Color.Black else Look.accent, 20.dp) } })
}

/**
 * Google's own sign-in page in a full-screen window. When it lands back on google.com with a session cookie the user is signed in;
 * the search pages then keep that session (see [CtsCookies.prepare]).
 */
@Composable
private fun GoogleLoginDialog(onDone: (Boolean) -> Unit) {
    androidx.compose.ui.window.Dialog({ onDone(false) }, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(if (CtsPrefs.amoled) androidx.compose.ui.graphics.Color.Black else T.bg).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clickable { onDone(false) }, contentAlignment = Alignment.Center) { CIc("close", T.text, 22.dp) }
                CIc("account", T.text, 22.dp, Modifier.padding(start = 4.dp))
                Text(tr("Sign in to Google", "Google'a giriş yap"), 16.sp, true)
            }
            androidx.compose.ui.viewinterop.AndroidView({ c ->
                android.webkit.WebView(c).apply {
                    settings.javaScriptEnabled = true; settings.domStorageEnabled = true
                    // Google refuses sign-in inside a page that says it is a WebView; the plain mobile Chrome agent is used
                    settings.userAgentString = settings.userAgentString.replace("; wv", "").replace(Regex("Version/[0-9.]+ "), "")
                    CtsCookies.attach(this)
                    webViewClient = object : android.webkit.WebViewClient() {
                        override fun onRenderProcessGone(v: android.webkit.WebView?, d: android.webkit.RenderProcessGoneDetail?): Boolean = true
                        override fun onPageFinished(v: android.webkit.WebView, url: String?) {
                            val u = url.orEmpty()
                            val ck = android.webkit.CookieManager.getInstance().getCookie("https://www.google.com/").orEmpty()
                            if (!u.contains("accounts.google.") && u.contains("google.") && (ck.contains("SAPISID=") || ck.contains("__Secure-1PSID=") || ck.contains("SID="))) {
                                CtsCookies.flush(); onDone(true)
                            }
                        }
                    }
                    loadUrl("https://accounts.google.com/ServiceLogin?continue=https://www.google.com")
                }
            }, Modifier.fillMaxSize(), onRelease = { it.stopLoading(); it.destroy() })
        }
    }
}
