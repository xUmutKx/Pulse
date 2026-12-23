package com.umutk.pulse.extras.video

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FormatColorFill
import androidx.compose.material.icons.outlined.BorderStyle
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.PictureInPicture
import androidx.compose.material.icons.outlined.StayCurrentLandscape
import androidx.compose.material.icons.outlined.StayCurrentPortrait
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.PButton
import com.umutk.pulse.PIcon
import com.umutk.pulse.PRadio
import com.umutk.pulse.PSwitch
import com.umutk.pulse.WinAlert
import com.umutk.pulse.tr

/**
 * The subtitle window of the player in three short pages instead of one long list: SOURCE (off, the video's own tracks, the loaded file, pick a file,
 * search online), LOOK (size, colour, bold / outline / background, height) and TIMING (delay, text encoding). Every change is saved at once.
 */
@Composable
internal fun SubMenu(
    prefs: VideoPrefs, tracks: List<Pair<String, Boolean>>, off: Boolean, extName: String?, delayMs: Long,
    onChoose: (Int) -> Unit, onOff: () -> Unit, onFile: () -> Unit, onSearch: () -> Unit,
    onDelay: (Long) -> Unit, onStyle: () -> Unit, onEnc: () -> Unit, onDismiss: () -> Unit,
    second: String? = null, onSecond: (() -> Unit)? = null,
) {
    val w = LocalWindowLook.current
    var tab by remember { mutableIntStateOf(0) }
    var rev by remember { mutableIntStateOf(0) }
    rev.let { }
    val bump = { rev++; onStyle() }
    // a chip: its icon and word; off it is a thin edge on black (no grey fill: the player is AMOLED black)
    @Composable fun chip(label: String, on: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, click: () -> Unit) {
        val fg = if (on) com.umutk.pulse.onAccent(Look.accent) else w.text
        Row(Modifier.clip(RoundedCornerShape(16.dp)).then(if (on) Modifier.background(Look.accent) else Modifier.border(1.dp, w.text.copy(alpha = .28f), RoundedCornerShape(16.dp)))
            .clickable(onClick = click).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) { androidx.compose.material3.Icon(icon, null, Modifier.size(16.dp), tint = fg); Spacer(Modifier.width(5.dp)) }
            Text(label, color = fg, fontSize = 13.sp, maxLines = 1, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
    @Composable fun label(t: String) = Text(t, color = w.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
    @Composable fun stepper(l: String, value: String, minus: () -> Unit, plus: () -> Unit) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(l, Modifier.weight(1f), color = w.text, fontSize = 14.sp)
            PButton("-", compact = true, onClick = minus)
            Text(value, Modifier.width(76.dp), color = w.text, fontSize = 14.sp, textAlign = TextAlign.Center)
            PButton("+", compact = true, onClick = plus)
        }
    }
    @Composable fun source(n: String, on: Boolean, click: () -> Unit) {
        Row(Modifier.fillMaxWidth().clickable(onClick = click).padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            PRadio(on, click); Spacer(Modifier.width(8.dp)); Text(n, color = w.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    WinAlert(
        onDismissRequest = onDismiss, containerColor = Color.Black,
        title = { Text(tr("Subtitles", "Altyazı"), color = w.text) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(tr("Source", "Kaynak") to Icons.Outlined.Subtitles, tr("Look", "Görünüm") to Icons.Outlined.Palette, tr("Timing", "Zamanlama") to Icons.Outlined.Timer).forEachIndexed { i, (n, ic) -> chip(n, tab == i, ic) { tab = i } }
                }
                Column(Modifier.fillMaxWidth().heightIn(max = 300.dp).verticalScroll(rememberScrollState()).padding(top = 6.dp)) {
                    when (tab) {
                        0 -> {
                            source(tr("Off", "Kapalı"), off) { onOff() }
                            if (extName != null) source(extName, true) { }
                            tracks.forEachIndexed { i, (n, on) -> source(n, on && extName == null) { onChoose(i) } }
                            if (onSecond != null) Row(Modifier.fillMaxWidth().clickable(onClick = onSecond).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                PIcon("add", w.text, 20.dp); Spacer(Modifier.width(10.dp))
                                Text(tr("Second subtitle", "İkinci altyazı"), Modifier.weight(1f), color = w.text, fontSize = 14.sp)
                                Text(second ?: tr("Off", "Kapalı"), color = w.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(96.dp), textAlign = TextAlign.End)
                            }
                            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PButton(tr("File", "Dosya"), Modifier.weight(1f), icon = Icons.Outlined.FolderOpen, onClick = onFile)
                                PButton(tr("Search", "Ara"), Modifier.weight(1f), icon = Icons.Outlined.Search, onClick = onSearch)
                            }
                        }
                        1 -> {
                            // the size: pick where it is for (upright, sideways, small window), then one slider from 18 to 56
                            var where by remember { mutableIntStateOf(1) }
                            label(tr("Size", "Boyut"))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(tr("Upright", "Dikey") to Icons.Outlined.StayCurrentPortrait, tr("Sideways", "Yatay") to Icons.Outlined.StayCurrentLandscape, tr("Small window", "Küçük pencere") to Icons.Outlined.PictureInPicture).forEachIndexed { i, (n, ic) -> chip(n, where == i, ic) { where = i } }
                            }
                            val minimum = if (where == 2) 8 else 18
                            val now = when (where) { 0 -> prefs.subSizePort; 1 -> prefs.subSize; else -> prefs.subSizePip }.coerceIn(minimum, 56)
                            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.Slider(
                                    value = now.toFloat(), valueRange = minimum.toFloat()..56f, steps = 55 - minimum, modifier = Modifier.weight(1f),
                                    onValueChange = { v -> val n = v.toInt(); when (where) { 0 -> prefs.subSizePort = n; 1 -> prefs.subSize = n; else -> prefs.subSizePip = n }; bump() },
                                    colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = Look.accent, activeTrackColor = Look.accent, inactiveTrackColor = w.sub.copy(alpha = .3f)),
                                )
                                Text("$now", Modifier.width(40.dp), color = w.text, fontSize = 15.sp, textAlign = TextAlign.End)
                            }
                            label(tr("Colour", "Renk"))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                subColors.forEachIndexed { i, c ->
                                    Box(Modifier.size(30.dp).clip(CircleShape).background(Color(c)).border(if (prefs.subColor == i) 3.dp else 1.dp, if (prefs.subColor == i) Look.accent else w.sub, CircleShape)
                                        .clickable { prefs.subColor = i; bump() })
                                }
                            }
                            label(tr("Style", "Biçim"))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                chip(tr("Bold", "Kalın"), prefs.subBold, Icons.Outlined.FormatBold) { prefs.subBold = !prefs.subBold; bump() }
                                chip(tr("Outline", "Kenar"), prefs.subEdge, Icons.Outlined.BorderStyle) { prefs.subEdge = !prefs.subEdge; bump() }
                                chip(tr("Background", "Arka plan"), prefs.subBg, Icons.Outlined.FormatColorFill) { prefs.subBg = !prefs.subBg; bump() }
                            }
                            stepper(tr("Height", "Yükseklik"), "${prefs.subPos}%", { prefs.subPos = (prefs.subPos - 2).coerceAtLeast(0); bump() }, { prefs.subPos = (prefs.subPos + 2).coerceAtMost(40); bump() })
                        }
                        else -> {
                            stepper(tr("Delay", "Gecikme"), "%+.1f s".format(delayMs / 1000f), { onDelay(delayMs - 100); rev++ }, { onDelay(delayMs + 100); rev++ })
                            stepper(tr("Delay (big)", "Gecikme (büyük)"), "%+d s".format(delayMs / 1000), { onDelay(delayMs - 1000); rev++ }, { onDelay(delayMs + 1000); rev++ })
                            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { PButton(tr("Reset delay", "Gecikmeyi sıfırla"), icon = Icons.Outlined.Refresh, compact = true) { onDelay(0L); rev++ } }
                            Row(Modifier.fillMaxWidth().clickable(onClick = onEnc).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(tr("Encoding", "Kodlama"), Modifier.weight(1f), color = w.text, fontSize = 14.sp); Text(prefs.subEnc, color = w.sub, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { PButton(tr("OK", "Tamam"), icon = Icons.Outlined.Check, onClick = onDismiss) },
    )
}
