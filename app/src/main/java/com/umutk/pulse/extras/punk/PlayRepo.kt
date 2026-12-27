// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import android.content.Context
import com.aurora.gplayapi.data.models.App
import com.aurora.gplayapi.data.models.AuthData
import com.aurora.gplayapi.data.models.PlayFile
import com.aurora.gplayapi.helpers.AppDetailsHelper
import com.aurora.gplayapi.helpers.AuthHelper
import com.aurora.gplayapi.helpers.PurchaseHelper
import com.aurora.gplayapi.helpers.SearchHelper
import com.aurora.gplayapi.helpers.StreamHelper
import com.aurora.gplayapi.helpers.contracts.StreamContract
import com.aurora.gplayapi.helpers.TopChartsHelper
import com.aurora.gplayapi.helpers.contracts.TopChartsContract
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import java.io.File
import java.util.Locale
import java.util.Properties

/** Google Play kaynağı (Aurora Store'un gplayapi kütüphanesi, anonim oturum). */
object PlayRepo {
    var customDispenser = ""
    private val DISPENSERS get() = listOfNotNull(customDispenser.ifBlank { null }, "https://auroraoss.com/api/auth")
    private const val UA = "com.aurora.store-4.6.1-60"
    private val client get() = GpHttp.get()
    private val searchDispatcher = Dispatchers.IO.limitedParallelism(5)
    private var auth: AuthData? = null
    /** Oturum açılırken oluşan, kullanıcıya gösterilecek not (örn. Google BadAuth) */
    @Volatile var authNote: String? = null

    private fun deviceProps(c: Context): Properties = Properties().also { p ->
        // gplayapi'nin paketlediği cihaz profilleri (Pixel 9a)
        val id = c.resources.getIdentifier("gplayapi_px_9a", "raw", c.packageName)
        c.resources.openRawResource(id).use { p.load(it) }
        p["Platforms"] = android.os.Build.SUPPORTED_ABIS.joinToString(",")
    }

    /** When the session server last failed: it is not asked again for a while (each retry made it answer "too many requests"). */
    @Volatile private var dispenserFailAt = 0L
    @Volatile private var dispenserFail: String? = null

    /**
     * An anonymous account from the session server. It answers with a web page instead of JSON when it is busy or limits the requests
     * (HTTP 429, Cloudflare), and that page used to come out as "Unexpected JSON token at offset 0": now its status is checked first and a
     * plain message is given, and it is not asked again for two minutes.
     */
    private fun fetchDispenserToken(): Pair<String, String> {
        if (System.currentTimeMillis() - dispenserFailAt < 120_000L) throw IllegalStateException(dispenserFail ?: t("Google Play oturumu alınamadı", "Could not get a Google Play session"))
        var last: String? = null
        repeat(2) { n ->
            for (d in DISPENSERS) runCatching {
                http.newCall(Request.Builder().url(d).header("User-Agent", UA).header("Accept", "application/json").build()).execute().use { r ->
                    val body = r.body?.string().orEmpty().trim()
                    if (!r.isSuccessful) error(if (r.code == 429) t("çok fazla istek (429), biraz sonra tekrar denenecek", "too many requests (429), will try again shortly") else "HTTP ${r.code}")
                    if (!body.startsWith("{")) error(t("sunucu geçersiz yanıt verdi", "the server gave an invalid answer"))
                    val o = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: error(t("sunucu geçersiz yanıt verdi", "the server gave an invalid answer"))
                    val e = o["email"]?.jsonPrimitive?.content
                    val a = o["auth"]?.jsonPrimitive?.content
                    if (!e.isNullOrBlank() && !a.isNullOrBlank()) { dispenserFailAt = 0L; return e to a }
                    error(o["error"]?.jsonPrimitive?.content ?: t("hesap verilmedi", "no account given"))
                }
            }.onFailure { last = DownloadQueue.friendly(it) }
            if (n == 0) Thread.sleep(1500)
        }
        val msg = t("Google Play oturumu alınamadı", "Could not get a Google Play session") + (last?.let { ": $it" } ?: "")
        dispenserFail = msg; dispenserFailAt = System.currentTimeMillis()
        throw IllegalStateException(msg)
    }

