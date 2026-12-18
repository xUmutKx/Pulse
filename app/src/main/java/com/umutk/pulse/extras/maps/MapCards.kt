package com.umutk.pulse.extras.maps

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.nfc.tech.MifareClassic
import android.nfc.tech.MifareUltralight
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PChip
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONObject

/**
 * The person's city transit cards (İstanbulkart, Kentkart cities, Tekirdağ Kart, İzmirim Kart, Ankarakart...).
 *
 * None of these cards lets an outside app read its balance: the money on them sits in sectors locked with the operator's own keys
 * (İstanbulkart is a MIFARE DESFire card, the Kentkart cities use MIFARE cards keyed by Kentkart), and only the city's own app,
 * which gets its keys from its server, opens them. So a tap here tells what the card is (its chip and number) and keeps it, and the
 * balance comes from the city's own way of asking: its page or app, or, for the Kentkart cities, a text message the person sends.
 */
object TransitCards {
    class System(val id: String, val en: String, val tr: String, val cities: String, val page: String, val sms: String? = null)
    val systems = listOf(
        System("istanbulkart", "İstanbulkart", "İstanbulkart", "İstanbul", "https://www.istanbulkart.istanbul/"),
        System("kentkart", "Kentkart", "Kentkart", "Adana, Antalya, Kocaeli, Gaziantep, Sivas, Edirne, Çanakkale, Muğla…", "https://m.kentkart.com/", "4923"),
        System("tekirdag", "Tekirdağ Kart", "Tekirdağ Kart", "Tekirdağ", ""),
        System("izmir", "İzmirim Kart", "İzmirim Kart", "İzmir", ""),
        System("ankara", "Ankarakart", "Ankarakart", "Ankara", ""),
        System("other", "Other card", "Başka kart", "", ""),
    )
    fun sys(id: String) = systems.firstOrNull { it.id == id } ?: systems.last()

    class Card(val name: String, val sys: String, val number: String, val chip: String)
    private fun sp(c: Context) = c.getSharedPreferences("maps", Context.MODE_PRIVATE)
    fun all(c: Context): List<Card> = runCatching {
        val a = JSONArray(sp(c).getString("cards", "[]"))
        (0 until a.length()).map { a.getJSONObject(it) }.map { Card(it.optString("n"), it.optString("s"), it.optString("no"), it.optString("chip")) }
    }.getOrDefault(emptyList())
    private fun save(c: Context, l: List<Card>) = sp(c).edit().putString("cards", JSONArray().also { a -> l.forEach { k -> a.put(JSONObject().put("n", k.name).put("s", k.sys).put("no", k.number).put("chip", k.chip)) } }.toString()).apply()
    fun put(c: Context, k: Card) = save(c, all(c).filterNot { it.number == k.number && it.sys == k.sys } + k)
    fun remove(c: Context, k: Card) = save(c, all(c).filterNot { it.number == k.number && it.sys == k.sys })

    /** what one tap tells: the chip, its serial (as the readers print it, decimal and hex), and whether anything is open to read */
    class Read(val chip: String, val uidHex: String, val uidDec: String, val note: String)

    private fun hex(b: ByteArray) = b.joinToString("") { "%02X".format(it) }

    fun read(t: Tag): Read {
        val uid = t.id ?: ByteArray(0)
        val dec = runCatching { java.math.BigInteger(1, uid.reversedArray()).toString() }.getOrDefault("")
        val techs = t.techList.map { it.substringAfterLast('.') }
        var chip = techs.joinToString(", "); var note = ""
        if ("MifareClassic" in techs) runCatching {
            val m = MifareClassic.get(t); m.connect()
            chip = "MIFARE Classic " + when (m.size) { MifareClassic.SIZE_1K -> "1K"; MifareClassic.SIZE_4K -> "4K"; MifareClassic.SIZE_2K -> "2K"; else -> "Mini" }
            // the sectors that open with the keys every card leaves from the factory with; the balance sectors stay shut
            val keys = listOf(MifareClassic.KEY_DEFAULT, MifareClassic.KEY_MIFARE_APPLICATION_DIRECTORY, MifareClassic.KEY_NFC_FORUM)
            val open = (0 until m.sectorCount).count { s -> keys.any { k -> runCatching { m.authenticateSectorWithKeyA(s, k) }.getOrDefault(false) } }
            note = tr("$open of ${m.sectorCount} sectors open with the public keys; the rest (the balance) are locked with the operator's keys.",
                "${m.sectorCount} bölümün $open tanesi herkese açık anahtarla açılıyor; kalanı (bakiye) işletmenin kendi anahtarıyla kilitli.")
            m.close()
        }.onFailure { note = tr("This phone can't read MIFARE Classic cards (many phones without an NXP chip can't).", "Bu telefon MIFARE Classic kart okuyamıyor (NXP çipi olmayan birçok telefon okuyamaz).") }
        else if ("IsoDep" in techs) runCatching {
            val d = IsoDep.get(t); d.connect(); d.timeout = 1500
            // DESFire: its list of applications (asked without keys); the balance file inside each needs the operator's key
            val r = d.transceive(byteArrayOf(0x90.toByte(), 0x6A, 0, 0, 0))
            val apps = if (r.size >= 2 && r[r.size - 2] == 0x91.toByte()) (0 until (r.size - 2) / 3).map { i -> hex(byteArrayOf(r[i * 3 + 2], r[i * 3 + 1], r[i * 3])) } else emptyList()
            chip = if (apps.isNotEmpty() || r.lastOrNull() == 0x00.toByte()) "MIFARE DESFire" else "ISO 14443-4"
            note = if (apps.isNotEmpty()) tr("Apps on the card: ${apps.joinToString()}. Their balance files are locked with the operator's key.", "Karttaki uygulamalar: ${apps.joinToString()}. Bakiye dosyaları işletmenin anahtarıyla kilitli.")
                else tr("The card answers, but keeps its contents locked.", "Kart cevap veriyor ama içeriğini kilitli tutuyor.")
            d.close()
        }
        else if ("MifareUltralight" in techs) { chip = "MIFARE Ultralight"; note = tr("A paper or single-ride ticket.", "Kağıt ya da tek binişlik bilet.") }
        return Read(chip, hex(uid), dec, note)
    }

