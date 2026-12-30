package com.umutk.pulse

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal val CT_GREEN = Color(0xFF17A566)
internal val CT_BLUE = Color(0xFF2F9BF0)
internal val CT_RED = Color(0xFFE5534B)

/** The three-page layout with the floating bar; the Windows looks keep the tab strip of their time. */
internal val ctOne get() = CtPhone.three && T.material
/** The page behind everything: pure black in the dark. */
internal val ctPage get() = if (T.material && T.dark) Color.Black else T.bg
internal val ctCard get() = if (T.material && T.dark) (if (CtPrefs.grey) Color(0xFF1C1C1E) else Color.Black) else T.panel
/** Room under a list for the floating bar. */
internal val ctEnd: Dp get() = if (ctOne) 136.dp else 88.dp
private val round: Dp get() = if (T.material) 26.dp else T.radius
private val loc: Locale get() = Locale(if (CtPrefs.lang == "tr") "tr" else "en")

/** What the recents page shows, shared with the bar above it. */
internal object CtRec {
    var filter by mutableIntStateOf(0)
    var picking by mutableStateOf(false)
    val picked = mutableStateListOf<Long>()
    var rev by mutableIntStateOf(0)
    fun stop() { picking = false; picked.clear() }
}
internal fun ctFilters() = listOf(0 to ctr("All calls", "Tüm aramalar"), 3 to ctr("Missed", "Cevapsız"), 1 to ctr("Incoming", "Gelen"), 2 to ctr("Outgoing", "Giden"), 5 to ctr("Declined", "Reddedilen"), 9 to ctr("Unknown numbers", "Bilinmeyen numaralar"))

/** The key a number is matched by: its last eight digits. */
internal fun ctKeyOf(n: String) = n.filter(Char::isDigit).takeLast(8)
internal fun ctIndex(contacts: List<CtContact>): Map<String, CtContact> = HashMap<String, CtContact>().also { m ->
    contacts.forEach { c -> c.nums.split('\n').map { it.filter(Char::isDigit) }.filter { it.length >= 4 }.forEach { m.putIfAbsent(it.takeLast(8), c) } }
}

internal fun ctLength(s: Long): String {
    val h = s / 3600; val m = s % 3600 / 60; val x = s % 60
    return if (CtPrefs.lang == "tr") listOfNotNull("$h sa".takeIf { h > 0 }, "$m dk".takeIf { m > 0 }, "$x sn".takeIf { h == 0L && (x > 0 || m == 0L) }).joinToString(" ")
    else listOfNotNull("$h h".takeIf { h > 0 }, "$m min".takeIf { m > 0 }, "$x sec".takeIf { h == 0L && (x > 0 || m == 0L) }).joinToString(" ")
}
private fun dayOf(t: Long): Long = Calendar.getInstance().run { timeInMillis = t; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0); timeInMillis }
private fun dayName(day: Long): String {
    val today = dayOf(System.currentTimeMillis()); val yesterday = Calendar.getInstance().run { timeInMillis = today; add(Calendar.DAY_OF_MONTH, -1); timeInMillis }
    return when (day) {
        today -> ctr("Today", "Bugün"); yesterday -> ctr("Yesterday", "Dün")
        else -> SimpleDateFormat(if (CtPrefs.lang == "tr") "d MMMM EEEE" else "EEEE, MMMM d", loc).format(Date(day))
    }
}
private fun clock(ctx: Context, t: Long) = android.text.format.DateFormat.getTimeFormat(ctx).format(Date(t))
private fun missed(t: Int) = t == CallLog.Calls.MISSED_TYPE
private fun kindName(c: CtCall): String = when (c.type) {
    1, 7 -> ctr("Incoming call", "Gelen arama"); 2 -> if (c.secs == 0L) ctr("Outgoing, no answer", "Giden, yanıt yok") else ctr("Outgoing call", "Giden arama"); 3 -> ctr("Missed call", "Cevapsız arama")
    4 -> ctr("Voicemail", "Sesli mesaj"); 5 -> ctr("Declined", "Reddedildi"); 6 -> ctr("Blocked", "Engellendi"); else -> ctr("Call", "Arama")
} + if (c.secs > 0) ", " + ctLength(c.secs) else ""
private fun kindIcon(t: Int) = when (t) { 2 -> "callOut"; 3 -> "callMissed"; 4 -> "voicemail"; 5, 6 -> "prohibited"; else -> "callIn" }

