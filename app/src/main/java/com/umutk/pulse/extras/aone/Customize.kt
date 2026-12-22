package com.umutk.pulse.extras.aone

import androidx.compose.material3.Text
import com.umutk.pulse.PProgress
import android.content.res.Resources
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private fun csv(s: String) = s.split(',').filter { it.isNotBlank() }

// ───────────────────────── İKON VE PANEL DİZİLİMİ ─────────────────────────

/** Sistemin durum çubuğu yuva listesi (soldan sağa). */
private fun systemSlots(): List<String> = runCatching {
    val r = Resources.getSystem()
    r.getStringArray(r.getIdentifier("config_statusBarIcons", "array", "android")).toList()
}.getOrDefault(SB_ICONS.map { it.first })

private object TileCache { var tiles: List<String>? = null }

private val TILE_SUGGESTIONS = listOf("wifi", "cell", "bt", "flashlight", "rotation", "dnd", "airplane", "hotspot", "location", "nfc",
    "dark", "battery", "custom($PKG/$CLS.AOneHzTile)", "custom($PKG/$CLS.AOneUiTile)", "custom($PKG/$CLS.AOneFixTile)")

@Composable
fun IconLayoutScreen() {
    val ctx = LocalContext.current
    val su = rememberSu()
    val scope = rememberCoroutineScope()
    val prefs = remember { ctx.hookPrefs() }
    val slots = remember { systemSlots() }
    var on by remember { mutableStateOf(prefs.getBoolean("icon_order_on", false)) }
    var order by remember {
        val saved = csv(prefs.getString("icon_order", "") ?: "")
        mutableStateOf(saved.filter { it in slots } + slots.filter { it !in saved })
    }
    val blocked = remember { (ctx.readSetting(Ns.SECURE, "icon_blacklist") ?: "").split(',').toSet() }
    fun name(s: String) = SB_ICONS.firstOrNull { it.first == s }?.second?.let { tl(it) } ?: s

    Label("Hızlı panel kutucukları")
    var tiles by remember { mutableStateOf(TileCache.tiles) }
    var add by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val cur = Root.exec("settings get secure sysui_qs_tiles").out.takeIf { it != "null" }.orEmpty()
        if (cur.isNotBlank() && Rules.str(ctx, "qs_backup").isBlank()) Rules.setStr(ctx, "qs_backup", cur)
        // parantez içindeki virgüller bölünmesin
        tiles = Regex("custom\\([^)]*\\)|[^,]+").findAll(cur).map { it.value }.toList()
        TileCache.tiles = tiles
    }
    NCard {
        Hint("İlk kurulumdaki düzen yedeklenir.")
        val t = tiles
        if (t == null) PProgress(null)
        else {
            // önizleme
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.Black).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                t.take(12).chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { s ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(34.dp).clip(CircleShape).background(Color(0xFF2A2A2A)), contentAlignment = Alignment.Center) {
                                    TileIcon(s)
                                }
                                Text(tileLabel(ctx, s), color = Color.White, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            ReorderList(t, { tiles = it }) { s ->
                TileIcon(s, 18, Cs.onSurface)
                Spacer(Modifier.width(10.dp))
                Text(tileLabel(ctx, s), Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                AIconButton({ tiles = tiles.orEmpty() - s }) { AIcon("Close", tl("Kaldır"), tint = BadText) }
            }
            Spacer(Modifier.height(8.dp))
            AddRow("Kutucuk ekle", TILE_SUGGESTIONS.filter { it !in t }.map { it to tileLabel(ctx, it) }, iconOf = { iconFor(it) }) { s -> tiles = tiles.orEmpty() + s }
            AField(add, { add = it.trim() }, Modifier.fillMaxWidth(), hint = tl("Kutucuk adı"), singleLine = true, mono = true, trailing = { AIconButton({ if (add.isNotBlank() && add !in t && '\'' !in add) { tiles = t + add; add = "" } }) { AIcon("Add", null) } })
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NButton("Uygula", Modifier.weight(1f)) { if (t.isNotEmpty()) su(put(Ns.SECURE, "sysui_qs_tiles", t.joinToString(","))) }
                NOutlined("Yedeğe dön", Modifier.weight(1f)) {
                    val b = Rules.str(ctx, "qs_backup")
                    if (b.isNotBlank()) { su(put(Ns.SECURE, "sysui_qs_tiles", b)); tiles = Regex("custom\\([^)]*\\)|[^,]+").findAll(b).map { it.value }.toList() }
                }
            }
        }
    }

    Sec("Durum çubuğu ikon sırası") {
        Hint(tl("Listenin üstü solda, altı sağda (saate yakın değil, pile yakın). LSPosed gerekir; uygulamak için One UI yenile."))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.Black).padding(10.dp), horizontalArrangement = Arrangement.End) {
            order.filter { s -> SB_ICONS.any { it.first == s } && s !in blocked }.takeLast(9).forEach { AGlyph(iconFor(it), name(it), Modifier.padding(start = 6.dp), Color.White, 14.dp) }
        }
        SwitchRow("Özel ikon sırası", null, on, "SwapHoriz") { on = it; prefs.edit().putBoolean("icon_order_on", it).putString("icon_order", order.joinToString(",")).apply() }
        if (on) {
            ReorderList(order, { order = it; prefs.edit().putString("icon_order", it.joinToString(",")).apply() }) { s ->
                AIcon(iconFor(s), null, Modifier.size(18.dp)); Spacer(Modifier.width(10.dp))
                Text(name(s), Modifier.weight(1f), maxLines = 1)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NButton("One UI yenile", Modifier.weight(1f)) { su(REFRESH_ONEUI) }
                NOutlined("Sıfırla", Modifier.weight(1f)) { order = slots; prefs.edit().putString("icon_order", "").apply() }
            }
        }
    }
    Sec("İkon gizleme") { Hint(tl("İkonları gizlemek için QuickStar → Simple Indicator.")) }
}

