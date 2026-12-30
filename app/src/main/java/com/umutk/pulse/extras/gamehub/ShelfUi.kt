package com.umutk.pulse.extras.gamehub

import androidx.compose.ui.graphics.asAndroidBitmap
import kotlinx.coroutines.async
import androidx.compose.runtime.collectAsState
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import android.content.Context
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.umutk.pulse.extras.blackout.Privilege
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.foundation.horizontalScroll

/*
 * The shelf look of Game Hub. The idea (a shelf of game boxes you can turn in your hands, open, and take the disc out of) comes from Boxshelf
 * (https://github.com/sassiestrhihno/boxshelf-source, GPL-3.0); this is Pulse's own drawing of it in Compose, with no code taken over:
 * the shelf is a pager of box art, the case is two layers that turn on their own edges, and every moving part is one graphics layer, so a
 * long library stays smooth.
 */

/** The wood of the shelf plank. */
private val WOOD = Brush.verticalGradient(listOf(Color(0xFF7A5638), Color(0xFF4A3322), Color(0xFF2E1F15)))

@Composable
internal fun ShelfView(games: List<GameRow>, hidden: Set<String>, pal: Pal, onPlay: (GameRow) -> Unit, onDetails: (GameRow) -> Unit) {
    val ctx = LocalContext.current
    var racks by remember { mutableStateOf(prefs(ctx).getBoolean("shelfRacks", false)) }
    var inspect by remember { mutableStateOf<GameRow?>(null) }
    val times by produceState<Map<String, Long>>(emptyMap()) {
        value = withContext(Dispatchers.IO) { runCatching { playTimes(ctx, 7) }.getOrDefault(emptyMap()) }
    }
    Box(Modifier.fillMaxSize()) {
        if (racks) Racks(games, hidden, pal) { inspect = it }
        else Coverflow(games, hidden, pal, times, onOpen = { inspect = it }, onPlay = onPlay, onDetails = onDetails)
        // the two ways to see the shelf: one box at a time, or the racks of three
        Box(
            Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 98.dp).size(40.dp).clip(CircleShape).background(pal.card)
                .clickable { racks = !racks; prefs(ctx).edit().putBoolean("shelfRacks", racks).apply() },
            contentAlignment = Alignment.Center,
        ) { FluentIcon(if (racks) "listView" else "gridView", pal.text, 20.dp) }
    }
    inspect?.let { g -> CaseInspect(g, pal, onClose = { inspect = null }, onPlay = { onPlay(g) }, onDetails = { inspect = null; onDetails(g) }) }
}

@Composable
private fun ShelfPill(label: String, filled: Boolean, pal: Pal, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(20.dp)).background(if (filled) pal.accent else pal.card).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = if (filled) pal.bg else pal.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
}

/**
 * One game case on the shelf, as a retail case: a dark band on top with its label, the spine down the left with the title running up it, and the
 * cover (the store picture, one you chose, or the app icon with the name) filling the rest, with a gloss over it.
 */
@Composable
private fun BoxArt(g: GameRow, pal: Pal, hidden: Boolean, modifier: Modifier = Modifier) {
    Row(modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xFF0F1216))) {
        // the spine
        BoxWithConstraints(Modifier.fillMaxHeight().width(13.dp).background(Brush.horizontalGradient(listOf(Color(0xFF07090B), Color(0xFF2A3038)))), contentAlignment = Alignment.Center) {
            Text(g.name, color = Color.White.copy(alpha = .8f), fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                modifier = Modifier.requiredWidth(maxHeight - 10.dp).graphicsLayer { rotationZ = -90f })
        }
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Box(Modifier.fillMaxWidth().height(17.dp).background(Color(0xFF22272E)).padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                Text(tr("GAME", "OYUN"), color = Color.White.copy(alpha = .6f), fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                GameCover(g.pkg, pal, wide = false, title = g.name)
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color.White.copy(alpha = .14f), Color.Transparent, Color.Transparent))))
                // hidden from the phone (its home screen and app list): a small mark in the corner, the picture stays clear
                if (hidden) Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(18.dp).clip(CircleShape).background(Color.Black.copy(alpha = .6f)), contentAlignment = Alignment.Center) { FluentIcon("eyeOff", Color.White, 11.dp) }
            }
        }
    }
}

/** The shelf as a row you swipe along: the box in the middle stands square, the ones beside it turn away and sink back. */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun Coverflow(games: List<GameRow>, hidden: Set<String>, pal: Pal, times: Map<String, Long>, onOpen: (GameRow) -> Unit, onPlay: (GameRow) -> Unit, onDetails: (GameRow) -> Unit) {
    val scope = rememberCoroutineScope()
    val ctx0 = LocalContext.current
    // opens on the game played last
    val pager = rememberPagerState(initialPage = remember { lastGame(ctx0)?.let { p -> games.indexOfFirst { it.pkg == p } }?.coerceAtLeast(0) ?: 0 }) { games.size }
    Column(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(pal.accent.copy(alpha = .22f), Color.Transparent), radius = 900f)).padding(top = 56.dp, bottom = 92.dp)) {
        // the heading, as on Boxshelf's shelf
        Column(Modifier.padding(start = 20.dp, bottom = 4.dp)) {
            Text(tr("Games", "Oyunlar"), color = pal.text, fontSize = 34.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, fontFamily = androidx.compose.ui.text.font.FontFamily.Serif)
            Text(tr("ON THIS DEVICE", "BU TELEFONDA"), color = pal.sub, fontSize = 11.sp, letterSpacing = 3.sp)
            Text(tr("${games.size} GAMES", "${games.size} OYUN"), color = pal.sub, fontSize = 11.sp, letterSpacing = 3.sp)
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val cardW = minOf(maxWidth * 0.5f, maxHeight * 0.64f)
            HorizontalPager(
                pager, Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = (maxWidth - cardW) / 2), pageSpacing = 6.dp,
                verticalAlignment = Alignment.CenterVertically, key = { games[it].pkg },
            ) { page ->
                val g = games[page]
                Box(
                    Modifier.width(cardW).aspectRatio(2f / 3f)
                        .graphicsLayer {
                            // how far this page is from the middle, in pages (negative on the right)
                            val d = ((pager.currentPage - page) + pager.currentPageOffsetFraction).coerceIn(-2f, 2f)
                            val far = kotlin.math.abs(d).coerceAtMost(1.5f)
                            // the boxes beside the middle one turn far enough to show their spines, and are tucked close, as on a real shelf
                            rotationY = d * 58f
                            scaleX = 1f - 0.16f * far; scaleY = scaleX
                            alpha = 1f - 0.2f * far
                            val ad = kotlin.math.abs(d)
                            val tuck = if (ad <= 1f) 0.34f * ad else 0.34f + 0.46f * (ad - 1f)
                            translationX = (if (d < 0f) -1f else 1f) * tuck * cardW.toPx()
                            cameraDistance = 18f * density
                        }
                        .combinedClickable(onClick = { if (page == pager.currentPage) onOpen(g) else scope.launch { pager.animateScrollToPage(page) } },
                            onDoubleClick = { if (page == pager.currentPage) onDetails(g) }),
                ) { BoxArt(g, pal, g.pkg in hidden, Modifier.fillMaxSize()) }
            }
        }
        // the plank, and the floor's reflected glow under it
        Box(Modifier.fillMaxWidth().height(14.dp).background(WOOD))
        Box(Modifier.fillMaxWidth().height(22.dp).background(Brush.verticalGradient(listOf(pal.accent.copy(alpha = .18f), Color.Transparent))))
        val cur = games.getOrNull(pager.currentPage)
        if (cur != null) Column(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(cur.name, color = pal.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 24.dp))
            Text(
                times[cur.pkg]?.takeIf { it > 0 }?.let { hm(it) + " " + tr("this week", "bu hafta") } ?: tr("not played this week", "bu hafta oynanmadı"),
                color = pal.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp),
            )
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShelfPill(tr("Play", "Oyna"), true, pal) { onPlay(cur) }
                ShelfPill(tr("Open the case", "Kutuyu aç"), false, pal) { onOpen(cur) }
                ShelfPill(tr("Details", "Ayrıntılar"), false, pal) { onDetails(cur) }
            }
        }
    }
}

