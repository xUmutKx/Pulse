package com.umutk.pulse.features

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.AppPlace
import com.umutk.pulse.LocalOpenTool
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PField
import com.umutk.pulse.PHead
import com.umutk.pulse.PIcon
import com.umutk.pulse.Standalone
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.extras.launcher.LocalDesktopWin
import com.umutk.pulse.launchExtra
import com.umutk.pulse.tr
import com.umutk.pulse.widgets.WidgetOpen

/** One manual entry: [id] is what GuideDialog opens, [key] the icon the feature uses elsewhere. [open] is empty or "tool:<SubScreen id>",
 *  "page:<page id>", "app:<launcher alias>" or "route:<ExtraToolActivity route>". The texts say what a feature is, never how to operate it. */
class GuideEntry(val id: String, val key: String, val title: String, val titleTr: String, val open: String) {
    var doesEn = ""; var doesTr = ""
    var canEn = ""; var canTr = ""
    var needsEn = ""; var needsTr = ""
    var whereEn = ""; var whereTr = ""
    fun does(en: String, tr: String) = apply { doesEn = en; doesTr = tr }
    /** The things it can do, separated by "|". */
    fun can(en: String, tr: String) = apply { canEn = en; canTr = tr }
    fun needs(en: String, tr: String) = apply { needsEn = en; needsTr = tr }
    fun where(en: String, tr: String) = apply { whereEn = en; whereTr = tr }
    fun matches(q: String): Boolean = listOf(title, titleTr, doesEn, doesTr, canEn, canTr, whereEn, whereTr).any { it.contains(q, true) }
}

internal fun guide(id: String, key: String, title: String, titleTr: String, open: String = "") = GuideEntry(id, key, title, titleTr, open)

class GuideGroup(val id: String, val key: String, val en: String, val tr: String, val entries: List<GuideEntry>)

/** The manual: add a feature by adding an entry in one of the Guide*.kt lists. */
val GUIDE_GROUPS: List<GuideGroup> by lazy {
    listOf(
        GuideGroup("start", "info", "Start here", "Buradan başlayın", guideStart()),
        GuideGroup("tasks", "processes", "Task manager", "Görev yöneticisi", guideTasks()),
        GuideGroup("appsmgr", "apps", "Apps and system", "Uygulamalar ve sistem", guideApps()),
        GuideGroup("device", "phone", "Device and health", "Cihaz ve sağlık", guideDevice()),
        GuideGroup("storage", "folder", "Files and storage", "Dosyalar ve depolama", guideStorage()),
        GuideGroup("network", "wifi", "Network and sharing", "Ağ ve paylaşım", guideNetwork()),
        GuideGroup("security", "shield", "Security and problems", "Güvenlik ve sorunlar", guideSecurity()),
        GuideGroup("home", "palette", "Looks, home screen and tools", "Görünüm, ana ekran ve araçlar", guideHome()),
        GuideGroup("extras", "extraStore", "Extra apps", "Ek uygulamalar", guideExtraBasics()),
        GuideGroup("media", "music", "Media apps", "Medya uygulamaları", guideExtraMedia()),
        GuideGroup("everyday", "keyboard", "Everyday apps", "Günlük uygulamalar", guideExtraEveryday()),
        GuideGroup("work", "document", "Work, shopping and more", "İş, alışveriş ve diğerleri", guideExtraWork()),
    )
}

val GUIDE: List<GuideEntry> by lazy { GUIDE_GROUPS.flatMap { it.entries } }

/** The description of one entry, in the app's language. */
@Composable
private fun GuideBody(e: GuideEntry) {
    Text(tr(e.doesEn, e.doesTr), color = T.text, fontSize = 13.sp)
    if (e.canEn.isNotEmpty()) GuideSection(tr("What it can do", "Neler yapabilir"))
    if (e.canEn.isNotEmpty()) tr(e.canEn, e.canTr).split("|").forEach { line ->
        Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.Top) {
            Text("•", color = T.sub, fontSize = 13.sp)
            Text(line, color = T.text, fontSize = 13.sp, modifier = Modifier.weight(1f).padding(start = 6.dp))
        }
    }
    if (e.needsEn.isNotEmpty()) { GuideSection(tr("What it needs", "Neye ihtiyaç duyar")); Text(tr(e.needsEn, e.needsTr), color = T.text, fontSize = 13.sp) }
    if (e.whereEn.isNotEmpty()) { GuideSection(tr("Where to find it", "Nerede")); Text(tr(e.whereEn, e.whereTr), color = T.text, fontSize = 13.sp) }
    GuidePicture(e.id)
}