// ───────────────────────── GÜÇ MENÜSÜ ─────────────────────────

private val SEC_ACTIONS = listOf(
    "power" to "Kapat", "restart" to "Yeniden başlat", "emergency_call" to "Acil arama", "lock_down_mode" to "Kilitleme modu",
    "medical_info" to "Tıbbi bilgiler", "safe_mode" to "Güvenli mod", "data_mode" to "Veri modu", "side_key_settings" to "Yan tuş ayarları",
    "force_restart_message" to "Zorla yeniden başlatma notu", "restart_systemui" to "SystemUI yenile", "restart_recovery" to "Recovery",
    "restart_download" to "Download modu (Samsung)", "soft_reboot" to "Hızlı yeniden başlat",
)

/** A güç menüsünde gösterilen aksiyonlar (ad listesi, sıralı). */
fun powerItems(ctx: android.content.Context): List<String> {
    val s = Rules.str(ctx, "apm_items", "-")
    return if (s == "-") ACTIONS.filter { it.danger }.map { it.name } + "SystemUI yenile" else s.split('\n').filter { n -> ACTIONS.any { it.name == n } }
}

@Composable
private fun PowerGrid(labels: List<String>, icons: List<String>, onClick: ((Int) -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.Black).padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        labels.indices.chunked(3).forEach { row ->
            Row {
                row.forEach { i ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).then(if (onClick != null) Modifier.clickable { onClick(i) } else Modifier), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(44.dp).clip(CircleShape).background(if (i == 0) Hot else Color(0xFF2A2A2A)), contentAlignment = Alignment.Center) {
                            AGlyph(icons[i], null, tint = if (i == 0) OnHot else Color.White, modifier = Modifier.size(20.dp))
                        }
                        Text(tl(labels[i]), color = Color.White, fontSize = 9.sp, textAlign = TextAlign.Center, maxLines = 2)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun PowerMenuScreen() {
    val ctx = LocalContext.current
    val su = rememberSu()
    val prefs = remember { ctx.hookPrefs() }
    var mine by remember { mutableStateOf(powerItems(ctx)) }
    var ask by remember { mutableStateOf<Act?>(null) }
    var editing by remember { mutableStateOf(false) }
    fun saveMine(l: List<String>) { mine = l; Rules.setStr(ctx, "apm_items", l.joinToString("\n")) }

    Sec("A güç menüsü") {
        PowerGrid(mine, mine.map(::actIcon)) { i -> ACTIONS.firstOrNull { it.name == mine[i] }?.let { if (it.danger) ask = it else su(it.cmd) } }
        Spacer(Modifier.height(8.dp))
        NOutlined(if (editing) "Bitti" else "Düzenle", Modifier.fillMaxWidth()) { editing = !editing }
        if (editing) {
            ReorderList(mine, ::saveMine) { n ->
                AIcon(actIcon(n), null, Modifier.size(18.dp)); Spacer(Modifier.width(10.dp))
                Text(tl(n), Modifier.weight(1f), maxLines = 1)
                AIconButton({ saveMine(mine - n) }) { AIcon("Close", tl("Kaldır"), tint = BadText) }
            }
            Spacer(Modifier.height(8.dp))
            AddRow("Ekle", ACTIONS.filter { it.name !in mine }.map { it.name to it.name }, iconOf = { actIcon(it) }) { saveMine(mine + it) }
        }
    }

    Label("One UI güç menüsü (LSPosed)")
    var on by remember { mutableStateOf(prefs.getBoolean("pm_custom", false)) }
    val saved = remember { csv(prefs.getString("pm_order", "") ?: "") }
    var order by remember { mutableStateOf(saved.ifEmpty { listOf("power", "restart", "emergency_call") }) }
    // Telefonda şu an geçerli olan menü OneUIX'ten geliyorsa onu göster
    var fromUix by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (on) return@LaunchedEffect
        val v = readOneUix()?.let { j -> runCatching { parseOneUix(j) }.getOrNull() }?.firstOrNull { it.key == "pm_custom" }?.values?.get("pm_order")
        if (v != null) { order = csv(v); fromUix = true }
    }
    val uixOff = rememberUixOff()
    fun save(l: List<String>) { order = l; prefs.edit().putString("pm_order", l.joinToString(",")).apply() }
    fun label(n: String) = SEC_ACTIONS.firstOrNull { it.first == n }?.second ?: n
    NCard {
        Hint(tl("Yan tuşa uzun basınca açılan Samsung menüsü. Düğmeleri ekle, çıkar, sırala."))
        PowerGrid(order.map { label(it) }, order.map(::iconFor))
        if (fromUix && !on) Hint("Bu düzen OneUIX'ten okundu. Aşağıdaki anahtarı açarsan A devralır ve OneUIX'teki kapatılır.")
        SwitchRow("Güç menüsünü değiştir", null, on, "PowerSettingsNew") { on = it; save(order); prefs.edit().putBoolean("pm_custom", it).apply(); uixOff("pm_custom"); Restart.need("pm_custom") }
        if (on) {
            ReorderList(order, ::save) { n ->
                AIcon(iconFor(n), null, Modifier.size(18.dp)); Spacer(Modifier.width(10.dp))
                Text(tl(label(n)), Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                AIconButton({ if (order.size > 1) save(order - n) }) { AIcon("Close", tl("Kaldır"), tint = BadText) }
            }
            Spacer(Modifier.height(8.dp))
            AddRow("Ekle", SEC_ACTIONS.filter { it.first !in order }, iconOf = { iconFor(it) }) { save(order + it) }
            Spacer(Modifier.height(8.dp))
            NButton("One UI yenile", Modifier.fillMaxWidth()) { su(REFRESH_ONEUI) }
        }
    }
    ask?.let { a -> Confirm(a.name, "Bu işlem cihazı etkiler. Devam?", onYes = { su(a.cmd) }, onDismiss = { ask = null }) }
}

// ───────────────────────── SES PANELİ ─────────────────────────

@Composable
fun VolumePanelScreen() {
    val ctx = LocalContext.current
    val su = rememberSu()
    var rev by remember { mutableIntStateOf(0) }
    val s = remember(rev) { VpStyle.load(ctx) }
    fun set(k: String, v: String) { Rules.setStr(ctx, k, v); rev++ }
    Sec("Önizleme") {
        Box(Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF1B2226))) {
            Row(
                Modifier.align(if (s.left) Alignment.CenterStart else Alignment.CenterEnd).padding(8.dp)
                    .height(s.height.coerceAtMost(240).dp).clip(RoundedCornerShape(s.radius.dp)).background(Color.Black.copy(alpha = s.alpha)).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                s.streams.forEachIndexed { i, _ ->
                    val level by animateFloatAsState(listOf(.7f, .45f, .55f, .3f)[i], label = "v")
                    Box(Modifier.width(s.width.dp).fillMaxHeight().clip(RoundedCornerShape((s.radius - 8).coerceAtLeast(4).dp)).background(Color.White.copy(.14f))) {
                        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(level).background(Color(s.color).copy(alpha = s.alpha)))
                    }
                }
            }
        }
    }
    Sec("A ses paneli") {
        var on by remember { mutableStateOf(Rules.flag(ctx, "vp_on")) }
        SwitchRow("Ses tuşlarında A panelini göster", tl("Erişilebilirlik servisi gerekir. Aramada Samsung paneli kalır."), on, "VolumeUp") {
            on = it; Rules.setFlag(ctx, "vp_on", it); if (it && !ctx.a11yOn()) su(ENABLE_A11Y)
        }
        ChoiceRow("Taraf", listOf("left" to "Sol", "right" to "Sağ"), if (s.left) "left" else "right", "SwapHoriz") { set("vp_side", it) }
        ValueSlider("Dikey konum", s.y, 0.05f..0.7f, fmt = { "${(it * 100).roundToInt()}%" }, onChange = {}) { set("vp_y", "$it") }
        ValueSlider("Çubuk genişliği", s.width.toFloat(), 24f..72f, fmt = { "${it.roundToInt()} dp" }, onChange = {}) { set("vp_w", "${it.roundToInt()}") }
        ValueSlider("Yükseklik", s.height.toFloat(), 140f..360f, fmt = { "${it.roundToInt()} dp" }, onChange = {}) { set("vp_h", "${it.roundToInt()}") }
        ValueSlider("Köşe yuvarlaklığı", s.radius.toFloat(), 0f..40f, fmt = { "${it.roundToInt()}" }, onChange = {}) { set("vp_r", "${it.roundToInt()}") }
        ValueSlider("Saydamlık", s.alpha, 0.3f..1f, fmt = { "${(it * 100).roundToInt()}%" }, onChange = {}) { set("vp_alpha", "$it") }
        ValueSlider("Kapanma süresi", s.timeout.toFloat(), 1f..8f, steps = 6, fmt = { "${it.roundToInt()} s" }, onChange = {}) { set("vp_timeout", "${it.roundToInt()}") }
        Text(tl("Renk"), style = Ty.bodyLarge)
        Spacer(Modifier.height(6.dp))
        Swatches(VpStyle.COLORS, Rules.str(ctx, "vp_color", "FFFFFF")) { set("vp_color", it) }
        listOf("vp_ring" to "Zil çubuğu", "vp_notif" to "Bildirim çubuğu", "vp_alarm" to "Alarm çubuğu").forEach { (k, t) ->
            var v by remember { mutableStateOf(Rules.flag(ctx, k, k == "vp_ring")) }
            SwitchRow(t, null, v, "BarChart") { v = it; Rules.setFlag(ctx, k, it); rev++ }
        }
        NButton("Paneli dene", Modifier.fillMaxWidth()) { AOneService.instance?.showPanel() ?: su(ENABLE_A11Y) }
    }
}

