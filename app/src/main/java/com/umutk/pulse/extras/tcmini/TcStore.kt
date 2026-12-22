package com.umutk.pulse.extras.tcmini

import android.content.Context
import com.umutk.pulse.extras.ttlite.Vault
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Everything here says something about a person, so all of it is in the [Vault] (Android Keystore). A password is kept only when the user
 * switches "Stay signed in" on, and is given back only to the sign-in page of the portal. */
internal class TcStore(c: Context) {
    private val v = Vault(c, "tcmini_account")
    private val p = c.applicationContext.getSharedPreferences("tcmini", Context.MODE_PRIVATE)

    /** Only a setting: the sections of the first page start open. */
    var open: Boolean
        get() = p.getBoolean("open", false)
        set(x) { p.edit().putBoolean("open", x).apply() }

    /** "Stay signed in": the portal ends its sessions after minutes, so the sign-in page is filled in from the [Vault]. */
    var stay: Boolean
        get() = p.getBoolean("stay", false)
        set(x) { p.edit().putBoolean("stay", x).apply(); if (!x) { v.put("logins", ""); v.put("lastTc", "") } }

    /** The number and the password for the account in use; for the portal alone, the ones used last. */
    fun login(): Pair<String, String>? {
        if (!stay) return null
        val l = list("logins")
        val o = l.firstOrNull { it.str("tc") == tc } ?: (if (tc.isEmpty()) l.firstOrNull { it.str("tc") == v.get("lastTc") } else null) ?: return null
        return o.str("tc") to o.str("p")
    }
    fun keepLogin(id: String, pass: String) {
        if (!stay || id.isBlank() || pass.isBlank()) return
        put("logins", list("logins").filter { it.str("tc") != id } + JSONObject().put("tc", id).put("p", pass)); v.put("lastTc", id)
    }
    fun dropLogin(id: String) = put("logins", list("logins").filter { it.str("tc") != id })

    /** The portal's cookies: they end with the process, so they are kept here while its session is open. */
    var cookies by Kept("ck")

    // GSB (dormitories)
    var token by Kept("t")
    var name by Kept("n")
    var tc by Kept("tc")
    /** "1" while the portal's session is open. */
    var portal by Kept("ed")
    // the museum card
    var museum by Kept("mkT")
    var museumId by Kept("mkPid")
    // e-Nabız
    var health by Kept("enT")
    var healthId by Kept("enPid")

    /** A made-up number for the services that ask for the device's: not the phone's own. */
    val device: String get() = v.get("dev").ifEmpty { UUID.randomUUID().toString().replace("-", "").take(16).also { v.put("dev", it) } }

    private inner class Kept(val key: String) {
        operator fun getValue(o: Any?, q: kotlin.reflect.KProperty<*>): String = v.get(key)
        operator fun setValue(o: Any?, q: kotlin.reflect.KProperty<*>, x: String) = v.put(key, x)
    }

    private fun list(k: String): List<JSONObject> = runCatching { JSONArray(v.get(k).ifEmpty { "[]" }).objects() }.getOrDefault(emptyList())
    private fun put(k: String, l: List<JSONObject>) = v.put(k, JSONArray(l).toString())

    /** The GSB session is there and not over. */
    val signedIn: Boolean get() {
        val t = token
        if (t.isEmpty()) return false
        val exp = jwt(t, "exp").toDoubleOrNull()?.toLong() ?: 0L
        return exp == 0L || exp > System.currentTimeMillis() / 1000 + 30
    }

    // ---------------------------------------------------------------- several GSB accounts

    val accounts: List<JSONObject> get() = list("accs")

    fun saveAccount() {
        if (token.isEmpty()) return
        put("accs", accounts.filter { it.str("tc") != tc } + JSONObject().put("t", token).put("n", name).put("tc", tc))
    }

    fun useAccount(o: JSONObject) { saveAccount(); token = o.str("t"); name = o.str("n"); tc = o.str("tc"); portal = "" }
    fun dropAccount(id: String) { put("accs", accounts.filter { it.str("tc") != id }); dropLogin(id) }
    fun signOut() { token = ""; name = ""; tc = "" }

    // ---------------------------------------------------------------- searches and services used

    var searches: List<String>
        get() = list("hist").map { it.str("q") }.filter { it.isNotEmpty() }
        set(x) = put("hist", x.take(12).map { JSONObject().put("q", it) })

    fun searched(q: String) { searches = listOf(q) + searches.filter { it != q } }

    /** Counts a page of the portal the user opened, so the ones used most are at hand. */
    fun opened(title: String, url: String) {
        if (!url.startsWith("https://www.turkiye.gov.tr/")) return
        val path = android.net.Uri.parse(url).path ?: return
        if (path.length < 4 || Regex("(?i)/(arama|giris|cikis|mesaj|kurumlar|hizmetler|belediyeler|firmalar|universiteler|404).*").matches(path)) return
        val t = title.substringBefore(" | ").replace("Devletin Kısayolu", "").trim()
        if (t.length < 3 || "404" in t || "bulunamad" in t.lowercase(TR)) return
        val u = "https://www.turkiye.gov.tr$path"
        val old = list("svc")
        val n = (old.firstOrNull { it.str("u") == u }?.optInt("c") ?: 0) + 1
        put("svc", listOf(JSONObject().put("t", t).put("u", u).put("c", n).put("l", System.currentTimeMillis())) + old.filter { it.str("u") != u }.take(40))
    }

    fun services(n: Int): List<Pair<String, String>> = list("svc").sortedWith(compareByDescending<JSONObject> { it.optInt("c") }.thenByDescending { it.optLong("l") }).take(n).map { it.str("t") to it.str("u") }
    fun forgetUse() { v.put("hist", ""); v.put("svc", "") }
}
