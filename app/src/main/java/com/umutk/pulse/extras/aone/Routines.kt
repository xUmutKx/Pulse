package com.umutk.pulse.extras.aone

import android.os.Build
import androidx.compose.material3.Text
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import kotlin.concurrent.thread
import kotlinx.coroutines.launch

/**
 * Routines+ karşılığı: Samsung Rutinler olmadan çalışan basit rutin motoru.
 * Tetikleyici: time(HH:MM) · app(paket) · charge(on/off) · boot. Aksiyon: kabuk komutları (makro adımları dahil).
 */
data class Routine(val id: Long, val name: String, val trigger: String, val arg: String, val steps: List<String>, val enabled: Boolean = true) {
    fun json() = JSONObject().put("id", id).put("n", name).put("t", trigger).put("a", arg).put("s", JSONArray(steps)).put("e", enabled)
    /** Makro adımlarını tek bir kabuk betiğine çevirir. */
    fun script() = steps.joinToString("; ") { s ->
        val p = s.trim().split(Regex("\\s+"))
        when (p.firstOrNull()) {
            "tap" -> "input tap ${p.getOrElse(1) { "0" }} ${p.getOrElse(2) { "0" }}"
            "swipe" -> "input swipe ${p.drop(1).joinToString(" ")}"
            "wait" -> "sleep ${(p.getOrElse(1) { "500" }.toIntOrNull() ?: 500) / 1000.0}"
            "key" -> "input keyevent ${p.getOrElse(1) { "0" }}"
            "text" -> "input text '${s.substringAfter(' ').replace("'", "")}'"
            "open" -> "monkey -p ${p.getOrElse(1) { "" }} -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1"
            else -> s
        }
    }
    companion object {
        fun parse(o: JSONObject) = Routine(o.getLong("id"), o.optString("n"), o.optString("t"), o.optString("a"),
            o.optJSONArray("s")?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty(), o.optBoolean("e", true))
    }
}

object RoutineStore {
    fun all(c: Context): List<Routine> = runCatching {
        val a = JSONArray(Rules.str(c, "routines", "[]")); (0 until a.length()).map { Routine.parse(a.getJSONObject(it)) }
    }.getOrDefault(emptyList())
    fun save(c: Context, l: List<Routine>) { Rules.setStr(c, "routines", JSONArray(l.map { it.json() }).toString()); scheduleAll(c) }
    fun run(r: Routine) = thread { Root.execBlocking(r.script()) }
    fun fire(c: Context, trigger: String, arg: String = "") =
        all(c).filter { it.enabled && it.trigger == trigger && (it.arg == arg || trigger == "boot") }.forEach { run(it) }

    fun scheduleAll(c: Context) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        all(c).forEach { r ->
            val pi = PendingIntent.getBroadcast(c, r.id.toInt(), Intent(c, AOneRoutineReceiver::class.java).putExtra("id", r.id),
                PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
            am.cancel(pi)
            if (r.enabled && r.trigger == "time") {
                val (h, m) = r.arg.split(':').map { it.toIntOrNull() ?: 0 }.let { it.getOrElse(0) { 0 } to it.getOrElse(1) { 0 } }
                val cal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0)
                    if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1) }
                if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi) else am.set(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
        }
    }
}

class AOneRoutineReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val id = i.getLongExtra("id", -1)
        RoutineStore.all(c).firstOrNull { it.id == id && it.enabled }?.let { RoutineStore.run(it) }
        RoutineStore.scheduleAll(c) // ertesi gün için yeniden kur
    }
}

val TRIGGERS = listOf("time" to "Saatte", "app" to "Uygulama açılınca", "charge" to "Şarj", "boot" to "Açılışta")

