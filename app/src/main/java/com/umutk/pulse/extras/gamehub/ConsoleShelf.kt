package com.umutk.pulse.extras.gamehub

import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.umutk.pulse.R
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/*
 * The look of the Pulse games' web page inside Game Hub: a console's home screen. One game is chosen; its scene (and a short film of it) fills the
 * screen, its cover is the big one in the row. Upright, the chosen game is on top and every cover stands under it.
 * The names, lines, colours and scenes are the web page's own (assets/console); a game that is not there brings its cover and its name.
 */

private val BLUE = Color(0xFF2E7BFF); private val NIGHT = Color(0xFF0A1430); private val PLATE = Color(0xFF15264F); private val SOFT = Color(0xFF9FB2DE)
private val OUTFIT = FontFamily(Font(R.font.outfit_medium, FontWeight.Medium), Font(R.font.outfit_heavy, FontWeight.Bold))

private const val PHONE = "phone"; private const val MINI = "mini"
private val RACKS = listOf(PHONE, "big", "table", "short", "arcade", MINI)
private fun rackName(r: String) = when (r) { PHONE -> tr("Installed", "Yüklü"); "big" -> tr("Big games", "Büyük oyunlar"); "table" -> tr("Table games", "Masa oyunları"); "short" -> tr("Short games", "Kısa oyunlar"); "arcade" -> tr("Arcade", "Atari salonu"); else -> tr("Mini games", "Mini oyunlar") }

/** What the page knows of one game. */
private class About(val rack: String, val name: Pair<String, String>, val line: Pair<String, String>, val kind: String, val hue: Color, val deep: Color, val at: BiasAlignment, val place: Int)

private object ConsoleData {
    @Volatile private var about: Map<String, About>? = null
    @Volatile private var files: Set<String> = emptySet()
    private fun color(s: String) = runCatching { Color(android.graphics.Color.parseColor(s)) }.getOrDefault(BLUE)

    /** Read once, off the main thread. */
    fun load(c: Context): Map<String, About> = about ?: synchronized(this) {
        about ?: runCatching {
            files = c.assets.list("console")?.toSet() ?: emptySet()
            val o = JSONObject(c.assets.open("console/games.json").bufferedReader().use { it.readText() }); val m = HashMap<String, About>()
            val all = o.getJSONArray("games"); for (i in 0 until all.length()) { val g = all.getJSONObject(i); val k = g.getString("id"); val t = g.getJSONArray("t"); val d = g.getJSONArray("d")
                val p = g.optString("p", "50% 50%").replace("%", "").split(' ').mapNotNull { it.toFloatOrNull() }
                m[k] = About(g.getString("g"), t.getString(0) to t.getString(1), d.getString(0) to d.getString(1), g.optString("k"), color(g.optString("c")), color(g.optString("d2")), BiasAlignment((p.getOrElse(0) { 50f } - 50f) / 50f, (p.getOrElse(1) { 50f } - 50f) / 50f), m.size) }
            m as Map<String, About>
        }.getOrDefault(emptyMap()).also { about = it }
    }

