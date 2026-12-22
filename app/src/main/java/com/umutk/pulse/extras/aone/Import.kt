package com.umutk.pulse.extras.aone

import androidx.compose.material3.Text
import com.umutk.pulse.PButton
import com.umutk.pulse.WinAlert
import android.util.Xml
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader

/** Good Lock ailesi paketleri. */
val SAMSUNG_PKGS = listOf(
    "com.samsung.android.goodlock" to "Good Lock",
    "com.samsung.android.qstuner" to "QuickStar",
    "com.samsung.android.displayassistant" to "Display Assistant",
    "com.samsung.android.soundassistant" to "Sound Assistant",
    "com.samsung.android.app.cameraassistant" to "Camera Assistant",
    "com.samsung.android.app.galaxyregistry" to "RegiStar",
    "com.samsung.android.themedesigner" to "Theme Park",
    "com.samsung.android.app.homestar" to "Home Up",
    "com.hexnext.themer" to "Hex One Themer",
)

data class Pref(val file: String, val key: String, val type: String, val value: String)
data class AppPrefs(val pkg: String, val name: String, val installed: Boolean, val prefs: List<Pref>, val files: Int = 0)

/** Samsung anahtar adı → A'daki karşılığı (anahtar adında geçen kelimeye göre eşleşir). */
data class MapRule(val match: Regex, val build: (Pref) -> String?)

val MAP_RULES = listOf(
    MapRule(Regex("(clock|time).*second|second.*clock", RegexOption.IGNORE_CASE)) { p -> b(p)?.let { put(Ns.SECURE, "clock_seconds", it) } },
    MapRule(Regex("battery.*(percent|percentage)", RegexOption.IGNORE_CASE)) { p -> b(p)?.let { put(Ns.SYSTEM, "status_bar_show_battery_percent", it) + "; " + put(Ns.SYSTEM, "display_battery_percentage", it) } },
    MapRule(Regex("(network|net).*speed", RegexOption.IGNORE_CASE)) { p -> b(p)?.let { put(Ns.SYSTEM, "show_network_speed", it) } },
    MapRule(Regex("(media_)?vol(ume)?_?step", RegexOption.IGNORE_CASE)) { p ->
        p.value.toIntOrNull()?.takeIf { it in 5..150 }?.let { Root.prop("ro.config.media_vol_steps", "$it") }
    },
    MapRule(Regex("shutter.*sound|camera.*sound", RegexOption.IGNORE_CASE)) { p -> b(p)?.let { put(Ns.SYSTEM, "csc_pref_camera_forced_shuttersound_key", it) } },
    MapRule(Regex("mono", RegexOption.IGNORE_CASE)) { p -> b(p)?.let { put(Ns.SYSTEM, "master_mono", it) } },
    MapRule(Regex("icon_blacklist|hidden_icons", RegexOption.IGNORE_CASE)) { p -> if (p.type == "string" && p.value.isNotBlank()) put(Ns.SECURE, "icon_blacklist", p.value) else null },
)

private fun b(p: Pref): String? = when {
    p.type == "boolean" -> if (p.value == "true") "1" else "0"
    p.type == "int" && (p.value == "0" || p.value == "1") -> p.value
    else -> null
}

fun parsePrefs(file: String, xml: String): List<Pref> {
    val out = mutableListOf<Pref>()
    try {
        val xp = Xml.newPullParser()
        xp.setInput(StringReader(xml))
        var ev = xp.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG && xp.name != "map") {
                val type = xp.name
                val name = xp.getAttributeValue(null, "name") ?: ""
                val value = when (type) {
                    "string" -> xp.nextText()
                    "set" -> buildList {
                        while (xp.next() != XmlPullParser.END_TAG || xp.name != "set") {
                            if (xp.eventType == XmlPullParser.START_TAG && xp.name == "string") add(xp.nextText())
                        }
                    }.joinToString(",")
                    else -> xp.getAttributeValue(null, "value") ?: ""
                }
                if (name.isNotEmpty()) out += Pref(file, name, type, value)
            }
            ev = xp.next()
        }
    } catch (_: Exception) {}
    return out
}

