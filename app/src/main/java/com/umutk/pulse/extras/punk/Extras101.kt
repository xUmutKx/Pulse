// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.File
import java.util.zip.ZipFile

private fun sp101(c: Context) = c.getSharedPreferences("punk", Context.MODE_PRIVATE)

/** Download settings: how many downloads run at once, and a speed limit shared by all of them. */
object DlLimit {
    fun parallel(c: Context) = sp101(c).getInt("dlParallel", 2).coerceIn(1, 5)
    fun kbps(c: Context) = sp101(c).getInt("dlLimitKB", 0)
    /** Bytes per second for every download together; 0 = no limit. */
    @Volatile var limit = 0L
    fun load(c: Context) { limit = kbps(c) * 1024L }
    private var winStart = 0L
    private var used = 0L
    /** Called after each piece written: waits when this second's share is used up. */
    fun take(n: Int) {
        val l = limit
        if (l <= 0) return
        synchronized(this) {
            var now = System.nanoTime() / 1_000_000
            if (now - winStart >= 1000) { winStart = now; used = 0 }
            used += n
            if (used >= l) {
                val wait = 1000 - (now - winStart)
                if (wait > 0) Thread.sleep(wait)
                now = System.nanoTime() / 1_000_000
                winStart = now; used = 0
            }
        }
    }
}

/** Night updates: the background updates run only while charging, on Wi-Fi, between 1 and 7 at night. */
object NightUpdate {
    fun on(c: Context) = sp101(c).getBoolean("nightOnly", false)
    fun nowOk(c: Context): Boolean {
        if (!on(c)) return true
        val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return h in 1..6
    }
}

/** Sale alarm: a notification when a Steam game on the wishlist goes on sale (or its sale gets deeper). */
object PriceAlarm {
    fun on(c: Context) = sp101(c).getBoolean("priceAlarm", true)

    suspend fun check(c: Context) = withContext(Dispatchers.IO) {
        // the prices are kept for the history chart even with the alarm off; only the notification follows the switch
        val alarm = on(c)
        val p = sp101(c)
        val ids = (p.getString("wish", "") ?: "").split(',').filter { it.startsWith("steam:") }.map { it.removePrefix("steam:") }.filter { it.all(Char::isDigit) && it.isNotBlank() }.take(60)
        if (ids.isEmpty()) return@withContext
        val cc = (p.getString("steamDbCc", null) ?: java.util.Locale.getDefault().country).lowercase().take(2).ifBlank { "us" }
        // with filters=price_overview the store answers for many games in one call
        val body = runCatching {
            http.newCall(okhttp3.Request.Builder().url("https://store.steampowered.com/api/appdetails?appids=${ids.joinToString(",")}&filters=price_overview&cc=$cc").build()).execute().use { r -> if (r.isSuccessful) r.body?.string() else null }
        }.getOrNull() ?: return@withContext
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return@withContext
        val e = p.edit()
        val onSale = ArrayList<SteamWidgets.Sale>()
        ids.forEach { id ->
            val po = runCatching { root[id]?.jsonObject?.get("data")?.jsonObject?.get("price_overview")?.jsonObject }.getOrNull()
            val disc = po?.get("discount_percent")?.jsonPrimitive?.intOrNull ?: 0
            val price = po?.get("final_formatted")?.jsonPrimitive?.contentOrNull.orEmpty()
            val before = p.getInt("sale_$id", 0)
            po?.get("final")?.jsonPrimitive?.intOrNull?.let { PriceHistory.add(c, id, it, po?.get("currency")?.jsonPrimitive?.contentOrNull.orEmpty()) }
            if (alarm && disc > before) {
                val name = runCatching { SteamStoreApi.nameAny(id.toLong()) }.getOrNull() ?: "Steam"
                notify(c, id, name, t("%$disc indirim", "$disc% off") + if (price.isNotBlank()) " · $price" else "")
            }
            e.putInt("sale_$id", disc)
            if (disc > 0 && onSale.size < 6) runCatching {
                val name = SteamStoreApi.nameAny(id.toLong()) ?: "Steam"
                onSale += SteamWidgets.Sale(id.toLong(), name, disc, price, po?.get("initial_formatted")?.jsonPrimitive?.contentOrNull.orEmpty(), true)
            }
        }
        e.apply()
        // the Steam sales widget: the wishlist games on sale, then Steam's own specials
        runCatching { SteamWidgets.saveSales(c, onSale, cc) }
    }

