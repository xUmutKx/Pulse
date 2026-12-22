@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.umutk.pulse.extras.aone

import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.extras.aone.mcu.dynamiccolor.DynamicScheme
import com.umutk.pulse.extras.aone.mcu.dynamiccolor.MaterialDynamicColors
import com.umutk.pulse.extras.aone.mcu.hct.Hct
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import com.umutk.pulse.extras.aone.mcu.palettes.TonalPalette
import com.umutk.pulse.extras.aone.mcu.scheme.*
import kotlin.math.roundToInt

/** Material You paleti: Google'ın renk kütüphanesiyle üretilir, fabricated overlay ile uygulanır. */
const val MY_RESET = "for o in \$(cmd overlay list | grep -o 'com.android.shell:AMy_[A-Za-z0-9_]*'); do cmd overlay disable --user current \$o; done; true"

private val SHADE = listOf(0, 10, 50, 100, 200, 300, 400, 500, 600, 700, 800, 900, 1000)
private val TONE = listOf(100, 99, 95, 90, 80, 70, 60, 50, 40, 30, 20, 10, 0)
private val ROLES = listOf("accent1", "accent2", "accent3", "neutral1", "neutral2")
private val ROLE_NAMES = listOf("Ana", "İkincil", "Üçüncül", "Arka plan", "Yüzey")
private val BASIC = listOf("D71921", "FF6D00", "FFC400", "7CB342", "00C853", "00897B", "00B8D4", "2962FF", "3949AB", "7C4DFF", "C51162", "795548", "607D8B", "9E9E9E")

private data class MyStyle(val id: String, val name: String, val desc: String, val make: (Hct, Boolean) -> DynamicScheme)

private val MY_STYLES = listOf(
    MyStyle("SYSTEM", "Sistem", "Telefonun şu anki renkleri") { h, d -> SchemeTonalSpot(h, d, 0.0) },
    MyStyle("TONAL_SPOT", "Tonal Spot", "Android varsayılanı, sakin") { h, d -> SchemeTonalSpot(h, d, 0.0) },
    MyStyle("VIBRANT", "Vibrant", "Canlı, doygun ana renk") { h, d -> SchemeVibrant(h, d, 0.0) },
    MyStyle("EXPRESSIVE", "Expressive", "Tohum renkten uzak, şaşırtıcı tonlar") { h, d -> SchemeExpressive(h, d, 0.0) },
    MyStyle("SPRITZ", "Spritz", "Neredeyse gri, çok sade") { h, d -> SchemeNeutral(h, d, 0.0) },
    MyStyle("RAINBOW", "Rainbow", "Renkli vurgu, gri arka plan") { h, d -> SchemeRainbow(h, d, 0.0) },
    MyStyle("FRUIT_SALAD", "Fruit Salad", "Kaydırılmış tonlar, renkli arka plan") { h, d -> SchemeFruitSalad(h, d, 0.0) },
    MyStyle("FIDELITY", "Fidelity", "Seçtiğin renge en sadık") { h, d -> SchemeFidelity(h, d, 0.0) },
    MyStyle("CONTENT", "Content", "Sadık, yumuşak üçüncül") { h, d -> SchemeContent(h, d, 0.0) },
    MyStyle("MONOCHROMATIC", "Monochrome", "Siyah, beyaz, gri") { h, d -> SchemeMonochrome(h, d, 0.0) },
    MyStyle("CMF", "CMF", "2026 tarzı, düz ve güçlü") { h, d -> SchemeCmf(h, d, 0.0) },
)

private data class MyTheme(
    val seed: String = "D71921", val style: String = "SYSTEM", val sat: Float = 1f, val bgSat: Float = 1f, val light: Float = 1f,
    val black: Boolean = false, val tinted: Boolean = true, val second: String = "", val third: String = "",
    val over: Map<String, String> = emptyMap(),
) {
    fun json() = JSONObject().put("seed", seed).put("style", style).put("sat", sat.toDouble()).put("bgSat", bgSat.toDouble())
        .put("light", light.toDouble()).put("black", black).put("tinted", tinted).put("second", second).put("third", third)
        .put("over", JSONObject(over))

    companion object {
        fun of(j: JSONObject) = MyTheme(
            j.optString("seed", "D71921"), j.optString("style", "SYSTEM"), j.optDouble("sat", 1.0).toFloat(),
            j.optDouble("bgSat", 1.0).toFloat(), j.optDouble("light", 1.0).toFloat(), j.optBoolean("black"), j.optBoolean("tinted", true),
            j.optString("second"), j.optString("third"),
            j.optJSONObject("over")?.let { o -> o.keys().asSequence().associateWith { o.getString(it) } } ?: emptyMap(),
        )
    }
}

