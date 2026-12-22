// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.OutlinedTextField
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val W = Color.White

private class NativePage(val key: String, val icon: ImageVector, val tr: String, val en: String)

/** Opened from the profile's Community row: these three show together as tabs. */
private val COMMUNITY_GROUP = listOf("community", "workshop", "market")

private val NATIVE_PAGES = listOf(
    NativePage("points", Icons.Filled.Stars, "Puan dükkanı", "Point Shop"),
    NativePage("community", Icons.Filled.Groups, "Topluluk", "Community"),
    NativePage("market", Icons.Filled.Storefront, "Pazar", "Market"),
    NativePage("workshop", Icons.Filled.Build, "Atölye", "Workshop"),
)

/** The store's own Point Shop, Community, Market and Workshop pages. */
@Composable
fun NativePageScreen(start: String, s: Store, onOpen: (String) -> Unit, onBack: () -> Unit) {
    var cur by remember { mutableStateOf(start) }
    val page = NATIVE_PAGES.firstOrNull { it.key == cur } ?: NATIVE_PAGES.first()
    Column(Modifier.fillMaxSize().background(Steam.panel).statusBarsPadding().verticalScroll(rememberScrollState())) {
        Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t("Geri", "Back"), tint = W) }
            Text(t(page.tr, page.en), color = W, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        if (page.key in COMMUNITY_GROUP) Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            COMMUNITY_GROUP.forEach { k -> val p = NATIVE_PAGES.first { it.key == k }
                FilterChip(p.key == page.key, { cur = p.key }, { Text(t(p.tr, p.en), maxLines = 1, softWrap = false) },
                    leadingIcon = { Icon(p.icon, null, modifier = Modifier.size(18.dp)) })
            }
        }
        Spacer(Modifier.height(8.dp))
        when (page.key) {
            "points" -> PointShopPane(s)
            "market" -> MarketPane()
            "workshop" -> WorkshopPane()
            else -> {
                if (s.steamId.isNotBlank()) CommunityPane(s.steamId)
                CommunityHub { id -> onOpen(s.steamPkg(id.toLong(), "?", "https://cdn.akamai.steamstatic.com/steam/apps/$id/header.jpg", "", 0)) }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PaneCard(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).clip(RoundedCornerShape(Steam.corner.dp)).background(Steam.card).padding(14.dp),
    content = content,
)

@Composable
internal fun MarketPane(appId: Int = 730) {
    var query by remember { mutableStateOf("") }
    var items by remember { mutableStateOf<List<SteamMarket.Listing>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun load(q: String) {
        scope.launch {
            busy = true; error = null
            runCatching { SteamMarket.search(q, appId) }.onSuccess { items = it }.onFailure { error = it.message }
            busy = false
        }
    }
    LaunchedEffect(appId) { load("") }
    PaneCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.OutlinedTextField(query, { query = it }, singleLine = true, modifier = Modifier.weight(1f),
                placeholder = { Text(t("Eşya ara", "Search items"), color = Steam.dim) })
            IconButton({ load(query) }) { Icon(Icons.Filled.Search, t("Ara", "Search"), tint = W) }
        }
        if (busy) Text(t("Yükleniyor…", "Loading…"), color = Steam.dim, modifier = Modifier.padding(top = 8.dp))
        error?.let { Text(t("Pazar açılamadı: ", "Market failed: ") + it, color = Steam.dim, modifier = Modifier.padding(top = 8.dp)) }
    }
    items.forEach { m ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clip(RoundedCornerShape(Steam.corner.dp)).background(Steam.card).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            coil.compose.AsyncImage(m.icon.ifEmpty { null }, null, Modifier.size(48.dp))
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(m.name, color = W, fontWeight = FontWeight.Bold, maxLines = 2)
                Text(m.game + " · " + m.count + " " + t("ilan", "listings"), color = Steam.dim, fontSize = 12.sp)
            }
            Text(m.price, color = Steam.greenA, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun WorkshopPane(appId: Int = 440) {
    var items by remember { mutableStateOf<List<SteamWorkshop.Item>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(appId) {
        items = null; error = null
        runCatching { SteamWorkshop.browse(appId) }.onSuccess { items = it }.onFailure { error = it.message }
    }
    when {
        error != null -> PaneCard { Text(t("Atölye açılamadı: ", "Workshop failed: ") + error, color = Steam.dim) }
        items == null -> PaneCard { Text(t("Yükleniyor…", "Loading…"), color = Steam.dim) }
        items!!.isEmpty() -> PaneCard { Text(t("Öğe bulunamadı.", "No items found."), color = Steam.dim) }
        else -> items!!.chunked(2).forEach { row ->
            Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { it ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(Steam.corner.dp)).background(Steam.card).padding(8.dp)) {
                        coil.compose.AsyncImage(it.image.ifEmpty { null }, null, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(Steam.corner.dp)))
                        Text(it.title, color = W, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 2, modifier = Modifier.padding(top = 6.dp))
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CommunityPane(steamId: String) {
    var profile by remember { mutableStateOf<SteamCommunity.Profile?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(steamId) {
        if (steamId.isNotBlank()) runCatching { SteamCommunity.profile(steamId) }.onSuccess { profile = it }.onFailure { error = it.message }
    }
    when {
        error != null -> PaneCard { Text(t("Profil açılamadı: ", "Profile failed: ") + error, color = Steam.dim) }
        profile == null -> PaneCard { Text(t("Yükleniyor…", "Loading…"), color = Steam.dim) }
        else -> profile!!.let { p ->
            PaneCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    coil.compose.AsyncImage(p.avatar.ifEmpty { null }, null, Modifier.size(64.dp).clip(CircleShape))
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(p.name, color = W, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(p.online, color = Steam.dim, fontSize = 13.sp)
                    }
                }
            }
            PaneCard {
                InfoLine(t("Üyelik tarihi", "Member since"), p.memberSince)
                InfoLine(t("VAC yasağı", "VAC bans"), p.vacBans.toString())
                InfoLine(t("Ticaret durumu", "Trade status"), p.tradeBan)
                InfoLine(t("Sınırlı hesap", "Limited account"), if (p.limited) t("Evet", "Yes") else t("Hayır", "No"))
                InfoLine(t("Gizlilik", "Privacy"), p.privacy)
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) = Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
    Text(label, color = Steam.dim, modifier = Modifier.weight(1f))
    Text(value, color = W, fontWeight = FontWeight.Bold)
}


/** Workshop and Market of one game, opened from its page (the game's own items, not the whole store). */
@Composable
fun GameWorkshopMarket(appId: Int) {
    var open by remember(appId) { mutableStateOf<String?>(null) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("workshop" to t("Atölye", "Workshop"), "market" to t("Pazar", "Market")).forEach { (k, label) ->
            FilterChip(open == k, { open = if (open == k) null else k }, { Text(label, maxLines = 1, softWrap = false) })
        }
    }
    when (open) {
        "workshop" -> WorkshopPane(appId)
        "market" -> MarketPane(appId)
    }
}
