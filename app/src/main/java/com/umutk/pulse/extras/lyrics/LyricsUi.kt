package com.umutk.pulse.extras.lyrics

import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.runtime.mutableIntStateOf
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import com.umutk.pulse.PCard
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.PLoader
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.umutk.pulse.T
import androidx.compose.ui.draw.blur
import com.umutk.pulse.tr
import kotlinx.coroutines.delay

/** Lyric lines: synced ones follow [positionMs] (pass -1 for no highlight) and tap seeks when [onSeek] is set; unsynced ones just scroll. */
@Composable
fun LyricsView(result: LyricsResult, positionMs: Long, onSeek: ((Long) -> Unit)?, modifier: Modifier = Modifier, mark: String = "", onDark: Boolean = false, blurFar: Boolean = onDark) {
    // on the dark sheet the lines are white (the look's own greys vanish on black); elsewhere the look's colours
    val hi = if (onDark) Color.White else MaterialTheme.colorScheme.primary
    val lo = if (onDark) Color.White.copy(alpha = .58f) else T.sub
    val state = rememberLazyListState()
    // the setting's size for lines with their times (4 below what it was), 4 below that for lines without times (8 below what it was); always bold
    val base = com.umutk.pulse.extras.music.MusicSettings.lyricsFont(androidx.compose.ui.platform.LocalContext.current).coerceIn(12, 30) + (if (result.synced) 0 else -4)
    val wordMode = com.umutk.pulse.extras.lyrics.LiveLyrics.wordSync(androidx.compose.ui.platform.LocalContext.current)
    val wordAuto = com.umutk.pulse.extras.lyrics.LiveLyrics.wordAuto(androidx.compose.ui.platform.LocalContext.current)
    @Suppress("NAME_SHADOWING") val result = remember(result, wordMode, wordAuto) { if (wordMode && wordAuto) com.umutk.pulse.extras.lyrics.LiveLyrics.withWords(result) else result }
    val cur = if (result.synced && positionMs >= 0) result.lines.indexOfLast { it.timeMs <= positionMs } else -1
    // the lines follow the song until the person scrolls them; they stay where they were left, and following starts again
    // once the person scrolls the line being sung back into view
    var follow by remember { mutableStateOf(true) }
    var autoMoving by remember { mutableStateOf(false) }
    val dragged by state.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(dragged) { if (dragged) follow = false }
    LaunchedEffect(state.isScrollInProgress, cur) {
        if (!state.isScrollInProgress && !follow && cur >= 0) {
            val vis = state.layoutInfo.visibleItemsInfo
            val inner = if (vis.size > 4) vis.drop(1).dropLast(1) else vis
            if (inner.any { it.index == cur }) follow = true
        }
    }
    LaunchedEffect(cur, follow) { if (cur >= 0 && follow && !dragged) { autoMoving = true; runCatching { state.animateScrollToItem(maxOf(0, cur - 2), 0) }; autoMoving = false } }
    // the words (or syllables) of the line being sung fill in one by one; between two reports of the player (about four a second) the position runs on by itself, so the fill is smooth
    val animate = wordMode && mark.isBlank() && positionMs >= 0 && result.lines.getOrNull(cur)?.words?.isNotEmpty() == true
    var anchor by remember { androidx.compose.runtime.mutableLongStateOf(positionMs) }
    var anchorAt by remember { androidx.compose.runtime.mutableLongStateOf(System.nanoTime()) }
    LaunchedEffect(positionMs) { anchor = positionMs; anchorAt = System.nanoTime() }
    val smooth by androidx.compose.runtime.produceState(positionMs, animate) {
        value = positionMs
        if (animate) while (true) {
            androidx.compose.runtime.withFrameNanos { }
            value = anchor + ((System.nanoTime() - anchorAt) / 1_000_000L).coerceIn(0L, 450L)
        }
    }
    // a line must fit the width, also the one being sung (it grows a little): the size shrinks for a long word, and the text keeps a margin for the growth
    androidx.compose.foundation.layout.BoxWithConstraints(modifier) {
    val avail = maxWidth.value * 0.88f
    // the top and bottom edges fade out slowly (a long, soft fade, not a hard cut)
    LazyColumn(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color.Transparent, .06f to Color.Black.copy(alpha = .35f), .2f to Color.Black, .88f to Color.Black, 1f to Color.Transparent),
                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
        }, state = state) {
        itemsIndexed(result.lines) { i, l ->
            val on = i == cur
            if (l.text.isEmpty()) Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) { com.umutk.pulse.extras.ui.TIcon("note", lo, 20.dp) } else {
                // the line being sung grows and takes the accent, the others fade with their distance from it (all eased, none jumps)
                // Apple Music-like motion (after BitChord / am-lyrics): springs, the far lines a little smaller, softer and blurred by their distance
                val spring = androidx.compose.animation.core.spring<Float>(dampingRatio = .82f, stiffness = 180f)
                val scale by androidx.compose.animation.core.animateFloatAsState(if (on) 1.1f else if (cur >= 0 && onDark) .96f else 1f, spring, label = "lyScale")
                val tone by androidx.compose.animation.animateColorAsState(if (on) hi else lo, androidx.compose.animation.core.tween(300), label = "lyTone")
                val dist = if (cur < 0) 0 else kotlin.math.abs(i - cur)
                val fade by androidx.compose.animation.core.animateFloatAsState(if (cur < 0 || on) 1f else (1f - .13f * dist).coerceAtLeast(.85f), spring, label = "lyFade")
                val soft by androidx.compose.animation.core.animateFloatAsState(if (blurFar && follow && cur >= 0 && !on) minOf(dist, 4) * .9f else 0f, spring, label = "lyBlur")
                // the lines below the sung one follow it a moment later, one after another, like a wave
                val wave = remember { androidx.compose.animation.core.Animatable(0f) }
                LaunchedEffect(cur) {
                    if (onDark && cur >= 0 && i > cur && i - cur <= 6) {
                        wave.snapTo(14f); kotlinx.coroutines.delay(45L * (i - cur))
                        wave.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = .7f, stiffness = 160f))
                    }
                }
                // the longest word sets the largest size that still fits (a bold letter is about .64 of its size wide)
                val longest = l.text.split(' ').maxOf { it.length }.coerceAtLeast(1)
                val fs = minOf(base.toFloat(), avail / (longest * 0.64f * 1.1f)).coerceAtLeast(12f)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        // the words of a line that has their times: the ones sung are lit as the line goes (when the setting is on)
                        if (on && wordMode && l.words.isNotEmpty() && mark.isBlank()) androidx.compose.ui.text.buildAnnotatedString {
                            val lineEnd = result.lines.getOrNull(i + 1)?.timeMs ?: (l.timeMs + 6000L)
                            l.words.forEachIndexed { k, w ->
                                // a word fills from its start to its end (its own end when the lyrics have it, else the start of the next word); a short word still takes a moment
                                val rawEnd = if (w.endMs > w.timeMs) w.endMs else l.words.getOrNull(k + 1)?.timeMs ?: lineEnd
                                val end = maxOf(rawEnd, w.timeMs + 300L)
                                val p = ((smooth - w.timeMs).toFloat() / (end - w.timeMs)).coerceIn(0f, 1f)
                                withStyle(androidx.compose.ui.text.SpanStyle(color = androidx.compose.ui.graphics.lerp(lo, hi, p))) { append(w.text) }
                            }
                        } else lyricMarked(l.text, mark, hi),
                        color = tone,
                        fontSize = fs.sp,
                        lineHeight = (fs * 1.3f).sp,
                        fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Bold,
                        // a soft dark edge: the words stay readable on a light or busy cover
                        style = if (onDark) androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = .7f), androidx.compose.ui.geometry.Offset(0f, 2f), 8f)) else androidx.compose.ui.text.TextStyle.Default,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(0.9f)
                            .then(if (onSeek != null && result.synced) Modifier.clickable { onSeek(l.timeMs) } else Modifier)
                            .padding(vertical = 8.dp)
                            .then(if (soft > .05f && android.os.Build.VERSION.SDK_INT >= 31) Modifier.blur(soft.dp, androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded) else Modifier)
                            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = fade; translationY = wave.value * density },
                    )
                }
            }
        }
    }
    }
}

