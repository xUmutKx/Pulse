package com.umutk.pulse.extras.panels

import android.app.AppOpsManager
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.ContactsContract
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.ColorDot
import com.umutk.pulse.ExtraLookRow
import com.umutk.pulse.Look
import com.umutk.pulse.PCheck
import com.umutk.pulse.PIcon
import com.umutk.pulse.PNameField
import com.umutk.pulse.PRadio
import com.umutk.pulse.PSlider
import com.umutk.pulse.PSwitch
import com.umutk.pulse.SetPickDialog
import com.umutk.pulse.SetRow
import com.umutk.pulse.SetSwitchRow
import com.umutk.pulse.Shell
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.extras.store.ColourPicker
import com.umutk.pulse.extras.store.HomeIconLooks
import com.umutk.pulse.extras.store.LauncherGlass
import com.umutk.pulse.extras.ui.SettingsSection
import com.umutk.pulse.pageBg
import com.umutk.pulse.pageGutter
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** A page of the settings asked for from outside (the + of a panel opens its editor). */
object PanelsNav { var edit by mutableStateOf<String?>(null); var icon by mutableStateOf<String?>(null) }

private const val ALIAS = "PanelsLauncher"

private fun usageAllowed(c: Context): Boolean = runCatching {
    val ops = c.getSystemService(AppOpsManager::class.java)
    val m = if (Build.VERSION.SDK_INT >= 29) ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName)
        else @Suppress("DEPRECATION") ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName)
    m == AppOpsManager.MODE_ALLOWED
}.getOrDefault(false)

private fun homeApp(c: Context): String? = runCatching {
    c.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
}.getOrNull()

private fun open(c: Context, i: Intent) = runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess

private fun sideName(s: String) = when (s) { "left" -> tr("Left edge", "Sol kenar"); "bottom" -> tr("Bottom edge", "Alt kenar"); else -> tr("Right edge", "Sağ kenar") }

private fun typeName(t: String) = when (t) {
    "apps" -> tr("All apps", "Tüm uygulamalar"); "contacts" -> tr("People", "Kişiler"); "recents" -> tr("Recent apps", "Son uygulamalar")
    "tools" -> tr("Tools", "Araçlar"); "music" -> tr("Music", "Müzik"); "widgets" -> tr("Widgets", "Widget'lar"); "clipboard" -> tr("Clipboard", "Pano"); else -> tr("Apps and shortcuts", "Uygulamalar ve kısayollar")
}

/** An app's own icon and name on the panels: a picture of the person's choosing (cut to the panels' shape) and a name of their own; Reset gives back the app's. */
@Composable
private fun AppIconEditor(comp: String) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember(comp) { mutableStateOf(PanelsCfg.customLabels[comp].orEmpty()) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u ->
        if (u != null) scope.launch(Dispatchers.IO) { PanelsIcons.setCustom(ctx, comp, u); withContext(Dispatchers.Main) { PanelsCfg.save(ctx) } }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalArrangement = Arrangement.Center) { AppIconImg(ctx, comp, 72.dp) }
    Text(remember(comp, PanelsCfg.rev) { PanelsIcons.ownLabel(ctx, comp) }, color = T.sub, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    PNameField(name, { name = it; PanelsCfg.customLabels = if (it.isBlank()) PanelsCfg.customLabels - comp else PanelsCfg.customLabels + (comp to it.trim()); PanelsCfg.save(ctx) }, tr("Name on the panels", "Panellerdeki ad"))
    ButtonRow("image", tr("Pick a picture as the icon", "İkon olarak bir resim seç")) { runCatching { pick.launch("image/*") } }
    ButtonRow("delete", tr("Reset to the app's own", "Uygulamanın kendisine döndür")) {
        name = ""; PanelsIcons.clearCustom(ctx, comp); PanelsCfg.customLabels = PanelsCfg.customLabels - comp; PanelsCfg.save(ctx)
    }
}

private fun typeNote(t: String) = when (t) {
    "clipboard" -> tr("What you copied, as cards; tap to paste", "Kopyaladıkların kart kart; dokun, yapıştır")
    "apps" -> tr("Every app with a search", "Aramalı tüm uygulamalar")
    "tools" -> tr("Quick switches and Toolkit tools", "Hızlı anahtarlar ve Toolkit araçları")
    "recents" -> tr("The apps used last", "Son kullanılan uygulamalar")
    "contacts" -> tr("Favourite people", "Favori kişiler")
    "music" -> tr("What is playing, with controls", "Çalan parça ve kontroller")
    "widgets" -> tr("Widgets of your apps", "Uygulamalarının widget'ları")
    else -> tr("Apps, pairs, shortcuts, tools, links", "Uygulamalar, ikililer, kısayollar, araçlar, bağlantılar")
}

/** A small drawing of a panel of kind [t]: the shape of what it shows, in the panel's black. */
@Composable
private fun TypePreview(t: String) {
    val fg = Color.White
    val dim = Color.White.copy(alpha = .18f)
    val acc = Color(PanelsCfg.accentColor)
    Box(Modifier.width(54.dp).height(84.dp).clip(RoundedCornerShape(12.dp)).background(Color.Black).border(1.dp, Color.White.copy(alpha = .16f), RoundedCornerShape(12.dp)).padding(6.dp)) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            when (t) {
                "clipboard" -> {
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(dim))
                    repeat(3) { i -> Box(Modifier.fillMaxWidth().height(if (i == 1) 20.dp else 13.dp).clip(RoundedCornerShape(4.dp)).background(if (i == 1) Color.White.copy(alpha = .3f) else dim)) }
                }
                "apps" -> {
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(dim))
                    repeat(4) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { repeat(3) { Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(fg.copy(alpha = .55f))) } } }
                }
                "tools" -> repeat(4) { r -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { repeat(3) { i -> Box(Modifier.size(11.dp).clip(CircleShape).background(if ((r + i) % 3 == 0) acc else dim)) } } }
                "recents" -> repeat(3) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(11.dp).clip(RoundedCornerShape(3.dp)).background(fg.copy(alpha = .55f))); Spacer(Modifier.width(4.dp)); Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(dim)) } }
                "contacts" -> repeat(3) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { repeat(3) { Box(Modifier.size(11.dp).clip(CircleShape).background(fg.copy(alpha = .45f))) } } }
                "music" -> {
                    Box(Modifier.fillMaxWidth().height(36.dp).clip(RoundedCornerShape(5.dp)).background(Color.White.copy(alpha = .28f)))
                    Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(dim))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { repeat(3) { i -> Box(Modifier.size(if (i == 1) 11.dp else 7.dp).clip(CircleShape).background(if (i == 1) acc else fg.copy(alpha = .6f))) } }
                }
                "widgets" -> { Box(Modifier.fillMaxWidth().height(28.dp).clip(RoundedCornerShape(5.dp)).background(Color.White.copy(alpha = .26f))); Box(Modifier.fillMaxWidth().height(28.dp).clip(RoundedCornerShape(5.dp)).background(dim)) }
                else -> repeat(3) { r -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { repeat(3) { i -> Box(Modifier.size(11.dp).clip(if ((r + i) % 2 == 0) RoundedCornerShape(3.dp) else CircleShape).background(if ((r + i) % 2 == 0) fg.copy(alpha = .55f) else dim)) } } }
            }
        }
    }
}

private fun typeGlyph(t: String) = when (t) { "apps" -> "apps"; "contacts" -> "person"; "recents" -> "clock"; "tools" -> "quick"; "music" -> "music"; "widgets" -> "widgets"; "clipboard" -> "clipboard"; else -> "panel" }

private val TYPES = listOf("items", "clipboard", "apps", "tools", "recents", "contacts", "music", "widgets")

private fun themeName(t: String) = when (t) {
    "win11" -> "Windows 11"; "material" -> "Material"; "blur" -> tr("Blurred (like One UI)", "Bulanık (One UI gibi)"); "blurLight" -> tr("Blurred light", "Bulanık açık")
    "custom" -> tr("Custom", "Özel"); else -> tr("Black (AMOLED)", "Siyah (AMOLED)")
}

private fun animName(a: String) = when (a) {
    "fade" -> tr("Fade", "Solma"); "scale" -> tr("Zoom", "Yakınlaşma"); "rotation" -> tr("Turn", "Dönme"); "book" -> tr("Book page", "Kitap sayfası"); "none" -> tr("None", "Yok"); else -> tr("Slide", "Kayma")
}

private fun shapeName(s: String) = when (s) {
    "original" -> tr("The app's own", "Uygulamanın kendi"); "circle" -> tr("Circle", "Daire"); "rounded" -> tr("Rounded square", "Yuvarlak kare")
    "square" -> tr("Square", "Kare"); "teardrop" -> tr("Teardrop", "Damla"); else -> "Squircle"
}

private val COLOURS = listOf(0xFF000000, 0xFF202020, 0xFF2B2B2B, 0xFFFFFFFF, 0xFFF3F3F3, 0xFF4CC2FF, 0xFF0078D4, 0xFF3D5AFE, 0xFF7C4DFF, 0xFFE040FB,
    0xFFFF4081, 0xFFFF5252, 0xFFFF9100, 0xFFFFD740, 0xFF00E676, 0xFF1DE9B6, 0xFF00B8D4, 0xFF8D6E63).map { it.toInt() }

/**
 * Panels as an extra app of Pulse: the edge panels and the handles that open them, Pulse's own gesture bar and recent apps (in place of One UI Home's),
 * the look of the panel, how it behaves, the app's own look and icon, and the backup. Every row is drawn with the controls of the app look picked.
 */
