package com.umutk.pulse.extras.launcher

import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import kotlinx.coroutines.delay

/** The taskbar as three panels floating over the foot of a Linux desktop: the menu side, the pinned programs, the tray and the clock. */
internal object FloatBar {
    fun on(look: String) = look in LINUX_LOOKS && LauncherPrefs.lxOn("float.on", false)
    val height = 62.dp
}

private val floatFill = Color(0xD91E252E)
private val floatDot = Color(0xFF3B9EEA)

@Composable
private fun FloatPanel(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(modifier.shadow(10.dp, shape).clip(shape).background(floatFill).border(1.dp, Color(0x40C8D0DA), shape).height(48.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically, content = content)
}

@Composable
private fun FloatKey(onClick: () -> Unit, dot: Boolean = false, content: @Composable () -> Unit) {
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        content()
        if (dot) Box(Modifier.align(Alignment.BottomCenter).size(4.dp).clip(CircleShape).background(floatDot))
    }
}

@Composable
internal fun FloatTaskbar(state: LauncherState, look: String, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var now by remember { mutableStateOf(java.util.Date()) }
    LaunchedEffect(Unit) { while (true) { now = java.util.Date(); delay(10_000) } }
    val pinned = remember(state.dock, LauncherPrefs.lx) {
        val base = RingBar.fixed().filter { it.iconKey in setOf("folder", "globe", "terminal") }
        base + state.dock.filter { a -> base.none { it.pkg == a.pkg } }.take(6)
    }
    fun settings(action: String) { runCatching { ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    Row(modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        FloatPanel {
            FloatKey({ LauncherSession.startOpen = !LauncherSession.startOpen }) { MixLogo(look, 24.dp) { PIcon("apps", floatDot, 22.dp) } }
            FloatKey({ LinuxDesk.showDesktop(look) }) { Box(Modifier.size(18.dp, 14.dp).border(1.5.dp, Color.White, RoundedCornerShape(2.dp))) }
            FloatKey({ LinuxDesk.go(LinuxDesk.ws + 1) }) { Text("${LinuxDesk.ws + 1}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
        }
        Box(Modifier.weight(1f).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
            FloatPanel {
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    pinned.forEach { app ->
                        val route = app.pkg.removePrefix("pulse:x:")
                        FloatKey({ if (app.pkg.startsWith("pulse:")) openDesktopItem(ctx, app.pkg, look) else state.open(app) }, dot = DesktopWindows.list.any { it.start == route }) {
                            LaunchAppPicture(app, 26.dp, floatDot, Color.White)
                        }
                    }
                }
            }
        }
        FloatPanel {
            FloatKey({ settings(Settings.ACTION_WIFI_SETTINGS) }) { PIcon("wifi", Color.White, 18.dp) }
            FloatKey({ runCatching { (ctx.getSystemService(android.content.Context.AUDIO_SERVICE) as AudioManager).adjustVolume(AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI) } }) { PIcon("volume", Color.White, 18.dp) }
            Column(Modifier.clip(RoundedCornerShape(9.dp)).clickable { openDesktopItem(ctx, "pulse:x:calendar", look) }.padding(horizontal = 6.dp, vertical = 4.dp), horizontalAlignment = Alignment.End) {
                Text(DateFormat.getTimeFormat(ctx).format(now), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(DateFormat.format("d MMM", now).toString(), color = Color(0xFFB9C4D0), fontSize = 10.sp, maxLines = 1)
            }
        }
    }
}
