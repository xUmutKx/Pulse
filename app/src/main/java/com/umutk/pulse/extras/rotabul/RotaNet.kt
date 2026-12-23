package com.umutk.pulse.extras.rotabul

import android.annotation.SuppressLint
import android.content.Context
import android.os.SystemClock
import android.view.View
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebView
import android.webkit.WebViewClient
import com.umutk.pulse.Look
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.coroutines.resume

object Http {
    suspend fun get(url: String, timeout: Int = 12000, headers: Map<String, String> = emptyMap()): String? = withContext(Dispatchers.IO) {
        runCatching {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = timeout; c.readTimeout = timeout
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126 Mobile Safari/537.36")
            c.setRequestProperty("Accept", "application/json,text/html,*/*")
            headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
            try {
                if (c.responseCode in 200..299) c.inputStream.bufferedReader().readText() else null
            } finally { c.disconnect() }
        }.getOrNull()
    }
}

object HttpPost {
    suspend fun json(url: String, body: String, headers: Map<String, String> = emptyMap(), timeout: Int = 12000): String? = withContext(Dispatchers.IO) {
        runCatching {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = timeout; c.readTimeout = timeout; c.requestMethod = "POST"; c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.setRequestProperty("Accept", "application/json, text/plain, */*")
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:142.0) Gecko/20100101 Firefox/142.0")
            headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
            c.outputStream.use { it.write(body.toByteArray()) }
            try { if (c.responseCode in 200..299) c.inputStream.bufferedReader().readText() else null } finally { c.disconnect() }
        }.getOrNull()
    }
}

/** A page's renderer can be killed by the system (low memory): true keeps Pulse alive, the page is just dropped. */
internal open class SafeWebClient : WebViewClient() {
    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean = true
}

/** Headless WebView: loads a real page (same as a browser would) and reads prices from DOM. */
object WebEngine {
    const val UA = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    private val WALL = Regex("just a moment|bir dakika|access (to this page )?.*denied|attention required|captcha|are you a (human|robot)|robot", RegexOption.IGNORE_CASE)

    /** The window the pages are attached behind while Rota Bul is open. */
    var host: java.lang.ref.WeakReference<android.view.ViewGroup>? = null

    /** The window around Rota Bul does not cover what lies behind it (a framed window on the desktop). */
    var seeThrough = false