@Composable
fun PanelsHub(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var ready by remember { mutableStateOf(PanelsCfg.loaded) }
    var page by rememberSaveable { mutableStateOf(PanelsNav.edit?.let { "panel:$it" } ?: "home") }
    LaunchedEffect(PanelsNav.edit) { PanelsNav.edit?.let { page = "panel:$it"; PanelsNav.edit = null } }
    LaunchedEffect(PanelsNav.icon) { PanelsNav.icon?.let { page = "icon:$it"; PanelsNav.icon = null } }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { PanelsCfg.load(ctx); runCatching { Shell.detectRoot() } }
        ready = true
    }
    BackHandler(page != "home") { page = "home" }
    fun back() { if (page == "home") onBack() else page = "home" }
    val editing = page.removePrefix("panel:").takeIf { page.startsWith("panel:") }
    val title = when {
        editing != null -> PanelsCfg.panels.firstOrNull { it.id == editing }?.name?.ifBlank { tr("Panel", "Panel") } ?: tr("Panel", "Panel")
        page.startsWith("handle:") -> sideName(page.removePrefix("handle:"))
        page.startsWith("icon:") -> tr("Icon and name", "İkon ve ad")
        page == "blacklist" -> tr("Hidden in these apps", "Bu uygulamalarda gizli")
        page == "hidden" -> tr("Apps left out of All apps", "Tüm uygulamalar'dan çıkarılanlar")
        else -> "Panels"
    }
    Column(Modifier.fillMaxSize().background(pageBg)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = pageGutter).padding(top = 12.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("back", T.text, 22.dp, Modifier.clickable { back() })
            Text(title, color = T.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 12.dp))
        }
        if (!ready) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { com.umutk.pulse.PLoader() }; return@Column }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = pageGutter, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            when {
                editing != null -> PanelEditor(editing) { page = "home" }
                page.startsWith("handle:") -> HandleEditor(page.removePrefix("handle:"))
                page.startsWith("icon:") -> AppIconEditor(page.removePrefix("icon:"))
                page == "blacklist" -> AppSetPage(PanelsCfg.blacklist, byPackage = true, tr("The handles and the gesture bar step aside in the apps ticked here.", "Tutamaçlar ve hareket çubuğu burada işaretli uygulamalarda çekilir.")) { PanelsCfg.blacklist = it; PanelsCfg.save(ctx) }
                page == "hidden" -> AppSetPage(PanelsCfg.hiddenApps, byPackage = false, tr("The apps ticked here are not shown on the All apps panel.", "Burada işaretli uygulamalar Tüm uygulamalar panelinde gösterilmez.")) { PanelsCfg.hiddenApps = it; PanelsCfg.save(ctx) }
                else -> HomePage({ page = it }, scope)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Ic(k: String) = PIcon(k, T.text, 22.dp)

/** A row with a slider and its value written beside the title; the setting is saved when the finger lets go. */
@Composable
private fun NumRow(title: String, value: Float, range: ClosedFloatingPointRange<Float>, show: (Float) -> String, onChange: (Float) -> Unit) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
            Text(show(value), color = T.sub, fontSize = 13.sp)
        }
        PSlider(value, onChange, range, onDone = { PanelsCfg.save(ctx) })
    }
}

@Composable
private fun Switch(icon: String, title: String, on: Boolean, set: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    SetSwitchRow({ Ic(icon) }, title, on) { set(it); PanelsCfg.save(ctx) }
}

/** A row that opens a radio list. */
@Composable
private fun <K> PickRow(icon: String, title: String, options: List<Pair<K, String>>, cur: K, onPick: (K) -> Unit) {
    val ctx = LocalContext.current
    var open by remember { mutableStateOf(false) }
    SetRow({ Ic(icon) }, title, options.firstOrNull { it.first == cur }?.second ?: cur.toString(), { open = true })
    if (open) SetPickDialog(title, options, cur, { onPick(it); PanelsCfg.save(ctx) }, { open = false })
}

@Composable
private fun ActionRow(title: String, cur: String, onPick: (String) -> Unit) =
    PickRow("touch", title, PanelsActions.ACTIONS.map { it.id to it.label } + (if (cur.startsWith("act:")) listOf(cur to PanelsActions.name(cur)) else emptyList()), cur, onPick)

/** A colour row: the colour as a dot; the dialog has ready colours and a picker for any other. */
@Composable
private fun ColourRow(title: String, cur: Int, onPick: (Int) -> Unit) {
    val ctx = LocalContext.current
    var open by remember { mutableStateOf(false) }
    SetRow({ Ic("palette") }, title, null, { open = true }) { ColorDot(Color(cur)) }
    if (open) {
        var c by remember { mutableIntStateOf(cur) }
        WinAlert(onDismissRequest = { open = false }, title = { Text(title) }, text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                COLOURS.chunked(6).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { k ->
                            Box(Modifier.size(34.dp).clip(CircleShape).background(Color(k)).border(if (k == c) 3.dp else 1.dp, if (k == c) T.text else T.line, CircleShape).clickable { c = k })
                        }
                    }
                }
                ColourPicker(c) { c = it or (0xFF shl 24) }
            }
        }, confirmButton = { TextButton({ onPick(c); PanelsCfg.save(ctx); open = false }) { Text(tr("Done", "Tamam"), color = Look.accent) } },
            dismissButton = { TextButton({ open = false }) { Text(tr("Cancel", "İptal"), color = T.sub) } })
    }
}

@Composable
private fun Note(text: String) = Text(text, color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(vertical = 4.dp))

@Composable
private fun ButtonRow(icon: String, title: String, value: String? = null, onClick: () -> Unit) = SetRow({ Ic(icon) }, title, value, onClick)

