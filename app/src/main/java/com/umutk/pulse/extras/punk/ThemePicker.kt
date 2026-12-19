// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** The looks, grouped as the picker shows them. */
private val GROUPS = listOf(
    "Steam" to listOf(Design.STEAM, Design.STEAM2013, Design.STEAM2006),
    "Windows" to listOf(Design.WIN11, Design.WIN10, Design.WIN7, Design.WINXP, Design.WIN95),
    "Android" to listOf(Design.HANDSET, Design.MATERIAL),
)

/** Colours of the picker itself: the current look's, so the window sits inside the app. */
private class PC(val bg: Color, val box: Color, val text: Color, val dim: Color, val accent: Color)
@Composable private fun pc(s: Store) = if (s.design.steam) PC(Steam.panel, Steam.box, Steam.text, Steam.dim, Steam.link)
    else MaterialTheme.colorScheme.let { PC(it.surfaceContainerHigh, it.surfaceContainer, it.onSurface, it.onSurfaceVariant, it.primary) }

/** One row in the settings: the look in use with its small preview; a tap opens the picker. */
@Composable
fun ThemePickerRow(s: Store) {
    var open by remember { mutableStateOf(false) }
    val c = pc(s)
    val (title, sub) = designTitle(s.design)
    Row(Modifier.fillMaxWidth().background(if (s.design.steam) Steam.panel else Color.Transparent).clickable { open = true }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        ThemePreview(s.design, Modifier.width(64.dp).height(96.dp))
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(t("Tema", "Theme"), color = c.dim, fontSize = 12.sp)
            Text(title, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, color = c.dim, fontSize = 13.sp)
        }
        Text("›", color = c.dim, fontSize = 22.sp)
    }
    if (open) ThemePickerDialog(s) { open = false }
}

/** The picker: a window with one collapsible section per family, each a row of previews. */
@Composable
fun ThemePickerDialog(s: Store, onClose: () -> Unit) {
    val c = pc(s)
    // the family of the look in use opens by itself
    val openGroups = remember { mutableStateMapOf<String, Boolean>().apply { GROUPS.forEach { (g, l) -> put(g, s.design in l) } } }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxWidth(.94f).heightIn(max = 620.dp).clip(RoundedCornerShape(16.dp)).background(c.bg).verticalScroll(rememberScrollState()).padding(vertical = 14.dp)) {
            Text(t("Tema seç", "Choose a theme"), Modifier.padding(horizontal = 18.dp, vertical = 4.dp), color = c.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(t("Önizlemeye dokun, tema hemen değişir.", "Tap a preview and the theme changes at once."), Modifier.padding(horizontal = 18.dp), color = c.dim, fontSize = 13.sp)
            GROUPS.forEach { (g, looks) ->
                val on = openGroups[g] == true
                Row(Modifier.fillMaxWidth().padding(top = 10.dp).clickable { openGroups[g] = !on }.padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(g, Modifier.weight(1f), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    if (!on && s.design in looks) Text(designTitle(s.design).first, Modifier.padding(end = 8.dp), color = c.accent, fontSize = 13.sp)
                    Text(if (on) "▾" else "▸", color = c.dim, fontSize = 16.sp)
                }
                AnimatedVisibility(on) {
                    LazyRow(Modifier.fillMaxWidth().fadeEdges(), contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(looks) { d ->
                            val sel = s.design == d
                            Column(Modifier.width(112.dp).clip(RoundedCornerShape(10.dp)).clickable { s.changeDesign(d) }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                ThemePreview(d, Modifier.fillMaxWidth().height(168.dp).border(if (sel) 2.dp else 1.dp, if (sel) c.accent else c.dim.copy(alpha = .3f), RoundedCornerShape(10.dp)))
                                Text(designTitle(d).first, Modifier.padding(top = 6.dp), color = if (sel) c.accent else c.text, fontSize = 13.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                                Text(designTitle(d).second, color = c.dim, fontSize = 11.sp, lineHeight = 13.sp, maxLines = 2)
                            }
                        }
                    }
                }
            }
            Text(t("Kapat", "Close"), Modifier.align(Alignment.End).padding(top = 8.dp, end = 10.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onClose).padding(horizontal = 14.dp, vertical = 8.dp), color = c.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** The row of previews fades out at its edges. */
private fun Modifier.fadeEdges() = graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
    drawContent()
    val w = 18.dp.toPx().coerceAtMost(size.width / 4)
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), 0f, w), blendMode = BlendMode.DstIn)
    drawRect(Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), size.width - w, size.width), blendMode = BlendMode.DstIn)
}

