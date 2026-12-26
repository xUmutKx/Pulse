package com.umutk.pulse.extras.maps

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import com.umutk.pulse.extras.ucuzbul.Uc
import com.umutk.pulse.extras.ucuzbul.UcImg
import com.umutk.pulse.extras.ucuzbul.UcItem
import com.umutk.pulse.extras.ucuzbul.dishes
import com.umutk.pulse.extras.ucuzbul.migrosSearch
import com.umutk.pulse.extras.ucuzbul.quickSearch
import com.umutk.pulse.extras.ucuzbul.tl
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min

/** Fills the sheet of StreetMarket from the Ucuz Bul sources: groceries by sort, dishes by kitchen. Kept on the phone for three days. */
internal object StreetStock {
    /** Which goods of the shelves, and what to look for; a bar between two searches takes some of each. */
    private const val SORTS = "chips=cips;snack=django|gofret;choc=çikolata;cookie=bisküvi;candy=şekerleme;cereal=kahvaltılık gevrek;pasta=makarna;flour=un;oil=ayçiçek yağı;jar=reçel;tin=salça;can=konserve;milk=süt;juice=meyve suyu;feta=beyaz peynir;soda=kola|gazoz;water=su;wash=deterjan;shampoo=şampuan;soap=sabun;tea=çay;coffeej=kahve;icecream=dondurma"
    private const val KITCHENS = "burger=burger;pizza=pizza;doner=döner;kebab=kebap;chicken=tavuk;pide=lahmacun"
    private const val EACH = 6; private const val DISHES = 9
    @Volatile private var busy = false; private var loaded = false