    suspend fun session(c: Context): AuthData = withContext(Dispatchers.IO) {
        auth?.let { return@withContext it }
        val f = File(c.filesDir, "play-auth.json")
        if (f.exists()) runCatching {
            val a = json.decodeFromString(AuthData.serializer(), f.readText())
            // yeni kaydedilmiş oturum doğrulanmadan kullanılır (açılış hızlı olsun); bozuksa withAuth bir kez yenileyip tekrar dener. Eskiyse önce doğrulanır
            if (System.currentTimeMillis() - f.lastModified() < 6 * 3600_000L || AuthHelper.isValid(a)) { auth = a; return@withContext a }
        }
        val g = googleCreds(c)
        fun anon(): AuthData { val (email, token) = fetchDispenserToken(); return AuthHelper.using(client).build(email, token, AuthHelper.Token.AUTH, true, deviceProps(c), Locale.getDefault()) }
        if (g != null) {
            // Google oturumu hiçbir zaman kendiliğinden kapanmaz: AAS belirteci uzun ömürlüdür, kısa ömürlü oturum her seferinde ondan yeniden üretilir.
            // Ağ hatası, zaman aşımı, 429 gibi geçici sorunlarda belirteç SİLİNMEZ; birkaç kez denenir, olmazsa bu sefer anonim devam edilir ve bir sonrakinde yine Google denenir.
            var last: Throwable? = null
            repeat(3) { n ->
                try {
                    val a = AuthHelper.using(client).build(g.first, g.second, AuthHelper.Token.AAS, false, deviceProps(c), Locale.getDefault())
                    runCatching { f.writeText(json.encodeToString(AuthData.serializer(), a)) }
                    auth = a; authNote = null
                    return@withContext a
                } catch (e: Throwable) { last = e; if (isRejected(e)) return@repeat; Thread.sleep(500L * (n + 1)) }
            }
            val e = last
            if (e != null && isRejected(e)) {
                // yalnız Google belirteci açıkça reddedince (şifre değişti, hesap kilitlendi) kayıtlı hesap silinir
                File(c.filesDir, "play-google.txt").delete()
                authNote = t("Google hesabı reddedildi (${e.message?.take(60) ?: "BadAuth"}); anonim oturumla devam ediliyor. Ayarlar'dan tekrar giriş yapabilirsin.", "Google rejected the account (${e.message?.take(60) ?: "BadAuth"}); continuing anonymously. You can sign in again from Settings.")
            } else authNote = t("Google'a şu an ulaşılamadı; hesabın korundu, anonim devam ediliyor.", "Google could not be reached right now; your account is kept, continuing anonymously.")
            // anonim oturum kaydedilmez ve önbelleğe alınmaz: sonraki istekte yine Google hesabı denenir
            return@withContext anon()
        }
        val a = anon()
        runCatching { f.writeText(json.encodeToString(AuthData.serializer(), a)) }
        auth = a
        a
    }

    /** Google'ın belirteci açıkça reddettiği hatalar; ağ ve geçici hatalar bunun dışındadır. */
    private fun isRejected(e: Throwable): Boolean {
        val m = (e.message ?: "") + (e.cause?.message ?: "")
        return listOf("BadAuthentication", "BadAuth", "NeedsBrowser", "AccountDeleted", "AccountDisabled", "DeviceManagementRequiredOrSyncDisabled").any { m.contains(it, true) }
    }

    /** Google hesabı girişi: (e-posta, AAS belirteci) — yoksa anonim oturum kullanılır. */
    fun googleCreds(c: Context): Pair<String, String>? = runCatching {
        File(c.filesDir, "play-google.txt").readText().split('\n').let { it[0] to it[1] }.takeIf { it.first.isNotBlank() && it.second.isNotBlank() }
    }.getOrNull()
    fun googleEmail(c: Context) = googleCreds(c)?.first

    /** com.google.android.gms: Google Play Services ya da microG (imzası Google'ınki değilse). Yoksa null; hata fırlatmaz. */
    fun gmsKind(c: Context): String? = runCatching {
        @Suppress("DEPRECATION")
        val sig = c.packageManager.getPackageInfo("com.google.android.gms", android.content.pm.PackageManager.GET_SIGNATURES).signatures!![0]
        val sha1 = java.security.MessageDigest.getInstance("SHA-1").digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        if (sha1 == "38918a453d07199354f8b19af05ec6562ced5788") "Google Play Services" else "microG"
    }.getOrNull()

