package com.umutk.pulse.extras.launcher

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.Shell
import com.umutk.pulse.T
import com.umutk.pulse.tr

/** The settings of the phone's apps in the look's windows (the desktop page of the launcher's settings, Windows and Linux looks). */
@Composable
internal fun AppWindowSettings() {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { AppWinPrefs.load(ctx) }
    var ask by remember { mutableIntStateOf(0) }
    fun save(restart: Boolean = false) {
        AppWinPrefs.save(ctx)
        if (restart) { AppWindows.stop(); if (AppWinPrefs.on) AppWindows.start(ctx, LauncherPrefs.look) }
    }
    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("apps", T.text, 22.dp)
            Spacer(Modifier.width(12.dp))
            // no power yet: a tap asks for it
            Column(Modifier.weight(1f).clickable(enabled = AppWindows.state == "no-power" || AppWindows.state == "failed") {
                Thread { Shell.linkShizuku(ctx); Handler(Looper.getMainLooper()).post { if (!Shell.shizukuOk()) Shell.askShizuku(ctx); AppWindows.retry(0) } }.start()
            }) {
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
            val covers = listOf(-1 to tr("Auto", "Otomatik"), 24 to "24 dp", 28 to "28 dp", 32 to "32 dp", 36 to "36 dp", 40 to "40 dp", 48 to "48 dp")
            val engines = listOf("auto" to tr("Auto", "Otomatik"), "root" to "Root", "shizuku" to "Shizuku")
            ValueRow("details", tr("Title bar over the phone's bar", "Telefonun çubuğunu örten başlık"), covers.firstOrNull { it.first == AppWinPrefs.coverDp }?.second.orEmpty()) { ask = 1 }
            ValueRow("settings", tr("Runs with", "Çalıştıran"), engines.firstOrNull { it.first == AppWinPrefs.engine }?.second.orEmpty()) { ask = 2 }
            if (ask == 1) com.umutk.pulse.SetPickDialog(tr("Title bar over the phone's bar", "Telefonun çubuğunu örten başlık"), covers, AppWinPrefs.coverDp, { AppWinPrefs.coverDp = it; save() }, { ask = 0 })
            if (ask == 2) com.umutk.pulse.SetPickDialog(tr("Runs with", "Çalıştıran"), engines, AppWinPrefs.engine, { AppWinPrefs.engine = it; save(true) }, { ask = 0 })
        }
    }
}
