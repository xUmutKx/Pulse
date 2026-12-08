package com.umutk.pulse.watch.apps

import android.app.RemoteInput
import android.content.Intent
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.input.RemoteInputIntentHelper
import com.umutk.pulse.watch.link.PhoneLink
import com.umutk.pulse.watch.ui.Chip
import com.umutk.pulse.watch.ui.Header
import com.umutk.pulse.watch.ui.IconTile
import com.umutk.pulse.watch.ui.Page
import com.umutk.pulse.watch.ui.T
import com.umutk.pulse.watch.ui.W
import com.umutk.pulse.watch.ui.tick
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Date

// ---- Messages: the phone's SMS on the watch (conversations, the messages as bubbles, an answer by voice, keys or a quick reply) -------------------

private val GREEN = Color(0xFF00C853)
private val QUICK = listOf("OK 👍", "On my way", "Call you later", "Yes", "No", "Thanks!", "Tamam", "Geliyorum", "Sonra ararım")

private fun whenText(c: android.content.Context, t: Long): String =
    if (System.currentTimeMillis() - t < 86_400_000L) DateFormat.getTimeFormat(c).format(Date(t)) else DateFormat.format("d MMM", t).toString()

private fun initials(n: String) = n.trim().split(' ').filter { it.isNotEmpty() }.take(2).joinToString("") { it.take(1).uppercase() }.ifEmpty { "#" }