private const val BK = "/data/media/0/A/samsung"

fun samsungBackup(apps: List<Pair<String, String>>) = Root.global("mkdir -p $BK; " + apps.joinToString("; ") { (p, _) ->
    "[ -d /data/data/$p ] && { mkdir -p $BK/$p; cp -rf /data/data/$p/shared_prefs /data/data/$p/databases /data/data/$p/files $BK/$p/ 2>/dev/null; }"
} + "; true")

/** Yedekte ne varsa geri yükler. */
val SAMSUNG_RESTORE get() = Root.global("for d in $BK/*; do p=\$(basename \$d); [ -d \$d ] && [ -d /data/data/\$p ] || continue; " +
    "am force-stop \$p; u=\$(stat -c %u /data/data/\$p); cp -rf \$d/* /data/data/\$p/; chown -R \$u:\$u /data/data/\$p; restorecon -R /data/data/\$p; done; true")

@Volatile var scanLog = ""

object ImportCache { @Volatile var data: List<AppPrefs>? = null }

/** Root dosyaları stdout'a base64 olarak akıtır; SELinux yüzünden uygulama kopyaları okuyamıyordu. */
suspend fun scanSamsung(ctx: android.content.Context, list: List<Pair<String, String>>? = null): List<AppPrefs> {
    val apps = list ?: kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { samsungApps(ctx) }
    val pkgs = apps.joinToString(" ") { it.first }
    // yalnızca ayar tutan yerler: shared_prefs, databases, files/datastore ve json dosyaları
    val script = (
        "for p in $pkgs; do pm path §p >/dev/null 2>&1 || continue; echo \"@@I §p\"; " +
        "for b in /data/user/0/§p /data/user_de/0/§p; do [ -d §b ] || continue; " +
        "for s in shared_prefs databases files no_backup; do [ -d §b/§s ] || continue; " +
        "find §b/§s -type f -size -3000k \\( -path '*/shared_prefs/*' -o -path '*/databases/*' -o -name '*.preferences_pb' -o -name '*.json' -o -path '*/files/*.xml' \\) 2>/dev/null | head -200 | " +
        "while read f; do echo \"@@F §p §f\"; base64 -w0 \"§f\" 2>/dev/null; echo; done; " +
        "done; done; done; true"
    ).replace('§', '$')
    val inst = mutableSetOf<String>()
    val prefs = HashMap<String, MutableList<Pref>>()
    val seen = HashSet<String>()
    val fileCount = HashMap<String, Int>()
    val tmp = java.io.File(ctx.cacheDir, "aone_sg").also { it.deleteRecursively(); it.mkdirs() }
    var cur: Triple<String, String, String>? = null
    fun handle(line: String) {
        val c = cur
        when {
            line.startsWith("@@I ") -> inst += line.substring(4).trim()
            line.startsWith("@@F ") -> {
                val parts = line.substring(4).split(' ', limit = 2)
                val pkg = parts[0]; val path = parts.getOrElse(1) { "" }
                cur = Triple(pkg, if ("/user_de/" in path) "de" else "ce", path.substringAfter("/$pkg/"))
            }
            c != null -> {
                val (pkg, kind, rel) = c; cur = null
                if (!seen.add("$pkg|$kind|$rel")) return
                fileCount[pkg] = (fileCount[pkg] ?: 0) + 1
                runCatching {
                    val bytes = android.util.Base64.decode(line.trim(), android.util.Base64.DEFAULT)
                    val name = rel.substringAfterLast('/')
                    val list = prefs.getOrPut(pkg) { mutableListOf() }
                    val isDb = rel.startsWith("databases/") && bytes.size > 16 && String(bytes, 0, 15, Charsets.ISO_8859_1) == "SQLite format 3"
                    when {
                        rel.startsWith("shared_prefs/") && name.endsWith(".xml") -> list += parsePrefs(name, String(bytes))
                        name.endsWith(".preferences_pb") -> list += parseDataStore(name, bytes)
                        isDb || name.endsWith("-wal") || name.endsWith("-shm") -> {
                            val d = java.io.File(tmp, "$pkg/$kind").also { it.mkdirs() }
                            java.io.File(d, name).writeBytes(bytes)
                        }
                        name.endsWith(".json") -> list += Pref(name, name, "json", String(bytes).take(400))
                    }
                }
            }
        }
    }
    var err = Root.lines(Root.global(script), ::handle)
    // genel alandan hiçbir şey gelmediyse normal su ile bir daha dene
    if (fileCount.isEmpty()) { cur = null; err = Root.lines(script, ::handle) }
    scanLog = if (fileCount.isNotEmpty()) "" else {
        val diag = Root.exec(Root.global("id; ls /data/user/0 | wc -l; ls /data/user/0/${apps.first().first} 2>&1 | head -5"))
        "kurulu: ${inst.size} · dosya: 0 · $err\n" + (diag.out + " " + diag.err).take(300)
    }
    return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        // DB'leri tüm WAL dosyaları yazıldıktan sonra aç
        tmp.walkTopDown().filter { it.isFile && !it.name.endsWith("-wal") && !it.name.endsWith("-shm") }.forEach { f ->
            val pkg = f.relativeTo(tmp).path.substringBefore('/')
            runCatching { prefs.getOrPut(pkg) { mutableListOf() } += parseDb(f) }
        }
        tmp.deleteRecursively()
        apps.map { (pkg, name) -> AppPrefs(pkg, name, pkg in inst, prefs[pkg].orEmpty(), fileCount[pkg] ?: 0) }
    }
}

