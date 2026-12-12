package com.umutk.pulse.extras.gamehub

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.umutk.pulse.tr

/*
 * The Steam games on Game Hub's own page, apart from the phone's games: the list Punk Store keeps (files/steam_games.tsv, every game of the
 * account, from SteamDB or Steam), with the hours played. A tap opens the game's page in Punk Store.
 */

internal class SteamGame(val id: Long, val name: String, val minutes: Int)

internal fun steamGames(c: Context): List<SteamGame> = runCatching {
    java.io.File(c.filesDir, "steam_games.tsv").takeIf { it.isFile }?.readLines()?.mapNotNull { ln ->
        val p = ln.split('\t', limit = 3).takeIf { it.size == 3 } ?: return@mapNotNull null
        SteamGame(p[0].toLongOrNull() ?: return@mapNotNull null, p[2], p[1].toIntOrNull() ?: 0)
    }.orEmpty()
}.getOrDefault(emptyList())

private fun openInPunk(c: Context, id: Long?) = runCatching {
    val i = Intent(c, com.umutk.pulse.extras.punk.PunkActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (id != null) i.setAction(Intent.ACTION_VIEW).setData(Uri.parse("punkstore://app/steam:$id"))
    c.startActivity(i)
}

private fun hours(min: Int) = if (min < 60) tr("$min min", "$min dk") else tr("${"%.1f".format(min / 60f)} h", "${"%.1f".format(min / 60f)} sa")

@Composable
internal fun SteamShelf(pal: Pal) {
    val ctx = LocalContext.current
    var sort by remember { mutableStateOf(prefs(ctx).getInt("steamSort", 0)) }   // 0 most played, 1 name
    val all = remember { steamGames(ctx) }
    val list = remember(all, sort) { if (sort == 1) all.sortedBy { it.name.lowercase() } else all.sortedByDescending { it.minutes } }
    if (all.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            FluentIcon("extraGameHub", pal.sub, 48.dp)
            Text(tr("Your Steam games show here", "Steam oyunların burada görünür"), color = pal.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
            Text(tr("Link your Steam account in Punk Store; every game of the account comes from SteamDB.", "Punk Store'da Steam hesabını bağla; hesabın tüm oyunları SteamDB'den gelir."),
                color = pal.sub, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
            Box(Modifier.padding(top = 16.dp).clip(RoundedCornerShape(20.dp)).background(pal.accent).clickable { openInPunk(ctx, null) }.padding(horizontal = 18.dp, vertical = 10.dp)) {
                Text(tr("Open Punk Store", "Punk Store'u aç"), color = pal.bg, fontWeight = FontWeight.Bold)
            }
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(tr("Games", "Oyun") to all.size.toString(), tr("Played", "Oynanan") to all.count { it.minutes > 0 }.toString(),
                    tr("Total", "Toplam") to hours(all.sumOf { it.minutes })).forEach { (k, v) ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(pal.radius)).background(pal.card).padding(12.dp)) {
                        Text(v, color = pal.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(k, color = pal.sub, fontSize = 12.sp)
                    }
                }
            }
            Row(Modifier.padding(top = 14.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(tr("Most played", "En çok oynanan"), tr("Name", "Ad")).forEachIndexed { i, l ->
                    Text(l, Modifier.clip(RoundedCornerShape(16.dp)).background(if (sort == i) pal.accent else pal.card)
                        .clickable { sort = i; prefs(ctx).edit().putInt("steamSort", i).apply() }.padding(horizontal = 14.dp, vertical = 7.dp),
                        color = if (sort == i) pal.bg else pal.text, fontSize = 13.sp)
                }
            }
        }
        val max = (all.maxOfOrNull { it.minutes } ?: 1).coerceAtLeast(1)
        items(list, key = { it.id }) { g ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(pal.radius)).background(pal.card).clickable { openInPunk(ctx, g.id) }.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                AsyncImage("https://cdn.cloudflare.steamstatic.com/steam/apps/${g.id}/capsule_231x87.jpg", null,
                    Modifier.width(120.dp).height(45.dp).clip(RoundedCornerShape(6.dp)).background(pal.bg), contentScale = ContentScale.Crop)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(g.name, color = pal.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(if (g.minutes > 0) hours(g.minutes) else tr("Not played", "Oynanmadı"), color = pal.sub, fontSize = 12.sp)
                    if (g.minutes > 0) Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(pal.bg)) {
                        Box(Modifier.fillMaxWidth(g.minutes / max.toFloat()).fillMaxHeight().background(pal.accent))
                    }
                }
            }
        }
    }
}