@Composable
fun MessagesScreen() = NeedsLink {
    val ctx = LocalContext.current
    var threads by remember { mutableStateOf<List<JSONObject>?>(null) }
    var err by remember { mutableStateOf("") }
    var open by remember { mutableStateOf<JSONObject?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(reload) {
        while (true) {
            val r = PhoneLink.tryAsk(ctx, "sms_threads")
            if (r == null) err = PhoneLink.error.ifEmpty { "No phone" }
            else { err = r.optString("err"); val a = r.optJSONArray("items"); threads = (0 until (a?.length() ?: 0)).map { a!!.getJSONObject(it) } }
            delay(20_000L)
        }
    }
    val o = open
    if (o != null) { Conversation(o) { open = null; reload++ }; return@NeedsLink }
    Page(showTime = false) {
        ScalingLazyColumn(Modifier.fillMaxSize()) {
            item { Header("Messages") }
            if (err.isNotEmpty()) item { T(err, color = W.sub, size = 12.sp, align = TextAlign.Center) }
            val l = threads
            if (l == null && err.isEmpty()) item { T("…", color = W.sub) }
            l?.let { list ->
                items(list) { t ->
                    val unread = t.optInt("u") > 0
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(if (unread) Color(0xFF0F2A1A) else W.card).clickable { open = t }.padding(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconTile(initials(t.optString("n")), W.hue(t.optString("a")), 34.dp, 13.sp)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                T(t.optString("n"), size = 13.sp, weight = if (unread) FontWeight.Bold else FontWeight.Medium, maxLines = 1, modifier = Modifier.weight(1f))
                                T(whenText(ctx, t.optLong("d")), color = if (unread) GREEN else W.sub, size = 10.sp)
                            }
                            T((if (t.optBoolean("me")) "You: " else "") + t.optString("b"), color = if (unread) W.text else W.sub, size = 11.sp, maxLines = 2)
                        }
                        if (unread) Box(Modifier.padding(start = 4.dp).size(16.dp).clip(CircleShape).background(GREEN), contentAlignment = Alignment.Center) { T("${t.optInt("u")}", color = Color.Black, size = 9.sp, weight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Conversation(t: JSONObject, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var msgs by remember { mutableStateOf<List<JSONObject>?>(null) }
    var note by remember { mutableStateOf("") }
    var quick by remember { mutableStateOf(false) }
    val state = rememberScalingLazyListState()
    androidx.activity.compose.BackHandler { if (quick) quick = false else onBack() }
    suspend fun load() {
        val r = PhoneLink.tryAsk(ctx, "sms_thread", JSONObject().put("t", t.optLong("t")))
        val a = r?.optJSONArray("items")
        msgs = (0 until (a?.length() ?: 0)).map { a!!.getJSONObject(it) }
        runCatching { state.scrollToItem(msgs!!.size + 1) }
    }
    LaunchedEffect(Unit) { while (true) { load(); delay(10_000L) } }
    fun send(text: String) {
        if (text.isBlank()) return
        quick = false
        scope.launch {
            note = "…"; tick(ctx)
            val r = PhoneLink.tryAsk(ctx, "sms_send", JSONObject().put("to", t.optString("a")).put("b", text))
            note = if (r?.optBoolean("ok") == true) "✓" else r?.optString("err")?.ifEmpty { null } ?: "✕"
            delay(800L); load()
        }
    }
    val input = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.let { RemoteInput.getResultsFromIntent(it)?.getCharSequence("m")?.toString() }?.let { send(it) }
    }
    fun ask() {
        val i: Intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
        RemoteInputIntentHelper.putRemoteInputsExtra(i, listOf(RemoteInput.Builder("m").setLabel(t.optString("n")).build()))
        runCatching { input.launch(i) }
    }
    Page(showTime = false) {
        ScalingLazyColumn(Modifier.fillMaxSize(), state = state) {
            if (quick) {
                item { Header("Quick reply") }
                items(QUICK) { q -> Chip(q, tint = GREEN) { send(q) } }
                return@ScalingLazyColumn
            }
            item { T(t.optString("n"), color = GREEN, size = 14.sp, weight = FontWeight.Bold, maxLines = 1) }
            val l = msgs
            if (l == null) item { T("…", color = W.sub) }
            l?.let { list ->
                items(list) { m ->
                    val me = m.optBoolean("me")
                    Box(Modifier.fillMaxWidth(), contentAlignment = if (me) Alignment.CenterEnd else Alignment.CenterStart) {
                        Column(
                            Modifier.widthIn(max = 150.dp).clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = if (me) 16.dp else 4.dp, bottomEnd = if (me) 4.dp else 16.dp))
                                .background(if (me) Color(0xFF1B5E20) else Color(0xFF263238)).padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            T(m.optString("b"), size = 12.sp)
                            T(whenText(ctx, m.optLong("d")), color = Color.White.copy(alpha = .5f), size = 9.sp, align = TextAlign.End, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
            if (note.isNotEmpty()) item { T(note, color = W.sub, size = 11.sp) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    Box(Modifier.clip(CircleShape).clickable { ask() }) { IconTile("🎙", GREEN, 44.dp, 18.sp) }
                    Box(Modifier.clip(CircleShape).clickable { quick = true }) { IconTile("💬", Color(0xFF2979FF), 44.dp, 18.sp) }
                }
            }
        }
    }
}

/** The screenshots: a conversation with sample messages. */
@Composable
fun MessagesPreview() {
    Page(showTime = false) {
        ScalingLazyColumn(Modifier.fillMaxSize()) {
            item { T("Ayşe", color = GREEN, size = 14.sp, weight = FontWeight.Bold) }
            items(listOf("Akşam geliyor musun?" to false, "Evet, 8 gibi oradayım" to true, "Süper, yemek benden 🍕" to false)) { (b, me) ->
                Box(Modifier.fillMaxWidth(), contentAlignment = if (me) Alignment.CenterEnd else Alignment.CenterStart) {
                    T(b, size = 12.sp, modifier = Modifier.widthIn(max = 150.dp).clip(RoundedCornerShape(14.dp)).background(if (me) Color(0xFF1B5E20) else Color(0xFF263238)).padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { IconTile("🎙", GREEN, 44.dp, 18.sp); IconTile("💬", Color(0xFF2979FF), 44.dp, 18.sp) }
            }
        }
    }
}
