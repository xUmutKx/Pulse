package com.umutk.pulse.features

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PCard
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** What the app-info page shows above the lists: usage, storage, where it came from. Read on IO. */
internal class AppOverview(
    val versionCode: Long, val installer: String?, val firstInstall: Long, val lastUpdate: Long, val target: Int, val min: Int, val uid: Int,
    val apkBytes: Long, val dataDir: String, val notifications: Boolean?, val granted: List<String>, val enabled: Boolean,
    val usageAccess: Boolean, val mobile: Long, val wifi: Long, val days: List<Long>, val screenMs: Long, val screenDays: List<Long>,
    val appBytes: Long, val dataBytes: Long, val cacheBytes: Long, val lastUsed: Long,
)

private const val DAY = 86_400_000L

internal fun loadOverview(ctx: Context, pkg: String): AppOverview {
    val pm = ctx.packageManager
    val pi = pm.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS or PackageManager.MATCH_UNINSTALLED_PACKAGES)
    val ai = pi.applicationInfo!!
    val code = if (android.os.Build.VERSION.SDK_INT >= 28) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()
    val installer = runCatching {
        val p = if (android.os.Build.VERSION.SDK_INT >= 30) pm.getInstallSourceInfo(pkg).installingPackageName else @Suppress("DEPRECATION") pm.getInstallerPackageName(pkg)
        p?.let { runCatching { pm.getApplicationLabel(pm.getApplicationInfo(it, 0)).toString() }.getOrDefault(it) }
    }.getOrNull()
    val perms = pi.requestedPermissions.orEmpty(); val flags = pi.requestedPermissionsFlags ?: IntArray(0)
    val granted = perms.indices.filter { i -> flags.getOrElse(i) { 0 } and android.content.pm.PackageInfo.REQUESTED_PERMISSION_GRANTED != 0 }.map { perms[it] }
    // the "dangerous" ones a person knows by name (camera, location …): the others are plain technical rights
    val named = granted.filter { p -> runCatching { pm.getPermissionInfo(p, 0).protection == android.content.pm.PermissionInfo.PROTECTION_DANGEROUS }.getOrDefault(false) }
    val notif = if (android.os.Build.VERSION.SDK_INT >= 33) "android.permission.POST_NOTIFICATIONS".let { it !in perms || it in granted } else null
    val ops = ctx.getSystemService(android.app.AppOpsManager::class.java)
    val access = runCatching {
        @Suppress("DEPRECATION") ops.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), ctx.packageName) == android.app.AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)
    val now = System.currentTimeMillis()
    val dayStart = java.util.Calendar.getInstance().apply { set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }.timeInMillis
    val weekStart = dayStart - 6 * DAY
    var mobile = 0L; var wifi = 0L; val days = LongArray(7)
    var screen = 0L; val screenDays = LongArray(7); var lastUsed = 0L
    var appB = 0L; var dataB = 0L; var cacheB = 0L
    if (access) {
        runCatching {
            val nsm = ctx.getSystemService(android.app.usage.NetworkStatsManager::class.java)
            for (type in intArrayOf(android.net.ConnectivityManager.TYPE_MOBILE, android.net.ConnectivityManager.TYPE_WIFI)) runCatching {
                val st = nsm.queryDetailsForUid(type, null, now - 30 * DAY, now, ai.uid)
                val b = android.app.usage.NetworkStats.Bucket()
                while (st.hasNextBucket()) {
                    st.getNextBucket(b); val n = b.rxBytes + b.txBytes
                    if (type == android.net.ConnectivityManager.TYPE_MOBILE) mobile += n else wifi += n
                    val d = ((b.startTimeStamp - weekStart) / DAY).toInt()
                    if (d in 0..6) days[d] += n
                }
                st.close()
            }
        }
        runCatching {
            val usm = ctx.getSystemService(android.app.usage.UsageStatsManager::class.java)
            usm.queryUsageStats(android.app.usage.UsageStatsManager.INTERVAL_DAILY, weekStart, now).filter { it.packageName == pkg }.forEach { u ->
                val d = ((u.firstTimeStamp - weekStart + DAY / 2) / DAY).toInt().coerceIn(0, 6)
                screenDays[d] += u.totalTimeInForeground; screen += u.totalTimeInForeground; lastUsed = maxOf(lastUsed, u.lastTimeUsed)
            }
        }
        if (android.os.Build.VERSION.SDK_INT >= 26) runCatching {
            val ssm = ctx.getSystemService(android.app.usage.StorageStatsManager::class.java)
            val s = ssm.queryStatsForPackage(android.os.storage.StorageManager.UUID_DEFAULT, pkg, android.os.Process.myUserHandle())
            appB = s.appBytes; dataB = s.dataBytes; cacheB = s.cacheBytes
        }
    }
    val apk = (listOf(ai.sourceDir) + ai.splitSourceDirs.orEmpty()).sumOf { runCatching { java.io.File(it).length() }.getOrDefault(0L) }
    return AppOverview(code, installer, pi.firstInstallTime, pi.lastUpdateTime, ai.targetSdkVersion, if (android.os.Build.VERSION.SDK_INT >= 24) ai.minSdkVersion else 0, ai.uid,
        apk, ai.dataDir.orEmpty(), notif, named.map { it.substringAfterLast('.') }, ai.enabled, access, mobile, wifi, days.toList(), screen, screenDays.toList(), appB, dataB, cacheB, lastUsed)
}

