package com.umutk.pulse.extras.ucuzbul

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PProgress
import com.umutk.pulse.R
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/** The price history as a line. */
@Composable
private fun PriceChart(h: List<Pair<Long, Double>>, modifier: Modifier) {
    val col = Look.accent.copy(alpha = 1f)
    // the flat and the classic looks take the plain line; the soft fill under it belongs to Material
    val fill = T.material
    Canvas(modifier) {
        if (h.size < 2) return@Canvas
        val mn = h.minOf { it.second }
        val span = (h.maxOf { it.second } - mn).takeIf { it > 0 } ?: 1.0
        fun pt(i: Int) = Offset(i.toFloat() / (h.size - 1) * size.width, size.height - 8f - ((h[i].second - mn) / span).toFloat() * (size.height - 16f))
        val line = Path()
        for (i in h.indices) pt(i).let { if (i == 0) line.moveTo(it.x, it.y) else line.lineTo(it.x, it.y) }
        if (fill) drawPath(Path().apply { addPath(line); lineTo(size.width, size.height); lineTo(0f, size.height); close() }, col.copy(alpha = .14f))
        drawPath(line, col, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        for (i in h.indices) drawCircle(col, 3.dp.toPx(), pt(i))
    }
}

/** Writes a page that could not be read to Downloads, so the reader can be corrected. */
internal fun saveDownload(c: Context, name: String, text: String): String {
    val bytes = text.toByteArray()
    if (Build.VERSION.SDK_INT >= 29) {
        val v = android.content.ContentValues().apply {
            put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "text/html")
            put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, "Download/")
        }
        val uri = c.contentResolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, v) ?: throw Exception(tr("could not be saved", "kaydedilemedi"))
        c.contentResolver.openOutputStream(uri)!!.use { it.write(bytes) }
        return "Download/$name"
    }
    val f = java.io.File(c.getExternalFilesDir(null), name)
    f.writeBytes(bytes)
    return f.absolutePath
}

/** A button that keeps a page's HTML in Downloads. */
@Composable
internal fun SavePageButton(prefix: String, html: String) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    PButton(tr("Save the page", "Sayfayı kaydet"), compact = true) {
        scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { saveDownload(ctx, prefix + "_" + System.currentTimeMillis() / 1000 + ".html", html) }.getOrElse { tr("Error: ", "Hata: ") + it.message } }
            toast(ctx, r)
        }
    }
}

