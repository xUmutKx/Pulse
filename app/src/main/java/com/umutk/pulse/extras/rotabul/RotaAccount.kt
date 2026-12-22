package com.umutk.pulse.extras.rotabul

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.ExtraLookIcon
import com.umutk.pulse.ExtraLookRow
import com.umutk.pulse.PRadio
import com.umutk.pulse.PSlider
import com.umutk.pulse.PSwitch
import com.umutk.pulse.PulsePick
import com.umutk.pulse.T
import com.umutk.pulse.onAccent
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale

/** 2031-05-09 while the digits are typed. */
private fun isoDate(v: String): String { val d = v.filter { it.isDigit() }.take(8); return listOf(d.take(4), d.drop(4).take(2), d.drop(6)).filter { it.isNotEmpty() }.joinToString("-") }

@Composable
private fun VaultNote() {
    if (Store.vaultFailed) Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        RIcon("warning", bad(), 20.dp)
        Tx(tr("This phone cannot encrypt: personal records are not saved", "Bu telefon şifreleyemiyor: kişisel kayıtlar saklanmıyor"), Modifier.padding(start = 10.dp), size = 12, color = bad())
    }
}

@Composable
internal fun AccountScreen(back: () -> Unit) {
    val pax = Store.defaultPax()
    RPage(tr("Account", "Hesap"), onBack = back, actions = { ExtraLookIcon() }) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
            item {
                Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    RMark(72.dp) { if (pax != null && pax.first.isNotEmpty()) Tx((pax.first.take(1) + pax.last.take(1)).uppercase(), size = 26, bold = true) else RIcon("person", T.text, 36.dp) }
                    Tx(if (pax != null) "${pax.first} ${pax.last}" else tr("Profile", "Profil"), Modifier.padding(top = 8.dp), size = 20, bold = true)
                    Tx(tr("${Store.tickets.size} tickets · ${Store.alarms.count { it.on }} alarms · ${Store.passengers.size} passengers", "${Store.tickets.size} bilet · ${Store.alarms.count { it.on }} alarm · ${Store.passengers.size} yolcu"), size = 12, color = T.sub)
                    VaultNote()
                }
            }
            item { RSection(tr("Travel", "Seyahat")) }
            item {
                RCard {
                    RRow("ticket", tr("My tickets", "Biletlerim"), tr("PNR, QR / boarding pass, bookings", "PNR, QR / biniş kartı, rezervasyonlar")) { Nav.go(Screen.Tickets) }
                    RRow("notifications", tr("Price alarms", "Fiyat alarmları"), "${Store.alarms.size}") { Nav.go(Screen.Alarms) }
                    RRow("people", tr("Passengers", "Yolcular"), tr("Passport, ID, miles", "Pasaport, TC, mil")) { Nav.go(Screen.Passengers) }
                }
            }
            item { RSection(tr("My cards", "Kartlarım")) }
            item { CardsSection() }
            item { RSection(tr("Sites", "Siteler")) }
            item {
                RCard {
                    RRow("idcard", tr("Site accounts", "Site hesapları"), tr("Sign-in, student, promo codes", "Giriş, öğrenci, promosyon kodları")) { Nav.go(Screen.Accounts) }
                    RRow("sources", tr("Sources", "Kaynaklar"), tr("${Sources.all.size} sites · fees", "${Sources.all.size} site · ücretler")) { Nav.go(Screen.SourcesS) }
                    RRow("settings", tr("Settings", "Ayarlar")) { Nav.go(Screen.SettingsS) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- cards

@Composable
private fun CardsSection() {
    var add by remember { mutableStateOf(false) }
    RCard {
        Store.cards.forEach { c ->
            RRow("card", c.label.ifEmpty { tr("Card", "Kart") } + " •••• ${c.last4}", "${c.holder} · ${c.exp}", { RIconBtn("delete", tr("Delete", "Sil"), T.sub, 20.dp) { Store.cards.remove(c); Store.saveVault() } })
        }
        RRow("add", tr("Add a card", "Kart ekle"), tr("Encrypted on this phone, CVV is not kept", "Bu telefonda şifreli, CVV saklanmaz"), trailing = {}) { add = true }
    }
    if (add) {
        val ctx = LocalContext.current
        var num by remember { mutableStateOf("") }
        var holder by remember { mutableStateOf(Store.defaultPax()?.let { "${it.first} ${it.last}".uppercase() } ?: "") }
        var exp by remember { mutableStateOf("") }
        var label by remember { mutableStateOf("") }
        val digits = num.filter { it.isDigit() }
        val ok = Cards.luhn(digits) && Regex("^(0[1-9]|1[0-2])/\\d{2}$").matches(exp) && holder.isNotBlank()
        RDialog(tr("Add a card", "Kart ekle"), tr("Save", "Kaydet"), {
            val sealed = Vault.enc(digits)
            if (sealed == null) Toast.makeText(ctx, tr("This phone cannot encrypt it", "Bu telefon şifreleyemiyor"), Toast.LENGTH_LONG).show()
            else { Store.cards.add(PayCard(label = label.ifBlank { Cards.brand(digits) }, holder = holder.trim(), numEnc = sealed, last4 = digits.takeLast(4), exp = exp)); Store.saveVault(); add = false }
        }, { add = false }, enabled = ok) {
            RField(num, tr("Card number", "Kart numarası"), "card", KeyboardType.Number) { v -> num = v.filter { it.isDigit() }.take(19).chunked(4).joinToString(" ") }
            if (digits.length >= 13 && !Cards.luhn(digits)) Tx(tr("The number looks wrong", "Numara geçersiz görünüyor"), size = 12, color = bad())
            RField(holder, tr("Name on the card", "Kart üzerindeki ad"), "person") { holder = it.uppercase() }
            RField(exp, tr("Expires (MM/YY)", "Son kullanma (AA/YY)"), "date", KeyboardType.Number) { v -> val d = v.filter { it.isDigit() }.take(4); exp = if (d.length > 2) d.take(2) + "/" + d.drop(2) else d }
            RField(label, tr("Label (optional)", "Etiket (isteğe bağlı)"), "tag") { label = it }
        }
    }
}

// ---------------------------------------------------------------- passengers

@Composable
internal fun PassengersScreen() {
    RPage(tr("Passengers", "Yolcular"), actions = { RIconBtn("personAdd", tr("Add a passenger", "Yolcu ekle")) { Nav.go(Screen.PaxEdit(Passenger(isDefault = Store.passengers.isEmpty()))) } }) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { VaultNote() }
            if (Store.passengers.isEmpty()) item { REmpty("idcard", tr("No passengers yet", "Kayıtlı yolcu yok")) }
            items(Store.passengers, key = { it.id }) { p ->
                RCard(Modifier.animateItem(), { Nav.go(Screen.PaxEdit(p)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RMark { Tx((p.first.take(1) + p.last.take(1)).uppercase(), size = 14, bold = true) }
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Tx("${p.first} ${p.last}", size = 15, bold = true)
                            Tx(listOfNotNull(p.birth.ifEmpty { null }?.let { short(it) + " " + it.take(4) }, if (p.passport.isNotEmpty()) tr("Passport", "Pasaport") + " ••${p.passport.takeLast(3)}" else null, if (p.student) tr("Student", "Öğrenci") else null).joinToString(" · "), size = 12, color = T.sub)
                        }
                        if (p.isDefault) RIcon("starOn", acc(), 18.dp)
                    }
                }
            }
        }
    }
}

@Composable
internal fun PassengerEditor(p0: Passenger) {
    var p by remember { mutableStateOf(p0) }
    val saved = Store.passengers.any { it.id == p.id }
    RPage(tr("Passenger", "Yolcu"), actions = {
        if (saved) RIconBtn("delete", tr("Delete", "Sil")) { Store.passengers.removeAll { it.id == p.id }; Store.saveVault(); Nav.back() }
        RIconBtn("check", tr("Save", "Kaydet")) {
            val list = Store.passengers.map { if (p.isDefault) it.copy(isDefault = false) else it }.toMutableList()
            val i = list.indexOfFirst { it.id == p.id }
            if (i >= 0) list[i] = p else list.add(p)
            Store.passengers.clear(); Store.passengers.addAll(list); Store.saveVault(); Nav.back()
        }
    }) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
            VaultNote()
            RField(p.first, tr("First name", "Ad"), "person") { p = p.copy(first = it) }
            RField(p.last, tr("Surname", "Soyad"), "person") { p = p.copy(last = it) }
            RSeg(listOf(tr("Man", "Erkek"), tr("Woman", "Kadın")), if (p.gender == "K") 1 else 0, Modifier.padding(vertical = 4.dp)) { p = p.copy(gender = if (it == 1) "K" else "E") }
            RField(p.birth, tr("Date of birth (YYYY-MM-DD)", "Doğum tarihi (YYYY-AA-GG)"), "cake", KeyboardType.Number) { p = p.copy(birth = isoDate(it)) }
            RField(p.tc, tr("Turkish ID number", "TC kimlik no"), "idcard", KeyboardType.Number) { p = p.copy(tc = it.filter { c -> c.isDigit() }.take(11)) }
            RField(p.nationality, tr("Nationality", "Uyruk"), "flag") { p = p.copy(nationality = it) }
            RSection(tr("Passport", "Pasaport"))
            RField(p.passport, tr("Passport number", "Pasaport no"), "book") { p = p.copy(passport = it.uppercase()) }
            RField(p.passportExp, tr("Valid until (YYYY-MM-DD)", "Son geçerlilik (YYYY-AA-GG)"), "date", KeyboardType.Number) { p = p.copy(passportExp = isoDate(it)) }
            RSection(tr("Contact", "İletişim"))
            RField(p.email, tr("E-mail", "E-posta"), "mail", KeyboardType.Email) { p = p.copy(email = it) }
            RField(p.phone, tr("Phone", "Telefon"), "phone", KeyboardType.Phone) { p = p.copy(phone = it) }
            RSection(tr("Membership", "Üyelik"))
            RField(p.miles, tr("Miles&Smiles number", "Miles&Smiles no"), "ribbon") { p = p.copy(miles = it) }
            RField(p.bolbol, tr("BolBol number", "BolBol no"), "ribbon") { p = p.copy(bolbol = it) }
            RToggle("hat", tr("Student", "Öğrenci"), on = p.student) { p = p.copy(student = it) }
            RToggle("star", tr("Default passenger", "Varsayılan yolcu"), on = p.isDefault) { p = p.copy(isDefault = it) }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ---------------------------------------------------------------- tickets

private fun manageUrl(t: Ticket): String {
    val c = Places.norm(t.company)
    return when {
        c.contains("pegasus") -> "https://web.flypgs.com/manage-booking?pnr=${Uri.encode(t.pnr)}&surname=${Uri.encode(t.surname)}"
        c.contains("thy") || c.contains("turkish") || c.contains("turk hava") -> "https://www.turkishairlines.com/tr-tr/any-content/manage-booking/"
        c.contains("ajet") || c.contains("anadolu") -> "https://ajet.com/tr"
        c.contains("sunexpress") -> "https://www.sunexpress.com/tr-tr/manage-booking/"
        c.contains("wizz") -> "https://wizzair.com/tr-tr#/booking/manage-booking"
        c.contains("obilet") -> "https://www.obilet.com/"
        c.contains("booking") -> "https://secure.booking.com/myreservations.html"
        // the booking number opens the booking: it does not go into a web search
        else -> "https://www.google.com/search?q=" + Uri.encode("${t.company} rezervasyon sorgula")
    }
}

@Composable
internal fun TicketsScreen() {
    RPage(tr("My tickets", "Biletlerim"), actions = { RIconBtn("add", tr("Add a ticket", "Bilet ekle")) { Nav.go(Screen.TicketEdit(Ticket(date = LocalDate.now().toString()))) } }) {
        val list = Store.tickets.sortedBy { it.date + it.time }
        val today = LocalDate.now().toString()
        val up = list.filter { it.date >= today }; val past = list.filter { it.date < today }.asReversed()
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { VaultNote() }
            if (list.isEmpty()) item { REmpty("ticket", tr("No tickets yet", "Kayıtlı bilet yok")) }
            if (up.isNotEmpty()) item { RSection(tr("Upcoming", "Yaklaşan")) }
            items(up, key = { it.id }) { t -> TicketCard(t, Modifier.animateItem()) }
            if (past.isNotEmpty()) item { RSection(tr("Past", "Geçmiş")) }
            items(past, key = { it.id }) { t -> TicketCard(t, Modifier.animateItem()) }
        }
    }
}

@Composable
private fun Pnr(s: String, size: Int, color: Color, modifier: Modifier = Modifier) = Text(s, modifier, color = color, fontSize = size.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, letterSpacing = 3.sp, maxLines = 1)

@Composable
private fun TicketCard(t: Ticket, modifier: Modifier) {
    val ctx = LocalContext.current
    RCard(modifier, { Nav.go(Screen.TicketEdit(t)) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RMark { RIcon(modeIcon(t.kind), T.text, 22.dp) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Tx(if (t.kind == Mode.HOTEL) t.to.ifEmpty { t.company } else "${t.from} → ${t.to}", size = 15, bold = true)
                Tx(listOf(longDate(t.date), t.time, t.company, t.number).filter { it.isNotEmpty() }.joinToString(" · "), size = 12, color = T.sub)
            }
        }
        if (t.pnr.isNotEmpty() || t.image.isNotEmpty() || t.company.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
            if (t.pnr.isNotEmpty()) Pnr(t.pnr, 18, T.text, Modifier.clickable { copy(ctx, t.pnr, true) }.padding(vertical = 8.dp))
            Spacer(Modifier.weight(1f))
            if (t.pnr.isNotEmpty() || t.image.isNotEmpty()) RIconBtn("qr", tr("Boarding pass", "Biniş kartı")) { Nav.go(Screen.Qr(t)) }
            if (t.kind == Mode.FLIGHT && t.number.isNotEmpty()) RIconBtn("takeoff", tr("Flight status", "Uçuş durumu")) { Nav.web("https://www.google.com/search?q=" + Uri.encode("${t.number} flight status"), tr("Flight status", "Uçuş durumu")) }
            RIconBtn("receipt", tr("Manage the booking", "Rezervasyonu yönet")) { Nav.web(manageUrl(t), t.company.ifEmpty { tr("Booking", "Rezervasyon") }) }
        }
    }
}

/** The stored picture of a boarding pass, decrypted off the main thread. */
@Composable
private fun rememberPic(path: String): ImageBitmap? = produceState<ImageBitmap?>(null, path) { value = if (path.isEmpty()) null else withContext(Dispatchers.IO) { TicketPics.load(path) } }.value

/** For the scanner at the gate: white, full brightness, the screen stays on. */
@Composable
internal fun QrScreen(t: Ticket) {
    val act = LocalContext.current.activity()
    DisposableEffect(act) {
        val w = act?.window
        val old = w?.attributes?.screenBrightness ?: -1f
        fun light(v: Float) { if (w != null) { val lp = w.attributes; lp.screenBrightness = v; w.attributes = lp } }
        light(1f)
        onDispose { light(old) }
    }
    val v = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(v) { val was = v.keepScreenOn; v.keepScreenOn = true; onDispose { v.keepScreenOn = was } }
    val pic = rememberPic(t.image)
    Column(Modifier.fillMaxSize().background(Color.White).clickable { Nav.back() }.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (pic != null) Image(pic, tr("Boarding pass", "Biniş kartı"), Modifier.weight(1f, fill = false).fillMaxWidth(), contentScale = ContentScale.Fit)
        Pnr(t.pnr, 34, Color.Black, Modifier.padding(top = 14.dp))
        Tx(listOf(t.company, if (t.kind == Mode.HOTEL) t.to else "${t.from} → ${t.to}").filter { it.isNotEmpty() }.joinToString(" · "), color = Color.DarkGray, center = true)
        if (t.seat.isNotEmpty()) Tx((if (t.kind == Mode.HOTEL) tr("Room", "Oda") else tr("Seat", "Koltuk")) + " ${t.seat}", color = Color.DarkGray)
    }
}

@Composable
internal fun TicketEditor(t0: Ticket) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var t by remember { mutableStateOf(t0.copy(surname = t0.surname.ifEmpty { Store.defaultPax()?.last ?: "" })) }
    var busy by remember { mutableStateOf(false) }
    val hotel = t.kind == Mode.HOTEL
    val pick = rememberLauncherForActivityResult(PulsePick.PickVisualMedia()) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                val app = ctx.applicationContext; val id = t.id
                val path = withContext(Dispatchers.IO) { TicketPics.put(app, id, uri) }
                if (path != null) { if (t.image != t0.image) TicketPics.delete(t.image); t = t.copy(image = path) }
                else Toast.makeText(app, tr("The picture could not be stored encrypted", "Görsel şifreli saklanamadı"), Toast.LENGTH_LONG).show()
                busy = false
            }
        }
    }
    RPage(tr("Ticket", "Bilet"), actions = {
        if (Store.tickets.any { it.id == t.id }) RIconBtn("delete", tr("Delete", "Sil")) {
            Store.tickets.removeAll { it.id == t.id }; TicketPics.delete(t.image); TicketPics.delete(t0.image); Store.saveVault(); Nav.back()
        }
        RIconBtn("check", tr("Save", "Kaydet"), enabled = !busy) {
            val i = Store.tickets.indexOfFirst { it.id == t.id }
            if (i >= 0) Store.tickets[i] = t else Store.tickets.add(t)
            if (t0.image != t.image) TicketPics.delete(t0.image)
            Store.saveVault(); Nav.back()
        }
    }) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
            VaultNote()
            RSeg(Mode.entries.map { modeName(it) }, t.kind.ordinal, icons = Mode.entries.map { modeIcon(it) }) { t = t.copy(kind = Mode.entries[it]) }
            RField(t.pnr, if (hotel) tr("Booking number", "Rezervasyon no") else "PNR", "ticket") { t = t.copy(pnr = it.uppercase()) }
            RField(t.surname, tr("Surname", "Soyad"), "person") { t = t.copy(surname = it) }
            RField(t.company, if (hotel) tr("Hotel / site", "Otel / site") else tr("Company", "Firma"), "office") { t = t.copy(company = it) }
            if (!hotel) RField(t.from, tr("From", "Nereden"), "takeoff") { t = t.copy(from = it) }
            RField(t.to, if (hotel) tr("City", "Şehir") else tr("To", "Nereye"), "location") { t = t.copy(to = it) }
            RField(t.date, tr("Date (YYYY-MM-DD)", "Tarih (YYYY-AA-GG)"), "date", KeyboardType.Number) { t = t.copy(date = isoDate(it)) }
            RField(t.time, tr("Time", "Saat"), "clock") { t = t.copy(time = it) }
            if (!hotel) RField(t.number, if (t.kind == Mode.FLIGHT) tr("Flight number (TK1951)", "Uçuş no (TK1951)") else tr("Service / platform", "Sefer / peron"), "seatHash") { t = t.copy(number = it.uppercase()) }
            RField(t.seat, if (hotel) tr("Room", "Oda") else tr("Seat", "Koltuk"), "seat") { t = t.copy(seat = it) }
            RField(t.note, tr("Note", "Not"), "note") { t = t.copy(note = it) }
            RRow("qr", if (t.image.isEmpty()) tr("Boarding pass / QR picture", "Biniş kartı / QR görseli") else tr("Change the picture", "Görseli değiştir"), trailing = { if (busy) RSpin(20.dp) else RIcon("add", T.sub, 20.dp) }) {
                if (!busy) pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            rememberPic(t.image)?.let { Image(it, null, Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(if (T.material) 16.dp else T.radius)), contentScale = ContentScale.FillWidth) }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ---------------------------------------------------------------- alarms

