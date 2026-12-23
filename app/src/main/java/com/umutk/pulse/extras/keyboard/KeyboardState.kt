package com.umutk.pulse.extras.keyboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

/** What the keyboard window shows: the keys, the bar above them and the pop-ups. The service fills it, the view draws it. */
class KbState {
    /** An easter egg running now ("roll", "rainbow", "flip"), with a counter so the same one can run again. */
    var egg by mutableStateOf("")
    var eggN by mutableStateOf(0)
    /** the key-press effects being drawn (KeyboardPrefs.pressFx) */
    val bursts = androidx.compose.runtime.mutableStateListOf<KbBurst>()
    /** Speech typing is listening right now (the comma key shows it). */
    var listening by mutableStateOf(false)
    /** 0 off, 1 the next letter, 2 caps lock. */
    var shift by mutableIntStateOf(0)
    /** A hardware keyboard is attached: the screen keyboard shrinks to its suggestion bar, at the foot of the screen. */
    var hardware by mutableStateOf(false)
    /** With a physical keyboard: the bar alone (false) or the full keyboard (true), opened by the keyboard button of the bar. */
    var hwOpen by mutableStateOf(false)
    /** 0 letters, 1 symbols, 2 more symbols. */
    var page by mutableIntStateOf(0)
    /** keys, emoji, menu, clip, resize */
    var panel by mutableStateOf("keys")
    /** The letters that filter the Apps panel (the word before the cursor when it opened). */
    var appsQuery by mutableStateOf("")
    /** The keyboard is drawn for a screen turned sideways (set by the view; the toolbar's switches for the rows follow it). */
    var land by mutableStateOf(false)
    /** The height in pixels of the key panel as it is on screen: the emoji panel takes the same, so the keyboard keeps its size. */
    var keysH by mutableStateOf(0)
    /** Speech typing: the words recognised so far (the panel shows them while listening). */
    var voiceText by mutableStateOf("")
    /** The text typed in the emoji search (the keys type into it instead of the field); null when the search is not open. */
    var emojiQuery by mutableStateOf<String?>(null)
    /** The quick note being written in the keyboard's Notes panel (the keys type into it, not into the app's field); null when it is closed. */
    var noteDraft by mutableStateOf<String?>(null)
    /** The emoji search looks for GIFs instead (with a GIF key set). */
    var gifSearch by mutableStateOf(false)
    var lang by mutableStateOf("en")
    /** Left, middle and right slot of the bar; the middle one is what the space key puts in. */
    private var slotsNow by mutableStateOf(listOf("", "", ""))
    /** A blocked word never reaches the bar, whichever source offered it (the word as typed is in quotes and stays; a mark at the start is a clip, a file or a code). */
    var slots: List<String>
        get() = slotsNow
        set(v) { slotsNow = if (v.none { shut(it) }) v else v.map { if (shut(it)) "" else it } }
    private fun shut(w: String) = w.isNotEmpty() && (w[0].isLetter() || w[0] == '@') && KeyboardDictionary.anyBanned(w)
    /** Words past the three of the bar, shown where the bar is wide (landscape, tablets). */
    private var moreNow by mutableStateOf(emptyList<String>())
    var more: List<String>
        get() = moreNow
        set(v) { moreNow = v.filterNot { shut(it) } }
    // the translation bar: it takes the top bar, translates what is typed from one language to the other
    var trans by mutableStateOf(false)
    // the category open on the emoji page (0 recent, 1..9 the groups, 10 kaomoji, 11 symbols)
    var emojiTab by mutableStateOf(0)
    // naming a shortcut for a clipboard item: the keys type into the name
    var clipName by mutableStateOf<String?>(null)
    var clipNameFor by mutableStateOf(0L)
    // the clipboard search: the keys type into it while it is open (null = closed)
    var clipQuery by mutableStateOf<String?>(null)
    var transFrom by mutableStateOf("tr")
    var transTo by mutableStateOf("en")
    var transOut by mutableStateOf("")
    // what is typed while the translation bar is open: the keys write here, not into the app's text box
    var transIn by mutableStateOf("")
    var transBusy by mutableStateOf(false)
    // the "Text and art" page is open: the keys type into its box (the app's text box gets nothing), and the box shows what is typed
    var artOn by mutableStateOf(false)
    var artIn by mutableStateOf("")
    /** narrow screens: the text-and-art box was tapped, so the emoji page shows the box and the keys under it */
    var artKeys by mutableStateOf(false)
    /** The password manager's suggestions (autofill), drawn by the system inside the bar; empty when there are none. */
    var inline by mutableStateOf(listOf<android.view.View>())
    /** What the Pulse vault offers for the box, next to [inline]. */
    internal var vaultChips by mutableStateOf(listOf<VaultChip>())
    /** The e-mail suggestions take the bar: centred for one or two, scrolling to the right for more. */
    var emailBar by mutableStateOf(false)
    /** The letters typed so far in the word under way (shown as a quoted slot when it differs from the middle one). */
    var enter by mutableStateOf("newline")
    /** The current word used by the floating keyboard's emoji-only suggestion strip. */
    var suggestionQuery by mutableStateOf("")
    /** Vertical size of the standalone accessibility keyboard, independently of its width. */
    var overlayScaleY by mutableFloatStateOf(1f)
    var dark by mutableStateOf(true)
    var incognito by mutableStateOf(false)
    var toolbar by mutableStateOf(false)
    var preview by mutableStateOf<KbPreview?>(null)
    /** The suggestion slot (0..2) asked "never suggest this again", waiting for the second tap; -1 none. */
    var banAsk by mutableStateOf(-1)
    /** Held on the bar's right slot: the copied text in full (or the picture / video bigger) in a preview above the bar. */
    var previewText by mutableStateOf<String?>(null)
    var previewShot by mutableStateOf(false)
    /** The file of the held item, read again in full size for the preview (the bar keeps only a small picture). */
    var previewPath by mutableStateOf("")
    /** Held on a stack of files: every file of the stack, listed in the preview (its name, kind and size). */
    var previewList by mutableStateOf<List<String>>(emptyList())
    /** Set by the keyboard: sends one file of a held stack into the field on its own. */
    var sendFile: ((String) -> Unit)? = null
    var clips by mutableStateOf(listOf<String>())
    /** The kept clipboard: texts and pictures, pinned first. */
    var clipItems by mutableStateOf(listOf<ClipItem>())
    /** Quick auth: the accounts and their codes right now (name, code). */
    var authCodes by mutableStateOf(listOf<Pair<String, String>>())
    /** The password manager panel: what is searched for, and the logins shown (name, user name, true when it fits the app in front). */
    var vaultQuery by mutableStateOf("")
    /** The Dictionary panel: the word, what was found for it, and whether the search is running. */
    var dictQuery by mutableStateOf("")
    var dictText by mutableStateOf("")
    /** Counts up when a note is saved from the keyboard, so the Notes panel reads the list again. */
    var noteRev by mutableIntStateOf(0)
    var dictBusy by mutableStateOf(false)
    var vaultRows by mutableStateOf(listOf<Triple<String, String, Boolean>>())
    /** The period (seconds) of each code above, in the same order. */
    var authPeriods by mutableStateOf(listOf<Int>())
    /** The small picture of the screenshot just taken: it waits in the right slot of the bar to be pasted. */
    var quickPinned by mutableStateOf(false)
    var shotThumb by mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    /** The other pictures of a stack (up to three, newest first), so each one of the stack can be seen in the bar. */
    var shotThumbs by mutableStateOf<List<androidx.compose.ui.graphics.ImageBitmap>>(emptyList())
    /** the picture in the right slot is a video's (a small play mark is drawn on it) */
    var shotVideo by mutableStateOf(false)
    /** The file of that video, for the small preview that plays its first seconds in the slot. */
    var shotVideoPath by mutableStateOf("")
    /** How many pictures wait together in the bar's slot (a stack when more than one). */
    var shotCount by mutableStateOf(0)
    /** A file just downloaded (not a picture or video) waiting in the right slot: its extension, shown on a small page. */
    var shotFile by mutableStateOf("")
    /** The kinds (extensions) of every file of a copied group, shown side by side in the right slot. */
    var shotExts by mutableStateOf<List<String>>(emptyList())
    /** The name of the file waiting in the bar, written beside its tile (as much of it as fits). */
    var shotFileName by mutableStateOf("")
    /** The picture of the file offered by the letters being typed (a photo, or the first page / cover / frame of the file), when there is one. */
    var fileThumb by mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    var recents by mutableStateOf(listOf<String>())
    /** The width of the keyboard's window in px, for keeping the pop-ups inside it. */
    var rootW by mutableStateOf(0f)
    /** The floating keyboard's place in its window (left, top, right, bottom): only this part takes touches, the rest of the window is the app's. */
    var floatRect: IntArray? = null
    /** The floating keyboard's handle was tapped once: it shows as an X, and a second tap on it closes the keyboard (back to a line after a few seconds, or on every new opening). */
    var floatArmed by mutableStateOf(false)
    var refreshInsets: (() -> Unit)? = null
    /** The field wants no suggestions or learning (password, email, URL). */
    var plain by mutableStateOf(false)
    /** The field is a terminal (Termux and the like): plain keys, but the suggestion bar stays on. */
    var terminal by mutableStateOf(false)
    /** The Esc / Tab / Ctrl / Alt rows: only in a real terminal (Termux, an SSH app, Pulse's code editor). A box of another app with no input type (a launcher's or a browser's search box for a moment while it gets focus) keeps the usual keys, so that row never flashes up. */
    var termKeys by mutableStateOf(false)
    /** A number, phone, date or numeric-password field: only the number pad shows. */
    var numpad by mutableStateOf(false)
    /** Picked by hand from the Layouts panel, over the field's own kind: null (the field decides), "numpad" or "game". */
    var forceLayout by mutableStateOf<String?>(null)
    /** The selection mode of the quick delete is on: the bar shows the selected text length. */
    var selecting by mutableStateOf(false)
    /** Ctrl+A just selected the whole text: the bar offers Copy / Cut at once (any other key puts it away). */
    var copyAsk by mutableStateOf(false)
    /** The modifier keys of the extra row: 0 off, 1 for the next key, 2 held until pressed again. */
    var ctrl by mutableIntStateOf(0)
    var alt by mutableIntStateOf(0)
    var win by mutableIntStateOf(0)
    var shiftMod by mutableIntStateOf(0)
    /** The Shift key is under a finger right now (and whether another key used it): Shift + a key types that key's extra character. */
    var shiftDown by mutableStateOf(false)
    var shiftUsed = false
    /** The Fn key was pressed: the twelve F keys replace the key bar until one is chosen. */
    var fnOpen by mutableStateOf(false)
    /** The finger's path while a word is swiped over the letters, in the window's pixels. */
    /** The finger of this touch swiped down to close the keyboard: the key under it must not type. */
    @Volatile var swiped = false
    /** A ring-keypad key is held: a swipe down there types a letter and must not close the keyboard. */
    @Volatile var ringHeld = false
    // the space key is being slid to move the cursor: a slide down then does not close the keyboard
    @Volatile var cursorDrag = false
    // counts the keys typed: the private-typing hat shows again after each one
    var keyTick by mutableStateOf(0)
    var trail by mutableStateOf(listOf<Offset>())
    /** Where each letter key sits (window pixels), for following a swipe over the keys. */
    val letterRects = HashMap<String, Rect>()
    /** Where the finger last touched a letter key (screen coordinates): the touch model reads it when the letter is typed. */
    @Volatile var touch: Offset? = null
}