// ───────────────────────── KİLİT EKRANI ─────────────────────────

private val LOCK_HOOKS = listOf("sui_no_emergency", "sui_hide_lock_sb", "sui_carrier", "sui_aod_no_sb", "sui_aod_bright", "sui_aod_wall", "sui_aod_charge", "sui_aod_lunar")

@Composable
fun LockScreen() {
    val ctx = LocalContext.current
    val su = rememberSu()
    Sec("Kilit ekranı") {
        SettingSwitch("Kilit ekranında bildirimler", Ns.SECURE, "lock_screen_show_notifications", icon = "Notifications")
        SettingSwitch("Bildirim içeriğini göster", Ns.SECURE, "lock_screen_allow_private_notifications", icon = "Visibility")
        SettingSwitch("Güç tuşu anında kilitlesin", Ns.SECURE, "lockscreen.power_button_instantly_locks", icon = "Lock")
        SettingSwitch("Always On Display (Samsung)", Ns.SYSTEM, "aod_mode", icon = "AccessTime")
        SettingSwitch("Kaldırınca uyandır", Ns.SECURE, "wake_gesture_enabled", icon = "PhoneAndroid")
        SettingSwitch("Ekran kilidi sesi", Ns.SYSTEM, "lockscreen_sounds_enabled", icon = "VolumeUp")
    }
    Sec("LSPosed") {
        val prefs = remember { ctx.hookPrefs() }
        LOCK_HOOKS.mapNotNull { k -> HOOK_GROUPS.flatMap { it.second }.firstOrNull { it.key == k } }.forEach { HookRow(it, prefs) }
        Spacer(Modifier.height(8.dp))
        NButton("One UI yenile", Modifier.fillMaxWidth()) { su(REFRESH_ONEUI) }
    }
}

