package com.umutk.pulse.extras.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.features.TermMono

/** The colours of the shared Linux apps (store, editor, disk usage ...): the distribution's own accent on its dark window. */
internal class LxKit(val d: Distro) {
    private val mix = LinuxMix.of(d.id)
    val body = mix?.down(.28f) ?: if (Plasma.on(d.id)) Plasma.bg else Color(0xFF1E1F24)
    val panel = mix?.up(.03f) ?: if (Plasma.on(d.id)) Plasma.card else Color(0xFF2A2B31)
    val line = mix?.up(.13f) ?: if (Plasma.on(d.id)) Plasma.line else Color(0xFF3A3B42)
    val text = d.text
    val sub = d.sub
    val accent = d.accent
    val r: Dp = if (d.gnome || d.id == "ubuntu" || d.id == "linuxmint") 8.dp else 4.dp
    val shape = RoundedCornerShape(r)
}

@Composable
internal fun lxKit(): LxKit = remember(LauncherPrefs.look, Plasma.on(LauncherPrefs.look), LinuxMix.now(), LinuxMix.accentOf(LauncherPrefs.look)) { LxKit(distro(LauncherPrefs.look.takeIf { it in LINUX_LOOKS } ?: "kali")) }

/** A button of the shared Linux apps: [primary] fills it with the accent. */
@Composable
internal fun LxButton(k: LxKit, label: String, primary: Boolean = false, enabled: Boolean = true, icon: String? = null, onClick: () -> Unit) {
    Row(Modifier.clip(k.shape).background(if (primary) k.accent.copy(alpha = if (enabled) 1f else .4f) else k.panel)
        .border(1.dp, if (primary) Color.Transparent else k.line, k.shape).clickable(enabled = enabled, onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (icon != null) PIcon(icon, if (primary) Color.White else k.text, 16.dp)
        Text(label, color = if (primary) Color.White else if (enabled) k.text else k.sub, fontSize = 13.sp, fontWeight = if (primary) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
    }
}

/** A tab strip of the shared Linux apps. */
@Composable
internal fun LxTabs(k: LxKit, tabs: List<String>, sel: Int, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(6.dp).clip(k.shape).background(k.panel)) {
        tabs.forEachIndexed { i, s ->
            Text(s, color = if (i == sel) Color.White else k.sub, fontSize = 13.sp, fontWeight = if (i == sel) FontWeight.Bold else FontWeight.Normal, maxLines = 1,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.weight(1f).clip(k.shape).background(if (i == sel) k.accent.copy(alpha = .45f) else Color.Transparent).clickable { onPick(i) }.padding(vertical = 7.dp))
        }
    }
}

/** A one-line text field of the shared Linux apps. */
@Composable
internal fun LxField(k: LxKit, value: String, hint: String, modifier: Modifier = Modifier, icon: String? = "search", onGo: () -> Unit = {}, onChange: (String) -> Unit) {
    Row(modifier.clip(k.shape).background(k.panel).border(1.dp, k.line, k.shape).padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { PIcon(icon, k.sub, 16.dp); Box(Modifier.padding(start = 6.dp)) }
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(hint, color = k.sub, fontSize = 13.sp, maxLines = 1)
            BasicTextField(value, onChange, singleLine = true, textStyle = TextStyle(color = k.text, fontSize = 13.sp), cursorBrush = SolidColor(k.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go, autoCorrect = false), keyboardActions = KeyboardActions(onGo = { onGo() }), modifier = Modifier.fillMaxWidth())
        }
    }
}

/** The output of a running job (apt, a scan ...), the last lines in the terminal's type. */
@Composable
internal fun LxLog(k: LxKit, log: String, modifier: Modifier = Modifier) {
    val s = rememberScrollState()
    LaunchedEffect(log.length) { s.scrollTo(s.maxValue) }
    Column(modifier.fillMaxWidth().height(120.dp).clip(k.shape).background(Color.Black).verticalScroll(s).padding(8.dp)) {
        Text(log.takeLast(3000), color = Color(0xFFB8C0CC), fontSize = 11.sp, fontFamily = TermMono)
    }
}

/** The window body of the shared Linux apps. */
@Composable
internal fun LxBody(k: LxKit, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(k.body), content = content)
}

/** A size in the units Linux tools show (KB, MB, GB). */
internal fun lxSize(b: Long): String = when {
    b >= 1L shl 30 -> "%.1f GB".format(b / 1073741824.0)
    b >= 1L shl 20 -> "%.1f MB".format(b / 1048576.0)
    b >= 1024 -> "%.0f KB".format(b / 1024.0)
    else -> "$b B"
}
