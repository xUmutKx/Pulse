package com.umutk.pulse.extras.camera

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch

/** One row of the camera's settings page. */
sealed class CamSet(val title: String) {
    class Toggle(title: String, val sub: String? = null, val on: Boolean, val set: (Boolean) -> Unit) : CamSet(title)
    class Choice(title: String, val options: List<String>, val index: Int, val set: (Int) -> Unit) : CamSet(title)
    class Action(title: String, val value: String? = null, val accent: Boolean = true, val content: (@Composable () -> Unit)? = null, val click: () -> Unit) : CamSet(title)
}

class CamSection(val title: String, val rows: List<CamSet>)

// the page follows the phone: black (AMOLED) in dark mode, white in light mode; the accent is the text colour (no amber)
private var camLight by mutableStateOf(false)
private val PageBg get() = if (camLight) Color.White else Color.Black
private val CardBg get() = if (camLight) Color(0xFFF2F2F4) else Color(0xFF111111)
private val Line get() = if (camLight) Color(0xFFDDDDE0) else Color(0xFF222222)
private val Sub get() = if (camLight) Color(0xFF5F6368) else Color(0xFF9AA0A6)
private val Head get() = if (camLight) Color(0xFF1A73E8) else Color(0xFF8AB4F8)
private val Ink get() = if (camLight) Color.Black else Color.White
private val Accent get() = Ink

/**
 * The camera's settings, laid out like Samsung Camera's: a full black page, sections (Pictures, Videos, General, …) in rounded cards,
 * each row its title with the chosen value under it, switches on the right, choices in a small black dialog.
 */
@Composable
fun CameraSettingsPage(title: String, sections: List<CamSection>, onBack: () -> Unit) {
    var choose by remember { mutableStateOf<CamSet.Choice?>(null) }
    camLight = !androidx.compose.foundation.isSystemInDarkTheme()
    BackHandler { if (choose != null) choose = null else onBack() }
    Box(Modifier.fillMaxSize().background(PageBg).clickable(remember { MutableInteractionSource() }, null) {}) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().height(60.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(CircleShape).clickable { onBack() }, contentAlignment = Alignment.Center) { PIcon("back", Ink, 24.dp) }
                Spacer(Modifier.width(4.dp))
                Text(title, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp).navigationBarsPadding()) {
                com.umutk.pulse.AppIconRow(Color.White)
                sections.forEach { sec ->
                    if (sec.rows.isEmpty()) return@forEach
                    Text(sec.title, color = Head, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 10.dp, top = 18.dp, bottom = 8.dp))
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(CardBg)) {
                        sec.rows.forEachIndexed { i, r ->
                            if (i > 0) Box(Modifier.padding(horizontal = 18.dp).fillMaxWidth().height(1.dp).background(Line))
                            SetLine(r) { choose = it }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        // a choice: the options with a radio each, the chosen one in the accent colour
        AnimatedVisibility(choose != null, enter = fadeIn(), exit = fadeOut()) {
            val c = choose
            Box(Modifier.fillMaxSize().background(Color(0xB3000000)).clickable { choose = null }, contentAlignment = Alignment.BottomCenter) {
                if (c != null) Column(Modifier.padding(14.dp).navigationBarsPadding().fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(if (camLight) Color.White else Color(0xFF0E0E0E))
                    .border(1.dp, Line, RoundedCornerShape(26.dp)).clickable(remember { MutableInteractionSource() }, null) {}.padding(vertical = 14.dp)) {
                    Text(c.title, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp))
                    c.options.forEachIndexed { i, o ->
                        val on = i == c.index
                        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable { c.set(i); choose = null }.padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(22.dp).clip(CircleShape).border(2.dp, if (on) Accent else Sub, CircleShape), contentAlignment = Alignment.Center) {
                                if (on) Box(Modifier.size(11.dp).clip(CircleShape).background(Accent))
                            }
                            Spacer(Modifier.width(16.dp))
                            Text(o, color = if (on) Accent else Ink, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetLine(r: CamSet, choose: (CamSet.Choice) -> Unit) {
    when (r) {
        is CamSet.Toggle -> Row(Modifier.fillMaxWidth().heightIn(min = 62.dp).clickable { r.set(!r.on) }.padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(r.title, color = Ink, fontSize = 16.sp)
                r.sub?.let { Text(it, color = Sub, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp)) }
            }
            Spacer(Modifier.width(12.dp))
            PSwitch(r.on, r.set)
        }
        is CamSet.Choice -> Column(Modifier.fillMaxWidth().heightIn(min = 62.dp).clickable { choose(r) }.padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Center) {
            Text(r.title, color = Ink, fontSize = 16.sp)
            Text(r.options.getOrElse(r.index) { "" }, color = Accent, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
        }
        is CamSet.Action -> Row(Modifier.fillMaxWidth().heightIn(min = 62.dp).clickable { r.click() }.padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(r.title, color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
            if (r.content != null) r.content.invoke()
            else r.value?.let { Text(it, color = if (r.accent) Accent else Sub, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
        }
    }
}
