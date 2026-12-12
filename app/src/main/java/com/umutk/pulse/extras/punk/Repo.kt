// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.GZIPInputStream
import java.util.concurrent.ConcurrentHashMap

val http: OkHttpClient = OkHttpClient.Builder().build()
val json = Json { ignoreUnknownKeys = true; isLenient = true }

const val FDROID = "https://f-droid.org/repo"

/** An F-Droid style repository: it publishes the same index-v2.json as F-Droid itself, so one reader covers all of them. */
class RepoDef(val id: String, val name: String, val url: String)

val MAIN_REPO = RepoDef("fdroid", "F-Droid", FDROID)

/** More repositories next to F-Droid (apps that are free to install but not in F-Droid's own list). */
val EXTRA_REPOS = listOf(
    RepoDef("izzy", "IzzyOnDroid", "https://apt.izzysoft.de/fdroid/repo"),
    RepoDef("guardian", "Guardian Project", "https://guardianproject.info/fdroid/repo"),
    RepoDef("microg", "microG", "https://microg.org/fdroid/repo"),
    RepoDef("newpipe", "NewPipe", "https://archive.newpipe.net/fdroid/repo"),
    RepoDef("session", "Session", "https://fdroid.getsession.org/fdroid/repo"),
    RepoDef("molly", "Molly", "https://molly.im/fdroid/foss/fdroid/repo"),
)

/** F-Droid deposu: index-v2'yi indirir, ince bir önbelleğe çevirir. */
object FdroidRepo {
    private val refreshLocks = ConcurrentHashMap<String, Mutex>()
    private fun cacheFile(c: Context, r: RepoDef = MAIN_REPO) = File(c.filesDir, if (r.id == "fdroid") "fdroid-slim2.json" else "fdroid-slim2-${r.id}.json")

    @OptIn(ExperimentalSerializationApi::class)
    fun cached(c: Context, r: RepoDef = MAIN_REPO): List<AppItem>? = runCatching {
        val f = cacheFile(c, r)
        if (!f.exists()) null else f.inputStream().buffered().use { json.decodeFromStream(ListSerializer(AppItem.serializer()), it) }
    }.getOrNull()

    fun cacheAgeMs(c: Context, r: RepoDef = MAIN_REPO): Long = cacheFile(c, r).let { if (it.exists()) System.currentTimeMillis() - it.lastModified() else Long.MAX_VALUE }

    suspend fun refresh(c: Context, onProgress: (Float) -> Unit): List<AppItem> = refresh(c, MAIN_REPO, onProgress)