/** The pop-up over a pressed key: its big label, or the row of long-press characters with the chosen one. */
/** A key-press effect under way: the key's place and when it was pressed (ms, on the System.nanoTime clock the frames use). */
class KbBurst(val rect: Rect, val t0: Long)

class KbPreview(val rect: Rect, val label: String, val alts: List<String> = emptyList(), val sel: Int = 0)

/** What the keys do. The service implements it; the settings page draws the keyboard with an empty one. */
interface KbActions {
    /** A GIF file goes into the field (or the clipboard when the field takes no pictures). */
    fun gif(f: java.io.File) {}
    /** One of your own stickers goes into the field as a picture. */
    fun sticker(f: java.io.File) {}
    /** Quick auth: a code is typed into the field. */
    fun authPick(code: String) {}
    /** The password manager: a tap fills what the field in front asks for (the password in a password box, the user name elsewhere), [other] the one it does not. */
    fun vaultPick(i: Int, other: Boolean) {}
    /** Quick auth: called every second while the panel shows, so the codes roll over with their periods. */
    fun authTick() {}
    /** The translation bar: open, close, swap, from, to, apply. */
    fun transOp(op: String) {}
    /** Clipboard shortcuts: start naming one for an item, save it, cancel. */
    fun clipShortcut(id: Long) {}
    fun clipShortcutSave() {}
    fun clipShortcutCancel() {}
    fun type(s: String)
    fun backspace()
    fun enter()
    fun space()
    fun shift()
    fun page(p: Int)
    fun emojiPanel()
    fun lang()
    fun slot(i: Int)
    fun vaultChip(i: Int) {}
    fun slotPick(i: Int, text: String) { slot(i) }
    /** One of the extra words of a wide bar was picked. */
    fun pickMore(w: String) {}
    fun arrow(code: Int)
    /** Whether the text has a line above the cursor ([down] false) or below it ([down] true); a single-line field has neither. */
    fun hasLine(down: Boolean): Boolean = false
    fun edit(id: String)
    fun moveCursor(delta: Int)
    /** The cursor goes to the line above (negative) or the line below, at the same column. */
    fun moveLine(delta: Int) {}
    /** A modifier key (Ctrl, Alt, Win, Shift of the extra row) was pressed or let go: held down while another key is pressed it works as on a real keyboard. */
    fun modHold(id: String, down: Boolean) {}
    /** A key of the Game layout pressed ([down]) or let go: true when it was sent as a held key (then no tap follows). */
    fun gameHold(id: String, down: Boolean): Boolean = false
    fun quickDeleteStart()
    fun quickDelete(chars: Int)
    fun quickDeleteEnd(apply: Boolean)
    fun menu(id: String)
    fun feedback()
    fun emoji(e: String)
    /** Types [s] as it is, without touching the word before it (the emoji page's space bar types the invisible "ㅤ"). */
    fun typeRaw(s: String) {}
    /** A styled text or an ASCII picture from the text-and-art page, typed into the app's field (never the clipboard). */
    fun insertArt(s: String) { paste(s) }
    fun paste(s: String)
    fun glide(letters: String)
    fun extraKey(id: String)
    fun hide()
    fun clipPin(id: Long) {}
    fun quickPin() {}
    fun clipDelete(ids: Set<Long>) {}
    fun clipClear() {}
    fun pasteClip(item: ClipItem) {}
    /** Several clipboard items pasted one after the other (the picked ones). */
    fun pasteClips(items: List<ClipItem>) {}
    /** A long press on a suggestion: it turns into the "never suggest again" button. */
    fun slotLong(i: Int) {}
    /** A stronger buzz for a long press on a suggestion, so the hold is felt before the word changes. */
    fun longFeedback() {}
    fun banSlot(i: Int) {}
    /** The held suggestion is kept as a right word of the person's dictionary (never corrected, never blocked). */
    fun keepSlot(i: Int) {}
    /** Deletes the word before the cursor (the held delete key, after the first letters). */
    fun deleteWord() {}
    /** Voice typing of the device (the Google voice input). */
    fun voice()
    /** A key held down ([down]) or let go of: the gamepad panel's buttons and sticks, real key codes so a game reads them like a controller or keyboard. */
    fun padKey(code: Int, down: Boolean) {}
}