    /** the balance the city's own way: its page, or (Kentkart) a text the person sends themselves from their messages app */
    fun ask(c: Context, k: Card) {
        val s = sys(k.sys)
        val i = when {
            s.sms != null && k.number.isNotBlank() -> Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${s.sms}")).putExtra("sms_body", "KENT KART ${k.number}")
            s.page.isNotBlank() -> Intent(Intent.ACTION_VIEW, Uri.parse(s.page))
            else -> null
        } ?: return
        runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    /** the cards panel: tap a card on the back of the phone to read it, keep it with a name, ask its balance */
    @Composable
    fun Sheet(glass: Color, ink: Color, accent: Color, modifier: Modifier = Modifier, close: () -> Unit) {
        val ctx = LocalContext.current
        val act = remember { generateSequence(ctx) { (it as? android.content.ContextWrapper)?.baseContext }.firstNotNullOfOrNull { it as? Activity } }
        var cards by remember { mutableStateOf(all(ctx)) }
        var last by remember { mutableStateOf<Read?>(null) }
        var sysId by remember { mutableStateOf("istanbulkart") }
        var name by remember { mutableStateOf("") }
        var number by remember { mutableStateOf("") }
        val nfc = remember { NfcAdapter.getDefaultAdapter(ctx) }
        DisposableEffect(act, nfc) {
            if (act != null && nfc != null && nfc.isEnabled) runCatching {
                nfc.enableReaderMode(act, { tag -> val r = runCatching { read(tag) }.getOrNull(); act.runOnUiThread { last = r; if (r != null && number.isBlank()) number = r.uidDec } },
                    NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK, null)
            }
            onDispose { if (act != null && nfc != null) runCatching { nfc.disableReaderMode(act) } }
        }
        Column(modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(glass).padding(14.dp).heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MapGlyph("card", ink, 22.dp)
                Text(tr("Transit cards", "Ulaşım kartları"), color = ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp).weight(1f))
                Box(Modifier.size(34.dp).clickable { close() }, contentAlignment = Alignment.Center) { PIcon("close", ink, 20.dp) }
            }
            Text(when {
                nfc == null -> tr("This phone has no NFC.", "Bu telefonda NFC yok.")
                !nfc.isEnabled -> tr("NFC is off: turn it on in the phone's settings, then hold the card to the back.", "NFC kapalı: telefon ayarlarından aç, sonra kartı arkaya tut.")
                else -> tr("Hold the card to the back of the phone.", "Kartı telefonun arkasına tut.")
            }, color = ink.copy(alpha = .75f), fontSize = 13.sp)
            last?.let { r ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(accent.copy(alpha = .12f)).padding(10.dp)) {
                    Text(r.chip, color = ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text(tr("Serial ", "Seri no ") + r.uidDec + " (" + r.uidHex + ")", color = ink.copy(alpha = .8f), fontSize = 12.sp)
                    if (r.note.isNotBlank()) Text(r.note, color = ink.copy(alpha = .7f), fontSize = 12.sp)
                }
            }
            Text(tr("Keep a card", "Kart ekle"), color = ink.copy(alpha = .6f), fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    systems.chunked(3).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { row.forEach { s -> PChip(sysId == s.id, tr(s.en, s.tr)) { sysId = s.id } } } }
                }
            }
            PField(name, { name = it }, tr("Name (my card, mum's card)", "Ad (benim kartım, annemin kartı)"), Modifier.fillMaxWidth(), icon = "edit")
            PField(number, { number = it.filter { ch -> ch.isDigit() } }, tr("Card number (printed on the card)", "Kart numarası (kartın üstünde yazan)"), Modifier.fillMaxWidth(), icon = null)
            Box(Modifier.clip(RoundedCornerShape(14.dp)).background(accent).clickable {
                if (number.isNotBlank()) { put(ctx, Card(name.ifBlank { tr(sys(sysId).en, sys(sysId).tr) }, sysId, number, last?.chip.orEmpty())); cards = all(ctx); name = ""; number = ""; last = null }
            }.padding(horizontal = 16.dp, vertical = 8.dp)) { Text(tr("Keep", "Kaydet"), color = Color.White, fontSize = 14.sp) }
            cards.forEach { k ->
                val s = sys(k.sys)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ink.copy(alpha = .06f)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(k.name, color = ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(tr(s.en, s.tr) + " · " + k.number, color = ink.copy(alpha = .65f), fontSize = 12.sp)
                    }
                    if (s.sms != null || s.page.isNotBlank()) Box(Modifier.clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = .18f)).clickable { ask(ctx, k) }.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text(if (s.sms != null) tr("Balance by SMS", "SMS ile bakiye") else tr("Balance", "Bakiye"), color = accent, fontSize = 12.sp)
                    }
                    Box(Modifier.size(34.dp).clickable { remove(ctx, k); cards = all(ctx) }, contentAlignment = Alignment.Center) { PIcon("delete", ink.copy(alpha = .6f), 18.dp) }
                }
            }
        }
    }
}