private val PRESETS = listOf(
    "Siyah Beyaz" to MyTheme("9E9E9E", "MONOCHROMATIC", bgSat = 0f, black = true),
    "Gri" to MyTheme("9E9E9E", "MONOCHROMATIC", bgSat = 0f),
    "Nothing kırmızı" to MyTheme("D71921", "MONOCHROMATIC", black = true, second = "D71921"),
    "Okyanus" to MyTheme("0277BD", "TONAL_SPOT", bgSat = 1.6f),
    "Orman" to MyTheme("2E7D32", "FIDELITY"),
    "Gün batımı" to MyTheme("FF6D00", "VIBRANT", third = "C51162"),
    "Lavanta" to MyTheme("9575CD", "TONAL_SPOT", bgSat = 1.8f),
    "Neon" to MyTheme("00E5FF", "VIBRANT", sat = 1.6f, black = true),
    "Şeker" to MyTheme("FF4081", "FRUIT_SALAD"),
    "Kahve" to MyTheme("795548", "CONTENT"),
    "Gece" to MyTheme("3949AB", "SPRITZ", black = true),
    "Kâğıt" to MyTheme("A1887F", "SPRITZ", light = 1.1f, tinted = false),
)

private fun argb(hex: String) = (0xFF000000L or hex.toLong(16)).toInt()
private fun hexOf(c: Int) = "%06X".format(c and 0xFFFFFF)

/** Telefonda şu an geçerli Material renkleri (Android 12+; roller 14+). */
private class Snap(val shades: List<List<Int>>, val roles: Map<String, Int>) {
    fun json() = JSONObject().put("shades", JSONArray(shades.map { JSONArray(it) })).put("roles", JSONObject(roles))

    companion object {
        fun of(j: JSONObject): Snap {
            val a = j.getJSONArray("shades")
            val r = j.getJSONObject("roles")
            return Snap(List(a.length()) { i -> a.getJSONArray(i).let { x -> List(x.length()) { x.getInt(it) } } }, r.keys().asSequence().associateWith { r.getInt(it) })
        }

        fun read(c: Context): Snap? {
            if (Build.VERSION.SDK_INT < 31) return null
            fun color(name: String) = c.resources.getIdentifier(name, "color", "android").takeIf { it != 0 }?.let { c.applicationContext.getColor(it) }
            val shades = ROLES.map { r -> SHADE.map { color("system_${r}_$it") ?: return null } }
            val roles = HashMap<String, Int>()
            for (d in listOf(false, true)) ROLE_TOKENS.forEach { n -> color("system_${n}_${if (d) "dark" else "light"}")?.let { roles[roleKey(n, d)] = it } }
            return Snap(shades, roles)
        }
    }
}

/** Bir temanın çözülmüş hali: 5×13 tonluk palet ve Android 14+ renk rolleri. */
private class Built(val t: MyTheme, snapshot: Snap?) {
    private val snap = snapshot.takeIf { t.style == "SYSTEM" }
    private val style = MY_STYLES.firstOrNull { it.id == t.style } ?: MY_STYLES[0]
    private val source = Hct.fromInt(argb(t.seed))
    val dark: DynamicScheme = style.make(source, true)
    val light: DynamicScheme = style.make(source, false)

    private fun own(hex: String) = if (hex.length == 6) SchemeTonalSpot(Hct.fromInt(argb(hex)), true, 0.0).primaryPalette else null
    private val pals: List<TonalPalette> = listOf(
        dark.primaryPalette, own(t.second) ?: dark.secondaryPalette, own(t.third) ?: dark.tertiaryPalette,
        dark.neutralPalette, dark.neutralVariantPalette,
    )

    /** role: 0..4, tone: 0..100 */
    private fun color(role: Int, tone: Double): Int {
        val custom = (role == 1 && t.second.isNotBlank()) || (role == 2 && t.third.isNotBlank())
        val base = if (snap != null && !custom) snap.shades[role][TONE.indices.minByOrNull { kotlin.math.abs(TONE[it] - tone) }!!]
        else pals[role].tone(tone.roundToInt().coerceIn(0, 100))
        return adjust(role, tone, base)
    }

