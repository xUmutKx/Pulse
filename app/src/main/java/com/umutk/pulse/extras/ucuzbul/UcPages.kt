package com.umutk.pulse.extras.ucuzbul

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PChip
import com.umutk.pulse.PIcon
import com.umutk.pulse.PProgress
import com.umutk.pulse.R
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A category: its names, the word that is searched for it, its glyph. */
private class Cat(val en: String, val trName: String, val q: String, val icon: Int)

private val CATS = listOf(
    Cat("Groceries", "Market", "süt", R.drawable.ucuzbul_ic_cart), Cat("Fruit, veg", "Meyve Sebze", "domates", R.drawable.ucuzbul_ic_fruit),
    Cat("Snacks", "Atıştırmalık", "çikolata", R.drawable.ucuzbul_ic_snack), Cat("Drinks", "İçecek", "kola", R.drawable.ucuzbul_ic_drink),
    Cat("Cleaning", "Temizlik", "çamaşır deterjanı", R.drawable.ucuzbul_ic_clean), Cat("Personal care", "Kişisel Bakım", "şampuan", R.drawable.ucuzbul_ic_care),
    Cat("Baby", "Bebek", "bebek bezi", R.drawable.ucuzbul_ic_baby), Cat("Computers", "Bilgisayar", "laptop", R.drawable.ucuzbul_ic_laptop),
    Cat("Phones", "Telefon", "telefon", R.drawable.ucuzbul_ic_phone), Cat("Headphones", "Kulaklık", "kulaklık", R.drawable.ucuzbul_ic_headphones),
    Cat("TV", "TV", "televizyon", R.drawable.ucuzbul_ic_tv), Cat("Home", "Ev", "nevresim", R.drawable.ucuzbul_ic_home),
    Cat("Clothes", "Giyim", "tişört", R.drawable.ucuzbul_ic_clothes), Cat("Shoes", "Ayakkabı", "spor ayakkabı", R.drawable.ucuzbul_ic_shoe),
    Cat("Books", "Kitap", "roman", R.drawable.ucuzbul_ic_book), Cat("Sports", "Spor", "dumbbell", R.drawable.ucuzbul_ic_sport),
    Cat("Car", "Oto", "motor yağı", R.drawable.ucuzbul_ic_car), Cat("Toys", "Oyuncak", "hot wheels", R.drawable.ucuzbul_ic_toy),
    Cat("Pets", "Evcil Hayvan", "kedi maması", R.drawable.ucuzbul_ic_pet), Cat("Kitchen", "Mutfak", "tencere seti", R.drawable.ucuzbul_ic_kitchen),
    Cat("Hardware", "Hırdavat", "matkap", R.drawable.ucuzbul_ic_tools), Cat("Cosmetics", "Kozmetik", "ruj", R.drawable.ucuzbul_ic_beauty),
    Cat("Games", "Oyun", "ps5 oyun", R.drawable.ucuzbul_ic_game), Cat("Flowers", "Çiçek", "buket", R.drawable.ucuzbul_ic_flower),
)

