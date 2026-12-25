package com.umutk.pulse.extras.keyboard

/*
 * Tools taken from WM Keyboard (https://github.com/wasi-master/wmkeyboard, MIT License, Copyright (c) 2026 Wasi Master):
 * the unit table of core/tools/UnitConvert.kt and the digit sets of core/script/Numerals.kt, with Pulse's own short names instead of WM's string resources.
 */

/** Units: "10 km to mi=" (or "in", "->") types "= 6.21 mi". */
object KbUnits {
    class U(val symbol: String, val factor: Double, val offset: Double = 0.0)
    private val cats: List<List<U>> = listOf(
        listOf(U("mm", 0.001), U("cm", 0.01), U("m", 1.0), U("km", 1000.0), U("in", 0.0254), U("ft", 0.3048), U("yd", 0.9144), U("mi", 1609.344), U("nmi", 1852.0)),
        listOf(U("mg", 1e-6), U("g", 0.001), U("kg", 1.0), U("t", 1000.0), U("oz", 0.028349523125), U("lb", 0.45359237), U("st", 6.35029318)),
        listOf(U("°c", 1.0, 273.15), U("c", 1.0, 273.15), U("°f", 5.0 / 9.0, 273.15 - 32 * 5.0 / 9.0), U("f", 5.0 / 9.0, 273.15 - 32 * 5.0 / 9.0), U("k", 1.0)),
        listOf(U("m²", 1.0), U("m2", 1.0), U("km²", 1e6), U("km2", 1e6), U("ha", 10_000.0), U("ac", 4046.8564224), U("ft²", 0.09290304), U("ft2", 0.09290304), U("dönüm", 1000.0)),
        listOf(U("ml", 0.001), U("l", 1.0), U("lt", 1.0), U("m³", 1000.0), U("m3", 1000.0), U("tsp", 0.00492892159375), U("tbsp", 0.01478676478125), U("floz", 0.0295735295625), U("cup", 0.2365882365), U("pt", 0.473176473), U("qt", 0.946352946), U("gal", 3.785411784)),
        listOf(U("m/s", 1.0), U("km/h", 1 / 3.6), U("kmh", 1 / 3.6), U("mph", 0.44704), U("kn", 1852.0 / 3600.0)),
        listOf(U("ms", 0.001), U("s", 1.0), U("sn", 1.0), U("min", 60.0), U("dk", 60.0), U("h", 3600.0), U("sa", 3600.0), U("d", 86_400.0), U("gün", 86_400.0), U("wk", 604_800.0), U("hafta", 604_800.0), U("yr", 31_556_952.0), U("yıl", 31_556_952.0)),
        listOf(U("bit", 0.125), U("b", 1.0), U("kb", 1e3), U("mb", 1e6), U("gb", 1e9), U("tb", 1e12), U("kib", 1024.0), U("mib", 1_048_576.0), U("gib", 1_073_741_824.0)),
    )
    private fun find(sym: String): Pair<Int, U>? { val s = sym.lowercase(); cats.forEachIndexed { i, c -> c.firstOrNull { it.symbol == s }?.let { return i to it } }; return null }

    /** The conversion at the end of [before] ("10 km to mi", "5 kg in lb", "30 c -> f"), as the text to type, or null. */
    fun tail(before: String): String? {
        val m = Regex("""([0-9]+(?:[.,][0-9]+)?)\s*([^\s0-9]+)\s*(?:to|in|->|>|=>|den|dan)\s*([^\s0-9]+)\s*$""", RegexOption.IGNORE_CASE).find(before) ?: return null
        val v = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val (ca, a) = find(m.groupValues[2]) ?: return null
        val (cb, b) = find(m.groupValues[3]) ?: return null
        if (ca != cb) return null
        val r = ((v * a.factor + a.offset) - b.offset) / b.factor
        return KbCalc.format(Math.round(r * 1e4) / 1e4) + " " + m.groupValues[3]
    }
}

/** Other digit sets for the digit keys (a setting; Latin by default). */
object KbNumerals {
    val SETS = listOf("latin" to "0123456789", "arabic" to "٠١٢٣٤٥٦٧٨٩", "persian" to "۰۱۲۳۴۵۶۷۸۹", "devanagari" to "०१२३४५६७८९", "bengali" to "০১২৩৪৫৬৭৮৯", "thai" to "๐๑๒๓๔๕๖๗๘๙")
    fun map(s: String, set: String): String {
        val digits = SETS.firstOrNull { it.first == set }?.second ?: return s
        if (set == "latin") return s
        return buildString { s.forEach { c -> if (c in '0'..'9') append(digits[c - '0']) else append(c) } }
    }
}

/** A one-time code read from a new notification, an SMS or a copy (when the setting is on): offered in the bar as a word for two minutes, a tap types it. */
object KbOtp {
    /** How long a code is offered. */ private const val GOOD = 240_000L
    @Volatile var code: String? = null
    @Volatile var at = 0L
    @Volatile var from = ""
    private val near = Regex("(?i)(code|kod|otp|doğrulama|dogrulama|verification|onay|şifre|sifre|password|pin|tek kullanımlık|giriş|login|güvenlik|security)")
    private val digits = Regex("""(?<![0-9])([0-9]{4,8})(?![0-9])""")

    /** The code in a message, or null: the same reading as Pulse Messages (a 123-456 code too), then any 4-8 digit number that is not a year. */
    fun extract(text: String): String? {
        if (!near.containsMatchIn(text)) return null
        return runCatching { com.umutk.pulse.extras.messages.MsgCore.otp(text) }.getOrNull()?.takeIf { it.length in 4..8 && it.all(Char::isDigit) }
            ?: digits.findAll(text).map { it.value }.firstOrNull { it.length in 4..8 && !(it.length == 4 && (it.startsWith("19") || it.startsWith("20"))) }
    }