    /** The page is never seen, focused or read out; in a see-through look (Windows 11 glass) it must not show through either. */
    private fun hide(wv: WebView) {
        wv.isFocusable = false; wv.isFocusableInTouchMode = false
        wv.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        wv.settings.allowFileAccess = false; wv.settings.allowContentAccess = false
        if (seeThrough || T.id == "win11" || Look.seeThrough) wv.alpha = .01f
    }

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun scrape(ctx: Context, url: String, js: String, timeoutMs: Long): String? = withContext(Dispatchers.Main) {
        // no WebView on the phone (disabled or being updated): this source has no answer
        val wv = runCatching { WebView(ctx.applicationContext) }.getOrNull() ?: return@withContext null
        try {
            wv.settings.javaScriptEnabled = true
            wv.settings.domStorageEnabled = true
            wv.settings.blockNetworkImage = true
            wv.settings.loadsImagesAutomatically = false
            wv.settings.userAgentString = UA
            wv.webViewClient = SafeWebClient(); hide(wv)
            val root = host?.get()
            if (root != null && root.isAttachedToWindow) {
                // attached behind app content so the page really renders (rAF, lazy lists, hydration)
                root.addView(wv, 0, android.widget.FrameLayout.LayoutParams(root.width.coerceAtLeast(720), root.height.coerceAtLeast(1400)))
            } else {
                wv.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY))
                wv.layout(0, 0, 1080, 2400)
            }
            wv.loadUrl(url)
            val t0 = SystemClock.uptimeMillis()
            var last: String? = null
            var best: String? = null
            var loaded = 0L
            delay(1200)
            while (SystemClock.uptimeMillis() - t0 < timeoutMs) {
                val res = eval(wv, js)
                val now = SystemClock.uptimeMillis()
                if (res != null && res.length > 4) {
                    if (res == last) return@withContext res
                    last = res; best = res
                } else if (wv.progress == 100) {
                    // a finished page that stays empty has nothing (or shows a robot check): its place goes to the next one
                    if (loaded == 0L) loaded = now else if (now - loaded > 8000) break
                    if (now - t0 > 5000 && WALL.containsMatchIn(wv.title.orEmpty())) break
                }
                delay(800)
            }
            best
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            null
        } finally {
            runCatching { (wv.parent as? android.view.ViewGroup)?.removeView(wv); wv.stopLoading(); wv.destroy() }
        }
    }

    /** Runs fetch() inside a real page of [origin] (site cookies / bot checks pass like a browser) and returns the body. */
    @SuppressLint("SetJavaScriptEnabled")
    suspend fun fetchInPage(ctx: Context, origin: String, fetchUrl: String, body: String, headers: Map<String, String>, timeoutMs: Long = 20000): String? = withContext(Dispatchers.Main) {
        // no WebView on the phone (disabled or being updated): this source has no answer
        val wv = runCatching { WebView(ctx.applicationContext) }.getOrNull() ?: return@withContext null
        try {
            wv.settings.javaScriptEnabled = true; wv.settings.domStorageEnabled = true; wv.settings.blockNetworkImage = true
            wv.settings.userAgentString = UA
            wv.webViewClient = SafeWebClient(); hide(wv)
            host?.get()?.takeIf { it.isAttachedToWindow }?.addView(wv, 0, android.widget.FrameLayout.LayoutParams(720, 1400))
            wv.loadUrl(origin)
            delay(3500)
            val h = JSONObject().apply { put("Content-Type", "application/json"); headers.forEach { (k, v) -> put(k, v) } }
            wv.evaluateJavascript("window.__rb=null;fetch(${JSONObject.quote(fetchUrl)},{method:'POST',headers:$h,body:${JSONObject.quote(body)},credentials:'include'}).then(function(r){return r.text()}).then(function(t){window.__rb=t}).catch(function(e){window.__rb='ERR'});", null)
            val t0 = SystemClock.uptimeMillis()
            while (SystemClock.uptimeMillis() - t0 < timeoutMs) {
                delay(700)
                val r = eval(wv, "(function(){return window.__rb})()")
                if (r != null) return@withContext if (r == "ERR") null else r
            }
            null
        } catch (e: CancellationException) { throw e } catch (e: Throwable) { null } finally {
            runCatching { (wv.parent as? android.view.ViewGroup)?.removeView(wv); wv.stopLoading(); wv.destroy() }
        }
    }

    /** A page whose renderer died or hangs never answers: it is given up after a few seconds, so its place in the queue is freed. */
    private suspend fun eval(wv: WebView, js: String): String? = withTimeoutOrNull(5000) {
        suspendCancellableCoroutine { c -> wv.evaluateJavascript(js) { v -> if (c.isActive) c.resume(decode(v)) } }
    }

    private fun decode(v: String?): String? = try {
        if (v == null || v == "null") null else JSONTokener(v).nextValue() as? String
    } catch (e: Exception) { null }

    const val GF_JS = """(function(){var o=[];var s={};document.querySelectorAll('[aria-label]').forEach(function(e){var a=e.getAttribute('aria-label');if(a&&a.indexOf('Turkish lira')>=0&&a.indexOf('Leaves')>=0&&!s[a]){s[a]=1;o.push(a);}});return JSON.stringify(o.slice(0,80));})()"""

    /** Card detection: every price is mapped to its repeating list item (sibling cards with the same signature). */
    const val GENERIC_JS = """(function(){
var NT=__NT__;
var re=/(?:(?:₺|TL|TRY)\s?([0-9][0-9.,]*[0-9]))|(?:([0-9][0-9.,]*[0-9])\s?(?:TL|₺|TRY))/;
function sig(e){var c=(typeof e.className=='string')?e.className.trim().split(/\s+/).slice(0,2).join('.'):'';return e.tagName+'.'+c;}
var leaves=[];var all=document.body?document.body.getElementsByTagName('*'):[];
for(var i=0;i<all.length&&leaves.length<400;i++){var e=all[i];var tg=e.tagName;if(tg=='SCRIPT'||tg=='STYLE'||tg=='OPTION'||tg=='NOSCRIPT')continue;
 if(e.children.length>5)continue;var t=(e.innerText||'').trim();if(!t||t.length>30)continue;var m=t.match(re);if(!m)continue;
 if(e.closest&&e.closest('s,del,strike'))continue;var st=getComputedStyle(e);
 if(st.textDecorationLine&&st.textDecorationLine.indexOf('line-through')>=0)continue;
 leaves.push({e:e,v:m[1]||m[2],fs:parseFloat(st.fontSize)||0});}
var cards=[];var idx=new Map();
leaves.forEach(function(l){var c=l.e;var found=null;
 for(var k=0;k<16&&c&&c.parentElement&&c!==document.body;k++){var p=c.parentElement;var s=sig(c);var same=0;
  for(var j=0;j<p.children.length&&same<1;j++){var q=p.children[j];if(q!==c&&sig(q)==s&&re.test(q.innerText||''))same++;}
  var it=c.innerText||'';
  if(same>=1&&it.length>=20&&(!NT||/\b\d{1,2}:\d{2}\b/.test(it))){found=c;break;}
  c=p;}
 if(!found||(found.innerText||'').length>1800)return;
 var x=idx.get(found);if(!x){x={el:found,ps:[]};idx.set(found,x);cards.push(x);}x.ps.push(l);});
var out=[];cards.forEach(function(x){
 var best=x.ps.slice().sort(function(a,b){return (b.fs-a.fs)||(b.v.length-a.v.length);})[0];
 var a=(x.el.tagName=='A'&&x.el.href)?x.el:x.el.querySelector('a[href]');
 var im='';var imgs=x.el.querySelectorAll('img');for(var q=0;q<imgs.length&&!im;q++){var g=imgs[q];
  var cand=[g.currentSrc,g.src,g.getAttribute('data-src'),g.getAttribute('data-lazy-src'),g.getAttribute('data-original'),(g.getAttribute('srcset')||g.getAttribute('data-srcset')||'').split(',').pop().trim().split(' ')[0]];
  for(var u=0;u<cand.length;u++){var v=cand[u];if(v&&/^https?:/.test(v)&&!/sprite|logo|icon|\.svg|data:|1x1|pixel/i.test(v)){im=v;break;}}}
 if(!im){var bg=x.el.querySelectorAll('[style*="background-image"]');for(var q2=0;q2<bg.length&&!im;q2++){var mm=(bg[q2].getAttribute('style')||'').match(/url\(["']?(https?:[^"')]+)/);if(mm)im=mm[1];}}
 out.push({p:best.v,t:(x.el.innerText||'').substring(0,900),h:a?a.href:'',i:im});});
return JSON.stringify(out.slice(0,80));})()"""
}