    private fun notify(c: Context, id: String, name: String, text: String) {
        if (android.os.Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("punk_sales", t("İndirim alarmı", "Sale alarm"), NotificationManager.IMPORTANCE_DEFAULT))
        val open = Intent(c, PunkActivity::class.java).setAction(Intent.ACTION_VIEW).setData(android.net.Uri.parse("punkstore://app/steam:$id")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pi = PendingIntent.getActivity(c, id.hashCode(), open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        nm.notify(("sale" + id).hashCode(), NotificationCompat.Builder(c, "punk_sales").setSmallIcon(android.R.drawable.star_on)
            .setContentTitle(name).setContentText(text).setSubText(t("İstek listen", "Your wishlist")).setAutoCancel(true).setContentIntent(pi).build())
    }
}

/** The prices seen for a Steam game, one a day, kept on the phone (Steam has no price history of its own; SteamDB's sits behind its check). */
object PriceHistory {
    class Pt(val day: Long, val cents: Int)
    private const val KEEP = 400

    fun of(c: Context, id: String): List<Pt> = (sp101(c).getString("ph_$id", "") ?: "").split(';').mapNotNull { e ->
        val (d, v) = e.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
        Pt(d.toLongOrNull() ?: return@mapNotNull null, v.toIntOrNull() ?: return@mapNotNull null)
    }
    fun curOf(c: Context, id: String) = sp101(c).getString("phc_$id", "").orEmpty()

    @Synchronized fun add(c: Context, id: String, cents: Int, currency: String) {
        if (cents <= 0) return
        val p = sp101(c)
        // a new currency (the store country changed) starts the history over
        val old = if (currency.isNotBlank() && currency != curOf(c, id) && curOf(c, id).isNotBlank()) emptyList() else of(c, id)
        val today = System.currentTimeMillis() / 86_400_000L
        val pts = (old.filter { it.day != today } + Pt(today, cents)).sortedBy { it.day }.takeLast(KEEP)
        val e = p.edit().putString("ph_$id", pts.joinToString(";") { "${it.day}:${it.cents}" })
        if (currency.isNotBlank()) e.putString("phc_$id", currency)
        e.apply()
    }

    /** Asks Steam for today's price of one game and keeps it. */
    suspend fun refresh(c: Context, id: String) = withContext(Dispatchers.IO) {
        val p = sp101(c)
        val cc = (p.getString("steamDbCc", null) ?: java.util.Locale.getDefault().country).lowercase().take(2).ifBlank { "us" }
        val body = runCatching {
            http.newCall(okhttp3.Request.Builder().url("https://store.steampowered.com/api/appdetails?appids=$id&filters=price_overview&cc=$cc").build()).execute().use { r -> if (r.isSuccessful) r.body?.string() else null }
        }.getOrNull() ?: return@withContext
        val po = runCatching { json.parseToJsonElement(body).jsonObject[id]?.jsonObject?.get("data")?.jsonObject?.get("price_overview")?.jsonObject }.getOrNull() ?: return@withContext
        po["final"]?.jsonPrimitive?.intOrNull?.let { add(c, id, it, po["currency"]?.jsonPrimitive?.contentOrNull.orEmpty()) }
    }
}

/** What an app carries: known tracker and ad libraries found in its code, and the permissions it asks for. */
object Privacy {
    class Report(val trackers: List<String>, val perms: List<String>, val allPerms: Int)

    // name to the code package it lives in (the signatures Exodus Privacy uses, shortened)
    private val sigs = listOf(
        "Google Firebase Analytics" to "com/google/firebase/analytics", "Google Analytics" to "com/google/android/gms/analytics",
        "Google AdMob" to "com/google/android/gms/ads", "Google Crashlytics" to "com/google/firebase/crashlytics", "Google Tag Manager" to "com/google/android/gms/tagmanager",
        "Facebook Analytics" to "com/facebook/appevents", "Facebook Ads" to "com/facebook/ads", "Facebook Login" to "com/facebook/login",
        "AppsFlyer" to "com/appsflyer", "Adjust" to "com/adjust/sdk", "Branch" to "io/branch", "Singular" to "com/singular/sdk", "Kochava" to "com/kochava",
        "Unity Ads" to "com/unity3d/ads", "AppLovin" to "com/applovin", "ironSource" to "com/ironsource", "Vungle" to "com/vungle", "Chartboost" to "com/chartboost",
        "InMobi" to "com/inmobi", "Mintegral" to "com/mbridge", "Pangle" to "com/bytedance/sdk/openadsdk", "Tapjoy" to "com/tapjoy", "Digital Turbine" to "com/fyber",
        "MoPub" to "com/mopub", "Smaato" to "com/smaato", "Criteo" to "com/criteo", "HyprMX" to "com/hyprmx", "Huawei Ads" to "com/huawei/hms/ads",
        "OneSignal" to "com/onesignal", "Amplitude" to "com/amplitude", "Mixpanel" to "com/mixpanel", "Segment" to "com/segment/analytics", "Flurry" to "com/flurry",
        "Sentry" to "io/sentry", "Bugsnag" to "com/bugsnag", "Yandex Metrica" to "com/yandex/metrica", "Microsoft App Center" to "com/microsoft/appcenter",
        "comScore" to "com/comscore", "New Relic" to "com/newrelic", "Instabug" to "com/instabug", "Batch" to "com/batch/android", "Braze" to "com/braze",
        "CleverTap" to "com/clevertap", "Airship" to "com/urbanairship", "Localytics" to "com/localytics", "Appodeal" to "com/appodeal", "Ogury" to "io/presage",
    )
    private val sensitive = mapOf(
        "CAMERA" to ("Kamera" to "Camera"), "RECORD_AUDIO" to ("Mikrofon" to "Microphone"),
        "ACCESS_FINE_LOCATION" to ("Tam konum" to "Precise location"), "ACCESS_COARSE_LOCATION" to ("Yaklaşık konum" to "Approximate location"), "ACCESS_BACKGROUND_LOCATION" to ("Arka planda konum" to "Background location"),
        "READ_CONTACTS" to ("Kişiler" to "Contacts"), "READ_CALL_LOG" to ("Arama kaydı" to "Call log"), "READ_SMS" to ("SMS okuma" to "Read SMS"), "SEND_SMS" to ("SMS gönderme" to "Send SMS"),
        "READ_PHONE_STATE" to ("Telefon durumu" to "Phone state"), "CALL_PHONE" to ("Arama yapma" to "Make calls"), "READ_CALENDAR" to ("Takvim" to "Calendar"),
        "BODY_SENSORS" to ("Vücut sensörleri" to "Body sensors"), "ACTIVITY_RECOGNITION" to ("Hareket algılama" to "Physical activity"),
        "READ_EXTERNAL_STORAGE" to ("Dosyalar" to "Files"), "READ_MEDIA_IMAGES" to ("Fotoğraflar" to "Photos"), "READ_MEDIA_VIDEO" to ("Videolar" to "Videos"),
        "MANAGE_EXTERNAL_STORAGE" to ("Tüm dosyalar" to "All files"), "QUERY_ALL_PACKAGES" to ("Tüm uygulamaları görme" to "See all apps"),
        "SYSTEM_ALERT_WINDOW" to ("Diğer uygulamaların üstünde" to "Draw over apps"), "BLUETOOTH_SCAN" to ("Yakındaki cihazlar" to "Nearby devices"),
        "POST_NOTIFICATIONS" to ("Bildirimler" to "Notifications"), "AD_ID" to ("Reklam kimliği" to "Advertising ID"),
    )
    private val cache = HashMap<String, Report>()

    /** Looks inside an installed app; null when it is not on the phone. */
    suspend fun ofInstalled(c: Context, pkg: String): Report? = withContext(Dispatchers.IO) {
        val pi = runCatching { c.packageManager.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS) }.getOrNull() ?: return@withContext null
        val key = pkg + ":" + pi.longVersionCode
        synchronized(cache) { cache[key] }?.let { return@withContext it }
        val ai = pi.appInfo
        val files = listOfNotNull(ai.sourceDir) + ai.splitSourceDirs.orEmpty()
        val found = runCatching { scan(files.map(::File)) }.getOrDefault(emptyList())
        val req = pi.requestedPermissions.orEmpty().toList()
        val perms = req.mapNotNull { sensitive[it.substringAfterLast('.')]?.let { (tr, en) -> t(tr, en) } }.distinct()
        Report(found, perms, req.size).also { synchronized(cache) { cache[key] = it } }
    }

    /** The tracker names whose code is in these APKs (their class lists are binary-searched, so it is quick). */
    fun scan(apks: List<File>): List<String> {
        val keys = sigs.map { (n, s) -> n to ("L$s/").toByteArray() }
        val hit = LinkedHashSet<String>()
        apks.filter { it.isFile }.forEach { f ->
            runCatching {
                ZipFile(f).use { z ->
                    z.entries().asSequence().filter { Regex("classes\\d*\\.dex").matches(it.name) }.forEach { e ->
                        if (e.size > 120L * 1024 * 1024) return@forEach
                        val b = z.getInputStream(e).use { it.readBytes() }
                        keys.forEach { (n, k) -> if (n !in hit && hasPrefix(b, k)) hit += n }
                    }
                }
            }
        }
        return hit.toList()
    }

    private fun u32(b: ByteArray, o: Int) = (b[o].toInt() and 0xff) or ((b[o + 1].toInt() and 0xff) shl 8) or ((b[o + 2].toInt() and 0xff) shl 16) or ((b[o + 3].toInt() and 0xff) shl 24)
    /** Whether any string of the dex starts with [key]: the dex string table is sorted, so a binary search finds it. */
    private fun hasPrefix(b: ByteArray, key: ByteArray): Boolean = runCatching {
        val n = u32(b, 0x38); val off = u32(b, 0x3C)
        fun dataAt(i: Int): Int { var p = u32(b, off + i * 4); while (b[p].toInt() and 0x80 != 0) p++; return p + 1 }
        fun cmp(i: Int): Int {
            val p = dataAt(i)
            for (j in key.indices) {
                val x = b[p + j].toInt() and 0xff
                if (x == 0) return -1
                val d = x - (key[j].toInt() and 0xff)
                if (d != 0) return d
            }
            return 0
        }
        var lo = 0; var hi = n - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val r = cmp(mid)
            if (r == 0) return@runCatching true
            if (r < 0) lo = mid + 1 else hi = mid - 1
        }
        false
    }.getOrDefault(false)
}