/** The shelf as racks of three boxes on planks; a tap opens the case. */
@Composable
private fun Racks(games: List<GameRow>, hidden: Set<String>, pal: Pal, onOpen: (GameRow) -> Unit) {
    val rows = games.chunked(3)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 56.dp, bottom = 90.dp)) {
        itemsIndexed(rows) { _, row ->
            Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
                    row.forEach { g -> BoxArt(g, pal, g.pkg in hidden, Modifier.weight(1f).aspectRatio(2f / 3f).clickable { onOpen(g) }) }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
                Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(3.dp)).background(WOOD))
            }
        }
    }
}

/**
 * The case in your hands: drag to turn it (the back shows after half a turn), Open swings the lid on its spine edge to show the tray, the manual
 * on the inside of the lid and the disc; Take the disc out lifts it and lets it spin. Play starts the game.
 */
@Composable
private fun CaseInspect(g: GameRow, pal: Pal, onClose: () -> Unit, onPlay: () -> Unit, onDetails: () -> Unit) {
    val scope = rememberCoroutineScope()
    val turn = remember { Animatable(0f) }
    var open by remember { mutableStateOf(false) }
    var out by remember { mutableStateOf(false) }
    val lid by animateFloatAsState(if (open) 148f else 0f, tween(650, easing = FastOutSlowInEasing), label = "lid")
    val lift by animateFloatAsState(if (out) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 120f), label = "lift")
    val spinT = rememberInfiniteTransition(label = "spin")
    val spin by spinT.animateFloat(0f, 360f, infiniteRepeatable(tween(5200, easing = LinearEasing)), label = "spin")
    val showFront by remember { derivedStateOf { turn.value in -90f..90f } }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF2B2119), Color(0xFF0A0807))))
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = { scope.launch { turn.animateTo(if (turn.value > 90f) 180f else if (turn.value < -90f) -180f else 0f, spring(dampingRatio = 0.8f, stiffness = 200f)) } },
                    ) { _, dx -> scope.launch { turn.snapTo((turn.value + dx * 0.45f).coerceIn(-200f, 200f)) } }
                },
        ) {
            BoxWithConstraints(Modifier.align(Alignment.Center).padding(bottom = 80.dp)) {
                val cw = minOf(maxWidth * 0.62f, maxHeight * 0.5f)
                val ch = cw * 1.45f
                Box(Modifier.width(cw).height(ch).graphicsLayer { rotationY = turn.value; cameraDistance = 20f * density }) {
                    if (showFront) {
                        // the tray: the inside of the case, with the disc in its well
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp)).background(Color(0xFF14181E))) {
                            Canvas(Modifier.align(Alignment.Center).size(cw * 0.9f)) {
                                drawCircle(Color.White.copy(alpha = .06f), size.minDimension / 2f)
                                drawCircle(Color.White.copy(alpha = .12f), size.minDimension / 2f, style = Stroke(3f))
                            }
                            Disc(g.pkg, Modifier.align(Alignment.Center).size(cw * 0.86f).graphicsLayer {
                                translationY = -lift * ch.toPx() * 0.5f
                                scaleX = 1f + 0.14f * lift; scaleY = scaleX
                                rotationZ = if (lift > 0.5f) spin else 0f
                            })
                        }
                        // the lid, hinged on the left (spine) edge: the cover outside, the manual inside once it is past the quarter turn
                        Box(Modifier.fillMaxSize().graphicsLayer { transformOrigin = TransformOrigin(0f, 0.5f); rotationY = -lid; cameraDistance = 22f * density }) {
                            if (lid <= 90f) BoxArt(g, pal, false, Modifier.fillMaxSize())
                            else Manual(g, Modifier.fillMaxSize().graphicsLayer { rotationY = 180f })
                        }
                    } else {
                        CaseBack(g, pal, Modifier.fillMaxSize().graphicsLayer { rotationY = 180f })
                    }
                }
            }
            Box(Modifier.align(Alignment.TopEnd).statusPad().padding(10.dp).size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = .12f)).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                FluentIcon("close", Color.White, 20.dp)
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(g.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShelfPill(if (open) tr("Close", "Kapat") else tr("Open", "Aç"), false, pal) { open = !open; if (!open) out = false }
                    ShelfPill(if (out) tr("Put the disc back", "Diski yerine koy") else tr("Take the disc out", "Diski çıkar"), false, pal) { if (!open) open = true; out = !out }
                    ShelfPill(tr("Play", "Oyna"), true, pal) { onPlay() }
                    ShelfPill(tr("Details", "Ayrıntılar"), false, pal) { onDetails() }
                }
            }
        }
    }
}

private fun Modifier.statusPad(): Modifier = this.padding(top = 24.dp)

/** A disc: a silver face with a sweep of colour, the game's icon on its label, and the centre hole. */
@Composable
private fun Disc(pkg: String, modifier: Modifier) {
    val ctx = LocalContext.current
    val icon by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, pkg) { value = withContext(Dispatchers.IO) { GameArt.icon(ctx, pkg, 128) } }
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            drawCircle(Brush.sweepGradient(listOf(Color(0xFFE9E9EF), Color(0xFF9DB3C9), Color(0xFFEAD6EF), Color(0xFFC6E9D3), Color(0xFFE9E9EF))), r)
            drawCircle(Color.Black.copy(alpha = .25f), r * 0.98f, style = Stroke(r * 0.04f))
            drawCircle(Color(0xFF1A1A1F), r * 0.36f)
        }
        icon?.let { Image(it, null, Modifier.fillMaxSize(0.5f).clip(CircleShape), contentScale = ContentScale.Crop) }
        Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF0B0B0E)))
    }
}

/** The booklet on the inside of the lid. */
@Composable
private fun Manual(g: GameRow, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xFFEDE6D8)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(tr("MANUAL", "KILAVUZ"), color = Color(0xFF6B5D4A), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text(g.name, color = Color(0xFF2B2218), fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        repeat(9) { i -> Box(Modifier.fillMaxWidth(if (i % 4 == 3) 0.55f else 1f).height(5.dp).background(Color(0x26000000), RoundedCornerShape(3.dp))) }
    }
}

