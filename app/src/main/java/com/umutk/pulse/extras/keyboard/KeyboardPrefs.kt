package com.umutk.pulse.extras.keyboard

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Settings of the Pulse keyboard. One process, so the keyboard service and its settings page read the same state. */
object KeyboardPrefs {
    const val FILE = "pulse_keyboard"
    const val ACTION_VIDEO_PLAYBACK_CHANGED = "com.umutk.pulse.keyboard.VIDEO_PLAYBACK_CHANGED"
    internal var loaded = false

    // whether a video plays is told through a small file per player that holds the player's process id, never through the keyboard's own settings file: YTXTube runs in
    // its own process, and at each redraw of its window it wrote the whole settings file (with the copy it had read once, so newer keyboard settings were
    // lost) and sent a broadcast; that was the lag of YTXTube and of the keyboard over it. Now it is written only when it changes.
    private val told = java.util.concurrent.ConcurrentHashMap<String, Boolean>()
    private fun marker(context: Context, source: String) = java.io.File(context.filesDir, "video_playing_$source")

    fun setVideoPlayback(context: Context, source: String, playing: Boolean) {
        if (told.put(source, playing) == playing) return
        val f = marker(context, source)
        val was = f.exists()
        runCatching { if (playing) f.writeText(android.os.Process.myPid().toString()) else f.delete() }
        if (!playing && !was) return
        val active = readVideoPlayback(context)
        videoPlaying = active
        context.sendBroadcast(
            android.content.Intent(ACTION_VIDEO_PLAYBACK_CHANGED)
                .setPackage(context.packageName)
                .putExtra("active", active),
        )
    }

    /** True while a player that is still alive has a video playing (a player that was killed leaves its file behind: its process is looked at). */
    fun readVideoPlayback(context: Context): Boolean = listOf("ytx", "video").any { s ->
        runCatching { marker(context, s).let { f -> f.exists() && java.io.File("/proc/" + f.readText().trim()).exists() } }.getOrDefault(false)
    }

    // look
    var theme by mutableStateOf("gboard")   // first start: the Google Keyboard look in the phone's own (Material You) colours
    /** Google Keyboard: its colour tone (teal, black, smoke, material) and whether the keys have their own background. */
    var gbTone by mutableStateOf("system")
    var gbBorders by mutableStateOf(true)
    /** Google Keyboard look: the keys and the board are see-through, with a pale edge (off by default). */
    var gbGlass by mutableStateOf(false)
    /** The white (light) form of the SwiftKey, Samsung, Google Keyboard and Material looks, whatever the phone's dark mode (off by default). */
    var lightKeys by mutableStateOf(false)
    /** A small grey dot on a typed word that looks like a kept slip (off by default). */
    var slipMark by mutableStateOf(false)
    /** The keyboard's window is marked secure (hidden from screen capture), so Circle to Search cannot read the screen while the keyboard is up. Off by default. */
    var blockCts by mutableStateOf(false)
    /** Assistant launched by a stationary space-bar hold: system Circle to Search, an installed assistant app, or none (the default: a held space bar never opens Circle to Search unless picked here). */
    var spaceAssistant by mutableStateOf("none")
    /** What holding the Win key opens: a [KeyboardAssistant] id ("pulse" by default) or "none". */
    var winAction by mutableStateOf("pulse")
    /** Custom theme colours (ARGB): background, key, key text, special key, accent, toolbar menu. */
    var cBg by mutableStateOf(0xFF000000.toInt())
    var cKey by mutableStateOf(0xFF1F1F1F.toInt())
    var cText by mutableStateOf(0xFFFFFFFF.toInt())
    var cSpecial by mutableStateOf(0xFF151515.toInt())
    var cAccent by mutableStateOf(0xFF4FC3F7.toInt())
    var cMenu by mutableStateOf(0xFF000000.toInt())
    var cRadius by mutableStateOf(10)

    // size
    var heightPct by mutableStateOf(104)
    // turned sideways the keyboard has its own settings: its height, and whether the extra key row and the number row show (both off there until asked for:
    // the screen is low, and every row less makes the keys taller)
    var landHeightPct by mutableStateOf(120)
    var landProRow by mutableStateOf(false)
    /** The Samsung look has its own switch for the extra key row (Esc, Ctrl, arrows): off until it is asked for, as on the real Samsung keyboard. */
    var samProRow by mutableStateOf(false)
    var landNumberRow by mutableStateOf(true)
    fun heightAt(land: Boolean) = if (land) landHeightPct else heightPct
    fun proRowAt(land: Boolean) = if (land) landProRow else proRow
    fun numberRowAt(land: Boolean) = if (land) landNumberRow else numberRow
    /** A typed word this much like a known word (percent, letters that match) is corrected on its own. */
    var autoRatio by mutableStateOf(78)
    /** A typed word at least this much like a word of the dictionary (percent) is taken as a form of that word (a known word) when it is learned; below it, a near miss is a slip. */
    var dictMatch by mutableStateOf(85)
    /** How far an automatic correction may reach: 0 modest, 1 normal, 2 aggressive, 3 very aggressive. */
    var autoLevel by mutableStateOf(1)
    var sidePad by mutableStateOf(0)
    /** The room at each side when the phone is sideways (dp), apart from the portrait one: a turn never shows the other one for a moment. */
    var landSidePad by mutableStateOf(36)
    /** How much of the camera cut-out's room is kept at both sides sideways (percent: lower is narrower). */
    var landCutPct by mutableStateOf(100)
    /** The colour of the switches in the keyboard's settings (Material and AMOLED looks): white by default, 0 follows the look's accent. */
    var switchAccent by mutableStateOf(0xFFFFFFFF.toInt())
    fun sideAt(land: Boolean) = if (land) landSidePad else sidePad
    var bottomPad by mutableStateOf(0)
    /** The suggestion bar's height, upright and turned sideways (percent of its own size). */
    var barPct by mutableStateOf(100)
    var landBarPct by mutableStateOf(100)
    /** The space under the keys when the phone is turned sideways (its own, the upright one is [bottomPad]). */
    var landBottomPad by mutableStateOf(0)
    /** Sideways on a phone: Ctrl, Alt and Shift stand in the last letter row (z x c … ç), so Ctrl+A and the others are at hand without the extra row. */
    var landMods by mutableStateOf(true)
    /** A wide (tablet) keyboard's empty sides hold a tool each: "calc" (scientific and graphing calculator), "numpad", or "none". */
    var sideLeft by mutableStateOf("calc")
    var sideRight by mutableStateOf("numpad")
    var sideLeftHidden by mutableStateOf(false)
    var sideRightHidden by mutableStateOf(false)
    var keyGap by mutableStateOf(3)
    /** the compact layout (like a tablet's own keyboard): the keys sit close together and the keyboard takes [compactPct] percent of the width, in the middle */
    var compact by mutableStateOf(false)
    var compactPct by mutableStateOf(66)
    /** the emoji page beside the keys on a wide screen: false emoji left and keys right, true the other way round */
    var emojiRight by mutableStateOf(false)
    /** the emoji page ignores the side space and uses the whole width */
    var emojiFull by mutableStateOf(true)
    val gap: Int get() = if (compact) minOf(keyGap, 1) else keyGap
    /** The ?123 key is this many percent narrower than its normal width; the space bar takes the room. */
    var modeShrink by mutableStateOf(15)
    /** The comma key is this many percent narrower; the space bar takes the room. */
    var commaShrink by mutableStateOf(10)
    /** off, left, right: a narrower keyboard pushed to one side. */
    var oneHand by mutableStateOf("off")

    // layout
    var langs by mutableStateOf("tr,en")
    var numberRow by mutableStateOf(false)
    /** The floating keyboard has its own number row switch: off (the digits come by holding a letter) unless it is turned on here. */
    var floatNumberRow by mutableStateOf(false)
    var arrows by mutableStateOf(false)
    var emojiKey by mutableStateOf(true)
    /** The key beside ?123: "menu" (the three-dot menu), "emoji" or "none". */
    var bottomKey by mutableStateOf("emoji")
    var largeText by mutableStateOf(false)
    /** The bubble over a pressed key (off by default; the long-press characters still open). */
    var keyPopups by mutableStateOf(false)
    var longPressSymbols by mutableStateOf(true)
    var keyFx by mutableStateOf(0)
    var boardFx by mutableStateOf(0)
    var motionFx by mutableStateOf(0)
    /** what a key press draws: 0 nothing, 1-5 around the key, 6-10 across the keyboard, 11-15 the dark styles */
    var pressFx by mutableStateOf(0)
    /** The colour of the key-press effects: 0 the theme's accent, 1-3 neon cyan / pink / green, 4 a rainbow that turns with every press. */
    var fxColor by mutableStateOf(0)
    /** The colour picked freely (red, green, blue sliders) for the effects, as ARGB. */
    var fxCustom by mutableStateOf(0xFF7C4DFF.toInt())
    /** A picture behind the keys (a copy in the app's files; empty = none) and how dark the black layer over it is, in percent. */
    var bgPath by mutableStateOf("")
    var bgDim by mutableStateOf(50)
    /** How long a press effect lasts, in percent of its normal time. */
    var fxSpeed by mutableStateOf(100)
    var soundKind by mutableStateOf(0)
    var spaceLabel by mutableStateOf(true)