/** The list of apps on the phone, to take to a new phone: as a file, or as a QR code / link (punkstore://list?p=…). */
object AppList {
    fun userApps(c: Context): List<Pair<String, String>> {
        val pm = c.packageManager
        return runCatching { pm.getInstalledApplications(0) }.getOrDefault(emptyList())
            .filter { it.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM == 0 && it.packageName != c.packageName }
            .map { it.packageName to (runCatching { pm.getApplicationLabel(it).toString() }.getOrNull() ?: it.packageName) }
            .sortedBy { it.second.lowercase() }
    }
    fun toJson(c: Context): String = buildJsonObject {
        put("punkstore_list", 1)
        put("apps", JsonArray(userApps(c).map { (p, n) -> buildJsonObject { put("pkg", p); put("name", n) } }))
    }.toString()
    fun parse(text: String): List<String> {
        val t = text.trim()
        runCatching { json.parseToJsonElement(t).jsonObject["apps"]?.jsonArray?.mapNotNull { it.jsonObject["pkg"]?.jsonPrimitive?.contentOrNull } }.getOrNull()?.let { return it.filter(::okPkg).distinct() }
        if (t.startsWith("punkstore://list")) return linkPkgs(android.net.Uri.parse(t))
        // a plain list: one package name a line or separated by commas
        return t.split(Regex("[\\s,;]+")).filter(::okPkg).distinct()
    }
    fun linkPkgs(u: android.net.Uri): List<String> = (u.getQueryParameter("p") ?: "").split(',').filter(::okPkg).distinct()
    fun okPkg(p: String) = p.contains('.') && p.matches(Regex("[A-Za-z0-9_.]+"))
    /** A link holding the package names; a QR code holds about 2,500 characters, so very long lists are cut. */
    fun link(pkgs: List<String>): String {
        val sb = StringBuilder("punkstore://list?p=")
        pkgs.forEachIndexed { i, p -> if (sb.length + p.length + 1 > 2300) return sb.toString(); if (i > 0) sb.append(','); sb.append(p) }
        return sb.toString()
    }
}

/** QR codes (zxing): an app's Google Play link, or a list link. */
object Qr {
    fun bitmap(text: String, size: Int = 720): android.graphics.Bitmap? = runCatching {
        val hints = mapOf(com.google.zxing.EncodeHintType.MARGIN to 1, com.google.zxing.EncodeHintType.ERROR_CORRECTION to com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.L)
        val m = com.google.zxing.qrcode.QRCodeWriter().encode(text, com.google.zxing.BarcodeFormat.QR_CODE, size, size, hints)
        val px = IntArray(m.width * m.height) { i -> if (m.get(i % m.width, i / m.width)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() }
        android.graphics.Bitmap.createBitmap(px, m.width, m.height, android.graphics.Bitmap.Config.ARGB_8888)
    }.getOrNull()
    fun appLink(a: AppItem): String = if (a.pkg.startsWith("steam:")) "https://store.steampowered.com/app/${a.pkg.removePrefix("steam:")}/"
        else if (a.pkg.startsWith("gh:")) "https://github.com/${a.pkg.removePrefix("gh:")}" else "https://play.google.com/store/apps/details?id=${a.pkg}"
}