/** androidx DataStore Preferences (protobuf) okuyucu. */
fun parseDataStore(file: String, b: ByteArray): List<Pref> {
    val out = mutableListOf<Pref>()
    var i = 0
    fun varint(): Long { var r = 0L; var sh = 0; while (true) { val x = b[i++].toInt() and 0xff; r = r or ((x and 0x7f).toLong() shl sh); if (x < 0x80) return r; sh += 7 } }
    while (i < b.size) {
        val tag = varint().toInt()
        if (tag shr 3 != 1 || tag and 7 != 2) break
        val end = i + varint().toInt()
        var key = ""; var type = "?"; var value = ""
        while (i < end) {
            val t = varint().toInt()
            when {
                t shr 3 == 1 -> { val n = varint().toInt(); key = String(b, i, n); i += n }
                t shr 3 == 2 -> {
                    val vEnd = i + varint().toInt()
                    if (i < vEnd) {
                        val vt = varint().toInt()
                        when (vt shr 3) {
                            1 -> { type = "boolean"; value = (varint() != 0L).toString() }
                            2 -> { type = "float"; value = java.nio.ByteBuffer.wrap(b, i, 4).order(java.nio.ByteOrder.LITTLE_ENDIAN).float.toString(); i += 4 }
                            3 -> { type = "int"; value = varint().toInt().toString() }
                            4 -> { type = "long"; value = varint().toString() }
                            5 -> { type = "string"; val n = varint().toInt(); value = String(b, i, n); i += n }
                            7 -> { type = "double"; value = java.nio.ByteBuffer.wrap(b, i, 8).order(java.nio.ByteOrder.LITTLE_ENDIAN).double.toString(); i += 8 }
                            else -> { type = "set"; value = "…" }
                        }
                    }
                    i = vEnd
                }
                else -> { i = end }
            }
        }
        i = end
        if (key.isNotEmpty()) out += Pref(file, key, type, value)
    }
    return out
}