internal const val BAG_CABIN = "cabin"
internal const val BAG_INCLUDED = "included"

object Parse {
    fun price(raw: String): Double? {
        var s = raw.trim().replace(" ", "").replace("\u00a0", "")
        if (s.isEmpty()) return null
        val lastDot = s.lastIndexOf('.'); val lastCom = s.lastIndexOf(',')
        s = if (lastDot >= 0 && lastCom >= 0) {
            if (lastCom > lastDot) s.replace(".", "").replace(',', '.') else s.replace(",", "")
        } else if (lastDot >= 0 || lastCom >= 0) {
            val i = maxOf(lastDot, lastCom); val after = s.length - i - 1
            if (after == 3) s.replace(".", "").replace(",", "") else s.replace(",", ".").let { x -> val j = x.lastIndexOf('.'); x.substring(0, j).replace(".", "") + x.substring(j) }
        } else s
        return s.toDoubleOrNull()
    }

    private val TIME = Regex("\\b([01]?\\d|2[0-3]):([0-5]\\d)\\b")
    private val DUR = Regex("(\\d{1,2})\\s?(?:saat|sa|hr|h)\\b\\.?\\s?(?:(\\d{1,2})\\s?(?:dk|min|m)\\b\\.?)?", RegexOption.IGNORE_CASE)
    private val STOPS = Regex("(\\d)\\s?(?:aktarma|stop|durak|transfer)", RegexOption.IGNORE_CASE)
    private val STOPALL = Regex("(?:direkt|aktarmasız|nonstop|direct)|(\\d)\\s?(?:aktarma|stops?|durak|transfer)")
    private val IATA = Regex("\\b[A-Z]{3}\\b")

