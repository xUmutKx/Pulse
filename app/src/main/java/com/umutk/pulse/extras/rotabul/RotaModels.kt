package com.umutk.pulse.extras.rotabul

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class Mode { FLIGHT, BUS, HOTEL }

data class Query(
    val mode: Mode,
    val from: String,
    val to: String,
    val fromName: String,
    val toName: String,
    val date: String,
    val ret: String = "",
    val adults: Int = 1,
    val maxStops: Int = 2,
    val smart: Boolean = true,
    val hostel: Boolean = false,
    val femaleDorm: Boolean = false,
    val gender: String = "E"
) {
    fun key() = "${mode.name}|$from|$to|$date|$ret|$adults|$hostel"
    /** What a search result belongs to: also the stops, which decide what is fetched. */
    fun searchKey() = key() + "|$maxStops|$smart|$femaleDorm"
    fun routeKey() = "${mode.name}|$from|$to"
    fun json(): JSONObject = JSONObject().apply {
        put("m", mode.name); put("f", from); put("t", to); put("fn", fromName); put("tn", toName)
        put("d", date); put("r", ret); put("a", adults); put("s", maxStops); put("sm", smart)
        put("h", hostel); put("fd", femaleDorm); put("g", gender)
    }
    fun label(): String = when (mode) {
        Mode.HOTEL -> "$toName · ${short(date)}–${short(ret)}"
        else -> "$fromName → $toName · ${short(date)}" + if (ret.isNotEmpty()) " ⇄ ${short(ret)}" else ""
    }
    companion object {
        fun of(o: JSONObject) = Query(
            Mode.valueOf(o.optString("m", "FLIGHT")), o.optString("f"), o.optString("t"),
            o.optString("fn"), o.optString("tn"), o.optString("d"), o.optString("r"),
            o.optInt("a", 1), o.optInt("s", 2), o.optBoolean("sm", true),
            o.optBoolean("h"), o.optBoolean("fd"), o.optString("g", "E")
        )
    }
}

data class Offer(
    val src: String,
    val srcName: String,
    val price: Double,
    val fee: Double = 0.0,
    val title: String = "",
    val sub: String = "",
    val dep: String = "",
    val arr: String = "",
    val stops: Int = -1,
    val dur: String = "",
    val url: String = "",
    val cached: Boolean = false,
    val fa: String = "", val ta: String = "",
    val dep2: String = "", val arr2: String = "", val dur2: String = "", val stops2: Int = -1,
    val bag: String = "", val raw: String = "",
    val lat: Double = 0.0, val lon: Double = 0.0, val img: String = ""
) {
    val total get() = price + fee
}

data class Passenger(
    val id: Long = System.currentTimeMillis(),
    val first: String = "", val last: String = "", val gender: String = "E",
    val birth: String = "", val nationality: String = "TR", val tc: String = "",
    val passport: String = "", val passportExp: String = "", val phone: String = "",
    val email: String = "", val student: Boolean = false, val miles: String = "",
    val bolbol: String = "", val isDefault: Boolean = false
) {
    fun json() = JSONObject().apply {
        put("id", id); put("f", first); put("l", last); put("g", gender); put("b", birth); put("n", nationality)
        put("tc", tc); put("p", passport); put("pe", passportExp); put("ph", phone); put("e", email)
        put("st", student); put("mi", miles); put("bb", bolbol); put("df", isDefault)
    }
    companion object {
        fun of(o: JSONObject) = Passenger(
            o.optLong("id"), o.optString("f"), o.optString("l"), o.optString("g", "E"), o.optString("b"),
            o.optString("n", "TR"), o.optString("tc"), o.optString("p"), o.optString("pe"), o.optString("ph"),
            o.optString("e"), o.optBoolean("st"), o.optString("mi"), o.optString("bb"), o.optBoolean("df")
        )
    }
}