/** SQLite: anahtar/değer tabloları satır satır, diğerleri özet olarak. */
fun parseDb(f: java.io.File): List<Pref> {
    val out = mutableListOf<Pref>()
    val db = android.database.sqlite.SQLiteDatabase.openDatabase(f.path, null, android.database.sqlite.SQLiteDatabase.OPEN_READWRITE)
    db.use {
        val tables = mutableListOf<String>()
        it.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c -> while (c.moveToNext()) tables += c.getString(0) }
        tables.filter { t -> t !in setOf("android_metadata", "sqlite_sequence", "room_master_table") }.forEach { t ->
            it.rawQuery("SELECT * FROM `$t` LIMIT 300", null).use { c ->
                val cols = c.columnNames.map { n -> n.lowercase() }
                val k = cols.indexOfFirst { n -> n in setOf("key", "name", "setting", "package_name", "pkg", "title") }
                val v = cols.indexOfFirst { n -> n in setOf("value", "val", "enabled", "state", "data", "mode") }
                var row = 0
                while (c.moveToNext()) {
                    if (k >= 0 && v >= 0) out += Pref("${f.name}/$t", runCatching { c.getString(k) }.getOrNull() ?: "#$row", "db", runCatching { c.getString(v) }.getOrNull() ?: "")
                    else out += Pref("${f.name}/$t", "#$row", "db", (0 until c.columnCount).joinToString(" · ") { ci -> "${c.columnNames[ci]}=" + (runCatching { c.getString(ci) }.getOrNull() ?: "∅").take(40) })
                    row++
                }
            }
        }
    }
    return out
}

