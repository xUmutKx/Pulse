package com.umutk.pulse.extras.punk

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.Request

/** A picture that may be animated (GIF, animated WebP): the app's loader shows only the first frame of those without its own decoder. */
@Composable
fun moving(data: Any): ImageRequest {
    val ctx = LocalContext.current
    return remember(data) {
        ImageRequest.Builder(ctx).data(data)
            .decoderFactory(if (android.os.Build.VERSION.SDK_INT >= 28) coil.decode.ImageDecoderDecoder.Factory() else coil.decode.GifDecoder.Factory())
            .build()
    }
}

private val shopHttp by lazy { http.newBuilder().callTimeout(20, java.util.concurrent.TimeUnit.SECONDS).build() }
private fun fetch(url: String): String = shopHttp.newCall(Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()).execute().use { r ->
    check(r.isSuccessful) { "Steam: ${r.code}" }; r.body!!.string()
}

/**
 * Steam's own Point Shop items (its public list), "bought" with the Punk profile's XP and worn on the profile inside Punk Store only.
 * Nothing is bought on Steam.
 */
object PointShop {
    const val FRAME = 14; const val AVATAR = 15; const val BACKGROUND = 3

    class Item(val id: String, val kind: Int, val name: String, val cost: Int, val image: String)

    var frame by mutableStateOf<String?>(null); private set
    var avatar by mutableStateOf<String?>(null); private set
    var background by mutableStateOf<String?>(null); private set
    var spent by mutableIntStateOf(0); private set
    var owned by mutableStateOf<Set<String>>(emptySet()); private set
    private var loaded = false
    private fun sp(c: Context) = c.getSharedPreferences("punk_points", Context.MODE_PRIVATE)

    fun load(c: Context) {
        if (loaded) return
        loaded = true
        val p = sp(c)
        frame = p.getString("frame", null); avatar = p.getString("avatar", null); background = p.getString("background", null)
        spent = p.getInt("spent", 0); owned = p.getStringSet("owned", emptySet())?.toSet() ?: emptySet()
    }

    /** Buys [i] when it is not owned and the XP is there, then wears it; a worn one is taken off. */
    fun tap(c: Context, i: Item, xp: Int) {
        load(c)
        if (i.id !in owned) {
            if (xp - spent < i.cost) return
            owned = owned + i.id; spent += i.cost
        }
        when (i.kind) {
            FRAME -> frame = if (frame == i.image) null else i.image
            AVATAR -> avatar = if (avatar == i.image) null else i.image
            else -> background = if (background == i.image) null else i.image
        }
        sp(c).edit().putString("frame", frame).putString("avatar", avatar).putString("background", background).putInt("spent", spent).putStringSet("owned", HashSet(owned)).apply()
    }

    fun worn(i: Item) = i.image == when (i.kind) { FRAME -> frame; AVATAR -> avatar; else -> background }

    /** One page of a kind, and where the next one starts (null: that was the last). */
    suspend fun page(kind: Int, cursor: String?): Pair<List<Item>, String?> = withContext(Dispatchers.IO) {
        val lang = if (I18n.isTr) "turkish" else "english"
        val at = cursor?.let { "&cursor=" + java.net.URLEncoder.encode(it, "UTF-8") }.orEmpty()
        val r = json.parseToJsonElement(fetch("https://api.steampowered.com/ILoyaltyRewardsService/QueryRewardItems/v1/?count=30&language=$lang&community_item_classes%5B0%5D=$kind$at"))
            .jsonObject["response"]?.jsonObject
        val items = r?.get("definitions")?.jsonArray.orEmpty().mapNotNull { e ->
            val o = e.jsonObject
            val d = o["community_item_data"]?.jsonObject ?: return@mapNotNull null
            fun s(k: String) = d[k]?.jsonPrimitive?.contentOrNull.orEmpty()
            // the small file of an avatar is the moving one; a background's picture is the large file
            val file = if (kind == BACKGROUND) s("item_image_large") else s("item_image_small").ifEmpty { s("item_image_large") }
            val app = o["appid"]?.jsonPrimitive?.contentOrNull
            if (file.isEmpty() || app == null) return@mapNotNull null
            Item(o["defid"]?.jsonPrimitive?.contentOrNull ?: file, kind, s("item_title").ifEmpty { s("item_name") },
                o["point_cost"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0, "https://cdn.akamai.steamstatic.com/steamcommunity/public/images/items/$app/$file")
        }
        val next = r?.get("next_cursor")?.jsonPrimitive?.contentOrNull
        items to next?.takeIf { it != cursor && items.isNotEmpty() }
    }

    /** The moving avatar of a Steam profile (its XML only gives the still one); null when it has none. */
    suspend fun animatedAvatar(steamId: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val h = fetch("https://steamcommunity.com/profiles/$steamId")
            var block = h.substringAfter("playerAvatarAutoSizeInner", "").substringBefore("profile_header_centered_persona")
            // the frame around it is a picture of its own: it is not the avatar
            if ("profile_avatar_frame" in block) block = block.substringAfter("profile_avatar_frame").substringAfter("</div>")
            Regex("https://[^\"' ]+\\.gif").find(block)?.value
        }.getOrNull()
    }
}

