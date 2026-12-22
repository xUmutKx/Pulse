package com.umutk.pulse.extras.aone

import androidx.compose.material3.Text
import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private data class Check(val name: String, val ok: Boolean, val detail: String)

/** Her modülün dayandığı şeyi salt okuyarak dener. */
@Composable
fun CheckScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<Check>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }

    fun run() = scope.launch {
        busy = true; list = emptyList()
        suspend fun sh(name: String, cmd: String, good: (Res) -> Boolean = { it.ok && it.out.isNotBlank() }) {
            val r = Root.exec(cmd)
            list = list + Check(name, good(r), (r.out + " " + r.err).trim().take(160))
        }
        suspend fun bridge(name: String, vararg a: String) {
            val r = Bridge.run(*a)
            list = list + Check(name, r["ERR"] == null, (r["ERR"] ?: r["result"] ?: "").take(160))
        }
        sh("Root", "id") { "uid=0" in it.out }
        sh("İçe aktar · diğer uygulamaların verisi", Root.global("ls /data/user/0 | wc -l")) { (it.out.trim().toIntOrNull() ?: 0) > 3 }
        list = list + samsungApps(ctx).let { a -> Check("İçe aktar · modüller", a.isNotEmpty(), a.filter { p -> runCatching { ctx.packageManager.getPackageInfo(p.first, 0) }.isSuccess }.joinToString { it.second }) }
        list = list + Check("OneUIX", readOneUix() != null, "preference.json")
        sh("Display · QuickStar · ayar yazma", "settings put global aone_selftest 1 && settings get global aone_selftest; settings delete global aone_selftest >/dev/null") { it.out.startsWith("1") }
        sh("Theme · Hex · overlay", "cmd overlay list | head -3")
        sh("Sound · Camera · resetprop", "command -v resetprop")
        sh("Battery", "dumpsys battery | grep level")
        bridge("Sound · App volume (Samsung)", "sem", Bridge.SOUND, "ctx", "getMediaVolumeInterval")
        bridge("Camera Assistant", "call", Bridge.CAM, "get", "450020000", "as=${Bridge.CAM_ASSIST}")
        bridge("Thermal Guardian", "sem", Bridge.HEALTH, "new", "getThermalThrottlingDelta")
        list = list + Check("Erişilebilirlik servisi (kurallar, ses paneli)", ctx.a11yOn(), "")
        list = list + Check("LSPosed modülü", HookState.active(), "")
        busy = false
    }
    LaunchedEffect(Unit) { run() }

    NotifTest()
    NCard {
        Hint("Hiçbir şeyi değiştirmez.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NButton(if (busy) "Kontrol ediliyor…" else "Tekrar dene", Modifier.weight(1f)) { if (!busy) run() }
            NOutlined("Kopyala", Modifier.weight(1f)) {
                (ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("A",
                    "${android.os.Build.MODEL} · SDK ${android.os.Build.VERSION.SDK_INT}\n" + list.joinToString("\n") { (if (it.ok) "OK   " else "HATA ") + it.name + " · " + it.detail }))
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    NCard {
        list.forEach { c ->
            Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
                AIcon(if (c.ok) "CheckCircle" else "Cancel", null, tint = if (c.ok) OkText else BadText)
                Spacer(Modifier.width(10.dp))
                Column { Text(tl(c.name)); if (c.detail.isNotBlank()) Text(c.detail, style = MonoStyle, color = Cs.onSurfaceVariant) }
            }
        }
    }
}