@Composable
internal fun UcCategories(onPick: (String) -> Unit) {
    LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        gridItems(CATS) { c ->
            PCard(Modifier.clickable { onPick(c.q) }) {
                PkIcon(c.icon, T.text, 28.dp, Modifier.align(Alignment.CenterHorizontally))
                Text(tr(c.en, c.trName), color = T.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

/** One product in a list: picture, name, price. */
@Composable
private fun ItemRow(d: UcItem, letter: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Pic(d.img, 48.dp, letter)
        Text(d.title, color = T.text, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
        d.price?.let { Text(tl(it), color = T.text, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
    }
}

/** The chains' leaflets, their campaign pages and Migros' reduced products. */
@Composable
internal fun UcDeals(onPick: (String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var deals by remember { mutableStateOf<List<UcItem>?>(null) }
    var chain by remember { mutableStateOf("") }
    var leaf by remember { mutableStateOf<Leaflet?>(null) }
    var msg by remember { mutableStateOf("") }
    var job by remember { mutableStateOf<Job?>(null) }
    LaunchedEffect(Unit) { deals = withContext(Dispatchers.IO) { migrosDeals() } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            PkHead(tr("Campaigns", "Kampanyalar"))
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Migros" to "https://www.migros.com.tr/kampanyalar", "A101" to "https://www.a101.com.tr/kampanyalar", "Getir" to "https://getir.com/kampanyalar/").forEach { (n, u) -> PButton(n, compact = true) { openUrl(ctx, u) } }
            }
            PkNote(tr("Coupons and first-order discounts belong to your account at the shop.", "Kuponlar ve ilk sipariş indirimleri mağazadaki hesabına bağlıdır."), Modifier.padding(top = 6.dp))
        }
        item {
            PkHead(tr("Leaflets", "Broşürler"), Modifier.padding(top = 8.dp))
            LazyRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LEAFLETS) { (n, slug) ->
                    PChip(chain == n, n) {
                        chain = n; leaf = null; msg = ""
                        job?.cancel()
                        job = scope.launch {
                            try {
                                val l = withContext(Dispatchers.IO) { leaflet(slug, n) }
                                leaf = l
                                if (l.items.isEmpty()) msg = tr("The leaflet page opened, but no product could be read from it", "Broşür sayfası açıldı ama ürün çıkarılamadı")
                            } catch (e: CancellationException) { throw e } catch (e: Exception) { msg = e.message ?: tr("Error", "Hata") }
                        }
                    }
                }
            }
            if (chain.isNotEmpty() && leaf == null && msg.isEmpty()) PProgress(null, Modifier.padding(top = 8.dp))
            if (msg.isNotEmpty()) PkNote(msg, Modifier.padding(top = 6.dp))
            leaf?.takeIf { it.items.isEmpty() }?.let { SavePageButton("brosur", it.html) }
        }
        items(leaf?.items.orEmpty().take(60)) { d -> ItemRow(d, chain.take(1)) { onPick(d.title) } }
        val l = deals
        if (l == null) item { PProgress(null, Modifier.padding(top = 8.dp)) }
        else if (l.isNotEmpty()) {
            item { PkHead(tr("Reduced at Migros", "Migros indirimli"), Modifier.padding(top = 8.dp)) }
            items(l) { d -> PCard(Modifier.clickable { onPick(d.title) }) { ItemRow(d, "M") { onPick(d.title) } } }
        }
    }
}

// ---------------------------------------------------------------- orders

@Composable
internal fun UcOrder() {
    val ctx = LocalContext.current
    var cart by remember { mutableStateOf(UcCart.load(ctx)) }
    var site by remember { mutableStateOf<String?>(null) }
    val f = rememberFood(ctx)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { FoodHead(f) { site = it } }
        items(f.rests.orEmpty()) { r ->
            RestRow(f, r) { d, p ->
                UcCart.add(ctx, d.item.title, r.name, p, r.link)
                cart = UcCart.load(ctx)
                toast(ctx, tr("Added to the cart", "Sepete eklendi"))
            }
        }
        item { MarketRow { site = it } }
        item { CartCard(cart) { cart = it; UcCart.save(ctx, it) } }
    }
    site?.let { u ->
        val food = u.startsWith("https://tgoyemek.com") || u.startsWith("https://www.yemeksepeti.com")
        SiteDialog(u, if (food) locationJs(Uc.lat(ctx), Uc.lon(ctx)) else null) { site = null; if (food && f.addr.isNotBlank()) f.load() }
    }
    // the address, set in the service before the first order there
    val hint = tr("Check that the address is the right one, then close the page.", "Adresin doğru seçildiğini kontrol et, sonra sayfayı kapat.")
    f.place?.let { u -> SiteDialog(if ("tgoyemek" in u) "https://tgoyemek.com/restoranlar" else "https://www.yemeksepeti.com/", locationJs(Uc.lat(ctx), Uc.lon(ctx)), "${f.addr}. $hint") { f.place = null; f.order = u } }
    f.order?.let { u -> SiteDialog(u, if (u.contains("tgoyemek")) addToCartJs(cart.filter { it.link == u }.map { it.title to it.qty }) else null) { f.order = null } }
}

private class Food(private val c: Context, private val scope: kotlinx.coroutines.CoroutineScope) {
    var q by mutableStateOf("")
    var addr by mutableStateOf(Uc.prefs(c).getString("addr", "") ?: "")
    var rests by mutableStateOf<List<Rest>?>(null)
    var sel by mutableStateOf<Rest?>(null)
    var dishes by mutableStateOf<List<Dish>?>(null)
    var busy by mutableStateOf(false)
    var msg by mutableStateOf("")
    var status by mutableStateOf("")
    /** The restaurant to order from, while its service is still told the address. */
    var place by mutableStateOf<String?>(null)
    var order by mutableStateOf<String?>(null)
    private var job: Job? = null

    private fun run(f: suspend () -> Unit) {
        job?.cancel()
        busy = true; msg = ""
        job = scope.launch {
            try { f() } catch (e: CancellationException) { throw e } catch (e: Exception) { msg = tr("Error: ", "Hata: ") + (e.message ?: "") }
            busy = false
        }
    }

    /** Prices need no address on the service's own site, an order does: it is set there once for each address. */
    fun buy(link: String) {
        val key = if ("tgoyemek" in link) "at_tgo" else "at_ys"
        if (addr.isBlank() || Uc.prefs(c).getString(key, "") == addr) { order = link; return }
        Uc.prefs(c).edit().putString(key, addr).apply()
        place = link
    }

    fun load() = run {
        rests = null; sel = null; dishes = null; status = ""
        val r = restaurants(q, Uc.lat(c), Uc.lon(c)) { rests = it }
        rests = r
        status = UcStatus.foodText()
        if (r.isEmpty()) msg = tr("No restaurants could be loaded for this address", "Bu adres için restoran listesi alınamadı")
    }

    fun locate() {
        if (addr.isBlank()) return
        run {
            val g = withContext(Dispatchers.IO) { geocode(c, addr) }
            if (g == null) msg = tr("Address not found", "Adres bulunamadı")
            else {
                Uc.prefs(c).edit().putFloat("lat", g.first.toFloat()).putFloat("lon", g.second.toFloat()).putString("addr", addr).apply()
                load()
            }
        }
    }

    fun open(r: Rest) {
        if (sel == r) { sel = null; return }
        sel = r; dishes = null
        run {
            val d = withContext(Dispatchers.IO) { menuCompared(r, rests.orEmpty(), q) }.ordered(q)
            dishes = d
            if (d.isEmpty()) msg = tr("The menu could not be read", "Menü alınamadı")
        }
    }
}

@Composable
private fun rememberFood(ctx: Context): Food {
    val scope = rememberCoroutineScope()
    val f = remember { Food(ctx.applicationContext, scope) }
    LaunchedEffect(Unit) { if (f.addr.isNotBlank() && f.rests == null) f.load() }
    return f
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FoodHead(f: Food, onSite: (String) -> Unit) {
    PCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PkIcon(R.drawable.ucuzbul_ic_food)
            PkHead(tr("Food", "Yemek"), Modifier.padding(start = 10.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            PkField(f.addr, { f.addr = it }, tr("Address (Süleymanpaşa, Tekirdağ)", "Adres (Süleymanpaşa, Tekirdağ)"), Modifier.weight(1f), ime = ImeAction.Search) { f.locate() }
            PkTap(tr("Find the address", "Konumu bul"), onClick = { f.locate() }) { PIcon("location", T.text, 22.dp) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PButton(tr("Trendyol Go address", "Trendyol Go adresi"), compact = true) { onSite("https://tgoyemek.com/") }
            PButton(tr("Yemeksepeti address", "Yemeksepeti adresi"), compact = true) { onSite("https://www.yemeksepeti.com/") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            PkField(f.q, { f.q = it }, tr("Dish or restaurant", "Yemek ya da restoran"), Modifier.weight(1f), ime = ImeAction.Search) { f.load() }
            PkTap(tr("Search", "Ara"), onClick = { f.load() }) { PIcon("search", T.text, 22.dp) }
        }
        if (f.busy) PProgress(null)
        if (f.msg.isNotEmpty()) PkNote(f.msg)
        if (f.status.isNotEmpty()) PkNote(f.status)
    }
}

@Composable
private fun RestRow(f: Food, r: Rest, onAdd: (Dish, Double) -> Unit) {
    val open = f.sel == r
    PCard {
        Row(Modifier.fillMaxWidth().clickable { f.open(r) }, verticalAlignment = Alignment.CenterVertically) {
            Pic(r.img, 56.dp, r.name.take(1))
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(r.name, color = T.text, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                PkNote(r.src + if (r.sub.isNotBlank()) " • " + r.sub else "")
                if (r.dish != null) Text(r.dish, color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            r.dishPrice?.let { Text(tl(it), color = pkGood, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        }
        if (open) {
            f.dishes.orEmpty().forEach { d ->
                Row(Modifier.fillMaxWidth().padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(d.item.title, color = T.text, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (d.other != null) PkNote(d.otherSrc + ": " + tl(d.other))
                    }
                    d.item.price?.let { p ->
                        Text(tl(p), color = T.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        PkTap(tr("Add to the cart", "Sepete ekle"), onClick = { onAdd(d, p) }) { PIcon("add", T.text, 20.dp) }
                    }
                }
            }
            if (!f.dishes.isNullOrEmpty()) PButton(tr("Order and pay", "Sipariş ver ve öde"), Modifier.fillMaxWidth()) { f.buy(r.link) }
        }
    }
}

/** Groceries: the basket, the sign-in, the coupons and the payment are on the shop's own site, inside the app. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarketRow(onSite: (String) -> Unit) {
    PCard {
        PkHead(tr("Groceries", "Market siparişi"))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Şok" to "https://www.sokmarket.com.tr/", "A101" to "https://www.a101.com.tr/", "Migros" to "https://www.migros.com.tr/",
                "Trendyol" to "https://www.trendyol.com/sepetim", "Hepsiburada" to "https://checkout.hepsiburada.com/sepetim").forEach { (n, u) -> PButton(n, compact = true) { onSite(u) } }
        }
        PkNote(tr("Signing in and paying happen on the shop's own site.", "Giriş ve ödeme mağazanın kendi sitesinde yapılır."))
    }
}

@Composable
private fun CartCard(l: List<CartLine>, onChange: (List<CartLine>) -> Unit) {
    val ctx = LocalContext.current
    PCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PkIcon(R.drawable.ucuzbul_ic_cart)
            PkHead(tr("My cart", "Sepetim"), Modifier.weight(1f).padding(start = 10.dp))
            if (l.isNotEmpty()) PkTap(tr("Empty the cart", "Sepeti boşalt"), onClick = { onChange(emptyList()) }) { PIcon("delete", T.text, 20.dp) }
        }
        if (l.isEmpty()) PkNote(tr("Empty", "Boş"))
        l.forEachIndexed { i, x ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clickable { openUrl(ctx, x.link) }) {
                    Text(x.title, color = T.text, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    PkNote(x.shop + " • " + x.qty + " x " + tl(x.price))
                }
                PkTap(tr("One less", "Azalt"), onClick = { onChange(l.mapIndexedNotNull { j, y -> if (j != i) y else if (y.qty > 1) y.copy(qty = y.qty - 1) else null }) }) { PkIcon(R.drawable.ucuzbul_ic_remove, T.text, 18.dp) }
                PkTap(tr("One more", "Artır"), onClick = { onChange(l.mapIndexed { j, y -> if (j == i) y.copy(qty = y.qty + 1) else y }) }) { PIcon("add", T.text, 18.dp) }
            }
        }
        if (l.isNotEmpty()) {
            l.groupBy { it.shop }.forEach { (s, xs) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(s + ": " + tl(xs.sumOf { it.price * it.qty }), color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    PButton(tr("Open the shop", "Mağazada aç"), compact = true) { openUrl(ctx, xs.first().link) }
                }
            }
            Text(tr("Total: ", "Toplam: ") + tl(l.sumOf { it.price * it.qty }), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}
