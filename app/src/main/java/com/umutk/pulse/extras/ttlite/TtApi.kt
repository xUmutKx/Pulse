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
            keepRaw(method, path, r.code, r.text)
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
    /** The gifts. When there is none the session is opened anew once and asked again: the gift of a new week may be missing in an old session. */
    fun campaigns(): JSONObject {
        val d = moim("GET", "cbox/getCampaigns")
        if (gifts(d).isNotEmpty()) return d
        return runCatching { moimLogin(); moim("GET", "cbox/getCampaigns") }.getOrDefault(d)
    }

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

    /** What taking a gift came to: done, refused, or the server asks the user to approve it first. */
    class Act(val ok: Boolean, val msg: String, val ask: TtApproval? = null)

    /**
     * Takes a free Sil Süpür gift the user chose; anything that could cost money is refused here again.
     * [ok] carries the user's own approval (and the SMS code when one was asked), only after he saw the approval and pressed it.
     */
    fun activate(c: JSONObject, second: Boolean, ok: TtApproval? = null, code: String = ""): Act {
        if (!isSilSupur(c, second)) throw Err(tr("This is not a free Sil Süpür gift, it was not taken", "Bu bir Sil Süpür hakkı değil, tanımlanmadı"), 0)
        val b = JSONObject().put("campaignDetailId", c.optString("campaignDetailId")).put("offerCode", c.optString("offerCode"))
            .put("priority", c.optInt("priority")).put("transactionId", c.optString("transactionId")).put("afterOvit", "")
        val path = if (second) "cbox/sendSecondFeaturedCampaignActivation" else "cbox/sendFeaturedCampaignActivation"
        if (ok == null) {
            // the gift itself says that it wants an approval: it is shown first, nothing is sent
            approvalOf(c, JSONObject())?.let { return Act(false, "", it) }
        } else ok.fill(b, code)
        val d = try { moim("POST", ok?.path?.takeIf { it.isNotEmpty() } ?: path, b) } catch (e: Err) {
            // the new approval step answers a first request with a refusal that names it
            if (ok == null && e.code == 200 && approvalWords(e.message.orEmpty())) return Act(false, "", TtApproval(e.message.orEmpty().substringBefore('\n'), otpWords(e.message.orEmpty()), "", JSONObject()))
            throw e
        }
        if (ok == null) approvalOf(d, d)?.let { return Act(false, "", it) }
        val done = d.optBoolean("result", false) || d.optBoolean("success", false) || d.optBoolean("activated", false)
        return Act(done, if (done) tr("The gift is yours", "Hediye tanımlandı") else textOf(d).ifEmpty { tr("It did not work", "Olmadı") })
    }

    /**
     * Read only: the parts of the operator's games (the step game, the point games) and the points, from the addresses its app uses.
     * Only GET is sent, only to the data address that already answered; an address that does not exist is not asked again that day.
     */
    fun games(): JSONObject {
        val out = JSONObject()
        val day = (System.currentTimeMillis() / 86_400_000L).toString()
        val miss = s.get("gmiss").split(',').filter { it.isNotEmpty() }.let { if (s.get("gday") == day) it.toMutableSet() else mutableSetOf<String>() }
        val base = s.get("mb").takeIf { it in MOIMS } ?: return out
        for (p in GAMES) {
            if (p in miss) continue
            val r = try { http("GET", base + p, null, mapOf("Authorization" to "Bearer " + s.get("at"))) } catch (e: Exception) { if (e is UnknownHostException) break; continue }
            keepRaw("GET", p, r.code, r.text)
            val j = obj(r.text)
            val st = j.optJSONObject("result")?.optString("status", "SUCCESS") ?: "SUCCESS"
            if (r.code in 200..299 && st == "SUCCESS" && r.text.isNotBlank()) out.put(p, j.optJSONObject("body")?.optJSONObject("data") ?: j)
            else if (r.code == 404 || r.code == 405) miss.add(p)
        }
        save("gmiss", miss.joinToString(","))
        save("gday", day)
        return out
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

        /** The places of the operator's app for its games and points (Kazandıran Adımlar, Dijital Puan, the point games); only read. */
        private val GAMES = listOf(
            "gamification/getGameList", "gamification/getUserPoint", "gamification/getDashboard",
            "game/getGameList", "game/getUserGameInfo", "games/getGames",
            "stepGame/getStepGameInfo", "stepCounter/getInfo", "kazandiranAdimlar/getInfo",
            "digitalPoint/getPoint", "loyalty/getPoint", "cbox/getGames",
        )

        /** The last answer of each address, for the raw data copy; tokens are blanked, sign-in answers are not kept. */
        val RAW = java.util.concurrent.ConcurrentHashMap<String, String>()
        private val SECRETS = Regex("\"(accessToken|refreshToken|userToken|token|firebaseToken|deviceId|msisdn|tckn|tcKimlikNo)\"\\s*:\\s*\"[^\"]*\"", RegexOption.IGNORE_CASE)
        private fun keepRaw(method: String, path: String, code: Int, text: String) {
            val p = path.substringBefore('?')
            if ("login" in p || "auth" in p || "otp" in p) return
            RAW[p] = method + " " + code + "\n" + text.replace(SECRETS) { m -> m.value.substringBefore(':') + ":\"…\"" }.take(40_000)
        }

        /** Signing out: nothing of the old session is sent again. */
        fun forget() { LINKS.clear(); COOKIES.cookieStore.removeAll(); RAW.clear() }
    }
}

