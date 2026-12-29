package com.umutk.pulse.extras.maps

import android.content.Context
import android.location.Location
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.tr

/** The phone in the hand tells a turn: one short beat when it comes near, two strong ones when it is there, three at the stop to get off or at the end. */
internal object NavBuzz {
    fun on(c: Context) = c.getSharedPreferences("maps", 0).getBoolean("nav_buzz", true)
    fun set(c: Context, on: Boolean) = c.getSharedPreferences("maps", 0).edit().putBoolean("nav_buzz", on).apply()
    fun go(c: Context, beats: Int) {
        if (!on(c)) return
        runCatching {
            val v = c.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
            val one = if (beats == 1) 180L else 320L
            val times = LongArray(beats * 2) { if (it == 0) 0L else if (it % 2 == 1) one else 160L }
            // as an alarm: it is felt with the sound off and with the screen off too
            val how = android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_ALARM).build()
            @Suppress("DEPRECATION")
            if (android.os.Build.VERSION.SDK_INT >= 26) v.vibrate(android.os.VibrationEffect.createWaveform(times, -1), how) else v.vibrate(times, -1, how)
        }
    }
}

/** The voice and the vibration of the navigation, each with its switch. */
@Composable
internal fun NavSoundRows(c: Context, ink: Color, muted: Boolean, mute: (Boolean) -> Unit) {
    var buzz by remember { mutableStateOf(NavBuzz.on(c)) }
    @Composable fun row(icon: String, name: String, on: Boolean, set: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, ink, 22.dp); Text(name, color = ink, fontSize = 16.sp, modifier = Modifier.weight(1f).padding(start = 12.dp)); PSwitch(on, set) }
    row("voice", tr("Voice", "Ses"), !muted) { mute(!it) }
    row("vibrate", tr("Vibration", "Titreşim"), buzz) { buzz = it; NavBuzz.set(c, it); if (it) NavBuzz.go(c, 1) }
    // the alarm before the stop to get off at: on or off, with a sound too, and how many stops before
    var wake by remember { mutableStateOf(RideAlarm.on(c)) }; var loud by remember { mutableStateOf(RideAlarm.loud(c)) }; var early by remember { mutableStateOf(RideAlarm.ahead(c)) }
    row("bell", tr("Get-off alarm", "İniş alarmı"), wake) { wake = it; RideAlarm.set(c, it) }
    if (wake) {
        row("volume", tr("Alarm sound", "Alarm sesi"), loud) { loud = it; RideAlarm.setLoud(c, it) }
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            MapGlyph("bus", ink, 22.dp); Text(tr("Stops before", "Kaç durak önce"), color = ink, fontSize = 16.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
            for (n in 1..3) Row(Modifier.clickable { early = n; RideAlarm.setAhead(c, n) }.padding(horizontal = 5.dp), verticalAlignment = Alignment.CenterVertically) { com.umutk.pulse.PRadio(early == n) { early = n; RideAlarm.setAhead(c, n) }; Text("$n", color = ink, fontSize = 15.sp, modifier = Modifier.padding(start = 4.dp)) }
        }
    }
}

/** The next turn as the small window shows it: what to do as a sign, how far, and the street or the stop. Its letters keep their size whatever the phone's text size. */
@Composable
internal fun PipTurn(r: Route?, stepIdx: Int, me: Location?, modifier: Modifier) {
    val st = r?.steps?.getOrNull(stepIdx) ?: return
    val ride = r.legs.getOrNull(RideNow.riding(r, stepIdx, me))
    if (ride != null) { val k = LocalDensity.current; fun small(v: Float) = with(k) { v.dp.toSp() }
        Row(modifier.fillMaxWidth().background(Color(0xE6000000)).padding(horizontal = 7.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            MapGlyph(glyphOf(ride.mode), Color.White, 20.dp)
            Column(Modifier.padding(start = 6.dp)) { Text(tr("Get off: ", "İn: ") + ride.to, color = Color.White, fontSize = small(12.5f), fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis); val more = RideNow.line(ride, me); if (more.isNotEmpty()) Text(more, color = Color(0xFFB8C4D6), fontSize = small(10.5f), maxLines = 1) } }
        return }
    val leg = r.legs.getOrNull(st.leg)?.takeIf { it.line.isNotBlank() }
    val d = LocalDensity.current; fun size(v: Float) = with(d) { v.dp.toSp() }
    Column(modifier.fillMaxWidth().background(Color(0xE6000000)).padding(horizontal = 7.dp, vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NavTop.Mark(r, stepIdx, 24.dp)
            if (me != null) Text(MapNav.distText(NavTop.left(r, stepIdx, me)), color = Color.White, fontSize = size(16f), fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(start = 5.dp).weight(1f))
            if (leg != null) Text(leg.line, color = Color.Black, fontSize = size(11f), fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.background(Color.White, androidx.compose.foundation.shape.RoundedCornerShape(4.dp)).padding(horizontal = 4.dp))
        }
        NavExtras.LanesRow(st, 24.dp, Modifier.padding(vertical = 2.dp))
        val what = if (leg == null) st.text else listOf(leg.dep, leg.from).filter { it.isNotBlank() }.joinToString(" · ")
        Text(what, color = Color.White, fontSize = size(10.5f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (leg != null && leg.to.isNotBlank()) Text("→ " + leg.to, color = Color(0xFFB8C4D6), fontSize = size(10.5f), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