    /** The same for every other shop: what stands on its shelves and what to look for in the shops of the country. */
    private const val WARES = "amp=gitar amfisi;ball=futbol topu;balloon=balon;bat=beyzbol sopası;battery=pil;bear=peluş ayı;belt=kemer;blanket=battaniye;block=lego;book=roman kitap;bookf=çok satan kitap;boot=bot;brush=fırça;bulb=ampul;cable=şarj kablosu;camera=fotoğraf makinesi;candle=mum;car=oyuncak araba;chair4=ofis koltuğu;china=porselen takım;clock=duvar saati;coat=mont;comb=saç fırçası;console=oyun konsolu;cream=krem;crutch=koltuk değneği;cup=kupa bardak;cutlery=çatal bıçak seti;doll=oyuncak bebek;dress=elbise;drill=matkap;dumb=dambıl;evil=nazar boncuğu;fan=vantilatör;figure=figür oyuncak;flask=termos;flute=flüt;fold=tişört;foldb=kot pantolon;frame=çerçeve;fridge=buzdolabı;game=ps5 oyun;gift=hediye kutusu;glass=bardak;glasses=güneş gözlüğü;globe=dünya küresi;gown2=abiye elbise;guitar=gitar;hammer=çekiç;handbag=kadın çanta;hat=şapka;headset=kulaklık;heel=topuklu ayakkabı;helmet=kask;iron=ütü;jean=jean pantolon;kettle=su ısıtıcı;keyb=klavye;keyboard=org piyano;kid=çocuk giyim;lamp=masa lambası;laptop=laptop;lens=lens;lipstick=ruj;lock=asma kilit;mag=dergi;map=harita;mask=maske;med=vitamin;medb=takviye edici gıda;monitor=monitör;neck=kolye;note=defter;oil=motor yağı;pack=sırt çantası;paint=boya;pan=tencere tava;paperp=a4 kağıt;pen=kalem;perfume=parfüm;perfumeb=parfüm;petball=kedi oyuncağı;petbed=kedi yatağı;petfood=kedi maması;phone=akıllı telefon;pillow=yastık;plate=tabak;polish=oje;pot=saksı;powder=pudra;purse=cüzdan;puzzle=puzzle;quilt=nevresim takımı;racket=tenis raketi;radio=radyo;record=plak;ring=yüzük;robot=robot oyuncak;rug=halı;scarf=atkı;schoolbag=okul çantası;screw=tornavida seti;shade=avize;shampoo=şampuan;shirt=gömlek;shoe=erkek ayakkabı;sneak=spor ayakkabı;soap=sabun;sock=çorap;speaker=bluetooth hoparlör;stove=kamp ocağı;suit=takım elbise;tablet=tablet;tap=musluk;teaset=çay takımı;toolbox=takım çantası;towel=havlu;toybox=oyuncak seti;train=oyuncak tren;tv=televizyon;tyre=lastik;umbrella=şemsiye;vase=vazo;violin=keman;walker=yürüteç;washer=çamaşır makinesi;watch=kol saati;wig=peruk;wiper=silecek;yarn=örgü ipi;yoga=yoga matı"
    private val wares by lazy { WARES.split(';').associate { it.substringBefore('=') to it.substringAfter('=') } }
    @Volatile private var ctx: android.content.Context? = null
    /** Somebody comes into a shop of [t]: its own goods come out, those kept a week ago or new ones. */
    @Volatile private var last: STrade? = null
    fun enter(t: STrade) { last = t; val all = goods(t); StreetMarket.here = all; val c = ctx; val mine = all.filter { it in wares }
        if (c == null || t.kind !in setOf("shop", "pharmacy") || mine.isEmpty()) { StreetMarket.enter(""); return }
        if (!StreetMarket.enter(t.id)) return
        Thread({ runCatching { val dir = File(c.filesDir, "market"); dir.mkdirs(); val f = File(dir, "s-${t.id}.txt"); val had = kept(dir, "s-${t.id}") { l, b -> StreetMarket.own(t.id, l, b) }
            if (!had || System.currentTimeMillis() - f.lastModified() > 7 * 86_400_000L) wares(dir, t.id, mine) } }, "street-wares").apply { isDaemon = true; priority = Thread.MIN_PRIORITY }.start() }
    /** The clothes shops of the web come out while the wardrobe asks for them, and what was out before comes back afterwards. */
    fun web(on: Boolean) { val c = ctx ?: return; if (!on) { val t = last; if (StreetMarket.trade == "web") StreetMarket.enter(""); if (t != null) enter(t); return }
        if (!StreetMarket.enter("web")) return; val l = listOf("fold", "shirt", "foldb", "dress", "gown2", "coat", "suit", "shoe", "sneak", "heel", "boot", "handbag", "schoolbag", "hat", "glasses", "scarf", "watch").filter { it in wares }
        Thread({ runCatching { val dir = File(c.filesDir, "market"); dir.mkdirs(); val f = File(dir, "s-web.txt"); val had = kept(dir, "s-web") { q, b -> StreetMarket.own("web", q, b) }; if (!had || System.currentTimeMillis() - f.lastModified() > 7 * 86_400_000L) wares(dir, "web", l) } }, "street-wares").apply { isDaemon = true; priority = Thread.MIN_PRIORITY }.start() }
    /** Every sort of goods [t] shows. */
    private fun goods(t: STrade): Set<String> = (t.back + t.side + t.mid + t.win + t.till).flatMap { it.substringAfter(':', "").split(',') }.filter { it.isNotEmpty() && StreetGoods.has(it) }.toSet()
    private fun wares(dir: File, id: String, l: List<String>) { val sheet = Bitmap.createBitmap(StreetMarket.SIDE, StreetMarket.SIDE, Bitmap.Config.ARGB_8888); val c = Canvas(sheet); val out = java.util.concurrent.ConcurrentHashMap<String, List<StreetMarket.Item>>(); val pool = Executors.newFixedThreadPool(3)
        val each = min(16, StreetMarket.COLS * StreetMarket.ROWS / l.size); l.forEachIndexed { n, s -> pool.execute { runCatching { fill(c, sheet, quickSearch(wares.getValue(s)).filter { it.price != null && it.img != null }.distinctBy { it.title }.take(each + 4), n * each, each, false)?.let { out[s] = it } } } }
        pool.shutdown(); pool.awaitTermination(2, TimeUnit.MINUTES); pool.shutdownNow(); if (out.isEmpty()) return; save(dir, "s-$id", sheet, out); StreetMarket.own(id, HashMap(out), sheet) }
    private fun save(dir: File, name: String, sheet: Bitmap, out: Map<String, List<StreetMarket.Item>>) = synchronized(sheet) { File(dir, "$name.webp").outputStream().use { @Suppress("DEPRECATION") sheet.compress(Bitmap.CompressFormat.WEBP, 88, it) }; File(dir, "$name.txt").writeText(out.entries.joinToString("\n") { (k, l) -> l.joinToString("\n") { "${it.n}\t$k\t${it.name.replace(Regex("[\t\n]"), " ")}\t${it.price}\t${it.w}\t${it.h}\t${it.c}" } }) }

