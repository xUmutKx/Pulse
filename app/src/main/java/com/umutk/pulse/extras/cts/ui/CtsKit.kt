package com.umutk.pulse.extras.cts.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowUp
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowDown
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.automirrored.outlined.TextSnippet
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Circle to Search draws Material icons in every look (the user asked for no Fluent icons here). */
internal fun ctsIconVector(k: String): ImageVector = when (k) {
    "next" -> Icons.AutoMirrored.Outlined.ArrowForward
    "apps" -> Icons.Outlined.Apps; "back" -> Icons.AutoMirrored.Outlined.ArrowBack; "chat" -> Icons.AutoMirrored.Outlined.Chat
    "check" -> Icons.Outlined.Check; "chevron", "down" -> Icons.Outlined.ExpandMore; "up" -> Icons.Outlined.ExpandLess
    "close" -> Icons.Outlined.Close; "copy" -> Icons.Outlined.ContentCopy; "delete" -> Icons.Outlined.Delete
    "eyeOff" -> Icons.Outlined.VisibilityOff; "eyeOn" -> Icons.Outlined.Visibility; "globe" -> Icons.Outlined.Public
    "history" -> Icons.Outlined.History; "image" -> Icons.Outlined.Image; "qr" -> Icons.Outlined.QrCode2
    "redo" -> Icons.Outlined.Refresh; "search" -> Icons.Outlined.Search; "send" -> Icons.AutoMirrored.Outlined.Send
    "settings" -> Icons.Outlined.Settings; "warning" -> Icons.Outlined.WarningAmber; "stop" -> Icons.Outlined.Stop
    "fullscreen" -> Icons.Outlined.Fullscreen; "fullscreenExit" -> Icons.Outlined.FullscreenExit
    "volume" -> Icons.AutoMirrored.Outlined.VolumeUp; "lock" -> Icons.Outlined.Lock; "palette" -> Icons.Outlined.Palette
    "restore" -> Icons.Outlined.Restore; "touch" -> Icons.Outlined.TouchApp; "light" -> Icons.Outlined.LightMode
    "save" -> Icons.Outlined.BookmarkBorder; "offline" -> Icons.Outlined.WifiOff; "rotate" -> Icons.Outlined.ScreenRotation
    "share" -> Icons.Outlined.Share; "keyboard" -> Icons.Outlined.Keyboard; "phone" -> Icons.Outlined.PhoneAndroid; "translate" -> Icons.Outlined.Translate
    "grid" -> Icons.Outlined.GridView; "single" -> Icons.Outlined.ViewAgenda
    "account" -> Icons.Outlined.AccountCircle; "sparkle" -> Icons.Outlined.AutoAwesome
    "rect" -> Icons.Outlined.CropSquare; "scrollUp" -> Icons.Outlined.KeyboardDoubleArrowUp; "scrollDown" -> Icons.Outlined.KeyboardDoubleArrowDown
    "copyAll" -> Icons.AutoMirrored.Outlined.TextSnippet; "upload" -> Icons.Outlined.CloudUpload
    else -> Icons.Outlined.Info
}

/** A Material icon of Circle to Search (same keys as PIcon). */
@Composable
internal fun CIc(k: String, tint: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Icon(ctsIconVector(k), null, modifier.size(size), tint)
}