data class Ticket(
    val id: Long = System.currentTimeMillis(),
    val kind: Mode = Mode.FLIGHT, val company: String = "", val pnr: String = "", val surname: String = "",
    val date: String = "", val time: String = "", val from: String = "", val to: String = "",
    val number: String = "", val seat: String = "", val note: String = "", val image: String = ""
) {
    fun json() = JSONObject().apply {
        put("id", id); put("k", kind.name); put("c", company); put("p", pnr); put("s", surname); put("d", date)
        put("t", time); put("f", from); put("to", to); put("n", number); put("se", seat); put("no", note); put("i", image)
    }
    companion object {
        fun of(o: JSONObject) = Ticket(
            o.optLong("id"), Mode.valueOf(o.optString("k", "FLIGHT")), o.optString("c"), o.optString("p"),
            o.optString("s"), o.optString("d"), o.optString("t"), o.optString("f"), o.optString("to"),
            o.optString("n"), o.optString("se"), o.optString("no"), o.optString("i")
        )
    }
}

data class Alarm(
    val id: Long = System.currentTimeMillis(), val q: Query, val target: Double, val last: Double,
    val rise: Boolean = true, val on: Boolean = true, val checked: Long = 0, val hist: List<Double> = emptyList()
) {
    fun json() = JSONObject().apply {
        put("id", id); put("q", q.json()); put("t", target); put("l", last); put("r", rise); put("o", on); put("c", checked)
        put("h", JSONArray().apply { hist.takeLast(30).forEach { put(it) } })
    }
    companion object {
        fun of(o: JSONObject): Alarm {
            val h = o.optJSONArray("h"); val l = ArrayList<Double>()
            if (h != null) for (i in 0 until h.length()) l.add(h.optDouble(i))
            return Alarm(o.optLong("id"), Query.of(o.getJSONObject("q")), o.optDouble("t"), o.optDouble("l"),
                o.optBoolean("r", true), o.optBoolean("o", true), o.optLong("c"), l)
        }
    }
}

data class Account(
    val id: String, val name: String, val url: String, val student: Boolean = false,
    val member: String = "", val codes: String = "", val note: String = ""
) {
    fun json() = JSONObject().apply { put("id", id); put("n", name); put("u", url); put("s", student); put("m", member); put("c", codes); put("no", note) }
    companion object {
        fun of(o: JSONObject) = Account(o.optString("id"), o.optString("n"), o.optString("u"), o.optBoolean("s"),
            o.optString("m"), o.optString("c"), o.optString("no"))
    }
}

data class Settings(
    val accent: Int = 0, val tpToken: String = "", val serpKey: String = "", val parallel: Int = 5, val timeout: Int = 14,
    val alarmHours: Int = 6, val mct: Int = 180, val detour: Double = 2.2, val overnight: Boolean = true,
    val anim: Boolean = true, val smartSrc: Boolean = true,
    val seat: Int = 0, val meal: Int = 0, val bag: Int = 0, val busSeat: Int = 0
) {
    /** Without the two API keys: those are in the vault. */
    fun json() = JSONObject().apply {
        put("ac", accent); put("pa", parallel); put("to", timeout); put("ah", alarmHours); put("mct", mct); put("de", detour); put("on", overnight)
        put("an", anim); put("ss", smartSrc); put("se", seat); put("me", meal); put("bg", bag); put("bs", busSeat)
    }
    companion object {
        fun of(o: JSONObject) = Settings(
            o.optInt("ac", 0), "", "", o.optInt("pa", 5).coerceIn(1, 8), o.optInt("to", 14).coerceIn(8, 40), o.optInt("ah", 6).coerceIn(1, 24), o.optInt("mct", 180), o.optDouble("de", 2.2),
            o.optBoolean("on", true), o.optBoolean("an", true), o.optBoolean("ss", true),
            o.optInt("se").coerceIn(0, 4), o.optInt("me").coerceIn(0, 5), o.optInt("bg").coerceIn(0, 3), o.optInt("bs").coerceIn(0, 5)
        )
    }
}