@Composable
internal fun AlarmsScreen() {
    val ctx = LocalContext.current
    var checking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    RPage(tr("Price alarms", "Fiyat alarmları"), actions = {
        if (checking) Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { RSpin(20.dp) }
        else if (Store.alarms.isNotEmpty()) RIconBtn("refresh", tr("Check now", "Şimdi kontrol et")) {
            checking = true
            val app = ctx.applicationContext
            // the check goes on when the page is left
            val job = AppScope.scope.launch { runCatching { AlarmJob.checkAll(app) } }
            scope.launch { job.join(); checking = false }
        }
    }) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (Store.alarms.isEmpty()) item { REmpty("notifications", tr("No price alarms yet", "Kurulu fiyat alarmı yok")) }
            items(Store.alarms, key = { it.id }) { a ->
                RCard(Modifier.animateItem(), { Nav.go(Screen.Results(a.q)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RIcon(modeIcon(a.q.mode), T.text, 22.dp)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Tx(a.q.label(), bold = true)
                            Tx(tr("Target ${money(a.target)} · last ${money(a.last)}", "Hedef ${money(a.target)} · son ${money(a.last)}"), size = 12, color = T.sub)
                        }
                        RIconBtn("delete", tr("Delete", "Sil"), T.sub, 20.dp) { Store.alarms.removeAll { it.id == a.id }; Store.save(); AlarmJob.schedule(ctx) }
                        PSwitch(a.on, { v ->
                            val i = Store.alarms.indexOfFirst { it.id == a.id }
                            if (i >= 0) { Store.alarms[i] = Store.alarms[i].copy(on = v); Store.save(); AlarmJob.schedule(ctx) }
                        })
                    }
                    if (a.hist.size >= 2) Spark(a.hist, Modifier.fillMaxWidth().height(40.dp).padding(top = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun Spark(v: List<Double>, modifier: Modifier) {
    val c = if (v.last() <= v.first()) good() else bad()
    Canvas(modifier) {
        val mn = v.minOrNull() ?: 0.0; val mx = v.maxOrNull() ?: 0.0; val r = (mx - mn).takeIf { it > 0 } ?: 1.0
        val w = 2.dp.toPx(); val h = size.height - 2 * w
        val path = Path()
        v.forEachIndexed { i, x ->
            val px = size.width * i / (v.size - 1); val py = w + h - (h * ((x - mn) / r)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        drawPath(path, c, style = Stroke(w, cap = StrokeCap.Round))
    }
}

// ---------------------------------------------------------------- site accounts

@Composable
internal fun AccountsScreen() {
    var edit by remember { mutableStateOf<Account?>(null) }
    var out by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    RPage(tr("Site accounts", "Site hesapları"), actions = {
        RIconBtn("add", tr("Add a site", "Site ekle")) { edit = Account("u_${System.currentTimeMillis()}", "", "https://") }
        RIconBtn("signout", tr("Sign out of all", "Tümünden çıkış yap")) { out = true }
    }) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { VaultNote() }
            items(Store.accounts.chunked(2), key = { it.first().id }) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { a ->
                        val n = a.codes.split(',', '\n').count { it.isNotBlank() }
                        RCard(Modifier.weight(1f), { Nav.web(a.url, a.name) }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RMark { Tx(a.name.take(1).uppercase(), size = 18, bold = true) }
                                Spacer(Modifier.weight(1f))
                                if (a.student) RIcon("hat", acc(), 20.dp)
                                RIconBtn("tune", tr("Settings", "Ayarlar"), T.sub, 20.dp) { edit = a }
                            }
                            Tx(a.name, bold = true, lines = 1)
                            Tx(listOfNotNull(if (a.student) tr("Student", "Öğrenci") else null, if (n > 0) tr("$n codes", "$n kod") else null).joinToString(" · ").ifEmpty { tr("Sign in", "Giriş yap") }, size = 12, color = T.sub, lines = 1)
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
    if (out) RDialog(tr("Sign out of all sites?", "Tüm sitelerden çıkılsın mı?"), tr("Sign out", "Çıkış yap"), {
        out = false; runCatching { signOutAll() }; Toast.makeText(ctx, tr("Signed out", "Oturumlar kapatıldı"), Toast.LENGTH_SHORT).show()
    }, { out = false }) {}
    edit?.let { a0 ->
        var a by remember(a0.id) { mutableStateOf(a0) }
        val url = a.url.trim().let { if (it.startsWith("https://")) it else "https://" + it.substringAfter("://") }
        val isNew = Store.accounts.none { it.id == a0.id }
        val own = a0.id.startsWith("u_") && !isNew
        RDialog(a0.name.ifEmpty { tr("Add a site", "Site ekle") }, tr("Save", "Kaydet"), {
            val done = a.copy(url = url, name = a.name.trim().ifEmpty { SiteGuard.host(url).removePrefix("www.") })
            val i = Store.accounts.indexOfFirst { it.id == a.id }
            if (i >= 0) Store.accounts[i] = done else Store.accounts.add(done)
            Store.saveVault(); edit = null
        }, { edit = null }, enabled = SiteGuard.host(url).contains('.'), other = if (own) tr("Delete", "Sil") else tr("Cancel", "Vazgeç"),
            onOther = { if (own) { Store.accounts.removeAll { it.id == a0.id }; Store.saveVault() }; edit = null }) {
            if (a0.id.startsWith("u_")) RField(a.name, tr("Name", "Ad"), "tag") { a = a.copy(name = it) }
            RField(a.url, tr("Address", "Adres"), "link", KeyboardType.Uri) { a = a.copy(url = it) }
            RToggle("hat", tr("Student account", "Öğrenci hesabı"), on = a.student) { a = a.copy(student = it) }
            RField(a.member, tr("Member number", "Üyelik no"), "ribbon") { a = a.copy(member = it) }
            RField(a.codes, tr("Promo codes (comma between)", "Promosyon kodları (virgülle)"), "tag", multi = true) { a = a.copy(codes = it) }
        }
    }
}

// ---------------------------------------------------------------- sources

@Composable
internal fun SourcesScreen() {
    var fee by remember { mutableStateOf<Source?>(null) }
    RPage(tr("Sources", "Kaynaklar")) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
            Mode.entries.forEach { m ->
                item { RSection(modeName(m)) }
                items(Sources.of(m), key = { it.id }) { s ->
                    val f = listOfNotNull((Store.feeFix[s.id] ?: 0.0).takeIf { it > 0 }?.let { money(it) }, (Store.feePct[s.id] ?: 0.0).takeIf { it > 0 }?.let { "%$it" }).joinToString(" + ")
                    RRow(if (s.parser >= 0) "globe" else "openNew", s.name, listOf(if (s.parser >= 0) tr("Prices read", "Fiyat okunur") else tr("Link only", "Sadece bağlantı"), s.note, if (f.isNotEmpty()) tr("Fee $f", "Ücret $f") else "").filter { it.isNotEmpty() }.joinToString(" · "),
                        { PSwitch(Store.isOn(s), { Store.sourceOn[s.id] = it; Store.save() }) }) { fee = s }
                }
            }
        }
    }
    fee?.let { s ->
        var fix by remember(s.id) { mutableStateOf((Store.feeFix[s.id] ?: 0.0).let { if (it > 0) it.toString().removeSuffix(".0") else "" }) }
        var pct by remember(s.id) { mutableStateOf((Store.feePct[s.id] ?: 0.0).let { if (it > 0) it.toString().removeSuffix(".0") else "" }) }
        RDialog(s.name, tr("Save", "Kaydet"), {
            Store.feeFix[s.id] = fix.replace(',', '.').toDoubleOrNull() ?: 0.0
            Store.feePct[s.id] = pct.replace(',', '.').toDoubleOrNull() ?: 0.0
            Store.save(); fee = null
        }, { fee = null }, other = tr("Open the site", "Siteyi aç"), onOther = { fee = null; Nav.web(s.url(Forms.of(s.mode).query()), s.name) }) {
            Tx(tr("Service fee / commission", "Hizmet bedeli / komisyon"), color = rt().sub)
            RField(fix, tr("Fixed (₺, per person)", "Sabit (₺, kişi başı)"), "money", KeyboardType.Decimal) { fix = it }
            RField(pct, tr("Percent (%)", "Yüzde (%)"), "percent", KeyboardType.Decimal) { pct = it }
        }
    }
}

// ---------------------------------------------------------------- settings

private val SWATCHES = listOf(0xFFFFFFFF, 0xFF8AB4F8, 0xFF7FD1AE, 0xFFF28B82, 0xFFFDD663, 0xFFC58AF9, 0xFF78D9EC, 0xFFFCAD70, 0xFFFF8BCB, 0xFFB0BEC5)

/** A part of the settings that opens and closes. */
@Composable
private fun Fold(icon: String, title: String, first: Boolean = false, body: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable { mutableStateOf(first) }
    val rot by animateFloatAsState(if (open) 90f else 0f, label = "fold")
    RCard(Modifier.fillMaxWidth().animateContentSize()) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            RIcon(icon, T.text, 22.dp); Tx(title, Modifier.weight(1f).padding(horizontal = 14.dp), size = 16, bold = true)
            Box(Modifier.rotate(rot)) { RIcon("chevronRight", T.sub, 18.dp) }
        }
        if (open) body()
    }
}

/** A row with its value; the choices are in a pop-up. */
@Composable
private fun PickRow(icon: String, title: String, opts: List<String>, sel: Int, onSel: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    RRow(icon, title, trailing = { Tx(opts.getOrElse(sel) { "" }, color = T.sub, lines = 1) }) { open = true }
    if (open) RDialog(title, tr("Close", "Kapat"), { open = false }, { open = false }) {
        opts.forEachIndexed { i, o -> Row(Modifier.fillMaxWidth().clickable { onSel(i); open = false }.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) { PRadio(i == sel) { onSel(i); open = false }; Tx(o, Modifier.padding(start = 8.dp), size = 15) } }
    }
}

/** A value on a slider: kept while it is dragged, saved when it is let go. */
@Composable
private fun SlideRow(icon: String, title: String, value: Float, range: ClosedFloatingPointRange<Float>, text: (Float) -> String, snap: (Float) -> Float, onSet: (Float) -> Unit) {
    var v by remember(value) { mutableFloatStateOf(value) }
    RRow(icon, title, trailing = { Tx(text(snap(v)), color = T.sub) })
    PSlider(v, { v = it }, range, modifier = Modifier.fillMaxWidth()) { onSet(snap(v)) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsScreen() {
    val ctx = LocalContext.current
    val s = Store.settings
    fun hsvOf(c: Int): List<Float> = FloatArray(3).also { android.graphics.Color.colorToHSV(c, it) }.toList()
    var hsv by remember { mutableStateOf(hsvOf(if (s.accent == 0) acc().toArgb() else s.accent)) }
    RPage(tr("Settings", "Ayarlar")) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Fold("palette", tr("Look", "Görünüm"), true) {
                ExtraLookRow(T.text)
                RToggle("motion", tr("Animations", "Animasyonlar"), on = s.anim) { Store.set(s.copy(anim = it)) }
                RToggle("palette", tr("Own colour", "Kendi rengi"), on = s.accent != 0) { on -> Store.set(s.copy(accent = if (on) android.graphics.Color.HSVToColor(hsv.toFloatArray()) else 0)) }
                if (s.accent != 0) {
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SWATCHES.forEach { c ->
                            val on = s.accent == c.toInt()
                            Box(Modifier.size(44.dp).clickable { Store.set(s.copy(accent = c.toInt())); hsv = hsvOf(c.toInt()) }, contentAlignment = Alignment.Center) {
                                Box(Modifier.size(if (on) 42.dp else 34.dp).background(Color(c), CircleShape).border(if (on) 3.dp else 1.dp, if (on) T.text else T.line, CircleShape), contentAlignment = Alignment.Center) { if (on) RIcon("check", onAccent(Color(c)), 18.dp) }
                            }
                        }
                    }
                    val mix = Color(android.graphics.Color.HSVToColor(hsv.toFloatArray()))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(28.dp).background(mix, CircleShape).border(1.dp, T.line, CircleShape))
                        Tx(tr("Palette maker", "Palet yapıcı"), Modifier.padding(start = 12.dp), size = 15)
                    }
                    val save = { Store.set(Store.settings.copy(accent = android.graphics.Color.HSVToColor(hsv.toFloatArray()))) }
                    listOf(tr("Hue", "Ton"), tr("Saturation", "Doygunluk"), tr("Brightness", "Parlaklık")).forEachIndexed { i, name ->
                        Tx(name, size = 12, color = T.sub)
                        PSlider(hsv[i], { v -> hsv = hsv.mapIndexed { k, x -> if (k == i) v else x } }, if (i == 0) 0f..360f else 0f..1f, modifier = Modifier.fillMaxWidth()) { save() }
                    }
                }
            }
            Fold("seat", tr("Travel choices", "Yolculuk tercihleri")) {
                PickRow("seat", tr("Plane seat", "Uçak koltuğu"), SEATS, s.seat) { Store.set(s.copy(seat = it)) }
                PickRow("food", tr("Meal", "Yemek"), MEALS, s.meal) { Store.set(s.copy(meal = it)) }
                PickRow("luggage", tr("Baggage", "Bagaj"), BAGS, s.bag) { Store.set(s.copy(bag = it)) }
                PickRow("bus", tr("Bus seat", "Otobüs koltuğu"), BUS_SEATS, s.busSeat) { Store.set(s.copy(busSeat = it)) }
            }
            Fold("split", tr("Smart connections", "Akıllı aktarma")) {
                SlideRow("hourglass", tr("Shortest connection", "En kısa aktarma"), s.mct.toFloat(), 60f..480f, { m -> val x = m.toInt(); tr("${x / 60} h ${x % 60} min", "${x / 60} sa ${x % 60} dk") }, { Math.round(it / 15) * 15f }) { Store.set(Store.settings.copy(mct = it.toInt())) }
                SlideRow("map", tr("Route detour", "Rota sapması"), s.detour.toFloat(), 1.2f..4f, { String.format(Locale.US, "%.1f×", it) }, { Math.round(it * 10) / 10f }) { Store.set(Store.settings.copy(detour = Math.round(it * 10) / 10.0)) }
                RToggle("moon", tr("Overnight connections", "Gece aktarması"), on = s.overnight) { Store.set(s.copy(overnight = it)) }
            }
            Fold("search", tr("Search", "Arama")) {
                RToggle("sparkle", tr("Smart source choice", "Akıllı kaynak seçimi"), tr("The sites that suit the route", "Rotaya uygun siteler"), s.smartSrc) { Store.set(s.copy(smartSrc = it)) }
                SlideRow("sources", tr("Sources at once", "Paralel kaynak"), s.parallel.toFloat(), 1f..8f, { "${it.toInt()}" }, { Math.round(it).toFloat() }) { Store.set(Store.settings.copy(parallel = it.toInt())) }
                SlideRow("clock", tr("Time for each source", "Kaynak başına süre"), s.timeout.toFloat(), 8f..40f, { tr("${it.toInt()} s", "${it.toInt()} sn") }, { Math.round(it).toFloat() }) { Store.set(Store.settings.copy(timeout = it.toInt())) }
                SlideRow("notifications", tr("Alarm check", "Alarm kontrolü"), s.alarmHours.toFloat(), 1f..24f, { tr("every ${it.toInt()} h", "${it.toInt()} saatte bir") }, { Math.round(it).toFloat() }) { Store.set(Store.settings.copy(alarmHours = it.toInt())); AlarmJob.schedule(ctx) }
            }
            Fold("key", tr("API keys (optional)", "API anahtarları (isteğe bağlı)")) {
                VaultNote()
                RField(s.tpToken, "Travelpayouts token", "key", secret = true) { Store.set(Store.settings.copy(tpToken = it.trim())) }
                Tx(tr("Real flight times for the smart connections", "Akıllı aktarmaya gerçek uçuş saatleri"), size = 12, color = T.sub)
                RField(s.serpKey, "SerpApi key", "key", secret = true) { Store.set(Store.settings.copy(serpKey = it.trim())) }
                Tx("Google Flights / Hotels", size = 12, color = T.sub)
            }
            Fold("history", tr("Data", "Veri")) {
                RRow("history", tr("Clear the search history", "Arama geçmişini temizle"), trailing = {}) { Store.recents.clear(); Store.save(); Toast.makeText(ctx, tr("Cleared", "Temizlendi"), Toast.LENGTH_SHORT).show() }
                RRow("delete", tr("Clear the price history", "Fiyat geçmişini temizle"), tr("The colours of the calendar", "Takvim renkleri"), trailing = {}) { Store.history.clear(); CalCache.clear(); Store.save(); Toast.makeText(ctx, tr("Cleared", "Temizlendi"), Toast.LENGTH_SHORT).show() }
            }
        }
    }
}