    fun id(pkg: String) = if (MegaGames.isMega(pkg)) pkg.removePrefix(MegaGames.PREFIX) else if (HtmlGames.isHtml(pkg)) HtmlGames.idOf(pkg).removePrefix("arc") else ""
    fun of(pkg: String): About? = if (isWebGame(pkg)) about?.get(id(pkg)) else null
    /** The place the web page gives a game on its rack; a new one comes after those. */
    fun place(pkg: String) = of(pkg)?.place ?: 1000
    fun name(g: GameRow) = of(g.pkg)?.name?.let { tr(it.first, it.second) } ?: g.name
    fun rack(pkg: String): String = when {
        !isWebGame(pkg) -> PHONE
        of(pkg) != null -> of(pkg)!!.rack
        MegaGames.isMega(pkg) -> if (MegaGames.LIST.any { it.big && it.id == id(pkg) }) "arcade" else MINI
        ArcadePack.table(HtmlGames.idOf(pkg)) -> "table"
        else -> "short"
    }
    fun line(c: Context, pkg: String): String = of(pkg)?.line?.let { tr(it.first, it.second) }
        ?: if (MegaGames.isMega(pkg)) MegaGames.desc(pkg) else if (HtmlGames.isHtml(pkg)) runCatching { HtmlGames.list(c).firstOrNull { it.id == HtmlGames.idOf(pkg) }?.desc }.getOrNull().orEmpty() else ""
    fun kind(pkg: String) = when (of(pkg)?.kind) { "rpg" -> tr("Role playing", "Rol yapma"); "act" -> tr("Action", "Aksiyon"); "card" -> tr("Cards", "Kart"); "table" -> tr("Table", "Masa"); "strat" -> tr("Strategy", "Strateji"); "puz" -> tr("Puzzle", "Bulmaca"); "calm" -> tr("Calm", "Sakin"); "race" -> tr("Racing", "Yarış")
        else -> WebRacks.name(WebRacks.of(pkg)) }
    fun hasScene(pkg: String) = isWebGame(pkg) && "${id(pkg)}.webp" in files
    fun hasFilm(pkg: String) = isWebGame(pkg) && "${id(pkg)}.mp4" in files

    private val scenes = object : android.util.LruCache<String, ImageBitmap>(5) {}
    private val covers = object : android.util.LruCache<String, ImageBitmap>(24 * 1024) { override fun sizeOf(key: String, value: ImageBitmap) = (value.width * value.height * 4 / 1024).coerceAtLeast(1) }
    /** The scene that fills the screen: the web page's own, or the wide art of an app of the phone. */
    fun scene(c: Context, pkg: String): ImageBitmap? = scenes.get(pkg) ?: runCatching {
        if (hasScene(pkg)) c.assets.open("console/${id(pkg)}.webp").use { android.graphics.BitmapFactory.decodeStream(it) }?.asImageBitmap()
        else if (isWebGame(pkg)) null
        else steamHeroFile(c, pkg).takeIf { it.isFile }?.let { decode(it.path, 1280) } ?: GameArt.banner(c, pkg, 1280)?.takeIf { it.width > it.height * 1.2f }
    }.getOrNull()?.also { scenes.put(pkg, it) }
    /** The cover on the row, small: at most [px] wide. */
    fun cover(c: Context, pkg: String): ImageBitmap? { val key = pkg + GameArt.version.intValue
        return covers.get(key) ?: runCatching {
            if (HtmlGames.isHtml(pkg)) HtmlGames.coverFile(c, HtmlGames.idOf(pkg)).takeIf { it.isFile }?.let { decode(it.path, 420) }
            else if (MegaGames.isMega(pkg)) MegaGames.cover(c, id(pkg))?.asImageBitmap()
            else GameArt.cover(c, pkg, 420) ?: GameArt.banner(c, pkg, 420)
        }.getOrNull()?.also { covers.put(key, it) } }
    private fun decode(path: String, w: Int): ImageBitmap? { val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }; android.graphics.BitmapFactory.decodeFile(path, o)
        var s = 1; while (o.outWidth / (s * 2) >= w) s *= 2
        return android.graphics.BitmapFactory.decodeFile(path, android.graphics.BitmapFactory.Options().apply { inSampleSize = s })?.asImageBitmap() }
}

@Composable
private fun Say(s: String, size: TextUnit, color: Color = Color.White, bold: Boolean = false, lines: Int = 1, modifier: Modifier = Modifier, tight: Boolean = false, tall: Float = 1.2f) =
    Text(s, modifier, color = color, maxLines = lines, overflow = TextOverflow.Ellipsis, style = TextStyle(fontFamily = OUTFIT, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium, fontSize = size, lineHeight = size * tall, letterSpacing = if (tight) (-.035).em else 0.em))

