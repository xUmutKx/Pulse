package com.umutk.pulse.extras.panels

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pulse Panels: an edge panel (the panels that slide in from a handle on the side of the screen), Pulse's own gesture navigation and recent apps,
 * so nothing is lost when Samsung's One UI Home is removed. Everything is kept in one SharedPreferences file ("panels_data"); [PanelsCfg] holds it
 * as Compose state, so the settings page and the overlay service (same process) see every change at once.
 */

/** One thing on a panel. kind: app ("pkg/cls" in [a]), pair (two apps side by side: [a] and [b]), contact ([a] the number, [b] the contact's lookup uri),
 *  action (an action id in [a], see [PanelsActions.ACTIONS]), setting (a settings screen's intent action in [a]), web (a link in [a]), folder ([kids]). */
data class PItem(val kind: String, val a: String = "", val b: String = "", val label: String = "", val kids: List<PItem> = emptyList()) {
    fun json(): JSONObject = JSONObject().put("k", kind).put("a", a).put("b", b).put("l", label).also { o ->
        if (kids.isNotEmpty()) o.put("kids", JSONArray().apply { kids.forEach { put(it.json()) } })
    }
    companion object {
        fun of(o: JSONObject): PItem = PItem(o.optString("k", "app"), o.optString("a"), o.optString("b"), o.optString("l"),
            o.optJSONArray("kids")?.let { a -> (0 until a.length()).mapNotNull { runCatching { of(a.getJSONObject(it)) }.getOrNull() } }.orEmpty())
    }
}

/** One panel. type: items (the person's own icons), apps (every app), contacts (favourite contacts), recents (recent apps), tools (quick switches),
 *  music (what is playing), widgets (home-screen widgets). [rows] / [cols] 0 = the defaults of the look settings.
 *  [style]: how items, tools and contacts are laid out: grid (round icons), cards (an icon and its name on a card) or list (one row each). */
data class Panel(val id: String, val name: String, val type: String, val items: List<PItem> = emptyList(), val widgets: List<Int> = emptyList(),
                 val cols: Int = 0, val on: Boolean = true, val width: Int = 0, val style: String = "grid") {
    fun json(): JSONObject = JSONObject().put("id", id).put("name", name).put("type", type).put("cols", cols).put("on", on).put("width", width).put("style", style)
        .put("items", JSONArray().apply { items.forEach { put(it.json()) } })
        .put("widgets", JSONArray().apply { widgets.forEach { put(it) } })
    companion object {
        fun of(o: JSONObject): Panel = Panel(o.optString("id", System.nanoTime().toString(36)), o.optString("name"), o.optString("type", "items"),
            o.optJSONArray("items")?.let { a -> (0 until a.length()).mapNotNull { runCatching { PItem.of(a.getJSONObject(it)) }.getOrNull() } }.orEmpty(),
            o.optJSONArray("widgets")?.let { a -> (0 until a.length()).map { a.optInt(it) } }.orEmpty(), o.optInt("cols", 0), o.optBoolean("on", true), o.optInt("width", 0),
            o.optString("style", "grid").ifEmpty { "grid" })
    }
}

/**
 * A handle on an edge of the screen. side: left / right / bottom. [pos] the middle of the handle along the edge (0 top or left .. 1 bottom or right),
 * [length] its length in dp, [width] the drawn part in dp, [touch] how wide the touch strip is in dp (it may be wider than what is drawn).
 * The five gestures each run an action ([PanelsActions.ACTIONS]): [inward] a swipe away from the edge, [along1] / [along2] a swipe along it (up / down,
 * or left / right at the bottom), [dbl] a double tap, [hold] touch and hold.
 */
