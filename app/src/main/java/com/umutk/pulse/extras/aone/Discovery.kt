package com.umutk.pulse.extras.aone

import androidx.compose.material3.Text
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val MODULE_PKG = Regex(
    "goodlock|qstuner|notilus|notistar|lockstar|clockface|multistar|navillera|navstar|homestar|pentastic|keyscafe|soundassistant|" +
        "themedesigner|themestar|themepark|wonderland|sidegesturepad|onehand|goodcatch|nicecatch|captureplugin|niceshot|routineplus|" +
        "galaxyregistry|displayassistant|cameraassistant|guardian|appbooster|edgetouch|edgelighting|dropship|hexnext|hexinstaller|oneuix"
)
private val MODULE_LABEL = Regex(
    "^(good lock|quickstar|notistar|lockstar|clockface|multistar|navstar|home up|pentastic|keys ?cafe|sound assistant|theme park|" +
        "wonderland|one hand operation.*|nice ?catch|nice ?shot|routines\\+|registar|display assistant|camera assistant|.*guardian|" +
        "good guardians|galaxy app booster|edge (lighting|touch).*|dropship|hex.*(themer|installer).*)$", RegexOption.IGNORE_CASE
)

/** Telefonda kurulu bütün Good Lock / tema modülleri: sabit liste + paket ya da uygulama adından bulunanlar. */
fun samsungApps(ctx: Context): List<Pair<String, String>> {
    val pm = ctx.packageManager
    val found = pm.getInstalledApplications(0).mapNotNull { a ->
        if (a.packageName == ctx.packageName) return@mapNotNull null
        val label = a.loadLabel(pm).toString()
        val known = SAMSUNG_PKGS.firstOrNull { it.first == a.packageName }
        // Theme Park'ın ürettiği tema paketleri modül değil
        if (known != null || ((MODULE_PKG.containsMatchIn(a.packageName) || MODULE_LABEL.matches(label.trim())) && ".theme." !in a.packageName))
            a.packageName to (known?.second ?: label) else null
    }
    return found.sortedBy { it.second.lowercase() }.ifEmpty { SAMSUNG_PKGS }
}

data class ThemePkg(val pkg: String, val label: String, val active: String?)

private val THEME_KEYS = listOf(
    "current_sec_active_themepackage" to "Aktif tema", "current_sec_appicon_theme_package" to "Aktif ikon paketi",
    "current_sec_aod_theme_package" to "AOD teması",
)

fun themePackages(ctx: Context): List<ThemePkg> {
    val pm = ctx.packageManager
    val active = THEME_KEYS.mapNotNull { (k, n) -> ctx.readSetting(Ns.SYSTEM, k)?.takeIf { it.isNotBlank() && it != "null" }?.let { it to n } }.toMap()
    val launcherPacks = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME", "com.gau.go.launcherex.theme")
        .flatMap { pm.queryIntentActivities(android.content.Intent(it), 0) }.map { it.activityInfo.packageName }
    val samsung = pm.getInstalledApplications(PackageManager.GET_META_DATA).filter { a ->
        val p = a.packageName
        (p.startsWith("com.samsung.themedesigner.") || p.startsWith("com.samsung.android.themedesigner.") || ".theme." in p || p.startsWith("com.hex")) &&
            (a.flags and ApplicationInfo.FLAG_SYSTEM) == 0 && MODULE_PKG.find(p)?.value != "themedesigner"
    }.map { it.packageName }
    return (active.keys + launcherPacks + samsung).distinct().map { p ->
        val label = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(p, 0)).toString() }.getOrDefault(p)
        ThemePkg(p, label, active[p])
    }.sortedByDescending { it.active != null }
}

/** Paketin APK'sındaki resimler (ikon paketinin içindekiler). */
fun packImages(ctx: Context, pkg: String): List<ImageBitmap> = runCatching {
    val ai = ctx.packageManager.getApplicationInfo(pkg, 0)
    val out = mutableListOf<ImageBitmap>()
    for (apk in listOf(ai.sourceDir) + (ai.splitSourceDirs ?: emptyArray())) java.util.zip.ZipFile(apk).use { zip ->
        for (e in zip.entries()) {
            if (out.size >= 48) break
            val n = e.name
            if (!n.startsWith("res/") && !n.startsWith("assets/")) continue
            if (!(n.endsWith(".png") || n.endsWith(".webp")) || n.endsWith(".9.png")) continue
            val b: Bitmap = zip.getInputStream(e).use { BitmapFactory.decodeStream(it) } ?: continue
            // yalnızca ikon boyutunda kareye yakın olanlar
            if (b.width in 48..600 && b.height * 10 in b.width * 8..b.width * 12) out += Bitmap.createScaledBitmap(b, minOf(b.width, 256), minOf(b.height, 256), true).asImageBitmap()
        }
    }
    out
}.getOrDefault(emptyList())

