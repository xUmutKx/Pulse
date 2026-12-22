package com.umutk.pulse.extras.aone

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.BuildConfig

/** One module of A: its page, its name, what is in it, and its icon. */
data class Mod(val id: String, val title: String, val sub: String, val icon: String)

val MODULES = listOf(
    Mod("import", "İçe aktar", "Samsung ayarlarını oku · yedekle", "CloudDownload"),
    Mod("display", "Display", "Hz · DPI · perde · zaman aşımı", "Smartphone"),
    Mod("rules", "Uygulama kuralları", "Uygulama başına Hz · ses · parlaklık", "Rule"),
    Mod("appvol", "App volume", "Uygulama başına ayrı ses (Samsung)", "SpeakerGroup"),
    Mod("sound", "Sound", "Ekolayzır · adım · tuşla müzik", "GraphicEq"),
    Mod("camera", "Camera", "Deklanşör · HAL3 · lensler", "PhotoCamera"),
    Mod("quick", "QuickStar", "Durum çubuğu · saat · paneller", "Tune"),
    Mod("regi", "RegiStar", "Back‑Tap · güç menüsü · tuşlar", "TouchApp"),
    Mod("theme", "Theme", "overlay · yazı · ikon", "Palette"),
    Mod("matyou", "Material You", "Renk paleti · stiller · hazır temalar", "Colorize"),
    Mod("hex", "Hex Themer", "Panel · ses · güç · kilit renkleri", "ColorLens"),
    Mod("apps", "Home Up", "Dondur · hareketler · görev", "Apps"),
    Mod("battery", "Battery", "Koruma · hızlı şarj", "BatteryChargingFull"),
    Mod("guard", "Guardians", "Thermal + Memory Guardian", "Thermostat"),
    Mod("multi", "MultiStar · NavStar", "Çoklu pencere · gezinme çubuğu", "VerticalSplit"),
    Mod("notif", "Bildirim grupları", "Uygulama başına ayrı / gruplu", "Notifications"),
    Mod("volpanel", "Ses paneli", "Kendi panelin: yer · renk · boyut", "VolumeUp"),
    Mod("icons", "İkon · panel dizilimi", "Hızlı panel · durum çubuğu sırası", "DragIndicator"),
    Mod("lock", "Kilit ekranı", "AOD · kilit · operatör adı", "Lock"),
    Mod("power", "Güç menüsü", "Düğme ekle · çıkar · sırala", "PowerSettingsNew"),
    Mod("lsposed", "LSPosed", "One UI hook'ları (OneUIX tarzı)", "Extension"),
    Mod("backup", "Yedek · geri dön", "Sistem ayarları anlık görüntüsü", "Restore"),
    Mod("routines", "Routines+", "Saat · uygulama · şarj → makro", "AutoMode"),
    Mod("shell", "Shell", "Root konsol", "Terminal"),
    Mod("check", "Kendini test et", "Her modül çalışıyor mu", "FactCheck"),
)

/** A: the owner's replacement for the Good Lock modules, as a tool of Pulse. */
@Composable
fun AOneHub(back: () -> Unit) {
    val ctx = LocalContext.current
    var onboarded by remember { mutableStateOf(Rules.flag(ctx, "onboarded")) }
    LaunchedEffect(Unit) { AOneCoreService.sync(ctx) }
    remember { L.load(ctx); Cs.dark = Rules.flag(ctx, "dark", true); true }
    ABars()
    ATheme {
        Box(Modifier.fillMaxSize().background(Cs.background)) {
            DotGrid(Modifier.fillMaxSize())
            if (onboarded) Frame(back) else Onboarding(back) { onboarded = true; Rules.setFlag(ctx, "onboarded", true) }
            GuardDialog()
        }
    }
}