@Composable
fun RoutinesScreen() {
    val ctx = LocalContext.current
    var list by remember { mutableStateOf(RoutineStore.all(ctx)) }
    var edit by remember { mutableStateOf<Routine?>(null) }
    Sec("Rutinler") {
        Hint(tl("Routines+ karşılığı. Bir tetikleyici seç, adımları ekle: A aksiyonları, ayar komutları veya dokunma makrosu (tap x y, swipe, wait ms, key, text, open paket)."))
        NButton(tl("Yeni rutin"), Modifier.fillMaxWidth()) { edit = Routine(System.currentTimeMillis(), "", "time", "08:00", emptyList()) }
    }
    if (list.isNotEmpty()) {
        Sec("Kayıtlı") {
            list.forEach { r ->
                val trig = TRIGGERS.firstOrNull { it.first == r.trigger }?.second ?: r.trigger
                SettingRow(r.name.ifBlank { "Rutin" }, tl(trig) + (if (r.arg.isNotBlank() && r.trigger != "boot") " · ${r.arg}" else "") + " · ${r.steps.size} " + (if (L.en) "steps" else "adım"),
                    "AutoMode", onClick = { edit = r }) {
                    Row {
                        AIconButton({ RoutineStore.run(r) }) { AIcon("PlayArrow", "Run") }
                        PSwitch(r.enabled, { e -> list = list.map { if (it.id == r.id) it.copy(enabled = e) else it }; RoutineStore.save(ctx, list) })
                    }
                }
            }
        }
    }
    SamsungRoutinesSection { n -> edit = list.firstOrNull { it.name == n } ?: Routine(System.currentTimeMillis(), n, "time", "08:00", emptyList()) }
    edit?.let { r ->
        RoutineEditor(r, onSave = { nr -> list = list.filter { it.id != nr.id } + nr; RoutineStore.save(ctx, list); edit = null },
            onDelete = { list = list.filter { it.id != r.id }; RoutineStore.save(ctx, list); edit = null }, onDismiss = { edit = null })
    }
}

@Composable
fun RoutineEditor(init: Routine, onSave: (Routine) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    var r by remember { mutableStateOf(init) }
    var step by remember { mutableStateOf("") }
    WinAlert(
        onDismissRequest = onDismiss,
        title = { Text(tl("Rutin")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                AField(r.name, { r = r.copy(name = it) }, Modifier.fillMaxWidth(), hint = tl("Ad"), singleLine = true)
                Spacer(Modifier.height(10.dp))
                ChoiceRow("Tetikleyici", TRIGGERS, r.trigger, "AutoMode") { k -> r = r.copy(trigger = k, arg = when (k) { "time" -> "08:00"; "charge" -> "on"; else -> "" }) }
                Spacer(Modifier.height(6.dp))
                when (r.trigger) {
                    "time" -> AField(r.arg, { r = r.copy(arg = it) }, Modifier.fillMaxWidth(), hint = "HH:MM", singleLine = true, mono = true)
                    "app" -> AField(r.arg, { r = r.copy(arg = it.trim()) }, Modifier.fillMaxWidth(), hint = tl("Paket adı"), singleLine = true, mono = true)
                    "charge" -> ChoiceRow("Şarj", listOf("on" to (if (L.en) "Plugged in" else "Takılınca"), "off" to (if (L.en) "Unplugged" else "Çıkınca")), r.arg, "BatteryChargingFull") { r = r.copy(arg = it) }
                }
                Spacer(Modifier.height(12.dp))
                Text(tl("Adımlar"), style = Ty.labelSmall)
                r.steps.forEachIndexed { idx, s ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(boxShape(10.dp)).background(Cs.surfaceContainer).padding(8.dp)) {
                        Text("${idx + 1}. $s", style = MonoStyle, modifier = Modifier.weight(1f))
                        AIconButton({ r = r.copy(steps = r.steps.filterIndexed { j, _ -> j != idx }) }, Modifier.size(24.dp)) { AIcon("Close", null, tint = BadText) }
                    }
                }
                Spacer(Modifier.height(6.dp))
                AddRow("Hazır aksiyon ekle", ACTIONS.filter { !it.danger }.map { it.cmd to it.name } + listOf(
                    "settings put system peak_refresh_rate 60.0; settings put system min_refresh_rate 60.0" to "60 Hz",
                    "settings put system peak_refresh_rate 120.0; settings put system min_refresh_rate 120.0" to "120 Hz",
                    "settings put global low_power 1" to (if (L.en) "Power saving on" else "Güç tasarrufu aç"),
                    "cmd uimode night yes" to (if (L.en) "Dark mode" else "Koyu mod"),
                    "cmd audio set-ringer-mode SILENT" to (if (L.en) "Silent" else "Sessiz"),
                    "wait 500" to "wait 500"), iconOf = { cmdIcon(it) }) { r = r.copy(steps = r.steps + it) }
                AField(step, { step = it }, Modifier.fillMaxWidth().padding(top = 8.dp), hint = tl("Adım / komut (tap 540 1200)"), singleLine = true, mono = true, trailing = { AIconButton({ if (step.isNotBlank()) { r = r.copy(steps = r.steps + step.trim()); step = "" } }) { AIcon("Add", null) } })
            }
        },
        confirmButton = { PButton(tl("KAYDET")) { onSave(r) } },
        dismissButton = { PButton(if (L.en) "DELETE" else "SİL") { onDelete() } },
    )
}