    @OptIn(ExperimentalSerializationApi::class)
    suspend fun refresh(c: Context, rd: RepoDef, onProgress: (Float) -> Unit): List<AppItem> {
        val callerContext = currentCoroutineContext()
        return withContext(Dispatchers.IO) {
            refreshLocks.computeIfAbsent(rd.id) { Mutex() }.withLock {
                suspend fun reportProgress(value: Float) = withContext(callerContext) { onProgress(value) }
                val tmp = File(c.cacheDir, "index-v2-${rd.id}.json.gz")
                val staged = File(c.filesDir, "${cacheFile(c, rd).name}.tmp")
                try {
                    tmp.parentFile?.let { check(it.isDirectory || it.mkdirs()) }
                    // the index is big (F-Droid's is tens of MB): a dropped connection (the app going to the background, Wi-Fi <-> mobile)
                    // is picked up where it stopped, with a Range request, up to 5 times
                    var read = 0L
                    var total = 1L
                    var reported = 0f
                    tmp.delete()
                    var attempt = 0
                    while (true) {
                        try {
                            val req = Request.Builder().url("${rd.url}/index-v2.json").header("Accept-Encoding", "identity")
                                .apply { if (read > 0) header("Range", "bytes=$read-") }.build()
                            http.newCall(req).execute().use { r ->
                                check(r.isSuccessful) { t("${rd.name} indeksi alınamadı: ${r.code}", "Could not fetch the ${rd.name} index: ${r.code}") }
                                if (read > 0 && r.code != 206) { read = 0; tmp.delete() }   // the server ignored the range: start over
                                val body = r.body!!
                                if (read == 0L) total = body.contentLength().coerceAtLeast(1)
                                java.io.FileOutputStream(tmp, read > 0).use { o ->
                                    body.byteStream().use { i ->
                                        val buf = ByteArray(64 * 1024)
                                        while (true) {
                                            val n = i.read(buf); if (n < 0) break
                                            o.write(buf, 0, n); read += n
                                            val progress = (read.toFloat() / total).coerceAtMost(0.9f)
                                            if (progress - reported >= 0.01f) {
                                                reported = progress
                                                reportProgress(progress)
                                            }
                                        }
                                    }
                                }
                            }
                            break
                        } catch (e: java.io.IOException) {
                            // no network at all (no name lookup, no route): not worth retrying now
                            if (e is java.net.UnknownHostException || ++attempt >= 5) throw e
                            kotlinx.coroutines.delay(1500L * attempt)
                        }
                    }
                    reportProgress(0.92f)
                    val isGz = tmp.inputStream().use { it.read() == 0x1f && it.read() == 0x8b }
                    val idx: IndexV2 = tmp.inputStream().buffered().let { raw ->
                        (if (isGz) GZIPInputStream(raw) else raw).use { json.decodeFromStream(IndexV2.serializer(), it) }
                    }
                    val list = idx.packages.mapNotNull { (pkg, p) -> toItem(pkg, p, rd) }
                    staged.writeText(json.encodeToString(ListSerializer(AppItem.serializer()), list))
                    try {
                        Files.move(staged.toPath(), cacheFile(c, rd).toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                    } catch (_: AtomicMoveNotSupportedException) {
                        Files.move(staged.toPath(), cacheFile(c, rd).toPath(), StandardCopyOption.REPLACE_EXISTING)
                    }
                    reportProgress(1f)
                    list
                } catch (e: CancellationException) {
                    throw e
                } catch (e: java.io.IOException) {
                    throw e   // the network (offline, dropped, site down): shown as a message, not kept in the error log
                } catch (e: Exception) {
                    CrashLog.record(c, "${rd.name} index refresh", e)
                    throw e
                } finally {
                    tmp.delete()
                    staged.delete()
                }
            }
        }
    }

    private fun <T> Map<String, T>.loc(): T? =
        this["tr"] ?: this["tr-TR"] ?: this["en-US"] ?: this["en"] ?: values.firstOrNull()

    private fun toItem(pkg: String, p: IndexPkg, r: RepoDef = MAIN_REPO): AppItem? {
        val m = p.metadata
        val abis = android.os.Build.SUPPORTED_ABIS.toSet()
        val fit = p.versions.values.filter { it.manifest.nativecode.isEmpty() || it.manifest.nativecode.any { n -> n in abis } }
        val best = fit.maxByOrNull { it.manifest.versionCode } ?: return null
        val name = m.name.loc() ?: return null
        fun pick(x: Map<String, List<IndexFile>>) = x["tr"] ?: x["en-US"] ?: x["en"] ?: x.values.firstOrNull() ?: emptyList()
        val shots = (pick(m.screenshots.phone) + pick(m.screenshots.sevenInch) + pick(m.screenshots.tenInch)).map { r.url + it.name }.distinct().take(12)
        return AppItem(
            pkg = pkg, name = name,
            summary = m.summary.loc().orEmpty(),
            description = m.description.loc().orEmpty(),
            icon = m.icon.loc()?.name?.let { r.url + it },
            categories = m.categories, added = m.added, updated = m.lastUpdated, license = m.license,
            apkUrl = r.url + best.file.name, apkSize = best.file.size, apkSha256 = best.file.sha256,
            versionName = best.manifest.versionName, versionCode = best.manifest.versionCode,
            ads = "Ads" in best.antiFeatures.keys, tracking = "Tracking" in best.antiFeatures.keys, nonFree = best.antiFeatures.keys.any { it.startsWith("NonFree") }, banner = m.featureGraphic.loc()?.name?.let { r.url + it }.orEmpty(), developer = m.authorName, tags = m.categories + listOfNotNull(r.name.takeIf { r.id != "fdroid" }), screenshots = shots, web = m.webSite.ifBlank { m.sourceCode },
            extra = best.whatsNew.loc()?.takeIf { it.isNotBlank() }?.let { mapOf("whatsNew" to it.take(1500)) } ?: emptyMap(),
        )
    }
}