@Composable
private fun Grid(images: List<Pair<ImageBitmap, String?>>, mark: Set<Int> = emptySet(), onTap: ((Int) -> Unit)? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        images.chunked(6).forEachIndexed { r, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEachIndexed { c, (img, name) ->
                    val idx = r * 6 + c
                    Column(Modifier.weight(1f).then(if (onTap != null) Modifier.clickable { onTap(idx) } else Modifier), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box { Image(img, name, Modifier.size(42.dp)); if (idx in mark) Box(Modifier.size(8.dp).align(Alignment.TopEnd).background(Hot, CircleShape)) }
                        if (name != null) Text(name, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Uygulanan tema / ikon paketi, kurulu paketler ve telefondaki ikonların şu anki hali. */
@Composable
fun ThemeInventory() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var packs by remember { mutableStateOf<List<ThemePkg>?>(null) }
    var icons by remember { mutableStateOf<List<Pair<ImageBitmap, String?>>?>(null) }
    var iconPkgs by remember { mutableStateOf<List<String>>(emptyList()) }
    var edit by remember { mutableStateOf<Pair<String, String>?>(null) }
    var overs by remember { mutableStateOf(IconStore.list(ctx).keys) }
    var capMsg by remember { mutableStateOf("") }
    var open by remember { mutableStateOf<String?>(null) }
    var inside by remember { mutableStateOf<List<ImageBitmap>?>(null) }
    fun loadIcons() = scope.launch {
        val apps = AppCache.load(ctx)
        val rows = withContext(Dispatchers.IO) {
            apps.mapNotNull { a -> runCatching { Triple(ctx.packageManager.getApplicationIcon(a.pkg).toBitmap(128, 128).asImageBitmap(), a.label as String?, a.pkg) }.getOrNull() }
        }
        iconPkgs = rows.map { it.third }
        icons = rows.map { it.first to it.second }
    }
    LaunchedEffect(Unit) { packs = withContext(Dispatchers.IO) { themePackages(ctx) } }

    Sec("Tema ve ikon paketim") {
        val l = packs
        if (l == null) Hint("Kontrol ediliyor…")
        else if (l.isEmpty()) Hint("Kurulu tema ya da ikon paketi bulunamadı.")
        l?.forEach { p ->
            SettingRow(p.label, p.active?.let { tl(it) } ?: p.pkg, if (p.active != null) "CheckCircle" else "Palette", onClick = {
                open = if (open == p.pkg) null else p.pkg
                inside = null
                if (open != null) scope.launch { inside = withContext(Dispatchers.IO) { packImages(ctx, p.pkg) } }
            })
            if (open == p.pkg) {
                val img = inside
                if (img == null) Hint("Kontrol ediliyor…") else if (img.isEmpty()) Hint("Bu pakette gösterilebilir ikon yok.")
                else {
                    Grid(img.map { it to null }) { i -> PackPick.pending = img[i]; capMsg = tl("Seçildi"); if (icons == null) loadIcons() }
                }
            }
        }
        NOutlined(if (icons == null) "İkonlarımın şu anki halini göster" else "Gizle", Modifier.fillMaxWidth()) {
            if (icons != null) icons = null else loadIcons()
        }
        if (icons != null) {
            Spacer(Modifier.height(6.dp))
            NOutlined("Şu anki (temalı) ikonları A'ya al", Modifier.fillMaxWidth()) {
                scope.launch {
                    capMsg = tl("Alınıyor…")
                    val n = withContext(Dispatchers.IO) {
                        var k = 0
                        val have = IconStore.list(ctx).keys
                        iconPkgs.forEach { p -> if (p !in have) runCatching {
                            IconStore.saveBitmap(ctx, p, ctx.packageManager.getApplicationIcon(p).toBitmap(192, 192), "none"); k++ } }
                        k
                    }
                    overs = IconStore.list(ctx).keys
                    IconStore.refreshLauncher()
                    capMsg = tl("A'ya alındı: ") + n + tl(" ikon. Samsung ikon paketini silsen de bunlar kalır.")
                }
            }
            if (overs.isNotEmpty()) NOutlined(tl("A'nın tüm ikon değişikliklerini sıfırla") + " (${overs.size})", Modifier.fillMaxWidth()) {
                IconStore.clearAll(ctx); overs = emptySet(); scope.launch { IconStore.refreshLauncher() }
            }
            if (capMsg.isNotBlank()) Text(capMsg, style = MonoStyle, color = HotText)
        }
        icons?.let { l ->
            Spacer(Modifier.height(8.dp))
            val marks = l.indices.filter { iconPkgs.getOrNull(it) in overs }.toSet()
            Grid(l, marks) { i -> iconPkgs.getOrNull(i)?.let { edit = it to (l[i].second ?: it) } }
        }
        edit?.let { (p, n) -> IconEditDialog(p, n, { edit = null }, { overs = IconStore.list(ctx).keys }) }
    }
}