    private fun adjust(role: Int, tone: Double, argb: Int): Int {
        val neutral = role >= 3
        var tn = tone
        if (neutral && tn > 0 && tn < 100) tn = (tn + (t.light - 1f) * 20).coerceIn(0.0, 100.0)
        val base = Hct.fromInt(argb)
        var chroma = base.chroma * (if (neutral) t.bgSat else t.sat)
        if (neutral && !t.tinted && (tone >= 80 || tone in 15.0..35.0)) chroma = 0.0
        if (neutral && t.black && tone <= 12) return 0xFF000000.toInt()
        if (neutral && t.black && tone <= 22) tn *= 0.45
        if (chroma == base.chroma && tn == tone) return argb
        return Hct.from(base.hue, chroma, tn).toInt()
    }

    val shades: List<List<Int>> = ROLES.indices.map { r ->
        SHADE.indices.map { i -> t.over["${ROLES[r]}_${SHADE[i]}"]?.let(::argb) ?: color(r, TONE[i].toDouble()) }
    }

    fun role(name: String, isDark: Boolean): Int {
        t.over[roleKey(name, isDark)]?.let { return argb(it) }
        val m = MaterialDynamicColors()
        val c = when (name) {
            "primary" -> m.primary(); "on_primary" -> m.onPrimary(); "primary_container" -> m.primaryContainer(); "on_primary_container" -> m.onPrimaryContainer()
            "secondary" -> m.secondary(); "on_secondary" -> m.onSecondary(); "secondary_container" -> m.secondaryContainer(); "on_secondary_container" -> m.onSecondaryContainer()
            "tertiary" -> m.tertiary(); "on_tertiary" -> m.onTertiary(); "tertiary_container" -> m.tertiaryContainer(); "on_tertiary_container" -> m.onTertiaryContainer()
            "background" -> m.background(); "on_background" -> m.onBackground(); "surface" -> m.surface(); "on_surface" -> m.onSurface()
            "surface_variant" -> m.surfaceVariant(); "on_surface_variant" -> m.onSurfaceVariant(); "outline" -> m.outline()
            "surface_container_low" -> m.surfaceContainerLow(); "surface_container" -> m.surfaceContainer()
            "surface_container_high" -> m.surfaceContainerHigh(); "surface_container_highest" -> m.surfaceContainerHighest()
            else -> m.surface()
        }
        val s = if (isDark) dark else light
        val p = c.palette.apply(s)
        val r = when { p === s.primaryPalette -> 0; p === s.secondaryPalette -> 1; p === s.tertiaryPalette -> 2; p === s.neutralPalette -> 3; p === s.neutralVariantPalette -> 4; else -> -1 }
        if (r < 0) return c.getArgb(s)
        val live = snap?.roles?.get(roleKey(name, isDark))
        val custom = (r == 1 && t.second.isNotBlank()) || (r == 2 && t.third.isNotBlank())
        return if (live != null && !custom) adjust(r, c.getTone(s), live) else color(r, c.getTone(s))
    }

    fun command(): String {
        val items = ArrayList<Triple<String, String, Int>>() // overlay, kaynak, renk
        ROLES.forEachIndexed { r, n -> SHADE.forEachIndexed { i, sh -> items += Triple("AMy_${n}_$sh", "system_${n}_$sh", shades[r][i]) } }
        if (Build.VERSION.SDK_INT >= 34) for (d in listOf(false, true)) ROLE_TOKENS.forEach { n ->
            val suffix = if (d) "dark" else "light"
            items += Triple("AMy_${n}_$suffix", "system_${n}_$suffix", role(n, d))
        }
        return "n=0; " + items.joinToString("; ") { (o, res, c) ->
            "cmd overlay fabricate --target android --name $o android:color/$res 0x1c 0x${"%08x".format(c)} >/dev/null 2>&1 && " +
                "cmd overlay enable --user current com.android.shell:$o >/dev/null 2>&1 && n=\$((n+1))"
        } + "; echo \$n/${items.size}"
    }
}

private fun roleKey(name: String, isDark: Boolean) = "r:$name:${if (isDark) "dark" else "light"}"

