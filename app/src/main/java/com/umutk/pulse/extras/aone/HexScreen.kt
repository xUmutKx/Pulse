package com.umutk.pulse.extras.aone

import androidx.compose.material3.Text
import com.umutk.pulse.PProgress
import android.content.Context
import android.content.res.Resources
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SUI = "com.android.systemui"
private const val MAX = 24

private data class Area(val id: String, val name: String, val icon: String, val match: Regex, val not: Regex? = null)

private val AREAS = listOf(
    Area("panel", "Panel arka planı", "Dashboard", Regex("(qs|panel|shade|scrim).*(bg|background)"), Regex("volume|tile|text|notification|media|brightness")),
    Area("clock", "Saat rengi", "Schedule", Regex("clock.*color|color.*clock"), Regex("aod|date")),
    Area("date", "Tarih rengi", "Today", Regex("date.*color|color.*date"), Regex("aod|update")),
    Area("battery", "Pil simgesi", "BatteryFull", Regex("battery"), Regex("text")),
    Area("bright", "Parlaklık dolgusu", "BrightnessHigh", Regex("brightness.*(progress|fill|active)"), Regex("background|_bg|icon")),
    Area("brightbg", "Parlaklık arka planı", "BrightnessLow", Regex("brightness.*(bg|background|track)")),
    Area("tileon", "Açık kutucuk rengi", "RadioButtonChecked", Regex("qs_tile.*(_on|active)"), Regex("off|inactive|unavailable|text|label|icon")),
    Area("iconon", "Açık kutucuk simgesi", "Wifi", Regex("qs_tile.*icon.*(_on|active)|qs_tile.*(_on|active).*icon"), Regex("off|inactive")),
    Area("tileoff", "Kapalı kutucuk rengi", "RadioButtonUnchecked", Regex("qs_tile.*(off|inactive|container_bg)"), Regex("text|label|icon")),
    Area("iconoff", "Kapalı kutucuk simgesi", "WifiOff", Regex("qs_tile.*icon.*(off|inactive)|qs_tile.*(off|inactive).*icon")),
    Area("label", "Kutucuk yazısı", "TextFields", Regex("qs_tile.*(label|text)")),
    Area("media", "Medya oynatıcı", "PlayCircle", Regex("(media|music).*(color|bg|background)"), Regex("volume|text")),
    Area("notif", "Bildirim arka planı", "Notifications", Regex("notification.*(bg|background)"), Regex("text|icon")),
    Area("notiftext", "Bildirim yazısı", "Notes", Regex("notification.*(title|text).*color|notification.*color.*(title|text)"), Regex("background|_bg")),
    Area("volume", "Ses çubuğu rengi", "VolumeUp", Regex("volume.*(progress|seekbar)"), Regex("background|_bg|muted|icon")),
    Area("volicon", "Ses simgesi", "MusicNote", Regex("volume.*icon"), Regex("background|_bg")),
    Area("volbg", "Ses paneli arka planı", "VolumeDown", Regex("volume.*(bg|background)"), Regex("icon|seekbar|progress")),
    Area("power", "Güç menüsü renkleri", "PowerSettingsNew", Regex("global_?actions|power_?menu|tw_do|_do_(bg|icon)")),
    Area("lock", "Kilit ekranı", "Lock", Regex("(keyguard|lockscreen|kg_).*color|color.*(keyguard|lockscreen)"), Regex("ripple")),
    Area("nowbar", "Now Bar", "Widgets", Regex("now_?bar|ongoing")),
    Area("nav", "Gezinme çubuğu", "HorizontalRule", Regex("nav(igation)?_?bar")),
)

private fun hexColor(h: String) = Color(h.toLong(16))