private fun start(ctx: Context, i: Intent): Boolean = runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
internal fun ctWrite(ctx: Context, n: String) { start(ctx, Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(n)))) }
internal fun ctCanVideo(ctx: Context) = ctInstalled(ctx, "com.whatsapp") || ctInstalled(ctx, "com.google.android.apps.tachyon")
/** A video call: WhatsApp when the person is there, else Google Meet. */
internal fun ctVideo(ctx: Context, n: String) {
    val type = "vnd.android.cursor.item/vnd.com.whatsapp.video.call"
    val row = if (ctInstalled(ctx, "com.whatsapp")) runCatching {
        ctx.contentResolver.query(ContactsContract.Data.CONTENT_URI, arrayOf(ContactsContract.Data._ID, ContactsContract.Data.DATA1), ContactsContract.Data.MIMETYPE + "=?", arrayOf(type), null)?.use { c ->
            var id = 0L; while (id == 0L && c.moveToNext()) if (ctKeyOf(c.getString(1).orEmpty().substringBefore('@')) == ctKeyOf(n)) id = c.getLong(0); id
        }
    }.getOrNull() ?: 0L else 0L
    if (row > 0 && start(ctx, Intent(Intent.ACTION_VIEW).setDataAndType(Uri.withAppendedPath(ContactsContract.Data.CONTENT_URI, "$row"), type).setPackage("com.whatsapp"))) return
    if (start(ctx, Intent("com.google.android.apps.tachyon.action.CALL", Uri.parse("tel:" + Uri.encode(n))).setPackage("com.google.android.apps.tachyon"))) return
    Toast.makeText(ctx, ctr("No video call app for this number", "Bu numara için görüntülü arama uygulaması yok"), Toast.LENGTH_SHORT).show()
}