/** The back of the case: the name and what the phone calls the game. */
@Composable
private fun CaseBack(g: GameRow, pal: Pal, modifier: Modifier) {
    // the back of the box: a dark card with a spine strip, the name, a screenshot band and the fine print lines (it was a plain card)
    Row(modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xFF0B0D10))) {
        Column(Modifier.weight(1f).fillMaxHeight().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(g.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().height(54.dp)) {
                repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().background(Color.White.copy(alpha = .09f), RoundedCornerShape(4.dp))) }
            }
            repeat(6) { i -> Box(Modifier.fillMaxWidth(if (i % 3 == 2) 0.5f else 1f).height(5.dp).background(Color.White.copy(alpha = .16f), RoundedCornerShape(3.dp))) }
            Spacer(Modifier.weight(1f))
            Text(g.pkg, color = Color.White.copy(alpha = .55f), fontSize = 10.sp, maxLines = 2)
        }
        Box(Modifier.fillMaxHeight().width(13.dp).background(Brush.horizontalGradient(listOf(Color(0xFF2A3038), Color(0xFF07090B)))))
    }
}

/**
 * The setup, in the steps of Boxshelf's setup wizard (games, look, box art, access), cut down to what a phone has: it opens by itself the first time
 * Game Hub is ever used, and any time from Settings > Setup. Each choice is kept at once; Done only closes it.
 */
