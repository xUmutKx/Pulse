package com.umutk.pulse.extras.maps

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.extras.gamehub.GameShot
import com.umutk.pulse.extras.gamehub.HtmlGames
import com.umutk.pulse.extras.gamehub.MegaGames
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** The games of Game Hub played from within the street: at an arcade machine, a computer or a console all of them, at the table of a tea house the card and tile games. */
internal object StreetArcadeUi {
    private class Row1(val pkg: String, val name: String)
    /** The bigger ones of that pack: in the row with all the games, not on the tea house's table. */ private val PLAYS = listOf("salon", "yumurcak", "oba", "koztac", "mumpayi", "sogutlu", "karakoc", "lufer", "erlik", "sonperde", "kovanalti", "sisalti", "hileli", "yedikat", "koliler", "tabya", "ocak", "gecit", "incehava", "dosyalar")
    private val CARDS = listOf("tavla", "bilardo", "minigolf", "pasyans", "okey", "okey101", "batak", "pisti", "langirt", "hokey", "tapu", "kandil", "katmer", "iksir", "fisek", "dama", "satranc", "yirmibir", "tombala", "lastspoon", "kurbaga", "yasak", "tepsi")

    @Composable fun Shelf(cards: Boolean, close: () -> Unit) { val ctx = LocalContext.current; var all by remember { mutableStateOf<List<Row1>?>(null) }; var tries by remember { mutableIntStateOf(0) }
        // the pack of small games fetches itself the first time: it is looked for again until it is there
        LaunchedEffect(cards) { while (true) { val l = withContext(Dispatchers.IO) { runCatching { val web = HtmlGames.list(ctx).map { Row1(HtmlGames.PREFIX + it.id, it.name) }; val table = CARDS.mapNotNull { id -> web.firstOrNull { it.pkg == HtmlGames.PREFIX + "arc" + id } }; val plays = PLAYS.mapNotNull { id -> web.firstOrNull { it.pkg == HtmlGames.PREFIX + "arc" + id } }; if (cards) table else (plays + MegaGames.LIST.map { Row1(MegaGames.PREFIX + it.id, it.name) } + table + web).distinctBy { it.pkg } }.getOrDefault(emptyList()) }; all = l; tries++; if (l.isNotEmpty() && (cards || tries > 1) || tries > 60) break; delay(3_000) } }
        androidx.activity.compose.BackHandler { close() }
        Box(Modifier.fillMaxSize().background(Color(0x99000000)).pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume() } }.clickable { close() }, contentAlignment = Alignment.Center) {
            Column(Modifier.padding(16.dp).widthIn(max = 640.dp).fillMaxWidth().fillMaxHeight(.86f).clip(RoundedCornerShape(28.dp)).background(Color(0xF2101214)).pointerInput(Unit) { awaitEachGesture { awaitFirstDown(false) } }.clickable(enabled = false) { }.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { PIcon("games", Color.White, 24.dp); Text(if (cards) tr("At the table", "Masada") else tr("Games", "Oyunlar"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f)); Box(Modifier.size(38.dp).clip(CircleShape).clickable { close() }, contentAlignment = Alignment.Center) { PIcon("close", Color.White, 20.dp) } }
                val l = all; if (l.isNullOrEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { if (tries > 60) PIcon("refresh", Color(0xB3FFFFFF), 30.dp) else CircularProgressIndicator(Modifier.size(28.dp), color = Color.White, strokeWidth = 2.dp) }
                else LazyVerticalGrid(GridCells.Adaptive(96.dp), Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { items(l, key = { it.pkg }) { r -> Card(r) { if (MegaGames.isMega(r.pkg)) MegaGames.open(ctx, r.pkg) else HtmlGames.open(ctx, r.pkg) } } } } } }

    /** From a creature met in the street into the game itself: the pack is waited for the first time. */
    @Composable fun Hunt(who: String, close: () -> Unit) { val ctx = LocalContext.current; val pkg = HtmlGames.PREFIX + "arcyumurcak"
        LaunchedEffect(who) { for (i in 0 until 40) { if (withContext(Dispatchers.IO) { runCatching { HtmlGames.list(ctx).any { HtmlGames.PREFIX + it.id == pkg } }.getOrDefault(false) }) { HtmlGames.open(ctx, pkg, "wild=$who"); break }; delay(1_500) }; close() }
        androidx.activity.compose.BackHandler { close() }
        Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable { close() }, contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(34.dp), color = Color(0xFFFFC83D), strokeWidth = 3.dp) } }

    @Composable private fun Card(r: Row1, play: () -> Unit) { val ctx = LocalContext.current; var pic by remember(r.pkg) { mutableStateOf<ImageBitmap?>(null) }
        LaunchedEffect(r.pkg) { pic = withContext(Dispatchers.IO) { runCatching { val o = BitmapFactory.Options().apply { inSampleSize = 2 }; (if (MegaGames.isMega(r.pkg)) MegaGames.cover(ctx, r.pkg.removePrefix(MegaGames.PREFIX)) else BitmapFactory.decodeFile((if (HtmlGames.isHtml(r.pkg)) HtmlGames.coverFile(ctx, HtmlGames.idOf(r.pkg)) else GameShot.target(ctx, r.pkg))?.absolutePath, o))?.asImageBitmap() }.getOrNull() } }
        Column(Modifier.clip(RoundedCornerShape(14.dp)).clickable { play() }, verticalArrangement = Arrangement.spacedBy(5.dp)) { Box(Modifier.fillMaxWidth().aspectRatio(.72f).clip(RoundedCornerShape(14.dp)).background(Color(0x1FFFFFFF)), contentAlignment = Alignment.Center) { val b = pic; if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else PIcon("games", Color(0x66FFFFFF), 26.dp) }
            Text(r.name, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
}
