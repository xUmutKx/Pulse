// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

private fun sourceFavicon(source: String) = when (source) {
    "PLAY" -> "play.google.com"
    "FDROID" -> "f-droid.org"
    "APTOIDE" -> "aptoide.com"
    "GITHUB" -> "github.com"
    "GITLAB" -> "gitlab.com"
    "CODEBERG" -> "codeberg.org"
    "OBTAINIUM" -> "obtainium.imranr.dev"
    "STEAM" -> "store.steampowered.com"
    "APKCOMBO" -> "apkcombo.com"; "APKMIRROR" -> "apkmirror.com"; "APKMODY" -> "apkmody.mobi"; "AN1" -> "an1.com"; "MODYOLO" -> "modyolo.com"
    "LITEAPKS" -> "liteapks.com"; "UPTODOWN" -> "uptodown.com"; "APKPURE" -> "apkpure.com"; "PDALIFE" -> "pdalife.com"; "TAPTAP" -> "taptap.io"
    "APKFAB" -> "apkfab.com"; "APKSUPPORT" -> "apk.support"; "HAPPYMOD" -> "happymod.com"; "APKDONE" -> "apkdone.com"; "FIVEPLAY" -> "5play.org"
    "MORPHE" -> "github.com"
    else -> null
}

@Composable
internal fun SourceIcon(source: String, size: Int = 16) {
    val host = sourceFavicon(source)
    if (host != null) {
        AsyncImage("https://www.google.com/s2/favicons?domain=$host&sz=64", sourceName(source),
            Modifier.size(size.dp).clip(RoundedCornerShape(3.dp)))
    } else {
        Box(Modifier.size(size.dp).clip(RoundedCornerShape(3.dp)).background(sourceColor(source)))
    }
}

/** Source mark and name; the icon is fetched from the source's own host. */
@Composable
fun SourceTag(source: String, color: Color = Steam.dim) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SourceIcon(source)
        Spacer(Modifier.width(6.dp))
        Text(sourceName(source), color = color, fontSize = 11.sp, maxLines = 1)
    }
}

/**
 * The sources of an app in one closed row, as before: on the left the chosen source, on the right the chosen version, then the get
 * button. A tap on the source opens the list of every source under it (Google Play, F-Droid, IzzyOnDroid, GitHub, Aptoide, the APK
 * sites; the sites that need their own page are in the same list and open in the store's browser); a tap on the version opens that
 * source's versions under it. Sources show up as they are found.
 */
