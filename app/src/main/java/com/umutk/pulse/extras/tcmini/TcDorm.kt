package com.umutk.pulse.extras.tcmini

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PProgress
import com.umutk.pulse.R
import com.umutk.pulse.T
import com.umutk.pulse.extras.ucuzbul.PkChoice
import com.umutk.pulse.extras.ucuzbul.PkEmpty
import com.umutk.pulse.extras.ucuzbul.PkField
import com.umutk.pulse.extras.ucuzbul.PkHead
import com.umutk.pulse.extras.ucuzbul.PkRow
import com.umutk.pulse.extras.ucuzbul.pkBad
import com.umutk.pulse.extras.ucuzbul.pkGood
import com.umutk.pulse.tr
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/* The dormitory (GSB / KYK) pages: leaves, the addresses for them, transfer, leaving, requests, events. */

private const val LEAVE = "leave"

/** The page's content, or the way to sign in. */
@Composable
private fun NeedGsb(m: TcModel, content: @Composable () -> Unit) {
    if (m.signedIn) content() else Page {
        LaunchedEffect(Unit) { m.returns(true) }
        PkEmpty(tr("Sign in with e-Devlet for the dormitory pages", "Yurt sayfaları için e-Devlet ile giriş yap"))
        PButton(tr("Sign in", "Giriş yap"), Modifier.fillMaxWidth()) { m.signIn() }
    }
}

