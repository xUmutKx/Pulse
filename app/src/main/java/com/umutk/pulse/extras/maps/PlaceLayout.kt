package com.umutk.pulse.extras.maps

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.PButton
import com.umutk.pulse.PIcon
import com.umutk.pulse.PRadio
import com.umutk.pulse.WinAlert
import com.umutk.pulse.tr

/**
 * How a place's sheet is laid out: which of its parts share a tab. Every letter is a part (o overview, h hours, m menu, p photos, r reviews),
 * every group a tab: "oh|m|p|r" is a tab for each, "ohmpr" is one long page, anything between is the person's own mix.
 */
object PlaceLayout {
    const val TABS = "oh|m|p|r"; const val ONE = "ohmpr"
    private const val PARTS = "ohmpr"
    var groups by mutableStateOf(listOf("oh", "m", "p", "r")); private set
    /** The height the sheet opens at: 0 low, 1 half, 2 almost all of the screen. */
    var height by mutableStateOf(0); private set
    private var loaded = false

    fun load(c: Context) {
        if (loaded) return
        loaded = true
        val sp = c.getSharedPreferences("maps", Context.MODE_PRIVATE)
        groups = parse(sp.getString("place_layout", TABS).orEmpty()); height = sp.getInt("place_height", 0).coerceIn(0, 2)
    }

    /** Every part exactly once, whatever was stored. */
    private fun parse(s: String): List<String> {
        val seen = HashSet<Char>()
        val l = s.split('|').map { g -> g.filter { it in PARTS && seen.add(it) } }.filter { it.isNotEmpty() }
        val rest = PARTS.filter { it !in seen }
        return if (rest.isEmpty()) l else if (l.isEmpty()) listOf(rest) else l + rest
    }

    private fun set(c: Context, g: List<String>) { groups = parse(g.joinToString("|")); c.getSharedPreferences("maps", Context.MODE_PRIVATE).edit().putString("place_layout", groups.joinToString("|")).apply() }
    private fun setHeight(c: Context, h: Int) { height = h; c.getSharedPreferences("maps", Context.MODE_PRIVATE).edit().putInt("place_height", h).apply() }

    fun name(p: Char) = when (p) {
        'o' -> tr("Overview", "Genel bakış"); 'h' -> tr("Hours", "Saatler"); 'm' -> tr("Menu", "Menü"); 'p' -> tr("Photos", "Fotoğraflar"); else -> tr("Reviews", "Yorumlar")
    }
    private fun icon(p: Char) = when (p) { 'o' -> "location"; 'h' -> "clock"; 'm' -> "document"; 'p' -> "image"; else -> "star" }

    /** The tab's name: the overview speaks for the parts under it, two others are named together. */
    fun title(g: String) = if ('o' in g) name('o') else g.map { name(it) }.joinToString(" · ")

    @Composable
    fun Options(onClose: () -> Unit) {
        val c = LocalContext.current; load(c)
        val w = LocalWindowLook.current; val now = groups.joinToString("|")
        val mixed = now != TABS && now != ONE
        var own by androidx.compose.runtime.remember { mutableStateOf(mixed) }
        WinAlert(
            onDismissRequest = onClose,
            title = { Text(tr("Place page", "Yer sayfası"), color = w.text) },
            text = {
                Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                    @Composable fun Pick(on: Boolean, t: String, act: () -> Unit) = Row(Modifier.fillMaxWidth().clickable(onClick = act), verticalAlignment = Alignment.CenterVertically) {
                        PRadio(on, act); Text(t, color = w.text, fontSize = 15.sp, modifier = Modifier.padding(start = 6.dp)) }
                    Pick(!own && now == TABS, tr("Separate tabs", "Ayrı sekmeler")) { own = false; set(c, TABS.split('|')) }
                    Pick(!own && now == ONE, tr("All on one page", "Hepsi tek sayfada")) { own = false; set(c, listOf(ONE)) }
                    Pick(own, tr("My own mix", "Kendi karışımım")) { own = true }
                    if (own) PARTS.forEach { p ->
                        val at = groups.indexOfFirst { p in it }
                        Row(Modifier.fillMaxWidth().padding(start = 10.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            PIcon(icon(p), w.text, 18.dp)
                            Text(name(p), color = w.text, fontSize = 14.sp, maxLines = 1, modifier = Modifier.padding(start = 10.dp).weight(1f))
                            // the tab it sits in: the ones there are and one new
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                val alone = groups[at].length == 1
                                for (i in 0 until (groups.size + if (alone) 0 else 1).coerceAtMost(PARTS.length)) Box(
                                    Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(if (i == at) com.umutk.pulse.T.accent.copy(alpha = 1f) else w.text.copy(alpha = .09f)).clickable {
                                        if (i != at) {
                                            val g = groups.map { x -> x.filter { it != p } }.toMutableList()
                                            if (i < g.size) g[i] = PARTS.filter { it in g[i] || it == p } else g.add(p.toString())
                                            set(c, g)
                                        }
                                    }, contentAlignment = Alignment.Center) {
                                    Text("${i + 1}", color = if (i == at) com.umutk.pulse.onAccent(com.umutk.pulse.T.accent.copy(alpha = 1f)) else w.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(tr("Opens at", "Açılış boyu"), color = w.sub, fontSize = 13.sp, modifier = Modifier.padding(start = 10.dp))
                    listOf(tr("Low", "Alçak"), tr("Half", "Yarım"), tr("Full", "Tam")).forEachIndexed { i, t -> Pick(height == i, t) { setHeight(c, i) } }
                }
            },
            confirmButton = { PButton(tr("Done", "Tamam"), onClick = onClose) },
        )
    }
}
