package com.umutk.pulse.extras.ytx

import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.PRadio
import com.umutk.pulse.tr

/** Small player options: chapters and the screen's refresh rate while a video plays. */
object PlayerExtras {
    private fun prefs() = YTXTubeApplication.appContext.getSharedPreferences("ytx_extras", Context.MODE_PRIVATE)

    private val chaptersState by lazy { mutableStateOf(prefs().getBoolean("chapters", true)) }
    val chapters: Boolean get() = chaptersState.value
    fun updateChapters(v: Boolean) { chaptersState.value = v; prefs().edit().putBoolean("chapters", v).apply() }

    private val calmState by lazy { mutableStateOf(prefs().getBoolean("calm_refresh", true)) }
    /** A playing video does not hold the screen at its highest refresh rate. */
    val calmRefresh: Boolean get() = calmState.value
    fun updateCalmRefresh(v: Boolean) { calmState.value = v; prefs().edit().putBoolean("calm_refresh", v).apply() }
}

data class Chapter(val title: String, val startMs: Long)

private fun current(list: List<Chapter>, positionMs: Long) = list.indexOfLast { it.startMs <= positionMs }.coerceAtLeast(0)

@Composable
private fun ChapterRows(state: PlayerState, list: List<Chapter>, onPicked: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val now by remember(list) { derivedStateOf { current(list, state.positionMs) } }
    Column(Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
        list.forEachIndexed { i, chapter ->
            Row(Modifier.fillMaxWidth().clickable { state.seekTo(chapter.startMs); onPicked() }.padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(formatDuration(chapter.startMs), color = c.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(chapter.title, color = if (i == now) c.primary else c.onSurface, fontSize = 13.5.sp, fontWeight = if (i == now) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }
}

/** Under the video's details: the chapter playing now; opened, all of them. Nothing for a video without chapters. */
@Composable
internal fun ChaptersCard(state: PlayerState, list: List<Chapter>) {
    if (!PlayerExtras.chapters || list.size < 2) return
    val c = MaterialTheme.colorScheme
    var open by remember(list) { mutableStateOf(false) }
    val now by remember(list) { derivedStateOf { current(list, state.positionMs) } }
    Column(
        Modifier.padding(top = 16.dp).fillMaxWidth().clip(RoundedCornerShape(if (YtxLook.windows) YtxLook.pTheme().radius else 20.dp))
            .background(c.surfaceContainerHigh).animateContentSize().padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("listView", c.onSurface, 18.dp)
            Text(list.getOrNull(now)?.title.orEmpty(), color = c.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
            Text("${now + 1}/${list.size}", color = c.onSurfaceVariant, fontSize = 12.sp)
            PIcon("chevron", c.onSurfaceVariant, 16.dp, Modifier.padding(start = 6.dp).graphicsLayer { rotationZ = if (open) 0f else -90f })
        }
        if (open) ChapterRows(state, list) {}
    }
}

@Composable
internal fun ChaptersDialog(state: PlayerState, onDismiss: () -> Unit) {
    val c = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Chapters", "Bölümler"), fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = { ChapterRows(state, state.details?.chapters.orEmpty(), onDismiss) },
        confirmButton = { TextButton(onDismiss) { Text(tr("Close", "Kapat"), color = c.primary) } },
        containerColor = c.surfaceContainerHighest,
    )
}

@Composable
internal fun SleepTimerDialog(onDismiss: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val options = listOf(0 to tr("Off", "Kapalı"), -1 to tr("End of video", "Video sonu")) + listOf(10, 15, 30, 45, 60, 90).map { it to "$it " + tr("min", "dk") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Sleep timer", "Uyku zamanlayıcı"), fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { (value, label) ->
                    val on = if (value == 0) SleepTimer.endAt == 0L && !SleepTimer.atVideoEnd else value == -1 && SleepTimer.atVideoEnd
                    fun pick() {
                        when (value) { 0 -> SleepTimer.off(); -1 -> SleepTimer.untilVideoEnd(); else -> SleepTimer.start(value) }
                        onDismiss()
                    }
                    Row(Modifier.fillMaxWidth().clickable { pick() }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        PRadio(on) { pick() }
                        Text(label, color = c.onSurface, fontSize = 15.sp, modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onDismiss) { Text(tr("Cancel", "Vazgeç"), color = c.primary) } },
        containerColor = c.surfaceContainerHighest,
    )
}
