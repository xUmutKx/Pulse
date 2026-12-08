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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
    data class Release(val version: String, val notes: List<String>, val url: String, val sizeBytes: Long = 0L)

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

    /** Reads the latest release now. Null when offline, on an error, or when the release has no tag. */
    suspend fun fetch(): Release? = withContext(Dispatchers.IO) {
        runCatching {
            val c = URL(ENDPOINT).openConnection() as HttpURLConnection
            try {
                c.connectTimeout = 10_000; c.readTimeout = 10_000
                c.setRequestProperty("Accept", "application/vnd.github+json")
                c.setRequestProperty("User-Agent", "Pulse")
                if (c.responseCode != 200) return@runCatching null
                val j = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
                val tag = j.optString("tag_name")
                if (tag.isEmpty()) return@runCatching null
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
                    apk?.optString("browser_download_url") to (apk?.optLong("size") ?: 0L)
                }
                // only this release's own notes: the lines under its heading up to the "Which file" part (the file list is not a note)
                val notes = j.optString("body").lines().let { l -> l.takeWhile { !it.trimStart().startsWith("### ") } }.filter { !it.trimStart().startsWith("## ") }
                    .map { it.trim().trimStart('-', '*', ' ') }.filter { it.isNotEmpty() }.take(12)
                Release(tag.trimStart('v', 'V'), notes, apk?.first?.takeUnless { it.isNullOrEmpty() } ?: j.optString("html_url"), apk?.second ?: 0L)
            } finally { c.disconnect() }
        }.getOrNull()
    }

    /** Checks GitHub's latest release on each app start, and skips versions the user already dismissed. */
    suspend fun due(ctx: Context): Release? {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val r = fetch() ?: return null
        if (!newer(r.version, installed(ctx)) || r.version == p.getString("skip", null)) return null
        notifyAvailable(ctx, r)
        return r
    }

    fun notifyAvailable(ctx: Context, release: Release) {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (release.version == prefs.getString("skip", null) ||
            release.version == prefs.getString("notified", null) ||
            !newer(release.version, installed(ctx))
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
        val download = PendingIntent.getBroadcast(
            ctx, NOTIFICATION_ID + 1,
            Intent(ctx, UpdateDownloadReceiver::class.java)
                .putExtra("version", release.version)
                .putExtra("url", release.url),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        nm.notify(
            NOTIFICATION_ID,
            NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_notif_download)
                .setContentTitle(tr("Pulse ${release.version} is available", "Pulse ${release.version} hazır"))
                .setContentText(release.notes.firstOrNull() ?: tr("A new version is ready to download.", "Yeni sürüm indirilmeye hazır."))
                .setContentIntent(open)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .addAction(R.drawable.ic_notif_download, tr("Download", "İndir"), download)
                .build()
        )
        prefs.edit().putString("notified", release.version).apply()
    }

    fun schedule(ctx: Context) {
        val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(12, java.util.concurrent.TimeUnit.HOURS)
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
        val url = intent.getStringExtra("url")?.takeIf { it.startsWith("https://") } ?: return
        Updates.skip(context, version)
        if (url.endsWith(".apk", ignoreCase = true)) {
            com.umutk.pulse.features.Downloads.add(
                context, url, "Pulse-$version", into = com.umutk.pulse.PulseDirs.updates()
            )
        } else {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
        Updates.dismissAvailable(context)
    }
}

class UpdateCheckWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        com.umutk.pulse.features.PulseDiag.wake(applicationContext, "Update check")
        val release = Updates.fetch() ?: return Result.retry()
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

/** The "New update available" window: the Pulse icon, the version, the first notes; Download opens the APK or the release page. */
@Composable
fun UpdateDialog(r: Updates.Release, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val w = LocalWindowLook.current
    val scope = rememberCoroutineScope()
    var downloading by remember(r) { mutableStateOf(false) }
    var progress by remember(r) { mutableStateOf(0f) }
    var error by remember(r) { mutableStateOf<String?>(null) }
    fun close() { Updates.skip(ctx, r.version); onDone() }
    WinAlert(
        onDismissRequest = { if (!downloading) close() },
        title = { Text(tr("New update available", "Yeni güncelleme var"), color = w.text) },
        text = {
            // the notes can be long: the window scrolls (it did not, and the buttons went off the screen)
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(rememberLauncherLogo(), null, Modifier.size(64.dp))
                Text("Pulse ${r.version}", color = w.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                r.notes.forEach { Text("•  $it", color = w.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp)) }
                if (downloading) {
                    androidx.compose.material3.LinearProgressIndicator(progress = { progress }, modifier = Modifier.padding(top = 12.dp))
                    Text(tr("Downloading update… ${(progress * 100).toInt()}%", "Güncelleme indiriliyor… ${(progress * 100).toInt()}%"), color = w.sub, fontSize = 12.sp)
                }
                error?.let { Text(it, color = w.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)) }
            }
        },
        confirmButton = {
            PButton(if (downloading) tr("Downloading…", "İndiriliyor…") else tr("Download and install", "İndir ve kur")) {
                if (downloading) return@PButton
                if (!r.url.contains(".apk", ignoreCase = true)) {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    close()
                } else {
                    downloading = true
                    progress = 0f
                    error = null
                    scope.launch {
                        try {
                            val file = java.io.File(ctx.cacheDir, "updates/Pulse-${r.version}.apk")
                            file.parentFile?.mkdirs()
                            file.delete()
                            com.umutk.pulse.features.Downloads.fetchFile(ctx, r.url, file, r.sizeBytes) { progress = it }
                            if (BuildConfig.APK_INSTALL && !BuildConfig.SAFE) {
                                com.umutk.pulse.features.Downloads.openFile(ctx, file)
                            } else {
                                val uri = androidx.core.content.FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", file)
                                ctx.startActivity(
                                    Intent(Intent.ACTION_VIEW)
                                        .setDataAndType(uri, "application/vnd.android.package-archive")
                                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                            Updates.dismissAvailable(ctx)
                            onDone()
                        } catch (e: Exception) {
                            error = tr("Update download failed: ${e.message ?: e.javaClass.simpleName}", "Güncelleme indirilemedi: ${e.message ?: e.javaClass.simpleName}")
                            downloading = false
                        }
                    }
                }
            }
        },
        dismissButton = { PButton(tr("Later", "Sonra")) { if (!downloading) close() } },
    )
}