@Composable
fun ImportScreen() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val su = rememberSu()
    val ask = rememberAsk()
    val scope = rememberCoroutineScope()
    var data by remember { mutableStateOf(ImportCache.data) }
    var busy by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<String?>(null) }
    var report by remember { mutableStateOf("") }
    var q by remember { mutableStateOf("") }
    var onlyOn by remember { mutableStateOf(false) }
    var uix by remember { mutableStateOf<List<UixItem>?>(null) }
    var uixMsg by remember { mutableStateOf("") }
    var popup by remember { mutableStateOf(false) }

    fun scan() = scope.launch { busy = true; data = runCatching { scanSamsung(ctx) }.onFailure { scanLog = "${it.javaClass.simpleName}: ${it.message}" }.getOrNull(); ImportCache.data = data; report = scanLog; busy = false }

    val mapped = remember(data) {
        data.orEmpty().flatMap { a -> a.prefs.mapNotNull { p -> MAP_RULES.firstOrNull { it.match.containsMatchIn(p.key) }?.build?.invoke(p)?.let { a.name to (p to it) } } }
    }

    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptList("import"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp)) {
        item {
            HiddenNow()
            ThemeInventory()
            Sec("OneUIX → A") {
                Hint("OneUIX'te açık olan ayarları okur ve A'da aynılarını açar.")
                NButton("OneUIX'te açık olanları göster", Modifier.fillMaxWidth()) {
                    scope.launch {
                        uix = readOneUix()?.let { runCatching { parseOneUix(it) }.getOrNull() }
                        uixMsg = if (uix == null) tl("OneUIX ayar dosyası bulunamadı. OneUIX yüklü mü, root izni var mı?") else ""
                        popup = uix != null
                    }
                }
                if (uixMsg.isNotBlank()) Text(uixMsg, style = MonoStyle, color = BadText)
            }
            val found = uix
            if (popup && found != null) OneUixDialog(found, onDismiss = { popup = false }) {
                popup = false
                scope.launch {
                    applyOneUix(ctx.hookPrefs(), found)
                    val off = turnOffInOneUix(found.mapNotNull { it.key }.toSet())
                    uixMsg = if (off > 0) tl("Aktarıldı ve OneUIX'te kapatıldı. One UI'ı yenile.") + " ($off)"
                    else tl("Aktarıldı. Çakışmaması için LSPosed'da OneUIX'i kapat, sonra yeniden başlat.")
                }
            }
            RetireCard()
            SysIconCard()
            Sec(tl("Samsung → A")) {
                Text(tl("Good Lock modüllerinin kayıtlı ayarlarını root ile okur: hangi seçenek açık, hangisi kapalı. Yedekler, A'da karşılığı olanları otomatik uygular."),
                    style = Ty.bodySmall, color = Cs.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                NButton(if (busy) tl("Taranıyor…") else tl("Ayarları tara"), Modifier.fillMaxWidth()) { if (!busy) scan() }
                if (data != null) {
                    Spacer(Modifier.height(8.dp))
                    NOutlined(tl("Hepsini yedekle → /sdcard/A/samsung"), Modifier.fillMaxWidth()) {
                        su(fullBackupScript(data.orEmpty().filter { it.installed }.map { it.pkg }))
                    }
                    Spacer(Modifier.height(6.dp))
                    NButton((if (L.en) "Apply to A" else "A'ya aktar") + " (${mapped.size})", Modifier.fillMaxWidth()) {
                        if (mapped.isNotEmpty()) {
                            ask(if (L.en) "Apply to A" else "A'ya aktar", mapped.joinToString("\n") { (app, pc) -> "$app · ${pc.first.key} = ${pc.first.value}" }) { su(mapped.joinToString("; ") { it.second.second }) }
                            report = mapped.joinToString("\n") { (app, pc) -> "$app · ${pc.first.key} = ${pc.first.value}" }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    NOutlined("Yedeği Samsung uygulamasına geri yükle", Modifier.fillMaxWidth()) {
                        ask("Samsung yedeği", "Samsung uygulamalarının şu anki ayarları yedektekilerle değiştirilir. Devam?") { su(SAMSUNG_RESTORE) }
                    }
                }
                if (data != null) {
                    AField(q, { q = it }, Modifier.fillMaxWidth().padding(top = 8.dp), hint = tl("Ayarlarda ara…"), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    SwitchRow("Açık olanlar", null, onlyOn, "FactCheck") { onlyOn = it }
                }
                if (report.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(report, style = MonoStyle, color = Cs.onSurfaceVariant)
                }
            }
        }
        data?.forEach { a ->
            item(key = a.pkg) {
                val on = a.prefs.count { it.type == "boolean" && it.value == "true" }
                val off = a.prefs.count { it.type == "boolean" && it.value == "false" }
                Row(
                    Modifier.fillMaxWidth().padding(top = 10.dp).clip(boxShape(18.dp))
                        .background(Cs.surfaceContainer)
                        .clickable { open = if (open == a.pkg) null else a.pkg }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(a.name)
                        Text(if (!a.installed) tl("yüklü değil") else (if (L.en) "${a.prefs.size} entries · $on on · $off off · ${a.files} files" else "${a.prefs.size} kayıt · $on açık · $off kapalı · ${a.files} dosya"),
                            fontSize = 11.sp, color = if (a.installed) Cs.onSurfaceVariant else BadText)
                    }
                    AIcon(if (open == a.pkg) "ExpandLess" else "ExpandMore", null, tint = Cs.onSurfaceVariant, size = 20.dp)
                }
            }
            if (open == a.pkg) items(a.prefs.filter { (q.isBlank() || it.key.contains(q, true)) && (!onlyOn || it.value == "true" || it.value == "1") }) { p ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(p.key, style = MonoStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(p.file, fontSize = 10.sp, color = Cs.onSurfaceVariant)
                    }
                    val v = when {
                        p.type == "boolean" && p.value == "true" -> tl("AÇIK")
                        p.type == "boolean" -> tl("KAPALI")
                        else -> p.value.take(24)
                    }
                    Text(v, fontSize = 12.sp, color = if (v == tl("AÇIK")) HotText else Cs.onSurface)
                }
            }
        }
    }
}

/** OneUIX'te açık olanlar: gruplu, simgeli açılır pencere. */
@Composable
fun OneUixDialog(list: List<UixItem>, onDismiss: () -> Unit, onApply: () -> Unit) {
    val groups = remember(list) {
        val known = HOOK_GROUPS.map { (g, hooks) -> g to list.mapNotNull { i -> hooks.firstOrNull { it.key == i.key }?.let { i to it.icon } } }
        val rest = list.filter { i -> known.none { g -> g.second.any { it.first === i } } }.map { it to iconFor(it.key ?: "notification") }
        (known + ("Diğer" to rest)).filter { it.second.isNotEmpty() }
    }
    WinAlert(
        onDismissRequest = onDismiss,
        title = { Text("OneUIX · ${list.size}") },
        text = {
            LazyColumn(Modifier.heightIn(max = 460.dp)) {
                if (list.isEmpty()) item { Hint("Açık ayar yok.") }
                groups.forEach { (g, rows) ->
                    item { Label(g) }
                    items(rows) { (i, icon) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(icon, 32, OnHot, Hot)
                            Spacer(Modifier.width(10.dp))
                            Text(tl(i.title), style = Ty.bodyMedium)
                        }
                    }
                }
                if (list.any { it.key == null }) item { Hint("Toplu gruplama kapatma aktarılmaz: “Bildirim grupları” modülünden uygulama uygulama seç.") }
            }
        },
        confirmButton = { if (list.any { it.key != null }) PButton(tl("AKTAR + ONEUIX'TE KAPAT")) { onApply() } },
        dismissButton = { PButton(tl("KAPAT")) { onDismiss() } },
    )
}