    /** WebView'den gelen oauth_token'ı AAS belirtecine çevirir (Aurora Store ile aynı yöntem). */
    suspend fun googleLogin(c: Context, email: String, oauthToken: String) = withContext(Dispatchers.IO) {
        val body = okhttp3.FormBody.Builder()
            .add("lang", Locale.getDefault().toString().replace("_", "-")).add("google_play_services_version", "19629032").add("sdk_version", android.os.Build.VERSION.SDK_INT.toString())
            .add("device_country", Locale.getDefault().country.lowercase()).add("Email", email).add("service", "ac2dm")
            .add("get_accountid", "1").add("ACCESS_TOKEN", "1").add("callerPkg", "com.google.android.gms").add("add_account", "1")
            .add("Token", oauthToken).add("droidguard_results", "null").add("callerSig", "38918a453d07199354f8b19af05ec6562ced5788").build()   // same fields gplayapi 3.6.3 sends (getAASTokenParams)
        val txt = http.newCall(Request.Builder().url("https://android.googleapis.com/auth").header("User-Agent", "GoogleAuth/1.4").header("app", "com.google.android.gms").post(body).build()).execute().use { it.body!!.string() }
        val aas = txt.lines().firstOrNull { it.startsWith("Token=") }?.removePrefix("Token=") ?: error("Google: " + txt.lines().firstOrNull { it.startsWith("Error=") }.orEmpty())
        // Belirteci doğrula, sonra kaydet: geçersiz token yüzünden sahte "giriş yapıldı" durumu oluşmasın
        val a = AuthHelper.using(client).build(email, aas, AuthHelper.Token.AAS, false, deviceProps(c), Locale.getDefault())
        File(c.filesDir, "play-google.txt").writeText("$email\n$aas")
        File(c.filesDir, "play-auth.json").writeText(json.encodeToString(AuthData.serializer(), a))
        auth = a
    }

    fun logout(c: Context) { File(c.filesDir, "play-google.txt").delete(); reset(c) }

    fun reset(c: Context) { auth = null; File(c.filesDir, "play-auth.json").delete() }

    /** Oturum geçersiz olduysa bir kez yenileyip tekrar dener. */
    private suspend fun <T> withAuth(c: Context, block: suspend (AuthData) -> T): T = withContext(Dispatchers.IO) {
        try {
            block(session(c))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // a network failure is not a bad session: the session is thrown away (and a new one asked for) only when the request itself was refused
            if (e is java.io.IOException && e.message.orEmpty().let { m -> !m.contains("401") && !m.contains("403") }) throw e
            reset(c)
            block(session(c))
        }
    }

    fun toItem(a: App) = AppItem(
        pkg = a.packageName, name = a.displayName.ifBlank { a.packageName },
        summary = a.shortDescription.ifBlank { a.developerName },
        description = a.description,
        icon = a.iconArtwork.url.ifBlank { null },
        categories = listOfNotNull(a.categoryName.ifBlank { null }),
        license = a.developerName,
        apkSize = a.size, versionName = a.versionName, versionCode = a.versionCode,
        screenshots = a.screenshots.map { it.url }.filter { it.isNotBlank() }.take(15),
        web = a.developerWebsite, source = "PLAY", offerType = a.offerType,
        rating = a.rating.average, ads = a.containsAds, nonFree = true, banner = runCatching { a.coverArtwork.url }.getOrDefault("").orEmpty().ifBlank { a.screenshots.firstOrNull { it.width > it.height }?.url.orEmpty() }, developer = a.developerName, installs = a.downloadString, updated = runCatching { java.text.SimpleDateFormat("MMM d, yyyy", Locale.ENGLISH).parse(a.updatedOn)?.time ?: 0L }.getOrDefault(0L), tags = a.tags.map { it.name }.take(8), price = if (a.isFree) "" else a.price, discount = playDiscount(a), origPrice = playOrig(a),
        extra = a.changes.takeIf { it.isNotBlank() }?.let { mapOf("whatsNew" to it) } ?: emptyMap(),
    )