internal fun bytes(n: Long): String = when {
    n >= 1L shl 30 -> "%.2f GB".format(n / (1L shl 30).toDouble())
    n >= 1L shl 20 -> "%.1f MB".format(n / (1L shl 20).toDouble())
    n >= 1L shl 10 -> "%.0f KB".format(n / 1024.0)
    else -> "$n B"
}

private fun dur(ms: Long): String { val m = ms / 60_000; return if (m >= 60) tr("${m / 60} h ${m % 60} min", "${m / 60} sa ${m % 60} dk") else tr("$m min", "$m dk") }

/** The big top of the page: the app's icon, name, version and package (as the system's own app info). */
@Composable
internal fun AppInfoHeader(pkg: String, label: String, version: String, o: AppOverview?, onIcon: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onIcon)) { com.umutk.pulse.AppIcon(pkg, 60.dp) }
        Column(Modifier.weight(1f).padding(start = 16.dp)) {
            Text(label, color = T.text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(tr("Installed ", "Yüklü ") + version + (o?.let { " (${it.versionCode})" } ?: ""), color = T.sub, fontSize = 13.sp)
            Text(pkg, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun InfoGroup(title: String, content: @Composable () -> Unit) {
    Text(title, color = T.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp, top = 10.dp, bottom = 2.dp))
    // a light accent tint, half see-through, in place of the flat grey card
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(T.text.copy(alpha = .05f)).border(1.dp, T.text.copy(alpha = .08f), RoundedCornerShape(24.dp))
        .padding(horizontal = 12.dp, vertical = 6.dp)) { content() }
}

/** A row of a group: an icon, its name and what it is now; a tap opens its page. */
@Composable
internal fun InfoRow(icon: String, title: String, value: String, onClick: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, T.text, 22.dp)
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(title, color = T.text, fontSize = 16.sp)
            if (value.isNotEmpty()) Text(value, color = T.sub, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke()
    }
}

