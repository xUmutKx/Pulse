// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/**
 * Steam mobil gibi arama: yazarken üstte açılan açılır menü (arkadaki sayfa açık kalır, kararır);
 * Enter / "tüm sonuçlar" ile Steam'in sonuç sayfası (Sort by + Filters + N sonuç + satırlar).
 */
@Composable
fun SteamSearch(s: Store, onOpen: (String) -> Unit, onClose: () -> Unit) {
    var q by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var full by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var filterOpen by remember { mutableStateOf(false) }
    var histPage by remember { mutableIntStateOf(0) }
    val st = rememberSearch(s, q, full)
    val focus = remember { FocusRequester() }
    // Ayrıntıdan dönünce klavye açılmasın; yalnız boş aramada odaklan
    val kb = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    // Arama sekmesine her dokunuşta yazı silinir ve klavye hemen açılır; ayrıntıdan dönünce arama olduğu gibi kalır
    var seen by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(PunkSearch.tap) }
    LaunchedEffect(PunkSearch.tap) {
        if (seen != PunkSearch.tap) { seen = PunkSearch.tap; q = ""; full = false }
        if (q.isEmpty()) for (i in 0 until 8) { if (runCatching { focus.requestFocus() }.isSuccess) { kb?.show(); if (i > 0) break }; kotlinx.coroutines.delay(40) }
    }
    // the box is tapped while its results are being read (the keyboard is down): the old text goes, a new one is typed straight away
    val press = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val here = androidx.compose.ui.platform.LocalView.current
    LaunchedEffect(press) { press.interactions.collect { if (it is androidx.compose.foundation.interaction.PressInteraction.Press && q.isNotEmpty() && androidx.core.view.ViewCompat.getRootWindowInsets(here)?.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime()) == false) { q = ""; full = false } } }
    fun submit() { full = true; kb?.hide(); if (q.isNotBlank()) s.noteSearch(q) }
    // scrolling a list closes the keyboard, so the results are not hidden under it
    val dropList = androidx.compose.foundation.lazy.rememberLazyListState()
    val fullList = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(dropList.isScrollInProgress, fullList.isScrollInProgress) { if (dropList.isScrollInProgress || fullList.isScrollInProgress) kb?.hide() }

    @Composable fun Field(mod: Modifier) = TextField(q, { q = it; if (it.isNotBlank()) full = false }, mod.focusRequester(focus), interactionSource = press, singleLine = true, placeholder = { Text(t("Ara", "Search"), color = Steam.dim) },
        leadingIcon = { IconButton(onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t("Geri", "Back"), tint = Steam.dim) } },
        trailingIcon = { if (q.isNotEmpty()) IconButton({ q = "" }) { Icon(Icons.Filled.Close, null, tint = Steam.dim) } else Icon(Icons.Filled.Search, null, tint = Steam.dim) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { submit() }),
        colors = TextFieldDefaults.colors(focusedContainerColor = Steam.card, unfocusedContainerColor = Steam.card, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, focusedTextColor = Color.White, unfocusedTextColor = Color.White, cursorColor = Steam.blue))

    if (full) {
        Column(Modifier.fillMaxSize().background(Steam.bg).statusBarsPadding()) {
            Field(Modifier.fillMaxWidth().padding(12.dp, 8.dp))
            Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.weight(1f).clip(RoundedCornerShape(3.dp)).background(Steam.card).clickable { filterOpen = true }.padding(12.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(t("Sırala: ", "Sort by: "), color = Steam.dim, fontSize = 15.sp)
                    Text(t(s.filters.sort.tr, s.filters.sort.en), color = Steam.link, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Filled.ArrowDropDown, null, tint = Steam.link)
                }
                Box(Modifier.clip(RoundedCornerShape(3.dp)).background(Steam.card).clickable { filterOpen = true }.padding(16.dp, 10.dp)) {
                    Text(t("Filtreler", "Filters") + if (s.filters.count > 0) " (${s.filters.count})" else "", color = Color.White, fontSize = 15.sp)
                }
            }
            Text(t("${st.res.size} sonuç eşleşti.", "${st.res.size} results match your search."), Modifier.padding(14.dp, 12.dp), color = Color.White, fontSize = 14.sp)
            if (st.busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 12.dp), color = Steam.blue)
            LazyColumn(state = fullList) { items(st.res, key = { it.pkg }) { AppRow(s, it, onOpen, showSource = false) } }
        }
        if (filterOpen) SteamFilterPanel(s, st.res) { filterOpen = false }
        return
    }

    // Açılır menü modu: arka plan sayfası görünür kalır, kararır; boşluğa dokununca kapanır
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(remember { MutableInteractionSource() }, null) { onClose() })
        Column(Modifier.fillMaxWidth().background(Steam.panel).statusBarsPadding()) {
            Field(Modifier.fillMaxWidth().padding(12.dp, 8.dp))
            if (st.busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 12.dp), color = Steam.blue)
            val words = remember(q, st.res) {
                if (!Steam.win11 || q.isBlank()) emptyList()
                else (s.searches.filter { it.startsWith(q, true) && !it.equals(q, true) } + st.res.take(6).map { it.name }.filter { it.contains(q, true) })
                    .distinctBy { it.lowercase() }.take(3)
            }
            LazyColumn(Modifier.heightIn(max = 460.dp), state = dropList) {
                if (q.isBlank()) {
                    if (s.searches.isNotEmpty()) item { Text(t("Son aramalar", "Recent searches"), Modifier.padding(14.dp, 8.dp, 14.dp, 2.dp), color = Steam.dim, fontSize = 12.sp) }
                    // five at a time, the older ones on the next pages
                    val pages = (s.searches.size + 4) / 5
                    val at = histPage.coerceIn(0, (pages - 1).coerceAtLeast(0))
                    items(s.searches.drop(at * 5).take(5), key = { "h:$it" }) { h ->
                        Row(Modifier.fillMaxWidth().clickable { q = h }.padding(start = 14.dp, top = 4.dp, bottom = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.History, null, tint = Steam.dim, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(12.dp)); Text(h, color = Color.White, modifier = Modifier.weight(1f))
                            // this one search out of the list
                            Icon(Icons.Filled.Close, t("Kaldır", "Remove"), tint = Steam.dim, modifier = Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).clickable { s.removeSearch(h) }.padding(11.dp))
                        }
                    }
                    if (pages > 1) item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            IconButton({ histPage = at - 1 }, enabled = at > 0) { Icon(Icons.Filled.ChevronLeft, t("Önceki", "Previous"), tint = if (at > 0) Color.White else Steam.dim) }
                            Text("${at + 1} / $pages", color = Steam.dim, fontSize = 13.sp)
                            IconButton({ histPage = at + 1 }, enabled = at < pages - 1) { Icon(Icons.Filled.ChevronRight, t("Sonraki", "Next"), tint = if (at < pages - 1) Color.White else Steam.dim) }
                        }
                    }
                    // all of them, at the bottom of the list
                    if (s.searches.isNotEmpty()) item {
                        Text(t("Arama geçmişini temizle", "Clear search history"), color = Steam.blue, fontSize = 14.sp,
                            modifier = Modifier.fillMaxWidth().clickable { s.clearSearches() }.padding(14.dp, 14.dp))
                    }
                    // nothing typed yet: the popular apps, as Steam shows its top sellers
                    val popular = (s.playTop + s.apps.sortedByDescending { it.updated }).distinctBy { it.pkg }.take(12)
                    if (popular.isNotEmpty()) item { Text(t("Popüler", "Popular"), Modifier.padding(14.dp, 10.dp, 14.dp, 2.dp), color = Steam.dim, fontSize = 12.sp) }
                    items(popular, key = { "p:" + it.pkg }) { a ->
                        Row(Modifier.fillMaxWidth().clickable { onOpen(a.pkg) }.padding(10.dp, 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Capsule(a, Modifier.width(92.dp).height(43.dp), 30, 3)
                            Spacer(Modifier.width(10.dp))
                            Text(a.name, Modifier.weight(1f), color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(a.price.ifBlank { t("Ücretsiz", "Free") }, color = if (a.discount > 0) Steam.greenB else Color.White, fontSize = 13.sp)
                        }
                    }
                } else if (Steam.win11) {
                    // Microsoft Store: a few search words first (magnifier), then the apps with their icon and kind
                    items(words, key = { "w:$it" }) { w ->
                        Row(Modifier.fillMaxWidth().clickable { q = w; submit() }.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Search, null, tint = Steam.dim, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(14.dp))
                            Text(w.lowercase(), color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    items(st.res.take(7), key = { it.pkg }) { a ->
                        Row(Modifier.fillMaxWidth().clickable { s.noteSearch(q); onOpen(a.pkg) }.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(a, 30, 6)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(a.name, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (a.source == "STEAM") t("Oyun", "Game") else a.categories.firstOrNull()?.let { I18n.category(it) } ?: t("Uygulama", "App"), color = Steam.dim, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                    item {
                        Text(t("Tüm sonuçları göster", "See all results") + " (${st.res.size})", Modifier.fillMaxWidth().clickable { submit() }.padding(14.dp), color = Steam.link, fontSize = 14.sp)
                    }
                } else {
                    items(st.res.take(8), key = { it.pkg }) { a ->
                        Row(Modifier.fillMaxWidth().clickable { s.noteSearch(q); onOpen(a.pkg) }.padding(10.dp, 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Capsule(a, Modifier.width(92.dp).height(43.dp), 30, 3)
                            Spacer(Modifier.width(10.dp))
                            Text(a.name, Modifier.weight(1f), color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(a.price.ifBlank { t("Ücretsiz", "Free") }, color = if (a.discount > 0) Steam.greenB else Color.White, fontSize = 13.sp)
                        }
                    }
                    item {
                        Text(t("Tüm sonuçları göster", "See all results") + " (${st.res.size})", Modifier.fillMaxWidth().clickable { submit() }.padding(14.dp), color = Steam.link, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}
