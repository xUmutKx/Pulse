package com.umutk.pulse.extras.ucuzbul

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.ExtraLookIcon
import com.umutk.pulse.PCard
import com.umutk.pulse.PChip
import com.umutk.pulse.PIcon
import com.umutk.pulse.PProgress
import com.umutk.pulse.R
import com.umutk.pulse.T
import com.umutk.pulse.tr
import com.umutk.pulse.ui.MaxWidthBox
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

/** The product whose page is open. */
internal data class Sel(val url: String, val title: String, val img: String?, val price: Double? = null, val shop: String? = null, val logo: String? = null)

private val QUICK = listOf("iPhone 15", "Kulaklık", "Süpürge", "Çamaşır makinesi", "Lego", "Ayçiçek yağı", "Süt", "Deterjan", "Kahve makinesi", "Powerbank", "Airfryer", "Televizyon")

/** Opens a shop's page in its own app when it is installed, else in the browser. */
internal fun openUrl(c: Context, u: String) {
    if (!u.startsWith("https://") && !u.startsWith("http://")) return
    runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

internal fun toast(c: Context, s: String) = Toast.makeText(c, s, Toast.LENGTH_SHORT).show()

/** The search and its results: kept outside the pages, so changing the page does not throw them away. */
internal class UcSearch(private val c: Context, private val scope: CoroutineScope) {
    var q by mutableStateOf("")
    var res by mutableStateOf<List<UcItem>?>(null)
    var busy by mutableStateOf(false)
    var err by mutableStateOf("")
    var sources by mutableStateOf("")
    var tracked by mutableStateOf(UcStore.load(c))
    private var job: Job? = null

    fun reload() { tracked = UcStore.load(c) }

    fun clear() { job?.cancel(); job = null; q = ""; res = null; err = ""; sources = ""; busy = false }

    fun go(s: String) {
        if (s.isBlank()) return
        job?.cancel()
        q = s; busy = true; err = ""; res = null; sources = ""
        job = scope.launch {
            val mine = coroutineContext[Job]
            try {
                UcStatus.clear()
                val r = searchAll(s.trim()) { part -> if (job === mine) res = part }
                res = r
                sources = UcStatus.text()
                if (r.isEmpty()) err = tr("Nothing found", "Sonuç bulunamadı")
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
                res = null
                err = tr("Error: ", "Hata: ") + (e.message ?: e.javaClass.simpleName)
            }
            busy = false
        }
    }

    fun refreshTracked() {
        if (busy) return
        busy = true
        job = scope.launch {
            withContext(Dispatchers.IO) { UcWork.checkAll(c) }
            reload()
            busy = false
        }
    }
}

/** Ucuz Bul: search a product in every shop, follow its price, leaflets and deals, food and grocery orders. */
@Composable
fun UcuzBulHub(back: () -> Unit) {
    val ctx = LocalContext.current
    val app = ctx.applicationContext
    val scope = rememberCoroutineScope()
    val s = remember { Uc.init(app); UcSearch(app, scope) }
    var tab by remember { mutableIntStateOf(0) }
    var settings by remember { mutableStateOf(false) }
    var sel by remember {
        // a price notification opens its product; the request is used once
        val i = activityOf(ctx)?.intent
        val u = i?.getStringExtra(UcWork.EXTRA)
        i?.removeExtra(UcWork.EXTRA)
        mutableStateOf(u?.let { Sel(it, "", null) })
    }
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { Uc.trimCache(); UcWork.sync(app) } }
    BackHandler { back() }
    val pick: (String) -> Unit = { tab = 0; s.go(it) }
    MaxWidthBox {
        val open = sel
        when {
            open != null -> { val close = { sel = null; s.reload() }; BackHandler { close() }; UcDetail(open, close) }
            settings -> { BackHandler { settings = false }; UcSettings { settings = false } }
            else -> Column(Modifier.fillMaxSize()) {
                PkBar("Ucuz Bul", back) {
                    ExtraLookIcon()
                    PkTap(tr("Settings", "Ayarlar"), onClick = { settings = true }) { PIcon("settings", T.text, 22.dp) }
                }
                val tabs = listOf(
                    PkTab(tr("Search", "Ara")) { PIcon("search", it, 20.dp) },
                    PkTab(tr("Categories", "Kategori")) { PIcon("apps", it, 20.dp) },
                    PkTab(tr("Deals", "Kampanya")) { PkIcon(R.drawable.ucuzbul_ic_deals, it, 20.dp) },
                    PkTab(tr("Order", "Sipariş")) { PkIcon(R.drawable.ucuzbul_ic_cart, it, 20.dp) },
                )
                if (!pkTabsBelow) PkTabs(tabs, tab) { tab = it }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (tab) {
                        0 -> UcHome(s) { sel = it }
                        1 -> UcCategories(pick)
                        2 -> UcDeals(pick)
                        else -> UcOrder()
                    }
                }
                if (pkTabsBelow) PkTabs(tabs, tab) { tab = it }
            }
        }
    }
}

/** A product picture, or the first letter while there is none. */
@Composable
internal fun Pic(url: String?, size: Dp, letter: String) {
    val bmp by produceState<Bitmap?>(null, url) { value = if (url.isNullOrBlank()) null else withContext(Dispatchers.IO) { UcImg.get(url) } }
    val b = bmp
    val t = T
    Box(Modifier.size(size).clip(RoundedCornerShape(t.radius.coerceAtMost(14.dp))).background(if (b != null) Color.Transparent else t.text.copy(alpha = .08f)), contentAlignment = Alignment.Center) {
        if (b != null) Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        else Text(letter.uppercase(), fontWeight = FontWeight.Bold, color = t.sub, fontSize = (size.value / 2.4f).sp)
    }
}