private val TR = Locale.forLanguageTag("tr")
private val SUM = Regex("[1-9]\\d*([.,]\\d+)?\\s*(tl|₺)(?![a-zçğıöşü])")
private val ZERO = Regex("0+([.,]0+)?")
private fun String.bare() = lowercase(TR).replace('ü', 'u').replace('ı', 'i').filter { it in 'a'..'z' }

/**
 * Only a free Sil Süpür gift: it is on the list the server keeps for them ([extra]), or says so in its name, its words or its kind.
 * Whatever has a price anywhere is left out, so the app never starts a purchase.
 */
internal fun isSilSupur(o: JSONObject?, extra: Boolean): Boolean {
    if (o == null) return false
    val kind = o.optJSONObject("subCampaignTypes")?.optString("name").orEmpty().lowercase(TR)
    val all = listOf("title", "campaignName", "upperTitle", "subTitle", "offer", "description", "campaignType").joinToString(" ") { o.str(it) } + " " + kind
    if (!extra && "silsupur" !in all.bare()) return false
    var name = listOf("title", "campaignName", "upperTitle", "offer").joinToString(" ") { o.str(it) }.lowercase(TR)
    // a gift that is not called Sil Süpür has its words looked through for a price as well
    if ("silsupur" !in name.bare()) name += " " + o.str("description").lowercase(TR)
    if (SUM.containsMatchIn(name) || "₺" in name || "yerine" in name) return false
    if (listOf("price", "priceDescription").any { k -> o.str(k).any { it in '1'..'9' } } || "monetization" in kind) return false
    // the distance-selling form: a sum in it is a paid product; a form with no sum is the new approval of a free gift, shown to the user before it is sent
    val form = o.optJSONObject("mesafeliParameters") ?: return true
    return form.keys().asSequence().none { k -> formSum(k, form.str(k)) }
}

private val MONEYKEY = Regex("price|amount|fee|ucret|ücret|tutar|bedel|total|cost", RegexOption.IGNORE_CASE)
private val NUM = Regex("[1-9]\\d*([.,]\\d+)?|0[.,]0*[1-9]\\d*")
/** A field of the distance-selling form that names a sum above nothing. */
internal fun formSum(k: String, v0: String): Boolean {
    val v = v0.lowercase(TR)
    return SUM.containsMatchIn(v) || "₺" in v || (MONEYKEY.containsMatchIn(k) && NUM.containsMatchIn(v))
}

/** True when an offer has a price, a paid kind or a sum in its form: it is only ever shown, never taken. */
internal fun priced(o: JSONObject): Boolean {
    val kind = o.optJSONObject("subCampaignTypes")?.optString("name").orEmpty().lowercase(TR)
    val words = listOf("title", "campaignName", "upperTitle", "subTitle", "offer", "description").joinToString(" ") { o.str(it) }.lowercase(TR)
    if (SUM.containsMatchIn(words) || "₺" in words || "yerine" in words || "monetization" in kind) return true
    if (listOf("price", "priceDescription", "amount", "fee").any { k -> o.str(k).any { it in '1'..'9' } }) return true
    val form = o.optJSONObject("mesafeliParameters") ?: return false
    return form.keys().asSequence().any { k -> formSum(k, form.str(k)) }
}

internal fun giftTitle(o: JSONObject): String =
    listOf("title", "campaignName", "offer", "description").firstNotNullOfOrNull { k -> o.str(k).ifEmpty { null } } ?: tr("Gift", "Hediye")

private const val EXTRA = "silSupurExtraList"
private fun offers(cp: JSONObject?, key: String): List<JSONObject> { val a: JSONArray = cp?.optJSONArray(key) ?: JSONArray(); return (0 until a.length()).mapNotNull { a.optJSONObject(it) } }

/** Both lists of gifts; the second one has its own address for taking a gift. */
internal fun gifts(cp: JSONObject?): List<Pair<JSONObject, Boolean>> = listOf("featuredCampaignList", EXTRA).flatMap { key -> offers(cp, key).filter { isSilSupur(it, key == EXTRA) }.map { it to (key == EXTRA) } }

/** How many offers came that are no free gift. */
internal fun others(cp: JSONObject?): Int = offers(cp, "featuredCampaignList").size + offers(cp, EXTRA).size - gifts(cp).size
