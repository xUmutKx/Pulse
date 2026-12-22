package com.umutk.pulse.extras.tcmini

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.ExtraLookRow
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PCheck
import com.umutk.pulse.PChip
import com.umutk.pulse.PIcon
import com.umutk.pulse.PProgress
import com.umutk.pulse.PRadio
import com.umutk.pulse.R
import com.umutk.pulse.T
import com.umutk.pulse.extras.ucuzbul.PkChoice
import com.umutk.pulse.extras.ucuzbul.PkEmpty
import com.umutk.pulse.extras.ucuzbul.PkField
import com.umutk.pulse.extras.ucuzbul.PkHead
import com.umutk.pulse.extras.ucuzbul.PkIcon
import com.umutk.pulse.extras.ucuzbul.PkNote
import com.umutk.pulse.extras.ucuzbul.PkRow
import com.umutk.pulse.extras.ucuzbul.PkSwitch
import com.umutk.pulse.extras.ucuzbul.PkTap
import com.umutk.pulse.extras.ucuzbul.pkGood
import com.umutk.pulse.tr
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The colour of something that still waits, readable on light and dark. */
internal val waitInk: Color get() = if (T.dark) Color(0xFFFBBF24) else Color(0xFF9A6200)

/** A scrolling page of cards. */
@Composable
internal fun Page(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

/** An icon and a line; [bold] for the main line of a card. */
@Composable
internal fun InfoRow(icon: Int, text: String, bold: Boolean = false, tint: Color = if (bold) T.text else T.sub, end: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        PkIcon(icon, tint, 20.dp)
        Text(text, color = if (bold) T.text else T.sub, fontSize = if (bold) 16.sp else 14.sp, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
        end()
    }
}

/** An answer's names and values. */
@Composable
internal fun Values(o: Any?) = fields(o).forEach { (k, v) ->
    Column {
        Text(k.lowercase(TR), color = T.sub, fontSize = 11.sp)
        Text(v, color = T.text, fontSize = 14.sp)
    }
}

// ---------------------------------------------------------------- the first page

internal class Tile(val name: String, val icon: Int, val open: (TcModel) -> Unit)
internal class Section(val id: String, val name: String, val icon: Int, val tiles: List<Tile>)

private const val PORTAL = "https://www.turkiye.gov.tr/"

internal val sections: List<Section> get() = listOf(
    Section("dorm", tr("Dormitory", "Yurt işlemleri"), R.drawable.tcmini_ic_dorm, listOf(
        Tile(tr("Leave", "İzin"), R.drawable.tcmini_ic_event) { it.go("leave", tr("Leave", "İzin")) },
        Tile(tr("Leave address", "Evci adresi"), R.drawable.tcmini_ic_place) { it.go("address", tr("Leave address", "Evci adresi")) },
        Tile(tr("Transfer", "Nakil"), R.drawable.tcmini_ic_swap) { it.go("transfer", tr("Transfer", "Nakil")) },
        Tile(tr("Leaving the dorm", "Kayıt silme"), R.drawable.tcmini_ic_out) { it.go("leaving", tr("Leaving the dorm", "Kayıt silme")) },
        Tile(tr("Requests", "Talep"), R.drawable.tcmini_ic_feedback) { it.go("wish", tr("Wish, complaint, request", "Öneri / şikayet / talep")) },
        Tile(tr("Events", "Etkinlik"), R.drawable.tcmini_ic_star) { it.go("events", tr("Events", "Etkinlik")) },
        Tile(tr("Scholarship", "Burs"), R.drawable.tcmini_ic_school) { it.portal.open(PORTAL + "kyk-ogrenim-katki-kredisi-ve-burs-sorgulama") },
        Tile(tr("Loan debt", "Kredi borcu"), R.drawable.tcmini_ic_money) { it.portal.open(PORTAL + "kyk-ogrenim-katki-kredisi-geri-odeme-sorgulama") },
    )),
    Section("portal", "e-Devlet", R.drawable.tcmini_ic_doc, listOf(
        Tile(tr("Sign in", "Giriş"), R.drawable.tcmini_ic_person) { it.web.openPortal() },
        Tile(tr("Search", "Ara"), R.drawable.tcmini_ic_search) { it.query = ""; it.go("search", tr("Search e-Devlet", "e-Devlet'te ara")) },
        Tile(tr("Main page", "Ana sayfa"), R.drawable.tcmini_ic_home) { it.portal.open(PORTAL) },
        Tile(tr("Inbox", "Gelen kutusu"), R.drawable.tcmini_ic_inbox) { it.portal.open(PORTAL, follow = "gelen kutusu") },
        Tile(tr("My details", "Bilgilerim"), R.drawable.tcmini_ic_card) { it.portal.open(PORTAL, follow = "bilgilerim") },
        Tile(tr("My documents", "Belgelerim"), R.drawable.tcmini_ic_doc) { it.portal.open(PORTAL, follow = "belgelerim") },
    )),
    Section("museum", tr("Museum card", "MüzeKart"), R.drawable.tcmini_ic_museum, listOf(Tile(tr("Museum card", "MüzeKart"), R.drawable.tcmini_ic_card) { it.go("museum", tr("Museum card", "MüzeKart")) })),
    Section("health", "e-Nabız", R.drawable.tcmini_ic_health, listOf(Tile("e-Nabız", R.drawable.tcmini_ic_health) { it.go("health", "e-Nabız") })),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HomePage(m: TcModel) {
    Page {
        if (m.name.isNotEmpty()) PkHead(m.name.uppercase(TR))
        if (m.signedIn) NextLeave(m) else PCard(Modifier.clickable { m.signIn() }) { InfoRow(R.drawable.tcmini_ic_dorm, tr("Sign in to the dormitory service", "Yurt hizmetlerine giriş yap"), true) { PkIcon(R.drawable.tcmini_ic_next, T.sub, 18.dp) } }
        sections.forEach { s ->
            val open = s.id in m.openSections
            Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable { if (!m.openSections.remove(s.id)) m.openSections.add(s.id) }.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                PkIcon(s.icon)
                PkHead(s.name, Modifier.weight(1f).padding(horizontal = 10.dp))
                PkIcon(if (open) R.drawable.tcmini_ic_down else R.drawable.tcmini_ic_next, T.sub, 18.dp)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(T.line))
            if (open) {
                // the sign-in is not offered while the portal's session is open
                val tiles = if (s.id == "portal" && m.store.portal.isNotEmpty()) s.tiles.drop(1) else s.tiles
                tiles.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { t ->
                            PCard(Modifier.weight(1f).clickable { t.open(m) }) {
                                PkIcon(t.icon, T.text, 24.dp, Modifier.align(Alignment.CenterHorizontally))
                                Text(t.name, color = T.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            }
                        }
                        repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                    }
                }
            }
        }
        Used(m, 5)
    }
}