private const val SAMSUNG_ROUTINES = "com.samsung.android.app.routines"

object RoutineCache { @Volatile var found: List<Pair<String, String>>? = null }

/** Samsung Modlar ve Rutinler veritabanından rutin adları (salt okunur). */
@Composable
fun SamsungRoutinesSection(onCopy: (String) -> Unit = {}) {
    val ctx = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var list by remember { mutableStateOf(RoutineCache.found) }
    var busy by remember { mutableStateOf(false) }
    var raw by remember { mutableStateOf(false) }
    var pick by remember { mutableStateOf<String?>(null) }
    Sec("Samsung rutinlerim") {
        Hint(tl("Telefondaki Modlar ve Rutinler kayıtlarını root ile okur. Yalnızca gösterir, değiştirmez."))
        NButton(if (busy) "Taranıyor…" else "Rutinlerimi göster", Modifier.fillMaxWidth()) {
            if (!busy) scope.launch {
                busy = true
                val rows = runCatching { scanSamsung(ctx, listOf(SAMSUNG_ROUTINES to "Routines")) }.getOrNull()
                    ?.flatMap { it.prefs }.orEmpty().filter { it.type == "db" }
                val nameRe = Regex("(?:^| · )(?:[a-z_]*name|title)=([^·]+)", RegexOption.IGNORE_CASE)
                val logs = Regex("log|history|record|stat", RegexOption.IGNORE_CASE)
                list = rows.filter { (it.file.contains("routine", true) || it.file.contains("mode", true)) && !logs.containsMatchIn(it.file.substringAfter('/')) }.mapNotNull { p ->
                    val name = if (p.key.startsWith("#")) nameRe.find(p.value)?.groupValues?.get(1)?.trim() else p.key
                    name?.takeIf { it.isNotBlank() && it != "∅" && !it.startsWith("[") && !it.startsWith("{") }?.let { it to (p.file.substringAfter('/') + " · " + p.value) }
                }.distinctBy { it.first.trim().lowercase() }
                RoutineCache.found = list
                busy = false
            }
        }
        list?.let { l ->
            Spacer(Modifier.height(8.dp))
            if (l.isEmpty()) Hint(tl("Rutin adı bulunamadı. Samsung'un veritabanı bu sürümde farklı ya da şifreli olabilir."))
            l.forEach { (n, d) -> SettingRow(n, if (raw) d else null, "AutoMode", onClick = { pick = n }) }
            if (l.isNotEmpty()) SwitchRow("Ayrıntı", null, raw) { raw = it }
        }
    }
    pick?.let { n ->
        WinAlert(onDismissRequest = { pick = null }, title = { Text(n) },
            text = { Text(tl("Samsung rutinini Samsung'un kendi ekranında değiştir, ya da A'da aynı adla yeni rutin kurup düzenle. Adımlar otomatik kopyalanmaz.")) },
            confirmButton = { PButton(tl("A'DA DÜZENLE"), danger = true) { pick = null; onCopy(n) } },
            dismissButton = { PButton(tl("SAMSUNG'DA AÇ")) {
                pick = null
                scope.launch { Root.exec("monkey -p $SAMSUNG_ROUTINES -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 || am start -a com.samsung.android.app.routines.action.SETTINGS") }
            } })
    }
}