// ───────────────────────── RENK PAKETİ (Hex tarzı) ─────────────────────────

private val SHADES = listOf(100 to 0.80f, 200 to 0.60f, 300 to 0.40f, 400 to 0.20f, 500 to 0f, 600 to -0.18f, 700 to -0.35f, 800 to -0.52f)

/** k > 0 beyaza, k < 0 siyaha karıştır. */
private fun shade(rgb: Int, k: Float): String {
    val target = if (k > 0) 255 else 0
    fun ch(v: Int) = (v + (target - v) * kotlin.math.abs(k)).roundToInt().coerceIn(0, 255)
    return "0xff%02x%02x%02x".format(ch(rgb shr 16 and 255), ch(rgb shr 8 and 255), ch(rgb and 255))
}

private fun fabricate(name: String, res: String, value: String) =
    "cmd overlay fabricate --target android --name $name android:color/$res 0x1c $value && cmd overlay enable --user current com.android.shell:$name"

/** Root ile üretilen geçici sistem overlay'leri (Android 12L+). APK derlemeden renk paketi. */
fun hexCommand(accent: String?, amoled: Boolean): String {
    val c = mutableListOf<String>()
    if (accent != null) {
        val rgb = accent.toInt(16)
        SHADES.forEach { (n, k) -> c += fabricate("AHex_a$n", "system_accent1_$n", shade(rgb, k)) }
    }
    if (amoled) listOf("system_neutral1_900", "system_neutral1_1000", "system_neutral2_900").forEachIndexed { i, r -> c += fabricate("AHex_bg$i", r, "0xff000000") }
    return c.joinToString("; ")
}

