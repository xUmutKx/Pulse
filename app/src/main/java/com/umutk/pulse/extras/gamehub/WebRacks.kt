package com.umutk.pulse.extras.gamehub

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.extras.store.ExtraModule
import com.umutk.pulse.extras.store.HdWalls
import com.umutk.pulse.extras.store.StoreInstaller
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** The racks of Game Hub: the phone's own games, the built-in ones, the small web games (with those one added oneself) and the card and tile games. One rack for all of them had
 *  more cases than are drawn, and whatever came last in it was never seen. */
internal object WebRacks {
    const val PHONE = 0; const val BUILT = 1; const val WEB = 2; const val TABLE = 3
    fun name(k: Int) = when (k) { PHONE -> tr("Games", "Oyunlar"); BUILT -> tr("Built-in", "Yerleşik"); WEB -> tr("Web games", "Web oyunları"); else -> tr("Table", "Masa") }
    /** The rack [pkg] stands on. */
    fun of(pkg: String?): Int = when { pkg == null -> PHONE; MegaGames.isMega(pkg) -> BUILT; HtmlGames.isHtml(pkg) -> if (ArcadePack.table(HtmlGames.idOf(pkg))) TABLE else WEB; else -> PHONE }

    fun games(c: Context, k: Int): List<GameRow> = runCatching { when (k) {
        BUILT -> if (MegaGames.enabled(c)) MegaGames.LIST.filter { it.id !in MegaGames.removed(c) }.map { GameRow(MegaGames.PREFIX + it.id, it.name) } else emptyList()
        WEB -> HtmlGames.list(c).filter { !ArcadePack.table(it.id) }.map { GameRow(HtmlGames.PREFIX + it.id, it.name) }
        TABLE -> ArcadePack.games(c).filter { ArcadePack.table(it.id) }.map { GameRow(HtmlGames.PREFIX + it.id, it.name) }
        else -> emptyList() } }.getOrDefault(emptyList())

    /** The games of rack [k], read again when a pack has come in; a pack that is missing is asked for until it is there. */
    @Composable fun of(k: Int): State<List<GameRow>> { val ctx = LocalContext.current; val rev by StoreInstaller.rev.collectAsState()
        LaunchedEffect(k) { val pack = if (k == TABLE) ArcadePack.TABLE else if (k == WEB) ArcadePack.ID else return@LaunchedEffect; while (!withContext(Dispatchers.IO) { ArcadePack.current(ctx, pack) }) { ArcadePack.ensure(ctx, pack); delay(5_000) } }
        return produceState(emptyList(), k, rev, ShelfSync.rev.intValue) { value = withContext(Dispatchers.IO) { games(ctx, k) } } }

    @Composable fun Switch(now: Int, modifier: Modifier = Modifier, pick: (Int) -> Unit) = Row(modifier.clip(RoundedCornerShape(20.dp)).background(Color(0x22FFFFFF)).horizontalScroll(rememberScrollState())) {
        for (k in PHONE..TABLE) Text(name(k), maxLines = 1, color = if (now == k) Color.Black else Color.White, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (now == k) Color.White else Color.Transparent).clickable { pick(k) }.padding(horizontal = 13.dp, vertical = 8.dp)) }

    /** What Game Hub fetches: shown in its settings with how far it is. */
    val packs: List<ExtraModule> get() = listOf(ArcadePack.TABLE, ArcadePack.ID, "megagames", "voxelcraft").mapNotNull { HdWalls.fallback(it) }
    /** All of them at once and by themselves, when Game Hub opens. */
    fun fetch(c: Context) { for (m in packs) ArcadePack.ensure(c, m.id) }
}
