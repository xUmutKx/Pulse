package com.umutk.pulse.extras.gamehub

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import kotlinx.coroutines.launch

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

private fun punk(c: Context) = c.getSharedPreferences("punk", Context.MODE_PRIVATE)

/** Whose games they are: the profile kept in Punk Store or typed here; "" when there is none, the signed-in account then answers for itself. */
private fun steamWho(c: Context) = punk(c).getString("steamWho", "").orEmpty().trim()
private fun linked(c: Context) = steamWho(c).isNotEmpty() || punk(c).getString("steamCookie", "").orEmpty().contains("steamLoginSecure")

/**
 * Asks Steam for every game of the account (the sign-in and the key of Punk Store count here too) and keeps them in the list both apps read.
 * A profile that only shows its last games never takes the place of a longer list. Returns the line to show when something went wrong.
 */
internal suspend fun fetchSteam(c: Context, typed: String? = null): String? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    val p = punk(c)
    val link = com.umutk.pulse.extras.punk.SteamLink
    if (link.cookie.isBlank()) link.cookie = p.getString("steamCookie", "").orEmpty()
    if (link.apiKey.isBlank()) link.apiKey = p.getString("steamKey", "").orEmpty()
    try {
        val got = link.load(typed?.trim() ?: steamWho(c), "english")
        // another account was typed: its list stands on its own
        val same = typed == null || p.getString("steamId", "") == got.id
        val old = if (same) steamGames(c) else emptyList()
        if (got.games.isEmpty()) return@withContext got.note ?: tr("No games came from Steam", "Steam'den oyun gelmedi")
        val now = got.games.associate { it.appId to SteamGame(it.appId, it.name, it.minutes) }
        val all = if (got.partial) old.associateBy { it.id } + now else now
        val f = java.io.File(c.filesDir, "steam_games.tsv"); val t = java.io.File(c.filesDir, "steam_games.tsv.new")
        t.writeText(all.values.joinToString("\n") { "${it.id}\t${it.minutes}\t${it.name.replace('\t', ' ').replace('\n', ' ')}" })
        if (!t.renameTo(f)) { t.copyTo(f, true); t.delete() }
        if (typed != null) p.edit().putString("steamWho", typed.trim()).putString("steamId", got.id).apply()
        prefs(c).edit().putLong("steamAt", System.currentTimeMillis()).apply()
        if (got.partial && got.gameCount > all.size) tr("${all.size} of ${got.gameCount} games: Steam shows the rest only to the signed-in account", "${got.gameCount} oyundan ${all.size} tanesi: Steam gerisini yalnızca oturum açan hesaba gösteriyor") else null
    } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { e.message ?: e.javaClass.simpleName }
}