/** Search box plus results: each hit shows the line before, the matching line and the line after. */
@Composable
fun LyricsSearchScreen(onOpen: (LyricHit) -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var q by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<LyricHit>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    BackHandler(onBack = onClose)
    LaunchedEffect(q) {
        done = false
        if (q.trim().length < 3) { hits = emptyList(); busy = false; return@LaunchedEffect }
        delay(600)
        busy = true
        // the phone's lyrics first (instant), then the online catalogue added under them
        hits = Lyrics.searchByText(ctx, q, online = false)
        done = true
        hits = Lyrics.searchByText(ctx, q)
        busy = false
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { PIcon("back", T.text, 22.dp) }
            PField(q, { q = it }, tr("Lyrics", "Söz"), Modifier.weight(1f))
            if (busy) PLoader(Modifier.padding(start = 8.dp))
        }
        if (done && hits.isEmpty() && !busy) Box(Modifier.fillMaxSize(), Alignment.Center) { PIcon("search", T.sub, 40.dp) }
        LazyColumn(Modifier.weight(1f).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(hits) { h ->
                PCard(Modifier.fillMaxWidth().clickable { onOpen(h) }) {
                    Text(listOf(h.artist, h.title).filter { it.isNotBlank() }.joinToString(" - "), color = T.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    // the hit reads like the lyrics view: centred lines, matched line in the active colour
                    h.before?.let { Text(it, color = T.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), maxLines = 2, overflow = TextOverflow.Ellipsis) }
                    Text(h.line, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), maxLines = 3, overflow = TextOverflow.Ellipsis)
                    h.after?.let { Text(it, color = T.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), maxLines = 2, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
    }
}

/** Swipe up that starts in the lower part of the element (the album art) calls [onTrigger]. */
@Composable
fun Modifier.lyricsSwipeUp(onTrigger: () -> Unit): Modifier {
    val fire by rememberUpdatedState(onTrigger)
    val reach = with(LocalDensity.current) { 72.dp.toPx() }
    return pointerInput(Unit) {
        var startY = 0f
        var sum = 0f
        detectVerticalDragGestures(
            onDragStart = { startY = it.y; sum = 0f },
            onDragEnd = { if (startY > size.height * 0.55f && sum < -reach) fire() },
            onDragCancel = { sum = 0f },
            onVerticalDrag = { _, d -> sum += d },
        )
    }
}

/** Lyrics over the album art. Fills its parent: put it in a Box on top of the cover. Searches online when the device has none. */
@Composable
fun LyricsSheet(
    title: String, artist: String, album: String?, durationMs: Long, localPath: String?, positionMs: Long,
    onDismiss: () -> Unit, onSeek: ((Long) -> Unit)? = null, modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    var res by remember { mutableStateOf<LyricsResult?>(null) }
    var busy by remember { mutableStateOf(true) }
    // the sheet rises from the bottom and sinks back the same way; y is how far it sits below its rest position, in px
    val scope = rememberCoroutineScope()
    val y = remember { Animatable(0f) }
    var height by remember { mutableFloatStateOf(0f) }
    var entered by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    fun close() {
        if (closing) return
        closing = true
        scope.launch { y.animateTo(height, tween(300, easing = FastOutLinearInEasing)); onDismiss() }
    }
    fun settle() { scope.launch { y.animateTo(0f, tween(280, easing = FastOutSlowInEasing)) } }
    BackHandler { close() }
    LaunchedEffect(height) {
        if (height > 0f && !entered) {
            entered = true
            y.snapTo(height)
            y.animateTo(0f, tween(420, easing = FastOutSlowInEasing))
        }
    }
    // when the last timed line is over, the lyrics step aside and the cover shows again
    val lastMs = res?.takeIf { it.synced }?.lines?.lastOrNull { it.timeMs >= 0 }?.timeMs
    // only when the song really ran through the lyrics while they were open: opening them past the last line must not close them again
    var wasBefore by remember { mutableStateOf(false) }
    LaunchedEffect(lastMs, positionMs <= (lastMs ?: 0L)) { if (lastMs != null && positionMs <= lastMs) wasBefore = true }
    LaunchedEffect(lastMs != null && positionMs > lastMs + 6000) { if (lastMs != null && wasBefore && positionMs > lastMs + 6000 && !closing) close() }
    // the names the search uses; the fields below the "No lyrics" note change them
    var qTitle by remember(title) { mutableStateOf(title) }
    var qArtist by remember(artist) { mutableStateOf(artist) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(title, artist, localPath, attempt) {
        busy = true; res = null
        val r = if (attempt == 0) {
            // the notification finds lyrics under the file's own title with no artist; the same second try here
            Lyrics.forTrack(ctx, title, artist, album, durationMs, localPath) ?: title.takeIf { " - " in it }?.let { Lyrics.forTrack(ctx, it.substringAfter(" - "), it.substringBefore(" - "), album, durationMs, localPath) }
        } else Lyrics.forTrack(ctx, qTitle, qArtist, album, durationMs, null)
        res = r
        busy = false
        // found online: written beside the song when the settings say so
        if (r != null && localPath != null && r.source in setOf("lrclib", "ovh", "cache")) withContext(Dispatchers.IO) {
            Lyrics.keep(localPath, r)
        }
    }
    Box(
        modifier.fillMaxSize()
            .onSizeChanged { height = it.height.toFloat() }
            // hidden until its height is known, so it does not flash at rest before it rises
            .alpha(if (entered) 1f else 0f)
            .offset { IntOffset(0, y.value.roundToInt()) }
            .background(Color.Black.copy(alpha = .92f))
            // a downward drag moves the sheet with the finger; past a quarter of its height it closes, else it springs back
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = { if (y.value > height * .25f) close() else settle() },
                    onDragCancel = { settle() },
                    onVerticalDrag = { c, d -> c.consume(); scope.launch { y.snapTo((y.value + d).coerceAtLeast(0f)) } },
                )
            },
    ) {
        val r = res
        when {
            r != null -> LyricsView(r, positionMs, onSeek, Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 48.dp), onDark = true)
            busy -> Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                PLoader()
                Text(tr("Searching for lyrics…", "Sözler aranıyor…"), color = Color.White.copy(alpha = .7f), fontSize = 14.sp, modifier = Modifier.padding(top = 12.dp))
            }
            // the keyboard of the search fields pushes this part up instead of covering it
            else -> Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                PIcon("book", Color.White.copy(alpha = .6f), 40.dp)
                Text(tr("No lyrics found", "Söz bulunamadı"), color = Color.White.copy(alpha = .7f), fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp, bottom = if (Lyrics.lastError == null) 12.dp else 2.dp))
                Lyrics.lastError?.let { Text(tr("Network: ", "Ağ: ") + it, color = Color.White.copy(alpha = .5f), fontSize = 11.sp, modifier = Modifier.padding(bottom = 12.dp)) }
                // another spelling of the song or the artist, then search again
                @Composable fun field(v: String, hint: String, on: (String) -> Unit) = androidx.compose.foundation.text.BasicTextField(
                    v, on, singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 15.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).background(Color.White.copy(alpha = .1f), androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
                    decorationBox = { inner -> if (v.isEmpty()) Text(hint, color = Color.White.copy(alpha = .4f), fontSize = 15.sp); inner() })
                field(qArtist, tr("Artist", "Sanatçı")) { qArtist = it }
                field(qTitle, tr("Song", "Şarkı")) { qTitle = it }
                Text(tr("Search again", "Tekrar ara"), color = Color.Black, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp)
                    .background(Color.White, androidx.compose.foundation.shape.RoundedCornerShape(20.dp)).clickable { attempt++ }.padding(horizontal = 20.dp, vertical = 9.dp))
                // no lyrics anywhere: Pulse AI listens to the song on the phone and writes timed lyrics (a .lrc beside the song)
                if (localPath != null && com.umutk.pulse.extras.music.MusicSettings.aiLyrics(ctx)) AiLyricsButton(localPath, title, artist) { r -> res = r }
            }
        }
        IconButton(onClick = { close() }, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)) { PIcon("close", Color.White, 22.dp) }
    }
}

