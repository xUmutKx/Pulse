package com.umutk.pulse.watch.apps

import android.app.RemoteInput
import android.content.Intent
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.input.RemoteInputIntentHelper
import com.umutk.pulse.watch.link.PhoneLink
import com.umutk.pulse.watch.ui.Chip
import com.umutk.pulse.watch.ui.Header
import com.umutk.pulse.watch.ui.Page
import com.umutk.pulse.watch.ui.RoundButton
import com.umutk.pulse.watch.ui.T
import com.umutk.pulse.watch.ui.W
import com.umutk.pulse.watch.ui.buzz
import com.umutk.pulse.watch.ui.tick
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/** One notification on the phone, as the link sends it. */
private class Notif(val key: String, val app: String, val title: String, val text: String, val time: Long, val reply: Boolean) {
    companion object { fun of(o: JSONObject) = Notif(o.optString("k"), o.optString("app"), o.optString("title"), o.optString("text"), o.optLong("time"), o.optBoolean("reply")) }
}

/**
 * The phone's notifications on the watch: the list (newest first, the app over each), a tap opens one in full with what can be done with it:
 * answer by voice or keyboard (where the app takes an answer, like messages), open it on the phone, clear it; and clear all. A new one buzzes.
 */
@Composable
fun NotifsScreen() = NeedsLink {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<Notif>?>(null) }
    var err by remember { mutableStateOf("") }
    var open by remember { mutableStateOf<Notif?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    var msg by remember { mutableStateOf("") }
    fun read(o: JSONObject?) {
        if (o == null) return
        if (o.has("err")) { err = o.optString("err"); list = emptyList(); return }
        err = ""
        val a = o.optJSONArray("items") ?: JSONArray()
        val l = (0 until a.length()).map { Notif.of(a.getJSONObject(it)) }
        val old = list
        if (old != null && l.any { n -> old.none { it.key == n.key } }) buzz(ctx)
        list = l
    }
    LaunchedEffect(retry) { while (true) { read(PhoneLink.tryAsk(ctx, "notifs")); delay(6_000L) } }
    fun act(t: String, b: JSONObject, done: String) = scope.launch {
        tick(ctx)
        val r = PhoneLink.tryAsk(ctx, t, b)
        msg = if (r?.optBoolean("ok") == true) done else "Did not work"
        read(PhoneLink.tryAsk(ctx, "notifs"))
    }
    val answer = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val text = r.data?.let { RemoteInput.getResultsFromIntent(it)?.getCharSequence("reply")?.toString() }?.trim().orEmpty()
        val n = open
        if (text.isNotEmpty() && n != null) act("notif_reply", JSONObject().put("k", n.key).put("text", text), "Sent")
    }
    Page {
        val l = list
        val n = open
        when {
            l == null -> LinkState { retry++ }
            n != null -> ScalingLazyColumn(Modifier.fillMaxSize()) {
                item { Header(n.app) }
                item { T(n.title, size = 15.sp, weight = FontWeight.SemiBold, align = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
                item { T(n.text, color = W.sub, size = 13.sp, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) }
                if (msg.isNotEmpty()) item { T(msg, color = W.accent, size = 12.sp, align = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
                if (n.reply) item { Chip("Answer", "💬", "Voice or keyboard") {
                    val i: Intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
                    RemoteInputIntentHelper.putRemoteInputsExtra(i, listOf(RemoteInput.Builder("reply").setLabel(n.title.ifBlank { "Answer" }).build()))
                    runCatching { answer.launch(i) }
                } }
                item { Chip("Open on the phone", "📱") { act("notif_open", JSONObject().put("k", n.key), "Opened on the phone") } }
                item { Chip("Clear", "✕", color = W.red.copy(alpha = .3f)) { act("notif_dismiss", JSONObject().put("k", n.key), "Cleared"); open = null } }
                item { Chip("Back", "←") { open = null; msg = "" } }
            }
            err.isNotEmpty() -> Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                T("Pulse on the phone cannot read notifications", size = 13.sp, align = TextAlign.Center)
                T("Allow notification access for Pulse on the phone", color = W.sub, size = 11.sp, align = TextAlign.Center, modifier = Modifier.padding(vertical = 6.dp))
                RoundButton("↻", size = 44.dp) { retry++ }
            }
            else -> ScalingLazyColumn(Modifier.fillMaxSize()) {
                item { Header("Notifications") }
                if (l.isEmpty()) item { T("Nothing new", color = W.sub, size = 13.sp, align = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
                items(l) { x ->
                    val ago = if (x.time > 0) DateUtils.getRelativeTimeSpanString(x.time, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString() else ""
                    Chip(x.title.ifBlank { x.app }, appIcon(x.app), listOf(x.text, ago).filter { it.isNotBlank() }.joinToString(" · "), tint = W.hue(x.app)) { open = x; msg = "" }
                }
                if (l.size > 1) item { Chip("Clear all", "🧹", color = W.red.copy(alpha = .3f)) { act("notif_clear", JSONObject(), "Cleared") } }
            }
        }
    }
}

/** A letter for an app's tile (its first letter), so the list reads at a glance. */
private fun appIcon(app: String) = app.trim().take(1).uppercase().ifEmpty { "•" }

/**
 * The phone's switches and shortcuts from the wrist: Wi-Fi, Bluetooth, mobile data, do not disturb, rotation, battery saver; lock the phone,
 * take a screenshot, go home. Some switches need Pulse's root or Shizuku mode on the phone; the page says when a switch could not be changed.
 */
@Composable
fun ControlsScreen() = NeedsLink {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var st by remember { mutableStateOf<JSONObject?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    var msg by remember { mutableStateOf("") }
    LaunchedEffect(retry) { while (true) { PhoneLink.tryAsk(ctx, "phone_state")?.let { st = it }; delay(8_000L) } }
    fun toggle(w: String) = scope.launch {
        tick(ctx)
        val was = st?.optBoolean(w) ?: return@launch
        val r = PhoneLink.tryAsk(ctx, "phone_toggle", JSONObject().put("w", w).put("on", !was))
        if (r != null) { st = r; msg = if (r.optBoolean(w) == was) "Could not change it (needs root or Shizuku on the phone)" else "" }
    }
    fun act(w: String, done: String) = scope.launch {
        tick(ctx)
        val r = PhoneLink.tryAsk(ctx, "phone_act", JSONObject().put("w", w))
        msg = if (r?.optBoolean("ok") == true) done else "Could not do it (needs root or Shizuku on the phone)"
    }
    Page {
        val s = st
        if (s == null) LinkState { retry++ } else ScalingLazyColumn(Modifier.fillMaxSize()) {
            item { Header("Phone controls") }
            if (msg.isNotEmpty()) item { T(msg, color = W.accent, size = 11.sp, align = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
            item {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                    for ((w, icon) in listOf("wifi" to "📶", "bt" to "ᛒ", "data" to "⇅")) {
                        RoundButton(icon, size = 44.dp, textSize = 16.sp, color = if (s.optBoolean(w)) W.accent.copy(alpha = .55f) else W.card) { toggle(w) }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                    for ((w, icon) in listOf("dnd" to "⛔", "rotate" to "⟳", "saver" to "🔋")) {
                        RoundButton(icon, size = 44.dp, textSize = 16.sp, color = if (s.optBoolean(w)) W.accent.copy(alpha = .55f) else W.card) { toggle(w) }
                    }
                }
            }
            item { T(listOf("wifi" to "Wi-Fi", "bt" to "Bluetooth", "data" to "Data", "dnd" to "Do not disturb", "rotate" to "Rotate", "saver" to "Saver")
                .filter { s.optBoolean(it.first) }.joinToString(", ") { it.second }.ifEmpty { "All off" }, color = W.sub, size = 11.sp, align = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
            item { Chip("Lock the phone", "🔒") { act("lock", "Locked") } }
            item { Chip("Screenshot", "📸", "Saved on the phone") { act("screenshot", "Taken") } }
            item { Chip("Home", "🏠", "The phone's home screen") { act("home", "Done") } }
            item { Chip("Wake the screen", "💡") { act("wake", "Done") } }
        }
    }
}