/** The window around A (the status bar and the gesture bar) in A's own black or white while A is open. */
@Composable
private fun ABars() {
    val view = LocalView.current
    val act = view.context.let { c -> generateSequence(c) { (it as? android.content.ContextWrapper)?.baseContext }.filterIsInstance<android.app.Activity>().firstOrNull() } ?: return
    val dark = Cs.dark
    SideEffect {
        val w = act.window
        w.statusBarColor = Cs.background.toArgb(); w.navigationBarColor = Cs.background.toArgb()
        androidx.core.view.WindowCompat.getInsetsController(w, view).run { isAppearanceLightStatusBars = !dark; isAppearanceLightNavigationBars = !dark }
    }
}

// ───────────────────────── first start ─────────────────────────

@Composable
private fun Onboarding(back: () -> Unit, finish: () -> Unit) {
    val su = rememberSu()
    var step by rememberSaveable { mutableIntStateOf(0) }
    var root by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(step, root) { if (step == 1 && root == null) root = Root.check() }
    BackHandler(step > 0) { step-- }

    @Composable
    fun Step(icon: String, title: String, text: String, extra: @Composable () -> Unit = {}) {
        IconBadge(icon, 72, OnHot, Hot)
        Spacer(Modifier.height(20.dp))
        Text(tl(title), style = Ty.headlineSmall, color = Cs.onSurface)
        Spacer(Modifier.height(8.dp))
        Text(tl(text), style = Ty.bodyLarge, color = Cs.onSurfaceVariant)
        extra()
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AIconButton(back) { PIcon("back", Cs.onSurface, 24.dp) }
            Spacer(Modifier.width(8.dp))
            repeat(4) { i -> Box(Modifier.padding(end = 6.dp).height(6.dp).width(if (i == step) 26.dp else 8.dp).clip(boxShape(3.dp)).background(if (i <= step) Hot else Cs.outline)) }
        }
        AnimatedContent(step, Modifier.weight(1f), transitionSpec = {
            val d = if (targetState > initialState) 1 else -1
            (slideInHorizontally { d * it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -d * it / 3 } + fadeOut())
        }, label = "aone-first") { s ->
            Column(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalArrangement = Arrangement.Center) {
                when (s) {
                    0 -> Step("AutoAwesome", "Hoş geldin.", "Good Lock modüllerinin yaptıkları tek yerde: ekran, ses, kamera, hızlı panel, tema, ana ekran, gezinme ve daha fazlası.")
                    1 -> Step("Security", "Root erişimi", when {
                        !BuildConfig.ROOT_ALLOWED -> "Bu Pulse sürümünde root kapalı. Root istemeyen bölümler çalışır."
                        root == true -> "✓ Root verildi. Magisk / KernelSU / APatch hepsi çalışır."
                        root == false -> "Root bulunamadı. Root yöneticinde Pulse'a izin ver ve tekrar dene."
                        else -> "Kontrol ediliyor…"
                    }) { if (root == false && BuildConfig.ROOT_ALLOWED) { Spacer(Modifier.height(14.dp)); NOutlined("Tekrar dene") { root = null } } }
                    2 -> Step("Accessibility", "Arka plan servisi", "Uygulama başına kurallar, ekran perdesi ve ses tuşuyla müzik kontrolü için erişilebilirlik servisi root ile açılır.") {
                        Spacer(Modifier.height(14.dp)); NButton("Servisi aç") { su(ENABLE_A11Y) }
                    }
                    else -> Step("CloudDownload", "Samsung'dan taşı", "Good Lock modülleri hâlâ yüklüyse “İçe aktar” bölümünden tüm açık/kapalı ayarlarını okuyup yedekleyebilirsin.")
                }
            }
        }
        Row(Modifier.fillMaxWidth().navigationBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
            if (step > 0) NOutlined("GERİ") { step-- }
            Spacer(Modifier.weight(1f))
            NButton(if (step == 3) "Başla" else "İleri") { if (step == 3) finish() else step++ }
        }
    }
}

// ───────────────────────── pages ─────────────────────────