/** The first page: the state, then every group of settings folded. */
@Composable
private fun ColumnScope.HomePage(go: (String) -> Unit, scope: kotlinx.coroutines.CoroutineScope) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(1500); tick++ } }
    val serviceOn = remember(tick) { com.umutk.pulse.features.A11yRepair.isOn(ctx, PanelsService.CLS) }
    val running = remember(tick) { PanelsService.instance != null }
    val usage = remember(tick) { usageAllowed(ctx) }
    val contacts = remember(tick) { ctx.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED }
    val askContacts = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    // ---- state ----
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(if (T.material) 20.dp else 6.dp)).background(T.panel).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Panels", "Paneller"), color = T.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            PSwitch(PanelsCfg.enabled, { PanelsCfg.enabled = it; PanelsCfg.save(ctx) })
        }
        Text(when {
            !serviceOn -> tr("The Panels service is off. Turn it on to show the handles, the gesture bar and the recent apps.", "Panels servisi kapalı. Tutamaçlar, hareket çubuğu ve son uygulamalar için aç.")
            !running -> tr("The service is switched on and is starting.", "Servis açık, başlıyor.")
            !PanelsCfg.enabled -> tr("Paused: the handles are hidden.", "Duraklatıldı: tutamaçlar gizli.")
            else -> tr("Running.", "Çalışıyor.")
        }, color = if (serviceOn && running) T.sub else Color(0xFFFFB020), fontSize = 13.sp)
        if (!serviceOn) ButtonRow("power", tr("Turn on the Panels service", "Panels servisini aç"), tr("With root it is switched on here; else the Accessibility page opens", "Root ile burada açılır; yoksa Erişilebilirlik sayfası açılır")) {
            com.umutk.pulse.features.A11yRepair.enableOrOpen(ctx, PanelsService.CLS) { tick++ }
        }
        if (running) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
            com.umutk.pulse.PChip(false, tr("Try the panel", "Paneli dene")) { PanelsService.instance?.openPanel(PanelsCfg.handles.firstOrNull { it.on }?.side ?: "right") }
            com.umutk.pulse.PChip(false, tr("Try recent apps", "Son uygulamaları dene")) { PanelsService.instance?.openRecents() }
        }
    }
    Spacer(Modifier.height(6.dp))

    SettingsSection(tr("Permissions", "İzinler"), startOpen = !usage) {
        SetRow({ Ic("history") }, tr("Usage access", "Kullanım erişimi"), if (usage) tr("Allowed: recent apps and the last app", "İzinli: son uygulamalar ve önceki uygulama") else tr("Needed for recent apps without root", "Root olmadan son uygulamalar için gerekli"),
            { open(ctx, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }) { PCheck(usage, { open(ctx, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }) }
        SetRow({ Ic("users") }, tr("Contacts", "Kişiler"), if (contacts) tr("Allowed: favourite contacts on the People panel", "İzinli: Kişiler panelinde favori kişiler") else tr("For the favourite contacts on the People panel", "Kişiler panelindeki favori kişiler için"),
            { if (!contacts) askContacts.launch(android.Manifest.permission.READ_CONTACTS) }) { PCheck(contacts, { if (!contacts) askContacts.launch(android.Manifest.permission.READ_CONTACTS) }) }
        SetRow({ Ic("lock") }, "Root", when (Shell.root) { true -> tr("Available: switches, pop-up windows and closing apps work directly", "Var: anahtarlar, açılır pencereler ve uygulama kapatma doğrudan çalışır"); false -> tr("Not available: switches open the system's own page", "Yok: anahtarlar sistemin kendi sayfasını açar"); else -> tr("Checking…", "Bakılıyor…") })
    }

    // ---- panels ----
    SettingsSection(tr("Panels", "Paneller"), startOpen = true) {
        var add by remember { mutableStateOf(false) }
        val list = PanelsCfg.panels
        list.forEachIndexed { i, p ->
            Row(Modifier.fillMaxWidth().clickable { go("panel:${p.id}") }.heightIn(min = 52.dp).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                PanelGlyph(typeGlyph(p.type), T.text, 22.dp)
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(p.name.ifBlank { typeName(p.type) }, color = T.text, fontSize = 16.sp)
                    Text(typeName(p.type) + if (p.type == "items") " · ${p.items.size}" else if (p.type == "widgets") " · ${p.widgets.size}" else "", color = T.sub, fontSize = 13.sp)
                }
                Box(Modifier.size(36.dp).clickable(enabled = i > 0) { PanelsCfg.panels = list.toMutableList().apply { add(i - 1, removeAt(i)) }; PanelsCfg.save(ctx) }, contentAlignment = Alignment.Center) { PanelGlyph("up", if (i > 0) T.sub else T.sub.copy(alpha = .25f), 18.dp) }
                Box(Modifier.size(36.dp).clickable(enabled = i < list.lastIndex) { PanelsCfg.panels = list.toMutableList().apply { add(i + 1, removeAt(i)) }; PanelsCfg.save(ctx) }, contentAlignment = Alignment.Center) { PanelGlyph("down", if (i < list.lastIndex) T.sub else T.sub.copy(alpha = .25f), 18.dp) }
                PSwitch(p.on, { v -> PanelsCfg.panels = list.map { if (it.id == p.id) it.copy(on = v) else it }; PanelsCfg.save(ctx) })
            }
        }
        ButtonRow("add", tr("Add a panel", "Panel ekle")) { add = true }
        // each kind with a small picture of what the panel looks like, so the choice is seen before it is made
        if (add) WinAlert({ add = false }, title = { Text(tr("Kind of panel", "Panel türü")) }, text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                TYPES.forEach { t ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
                        add = false
                        val p = Panel("p_" + System.currentTimeMillis().toString(36), typeName(t), t)
                        PanelsCfg.panels = PanelsCfg.panels + p; PanelsCfg.save(ctx); go("panel:${p.id}")
                    }.padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        TypePreview(t)
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            Text(typeName(t), color = T.text, fontSize = 15.sp)
                            Text(typeNote(t), color = T.sub, fontSize = 12.sp, lineHeight = 16.sp)
                        }
                    }
                }
            }
        }, confirmButton = { TextButton({ add = false }) { Text(tr("Cancel", "İptal"), color = T.accent) } })
    }

    // ---- the floating dot ----
    SettingsSection(tr("Floating dot", "Yüzen nokta")) { DotSettings() }

    // ---- handles ----
    SettingsSection(tr("Handles", "Tutamaçlar")) {
        Note(tr("A handle is a thin strip on an edge. Swipe from it, along it, tap it twice or hold it; each of these can do something else.",
            "Tutamaç, kenarda ince bir şerittir. Ondan içeri kaydır, boyunca kaydır, iki kez dokun ya da basılı tut; her biri başka bir şey yapabilir."))
        PanelsCfg.handles.forEach { h ->
            SetRow({ Ic("touch") }, sideName(h.side), if (h.on) tr("On · swipe in: ", "Açık · içeri kaydır: ") + PanelsActions.name(h.inward) else tr("Off", "Kapalı"), { go("handle:${h.side}") }) {
                PSwitch(h.on, { v -> PanelsCfg.handles = PanelsCfg.handles.map { if (it.side == h.side) it.copy(on = v) else it }; PanelsCfg.save(ctx) })
            }
        }
    }

    // ---- gesture navigation ----
    SettingsSection(tr("Gesture navigation", "Hareketle gezinme")) {
        Note(tr("One UI Home handles the swipe up for home and recent apps. Without it, Pulse's own gesture bar at the bottom does it: swipe up on the left, the middle or the right.",
            "Ana ekran ve son uygulamalar için yukarı kaydırmayı One UI Home yönetir. O yokken Pulse'un alttaki kendi hareket çubuğu yapar: solda, ortada ya da sağda yukarı kaydır."))
        Switch("motion", tr("Pulse gesture bar", "Pulse hareket çubuğu"), PanelsCfg.navOn) { PanelsCfg.navOn = it }
        if (PanelsCfg.navOn) {
            ActionRow(tr("Swipe up on the left", "Solda yukarı kaydır"), PanelsCfg.navLeft) { PanelsCfg.navLeft = it }
            ActionRow(tr("Swipe up in the middle", "Ortada yukarı kaydır"), PanelsCfg.navCentre) { PanelsCfg.navCentre = it }
            ActionRow(tr("Swipe up on the right", "Sağda yukarı kaydır"), PanelsCfg.navRight) { PanelsCfg.navRight = it }
            ActionRow(tr("Swipe up and hold", "Yukarı kaydır ve tut"), PanelsCfg.navHold) { PanelsCfg.navHold = it }
            ActionRow(tr("Swipe along the bar", "Çubuk boyunca kaydır"), PanelsCfg.navSide) { PanelsCfg.navSide = it }
            NumRow(tr("Height of the touch area", "Dokunma alanının yüksekliği"), PanelsCfg.navHeight.toFloat(), 8f..48f, { "${it.toInt()} dp" }) { PanelsCfg.navHeight = it.toInt() }
            Switch("view", tr("Show the bar", "Çubuğu göster"), PanelsCfg.navPill) { PanelsCfg.navPill = it }
            if (PanelsCfg.navPill) {
                ColourRow(tr("Bar colour", "Çubuk rengi"), PanelsCfg.navPillColor) { PanelsCfg.navPillColor = it }
                NumRow(tr("Bar opacity", "Çubuk opaklığı"), PanelsCfg.navPillAlpha, .1f..1f, { "${(it * 100).toInt()}%" }) { PanelsCfg.navPillAlpha = it }
            }
            Switch("rotate", tr("Also in landscape", "Yatayda da"), PanelsCfg.navLandscape) { PanelsCfg.navLandscape = it }
        }
        Switch("apps", tr("Recents button opens Pulse's recent apps", "Son uygulamalar tuşu Pulse'unkini açar"), PanelsCfg.navKeyRecents) { PanelsCfg.navKeyRecents = it }
        if (Shell.root == true) RootNav()
    }

    // ---- recent apps ----
    SettingsSection(tr("Recent apps", "Son uygulamalar")) {
        PickRow("details", tr("Style", "Stil"), listOf("cards" to tr("Cards across", "Yan yana kartlar"), "grid" to tr("Grid", "Izgara"), "list" to tr("List", "Liste")), PanelsCfg.recStyle) { PanelsCfg.recStyle = it }
        Switch("image", tr("Pictures of the apps", "Uygulamaların resimleri"), PanelsCfg.recThumbs) { PanelsCfg.recThumbs = it }
        Switch("block", tr("Closing an app stops it (root)", "Kapatmak uygulamayı durdurur (root)"), PanelsCfg.recKill) { PanelsCfg.recKill = it }
        PickRow("history", tr("Where the list comes from", "Liste nereden gelir"), listOf("auto" to tr("The system's own list (root), else usage", "Sistemin kendi listesi (root), yoksa kullanım"), "usage" to tr("Usage access", "Kullanım erişimi")), PanelsCfg.recSource) { PanelsCfg.recSource = it }
        NumRow(tr("At most", "En fazla"), PanelsCfg.recMax.toFloat(), 5f..50f, { "${it.toInt()}" }) { PanelsCfg.recMax = it.toInt() }
        NumRow(tr("Apps used in the last", "Son kullanılanlar"), PanelsCfg.recDays.toFloat(), 1f..14f, { tr("${it.toInt()} days", "${it.toInt()} gün") }) { PanelsCfg.recDays = it.toInt() }
    }

    // ---- look of the panel ----
    SettingsSection(tr("Panel look", "Panel görünümü")) {
        LookPreview()
        PickRow("palette", tr("Theme", "Tema"), listOf("black", "win11", "material", "blur", "blurLight", "custom").map { it to themeName(it) }, PanelsCfg.theme) { PanelsCfg.theme = it }
        if (PanelsCfg.theme == "custom") {
            ColourRow(tr("Background", "Arka plan"), PanelsCfg.bgColor) { PanelsCfg.bgColor = it }
            NumRow(tr("Background opacity", "Arka plan opaklığı"), PanelsCfg.bgAlpha, .2f..1f, { "${(it * 100).toInt()}%" }) { PanelsCfg.bgAlpha = it }
            ColourRow(tr("Text", "Yazı"), PanelsCfg.textColor) { PanelsCfg.textColor = it }
        }
        ColourRow(tr("Accent (switches that are on, buttons)", "Vurgu (açık anahtarlar, düğmeler)"), PanelsCfg.accentColor) { PanelsCfg.accentColor = it }
        if (Build.VERSION.SDK_INT >= 31 && PanelsCfg.theme in setOf("win11", "blur", "blurLight", "custom"))
            NumRow(tr("Blur behind", "Arkadaki bulanıklık"), PanelsCfg.blur.toFloat(), 0f..120f, { if (it < 1f) tr("Off", "Kapalı") else "${it.toInt()}" }) { PanelsCfg.blur = it.toInt() }
        NumRow(tr("Darken the screen behind", "Arkadaki ekranı karart"), PanelsCfg.dim, 0f..0.8f, { "${(it * 100).toInt()}%" }) { PanelsCfg.dim = it }
        if (PanelsCfg.theme !in setOf("win11", "material")) NumRow(tr("Corners", "Köşeler"), PanelsCfg.corner.toFloat(), 0f..40f, { "${it.toInt()} dp" }) { PanelsCfg.corner = it.toInt() }
        Switch("scale", tr("Thin border", "İnce kenarlık"), PanelsCfg.border) { PanelsCfg.border = it }
        NumRow(tr("Width", "Genişlik"), PanelsCfg.panelWidth.toFloat(), PanelsCfg.MIN_W.toFloat()..420f, { "${it.toInt()} dp" }) { PanelsCfg.panelWidth = it.toInt() }
        NumRow(tr("Position (upright)", "Konum (dikey)"), PanelsCfg.panelY * 100f, 0f..100f, { if (it < 3f) tr("Top", "En üst") else "${it.toInt()}%" }) { PanelsCfg.panelY = it / 100f }
        NumRow(tr("Height", "Yükseklik"), PanelsCfg.panelHeight, 0.3f..0.95f, { "${(it * 100).toInt()}%" }) { PanelsCfg.panelHeight = it }
        PickRow("motion", tr("Opening animation", "Açılış animasyonu"), listOf("slide", "fade", "scale", "rotation", "book", "none").map { it to animName(it) }, PanelsCfg.anim) { PanelsCfg.anim = it }
        if (PanelsCfg.anim != "none") NumRow(tr("Animation speed", "Animasyon hızı"), PanelsCfg.animMs.toFloat(), 80f..800f, { "${it.toInt()} ms" }) { PanelsCfg.animMs = it.toInt() }
        NumRow(tr("Columns", "Sütunlar"), PanelsCfg.cols.toFloat(), 2f..7f, { "${it.toInt()}" }) { PanelsCfg.cols = it.toInt() }
        NumRow(tr("Icon size", "Simge boyutu"), PanelsCfg.iconSize.toFloat(), 28f..72f, { "${it.toInt()} dp" }) { PanelsCfg.iconSize = it.toInt() }
        PickRow("apps", tr("Icon shape", "Simge şekli"), listOf("original", "circle", "squircle", "rounded", "square", "teardrop").map { it to shapeName(it) }, PanelsCfg.iconShape) { PanelsCfg.iconShape = it; PanelsIcons.clear() }
        IconPackRow()
        if (Build.VERSION.SDK_INT >= 33) Switch("palette", tr("Themed icons (in the accent)", "Temalı simgeler (vurgu renginde)"), PanelsCfg.themedIcons) { PanelsCfg.themedIcons = it; PanelsIcons.clear() }
        Switch("edit", tr("Names under the icons", "Simgelerin altında adlar"), PanelsCfg.labels) { PanelsCfg.labels = it }
        if (PanelsCfg.labels) {
            NumRow(tr("Name size", "Ad boyutu"), PanelsCfg.labelSize.toFloat(), 9f..16f, { "${it.toInt()} sp" }) { PanelsCfg.labelSize = it.toInt() }
            PickRow("details", tr("Lines of a name", "Ad satırı"), listOf(1 to "1", 2 to "2"), PanelsCfg.labelLines) { PanelsCfg.labelLines = it }
        }
        NumRow(tr("Space between icons", "Simgeler arası boşluk"), PanelsCfg.spacing.toFloat(), 0f..24f, { "${it.toInt()} dp" }) { PanelsCfg.spacing = it.toInt() }
        Switch("info", tr("Name of the panel on top", "Üstte panelin adı"), PanelsCfg.showName) { PanelsCfg.showName = it }
        Switch("settings", tr("Settings button under the panel", "Panelin altında ayarlar düğmesi"), PanelsCfg.showEdit) { PanelsCfg.showEdit = it }
    }

    // ---- lying on its side ----
    SettingsSection(tr("Landscape", "Yatay ekran")) {
        LandPreview()
        Switch("rotate", tr("Its own sizes in landscape", "Yatayda ayrı boyutlar"), PanelsCfg.landOwn) { PanelsCfg.landOwn = it }
        if (PanelsCfg.landOwn) {
            NumRow(tr("Panel width", "Panel genişliği"), PanelsCfg.landWidth.toFloat(), PanelsCfg.MIN_W.toFloat()..420f, { "${it.toInt()} dp" }) { PanelsCfg.landWidth = it.toInt() }
            NumRow(tr("Panel height", "Panel yüksekliği"), PanelsCfg.landHeight, 0.3f..0.95f, { "${(it * 100).toInt()}%" }) { PanelsCfg.landHeight = it }
        }
        NumRow(tr("Panel position", "Panel konumu"), PanelsCfg.panelYLand * 100f, 0f..100f, { if (it < 3f) tr("Top", "En üst") else "${it.toInt()}%" }) { PanelsCfg.panelYLand = it / 100f }
        Switch("rotate", tr("Hide the handles in landscape", "Yatayda tutamaçları gizle"), PanelsCfg.hideLandscape) { PanelsCfg.hideLandscape = it }
        if (PanelsCfg.landOwn && !PanelsCfg.hideLandscape) {
            NumRow(tr("Handle length", "Tutamaç uzunluğu"), PanelsCfg.landLen.toFloat(), 30f..300f, { "${it.toInt()} dp" }) { PanelsCfg.landLen = it.toInt() }
            NumRow(tr("Handle touch width", "Tutamaç dokunma genişliği"), PanelsCfg.landTouch.toFloat(), 4f..48f, { "${it.toInt()} dp" }) { PanelsCfg.landTouch = it.toInt() }
            NumRow(tr("Handle position", "Tutamaç konumu"), PanelsCfg.landPos * 100f, 0f..100f, { "${it.toInt()}%" }) { PanelsCfg.landPos = it / 100f }
            NumRow(tr("Shortest swipe", "En kısa kaydırma"), PanelsCfg.landSwipe.toFloat(), 8f..80f, { "${it.toInt()} dp" }) { PanelsCfg.landSwipe = it.toInt() }
        }
    }

    // ---- behaviour ----
    SettingsSection(tr("Behaviour", "Davranış")) {
        Switch("check", tr("Close after opening something", "Bir şey açınca kapat"), PanelsCfg.autoClose) { PanelsCfg.autoClose = it }
        Switch("restore", tr("Open on the panel shown last", "Son gösterilen panelde aç"), PanelsCfg.rememberLast) { PanelsCfg.rememberLast = it }
        Switch("lock", tr("Lock the items (no removal by holding)", "Ögeleri kilitle (basılı tutup kaldırma yok)"), PanelsCfg.lockItems) { PanelsCfg.lockItems = it }
        Switch("search", tr("Search box on All apps", "Tüm uygulamalar'da arama kutusu"), PanelsCfg.quickSearch) { PanelsCfg.quickSearch = it }
        PickRow("sort", tr("Order of All apps", "Tüm uygulamalar sırası"), listOf("name" to tr("By name", "Ada göre"), "installed" to tr("Newest installed first", "En yeni yüklenen önce"),
            "updated" to tr("Recently updated first", "Son güncellenen önce"), "used" to tr("Most used first", "En çok kullanılan önce")), PanelsCfg.appSort) { PanelsCfg.appSort = it }
        ButtonRow("eyeOff", tr("Apps left out of All apps", "Tüm uygulamalar'dan çıkarılanlar"), "${PanelsCfg.hiddenApps.size}") { go("hidden") }
        PickRow("call", tr("A tap on a contact", "Kişiye dokununca"), listOf("call" to tr("Call", "Ara"), "message" to tr("Message", "Mesaj"), "open" to tr("Open the contact", "Kişiyi aç")), PanelsCfg.contactTap) { PanelsCfg.contactTap = it }
        Switch("keyboard", tr("Hide the handles while typing", "Yazarken tutamaçları gizle"), PanelsCfg.hideKeyboard) { PanelsCfg.hideKeyboard = it }
        Switch("lock", tr("Hide on the lock screen", "Kilit ekranında gizle"), PanelsCfg.hideLock) { PanelsCfg.hideLock = it }
        ButtonRow("block", tr("Hidden in these apps", "Bu uygulamalarda gizli"), "${PanelsCfg.blacklist.size}") { go("blacklist") }
        Switch("vibrate", tr("Vibrate on a gesture", "Harekette titreşim"), PanelsCfg.haptic) { PanelsCfg.haptic = it }
        NumRow(tr("Shortest swipe", "En kısa kaydırma"), PanelsCfg.minSwipe.toFloat(), 8f..80f, { "${it.toInt()} dp" }) { PanelsCfg.minSwipe = it.toInt() }
        Switch("touch", tr("Panel follows the finger at once", "Panel parmakla hemen gelsin"), PanelsCfg.instantPull) { PanelsCfg.instantPull = it; PanelsService.instance?.rebuild() }
        Switch("back", tr("Keep the edge from the back gesture", "Kenarı geri hareketinden ayır"), PanelsCfg.edgeGuard) { PanelsCfg.edgeGuard = it; PanelsService.instance?.rebuild() }
        Switch("move", tr("Hold a handle to move it", "Tutamacı basılı tutup taşı"), PanelsCfg.holdMove) { PanelsCfg.holdMove = it }
        NumRow(tr("Hold for", "Basılı tutma süresi"), PanelsCfg.holdMs.toFloat(), 200f..1200f, { "${it.toInt()} ms" }) { PanelsCfg.holdMs = it.toInt() }
    }

    // ---- the app itself ----
    SettingsSection(tr("App look and icon", "Uygulama görünümü ve ikonu")) {
        ExtraLookRow()
        Text(tr("Home screen icon", "Ana ekran ikonu"), color = T.text, fontSize = 15.sp, modifier = Modifier.padding(top = 6.dp, bottom = 6.dp))
        var hl by remember { mutableStateOf(LauncherGlass.lookOf(ctx, ALIAS)) }
        HomeIconLooks(ALIAS, hl) { l -> hl = l; LauncherGlass.apply(ctx, ALIAS, l) }
        Note(tr("Black is the line icon; the others are glass in a colour.", "Siyah çizgili ikondur; diğerleri renkli camdır."))
    }

    // ---- backup ----
    SettingsSection(tr("Backup", "Yedek")) {
        val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            uri ?: return@rememberLauncherForActivityResult
            scope.launch {
                val ok = withContext(Dispatchers.IO) { runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(PanelsCfg.export(ctx).toString(2).toByteArray()) } != null }.getOrDefault(false) }
                Toast.makeText(ctx, if (ok) tr("Saved", "Kaydedildi") else tr("Could not save", "Kaydedilemedi"), Toast.LENGTH_SHORT).show()
            }
        }
        val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri ?: return@rememberLauncherForActivityResult
            scope.launch {
                val o = withContext(Dispatchers.IO) { runCatching { ctx.contentResolver.openInputStream(uri)?.use { JSONObject(it.readBytes().toString(Charsets.UTF_8)) } }.getOrNull() }
                val ok = o != null && PanelsCfg.import(ctx, o)
                if (ok) PanelsIcons.clear()
                Toast.makeText(ctx, if (ok) tr("Settings restored", "Ayarlar geri yüklendi") else tr("This file is not a Panels backup", "Bu dosya bir Panels yedeği değil"), Toast.LENGTH_SHORT).show()
            }
        }
        ButtonRow("save", tr("Save the settings to a file", "Ayarları dosyaya kaydet")) { save.launch("panels_backup.json") }
        ButtonRow("restore", tr("Restore from a file", "Dosyadan geri yükle")) { load.launch(arrayOf("application/json", "text/plain", "*/*")) }
        Switch("history", tr("Keep a copy after every change", "Her değişiklikten sonra kopya tut"), PanelsCfg.autoBackup) { PanelsCfg.autoBackup = it }
        if (PanelsBackup.file(ctx).exists()) ButtonRow("restore", tr("Restore the automatic copy", "Otomatik kopyayı geri yükle")) {
            val ok = PanelsBackup.readAuto(ctx); if (ok) PanelsIcons.clear()
            Toast.makeText(ctx, if (ok) tr("Settings restored", "Ayarlar geri yüklendi") else tr("Could not read the copy", "Kopya okunamadı"), Toast.LENGTH_SHORT).show()
        }
    }

    // ---- One UI Home ----
    SettingsSection(tr("Removing One UI Home", "One UI Home'u kaldırmak")) { OneUiChecklist(serviceOn && running, usage) }
}

