package com.umutk.pulse

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.provider.Telephony
import android.telephony.SmsManager
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.umutk.pulse.extras.messages.MsgCore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SmsThread(val id: Long, val address: String, val name: String?, val snippet: String, val date: Long, var unread: Int = 0, var count: Int = 0)

/** A bank, a shop, a code sender: letters in the address or a short number (6 digits or fewer), and no contact name. */
internal fun SmsThread.isBusiness(): Boolean = name.isNullOrBlank() && address.isNotEmpty() && (address.any { it.isLetter() } || address.count { it.isDigit() } in 1..6)
class SmsMsg(val body: String, val sent: Boolean, val date: Long, val images: List<Uri> = emptyList(), val mms: Boolean = false)

/** Messages' own preferences (pins, blocks, toggles). Never Cfg/Opt. */
object MsgPrefs {
    private const val FILE = "pulse_messages"
    private fun p(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    fun pinned(c: Context): Set<String> = p(c).getStringSet("pinned", null).orEmpty().toSet()
    /** When the conversation with this address was last opened: its messages up to this time are read. Kept here because the phone
     *  only lets the default SMS app mark messages read. */
    fun readUpTo(c: Context, addr: String): Long = p(c).getLong("read_$addr", 0L)
    fun setReadUpTo(c: Context, addr: String, t: Long) { p(c).edit().putLong("read_$addr", t).apply() }
    fun blocked(c: Context): Set<String> = p(c).getStringSet("blocked", null).orEmpty().toSet()
    /** Numbers that look like spam: never blocked on their own, the person confirms each one. */
    fun suspects(c: Context): Set<String> = p(c).getStringSet("suspects", null).orEmpty().toSet()
    fun setSuspects(c: Context, s: Set<String>) { p(c).edit().putStringSet("suspects", s.toSet()).apply() }
    fun setPinned(c: Context, s: Set<String>) { p(c).edit().putStringSet("pinned", s.toSet()).apply() }
    fun setBlocked(c: Context, s: Set<String>) { p(c).edit().putStringSet("blocked", s.toSet()).apply() }
    fun archived(c: Context): Set<String> = p(c).getStringSet("archived", null).orEmpty().toSet()
    fun setArchived(c: Context, s: Set<String>) { p(c).edit().putStringSet("archived", s.toSet()).apply() }
    fun names(c: Context) = p(c).getBoolean("names", true)
    fun setNames(c: Context, v: Boolean) { p(c).edit().putBoolean("names", v).apply() }
    /** Notifications of Pulse's own for incoming messages (also when another app is the default SMS app). */
    fun notify(c: Context) = p(c).getBoolean("notify", true)
    fun setNotify(c: Context, v: Boolean) { p(c).edit().putBoolean("notify", v).apply() }
    /** The message text in the notification (off: only "New message"). */
    fun showText(c: Context) = p(c).getBoolean("showText", true)
    fun setShowText(c: Context, v: Boolean) { p(c).edit().putBoolean("showText", v).apply() }
    /** A verification code in a message is copied to the clipboard at once. */
    fun autoCopy(c: Context) = p(c).getBoolean("autoCopy", true)
    fun setAutoCopy(c: Context, v: Boolean) { p(c).edit().putBoolean("autoCopy", v).apply() }
    /** A conversation notification can open as a chat bubble. */
    fun bubbles(c: Context) = p(c).getBoolean("bubbles", true)
    fun setBubbles(c: Context, v: Boolean) { p(c).edit().putBoolean("bubbles", v).apply() }
    /** A tap on a conversation opens it as its own chat bubble (Android 11+) instead of in the list. */
    fun openAsBubble(c: Context) = p(c).getBoolean("openAsBubble", false)
    fun setOpenAsBubble(c: Context, v: Boolean) { p(c).edit().putBoolean("openAsBubble", v).apply() }
    fun sound(c: Context) = p(c).getBoolean("sound", true)
    fun setSound(c: Context, v: Boolean) { p(c).edit().putBoolean("sound", v).apply() }
    fun vibrate(c: Context) = p(c).getBoolean("vibrate", true)
    fun setVibrate(c: Context, v: Boolean) { p(c).edit().putBoolean("vibrate", v).apply() }
    /** Text added to the end of every message sent from here (empty: none). */
    fun signature(c: Context) = p(c).getString("signature", "") ?: ""
    fun setSignature(c: Context, v: String) { p(c).edit().putString("signature", v).apply() }
    /** Unwanted (advertising, gambling, loan...) messages from numbers that are not in the contacts are blocked on their own. */
    fun spamBlock(c: Context) = p(c).getBoolean("spamBlock", true)
    fun setSpamBlock(c: Context, v: Boolean) { p(c).edit().putBoolean("spamBlock", v).apply() }
    /** Seconds a message waits before it goes out, so it can still be taken back (0: at once). */
    fun sendDelay(c: Context) = p(c).getInt("sendDelay", 0)
    fun setSendDelay(c: Context, v: Int) { p(c).edit().putInt("sendDelay", v).apply() }
    /** Conversations (by number) whose messages make no notification. */
    fun muted(c: Context): Set<String> = p(c).getStringSet("muted", null).orEmpty().toSet()
    fun setMuted(c: Context, s: Set<String>) { p(c).edit().putStringSet("muted", s.toSet()).apply() }
    fun unreadFirst(c: Context) = p(c).getBoolean("unreadFirst", false)
    fun setUnreadFirst(c: Context, v: Boolean) { p(c).edit().putBoolean("unreadFirst", v).apply() }
    /** Business and short-number senders in a tab of their own, apart from people (on by default). */
    fun splitBusiness(c: Context) = p(c).getBoolean("splitBiz", true)
    fun setSplitBusiness(c: Context, v: Boolean) { p(c).edit().putBoolean("splitBiz", v).apply() }
    /** The three people written with most stay on top (on by default). */
    fun topThree(c: Context) = p(c).getBoolean("top3", true)
    fun setTopThree(c: Context, v: Boolean) { p(c).edit().putBoolean("top3", v).apply() }
    private fun chatKey(address: String?, key: String) =
        if (address.isNullOrBlank()) key else "chat_${Uri.encode(address)}_$key"
    fun globalBubbleColor(c: Context, sent: Boolean, address: String? = null): Int {
        val prefs = p(c)
        val key = chatKey(address, if (sent) "bubble_out" else "bubble_in")
        return prefs.getInt(key, prefs.getInt(if (sent) "bubble_out" else "bubble_in", DEFAULT_MESSAGE_BUBBLE))
    }
    fun themeId(c: Context, address: String? = null) =
        p(c).getInt(chatKey(address, "chat_theme"), p(c).getInt("chat_theme", -1))
    fun chatBackground(c: Context, address: String? = null): Int? {
        val prefs = p(c)
        val key = chatKey(address, "chat_background")
        return if (prefs.contains(key)) prefs.getInt(key, 0) else if (address != null) chatBackground(c) else null
    }
    fun chatWallpaper(c: Context, address: String? = null): String? =
        p(c).getString(chatKey(address, "chat_wallpaper"), if (address != null) p(c).getString("chat_wallpaper", null) else null)
    fun setChatWallpaper(c: Context, uri: String?, address: String? = null) {
        p(c).edit().apply {
            val key = chatKey(address, "chat_wallpaper")
            if (uri == null) remove(key) else putString(key, uri)
        }.apply()
    }
    fun chatAccent(c: Context, address: String? = null) =
        p(c).getInt(chatKey(address, "chat_accent"), p(c).getInt("chat_accent", 0xFF8C6EFF.toInt()))
    fun chatPattern(c: Context, address: String? = null) =
        p(c).getString(chatKey(address, "chat_pattern"), p(c).getString("chat_pattern", "none")) ?: "none"
    fun chatAnimated(c: Context, address: String? = null) =
        p(c).getBoolean(chatKey(address, "chat_animated"), p(c).getBoolean("chat_animated", true))
    fun setThemeId(c: Context, id: Int, address: String? = null) {
        p(c).edit().putInt(chatKey(address, "chat_theme"), id).apply()
    }
    fun setChatBackground(c: Context, color: Int?, address: String? = null) {
        p(c).edit().apply {
            val key = chatKey(address, "chat_background")
            if (color == null) remove(key) else putInt(key, color)
        }.apply()
    }
    fun setChatAccent(c: Context, color: Int, address: String? = null) { p(c).edit().putInt(chatKey(address, "chat_accent"), color).apply() }
    fun setChatPattern(c: Context, pattern: String, address: String? = null) { p(c).edit().putString(chatKey(address, "chat_pattern"), pattern).apply() }
    fun setChatAnimated(c: Context, animated: Boolean, address: String? = null) { p(c).edit().putBoolean(chatKey(address, "chat_animated"), animated).apply() }
    fun hasBubbleOverride(c: Context, address: String, sent: Boolean): Boolean =
        address.isNotBlank() && p(c).contains(bubbleKey(address, sent))
    fun bubbleColor(c: Context, address: String, sent: Boolean): Int {
        val prefs = p(c)
        val global = globalBubbleColor(c, sent)
        if (address.isBlank()) return global
        return prefs.getInt(bubbleKey(address, sent), global)
    }
    fun setGlobalBubbleColor(c: Context, sent: Boolean, color: Int, address: String? = null) {
        p(c).edit().putInt(chatKey(address, if (sent) "bubble_out" else "bubble_in"), color).apply()
    }
    fun setBubbleColor(c: Context, address: String, sent: Boolean, color: Int?) {
        if (address.isBlank()) return
        p(c).edit().apply {
            if (color == null) remove(bubbleKey(address, sent)) else putInt(bubbleKey(address, sent), color)
        }.apply()
    }
    private fun bubbleKey(address: String, sent: Boolean) =
        "bubble_${if (sent) "out" else "in"}_${Uri.encode(address)}"
}

private const val DEFAULT_MESSAGE_BUBBLE = 0xCC17191C.toInt()
private val MESSAGE_BUBBLE_COLORS = listOf(
    DEFAULT_MESSAGE_BUBBLE, 0xCC30343B.toInt(), 0xCC193344.toInt(),
    0xCC20382B.toInt(), 0xCC3B2638.toInt(), 0xCC493021.toInt(),
)

private val MESSAGE_PERMS = buildList {
    add(Manifest.permission.READ_SMS); add(Manifest.permission.SEND_SMS); add(Manifest.permission.RECEIVE_SMS); add(Manifest.permission.READ_CONTACTS)
    if (android.os.Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
}.toTypedArray()
private fun granted(c: Context, perm: String) = ContextCompat.checkSelfPermission(c, perm) == PackageManager.PERMISSION_GRANTED
/** Reading and sending need READ_SMS and SEND_SMS; RECEIVE_SMS is not required to show the list. */
fun hasSmsPermissions(c: Context) = granted(c, Manifest.permission.READ_SMS) && granted(c, Manifest.permission.SEND_SMS)
fun hasContactPermission(c: Context) = granted(c, Manifest.permission.READ_CONTACTS)

@Suppress("DEPRECATION")
private fun smsManager(c: Context): SmsManager = if (android.os.Build.VERSION.SDK_INT >= 31) c.getSystemService(SmsManager::class.java) else SmsManager.getDefault()

/** One row per thread (the newest message of each), newest first. Unread counts come from the same pass. */
fun loadSmsThreads(c: Context, withNames: Boolean): List<SmsThread> {
    val out = LinkedHashMap<Long, SmsThread>()
    val unread = HashMap<Long, Int>()
    val counts = HashMap<Long, Int>()
    val names = HashMap<String, String?>()
    val readTo = HashMap<String, Long>()
    val canNames = withNames && hasContactPermission(c)
    c.contentResolver.query(Telephony.Sms.CONTENT_URI,
        arrayOf(Telephony.Sms.THREAD_ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms.READ, Telephony.Sms.TYPE),
        null, null, "${Telephony.Sms.DATE} DESC")?.use { cur ->
        while (cur.moveToNext()) {
            val tid = cur.getLong(0)
            val addr = cur.getString(1).orEmpty()
            // a message is unread when the phone says so and it is newer than the last time Pulse opened its conversation
            val upTo = readTo.getOrPut(addr) { MsgPrefs.readUpTo(c, addr) }
            if (cur.getInt(4) == 0 && cur.getInt(5) == Telephony.Sms.MESSAGE_TYPE_INBOX && cur.getLong(3) > upTo) unread[tid] = (unread[tid] ?: 0) + 1
            counts[tid] = (counts[tid] ?: 0) + 1
            if (tid in out) continue
            val name = if (canNames && addr.isNotEmpty()) names.getOrPut(addr) { contactName(c, addr) } else null
            out[tid] = SmsThread(tid, addr, name, cur.getString(2).orEmpty(), cur.getLong(3))
        }
    }
    // a picture message can be the newest of a thread
    for (m in MsgCore.newestMms(c)) {
        val old = out[m.id]
        if (old == null || m.date > old.date) {
            val addr = old?.address?.ifEmpty { null } ?: m.address
            val name = old?.name ?: if (canNames && addr.isNotEmpty()) names.getOrPut(addr) { contactName(c, addr) } else null
            out[m.id] = SmsThread(m.id, addr, name, m.snippet, m.date)
        }
    }
    // the texts Pulse keeps itself: a thread with a newer sent text moves to the top, and a new conversation is listed
    for ((addr, body, date) in Outbox.latestPerAddress(c)) {
        val old = out.values.firstOrNull { it.address == addr }
        if (old == null) {
            val id = -2L - (addr.hashCode().toLong() and 0x7fffffffL)
            out[id] = SmsThread(id, addr, if (canNames) names.getOrPut(addr) { contactName(c, addr) } else null, body, date)
        } else if (date > old.date) out[old.id] = SmsThread(old.id, old.address, old.name, body, date)
    }
    out.values.forEach { it.unread = unread[it.id] ?: 0; it.count = counts[it.id] ?: 0 }
    return out.values.sortedByDescending { it.date }
}

internal fun contactName(c: Context, address: String): String? = runCatching {
    c.contentResolver.query(Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(address)),
        arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
}.getOrNull()

/** The messages of one thread (by thread id, or by address for a new conversation), oldest first. */
fun loadSmsThread(c: Context, tid: Long, address: String): List<SmsMsg> {
    val out = mutableListOf<SmsMsg>()
    val byThread = tid >= 0
    c.contentResolver.query(Telephony.Sms.CONTENT_URI, arrayOf(Telephony.Sms.BODY, Telephony.Sms.TYPE, Telephony.Sms.DATE),
        if (byThread) "${Telephony.Sms.THREAD_ID} = ?" else "${Telephony.Sms.ADDRESS} = ?",
        arrayOf(if (byThread) tid.toString() else address), "${Telephony.Sms.DATE} ASC")?.use { cur ->
        while (cur.moveToNext()) out += SmsMsg(cur.getString(0).orEmpty(), cur.getInt(1) != Telephony.Sms.MESSAGE_TYPE_INBOX, cur.getLong(2))
    }
    if (byThread) out += MsgCore.loadMms(c, tid)
    out += Outbox.of(c, address)
    out.sortBy { it.date }
    return out
}

/** Deletes every text of the given conversations (the system stores them, so only the default SMS app may). False when refused. */
fun deleteThreads(c: Context, addrs: Set<String>): Boolean = runCatching {
    addrs.forEach { a ->
        c.contentResolver.delete(Telephony.Sms.CONTENT_URI, "${Telephony.Sms.ADDRESS} = ?", arrayOf(a))
        Outbox.forget(c, a)
    }
    true
}.getOrDefault(false)

/** Sends through the system SMS stack. Every part reports back to [com.umutk.pulse.extras.messages.MsgSentReceiver]: the message is kept
 *  (as Pulse's own sent message when Pulse is the default SMS app) only once the radio has really sent it, and a refusal is shown then.
 *  False when the send is refused at once. */
fun sendSms(c: Context, to: String, body: String): Boolean {
    // the text shows in its thread at once; the report removes it again when the radio refuses it
    val key = Outbox.add(c, to, body)
    // a sent text that comes back in (a text to the user's own number) makes no notification
    com.umutk.pulse.extras.messages.MsgNotifier.noteSent(to, body)
    val ok = runCatching {
        val sm = smsManager(c)
        val parts = sm.divideMessage(body)
        val base = (System.currentTimeMillis() and 0x7fffffffL).toInt()
        val sent = parts.indices.map { i ->
            val report = Intent(com.umutk.pulse.extras.messages.MsgSentReceiver.ACTION)
                .setClass(c, com.umutk.pulse.extras.messages.MsgSentReceiver::class.java)
                .putExtra("address", to).putExtra("body", body).putExtra("key", key).putExtra("last", i == parts.lastIndex)
            android.app.PendingIntent.getBroadcast(c, base + i, report, android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
        }
        sm.sendMultipartTextMessage(to, null, parts, ArrayList(sent), null)
        true
    }.getOrDefault(false)
    if (!ok) Outbox.remove(c, key)
    return ok
}

/** Sent texts Pulse keeps itself: the system does not write a sent text when another app is the default SMS app, so the thread would show nothing. */
object Outbox {
    private const val SEP = '\u0001'
    private fun sp(c: Context) = c.getSharedPreferences("msg_outbox", Context.MODE_PRIVATE)
    private fun rows(c: Context): Set<String> = sp(c).getStringSet("rows", emptySet()).orEmpty()
    private fun save(c: Context, r: Set<String>) { sp(c).edit().putStringSet("rows", r).apply() }
    private fun timeOf(row: String) = row.substringBefore(SEP).toLongOrNull() ?: 0L

    /** Adds a text, keeps the newest 500; returns its key, which [remove] takes. */
    fun add(c: Context, address: String, body: String): Long {
        val now = System.currentTimeMillis()
        save(c, (rows(c).sortedBy { timeOf(it) }.takeLast(499) + "$now$SEP$address$SEP$body").toSet())
        return now
    }
    fun remove(c: Context, key: Long) { save(c, rows(c).filterNot { timeOf(it) == key }.toSet()) }
    fun forget(c: Context, address: String) { save(c, rows(c).filterNot { it.split(SEP, limit = 3).getOrNull(1) == address }.toSet()) }
    /** The newest outbox text of each address: (address, body, time). */
    fun latestPerAddress(c: Context): List<Triple<String, String, Long>> = rows(c).mapNotNull { r ->
        val p = r.split(SEP, limit = 3)
        if (p.size < 3) null else Triple(p[1], p[2], timeOf(r))
    }.groupBy { it.first }.map { (_, v) -> v.maxBy { it.third } }
    fun of(c: Context, address: String): List<SmsMsg> = rows(c).mapNotNull { r ->
        val p = r.split(SEP, limit = 3)
        if (p.size < 3 || p[1] != address) null else SmsMsg(p[2], true, timeOf(r))
    }
}

/** Sends the file at [uri] (with [text] as its text) as MMS. The library builds the MMS PDU; the system MMS stack sends it.
 *  shortcut: the whole file is read into memory, and most carriers refuse MMS above about 300 KB. False when refused. */
fun sendMms(c: Context, to: String, text: String, threadId: Long, uri: Uri): Boolean = runCatching {
    val bytes = c.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching false
    val mime = c.contentResolver.getType(uri) ?: "application/octet-stream"
    val name = uri.lastPathSegment?.substringAfterLast('/') ?: "attachment"
    val msg = com.klinker.android.send_message.Message(text, to)
    msg.addMedia(bytes, mime, name)
    val settings = com.klinker.android.send_message.Settings().apply { setUseSystemSending(true) }
    com.klinker.android.send_message.Transaction(c, settings)
        .sendNewMessage(msg, threadId.takeIf { it >= 0 } ?: com.klinker.android.send_message.Transaction.NO_THREAD_ID)
    true
}.getOrDefault(false)

internal fun timeOf(ms: Long) = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(ms))
internal fun dayKey(ms: Long) = java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(ms))
internal fun sameDay(a: Long, b: Long) = dayKey(a) == dayKey(b)
internal fun dayLabel(ms: Long) = if (DateUtils.isToday(ms)) tr("Today", "Bugün") else dayKey(ms)
internal fun shortStamp(ms: Long) = if (DateUtils.isToday(ms)) timeOf(ms) else dayKey(ms)

internal fun copyText(ctx: Context, text: String) {
    ctx.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("sms", text))
    Toast.makeText(ctx, tr("Copied", "Kopyalandı"), Toast.LENGTH_SHORT).show()
}