@Composable
internal fun ShelfSetup(pal: Pal, theme: String, onTheme: (String) -> Unit, onAddMore: () -> Unit, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val games = remember { loadGames(ctx) }
    var step by remember { mutableStateOf(0) }
    val last = 4
    var art by remember { mutableStateOf(prefs(ctx).getBoolean("playCovers", false)) }
    var iconMode by remember { mutableStateOf(prefs(ctx).getInt("iconMode", 0)) }
    var busy by remember { mutableStateOf(false) }
    var got by remember { mutableStateOf<Int?>(null) }
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(pal.card).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // where you are: one bar per step
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(last + 1) { i -> Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(if (i <= step) pal.accent else pal.sub.copy(alpha = .3f))) }
            }
            Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (step) {
                    0 -> {
                        Text(tr("Welcome to your shelf", "Rafına hoş geldin"), color = pal.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(tr("Your games stand on a shelf as boxes you can turn, open and play. A few quick choices first; you can change them any time in Settings.",
                            "Oyunların bir rafta, çevirip açıp oynayabileceğin kutular olarak durur. Önce birkaç kısa seçim; hepsini istediğin zaman Ayarlar'dan değiştirebilirsin."), color = pal.sub, fontSize = 14.sp)
                    }
                    1 -> {
                        Text(tr("Games", "Oyunlar"), color = pal.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(tr("${games.size} games were found on this phone.", "Bu telefonda ${games.size} oyun bulundu."), color = pal.sub, fontSize = 14.sp)
                        Text(games.take(6).joinToString(", ") { it.name } + if (games.size > 6) "…" else "", color = pal.text, fontSize = 13.sp)
                        ShelfPill(tr("Add more apps", "Başka uygulama ekle"), false, pal) { onAddMore() }
                    }
                    2 -> {
                        Text(tr("Look", "Görünüm"), color = pal.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        THEMES.forEach { k ->
                            val tp = palOf(k, ctx)
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(pal.bg).clickable { onTheme(k) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(22.dp).clip(CircleShape).background(tp.accent))
                                Text(themeName(k), color = pal.text, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
                                if (k == theme) FluentIcon("check", pal.accent, 18.dp)
                            }
                        }
                    }
                    3 -> {
                        Text(tr("Box art", "Kutu resimleri"), color = pal.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        SettingRow(pal, tr("Box art from the store", "Mağazadan kutu resimleri"), art, true) { art = it; prefs(ctx).edit().putBoolean("playCovers", it).apply() }
                        if (art) {
                            ShelfPill(if (busy) tr("Fetching…", "Getiriliyor…") else tr("Fetch the box art now", "Kutu resimlerini şimdi getir"), false, pal) {
                                if (!busy) { busy = true; scope.launch {
                                    got = withContext(Dispatchers.IO) { var n = 0; for (g in games) if (!coverFile(ctx, g.pkg).isFile && !steamCoverFile(ctx, g.pkg).isFile && fetchBestCover(ctx, g)) n++; n }
                                    GameArt.version.intValue++; busy = false
                                } }
                            }
                            got?.let { Text(tr("$it covers fetched", "$it kapak getirildi"), color = pal.sub, fontSize = 12.sp) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ShelfPill(tr("Cover, else app icon", "Kapak, yoksa uygulama simgesi"), iconMode == 0, pal) { iconMode = 0; prefs(ctx).edit().putInt("iconMode", 0).apply(); GameArt.version.intValue++ }
                            ShelfPill(tr("App icon only", "Yalnız uygulama simgesi"), iconMode == 1, pal) { iconMode = 1; prefs(ctx).edit().putInt("iconMode", 1).apply(); GameArt.version.intValue++ }
                        }
                    }
                    else -> {
                        Text(tr("Play time and access", "Oynama süresi ve erişim"), color = pal.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(tr("Play time needs usage access. Hiding games and per-game settings need root or Shizuku (optional).", "Oynama süresi kullanım erişimi ister. Oyun gizleme ve oyun başına ayarlar root ya da Shizuku ister (isteğe bağlı)."), color = pal.sub, fontSize = 13.sp)
                        ShelfPill(tr("Allow play time", "Oynama süresine izin ver"), false, pal) {
                            if (Privilege.mode != Privilege.Mode.None) grantUsageAccess(ctx)
                            else runCatching { ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (step > 0) ShelfPill(tr("Back", "Geri"), false, pal) { step-- }
                Spacer(Modifier.weight(1f))
                ShelfPill(if (step == last) tr("Done", "Bitti") else tr("Next", "İleri"), true, pal) { if (step == last) onDone() else step++ }
            }
        }
    }
}

/**
 * The page of a game, laid out like the details panel of Boxshelf but stacked for a phone held upright: the case with the name and its kind, a wide
 * Open button and More, then two tabs: Overview (what it is and the facts) and Settings (the game's own settings). No stripe marks the chosen tab;
 * it is shown by its weight and a soft pill.
 */
/** Deletes the game (uninstalls the app): the system's own dialog asks first. */
internal fun uninstallGame(c: Context, pkg: String) {
    val app = c.applicationContext
    // Pulse's own games and web games are no apps of the phone: they only leave the shelf (Android's window opened for them and closed at once)
    if (isWebGame(pkg)) { GameStore.delete(app, pkg); return }
    // with root (or Shizuku) the app is removed straight away, without Android's second question; without them Android asks
    Thread {
        var mode = com.umutk.pulse.extras.blackout.Privilege.mode
        if (mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) mode = com.umutk.pulse.extras.blackout.Privilege.detect()
        val shell = mode != com.umutk.pulse.extras.blackout.Privilege.Mode.None
        fun sh(cmd: String) = com.umutk.pulse.extras.blackout.Privilege.run(cmd).text.contains("Success", true)
        // a hidden game is shown first: Android does not delete what is hidden, its window came up and went away again
        if (shell && !visibleTo(app, pkg) && !notThere(app, pkg)) com.umutk.pulse.extras.blackout.Privilege.run("pm unhide $pkg")
        val ok = shell && (sh("pm uninstall $pkg") || sh("pm uninstall --user 0 $pkg"))
        val shut = !ok && !visibleTo(app, pkg) && !notThere(app, pkg)
        // a game that is no longer on the phone could not be removed again, so its case stayed on the shelf for good
        android.os.Handler(android.os.Looper.getMainLooper()).post { if (ok || notThere(app, pkg)) { forgetGame(app, pkg); ShelfSync.bump() }
            else if (shut) toast(app, tr("Hidden on the phone: deleting it needs root or Shizuku", "Telefonda gizli: silmek için root ya da Shizuku gerekir"))
            else systemUninstall(app, pkg) }
    }.start()
}

/** Android's own uninstall window; the game leaves the shelf as soon as Android has removed it (it used to stay until the shelf was opened again). */
private fun systemUninstall(app: Context, pkg: String) {
    runCatching { app.startActivity(android.content.Intent(android.content.Intent.ACTION_DELETE, android.net.Uri.parse("package:$pkg")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
    val r = object : android.content.BroadcastReceiver() {
        override fun onReceive(ctx: Context, i: android.content.Intent) {
            if (i.data?.schemeSpecificPart == pkg) { forgetGame(app, pkg); ShelfSync.bump(); runCatching { app.unregisterReceiver(this) } }
        }
    }
    val f = android.content.IntentFilter(android.content.Intent.ACTION_PACKAGE_REMOVED).apply { addDataScheme("package") }
    runCatching { androidx.core.content.ContextCompat.registerReceiver(app, r, f, androidx.core.content.ContextCompat.RECEIVER_EXPORTED) }
    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ runCatching { app.unregisterReceiver(r) } }, 5 * 60_000L)
}

@Composable
internal fun ShelfDetails(g: GameRow, pal: Pal, total: Long, lastUsed: Long, size: Long, hidden: Boolean, onBack: () -> Unit, onPlay: () -> Unit, settings: @Composable () -> Unit) {
    val ctx = LocalContext.current
    var tab by remember(g.pkg) { mutableStateOf(0) }
    var more by remember(g.pkg) { mutableStateOf(false) }
    var fav by remember(g.pkg) { mutableStateOf(g.pkg in favSet(ctx)) }
    // what the game is: its own text (Steam, Wikipedia or the Play Store, fetched once and kept), not a line about opening it
    val guide by produceState(GameGuide.cached(ctx, g.pkg), g.pkg) {
        if (value.isBlank()) {
            GameGuide.fetchAsync(ctx, g.pkg, g.name)
            repeat(40) { kotlinx.coroutines.delay(500); val t = GameGuide.cached(ctx, g.pkg); if (t.isNotBlank()) { value = t; return@produceState } }
        }
    }
    Column(Modifier.fillMaxSize().background(pal.bg).verticalScroll(rememberScrollState())) {
        // the head: the cover blurred and darkened behind, the case, what kind of thing it is, the name and its marks
        Box(Modifier.fillMaxWidth()) {
            Box(Modifier.matchParentSize().graphicsLayer { alpha = .55f }.blur(40.dp)) { GameCover(g.pkg, pal, wide = false, title = g.name) }
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = .35f), pal.bg.copy(alpha = .75f), pal.bg))))
            Column(Modifier.fillMaxWidth().statusBarsPadding()) {
                Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp).size(44.dp).clip(CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) { FluentIcon("close", pal.text.copy(alpha = .7f), 22.dp) }
                Row(Modifier.padding(start = 20.dp, end = 16.dp, top = 6.dp, bottom = 22.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Box(Modifier.width(136.dp).aspectRatio(2f / 3f).shadow(16.dp, RoundedCornerShape(8.dp)).clip(RoundedCornerShape(8.dp))) { GameCover(g.pkg, pal, wide = false, title = g.name) }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tr("GAMES", "OYUNLAR"), color = pal.sub, fontSize = 12.sp, letterSpacing = 3.sp)
                        Text(g.name, color = pal.text, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(tr("Game", "Oyun"), color = pal.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clip(CircleShape).background(pal.card.copy(alpha = .85f)).border(1.dp, pal.sub.copy(alpha = .25f), CircleShape).padding(horizontal = 12.dp, vertical = 5.dp))
                            // hidden means hidden from the phone (its home screen and the app list, pm hide), not from this shelf
                            if (hidden) Row(Modifier.clip(CircleShape).background(pal.card.copy(alpha = .85f)).border(1.dp, pal.sub.copy(alpha = .25f), CircleShape).padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                FluentIcon("eyeOff", pal.sub, 13.dp); Spacer(Modifier.width(5.dp))
                                Text(tr("Hidden on the phone", "Telefonda gizli"), color = pal.sub, fontSize = 12.sp)
                            }
                        }
                        // Play sits by the name, in the look's accent (white on black), with its triangle
                        Row(Modifier.padding(top = 6.dp).clip(RoundedCornerShape(6.dp)).background(pal.accent).clickable(onClick = onPlay)
                            .padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            val on = if (pal.accent.luminance() > .5f) Color.Black else Color.White; FluentIcon("play", on, 18.dp); Spacer(Modifier.width(8.dp))
                            Text(tr("PLAY", "OYNA"), color = on, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                        if (total > 0) Text(tr("Played", "Oynandı") + " " + hm(total), color = pal.sub, fontSize = 12.sp)
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(pal.sub.copy(alpha = .15f)))
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).clip(CircleShape).border(1.dp, pal.sub.copy(alpha = .35f), CircleShape).clickable { more = !more }.padding(horizontal = 22.dp, vertical = 15.dp), contentAlignment = Alignment.Center) {
                    Text("··· " + tr("More", "Daha fazla"), color = pal.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            if (more) Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShelfPill(tr("Add to home", "Ana ekrana ekle"), false, pal) { pinGame(ctx, g.pkg) }
                ShelfPill(if (fav) "★ " + tr("Favourite", "Favori") else "☆ " + tr("Favourite", "Favori"), false, pal) { toggleFav(ctx, g.pkg); fav = g.pkg in favSet(ctx) }
                ShelfPill(tr("Data folder", "Data klasörü"), false, pal) { openDataFolder(ctx, g.pkg) }
            }
            // this game's cover, looked for by its name (SteamGridDB with the key, then Steam)
            var looking by remember(g.pkg) { mutableStateOf(false) }
            var coverMsg by remember(g.pkg) { mutableStateOf("") }
            val lookScope = androidx.compose.runtime.rememberCoroutineScope()
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(pal.card).clickable {
                    if (!looking) {
                        if (sgdbKey(ctx).isEmpty() && !steamCoverFile(ctx, g.pkg).isFile) { coverMsg = tr("Enter the SteamGridDB key in Game Hub settings first", "Önce Game Hub ayarlarında SteamGridDB anahtarını gir"); return@clickable }
                        looking = true; coverMsg = ""
                        lookScope.launch {
                            val ok = withContext(kotlinx.coroutines.Dispatchers.IO) { fetchBestCover(ctx, g) }
                            looking = false
                            if (ok) { GameArt.version.intValue++; coverMsg = tr("Cover found", "Kapak bulundu") } else coverMsg = tr("No cover found for this game", "Bu oyun için kapak bulunamadı")
                        }
                    }
                }.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                    Text(if (looking) tr("Looking…", "Aranıyor…") else tr("Look for cover", "Kapak ara"), color = pal.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            if (coverMsg.isNotEmpty()) Text(coverMsg, color = pal.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(pal.card).clickable { uninstallGame(ctx, g.pkg) }.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                    Text(tr("Delete game", "Oyunu sil"), color = Color(0xFFFF5A5F), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            GameSaves.idFor(g.pkg)?.let { GameSaveRows(pal, it) }
            HtmlGames.source(ctx, g.pkg)?.let { Text(tr("From $it", "Kaynak: $it"), color = pal.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp)) }
            Column(Modifier.padding(top = 18.dp, bottom = 12.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    listOf(tr("Overview", "Genel bakış"), tr("Achievements", "Başarımlar"), tr("Screenshots", "Ekran görüntüleri"), tr("Settings", "Ayarlar")).forEachIndexed { i, label ->
                        Column(Modifier.width(IntrinsicSize.Max).clickable { tab = i }) {
                            Text(label, color = if (tab == i) pal.text else pal.sub, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp))
                            Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(if (tab == i) pal.accent else Color.Transparent))
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(pal.sub.copy(alpha = .15f)))
            }
            if (tab == 0) {
                Text(guide.ifBlank { tr("Opens ${g.name}. Close it to come back to the shelf.", "${g.name} açılır. Kapatınca rafa dönersin.") }, color = pal.text, fontSize = 15.sp, lineHeight = 22.sp)
                Text(tr("GAME INFO", "OYUN BİLGİSİ"), color = pal.sub, fontSize = 11.sp, letterSpacing = 3.sp, modifier = Modifier.padding(top = 18.dp, bottom = 4.dp))
                InfoRow(pal, tr("Type", "Tür"), tr("Game", "Oyun"))
                InfoRow(pal, tr("Program", "Program"), g.pkg)
                val ver = remember(g.pkg) { runCatching { ctx.packageManager.getPackageInfo(g.pkg, 0).let { pi -> (pi.versionName ?: "?") + " (" + (if (android.os.Build.VERSION.SDK_INT >= 28) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()) + ")" } }.getOrDefault("-") }
                InfoRow(pal, tr("App version", "Uygulama sürümü"), ver)
                InfoRow(pal, tr("Returns", "Dönüş"), tr("When you close the app", "Uygulamayı kapatınca"))
                InfoRow(pal, tr("Total played", "Toplam oynama"), if (total > 0) hm(total) else "-")
                InfoRow(pal, tr("Last played", "Son oynama"), if (lastUsed > 0) java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(lastUsed)) else "-")
                InfoRow(pal, tr("Size", "Boyut"), if (size > 0) "%.1f MB".format(size / 1_048_576.0) else "-")
                InfoRow(pal, tr("On the phone", "Telefonda"), if (hidden) tr("Hidden from the home screen and app list", "Ana ekrandan ve uygulama listesinden gizli") else tr("Shown", "Görünür"))
            } else if (tab == 1) {
                GameMilestones(pal, g.pkg, total)
                GameHistory(pal, g.pkg)
            } else if (tab == 2) GameShots(pal, g) else settings()
            Spacer(Modifier.height(28.dp))
        }
    }
}

/**
 * The pictures added to a game from the gallery: beside Game Hub's other files (Download/Pulse/Data/gamehub, not Android/data, which counts as app data).
 * The ones an older build kept in Android/data move over once.
 */
private fun pickedShotsDir(c: android.content.Context, pkg: String): java.io.File {
    val d = java.io.File(com.umutk.pulse.BigFiles.dir(c, "gamehub"), "shots_$pkg").apply { mkdirs() }
    runCatching { c.getExternalFilesDir(null)?.let { java.io.File(it, "shots_$pkg") }?.takeIf { it.isDirectory && it.canonicalPath != d.canonicalPath }?.let { old ->
        old.listFiles()?.forEach { f -> val t = java.io.File(d, f.name); if (!t.exists() && !f.renameTo(t)) { f.copyTo(t); f.delete() } else if (t.exists()) f.delete() }
        old.delete() } }
    return d
}

/** The screenshots of this game on the phone: the Game Hub menu's own (Game_<package>_…), and the system's when their name has the game's name or package. */
private fun gameShotsOnPhone(c: android.content.Context, g: GameRow): List<java.io.File> {
    val name = g.name.lowercase().filter { it.isLetterOrDigit() }
    val dirs = listOf("/sdcard/Pictures/Screenshots", "/sdcard/DCIM/Screenshots", "/sdcard/Pictures", pickedShotsDir(c, g.pkg).path).map(::File)
    return dirs.flatMap { d -> d.listFiles()?.filter { f ->
        f.isFile && f.extension.lowercase() in setOf("png", "jpg", "jpeg", "webp") && f.name.lowercase().let { n -> g.pkg.lowercase() in n || (name.length >= 3 && name in n.filter { it.isLetterOrDigit() }) || d.name.startsWith("shots_") }
    }.orEmpty() }.distinctBy { it.path }.sortedByDescending { it.lastModified() }.take(60)
}

/** Screenshots: a grid of the game's pictures (newest first); a tap shares one (to upload it anywhere), the + adds one from the gallery. */
@Composable
private fun GameShots(pal: Pal, g: GameRow) {
    val ctx = LocalContext.current
    var ver by remember(g.pkg) { mutableStateOf(0) }
    val shots by produceState(emptyList<File>(), g.pkg, ver) { value = withContext(kotlinx.coroutines.Dispatchers.IO) { gameShotsOnPhone(ctx, g) } }
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetMultipleContents()) { uris ->
        kotlin.concurrent.thread {
            val dir = pickedShotsDir(ctx, g.pkg)
            uris.forEachIndexed { i, u -> runCatching { ctx.contentResolver.openInputStream(u)?.use { inp -> File(dir, "Game_${g.pkg}_${System.currentTimeMillis()}_$i.jpg").outputStream().use { inp.copyTo(it) } } } }
            android.os.Handler(android.os.Looper.getMainLooper()).post { ver++ }
        }
    }
    fun share(f: File) = runCatching {
        val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
        ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("image/*").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), g.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("${shots.size}", color = pal.sub, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Box(Modifier.size(40.dp).clip(CircleShape).background(pal.card).clickable { pick.launch("image/*") }, contentAlignment = Alignment.Center) { FluentIcon("add", pal.text, 20.dp) }
    }
    if (shots.isEmpty()) Box(Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp)).background(pal.card), contentAlignment = Alignment.Center) { FluentIcon("image", pal.sub, 36.dp) }
    shots.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { f ->
                val bmp by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, f.path) { value = withContext(kotlinx.coroutines.Dispatchers.IO) { readArt(f, 480) } }
                Box(Modifier.weight(1f).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)).background(pal.card).clickable { share(f) }) {
                    bmp?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) }
                    Box(Modifier.align(Alignment.BottomEnd).padding(6.dp).size(28.dp).clip(CircleShape).background(Color.Black.copy(alpha = .5f)), contentAlignment = Alignment.Center) { FluentIcon("share", Color.White, 15.dp) }
                }
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
internal fun InfoRow(pal: Pal, label: String, value: String) {
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(pal.sub.copy(alpha = .18f)))
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = pal.sub, fontSize = 14.sp)
            Text(value, color = pal.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, modifier = Modifier.weight(1f).padding(start = 16.dp))
        }
    }
}