private val ROLE_LABELS = mapOf(
    "primary" to "Ana (düğme, açık kutucuk)", "on_primary" to "Ana üstündeki yazı", "primary_container" to "Ana kutu", "on_primary_container" to "Ana kutu yazısı",
    "secondary" to "İkincil vurgu", "on_secondary" to "İkincil üstündeki yazı", "secondary_container" to "İkinci düğme", "on_secondary_container" to "İkinci düğme yazısı",
    "tertiary" to "Üçüncül vurgu", "on_tertiary" to "Üçüncül üstündeki yazı", "tertiary_container" to "Üçüncül kutu", "on_tertiary_container" to "Üçüncül kutu yazısı",
    "background" to "Uygulama arka planı", "on_background" to "Arka plan yazısı", "surface" to "Panel arka planı", "on_surface" to "Başlık yazısı",
    "surface_variant" to "Alt yüzey", "on_surface_variant" to "İkinci satır yazısı", "outline" to "Çerçeve çizgisi",
    "surface_container_low" to "Kart (alçak)", "surface_container" to "Kart", "surface_container_high" to "Bildirim kartı", "surface_container_highest" to "Kapalı kutucuk",
)

private val ROLE_TOKENS = listOf(
    "primary", "on_primary", "primary_container", "on_primary_container", "secondary", "on_secondary", "secondary_container", "on_secondary_container",
    "tertiary", "on_tertiary", "tertiary_container", "on_tertiary_container", "background", "on_background", "surface", "on_surface",
    "surface_variant", "on_surface_variant", "outline", "surface_container_low", "surface_container", "surface_container_high", "surface_container_highest",
)

private fun wallpaperSeeds(c: Context): List<String> = if (Build.VERSION.SDK_INT < 27) emptyList() else runCatching {
    val w = WallpaperManager.getInstance(c).getWallpaperColors(WallpaperManager.FLAG_SYSTEM) ?: return@runCatching emptyList()
    listOfNotNull(w.primaryColor, w.secondaryColor, w.tertiaryColor).map { hexOf(it.toArgb()) }
}.getOrDefault(emptyList())

@Composable
private fun Dot(color: Int, selected: Boolean = false, size: Int = 36, onClick: () -> Unit) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(Color(color))
        .border(if (selected) 3.dp else 1.dp, if (selected) NRed else Cs.outline, CircleShape).clickable { onClick() })
}

/** Ton, doygunluk, parlaklık ve HEX ile serbest renk seçimi. */
@Composable
private fun ColorDialog(title: String, start: Int, onReset: (() -> Unit)?, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val hsv = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(start, it) } }
    var h by remember { mutableFloatStateOf(hsv[0]) }
    var s by remember { mutableFloatStateOf(hsv[1]) }
    var v by remember { mutableFloatStateOf(hsv[2]) }
    var hex by remember { mutableStateOf(hexOf(start)) }
    fun sync() { hex = hexOf(android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))) }
    AlertDialog(onDismissRequest = onDismiss, containerColor = Cs.surfaceContainerHigh,
        title = { Text(title, fontFamily = Mono) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Box(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(12.dp)).background(Color(if (hex.length == 6) argb(hex) else start)))
                Text(tl("Ton")); PSlider(h, { h = it; sync() }, 0f..360f)
                Text(tl("Doygunluk")); PSlider(s, { s = it; sync() })
                Text(tl("Parlaklık")); PSlider(v, { v = it; sync() })
                val cur = if (hex.length == 6) argb(hex) else start
                listOf("R" to 16, "G" to 8, "B" to 0).forEach { (n, shift) ->
                    val value = cur shr shift and 0xFF
                    Text("$n  $value", fontFamily = Mono)
                    PSlider(value.toFloat(), { x ->
                        val c = (cur and (0xFF shl shift).inv()) or (x.roundToInt() shl shift)
                        hex = hexOf(c); FloatArray(3).also { android.graphics.Color.colorToHSV(c, it); h = it[0]; s = it[1]; v = it[2] }
                    }, 0f..255f)
                }
                AField(hex, { x ->
                    hex = x.uppercase().filter { it in "0123456789ABCDEF" }.take(6)
                    if (hex.length == 6) FloatArray(3).also { android.graphics.Color.colorToHSV(argb(hex), it); h = it[0]; s = it[1]; v = it[2] }
                }, hint = "HEX", singleLine = true, mono = true)
                if (onReset != null) TextButton(onReset) { Text(tl("Otomatiğe dön"), color = NRed) }
            }
        },
        confirmButton = { TextButton({ if (hex.length == 6) onPick(hex) }) { Text(tl("Uygula"), color = NRed, fontFamily = Mono) } },
        dismissButton = { TextButton(onDismiss) { Text(tl("VAZGEÇ"), color = NRed, fontFamily = Mono) } })
}