/** The page. [games] in the order they are shown; the phone's own first. */
@Composable
internal fun ConsoleShelf(games: List<GameRow>, onPlay: (GameRow) -> Unit, onDetails: (GameRow) -> Unit, onMenu: () -> Unit, onSettings: () -> Unit) {
    val ctx = LocalContext.current
    val ready by produceState(false) { withContext(Dispatchers.IO) { ConsoleData.load(ctx) }; value = true }
    if (!ready || games.isEmpty()) { Box(Modifier.fillMaxSize().background(NIGHT)); return }
    val racks = remember(games) { games.groupBy { ConsoleData.rack(it.pkg) }.let { m -> RACKS.mapNotNull { r -> m[r]?.let { l -> r to if (r == PHONE || r == MINI) l else l.sortedBy { g -> ConsoleData.place(g.pkg) } } } } }
    // the game played last, else the first of the big ones
    var pkg by rememberSaveable { mutableStateOf(prefs(ctx).getString("consoleGame", null) ?: prefs(ctx).getString("lastGame", null) ?: "") }
    val cur = games.firstOrNull { it.pkg == pkg } ?: (racks.firstOrNull { it.first == "big" } ?: racks.first()).second.first()
    val rack = ConsoleData.rack(cur.pkg)
    var search by rememberSaveable { mutableStateOf(false) }
    fun pick(g: GameRow) { pkg = g.pkg; prefs(ctx).edit().putString("consoleGame", g.pkg).apply() }
    BackHandler(search) { search = false }
    val focus = remember { FocusRequester() }
    LaunchedEffect(search) { if (!search) runCatching { focus.requestFocus() } }
    BoxWithConstraints(Modifier.fillMaxSize().background(NIGHT).focusRequester(focus).focusable().onKeyEvent { e ->
        if (e.type != KeyEventType.KeyDown || search) return@onKeyEvent false
        val row = racks.first { it.first == rack }.second; val i = row.indexOf(cur); val r = racks.indexOfFirst { it.first == rack }
        when (e.nativeKeyEvent.keyCode) {
            android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> { row.getOrNull(i + 1)?.let { pick(it) }; true }
            android.view.KeyEvent.KEYCODE_DPAD_LEFT -> { row.getOrNull(i - 1)?.let { pick(it) }; true }
            android.view.KeyEvent.KEYCODE_DPAD_DOWN, android.view.KeyEvent.KEYCODE_BUTTON_R1 -> { racks.getOrNull(r + 1)?.let { pick(it.second.first()) }; true }
            android.view.KeyEvent.KEYCODE_DPAD_UP, android.view.KeyEvent.KEYCODE_BUTTON_L1 -> { racks.getOrNull(r - 1)?.let { pick(it.second.first()) }; true }
            android.view.KeyEvent.KEYCODE_BUTTON_A, android.view.KeyEvent.KEYCODE_ENTER, android.view.KeyEvent.KEYCODE_DPAD_CENTER -> { if (e.nativeKeyEvent.repeatCount == 0) onPlay(cur); true }
            android.view.KeyEvent.KEYCODE_BUTTON_Y -> { onDetails(cur); true }
            android.view.KeyEvent.KEYCODE_BUTTON_X -> { search = true; true }
            else -> false
        }
    }) {
        val w = maxWidth; val h = maxHeight
        if (search) SearchPage(games, w, onPlay = { pick(it); onPlay(it) }, onDetails = onDetails) { search = false }
        else if (w < 600.dp && h > w) Upright(racks, cur, h, onPick = { pick(it) }, onPlay, onDetails, onMenu, onSettings) { search = true }
        else Wide(racks, rack, cur, w, h, onPick = { pick(it) }, onPlay, onDetails, onMenu, onSettings) { search = true }
    }
}

