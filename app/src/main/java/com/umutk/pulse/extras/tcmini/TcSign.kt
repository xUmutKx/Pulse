package com.umutk.pulse.extras.tcmini

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PProgress
import com.umutk.pulse.R
import com.umutk.pulse.T
import com.umutk.pulse.extras.keyboard.KbOtp
import com.umutk.pulse.extras.ucuzbul.PkBar
import com.umutk.pulse.extras.ucuzbul.PkField
import com.umutk.pulse.extras.ucuzbul.PkIcon
import com.umutk.pulse.extras.ucuzbul.PkNote
import com.umutk.pulse.extras.ucuzbul.PkSwitch
import com.umutk.pulse.extras.ucuzbul.PkTap
import com.umutk.pulse.extras.ucuzbul.pkBad
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONTokener

/* The sign-in of e-Devlet, drawn by the app. The page itself works behind it: what is typed goes into the page, and what the page says is shown here. */

/** Where the sign-in page is. [kind]: "" still loading, "pass", "wait" (the phone is asked), "code", "choice" (only buttons), "web" (something the app does not draw). */
internal class SignStep(val kind: String, val at: String = "", val error: String = "", val left: String = "", val device: String = "", val sms: Boolean = false, val again: Boolean = false,
    val backup: Boolean = false, val label: String = "", val buttons: List<String> = emptyList())

internal fun signStep(r: String?): SignStep {
    val o = runCatching { JSONObject(JSONTokener(r).nextValue().toString()) }.getOrNull() ?: return SignStep("")
    val b = o.optJSONArray("b")
    return SignStep(o.optString("k"), o.optString("u"), o.optString("e"), o.optString("l"), o.optString("d"), o.optBoolean("s"), o.optBoolean("n"), o.optBoolean("y"), o.optString("t"),
        if (b == null) emptyList() else (0 until b.length()).map { b.optString(it) })
}