/** Root only: the system's own navigation bar, switched for Pulse's gesture bar. Each asks first, since it changes the phone's navigation. */
@Composable
private fun RootNav() {
    var ask by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    Text(tr("System navigation (root)", "Sistem gezinmesi (root)"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp))
    ButtonRow("motion", tr("Samsung: gestures, no hint bar", "Samsung: hareketler, ipucu çubuğu yok")) {
        ask = tr("The navigation bar of the phone switches to gestures with no bar drawn. Pulse's gesture bar then does home and recent apps.", "Telefonun gezinme çubuğu, çizgi olmadan hareketlere geçer. Ana ekran ve son uygulamaları Pulse'un hareket çubuğu yapar.") to { PanelsActions.samsungGestures(false) }
    }
    ButtonRow("menu", tr("Samsung: back to buttons", "Samsung: düğmelere dön"), tr("If something does not work, this brings the three buttons back", "Bir şey çalışmazsa üç düğmeyi geri getirir")) {
        ask = tr("The navigation bar of the phone goes back to the three buttons.", "Telefonun gezinme çubuğu üç düğmeye döner.") to { PanelsActions.samsungButtons() }
    }
    ButtonRow("phone", tr("Android: gesture navigation overlay", "Android: hareketle gezinme katmanı")) {
        ask = tr("Android's own gesture navigation is switched on. Without One UI Home the swipe up may do nothing; Pulse's bar covers it.", "Android'in kendi hareketle gezinmesi açılır. One UI Home yokken yukarı kaydırma bir şey yapmayabilir; bunu Pulse'un çubuğu karşılar.") to { PanelsActions.androidNavMode("gestural") }
    }
    ButtonRow("phone", tr("Android: three-button overlay", "Android: üç düğme katmanı")) {
        ask = tr("Android's three-button navigation is switched on.", "Android'in üç düğmeli gezinmesi açılır.") to { PanelsActions.androidNavMode("threebutton") }
    }
    Note(tr("These were not tried on every Samsung. If a bar disappears, Samsung: back to buttons brings it back.", "Bunlar her Samsung'da denenmedi. Bir çubuk kaybolursa Samsung: düğmelere dön geri getirir."))
    ask?.let { (text, run) ->
        WinAlert(onDismissRequest = { ask = null }, title = { Text(tr("Change the navigation?", "Gezinme değişsin mi?")) }, text = { Text(text) },
            confirmButton = { TextButton({ run(); ask = null }) { Text(tr("Change", "Değiştir"), color = Look.accent) } },
            dismissButton = { TextButton({ ask = null }) { Text(tr("Cancel", "İptal"), color = T.sub) } })
    }
}