    // typing
    var suggestions by mutableStateOf(true)
    /** The tool-bar button at the left of the suggestion bar (it opens the row of tool icons); off hides it and the icons. */
    var barTools by mutableStateOf(true)
    /** Counts changes of the person's own letter layouts, so the keys are drawn again. */
    var layoutRev by mutableStateOf(0)
    /** The look of the emoji board: "same" (the keyboard's own) or the id of one of the keyboard themes. */
    var emojiTheme by mutableStateOf("same")
    var autocorrect by mutableStateOf(true)
    /** A mended word is highlighted (selected) for a moment, then the cursor goes back behind it. */
    var fixFlash by mutableStateOf(true)
    /** A corrected word is also selected for a moment (off: only the phone's own blue highlight of a correction shows). */
    var fixSelect by mutableStateOf(true)
    /** A word that can only be a slip is mended when the typing pauses (no space needed), so the app's own send button sends it corrected. */
    var pauseFix by mutableStateOf(false)
    /** Speech typing with the Whisper model of Pulse AI (on the phone) instead of the phone's recogniser. */
    var voiceWhisper by mutableStateOf(false)
    /** Hybrid correction: WM Keyboard's rules (no acronyms, no codes, held-down letters, a missed space) over Pulse's own correction. Off: as before. */
    var hybridFix by mutableStateOf(true)
    var undoOnBackspace by mutableStateOf(true)
    /** How many times a correction has to be undone before the word is left alone for good (2 at first: one undo is a slip of the thumb; 1: the first undo is enough). */
    var undoToKeep by mutableStateOf(2)
    var quickPrediction by mutableStateOf(false)
    var quickPinBtn by mutableStateOf(true)
    /** The password manager's suggestions (the system's autofill) drawn in the bar; off, they come as the system's own pop-up. */
    var inlineAutofill by mutableStateOf(true)
    /** The neural language model (CharLm) weighs the corrections by the sentence. */
    var neural by mutableStateOf(false)
    var quickPeriod by mutableStateOf(true)
    var autoCap by mutableStateOf(true)
    var autoSpace by mutableStateOf(false)
    var cursorControl by mutableStateOf(true)
    /** How quickly the space key's slide moves the cursor, percent (50 slow .. 200 quick). */
    var cursorSens by mutableStateOf(100)
    /** How far (dp) a finger moves on the space key before it starts moving the cursor (the space bar's dead zone). */
    var spaceDead by mutableStateOf(18)
    /** How far (dp) a finger slides on a letter key before it counts as a swipe (flick up for the second character, the start of gliding a word): the keys' dead zone. */
    var keyDead by mutableStateOf(24)
    /** How long (ms) a key is held before its long press comes; 0: the phone's own time. */
    var holdMs by mutableStateOf(0)
    /** The lowest part of the emoji key (percent of its height) that presses the Ctrl of the row under it: a finger aimed at that row often lands there. 0: off. */
    var emojiCtrl by mutableStateOf(10)
    /** The person has edited the arrow bar's tools (the Samsung look then shows them instead of its four round buttons). */
    var barEdited by mutableStateOf(false)
    /** Two words typed without the space between them are split by the autocorrect (on by default). */
    var splitOn by mutableStateOf(true)
    /** The shortest part a split may leave (letters): 4 by default, so "sıfırlayınca" is never "sıfır layınca". */
    var splitMin by mutableStateOf(4)
    var quickDelete by mutableStateOf(true)
    var emojiPredictions by mutableStateOf(true)
    /** How many emojis the right place of the bar holds together: 3, or 2 (Settings). */
    var emojiSlotCount by mutableStateOf(3)
    var learn by mutableStateOf(true)
    /** the keyboard remembers numbers typed again and again (on the phone only) and offers them from their first digits */
    var rememberNumbers by mutableStateOf(true)
    /** What is learned from typing: 0 nothing, 1 words (vocabulary, names, confirmed corrections), 2 sentences (which word follows which), 3 both. [learn] is on for 1..3. */
    var learnMode by mutableStateOf(3)
    /** The language of a sentence is worked out from its words (on), or every language of the keyboard counts alike (off). The layout itself is chosen by hand either way. */
    var autoLang by mutableStateOf(true)
    /** The domain the e-mail key adds after an "@". */
    var emailDomain by mutableStateOf("gmail.com")
    val learnWords get() = learnMode == 1 || learnMode == 3
    val learnPairs get() = learnMode == 2 || learnMode == 3

