package com.umutk.pulse.extras.ttlite

import android.content.Context
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

/** Settings in plain preferences; everything of the account in the [Vault]. */
internal class TtStore(c: Context) {
    private val p = c.applicationContext.getSharedPreferences("ttlite", Context.MODE_PRIVATE)
    private val v = Vault(c, "ttlite_account")

    fun get(k: String): String = if (k in SECRET) v.get(k) else p.getString(k, "") ?: ""
    fun put(k: String, x: String) { if (k in SECRET) v.put(k, x) else p.edit().putString(k, x).apply() }
    /** Writes only while the session [gen] is still the one signed in: a check that ends after signing out leaves nothing behind. */
    fun putIn(gen: Int, k: String, x: String) { if (gen == GEN.get()) put(k, x) }
    val gen: Int get() = GEN.get()

    fun int(k: String, d: Int) = p.getInt(k, d)
    fun putInt(k: String, x: Int) { p.edit().putInt(k, x).apply() }
    fun flag(k: String, d: Boolean) = p.getBoolean(k, d)
    fun setFlag(k: String, x: Boolean) { p.edit().putBoolean(k, x).apply() }

    fun remove(k: String) { p.edit().remove(k).apply() }

    fun deviceId(): String = get("dev").ifEmpty { UUID.randomUUID().toString().also { put("dev", it) } }
    fun loggedIn() = get("rt").isNotEmpty()

    /** The widgets' and the app's own settings stay. */
    fun logout() {
        GEN.incrementAndGet()
        for (k in SECRET) if (k != "dev") v.put(k, "")
        val e = p.edit()
        for (k in p.all.keys) if (!KEEP.matches(k)) e.remove(k)
        e.apply()
    }

    private companion object {
        val GEN = AtomicInteger()
        val SECRET = setOf("at", "rt", "ut", "dev", "msisdn", "name", "snap", "snapC", "snapA")
        val KEEP = Regex("w\\d+_.*|th_.*|notif|nthr|nss|porder|layout|nask")
    }
}