@Composable
private fun IconPackRow() {
    val ctx = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val name = remember(PanelsCfg.iconPack) { if (PanelsCfg.iconPack.isBlank()) tr("None", "Yok") else runCatching { ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(PanelsCfg.iconPack, 0)).toString() }.getOrDefault(PanelsCfg.iconPack) }
    ButtonRow("image", tr("Icon pack", "Simge paketi"), name) { open = true }
    if (open) com.umutk.pulse.extras.launcher.IconPackPicker(PanelsCfg.iconPack, { PanelsCfg.iconPack = it; PanelsIcons.clear(); PanelsCfg.save(ctx) }) { open = false }
}

/** A small panel drawn with the chosen theme, so the change shows at once. */
@Composable
private fun LookPreview() {
    val ctx = LocalContext.current
    val st = remember(PanelsCfg.theme, PanelsCfg.bgColor, PanelsCfg.bgAlpha, PanelsCfg.textColor, PanelsCfg.accentColor, PanelsCfg.corner, PanelsCfg.border) { panelStyle(ctx) }
    val shape = RoundedCornerShape(st.corner)
    Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(16.dp))
        .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF1B4F72), Color(0xFF6C3483), Color(0xFFD35400)))), contentAlignment = Alignment.CenterEnd) {
        Column(Modifier.padding(end = 14.dp).width(170.dp).height(122.dp).clip(shape).background(st.bg).then(if (st.border != null) Modifier.border(1.dp, st.border, shape) else Modifier).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tr("Tools", "Araçlar"), color = st.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            listOf(listOf("wifi" to true, "bluetooth" to false, "torch" to false, "rotate" to true), listOf("dnd" to false, "sound" to true, "location" to false, "data" to true)).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (g, on) ->
                        Box(Modifier.size(28.dp).clip(CircleShape).background(if (on) st.accent else st.tile), contentAlignment = Alignment.Center) { PanelGlyph(g, if (on) Color.Black else st.text, 15.dp) }
                    }
                }
            }
        }
    }
}

/** What One UI Home does on this phone, and how much of it Pulse covers now. */
@Composable
private fun OneUiChecklist(service: Boolean, usage: Boolean) {
    val ctx = LocalContext.current
    val home = remember { homeApp(ctx) }
    val homeOk = home != null && home != "com.sec.android.app.launcher" && home != "android"
    val handle = PanelsCfg.handles.any { it.on }
    val nav = PanelsCfg.navOn
    val rec = PanelsCfg.navOn && listOf(PanelsCfg.navLeft, PanelsCfg.navCentre, PanelsCfg.navRight, PanelsCfg.navHold).contains("recents") || PanelsCfg.navKeyRecents
    @Composable fun line(ok: Boolean, t: String) = Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
        PanelGlyph(if (ok) "check" else "close", if (ok) Color(0xFF3DD68C) else Color(0xFFFFB020), 18.dp); Spacer(Modifier.width(10.dp))
        Text(t, color = T.text, fontSize = 14.sp)
    }
    Note(tr("Before you remove One UI Home, every line here should be ticked.", "One UI Home'u kaldırmadan önce buradaki her satır işaretli olmalı."))
    line(homeOk, tr("Another home app is the default (Pulse's launcher or any other)", "Varsayılan ana ekran başka bir uygulama (Pulse başlatıcısı ya da başka biri)"))
    if (!homeOk) ButtonRow("home", tr("Choose the home app", "Ana ekran uygulamasını seç")) { open(ctx, Intent(Settings.ACTION_HOME_SETTINGS)) }
    line(service, tr("The Panels service is on", "Panels servisi açık"))
    line(handle, tr("A handle opens the edge panel (in place of Edge panels)", "Bir tutamaç kenar panelini açar (Edge panelleri yerine)"))
    line(nav, tr("Pulse's gesture bar does home and back", "Ana ekran ve geriyi Pulse'un hareket çubuğu yapar"))
    line(rec, tr("Something opens Pulse's recent apps", "Bir şey Pulse'un son uygulamalarını açar"))
    line(usage || Shell.root == true, tr("Recent apps can be read (usage access or root)", "Son uygulamalar okunabiliyor (kullanım erişimi ya da root)"))
    // the camera needs nothing of One UI Home, but its own parts are often taken off together with it
    var camOff by remember { mutableStateOf(emptyList<String>()) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { camOff = withContext(kotlinx.coroutines.Dispatchers.IO) { com.umutk.pulse.features.DeepSleep.cameraOff(ctx) } }
    val cam = remember { com.umutk.pulse.features.DeepSleep.CAMERA.any { p -> runCatching { ctx.packageManager.getApplicationInfo(p, 0) }.isSuccess } }
    if (cam) line(camOff.isEmpty(), tr("Samsung's camera has all its parts (they do not need One UI Home)", "Samsung kamerasının tüm parçaları yerinde (One UI Home'a bağlı değiller)"))
    if (camOff.isNotEmpty()) ButtonRow("camera", tr("Turn the camera's parts on", "Kameranın parçalarını aç"), camOff.joinToString { com.umutk.pulse.features.DeepSleep.label(ctx, it) }) {
        scope.launch { camOff = withContext(kotlinx.coroutines.Dispatchers.IO) { com.umutk.pulse.features.DeepSleep.cameraOn(ctx) } }
    }
    Text(tr("What Pulse cannot take over", "Pulse'un üstlenemeyecekleri"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
    listOf(
        tr("The system's own recent apps and the swipe-up animation: Android gives these only to the phone's built-in home app.", "Sistemin kendi son uygulamaları ve yukarı kaydırma animasyonu: Android bunları yalnızca telefonun yerleşik ana ekranına verir."),
        tr("Samsung DeX's desktop and the tablet taskbar.", "Samsung DeX masaüstü ve tablet görev çubuğu."),
        tr("Edge panels made by other apps for Samsung's panel host.", "Başka uygulamaların Samsung panel sistemi için yaptığı Edge panelleri."),
        tr("Smart Switch backup of the home screen, Easy mode, and Routines or Bixby actions on the home screen.", "Ana ekranın Smart Switch yedeği, Kolay mod ve ana ekrandaki Rutinler ya da Bixby eylemleri."),
        tr("Finder (the search on the home screen); Pulse's launcher has its own search.", "Finder (ana ekrandaki arama); Pulse başlatıcısının kendi araması var."),
    ).forEach { Text("• $it", color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp)) }
    Note(tr("With the three-button bar, the recents button needs One UI Home: turn on \"Recents button opens Pulse's recent apps\" above.",
        "Üç düğmeli çubukta son uygulamalar tuşu One UI Home ister: yukarıdaki \"Son uygulamalar tuşu Pulse'unkini açar\"ı aç."))
}

/** The floating dot: how it looks, what it does, where it rests. */
@Composable
private fun DotSettings() {
    val c = PanelsCfg
    Switch("power", tr("On", "Açık"), c.dotOn) { c.dotOn = it }
    Box(Modifier.fillMaxWidth().height(96.dp), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.size(c.dotSize.dp)) { drawContext.canvas.nativeCanvas.let { PanelDotArt.draw(it, size.width, density) } }
    }
    Switch("menu", tr("Only the dot, no handles", "Yalnız nokta, tutamaç yok"), c.dotOnly) { c.dotOnly = it }
    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(PanelDotArt.ICONS) { k ->
            val on = k == c.dotIcon; val ctx = LocalContext.current
            Box(Modifier.size(46.dp).clip(CircleShape).border(if (on) 2.dp else 1.dp, if (on) Look.accent else T.line, CircleShape).clickable { c.dotIcon = k; c.save(ctx) }, contentAlignment = Alignment.Center) {
                when (k) { "none" -> {}; "ring" -> Box(Modifier.size(22.dp).border(5.dp, T.text.copy(alpha = .6f), CircleShape)); else -> PanelGlyph(k, T.text, 22.dp) }
            }
        }
    }
    PickRow("palette", tr("Shape", "Şekil"), listOf("circle" to tr("Circle", "Daire"), "squircle" to tr("Soft square", "Yumuşak kare"), "square" to tr("Square", "Kare"), "ring" to tr("Ring", "Halka")), c.dotShape) { c.dotShape = it }
    NumRow(tr("Size", "Boyut"), c.dotSize.toFloat(), 24f..88f, { "${it.toInt()} dp" }) { c.dotSize = it.toInt() }
    NumRow(tr("Opacity", "Opaklık"), c.dotAlpha, .1f..1f, { "${(it * 100).toInt()}%" }) { c.dotAlpha = it }
    ColourRow(tr("Icon colour", "İkon rengi"), c.dotColor) { c.dotColor = it }
    ColourRow(tr("Background", "Arka plan"), c.dotBack) { c.dotBack = it }
    ActionRow(tr("Tap", "Dokunma"), c.dotTap) { c.dotTap = it }
    ActionRow(tr("Double tap", "Çift dokunma"), c.dotDbl) { c.dotDbl = it }
    ActionRow(tr("Touch and hold", "Basılı tut"), c.dotHold) { c.dotHold = it }
    Switch("move", tr("Rest at the edge", "Kenarda dursun"), c.dotSnap) { c.dotSnap = it }
    if (c.dotSnap) Switch("eyeOff", tr("Half behind the edge", "Yarısı kenarın arkasında"), c.dotHide) { c.dotHide = it }
}