/** Call recordings the phone has already made (its own recorder's folder), matched to a call by their time. */
private class CtTape(val at: Long, val uri: Uri)
private fun tapes(ctx: Context): List<CtTape> = runCatching {
    val out = ArrayList<CtTape>(); val stamp = Regex("(\\d{6}|\\d{8})[_-]?(\\d{6})")
    @Suppress("DEPRECATION") val path = MediaStore.Audio.Media.DATA
    ctx.contentResolver.query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.DISPLAY_NAME, MediaStore.Audio.Media.DATE_MODIFIED, MediaStore.Audio.Media.DURATION),
        "$path LIKE ? OR $path LIKE ? OR $path LIKE ?", arrayOf("%/Recordings/Call/%", "%/Call/%", "%/CallRecord%"), null)?.use { c ->
        while (c.moveToNext()) {
            val m = stamp.findAll(c.getString(1).orEmpty()).lastOrNull()
            val named = m?.let { runCatching { SimpleDateFormat(if (it.groupValues[1].length == 6) "yyMMddHHmmss" else "yyyyMMddHHmmss", Locale.US).apply { isLenient = false }.parse(it.groupValues[1] + it.groupValues[2])?.time }.getOrNull() }
            out += CtTape(named ?: (c.getLong(2) * 1000 - c.getLong(3)), android.content.ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, c.getLong(0)))
        }
    }
    out.sortedBy { it.at }
}.getOrDefault(emptyList())
private fun List<CtTape>.of(c: CtCall): Uri? = if (c.secs <= 0) null else firstOrNull { it.at >= c.date - 3000 && it.at <= c.date + c.secs * 1000 + 60_000 }?.uri
private fun hear(ctx: Context, u: Uri) { start(ctx, Intent(Intent.ACTION_VIEW).setDataAndType(u, "audio/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }

/** The call list, read again when something changes; null while there is no permission. */
@Composable
private fun rememberCalls(max: Int = 1000): Pair<List<CtCall>?, () -> Unit> {
    val ctx = LocalContext.current
    fun has() = ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED
    var ok by remember { mutableStateOf(has()) }
    val want = remember { arrayOf(Manifest.permission.READ_CALL_LOG, Manifest.permission.WRITE_CALL_LOG, if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { ok = has() }
    LaunchedEffect(Unit) { if (!ok) ask.launch(want) }
    // a call made meanwhile is in the list when the page comes back
    androidx.compose.runtime.DisposableEffect(ok) {
        val o = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) { override fun onChange(self: Boolean) { CtRec.rev++ } }
        if (ok) runCatching { ctx.contentResolver.registerContentObserver(CallLog.Calls.CONTENT_URI, true, o) }
        onDispose { runCatching { ctx.contentResolver.unregisterContentObserver(o) } }
    }
    val calls by produceState<List<CtCall>?>(null, ok, CtRec.rev) { value = if (ok) withContext(Dispatchers.IO) { ctLoadCalls(ctx, max) } else null }
    return (if (ok) calls ?: emptyList() else null) to { ask.launch(want) }
}

private fun cardShape(first: Boolean, last: Boolean): Shape = RoundedCornerShape(if (first) round else 0.dp, if (first) round else 0.dp, if (last) round else 0.dp, if (last) round else 0.dp)
private fun Modifier.card(sh: Shape): Modifier = this.clip(sh).background(ctCard).then(if (T.material && !(T.dark && !CtPrefs.grey)) Modifier else Modifier.border(1.dp, if (T.material) T.line.copy(alpha = .45f) else T.line, sh))

@Composable
private fun Disc(icon: String, fill: Color, ink: Color, size: Dp = 46.dp, onClick: () -> Unit) {
    val sh: Shape = if (T.material) CircleShape else RoundedCornerShape(T.radius)
    Box(Modifier.size(size).clip(sh).background(fill).clickable(onClick = onClick), contentAlignment = Alignment.Center) { PIcon(icon, ink, size * .46f) }
}

/** Keypad, recents and contacts on one rounded bar that floats over the list. */
@Composable
internal fun CtPhoneBar(tab: Int, modifier: Modifier = Modifier, onTab: (Int) -> Unit) {
    val glass = if (T.dark) Color(0xF22A2A2C) else Color(0xF7FFFFFF)
    Box(modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(ctPage.copy(alpha = 0f), ctPage.copy(alpha = .9f)))).navigationBarsPadding().padding(top = 28.dp, bottom = 12.dp), contentAlignment = Alignment.Center) {
        Row(Modifier.clip(RoundedCornerShape(36.dp)).background(glass).then(if (T.dark) Modifier else Modifier.border(1.dp, T.line, RoundedCornerShape(36.dp))).padding(4.dp)) {
            listOf(Triple(3, "dialpad" to "dialpad", ctr("Keypad", "Tuşlar")), Triple(4, "callMove" to "callMoveFill", ctr("Recents", "Aramalar")), Triple(0, "person" to "personFill", ctr("Contacts", "Kişiler"))).forEach { (i, ic, name) ->
                val on = if (i == 0) tab in 0..2 else tab == i
                Column(Modifier.width(92.dp).clip(RoundedCornerShape(32.dp)).background(if (on) (if (T.dark) Color(0xFF4A4A4D) else Color(0xFFE9E9EC)) else Color.Transparent).clickable { onTab(i) }.padding(vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    PIcon(if (on) ic.second else ic.first, if (on) T.text else T.sub, 22.dp)
                    Text(name, color = if (on) T.text else T.sub, fontSize = 12.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                }
            }
        }
    }
}

/** Above the contact list: favourites, the people called most, groups. */
@Composable
internal fun CtContactsTop(contacts: List<CtContact>, onOpen: (Long) -> Unit, onTab: (Int) -> Unit) {
    val ctx = LocalContext.current
    val often by produceState(emptyList<CtContact>(), contacts, CtRec.rev) {
        value = withContext(Dispatchers.IO) {
            val idx = ctIndex(contacts); val since = System.currentTimeMillis() - 60L * 86400_000
            ctLoadCalls(ctx, 500).filter { it.date > since && it.type != 6 }.mapNotNull { idx[ctKeyOf(it.number)] }.groupingBy { it.id }.eachCount().entries.sortedByDescending { it.value }.take(4).mapNotNull { e -> contacts.firstOrNull { it.id == e.key } }
        }
    }
    @Composable fun line(icon: String, fill: Color, name: String, go: () -> Unit) = Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp).card(RoundedCornerShape(round)).clickable(onClick = go).padding(18.dp, 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(fill), contentAlignment = Alignment.Center) { PIcon(icon, Color.White, 20.dp) }
        Text(name, color = T.text, fontSize = 17.sp, modifier = Modifier.padding(start = 16.dp))
    }
    Column(Modifier.fillMaxWidth()) {
        line("starAdd", Color(0xFFF5A83B), ctr("Favourites", "Favoriler")) { onTab(1) }
        line("peopleFill", Color(0xFF8E8E93), ctr("Groups", "Gruplar")) { onTab(2) }
        if (often.isNotEmpty()) {
            Head(ctr("Frequently contacted", "Sık görüşülenler"))
            often.forEachIndexed { i, c ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp).card(cardShape(i == 0, i == often.lastIndex)).clickable { onOpen(c.id) }) {
                    Row(Modifier.fillMaxWidth().padding(18.dp, 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        CtAvatar(c.photo, c.display, 38.dp)
                        Text(c.label(), color = T.text, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 16.dp))
                    }
                    if (i < often.lastIndex) Line(72.dp)
                }
            }
        }
    }
}

@Composable private fun Head(t: String) = Text(t, color = T.sub, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 28.dp, top = 18.dp, bottom = 6.dp))
@Composable private fun Line(from: Dp = 18.dp) = Box(Modifier.fillMaxWidth().padding(start = from, end = 18.dp).height(1.dp).background(T.line.copy(alpha = if (T.dark) .35f else .7f)))

private sealed interface Row1 { class Day(val t: Long) : Row1; class One(val c: CtCall, val ids: List<Long>, val first: Boolean, val last: Boolean) : Row1 }

/** The calls in rows by day; a run of calls with one number is one row. */
private fun rowsOf(l: List<CtCall>, group: Boolean): List<Row1> {
    val runs = ArrayList<Pair<CtCall, ArrayList<Long>>>()
    l.forEach { c ->
        val p = runs.lastOrNull()
        if (group && p != null && c.number.isNotBlank() && ctKeyOf(p.first.number) == ctKeyOf(c.number) && c.number.length == p.first.number.length && missed(p.first.type) == missed(c.type) && dayOf(p.first.date) == dayOf(c.date)) p.second += c.id
        else runs += c to arrayListOf(c.id)
    }
    val out = ArrayList<Row1>()
    runs.forEachIndexed { i, (c, ids) ->
        val d = dayOf(c.date); val first = i == 0 || dayOf(runs[i - 1].first.date) != d
        if (first) out += Row1.Day(d)
        out += Row1.One(c, ids, first, i == runs.lastIndex || dayOf(runs[i + 1].first.date) != d)
    }
    return out
}