val DEFAULT_ACCOUNTS = listOf(
    Account("pgs", "Pegasus", "https://web.flypgs.com/"),
    Account("thy", "Türk Hava Yolları", "https://www.turkishairlines.com/tr-tr/"),
    Account("ajet", "AJet", "https://ajet.com/tr"),
    Account("sxs", "SunExpress", "https://www.sunexpress.com/tr-tr/"),
    Account("wizz", "Wizz Air", "https://wizzair.com/tr-tr"),
    Account("enuygun", "Enuygun", "https://www.enuygun.com/"),
    Account("obilet", "Obilet", "https://www.obilet.com/"),
    Account("booking", "Booking.com", "https://www.booking.com/"),
    Account("hostelworld", "Hostelworld", "https://www.hostelworld.com/"),
    Account("airbnb", "Airbnb", "https://www.airbnb.com.tr/")
)

/**
 * Everything Rota Bul keeps, on this phone only. The searches, alarms, fees and settings are plain (prefs "rotabul"); what names a person or opens an account
 * (passengers, tickets, site accounts and their codes, cards, API keys) is only ever written through [Vault] (prefs "rotabul_vault"). When the vault
 * cannot be used, those records stay in memory and nothing of them is written.
 */
object Store {
    private lateinit var sp: SharedPreferences
    private lateinit var vp: SharedPreferences
    private var ready = false
    val passengers = mutableStateListOf<Passenger>()
    val tickets = mutableStateListOf<Ticket>()
    val alarms = mutableStateListOf<Alarm>()
    val recents = mutableStateListOf<Query>()
    val favs = mutableStateListOf<Query>()
    val accounts = mutableStateListOf<Account>()
    val cards = mutableStateListOf<PayCard>()
    val sourceOn = mutableStateMapOf<String, Boolean>()
    val feeFix = mutableStateMapOf<String, Double>()
    val feePct = mutableStateMapOf<String, Double>()
    val history = LinkedHashMap<String, Double>()
    var settings by mutableStateOf(Settings())
    /** The private records could not be encrypted (no Keystore): they are not on the disk. */
    var vaultFailed by mutableStateOf(!Vault.supported)

    fun init(ctx: Context) {
        if (ready) return
        val app = ctx.applicationContext
        sp = app.getSharedPreferences("rotabul", Context.MODE_PRIVATE)
        vp = app.getSharedPreferences("rotabul_vault", Context.MODE_PRIVATE)
        secret("pax").forEachObj { passengers.add(Passenger.of(it)) }
        secret("tix").forEachObj { o -> runCatching { tickets.add(Ticket.of(o)) } }
        secret("cards").forEachObj { cards.add(PayCard.of(it)) }
        arr("alarm").forEachObj { o -> runCatching { alarms.add(Alarm.of(o)) } }
        arr("rec").forEachObj { o -> runCatching { recents.add(Query.of(o)) } }
        arr("fav").forEachObj { o -> runCatching { favs.add(Query.of(o)) } }
        val seen = HashSet<String>()
        secret("acc").forEachObj { val a = Account.of(it); accounts.add(a); seen.add(a.id) }
        DEFAULT_ACCOUNTS.forEach { if (it.id !in seen) accounts.add(it) }
        runCatching { settings = Settings.of(JSONObject(sp.getString("set", "{}") ?: "{}")) }
        secret("keys").optJSONObject(0)?.let { settings = settings.copy(tpToken = it.optString("tp"), serpKey = it.optString("sk")) }
        runCatching {
            val o = JSONObject(sp.getString("src", "{}") ?: "{}")
            o.keys().forEach { sourceOn[it] = o.getBoolean(it) }
            val f = JSONObject(sp.getString("fee", "{}") ?: "{}")
            f.keys().forEach { k -> val x = f.getJSONArray(k); feeFix[k] = x.optDouble(0); feePct[k] = x.optDouble(1) }
            val h = JSONObject(sp.getString("hist", "{}") ?: "{}")
            h.keys().forEach { history[it] = h.getDouble(it) }
        }
        ready = true
    }