const val HEX_RESET = "for o in \$(cmd overlay list | grep -o 'com.android.shell:AHex_[A-Za-z0-9_]*'); do cmd overlay disable --user current \$o; done; true"

@Composable
fun HexSection() {
    val su = rememberSu()
    var accent by remember { mutableStateOf("D71921") }
    var amoled by remember { mutableStateOf(true) }
    var custom by remember { mutableStateOf("") }
    Sec("Hex renk paketi") {
        Hint(tl("Hex One Themer / Theme Park renkleri yerine: seçtiğin renkten sistem renk overlay'i üretir (Android 12L+). Samsung'un kendi ekranlarının bir kısmı etkilenmez."))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (amoled) Color.Black else Color(0xFF1B1B1F)).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SHADES.forEach { (_, k) -> Box(Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(8.dp)).background(Color(java.lang.Long.parseLong(shade(accent.toInt(16), k).drop(2), 16)))) }
        }
        Spacer(Modifier.height(10.dp))
        Swatches(SEEDS.filter { it != "000000" && it != "FFFFFF" }, accent) { accent = it }
        AField(custom, { s -> custom = s.uppercase().filter { it in "0123456789ABCDEF" }.take(6); if (custom.length == 6) accent = custom }, Modifier.fillMaxWidth().padding(top = 8.dp), hint = "HEX", singleLine = true, mono = true)
        SwitchRow("AMOLED siyah arka plan", null, amoled, "DarkMode") { amoled = it }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NButton("Uygula", Modifier.weight(1f)) { su(hexCommand(accent, amoled)) }
            NOutlined("Geri al", Modifier.weight(1f)) { su(HEX_RESET) }
        }
    }
}