/** A conversation as plain text for a file: its name and number, then each message with its date, time and sender. */
private fun chatText(who: String, address: String, msgs: List<SmsMsg>): String {
    val me = tr("Me", "Ben")
    val head = if (who == address) who else "$who ($address)"
    return head + "\n" + "-".repeat(head.length.coerceAtMost(40)) + "\n" + msgs.joinToString("\n") { dayKey(it.date) + " " + timeOf(it.date) + "  " + (if (it.sent) me else who) + ": " + it.body }
}

private fun chatFileName(who: String): String =
    "Chat_" + who.replace(Regex("[^\\p{L}\\p{N}+_-]+"), "_").take(40) + "_" + java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.ROOT).format(java.util.Date()) + ".txt"

private fun shareThread(ctx: Context, who: String, msgs: List<SmsMsg>) {
    val me = tr("Me", "Ben")
    val text = msgs.joinToString("\n") { timeOf(it.date) + "  " + (if (it.sent) me else who) + ": " + it.body }
    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, who).putExtra(Intent.EXTRA_TEXT, text), null))
}

/**
 * A file for Messages: Pulse's own picker where this build has it, else the system's document picker. The standalone Messages app
 * leaves PulsePickActivity out of its manifest, and starting it there crashed (ActivityNotFoundException).
 */