    fun start(app: android.content.Context, lat: Double, lon: Double) {
        Uc.init(app); ctx = app; if (busy || lat !in 35.8..42.2 || lon !in 25.6..45.0) return; busy = true
        Thread({ runCatching { val dir = File(app.filesDir, "market").apply { mkdirs() }; val fresh = loaded || kept(dir, "") { l, b -> loaded = true; StreetMarket.share(l, b) }; if (!fresh || System.currentTimeMillis() - File(dir, "list.txt").lastModified() > 3 * 86_400_000L) fetch(dir, lat, lon) }; busy = false }, "street-stock").apply { isDaemon = true; priority = Thread.MIN_PRIORITY }.start()
    }

    private fun kept(dir: File, name: String, on: (Map<String, List<StreetMarket.Item>>, Bitmap) -> Unit): Boolean { val l = File(dir, if (name.isEmpty()) "list.txt" else "$name.txt").takeIf { it.exists() }?.readLines() ?: return false; val b = BitmapFactory.decodeFile(File(dir, if (name.isEmpty()) "sheet.webp" else "$name.webp").path) ?: return false; if (b.width != StreetMarket.SIDE) return false
        val o = HashMap<String, ArrayList<StreetMarket.Item>>(); for (s in l) { val p = s.split('\t'); if (p.size == 7) o.getOrPut(p[1]) { ArrayList() } += StreetMarket.Item(p[0].toInt(), p[2], p[3], p[4].toFloat(), p[5].toFloat(), p[6].toInt()) }
        if (o.isNotEmpty()) on(o, b); return o.isNotEmpty() }

    private fun fetch(dir: File, lat: Double, lon: Double) {
        val sheet = Bitmap.createBitmap(StreetMarket.SIDE, StreetMarket.SIDE, Bitmap.Config.ARGB_8888); val c = Canvas(sheet); val out = java.util.concurrent.ConcurrentHashMap<String, List<StreetMarket.Item>>(); val pool = Executors.newFixedThreadPool(3); var at = 0
        for (s in SORTS.split(';')) { val (sort, what) = s.split('='); val from = at; at += EACH; pool.execute { runCatching { val q = what.split('|'); val l = q.flatMap { w -> migrosSearch(w).filter { it.price != null && it.img != null }.distinctBy { it.title }.take(EACH / q.size + 1) }; fill(c, sheet, l, from, EACH, false)?.let { out[sort] = it } } } }
        for (s in KITCHENS.split(';')) { val (sort, what) = s.split('='); val from = at; at += DISHES; pool.execute { runCatching { fill(c, sheet, dishes(what, lat, lon), from, DISHES, true)?.let { out["*$sort"] = it } } } }
        pool.shutdown(); pool.awaitTermination(3, TimeUnit.MINUTES); pool.shutdownNow(); if (out.isEmpty()) return
        synchronized(sheet) { File(dir, "sheet.webp").outputStream().use { @Suppress("DEPRECATION") sheet.compress(Bitmap.CompressFormat.WEBP, 88, it) }; File(dir, "list.txt").writeText(out.entries.joinToString("\n") { (k, l) -> l.joinToString("\n") { "${it.n}\t$k\t${it.name.replace('\t', ' ')}\t${it.price}\t${it.w}\t${it.h}\t${it.c}" } }) }
        loaded = true; StreetMarket.share(HashMap(out), sheet)
    }