    fun generic(src: Source, json: String, mode: Mode, q: Query): List<Offer> {
        val arr = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        val (lo, hi) = when (mode) { Mode.FLIGHT -> 250.0 to 900000.0; Mode.BUS -> 80.0 to 40000.0; Mode.HOTEL -> 100.0 to 900000.0 }
        val out = ArrayList<Offer>(); val seen = HashSet<String>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val p = price(o.optString("p")) ?: continue
            if (p < lo || p > hi) continue
            val text = o.optString("t")
            val lines = text.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
            val times = TIME.findAll(text).map { it.value }.toList()
            if (mode != Mode.HOTEL && times.isEmpty()) continue
            if (mode == Mode.HOTEL && wrongCity(text, q.toName)) continue
            val company = AIRLINES.firstOrNull { text.contains(it, ignoreCase = true) }
            val title = when (mode) {
                Mode.HOTEL -> hotelName(lines) ?: continue
                else -> company ?: lines.firstOrNull { l -> l.length in 3..40 && l.count { it.isLetter() } > 3 && !TIME.containsMatchIn(l) && !l.contains("₺") && !l.contains("TL") } ?: src.name
            }
            val otherDay = if (mode != Mode.HOTEL && !dateOk(text, q.date)) (DATE_TR.find(text)?.value ?: DATE_NUM.find(text)?.value ?: "") else ""
            if (mode == Mode.FLIGHT && otherDay.isNotEmpty()) continue
            val low = text.lowercase()
            val stopList = STOPALL.findAll(low).map { m -> if (m.groupValues[1].isNotEmpty()) m.groupValues[1].toInt() else 0 }.toList()
            val stops = if (mode != Mode.FLIGHT) -1 else stopList.firstOrNull() ?: -1
            val stops2 = if (mode == Mode.FLIGHT && q.ret.isNotEmpty()) stopList.getOrElse(1) { -1 } else -1
            if (mode == Mode.FLIGHT && (stops > q.maxStops || stops2 > q.maxStops)) continue
            val durs = DUR.findAll(text).map { it.value.trim() }.filter { it.any { c -> c.isLetter() } }.toList()
            val codes = IATA.findAll(text).map { it.value }.filter { Places.get(it) != null }.toList()
            val twoLegs = mode == Mode.FLIGHT && q.ret.isNotEmpty() && times.size >= 4
            val sub = when (mode) {
                Mode.HOTEL -> hotelSub(lines, title)
                Mode.BUS -> (if (otherDay.isNotEmpty()) tr("Daily service · price of $otherDay · ", "Günlük sefer · fiyat $otherDay tarihli · ") else "") +
                    lines.filter { l -> l.length in 3..50 && !TIME.containsMatchIn(l) && !l.contains("₺") && !l.contains("TL") && l != title && !DATE_TR.containsMatchIn(l) && !l.contains("Satın", true) }.take(2).joinToString(" · ")
                else -> ""
            }
            val bag = when {
                Regex("sadece kabin|kabin bagaj|cabin bag|carry-on only|bagaj hariç", RegexOption.IGNORE_CASE).containsMatchIn(text) -> BAG_CABIN
                Regex("bagaj dahil|\\d{2}\\s?kg|checked bag", RegexOption.IGNORE_CASE).containsMatchIn(text) -> BAG_INCLUDED
                else -> ""
            }
            val key = "${p.toInt()}|${times.firstOrNull()}|$title"
            if (!seen.add(key)) continue
            val href = o.optString("h")
            out.add(Offer(src.id, src.name, p, Store.fee(src.id, p, q.adults), title, sub, times.getOrElse(0) { "" }, times.getOrElse(1) { "" }, stops,
                durs.getOrElse(0) { "" }, if (href.startsWith("http")) href else src.url(q),
                fa = codes.getOrElse(0) { "" }, ta = codes.getOrElse(1) { "" },
                dep2 = if (twoLegs) times[2] else "", arr2 = if (twoLegs) times[3] else "", dur2 = if (twoLegs) durs.getOrElse(1) { "" } else "",
                stops2 = stops2, bag = bag, raw = lines.take(14).joinToString("\n"), img = o.optString("i")))
        }
        return out.sortedBy { it.price }.take(25)
    }

    private val JUNK = Regex("^(resim|fotoğraf|foto|photo|image|görsel|slide)\\s*\\d+\\s*/\\s*\\d+|sonraki|önceki|next|previous|favori|misafirlerin|guest favou?rite|reklam|sponsor|kaydet|paylaş|haritada göster|rezervasyon|fırsat|indirim|%|gecelik|vergiler|dahil|ücretsiz iptal|tümüyle|geri ödeme|yorum|review|üzerinden|mükemmel|harika|çok iyi|\\d\\s*(km|m)\\b|uzaklıkta|merkezine", RegexOption.IGNORE_CASE)
    private val PREFIX = Regex("^(resim|fotoğraf|photo|image)\\s*\\d+\\s*/\\s*\\d+\\.?\\s*([^.]{0,30}\\.)?\\s*", RegexOption.IGNORE_CASE)

    /** Picks the real hotel name: the line repeated inside image captions wins, junk/navigation lines are skipped. */
    fun hotelName(lines: List<String>): String? {
        val cleaned = lines.map { PREFIX.replace(it, "").trim() }.filter { it.length in 3..70 && it.count { c -> c.isLetter() } >= 3 }
        val cand = cleaned.filter { l -> !JUNK.containsMatchIn(l) && !l.contains("₺") && !l.contains(" TL") && l.count { it.isDigit() } < 4 }
        if (cand.isEmpty()) return null
        val freq = cand.groupingBy { it }.eachCount()
        return cand.maxByOrNull { (freq[it] ?: 0) * 10 + (lines.count { l -> l.contains(it) && l != it }) * 5 - cand.indexOf(it) }
    }

    fun hotelSub(lines: List<String>, title: String): String {
        val rating = lines.firstOrNull { Regex("^\\d[.,]\\d$").matches(it) }
        val reviews = lines.firstOrNull { Regex("\\d[\\d.]*\\s*(yorum|değerlendirme|review)", RegexOption.IGNORE_CASE).containsMatchIn(it) }
        val area = lines.firstOrNull { it != title && it.length in 3..40 && !JUNK.containsMatchIn(it) && !it.contains(title) && it.count { c -> c.isDigit() } == 0 && !it.contains("₺") }
        val extras = lines.filter { Regex("ücretsiz iptal|tümüyle geri ödemeli|kahvaltı dahil|breakfast", RegexOption.IGNORE_CASE).containsMatchIn(it) }.distinct().take(1)
        return (listOfNotNull(rating?.let { "★$it" }, reviews, area) + extras).joinToString(" · ")
    }

    private val CITY_NAMES by lazy { (Places.busData.map { it.city } + Places.all.map { it.city }).map { Places.norm(it) }.filter { it.length >= 4 }.distinct() }

    /** Kart başka bir şehri anıyor ve aranan şehri hiç anmıyorsa (ör. Eskişehir ararken İstanbul oteli) atılır. */
    fun wrongCity(text: String, target: String): Boolean {
        val t = Places.norm(target.substringBefore(','))
        if (t.length < 3 || CITY_NAMES.none { it == t }) return false
        val low = Places.norm(text)
        if (low.contains(t)) return false
        return CITY_NAMES.any { it != t && !t.contains(it) && !it.contains(t) && Regex("(^|[^a-z])" + Regex.escape(it) + "([^a-z]|$)").containsMatchIn(low) }
    }

    private val TRMONTHS = listOf("ocak", "şubat", "mart", "nisan", "mayıs", "haziran", "temmuz", "ağustos", "eylül", "ekim", "kasım", "aralık")
    private val DATE_TR = Regex("(\\d{1,2})\\s+(Ocak|Şubat|Mart|Nisan|Mayıs|Haziran|Temmuz|Ağustos|Eylül|Ekim|Kasım|Aralık)", RegexOption.IGNORE_CASE)
    private val DATE_NUM = Regex("\\b(\\d{2})[./](\\d{2})[./](\\d{4})\\b")

    /** Card shows a date? It must be the searched one (SEO pages list other days). */
    fun dateOk(text: String, date: String): Boolean {
        val d = parseDate(date) ?: return true
        val m = DATE_TR.find(text)
        if (m != null) {
            val mon = TRMONTHS.indexOf(m.groupValues[2].lowercase(java.util.Locale("tr"))) + 1
            return m.groupValues[1].toInt() == d.dayOfMonth && mon == d.monthValue
        }
        val n = DATE_NUM.find(text)
        if (n != null) return n.groupValues[1].toInt() == d.dayOfMonth && n.groupValues[2].toInt() == d.monthValue
        return true
    }

    data class GfFlight(val price: Double, val airline: String, val stops: Int, val dep: LocalDateTime?, val arr: LocalDateTime?, val depAp: String, val arrAp: String, val dur: String, val lay: String)

    private val GP = Regex("From ([0-9][0-9,]*) Turkish lira")
    private val GA = Regex("flights? with ([^.]+)\\.")
    private val GS = Regex("(\\d+) stops? flight")
    private val GL = Regex("Leaves (.+?) at (\\d{1,2}:\\d{2}[\\s\u202f]?[AP]M) on (?:\\w+, )?(\\w+ \\d{1,2})(?:, \\d{4})? and arrives at (.+?) at (\\d{1,2}:\\d{2}[\\s\u202f]?[AP]M) on (?:\\w+, )?(\\w+ \\d{1,2})")
    private val GD = Regex("Total duration ([^.]+)\\.")
    private val GLAY = Regex("layover at ([^.]+?) in ([^.]+?)\\.")

    fun gf(json: String, year: Int): List<GfFlight> {
        val arr = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        val out = ArrayList<GfFlight>()
        for (i in 0 until arr.length()) {
            val a = arr.optString(i)
            val p = GP.find(a)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull() ?: continue
            val air = GA.find(a)?.groupValues?.get(1)?.trim() ?: "—"
            val stops = if (a.contains("Nonstop")) 0 else GS.find(a)?.groupValues?.get(1)?.toIntOrNull() ?: -1
            val l = GL.find(a)
            val dep = l?.let { dt(it.groupValues[3], it.groupValues[2], year) }
            var arrT = l?.let { dt(it.groupValues[6], it.groupValues[5], year) }
            if (dep != null && arrT != null && arrT.isBefore(dep)) arrT = arrT.plusYears(1)
            val lay = GLAY.findAll(a).map { it.groupValues[2].trim() }.joinToString(", ")
            out.add(GfFlight(p, air, stops, dep, arrT, l?.groupValues?.get(1) ?: "", l?.groupValues?.get(4) ?: "", GD.find(a)?.groupValues?.get(1) ?: "", lay))
        }
        return out.distinctBy { "${it.price}|${it.dep}|${it.airline}" }.sortedBy { it.price }
    }

    private val MD = DateTimeFormatter.ofPattern("MMMM d yyyy", Locale.US)
    private val HM = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private fun dt(md: String, hm: String, year: Int): LocalDateTime? = runCatching {
        val d = LocalDate.parse("$md $year", MD)
        val t = LocalTime.parse(hm.replace('\u202f', ' ').replace("  ", " ").uppercase(), HM)
        LocalDateTime.of(d, t)
    }.getOrNull()

    fun gfOffers(list: List<GfFlight>, q: Query): List<Offer> {
        val src = Sources.byId("gf")!!
        val hm = DateTimeFormatter.ofPattern("HH:mm")
        return list.filter { it.stops <= q.maxStops }.take(30).map {
            Offer("gf", "Google Flights", it.price, Store.fee("gf", it.price, q.adults), it.airline,
                listOf(it.depAp, it.arrAp).filter { s -> s.isNotEmpty() }.joinToString(" → ") + if (it.lay.isNotEmpty()) " · via ${it.lay}" else "",
                it.dep?.format(hm) ?: "", it.arr?.format(hm) ?: "", it.stops, it.dur, src.url(q))
        }
    }
}