/** A small drawing of the store in a look: its top bar, a banner, two cards with a button, and the tab bar (Windows 11: the side rail). */
@Composable
fun ThemePreview(d: Design, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val p: Pal = if (d.steam) palFor(d) else {
        val m = if (Build.VERSION.SDK_INT >= 31) dynamicDarkColorScheme(ctx) else darkColorScheme()
        Pal(m.background, m.surfaceContainer, m.surfaceContainerHigh, m.surfaceContainerHigh, m.primary, m.onSurface, m.onSurfaceVariant,
            m.primary, m.primary, m.surfaceContainer, m.surfaceContainer, m.surfaceContainer, m.primary, m.primary, listOf(m.primaryContainer, m.tertiaryContainer), 12)
    }
    val r = (p.corner / 2f).coerceAtMost(6f).dp
    val bevel = p === PAL_2006 || p === PAL_WIN95
    fun Modifier.edge() = if (bevel) border(1.dp, p.edgeHi, RoundedCornerShape(0.dp)) else this
    val bg = if (p.mica) Brush.radialGradient(listOf(Color(0xFF2A2F45), p.bg), radius = 260f) else Brush.verticalGradient(listOf(p.bg, p.bg))
    Box(modifier.clip(RoundedCornerShape(10.dp)).background(bg)) {
        Row(Modifier.fillMaxSize()) {
            if (d == Design.WIN11) Column(Modifier.width(14.dp).fillMaxHeight().padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(4) { i -> Box(Modifier.size(6.dp).clip(RoundedCornerShape(2.dp)).background(if (i == 0) p.link else p.dim.copy(alpha = .5f))) }
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                // top bar with the search box
                Box(Modifier.fillMaxWidth().height(16.dp).background(Brush.verticalGradient(listOf(p.top, p.topEnd)))) {
                    Box(Modifier.align(Alignment.Center).fillMaxWidth(.7f).height(7.dp).clip(RoundedCornerShape(r)).background(p.panel2))
                    p.topAccent?.let { Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(it)) }
                }
                Column(Modifier.weight(1f).padding(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(r)).background(Brush.linearGradient(p.hero)).edge())
                    repeat(2) {
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(r)).background(if (p.pGrad.isNotEmpty()) Brush.verticalGradient(p.pGrad) else Brush.verticalGradient(listOf(p.card, p.card))).edge().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(14.dp).clip(RoundedCornerShape(r)).background(p.blue.copy(alpha = .7f)))
                            Column(Modifier.weight(1f).padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Box(Modifier.fillMaxWidth(.8f).height(3.dp).background(p.text))
                                Box(Modifier.fillMaxWidth(.5f).height(3.dp).background(p.dim))
                            }
                            Box(Modifier.width(14.dp).height(7.dp).clip(RoundedCornerShape(r)).background(if (p.glossy) Brush.verticalGradient(listOf(p.greenA, p.greenB)) else Brush.verticalGradient(listOf(p.btn, p.btn))))
                        }
                    }
                }
                if (d != Design.WIN11) Row(Modifier.fillMaxWidth().height(12.dp).background(p.top), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    repeat(4) { i -> Box(Modifier.size(5.dp).clip(RoundedCornerShape(1.dp)).background(if (i == 0) p.link else p.dim.copy(alpha = .5f))) }
                }
            }
        }
    }
}
