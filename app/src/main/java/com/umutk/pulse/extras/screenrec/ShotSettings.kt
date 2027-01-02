package com.umutk.pulse.extras.screenrec

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.extras.cts.ShotBar
import com.umutk.pulse.extras.cts.ShotTakeover
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Screenshots: Pulse's toolbar after a capture (preview, long capture, edit, share, delete), its capture effect, and, with root,
 * Pulse's toolbar in place of Samsung's (reversible: Samsung's switches are put back as they were).
 */
@Composable
fun ShotSettings(appIcon: Boolean = true) {
    val ctx = LocalContext.current
    val sp = remember { ctx.getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE) }
    var bar by remember { mutableStateOf(ShotBar.enabled(ctx)) }
    var fx by remember { mutableStateOf(ShotBar.effect(ctx)) }
    var shareDel by remember { mutableStateOf(ShotBar.shareDeletes(ctx)) }
    var take by remember { mutableStateOf(ShotTakeover.on(ctx)) }
    var note by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth()) {
        if (appIcon) com.umutk.pulse.AppIconRow()
        Line("screenshot", tr("Screenshot toolbar", "Ekran görüntüsü çubuğu"), null, bar) { bar = it; sp.edit().putBoolean(ShotBar.PREF, it).apply() }
        Line("flash", tr("Capture effect", "Yakalama efekti"), null, fx) { fx = it; sp.edit().putBoolean(ShotBar.EFFECT, it).apply() }
        Line("delete", tr("Delete after sharing", "Paylaştıktan sonra sil"), null, shareDel) { shareDel = it; sp.edit().putBoolean(ShotBar.SHARE_DEL, it).apply() }
        // without root: Samsung's own toolbar is switched off in its screenshot settings, then Pulse's takes its place
        if (bar && !take && ShotBar.samsungCapture(ctx)) Row(Modifier.fillMaxWidth().clickable { openSamsungShotSettings(ctx) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("settings", T.text, 22.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Samsung's toolbar after capturing", "Samsung'un yakalama sonrası araç çubuğu"), color = T.text, fontSize = 15.sp)
                Text(tr("Off, so the two do not stack", "Kapalı olsun, ikisi üst üste binmesin"), color = T.sub, fontSize = 12.sp)
            }
        }
        Line("phone", tr("In place of Samsung's toolbar (root)", "Samsung'un çubuğunun yerine (root)"),
            note.ifEmpty { if (take) tr("Turn off before removing Pulse", "Pulse'u kaldırmadan önce kapat") else null }, take) { v ->
            if (working) return@Line
            working = true
            scope.launch {
                val r = withContext(Dispatchers.IO) { ShotTakeover.set(ctx, v) }
                working = false
                note = r.note.orEmpty()
                if (r.ok) { take = v; bar = ShotBar.enabled(ctx) }
            }
        }
    }
}

/** Samsung's "Screenshots and screen recordings" page has no public action: the settings search finds it, else the settings open. */
private fun openSamsungShotSettings(c: android.content.Context) {
    val tries = listOf(
        android.content.Intent("android.settings.APP_SEARCH_SETTINGS").putExtra("query", "Screenshot toolbar"),
        android.content.Intent(android.provider.Settings.ACTION_SETTINGS),
    )
    for (i in tries) if (runCatching { c.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
}

@Composable
private fun Line(icon: String, title: String, sub: String?, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, T.text, 22.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = T.text, fontSize = 15.sp)
            if (!sub.isNullOrEmpty()) Text(sub, color = T.sub, fontSize = 12.sp)
        }
        PSwitch(on, onChange)
    }
}