@Composable
private fun Mock(b: Built, isDark: Boolean, onTap: (String) -> Unit) {
    fun c(n: String) = Color(b.role(n, isDark))
    fun Modifier.tap(n: String) = clickable { onTap(n) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c("surface")).tap("surface").padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("12:45", Modifier.weight(1f).tap("on_surface"), color = c("on_surface"), fontSize = 24.sp)
            listOf("Wifi" to true, "Bluetooth" to true, "FlashlightOn" to false).forEach { (i, on) ->
                val bg = if (on) "primary" else "surface_container_highest"
                Box(Modifier.size(40.dp).clip(CircleShape).background(c(bg)).tap(bg), Alignment.Center) {
                    AIcon(i, null, size = 20.dp, tint = c(if (on) "on_primary" else "on_surface_variant"))
                }
            }
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c("surface_container_high")).tap("surface_container_high").padding(12.dp)) {
            Text(tl("Bildirim başlığı"), Modifier.tap("on_surface"), color = c("on_surface"))
            Text(tl("İkinci satır yazısı"), Modifier.tap("on_surface_variant"), color = c("on_surface_variant"), fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(CircleShape).background(c("primary")).tap("primary").padding(horizontal = 16.dp, vertical = 7.dp)) { Text(tl("Aç"), color = c("on_primary"), fontSize = 12.sp) }
                Box(Modifier.clip(CircleShape).background(c("secondary_container")).tap("secondary_container").padding(horizontal = 16.dp, vertical = 7.dp)) { Text(tl("Sonra"), color = c("on_secondary_container"), fontSize = 12.sp) }
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(c("tertiary_container")).tap("tertiary_container"), Alignment.Center) { AIcon("Edit", null, size = 18.dp, tint = c("on_tertiary_container")) }
            }
        }
    }
}