/** Circle to Search's own choices (none of them is Pulse's Cfg / Opt). */
internal object CtsOpt {
    private fun p(c: Context) = c.getSharedPreferences("cts_opt", Context.MODE_PRIVATE)
    /** Landscape: dim the game behind the search (off: the game stays as it is). */
    var landDim by mutableStateOf(false)
    /** Landscape: typing uses the floating keyboard. */
    var landFloatKb by mutableStateOf(false)
    /** The AI box is told the phone model and the app the search was opened from. */
    var aiDeviceInfo by mutableStateOf(false)
    /** The sources' colour logos (off: monochrome line icons). */
    var colourLogos by mutableStateOf(false)
    /** Translate: every language on the screen at once (each block from its own language). */
    var translateAll by mutableStateOf(true)
    /** The "Search with" row of places (Google, Images, YouTube, Maps, Play, Wikipedia…) under the search line; off by default. */
    var searchWith by mutableStateOf(false)
    /** A result opens inside the search sheet (off: in the browser, the default). */
    var openInSheet by mutableStateOf(false)
    /** Who answers in the AI box: "google" (Google's AI Mode, the default), "pulse" (Pulse AI on this phone) or ChatGPT / DeepSeek. Picked in the settings. */
    var aiSource by mutableStateOf("google")
    /** The instruction the picture's question starts with; empty: the built-in English one. */
    var aiPrompt by mutableStateOf("")
    /** The sources that can be picked: Google, Pulse AI, and the other AIs switched on. */
    fun srcOk(id: String) = id == "google" || id == "pulse" || aiOn(id)
    fun pulseAi() = aiSource == "pulse"
    /** Every source with its name, in the order of the menus. */
    fun sources(): List<Pair<String, String>> = listOf("google" to CtsWebAi.title("google"), "pulse" to CtsWebAi.title("pulse")) + extraAis().map { it.id to it.name }
    /** ChatGPT and DeepSeek as answer sources: off until switched on in the settings. */
    var chatgptOn by mutableStateOf(false)
    var deepseekOn by mutableStateOf(false)
    fun aiOn(id: String) = when (id) { "chatgpt" -> chatgptOn; "deepseek" -> deepseekOn; else -> false }
    /** The other AIs that can answer, in the order of the menu (only those switched on). */
    fun extraAis() = CtsAiExport.targets.filter { aiOn(it.id) }
    /** Phone numbers on the screen get their own call chip (off: Call is in the text bar of a picked number). */
    var phoneChips = false
    /** Google asked whether this is a robot ("unusual traffic"): its AI is skipped until then and Pulse's own answers. */
    @Volatile var googleBlockedUntil = 0L
    /** Signed in to Google inside the search pages: its session cookies (SID, HSID, SSID, APISID, SAPISID, __Secure-*PSID*) are kept between searches. */
    @Volatile var googleSignedIn = false
    /** The Google account signed in to YTXTube is used here too (its sign-in cookies, kept on the phone; nothing is sent anywhere else). */
    var ytxLogin by mutableStateOf(false)
    /** Google's AI answers (always asked again; there is no other AI behind it to fall back to). */
    fun googleAi(): Boolean = !srcOk(aiSource) || aiSource == "google"
    private var loaded = false
    fun load(c: Context) {
        if (loaded) return
        val s = p(c)
        landDim = s.getBoolean("land_dim", false); landFloatKb = s.getBoolean("land_float_kb", false)
        aiDeviceInfo = s.getBoolean("ai_device", false); colourLogos = s.getBoolean("colour_logos", false)
        translateAll = s.getBoolean("translate_all", true); searchWith = s.getBoolean("search_with", false); openInSheet = s.getBoolean("open_in_sheet", false)
        chatgptOn = s.getBoolean("ai_chatgpt", false); deepseekOn = s.getBoolean("ai_deepseek", false)
        // an AI that is switched off never answers: it goes back to Google
        aiSource = (s.getString("ai_source", "google") ?: "google").let { if (srcOk(it)) it else "google" }
        aiPrompt = s.getString("ai_prompt", "") ?: ""
        googleSignedIn = s.getBoolean("google_signed_in", false)
        ytxLogin = s.getBoolean("ytx_login2", false)
        loaded = true
    }
    fun save(c: Context) {
        p(c).edit().putBoolean("land_dim", landDim).putBoolean("land_float_kb", landFloatKb).putBoolean("ai_device", aiDeviceInfo)
            .putBoolean("colour_logos", colourLogos).putBoolean("translate_all", translateAll).putBoolean("search_with", searchWith).putBoolean("open_in_sheet", openInSheet).putString("ai_source", if (srcOk(aiSource)) aiSource else "google").putString("ai_prompt", aiPrompt).putBoolean("ai_chatgpt", chatgptOn).putBoolean("ai_deepseek", deepseekOn).putBoolean("google_signed_in", googleSignedIn).putBoolean("ytx_login2", ytxLogin).apply()
    }

    /** Searches made with no connection: kept to run later. */
    fun pending(c: Context): List<String> = (p(c).getString("pending", "") ?: "").split('\n').filter { it.isNotBlank() }
    fun addPending(c: Context, q: String) {
        val t = q.trim().replace('\n', ' '); if (t.isEmpty()) return
        p(c).edit().putString("pending", (listOf(t) + pending(c).filter { it != t }).take(50).joinToString("\n")).apply()
    }
    fun removePending(c: Context, q: String) { p(c).edit().putString("pending", pending(c).filter { it != q }.joinToString("\n")).apply() }

