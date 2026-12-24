package com.umutk.pulse.features

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.umutk.pulse.tr

/**
 * Sets up the Linux environment: says what it is and how much it downloads, then downloads and unpacks Termux's bootstrap, with a progress bar and
 * the last lines of what it does. Drawn as a window of the look that is on: an Xfce/GNOME dialog in the distribution's colours on the Linux desktops,
 * the app's own theme elsewhere. [onDone] gets true when it is ready.
 */
@Composable
internal fun LinuxSetupDialog(kali: Boolean = false, onDone: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    var log by remember { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val main = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    val supported = remember { LinuxEnv.supported(ctx) }

    // the colours: the Linux look's own, else the app theme's
    val launcherLook = runCatching { com.umutk.pulse.extras.launcher.LauncherPrefs.look }.getOrDefault("")
    val lx = launcherLook in com.umutk.pulse.extras.launcher.LINUX_LOOKS
    val t = com.umutk.pulse.T
    val d = if (lx) com.umutk.pulse.extras.launcher.distro(launcherLook) else null
    val body = if (d != null) Color(0xFF23252E) else t.panel
    val ink = d?.let { Color(0xFFEDEDED) } ?: t.text
    val dim = d?.let { Color(0xFFA0A3AB) } ?: t.sub
    val accent = d?.accent ?: t.accent
    val bar: Brush = d?.let { androidx.compose.ui.graphics.SolidColor(Color(0xFF1B1D24)) } ?: (t.title ?: androidx.compose.ui.graphics.SolidColor(t.bg))
    val barText = if (d != null) Color(0xFFEDEDED) else if (t.title != null) t.titleText else t.text
    val radius = if (d != null) 8.dp else t.radius
    val line = d?.let { Color(0xFF3A3D46) } ?: t.line

    fun start() {
        running = true; failed = false; log = ""
        Thread {
            val ok = try {
                val say = { l: String -> main.post { log = (log + l).takeLast(3000) }; Unit }
                if (kali) KaliRoot.install(ctx.applicationContext, say) else LinuxEnv.install(ctx.applicationContext, say)
            } catch (e: Throwable) { main.post { log += (e.message ?: e.javaClass.simpleName) + "\n" }; false }
            main.post { running = false; if (ok) onDone(true) else failed = true }
        }.start()
    }

    Dialog(onDismissRequest = { if (!running) onDone(false) }, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = !running, dismissOnBackPress = !running)) {
        Column(Modifier.padding(20.dp).widthIn(max = 440.dp).fillMaxWidth().shadow(16.dp, RoundedCornerShape(radius)).clip(RoundedCornerShape(radius)).background(body)
            .border(1.dp, line, RoundedCornerShape(radius))) {
            // the title bar
            Row(Modifier.fillMaxWidth().background(bar).padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                if (d != null) com.umutk.pulse.extras.launcher.FlatRemixIcon("terminal", 16.dp) else PIconSafe("terminal", barText)
                Spacer(Modifier.width(8.dp))
                Text(if (kali) "Kali Linux" else tr("Linux environment", "Linux ortamı"), color = barText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (!running) Box(Modifier.size(22.dp).clip(RoundedCornerShape(4.dp)).clickable { onDone(false) }, contentAlignment = Alignment.Center) {
                    Text("✕", color = barText, fontSize = 13.sp)
                }
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    if (d != null) com.umutk.pulse.extras.launcher.FlatRemixIcon(if (kali || d.id == "kali") "kali" else "terminal", 48.dp)
                    else Box(Modifier.size(48.dp).clip(RoundedCornerShape(radius)).background(accent.copy(alpha = .18f)), contentAlignment = Alignment.Center) { PIconSafe("terminal", accent, 28) }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(if (kali) tr("The real Kali Linux", "Gerçek Kali Linux") else tr("Termux packages inside Pulse", "Pulse'un içinde Termux paketleri"), color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(if (kali) tr("Kali's own system from kali.download, with zsh, apt and every tool of its menu. It downloads about 130 MB once and takes about 850 MB.",
                            "kali.download'dan Kali'nin kendi sistemi: zsh, apt ve menüsündeki her araç. Bir kez yaklaşık 130 MB indirir, yaklaşık 850 MB yer kaplar.")
                            else tr("bash, apt, pkg and every package of Termux's repositories, the graphical ones too. It downloads about 30 MB once and takes about 100 MB.",
                            "bash, apt, pkg ve Termux depolarındaki her paket, grafik olanlar da. Bir kez yaklaşık 30 MB indirir, yaklaşık 100 MB yer kaplar."),
                            color = dim, fontSize = 13.sp, modifier = Modifier.padding(top = 3.dp))
                    }
                }
                if (!supported) Text(tr("This build of Pulse has no PRoot, so it can't run here.", "Pulse'un bu sürümünde PRoot yok, burada çalışamaz."), color = Color(0xFFE57373), fontSize = 13.sp)
                if (running || log.isNotEmpty()) {
                    SetupProgress(LinuxEnv.progress, running, accent, line)
                    val scroll = rememberScrollState()
                    LaunchedEffect(log) { scroll.scrollTo(scroll.maxValue) }
                    Box(Modifier.fillMaxWidth().heightIn(max = 130.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF111216)).verticalScroll(scroll).padding(8.dp)) {
                        Text(log.lines().takeLast(40).joinToString("\n").trimEnd(), color = Color(0xFFCFD2D8), fontSize = 11.sp, fontFamily = TermMono)
                    }
                }
                if (failed) Text(tr("It did not finish. Check the connection and try again.", "Tamamlanmadı. Bağlantıyı denetleyip yeniden dene."), color = Color(0xFFE57373), fontSize = 13.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    SetupButton(tr("Cancel", "Vazgeç"), enabled = !running, filled = false, accent, ink, line, radius) { onDone(false) }
                    Spacer(Modifier.width(8.dp))
                    SetupButton(if (running) tr("Setting up …", "Kuruluyor …") else if (failed) tr("Try again", "Yeniden dene") else tr("Set up", "Kur"),
                        enabled = !running && supported, filled = true, accent, ink, line, radius) { start() }
                }
            }
        }
    }
}

