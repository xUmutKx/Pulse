package com.umutk.pulse.extras.ttlite

import android.os.Build
import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONObject
import java.net.CookieManager
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** A text value, "" when it is missing or null. */
internal fun JSONObject.str(k: String): String = optString(k).let { if (it == "null") "" else it }

/** The client of the operator's own online services: OIM signs in, MOIM gives the figures. Only these addresses are ever called. */
internal class TtApi(private val s: TtStore) {
    class Err(m: String, val code: Int) : Exception(m) {
        val captcha = m.lowercase(Locale.forLanguageTag("tr")).let { "captcha" in it || "güvenlik kodu" in it || "doğrulama kodu" in it }
    }

    private class Resp(val code: Int, val text: String)

    // the session this client writes for; signing out makes every older one mute
    private var gen = s.gen
    private fun save(k: String, v: String) = s.putIn(gen, k, v)

    // ---------------------------------------------------------------- requests

    private fun http(method: String, url: String, body: JSONObject?, headers: Map<String, String> = emptyMap(), hop: Int = 0): Resp {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 20_000
            c.readTimeout = 25_000
            c.requestMethod = method
            // a redirect is followed below, and only on the same host: the tokens in the headers go nowhere else
            c.instanceFollowRedirects = false
            c.setRequestProperty("Accept", "application/json")
            c.setRequestProperty("User-Agent", UA)
            if (url.startsWith(OIM)) {
                c.setRequestProperty("application-version", APP_VER)
                c.setRequestProperty("client-platform", "ANDROID")
            }
            for ((k, v) in headers) c.setRequestProperty(k, v)
            // an own cookie jar: the process-wide one would also catch the rest of Pulse
            val uri = URI(url)
            COOKIES.get(uri, emptyMap()).forEach { (k, v) -> if (v.isNotEmpty()) c.setRequestProperty(k, v.joinToString("; ")) }
            if (method != "GET") {
                c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                c.doOutput = true
                c.outputStream.use { it.write(body?.toString()?.toByteArray() ?: ByteArray(0)) }
            }
            val code = c.responseCode
            COOKIES.put(uri, c.headerFields)
            if (code in intArrayOf(301, 302, 303, 307, 308) && hop < 4) {
                val to = c.getHeaderField("Location")?.let { URL(URL(url), it) }
                if (to != null && to.protocol == "https" && to.host == uri.host && (code < 307 || method == "GET")) return http("GET", to.toString(), null, headers, hop + 1)
            }
            val text = (if (code >= 400) c.errorStream else c.inputStream)?.use { String(it.readBytes(), Charsets.UTF_8) } ?: ""
            return Resp(code, text)
        } finally { c.disconnect() }
    }

    private fun obj(t: String) = runCatching { JSONObject(t) }.getOrDefault(JSONObject())
    private fun snip(t: String) = t.replace(Regex("\\s+"), " ").trim().take(160)
    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    // ---------------------------------------------------------------- OIM: signing in

    private fun oim(method: String, path: String, body: JSONObject?, headers: Map<String, String> = emptyMap()): JSONObject {
        val r = http(method, OIM + path, body, headers)
        val j = obj(r.text)
        // _links (rel to href): the address of the sign-in comes from here
        val ls = if (j.has("_links")) j.optJSONArray("_links") else j.optJSONArray("links")
        if (ls != null) for (i in 0 until ls.length()) {
            val l = ls.optJSONObject(i) ?: continue
            val rel = l.optString("rel").substringAfterLast("/linkrels/")
            val href = l.optString("href")
            if (rel.isNotEmpty() && href.isNotEmpty()) LINKS[rel] = href
        }
        if (r.code !in 200..299) {
            val m = j.str("_message").ifEmpty { j.str("message") }.ifEmpty { tr("Server error", "Sunucu hatası") }
            throw Err(m + "\nHTTP " + r.code + " " + method + " " + path.substringBefore('?') + "\n" + snip(r.text), r.code)
        }
        return j.optJSONObject("_payload") ?: j.optJSONObject("payload") ?: JSONObject()
    }

    /** The user reads the code in his messages and types it; it is never read from there. */
    fun sendOtp(msisdn: String, capCtx: String, capVal: String) {
        val b = JSONObject().put("msisdn", msisdn).put("deviceId", s.deviceId())
        if (capCtx.isNotEmpty()) b.put("captchaContext", capCtx).put("captchaValue", capVal)
        oim("POST", "customer/msisdn/otp", b)
    }

    /** The path of a link the server gave, always below OIM. */
    private fun linkPath(rel: String, def: String): String {
        var h = LINKS[rel] ?: return def
        if (h.startsWith("http")) h = h.substringAfter("//").let { if ('/' in it) it.substring(it.indexOf('/')) else "" }
        val o = h.indexOf("/oim/")
        if (o >= 0) h = h.substring(o + 5)
        return h.trimStart('/').ifEmpty { def }
    }

    fun login(msisdn: String, otp: String, capCtx: String, capVal: String) {
        gen = s.gen
        val b = JSONObject().put("msisdn", msisdn).put("otp", otp).put("deviceId", s.deviceId()).put("kmli", true)
        if (capCtx.isNotEmpty()) b.put("captchaContext", capCtx).put("captchaValue", capVal)
        val pa = linkPath("sso/msisdn-login", "sso/login/msisdn")
        val q = "captchaValue=" + enc(capVal) + "&captchaContext=" + enc(capCtx)
        // the context= query of the link is kept
        val path = pa.substringBefore('?') + "?" + q + (if ('?' in pa) "&" + pa.substringAfter('?') else "")
        val p = try { oim("POST", path, b) } catch (e: Err) {
            if (e.code != 404 && e.code != 405) throw e
            oim("POST", "sso/msisdn-login?$q", b)
        }
        val t = p.optJSONObject("tokenDetails") ?: p.optJSONObject("tokenData") ?: p
        if (t.str("accessToken").isEmpty()) throw Err(tr("Sign-in failed", "Giriş başarısız"), 0)
        save("at", t.str("accessToken"))
        save("rt", t.str("refreshToken"))
        save("msisdn", msisdn)
        try { moimLogin() } catch (e: Exception) {
            s.logout()
            gen = s.gen
            throw Err(tr("The data session could not be opened: ", "Veri oturumu açılamadı: ") + e.message, (e as? Err)?.code ?: 0)
        }
    }

    /** Opens the session on the data server with OIM's token. */
    private fun moimLogin() {
        val b = JSONObject().put("msisdn", s.get("msisdn")).put("deviceId", s.deviceId()).put("firebaseToken", "").put("isRemember", true)
        val r = moimCall("POST", "auth/login", b)
        val j = obj(r.text)
        val st = j.optJSONObject("result")?.str("status") ?: ""
        if (r.code !in 200..299 || (st.isNotEmpty() && st != "SUCCESS"))
            throw Err(bodyMsg(j, tr("The session was refused", "Oturum reddedildi")) + "\nHTTP " + r.code + " auth/login\n" + snip(r.text), if (r.code == 200) 0 else r.code)
        val d = j.optJSONObject("body")?.optJSONObject("data") ?: return
        save("ut", d.str("userToken"))
        d.optJSONObject("personalInfoBean")?.let { pi ->
            val n = (pi.str("name").ifEmpty { pi.str("firstName") } + " " + pi.str("surname").ifEmpty { pi.str("lastName") }).trim()
            if (n.isNotEmpty()) save("name", n)
        }
    }

    private fun bodyMsg(j: JSONObject, def: String): String {
        val b = j.optJSONObject("body") ?: return def
        return b.optJSONObject("external")?.str("errorMessage").orEmpty()
            .ifEmpty { b.optJSONObject("internal")?.str("errorMessage").orEmpty() }
            .ifEmpty { b.optJSONArray("messages")?.optString(0).orEmpty() }
            .let { if (it.isEmpty() || it == "null") def else it }
    }

    /** The security picture and its context; it is shown to the user, who types what it says. */
    fun captcha(): Pair<String, String> {
        val p = oim("GET", "captcha/generate", null)
        return p.str("captchaContext") to p.str("encodedCaptcha")
    }

    private fun refresh(): Boolean = try {
        val rt = s.get("rt")
        if (rt.isEmpty()) false else {
            val p = oim("POST", "generateAccessToken", null, mapOf("refreshToken" to rt))
            val t = p.optJSONObject("tokenDetails") ?: p
            t.str("refreshToken").let { if (it.isNotEmpty()) save("rt", it) }
            t.str("accessToken").let { if (it.isNotEmpty()) save("at", it); it.isNotEmpty() }
        }
    } catch (e: Exception) { false }

    // ---------------------------------------------------------------- MOIM: the figures

    /** The known addresses are tried in order; the one that answers is kept. */
    private fun moimCall(method: String, path: String, body: JSONObject?): Resp {
        val cached = s.get("mb").takeIf { it in MOIMS }
        val tried = StringBuilder()
        var last: Resp? = null
        for (b in listOfNotNull(cached) + MOIMS.filter { it != cached }) {
            val r = try { http(method, b + path, body, mapOf("Authorization" to "Bearer " + s.get("at"))) } catch (e: UnknownHostException) {
                tried.append("\n- ").append(b).append(tr(" (no host)", " (host yok)"))
                continue
            }
            last = r
            if (r.code == 404 || r.code == 405) { tried.append("\n- ").append(b).append(" (").append(r.code).append(")"); continue }
            if (b != cached) save("mb", b)
            return r
        }
        // no name could be found at all: that is a phone without a connection, not a wrong address
        if (last == null) throw Err(tr("No connection", "Bağlantı yok"), 0)
        throw Err(tr("No data address found: ", "Veri adresi bulunamadı: ") + path + tried + "\n" + snip(last.text), 404)
    }

    private fun moim(method: String, path: String, body: JSONObject? = null): JSONObject {
        var r = moimCall(method, path, body)
        if (r.code == 401 || r.code == 403) {
            refresh()
            if (runCatching { moimLogin() }.isSuccess) r = moimCall(method, path, body)
        }
        if (r.code == 401 || r.code == 403) throw Err(tr("The session has ended", "Oturum süresi doldu") + "\nHTTP " + r.code + " " + path + "\n" + snip(r.text), 401)
        if (r.code !in 200..299) throw Err(tr("Server error", "Sunucu hatası") + "\nHTTP " + r.code + " " + path + "\n" + snip(r.text), r.code)
        val j = obj(r.text)
        val res = j.optJSONObject("result")
        if (res != null && res.optString("status", "SUCCESS") != "SUCCESS") throw Err(bodyMsg(j, tr("The request was refused", "İstek reddedildi")) + "\n" + path, 200)
        return j.optJSONObject("body")?.optJSONObject("data") ?: JSONObject()
    }

    /** The bill and the usage; _t says whether the line is paid afterwards ("post") or in advance ("pre"). */
    fun usage(): JSONObject {
        try {
            val d = moim("GET", "dashboard/getpostpaid")
            if (d.has("data") || d.has("amount") || d.has("result")) return d.put("_t", "post")
        } catch (e: Err) { if (e.code == 401) throw e }
        val d = moim("GET", "dashboard/getprepaid").put("_t", "pre")
        try { d.put("_bal", moim("GET", "users/balanceUsage").str("moneyCredit")) } catch (e: Err) { if (e.code == 401) throw e }
        return d
    }

    fun commitment() = moim("GET", "dashboard/getCommitmentForDashboard")
    /** The standing payment order (postpaidOrderList). */
    fun autopay() = moim("GET", "pgw/paymentOrder")
    fun campaigns() = moim("GET", "cbox/getCampaigns")

    /** The lines of a bill (invoiceDetailList). The periods are tried in order, each in the ways the server writes one; null asks without a period. */
    fun invoice(periods: List<String?>): JSONObject {
        var last: Err? = null
        for (per in periods) {
            val y = per?.take(4)
            val m = per?.drop(4)
            val forms = if (per == null) listOf(null) else listOf(per, "$m%2F$y", "$m$y", "$y-$m", per + "01")
            forms.forEachIndexed { f, form ->
                for (page in if (f == 0) listOf("0", "1") else listOf("0")) try {
                    val d = moim("GET", "users/invoice?" + (if (form == null) "" else "period=$form&") + "currPage=" + page)
                    if ((d.optJSONArray("invoiceDetailList")?.length() ?: 0) > 0) return d
                } catch (e: Err) { if (e.code == 401) throw e; last = e }
            }
        }
        throw last ?: Err(tr("No bill lines for this period", "Bu dönem için fatura kalemi bulunamadı"), 0)
    }

    /** Takes a free Sil Süpür gift the user chose; anything that could cost money is refused here again. */
    fun activate(c: JSONObject, second: Boolean): Boolean {
        if (!isSilSupur(c)) throw Err(tr("This is not a free Sil Süpür gift, it was not taken", "Bu bir Sil Süpür hakkı değil, tanımlanmadı"), 0)
        val b = JSONObject().put("campaignDetailId", c.optString("campaignDetailId")).put("offerCode", c.optString("offerCode"))
            .put("priority", c.optInt("priority")).put("transactionId", c.optString("transactionId")).put("afterOvit", "")
        return moim("POST", if (second) "cbox/sendSecondFeaturedCampaignActivation" else "cbox/sendFeaturedCampaignActivation", b).optBoolean("result", false)
    }

    companion object {
        private const val OIM = "https://onlineislemler.turktelekom.com.tr/oim/"
        private val MOIMS = listOf(
            "https://mobilaveaoim.avea.com.tr/pars/moim/api/v1/mobil/",
            "https://onlineislemler.turktelekom.com.tr/pars/moim/api/v1/mobil/",
            "https://onlineislemler.turktelekom.com.tr/moim/api/v1/mobil/",
            "https://onlineislemler.turktelekom.com.tr/oim/moim/api/v1/mobil/",
            "https://onlineislemler.turktelekom.com.tr/mobil/moim/api/v1/mobil/",
            "https://moim.turktelekom.com.tr/moim/api/v1/mobil/",
            "https://mobil.turktelekom.com.tr/moim/api/v1/mobil/",
        )
        // the service answers only to the headers of the operator's own app
        private const val APP_VER = "11.3.1"
        private val UA = "AVEA/438/3 Android/" + Build.VERSION.RELEASE + " " + Build.BRAND + "/" + Build.MODEL.replace(Regex("\\s"), "") + " release"
        private val LINKS = ConcurrentHashMap<String, String>()
        private val COOKIES = CookieManager()

        /** Signing out: nothing of the old session is sent again. */
        fun forget() { LINKS.clear(); COOKIES.cookieStore.removeAll() }
    }
}

