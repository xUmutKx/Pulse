package com.umutk.pulse.extras.tcmini

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PProgress
import com.umutk.pulse.R
import com.umutk.pulse.T
import com.umutk.pulse.extras.ucuzbul.PkEmpty
import com.umutk.pulse.extras.ucuzbul.PkField
import com.umutk.pulse.extras.ucuzbul.PkNote
import com.umutk.pulse.extras.ucuzbul.PkRow
import com.umutk.pulse.extras.ucuzbul.pkBad
import com.umutk.pulse.tr
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale

/* The museum card and e-Nabız: both have a sign-in of their own. What is typed goes to the service and is forgotten; only the session's token is kept. */

/** Name and password. */
@Composable
private fun SignInForm(title: String, icon: Int, first: String, firstKind: KeyboardType, second: String, msg: String, busy: Boolean, go: (String, String) -> Unit) {
    var a by remember { mutableStateOf("") }
    var b by remember { mutableStateOf("") }
    fun send() { if (!busy && a.isNotBlank() && b.isNotEmpty()) { go(a.trim(), b); b = "" } }
    PCard { InfoRow(icon, title, true) }
    PCard {
        PkField(a, { a = it }, first, Modifier.fillMaxWidth(), firstKind, ime = ImeAction.Next)
        PkField(b, { b = it }, second, Modifier.fillMaxWidth(), KeyboardType.Password, password = true, ime = ImeAction.Go) { send() }
    }
    if (msg.isNotEmpty()) Text(msg, color = pkBad, fontSize = 13.sp)
    if (busy) PProgress(null) else PButton(tr("Sign in", "Giriş yap"), Modifier.fillMaxWidth()) { send() }
}

/** The code the service sent; the user types it. */
@Composable
private fun CodeForm(title: String, icon: Int, msg: String, busy: Boolean, again: (() -> Unit)?, cancel: () -> Unit, go: (String) -> Unit) {
    var c by remember { mutableStateOf("") }
    fun send() { if (!busy && c.isNotBlank()) { go(c.trim()); c = "" } }
    PCard { InfoRow(icon, title, true) }
    PCard { PkField(c, { c = it }, tr("Code", "Doğrulama kodu"), Modifier.fillMaxWidth(), KeyboardType.Number, ime = ImeAction.Go) { send() } }
    if (msg.isNotEmpty()) Text(msg, color = pkBad, fontSize = 13.sp)
    if (busy) PProgress(null) else {
        PButton(tr("Confirm", "Doğrula"), Modifier.fillMaxWidth()) { send() }
        if (again != null) PButton(tr("Send the code again", "Kodu tekrar gönder"), Modifier.fillMaxWidth()) { again() }
        PButton(tr("Cancel", "Vazgeç"), Modifier.fillMaxWidth()) { cancel() }
    }
}

// ---------------------------------------------------------------- the museum card

/** The session is over: the page goes back to its sign-in. */
private class Ended : Exception()

private suspend fun museum(m: TcModel, path: String, body: JSONObject, token: String = "", step: Boolean = false): Resp {
    val h = HashMap<String, String>()
    // this service takes the token as it is, without "Bearer"
    if (token.isNotEmpty()) h["Authorization"] = token
    if (step) h["_mfaStepToken"] = "true"
    val r = http(MUSEUM + path, "POST", body.toString(), h)
    if (r.code == 401 && token.isNotEmpty() && token == m.store.museum) { m.store.museum = ""; m.store.museumId = ""; throw Ended() }
    return r
}

private class QrCode(val name: String, val pic: Bitmap, val note: String)

/** Black and white, a dot for each square; drawn sharp at any size. */
private fun qr(text: String): Bitmap {
    val b = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 2))
    val px = IntArray(b.width * b.height) { if (b.get(it % b.width, it / b.width)) 0xFF000000.toInt() else -1 }
    return Bitmap.createBitmap(px, b.width, b.height, Bitmap.Config.ARGB_8888)
}

