package com.umutk.pulse.extras.maps

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.umutk.pulse.extras.ytx.SecureStore
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Kentkart: the person's own Kentkart account, one per city (each city is a region of its own, with its own account), signed in the way
 * m.kentkart.com does it (a phone number or e-mail and the account's PIN, or a code sent by SMS). Only the tokens are kept, encrypted on the
 * phone (never the PIN); the registered cards and their balances are read with them, and read again in the background.
 * Read only: Pulse never loads money, moves a card or changes the account.
 */
object Kentkart {
    private const val AUTH = "https://auth.kentkart.com/rl1"
    private const val SVC = "https://service.kentkart.com/rl1"
    // the web client m.kentkart.com itself uses (its bundled config)
    private const val CID = "rH7S2"
    private const val CSEC = "Om121T12fSv1j66kp9Un5vE9IMkJ3639"
    private const val VER = "Web_1.12.0_1.0_CHROME_kentkart.web.mkentkart"

    class City(val region: String, val name: String)
    /** cities whose region number is known for sure; the rest come from Kentkart's own list */
    private val known = listOf(City("004", "Kocaeli"), City("026", "Antalya"), City("028", "Gaziantep"))

    class Account(val region: String, val city: String, val login: String)
    class KCard(val alias: String, val name: String, val balance: Double?, val region: String, val city: String, val note: String = "")

    private fun store(c: Context) = SecureStore(c, "kentkart")
    private fun sp(c: Context) = c.getSharedPreferences("maps", Context.MODE_PRIVATE)
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun q(region: String) = "region=${enc(region)}&authType=4&lang=tr&version=${enc(VER)}"

    private fun http(url: String, body: JSONObject? = null, token: String? = null): JSONObject {
        val h = URL(url).openConnection() as HttpURLConnection
        try {
            h.connectTimeout = 15000; h.readTimeout = 20000
            h.setRequestProperty("Accept", "application/json, text/plain, */*")
            h.setRequestProperty("Accept-Language", "tr-TR,tr;q=0.9")
            h.setRequestProperty("Referer", "https://m.kentkart.com/")
            h.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36")
            if (token != null) h.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                h.requestMethod = "POST"; h.doOutput = true
                h.setRequestProperty("Content-Type", "application/json")
                h.outputStream.use { it.write(body.toString().toByteArray()) }
            }
            val s = (if (h.responseCode in 200..299) h.inputStream else h.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            return runCatching { JSONObject(s) }.getOrElse { JSONObject().put("result", JSONObject().put("code", -1).put("message", "HTTP ${h.responseCode}")) }
        } finally { h.disconnect() }
    }
    private fun ok(o: JSONObject) = o.optJSONObject("result")?.optString("code") == "0"
    private fun err(o: JSONObject) = o.optJSONObject("result")?.let { it.optString("message").ifBlank { it.optString("extraErrorMessage") }.ifBlank { "code " + it.optString("code") } } ?: "?"

    /** Kentkart's cities: read from its own list where it answers, else the ones known for sure */
    suspend fun cities(c: Context): List<City> = withContext(Dispatchers.IO) {
        sp(c).getString("kk_cities", null)?.let { s -> runCatching { parseCities(JSONArray(s)) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return@withContext it } }
        val got = runCatching { http("$SVC/api/v2.0/city?authType=4&lang=tr") }.getOrNull()
        val out = ArrayList<City>()
        fun walk(v: Any?) {
            when (v) {
                is JSONArray -> for (i in 0 until v.length()) walk(v.opt(i))
                is JSONObject -> {
                    val r = listOf("region", "regionId", "regionCode", "id").firstNotNullOfOrNull { k -> v.optString(k).takeIf { it.matches(Regex("\\d{1,4}")) } }
                    val n = listOf("name", "cityName", "city", "description", "title").firstNotNullOfOrNull { k -> v.optString(k).takeIf { it.isNotBlank() && !it.matches(Regex("\\d+")) } }
                    if (r != null && n != null) out += City(r.padStart(3, '0'), n) else v.keys().forEach { walk(v.opt(it)) }
                }
            }
        }
        walk(got)
        val l = (out + known).distinctBy { it.region }.sortedBy { it.name.lowercase(java.util.Locale("tr", "TR")) }
        if (out.isNotEmpty()) sp(c).edit().putString("kk_cities", JSONArray().also { a -> l.forEach { a.put(JSONObject().put("r", it.region).put("n", it.name)) } }.toString()).apply()
        l
    }
    private fun parseCities(a: JSONArray) = (0 until a.length()).map { a.getJSONObject(it) }.map { City(it.getString("r"), it.getString("n")) }

    private fun who(login: String): JSONObject {
        val t = login.trim()
        if (t.contains('@')) return JSONObject().put("loginType", "email").put("email", t).put("countryCode", "tr")
        var d = t.filter { it.isDigit() }
        if (d.length == 12 && d.startsWith("90")) d = d.drop(2)
        if (d.length == 11 && d.startsWith("0")) d = d.drop(1)
        return JSONObject().put("loginType", "phone").put("phoneNumber", d).put("countryCode", "tr")
    }

    /** sends the one-time code by SMS (or e-mail); the answer is the reference to sign in with, or the error */
    suspend fun sendCode(city: City, login: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val b = who(login).put("clientId", CID).put("clientSecret", CSEC).put("responseType", "code").put("smsDigest", "")
            val o = http("$AUTH/oauth/otp?${q(city.region)}", b)
            if (!ok(o)) error(err(o))
            o.optString("refNo").ifBlank { error("no reference") }
        }
    }

    /** signs in with the PIN, or with the SMS code and its reference; keeps the tokens (never the PIN) */
    suspend fun signIn(c: Context, city: City, login: String, pin: String?, code: String? = null, ref: String? = null): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val b = who(login).put("clientId", CID).put("responseType", "code")
            if (!pin.isNullOrBlank()) b.put("pin", pin) else b.put("otpCode", code.orEmpty().trim()).put("refNo", ref.orEmpty())
            val a = http("$AUTH/oauth/authorize?${q(city.region)}", b)
            if (!ok(a)) error(err(a))
            val authCode = a.optString("code").ifBlank { error("no code") }
            val t = http("$AUTH/oauth/token?${q(city.region)}", JSONObject().put("clientId", CID).put("clientSecret", CSEC).put("code", authCode)
                .put("grantType", "authorizationCode").put("redirectUri", "m.kentkart.com"))
            if (!ok(t)) error(err(t))
            store(c).put("acc_${city.region}", JSONObject().put("city", city.name).put("login", login.trim()).put("at", t.optString("accessToken")).put("rt", t.optString("refreshToken")).toString())
            saveAccounts(c, accounts(c).filterNot { it.region == city.region } + Account(city.region, city.name, login.trim()))
            KentkartWorker.schedule(c)
        }
    }

    fun accounts(c: Context): List<Account> = runCatching {
        val a = JSONArray(sp(c).getString("kk_accounts", "[]"))
        (0 until a.length()).map { a.getJSONObject(it) }.map { Account(it.optString("r"), it.optString("c"), it.optString("l")) }
    }.getOrDefault(emptyList())
    private fun saveAccounts(c: Context, l: List<Account>) =
        sp(c).edit().putString("kk_accounts", JSONArray().also { j -> l.forEach { j.put(JSONObject().put("r", it.region).put("c", it.city).put("l", it.login)) } }.toString()).apply()

    fun signOut(c: Context, region: String) {
        store(c).put("acc_$region", null)
        val list = accounts(c).filterNot { it.region == region }
        saveAccounts(c, list)
        sp(c).edit().putString("kk_cards", JSONArray(cached(c).filterNot { it.region == region }.map { toJson(it) }).toString()).apply()
        if (list.isEmpty()) KentkartWorker.cancel(c)
    }

    private fun tokens(c: Context, region: String) = store(c).get("acc_$region")?.let { runCatching { JSONObject(it) }.getOrNull() }

    private fun refresh(c: Context, region: String): String? {
        val t = tokens(c, region) ?: return null
        val o = http("$AUTH/oauth/token?${q(region)}", JSONObject().put("clientId", CID).put("clientSecret", CSEC).put("refreshToken", t.optString("rt"))
            .put("grantType", "refreshToken").put("redirectUri", "m.kentkart.com"))
        if (!ok(o) || o.optString("accessToken").isBlank()) return null
        t.put("at", o.optString("accessToken")); if (o.optString("refreshToken").isNotBlank()) t.put("rt", o.optString("refreshToken"))
        store(c).put("acc_$region", t.toString())
        return o.optString("accessToken")
    }

    private fun again(acc: Account) = listOf(KCard("", tr("Sign in again", "Yeniden giriş yap"), null, acc.region, acc.city, "signin"))

    /** the account's registered cards with their balances; a lapsed session is renewed once */
    private fun cardsOf(c: Context, acc: Account): List<KCard> {
        var at = tokens(c, acc.region)?.optString("at") ?: return again(acc)
        fun get(tok: String) = http("$SVC/api/v3.0/favorite?${q(acc.region)}&token=${enc(tok)}", token = tok)
        var o = get(at)
        if (o.optJSONObject("result")?.optString("code") == "33") { at = refresh(c, acc.region) ?: return again(acc); o = get(at) }
        if (!ok(o)) error(err(o))
        val a = o.optJSONArray("cardlist") ?: JSONArray()
        return (0 until a.length()).map { a.getJSONObject(it) }.map { k ->
            KCard(k.optString("aliasNo"), k.optString("description").ifBlank { k.optString("aliasNo") }, k.optString("balance").replace(',', '.').toDoubleOrNull(), acc.region, acc.city,
                if (k.optString("blacklistStatus") == "1") tr("blocked", "kara listede") else if (k.optString("expiredStatus") == "1") tr("expired", "süresi dolmuş") else "")
        }
    }

    private fun toJson(k: KCard) = JSONObject().put("a", k.alias).put("n", k.name).put("b", k.balance ?: JSONObject.NULL).put("r", k.region).put("c", k.city).put("x", k.note)
    fun cached(c: Context): List<KCard> = runCatching {
        val a = JSONArray(sp(c).getString("kk_cards", "[]"))
        (0 until a.length()).map { a.getJSONObject(it) }.map { KCard(it.optString("a"), it.optString("n"), if (it.isNull("b")) null else it.optDouble("b"), it.optString("r"), it.optString("c"), it.optString("x")) }
    }.getOrDefault(emptyList())
    fun lastRead(c: Context) = sp(c).getLong("kk_time", 0L)

    /** reads every account again; keeps what it read, and warns once when a card falls under the low mark */
    suspend fun update(c: Context): Result<List<KCard>> = withContext(Dispatchers.IO) {
        runCatching {
            val before = cached(c).associateBy { it.region + "/" + it.alias }
            val all = accounts(c).flatMap { acc ->
                runCatching { cardsOf(c, acc) }.getOrElse { e -> before.values.filter { it.region == acc.region && it.alias.isNotBlank() }.ifEmpty { listOf(KCard("", e.message ?: "?", null, acc.region, acc.city, "error")) } }
            }
            sp(c).edit().putString("kk_cards", JSONArray(all.map { toJson(it) }).toString()).putLong("kk_time", System.currentTimeMillis()).apply()
            val low = lowMark(c)
            if (low > 0) all.filter { it.balance != null && it.balance < low && (before[it.region + "/" + it.alias]?.balance ?: Double.MAX_VALUE) >= low }.forEach { warn(c, it) }
            all
        }
    }

    fun lowMark(c: Context) = sp(c).getInt("kk_low", 20)
    fun setLowMark(c: Context, tl: Int) = sp(c).edit().putInt("kk_low", tl).apply()

    private fun warn(c: Context, k: KCard) {
        val nm = c.getSystemService(NotificationManager::class.java)
        if (android.os.Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel("maps_cards", tr("Transit cards", "Ulaşım kartları"), NotificationManager.IMPORTANCE_DEFAULT))
        val open = Intent().setClassName(c.packageName, "com.umutk.pulse.MapsActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val n = NotificationCompat.Builder(c, "maps_cards").setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(tr("${k.name}: balance is low", "${k.name}: bakiye azaldı"))
            .setContentText("%.2f ₺ · %s".format(k.balance ?: 0.0, k.city))
            .setContentIntent(PendingIntent.getActivity(c, 4720, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            .setAutoCancel(true).build()
        try { NotificationManagerCompat.from(c).notify(4720 + (k.alias.hashCode() and 0xfff), n) } catch (e: SecurityException) { }
    }
}

/** reads the Kentkart balances every three hours while an account is signed in */
class KentkartWorker(context: Context, p: WorkerParameters) : CoroutineWorker(context, p) {
    override suspend fun doWork(): Result {
        if (Kentkart.accounts(applicationContext).isEmpty()) return Result.success()
        return if (Kentkart.update(applicationContext).isSuccess) Result.success() else Result.retry()
    }
    companion object {
        private const val NAME = "pulse_kentkart_balance"
        fun schedule(c: Context) {
            val r = PeriodicWorkRequestBuilder<KentkartWorker>(3, java.util.concurrent.TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
            WorkManager.getInstance(c.applicationContext).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, r)
        }
        fun cancel(c: Context) = WorkManager.getInstance(c.applicationContext).cancelUniqueWork(NAME)
    }
}