/** The scene of the chosen game, its film over it after a moment, and the shades that keep the words readable. */
@Composable
private fun Scene(g: GameRow, wide: Boolean, modifier: Modifier) {
    val ctx = LocalContext.current; val a = ConsoleData.of(g.pkg); val deep by animateColorAsState(a?.deep ?: Color(0xFF0F2147), tween(500), label = "deep")
    Box(modifier.background(deep)) {
        Crossfade(g.pkg, animationSpec = tween(500), label = "scene") { p ->
            val scene by produceState<ImageBitmap?>(null, p) { value = withContext(Dispatchers.IO) { ConsoleData.scene(ctx, p) } }
            val box by produceState<ImageBitmap?>(null, p) { value = withContext(Dispatchers.IO) { if (ConsoleData.hasScene(p)) null else ConsoleData.cover(ctx, p) ?: if (isWebGame(p)) null else GameArt.icon(ctx, p, 256) } }
            val s = scene; val b = box
            Box(Modifier.fillMaxSize()) {
                if (s != null) Image(s, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = ConsoleData.of(p)?.at ?: Alignment.Center)
                else if (b != null) {
                    // a game with no scene of its own: its box stands on its own colours
                    com.umutk.pulse.features.SoftArt(b, 40.dp, Modifier.fillMaxSize(), .6f)
                    val m = if (wide) Modifier.align(BiasAlignment(1f, -.42f)).padding(end = 48.dp).then(if (b.height > b.width) Modifier.fillMaxHeight(.56f) else Modifier.fillMaxWidth(.34f)) else Modifier.align(Alignment.TopCenter).padding(top = 66.dp).fillMaxWidth(.5f)
                    Image(b, null, m.aspectRatio((b.width.toFloat() / b.height).coerceIn(.6f, 2.2f), matchHeightConstraintsFirst = b.height > b.width && wide).clip(RoundedCornerShape(18.dp)), contentScale = ContentScale.Crop)
                }
            }
        }
        if (ConsoleData.hasFilm(g.pkg)) androidx.compose.runtime.key(g.pkg) { Film(ConsoleData.id(g.pkg), Modifier.fillMaxSize()) }
        val ink = lerp(deep, Color(0xFF0B1A4A), .55f)
        if (wide) Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to ink.copy(alpha = .9f), .34f to ink.copy(alpha = .48f), .62f to Color.Transparent)))
        Box(Modifier.fillMaxSize().background(if (wide) Brush.verticalGradient(0f to Color(0x9E08102A), .16f to Color.Transparent, .48f to Color.Transparent, .74f to NIGHT.copy(alpha = .55f), .98f to NIGHT)
            else Brush.verticalGradient(0f to Color(0x9E08102A), .2f to Color.Transparent, .4f to Color.Transparent, .74f to NIGHT.copy(alpha = .72f), 1f to NIGHT)))
    }
}

/** A few seconds of the game, silent and over and over; it rests while Pulse is not in front, and does not start with power saving on. */
@Composable
private fun Film(id: String, modifier: Modifier) {
    val ctx = LocalContext.current; val owner = LocalLifecycleOwner.current
    var go by remember { mutableStateOf(false) }; var seen by remember { mutableStateOf(false) }
    val player = remember { arrayOfNulls<MediaPlayer>(1) }
    LaunchedEffect(Unit) { delay(500); val pm = ctx.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager; go = pm?.isPowerSaveMode != true }
    fun close() { player[0]?.let { p -> runCatching { p.setSurface(null) }; runCatching { p.release() } }; player[0] = null }
    DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_PAUSE) runCatching { player[0]?.pause() } else if (e == Lifecycle.Event.ON_RESUME && seen) runCatching { player[0]?.start() } }
        owner.lifecycle.addObserver(o); onDispose { owner.lifecycle.removeObserver(o); close() }
    }
    val alpha by animateFloatAsState(if (seen) 1f else 0f, tween(500), label = "film")
    if (go) AndroidView(factory = { c ->
        TextureView(c).also { v ->
            v.isOpaque = false
            var vw = 0; var vh = 0
            // fills the place without stretching, cut at the edges
            fun fit() { if (vw <= 0 || vh <= 0 || v.width <= 0 || v.height <= 0) return; val s = maxOf(v.width.toFloat() / vw, v.height.toFloat() / vh)
                v.setTransform(Matrix().apply { setScale(s * vw / v.width, s * vh / v.height, v.width / 2f, v.height / 2f) }) }
            v.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                    close()
                    runCatching {
                        val p = MediaPlayer(); player[0] = p
                        c.assets.openFd("console/$id.mp4").use { f -> p.setDataSource(f.fileDescriptor, f.startOffset, f.length) }
                        val s = Surface(st); p.setSurface(s); s.release()
                        p.setVolume(0f, 0f); p.isLooping = true
                        p.setOnVideoSizeChangedListener { _, a, b -> vw = a; vh = b; fit() }
                        p.setOnPreparedListener { if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) it.start(); seen = true }
                        p.setOnErrorListener { _, _, _ -> seen = false; true }
                        p.prepareAsync()
                    }.onFailure { close() }
                }
                override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) { fit() }
                override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean { close(); return true }
                override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
            }
        }
    }, modifier = modifier.graphicsLayer { this.alpha = alpha })
}