@Composable
internal fun CtRecents(contacts: List<CtContact>, onOpen: (Long) -> Unit, onHistory: (String, String) -> Unit, q: String = "") {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val call = rememberCtCaller()
    val (all, ask) = rememberCalls()
    BackHandler(CtRec.picking && !ctCover) { CtRec.stop() }
    if (all == null) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Disc("callMove", ctAcc, onAccent(ctAcc), 72.dp, ask) }; return }
    val byNum = remember(contacts) { ctIndex(contacts) }
    val tape by produceState(emptyList<CtTape>(), CtRec.rev) { value = withContext(Dispatchers.IO) { tapes(ctx) } }
    val list = remember(all, q, byNum, CtRec.filter, CtPhone.hideBlocked, CtPhone.hideOther) {
        val d = q.filter(Char::isDigit)
        all.filter { c ->
            (!CtPhone.hideBlocked || c.type != 6) && (!CtPhone.hideOther || !c.other) &&
                when (CtRec.filter) { 0 -> true; 9 -> byNum[ctKeyOf(c.number)] == null; 1 -> c.type == 1 || c.type == 7; 5 -> c.type == 5 || c.type == 6; else -> c.type == CtRec.filter } &&
                (q.isBlank() || (c.name ?: "").contains(q.trim(), true) || (d.isNotEmpty() && c.number.filter(Char::isDigit).contains(d)) || byNum[ctKeyOf(c.number)]?.let { ctMatch(it, q) } == true)
        }
    }
    val rows = remember(list, CtPhone.group) { rowsOf(list, CtPhone.group) }
    fun nameOf(c: CtCall) = byNum[ctKeyOf(c.number)]?.label() ?: c.name ?: c.number.ifBlank { ctr("Private number", "Gizli numara") }
    var open by remember { mutableStateOf(0L) }
    var sure by remember { mutableStateOf(false) }
    val writeAsk = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) sure = true }
    if (sure) WinAlert({ sure = false }, containerColor = T.panel, warn = true, title = { Text(ctr("Delete ${CtRec.picked.size} calls?", "${CtRec.picked.size} arama silinsin mi?"), color = T.text) },
        confirmButton = { Disc("delete", Color.Transparent, CT_RED) { sure = false; val ids = CtRec.picked.toList(); CtRec.stop(); scope.launch { withContext(Dispatchers.IO) { ctDropCalls(ctx, ids) }; CtRec.rev++ } } },
        dismissButton = { Disc("close", Color.Transparent, T.sub) { sure = false } })
    Column(Modifier.fillMaxSize()) {
        if (CtRec.picking) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Disc("close", Color.Transparent, T.text) { CtRec.stop() }
            Text("${CtRec.picked.size}", color = T.text, fontSize = 18.sp, modifier = Modifier.weight(1f).padding(start = 8.dp))
            Disc("selectAll", Color.Transparent, T.text) { val ids = list.map { it.id }; if (CtRec.picked.size == ids.size) CtRec.picked.clear() else { CtRec.picked.clear(); CtRec.picked.addAll(ids) } }
            Disc("delete", Color.Transparent, if (CtRec.picked.isEmpty()) T.sub else CT_RED) {
                if (CtRec.picked.isNotEmpty()) { if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.WRITE_CALL_LOG) == PackageManager.PERMISSION_GRANTED) sure = true else writeAsk.launch(Manifest.permission.WRITE_CALL_LOG) }
            }
        }
        if (rows.isEmpty()) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { PIcon("callMove", T.sub, 48.dp) }; return@Column }
        // a missed call of today that was never returned
        val back = remember(all, CtPhone.seen) { all.firstOrNull { it.type != 6 }?.takeIf { missed(it.type) && it.date > CtPhone.seen && it.number.isNotBlank() && dayOf(it.date) == dayOf(System.currentTimeMillis()) } }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = ctEnd)) {
            if (back != null && q.isBlank() && CtRec.filter == 0 && !CtRec.picking) item(key = "missed") {
                Box(Modifier.fillMaxWidth().padding(horizontal = 48.dp, vertical = 12.dp).card(RoundedCornerShape(round))) {
                    Column(Modifier.fillMaxWidth().padding(24.dp, 26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(ctr("Missed call from ${nameOf(back)}", "Cevapsız arama: ${nameOf(back)}"), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val sh = RoundedCornerShape(if (T.material) 24.dp else T.radius)
                        Text(ctr("Call back", "Geri ara"), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp).clip(sh).background(ctAcc.copy(alpha = .16f)).border(1.dp, ctAcc.copy(alpha = .5f), sh).clickable { call(back.number) }.padding(20.dp, 9.dp))
                    }
                    Box(Modifier.align(Alignment.TopEnd).padding(10.dp)) { Disc("close", T.sub.copy(alpha = .2f), T.text, 28.dp) { CtPhone.seen = back.date; CtPhone.save(ctx) } }
                }
            }
            items(rows.size, key = { i -> when (val r = rows[i]) { is Row1.Day -> "d${r.t}"; is Row1.One -> "c${r.c.id}_${r.c.date}" } }) { i ->
                when (val r = rows[i]) {
                    is Row1.Day -> Head(dayName(r.t))
                    is Row1.One -> {
                        val c = r.c; val known = byNum[ctKeyOf(c.number)]; val name = nameOf(c)
                        val title = if (r.ids.size > 1) "$name (${r.ids.size})" else name
                        val on = open == c.id && !CtRec.picking
                        val bad = missed(c.type)
                        val sel = r.ids.first() in CtRec.picked
                        fun flip() { if (sel) CtRec.picked.removeAll(r.ids) else CtRec.picked.addAll(r.ids.filter { it !in CtRec.picked }) }
                        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp).card(cardShape(r.first, r.last)).then(if (sel) Modifier.background(ctAcc.copy(alpha = .16f)) else Modifier)
                            .pointerInput(c.id, r.ids.size) { detectTapGestures(onLongPress = { if (!CtRec.picking) CtRec.picking = true; flip() }, onTap = { if (CtRec.picking) flip() else open = if (open == c.id) 0L else c.id }) }.animateContentSize()) {
                            if (!on) Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                PIcon(if (sel) "check" else kindIcon(c.type), if (sel) ctAcc else if (bad) CT_RED else T.sub, 20.dp)
                                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                                    Text(title, color = T.text, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (CtPhone.details) Text(listOfNotNull(c.number.takeIf { it.isNotBlank() && it != name }, ctLength(c.secs).takeIf { c.secs > 0 }).joinToString("  ·  "), color = T.sub, fontSize = 12.sp, maxLines = 1)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(clock(ctx, c.date), color = if (bad) CT_RED else T.sub, fontSize = 14.sp, fontWeight = if (bad) FontWeight.Bold else FontWeight.Normal)
                                    if (tape.of(c) != null) PIcon("micFill", T.sub, 14.dp)
                                }
                            } else Column(Modifier.fillMaxWidth().padding(20.dp, 16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(title, color = T.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (c.number.isNotBlank() && c.number != name) Text(c.number, color = T.sub, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Box(Modifier.clip(CircleShape).clickable(enabled = known != null) { known?.let { onOpen(it.id) } }) { CtAvatar(known?.photo, name, 46.dp) }
                                }
                                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) { PIcon(kindIcon(c.type), if (bad) CT_RED else T.sub, 16.dp); Text(kindName(c), color = if (bad) CT_RED else T.sub, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp)) }
                                        Text(clock(ctx, c.date), color = T.sub, fontSize = 14.sp)
                                    }
                                    tape.of(c)?.let { u -> Disc("micFill", Color.Transparent, T.text) { hear(ctx, u) } }
                                }
                                if (c.number.isNotBlank()) Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    val face = if (T.dark) Color.Black else T.bg
                                    Disc("phFill", face, CT_GREEN) { call(c.number) }
                                    Disc("chatFill", face, CT_BLUE) { ctWrite(ctx, c.number) }
                                    if (remember { ctCanVideo(ctx) }) Disc("videoFill", face, CT_GREEN) { ctVideo(ctx, c.number) }
                                    Disc("bullets", face, T.text) { onHistory(c.number, name) }
                                }
                            }
                            if (!r.last) Line()
                        }
                    }
                }
            }
        }
    }
}