/**
 * The CD shelf: the games as jewel cases in a rack that runs up the screen on a slant (KMP Odd Scroll's CD Rack by mejdi14, GPL-3.0, see cdshelf/). Flick the rack to move it, tap a case to take it out and
 * turn it; the case in the slot has Play and a details button under it.
 */
@Composable
internal fun CdShelf(games: List<GameRow>, hidden: Set<String>, pal: Pal, onPlay: (GameRow) -> Unit, onDetails: (GameRow) -> Unit, query: String = "", onSelect: (() -> Unit)? = null) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // "Add an HTML game", as in Boxshelf: a .html or a .zip is chosen, copied into Pulse and put on the shelf
    val pickHtml = androidx.activity.compose.rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenDocument()) { uri ->
        if (uri != null) Thread {
            val n = HtmlGames.importCount(ctx, uri); val ok = n > 0
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                android.widget.Toast.makeText(ctx, if (ok) (if (n > 1) tr("$n games added", "$n oyun eklendi") else tr("Game added", "Oyun eklendi")) else tr("This file is not a web game (an .html, or a .zip with an index.html)", "Bu dosya bir web oyunu değil (.html ya da içinde index.html olan .zip)"), android.widget.Toast.LENGTH_LONG).show()
                if (ok) ShelfSync.bump()
            }
        }.start()
    }
    // while the covers are being looked for in the background the pictures are not read again at each one found (that rebuilt the whole rack each time); they are read once when the search ends
    val searching by CoverJob.running.collectAsState()
    val ver = if (searching) -1 else GameArt.version.intValue
    // a rack of more than 120 cases is slow to draw: the first 120 (the favourites come first)
    // the list is keyed by what is in it (the packages), not by the list objects: the caller can hand over a new list each time the screen is drawn, and everything below
    // that was remembered on the old one began again each time (the covers came in, the screen redrew, the rack was emptied again: it stayed on "Loading" for good with many games)
    // (the page has already chosen which games to show, hidden ones included when asked for: they are not left out a second time here, which had emptied the shelf of "hidden" or "all" lists)
    // one rack with every game on it, or one kind of them; it opens on the game played last
    var rack by WebRacks.chosen(games)
    val more by WebRacks.extras()
    val picked = WebRacks.pick(rack, games, more)
    val shownGames = picked.filter { query.isBlank() || !isWebGame(it.pkg) || it.name.contains(query, true) }.take(240)
    val listKey = shownGames.map { it.pkg }
    val list = remember(listKey) { shownGames }
    // the games with no cover are looked for in the background, once
    androidx.compose.runtime.LaunchedEffect(list.size) { if (list.any { !coverFile(ctx, it.pkg).isFile }) CoverJob.start(ctx, list) }
    // each game's picture, small: its cover, else its wide picture, else its icon; read off the main thread, six at a time. The rack shows after the first 18 are read (the others stand as
    // plain coloured covers for the moment) and is made again once when all of them are in, so there is no long wait on "Loading"
    // the rack shows at once: every case starts with what is already known (a picture read before, kept for the whole session, else a coloured cover
    // with the name) and the real pictures come in twelve at a time, six read together. A picture that cannot be read is skipped, never the whole
    // rack (one bad file used to stop the reading and the page stayed on "Loading the covers" for good)
    // it starts with the covers already known (kept for the whole session), so a shelf opened again is full at once
    // the rack is there at the first frame: a game with no cover yet stands as a soft coloured blotch (small, drawn at once), the real cover takes its place when it comes in, and it is kept
    // for the next time (in memory and on the phone), so a shelf opened again shows every cover at once; nothing waits for the covers to be looked for
    val loadedState = remember(listKey) { androidx.compose.runtime.mutableStateOf<List<Pair<GameRow, androidx.compose.ui.graphics.ImageBitmap>>>(list.map { g -> g to (CdArt.cache[g.pkg] ?: CdArt.names[g.pkg] ?: CdArt.blots.getOrPut(g.pkg) { blotCover(g.name) }) }) }
    val loaded = loadedState.value
    // how many of the games have been looked at so far (the covers are read in the background): shown as a bar and a ratio, so a long read never looks like a hang
    val looked = remember(listKey) { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(list.map { it.pkg }, ver) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            fun shown() = list.map { g -> g to (CdArt.cache[g.pkg] ?: CdArt.names.getOrPut(g.pkg) { nameCover(g.name) }) }
            // The rack is baked again whole (one shader drawing for each case) whenever any picture it holds changes, so the pictures are handed over as seldom as possible:
            // the rack opens at once with what there is (the first state, blotches for the missing ones), and the covers that come in are handed over together, once at the end
            // (and once in the middle when the search is long, every 45 seconds at most). Handing them over after each group of twelve had the rack baked again and again, and with
            // many games it never finished: the screen stayed on "Loading".
            var lastHandOver = android.os.SystemClock.elapsedRealtime()
            var changed = false
            // the covers around the case the rack opens on are read first (they are the ones on the screen), and they are handed over as soon as the first two groups are in:
            // the covers used to come only at the very end of the search, so a long shelf showed blotches for a long time
            val n0 = list.size
            val startAt = (lastGame(ctx)?.let { p -> list.indexOfFirst { it.pkg == p } }?.takeIf { it >= 0 } ?: prefs(ctx).getInt("cdkind$rack", 0)).let { if (n0 > 0) ((it % n0) + n0) % n0 else 0 }
            fun ring(i: Int) = minOf(((i - startAt) % n0 + n0) % n0, ((startAt - i) % n0 + n0) % n0)
            val todo = list.withIndex().filter { (_, g) -> !CdArt.cache.containsKey(g.pkg) || g.pkg in CdArt.fallback }.sortedBy { ring(it.index) }.map { it.value }
            var groups = 0
            looked.intValue = list.size - todo.size
            val gate = kotlinx.coroutines.sync.Semaphore(6)
            todo.chunked(12).forEach { chunk ->
                kotlinx.coroutines.coroutineScope {
                    chunk.map { g ->
                        async {
                            gate.acquire()
                            try {
                                // a web game's cover is its own picture (made from its emoji and name, or the one the HTML game brought)
                                val live = if (CaseCover.isLive(g.pkg)) runCatching {
                                    (if (MegaGames.isMega(g.pkg)) MegaGames.cover(ctx, g.pkg.removePrefix(MegaGames.PREFIX))
                                    else HtmlGames.coverFile(ctx, HtmlGames.idOf(g.pkg)).takeIf { it.isFile }?.let { android.graphics.BitmapFactory.decodeFile(it.absolutePath) })?.asImageBitmap()
                                }.getOrNull() else null
                                val real = live ?: if (CaseCover.isLive(g.pkg)) null else runCatching { GameArt.cover(ctx, g.pkg, 300) ?: GameArt.banner(ctx, g.pkg, 300) }.getOrNull()
                                if (real != null) { CdArt.cache[g.pkg] = real; CdArt.fallback.remove(g.pkg) }
                                else runCatching { iconCover(g.name, GameArt.icon(ctx, g.pkg, 256)) }.getOrNull()?.let { CdArt.cache[g.pkg] = it; CdArt.fallback.add(g.pkg) }
                            } finally { gate.release() }
                        }
                    }.forEach { it.await() }
                }
                looked.intValue = (looked.intValue + chunk.size).coerceAtMost(list.size)
                changed = true
                groups++
                if (groups == 2 || android.os.SystemClock.elapsedRealtime() - lastHandOver > 8_000L) { loadedState.value = shown(); lastHandOver = android.os.SystemClock.elapsedRealtime(); changed = false }
            }
            looked.intValue = list.size
            // the disc's own picture for each game that has one (read once a session)
            var discs = false
            for (g in list) if (!CdArt.disc.containsKey(g.pkg)) discArt(ctx, g.pkg)?.let { CdArt.disc[g.pkg] = it; discs = true }
            if (changed || discs || todo.isNotEmpty()) loadedState.value = shown()
        }
    }
    val state = com.umutk.pulse.extras.gamehub.cdshelf.rememberCdRackScrollState()
    // back on the shelf (from a game, the settings, another page or a new start) it is where it was left, not at the start
    // each rack (games, web games) opens on its game played last, else where it was left
    val restored = remember(rack) { mutableStateOf(false) }
    val atKey = "cdkind$rack"
    androidx.compose.runtime.LaunchedEffect(loaded.size, rack) {
        if (restored.value || loaded.isEmpty()) return@LaunchedEffect
        // the games that are not apps are still being read
        if (rack != WebRacks.PHONE && more.isEmpty()) return@LaunchedEffect
        val last = lastGame(ctx)?.let { p -> loaded.indexOfFirst { it.first.pkg == p } } ?: -1
        val saved = if (last >= 0) last else prefs(ctx).getInt(atKey, -1)
        state.jumpTo(if (saved >= 0) saved % loaded.size else 0)
        restored.value = true
    }
    androidx.compose.runtime.LaunchedEffect(state.slotted) {
        val n = loaded.size
        if (restored.value && n > 0) prefs(ctx).edit().putInt(atKey, ((state.slotted % n) + n) % n).apply()
    }
    // while a case is out (inspected) the page's search and buttons step aside
    androidx.compose.runtime.LaunchedEffect(state.inspecting) { CdShelfUi.inspecting.value = state.inspecting }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { CdShelfUi.inspecting.value = false } }
    // Back puts the case that is out back in the rack (a step at a time: its cover, then the case) instead of leaving the whole screen
    androidx.activity.compose.BackHandler(enabled = state.inspecting) { state.leave() }
    // the search does not take games off the shelf (a rack of one case repeated itself and every rebuild made the cases vanish): the rack slides to the first game that matches
    androidx.compose.runtime.LaunchedEffect(query, loaded.size) {
        if (query.isBlank() || state.inspecting) return@LaunchedEffect
        kotlinx.coroutines.delay(250)
        val at = loaded.indexOfFirst { it.first.name.contains(query.trim(), true) }
        if (at >= 0) {
            // the rack is endless (its position counts on past the last case): the game is reached by the shorter way round, so the rack slides a few cases, not back through the whole shelf
            val n = loaded.size
            val base = state.slotted
            val d = ((at - base) % n + n) % n
            state.scrollTo(base + if (d > n / 2) d - n else d)
        }
    }
    // the top of the page holds the sort chips (Name, Play time, Size, Banners): the rack starts under them
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        // the opening: a spinning disc while the covers load, then the rack rises and fades in with Boxshelf's shelf sound
        val appear = remember { androidx.compose.animation.core.Animatable(0f) }
        androidx.compose.runtime.LaunchedEffect(loaded.isNotEmpty()) {
            if (loaded.isNotEmpty() && appear.value < 1f) { com.umutk.pulse.extras.gamehub.cdshelf.ShelfSound.shelf(); appear.animateTo(1f, androidx.compose.animation.core.tween(720, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
        }
        if (loaded.isEmpty()) {
            if (list.isEmpty()) Text(tr("No games on the shelf", "Rafta oyun yok"), color = pal.sub, fontSize = 14.sp, modifier = Modifier.align(Alignment.Center))
            else ShelfLoadingDisc(Modifier.align(Alignment.Center))
        }
        else {
            com.umutk.pulse.extras.gamehub.cdshelf.CdRackScroll(
                // the disc prints the game's wide art or a screenshot, and the booklet inside opens on its screenshots (as a real case's), the cover stays on the front
                items = remember(loaded) { loaded.map { (g, art) ->
                    com.umutk.pulse.extras.gamehub.cdshelf.CdRackItem(image = CdArt.disc[g.pkg] ?: art, title = g.name, artist = "", cover = art,
                        // every case has its inside picture (a booklet to page through only when there are screenshots)
                        manual = { booklet(ctx, g.pkg) })
                } },
                // the rack starts under the Games / Web games switch, so the game's name is never under it
                modifier = Modifier.fillMaxSize().graphicsLayer { val k = appear.value; alpha = k; scaleX = .9f + .1f * k; scaleY = .9f + .1f * k; translationY = (1f - k) * 90f * density }
                    .padding(top = if (state.inspecting || androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp > androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp) 0.dp else 56.dp), background = Color.Black, contentColor = Color(0xFFEDEDF2),
                inspectLabel = tr("Inspect", "İncele"), backLabel = tr("Back", "Geri"), openLabel = tr("Open", "Aç"), nextLabel = tr("Next", "Sonraki"), exitLabel = tr("Exit", "Çık"),
                state = state,
            )
            if (looked.intValue < list.size) Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 74.dp, start = 24.dp, end = 24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                androidx.compose.material3.LinearProgressIndicator(progress = { looked.intValue / list.size.coerceAtLeast(1).toFloat() }, modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)), color = Color(0xFFEDEDF2), trackColor = Color(0x33FFFFFF))
                Text("${looked.intValue} / ${list.size}", color = pal.sub, fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp))
            }
            if (!state.inspecting) WebRacks.Switch(rack, Modifier.align(Alignment.TopStart).padding(top = 8.dp, start = 12.dp, end = 12.dp)) { rack = it }
            val curPair = loaded.getOrNull(com.umutk.pulse.extras.gamehub.cdshelf.wrapCase(state.slotted, loaded.size))
            val cur = curPair?.first
            // (no second disc or console over the open case: the disc stays in its own case)
            if (cur != null) Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr("Play", "Oyna"), color = Color.Black, fontSize = 15.sp, modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(Color.White).clickable {
                    com.umutk.pulse.extras.gamehub.cdshelf.ShelfSound.go()
                    if (MegaGames.isMega(cur.pkg)) MegaGames.open(ctx, cur.pkg) else if (HtmlGames.isHtml(cur.pkg)) HtmlGames.open(ctx, cur.pkg) else onPlay(cur) }.padding(horizontal = 22.dp, vertical = 10.dp))
                Text(tr("Details", "Ayrıntılar"), color = Color.White, fontSize = 15.sp, modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0x44FFFFFF)).clickable { onDetails(cur) }.padding(horizontal = 22.dp, vertical = 10.dp))
            }
        }
    }
}

