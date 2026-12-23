package com.umutk.pulse

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** A story: a name, when it was, and the pictures it shows. */
internal class PhotoStory(val id: String, val title: String, val sub: String, val pics: List<Ph>)

/**
 * The gallery's stories, made on the phone from the dates alone: the same days in the years before, the days that were full of pictures
 * (days in a row are one story), the favourites and the full months. Screenshots, videos and the pictures of a burst stay out.
 */
internal object PhotoStories {
    private const val MAX = 24
    private const val DAY = 86_400_000L
    private val shots = Regex("screenshot|screen_?rec|ekran|sticker", RegexOption.IGNORE_CASE)

    /** At most [MAX] pictures spread over the whole time of [l] (oldest first), one of each burst. */
    private fun pick(l: List<Ph>): List<Ph> {
        val s = ArrayList<Ph>()
        for (p in l.sortedBy { it.date }) if (s.isEmpty() || p.date - s.last().date > 8000) s.add(p)
        return if (s.size <= MAX) s else List(MAX) { s[it * (s.size - 1) / (MAX - 1)] }
    }

    fun build(all: List<Ph>, favs: Set<String>, loc: Locale, now: Long = System.currentTimeMillis()): List<PhotoStory> {
        val l = all.filter { !it.video && it.date in 1..now && !shots.containsMatchIn(it.album) }
        if (l.isEmpty()) return emptyList()
        val cal = Calendar.getInstance()
        val out = ArrayList<PhotoStory>()
        val d1 = SimpleDateFormat("d MMMM yyyy", loc); val dm = SimpleDateFormat("d MMMM", loc); val dd = SimpleDateFormat("d", loc); val mo = SimpleDateFormat("MMMM", loc); val yr = SimpleDateFormat("yyyy", loc)
        fun sameMonth(a: Long, b: Long): Boolean { cal.timeInMillis = a; val m = cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH); cal.timeInMillis = b; return m == cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH) }
        fun range(a: Long, b: Long) = when { d1.format(Date(a)) == d1.format(Date(b)) -> d1.format(Date(a)); sameMonth(a, b) -> dd.format(Date(a)) + " – " + d1.format(Date(b)); else -> dm.format(Date(a)) + " – " + d1.format(Date(b)) }
        // this time, years ago: three days on each side
        for (y in 1..25) {
            cal.timeInMillis = now; cal.add(Calendar.YEAR, -y); val t = cal.timeInMillis
            val p = l.filter { it.date in t - 3 * DAY..t + 3 * DAY }
            if (p.size >= 3) out.add(PhotoStory("y$y", if (y == 1) tr("One year ago", "Bir yıl önce") else tr("$y years ago", "$y yıl önce"), range(p.minOf { it.date }, p.maxOf { it.date }), pick(p)))
        }
        // full days: far more pictures than on an ordinary day; days next to each other are one story
        val days = l.groupBy { cal.timeInMillis = it.date; cal.get(Calendar.YEAR) * 366 + cal.get(Calendar.DAY_OF_YEAR) }.toSortedMap()
        val usual = days.values.map { it.size }.sorted()[days.size / 2]
        val full = maxOf(10, usual * 2)
        val runs = ArrayList<ArrayList<Ph>>(); var last = Int.MIN_VALUE
        for ((k, p) in days) if (p.size >= full) { if (runs.isNotEmpty() && k - last == 1) runs.last().addAll(p) else runs.add(ArrayList(p)); last = k }
        runs.asReversed().take(24).forEach { r ->
            val a = r.minOf { it.date }; val b = r.maxOf { it.date }
            out.add(PhotoStory("d$a", range(a, b), tr("${r.size} pictures", "${r.size} resim"), pick(r)))
        }
        l.filter { it.src.uri.toString() in favs }.let { if (it.size >= 4) out.add(minOf(out.size, 2), PhotoStory("fav", tr("Favorites", "Favoriler"), tr("${it.size} pictures", "${it.size} resim"), pick(it))) }
        cal.timeInMillis = now; val thisMonth = cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH)
        l.groupBy { cal.timeInMillis = it.date; cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH) }.toSortedMap(compareByDescending { it }).filter { it.key != thisMonth && it.value.size >= 20 }.entries.take(18).forEach { (k, p) ->
            out.add(PhotoStory("m$k", mo.format(Date(p[0].date)).replaceFirstChar { it.titlecase(loc) }, yr.format(Date(p[0].date)), pick(p)))
        }
        return out
    }
}