data class CalPrice(val date: String, val price: Double, val changes: Int, val gate: String)

data class TpFlight(val from: String, val to: String, val price: Double, val airline: String, val num: String, val dep: LocalDateTime, val arr: LocalDateTime, val transfers: Int, val link: String, val depS: Long, val arrS: Long)

data class PgsDay(val date: String, val price: Double, val campaign: Boolean, val from: String, val to: String)

object Api {
    private val pgsCache = HashMap<String, List<PgsDay>>()
    private fun pgsPorts(code: String): List<String> = when (Places.get(code)?.metro ?: code) { "IST" -> listOf("SAW", "IST"); else -> listOf(code) }

    /** Pegasus fiyat takvimi (kampanyalı günler dahil) — gerçek, canlı fiyat. Bir ay döner. */
    suspend fun pegasusMonth(ctx: Context?, o: String, d: String, date: String): List<PgsDay> {
        val out = ArrayList<PgsDay>()
        for (op in pgsPorts(o)) for (dp in pgsPorts(d)) {
            val key = "$op|$dp|${date.take(7)}"
            val cached = pgsCache[key]
            if (cached != null) { out.addAll(cached); continue }
            val body = JSONObject().put("depPort", op).put("arrPort", dp).put("flightDate", date).put("currency", "TRY").toString()
            val hdr = mapOf("X-Platform" to "web", "X-Version" to "1.66.0")
            var res = HttpPost.json("https://www.flypgs.com/apint/cheapfare/flight-calender-prices", body, hdr)
            if ((res == null || !res.contains("cheapFare")) && ctx != null)
                res = WebEngine.fetchInPage(ctx, "https://www.flypgs.com/", "https://www.flypgs.com/apint/cheapfare/flight-calender-prices", body, hdr)
            val list = ArrayList<PgsDay>()
            try {
                val months = JSONObject(res ?: "{}").optJSONArray("cheapFareFlightCalenderModelList")
                if (months != null) for (i in 0 until months.length()) {
                    val days = months.getJSONObject(i).optJSONArray("days") ?: continue
                    for (k in 0 until days.length()) {
                        val x = days.getJSONObject(k)
                        if (x.optString("availFlightMessage") == "NO_FARE") continue
                        val amt = x.optJSONObject("cheapFare")?.optDouble("amount") ?: continue
                        if (amt.isNaN() || amt <= 0) continue
                        list.add(PgsDay(x.optString("flightDate").take(10), amt, x.optBoolean("campaignFare"), op, dp))
                    }
                }
            } catch (e: Exception) { }
            if (list.isEmpty() && date.length >= 10 && date.substring(8, 10) == "01") {
                val alt = pegasusMonth(null, op, dp, date.substring(0, 8) + "15")
                list.addAll(alt)
            }
            if (list.isNotEmpty()) pgsCache[key] = list
            out.addAll(list)
        }
        return out.groupBy { it.date }.map { e -> e.value.minBy { it.price } }
    }