    private fun fill(c: Canvas, sheet: Bitmap, l: List<UcItem>, from: Int, room: Int, dish: Boolean): List<StreetMarket.Item>? { val o = ArrayList<StreetMarket.Item>()
        for (i in l) { if (o.size >= room || from + o.size >= StreetMarket.COLS * StreetMarket.ROWS) break; val b = UcImg.get(i.img ?: continue) ?: continue; val p = i.price ?: continue; synchronized(sheet) { o += draw(c, b, i.title, tl(p), from + o.size, dish) } }
        return o.ifEmpty { null } }

    private fun draw(c: Canvas, b: Bitmap, name: String, price: String, n: Int, dish: Boolean): StreetMarket.Item {
        val x = (n % StreetMarket.COLS * StreetMarket.CELL).toFloat(); val y = (n / StreetMarket.COLS * StreetMarket.TALL).toFloat(); val s = StreetMarket.CELL.toFloat(); val t = StreetMarket.PIC.toFloat(); val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val px = IntArray(b.width * b.height); b.getPixels(px, 0, b.width, 0, 0, b.width, b.height); var x0 = b.width; var x1 = -1; var y0 = b.height; var y1 = -1; var r = 0L; var g = 0L; var bl = 0L; var k = 0
        for (j in 0 until b.height) for (i in 0 until b.width) { val v = px[j * b.width + i]; if (v ushr 24 < 128) continue; if (i < x0) x0 = i; if (i > x1) x1 = i; if (j < y0) y0 = j; if (j > y1) y1 = j; r += v shr 16 and 255; g += v shr 8 and 255; bl += v and 255; k++ }
        if (k == 0) { x0 = 0; y0 = 0; x1 = b.width - 1; y1 = b.height - 1; k = 1 }; val w = x1 - x0 + 1f; val h = y1 - y0 + 1f; var fw = 1f; var fh = t / s
        if (dish) { p.color = 0xFF1B1714.toInt(); c.drawRect(x, y, x + s, y + t, p); val f = max(s / b.width, t / b.height); val cw = s / f; val ch = t / f; val l = (b.width - cw) / 2; val u = (b.height - ch) / 2; c.drawBitmap(b, Rect(l.toInt(), u.toInt(), (l + cw).toInt(), (u + ch).toInt()), RectF(x, y, x + s, y + t), p) }
        else { val f = min((s - 6) / w, (t - 4) / h); fw = w * f / s; fh = h * f / s; c.drawBitmap(b, Rect(x0, y0, x1 + 1, y1 + 1), RectF(x + (s - w * f) / 2, y + t - h * f, x + (s + w * f) / 2, y + t), p) }
        // the label: the name small, the price large
        p.color = if (dish) 0xFF1B1714.toInt() else 0xFFFFE14A.toInt(); c.drawRect(x, y + t + 1, x + s, y + StreetMarket.TALL, p); p.typeface = Typeface.DEFAULT_BOLD; p.textAlign = Paint.Align.CENTER; p.color = if (dish) 0xFFFFF1D6.toInt() else 0xFF1A1A1A.toInt(); p.textSize = 11f; var q = name; while (q.length > 4 && p.measureText(q) > s - 6) q = q.dropLast(1); c.drawText(q, x + s / 2, y + t + 12, p)
        p.color = if (dish) 0xFFFFC04A.toInt() else 0xFFC8141E.toInt(); p.textSize = 23f; while (p.textSize > 12f && p.measureText(price) > s - 8) p.textSize -= 1f; c.drawText(price, x + s / 2, y + t + 35, p)
        return StreetMarket.Item(n, name, price, fw, fh, ((r / k).toInt() shl 16) or ((g / k).toInt() shl 8) or (bl / k).toInt()) }
}