/** Seven bars, one a day (today on the right). */
@Composable
internal fun WeekBars(values: List<Long>, label: (Long) -> String) {
    val max = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)
    val acc = T.text.copy(alpha = .75f); val track = T.text.copy(alpha = .08f)
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Canvas(Modifier.fillMaxWidth().height(70.dp)) {
            val n = values.size.coerceAtLeast(1); val gap = size.width * .04f; val w = (size.width - gap * (n - 1)) / n
            values.forEachIndexed { i, v ->
                val x = i * (w + gap)
                drawRoundRect(track, Offset(x, 0f), Size(w, size.height), CornerRadius(w / 4))
                val h = size.height * v / max.toFloat()
                if (h > 0f) drawRoundRect(acc.copy(alpha = if (i == n - 1) 1f else .65f), Offset(x, size.height - h), Size(w, h), CornerRadius(w / 4))
            }
        }
        val df = java.text.SimpleDateFormat("EEE", java.util.Locale.forLanguageTag(tr("en", "tr")))
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            values.indices.forEach { i -> Text(df.format(Date(System.currentTimeMillis() - (values.size - 1 - i) * DAY)), color = T.sub, fontSize = 10.sp, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
        }
        Text(tr("Most: ", "En çok: ") + label(values.maxOrNull() ?: 0L), color = T.sub, fontSize = 11.sp)
    }
}

