package com.umutk.pulse.extras.tcmini

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.R
import com.umutk.pulse.T
import com.umutk.pulse.extras.ucuzbul.PkHead
import com.umutk.pulse.extras.ucuzbul.pkGood
import com.umutk.pulse.tr

private const val NABIZ = "https://enabiz.gov.tr/"

/** A place of e-Nabız: its name here, its icon, and the names it can have in the site's menu, the best first. */
private class Care(val name: String, val icon: Int, vararg val menu: String)

private val cares: List<Pair<String, List<Care>>> get() = listOf(
    tr("My health", "Sağlığım") to listOf(
        Care(tr("Appointments", "Randevular"), R.drawable.tcmini_ic_event, "randevularım", "randevu işlemleri", "randevu"),
        Care(tr("Visits", "Ziyaretler"), R.drawable.tcmini_ic_land, "ziyaretlerim", "hastane ziyaretlerim", "ziyaret"),
        Care(tr("Test results", "Tahliller"), R.drawable.tcmini_ic_test, "tahlillerim", "tahlil sonuçlarım", "tahlil"),
        Care(tr("Prescriptions", "Reçeteler"), R.drawable.tcmini_ic_pill, "ilaç reçetelerim", "reçetelerim", "reçete"),
        Care(tr("My medicines", "İlaçlar"), R.drawable.tcmini_ic_pill, "ilaçlarım", "ilaç kullanım"),
        Care(tr("Reports", "Raporlar"), R.drawable.tcmini_ic_report, "raporlarım", "rapor"),
        Care(tr("Scans", "Görüntüler"), R.drawable.tcmini_ic_search, "radyolojik görüntülerim", "görüntülerim", "radyoloji"),
        Care(tr("Diagnoses", "Hastalıklar"), R.drawable.tcmini_ic_health, "hastalıklarım", "tanılarım"),
        Care(tr("Vaccines", "Aşılar"), R.drawable.tcmini_ic_vaccine, "aşı takvimi", "aşılarım", "aşı"),
    ),
    tr("Records", "Kayıtlar") to listOf(
        Care(tr("Discharge notes", "Epikriz"), R.drawable.tcmini_ic_doc, "epikriz"),
        Care(tr("Pathology", "Patoloji"), R.drawable.tcmini_ic_test, "patoloji"),
        Care(tr("Allergies", "Alerjiler"), R.drawable.tcmini_ic_leaf, "alerjilerim", "alerji"),
        Care(tr("Glasses", "Gözlük"), R.drawable.tcmini_ic_pill, "optik reçetelerim", "optik"),
        Care(tr("Devices", "Tıbbi cihaz"), R.drawable.tcmini_ic_work, "tıbbi cihaz reçetelerim", "tıbbi cihaz"),
        Care(tr("Documents", "Dokümanlar"), R.drawable.tcmini_ic_doc, "dokümanlarım", "doküman"),
    ),
    tr("More", "Diğer") to listOf(
        Care(tr("Emergency notes", "Acil notlar"), R.drawable.tcmini_ic_call, "acil durum notlarım", "acil durum"),
        Care(tr("Blood donation", "Kan bağışı"), R.drawable.tcmini_ic_health, "kan bağışı"),
        Care(tr("Organ donation", "Organ bağışı"), R.drawable.tcmini_ic_people, "organ bağışı"),
        Care(tr("Insurance", "Sigorta"), R.drawable.tcmini_ic_shield, "sigorta"),
        Care(tr("Who looked", "Erişimler"), R.drawable.tcmini_ic_shield, "erişim bilgilerim", "erişim"),
        Care(tr("My profile", "Profilim"), R.drawable.tcmini_ic_person, "profil bilgilerim", "profil düzenle", "profil"),
    ),
)

/** e-Nabız as pages of the app: every place is a button here, its records are drawn by [RecCard]. */
@Composable
internal fun HealthPage(m: TcModel) = Page {
    cares.forEach { (t, l) ->
        PkHead(t, Modifier.padding(top = 4.dp))
        l.chunked(3).forEach { row -> TileRow(row.map { c -> TileFace(c.name, c.icon) { m.portal.open(NABIZ, via = true, name = c.name, step = c.menu.toList()) } }) }
    }
}