    // swipes, extra keys and the toolbar
    var glide by mutableStateOf(true)
    var flick by mutableStateOf(true)
    /** Corner swipes: a letter key swiped toward a corner types the symbol or runs the key written there (turns swipe typing off). */
    var corners by mutableStateOf(false)
    /** The small symbols drawn on the corners of the keys (with corner swipes on). */
    var cornerHints by mutableStateOf(true)
    /** Corner swipes on the number keys (a preset of KeyCorners.NUM_PRESETS; "off" by default). Independent of the letters' corners, so swipe typing stays on. */
    var numCorners by mutableStateOf("off")
    /** User-assigned swipe results, keyed as lowercase key:direction (for example a:ne). */
    var cornerShortcuts by mutableStateOf<Map<String, String>>(emptyMap())
    /** A sum typed in the field is answered when "=" follows it (off by default). */
    var calcEquals by mutableStateOf(false)
    /** One-time codes from new notifications offered in the bar (off by default; needs Pulse's notification access). */
    var otpOn by mutableStateOf(true)
    /** Copied links lose their trackers (utm_…, fbclid …). On by default. */
    var cleanLinks by mutableStateOf(true)
    /** Quick paste offers a new picture or file from any folder, not only the camera, screenshots, Download and Pictures. On by default. */
    var pasteAllFolders by mutableStateOf(true)
    /** With root: new screenshots of Samsung's Secure Folder (another user on the phone) wait in the bar too; only read, nothing on the phone is changed. */
    var secureShots by mutableStateOf(false)
    /** Bumped when the person picks or clears a font, so the keyboard reads it again. */
    var fontRev by mutableStateOf(0)
    fun otpCodes(c: Context): Boolean = c.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("otpCodes", true)
    /** The digit set the digit keys type (latin by default). */
    var numerals by mutableStateOf("latin")
    /** The gap of the split keys, in tenths of a key (20 = two keys, as before). */
    var splitGap by mutableStateOf(20)
    /** Key corners over the theme's (-1 = the theme's own). */
    var keyRadius by mutableStateOf(-1)
    /** Icon family over the theme's: theme, filled, sharp, rounded, outlined. */
    var keyIcons by mutableStateOf("theme")
    /** The user's own Tenor key for GIF search (empty: no GIF search). */
    var gifKey by mutableStateOf("")
    /** Power saving: while the phone's battery saver is on, the keyboard drops its animations and effects (on by default would change it, so off). */
    var powerSave by mutableStateOf(false)
    /** Each app gets back the language last used in it (off by default). */
    var perAppLang by mutableStateOf(false)
    /** A circle drawn on a letter types it in capital; a swipe out and back types its first long-press character. */
    var circleGestures by mutableStateOf(false)
    /** Hold Shift (or Caps) with one finger and tap another key with the other: that key's extra character is typed (/ @ ...). On at first. */
    var holdShiftSymbols by mutableStateOf(true)
    /** The phone keypad: letters by pressing a digit key again and again. */
    var multiTap by mutableStateOf(false)
    /** The ring keypad: nine digit keys with their letters in a circle around each, a swipe towards a letter types it. */
    var ringPad by mutableStateOf(false)
    /** The extra row (Esc, Ctrl, Tab, Alt …) with the ring keypad: off at first. */
    var ringExtra by mutableStateOf(false)
    /** Typing five letters or more of a file's name offers that file at the right of the bar (a tap sends it, in a field that takes files). */
    var fileSuggest by mutableStateOf(false)
    /** A picture behind the space bar (a file in the app's storage), and a small figure (an emoji) walking along it. */
    var spacePic by mutableStateOf("")
    var spaceWalker by mutableStateOf("")
    /** The figure on the space bar can be a picture of the person's own, and it can be turned round when it walks backwards. */
    var spaceWalkerPic by mutableStateOf("")
    var spaceFlip by mutableStateOf(false)
    /** Caps of the person's own: the key (its letter, lower case, or space / enter / shift / delete) -> a colour, and -> a picture file. */
    var capColors by mutableStateOf<Map<String, Int>>(emptyMap())
    /** Keys whose touch area is narrowed: the letter and how much of each side edge (percent) goes to the key beside it. ğ is narrowed by default (it sits between p and ü and is rarely meant). */
    var keyShrink by mutableStateOf<Map<String, Int>>(mapOf("ğ" to 30))
    /** The same for the top and bottom edges: that share of the key's height types the letter above or below it. */
    var keyShrinkV by mutableStateOf<Map<String, Int>>(emptyMap())
    fun shrinkToText(): String = keyShrink.entries.joinToString(";") { "${it.key}=${it.value}" }
    var capPics by mutableStateOf<Map<String, String>>(emptyMap())
    fun capsToText(): String = capColors.entries.joinToString(";") { "${it.key}=${it.value}" }
    fun picsToText(): String = capPics.entries.joinToString(";") { "${it.key}=${it.value}" }
    private fun parseInts(s: String): Map<String, Int> = s.split(';').mapNotNull { e -> e.split('=', limit = 2).takeIf { it.size == 2 && it[0].isNotEmpty() }?.let { v -> v[1].toIntOrNull()?.let { v[0] to it } } }.toMap()
    private fun parseStrs(s: String): Map<String, String> = s.split(';').mapNotNull { e -> e.split('=', limit = 2).takeIf { it.size == 2 && it[0].isNotEmpty() && it[1].isNotEmpty() }?.let { it[0] to it[1] } }.toMap()
    private fun parseCornerShortcuts(s: String): Map<String, String> = s.split('\n').mapNotNull { line ->
        val tab = line.indexOf('\t')
        if (tab <= 0 || tab == line.lastIndex) null else line.substring(0, tab) to line.substring(tab + 1)
    }.toMap()
    var anim by mutableStateOf(true)
    /** Smooth mode: no key animations, press, key or board effects, RGB light or neural weighing, for a phone that lags. The chosen effects stay saved. */
    var smooth by mutableStateOf(false)
    /** Automatically quiet expensive keyboard effects while YTX video playback is active. */
    var autoSmoothVideo by mutableStateOf(true)
    var videoPlaying by mutableStateOf(false)
    /** The phone's battery saver is on (read each time the keyboard opens). */
    var saverOn by mutableStateOf(false)
    /** Smooth mode, or power saving while the battery saver is on (WM Keyboard's power-saving idea). */
    val calm get() = smooth || (powerSave && saverOn) || (autoSmoothVideo && videoPlaying)
    val animOn get() = anim && !calm
    val keyFxNow get() = if (calm) 0 else keyFx
    val boardFxNow get() = if (calm) 0 else boardFx
    val motionFxNow get() = if (calm) 0 else motionFx
    val pressFxNow get() = if (calm) 0 else pressFx
    val rgbNow get() = if (calm) 0 else rgb
    val neuralOn get() = neural && !calm
    var proRow by mutableStateOf(false)   // the Alt / Esc / Ctrl / Tab row: off until it is switched on
    var proKeys by mutableStateOf(ExtraKeys.DEFAULT)
    /** A second extra row under the first: its own keys (Fn, Home, End, Page keys, editing keys by default). */
    var proRow2 by mutableStateOf(false)
    var proKeys2 by mutableStateOf("fn,home,end,pgup,pgdn,del,ins,selectAll,copy,paste")
    /** The extra row sits under the space row instead of above the letters. */
    var proBottom by mutableStateOf(true)
    /** A row of tool keys (select all, copy, undo, redo … or any toolbar tool): off until asked for; [editAt] is "bottom" (under the space row) or "top" (above the keys). */
    var editRow by mutableStateOf(false)
    var editKeys by mutableStateOf("selectAll,copy,paste,undo,redo")
    var editAt by mutableStateOf("bottom")
    var proIcons by mutableStateOf(true)
    /** The bottom right key of the number pad: "enter" (the field's own action) or a character the key types. */
    var numEnter by mutableStateOf("enter")
    /** The number pad's 1, 2 and 3 carry a small clipboard, quick-auth and password icon, and holding them opens those (on by default). */
    var numPadTools by mutableStateOf(true)
    /** A gap in the middle of the letter rows, so each thumb has its half (tablets, landscape). */
    var split by mutableStateOf(false)
    /** Floating: a narrower keyboard (70 percent of the width) that slides sideways by a handle on top; [floatX] is its place, 0 left to 1 right. */
    var floating by mutableStateOf(false)
    /** The floating keyboard of the quick settings tile: only for the time its window is open, and never saved. The normal keyboard stays the normal keyboard. */
    var floatSession by mutableStateOf(false)
    val floatNow: Boolean get() = floating || floatSession
    var floatX by mutableStateOf(.5f)
    /** Floating: the size of the keyboard, 0.55 (small) to 1 (full); the grip at the right end of the handle changes it. */
    var floatScale by mutableStateOf(.88f)
    /** Floating: how far the keyboard is lifted off its place at the bottom, 0 (down) to 1 (up to the middle of the screen). */
    var floatY by mutableStateOf(0f)
    private var appCtx: Context? = null
    fun saveFloat() { appCtx?.let { save(it) } }
    /** The typing practice of the settings is open: nothing is corrected, so the slips stay visible to be learned. */
    @Volatile var practicing = false
    var menuItems by mutableStateOf(ExtraKeys.DEFAULT_MENU)
    var toolbarItems by mutableStateOf(ExtraKeys.DEFAULT_TOOLBAR)
    /** The size of the gamepad panel in percent (60..150): it follows the screen, this scales it. */
    var padScale by mutableStateOf(130)
    // how many icons the bar above the keys has room for (the rest scroll)
    var barSlots by mutableStateOf(7)
    /** The long-press action of the comma, the period and the key beside ?123 (ExtraKeys.hold ids). */
    var commaHold by mutableStateOf("voice")
    /** The gamepad sticks: the dead zone (percent of a stick's reach before it sends a key) and how far up the sticks sit (dp at 1 percent of the panel). */
    var padDead by mutableStateOf(20)
    var padLift by mutableStateOf(14)
    /** Quick auth asks for the fingerprint before it shows the codes (off: it shows them at once). */
    var authLock by mutableStateOf(false)
    var periodHold by mutableStateOf("none")
    var bottomHold by mutableStateOf("none")

    // feel
    var haptic by mutableStateOf(true)
    /** How bright the keyboard is (30..100), and the space row with the extra keys on its own. */
    var bright by mutableStateOf(100)
    var bottomBright by mutableStateOf(100)
    var topBright by mutableStateOf(100)
    /** A black veil over a part of the keyboard, apart from the brightness: 0 off, 1 all of it, 2 top, 3 bottom, 4 left, 5 right; how dark and how much of it, in percent. */
    var shade by mutableStateOf(0)
    var shadeLast = 1
    var shadeDark by mutableStateOf(50)
    var shadeSize by mutableStateOf(50)
    var bottomShift by mutableStateOf(false)
    /** The direction keyboard: nine big keys, a swipe towards a direction types the character shown there. */
    var dirLayout by mutableStateOf(false)
    /** Moving colour light: 0 off, 1 around the keyboard, 2 around every key (a rainbow that runs along the keys), 3 a light that chases round the edge of every key. */
    var rgb by mutableStateOf(0)
    /** How fast the colour light turns, in percent (100 is one turn of the colours in 14 seconds; 25 to 300). */
    var rgbSpeed by mutableStateOf(100)
    /** How long an unpinned clipboard item is kept, in hours (1 to 72). */
    /** How the clipboard shows its items: list / grid (2 columns) / photos (columns sized by the picture). */
    var clipLayout by mutableStateOf("list")
    /** Columns of the clipboard grid and photo layouts: 1 or 2. */
    var clipCols by mutableStateOf(2)
    /** A limit on the number of clipboard items: off by default (no limit); when on, [clipLimit] items (3000 to start with) are kept. */
    var clipLimitOn by mutableStateOf(false)
    var clipLimit by mutableStateOf(3000)
    var clipHours by mutableStateOf(168)  // hours the unpinned items stay (one week by default); 0 = for ever
    /** A comma straight before a letter inside a word is a slip: it is taken out and the word goes on. */
    var commaSlip by mutableStateOf(false)
    /** Extra text offered by a letter key's long-press popup, keyed by its lowercase letter. */
    var keyHoldShortcuts by mutableStateOf<Map<String, String>>(emptyMap())
    /** A copied string that extends an existing clipboard item updates that item instead of adding a near-duplicate. */
    var mergeClipPrefixes by mutableStateOf(true)
    var hapticMs by mutableStateOf(8)   // strength 1..40
    var sound by mutableStateOf(false)

    fun langList(): List<String> = langs.split(',').filter { it in KeyboardLayouts.languages }.ifEmpty { listOf("en") }

    /** The language the keyboard was last typing in (kept by the keyboard), so the previews in the settings show the same one. */
    var lastLang = ""
    fun langNow(): String = lastLang.takeIf { it in langList() } ?: langList().first()
    fun setLastLang(c: Context, l: String) { if (l != lastLang) { lastLang = l; c.getSharedPreferences("pulse_kb_cur", Context.MODE_PRIVATE).edit().putString("lang", l).apply() } }