/** The stories as cards: the first one large, the others two in a row. */
@Composable
internal fun PhotoStoriesPage(all: List<Ph>, favs: Set<String>, loc: Locale, onPlay: (List<PhotoStory>, Int) -> Unit) {
    val list by produceState<List<PhotoStory>?>(null, all, favs, loc) { value = withContext(Dispatchers.Default) { PhotoStories.build(all, favs, loc) } }
    val l = list ?: return
    if (l.isEmpty()) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LIc(Icons.Outlined.Slideshow, T.sub, 56.dp) }; return }
    val shape = RoundedCornerShape(if (T.material) 26.dp else T.radius.coerceAtMost(8.dp))
    LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp, 4.dp, 12.dp, 170.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(l, key = { _, s -> s.id }, span = { i, _ -> GridItemSpan(if (i == 0) 2 else 1) }) { i, s ->
            Box(Modifier.fillMaxWidth().aspectRatio(if (i == 0) 1.05f else .78f).clip(shape).border(1.dp, T.line, shape).clickable { onPlay(l, i) }) {
                ImgThumb(s.pics[s.pics.size / 2].src, Modifier.fillMaxSize(), if (i == 0) 900 else 520)
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.5f).background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .62f)))))
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text(s.title, color = Color.White, fontSize = if (i == 0) 26.sp else 17.sp, lineHeight = if (i == 0) 30.sp else 21.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(s.sub, color = Color.White.copy(alpha = .85f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/**
 * Plays a story over the whole screen: each picture drifts slowly closer and melts into the next, the bars at the top show how far it is.
 * A tap at the right goes on, at the left back, a held finger stops it, a swipe down leaves; the next story follows the last picture.
 */
@Composable
internal fun PhotoStoryPlayer(stories: List<PhotoStory>, start: Int, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val view = LocalView.current
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = PhotosPrefs.keepOn } }
    BackHandler(onBack = onClose)
    var si by remember { mutableIntStateOf(start) }
    var pi by remember { mutableIntStateOf(0) }
    var held by remember { mutableStateOf(false) }
    val prog = remember { Animatable(0f) }
    var shown by remember { mutableStateOf<Triple<Int, Int, Bitmap>?>(null) }
    val ready = remember { HashMap<String, Bitmap>() }
    // half the screen's detail on the phones with little memory
    val px = remember { if (Runtime.getRuntime().maxMemory() < 200L * 1024 * 1024) 1000 else 1700 }
    val s = stories[si]
    fun next() { if (pi < s.pics.lastIndex) pi++ else if (si < stories.lastIndex) { si++; pi = 0 } else onClose() }
    fun prev() { if (pi > 0) pi-- else if (si > 0) { si--; pi = 0 } }
    LaunchedEffect(si, pi) {
        prog.snapTo(0f)
        val p = s.pics[pi]; val k = p.src.uri.toString()
        val b = ready[k] ?: withContext(Dispatchers.IO) { imgDecode(ctx, p.src, px) }
        // a picture that is gone or can't be read is passed over
        if (b == null) { next(); return@LaunchedEffect }
        ready.clear(); ready[k] = b
        shown = Triple(si, pi, b)
        s.pics.getOrNull(pi + 1)?.let { n -> withContext(Dispatchers.IO) { imgDecode(ctx, n.src, px) }?.let { ready[n.src.uri.toString()] = it } }
    }
    val on = shown?.let { it.first == si && it.second == pi } == true
    LaunchedEffect(si, pi, on, held) {
        if (!on || held) return@LaunchedEffect
        prog.animateTo(1f, tween((4200 * (1f - prog.value)).toInt().coerceAtLeast(1), easing = LinearEasing))
        next()
    }
    Box(Modifier.fillMaxSize().background(Color.Black)
        .pointerInput(Unit) { var dy = 0f; detectVerticalDragGestures(onDragStart = { dy = 0f }, onDragEnd = { if (dy > 140f) onClose() }, onVerticalDrag = { _, d -> dy += d }) }
        .pointerInput(si, stories) {
            detectTapGestures(onPress = { held = true; tryAwaitRelease(); held = false }, onLongPress = {}, onTap = { if (it.x < size.width * .32f) prev() else next() })
        }) {
        shown?.let { sh ->
            Crossfade(sh, animationSpec = tween(550), label = "story") { (a, i, b) ->
                val img = remember(b) { b.asImageBitmap() }
                // drifts closer on one picture, away on the next; the picture on its way out stays where it was
                val mine = a == si && i == pi
                val k = if (mine) prog.value else 1f
                val z = if (i % 2 == 0) 1f + .09f * k else 1.09f - .09f * k
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val screen = maxWidth / maxHeight; val pic = b.width / b.height.toFloat()
                    val whole = pic / screen > 1.6f || screen / pic > 1.6f
                    if (whole) {
                        // a wide picture on a tall screen is shown whole, over its own colours
                        val soft = remember(b) { Bitmap.createScaledBitmap(b, 12, 12, true).asImageBitmap() }
                        Image(soft, null, Modifier.fillMaxSize().graphicsLayer { alpha = .55f }, contentScale = ContentScale.FillBounds)
                    }
                    Image(img, null, Modifier.fillMaxSize().graphicsLayer { scaleX = z; scaleY = z; translationX = (z - 1f) * size.width * (if (i % 3 == 0) .3f else if (i % 3 == 1) -.3f else 0f) },
                        contentScale = if (whole) ContentScale.Fit else ContentScale.Crop)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(150.dp).background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = .55f), Color.Transparent))))
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                s.pics.indices.forEach { i ->
                    Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = .35f))) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(if (i < pi) 1f else if (i == pi) prog.value else 0f).background(Color.White))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                    Text(s.title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(s.sub, color = Color.White.copy(alpha = .85f), fontSize = 13.sp, maxLines = 1)
                }
                ImgIcBtn({ s.pics.getOrNull(pi)?.let { imgShare(ctx, it.src) } }) { LIc(Icons.Outlined.Share, Color.White, 22.dp) }
                ImgIcBtn(onClose) { LIc(Icons.Outlined.Close, Color.White, 22.dp) }
            }
        }
    }
}