private val DAY = Regex("^(\\d{1,2})[./](\\d{1,2})[./](\\d{4})(?:\\s+(\\d{1,2}:\\d{2}))?.*", RegexOption.DOT_MATCHES_ALL)
private val RANGE = Regex("(-?\\d+(?:[.,]\\d+)?)\\s*[-–]\\s*(-?\\d+(?:[.,]\\d+)?)")
private val NUMBER = Regex("^\\s*[<>]?\\s*(-?\\d+(?:[.,]\\d+)?)")
private val MONTHS = listOf("Oca", "Şub", "Mar", "Nis", "May", "Haz", "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara")
private val MONTHS_EN = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private val TITLE = Regex("tahlil|işlem ad|ilaç|tanı|hastane|kurum|tesis|hizmet|belge|aşı|açıklama|adı")

private fun num(s: String) = s.replace(',', '.').toDoubleOrNull()

/** A row of a table with the names of its columns: the date at the left, the main text, and the rest under it; a test result with its place in the normal range. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RecCard(p: TcPortal, r: PRow.Rec) {
    val day = r.cells.firstOrNull { DAY.matches(it.second) }
    val rest = r.cells.filter { it !== day }
    fun words(c: Pair<String, String>) = c.second.any { it.isLetter() }
    val head = rest.firstOrNull { TITLE.containsMatchIn(it.first.lowercase(TR)) && words(it) } ?: rest.firstOrNull { words(it) } ?: rest.firstOrNull()
    val range = rest.firstOrNull { "referans" in it.first.lowercase(TR) }?.second?.let { RANGE.find(it) }?.let { x -> num(x.groupValues[1])?.let { a -> num(x.groupValues[2])?.let { b -> a to b } } }?.takeIf { it.second > it.first }
    val result = rest.firstOrNull { c -> c !== head && c.first.lowercase(TR).let { "sonuç" in it && "birim" !in it && "tarih" !in it } }
    val value = result?.second?.let { NUMBER.find(it) }?.let { num(it.groupValues[1]) }
    PCard {
        Row(verticalAlignment = Alignment.Top) {
            if (day != null) {
                val (d, mo, y, h) = DAY.find(day.second)!!.destructured
                Column(Modifier.width(52.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(d.trimStart('0'), color = Look.accent.copy(alpha = 1f), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text((mo.toInt() - 1).let { tr(MONTHS_EN.getOrElse(it) { "" }, MONTHS.getOrElse(it) { "" }) } + " " + y, color = T.sub, fontSize = 11.sp)
                    if (h.isNotEmpty()) Text(h, color = T.text, fontSize = 12.sp)
                }
            }
            Column(Modifier.weight(1f).padding(start = if (day != null) 12.dp else 0.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (head != null) Text(head.second, color = T.text, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
                val ink = if (value == null || range == null) T.text else if (value in range.first..range.second) pkGood else if (T.dark) Color(0xFFFF8A80) else Color(0xFFC62828)
                if (result != null) Text(result.second, color = ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                if (value != null && range != null) RangeBar(value, range, ink)
                rest.filter { it !== head && it !== result }.forEach { (k, v) ->
                    if (k.isEmpty()) Text(v, color = T.text, fontSize = 13.sp)
                    else Row { Text(k, color = T.sub, fontSize = 12.sp, modifier = Modifier.width(96.dp)); Text(v, color = T.text, fontSize = 13.sp, modifier = Modifier.weight(1f)) }
                }
                if (r.acts.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) { r.acts.forEach { (t, at) -> PButton(t, compact = true) { p.press(at) } } }
            }
        }
    }
}

/** The normal range is the green middle half of the line; the mark is the result. */
@Composable
private fun RangeBar(v: Double, r: Pair<Double, Double>, ink: Color) {
    val at = (0.25 + (v - r.first) / (r.second - r.first) * 0.5).coerceIn(0.01, 0.98).toFloat()
    val shape = RoundedCornerShape(if (T.material) 3.dp else 0.dp)
    Box(Modifier.fillMaxWidth().height(14.dp), contentAlignment = Alignment.CenterStart) {
        Row(Modifier.fillMaxWidth().height(5.dp).clip(shape).background(T.line)) { Box(Modifier.weight(1f)); Box(Modifier.weight(2f).fillMaxHeight().background(pkGood.copy(alpha = 0.55f))); Box(Modifier.weight(1f)) }
        Row(Modifier.fillMaxWidth()) { Box(Modifier.weight(at)); Box(Modifier.width(4.dp).height(14.dp).clip(shape).background(ink)); Box(Modifier.weight(1f - at)) }
    }
}