    /** Aviasales public calendar (cached real searches, no key). */
    suspend fun calendar(o: String, d: String, date: String): List<CalPrice> {
        val path = "/calendar_preload?origin=$o&destination=$d&depart_date=$date&one_way=true&currency=try"
        val body = Http.get("https://min-prices.aviasales.ru$path") ?: Http.get("https://min-prices.aviasales.com$path") ?: return emptyList()
        return runCatching {
            val j = JSONObject(body); val out = ArrayList<CalPrice>()
            for (k in listOf("best_prices", "current_depart_date_prices")) {
                val a = j.optJSONArray(k) ?: continue
                for (i in 0 until a.length()) {
                    val x = a.getJSONObject(i)
                    out.add(CalPrice(x.optString("depart_date"), x.optDouble("value"), x.optInt("number_of_changes"), x.optString("gate")))
                }
            }
            // the cheapest of each day for each number of stops, so a cheaper one with stops does not hide the direct one
            out.filter { it.price > 0 }.groupBy { it.date to it.changes }.map { e -> e.value.minBy { it.price } }
        }.getOrDefault(emptyList())
    }

    /** Travelpayouts Data API (free token) — real flight times. */
    suspend fun tp(o: String, d: String, date: String, direct: Boolean = false): List<TpFlight> {
        val tok = Store.settings.tpToken; if (tok.isBlank()) return emptyList()
        val body = Http.get("https://api.travelpayouts.com/aviasales/v3/prices_for_dates?origin=$o&destination=$d&departure_at=$date&one_way=true&direct=$direct&sorting=price&currency=try&limit=40&token=$tok") ?: return emptyList()
        return runCatching {
            val a = JSONObject(body).optJSONArray("data") ?: return emptyList()
            (0 until a.length()).mapNotNull { i ->
                val x = a.getJSONObject(i)
                val odt = runCatching { java.time.OffsetDateTime.parse(x.getString("departure_at")) }.getOrNull() ?: return@mapNotNull null
                val dep = odt.toLocalDateTime()
                val mins = x.optLong("duration_to", x.optLong("duration", 0))
                val ds = odt.toEpochSecond()
                TpFlight(x.optString("origin_airport", o), x.optString("destination_airport", d), x.optDouble("price"), x.optString("airline"),
                    x.optString("flight_number"), dep, dep.plusMinutes(mins), x.optInt("transfers"), "https://www.aviasales.com" + x.optString("link"), ds, ds + mins * 60)
            }
        }.getOrDefault(emptyList())
    }