@Composable
fun SourcesRow(s: Store, a: AppItem) {
    if (a.source == "STEAM" || a.source == "LOCAL") return
    val ctx = LocalContext.current
    val c = srcPal()
    val scope = rememberCoroutineScope()
    fun key(it: AppItem) = "${it.source}:${it.extra["repo"].orEmpty()}:${it.apkUrl.ifBlank { it.extra["ref"] ?: it.pkg }}"
    var list by remember(a.pkg) { mutableStateOf(listOf(a).filter { it.hasDownloadableApk }) }
    var searching by remember(a.pkg) { mutableStateOf(true) }
    LaunchedEffect(a.pkg) {
        try {
            s.sourcesOf(a.pkg) { part -> list = (list + part).filter { it.hasDownloadableApk }.distinctBy(::key) }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) { }
        searching = false
    }
    var picked by remember(a.pkg) { mutableStateOf<AppItem?>(null) }
    val src = picked ?: list.firstOrNull()
    var version by remember(a.pkg) { mutableStateOf<AppItem?>(null) }
    var versions by remember(a.pkg, src?.let(::key)) { mutableStateOf<List<AppItem>?>(null) }
    LaunchedEffect(a.pkg, src?.let(::key)) { versions = src?.let { s.versionsOf(it) } }
    var openSrc by remember(a.pkg) { mutableStateOf(false) }
    var openVer by remember(a.pkg) { mutableStateOf(false) }
    // the real package name, when known: the sites that search by it land on the right app
    val real = s.ghReal(a.pkg).takeIf { !it.contains(':') && it.contains('.') }
    // the sites that hand files out only to people (no direct download): their search opens in the phone's own browser; a direct site
    // that blocked the store or found nothing simply is not listed
    val web = Mirrors.sites.filter { !it.direct && Mirrors.on(it.id) }
    // Helper for Morphe: fetches the original APK from APKMirror (and the others) itself and hands it back to be installed here
    val helperPkg = real ?: a.pkg.takeIf { !it.contains(':') && it.contains('.') }
    val helper = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { r ->
        val data = r.data
        if (r.resultCode == android.app.Activity.RESULT_OK && data != null && helperPkg != null) scope.launch {
            val item = runCatching { MorpheHelper.take(ctx, a, helperPkg, data) }.getOrNull()
            if (item != null) s.getOrUpdate(item, ctx) else s.report(t("Helper for Morphe dosya vermedi", "Helper for Morphe gave no file"))
        }
    }
    val count = list.size + web.size + (if (helperPkg != null) 1 else 0)

    Column(Modifier.fillMaxWidth().padding(top = 12.dp).clip(c.shape).background(c.box).then(c.border)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            // the chosen source
            Row(Modifier.weight(1f).fillMaxHeight().clickable { openSrc = !openSrc; openVer = false }.padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                if (src != null) SourceIcon(src.source)
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text(src?.let { s.sourceLabel(it) } ?: if (searching) t("Kaynaklar aranıyor…", "Looking for sources…") else t("Kaynak seç", "Pick a source"), color = c.text, fontSize = 13.sp, maxLines = 1)
                    Text(t("$count kaynak", "$count sources") + if (searching) " · …" else "", color = c.dim, fontSize = 11.sp, maxLines = 1)
                }
                Icon(if (openSrc) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = c.dim, modifier = Modifier.size(18.dp))
            }
            Box(Modifier.width(1.dp).fillMaxHeight().background(c.line))
            // the chosen version
            val v = versions
            Row(Modifier.weight(.85f).fillMaxHeight().clickable(enabled = (v?.size ?: 0) > 1) { openVer = !openVer; openSrc = false }.padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text((version ?: src)?.versionName?.ifBlank { null } ?: t("Güncel", "Latest"), color = c.text, fontSize = 13.sp, maxLines = 1)
                    Text(when { v == null -> "…"; v.size <= 1 -> t("yalnız güncel", "latest only"); else -> t("${v.size} sürüm", "${v.size} versions") }
                        + ((version ?: src)?.apkSize?.takeIf { it > 0 }?.let { " · " + sizeText(it) } ?: ""), color = c.dim, fontSize = 11.sp, maxLines = 1)
                }
                if ((v?.size ?: 0) > 1) Icon(if (openVer) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = c.dim, modifier = Modifier.size(18.dp))
            }
            // get the chosen file (no file of its own yet: the list opens, so a site or the helper can be picked)
            Box(Modifier.fillMaxHeight().background(c.go).clickable { (version ?: src)?.let { s.getOrUpdate(it, ctx) } ?: run { openSrc = true; openVer = false } }.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Download, t("İndir", "Get"), tint = c.onGo, modifier = Modifier.size(20.dp))
            }
        }
        if (openSrc) {
            // every source in one list: the source on the left (tap = choose it), its versions on the right (tap one = choose that version)
            list.forEach { o ->
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
                SourcePickLine(s, o, chosen = o == src, c) { ver -> picked = o; version = ver; openSrc = false }
            }
            if (helperPkg != null) {
                val has = remember(openSrc) { MorpheHelper.installed(ctx) }
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
                Row(Modifier.fillMaxWidth().clickable {
                    openSrc = false
                    if (has) runCatching { helper.launch(MorpheHelper.request(ctx, helperPkg, a.name)) }.onFailure { s.report(t("Helper for Morphe açılamadı", "Could not open Helper for Morphe")) }
                    else openOutside(ctx, MorpheHelper.RELEASES)
                }.padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    SourceIcon("APKMIRROR"); Spacer(Modifier.width(6.dp))
                    Column(Modifier.weight(1f)) {
                        Text("APKMirror · Helper for Morphe", color = c.text, fontSize = 13.sp, maxLines = 1)
                        Text(if (has) t("orijinal APK'yı yardımcı indirir, burada kurulur", "the helper fetches the original APK, installed here")
                            else t("yardımcı kurulu değil; dokun, indirme sayfası açılsın", "helper not installed; tap to open its download page"), color = c.dim, fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
            // the sites that only hand files out after a check for people: their page opens in the store's dark, ad-free browser and the APK comes back into the queue
            web.forEach { w ->
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
                Row(Modifier.fillMaxWidth().clickable { openSrc = false; openOutside(ctx, w.search(if (w.id in Mirrors.byPackage && real != null) real else a.name)) }.padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    SourceIcon(w.id); Spacer(Modifier.width(6.dp))
                    Text(w.name, Modifier.weight(1f), color = c.text, fontSize = 13.sp, maxLines = 1)
                    if (w.mod) Text("MOD ", color = Color(0xFFFFB74D), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(t("tarayıcıda ara", "search in browser"), color = c.dim, fontSize = 11.sp)
                }
            }
        }
        if (openVer) versions.orEmpty().forEach { o ->
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
            Row(Modifier.fillMaxWidth().background(if (o == (version ?: versions?.firstOrNull())) c.sel else Color.Transparent)
                .clickable { version = o; openVer = false }.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(o.versionName.ifBlank { "?" }, Modifier.weight(1f), color = c.text, fontSize = 13.sp, maxLines = 1)
                Text(sizeText(o.apkSize), color = c.dim, fontSize = 11.sp)
            }
        }
    }
}

/** Opens [url] in the phone's own browser (not the store's web view). */
internal fun openOutside(c: android.content.Context, url: String) {
    runCatching { c.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { Browser.open(url) }
}

/** The colours and shape of the source box, by the chosen design: Material You, or the Steam of each era (2006: square, bevelled). */
internal class SrcPal(val box: Color, val line: Color, val sel: Color, val text: Color, val dim: Color, val go: Color, val onGo: Color, val menu: Color,
                      val shape: androidx.compose.ui.graphics.Shape, val border: Modifier)

@Composable
internal fun srcPal(): SrcPal = if (Steam.material) {
    val m = androidx.compose.material3.MaterialTheme.colorScheme
    SrcPal(m.surfaceContainerHigh, m.outlineVariant, m.secondaryContainer, m.onSurface, m.onSurfaceVariant, m.primary, m.onPrimary, m.surfaceContainer,
        RoundedCornerShape(16.dp), Modifier)
} else SrcPal(Steam.box, Steam.card, Steam.card.copy(alpha = .6f), Color.White, Steam.dim, Steam.greenA, Color.White, Steam.panel,
    RoundedCornerShape(Steam.corner.dp),
    if (Steam.bevel) Modifier.border(1.dp, Steam.edgeHi, RoundedCornerShape(0.dp)) else Modifier)

/** A source in the open list: its name (tap = choose it) | its versions, opened in place (tap one = choose that version). */
@Composable
private fun SourcePickLine(s: Store, o: AppItem, chosen: Boolean, c: SrcPal, pick: (AppItem?) -> Unit) {
    var versions by remember(o.source, o.pkg, o.extra["repo"], o.apkUrl, o.extra["ref"]) { mutableStateOf<List<AppItem>?>(null) }
    LaunchedEffect(o.source, o.pkg, o.extra["repo"], o.apkUrl, o.extra["ref"]) { versions = s.versionsOf(o) }
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).background(if (chosen) c.sel else Color.Transparent), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).fillMaxHeight().clickable { pick(null) }.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            SourceIcon(o.source); Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.sourceLabel(o), color = c.text, fontSize = 13.sp, maxLines = 1)
                    if (o.tags.contains("MOD")) Text(" MOD", color = Color(0xFFFFB74D), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Text(listOf(o.versionName.take(18), sizeText(o.apkSize)).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { t("güncel", "latest") }, color = c.dim, fontSize = 11.sp, maxLines = 1)
            }
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(c.line))
        Box(Modifier.weight(.8f).padding(horizontal = 6.dp)) {
            val v = versions
            when {
                v == null -> Text("…", color = c.dim, fontSize = 12.sp, modifier = Modifier.padding(6.dp))
                v.size <= 1 -> Text(t("yalnız güncel", "latest only"), color = c.dim, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(6.dp))
                else -> {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(c.line).clickable { open = true }.padding(horizontal = 8.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(t("${v.size} sürüm", "${v.size} versions"), Modifier.weight(1f), color = c.text, fontSize = 12.sp, maxLines = 1)
                        Icon(Icons.Filled.ExpandMore, null, tint = c.dim, modifier = Modifier.size(16.dp))
                    }
                    androidx.compose.material3.DropdownMenu(open, { open = false }, Modifier.background(c.menu).heightIn(max = 360.dp)) {
                        v.forEach { ver ->
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(listOf(ver.versionName, sizeText(ver.apkSize)).filter { it.isNotBlank() }.joinToString(" · "), color = c.text, fontSize = 13.sp) },
                                onClick = { open = false; pick(ver) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The filters as on Steam: a tall panel over the results, scrolled, made of "Narrow by ..." blocks that open and close, with ticks;
 * Reset Filters and Show Results at the bottom. [res] gives the counts beside each source.
 */
@Composable
fun SteamFilterPanel(s: Store, res: List<AppItem>, onDismiss: () -> Unit) {
    var f by remember { mutableStateOf(s.filters) }
    // Steam mağazasındaki gibi: koyu kutular, üstte açık renkli başlık şeridi, seçili satırda mavi geçiş
    val head = Brush.horizontalGradient(listOf(Steam.card, Steam.panel2))
    val pick = Brush.horizontalGradient(listOf(Color(0xFF417A9B), Color(0xFF2E5C78)))
    val boxBg = Color(0x33000000)
    val line = Steam.card
    Dialog(onDismissRequest = { s.applyFilters(f); onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxWidth(.92f).fillMaxHeight(.88f).clip(RoundedCornerShape(Steam.corner.dp)).background(Steam.bg).border(1.dp, line, RoundedCornerShape(Steam.corner.dp))) {
            Row(Modifier.fillMaxWidth().background(head).padding(14.dp, 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(t("Filtreler", "Filters"), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                if (f.count > 0) Text(t("${f.count} açık", "${f.count} on"), color = Steam.link, fontSize = 13.sp)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                @Composable fun Block(title: String, startOpen: Boolean, content: @Composable ColumnScope.() -> Unit) {
                    var open by remember { mutableStateOf(startOpen) }
                    Column(Modifier.fillMaxWidth().background(boxBg).border(1.dp, line, RoundedCornerShape(2.dp))) {
                        Row(Modifier.fillMaxWidth().background(head).clickable { open = !open }.padding(12.dp, 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(title, color = Steam.text, fontSize = 13.sp, fontWeight = FontWeight.Medium, letterSpacing = .6.sp, modifier = Modifier.weight(1f))
                            Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = Steam.dim, modifier = Modifier.size(18.dp))
                        }
                        if (open) Column(Modifier.padding(8.dp, 6.dp)) { content() }
                    }
                }
                @Composable fun Tick(label: String, on: Boolean, count: Int? = null, excluded: Boolean = false, onExclude: (() -> Unit)? = null, set: (Boolean) -> Unit) =
                    Row(Modifier.fillMaxWidth().padding(vertical = 1.dp).clip(RoundedCornerShape(2.dp)).then(if (on) Modifier.background(pick) else Modifier).clickable { set(!on) }.padding(8.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(18.dp).clip(RoundedCornerShape(2.dp)).background(if (on) Color(0xFF66C0F4) else Color(0x22FFFFFF)).border(1.dp, if (on) Color(0xFF66C0F4) else Color.White.copy(alpha = .35f), RoundedCornerShape(2.dp)), contentAlignment = Alignment.Center) {
                            if (on) Icon(Icons.Filled.Check, null, tint = Color(0xFF1B2838), modifier = Modifier.size(14.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(label, color = if (excluded) Color(0xFFE06C5B) else if (on) Color.White else Steam.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            textDecoration = if (excluded) androidx.compose.ui.text.style.TextDecoration.LineThrough else null, modifier = Modifier.weight(1f, fill = false))
                        if (count != null) Text("  " + java.text.NumberFormat.getInstance().format(count), color = Steam.dim, fontSize = 13.sp, fontWeight = FontWeight.Light)
                        Spacer(Modifier.weight(1f))
                        if (onExclude != null) Box(Modifier.size(26.dp).clip(RoundedCornerShape(2.dp)).background(if (excluded) Color(0x66E06C5B) else Color(0x22FFFFFF)).clickable { onExclude() }, contentAlignment = Alignment.Center) {
                            Text("−", color = Color.White, fontSize = 17.sp)
                        }
                    }
                Block(t("SIRALA", "SORT BY"), true) {
                    SortBy.values().forEach { b -> Tick(t(b.tr, b.en), f.sort == b) { f = f.copy(sort = b) } }
                }
                Block(t("FİYATA GÖRE DARALT", "NARROW BY PRICE"), true) {
                    Text(if (f.freeOnly) t("Yalnızca ücretsiz", "Free only") else t("Herhangi bir fiyat", "Any Price"), color = Steam.text, fontSize = 14.sp, modifier = Modifier.padding(8.dp, 4.dp))
                    Slider(if (f.freeOnly) 0f else 1f, { f = f.copy(freeOnly = it < .5f) }, Modifier.padding(horizontal = 8.dp), steps = 0,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFF66C0F4), activeTrackColor = Color(0xFF66C0F4), inactiveTrackColor = Color(0x33FFFFFF)))
                    Tick(t("Ücretli olanları gizle", "Hide paid items"), f.freeOnly) { f = f.copy(freeOnly = it) }
                }
                Block(t("TERCİHLERE GÖRE DARALT", "NARROW BY PREFERENCES"), true) {
                    Tick(t("Kütüphanemdekileri gizle (kurulu)", "Hide items in my library"), f.hideInstalled) { f = f.copy(hideInstalled = it) }
                    Tick(t("İstek listemdekileri gizle", "Hide items on my wishlist"), f.hideWished) { f = f.copy(hideWished = it) }
                    Tick(t("Reklamsız", "No ads"), f.noAds) { f = f.copy(noAds = it) }
                    Tick(t("İzleyicisiz", "No trackers"), f.noTracking) { f = f.copy(noTracking = it) }
                    Tick(t("Tamamen özgür (FOSS)", "Fully free (FOSS)"), f.foss) { f = f.copy(foss = it) }
                }
                val tagCounts = remember(res) { res.flatMap { it.tagSet() }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key to it.value } }
                if (tagCounts.isNotEmpty() || f.tags.isNotEmpty() || f.noTags.isNotEmpty()) Block(t("ETİKETE GÖRE DARALT", "NARROW BY TAG"), true) {
                    var tq by remember { mutableStateOf("") }
                    val chosen = (f.tags + f.noTags).toList()
                    val shown = (chosen + tagCounts.map { it.first }.filter { it !in chosen && (tq.isBlank() || it.contains(tq.trim(), true)) }.take(if (tq.isBlank()) 8 else 20)).distinct()
                    val countOf = tagCounts.toMap()
                    shown.forEach { tg ->
                        Tick(tg, tg in f.tags, countOf[tg] ?: 0, excluded = tg in f.noTags, onExclude = { f = f.copy(noTags = if (tg in f.noTags) f.noTags - tg else f.noTags + tg, tags = f.tags - tg) }) { on ->
                            f = f.copy(tags = if (on) f.tags + tg else f.tags - tg, noTags = f.noTags - tg)
                        }
                    }
                    TextField(tq, { tq = it }, Modifier.fillMaxWidth().padding(top = 6.dp), singleLine = true, placeholder = { Text(t("daha fazla etiket ara", "search for more tags"), color = Steam.dim, fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Filled.Search, null, tint = Steam.dim) },
                        colors = TextFieldDefaults.colors(focusedContainerColor = Color(0x44000000), unfocusedContainerColor = Color(0x44000000), focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, focusedTextColor = Color.White, unfocusedTextColor = Color.White, cursorColor = Color(0xFF66C0F4)))
                }
                Block(t("KAYNAĞA GÖRE DARALT", "NARROW BY SOURCE"), true) {
                    val counts = res.groupingBy { s.srcKey(it.source) }.eachCount()
                    listOf("PLAY", "FDROID", "APTOIDE", "GITHUB", "OBTAINIUM", "SITES", "STEAM").forEach { k ->
                        Tick(sourceName(k), k in f.sources, counts[k] ?: 0) { on -> f = f.copy(sources = if (on) f.sources + k else f.sources - k) }
                    }
                }
                Block(t("PUANA GÖRE DARALT", "NARROW BY RATING"), false) {
                    listOf(0f to t("Hepsi", "Any"), 3f to "★ 3+", 3.5f to "★ 3.5+", 4f to "★ 4+", 4.5f to "★ 4.5+").forEach { (v, l) -> Tick(l, f.minRating == v) { f = f.copy(minRating = v) } }
                    Text(t("Puan yalnızca Google Play ve Aptoide'de var", "Ratings exist only on Google Play and Aptoide"), color = Steam.dim, fontSize = 12.sp, modifier = Modifier.padding(8.dp, 4.dp))
                }
            }
            Row(Modifier.fillMaxWidth().background(head).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f).clip(RoundedCornerShape(2.dp)).background(Color(0x33FFFFFF)).clickable { f = Filters(sort = f.sort) }.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                    Text(t("Filtreleri sıfırla", "Reset Filters"), color = Color.White, fontSize = 15.sp)
                }
                Box(Modifier.weight(1f).clip(RoundedCornerShape(2.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF47BFFF), Color(0xFF1A44C2)))).clickable { s.applyFilters(f); onDismiss() }.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                    Text(t("Sonuçları göster", "Show Results"), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
