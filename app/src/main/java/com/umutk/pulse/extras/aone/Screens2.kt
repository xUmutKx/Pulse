@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.umutk.pulse.extras.aone

import androidx.compose.material3.Text
import com.umutk.pulse.PButton
import com.umutk.pulse.PSwitch
import com.umutk.pulse.WinAlert
import com.umutk.pulse.PProgress
import android.content.pm.ApplicationInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ───────────────────────── THEME (Theme Park / Hex) ─────────────────────────
val SEEDS = listOf(
    "000000", "FFFFFF", "D71921", "FF6D00", "FFC400", "00C853",
    "00B8D4", "2962FF", "6200EA", "C51162", "795548", "607D8B",
)
val STYLES = listOf("TONAL_SPOT", "VIBRANT", "EXPRESSIVE", "SPRITZ", "RAINBOW", "FRUIT_SALAD", "MONOCHROMATIC", "NEUTRAL")

data class Overlay(val pkg: String, val target: String, val enabled: Boolean)

@Composable
fun ThemeScreen() {
    val ctx = LocalContext.current
    val su = rememberSu()
    val scope = rememberCoroutineScope()
    var seed by remember { mutableStateOf("D71921") }
    var style by remember { mutableStateOf("TONAL_SPOT") }
    var overlays by remember { mutableStateOf<List<Overlay>>(emptyList()) }
    var q by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    fun load() = scope.launch {
        loading = true
        val r = Root.exec("cmd overlay list")
        val list = mutableListOf<Overlay>()
        var target = ""
        r.out.lineSequence().forEach { l ->
            val t = l.trim()
            when {
                t.startsWith("[x]") -> list += Overlay(t.substring(3).trim(), target, true)
                t.startsWith("[ ]") -> list += Overlay(t.substring(3).trim(), target, false)
                t.startsWith("---") || t.isEmpty() -> {}
                !t.startsWith("[") -> target = t
            }
        }
        overlays = list; loading = false
    }
    LaunchedEffect(Unit) { load() }

    val filtered = remember(overlays, q) { overlays.filter { q.isBlank() || it.pkg.contains(q, true) || it.target.contains(q, true) } }

    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptList("theme"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp)) {
        item {
            Sec(tl("Monet · sistem paleti")) {
                Swatches(SEEDS, seed) { seed = it }
                Spacer(Modifier.height(8.dp))
                ChoiceRow("Palet", STYLES.map { it to it.lowercase().replace('_', ' ') }, style, "Palette") { style = it }
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NButton(tl("Uygula"), Modifier.weight(1f)) {
                        val json = """{"android.theme.customization.system_palette":"$seed","android.theme.customization.accent_color":"$seed","android.theme.customization.theme_style":"$style","android.theme.customization.color_source":"preset"}"""
                        su(put(Ns.SECURE, "theme_customization_overlay_packages", json))
                    }
                    NOutlined(tl("Duvar kâğıdı"), Modifier.weight(1f)) { su(del(Ns.SECURE, "theme_customization_overlay_packages")) }
                }
                Spacer(Modifier.height(6.dp))
                Text(tl("AOSP/Pixel tabanlı ROM'larda çalışır. One UI için overlay listesinden tema paketlerini aç."),
                    style = Ty.bodySmall, color = Cs.onSurfaceVariant)
            }
            HexSection()
            ThemeInventory()
            IconEditorSection()
            Sec(tl("Yazı · mod")) {
                val fs = ctx.readSetting(Ns.SYSTEM, "font_scale")?.toFloatOrNull() ?: 1f
                ValueSlider(tl("Yazı boyutu"), fs, 0.8f..1.6f, steps = 7, fmt = { "%.2fx".format(it) }, onChange = {}) {
                    su(put(Ns.SYSTEM, "font_scale", "%.2f".format(java.util.Locale.US, it)))
                }
                Spacer(Modifier.height(6.dp))
                ActRow {
                    ActBtn(tl("Koyu mod")) { su("cmd uimode night yes") }
                    ActBtn(tl("Açık mod")) { su("cmd uimode night no") }
                    ActBtn(tl("Otomatik")) { su("cmd uimode night auto") }
                }
            }
            Label((if (L.en) "Overlay manager" else "Overlay yöneticisi") + " (${overlays.count { it.enabled }}/${overlays.size})")
            AField(q, { q = it }, Modifier.fillMaxWidth(), hint = tl("Ara…"), singleLine = true, mono = true)
            Spacer(Modifier.height(8.dp))
            if (loading) PProgress(null)
        }
        items(filtered, key = { it.pkg }) { o ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(boxShape(16.dp))
                    .background(Cs.surfaceContainer).padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(o.pkg, style = MonoStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(o.target, fontSize = 11.sp, color = Cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                PSwitch(o.enabled, { on ->
                    overlays = overlays.map { if (it.pkg == o.pkg) it.copy(enabled = on) else it }
                    su("cmd overlay ${if (on) "enable" else "disable"} ${o.pkg}")
                })
            }
        }
    }
}