    /** SerpApi Google Flights (optional key). */
    suspend fun serp(q: Query): List<Offer> {
        val key = Store.settings.serpKey; if (key.isBlank()) return emptyList()
        val type = if (q.ret.isEmpty()) 2 else 1
        val u = "https://serpapi.com/search.json?engine=google_flights&departure_id=${q.from}&arrival_id=${q.to}&outbound_date=${q.date}" +
            (if (q.ret.isNotEmpty()) "&return_date=${q.ret}" else "") + "&type=$type&adults=${q.adults}&currency=TRY&hl=tr&api_key=$key"
        val body = Http.get(u, 25000) ?: return emptyList()
        return runCatching {
            val j = JSONObject(body); val out = ArrayList<Offer>()
            for (k in listOf("best_flights", "other_flights")) {
                val a = j.optJSONArray(k) ?: continue
                for (i in 0 until a.length()) {
                    val x = a.getJSONObject(i); val fl = x.optJSONArray("flights") ?: continue
                    if (fl.length() == 0) continue
                    val f0 = fl.getJSONObject(0); val fn = fl.getJSONObject(fl.length() - 1)
                    val p = x.optDouble("price"); if (p.isNaN() || p <= 0) continue
                    val stops = fl.length() - 1; if (stops > q.maxStops) continue
                    val airlines = (0 until fl.length()).map { fl.getJSONObject(it).optString("airline") }.distinct().joinToString(" + ")
                    val via = (0 until fl.length() - 1).joinToString(", ") { fl.getJSONObject(it).optJSONObject("arrival_airport")?.optString("id") ?: "" }
                    val dt = f0.optJSONObject("departure_airport")?.optString("time") ?: ""
                    val at = fn.optJSONObject("arrival_airport")?.optString("time") ?: ""
                    val m = x.optInt("total_duration")
                    out.add(Offer("serp", "Google (API)", p, 0.0, airlines, if (via.isNotEmpty()) "via $via" else "",
                        dt.takeLast(5), at.takeLast(5), stops, "${m / 60}sa ${m % 60}dk", Sources.byId("gf")!!.url(q)))
                }
            }
            out
        }.getOrDefault(emptyList())
    }

    suspend fun serpHotels(q: Query): List<Offer> {
        val key = Store.settings.serpKey; if (key.isBlank()) return emptyList()
        val u = "https://serpapi.com/search.json?engine=google_hotels&q=" + java.net.URLEncoder.encode((if (q.hostel) "hostel " else "hotel ") + dest(q), "UTF-8") +
            "&check_in_date=${q.date}&check_out_date=${q.ret}&adults=${q.adults}&currency=TRY&hl=tr&gl=tr&sort_by=3&api_key=$key"
        val body = Http.get(u, 25000) ?: return emptyList()
        return runCatching {
            val a = JSONObject(body).optJSONArray("properties") ?: return emptyList()
            (0 until a.length()).mapNotNull { i ->
                val x = a.getJSONObject(i)
                val p = x.optJSONObject("total_rate")?.optDouble("extracted_lowest") ?: x.optJSONObject("rate_per_night")?.optDouble("extracted_lowest") ?: return@mapNotNull null
                if (p.isNaN()) return@mapNotNull null
                Offer("serph", "Google Hotels (API)", p, 0.0, x.optString("name"), img = x.optJSONArray("images")?.optJSONObject(0)?.optString("thumbnail") ?: "", sub =  listOf(x.optString("type"), x.optDouble("overall_rating").takeIf { !it.isNaN() }?.let { "★$it" } ?: "").filter { it.isNotEmpty() }.joinToString(" · "),
                    url = x.optString("link").ifEmpty { Sources.byId("ghotel")!!.url(q) },
                    lat = x.optJSONObject("gps_coordinates")?.optDouble("latitude") ?: 0.0, lon = x.optJSONObject("gps_coordinates")?.optDouble("longitude") ?: 0.0)
            }
        }.getOrDefault(emptyList())
    }
}

/** OpenStreetMap services ask every app to name itself. */
internal const val ROTA_UA = "RotaBul/1.0 (Android app; github.com/xUmutKx/Pulse)"

data class GeoHit(val name: String, val detail: String, val lat: Double, val lon: Double, val kind: String)

/** OpenStreetMap Nominatim: ilçe/mahalle arama, haritadan seçilen noktanın adı, otel konumu. */
object Geo {
    private val cache = HashMap<String, GeoHit?>()
    private var last = 0L
    private suspend fun polite() { val w = 1100 - (System.currentTimeMillis() - last); if (w > 0) kotlinx.coroutines.delay(w); last = System.currentTimeMillis() }
    private fun parse(o: JSONObject): GeoHit {
        val a = o.optJSONObject("address")
        val name = a?.let { it.optString("town").ifEmpty { it.optString("city_district").ifEmpty { it.optString("suburb").ifEmpty { it.optString("city").ifEmpty { it.optString("county").ifEmpty { it.optString("village") } } } } } }
            ?.ifEmpty { null } ?: o.optString("name").ifEmpty { o.optString("display_name").substringBefore(',') }
        val prov = a?.optString("province")?.ifEmpty { a?.optString("state") ?: "" } ?: ""
        val city = a?.optString("city") ?: ""
        val detail = listOf(if (city != name) city else "", prov, a?.optString("country") ?: "").filter { it.isNotEmpty() }.distinct().joinToString(", ")
        return GeoHit(name, detail, o.optString("lat").toDoubleOrNull() ?: 0.0, o.optString("lon").toDoubleOrNull() ?: 0.0, o.optString("addresstype", o.optString("type")))
    }

    suspend fun search(q: String, trOnly: Boolean): List<GeoHit> {
        if (q.trim().length < 2) return emptyList()
        polite()
        val u = "https://nominatim.openstreetmap.org/search?format=jsonv2&addressdetails=1&limit=8&accept-language=tr&q=" +
            java.net.URLEncoder.encode(q.trim(), "UTF-8") + if (trOnly) "&countrycodes=tr" else ""
        val b = Http.get(u, headers = mapOf("User-Agent" to ROTA_UA)) ?: return emptyList()
        return runCatching { val a = JSONArray(b); (0 until a.length()).map { parse(a.getJSONObject(it)) }.distinctBy { it.name + it.detail } }.getOrDefault(emptyList())
    }

