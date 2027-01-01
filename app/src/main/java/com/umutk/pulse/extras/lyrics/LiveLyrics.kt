package com.umutk.pulse.extras.lyrics

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.umutk.pulse.T
import com.umutk.pulse.PChip
import com.umutk.pulse.extras.music.MusicPlayerEngine
import com.umutk.pulse.extras.music.MusicSettings
import com.umutk.pulse.extras.music.Track
import com.umutk.pulse.extras.ui.SettingsSection
import com.umutk.pulse.extras.ui.SwitchRow
import com.umutk.pulse.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Live lyrics of the playing track, shown in three places that are switched on separately (prefs "lyrics_live"):
 * the player ([LiveLyricsLine]), a floating window ([MiniLyrics]) and the media notification (line in [notifLine]).
 */
object LiveLyrics {
    const val PREFS = "lyrics_live"

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun player(c: Context) = prefs(c).getBoolean("player", true)
    fun floating(c: Context) = prefs(c).getBoolean("floating", false)
    // EXPERIMENTAL, off by default: the current lyric line is the notification text whenever the track has synced lyrics
    fun notification(c: Context) = prefs(c).getBoolean("notification", false)
    /** The lyric notification is shown on the lock screen too (its text, not only the title). */
    // EXPERIMENTAL, off by default: the line shows on the lock screen for a track that has lyrics
    fun lockScreen(c: Context) = prefs(c).getBoolean("lock_screen", false)
    /** EXPERIMENTAL, off by default: lyrics with no times are spread over the length of the song, so they follow it like timed ones (the timing is a guess). */
    fun spreadPlain(c: Context) = prefs(c).getBoolean("spread_plain", false)
    /** Lyrics that carry the time of each word (or syllable) show word by word, the word being sung lit. On by default; lines without word times show whole as before. */
    fun wordSync(c: Context) = prefs(c).getBoolean("word_sync", true)
    /** Lines with a time but no word times get estimated ones (the line's span shared by word length), so every song fills word by word. */
    fun wordAuto(c: Context) = prefs(c).getBoolean("word_auto", true)

