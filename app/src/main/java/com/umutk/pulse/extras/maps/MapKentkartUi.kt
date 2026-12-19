package com.umutk.pulse.extras.maps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PChip
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.launch

/** The Kentkart accounts inside Pulse: pick the city, sign in, and the registered cards show here with their balances. Drawn natively, no web page. */
object KentkartUi {
    @Composable
    fun Panel(ink: Color, accent: Color) {
        val ctx = LocalContext.current
        val scope = rememberCoroutineScope()
        var cards by remember { mutableStateOf(Kentkart.cached(ctx)) }
        var accounts by remember { mutableStateOf(Kentkart.accounts(ctx)) }
        var busy by remember { mutableStateOf(false) }
        var msg by remember { mutableStateOf("") }
        var adding by remember { mutableStateOf(accounts.isEmpty()) }
        var cities by remember { mutableStateOf<List<Kentkart.City>>(emptyList()) }
        var cityQ by remember { mutableStateOf("") }
        var city by remember { mutableStateOf<Kentkart.City?>(null) }
        var login by remember { mutableStateOf("") }
        var pin by remember { mutableStateOf("") }
        var ref by remember { mutableStateOf<String?>(null) }
        var code by remember { mutableStateOf("") }
        var low by remember { mutableStateOf(Kentkart.lowMark(ctx)) }

        fun reload() { scope.launch { busy = true; Kentkart.update(ctx).onSuccess { cards = it }.onFailure { msg = it.message.orEmpty() }; busy = false } }
        LaunchedEffect(Unit) {
            if (accounts.isNotEmpty() && System.currentTimeMillis() - Kentkart.lastRead(ctx) > 10 * 60_000L) reload()
        }
        LaunchedEffect(adding) { if (adding && cities.isEmpty()) cities = Kentkart.cities(ctx) }

        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ink.copy(alpha = .05f)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("My Kentkart accounts", "Kentkart hesaplarım"), color = ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (accounts.isNotEmpty()) Box(Modifier.size(34.dp).clickable(enabled = !busy) { reload() }, contentAlignment = Alignment.Center) { PIcon("refresh", ink.copy(alpha = if (busy) .3f else .8f), 18.dp) }
                Box(Modifier.size(34.dp).clickable { adding = !adding; msg = "" }, contentAlignment = Alignment.Center) { PIcon(if (adding) "close" else "add", ink.copy(alpha = .8f), 18.dp) }
            }
            // the cards, city by city
            accounts.forEach { acc ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(acc.city + " · " + acc.login, color = ink.copy(alpha = .6f), fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text(tr("Sign out", "Çıkış"), color = accent, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                        Kentkart.signOut(ctx, acc.region); accounts = Kentkart.accounts(ctx); cards = Kentkart.cached(ctx)
                    }.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                val mine = cards.filter { it.region == acc.region }
                if (mine.isEmpty()) Text(if (busy) tr("Reading…", "Okunuyor…") else tr("No registered cards yet.", "Henüz kayıtlı kart yok."), color = ink.copy(alpha = .55f), fontSize = 12.sp)
                mine.forEach { k ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ink.copy(alpha = .06f)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        MapGlyph("card", ink.copy(alpha = .7f), 18.dp)
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text(k.name, color = ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            val sub = listOf(k.alias, k.note).filter { it.isNotBlank() }.joinToString(" · ")
                            if (sub.isNotBlank()) Text(sub, color = ink.copy(alpha = .6f), fontSize = 11.sp)
                        }
                        if (k.note == "signin") Text(tr("Sign in", "Giriş"), color = accent, fontSize = 13.sp, modifier = Modifier.clickable { adding = true; city = Kentkart.City(acc.region, acc.city); login = acc.login })
                        else k.balance?.let { b -> Text("%.2f ₺".format(b), color = if (b < low) Color(0xFFE53935) else ink, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
            if (accounts.isNotEmpty()) {
                val t = Kentkart.lastRead(ctx)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text((if (t > 0) tr("Read at ", "Okundu: ") + java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(t)) + " · " else "") +
                        tr("warn under", "uyarı sınırı"), color = ink.copy(alpha = .55f), fontSize = 11.sp)
                    listOf(0, 10, 20, 50).forEach { v -> PChip(low == v, if (v == 0) tr("off", "kapalı") else "$v ₺") { low = v; Kentkart.setLowMark(ctx, v) } }
                }
            }
            if (msg.isNotBlank()) Text(msg, color = Color(0xFFE53935), fontSize = 12.sp)

            // signing in: city, phone or e-mail, then the PIN or a code by SMS
            if (adding) {
                Text(tr("City", "İl"), color = ink.copy(alpha = .6f), fontSize = 12.sp)
                val c0 = city
                if (c0 != null) Row(verticalAlignment = Alignment.CenterVertically) {
                    PChip(true, c0.name) { city = null }
                    Text(tr("  change", "  değiştir"), color = accent, fontSize = 12.sp, modifier = Modifier.clickable { city = null })
                } else {
                    PField(cityQ, { cityQ = it }, tr("Search a city", "İl ara"), Modifier.fillMaxWidth())
                    val nq = cityQ.trim().lowercase(java.util.Locale("tr", "TR"))
                    val shown = cities.filter { nq.isEmpty() || it.name.lowercase(java.util.Locale("tr", "TR")).contains(nq) }.take(12)
                    if (cities.isEmpty()) Text(tr("Loading the cities…", "İller yükleniyor…"), color = ink.copy(alpha = .55f), fontSize = 12.sp)
                    shown.chunked(3).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { row.forEach { k -> PChip(false, k.name) { city = k } } } }
                }
                PField(login, { login = it }, tr("Phone (5XX…) or e-mail", "Telefon (5XX…) ya da e-posta"), Modifier.fillMaxWidth(), icon = null)
                if (ref == null) {
                    Secret(pin, { pin = it.filter { ch -> ch.isDigit() }.take(8) }, tr("Kentkart PIN", "Kentkart şifresi"), ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Btn(tr("Sign in", "Giriş yap"), accent, enabled = !busy && city != null && login.isNotBlank() && pin.length >= 4) {
                            val cc = city ?: return@Btn
                            scope.launch {
                                busy = true; msg = ""
                                Kentkart.signIn(ctx, cc, login, pin).onSuccess { pin = ""; adding = false; accounts = Kentkart.accounts(ctx); Kentkart.update(ctx).onSuccess { cards = it } }
                                    .onFailure { msg = it.message.orEmpty() }
                                busy = false
                            }
                        }
                        Btn(tr("Code by SMS", "SMS ile kod"), accent.copy(alpha = .55f), enabled = !busy && city != null && login.isNotBlank()) {
                            val cc = city ?: return@Btn
                            scope.launch { busy = true; msg = ""; Kentkart.sendCode(cc, login).onSuccess { ref = it }.onFailure { msg = it.message.orEmpty() }; busy = false }
                        }
                    }
                    Text(tr("With no account in this city, Kentkart opens one when you sign in with an SMS code.", "Bu ilde hesabın yoksa SMS koduyla girişte Kentkart yeni hesap açar."),
                        color = ink.copy(alpha = .5f), fontSize = 11.sp)
                } else {
                    Secret(code, { code = it.filter { ch -> ch.isDigit() }.take(6) }, tr("Code from the SMS", "SMS'teki kod"), ink)
                    Btn(tr("Sign in", "Giriş yap"), accent, enabled = !busy && code.length >= 4) {
                        val cc = city ?: return@Btn
                        scope.launch {
                            busy = true; msg = ""
                            Kentkart.signIn(ctx, cc, login, null, code, ref).onSuccess { code = ""; ref = null; adding = false; accounts = Kentkart.accounts(ctx); Kentkart.update(ctx).onSuccess { cards = it } }
                                .onFailure { msg = it.message.orEmpty() }
                            busy = false
                        }
                    }
                }
                Text(tr("Only the session is kept, encrypted on this phone; the PIN is never saved. Pulse only reads balances.",
                    "Yalnızca oturum bu telefonda şifreli tutulur, şifre hiç kaydedilmez. Pulse sadece bakiye okur."), color = ink.copy(alpha = .5f), fontSize = 11.sp)
            }
        }
    }

    @Composable
    private fun Secret(v: String, on: (String) -> Unit, hint: String, ink: Color) {
        BasicTextField(v, on, Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(ink.copy(alpha = .07f)), singleLine = true,
            visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            textStyle = TextStyle(color = ink, fontSize = 15.sp), cursorBrush = SolidColor(ink),
            decorationBox = { inner -> Box(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) { if (v.isEmpty()) Text(hint, color = ink.copy(alpha = .45f), fontSize = 14.sp); inner() } })
    }

    @Composable
    private fun Btn(label: String, bg: Color, enabled: Boolean = true, on: () -> Unit) {
        Box(Modifier.clip(RoundedCornerShape(14.dp)).background(if (enabled) bg else bg.copy(alpha = .35f)).clickable(enabled = enabled) { on() }.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(label, color = com.umutk.pulse.onAccent(bg), fontSize = 14.sp)
        }
    }
}