/** A cover, seven tenths as high as it is wide; the name is written on it when its picture does not say it. */
@Composable
private fun Cover(g: GameRow, modifier: Modifier, name: TextUnit, corner: Dp = 14.dp) {
    val ctx = LocalContext.current; val ver = GameArt.version.intValue
    val own = isWebGame(g.pkg) && MegaGames.isMega(g.pkg) && ConsoleData.hasScene(g.pkg)
    val art by produceState<ImageBitmap?>(null, g.pkg, ver) { value = withContext(Dispatchers.IO) { if (own) ConsoleData.scene(ctx, g.pkg) else ConsoleData.cover(ctx, g.pkg) ?: if (isWebGame(g.pkg)) null else GameArt.icon(ctx, g.pkg, 192) } }
    Box(modifier.aspectRatio(10f / 7f).clip(RoundedCornerShape(corner)).background(ConsoleData.of(g.pkg)?.hue ?: PLATE)) {
        val a = art
        if (a != null) {
            if (a.width >= a.height * 1.15f) Image(a, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else { com.umutk.pulse.features.SoftArt(a, 24.dp, Modifier.fillMaxSize(), .7f); Image(a, null, Modifier.fillMaxSize().padding(vertical = if (a.width == a.height) 14.dp else 0.dp), contentScale = ContentScale.Fit) }
        }
        if (own || a == null) Box(Modifier.fillMaxSize().background(Brush.verticalGradient(.28f to Color.Transparent, 1f to Color(0xDB08102A))).padding(horizontal = 10.dp, vertical = 9.dp), contentAlignment = Alignment.BottomStart) { Say(ConsoleData.name(g), name, bold = true, lines = 3, tight = true, tall = 1f) }
    }
}

@Composable
private fun RoundButton(icon: String, size: Dp = 44.dp, onClick: () -> Unit) = Box(Modifier.size(size).clip(CircleShape).background(Color(0xC712265C)).clickable(onClick = onClick), contentAlignment = Alignment.Center) { FluentIcon(icon, Color.White, size * .46f) }

@Composable
private fun Head(onMenu: () -> Unit, onSettings: () -> Unit, onSearch: () -> Unit, modifier: Modifier = Modifier, middle: @Composable () -> Unit = {}) = Row(modifier, verticalAlignment = Alignment.CenterVertically) {
    RoundButton("menu", onClick = onMenu); Say("Pulse", 22.sp, bold = true, tight = true, modifier = Modifier.padding(start = 12.dp))
    Box(Modifier.weight(1f)) { middle() }
    RoundButton("search", onClick = onSearch); Spacer(Modifier.width(8.dp)); RoundButton("settings", onClick = onSettings)
}

/** Fluent's filled Play. */
@Composable
private fun PlayMark(size: Dp) { val p = remember { com.umutk.pulse.FluentColor.map.getValue("play").map { androidx.compose.ui.graphics.vector.PathParser().parsePathString(it).toPath() } }
    androidx.compose.foundation.Canvas(Modifier.size(size)) { scale(this.size.width / 24f, androidx.compose.ui.geometry.Offset.Zero) { p.forEach { drawPath(it, Color.White) } } } }

/** The big blue button and the one beside it that opens the game's page. */
@Composable
private fun Go(g: GameRow, high: Dp, grow: Boolean, onPlay: (GameRow) -> Unit, onDetails: (GameRow) -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
    Row((if (grow) Modifier.weight(1f) else Modifier).height(high).clip(CircleShape).background(BLUE).clickable { onPlay(g) }.padding(horizontal = high * .5f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        PlayMark(high * .36f); Say(tr("Play", "Oyna"), (high.value * .37f).sp, bold = true, modifier = Modifier.padding(start = 12.dp))
    }
    RoundButton("info", high) { onDetails(g) }
}

@Composable
private fun Tabs(racks: List<Pair<String, List<GameRow>>>, on: String, plate: Boolean, modifier: Modifier = Modifier, side: Dp = 0.dp, pick: (String) -> Unit) = Row(modifier.horizontalScroll(rememberScrollState()).padding(horizontal = side), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    for ((r, _) in racks) { val o = r == on; Box(Modifier.clip(CircleShape).background(if (o) (if (plate) BLUE else Color.White) else if (plate) PLATE else Color.Transparent).clickable { pick(r) }.padding(horizontal = 15.dp, vertical = 9.dp)) { Say(rackName(r), 15.sp, if (o && !plate) Color(0xFF0A0B10) else if (o || plate) Color.White else Color.White.copy(alpha = .8f)) } }
}

@Composable
private fun Tag(g: GameRow) = Box(Modifier.clip(RoundedCornerShape(7.dp)).background(ConsoleData.of(g.pkg)?.hue ?: BLUE).padding(horizontal = 10.dp, vertical = 4.dp)) { Say(ConsoleData.kind(g.pkg), 14.sp, bold = true) }

/** Held sideways, on a tablet or a wide window: the scene fills everything, one rack stands at the foot. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Wide(racks: List<Pair<String, List<GameRow>>>, rack: String, cur: GameRow, w: Dp, h: Dp, onPick: (GameRow) -> Unit, onPlay: (GameRow) -> Unit, onDetails: (GameRow) -> Unit, onMenu: () -> Unit, onSettings: () -> Unit, onSearch: () -> Unit) {
    val ctx = LocalContext.current; val low = h < 500.dp; val x = if (low || w < 840.dp) 20.dp else 48.dp; val row = racks.first { it.first == rack }.second
    val line by produceState("", cur.pkg) { value = withContext(Dispatchers.IO) { ConsoleData.line(ctx, cur.pkg) } }
    val list = rememberLazyListState()
    LaunchedEffect(cur.pkg, rack) { val i = row.indexOf(cur); if (i >= 0) list.animateScrollToItem(maxOf(0, i - 1)) }
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(Modifier.fillMaxSize()) {
        Scene(cur, true, Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize()) {
            Head(onMenu, onSettings, onSearch, Modifier.fillMaxWidth().padding(horizontal = x, vertical = if (low) 8.dp else 18.dp)) {
                if (w > 700.dp) Tabs(racks, rack, false, Modifier.padding(horizontal = 16.dp)) { r -> onPick(racks.first { it.first == r }.second.first()) }
            }
            if (w <= 700.dp) Tabs(racks, rack, false, Modifier, x) { r -> onPick(racks.first { it.first == r }.second.first()) }
            Column(Modifier.weight(1f).padding(horizontal = x).widthIn(max = if (low) 460.dp else 640.dp), verticalArrangement = Arrangement.Center) {
                if (!low) { Tag(cur); Spacer(Modifier.height(16.dp)) }
                Say(ConsoleData.name(cur), if (low) 32.sp else if (w < 1000.dp) 56.sp else 76.sp, bold = true, lines = 2, tight = true, tall = .96f)
                if (line.isNotEmpty()) Say(line, if (low) 14.sp else 20.sp, lines = if (low) 2 else 3, tall = 1.35f, modifier = Modifier.padding(top = if (low) 6.dp else 16.dp))
                Spacer(Modifier.height(if (low) 10.dp else 24.dp)); Go(cur, if (low) 46.dp else 64.dp, false, onPlay, onDetails)
            }
            val small = if (low) 104.dp else 160.dp
            LazyRow(Modifier.fillMaxWidth().height((if (low) 104.dp else 214.dp) + nav), state = list, horizontalArrangement = Arrangement.spacedBy(if (low) 12.dp else 18.dp), contentPadding = PaddingValues(start = x, end = x, top = 8.dp, bottom = nav + 8.dp), verticalAlignment = Alignment.Top) {
                itemsIndexed(row, key = { _, g -> g.pkg }) { _, g ->
                    val on = g.pkg == cur.pkg; val wide by animateDpAsState(if (on && !low) 226.dp else if (on) 120.dp else small, tween(300), label = "w")
                    Column(Modifier.width(wide)) {
                        // the ring stands off the cover by a dark gap
                        Box(Modifier.clip(RoundedCornerShape(18.dp)).then(if (on) Modifier.border(3.dp, BLUE, RoundedCornerShape(18.dp)).padding(6.dp) else Modifier).combinedClickable(onLongClick = { onDetails(g) }) { if (on) onPlay(g) else onPick(g) }) { Cover(g, Modifier.fillMaxWidth(), if (on && !low) 24.sp else 15.sp) }
                        if (!low) Say(ConsoleData.name(g), 14.sp, Color.White.copy(alpha = if (on) 1f else .8f), modifier = Modifier.padding(top = 8.dp, start = 4.dp))
                    }
                }
            }
        }
    }
}

/** Upright: the chosen game on top, swiped sideways (it moves on by itself until it is touched), and every cover under it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Upright(racks: List<Pair<String, List<GameRow>>>, cur: GameRow, h: Dp, onPick: (GameRow) -> Unit, onPlay: (GameRow) -> Unit, onDetails: (GameRow) -> Unit, onMenu: () -> Unit, onSettings: () -> Unit, onSearch: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); val grid = rememberLazyGridState(); val owner = LocalLifecycleOwner.current
    val front = remember(racks) { racks.flatMap { it.second }.filter { ConsoleData.hasScene(it.pkg) && ConsoleData.rack(it.pkg) == "big" }.take(10).ifEmpty { racks.first().second.take(10) } }
    val now by rememberUpdatedState(cur); val choose by rememberUpdatedState(onPick)
    var auto by rememberSaveable { mutableStateOf(true) }
    fun turn(n: Int) { val i = front.indexOfFirst { it.pkg == now.pkg }; choose(front[((if (i < 0) (if (n > 0) -1 else 0) else i) + n + front.size) % front.size]) }
    LaunchedEffect(auto, front) { while (auto) { delay(8000); if (auto && owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && grid.firstVisibleItemIndex == 0 && !grid.isScrollInProgress && front.size > 1) turn(1) } }
    // where each rack starts in the list: the top, the tabs, then a title and its covers
    val starts = remember(racks) { var i = 1; racks.map { (r, l) -> (r to i).also { i += 1 + l.size } } }
    val rack by remember(starts) { androidx.compose.runtime.derivedStateOf { val f = grid.firstVisibleItemIndex; starts.lastOrNull { it.second <= f + 1 }?.first ?: starts.first().first } }
    val away by remember { androidx.compose.runtime.derivedStateOf { grid.firstVisibleItemIndex > 0 } }
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(); val top = (h * .5f).coerceIn(340.dp, 520.dp)
    fun go(r: String) { auto = false; scope.launch { grid.animateScrollToItem(starts.first { it.first == r }.second, -(62 * ctx.resources.displayMetrics.density).toInt()) } }
    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(), state = grid, contentPadding = PaddingValues(bottom = nav + 28.dp)) {
            item(key = "top", span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Box(Modifier.fillMaxWidth().height(top).pointerInput(front) { var d = 0f; detectHorizontalDragGestures(onDragStart = { d = 0f; auto = false }, onDragEnd = { if (d > 40.dp.toPx()) turn(-1) else if (d < -40.dp.toPx()) turn(1) }) { ch, by -> ch.consume(); d += by } }) {
                        Scene(cur, false, Modifier.fillMaxSize())
                        val line by produceState("", cur.pkg) { value = withContext(Dispatchers.IO) { ConsoleData.line(ctx, cur.pkg) } }
                        Head(onMenu, onSettings, onSearch, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp))
                        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 18.dp)) {
                            Tag(cur); Say(ConsoleData.name(cur), 42.sp, bold = true, lines = 2, tight = true, tall = .96f, modifier = Modifier.padding(top = 9.dp))
                            if (line.isNotEmpty()) Say(line, 16.sp, lines = 2, tall = 1.35f, modifier = Modifier.padding(top = 7.dp))
                            Spacer(Modifier.height(13.dp)); Go(cur, 56.dp, true, { auto = false; onPlay(it) }, onDetails)
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 13.dp, bottom = 9.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                        for (g in front) { val on = g.pkg == cur.pkg; val wide by animateDpAsState(if (on) 22.dp else 7.dp, label = "dot"); Box(Modifier.size(wide, 7.dp).clip(CircleShape).background(if (on) BLUE else Color(0xFF34508F))) }
                    }
                    Tabs(racks, "", true, Modifier.padding(vertical = 6.dp), 16.dp) { go(it) }
                }
            }
            for ((r, l) in racks) {
                item(key = "t$r", span = { GridItemSpan(maxLineSpan) }) { Say(rackName(r), 21.sp, bold = true, tight = true, modifier = Modifier.padding(start = 18.dp, top = 18.dp, bottom = 8.dp)) }
                items(l, key = { it.pkg }, contentType = { "cover" }) { g -> val at = l.indexOf(g) % 3
                    Column(Modifier.padding(start = (18 - 8 * at).dp, end = (2 + 8 * at).dp, bottom = 14.dp).combinedClickable(onLongClick = { onDetails(g) }) { auto = false; onPlay(g) }) {
                        Cover(g, Modifier.fillMaxWidth(), 14.sp, 12.dp); Say(ConsoleData.name(g), 13.sp, lines = 2, tall = 1.15f, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
        // the tabs stay at the top once the list has moved past them
        if (away) Box(Modifier.fillMaxWidth().background(NIGHT)) { Tabs(racks, rack, true, Modifier.padding(vertical = 10.dp), 16.dp) { go(it) } }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchPage(games: List<GameRow>, w: Dp, onPlay: (GameRow) -> Unit, onDetails: (GameRow) -> Unit, onClose: () -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }; var kind by rememberSaveable { mutableStateOf("") }; val focus = remember { FocusRequester() }
    val kinds = remember(games) { games.map { ConsoleData.kind(it.pkg) }.distinct() }
    val shown = remember(games, q, kind) { val s = q.trim(); games.filter { (kind.isEmpty() || ConsoleData.kind(it.pkg) == kind) && (s.isEmpty() || it.name.contains(s, true) || ConsoleData.name(it).contains(s, true)) } }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(); val n = when { w < 600.dp -> 3; w < 1000.dp -> 5; else -> 6 }
    Column(Modifier.fillMaxSize().background(NIGHT)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundButton("back", onClick = onClose); Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(16.dp)).background(PLATE).padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
                if (q.isEmpty()) Say(tr("Search ${games.size} games", "${games.size} oyunda ara"), 17.sp, SOFT)
                androidx.compose.foundation.text.BasicTextField(q, { q = it }, Modifier.fillMaxWidth().focusRequester(focus), singleLine = true, cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White), textStyle = TextStyle(color = Color.White, fontFamily = OUTFIT, fontWeight = FontWeight.Medium, fontSize = 17.sp))
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            for (k in listOf("") + kinds) Box(Modifier.clip(CircleShape).background(if (k == kind) BLUE else PLATE).clickable { kind = k }.padding(horizontal = 15.dp, vertical = 9.dp)) { Say(k.ifEmpty { tr("All", "Hepsi") }, 15.sp) }
        }
        if (shown.isEmpty()) Say(tr("No game by that name.", "Bu adda bir oyun yok."), 18.sp, SOFT, modifier = Modifier.padding(22.dp))
        LazyVerticalGrid(GridCells.Fixed(n), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = nav + 28.dp)) {
            items(shown, key = { it.pkg }) { g -> Column(Modifier.combinedClickable(onLongClick = { onDetails(g) }) { onPlay(g) }) { Cover(g, Modifier.fillMaxWidth(), 14.sp, 12.dp); Say(ConsoleData.name(g), 13.sp, lines = 2, tall = 1.15f, modifier = Modifier.padding(top = 6.dp)) } }
        }
    }
}