private class MsgPickFile(private val open: Boolean) : androidx.activity.result.contract.ActivityResultContract<Array<String>, Uri?>() {
    override fun createIntent(context: Context, input: Array<String>): Intent {
        val own = if (open) com.umutk.pulse.PulsePick.OpenDocument().createIntent(context, input) else com.umutk.pulse.PulsePick.GetContent().createIntent(context, input.firstOrNull() ?: "*/*")
        if (runCatching { context.packageManager.resolveActivity(own, 0) != null }.getOrDefault(false)) return own
        val mimes = input.filter { it.isNotBlank() }.ifEmpty { listOf("*/*") }
        return Intent(if (open) Intent.ACTION_OPEN_DOCUMENT else Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType(if (mimes.size == 1) mimes[0] else "*/*")
            .apply { if (mimes.size > 1) putExtra(Intent.EXTRA_MIME_TYPES, mimes.toTypedArray()) }
    }
    override fun parseResult(resultCode: Int, intent: Intent?): Uri? = if (resultCode == android.app.Activity.RESULT_OK) intent?.data else null
}

/** Starts a picker; a phone without one says so instead of closing the app. */
private fun <I> safeLaunch(ctx: Context, l: androidx.activity.result.ActivityResultLauncher<I>, input: I) {
    runCatching { l.launch(input) }.onFailure { Toast.makeText(ctx, tr("No app can open files here", "Dosya açacak uygulama yok"), Toast.LENGTH_SHORT).show() }
}

/** Pulse's own messages screen: conversation list, one thread, a send box, settings. Drawn from T like every other page. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessagesScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(hasSmsPermissions(ctx)) }
    var contacts by remember { mutableStateOf(hasContactPermission(ctx)) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = hasSmsPermissions(ctx); contacts = hasContactPermission(ctx)
    }
    var nameOn by remember { mutableStateOf(MsgPrefs.names(ctx)) }
    var unreadFirst by remember { mutableStateOf(MsgPrefs.unreadFirst(ctx)) }
    var bubbleColorsRevision by remember { mutableIntStateOf(0) }
    var bubblePickerFor by remember { mutableStateOf<String?>(null) }
    var bubbleColorPickerFor by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var incomingBubbleColor by remember { mutableIntStateOf(MsgPrefs.globalBubbleColor(ctx, false)) }
    var outgoingBubbleColor by remember { mutableIntStateOf(MsgPrefs.globalBubbleColor(ctx, true)) }
    var themeRevision by remember { mutableIntStateOf(0) }
    var wallpaperRevision by remember { mutableIntStateOf(0) }
    var appearanceAddress by remember { mutableStateOf<String?>(null) }
    var chatAnimated by remember { mutableStateOf(MsgPrefs.chatAnimated(ctx)) }
    var themeEditor by remember { mutableStateOf(false) }
    var pins by remember { mutableStateOf(MsgPrefs.pinned(ctx)) }
    var blocks by remember { mutableStateOf(MsgPrefs.blocked(ctx)) }
    var archives by remember { mutableStateOf(MsgPrefs.archived(ctx)) }
    var suspects by remember { mutableStateOf(MsgPrefs.suspects(ctx)) }
    var blockedView by remember { mutableStateOf(false) }
    var askSuspect by remember { mutableStateOf(false) }
    val startIntent = remember { MsgCore.activityOf(ctx)?.intent }
    var open by remember { mutableStateOf<SmsThread?>(MsgCore.addressOf(startIntent)?.let { SmsThread(-1L, it, null, "", 0L) }) }
    val themeAddress = if (themeEditor) appearanceAddress else open?.address
    val chatWallpaper = remember(wallpaperRevision, themeAddress) { MsgPrefs.chatWallpaper(ctx, themeAddress) }
    val activeTheme = remember(themeRevision, bubbleColorsRevision, chatAnimated, themeAddress) {
        currentMessageTheme(ctx, themeAddress).copy(animated = chatAnimated)
    }
    var newMode by remember { mutableStateOf(false) }
    // conversations picked by a long press, for the bulk actions above the list
    var picked by remember { mutableStateOf(setOf<String>()) }
    var settings by remember { mutableStateOf(false) }
    var newTo by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var threadQuery by remember { mutableStateOf("") }
    var threadSearch by remember { mutableStateOf(false) }
    val drafts = remember { mutableStateMapOf<String, String>().also { d ->
        val a = MsgCore.addressOf(startIntent); val t0 = MsgCore.draftOf(startIntent)
        if (a != null && t0 != null) d[a] = t0
    } }
    var numMenu by remember { mutableStateOf<String?>(null) }
    var sigText by remember { mutableStateOf(MsgPrefs.signature(ctx)) }
    var delaySec by remember { mutableIntStateOf(MsgPrefs.sendDelay(ctx)) }
    var muted by remember { mutableStateOf(MsgPrefs.muted(ctx)) }
    // a message waiting to go out: (number, text, seconds left); Undo puts the text back in the box
    var queued by remember { mutableStateOf<Triple<String, String, Int>?>(null) }
    var isDefault by remember { mutableStateOf(MsgCore.isDefault(ctx)) }
    var notifyOn by remember { mutableStateOf(MsgPrefs.notify(ctx)) }
    var showText by remember { mutableStateOf(MsgPrefs.showText(ctx)) }
    var autoCopy by remember { mutableStateOf(MsgPrefs.autoCopy(ctx)) }
    var bubbleOn by remember { mutableStateOf(MsgPrefs.bubbles(ctx)) }
    var soundOn by remember { mutableStateOf(MsgPrefs.sound(ctx)) }
    var vibOn by remember { mutableStateOf(MsgPrefs.vibrate(ctx)) }
    var spamOn by remember { mutableStateOf(MsgPrefs.spamBlock(ctx)) }
    val askDefault = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { isDefault = MsgCore.isDefault(ctx) }
    // the file picked for one conversation (by address); it goes out as MMS with that conversation's text
    val attach = remember { mutableStateMapOf<String, Uri>() }
    var pickFor by remember { mutableStateOf("") }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // the ⋮ menu of a conversation, and the chat being exported (null: every conversation, the backup of Settings)
    var chatMenu by remember { mutableStateOf(false) }
    var blockAskFor by remember { mutableStateOf<String?>(null) }
    var showAllTimes by remember { mutableStateOf(false) }
    var exportFor by remember { mutableStateOf<SmsThread?>(null) }
    val exportChat = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            val one = exportFor
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val list = if (one != null) listOf(one) else loadSmsThreads(ctx, true)
                        val text = list.joinToString("\n\n") { th -> chatText(th.name ?: contactName(ctx, th.address) ?: th.address, th.address, loadSmsThread(ctx, th.id, th.address)) }
                        ctx.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } ?: error("no stream")
                    }.isSuccess
                }
                Toast.makeText(ctx, if (ok) tr("Saved", "Kaydedildi") else tr("Could not save", "Kaydedilemedi"), Toast.LENGTH_SHORT).show()
            }
        }
    }
    val pickFile = rememberLauncherForActivityResult(MsgPickFile(open = false)) { uri ->
        if (uri != null && pickFor.isNotEmpty()) attach[pickFor] = uri
    }
    // the conversation's own picture (also the face in its notification and bubble)
    var ppFor by remember { mutableStateOf<String?>(null) }
    var ppMenu by remember { mutableStateOf<String?>(null) }
    val ppScope = androidx.compose.runtime.rememberCoroutineScope()
    val pickPp = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val a = ppFor; ppFor = null
        if (uri != null && a != null) ppScope.launch(kotlinx.coroutines.Dispatchers.IO) { MsgAvatar.set(ctx, a, uri) }
    }
    val inBubble = remember(ctx) {
        var x: Context? = ctx
        while (x is android.content.ContextWrapper && x !is android.app.Activity) x = x.baseContext
        x is com.umutk.pulse.extras.messages.MsgBubbleActivity || (android.os.Build.VERSION.SDK_INT >= 31 && (x as? android.app.Activity)?.isLaunchedFromBubble == true)
    }
    fun pickPicture(a: String) { ppFor = a; safeLaunch(ctx, pickPp, androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    // the bubble window this screen may be in (the close X ends it)
    val hostActivity = remember(ctx) { var x: Context? = ctx; while (x is android.content.ContextWrapper && x !is android.app.Activity) x = x.baseContext; x as? android.app.Activity }
    val pickWallpaper = rememberLauncherForActivityResult(MsgPickFile(open = true)) { uri ->
        if (uri != null) {
            scope.launch {
                val copied = withContext(Dispatchers.IO) {
                    runCatching {
                        val temp = java.io.File(ctx.filesDir, "chat-wallpaper.tmp")
                        val saved = java.io.File(ctx.filesDir, "chat-wallpaper-${System.currentTimeMillis()}.img")
                        try {
                            val input = ctx.contentResolver.openInputStream(uri) ?: throw java.io.IOException("Could not read selected image")
                            input.use { source -> temp.outputStream().use { source.copyTo(it) } }
                            if (!temp.renameTo(saved)) throw java.io.IOException("Could not save selected image")
                            saved
                        } finally {
                            if (temp.exists()) temp.delete()
                        }
                    }.getOrNull()
                }
                if (copied != null) {
                            val oldFile = MsgPrefs.chatWallpaper(ctx, appearanceAddress)?.let { runCatching { java.io.File(Uri.parse(it).path.orEmpty()) }.getOrNull() }
                            MsgPrefs.setChatWallpaper(ctx, Uri.fromFile(copied).toString(), appearanceAddress)
                    oldFile?.takeIf { it.parentFile == ctx.filesDir && it.name.startsWith("chat-wallpaper-") }?.delete()
                    wallpaperRevision++
                } else Toast.makeText(ctx, tr("Could not save wallpaper", "Duvar kâğıdı kaydedilemedi"), Toast.LENGTH_LONG).show()
            }
        }
    }
    var reload by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    fun goBack() {
        if (themeEditor) { themeEditor = false; settings = appearanceAddress == null; appearanceAddress = null }
        else if (settings) settings = false
        else if (newMode) newMode = false
        else if (open != null) open = null
        else if (blockedView) blockedView = false
        else back()
    }

    LaunchedEffect(Unit) { if (!granted) ask.launch(MESSAGE_PERMS) }
    LaunchedEffect(open?.address) { if (!themeEditor) chatAnimated = MsgPrefs.chatAnimated(ctx, open?.address) }
    // a conversation that is open is read: its notification goes and its unread count is cleared
    LaunchedEffect(open?.address) {
        val addr = open?.address ?: return@LaunchedEffect
        com.umutk.pulse.extras.messages.MsgNotifier.cancel(ctx, addr)
        withContext(Dispatchers.IO) {
            MsgCore.markRead(ctx, addr)
            MsgPrefs.setReadUpTo(ctx, addr, System.currentTimeMillis())
        }
        reload++
    }
    BackHandler { goBack() }
    // a new incoming or sent SMS reloads the lists without the user doing anything
    DisposableEffect(granted) {
        if (!granted) return@DisposableEffect onDispose {}
        val obs = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { reload++ }
        }
        ctx.contentResolver.registerContentObserver(Telephony.Sms.CONTENT_URI, true, obs)
        onDispose { ctx.contentResolver.unregisterContentObserver(obs) }
    }
    val threads by produceState<List<SmsThread>?>(null, granted, nameOn, contacts, reload) {
        value = if (granted) withContext(Dispatchers.IO) { loadSmsThreads(ctx, nameOn) } else emptyList()
    }
    val t = open
    val msgs by produceState<List<SmsMsg>?>(null, t?.id, t?.address, reload) {
        value = if (t == null) emptyList() else withContext(Dispatchers.IO) { loadSmsThread(ctx, t.id, t.address) }
    }
    LaunchedEffect(t?.address, msgs?.size) { listState.scrollToItem(0) }

    // people and businesses apart; the three people written with most on top (both switches in Settings, re-read when Settings closes)
    val splitBiz = remember(settings) { MsgPrefs.splitBusiness(ctx) }
    val topThree = remember(settings) { MsgPrefs.topThree(ctx) }
    var bizTab by remember { mutableStateOf(false) }
    val shown = remember(threads, query, pins, blocks, archives, unreadFirst, blockedView, splitBiz, topThree, bizTab) {
        // the blocked list shows the blocked conversations; the main list leaves them out (their messages are kept)
        val all0 = threads.orEmpty().filter { if (blockedView) it.address in blocks else it.address !in blocks && it.address !in archives }
        val all = if (!splitBiz || blockedView || query.isNotBlank()) all0 else all0.filter { it.isBusiness() == bizTab }
        val hit = if (query.isBlank()) all else all.filter { th ->
            th.name?.contains(query, true) == true || th.address.contains(query) || th.snippet.contains(query, true) }
        val top = if (topThree && !bizTab && query.isBlank()) all.filter { !it.isBusiness() && it.count > 0 }.sortedByDescending { it.count }.take(3).map { it.address }.toSet() else emptySet()
        hit.sortedWith(compareByDescending<SmsThread> { it.address in pins }.thenByDescending { it.address in top }.thenByDescending { unreadFirst && it.unread > 0 })
    }
    // a number typed in "New message" still shows the contact's name
    val openName = remember(t?.address) { t?.let { it.name ?: contactName(ctx, it.address) } }
    val title = when {
        themeEditor -> tr("Chat appearance", "Sohbet görünümü")
        settings -> tr("Settings", "Ayarlar")
        newMode -> tr("New message", "Yeni mesaj")
        t != null -> openName ?: t.address.ifEmpty { tr("Unknown", "Bilinmiyor") }
        blockedView -> tr("Blocked", "Engellenenler")
        else -> tr("Messages", "Mesajlar")
    }

    // the old Windows looks (95, XP, 7) draw Messages as MSN Messenger
    val msn = msnLook()
    val screenBackground = if (inBubble) Color.Transparent else if (!msn && t != null && !settings && !themeEditor && activeTheme.background != null)
        Color(activeTheme.background) else if (msn) msnPage() else com.umutk.pulse.pageBg
    Column(Modifier.fillMaxSize().background(screenBackground).statusBarsPadding().navigationBarsPadding().imePadding()) {
        if (msn && t == null && !settings && !themeEditor && !newMode && granted) MsnTop(threads.orEmpty().sumOf { it.unread }, { goBack() }, { newMode = true; newTo = "" }, { settings = true })
        else Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            // the arrow leads out of a thread, New message or Settings; the list has none (the system back still leaves)
            if (t != null || newMode || settings || themeEditor) MessagesIcon("back") { goBack() }
            // the conversation's picture at the far left, next to the arrow: its menu changes or removes the picture and opens the conversation's theme
            if (t != null && !settings && !themeEditor && !newMode && t.address.isNotEmpty()) {
                Box {
                    Box(Modifier.padding(start = 2.dp, end = 10.dp).clip(CircleShape).clickable { chatMenu = true }) { MessagesAvatar(openName ?: t.address, t.address, 36.dp) }
                    val hasPic = remember(t.address, MsgAvatar.rev.intValue) { MsgAvatar.hasCustom(ctx, t.address) }
                    ThemedMenu(ppMenu == t.address, { ppMenu = null }) {
                        ThemedMenuItem(if (hasPic) tr("Change picture", "Fotoğrafı değiştir") else tr("Add picture", "Fotoğraf ekle"), { ppMenu = null; pickPicture(t.address) }, iconKey = "image")
                        if (hasPic) ThemedMenuItem(tr("Remove picture", "Fotoğrafı kaldır"), { ppMenu = null; MsgAvatar.clear(ctx, t.address) }, iconKey = "delete")
                        ThemedMenuItem(tr("Conversation theme", "Sohbet teması"), {
                            ppMenu = null
                            appearanceAddress = t.address
                            chatAnimated = MsgPrefs.chatAnimated(ctx, t.address)
                            settings = false
                            themeEditor = true
                        }, iconKey = "palette")
                        ThemedMenuItem(tr("Bubble colours", "Balon renkleri"), { ppMenu = null; bubblePickerFor = t.address }, iconKey = "chat")
                        ThemedMenuItem(tr("Contact", "Kişi"), { ppMenu = null; numMenu = t.address }, iconKey = "person")
                    }
                }
            }
            // a long press on the contact or number in a thread copies the number
            Box(Modifier.weight(1f)) {
                Text(title, color = T.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.combinedClickable(onClick = {
                        if (t != null && !settings && !themeEditor && !newMode && t.address.isNotEmpty()) chatMenu = true
                    }, onLongClick = {
                        if (t != null && t.address.isNotEmpty()) copyText(ctx, t.address)
                    }))
                if (t != null && !settings && !newMode) MsgNumberMenu(numMenu != null && numMenu == t.address, { numMenu = null }, t.address, ctx, onTheme = {
                    numMenu = null
                    appearanceAddress = t.address
                    chatAnimated = MsgPrefs.chatAnimated(ctx, t.address)
                    settings = false
                    themeEditor = true
                }, onBubbles = { numMenu = null; bubblePickerFor = t.address })
            }
            if (t != null && !settings && !themeEditor && !newMode) {
                if (t.address.isNotEmpty()) MessagesIcon("call") { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(t.address)))) }
                if (t.address.isNotEmpty()) MessagesIcon("palette") {
                    appearanceAddress = t.address
                    chatAnimated = MsgPrefs.chatAnimated(ctx, t.address)
                    settings = false
                    themeEditor = true
                }
                Box {
                    MessagesIcon("more") { chatMenu = true }
                    ThemedMenu(chatMenu, { chatMenu = false }) {
                        if (t.address.isNotEmpty()) {
                            val known = remember(t.address) { contactName(ctx, t.address) != null }
                            ThemedMenuItem(if (known) tr("Open contact", "Kişiyi aç") else tr("Add contact", "Kişi ekle"), { chatMenu = false; msgOpenContact(ctx, t.address, known) }, iconKey = "person")
                            ThemedMenuItem(tr("Copy number", "Numarayı kopyala"), { chatMenu = false; copyText(ctx, t.address) }, iconKey = "copy")
                            ThemedMenuItem(tr("Picture", "Fotoğraf"), { chatMenu = false; ppMenu = t.address }, iconKey = "image")
                            ThemedMenuItem(tr("Conversation theme", "Sohbet teması"), {
                                chatMenu = false
                                appearanceAddress = t.address
                                chatAnimated = MsgPrefs.chatAnimated(ctx, t.address)
                                settings = false
                                themeEditor = true
                            }, iconKey = "palette")
                        }
                        ThemedMenuItem(tr("Search", "Ara"), { chatMenu = false; threadSearch = !threadSearch; threadQuery = "" }, iconKey = "search")
                        if (!inBubble) ThemedMenuItem(tr("Share", "Paylaş"), { chatMenu = false; shareThread(ctx, t.name ?: t.address, msgs.orEmpty()) }, iconKey = "share")
                        ThemedMenuItem(tr("Export chat", "Sohbeti dışa aktar"), { chatMenu = false; exportFor = t; safeLaunch(ctx, exportChat, chatFileName(openName ?: t.address)) }, iconKey = "save")
                        if (t.address.isNotEmpty()) {
                            ThemedMenuItem(tr("Bubble colours", "Balon renkleri"), { chatMenu = false; bubblePickerFor = t.address }, iconKey = "chat")
                            ThemedMenuItem(if (t.address in muted) tr("Unmute", "Sesi aç") else tr("Mute", "Sessize al"), {
                                chatMenu = false; muted = if (t.address in muted) muted - t.address else muted + t.address; MsgPrefs.setMuted(ctx, muted)
                            }, iconKey = if (t.address in muted) "volume" else "notifications")
                            val pinnedNow = t.address in pins
                            ThemedMenuItem(if (pinnedNow) tr("Unpin", "Sabitlemeyi kaldır") else tr("Pin", "Sabitle"), { chatMenu = false; pins = if (pinnedNow) pins - t.address else pins + t.address; MsgPrefs.setPinned(ctx, pins) }, iconKey = "pin")
                            val blockedNow = t.address in blocks
                            ThemedMenuItem(if (blockedNow) tr("Unblock", "Engeli kaldır") else tr("Block", "Engelle"), { chatMenu = false; if (blockedNow) { blocks = blocks - t.address; MsgPrefs.setBlocked(ctx, blocks) } else blockAskFor = t.address }, iconKey = "block")
                        }
                    }
                }
            } else if (granted && !settings && !themeEditor && !newMode) {
                if (threads.isNullOrEmpty()) MessagesIcon("add") { newMode = true; newTo = "" }
                MessagesIcon("settings") { settings = true }
            }
            // in a bubble: the close (X) ends the bubble and its notification
            if (inBubble) BubbleCloseButton(T.text, Modifier.padding(start = 4.dp)) {
                (t?.address ?: MsgCore.addressOf(startIntent))?.takeIf { it.isNotEmpty() }?.let { com.umutk.pulse.extras.messages.MsgNotifier.closeBubble(ctx, it) }
                hostActivity?.finish()
            }
        }
        when {
            !granted -> MessagesEmpty(Modifier.weight(1f), tr("SMS access is needed to show your messages", "Mesajları göstermek için SMS erişimi gerekir")) {
                PButton(tr("Allow SMS", "SMS izni ver"), compact = true) { ask.launch(MESSAGE_PERMS) }
            }
            themeEditor -> MessageAppearanceEditor(
                theme = activeTheme,
                selectedId = MsgPrefs.themeId(ctx, appearanceAddress),
                animated = chatAnimated,
                wallpaperUri = chatWallpaper,
                onPickWallpaper = { safeLaunch(ctx, pickWallpaper, arrayOf("image/*")) },
                onClearWallpaper = {
                    MsgPrefs.chatWallpaper(ctx, appearanceAddress)?.let { raw ->
                        val file = runCatching { java.io.File(Uri.parse(raw).path.orEmpty()) }.getOrNull()
                        file?.takeIf { it.parentFile == ctx.filesDir && it.name.startsWith("chat-wallpaper-") }?.delete()
                    }
                    MsgPrefs.setChatWallpaper(ctx, null, appearanceAddress)
                    wallpaperRevision++
                },
                onPreset = { preset ->
                    MsgPrefs.setThemeId(ctx, preset.id, appearanceAddress)
                    MsgPrefs.setGlobalBubbleColor(ctx, false, preset.incoming, appearanceAddress)
                    MsgPrefs.setGlobalBubbleColor(ctx, true, preset.outgoing, appearanceAddress)
                    appearanceAddress?.let { address ->
                        MsgPrefs.setBubbleColor(ctx, address, false, null)
                        MsgPrefs.setBubbleColor(ctx, address, true, null)
                    }
                    MsgPrefs.setChatBackground(ctx, preset.background, appearanceAddress)
                    MsgPrefs.setChatAccent(ctx, preset.accent, appearanceAddress)
                    // the chat background is chosen on its own (a theme keeps it)
                    incomingBubbleColor = preset.incoming
                    outgoingBubbleColor = preset.outgoing
                    themeRevision++
                    bubbleColorsRevision++
                },
                onColor = { target, color ->
                    // a background colour keeps the theme (its bubbles stay); a bubble or accent colour makes it a custom one
                    if (target != MessageThemeColor.BACKGROUND) MsgPrefs.setThemeId(ctx, -1, appearanceAddress)
                    when (target) {
                        MessageThemeColor.INCOMING -> {
                            incomingBubbleColor = color
                            MsgPrefs.setGlobalBubbleColor(ctx, false, color, appearanceAddress)
                            appearanceAddress?.let { MsgPrefs.setBubbleColor(ctx, it, false, color) }
                        }
                        MessageThemeColor.OUTGOING -> {
                            outgoingBubbleColor = color
                            MsgPrefs.setGlobalBubbleColor(ctx, true, color, appearanceAddress)
                            appearanceAddress?.let { MsgPrefs.setBubbleColor(ctx, it, true, color) }
                        }
                        MessageThemeColor.BACKGROUND -> MsgPrefs.setChatBackground(ctx, color, appearanceAddress)
                        MessageThemeColor.ACCENT -> MsgPrefs.setChatAccent(ctx, color, appearanceAddress)
                    }
                    themeRevision++
                    bubbleColorsRevision++
                },
                onPattern = { pattern ->
                    MsgPrefs.setChatPattern(ctx, pattern, appearanceAddress)
                    themeRevision++
                },
                onAnimated = {
                    chatAnimated = it
                    MsgPrefs.setChatAnimated(ctx, it, appearanceAddress)
                    themeRevision++
                },
            )
            settings -> MessagesSettings(nameOn, unreadFirst, blocks, archives,
                isDefault, { runCatching { askDefault.launch(MsgCore.defaultRequest(ctx)) } },
                listOf(notifyOn, showText, autoCopy, bubbleOn, soundOn, vibOn, spamOn), sigText, { sigText = it; MsgPrefs.setSignature(ctx, it) },
                delaySec, { delaySec = it; MsgPrefs.setSendDelay(ctx, it) },
                { k, v -> when (k) {
                    0 -> { notifyOn = v; MsgPrefs.setNotify(ctx, v) }; 1 -> { showText = v; MsgPrefs.setShowText(ctx, v) }
                    2 -> { autoCopy = v; MsgPrefs.setAutoCopy(ctx, v) }; 3 -> { bubbleOn = v; MsgPrefs.setBubbles(ctx, v) }
                    4 -> { soundOn = v; MsgPrefs.setSound(ctx, v) }; 6 -> { spamOn = v; MsgPrefs.setSpamBlock(ctx, v) }; else -> { vibOn = v; MsgPrefs.setVibrate(ctx, v) }
                } },
                onNames = { nameOn = it; MsgPrefs.setNames(ctx, it) },
                onUnread = { unreadFirst = it; MsgPrefs.setUnreadFirst(ctx, it) },
                onUnblock = { a -> blocks = blocks - a; MsgPrefs.setBlocked(ctx, blocks) },
                onUnarchive = { a -> archives = archives - a; MsgPrefs.setArchived(ctx, archives) },
                onOpenBlocked = { settings = false; blockedView = true },
                incomingBubbleColor = incomingBubbleColor, outgoingBubbleColor = outgoingBubbleColor,
                onBubbleColor = { sent, color ->
                    if (sent) outgoingBubbleColor = color else incomingBubbleColor = color
                    MsgPrefs.setGlobalBubbleColor(ctx, sent, color)
                    MsgPrefs.setThemeId(ctx, -1)
                    bubbleColorsRevision++
                    themeRevision++
                }, onOpenAppearance = { settings = false; appearanceAddress = null; chatAnimated = MsgPrefs.chatAnimated(ctx); themeEditor = true },
                onBackup = { exportFor = null; safeLaunch(ctx, exportChat, "Messages_" + java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.ROOT).format(java.util.Date()) + ".txt") })
            newMode -> Column(Modifier.fillMaxWidth().weight(1f)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    PField(newTo, { newTo = it }, tr("Message to…", "Mesaj gönder…"), Modifier.weight(1f).fillMaxWidth())
                    Spacer(Modifier.width(8.dp))
                    PButton(tr("Next", "İleri"), compact = true) {
                        if (newTo.isNotBlank()) { open = SmsThread(-1L, newTo.trim(), null, "", 0L); newMode = false }
                    }
                }
                // the contacts whose name or number matches what is typed (all of them, newest first, while nothing is typed)
                val hits by androidx.compose.runtime.produceState(emptyList<Pair<String, String>>(), newTo) {
                    value = withContext(Dispatchers.IO) {
                        runCatching {
                            val q = newTo.trim()
                            val uri = if (q.isEmpty()) ContactsContract.CommonDataKinds.Phone.CONTENT_URI else Uri.withAppendedPath(ContactsContract.CommonDataKinds.Phone.CONTENT_FILTER_URI, Uri.encode(q))
                            ctx.contentResolver.query(uri, arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER), null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " COLLATE NOCASE")?.use { c ->
                                val out = ArrayList<Pair<String, String>>(); val seen = HashSet<String>()
                                while (c.moveToNext() && out.size < 40) { val n = c.getString(0).orEmpty(); val num = c.getString(1).orEmpty(); if (num.isNotBlank() && seen.add(num.filter { it.isDigit() })) out += n to num }
                                out
                            }.orEmpty()
                        }.getOrDefault(emptyList())
                    }
                }
                LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                    items(hits) { (name, num) ->
                        Row(Modifier.fillMaxWidth().clickable { open = SmsThread(-1L, num, null, "", 0L); newMode = false }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(name.ifBlank { num }, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                if (name.isNotBlank()) Text(num, color = T.sub, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
            t == null -> {
                val all = threads
                when {
                    all == null -> Spacer(Modifier.weight(1f))
                    all.isEmpty() -> MessagesEmpty(Modifier.weight(1f), tr("No messages yet", "Henüz mesaj yok"))
                    else -> {
                        if (picked.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            MessagesIcon("close") { picked = emptySet() }
                            Text("${picked.size}", color = T.text, fontSize = 16.sp, modifier = Modifier.weight(1f).padding(start = 8.dp))
                            MessagesIcon("pin") { pins = if (picked.all { it in pins }) pins - picked else pins + picked; MsgPrefs.setPinned(ctx, pins); picked = emptySet() }
                            MessagesIcon("mute") { muted = if (picked.all { it in muted }) muted - picked else muted + picked; MsgPrefs.setMuted(ctx, muted); picked = emptySet() }
                            MessagesIcon("archive") { archives = archives + picked; MsgPrefs.setArchived(ctx, archives); picked = emptySet() }
                            MessagesIcon("recycle") {
                                if (deleteThreads(ctx, picked)) { picked = emptySet(); reload++ }
                                else Toast.makeText(ctx, tr("Pulse must be the default SMS app to delete", "Silmek için Pulse varsayılan SMS uygulaması olmalı"), Toast.LENGTH_SHORT).show()
                            }
                        }
                        if (!blockedView && suspects.isNotEmpty()) Text(tr("Suspicious numbers (${suspects.size})", "Şüpheli numaralar (${suspects.size})"), color = T.accent, fontSize = 14.sp,
                            modifier = Modifier.fillMaxWidth().clickable { askSuspect = true }.padding(horizontal = 16.dp, vertical = 8.dp))
                        // a confirmation for each suspicious number: nothing is blocked without the person's yes
                        val sus = suspects.firstOrNull()
                        if (askSuspect && sus != null) WinAlert(onDismissRequest = { askSuspect = false }, title = { Text(tr("Block this number?", "Bu numara engellensin mi?"), color = T.text) },
                            text = { Text(sus + "\n" + tr("Its messages stay in Blocked, and you can read them there.", "Mesajları Engellenenler'de kalır, orada okuyabilirsin."), color = T.sub) },
                            confirmButton = { PButton(tr("Block", "Engelle")) { blocks = blocks + sus; MsgPrefs.setBlocked(ctx, blocks); suspects = suspects - sus; MsgPrefs.setSuspects(ctx, suspects); if (suspects.isEmpty()) askSuspect = false } },
                            dismissButton = { PButton(tr("Keep", "Engelleme")) { suspects = suspects - sus; MsgPrefs.setSuspects(ctx, suspects); if (suspects.isEmpty()) askSuspect = false } })
                        else if (askSuspect) askSuspect = false
                        PField(query, { query = it }, tr("Search", "Ara"), Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp))
                        if (splitBiz && !blockedView && query.isBlank()) Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(false to tr("People", "Kişiler"), true to tr("Business", "Kurumlar")).forEach { (b, n) ->
                                val unreadIn = all.count { it.isBusiness() == b && it.unread > 0 && it.address !in blocks && it.address !in archives }
                                Column(Modifier.weight(1f).clickable { bizTab = b }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(n + if (unreadIn > 0) "  $unreadIn" else "", color = if (bizTab == b) T.text else T.sub, fontSize = 14.sp, fontWeight = if (bizTab == b) androidx.compose.ui.text.font.FontWeight.SemiBold else null)
                                    Box(Modifier.padding(top = 6.dp).height(2.dp).fillMaxWidth(.5f).background(if (bizTab == b) T.accent else Color.Transparent))
                                }
                            }
                        }
                        if (shown.isEmpty()) MessagesEmpty(Modifier.weight(1f), tr("No matches", "Eşleşme yok"))
                        else if (msn) MsnContactList(shown, picked, pins, Modifier.weight(1f),
                            onOpen = { th -> if (picked.isEmpty()) { if (!(MsgPrefs.openAsBubble(ctx) && !inBubble && th.address.isNotEmpty() && com.umutk.pulse.extras.messages.MsgNotifier.popBubble(ctx, th.address, th.name ?: th.address, th.snippet, ask = false) { open = th })) open = th } else picked = if (th.address in picked) picked - th.address else picked + th.address },
                            onPick = { th -> picked = if (th.address in picked) picked - th.address else picked + th.address },
                            onNew = { newMode = true; newTo = "" }, onTools = { settings = true },
                            onDial = { runCatching { ctx.startActivity(Intent(Intent.ACTION_DIAL)) } }, onAttach = { newMode = true; newTo = "" })
                        else Box(Modifier.weight(1f).fillMaxWidth()) { LazyColumn(Modifier.fillMaxSize()) {
                            items(shown, key = { it.id }, contentType = { 0 }) { th -> MessagesThreadRow(th, pins, muted, { if (picked.isEmpty()) { if (!(MsgPrefs.openAsBubble(ctx) && !inBubble && th.address.isNotEmpty() && com.umutk.pulse.extras.messages.MsgNotifier.popBubble(ctx, th.address, th.name ?: th.address, th.snippet, ask = false) { open = th })) open = th } else picked = if (th.address in picked) picked - th.address else picked + th.address },
                                selected = th.address in picked, onPick = { picked = if (th.address in picked) picked - th.address else picked + th.address },
                                onMute = { muted = if (th.address in muted) muted - th.address else muted + th.address; MsgPrefs.setMuted(ctx, muted) },
                                onPin = { pins = if (th.address in pins) pins - th.address else pins + th.address; MsgPrefs.setPinned(ctx, pins) },
                                onArchive = { archives = archives + th.address; MsgPrefs.setArchived(ctx, archives) },
                                onBlock = { if (blockedView) blocks = blocks - th.address else blocks = blocks + th.address; MsgPrefs.setBlocked(ctx, blocks) }) }
                        }
                            Box(Modifier.align(Alignment.BottomEnd).padding(18.dp).size(56.dp).clip(CircleShape).background(T.accent).clickable { newMode = true; newTo = "" }, contentAlignment = Alignment.Center) { PIcon("add", onAccent(T.accent), 26.dp) }
                        }
                    }
                }
            }
            else -> {
                val addr = t.address
                val pinned = addr in pins
                val blocked = addr in blocks
                // one ⋮ for this contact: pin, mute and block are here, not as buttons of their own; block asks first
                // (pin, mute and block moved into the one ⋮ of the top bar)
                if (blockAskFor == addr && addr.isNotEmpty()) WinAlert(onDismissRequest = { blockAskFor = null }, title = { Text(tr("Block this number?", "Bu numara engellensin mi?"), color = T.text) },
                    text = { Text(addr, color = T.sub) },
                    confirmButton = { PButton(tr("Block", "Engelle")) { blockAskFor = null; blocks = blocks + addr; MsgPrefs.setBlocked(ctx, blocks); open = null } },
                    dismissButton = { PButton(tr("Cancel", "İptal")) { blockAskFor = null } })
                if (threadSearch) PField(threadQuery, { threadQuery = it }, tr("Search", "Ara"), Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp))
                // worked out once per change of the messages or the search, not on every key typed into the draft
                val list = remember(msgs, threadQuery) { msgs.orEmpty().filter { threadQuery.isBlank() || it.body.contains(threadQuery, true) } }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (!msn) MessageThemeBackdrop(activeTheme, chatAnimated, Modifier.matchParentSize(), translucent = inBubble)
                    if (!msn && chatWallpaper != null) MessageWallpaper(chatWallpaper, Modifier.matchParentSize(), alpha = .25f)
                    if (msgs != null && list.isEmpty()) MessagesEmpty(Modifier.fillMaxSize(), tr("No messages", "Mesaj yok"))
                    else LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp).pointerInput(Unit) {
                            // a swipe to the left shows the time of every message while the finger is down
                            detectHorizontalDragGestures(onDragEnd = { showAllTimes = false }, onDragCancel = { showAllTimes = false }) { _, dx -> if (dx < -6f) showAllTimes = true }
                        }, state = listState,
                        reverseLayout = true, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        // keyed by the message's place from the oldest, which stays the same when a new one comes in, so the rows are kept and not redrawn
                        items(list.size, key = { list.size - 1 - it }, contentType = { i -> val m = list[list.size - 1 - i]; if (m.images.isEmpty()) 0 else 1 }) { i ->
                            val k = list.size - 1 - i
                            if (msn) MsnMessageItem(list, k, ctx, openName ?: addr)
                            else MessagesItem(list, k, ctx, addr, bubbleColorsRevision, activeTheme, showAllTimes)
                        }
                    }
                }
                val draft = drafts[addr].orEmpty()
                val parts = runCatching { smsManager(ctx).divideMessage(draft).size }.getOrDefault(1)
                // a picked file goes as MMS with the text; without one it is a plain SMS
                val file = attach[addr]
                fun sendNow(quickReaction: String? = null) {
                    val body = quickReaction ?: (drafts[addr] ?: "").trim()
                    if (addr.isEmpty()) return
                    if (file != null) {
                        if (sendMms(ctx, addr, body, t.id, file)) { attach.remove(addr); drafts.remove(addr); reload++ }
                        else Toast.makeText(ctx, tr("Not sent", "Gönderilemedi"), Toast.LENGTH_SHORT).show()
                        return
                    }
                    if (body.isEmpty()) return
                    val full = if (quickReaction != null || sigText.isBlank()) body else body + "\n" + sigText.trim()
                    if (delaySec > 0) { queued = Triple(addr, full, delaySec); drafts.remove(addr); return }
                    if (sendSms(ctx, addr, full)) { drafts.remove(addr); reload++ }
                    else Toast.makeText(ctx, tr("Not sent", "Gönderilemedi"), Toast.LENGTH_SHORT).show()
                }
                queued?.let { q ->
                    LaunchedEffect(q.first, q.second, q.third) {
                        kotlinx.coroutines.delay(1000)
                        if (q.third <= 1) {
                            if (sendSms(ctx, q.first, q.second)) reload++ else Toast.makeText(ctx, tr("Not sent", "Gönderilemedi"), Toast.LENGTH_SHORT).show()
                            queued = null
                        } else queued = q.copy(third = q.third - 1)
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Sending in ${q.third}…", "${q.third} sn sonra gidiyor…"), color = T.sub, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        PButton(tr("Undo", "Geri al"), compact = true) { drafts[q.first] = q.second.removeSuffix("\n" + sigText.trim()); queued = null }
                    }
                }
                if (draft.isNotEmpty()) Text(tr("${draft.length} chars, $parts SMS", "${draft.length} karakter, $parts SMS"),
                    color = T.sub, fontSize = 11.sp, modifier = Modifier.padding(start = 16.dp))
                if (file != null) Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("attach", T.sub, 16.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(file.lastPathSegment?.substringAfterLast('/') ?: "attachment", color = T.text, fontSize = 13.sp, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    MessagesIcon("close") { attach.remove(addr) }
                }
                // a sender with letters in its name (B001, a bank, a shop) takes no replies: the bar says so, as the phone's own app does
                if (addr.any { it.isLetter() }) Text(tr("Sending unavailable: this sender takes no replies", "Gönderim kullanılamıyor: bu gönderici yanıt almıyor"),
                    color = T.sub, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(16.dp))
                else Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    MessagesIcon("attach", black = true) { pickFor = addr; safeLaunch(ctx, pickFile, arrayOf("*/*")) }
                    MessageComposerField(draft, { drafts[addr] = it }, tr("Message", "Mesaj"), Modifier.weight(1f)) { sendNow() }
                    if (draft.isBlank() && file == null) {
                        Box(Modifier.size(42.dp).clip(CircleShape).background(Color(activeTheme.accent))
                            .combinedClickable(onClick = {}, onLongClick = { sendNow(activeTheme.emoji) }),
                            contentAlignment = Alignment.Center) {
                            Text(activeTheme.emoji, fontSize = 21.sp)
                        }
                    } else MessagesIcon("send", black = true) { sendNow() }
                }
            }
        }
        bubblePickerFor?.let { address ->
            val incoming = remember(address, bubbleColorsRevision) { MsgPrefs.bubbleColor(ctx, address, false) }
            val outgoing = remember(address, bubbleColorsRevision) { MsgPrefs.bubbleColor(ctx, address, true) }
            WinAlert(onDismissRequest = { bubblePickerFor = null },
                title = { Text(tr("Message bubble colours", "Mesaj balonu renkleri"), color = T.text) },
                text = {
                    Column {
                        Text(tr("Incoming", "Gelen"), color = T.sub, fontSize = 13.sp)
                        MessageBubbleSwatches(incoming) { color ->
                            MsgPrefs.setBubbleColor(ctx, address, false, color); bubbleColorsRevision++
                        }
                        PButton(tr("Custom incoming colour", "Gelen özel renk"), compact = true) {
                            bubbleColorPickerFor = address to false
                            bubblePickerFor = null
                        }
                        Text(tr("Outgoing", "Giden"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                        MessageBubbleSwatches(outgoing) { color ->
                            MsgPrefs.setBubbleColor(ctx, address, true, color); bubbleColorsRevision++
                        }
                        PButton(tr("Custom outgoing colour", "Giden özel renk"), compact = true) {
                            bubbleColorPickerFor = address to true
                            bubblePickerFor = null
                        }
                        PButton(tr("Reset to general settings", "Genel ayarlara sıfırla"), compact = true,
                            modifier = Modifier.padding(top = 12.dp)) {
                            MsgPrefs.setBubbleColor(ctx, address, false, null)
                            MsgPrefs.setBubbleColor(ctx, address, true, null)
                            bubbleColorsRevision++
                        }
                    }
                },
                confirmButton = { PButton(tr("Done", "Bitti")) { bubblePickerFor = null } })
        }
        bubbleColorPickerFor?.let { (address, sent) ->
            MessageThemeColorDialog(
                target = if (sent) MessageThemeColor.OUTGOING else MessageThemeColor.INCOMING,
                initial = MsgPrefs.bubbleColor(ctx, address, sent),
                onDismiss = { bubbleColorPickerFor = null },
                onSelect = { color ->
                    MsgPrefs.setBubbleColor(ctx, address, sent, color)
                    bubbleColorsRevision++
                    bubbleColorPickerFor = null
                },
            )
        }
    }
}