/** Does nothing: the preview in the settings. */
object NoKbActions : KbActions {
    override fun type(s: String) {}
    override fun backspace() {}
    override fun enter() {}
    override fun space() {}
    override fun shift() {}
    override fun page(p: Int) {}
    override fun emojiPanel() {}
    override fun lang() {}
    override fun slot(i: Int) {}
    override fun arrow(code: Int) {}
    override fun edit(id: String) {}
    override fun moveCursor(delta: Int) {}
    override fun quickDeleteStart() {}
    override fun quickDelete(chars: Int) {}
    override fun quickDeleteEnd(apply: Boolean) {}
    override fun menu(id: String) {}
    override fun feedback() {}
    override fun emoji(e: String) {}
    override fun paste(s: String) {}
    override fun glide(letters: String) {}
    override fun extraKey(id: String) {}
    override fun hide() {}
    override fun voice() {}
}

/** The keyboard of the settings page: the panels open and close so a change of the menu or the keys can be seen at once. */
class PreviewKbActions(private val st: KbState) : KbActions by NoKbActions {
    override fun menu(id: String) { when (id) { "menu", "clip", "resize" -> st.panel = if (st.panel == id) "keys" else id; "back" -> st.panel = "keys"; "emoji" -> st.panel = "emoji" } }
    override fun emojiPanel() { st.panel = if (st.panel == "emoji") "keys" else "emoji" }
    override fun page(p: Int) { st.page = p; st.panel = "keys" }
    override fun shift() { st.shift = (st.shift + 1) % 3 }
}
