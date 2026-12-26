package com.umutk.pulse.features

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PDialog
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The question before one of the terminal's two Linuxes is deleted. Kali runs on the small one (pkg), so it can't be started until that one is there again; its files stay. */
@Composable
internal fun LinuxRemoveAsk(kali: Boolean, onClose: () -> Unit, before: () -> Unit = {}) {
    val app = LocalContext.current.applicationContext
    PDialog(if (kali) tr("Remove Kali Linux?", "Kali Linux kaldırılsın mı?") else tr("Remove Linux (pkg)?", "Linux (pkg) kaldırılsın mı?"),
        if (kali) tr("Everything inside it goes too, its home folder included.", "Ev klasörüyle birlikte içindeki her şey silinir.")
        else tr("Its programs go; your home folder stays.", "Programları silinir, ev klasörün kalır.") + if (KaliRoot.ready(app)) " " + tr("Kali needs it to start.", "Kali açılmak için buna ihtiyaç duyar.") else "",
        tr("Remove", "Kaldır"), { onClose(); before(); Thread { if (kali) KaliRoot.remove(app) else LinuxEnv.remove(app) }.start() }, onClose)
}

/** Settings > About > Storage: the terminal's Linuxes with their sizes, each with a button that removes it. Nothing is drawn when neither is installed. */
@Composable
internal fun LinuxStorageRows(onGone: () -> Unit) {
    val ctx = LocalContext.current; val sc = rememberCoroutineScope()
    var sizes by remember { mutableStateOf<List<Pair<Boolean, Long>>>(emptyList()) }; var ask by remember { mutableStateOf<Boolean?>(null) }; var going by remember { mutableStateOf<Boolean?>(null) }; var turn by remember { mutableStateOf(0) }
    LaunchedEffect(turn) { sizes = withContext(Dispatchers.IO) { listOf(false to LinuxEnv.prefix(ctx), true to KaliRoot.dir(ctx)).filter { it.second.isDirectory }.map { (k, f) -> k to f.walkTopDown().onEnter { !com.umutk.pulse.Compat.isLink(it) }.filter { it.isFile && !com.umutk.pulse.Compat.isLink(it) }.sumOf(File::length) / 1048576 } } }
    for ((kali, mb) in sizes) Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon("code", Look.accent, 20.dp); Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) { Text(if (kali) "Kali Linux" else "Linux (pkg)", color = T.text, fontSize = 14.sp); Text(if (going == kali) tr("Removing…", "Kaldırılıyor…") else "$mb MB", color = T.sub, fontSize = 12.sp) }
        PButton(tr("Remove", "Kaldır"), danger = true, compact = true) { if (going == null) ask = kali }
    }
    ask?.let { k -> PDialog(if (k) tr("Remove Kali Linux?", "Kali Linux kaldırılsın mı?") else tr("Remove Linux (pkg)?", "Linux (pkg) kaldırılsın mı?"),
        if (k) tr("Everything inside it goes too, its home folder included.", "Ev klasörüyle birlikte içindeki her şey silinir.") else tr("Its programs go; your home folder stays.", "Programları silinir, ev klasörün kalır."),
        tr("Remove", "Kaldır"), { ask = null; going = k; sc.launch { withContext(Dispatchers.IO) { if (k) KaliRoot.remove(ctx) else LinuxEnv.remove(ctx) }; going = null; turn++; onGone() } }, { ask = null }) }
}