@Composable
internal fun SignScreen(m: TcModel) {
    val w = m.web
    var step by remember { mutableStateOf(SignStep("")) }
    var tc by remember { mutableStateOf(m.store.login()?.first ?: m.store.tc) }
    var pass by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var stay by remember { mutableStateOf(m.store.stay) }
    // the page was sent something and has not answered yet
    var sent by remember { mutableStateOf(if (w.fills && m.store.login() != null) "pass" else "") }
    var asked by remember { mutableStateOf(0L) }   // when the SMS was asked for
    var tried by remember { mutableStateOf("") }   // the code put in by itself, once

    fun sendCode(c: String) { if (c.isBlank()) return; sent = "code"; w.sign(CODE_JS + "(" + JSONObject.quote(c.trim()) + ")"); code = "" }
    fun sendPass() {
        if (tc.isBlank() || pass.isEmpty()) return
        sent = "pass"
        w.password(tc.trim(), pass)
        pass = ""
    }

    LaunchedEffect(Unit) {
        var still = 0
        var idle = 0
        while (true) {
            w.sign(STEP_JS) { r ->
                val s = signStep(r)
                val moved = s.kind != step.kind || s.error != step.error
                if (sent.isNotEmpty() && (moved && s.kind.isNotEmpty() || s.error.isNotEmpty() || still > 14)) { sent = ""; still = 0 }
                still++
                // a step the app has no drawing for: the page itself, once it is sure
                if (s.kind == "web") { if (step.kind == "web") w.pageOnly = true }
                step = s
                // the page offers the SMS when its own time is over: asked for at once
                if (s.kind == "wait" && s.sms && asked == 0L) { asked = System.currentTimeMillis(); w.sign(SMS_JS) }
            }
            if (step.kind == "code") {
                withContext(Dispatchers.IO) { KbOtp.fromInbox(m.app) }
                val c = KbOtp.fresh()
                if (c != null && c != tried && KbOtp.at >= asked - 5_000 && sent.isEmpty()) { tried = c; KbOtp.spent(); sendCode(c) }
            }
            // nothing to draw for a while (the page went elsewhere, or answers nothing): the page itself is shown
            if (sent.isNotEmpty() || step.kind.isEmpty()) idle++ else idle = 0
            if (idle > 40 && !w.failed && w.shown != "gsb-check") { idle = 0; w.stuck() }
            delay(600)
        }
    }

    Column(Modifier.fillMaxSize().background(T.bg).zIndex(2f)) {
        PkBar(tr("e-Devlet sign-in", "e-Devlet girişi"), { w.back() }, w.host) {
            PkTap(tr("The page itself", "Sayfanın kendisi"), onClick = { w.pageOnly = true }) { PkIcon(R.drawable.tcmini_ic_web, T.text, 22.dp) }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Badge(when (step.kind) { "wait" -> R.drawable.tcmini_ic_phone; "code" -> R.drawable.tcmini_ic_code; else -> R.drawable.tcmini_ic_person })
            val busy = sent.isNotEmpty() || step.kind.isEmpty() || step.kind == "web" || w.shown == "gsb-check"
            when {
                w.failed -> {
                    Line(tr("e-Devlet could not be reached", "e-Devlet'e ulaşılamadı"))
                    PButton(tr("Try again", "Tekrar dene"), Modifier.fillMaxWidth()) { w.again() }
                }
                busy -> PProgress(null, Modifier.fillMaxWidth())
                step.kind == "pass" -> {
                    PCard(Modifier.fillMaxWidth()) {
                        PkField(tc, { tc = it.filter(Char::isDigit).take(11) }, tr("T.C. identity number", "T.C. kimlik no"), Modifier.fillMaxWidth(), KeyboardType.Number, ime = ImeAction.Next)
                        PkField(pass, { pass = it }, tr("e-Devlet password", "e-Devlet şifresi"), Modifier.fillMaxWidth().padding(top = 8.dp), KeyboardType.Password, password = true, ime = ImeAction.Go) { sendPass() }
                        PkSwitch("key", tr("Stay signed in", "Oturum açık kalsın"), stay) { stay = it; m.store.stay = it }
                    }
                    PButton(tr("Sign in", "Giriş yap"), Modifier.fillMaxWidth()) { sendPass() }
                }
                step.kind == "wait" -> {
                    Line(tr("Approve on your phone", "Telefonunda onayla"), step.device)
                    if (!step.sms && step.left.isNotEmpty()) Text(step.left, color = T.text, fontSize = 34.sp, fontWeight = FontWeight.Light)
                    val open = remember { w.portalApp() }
                    if (open != null) PButton(tr("Open the e-Devlet app", "e-Devlet uygulamasını aç"), Modifier.fillMaxWidth()) { runCatching { m.app.startActivity(open) } }
                    if (step.sms) PButton(tr("Send an SMS", "SMS gönder"), Modifier.fillMaxWidth()) { asked = System.currentTimeMillis(); sent = "sms"; w.sign(SMS_JS) }
                    if (step.again) PButton(tr("Ask the phone again", "Tekrar bildirim gönder"), Modifier.fillMaxWidth()) { sent = "again"; w.sign(AGAIN_JS) }
                    if (step.backup) PButton(tr("Use a backup code", "Yedek kod kullan"), Modifier.fillMaxWidth()) { sent = "backup"; w.sign(BACKUP_JS) }
                }
                step.kind == "code" -> {
                    Line(tr("Enter the code", "Kodu gir"), step.label)
                    PCard(Modifier.fillMaxWidth()) { PkField(code, { code = it }, tr("Code", "Kod"), Modifier.fillMaxWidth(), KeyboardType.Number, ime = ImeAction.Go) { sendCode(code) } }
                    PButton(tr("Confirm", "Doğrula"), Modifier.fillMaxWidth()) { sendCode(code) }
                }
                step.kind == "choice" -> {
                    if (step.label.isNotEmpty()) Line(step.label)
                    step.buttons.forEachIndexed { i, b -> PButton(b, Modifier.fillMaxWidth()) { sent = "choice"; w.sign("$CHOICE_JS($i)") } }
                }
            }
            if (step.error.isNotEmpty() && !busy) Text(step.error, color = pkBad, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun Badge(icon: Int) {
    Box(Modifier.padding(top = 8.dp).size(64.dp).background(Look.accent.copy(alpha = 0.14f), RoundedCornerShape(if (T.material) 20.dp else 8.dp)), contentAlignment = Alignment.Center) { PkIcon(icon, Look.accent.copy(alpha = 1f), 32.dp) }
}

@Composable
private fun Line(text: String, sub: String = "") {
    Text(text, color = T.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    if (sub.isNotEmpty()) PkNote(sub)
}
