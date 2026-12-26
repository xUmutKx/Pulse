package com.umutk.pulse.extras.ytx

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import android.content.Context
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
import androidx.compose.ui.graphics.Color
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
    val now by remember(list) { derivedStateOf { current(list, state.positionMs) } }
    val rows = rememberLazyListState((current(list, state.positionMs) - 1).coerceAtLeast(0))
    LazyColumn(Modifier.fillMaxWidth(), rows) {
        itemsIndexed(list) { i, chapter -> val on = i == now
            Row(Modifier.fillMaxWidth().padding(vertical = 1.dp).clip(RoundedCornerShape(12.dp)).background(if (on) Color(0xFF2A2A2D) else Color.Transparent).clickable { state.seekTo(chapter.startMs); onPicked() }.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(chapter.title, color = Color.White, fontSize = 14.5.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(formatDuration(chapter.startMs), color = Color(0xFF9A9A9E), fontSize = 11.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 12.dp))
                if (on) PIcon("check", Color.White, 17.dp, Modifier.padding(start = 8.dp))
            }
        }
    }
}

/** Inside the player, right beside the time: the chapter being played (or dragged to). A tap opens all of them. Nothing for a video without chapters. */
@Composable
internal fun ChapterLabel(state: PlayerState, modifier: Modifier = Modifier, color: Color = Color.White, preview: () -> Long? = { state.scrubPreviewMs }, onOpen: () -> Unit) {
    val list = state.details?.chapters.orEmpty()
    if (!PlayerExtras.chapters || list.size < 2) return
    val now by remember(list) { derivedStateOf { current(list, preview() ?: state.positionMs) } }
    Row(modifier.clip(RoundedCornerShape(if (YtxLook.windows) YtxLook.pTheme().radius else 14.dp)).clickable(onClick = onOpen).padding(horizontal = 6.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("·  " + list.getOrNull(now)?.title.orEmpty(), color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        PIcon("chevron", color.copy(alpha = 0.8f), 12.dp, Modifier.padding(start = 3.dp).graphicsLayer { rotationZ = -90f })
    }
}

/** The chapters, pure black: from the bottom of an upright screen, as the comments come; on a screen lying on its side a panel along the right edge, the video in view beside it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChaptersDialog(state: PlayerState, onDismiss: () -> Unit) {
    val list = state.details?.chapters.orEmpty(); val conf = LocalConfiguration.current
    @Composable fun Head(close: () -> Unit) = Row(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(tr("Chapters", "Bölümler"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
        Text("${list.size}", color = Color(0xFF9A9A9E), fontSize = 11.sp, modifier = Modifier.padding(end = 8.dp))
        Box(Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF1C1C1E)).clickable(onClick = close), contentAlignment = Alignment.Center) { PIcon("close", Color.White, 16.dp) }
    }
    if (conf.screenWidthDp > conf.screenHeightDp) { ChaptersSide(onDismiss) { close -> Head(close); ChapterRows(state, list, close) }; return }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Color.Black, contentColor = Color.White, sheetMaxWidth = 520.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), scrimColor = Color.Black.copy(alpha = .35f), tonalElevation = 0.dp,
        dragHandle = { Box(Modifier.padding(vertical = 8.dp).size(36.dp, 4.dp).clip(CircleShape).background(Color(0xFF4A4A4E))) }) {
        Column(Modifier.fillMaxWidth().heightIn(max = (conf.screenHeightDp * .56f).dp).padding(start = 16.dp, end = 12.dp, bottom = 12.dp)) { Head(onDismiss); ChapterRows(state, list, onDismiss) }
    }
}

/** A black panel that slides in along the right edge of the screen, as tall as the screen; a touch beside it, Back or a pull to the right sends it away. */
@Composable
private fun ChaptersSide(onDismiss: () -> Unit, content: @Composable (close: () -> Unit) -> Unit) {
    androidx.compose.ui.window.Dialog(onDismiss, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = androidx.compose.ui.platform.LocalView.current; val scope = androidx.compose.runtime.rememberCoroutineScope(); val off = remember { androidx.compose.animation.core.Animatable(1f) }
        androidx.compose.runtime.DisposableEffect(view) {
            // the video beside it stays as bright as it was, and full screen stays full screen
            (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.let { w -> w.setDimAmount(0f); w.setWindowAnimations(0)
                androidx.core.view.WindowCompat.getInsetsController(w, view).apply { systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE; hide(androidx.core.view.WindowInsetsCompat.Type.systemBars()) } }
            onDispose { }
        }
        androidx.compose.runtime.LaunchedEffect(Unit) { off.animateTo(0f, androidx.compose.animation.core.tween(220)) }
        var leaving by remember { mutableStateOf(false) }
        fun close() { if (!leaving) { leaving = true; scope.launch { off.animateTo(1f, androidx.compose.animation.core.tween(170)); onDismiss() } } }
        androidx.activity.compose.BackHandler { close() }
        Box(Modifier.fillMaxSize().clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { close() }, contentAlignment = Alignment.CenterEnd) {
            Column(Modifier.fillMaxHeight().widthIn(max = 360.dp).fillMaxWidth(.46f).graphicsLayer { translationX = off.value * size.width }.clip(RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)).background(Color.Black)
                .pointerInput(Unit) { detectHorizontalDragGestures(onDragEnd = { if (off.value > .28f) close() else scope.launch { off.animateTo(0f) } }, onDragCancel = { scope.launch { off.animateTo(0f) } }) { c, d -> c.consume(); scope.launch { off.snapTo((off.value + d / size.width).coerceIn(0f, 1f)) } } }
                .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { }
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.End)).padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 8.dp)) { content(::close) }
        }
    }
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