internal fun ctDropCalls(ctx: Context, ids: List<Long>) { ids.chunked(200).forEach { l -> runCatching { ctx.contentResolver.delete(CallLog.Calls.CONTENT_URI, "_id IN (${l.joinToString(",")})", null) } } }

/** Every call with one number. */
@Composable
internal fun CtHistory(number: String, name: String, contacts: List<CtContact>, onBack: () -> Unit, onOpen: (Long) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val (phone, _) = rememberCalls(5000)
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { CtWaCalls.refresh(ctx.applicationContext) } }
    val wa = CtWaCalls.list; val all = remember(phone, wa) { phone?.let { CtWaCalls.join(it, wa) } }
    val known = remember(contacts) { ctIndex(contacts)[ctKeyOf(number)] }
    val keys = remember(known) { (known?.nums?.split('\n')?.map { ctKeyOf(it) }?.filter { it.isNotEmpty() }.orEmpty() + ctKeyOf(number)).toSet() }
    val list = remember(all, keys) { all.orEmpty().filter { ctKeyOf(it.number) in keys } }
    val rows = remember(list) { rowsOf(list, false) }
    val tape by produceState(emptyList<CtTape>()) { value = withContext(Dispatchers.IO) { tapes(ctx) } }
    var sure by remember { mutableStateOf("") }
    val writeAsk = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) sure = "delete" }
    if (sure.isNotEmpty()) WinAlert({ sure = "" }, containerColor = T.panel, warn = true, title = { Text(if (sure == "block") ctr("Block $number?", "$number engellensin mi?") else ctr("Delete ${list.count { !it.wa }} calls?", "${list.count { !it.wa }} arama silinsin mi?"), color = T.text) },
        confirmButton = { Disc(if (sure == "block") "prohibited" else "delete", Color.Transparent, CT_RED) {
            if (sure == "block") Toast.makeText(ctx, if (CtPhone.block(ctx, number)) ctr("Blocked", "Engellendi") else ctr("Failed", "Başarısız"), Toast.LENGTH_SHORT).show()
            else scope.launch { withContext(Dispatchers.IO) { ctDropCalls(ctx, list.filter { !it.wa }.map { it.id }) }; CtRec.rev++; onBack() }
            sure = ""
        } }, dismissButton = { Disc("close", Color.Transparent, T.sub) { sure = "" } })
    Box(Modifier.fillMaxSize().background(ctPage)) {
        Column(Modifier.fillMaxSize()) {
            CtTopBar("", onBack) { }
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                CtAvatar(known?.photo, name, 48.dp)
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(known?.label() ?: name, color = T.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(listOfNotNull(number.takeIf { it != name }, ctLength(list.sumOf { it.secs }).takeIf { list.any { c -> c.secs > 0 } }).joinToString("  ·  "), color = T.sub, fontSize = 14.sp, maxLines = 1)
                }
                if (known != null) Disc("info", Color.Transparent, T.text) { onOpen(known.id) }
                else Disc("add", Color.Transparent, T.text) { start(ctx, Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI).setClass(ctx, ContactsActivity::class.java).putExtra(ContactsContract.Intents.Insert.PHONE, number)) }
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 120.dp)) {
                items(rows.size) { i ->
                    when (val r = rows[i]) {
                        is Row1.Day -> Head(dayName(r.t))
                        is Row1.One -> Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp).card(cardShape(r.first, r.last))) {
                            val ink = if (missed(r.c.type)) CT_RED else if (r.c.type == 2) (if (T.dark) Color(0xFF5BE0A3) else Color(0xFF0B7A47)) else T.sub
                            Row(Modifier.fillMaxWidth().padding(20.dp, 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(clock(ctx, r.c.date), color = T.text, fontSize = 18.sp)
                                    Row(verticalAlignment = Alignment.CenterVertically) { PIcon(kindIcon(r.c.type), ink, 16.dp); Text(kindName(r.c), color = ink, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp)) }
                                }
                                if (r.c.wa) { if (r.c.video) PIcon("video", T.sub, 18.dp); Box(Modifier.padding(start = 10.dp)) { PIcon("chat", T.sub, 18.dp) } }
                                else tape.of(r.c)?.let { u -> Box(Modifier.width(1.dp).height(24.dp).background(T.line)); Disc("micFill", Color.Transparent, T.text) { hear(ctx, u) } }
                            }
                            if (!r.last) Line()
                        }
                    }
                }
            }
        }
        val sh = RoundedCornerShape(if (T.material) 32.dp else T.radius)
        Row(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 14.dp).clip(sh).background(if (T.dark) Color(0xF22A2A2C) else ctCard).border(1.dp, T.line.copy(alpha = .4f), sh).padding(horizontal = 10.dp, vertical = 4.dp)) {
            @Composable fun act(icon: String, t: String, go: () -> Unit) = Column(Modifier.width(72.dp).clip(sh).clickable(onClick = go).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) { PIcon(icon, T.text, 22.dp); Text(t, color = T.text, fontSize = 12.sp, maxLines = 1) }
            act("share", ctr("Share", "Paylaş")) { start(ctx, Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, if (number == name) number else "$name\n$number"), null)) }
            if (CtPhone.isDefault(ctx)) act("prohibited", ctr("Block", "Engelle")) { sure = "block" }
            act("delete", ctr("Delete", "Sil")) { if (list.any { !it.wa }) { if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.WRITE_CALL_LOG) == PackageManager.PERMISSION_GRANTED) sure = "delete" else writeAsk.launch(Manifest.permission.WRITE_CALL_LOG) } }
        }
    }
}