    /** [r] with estimated word times on its synced lines that have none: each line's time up to the next line (at most 1.2 s per word, 85 % of the gap) shared by the words' lengths. */
    fun withWords(r: LyricsResult): LyricsResult {
        if (!r.synced || r.lines.isEmpty() || r.lines.all { it.words.isNotEmpty() || it.text.isBlank() }) return r
        val out = r.lines.mapIndexed { i, l ->
            if (l.words.isNotEmpty() || l.text.isBlank() || l.timeMs < 0) return@mapIndexed l
            val parts = Regex("""\S+\s*""").findAll(l.text).map { it.value }.toList()
            if (parts.size < 2) return@mapIndexed l
            val next = r.lines.drop(i + 1).firstOrNull { it.timeMs > l.timeMs }?.timeMs ?: (l.timeMs + parts.size * 450L)
            val span = minOf((next - l.timeMs) * 85 / 100, parts.size * 1200L).coerceAtLeast(parts.size * 120L)
            val total = parts.sumOf { it.trim().length + 2 }.toFloat()
            var acc = 0f
            LyricLine(l.timeMs, l.text, parts.map { w -> LyricWord(l.timeMs + (span * acc / total).toLong(), w).also { acc += w.trim().length + 2 } })
        }
        return LyricsResult(out, true, r.source)
    }
    /** The fewest lines a song needs before its lyrics show (1 to 3; the default is 3). */
    fun minLines(c: Context): Int = prefs(c).getInt("min_lines", 3).coerceIn(1, 3)
    fun setMinLines(c: Context, n: Int) { prefs(c).edit().putInt("min_lines", n.coerceIn(1, 3)).apply() }
    // a notification of its own for the lyrics, beside the media one. Off by default: two notifications from one app collapse into one
    // and the media notification (with its controls) disappeared; the lyric line sits in the media notification instead
    fun separate(c: Context) = prefs(c).getBoolean("separate", false)
    /** Lyrics found online are always written as a .lrc beside the song (not kept in the app's data or cache). */
    fun saveLrc(c: Context) = true
    /** The lyrics are written into the song's own tag when the format allows it (MP3); see [Lyrics.keep]. */
    fun embed(c: Context) = true
    /** How the notification tells the song's title from the lyric line: "underline" (title underlined, line bold), "thin" (the one-line view shows the line plain, the open view bold), "bold" (the whole line bold),
     * "word" (the default: the words turn bold as they are sung, in the one-line view too; a line without word times is bold). A new key: an older "thin" choice hid the words in the one-line view. */
    fun emphasis(c: Context) = prefs(c).getString("emphasis2", "word") ?: "word"
    fun setEmphasis(c: Context, v: String) = prefs(c).edit().putString("emphasis2", v).apply()
    /** The line as the one-line (collapsed) notification text. */
    fun collapsed(c: Context, line: String, sung: Int = -1): String = when (emphasis(c)) {
        "thin" -> line
        "bold" -> bold(line)
        else -> if (sung < 0) bold(line) else sung.coerceAtMost(line.length).let { k -> bold(line.take(k)) + line.drop(k) }
    }
    /** The song title as the notification shows it: underlined when that is the chosen emphasis. */
    fun titled(c: Context, title: CharSequence): CharSequence =
        if (emphasis(c) != "underline") title else android.text.SpannableString(title).also { it.setSpan(android.text.style.UnderlineSpan(), 0, it.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
    fun set(c: Context, key: String, on: Boolean) = prefs(c).edit().putBoolean(key, on).apply()

    /** Where the lock screen lyrics window starts, as a share of the screen height from the top. Default: just above the lock screen's bottom line. */
    const val LOCK_UNDER_DATE = 0.56f
    const val LOCK_ABOVE_BOTTOM = 0.74f
    /** The size of the lock screen lyrics in sp; 0 follows the lyrics size of the music player. */
    fun lockFont(c: Context): Int = prefs(c).getInt("lock_font", 0).let { if (it <= 0) 0 else it.coerceIn(12, 44) }
    fun setLockFont(c: Context, v: Int) = prefs(c).edit().putInt("lock_font", v).apply()
    /** How many lines the lock screen shows: the one sung and the next ones (1 to 5, 2 by default; as LockArt 4.9). */
    /** The line in the status bar, word by word. */
    fun statusBar(c: Context) = prefs(c).getBoolean("status_bar", false)
    /** The words being sung, one after another, at the top left of the status bar beside the live notification, in Pulse's font; only for lyrics with word or syllable times. Off by default. */
    fun wordChip(c: Context) = prefs(c).getBoolean("word_chip", false)
    /** Where that strip starts, as a share of the screen width from the left (beside the clock and the live notification by default). */
    fun wordChipX(c: Context): Float = prefs(c).getFloat("word_chip_x", 0.30f).coerceIn(0f, 0.7f)
    fun setWordChipX(c: Context, v: Float) = prefs(c).edit().putFloat("word_chip_x", v.coerceIn(0f, 0.7f)).apply()
    fun lockLines(c: Context): Int = prefs(c).getInt("lock_lines", 2).coerceIn(1, 5)
    fun setLockLines(c: Context, v: Int) = prefs(c).edit().putInt("lock_lines", v.coerceIn(1, 5)).apply()
    /** How a new line comes in on the lock screen: "up" (the lines move up like a list, the default), "fade", "zoom" or "none" (as LockArt). */
    fun lockAnim(c: Context): String = prefs(c).getString("lock_anim", "up") ?: "up"
    fun setLockAnim(c: Context, v: String) = prefs(c).edit().putString("lock_anim", v).apply()
    /** The line at [posMs] and the [n] lines after it. */
    fun linesFrom(r: LyricsResult?, posMs: Int, n: Int): List<String> {
        val lines = r?.lines ?: return emptyList()
        val i = lines.indexOfLast { it.timeMs <= posMs }
        if (i < 0) return emptyList()
        return lines.subList(i, minOf(lines.size, i + 1 + n)).map { it.text }
    }
    fun lockTop(c: Context): Float = prefs(c).getFloat("lock_top", LOCK_ABOVE_BOTTOM).coerceIn(0.10f, 0.90f)
    fun setLockTop(c: Context, v: Float) = prefs(c).edit().putFloat("lock_top", v.coerceIn(0.10f, 0.90f)).apply()

    /** The line the notification shows now; null hides it. Read by [com.umutk.pulse.extras.music.notif.NotifProvider]. */
    @Volatile var notifLine: String? = null
    /** How many characters of [notifLine] are already sung (the words lit as they come), -1 when the lyrics have no word times. */
    @Volatile var notifSung: Int = -1

    /** The current line whenever a notification or the lyrics widget asks for it; read by [com.umutk.pulse.widgets.music.LyricsWidget]. */
    @Volatile var currentLine: String? = null

    /** Grows when a song's lyrics are deleted: everything that shows them (the line over the player, the notification, the lock screen) reads again. */
    var forgetRev by androidx.compose.runtime.mutableIntStateOf(0)
    /** The lyrics of a song were deleted: nothing keeps showing the old ones. */
    fun dropped() { slot = null; notifLine = null; currentLine = null; forgetRev++ }

    // one track at a time: the lyrics of the last track asked for
    private var slot: Pair<String, LyricsResult?>? = null
    private var slotAt = 0L
    private var slotRev = -1

    /** Synced lyrics of [t]: the embedded tag or a sidecar .lrc / .txt first, then the saved and online ones. Null when none. */
    suspend fun resultFor(ctx: Context, t: Track): LyricsResult? {
        // a song that has lyrics keeps them; one that had none (the network was not up yet, the search came back empty) is looked up again after a minute
        slot?.takeIf { it.first == t.path && slotRev == Lyrics.rev && (it.second != null || android.os.SystemClock.uptimeMillis() - slotAt < 60_000L) }?.let { return it.second }
        val (artist, title) = guessArtistTitle(t)
        if (Lyrics.isHidden(ctx, title) || Lyrics.isHidden(ctx, t.title.orEmpty())) { slot = t.path to null; slotAt = android.os.SystemClock.uptimeMillis(); slotRev = Lyrics.rev; return null }
        val r = withContext(Dispatchers.IO) {
            // the same lookup as the player's (an edit or a picked find first, then the song's own), so the notification and the lock screen never show other lyrics
            Lyrics.forTrack(ctx, title, artist, t.album, com.umutk.pulse.extras.music.SongFacts.lengthMs(t), t.path)
                ?: Lyrics.localRecord(t.path, title, artist)?.let { Lyrics.toResult(it, "local") }
        }
        // plain lyrics: the lines are spread over the sounding part of the song (the silences are left out)
        // a track with fewer than three lines (an instrumental, or an .lrc with a stub) shows no lyrics in the notification, the lock screen or the widget
        val timed = r?.let {
            if (it.synced) it
            else if (LiveLyrics.spreadPlain(ctx)) spread(it, com.umutk.pulse.extras.music.SongFacts.lengthMs(t), withContext(Dispatchers.IO) { ActiveSound.of(t.path) })
            else null
        }
            ?.takeIf { res -> res.lines.count { it.text.isNotBlank() } >= LiveLyrics.minLines(ctx) }
            ?.let { if (LiveLyrics.wordSync(ctx) && LiveLyrics.wordAuto(ctx)) LiveLyrics.withWords(it) else it }
        slot = t.path to timed; slotAt = android.os.SystemClock.uptimeMillis(); slotRev = Lyrics.rev
        return timed
    }

    /**
     * Plain lyrics (no timestamps): the lines share the sounding part of the song evenly ([sound] = its loud moments), or the whole
     * length when that is not known. Each line gets the moment its share starts at.
     */
    fun spread(r: LyricsResult, durMs: Long, sound: LongArray?): LyricsResult? {
        val lines = r.lines.filter { it.text.isNotBlank() }
        val n = lines.size
        if (n == 0) return null
        val at: (Int) -> Long = when {
            sound != null && sound.isNotEmpty() -> { i -> sound[(i.toLong() * sound.size / n).toInt()] }
            durMs > 0L -> { i -> durMs * i / n }
            else -> return null
        }
        return LyricsResult(lines.mapIndexed { i, l -> LyricLine(at(i), l.text) }, true, r.source)
    }

    /**
     * [s] in Unicode "mathematical sans-serif bold" letters and digits: notifications ignore bold spans on many phones, but never these letters.
     * Accented letters keep their accent as a combining mark; letters with no bold form stay plain.
     */
    fun bold(s: String): String {
        val sb = StringBuilder()
        // the plain letters and digits change; the Turkish letters are a bold base letter with its mark on top (c + cedilla, g + breve, ...), so they are as heavy as the rest
        fun up(c: Char) = sb.appendCodePoint(0x1D5D4 + (c - 'A'))
        fun lo(c: Char) = sb.appendCodePoint(0x1D5EE + (c - 'a'))
        for (ch in s) when (ch) {
            in 'A'..'Z' -> up(ch)
            in 'a'..'z' -> lo(ch)
            in '0'..'9' -> sb.appendCodePoint(0x1D7EC + (ch - '0'))
            'ç' -> { lo('c'); sb.append('\u0327') }
            'ş' -> { lo('s'); sb.append('\u0327') }
            'ğ' -> { lo('g'); sb.append('\u0306') }
            'ö' -> { lo('o'); sb.append('\u0308') }
            'ü' -> { lo('u'); sb.append('\u0308') }
            'ı' -> sb.appendCodePoint(0x1D778)   // sans-serif bold small iota: a dotless i in the same sans bold as the rest (the serif one was missing on many phones)
            'Ç' -> { up('C'); sb.append('\u0327') }
            'Ş' -> { up('S'); sb.append('\u0327') }
            'Ğ' -> { up('G'); sb.append('\u0306') }
            'Ö' -> { up('O'); sb.append('\u0308') }
            'Ü' -> { up('U'); sb.append('\u0308') }
            'İ' -> { up('I'); sb.append('\u0307') }
            '?' -> sb.append(heavy('?', "\u2753\uFE0E"))
            '!' -> sb.append(heavy('!', "\u2757\uFE0E"))
            '\'', '\u2019' -> sb.append(heavy(ch, "\u275C"))
            else -> {
                // any other accented letter (â, î, û, é, ...): its base letter in bold with the same mark on top
                val nf = if (ch.code > 0xBF && ch.isLetter()) java.text.Normalizer.normalize(ch.toString(), java.text.Normalizer.Form.NFD) else ""
                if (nf.length > 1 && nf[0] in 'a'..'z') { lo(nf[0]); sb.append(nf, 1, nf.length) } else if (nf.length > 1 && nf[0] in 'A'..'Z') { up(nf[0]); sb.append(nf, 1, nf.length) } else sb.append(ch)
            }
        }
        return sb.toString()
    }

    private val heavyMarks = java.util.concurrent.ConcurrentHashMap<Char, String>()
    /** The heavy form of a mark that has no bold letter of its own, when this phone's fonts draw it as plain text (and not as a red emoji or an empty box); [ch] itself otherwise. */
    private fun heavy(ch: Char, form: String): String = heavyMarks.getOrPut(ch) {
        runCatching {
            val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textSize = 40f; color = android.graphics.Color.WHITE }
            if (!p.hasGlyph(form.take(1))) return@runCatching ch.toString()
            val b = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
            android.graphics.Canvas(b).drawText(form, 8f, 48f, p)
            val px = IntArray(64 * 64); b.getPixels(px, 0, 64, 0, 0, 64, 64); b.recycle()
            val ink = px.filter { (it ushr 24) > 40 }
            val grey = ink.all { val r = it shr 16 and 255; val g = it shr 8 and 255; val u = it and 255; maxOf(r, g, u) - minOf(r, g, u) < 24 }
            if (ink.size > 12 && grey && p.measureText(form) < 60f) form else ch.toString()
        }.getOrDefault(ch.toString())
    }

    /** The line being sung at [posMs] (with its words, when it has them); null before the first line. */
    fun currentLine(r: LyricsResult?, posMs: Int): LyricLine? = r?.lines?.lastOrNull { it.timeMs <= posMs }

    /** How many characters of [line] are sung at [posMs]: up to the end of the last word whose time has come (0 before the first word). */
    fun sungChars(line: LyricLine, posMs: Int): Int {
        val upTo = line.words.count { it.timeMs <= posMs }
        var pos = 0
        for (w in line.words.take(upTo)) {
            val t = w.text.trim()
            if (t.isEmpty()) continue
            val i = line.text.indexOf(t, pos)
            if (i < 0) break
            pos = i + t.length
        }
        return pos
    }

    /** [text] with its first [k] characters in colour [hi] and the rest in [lo]: the sung part and the part to come. */
    fun sungSpan(text: String, k: Int, hi: Int, lo: Int): CharSequence {
        val n = k.coerceIn(0, text.length)
        return android.text.SpannableString(text).also {
            if (n > 0) it.setSpan(android.text.style.ForegroundColorSpan(hi), 0, n, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (n < text.length) it.setSpan(android.text.style.ForegroundColorSpan(lo), n, text.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    /** Line at [posMs] with the lines before and after it; null before the first line. */
    fun lineAt(r: LyricsResult?, posMs: Int): Triple<String?, String, String?>? {
        val lines = r?.lines ?: return null
        val i = lines.indexOfLast { it.timeMs <= posMs }
        if (i < 0) return null
        return Triple(lines.getOrNull(i - 1)?.text, lines[i].text, lines.getOrNull(i + 1)?.text)
    }
}

/** The current line in large text with the neighbours dimmed. The player places it at the bottom of the cover. */
@Composable
fun LiveLyricsLine(track: Track?, positionMs: Int, modifier: Modifier = Modifier, compact: Boolean = false, color: androidx.compose.ui.graphics.Color = T.text) {
    val ctx = LocalContext.current
    if (!LiveLyrics.player(ctx)) return
    val res by produceState<LyricsResult?>(null, track?.path, LiveLyrics.forgetRev) { value = track?.let { LiveLyrics.resultFor(ctx, it) } }
    val cur = LiveLyrics.lineAt(res, positionMs) ?: return
    // word by word: with word times the sung words are lit and the ones to come dimmed, so the line fills as it is sung
    val line = LiveLyrics.currentLine(res, positionMs)
    fun lit(base: androidx.compose.ui.graphics.Color): androidx.compose.ui.text.AnnotatedString {
        val k = if (line != null && line.words.isNotEmpty() && LiveLyrics.wordSync(ctx)) LiveLyrics.sungChars(line, positionMs) else -1
        return androidx.compose.ui.text.buildAnnotatedString {
            if (k < 0) { append(cur.second); return@buildAnnotatedString }
            val n = k.coerceIn(0, cur.second.length)
            pushStyle(androidx.compose.ui.text.SpanStyle(color = base)); append(cur.second.substring(0, n)); pop()
            pushStyle(androidx.compose.ui.text.SpanStyle(color = base.copy(alpha = base.alpha * .4f))); append(cur.second.substring(n)); pop()
        }
    }
    // the compact form: only the line that is sung, on one or two lines, for a small gap in a player page
    if (compact) {
        Text(lit(color), color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = modifier)
        return
    }
    val size = MusicSettings.lyricsFont(ctx)
    val dim = T.text.copy(alpha = .35f)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(cur.first.orEmpty(), color = dim, fontSize = (size - 6).sp, textAlign = TextAlign.Center)
        Text(lit(T.text), color = T.text, fontSize = size.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(cur.third.orEmpty(), color = dim, fontSize = (size - 6).sp, textAlign = TextAlign.Center)
    }
}

/**
 * Runs beside the playback service: every 2 seconds it updates the notification line and starts the floating window
 * once the overlay permission is granted. [stop] removes the floating window.
 */
class LiveLyricsTicker(private val ctx: Context, private val engine: MusicPlayerEngine, private val changed: () -> Unit) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // the screen coming on (or the lock screen showing) wakes the loop at once: the lock screen line used to wait up to three seconds of the screen-off pause
    private val wake = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)
    private val screenRx = object : android.content.BroadcastReceiver() {
        override fun onReceive(c: Context?, i: android.content.Intent?) { wake.trySend(Unit) }
    }

    fun start() {
        // the full-screen lyrics view of the older builds is gone: its notification must not be left behind
        runCatching { nm.cancel(4107) }
        runCatching { ctx.registerReceiver(screenRx, android.content.IntentFilter().apply { addAction(android.content.Intent.ACTION_SCREEN_ON); addAction(android.content.Intent.ACTION_USER_PRESENT) }) }
        scope.launch {
            while (isActive) {
                runCatching { tick() }
                // a line must reach the notification as it is sung: twice a second while playing, five times a second for the lock screen lyrics
                val lockLyrics = LiveLyrics.lockScreen(ctx) && engine.state.value.isPlaying && lockedNow()
                // the word strip moves with each word: about eight times a second while it is up
                val chip = LiveLyrics.wordChip(ctx) && engine.state.value.isPlaying && WordChipLyrics.showing
                // nothing played for a while: no line, window or note is up, so the loop sleeps until a song plays (it woke every 2 s all day for nothing)
                // (only with the screen on: the tick just above has then taken down whatever the last song left)
                val nowT = android.os.SystemClock.elapsedRealtime()
                if (engine.state.value.isPlaying) loopPlayedAt = nowT
                if (!engine.state.value.isPlaying && pm.isInteractive && nowT - loopPlayedAt > 20_000L) {
                    kotlinx.coroutines.withTimeoutOrNull(60_000L) { engine.state.first { it.isPlaying } }
                    continue
                }
                // screen off: nobody sees the line, so nothing is redrawn (battery); it catches up at once when the screen comes on
                val pause = if (!pm.isInteractive) (if (engine.state.value.isPlaying) 3_000L else 30_000L) else if (chip) 120L else if (lockLyrics) 200L else if (engine.state.value.isPlaying) 500L else 2_000L
                while (wake.tryReceive().isSuccess) { }
                kotlinx.coroutines.withTimeoutOrNull(pause) { wake.receive() }
            }
        }
    }

    private var lastPlayedAt = 0L
    private var loopPlayedAt = 0L
    // the line shown and since when: a line that stays longer than STILL_MS takes the note away
    private var stillKey: String? = null
    private var stillSince = 0L
    private val STILL_MS = 15_000L
    /** The song whose line the lock screen shows. */
    private var lockFor: String? = null
    /** No window could be drawn over the lock screen (no accessibility layer, no overlay permission): the lyrics notification shows the lines there instead. */
    private var lockFallback = false

    private suspend fun tick() {
        // with the screen off the notification and the lock screen lines are not visible: no lookup, no notify (each notify wakes the system UI)
        if (!pm.isInteractive) { LockLyricsOverlay.suppressed = false; return }
        if (LiveLyrics.floating(ctx) && !MiniLyrics.running && com.umutk.pulse.Compat.canOverlay(ctx)) MiniLyrics.start(ctx)
        val st = engine.state.value
        // lyrics are looked up only while a notification or the lyrics widget shows them
        val wanted = LiveLyrics.notification(ctx) || LiveLyrics.separate(ctx) || com.umutk.pulse.widgets.music.LyricsWidget.placed(ctx)
        // the separate lyrics notification: the line with its neighbours, replaced as the song moves
        // it stays while the song is paused, and goes when the player is closed (no current track)
        // only a song that was really played in this run: a player the watchdog or a resume brought back with its last track, with nothing playing, shows no note;
        // a paused song keeps it for ten minutes
        if (st.isPlaying) lastPlayedAt = android.os.SystemClock.elapsedRealtime()
        // a paused song keeps the lyrics note five seconds, then it goes (it comes back with the music)
        val recent = lastPlayedAt != 0L && android.os.SystemClock.elapsedRealtime() - lastPlayedAt < 5_000L
        if ((LiveLyrics.separate(ctx) || (lockFallback && lockedNow())) && st.current != null && (st.isPlaying || recent)) {
            val res = LiveLyrics.resultFor(ctx, st.current!!)
            val pos = engine.positionMs + AHEAD_MS
            val trio = LiveLyrics.lineAt(res, pos)
            // with word times the words already sung are in bold letters and the rest plain, so the line fills as it is sung
            val cl = LiveLyrics.currentLine(res, pos)
            val sung = if (cl != null && cl.words.isNotEmpty() && LiveLyrics.wordSync(ctx)) LiveLyrics.sungChars(cl, pos) else -1
            // no new line for a while (a long solo, the outro, lyrics that ended): the note goes, and comes back with the next line
            val key = st.current!!.path + "|" + trio?.second
            val nowT = android.os.SystemClock.elapsedRealtime()
            if (key != stillKey) { stillKey = key; stillSince = nowT }
            if (nowT - stillSince > STILL_MS) clearNote() else postNote(st.current!!, trio, sung)
        } else clearNote()
        // on the lock screen the line being sung and the next one are drawn in a small window (see LockLyricsOverlay), set from this
        // tick, so it keeps moving whether or not the screen was drawn; it goes away as soon as the phone is unlocked or the music stops
        val cur = st.current
        // the screen went off: the next unlock starts with the lyrics again (see LockLyricsOverlay.suppress)
        if (!pm.isInteractive) LockLyricsOverlay.suppressed = false
        LockLyricsOverlay.maybeLift()
        // the window comes at least 1.5 s after the lock screen shows (drawn at once it raced the lock screen and stuck)
        val lockedOn = pm.isInteractive && lockedNow()
        val tNow = android.os.SystemClock.elapsedRealtime()
        if (!lockedOn) LockLyricsOverlay.readyAt = 0L else if (LockLyricsOverlay.readyAt == 0L) LockLyricsOverlay.readyAt = tNow + 1500L
        val lockReady = lockedOn && tNow >= LockLyricsOverlay.readyAt
        if (LiveLyrics.lockScreen(ctx) && st.isPlaying && cur != null && lockReady && !LockLyricsOverlay.suppressed) {
            val res = LiveLyrics.resultFor(ctx, cur)
            val pos = engine.positionMs + AHEAD_MS
            val lines = LiveLyrics.lineAt(res, pos)
            val cl = LiveLyrics.currentLine(res, pos)
            // the window is drawn at once (no notification lag): the words are lit at their own time, not the notification's 0.7 s early
            val sung = if (cl != null && cl.words.isNotEmpty() && LiveLyrics.wordSync(ctx)) LiveLyrics.sungChars(cl, engine.positionMs + WORD_AHEAD_MS) else -1
            // a gap between two lines keeps the last one on screen instead of blinking the window out
            if (lines != null && lines.second.isNotBlank()) {
                val more = LiveLyrics.linesFrom(res, pos, LiveLyrics.lockLines(ctx) - 1).drop(1).filter { it.isNotBlank() }
                lockFallback = !LockLyricsOverlay.show(ctx, lines.second, more, sung)
                lockFor = cur.path
            }
            // a new song: the line of the one before is taken off at once instead of staying until the new song's first line is sung
            else if (lockFor != cur.path) { LockLyricsOverlay.hide(ctx); lockFor = null }
        } else { LockLyricsOverlay.hide(ctx); lockFor = null }
        // the status bar: the line word by word where the notification icons are, while the phone is in use
        if (LiveLyrics.statusBar(ctx) && st.isPlaying && cur != null && pm.isInteractive && !lockedNow()) {
            val res = LiveLyrics.resultFor(ctx, cur)
            val pos = engine.positionMs + AHEAD_MS
            val cl = LiveLyrics.currentLine(res, pos)
            val ln = LiveLyrics.lineAt(res, pos)?.second?.takeIf { it.isNotBlank() }
            if (ln != null) {
                val k = if (cl != null && cl.words.isNotEmpty()) LiveLyrics.sungChars(cl, engine.positionMs + WORD_AHEAD_MS) else -1
                StatusLyrics.show(ctx, ln, if (k > 0) ln.take(k) else ln)
            }
        } else StatusLyrics.hide(ctx)
        // the word strip beside the live notification: the words of the line one by one as they are sung, only when the lyrics have word (or syllable) times
        if (LiveLyrics.wordChip(ctx) && st.isPlaying && cur != null && pm.isInteractive && !lockedNow()) {
            val res = LiveLyrics.resultFor(ctx, cur)
            val wp = engine.positionMs + WORD_AHEAD_MS
            val cl = LiveLyrics.currentLine(res, wp)
            val wi = cl?.words?.indexOfLast { it.timeMs <= wp } ?: -1
            when {
                res == null || res.lines.none { it.words.isNotEmpty() } -> WordChipLyrics.hide(ctx)
                cl != null && wi >= 0 -> WordChipLyrics.show(ctx, cl, wi)
                // a line without word times, or the gap before the first word: the last words stay a moment, then the strip goes
                else -> WordChipLyrics.idle(ctx)
            }
        } else WordChipLyrics.hide(ctx)
        var line = if (wanted && st.isPlaying) {
            st.current?.let { LiveLyrics.lineAt(LiveLyrics.resultFor(ctx, it), engine.positionMs + AHEAD_MS) }?.second?.takeIf { it.isNotBlank() }
        } else null
        // the gap between two sung lines left the notification blank for a moment; the last line stays up through it, same song only
        if (line == null && wanted && st.isPlaying && st.current?.path == lastLineTrack) line = lastLineText
        if (line != null) { lastLineText = line; lastLineTrack = st.current?.path }
        else if (st.current?.path != lastLineTrack) { lastLineText = null; lastLineTrack = st.current?.path }
        // the words of the line in the notification are lit as they are sung (when the lyrics have word times): the card is drawn again at each word
        val sungNow = if (line != null && LiveLyrics.notification(ctx) && LiveLyrics.wordSync(ctx) && st.isPlaying) {
            st.current?.let { c0 -> LiveLyrics.currentLine(LiveLyrics.resultFor(ctx, c0), engine.positionMs + AHEAD_MS) }?.takeIf { it.words.isNotEmpty() }?.let { LiveLyrics.sungChars(it, engine.positionMs + AHEAD_MS) } ?: -1
        } else -1
        if (line != LiveLyrics.currentLine || sungNow != LiveLyrics.notifSung) {
            LiveLyrics.currentLine = line
            // the words sung are in bold letters and the rest plain (as in the separate lyrics notification); without word times the whole line is bold
            LiveLyrics.notifLine = if (LiveLyrics.notification(ctx)) line?.let { ln -> LiveLyrics.collapsed(ctx, ln, sungNow) } else null
            LiveLyrics.notifSung = sungNow
            changed()
        }
    }

    /** The notification is drawn a moment after the tick: the lines are taken a little early so they do not trail the voice. */
    private val AHEAD_MS = 700
    /** The windows (lock screen, status bar, word strip) are drawn at once: their words are taken only a little early. */
    private val WORD_AHEAD_MS = 120

    // the last line shown and the song it belongs to, so a gap between lines keeps it instead of blanking the notification out
    private var lastLineText: String? = null
    private var lastLineTrack: String? = null

    private val nm get() = ctx.getSystemService(android.app.NotificationManager::class.java)
    private var noteText: String? = null
    private var lastCheck = 0L
    private var artFor: String? = null
    private var art: android.graphics.Bitmap? = null

    private val pm get() = ctx.getSystemService(android.os.PowerManager::class.java)
    private val km get() = ctx.getSystemService(android.app.KeyguardManager::class.java)
    @Suppress("DEPRECATION")
    private fun lockedNow() = km.isKeyguardLocked || !pm.isInteractive

    private fun postNote(t: Track, trio: Triple<String?, String, String?>?, sungNow: Int = -1) {
        val emph = LiveLyrics.emphasis(ctx)
        // "always bold": the whole line at once, so the card is not drawn again at each word
        val sung = if (emph == "bold") -1 else sungNow
        val body = trio?.second?.takeIf { it.isNotBlank() } ?: return clearNote()
        // the current line in bold letters behind a text-style arrow (no emoji picture), the neighbours plain
        val k = sung.coerceIn(0, trio.second.length)
        // the line with its words: the ones sung are in bold letters, the ones to come plain (without word times the whole line is bold)
        val shownCur = if (sung >= 0) LiveLyrics.bold(trio.second.take(k)) + trio.second.drop(k) else LiveLyrics.bold(trio.second)
        val text = listOfNotNull(trio.first?.takeIf { it.isNotBlank() }, "\u25BA " + shownCur, trio.third?.takeIf { it.isNotBlank() }).joinToString("\n")
        // the same line as before: nothing to do, unless the notification was swiped away (checked every few seconds), then it comes back
        val now = android.os.SystemClock.uptimeMillis()
        // swiped away by the person: it stays away for the rest of this song (it used to come back every few seconds)
        if (dismissedFor == t.path) return
        if (text == noteText && now - lastCheck < 3000) return
        // posted a while ago and no longer there: it was swiped away
        if (noteText != null && now - postedAt > 1500 && nm.activeNotifications.none { it.id == 4106 }) { dismissedFor = t.path; noteText = null; return }
        if (text == noteText) { lastCheck = now; return }
        lastCheck = now; postedAt = now
        noteText = text
        // the whole current line is also set in a real bold style, which covers the letters the Unicode bold cannot (ç ş ğ ı ...) on phones that keep spans
        val bold = android.text.SpannableStringBuilder(text).also { sp ->
            val st = text.indexOf(shownCur).takeIf { it >= 0 }
            val boldLen = if (sung >= 0) LiveLyrics.bold(trio.second.take(k)).length else shownCur.length
            if (st != null && boldLen > 0) sp.setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD), st, st + boldLen, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        // the one-line view: the words sung are bold there too, unless the thin line was chosen
        val collapsedCur = LiveLyrics.collapsed(ctx, trio.second, sung)
        val boldLen2 = when { emph == "thin" -> 0; sung >= 0 -> LiveLyrics.bold(trio.second.take(k)).length; else -> collapsedCur.length }
        val boldLine = android.text.SpannableString(collapsedCur).also { if (boldLen2 > 0) it.setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, boldLen2, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
        // low importance: the lyric line sits in the shade and never pops up over the screen (the channel is new, the old one kept its pop-up setting)
        // default importance but no sound and no vibration: the lyrics sit in the shade opened out (the silent group of the shade folds them to one line); the channel is new, an old one keeps its importance
        if (android.os.Build.VERSION.SDK_INT >= 26 && !channelMade) { channelMade = true; listOf("pulse_lyrics", "pulse_lyrics2", "pulse_lyrics3", "pulse_lyrics4").forEach { nm.deleteNotificationChannel(it) } }
        if (android.os.Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel("pulse_lyrics5", tr("Lyrics", "Sözler"), android.app.NotificationManager.IMPORTANCE_DEFAULT).apply { setSound(null, null); enableVibration(false) }) else Unit
        val open = android.app.PendingIntent.getActivity(ctx, 4106, android.content.Intent().setClassName(ctx, "com.umutk.pulse.ExtraToolActivity").putExtra("route", "music").putExtra("notif_open", "lyrics").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK), android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
        // the album cover beside the text, read once per song (this runs on the lyrics tick, not on the main thread)
        // an online song shows its real cover (the one the player shows), never a drawn one; a cover not there yet is asked for again on the next line
        if (artFor != t.path || art == null) {
            art = runCatching {
                val online = com.umutk.pulse.extras.music.OnlineArt.isOnline(t.path)
                ((if (online) com.umutk.pulse.extras.music.OnlineArt.load(ctx, t.path) else null)
                    ?: com.umutk.pulse.extras.music.trackArtLocal(ctx, t) ?: com.umutk.pulse.extras.music.trackArt(ctx, t))?.asAndroidBitmap()
            }.getOrNull()
            artFor = t.path
        }
        nm.notify(4106, androidx.core.app.NotificationCompat.Builder(ctx, "pulse_lyrics5").setSmallIcon(com.umutk.pulse.R.drawable.ic_notif_music).setLargeIcon(art)
            .setContentTitle(LiveLyrics.titled(ctx, com.umutk.pulse.extras.music.shownTitle(t.title ?: t.path.substringAfterLast('/')))).setContentText(boldLine).setStyle(androidx.core.app.NotificationCompat.BigTextStyle().bigText(bold))
            .setOngoing(true).setOnlyAlertOnce(true).setSilent(true).setPriority(androidx.core.app.NotificationCompat.PRIORITY_DEFAULT)
            // on the lock screen a tap cannot open Pulse (it would ask for the unlock and the screen locks again), so the line has no tap target there
            .setContentIntent(if (lockedNow()) null else open).setCategory(androidx.core.app.NotificationCompat.CATEGORY_TRANSPORT)
            // public: the lock screen shows the lines, not only "notification hidden"
            .setVisibility(if (LiveLyrics.lockScreen(ctx)) androidx.core.app.NotificationCompat.VISIBILITY_PUBLIC else androidx.core.app.NotificationCompat.VISIBILITY_PRIVATE).build())
    }

    /** The song whose lyrics notification was swiped away (it is not put back until the next song). */
    private var dismissedFor: String? = null
    private var channelMade = false
    private var postedAt = 0L

    private fun clearNote() { if (noteText != null) { noteText = null; nm.cancel(4106) } }

    fun stop() {
        clearNote()
        runCatching { ctx.unregisterReceiver(screenRx) }
        scope.cancel()
        LockLyricsOverlay.hide(ctx); StatusLyrics.hide(ctx)
        MiniLyrics.stop(ctx)
        LiveLyrics.notifLine = null
        LiveLyrics.currentLine = null
        lastLineText = null; lastLineTrack = null
    }
}

/** The live lyrics in the music settings: one row that opens the page with all the options. */
@Composable
fun LiveLyricsSettingsSection() {
    var page by remember { mutableStateOf(false) }
    if (page) LiveLyricsPage { page = false }
    else SettingsSection(tr("Live lyrics", "Canlı sözler")) {
        Row(Modifier.fillMaxWidth().clickable { page = true }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Lyrics: player, notification, lock screen, floating window", "Sözler: oynatıcı, bildirim, kilit ekranı, yüzen pencere"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
            com.umutk.pulse.PIcon("chevron", T.sub, 20.dp)
        }
    }
}

/** Every lyrics setting on one page, as the music settings' own Lyrics category (no back row of its own: the category has one). */
@Composable
fun LyricsSettingsPage() = LiveLyricsPage(header = false) {}

/** Every lyrics option, on one page: the preview, the lyrics in the player, where else they show, the look and the lyric files. */
@Composable
private fun LiveLyricsPage(header: Boolean = true, onBack: () -> Unit) {
    val c = LocalContext.current
    var player by remember { mutableStateOf(LiveLyrics.player(c)) }
    var floating by remember { mutableStateOf(LiveLyrics.floating(c)) }
    var sbar by remember { mutableStateOf(LiveLyrics.statusBar(c)) }
    var chipOn by remember { mutableStateOf(LiveLyrics.wordChip(c)) }
    var chipX by remember { mutableStateOf(LiveLyrics.wordChipX(c)) }
    var notif by remember { mutableStateOf(LiveLyrics.notification(c)) }
    var lock by remember { mutableStateOf(LiveLyrics.lockScreen(c)) }
    var spread by remember { mutableStateOf(LiveLyrics.spreadPlain(c)) }
    var autoPick by remember { mutableStateOf(Lyrics.autoPick(c)) }
    var netease by remember { mutableStateOf(Lyrics.netease(c)) }
    var wordSync by remember { mutableStateOf(LiveLyrics.wordSync(c)) }
    var minL by remember { mutableStateOf(LiveLyrics.minLines(c)) }
    var lockFont by remember { mutableStateOf(LiveLyrics.lockFont(c)) }
    var lockLines by remember { mutableStateOf(LiveLyrics.lockLines(c)) }
    var lockAnim by remember { mutableStateOf(LiveLyrics.lockAnim(c)) }
    var emph by remember { mutableStateOf(LiveLyrics.emphasis(c)) }
    // where the lock screen window starts (the preview and the slider share it)
    var top by remember { mutableStateOf(LiveLyrics.lockTop(c)) }
    var sep by remember { mutableStateOf(LiveLyrics.separate(c)) }
    var autoAll by remember { mutableStateOf(LyricsAuto.on(c)) }
    var consec by remember { mutableStateOf(LyricsShare.consecutive(c)) }
    var st by remember { mutableStateOf(LyricsAuto.status(c)) }
    var wordPass by remember { mutableStateOf(LyricsAuto.wordPassOn(c)) }
    var wst by remember { mutableStateOf(LyricsAuto.wordStatus(c)) }
    com.umutk.pulse.LaunchedVisible(wordPass) { while (true) { wst = LyricsAuto.wordStatus(c); kotlinx.coroutines.delay(2000) } }
    com.umutk.pulse.LaunchedVisible(autoAll) { while (true) { st = LyricsAuto.status(c); kotlinx.coroutines.delay(2000) } }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (header) Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clickable { onBack() }, contentAlignment = Alignment.Center) { com.umutk.pulse.PIcon("back", T.text, 22.dp) }
            Text(tr("Lyrics", "Sözler"), color = T.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        // the preview: the lines on pure black, as the lock screen shows them
        LockScreenMock(emph, top)
        // the lyrics in the music player (these used to be spread over Look and Feel and Audio)
        SettingsSection(tr("In the player", "Oynatıcıda"), startOpen = true) {
            var full by remember { mutableStateOf(com.umutk.pulse.extras.music.MusicSettings.lyricsFull(c)) }
            var size by remember { mutableStateOf(com.umutk.pulse.extras.music.MusicSettings.lyricsFont(c)) }
            var ai by remember { mutableStateOf(com.umutk.pulse.extras.music.MusicSettings.aiLyrics(c)) }
            SwitchRow(tr("Full screen lyrics", "Tam ekran sözler"), full) { full = it; com.umutk.pulse.extras.music.MusicSettings.setLyricsFull(c, it) }
            Text(tr("Lyrics size in the player", "Oynatıcıdaki söz boyutu") + "  $size", color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            com.umutk.pulse.PSlider((size - 12) / 18f, { size = (12 + it * 18).toInt().coerceIn(12, 30); com.umutk.pulse.extras.music.MusicSettings.setLyricsFont(c, size) }, 0f..1f, onDone = {})
            SwitchRow(tr("AI lyrics for songs without lyrics (Pulse AI, on the phone)", "Sözü olmayan şarkılara yapay zekâ ile söz (Pulse AI, telefonda)"), ai) { ai = it; com.umutk.pulse.extras.music.MusicSettings.setAiLyrics(c, it) }
        }
        SettingsSection(tr("Where", "Nerede"), startOpen = true) {
            SwitchRow(tr("Show in player", "Oynatıcıda göster"), player) { player = it; LiveLyrics.set(c, "player", it) }
            SwitchRow(tr("Show in notification (experimental)", "Bildirimde göster (deneysel)"), notif) { notif = it; LiveLyrics.set(c, "notification", it) }
            SwitchRow(tr("Show lyrics on the lock screen (experimental)", "Sözleri kilit ekranında göster (deneysel)"), lock) {
                lock = it; LiveLyrics.set(c, "lock_screen", it)
                // the lyrics are a small window: the accessibility layer (Cover) or the overlay permission has to be there for it
                if (it && com.umutk.pulse.features.CoverAccessibilityService.instance == null && !com.umutk.pulse.Compat.canOverlay(c))
                    runCatching { c.startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:${c.packageName}")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
            if (lock) {
                Text(tr("Text size", "Yazı boyutu"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PChip(lockFont == 0, tr("Like the player", "Oynatıcı gibi")) { lockFont = 0; LiveLyrics.setLockFont(c, 0) }
                    listOf(16, 20, 24, 28, 32, 38).forEach { n -> PChip(lockFont == n, "$n") { lockFont = n; LiveLyrics.setLockFont(c, n) } }
                }
                Text(tr("Least lines to show", "Gösterilecek en az satır"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3).forEach { n -> PChip(minL == n, "$n") { minL = n; LiveLyrics.setMinLines(c, n) } }
                }
                Text(tr("Lines on the lock screen", "Kilit ekranında satır"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..5).forEach { n -> PChip(lockLines == n, "$n") { lockLines = n; LiveLyrics.setLockLines(c, n) } }
                }
                Text(tr("New line", "Yeni satır"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("up" to tr("Move up", "Yukarı kay"), "fade" to tr("Fade", "Soldur"), "zoom" to tr("Zoom", "Yakınlaş"), "none" to tr("None", "Yok")).forEach { (k, n) ->
                        PChip(lockAnim == k, n) { lockAnim = k; LiveLyrics.setLockAnim(c, k) }
                    }
                }
                // two places to start from, then a slider to move the window the rest of the way
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PChip(kotlin.math.abs(top - LiveLyrics.LOCK_UNDER_DATE) < .01f, tr("Under the date", "Tarih altı")) { top = LiveLyrics.LOCK_UNDER_DATE; LiveLyrics.setLockTop(c, top) }
                    PChip(kotlin.math.abs(top - LiveLyrics.LOCK_ABOVE_BOTTOM) < .01f, tr("Above the bottom line", "Alt satırın üstü")) { top = LiveLyrics.LOCK_ABOVE_BOTTOM; LiveLyrics.setLockTop(c, top) }
                }
                Text(tr("Position", "Konum"), color = T.sub, fontSize = 12.sp)
                com.umutk.pulse.PSlider(top, { top = it; LiveLyrics.setLockTop(c, it) }, 0.10f..0.90f, onDone = {})
            }
            SwitchRow(tr("Time plain lyrics by the song's length (experimental)", "Zamansız sözleri şarkı süresine göre zamanla (deneysel)"), spread) { spread = it; LiveLyrics.set(c, "spread_plain", it) }
            SwitchRow(tr("Take the first lyrics found", "Bulunan ilk sözleri otomatik seç"), autoPick) { autoPick = it; Lyrics.setAutoPick(c, it) }
            SwitchRow(tr("Word by word lyrics", "Kelime kelime sözler"), wordSync) { wordSync = it; LiveLyrics.set(c, "word_sync", it) }
            if (wordSync) { var wa by remember { mutableStateOf(LiveLyrics.wordAuto(c)) }; SwitchRow(tr("Word by word for every song (estimated)", "Her şarkıda kelime kelime (tahmini)"), wa) { wa = it; LiveLyrics.set(c, "word_auto", it); Lyrics.changed() } }
            SwitchRow(tr("Extra source: NetEase (word times, more songs)", "Ek kaynak: NetEase (kelime zamanları, daha çok şarkı)"), netease) { netease = it; Lyrics.setNetease(c, it) }
            run { var mx by remember { mutableStateOf(MusixWeb.on(c)) }; SwitchRow(tr("Extra source: Musixmatch (when no other has the song)", "Ek kaynak: Musixmatch (başka yerde yoksa)"), mx) { mx = it; MusixWeb.setOn(c, it) } }
            SwitchRow(tr("Show floating", "Yüzen pencerede göster"), floating) {
                floating = it; LiveLyrics.set(c, "floating", it)
                if (it) MiniLyrics.start(c) else MiniLyrics.stop(c)
            }
            SwitchRow(tr("In the status bar, word by word", "Durum çubuğunda, kelime kelime"), sbar) { sbar = it; LiveLyrics.set(c, "status_bar", it) }
            SwitchRow(tr("Beside the live notification, one word at a time", "Canlı bildirimin yanında, kelime kelime"), chipOn) {
                chipOn = it; LiveLyrics.set(c, "word_chip", it)
                if (!it) WordChipLyrics.hide(c)
                else if (com.umutk.pulse.features.CoverAccessibilityService.instance == null && !com.umutk.pulse.Compat.canOverlay(c))
                    runCatching { c.startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:${c.packageName}")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
            if (chipOn) {
                Text(tr("Position", "Konum"), color = T.sub, fontSize = 12.sp)
                com.umutk.pulse.PSlider(chipX, { chipX = it; LiveLyrics.setWordChipX(c, it); WordChipLyrics.place(c) }, 0f..0.7f, onDone = {})
            }
            Text(tr("Always-on display: needs the LSPosed module, not in this build yet", "Ambiyans ekranı: LSPosed modülü gerekir, bu sürümde yok"), color = T.sub, fontSize = 12.sp)
        }
        SettingsSection(tr("Look", "Görünüm"), startOpen = true) {
            Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("word" to tr("Bold word by word", "Kelime kelime kalın"), "underline" to tr("Underlined title", "Başlık altı çizili"), "thin" to tr("Thin line, bold when open", "İnce satır, açılınca kalın"), "bold" to tr("Always bold", "Hep kalın")).forEach { (k, n) ->
                    com.umutk.pulse.PChip(emph == k, n) { emph = k; LiveLyrics.setEmphasis(c, k); com.umutk.pulse.extras.music.MusicPlaybackService.relayout() }
                }
            }
            SwitchRow(tr("Separate lyrics notification", "Ayrı söz bildirimi"), sep) { sep = it; LiveLyrics.set(c, "separate", it) }
        }
        SettingsSection(tr("Files and sharing", "Dosyalar ve paylaşım"), startOpen = true) {
            SwitchRow(tr("Find lyrics for the whole library in the background", "Tüm kütüphane için sözleri arka planda bul"), autoAll) { autoAll = it; LyricsAuto.setOn(c, it) }
            if (st.second > 0) Text(tr("${st.first} of ${st.second} songs looked at, ${st.third} with lyrics", "${st.second} şarkıdan ${st.first} tanesine bakıldı, ${st.third} tanesinin sözü var"), color = T.sub, fontSize = 12.sp)
            com.umutk.pulse.PButton(tr("Search now", "Şimdi ara"), compact = true) { LyricsAuto.runNow(c); autoAll = true }
            SwitchRow(tr("Give the lyrics on the phone their word times (once, in the background)", "Telefondaki sözlere kelime zamanı ekle (bir kez, arka planda)"), wordPass) { wordPass = it; LyricsAuto.setWordPassOn(c, it) }
            if (wst.second > 0) Text(tr("${wst.first} of ${wst.second} songs looked at, ${wst.third} got word times", "${wst.second} şarkıdan ${wst.first} tanesine bakıldı, ${wst.third} tanesi kelime zamanı aldı"), color = T.sub, fontSize = 12.sp)
            com.umutk.pulse.PButton(tr("Add word times now", "Kelime zamanlarını şimdi ekle"), compact = true) { LyricsAuto.runWordPassNow(c); wordPass = true }
            SwitchRow(tr("Share: only lines that follow each other", "Paylaşım: yalnız ardışık satırlar"), consec) { consec = it; LyricsShare.setConsecutive(c, it) }
        }
    }
}

/**
 * The lock screen as a phone, on pure black: the clock and the date at the top, the lyric window where the slider puts it
 * (it moves with the slider), and the lock screen's star line and media bar at the bottom for reference.
 */
@Composable
fun LockScreenMock(emphasis: String, top: Float) {
    val now = remember { java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date()) }
    val day = remember { java.text.SimpleDateFormat("EEE, MMMM d", java.util.Locale.getDefault()).format(java.util.Date()) }
    val current = if (emphasis == "thin") FontWeight.Normal else FontWeight.Bold
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        BoxWithConstraints(Modifier.size(170.dp, 340.dp).clip(RoundedCornerShape(26.dp)).background(Color.Black).border(2.dp, Color(0xFF2E2E2E), RoundedCornerShape(26.dp))) {
            Column(Modifier.fillMaxWidth().padding(top = 26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(now, color = Color(0xFFB0B0B0), fontSize = 40.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp, maxLines = 1)
                Text(day, color = Color(0xFF9A9A9A), fontSize = 10.sp, maxLines = 1)
            }
            // the lyric window: its top edge at the place the slider sets
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp).offset(y = maxHeight * top)
                    .clip(RoundedCornerShape(12.dp)).background(Color(0x73000000)).padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("\u25BA  " + tr("The line now playing", "Şu an çalan satır"), color = Color.White, fontSize = 13.sp, fontWeight = current, textAlign = TextAlign.Center)
                Text(tr("The line after", "Sonraki satır"), color = Color(0x88FFFFFF), fontSize = 10.sp, textAlign = TextAlign.Center)
            }
            Text("\u2727 \u00B7 \u2727", color = Color(0x66FFFFFF), fontSize = 10.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 44.dp))
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp).size(136.dp, 22.dp).clip(CircleShape).background(Color(0x40FFFFFF)))
        }
    }
}