    /** What the AI question gets when [aiDeviceInfo] is on (off by default): the phone and the app the search came from. Empty when off. */
    fun aiNote(c: Context, turkish: Boolean): String {
        load(c)
        // the answer's layout, read back by Pulse's own view: headings, bold key words, short bullets; no guessing at the start or the end
        val style = if (turkish) "\n(Biçim: kısa bir giriş cümlesi, sonra ## başlıklar, önemli terimler **kalın**, maddeler ve numaralı adımlar. Yalnızca doğru bildiğini yaz, emin değilsen söyle; sonda öneri veya tekrar ekleme.)"
            else "\n(Format: one short opening sentence, then ## headings, key terms in **bold**, bullets and numbered steps. Only state what is correct, say so when unsure; no suggestions or recap at the end.)"
        if (!aiDeviceInfo) return style
        val dev = android.os.Build.MANUFACTURER.replaceFirstChar { it.uppercase() } + " " + android.os.Build.MODEL + ", Android " + android.os.Build.VERSION.RELEASE
        val app = fromAppLabel(c)
        return style + (if (turkish) "\n(Cihaz: $dev" + (app?.let { "; açıldığı uygulama: $it" } ?: "") + ")"
        else "\n(Device: $dev" + (app?.let { "; opened from: $it" } ?: "") + ")")
    }

    /** The app in front when the search was opened (its package; the label is looked up). */
    @Volatile var fromPackage: String? = null
    fun fromAppLabel(c: Context): String? = fromPackage?.let { pk ->
        runCatching { c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(pk, 0)).toString() }.getOrDefault(pk)
    }
}

/** The phone has a working connection. */
internal fun ctsOnline(c: Context): Boolean = runCatching {
    val cm = c.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
    val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return@runCatching false
    caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
}.getOrDefault(true)

/** Keeps a text (an answer, a result or picked words) in Pulse's saves. */
internal fun ctsSave(c: Context, text: String, url: String? = null) {
    if (text.isBlank() && url.isNullOrBlank()) return
    runCatching { com.umutk.pulse.extras.notes.PulseSaves.add(c, text.ifBlank { url.orEmpty() }, "cts", url) }
    android.widget.Toast.makeText(c, com.umutk.pulse.tr("Saved", "Kaydedildi"), android.widget.Toast.LENGTH_SHORT).show()
}

/**
 * The "Search with" places, each drawn as a plain line icon (never a letter, never a colour logo).
 * The url is null for a place that opens its own app (Play, Maps).
 */
internal data class CtsPlace(val id: String, val name: String)

internal val CTS_PLACES = listOf(
    CtsPlace("google", "Google"), CtsPlace("images", "Images"), CtsPlace("youtube", "YouTube"), CtsPlace("maps", "Maps"),
    CtsPlace("play", "Play"), CtsPlace("wiki", "Wikipedia"), CtsPlace("news", "News"), CtsPlace("shop", "Shopping"),
)

/** Opens [q] in the place [id]: Play and Maps in their apps when installed, the rest in the results page ([onOpen]). */
internal fun ctsOpenPlace(c: Context, id: String, q: String, onOpen: (String) -> Unit) {
    val e = java.net.URLEncoder.encode(q, "UTF-8")
    fun app(u: String, pkg: String?): Boolean = runCatching {
        val i = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(u)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        if (pkg != null) i.setPackage(pkg)
        c.startActivity(i); true
    }.getOrDefault(false)
    when (id) {
        "play" -> if (!app("market://search?q=$e", "com.android.vending")) onOpen("https://play.google.com/store/search?q=$e")
        "maps" -> if (!app("geo:0,0?q=$e", "com.google.android.apps.maps")) onOpen("https://www.google.com/maps/search/$e")
        "youtube" -> onOpen("https://m.youtube.com/results?search_query=$e")
        "wiki" -> onOpen("https://" + (if (CtsOwnData.isTurkish(q)) "tr" else "en") + ".m.wikipedia.org/w/index.php?search=$e")
        "images" -> onOpen("https://www.google.com/search?udm=2&q=$e")
        "news" -> onOpen("https://www.google.com/search?tbm=nws&q=$e")
        "shop" -> onOpen("https://www.google.com/search?udm=28&q=$e")
        else -> onOpen("https://www.google.com/search?q=$e")
    }
}

/** A plain monochrome line icon of a place or a search source, drawn with vector paths. */
@Composable
internal fun CtsLineIcon(id: String, tint: Color, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { ctsDrawLine(id, tint) }
}