/** The portal's pages the user opens most. */
@Composable
private fun Used(m: TcModel, n: Int) {
    val l = remember(m.tick) { m.store.services(n) }
    if (l.isEmpty()) return
    PkNote(tr("Used often", "Sık kullanılan"), Modifier.padding(top = 6.dp))
    PCard { l.forEach { (t, u) -> Row(Modifier.fillMaxWidth().heightIn(min = 40.dp).clickable { m.portal.open(u) }, verticalAlignment = Alignment.CenterVertically) { InfoRow(R.drawable.tcmini_ic_doc, t, tint = T.text) } } }
}

/** The nearest leave that is not over. */
@Composable
private fun NextLeave(m: TcModel) {
    var state by remember { mutableStateOf<JSONObject?>(null) }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val a = m.gsb("GET", "/KYK/IzinTalepListesi", quiet = true) ?: return@LaunchedEffect
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        state = rowsOf(a).objects().filter { findInt(it, "durum") != 4 && (find(it, "bitistarihi")?.take(10) ?: "").let { e -> e.length == 10 && e >= today } }.minByOrNull { find(it, "baslangictarihi").orEmpty() }
        loaded = true
    }
    PCard(Modifier.clickable { m.go("leave", tr("Leave", "İzin")) }) {
        val it = state
        if (it == null) InfoRow(if (loaded) R.drawable.tcmini_ic_event else R.drawable.tcmini_ic_wait, if (loaded) tr("No leave ahead", "Yaklaşan izin yok") else tr("Leave…", "İzin durumu…"))
        else {
            val ok = findInt(it, "durum") == 2
            InfoRow(if (ok) R.drawable.tcmini_ic_ok else R.drawable.tcmini_ic_wait, dmy(find(it, "baslangictarihi")) + "  –  " + dmy(find(it, "bitistarihi")), true, if (ok) pkGood else waitInk)
            PkNote(if (ok) tr("Approved", "İzin onaylandı") else tr("Waiting for approval", "Onay bekliyor"), Modifier.padding(start = 30.dp))
        }
    }
}

