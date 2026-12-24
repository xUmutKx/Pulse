package com.umutk.pulse.features

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.umutk.pulse.T
import com.umutk.pulse.tr

/** A command kept ready: what it is for, the line itself, and whether it needs root. It is only ever put on the line; the person runs it. */
internal class TermCommand(val en: String, val trName: String, val line: String, val root: Boolean = false) {
    val name get() = tr(en, trName)
    fun matches(q: String) = q.isBlank() || en.contains(q, true) || trName.contains(q, true) || line.contains(q, true)
    /** The line for a shell that is root or not: a root command from an ordinary shell goes through su. */
    fun lineFor(asRoot: Boolean) = if (!root || asRoot) line else "su -c '" + line.replace("'", "'\\''") + "'"
}

internal object TermCommands {
    val all = listOf(
        TermCommand("Crash log to a file", "Çökme logunu dosyaya al", "logcat -d -b crash > /sdcard/Download/Pulse/crash_log.txt", true),
        TermCommand("Last crashes on screen", "Son çökmeleri göster", "logcat -d -b crash | tail -n 80", true),
        TermCommand("ANR traces to a file", "ANR (donma) kaydını dosyaya al", "cat /data/anr/* > /sdcard/Download/Pulse/anr_log.txt", true),
        TermCommand("ANR and crash reports of the system", "Sistemin ANR ve çökme raporları", "dumpsys dropbox --print | grep -E -A 30 'anr|crash' > /sdcard/Download/Pulse/dropbox_log.txt", true),
        TermCommand("Pulse's own log", "Pulse'ın kendi logu", "logcat -d | grep -i pulse > /sdcard/Download/Pulse/pulse_log.txt", true),
        TermCommand("What uses the processor", "İşlemciyi ne kullanıyor", "top -b -n 1 -m 15", true),
        TermCommand("Memory use", "Bellek kullanımı", "cat /proc/meminfo | head -n 5"),
        TermCommand("Free space", "Boş alan", "df -h /data /sdcard"),
        TermCommand("Biggest folders in storage", "Depolamadaki en büyük klasörler", "du -sh /sdcard/* 2>/dev/null | sort -h | tail -n 15"),
        TermCommand("Battery state", "Pil durumu", "dumpsys battery", true),
        TermCommand("Wake locks held now", "Şu anki wake lock'lar", "dumpsys power | grep -i 'wake_lock'", true),
        TermCommand("Installed apps (yours)", "Yüklü uygulamalar (seninkiler)", "pm list packages -3"),
        TermCommand("Network address", "Ağ adresi", "ip addr show wlan0"),
        TermCommand("Phone and Android version", "Telefon ve Android sürümü", "getprop ro.product.model; getprop ro.build.version.release"),
        TermCommand("How long it has been on", "Ne zamandır açık", "uptime"),
    )
}

/** The kept commands, searched by a word; a tap hands the chosen one over. */
@Composable
internal fun TermCommandsDialog(onPick: (TermCommand) -> Unit, onDismiss: () -> Unit) {
    var q by remember { mutableStateOf("") }
    val bg = Color(0xFF17181C); val fg = Color(0xFFE6E6E6); val dim = Color(0xFF9AA0A6)
    val shown = TermCommands.all.filter { it.matches(q.trim()) && (!it.root || com.umutk.pulse.BuildConfig.ROOT_ALLOWED) }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(T.radius)).background(bg).padding(14.dp)) {
            BasicTextField(
                q, { q = it }, singleLine = true, textStyle = TextStyle(color = fg, fontSize = 14.sp), cursorBrush = SolidColor(fg),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(T.radius)).background(Color(0x22FFFFFF)).padding(horizontal = 12.dp, vertical = 10.dp),
                decorationBox = { inner -> if (q.isEmpty()) Text(tr("Search", "Ara"), color = dim, fontSize = 14.sp); inner() },
            )
            LazyColumn(Modifier.heightIn(max = 420.dp).padding(top = 6.dp)) {
                items(shown, key = { it.line }) { c ->
                    Column(Modifier.fillMaxWidth().clickable { onDismiss(); onPick(c) }.padding(vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(c.name, color = fg, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            if (c.root) Text("root", color = Color(0xFFFF8A80), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                        Text(c.line, color = dim, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}