/** A game's tall Steam cover; the wide picture stands in for a game that has none, its name for one that has neither. */
@Composable
private fun SteamCover(g: SteamGame, pal: Pal, m: Modifier) {
    var step by remember(g.id) { mutableStateOf(0) }
    Box(m.clip(RoundedCornerShape(pal.radius)).background(pal.card), contentAlignment = Alignment.Center) {
        if (step < 2) AsyncImage("https://cdn.cloudflare.steamstatic.com/steam/apps/${g.id}/" + if (step == 0) "library_600x900.jpg" else "header.jpg", g.name, Modifier.fillMaxSize(),
            contentScale = if (step == 0) ContentScale.Crop else ContentScale.Fit, onError = { step++ })
        if (step > 0) Text(g.name, Modifier.align(if (step == 1) Alignment.BottomCenter else Alignment.Center).padding(8.dp), color = pal.text, fontSize = 12.sp, maxLines = 3, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/** The Steam games on Game Hub's home page: the ones played most, and the way to all of them. */
@Composable
internal fun SteamRow(pal: Pal, all: () -> Unit) {
    val ctx = LocalContext.current
    val list by produceState(emptyList<SteamGame>()) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { steamGames(ctx) } }
    Row(Modifier.fillMaxWidth().padding(top = 18.dp).clip(RoundedCornerShape(pal.radius)).clickable { all() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Steam", color = pal.sub, fontSize = 13.sp, modifier = Modifier.weight(1f))
        if (list.isNotEmpty()) Text(list.size.toString(), color = pal.sub, fontSize = 13.sp)
        FluentIcon("chevronRight", pal.sub, 16.dp)
    }
    if (list.isNotEmpty()) androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(list.sortedByDescending { it.minutes }.take(20), key = { it.id }) { g -> SteamCover(g, pal, Modifier.width(100.dp).height(150.dp).clickable { openInPunk(ctx, g.id) }) }
    }
}

@Composable
internal fun SteamShelf(pal: Pal) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var sort by remember { mutableStateOf(prefs(ctx).getInt("steamSort", 0)) }   // 0 most played, 1 name
    var all by remember { mutableStateOf(steamGames(ctx)) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    var who by remember { mutableStateOf(steamWho(ctx)) }
    var query by remember { mutableStateOf("") }
    fun ask(typed: String? = null) { if (busy) return; busy = true; msg = null; scope.launch { try { msg = fetchSteam(ctx, typed); all = steamGames(ctx) } finally { busy = false } } }
    // a linked account is read again by itself, twice a day at most: a game bought since then is there
    LaunchedEffect(Unit) { if (linked(ctx) && (all.isEmpty() || System.currentTimeMillis() - prefs(ctx).getLong("steamAt", 0L) !in 0..12 * 3_600_000L)) ask() }
    val list = remember(all, sort, query) { all.filter { query.isBlank() || it.name.contains(query.trim(), true) }.let { l -> if (sort == 1) l.sortedBy { it.name.lowercase() } else l.sortedByDescending { it.minutes } } }
    if (all.isEmpty()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            FluentIcon("extraGameHub", pal.sub, 48.dp)
            Text(tr("Steam library", "Steam kütüphanesi"), color = pal.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp, bottom = 16.dp))
            com.umutk.pulse.PField(who, { who = it }, tr("Steam ID or profile link", "Steam ID'si ya da profil bağlantısı"), Modifier.fillMaxWidth())
            msg?.let { Text(it, color = pal.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp)) }
            Spacer(Modifier.height(16.dp))
            if (busy) com.umutk.pulse.PLoader() else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.clip(RoundedCornerShape(20.dp)).background(pal.accent).clickable(who.isNotBlank()) { ask(who) }.padding(horizontal = 18.dp, vertical = 10.dp)) { Text(tr("Get games", "Oyunları al"), color = pal.bg, fontWeight = FontWeight.Bold) }
                Box(Modifier.clip(RoundedCornerShape(20.dp)).background(pal.card).clickable { openInPunk(ctx, null) }.padding(horizontal = 18.dp, vertical = 10.dp)) { Text(tr("Sign in", "Oturum aç"), color = pal.text) }
            }
        }
        return
    }
    LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(tr("Games", "Oyun") to all.size.toString(), tr("Played", "Oynanan") to all.count { it.minutes > 0 }.toString(),
                        tr("Total", "Toplam") to hours(all.sumOf { it.minutes })).forEach { (k, v) ->
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(pal.radius)).background(pal.card).padding(12.dp)) {
                            Text(v, color = pal.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(k, color = pal.sub, fontSize = 12.sp)
                        }
                    }
                }
                Row(Modifier.padding(top = 14.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf(tr("Most played", "En çok oynanan"), tr("Name", "Ad")).forEachIndexed { i, l ->
                        Text(l, Modifier.clip(RoundedCornerShape(16.dp)).background(if (sort == i) pal.accent else pal.card)
                            .clickable { sort = i; prefs(ctx).edit().putInt("steamSort", i).apply() }.padding(horizontal = 14.dp, vertical = 7.dp),
                            color = if (sort == i) pal.bg else pal.text, fontSize = 13.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    if (busy) com.umutk.pulse.PLoader(Modifier.size(22.dp))
                    else Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable { ask() }, contentAlignment = Alignment.Center) { FluentIcon("refresh", pal.text, 20.dp) }
                }
                com.umutk.pulse.PField(query, { query = it }, tr("Search games", "Oyun ara"), Modifier.fillMaxWidth())
                msg?.let { Text(it, color = pal.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)) }
            }
        }
        items(list, key = { it.id }) { g ->
            Column(Modifier.clickable { openInPunk(ctx, g.id) }) {
                SteamCover(g, pal, Modifier.fillMaxWidth().aspectRatio(2f / 3f))
                Text(g.name, color = pal.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                Text(if (g.minutes > 0) hours(g.minutes) else tr("Not played", "Oynanmadı"), color = pal.sub, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}