@Composable
internal fun MuseumPage(m: TcModel) {
    // "login", "code", "cards", "profile"
    var page by remember { mutableStateOf(if (m.store.museum.isEmpty()) "login" else "cards") }
    var step by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var cards by remember { mutableStateOf<List<JSONObject>?>(null) }
    var me by remember { mutableStateOf<JSONObject?>(null) }
    var code by remember { mutableStateOf<QrCode?>(null) }

    fun work(f: suspend () -> Unit) {
        if (busy) return
        busy = true
        msg = ""
        m.act {
            try { f() } catch (e: Ended) { page = "login"; msg = tr("The session has ended", "MüzeKart oturumu kapandı") } finally { busy = false }
        }
    }
    fun signedIn(d: JSONObject) {
        val t = d.str("token")
        m.store.museum = t
        m.store.museumId = d.str("personId").ifEmpty { jwt(t, "personId") }
        cards = null
        page = "cards"
    }
    suspend fun load() {
        val tok = m.store.museum
        // some sign-ins do not say who the person is: the person's page does
        if (m.store.museumId.isEmpty()) m.store.museumId = museum(m, "User/GetPersonInfo", JSONObject(), tok).data?.str("personId", "id").orEmpty()
        val r = museum(m, "User/GetPersonCatalogList", JSONObject().put("personId", m.store.museumId), tok)
        if (!r.ok) msg = tr("The cards could not be loaded ", "Kartlar alınamadı ") + r.brief(160)
        val o = r.json as? JSONObject
        cards = (o?.optJSONArray("data") ?: o?.optJSONArray("Data")).objects()
    }
    fun signOut() { m.store.museum = ""; m.store.museumId = ""; cards = null; me = null; msg = ""; page = "login" }

    BackHandler(code != null || page == "profile" || page == "code") { if (code != null) code = null else { msg = ""; page = if (page == "code") "login" else "cards" } }
    LaunchedEffect(page) { if (page == "cards" && cards == null) work { load() } }

    Page {
        val q = code
        when {
            q != null -> {
                Box(Modifier.align(Alignment.CenterHorizontally).background(Color.White).padding(14.dp)) { Image(q.pic.asImageBitmap(), tr("QR code", "QR kod"), Modifier.size(270.dp), filterQuality = FilterQuality.None) }
                Text(q.name, color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                if (q.note.isNotEmpty()) PkNote(q.note)
                PButton(tr("My cards", "Kartlarım"), Modifier.fillMaxWidth()) { code = null }
            }
            page == "login" -> SignInForm(tr("Sign in to MüzeKart", "MüzeKart'a giriş yap"), R.drawable.tcmini_ic_museum, tr("E-mail", "E-posta"), KeyboardType.Email, tr("Password", "Şifre"), msg, busy) { mail, pass ->
                work {
                    val r = museum(m, "User/CheckLogin", JSONObject().put("email", mail).put("password", pass))
                    val o = r.json as? JSONObject
                    val d = o?.optJSONObject("data") ?: o?.takeIf { it.has("personId") || it.has("token") }
                    if (d == null) { msg = tr("Answer ", "Yanıt ") + r.brief(); return@work }
                    val mfa = d.opt("mfaVerification")
                    // with a second step the token is only good for that step
                    if (mfa != null && mfa != JSONObject.NULL && mfa.toString() != "false") { step = d.str("token"); page = "code" }
                    else if (d.optBoolean("acknowledge", true) && d.str("token").isNotEmpty()) signedIn(d)
                    else msg = d.str("message", "title").ifEmpty { tr("Sign-in failed (code ${r.code})", "Giriş başarısız (kod ${r.code})") }
                }
            }
            page == "code" -> CodeForm(tr("The code sent to your e-mail", "E-postana gelen kod"), R.drawable.tcmini_ic_inbox, msg, busy, {
                work { museum(m, "user/SendOTPCode", JSONObject(), step, true).data?.str("token")?.takeIf { it.isNotEmpty() }?.let { step = it } }
            }, { msg = ""; page = "login" }) { c ->
                work {
                    val r = museum(m, "user/ValidateOTPCode", JSONObject().put("otpCode", c), step, true)
                    val d = (r.json as? JSONObject)?.optJSONObject("data")
                    if (d != null && d.str("token").isNotEmpty()) signedIn(d)
                    else msg = d?.str("message", "title").orEmpty().ifEmpty { tr("The code was not accepted ", "Doğrulama başarısız ") + r.brief() }
                }
            }
            page == "profile" -> me?.let { d ->
                PCard {
                    InfoRow(R.drawable.tcmini_ic_person, (d.str("name") + " " + d.str("lastName", "surname")).trim().ifEmpty { tr("Profile", "Profil") }, true)
                    d.str("email").let { if (it.isNotEmpty()) PkNote(tr("E-mail: ", "E-posta: ") + it) }
                    d.str("phone", "gsm").let { if (it.isNotEmpty()) PkNote(tr("Phone: ", "Telefon: ") + it) }
                }
                PButton(tr("My cards", "Kartlarım"), Modifier.fillMaxWidth()) { page = "cards" }
            }
            else -> {
                if (busy) PProgress(null)
                if (msg.isNotEmpty()) Text(msg, color = pkBad, fontSize = 13.sp)
                val l = cards
                if (l != null && l.isEmpty() && msg.isEmpty()) PkEmpty(tr("No card on this account", "Kayıtlı kart bulunamadı"))
                l.orEmpty().forEach { c ->
                    val name = c.str("catalogDesc", "catalogBriefDesc").ifEmpty { "MüzeKart" }
                    PCard {
                        InfoRow(R.drawable.tcmini_ic_card, name, true)
                        val full = c.str("fullSerialNo", "serialNo")
                        if (full.isNotEmpty()) PkNote(tr("Card number: ", "Kart no: ") + full)
                        c.str("expireDate").let { if (it.isNotEmpty()) PkNote(tr("Valid until: ", "Geçerlilik: ") + dmy(it)) }
                        PButton(tr("Show the QR code", "QR göster"), Modifier.fillMaxWidth()) {
                            work {
                                val serial = c.str("serialNo").ifEmpty { full }
                                val r = museum(m, "User/GenerateDigitalMzkCode", JSONObject().put("catalogNo", c.str("catalogNo")).put("serialNo", serial).put("platform", "android").put("appVersion", "2.1.4"), m.store.museum)
                                val made = r.data?.str("digitalMzkCode").orEmpty()
                                val text = made.ifEmpty { serial }
                                if (text.isEmpty()) msg = tr("The code could not be made ", "QR oluşturulamadı ") + r.brief(160)
                                else code = QrCode(name, qr(text), if (made.isEmpty()) tr("The service gave no code (${r.code}); this is the card number.", "QR sunucudan alınamadı (${r.code}); kart numarası gösteriliyor.") else "")
                            }
                        }
                    }
                }
                PCard {
                    PkRow("person", tr("My details", "Profil bilgilerim")) {
                        work {
                            val r = museum(m, "User/GetPersonInfo", JSONObject().put("personId", m.store.museumId), m.store.museum)
                            if (r.ok && r.data != null) { me = r.data; page = "profile" } else msg = tr("The details could not be loaded ", "Profil alınamadı ") + r.brief(160)
                        }
                    }
                    PkRow("signout", tr("Sign out", "Çıkış yap")) { signOut() }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- e-Nabız

private suspend fun health(m: TcModel, method: String, path: String, body: JSONObject?, auth: Boolean): Resp {
    val r = http(HEALTH + path, method, body?.toString(), if (auth) mapOf("Authorization" to m.store.health) else emptyMap())
    if (r.code == 401 && auth) { m.store.health = ""; m.store.healthId = ""; throw Ended() }
    return r
}

/** The service asks for the password's MD5 next to the password itself. */
private fun md5(s: String) = MessageDigest.getInstance("MD5").digest(s.toByteArray()).joinToString("") { String.format(Locale.US, "%02x", it) }

@Composable
internal fun HealthPage(m: TcModel) {
    // "login", "code", "home", or the address of a list
    var page by remember { mutableStateOf(if (m.store.health.isEmpty()) "login" else "home") }
    var msg by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var id by remember { mutableStateOf("") }
    var profile by remember { mutableStateOf("") }
    var list by remember { mutableStateOf<List<JSONObject>?>(null) }

    fun work(f: suspend () -> Unit) {
        if (busy) return
        busy = true
        msg = ""
        m.act { try { f() } catch (e: Ended) { page = "login"; msg = tr("The session has ended", "e-Nabız oturumu kapandı") } finally { busy = false } }
    }
    fun signedIn(d: JSONObject, pid: String) { m.store.health = d.str("token"); m.store.healthId = d.str("profilID").ifEmpty { pid }; page = "home" }

    BackHandler(page != "login" && page != "home") { msg = ""; page = if (page == "code") "login" else "home" }

    Page {
        when (page) {
            "login" -> SignInForm(tr("Sign in to e-Nabız", "e-Nabız'a giriş yap"), R.drawable.tcmini_ic_health, tr("T.C. identity number", "T.C. kimlik no"), KeyboardType.Number, tr("e-Devlet password", "e-Devlet şifresi"), msg, busy) { tc, pass ->
                work {
                    val r = health(m, "POST", "Account/LoginMobile", JSONObject().put("tcKimlikNo", tc).put("sifre", pass).put("sifreMD5", md5(pass)).put("platform", "android").put("cihazTipi", "android")
                        .put("deviceId", m.store.device).put("appVersion", "1.0"), false)
                    val d = r.data
                    val sms = d != null && (d.opt("smsOnay") == true || d.optInt("smsOnayHataKodu", 0) != 0 || d.optBoolean("smsApproval", false))
                    if (d != null && d.str("token").isNotEmpty()) signedIn(d, "")
                    else if (d != null && sms) { id = tc; profile = d.str("profilID"); page = "code" }
                    else msg = d?.str("message", "mesaj").orEmpty().ifEmpty { tr("Sign-in failed ", "Giriş başarısız ") + r.brief() }
                }
            }
            "code" -> CodeForm(tr("The SMS code sent to your phone", "Telefonuna gelen SMS kodu"), R.drawable.tcmini_ic_inbox, msg, busy, null, { msg = ""; page = "login" }) { c ->
                work {
                    val r = health(m, "POST", "Account/SmsOnayKontrolMobil", JSONObject().put("tcKimlikNo", id).put("profilID", profile).put("smsOTPCode", c).put("otp_tckimlik", id), false)
                    val d = r.data
                    if (d != null && d.str("token").isNotEmpty()) signedIn(d, profile)
                    else msg = d?.str("message", "mesaj").orEmpty().ifEmpty { tr("The code was not accepted ", "Doğrulama başarısız ") + r.brief() }
                }
            }
            "home" -> {
                @Composable fun entry(icon: Int, name: String, path: String) = PCard(Modifier.clickable { list = null; page = path }) { InfoRow(icon, name, true) }
                entry(R.drawable.tcmini_ic_test, tr("My test results", "Tahlil sonuçlarım"), "HastaBilgileri/GetTahlilBilgileriV3")
                entry(R.drawable.tcmini_ic_report, tr("My reports", "Raporlarım"), "HastaBilgileri/GetRaporBilgileriV3")
                entry(R.drawable.tcmini_ic_pill, tr("My medicines", "İlaçlarım"), "HastaBilgileri/GetIlacBilgileri")
                entry(R.drawable.tcmini_ic_event, tr("My appointments", "Randevularım"), "Randevular/GetRandevularV2")
                entry(R.drawable.tcmini_ic_vaccine, tr("My vaccinations", "Aşı takvimim"), "AsiTakvimi/GetAsilar")
                PCard { PkRow("signout", tr("Sign out", "Çıkış yap")) { m.store.health = ""; m.store.healthId = ""; page = "login" } }
            }
            else -> {
                LaunchedEffect(page) {
                    // not through work: another list may be opened while one still loads
                    try {
                        val r = health(m, "GET", page, null, true)
                        val o = r.json as? JSONObject
                        val a = o?.optJSONArray("data") ?: o?.optJSONArray("Data")
                        if (!r.ok || a == null) msg = tr("The list could not be loaded ", "Liste alınamadı ") + r.brief()
                        list = a.objects()
                    } catch (e: Ended) { page = "login"; msg = tr("The session has ended", "e-Nabız oturumu kapandı") }
                }
                if (list == null) PProgress(null)
                if (msg.isNotEmpty()) Text(msg, color = pkBad, fontSize = 13.sp)
                val l = list
                if (l != null && l.isEmpty() && msg.isEmpty()) PkEmpty(tr("No entries", "Kayıt bulunamadı"))
                l.orEmpty().forEach { o ->
                    PCard {
                        InfoRow(R.drawable.tcmini_ic_doc, o.str("ad", "adi", "tetkikAdi", "ilacAdi", "name").ifEmpty { tr("Entry", "Kayıt") }, true)
                        o.str("tarih", "islemTarihi", "date").let { if (it.isNotEmpty()) PkNote(dmy(it), Modifier.padding(start = 30.dp)) }
                    }
                }
            }
        }
    }
}