@Composable
private fun MessagesIcon(key: String, black: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(if (black) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.Transparent).clickable(onClick = onClick), contentAlignment = Alignment.Center) { PIcon(key, if (black) androidx.compose.ui.graphics.Color.White else T.text, 22.dp) }
}

@Composable
private fun MessageBubbleSwatches(selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MESSAGE_BUBBLE_COLORS.forEach { color ->
            Box(Modifier.size(34.dp).clip(CircleShape).background(Color(color))
                .border(if (color == selected) 2.dp else 1.dp, if (color == selected) T.text else T.sub, CircleShape)
                .clickable { onSelect(color) })
        }
    }
}

@Composable
private fun MessageComposerField(value: String, onValueChange: (String) -> Unit, hint: String, modifier: Modifier, onDone: () -> Unit) {
    Box(modifier.fillMaxWidth().heightIn(min = 42.dp).clip(RoundedCornerShape(22.dp)).padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart) {
        if (value.isEmpty()) Text(hint, color = T.sub, fontSize = 14.sp)
        BasicTextField(value, onValueChange, modifier = Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onDone() }),
            textStyle = TextStyle(color = T.text, fontSize = 15.sp),
            cursorBrush = SolidColor(T.accent))
    }
}

@Composable
private fun MessagesEmpty(modifier: Modifier, text: String, action: @Composable () -> Unit = {}) {
    Column(modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        PIcon("chat", T.sub, 48.dp)
        Spacer(Modifier.height(12.dp))
        Text(text, color = T.sub, fontSize = 14.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        action()
    }
}

@Composable
private fun MessagesAvatar(label: String, address: String = "", size: androidx.compose.ui.unit.Dp = 40.dp) {
    val ctx = LocalContext.current
    val c = label.trim().firstOrNull()
    val rev = MsgAvatar.rev.intValue
    val pic by produceState<android.graphics.Bitmap?>(null, address, rev) {
        value = if (address.isEmpty()) null else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { MsgAvatar.bitmap(ctx, address) }
    }
    // black with a thin rim and a white letter, in every look
    val white = androidx.compose.ui.graphics.Color.White
    Box(Modifier.size(size).clip(CircleShape).background(androidx.compose.ui.graphics.Color.Black).then(if (pic == null) Modifier.border(1.dp, androidx.compose.ui.graphics.Color(0xFF4A4A4A), CircleShape) else Modifier), contentAlignment = Alignment.Center) {
        val b = pic
        if (b != null) androidx.compose.foundation.Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        else if (c != null && c.isLetter()) Text(c.uppercase(), color = white, fontSize = (size.value * .4f).sp, fontWeight = FontWeight.SemiBold)
        else PIcon("person", white, size * .55f)
    }
}

/** One conversation row. A long press opens its menu: pin, archive, block. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessagesThreadRow(th: SmsThread, pins: Set<String>, muted: Set<String>, onOpen: () -> Unit, onPin: () -> Unit, onMute: () -> Unit, onArchive: () -> Unit, onBlock: () -> Unit, selected: Boolean = false, onPick: () -> Unit = {}) {
    val label = th.name ?: th.address.ifEmpty { tr("Unknown", "Bilinmiyor") }
    // a full slide of the row to the right archives the thread, to the left blocks it (more than half of the width, so a small slide does nothing)
    val off = remember(th.id) { androidx.compose.animation.core.Animatable(0f) }
    val swipeScope = androidx.compose.runtime.rememberCoroutineScope()
    Box(Modifier.fillMaxWidth()) {
    if (off.value != 0f) Box(Modifier.matchParentSize().background(if (off.value > 0) androidx.compose.ui.graphics.Color(0xFF6D7B8D) else androidx.compose.ui.graphics.Color(0xFFD64545)).padding(horizontal = 24.dp), contentAlignment = if (off.value > 0) Alignment.CenterStart else Alignment.CenterEnd) {
        PIcon(if (off.value > 0) "archive" else "block", androidx.compose.ui.graphics.Color.White, 24.dp)
    }
    Row(Modifier.fillMaxWidth().graphicsLayer { translationX = off.value }.background(if (selected) T.accent.copy(alpha = .18f) else T.bg)
        .pointerInput(th.id) {
            val need = size.width * .55f
            detectHorizontalDragGestures(onDragEnd = {
                val d = off.value
                swipeScope.launch { off.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = .8f, stiffness = 300f)) }
                if (d > need) onArchive() else if (d < -need) onBlock()
            }, onDragCancel = { swipeScope.launch { off.animateTo(0f) } }) { change, dx -> change.consume(); swipeScope.launch { off.snapTo((off.value + dx * .85f).coerceIn(-size.width * .7f, size.width * .7f)) } }
        }
        .combinedClickable(onClick = onOpen, onLongClick = onPick).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        MessagesAvatar(label, th.address)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (th.address in pins) { PIcon("pin", T.sub, 14.dp); Spacer(Modifier.width(4.dp)) }
                Text(label, color = T.text, fontSize = 16.sp,
                    fontWeight = if (th.unread > 0) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            }
            Text(th.snippet, color = T.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(remember(th.date) { shortStamp(th.date) }, color = T.sub, fontSize = 12.sp, maxLines = 1)
            if (th.unread > 0) Box(Modifier.padding(top = 4.dp).clip(CircleShape).background(T.accent).padding(horizontal = 6.dp, vertical = 1.dp)) {
                Text("${th.unread}", color = onAccent(T.accent), fontSize = 11.sp)
            }
        }
    }
    }
}

/** One bubble; [k] indexes the oldest-first [list]. A day label sits above the first message of each day. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessagesItem(
    list: List<SmsMsg>,
    k: Int,
    ctx: Context,
    address: String,
    bubbleColorsRevision: Int,
    theme: MessageThemeStyle,
    showAllTimes: Boolean = false,
) {
    val m = list[k]
    // messages of one side within 15 minutes share one time, under the last of them; the list drawn aside (a swipe to the left) shows every time
    val next = list.getOrNull(k + 1)
    val lastOfRun = next == null || next.sent != m.sent || next.date - m.date > 15 * 60_000L
    val hasOverride = remember(address, m.sent, bubbleColorsRevision) { MsgPrefs.hasBubbleOverride(ctx, address, m.sent) }
    val bubbleColor = remember(address, m.sent, bubbleColorsRevision) { MsgPrefs.bubbleColor(ctx, address, m.sent) }
    // a gradient theme paints the bubble in all its colours; an override or a two-colour theme in its one or two
    val fill = remember(hasOverride, bubbleColor, m.sent, theme) { if (!hasOverride) (if (m.sent) theme.outgoingColors else theme.incomingColors) else listOf(bubbleColor, bubbleColor) }
    val ink = remember(fill) { if (fill.map { relativeLuminance(it) }.average() > 0.48) Color.Black else Color.White }
    val brush = remember(fill) { Brush.linearGradient(fill.map { Color(it) }) }
    val code = remember(m.body) { if (m.body.isEmpty()) null else MsgCore.otp(m.body) }
    val newDayLabel = remember(m.date, k == 0 || !sameDay(list[k - 1].date, m.date)) { if (k == 0 || !sameDay(list[k - 1].date, m.date)) dayLabel(m.date) else null }
    val time = remember(m.date) { timeOf(m.date) }
    val link = if (ink == Color.Black) Color(0xFF174EA6) else Color(0xFF90CAF9)
    var menu by remember { mutableStateOf(false) }
    var select by remember { mutableStateOf(false) }
    var num by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth()) {
        if (newDayLabel != null) Text(newDayLabel, color = T.sub, fontSize = 12.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.sent) Arrangement.End else Arrangement.Start) {
            Column(horizontalAlignment = if (m.sent) Alignment.End else Alignment.Start) {
                Box(Modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(16.dp))
                    .background(brush)
                    .border(0.7.dp, Color(theme.accent).copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .combinedClickable(onClick = { select = false }, onLongClick = { select = true })
                    .padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Column {
                        m.images.forEach { u -> MsgPicture(u, ctx); Spacer(Modifier.height(4.dp)) }
                        // a long press makes the text selectable (pick words, copy a part); otherwise links and numbers are tappable
                        if (m.body.isNotEmpty()) {
                            if (select) androidx.compose.foundation.text.selection.SelectionContainer { Text(m.body, color = ink, fontSize = 15.sp) }
                            else MsgLinkedText(m.body, ink, link, onLong = { select = true }) { num = it }
                        }
                        // copy the whole message: a small button at the bubble's bottom right
                        if (m.body.isNotEmpty()) Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            code?.let { code -> Box(Modifier.clip(CircleShape).clickable { copyText(ctx, code) }.padding(3.dp)) { Text(code, color = ink.copy(alpha = .7f), fontSize = 11.sp) } }
                            Box(Modifier.size(22.dp).clip(CircleShape).clickable { copyText(ctx, m.body) }, contentAlignment = Alignment.Center) { PIcon("copy", ink.copy(alpha = .6f), 13.dp) }
                        }
                    }
                    ThemedMenu(menu, { menu = false }) {
                        ThemedMenuItem(tr("Copy", "Kopyala"), { menu = false; copyText(ctx, m.body) }, iconKey = "copy")
                        code?.let { code -> ThemedMenuItem(tr("Copy code $code", "$code kodunu kopyala"), { menu = false; copyText(ctx, code) }, iconKey = "copy") }
                    }
                    if (num != null) MsgNumberMenu(true, { num = null }, num!!, ctx)
                }
                if (lastOfRun || showAllTimes) Text(time, color = T.sub, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun MessagesSettings(names: Boolean, unreadFirst: Boolean, blocks: Set<String>, archives: Set<String>,
                             isDefault: Boolean, onDefault: () -> Unit, notif: List<Boolean>, sig: String, onSig: (String) -> Unit, delay: Int, onDelay: (Int) -> Unit, onNotif: (Int, Boolean) -> Unit,
                             onNames: (Boolean) -> Unit, onUnread: (Boolean) -> Unit, onUnblock: (String) -> Unit, onUnarchive: (String) -> Unit, onOpenBlocked: () -> Unit = {},
                             incomingBubbleColor: Int, outgoingBubbleColor: Int, onBubbleColor: (Boolean, Int) -> Unit, onOpenAppearance: () -> Unit, onBackup: () -> Unit = {}) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
        com.umutk.pulse.AppIconRow()
        Row(Modifier.fillMaxWidth().clickable(enabled = !isDefault, onClick = onDefault).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("chat", T.text, 22.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Default SMS app", "Varsayılan SMS uygulaması"), color = T.text, fontSize = 16.sp)
                Text(if (isDefault) tr("Pulse receives and stores your messages", "Mesajları Pulse alır ve saklar")
                    else tr("Another app is the default; Pulse still notifies", "Başka uygulama varsayılan; Pulse yine bildirir"), color = T.sub, fontSize = 12.sp)
            }
            if (!isDefault) PButton(tr("Set", "Yap"), compact = true) { onDefault() }
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(T.panel).clickable(onClick = onOpenAppearance).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            PIcon("palette", T.accent, 24.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Chat appearance", "Sohbet görünümü"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(tr("Themes, backgrounds, colours", "Temalar, arka planlar, renkler"), color = T.sub, fontSize = 12.sp)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(T.panel).clickable(onClick = onBackup).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            PIcon("save", T.accent, 24.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Back up messages", "Mesajları yedekle"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(tr("Every conversation in one text file", "Tüm sohbetler tek metin dosyasında"), color = T.sub, fontSize = 12.sp)
            }
        }
        MessagesSettingRow("lock", tr("Block spam automatically", "Spam mesajları otomatik engelle"), notif[6]) { onNotif(6, it) }
        MessagesSettingRow("bell", tr("Notifications", "Bildirimler"), notif[0]) { onNotif(0, it) }
        MessagesSettingRow("eyeOn", tr("Show message text", "Mesaj metnini göster"), notif[1]) { onNotif(1, it) }
        MessagesSettingRow("copy", tr("Copy verification codes", "Doğrulama kodunu kopyala"), notif[2]) { onNotif(2, it) }
        MessagesSettingRow("chat", tr("Chat bubbles", "Sohbet balonları"), notif[3]) { onNotif(3, it) }
        if (ChatBubbles.supported) {
            val bctx = LocalContext.current
            var asBubble by remember { mutableStateOf(MsgPrefs.openAsBubble(bctx)) }
            MessagesSettingRow("open", tr("Open chats as bubbles", "Sohbetleri balon olarak aç"), asBubble) {
                asBubble = it; MsgPrefs.setOpenAsBubble(bctx, it)
                if (it && !ChatBubbles.allowed(bctx)) ChatBubbles.openSettings(bctx)
            }
        }
        Text(tr("Message bubble colours", "Mesaj balonu renkleri"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
        Text(tr("Incoming", "Gelen"), color = T.text, fontSize = 14.sp)
        MessageBubbleSwatches(incomingBubbleColor) { onBubbleColor(false, it) }
        Text(tr("Outgoing", "Giden"), color = T.text, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
        MessageBubbleSwatches(outgoingBubbleColor) { onBubbleColor(true, it) }
        MessagesSettingRow("volume", tr("Sound", "Ses"), notif[4]) { onNotif(4, it) }
        MessagesSettingRow("vibrate", tr("Vibrate", "Titreşim"), notif[5]) { onNotif(5, it) }
        Text(tr("Signature", "İmza"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
        PField(sig, onSig, tr("Added to every message", "Her mesajın sonuna eklenir"), Modifier.fillMaxWidth())
        Text(tr("Undo time before sending", "Göndermeden önce geri alma süresi"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(0, 3, 5, 10).forEach { v -> PChip(delay == v, if (v == 0) tr("Off", "Kapalı") else "$v s") { onDelay(v) } } }
        MessagesSettingRow("users", tr("Contact names", "Kişi adları"), names, onNames)
        MessagesSettingRow("sort", tr("Unread first", "Okunmamış önce"), unreadFirst, onUnread)
        val sctx = androidx.compose.ui.platform.LocalContext.current
        var biz by remember { mutableStateOf(MsgPrefs.splitBusiness(sctx)) }
        var top3 by remember { mutableStateOf(MsgPrefs.topThree(sctx)) }
        MessagesSettingRow("office", tr("Businesses apart", "Kurumlar ayrı"), biz) { biz = it; MsgPrefs.setSplitBusiness(sctx, it) }
        MessagesSettingRow("pin", tr("Top 3 people on top", "En çok yazılan 3 kişi üstte"), top3) { top3 = it; MsgPrefs.setTopThree(sctx, it) }
        Text(tr("Blocked numbers", "Engellenen numaralar"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
        if (blocks.isEmpty()) Text(tr("None", "Yok"), color = T.sub, fontSize = 14.sp)
        else PButton(tr("Read their messages", "Mesajlarını oku"), compact = true, modifier = Modifier.padding(bottom = 4.dp)) { onOpenBlocked() }
        blocks.sorted().forEach { a ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("call", T.sub, 20.dp)
                Spacer(Modifier.width(12.dp))
                Text(a, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                PButton(tr("Unblock", "Engeli kaldır"), compact = true) { onUnblock(a) }
            }
        }
        Text(tr("Archived", "Arşivlenen"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
        if (archives.isEmpty()) Text(tr("None", "Yok"), color = T.sub, fontSize = 14.sp)
        archives.sorted().forEach { a ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("chat", T.sub, 20.dp)
                Spacer(Modifier.width(12.dp))
                Text(a, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                PButton(tr("Unarchive", "Arşivden çıkar"), compact = true) { onUnarchive(a) }
            }
        }
    }
}

@Composable
private fun MessagesSettingRow(icon: String, title: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, T.text, 22.dp)
        Spacer(Modifier.width(12.dp))
        Text(title, color = T.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
        PSwitch(on, onChange)
    }
}


/** Opens the number's contact, or a new contact with the number filled in. */
internal fun msgOpenContact(ctx: Context, number: String, known: Boolean) {
    val i = if (known) {
        val c = ctx.contentResolver.query(Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number)),
            arrayOf(ContactsContract.PhoneLookup._ID, ContactsContract.PhoneLookup.LOOKUP_KEY), null, null, null)?.use { if (it.moveToFirst()) it.getLong(0) to it.getString(1) else null }
        Intent(Intent.ACTION_VIEW, if (c != null) ContactsContract.Contacts.getLookupUri(c.first, c.second) else ContactsContract.Contacts.CONTENT_URI)
    } else Intent(Intent.ACTION_INSERT_OR_EDIT).setType(ContactsContract.Contacts.CONTENT_ITEM_TYPE).putExtra(ContactsContract.Intents.Insert.PHONE, number)
    runCatching { ctx.startActivity(i) }
}