/** icon_blacklist içinde QuickStar'ın kendi adlarıyla tuttukları. */
private val QS_NAMES = mapOf(
    "slimindicator_home_carrier" to "Operatör adı · ana ekran", "slimindicator_lock_carrier" to "Operatör adı · kilit ekranı",
    "slimindicator_panel_carrier" to "Operatör adı · panel", "ims_volte" to "VoLTE · SIM 1", "ims_volte2" to "VoLTE · SIM 2",
    "right_clock_position" to "Saat sağda (QuickStar)", "slimindicator_show_seconds" to "Saniyeli saat (QuickStar)",
    "performance_profile" to "Performans modu",
)

/** Telefonda şu an gizli olanlar; Samsung dosyalarından değil, doğrudan sistem ayarından okunur. */
@Composable
fun HiddenNow() {
    val scope = rememberCoroutineScope()
    var icons by remember { mutableStateOf<List<String>?>(null) }
    var bars by remember { mutableStateOf("") }
    var ask by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        fun clean(s: String) = s.takeIf { it != "null" }.orEmpty()
        icons = clean(Root.exec("settings get secure icon_blacklist").out).split(',').filter { it.isNotBlank() }
        bars = clean(Root.exec("settings get global policy_control").out)
    }
    fun name(s: String) = tl(SB_ICONS.firstOrNull { it.first == s }?.second ?: QS_NAMES[s] ?: s)
    Sec("Şu an gizli olanlar") {
        val l = icons
        if (l == null) Hint("Kontrol ediliyor…")
        else {
            if (l.isEmpty() && bars.isBlank()) Hint("Gizlenmiş durum çubuğu ikonu yok.")
            l.forEach { s -> SettingRow(name(s), null, iconFor(s)) { AIconButton({ ask = s }) { AIcon("Visibility", tl("Göster")) } } }
            if (bars.isNotBlank()) SettingRow("Gezinme / durum çubuğu", bars, "Fullscreen")
        }
    }
    ask?.let { s ->
        Confirm(name(s), "Listeden çıkarılsın mı?", onYes = {
            val rest = icons.orEmpty() - s
            icons = rest
            scope.launch { Root.exec(if (rest.isEmpty()) del(Ns.SECURE, "icon_blacklist") else put(Ns.SECURE, "icon_blacklist", rest.joinToString(","))) }
        }, onDismiss = { ask = null })
    }
}