/** [text] with every word of [query] (words of 2+ letters, split on spaces and commas) in bold on a tinted background; the text itself when there is no query. */
fun lyricMarked(text: String, query: String, accent: androidx.compose.ui.graphics.Color): androidx.compose.ui.text.AnnotatedString {
    val words = query.lowercase().split(' ', ',').map { it.trim() }.filter { it.length >= 2 }.distinct()
    if (words.isEmpty()) return androidx.compose.ui.text.AnnotatedString(text)
    val low = text.lowercase()
    val hit = BooleanArray(text.length)
    words.forEach { w -> var i = low.indexOf(w); while (i >= 0) { for (k in i until minOf(i + w.length, hit.size)) hit[k] = true; i = low.indexOf(w, i + w.length) } }
    return androidx.compose.ui.text.buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            var j = i; while (j < text.length && hit[j] == hit[i]) j++
            if (hit[i]) withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.ExtraBold, background = accent.copy(alpha = .35f), color = androidx.compose.ui.graphics.Color.White)) { append(text.substring(i, j)) } else append(text.substring(i, j))
            i = j
        }
    }
}


/**
 * The AI button of the lyrics. The first time it explains what happens (Pulse AI listens on the phone; a speech model is downloaded once into
 * Download/PulseAI); without a speech model it opens Pulse AI's Models. Then the song is listened to, and the LRC is kept beside it and shown.
 */
