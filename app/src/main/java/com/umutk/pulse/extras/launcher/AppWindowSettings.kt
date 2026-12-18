package com.umutk.pulse.extras.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.tr

/** The settings of the phone's apps in the look's windows (the desktop page of the launcher's settings, Windows and Linux looks). */
@Composable
internal fun AppWindowSettings() {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { AppWinPrefs.load(ctx) }
    fun save(restart: Boolean = false) {
        AppWinPrefs.save(ctx)
        if (restart) { AppWindows.stop(); if (AppWinPrefs.on) AppWindows.start(ctx, LauncherPrefs.look) }
    }
    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("apps", T.text, 22.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Phone apps in the look's windows (root / Shizuku)", "Telefon uygulamaları temanın pencerelerinde (root / Shizuku)"), color = T.text, fontSize = 15.sp)
                Text(AppWindows.stateText(), color = T.sub, fontSize = 12.sp)
            }
            PSwitch(AppWinPrefs.on, { AppWinPrefs.on = it; save(true) })
        }
        if (AppWinPrefs.on) {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("phone", T.text, 22.dp)
                Spacer(Modifier.width(12.dp))
                Text(tr("Every app opens as a window", "Her uygulama pencere olarak açılsın"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                PSwitch(AppWinPrefs.capture, { AppWinPrefs.capture = it; save() })
            }
            Choice(tr("Title bar over the phone's bar", "Telefonun çubuğunu örten başlık"),
                listOf(-1 to tr("Auto", "Otomatik"), 24 to "24 dp", 28 to "28 dp", 32 to "32 dp", 36 to "36 dp", 40 to "40 dp"), AppWinPrefs.coverDp) { AppWinPrefs.coverDp = it; save() }
            Choice(tr("Runs with", "Çalıştıran"), listOf(0 to tr("Auto", "Otomatik"), 1 to "Root", 2 to "Shizuku"),
                when (AppWinPrefs.engine) { "root" -> 1; "shizuku" -> 2; else -> 0 }) { AppWinPrefs.engine = when (it) { 1 -> "root"; 2 -> "shizuku"; else -> "auto" }; save(true) }
        }
    }
}

@Composable
private fun Choice(title: String, items: List<Pair<Int, String>>, cur: Int, onPick: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = 34.dp, top = 2.dp)) {
        Text(title, color = T.text, fontSize = 14.sp)
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items.forEach { (v, label) ->
                val sel = v == cur
                Box(Modifier.clip(RoundedCornerShape(8.dp)).background(if (sel) T.accent else T.panel).clickable { onPick(v) }.padding(horizontal = 9.dp, vertical = 6.dp)) {
                    Text(label, color = if (sel) androidx.compose.ui.graphics.Color.White else T.text, fontSize = 12.sp, maxLines = 1)
                }
            }
        }
    }
}