@Composable
fun PointShopPane(s: Store) {
    val ctx = LocalContext.current
    remember { PointShop.load(ctx) }
    var kind by remember { mutableIntStateOf(PointShop.FRAME) }
    var items by remember(kind) { mutableStateOf<List<PointShop.Item>>(emptyList()) }
    var next by remember(kind) { mutableStateOf<String?>(null) }
    var busy by remember(kind) { mutableStateOf(true) }
    var error by remember(kind) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    suspend fun load(k: Int, cursor: String?) {
        busy = true; error = null
        runCatching { PointShop.page(k, cursor) }
            .onSuccess { (l, n) -> if (k == kind) { items = (items + l).distinctBy { it.id }; next = n } }
            .onFailure { error = it.message ?: it.javaClass.simpleName }
        busy = false
    }
    LaunchedEffect(kind) { load(kind, null) }
    val left = (s.xp - PointShop.spent).coerceAtLeast(0)
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(PointShop.FRAME to t("Çerçeve", "Frames"), PointShop.AVATAR to "Avatar", PointShop.BACKGROUND to t("Arka plan", "Backgrounds")).forEach { (k, l) ->
            FilterChip(kind == k, { kind = k }, { Text(l, maxLines = 1, softWrap = false) })
        }
    }
    Text("★ $left", Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = Color(0xFFF5C044), fontWeight = FontWeight.Bold, fontSize = 18.sp)
    val wide = kind == PointShop.BACKGROUND
    items.chunked(if (wide) 2 else 3).forEach { row ->
        Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { i ->
                val worn = PointShop.worn(i)
                val mine = i.id in PointShop.owned
                Column(Modifier.weight(1f).clip(RoundedCornerShape(Steam.corner.dp)).background(if (worn) Steam.row else Steam.card).pressScale({ PointShop.tap(ctx, i, s.xp) }).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    AsyncImage(moving(i.image), i.name, Modifier.fillMaxWidth().aspectRatio(if (wide) 16f / 9f else 1f), contentScale = if (wide) ContentScale.Crop else ContentScale.Fit)
                    Text(i.name, Modifier.padding(top = 6.dp), color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (worn) "✓" else if (mine) t("Kullan", "Use") else "★ ${i.cost}", color = if (worn) Steam.greenB else if (mine || left >= i.cost) Steam.blue else Steam.dim, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            repeat((if (wide) 2 else 3) - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    if (busy) Text(t("Yükleniyor…", "Loading…"), Modifier.padding(16.dp), color = Steam.dim)
    error?.let { SteamBigButton(t("Tekrar dene", "Retry"), modifier = Modifier.padding(12.dp)) { scope.launch { load(kind, next) } } }
    if (!busy && error == null && next != null) SteamBigButton(t("Daha fazla", "More"), color = Steam.panel2, modifier = Modifier.padding(12.dp)) { scope.launch { load(kind, next) } }
}

private class Played(val appId: String, val peak: Int)

/** What is being played now and the news of those games: the Community page, with or without a Steam account. */
@Composable
fun CommunityHub(onOpen: (String) -> Unit) {
    var played by remember { mutableStateOf<List<Played>?>(null) }
    var news by remember { mutableStateOf<List<Pair<String, SteamExtraApi.News>>>(emptyList()) }
    var failed by remember { mutableStateOf(false) }
    var turn by remember { mutableIntStateOf(0) }
    LaunchedEffect(turn) {
        failed = false
        runCatching {
            val top = withContext(Dispatchers.IO) {
                json.parseToJsonElement(fetch("https://api.steampowered.com/ISteamChartsService/GetMostPlayedGames/v1/")).jsonObject["response"]?.jsonObject?.get("ranks")?.jsonArray.orEmpty().take(10).mapNotNull { e ->
                    val o = e.jsonObject
                    Played(o["appid"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null, o["peak_in_game"]?.jsonPrimitive?.intOrNull ?: 0)
                }
            }
            played = top
            // two posts from each of the first games, the newest first, added as they arrive
            top.take(5).forEach { g ->
                val more = runCatching { SteamExtraApi.news(g.appId) }.getOrDefault(emptyList()).take(2).map { g.appId to it }
                news = (news + more).sortedByDescending { it.second.time }
            }
        }.onFailure { failed = true }
    }
    if (failed) SteamBigButton(t("Tekrar dene", "Retry"), modifier = Modifier.padding(12.dp)) { turn++ }
    val list = played
    if (list == null) { if (!failed) Text(t("Yükleniyor…", "Loading…"), Modifier.padding(16.dp), color = Steam.dim); return }
    SteamSection(t("Şu an en çok oynananlar", "Most played now"))
    androidx.compose.foundation.lazy.LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(list.size) { n ->
            val g = list[n]
            Column(Modifier.width(184.dp).pressScale({ onOpen(g.appId) })) {
                AsyncImage("https://cdn.akamai.steamstatic.com/steam/apps/${g.appId}/header.jpg", null, Modifier.fillMaxWidth().aspectRatio(460f / 215f).clip(RoundedCornerShape(Steam.corner.dp)), contentScale = ContentScale.Crop)
                Text("${n + 1}  ·  %,d".format(g.peak), Modifier.padding(top = 4.dp), color = Steam.dim, fontSize = 12.sp)
            }
        }
    }
    if (news.isNotEmpty()) SteamSection(t("Haberler", "News"))
    news.forEach { (app, post) ->
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp).clip(RoundedCornerShape(Steam.corner.dp)).background(Steam.card).pressScale({ Browser.open(post.url) })) {
            AsyncImage("https://cdn.akamai.steamstatic.com/steam/apps/$app/header.jpg", null, Modifier.fillMaxWidth().aspectRatio(460f / 215f), contentScale = ContentScale.Crop)
            Column(Modifier.padding(12.dp)) {
                Text(post.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                if (post.text.isNotBlank()) Text(post.text, Modifier.padding(top = 4.dp), color = Steam.dim, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Text(post.label, Modifier.padding(top = 6.dp), color = Steam.link, fontSize = 11.sp)
            }
        }
    }
}