/** Seçilen renklerle örnek görünüm; bir parçaya dokununca onun renk seçimi açılır. */
@Composable
private fun HexPreview(picked: Map<String, String>, onTap: (String) -> Unit) {
    fun c(id: String, def: Long) = picked[id]?.let(::hexColor) ?: Color(def)
    fun Modifier.part(id: String) = clickable { onTap(id) }
    @Composable
    fun bar(fill: String, fillDef: Long, bg: String, icon: String) {
        Box(Modifier.fillMaxWidth().height(26.dp).clip(CircleShape).background(c(bg, 0xFF2A2A2A)).part(bg)) {
            Box(Modifier.fillMaxWidth(0.62f).fillMaxHeight().clip(CircleShape).background(c(fill, fillDef)).part(fill), Alignment.CenterStart) {
                AGlyph(icon, null, Modifier.padding(start = 6.dp).size(16.dp), tint = Color.Black)
            }
        }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c("panel", 0xFF101012)).part("panel").padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("12:45", color = c("clock", 0xFFFFFFFF), fontSize = 26.sp, modifier = Modifier.part("clock"))
            Spacer(Modifier.width(8.dp))
            Text("22.12", color = c("date", 0xFFB0B0B0), modifier = Modifier.weight(1f).part("date"))
            AGlyph("BatteryFull", null, Modifier.size(18.dp).part("battery"), tint = c("battery", 0xFFFFFFFF))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("Wifi" to true, "Bluetooth" to true, "FlashlightOn" to false, "DoNotDisturbOn" to false)
                .forEach { (icon, on) ->
                    val tile = if (on) "tileon" else "tileoff"
                    val ic = if (on) "iconon" else "iconoff"
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(46.dp).clip(CircleShape).background(c(tile, if (on) 0xFF3E7BFA else 0xFF333336)).part(tile), Alignment.Center) {
                            AGlyph(icon, null, Modifier.size(22.dp).part(ic), tint = c(ic, 0xFFFFFFFF))
                        }
                        Text(tl(if (on) "Açık" else "Kapalı"), color = c("label", 0xFFCCCCCC), fontSize = 10.sp, modifier = Modifier.part("label"))
                    }
                }
        }
        bar("bright", 0xFFFFFFFF, "brightbg", "BrightnessHigh")
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c("media", 0xFF26262A)).part("media").padding(10.dp)) {
            AGlyph("PlayCircle", null, tint = Color.White); Spacer(Modifier.width(8.dp)); Text(tl("Medya"), color = Color.White)
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c("notif", 0xFF222226)).part("notif").padding(10.dp)) {
            AGlyph("Notifications", null, tint = Color.White); Spacer(Modifier.width(8.dp))
            Text(tl("Bildirim yazısı"), color = c("notiftext", 0xFFEEEEEE), modifier = Modifier.part("notiftext"))
        }
        Row(Modifier.fillMaxWidth().clip(CircleShape).background(c("volbg", 0xFF1C1C20)).part("volbg").padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            AGlyph("VolumeUp", null, Modifier.part("volicon"), tint = c("volicon", 0xFFFFFFFF))
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f).height(10.dp).clip(CircleShape).background(Color(0xFF444448))) {
                Box(Modifier.fillMaxWidth(0.5f).fillMaxHeight().background(c("volume", 0xFF3E7BFA)).part("volume"))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("PowerSettingsNew", "RestartAlt").forEach {
                Box(Modifier.size(40.dp).clip(CircleShape).background(c("power", 0xFF38383C)).part("power"), Alignment.Center) { AGlyph(it, null, tint = Color.White) }
            }
            Box(Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF38383C)).part("lock"), Alignment.Center) { AGlyph("Lock", null, tint = c("lock", 0xFFFFFFFF)) }
        }
        Box(Modifier.fillMaxWidth().clip(CircleShape).background(c("nowbar", 0xFF303034)).part("nowbar").padding(8.dp), Alignment.Center) { Text("Now Bar", color = Color.White, fontSize = 12.sp) }
        Box(Modifier.align(Alignment.CenterHorizontally).width(110.dp).height(5.dp).clip(CircleShape).background(c("nav", 0xFFFFFFFF)).part("nav"))
    }
}

private var cache: List<String>? = null

/** SystemUI'ın bu telefondaki bütün renk adları (tahmin yok, doğrudan paketten sayılır). */
private fun colorNames(ctx: Context): List<String> = cache ?: run {
    val res: Resources = ctx.createPackageContext(SUI, 0).resources
    val out = mutableListOf<String>()
    for (type in 1..0x40) {
        val first = 0x7f000000 or (type shl 16)
        var miss = 0
        var i = 0
        var isColor: Boolean? = null
        while (miss < 64 && i < 0xffff && isColor != false) {
            try {
                val id = first + i
                if (isColor == null) isColor = res.getResourceTypeName(id) == "color"
                if (isColor == true) out += res.getResourceEntryName(id)
                miss = 0
            } catch (_: Resources.NotFoundException) { miss++ }
            i++
        }
    }
    out.also { cache = it }
}

private fun applyCmd(id: String, names: List<String>, hex: String) = names.mapIndexed { i, r ->
    "cmd overlay fabricate --target $SUI --name AHex_${id}_$i $SUI:color/$r 0x1c 0x${if (hex.length == 8) hex else "ff$hex"} && cmd overlay enable --user current com.android.shell:AHex_${id}_$i && echo OK"
}.joinToString("; ") + "; true"

private fun revertCmd(id: String, n: Int) = (0 until n).joinToString("; ") { "cmd overlay disable --user current com.android.shell:AHex_${id}_$it" } + "; true"

private val COLORS = listOf("000000", "121212", "263238", "FFFFFF", "D71921", "FF6D00", "FFD600", "00C853", "00B8D4", "2962FF", "AA00FF", "FF4081")