/** The bar: how far the download has come when its size is known, a moving bar otherwise. */
@Composable
private fun SetupProgress(progress: String, running: Boolean, accent: Color, track: Color) {
    val pc = progress.removeSuffix("%").toIntOrNull()
    Column {
        BoxWithConstraints(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(track)) {
            if (pc != null) Box(Modifier.fillMaxWidth(pc.coerceIn(0, 100) / 100f).height(6.dp).background(accent))
            else if (running) {
                val tr = rememberInfiniteTransition(label = "setup")
                val x by tr.animateFloat(-.3f, 1f, infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart), label = "x")
                Box(Modifier.offset(x = maxWidth * x).width(maxWidth * .3f).height(6.dp).background(accent))
            }
        }
        if (progress.isNotEmpty()) Text(progress, color = accent, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun SetupButton(text: String, enabled: Boolean, filled: Boolean, accent: Color, ink: Color, line: Color, radius: androidx.compose.ui.unit.Dp, click: () -> Unit) {
    val shape = RoundedCornerShape(radius.coerceAtMost(6.dp))
    Box(Modifier.clip(shape).background(if (filled) accent.copy(alpha = if (enabled) 1f else .45f) else Color.Transparent)
        .border(1.dp, if (filled) Color.Transparent else line, shape).clickable(enabled = enabled, onClick = click).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(text, color = if (filled) Color.White else ink.copy(alpha = if (enabled) 1f else .5f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** The app's own icon, when the look has no Flat Remix set. */
@Composable
private fun PIconSafe(name: String, tint: Color, sizeDp: Int = 16) = com.umutk.pulse.PIcon(name, tint, sizeDp.dp)