    private fun arr(k: String): JSONArray = runCatching { JSONArray(sp.getString(k, "[]")) }.getOrDefault(JSONArray())
    private inline fun JSONArray.forEachObj(f: (JSONObject) -> Unit) { for (i in 0 until length()) optJSONObject(i)?.let(f) }
    private fun <T> list(l: List<T>, f: (T) -> JSONObject) = JSONArray().apply { l.forEach { put(f(it)) } }.toString()

    /** An encrypted list. One that cannot be opened (the key is gone) is put aside, not written over. */
    private fun secret(k: String): JSONArray {
        val blob = vp.getString(k, null) ?: return JSONArray()
        val open = Vault.dec(blob)
        if (open == null) { vp.edit().putString(k + "_unreadable", blob).remove(k).apply(); return JSONArray() }
        return runCatching { JSONArray(open) }.getOrDefault(JSONArray())
    }

    fun save() {
        if (!ready) return
        val today = LocalDate.now().toString()
        history.keys.filter { it.substringAfterLast('|') < today }.forEach { history.remove(it) }
        sp.edit()
            .putString("alarm", list(alarms) { it.json() })
            .putString("rec", list(recents) { it.json() })
            .putString("fav", list(favs) { it.json() })
            .putString("src", JSONObject().apply { sourceOn.forEach { (k, v) -> put(k, v) } }.toString())
            .putString("fee", JSONObject().apply {
                (feeFix.keys + feePct.keys).forEach { put(it, JSONArray().put(feeFix[it] ?: 0.0).put(feePct[it] ?: 0.0)) }
            }.toString())
            .putString("hist", JSONObject().apply { history.entries.toList().takeLast(3000).forEach { put(it.key, it.value) } }.toString())
            .apply()
    }

    private val main by lazy { android.os.Handler(android.os.Looper.getMainLooper()) }
    private val io by lazy { java.util.concurrent.Executors.newSingleThreadExecutor() }
    private var pending = false
    private val writeVault = Runnable {
        pending = false
        val all = mapOf(
            "pax" to list(passengers) { it.json() }, "tix" to list(tickets) { it.json() }, "acc" to list(accounts) { it.json() }, "cards" to list(cards) { it.json() },
            "keys" to JSONArray().put(JSONObject().put("tp", settings.tpToken).put("sk", settings.serpKey)).toString()
        )
        io.execute {
            // all or nothing: no record is ever written as plain text
            val sealed = all.mapValues { Vault.enc(it.value) }
            val ok = sealed.values.all { it != null }
            if (ok) vp.edit().apply { sealed.forEach { (k, v) -> putString(k, v) } }.apply()
            main.post { vaultFailed = !ok }
        }
    }

    /** Saves the private records, encrypted (a moment later, so typing a key does not encrypt every letter). */
    fun saveVault() {
        if (!ready) return
        pending = true
        main.removeCallbacks(writeVault); main.postDelayed(writeVault, 300)
    }

    /** What is still waiting is written now (the page is leaving the screen). */
    fun flush() { if (pending) { main.removeCallbacks(writeVault); writeVault.run() } }