@Composable
private fun GuideSection(label: String) {
    Text(label, color = Look.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
}

/** A screenshot of the feature from assets/guide/<id>.webp, when there is one. */
@Composable
private fun GuidePicture(id: String) {
    val ctx = LocalContext.current
    val pic = remember(id) { runCatching { ctx.assets.open("guide/$id.webp").use { android.graphics.BitmapFactory.decodeStream(it) }.asImageBitmap() }.getOrNull() } ?: return
    Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Image(pic, null, Modifier.fillMaxWidth(.7f).clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp)), contentScale = androidx.compose.ui.layout.ContentScale.FillWidth)
    }
}

/** What the Open button of [e] does, or null when this build or window cannot open it. */
@Composable
private fun guideOpener(e: GuideEntry): (() -> Unit)? {
    val ctx = LocalContext.current
    val openTool = LocalOpenTool.current
    val kind = e.open.substringBefore(':')
    val target = e.open.substringAfter(':', "")
    return when (kind) {
        // the main screen watches WidgetOpen; a window of the launcher's desktop has no pages to switch
        "page" -> if (LocalDesktopWin.current != null) null else ({ WidgetOpen.page = target })
        "tool" -> if (Standalone.core && target in setOf("localsend", "studio", "launcher", "tempmail")) null else ({ openTool(target) })
        // AppPlace holds only the apps this build has
        "app" -> AppPlace.byAlias(target)?.let { app -> { app.run(ctx, openTool) } }
        "route" -> if (Standalone.core) null else ({ launchExtra(ctx, "com.umutk.pulse.ExtraToolActivity", target) })
        else -> null
    }
}

@Composable
private fun GuideCard(e: GuideEntry) {
    var open by rememberSaveable(e.id) { mutableStateOf(false) }
    PCard(Modifier.fillMaxWidth().clickable { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PIcon(e.key, Look.accent, 22.dp); Spacer(Modifier.width(12.dp))
            Text(tr(e.title, e.titleTr), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            PIcon("chevron", T.sub, 20.dp, Modifier.rotate(if (open) 180f else 0f))
        }
        if (open) {
            Spacer(Modifier.height(6.dp)); GuideBody(e)
            guideOpener(e)?.let { go -> PButton(tr("Open", "Aç"), Modifier.padding(top = 8.dp), onClick = go) }
        }
    }
}

@Composable
private fun GuideHeader(g: GuideGroup, open: Boolean, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = 4.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(g.key, Look.accent, 22.dp); Spacer(Modifier.width(12.dp))
        Text(tr(g.en, g.tr), color = T.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text("${g.entries.size}", color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(end = 8.dp))
        PIcon("chevron", T.sub, 20.dp, Modifier.rotate(if (open) 180f else 0f))
    }
}

/** The Guide page: a search box, then groups that fold open, each with its cards. A search opens every group it finds something in. */
@Composable
fun GuidePage() {
    var query by rememberSaveable { mutableStateOf("") }
    var openGroups by rememberSaveable { mutableStateOf("start") }
    val q = query.trim()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PHead(tr("Guide", "Kılavuz"), "${GUIDE.size}")
        PField(query, { query = it }, tr("Search", "Ara"), Modifier.fillMaxWidth())
        var found = false
        GUIDE_GROUPS.forEach { g ->
            val shown = if (q.isEmpty()) g.entries else g.entries.filter { it.matches(q) }
            if (shown.isNotEmpty()) {
                found = true
                val ids = openGroups.split(",")
                val open = q.isNotEmpty() || g.id in ids
                key(g.id) {
                    GuideHeader(g, open) { openGroups = (if (g.id in ids) ids - g.id else ids + g.id).joinToString(",") }
                    if (open) shown.forEach { e -> key(e.id) { GuideCard(e) } }
                }
            }
        }
        if (!found) Text(tr("Nothing found", "Sonuç yok"), color = T.sub, fontSize = 13.sp)
        Spacer(Modifier.height(12.dp))
    }
}

/** A themed pop-up window with one guide entry (the "i" in a page header opens this). */
@Composable
fun GuideDialog(id: String, onClose: () -> Unit) {
    val e = GUIDE.firstOrNull { it.id == id } ?: run { onClose(); return }
    WinAlert(
        onDismissRequest = onClose,
        title = { Row(verticalAlignment = Alignment.CenterVertically) { PIcon(e.key, Look.accent, 22.dp); Spacer(Modifier.width(10.dp)); Text(tr(e.title, e.titleTr), color = T.text) } },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) { GuideBody(e) } },
        confirmButton = { PButton("OK") { onClose() } },
    )
}