@Composable
private fun AiLyricsButton(path: String, title: String, artist: String, onLyrics: (LyricsResult) -> Unit) {
    val ctx = LocalContext.current
    val sp = remember { ctx.getSharedPreferences("lyrics_ai", android.content.Context.MODE_PRIVATE) }
    var welcome by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    // Pulse AI lyrics are removed: this button never shows
    return
    // the lyrics service finished this song while the window was closed: the lyrics appear here
    val aiTick = LyricsBatchJob.doneTick
    val aiStart = remember { LyricsBatchJob.doneTick }
    androidx.compose.runtime.LaunchedEffect(aiTick) {
        if (aiTick > aiStart && LyricsBatchJob.lastPath == path && LyricsBatchJob.lastLrc.isNotEmpty()) Lyrics.fromText(LyricsBatchJob.lastLrc, "ai")?.let { onLyrics(it) }
    }
    val ready = remember(welcome, running) { com.umutk.pulse.extras.ai.Transcriber.ready(ctx) }
    Row(Modifier.padding(top = 10.dp).background(Color.White.copy(alpha = .14f), androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
        .clickable { if (!sp.getBoolean("welcomed", false) || !ready) welcome = true else running = true }.padding(horizontal = 18.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text("AI", color = Color.White, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Black, modifier = Modifier.padding(end = 8.dp))
        Text(tr("Make timed lyrics", "Zamanlı söz oluştur"), color = Color.White, fontSize = 14.sp)
    }
    if (note.isNotEmpty()) Text(note, color = Color.White.copy(alpha = .6f), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
    if (running) com.umutk.pulse.extras.ai.AiLyricsDialog(path, title, artist) { lrc ->
        running = false
        if (lrc != null) Lyrics.fromText(lrc, "ai")?.let { onLyrics(it); Thread { runCatching { Lyrics.keepText(path, lrc, "ai") } }.start() } ?: run { note = tr("No lyrics were made", "Söz oluşturulamadı") }
    }
    if (welcome) com.umutk.pulse.WinAlert(onDismissRequest = { welcome = false },
        title = { Text(tr("AI lyrics", "Yapay zekâ ile sözler")) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tr("Pulse AI listens to the song on this phone and writes its words with their times. Nothing is sent anywhere.",
                "Pulse AI şarkıyı bu telefonda dinler ve sözlerini zamanlarıyla yazar. Hiçbir şey dışarı gönderilmez."))
            Text(tr("It needs a speech model once (Whisper, 190-575 MB). It is downloaded into Download/PulseAI, not into the app's data, and other tools can use it too.",
                "Bir kez bir ses modeli gerekir (Whisper, 190-575 MB). Download/PulseAI klasörüne iner, uygulama verisine değil; başka araçlar da kullanabilir."))
            Text(tr("A song takes a few minutes. Music behind the voice can make some words wrong.", "Bir şarkı birkaç dakika sürer. Sesin arkasındaki müzik bazı kelimeleri yanlış yapabilir."), color = com.umutk.pulse.T.sub)
        } },
        confirmButton = { androidx.compose.material3.TextButton({
            welcome = false; sp.edit().putBoolean("welcomed", true).apply()
            if (ready) running = true else com.umutk.pulse.launchExtra(ctx, "com.umutk.pulse.ExtraToolActivity", "ai")
        }) { Text(if (ready) tr("Start", "Başla") else tr("Get a speech model", "Ses modeli indir")) } },
        dismissButton = { androidx.compose.material3.TextButton({ welcome = false }) { Text(tr("Cancel", "İptal")) } })
}