@Composable
internal fun LeavePage(m: TcModel) = NeedGsb(m) {
    var days by remember { mutableStateOf("") }
    var list by remember { mutableStateOf<List<JSONObject>?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        coroutineScope {
            val a = async { m.gsb("GET", "/KYK/IzinGunSayisi") }
            val b = async { m.gsb("GET", "/KYK/IzinTalepListesi") }
            val c = async { m.loadHomes(true) }
            days = find(a.await(), "data").orEmpty()
            val l = b.await()
            c.await()
            failed = l == null
            list = rowsOf(l).objects().sortedByDescending { find(it, "baslangictarihi").orEmpty() }
        }
    }
    Page {
        val l = list
        if (l == null) { PProgress(null); return@Page }
        if (days.isNotEmpty()) PCard { InfoRow(R.drawable.tcmini_ic_event, tr("Leave days left: ", "İzin hakkı: ") + days, true) }
        PButton(tr("New leave request", "Yeni izin talebi"), Modifier.fillMaxWidth()) { m.go("leaveForm", tr("New leave", "Yeni izin")) }
        if (l.isEmpty()) PkEmpty(if (failed) tr("The list could not be loaded", "Liste alınamadı") else tr("No leave requests", "İzin talebi yok"))
        l.forEach { o ->
            val st = findInt(o, "durum")
            PCard {
                InfoRow(when (st) { 2 -> R.drawable.tcmini_ic_ok; 4 -> R.drawable.tcmini_ic_no; else -> R.drawable.tcmini_ic_wait }, dmy(find(o, "baslangictarihi")) + "  –  " + dmy(find(o, "bitistarihi")), true,
                    when (st) { 2 -> pkGood; 4 -> pkBad; else -> waitInk })
                val n = findInt(o, "toplamgunsayisi")
                if (n > 0) InfoRow(R.drawable.tcmini_ic_event, tr("$n days", "$n gün"))
                find(o, "aciklama")?.let { InfoRow(R.drawable.tcmini_ic_feedback, it) }
                val home = find(o, "evciid")
                m.homes.firstOrNull { home != null && home.equals(find(it, "id"), true) }?.let { InfoRow(R.drawable.tcmini_ic_place, find(it, "adres").orEmpty()) }
                val id = find(o, "id")
                if (id != null && (st == 1 || st == 2)) {
                    val label = if (st == 1) tr("Cancel the request", "İptal et") else tr("Give the leave back", "İzni boz")
                    PButton(label, danger = true, compact = true) {
                        m.ask = TcAsk(dmy(find(o, "baslangictarihi")) + " – " + dmy(find(o, "bitistarihi")), label) {
                            m.act {
                                val a = m.gsb("POST", if (st == 1) "/KYK/IzinTalepSil" else "/KYK/IzinBoz", JSONObject().put("id", idValue(id))) ?: return@act
                                find(a, "message")?.let { m.toast(it) }
                                m.go(LEAVE, tr("Leave", "İzin"))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun iso(c: Calendar): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(c.time)
private fun shown(c: Calendar?) = if (c == null) "" else String.format(Locale.US, "%02d.%02d.%d", c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH) + 1, c.get(Calendar.YEAR))

@Composable
internal fun LeaveForm(m: TcModel) {
    val ctx = LocalContext.current
    if (m.homes.isEmpty()) {
        Page {
            PkEmpty(tr("There is no address for a leave yet", "Kayıtlı evci adresi yok"))
            PButton(tr("Add an address", "Adres ekle"), Modifier.fillMaxWidth()) { m.go("address", tr("Leave address", "Evci adresi")) }
        }
        return
    }
    var at by remember { mutableIntStateOf(0) }
    var phone by remember { mutableStateOf("") }
    var why by remember { mutableStateOf("") }
    var from by remember { mutableStateOf<Calendar?>(null) }
    var to by remember { mutableStateOf<Calendar?>(null) }
    var ask by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val theme = if (T.dark) android.R.style.Theme_DeviceDefault_Dialog_Alert else android.R.style.Theme_DeviceDefault_Light_Dialog_Alert
    fun day(done: (Calendar) -> Unit) {
        val n = Calendar.getInstance()
        // noon: the date stays the same day in the UTC time the server is given
        DatePickerDialog(ctx, theme, { _, y, mo, d -> done(Calendar.getInstance().apply { set(y, mo, d, 12, 0, 0); set(Calendar.MILLISECOND, 0) }) },
            n.get(Calendar.YEAR), n.get(Calendar.MONTH), n.get(Calendar.DAY_OF_MONTH)).show()
    }
    val names = m.homes.map { find(it, "adres").orEmpty() }
    Page {
        PCard {
            PkRow("location", tr("Address", "Adres"), names.getOrElse(at) { "" }) { ask = true }
            PkRow("calendar", tr("From", "Başlangıç tarihi"), shown(from)) { day { from = it } }
            PkRow("calendar", tr("Until", "Bitiş tarihi"), shown(to)) { day { to = it } }
            PkField(phone, { phone = it }, tr("Phone", "Telefon"), Modifier.fillMaxWidth(), KeyboardType.Phone)
            PkField(why, { why = it }, tr("Reason", "Açıklama"), Modifier.fillMaxWidth(), lines = 3)
        }
        if (busy) PProgress(null) else PButton(tr("Send", "Gönder"), Modifier.fillMaxWidth()) {
            val a = from
            val b = to
            if (phone.isBlank() || why.isBlank() || a == null || b == null) { m.toast(tr("Every field is needed", "Tüm alanları doldur")); return@PButton }
            if (!a.before(b)) { m.toast(tr("The leave must end after it starts", "Başlangıç, bitişten önce olmalı")); return@PButton }
            val o = JSONObject().put("telefon", phone.trim()).put("baslangic", iso(a)).put("bitis", iso(b)).put("aciklama", why.trim()).put("evciId", idValue(find(m.homes.getOrNull(at), "id")))
            busy = true
            m.act {
                val r = try { m.gsb("POST", "/KYK/IzinTalepKaydet", o) } finally { busy = false }
                if (r == null) return@act
                find(r, "message")?.let { m.toast(it) }
                if (find(r, "success") != "false") m.go(LEAVE, tr("Leave", "İzin"))
            }
        }
    }
    if (ask) PkChoice(tr("Address", "Adres"), names, at, { ask = false }) { at = it }
}

@Composable
internal fun AddressPage(m: TcModel) = NeedGsb(m) {
    var ready by remember { mutableStateOf(false) }
    var cities by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var city by remember { mutableIntStateOf(0) }
    var text by remember { mutableStateOf("") }
    var ask by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        m.loadHomes()
        ready = true
        cities = rowsOf(m.gsb("GET", "/KYK/IlListesiGetir")).objects()
    }
    val names = cities.mapIndexed { i, o -> find(o, "iL_AD") ?: (i + 1).toString() }
    Page {
        if (!ready) { PProgress(null); return@Page }
        if (m.homes.isEmpty()) PkEmpty(tr("No address yet", "Kayıtlı adres yok"))
        m.homes.forEach { PCard { InfoRow(R.drawable.tcmini_ic_place, find(it, "adres").orEmpty(), true) } }
        if (cities.isNotEmpty()) PCard {
            PkHead(tr("New address", "Yeni adres"))
            PkRow("location", tr("City", "İl"), names.getOrElse(city) { "" }) { ask = true }
            PkField(text, { text = it }, tr("Full address", "Açık adres"), Modifier.fillMaxWidth(), lines = 3)
            PButton(tr("Save", "Kaydet"), Modifier.fillMaxWidth()) {
                if (text.isBlank()) { m.toast(tr("The address is empty", "Adres yaz")); return@PButton }
                val id = listOf("iL_ID", "ilId", "iL_KOD", "il_kod", "plaka", "id").firstNotNullOfOrNull { find(cities.getOrNull(city), it) }
                val o = JSONObject().put("ilId", id?.toLongOrNull() ?: (city + 1).toLong()).put("adresMetni", text.trim())
                m.act {
                    val r = m.gsb("POST", "/KYK/OgrenciAdresKaydet", o) ?: return@act
                    m.toast(find(r, "message") ?: tr("Saved", "Kaydedildi"))
                    m.go("address", tr("Leave address", "Evci adresi"))
                }
            }
        }
    }
    if (ask) PkChoice(tr("City", "İl"), names, city, { ask = false }) { city = it }
}

/** One open request (transfer, leaving) and its cancelling. */
@Composable
internal fun RequestPage(m: TcModel, get: String, cancel: String, label: String) = NeedGsb(m) {
    var ready by remember { mutableStateOf(false) }
    var o by remember { mutableStateOf<Any?>(null) }
    LaunchedEffect(Unit) { o = m.gsb("GET", get); ready = true }
    Page {
        if (!ready) { PProgress(null); return@Page }
        if (o == null) { PkEmpty(tr("It could not be loaded", "Alınamadı")); return@Page }
        if (fields(o).isEmpty()) { PkEmpty(tr("No open request", "Aktif talep yok")); return@Page }
        PCard {
            Values(o)
            PButton(label, danger = true, compact = true) {
                m.ask = TcAsk("$label?", label) {
                    m.act {
                        val r = m.gsb("POST", cancel, JSONObject()) ?: return@act
                        m.toast(find(r, "sonucMesaji") ?: tr("Done", "Tamam"))
                        m.tick++
                    }
                }
            }
        }
    }
}

@Composable
internal fun WishPage(m: TcModel) = NeedGsb(m) {
    var text by remember { mutableStateOf("") }
    var list by remember { mutableStateOf<List<JSONObject>?>(null) }
    val title = tr("Wish, complaint, request", "Öneri / şikayet / talep")
    LaunchedEffect(Unit) { val a = m.gsb("GET", "/KYK/OgrencininTalepSikayetListesi"); list = (listNamed(a, "talep") ?: rowsOf(a)).objects().asReversed() }
    Page {
        PCard {
            PkField(text, { text = it }, title, Modifier.fillMaxWidth(), lines = 4)
            PButton(tr("Send", "Gönder"), Modifier.fillMaxWidth()) {
                if (text.isBlank()) { m.toast(tr("Nothing is written yet", "Bir şey yaz")); return@PButton }
                m.act {
                    val r = m.gsb("POST", "/KYK/OgrencininTalepSikayetKaydet", JSONObject().put("aciklama", text.trim())) ?: return@act
                    find(r, "sonucMesaji")?.let { m.toast(it) }
                    m.go("wish", title)
                }
            }
        }
        val l = list
        if (l == null) PProgress(null) else if (l.isEmpty()) PkEmpty(tr("No entries", "Kayıt yok"))
        l.orEmpty().forEach { o ->
            PCard {
                Values(o)
                val id = find(o, "talepId") ?: find(o, "id")
                if (id != null) PButton(tr("Delete", "Sil"), danger = true, compact = true) {
                    m.ask = TcAsk(tr("Delete this entry?", "Bu kayıt silinsin mi?"), tr("Delete", "Sil")) {
                        m.act { if (m.gsb("POST", "/KYK/OgrencininSikayetTalebiniSil", JSONObject().put("TalepId", id)) != null) m.go("wish", title) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EventsPage(m: TcModel) = NeedGsb(m) {
    var list by remember { mutableStateOf<List<JSONObject>?>(null) }
    LaunchedEffect(Unit) { list = rowsOf(m.gsb("GET", "/KYK/FaaliyetListByOgrenciTcNo?TcNo=" + android.net.Uri.encode(m.store.tc))).objects().asReversed() }
    Page {
        val l = list
        if (l == null) PProgress(null) else if (l.isEmpty()) PkEmpty(tr("No events", "Etkinlik yok"))
        l.orEmpty().forEach { PCard { Values(it) } }
    }
}