// ------------------------------------------------------------------------------------------------------------ recap

/** One bar per value in a single colour; the chosen bar (the highest at first) names itself above. */
@Composable
private fun Bars(title: String, v: List<Long>, say: (Int) -> String, axis: (Int) -> String) {
    val top = (v.maxOrNull() ?: 0L).coerceAtLeast(1)
    var at by remember(v) { mutableIntStateOf(v.indexOf(v.maxOrNull())) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp).card(RoundedCornerShape(round)).padding(20.dp, 16.dp)) {
        Text(title, color = T.sub, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(say(at), color = T.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 2.dp, bottom = 12.dp))
        Row(Modifier.fillMaxWidth().height(96.dp)) {
            v.forEachIndexed { i, x ->
                Box(Modifier.weight(1f).fillMaxHeight().pointerInput(v, i) { detectTapGestures { at = i } }.padding(horizontal = 1.dp), contentAlignment = Alignment.BottomCenter) {
                    val r = if (T.material) 4.dp else 0.dp
                    Box(Modifier.fillMaxWidth().fillMaxHeight((x.toFloat() / top).coerceIn(.015f, 1f)).clip(RoundedCornerShape(topStart = r, topEnd = r)).background(if (x == 0L) T.line else ctAcc.copy(alpha = if (i == at) 1f else .45f)))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) { v.indices.forEach { i -> Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { val t = axis(i); if (t.isNotEmpty()) Text(t, color = T.sub, fontSize = 10.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Visible) } } }
    }
}

/** The recap: how long, with whom and when, for a week, a month, a year or everything. */
@Composable
internal fun CtStats(contacts: List<CtContact>, onBack: () -> Unit, onHistory: (String, String) -> Unit) {
    val ctx = LocalContext.current
    val (phone, ask) = rememberCalls(20000)
    val waOn = CtWaCalls.on; val wa = CtWaCalls.list
    LaunchedEffect(waOn) {
        val why = withContext(Dispatchers.IO) { CtWaCalls.refresh(ctx.applicationContext) } ?: return@LaunchedEffect
        if (CtWaCalls.list.isEmpty()) CtWaCalls.set(ctx, false)
        Toast.makeText(ctx, when (why) { "root" -> ctr("Root access is needed", "Root erişimi gerekli"); "space" -> ctr("Not enough free space", "Yeterli boş alan yok"); else -> ctr("No calls found in WhatsApp", "WhatsApp'ta arama bulunamadı") }, Toast.LENGTH_SHORT).show()
    }
    val all = remember(phone, wa) { phone?.let { CtWaCalls.join(it, wa) } }
    var days by remember { mutableIntStateOf(30) }
    var pick by remember { mutableStateOf(false) }
    val spans = listOf(7 to ctr("Last 7 days", "Son 7 gün"), 30 to ctr("Last 30 days", "Son 30 gün"), 365 to ctr("Last year", "Son 1 yıl"), 0 to ctr("All time", "Tüm zamanlar"))
    if (pick) SetPickDialog(ctr("Period", "Dönem"), spans, days, { days = it }, { pick = false })
    Column(Modifier.fillMaxSize().background(ctPage)) {
        CtTopBar(ctr("Recap", "Özet"), onBack) { Disc("filter", Color.Transparent, T.text) { pick = true } }
        if (all == null) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Disc("histogram", ctAcc, onAccent(ctAcc), 72.dp, ask) }; return@Column }
        val byNum = remember(contacts) { ctIndex(contacts) }
        val now = remember(all) { System.currentTimeMillis() }
        val span = days * 86400_000L
        val l = remember(all, days) { all.filter { it.type != 6 && (days == 0 || it.date > now - span) } }
        val before = remember(all, days) { if (days == 0) 0L else all.filter { it.type != 6 && it.date > now - 2 * span && it.date <= now - span }.sumOf { it.secs } }
        fun nameOf(c: CtCall) = byNum[ctKeyOf(c.number)]?.label() ?: c.name ?: c.number.ifBlank { ctr("Private number", "Gizli numara") }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
            val total = l.sumOf { it.secs }
            Column(Modifier.fillMaxWidth().clickable { pick = true }.padding(28.dp, 10.dp)) {
                Text(spans.first { it.first == days }.second, color = T.sub, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(ctLength(total), color = T.text, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                val change = if (before > 0) ((total - before) * 100 / before).toInt() else null
                Text(listOfNotNull(ctr("${l.size} calls", "${l.size} arama"), change?.let { ctr("${if (it >= 0) "+" else ""}$it% on the period before", "önceki döneme göre ${if (it >= 0) "+" else ""}%$it") }).joinToString("  ·  "), color = T.sub, fontSize = 14.sp)
            }
            if (remember { ctWaInstalled(ctx) }) Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp).card(RoundedCornerShape(round))) {
                CtSwitch("chat", if (CtWaCalls.busy) "WhatsApp…" else "WhatsApp", waOn) { CtWaCalls.set(ctx, it) }
            }
            if (l.isEmpty()) return@Column
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp).card(RoundedCornerShape(round)).padding(vertical = 14.dp)) {
                listOf(Triple("callIn", ctr("Incoming", "Gelen"), l.filter { it.type == 1 || it.type == 7 }), Triple("callOut", ctr("Outgoing", "Giden"), l.filter { it.type == 2 }), Triple("callMissed", ctr("Missed", "Cevapsız"), l.filter { it.type == 3 })).forEach { (ic, t, x) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        PIcon(ic, if (ic == "callMissed") CT_RED else T.sub, 20.dp)
                        Text("${x.size}", color = T.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(t, color = T.sub, fontSize = 12.sp)
                        if (ic != "callMissed") Text(ctLength(x.sumOf { it.secs }), color = T.sub, fontSize = 12.sp)
                    }
                }
            }
            val people = remember(l) { l.filter { it.number.isNotBlank() }.groupBy { c -> byNum[ctKeyOf(c.number)]?.id?.let { "c$it" } ?: ctKeyOf(c.number) }.values.map { it to it.sumOf { c -> c.secs } }.sortedWith(compareByDescending<Pair<List<CtCall>, Long>> { it.second }.thenByDescending { it.first.size }).take(5) }
            if (people.isNotEmpty()) {
                Head(ctr("Talked most with", "En çok konuşulanlar"))
                val best = people.first().second.coerceAtLeast(1)
                people.forEachIndexed { i, (cs, secs) ->
                    val n = nameOf(cs.first())
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp).card(cardShape(i == 0, i == people.lastIndex)).clickable { onHistory((cs.firstOrNull { !it.wa } ?: cs.first()).number, n) }.padding(18.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        CtAvatar(byNum[ctKeyOf(cs.first().number)]?.photo, n, 38.dp)
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            Row { Text(n, color = T.text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)); Text(ctLength(secs) + "  ·  ${cs.size}", color = T.sub, fontSize = 13.sp) }
                            val chat = cs.filter { it.wa }
                            if (chat.isNotEmpty()) Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                @Composable fun part(icon: String, x: List<CtCall>) { PIcon(icon, T.sub, 13.dp); Text(ctLength(x.sumOf { it.secs }) + "  ·  ${x.size}", color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(start = 5.dp, end = 14.dp)) }
                                if (chat.size < cs.size) part("phone", cs.filter { !it.wa }); part("chat", chat)
                            }
                            Box(Modifier.padding(top = 6.dp).fillMaxWidth((secs.toFloat() / best).coerceIn(.02f, 1f)).height(4.dp).clip(RoundedCornerShape(if (T.material) 2.dp else 0.dp)).background(ctAcc))
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            val hours = remember(l) { LongArray(24).also { a -> val k = Calendar.getInstance(); l.forEach { k.timeInMillis = it.date; a[k.get(Calendar.HOUR_OF_DAY)]++ } }.toList() }
            Bars(ctr("Time of day", "Günün saati"), hours, { i -> "%02d:00  ·  ".format(i) + ctr("${hours[i]} calls", "${hours[i]} arama") }, { if (it % 6 == 0) "%02d".format(it) else "" })
            // Monday first
            val week = remember(l) { LongArray(7).also { a -> val k = Calendar.getInstance(); l.forEach { k.timeInMillis = it.date; a[(k.get(Calendar.DAY_OF_WEEK) + 5) % 7] += it.secs } }.toList() }
            val dn = remember(CtPrefs.lang) { java.text.DateFormatSymbols(loc).let { s -> (0..6).map { s.weekdays[(it + 1) % 7 + 1] to s.shortWeekdays[(it + 1) % 7 + 1] } } }
            Bars(ctr("Day of the week", "Haftanın günü"), week, { dn[it].first + "  ·  " + ctLength(week[it]) }, { dn[it].second })
            Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp).card(RoundedCornerShape(round)).padding(vertical = 6.dp)) {
                @Composable fun fact(t: String, v: String) = Row(Modifier.fillMaxWidth().padding(20.dp, 9.dp)) { Text(t, color = T.sub, fontSize = 14.sp, modifier = Modifier.weight(1f)); Text(v, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                val talks = l.filter { it.secs > 0 }
                talks.maxByOrNull { it.secs }?.let { fact(ctr("Longest call", "En uzun arama"), ctLength(it.secs)); fact(ctr("With", "Kiminle"), nameOf(it)) }
                if (talks.isNotEmpty()) fact(ctr("Average call", "Ortalama arama"), ctLength(total / talks.size))
                l.groupBy { dayOf(it.date) }.maxByOrNull { it.value.sumOf { c -> c.secs } }?.let { fact(ctr("Busiest day", "En yoğun gün"), dayName(it.key)) }
                fact(ctr("Different numbers", "Farklı numara"), "${l.map { ctKeyOf(it.number) }.filter { it.isNotEmpty() || wa.isEmpty() }.distinct().size}")
                val chat = l.filter { it.wa }
                if (chat.isNotEmpty()) {
                    fun sum(x: List<CtCall>) = ctLength(x.sumOf { it.secs }) + "  ·  ${x.size}"
                    fact(ctr("Phone calls", "Telefon aramaları"), sum(l.filter { !it.wa })); fact(ctr("WhatsApp, voice", "WhatsApp, sesli"), sum(chat.filter { !it.video })); fact(ctr("WhatsApp, video", "WhatsApp, görüntülü"), sum(chat.filter { it.video }))
                }
            }
        }
    }
}
