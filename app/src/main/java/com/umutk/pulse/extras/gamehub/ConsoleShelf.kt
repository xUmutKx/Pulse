package com.umutk.pulse.extras.gamehub

import com.umutk.pulse.extras.store.PackAssets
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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.draw.drawBehind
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
 * The look of the Pulse games' web page inside Game Hub: a console's home screen. One game is chosen; its scene (and a short film of it) fills
 * the top and fades into the page; the racks stand under it, one row each. The page is black, a soft black or night blue (Settings).
 * The names, lines, colours and scenes are the web page's own (assets/console); a game that is not there brings its cover and its name.
 */

private val BLUE = Color(0xFF2E7BFF)
/** The colours of the page: pure black (the first choice), a soft black, or the web page's night blue. [on] with [onInk] is the big button and the chosen tab. */
internal class Tone(val bg: Color, val plate: Color, val soft: Color, val round: Color, val on: Color, val onInk: Color, val ring: Color, val dot: Color)
private val TONES = mapOf(
    "amoled" to Tone(Color.Black, Color(0xFF1A1A1C), Color(0xFF9A9AA0), Color(0xB32A2A2D), Color.White, Color.Black, Color.White, Color(0xFF4A4A4E)),
    "soft" to Tone(Color(0xFF141416), Color(0xFF29292C), Color(0xFFA4A4AA), Color(0xB338383C), Color.White, Color.Black, Color.White, Color(0xFF55555A)),
    "night" to Tone(Color(0xFF0A1430), Color(0xFF15264F), Color(0xFF9FB2DE), Color(0xC712265C), BLUE, Color.White, BLUE, Color(0xFF34508F)))
internal fun consoleTone(c: Context): String = prefs(c).getString("consoleTone", null).let { if (it in TONES.keys) it!! else "amoled" }
private val LocalTone = androidx.compose.runtime.staticCompositionLocalOf { TONES.getValue("amoled") }
private val T: Tone @Composable get() = LocalTone.current
private val OUTFIT = FontFamily(Font(R.font.outfit_medium, FontWeight.Medium), Font(R.font.outfit_heavy, FontWeight.Bold))

private const val RECENT = "recent"; private const val PHONE = "phone"; private const val MINI = "mini"
private val RACKS = listOf(PHONE, "big", "soon", "table", "short", "arcade", MINI)
private fun rackName(r: String) = when (r) { RECENT -> tr("Continue playing", "Oynamaya devam et"); PHONE -> tr("Installed", "Yüklü"); "big" -> tr("Big games", "Büyük oyunlar"); "soon" -> tr("Under construction", "Yapım aşamasında"); "table" -> tr("Table games", "Masa oyunları"); "short" -> tr("Short games", "Kısa oyunlar"); "arcade" -> tr("Arcade", "Atari salonu"); else -> tr("Mini games", "Mini oyunlar") }

/** What the page knows of one game. */
private class About(val rack: String, val name: Pair<String, String>, val line: Pair<String, String>, val kind: String, val hue: Color, val deep: Color, val at: BiasAlignment, val place: Int, /** Still being made. */ val wip: Boolean)

private object ConsoleData {
    @Volatile private var about: Map<String, About>? = null
    private var files by androidx.compose.runtime.mutableStateOf<Set<String>>(emptySet())
    private fun color(s: String) = runCatching { Color(android.graphics.Color.parseColor(s)) }.getOrDefault(BLUE)

    /** The scenes and films that are on the phone: they come in a pack of their own on the first look at this shelf (PackAssets), until then the colours stand alone. */
    fun look(c: Context) { files = java.io.File(com.umutk.pulse.extras.store.StoreInstaller.dataDir(c, PackAssets.CONSOLE), ".").list()?.toSet() ?: emptySet() }