/**
 * Only the real, free Sil Süpür gift: whatever has a price, "TL" in its name, or is an offer is left out, so the app never starts a purchase.
 */
internal fun isSilSupur(o: JSONObject?): Boolean {
    if (o == null) return false
    val tr = Locale.forLanguageTag("tr")
    val t = (o.optString("title") + " " + o.optString("campaignName") + " " + o.optString("upperTitle")).lowercase(tr)
    if ("sil süpür" !in t && "silsüpür" !in t && "sil supur" !in t) return false
    if (Regex("\\d+\\s*(tl|₺)").containsMatchIn(t) || "₺" in t || "yerine" in t || "avantaj" in t) return false
    val price = o.str("price").trim()
    if (price.isNotEmpty() && !price.matches(Regex("0+([.,]0+)?"))) return false
    if (o.str("priceDescription").isNotBlank()) return false
    val n = o.optJSONObject("subCampaignTypes")?.optString("name").orEmpty().lowercase(tr)
    if (listOf("avantaj", "monetization", "dijital", "fırsat", "lira", "paket").any { it in n }) return false
    // the distance-selling form belongs to paid products
    return (o.optJSONObject("mesafeliParameters")?.length() ?: 0) == 0
}

internal fun giftTitle(o: JSONObject): String =
    listOf("title", "campaignName", "offer", "description").firstNotNullOfOrNull { k -> o.str(k).ifEmpty { null } } ?: tr("Gift", "Hediye")

/** Both lists of gifts; the second one has its own address for taking a gift. */
internal fun gifts(cp: JSONObject?): List<Pair<JSONObject, Boolean>> = listOf("featuredCampaignList", "silSupurExtraList").flatMapIndexed { li, key ->
    val a: JSONArray = cp?.optJSONArray(key) ?: JSONArray()
    (0 until a.length()).mapNotNull { a.optJSONObject(it) }.filter { isSilSupur(it) }.map { it to (li == 1) }
}