/** The groups of the overview: privacy, defaults, usage, about. */
@Composable
internal fun AppInfoGroups(ctx: Context, pkg: String, o: AppOverview, links: Int, onPermissions: () -> Unit) {
    fun open(action: String, data: Boolean = true) = runCatching {
        ctx.startActivity((if (data) Intent(action, Uri.parse("package:$pkg")) else Intent(action).putExtra(Settings.EXTRA_APP_PACKAGE, pkg)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess || runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    // storage and battery open Pulse's own sheets (clear cache and data, background use), not the phone's Settings page
    var sheet by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    if (sheet == "storage") AppStorageSheet(pkg, o) { sheet = "" }
    if (sheet == "battery") AppBatterySheet(pkg) { sheet = "" }
    InfoGroup(tr("Privacy", "Gizlilik")) {
        InfoRow("notifications", tr("Notifications", "Bildirimler"), when (o.notifications) { true -> tr("Allowed", "İzin verildi"); false -> tr("Off", "Kapalı"); null -> "" }) { open(Settings.ACTION_APP_NOTIFICATION_SETTINGS, data = false) }
        InfoRow("lock", tr("Permissions", "İzinler"), o.granted.joinToString(", ") { it.lowercase().replace('_', ' ').replaceFirstChar { c -> c.uppercase() } }.ifEmpty { tr("None allowed", "İzin yok") }, onPermissions)
    }
    InfoGroup(tr("Defaults", "Varsayılanlar")) {
        InfoRow("link", tr("Open by default", "Varsayılan olarak aç"), if (links > 0) tr("$links links", "$links bağlantı") else tr("No links", "Bağlantı yok")) {
            if (android.os.Build.VERSION.SDK_INT >= 31) open(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS) else open(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        }
    }
    InfoGroup(tr("Usage", "Kullanım")) {
        if (!o.usageAccess) InfoRow("chart", tr("Usage access", "Kullanım erişimi"), tr("Needed for data, screen time and storage", "Veri, ekran süresi ve depolama için gerekli")) { open(Settings.ACTION_USAGE_ACCESS_SETTINGS, data = false) }
        else {
            InfoRow("storage", tr("Storage", "Depolama"), bytes(o.appBytes + o.dataBytes) + " · " + tr("app ", "uygulama ") + bytes(o.appBytes) + " · " + tr("data ", "veri ") + bytes(o.dataBytes) + " · " + tr("cache ", "önbellek ") + bytes(o.cacheBytes)) {
                sheet = "storage"
            }
            InfoRow("signal", tr("Mobile data", "Mobil veri"), bytes(o.mobile) + tr(" in 30 days", " (30 gün)"))
            InfoRow("wifi", "Wi-Fi", bytes(o.wifi) + tr(" in 30 days", " (30 gün)"))
            WeekBars(o.days) { bytes(it) }
            InfoRow("clock", tr("Screen time", "Ekran süresi"), dur(o.screenMs) + tr(" this week", " (bu hafta)") +
                (if (o.lastUsed > 0) " · " + tr("last used ", "son kullanım ") + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(o.lastUsed)) else ""))
            WeekBars(o.screenDays) { dur(it) }
            InfoRow("batteryFull", tr("Battery", "Pil"), tr("Usage and background limits", "Kullanım ve arka plan sınırları")) {
                sheet = "battery"
            }
        }
    }
    InfoGroup(tr("About", "Hakkında")) {
        val df = DateFormat.getDateInstance(DateFormat.MEDIUM)
        InfoRow("download", tr("Installed from", "Yükleme kaynağı"), o.installer ?: tr("Unknown", "Bilinmiyor"))
        InfoRow("calendar", tr("Installed / updated", "Yüklendi / güncellendi"), df.format(Date(o.firstInstall)) + " · " + df.format(Date(o.lastUpdate)))
        InfoRow("apkPackage", "APK", bytes(o.apkBytes) + " · Android ${o.min}–${o.target} · UID ${o.uid}")
        InfoRow("folder", tr("Data folder", "Veri klasörü"), o.dataDir)
    }
}

/** The floating bar at the bottom: open, uninstall, force stop (as the system's app info). */
@Composable
internal fun AppInfoPill(modifier: Modifier, canUninstall: Boolean, onOpen: () -> Unit, onUninstall: () -> Unit, onStop: () -> Unit) {
    // a thin bar, pure black on the dark looks (no thick blurred slab, no colour): a hairline edge keeps it apart from the rows under it
    val dark = T.bg.red + T.bg.green + T.bg.blue < 0.6f
    val bg = if (dark) Color.Black else T.panel
    val shape = RoundedCornerShape(26.dp)
    Row(modifier.fillMaxWidth().padding(horizontal = 32.dp).clip(shape).background(bg)
        .border(0.5.dp, T.text.copy(alpha = .16f), shape)
        .padding(horizontal = 6.dp, vertical = 2.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        @Composable fun b(icon: String, text: String, tint: Color, f: () -> Unit) {
            Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).clickable(onClick = f).padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PIcon(icon, T.text, 20.dp); Spacer(Modifier.height(2.dp)); Text(text, color = T.text, fontSize = 11.sp, maxLines = 1)
            }
        }
        b("open", tr("Open", "Aç"), T.text, onOpen)
        if (canUninstall) b("delete", tr("Uninstall", "Kaldır"), T.text, onUninstall)
        b("forceStop", tr("Force stop", "Durdur"), T.text, onStop)
    }
}

private fun Color.compositeOver(bg: Color): Color { val a = alpha; return Color(red * a + bg.red * (1 - a), green * a + bg.green * (1 - a), blue * a + bg.blue * (1 - a), 1f) }


/** Storage of one app in Pulse's own sheet: the sizes, and clearing the cache or all data (root or Shizuku), not the phone's Settings page. */
@Composable
private fun AppStorageSheet(pkg: String, o: AppOverview, close: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var note by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    var askData by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val P = com.umutk.pulse.extras.blackout.Privilege
    fun shell(cmd: String, done: String) = scope.launch {
        val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) runCatching { P.detect() }
            if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) false else { P.run(cmd); true }
        }
        note = if (ok) done else tr("Needs root or Shizuku.", "Root ya da Shizuku gerekir.")
    }
    InfoSheet(tr("Storage", "Depolama"), close) {
        InfoRow("apkPackage", tr("App", "Uygulama"), bytes(o.appBytes))
        InfoRow("folder", tr("User data", "Kullanıcı verisi"), bytes(o.dataBytes))
        InfoRow("clean", tr("Cache", "Önbellek"), bytes(o.cacheBytes))
        InfoRow("storage", tr("Total", "Toplam"), bytes(o.appBytes + o.dataBytes))
        if (note.isNotEmpty()) Text(note, color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(vertical = 4.dp))
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            com.umutk.pulse.PButton(tr("Clear cache", "Önbelleği temizle"), compact = true) {
                shell("pm clear --cache-only $pkg 2>/dev/null || rm -rf /data/data/$pkg/cache/* /data/data/$pkg/code_cache/* /sdcard/Android/data/$pkg/cache/*", tr("Cache cleared", "Önbellek temizlendi"))
            }
            if (pkg != ctx.packageName) com.umutk.pulse.PButton(tr("Clear data", "Verileri sil"), danger = true, compact = true) { askData = true }
        }
    }
    if (askData) com.umutk.pulse.WinAlert(
        onDismissRequest = { askData = false },
        title = { Text(tr("Delete all data of this app?", "Bu uygulamanın tüm verileri silinsin mi?"), color = T.text) },
        text = { Text(tr("Its files, settings, accounts and sign-ins are deleted. This cannot be undone.", "Dosyaları, ayarları, hesapları ve oturumları silinir. Geri alınamaz."), color = T.sub) },
        confirmButton = { com.umutk.pulse.PButton(tr("Delete", "Sil"), danger = true) { askData = false; shell("pm clear $pkg", tr("Data deleted", "Veriler silindi")) } },
        dismissButton = { com.umutk.pulse.PButton(tr("Cancel", "İptal")) { askData = false } },
    )
}

