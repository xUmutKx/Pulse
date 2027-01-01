package com.umutk.pulse.extras.keyboard

import androidx.core.content.ContextCompat
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.SystemClock
import android.text.InputType
import android.view.HapticFeedbackConstants
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.umutk.pulse.features.StandByOwner
import kotlinx.coroutines.CoroutineScope
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * The Pulse keyboard. It types into the field with a composing word (so a typo can be corrected when the word ends and the correction taken back with backspace),
 * keeps the suggestions of the bar up to date, and lets the settings page (KeyboardSettings) change how it looks and behaves.
 */
class PulseKeyboardService : InputMethodService(), KbActions {
    private val videoPlaybackReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            KeyboardPrefs.videoPlaying = intent.getBooleanExtra("active", false)
        }
    }
    private val st = KbState()
    private var owner: StandByOwner? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null

    private val word = StringBuilder()
    /** The text before the open word, read with every key, for the neural model. */
    @Volatile private var lmCtx = ""
    /** The last word a held delete key took away, and when: the next word typed in its place teaches that it was a slip. */
    private var deletedWord: String? = null
    private var deletedAt = 0L
    private fun slipDistance(a: String, b: String): Int {
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (j in 0..b.length) d[0][j] = j
        for (i in 1..a.length) for (j in 1..b.length) d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
        return d[a.length][b.length]
    }
    private fun learnFromDelete(typed: String) {
        val gone = deletedWord ?: return
        deletedWord = null
        if (SystemClock.uptimeMillis() - deletedAt > 30_000L || !KeyboardPrefs.learn || st.plain || st.incognito) return
        val now = typed.lowercase(lang.locale)
        if (now == gone || now.length < 3) return
        if (slipDistance(gone, now) <= maxOf(2, now.length / 3)) KeyboardDictionary.learnTypo(this, gone, now)
    }

    /** The last key was a sentence end (full stop behind a known word, ! or ?): the next letter gets a space and a capital. */
    private var dotEnd = false
    private var prevWord: String? = null
    private var prevWord2: String? = null
    @Volatile private var lastTc: Pair<String, KeyboardDictionary.TouchCtx?>? = null   // the touches of the word being typed
    private val touchPts = ArrayList<androidx.compose.ui.geometry.Offset?>()
    private var emailField = false
    private var nameField = false
    /** An address bar (Chrome's is one): search words get suggestions and corrections, an address (dots, slashes) is left alone. */
    private var uriField = false
    private fun withWord(before: String): String {
        if (word.isEmpty() || before.endsWith(word)) return before
        var k = minOf(word.length - 1, before.length)
        while (k > 0 && !before.endsWith(word.substring(0, k))) k--
        return before.dropLast(k) + word
    }
    private fun urlNow(): Boolean {
        // (the text before the cursor already holds the open word: adding it again made "GünaydınGünaydın", whose "nG" looked like code, so a capitalised first word of a message got no suggestions at all)
        val before = currentInputConnection?.getTextBeforeCursor(60, 0)?.toString().orEmpty()
        // a web page answers a keystroke late: its text may hold only the start of the open word ("Merhab" for "Merhaba"); that start is laid over the word, not added to it
        // ("MerhabMerhaba" had "bM" in it, which looked like code, so web boxes now and then lost every suggestion)
        val b = withWord(before)
        if (!uriField) return linkOrCode(b.takeLastWhile { !it.isWhitespace() })
        return b.any { it == '.' || it == '/' || it == ':' || it == '@' } && !b.contains(' ')
    }

    // what is being typed is a link, a file name, a handle or a bit of code: nothing in it is mended, split or suggested, in any field
    private val reDomain = Regex("^[\\p{L}\\d_-]{2,}(\\.[\\p{L}\\d_-]{2,})+")
    private val reCodeBits = Regex("[\\p{L}\\d]_[\\p{L}\\d]|[\\p{L}\\d]/[\\p{L}\\d]|\\p{Ll}\\p{Lu}|[\\p{L}\\d][=(\\[{<>\\\\]|\\p{L}\\d|\\d\\p{L}")
    private fun linkOrCode(token: String): Boolean {
        // the sentence's own marks at the end ("see example.com.") are not part of it
        val t = token.trimEnd('.', ',', '!', '?', ';', ':')
        if (t.length < 3) return false
        return t.contains("://") || t.startsWith("www.", true) || t.startsWith("@") || t.startsWith("#") || t.startsWith("$") || t.startsWith("--") ||
            reDomain.containsMatchIn(t) || reCodeBits.containsMatchIn(t)
    }
    private var noAuto = false
    // the last text copied: the right slot of the bar offers it for two pastes
    private var quickClip: String? = null
    /** Words corrected in the last minutes (what was typed, when): typed again, they are learned instead of corrected twice. */
    private val recentFixed = LinkedHashMap<String, Long>()
    /** What each of those words became. */
    private val recentTo = HashMap<String, String>()
    /** The person means [lw]: it was mended a moment ago, the mended word was taken out again, and the same letters were typed once more. The mended word still
     *  standing there says the opposite: the same slip was made twice, and is mended twice (it used to be learned as a word, and nothing mended it from then on). */
    private fun means(lw: String): Boolean {
        val at = recentFixed[lw] ?: return false
        if (SystemClock.uptimeMillis() - at > 60_000L) return false
        val to = recentTo[lw] ?: return false
        val before = currentInputConnection?.getTextBeforeCursor(200, 0)?.toString() ?: return false
        return before.length > lw.length && !before.contains(to, true)
    }
    /** The rhythm of the word being typed (WM Keyboard's KeystrokeTiming): slow, careful letters are a word meant as it is. */
    private val rhythm = KeystrokeTiming()

    /**
     * WM Keyboard's adaptive confidence, simply: corrections made and corrections undone are counted (halved past 200, so old habits fade);
     * when more than one in ten is undone, the hybrid correction makes only one-letter fixes until the rate falls again.
     */
    private fun hybridCount(made: Boolean) {
        val sp = getSharedPreferences("pulse_kb_hybrid", MODE_PRIVATE)
        var m = sp.getInt("made2", 0); var u = sp.getInt("undone2", 0)
        if (made) m++ else u++
        if (m > 200) { m /= 2; u /= 2 }
        sp.edit().putInt("made2", m).putInt("undone2", u).apply()
    }
    private fun hybridStrict(): Boolean { val sp = getSharedPreferences("pulse_kb_hybrid", MODE_PRIVATE); val m = sp.getInt("made2", 0); return m >= 40 && sp.getInt("undone2", 0) * 3 > m }
    private fun editDistance(a: String, b: String): Int {
        val d = IntArray(b.length + 1) { it }
        for (i in 1..a.length) { var prev = d[0]; d[0] = i; for (j in 1..b.length) { val tmp = d[j]; d[j] = minOf(d[j] + 1, d[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1); prev = tmp } }
        return d[b.length]
    }
    private var clipRetry = false
    private var quickAt = 0L
    private var quickLeft = 0
    private var quickPinned = false
    /** When the copied text leaves the bar: a minute after the copy, whether the keyboard is up or away ([quickAt] counts the screen-off time too). 0 = not counting. */
    private var quickDeadline = 0L
    private var kbUp = false
    // the copied text leaves the bar after its minute even when nothing is typed: the bar is refreshed then (it only refreshed on a key before)
    private val quickExpiry = android.os.Handler(android.os.Looper.getMainLooper())
    private val quickExpire = Runnable { if (quickClip != null && !quickPinned && quickDeadline > 0L && SystemClock.uptimeMillis() >= quickDeadline) { quickClip = null; quickDeadline = 0L; updateSuggestions() } }
    private fun armQuick() { quickExpiry.removeCallbacks(quickExpire); val left = (60_000L - (SystemClock.elapsedRealtime() - quickAt)).coerceAtLeast(1L); quickDeadline = SystemClock.uptimeMillis() + left; quickExpiry.postDelayed(quickExpire, left + 50L) }
    private var lastEmail: String? = null
    private class Correction(val original: String, val corrected: String, val sep: String)
    private var lastCorrection: Correction? = null
    /**
     * A suggestion the person tapped for a typo ([original]), which they may still be correcting: a pick that was wrong is replaced by a nearer word, then by the right one.
     * The typo means the last word of that chain, and the picks on the way were not right for it.
     */
    private class Pick(val original: String, val chosen: String, val at: Long)
    private var pick: Pick? = null

    /** [from], a word that came from a tapped suggestion, was just replaced by [to]: the first typo of the chain means [to] now, and [from] is no answer to it. */
    private fun learnChain(from: String, to: String) {
        val pk = pick ?: return
        if (pk.chosen != from || SystemClock.uptimeMillis() - pk.at > 60_000L || pk.original == to || to.length < 3) return
        if (!KeyboardPrefs.learn || st.plain || st.incognito) return
        KeyboardDictionary.reject(this, pk.original, from)
        KeyboardDictionary.learnTypo(this, pk.original, to, force = true)
    }
    // the space that came by itself behind a comma: Backspace takes it away with the comma
    private var commaSpace = false
    /** The word as it stood before the user started deleting letters of it: if the corrected form ends as a real word, the first form was a typo. */
    private var peak: String? = null
    // a letter was typed right behind "word." with no space: the space and a capital are put in when the word ends, unless it is an address
    private var dotFix = false
    // ---- links typed before: their first part ("pulse" of pulse.app) is never taken for a sentence end, so no space follows its dot ----
    private var linkStemCache: Set<String>? = null
    private fun linkStems(): Set<String> = linkStemCache ?: (getSharedPreferences("pulse_kb_links", MODE_PRIVATE).getString("stems", "").orEmpty()
        .split('\n').filter { it.isNotBlank() }.toSet()).also { linkStemCache = it }

    /** The word just ended is a link (a.b, with a known ending, or with ://): its first part is kept (not in incognito or passwords). */
    private fun learnLink(c: android.view.inputmethod.InputConnection) {
        if (st.incognito || passwordField || !KeyboardPrefs.learn) return
        val bt = c.getTextBeforeCursor(120, 0)?.toString().orEmpty()
        val tok = withWord(bt).takeLastWhile { !it.isWhitespace() }.trimEnd('.', ',', ')', '!', '?')
        val host = tok.substringAfter("://").removePrefix("www.").substringBefore('/')
        if (!Regex("^[a-zA-Z0-9-]{2,40}(\\.[a-zA-Z0-9-]{1,40})*\\.[a-zA-Z]{2,12}$").matches(host) || host.contains("..")) return
        val stem = host.substringBefore('.').lowercase()
        if (stem.length < 3 || stem in linkStems()) return
        val all = (listOf(stem) + linkStems()).take(300)
        getSharedPreferences("pulse_kb_links", MODE_PRIVATE).edit().putString("stems", all.joinToString("\n")).apply()
        linkStemCache = all.toSet()
    }

    private val siteNames = setOf("google", "youtube", "facebook", "instagram", "twitter", "github", "gmail", "wikipedia", "amazon", "netflix", "whatsapp", "reddit", "linkedin", "yahoo", "bing", "spotify", "twitch", "tiktok", "pinterest", "microsoft", "apple", "discord", "telegram", "hepsiburada", "trendyol", "sahibinden", "yemeksepeti", "ciceksepeti", "gittigidiyor", "mynet", "hurriyet", "milliyet", "sabah", "haberturk", "sozcu", "cnn", "bbc", "ebay", "paypal", "dropbox", "medium", "stackoverflow", "gitlab", "openai", "anthropic", "claude", "chatgpt", "yandex", "outlook", "hotmail", "icloud", "zoom", "steam", "epicgames", "roblox", "minecraft", "xbox", "playstation", "nintendo", "samsung", "huawei", "xiaomi", "turkcell", "vodafone", "turktelekom", "ptt", "edevlet", "meb", "osym", "ais", "ziraat", "isbank", "garanti", "akbank", "yapikredi", "enpara", "papara", "booking", "airbnb", "tripadvisor", "uber", "getir", "n11")
    private val tlds = setOf("com", "net", "org", "edu", "gov", "io", "co", "me", "app", "dev", "info", "biz", "tr", "uk", "de", "fr", "es", "it", "ru", "us", "tv", "xyz", "online", "site", "tech", "store", "ai", "gg", "ly", "to", "cc", "eu", "nl", "pl", "jp", "cn", "br", "in", "au", "ca", "ch", "se", "no", "fi", "dk", "gen", "web", "html", "php", "py", "kt", "js", "ts", "txt", "md", "json", "xml", "css", "java", "cpp", "sh", "yml", "csv", "pdf", "png", "jpg", "zip", "apk", "exe", "mp3", "mp4", "doc", "docx", "xls", "xlsx", "gz", "tar", "rs", "go", "rb", "sql", "log", "ini", "cfg", "bat", "svg", "gif", "webp", "ttf", "iso")
    private var corrAt = 0L
    private var selStart = 0
    private var selEnd = 0
    private var spaceTap = 0L
    private var lastWasSpace = false
    private var punctTyped = false
    private var slotWords = arrayOf("", "", "")
        // whichever source filled the bar, a blocked word never reaches it
        set(v) { field = if (v.none { hidden(it) }) v else Array(v.size) { if (hidden(v[it])) "" else v[it] } }
    /** [w] is blocked, or is two or more words of which one is. The word as typed stays (it is shown in quotes). */
    private fun hidden(w: String) = w.isNotEmpty() && w != word.toString() && (w[0].isLetter() || w[0] == '@') && KeyboardDictionary.anyBanned(w)
    /** The words of the last full look-up past the three of the bar, and the word they were for. */
    @Volatile private var moreOut: List<String> = emptyList()
    @Volatile private var moreFor: String? = null
    private var target: String? = null
    /** The typed word [target] was worked out for: a correction is only made when the word is still that one. */
    private var targetFor = ""
    private var anchor = 0
    private var lastGlide: String? = null
    private var glideAlts: List<String> = emptyList()
    private var clipboard: ClipboardManager? = null
    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener { takeClip(false) }
    /** The clip last taken (its time and text), so the check on opening does not take the same one twice. */
    private var lastClipSig = ""

    private fun clipSignature(clip: android.content.ClipData): String {
        val stamp = if (android.os.Build.VERSION.SDK_INT >= 26) clip.description.timestamp else 0L
        val item = clip.getItemAt(0)
        return "$stamp|" + (item.text?.toString()?.take(200) ?: item.uri?.toString().orEmpty())
    }

    /**
     * When the text copied last was copied, and when the picture or file waiting in the bar was made (the phone's clock, ms). The bar shows the newer of the two by these times,
     * not by which one the keyboard noticed last: a photo is found late (its file is finished after the shot, or the keyboard was away) and used to push out a text copied after it.
     */
    private var textWhen = 0L
    private var shotWhen = 0L

    /** When this clip was copied. The system's stamp is the phone's clock; a phone that counts from its start instead is turned into it. */
    private fun clipWhen(clip: android.content.ClipData): Long {
        val now = System.currentTimeMillis()
        val stamp = if (android.os.Build.VERSION.SDK_INT >= 26) clip.description.timestamp else 0L
        return when { stamp <= 0L -> now; stamp > 1_000_000_000_000L -> minOf(stamp, now); else -> minOf(now - SystemClock.elapsedRealtime() + stamp, now) }
    }

    /** May a picture or file made at [at] take the bar's slot: not when a text was copied after it. */
    private fun shotTakes(at: Long): Boolean { if (at < textWhen) return false; shotWhen = at; return true }

    /** Nothing but a text waits in the bar's slot any more. */
    private fun dropShot() {
        shotExpiry.removeCallbacks(shotExpire)
        shotItem = null; shotVideo = null; dropShotStack(); shotPinned = false
        st.shotVideo = false; st.shotVideoPath = ""; st.shotFile = ""; st.shotFileName = ""; st.shotExts = emptyList(); st.shotThumb = null
    }

    private var clipLooked = 0L

    /** Clipboard listeners are occasionally skipped by other apps; check the current clip when suggestions refresh. */
    private fun refreshClipboardIfChanged() {
        if (st.incognito || (st.plain && !st.terminal)) return   // (a terminal's keys are plain too, but it is no password box)
        val now = SystemClock.uptimeMillis()
        if (now - clipLooked < 1500L) return
        clipLooked = now
        // the copied text waits in the bar only while it is still what the clipboard holds: cleared (or emptied by another app), it goes from the bar too
        val clip = runCatching { clipboard?.primaryClip }.getOrNull()?.takeIf { it.itemCount > 0 }
            ?: run { if (quickClip != null && !quickPinned && runCatching { clipboard?.hasPrimaryClip() }.getOrNull() == false) { quickClip = null; quickDeadline = 0L }; return }
        if (clipSignature(clip) != lastClipSig) takeClip(false)
    }

    /**
     * The newest copy into the keyboard's clipboard and the bar. The system does not always tell the keyboard about a copy (Circle to Search, Google Lens and
     * some overlays copy while no field is open), so the clipboard is also looked at whenever the keyboard opens: a copy of the last minute that was missed is taken then.
     */
    private fun takeClip(onOpen: Boolean) {
        // everything copied is kept (a password field's copy and a sensitive one are not), texts and pictures
        val clip = runCatching { clipboard?.primaryClip }.getOrNull()?.takeIf { it.itemCount > 0 }
            // a very long copy can fail to come over at the first try: once more half a second later
            ?: run { if (!clipRetry) { clipRetry = true; android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ clipRetry = false; takeClip(onOpen) }, 500L) }; return }
        if (st.incognito || (st.plain && !st.terminal)) return   // (a terminal's keys are plain too, but it is no password box)
        val sensitive = android.os.Build.VERSION.SDK_INT >= 24 && clip.description.extras?.getBoolean("android.content.extra.IS_SENSITIVE") == true
        val stamp = if (android.os.Build.VERSION.SDK_INT >= 26) clip.description.timestamp else 0L
        // a one-time code copied by another app (Messages' "Copy code", a bank app, the system's code copy): it comes to the bar as a word, a tap types it;
        // it is not offered as a quick paste. A sensitive copy is offered too (it is never kept in the clipboard list)
        if (KeyboardPrefs.otpOn && clip.itemCount == 1 && clip.getItemAt(0).uri == null) {
            val code = KbOtp.copied(runCatching { clip.getItemAt(0).text?.toString() }.getOrNull().orEmpty(), clip.description.label?.toString().orEmpty())
            val sig0 = clipSignature(clip)
            // the same copy seen again: it is the code in the bar (or was just typed), not something to paste
            if (code != null && sig0 == lastClipSig && (KbOtp.fresh() == code || KbOtp.wasUsed(code))) { quickClip = null; quickDeadline = 0L; return }
            if (code != null && sig0 != lastClipSig) {
                lastClipSig = sig0
                val age = if (stamp != 0L) (android.os.SystemClock.elapsedRealtime() - stamp).coerceAtLeast(0L) else 0L
                KbOtp.take(code, System.currentTimeMillis() - age, "clip")
                if (KbOtp.fresh() == code) { quickClip = null; quickDeadline = 0L }
                // the code was copied after the picture in the bar: the picture makes room for it
                val at = clipWhen(clip); textWhen = maxOf(textWhen, at); if (at >= shotWhen) dropShot()
                if (!sensitive) scope.launch(Dispatchers.IO) { runCatching { ClipStore.addText(this@PulseKeyboardService, code) }.getOrNull()?.let { l -> withContext(Dispatchers.Main) { st.clipItems = l } } }
                updateSuggestions(); return
            }
        }
        if (sensitive) return
        val sig = clipSignature(clip)
        if (sig == lastClipSig) return
        // a copy the keyboard had not seen yet comes to the bar at once (a phone that gives no time stamp, or a copy made a few minutes before the keyboard came up, used to go to the list only)
        if (onOpen && stamp != 0L && android.os.SystemClock.elapsedRealtime() - stamp > 60_000) {
            lastClipSig = sig
            // an older copy the system never told the keyboard about still goes into the clipboard list (not the bar), unless it is there already
            val old = clip.getItemAt(0).takeIf { it.uri == null }?.text?.toString()?.trim().orEmpty()
            if (old.isNotEmpty()) scope.launch(Dispatchers.IO) {
                if (ClipStore.load(this@PulseKeyboardService).none { it.image == null && ClipStore.sameText(it.text, old) }) {
                    val l = ClipStore.addText(this@PulseKeyboardService, old)
                    withContext(Dispatchers.Main) { st.clipItems = l }
                }
            }
            return
        }
        lastClipSig = sig
        // several things copied at once (photos, files picked together in the gallery or Files): every one goes into the clipboard, and the bar holds them as one stack
        val uris = (0 until clip.itemCount).mapNotNull { runCatching { clip.getItemAt(it).uri }.getOrNull() }.distinct()
        if (uris.size > 1) { takeMany(clip, uris); return }
        val item = clip.getItemAt(0)
        val uri = item.uri
        val copiedAt = clipWhen(clip)
        // an e-mail address that was copied is remembered, so its first letters offer it in any field
        runCatching {
            val copied = item.text?.toString()?.trim().orEmpty()
            if (copied.length in 6..80 && emailRe.matches(copied)) {
                val low = copied.lowercase()
                getSharedPreferences("pulse_kb_emails", MODE_PRIVATE).let { sp -> sp.edit().putString("list", (listOf(low) + emailsSaved().filter { it != low }).take(8).joinToString("\n")).apply() }
            }
        }
        // the type of what the address points to: a gallery's copy can say only "text/uri-list" (or a plain address) for a video or a picture
        val uriType = if (uri != null) runCatching { contentResolver.getType(uri) }.getOrNull().orEmpty() else ""
        if (uri != null && (uriType.startsWith("video/") || (clip.description.hasMimeType("video/*") && !clip.description.hasMimeType("image/*")))) {
            // a copied video waits in the bar's right slot like a downloaded one (its picture with the play mark), from a copy in the app's cache
            val mime = uriType.ifEmpty { clip.description.getMimeType(0) ?: "video/mp4" }
            scope.launch(Dispatchers.IO) {
                // kept in the clipboard list too (it was offered in the bar only, and gone after a minute)
                val kept = runCatching { ClipStore.addFile(this@PulseKeyboardService, uri, uriType.ifEmpty { mime }) }.getOrNull()
                kept?.let { k -> withContext(Dispatchers.Main) { st.clipItems = k.first } }
                val f = kept?.second?.image?.let { java.io.File(it) }?.takeIf { it.isFile && it.length() > 0 } ?: runCatching {
                    val name = contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "video.mp4"
                    val dir = java.io.File(cacheDir, "clipvideo").apply { deleteRecursively(); mkdirs() }
                    java.io.File(dir, name.replace(Regex("[\\\\/:*?\"<>|]"), "_")).also { out -> contentResolver.openInputStream(uri)?.use { ins -> out.outputStream().use { ins.copyTo(it) } } }
                }.getOrNull()?.takeIf { it.isFile && it.length() > 0 }
                val thumb = f?.let { vf -> runCatching {
                    val r = android.media.MediaMetadataRetriever()
                    try { r.setDataSource(vf.path); r.getFrameAtTime(0)?.let { b -> android.graphics.Bitmap.createScaledBitmap(b, 240, maxOf(1, 240 * b.height / maxOf(1, b.width)), true).asImageBitmap() } } finally { runCatching { r.release() } }
                }.getOrNull() }
                if (f != null) withContext(Dispatchers.Main) {
                    if (!shotTakes(copiedAt)) return@withContext
                    quickClip = null; shotItem = null; shotGroup = emptyList(); st.shotCount = 0; st.shotThumbs = emptyList(); shotVideo = f; shotVideoMime = mime
                    shotAt = SystemClock.elapsedRealtime(); shotPinned = false; st.quickPinned = false
                    st.shotThumb = thumb; st.shotVideo = true; st.shotVideoPath = f.path; st.shotFile = ""; st.shotExts = emptyList(); st.shotFileName = ""
                    shotExpiry.removeCallbacks(shotExpire); shotExpiry.postDelayed(shotExpire, 60_000L)
                    updateSuggestions()
                }
            }
        } else if (uri != null && (clip.description.hasMimeType("image/*") || uriType.startsWith("image/"))) {
            scope.launch(Dispatchers.IO) {
                val l = ClipStore.addImage(this@PulseKeyboardService, uri)
                // a screenshot or a picture just copied takes the bar's right slot from an older copied text (a phone that puts its screenshot on the clipboard showed the old text)
                val thumb = l.firstOrNull { it.src == uri.toString() && it.image != null }?.image?.let { p -> KbThumbs.load(p, 240) }
                    ?: runCatching { contentResolver.openInputStream(uri)?.use { ins -> android.graphics.BitmapFactory.decodeStream(ins, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = 8 })?.asImageBitmap() } }.getOrNull()
                withContext(Dispatchers.Main) {
                    st.clipItems = l
                    val newest = l.firstOrNull { it.src == uri.toString() && it.image != null }
                    val pic = thumb ?: newest?.image?.let { p -> withContext(Dispatchers.IO) { slotPicture(java.io.File(p), -1L) } }
                    if (newest != null && shotTakes(copiedAt)) {
                        quickClip = null; shotVideo = null; st.shotVideo = false; st.shotFile = ""; st.shotExts = emptyList(); shotItem = newest; dropShotStack()
                        st.shotVideoPath = ""; st.shotFileName = ""
                        shotAt = SystemClock.elapsedRealtime(); shotPinned = false; st.quickPinned = false; st.shotThumb = pic
                        shotExpiry.removeCallbacks(shotExpire); shotExpiry.postDelayed(shotExpire, 15_000L)
                        updateSuggestions()
                    }
                }
            }
        } else if (uri != null && (!clip.description.hasMimeType("text/*") || (uriType.isNotEmpty() && !uriType.startsWith("text/")))) {
            // a copied file (music, video, an APK, a document): it waits in the bar's right slot to be pasted into a chat, from a copy in the app's cache (not saved anywhere else)
            val mime = clip.description.getMimeType(0) ?: "application/octet-stream"
            scope.launch(Dispatchers.IO) {
                // kept in the clipboard list too (a zip, an APK, a document: it was offered in the bar only, and gone after a minute)
                val kept = runCatching { ClipStore.addFile(this@PulseKeyboardService, uri, uriType.ifEmpty { mime }) }.getOrNull()
                kept?.let { k -> withContext(Dispatchers.Main) { st.clipItems = k.first } }
                val f = kept?.second?.image?.let { java.io.File(it) }?.takeIf { it.isFile && it.length() > 0 } ?: runCatching {
                    val name = contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "file"
                    val dir = java.io.File(cacheDir, "clipfile").apply { deleteRecursively(); mkdirs() }
                    java.io.File(dir, name.replace(Regex("[\\\\/:*?\"<>|]"), "_")).also { out -> contentResolver.openInputStream(uri)?.use { ins -> out.outputStream().use { ins.copyTo(it) } } }
                }.getOrNull()?.takeIf { it.isFile && it.length() > 0 }
                if (f != null) withContext(Dispatchers.Main) {
                    if (!shotTakes(copiedAt)) return@withContext
                    quickClip = null; shotItem = null; shotVideo = f; shotVideoMime = mime; dropShotStack()
                    shotAt = SystemClock.elapsedRealtime(); shotPinned = false; st.quickPinned = false
                    st.shotThumb = null; st.shotVideo = false; st.shotFile = f.extension.uppercase().take(4).ifEmpty { "FILE" }; st.shotFileName = f.name; st.shotExts = emptyList()
                    shotExpiry.removeCallbacks(shotExpire); shotExpiry.postDelayed(shotExpire, 60_000L)
                    updateSuggestions()
                }
            }
        } else {
            // a very long copy can come as a text file behind an address instead of inline: it is read from there (up to 2 MB)
            val t0 = (runCatching { item.coerceToText(this)?.toString() }.getOrNull()?.takeIf { uri == null || it != uri.toString() }
                ?: uri?.let { u -> runCatching { contentResolver.openInputStream(u)?.use { ins -> String(ins.readBytes().let { b -> if (b.size > 2_000_000) b.copyOf(2_000_000) else b }) } }.getOrNull() })?.trim()
            // a long copy used to skip the quick-paste slot entirely (nothing showed); it belongs there too, the bar label is cut short regardless of the length
            // the newest copy wins the slot: a copied text takes it from a screenshot that is still shown
            // a link copied with trackers (utm_…, fbclid, gclid, si, igshid …): the bar offers it clean, and the clipboard gets the clean one too
            // a copied picture whose text part is only a stand-in ("?", the object mark) is not a text: it is never offered as one (it showed as a "?")
            if (t0 != null && t0.trim().let { it.isEmpty() || it == "?" || it.all { ch -> ch == '\uFFFC' || ch == '?' } }) return
            val t = t0?.let { KbLinks.clean(it) }?.also { c -> if (c != t0) { lastClipSig = "clean|" + c.take(200); runCatching { clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("link", c)) } } } ?: t0
            if (!t.isNullOrEmpty()) { st.clipItems.firstOrNull { it.image == null && ClipStore.sameText(it.text, t) }.let { had -> st.clipItems = listOf(ClipItem(had?.id ?: -System.nanoTime(), t, null, System.currentTimeMillis(), had?.pinned == true, had?.src)) + st.clipItems.filter { it !== had } }
                textWhen = maxOf(textWhen, copiedAt)
                // a text older than the picture in the bar (the keyboard only now sees it) goes to the list alone
                if ((shotItem != null || shotVideo != null) && copiedAt < shotWhen) updateSuggestions()
                else { dropShot(); quickClip = t; quickAt = SystemClock.elapsedRealtime(); quickLeft = 1; quickPinned = false; st.quickPinned = false; armQuick(); updateSuggestions() }
                // the clipboard list is written off the main thread: a long copy (a page, a log) took seconds to save there, or failed, and the bar's quick paste never showed
                scope.launch(Dispatchers.IO) { runCatching { ClipStore.addText(this@PulseKeyboardService, t) }.getOrNull()?.let { l -> withContext(Dispatchers.Main) { st.clipItems = l } } }
                if (t.length <= 600) st.clips = (listOf(t) + st.clips.filter { it != t }).take(20)
                // several texts copied at once (messages picked together): the others go into the clipboard list too
                if (clip.itemCount > 1) {
                    val more = (1 until clip.itemCount).mapNotNull { i -> runCatching { clip.getItemAt(i).coerceToText(this)?.toString()?.trim() }.getOrNull()?.takeIf { it.isNotEmpty() && it != "?" } }
                    if (more.isNotEmpty()) scope.launch(Dispatchers.IO) { var l: List<ClipItem>? = null; more.asReversed().forEach { m -> l = runCatching { ClipStore.addText(this@PulseKeyboardService, m) }.getOrNull() ?: l }; l?.let { r -> withContext(Dispatchers.Main) { st.clipItems = r } } }
                } }
        }
    }

    /**
     * Several photos or files copied at once: each is kept in the clipboard list (a picture as a picture, anything else as a file under its own name),
     * and the bar's right slot holds them as one stack, so one tap pastes them all.
     */
    private fun takeMany(clip: android.content.ClipData, uris: List<android.net.Uri>) {
        scope.launch(Dispatchers.IO) {
            var l: List<ClipItem>? = null
            val kept = ArrayList<Pair<java.io.File, String>>()
            for ((n, u) in uris.take(30).withIndex()) {
                val type = runCatching { contentResolver.getType(u) }.getOrNull().orEmpty().ifEmpty { runCatching { clip.description.getMimeType(minOf(n, clip.description.mimeTypeCount - 1)) }.getOrNull().orEmpty() }
                runCatching {
                    if (type.startsWith("image/")) {
                        val r = ClipStore.addImage(this@PulseKeyboardService, u); l = r
                        r.firstOrNull { it.src == u.toString() && it.image != null }?.image?.let { kept += java.io.File(it) to (java.net.URLConnection.guessContentTypeFromName(it) ?: "image/jpeg") }
                    } else {
                        val (r, added) = ClipStore.addFile(this@PulseKeyboardService, u, type.ifEmpty { "application/octet-stream" }); l = r
                        added?.image?.let { p -> kept += java.io.File(p) to (added.mime ?: "application/octet-stream") }
                    }
                }
            }
            val files = kept.filter { it.first.isFile && it.first.length() > 0 }
            val first = files.firstOrNull()
            val thumb = first?.let { (f, m) -> if (m.startsWith("image/")) slotPicture(f, -1L) else KbThumbs.load(f.path, 240) }
            val more = files.drop(1).take(2).mapNotNull { (f, m) -> runCatching { if (m.startsWith("image/")) slotPicture(f, -1L) else KbThumbs.load(f.path, 240) }.getOrNull() }
            withContext(Dispatchers.Main) {
                l?.let { st.clipItems = it }
                if (first == null || !shotTakes(clipWhen(clip))) return@withContext
                quickClip = null; shotItem = null; shotVideo = first.first; shotVideoMime = first.second
                shotGroup = files.map { it.first }.take(12); st.shotCount = shotGroup.size; st.shotThumbs = more
                shotAt = SystemClock.elapsedRealtime(); shotPinned = false; st.quickPinned = false
                st.shotThumb = thumb; st.shotVideo = false; st.shotVideoPath = ""
                st.shotFile = if (thumb == null) first.first.extension.uppercase().take(4).ifEmpty { "FILE" } else ""; st.shotFileName = if (thumb == null) first.first.name else ""
                st.shotExts = if (thumb == null && files.size > 1) files.map { it.first.extension.uppercase().take(4).ifEmpty { "FILE" } } else emptyList()
                shotExpiry.removeCallbacks(shotExpire); shotExpiry.postDelayed(shotExpire, 60_000L)
                updateSuggestions()
            }
        }
    }

    override fun clipShortcut(id: Long) { st.clipNameFor = id; st.clipName = "" }
    override fun clipShortcutCancel() { st.clipName = null }
    override fun clipShortcutSave() {
        val name = st.clipName?.trim()?.lowercase(lang.locale).orEmpty()
        val item = st.clipItems.firstOrNull { it.id == st.clipNameFor }
        st.clipName = null
        if (name.isEmpty() || item == null || item.text.isBlank()) return
        KeyShortcuts.put(this, name, item.text)
        android.widget.Toast.makeText(this, com.umutk.pulse.tr("Shortcut saved: $name", "Kısayol kaydedildi: $name"), android.widget.Toast.LENGTH_SHORT).show()
    }
    /** The pin of the bar's right slot: the item shown there is pinned in the clipboard and stays in the bar until a newer copy comes. */
    override fun quickPin() {
        if (shotVideo != null) { shotPinned = true; st.quickPinned = true; return }
        val s = shotItem
        if (s != null) { shotPinned = true; st.clipItems = ClipStore.togglePin(this, s.id); st.quickPinned = true; return }
        val q = quickClip ?: return
        quickPinned = true
        val it = ClipStore.load(this).firstOrNull { it.image == null && ClipStore.sameText(it.text, q) }
        if (it != null && !it.pinned) st.clipItems = ClipStore.togglePin(this, it.id)
        st.quickPinned = true
    }
    override fun clipPin(id: Long) { st.clipItems = ClipStore.togglePin(this, id) }
    override fun clipDelete(ids: Set<Long>) {
        val gone = st.clipItems.filter { it.id in ids }
        st.clipItems = ClipStore.delete(this, ids)
        // an item deleted from the clipboard leaves the right slot of the bar at once
        if (shotItem?.id in ids) { shotItem = null; st.shotThumb = null }
        val q = quickClip
        if (q != null && gone.any { it.image == null && it.text == q }) quickClip = null
        updateSuggestions()
    }
    override fun clipClear() {
        val before = st.clipItems.filter { !it.pinned }
        st.clipItems = ClipStore.clear(this)
        if (shotItem != null && before.any { it.id == shotItem?.id }) { shotItem = null; st.shotThumb = null }
        val q = quickClip
        if (q != null && before.any { it.image == null && it.text == q }) quickClip = null
        updateSuggestions()
    }

    /** A kept item into the field: a text is typed, a picture is handed over as content when the field takes pictures. */
    override fun gif(f: java.io.File) { pasteVideo(f, "image/gif") }
    override fun sticker(f: java.io.File) { pasteVideo(f, java.net.URLConnection.guessContentTypeFromName(f.name) ?: "image/png") }

    override fun authPick(code: String) {
        currentInputConnection?.commitText(code, 1)
        st.panel = "keys"
        afterText()
    }

    /** Quick auth: the fingerprint first when the setting asks for it, then the codes of the accounts (computed now). */
    private fun openAuth(then: () -> Unit = { showAuth() }) {
        if (!KeyboardPrefs.authLock || android.os.Build.VERSION.SDK_INT < 28) { then(); return }
        val cancel = android.os.CancellationSignal()
        val prompt = android.hardware.biometrics.BiometricPrompt.Builder(this)
            .setTitle(com.umutk.pulse.tr("Quick auth", "Hızlı kimlik doğrulama"))
            .setDescription(com.umutk.pulse.tr("Confirm it is you to see the codes", "Kodları görmek için kimliğini doğrula"))
            .setNegativeButton(com.umutk.pulse.tr("Cancel", "İptal"), mainExecutor) { _, _ -> cancel.cancel() }
            .build()
        prompt.authenticate(cancel, mainExecutor, object : android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: android.hardware.biometrics.BiometricPrompt.AuthenticationResult) { then() }
        })
    }

    private fun showAuth() {
        refreshAuth()
        st.panel = "auth"
    }

    /** The codes of every account for the current time, with the period of each (a code changes when its period ends). */
    private fun refreshAuth() {
        val now = System.currentTimeMillis() / 1000L
        val accounts = runCatching { com.umutk.pulse.features.AuthStore.load(this) }.getOrDefault(emptyList())
        st.authCodes = accounts.map { a ->
            val name = if (a.issuer.isBlank()) a.name else "${a.issuer} · ${a.name}"
            name to runCatching { com.umutk.pulse.features.Totp.code(com.umutk.pulse.features.Totp.base32Decode(a.secret), now, a.digits, a.period, a.algo) }.getOrDefault("------")
        }
        st.authPeriods = accounts.map { it.period }
    }

    private var vaultShown: List<com.umutk.pulse.features.VItem> = emptyList()
    private fun showVault() {
        st.vaultQuery = ""
        refreshVault()
        st.panel = "vault"
    }
    /** The logins of the vault that fit the search; the ones that fit the app in front come first. */
    private fun refreshVault() {
        val pkg = currentInputEditorInfo?.packageName
        val fit = runCatching { com.umutk.pulse.features.VaultStore.matches(this, pkg, null).map { it.id }.toSet() }.getOrDefault(emptySet())
        val q = st.vaultQuery.trim().lowercase()
        val site = KbVault.pageItems(currentInputEditorInfo?.packageName).map { it.id }
        vaultShown = runCatching { com.umutk.pulse.features.VaultStore.all(this) }.getOrDefault(emptyList())
            .filter { it.type == 1 && (q.isEmpty() || it.name.lowercase().contains(q) || it.user.lowercase().contains(q) || it.uris.any { u -> u.lowercase().contains(q) }) }
            .sortedWith(compareBy<com.umutk.pulse.features.VItem>({ it.id !in site }, { it.id !in fit }, { -it.updated }))
        st.vaultRows = vaultShown.map { Triple(it.name.ifBlank { it.user }, it.user, it.id in fit || it.id in site) }
    }
    override fun vaultChip(i: Int) {
        val v = st.vaultChips.getOrNull(i) ?: return
        when (v.text) {
            null -> showVault()
            "" -> runCatching { startActivity(android.content.Intent(this, KbUnlockActivity::class.java).putExtra("list", v.sub.isEmpty() && KbVault.box(currentInputEditorInfo) != KbVault.CODE).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
            else -> {
                com.umutk.pulse.features.VaultStore.matches(this, currentInputEditorInfo?.packageName, null).plus(KbVault.pageItems(currentInputEditorInfo?.packageName)).firstOrNull { it.user == v.text || it.pass == v.text }?.let { KbVault.used(it.id) }
                fillField(v.text)
            }
        }
    }
    override fun vaultPick(i: Int, other: Boolean) {
        val item = vaultShown.getOrNull(i) ?: return
        KbVault.used(item.id)
        val text = if (passwordField != other) item.pass else item.user
        currentInputConnection?.commitText(text, 1)
        st.panel = "keys"; st.vaultQuery = ""
        afterText()
    }

    override fun authTick() { if (st.panel == "auth") refreshAuth() }

    /** A field that does not say it takes pictures may still accept the system's paste: the file goes on the phone's clipboard as an address and the field is asked to paste it. */
    private fun pasteViaClipboard(f: java.io.File, mime: String): Boolean = runCatching {
        val u = androidx.core.content.FileProvider.getUriForFile(this, "$packageName.files", f)
        clipboard?.setPrimaryClip(android.content.ClipData.newUri(contentResolver, f.name, u).also { lastClipSig = "paste|" + f.name })
        currentInputConnection?.performContextMenuAction(android.R.id.paste) == true
    }.getOrDefault(false)

    override fun pasteClips(items: List<ClipItem>) {
        if (items.isEmpty()) return
        scope.launch {
            items.forEachIndexed { i, it ->
                // texts one under the other; a picture or a file gets a moment, so the chat takes each one
                if (i > 0 && it.image == null && items[i - 1].image == null) currentInputConnection?.commitText("\n", 1)
                pasteClip(it)
                if (it.image != null && i < items.size - 1) delay(450)
            }
            st.panel = "keys"
        }
    }

    override fun pasteClip(item: ClipItem) {
        val c = currentInputConnection ?: return
        finishWord("", false)
        val path = item.image
        // a text goes in and is also the copied text again (the phone's clipboard), so it can be pasted from anywhere
        if (path == null) {
            c.commitText(item.text, 1); clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("", item.text))
            // the paste put the text on the phone's clipboard again: it is marked as seen and leaves the bar, so it is not offered a second time
            runCatching {
                val cp = clipboard?.primaryClip
                if (cp != null && cp.itemCount > 0) lastClipSig = "${if (android.os.Build.VERSION.SDK_INT >= 26) cp.description.timestamp else 0L}|" + (cp.getItemAt(0).text?.toString()?.take(200) ?: cp.getItemAt(0).uri?.toString().orEmpty())
            }
            quickClip = null; st.panel = "keys"; afterText(); updateSuggestions(); return
        }
        // a copied file (a zip, a document, a video): pasted as that file, into a field that takes it or through the phone's own paste
        if (item.isFile) { pasteVideo(java.io.File(path), item.mime ?: "application/octet-stream"); st.panel = "keys"; return }
        val info = currentInputEditorInfo
        val types = if (info != null) androidx.core.view.inputmethod.EditorInfoCompat.getContentMimeTypes(info) else emptyArray()
        val ok = types.any { it.startsWith("image/") || it == "*/*" }
        if (!ok) {
            if (pasteViaClipboard(java.io.File(path), "image/*")) { st.panel = "keys"; return }
            android.widget.Toast.makeText(this, com.umutk.pulse.tr("This field takes no pictures", "Bu alan resim kabul etmiyor"), android.widget.Toast.LENGTH_SHORT).show(); return
        }
        runCatching {
            val f0 = java.io.File(path)
            // a HEIC picture is sent as a JPEG unless the field takes HEIC itself
            val heicOk = types.any { it == "image/heic" || it == "image/heif" || it == "image/*" || it == "*/*" }
            val f = if (isHeic(f0, "") && !heicOk) heicToJpeg(f0) ?: f0 else f0
            val u = androidx.core.content.FileProvider.getUriForFile(this, "$packageName.files", f)
            val mime = if (isHeic(f, "")) "image/heic" else if (f.inputStream().use { it.read() } == 0x89) "image/png" else "image/jpeg"
            val content = androidx.core.view.inputmethod.InputContentInfoCompat(u, android.content.ClipDescription("clip", arrayOf(mime)), null)
            androidx.core.view.inputmethod.InputConnectionCompat.commitContent(c, info!!, content, androidx.core.view.inputmethod.InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION, null)
            st.panel = "keys"
        }
    }

    private val lang get() = KeyboardLayouts.lang(st.lang)
    private var seenPrimary = ""

    /** The word lists used together: the layout's own, then those of the other languages in use (a Turkish keyboard that also corrects English). */
    private fun dictCodes(code: String): List<String> {
        val all = (listOf(KeyboardLayouts.dict(code)) + KeyboardPrefs.langList().map { KeyboardLayouts.dict(it) }).distinct()
        // the language of the sentence under way goes first (see detectLang)
        val c = ctxLang
        return if (c != null && c in all) listOf(c) + all.filter { it != c } else all
    }

    /** The language of the sentence being written, from its last words; null when it is mixed or too short to tell (then every language of the keyboard counts alike). */
    @Volatile private var ctxLang: String? = null

    /**
     * One English word does not turn a Turkish sentence English: the words of the sentence so far vote, each word that belongs to exactly one of the keyboard's
     * languages counts for it, and a language leads only with at least two such words and twice the votes of the other. The word being typed is not counted.
     */
    private fun detectLang() {
        val langs = KeyboardPrefs.langList().map { KeyboardLayouts.dict(it) }.distinct()
        if (!KeyboardPrefs.autoLang || langs.size < 2) { ctxLang = null; return }
        val tb = currentInputConnection?.getTextBeforeCursor(140, 0)?.toString().orEmpty()
        val sentence = tb.takeLastWhile { it !in ".!?\n" }
        val ws = sentence.split(Regex("[^\\p{L}']+")).filter { it.length >= 3 }.let { if (word.isNotEmpty()) it.dropLast(1) else it }.takeLast(6)
        val votes = HashMap<String, Int>()
        ws.forEach { w -> val low = w.lowercase(lang.locale); val hits = langs.filter { KeyboardDictionary.isWord(it, low) }; if (hits.size == 1) votes[hits[0]] = (votes[hits[0]] ?: 0) + 1 }
        val sorted = votes.byValueDesc()
        val top = sorted.firstOrNull(); val second = sorted.getOrNull(1)?.value ?: 0
        ctxLang = if (top != null && top.value >= 2 && top.value >= 2 * second) top.key else null
    }

    companion object {
        // the several-slips step (multiFix): its reach, the list score its word needs, its lead over the next word, and the list score below which a fix gives way to it
        // reach far enough for two or three slips (a plain substitution costs ~1): the common-word floor (MULTI_MIN_SCORE)
        // and the clear-winner margin (MULTI_MARGIN) keep it from mending into the wrong word
        private const val MULTI_REACH = 2.2f
        private const val MULTI_REACH_LONG = 2.9f
        private const val MULTI_MIN_SCORE = 11f
        private const val MULTI_MARGIN = 2f
        private const val LIKE_MARGIN = 1.2f
        /** A word with several slips must still be this much alike to be put in unasked. */
        private const val MULTI_ALIKE = .7f
        private const val MULTI_OVER = 4f
        // spoken endings ("olcaz", "gelcem", "geliyom"): the list holds only the written ones, so such a word is meant, not a slip
        private val MULTI_SPOKEN = listOf("cam", "cem", "caz", "cez", "can", "cen", "cak", "cek", "çam", "çem", "çaz", "çez", "çan", "çen", "çak", "çek", "yom", "yon", "yoz", "yoruz")
        /** The keyboard running now, for the quick settings tile (null while none is). */
        @Volatile var live: PulseKeyboardService? = null
    }

    fun floatChanged() {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            applyFloatWindow()
            if (!KeyboardPrefs.floatNow) floatWasUp = isInputViewShown
            st.refreshInsets?.invoke()
            kbRoot?.requestLayout()
        }
    }

    /** The floating keyboard's tall window must not swallow touches outside its keys: the app behind stays usable. */
    private fun applyFloatWindow() {
        window.window?.let { w ->
            val f = android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            if (KeyboardPrefs.floatNow) w.addFlags(f) else w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL)
        }
    }

    // Works before unlock (as WM Keyboard does): until the first unlock the phone's own storage is locked, so the keyboard reads a copy of its settings kept in the
    // device storage; once unlocked it uses its normal data and refreshes that copy.
    private fun locked() = android.os.Build.VERSION.SDK_INT >= 24 && runCatching { !(getSystemService(Context.USER_SERVICE) as android.os.UserManager).isUserUnlocked }.getOrDefault(false)
    private val deCtx by lazy { if (android.os.Build.VERSION.SDK_INT >= 24) createDeviceProtectedStorageContext() else this }
    override fun getSharedPreferences(name: String?, mode: Int): android.content.SharedPreferences =
        if (locked()) deCtx.getSharedPreferences(name, mode) else super.getSharedPreferences(name, mode)
    override fun getFilesDir(): java.io.File = if (locked()) deCtx.filesDir else super.getFilesDir()
    private fun mirrorPrefs() {
        if (android.os.Build.VERSION.SDK_INT < 24 || locked()) return
        runCatching {
            for (name in listOf(KeyboardPrefs.FILE, "pulse_keyboard")) {
                val ed = deCtx.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
                for ((k, v) in super.getSharedPreferences(name, Context.MODE_PRIVATE).all) when (v) {
                    is Boolean -> ed.putBoolean(k, v); is Int -> ed.putInt(k, v); is Long -> ed.putLong(k, v); is Float -> ed.putFloat(k, v)
                    is String -> ed.putString(k, v); is Set<*> -> ed.putStringSet(k, v.map { it.toString() }.toSet())
                }
                ed.apply()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        // Pulse's autofill service found the logins of the page in front: the bar takes them
        KbVault.onPage = { quickExpiry.post { if (kbUp) runCatching { updateSuggestions() } } }
        // the keyboard is always there: a Wi-Fi with a sign-in page is noticed without the accessibility service too
        runCatching { com.umutk.pulse.features.PortalLogin.watch(this) }
        // root: Samsung's speech engine is made the phone's default (and given the microphone) without waiting for the first dictation
        if (com.umutk.pulse.BuildConfig.ROOT_ALLOWED) Thread { runCatching { SpeechEngines.order(applicationContext) } }.start()
        // a file tapped in the held stack's list goes into the field alone
        st.sendFile = { path -> java.io.File(path).takeIf { it.isFile }?.let { if (word.isNotEmpty()) finishWord("", false); pasteFiles(listOf(it)) } }
        // a one-time code that Pulse Messages (an app of its own) or Pulse received comes to the bar here too
        runCatching { androidx.core.content.ContextCompat.registerReceiver(this, KbOtp.receiver, android.content.IntentFilter(KbOtp.ACTION), KbOtp.PERM, null, androidx.core.content.ContextCompat.RECEIVER_EXPORTED) }
        CtsGuard.restore(this)
        // the person's own touch sound and key font, read once
        runCatching { KeyboardEffects.loadOwn(this); KbFont.load(this) }
        live = this
        mirrorPrefs()
        KeyboardPrefs.videoPlaying = KeyboardPrefs.readVideoPlayback(this)
        runCatching {
            ContextCompat.registerReceiver(
                this,
                videoPlaybackReceiver,
                android.content.IntentFilter(KeyboardPrefs.ACTION_VIDEO_PLAYBACK_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }
        // started before the unlock: at the unlock the learned words and the normal settings are read again
        if (locked()) runCatching {
            registerReceiver(object : android.content.BroadcastReceiver() {
                override fun onReceive(c: Context, i: Intent) {
                    runCatching { unregisterReceiver(this) }
                    KeyboardPrefs.loaded = false; KeyboardPrefs.load(this@PulseKeyboardService)
                    runCatching { KeyboardDictionary.reloadUser(this@PulseKeyboardService) }
                    mirrorPrefs()
                }
            }, android.content.IntentFilter(Intent.ACTION_USER_UNLOCKED))
        }
        runCatching { (getSystemService(Context.INPUT_SERVICE) as android.hardware.input.InputManager).registerInputDeviceListener(deviceListener, null) }
        KeyboardPrefs.load(this)
        KeyboardPrefs.floatSession = false
        owner = StandByOwner().also { it.start() }
        st.lang = KeyboardPrefs.langList().first()
        scope.launch(Dispatchers.IO) { runCatching { EmojiData.index(this@PulseKeyboardService) } }
        // the vault is read once off the main thread, so the first login box has its suggestions at once
        scope.launch(Dispatchers.IO) { runCatching { com.umutk.pulse.features.VaultStore.all(this@PulseKeyboardService) } }
        st.recents = getSharedPreferences("pulse_keyboard", Context.MODE_PRIVATE).getString("recents", "")?.let { r -> if ('\n' in r) r.split('\n') else r.split(' ') }?.filter { it.isNotEmpty() && !isArt(it) } ?: emptyList()
        scope.launch(Dispatchers.IO) {
            KeyboardPrefs.langList().forEach { code ->
                // a language without a word list fetches its own (when there is a connection)
                if (!KeyboardDictionary.hasList(this@PulseKeyboardService, code)) KeyboardDictionary.download(this@PulseKeyboardService, code)
                KeyboardDictionary.load(this@PulseKeyboardService, code)
                // the small bundled list is replaced once by the full one (inflected forms, names), when there is a connection
                runCatching { KeyboardDictionary.upgradeOnce(this@PulseKeyboardService, code) }
            }
            withContext(Dispatchers.Main) { updateSuggestions() }
        }
        st.clipItems = ClipStore.load(this, forceSourceCheck = true)
        clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.addPrimaryClipChangedListener(clipListener)
        // (the file observers are not set here: they are on only while the keyboard is on the screen, see startShotWatch)
    }

    /**
     * The observers of new pictures, videos, downloads and files (a screenshot, a camera photo or a file just made waits in the bar). They are on only while the keyboard is shown:
     * the keyboard service lives as long as it is the chosen keyboard, and an observer of every file of the phone woke it all day and all night (each change started a set of four looks).
     * When the keyboard opens, what is new is looked at once (onStartInputView), so nothing is missed.
     */
    private var shotWatching = false
    private fun startShotWatch() {
        if (shotWatching) return
        shotWatching = true
        runCatching { contentResolver.registerContentObserver(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, shotObserver) }
        runCatching { contentResolver.registerContentObserver(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true, shotObserver) }
        if (android.os.Build.VERSION.SDK_INT >= 29) runCatching { contentResolver.registerContentObserver(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, true, shotObserver) }
        // every other file made anywhere (a zip made in a folder of its own, a document) is looked at the same way
        runCatching { contentResolver.registerContentObserver(android.provider.MediaStore.Files.getContentUri("external"), true, shotObserver) }
    }
    private fun stopShotWatch() {
        if (!shotWatching) return
        shotWatching = false
        runCatching { contentResolver.unregisterContentObserver(shotObserver) }
    }

    // ---- a screenshot or a camera photo just taken waits in the right slot of the bar, to be pasted from there --------------------------------------------------
    private var shotItem: ClipItem? = null
    // a photo or screenshot waits 30 seconds in the bar, then it goes (the bar is refreshed then too)
    private val shotExpiry = android.os.Handler(android.os.Looper.getMainLooper())
    /** When the keyboard was last shown, and when a picture waiting in the bar was first seen there: it waits for the keyboard to come up (it used to go after a minute, seen or not), then stays 20 seconds. */
    private var kbOpenAt = 0L
    private var shotSeen = 0L
    /** How long, in seconds, a picture or a file waits for the keyboard to be opened. */
    private val WAITS = 900
    /** More than five that reached the phone within a few seconds (a zip unpacked, a folder copied): not things the person took or downloaded one by one. */
    private fun poured(ages: List<Long>): Boolean { val a = ages.sorted(); return (0..a.size - 6).any { a[it + 5] - a[it] <= 6 } }
    private fun shotLeftMs(): Long {
        val now = SystemClock.elapsedRealtime()
        if (isInputViewShown && shotSeen < shotAt) shotSeen = maxOf(shotAt, kbOpenAt)
        // not seen yet: it waits; seen: a minute in all, twenty seconds of them with the keyboard up
        if (shotSeen < shotAt) return WAITS * 1000L - (now - shotAt)
        val life = 60_000L - (now - shotSeen)
        return if (isInputViewShown) minOf(life, 20_000L - (now - maxOf(shotSeen, kbOpenAt))) else life
    }
    private val shotExpire: Runnable = Runnable {
        if ((shotItem != null || shotVideo != null) && !shotPinned) {
            val left = shotLeftMs()
            if (left > 500L) shotExpiry.postDelayed(shotExpire, left)
            else { shotItem = null; shotVideo = null; shotGroup = emptyList(); st.shotCount = 0; st.shotThumbs = emptyList(); st.shotVideo = false; st.shotFile = ""; st.shotExts = emptyList(); st.shotThumb = null; updateSuggestions() }
        }
    }
    /** a video just downloaded, waiting in the same slot (its picture with a play mark): it is not kept in the clipboard, it is pasted from where it is */
    private var shotVideo: java.io.File? = null
    /** The pictures of one kind taken together (the newest first): the chip of the bar is a stack and one tap sends them all. */
    private var shotGroup: List<java.io.File> = emptyList()
    private fun dropShotStack() { shotGroup = emptyList(); st.shotCount = 0; st.shotThumbs = emptyList() }
    private var shotVideoMime = "video/mp4"
    private val videosTaken = LinkedHashSet<Long>()
    private var shotPinned = false
    private var shotAt = 0L
    // the observer's calls come on a thread of their own: while thousands of files change (an archive unpacked, a copy), the keyboard's main thread
    // was handed every one of them and stopped answering touches ("InputMethod is not responding", issue 132)
    private val shotThread by lazy { android.os.HandlerThread("kb-shots").apply { start() } }
    private val shotObserver = object : android.database.ContentObserver(android.os.Handler(shotThread.looper)) {
        @Volatile private var lastAt = 0L
        // looked at four times, the first one quick (a downloaded file or a screenshot shows in the bar as soon as it is finished); a file that is still being written is taken by a later look
        // one look at a time: a change that comes while the looks of the last one are still going (a zip unpacked sends hundreds of them) starts them over instead of piling up another set, which had made the keyboard heavy
        private var job: kotlinx.coroutines.Job? = null
        override fun onChange(selfChange: Boolean) {
            // a storm of changes: at most one restart every 400 ms
            val now = android.os.SystemClock.uptimeMillis(); if (now - lastAt < 400 && job?.isActive == true) return; lastAt = now
            job?.cancel()
            job = scope.launch {
                // (a burst of changes, e.g. while the notification panel is open and apps write their files, is looked at once after it calms down)
                // the first look comes at once for every kind (a download that has just finished shows in the bar the moment it lands)
                delay(60)
                checkShot(); checkVideo(); checkFile()
                delay(250)
                refreshClipItems()
                checkShot(); checkVideo(); checkFile()
                delay(700); checkShot(); checkVideo(); checkFile()
                delay(2500); checkShot(); checkVideo(); checkFile()
                delay(5000); checkShot(); checkVideo(); checkFile()
            }
        }
    }

    private fun refreshClipItems() {
        scope.launch(Dispatchers.IO) {
            // the sources of the pictures are asked about at most every twenty seconds (each one is a query); the list is only handed over when it really changed,
            // so the keyboard is not drawn again for nothing at every change of a file somewhere on the phone
            val items = ClipStore.load(this@PulseKeyboardService)
            withContext(Dispatchers.Main) {
                if (items.size != st.clipItems.size || items.indices.any { items[it].id != st.clipItems[it].id || items[it].pinned != st.clipItems[it].pinned || items[it].time != st.clipItems[it].time }) st.clipItems = items
                val validGroup = shotGroup.filter { it.isFile && it.length() > 0L }
                if (validGroup.size != shotGroup.size) {
                    shotGroup = validGroup
                    st.shotCount = validGroup.size
                }
                val waitingFileGone = shotVideo?.let { !it.isFile || it.length() == 0L } == true
                if (waitingFileGone || shotItem?.let { shot -> items.none { it.id == shot.id } } == true) {
                    shotItem = null
                    if (waitingFileGone) {
                        shotVideo = null
                        shotGroup = emptyList()
                        st.shotCount = 0
                        st.shotVideo = false
                        st.shotFile = ""; st.shotExts = emptyList()
                    }
                    shotPinned = false
                    st.quickPinned = false
                    st.shotThumb = null
                    updateSuggestions()
                }
            }
        }
    }
    /** The pictures already taken in (their numbers in the phone's picture list), so none is taken twice and none is skipped when two come close together. */
    private val shotsTaken = LinkedHashSet<Long>()
    private val shotLock = kotlinx.coroutines.sync.Mutex()
    /** The files already offered in the bar (their path and size), kept across restarts: a file is offered once, never again after its minute has gone. */
    private val offered = LinkedHashSet<String>()
    private fun offerKey(path: String) = path + "|" + runCatching { java.io.File(path).length() }.getOrDefault(0L)
    @Synchronized private fun offeredBefore(path: String): Boolean {
        if (offered.isEmpty()) getSharedPreferences("pulse_kb_shots", MODE_PRIVATE).getString("offered", "").orEmpty().split('\n').filter { it.isNotEmpty() }.forEach { offered += it }
        return offerKey(path) in offered
    }
    @Synchronized private fun markOffered(path: String) {
        offeredBefore(path); offered += offerKey(path)
        while (offered.size > 300) offered.remove(offered.first())
        getSharedPreferences("pulse_kb_shots", MODE_PRIVATE).edit().putString("offered", offered.joinToString("\n")).apply()
    }

    /**
     * The new screenshots, camera photos and downloaded pictures: only those made in the last moments, each of them once. The newest waits in the right slot of the bar and is
     * pasted from where it is, like a video: nothing of it goes into the clipboard (its history stays for what the person copied).
     */
    /** Pictures and videos can be seen: with their own permission, or with the access to all files (which the list of pictures takes too; it was not asked about, and nobody with only that was offered a picture). */
    private fun maySee(perm: String) = checkSelfPermission(perm) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
        android.os.Build.VERSION.SDK_INT >= 30 && android.os.Environment.isExternalStorageManager()
    /** When a file reached its place on the phone: its own date can be the server's, the date of its entry cannot. */
    private fun landed(f: java.io.File) = runCatching { android.system.Os.stat(f.path).st_ctime }.getOrDefault(f.lastModified() / 1000)
    /** Pictures in Download and Pictures (and the folders in them) that the phone's list does not have yet; only folders something was put in within the last [secs] are opened. */
    private fun freshPictures(secs: Long): List<Triple<Long, Long, String>> {
        if (android.os.Build.VERSION.SDK_INT >= 30 && !android.os.Environment.isExternalStorageManager()) return emptyList()
        val now = System.currentTimeMillis() / 1000
        val tops = listOf(android.os.Environment.DIRECTORY_DOWNLOADS, android.os.Environment.DIRECTORY_PICTURES).map { android.os.Environment.getExternalStoragePublicDirectory(it) }
        return tops.flatMap { t -> listOf(t) + (t.listFiles { f -> f.isDirectory && !f.name.startsWith(".") }?.toList().orEmpty()) }
            .filter { now - it.lastModified() / 1000 <= secs }
            .flatMap { d -> d.listFiles { f -> f.extension.lowercase() in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "avif") && !f.name.startsWith(".") }?.toList().orEmpty() }
            .mapNotNull { f -> val a = now - landed(f); if (a in 0..secs && f.length() > 0) Triple(-(f.path.hashCode().toLong().and(0xffffffffL)) - 2, a, f.path) else null }
    }

    private suspend fun checkShot(fromStart: Boolean = false) {
        if (st.incognito) return
        val perm = if (android.os.Build.VERSION.SDK_INT >= 33) android.Manifest.permission.READ_MEDIA_IMAGES else android.Manifest.permission.READ_EXTERNAL_STORAGE
        if (!maySee(perm)) return
        if (!shotLock.tryLock()) return
        var newest: Triple<Long, Long, String>? = null
        val batchPaths = ArrayList<String>()
        val madeAt = java.util.concurrent.ConcurrentHashMap<Long, Long>()
        try {
            val sp = getSharedPreferences("pulse_kb_shots", MODE_PRIVATE)
            if (shotsTaken.isEmpty()) sp.getString("ids", "").orEmpty().split(',').mapNotNull { it.toLongOrNull() }.forEach { shotsTaken += it }
            val found = withContext(Dispatchers.IO) {
                runCatching {
                    val cols = arrayOf(android.provider.MediaStore.Images.Media._ID, android.provider.MediaStore.Images.Media.DISPLAY_NAME, android.provider.MediaStore.Images.Media.DATE_ADDED, android.provider.MediaStore.Images.Media.DATA, android.provider.MediaStore.Images.Media.DATE_TAKEN)
                    // a "LIMIT" in the sort order is refused from Android 11 on (the whole lookup threw and nothing was ever found): the limit goes in a Bundle
                    val q = android.os.Bundle().apply {
                        putStringArray(android.content.ContentResolver.QUERY_ARG_SORT_COLUMNS, arrayOf(android.provider.MediaStore.Images.Media.DATE_ADDED))
                        putInt(android.content.ContentResolver.QUERY_ARG_SORT_DIRECTION, android.content.ContentResolver.QUERY_SORT_DIRECTION_DESCENDING)
                        putInt(android.content.ContentResolver.QUERY_ARG_LIMIT, 8)
                    }
                    val out = ArrayList<Triple<Long, Long, String>>()
                    val plainIds = HashSet<Long>()
                    (if (android.os.Build.VERSION.SDK_INT >= 26) contentResolver.query(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cols, q, null)
                    else contentResolver.query(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cols, null, null, android.provider.MediaStore.Images.Media.DATE_ADDED + " DESC LIMIT 8"))?.use { c ->
                        while (c.moveToNext()) {
                            val name = c.getString(1).orEmpty(); val path = c.getString(3).orEmpty()
                            // the age is that of the picture itself, not of its entry in the gallery: an old photo that was moved, copied, restored or synced
                            // back gets a new "added" date and was offered as if it was just taken; the file's own date and the date it was taken count too
                            val nowS = System.currentTimeMillis() / 1000
                            val fileS = runCatching { java.io.File(path).lastModified() / 1000 }.getOrDefault(0L).takeIf { it > 0 }
                            val takenS = c.getLong(4).takeIf { it > 0 }?.div(1000)
                            val age = listOfNotNull(nowS - c.getLong(2), fileS?.let { nowS - it }, takenS?.let { nowS - it }).max()
                            // a screenshot by its name or folder in any spelling the phones use (Screenshot, Screen_shot, Ekran görüntüsü, Screen capture),
                            // or a photo just taken with the camera, HEIC too (the camera app finishes the file a little later)
                            val both = (name + "/" + path).lowercase(Locale.ROOT)
                            val shot = listOf("screenshot", "screen_shot", "screen shot", "screen-shot", "screencap", "screen_cap", "ekran g", "ekran_g", "ekrang", "capture", "smartselect", "scrnshot").any { it in both }
                            val cam = path.contains("/dcim/", true) || path.contains("/camera/", true)
                            // a picture just downloaded (the Download folder) is offered the same way
                            // (directly in the Download folder: what a zip is unpacked into is a folder of its own, those pictures are not offered)
                            // (also an app's own folder in it, Download/Telegram, Download/Pulse; and pictures saved into Pictures by an app: Pictures/Instagram, Pictures/Telegram)
                            val pl = path.lowercase(Locale.ROOT)
                            val dIdx = pl.indexOf("/download/")
                            val down = dIdx >= 0 || (pl.contains("/pictures/") && !shot) || (KeyboardPrefs.pasteAllFolders && !shot && !cam)
                            // a downloaded or saved file keeps the date the server or the sender gave it (often days old): it counts from when it reached the phone
                            val ageD = nowS - c.getLong(2)
                            // only what is new: a picture made in the last moments, never the older ones of the gallery
                            // (when the keyboard comes up, e.g. back from the camera or from the recent apps, a wider look: a photo made in the last quarter of an hour)
                            if (shot && age <= (if (fromStart) WAITS else 45) || cam && age <= (if (fromStart) WAITS else 30) || down && ageD <= (if (fromStart) WAITS else 60)) {
                                val a = if (down && !shot && !cam) ageD else age
                                out += Triple(c.getLong(0), a, path); madeAt[c.getLong(0)] = (nowS - a) * 1000 + 999
                                if (!shot && !cam && down) plainIds += c.getLong(0)
                            }
                        }
                    }
                    // several pictures made at once that are not screenshots (a zip unpacked, a folder copied in) are not a picture the person just took: none of them is offered
                    if (poured(out.filter { it.first in plainIds }.map { it.second })) out.removeAll { it.first in plainIds }
                    // a picture whose app has not told the phone's list of it yet is found in its folder
                    else { val known = out.mapTo(HashSet()) { it.third }; val more = runCatching { freshPictures(if (fromStart) WAITS.toLong() else 60L) }.getOrDefault(emptyList()).filter { it.third !in known }
                        if (!poured(more.map { it.second })) more.sortedBy { it.second }.take(8).forEach { out += it; madeAt[it.first] = System.currentTimeMillis() - it.second * 1000 + 999 } }
                    out
                }.getOrNull()
            }.orEmpty().filter { it.first !in shotsTaken && !offeredBefore(it.third) }
            if (found.isEmpty()) return
            // each is marked as seen; a file that cannot be read yet (still being written) is not, so the next look takes it
            for (t in found) {
                val f = java.io.File(t.third)
                if (!f.isFile || f.length() <= 0) continue
                shotsTaken += t.first
                markOffered(t.third)
                batchPaths += t.third
                if (newest == null || t.second < newest!!.second) newest = t
            }
            while (shotsTaken.size > 40) shotsTaken.remove(shotsTaken.first())
            sp.edit().putString("ids", shotsTaken.joinToString(",")).apply()
        } finally { shotLock.unlock() }
        val hit = newest ?: return
        if (hit.second > (if (fromStart) WAITS else 90)) return
        val file = java.io.File(hit.third)
        // pictures of the same kind taken together wait as one stack: one tap sends them all
        fun kind(p: String) = if (p.contains("/dcim/", true) || p.contains("/camera/", true)) 1 else if (p.contains("/download", true) || p.contains("/pictures/", true)) 2 else 0
        val same = batchPaths.filter { kind(it) == kind(hit.third) }.map { java.io.File(it) }.filter { it.isFile && it.length() > 0 }
        // only a screenshot is kept in the clipboard history too; a camera photo or a downloaded picture is offered in the bar for a moment and nothing more
        val isShot = (file.name + "/" + file.path).lowercase(Locale.ROOT).let { both -> listOf("screenshot", "screen_shot", "screen shot", "screen-shot", "screencap", "screen_cap", "ekran g", "ekran_g", "ekrang", "capture", "smartselect", "scrnshot").any { it in both } }
        // every screenshot of a burst goes into the clipboard (only the newest did, and the others reached the bar alone), each once the phone has finished writing it
        // (a copy taken half written could look the same as the next screenshot's and was merged into it)
        fun shotName(p: String) = p.lowercase(Locale.ROOT).let { both -> listOf("screenshot", "screen_shot", "screen shot", "screen-shot", "screencap", "screen_cap", "ekran g", "ekran_g", "ekrang", "capture", "smartselect", "scrnshot").any { it in both } }
        val shots = batchPaths.filter { shotName(it) }.map { java.io.File(it) }.ifEmpty { if (isShot) listOf(file) else emptyList() }
        if (!st.incognito && shots.isNotEmpty()) scope.launch(Dispatchers.IO) {
            var l: List<ClipItem>? = null
            for (f in shots.sortedBy { it.lastModified() }) runCatching { ClipStore.settle(f); if (f.isFile && f.length() > 0) l = ClipStore.addImage(this@PulseKeyboardService, android.net.Uri.fromFile(f)) }
            l?.let { r -> withContext(Dispatchers.Main) { st.clipItems = r } }
        }
        // a text copied after this picture was taken stays in the bar (the picture is in the clipboard list all the same)
        if (!shotTakes(madeAt[hit.first] ?: System.currentTimeMillis())) return
        // each newly detected batch replaces the previous one; an earlier screenshot is never carried into the new stack
        // pictures that come one by one (a run of screenshots, a few seconds apart) join the stack still waiting in the bar instead of replacing it
        val imgExt = setOf("png", "jpg", "jpeg", "webp", "gif", "heic", "heif")
        val prevStack = if (shotVideo != null && !st.shotVideo && st.shotFile.isEmpty() && (shotSeen < shotAt || SystemClock.elapsedRealtime() - shotAt < 60_000L))
            (if (shotGroup.isNotEmpty()) shotGroup else listOfNotNull(shotVideo)).filter { it.isFile && it.length() > 0 && it.extension.lowercase() in imgExt && kind(it.path) == kind(hit.third) } else emptyList()
        shotGroup = (listOf(file) + same + prevStack).distinctBy { it.path }.take(12)
        st.shotCount = shotGroup.size
        val mime = when (file.extension.lowercase()) { "png" -> "image/png"; "webp" -> "image/webp"; "gif" -> "image/gif"; "heic", "heif" -> "image/heic"; else -> "image/jpeg" }
        // the newest copy wins the slot: a screenshot takes it from a copied text
        quickClip = null; shotItem = null; shotVideo = file; shotVideoMime = mime; st.shotVideo = false; st.shotVideoPath = ""; st.shotFile = ""; st.shotExts = emptyList(); st.shotFileName = ""; shotAt = SystemClock.elapsedRealtime(); shotPinned = false; st.quickPinned = false
        val thumb = withContext(Dispatchers.IO) { slotPicture(file, hit.first) }
        // a text copied while the small picture was being made has taken the slot
        if (shotVideo != file) return
        st.shotThumb = thumb
        // the stack shows its pictures side by side (up to three, each a different one), not one picture repeated behind itself
        st.shotThumbs = if (shotGroup.size > 1) withContext(Dispatchers.IO) {
            shotGroup.filter { it.path != file.path }.take(2).mapNotNull { g -> runCatching { slotPicture(g, -1L) }.getOrNull() }
        } else emptyList()
        shotExpiry.removeCallbacks(shotExpire); shotExpiry.postDelayed(shotExpire, 15_000L)
        updateSuggestions()
    }

    /**
     * The small picture of a screenshot or photo for the bar. A file found the moment it is made can still be half written (the decoder gives nothing),
     * and HEIC is not read by the old decoder: it is tried again for a moment, then through the phone's own decoder and the gallery's thumbnail.
     * Only when all of that fails is there no picture (the slot then shows the clipboard mark).
     */
    private suspend fun slotPicture(file: java.io.File, mediaId: Long): androidx.compose.ui.graphics.ImageBitmap? {
        for (attempt in 0 until 6) {
            val b = runCatching {
                // decoded small (the longest side about 240 px): the bar shows it 38 dp high, a bigger picture only cost time and memory
                val bo = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeFile(file.path, bo)
                var ss = 1; while (maxOf(bo.outWidth, bo.outHeight) / (ss * 2) >= 240) ss *= 2
                val bmp = android.graphics.BitmapFactory.decodeFile(file.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = ss })
                    ?: if (android.os.Build.VERSION.SDK_INT >= 28) android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(file)) { d, info, _ ->
                        d.setTargetSampleSize(maxOf(1, maxOf(info.size.width, info.size.height) / 480)); d.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE } else null
                bmp ?: return@runCatching null
                // the camera stores a portrait photo sideways with an orientation tag: it is turned upright here
                val deg = when (android.media.ExifInterface(file.path).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) { 6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f }
                (if (deg == 0f) bmp else android.graphics.Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, android.graphics.Matrix().apply { postRotate(deg) }, true)).asImageBitmap()
            }.getOrNull()
            if (b != null) return b
            if (mediaId > 0 && android.os.Build.VERSION.SDK_INT >= 29) runCatching {
                contentResolver.loadThumbnail(android.content.ContentUris.withAppendedId(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, mediaId), android.util.Size(320, 320), null).asImageBitmap()
            }.getOrNull()?.let { return it }
            kotlinx.coroutines.delay(250L + attempt * 150L)
        }
        return null
    }

    /** A video that has just landed in the Download folder (finished in the last minute) goes to the right slot of the bar, as a picture with a play mark. */
    /** On opening: screenshots, and files and videos too (one downloaded while the keyboard was closed used to wait for the next change on the phone), again while a download is finishing. */
    private var openLook: kotlinx.coroutines.Job? = null
    private var secureLook: kotlinx.coroutines.Job? = null
    private fun lookOnOpen() {
        openLook?.cancel()
        openLook = scope.launch { runCatching { checkShot(fromStart = true) }; runCatching { checkVideo(WAITS) }; runCatching { checkFile(WAITS) }; delay(600); runCatching { checkVideo(WAITS) }; runCatching { checkFile(WAITS) }; delay(1800); runCatching { checkFile(WAITS) }
            // a photo just taken reaches the phone's picture list late (the camera finishes it after the shot, often more than a minute): looked at again every second and a half while the keyboard stays up
            repeat(40) { delay(1500); if (!isInputViewShown) return@launch; runCatching { checkShot(fromStart = true) }; runCatching { checkFile(60) } } }
        // Secure Folder's screenshots (root, a setting): looked at only when the keyboard comes up, never in the background (it costs a root call each time). A second look
        // a moment later catches one still being written when the keyboard opened; then nothing until the next time the keyboard comes up. A look under way is not cut short
        // (its copies would be marked as taken and never shown): the keyboard's two opening calls share it.
        if (KeyboardPrefs.secureShots && secureLook?.isActive != true) { secureLook = scope.launch {
            runCatching { checkSecureShot(fromStart = true) }
            delay(2500); if (isInputViewShown) runCatching { checkSecureShot(fromStart = true) } } }
    }

    /** The Secure Folder screenshots already offered (by their path), so each comes once. */
    private val secureTaken = LinkedHashSet<String>()
    /** The root view that sees /data/media (found once). */
    @Volatile private var secureMode = -1
    private val secureLock = kotlinx.coroutines.sync.Mutex()

    /**
     * Screenshots taken in Samsung's Secure Folder (another user of the phone, /data/media/150 and the like), read with root when the setting is on: the newest ones of the
     * last moments are copied into the keyboard's cache (only read, nothing on the phone is changed) and offered in the bar like any screenshot, and kept in the clipboard.
     */
    private suspend fun checkSecureShot(fromStart: Boolean = false) {
        if (st.incognito || !KeyboardPrefs.secureShots || !com.umutk.pulse.BuildConfig.ROOT_ALLOWED) return
        if (!secureLock.tryLock()) return
        val copies = ArrayList<Pair<java.io.File, Long>>()
        try {
            withContext(Dispatchers.IO) {
                runCatching {
                    val sh = com.umutk.pulse.Shell
                    if (sh.root == null) sh.detectRoot()
                    if (sh.root != true) return@runCatching
                    if (secureMode < 0) secureMode = sh.rootSee(listOf("/data/media"))?.first ?: return@runCatching
                    // every user but the main one (0): the newest four of each screenshot folder, with their age in seconds and their size
                    val cmd = "now=\$(date +%s); for d in /data/media/*/DCIM/Screenshots /data/media/*/Pictures/Screenshots; do case \"\$d\" in /data/media/0/*) continue;; esac; " +
                        "[ -d \"\$d\" ] || continue; ls -1t \"\$d\" 2>/dev/null | head -n 4 | while IFS= read -r f; do echo \"\$((now - \$(stat -c %Y \"\$d/\$f\"))) \$(stat -c %s \"\$d/\$f\") \$d/\$f\"; done; done"
                    val limit = if (fromStart) 180 else 45
                    val found = sh.runRoot(cmd, secureMode).lines().mapNotNull { l ->
                        val parts = l.trim().split(' ', limit = 3)
                        val age = parts.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
                        val size = parts.getOrNull(1)?.toLongOrNull() ?: return@mapNotNull null
                        val path = parts.getOrNull(2) ?: return@mapNotNull null
                        val name = path.substringAfterLast('/')
                        if (name.startsWith(".") || name.substringAfterLast('.').lowercase() !in setOf("png", "jpg", "jpeg", "webp")) return@mapNotNull null
                        Triple(age, size, path)
                    }.filter { it.first in 2..limit && it.second > 0 && it.third !in secureTaken }
                    if (found.isEmpty()) return@runCatching
                    val dir = java.io.File(cacheDir, "secureshots").apply { mkdirs() }
                    for ((age, size, path) in found.sortedBy { it.first }.take(12)) {
                        val user = path.removePrefix("/data/media/").substringBefore('/')
                        val out = java.io.File(dir, user + "_" + path.substringAfterLast('/'))
                        val ok = runCatching {
                            val p = ProcessBuilder(sh.rootArgs("cat '" + path.replace("'", "'\\''") + "'", secureMode)).start()
                            runCatching { p.outputStream.close() }
                            p.inputStream.use { ins -> out.outputStream().use { ins.copyTo(it) } }
                            p.waitFor() == 0 && out.length() == size
                        }.getOrDefault(false)
                        if (ok) { secureTaken += path; copies += out to age } else out.delete()
                    }
                    while (secureTaken.size > 60) secureTaken.remove(secureTaken.first())
                    // the cache keeps the last twenty copies
                    dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(20)?.forEach { it.delete() }
                }
            }
        } finally { secureLock.unlock() }
        if (copies.isEmpty()) return
        val files = copies.sortedBy { it.second }.map { it.first }
        val file = files.first()
        val mime = when (file.extension.lowercase()) { "png" -> "image/png"; "webp" -> "image/webp"; else -> "image/jpeg" }
        scope.launch(Dispatchers.IO) {
            var l: List<ClipItem>? = null
            for (f in files.asReversed()) runCatching { l = ClipStore.addImage(this@PulseKeyboardService, android.net.Uri.fromFile(f)) }
            l?.let { r -> withContext(Dispatchers.Main) { st.clipItems = r } }
        }
        if (!shotTakes(System.currentTimeMillis() - copies.minOf { it.second } * 1000)) return
        // the newest copy wins the slot, as for any screenshot; a burst waits as one stack
        quickClip = null; shotItem = null; shotVideo = file; shotVideoMime = mime; st.shotVideo = false; st.shotVideoPath = ""; st.shotFile = ""; st.shotExts = emptyList(); st.shotFileName = ""
        shotGroup = files.take(12); st.shotCount = shotGroup.size
        shotAt = SystemClock.elapsedRealtime(); shotPinned = false; st.quickPinned = false
        val thumb = withContext(Dispatchers.IO) { slotPicture(file, -1L) }
        if (shotVideo != file) return
        st.shotThumb = thumb
        st.shotThumbs = if (shotGroup.size > 1) withContext(Dispatchers.IO) { shotGroup.drop(1).take(2).mapNotNull { g -> runCatching { slotPicture(g, -1L) }.getOrNull() } } else emptyList()
        shotExpiry.removeCallbacks(shotExpire); shotExpiry.postDelayed(shotExpire, 15_000L)
        updateSuggestions()
    }
    @Volatile private var videoAt = 0L
    private suspend fun checkVideo(maxAge: Int = 60) {
        if (st.incognito) return
        val perm = if (android.os.Build.VERSION.SDK_INT >= 33) android.Manifest.permission.READ_MEDIA_VIDEO else android.Manifest.permission.READ_EXTERNAL_STORAGE
        if (!maySee(perm)) return
        val V = android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val hit = withContext(Dispatchers.IO) {
            runCatching {
                val cols = arrayOf(android.provider.MediaStore.Video.Media._ID, android.provider.MediaStore.Video.Media.DATA, android.provider.MediaStore.Video.Media.DATE_MODIFIED, android.provider.MediaStore.Video.Media.MIME_TYPE)
                val q = android.os.Bundle().apply {
                    putStringArray(android.content.ContentResolver.QUERY_ARG_SORT_COLUMNS, arrayOf(android.provider.MediaStore.Video.Media.DATE_MODIFIED))
                    putInt(android.content.ContentResolver.QUERY_ARG_SORT_DIRECTION, android.content.ContentResolver.QUERY_SORT_DIRECTION_DESCENDING)
                    putInt(android.content.ContentResolver.QUERY_ARG_LIMIT, 6)
                }
                var out: Triple<Long, String, String>? = null
                videoAt = 0L
                (if (android.os.Build.VERSION.SDK_INT >= 26) contentResolver.query(V, cols, q, null)
                else contentResolver.query(V, cols, null, null, android.provider.MediaStore.Video.Media.DATE_MODIFIED + " DESC LIMIT 4"))?.use { c ->
                    while (c.moveToNext() && out == null) {
                        val id = c.getLong(0); val path = c.getString(1).orEmpty()
                        // finished in the last minute (a download is written for a long time: its last change is when it was done), in a Download folder, not offered before
                        val age = System.currentTimeMillis() / 1000 - c.getLong(2)
                        if (id !in videosTaken && !offeredBefore(path) && age in 0..maxAge && (path.contains("/download", true) || path.contains("/dcim/", true) || path.contains("/camera/", true)) && java.io.File(path).length() > 0) { out = Triple(id, path, c.getString(3) ?: "video/mp4"); videoAt = c.getLong(2) * 1000 + 999 }
                    }
                }
                out
            }.getOrNull()
        } ?: return
        val (id, path, mime) = hit
        videosTaken += id; markOffered(path)
        while (videosTaken.size > 20) videosTaken.remove(videosTaken.first())
        val thumb = withContext(Dispatchers.IO) { runCatching {
            val uri = android.content.ContentUris.withAppendedId(V, id)
            @Suppress("DEPRECATION")
            val b = if (android.os.Build.VERSION.SDK_INT >= 29) contentResolver.loadThumbnail(uri, android.util.Size(240, 240), null)
                else android.media.ThumbnailUtils.createVideoThumbnail(path, android.provider.MediaStore.Images.Thumbnails.MINI_KIND)
            b?.asImageBitmap()
        }.getOrNull() }
        if (!shotTakes(videoAt)) return
        quickClip = null; shotItem = null; shotVideo = java.io.File(path); shotVideoMime = mime; dropShotStack()
        shotAt = SystemClock.elapsedRealtime(); shotPinned = false; st.quickPinned = false
        st.shotThumb = thumb; st.shotVideo = true; st.shotVideoPath = path; st.shotFile = ""; st.shotExts = emptyList()
        shotExpiry.removeCallbacks(shotExpire); shotExpiry.postDelayed(shotExpire, 15_000L)
        updateSuggestions()
    }

    private val filesTaken = LinkedHashSet<Long>()

    /** Any other file just downloaded (a PDF, an archive, a document, an APK) waits in the right slot too, for a chat that takes files. */
    /** When the files waiting in the bar's slot came in as new files (not a copy): newer files that come within a short while join them as one stack. */
    private var fileStackAt = 0L
    private var fileStackPaths: Set<String> = emptySet()

    private suspend fun checkFile(maxAge: Int = 60) {
        if (st.incognito || android.os.Build.VERSION.SDK_INT < 29) return
        val partialName: (String) -> Boolean = { name -> name.startsWith(".") || name.startsWith("temp_") || listOf(".part", ".crdownload", ".tmp", ".pending").any { name.endsWith(it, true) } }
        val madeAt = java.util.concurrent.ConcurrentHashMap<String, Long>()
        // every new file of the last moments, not only the newest: several files made together (three zips, the parts of a split file) wait as one stack
        val hits: List<Triple<Long, String, String>> = withContext(Dispatchers.IO) {
            // the whole file list first (a file made in any folder), the Downloads list when the phone does not show that one
            listOf(android.provider.MediaStore.Files.getContentUri("external"), android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI).firstNotNullOfOrNull { D -> runCatching {
                val cols = arrayOf(android.provider.MediaStore.Downloads._ID, android.provider.MediaStore.Downloads.DISPLAY_NAME, android.provider.MediaStore.Downloads.DATE_MODIFIED, android.provider.MediaStore.Downloads.MIME_TYPE, android.provider.MediaStore.Downloads.DATA, android.provider.MediaStore.Downloads.SIZE, android.provider.MediaStore.Downloads.DATE_ADDED)
                val q = android.os.Bundle().apply {
                    putStringArray(android.content.ContentResolver.QUERY_ARG_SORT_COLUMNS, arrayOf(android.provider.MediaStore.Downloads.DATE_ADDED))
                    putInt(android.content.ContentResolver.QUERY_ARG_SORT_DIRECTION, android.content.ContentResolver.QUERY_SORT_DIRECTION_DESCENDING)
                    putInt(android.content.ContentResolver.QUERY_ARG_LIMIT, 16)
                }
                val out = ArrayList<Triple<Long, String, String>>()
                contentResolver.query(D, cols, q, null)?.use { c ->
                    while (c.moveToNext() && out.size < 12) {
                        val id = c.getLong(0); val name = c.getString(1).orEmpty(); val mime = c.getString(3) ?: "application/octet-stream"; val path = c.getString(4).orEmpty()
                        // a download keeps the server's date as its "modified" time: the time it reached the phone counts
                        val age = System.currentTimeMillis() / 1000 - maxOf(c.getLong(2), c.getLong(6))
                        // pictures and videos have their own lookups; half-written downloads and Pulse's own temporary files are left alone
                        if (id !in filesTaken && age in 0..maxAge && !partialName(name) && !mime.startsWith("image/") && !mime.startsWith("video/") && c.getLong(5) > 0 && java.io.File(path).isFile && !offeredBefore(path)) { out += Triple(id, path, mime); madeAt[path] = maxOf(c.getLong(2), c.getLong(6)) * 1000 + 999 }
                    }
                }
                out.takeIf { it.isNotEmpty() }
            }.getOrNull() } ?: runCatching {
                // the file list leaves out other apps' files that are not media (an APK, a zip, a PDF a browser saved): the Download folder itself is looked at
                if (!android.os.Environment.isExternalStorageManager()) return@runCatching null
                val dl = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
                val now = System.currentTimeMillis()
                (listOf(dl) + (dl.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") } ?: emptyList()).flatMap { d -> listOf(d) + (d.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") } ?: emptyList()) }).asSequence()
                    .flatMap { (it.listFiles() ?: emptyArray()).asSequence() }
                    .filter { f -> f.isFile && f.length() > 0 && !partialName(f.name) && (now - f.lastModified()) in 0..maxAge * 1000L }
                    .map { f -> f to (android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(f.extension.lowercase()) ?: if (f.extension.equals("apk", true)) "application/vnd.android.package-archive" else "application/octet-stream") }
                    .filter { (_, m) -> !m.startsWith("image/") && !m.startsWith("video/") }
                    .sortedByDescending { it.first.lastModified() }.take(12)
                    .map { (f, m) -> Triple(-(f.path.hashCode().toLong() xor f.lastModified()), f.path, m) }
                    .filter { it.first !in filesTaken && !offeredBefore(it.second) }.toList()
            }.getOrNull()
        }.orEmpty()
        if (hits.isEmpty()) return
        hits.forEach { filesTaken += it.first; markOffered(it.second) }
        while (filesTaken.size > 40) filesTaken.remove(filesTaken.first())
        if (!shotTakes(hits.maxOf { madeAt[it.second] ?: java.io.File(it.second).lastModified() })) return
        val now = SystemClock.uptimeMillis()
        // files still waiting in the slot from the last look (not pasted, not a picture) are kept: the new ones join them, so a set that lands over a few seconds is one stack
        val waiting = if (fileStackAt > 0 && now - fileStackAt < 20_000 && shotItem == null && st.shotThumb == null && !st.shotVideo && shotVideo != null)
            (if (shotGroup.size > 1) shotGroup else listOfNotNull(shotVideo)).filter { it.path in fileStackPaths && it.isFile && it.length() > 0 } else emptyList()
        val fresh = hits.map { java.io.File(it.second) }
        val all = (fresh + waiting).distinctBy { it.path }.sortedBy { it.name.lowercase() }.take(12)
        val newest = hits.first()
        val first = all.first()
        fileStackAt = now; fileStackPaths = all.map { it.path }.toSet()
        quickClip = null; shotItem = null; shotVideo = first; shotVideoMime = if (all.size == 1) newest.third else (android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(first.extension.lowercase()) ?: "application/octet-stream")
        shotGroup = if (all.size > 1) all else emptyList(); st.shotCount = shotGroup.size; st.shotThumbs = emptyList()
        shotAt = SystemClock.elapsedRealtime(); shotPinned = false; st.quickPinned = false
        st.shotThumb = null; st.shotVideo = false; st.shotVideoPath = ""
        st.shotFile = first.extension.uppercase().take(4).ifEmpty { "FILE" }; st.shotFileName = first.name
        st.shotExts = if (all.size > 1) all.map { it.extension.uppercase().take(4).ifEmpty { "FILE" } } else emptyList()
        shotExpiry.removeCallbacks(shotExpire); shotExpiry.postDelayed(shotExpire, 15_000L)
        updateSuggestions()
    }

    /** Several files at once into the field: the ones it takes go in one after the other; when it takes no files, all of them go on the clipboard together and are pasted with one paste. */
    private fun pasteFiles(files: List<java.io.File>) {
        val info = currentInputEditorInfo
        val types = if (info != null) androidx.core.view.inputmethod.EditorInfoCompat.getContentMimeTypes(info) else emptyArray()
        fun mimeOf(f: java.io.File) = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(f.extension.lowercase()) ?: java.net.URLConnection.guessContentTypeFromName(f.name) ?: "application/octet-stream"
        val takesAll = types.any { it == "*/*" } || files.all { f -> val k = mimeOf(f).substringBefore('/'); types.any { it.startsWith("$k/") } }
        if (takesAll) {
            scope.launch { for (f in files) { pasteVideo(f, mimeOf(f)); delay(450) } }
            return
        }
        finishWord("", false)
        val ok = runCatching {
            val uris = files.map { androidx.core.content.FileProvider.getUriForFile(this, "$packageName.files", it) }
            val clip = android.content.ClipData(files.first().name, files.map { mimeOf(it) }.distinct().toTypedArray(), android.content.ClipData.Item(uris.first()))
            uris.drop(1).forEach { clip.addItem(android.content.ClipData.Item(it)) }
            lastClipSig = "paste|" + files.first().name
            clipboard?.setPrimaryClip(clip)
            currentInputConnection?.performContextMenuAction(android.R.id.paste) == true
        }.getOrDefault(false)
        if (ok) st.panel = "keys"
        else android.widget.Toast.makeText(this, com.umutk.pulse.tr("This field takes no files", "Bu alan dosya kabul etmiyor"), android.widget.Toast.LENGTH_SHORT).show()
    }

    /** Pastes the video or picture [f] into the field when the field takes that kind (a chat that sends them), straight from where it is, through Pulse's file provider. */
    private fun pasteVideo(f0: java.io.File, mime0: String) {
        val c = currentInputConnection ?: return
        finishWord("", false)
        val info = currentInputEditorInfo
        val types = if (info != null) androidx.core.view.inputmethod.EditorInfoCompat.getContentMimeTypes(info) else emptyArray()
        // a HEIC photo goes as a JPEG to a field that does not take HEIC (most chats ask for PNG, JPEG and GIF only)
        var f = f0; var mime = mime0
        if (isHeic(f0, mime0) && types.none { it == "image/heic" || it == "image/heif" || it == "image/*" || it == "*/*" }) heicToJpeg(f0)?.let { f = it; mime = "image/jpeg" }
        val kind = mime.substringBefore('/')
        if (types.none { it.startsWith("$kind/") || it == "*/*" }) {
            if (pasteViaClipboard(f, mime)) { st.panel = "keys"; return }
            android.widget.Toast.makeText(this, if (kind == "image") com.umutk.pulse.tr("This field takes no pictures", "Bu alan resim kabul etmiyor") else if (kind == "video") com.umutk.pulse.tr("This field takes no videos", "Bu alan video kabul etmiyor") else com.umutk.pulse.tr("This field takes no files", "Bu alan dosya kabul etmiyor"), android.widget.Toast.LENGTH_SHORT).show(); return
        }
        runCatching {
            val u = androidx.core.content.FileProvider.getUriForFile(this, "$packageName.files", f)
            val content = androidx.core.view.inputmethod.InputContentInfoCompat(u, android.content.ClipDescription(kind, arrayOf(mime)), null)
            androidx.core.view.inputmethod.InputConnectionCompat.commitContent(c, info!!, content, androidx.core.view.inputmethod.InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION, null)
            st.panel = "keys"
        }
    }

    /** A HEIC / HEIF picture, by its name or its header ("ftypheic", "ftypmif1" …). */
    private fun isHeic(f: java.io.File, mime: String): Boolean {
        if (mime == "image/heic" || mime == "image/heif" || f.extension.lowercase() in setOf("heic", "heif")) return true
        return runCatching { val b = ByteArray(12); f.inputStream().use { it.read(b) }; String(b, 4, 8, Charsets.US_ASCII).let { it.startsWith("ftyphei") || it.startsWith("ftypmif") || it.startsWith("ftypheix") || it.startsWith("ftyphevc") } }.getOrDefault(false)
    }

    /** The JPEG copy of a HEIC picture in the cache (kept for the paste, replaced by the next one); null when Android cannot read it. */
    private fun heicToJpeg(f: java.io.File): java.io.File? = runCatching {
        val bmp = if (android.os.Build.VERSION.SDK_INT >= 28) android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(f)) { d, _, _ -> d.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE }
            else android.graphics.BitmapFactory.decodeFile(f.path) ?: return@runCatching null
        val out = java.io.File(cacheDir, "paste/" + f.nameWithoutExtension + ".jpg").also { it.parentFile?.mkdirs(); it.parentFile?.listFiles()?.forEach { o -> o.delete() } }
        out.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, it) }
        out
    }.getOrNull()

    override fun onDestroy() {
        KbVault.onPage = null
        KbOtp.listener = null
        KbOtp.watchInbox(this, false)
        runCatching { unregisterReceiver(KbOtp.receiver) }
        runCatching { unregisterReceiver(videoPlaybackReceiver) }
        CtsGuard.restore(this)
        clipboard?.removePrimaryClipChangedListener(clipListener)
        stopShotWatch()
        KeyboardDictionary.saveUser(this)
        runCatching { (getSystemService(Context.INPUT_SERVICE) as android.hardware.input.InputManager).unregisterInputDeviceListener(deviceListener) }
        owner?.stop(); scope.cancel()
        if (live === this) live = null
        super.onDestroy()
    }

    override fun onEvaluateFullscreenMode() = false

    /**
     * A request for the cursor's place that asks the field for as little text as it can: a plain request made the field hand over its WHOLE text across the process
     * border (in a very long document that took seconds and a lot of memory, and the keyboard stopped answering).
     */
    private fun smallExtract() = android.view.inputmethod.ExtractedTextRequest().apply { hintMaxChars = 1; hintMaxLines = 1 }

    private var kbRoot: View? = null
    /** The floating keyboard's tall window was laid out (until a normal keyboard is shown again). */
    private var floatWasUp = false

    /**
     * The floating keyboard: the window is tall (the keyboard sits at the bottom of it and moves up inside it), so only the keyboard's own part takes touches and
     * the app does not make room for it; everything else in the window is the app's. The normal keyboard keeps the system's own insets.
     */
    override fun onComputeInsets(outInsets: android.inputmethodservice.InputMethodService.Insets) {
        super.onComputeInsets(outInsets)
        val r = st.floatRect
        val root = kbRoot
        // the keyboard is going away (or gone) after the floating one was up: its tall window takes no touch at all while it leaves, so the app behind is usable at once
        // (when the floating session ended first, the system's default made the whole tall window take touches for a moment)
        if (!isInputViewShown && (KeyboardPrefs.floatNow || floatWasUp)) {
            val h0 = window.window?.decorView?.height ?: 0
            outInsets.contentTopInsets = h0; outInsets.visibleTopInsets = h0
            outInsets.touchableInsets = android.inputmethodservice.InputMethodService.Insets.TOUCHABLE_INSETS_REGION
            outInsets.touchableRegion.setEmpty()
            return
        }
        if (!KeyboardPrefs.floatNow) {
            floatWasUp = false
            // the app is told where the visible keyboard really starts (the top of what is drawn), not where the window starts: with the screen turned the other way round
            // the camera's cut-out and the system bars shift the keyboard, and the bar then lay over the text box
            if (root != null && root.isShown) { val l = IntArray(2); root.getLocationInWindow(l); outInsets.contentTopInsets = l[1]; outInsets.visibleTopInsets = l[1] }
            return
        }
        floatWasUp = true
        // until the keyboard has been measured, nothing in the tall window takes touches: otherwise the empty window would block the screen behind it
        if (r == null || root == null) {
            outInsets.contentTopInsets = window.window?.decorView?.height ?: 0
            outInsets.visibleTopInsets = outInsets.contentTopInsets
            outInsets.touchableInsets = android.inputmethodservice.InputMethodService.Insets.TOUCHABLE_INSETS_REGION
            outInsets.touchableRegion.setEmpty()
            return
        }
        val h = window.window?.decorView?.height ?: return
        val loc = IntArray(2); root.getLocationInWindow(loc)
        outInsets.contentTopInsets = h
        outInsets.visibleTopInsets = h
        outInsets.touchableInsets = android.inputmethodservice.InputMethodService.Insets.TOUCHABLE_INSETS_REGION
        outInsets.touchableRegion.set(r[0] + loc[0], r[1] + loc[1], r[2] + loc[0], r[3] + loc[1])
    }

    override fun onCreateInputView(): View {
        // the keyboard view is made with the knowledge of a connected physical keyboard
        st.hardware = hardwareAttached()
        val o = owner ?: StandByOwner().also { it.start(); owner = it }
        // Compose finds its lifecycle on the root of the window, which for a keyboard is the window's decor view
        window.window?.decorView?.let { it.setViewTreeLifecycleOwner(o); it.setViewTreeSavedStateRegistryOwner(o) }
        // sideways the window reaches under the camera's cut-out too: the system no longer leaves its own grey strip at that side (the board's colour fills both sides,
        // and the keys get the same room at the left and the right)
        if (android.os.Build.VERSION.SDK_INT >= 28) runCatching {
            window.window?.let { w ->
                val a = w.attributes
                val mode = if (android.os.Build.VERSION.SDK_INT >= 30) android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS else android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                if (a.layoutInDisplayCutoutMode != mode) { a.layoutInDisplayCutoutMode = mode; w.attributes = a }
            }
        }
        sideWindow()
        return ComposeView(this).apply {
            kbRoot = this
            // the floating keyboard moved: the system is asked again which part of the window takes touches
            st.refreshInsets = { post { this@PulseKeyboardService.window.window?.decorView?.requestLayout() } }
            // the camera's cut-out (at the bottom when the screen is turned upside down) and the sides: the keys keep clear of it, so they are not hidden under it
            // with "Block Circle to Search": the keys also stay above the home bar's strip (where a long press starts Circle to Search), so the bottom keys can be held
            androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
                val c = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.displayCutout())
                // the navigation bar (or the home handle) never covers the bottom keys: where the system lets the keyboard draw under it, the keys stay above it
                val nav = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars()).bottom
                val home = if (KeyboardPrefs.blockCts) maxOf(insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.mandatorySystemGestures()).bottom, nav) else nav
                // the camera's side sideways: both sides keep the same room (the keys stay centred), and that room is painted in the keyboard's colour (see paintRoot);
                // the room comes from the display's cut-out for the screen's turn, so it is right from the first frame and does not drop while the keyboard opens or closes
                val side = cutoutSide(maxOf(c.left, c.right))
                sidePads(v, side, maxOf(c.bottom, home))
                insets
            }
            setViewTreeLifecycleOwner(o); setViewTreeSavedStateRegistryOwner(o)
            setContent { KeyboardView(st, this@PulseKeyboardService) }
            // the bottom keys sit where the system's home swipe starts: the whole keyboard keeps its touches (Android 10+)
            if (android.os.Build.VERSION.SDK_INT >= 29) addOnLayoutChangeListener { v, l, t, r, b, _, _, _, _ -> v.systemGestureExclusionRects = listOf(android.graphics.Rect(0, 0, r - l, b - t)) }
            // where the window really sits is known after layout: the keys are centred on the screen again from there
            addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ -> sidePads(v, cutoutSide(), v.paddingBottom) }
        }
    }

    /** The widest cut-out room at a side seen for each turn of the screen (0, 90, 180, 270): kept, so the keys never move while the window's insets come and go. */
    private val cutSides = IntArray(4)

    /**
     * The room at both sides for the camera's cut-out in the screen's present turn (px, the same at the left and the right), scaled by the "camera room" setting.
     * Read from the display itself (Android 10+), so it is known before the window's insets arrive; [fromInsets] is what the insets said.
     */
    internal fun cutoutSide(fromInsets: Int = 0): Int {
        val raw = runCatching {
            @Suppress("DEPRECATION") val d = (getSystemService(WINDOW_SERVICE) as android.view.WindowManager).defaultDisplay
            val rot = d.rotation.coerceIn(0, 3)
            // upright (or upside down) the cut-out is at the top or the bottom: no side room
            if (rot == android.view.Surface.ROTATION_0 || rot == android.view.Surface.ROTATION_180) return@runCatching 0
            val direct = if (android.os.Build.VERSION.SDK_INT >= 29) d.cutout?.let { maxOf(it.safeInsetLeft, it.safeInsetRight) } ?: 0 else 0
            cutSides[rot] = maxOf(cutSides[rot], direct, fromInsets)
            cutSides[rot]
        }.getOrDefault(fromInsets)
        return raw * KeyboardPrefs.landCutPct.coerceIn(0, 100) / 100
    }

    /** The side room set on the keyboard's root at once (a new turn of the screen, the keyboard coming up), not only when the insets arrive. */
    private fun applyCutout() {
        val r = kbRoot ?: return
        sideWindow()
        sidePads(r, cutoutSide(), r.paddingBottom)
        // turned upside down (180°) the phone's camera is at the bottom of the screen: that strip is pure black, held under the keys, instead of showing the app through
        val want = bottomCutPx()
        if (want != bottomBlack) { r.setPadding(r.paddingLeft, 0, r.paddingRight, (r.paddingBottom - bottomBlack + want).coerceAtLeast(0)); bottomBlack = want; r.background?.invalidateSelf() }
    }
    internal var bottomBlack = 0
    private fun bottomCutPx(): Int = runCatching {
        @Suppress("DEPRECATION") val d = (getSystemService(WINDOW_SERVICE) as android.view.WindowManager).defaultDisplay
        if (d.rotation != android.view.Surface.ROTATION_180 || android.os.Build.VERSION.SDK_INT < 29) 0 else (d.cutout?.safeInsetBottom ?: 0)
    }.getOrDefault(0)

    /**
     * The room at each side so the keys sit in the middle of the SCREEN: when the system keeps the window out of the camera's cut-out (the window starts after it),
     * that side gets less room by what the system left out, the other side keeps the full room.
     */
    private fun sidePads(v: android.view.View, side: Int, bottom: Int) {
        var l = side; var r = side
        if (side > 0 && v.isAttachedToWindow && v.width > 0) {
            val at = IntArray(2); v.getLocationOnScreen(at)
            // the whole screen's width, the camera's strip included: the service's own metrics leave the cut-out out sideways, which gave the right side
            // twice the room of the left (the keys sat off the middle, nearer one edge)
            val sw = realWidth()
            l = (side - at[0]).coerceAtLeast(0)
            r = (side - (sw - at[0] - v.width)).coerceAtLeast(0)
        }
        if (v.paddingLeft != l || v.paddingRight != r || v.paddingBottom != bottom) { v.setPadding(l, 0, r, bottom); v.background?.invalidateSelf() }
    }

    /** The screen's full width in px in its present turn, the camera's cut-out included. */
    private fun realWidth(): Int = runCatching {
        val wm = getSystemService(WINDOW_SERVICE) as android.view.WindowManager
        if (android.os.Build.VERSION.SDK_INT >= 30) wm.maximumWindowMetrics.bounds.width()
        else android.util.DisplayMetrics().also { @Suppress("DEPRECATION") wm.defaultDisplay.getRealMetrics(it) }.widthPixels
    }.getOrDefault(resources.displayMetrics.widthPixels)

    /** Sideways the window is let past the screen's limits, so it reaches under the camera's cut-out and paints it in the keyboard's colour; upright as usual. */
    private fun sideWindow() {
        val w = window.window ?: return
        val land = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE || bottomCutPx() > 0
        val f = android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        runCatching { if (land) w.addFlags(f) else w.clearFlags(f) }
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        applyCutout()
    }

    /** The room left at the sides (the camera's cut-out sideways) and under the keys takes the keyboard's own colour instead of showing through. */
    internal fun paintRoot(bg: Int?) {
        // sideways, the camera's strips at the left and the right are pure black (the same width at both sides), the rest the keyboard's colour
        kbRoot?.let { r -> val col = bg ?: android.graphics.Color.TRANSPARENT; if ((r.background as? SideStripes)?.color != col) r.background = SideStripes(col, r) { bottomBlack } }
        // the system's own strip under the keys (the navigation bar of the keyboard's window) takes the board's colour too, fully opaque: in AMOLED it is pure black,
        // not the grey scrim the system lays over a see-through bar
        if (bg == null && KeyboardPrefs.floatNow && lastNavPaint != 0) runCatching {
            // floating: nothing of the tall window is painted but the keyboard itself
            lastNavPaint = 0
            window.window?.let { w ->
                @Suppress("DEPRECATION") w.navigationBarColor = android.graphics.Color.TRANSPARENT
                if (android.os.Build.VERSION.SDK_INT >= 28) w.navigationBarDividerColor = android.graphics.Color.TRANSPARENT
                if (android.os.Build.VERSION.SDK_INT >= 29) w.isNavigationBarContrastEnforced = false
            }
        }
        if (bg != null && bg != lastNavPaint) runCatching {
            lastNavPaint = bg
            val w = window.window ?: return@runCatching
            val solid = bg or 0xFF000000.toInt()
            @Suppress("DEPRECATION") w.navigationBarColor = solid
            if (android.os.Build.VERSION.SDK_INT >= 28) w.navigationBarDividerColor = solid
            if (android.os.Build.VERSION.SDK_INT >= 29) w.isNavigationBarContrastEnforced = false
            val light = (android.graphics.Color.red(solid) * 299 + android.graphics.Color.green(solid) * 587 + android.graphics.Color.blue(solid) * 114) / 1000 > 150
            androidx.core.view.WindowCompat.getInsetsController(w, w.decorView).isAppearanceLightNavigationBars = light
        }
    }
    private var lastNavPaint = 0

    override fun onEvaluateInputViewShown(): Boolean = true

    /**
     * Some apps (web pages, Flutter and React Native fields) give the field's real kind a moment after the keyboard came up, or restart the input without the keyboard
     * being started again: the keyboard opened as the text keys in a number field and turned into the number pad only with the first key. The kind is looked at again
     * at those moments (a new input, a moment after the start, the first selection change) and the number pad follows without a key.
     */
    /** The input type the keys were last laid out for: a field that changes it later (no type at first, then text or a number) is laid out again at once. */
    private var kindType = -1
    private fun syncKind(info: EditorInfo?) {
        info ?: return
        if (st.forceLayout != null || st.panel != "keys") return
        val cls = info.inputType and InputType.TYPE_MASK_CLASS
        val num = cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE || cls == InputType.TYPE_CLASS_DATETIME
        // the kind of the text field itself (a password box without suggestions, an address box, a plain one) is read again too: a field that first said "password"
        // or "no input" and then became a normal one kept the plain keys, with no suggestion bar, until the first key
        val kindChanged = applyKind(info)
        val numChanged = num != st.numpad
        if (!kindChanged && !numChanged) return
        if (numChanged) { st.numpad = num; st.page = if (num) 1 else 0 }
        updateSuggestions()
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        st.refreshInsets?.invoke()
        kbRoot?.requestLayout()
    }

    /**
     * A web page's box (a WebView of Pulse itself: the sign-in of YTXTube, Game Hub) lives in THIS process: its answers to "what is before the cursor" are
     * worked out on the main thread, which is the one asking, so every question waited out its timeout and the screen froze. Such a box only gets typed into
     * (commit / delete are not waited for); every question is answered at once with "nothing".
     */
    private var blindWeb = false
    private fun webBox(info: EditorInfo?): Boolean {
        if (info == null || info.packageName != packageName) return false
        val cls = info.inputType and InputType.TYPE_MASK_CLASS
        val v = info.inputType and InputType.TYPE_MASK_VARIATION
        return cls == InputType.TYPE_CLASS_TEXT && (v == InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT || v == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS || v == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)
    }
    private var blindIc: android.view.inputmethod.InputConnection? = null
    private var blindOf: android.view.inputmethod.InputConnection? = null
    /**
     * A web page's box (a browser, a web view in another app) answers each question about its text across processes, slowly: one key put several such questions
     * (is it a link, a sum, the context for the next word), so the bar came late there. The text before the cursor is asked once and kept until the keyboard writes,
     * the cursor moves or a moment passes.
     */
    private var webSlow = false
    private var fastOf: android.view.inputmethod.InputConnection? = null
    private var fastIc: android.view.inputmethod.InputConnection? = null
    private var btCache: CharSequence? = null; private var btN = 0; private var btAt = 0L
    private fun dropBt() { btCache = null }
    private fun fastWeb(ic: android.view.inputmethod.InputConnection): android.view.inputmethod.InputConnection {
        if (fastOf === ic) return fastIc!!
        fastOf = ic; dropBt()
        fastIc = object : android.view.inputmethod.InputConnectionWrapper(ic, true) {
            override fun getTextBeforeCursor(n: Int, flags: Int): CharSequence? {
                val now = SystemClock.uptimeMillis(); val c0 = btCache
                if (flags == 0 && c0 != null && now - btAt < 600 && (n <= btN || c0.length < btN)) return if (c0.length > n) c0.subSequence(c0.length - n, c0.length) else c0
                if (flags != 0) return super.getTextBeforeCursor(n, flags)
                val want = maxOf(n, 200); val r = super.getTextBeforeCursor(want, 0)
                btCache = r; btN = want; btAt = now
                return if (r != null && r.length > n) r.subSequence(r.length - n, r.length) else r
            }
            override fun commitText(text: CharSequence?, newCursorPosition: Int): Boolean { dropBt(); return super.commitText(text, newCursorPosition) }
            override fun setComposingText(text: CharSequence?, newCursorPosition: Int): Boolean { dropBt(); return super.setComposingText(text, newCursorPosition) }
            override fun finishComposingText(): Boolean { dropBt(); return super.finishComposingText() }
            override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean { dropBt(); return super.deleteSurroundingText(beforeLength, afterLength) }
            override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int): Boolean { dropBt(); return super.deleteSurroundingTextInCodePoints(beforeLength, afterLength) }
            override fun sendKeyEvent(event: android.view.KeyEvent?): Boolean { dropBt(); return super.sendKeyEvent(event) }
            override fun setSelection(start: Int, end: Int): Boolean { dropBt(); return super.setSelection(start, end) }
            override fun setComposingRegion(start: Int, end: Int): Boolean { dropBt(); return super.setComposingRegion(start, end) }
            override fun performContextMenuAction(id: Int): Boolean { dropBt(); return super.performContextMenuAction(id) }
            override fun performEditorAction(editorAction: Int): Boolean { dropBt(); return super.performEditorAction(editorAction) }
        }
        return fastIc!!
    }
    override fun getCurrentInputConnection(): android.view.inputmethod.InputConnection? {
        val ic = super.getCurrentInputConnection() ?: return null
        if (webSlow && !blindWeb) return fastWeb(ic)
        if (!blindWeb) return ic
        if (blindOf !== ic) {
            blindOf = ic
            blindIc = object : android.view.inputmethod.InputConnectionWrapper(ic, true) {
                // the open word is what the keyboard itself typed there: it is answered from that, so no question is ever put to the page (that froze the screen)
                override fun getTextBeforeCursor(n: Int, flags: Int): CharSequence = word.toString().takeLast(n)
                override fun getTextAfterCursor(n: Int, flags: Int): CharSequence = ""
                override fun getSelectedText(flags: Int): CharSequence? = null
                override fun getCursorCapsMode(reqModes: Int): Int = 0
                override fun getExtractedText(request: android.view.inputmethod.ExtractedTextRequest?, flags: Int): android.view.inputmethod.ExtractedText? = null
            }
        }
        return blindIc
    }

    /** Takes the kind of the field from [info] (plain keys, address, web address, name, no automatic correction); true when any of them changed. */
    private fun applyKind(info: EditorInfo): Boolean {
        val cls = info.inputType and InputType.TYPE_MASK_CLASS
        val v = info.inputType and InputType.TYPE_MASK_VARIATION
        val nAuto = (info.inputType and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0
        blindWeb = webBox(info)
        webSlow = info.packageName != packageName && cls == InputType.TYPE_CLASS_TEXT && (v == InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT || v == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS)
        dropBt()
        val nPlain = info.inputType == 0 || (cls != InputType.TYPE_CLASS_TEXT && cls != 0) ||
            v in setOf(InputType.TYPE_TEXT_VARIATION_PASSWORD, InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD, InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS)
        val nEmail = cls == InputType.TYPE_CLASS_TEXT && (v == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS || v == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS)
        val nUri = cls == InputType.TYPE_CLASS_TEXT && v == InputType.TYPE_TEXT_VARIATION_URI
        val nName = cls == InputType.TYPE_CLASS_TEXT && v == InputType.TYPE_TEXT_VARIATION_PERSON_NAME
        // a terminal app asks for no input type at all: its keys stay plain (no open word), the bar of suggestions stays on
        // (an editor that declares no input type at all, a custom text box of an app, is treated the same way: its keys are plain, but the bar opens with the usual words)
        // (Pulse's terminal, and Termux with "enforce-char-based-input", say "visible password" with no class at all, to keep other keyboards from composing)
        val nTerm = info.inputType == 0 || (cls == 0 && v == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD)
        val termChanged = nTerm != st.terminal
        st.terminal = nTerm
        kindType = info.inputType
        // the command words (ls, cd, git ...) only in a real terminal (Termux and the like) or Pulse's own code editor; any other app's box with no input type gets the usual words
        termApp = nTerm && info.packageName.orEmpty().let { p -> p.startsWith("com.termux") || p == packageName || "terminal" in p.lowercase() || "ssh" in p.lowercase() || p.startsWith("jackpal") }
        // Pulse's own boxes never ask for no input type on purpose (a Compose box does it only for a moment while it takes focus): no terminal rows there
        st.termKeys = termApp && info.packageName != packageName
        val changed = termChanged || nAuto != noAuto || nPlain != st.plain || nEmail != emailField || nUri != uriField || nName != nameField
        noAuto = nAuto; st.plain = nPlain; emailField = nEmail; uriField = nUri; nameField = nName
        passwordField = (cls == InputType.TYPE_CLASS_TEXT && v in setOf(InputType.TYPE_TEXT_VARIATION_PASSWORD, InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD, InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)) ||
            (cls == InputType.TYPE_CLASS_NUMBER && v == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
        return changed
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        editEpoch++
        // is a physical keyboard connected? asked before the keyboard is drawn, so a field opens as the suggestion bar at once (not the full keys first and the bar a moment later);
        // the full keys come only when the keyboard button of the bar is pressed, and every new field starts as the bar again
        if (!restarting) { st.hardware = hardwareAttached(); st.hwOpen = false }
        // a restart of the input with the keyboard already up: the new kind is taken at once
        if (restarting) syncKind(attribute)
    }

    /** When the keyboard came up: a key hit in the first moments is the finger that swiped it up (or the one still on the screen), not typing. */
    private var shownAt = 0L

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        val perfT0 = SystemClock.elapsedRealtime()
        // a code that comes while the keyboard is open goes into the bar at once
        KbOtp.listener = { if (currentInputConnection != null) { updateSuggestions() } }
        // the keyboard reads a fresh SMS code itself too (the SMS may land in another app, with Pulse unable to see its notification)
        KbOtp.watchInbox(this, true)
        if (KeyboardPrefs.otpOn) scope.launch(Dispatchers.IO) { KbOtp.fromInbox(applicationContext) }
        KeyboardPrefs.videoPlaying = KeyboardPrefs.readVideoPlayback(this)
        if (!restarting) shownAt = android.os.SystemClock.uptimeMillis()
        // the phone's colours again (a new wallpaper changes them) for the "System colours" tone
        if (!restarting && KeyboardThemes.dynamicOn()) KeyboardThemes.loadSystem(this)
        runCatching { KeyboardPrefs.saverOn = (getSystemService(POWER_SERVICE) as android.os.PowerManager).isPowerSaveMode }
        runCatching { takeClip(true) }
        // a screenshot or download made a moment before the keyboard came up is offered too
        lookOnOpen()
        super.onStartInputView(info, restarting)
        applyCutout()
        // a hardware keyboard: the screen keyboard still comes up, as its suggestion bar only
        st.hardware = hardwareAttached()
        st.hwOpen = false
        inlineAll = emptyList(); st.inline = emptyList(); st.emojiQuery = null
        if (!restarting) KbVault.forgetBar()
        if (!st.incognito && KeyboardPrefs.inlineAutofill && KbVault.box(info).let { it == KbVault.USER || it == KbVault.PASS }) info.packageName?.let { pk -> scope.launch(Dispatchers.IO) { runCatching { if (KbVault.isBrowser(this@PulseKeyboardService, pk)) { kotlinx.coroutines.delay(80); KbVault.lookAtBar(this@PulseKeyboardService, pk) } } } }
        st.forceLayout = null; st.panel = "keys"
        st.clipItems = ClipStore.load(this)
        // the settings may have changed the language since the last field
        KeyboardPrefs.load(this)
        val primary = KeyboardPrefs.langList().first()
        if (primary != seenPrimary) { seenPrimary = primary; st.lang = primary }
        if (st.lang !in KeyboardPrefs.langList()) st.lang = primary
        // per-app language (a setting): the language last used in this app comes back
        if (KeyboardPrefs.perAppLang) info.packageName?.let { pk -> getSharedPreferences("pulse_kb_perapp", MODE_PRIVATE).getString(pk, null)?.takeIf { it in KeyboardPrefs.langList() }?.let { saved -> if (saved != st.lang) { st.lang = saved; scope.launch(Dispatchers.IO) { KeyboardDictionary.load(this@PulseKeyboardService, saved) } } } }
        KeyboardPrefs.setLastLang(this, st.lang)
        st.dark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val cls = info.inputType and InputType.TYPE_MASK_CLASS
        val v = info.inputType and InputType.TYPE_MASK_VARIATION
        // a field that asks for no suggestions (many web inputs in Chrome do) still gets the bar; only the automatic correction stays off there
        applyKind(info); lastEmail = null
        st.emailBar = false
        st.numpad = cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE || cls == InputType.TYPE_CLASS_DATETIME
        st.page = if (cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE || cls == InputType.TYPE_CLASS_DATETIME) 1 else 0
        st.panel = "keys"; st.toolbar = false
        // a new field: the keyboard is laid out again (a number field and a text field differ in size), so its touch area and page follow the field at once
        st.refreshInsets?.invoke()
        st.enter = when {
            (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0 -> "newline"
            else -> when (info.imeOptions and EditorInfo.IME_MASK_ACTION) {
                EditorInfo.IME_ACTION_SEND -> "send"; EditorInfo.IME_ACTION_SEARCH -> "search"; EditorInfo.IME_ACTION_GO -> "go"
                EditorInfo.IME_ACTION_DONE -> "done"; EditorInfo.IME_ACTION_NEXT, EditorInfo.IME_ACTION_PREVIOUS -> "next"; else -> "newline"
            }
        }
        word.clear(); touchPts.clear(); lastCorrection = null; prevWord = null; prevWord2 = null; lastWasSpace = false; punctTyped = false
        st.shift = 0
        updateCaps(); updateSuggestions()
        // the new field's layout (number pad, bar only for a hardware keyboard) is handed to the window now, not with the next key: state changes are applied at once and the window is measured again
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        kbRoot?.let { v -> v.post { st.refreshInsets?.invoke(); v.requestLayout() } }
        // the app may still change the field's kind a moment after the start: it is looked at twice more
        kbRoot?.let { v -> v.post { syncKind(currentInputEditorInfo) }; listOf(120L, 300L, 450L, 800L, 1400L).forEach { d -> v.postDelayed({ syncKind(currentInputEditorInfo) }, d) } }
        // the bar never opens empty: when nothing was put on it (the field answered late), the usual words of the language stand there
        kbRoot?.let { v -> v.postDelayed({ fillEmptyBar() }, 250); v.postDelayed({ fillEmptyBar() }, 700) }
        KbPerf.record(this, "open", SystemClock.elapsedRealtime() - perfT0)
        // the keyboard was closed and opened again with the cursor at the end of a word: that word opens again with its own suggestions (it is not lost with the close)
        val s0 = info.initialSelStart; val e0 = info.initialSelEnd
        if (s0 > 0 && s0 == e0) kbRoot?.let { v -> v.postDelayed({ if (word.isEmpty()) runCatching { reopenWordAtCursor(-1, s0, e0) } }, 300) }
    }

    /** The number pad is up (a number field, or chosen as the layout): no words stand over it. */
    private fun numberKeys() = st.numpad || st.forceLayout == "numpad"

    private fun fillEmptyBar() {
        if (!KeyboardPrefs.suggestions || numberKeys() || word.isNotEmpty() || st.panel != "keys" || st.slots.any { it.isNotBlank() }) return
        if (currentInputConnection == null) return
        val fb = commonNext(st.lang, st.shift > 0)
        slotWords = fb.toTypedArray(); st.slots = fb; target = null
    }

    /**
     * Is a physical keyboard attached? The configuration alone is not enough: a Bluetooth or USB keyboard connected after the service started may not show in it yet,
     * so the input devices are asked too (a real keyboard with letter keys, not the phone's own virtual one).
     */
    private fun hardwareAttached(): Boolean {
        // only a real keyboard with letter keys counts; a game controller (which also says "keyboard" for its buttons, and can change the configuration) does not:
        // with one connected, the screen keyboard came up as its suggestion bar only, in Game Hub and everywhere
        return runCatching {
            android.view.InputDevice.getDeviceIds().any { id ->
                val d = android.view.InputDevice.getDevice(id) ?: return@any false
                val pad = (d.sources and android.view.InputDevice.SOURCE_GAMEPAD) == android.view.InputDevice.SOURCE_GAMEPAD ||
                    (d.sources and android.view.InputDevice.SOURCE_JOYSTICK) == android.view.InputDevice.SOURCE_JOYSTICK
                // (a keyboard cover of a tablet, joined by contacts, can be reported as "virtual" with an id above zero: only the phone's own virtual keyboard, id below zero, is left out)
                (!d.isVirtual || d.id > 0) && !pad && (d.sources and android.view.InputDevice.SOURCE_KEYBOARD) == android.view.InputDevice.SOURCE_KEYBOARD &&
                    d.keyboardType == android.view.InputDevice.KEYBOARD_TYPE_ALPHABETIC
            } ||
                // the system itself says a keyboard with letter keys is out (not hidden)
                (resources.configuration.keyboard == android.content.res.Configuration.KEYBOARD_QWERTY && resources.configuration.hardKeyboardHidden == android.content.res.Configuration.HARDKEYBOARDHIDDEN_NO)
        }.getOrDefault(resources.configuration.keyboard == android.content.res.Configuration.KEYBOARD_QWERTY)
    }

    // a keyboard plugged in or paired while a field is open: the screen keyboard follows at once (no key press needed)
    private val deviceListener = object : android.hardware.input.InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) { st.hardware = hardwareAttached() }
        override fun onInputDeviceRemoved(deviceId: Int) { st.hardware = hardwareAttached(); if (!st.hardware) st.hwOpen = false }
        override fun onInputDeviceChanged(deviceId: Int) { st.hardware = hardwareAttached() }
    }

    // a keyboard that is closed with the emoji (or clipboard, or tool) page up comes back as the plain keys, whichever way it is shown again
    private fun backToKeys() { st.panel = "keys"; st.emojiQuery = null; st.toolbar = false; releaseMods() }

    /** The keyboard closed or opened: the keys of the extra row (Ctrl, Alt, Win, Shift, Fn) are let go, so none of them stays on for the next field. */
    private fun releaseMods() {
        st.ctrl = 0; st.alt = 0; st.win = 0; st.shiftMod = 0; st.fnOpen = false; st.copyAsk = false
        heldMods.clear(); heldPrev.clear(); heldUsed.clear()
    }
    /** Ends any listening at once (the microphone is open only while the voice panel is up and the keyboard is visible). */
    private fun killMic() {
        whisperStop = true
        voiceTurn++; speech?.cancel(); speech = null
        st.listening = false
        if (st.panel == "voice") st.panel = "keys"
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        killMic()
        CtsGuard.restore(this)
        super.onFinishInputView(finishingInput)
        backToKeys()
        stopShotWatch()
    }
    private var frameStop: (() -> Unit)? = null
    override fun onWindowHidden() {
        killMic()
        kbUp = false; quickExpiry.removeCallbacks(quickExpire)
        askLoginSoon()
        stopShotWatch()
        CtsGuard.restore(this)
        super.onWindowHidden(); backToKeys(); st.floatArmed = false
        // the keyboard's lifecycle stops with its window: its frame clock pauses, the RGB glow, the caret and the other endless animations no longer
        // draw 60 frames a second behind the other apps all day (the lifecycle stayed RESUMED and they ran on, the main drain on the battery)
        owner?.pause()
        frameStop?.invoke(); frameStop = null
        mirrorPrefs()
        // the touch area is asked again at once: a hidden keyboard takes no touches
        runCatching { window.window?.decorView?.requestLayout() }
    }
    /**
     * With the setting on, the keys keep clear of the home bar's strip: a long press on the bottom keys is a long press on a key, not on the home bar (which starts
     * Circle to Search). The screen is not hidden (the window is not secure: an older version did that, it is cleared).
     */
    private fun applyCtsBlock() {
        runCatching {
            window.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
            kbRoot?.let { androidx.core.view.ViewCompat.requestApplyInsets(it) }
        }
        // with root or Shizuku the phone's "hold the home bar" search is really turned off while the keyboard is up (CtsGuard)
        if (KeyboardPrefs.blockCts) CtsGuard.block(this) else CtsGuard.restore(this)
    }

    override fun onWindowShown() {
        kbUp = true
        // queued start-up work (storage walks, app lists) waits while the keyboard is being used
        com.umutk.pulse.features.StartupQueue.quiet()
        owner?.resume()
        frameStop?.invoke(); frameStop = com.umutk.pulse.features.FrameWatch.attach(this, window.window, "Keyboard")
        // the copied text: a minute after the copy it is gone, otherwise it waits out the rest of that minute
        if (quickClip != null && !quickPinned) { if (SystemClock.elapsedRealtime() - quickAt >= 60_000L) { quickClip = null; quickDeadline = 0L } else armQuick() }
        applyCtsBlock()
        // Circle to Search's service turned off by the phone: put back with root (at most once a minute, off the main thread)
        kotlin.concurrent.thread(name = "cts-a11y", isDaemon = true) { runCatching { com.umutk.pulse.extras.cts.CtsSystem.ensureHold(applicationContext) } }
        startShotWatch()
        // a screenshot taken in another app while this keyboard was away is offered the moment it comes back
        lookOnOpen()
        kbOpenAt = SystemClock.elapsedRealtime()
        // a picture still waiting is looked at again from the moment the keyboard is up
        if ((shotItem != null || shotVideo != null) && !shotPinned) { shotExpiry.removeCallbacks(shotExpire); shotExpiry.post(shotExpire) }
        super.onWindowShown(); backToKeys()
        syncKind(currentInputEditorInfo)
        st.floatArmed = false
        // shown again with the same field (back from a screenshot or another window): the bar is made again, it is not left empty
        runCatching { updateSuggestions() }
        kbRoot?.let { v -> v.postDelayed({ fillEmptyBar() }, 250) }
        applyFloatWindow()
        st.refreshInsets?.invoke()
    }

    /**
     * The login the keyboard sees being typed: a user name box (e-mail, a label that says user / login, a number box) is remembered, and when a password box is left or sent
     * the keyboard offers to save the pair (a notification, so it still shows when the keyboard closes with the page). Independent of the phone's autofill.
     */
    private fun trackLogin() {
        if (st.incognito) return
        val info = currentInputEditorInfo ?: return
        val ic = currentInputConnection ?: return
        val cls = info.inputType and InputType.TYPE_MASK_CLASS
        val v = info.inputType and InputType.TYPE_MASK_VARIATION
        val pass = (cls == InputType.TYPE_CLASS_TEXT && v in setOf(InputType.TYPE_TEXT_VARIATION_PASSWORD, InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD, InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)) ||
            (cls == InputType.TYPE_CLASS_NUMBER && v == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
        val label = (info.hintText?.toString().orEmpty() + " " + info.label?.toString().orEmpty()).lowercase()
        if (listOf("otp", "one-time", "verification", "doğrulama", "dogrulama", "sms", "tek kullanımlık", "tek kullanimlik", "kod", "code").any { label.contains(it) }) return
        val text = (ic.getTextBeforeCursor(200, 0)?.toString().orEmpty() + ic.getTextAfterCursor(200, 0)?.toString().orEmpty()).trim()
        if (text.isEmpty()) return
        if (pass) { LoginSaver.offer(this, info.packageName, text); return }
        val userLike = (cls == InputType.TYPE_CLASS_TEXT && (v == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS || v == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS)) ||
            cls == InputType.TYPE_CLASS_NUMBER || listOf("user", "kullanıcı", "kullanici", "login", "e-posta", "email", "mail", "öğrenci", "ogrenci", "numara").any { label.contains(it) }
        if (userLike) LoginSaver.rememberUser(info.packageName, text)
    }

    /** A login was just typed and the keyboard stays away: the question comes as a window over the app instead of the bar on the keys. */
    private val askLogin = Runnable { if (!kbUp && !st.incognito) LoginSaver.popup(this) }
    private fun askLoginSoon() { quickExpiry.removeCallbacks(askLogin); if (LoginSaver.live() != null) quickExpiry.postDelayed(askLogin, 1200L) }

    /** A name field left with "Umut Kıvanç Şahin" in it: the whole name is kept, so its first letters offer it in any field. */
    private fun learnFullName() {
        if (st.incognito) return
        val hint = (currentInputEditorInfo?.hintText?.toString().orEmpty() + " " + currentInputEditorInfo?.label?.toString().orEmpty()).lowercase()
        if (!nameField && listOf("ad soyad", "adınız", "adiniz", "full name", "your name", "isim soyisim", "ad-soyad").none { hint.contains(it) }) return
        val ic = currentInputConnection ?: return
        val t = (ic.getTextBeforeCursor(80, 0)?.toString().orEmpty() + ic.getTextAfterCursor(80, 0)?.toString().orEmpty()).trim()
        val parts = t.split(' ').filter { it.isNotBlank() }
        if (parts.size !in 2..4 || !parts.all { p -> p.all { it.isLetter() || it == '\'' || it == '-' } }) return
        getSharedPreferences("pulse_kb_fullnames", MODE_PRIVATE).let { p -> p.edit().putString("list", (listOf(t) + p.getString("list", "").orEmpty().split('\n').filter { it.isNotBlank() && it != t }).take(5).joinToString("\n")).apply() }
    }

    override fun onFinishInput() {
        editEpoch++
        runCatching { commitNumber() }
        runCatching { trackLogin() }
        super.onFinishInput()
        askLoginSoon()
        inlineAll = emptyList(); st.inline = emptyList()
        lastEmail?.let { e -> getSharedPreferences("pulse_kb_emails", MODE_PRIVATE).let { p -> p.edit().putString("list", (listOf(e) + p.getString("list", "").orEmpty().split('\n').filter { it.isNotBlank() && it != e }).take(5).joinToString("\n")).apply() } }
        lastEmail = null
        word.clear(); lastCorrection = null
        runCatching { learnFullName() }
        KeyboardDictionary.saveUser(this)
        Thread { runCatching { com.umutk.pulse.AutoBackup.maybeRun(applicationContext) } }.start()
    }

    private var editAt = 0L
    private var shiftDropAt = 0L
    private val corrExec = java.util.concurrent.Executors.newSingleThreadExecutor()

    // a text field in this same process (Pulse's own fields) answers an edit with a selection report at once, on the same thread: finishing the open word from inside the report
    // reported again, and again, until the stack was full. One report is worked on at a time; a report that arrives meanwhile is only noted.
    private var inSelection = false

    override fun onUpdateSelection(oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int, candidatesStart: Int, candidatesEnd: Int) {
        dropBt()
        if (inSelection) { selStart = newSelStart; selEnd = newSelEnd; return }
        inSelection = true
        try { runCatching { handleSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd) } } finally { inSelection = false }
    }

    private fun handleSelection(oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int, candidatesStart: Int, candidatesEnd: Int) {
        currentInputEditorInfo?.let { if (it.inputType != kindType || st.numpad != (it.inputType.and(InputType.TYPE_MASK_CLASS).let { c -> c == InputType.TYPE_CLASS_NUMBER || c == InputType.TYPE_CLASS_PHONE || c == InputType.TYPE_CLASS_DATETIME })) syncKind(it) }
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        selStart = newSelStart; selEnd = newSelEnd
        // Ctrl+A put the copy bar up; once nothing is selected any more (an arrow, a tap, a paste) the normal bar comes back
        if (st.copyAsk && newSelStart == newSelEnd) st.copyAsk = false
        // the field was emptied by the app (its own send button, not the keyboard's Enter): nothing that was being mended may be written into the empty field afterwards,
        // or the sent message's last word would come back alone. The open word and every correction still on its way are dropped, the text stays as it was sent.
        if (newSelStart == 0 && newSelEnd == 0 && (oldSelStart > 0 || word.isNotEmpty())) {
            val ic0 = currentInputConnection
            if (ic0 != null && ic0.getTextBeforeCursor(1, 0).isNullOrEmpty() && ic0.getTextAfterCursor(1, 0).isNullOrEmpty()) {
                editEpoch++
                word.clear(); target = null; peak = null; lastCorrection = null; touchPts.clear(); prevWord = null; prevWord2 = null
                pauseHandler.removeCallbacksAndMessages(null)
                // some apps empty the box in two steps: the capital is worked out once more when they are done
                pauseHandler.postDelayed({ if (word.isEmpty()) updateCaps() }, 200)
            }
        }
        // the field was emptied (a message was sent: the app clears it after the Enter) or the cursor jumped: the capital letter is worked out again from what is there now
        if (word.isEmpty() && newSelStart == newSelEnd && (newSelStart == 0 || Math.abs(newSelStart - oldSelStart) > 1)) updateCaps()
        // everything (or the start of the text) is selected, Ctrl+A: what is typed now replaces it, so it starts with a capital as the text did
        if (word.isEmpty() && newSelStart == 0 && newSelEnd > 0 && KeyboardPrefs.autoCap && !st.plain && st.shift != 2) {
            val first = currentInputConnection?.getSelectedText(0)?.firstOrNull { !it.isWhitespace() }
            if (first != null && first.isUpperCase()) { st.shift = 1; autoShift = true } else updateCaps()
        }
        // the cursor went somewhere else after a correction: backspace must not undo that correction any more
        if (lastCorrection != null && word.isEmpty() && SystemClock.uptimeMillis() - corrAt > 300 && newSelStart != oldSelStart) lastCorrection = null
        // the cursor left the word under way (the user tapped elsewhere): the word is finished as it stands
        // (the report may be late: a report right after our own edit is not the user's tap, and the open word is closed, never dropped)
        if (word.isNotEmpty() && SystemClock.uptimeMillis() - editAt > 250 && (candidatesStart < 0 || newSelStart < candidatesStart || newSelStart > candidatesEnd || newSelStart < candidatesEnd)) {
            // (a tap inside the word closes it too, so Backspace deletes at the cursor and not at the end of the word)
            // the open word is dropped first: closing it reports the selection again, and a report must never find the word still open
            val ic = currentInputConnection
            word.clear(); peak = null; lastCorrection = null
            ic?.finishComposingText()
            updateSuggestions()
        }
        // the cursor came back to the end of a word (a tap behind it, or a delete that stopped there): the word opens again, so it stands in the middle of the bar
        // with its own suggestions and the next letter goes on with it, instead of the bar moving on to a new word
        reopenWordAtCursor(oldSelStart, newSelStart, newSelEnd)
    }

    private fun reopenWordAtCursor(oldStart: Int, newStart: Int, newEnd: Int) {
        if (word.isNotEmpty() || newStart != newEnd || newStart <= 0 || newStart == oldStart) return
        if (!KeyboardPrefs.suggestions || st.plain || emailField || urlNow() || st.panel != "keys") return
        if (SystemClock.uptimeMillis() - editAt < 250) return
        val c = currentInputConnection ?: return
        val before = c.getTextBeforeCursor(40, 0)?.toString().orEmpty()
        val after = c.getTextAfterCursor(1, 0)?.toString().orEmpty()
        if (before.isEmpty() || !before.last().isLetter() || (after.isNotEmpty() && after[0].isLetter())) return
        val w = before.takeLastWhile { it.isLetter() || it == '\'' }
        if (w.isEmpty() || w.length > 30 || (before.length > w.length && before[before.length - w.length - 1].isLetterOrDigit())) return
        editAt = SystemClock.uptimeMillis()
        c.setComposingRegion(newStart - w.length, newStart)
        word.append(w); touchPts.clear(); target = null; peak = null; lastCorrection = null
        prevWord = before.dropLast(w.length).trimEnd().takeLastWhile { it.isLetter() || it == '\'' }.let { KeyboardLayouts.lower(it, st.lang) }.ifEmpty { null }
        updateSuggestions()
    }

    // ---- typing ------------------------------------------------------------------------------------------------------------------------------------

    // ---- the physical keyboard, Turkish: with an English (US) keyboard layout, the Turkish letters sit on the Turkish Q positions
    // (the same as a Turkish Q keyboard). Only when Turkish is the keyboard's language and the device layout is plain ASCII.
    private val turkishDown = HashSet<Int>()

    /** [shift] is Shift xor Caps Lock (the letters); [real] is the Shift key alone (punctuation does not follow Caps Lock). */
    private fun turkishQ(keyCode: Int, shift: Boolean, real: Boolean = shift): String? = when (keyCode) {
        // a Turkish Q keyboard under an English layout: the key right of ç is "." and ":", the one beside the Enter key "," and ";", and Shift+7 is "/"
        KeyEvent.KEYCODE_SLASH -> if (real) ":" else "."
        KeyEvent.KEYCODE_BACKSLASH -> if (real) ";" else ","
        KeyEvent.KEYCODE_7 -> if (real) "/" else null
        KeyEvent.KEYCODE_LEFT_BRACKET -> if (shift) "Ğ" else "ğ"
        KeyEvent.KEYCODE_RIGHT_BRACKET -> if (shift) "Ü" else "ü"
        KeyEvent.KEYCODE_SEMICOLON -> if (shift) "Ş" else "ş"
        KeyEvent.KEYCODE_APOSTROPHE -> if (shift) "İ" else "i"
        KeyEvent.KEYCODE_I -> if (shift) null else "ı"
        KeyEvent.KEYCODE_COMMA -> if (shift) "Ö" else "ö"
        KeyEvent.KEYCODE_PERIOD -> if (shift) "Ç" else "ç"
        else -> null
    }

    /**
     * A hardware keyboard is attached: its letters go through the same typing as the screen keys, so the suggestion bar follows the word, the automatic correction works
     * (a Turkish word typed with plain letters is fixed), and the function keys F1, F2 and F3 pick the left, the middle and the right suggestion. The Turkish letters sit on the Turkish Q positions.
     * Shortcuts (Ctrl, Alt, Win) and keys that are not text are left to the system.
     */
    private fun hardwareKey(keyCode: Int, e: KeyEvent): Boolean {
        if (currentInputConnection == null) return false
        // a real key is always meant: the pause after the keyboard comes up is for fingers on the screen only
        shownAt = 0L
        val altGrQ = keyCode == KeyEvent.KEYCODE_Q && (
            e.isAltPressed && e.getUnicodeChar(e.metaState) == '@'.code
            )
        if (altGrQ) {
            turkishDown.add(keyCode)
            type("@")
            return true
        }
        if (e.isCtrlPressed || e.isAltPressed || e.isMetaPressed) return false
        val fn = keyCode - KeyEvent.KEYCODE_F1
        if (fn in 0..2) { turkishDown.add(keyCode); slot(fn); return true }
        // the translation bar is open: Tab puts the translation in, Enter puts it in and sends
        if (st.trans && !st.plain && st.panel == "keys") when (keyCode) {
            KeyEvent.KEYCODE_TAB -> { turkishDown.add(keyCode); transOp("apply"); return true }
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> { turkishDown.add(keyCode); val had = st.transOut.isNotBlank(); transOp("apply"); if (had) enter(); return true }
        }
        if (st.plain || st.panel != "keys") return false
        when (keyCode) {
            KeyEvent.KEYCODE_SPACE -> { turkishDown.add(keyCode); space(); return true }
            KeyEvent.KEYCODE_DEL -> { turkishDown.add(keyCode); backspace(); return true }
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> { turkishDown.add(keyCode); enter(); return true }
        }
        val asciiDevice = e.getUnicodeChar(0) in 1..127
        val tr = if (KeyboardPrefs.langList().firstOrNull() == "tr" && asciiDevice) turkishQ(keyCode, e.isShiftPressed != e.isCapsLockOn, e.isShiftPressed) else null
        val ch = tr ?: e.getUnicodeChar(e.metaState).takeIf { it >= 32 }?.let { String(Character.toChars(it)) } ?: return false
        turkishDown.add(keyCode)
        type(ch)
        return true
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val e = event ?: return super.onKeyDown(keyCode, event)
        // Ctrl + Shift + Esc (a real keyboard): the Task Manager of Pulse, as on Windows
        if (keyCode == KeyEvent.KEYCODE_ESCAPE && e.isCtrlPressed && e.isShiftPressed) { openTaskManager(); return true }
        if (e.isCtrlPressed && !e.isAltPressed && !e.isMetaPressed && keyCode in setOf(KeyEvent.KEYCODE_Z, KeyEvent.KEYCODE_Y)) {
            edit(if (keyCode == KeyEvent.KEYCODE_Y || e.isShiftPressed) "redo" else "undo")
            turkishDown.add(keyCode)
            return true
        }
        // a key from a real keyboard: one is attached, whatever the configuration said (its letters then go through the keyboard's own typing: suggestions and automatic correction)
        if (!st.hardware && e.device?.let { d -> !d.isVirtual && d.keyboardType == android.view.InputDevice.KEYBOARD_TYPE_ALPHABETIC } == true) st.hardware = true
        if (st.hardware && hardwareKey(keyCode, e)) return true
        // the arrows, Home and End of a real keyboard move the cursor here, through the text field: a key event that reaches the app makes Android leave touch mode and draw its
        // keyboard-navigation highlight (a layer over the screen); a key the keyboard takes itself never reaches the app
        if (!e.isCtrlPressed && !e.isAltPressed && !e.isMetaPressed && !e.isShiftPressed && (currentInputEditorInfo?.inputType ?: 0) != 0 && currentInputConnection != null) {
            val handled = when (keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_MOVE_HOME, KeyEvent.KEYCODE_MOVE_END -> { arrow(keyCode); true }
                KeyEvent.KEYCODE_DPAD_UP -> { moveLine(-1); true }
                KeyEvent.KEYCODE_DPAD_DOWN -> { moveLine(1); true }
                else -> false
            }
            if (handled) { turkishDown.add(keyCode); return true }
        }
        if (e.isCtrlPressed || e.isAltPressed || e.isMetaPressed || e.repeatCount > 0) return super.onKeyDown(keyCode, event)
        if (KeyboardPrefs.langList().firstOrNull() != "tr") return super.onKeyDown(keyCode, event)
        // the device layout already types Turkish (not plain ASCII): the system's own letter is right, nothing to change
        val device = e.getUnicodeChar(0)
        if (device !in 1..127) return super.onKeyDown(keyCode, event)
        val ch = turkishQ(keyCode, e.isShiftPressed != e.isCapsLockOn, e.isShiftPressed) ?: return super.onKeyDown(keyCode, event)
        val c = currentInputConnection ?: return super.onKeyDown(keyCode, event)
        turkishDown.add(keyCode)
        c.commitText(ch, 1)
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        // the key's release goes with its press: the field does not see a stray key up
        if (turkishDown.remove(keyCode)) return true
        return super.onKeyUp(keyCode, event)
    }

    override fun type(s: String) {
        // the keyboard has only just come up: a key under the finger that swiped it up (a number key's corner, say) is not typed
        if (android.os.SystemClock.uptimeMillis() - shownAt < 350L && st.panel == "keys") return
        endFlash()
        st.keyTick++
        val c = currentInputConnection ?: return
        if (s.isEmpty()) return
        // the emoji search is open: the keys type into its box
        st.emojiQuery?.let { if (st.panel == "emoji") { st.emojiQuery = it + s; return } }
        st.noteDraft?.let { if (st.panel == "notes" || KbSidePad.typing) { st.noteDraft = it + s; return } }
        st.clipName?.let { if (st.panel == "clip") { if (s.all { ch -> ch.isLetterOrDigit() }) st.clipName = it + s; return } }
        st.clipQuery?.let { if (st.panel == "clip") { st.clipQuery = it + s; return } }
        if (st.panel == "vault") { if (s.all { ch -> ch.isLetterOrDigit() || ch in "@.-_ " }) { st.vaultQuery += s; refreshVault() }; return }
        if (st.trans) { st.transIn += s; scheduleTrans(); return }
        if (artTyping()) { st.artIn += s; return }
        // another digit set (a setting): the digit keys type its digits
        if (s.length == 1 && s[0] in '0'..'9' && KeyboardPrefs.numerals != "latin" && !st.plain && !st.numpad) { finishWord("", false); c.commitText(KbNumerals.map(s, KeyboardPrefs.numerals), 1); afterText(); return }
        if (s.length == 1) termKey(s[0])
        if (s.codePointCount(0, s.length) > 1 || Character.isSurrogate(s[0])) { finishWord("", false); c.commitText(s, 1); afterText(); return }
        lastGlide = null
        commaSpace = false
        // the calculator (a setting, off by default): "12*5=" is answered right after the sign
        if (s == "=" && KeyboardPrefs.calcEquals && !st.plain && word.isEmpty()) {
            val before = c.getTextBeforeCursor(60, 0)?.toString().orEmpty()
            // written the way the sum is: "12*5" -> "12*5=60", "12 * 5" -> "12 * 5 = 60"; small raised digits are powers ("2⁶=" -> "=64")
            val ans = KbCalc.answerFor(before)
            if (ans != null) { c.commitText(ans, 1); punctTyped = true; afterText(); return }
            // units: "10 km to mi=" -> "= 6.2137 mi"
            KbUnits.tail(before)?.let { u -> c.commitText("= $u", 1); punctTyped = true; afterText(); return }
        }
        if (s.length == 1 && (st.ctrl > 0 || st.alt > 0 || st.win > 0 || st.shiftMod > 0) && sendChord(s[0])) return
        st.copyAsk = false
        // a degree sign right behind a number goes against it ("28°", not "28 °"): a space the keyboard or a slip put between them is taken out
        if ((s == "°" || s == "℃" || s == "℉" || s == "′" || s == "″") && !st.plain) {
            // a number still open as a word is closed first (without a space), then every space between it and the sign goes
            if (word.isNotEmpty()) finishWord("", false)
            val bt = c.getTextBeforeCursor(8, 0)?.toString().orEmpty()
            val sp = bt.length - bt.trimEnd(' ', '\u00A0').length
            if (sp > 0 && bt.length > sp && bt[bt.length - sp - 1].isDigit()) c.deleteSurroundingText(sp, 0)
            c.commitText(s, 1); lastWasSpace = false; punctTyped = false; afterText(); return
        }
        var ch = s[0]
        val letter = ch.isLetter() || (ch == '\'' && word.isNotEmpty())
        // fast typing: the keys are redrawn a moment after the automatic capital is used, so the next letters can still arrive as capitals; inside the word they stay small
        if (letter && ch.isUpperCase() && st.shift == 0 && word.isNotEmpty() && !st.plain && SystemClock.uptimeMillis() - shiftDropAt < 700) ch = ch.toString().lowercase(lang.locale).first()
        if (letter && st.plain) {
            // a field that wants plain keys (a terminal such as Termux, a password, "no input"): the letter goes in at once as a committed character, with no open word.
            // A word kept open (setComposingText) and closed again made a terminal write the key twice
            c.commitText(ch.toString(), 1)
            word.clear(); target = null; lastCorrection = null; punctTyped = false; lastWasSpace = false
            if (st.shift == 1) { st.shift = 0; shiftDropAt = SystemClock.uptimeMillis() }
            return
        }
        if (letter) {
            // a comma right before a letter, behind a word: a slip of the finger; the comma goes and the word is reopened
            if (punctTyped && ch.isLetter() && KeyboardPrefs.commaSlip && !st.plain && word.isEmpty()) {
                val before = c.getTextBeforeCursor(40, 0)?.toString().orEmpty()
                if (before.length >= 3 && before.last() == ',' && before[before.length - 2].isLetter()) {
                    var n = 1
                    while (n < before.length && before[before.length - 1 - n].isLetter()) n++
                    val stem = before.substring(before.length - n, before.length - 1)
                    c.deleteSurroundingText(n, 0); word.append(stem); punctTyped = false
                }
            }
            if (punctTyped && KeyboardPrefs.autoSpace && !st.plain && ch.isLetter() && !spaceAfterCursor(c)) {
                c.commitText(" ", 1)
            }
            // behind a full stop, ! or ? the next sentence starts with a capital (the space is already there)
            if (dotEnd && KeyboardPrefs.autoCap && word.isEmpty() && ch.isLetter() && !st.plain) ch = ch.toString().uppercase(lang.locale).first()
            dotEnd = false
            dotFix = false
            if (word.isEmpty() && !punctTyped && ch.isLetter() && !st.plain && !emailField && !urlNow() && KeyboardPrefs.autoSpace) {
                val bt = c.getTextBeforeCursor(60, 0)?.toString().orEmpty()
                if (bt.length >= 4 && bt.last() == '.') {
                    val token = bt.takeLastWhile { !it.isWhitespace() }
                    val stem = token.dropLast(1)
                    dotFix = stem.length >= 3 && stem.all { it.isLetter() } && !stem.startsWith("www", true)
                }
            }
            punctTyped = false; lastWasSpace = false
            // the field must still hold the open word right before the cursor; if the app changed it or moved the cursor, the word is closed as it is, and a new one starts
            if (word.isNotEmpty()) {
                val tb = c.getTextBeforeCursor(word.length, 0)?.toString()
                if (tb != word.toString()) { c.finishComposingText(); word.clear(); peak = null; touchPts.clear(); target = null }
            }
            editAt = SystemClock.uptimeMillis()
            if (word.isEmpty()) { rhythm.reset(); autoApos = false }
            rhythm.onKeystroke(SystemClock.uptimeMillis())
            // an apostrophe typed by hand after the one put in on its own: the automatic one goes, the hand's one stays (never two)
            if (ch == '\'' && autoApos) { val i = word.indexOf('\''); if (i >= 0) word.deleteCharAt(i); autoApos = false }
            word.append(ch)
            target = null
            // the touch model: where this letter was touched, and the finger's drift from the key's centre is learned
            val tp = st.touch; st.touch = null
            touchPts.add(tp); if (touchPts.size > 48) touchPts.removeAt(0)
            if (tp != null) st.letterRects[KeyboardLayouts.lower(ch.toString(), st.lang)]?.let { r -> KeyboardDictionary.learnTouch(KeyboardLayouts.lower(ch.toString(), st.lang).first(), tp, r.center, r.width) }
            if (lang.code == "tr") apostropheAfterName(c)
            c.setComposingText(word, 1)
            lastCorrection = null
            if (st.shift == 1) { st.shift = 0; shiftDropAt = SystemClock.uptimeMillis() }
            updateSuggestions()
            // the words just before this one are looked at again as soon as its second letter is typed (not only when it ends): one left wrong is mended while the typing goes on
            if (word.length == 2 && KeyboardPrefs.autocorrect && KeyboardPrefs.suggestions) sweepBack()
        } else {
            // a second comma right behind a comma (or the comma and its space) is dropped: one comma stays
            if (ch == ',' && word.isEmpty() && c.getTextBeforeCursor(2, 0)?.toString()?.let { it.endsWith(",") || it == ", " } == true) return
            // a word is only mended when the space key ends it: a period, comma or bracket leaves what was typed as it is
            // a full stop behind a word of the dictionary ends a sentence (not in addresses, passwords or numbers): the space and the capital come with the next letter
            val before = word.toString().lowercase(lang.locale)
            // the names of well-known sites are not sentence ends ("youtube." goes on as "youtube.com")
            val dotOk = ch == '.' && before.length >= 3 && before !in siteNames && before !in linkStems() && KeyboardDictionary.isKnown(before) && !st.plain && !emailField && !urlNow() && KeyboardPrefs.autoSpace
            if (!finishWord(s, false, s)) c.commitText(s, 1)
            punctTyped = ch in ",;!?:" || dotOk
            dotEnd = ch in "!?" || dotOk
            // a mark behind a word (, ; : ! ? or a full stop after a known word) is followed by a space at once (not in numbers, addresses, passwords or web addresses)
            // a space is added only when it is certain: a ':' or ';' (emoticons, times, code) only behind a word of the dictionary
            val sure = ch !in ";:" || KeyboardDictionary.isKnown(before)
            if ((ch == ',' || ch in ";:!?" || dotOk) && sure && !st.plain && !emailField && !urlNow() && c.getTextBeforeCursor(2, 0)?.getOrNull(0)?.isLetter() == true && !spaceAfterCursor(c)) {
                c.commitText(" ", 1); commaSpace = true; punctTyped = false
            }
            lastWasSpace = false
            if (ch in ".!?") lastCorrection = null
            prevWord = null; prevWord2 = null
            afterText()
        }
    }

    /** Ends the word under way: commits it, corrected when the correction applies. [sep] is what the user typed after it. */
    private fun finishWord(sep: String, correct: Boolean, tail: String = ""): Boolean {
        val c = currentInputConnection ?: return false
        if (word.isEmpty()) return false
        val typed = word.toString()
        // the field no longer holds the word before the cursor (moved by the app or the user): nothing is replaced, so nothing is lost
        if (c.getTextBeforeCursor(typed.length, 0)?.toString() != typed) {
            c.finishComposingText(); word.clear(); target = null; peak = null; lastCorrection = null; return false
        }
        // a web address typed as "site.com": the full stop behind a known word (google) had started a new sentence (a space and a capital: "google. Com"); when the ending of an address
        // (com, net, org, com.tr ...) then comes, the space goes and the ending stays small
        if (!st.plain && !emailField && !st.incognito && typed.lowercase(lang.locale) in tlds) {
            val bt = c.getTextBeforeCursor(typed.length + 60, 0)?.toString().orEmpty()
            if (bt.endsWith(". $typed")) {
                val stem = bt.dropLast(typed.length + 2).takeLastWhile { !it.isWhitespace() }
                if (stem.length >= 2 && stem.all { it.isLetterOrDigit() || it == '-' || it == '.' }) {
                    c.beginBatchEdit(); c.finishComposingText(); c.deleteSurroundingText(typed.length + 1, 0); c.commitText(typed.lowercase(lang.locale), 1)
                    if (tail.isNotEmpty()) c.commitText(tail, 1)
                    c.endBatchEdit()
                    word.clear(); target = null; peak = null; lastCorrection = null; punctTyped = false; dotEnd = false; dotFix = false
                    return true
                }
            }
        }
        var out = typed
        // a word that is part of an address (after an "@") is never corrected: "gmail" and "com" stay as typed
        val inAddr = c.getTextBeforeCursor(80, 0)?.toString().orEmpty().takeLastWhile { !it.isWhitespace() }.contains('@')
        // a correction is only made to the word the bar shows in the middle for exactly this typed word; an old suggestion (the bar had not caught up with the last letters) is never used
        // a word with an apostrophe (Adana'ya) is kept as it is: the dictionary's suggestion for it has no apostrophe
        var timedOut = false
        var pending: java.util.concurrent.Future<String?>? = null
        val pwNow = prevWord; val pw2Now = prevWord2; val upNow = st.shift > 0; val codeNow = st.lang; val locNow = lang.locale; val ctxNow = lmCtx
        var t = if (inAddr || typed.contains('\'')) null else target?.takeIf { targetFor.equals(typed, true) && slotWords.getOrNull(1).equals(it, true) }
        // typing fast: the bar had no time to catch up with the word (every new letter restarts its work), so the correction is worked out right now, here, for exactly this word
        if (t == null && correct && !inAddr && typed.length >= 2 && !typed.contains('\'') && KeyboardPrefs.autocorrect && KeyboardPrefs.suggestions && !st.plain && !urlNow() && !targetFor.equals(typed, true))
            t = runCatching {
                // never longer than a few frames: the work runs on its own thread and is waited for only briefly, so typing cannot hang here. When it is not
                // done in time it is NOT thrown away: the same work goes on and mends the word the moment it is ready (lateFix), so the word is not left to be mended later
                val code = st.lang; val loc = lang.locale; val pw = prevWord; val pw2 = prevWord2; val up = st.shift > 0
                // (the work is not stopped by the next key: it is this word's correction, wanted whatever is typed after it)
                val f = corrExec.submit<String?> { KeyboardDictionary.uncancelled { compute(code, loc, typed, pw, up, pw2, ctxText = ctxNow).third } }
                // (Enter sends the text: the correction of the last word is waited for longer, so it is mended before the message goes)
                try { f.get(if (sep == "\n") 500L else 70L, java.util.concurrent.TimeUnit.MILLISECONDS) } catch (e: java.util.concurrent.TimeoutException) { pending = f; timedOut = true; null }
            }.getOrNull()
        // "word.next" typed together: a space (and a capital) after the period, unless the next word is a domain ending, ends with a dot itself, or is no word at all
        var spaceBefore = false
        if (dotFix) {
            dotFix = false
            val lw = typed.lowercase(lang.locale)
            if (!inAddr && sep != "." && typed.length >= 2 && lw !in tlds && KeyboardDictionary.isKnown(lw)) spaceBefore = true
        }
        // the hybrid correction (a setting, off by default): WM Keyboard's rules on top of Pulse's own
        if (correct && KeyboardPrefs.hybridFix && KeyboardPrefs.autocorrect && !inAddr && !st.plain && !urlNow()) t = hybridDecide(typed, t, slotWords)
        // the same word typed again soon after it was corrected: the person means it, so it is learned as a word and left alone from now on
        if (correct && t != null && !t.equals(typed, true) && typed.length >= 2 && typed.none { it.isDigit() }) {
            val lk = typed.lowercase(lang.locale)
            if (means(lk)) {
                recentFixed.remove(lk); t = null
                if (KeyboardPrefs.learn && !st.incognito) KeyboardDictionary.learnWord(typed, 4)
            }
        }
        if (t != null && !safeFix(typed, t!!)) t = null
        if (correct && KeyboardPrefs.autocorrect && !KeyboardPrefs.practicing && !st.plain && !urlNow() && (!noAuto || uriField) && t != null && !t.equals(typed, true) && !KeyboardDictionary.isKept(typed) && !KeyboardDictionary.rejectedAtLeast(typed.lowercase(lang.locale), KeyboardPrefs.undoToKeep)) out = t
        // a name typed in lower case takes its capital when the word is ended: adana becomes Adana (words that are also ordinary words do not)
        if (lang.code == "tr" && out == typed && typed.none { it.isUpperCase() } && typed.lowercase(lang.locale).let { it in KeyboardDictionary.properNouns && it !in KeyboardDictionary.commonNames })
            out = typed.replaceFirstChar { it.titlecase(lang.locale) }
        // English grammar on the word just ended: a lone "i" and its contractions, and the common contractions typed without the apostrophe
        if (lang.code == "en" && out == typed) EN_GRAMMAR[typed.lowercase(Locale.ENGLISH)]?.let { out = it }
        // an English first name or place typed in lower case is written with its capital (wendy -> Wendy, london -> London)
        if (lang.code == "en" && out == typed && typed.none { it.isUpperCase() } && typed.lowercase(Locale.ENGLISH) in KeyboardDictionary.properNamesEn && typed.lowercase(Locale.ENGLISH) !in KeyboardDictionary.commonNames)
            out = typed.replaceFirstChar { it.titlecase(Locale.ENGLISH) }
        // a brand, an app or a creator: written its own way (starbucks -> Starbucks, mcdonalds -> McDonald's, youtube -> YouTube, a letter off too);
        // in Turkish an ending after it takes its apostrophe (starbucksta -> Starbucks'ta)
        if (correct && !inAddr && !urlNow() && !st.plain && KeyboardPrefs.autocorrect && !KeyboardDictionary.isKept(typed)) {
            val lw = typed.lowercase(lang.locale)
            val known = KeyboardDictionary.isWord(lang.code, lw)
            val b = KeyboardDictionary.brandFor(typed, known) ?: KeyboardDictionary.brandFor(out, KeyboardDictionary.isWord(lang.code, out.lowercase(lang.locale)))
                ?.takeIf { KeyboardDictionary.brandKey(it) == KeyboardDictionary.brandKey(out) }
            if (b != null) out = b
            else if (lang.code == "tr" && !known) {
                // the longest brand the word starts with, and a Turkish ending after it
                val k = KeyboardDictionary.brandKey(typed)
                for (n in k.length - 1 downTo 3) {
                    val form = KeyboardDictionary.brands[k.substring(0, n)] ?: continue
                    val rest = k.substring(n)
                    if (rest in TR_ENDINGS) { out = "$form'$rest"; break }
                }
            }
        }
        if (correct && out != typed && !out.equals(typed, true)) { hybridCount(true); recentFixed[typed.lowercase(lang.locale)] = SystemClock.uptimeMillis(); recentTo[typed.lowercase(lang.locale)] = out; if (recentFixed.size > 40) recentFixed.keys.first().let { recentFixed.remove(it); recentTo.remove(it) } }
        // abbreviations and formulas typed in small letters get their capitals back (tbmm -> TBMM, tubitak -> TÜBİTAK, h2o -> H2O)
        if (correct && !inAddr && !st.plain && !st.incognito && !urlNow()) KeyboardDictionary.abbrFix(typed)?.let { out = it }
        // easter eggs: a few made-up words make the keyboard do a trick (the word itself is typed as it is)
        when (typed.lowercase(java.util.Locale.ROOT)) { "dobarrelroll", "barrelroll" -> "roll"; "pulserainbow" -> "rainbow"; "pulseflip" -> "flip"; "pulseparty" -> "party"; else -> null }?.let { st.egg = it; st.eggN++; out = typed }
        if (spaceBefore) {
            c.finishComposingText(); c.deleteSurroundingText(typed.length, 0); c.commitText(" ", 1)
            out = out.replaceFirstChar { it.titlecase(lang.locale) }
        }
        // the word and what follows it (the space or the sign) go in as one batch. The word is first closed where it stands, and only a corrected word is replaced by
        // deleting exactly what was typed: a commit that "replaces the composing text" depends on the app agreeing where that text is, and some fields (web pages,
        // editors that move the region) then wrote the sign over the word, deleted it, or put a second copy beside it
        if (spaceBefore) c.commitText(out + tail, 1)
        else {
            c.beginBatchEdit()
            c.finishComposingText()
            if (out != typed) { c.deleteSurroundingText(typed.length, 0); c.commitText(out, 1) }
            if (tail.isNotEmpty()) c.commitText(tail, 1)
            c.endBatchEdit()
        }
        // safety net: some fields drop or swallow the word in this edit. When the text before the cursor no longer holds the word, it is written back
        // (once, only when it is really missing), so a space never leaves the word gone
        runCatching {
            val got = c.getTextBeforeCursor(out.length + tail.length, 0)?.toString()
            if (got != null && got != out + tail && !got.contains(out)) {
                if (tail.isNotEmpty() && got.endsWith(tail)) c.deleteSurroundingText(tail.length, 0)
                c.commitText(out + tail, 1)
            }
        }
        if (!out.equals(typed, true)) { flashFix(c, typed, out, tail.length); flashLater(out, tail) }
        peak?.let { pk ->
            val lc = lang.locale
            val a = pk.lowercase(lc); val b = typed.lowercase(lc)
            if (out == typed && KeyboardPrefs.learn && !st.plain && !st.incognito && a != b && a.length >= 3 && b.length >= 3 && Math.abs(a.length - b.length) <= 2 &&
                (KeyboardDictionary.similar(a, b) || KeyboardDictionary.similarLoose(a, b)) && (dictCodes(st.lang).any { KeyboardDictionary.isWord(it, b) } || KeyboardDictionary.userCount(b) >= 3)) { KeyboardDictionary.learnTypo(this, a, b); learnChain(a, b) }
        }
        peak = null
        if (nameField && out.length >= 2 && !st.incognito && out.all { it.isLetter() || it == '\'' || it == '-' }) {
            val nm = out.replaceFirstChar { it.titlecase(lang.locale) }
            getSharedPreferences("pulse_kb_names", MODE_PRIVATE).let { p -> p.edit().putString("list", (listOf(nm) + p.getString("list", "").orEmpty().split('\n').filter { it.isNotBlank() && it != nm }).take(30).joinToString("\n")).apply() }
        }
        lastCorrection = if (out != typed) Correction(typed, out, sep) else null
        if (!st.incognito) { KbStats.add(this, "words"); if (out != typed) KbStats.add(this, "fixes") }
        corrAt = SystemClock.uptimeMillis()
        learnFromDelete(out)
        if (out == typed && KeyboardPrefs.learn && !st.plain && !st.incognito) KeyboardDictionary.learn(this, prevWord2, prevWord, typed)
        prevWord2 = prevWord; prevWord = out
        if (!st.incognito && !st.plain && out.length >= 2 && out.all { it.isLetter() || it == '\'' }) { recentWords.remove(out); recentWords.addFirst(out); while (recentWords.size > 6) recentWords.removeLast() }
        word.clear(); target = null; caseCycleFor = null
        // typing fast left no time to mend the word: it is mended a moment later, in its place, when nothing new has been started behind it
        if (timedOut && out == typed) lateFix(typed, sep, tail, codeNow, locNow, pwNow, pw2Now, upNow, ctxNow, pending)
        // writing a long message: a word a little further back that was left wrong and has a clear correction is mended now, in its place
        if (correct && (sep == " " || sep == "") && KeyboardPrefs.autocorrect && KeyboardPrefs.suggestions) sweepBack()
        return true
    }

    /**
     * The hybrid correction (a setting): WM Keyboard's rules on top of Pulse's own, from the word the bar found ([t0]) to the word the space key puts in (null: the word stays).
     * The space key and the bar both ask it, so the middle of the bar is always the word a space will write (a fix it is not sure of moves to the side instead).
     */
    private fun hybridDecide(typed: String, t0: String?, slots: Array<String>): String? {
        var t = t0
        val lw = typed.lowercase(lang.locale)
        val known = KeyboardDictionary.isWord(lang.code, lw) || KeyboardDictionary.isKnown(lw)
        // typed slowly and carefully: a real word is not rewritten; one that is no word at all is a slip however slowly it was typed
        if (known && rhythm.multiplier(1f) >= 1.3) t = null
        // WM Keyboard's own engine (its fuzzy search over the same word list): when both engines name the same word, the fix is sure;
        // when Pulse found nothing, WM's clear one-letter fix is taken. When they disagree Pulse's stays (it reads the sentence around the word).
        val dl = KeyboardLayouts.dict(st.lang); WmFix.warm(this, dl)
        var agree = false
        if (!known && typed.length >= 3) {
            val wm = WmFix.search(dl, lw, 3)
            val top = wm.firstOrNull()?.takeIf { it.word != lw }
            if (top != null) {
                if (t?.lowercase(lang.locale) == top.word) agree = true
                else if (t == null && top.edits <= 1 && top.word.length >= 3 && (wm.getOrNull(1)?.let { top.score - it.score >= 1.5 } ?: true)) {
                    t = if (typed[0].isUpperCase()) top.word.replaceFirstChar { it.titlecase(lang.locale) } else top.word
                }
            }
        }
        // the confidence gate (fitted for Pulse in the way of WM Keyboard's): a fix it is not sure of stays in the bar instead of replacing the word
        if (!agree) t?.let { cand ->
            if (' ' !in cand) {
                val lc = cand.lowercase(lang.locale)
                val run = slots.firstOrNull { it.isNotBlank() && !it.equals(cand, true) && !it.equals(typed, true) && it.none { ch -> ch.isWhitespace() } }?.lowercase(lang.locale)
                // a Turkish word with endings is not in the list itself (only its base): it is scored as an ordinary word of the list
                fun sc(x: String) = KeyboardDictionary.lexScore(lang.code, x).let { v -> if (v <= 0f && KeyboardDictionary.isWord(lang.code, x)) 8f else v }
                val p = CorrectionGate.probability(lw, lc, sc(lc), run, run?.let { sc(it) } ?: 0f)
                if (p < CorrectionGate.THRESHOLD && (known || sc(lc) < 6f || alike(lw, lc) < KeyboardPrefs.autoRatio / 100f)) t = null
            }
        }
        // a fix that is no listed word (a stem with endings guessed onto "timamm" -> "tinamm") gives way to a common listed word a few slips away ("tamam")
        val slow = known && rhythm.multiplier(1f) >= 1.3
        if (!known && !slow && !agree && t != null && ' ' !in t!!) {
            val lc = t!!.lowercase(lang.locale)
            if (KeyboardDictionary.lexScore(lang.code, lc) < MULTI_OVER) multiFix(lw)?.takeIf { it != lc }?.let {
                t = if (typed[0].isUpperCase()) it.replaceFirstChar { c -> c.titlecase(lang.locale) } else it
            }
        }
        // many corrections were undone lately: only a one-letter fix is made silently
        if (t != null && hybridStrict() && editDistance(typed.lowercase(lang.locale), t!!.lowercase(lang.locale)) > 1) t = null
        // never rewritten: short words, all-capital words (acronyms), words with two or more digits
        if (typed.length < 3 || (typed.length >= 2 && typed.all { !it.isLetter() || it.isUpperCase() }) || typed.count { it.isDigit() } >= 2) t = null
        else if (!known && t == null) {
            // a letter held down too long: "helllo" -> "hello"
            val two = lw.replace(Regex("(.)\\1{2,}"), "$1$1"); val one = lw.replace(Regex("(.)\\1{2,}"), "$1")
            t = when { two != lw && KeyboardDictionary.isKnown(two) -> two; one != lw && KeyboardDictionary.isKnown(one) -> one; else -> null }
            // a missed space: two known words run together ("nasılsınbugün" -> "nasılsın bugün"), the split nearest the middle wins
            // and only two words that are written together somewhere: a long word missing from the list ("beğenemedin", "hacettepe") is not split
            // (the shortest part is a setting, 4 letters by default; a part that is an ending, "sana" of "baksana", is never split off, and a word with endings stays whole)
            val mp = KeyboardPrefs.splitMin.coerceIn(2, 8)
            if (t == null && KeyboardPrefs.splitOn && lw.length >= maxOf(5, mp * 2) && !(lang.code == "tr" && KeyboardDictionary.trSuffixed(lw))) {
                t = (mp..lw.length - mp).sortedBy { kotlin.math.abs(it - lw.length / 2) }
                    .firstOrNull { i ->
                        val a = lw.substring(0, i); val b = lw.substring(i)
                        KeyboardDictionary.isKnown(a) && KeyboardDictionary.isKnown(b) && !KeyboardDictionary.endingLike(b) &&
                            (a.length >= 4 || KeyboardDictionary.isShortWord(a)) && (b.length >= 4 || KeyboardDictionary.isShortWord(b)) && KeyboardDictionary.pairBoost(a, b) > 0f
                    }
                    ?.let { i -> lw.substring(0, i) + " " + lw.substring(i) }
            }
            // several slips in one word ("rşyler", "isiyyprum", "fslna"): nothing above reaches them, so a common listed word a little further away is taken
            // when it is clearly the likeliest one
            // (the whole word is read from its touches first: it reaches slips in the base and in the ending of a Turkish word at once)
            if (t == null && !slow && !hybridStrict() && KeyboardLayouts.dict(st.lang) == "tr") t = KeyboardDictionary.thumbFix(lw, lastTc?.takeIf { it.first == typed }?.second, prevWord?.lowercase(lang.locale))
            if (t == null && !slow && !hybridStrict()) t = multiFix(lw)
            // still nothing, and it is no word: the likeliest listed word that is the chosen share alike (78% by default) is put in, the one the bar shows
            if (t == null) t = likeFix(lw, typed)
            if (t != null && typed[0].isUpperCase()) t = t!!.replaceFirstChar { it.titlecase(lang.locale) }
        }
        return t
    }

    /** How much alike two words are, 0..1: the letters that need no change, marks and dots left out of it (s and ş are one). */
    private fun alike(a: String, b: String): Float {
        val x = String(CharArray(a.length) { KeyboardDictionary.fold(a[it]) }); val y = String(CharArray(b.length) { KeyboardDictionary.fold(b[it]) })
        return 1f - CorrectionGate.dist(x, y) / maxOf(x.length, y.length, 1).toFloat()
    }

    /** The listed word most likely meant by [lw], a word no list knows: at least the chosen share alike, the common ones first. */
    private fun likeFix(lw: String, typed: String): String? {
        if (lw.length !in 4..24 || lw.any { !it.isLetter() } || Regex("(\\p{L})\\1\\1").containsMatchIn(lw)) return null
        if (lw in KeyboardDictionary.properNouns || KeyboardDictionary.userCount(lw) >= 2 || MULTI_SPOKEN.any { lw.endsWith(it) }) return null
        val need = KeyboardPrefs.autoRatio / 100f; val code = st.lang; val tr = KeyboardLayouts.dict(code) == "tr"
        fun score(w: String) = KeyboardDictionary.lexScore(code, w).let { v -> if (v <= 0f && KeyboardDictionary.isWord(code, w)) 7f else v }
        fun ok(w: String) = w != lw && ' ' !in w && kotlin.math.abs(w.length - lw.length) <= (if (lw.length >= 8) 2 else 1) && alike(lw, w) >= need && !KeyboardDictionary.isBanned(w) && KeyboardDictionary.rejectCount(lw, w) == 0
        if (tr) runCatching { KeyboardDictionary.thumbReads(lw, lastTc?.takeIf { it.first == typed }?.second, prevWord?.lowercase(lang.locale)) }.getOrDefault(emptyList()).firstOrNull { ok(it.word) && score(it.word) >= 6f }?.let { return it.word }
        return runCatching { KeyboardDictionary.correct(code, lw, if (lw.length >= 8) MULTI_REACH_LONG else MULTI_REACH, null) }.getOrDefault(emptyList())
            .filter { ok(it.word) && score(it.word) >= 6f }.map { it.word to score(it.word) + 2f * KeyboardDictionary.userCount(it.word).coerceAtMost(4) - 5f * it.cost }.sortedByDescending { it.second }.distinctBy { it.first }.take(2)
            // two words about as likely: neither is put in, both stay in the bar
            .let { l -> l.firstOrNull()?.takeIf { l.size < 2 || it.second - l[1].second >= LIKE_MARGIN }?.first }
    }

    /** The word a space would put in for [typed] (the space key's own rules on the bar's fix [t0]), or null when the word would stay as typed. Runs off the main thread. */
    private fun barDecide(typed: String, t0: String?, words: Array<String>, hybrid: Boolean): String? {
        var t = if (hybrid) hybridDecide(typed, t0, words) else t0
        if (t != null && !safeFix(typed, t)) t = null
        if (t != null && (t.equals(typed, true) || KeyboardDictionary.isKept(typed) || KeyboardDictionary.rejectedAtLeast(typed.lowercase(lang.locale), KeyboardPrefs.undoToKeep))) t = null
        return t
    }

    /** The bar of [r] with [dec] in the middle (the word a space will write) or, when the space will keep the word, the typed word in the middle and the fix at the left. */
    private fun realign(typed: String, r: Triple<List<String>, Array<String>, String?>, dec: String?): Triple<List<String>, Array<String>, String?> {
        val fix = r.third
        if (dec.equals(fix, true)) return r
        val rightShown = r.first.getOrElse(2) { "" }; val rightWord = r.second.getOrElse(2) { "" }
        return if (dec == null) Triple(listOf(fix.orEmpty(), typed, rightShown), arrayOf(fix.orEmpty(), typed, rightWord), null)
        else Triple(listOf("\"$typed\"", dec, if (rightWord.equals(dec, true)) "" else rightShown), arrayOf(typed, dec, if (rightWord.equals(dec, true)) "" else rightWord), dec)
    }

    /**
     * A word with two or three slips: the listed word within [MULTI_REACH] (more for a long word) that is common (list score [MULTI_MIN_SCORE] up)
     * and ahead of the next one by [MULTI_MARGIN] after its cost is taken off. Measured on a person's own chat (2,400 such slips): 27% -> 49% mended, the wrong mends 20% -> 16%.
     * Names, the spoken future and present forms ("olcaz", "geliyom") and a word more than a letter longer or shorter are left alone.
     */
    private fun multiFix(lw: String): String? {
        if (lw.length < 5 || lw.length > 24 || Regex("(\\p{L})\\1\\1").containsMatchIn(lw)) return null
        if (lw in KeyboardDictionary.properNouns || MULTI_SPOKEN.any { lw.endsWith(it) }) return null
        val code = st.lang
        val reach = if (lw.length >= 8) MULTI_REACH_LONG else MULTI_REACH
        val ranked = runCatching { KeyboardDictionary.correct(code, lw, reach, null) }.getOrDefault(emptyList()).asSequence()
            .filter { it.word != lw && it.cost <= reach && kotlin.math.abs(it.word.length - lw.length) <= 1 && ' ' !in it.word && !KeyboardDictionary.isBanned(it.word) && KeyboardDictionary.rejectCount(lw, it.word) < KeyboardPrefs.undoToKeep }
            .map { it to KeyboardDictionary.lexScore(code, it.word) }.filter { it.second >= MULTI_MIN_SCORE }
            .map { (c, lx) -> c.word to lx - 3f * c.cost }
            .sortedByDescending { it.second }.distinctBy { it.first }.take(2).toList()
        // WM Keyboard's engine, given three edits on a long word, reads the same slips another way ("isiyyprum" -> "istiyorum", "bilnyşorum" -> "biliyorum"):
        // when both name the same word it is taken even with a smaller lead; when Pulse's finds none, WM's clear winner is
        val deep = wmDeep(lw)
        val best = ranked.firstOrNull() ?: return deep?.takeIf { alike(lw, it) >= MULTI_ALIKE }
        if (alike(lw, best.first) < MULTI_ALIKE) return null
        if (deep == best.first) return best.first
        if (ranked.size > 1 && best.second - ranked[1].second < MULTI_MARGIN) return null
        return best.first
    }

    /** WM's best reading of [lw] with two or three slips: a common listed word, at most a letter longer or shorter, ahead of the next by [MULTI_MARGIN]. */
    private fun wmDeep(lw: String): String? {
        val wm = WmFix.searchDeep(KeyboardLayouts.dict(st.lang), lw, 3, if (lw.length >= 8) 3 else 2)
        val top = wm.firstOrNull() ?: return null
        if (top.word == lw || top.edits < 2 || kotlin.math.abs(top.word.length - lw.length) > 1 || ' ' in top.word) return null
        if (wm.getOrNull(1)?.let { top.score - it.score < MULTI_MARGIN } == true) return null
        if (KeyboardDictionary.isBanned(top.word) || KeyboardDictionary.rejectCount(lw, top.word) >= KeyboardPrefs.undoToKeep) return null
        if (KeyboardDictionary.lexScore(st.lang, top.word) < MULTI_MIN_SCORE) return null
        return top.word
    }

    private fun shortFix(lt: String, lf: String): Boolean {
        if (lf.length !in 3..4 || KeyboardDictionary.isKnown(lt) || KeyboardDictionary.userCount(lt) >= 2 || KeyboardDictionary.isKept(lt)) return false
        if (KeyboardDictionary.typoFix(this, lt) == lf) return true
        if (lf.length != 3) return false
        val codes = dictCodes(st.lang)
        return codes.any { KeyboardDictionary.lexScore(it, lf) >= 8f } &&
            codes.any { code -> runCatching { KeyboardDictionary.correct(code, lt, .65f, null) }.getOrDefault(emptyList()).any { it.word == lf && it.cost <= .65f } }
    }

    /**
     * The one rule every silent correction passes (the word typed, the word it would become):
     * a word of 1-2 letters is never changed (3 letters only by [shortFix]); a space is never taken away (two words are never glued into one); a split gives two words of 4+ letters each;
     * a word further back ([back]) is only changed when the fix is one letter off and a word of the dictionary (about 90% sure).
     */
    private fun safeFix(typed: String, fix: String, back: Boolean = false): Boolean {
        val letters = typed.count { it.isLetter() }
        // a three-letter word is changed only when it is no word at all and one cheap slip off a common one ("bne" -> "ben", "eşy" -> "şey",
        // "çko" -> "çok"): these were a sixth of all the slips in a person's chat, and were never corrected
        if (letters == 3 && !back && ' ' !in fix.trim()) return shortFix(typed.lowercase(lang.locale).trim(), fix.lowercase(lang.locale).trim())
        if (letters < 4) return false
        if (fix.count { it == ' ' } < typed.count { it == ' ' }) return false
        if (fix.filter { !it.isWhitespace() }.length < typed.filter { !it.isWhitespace() }.length - 2) return false
        if (' ' in fix.trim()) {
            val parts = fix.trim().split(' ').filter { it.isNotBlank() }
            // (the shortest part is the split setting, 4 letters by default; a part under four letters is one of the short everyday words)
            if (parts.size != 2 || parts.any { p -> p.count { it.isLetter() } < minOf(4, KeyboardPrefs.splitMin) || (p.length < 4 && !KeyboardDictionary.isShortWord(p)) }) return false
        }
        // a word of any of the keyboard's languages (or one the person uses) is never silently changed into another word ("geldi" > "held", "oto" > "to"),
        // unless this exact slip was taught (picked or written down by the person)
        run {
            val lt = typed.lowercase(lang.locale).trim()
            val lf = fix.lowercase(lang.locale).trim()
            if (' ' !in lt && KeyboardDictionary.typoFix(this, lt) != lf &&
                (dictCodes(st.lang).any { KeyboardDictionary.isWord(it, lt) } || KeyboardDictionary.userCount(lt) >= 2 || KeyboardDictionary.isKept(lt))) return false
        }
        // a root that is not itself in the list but begins real words ("geliyo", "anlat"): it was meant, it is left as typed
        run {
            val lt = typed.lowercase(lang.locale).trim()
            if (lt.length >= 4 && ' ' !in lt && dictCodes(st.lang).none { KeyboardDictionary.isWord(it, lt) } &&
                dictCodes(st.lang).any { code -> runCatching { KeyboardDictionary.complete(code, lt, 3) }.getOrDefault(emptyList()).any { c -> c.word.length > lt.length } }) return false
        }
        if (back) {
            val lf = fix.lowercase(lang.locale); val lt = typed.lowercase(lang.locale)
            if (editDistance(lt, lf) > 1) return false
            if (dictCodes(st.lang).none { KeyboardDictionary.isWord(it, lf) }) return false
        }
        return true
    }

    private val swept = LinkedHashMap<String, Int>()

    /**
     * Looks at the words just before the one that was ended (the last three): a word that is no word of the list, nothing like a name or a code, and has a clear correction is mended in
     * place with the same highlight as any other correction. A word is looked at once (a word the person put back is never touched again).
     */
    private fun sweepBack() {
        val c = currentInputConnection ?: return
        if (st.plain || urlNow() || emailField || KeyboardPrefs.practicing || st.incognito) return
        val before = c.getTextBeforeCursor(140, 0)?.toString() ?: return
        val ms = Regex("\\p{L}+").findAll(before.dropLast(1)).toList()
        // the word just ended is the last one; the three before it are the candidates
        val cands = ms.dropLast(1).takeLast(4)
        val codeNow = st.lang; val locNow = lang.locale
        for (m in cands) {
            val w = m.value
            val lw = w.lowercase(locNow)
            if (w.length < 3 || w.any { it.isUpperCase() } || KeyboardDictionary.isKept(w)) continue
            val end = m.range.last + 1
            // a word followed by a single space, which is what lateFix looks for
            if (before.getOrNull(end) != ' ') continue
            if (dictCodes(codeNow).any { KeyboardDictionary.isWord(it, lw) || KeyboardDictionary.inLexicon(it, lw) } || KeyboardDictionary.userCount(lw) > 0) continue
            val key = lw + "|" + before.substring(maxOf(0, m.range.first - 10), m.range.first)
            // a word is looked at up to three times: while the next word starts, when it ends, and a few words later (more of the sentence to go on)
            val seen = swept[key] ?: 0
            if (seen >= 3) continue
            swept[key] = seen + 1
            if (swept.size > 300) swept.remove(swept.keys.first())
            val ctx = before.substring(0, m.range.first)
            val words = Regex("\\p{L}+").findAll(ctx).map { it.value }.toList()
            lateFix(w, " ", " ", codeNow, locNow, words.lastOrNull(), words.getOrNull(words.size - 2), false, ctx, back = true)
        }
    }

    /** Works the correction out for a word that was left uncorrected (typing fast) and puts it in its place, only when the text before the cursor still ends with it and no word is open. */
    /** Counts the fields and the sends: a late correction belongs to the field and the moment it was started in, never to a later one (a sent message, a new field). */
    private var editEpoch = 0

    private fun lateFix(typed: String, sep: String, tail: String, code: String, loc: Locale, pw: String?, pw2: String?, up: Boolean, ctx: String = lmCtx, pending: java.util.concurrent.Future<String?>? = null, back: Boolean = false) {
        if (!KeyboardPrefs.autocorrect || !KeyboardPrefs.suggestions) return
        val sweeping = back
        val epoch = editEpoch
        scope.launch {
            // the work that was already running goes on (nothing is started again); a new run only when there was none
            val fix = withContext(Dispatchers.Default) {
                runCatching { if (pending != null) pending.get(3, java.util.concurrent.TimeUnit.SECONDS) else KeyboardDictionary.uncancelled { compute(code, loc, typed, pw, up, pw2, ctxText = ctx).third } }.getOrNull()
            } ?: return@launch
            if (epoch != editEpoch) return@launch
            // a correction that is ready long after the last key (the typing is over: the message may be on its way out) is dropped: it only mends words while they are being typed
            if (SystemClock.uptimeMillis() - editAt > 2500L) return@launch
            val lo = typed.lowercase(loc); val fl = fix.lowercase(loc)
            if (!safeFix(typed, fix, back = sweeping)) return@launch
            if (fl == lo || KeyboardDictionary.isKept(typed) || KeyboardDictionary.rejectedAtLeast(lo, KeyboardPrefs.undoToKeep)) return@launch
            val key = typed + tail
            // the word is mended where it stands, at once: while the next word is being typed too (its letters, still open, are put back behind the mended word
            // as the open word), or when the next word is closed. Only when something else is going on (a selection, another edit) does it wait a moment.
            var tries = 0
            while (tries++ < 30) {
                // a send or a new field since the word was typed: the fix is dropped, the text stays as it was sent
                if (epoch != editEpoch) return@launch
                val c = currentInputConnection ?: return@launch
                if (st.plain) return@launch
                val before = c.getTextBeforeCursor(160, 0)?.toString() ?: return@launch
                if (before.isEmpty()) return@launch   // an empty field: the message was sent, nothing is written into it
                val at = before.lastIndexOf(key)
                if (at < 0) return@launch
                // the word must stand on its own (never the end of a longer word: "seve " is not "ve "), or two words would be glued together
                if (at > 0 && !before[at - 1].isWhitespace() && before[at - 1] !in ".,;:!?(\"'") return@launch
                val rest = before.substring(at + key.length)
                if (rest.length > 60) return@launch
                val open = word.toString()
                if (open.isEmpty() || rest == open) {
                    c.beginBatchEdit(); c.deleteSurroundingText(key.length + rest.length, 0); c.commitText(fix + tail, 1)
                    if (rest.isNotEmpty()) { if (open.isEmpty()) c.commitText(rest, 1) else c.setComposingText(open, 1) }
                    c.endBatchEdit()
                    flashFix(c, typed, fix, tail.length + rest.length)
                    if (rest.isEmpty()) flashLater(fix, tail)
                    if (!st.incognito) KbStats.add(this@PulseKeyboardService, "fixes")
                    if (rest.isEmpty()) { lastCorrection = Correction(typed, fix, sep); corrAt = SystemClock.uptimeMillis() }
                    return@launch
                }
                kotlinx.coroutines.delay(60)
            }
        }
    }

    /**
     * The mended word lights up for a moment in the text field (the field's own highlight of a correction), so a word mended while the typing goes on is seen.
     * [after] is how many characters stand between the end of the word and the cursor.
     */
    private fun flashFix(c: android.view.inputmethod.InputConnection, old: String, new: String, after: Int) {
        // the grey behind the word takes the place of the phone's blue flash (both at once was a long blue band)
        if (!KeyboardPrefs.fixFlash || KeyboardPrefs.fixSelect) return
        runCatching {
            val end = (if (android.os.Build.VERSION.SDK_INT >= 31) c.getSurroundingText(1, 0, 0)?.let { it.offset + it.selectionStart } else null)
                ?: c.getExtractedText(smallExtract(), 0)?.let { it.startOffset + it.selectionStart } ?: return
            val at = end - after - new.length
            if (at >= 0) c.commitCorrection(android.view.inputmethod.CorrectionInfo(at, old, new))
        }
    }

    // ---- the mended word is selected for a moment (it shows highlighted, as if picked), then the cursor goes back behind it -------------------------------------------
    private var flash: IntArray? = null   // start, end of the word and where the cursor goes back to
    private var flashWord: String? = null  // the word shown with the grey behind it (put back plain when the moment ends)
    private val flashHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val flashEnd = Runnable { endFlash() }
    private val pauseHandler = android.os.Handler(android.os.Looper.getMainLooper())

    /** Puts the cursor back where it was (any key does this first, so a typed letter never replaces the highlighted word). */
    private fun endFlash() {
        pauseHandler.removeCallbacksAndMessages(null)   // every key cancels the correction that waits for a pause in the typing
        val f = flash ?: return
        flash = null; flashHandler.removeCallbacks(flashEnd)
        runCatching {
            val c = currentInputConnection ?: return@runCatching
            // the soft grey behind the word goes: the same word again without it, closed where it is, and the cursor back where it was
            val w = flashWord
            if (w != null) { c.beginBatchEdit(); c.setComposingRegion(f[0], f[1]); c.setComposingText(w, 1); c.finishComposingText(); c.setSelection(f[2], f[2]); c.endBatchEdit() }
            else c.setSelection(f[2], f[2])
            selStart = f[2]; selEnd = f[2]
        }
        flashWord = null
    }

    /** After the key's work is done: the corrected [word] (with [tail] behind it, at the cursor) lights up for most of a second. */
    private fun flashLater(word: String, tail: String) {
        if (!KeyboardPrefs.fixSelect || st.plain) return
        flashHandler.post {
            runCatching {
                val c = currentInputConnection ?: return@post
                endFlash()
                if (c.getSelectedText(0)?.isNotEmpty() == true) return@post
                // the text before the cursor is still exactly the word and what followed it: nothing new was typed meanwhile
                val before = c.getTextBeforeCursor(word.length + tail.length, 0)?.toString() ?: return@post
                if (before != word + tail) return@post
                val end = (if (android.os.Build.VERSION.SDK_INT >= 31) c.getSurroundingText(1, 0, 0)?.let { it.offset + it.selectionStart } else null)
                    ?: c.getExtractedText(smallExtract(), 0)?.let { it.startOffset + it.selectionStart } ?: return@post
                val ws = end - tail.length - word.length
                if (ws < 0) return@post
                // a short, soft grey behind the word (the field's selection was a long, bright blue): the word is put back with a light background for a moment
                val tint = android.text.SpannableString(word).apply { setSpan(android.text.style.BackgroundColorSpan(0x40909090), 0, word.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
                c.beginBatchEdit()
                val ok = c.setComposingRegion(ws, ws + word.length) && c.setComposingText(tint, 1)
                c.setSelection(end, end)
                c.endBatchEdit()
                if (ok) {
                    flash = intArrayOf(ws, ws + word.length, end); flashWord = word
                    flashHandler.postDelayed(flashEnd, 450L)
                }
            }
        }
    }

    /**
     * The typing stops with a word that can only be a slip (nothing is spelled with its letters, and the middle suggestion is a clear correction): a third of a second later it is
     * mended without a space, so a message sent with the app's own button (not the keyboard's Enter) goes out corrected too. A word that is still the start of a real word is left.
     */
    private fun schedulePauseFix(typed: String, fix: String?, code: String, loc: Locale) {
        pauseHandler.removeCallbacksAndMessages(null)
        // a word is mended only when the space key ends it: a pause in the typing (or anything else) never changes what was written
        if (true) return
        if (fix == null || !KeyboardPrefs.pauseFix || !KeyboardPrefs.autocorrect || typed.length < 4 || st.plain || urlNow() || emailField || KeyboardPrefs.practicing) return
        if (KeyboardDictionary.complete(dictCodes(code).first(), typed.lowercase(loc), 1).isNotEmpty()) return
        pauseHandler.postDelayed({
            if (word.toString() == typed && target != null && targetFor.equals(typed, true)) { finishWord("", true); afterText() }
        }, 350L)
    }

    private fun afterText() { updateCaps(); updateSuggestions() }
    /** A delete key event reaches the app's field a moment later: the bar and the capital are drawn again once it has, so an emptied field is not left with the old words. */
    private val refreshRun = Runnable { updateCaps(); updateSuggestions() }
    private fun refreshSoon() { quickExpiry.removeCallbacks(refreshRun); quickExpiry.postDelayed(refreshRun, 80L) }

    override fun space() {
        endFlash()
        val c = currentInputConnection ?: return
        // the text-and-art box takes the space before anything touches the app's field
        if (artTyping()) { st.artIn += " "; return }
        termKey(' ')
        captureEmail(c); commitNumber(); learnLink(c)
        st.emojiQuery?.let { if (st.panel == "emoji") { if (it.isNotEmpty() && !it.endsWith(" ")) st.emojiQuery = "$it "; return } }
        st.noteDraft?.let { if (st.panel == "notes" || KbSidePad.typing) { st.noteDraft = "$it "; return } }
        if (st.clipName != null && st.panel == "clip") return
        st.clipQuery?.let { if (st.panel == "clip") { if (it.isNotEmpty() && !it.endsWith(" ")) st.clipQuery = "$it "; return } }
        if (st.panel == "vault") return
        if (st.trans) { if (st.transIn.isNotEmpty() && !st.transIn.endsWith(" ")) st.transIn += " "; return }
        val now = SystemClock.uptimeMillis()
        if (word.isEmpty() && lastWasSpace && KeyboardPrefs.quickPeriod && !st.plain && now - spaceTap < 600) {
            val before = c.getTextBeforeCursor(2, 0)
            if (before != null && before.length == 2 && before[1] == ' ' && before[0].isLetterOrDigit()) {
                c.deleteSurroundingText(1, 0); c.commitText(". ", 1)
                lastWasSpace = false; punctTyped = false; afterText(); return
            }
        }
        // the predicted word is only added when the field really ends in the word we remember (not after a sign, a deleted word, a paste or a moved cursor):
        // otherwise Space would write words the user never asked for
        if (word.isEmpty() && KeyboardPrefs.quickPrediction && !st.plain && slotWords[1].isNotEmpty() && prevWord != null && c.getSelectedText(0).isNullOrEmpty()) {
            val pwQ = prevWord ?: ""
            val tail = c.getTextBeforeCursor(pwQ.length + 1, 0)?.toString().orEmpty()
            val ends = pwQ.isNotEmpty() && tail.length == pwQ.length + 1 && tail.last() == ' ' && tail.dropLast(1).equals(pwQ, true)
            if (ends && !punctTyped) {
                c.commitText(slotWords[1] + " ", 1); prevWord = slotWords[1]; lastWasSpace = true; spaceTap = now; afterText(); return
            }
        }
        // the correction and the space go in as one edit, so the field never shows the word gone for a moment
        if (!finishWord(" ", true, " ")) c.commitText(" ", 1)
        lastWasSpace = true; spaceTap = now; punctTyped = false
        afterText()
    }

    override fun enter() {
        endFlash()
        val c = currentInputConnection ?: return
        termKey('\n')
        st.noteDraft?.let { if (st.panel == "notes" || KbSidePad.typing) { st.noteDraft = it + "\n"; return } }
        if (st.clipName != null && st.panel == "clip") { clipShortcutSave(); return }
        if (st.clipQuery != null && st.panel == "clip") return
        if (st.panel == "vault") return
        if (st.trans) { transOp("apply"); return }
        if (artTyping()) return
        captureEmail(c); commitNumber()
        runCatching { trackLogin() }
        // Enter (send) ends the word as it stands: only the space key mends a word; a correction still being worked out for an earlier word is dropped
        editEpoch++
        finishWord("\n", false)
        if (st.enter != "newline") {
            val info = currentInputEditorInfo
            c.performEditorAction(info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_DONE)
        } else sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        lastWasSpace = false; punctTyped = false; prevWord = null
        afterText()
    }

    /**
     * The keys write into the text-and-art box: while its page is on screen, or while its own keys are up. The keys' screen is
     * checked from the state itself, because the page it replaces can clear [KbState.artOn] after the keys' screen has set it.
     */
    private fun artTyping() = st.artOn || (st.artKeys && st.panel == "emoji" && st.emojiTab == 11 && st.emojiQuery == null)

    override fun backspace() {
        endFlash()
        val c = currentInputConnection ?: return
        termKey('\b')
        st.emojiQuery?.let { if (st.panel == "emoji") { st.emojiQuery = it.dropLast(1); return } }
        st.noteDraft?.let { if (st.panel == "notes" || KbSidePad.typing) { st.noteDraft = it.dropLast(1); return } }
        st.clipName?.let { if (st.panel == "clip") { st.clipName = it.dropLast(1); return } }
        st.clipQuery?.let { if (st.panel == "clip") { st.clipQuery = it.dropLast(1); return } }
        if (st.panel == "vault") { st.vaultQuery = st.vaultQuery.dropLast(1); refreshVault(); return }
        if (st.trans && st.transIn.isNotEmpty()) { st.transIn = st.transIn.dropLast(1); scheduleTrans(); return }
        if (artTyping()) { if (st.artIn.isNotEmpty()) st.artIn = st.artIn.dropLast(1); return }
        lastWasSpace = false
        numPending = null
        lastGlide?.let { g ->
            val before = c.getTextBeforeCursor(g.length + 1, 0)?.toString()
            lastGlide = null
            if (before == "$g ") { c.deleteSurroundingText(g.length + 1, 0); afterText(); return }
        }
        // right after an automatic correction, Backspace takes it back: the word as it was typed opens again, and that correction is remembered as unwanted,
        // so the same word is not corrected the same way the next time
        val lc = lastCorrection
        // only a correction made by the space key is taken back: a comma or full stop is deleted by itself
        if (lc != null && lc.sep == " " && word.isEmpty() && c.getSelectedText(0).isNullOrEmpty()) {
            val n = lc.corrected.length + lc.sep.length
            if (c.getTextBeforeCursor(n, 0)?.toString() == lc.corrected + lc.sep) {
                lastCorrection = null
                if (!st.incognito) KeyboardDictionary.reject(this, lc.original, lc.corrected)
                if (!st.incognito) KbStats.add(this, "undone"); hybridCount(false)
                c.beginBatchEdit(); c.deleteSurroundingText(n, 0); c.setComposingText(lc.original, 1); c.endBatchEdit()
                editAt = SystemClock.uptimeMillis()
                word.append(lc.original); touchPts.clear(); target = null; peak = null
                updateSuggestions(); return
            }
        }
        if (word.isNotEmpty()) {
            editAt = SystemClock.uptimeMillis()
            if (peak == null && word.length >= 3) peak = word.toString()
            word.deleteCharAt(word.length - 1)
            if (touchPts.isNotEmpty()) touchPts.removeAt(touchPts.size - 1)
            if (word.isEmpty()) c.commitText("", 1) else c.setComposingText(word, 1)
            lastCorrection = null; target = null
            updateCaps(); updateSuggestions(); return
        }
        // the space right behind a word goes: the word is open again, with its suggestions
        val tb = c.getTextBeforeCursor(60, 0)?.toString().orEmpty()
        if (tb.length >= 2 && tb.last() == ' ' && tb[tb.length - 2].isLetter() && c.getSelectedText(0).isNullOrEmpty() && !st.plain && KeyboardPrefs.suggestions) {
            val w = tb.dropLast(1).takeLastWhile { it.isLetter() || it == '\'' }
            if (w.isNotEmpty() && w.length < 40) {
                val before = tb.dropLast(1 + w.length).trimEnd().takeLastWhile { it.isLetter() || it == '\'' }
                c.beginBatchEdit(); c.deleteSurroundingText(w.length + 1, 0); c.setComposingText(w, 1); c.endBatchEdit()
                word.setLength(0); word.append(w); touchPts.clear(); target = null; lastCorrection = null
                prevWord = before.ifEmpty { null }?.let { KeyboardLayouts.lower(it, st.lang) }
                updateCaps(); updateSuggestions(); return
            }
        }
        if (commaSpace && tb.length >= 2 && tb.last() == ' ' && tb[tb.length - 2] in ",;:!?." && c.getSelectedText(0).isNullOrEmpty()) { commaSpace = false; c.deleteSurroundingText(1, 0); dotEnd = false; dotFix = false; punctTyped = false }
        else if (c.getSelectedText(0)?.isNotEmpty() == true) c.commitText("", 1)
        else {
            // an emoji (two UTF-16 halves, a skin tone, a ZWJ family, a flag) goes whole: a DEL key event per half, sent fast, could
            // leave one half behind, which the app shows as "?"
            val g = lastGrapheme(tb)
            if (g.length > 1) c.deleteSurroundingText(g.length, 0) else sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
        // text was deleted that the remembered words may have belonged to: they are forgotten, so no old prediction is written back
        prevWord = null; prevWord2 = null; lastCorrection = null; lastGlide = null
        updateCaps(); updateSuggestions(); refreshSoon()
    }

    // ---- keys of the keyboard ----------------------------------------------------------------------------------------------------------------------

    private var lastShiftTap = 0L
    /** the shift is on only because a sentence began (not pressed); the tap that turns it off then counts as the first of a caps-lock double tap */
    private var autoShift = false
    private var autoOffTap = false
    /** The open word Shift was tapped on (the bar shows its other cases), or null. */
    private var caseCycleFor: String? = null

    override fun shift() {
        // one tap: the next letter is capital; a tap again turns it off. Two quick taps (the second within 400 ms of the first) turn on caps lock; a tap turns it off again.
        // When the capital came by itself at a sentence start, the first tap turns it off and a second quick tap makes caps lock, as if the user had pressed shift twice
        val now = android.os.SystemClock.uptimeMillis()
        val quick = now - lastShiftTap < 400
        val wasAuto = st.shift == 1 && autoShift
        st.shift = when {
            st.shift == 2 -> 0
            st.shift == 1 && quick -> 2
            st.shift == 0 && quick && autoOffTap -> 2
            st.shift == 0 -> 1
            else -> 0
        }
        autoOffTap = wasAuto && st.shift == 0
        autoShift = false
        lastShiftTap = now
        // the cursor stands at the end of a word: the bar offers that word in the other cases (one tap Selam, caps lock SELAM, and small letters for a word in capitals)
        caseCycleFor = if (word.isNotEmpty() && word.any { it.isLetter() } && st.shift > 0) word.toString() else null
        // the bar follows the shift key at once: an open word shows (or drops) its capital-letter form, and with no word open the next words (portakal) turn to capitals (Portakal)
        updateSuggestions()
    }

    override fun page(p: Int) { finishWord("", false); st.page = p; st.panel = "keys"; if (p == 0) updateCaps() }

    override fun emojiPanel() { finishWord("", false); st.emojiQuery = null; if (st.panel != "emoji") st.emojiTab = if (st.recents.isEmpty()) 1 else 0; st.panel = if (st.panel == "emoji") "keys" else "emoji"; st.toolbar = false }

    override fun lang() {
        val l = KeyboardPrefs.langList()
        finishWord("", false)
        st.lang = l[(l.indexOf(st.lang) + 1).mod(l.size)]
        KeyboardPrefs.setLastLang(this, st.lang)
        scope.launch(Dispatchers.IO) { KeyboardDictionary.load(this@PulseKeyboardService, st.lang); withContext(Dispatchers.Main) { updateSuggestions() } }
        if (KeyboardPrefs.perAppLang) currentInputEditorInfo?.packageName?.let { pk -> getSharedPreferences("pulse_kb_perapp", MODE_PRIVATE).edit().putString(pk, st.lang).apply() }
    }

    // ---- autofill inside the bar (Android 11+): the password manager's suggestions, drawn by the system -----------------------------------------------

    @androidx.annotation.RequiresApi(30)
    override fun onCreateInlineSuggestionsRequest(uiExtras: android.os.Bundle): android.view.inputmethod.InlineSuggestionsRequest? {
        if (!KeyboardPrefs.inlineAutofill) return null
        val d = resources.displayMetrics.density
        // white text on a transparent chip: the keyboard draws the grey rounded back behind it
        val chip = androidx.autofill.inline.common.ViewStyle.Builder().setBackgroundColor(android.graphics.Color.TRANSPARENT).build()
        val title = androidx.autofill.inline.common.TextViewStyle.Builder().setTextColor(android.graphics.Color.WHITE).build()
        val sub = androidx.autofill.inline.common.TextViewStyle.Builder().setTextColor(0xFFBBBBBB.toInt()).build()
        val styles = androidx.autofill.inline.UiVersions.newStylesBuilder().addStyle(androidx.autofill.inline.v1.InlineSuggestionUi.newStyleBuilder()
            .setChipStyle(chip).setTitleStyle(title).setSubtitleStyle(sub).build()).build()
        val spec = android.widget.inline.InlinePresentationSpec.Builder(android.util.Size((100 * d).toInt(), (38 * d).toInt()), android.util.Size((260 * d).toInt(), (42 * d).toInt())).setStyle(styles).build()
        return android.view.inputmethod.InlineSuggestionsRequest.Builder(listOf(spec)).setMaxSuggestionCount(12).build()
    }

    @androidx.annotation.RequiresApi(30)
    override fun onInlineSuggestionsResponse(response: android.view.inputmethod.InlineSuggestionsResponse): Boolean = try { inlineResponse(response) } catch (e: Throwable) { st.inline = emptyList(); false }

    @androidx.annotation.RequiresApi(30)
    private fun inlineResponse(response: android.view.inputmethod.InlineSuggestionsResponse): Boolean {
        val list = response.inlineSuggestions
        if (list.isEmpty()) { inlineAll = emptyList(); st.inline = emptyList(); return false }
        val d = resources.displayMetrics.density
        val size = android.util.Size((260 * d).toInt(), (42 * d).toInt())
        val views = arrayOfNulls<android.view.View>(list.size)
        var left = list.size
        val main = ContextCompat.getMainExecutor(this)
        list.forEachIndexed { i, sug ->
            sug.inflate(this, size, main) { v ->
                views[i] = v
                if (--left == 0) { inlineAll = views.filterNotNull(); inlineByText(); oneOfEach(); armInlineHide() }
            }
        }
        return true
    }

    // the autofill chips (an address, a card, a login) leave the bar when none was tapped within ten seconds; the words come back in their place
    private val inlineHide = Runnable { if (st.inline.isNotEmpty()) { inlineAll = emptyList(); st.inline = emptyList(); runCatching { updateSuggestions() } } }
    private fun armInlineHide() { quickExpiry.removeCallbacks(inlineHide); if (st.inline.isNotEmpty() && !st.numpad && !passwordField) quickExpiry.postDelayed(inlineHide, 10_000L) }

    override fun longFeedback() {
        if (!KeyboardPrefs.haptic) return
        val vib = getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator ?: return
        if (!vib.hasVibrator()) return
        if (android.os.Build.VERSION.SDK_INT >= 26) vib.vibrate(android.os.VibrationEffect.createOneShot(28, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
        else @Suppress("DEPRECATION") vib.vibrate(28)
    }

    override fun slotLong(i: Int) {
        val w = slotWords.getOrNull(i).orEmpty()
        // the copied item in the right slot: held, a preview opens above the bar (the text in full, the picture bigger, the video playing)
        val sl = st.slots.getOrNull(i).orEmpty()
        if (sl.startsWith("\u0002")) { st.previewList = if (shotGroup.size > 1) shotGroup.map { it.path } else emptyList(); st.previewPath = shotItem?.image ?: shotVideo?.path ?: ""; st.previewShot = true; return }
        // the one-time code is no word to block or look up
        if (i == OTP_SLOT && otpShown != null && w == otpShown) return
        if (sl.startsWith("\u0001")) { quickClip?.let { st.previewText = it; return } }
        if (KeyboardPrefs.emojiPredictions && EmojiData.isSymbolSuggestion(w)) {
            val query = word.toString().ifBlank { prevWord.orEmpty() }
            if (query.isNotBlank()) {
                st.panel = "emoji"
                st.emojiQuery = query
                st.gifSearch = false
                return
            }
        }
        // the address in the left slot of an empty box: held, all the saved addresses come up on the bar to pick from
        if (i == 0 && word.isEmpty() && '@' in w && emailRe.matches(w)) {
            val all = emailsSaved().filter { !KeyboardDictionary.isBanned(it) }.take(8)
            if (all.size > 1) { slotWords = (all + listOf("", "", "")).take(maxOf(3, all.size)).toTypedArray(); st.slots = slotWords.toList(); st.emailBar = true; return }
        }
        // the quoted word is what was typed: held, it is saved as a right word (never "corrected" again)
        if (w.startsWith("\"") || (w.isEmpty() && i == 0 && st.slots.getOrNull(0)?.startsWith("\"") == true)) {
            val typed = if (word.isNotEmpty()) word.toString() else lastCorrection?.original.orEmpty()
            if (typed.length >= 2 && typed.none { it.isDigit() }) {
                KeyboardDictionary.learnWord(typed, 4)
                lastCorrection?.let { KeyboardDictionary.reject(this, it.original, it.corrected); KbStats.add(this, "undone"); hybridCount(false) }
                android.widget.Toast.makeText(this, com.umutk.pulse.tr("Saved \"$typed\" as a right word", "\"$typed\" doğru kelime olarak kaydedildi"), android.widget.Toast.LENGTH_SHORT).show()
                updateSuggestions()
            }
            return
        }
        // an e-mail address or a domain ("@gmail.com") on the e-mail bar can be blocked too
        if (w.isEmpty() || (!w[0].isLetter() && !(st.emailBar && w[0] == '@')) || st.slots.getOrNull(i)?.startsWith("\u0001") == true) return
        st.banAsk = i
        scope.launch { delay(5000); if (st.banAsk == i) st.banAsk = -1 }
    }

    override fun keepSlot(i: Int) {
        val w = slotWords.getOrNull(i).orEmpty().trim().trim('"')
        st.banAsk = -1
        if (w.length < 2 || w.any { it.isDigit() }) return
        KeyboardDictionary.unban(this, w)
        KeyboardDictionary.learnWord(w, 6)
        lastCorrection?.takeIf { it.original.equals(w, true) }?.let { KeyboardDictionary.reject(this, it.original, it.corrected) }
        android.widget.Toast.makeText(this, com.umutk.pulse.tr("Added \"$w\" to the dictionary", "\"$w\" sözlüğe eklendi"), android.widget.Toast.LENGTH_SHORT).show()
        updateSuggestions()
    }

    override fun banSlot(i: Int) {
        val w = slotWords.getOrNull(i).orEmpty()
        st.banAsk = -1
        if (w.isEmpty()) return
        KeyboardDictionary.ban(this, w)
        // the words written last are a source of the bar too: the blocked one leaves them
        recentWords.removeIf { it.equals(w, ignoreCase = true) }
        android.widget.Toast.makeText(this, com.umutk.pulse.tr("Will not suggest \"$w\" again", "\"$w\" bir daha önerilmeyecek"), android.widget.Toast.LENGTH_SHORT).show()
        updateSuggestions()
    }

    /** The answer of the sum before the cursor, offered in the middle slot (written as it stands when tapped). */
    private var ratesAsked = 0L
    /** "35$", "20 eur", "£8": the amount in lira (and "500 tl" in dollars), offered in the middle of the bar; a tap writes it after the amount. The rates are the calculator's (kept on the phone, refreshed every few hours). */
    private fun currencyAnswer(before: String): String? = currencyAnswers(before)?.firstOrNull()

    /** The amount written the usual way ("15dolar" and "15 dolar" become "15$"), and how many letters before the cursor it replaces. */
    private var fxSrc: Pair<Int, String>? = null

    /** Every conversion of the amount before the cursor: the main one (lira, or dollars for lira) first, then the other two currencies. */
    private fun currencyAnswers(before: String): List<String>? {
        fxSrc = null
        val m = Regex("""(?:^|[\s(])(([0-9]+(?:[.,][0-9]{1,2})?)\s?(\$|€|£|usd|eur|gbp|dolar|euro|tl|₺|try))$""", RegexOption.IGNORE_CASE).find(before)
        val (num, sym) = if (m != null) m.groupValues[2] to m.groupValues[3] else {
            val m2 = Regex("""(?:^|[\s(])(\$|€|£)\s?([0-9]+(?:[.,][0-9]{1,2})?)$""").find(before) ?: return null
            m2.groupValues[2] to m2.groupValues[1]
        }
        val v = num.replace(',', '.').toDoubleOrNull() ?: return null
        val from = when (sym.lowercase()) { "$", "usd", "dolar" -> "USD"; "€", "eur", "euro" -> "EUR"; "£", "gbp" -> "GBP"; else -> "TRY" }
        if (m != null) fxSrc = m.groupValues[1].length to num + when (from) { "USD" -> "$"; "EUR" -> "€"; "GBP" -> "£"; else -> " TL" }
        if (com.umutk.pulse.extras.calculator.Rates.updated == 0L) com.umutk.pulse.extras.calculator.Rates.load(this)
        if (System.currentTimeMillis() - com.umutk.pulse.extras.calculator.Rates.updated > 6 * 3600_000L && System.currentTimeMillis() - ratesAsked > 600_000L) { ratesAsked = System.currentTimeMillis(); scope.launch { if (com.umutk.pulse.extras.calculator.Rates.refresh(this@PulseKeyboardService)) updateSuggestions() } }
        val r = com.umutk.pulse.extras.calculator.Rates.rates; val a = r[from] ?: return null
        val order = (if (from == "TRY") listOf("USD", "EUR", "GBP") else listOf("TRY", "USD", "EUR", "GBP")).filter { it != from }.take(3)
        return order.mapNotNull { to ->
            val b = r[to] ?: return@mapNotNull null
            val txt = java.math.BigDecimal(v / a * b).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
            " ≈ $txt " + when (to) { "TRY" -> "TL"; "USD" -> "$"; "EUR" -> "€"; else -> "£" }
        }.ifEmpty { null }
    }

    /** The conversions shown at the left and right of the bar beside the middle one (a tap writes that one). */
    private var fxSides: Array<String?> = arrayOf(null, null, null)

    private var calcText: String? = null

    /** One emoji of the right place, when it holds two or three: that one is written. */
    override fun slotPick(i: Int, text: String) {
        if (i !in slotWords.indices) return
        slotWords[i] = text
        slot(i)
    }

    override fun pickMore(w: String) {
        if (w.isEmpty()) return
        // the word takes the middle place for a moment and is put in as a tap of the middle would
        slotWords = arrayOf(slotWords.getOrElse(0) { "" }, w, slotWords.getOrElse(2) { "" }) + slotWords.drop(3)
        st.slots = listOf(st.slots.getOrElse(0) { "" }, w, st.slots.getOrElse(2) { "" }) + st.slots.drop(3)
        st.more = emptyList()
        slot(1)
    }

    override fun slot(i: Int) {
        st.banAsk = -1
        val fx = fxSides.getOrNull(i)
        if (fx != null && st.slots.getOrNull(i) == fx.trim()) {
            finishWord("", false)
            val c = currentInputConnection
            val src = fxSrc
            // "15dolar" and "15 dolar" are written again as "15$", then the conversion
            if (c != null && src != null && c.getTextBeforeCursor(src.first, 0)?.length == src.first) { c.deleteSurroundingText(src.first, 0); c.commitText(src.second + fx, 1) } else c?.commitText(fx, 1)
            calcText = null; fxSides = arrayOf(null, null, null); fxSrc = null; afterText(); return
        }
        calcText?.let { a -> if (i == 1 && st.slots.getOrNull(1) == a.trim()) { finishWord("", false); currentInputConnection?.commitText(a, 1); calcText = null; afterText(); return } }
        // a terminal: the word in the slot takes the place of the letters typed so far (the terminal gets them as ordinary keys) and a space follows
        if (st.terminal && st.plain && KeyboardPrefs.suggestions && st.slots.getOrNull(i)?.startsWith("\u0001") != true) {
            val w = slotWords.getOrNull(i).orEmpty()
            val ic = currentInputConnection
            if (w.isEmpty() || ic == null) return
            // only the rest of the word is written: a terminal does not hand its text to the keyboard, so deleting what was typed and writing the
            // whole word again doubled it ("gi" became "gigit"); a word that does not continue the typed letters takes them back by delete keys first
            val typed = termWord.toString()
            if (typed.isNotEmpty() && w.startsWith(typed)) ic.commitText(w.substring(typed.length) + " ", 1)
            else {
                repeat(typed.length) {
                    ic.sendKeyEvent(softKey(SystemClock.uptimeMillis(), KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL, 0))
                    ic.sendKeyEvent(softKey(SystemClock.uptimeMillis(), KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL, 0))
                }
                ic.commitText("$w ", 1)
            }
            termWord.setLength(0); termNote(w); termLineStart = false
            updateSuggestions(); return
        }
        // the one-time code in the middle: written as it is (no space after it, the digits already typed for it are taken over), then gone
        if (st.slots.getOrNull(i) == "\u0005") { askSms(); return }
        otpShown?.let { otp ->
            if (i == OTP_SLOT && slotWords.getOrNull(OTP_SLOT) == otp) {
                val c = currentInputConnection ?: return
                finishWord("", false)
                val typed = typedDigits().takeIf { it.isNotEmpty() && otp.startsWith(it) }
                c.beginBatchEdit(); if (typed != null) c.deleteSurroundingText(typed.length, 0); c.commitText(otp, 1); c.endBatchEdit()
                KbOtp.spent(); st.clipItems = st.clipItems.filterNot { it.id < 0 && it.text == otp }; otpShown = null; afterText(); return
            }
        }
        // a login of the vault: its user name or password is written as it is
        if (vaultTexts.isNotEmpty()) { vaultTexts.getOrNull(i)?.let { fillField(it) }; return }
        val qc = quickClip
        // a file found by the letters being typed: a tap sends it (and the letters typed for it are taken away)
        if (i == 2 && st.slots.getOrNull(2)?.startsWith("\u0003") == true) {
            val f = fileHit
            if (f != null) {
                val typedNow = word.length
                if (typedNow > 0) { currentInputConnection?.deleteSurroundingText(typedNow, 0); word.setLength(0) }
                pasteVideo(f, java.net.URLConnection.guessContentTypeFromName(f.name) ?: "application/octet-stream")
            }
            fileHit = null; updateSuggestions(); return
        }
        // the screenshot just taken: a tap pastes it (when the field takes pictures)
        if (i == 2 && st.slots.getOrNull(2)?.startsWith("\u0002") == true) {
            if (word.isNotEmpty()) finishWord("", false)
            val v = shotVideo
            // only a stack that holds the very thing the slot shows is sent as one: what is seen is what goes
            val grp = shotGroup.takeIf { g -> v != null && v in g }.orEmpty()
            if (v != null && grp.size > 1 && st.shotThumb == null && !st.shotVideo) {
                // a stack of files (zips, the parts of a split file, documents): all of them with one tap
                pasteFiles(grp.toList())
                fileStackAt = 0L
            } else if (v != null && grp.size > 1) {
                // a stack: every picture goes into the field, one after the other
                val items = grp.toList()
                scope.launch {
                    for (f in items) {
                        pasteVideo(f, java.net.URLConnection.guessContentTypeFromName(f.name) ?: if (shotVideoMime.startsWith("image/")) "image/jpeg" else "application/octet-stream")
                        delay(450)
                    }
                }
                shotGroup = emptyList(); st.shotCount = 0; st.shotThumbs = emptyList()
            } else if (v != null) pasteVideo(v, shotVideoMime) else shotItem?.let { pasteClip(it) }
            // a picture pasted from the bar stays in the clipboard list, also when its original is deleted afterwards
            if (!st.incognito) {
                val own = java.io.File(filesDir, "clips").path + java.io.File.separator
                val kept = (if (v != null && grp.size > 1) grp.toList() else listOfNotNull(v)).filter { !it.path.startsWith(own) && (shotVideoMime.startsWith("image/") || java.net.URLConnection.guessContentTypeFromName(it.name)?.startsWith("image/") == true) }
                val keptId = if (v == null) shotItem?.id else null
                scope.launch(Dispatchers.IO) {
                    runCatching {
                        var l: List<ClipItem>? = null
                        kept.forEach { f -> l = ClipStore.keepPasted(this@PulseKeyboardService, f) }
                        if (keptId != null) l = ClipStore.keepItem(this@PulseKeyboardService, keptId)
                        l?.let { r -> withContext(Dispatchers.Main) { st.clipItems = r } }
                    }
                }
            }
            // (a picture pasted from here stays in the clipboard list: it is kept there for its days like any other copy)
            // what was pasted is not offered again: the stack is emptied also when the chip was held (pinned), or the next picture would carry it along
            shotGroup = emptyList(); st.shotCount = 0; st.shotThumbs = emptyList()
            if (!shotPinned) { shotItem = null; shotVideo = null; st.shotVideo = false; st.shotFile = ""; st.shotExts = emptyList(); st.shotThumb = null
                // the slot empties in this same frame (the bar is worked out a moment later)
                slotWords = arrayOf(slotWords.getOrElse(0) { "" }, slotWords.getOrElse(1) { "" }, ""); st.slots = listOf(st.slots.getOrElse(0) { "" }, st.slots.getOrElse(1) { "" }, "") }
            updateSuggestions(); return
        }
        if (i == 2 && qc != null && st.slots.getOrNull(2)?.startsWith("\u0001") == true) {
            // a word being typed is kept as it is, then the copied text follows it
            if (word.isNotEmpty()) finishWord("", false)
            currentInputConnection?.commitText(if (st.terminal) qc.trimEnd('\n', '\r') else qc, 1)
            // pasted once, it leaves the bar (a pinned one stays); it stays in the clipboard list either way
            quickLeft--
            if (quickLeft <= 0 && !quickPinned) quickClip = null
            afterText(); return
        }
        val c = currentInputConnection ?: return
        // the word the typing was just corrected from stands quoted at the left: a tap puts it back
        val lcb = lastCorrection
        if (word.isEmpty() && lcb != null && st.slots.getOrNull(i)?.startsWith("\"") == true) {
            // (the quoted word can stand in any of the three places of the bar; what stands before the cursor is looked at with a little room, so a space more or less does not stop the tap)
            val tb = c.getTextBeforeCursor(lcb.corrected.length + lcb.sep.length + 3, 0)?.toString().orEmpty()
            val n = when {
                tb.endsWith(lcb.corrected + lcb.sep) -> lcb.corrected.length + lcb.sep.length
                tb.endsWith(lcb.corrected) -> lcb.corrected.length
                tb.trimEnd().endsWith(lcb.corrected) -> lcb.corrected.length + (tb.length - tb.trimEnd().length)
                else -> -1
            }
            lastCorrection = null
            if (n > 0) {
                if (KeyboardPrefs.learn && !st.incognito) KeyboardDictionary.reject(this, lcb.original, lcb.corrected)
                if (!st.incognito) KbStats.add(this, "undone"); hybridCount(false)
                // the word as it was typed goes back for good and a space follows it (the tap ends the word, like any other pick); it was rejected above, so it is not mended again
                val sep = lcb.sep.ifEmpty { " " }
                c.beginBatchEdit(); c.deleteSurroundingText(n, 0); c.commitText(lcb.original + sep, 1); c.endBatchEdit()
                word.clear(); target = null; prevWord = lcb.original; lastWasSpace = sep.endsWith(" ")
            }
            updateSuggestions(); return
        }
        val w = slotWords.getOrNull(i).orEmpty()
        if (w.isEmpty()) return
        // a blocked word is not written from the bar (the typed word itself is, it is the person's)
        if (!w.startsWith("\"") && w != word.toString() && KeyboardDictionary.isBanned(w)) { updateSuggestions(); return }
        if (numOffered.isNotEmpty() && w in numOffered) {
            val d = digitsBefore(c)
            if (d.isNotEmpty() && w.startsWith(d)) { c.deleteSurroundingText(d.length, 0); c.commitText(w, 1); numPending = w; numOffered = emptyList(); st.emailBar = false; afterText(); return }
        }
        if (emailField || atTokenNow()) {
            val before = c.getTextBeforeCursor(100, 0)?.toString().orEmpty()
            val tok = before.takeLastWhile { !it.isWhitespace() }
            // a domain ("@outlook.com") replaces what stands after the typed "@"; a whole saved address replaces the typed beginning: the name is never written twice
            if (w.startsWith("@") && '@' in tok) c.deleteSurroundingText(tok.length - tok.lastIndexOf('@'), 0)
            else if ('@' in w && tok.isNotEmpty()) c.deleteSurroundingText(tok.length, 0)
            c.commitText(w, 1); afterText(); return
        }
        val isEmoji = !w[0].isLetterOrDigit()
        val g = lastGlide
        if (word.isEmpty() && g != null && w in glideAlts) {
            c.deleteSurroundingText(g.length + 1, 0); c.commitText("$w ", 1); lastGlide = w; prevWord = w; return
        }
        if (word.isNotEmpty()) {
            val typed = word.toString()
            // one of the cases Shift offered for the word: the word only changes its letters; nothing is learned as a slip, and the shift goes off for the next word
            if (caseCycleFor == typed && !isEmoji && w != typed && w.lowercase(lang.locale) == typed.lowercase(lang.locale)) {
                word.clear(); target = null; caseCycleFor = null
                c.commitText("$w ", 1)
                if (KeyboardPrefs.learn && !st.plain && !st.incognito) KeyboardDictionary.learn(this, prevWord, w.lowercase(lang.locale))
                prevWord = w; st.shift = 0; autoShift = false
                lastCorrection = null; lastWasSpace = true; spaceTap = SystemClock.uptimeMillis(); punctTyped = false
                afterText(); return
            }
            // the quoted word at the left is what was typed: a tap keeps it as it is, and it is remembered so it is not mended again
            if (st.slots.getOrNull(i)?.startsWith("\"") == true && w == typed && KeyboardPrefs.learn && !st.incognito && !st.plain && typed.length >= 2 && typed.none { it.isDigit() }) {
                KeyboardDictionary.learnWord(typed, 3)
            }
            word.clear(); target = null
            // a tapped suggestion that is not a completion: this typo means that word from now on
            if (!isEmoji && KeyboardPrefs.learn && !st.plain && !st.incognito) {
                val lt = typed.lowercase(lang.locale); val lw = w.lowercase(lang.locale)
                // a pick that replaces an earlier pick: the typo at the start of the chain means this word, and the earlier pick was not right for it
                learnChain(lt, lw)
                KeyboardDictionary.learnTypo(this, lt, lw)
                val now = SystemClock.uptimeMillis()
                pick = if (lt != lw && !lw.startsWith(lt) && lt.length >= 3) Pick(pick?.takeIf { it.chosen == lt && now - it.at < 60_000L }?.original ?: lt, lw, now) else null
            }
            if (isEmoji) { c.commitText("$w ", 1) } else {
                c.commitText("$w ", 1)
                if (KeyboardPrefs.learn && !st.plain && !st.incognito) KeyboardDictionary.learn(this, prevWord, w)
                prevWord = w
            }
            // a pick made while Shift waited on this word (its typed form at the left, a corrected one): the shift was for the word, not for the next one
            if (caseCycleFor == typed) { caseCycleFor = null; if (st.shift > 0) { st.shift = 0; autoShift = false } }
        } else {
            c.commitText(if (isEmoji) "$w " else "$w ", 1)
            if (!isEmoji) prevWord = w
        }
        lastCorrection = null; lastWasSpace = true; spaceTap = SystemClock.uptimeMillis(); punctTyped = false
        afterText()
    }

    override fun hasLine(down: Boolean): Boolean {
        val c = currentInputConnection ?: return false
        val t = (if (down) c.getTextAfterCursor(4000, 0) else c.getTextBeforeCursor(4000, 0))?.toString() ?: return false
        return '\n' in t
    }

    override fun arrow(code: Int) {
        endFlash()
        finishWord("", false); lastWasSpace = false
        val c = currentInputConnection
        // left, right, start and end of the line move the cursor through the text field itself: a key event makes Android show its keyboard-navigation highlight over the app
        if (c != null && code in setOf(21, 22, 122, 123)) {
            val a = minOf(selStart, selEnd); val b = maxOf(selStart, selEnd)
            val pos = when (code) {
                21 -> if (a != b) a else (a - 1).coerceAtLeast(0)
                22 -> if (a != b) b else b + 1
                122 -> { val before = c.getTextBeforeCursor(2000, 0)?.toString().orEmpty(); a - (before.length - (before.lastIndexOf('\n') + 1)) }
                else -> { val after = c.getTextAfterCursor(2000, 0)?.toString().orEmpty(); val nl = after.indexOf('\n'); b + (if (nl < 0) after.length else nl) }
            }
            if (c.setSelection(pos, pos)) { selStart = pos; selEnd = pos; return }
        }
        sendDownUpKeyEvents(code)
    }

    override fun edit(id: String) {
        if (id != "selectAll") st.copyAsk = false
        endFlash()
        val c = currentInputConnection ?: return
        if (id == "copy") {
            val selected = selectedText(c)
            if (!selected.isNullOrEmpty()) {
                clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Pulse", selected))
                if (!st.incognito && !st.plain) st.clipItems = ClipStore.addText(this, selected.trim())
                return
            }
        }
        finishWord("", false)
        when (id) {
            "selectAll" -> {
                // the whole text is selected with its anchor at the start and the cursor at the end (the system's select-all left the cursor at the start in some fields)
                val len = runCatching { c.getExtractedText(android.view.inputmethod.ExtractedTextRequest(), 0)?.text?.length }.getOrNull()
                if (len != null && len > 0) { c.setSelection(0, len); selStart = 0; selEnd = len } else c.performContextMenuAction(android.R.id.selectAll)
                // typing over the selection is not a new sentence: no capital is forced
                if (autoShift && st.shift == 1) { st.shift = 0; autoShift = false }
            }
            // Ctrl+C held: copy, then the copy is pinned in the keyboard's clipboard (it comes over a moment later)
            "copyPin" -> {
                c.performContextMenuAction(android.R.id.copy); st.ctrl = 0
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    takeClip(false)
                    scope.launch(Dispatchers.IO) {
                        val copied = runCatching { clipboard?.primaryClip?.getItemAt(0)?.text?.toString()?.trim() }.getOrNull().orEmpty()
                        val item = ClipStore.load(this@PulseKeyboardService).firstOrNull { it.image == null && ClipStore.sameText(it.text, copied) } ?: return@launch
                        // a continuation of a pinned text already took that item's place (still pinned): it is not unpinned here
                        val l = if (item.pinned) ClipStore.load(this@PulseKeyboardService) else ClipStore.togglePin(this@PulseKeyboardService, item.id)
                        withContext(Dispatchers.Main) { st.clipItems = l; android.widget.Toast.makeText(this@PulseKeyboardService, com.umutk.pulse.tr("Copied and pinned", "Kopyalandı ve sabitlendi"), android.widget.Toast.LENGTH_SHORT).show() }
                    }
                }, 350L)
            }
            "copy", "cut" -> {
                // the selected text goes into the clipboard history right here too, so a cut or a copy is never missing from it (the system listener can be late or skipped)
                val sel = c.getSelectedText(0)?.toString()?.trim()
                c.performContextMenuAction(if (id == "cut") android.R.id.cut else android.R.id.copy)
                if (!sel.isNullOrEmpty() && !st.incognito && !st.plain) st.clipItems = ClipStore.addText(this, sel)
                // a cut or a copy made here waits in the bar's right slot too (the system listener can come late or not at all)
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ takeClip(false) }, 120L)
            }
            "paste" -> c.performContextMenuAction(android.R.id.paste)
            // the selection's bar: the selected text goes away; or the selection is let go with the cursor at its end
            "deleteSel" -> if (!c.getSelectedText(0).isNullOrEmpty()) c.commitText("", 1)
            "deselect" -> {
                val end = runCatching { c.getExtractedText(android.view.inputmethod.ExtractedTextRequest(), 0)?.let { it.startOffset + it.selectionEnd } }.getOrNull() ?: selEnd
                if (c.setSelection(end, end)) { selStart = end; selEnd = end }
            }
            "undo" -> undoRedo(c, false)
            "redo" -> undoRedo(c, true)
            "capslock" -> st.shift = if (st.shift == 2) 0 else 2
        }
    }

    private fun selectedText(c: android.view.inputmethod.InputConnection): String? {
        val selected = c.getSelectedText(0)?.toString()
        if (!selected.isNullOrEmpty() || selStart == selEnd) return selected
        val length = (maxOf(selStart, selEnd) - minOf(selStart, selEnd)).coerceAtMost(4000)
        return if (selEnd > selStart) c.getTextBeforeCursor(length, 0)?.toString()
        else c.getTextAfterCursor(length, 0)?.toString()
    }

    private fun undoRedo(c: android.view.inputmethod.InputConnection, redo: Boolean) {
        val action = if (redo) android.R.id.redo else android.R.id.undo
        val before = c.getTextBeforeCursor(2048, 0)?.toString() to c.getTextAfterCursor(2048, 0)?.toString()
        if (c.performContextMenuAction(action)) {
            val after = c.getTextBeforeCursor(2048, 0)?.toString() to c.getTextAfterCursor(2048, 0)?.toString()
            if (after != before) return
        }
        val key = if (redo) KeyEvent.KEYCODE_Y else KeyEvent.KEYCODE_Z
        val meta = KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        val now = SystemClock.uptimeMillis()
        c.sendKeyEvent(softKey(now, KeyEvent.ACTION_DOWN, key, meta))
        c.sendKeyEvent(softKey(now, KeyEvent.ACTION_UP, key, meta))
    }

    override fun moveCursor(delta: Int) {
        val c = currentInputConnection ?: return
        finishWord("", false)
        // (the field's length bounds the move: a fast slide past the end stops at the end instead of being refused)
        val total = selStart + (c.getTextAfterCursor(10_000, 0)?.length ?: Int.MAX_VALUE / 2)
        val pos = (selStart + delta).coerceIn(0, maxOf(0, total))
        c.setSelection(pos, pos); selStart = pos; selEnd = pos
    }

    /**
     * The cursor moves [delta] lines up (negative) or down. In a field with several lines the editor itself is asked (the up and down keys), so the lines of wrapped
     * text count as lines too, not only the ones ended by a line break; in a one-line field up goes to the start and down to the end.
     */
    override fun moveLine(delta: Int) {
        val c = currentInputConnection ?: return
        finishWord("", false)
        val before = c.getTextBeforeCursor(4000, 0)?.toString().orEmpty()
        val after = c.getTextAfterCursor(4000, 0)?.toString().orEmpty()
        val multi = (currentInputEditorInfo?.inputType ?: 0) and android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0 || (before + after).contains('\n')
        // one line only, or already on the first / last line: the cursor stays where it is (it never jumps to the start or the end of the text)
        if (!multi) return
        // the lines in that direction: the line breaks, and the wrapped lines of a long paragraph (about one per 24 letters on a phone), which the editor moves through itself
        val side = if (delta < 0) before else after
        val room = maxOf(side.count { it == '\n' }, side.length / 24)
        val steps = minOf(Math.abs(delta), room)
        if (steps == 0) return
        val code = if (delta < 0) android.view.KeyEvent.KEYCODE_DPAD_UP else android.view.KeyEvent.KEYCODE_DPAD_DOWN
        repeat(steps) {
            c.sendKeyEvent(softKey(SystemClock.uptimeMillis(), android.view.KeyEvent.ACTION_DOWN, code, 0))
            c.sendKeyEvent(softKey(SystemClock.uptimeMillis(), android.view.KeyEvent.ACTION_UP, code, 0))
        }
    }

    override fun deleteWord() {
        val c = currentInputConnection ?: return
        if (artTyping()) { st.artIn = st.artIn.trimEnd().dropLastWhile { !it.isWhitespace() }; return }
        finishWord("", false); lastGlide = null; lastCorrection = null
        feedback()
        // a terminal gives no text before the cursor, so the word is taken back by key events: the letters just typed one by one, else Ctrl+W (the shell's word delete)
        if (st.terminal) {
            val n = termWord.length
            if (n > 0) {
                repeat(n) {
                    c.sendKeyEvent(softKey(SystemClock.uptimeMillis(), KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL, 0))
                    c.sendKeyEvent(softKey(SystemClock.uptimeMillis(), KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL, 0))
                }
                termWord.setLength(0)
            } else {
                val m = KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
                c.sendKeyEvent(softKey(SystemClock.uptimeMillis(), KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_W, m))
                c.sendKeyEvent(softKey(SystemClock.uptimeMillis(), KeyEvent.ACTION_UP, KeyEvent.KEYCODE_W, m))
            }
            updateSuggestions()
            return
        }
        val before = c.getTextBeforeCursor(80, 0)?.toString().orEmpty()
        if (before.isEmpty()) return
        var n = 0
        while (n < before.length && before[before.length - 1 - n].isWhitespace()) n++
        val wordStart = n
        while (n < before.length && (before[before.length - 1 - n].isLetterOrDigit() || before[before.length - 1 - n] == '\'')) n++
        if (n == wordStart) n++   // punctuation: one mark
        // the word that was deleted is remembered: if a different but alike word is typed in its place, the first was a slip of the second
        before.takeLast(n).trim().takeIf { it.length >= 3 && it.all { ch -> ch.isLetter() || ch == '\'' } }?.let { deletedWord = it.lowercase(lang.locale); deletedAt = SystemClock.uptimeMillis(); KeyboardDictionary.unlearn(deletedWord!!) }
        c.deleteSurroundingText(n, 0)
        afterText(); refreshSoon()
    }

    override fun quickDeleteStart() { if (artTyping()) return; finishWord("", false); anchor = selEnd; st.selecting = true }

    override fun quickDelete(chars: Int) {
        val c = currentInputConnection ?: return
        if (artTyping()) return
        val from = (anchor - chars).coerceAtLeast(0)
        c.setSelection(from, anchor)
    }

    override fun quickDeleteEnd(apply: Boolean) {
        val c = currentInputConnection ?: return
        if (artTyping()) { if (apply) st.artIn = st.artIn.trimEnd().dropLastWhile { !it.isWhitespace() }; return }
        if (apply) {
            // a whole word swiped away: it counts like a word deleted letter by letter, so the next word typed in its place can teach the slip
            c.getSelectedText(0)?.toString()?.takeIf { it.length in 3..30 && it.all { ch -> ch.isLetter() || ch == '\'' } }?.let { if (peak == null) peak = it }
            c.commitText("", 1)
        }
        st.selecting = false; afterText(); refreshSoon()
    }

    /**
     * AI fix: the selected text (or the whole field) goes to Pulse AI on the phone, which mends spelling, punctuation, capitals and the Turkish letters,
     * and the answer replaces it. Nothing leaves the phone; without Pulse AI (or a model in it) a note says so.
     */
    /** Offline tidy of the field (or the selection): a shouted text in sentence case, one space between words, none before , . ! ? and one after. */
    private fun tidyText() {
        val c = currentInputConnection ?: return
        finishWord("", false)
        val sel = c.getSelectedText(0)?.toString().orEmpty()
        val whole = if (sel.isEmpty()) (c.getTextBeforeCursor(8000, 0)?.toString().orEmpty() + c.getTextAfterCursor(8000, 0)?.toString().orEmpty()) else sel
        if (whole.isBlank()) return
        val out = KbTidy.tidy(whole, lang.locale)
        if (out == whole) { android.widget.Toast.makeText(this, com.umutk.pulse.tr("Nothing to tidy", "Düzeltilecek bir şey yok"), android.widget.Toast.LENGTH_SHORT).show(); return }
        c.beginBatchEdit()
        if (sel.isEmpty()) c.performContextMenuAction(android.R.id.selectAll)
        c.commitText(out, 1)
        c.endBatchEdit()
        word.clear(); afterText()
    }

    private fun aiFix() {
        val c = currentInputConnection ?: return
        if (st.incognito) return
        val sel = c.getSelectedText(0)?.toString().orEmpty()
        val whole = if (sel.isEmpty()) (c.getTextBeforeCursor(4000, 0)?.toString().orEmpty() + c.getTextAfterCursor(4000, 0)?.toString().orEmpty()) else sel
        if (whole.isBlank()) return
        android.widget.Toast.makeText(this, com.umutk.pulse.tr("AI is fixing the text…", "Yapay zekâ metni düzeltiyor…"), android.widget.Toast.LENGTH_SHORT).show()
        scope.launch {
            val out = withContext(Dispatchers.IO) {
                runCatching { com.umutk.pulse.extras.ai.AiEngine.fix(this@PulseKeyboardService, whole) }.getOrNull()
            }
            val ic = currentInputConnection ?: return@launch
            if (out.isNullOrBlank()) {
                android.widget.Toast.makeText(this@PulseKeyboardService, com.umutk.pulse.tr("Pulse AI needs a chat model (Extra apps > Pulse AI > Models)", "Pulse AI için bir sohbet modeli gerekli (Ek uygulamalar > Pulse AI > Modeller)"), android.widget.Toast.LENGTH_LONG).show(); return@launch
            }
            ic.beginBatchEdit()
            if (sel.isEmpty()) { ic.performContextMenuAction(android.R.id.selectAll) }
            ic.commitText(out, 1)
            ic.endBatchEdit()
            word.clear(); afterText()
        }
    }

    override fun menu(id: String) {
        // a note picked in the Notes panel: its text goes in at the cursor
        if (id.startsWith("noteIn:")) {
            val n = runCatching { com.umutk.pulse.extras.notes.NotesStore.load(this).firstOrNull { it.id == id.removePrefix("noteIn:") } }.getOrNull() ?: return
            finishWord("", false)
            currentInputConnection?.commitText(n.body.ifBlank { n.title }, 1)
            st.panel = "keys"
            return
        }
        // a link picked in the Bookmarks panel: the link goes in at the cursor
        if (id.startsWith("bmIn:")) {
            val b = runCatching { com.umutk.pulse.extras.bookmarks.Bookmarks.load(this).firstOrNull { it.id == id.removePrefix("bmIn:") } }.getOrNull() ?: return
            finishWord("", false)
            currentInputConnection?.commitText(b.url, 1)
            st.panel = "keys"
            return
        }
        if (id.startsWith("notePin:")) {
            runCatching {
                val all = com.umutk.pulse.extras.notes.NotesStore.load(this)
                com.umutk.pulse.extras.notes.NotesStore.save(this, all.map { if (it.id == id.removePrefix("notePin:")) it.copy(pinned = !it.pinned) else it })
            }
            st.noteRev++
            return
        }
        if (id.startsWith("noteDelete:")) {
            val ids = id.removePrefix("noteDelete:").split(',').toSet()
            var moved = false
            runCatching {
                val now = System.currentTimeMillis()
                val all = com.umutk.pulse.extras.notes.NotesStore.load(this)
                com.umutk.pulse.extras.notes.NotesStore.save(this, all.map {
                    if (it.id in ids && !it.pinned) { moved = true; it.copy(trashedAt = now, updated = now) } else it
                })
            }.onSuccess {
                st.noteRev++
                android.widget.Toast.makeText(this, if (moved) tr("Moved to trash", "Çöp kutusuna taşındı") else tr("Pinned notes cannot be deleted", "Sabitlenmiş notlar silinemez"), android.widget.Toast.LENGTH_SHORT).show()
            }.onFailure {
                android.widget.Toast.makeText(this, tr("Could not delete note", "Not silinemedi"), android.widget.Toast.LENGTH_SHORT).show()
            }
            return
        }
        when (id) {
            "assistant" -> {
                if (!KeyboardAssistant.launch(this, KeyboardPrefs.spaceAssistant) { isInputViewShown }) {
                    android.widget.Toast.makeText(
                        this,
                        tr("Could not open this assistant. Choose an installed assistant or grant root/Shizuku for system Circle to Search.", "Bu asistan açılamadı. Yüklü bir asistan seçin ya da sistem Circle to Search için root/Shizuku izni verin."),
                        android.widget.Toast.LENGTH_LONG,
                    ).show()
                }
            }
            "menu" -> st.panel = if (st.panel == "menu") "keys" else "menu"
            "clip" -> { st.panel = if (st.panel == "clip") "keys" else "clip"; if (st.panel == "clip") { runCatching { takeClip(false) }; st.clipItems = ClipStore.load(this) } }
            "auth" -> if (st.panel == "auth") st.panel = "keys" else openAuth()
            "vault" -> if (st.panel == "vault") st.panel = "keys" else openAuth { showVault() }
            // the file search, on demand only: the word before the cursor names the file, offered at the right of the bar
            "findFile" -> {
                val before = currentInputConnection?.getTextBeforeCursor(40, 0)?.toString().orEmpty()
                val term = before.trimEnd().takeLastWhile { !it.isWhitespace() }
                st.panel = "keys"
                if (term.length >= 2) withFiles(term, force = true)
                else android.widget.Toast.makeText(this, tr("Type part of the file's name first", "Önce dosya adının bir kısmını yaz"), android.widget.Toast.LENGTH_SHORT).show()
            }
            // the Dictionary: the selected word, else the word before the cursor; its meanings and Wikipedia summary come from the net
            "dict" -> {
                val c = currentInputConnection
                val sel = c?.getSelectedText(0)?.toString()?.trim().orEmpty()
                val before = c?.getTextBeforeCursor(40, 0)?.toString().orEmpty()
                val term = sel.ifEmpty { (before.trimEnd().takeLastWhile { it.isLetter() || it == '\'' || it == '-' }) }
                st.panel = "dict"; st.dictQuery = term; st.dictText = ""
                if (term.length >= 2) { st.dictBusy = true; scope.launch { val r = withContext(Dispatchers.IO) {
                    // a word the dictionary does not know (a typo, "uygulams"): its right form is looked up instead
                    val fix = if (KeyboardDictionary.isKnown(term.lowercase())) null else runCatching { KeyboardDictionary.correct(lang.code, term.lowercase(), 3f).firstOrNull()?.word }.getOrNull()
                    (if (fix != null) KbDict.lookup(fix, lang.code).also { if (it.isNotEmpty()) st.dictQuery = fix } else "").ifEmpty { KbDict.lookup(term, lang.code) }
                }; st.dictText = r.ifEmpty { tr("Nothing found for \"$term\"", "\"$term\" için bir şey bulunamadı") }; st.dictBusy = false } }
            }
            // holding the emoji key: the GIF page of the emoji panel
            "gif" -> { finishWord("", false); st.emojiQuery = null; st.gifSearch = false; st.emojiTab = 12; st.panel = "emoji" }
            // Notes opens in the keyboard itself (a list to pick from, and the text of the field saved as a note); the app is one tap away inside it
            "notes" -> { st.noteDraft = null; st.panel = if (st.panel == "notes") "keys" else "notes" }
            "bookmarks" -> { st.panel = if (st.panel == "bookmarks") "keys" else "bookmarks" }
            "bookmarksApp" -> { st.panel = "keys"; runCatching { startActivity(android.content.Intent().setClassName(this, "com.umutk.pulse.ExtraToolActivity").putExtra("route", "bookmarks").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
            "aiWrite" -> st.panel = if (st.panel == "aiWrite") "keys" else "aiWrite"
            "notesApp" -> { st.panel = "keys"; runCatching { startActivity(android.content.Intent().setClassName(this, "com.umutk.pulse.ExtraToolActivity").putExtra("route", "notes").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
            // the board's pin (or a swipe on a card): pinned notes stay first, here and in Notes
            "notesNew" -> { st.panel = "keys"; runCatching { startActivity(android.content.Intent().setClassName(this, "com.umutk.pulse.extras.notes.NotesEntryActivity").putExtra("new", true).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
            "notesImport" -> { st.panel = "keys"; runCatching { startActivity(android.content.Intent().setClassName(this, "com.umutk.pulse.extras.notes.NotesImportActivity").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
            "notesSave" -> {
                val c = currentInputConnection ?: return
                finishWord("", false)
                val sel = c.getSelectedText(0)?.toString().orEmpty()
                val txt = sel.ifEmpty { c.getTextBeforeCursor(3000, 0)?.toString().orEmpty() + c.getTextAfterCursor(3000, 0)?.toString().orEmpty() }.trim()
                if (txt.isEmpty()) android.widget.Toast.makeText(this, tr("Nothing to save", "Kaydedilecek metin yok"), android.widget.Toast.LENGTH_SHORT).show()
                else runCatching {
                    val now = System.currentTimeMillis()
                    val n = com.umutk.pulse.extras.notes.Note(java.util.UUID.randomUUID().toString(), txt.lineSequence().first().take(60), txt, now)
                    com.umutk.pulse.extras.notes.NotesStore.save(this, listOf(n) + com.umutk.pulse.extras.notes.NotesStore.load(this))
                    st.noteRev++
                    android.widget.Toast.makeText(this, tr("Saved to Notes", "Notlara kaydedildi"), android.widget.Toast.LENGTH_SHORT).show()
                }
            }
            "stickers" -> st.panel = if (st.panel == "stickers") "keys" else "stickers"
            // the grammar check: the selected text, else the paragraph before the cursor, put right (spaces, repeated words, capitals, apostrophes)
            "grammar" -> {
                st.panel = "keys"
                val c = currentInputConnection ?: return
                finishWord("", false)
                val sel = c.getSelectedText(0)?.toString().orEmpty()
                val before = if (sel.isEmpty()) c.getTextBeforeCursor(400, 0)?.toString().orEmpty().substringAfterLast('\n') else ""
                val src = sel.ifEmpty { before }
                val fixed = KbGrammar.fix(src, lang.code)
                if (fixed == src) android.widget.Toast.makeText(this, tr("No problems found", "Sorun bulunamadı"), android.widget.Toast.LENGTH_SHORT).show()
                else { if (sel.isEmpty()) c.deleteSurroundingText(src.length, 0); c.commitText(fixed, 1); android.widget.Toast.makeText(this, tr("Fixed", "Düzeltildi"), android.widget.Toast.LENGTH_SHORT).show() }
            }
            // one-tap text tools (offline): a random password, the case of the selection or last word, the start / end of the line
            "passgen" -> {
                st.panel = "keys"
                finishWord("", false)
                val r = java.security.SecureRandom()
                val sets = listOf("abcdefghijkmnopqrstuvwxyz", "ABCDEFGHJKLMNPQRSTUVWXYZ", "23456789", "!@#$%*-_?")
                val all = sets.joinToString("")
                val chars = (sets.map { it[r.nextInt(it.length)] } + (1..12).map { all[r.nextInt(all.length)] }).shuffled(r)
                currentInputConnection?.commitText(chars.joinToString(""), 1)
            }
            "case" -> {
                st.panel = "keys"
                val c = currentInputConnection ?: return
                finishWord("", false)
                val sel = c.getSelectedText(0)?.toString().orEmpty()
                val src = sel.ifEmpty { c.getTextBeforeCursor(60, 0)?.toString().orEmpty().takeLastWhile { !it.isWhitespace() } }
                if (src.isEmpty()) return
                val tr = KeyboardPrefs.langList().firstOrNull() == "tr"
                val loc = if (tr) java.util.Locale("tr") else java.util.Locale.ROOT
                val out = when {
                    src == src.lowercase(loc) -> src.uppercase(loc)
                    src == src.uppercase(loc) -> src.lowercase(loc).replaceFirstChar { it.titlecase(loc) }
                    else -> src.lowercase(loc)
                }
                if (sel.isEmpty()) c.deleteSurroundingText(src.length, 0)
                c.commitText(out, 1)
            }
            "lineStart" -> { st.panel = "keys"; arrow(android.view.KeyEvent.KEYCODE_MOVE_HOME) }
            // the gamepad-like arrows of the menu: one letter left or right, the menu stays open for the next press
            "cursorLeft" -> arrow(android.view.KeyEvent.KEYCODE_DPAD_LEFT)
            "cursorRight" -> arrow(android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
            "lineEnd" -> { st.panel = "keys"; arrow(android.view.KeyEvent.KEYCODE_MOVE_END) }
            // from WM Keyboard (MIT): open an app, the flashlight, a web search of the selection or the word, an alarm from a time typed
            "apps" -> {
                val before = currentInputConnection?.getTextBeforeCursor(30, 0)?.toString().orEmpty()
                st.appsQuery = before.takeLastWhile { it.isLetterOrDigit() }
                st.panel = if (st.panel == "apps") "keys" else "apps"
            }
            "torch" -> { st.panel = "keys"; KbPhone.torch(this) }
            // emoji mix (WM Keyboard's idea): the two emoji before the cursor become one picture (Google's Emoji Kitchen, through emojik.vercel.app)
            "emojimix" -> {
                st.panel = "keys"
                val before = currentInputConnection?.getTextBeforeCursor(40, 0)?.toString().orEmpty()
                val pair = KbEmojiMix.lastTwo(before)
                if (pair == null) { android.widget.Toast.makeText(this, tr("Type two emoji first", "Önce iki emoji yaz"), android.widget.Toast.LENGTH_SHORT).show(); return }
                scope.launch {
                    val f = withContext(Dispatchers.IO) { KbEmojiMix.fetch(this@PulseKeyboardService, pair.first, pair.second) }
                    if (f == null) { android.widget.Toast.makeText(this@PulseKeyboardService, tr("No mix for these two", "Bu ikisinin karışımı yok"), android.widget.Toast.LENGTH_SHORT).show(); return@launch }
                    currentInputConnection?.deleteSurroundingText(pair.first.length + pair.second.length + pair.third, 0)
                    pasteVideo(f, "image/png")
                }
            }
            "websearch" -> {
                st.panel = "keys"
                val c = currentInputConnection
                val q = c?.getSelectedText(0)?.toString()?.trim().orEmpty().ifEmpty { c?.getTextBeforeCursor(200, 0)?.toString()?.substringAfterLast('\n')?.trim().orEmpty() }
                KbPhone.search(this, q)
            }
            "alarm" -> {
                st.panel = "keys"
                val before = currentInputConnection?.getTextBeforeCursor(80, 0)?.toString().orEmpty()
                KbPhone.alarm(this, before)
            }
            "dictInsert" -> { currentInputConnection?.commitText(st.dictText.lineSequence().firstOrNull { it.trimStart().startsWith("1.") }?.trim()?.removePrefix("1.")?.trim() ?: st.dictText.lineSequence().drop(1).firstOrNull().orEmpty(), 1); st.panel = "keys" }
            // the calculator and the converter: the selected expression, or the one right before the cursor; the answer goes in after it ("12*5" -> "12*5 = 60")
            "calc", "convert" -> {
                st.panel = "keys"
                val c = currentInputConnection ?: return
                finishWord("", false)
                val before = c.getTextBeforeCursor(60, 0)?.toString().orEmpty()
                val ans = if (id == "calc") (KbCalc.tail(before)?.let { KbCalc.eval(it) }?.let { KbCalc.format(it) }) else KbUnits.tail(before)
                if (ans != null) c.commitText(" = $ans", 1)
                // nothing to work out yet: the numbers and signs page opens, and the answer of what is typed there comes up on the bar by itself
                else if (id == "calc") st.page = 1
                else android.widget.Toast.makeText(this, if (id == "calc") tr("Type a sum first, such as 12*5", "Önce bir işlem yaz, örn. 12*5") else tr("Type a unit first, such as 10 km to mi", "Önce bir birim yaz, örn. 10 km to mi"), android.widget.Toast.LENGTH_SHORT).show()
            }
            // the camera's text: a small window takes the photo, reads it on the phone and puts the text on the clipboard (the bar offers it)
            "scan" -> {
                st.panel = "keys"
                runCatching { startActivity(android.content.Intent(this, ScanTextActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
            "gamepad" -> st.panel = if (st.panel == "gamepad") "keys" else "gamepad"
            "lang" -> lang()
            // the e-mail key: "@" and the chosen domain go in at the cursor, nothing before it is touched
            "email" -> { st.panel = "keys"; insertEmailDomain() }
            "voice" -> { st.panel = "keys"; voice() }
            "translate" -> {
                st.panel = "keys"
                // a selection is translated at once; otherwise the translation bar opens (or closes)
                if (currentInputConnection?.getSelectedText(0)?.isNotEmpty() == true) translate() else transOp(if (st.trans) "close" else "open")
            }
            "back" -> st.panel = "keys"
            "emoji" -> { st.emojiTab = if (st.recents.isEmpty()) 1 else 0; st.panel = "emoji" }
            "resize" -> st.panel = "resize"
            "settings", "languages" -> {
                st.panel = "keys"
                startActivity(Intent().setClassName(this, "com.umutk.pulse.ExtraToolActivity").putExtra("route", "keyboard").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            "theme" -> { val l = KeyboardThemes.ids; KeyboardPrefs.theme = l[(l.indexOf(KeyboardPrefs.theme) + 1).mod(l.size)]; KeyboardPrefs.save(this) }
            // the dark veil on and off, on the part of the keyboard chosen in the settings
            "shade" -> { if (KeyboardPrefs.shade != 0) { KeyboardPrefs.shadeLast = KeyboardPrefs.shade; KeyboardPrefs.shade = 0 } else KeyboardPrefs.shade = KeyboardPrefs.shadeLast.coerceIn(1, 5); runCatching { KeyboardPrefs.save(this) } }
            "incognito" -> st.incognito = !st.incognito
            // the keyboard floats (or docks again) for as long as it is open; the saved choice in the settings stays as it was
            "toys" -> st.panel = if (st.panel == "toys") "keys" else "toys"
            "float" -> { st.panel = "keys"; KeyboardPrefs.floatSession = !KeyboardPrefs.floatSession; kbRoot?.requestLayout() }
            "keyPreview" -> { KeyboardPrefs.keyPopups = !KeyboardPrefs.keyPopups; runCatching { KeyboardPrefs.save(this) } }
            "autocorrect" -> { KeyboardPrefs.autocorrect = !KeyboardPrefs.autocorrect; KeyboardPrefs.save(this) }
            "aifix" -> { st.panel = "keys"; aiFix() }
            "tidy" -> { st.panel = "keys"; tidyText() }
            // media controls (WM Keyboard's idea): the music or video playing in any app
            "media" -> { val am = getSystemService(AUDIO_SERVICE) as android.media.AudioManager; listOf(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.ACTION_UP).forEach { a -> am.dispatchMediaKeyEvent(android.view.KeyEvent(a, android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)) } }
            "mediaNext" -> { val am = getSystemService(AUDIO_SERVICE) as android.media.AudioManager; listOf(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.ACTION_UP).forEach { a -> am.dispatchMediaKeyEvent(android.view.KeyEvent(a, android.view.KeyEvent.KEYCODE_MEDIA_NEXT)) } }
            // the choice with pictures (full, left, right, split) instead of cycling blind
            "onehand" -> st.panel = if (st.panel == "layout") "keys" else "layout"
            "arrows" -> { KeyboardPrefs.arrows = !KeyboardPrefs.arrows; KeyboardPrefs.save(this) }
            "keyset" -> st.panel = if (st.panel == "keyset") "keys" else "keyset"
            "layout" -> st.panel = if (st.panel == "layout") "keys" else "layout"
            // (turned sideways the keyboard has its own two switches)
            "numbers" -> { if (st.land) KeyboardPrefs.landNumberRow = !KeyboardPrefs.landNumberRow else KeyboardPrefs.numberRow = !KeyboardPrefs.numberRow; KeyboardPrefs.save(this) }
            "proRow" -> { if (KeyboardPrefs.theme == "samsung") KeyboardPrefs.samProRow = !KeyboardPrefs.samProRow else if (st.land) KeyboardPrefs.landProRow = !KeyboardPrefs.landProRow else KeyboardPrefs.proRow = !KeyboardPrefs.proRow; KeyboardPrefs.save(this) }
            "glide" -> { KeyboardPrefs.glide = !KeyboardPrefs.glide; KeyboardPrefs.save(this) }
        }
        if (id == "resize") return
        if (st.panel == "keys") KeyboardPrefs.save(this)
    }

    /**
     * Translates the selected text, or the text before the cursor, inside the keyboard (the MyMemory service, no key needed) and puts the translation in its place.
     * From the language of the keyboard to the next one of the keyboard's languages (Turkish and English by default).
     */
    /** Free translation services, no key: MyMemory first, then two Lingva servers. Null when none answers. */
    private fun translateText(text: String, from: String, to: String): String? {
        fun get(u: String): String? = runCatching {
            val conn = (java.net.URL(u).openConnection() as java.net.HttpURLConnection).apply { connectTimeout = 8000; readTimeout = 12000; setRequestProperty("User-Agent", "Pulse-Keyboard") }
            if (conn.responseCode != 200) null else conn.inputStream.bufferedReader().use { it.readText() }
        }.getOrNull()
        val q = java.net.URLEncoder.encode(text, "UTF-8").replace("+", "%20")
        // the best machine translation first: Google's own translate service (the one the other keyboards use), then its mirrors, and MyMemory last
        get("https://translate.googleapis.com/translate_a/single?client=gtx&sl=$from&tl=$to&dt=t&q=$q")?.let { b ->
            runCatching {
                val parts = org.json.JSONArray(b).getJSONArray(0)
                (0 until parts.length()).joinToString("") { parts.getJSONArray(it).optString(0, "") }
            }.getOrNull()?.takeIf { it.isNotBlank() && !it.equals(text, true) }?.let { return it }
        }
        get("https://api.mymemory.translated.net/get?q=$q&langpair=$from%7C$to")?.let { b ->
            runCatching { org.json.JSONObject(b).getJSONObject("responseData").getString("translatedText") }.getOrNull()
                ?.takeIf { it.isNotBlank() && !it.contains("MYMEMORY WARNING", true) && !it.equals(text, true) }?.let { return it }
        }
        for (host in listOf("lingva.ml", "lingva.thedaviddelta.com")) {
            get("https://$host/api/v1/$from/$to/$q")?.let { b ->
                runCatching { org.json.JSONObject(b).getString("translation") }.getOrNull()?.takeIf { it.isNotBlank() }?.let { return it }
            }
        }
        return null
    }

    private var transJob: Job? = null
    private val transLangs = listOf("en", "tr", "de", "fr", "es", "it", "pt", "ru", "ar", "nl", "pl", "ja", "ko", "zh")

    override fun transOp(op: String) {
        when (op) {
            "open" -> {
                val langs = KeyboardPrefs.langList().map { KeyboardLayouts.dict(it) }.distinct()
                val from = KeyboardLayouts.dict(st.lang)
                st.transFrom = from; st.transTo = langs.firstOrNull { it != from } ?: if (from == "tr") "en" else "tr"
                st.transOut = ""; st.transIn = ""; st.trans = true; st.toolbar = false; scheduleTrans()
            }
            "close" -> { st.trans = false; transJob?.cancel(); st.transOut = ""; st.transIn = ""; st.transBusy = false }
            "swap" -> { val f = st.transFrom; st.transFrom = st.transTo; st.transTo = f; st.transOut = ""; scheduleTrans() }
            "from" -> { st.transFrom = transLangs[(transLangs.indexOf(st.transFrom) + 1) % transLangs.size]; st.transOut = ""; scheduleTrans() }
            "to" -> { st.transTo = transLangs[(transLangs.indexOf(st.transTo) + 1) % transLangs.size]; st.transOut = ""; scheduleTrans() }
            "apply" -> {
                val out = st.transOut
                val ic = currentInputConnection ?: return
                if (out.isBlank()) return
                finishWord("", false)
                // what was typed in the bar: the translation goes into the text box at the cursor; nothing typed: the text of the box itself is replaced
                if (st.transIn.isEmpty()) { val raw = ic.getTextBeforeCursor(400, 0)?.toString().orEmpty(); ic.deleteSurroundingText(raw.length, 0) }
                ic.commitText(out, 1)
                transOp("close"); afterText()
            }
        }
    }

    /** Translates the text before the cursor a moment after the last key, for the bar. */
    private fun scheduleTrans() {
        transJob?.cancel()
        if (!st.trans) return
        val text = st.transIn.trim().ifEmpty { currentInputConnection?.getTextBeforeCursor(400, 0)?.toString().orEmpty().trim() }
        if (text.isEmpty() || st.transFrom == st.transTo) { st.transOut = ""; st.transBusy = false; return }
        val from = st.transFrom; val to = st.transTo
        transJob = scope.launch {
            delay(600); st.transBusy = true
            val out = withContext(Dispatchers.IO) { translateText(text, from, to) }
            if (st.trans && from == st.transFrom && to == st.transTo) { st.transOut = out.orEmpty(); st.transBusy = false }
        }
    }

    private fun translate() {
        val c = currentInputConnection ?: return
        val sel = c.getSelectedText(0)?.toString()?.takeIf { it.isNotBlank() }
        val rawBefore = c.getTextBeforeCursor(400, 0)?.toString().orEmpty()
        val typed = (sel ?: rawBefore).trim()
        // nothing typed or selected: the copied text is translated and put in
        val clip = if (typed.isEmpty()) (getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager)?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()?.trim().orEmpty() else ""
        val text = typed.ifEmpty { clip }
        if (text.isEmpty()) { android.widget.Toast.makeText(this, com.umutk.pulse.tr("Type or select the text to translate", "Çevrilecek yazıyı yazın ya da seçin"), android.widget.Toast.LENGTH_SHORT).show(); return }
        val langs = KeyboardPrefs.langList().map { KeyboardLayouts.dict(it) }.distinct()
        val from = KeyboardLayouts.dict(st.lang)
        val to = langs.firstOrNull { it != from } ?: if (from == "tr") "en" else "tr"
        android.widget.Toast.makeText(this, com.umutk.pulse.tr("Translating…", "Çevriliyor…"), android.widget.Toast.LENGTH_SHORT).show()
        scope.launch(Dispatchers.IO) {
            val out = translateText(text.take(480), from, to)
            withContext(Dispatchers.Main) {
                val ic = currentInputConnection ?: return@withContext
                if (out == null) { android.widget.Toast.makeText(this@PulseKeyboardService, com.umutk.pulse.tr("Could not translate", "Çevrilemedi"), android.widget.Toast.LENGTH_SHORT).show(); return@withContext }
                finishWord("", false)
                // a selection is replaced by committing over it; the text before the cursor is deleted first
                if (sel == null && typed.isNotEmpty()) ic.deleteSurroundingText(rawBefore.length, 0)
                ic.commitText(out, 1)
                afterText()
            }
        }
    }

    override fun hide() {
        finishWord("", false); requestHideSelf(0)
    }

    private var speech: SpeechRun? = null
    private var voiceTurn = 0

    /**
     * Speech typing: listens right here, in the keyboard, and writes what was said into the field; the keyboard stays up. The engines are tried in turn
     * (SpeechEngines: Samsung's with root, Google's, the others), then Whisper or Pulse AI's model on the phone; when nothing can listen the panel says so.
     */
    override fun voice() {
        finishWord("", false)
        if (st.panel == "voice") { stopListening(); st.panel = "keys"; return }
        val turn = ++voiceTurn
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            scope.launch {
                withContext(Dispatchers.IO) { runCatching { if (com.umutk.pulse.Shell.root == true) com.umutk.pulse.Shell.runRoot("pm grant $packageName android.permission.RECORD_AUDIO") } }
                if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) voice()
                else runCatching { startActivity(android.content.Intent(this@PulseKeyboardService, MicAskActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
            return
        }
        if (KeyboardPrefs.voiceWhisper && com.umutk.pulse.extras.ai.Transcriber.dictates(this)) { whisperDictation(); return }
        // the keyboard's own listening panel covers the keys; the words are written into the field as they are recognised
        st.voiceText = com.umutk.pulse.tr("Starting…", "Başlıyor…"); st.listening = false; st.panel = "voice"
        val tag = when (lang.code) { "tr" -> "tr-TR"; "en" -> "en-US"; else -> lang.locale.toLanguageTag() }
        val i = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, tag)
            .putExtra(android.speech.RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
            .putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        fun words(b: android.os.Bundle?) = b?.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
        scope.launch {
            val engines = withContext(Dispatchers.IO) { SpeechEngines.order(this@PulseKeyboardService) }
            if (turn != voiceTurn || st.panel != "voice") return@launch
            speech?.cancel()
            speech = SpeechRun(this@PulseKeyboardService, engines, i, object : android.speech.RecognitionListener {
                override fun onReadyForSpeech(params: android.os.Bundle?) { st.voiceText = ""; st.listening = true }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { st.listening = false }
                override fun onError(error: Int) {
                    speech = null; st.listening = false
                    // stopped by the user: nothing more to say
                    if (turn != voiceTurn || st.panel != "voice") return
                    if (error == android.speech.SpeechRecognizer.ERROR_NO_MATCH || error == android.speech.SpeechRecognizer.ERROR_SPEECH_TIMEOUT) voiceFail(com.umutk.pulse.tr("Nothing was heard", "Bir şey duyulmadı"))
                    else if (com.umutk.pulse.extras.ai.Transcriber.dictates(this@PulseKeyboardService)) whisperDictation()
                    else voiceFail(if (engines.isEmpty()) com.umutk.pulse.tr("No speech engine on this phone", "Bu telefonda ses tanıma motoru yok") else com.umutk.pulse.tr("The speech engines did not answer", "Ses tanıma motorları cevap vermedi") + " ($error)")
                }
                override fun onResults(results: android.os.Bundle?) {
                    speech = null; st.listening = false
                    if (turn != voiceTurn) return
                    if (st.panel == "voice") st.panel = "keys"
                    val text = words(results)
                    if (text.isNotBlank()) { currentInputConnection?.commitText(text.trim() + " ", 1); afterText() }
                }
                override fun onPartialResults(partial: android.os.Bundle?) { st.voiceText = words(partial) }
                override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
            }).also { it.start() }
        }
    }

    /** Why there is no dictation, on the listening panel for a moment; then the keys again. */
    private fun voiceFail(why: String) {
        val turn = voiceTurn
        st.listening = false; st.voiceText = why; st.panel = "voice"
        scope.launch { delay(2600); if (turn == voiceTurn && st.panel == "voice" && !st.listening && st.voiceText == why) { st.panel = "keys"; st.voiceText = "" } }
    }

    @Volatile private var whisperRec: android.media.AudioRecord? = null
    @Volatile private var whisperStop = false

    /**
     * Speech typing on the phone itself, with Whisper, else the Pulse AI model that hears (Gemma on LiteRT-LM) (nothing is sent anywhere): it records until the voice key is pressed again (or 30 seconds), then listens to
     * the recording and writes the words. Used when the setting is on and a speech model is there.
     */
    private fun whisperDictation() {
        if (whisperRec != null) { whisperStop = true; return }
        val rate = 16000
        val min = android.media.AudioRecord.getMinBufferSize(rate, android.media.AudioFormat.CHANNEL_IN_MONO, android.media.AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)
        val rec = runCatching { android.media.AudioRecord(android.media.MediaRecorder.AudioSource.MIC, rate, android.media.AudioFormat.CHANNEL_IN_MONO, android.media.AudioFormat.ENCODING_PCM_16BIT, min * 4) }.getOrNull()
        if (rec == null || rec.state != android.media.AudioRecord.STATE_INITIALIZED) { rec?.release(); voiceFail(com.umutk.pulse.tr("The microphone is in use", "Mikrofon kullanımda")); return }
        whisperRec = rec; whisperStop = false
        st.voiceText = ""; st.panel = "voice"; st.listening = true
        Thread {
            val pcm = java.io.ByteArrayOutputStream()
            val buf = ShortArray(min)
            val t0 = android.os.SystemClock.uptimeMillis()
            runCatching {
                rec.startRecording()
                while (!whisperStop && android.os.SystemClock.uptimeMillis() - t0 < 30_000L) {
                    val n = rec.read(buf, 0, buf.size)
                    if (n > 0) for (i in 0 until n) { pcm.write(buf[i].toInt() and 0xFF); pcm.write((buf[i].toInt() shr 8) and 0xFF) }
                }
            }
            runCatching { rec.stop() }; rec.release(); whisperRec = null
            val bytes = pcm.toByteArray()
            val samples = FloatArray(bytes.size / 2) { i -> ((bytes[2 * i].toInt() and 0xFF) or (bytes[2 * i + 1].toInt() shl 8)).toShort() / 32768f }
            android.os.Handler(mainLooper).post { st.listening = false; st.voiceText = com.umutk.pulse.tr("Listening to what you said…", "Söylediğin dinleniyor…") }
            val text = if (samples.size < 8000) "" else runCatching { kotlinx.coroutines.runBlocking { com.umutk.pulse.extras.ai.Transcriber.dictation(this@PulseKeyboardService, samples, lang.code.take(2)) }.orEmpty() }.getOrDefault("")
            android.os.Handler(mainLooper).post {
                st.panel = "keys"; st.voiceText = ""
                if (text.isNotBlank()) { currentInputConnection?.commitText("$text ", 1); afterText() }
            }
        }.start()
    }

    private fun stopListening() {
        if (whisperRec != null) { whisperStop = true; return }
        st.listening = false
        // not listening yet: given up; listening: what was said until now is still written
        speech?.stop() ?: run { voiceTurn++ }
    }

    override fun feedback() {
        if (KeyboardPrefs.haptic) {
            // the strength slider: a short, soft pulse of its own instead of the system's key tap, which is strong on many phones
            val ms = KeyboardPrefs.hapticMs.coerceIn(1, 40)
            val vib = getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
            if (vib != null && vib.hasVibrator()) {
                if (android.os.Build.VERSION.SDK_INT >= 26) vib.vibrate(android.os.VibrationEffect.createOneShot((4 + ms / 3).toLong(), if (vib.hasAmplitudeControl()) (12 + ms * 5).coerceAtMost(255) else android.os.VibrationEffect.DEFAULT_AMPLITUDE))
                else @Suppress("DEPRECATION") vib.vibrate((4 + ms / 3).toLong())
            } else window.window?.decorView?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        if (KeyboardPrefs.sound) { if (KeyboardPrefs.soundKind == 0) (getSystemService(Context.AUDIO_SERVICE) as? AudioManager)?.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, -1f) else KeyboardEffects.play(KeyboardPrefs.soundKind) }
    }

    /** Turkish endings on a name take the apostrophe as the word is typed: Adana + da is Adana'da, Pelin + den is Pelin'den. */
    private var autoApos = false
    private fun apostropheAfterName(c: android.view.inputmethod.InputConnection) {
        // an apostrophe put in on its own is placed again as the word grows: Hat'a + y + ı is Hatay'ı, not Hat'ayı (the longest name wins)
        if (word.indexOf('\'') >= 0) { if (!autoApos) return; val i = word.indexOf('\''); word.deleteCharAt(i); autoApos = false }
        val w = word.toString().lowercase(lang.locale)
        // a place with its head word, after a space: Ağrı Dağı'na, Van Gölü'ne, Ege Denizi'nden (the apostrophe goes after the head word)
        val before = c.getTextBeforeCursor(word.length + 1, 0)?.toString().orEmpty()
        if (before.length == word.length + 1 && before.first() == ' ') {
            for (h in TR_GEO_HEADS) {
                if (!w.startsWith(h)) continue
                val rest = w.substring(h.length)
                if (rest.isNotEmpty() && rest.length <= 4 && rest in TR_ENDINGS) {
                    word.setLength(0); word.append(h.substring(0, 1).uppercase(lang.locale)).append(h.substring(1)).append('\'').append(rest)
                    autoApos = true; return
                }
            }
        }
        for (cut in w.length - 1 downTo 3) {
            val rest = w.substring(cut)
            if (rest.length > 4) break
            val stem = w.substring(0, cut)
            if (stem in KeyboardDictionary.properNouns && stem !in KeyboardDictionary.commonNames && rest in TR_ENDINGS) {
                val cap = stem.substring(0, 1).uppercase(lang.locale) + stem.substring(1)
                word.setLength(0); word.append(cap).append('\'').append(rest)
                autoApos = true; return
            }
        }
    }

    override fun emoji(e: String) {
        val c = currentInputConnection ?: return
        val activeWord = word.toString()
        val before = c.getTextBeforeCursor(maxOf(128, activeWord.length + 1), 0)?.toString().orEmpty()
        val token = before.takeLastWhile { !it.isWhitespace() }
        val replaceLength = if (activeWord.isNotEmpty()) activeWord.length
            else if (token.isNotEmpty() && token.any(Char::isLetter) && token.all { it.isLetterOrDigit() || it == '\'' || it == '’' }) token.length
            else 0
        val replaceWord = replaceLength > 0 && before.lastOrNull()?.isWhitespace() != true
        finishWord("", false)
        if (replaceWord) c.deleteSurroundingText(replaceLength, 0)
        c.commitText(e, 1)
        // pictures (block shading, multi-line art) are not kept in the recent emoji: they show as broken dots there
        if (!isArt(e)) {
            st.recents = (listOf(e) + st.recents.filter { it != e }).take(60)
            getSharedPreferences("pulse_keyboard", Context.MODE_PRIVATE).edit().putString("recents", st.recents.joinToString("\n")).apply()
        }
        lastWasSpace = false
    }

    override fun typeRaw(s: String) {
        val c = currentInputConnection ?: return
        if (artTyping()) { st.artIn += s; return }
        finishWord("", false)
        c.commitText(s, 1)
        lastWasSpace = false
    }

    override fun insertArt(s: String) {
        val c = currentInputConnection ?: return
        finishWord("", false)
        // the text box of the page is emptied, so the next text starts fresh; the page stays open
        c.commitText(s, 1); st.artIn = ""; lastWasSpace = false; afterText()
    }

    override fun paste(s: String) {
        val c = currentInputConnection ?: return
        finishWord("", false)
        c.commitText(s, 1); st.panel = "keys"; afterText()
    }

    // ---- swipe typing, extra keys -------------------------------------------------------------------------------------------------------------------

    override fun glide(letters: String) {
        val c = currentInputConnection ?: return
        val found = dictCodes(st.lang).flatMap { KeyboardDictionary.glide(it, letters, 4) }.distinct().take(4)
        if (found.isEmpty()) return
        // a word swiped in the text-and-art box goes into the box, never into the app's field
        if (artTyping()) { val w = if (st.shift > 0) found[0].replaceFirstChar { it.titlecase(lang.locale) } else found[0]; st.artIn += (if (st.artIn.isNotEmpty() && !st.artIn.endsWith(" ")) " " else "") + w + " "; if (st.shift == 1) st.shift = 0; return }
        finishWord(" ", true)
        // a word swiped right after another is a new word
        val before = c.getTextBeforeCursor(1, 0)?.toString().orEmpty()
        if (before.isNotEmpty() && !before[0].isWhitespace() && before[0] !in "([{\"'") c.commitText(" ", 1)
        val up = st.shift > 0
        fun fix(w: String) = if (up) w.replaceFirstChar { it.titlecase(lang.locale) } else w
        val words = found.map { fix(it) }
        c.commitText(words[0] + " ", 1)
        if (st.shift == 1) st.shift = 0
        if (KeyboardPrefs.learn && !st.plain && !st.incognito) KeyboardDictionary.learn(this, prevWord, words[0])
        prevWord = words[0]; lastGlide = words[0]; glideAlts = words
        lastWasSpace = true; spaceTap = SystemClock.uptimeMillis(); punctTyped = false
        slotWords = arrayOf(words.getOrElse(1) { "" }, words[0], words.getOrElse(2) { "" })
        st.slots = slotWords.toList()
    }

    private fun metaNow(): Int {
        var m = 0
        if (st.ctrl > 0) m = m or KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        if (st.alt > 0) m = m or KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON
        if (st.win > 0) m = m or KeyEvent.META_META_ON or KeyEvent.META_META_LEFT_ON
        if (st.shiftMod > 0) m = m or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        return m
    }

    /** A one-shot modifier is used up by the key it was waiting for. */
    private fun useModifiers() {
        // a modifier that is held down stays for the next key too (and is let go with the finger)
        heldUsed.addAll(heldMods.keys)
        if (st.ctrl == 1 && "ctrl" !in heldMods) st.ctrl = 0
        if (st.alt == 1 && "alt" !in heldMods) st.alt = 0
        if (st.win == 1 && "win" !in heldMods) st.win = 0
        if (st.shiftMod == 1 && "shiftm" !in heldMods) st.shiftMod = 0
    }

    private val heldMods = HashMap<String, Long>()
    private val heldPrev = HashMap<String, Int>()
    private val heldUsed = HashSet<String>()

    /**
     * Ctrl, Alt, Win and Shift of the extra row: a finger held on one works as on a real keyboard (the keys pressed meanwhile get the modifier, which goes when the finger lifts);
     * a quick tap without another key still switches it on for the next key (and twice to lock it), as before.
     */
    /** The Win key held: the action chosen in Settings (Pulse's Circle to Search by default; the keyboard goes down first so it is not in the picture). */
    private fun winAction() {
        val act = KeyboardPrefs.winAction
        val pulse = act == KeyboardAssistant.PULSE
        if (pulse && com.umutk.pulse.extras.cts.CircleToSearchAccessibilityService.instance != null) requestHideSelf(0)
        kbRoot?.postDelayed({
            if (!KeyboardAssistant.launch(this, act) { isInputViewShown })
                android.widget.Toast.makeText(this, tr("Turn on Circle to Search in Pulse's Extra apps", "Pulse Ek uygulamalar'dan Circle to Search'ü aç"), android.widget.Toast.LENGTH_LONG).show()
        }, if (pulse) 110L else 0L)
    }

    override fun modHold(id: String, down: Boolean) {
        fun get() = when (id) { "ctrl" -> st.ctrl; "alt" -> st.alt; "win" -> st.win; else -> st.shiftMod }
        fun set(v: Int) { when (id) { "ctrl" -> st.ctrl = v; "alt" -> st.alt = v; "win" -> st.win = v; else -> st.shiftMod = v } }
        if (down) {
            finishWord("", false)
            heldPrev[id] = get(); heldMods[id] = SystemClock.uptimeMillis(); heldUsed.remove(id)
            if (get() == 0) set(1)
            // the Win key held for a moment: Circle to Search, on purpose (it is blocked otherwise while the keyboard is up)
            if (id == "win" && KeyboardPrefs.winAction != KeyboardAssistant.NONE) { val t0 = heldMods[id]; kbRoot?.postDelayed({ if (heldMods[id] == t0 && id !in heldUsed) { heldUsed.add(id); set(heldPrev[id] ?: 0); winAction() } }, WIN_HOLD_MS) }
        } else {
            val prev = heldPrev.remove(id) ?: 0; val t0 = heldMods.remove(id) ?: return
            val used = heldUsed.remove(id)
            set(if (!used && SystemClock.uptimeMillis() - t0 < 450L) (prev + 1) % 3 else prev)
        }
    }

    /**
     * A key of the screen keyboard, sent to the app. Without these flags Android takes an arrow, Tab, Esc... for a person using a keyboard to move about: the app leaves
     * "touch mode" and draws its keyboard-navigation highlight (a layer over the screen that stays). A soft keyboard's key is marked as such, and as one that keeps touch mode
     * (what the system's own sendDownUpKeyEvents does too).
     */
    private fun softKey(t: Long, action: Int, code: Int, meta: Int) =
        KeyEvent(t, t, action, code, 0, meta, android.view.KeyCharacterMap.VIRTUAL_KEYBOARD, 0, KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE)

    private fun sendKey(code: Int, extraMeta: Int = 0) {
        endFlash()
        val c = currentInputConnection ?: return
        val t = SystemClock.uptimeMillis(); val meta = metaNow() or extraMeta
        c.sendKeyEvent(softKey(t, KeyEvent.ACTION_DOWN, code, meta))
        c.sendKeyEvent(softKey(t, KeyEvent.ACTION_UP, code, meta))
        useModifiers()
    }

    /** A letter typed while Ctrl, Alt, Win or Shift waits: the key press with those modifiers (Ctrl+C and so on), not the letter. */
    private fun sendChord(ch: Char): Boolean {
        finishWord("", false)
        // Win + D / L / A / N: what the phone has for them (home, lock, quick settings, notifications), through the accessibility helper
        if (st.win > 0 && st.ctrl == 0) {
            val g = when (ch.lowercaseChar()) {
                'd' -> android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME
                'l' -> android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN
                'a' -> android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS
                'n' -> android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
                else -> 0
            }
            if (g != 0) {
                if (g == android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME) runCatching { startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                else com.umutk.pulse.extras.launcher.globalAction(this, g)
                useModifiers(); return true
            }
        }
        // A terminal interprets these as control characters (Ctrl+C interrupts, Ctrl+D sends EOF, Ctrl+Z suspends); never turn them into editor actions.
        if (st.terminal && st.plain && st.ctrl > 0 && st.alt == 0 && st.win == 0) {
            // Ctrl+A in a terminal too selects all the text (not the line start of a shell), and the bar offers Copy right after
            if (ch.lowercaseChar() == 'a') {
                edit("selectAll"); st.copyAsk = true
                useModifiers(); if (st.shift == 1) st.shift = 0
                return true
            }
            // Ctrl+V: the clipboard is written into the terminal as text (a terminal's own ^V only quotes the next key)
            if (ch.lowercaseChar() == 'v') {
                val clip = runCatching { (getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager).primaryClip?.getItemAt(0)?.coerceToText(this)?.toString() }.getOrNull()
                // our own terminal takes it as a paste (whole, so its lines do not run one by one); the others get it as typed text
                if (!clip.isNullOrEmpty()) { if (currentInputEditorInfo?.packageName == packageName) currentInputConnection?.performContextMenuAction(android.R.id.paste) else currentInputConnection?.commitText(clip.trimEnd('\n', '\r'), 1) }
                useModifiers(); if (st.shift == 1) st.shift = 0
                return true
            }
            val code = KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD)
                .getEvents(charArrayOf(ch.lowercaseChar()))
                ?.firstOrNull { it.action == KeyEvent.ACTION_DOWN && it.keyCode !in setOf(59, 60, 57, 58, 113, 114, 117, 118) }
                ?.keyCode ?: return false
            val shift = if (ch.isUpperCase() || st.shift > 0) KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON else 0
            sendKey(code, shift)
            if (st.shift == 1) st.shift = 0
            return true
        }
        // Ctrl with A, C, X, V, Z, Y: the editor's own actions (a raw key chord is not understood by every text field, and some typed the letter after it)
        if (st.ctrl > 0 && st.alt == 0 && st.win == 0) {
            val act = when (ch.lowercaseChar()) {
                'a' -> "selectAll"; 'c' -> "copy"; 'x' -> "cut"; 'v' -> "paste"; 'y' -> "redo"
                'z' -> if (ch.isUpperCase() || st.shiftMod > 0) "redo" else "undo"
                else -> null
            }
            if (act != null) { edit(act); if (act == "selectAll") st.copyAsk = true; useModifiers(); if (st.shift == 1) st.shift = 0; return true }
        }
        val evs = KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD).getEvents(charArrayOf(ch.lowercaseChar())) ?: return false
        val shifted = ch.isUpperCase() || st.shift > 0
        // the key once: the map gives a DOWN and an UP event per key, and sending the key for each of them typed it twice (Alt+S wrote the ß of the Alt and then a plain s,
        // because the one-shot Alt was already used up by the first press)
        evs.filter { it.action == KeyEvent.ACTION_DOWN && it.keyCode !in setOf(59, 60, 57, 58, 113, 114, 117, 118) }.map { it.keyCode }.distinct()
            .forEach { code -> sendKey(code, if (shifted) KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON else 0) }
        if (st.shift == 1) st.shift = 0
        return true
    }

    override fun padKey(code: Int, down: Boolean) {
        val c = currentInputConnection ?: return
        val t = SystemClock.uptimeMillis()
        val src = if (code in 19..22) android.view.InputDevice.SOURCE_DPAD or android.view.InputDevice.SOURCE_GAMEPAD else android.view.InputDevice.SOURCE_GAMEPAD
        c.sendKeyEvent(KeyEvent(t, t, if (down) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP, code, 0, 0, -1, 0, 0, src))
    }

    /** "@gmail.com" (or the domain chosen in the settings) at the cursor. */
    private fun insertEmailDomain() {
        val c = currentInputConnection ?: return
        finishWord("", false)
        val d = KeyboardPrefs.emailDomain.trim().removePrefix("@").ifEmpty { "gmail.com" }
        val before = c.getTextBeforeCursor(1, 0)?.toString().orEmpty()
        // when an "@" is already there only the domain is added
        c.commitText(if (before == "@") d else "@$d", 1)
        afterText()
    }

    /** Pulse's Task Manager (the Processes page), over whatever is on the screen. */
    private fun openTaskManager() {
        runCatching { startActivity(Intent(this, com.umutk.pulse.MainActivity::class.java).putExtra("start", "processes").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)) }
    }

    /** The Game layout's keys go down and come up with the finger, like a hardware keyboard's: W held keeps walking. */
    private val gameDownAt = HashMap<Int, Long>()
    override fun gameHold(id: String, down: Boolean): Boolean {
        val d = ExtraKeys.byId(id) ?: return false
        if (d.code == 0 || !id.startsWith("g") || id == "gShift" || id == "gCtrl") return false
        val c = currentInputConnection ?: return false
        val now = SystemClock.uptimeMillis()
        if (down) { gameDownAt[d.code] = now; c.sendKeyEvent(softKey(now, KeyEvent.ACTION_DOWN, d.code, metaNow())) }
        else c.sendKeyEvent(softKey(gameDownAt.remove(d.code) ?: now, KeyEvent.ACTION_UP, d.code, metaNow()))
        return true
    }

    private var lastEscAt = 0L

    override fun extraKey(id: String) {
        val d = ExtraKeys.byId(id) ?: return
        if (id == "copy") { edit(id); return }
        // a character key of the Termux rows (/ - | ~ _ \\): typed as a key of the board is, so a waiting Ctrl or Alt goes with it
        if (d.text.isNotEmpty()) { type(d.text); return }
        finishWord("", false); lastGlide = null; lastWasSpace = false
        when (id) {
            // Ctrl + Shift + Esc on the key bar: the Task Manager (the keyboard used to close at that chord)
            "esc" -> if (st.ctrl > 0 && st.shiftMod > 0) { openTaskManager(); useModifiers(); st.ctrl = 0; st.shiftMod = 0 }
                // in a terminal, Esc twice quickly is Ctrl+C (stops what runs)
                else if (st.terminal && SystemClock.uptimeMillis() - lastEscAt < 450L) { lastEscAt = 0L; sendKey(KeyEvent.KEYCODE_C, KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON) }
                else { lastEscAt = SystemClock.uptimeMillis(); if (d.code != 0) sendKey(d.code) }
            "ctrl" -> st.ctrl = (st.ctrl + 1) % 3
            "alt" -> st.alt = (st.alt + 1) % 3
            "win" -> st.win = (st.win + 1) % 3
            "shiftm" -> st.shiftMod = (st.shiftMod + 1) % 3
            "fn" -> st.fnOpen = !st.fnOpen
            "email" -> insertEmailDomain()
            "selectAll", "copy", "cut", "paste", "undo", "redo" -> edit(id)
            // Alt + Tab: the phone's recent apps (the accessibility helper), as the editor cannot switch windows
            "tab" -> if (st.alt > 0) { if (com.umutk.pulse.features.CoverAccessibilityService.instance?.altTabFromKeyboard() != true) com.umutk.pulse.extras.launcher.globalAction(this, android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_RECENTS); useModifiers() } else sendKey(d.code)
            else -> if (d.code != 0) sendKey(d.code)
        }
    }

    // ---- shift, suggestions ------------------------------------------------------------------------------------------------------------------------

    /** The sentence start puts the shift on, as the field asks. */
    private fun updateCaps() {
        if (!KeyboardPrefs.autoCap || st.plain || st.shift == 2) return
        // automatic capitals belong to the first letter of a sentence only: while a word is under way, the rest of it stays small
        if (word.isNotEmpty()) return
        val c = currentInputConnection ?: return
        val info = currentInputEditorInfo ?: return
        if (info.inputType and InputType.TYPE_MASK_CLASS != InputType.TYPE_CLASS_TEXT) return
        // the field's own flag first; many fields (browsers, chat boxes) set none, so the sentence start is read from the text itself
        val before = c.getTextBeforeCursor(8, 0)?.toString().orEmpty()
        // a selection (Ctrl+A, select all) is typed over: the text before it decides alone, and an empty start is not a reason for a capital
        if (selStart != selEnd && before.isEmpty()) { if (autoShift && st.shift == 1) st.shift = 0; autoShift = false; return }
        val own = before.trimEnd(' ').let { t -> before.isEmpty() || before.endsWith("\n") || (before.endsWith(" ") && (t.endsWith(".") || t.endsWith("!") || t.endsWith("?") || t.endsWith("…"))) }
        // a field with nothing in it always starts with a capital (search boxes and address bars that ask for no autocorrect included), except passwords, e-mail and web addresses
        val untouched = before.isEmpty() && c.getTextAfterCursor(1, 0).isNullOrEmpty() && !emailField && !urlNow() &&
            info.inputType and InputType.TYPE_MASK_VARIATION !in listOf(InputType.TYPE_TEXT_VARIATION_URI, InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS, InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        st.shift = if (c.getCursorCapsMode(info.inputType) != 0 || (own && info.inputType and InputType.TYPE_TEXT_VARIATION_PASSWORD == 0 && info.inputType and InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD == 0 && (!noAuto || untouched))) 1 else 0
        autoShift = st.shift == 1
        // a name goes on in capitals: after "Umut Kıvanç" the next word (şahin) starts with a capital, as the saved full names and the names of the list say
        if (st.shift == 0 && (lang.code == "tr" || lang.code == "en")) {
            val b2 = c.getTextBeforeCursor(60, 0)?.toString().orEmpty()
            val toks = if (b2.endsWith(" ")) b2.split(' ').filter { t -> t.isNotBlank() } else emptyList()
            if (toks.size >= 2) {
                val a = toks[toks.size - 2]; val b = toks[toks.size - 1]
                fun cap(t: String) = t.length >= 2 && t[0].isUpperCase() && t.drop(1).all { it.isLowerCase() || it == '\'' }
                if (cap(a) && cap(b)) {
                    val lc = lang.locale
                    val named = a.lowercase(lc) in KeyboardDictionary.properNouns || b.lowercase(lc) in KeyboardDictionary.properNouns ||
                        getSharedPreferences("pulse_kb_fullnames", MODE_PRIVATE).getString("list", "").orEmpty().split('\n').any { it.startsWith("$a $b", true) } ||
                        getSharedPreferences("pulse_kb_names", MODE_PRIVATE).getString("list", "").orEmpty().split('\n').any { it.equals(a, true) }
                    if (named) { st.shift = 1; autoShift = true }
                }
            }
        }
    }

    private val EN_GRAMMAR: Map<String, String> = mapOf(
        "i" to "I", "im" to "I'm", "ive" to "I've", "ill" to "I'll", "id" to "I'd",
        "dont" to "don't", "doesnt" to "doesn't", "didnt" to "didn't", "cant" to "can't", "wont" to "won't",
        "wouldnt" to "wouldn't", "couldnt" to "couldn't", "shouldnt" to "shouldn't", "isnt" to "isn't", "arent" to "aren't",
        "wasnt" to "wasn't", "werent" to "weren't", "hasnt" to "hasn't", "havent" to "haven't", "hadnt" to "hadn't",
        "thats" to "that's", "whats" to "what's", "theres" to "there's", "heres" to "here's", "youre" to "you're",
        "theyre" to "they're", "weve" to "we've", "youve" to "you've", "lets" to "let's", "hes" to "he's", "shes" to "she's",
    )

    private fun cased(w: String, typed: String): String {
        // a word that is English and not Turkish is capitalised the English way (if -> If, not İf)
        val loc = if (lang.locale.language == "tr" && w.none { it in "çğıöşü" } && KeyboardDictionary.isWord("en", w) && !KeyboardDictionary.isWord("tr", w)) Locale.ENGLISH else lang.locale
        return when {
            typed.length > 1 && typed.all { !it.isLetter() || it.isUpperCase() } -> w.uppercase(loc)
            typed.isNotEmpty() && typed[0].isUpperCase() -> w.replaceFirstChar { it.titlecase(loc) }
            else -> KeyboardDictionary.form(w)
        }
    }

    private val domains = listOf("@gmail.com", "@outlook.com", "@hotmail.com", "@yahoo.com", "@icloud.com", "@yandex.com", "@live.com", "@proton.me", "@msn.com", "@me.com")
    /** The domains of the addresses typed before, the most used first, then the usual ones: a short list that reads on the bar. */
    private fun rankedDomains(): List<String> {
        val counts = getSharedPreferences("pulse_kb_domains", MODE_PRIVATE).all.mapNotNull { (k, v) -> (v as? Int)?.let { k to it } }
        val mine = counts.sortedByDescending { it.second }.map { "@" + it.first }
        return (mine + domains).distinct().take(8)
    }
    private val emailRe = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")

    /** An e-mail field: the addresses typed here before when it is empty, the usual domains once there is a name or an "@". */
    private fun emailsSaved(): List<String> = getSharedPreferences("pulse_kb_emails", MODE_PRIVATE).getString("list", "").orEmpty().split('\n').filter { it.isNotBlank() }

    /** An e-mail address typed before the cursor is remembered, so its first letters offer it later in any field. */
    private fun captureEmail(c: android.view.inputmethod.InputConnection) {
        if (st.incognito || st.plain) return
        val tok = c.getTextBeforeCursor(80, 0)?.toString().orEmpty().trimEnd().takeLastWhile { !it.isWhitespace() }
        if (emailRe.matches(tok)) {
            val low = tok.lowercase()
            getSharedPreferences("pulse_kb_emails", MODE_PRIVATE).let { sp -> sp.edit().putString("list", (listOf(low) + emailsSaved().filter { it != low }).take(8).joinToString("\n")).apply() }
            getSharedPreferences("pulse_kb_email_uses", MODE_PRIVATE).let { sp -> sp.edit().putInt(low, sp.getInt(low, 0) + 1).apply() }
            // the domains typed most come first on the bar (counted here)
            val dom = low.substringAfter('@')
            getSharedPreferences("pulse_kb_domains", MODE_PRIVATE).let { sp -> sp.edit().putInt(dom, sp.getInt(dom, 0) + 1).apply() }
        }
    }

    /** The word right before the cursor (no spaces) holds an "@": the e-mail suggestions apply here, in any field. */
    private fun atTokenNow(): Boolean {
        val tok = currentInputConnection?.getTextBeforeCursor(64, 0)?.toString().orEmpty().takeLastWhile { !it.isWhitespace() }
        return '@' in tok
    }

    /** Addresses from the contacts that begin with what is typed ("dep" -> depo@..., deprem@...), when the contacts permission is there. */
    private fun contactEmails(prefix: String): List<String> {
        if (prefix.length < 2 || checkSelfPermission(android.Manifest.permission.READ_CONTACTS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return emptyList()
        return runCatching {
            val out = ArrayList<String>()
            contentResolver.query(android.provider.ContactsContract.CommonDataKinds.Email.CONTENT_URI, arrayOf(android.provider.ContactsContract.CommonDataKinds.Email.ADDRESS),
                android.provider.ContactsContract.CommonDataKinds.Email.ADDRESS + " LIKE ?", arrayOf(prefix.replace("%", "").replace("_", "") + "%"), null)?.use { c ->
                while (c.moveToNext() && out.size < 10) c.getString(0)?.trim()?.takeIf { it.isNotEmpty() }?.let { out += it }
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun emailSuggestions() {
        val before = currentInputConnection?.getTextBeforeCursor(100, 0)?.toString().orEmpty()
        if (emailRe.matches(before)) lastEmail = before
        // the text being typed: the last word without spaces, so "@" in an earlier word does not count
        val tok = before.takeLastWhile { !it.isWhitespace() }
        val saved = getSharedPreferences("pulse_kb_emails", MODE_PRIVATE).getString("list", "").orEmpty().split('\n').filter { it.isNotBlank() && !KeyboardDictionary.isBanned(it) }
        val list0 = when {
            // the addresses used most come first (the list is kept most recent first); all of them scroll on the bar
            // the one used most stays first (at the left, pinned), the rest follow by use and scroll on the bar
            tok.isEmpty() -> getSharedPreferences("pulse_kb_email_uses", MODE_PRIVATE).let { u -> saved.sortedByDescending { u.getInt(it, 0) } }
            // the continuation of an address: saved addresses first, then the domains after the "@"
            '@' in tok -> {
                val local = tok.substringBefore('@')
                val domainPart = tok.substringAfterLast('@')
                // (no whole saved address once an "@" is typed: only the domains, short, so more of them fit on the bar)
                val mine = emptyList<String>()
                // the domains are offered as "@gmail.com" alone: that is what is missing, it is short enough to read on the bar, and a tap puts only it after the typed name
                val dom = rankedDomains().filter { it.startsWith("@" + domainPart, true) && it.length > domainPart.length + 1 }
                // an address you saved that fits what is typed comes first (a tap writes it whole), then the domains, the ones used most first: four show, four more are a swipe away
                (mine.take(2) + dom.take(8)).distinct()
            }
            // the first letters of an address typed before ("umut"): in an e-mail field its saved addresses that begin so are offered whole, a tap writes one
            emailField -> (saved.filter { it.startsWith(tok, true) && !it.equals(tok, true) } + contactEmails(tok)).distinct().filter { !it.equals(tok, true) }.take(10)
            // the domains (@gmail.com ...) only after an "@" is typed; otherwise they would replace words that have nothing to do with e-mail
            else -> emptyList()
        }
        val list = list0.filter { !KeyboardDictionary.isBanned(it) }
        // the system's autofill chips do not follow what is typed (they kept showing other addresses after "umut"): once there is text, only the bar's own suggestions stay
        inlineByText()
        // at least three slots, so the code that reads the first three never meets a short list
        slotWords = (list + listOf("", "", "")).take(maxOf(3, list.size)).toTypedArray()
        st.slots = slotWords.toList()
        // the chips of the e-mail bar read in full (no cut-off words) and scroll, in an e-mail field and anywhere an address is typed
        st.emailBar = list.isNotEmpty()
    }

    /** With nothing being typed, the right slot of the bar holds the text copied last (two taps paste it, then it goes). */
    /** The copied text / screenshot slot is off in password boxes and the like; a number box (a code, an amount) that is no password gets it too. */
    private fun clipBlocked(): Boolean = if (st.numpad) passwordField else st.plain

    private fun showClipSlot() {
        // a screenshot that was just taken takes the right slot for two minutes
        if ((shotItem != null || shotVideo != null) && !shotPinned && shotLeftMs() <= 0L) { shotItem = null; shotVideo = null; st.shotVideo = false; st.shotFile = ""; st.shotExts = emptyList(); st.shotThumb = null }
        // it stays at the right while a word is typed too (no space needed): until it is pasted once or its time runs out
        // (not in a number box: a code, a phone number or an amount takes no picture)
        if (!st.numpad && (shotItem != null || shotVideo != null) && !emailField && !clipBlocked()) {
            slotWords = arrayOf(slotWords[0], slotWords[1], "")
            st.slots = listOf(st.slots.getOrElse(0) { "" }, st.slots.getOrElse(1) { "" }, "\u0002")
            return
        }
        // a one-time code that just came: it stands in the middle as a word, a tap types it
        if (showOtp()) return
        val q = quickClip ?: return
        // the copied text stays in the bar for two minutes; after that it is only in the clipboard (a newer copy replaces it)
        if (!quickPinned && quickDeadline > 0L && SystemClock.uptimeMillis() >= quickDeadline) { quickClip = null; quickDeadline = 0L; return }
        // it stays at the right while a word is being typed too (until it is pasted twice, a newer copy comes, or the two minutes pass)
        if (emailField || clipBlocked()) return
        val label = "\u0001" + q.replace('\n', ' ').take(14) + if (q.length > 14) "…" else ""
        slotWords = arrayOf(slotWords[0], slotWords[1], q)
        st.slots = listOf(st.slots.getOrElse(0) { "" }, st.slots.getOrElse(1) { "" }, label)
    }

    // a run that is still working is not cancelled by each new letter: typing faster than it finishes would then never get an answer at all.
    // It finishes (its result is dropped when the word has moved on) and one more run for the newest text follows at once.
    private var rerunNeeded = false

    /** The texts the vault chips in the bar write, in the order of the chips (empty when the bar shows words). */
    private var vaultTexts: List<String> = emptyList()

    /**
     * The logins of the Pulse password vault in the bar of a user-name or password box, read inside the app (no system autofill service). One chip for each
     * different login: the same user name with the same password shows once. Only for the app the login belongs to; not offered while the vault is behind the screen lock.
     */
    /**
     * The logins the bar may offer: those of the app, and in a browser those of the page in front (Pulse's autofill tells the keyboard the site). On a page that
     * is not known nothing is offered by itself: the vault's own list is one tap away.
     */
    private fun loginPool(pkg: String?): List<com.umutk.pulse.features.VItem> {
        val own = com.umutk.pulse.features.VaultStore.matches(this, pkg, null)
        return (KbVault.pageItems(pkg) + own).distinctBy { it.id }
    }

    /**
     * A login chip was tapped: the box gets exactly that text. What was typed in the box before (the first letters of the user name, a half-written password) is taken
     * out first, so the chip no longer lands behind it ("na" + "nam..."), and the state of the word and of the last correction is cleared so the delete key does not bring an old word back.
     */
    private fun fillField(text: String) {
        val c = currentInputConnection ?: return
        runCatching {
            finishWord("", false); lastGlide = null; lastCorrection = null
            val before = c.getTextBeforeCursor(500, 0)?.length ?: 0
            val after = c.getTextAfterCursor(500, 0)?.length ?: 0
            c.beginBatchEdit()
            if (before > 0 || after > 0) c.deleteSurroundingText(before, after)
            c.commitText(text, 1)
            c.endBatchEdit()
            selStart = text.length; selEnd = text.length
        }
        vaultTexts = emptyList()
        afterText()
    }

    private fun loginSuggestions(): Boolean {
        vaultTexts = emptyList()
        val info = currentInputEditorInfo ?: return false
        val cls = info.inputType and InputType.TYPE_MASK_CLASS
        val v = info.inputType and InputType.TYPE_MASK_VARIATION
        val pass = (cls == InputType.TYPE_CLASS_TEXT && v in setOf(InputType.TYPE_TEXT_VARIATION_PASSWORD, InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD, InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)) ||
            (cls == InputType.TYPE_CLASS_NUMBER && v == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
        // what the app says about the box: its hint, its label, its private options (a web page's field often says its name there)
        val label = (info.hintText?.toString().orEmpty() + " " + info.label?.toString().orEmpty() + " " + info.privateImeOptions.orEmpty()).lowercase()
        val numeric = cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE
        // a box that says it is something else (a school, a department, a name, an amount) is no login box, whatever else it looks like
        val notLogin = listOf("okul", "school", "bölüm", "bolum", "department", "faculty", "fakülte", "fakulte", "sınıf", "sinif", "class", "ad soyad", "full name", "first name", "last name", "soyad", "adres", "address", "city", "şehir", "sehir", "amount", "tutar", "adet", "quantity", "miktar", "yaş", "age", "search", "ara", "note", "not ")
            .any { label.contains(it) } && listOf("user", "kullanıcı", "kullanici", "login", "mail", "şifre", "sifre", "pass").none { label.contains(it) }
        if (notLogin) return false
        val passLabel = listOf("password", "passwd", "şifre", "sifre", "parola", "pass word", "pin kodu").any { label.contains(it) }
        val userLabel = listOf("user", "kullanıcı", "kullanici", "login", "e-posta", "eposta", "email", "e-mail", "mail", "hesap", "account", "tc kimlik", "kimlik no", "öğrenci", "ogrenci", "student").any { label.contains(it) }
        val passBox = pass || (cls == InputType.TYPE_CLASS_TEXT && passLabel)
        val user = !passBox && ((cls == InputType.TYPE_CLASS_TEXT && (v == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS || v == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS || userLabel)) ||
            // a number box is a login box only when it says so (a student or ID number, a phone), or says nothing
            (numeric && (userLabel || label.isBlank())))
        if (!passBox && !user) return false
        // the vault's chips come only in number boxes (a student or ID number, a phone, a PIN)
        if (!numeric) return false
        // a verification code box (SMS, e-mail, authenticator) is no login: nothing from the vault is offered there
        if (listOf("otp", "one-time", "verification", "doğrulama", "dogrulama", "sms", "tek kullanımlık", "tek kullanimlik", "kod", "code").any { label.contains(it) }) return false
        if (com.umutk.pulse.features.AuthPrefs.biometric(this)) return false
        val typed = if (user) currentInputConnection?.getTextBeforeCursor(60, 0)?.toString().orEmpty() else ""
        // a password box that already has text is being typed in: the vault does not step in
        if (passBox && currentInputConnection?.getTextBeforeCursor(1, 0)?.isNotEmpty() == true) return false
        val seen = HashSet<String>()
        val list = loginPool(info.packageName)
            // a number box offers only the logins whose user name is a number (a student or ID number, a phone number)
            .filter { !numeric || passBox || it.user.isNotEmpty() && it.user.all { c -> c.isDigit() || c in "+ -()" } }
            .filter { typed.isEmpty() || it.user.startsWith(typed, true) && !it.user.equals(typed, true) }
            .filter { seen.add(it.user + "\u0000" + it.pass) }.take(12)
        if (list.isEmpty()) return false
        vaultTexts = list.map { if (passBox) it.pass else it.user }
        val shown = list.map { if (passBox) "•••••• " + it.name.ifBlank { it.user } else it.user }
        val n = maxOf(3, shown.size)
        slotWords = Array(n) { "" }
        st.slots = (shown + listOf("", "", "")).take(n)
        st.emailBar = true
        return true
    }

    /** The one-time code the bar shows now (null: none), in place [OTP_SLOT]. */
    private var otpShown: String? = null
    private val OTP_SLOT = 1

    /** The digits typed at the end of the text before the cursor (the start of a code typed by hand). */
    private fun typedDigits(): String = currentInputConnection?.getTextBeforeCursor(12, 0)?.toString().orEmpty().takeLastWhile(Char::isDigit)

    /**
     * A fresh one-time code (an SMS, a notification or a copy, read in the background) stands in the middle of the bar as a suggestion:
     * in every field (a number or password box too), whether a word is being typed or not; not once it is written in full.
     */
    private fun showOtp(): Boolean {
        if (currentInputConnection == null || !KeyboardPrefs.otpOn || st.incognito) return false
        val otp = KbOtp.fresh() ?: return false
        val typed = typedDigits()
        if (typed == otp || emailField && KbVault.box(currentInputEditorInfo) != KbVault.CODE || (typed.isNotEmpty() && word.isEmpty() && !otp.startsWith(typed))) return false
        val n = maxOf(3, slotWords.size)
        val w = Array(n) { slotWords.getOrElse(it) { "" } }
        val sl = MutableList(n) { st.slots.getOrElse(it) { "" } }
        // the word in the middle moves to the side that is free; the code takes its place, and a copy of the same code goes
        val same = sl[2].startsWith("\u0001") && quickClip?.filter(Char::isDigit) == otp; if (same) { w[2] = ""; sl[2] = "" }
        if (sl[1].isNotBlank() && !sl[1].startsWith("\u0005")) { if (sl[0].isBlank()) { w[0] = w[1]; sl[0] = sl[1] } else if (sl[2].isBlank()) { w[2] = w[1]; sl[2] = sl[1] } }
        w[OTP_SLOT] = otp; sl[OTP_SLOT] = "\u0005$otp"
        slotWords = w; st.slots = sl
        otpShown = otp
        return true
    }

    private val smsDeclared by lazy { runCatching { packageManager.getPackageInfo(packageName, android.content.pm.PackageManager.GET_PERMISSIONS).requestedPermissions?.contains(android.Manifest.permission.READ_SMS) }.getOrNull() == true }
    private fun maySms() = checkSelfPermission(android.Manifest.permission.READ_SMS) == android.content.pm.PackageManager.PERMISSION_GRANTED
    /** A box for a code while Pulse may not read SMS (Android hides codes in notifications from other apps): a chip that asks for it, until it was turned away twice. */
    private fun showCodeAsk(): Boolean {
        if (!KeyboardPrefs.otpOn || st.incognito || !smsDeclared || maySms()) return false
        if (getSharedPreferences("pulse_kb_shots", MODE_PRIVATE).getInt("smsAsked", 0) >= 2 || typedDigits().isNotEmpty()) return false
        val info = currentInputEditorInfo ?: return false
        // (many sites ask for the code in an ordinary text box that says what it is for)
        if (!st.numpad && KbVault.box(info) != KbVault.CODE) return false
        val label = (info.hintText?.toString().orEmpty() + " " + info.label?.toString().orEmpty() + " " + info.privateImeOptions.orEmpty() + " " + currentInputConnection?.getTextBeforeCursor(4, 0)?.toString().orEmpty()).lowercase()
        val bare = label.isBlank() && info.inputType and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_NUMBER
        if (!bare && KbVault.box(info) != KbVault.CODE && listOf("code", "kod", "otp", "sms", "verif", "doğrulama", "dogrulama", "onay", "one-time", "g-").none { it in label }) return false
        val n = maxOf(3, slotWords.size); slotWords = Array(n) { if (it == OTP_SLOT) "" else slotWords.getOrElse(it) { "" } }; st.slots = List(n) { if (it == OTP_SLOT) "\u0005" else st.slots.getOrElse(it) { "" } }
        return true
    }
    private fun askSms() {
        getSharedPreferences("pulse_kb_shots", MODE_PRIVATE).let { it.edit().putInt("smsAsked", it.getInt("smsAsked", 0) + 1).apply() }
        scope.launch {
            withContext(Dispatchers.IO) { runCatching { if (com.umutk.pulse.Shell.root == true) for (p in listOf("READ_SMS", "RECEIVE_SMS")) com.umutk.pulse.Shell.runRoot("pm grant $packageName android.permission.$p") } }
            if (maySms()) { KbOtp.watchInbox(this@PulseKeyboardService, true); withContext(Dispatchers.IO) { KbOtp.fromInbox(applicationContext) }; updateSuggestions() }
            else runCatching { startActivity(android.content.Intent(this@PulseKeyboardService, MicAskActivity::class.java).putExtra("sms", true).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    /** The phone's own autofill chips ("Passwords", an address): kept for the box they came for, and shown only while nothing is typed in it. */
    private var inlineAll: List<android.view.View> = emptyList()
    private fun inlineByText() { if (inlineAll.isEmpty() && st.inline.isEmpty()) return; val c = currentInputConnection; val bare = c != null && c.getTextBeforeCursor(1, 0).isNullOrEmpty() && c.getTextAfterCursor(1, 0).isNullOrEmpty(); st.inline = if (bare) inlineAll else emptyList() }
    /** The vault's logins came through Android's autofill too: they stand in the bar once. */
    private fun oneOfEach() { if (st.inline.isNotEmpty() && st.vaultChips.isNotEmpty() && KbVault.pageItems(currentInputEditorInfo?.packageName).isNotEmpty()) st.vaultChips = st.vaultChips.filter { it.icon == "timer" } }

    private fun updateSuggestions() {

        KbPerf.time(this, "bar") { updateSuggestions0() }

        // a one-time code that just came (SMS, a notification or a copy) is first in line, in the number pad too: it stands in the middle like a word, a tap types it
        otpShown = null
        st.vaultChips = if (currentInputConnection == null || st.incognito || !KeyboardPrefs.inlineAutofill || vaultTexts.isNotEmpty()) emptyList() else runCatching {
            KbVault.chips(this, currentInputEditorInfo, currentInputConnection?.getTextBeforeCursor(60, 0)?.toString().orEmpty(), KbVault.pageItems(currentInputEditorInfo?.packageName))
        }.getOrDefault(emptyList())
        inlineByText()
        oneOfEach()
        if (KbVault.openList && currentInputConnection != null && !st.incognito) { KbVault.openList = false; if (SystemClock.elapsedRealtime() < KbVault.openUntil && KbVault.box(currentInputEditorInfo).let { it == KbVault.USER || it == KbVault.PASS }) kbRoot?.post { showVault() } }
        if (showOtp() || showCodeAsk()) return

        // the copied text (quick paste) waits at the right in the middle of a text too: whatever filled the bar, an empty right slot takes it

        // what is left in the slot from before (a picture that is gone, a text copied earlier) makes room for what waits now
        val held = st.slots.getOrNull(2).orEmpty()
        if (slotWords.size == 3 && st.slots.size == 3 && (held.startsWith("\u0002") && shotItem == null && shotVideo == null || held.startsWith("\u0001") && held.drop(1).take(14) != quickClip?.replace('\n', ' ')?.take(14))) {
            slotWords = arrayOf(slotWords[0], slotWords[1], ""); st.slots = listOf(st.slots[0], st.slots[1], "")
        }
        // the right end belongs to the quick paste while it waits: an emoji or a word that took it moves to the left end instead
        if (currentInputConnection != null && quickClip != null && !st.emailBar && !emailField && !st.plain && (quickPinned || quickDeadline <= 0L || SystemClock.uptimeMillis() < quickDeadline) && slotWords.size == 3 && st.slots.size == 3 && st.slots[2].isNotBlank() && !st.slots[2].startsWith("\u0001")) {
            slotWords = arrayOf(slotWords[2], slotWords[1], "")
            st.slots = listOf(st.slots[2], st.slots[1], "")
        }
        if (currentInputConnection != null && slotWords.size >= 3 && st.slots.size >= 3 && st.slots[2].isBlank()) showClipSlot()

    }


    private fun updateSuggestions0() {
        st.more = emptyList()
        st.suggestionQuery = word.toString().ifEmpty { prevWord.orEmpty() }
        // no text field to write in (a game, a screen with no field): the bar has nothing to suggest, and nothing looks like typing
        if (currentInputConnection == null || (currentInputEditorInfo?.inputType == 0 && !st.terminal)) { st.suggestionQuery = ""; st.slots = listOf("", "", ""); slotWords = arrayOf("", "", ""); target = null; return }
        refreshClipboardIfChanged()
        if (st.trans) scheduleTrans()
        // a terminal (Termux): no word is open and nothing is mended, but the bar offers the commands and the words typed there before
        if (st.terminal && termApp && st.plain && KeyboardPrefs.suggestions) { termSuggestions(); return }
        if (runCatching { loginSuggestions() }.getOrDefault(false)) return
        if (emailField || atTokenNow()) { emailSuggestions(); return }
        // a name field: the names typed in such fields before
        if (nameField && !st.incognito) {
            val saved = getSharedPreferences("pulse_kb_names", MODE_PRIVATE).getString("list", "").orEmpty().split('\n').filter { it.isNotBlank() }
            val hit = if (word.isEmpty()) saved.take(3) else saved.filter { it.startsWith(word.toString(), true) && !it.equals(word.toString(), true) }.take(3)
            if (hit.isNotEmpty()) {
                slotWords = arrayOf(hit.getOrElse(0) { "" }, hit.getOrElse(1) { "" }, hit.getOrElse(2) { "" }); st.slots = slotWords.toList(); return
            }
        }
        // numbers typed before: from the first two digits the bar offers them whole (a tap writes the rest); works in number fields too
        noteNumber()
        numOffered = numberOffers()
        if (numOffered.isNotEmpty()) {
            slotWords = (numOffered + listOf("", "", "")).take(maxOf(3, numOffered.size)).toTypedArray(); st.slots = slotWords.toList(); st.emailBar = true; return
        } else if (st.emailBar && !emailField && !atTokenNow()) st.emailBar = false
        // a number box: no words there, only a code, a login or the numbers typed before
        if (numberKeys()) {
            job?.cancel()
            st.slots = listOf("", "", ""); slotWords = arrayOf("", "", ""); target = null; return
        }
        if (!KeyboardPrefs.suggestions || (st.plain && !st.terminal) || urlNow()) { st.slots = listOf("", "", ""); slotWords = arrayOf("", "", ""); target = null; return }
        // a sum before the cursor ("12*5", "2⁶+1"): its answer is offered in the middle of the bar at once, no "=" needed; a tap writes it the way the sum is written
        calcText = null
        fxSides = arrayOf(null, null, null)
        if (!st.plain) runCatching {
            val bt = currentInputConnection?.getTextBeforeCursor(60, 0)?.toString().orEmpty()
            val fx = if (KbCalc.answerFor(bt) == null) currencyAnswers(bt) else null
            if (fx != null) {
                // an amount of money: the main conversion in the middle, the other currencies at the left and the right, so no side is empty
                val l0 = fx.getOrNull(1); val r0 = fx.getOrNull(2)
                fxSides = arrayOf(l0, fx[0], r0)
                val side = commonNext(st.lang, st.shift > 0)
                slotWords = arrayOf(if (l0 == null) side.getOrElse(0) { "" } else "", "", if (r0 == null) side.getOrElse(1) { "" } else "")
                st.slots = listOf(l0?.trim() ?: slotWords[0], fx[0].trim(), r0?.trim() ?: slotWords[2]); target = null; return
            }
            val ans = KbCalc.answerFor(bt)
            if (ans != null) {
                // the answer takes the middle; the left and the right keep the usual words (the recent ones, then the common ones), so the bar is never half empty
                calcText = ans
                val side = commonNext(st.lang, st.shift > 0)
                val l0 = side.getOrElse(0) { "" }; val r0 = side.getOrElse(1) { "" }
                slotWords = arrayOf(l0, "", r0); st.slots = listOf(l0, ans.trim(), r0); target = null; return
            }
        }
        detectLang()
        val typed = word.toString(); val code = st.lang; val l = lang; val prev = prevWord; val prev2 = prevWord2; val up = st.shift > 0
        // Shift tapped on this open word: the bar holds its other cases (the level says which comes first)
        val cycle = if (typed.isNotEmpty() && caseCycleFor == typed && st.shift > 0) st.shift else 0
        if (cycle == 0) caseCycleFor = null
        // the text before the word, for the neural model (the word itself is the open one at the end)
        lmCtx = runCatching { currentInputConnection?.getTextBeforeCursor(160, 0)?.toString().orEmpty().let { b -> if (typed.isNotEmpty() && b.endsWith(typed)) b.dropLast(typed.length) else b } }.getOrDefault("")
        // the touch model needs the touch of every letter and the key positions; a word that was not touched letter by letter is judged without it
        val tc: KeyboardDictionary.TouchCtx? = if (typed.isNotEmpty() && touchPts.size >= typed.length && st.letterRects.isNotEmpty()) {
            val centers = HashMap<Char, androidx.compose.ui.geometry.Offset>()
            var w = 0f
            st.letterRects.entries.toList().forEach { (k, r) -> if (k.length == 1) { centers[k[0]] = r.center; w = r.width } }
            if (w > 0f) KeyboardDictionary.TouchCtx(touchPts.takeLast(typed.length), centers, w) else null
        } else null
        lastTc = typed to tc
        // right after an automatic correction the bar shows what was typed, quoted at the left, so it can be put back with a tap or kept with a long press
        val shown = lastCorrection
        if (typed.isEmpty() && shown != null) {
            // the emoji of the word that was just written stays on offer at the right: a tap writes it after the word, which stays
            val em = if (KeyboardPrefs.emojiPredictions && shown.corrected.length >= 3) EmojiData.suggestionForWord(shown.corrected).orEmpty() else ""
            slotWords = arrayOf("", "", em); target = null
            st.slots = listOf("\"${shown.original}\"", shown.corrected, em)
            return
        }
        // the start of the field or of a sentence: the words a sentence begins with, before anything has been typed
        if (typed.isEmpty()) {
            val tb = currentInputConnection?.getTextBeforeCursor(3, 0)?.toString().orEmpty()
            if (tb.isEmpty() || tb.trimEnd(' ').let { it.isEmpty() || it.last() in ".!?\n" }) {
                val starts = (if (KeyboardLayouts.dict(code) == "tr") listOf("Merhaba", "Ben", "Evet", "Bir", "Ve") else listOf("I", "The", "Hello", "A", "And"))
                    .filter { !KeyboardDictionary.isBanned(it) }.take(3).let { it + List(3 - it.size) { "" } }
                // an empty box of any kind: the left slot holds the address used most (a tap writes it, a long press shows the others), the middle and right the sentence words
                val mail = if (tb.isEmpty() && !st.plain) getSharedPreferences("pulse_kb_emails", MODE_PRIVATE).getString("list", "").orEmpty().split('\n').firstOrNull { it.isNotBlank() && '@' in it && !KeyboardDictionary.isBanned(it) } else null
                if (mail != null) { slotWords = arrayOf(mail, starts[0], starts[1]); st.slots = listOf(mail, starts[0], starts[1]); target = null; showClipSlot(); return }
                slotWords = starts.toTypedArray(); st.slots = starts; target = null; showClipSlot(); return
            }
        }
        // every keystroke: the older correction work stops, and the new word is looked at at once (the completions); the corrections follow only when typing pauses
        KeyboardDictionary.touch()
        job?.cancel()
        // whether a space would mend the word here at all (read now, on the main thread): the bar's middle is then made to agree with what the space key will do
        val autoNow = KeyboardPrefs.autocorrect && !KeyboardPrefs.practicing && !st.plain && !urlNow() && (!noAuto || uriField) && typed.length >= 2 && '\'' !in typed &&
            !(lmCtx + typed).takeLastWhile { !it.isWhitespace() }.contains('@')
        val hybridNow = autoNow && KeyboardPrefs.hybridFix
        job = scope.launch {
            // first the completions alone (a prefix look-up, no waiting), then the same with the corrections (from the first letter on: the bar is never behind the typing)
            if (typed.isNotEmpty()) {
                val q = withContext(Dispatchers.Default) { compute(code, l.locale, typed, prev, up, prev2, tc, fast = true, cycle = cycle) }
                if (word.toString() == typed) { target = q.third; targetFor = typed; val slots = EmojiData.fixedSuggestionSlots(q.second, q.first, KeyboardPrefs.emojiPredictions); slotWords = slots.second; st.slots = slots.first; withPersonal(typed); withFiles(typed); showClipSlot() }
            }
            // the full pass (the corrections) waits for a short pause in the typing: while the letters come fast nothing heavy runs behind them
            kotlinx.coroutines.delay(30)
            if (word.toString() != typed) return@launch
            val res0 = withContext(Dispatchers.Default) { compute(code, l.locale, typed, prev, up, prev2, tc, cycle = cycle) }
            if (word.toString() != typed) return@launch
            // the middle of the bar is the word the space key will write: a fix the space would not make (not sure enough, typed slowly, undone before) moves to the left,
            // and a fix only the space's own rules find (WM's one-letter fix, several slips) takes the middle
            val res = if (!autoNow || typed.isEmpty() || cycle > 0) res0 else {
                val dec = withContext(Dispatchers.Default) { runCatching { barDecide(typed, res0.third, res0.second, hybridNow) }.getOrDefault(res0.third) }
                if (word.toString() != typed) return@launch
                val recent = dec != null && means(typed.lowercase(l.locale))
                realign(typed, res0, if (recent) null else dec)
            }
            // nothing to suggest (an unknown word before, no completion): the bar is never left empty, it offers the words that most often come next
            if (word.toString() == typed && typed.isEmpty() && res.first.all { it.isBlank() }) {
                val fb = commonNext(code, up)
                slotWords = fb.toTypedArray(); st.slots = fb; target = null
                showClipSlot()
                return@launch
            }
            if (word.toString() == typed) {
                // a shortcut of the clipboard: the name typed offers the whole text in the middle
                // saved e-mail addresses are offered only in e-mail fields (above) or after an "@", never while ordinary words are typed
                val sc = if (typed.length >= 2) KeyShortcuts.find(this@PulseKeyboardService, typed.lowercase(l.locale)) else null
                if (sc == null) schedulePauseFix(typed, res.third, code, l.locale)
                if (sc != null) { target = null; slotWords = arrayOf(typed, sc, res.second[2]); st.slots = listOf("\"$typed\"", sc, res.first[2]) }
                else { target = res.third; targetFor = typed; val slots = EmojiData.fixedSuggestionSlots(res.second, res.first, KeyboardPrefs.emojiPredictions); slotWords = slots.second; st.slots = slots.first; withPersonal(typed); withFiles(typed) }
                // nothing found for what is being typed (a first word, a name, a word no list knows): the bar is not left empty, it shows the word as typed (a tap keeps it)
                // and the same word with a capital (a name), so something is always there to tap
                if (typed.isNotEmpty() && st.slots.all { it.isBlank() }) {
                    val cap = typed.replaceFirstChar { it.titlecase(l.locale) }.takeIf { it != typed }.orEmpty()
                    slotWords = arrayOf(typed, cap, "")
                    st.slots = listOf("\"$typed\"", cap, "")
                    target = null
                }
                showClipSlot()
                st.more = if (moreFor == typed && !st.emailBar) moreOut else emptyList()
            }
        }
    }

    /**
     * What is yours, offered in any field while the first letters are typed: your full name and your e-mail addresses (learned from what you typed, and from the vault's identity).
     * "umut" can be "Umut Kıvanç Şahin" or "umutsahin1950@gmail.com": both are put on the bar, the name first, beside the usual word.
     */
    private fun personalItems(typed: String): List<String> {
        if (st.incognito || typed.length < 2 || typed.any { it.isDigit() }) return emptyList()
        val key = com.umutk.pulse.OfFind.fold(typed, false)
        val names = LinkedHashSet<String>()
        names.addAll(getSharedPreferences("pulse_kb_fullnames", MODE_PRIVATE).getString("list", "").orEmpty().split('\n').filter { it.isNotBlank() })
        val mails = LinkedHashSet<String>()
        mails.addAll(emailsSaved())
        if (!com.umutk.pulse.features.AuthPrefs.biometric(this)) runCatching {
            com.umutk.pulse.features.VaultStore.all(this).filter { it.type == 4 }.forEach { v ->
                val n = listOf("firstName", "middleName", "lastName").mapNotNull { v.fields[it]?.takeIf { s -> s.isNotBlank() } }.joinToString(" ")
                if (n.contains(' ')) names.add(n)
                v.fields["email"]?.takeIf { it.contains('@') }?.let { mails.add(it.lowercase()) }
            }
        }
        fun hit(s: String) = !s.equals(typed, true) && (com.umutk.pulse.OfFind.fold(s, false).startsWith(key) || s.split(' ', '.', '@').any { com.umutk.pulse.OfFind.fold(it, false).startsWith(key) && key.length >= 3 })
        return (names.filter { hit(it) && !KeyboardDictionary.isBanned(it) }.take(1) + mails.filter { hit(it) && !KeyboardDictionary.isBanned(it) }.take(1)).distinct()
    }

    /** Puts [personalItems] on the bar beside the usual words: the first on the right, the second on the left (unless that place holds the word as typed). */
    // ---- a terminal (Termux and the like): commands and words typed there before, offered on the bar; kept in memory only (a terminal sees passwords and tokens typed at prompts) ----
    private val termWord = StringBuilder()
    private val termSeen = LinkedHashMap<String, Int>()
    private var termLineStart = true
    private var termFirst = ""   // the command at the start of the line being typed, so the bar can offer its flags/subcommands

    /** What a key did in a terminal: letters and path signs build the word, a space or Enter ends it, delete takes one back. */
    private fun termKey(ch: Char) {
        if (!st.terminal || !st.plain) return
        when {
            ch == '\b' -> if (termWord.isNotEmpty()) termWord.setLength(termWord.length - 1)
            ch == ' ' || ch == '\n' -> {
                val w = termWord.toString(); val had = termWord.isNotEmpty(); termNote(w)
                // the first word on the line is the command; remember it so the bar can offer its flags next
                if (ch == '\n') termFirst = "" else if (had && termLineStart && termFirst.isEmpty()) termFirst = w
                termWord.setLength(0); termLineStart = ch == '\n' || (termLineStart && !had)
            }
            ch.isLetterOrDigit() || ch in "-_./~" -> if (termWord.length < 40) termWord.append(ch)
            else -> { termNote(termWord.toString()); termWord.setLength(0) }
        }
        updateSuggestions()
    }

    /** A finished word is counted (plain words of 2 to 24 characters; long mixed strings that look like a key or a token are left out). */
    private fun termNote(w: String) {
        if (st.incognito || w.length !in 2..24 || !w.all { it.isLetterOrDigit() || it in "-_.~" }) return
        if (w.length >= 20 || (w.length >= 12 && w.any { it.isDigit() } && w.any { it.isUpperCase() } && w.any { it.isLowerCase() })) return
        termSeen.merge(w, 1, Int::plus)
        if (termSeen.size > 400) termSeen.remove(termSeen.keys.first())
    }

    /** The field is a terminal (or the code editor): the bar offers commands. */
    private var termApp = false

    private fun termSuggestions() {
        val t = termWord.toString()
        val hist = termSeen.byValueDesc().map { it.key }
        // the flags / subcommands of the command already on this line (ls -> -la, git -> status, pkg -> install …)
        val args = if (!termLineStart) (TERM_ARGS[termFirst] ?: TERM_ARGS[termFirst.substringAfterLast('/')]).orEmpty() else emptyList()
        val out = if (t.isEmpty()) (
                if (termLineStart) (hist.filter { it in TERM_CMDS } + listOf("ls", "cd", "git", "pkg")).distinct().take(3)
                else (args + hist).distinct().take(3)   // right after the command: show its common flags first
            ) else {
                val pool = (args + hist + TERM_CMDS).distinct()
                // a bare "l" after "ls " still finds "-la": flags match with or without their leading dash
                pool.filter { it != t && (it.startsWith(t) || (it.startsWith("-") && it.removePrefix("-").startsWith(t))) }.take(3)
            }
        slotWords = arrayOf(out.getOrElse(0) { "" }, out.getOrElse(1) { "" }, out.getOrElse(2) { "" })
        st.slots = slotWords.toList()
        target = null
        // a freshly copied text is offered as a paste chip on the right even in a terminal: a tap commits it as plain text
        // (Termux and the like take committed text; the quick-paste slot was otherwise hidden by the command suggestions)
        val qc = quickClip
        if (qc != null && !st.incognito && (quickPinned || quickDeadline <= 0L || SystemClock.uptimeMillis() < quickDeadline)) {
            val label = "\u0001" + qc.replace('\n', ' ').take(14) + if (qc.length > 14) "…" else ""
            slotWords = arrayOf(slotWords.getOrElse(0) { "" }, slotWords.getOrElse(1) { "" }, "")
            st.slots = listOf(st.slots.getOrElse(0) { "" }, st.slots.getOrElse(1) { "" }, label)
        }
    }

    // ---- a file named by the letters being typed (five or more): offered at the right of the bar ----
    private var fileHit: java.io.File? = null
    private var fileJob: kotlinx.coroutines.Job? = null

    private fun withFiles(typed: String, force: Boolean = false) {
        fileJob?.cancel()
        if (!force && (!KeyboardPrefs.fileSuggest || typed.length < 5)) { fileHit = null; return }
        if (typed.any { it.isWhitespace() } || st.incognito || st.plain || passwordField) { fileHit = null; return }
        fileJob = scope.launch {
            if (!force) { delay(250); if (word.toString() != typed) return@launch }
            val hit = withContext(Dispatchers.IO) {
                runCatching {
                    val root = android.os.Environment.getExternalStorageDirectory()
                    val dirs = listOf("Download", "Download/Pulse", "DCIM/Camera", "Pictures", "Pictures/Screenshots", "Documents", "Movies", "Music", "DCIM/Screenshots")
                    dirs.flatMap { d -> java.io.File(root, d).listFiles()?.toList().orEmpty() }
                        .filter { it.isFile && !it.name.startsWith(".") && !it.name.startsWith("temp_") && it.name.contains(typed, ignoreCase = true) }
                        .maxByOrNull { it.lastModified() }
                }.getOrNull()
            }
            if ((!force && word.toString() != typed) || hit == null) {
                if (hit == null) { fileHit = null; if (force) android.widget.Toast.makeText(this@PulseKeyboardService, tr("No file named \"$typed\"", "\"$typed\" adında dosya yok"), android.widget.Toast.LENGTH_SHORT).show() }
                return@launch
            }
            fileHit = hit
            st.fileThumb = null
            val s = st.slots.toMutableList(); if (s.size > 2) { s[2] = "\u0003" + hit.name; st.slots = s }
            val w = slotWords.copyOf(); if (w.size > 2) { w[2] = ""; slotWords = w }
            // its picture follows a moment later (a photo, the first page of a document, a song's cover, a frame of a video)
            val th = runCatching { fileThumbOf(hit) }.getOrNull()
            if (fileHit == hit) st.fileThumb = th
        }
    }

    /** A small picture of [f] for the bar: the photo itself, or what Files shows for it (a page, a cover, a frame). Null when there is none. */
    private suspend fun fileThumbOf(f: java.io.File): androidx.compose.ui.graphics.ImageBitmap? = withContext(Dispatchers.IO) {
        val ext = f.extension.lowercase()
        val bmp = if (ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")) {
            val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(f.path, o)
            var k = 1; while (o.outWidth / (k * 2) >= 160 && o.outHeight / (k * 2) >= 160) k *= 2
            android.graphics.BitmapFactory.decodeFile(f.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = k })
        } else if (com.umutk.pulse.features.FilePreviews.supports(ext)) com.umutk.pulse.features.FilePreviews.load(this@PulseKeyboardService, f) else null
        bmp?.let { b -> val sc = 96f / maxOf(b.width, b.height); (if (sc < 1f) android.graphics.Bitmap.createScaledBitmap(b, (b.width * sc).toInt().coerceAtLeast(1), (b.height * sc).toInt().coerceAtLeast(1), true) else b).asImageBitmap() }
    }

    private fun withPersonal(typed: String) {
        val p = personalItems(typed)
        if (p.isEmpty()) return
        val w = slotWords.copyOf(); val s = st.slots.toMutableList()
        fun put(i: Int, v: String) { if (i < w.size) w[i] = v; if (i < s.size) s[i] = v }
        put(2, p[0])
        if (p.size > 1 && !s.getOrElse(0) { "" }.startsWith("\"")) put(0, p[1])
        slotWords = w; st.slots = s
    }

    /** The words written last (newest first), for a bar that would stay empty. */
    private val recentWords = java.util.ArrayDeque<String>()

    // ---- numbers typed again and again (a phone number, an ID number): they are counted here, on the phone only, and offered from their first digits ----
    private var passwordField = false
    private var numPending: String? = null
    private var numOffered: List<String> = emptyList()

    /** A payment card number (13-19 digits that pass the Luhn check) is never kept. */
    private fun cardLike(d: String): Boolean {
        if (d.length !in 13..19) return false
        var sum = 0; var alt = false
        for (i in d.indices.reversed()) { var n = d[i] - '0'; if (alt) { n *= 2; if (n > 9) n -= 9 }; sum += n; alt = !alt }
        return sum % 10 == 0
    }
    private fun numbersKept(): Map<String, Int> = KbNumbers.all(this)

    /** The run of digits just before the cursor, when it stands alone (not part of a word or of a longer text). */
    private fun digitsBefore(c: android.view.inputmethod.InputConnection): String {
        val b = c.getTextBeforeCursor(24, 0)?.toString().orEmpty()
        val run = b.takeLastWhile { it.isDigit() }
        if (run.isEmpty()) return ""
        val prev = b.getOrNull(b.length - run.length - 1)
        return if (prev == null || !prev.isLetterOrDigit()) run else ""
    }

    /** What the digits before the cursor are worth remembering: a number of 7 to 19 digits, from a field that is not a password, not a card number. */
    private fun noteNumber() {
        if (!KeyboardPrefs.rememberNumbers || st.incognito || passwordField) { numPending = null; return }
        val d = digitsBefore(currentInputConnection ?: return)
        numPending = if (d.length in 7..19 && !cardLike(d)) d else null
    }

    /** The number typed last counts once more (when the field is left, or Enter or space follows it). */
    private fun commitNumber() {
        val n = numPending ?: return
        numPending = null
        if (!KeyboardPrefs.rememberNumbers || st.incognito || passwordField || cardLike(n) || KeyboardDictionary.isBanned(n)) return
        val all = numbersKept().toMutableMap()
        // a number is kept once it was typed three times; the shorter and the longer form of one number are not two entries: a shorter one typed after the full number counts for the full one,
        // and the full number typed after its shorter drafts takes their count over (the last, complete form is the one that stays)
        val longer = all.keys.firstOrNull { it.length > n.length && it.startsWith(n) }
        if (longer != null) all[longer] = (all[longer] ?: 0) + 1
        else {
            var count = 1
            all.keys.filter { it.length < n.length && n.startsWith(it) }.forEach { count += all.remove(it) ?: 0 }
            all[n] = (all[n] ?: 0) + count
        }
        // 20 numbers at most: the least used go
        KbNumbers.save(this, all.byValueDesc().take(20).associate { it.key to it.value })
    }

    /** The saved numbers that continue the digits typed: typed three times at least (or added by hand in the settings), the most used first. */
    private fun numberOffers(): List<String> {
        if (!KeyboardPrefs.rememberNumbers || st.incognito || passwordField || emailField) return emptyList()
        val d = digitsBefore(currentInputConnection ?: return emptyList())
        if (d.length < 3) return emptyList()
        return numbersKept().filter { it.value >= KbNumbers.KEEP_AT && it.key.startsWith(d) && it.key.length > d.length && !KeyboardDictionary.isBanned(it.key) }
            .byValueDesc().take(3).map { it.key }
    }

    /** For a bar that would stay empty: the last words you wrote (a few of them), the most common words of the language filling what is missing (capital at the start when shift is on). */
    private fun commonNext(code: String, up: Boolean): List<String> {
        val common = if (KeyboardLayouts.dict(code) == "tr") listOf("ve", "bir", "bu") else listOf("the", "to", "and")
        val w = (recentWords.toList().take(3) + common).filter { !KeyboardDictionary.isBanned(it) }.distinct().take(3)
        val loc = KeyboardLayouts.lang(code).locale
        return if (up) w.map { it.replaceFirstChar { c -> c.titlecase(loc) } } else w
    }

    /** Two words run together with a slip in one of them: one half a word of the list, the other a near word ("kşabye" -> "kısa bye"). Null when there is no such pair. */
    private fun looseSplit(code: String, lower: String): String? {
        if (!KeyboardPrefs.splitOn) return null
        // a word with endings is one word ("baksana" is not offered as "bak sana")
        if (KeyboardLayouts.dict(code) == "tr" && KeyboardDictionary.trSuffixed(lower)) return null
        var best: Pair<String, Float>? = null
        for (i in 2..lower.length - 2) {
            val a = lower.substring(0, i); val b = lower.substring(i)
            if (KeyboardDictionary.endingLike(b)) continue
            val aw = KeyboardDictionary.isWord(code, a); val bw = KeyboardDictionary.isWord(code, b)
            if (!aw && !bw) continue
            val ca = if (aw) KeyboardDictionary.Cand(a, 0f, 0f) else KeyboardDictionary.correct(code, a, .9f).filter { !KeyboardDictionary.isBanned(it.word) }.minByOrNull { it.cost } ?: continue
            val cb = if (bw) KeyboardDictionary.Cand(b, 0f, 0f) else KeyboardDictionary.correct(code, b, .9f).filter { !KeyboardDictionary.isBanned(it.word) }.minByOrNull { it.cost } ?: continue
            val cost = ca.cost + cb.cost
            if (best == null || cost < best.second) best = (ca.word + " " + cb.word) to cost
        }
        return best?.takeIf { it.second <= 1.2f }?.first
    }

    /** The three slots of the bar (shown and as words), and the word the space key would correct [typed] to. */
    /** A word that may stand for [typed]: its continuation, or within 1 (3 letters or fewer), 2 (up to 6) or 3 edits of it, the marks folded (ı i, ş s ...). */
    private fun plausible(typed: String, w: String): Boolean {
        if (w.startsWith(typed)) return true
        val a = typed.map { KeyboardDictionary.fold(it) }; val b = w.map { KeyboardDictionary.fold(it) }
        val k = if (a.size <= 3) 1 else if (a.size <= 6) 2 else 3
        if (kotlin.math.abs(a.size - b.size) > k) return false
        var prev = IntArray(b.size + 1) { it }; var cur = IntArray(b.size + 1)
        for (i in 1..a.size) {
            cur[0] = i
            for (j in 1..b.size) cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            val t = prev; prev = cur; cur = t
        }
        return prev[b.size] <= k
    }

    /** The other cases of [w] for a Shift tapped on the open word [typed], in the order the bar shows them (the first takes the middle); a form equal to [typed] is left out. */
    private fun caseForms(w: String, typed: String, level: Int, loc: Locale): List<String> {
        val low = w.lowercase(loc)
        val title = low.replaceFirstChar { it.titlecase(loc) }
        val upper = w.uppercase(loc)
        val letters = typed.filter { it.isLetter() }
        val kind = when {
            letters.length >= 2 && letters.all { it.isUpperCase() } -> 2
            letters.firstOrNull()?.isUpperCase() == true -> 1
            else -> 0
        }
        val order = when (kind) {
            0 -> if (level == 2) listOf(upper, title) else listOf(title, upper)
            1 -> if (level == 2) listOf(upper, low) else listOf(low, upper)
            else -> if (level == 2) listOf(low, title) else listOf(title, low)
        }
        return order.filter { it != typed }.distinct()
    }

    private fun compute(code: String, loc: Locale, typed: String, prev: String?, up: Boolean, prev2: String? = null, tc: KeyboardDictionary.TouchCtx? = null, fast: Boolean = false, ctxText: String? = null, cycle: Int = 0): Triple<List<String>, Array<String>, String?> {
        KeyboardDictionary.begin()
        if (typed.isEmpty()) {
            // the next word is chosen by the sentence so far, not only by the last two words: the candidates (the person's own pairs, their words, the language's pairs) are weighed by
            // the neural model after the whole text before the cursor; the order of the old rule still counts a little, so what the person writes most is not lost
            val pool = KeyboardDictionary.next(code, prev, 16, prev2).filter { !KeyboardDictionary.isBanned(it) }
            val nnLang0 = KeyboardLayouts.dict(code)
            val lm0 = if (!fast && KeyboardPrefs.neuralOn) NeuralLm.get(this, nnLang0) else null
            val ranked = if (lm0 == null || pool.size <= 3) pool else runCatching {
                val t0 = System.nanoTime()
                val stt = NeuralLm.state(lm0, nnLang0, (ctxText ?: lmCtx).let { if (lm0.cased()) it else it.lowercase(loc) })
                val r = pool.withIndex().toList().sortedByKeyOnce { (i, w) -> lm0.score(stt, w) + (pool.size - i) * .15f }.map { it.value }
                NeuralLm.took((System.nanoTime() - t0) / 1_000_000L)
                r
            }.getOrDefault(pool)
            val n = ranked.take(3).map { if (up) it.replaceFirstChar { c -> c.titlecase(loc) } else KeyboardDictionary.form(it) }
            if (!fast) { moreOut = ranked.drop(3).take(8).map { if (up) it.replaceFirstChar { c -> c.titlecase(loc) } else KeyboardDictionary.form(it) }; moreFor = typed }
            // after a word and a space: the emoji of the word just written takes the last place
            val em = if (KeyboardPrefs.emojiPredictions && prev != null && prev.length >= 3) EmojiData.suggestionForWord(prev) else null
            val w = arrayOf(n.getOrElse(0) { "" }, n.getOrElse(1) { "" }, em ?: n.getOrElse(2) { "" })
            return Triple(w.toList(), w, null)
        }
        val lower = typed.lowercase(loc)
        val codes = dictCodes(code)
        // candidates come from the sentence's language; a word that is valid in any language of the keyboard is still left alone (valid below)
        val candCodes = if (ctxLang != null) codes.take(1) else codes
        val comp0 = candCodes.flatMap { KeyboardDictionary.complete(it, lower, 6) }
        // a long Turkish word with endings: the list holds only its base, so the endings that begin as typed complete it (the bar is no longer empty for long words)
        val comp = (if (comp0.size < 3 && lower.length >= 5 && candCodes.any { KeyboardDictionary.dictOf(it) == "tr" }) comp0 + KeyboardDictionary.trComplete(lower, 4).filter { c -> comp0.none { it.word == c.word } } else comp0)
            .sortedByKeyOnce { it.score + KeyboardDictionary.pairBoost(prev, it.word, prev2) }.take(5)
        val maxCost = if (KeyboardLayouts.dict(code) == "tr") (if (lower.length >= 5) .8f else .65f) else if (lower.length >= 4) 1.3f else .7f
        // a learned slip never turns a real word into a rarer one ("tak" into something else because both were typed once): it must lead to a clearly likelier word
        val learned = KeyboardDictionary.typoFix(this, lower)?.takeIf { l ->
            !codes.any { KeyboardDictionary.isWord(it, lower) } || codes.maxOf { KeyboardDictionary.baseScore(it, l) } > codes.maxOf { KeyboardDictionary.baseScore(it, lower) } + 2f
        }
        val tr = codes.any { KeyboardDictionary.dictOf(it) == "tr" }
        // long words may hold more slips; Turkish words are also mended as a base word plus its endings
        // a word that is the chosen share alike (90% by default) to a known word is mended on its own: 12 letters allow one slip, 20 letters two
        val ratioLimit = ((100 - KeyboardPrefs.autoRatio) / 100f * maxOf(lower.length, 4)).coerceAtMost(1.2f)
        val limit = maxOf(if (lower.length >= 8) maxCost + .5f else maxCost, ratioLimit)
        // the fast pass (completions only) gives the bar its words at once; the full pass with the corrections follows and replaces it
        // the word list is read once, as far as the neural model reaches; the nearer words of the rule are taken from the same reading
        val reach = if (KeyboardPrefs.neuralOn && lower.length >= 3) maxOf(limit, NN_REACH) else limit
        val nearAll = if (!fast && lower.length >= 2) candCodes.flatMap { KeyboardDictionary.correct(it, lower, reach, tc) } else emptyList()
        // the words the touches point to (a letter on a key's edge could have been the next key's)
        val touchC = if (!fast && tc != null && lower.length >= 3) candCodes.flatMap { KeyboardDictionary.touchCands(it, lower, tc, 4) } else emptyList()
        val corr = if (!fast && lower.length >= 2) (nearAll.filter { it.cost <= limit } + touchC + (if (tr) KeyboardDictionary.trCorrect(lower, 4, tc) else emptyList()) +
            (if (learned != null) listOf(KeyboardDictionary.Cand(learned, 40f, 0f)) else emptyList())).sortedByKeyOnce { it.score + KeyboardDictionary.pairBoost(prev, it.word, prev2) }.distinctBy { it.word }.take(6) else if (fast && learned != null) listOf(KeyboardDictionary.Cand(learned, 40f, 0f)) else emptyList()
        val valid = learned == null && codes.any { KeyboardDictionary.isWord(it, lower) }
        // the word the space key puts in: a near word, unless the typed one is already a word or too short to guess
        // tested on 100 000 of the author's own chat lines (a Python copy of this rule): a correction needs a cost of .8 at most (one neighbouring key, an accent, a swap)
        // and a candidate that is a common word (base score 7 up, the word's own frequency before the cost is taken off); that took the wrong corrections from 27 to 11 of 120 and the changed words of one's own from 105 to 41 of 160
        // a stretched word on purpose ("tamamdırrr", "buuu"): three of one letter in a row is left as it is
        val stretched = Regex("(\\p{L})\\1\\1").containsMatchIn(lower)
        // the strength setting (modest to very aggressive) sets how far a correction may reach and how common the word must be; a word that follows the one before it
        // in the user's own or the built-in pairs may reach a little further, as the context backs it
        val capL = floatArrayOf(.6f, .8f, 1.0f, 1.2f)[KeyboardPrefs.autoLevel.coerceIn(0, 3)]
        val minL = floatArrayOf(8f, 7f, 6f, 5f)[KeyboardPrefs.autoLevel.coerceIn(0, 3)]
        // a name or brand typed with capitals inside ("iPhone", "McDonald") or a short all-capital word (an acronym) is left as it is
        val keepCase = typed.length >= 2 && (typed.drop(1).any { it.isUpperCase() } && !typed.all { it.isUpperCase() } || (typed.all { it.isUpperCase() } && typed.length <= 5))
        val fix0 = if (stretched || keepCase || fast) null else corr.firstOrNull { it.word != lower && !KeyboardDictionary.isBanned(it.word) }?.takeIf {
            val ctx = KeyboardDictionary.pairBoost(prev, it.word, prev2) > 0f
            lower.length >= 3 && kotlin.math.abs(it.word.length - lower.length) <= 1 && it.cost <= minOf(limit, capL + (if (ctx) .2f else 0f)) && it.score + 4f * it.cost >= minL - (if (ctx) 1f else 0f) &&
                (!valid || it.score - (corr.firstOrNull { c -> c.word == lower }?.score ?: 0f) > 5f)
        }
        // two words run together ("birdahaki"): the space goes between them
        // two neighbouring letters swapped into a common word ("wrok" for "work"): always a slip, whatever was learned or undone before
        val swapFix = if (stretched || lower.length !in 3..20 || codes.any { KeyboardDictionary.baseScore(it, lower) > 0f } || (tr && KeyboardDictionary.trKnown(lower))) null else (0 until lower.length - 1).mapNotNull { i ->
            if (lower[i] == lower[i + 1]) null else {
                val w = lower.substring(0, i) + lower[i + 1] + lower[i] + lower.substring(i + 2)
                val s = codes.maxOf { KeyboardDictionary.baseScore(it, w) }
                if (s >= 9f && !KeyboardDictionary.isBanned(w) && KeyboardDictionary.rejectCount(lower, w) < KeyboardPrefs.undoToKeep) KeyboardDictionary.Cand(w, s, .6f) else null
            }
        }.maxByOrNull { it.score }
        // two words that run together (a key typed for the space among them) are split before any other mending
        // (a word the person typed together by habit is learned as a word, and a word of the list can be two common ones: both are split too; only an inflected form is left whole)
        val ownBase = codes.maxOfOrNull { KeyboardDictionary.baseScore(it, lower) } ?: 0f
        val split = if (!fast && !stretched && lower.length >= 5 && !(tr && KeyboardDictionary.trKnown(lower) && ownBase == 0f)) codes.firstNotNullOfOrNull { KeyboardDictionary.splitWords(it, lower, ownBase) }?.let { KeyboardDictionary.Cand(it, 0f, .5f) } else null
        // the neural model (CharLm, trained on open Turkish and English text): every near word is weighed by how well it fits the sentence before it, the typing
        // cost (in bits, NN_LAM per unit) taken off; the typed word wins unless a near word beats it by a margin (a real word needs a bigger one).
        // It also reaches a missing or an extra letter ("mrhaba", "gelyorum"), which the old rule could not afford, and orders the bar by the sentence.
        val nnLang = KeyboardLayouts.dict(code)
        val lm = if (!fast && KeyboardPrefs.neuralOn && lower.length >= 2 && !stretched && !keepCase) NeuralLm.get(this, nnLang) else null
        val nnScore = HashMap<String, Float>()
        var nnFix: KeyboardDictionary.Cand? = null
        val nnT0 = System.nanoTime()
        if (lm != null) runCatching {
            // the model knows capitals and punctuation: the text before goes in as it is, and every word is weighed in the case it would be written in
            val cased = lm.cased()
            val stt = NeuralLm.state(lm, nnLang, (ctxText ?: lmCtx).let { if (cased) it else it.lowercase(loc) })
            val capFirst = cased && typed.firstOrNull()?.isUpperCase() == true
            fun form(w: String) = if (capFirst) w.replaceFirstChar { it.titlecase(loc) } else w
            val wider = if (lower.length >= 3 && limit < NN_REACH) nearAll else emptyList()
            val pool = (corr + wider).filter { it.word != lower && !KeyboardDictionary.isBanned(it.word) && kotlin.math.abs(it.word.length - lower.length) <= 2 }
                .sortedBy { it.cost }.distinctBy { it.word }.take(6)
            // the words the person writes weigh a little more (log2 of how often), but a learned word is not taken as a real one: typos left
            // uncorrected were learned too ("öok", "dğzelt"), and they must still be mended
            // the person's own count and the word's count in the language both weigh in (log2): tested on the owner's 1500 real slips with their own
            // sentences, this took the mended ones from 69% to 83% and the wrong mends from 20% to 12%, the synthetic test from 82% to 85% (clean words: 0.1%)
            fun mine(w: String) = NN_USER * kotlin.math.ln(KeyboardDictionary.userCount(w) + 1f) / kotlin.math.ln(2f) +
                NN_FREQ * codes.maxOf { KeyboardDictionary.baseScore(it, w) } / kotlin.math.ln(2f)
            // the typed word first: a near word that cannot come within NN_SLACK bits of the best so far (or of the lowest the typed word could be beaten at)
            // is dropped as soon as its letters have made it too unlikely, so most near words cost one or two steps of the model, not the whole word
            val typedLm = lm.score(stt, form(lower)) + mine(lower)
            var top = typedLm - 4f
            fun weigh(w: String, pen: Float): Float {
                val m = mine(w)
                val sc = lm.score(stt, form(w), top - NN_SLACK + pen - m) - pen + m
                if (sc > top) top = sc
                return sc
            }
            // a typed word that is no word at all is a slip more readily than a real word is: its edits cost less
            val typedListed = codes.any { KeyboardDictionary.inLexicon(it, lower) }
            for (cd in pool) nnScore[cd.word] = weigh(cd.word, NN_LAM * cd.cost * (if (typedListed) 1f else NN_UNK_MUL))
            for (cd in comp) if (cd.word != lower && cd.word !in nnScore) nnScore[cd.word] = weigh(cd.word, NN_COMP)
            val listed = codes.any { KeyboardDictionary.inLexicon(it, lower) }
            val best = pool.maxByOrNull { nnScore.getValue(it.word) }
            if (best != null) {
                val diacriticOnly = best.cost <= .15f * lower.length && best.word.length == lower.length
                val margin = (if (listed) (if (nnLang == "en") NN_VALID_EN else NN_VALID) else NN_UNKNOWN) + (if (lower.length <= 3 && !diacriticOnly) NN_SHORT else 0f) -
                    // the strength setting moves the margin: modest asks 2 bits more, aggressive 2 less, very aggressive 4 less
                    (KeyboardPrefs.autoLevel.coerceIn(0, 3) - 1) * 2f
                if ((lower.length >= 3 || diacriticOnly) && nnScore.getValue(best.word) > typedLm + margin) nnFix = best
            }
        }
        if (lm != null) NeuralLm.took((System.nanoTime() - nnT0) / 1_000_000L)
        // a blocked word is never the correction, whichever of the ways found it
        val fix = (swapFix ?: split ?: if (lm != null) (learned?.takeIf { it != lower }?.let { KeyboardDictionary.Cand(it, 40f, 0f) } ?: nnFix) else fix0)?.takeIf { !KeyboardDictionary.isBanned(it.word) && !EmojiData.isTermWord(lower) }
        // a suggestion is the typed word carried on, or a word within a letter or two of it (marks folded): never one with nothing in common ("mm" never offers "ya")
        val others = (comp.map { it.word } + corr.map { it.word } + nnScore.keys).distinct().filter { it != lower && it != fix?.word && !KeyboardDictionary.isBanned(it) && plausible(lower, it) }
            .let { o -> if (nnScore.isEmpty()) o else o.sortedByKeyOnce { nnScore[it] ?: -1e9f } }
            // the words of the dictionary first, then the learned ones; a word no list holds and nothing learned is not offered at all (only two words split by a space)
            .let { o ->
                val (listed, rest0) = o.partition { w -> codes.any { KeyboardDictionary.inLexicon(it, w) } }
                val (learnedW, rest) = rest0.partition { w -> codes.any { KeyboardDictionary.isWord(it, w) } }
                listed + learnedW + rest.filter { w -> w.contains(' ') && w.split(' ').all { p -> codes.any { KeyboardDictionary.isWord(it, p) } } }
            }
            // a slip in the first letters of a longer word: no word starts like it, so the words whose beginning is near it come first
            // (before, the right word only came once the slip was deleted)
            .let { o ->
                if (fast || valid || comp.isNotEmpty() || lower.length < 4 || stretched || keepCase) o
                else {
                    val fz = candCodes.flatMap { KeyboardDictionary.fuzzyComplete(it, lower, if (lower.length >= 7) 1.6f else 1.05f, 4) }
                        .sortedByKeyOnce { it.score + KeyboardDictionary.pairBoost(prev, it.word, prev2) }.map { it.word }
                        .filter { it != lower && it != fix?.word && !KeyboardDictionary.isBanned(it) }
                    val near1 = o.filter { w -> corr.any { it.word == w && it.cost <= .7f } }
                    (near1 + fz + o).distinct()
                }
            }
        // a word nothing is near (a slip the rule cannot reach): the bar is not left empty. A wider look for near words, and two words run together ("kşabye": "kısa bye")
        // several slips in one word: a word that is no word at all always gets the likeliest words a few slips away (common words first, by
        // how often they are written less what the slips cost), even when the bar already had something
        // (a word still being typed, whose start the bar already completes, is not a slip: the wide look ran at every key and made typing heavy)
        val unknownWord = lower.length >= 5 && !KeyboardDictionary.isKnown(lower) && KeyboardDictionary.userCount(lower) < 2 && others.none { it.length > lower.length && it.startsWith(lower, true) }
        val others2 = if (!fast && fix == null && (others.size < 2 || unknownWord) && lower.length >= 3 && !stretched && !keepCase) {
            // Turkish: the whole word read from its touches; when that finds words the whole list need not be measured letter by letter (the slowest step of a key)
            val read = if (tr && unknownWord) KeyboardDictionary.thumbReads(lower, tc, prev?.lowercase(loc)).filter { it.word != lower && it.cost < 9f + 1.3f * lower.length }.map { it.word }.take(3) else emptyList()
            val wide = if (read.size >= 2) read else read + candCodes.flatMap { c0 -> KeyboardDictionary.correct(c0, lower, limit + (if (lower.length >= 8) 2.2f else 1.6f), tc).map { c0 to it } }
                .filter { (_, c) -> c.word != lower && !KeyboardDictionary.isBanned(c.word) && ' ' !in c.word }
                .sortedByDescending { (c0, c) -> KeyboardDictionary.lexScore(c0, c.word) + 2f * KeyboardDictionary.userCount(c.word).coerceAtMost(5) - 3f * c.cost }
                .map { it.second.word }.distinct().filter { plausible(lower, it) && it !in read }.take(3)
            if (unknownWord && others.size >= 2) (wide.take(2) + others).distinct().filter { it != lower }
            else {
                val pair = if (lower.length in 5..16) candCodes.firstNotNullOfOrNull { c0 -> looseSplit(c0, lower) } else null
                (others + listOfNotNull(pair) + wide).distinct().filter { it != lower }
            }
        } else others
        val emojis = if (KeyboardPrefs.emojiPredictions) EmojiData.suggestions(this@PulseKeyboardService, lower) else emptyList()
        val emoji = emojis.firstOrNull()
        val mid: String; val left: String; val right: String
        // Shift pressed while the word is open: the middle holds the capital-letter form (the one the correction would give, when there is one), and a tap puts it in
        val loc = lang.locale
        val capital = cycle == 0 && up && typed.isNotEmpty() && typed[0].isLetter() && typed[0].isLowerCase()
        fun capped(w: String) = if (capital) w.replaceFirstChar { it.titlecase(loc) } else w
        // the emojis (two or three) all stand together in the right place; the left and the middle stay words
        val packed = if (emojis.isNotEmpty()) EmojiData.pack(emojis.take(3)) else null
        // Shift tapped with the cursor at the end of the word: the word typed stays quoted at the left, the middle and the right hold its other cases
        // (selam: one tap Selam, caps lock SELAM; Selam: small letters or capitals; SELAM: Selam or small letters), Turkish i and ı kept apart (iyi -> İyi, İYİ)
        if (cycle > 0) {
            val forms = caseForms(fix?.word?.let { cased(it, typed) } ?: typed, typed, cycle, loc)
            val m = forms.getOrElse(0) { typed }; val r = forms.getOrElse(1) { "" }
            if (!fast) { moreOut = emptyList(); moreFor = typed }
            return Triple(listOf("\"$typed\"", m, r), arrayOf(typed, m, r), fix?.let { cased(it.word, typed) })
        }
        if (fix != null) { mid = capped(cased(fix.word, typed)); left = "\"$typed\""; right = packed ?: others2.firstOrNull()?.let { cased(it, typed) }.orEmpty() }
        else if (capital) { mid = capped(typed); left = "\"$typed\""; right = packed ?: others2.getOrNull(0)?.let { capped(cased(it, typed)) }.orEmpty() }
        else { mid = typed; left = others2.getOrNull(0)?.let { cased(it, typed) }.orEmpty(); right = packed ?: others2.getOrNull(1)?.let { cased(it, typed) }.orEmpty() }
        val words = arrayOf(if (fix != null || capital) typed else left, mid, if (packed != null) emoji.orEmpty() else right)
        if (!fast) {
            val shown = setOf(left, mid, right, typed, fix?.word).filterNotNull().map { it.trim('"').lowercase(loc) }.toSet()
            val extra = (others2 + KeyboardDictionary.complete(code, lower, 12).map { it.word }).map { cased(it, typed) }.filter { it.lowercase(loc) !in shown && !KeyboardDictionary.isBanned(it) }.distinct().take(8)
            moreOut = extra; moreFor = typed
        }
        return Triple(listOf(left, mid, right), words, fix?.let { capped(cased(it.word, typed)) })
    }
}

// The neural correction rule (bits): cost weight, how far it reaches, the handicap of a completion, and the margin the typed word keeps
// (a known word, an unknown one, a short one). Tuned on held-out sentences with made-up slips (see the PR notes).
// (26, was 20: on the owner's 1123 real slips without their sentences, 20 mended 75% and changed 3.0% of clean words; 28 mended 78% and changed 1.7%.
// With the sentence the model has more to say, so the weight is moved most of the way, not all of it.)
private const val NN_LAM = 26f
private const val NN_REACH = 1.05f
private const val NN_UNK_MUL = 1f
private const val NN_COMP = 3f
private const val NN_VALID = 8f
// English: a real word is changed only when another word is 14 bits likelier (made-up slips, 4000 words: the clean words that were changed fell from 7.2% to 3.5%, the slips mended stayed)
private const val NN_VALID_EN = 14f
private const val NN_UNKNOWN = 0f
private const val NN_SHORT = 4f
private const val NN_USER = 3f
private const val NN_FREQ = 1f
private const val NN_SLACK = 4f

/** The last user-perceived character of [s] (an emoji sequence counts as one). */
internal fun lastGrapheme(s: String): String {
    if (s.isEmpty()) return ""
    val it = android.icu.text.BreakIterator.getCharacterInstance(); it.setText(s)
    val end = it.last(); val start = it.previous()
    return if (start == android.icu.text.BreakIterator.DONE) s else s.substring(start, end)
}

/** A picture made of characters (block shading, several lines): not an emoji, so it is left out of the recent list. */
private fun isArt(s: String): Boolean =
    s.contains('\n') || s.contains('\u23CE') || s.any { it in '\u2580'..'\u259F' || it in '\u2800'..'\u28FF' }

/** A space already stands right after the cursor (the text after a mark was typed before), so the keyboard adds none. */
private fun spaceAfterCursor(c: android.view.inputmethod.InputConnection): Boolean =
    c.getTextAfterCursor(1, 0)?.firstOrNull()?.isWhitespace() == true

/** The Turkish endings that follow a name (case, the locative, the ablative, with the vowel of the name); the apostrophe goes before them. */
private val TR_GEO_HEADS = listOf("üniversitesi", "havalimanı", "köprüsü", "caddesi", "sokağı", "meydanı", "stadyumu", "parkı", "müzesi", "vadisi", "körfezi", "denizi", "boğazı", "ovası", "yaylası", "nehri", "gölü", "adası", "dağı")

private val TR_ENDINGS = setOf("ı", "i", "u", "ü", "a", "e", "na", "ne", "nı", "ni", "nu", "nü", "ya", "ye", "yı", "yi", "yu", "yü", "da", "de", "ta", "te", "dan", "den", "tan", "ten", "nın", "nin", "nun", "nün", "ın", "in", "un", "ün", "la", "le", "yla", "yle", "ndan", "nden", "nda", "nde")

/** The commands of a shell that a terminal bar offers from their first letters (Termux, adb, git, Python, Rust, Gradle). */
private val TERM_CMDS = listOf("ls", "cd", "cp", "mv", "rm", "mkdir", "rmdir", "cat", "less", "head", "tail", "nano", "vim", "pwd", "echo", "touch", "chmod", "chown", "ln", "du", "df", "find", "grep",
    "sed", "awk", "sort", "uniq", "wc", "tar", "zip", "unzip", "gzip", "curl", "wget", "ssh", "scp", "rsync", "ping", "ps", "top", "htop", "kill", "killall", "clear", "exit", "history", "which", "man", "env",
    "export", "source", "git", "git status", "pkg", "apt", "pip", "python", "python3", "node", "npm", "cargo", "rustup", "rustc", "gradle", "gradlew", "adb", "rish", "termux-setup-storage", "termux-open",
    "termux-clipboard-get", "termux-clipboard-set", "sudo", "su", "tmux", "make", "cmake", "java", "ffmpeg", "yt-dlp", "storage", "sdcard", "Download", "docker", "nmap")

/** The flags and subcommands offered once the command on the line is known, newest first. */
private val TERM_ARGS: Map<String, List<String>> = mapOf(
    "ls" to listOf("-la", "-l", "-a", "-lh", "-R", "-lt"),
    "cd" to listOf("..", "~", "-", "../.."),
    "rm" to listOf("-rf", "-r", "-f", "-i"),
    "cp" to listOf("-r", "-rf", "-v"),
    "mv" to listOf("-v", "-i"),
    "mkdir" to listOf("-p"),
    "chmod" to listOf("+x", "755", "644", "-R"),
    "grep" to listOf("-r", "-i", "-n", "-rn", "-v", "-E"),
    "find" to listOf("-name", "-type", "-iname", "-maxdepth"),
    "tar" to listOf("-xzf", "-czf", "-xf", "-tzf"),
    "curl" to listOf("-O", "-L", "-s", "-o", "-I"),
    "wget" to listOf("-O", "-c", "-q"),
    "ssh" to listOf("-p", "-i", "-v"),
    "ps" to listOf("aux", "-ef"),
    "kill" to listOf("-9"),
    "du" to listOf("-sh", "-h"),
    "df" to listOf("-h"),
    "git" to listOf("status", "add", "commit", "push", "pull", "log", "diff", "checkout", "branch", "clone", "stash", "merge", "rebase", "fetch", "reset", "restore", "add .", "commit -m", "push origin", "log --oneline"),
    "pkg" to listOf("install", "search", "upgrade", "update", "uninstall", "list-installed", "reinstall"),
    "apt" to listOf("install", "update", "upgrade", "search", "remove", "show", "list"),
    "pip" to listOf("install", "uninstall", "list", "freeze", "show", "install -r"),
    "pip3" to listOf("install", "uninstall", "list", "freeze", "install -r"),
    "python" to listOf("-m", "--version", "-c"),
    "python3" to listOf("-m", "--version", "-c"),
    "npm" to listOf("install", "run", "start", "run build", "init", "update", "test", "install -g"),
    "node" to listOf("--version", "-e"),
    "cargo" to listOf("build", "run", "test", "build --release", "add", "new", "check", "clippy"),
    "rustup" to listOf("update", "default", "target", "component"),
    "gradle" to listOf("build", "assembleRelease", "test", "clean", "tasks"),
    "gradlew" to listOf("build", "assembleRelease", "clean", "test"),
    "adb" to listOf("devices", "shell", "install", "logcat", "pull", "push", "shell pm", "reboot", "uninstall"),
    "docker" to listOf("ps", "images", "run", "build", "exec", "logs", "compose up", "pull"),
    "make" to listOf("clean", "install", "-j4"),
    "ffmpeg" to listOf("-i"),
    "yt-dlp" to listOf("-F", "-f", "-x", "--audio-format", "-o"),
    "su" to listOf("-c"),
    "sudo" to listOf("apt", "pkg"),
    "systemctl" to listOf("status", "start", "stop", "restart", "enable"),
    "nmap" to listOf("-sV", "-p", "-A", "-sn"),
)

/**
 * Sorts by a score read once for each item. sortedByDescending asks for the score at every comparison, and a score that is read from the learning tables (which another thread
 * updates while the keyboard works) can change between two comparisons: the sort then stops with "Comparison method violates its general contract".
 */
private fun <T> List<T>.sortedByKeyOnce(key: (T) -> Float): List<T> = map { it to key(it).let { k -> if (k.isNaN()) -1e9f else k } }.sortedByDescending { it.second }.map { it.first }

/** The keyboard root's background: its own colour, with the side room of the camera's cut-out (the view's left and right padding) painted black. */
private class SideStripes(val color: Int, private val v: android.view.View, private val bottomBlack: () -> Int = { 0 }) : android.graphics.drawable.Drawable() {
    private val p = android.graphics.Paint()
    override fun draw(canvas: android.graphics.Canvas) {
        val b = bounds
        if (android.graphics.Color.alpha(color) > 0) { p.color = color; canvas.drawRect(b, p) }
        val l = v.paddingLeft; val r = v.paddingRight
        val bb = bottomBlack()
        if (bb > 0) { p.color = android.graphics.Color.BLACK; canvas.drawRect(b.left.toFloat(), (b.bottom - bb).toFloat(), b.right.toFloat(), b.bottom.toFloat(), p) }
        if (l > 0 || r > 0) {
            p.color = android.graphics.Color.BLACK
            if (l > 0) canvas.drawRect(b.left.toFloat(), b.top.toFloat(), (b.left + l).toFloat(), b.bottom.toFloat(), p)
            if (r > 0) canvas.drawRect((b.right - r).toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(), p)
        }
    }
    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
    @Deprecated("Deprecated in Java") override fun getOpacity() = if (android.graphics.Color.alpha(color) == 255) android.graphics.PixelFormat.OPAQUE else android.graphics.PixelFormat.TRANSLUCENT
}