@Composable
private fun Frame(back: () -> Unit) {
    val ctx = LocalContext.current
    var screen by rememberSaveable { mutableStateOf("home") }
    val holder = rememberSaveableStateHolder()
    var root by remember { mutableStateOf(Root.available) }
    LaunchedEffect(Unit) { if (root != true) root = Root.check(); if (root == true) UixSync.run(ctx) }
    BackHandler(screen != "home") { screen = "home" }

    Box(Modifier.fillMaxSize()) {
        AnimatedContent(screen, transitionSpec = {
            if (targetState != "home") (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(220))) togetherWith fadeOut(tween(160))
            else fadeIn(tween(220)) togetherWith (slideOutHorizontally(tween(220)) { it / 4 } + fadeOut(tween(160)))
        }, label = "aone-nav") { s ->
            holder.SaveableStateProvider(s) {
                Column(Modifier.fillMaxSize()) {
                    if (s == "home") Home(root, back, { root = null }) { screen = it }
                    else {
                        Header(MODULES.first { it.id == s }) { screen = "home" }
                        if (root == false && s !in NO_ROOT_PAGES) RootNote(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp)) { root = null }
                        Box(Modifier.weight(1f).fillMaxWidth()) { ModulePage(s) }
                    }
                }
            }
        }
        StatusBanners(Modifier.align(Alignment.BottomCenter))
    }
    LaunchedEffect(root) { if (root == null) root = Root.check() }
}

/** The pages that explain the missing root themselves. */
private val NO_ROOT_PAGES = setOf("check")

@Composable
private fun ModulePage(s: String) {
    when (s) {
        "display" -> Page(s) { DisplayScreen() }
        "rules" -> RulesScreen()
        "sound" -> Page(s) { SoundScreen() }
        "appvol" -> AppVolumeScreen()
        "camera" -> Page(s) { CameraScreen() }
        "quick" -> Page(s) { QuickScreen() }
        "regi" -> Page(s) { RegiScreen() }
        "theme" -> ThemeScreen()
        "matyou" -> MaterialYouScreen()
        "apps" -> AppsScreen()
        "battery" -> Page(s) { BatteryScreen() }
        "shell" -> ShellScreen()
        "hex" -> Page(s) { HexScreen() }
        "check" -> Page(s) { CheckScreen() }
        "guard" -> Page(s) { ThermalSection(); MemorySection() }
        "multi" -> Page(s) { MultiNavSection() }
        "lsposed" -> Page(s) { LsposedScreen() }
        "backup" -> Page(s) { BackupScreen() }
        "routines" -> Page(s) { RoutinesScreen() }
        "import" -> ImportScreen()
        "notif" -> NotifGroupScreen()
        "volpanel" -> Page(s) { VolumePanelScreen() }
        "icons" -> Page(s) { IconLayoutScreen() }
        "lock" -> Page(s) { LockScreen() }
        "power" -> Page(s) { PowerMenuScreen() }
    }
}

@Composable
private fun Page(key: String, content: @Composable ColumnScope.() -> Unit) {
    DisposableEffect(key) { onDispose { Kept.pos.remove(key) } } // a page opened again starts at its top
    Column(Modifier.fillMaxSize().verticalScroll(rememberKeptScroll(key)).padding(horizontal = 16.dp)) {
        content()
        Spacer(Modifier.navigationBarsPadding().height(48.dp))
    }
}