/** Background use of one app in Pulse's own sheet: unrestricted, optimised or restricted, as the phone's battery page offers (root or Shizuku). */
@Composable
private fun AppBatterySheet(pkg: String, close: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val P = com.umutk.pulse.extras.blackout.Privilege
    fun read(): Int {
        val pmgr = ctx.getSystemService(android.os.PowerManager::class.java)
        if (runCatching { pmgr?.isIgnoringBatteryOptimizations(pkg) == true }.getOrDefault(false)) return 0
        val restricted = runCatching {
            val ops = ctx.getSystemService(android.app.AppOpsManager::class.java)
            val uid = ctx.packageManager.getApplicationInfo(pkg, 0).uid
            @Suppress("DEPRECATION") ops.checkOpNoThrow("android:run_any_in_background", uid, pkg) == android.app.AppOpsManager.MODE_IGNORED
        }.getOrDefault(false)
        return if (restricted) 2 else 1
    }
    var mode by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(read()) }
    var note by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    val names = listOf(
        tr("Unrestricted", "Kısıtlanmamış") to tr("Runs in the background without limits.", "Arka planda sınırsız çalışır."),
        tr("Optimised", "Optimize edilmiş") to tr("Android limits it when it is not used (default).", "Kullanılmadığında Android sınırlar (varsayılan)."),
        tr("Restricted", "Kısıtlanmış") to tr("Does not run in the background at all.", "Arka planda hiç çalışmaz."),
    )
    fun set(m: Int) = scope.launch {
        val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) runCatching { P.detect() }
            if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) return@withContext false
            P.run(when (m) {
                0 -> "cmd deviceidle whitelist +$pkg; cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow"
                1 -> "cmd deviceidle whitelist -$pkg; cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow"
                else -> "cmd deviceidle whitelist -$pkg; cmd appops set $pkg RUN_ANY_IN_BACKGROUND ignore"
            })
            true
        }
        if (ok) { mode = read(); note = "" } else note = tr("Needs root or Shizuku.", "Root ya da Shizuku gerekir.")
    }
    InfoSheet(tr("Battery", "Pil"), close) {
        names.forEachIndexed { i, (n, d) ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { set(i) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                com.umutk.pulse.PRadio(mode == i) { set(i) }
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(n, color = T.text, fontSize = 15.sp)
                    Text(d, color = T.sub, fontSize = 12.sp)
                }
            }
        }
        if (note.isNotEmpty()) Text(note, color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(vertical = 4.dp))
    }
}

/** A plain sheet in the look's panel colour with a title and a Close button. */
@Composable
private fun InfoSheet(title: String, close: () -> Unit, content: @Composable () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = close) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(T.radius)).background(T.panel).padding(16.dp)) {
            Text(title, color = T.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp))
            content()
            Row(Modifier.fillMaxWidth().padding(top = 8.dp)) { Spacer(Modifier.weight(1f)); com.umutk.pulse.PButton(tr("Close", "Kapat"), compact = true) { close() } }
        }
    }
}