    /** Read once, off the main thread. */
    fun load(c: Context): Map<String, About> = about ?: synchronized(this) {
        about ?: runCatching {
            look(c); PackAssets.fetch(c, PackAssets.CONSOLE)
            val o = JSONObject(c.assets.open("console/games.json").bufferedReader().use { it.readText() }); val m = HashMap<String, About>()
            fun put(k: String, g: JSONObject) { val t = g.getJSONArray("t"); val d = g.getJSONArray("d")
                val p = g.optString("p", "50% 50%").replace("%", "").split(' ').mapNotNull { it.toFloatOrNull() }
                val soon = g.optInt("soon") == 1; m[k] = About(if (soon) "soon" else g.getString("g"), t.getString(0) to t.getString(1), d.getString(0) to d.getString(1), g.optString("k"), color(g.optString("c")), color(g.optString("d2")), BiasAlignment((p.getOrElse(0) { 50f } - 50f) / 50f, (p.getOrElse(1) { 50f } - 50f) / 50f), m[k]?.place ?: m.size, soon || g.optInt("wip") == 1) }
            val all = o.getJSONArray("games"); for (i in 0 until all.length()) all.getJSONObject(i).let { put(it.getString("id"), it) }
            // the list of the game updates is newer than the APK: games made since, and those that are no longer being made
            runCatching { val l = JSONObject(java.io.File(com.umutk.pulse.BigFiles.dir(c, "gamehub"), "games.json").readText()).getJSONObject("games"); for (k in l.keys()) l.getJSONObject(k).optJSONObject("a")?.let { a -> runCatching { put(k, a) } } }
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
    fun wip(pkg: String) = of(pkg)?.wip == true
    fun hasScene(pkg: String) = isWebGame(pkg) && "${id(pkg)}.webp" in files
    fun hasFilm(pkg: String) = isWebGame(pkg) && "${id(pkg)}.mp4" in files

    private val scenes = object : android.util.LruCache<String, ImageBitmap>(5) {}
    private val covers = object : android.util.LruCache<String, ImageBitmap>(24 * 1024) { override fun sizeOf(key: String, value: ImageBitmap) = (value.width * value.height * 4 / 1024).coerceAtLeast(1) }
    /** The scene that fills the screen: the web page's own, or the wide art of an app of the phone. */
    fun scene(c: Context, pkg: String): ImageBitmap? = scenes.get(pkg) ?: runCatching {
        if (hasScene(pkg)) PackAssets.open(c, PackAssets.CONSOLE, "${id(pkg)}.webp").use { android.graphics.BitmapFactory.decodeStream(it) }?.asImageBitmap()
        else if (isWebGame(pkg)) promo(c, pkg).firstOrNull()?.let { decode(it.path, 1280) }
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

/** The promo pictures a web game brings in its folder (promo/1.jpg, 2.jpg ...). */
internal fun promo(c: Context, pkg: String): List<java.io.File> = if (!HtmlGames.isHtml(pkg)) emptyList() else java.io.File(HtmlGames.dir(c, HtmlGames.idOf(pkg)), "promo").listFiles().orEmpty().filter { it.nameWithoutExtension.toIntOrNull() != null }.sortedBy { it.nameWithoutExtension.toInt() }
/** Whether [pkg] is still being made; reads the list of the games, so not on the main thread. */
internal fun underConstruction(c: Context, pkg: String): Boolean { ConsoleData.load(c); return ConsoleData.wip(pkg) }

/** The mark of a game that is still being made. */
@Composable
internal fun WipMark(size: TextUnit, modifier: Modifier = Modifier) = Text(tr("Under construction", "Yapım aşamasında"), modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xFFFFD24A)).padding(horizontal = 8.dp, vertical = 3.dp), color = Color(0xFF17130A), maxLines = 1, style = TextStyle(fontFamily = OUTFIT, fontWeight = FontWeight.Bold, fontSize = size))

@Composable
private fun Say(s: String, size: TextUnit, color: Color = Color.White, bold: Boolean = false, lines: Int = 1, modifier: Modifier = Modifier, tight: Boolean = false, tall: Float = 1.2f) =
    Text(s, modifier, color = color, maxLines = lines, overflow = TextOverflow.Ellipsis, style = TextStyle(fontFamily = OUTFIT, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium, fontSize = size, lineHeight = size * tall, letterSpacing = if (tight) (-.035).em else 0.em))

/** The page. [games] in the order they are shown; the phone's own first. */
@Composable
internal fun ConsoleShelf(games: List<GameRow>, onPlay: (GameRow) -> Unit, onDetails: (GameRow) -> Unit, onMenu: () -> Unit, onSettings: () -> Unit) {
    val ctx = LocalContext.current; val tone = remember { TONES.getValue(consoleTone(ctx)) }
    androidx.compose.runtime.CompositionLocalProvider(LocalTone provides tone) { Page(games, onPlay, onDetails, onMenu, onSettings) }
}

@Composable
private fun Page(games: List<GameRow>, onPlay: (GameRow) -> Unit, onDetails: (GameRow) -> Unit, onMenu: () -> Unit, onSettings: () -> Unit) {
    val ctx = LocalContext.current
    LaunchedEffect(PackAssets.came.intValue) { withContext(Dispatchers.IO) { ConsoleData.look(ctx) } }
    val ready by produceState(false) { withContext(Dispatchers.IO) { ConsoleData.load(ctx) }; value = true }
    if (!ready || games.isEmpty()) { Box(Modifier.fillMaxSize().background(T.bg)); return }
    val racks = remember(games) { val by = games.associateBy { it.pkg }; val late = recentGames(ctx).mapNotNull { by[it] }
        (if (late.isEmpty()) emptyList() else listOf(RECENT to late)) + games.groupBy { ConsoleData.rack(it.pkg) }.let { m -> RACKS.mapNotNull { r -> m[r]?.let { l -> r to if (r == PHONE || r == MINI) l else l.sortedBy { g -> ConsoleData.place(g.pkg) } } } } }
    // the game played last, else the first of the big ones
    var pkg by rememberSaveable { mutableStateOf(prefs(ctx).getString("consoleGame", null) ?: prefs(ctx).getString("lastGame", null) ?: "") }
    val cur = games.firstOrNull { it.pkg == pkg } ?: (racks.firstOrNull { it.first == "big" } ?: racks.first()).second.first()
    // the rack it was chosen on (a game can stand on two)
    var from by rememberSaveable { mutableStateOf("") }
    val rack = if (racks.any { it.first == from && cur in it.second }) from else ConsoleData.rack(cur.pkg)
    var search by rememberSaveable { mutableStateOf(false) }
    // chosen with keys or a gamepad: the list goes to its rack
    var walked by remember { mutableStateOf(0) }
    fun pick(g: GameRow, r: String = "") { pkg = g.pkg; from = r; prefs(ctx).edit().putString("consoleGame", g.pkg).apply() }
    BackHandler(search) { search = false }
    val focus = remember { FocusRequester() }
    LaunchedEffect(search) { if (!search) runCatching { focus.requestFocus() } }
    BoxWithConstraints(Modifier.fillMaxSize().background(T.bg).focusRequester(focus).focusable().onKeyEvent { e ->
        if (e.type != KeyEventType.KeyDown || search) return@onKeyEvent false
        val row = racks.first { it.first == rack }.second; val i = row.indexOf(cur); val r = racks.indexOfFirst { it.first == rack }
        fun rackTo(n: Int) { racks.getOrNull(n)?.let { pick(it.second.first(), it.first); walked++ } }
        when (e.nativeKeyEvent.keyCode) {
            android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> { row.getOrNull(i + 1)?.let { pick(it, rack); walked++ }; true }
            android.view.KeyEvent.KEYCODE_DPAD_LEFT -> { row.getOrNull(i - 1)?.let { pick(it, rack); walked++ }; true }
            android.view.KeyEvent.KEYCODE_DPAD_DOWN, android.view.KeyEvent.KEYCODE_BUTTON_R1 -> { rackTo(r + 1); true }
            android.view.KeyEvent.KEYCODE_DPAD_UP, android.view.KeyEvent.KEYCODE_BUTTON_L1 -> { rackTo(r - 1); true }
            android.view.KeyEvent.KEYCODE_BUTTON_A, android.view.KeyEvent.KEYCODE_ENTER, android.view.KeyEvent.KEYCODE_DPAD_CENTER -> { if (e.nativeKeyEvent.repeatCount == 0) onPlay(cur); true }
            android.view.KeyEvent.KEYCODE_BUTTON_Y -> { onDetails(cur); true }
            android.view.KeyEvent.KEYCODE_BUTTON_X -> { search = true; true }
            else -> false
        }
    }) {
        val w = maxWidth; val h = maxHeight
        if (search) SearchPage(games, w, onPlay = { pick(it); onPlay(it) }, onDetails = onDetails) { search = false }
        else Racks(racks, rack, cur, walked, w, h, { g, r -> pick(g, r) }, onPlay, onDetails, onMenu, onSettings) { search = true }
        GameUpdates.Pill(Modifier.align(Alignment.BottomEnd).padding(18.dp))
    }
}

/** The scene of the chosen game, its film over it after a moment, and the shades that keep the words readable. */
@Composable
private fun Scene(g: GameRow, wide: Boolean, modifier: Modifier) {
    val ctx = LocalContext.current; val a = ConsoleData.of(g.pkg); val deep by animateColorAsState(a?.deep ?: T.plate, tween(500), label = "deep")
    Box(modifier.background(deep)) {
        Crossfade(g.pkg, animationSpec = tween(500), label = "scene") { p ->
            val scene by produceState<ImageBitmap?>(null, p, PackAssets.came.intValue) { value = withContext(Dispatchers.IO) { ConsoleData.scene(ctx, p) } }
            val box by produceState<ImageBitmap?>(null, p, PackAssets.came.intValue) { value = withContext(Dispatchers.IO) { if (ConsoleData.hasScene(p)) null else ConsoleData.cover(ctx, p) ?: if (isWebGame(p)) null else GameArt.icon(ctx, p, 256) } }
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
        val bg = T.bg; val ink = lerp(deep, bg, .72f)
        if (wide) Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to ink.copy(alpha = .92f), .3f to ink.copy(alpha = .6f), .62f to Color.Transparent)))
        // the picture melts into the page: many small steps, so no edge is seen
        val dim = bg.copy(alpha = .6f); val steps = remember(bg, wide) { val a0 = if (wide) .42f else .34f; Array(13) { i -> val k = i / 12f; (a0 + (1f - a0) * k) to bg.copy(alpha = k * k * (3 - 2 * k)) } }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to dim, .2f to Color.Transparent)))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(*steps)))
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
                        java.io.FileInputStream(PackAssets.file(c, PackAssets.CONSOLE, "$id.mp4")!!).use { f -> p.setDataSource(f.fd) }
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
    val art by produceState<ImageBitmap?>(null, g.pkg, ver, PackAssets.came.intValue) { value = withContext(Dispatchers.IO) { if (own) ConsoleData.scene(ctx, g.pkg) else ConsoleData.cover(ctx, g.pkg) ?: if (isWebGame(g.pkg)) null else GameArt.icon(ctx, g.pkg, 192) } }
    Box(modifier.aspectRatio(10f / 7f).clip(RoundedCornerShape(corner)).background(ConsoleData.of(g.pkg)?.hue ?: T.plate)) {
        val a = art
        if (a != null) {
            if (a.width >= a.height * 1.15f) Image(a, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else { com.umutk.pulse.features.SoftArt(a, 24.dp, Modifier.fillMaxSize(), .7f); Image(a, null, Modifier.fillMaxSize().padding(vertical = if (a.width == a.height) 14.dp else 0.dp), contentScale = ContentScale.Fit) }
        }
        if (own || a == null) Box(Modifier.fillMaxSize().background(Brush.verticalGradient(.28f to Color.Transparent, 1f to Color(0xDB000000))).padding(horizontal = 10.dp, vertical = 9.dp), contentAlignment = Alignment.BottomStart) { Say(ConsoleData.name(g), name, bold = true, lines = 3, tight = true, tall = 1f) }
        if (ConsoleData.wip(g.pkg)) WipMark(10.sp, Modifier.align(Alignment.TopStart).padding(6.dp))
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun RoundButton(icon: String, size: Dp = 44.dp, onHold: (() -> Unit)? = null, onClick: () -> Unit) = Box(Modifier.size(size).clip(CircleShape).background(T.round).then(if (onHold == null) Modifier.clickable(onClick = onClick) else Modifier.combinedClickable(onLongClick = onHold, onClick = onClick)), contentAlignment = Alignment.Center) { FluentIcon(icon, Color.White, size * .46f) }

@Composable
private fun Head(onMenu: () -> Unit, onSettings: () -> Unit, onSearch: () -> Unit, modifier: Modifier = Modifier, name: Boolean = true, middle: @Composable () -> Unit = {}) = Row(modifier, verticalAlignment = Alignment.CenterVertically) {
    RoundButton("menu", onClick = onMenu); if (name) Say("Pulse", 22.sp, bold = true, tight = true, modifier = Modifier.padding(start = 12.dp))
    Box(Modifier.weight(1f)) { middle() }
    var held by remember { mutableStateOf(false) }; Box { RoundButton("search", onHold = { held = true }, onClick = onSearch); HubShortcuts(held, below = true) { held = false } }; Spacer(Modifier.width(8.dp)); RoundButton("settings", onClick = onSettings)
}

/** Fluent's filled Play. */
@Composable
private fun PlayMark(size: Dp, ink: Color) { val p = remember { com.umutk.pulse.FluentColor.map.getValue("play").map { androidx.compose.ui.graphics.vector.PathParser().parsePathString(it).toPath() } }
    androidx.compose.foundation.Canvas(Modifier.size(size)) { scale(this.size.width / 24f, androidx.compose.ui.geometry.Offset.Zero) { p.forEach { drawPath(it, ink) } } } }

/** The big button and the one beside it that opens the game's page. */
@Composable
private fun Go(g: GameRow, high: Dp, grow: Boolean, onPlay: (GameRow) -> Unit, onDetails: (GameRow) -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
    Row((if (grow) Modifier.weight(1f) else Modifier).height(high).clip(RoundedCornerShape(if (T.on == BLUE) 99.dp else 10.dp)).background(T.on).clickable { onPlay(g) }.padding(horizontal = high * .5f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        PlayMark(high * .4f, T.onInk); Say(tr("Play", "Oyna"), (high.value * .37f).sp, T.onInk, true, modifier = Modifier.padding(start = 12.dp))
    }
    RoundButton("info", high) { onDetails(g) }
}

@Composable
private fun Tabs(racks: List<Pair<String, List<GameRow>>>, on: String, plate: Boolean, modifier: Modifier = Modifier, side: Dp = 0.dp, pick: (String) -> Unit) = Row(modifier.horizontalScroll(rememberScrollState()).padding(horizontal = side), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    for ((r, _) in racks) { val o = r == on; Box(Modifier.clip(CircleShape).background(if (o) T.on else if (plate) T.plate else Color.Transparent).clickable { pick(r) }.padding(horizontal = 15.dp, vertical = 9.dp)) { Say(rackName(r), 15.sp, if (o) T.onInk else Color.White.copy(alpha = if (plate) 1f else .85f)) } }
}

@Composable
private fun Tag(g: GameRow) = Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { KindTag(g); if (ConsoleData.wip(g.pkg)) WipMark(14.sp) }
@Composable
private fun KindTag(g: GameRow) = Box(Modifier.clip(RoundedCornerShape(7.dp)).background(ConsoleData.of(g.pkg)?.hue ?: BLUE).padding(horizontal = 10.dp, vertical = 4.dp)) { Say(ConsoleData.kind(g.pkg), 14.sp, bold = true) }

/** The chosen game on top, its picture fading into the page, and under it every rack as a row of its own. Upright the top is swiped from game to game and moves on by itself until it is touched. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Racks(racks: List<Pair<String, List<GameRow>>>, rack: String, cur: GameRow, walked: Int, w: Dp, h: Dp, onPick: (GameRow, String) -> Unit, onPlay: (GameRow) -> Unit, onDetails: (GameRow) -> Unit, onMenu: () -> Unit, onSettings: () -> Unit, onSearch: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); val list = rememberLazyListState(); val owner = LocalLifecycleOwner.current; val px = ctx.resources.displayMetrics.density
    val tall = w < 600.dp && h > w; val low = !tall && h < 500.dp; val x = if (tall || low || w < 840.dp) 18.dp else 48.dp
    val front = remember(racks, PackAssets.came.intValue) { racks.flatMap { it.second }.distinct().filter { ConsoleData.hasScene(it.pkg) && ConsoleData.rack(it.pkg) == "big" }.sortedBy { ConsoleData.place(it.pkg) }.take(10).ifEmpty { racks.first().second.take(10) } }
    val now by rememberUpdatedState(cur); val choose by rememberUpdatedState(onPick)
    var auto by rememberSaveable { mutableStateOf(true) }
    fun turn(n: Int) { val i = front.indexOfFirst { it.pkg == now.pkg }; choose(front[((if (i < 0) (if (n > 0) -1 else 0) else i) + n + front.size) % front.size], "") }
    LaunchedEffect(auto, front, tall) { while (auto && tall) { delay(8000); if (auto && owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && list.firstVisibleItemIndex == 0 && !list.isScrollInProgress && front.size > 1) turn(1) } }
    val bar = 58.dp
    // the top, then one item for each rack
    fun go(r: String) { auto = false; scope.launch { list.animateScrollToItem(1 + racks.indexOfFirst { it.first == r }, -(bar.value * px).toInt()) } }
    LaunchedEffect(walked) { if (walked > 0) { auto = false; val n = racks.indexOfFirst { it.first == rack }; if (n <= 0) list.animateScrollToItem(0) else list.animateScrollToItem(1 + n, -(h.value * .3f * px).toInt()) } }
    val seen by remember(racks) { androidx.compose.runtime.derivedStateOf { val y = bar.value * px + 8; val v = list.layoutInfo.visibleItemsInfo.lastOrNull { it.index > 0 && it.offset <= y }; racks.getOrNull((v?.index ?: 1) - 1)?.first ?: racks.first().first } }
    val away by remember { androidx.compose.runtime.derivedStateOf { list.firstVisibleItemIndex > 0 } }
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val top = if (tall) (h * .62f).coerceIn(380.dp, 640.dp) else if (low) h * .8f else h * .74f
    val line by produceState("", cur.pkg) { value = withContext(Dispatchers.IO) { ConsoleData.line(ctx, cur.pkg) } }
    Box(Modifier.fillMaxSize()) {
        androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = nav + 28.dp)) {
            item(key = "top") {
                Box(Modifier.fillMaxWidth().height(top).pointerInput(front) { var d = 0f; detectHorizontalDragGestures(onDragStart = { d = 0f; auto = false }, onDragEnd = { if (d > 40.dp.toPx()) turn(-1) else if (d < -40.dp.toPx()) turn(1) }) { ch, by -> ch.consume(); d += by } }) {
                    // it stays behind a little and goes dark as the racks come up
                    Scene(cur, !tall, Modifier.fillMaxSize().graphicsLayer { if (list.firstVisibleItemIndex == 0) { val y = list.firstVisibleItemScrollOffset.toFloat(); translationY = y * .35f; alpha = (1f - y / size.height * 1.1f).coerceIn(0f, 1f) } })
                    if (tall) Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = x), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(ConsoleData.name(cur), maxLines = 2, overflow = TextOverflow.Ellipsis, color = Color.White, style = TextStyle(fontFamily = OUTFIT, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 43.sp, letterSpacing = (-.035).em, textAlign = androidx.compose.ui.text.style.TextAlign.Center))
                        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) { Tag(cur) }
                        if (line.isNotEmpty()) Text(line, Modifier.padding(top = 10.dp), color = Color.White.copy(alpha = .86f), maxLines = 2, overflow = TextOverflow.Ellipsis, style = TextStyle(fontFamily = OUTFIT, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center))
                        Spacer(Modifier.height(14.dp)); Go(cur, 52.dp, true, { auto = false; onPlay(it) }, onDetails)
                        Row(Modifier.padding(top = 14.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { for (g in front) { val on = g.pkg == cur.pkg; val wide by animateDpAsState(if (on) 20.dp else 6.dp, label = "dot"); Box(Modifier.size(wide, 6.dp).clip(CircleShape).background(if (on) T.ring else T.dot)) } }
                    } else Column(Modifier.align(Alignment.BottomStart).padding(start = x, end = x, bottom = if (low) 14.dp else 34.dp).widthIn(max = if (low) 460.dp else 640.dp)) {
                        if (!low) { Tag(cur); Spacer(Modifier.height(14.dp)) }
                        Say(ConsoleData.name(cur), if (low) 34.sp else if (w < 1000.dp) 56.sp else 76.sp, bold = true, lines = 2, tight = true, tall = .96f)
                        if (line.isNotEmpty()) Say(line, if (low) 14.sp else 20.sp, Color.White.copy(alpha = .9f), lines = if (low) 2 else 3, tall = 1.35f, modifier = Modifier.padding(top = if (low) 6.dp else 14.dp))
                        Spacer(Modifier.height(if (low) 12.dp else 22.dp)); Go(cur, if (low) 44.dp else 58.dp, false, onPlay, onDetails)
                    }
                }
            }
            for ((r, l) in racks) item(key = r, contentType = "rack") { Column {
                val row = rememberLazyListState(); val here = r == rack && !tall
                LaunchedEffect(walked) { if (walked > 0 && r == rack) row.animateScrollToItem(maxOf(0, l.indexOf(cur) - 1)) }
                Say(rackName(r), if (tall || low) 18.sp else 23.sp, bold = true, tight = true, modifier = Modifier.padding(start = x, top = if (low) 10.dp else 16.dp, bottom = 9.dp))
                val wide = if (tall) 146.dp else if (low) 138.dp else 206.dp
                LazyRow(state = row, horizontalArrangement = Arrangement.spacedBy(if (tall || low) 9.dp else 14.dp), contentPadding = PaddingValues(horizontal = x)) {
                    itemsIndexed(l, key = { _, g -> g.pkg }) { _, g -> val on = here && g.pkg == cur.pkg; val grow by animateFloatAsState(if (on) 1f else .94f, tween(220), label = "grow")
                        Column(Modifier.width(wide).graphicsLayer { if (!tall) { scaleX = grow; scaleY = grow } }.combinedClickable(onLongClick = { onDetails(g) }) { auto = false; if (tall || on) onPlay(g) else { onPick(g, r); scope.launch { list.animateScrollToItem(0) } } }) {
                            Box(if (on) Modifier.border(3.dp, T.ring, RoundedCornerShape(12.dp)) else Modifier) { Cover(g, Modifier.fillMaxWidth(), if (tall || low) 15.sp else 20.sp, 10.dp) }
                            Say(ConsoleData.name(g), 13.sp, Color.White.copy(alpha = if (on) 1f else .75f), modifier = Modifier.padding(top = 6.dp, start = 2.dp))
                        }
                    }
                }
            } }
        }
        // the buttons, and the tabs in place of the name when the racks have moved up
        val high = top.value * px; val black by remember(high) { androidx.compose.runtime.derivedStateOf { if (list.firstVisibleItemIndex > 0) 1f else ((list.firstVisibleItemScrollOffset / high - .22f) / .2f).coerceIn(0f, 1f) } }; val bg = T.bg
        Head(onMenu, onSettings, onSearch, Modifier.fillMaxWidth().drawBehind { drawRect(bg, alpha = black) }.padding(horizontal = x, vertical = if (low) 7.dp else if (tall || away) 8.dp else 18.dp), !tall || !away) {
            if (!tall || away) Tabs(racks, if (away) seen else rack, false, Modifier.padding(horizontal = 10.dp)) { r -> go(r) }
        }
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
    Column(Modifier.fillMaxSize().background(T.bg)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundButton("back", onClick = onClose); Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(16.dp)).background(T.plate).padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
                if (q.isEmpty()) Say(tr("Search ${games.size} games", "${games.size} oyunda ara"), 17.sp, T.soft)
                androidx.compose.foundation.text.BasicTextField(q, { q = it }, Modifier.fillMaxWidth().focusRequester(focus), singleLine = true, cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White), textStyle = TextStyle(color = Color.White, fontFamily = OUTFIT, fontWeight = FontWeight.Medium, fontSize = 17.sp))
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            for (k in listOf("") + kinds) Box(Modifier.clip(CircleShape).background(if (k == kind) T.on else T.plate).clickable { kind = k }.padding(horizontal = 15.dp, vertical = 9.dp)) { Say(k.ifEmpty { tr("All", "Hepsi") }, 15.sp, if (k == kind) T.onInk else Color.White) }
        }
        if (shown.isEmpty()) Say(tr("No game by that name.", "Bu adda bir oyun yok."), 18.sp, T.soft, modifier = Modifier.padding(22.dp))
        LazyVerticalGrid(GridCells.Fixed(n), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = nav + 28.dp)) {
            items(shown, key = { it.pkg }) { g -> Column(Modifier.combinedClickable(onLongClick = { onDetails(g) }) { onPlay(g) }) { Cover(g, Modifier.fillMaxWidth(), 14.sp, 12.dp); Say(ConsoleData.name(g), 13.sp, lines = 2, tall = 1.15f, modifier = Modifier.padding(top = 6.dp)) } }
        }
    }
}