    suspend fun reverse(lat: Double, lon: Double, zoom: Int = 12): GeoHit? {
        polite()
        val b = Http.get("https://nominatim.openstreetmap.org/reverse?format=jsonv2&addressdetails=1&accept-language=tr&zoom=$zoom&lat=$lat&lon=$lon", headers = mapOf("User-Agent" to ROTA_UA)) ?: return null
        return runCatching { parse(JSONObject(b)).copy(lat = lat, lon = lon) }.getOrNull()
    }

    /** Photon (OSM) arama — konum önyargılı, hızlı. */
    suspend fun photon(q: String, lat: Double?, lon: Double?): GeoHit? {
        val u = "https://photon.komoot.io/api/?limit=1&q=" + java.net.URLEncoder.encode(q, "UTF-8") + (if (lat != null && lon != null) "&lat=$lat&lon=$lon" else "")
        val b = Http.get(u, 10000, mapOf("User-Agent" to ROTA_UA)) ?: return null
        return runCatching {
            val f = JSONObject(b).getJSONArray("features").getJSONObject(0)
            val c = f.getJSONObject("geometry").getJSONArray("coordinates"); val p = f.getJSONObject("properties")
            GeoHit(p.optString("name"), listOf(p.optString("city"), p.optString("country")).filter { it.isNotEmpty() }.joinToString(", "), c.getDouble(1), c.getDouble(0), p.optString("osm_value"))
        }.getOrNull()
    }

    suspend fun locate(name: String, near: String, cLat: Double? = null, cLon: Double? = null): GeoHit? {
        val k = "$name|$near"
        if (cache.containsKey(k)) return cache[k]
        fun close(g: GeoHit?) = g != null && (cLat == null || cLon == null || (Math.abs(g.lat - cLat) < 0.6 && Math.abs(g.lon - cLon) < 0.8))
        var r: GeoHit? = photon("$name $near", cLat, cLon).takeIf { close(it) }
        if (r == null) r = photon(name, cLat, cLon).takeIf { close(it) }
        if (r == null) r = search("$name, $near", false).firstOrNull().takeIf { close(it) }
        cache[k] = r
        return r
    }
}

/** Google Flights doğrudan: tfs (protobuf) URL'i + sunucu HTML'indeki aria-label'lar. WebView gerekmez. */
object GFlights {
    private fun varint(o: java.io.ByteArrayOutputStream, v0: Int) { var v = v0; while (v >= 0x80) { o.write((v and 0x7F) or 0x80); v = v ushr 7 }; o.write(v) }
    private fun tag(o: java.io.ByteArrayOutputStream, f: Int, w: Int) = varint(o, (f shl 3) or w)
    private fun bytes(o: java.io.ByteArrayOutputStream, f: Int, b: ByteArray) { tag(o, f, 2); varint(o, b.size); o.write(b) }
    private fun str(o: java.io.ByteArrayOutputStream, f: Int, s: String) = bytes(o, f, s.toByteArray())
    private fun num(o: java.io.ByteArrayOutputStream, f: Int, v: Int) { tag(o, f, 0); varint(o, v) }
    private fun airport(code: String) = java.io.ByteArrayOutputStream().also { str(it, 2, code) }.toByteArray()
    private fun leg(date: String, from: String, to: String) = java.io.ByteArrayOutputStream().also {
        str(it, 2, date); bytes(it, 13, airport(from)); bytes(it, 14, airport(to))
    }.toByteArray()

    fun tfs(q: Query): String {
        val o = java.io.ByteArrayOutputStream()
        bytes(o, 3, leg(q.date, q.from, q.to))
        if (q.ret.isNotEmpty()) bytes(o, 3, leg(q.ret, q.to, q.from))
        bytes(o, 8, ByteArray(q.adults.coerceIn(1, 9)) { 1 })
        num(o, 9, 1)
        num(o, 19, if (q.ret.isEmpty()) 2 else 1)
        return android.util.Base64.encodeToString(o.toByteArray(), android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING)
    }

    fun url(q: Query) = "https://www.google.com/travel/flights/search?tfs=${tfs(q)}&hl=en&curr=TRY&gl=TR"

    private fun unescape(s: String) = s.replace("&#39;", "'").replace("&quot;", "\"").replace("&amp;", "&").replace("&nbsp;", " ").replace("&#x27;", "'")

    suspend fun fetch(q: Query): List<Parse.GfFlight> {
        val html = Http.get(url(q), 20000, mapOf(
            "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Safari/537.36",
            "Accept-Language" to "en-US,en;q=0.9", "Cookie" to "CONSENT=YES+cb; SOCS=CAESEwgDEgk0ODE3Nzk3MjQaAmVuIAEaBgiA_LyaBg"
        )) ?: return emptyList()
        val arr = org.json.JSONArray()
        Regex("aria-label=\"([^\"]*Turkish lira[^\"]*)\"").findAll(html).map { unescape(it.groupValues[1]) }.filter { it.contains("Leaves") }.distinct().forEach { arr.put(it) }
        return Parse.gf(arr.toString(), parseDate(q.date)?.year ?: LocalDate.now().year)
    }
}