    fun load(c: Context) {
        lastLang = c.getSharedPreferences("pulse_kb_cur", Context.MODE_PRIVATE).getString("lang", "") ?: ""
        if (loaded) return
        loaded = true
        runCatching { KbCustomLayouts.all(c) }
        val p = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        // once: the extra keys (arrows, Ctrl, ...) sit under the space row from now on
        if (p.getInt("ver", 0) < 2) { val fresh = p.all.isEmpty(); p.edit().apply { if (!fresh) putBoolean("proRow", true).putBoolean("proBottom", true) }.putInt("ver", 2).apply() }
        theme = KeyboardThemes.migrate(p.getString("theme", theme) ?: theme)
        gbTone = p.getString("gbTone", "system") ?: "system"; gbBorders = p.getBoolean("gbBorders", true); gbGlass = p.getBoolean("gbGlass", false); lightKeys = p.getBoolean("lightKeys", false); slipMark = p.getBoolean("slipMark", false); blockCts = p.getBoolean("blockCts", false); spaceAssistant = (p.getString("spaceAssistant", "none") ?: "none").let { v -> if (v == "pulse" && !p.getBoolean("spaceCtsOff", false)) { p.edit().putBoolean("spaceCtsOff", true).putString("spaceAssistant", "none").apply(); "none" } else v }; winAction = p.getString("winAction", "pulse") ?: "pulse"
        cBg = p.getInt("cBg", cBg); cKey = p.getInt("cKey", cKey); cText = p.getInt("cText", cText); cSpecial = p.getInt("cSpecial", cSpecial)
        cAccent = p.getInt("cAccent", cAccent); cMenu = p.getInt("cMenu", cMenu); cRadius = p.getInt("cRadius", cRadius)
        heightPct = p.getInt("heightPct", heightPct); barPct = p.getInt("barPct", 100).coerceIn(60, 160); landBarPct = p.getInt("landBarPct", 100).coerceIn(60, 160); landBottomPad = p.getInt("landBottomPad", 0); landMods = p.getBoolean("landMods", true); sideLeft = p.getString("sideLeft", "notes") ?: "notes"; sideRight = p.getString("sideRight", "numpad") ?: "numpad"; sideLeftHidden = p.getBoolean("sideLeftHidden", false); sideRightHidden = p.getBoolean("sideRightHidden", false); landHeightPct = p.getInt("landHeightPct", landHeightPct); landProRow = p.getBoolean("landProRow", landProRow); samProRow = p.getBoolean("samProRow", samProRow); landNumberRow = p.getBoolean("landNumberRow2", true); autoRatio = p.getInt("autoRatio", autoRatio).coerceIn(50, 100); dictMatch = p.getInt("dictMatch", dictMatch).coerceIn(50, 100); autoLevel = p.getInt("autoLevel", autoLevel); sidePad = p.getInt("sidePad", sidePad); landSidePad = p.getInt("landSidePad", landSidePad).coerceIn(0, 200); landCutPct = p.getInt("landCutPct", landCutPct).coerceIn(0, 100); switchAccent = p.getInt("switchAccent", switchAccent); bottomPad = p.getInt("bottomPad", bottomPad)
        keyGap = p.getInt("keyGap", keyGap); compact = p.getBoolean("compact", compact); compactPct = p.getInt("compactPct", compactPct); emojiRight = p.getBoolean("emojiRight", emojiRight); emojiFull = p.getBoolean("emojiFull", emojiFull); modeShrink = p.getInt("modeShrink", modeShrink); commaShrink = p.getInt("commaShrink", commaShrink); oneHand = p.getString("oneHand", oneHand) ?: oneHand
        langs = p.getString("langs", langs) ?: langs
        numberRow = p.getBoolean("numberRow", numberRow); floatNumberRow = p.getBoolean("floatNumberRow", false); arrows = p.getBoolean("arrows", arrows); emojiKey = p.getBoolean("emojiKey", emojiKey); bottomKey = p.getString("bottomKey2", null) ?: "emoji"
        largeText = p.getBoolean("largeText", largeText); keyPopups = p.getBoolean("keyPopups", keyPopups)
        longPressSymbols = p.getBoolean("longPressSymbols", longPressSymbols); spaceLabel = p.getBoolean("spaceLabel", spaceLabel)
        suggestions = p.getBoolean("suggestions", suggestions); barTools = p.getBoolean("barTools", barTools); emojiTheme = KeyboardThemes.migrate(p.getString("emojiTheme", "same") ?: "same"); floatScale = p.getFloat("floatScale", .76f).coerceIn(.55f, 1f); autocorrect = p.getBoolean("autocorrect", autocorrect); fixFlash = p.getBoolean("fixFlash", fixFlash); fixSelect = p.getBoolean("fixSelect2", true); pauseFix = p.getBoolean("pauseFix", false) && p.getBoolean("pauseOff13", false)
        undoOnBackspace = p.getBoolean("undoOnBackspace", undoOnBackspace); undoToKeep = p.getInt("undoToKeep", 2).coerceIn(1, 2); quickPrediction = p.getBoolean("quickPrediction", quickPrediction); quickPinBtn = p.getBoolean("quickPinBtn", quickPinBtn); inlineAutofill = p.getBoolean("inlineAutofill", inlineAutofill); neural = p.getBoolean("neural", neural); smooth = p.getBoolean("smooth", false); cornerHints = p.getBoolean("cornerHints", true); circleGestures = p.getBoolean("circleGestures", false); holdShiftSymbols = p.getBoolean("holdShiftSymbols", true); multiTap = p.getBoolean("multiTap", false); ringPad = p.getBoolean("ringPad", false); ringExtra = p.getBoolean("ringExtra", false); fileSuggest = p.getBoolean("fileSuggest2", false); spacePic = p.getString("spacePic", "") ?: ""; spaceWalker = p.getString("spaceWalker", "") ?: ""; spaceWalkerPic = p.getString("spaceWalkerPic", "") ?: ""; spaceFlip = p.getBoolean("spaceFlip", false); capColors = parseInts(p.getString("capColors", "") ?: ""); keyShrink = if (p.contains("keyShrink")) parseInts(p.getString("keyShrink", "") ?: "") else mapOf("ğ" to 30); keyShrinkV = parseInts(p.getString("keyShrinkV", "") ?: ""); capPics = parseStrs(p.getString("capPics", "") ?: "")
        quickPeriod = p.getBoolean("quickPeriod", quickPeriod); autoCap = p.getBoolean("autoCap", autoCap); autoSpace = p.getBoolean("autoSpace", autoSpace)
        cursorControl = p.getBoolean("cursorControl", cursorControl); cursorSens = p.getInt("cursorSens", cursorSens).coerceIn(50, 200); spaceDead = p.getInt("spaceDead", 18).coerceIn(4, 60); holdMs = p.getInt("holdMs", 0).coerceIn(0, 900); emojiCtrl = p.getInt("emojiCtrl", 10).coerceIn(0, 50); keyDead = p.getInt("keyDead", 24).coerceIn(8, 60); splitOn = p.getBoolean("splitOn", true); splitMin = p.getInt("splitMin", 4).coerceIn(2, 8); quickDelete = p.getBoolean("quickDelete", quickDelete)
        emojiPredictions = p.getBoolean("emojiPredictions", emojiPredictions); emojiSlotCount = 3; learn = p.getBoolean("learn", learn); rememberNumbers = p.getBoolean("rememberNumbers", rememberNumbers); learnMode = p.getInt("learnMode", if (learn) 3 else 0); autoLang = p.getBoolean("autoLang", true); emailDomain = p.getString("emailDomain", "gmail.com") ?: "gmail.com"; learn = learnMode != 0
        glide = p.getBoolean("glide", glide); flick = p.getBoolean("flick", flick); corners = p.getBoolean("corners", corners); anim = p.getBoolean("anim", anim); proRow = p.getBoolean("proRow", proRow)
        autoSmoothVideo = p.getBoolean("autoSmoothVideo", true)
        numEnter = p.getString("numEnter", numEnter) ?: numEnter; numPadTools = p.getBoolean("numPadTools", true)
        proKeys = p.getString("proKeys", proKeys) ?: proKeys; proRow2 = p.getBoolean("proRow2", proRow2); proKeys2 = p.getString("proKeys2", proKeys2) ?: proKeys2; proBottom = p.getBoolean("proBottom", proBottom); editRow = p.getBoolean("editRow", false); editKeys = p.getString("editKeys", editKeys) ?: editKeys; editAt = p.getString("editAt", "bottom") ?: "bottom"; proIcons = p.getBoolean("proIcons", proIcons); split = p.getBoolean("split", split); floating = false; if (p.getBoolean("floating", false)) p.edit().putBoolean("floating", false).apply(); floatX = .5f; floatY = 0f; appCtx = c.applicationContext; menuItems = p.getString("menuItems", menuItems) ?: menuItems; toolbarItems = p.getString("toolbarItems", toolbarItems) ?: toolbarItems
        // once: Shift joins the default extra keys (only for those who never changed the row)
        if (p.getInt("ratioVer", 0) < 1) { autoRatio = 80; p.edit().putInt("autoRatio", 80).putInt("ratioVer", 1).apply() }
        // the strength is 70% by default now (it was 80%, and the slider could not go under 70); a value the person chose stays
        if (p.getInt("ratioVer", 0) < 2) { if (autoRatio == 80) autoRatio = 70; p.edit().putInt("autoRatio", autoRatio).putInt("ratioVer", 2).apply() }
        // 75% by default now: a space after a misspelt word converts it right away (a value the person chose stays)
        if (p.getInt("ratioVer", 0) < 3) { if (autoRatio == 70) autoRatio = 75; p.edit().putInt("autoRatio", autoRatio).putInt("ratioVer", 3).apply() }
        // the next word is corrected at 70% again (75 mended too eagerly)
        if (p.getInt("ratioVer", 0) < 4) { if (autoRatio == 75) autoRatio = 70; neural = false; p.edit().putInt("autoRatio", autoRatio).putBoolean("neural", false).putInt("ratioVer", 4).apply() }
        // 60% alike is enough for a word no list knows (70 left most of them as typed)
        if (p.getInt("ratioVer", 0) < 5) { autoRatio = 60; p.edit().putInt("autoRatio", 60).putInt("ratioVer", 5).apply() }
        // 78: at 60 a word no list knows became any word a little like it (on 56 slips of the owner 20 went wrong and 24 of 47 names and loan words were changed; at 78 with a clear lead 6 and 3)
        if (p.getInt("ratioVer", 0) < 6) { if (autoRatio == 60) autoRatio = 78; p.edit().putInt("autoRatio", autoRatio).putInt("ratioVer", 6).apply() }
        // the side room: portrait 0 and sideways 48 dp by default (one value served both before); the keyboard a little lower by default
        if (p.getInt("sideVer", 0) < 1) {
            if (sidePad == 2) sidePad = 0
            if (heightPct == 110) heightPct = 104
            p.edit().putInt("sidePad", sidePad).putInt("heightPct", heightPct).putInt("sideVer", 1).apply()
        }
        // sideways: 36 dp at the sides (was 48) and the suggestion bar a fifth lower, once for those who kept the old values
        if (p.getInt("sideVer", 0) < 2) {
            if (landSidePad == 48) landSidePad = 36
            if (landBarPct == 100) landBarPct = 80
            p.edit().putInt("landSidePad", landSidePad).putInt("landBarPct", landBarPct).putInt("sideVer", 2).apply()
        }
        if (p.getInt("proVer", 0) < 1) { if (proKeys == ExtraKeys.OLD_DEFAULT) proKeys = ExtraKeys.DEFAULT; p.edit().putInt("proVer", 1).apply() }
        // the menu and bar of older versions held cut / copy / paste / undo: they are replaced by the new default once
        // the menu gets the separate "Extra keys" row switch and the "Key set" panel (F keys, Shift, ...) once, whatever it held
        // Pulse AI's text fix joins the menu once
        // the file search left the bar for the menu (it offered files nobody asked for)
        if (!p.getBoolean("menuFindFile", false)) { if ("findFile" !in menuItems.split(',')) menuItems = "$menuItems,findFile"; p.edit().putBoolean("menuFindFile", true).putString("menuItems", menuItems).apply() }
        if (!p.getBoolean("menuAiFix", false)) { if ("aifix" !in menuItems.split(',')) menuItems = "$menuItems,aifix"; p.edit().putBoolean("menuAiFix", true).putString("menuItems", menuItems).apply() }
        if (p.getInt("menuVer", 0) < 3) { menuItems = (menuItems.split(',') + listOf("proRow", "keyset")).distinct().joinToString(","); p.edit().putInt("menuVer", 3).putString("menuItems", menuItems).apply() }
        if (p.getInt("menuVer", 0) < 1) { menuItems = ExtraKeys.DEFAULT_MENU; toolbarItems = ExtraKeys.DEFAULT_TOOLBAR; p.edit().putInt("menuVer", 1).apply() }
        // the emoji key lives beside ?123 again; the bar keeps the three-dot menu in its place
        if (p.getInt("menuVer", 0) < 4) { toolbarItems = toolbarItems.split(',').map { if (it == "emoji") "menu" else it }.distinct().joinToString(","); p.edit().putInt("menuVer", 4).putString("toolbarItems", toolbarItems).apply() }
        // the menu's first row is Gamepad, Emoji, AI fix and Key layout; the password manager (Quick auth) moves from the bar's icons into the menu (the feature stays)
        if (p.getInt("menuVer", 0) < 5) {
            val first = listOf("gamepad", "emoji", "aifix", "layout")
            val rest = menuItems.split(',').filter { it.isNotBlank() && it !in first }
            menuItems = (first + rest + "auth").distinct().joinToString(",")
            toolbarItems = toolbarItems.split(',').filter { it != "auth" }.joinToString(",")
            p.edit().putInt("menuVer", 5).putString("menuItems", menuItems).putString("toolbarItems", toolbarItems).apply()
        }
        // the key bar (Fn, Home/End, Page keys, ...) gets a quick toggle beside the mic, next to voice
        if (p.getInt("menuVer", 0) < 5) {
            val items = toolbarItems.split(',').toMutableList()
            if ("arrows" !in items) { val i = items.indexOf("voice"); if (i >= 0) items.add(i + 1, "arrows") else items.add("arrows") }
            toolbarItems = items.joinToString(","); p.edit().putInt("menuVer", 5).putString("toolbarItems", toolbarItems).apply()
        }
        // the Layouts picker (Numbers / Game) gets a place in the three-dot menu
        if (p.getInt("menuVer", 0) < 6) {
            if ("layout" !in menuItems.split(',')) { menuItems = "$menuItems,layout"; p.edit().putInt("menuVer", 6).putString("menuItems", menuItems).apply() }
            else p.edit().putInt("menuVer", 6).apply()
        }
        // the bar's first slots are the clipboard and the gamepad now; the mic left the bar (the comma key's long press already starts voice typing), the menu gets the gamepad too
        if (p.getInt("menuVer", 0) < 7) {
            val t = toolbarItems.split(',').filter { it != "voice" && it != "gamepad" && it != "clip" }.toMutableList()
            t.add(0, "gamepad"); t.add(0, "clip")
            toolbarItems = t.joinToString(",")
            if ("gamepad" !in menuItems.split(',')) menuItems = menuItems.split(',').toMutableList().also { l -> val i = l.indexOf("clip"); l.add(if (i >= 0) i + 1 else 0, "gamepad") }.joinToString(",")
            p.edit().putInt("menuVer", 7).putString("toolbarItems", toolbarItems).putString("menuItems", menuItems).apply()
        }
        // the gamepad key of the top bar is the keyboard layout key now; the gamepad stays in the ⋮ menu
        if (p.getInt("menuVer", 0) < 8) {
            toolbarItems = toolbarItems.split(',').map { if (it == "gamepad") "layout" else it }.distinct().joinToString(",")
            p.edit().putInt("menuVer", 8).putString("toolbarItems", toolbarItems).apply()
        }
        barSlots = p.getInt("barSlots", 7).coerceIn(3, 9)
        padScale = p.getInt("padScale", 130); padDead = p.getInt("padDead", 20)
        // one time: a dead zone kept before is made 30% smaller
        if (!p.getBoolean("padDead70", false)) { if (p.contains("padDead")) padDead = (padDead * 0.7f).toInt().coerceAtLeast(5); p.edit().putInt("padDead", padDead).putBoolean("padDead70", true).apply() }
         padLift = p.getInt("padLift", 14); authLock = p.getBoolean("authLock", false)
        commaHold = p.getString("commaHold", "voice") ?: "voice"; periodHold = p.getString("periodHold", "none") ?: "none"; bottomHold = p.getString("bottomHold", "none") ?: "none"
        // the clipboard and the gamepad trade places in the bar: the gamepad is the first key now
        if (p.getInt("menuVer", 0) < 8) {
            val t = toolbarItems.split(',').toMutableList()
            val i = t.indexOf("clip"); val g = t.indexOf("gamepad")
            if (i >= 0 && g == i + 1) { t[i] = "gamepad"; t[g] = "clip" }
            toolbarItems = t.joinToString(","); p.edit().putInt("menuVer", 8).putString("toolbarItems", toolbarItems).apply()
        }
        // one place for each tool: a tool on the bar is not in the menu too; the gamepad makes room for the key layout on the bar, and the microphone is gone (the comma holds voice typing)
        // the lock and the clipboard change places in the bar (once)
        if (!p.getBoolean("swapLock11", false)) {
            val t = toolbarItems.split(',').toMutableList()
            val a = t.indexOf("auth"); val c = t.indexOf("clip")
            if (a >= 0 && c >= 0) { t[a] = "clip"; t[c] = "auth" }
            toolbarItems = t.joinToString(",")
            p.edit().putBoolean("swapLock11", true).putString("toolbarItems", toolbarItems).apply()
        }
        // its own flag: the auto-space step below also moves the version on, so a version check here was skipped on those phones
        if (!p.getBoolean("barMoved10", false)) {
            val bar = toolbarItems.split(',').filter { it != "voice" && it != "arrows" }.map { if (it == "gamepad") "layout" else it }.toMutableList()
            if ("auth" !in bar) bar.add(minOf(1, bar.size), "auth")
            val bar2 = bar.distinct()
            menuItems = (menuItems.split(',').filter { it != "voice" && it !in bar2 } + listOf("gamepad")).distinct().joinToString(",")
            toolbarItems = bar2.joinToString(",")
            p.edit().putBoolean("barMoved10", true).putString("toolbarItems", toolbarItems).putString("menuItems", menuItems).apply()
        }
        // no space is added by itself after a sign any more (it can be switched on again in the typing settings)
        if (p.getInt("menuVer", 0) < 9) { autoSpace = false; p.edit().putInt("menuVer", 9).putBoolean("autoSpace", false).apply() }
        // Floating comes into the menu (the keyboard of the text box floats)
        // Floating left the menu again (it reopened the keyboard and was not needed)
        if (p.getInt("menuVer", 0) < 11) { menuItems = menuItems.split(',').filter { it != "float" }.joinToString(","); p.edit().putInt("menuVer", 11).putString("menuItems", menuItems).apply() }
        // the menu lists each tile once (One-handed showed twice) and gets the key preview switch beside it
        if (p.getInt("menuVer", 0) < 13) {
            val items = menuItems.split(',').filter { it.isNotBlank() }.distinct().toMutableList()
            if ("keyPreview" !in items) { val i = items.indexOf("onehand"); if (i >= 0) items.add(i + 1, "keyPreview") else items.add("keyPreview") }
            menuItems = items.joinToString(","); p.edit().putInt("menuVer", 13).putString("menuItems", menuItems).apply()
        }
        // the left / right arrows (a letter at a time) next to the key preview switch
        if (p.getInt("menuVer", 0) < 14) {
            val items = menuItems.split(',').filter { it.isNotBlank() }.distinct().toMutableList()
            val at = items.indexOf("keyPreview").let { if (it >= 0) it + 1 else items.size }
            listOf("cursorRight", "cursorLeft").forEach { if (it !in items) items.add(at, it) }
            menuItems = items.joinToString(","); p.edit().putInt("menuVer", 14).putString("menuItems", menuItems).apply()
        }
        // the key preview is off by default now (once, for every install), the cursor arrows are in the three-dot menu, and One-handed leaves the menu (the key layout page holds it)
        if (p.getInt("menuVer", 0) < 15) {
            keyPopups = false
            val items = menuItems.split(',').filter { it.isNotBlank() && it != "onehand" }.distinct().toMutableList()
            listOf("keyPreview", "cursorLeft", "cursorRight").forEach { if (it !in items) items.add(it) }
            menuItems = items.joinToString(",")
            toolbarItems = toolbarItems.split(',').filter { it.isNotBlank() && it != "cursorLeft" && it != "cursorRight" }.joinToString(",")
            p.edit().putInt("menuVer", 15).putBoolean("keyPopups", false).putString("menuItems", menuItems).putString("toolbarItems", toolbarItems).apply()
        }
        // Gamepad, Emoji, AI fix and Key layout leave the menu; Quick auth (the password manager) is an icon of the top bar (or the menu row, see authPlace)
        if (!p.getBoolean("menuClean12", false)) {
            val gone = setOf("gamepad", "emoji", "aifix", "layout", "auth")
            menuItems = menuItems.split(',').filter { it.isNotBlank() && it !in gone }.joinToString(",")
            val tb = toolbarItems.split(',').filter { it.isNotBlank() }.toMutableList()
            if ("auth" !in tb) tb.add(minOf(tb.indexOf("clip") + 1, tb.size).coerceAtLeast(0), "auth")
            toolbarItems = tb.joinToString(",")
            p.edit().putBoolean("menuClean12", true).putString("menuItems", menuItems).putString("toolbarItems", toolbarItems).apply()
        }
        // Floating keyboard comes back into the ⋮ menu (after Resize), once: it floats this keyboard for the time it is open
        if (!p.getBoolean("toysMenu17", false)) { val mn = menuItems.split(',').filter { it.isNotBlank() }.toMutableList(); if ("toys" !in mn) mn.add("toys"); menuItems = mn.joinToString(","); p.edit().putBoolean("toysMenu17", true).putString("menuItems", menuItems).apply() }
        if (!p.getBoolean("floatMenu16", false)) { val mn = menuItems.split(',').filter { it.isNotBlank() }.toMutableList(); if ("float" !in mn) mn.add(minOf(mn.indexOf("resize") + 1, mn.size).coerceAtLeast(0), "float"); menuItems = mn.joinToString(","); p.edit().putBoolean("floatMenu16", true).putString("menuItems", menuItems).apply() }
        // the dark veil's switch comes into the ⋮ menu, once
        if (!p.getBoolean("shadeMenu18", false)) { val mn = menuItems.split(',').filter { it.isNotBlank() }.toMutableList(); if ("shade" !in mn) mn.add("shade"); menuItems = mn.joinToString(","); p.edit().putBoolean("shadeMenu18", true).putString("menuItems", menuItems).apply() }
        // the password manager (passwords) has its place in the ⋮ menu, once (it was only on the 3 key of the number pad)
        if (!p.getBoolean("vaultMenu14", false)) { val mn = menuItems.split(',').filter { it.isNotBlank() }.toMutableList(); if ("vault" !in mn) mn.add(minOf(mn.indexOf("clip") + 1, mn.size).coerceAtLeast(0), "vault"); menuItems = mn.joinToString(","); p.edit().putBoolean("vaultMenu14", true).putString("menuItems", menuItems).apply() }
        // once: the Dictionary, Calculator and Convert tiles join the menu (they are tools of WM Keyboard); the hybrid correction (WM Keyboard's engine beside Pulse's) is on from now on
        if (!p.getBoolean("dictMenu209", false)) {
            val mn = menuItems.split(',').filter { it.isNotBlank() }.toMutableList()
            val tb = toolbarItems.split(',')
            for (id in listOf("dict", "calc", "convert")) if (id !in mn && id !in tb) mn.add(id)
            menuItems = mn.joinToString(",")
            hybridFix = true
            p.edit().putBoolean("dictMenu209", true).putString("menuItems", menuItems).putBoolean("hybridFix", true).apply()
        }
        // once more (they went missing again after a reset): the Dictionary, Calculator, Convert, Stickers and Grammar tiles are in the menu or in the bar
        if (!p.getBoolean("toolsBack2010", false)) {
            val mn = menuItems.split(',').filter { it.isNotBlank() }.toMutableList()
            val tb = toolbarItems.split(',')
            for (id in listOf("dict", "calc", "convert", "stickers", "grammar")) if (id !in mn && id !in tb) mn.add(id)
            menuItems = mn.joinToString(",")
            p.edit().putBoolean("toolsBack2010", true).putString("menuItems", menuItems).apply()
        }
        // once more: the Stickers and Grammar tiles join the menu
        if (!p.getBoolean("stickerMenu209", false)) {
            val mn = menuItems.split(',').filter { it.isNotBlank() }.toMutableList()
            val tb = toolbarItems.split(',')
            for (id in listOf("vault", "stickers", "grammar")) if (id !in mn && id !in tb) mn.add(id)
            menuItems = mn.joinToString(",")
            p.edit().putBoolean("stickerMenu209", true).putString("menuItems", menuItems).apply()
        }
        // once more: the Scan text tile (the camera's text goes to the clipboard) joins the menu; Settings > Keyboard > menu can take it out
        if (!p.getBoolean("scanMenu209", false)) {
            val mn = menuItems.split(',').filter { it.isNotBlank() }.toMutableList()
            if ("scan" !in mn && "scan" !in toolbarItems.split(',')) mn.add("scan")
            menuItems = mn.joinToString(",")
            p.edit().putBoolean("scanMenu209", true).putString("menuItems", menuItems).apply()
        }
        // once: the offline Tidy text tile in the ⋯ menu
        if (!p.getBoolean("tidyMenu", false)) {
            if ("tidy" !in menuItems.split(',') && "tidy" !in toolbarItems.split(',')) menuItems = "$menuItems,tidy"
            p.edit().putBoolean("tidyMenu", true).putString("menuItems", menuItems).apply()
        }
        if (!p.getBoolean("aiWriteMenu", false)) {
            if ("aiWrite" !in menuItems.split(',')) menuItems = "$menuItems,aiWrite"
            p.edit().putBoolean("aiWriteMenu", true).putString("menuItems", menuItems).apply()
        }
        // once: the password generator, change case, line start and line end tiles are taken out of the ⋮ menu and the bar again (they were added to it; they stay in the list of
        // Settings > Keyboard > menu for whoever wants them)
        if (!p.getBoolean("textToolsOff2029", false)) {
            val gone = setOf("passgen", "case", "lineStart", "lineEnd")
            menuItems = menuItems.split(',').filter { it.isNotBlank() && it !in gone }.joinToString(",")
            toolbarItems = toolbarItems.split(',').filter { it.isNotBlank() && it !in gone }.joinToString(",")
            p.edit().putBoolean("textToolsOff2029", true).putString("menuItems", menuItems).putString("toolbarItems", toolbarItems).apply()
        }
        // once: the Calculator, Convert, Stickers and Grammar tiles leave the menu (they can be put back in the settings) and Notes joins it
        if (!p.getBoolean("trimMenu2011", false)) {
            val drop = setOf("calc", "convert", "stickers", "grammar")
            val mn = menuItems.split(',').filter { it.isNotBlank() && it !in drop }.toMutableList()
            if ("notes" !in mn) mn.add(minOf(mn.indexOf("dict") + 1, mn.size).coerceAtLeast(0), "notes")
            menuItems = mn.joinToString(",")
            toolbarItems = toolbarItems.split(',').filter { it.isNotBlank() && it !in drop }.joinToString(",")
            p.edit().putBoolean("trimMenu2011", true).putString("menuItems", menuItems).putString("toolbarItems", toolbarItems).apply()
        }
        // once: Bookmarks joins the menu behind the three dots, after Notes
        if (!p.getBoolean("bookmarksMenu2112", false)) {
            val mn = menuItems.split(',').filter { it.isNotBlank() }.toMutableList()
            if ("bookmarks" !in mn) mn.add(if ("notes" in mn) mn.indexOf("notes") + 1 else mn.size, "bookmarks")
            menuItems = mn.joinToString(",")
            p.edit().putBoolean("bookmarksMenu2112", true).putString("menuItems", menuItems).apply()
        }
        if (!p.getBoolean("menuSwipeTyping2012", false)) {
            val mn = menuItems.split(',').filter { it.isNotBlank() && it != "glide" }.toMutableList()
            if ("notes" !in mn) mn.add("notes")
            menuItems = mn.joinToString(",")
            p.edit().putBoolean("menuSwipeTyping2012", true).putString("menuItems", menuItems).apply()
        }
        // once: the edit shortcuts (select all, copy, cut, paste) sit first in the row the arrow opens, where they are always at hand
        if (!p.getBoolean("editTools2026", false)) {
            val ed = listOf("selectAll", "copy", "cut", "paste")
            val tb = toolbarItems.split(',').filter { it.isNotBlank() && it !in ed }
            toolbarItems = (ed + tb).joinToString(",")
            menuItems = menuItems.split(',').filter { it.isNotBlank() && it !in ed }.joinToString(",")
            p.edit().putBoolean("editTools2026", true).putString("toolbarItems", toolbarItems).putString("menuItems", menuItems).apply()
        }
        barEdited = p.getBoolean("barEdited", false)
        // Settings stays as a one-touch toolbar icon instead of being hidden in the three-dot menu.
        if (!p.getBoolean("settingsToolbar2026", false)) {
            val toolbar = toolbarItems.split(',').filter { it.isNotBlank() }.toMutableList()
            if ("settings" !in toolbar) {
                val translate = toolbar.indexOf("translate")
                toolbar.add(if (translate >= 0) translate + 1 else minOf(4, toolbar.size), "settings")
            }
            toolbarItems = toolbar.distinct().joinToString(",")
            menuItems = menuItems.split(',').filter { it.isNotBlank() && it != "settings" }.distinct().joinToString(",")
            p.edit().putBoolean("settingsToolbar2026", true)
                .putString("toolbarItems", toolbarItems)
                .putString("menuItems", menuItems)
                .apply()
        }
        cornerShortcuts = parseCornerShortcuts(p.getString("cornerShortcuts", "") ?: "")
        // once: the floating keyboard is a little wider than before (88 percent of the full size; a size the person set himself stays)
        if (!p.getBoolean("floatWide2017", false)) {
            if (kotlin.math.abs(floatScale - .76f) < .001f) floatScale = .88f
            p.edit().putBoolean("floatWide2017", true).putFloat("floatScale", floatScale).apply()
        }
        numCorners = p.getString("numCorners", "off") ?: "off"; calcEquals = p.getBoolean("calcEquals", false); otpOn = p.getBoolean("otpCodes", true); cleanLinks = p.getBoolean("cleanLinks", true); pasteAllFolders = p.getBoolean("pasteAllFolders2", true); secureShots = p.getBoolean("secureShots", false); numerals = p.getString("numerals", "latin") ?: "latin"; splitGap = p.getInt("splitGap", 20); keyRadius = p.getInt("keyRadius", -1); keyIcons = p.getString("keyIcons", "theme") ?: "theme"; gifKey = p.getString("gifKey", "") ?: ""; powerSave = p.getBoolean("powerSave", false); perAppLang = p.getBoolean("perAppLang", false); voiceWhisper = p.getBoolean("voiceWhisper", false); hybridFix = p.getBoolean("hybridFix", false)
        // (the AI fix key can be put on the bar in the bar settings; nothing is added there by itself)
        // the correction made while typing pauses (it changed the text under the hands of a fast typist) is off for everyone once; it can be switched on again
        if (!p.getBoolean("pauseOff13", false)) { pauseFix = false; p.edit().putBoolean("pauseOff13", true).putBoolean("pauseFix", false).apply() }
        haptic = p.getBoolean("haptic", haptic); bright = p.getInt("bright", 100); bottomBright = p.getInt("bottomBright", 100); topBright = p.getInt("topBright", 100); shade = p.getInt("shade", 0); shadeLast = p.getInt("shadeLast", 1); shadeDark = p.getInt("shadeDark", 50); shadeSize = p.getInt("shadeSize", 50); bottomShift = p.getBoolean("bottomShift", false); dirLayout = p.getBoolean("dirLayout", false); rgb = p.getInt("rgb", 0); rgbSpeed = p.getInt("rgbSpeed", 100); clipHours = p.getInt("clipKeep", clipHours); clipLimitOn = p.getBoolean("clipLimitOn", false); clipLimit = p.getInt("clipLimit", 3000).coerceIn(10, 100000); clipLayout = p.getString("clipLayout", "list") ?: "list"; clipCols = p.getInt("clipCols", 2).coerceIn(1, 2); commaSlip = p.getBoolean("commaSlip2", false); keyFx = p.getInt("keyFx", 0); boardFx = p.getInt("boardFx", 0); motionFx = p.getInt("motionFx", 0); pressFx = p.getInt("pressFx", 0); fxColor = p.getInt("fxColor", 0); fxCustom = p.getInt("fxCustom", 0xFF7C4DFF.toInt()); bgPath = p.getString("bgPath", "") ?: ""; bgDim = p.getInt("bgDim", 50); fxSpeed = p.getInt("fxSpeed", 100); soundKind = p.getInt("soundKind", 0); hapticMs = p.getInt("hapticMs", hapticMs); sound = p.getBoolean("sound", sound)
        keyHoldShortcuts = parseCornerShortcuts(p.getString("keyHoldShortcuts", "") ?: "")
        // (on for everyone once: an older setting had left it off)
        if (!p.getBoolean("mergeClip_v2", false)) { p.edit().putBoolean("mergeClip_v2", true).putBoolean("mergeClipPrefixes", true).apply() }
        mergeClipPrefixes = p.getBoolean("mergeClipPrefixes", true)
    }