/** The menu of a phone number: open its contact (or add one), call, copy. */
@Composable
internal fun MsgNumberMenu(open: Boolean, onDismiss: () -> Unit, number: String, ctx: Context, onTheme: (() -> Unit)? = null, onBubbles: (() -> Unit)? = null) {
    ThemedMenu(open, onDismiss) {
        val known = remember(number) { contactName(ctx, number) != null }
        ThemedMenuItem(if (known) tr("Open contact", "Kişiyi aç") else tr("Add contact", "Kişi ekle"), { onDismiss(); msgOpenContact(ctx, number, known) }, iconKey = "person")
        ThemedMenuItem(tr("Call", "Ara"), { onDismiss(); runCatching { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number)))) } }, iconKey = "call")
        ThemedMenuItem(tr("Copy", "Kopyala"), { onDismiss(); copyText(ctx, number) }, iconKey = "copy")
        // the conversation's own theme and bubble colours, from the name and picture too
        onTheme?.let { ThemedMenuItem(tr("Conversation theme", "Sohbet teması"), it, iconKey = "palette") }
        onBubbles?.let { ThemedMenuItem(tr("Bubble colours", "Balon renkleri"), it, iconKey = "chat") }
    }
}

/** Message text whose phone numbers open the number menu and whose links open in the browser. */
@Composable
internal fun MsgLinkedText(body: String, color: androidx.compose.ui.graphics.Color, link: androidx.compose.ui.graphics.Color, onLong: () -> Unit, onNumber: (String) -> Unit) {
    val ctx = LocalContext.current
    val links = remember(body) { MsgCore.links(body) }
    val text = remember(body, color, link) {
        androidx.compose.ui.text.buildAnnotatedString {
            append(body)
            addStyle(androidx.compose.ui.text.SpanStyle(color = color), 0, body.length)
            links.forEach { (a, b, _) -> addStyle(androidx.compose.ui.text.SpanStyle(color = link, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline), a, b) }
        }
    }
    var layout by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    Text(text, fontSize = 15.sp, onTextLayout = { layout = it }, modifier = Modifier.androidx_pointer(links, body, ctx, onLong, onNumber) { layout })
}

