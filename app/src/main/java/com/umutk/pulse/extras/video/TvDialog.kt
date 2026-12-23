package com.umutk.pulse.extras.video

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.PButton
import com.umutk.pulse.PIcon
import com.umutk.pulse.PLoader
import com.umutk.pulse.PSlider
import com.umutk.pulse.WinAlert
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The "Send to TV" window: the TVs found on the Wi-Fi (and the phone's screen mirroring as before); once sent, the remote control of
 * what plays there. [onSent] pauses the phone, [onBack] brings the phone to the place the TV had reached.
 */
@Composable
internal fun TvDialog(
    video: Uri, name: String, title: String, position: Long, sub: Uri?,
    onSent: () -> Unit, onBack: (Long) -> Unit, onMirror: () -> Unit, onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val w = LocalWindowLook.current
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<TvDevice>?>(null) }
    var round by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<TvStatus?>(null) }
    var drag by remember { mutableFloatStateOf(-1f) }
    val tv = TvCast.device
    LaunchedEffect(round) {
        list = null
        list = withContext(Dispatchers.IO) { runCatching { TvCast.search() }.getOrDefault(emptyList()) }
    }
    LaunchedEffect(tv) {
        status = null
        while (tv != null) {
            status = withContext(Dispatchers.IO) { runCatching { TvCast.status(tv) }.getOrNull() } ?: status
            delay(1000)
        }
    }
    fun order(job: () -> Unit) {
        scope.launch { error = withContext(Dispatchers.IO) { runCatching { job() }.exceptionOrNull()?.message.orEmpty() } }
    }
    WinAlert(
        onDismissRequest = onDismiss, containerColor = androidx.compose.ui.graphics.Color.Black,
        title = { Text(tv?.name ?: tr("Send to TV", "Televizyona gönder"), color = w.text) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                if (error.isNotEmpty()) Text(error, color = w.text, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
                if (tv != null) {
                    val s = status
                    val dur = s?.dur ?: 0L
                    val at = if (drag >= 0f) drag.toLong() else s?.pos ?: 0L
                    Text(clock(at) + " / " + clock(dur), color = w.text, fontSize = 16.sp)
                    if (dur > 0) PSlider(at.toFloat().coerceIn(0f, dur.toFloat()), { drag = it }, 0f..dur.toFloat(), modifier = Modifier.fillMaxWidth()) {
                        val to = drag.toLong()
                        if (drag >= 0f) order { TvCast.seek(tv, to) }
                        drag = -1f
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PButton("-10", Modifier.weight(1f), compact = true) { order { TvCast.seek(tv, at - 10_000) } }
                        PButton(if (s?.playing == false) tr("Play", "Oynat") else tr("Pause", "Duraklat"), Modifier.weight(1.4f), compact = true) {
                            order { if (s?.playing == false) TvCast.play(tv) else TvCast.pause(tv) }
                        }
                        PButton("+10", Modifier.weight(1f), compact = true) { order { TvCast.seek(tv, at + 10_000) } }
                    }
                    Spacer(Modifier.height(8.dp))
                    PButton(tr("Stop and watch here", "Durdur, burada izle"), Modifier.fillMaxWidth(), compact = true) {
                        order { TvCast.stop() }
                        onBack(at)
                    }
                } else {
                    val found = list
                    if (found == null || busy) Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) { PLoader() }
                    else {
                        if (found.isEmpty()) Text(tr("No TV found on this Wi-Fi", "Bu Wi-Fi'da televizyon bulunamadı"), color = w.sub, fontSize = 13.sp)
                        found.forEach { d ->
                            Row(Modifier.fillMaxWidth().clickable {
                                busy = true; error = ""
                                scope.launch {
                                    val failed = withContext(Dispatchers.IO) { runCatching { TvCast.send(ctx, d, video, name, title, position, sub) }.exceptionOrNull() }
                                    busy = false
                                    if (failed == null) onSent() else { error = failed.message ?: failed.javaClass.simpleName; TvCast.stop() }
                                }
                            }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                PIcon("video", w.text, 22.dp); Spacer(Modifier.width(10.dp)); Text(d.name, color = w.text, fontSize = 14.sp)
                            }
                        }
                        Row(Modifier.fillMaxWidth().clickable { round++ }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            PIcon("search", w.text, 22.dp); Spacer(Modifier.width(10.dp)); Text(tr("Search again", "Yeniden ara"), color = w.text, fontSize = 14.sp)
                        }
                    }
                    Row(Modifier.fillMaxWidth().clickable(onClick = onMirror).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon("phone", w.text, 22.dp); Spacer(Modifier.width(10.dp)); Text(tr("Screen mirroring", "Ekran yansıtma"), color = w.text, fontSize = 14.sp)
                    }
                }
            }
        },
        confirmButton = { PButton(tr("Close", "Kapat"), compact = true, onClick = onDismiss) },
    )
}