    private val saver = java.util.concurrent.Executors.newSingleThreadExecutor()
    @Volatile private var savePending = false
    /** The settings page: many quick picks write once, off the main thread (writing ~250 keys on every tap made the pickers stutter). */
    fun saveLater(c: Context) {
        if (savePending) return
        savePending = true
        val app = c.applicationContext
        saver.execute { try { Thread.sleep(120) } catch (_: InterruptedException) { }; savePending = false; runCatching { save(app) } }
    }

    fun save(c: Context) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString("theme", theme).putString("gbTone", gbTone).putBoolean("gbBorders", gbBorders).putBoolean("gbGlass", gbGlass).putBoolean("lightKeys", lightKeys).putBoolean("slipMark", slipMark).putBoolean("blockCts", blockCts)
            .putInt("cBg", cBg).putInt("cKey", cKey).putInt("cText", cText).putInt("cSpecial", cSpecial).putInt("cAccent", cAccent).putInt("cMenu", cMenu).putInt("cRadius", cRadius)
            .putInt("heightPct", heightPct).putInt("barPct", barPct).putInt("landBarPct", landBarPct).putInt("landBottomPad", landBottomPad).putBoolean("landMods", landMods).putString("sideLeft", sideLeft).putString("sideRight", sideRight).putBoolean("sideLeftHidden", sideLeftHidden).putBoolean("sideRightHidden", sideRightHidden).putInt("landHeightPct", landHeightPct).putBoolean("landProRow", landProRow).putBoolean("samProRow", samProRow).putBoolean("landNumberRow2", landNumberRow).putInt("autoRatio", autoRatio).putInt("dictMatch", dictMatch).putInt("autoLevel", autoLevel).putInt("sidePad", sidePad).putInt("landSidePad", landSidePad).putInt("landCutPct", landCutPct).putInt("switchAccent", switchAccent).putInt("bottomPad", bottomPad).putInt("keyGap", keyGap).putBoolean("compact", compact).putInt("compactPct", compactPct).putBoolean("emojiRight", emojiRight).putBoolean("emojiFull", emojiFull).putInt("modeShrink", modeShrink).putInt("commaShrink", commaShrink).putString("oneHand", oneHand)
            .putString("langs", langs).putInt("barSlots", barSlots).putInt("padScale", padScale).putInt("padDead", padDead).putInt("padLift", padLift).putBoolean("authLock", authLock).putString("commaHold", commaHold).putString("periodHold", periodHold).putString("bottomHold", bottomHold)
            .putBoolean("numberRow", numberRow).putBoolean("floatNumberRow", floatNumberRow).putBoolean("arrows", arrows).putBoolean("emojiKey", emojiKey).putString("bottomKey2", bottomKey).putBoolean("largeText", largeText)
            .putBoolean("keyPopups", keyPopups).putBoolean("longPressSymbols", longPressSymbols).putBoolean("spaceLabel", spaceLabel).putString("spaceAssistant", spaceAssistant).putString("winAction", winAction)
            .putString("keyHoldShortcuts", keyHoldShortcuts.toSortedMap().entries.joinToString("\n") { (k, v) -> "$k\t$v" }).putBoolean("mergeClipPrefixes", mergeClipPrefixes)
            .putBoolean("pasteAllFolders2", pasteAllFolders).putBoolean("secureShots", secureShots).putBoolean("suggestions", suggestions).putBoolean("barTools", barTools).putString("emojiTheme", emojiTheme).putFloat("floatScale", floatScale).putBoolean("autocorrect", autocorrect).putBoolean("fixFlash", fixFlash).putBoolean("fixSelect2", fixSelect).putBoolean("pauseFix", pauseFix).putString("numCorners", numCorners).putString("cornerShortcuts", cornerShortcuts.toSortedMap().entries.joinToString("\n") { (k, v) -> "$k\t$v" }).putBoolean("calcEquals", calcEquals).putBoolean("otpCodes", otpOn).putBoolean("cleanLinks", cleanLinks).putString("numerals", numerals).putInt("splitGap", splitGap).putInt("keyRadius", keyRadius).putString("keyIcons", keyIcons).putString("gifKey", gifKey).putBoolean("powerSave", powerSave).putBoolean("perAppLang", perAppLang).putBoolean("voiceWhisper", voiceWhisper).putBoolean("hybridFix", hybridFix).putBoolean("undoOnBackspace", undoOnBackspace).putInt("undoToKeep", undoToKeep)
            .putBoolean("quickPrediction", quickPrediction).putBoolean("quickPinBtn", quickPinBtn).putBoolean("inlineAutofill", inlineAutofill).putBoolean("neural", neural).putBoolean("smooth", smooth).putBoolean("autoSmoothVideo", autoSmoothVideo).putBoolean("cornerHints", cornerHints).putBoolean("circleGestures", circleGestures).putBoolean("holdShiftSymbols", holdShiftSymbols).putBoolean("multiTap", multiTap).putBoolean("ringPad", ringPad).putBoolean("ringExtra", ringExtra).putBoolean("fileSuggest2", fileSuggest).putString("spacePic", spacePic).putString("spaceWalker", spaceWalker).putString("spaceWalkerPic", spaceWalkerPic).putBoolean("spaceFlip", spaceFlip).putString("capColors", capsToText()).putString("keyShrink", shrinkToText()).putString("keyShrinkV", keyShrinkV.entries.joinToString(";") { "${it.key}=${it.value}" }).putString("capPics", picsToText()).putBoolean("quickPeriod", quickPeriod).putBoolean("autoCap", autoCap).putBoolean("autoSpace", autoSpace)
            .putBoolean("rememberNumbers", rememberNumbers).putBoolean("cursorControl", cursorControl).putInt("cursorSens", cursorSens).putInt("spaceDead", spaceDead).putInt("keyDead", keyDead).putInt("holdMs", holdMs).putInt("emojiCtrl", emojiCtrl).putBoolean("splitOn", splitOn).putInt("splitMin", splitMin).putBoolean("quickDelete", quickDelete).putBoolean("emojiPredictions", emojiPredictions).putInt("emojiSlotCount", emojiSlotCount).putBoolean("learn", learn).putInt("learnMode", learnMode).putBoolean("autoLang", autoLang).putString("emailDomain", emailDomain)
            .putString("numEnter", numEnter).putBoolean("numPadTools", numPadTools).putBoolean("glide", glide).putBoolean("flick", flick).putBoolean("corners", corners).putBoolean("anim", anim).putBoolean("proRow", proRow).putInt("ver", 2).putString("proKeys", proKeys).putBoolean("proRow2", proRow2).putString("proKeys2", proKeys2).putBoolean("proBottom", proBottom).putBoolean("editRow", editRow).putString("editKeys", editKeys).putString("editAt", editAt).putBoolean("proIcons", proIcons).putBoolean("split", split).putBoolean("floating", floating).putBoolean("floating_v2", true).putFloat("floatX", floatX).putFloat("floatY", floatY).putString("menuItems", menuItems).putString("toolbarItems", toolbarItems).putBoolean("barEdited", barEdited)
            .putBoolean("haptic", haptic).putInt("bright", bright).putInt("bottomBright", bottomBright).putInt("topBright", topBright).putInt("shade", shade).putInt("shadeLast", shadeLast).putInt("shadeDark", shadeDark).putInt("shadeSize", shadeSize).putBoolean("bottomShift", bottomShift).putBoolean("dirLayout", dirLayout).putInt("rgb", rgb).putInt("rgbSpeed", rgbSpeed).putInt("clipKeep", clipHours).putBoolean("clipLimitOn", clipLimitOn).putInt("clipLimit", clipLimit).putString("clipLayout", clipLayout).putInt("clipCols", clipCols).putBoolean("commaSlip2", commaSlip).putInt("keyFx", keyFx).putInt("boardFx", boardFx).putInt("motionFx", motionFx).putInt("pressFx", pressFx).putInt("fxColor", fxColor).putInt("fxCustom", fxCustom).putString("bgPath", bgPath).putInt("bgDim", bgDim).putInt("fxSpeed", fxSpeed).putInt("soundKind", soundKind).putInt("hapticMs", hapticMs).putBoolean("sound", sound)
            .apply()
    }

    /** The theme colours only: the custom theme goes back to its first values. */
    fun resetTheme(c: Context) {
        theme = "gboard"; gbTone = "system"; gbBorders = true; gbGlass = false; lightKeys = false
        cBg = 0xFF000000.toInt(); cKey = 0xFF1F1F1F.toInt(); cText = 0xFFFFFFFF.toInt(); cSpecial = 0xFF151515.toInt(); cAccent = 0xFF4FC3F7.toInt(); cMenu = 0xFF000000.toInt(); cRadius = 10
        save(c)
    }

    /** Everything back to the first values, and the learned words forgotten. */
    fun factoryReset(c: Context) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().clear().apply()
        loaded = false
        theme = "gboard"; gbTone = "system"; gbBorders = true; gbGlass = false; proRow = false; proRow2 = false; heightPct = 104; landHeightPct = 120; landProRow = false; samProRow = false; landNumberRow = true; autoRatio = 60; dictMatch = 85; autoLevel = 1; sidePad = 0; landSidePad = 48; landCutPct = 100; switchAccent = 0xFFFFFFFF.toInt(); bottomPad = 0; keyGap = 3; compact = false; compactPct = 66; emojiRight = false; emojiFull = true; modeShrink = 15; commaShrink = 10; oneHand = "off"; langs = "tr,en"
        numberRow = false; arrows = false; emojiKey = true; bottomKey = "emoji"; largeText = false; keyPopups = false; longPressSymbols = true; spaceLabel = true; keyHoldShortcuts = emptyMap(); mergeClipPrefixes = true
        suggestions = true; autocorrect = true; undoOnBackspace = true; quickPrediction = false; quickPeriod = true; autoCap = true; autoSpace = true
        numEnter = "enter"; numPadTools = true; cursorControl = true; cursorSens = 100; spaceDead = 18; keyDead = 24; holdMs = 0; emojiCtrl = 10; splitOn = true; splitMin = 4; quickDelete = true; emojiPredictions = true; learn = true; learnMode = 3; autoLang = true; glide = true; flick = true; corners = false; cornerShortcuts = emptyMap(); anim = true; smooth = false; autoSmoothVideo = true; videoPlaying = false; cornerHints = true; circleGestures = false; multiTap = false; ringPad = false; ringExtra = false; fileSuggest = false; proRow = true; proKeys = ExtraKeys.DEFAULT; proBottom = true; editRow = false; editKeys = "selectAll,copy,paste,undo,redo"; editAt = "bottom"; proIcons = true; split = false; floating = false; floatX = .5f; floatY = 0f; menuItems = ExtraKeys.DEFAULT_MENU; toolbarItems = ExtraKeys.DEFAULT_TOOLBAR; haptic = true; bright = 100; bottomBright = 100; topBright = 100; bottomShift = false; dirLayout = false; keyFx = 0; boardFx = 0; motionFx = 0; pressFx = 0; fxColor = 0; fxSpeed = 100; soundKind = 0; rgb = 0; hapticMs = 8; sound = false
        resetTheme(c)
        KeyboardDictionary.forgetUser(c)
        loaded = true
    }
}