    private val bareCode = Regex("""^[0-9]{3,4}[ -]?[0-9]{2,4}$|^[0-9]{4,8}$""")

    /**
     * A copy that is a one-time code (Messages' "Copy code", a bank app's copy button, the system's own code copy): its digits, or null. A copy of a code alone
     * (4 to 8 digits, or "123 456" / "123-456") counts; a longer copy only when its label or its text says it is a code. A 4-digit year (19xx, 20xx) alone is no code.
     */
    fun copied(text: String, label: String): String? {
        val t = text.trim()
        if (t.isEmpty() || t.length > 400) return null
        if (bareCode.matches(t)) {
            val d = t.filter(Char::isDigit)
            if (d.length !in 4..8) return null
            if (d.length == 4 && (d.startsWith("19") || d.startsWith("20")) && !near.containsMatchIn(label)) return null
            return d
        }
        return if (near.containsMatchIn(label) || (t.length <= 60 && near.containsMatchIn(t))) extract("$label $t")?.filter(Char::isDigit)?.takeIf { it.length in 4..8 } else null
    }

    fun onNotification(c: android.content.Context, pkg: String, text: String) {
        if (!KeyboardPrefs.otpCodes(c)) return
        val m = extract(text) ?: return
        take(m, System.currentTimeMillis(), pkg)
        // Pulse Messages and Pulse Keyboard can be two apps (or one of them inside Pulse): the code goes to the other one too
        for (p in KEYBOARDS) if (p != c.packageName) runCatching {
            c.sendBroadcast(android.content.Intent(ACTION).setPackage(p).putExtra("code", m).putExtra("at", at).putExtra("from", pkg), PERM)
        }
    }

    /** A code that came here or from the other Pulse app: the open keyboard's bar shows it at once. */
    fun take(m: String, time: Long, pkg: String) {
        if (m.length !in 4..8 || !m.all(Char::isDigit) || System.currentTimeMillis() - time > GOOD) return
        code = m; at = time; from = pkg
        listener?.let { l -> android.os.Handler(android.os.Looper.getMainLooper()).post { runCatching { l() } } }
    }

    const val ACTION = "com.umutk.pulse.action.OTP_CODE"
    const val PERM = "com.umutk.pulse.permission.SHARE_DATA"
    private val KEYBOARDS = listOf("com.umutk.pulse", "com.umutk.pulse.keyboard")

    /** The keyboard's ear for codes sent by the other Pulse app (only apps signed like Pulse can send it). */
    val receiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(c: android.content.Context, i: android.content.Intent) {
            if (i.action != ACTION || !KeyboardPrefs.otpCodes(c)) return
            take(i.getStringExtra("code").orEmpty(), i.getLongExtra("at", 0L), i.getStringExtra("from").orEmpty())
        }
    }

    /** Set by the open keyboard: called when a code comes in. */
    @Volatile var listener: (() -> Unit)? = null

    fun fresh(): String? = code?.takeIf { System.currentTimeMillis() - at < GOOD }

    /** The code just written into a box: the same SMS does not bring it back. */
    @Volatile private var used = ""; @Volatile private var usedAt = 0L
    fun wasUsed(m: String) = m == used && System.currentTimeMillis() - usedAt < GOOD
    fun spent() { used = code.orEmpty(); usedAt = System.currentTimeMillis(); code = null }

    @Volatile private var readUpTo = 0L
    /**
     * The newest SMS in the phone's inbox (the last two minutes) read by the keyboard itself, so the code comes to the bar on its own
     * whatever app receives the SMS and whether or not Pulse may read notifications. Needs the SMS permission; without it nothing happens.
     */
    fun fromInbox(c: android.content.Context): Boolean {
        if (!KeyboardPrefs.otpCodes(c)) return false
        if (androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.READ_SMS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return false
        val since = maxOf(System.currentTimeMillis() - GOOD, readUpTo)
        return runCatching {
            c.contentResolver.query(android.provider.Telephony.Sms.Inbox.CONTENT_URI, arrayOf("address", "body", "date"), "date > ?", arrayOf(since.toString()), "date DESC")?.use { cur ->
                var hit = false
                while (cur.moveToNext() && !hit) {
                    val date = cur.getLong(2)
                    val m = extract(cur.getString(1).orEmpty()) ?: continue
                    if (m == used && date <= usedAt) continue   // written already
                    if (m == code && date <= at) { hit = true; continue }
                    take(m, date, cur.getString(0).orEmpty()); hit = true
                    readUpTo = maxOf(readUpTo, date)
                }
                hit
            } ?: false
        }.getOrDefault(false)
    }

    /** While the keyboard is open, a new SMS is read as it lands (the other ways may be off). */
    private var observer: android.database.ContentObserver? = null
    fun watchInbox(c: android.content.Context, on: Boolean) {
        val cr = c.contentResolver
        if (!on) { observer?.let { runCatching { cr.unregisterContentObserver(it) } }; observer = null; return }
        if (observer != null || !KeyboardPrefs.otpCodes(c)) return
        if (androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.READ_SMS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return
        val app = c.applicationContext
        val o = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { Thread { fromInbox(app) }.start() }
        }
        runCatching { cr.registerContentObserver(android.provider.Telephony.Sms.CONTENT_URI, true, o); observer = o }
    }
}