// ───────────────────────── APPS (Home Up) ─────────────────────────
object AllApps { @Volatile var list: List<AppRow>? = null }

data class AppRow(val label: String, val pkg: String, val system: Boolean, val enabled: Boolean)

@Composable
fun AppsScreen() {
    val ctx = LocalContext.current
    val su = rememberSu()
    var apps by remember { mutableStateOf(AllApps.list) }
    var q by rememberSaveable { mutableStateOf("") }
    var showSys by remember { mutableStateOf(false) }
    var onlyFrozen by remember { mutableStateOf(false) }
    var sel by remember { mutableStateOf<AppRow?>(null) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = ctx.packageManager
            pm.getInstalledApplications(0).map {
                AppRow(it.loadLabel(pm).toString(), it.packageName, (it.flags and ApplicationInfo.FLAG_SYSTEM) != 0, it.enabled)
            }.sortedBy { it.label.lowercase() }
        }
        AllApps.list = apps
    }
    val list = remember(apps, q, showSys, onlyFrozen) {
        apps.orEmpty().filter {
            (showSys || !it.system) && (!onlyFrozen || !it.enabled) &&
                (q.isBlank() || it.label.contains(q, true) || it.pkg.contains(q, true))
        }
    }

    fun update(pkg: String, en: Boolean) { apps = apps?.map { if (it.pkg == pkg) it.copy(enabled = en) else it } }

    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptList("apps"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp)) {
        item {
            HomeUpGestures()
            Label("Uygulamalar")
            AField(q, { q = it }, Modifier.fillMaxWidth(), hint = tl("Uygulama ara…"), singleLine = true, mono = true)
            SwitchRow("Sistem", null, showSys, "Android") { showSys = it }
            SwitchRow("Dondurulmuş", null, onlyFrozen, "Snooze") { onlyFrozen = it }
            NOutlined("Önbelleği temizle", Modifier.padding(vertical = 6.dp)) { su("pm trim-caches 999G") }
            if (apps == null) PProgress(null)
        }
        items(list, key = { it.pkg }) { a ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(boxShape(16.dp))
                    .background(Cs.surfaceContainer).clickable { sel = a }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(a.label, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (a.enabled) Cs.onSurface else Cs.onSurfaceVariant)
                    Text(a.pkg, style = MonoStyle, fontSize = 10.sp, color = Cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!a.enabled) Text(tl("DONDU"), fontSize = 11.sp, color = HotText)
            }
        }
    }

    sel?.let { a ->
        var ask by remember(a) { mutableStateOf(false) }
        var freeze by remember(a) { mutableStateOf(false) }
        if (freeze) Confirm("Dondur", tl("Sistem uygulaması dondurulacak. Bir şey bozulursa bu listeden “Çöz” ile geri açılır. Devam?") + "\n${a.pkg}",
            onYes = { su("pm disable-user --user 0 ${a.pkg}"); update(a.pkg, false); sel = null }, onDismiss = { freeze = false })
        WinAlert(
            onDismissRequest = { sel = null },
            title = { Text(a.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(a.pkg, style = MonoStyle)
                    NButton(if (a.enabled) tl("Dondur") else tl("Çöz"), Modifier.fillMaxWidth()) {
                        if (!a.enabled) { su("pm enable ${a.pkg}"); update(a.pkg, true); sel = null }
                        else if (isVital(ctx, a.pkg)) android.widget.Toast.makeText(ctx, tl("Bu uygulama telefonun çalışması için gerekli, dondurulamaz."), android.widget.Toast.LENGTH_SHORT).show()
                        else if (a.system) freeze = true
                        else { su("pm disable-user --user 0 ${a.pkg}"); update(a.pkg, false); sel = null }
                    }
                    NOutlined("Zorla durdur", Modifier.fillMaxWidth()) { su("am force-stop ${a.pkg}"); sel = null }
                    NOutlined("Önbelleği sil", Modifier.fillMaxWidth()) { su("rm -rf /data/data/${a.pkg}/cache/* /data/data/${a.pkg}/code_cache/*"); sel = null }
                    NButton("Verileri sil", Modifier.fillMaxWidth(), danger = true) { ask = true }
                }
            },
            confirmButton = { PButton(tl("KAPAT")) { sel = null } },
        )
        if (ask) Confirm(tl("Verileri sil"), if (L.en) "All data of ${a.label} will be deleted. This can't be undone." else "${a.label} uygulamasının tüm verileri silinecek. Geri alınamaz.",
            onYes = { su("pm clear ${a.pkg}"); sel = null }, onDismiss = { ask = false })
    }
}