@Composable
internal fun UcDetail(sel: Sel, back: () -> Unit) {
    val ctx = LocalContext.current
    val app = ctx.applicationContext
    var cmp by remember(sel.url) { mutableStateOf<Compared?>(null) }
    var err by remember(sel.url) { mutableStateOf("") }
    var own by remember(sel.url) { mutableStateOf(UcStore.find(app, sel.url)) }
    var target by remember(sel.url) { mutableStateOf(own?.target?.takeIf { it > 0 }?.toLong()?.toString() ?: "") }
    var site by remember { mutableStateOf<String?>(null) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val title = sel.title.ifBlank { own?.title ?: tr("Product", "Ürün") }
    val img = sel.img ?: own?.img

    var busy by remember(sel.url) { mutableStateOf(true) }
    LaunchedEffect(sel.url) {
        try {
            val name = sel.title.ifBlank { own?.title ?: "" }
            if (name.isBlank()) { cmp = Compared(emptyList(), AkakcePage()); return@LaunchedEffect }
            val r = compare(name, if (sel.price != null) UcItem(name, sel.url, sel.price, sel.img, sel.shop, sel.logo) else null) { cmp = it }
            cmp = r
            r.offers.firstOrNull()?.let { m -> own = UcStore.record(app, sel.url, m.price) ?: own }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { err = tr("Error: ", "Hata: ") + (e.message ?: e.javaClass.simpleName) } finally { busy = false }
    }

    val offers = cmp?.offers.orEmpty()
    val best = offers.firstOrNull()
    Column(Modifier.fillMaxSize()) {
        PkBar(title, back)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Pic(img, 150.dp, title.take(1))
                    Text(title, color = T.text, fontSize = 16.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
                }
            }
            if (busy) item { PProgress(null) }
            if (err.isNotEmpty()) item { Text(err, color = pkBad, fontSize = 13.sp) }
            if (best != null) {
                item {
                    PCard {
                        Text(tr("CHEAPEST", "EN UCUZ"), color = pkGood, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(tl(best.price), color = pkGood, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                        Text(best.shop, color = T.sub, fontSize = 14.sp)
                        PButton(tr("Go to the shop", "Mağazaya git"), Modifier.fillMaxWidth()) { openUrl(ctx, best.link) }
                        PButton(tr("Order inside the app", "Uygulama içinde sipariş ver"), Modifier.fillMaxWidth()) { site = best.link }
                    }
                }
                item {
                    PCard {
                        PkHead(tr("Price tracking", "Fiyat takibi"))
                        val t0 = own
                        if (t0 != null && t0.hist.size >= 2) {
                            PriceChart(t0.hist, Modifier.fillMaxWidth().height(110.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                PkNote(tr("Lowest ", "En düşük ") + tl(t0.hist.minOf { it.second }), color = pkGood)
                                PkNote(tr("Highest ", "En yüksek ") + tl(t0.hist.maxOf { it.second }))
                            }
                        }
                        PkField(target, { v -> target = v.filter(Char::isDigit).take(9) }, tr("Target price ₺", "Hedef fiyat ₺"), Modifier.fillMaxWidth(), KeyboardType.Number)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PButton(if (own == null) tr("Follow", "Takibe al") else tr("Save the target", "Hedefi kaydet"), Modifier.weight(1f)) {
                                val g = target.toDoubleOrNull() ?: 0.0
                                val t = own?.copy(target = g) ?: Tracked(sel.url, title, img, g, best.price, best.price, listOf(System.currentTimeMillis() to best.price))
                                if (own == null && !UcWork.canNotify(ctx) && Build.VERSION.SDK_INT >= 33) ask.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                UcStore.upsert(app, t)
                                own = t
                                UcWork.sync(app)
                            }
                            if (own != null) PButton(tr("Stop", "Bırak")) { UcStore.remove(app, sel.url); own = null; UcWork.sync(app) }
                        }
                    }
                }
                cmp?.akakce?.graph?.let { g ->
                    item {
                        PkHead(tr("Akakçe price graph", "Akakçe fiyat grafiği"))
                        val gb by produceState<Bitmap?>(null, g) { value = withContext(Dispatchers.IO) { UcImg.get(g) } }
                        // the graph has dark lines on a clear ground: it always lies on a light card
                        gb?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxWidth().padding(top = 6.dp).background(Color(0xFFF2F2F2)).padding(6.dp), contentScale = ContentScale.FillWidth) }
                    }
                }
                item { PkHead(tr("All shops (${offers.size})", "Tüm mağazalar (${offers.size})")) }
                items(offers) { o ->
                    PCard(Modifier.clickable { openUrl(ctx, o.link) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Pic(o.logo, 40.dp, o.shop.take(1))
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                val cheap = o.price <= best.price + 0.001
                                Text(o.shop, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (o.note.isNotBlank()) Text(o.note, color = T.sub, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(if (cheap) tr("Cheapest", "En ucuz") else "+%" + String.format(Locale.US, "%.1f", (o.price / best.price - 1) * 100), color = if (cheap) pkGood else T.sub, fontSize = 12.sp)
                            }
                            Text(tl(o.price), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            PkTap(tr("Add to the cart", "Sepete ekle"), onClick = { UcCart.add(app, title, o.shop, o.price, o.link); toast(ctx, tr("Added to the cart", "Sepete eklendi")) }) {
                                PkIcon(R.drawable.ucuzbul_ic_cart, T.text, 20.dp)
                            }
                        }
                    }
                }
                item { PkNote(UcStatus.text()) }
                val page = cmp?.akakce
                if (offers.size <= 2 && page != null && (page.error != null || page.html != null)) item {
                    PkNote(if (page.error != null) tr("Akakçe's seller list did not open: ", "Akakçe satıcı listesi açılmadı: ") + page.error else tr("No seller could be read from Akakçe's page", "Akakçe sayfasından satıcı çıkarılamadı"))
                    if (page.html != null) SavePageButton("akakce", page.html)
                }
            } else if (cmp != null && !busy) item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("No matching shop was found", "Eşleşen mağaza bulunamadı"), color = T.sub, fontSize = 14.sp)
                    PButton(tr("Search on Akakçe", "Akakçe'de ara")) { openUrl(ctx, akakceSearch(title)) }
                }
            }
        }
    }
    site?.let { u -> SiteDialog(u) { site = null } }
}
