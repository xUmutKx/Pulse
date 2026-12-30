package com.umutk.pulse

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Start-up and manual update check against the latest GitHub release. Any failure (no network, rate limit) is silent. */
object Updates {
    private const val PREFS = "pulse_updates"
    private const val ENDPOINT = "https://api.github.com/repos/xUmutKx/Pulse/releases/latest"
    private const val CHANNEL = "pulse_app_updates"
    private const val NOTIFICATION_ID = 2049

    /** version is the tag without its "v"; url is the APK when the release has one, else the release page. */
    data class Release(val version: String, val notes: List<String>, val url: String, val sizeBytes: Long = 0L, /** A small update of the code alone ([Live]) instead of an APK. */ val live: Live.Patch? = null, /** The SHA-256 of the APK as GitHub gives it, or empty. */ val sha: String = "")

    fun installed(ctx: Context): String = runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName.orEmpty() }.getOrDefault("")

    /** True when remote is a higher dotted version than local ("0.10.117" > "0.10.116"). */
    fun newer(remote: String, local: String): Boolean {
        fun parts(v: String) = v.trimStart('v', 'V').substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val a = parts(remote); val b = parts(local)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    /** A whole release that is newer, else a small update for the APK that is installed, else the latest release as it is (nothing to do). */
    suspend fun look(ctx: Context): Release? {
        val r = fetch()
        if (r != null && newer(r.version, installed(ctx))) return r
        val p = Live.look(ctx) ?: return r
        return Release("${p.v} · ${p.n}", p.notes, "", p.size, p)
    }

    /** True when there is something to install in [r]. */
    fun fresh(ctx: Context, r: Release) = r.live != null || newer(r.version, installed(ctx))

    /** Reads the latest release now. Null when offline, on an error, or when the release has no tag. */
    suspend fun fetch(): Release? = withContext(Dispatchers.IO) {
        runCatching {
            val c = URL(ENDPOINT).openConnection() as HttpURLConnection
            try {
                c.connectTimeout = 10_000; c.readTimeout = 10_000
                c.setRequestProperty("Accept", "application/vnd.github+json")
                c.setRequestProperty("User-Agent", "Pulse")
                if (c.responseCode != 200) return@runCatching null
                read(JSONObject(c.inputStream.bufferedReader().use { it.readText() }))
            } finally { c.disconnect() }
        }.getOrNull()
    }

    /** The releases before the one installed that have an APK of this kind, newest first. */
    suspend fun older(ctx: Context): List<Release> = withContext(Dispatchers.IO) {
        runCatching {
            val c = URL(ENDPOINT.substringBeforeLast('/') + "?per_page=15").openConnection() as HttpURLConnection
            try {
                c.connectTimeout = 10_000; c.readTimeout = 15_000
                c.setRequestProperty("Accept", "application/vnd.github+json"); c.setRequestProperty("User-Agent", "Pulse")
                if (c.responseCode != 200) return@runCatching emptyList<Release>()
                val a = org.json.JSONArray(c.inputStream.bufferedReader().use { it.readText() }); val have = installed(ctx)
                (0 until a.length()).map { a.getJSONObject(it) }.filter { !it.optBoolean("draft") && !it.optBoolean("prerelease") && Regex("v[0-9][0-9.]*").matches(it.optString("tag_name")) }
                    .mapNotNull { read(it) }.filter { it.url.endsWith(".apk") && newer(have, it.version) }.take(8)
            } finally { c.disconnect() }
        }.getOrDefault(emptyList())
    }

    /** One release as GitHub describes it; null when it has no tag. */
    private fun read(j: JSONObject): Release? {
        val tag = j.optString("tag_name")
        if (tag.isEmpty()) return null
        val apk = j.optJSONArray("assets")?.let { a ->
            // each build updates to its own kind: the 32-bit APK to the next 32-bit APK (it was given the 64-bit one when the phone reported a 64-bit processor),
            // a 64-bit build to a 64-bit one; a 64-bit build on a phone with no 64-bit processor (it cannot run) still goes to the 32-bit APK
            val only32 = BuildConfig.ABI32 || (BuildConfig.STANDALONE.isEmpty() && android.os.Build.SUPPORTED_64_BIT_ABIS.isEmpty())
            val apks = (0 until a.length()).map { a.getJSONObject(it) }.filter { it.optString("name").endsWith(".apk") }
                .let { l -> if (BuildConfig.STANDALONE.isNotEmpty()) l else l.filter { it.optString("name").contains("32bit") == only32 }.ifEmpty { l } }
            // a release holds every build: Pulse (full, with Pulse AI), lite, mini, 32-bit and each app on its own. Each install takes the file of its own kind, by its exact
            // name: a full install was updated to the mini one before (the first name without "lite" in the list was taken, and the list is in name order)
            val ver = tag.trimStart('v', 'V')
            val want = when {
                BuildConfig.STANDALONE.isNotEmpty() -> "Pulse-${BuildConfig.STANDALONE}-$ver.apk"
                BuildConfig.SAFE -> "Pulse-$ver-mini.apk"
                only32 -> "Pulse-$ver-32bit.apk"
                BuildConfig.LOCAL_AI -> "Pulse-$ver.apk"
                else -> "Pulse-$ver-lite.apk"
            }
            val apk = apks.firstOrNull { it.optString("name") == want } ?: if (Regex("Pulse-[a-z]+-[0-9]").containsMatchIn(apks.joinToString { it.optString("name") })) null else
            (apks.firstOrNull { (it.optString("name").contains("lite") || it.optString("name").contains("32bit")) == !BuildConfig.LOCAL_AI && !it.optString("name").contains("android5") }
                // older releases held two builds: Android 12+ and the "android5" one; each phone gets its own
                ?: apks.firstOrNull { (android.os.Build.VERSION.SDK_INT >= 31) != it.optString("name").contains("android5") })
            Triple(apk?.optString("browser_download_url"), apk?.optLong("size") ?: 0L, apk?.optString("digest").orEmpty().takeIf { it.startsWith("sha256:") }?.substring(7).orEmpty())
        }
        // only this release's own notes: the lines under its heading up to the "Which file" part (the file list is not a note)
        val notes = j.optString("body").lines().let { l -> l.takeWhile { !it.trimStart().startsWith("### ") } }.filter { !it.trimStart().startsWith("## ") }
            .map { it.trim().trimStart('-', '*', ' ') }.filter { it.isNotEmpty() }.take(12)
        return Release(tag.trimStart('v', 'V'), notes, apk?.first?.takeUnless { it.isNullOrEmpty() } ?: j.optString("html_url"), apk?.second ?: 0L, sha = apk?.third.orEmpty())
    }

    /** Checks GitHub's latest release on each app start, and skips versions the user already dismissed. */
    suspend fun due(ctx: Context): Release? {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        withContext(Dispatchers.IO) { SelfUpdate.sweep(ctx) }
        val r = look(ctx) ?: return null
        if (!fresh(ctx, r) || r.version == p.getString("skip", null)) return null
        notifyAvailable(ctx, r)
        return r
    }

    fun notifyAvailable(ctx: Context, release: Release) {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (release.version == prefs.getString("skip", null) ||
            release.version == prefs.getString("notified", null) ||
            !fresh(ctx, release)
        ) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return
        if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                QuietChannel(CHANNEL, tr("App updates", "Uygulama güncellemeleri"), NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val open = PendingIntent.getActivity(
            ctx, NOTIFICATION_ID,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        // an APK is fetched in the background (a receiver; an activity started from a notification's broadcast is blocked on Android 12+), a release page opens directly
        val download = if (release.live != null || release.url.contains(".apk", ignoreCase = true)) PendingIntent.getBroadcast(
            ctx, NOTIFICATION_ID + 1,
            Intent(ctx, UpdateDownloadReceiver::class.java)
                .putExtra("version", release.version).putExtra("live", release.live != null)
                .putExtra("url", release.url)
                .putExtra("size", release.sizeBytes).putExtra("sha", release.sha),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        ) else PendingIntent.getActivity(
            ctx, NOTIFICATION_ID + 1,
            Intent(Intent.ACTION_VIEW, Uri.parse(release.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        nm.notify(
            NOTIFICATION_ID,
            NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_notif_download)
                .setContentTitle(if (release.live != null) tr("Update available (${kb(release.sizeBytes)})", "Güncelleme mevcut (${kb(release.sizeBytes)})") else tr("Pulse ${release.version} is available", "Pulse ${release.version} hazır"))
                .setContentText(release.notes.firstOrNull() ?: tr("A new version is ready to download.", "Yeni sürüm indirilmeye hazır."))
                .setContentIntent(open)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .addAction(R.drawable.ic_notif_download, if (release.live != null) tr("Update", "Güncelle") else tr("Download", "İndir"), download)
                .build()
        )
        prefs.edit().putString("notified", release.version).apply()
    }

    fun kb(n: Long) = if (n >= 1_000_000) "%.1f MB".format(n / 1e6) else "${(n / 1000).coerceAtLeast(1)} KB"

    fun schedule(ctx: Context) {
        val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(6, java.util.concurrent.TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(ctx.applicationContext).enqueueUniquePeriodicWork(
            "pulse_release_update_check", ExistingPeriodicWorkPolicy.KEEP, request
        )
    }

    fun skip(ctx: Context, version: String) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("skip", version).apply()
    }

    fun dismissAvailable(ctx: Context) {
        ctx.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }
}

class UpdateDownloadReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val version = intent?.getStringExtra("version")?.takeIf { it.isNotBlank() } ?: return
        if (intent.getBooleanExtra("live", false)) {
            Updates.dismissAvailable(context)
            val app = context.applicationContext; val done = goAsync()
            kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch { try { Live.look(app)?.let { Live.start(app, it) } } finally { done.finish() } }
            return
        }
        val url = intent.getStringExtra("url")?.takeIf { it.startsWith("https://") } ?: return
        Updates.dismissAvailable(context)
        if (url.contains(".apk", ignoreCase = true)) SelfUpdate.start(context, version, url, intent.getLongExtra("size", 0L), intent.getStringExtra("sha").orEmpty())
        else runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}

/**
 * Downloads a Pulse release APK and installs it. The download runs off the main thread (it ran on it before and the app froze on "Download"),
 * with its bar in the notification shade and in the update window.
 * With root it installs silently: a detached root shell runs `pm install` (Pulse is stopped by its own update, the shell goes on) and opens Pulse again.
 * Without root (or when the silent install fails) the system install screen opens right away; a "tap to install" notification stays for when
 * Android does not let a background app open it.
 */
object SelfUpdate {
    private const val CHANNEL = "pulse_app_updates"
    private const val NOTE = 2052
    private const val APK_MIME = "application/vnd.android.package-archive"
    private const val LOG = "/data/local/tmp/pulse_self_update.log"

    /** 0..1 while the APK downloads, null when nothing runs. */
    val progress = kotlinx.coroutines.flow.MutableStateFlow<Float?>(null)
    /** What happened last ("" = nothing to say). */
    val message = kotlinx.coroutines.flow.MutableStateFlow("")
    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
    @Volatile private var job: kotlinx.coroutines.Job? = null

    val running: Boolean get() = job?.isActive == true

    /** Shared storage (Pulse's own folder in Android/data): every root mount view and the system installer can read it, unlike the private cache. */
    fun dir(c: Context): java.io.File = java.io.File(c.externalCacheDir ?: c.cacheDir, "updates")

    /** An older version, from [kept] or from the net; [root] puts it over this one, without it Pulse has to be removed first. */
    fun back(c: Context, r: Updates.Release, kept: java.io.File?, root: Boolean) {
        val app = c.applicationContext
        if (running) return
        job = scope.launch {
            try {
                message.value = ""; progress.value = 0f
                val file = kept ?: java.io.File(dir(app), "Pulse-${r.version}.apk").also { f -> f.parentFile?.mkdirs(); f.delete(); com.umutk.pulse.features.Downloads.fetchFile(app, r.url, f, r.sizeBytes) { p -> progress.value = p } }
                try { Versions.check(app, file, r.sizeBytes, r.sha) } catch (e: Exception) { if (kept == null) file.delete(); throw e }
                // the version one leaves is not offered again by itself
                Updates.skip(app, Updates.installed(app))
                if (root) install(app, file, r.version, down = true) else { Versions.removeFirst(app, file, r.version); message.value = "" }
            } catch (e: kotlinx.coroutines.CancellationException) { throw e
            } catch (e: Exception) { message.value = tr("Failed: ", "Olmadı: ") + (e.message ?: e.javaClass.simpleName)
            } finally { progress.value = null }
        }
    }

    fun start(c: Context, version: String, url: String, size: Long, sha: String = "") {
        val app = c.applicationContext
        if (running) return
        Updates.skip(app, version)
        job = scope.launch {
            val file = java.io.File(dir(app), "Pulse-$version.apk")
            try {
                message.value = ""
                progress.value = 0f
                file.parentFile?.mkdirs(); file.delete()
                var shown = -1
                note(app, version, 0)
                com.umutk.pulse.features.Downloads.fetchFile(app, url, file, size) { p ->
                    progress.value = p
                    val pct = (p * 100).toInt()
                    if (pct != shown && (pct - shown >= 2 || pct == 100)) { shown = pct; note(app, version, pct) }
                }
                progress.value = 1f
                Versions.check(app, file, size, sha)
                install(app, file, version)
            } catch (e: kotlinx.coroutines.CancellationException) {
                file.delete(); cancelNote(app); throw e
            } catch (e: Exception) {
                file.delete()
                val why = e.message ?: e.javaClass.simpleName
                message.value = tr("Update download failed: $why", "Güncelleme indirilemedi: $why")
                done(app, message.value, null)
            } finally {
                progress.value = null
            }
        }
    }

    private suspend fun install(c: Context, file: java.io.File, version: String, down: Boolean = false) {
        // the APK that runs now is kept, for the way back
        val old = if (down) null else Versions.keep(c)
        if (BuildConfig.ROOT_ALLOWED && Shell.root == null) runCatching { Shell.detectRoot() }
        if (BuildConfig.ROOT_ALLOWED && Shell.root == true) {
            message.value = tr("Installing Pulse $version…", "Pulse $version kuruluyor…")
            note(c, version, -1)
            val main = "${c.packageName}/${MainActivity::class.java.name}"
            fun q(s: String) = "'" + s.replace("'", "'\\''") + "'"
            // detached (setsid) so it outlives Pulse, which pm stops while it replaces it; the result goes to a log Pulse reads while it still runs
            val inner = "cat ${q(file.path)} | pm install -r ${if (down) "-d " else ""}-S ${file.length()} > $LOG 2>&1; " +
                "if grep -q Success $LOG; then ${if (down) "" else "rm -f ${q(file.path)}; "}${Versions.guard(c, old, main, ::q)}; fi"
            Shell.runRoot("rm -f $LOG; setsid sh -c ${q(inner)} </dev/null >/dev/null 2>&1 &")
            // a failure comes back here (a success stops this process)
            repeat(180) {
                kotlinx.coroutines.delay(1000)
                val out = Shell.runRoot("cat $LOG 2>/dev/null").trim()
                if (out.contains("Failure") || out.contains("Error", ignoreCase = true) || out.contains("Exception")) {
                    // Android's own screen refuses an older version, so it is no help here
                    if (down) { message.value = tr("Failed: ", "Olmadı: ") + out.take(160); return }
                    message.value = tr("Silent install failed (${out.take(120)}); opening the system installer", "Sessiz kurulum olmadı (${out.take(120)}); sistem kurucusu açılıyor")
                    systemInstall(c, file, version)
                    return
                }
                if (out.contains("Success")) return
            }
            if (down) { message.value = tr("Failed: no answer", "Olmadı: yanıt gelmedi"); return }
            systemInstall(c, file, version)
            return
        }
        systemInstall(c, file, version)
    }

    /** The phone's own install screen for [file]; also a notification that opens it, for when a background start is refused. */
    private suspend fun systemInstall(c: Context, file: java.io.File, version: String) = withContext(Dispatchers.Main) {
        val uri = androidx.core.content.FileProvider.getUriForFile(c, "${c.packageName}.files", file)
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, APK_MIME)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        // "Install unknown apps" off for Pulse: its switch first (the installer refuses silently otherwise)
        val first = if (BuildConfig.APK_INSTALL && Build.VERSION.SDK_INT >= 26 && !c.packageManager.canRequestPackageInstalls())
            Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${c.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        else view
        runCatching { c.startActivity(first) }
        message.value = if (first === view) "" else tr("Allow Pulse to install apps, then tap the notification", "Pulse'a uygulama kurma izni verin, sonra bildirime dokunun")
        done(c, tr("Pulse $version is downloaded", "Pulse $version indirildi"), view)
    }

    private fun channel(c: Context) {
        if (Build.VERSION.SDK_INT >= 26) c.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(QuietChannel(CHANNEL, tr("App updates", "Uygulama güncellemeleri"), NotificationManager.IMPORTANCE_DEFAULT))
    }

    private fun allowed(c: Context) = NotificationManagerCompat.from(c).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(c, android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED)

    /** The bar in the shade: [pct] 0..100, or -1 while installing. */
    @android.annotation.SuppressLint("MissingPermission")
    private fun note(c: Context, version: String, pct: Int) {
        if (!allowed(c)) return
        channel(c)
        val b = NotificationCompat.Builder(c, CHANNEL).setSmallIcon(R.drawable.ic_notif_download)
            .setContentTitle(if (pct < 0) tr("Installing Pulse $version", "Pulse $version kuruluyor") else tr("Downloading Pulse $version", "Pulse $version indiriliyor"))
            .setContentText(if (pct < 0) "" else "$pct%")
            .setOngoing(true).setOnlyAlertOnce(true).setSilent(true)
            .setProgress(100, pct.coerceAtLeast(0), pct < 0)
        runCatching { NotificationManagerCompat.from(c).notify(NOTE, b.build()) }
    }

    private fun cancelNote(c: Context) = runCatching { NotificationManagerCompat.from(c).cancel(NOTE) }

    /** The end: [tap] opens the installer (null for a failure, which only says what went wrong). */
    @android.annotation.SuppressLint("MissingPermission")
    private fun done(c: Context, title: String, tap: Intent?) {
        cancelNote(c)
        if (!allowed(c)) return
        channel(c)
        val b = NotificationCompat.Builder(c, CHANNEL).setSmallIcon(R.drawable.ic_notif_download_done)
            .setContentTitle(title).setAutoCancel(true)
        if (tap != null) {
            val pi = PendingIntent.getActivity(c, NOTE, tap, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            b.setContentText(tr("Tap to install", "Kurmak için dokunun")).setContentIntent(pi).addAction(R.drawable.ic_notif_download_done, tr("Install", "Kur"), pi)
        } else b.setContentText(message.value)
        runCatching { NotificationManagerCompat.from(c).notify(NOTE, b.build()) }
    }

    /** Update APKs left from earlier versions (the installed one or older) are deleted: they took space after every update. */
    fun sweep(c: Context) {
        val have = Updates.installed(c)
        if (running) return
        for (d in listOf(dir(c), java.io.File(c.cacheDir, "updates"), runCatching { PulseDirs.updates() }.getOrNull())) {
            d?.listFiles()?.forEach { f ->
                val v = Regex("^Pulse-(?:[a-z]+-)?([0-9][0-9.]*)").find(f.name)?.groupValues?.get(1)?.trimEnd('.')
                if (f.isFile && f.name.endsWith(".apk") && v != null && !Updates.newer(v, have)) runCatching { f.delete() }
            }
        }
    }
}

class UpdateCheckWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        com.umutk.pulse.features.PulseDiag.wake(applicationContext, "Update check")
        val release = Updates.look(applicationContext) ?: return Result.retry()
        Updates.notifyAvailable(applicationContext, release)
        return Result.success()
    }
}

/** Start-up popup: shown once the splash and welcome are done, only when a newer release exists. */
@Composable
fun UpdatePrompt() {
    val ctx = LocalContext.current
    var rel by remember { mutableStateOf<Updates.Release?>(null) }
    LaunchedEffect(Unit) { rel = Updates.due(ctx) }
    rel?.let { r -> UpdateDialog(r) { rel = null } }
}

/** The "New update available" window: the Pulse icon, the version, the first notes; Download fetches the APK in the background and installs it (silently with root). */
@Composable
fun UpdateDialog(r: Updates.Release, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val w = LocalWindowLook.current
    val progress by SelfUpdate.progress.collectAsState()
    val msg by SelfUpdate.message.collectAsState()
    val downloading = progress != null
    val ready by Live.ready.collectAsState()
    fun close() { Updates.skip(ctx, r.version); onDone() }
    WinAlert(
        onDismissRequest = { if (!downloading) close() else onDone() },
        title = { Text(tr("New update available", "Yeni güncelleme var"), color = w.text) },
        text = {
            // the notes can be long: the window scrolls (it did not, and the buttons went off the screen)
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(rememberLauncherLogo(), null, Modifier.size(64.dp))
                Text("Pulse ${r.version}", color = w.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                if (r.live != null) Text(Updates.kb(r.sizeBytes), color = w.sub, fontSize = 12.sp)
                r.notes.forEach { Text("•  $it", color = w.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp)) }
                progress?.let { p ->
                    androidx.compose.material3.LinearProgressIndicator(progress = { p }, modifier = Modifier.padding(top = 12.dp))
                    Text(tr("Downloading update… ${(p * 100).toInt()}%", "Güncelleme indiriliyor… ${(p * 100).toInt()}%"), color = w.sub, fontSize = 12.sp)
                }
                if (msg.isNotEmpty()) Text(msg, color = w.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            }
        },
        confirmButton = {
            PButton(if (downloading) tr("Hide", "Gizle") else if (r.live != null) (if (ready) tr("Restart", "Yeniden başlat") else tr("Update", "Güncelle")) else tr("Download and install", "İndir ve kur")) {
                // the download goes on in the background with its bar in the notification shade
                if (downloading) { onDone(); return@PButton }
                if (r.live != null) { if (ready) Live.restart(ctx) else { Updates.dismissAvailable(ctx); Live.start(ctx, r.live) } }
                else if (!r.url.contains(".apk", ignoreCase = true)) {
                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    close()
                } else {
                    Updates.dismissAvailable(ctx)
                    SelfUpdate.start(ctx, r.version, r.url, r.sizeBytes, r.sha)
                }
            }
        },
        dismissButton = { PButton(tr("Later", "Sonra")) { if (!downloading) close() else onDone() } },
    )
}