@Composable
private fun Header(m: Mod, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(CircleShape).border(1.dp, Cs.outline, CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) { PIcon("back", Cs.onSurface, 20.dp) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(upper(tl(m.title)), style = Ty.headlineSmall, fontSize = 20.sp, color = Cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(tl(m.sub), style = Ty.bodySmall, color = Cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconBadge(m.icon, 40, OnHot, Hot)
    }
}

/** Says that root is missing, and why; [retry] asks the root manager again. */
@Composable
private fun RootNote(modifier: Modifier = Modifier, retry: () -> Unit) {
    Row(modifier.fillMaxWidth().clip(boxShape()).background(Cs.surfaceContainerHigh).border(1.dp, BadText, boxShape()).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        AIcon("Warning", null, tint = BadText, size = 22.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(tl("Root yok"), style = Ty.bodyLarge, color = Cs.onSurface)
            Text(tl(if (BuildConfig.ROOT_ALLOWED) "Root izni alınamadı. Root istemeyen bölümler çalışır, diğerleri uygulanmaz." else "Bu Pulse sürümünde root kapalı. Root istemeyen bölümler çalışır."), style = Ty.bodySmall, color = Cs.onSurfaceVariant)
        }
        if (BuildConfig.ROOT_ALLOWED) AIconButton(retry) { AIcon("Refresh", tl("Tekrar dene"), tint = Cs.onSurface, size = 20.dp) }
    }
}

// ───────────────────────── home ─────────────────────────

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun Home(root: Boolean?, back: () -> Unit, retry: () -> Unit, open: (String) -> Unit) {
    val ctx = LocalContext.current
    val su = rememberSu()
    var curtain by rememberSaveable { mutableStateOf(false) }
    var keep by remember { mutableStateOf(Rules.flag(ctx, "keep_on_global")) }
    var q by rememberSaveable { mutableStateOf("") }
    val service = remember(root) { ctx.a11yOn() }
    val results = remember(q, L.en) {
        if (q.isBlank()) emptyList() else SEARCH_INDEX.entries.filter { (t, _) ->
            val info = INFO[t]
            listOf(t, tl(t), info?.tr ?: "", info?.en ?: "").any { it.contains(q.trim(), ignoreCase = true) }
        }.take(60)
    }

    LazyVerticalGrid(
        state = rememberKeptGrid("home"),
        columns = GridCells.Adaptive(150.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.combinedClickable(onLongClick = { open("shell") }, onClick = {}), verticalAlignment = Alignment.Top) {
                        Text("A", style = Ty.displaySmall, fontSize = 56.sp, color = Cs.onSurface)
                        Box(Modifier.padding(top = 14.dp).size(10.dp).clip(CircleShape).background(NRed))
                    }
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.size(44.dp).clip(CircleShape).border(1.dp, Cs.outline, CircleShape).clickable { L.set(ctx, !L.en) }, contentAlignment = Alignment.Center) {
                        Text(if (L.en) "EN" else "TR", fontFamily = Mono, fontSize = 13.sp, color = Cs.onSurface)
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.size(44.dp).clip(CircleShape).border(1.dp, Cs.outline, CircleShape).clickable { Cs.dark = !Cs.dark; Rules.setFlag(ctx, "dark", Cs.dark) }, contentAlignment = Alignment.Center) {
                        AIcon(if (Cs.dark) "LightMode" else "DarkMode", null, tint = Cs.onSurface, size = 20.dp)
                    }
                }
                Column(Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Cs.primary).padding(20.dp)) {
                    Text(Build.MODEL, fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Cs.onPrimary)
                    Text("Android ${Build.VERSION.RELEASE} · SDK ${Build.VERSION.SDK_INT} · ${Build.MANUFACTURER}", style = Ty.bodySmall, color = Cs.onPrimary.copy(alpha = .7f))
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StateDot(root == true, tl(when (root) { true -> "ROOT AKTİF"; false -> "ROOT YOK"; null -> "KONTROL…" }))
                        Spacer(Modifier.width(14.dp))
                        StateDot(service, tl("SERVİS"))
                        Spacer(Modifier.width(14.dp))
                        StateDot(HookState.active(), "LSPOSED")
                    }
                }
                if (root == false) RootNote(Modifier.padding(top = 8.dp), retry)
                AField(q, { q = it }, Modifier.fillMaxWidth().padding(top = 10.dp), hint = tl("Ayarlarda ara…"), search = true,
                    trailing = if (q.isNotEmpty()) ({ AIconButton({ q = "" }) { AIcon("Close", null, tint = Cs.onSurface, size = 18.dp) } }) else null)
                if (q.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    if (results.isEmpty()) Hint("Sonuç yok")
                    results.forEach { (t, mod) ->
                        val m = MODULES.firstOrNull { it.id == mod }
                        SettingRow(t, (m?.let { tl(it.title) + " · " } ?: "") + (INFO[t]?.text ?: ""), m?.icon ?: "Settings",
                            onClick = { if (m != null) { Focus.title = t; q = ""; open(mod) } })
                    }
                } else {
                    Label("Hızlı")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickTile("Contrast", tl("Perde"), curtain, Modifier.weight(1f)) {
                            if (AOneService.instance != null) { curtain = !curtain; AOneService.setCurtain(curtain) } else su(ENABLE_A11Y)
                        }
                        QuickTile("WbSunny", tl("Açık tut"), keep, Modifier.weight(1f)) {
                            keep = !keep; Rules.setFlag(ctx, "keep_on_global", keep); AOneService.instance?.keepOn(keep) ?: su(ENABLE_A11Y)
                        }
                        QuickTile("RestartAlt", "One UI", false, Modifier.weight(1f)) { su(REFRESH_ONEUI) }
                        QuickTile("Healing", tl("Kurtar"), false, Modifier.weight(1f)) { curtain = false; AOneService.setCurtain(false); su(PANIC_CMD) }
                        QuickTile("Screenshot", tl("Görüntü"), false, Modifier.weight(1f)) { su("sleep 1; input keyevent 120") }
                    }
                    Label("Modüller")
                }
            }
        }
        if (q.isBlank()) itemsIndexed(MODULES.filter { it.id != "shell" }, key = { _, m -> m.id }) { i, m -> ModuleCard(i, m) { open(m.id) } }
    }
}