data class Handle(val side: String, val on: Boolean, val pos: Float, val length: Int, val width: Int, val touch: Int, val color: Int, val alpha: Float,
                  val inward: String, val along1: String, val along2: String, val dbl: String, val hold: String) {
    fun json(): JSONObject = JSONObject().put("side", side).put("on", on).put("pos", pos.toDouble()).put("len", length).put("w", width).put("t", touch)
        .put("c", color).put("al", alpha.toDouble()).put("in", inward).put("a1", along1).put("a2", along2).put("dbl", dbl).put("hold", hold)
    companion object {
        fun of(o: JSONObject, d: Handle): Handle = Handle(o.optString("side", d.side), o.optBoolean("on", d.on), o.optDouble("pos", d.pos.toDouble()).toFloat(),
            o.optInt("len", d.length), o.optInt("w", d.width), o.optInt("t", d.touch), o.optInt("c", d.color), o.optDouble("al", d.alpha.toDouble()).toFloat(),
            o.optString("in", d.inward), o.optString("a1", d.along1), o.optString("a2", d.along2), o.optString("dbl", d.dbl), o.optString("hold", d.hold))
        val DEFAULTS = listOf(
            // not drawn (alpha 0) and a thin strip along the edge, long enough to find without looking: it opens only by a swipe, and being thin it takes few taps meant for the app under it
            Handle("right", true, .36f, 190, 4, 12, 0xFFFFFFFF.toInt(), 0f, "panel", "none", "none", "none", "none"),
            Handle("left", false, .36f, 190, 4, 12, 0xFFFFFFFF.toInt(), 0f, "back", "none", "none", "none", "panel"),
            Handle("bottom", false, .5f, 160, 4, 12, 0xFFFFFFFF.toInt(), 0f, "panel", "none", "none", "none", "none"),
        )
    }
}