/** The pictures of the CD shelf kept for the whole session, so the shelf opens at once the next time; [fallback] marks icon covers that a cover found later replaces. */
/** The CD shelf's loading: a disc that spins, its rings and its shine, on the black of the shelf. */
@Composable
private fun ShelfLoadingDisc(modifier: Modifier = Modifier) {
    val turn by androidx.compose.animation.core.rememberInfiniteTransition(label = "disc").animateFloat(0f, 360f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1400, easing = androidx.compose.animation.core.LinearEasing)), label = "turn")
    androidx.compose.foundation.Canvas(modifier.size(96.dp)) {
        val r = size.minDimension / 2f
        drawCircle(Color(0xFF1A1A1E), r)
        drawCircle(Color(0x33FFFFFF), r, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
        for (i in 1..4) drawCircle(Color(0x14FFFFFF), r * (.45f + i * .12f), style = androidx.compose.ui.graphics.drawscope.Stroke(1f))
        rotate(turn) {
            drawArc(androidx.compose.ui.graphics.Brush.sweepGradient(listOf(Color.Transparent, Color(0x66BFE6FF), Color.Transparent, Color(0x44FFD6F5), Color.Transparent)),
                0f, 360f, true, topLeft = androidx.compose.ui.geometry.Offset(center.x - r * .96f, center.y - r * .96f), size = androidx.compose.ui.geometry.Size(r * 1.92f, r * 1.92f))
        }
        drawCircle(Color.Black, r * .2f)
        drawCircle(Color(0x55FFFFFF), r * .2f, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
    }
}

/** What the CD shelf tells the page around it: a case is out, so the search field and the round buttons are hidden. */
internal object CdShelfUi { val inspecting = androidx.compose.runtime.mutableStateOf(false) }

internal object CdArt {
    val cache = java.util.concurrent.ConcurrentHashMap<String, androidx.compose.ui.graphics.ImageBitmap>()
    /** The picture printed on the disc: the game's wide art or a screenshot, not its cover again (the inside of the case looked like the outside). */
    val disc = java.util.concurrent.ConcurrentHashMap<String, androidx.compose.ui.graphics.ImageBitmap>()
    val names = java.util.concurrent.ConcurrentHashMap<String, androidx.compose.ui.graphics.ImageBitmap>()
    val fallback: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()
    /** The soft coloured blotches that stand for a cover that is not in yet (small). */
    val blots = java.util.concurrent.ConcurrentHashMap<String, androidx.compose.ui.graphics.ImageBitmap>()

    init { com.umutk.pulse.features.MemCaches.onTrim { cache.clear(); disc.clear(); names.clear(); blots.clear(); fallback.clear() } }
}

/** A small placeholder cover: a colour taken from the name, darker at the bottom, with a pale blotch in it. No text, so it is cheap and never reads as a wrong name. */
private fun blotCover(name: String): androidx.compose.ui.graphics.ImageBitmap {
    val size = 96
    val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    val hue = ((name.hashCode() and 0x7fffffff) % 360).toFloat()
    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    p.shader = android.graphics.LinearGradient(0f, 0f, 0f, size.toFloat(), android.graphics.Color.HSVToColor(floatArrayOf(hue, .5f, .5f)), android.graphics.Color.HSVToColor(floatArrayOf(hue, .65f, .22f)), android.graphics.Shader.TileMode.CLAMP)
    c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
    p.shader = null; p.color = android.graphics.Color.argb(46, 255, 255, 255)
    c.drawCircle(size * .38f, size * .4f, size * .27f, p)
    return bmp.asImageBitmap()
}

/** A square cover for a game that has no picture: a colour taken from its name and the name across it. */
private fun nameCover(name: String): androidx.compose.ui.graphics.ImageBitmap {
    val size = 300
    val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    val hue = ((name.hashCode() and 0x7fffffff) % 360).toFloat()
    val top = android.graphics.Color.HSVToColor(floatArrayOf(hue, .55f, .55f)); val bottom = android.graphics.Color.HSVToColor(floatArrayOf(hue, .7f, .25f))
    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    p.shader = android.graphics.LinearGradient(0f, 0f, 0f, size.toFloat(), top, bottom, android.graphics.Shader.TileMode.CLAMP)
    c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
    p.shader = null; p.color = android.graphics.Color.WHITE; p.textAlign = android.graphics.Paint.Align.CENTER; p.isFakeBoldText = true; p.textSize = 32f
    val words = name.split(' ').fold(ArrayList<String>()) { acc, w -> if (acc.isNotEmpty() && (acc.last().length + w.length) < 12) acc[acc.lastIndex] = acc.last() + " " + w else acc.add(w); acc }
    var y = size / 2f - (words.size - 1) * 18f
    for (line in words.take(5)) { c.drawText(line, size / 2f, y, p); y += 36f }
    return bmp.asImageBitmap()
}

/** A cover for a game that has only its icon (or nothing): the icon on a colour taken from the name, with the name under it, so the lid of the case is not a blank sheet. */
private fun iconCover(name: String, icon: androidx.compose.ui.graphics.ImageBitmap?): androidx.compose.ui.graphics.ImageBitmap {
    if (icon == null) return nameCover(name)
    val size = 600
    val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    val hue = ((name.hashCode() and 0x7fffffff) % 360).toFloat()
    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    p.shader = android.graphics.LinearGradient(0f, 0f, 0f, size.toFloat(), android.graphics.Color.HSVToColor(floatArrayOf(hue, .5f, .6f)), android.graphics.Color.HSVToColor(floatArrayOf(hue, .7f, .22f)), android.graphics.Shader.TileMode.CLAMP)
    c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
    p.shader = null
    val ic = icon.asAndroidBitmap()
    val side = 320
    c.drawBitmap(ic, null, android.graphics.Rect((size - side) / 2, 70, (size + side) / 2, 70 + side), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
    p.color = android.graphics.Color.WHITE; p.textAlign = android.graphics.Paint.Align.CENTER; p.isFakeBoldText = true; p.textSize = 44f
    val line = if (name.length > 22) name.take(21) + "…" else name
    c.drawText(line, size / 2f, 70f + side + 90f, p)
    return bmp.asImageBitmap()
}


/** A picture file read small enough for the shelf ([px] on its long side). */
internal fun readArt(f: java.io.File, px: Int): androidx.compose.ui.graphics.ImageBitmap? = runCatching {
    val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    android.graphics.BitmapFactory.decodeFile(f.path, o)
    val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = Integer.highestOneBit((maxOf(o.outWidth, o.outHeight) / px).coerceAtLeast(1)) }
    android.graphics.BitmapFactory.decodeFile(f.path, opts)?.asImageBitmap()
}.getOrNull()

/** The screenshots fetched for a game (Steam, Google Play, RAWG). */
private fun shotFiles(c: android.content.Context, pkg: String): List<java.io.File> = (0 until 4).map { steamShotFile(c, pkg, it) }.filter { it.isFile && it.length() > 0 }

/** The disc's picture: the game's wide hero art, else its first screenshot; null keeps the cover. */
private fun discArt(c: android.content.Context, pkg: String): androidx.compose.ui.graphics.ImageBitmap? =
    MegaGames.inner(c, pkg)?.asImageBitmap() ?: steamHeroFile(c, pkg).takeIf { it.isFile }?.let { readArt(it, 420) } ?: shotFiles(c, pkg).firstOrNull()?.let { readArt(it, 420) }

/** The booklet inside the case: each screenshot a spread, the hero art on its back. */
private suspend fun booklet(c: android.content.Context, pkg: String): com.umutk.pulse.extras.gamehub.cdshelf.CdManual = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    // the inside of the case (the back of the cover) is never plain white: the game's wide Steam picture, else one of its screenshots (the same one each time),
    // else its banner, its wide art or its cover
    val shots = shotFiles(c, pkg)
    val back = MegaGames.inner(c, pkg)?.asImageBitmap() ?: steamHeroFile(c, pkg).takeIf { it.isFile }?.let { readArt(it, 600) }
        ?: shots.shuffled(kotlin.random.Random(pkg.hashCode())).firstNotNullOfOrNull { readArt(it, 600) }
        ?: runCatching { GameArt.banner(c, pkg, 600) }.getOrNull()
        ?: CdArt.disc[pkg] ?: CdArt.cache[pkg]
        ?: runCatching { GameArt.cover(c, pkg, 600) }.getOrNull()
    com.umutk.pulse.extras.gamehub.cdshelf.CdManual(spreads = shots.mapNotNull { readArt(it, 900) }, back = back)
}