@Composable
private fun StateDot(on: Boolean, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (on) Color(0xFF00C853) else NRed))
        Spacer(Modifier.width(6.dp))
        Text(text, style = Ty.labelSmall, fontSize = 10.sp, letterSpacing = 1.sp, color = Cs.onPrimary, maxLines = 1)
    }
}

@Composable
private fun ModuleCard(i: Int, m: Mod, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val down by src.collectIsPressedAsState()
    val zoom by animateFloatAsState(if (down) 0.95f else 1f, spring(dampingRatio = 0.55f), label = "card")
    Column(
        Modifier.scale(zoom).fillMaxWidth().height(150.dp).clip(RoundedCornerShape(26.dp)).background(Cs.surfaceContainer).border(1.dp, Cs.outline, RoundedCornerShape(26.dp))
            .clickable(src, LocalIndication.current, onClick = onClick).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(m.icon, 40, if (i == 0) OnHot else Cs.onSurface, if (i == 0) Hot else Cs.surfaceContainerHighest)
            Spacer(Modifier.weight(1f))
            Text("%02d".format(java.util.Locale.US, i + 1), fontFamily = Mono, color = Cs.onSurfaceVariant, fontSize = 12.sp)
        }
        Spacer(Modifier.weight(1f))
        Text(tl(m.title), style = Ty.titleMedium, color = Cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(tl(m.sub), style = Ty.bodySmall, color = Cs.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun QuickTile(icon: String, label: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val bg by animateColorAsState(if (on) Hot else Cs.surfaceContainer, label = "qt")
    val src = remember { MutableInteractionSource() }
    val down by src.collectIsPressedAsState()
    val press by animateFloatAsState(if (down) 0.92f else 1f, spring(dampingRatio = 0.5f), label = "press")
    Column(
        modifier.scale(press).clip(boxShape(20.dp)).background(bg).border(1.dp, if (on) Hot else Cs.outline, boxShape(20.dp)).clickable(src, LocalIndication.current, onClick = onClick).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AIcon(icon, label, tint = if (on) OnHot else Cs.onSurface, size = 22.dp)
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 11.sp, color = if (on) OnHot else Cs.onSurface, maxLines = 1, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
    }
}