    suspend fun search(c: Context, q: String): List<AppItem> = withAuth(c) { au ->
        // one page holds about twenty apps: the same word asked a few ways (as it is, as an app, as a game, free) brings in the rest
        // all five at once (they were asked one after the other, so a search took five times as long)
        val all = coroutineScope {
            listOf(q, "$q app", "$q game", "$q free", "$q pro").map { variant ->
                async(searchDispatcher) {
                    try {
                        SearchHelper(au).using(client).searchResults(variant, "").streamClusters.values.flatMap { it.clusterAppList }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
            }.awaitAll().flatten()
        }
        all.distinctBy { it.packageName }.map(::toItem)
    }

    suspend fun chart(c: Context, games: Boolean, chart: TopChartsContract.Chart = TopChartsContract.Chart.TOP_SELLING_FREE): List<AppItem> = withAuth(c) { au ->
        val type = if (games) TopChartsContract.Type.GAME else TopChartsContract.Type.APPLICATION
        TopChartsHelper(au).using(client).getCluster(type.value, chart.value).clusterAppList.map(::toItem)
    }

    /** New and updated apps (or games): the clusters of Play's home and early-access streams that are about what is fresh. */
    suspend fun fresh(c: Context, games: Boolean): List<AppItem> = withAuth(c) { au ->
        val cat = if (games) StreamContract.Category.GAME else StreamContract.Category.APPLICATION
        val helper = StreamHelper(au).using(client)
        val isFresh = Regex("new|updat|fresh|trending|early|latest|just|yeni|güncel", RegexOption.IGNORE_CASE)
        val out = ArrayList<AppItem>()
        for (type in listOf(StreamContract.Type.HOME, StreamContract.Type.EARLY_ACCESS)) runCatching {
            helper.fetch(type, cat).streamClusters.values
                .filter { type == StreamContract.Type.EARLY_ACCESS || isFresh.containsMatchIn(it.clusterTitle) }
                .forEach { cl -> cl.clusterAppList.forEach { out.add(toItem(it)) } }
        }
        out.distinctBy { it.pkg }.take(60)
    }

    /** Tek paket ya da birkaç paketin ayrıntıları (güncelleme denetimi için). */
    suspend fun details(c: Context, pkgs: List<String>): List<AppItem> = withAuth(c) { au ->
        AppDetailsHelper(au).using(client).getAppByPackageName(pkgs).filter { it.packageName.isNotBlank() }.map(::toItem)
    }

    /** Yorumlar: önce Play web (batchexecute, oturum gerektirmez), olmazsa gplayapi. */
    suspend fun reviews(c: Context, pkg: String): List<UserReview> {
        val web = runCatching { webReviews(pkg) }.getOrDefault(emptyList())
        if (web.isNotEmpty()) return web
        return withAuth(c) { au ->
            com.aurora.gplayapi.helpers.ReviewsHelper(au).using(client).getReviews(pkg, com.aurora.gplayapi.data.models.Review.Filter.ALL, com.aurora.gplayapi.helpers.ReviewsHelper.DEFAULT_SIZE).reviewList
                .map { UserReview(it.userName, it.comment.ifBlank { it.title }, null, it.rating, 0, 0, it.timeStamp.let { t -> if (t in 1..99_999_999_999L) t * 1000 else t }) }.filter { it.text.isNotBlank() }
        }
    }

    private suspend fun webReviews(pkg: String): List<UserReview> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val lang = if (I18n.isTr) "tr" else "en"
        val freq = "[[[\"UsvDTd\",\"[null,null,[2,1,[40,null,null],null,[]],[\\\"$pkg\\\",7]]\",null,\"generic\"]]]"
        val req = okhttp3.Request.Builder().url("https://play.google.com/_/PlayStoreUi/data/batchexecute?rpcids=UsvDTd&source-path=%2Fstore%2Fapps%2Fdetails&hl=$lang&gl=US&rt=c")
            .post(okhttp3.FormBody.Builder().add("f.req", freq).build()).build()
        val body = http.newCall(req).execute().use { check(it.isSuccessful) { "Play: ${it.code}" }; it.body!!.string() }
        val line = body.lineSequence().first { it.startsWith("[[") }
        val inner = json.parseToJsonElement(line).jsonArray[0].jsonArray[2].jsonPrimitive.content
        json.parseToJsonElement(inner).jsonArray[0].jsonArray.mapNotNull { e ->
            runCatching {
                val r = e.jsonArray
                UserReview(r[1].jsonArray[0].jsonPrimitive.content, r[4].jsonPrimitive.content, null, r[2].jsonPrimitive.int, r[6].jsonPrimitive.intOrNull ?: 0, 0, r[5].jsonArray[0].jsonPrimitive.long * 1000)
            }.getOrNull()
        }.filter { it.text.isNotBlank() }
    }

    /** Play web aramasından paket adları (oturumsuz; gplayapi araması bir uygulamayı vermezse yedek). */
    suspend fun webSearchPkgs(q: String, lang: String = "en", country: String = "US"): List<String> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val url = "https://play.google.com/store/search?q=" + java.net.URLEncoder.encode(q, "UTF-8") + "&c=apps&hl=$lang&gl=$country"
        val req = okhttp3.Request.Builder().url(url).header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124 Mobile Safari/537.36").build()
        val body = http.newCall(req).execute().use { if (it.isSuccessful) it.body!!.string() else "" }
        Regex("/store/apps/details\\?id=([A-Za-z0-9_.]+)").findAll(body).map { it.groupValues[1] }.distinct().take(30).toList()
    }