@Composable
fun HexScreen(standalone: Boolean = true) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { ctx.getSharedPreferences("aone_hex", Context.MODE_PRIVATE) }
    var picked by remember { mutableStateOf(store.all.mapValues { it.value.toString() }) }
    var names by remember { mutableStateOf(cache) }
    var error by remember { mutableStateOf("") }
    var open by rememberSaveableString()
    var msg by remember { mutableStateOf("") }
    var q by remember { mutableStateOf("") }
    var custom by remember { mutableStateOf("") }
    var alpha by remember { mutableStateOf(255) }
    LaunchedEffect(Unit) {
        names = withContext(Dispatchers.IO) { runCatching { colorNames(ctx) }.onFailure { error = it.message ?: it.javaClass.simpleName }.getOrDefault(emptyList()) }
    }
    fun save(m: Map<String, String>) {
        picked = m
        store.edit().clear().apply { m.forEach { putString(it.key, it.value) } }.apply()
    }
    fun targets(id: String): List<String> {
        if (id.startsWith("#")) return listOf(id.drop(1))
        val a = AREAS.firstOrNull { it.id == id } ?: return emptyList()
        return names.orEmpty().filter { a.match.containsMatchIn(it) && a.not?.containsMatchIn(it) != true }.take(MAX)
    }
    fun key(id: String) = if (id.startsWith("#")) "one" + (id.hashCode() and 0xffffff) else id

    fun applyAll() = scope.launch {
        msg = tl("Uygulanıyor…")
        Root.exec(HEX_RESET)
        var ok = 0; var total = 0; var err = ""
        picked.forEach { (id, argb) ->
            val list = targets(id)
            if (list.isEmpty()) return@forEach
            val r = Root.exec(applyCmd(key(id), list, argb))
            total += list.size; ok += r.out.lines().count { it == "OK" }
            if (r.err.isNotBlank()) err = r.err.take(200)
        }
        msg = tl("Uygulanan renk") + ": $ok/$total" + if (ok < total && err.isNotBlank()) "\n$err" else ""
        if (ok > 0) Guard.risky("true", HEX_RESET)
    }

    @Composable
    fun Picker(id: String) {
        fun choose(rgb: String) = save(picked + (id to "%02X".format(alpha) + rgb))
        ChoiceRow("Opaklık", listOf(255 to "100%", 191 to "75%", 128 to "50%", 64 to "25%"), alpha, "Opacity") { alpha = it; picked[id]?.let { old -> choose(old.takeLast(6)) } }
        Swatches(COLORS, picked[id]?.takeLast(6)) { choose(it) }
        AField(custom, { s -> custom = s.uppercase().filter { it in "0123456789ABCDEF" }.take(6) }, Modifier.fillMaxWidth().padding(top = 6.dp), hint = "HEX", singleLine = true, mono = true, trailing = { AIconButton({ if (custom.length == 6) choose(custom) }) { AIcon("Check", tl("Uygula")) } })
        if (id in picked) NOutlined("Bu parçayı sıfırla", Modifier.fillMaxWidth()) { save(picked - id) }
    }

    val all = names
    if (standalone) QsIconSection()
    Label("Önizleme")
    HexPreview(picked) { open = it }
    Spacer(Modifier.height(10.dp))
    NCard {
        Hint("15 sn içinde “Koru” demezsen geri alınır.")
        if (all == null) PProgress(null)
        else Text("SystemUI · ${all.size} " + tl("renk bulundu") + " $error", style = MonoStyle)
        if (open.isNotBlank() && !open.startsWith("#")) AREAS.firstOrNull { it.id == open }?.let { a ->
            Text(tl(a.name) + " · " + targets(a.id).size + " " + tl("renk bulundu"))
            Picker(a.id)
        }
        NButton("Telefona uygula", Modifier.fillMaxWidth()) { if (all != null && picked.isNotEmpty()) applyAll() }
        NOutlined("Tüm renkleri geri al", Modifier.fillMaxWidth()) { scope.launch { Root.exec(HEX_RESET); save(emptyMap()); msg = "" } }
        if (msg.isNotBlank()) Text(msg, style = MonoStyle, color = BadText)
        Hint("İkon paketi, font ve resim temaları bu yolla yapılamıyor.")
    }
    if (all == null) return
    Sec("Bölümler") {
        AREAS.forEach { a ->
            val n = remember(all) { targets(a.id).size }
            SettingRow(a.name, if (n == 0) tl("Bu telefonda yok") else "$n " + tl("renk bulundu") + (picked[a.id]?.let { " · #$it" } ?: ""), a.icon,
                onClick = { open = if (open == a.id) "" else a.id })
        }
    }
    Sec("Tüm renkler") {
        AField(q, { q = it.lowercase() }, Modifier.fillMaxWidth(), hint = tl("Renk adında ara…"), singleLine = true, mono = true)
        if (q.length >= 3) all.filter { q in it }.take(20).forEach { n ->
            Text(n, style = MonoStyle, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { open = if (open == "#$n") "" else "#$n" }.padding(vertical = 8.dp))
            if (open == "#$n") Picker("#$n")
        }
    }
}

@Composable
private fun rememberSaveableString() = androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