@Composable
private fun ProductCard(title: String, img: String?, price: String, sub: String?, subColor: Color, tag: String?, onClick: () -> Unit) {
    PCard(Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Pic(img, 72.dp, title.take(1))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                if (tag != null) Text(tag, color = pkGood, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(title, color = T.text, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(price, color = T.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    if (sub != null) Text(sub, color = subColor, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun UcHome(s: UcSearch, onOpen: (Sel) -> Unit) {
    val focus = LocalFocusManager.current
    val go: (String) -> Unit = { focus.clearFocus(); s.go(it) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            PkField(s.q, { if (it.isEmpty()) s.clear() else s.q = it }, tr("Search a product", "Ürün ara"), Modifier.fillMaxWidth(), ime = ImeAction.Search, icon = "search") { go(s.q) }
        }
        item { LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(QUICK) { x -> PChip(false, x) { go(x) } } } }
        if (s.busy) item { PProgress(null) }
        if (s.err.isNotEmpty()) item { Text(s.err, color = pkBad, fontSize = 13.sp) }
        val r = s.res
        if (r != null) {
            val best = r.firstOrNull { it.price != null }
            items(r) { x ->
                ProductCard(x.title, x.img, x.price?.let { tl(it) } ?: "—", x.shop?.let { if (x.more > 0) tr("$it +${x.more} shops", "$it +${x.more} mağaza") else it }, T.sub, if (x === best) tr("CHEAPEST", "EN UCUZ") else null) {
                    onOpen(Sel(x.url, x.title, x.img, x.price, x.shop, x.logo))
                }
            }
            if (s.sources.isNotEmpty()) item { PkNote(s.sources) }
        } else {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    PkHead(tr("Followed", "Takip ettiklerim"), Modifier.weight(1f))
                    if (s.tracked.isNotEmpty()) PkTap(tr("Refresh", "Yenile"), onClick = { s.refreshTracked() }) { PIcon("refresh", T.text, 20.dp) }
                }
            }
            if (s.tracked.isEmpty()) item { PkEmpty(tr("No product is followed yet", "Henüz takip edilen ürün yok")) }
            items(s.tracked) { t ->
                var sub: String? = null
                var down = true
                if (t.prev > 0 && t.prev != t.last) {
                    val pct = (t.last / t.prev - 1) * 100
                    down = pct < 0
                    sub = (if (down) "▼ " else "▲ ") + String.format(Locale.US, "%.1f", abs(pct)) + "%"
                }
                ProductCard(t.title, t.img, tl(t.last), sub, if (down) pkGood else pkBad, if (t.target > 0) tr("Target: ", "Hedef: ") + tl(t.target) else null) { onOpen(Sel(t.url, t.title, t.img)) }
            }
        }
    }
}

/** The app's settings: how long pages are kept, the place for food, notifications, the look. */
@Composable
private fun UcSettings(back: () -> Unit) {
    val ctx = LocalContext.current
    val sp = remember { Uc.prefs(ctx) }
    var ttl by remember { mutableStateOf(sp.getLong("ttl", 30L)) }
    var allowed by remember { mutableStateOf(UcWork.canNotify(ctx)) }
    var lat by remember { mutableStateOf(sp.getFloat("lat", Uc.DEF_LAT).toString()) }
    var lon by remember { mutableStateOf(sp.getFloat("lon", Uc.DEF_LON).toString()) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }
    Column(Modifier.fillMaxSize()) {
        PkBar(tr("Settings", "Ayarlar"), back)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                PCard {
                    com.umutk.pulse.ExtraLookRow()
                    if (Build.VERSION.SDK_INT >= 33) PkRow("bell", tr("Notifications", "Bildirimler"), if (allowed) tr("Allowed", "İzin verildi") else tr("Not allowed", "İzin yok")) {
                        if (allowed) openNotifSettings(ctx) else ask.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                    PkNote(tr("Followed products are checked every 3 hours", "Takip edilen ürünler 3 saatte bir kontrol edilir"))
                }
            }
            item {
                PCard {
                    PkHead(tr("Cache", "Önbellek"))
                    Text(tr("$ttl minutes", "$ttl dakika"), color = T.text, fontSize = 14.sp)
                    com.umutk.pulse.PSlider(ttl.toFloat(), { ttl = it.toLong() }, 5f..240f) { sp.edit().putLong("ttl", ttl).apply(); Uc.ttlMin = ttl }
                    PkRow("delete", tr("Clear the cache", "Önbelleği temizle")) { Uc.clearCache(); toast(ctx, tr("Cache cleared", "Önbellek temizlendi")) }
                }
            }
            item {
                PCard {
                    PkHead(tr("Place for food search", "Yemek araması için konum"))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val num = androidx.compose.ui.text.input.KeyboardType.Decimal
                        Column(Modifier.weight(1f)) {
                            PkNote(tr("Latitude", "Enlem"))
                            PkField(lat, { v -> lat = v; v.replace(',', '.').toFloatOrNull()?.takeIf { it in -90f..90f }?.let { sp.edit().putFloat("lat", it).apply() } }, "39.93", Modifier.fillMaxWidth(), num)
                        }
                        Column(Modifier.weight(1f)) {
                            PkNote(tr("Longitude", "Boylam"))
                            PkField(lon, { v -> lon = v; v.replace(',', '.').toFloatOrNull()?.takeIf { it in -180f..180f }?.let { sp.edit().putFloat("lon", it).apply() } }, "32.86", Modifier.fillMaxWidth(), num)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

private fun openNotifSettings(c: Context) {
    if (Build.VERSION.SDK_INT >= 26) runCatching {
        c.startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, c.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