@Composable
fun MaterialYouScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { ctx.getSharedPreferences("aone_material_you", Context.MODE_PRIVATE) }
    var theme by remember { mutableStateOf(runCatching { MyTheme.of(JSONObject(store.getString("now", "{}")!!)) }.getOrDefault(MyTheme())) }
    var snap by remember {
        // Elle bir şey değiştirilmediyse her açılışta telefondan yeniden okunur
        val old = runCatching { Snap.of(JSONObject(store.getString("snap", "")!!)) }.getOrNull()
        val untouched = theme == MyTheme(seed = theme.seed)
        mutableStateOf((if (old == null || untouched) Snap.read(ctx) else null)?.also { store.edit().putString("snap", it.json().toString()).apply() } ?: old)
    }
    var saved by remember { mutableStateOf(runCatching { JSONArray(store.getString("saved", "[]")).let { a -> List(a.length()) { a.getJSONObject(it) } } }.getOrDefault(emptyList())) }
    val systemDark = ctx.resources.configuration.uiMode and 0x30 == 0x20
    var darkPreview by remember { mutableStateOf(systemDark) }
    var name by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var pick by remember { mutableStateOf<String?>(null) } // "seed", "second", "third" ya da ton adı
    val built = remember(theme, snap) { Built(theme, snap) }
    val walls = remember { wallpaperSeeds(ctx) }
    fun set(t: MyTheme) { theme = t; store.edit().putString("now", t.json().toString()).apply() }
    fun keep(l: List<JSONObject>) { saved = l; store.edit().putString("saved", JSONArray(l).toString()).apply() }
    fun apply() = scope.launch {
        msg = tl("Uygulanıyor…")
        val cmd = built.command()
        Root.exec(MY_RESET)
        val r = Root.exec(cmd)
        msg = tl("Uygulanan renk") + ": " + r.out.lines().last() + if (r.err.isNotBlank()) "\n" + r.err.take(200) else ""
        if (!r.out.lines().last().startsWith("0/") && r.ok) Guard.risky("true", MY_RESET)
    }

    Column(Modifier.fillMaxSize()) {
    // Önizleme üstte sabit kalır, altı kayar
    Column(Modifier.padding(horizontal = 16.dp)) {
        Mock(built, darkPreview) { pick = roleKey(it, darkPreview) }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Pill("Koyu mod", darkPreview) { darkPreview = true }
            Pill("Açık mod", !darkPreview) { darkPreview = false }
            Spacer(Modifier.weight(1f))
            Pill("Uygula", true, icon = "Check") { apply() }
            Pill("Geri al", icon = "Restore") { scope.launch { Root.exec(MY_RESET); msg = "" } }
        }
        if (msg.isNotBlank()) Text(msg, style = MonoStyle, color = NRed, maxLines = 3)
    }
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 96.dp)) {
    Label("Hazır temalar")
    NCard {
        PRESETS.forEach { (n, t) ->
            val b = remember(t) { Built(t, null) }
            Row(Modifier.fillMaxWidth().clickable { set(t) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tl(n), Modifier.weight(1f), color = if (theme == t) NRed else Cs.onSurface)
                listOf(b.shades[0][4], b.shades[1][4], b.shades[2][4], b.shades[3][11]).forEach { Spacer(Modifier.width(6.dp)); Dot(it, size = 22) { set(t) } }
            }
        }
    }

    Label("Ana renk")
    NCard {
        if (walls.isNotEmpty()) {
            Text(tl("Duvar kâğıdından"), style = Ty.bodySmall)
            PillRow { walls.forEach { w -> Dot(argb(w), theme.seed == w) { set(theme.copy(seed = w, style = theme.style.takeIf { it != "SYSTEM" } ?: "TONAL_SPOT", over = emptyMap())) } } }
            Spacer(Modifier.height(8.dp))
        }
        PillRow { BASIC.forEach { w -> Dot(argb(w), theme.seed == w) { set(theme.copy(seed = w, style = theme.style.takeIf { it != "SYSTEM" } ?: "TONAL_SPOT", over = emptyMap())) } } }
        Spacer(Modifier.height(10.dp))
        Text(tl("3 renk · RGB ile seç"), style = Ty.bodySmall)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf(Triple("seed", "Ana", if (theme.style == "SYSTEM") built.shades[0][7] else argb(theme.seed)),
                Triple("second", "İkincil", if (theme.second.isBlank()) built.shades[1][4] else argb(theme.second)),
                Triple("third", "Üçüncül", if (theme.third.isBlank()) built.shades[2][4] else argb(theme.third))).forEach { (k, n, col) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Dot(col, size = 52) { pick = k }
                    Text(tl(n), style = Ty.bodySmall)
                }
            }
        }
    }

    Label("Renkler · tek tek")
    NCard {
        Hint("Her rengi ayrı ayrı değiştir. Üstteki önizlemede bir parçaya dokunmak da aynı seçiciyi açar. Koyu ve açık mod ayrı tutulur.")
        ROLE_TOKENS.forEach { n ->
            val key = roleKey(n, darkPreview)
            Row(Modifier.fillMaxWidth().clickable { pick = key }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Dot(built.role(n, darkPreview), key in theme.over, 28) { pick = key }
                Spacer(Modifier.width(12.dp))
                Text(tl(ROLE_LABELS[n] ?: n), Modifier.weight(1f))
                Text("#" + hexOf(built.role(n, darkPreview)), style = MonoStyle, color = Cs.onSurfaceVariant)
            }
        }
    }

    Label("Stil")
    NCard {
        MY_STYLES.forEach { s ->
            val b = remember(s.id, theme.seed, snap) { runCatching { Built(MyTheme(theme.seed, s.id), snap) }.getOrNull() } ?: return@forEach
            val on = theme.style == s.id
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).border(1.dp, if (on) NRed else Color.Transparent, RoundedCornerShape(14.dp))
                .clickable {
                    if (s.id == "SYSTEM") {
                        Snap.read(ctx)?.let { snap = it; store.edit().putString("snap", it.json().toString()).apply() }
                        set(MyTheme(seed = theme.seed))
                    } else set(theme.copy(style = s.id, over = emptyMap()))
                }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(s.name)
                    Text(tl(s.desc), style = Ty.bodySmall, color = Cs.onSurfaceVariant)
                }
                Column(Modifier.width(96.dp).clip(RoundedCornerShape(8.dp))) {
                    listOf(0, 1, 2, 3).forEach { r ->
                        Row { listOf(3, 4, 6, 8, 10, 11).forEach { i -> Box(Modifier.weight(1f).height(9.dp).background(Color(b.shades[r][i]))) } }
                    }
                }
            }
        }
    }

    Label("İnce ayar")
    NCard {
        val pct: (Float) -> String = { "${(it * 100).roundToInt()}%" }
        ValueSlider("Renk doygunluğu", theme.sat, 0f..2f, fmt = pct, onChange = {}) { set(theme.copy(sat = it)) }
        ValueSlider("Arka plan doygunluğu", theme.bgSat, 0f..3f, fmt = pct, onChange = {}) { set(theme.copy(bgSat = it)) }
        ValueSlider("Arka plan açıklığı", theme.light, 0.5f..1.5f, fmt = pct, onChange = {}) { set(theme.copy(light = it)) }
        SwitchRow("Simsiyah arka plan", null, theme.black, "DarkMode") { set(theme.copy(black = it)) }
        SwitchRow("Renkli yazı tonu", null, theme.tinted, "FormatColorText") { set(theme.copy(tinted = it)) }
    }

    Label("Palet · tonu elle değiştir")
    NCard {
        Hint("Bir kareye dokun, o tonu kendin seç. Elle değiştirilenlerin ortasında nokta var.")
        ROLES.forEachIndexed { r, role ->
            Text(tl(ROLE_NAMES[r]), style = Ty.bodySmall, modifier = Modifier.padding(top = 6.dp))
            Row {
                SHADE.forEachIndexed { i, sh ->
                    val key = "${role}_$sh"
                    Box(Modifier.weight(1f).height(30.dp).background(Color(built.shades[r][i])).clickable { pick = key }, Alignment.Center) {
                        if (key in theme.over) Box(Modifier.size(6.dp).clip(CircleShape).background(if (i < 6) Color.Black else Color.White))
                    }
                }
            }
        }
        if (theme.over.isNotEmpty()) NOutlined("Elle yapılanları sıfırla", Modifier.fillMaxWidth()) { set(theme.copy(over = emptyMap())) }
    }

    Label("Kendi temaların")
    NCard {
        AField(name, { name = it.take(30) }, Modifier.fillMaxWidth(), hint = tl("Tema adı"), singleLine = true)
        NButton("Kaydet", Modifier.fillMaxWidth()) {
            if (name.isNotBlank()) { keep(saved.filter { it.optString("name") != name } + theme.json().put("name", name)); name = "" }
        }
        saved.forEach { j ->
            Row(Modifier.fillMaxWidth().clickable { set(MyTheme.of(j)) }, verticalAlignment = Alignment.CenterVertically) {
                Dot(argb(j.optString("seed", "D71921")), size = 24) { set(MyTheme.of(j)) }
                Spacer(Modifier.width(10.dp))
                Text(j.optString("name"), Modifier.weight(1f))
                AIconButton({ keep(saved - j) }) { AIcon("Close", tl("Kaldır"), tint = NRed) }
            }
        }
    }
    }
    }

    pick?.let { k ->
        val role = ROLES.indexOfFirst { k.startsWith(it) }
        val start = when {
            k.startsWith("r:") -> built.role(k.split(':')[1], k.endsWith(":dark"))
            k == "seed" -> if (theme.style == "SYSTEM") built.shades[0][7] else argb(theme.seed)
            k == "second" -> if (theme.second.isBlank()) built.shades[1][7] else argb(theme.second)
            k == "third" -> if (theme.third.isBlank()) built.shades[2][7] else argb(theme.third)
            else -> built.shades[role][SHADE.indexOf(k.substringAfterLast('_').toInt())]
        }
        val reset: (() -> Unit)? = when {
            k == "second" -> ({ set(theme.copy(second = "")); pick = null })
            k == "third" -> ({ set(theme.copy(third = "")); pick = null })
            k in theme.over -> ({ set(theme.copy(over = theme.over - k)); pick = null })
            else -> null
        }
        val title = when {
            k.startsWith("r:") -> tl(ROLE_LABELS[k.split(':')[1]] ?: "Renk")
            role >= 0 -> "${tl(ROLE_NAMES[role])} ${k.substringAfterLast('_')}"
            else -> tl("Renk")
        }
        ColorDialog(title, start, reset, { pick = null }) { hex ->
            set(when (k) {
                "seed" -> theme.copy(seed = hex, style = theme.style.takeIf { it != "SYSTEM" } ?: "TONAL_SPOT", over = emptyMap())
                "second" -> theme.copy(second = hex)
                "third" -> theme.copy(third = hex)
                else -> theme.copy(over = theme.over + (k to hex))
            })
            pick = null
        }
    }
}