/** The phone lying on its side, to scale: the panel, and in the accent the strips that take the finger. */
@Composable
private fun LandPreview() {
    val conf = androidx.compose.ui.platform.LocalConfiguration.current; val lw = maxOf(conf.screenWidthDp, conf.screenHeightDp).toFloat(); val lh = minOf(conf.screenWidthDp, conf.screenHeightDp).toFloat()
    val c = PanelsCfg; val on = c.handles.filter { it.on }; val side = on.firstOrNull { it.inward == "panel" }?.side ?: "right"; val shown = c.panels.firstOrNull { it.on }
    val pw = c.widthOf(shown, true).toFloat(); val part = if (c.landOwn) c.landHeight else c.panelHeight; val ink = T.text; val accent = Look.accent
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().padding(vertical = 8.dp).aspectRatio(lw / lh)) {
        val k = size.width / lw; val r = { v: Float -> androidx.compose.ui.geometry.CornerRadius(v * k, v * k) }; val at = { x: Float, y: Float -> androidx.compose.ui.geometry.Offset(x * k, y * k) }; val of = { w: Float, h: Float -> androidx.compose.ui.geometry.Size(w * k, h * k) }
        drawRoundRect(ink.copy(alpha = .08f), cornerRadius = r(26f)); drawRoundRect(ink.copy(alpha = .35f), cornerRadius = r(26f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
        // the panel where it opens, with as many icons across as go in
        val bottom = side == "bottom"; val w = if (bottom) lw * .94f else pw.coerceAtMost(lw - 24f); val h = (lh * part.coerceIn(.3f, .95f)).coerceAtMost(lh - 24f)
        val x = if (bottom) (lw - w) / 2 else if (side == "left") 10f else lw - 10f - w; val y = if (bottom) lh - 28f - h else 12f + (lh - 24f - h) * c.panelYLand.coerceIn(0f, 1f)
        drawRoundRect(ink.copy(alpha = .22f), at(x, y), of(w, h), r(c.corner.toFloat()))
        val cell = c.iconSize + 18f; val n = ((w - 20f) / cell).toInt().coerceIn(1, c.cols.coerceAtLeast(1)); val step = (w - 20f) / n
        for (j in 0 until ((h - 20f) / cell).toInt()) for (i in 0 until n) drawRoundRect(ink.copy(alpha = .35f), at(x + 10f + step * i + (step - c.iconSize) / 2, y + 14f + cell * j), of(c.iconSize.toFloat(), c.iconSize.toFloat()), r(c.iconSize * .3f))
        if (!c.hideLandscape) for (q in on) { val e = c.lying(q); val l = e.length.toFloat().coerceAtMost(if (e.side == "bottom") lw else lh); val t = (if (!c.landOwn && c.edgeGuard && e.side != "bottom") e.touch.coerceAtLeast(24) else e.touch).toFloat()
            if (e.side == "bottom") drawRoundRect(accent, at((e.pos * lw - l / 2).coerceIn(0f, lw - l), lh - t), of(l, t), r(3f))
            else drawRoundRect(accent, at(if (e.side == "left") 0f else lw - t, (e.pos * lh - l / 2).coerceIn(0f, lh - l)), of(t, l), r(3f)) }
    }
}

/** Every setting of one handle. */
@Composable
private fun HandleEditor(side: String) {
    val ctx = LocalContext.current
    val h = PanelsCfg.handles.firstOrNull { it.side == side } ?: return
    fun set(f: (Handle) -> Handle) { PanelsCfg.handles = PanelsCfg.handles.map { if (it.side == side) f(it) else it } }
    SetSwitchRow({ Ic("power") }, tr("On", "Açık"), h.on) { v -> set { it.copy(on = v) }; PanelsCfg.save(ctx) }
    SettingsSection(tr("Gestures", "Hareketler"), startOpen = true) {
        ActionRow(tr("Swipe in from the edge", "Kenardan içeri kaydır"), h.inward) { v -> set { it.copy(inward = v) } }
        ActionRow(if (side == "bottom") tr("Swipe left along it", "Boyunca sola kaydır") else tr("Swipe up along it", "Boyunca yukarı kaydır"), h.along1) { v -> set { it.copy(along1 = v) } }
        ActionRow(if (side == "bottom") tr("Swipe right along it", "Boyunca sağa kaydır") else tr("Swipe down along it", "Boyunca aşağı kaydır"), h.along2) { v -> set { it.copy(along2 = v) } }
        ActionRow(tr("Double tap", "Çift dokunma"), h.dbl) { v -> set { it.copy(dbl = v) } }
        ActionRow(tr("Touch and hold", "Basılı tut"), h.hold) { v -> set { it.copy(hold = v) } }
    }
    SettingsSection(tr("Place and size", "Yer ve boyut"), startOpen = true) {
        NumRow(if (side == "bottom") tr("Position (left to right)", "Konum (soldan sağa)") else tr("Position (top to bottom)", "Konum (yukarıdan aşağı)"), h.pos, 0f..1f, { "${(it * 100).toInt()}%" }) { v -> set { it.copy(pos = v) } }
        NumRow(tr("Length", "Uzunluk"), h.length.toFloat(), 40f..400f, { "${it.toInt()} dp" }) { v -> set { it.copy(length = v.toInt()) } }
        NumRow(tr("Width of the touch strip", "Dokunma şeridinin genişliği"), h.touch.toFloat(), 8f..48f, { "${it.toInt()} dp" }) { v -> set { it.copy(touch = v.toInt()) } }
        NumRow(tr("Width of the drawn line", "Çizilen çizginin genişliği"), h.width.toFloat(), 0f..12f, { if (it < 1f) tr("Hidden", "Gizli") else "${it.toInt()} dp" }) { v -> set { it.copy(width = v.toInt()) } }
    }
    SettingsSection(tr("Colour", "Renk"), startOpen = true) {
        ColourRow(tr("Colour", "Renk"), h.color) { v -> set { it.copy(color = v) } }
        NumRow(tr("Opacity", "Opaklık"), h.alpha, 0f..1f, { "${(it * 100).toInt()}%" }) { v -> set { it.copy(alpha = v) } }
    }
}

/** A list of apps to tick (the blacklist, the apps left out). [byPackage]: the package is kept, else the launcher entry. */
@Composable
private fun AppSetPage(cur: Set<String>, byPackage: Boolean, note: String, onChange: (Set<String>) -> Unit) {
    val ctx = LocalContext.current
    val apps by produceState<List<LaunchApp>?>(null) { value = withContext(Dispatchers.IO) { PanelsIcons.apps(ctx, "name") } }
    var q by remember { mutableStateOf("") }
    Note(note)
    PNameField(q, { q = it }, tr("Search", "Ara"), Modifier.fillMaxWidth())
    Spacer(Modifier.height(6.dp))
    val list = apps ?: run { Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) { com.umutk.pulse.PLoader() }; return }
    list.filter { q.isBlank() || it.label.contains(q.trim(), ignoreCase = true) }.forEach { a ->
        val key = if (byPackage) a.pkg else a.comp
        val on = key in cur
        Row(Modifier.fillMaxWidth().clickable { onChange(if (on) cur - key else cur + key) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIconImg(ctx, a.comp, 34.dp); Spacer(Modifier.width(12.dp))
            Text(a.label, color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            PCheck(on, { onChange(if (on) cur - key else cur + key) })
        }
    }
}

/** A dialog listing every app: one is picked (or several, with [multi]). */
@Composable
private fun AppPickDialog(title: String, multi: Boolean, onDone: (List<String>) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val apps by produceState<List<LaunchApp>?>(null) { value = withContext(Dispatchers.IO) { PanelsIcons.apps(ctx, "name") } }
    var q by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<List<String>>(emptyList()) }
    WinAlert(onDismissRequest = onDismiss, title = { Text(title) }, text = {
        Column {
            PNameField(q, { q = it }, tr("Search", "Ara"), Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            val list = apps
            if (list == null) Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) { com.umutk.pulse.PLoader() }
            else LazyColumn(Modifier.heightIn(max = 380.dp)) {
                items(list.filter { q.isBlank() || it.label.contains(q.trim(), ignoreCase = true) }, key = { it.comp }) { a ->
                    val on = a.comp in picked
                    Row(Modifier.fillMaxWidth().clickable { if (multi) picked = if (on) picked - a.comp else picked + a.comp else { onDone(listOf(a.comp)); onDismiss() } }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        AppIconImg(ctx, a.comp, 32.dp); Spacer(Modifier.width(12.dp))
                        Text(a.label, color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (multi) PCheck(on, { picked = if (on) picked - a.comp else picked + a.comp })
                    }
                }
            }
        }
    }, confirmButton = { if (multi) TextButton({ onDone(picked); onDismiss() }) { Text(tr("Add", "Ekle") + if (picked.isNotEmpty()) " (${picked.size})" else "", color = Look.accent) } },
        dismissButton = { TextButton(onDismiss) { Text(tr("Cancel", "İptal"), color = T.sub) } })
}

/** Two text boxes (a link and its name, or a folder's name). */
@Composable
private fun TextDialog(title: String, first: String, second: String?, onDone: (String, String) -> Unit, onDismiss: () -> Unit) {
    var a by remember { mutableStateOf("") }
    var b by remember { mutableStateOf("") }
    WinAlert(onDismissRequest = onDismiss, title = { Text(title) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PNameField(a, { a = it }, first, Modifier.fillMaxWidth())
            if (second != null) PNameField(b, { b = it }, second, Modifier.fillMaxWidth())
        }
    }, confirmButton = { TextButton({ if (a.isNotBlank()) { onDone(a.trim(), b.trim()); onDismiss() } }) { Text(tr("Add", "Ekle"), color = Look.accent) } },
        dismissButton = { TextButton(onDismiss) { Text(tr("Cancel", "İptal"), color = T.sub) } })
}

/** One panel: its name, kind and columns, and what is on it (items, or the widgets). */
@Composable
private fun PanelEditor(id: String, onGone: () -> Unit) {
    val ctx = LocalContext.current
    val p = PanelsCfg.panels.firstOrNull { it.id == id } ?: run { Note(tr("This panel is gone.", "Bu panel artık yok.")); return }
    fun set(f: (Panel) -> Panel) { PanelsCfg.panels = PanelsCfg.panels.map { if (it.id == id) f(it) else it }; PanelsCfg.save(ctx) }
    var name by remember(id) { mutableStateOf(p.name) }
    var del by remember { mutableStateOf(false) }
    PNameField(name, { name = it; set { q -> q.copy(name = it) } }, tr("Name", "Ad"), Modifier.fillMaxWidth())
    Spacer(Modifier.height(4.dp))
    SetSwitchRow({ Ic("view") }, tr("Shown", "Gösterilir"), p.on) { v -> set { it.copy(on = v) } }
    PickRow("apps", tr("Kind", "Tür"), TYPES.map { it to typeName(it) }, p.type) { t -> set { it.copy(type = t) } }
    if (p.type != "music" && p.type != "widgets")
        NumRow(tr("Columns", "Sütunlar"), p.cols.toFloat(), 0f..7f, { if (it < 1f) tr("Like the others (${PanelsCfg.cols})", "Diğerleri gibi (${PanelsCfg.cols})") else "${it.toInt()}" }) { v -> PanelsCfg.panels = PanelsCfg.panels.map { if (it.id == id) it.copy(cols = v.toInt()) else it } }
    if (p.type == "items" || p.type == "tools" || p.type == "contacts")
        PickRow("gridView", tr("View", "Görünüm"), listOf("grid" to tr("Icon grid", "Simge ızgarası"), "cards" to tr("Cards", "Kartlar"), "list" to tr("List", "Liste")), p.style) { v -> set { it.copy(style = v) } }
    if (p.type != "music")
        NumRow(tr("Width", "Genişlik"), p.width.toFloat(), 0f..420f, { if (it < PanelsCfg.MIN_W) tr("Default (${PanelsCfg.widthOf(p.copy(width = 0))} dp)", "Varsayılan (${PanelsCfg.widthOf(p.copy(width = 0))} dp)") else "${it.toInt()} dp" }) { v -> val n = if (v < PanelsCfg.MIN_W) 0 else v.toInt(); PanelsCfg.panels = PanelsCfg.panels.map { if (it.id == id) it.copy(width = n) else it } }
    when (p.type) {
        "items", "tools", "contacts" -> ItemsEditor(p, ::set)
        "widgets" -> WidgetsEditor(p, ::set)
        "apps" -> Note(tr("Shows every app. Leave some out in Behaviour > Apps left out of All apps.", "Her uygulamayı gösterir. Bazılarını Davranış > Tüm uygulamalar'dan çıkarılanlar'dan çıkar."))
        "recents" -> Note(tr("Shows the apps used last (Recent apps settings).", "Son kullanılan uygulamaları gösterir (Son uygulamalar ayarları)."))
        "music" -> Note(tr("Shows what is playing, with its buttons.", "Çalanı, düğmeleriyle gösterir."))
    }
    Spacer(Modifier.height(10.dp))
    ButtonRow("delete", tr("Delete this panel", "Bu paneli sil")) { del = true }
    if (del) WinAlert(onDismissRequest = { del = false }, title = { Text(tr("Delete the panel?", "Panel silinsin mi?")) }, text = { Text(p.name) },
        confirmButton = { TextButton({
            if (p.type == "widgets") p.widgets.forEach { w -> runCatching { com.umutk.pulse.extras.launcher.LauncherWidgetHost.get(ctx).deleteAppWidgetId(w) } }
            PanelsCfg.panels = PanelsCfg.panels.filter { it.id != id }; PanelsCfg.save(ctx); del = false; onGone()
        }) { Text(tr("Delete", "Sil"), color = Look.accent) } },
        dismissButton = { TextButton({ del = false }) { Text(tr("Cancel", "İptal"), color = T.sub) } })
}

@Composable
private fun ItemsEditor(p: Panel, set: ((Panel) -> Panel) -> Unit) {
    val ctx = LocalContext.current
    var adding by remember { mutableStateOf<String?>(null) }
    var pairFirst by remember { mutableStateOf<String?>(null) }
    var folderName by remember { mutableStateOf<String?>(null) }
    var toolKey by remember { mutableStateOf<String?>(null) }
    fun add(vararg it: PItem) = set { q -> q.copy(items = q.items + it) }
    val pickContact = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val uri = r.data?.data ?: return@rememberLauncherForActivityResult
        runCatching {
            ctx.contentResolver.query(uri, arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI), null, null, null)?.use { c ->
                if (c.moveToFirst()) add(PItem("contact", c.getString(1).orEmpty(), c.getString(2).orEmpty(), c.getString(0).orEmpty()))
            }
        }
    }
    Text(tr("On the panel", "Panelde"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
    if (p.items.isEmpty()) Note(if (p.type == "contacts") tr("Your starred contacts are shown; add others here.", "Yıldızlı kişilerin gösterilir; başkalarını buradan ekle.")
        else tr("Nothing yet.", "Henüz bir şey yok."))
    p.items.forEachIndexed { i, it ->
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                when (it.kind) {
                    "app" -> AppIconImg(ctx, it.a, 32.dp)
                    "pair" -> Box(Modifier.size(32.dp)) { AppIconImg(ctx, it.a, 20.dp, Modifier.align(Alignment.TopStart)); AppIconImg(ctx, it.b, 20.dp, Modifier.align(Alignment.BottomEnd)) }
                    "tool" -> PIcon(com.umutk.pulse.features.ToolkitCatalog.find(it.a)?.icon ?: "toolbox", T.text, 22.dp)
                    else -> PanelGlyph(when (it.kind) { "action" -> PanelsActions.action(it.a)?.glyph ?: "panel"; "contact" -> "person"; "setting" -> "setting"; "web" -> "web"; "folder" -> "folder"; else -> "panel" }, T.text, 22.dp)
                }
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(remember(it) { itemLabel(ctx, it) }, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(when (it.kind) { "app" -> tr("App", "Uygulama"); "pair" -> tr("App pair (split screen)", "Uygulama çifti (bölünmüş ekran)"); "contact" -> it.a; "action" -> tr("Action", "Eylem")
                    "setting" -> tr("Settings page", "Ayarlar sayfası"); "web" -> it.a; "folder" -> tr("Folder · ${it.kids.size}", "Klasör · ${it.kids.size}"); "tool" -> "Toolkit"; else -> it.kind }, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.size(34.dp).clickable(enabled = i > 0) { set { q -> q.copy(items = q.items.toMutableList().apply { add(i - 1, removeAt(i)) }) } }, contentAlignment = Alignment.Center) { PanelGlyph("up", if (i > 0) T.sub else T.sub.copy(alpha = .25f), 18.dp) }
            Box(Modifier.size(34.dp).clickable(enabled = i < p.items.lastIndex) { set { q -> q.copy(items = q.items.toMutableList().apply { add(i + 1, removeAt(i)) }) } }, contentAlignment = Alignment.Center) { PanelGlyph("down", if (i < p.items.lastIndex) T.sub else T.sub.copy(alpha = .25f), 18.dp) }
            Box(Modifier.size(34.dp).clickable { set { q -> q.copy(items = q.items.filterIndexed { j, _ -> j != i }) } }, contentAlignment = Alignment.Center) { PanelGlyph("trash", T.sub, 18.dp) }
        }
    }
    val kinds = when (p.type) {
        "tools" -> listOf("action", "tool", "setting")
        "contacts" -> listOf("contact")
        else -> listOf("app", "pair", "folder", "tool", "contact", "action", "setting", "web")
    }
    val kindName = mapOf("app" to tr("Apps", "Uygulamalar"), "pair" to tr("App pair (two apps side by side)", "Uygulama çifti (yan yana iki uygulama)"), "folder" to tr("Folder", "Klasör"),
        "contact" to tr("Contact", "Kişi"), "action" to tr("Action or quick switch", "Eylem ya da hızlı anahtar"), "setting" to tr("Settings page", "Ayarlar sayfası"), "web" to tr("Web link", "Web bağlantısı"), "tool" to tr("Toolkit tool", "Toolkit aracı"))
    var kindOpen by remember { mutableStateOf(false) }
    ButtonRow("add", tr("Add", "Ekle")) { if (kinds.size == 1) adding = kinds[0] else kindOpen = true }
    if (kindOpen) SetPickDialog(tr("Add", "Ekle"), kinds.map { it to kindName.getValue(it) }, "", { adding = it }, { kindOpen = false })
    when (adding) {
        "app" -> AppPickDialog(tr("Apps", "Uygulamalar"), true, { l -> add(*l.map { PItem("app", it) }.toTypedArray()) }) { adding = null }
        "pair" -> if (pairFirst == null) AppPickDialog(tr("The first app (top or left)", "İlk uygulama (üst ya da sol)"), false, { pairFirst = it.firstOrNull() }) { if (pairFirst == null) adding = null }
            else AppPickDialog(tr("The second app", "İkinci uygulama"), false, { l -> l.firstOrNull()?.let { b -> add(PItem("pair", pairFirst!!, b)) } }) { pairFirst = null; adding = null }
        "folder" -> if (folderName == null) TextDialog(tr("Folder", "Klasör"), tr("Name", "Ad"), null, { n, _ -> folderName = n }) { if (folderName == null) adding = null }
            else AppPickDialog(tr("Apps in the folder", "Klasördeki uygulamalar"), true, { l -> if (l.isNotEmpty()) add(PItem("folder", label = folderName!!, kids = l.map { PItem("app", it) })) }) { folderName = null; adding = null }
        "contact" -> LaunchedEffect(Unit) { adding = null; runCatching { pickContact.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)) } }
        "action" -> SetPickDialog(tr("Action", "Eylem"), PanelsActions.ACTIONS.filter { it.id != "none" }.map { it.id to it.label }, "", { add(PItem("action", it)) }, { adding = null })
        // several tools are ticked and added at once; a tool with presets (the dice) asks for its preset when it is the only one picked
        "tool" -> toolKey.let { tk ->
            val pre = tk?.let { PanelPlay.presets(it) }.orEmpty()
            if (tk == null || pre.isEmpty()) ToolPickDialog(p.items.filter { it.kind == "tool" }.map { it.a }.toSet(), { ks ->
                if (ks.size == 1 && PanelPlay.presets(ks[0]).isNotEmpty()) toolKey = ks[0]
                else add(*ks.map { k -> PItem("tool", k, PanelPlay.presets(k).firstOrNull()?.first.orEmpty()) }.toTypedArray())
            }) { if (toolKey == null) adding = null }
            else SetPickDialog(tr("Preset", "Hazır ayar"), pre, "", { b -> add(PItem("tool", tk, b)) }, { toolKey = null; adding = null },
                lead = { b -> PanelPlay.Tile(ctx, PItem("tool", tk, b), 40.dp, T.text.copy(alpha = .08f), T.text, Look.accent) })
        }
        "setting" -> SetPickDialog(tr("Settings page", "Ayarlar sayfası"), PanelsActions.SETTINGS.map { it.first to tr(it.second, it.third) }, "", { add(PItem("setting", it)) }, { adding = null })
        "web" -> TextDialog(tr("Web link", "Web bağlantısı"), tr("Address", "Adres"), tr("Name (optional)", "Ad (isteğe bağlı)"), { a, b ->
            add(PItem("web", if (a.startsWith("http://") || a.startsWith("https://")) a else "https://$a", label = b))
        }) { adding = null }
    }
}