internal fun DrawScope.ctsDrawLine(id: String, c: Color) {
    val s = size.minDimension
    val w = s * 0.085f
    val st = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun p(x: Float, y: Float) = Offset(x * s, y * s)
    fun circle(x: Float, y: Float, r: Float) = drawCircle(c, r * s, p(x, y), style = st)
    fun line(x0: Float, y0: Float, x1: Float, y1: Float) = drawLine(c, p(x0, y0), p(x1, y1), w, StrokeCap.Round)
    fun path(vararg pts: Float, close: Boolean = false) {
        val ph = Path(); ph.moveTo(pts[0] * s, pts[1] * s)
        var i = 2; while (i + 1 < pts.size) { ph.lineTo(pts[i] * s, pts[i + 1] * s); i += 2 }
        if (close) ph.close(); drawPath(ph, c, style = st)
    }
    fun rrect(x: Float, y: Float, rw: Float, rh: Float, r: Float) =
        drawRoundRect(c, p(x, y), Size(rw * s, rh * s), androidx.compose.ui.geometry.CornerRadius(r * s), style = st)
    when (id) {
        // a "G": an open ring with its bar
        "google", "Google" -> {
            drawArc(c, 40f, 280f, false, p(.16f, .16f), Size(.68f * s, .68f * s), style = st)
            line(.5f, .5f, .84f, .5f)
        }
        // a picture: a frame, a sun and a hill
        "images" -> { rrect(.14f, .2f, .72f, .6f, .1f); circle(.36f, .4f, .06f); path(.18f, .74f, .42f, .52f, .58f, .64f, .68f, .56f, .84f, .72f) }
        // a play button in a rounded screen
        "youtube" -> { rrect(.1f, .24f, .8f, .52f, .16f); path(.43f, .38f, .61f, .5f, .43f, .62f, close = true) }
        // a map pin
        "maps" -> {
            val ph = Path()
            ph.moveTo(.5f * s, .88f * s)
            ph.cubicTo(.22f * s, .58f * s, .2f * s, .46f * s, .2f * s, .4f * s)
            ph.cubicTo(.2f * s, .22f * s, .34f * s, .1f * s, .5f * s, .1f * s)
            ph.cubicTo(.66f * s, .1f * s, .8f * s, .22f * s, .8f * s, .4f * s)
            ph.cubicTo(.8f * s, .46f * s, .78f * s, .58f * s, .5f * s, .88f * s)
            ph.close(); drawPath(ph, c, style = st); circle(.5f, .4f, .1f)
        }
        // the Play triangle
        "play" -> path(.24f, .14f, .8f, .5f, .24f, .86f, close = true)
        // an open book
        "wiki" -> { path(.5f, .26f, .3f, .18f, .1f, .22f, .1f, .8f, .3f, .76f, .5f, .84f, .7f, .76f, .9f, .8f, .9f, .22f, .7f, .18f, .5f, .26f); line(.5f, .26f, .5f, .84f) }
        // a folded paper with lines
        "news" -> { rrect(.14f, .18f, .72f, .64f, .08f); line(.26f, .34f, .74f, .34f); line(.26f, .5f, .74f, .5f); line(.26f, .66f, .56f, .66f) }
        // a shopping bag
        "shop" -> { rrect(.18f, .34f, .64f, .52f, .08f); drawArc(c, 180f, 180f, false, p(.34f, .14f), Size(.32f * s, .4f * s), style = st) }
        // a duck's head: a round head and a beak
        "DuckDuckGo", "ddg" -> { circle(.5f, .5f, .36f); circle(.56f, .4f, .05f); path(.3f, .58f, .5f, .66f, .7f, .58f) }
        // a lion's shield
        "Brave", "brave" -> path(.5f, .1f, .82f, .22f, .76f, .62f, .5f, .9f, .24f, .62f, .18f, .22f, close = true)
        // a magnifier
        "Mojeek", "search" -> { circle(.44f, .44f, .26f); line(.63f, .63f, .86f, .86f) }
        // a sparkle (an AI)
        "ai" -> path(.5f, .1f, .58f, .42f, .9f, .5f, .58f, .58f, .5f, .9f, .42f, .58f, .1f, .5f, .42f, .42f, close = true)
        // a lock (Startpage)
        "Startpage" -> { rrect(.2f, .44f, .6f, .44f, .08f); drawArc(c, 180f, 180f, false, p(.32f, .16f), Size(.36f * s, .5f * s), style = st) }
        // a "Y"
        "Yandex" -> { line(.3f, .14f, .5f, .5f); line(.7f, .14f, .5f, .5f); line(.5f, .5f, .5f, .86f) }
        // a chat bubble
        "chat", "Duck.ai", "ChatGPT", "Brave AI", "Brave Leo" -> { rrect(.12f, .16f, .76f, .54f, .16f); path(.32f, .7f, .28f, .88f, .5f, .7f) }
        // a ring (Bing, TinEye and any other)
        else -> { circle(.5f, .5f, .34f); line(.5f, .3f, .5f, .7f) }
    }
}

/** The monochrome line icon for a search engine by its name (the tabs and the source strip). */
internal fun ctsEngineLineId(name: String): String = when (name) {
    "Google" -> "google"; "DuckDuckGo" -> "ddg"; "Brave Search", "Brave" -> "brave"; "Mojeek" -> "search"
    "Duck.ai", "ChatGPT", "Brave AI", "Brave Leo" -> "chat"; else -> name
}