private fun Modifier.androidx_pointer(links: List<Triple<Int, Int, String>>, body: String, ctx: Context, onLong: () -> Unit, onNumber: (String) -> Unit,
                                      layout: () -> androidx.compose.ui.text.TextLayoutResult?): Modifier =
    this.pointerInput(links, body) {
        detectTapGestures(onLongPress = { onLong() }, onTap = { pos ->
            val off = layout()?.getOffsetForPosition(pos) ?: return@detectTapGestures
            val hit = links.firstOrNull { off >= it.first && off < it.second } ?: return@detectTapGestures
            val v = body.substring(hit.first, hit.second)
            if (hit.third == "tel") onNumber(v.trim())
            else runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(if (v.startsWith("http", true)) v else "https://$v"))) }
        })
    }

/** A picture of an MMS, decoded small; tapping opens it in a viewer. */
@Composable
internal fun MsgPicture(uri: Uri, ctx: Context) {
    // decoded once: scrolling back to a picture shows it at once, with no grey box and no new decode
    val bmp by produceState(MsgPics.cache.get(uri.toString()), uri) {
        if (value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                ctx.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, o) }
                var ss = 1; while (o.outWidth / ss > 900) ss *= 2
                ctx.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = ss }) }
            }.getOrNull()?.also { MsgPics.cache.put(uri.toString(), it) }
        }
    }
    val b = bmp
    if (b != null) androidx.compose.foundation.Image(b.asImageBitmap(), null, Modifier.widthIn(max = 240.dp).clip(RoundedCornerShape(10.dp))
        .clickable { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "image/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) } },
        contentScale = androidx.compose.ui.layout.ContentScale.FillWidth)
    else Box(Modifier.size(120.dp).clip(RoundedCornerShape(10.dp)).background(T.sub.copy(alpha = .2f)))
}

/** The MMS pictures already decoded, kept while the app runs (up to about 24 MB). */
internal object MsgPics {
    val cache = object : android.util.LruCache<String, android.graphics.Bitmap>(com.umutk.pulse.features.MemCaches.sized(24 * 1024 * 1024)) {
        override fun sizeOf(key: String, value: android.graphics.Bitmap) = value.byteCount
    }.also { com.umutk.pulse.features.MemCaches.add(it) }
}