object PanelsCfg {
    private const val FILE = "panels_data"
    fun prefs(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** Bumped on every change; the service watches it to place its windows again. */
    var rev by mutableIntStateOf(0)
    var loaded = false

    // ---- the whole thing ----
    var enabled by mutableStateOf(true)
    var panels by mutableStateOf<List<Panel>>(emptyList())
    var handles by mutableStateOf(Handle.DEFAULTS)

    // ---- the floating dot: opens the panel at once, beside the handles or in place of them ----
    var dotOn by mutableStateOf(false)
    var dotOnly by mutableStateOf(true)          // the handles rest while the dot is on
    var dotSize by mutableIntStateOf(48)         // dp
    var dotAlpha by mutableFloatStateOf(.75f)
    var dotColor by mutableIntStateOf(0xFFFFFFFF.toInt())
    var dotBack by mutableIntStateOf(0xFF202124.toInt())
    var dotIcon by mutableStateOf("panel")       // a glyph of [PanelGlyphs], "ring" or "none"
    var dotShape by mutableStateOf("circle")     // circle / squircle / square / ring
    var dotSnap by mutableStateOf(true)          // goes to the nearer edge when it is let go
    var dotHide by mutableStateOf(false)         // half of it rests behind the edge
    var dotX by mutableFloatStateOf(1f)
    var dotY by mutableFloatStateOf(.45f)
    var dotTap by mutableStateOf("panel")
    var dotDbl by mutableStateOf("none")
    var dotHold by mutableStateOf("none")

    // ---- behaviour ----
    var hideLandscape by mutableStateOf(false)
    var hideKeyboard by mutableStateOf(false)
    var hideLock by mutableStateOf(true)
    var blacklist by mutableStateOf<Set<String>>(emptySet())
    var haptic by mutableStateOf(true)
    var minSwipe by mutableIntStateOf(14)        // dp
    var holdMs by mutableIntStateOf(450)
    var instantPull by mutableStateOf(true)      // the panel comes with the finger at once, no wait (off: only after the shortest swipe)
    var edgeGuard by mutableStateOf(true)        // the handle's edge is kept from the phone's back gesture
    var holdMove by mutableStateOf(false)        // a resting finger on a shown handle moves it along the edge
    var autoClose by mutableStateOf(true)        // a tap on an item closes the panel
    var rememberLast by mutableStateOf(true)     // opens on the panel that was shown last
    var lastPanel by mutableIntStateOf(0)
    var showName by mutableStateOf(true)
    var showEdit by mutableStateOf(true)         // the gear under the panel opens these settings
    var lockItems by mutableStateOf(false)       // no long-press removal on the panel
    var appSort by mutableStateOf("name")        // name / installed / updated / used
    var hiddenApps by mutableStateOf<Set<String>>(emptySet())
    var quickSearch by mutableStateOf(true)      // a search box on the All apps panel
    var contactTap by mutableStateOf("call")     // call / message / open

    // ---- look of the panel ----
    var theme by mutableStateOf("black")         // black / win11 / material / blur / blurLight / custom
    var bgColor by mutableIntStateOf(0xFF000000.toInt())
    var bgAlpha by mutableFloatStateOf(1f)
    var textColor by mutableIntStateOf(0xFFFFFFFF.toInt())
    var accentColor by mutableIntStateOf(0xFF4CC2FF.toInt())
    var blur by mutableIntStateOf(40)            // px radius of the blur behind (Android 12+)
    var dim by mutableFloatStateOf(0f)         // how dark the screen behind gets
    var corner by mutableIntStateOf(24)          // dp
    var border by mutableStateOf(true)
    var panelY by mutableFloatStateOf(0f)         // where the panel stands, 0 top … 1 bottom (upright)
    var panelYLand by mutableFloatStateOf(0f)     // the same in landscape, set apart
    // ---- lying on its side the panel and its handles have sizes of their own, small by default (a long handle took the taps of games and videos) ----
    var landOwn by mutableStateOf(true)
    var landWidth by mutableIntStateOf(170)       // dp
    var landHeight by mutableFloatStateOf(.75f)   // part of the screen's height
    var landLen by mutableIntStateOf(72)          // the handle, dp
    var landTouch by mutableIntStateOf(10)        // its touch strip, dp
    var landPos by mutableFloatStateOf(.5f)       // its middle, 0 top … 1 bottom
    var landSwipe by mutableIntStateOf(30)        // dp a finger must pull before it opens
    const val MIN_W = 96                         // dp: the old 80 was too narrow to use
    /** The width of one panel: its own, else the default of its kind (widgets 109, clipboard 140), else the shared width. */
    fun widthOf(p: Panel?): Int = when {
        p == null -> panelWidth
        p.width > 0 -> p.width
        p.type == "widgets" -> 109
        p.type == "clipboard" -> 140
        else -> panelWidth
    }
    /** The same lying on its side: the narrow kinds stay as narrow as they are. */
    fun widthOf(p: Panel?, land: Boolean): Int { val w = widthOf(p); return if (!land || !landOwn) w else if (p != null && (p.width > 0 || p.type == "widgets" || p.type == "clipboard")) minOf(w, landWidth) else landWidth }
    /** How a handle is with the phone on its side. */
    fun lying(h: Handle): Handle = if (!landOwn) h else h.copy(length = landLen, touch = landTouch, pos = if (h.side == "bottom") h.pos else landPos)
    var panelWidth by mutableIntStateOf(220)     // dp (narrower by default: the owner found 300 far too wide)
    var panelHeight by mutableFloatStateOf(.9f) // part of the screen's height
    var anim by mutableStateOf("slide")          // slide / fade / scale / rotation / book / none
    var animMs by mutableIntStateOf(260)
    var cols by mutableIntStateOf(5)
    var iconSize by mutableIntStateOf(48)        // dp
    var iconShape by mutableStateOf("squircle")  // original / circle / squircle / rounded / square / teardrop
    var iconPack by mutableStateOf("")           // an installed icon pack's package, "" none
    var customLabels by mutableStateOf<Map<String, String>>(emptyMap())  // an app's own name on the panels (comp or package -> name)
    var iconTick by mutableIntStateOf(0)          // bumped when a custom icon picture changes
    var themedIcons by mutableStateOf(false)     // Android 13 monochrome icons tinted with the accent
    var labels by mutableStateOf(true)
    var labelSize by mutableIntStateOf(12)       // sp
    var labelLines by mutableIntStateOf(1)
    var spacing by mutableIntStateOf(10)         // dp between icons

    // ---- gesture navigation (in place of One UI Home's) ----
    var navOn by mutableStateOf(false)
    var navHeight by mutableIntStateOf(18)       // dp
    var navPill by mutableStateOf(true)
    var navPillColor by mutableIntStateOf(0xFFFFFFFF.toInt())
    var navPillAlpha by mutableFloatStateOf(.6f)
    var navLeft by mutableStateOf("back")
    var navCentre by mutableStateOf("home")
    var navRight by mutableStateOf("recents")
    var navHold by mutableStateOf("recents")    // swipe up and hold (any zone)
    var navSide by mutableStateOf("lastapp")    // a swipe along the bar
    var navLandscape by mutableStateOf(true)    // also in landscape
    var navKeyRecents by mutableStateOf(false)  // the recents button of the 3-button bar opens Pulse's recents

    // ---- recent apps ----
    var recStyle by mutableStateOf("cards")     // cards / grid / list
    var recThumbs by mutableStateOf(true)       // pictures of the apps (taken when each app is in front)
    var recKill by mutableStateOf(true)         // closing an app stops it (root), else only takes it off the list
    var recMax by mutableIntStateOf(20)
    var recSource by mutableStateOf("auto")     // auto (the system's own list with root) / usage
    var recDays by mutableIntStateOf(3)

    // ---- backup ----
    var autoBackup by mutableStateOf(false)

    fun load(c: Context, force: Boolean = false) {
        if (loaded && !force) return
        val p = prefs(c)
        enabled = p.getBoolean("enabled", true)
        panels = runCatching { JSONArray(p.getString("panels", "") ?: "").let { a -> (0 until a.length()).map { Panel.of(a.getJSONObject(it)) } } }.getOrNull()
            ?.takeIf { it.isNotEmpty() } ?: defaultPanels()
        handles = runCatching {
            val a = JSONArray(p.getString("handles", "") ?: "")
            Handle.DEFAULTS.map { d -> (0 until a.length()).map { a.getJSONObject(it) }.firstOrNull { it.optString("side") == d.side }?.let { Handle.of(it, d) } ?: d }
        }.getOrDefault(Handle.DEFAULTS)
        dotOn = p.getBoolean("dotOn", false); dotOnly = p.getBoolean("dotOnly", true); dotSize = p.getInt("dotSize", 48); dotAlpha = p.getFloat("dotAlpha", .75f)
        dotColor = p.getInt("dotColor", 0xFFFFFFFF.toInt()); dotBack = p.getInt("dotBack", 0xFF202124.toInt()); dotIcon = p.getString("dotIcon", "panel") ?: "panel"; dotShape = p.getString("dotShape", "circle") ?: "circle"
        dotSnap = p.getBoolean("dotSnap", true); dotHide = p.getBoolean("dotHide", false); dotX = p.getFloat("dotX", 1f); dotY = p.getFloat("dotY", .45f)
        dotTap = p.getString("dotTap", "panel") ?: "panel"; dotDbl = p.getString("dotDbl", "none") ?: "none"; dotHold = p.getString("dotHold", "none") ?: "none"
        hideLandscape = p.getBoolean("hideLandscape", false); hideKeyboard = p.getBoolean("hideKeyboard", false) && p.getBoolean("hideKbChosen", false); hideLock = p.getBoolean("hideLock", true)
        blacklist = p.getStringSet("blacklist", emptySet()).orEmpty().toSet(); haptic = p.getBoolean("haptic", true)
        minSwipe = p.getInt("minSwipe", 14); holdMs = p.getInt("holdMs", 450); instantPull = p.getBoolean("instantPull", true); edgeGuard = p.getBoolean("edgeGuard", true); holdMove = p.getBoolean("holdMove", false); autoClose = p.getBoolean("autoClose", true)
        rememberLast = p.getBoolean("rememberLast", true); lastPanel = p.getInt("lastPanel", 0); showName = p.getBoolean("showName", true)
        showEdit = p.getBoolean("showEdit", true); lockItems = p.getBoolean("lockItems", false); appSort = p.getString("appSort", "name") ?: "name"
        hiddenApps = p.getStringSet("hiddenApps", emptySet()).orEmpty().toSet(); quickSearch = p.getBoolean("quickSearch", true)
        contactTap = p.getString("contactTap", "call") ?: "call"
        theme = p.getString("theme", "black") ?: "black"; bgColor = p.getInt("bgColor", 0xFF000000.toInt()); bgAlpha = p.getFloat("bgAlpha", 1f)
        textColor = p.getInt("textColor", 0xFFFFFFFF.toInt()); accentColor = p.getInt("accentColor", 0xFF4CC2FF.toInt()); blur = p.getInt("blur", 40)
        dim = p.getFloat("dim2", 0f); corner = p.getInt("corner", 24); border = p.getBoolean("border", true); panelWidth = p.getInt("panelWidth2", 220).coerceAtLeast(MIN_W); panelY = p.getFloat("panelY", 0f); panelYLand = p.getFloat("panelYLand", 0f)
        landOwn = p.getBoolean("landOwn", true); landWidth = p.getInt("landWidth", 170).coerceAtLeast(MIN_W); landHeight = p.getFloat("landHeight", .75f); landLen = p.getInt("landLen", 72); landTouch = p.getInt("landTouch", 10); landPos = p.getFloat("landPos", .5f); landSwipe = p.getInt("landSwipe", 30)
        panelHeight = p.getFloat("panelHeight", .9f); anim = p.getString("anim", "slide") ?: "slide"; animMs = p.getInt("animMs", 260); cols = p.getInt("cols", 5)
        iconSize = p.getInt("iconSize", 48); iconShape = p.getString("iconShape", "squircle") ?: "squircle"; iconPack = p.getString("iconPack", "") ?: ""
        themedIcons = p.getBoolean("themedIcons", false); labels = p.getBoolean("labels", true); labelSize = p.getInt("labelSize", 12)
        labelLines = p.getInt("labelLines", 1); spacing = p.getInt("spacing", 10)
        navOn = p.getBoolean("navOn", false); navHeight = p.getInt("navHeight", 18); navPill = p.getBoolean("navPill", true)
        navPillColor = p.getInt("navPillColor", 0xFFFFFFFF.toInt()); navPillAlpha = p.getFloat("navPillAlpha", .6f)
        navLeft = p.getString("navLeft", "back") ?: "back"; navCentre = p.getString("navCentre", "home") ?: "home"; navRight = p.getString("navRight", "recents") ?: "recents"
        navHold = p.getString("navHold", "recents") ?: "recents"; navSide = p.getString("navSide", "lastapp") ?: "lastapp"
        navLandscape = p.getBoolean("navLandscape", true); navKeyRecents = p.getBoolean("navKeyRecents", false)
        recStyle = p.getString("recStyle", "cards") ?: "cards"; recThumbs = p.getBoolean("recThumbs", true); recKill = p.getBoolean("recKill", true)
        recMax = p.getInt("recMax", 20); recSource = p.getString("recSource", "auto") ?: "auto"; recDays = p.getInt("recDays", 3)
        autoBackup = p.getBoolean("autoBackup", false)
        customLabels = runCatching { JSONObject(p.getString("customLabels", "{}") ?: "{}").let { o -> o.keys().asSequence().associateWith { k -> o.optString(k) } } }.getOrDefault(emptyMap())
        loaded = true
        migrate(c)
    }

    /**
     * Once: what was still left at the old defaults takes the new ones (an unseen, thin handle that opens by a swipe; a taller panel; the clipboard panel).
     * A value the owner had changed stays as it was.
     */
    private fun migrate(c: Context) {
        val p = prefs(c)
        if (p.getInt("migrated", 0) >= 2) return
        if (p.contains("handles")) handles = handles.map { h ->
            var n = h
            if (h.alpha == .55f) n = n.copy(alpha = 0f)
            if (h.touch == 22 || h.touch == 18) n = n.copy(touch = 12)
            if (h.length == 110 || h.length == 120) n = n.copy(length = if (h.side == "bottom") 160 else 190)
            n
        }
        if (p.getInt("minSwipe", 24) == 24) minSwipe = 14
        if (p.getFloat("panelHeight", .62f) == .62f) panelHeight = .9f
        if (panels.none { it.type == "clipboard" }) panels = panels.take(1) + Panel("p_clip", "Clipboard", "clipboard") + panels.drop(1)
        p.edit().putInt("migrated", 2).apply()
        save(c)
    }

    fun save(c: Context) {
        prefs(c).edit().putString("panels", JSONArray().apply { panels.forEach { put(it.json()) } }.toString())
            .putString("handles", JSONArray().apply { handles.forEach { put(it.json()) } }.toString())
            .putBoolean("enabled", enabled)
            .putBoolean("hideLandscape", hideLandscape).putBoolean("hideKeyboard", hideKeyboard).putBoolean("hideKbChosen", true).putBoolean("hideLock", hideLock)
            .putStringSet("blacklist", blacklist).putBoolean("haptic", haptic).putInt("minSwipe", minSwipe).putInt("holdMs", holdMs).putBoolean("instantPull", instantPull).putBoolean("edgeGuard", edgeGuard).putBoolean("holdMove", holdMove).putBoolean("autoClose", autoClose)
            .putBoolean("rememberLast", rememberLast).putInt("lastPanel", lastPanel).putBoolean("showName", showName).putBoolean("showEdit", showEdit)
            .putBoolean("lockItems", lockItems).putString("appSort", appSort).putStringSet("hiddenApps", hiddenApps).putBoolean("quickSearch", quickSearch)
            .putString("contactTap", contactTap)
            .putString("theme", theme).putInt("bgColor", bgColor).putFloat("bgAlpha", bgAlpha).putInt("textColor", textColor).putInt("accentColor", accentColor)
            .putInt("blur", blur).putFloat("dim2", dim).putInt("corner", corner).putBoolean("border", border).putInt("panelWidth2", panelWidth).putFloat("panelY", panelY).putFloat("panelYLand", panelYLand)
            .putBoolean("landOwn", landOwn).putInt("landWidth", landWidth).putFloat("landHeight", landHeight).putInt("landLen", landLen).putInt("landTouch", landTouch).putFloat("landPos", landPos).putInt("landSwipe", landSwipe)
            .putFloat("panelHeight", panelHeight).putString("anim", anim).putInt("animMs", animMs).putInt("cols", cols).putInt("iconSize", iconSize)
            .putString("iconShape", iconShape).putString("iconPack", iconPack).putBoolean("themedIcons", themedIcons).putBoolean("labels", labels)
            .putInt("labelSize", labelSize).putInt("labelLines", labelLines).putInt("spacing", spacing)
            .putBoolean("navOn", navOn).putInt("navHeight", navHeight).putBoolean("navPill", navPill).putInt("navPillColor", navPillColor)
            .putFloat("navPillAlpha", navPillAlpha).putString("navLeft", navLeft).putString("navCentre", navCentre).putString("navRight", navRight)
            .putString("navHold", navHold).putString("navSide", navSide).putBoolean("navLandscape", navLandscape).putBoolean("navKeyRecents", navKeyRecents)
            .putString("recStyle", recStyle).putBoolean("recThumbs", recThumbs).putBoolean("recKill", recKill).putInt("recMax", recMax)
            .putString("recSource", recSource).putInt("recDays", recDays).putBoolean("autoBackup", autoBackup)
            .putBoolean("dotOn", dotOn).putBoolean("dotOnly", dotOnly).putInt("dotSize", dotSize).putFloat("dotAlpha", dotAlpha).putInt("dotColor", dotColor).putInt("dotBack", dotBack)
            .putString("dotIcon", dotIcon).putString("dotShape", dotShape).putBoolean("dotSnap", dotSnap).putBoolean("dotHide", dotHide).putFloat("dotX", dotX).putFloat("dotY", dotY)
            .putString("dotTap", dotTap).putString("dotDbl", dotDbl).putString("dotHold", dotHold)
            .putString("customLabels", JSONObject().apply { customLabels.forEach { (k, v) -> put(k, v) } }.toString())
            .apply()
        rev++
        if (autoBackup) runCatching { PanelsBackup.writeAuto(c) }
    }

    fun saveDot(c: Context) { prefs(c).edit().putFloat("dotX", dotX).putFloat("dotY", dotY).apply() }

    /** Only the panel shown last (no redraw of the handles). */
    fun saveLast(c: Context, i: Int) { lastPanel = i; prefs(c).edit().putInt("lastPanel", i).apply() }

    fun defaultPanels(): List<Panel> = listOf(
        Panel("p_apps", "Apps", "items", listOf(
            PItem("action", "screenshot"), PItem("action", "split"), PItem("action", "notifications"), PItem("action", "quick"),
        )),
        Panel("p_clip", "Clipboard", "clipboard"),
        Panel("p_all", "All apps", "apps"),
        Panel("p_tools", "Tools", "tools", listOf("wifi", "bluetooth", "torch", "rotate", "dnd", "sound", "location", "airplane", "data", "saver", "nfc", "screenshot").map { PItem("action", it) }),
        Panel("p_recent", "Recent", "recents"),
        Panel("p_people", "People", "contacts"),
        Panel("p_music", "Music", "music"),
    )

    /** The settings as one JSON object (backup); each value keeps its type (t: b boolean, i int, l long, f float, s text, set a list of texts). */
    fun export(c: Context): JSONObject {
        val o = JSONObject()
        prefs(c).all.forEach { (k, v) ->
            val e = JSONObject()
            when (v) {
                is Boolean -> e.put("t", "b").put("v", v)
                is Int -> e.put("t", "i").put("v", v)
                is Long -> e.put("t", "l").put("v", v)
                is Float -> e.put("t", "f").put("v", v.toDouble())
                is String -> e.put("t", "s").put("v", v)
                is Set<*> -> e.put("t", "set").put("v", JSONArray(v.map { it.toString() }))
                else -> return@forEach
            }
            o.put(k, e)
        }
        return o.put("_panels_backup", 2)
    }

    /** Puts a backup back; false when the text is not one. */
    fun import(c: Context, o: JSONObject): Boolean {
        if (!o.has("_panels_backup")) return false
        val e = prefs(c).edit().clear()
        o.keys().forEach { k ->
            val x = o.optJSONObject(k) ?: return@forEach
            when (x.optString("t")) {
                "b" -> e.putBoolean(k, x.optBoolean("v"))
                "i" -> e.putInt(k, x.optInt("v"))
                "l" -> e.putLong(k, x.optLong("v"))
                "f" -> e.putFloat(k, x.optDouble("v").toFloat())
                "s" -> e.putString(k, x.optString("v"))
                "set" -> x.optJSONArray("v")?.let { a -> e.putStringSet(k, (0 until a.length()).map { a.optString(it) }.toSet()) }
            }
        }
        e.commit()
        load(c, true); rev++
        return true
    }
}

/** A copy of the settings in the app's own files, written on every change while auto backup is on. */
object PanelsBackup {
    fun file(c: Context) = java.io.File(c.getExternalFilesDir(null) ?: c.filesDir, "panels_backup.json")
    fun writeAuto(c: Context) { Thread { runCatching { file(c).writeText(PanelsCfg.export(c).toString(2)) } }.start() }
    fun readAuto(c: Context): Boolean = runCatching { PanelsCfg.import(c, JSONObject(file(c).readText())) }.getOrDefault(false)
}