@Composable
private fun WidgetsEditor(p: Panel, set: ((Panel) -> Panel) -> Unit) {
    val ctx = LocalContext.current
    var pick by remember { mutableStateOf(false) }
    val addWidget = com.umutk.pulse.extras.launcher.rememberWidgetAdd(onSave = { wid, _ -> set { q -> q.copy(widgets = q.widgets + wid) } }) {}
    val mgr = remember { AppWidgetManager.getInstance(ctx) }
    Text(tr("Widgets on the panel", "Paneldeki widget'lar"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
    if (p.widgets.isEmpty()) Note(tr("Nothing yet.", "Henüz bir şey yok."))
    p.widgets.forEach { w ->
        val info = remember(w) { mgr.getAppWidgetInfo(w) }
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            PanelGlyph("widgets", T.text, 22.dp)
            Text(info?.loadLabel(ctx.packageManager) ?: tr("Widget (its app is gone)", "Widget (uygulaması yok)"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(Modifier.size(36.dp).clickable {
                runCatching { com.umutk.pulse.extras.launcher.LauncherWidgetHost.get(ctx).deleteAppWidgetId(w) }
                set { q -> q.copy(widgets = q.widgets - w) }
            }, contentAlignment = Alignment.Center) { PanelGlyph("trash", T.sub, 18.dp) }
        }
    }
    ButtonRow("add", tr("Add a widget", "Widget ekle")) { pick = true }
    if (pick) com.umutk.pulse.extras.launcher.WidgetPickDialog({ addWidget(it); pick = false }) { pick = false }
}

/**
 * Every Toolkit tool to tick: a grid of cards with the tool's own icon (or its live tile), or a list; a search over both names.
 * Add puts all the ticked ones on the panel in one go. Tools already on the panel are marked.
 */
@Composable
private fun ToolPickDialog(have: Set<String>, onDone: (List<String>) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val all = remember { com.umutk.pulse.features.ToolkitCatalog.list().sortedBy { tr(it.label, it.trLabel).lowercase() } }
    var q by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<List<String>>(emptyList()) }
    var grid by remember { mutableStateOf(true) }
    fun flip(k: String) { picked = if (k in picked) picked - k else picked + k }
    WinAlert(onDismissRequest = onDismiss, title = { Text(tr("Toolkit tools", "Toolkit araçları")) }, text = {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PNameField(q, { q = it }, tr("Search", "Ara"), Modifier.weight(1f))
                Box(Modifier.padding(start = 6.dp).size(40.dp).clip(RoundedCornerShape(10.dp)).clickable { grid = !grid }, contentAlignment = Alignment.Center) {
                    PanelGlyph(if (grid) "list" else "grid", T.text, 22.dp)
                }
            }
            val shown = all.filter { q.isBlank() || it.label.contains(q.trim(), true) || it.trLabel.contains(q.trim(), true) }
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (picked.isEmpty()) tr("${shown.size} tools", "${shown.size} araç") else tr("${picked.size} picked", "${picked.size} seçildi"), color = T.sub, fontSize = 12.sp, modifier = Modifier.weight(1f))
                val allOn = shown.isNotEmpty() && shown.all { it.key in picked }
                Text(if (allOn) tr("None", "Hiçbiri") else tr("All", "Tümü"), color = Look.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { picked = if (allOn) picked - shown.map { it.key }.toSet() else (picked + shown.map { it.key }).distinct() }.padding(horizontal = 8.dp, vertical = 4.dp))
            }
            if (grid) androidx.compose.foundation.lazy.grid.LazyVerticalGrid(androidx.compose.foundation.lazy.grid.GridCells.Adaptive(86.dp), Modifier.heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(shown.size, key = { shown[it].key }) { i ->
                    val e = shown[i]; val on = e.key in picked
                    Box(Modifier.clip(RoundedCornerShape(14.dp)).background(if (on) Look.accent.copy(alpha = .18f) else T.text.copy(alpha = .05f))
                        .border(if (on) 2.dp else 0.dp, if (on) Look.accent else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(14.dp)).clickable { flip(e.key) }) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            PanelPlay.Preview(ctx, e.key, 42.dp, T.text.copy(alpha = .08f), T.text, Look.accent)
                            Text(tr(e.label, e.trLabel), color = T.text, fontSize = 12.sp, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center, lineHeight = 14.sp, modifier = Modifier.padding(top = 6.dp))
                        }
                        if (on) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(18.dp).clip(CircleShape).background(Look.accent), contentAlignment = Alignment.Center) {
                            PanelGlyph("check", androidx.compose.ui.graphics.Color.White, 13.dp)
                        } else if (e.key in have) Box(Modifier.align(Alignment.TopEnd).padding(7.dp).size(7.dp).clip(CircleShape).background(T.sub))
                    }
                }
            }
            else LazyColumn(Modifier.heightIn(max = 400.dp)) {
                items(shown, key = { it.key }) { e ->
                    val on = e.key in picked
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { flip(e.key) }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        PanelPlay.Preview(ctx, e.key, 36.dp, T.text.copy(alpha = .08f), T.text, Look.accent)
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(tr(e.label, e.trLabel), color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (e.key in have) Text(tr("On the panel", "Panelde"), color = T.sub, fontSize = 11.sp)
                        }
                        PCheck(on, { flip(e.key) })
                    }
                }
            }
        }
    }, confirmButton = { TextButton({ if (picked.isNotEmpty()) { onDone(picked); onDismiss() } }) { Text(tr("Add", "Ekle") + if (picked.isNotEmpty()) " (${picked.size})" else "", color = if (picked.isEmpty()) T.sub else Look.accent) } },
        dismissButton = { TextButton(onDismiss) { Text(tr("Cancel", "İptal"), color = T.sub) } })
}