    fun set(s: Settings) {
        val keys = s.tpToken != settings.tpToken || s.serpKey != settings.serpKey
        settings = s
        if (!ready) return
        sp.edit().putString("set", s.json().toString()).apply()
        if (keys) saveVault()
    }
    fun isOn(s: Source) = sourceOn[s.id] ?: s.defOn
    /** The fixed part is per person. */
    fun fee(id: String, price: Double, adults: Int) = (feeFix[id] ?: 0.0) * adults + price * (feePct[id] ?: 0.0) / 100.0
    fun addRecent(q: Query) {
        recents.removeAll { it.key() == q.key() }
        recents.add(0, q)
        while (recents.size > 12) recents.removeAt(recents.lastIndex)
        save()
    }
    fun record(mode: Mode, from: String, to: String, date: String, price: Double) {
        if (price <= 0) return
        val k = "${mode.name}|$from|$to|$date"
        val old = history[k]
        if (old == null || price < old) history[k] = price
    }
    /** The calendar shows one-way prices for one person: the total of a return trip or of several people is not one of them. */
    fun record(q: Query, price: Double) { if (q.mode == Mode.HOTEL || (q.ret.isEmpty() && q.adults == 1)) record(q.mode, q.from, q.to, q.date, price) }
    fun favKey(q: Query) = "${q.mode.name}|${q.from}|${q.to}|${q.hostel}"
    fun isFav(q: Query) = favs.any { favKey(it) == favKey(q) }
    fun toggleFav(q: Query) { if (isFav(q)) favs.removeAll { favKey(it) == favKey(q) } else favs.add(0, q); save() }
    fun defaultPax(): Passenger? = passengers.firstOrNull { it.isDefault } ?: passengers.firstOrNull()
}

private val TR = Locale("tr", "TR")
/** Dates in the language of the app. */
internal fun dateLocale(): Locale = if (tr("en", "tr") == "tr") TR else Locale.ENGLISH
fun parseDate(s: String): LocalDate? = runCatching { LocalDate.parse(s) }.getOrNull()
fun short(s: String): String = parseDate(s)?.format(DateTimeFormatter.ofPattern("d MMM", dateLocale())) ?: s
fun longDate(s: String): String = parseDate(s)?.format(DateTimeFormatter.ofPattern("d MMMM EEE", dateLocale())) ?: s
/** For the text sent to a Turkish search. */
fun longDateTr(s: String): String = parseDate(s)?.format(DateTimeFormatter.ofPattern("d MMMM EEE", TR)) ?: s
fun fmtDate(s: String, p: String): String = parseDate(s)?.format(DateTimeFormatter.ofPattern(p, Locale.US)) ?: s
fun money(v: Double): String {
    if (v <= 0) return "—"
    val n = Math.round(v)
    val s = String.format(Locale.US, "%,d", n).replace(',', '.')
    return "₺$s"
}
fun compact(v: Double): String {
    val k = tr("k", "b")
    return when {
        v >= 100000 -> "${(v / 1000).toInt()}$k"
        v >= 1000 -> String.format(Locale.US, "%.1f", v / 1000).removeSuffix(".0").replace('.', ',') + k
        else -> v.toInt().toString()
    }
}

val SEATS: List<String> get() = listOf(tr("Any", "Fark etmez"), tr("Window", "Cam kenarı"), tr("Aisle", "Koridor"), tr("Front row", "Ön sıra"), tr("Exit row", "Acil çıkış"))
val MEALS: List<String> get() = listOf(tr("Standard", "Standart"), tr("Vegetarian", "Vejetaryen"), "Vegan", tr("Halal", "Helal"), tr("Gluten free", "Glutensiz"), tr("No meal", "Yemek istemem"))
val BAGS: List<String> get() = listOf(tr("Cabin only", "Sadece kabin"), "15 kg", "20 kg", "23 kg")
val BUS_SEATS: List<String> get() = listOf(tr("Any", "Fark etmez"), tr("Single seat", "Tekli koltuk"), tr("Window", "Cam kenarı"), tr("Aisle", "Koridor"), tr("Empty next seat", "Yanı boş"), tr("Next to a woman", "Bayan yanı"))
fun bagText(b: String): String = when (b) { BAG_CABIN -> tr("Cabin", "Kabin"); BAG_INCLUDED -> tr("Baggage included", "Bagaj dahil"); else -> b }
fun modeName(m: Mode): String = when (m) { Mode.FLIGHT -> tr("Flight", "Uçak"); Mode.BUS -> tr("Bus", "Otobüs"); Mode.HOTEL -> tr("Hotel", "Otel") }