    suspend fun detail(c: Context, pkg: String): AppItem? = details(c, listOf(pkg)).firstOrNull()

    /** A Play file and, when Play offers it, the same file gzip-compressed (its address and size): a third of the size or less for most apps. */
    class Packed(val file: PlayFile, val gzUrl: String, val gzSize: Long)

    /**
     * The files of an app (the base and its splits), each with Play's compressed copy when there is one — the size Play itself downloads
     * (the plain files were about three times bigger). Falls back to [files] when the delivery cannot be read this way.
     */
    suspend fun filesPacked(c: Context, a: AppItem): List<Packed> = withAuth(c) { au ->
        val h = PurchaseHelper(au).using(client)
        runCatching { h.acquire(a.pkg, a.versionCode, a.offerType) }
        val token = runCatching { h.getDeliveryToken(a.pkg, a.versionCode, a.offerType, null) }.getOrNull()
        val r = runCatching { h.getDeliveryResponse(a.pkg, null, null, a.versionCode, a.offerType, com.aurora.gplayapi.Constants.PatchFormat.GZIPPED_BSDIFF, token ?: "", null) }.getOrNull()
        val d = r?.takeIf { it.status == 1 && it.hasAppDeliveryData() }?.appDeliveryData
        if (d == null || d.downloadUrl.isNullOrBlank()) return@withAuth PurchaseHelper(au).using(client).purchase(a.pkg, a.versionCode, a.offerType).filter { it.url.isNotBlank() }.map { Packed(it, "", 0L) }
        buildList {
            add(Packed(PlayFile(a.pkg, "base", d.downloadUrl, d.downloadSize, PlayFile.Type.BASE, d.sha1 ?: "", d.sha256 ?: ""),
                if (d.hasCompressedDownloadUrl()) d.compressedDownloadUrl.orEmpty() else "", if (d.hasCompressedSize()) d.compressedSize else 0L))
            d.splitDeliveryDataList.filter { !it.downloadUrl.isNullOrBlank() }.forEach { sp ->
                add(Packed(PlayFile(a.pkg, sp.name, sp.downloadUrl, sp.downloadSize, PlayFile.Type.SPLIT, sp.sha1 ?: "", sp.sha256 ?: ""),
                    if (sp.hasCompressedDownloadUrl()) sp.compressedDownloadUrl.orEmpty() else "", if (sp.hasCompressedSize()) sp.compressedSize else 0L))
            }
        }
    }

    /** İndirme bağlantılarını alır (base + split'ler + obb). */
    suspend fun files(c: Context, a: AppItem): List<PlayFile> = withAuth(c) { au ->
        PurchaseHelper(au).using(client).purchase(a.pkg, a.versionCode, a.offerType)
            .filter { it.url.isNotBlank() }
    }
}


/** Play'in teklif ayrıntılarından (varsa) indirim yüzdesi / eski fiyat; alan bulunamazsa 0 / boş. */
private fun playDiscount(a: com.aurora.gplayapi.data.models.App): Int = runCatching {
    a.offerDetails.values.firstNotNullOfOrNull { Regex("(\\d{1,2})\\s*%").find(it)?.groupValues?.get(1)?.toIntOrNull() } ?: 0
}.getOrDefault(0)
private fun playOrig(a: com.aurora.gplayapi.data.models.App): String = runCatching {
    a.offerDetails.entries.firstOrNull { it.key.contains("original", true) || it.key.contains("list", true) }?.value.orEmpty().takeIf { it != a.price }.orEmpty()
}.getOrDefault("")
