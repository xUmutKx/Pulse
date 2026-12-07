package com.umutk.pulse.extras.launcher

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.launch

/**
 * The Material launcher drawn the clean way (as Supernova draws a home screen): AMOLED black, the dock a plain row of icons with no
 * plate behind it, a search pill under it; the apps list is black with the search pill at the top, the apps used last in one row,
 * a short line, then every app from A to Z with the letter strip at the right. Only the Material and AMOLED looks use it.
 */
internal object NovaMaterial {
    val BG = Color.Black
    val PILL = Color(0xFF1A1A1A)
    val INK = Color.White
    val SUB = Color(0xFFAFAFAF)

    /** The pill on the home screen asks for the apps list with the search field ready to type. */
    var typeOnOpen by mutableStateOf(false)

    // the apps opened last (from the home screen or the list), newest first
    private const val KEY = "nova_recent"
    val rev = mutableIntStateOf(0)
    fun recent(c: Context): List<String> = c.getSharedPreferences("launcher_nova", Context.MODE_PRIVATE).getString(KEY, "").orEmpty().split(',').filter { it.isNotBlank() }
    fun used(c: Context, pkg: String) {
        val l = (listOf(pkg) + recent(c).filter { it != pkg }).take(10)
        c.getSharedPreferences("launcher_nova", Context.MODE_PRIVATE).edit().putString(KEY, l.joinToString(",")).apply(); rev.intValue++
    }

    @Composable
    fun Dock(state: LauncherState, look: LauncherLook, accent: Color, modifier: Modifier) {
        val c = LocalContext.current
        val edge = LocalLauncherEdge.current
        Column(modifier.padding(horizontal = maxOf(14.dp, edge)).padding(bottom = 10.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.Bottom) {
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                state.dock.take(state.columns.coerceIn(4, 6)).forEach { app ->
                    Box(Modifier.weight(1f).appTap(state, app) { used(c, app.pkg); state.open(app) }, contentAlignment = Alignment.Center) {
                        LaunchAppPicture(app, state.iconDp.coerceIn(44, 80).dp, PILL, INK)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().height(54.dp).clip(CircleShape).background(PILL)
                .clickable { typeOnOpen = true; LauncherSession.startOpen = true }.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("search", accent, 22.dp)
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(38.dp).clip(CircleShape).clickable { typeOnOpen = false; LauncherSession.startOpen = true }, contentAlignment = Alignment.Center) {
                    PIcon("apps", INK, 22.dp)
                }
            }
        }
    }

    @Composable
    fun Drawer(state: LauncherState, look: LauncherLook, accent: Color, onClose: () -> Unit, modifier: Modifier) {
        val c = LocalContext.current
        val edge = LocalLauncherEdge.current
        var query by remember { mutableStateOf("") }
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { if (typeOnOpen) { typeOnOpen = false; runCatching { focus.requestFocus() } } }
        fun open(app: LaunchApp) { used(c, app.pkg); state.open(app); onClose() }
        Column(modifier.fillMaxSize().background(BG).statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = maxOf(12.dp, edge))) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 10.dp).height(54.dp).clip(CircleShape).background(PILL).padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically) {
                PIcon("search", SUB, 22.dp)
                Spacer(Modifier.width(12.dp))
                BasicTextField(query, { query = it }, singleLine = true, textStyle = TextStyle(color = INK, fontSize = 17.sp), cursorBrush = SolidColor(accent),
                    modifier = Modifier.weight(1f).focusRequester(focus),
                    decorationBox = { inner -> if (query.isEmpty()) Text(tr("Search apps", "Uygulama ara"), color = SUB, fontSize = 17.sp); inner() })
                if (query.isNotEmpty()) Box(Modifier.size(36.dp).clip(CircleShape).clickable { query = "" }, contentAlignment = Alignment.Center) { PIcon("close", SUB, 20.dp) }
            }
            val cols = state.columns
            if (query.isNotBlank()) {
                val q = query.trim()
                val hits = state.apps.filter { it.label.contains(q, ignoreCase = true) }.sortedBy { !it.label.startsWith(q, ignoreCase = true) }
                LazyColumn(Modifier.fillMaxSize()) {
                    item(key = "contacts") { ContactResults(query, INK, SUB, Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) }
                    item(key = "events") { CalendarResults(query, INK, SUB, Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) }
                    val rows = hits.chunked(cols)
                    items(rows.size, key = { "q$it" }) { i -> AppRow(rows[i], cols, state, look) { open(it) } }
                }
                return@Column
            }
            val rv = rev.intValue
            val recents = remember(state.apps, rv) { val byPkg = state.apps.associateBy { it.pkg }; recent(c).mapNotNull { byPkg[it] }.take(cols) }
            val az = remember(state.apps) { lettered(state.apps) }
            val rows = remember(az, cols) { az.map { (l, apps) -> l to apps.chunked(cols) } }
            val head = if (recents.isEmpty()) 0 else 2
            val starts = remember(rows, head) { var n = head; rows.associate { (l, r) -> val at = n; n += r.size; l to at } }
            val lst = androidx.compose.foundation.lazy.rememberLazyListState()
            val scope = androidx.compose.runtime.rememberCoroutineScope()
            Row(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.weight(1f).fillMaxHeight(), state = lst) {
                    if (recents.isNotEmpty()) {
                        item(key = "recent") { AppRow(recents, cols, state, look) { open(it) } }
                        item(key = "line") { Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) { Box(Modifier.width(56.dp).height(3.dp).clip(CircleShape).background(Color(0xFF3A3A3A))) } }
                    }
                    rows.forEach { (l, rs) -> items(rs.size, key = { "r$l$it" }) { i -> AppRow(rs[i], cols, state, look) { open(it) } } }
                }
                LetterBar(az.map { it.first }, SUB, PILL, { l -> starts[l]?.let { scope.launch { lst.scrollToItem(it) } } })
            }
        }
    }

    @Composable
    private fun AppRow(row: List<LaunchApp>, cols: Int, state: LauncherState, look: LauncherLook, onOpen: (LaunchApp) -> Unit) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            row.forEach { app -> Box(Modifier.weight(1f).drawerApp(state, app) { onOpen(app) }) { look.IconCell(app, state.iconDp, Modifier.fillMaxWidth()) } }
            repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}