// ───────────────────────── SHELL ─────────────────────────
@Composable
fun ShellScreen() {
    var cmd by remember { mutableStateOf("") }
    var out by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        ActRow {
            listOf("getprop ro.product.model", "uptime", "df -h /data", "dumpsys battery", "cmd overlay list | head -40").forEach { c ->
                ActBtn(c.substringBefore(' ')) { cmd = c }
            }
        }
        Spacer(Modifier.height(10.dp))
        AField(cmd, { cmd = it }, Modifier.fillMaxWidth(), hint = tl("# komut"), mono = true)
        NButton(if (busy) "…" else tl("Çalıştır"), Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
            if (cmd.isBlank() || busy) return@NButton
            busy = true
            scope.launch {
                val r = Root.exec(cmd)
                out = "$ $cmd  [${r.code}]\n" + r.out + (if (r.err.isNotBlank()) "\n" + r.err else "") + "\n\n" + out
                busy = false
            }
        }
        NCard(Modifier.weight(1f)) {
            SelectionContainer(Modifier.verticalScroll(rememberScrollState())) {
                Text(out.ifBlank { tl("Çıktı burada görünür.") }, style = MonoStyle, color = Cs.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun HomeUpGestures() {
    val ctx = LocalContext.current
    val su = rememberSu()
    Sec(tl("Hareketler")) {
        ActRow {
            ActBtn(tl("Hareket gezinme")) { su("cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.gestural; " + put(Ns.SECURE, "navigation_mode", "2")) }
            ActBtn(tl("3 tuş")) { su("cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.threebutton; " + put(Ns.SECURE, "navigation_mode", "0")) }
        }
        Spacer(Modifier.height(6.dp))
        SettingSwitch(tl("Hareket ipucu çubuğu (Samsung)"), Ns.GLOBAL, "navigation_bar_gesture_hint", icon = "HorizontalRule")
        SettingSwitch(tl("Tam ekranda hareketler (Samsung)"), Ns.GLOBAL, "navigation_bar_gesture_while_hidden", icon = "Fullscreen")
        SettingSwitch(tl("Klavye gizle butonu (Samsung)"), Ns.GLOBAL, "navigation_bar_button_to_hide_keyboard", icon = "KeyboardHide")
        listOf("back_gesture_inset_scale_left" to tl("Sol geri hassasiyeti"), "back_gesture_inset_scale_right" to tl("Sağ geri hassasiyeti")).forEach { (k, n) ->
            val cur = ctx.readSetting(Ns.SECURE, k)?.toFloatOrNull() ?: 1f
            ValueSlider(n, cur, 0.5f..2.5f, steps = 7, fmt = { "%.2fx".format(it) }, onChange = {}) { su(put(Ns.SECURE, k, "%.2f".format(java.util.Locale.US, it))) }
        }
    }
    Sec(tl("Görev · bellek")) {
        ActRow {
            ActBtn(tl("Arka planı temizle")) { su("am kill-all") }
            ActBtn(tl("Önbellekleri temizle")) { su("pm trim-caches 999G") }
            ActBtn(tl("Launcher'ı yenile")) { su("am force-stop com.sec.android.app.launcher; am force-stop com.google.android.apps.nexuslauncher; true") }
        }
    }
}