// ---------------------------------------------------------------- the search

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchPage(m: TcModel) {
    var q by remember { mutableStateOf(m.query) }
    val past = remember { m.store.searches }
    fun go(s: String) {
        val x = s.trim()
        if (x.isEmpty()) return
        m.query = x
        m.store.searched(x)
        m.portal.open(PORTAL, search = x)
    }
    Page {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PkField(q, { q = it }, tr("Search e-Devlet", "e-Devlet'te ara"), Modifier.weight(1f), ime = ImeAction.Search, icon = "search") { go(q) }
            PkTap(tr("Search", "Ara"), onClick = { go(q) }) { PIcon("forward", T.text, 22.dp) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            PkNote(if (past.isEmpty()) tr("Examples", "Örnekler") else tr("History", "Geçmiş"), Modifier.weight(1f))
            if (past.isNotEmpty()) PkTap(tr("Clear the history", "Geçmişi temizle"), onClick = { m.store.searches = emptyList(); m.tick++ }) { PIcon("delete", T.text, 18.dp) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            past.ifEmpty { listOf("ikametgah", "ehliyet", "öğrenci belgesi", "sgk hizmet dökümü", "trafik cezası") }.forEach { x -> PChip(false, x) { go(x) } }
        }
        Used(m, 6)
    }
}

// ---------------------------------------------------------------- accounts and settings

@Composable
internal fun ProfilePage(m: TcModel) {
    var open by remember { mutableStateOf(m.store.open) }
    Page {
        PkHead(tr("Dormitory accounts", "Yurt hesapları"))
        PCard {
            m.store.accounts.forEach { o ->
                val id = o.str("tc")
                val me = id == m.store.tc && m.signedIn
                Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(enabled = !me) { m.use(o) }, verticalAlignment = Alignment.CenterVertically) {
                    InfoRow(if (me) R.drawable.tcmini_ic_ok else R.drawable.tcmini_ic_person, o.str("n").ifEmpty { tr("Account", "Hesap") }, true, if (me) pkGood else T.text) {
                        PkTap(tr("Remove", "Kaldır"), onClick = { m.ask = TcAsk(tr("Remove ${o.str("n")} from this phone?", "${o.str("n")} bu telefondan kaldırılsın mı?"), tr("Remove", "Kaldır")) { m.remove(id) } }) { PIcon("close", T.sub, 18.dp) }
                    }
                }
            }
            PkRow("add", tr("Add an account", "Hesap ekle")) { m.addAccount() }
        }
        PkHead(tr("App", "Uygulama"))
        PCard {
            ExtraLookRow()
            PkSwitch("apps", tr("Sections start open", "Bölümler açık başlasın"), open) { open = it; m.store.open = it; m.openSections.clear(); if (it) m.openSections.addAll(sections.map { s -> s.id }) }
            var stay by remember { mutableStateOf(m.store.stay) }
            PkSwitch("key", tr("Stay signed in", "Oturum açık kalsın"), stay) { stay = it; m.store.stay = it }
            PkRow("signout", tr("End the e-Devlet session", "e-Devlet oturumunu kapat")) { m.closePortal(); m.toast(tr("Closed", "Kapatıldı")) }
            PkRow("delete", tr("Delete the history and the pages used often", "Geçmişi ve sık kullanılanları sil")) { m.store.forgetUse(); m.toast(tr("Deleted", "Silindi")) }
        }
        PkNote(tr("Unofficial app. It is not connected to e-Devlet, GSB, MüzeKart or e-Nabız; passwords go only to these services, and are kept (encrypted, on this phone) only while Stay signed in is on.",
            "Resmî olmayan uygulama. e-Devlet, GSB, MüzeKart ve e-Nabız ile bağlantısı yoktur; şifreler yalnızca bu hizmetlere gider ve yalnızca Oturum açık kalsın açıkken bu telefonda şifreli saklanır."), Modifier.padding(horizontal = 4.dp))
    }
}

// ---------------------------------------------------------------- a page of the portal, drawn by the app

@Composable
internal fun PortalPage(m: TcModel) {
    val p = m.portal
    val list = rememberLazyListState()
    LaunchedEffect(p.pageNo) { list.scrollToItem(0) }
    val rows = p.rows
    when {
        p.state == "login" -> Page {
            LaunchedEffect(Unit) { m.returns(false) }
            PCard { InfoRow(R.drawable.tcmini_ic_person, tr("This page needs your e-Devlet sign-in", "Bu sayfa için e-Devlet girişi gerekli"), true) }
            PButton(tr("Sign in", "Giriş yap"), Modifier.fillMaxWidth()) { m.web.openPortal() }
        }
        p.state == "fail" -> Page {
            PkEmpty(tr("The page could not be read", "Sayfa okunamadı"))
            PButton(tr("Try again", "Tekrar dene"), Modifier.fillMaxWidth()) { p.reload() }
        }
        rows == null -> Column(Modifier.padding(14.dp)) { PProgress(null) }
        else -> LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { items(rows) { PortalRow(p, it) } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PortalRow(p: TcPortal, r: PRow) {
    when (r) {
        is PRow.Block -> PCard {
            r.lines.forEach { l ->
                if (l.text.isNotEmpty()) when (l.kind) {
                    "h" -> PkHead(l.text)
                    "H" -> Text(l.text, color = T.sub, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    else -> Text(l.text, color = T.text, fontSize = if (l.kind == "r") 13.sp else 14.sp)
                }
                if (l.acts.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { l.acts.forEach { (t, at) -> PButton(t, compact = true) { p.press(at) } } }
            }
        }
        // a link is a row with an arrow, a button of the page is a button
        is PRow.Press -> if (r.main) PButton(r.text, Modifier.fillMaxWidth()) { p.press(r.at) }
            else PCard(Modifier.clickable { p.press(r.at) }) { Row(verticalAlignment = Alignment.CenterVertically) { Text(r.text, color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f)); PkIcon(R.drawable.tcmini_ic_next, T.sub, 16.dp) } }
        is PRow.Field -> PCard {
            if (r.label.isNotEmpty()) PkNote(r.label)
            PkField(p.values[r.at].orEmpty(), { p.type(r.at, it) }, r.label, Modifier.fillMaxWidth(),
                when (r.type) { "password" -> KeyboardType.Password; "number", "tel" -> KeyboardType.Phone; "email" -> KeyboardType.Email; else -> KeyboardType.Text },
                password = r.type == "password", lines = if (r.type == "area") 4 else 1)
        }
        is PRow.Pick -> {
            var ask by remember(r) { mutableStateOf(false) }
            val sel = p.values[r.at]?.toIntOrNull() ?: 0
            PCard(Modifier.clickable { ask = true }) {
                if (r.label.isNotEmpty()) PkNote(r.label)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(r.options.getOrElse(sel) { tr("Choose", "Seç") }, color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    PkIcon(R.drawable.tcmini_ic_down, T.sub, 16.dp)
                }
            }
            if (ask) PkChoice(r.label.ifEmpty { tr("Choose", "Seç") }, r.options, sel, { ask = false }) { p.choose(r.at, it) }
        }
        is PRow.Tick -> PCard(Modifier.clickable { p.tick(r) }) {
            val on = p.values[r.at] == "1"
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (r.radio) PRadio(on) { p.tick(r) } else PCheck(on, { p.tick(r) })
                Text(r.label.ifEmpty { tr("Option", "Seçenek") }, color = T.text, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
