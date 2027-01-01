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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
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

/** A permission by a plain name: INTERNET is "Internet", ACCESS_FINE_LOCATION "Fine location" (no app_access_ or android.permission. in front). */
internal fun permName(p: String): String {
    var n = p.substringAfterLast('.').lowercase()
    for (pre in listOf("app_access_", "access_", "use_", "request_", "bind_")) if (n.startsWith(pre) && n.length > pre.length + 2) { n = n.removePrefix(pre); break }
    return n.replace('_', ' ').trim().replaceFirstChar { it.uppercase() }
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

/** A row of a group: an icon, its name and what it is now; a tap opens its page.
 *  The tap goes in [onClick] by name: a lambda after the call is [trailing], drawn on every frame (a sheet opened that way reopened itself for ever). */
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
internal fun AppInfoGroups(ctx: Context, pkg: String, o: AppOverview, links: AppLinks.State, onPermissions: () -> Unit) {
    fun open(action: String, data: Boolean = true) = runCatching {
        ctx.startActivity((if (data) Intent(action, Uri.parse("package:$pkg")) else Intent(action).putExtra(Settings.EXTRA_APP_PACKAGE, pkg)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess || runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    // storage and battery open Pulse's own sheets (clear cache and data, background use), not the phone's Settings page
    var sheet by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    if (sheet == "storage") AppStorageSheet(pkg, o) { sheet = "" }
    if (sheet == "battery") AppBatterySheet(pkg) { sheet = "" }
    if (sheet == "usage") AppUsageSheet(pkg, o) { sheet = "" }
    if (sheet == "net") AppNetSheet(pkg) { sheet = "" }
    if (sheet == "links") AppLinksSheet(pkg) { sheet = "" }
    val openTool = com.umutk.pulse.LocalOpenTool.current
    InfoGroup(tr("Privacy", "Gizlilik")) {
        // notifications switch here with root or Shizuku; Pulse never jumps into the phone's own Settings pages from App info
        var notif by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(o.notifications) }
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        val notifSwitch: (@Composable () -> Unit)? = if (notif == null) null else { {
            com.umutk.pulse.PSwitch(notif == true, { on -> scope.launch {
                val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val P = com.umutk.pulse.extras.blackout.Privilege
                    if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) runCatching { P.detect() }
                    if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) false
                    else { P.run("pm ${if (on) "grant" else "revoke"} $pkg android.permission.POST_NOTIFICATIONS"); P.run("cmd appops set $pkg POST_NOTIFICATION ${if (on) "allow" else "ignore"}"); true }
                }
                if (ok) notif = on else android.widget.Toast.makeText(ctx, tr("Needs root or Shizuku", "Root ya da Shizuku gerekir"), android.widget.Toast.LENGTH_SHORT).show()
            } })
        } }
        InfoRow("notifications", tr("Notifications", "Bildirimler"), when (notif) { true -> tr("Allowed", "İzin verildi"); false -> tr("Off", "Kapalı"); null -> "" }, trailing = notifSwitch)
        InfoRow("lock", tr("Permissions", "İzinler"), o.granted.joinToString(", ") { permName(it) }.ifEmpty { tr("None allowed", "İzin yok") }, onPermissions)
    }
    AppGuardGroup(pkg, openTool) { sheet = "net" }
    InfoGroup(tr("Defaults", "Varsayılanlar")) {
        InfoRow("link", tr("Open by default", "Varsayılan olarak aç"), if (links.hosts.isNotEmpty()) tr("${links.on} of ${links.hosts.size} links on", "${links.hosts.size} linkten ${links.on} açık") else tr("No links", "Bağlantı yok"), onClick = { sheet = "links" })
    }
    InfoGroup(tr("Usage", "Kullanım")) {
        if (!o.usageAccess) InfoRow("chart", tr("Usage access", "Kullanım erişimi"), tr("Needed for data, screen time and storage", "Veri, ekran süresi ve depolama için gerekli"), onClick = { open(Settings.ACTION_USAGE_ACCESS_SETTINGS, data = false) })
        else {
            InfoRow("storage", tr("Storage", "Depolama"), bytes(o.appBytes + o.dataBytes) + " · " + tr("app ", "uygulama ") + bytes(o.appBytes) + " · " + tr("data ", "veri ") + bytes(o.dataBytes) + " · " + tr("cache ", "önbellek ") + bytes(o.cacheBytes), onClick = { sheet = "storage" })
            InfoRow("signal", tr("Mobile data", "Mobil veri"), bytes(o.mobile) + tr(" in 30 days", " (30 gün)"))
            InfoRow("wifi", "Wi-Fi", bytes(o.wifi) + tr(" in 30 days", " (30 gün)"))
            WeekBars(o.days) { bytes(it) }
            InfoRow("clock", tr("Screen time", "Ekran süresi"), dur(o.screenMs) + tr(" this week", " (bu hafta)") +
                (if (o.lastUsed > 0) " · " + tr("last used ", "son kullanım ") + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(o.lastUsed)) else ""), onClick = { sheet = "usage" })
            WeekBars(o.screenDays) { dur(it) }
            InfoRow("batteryFull", tr("Battery", "Pil"), tr("Usage and background limits", "Kullanım ve arka plan sınırları"), onClick = { sheet = "battery" })
        }
    }
    InfoGroup(tr("About", "Hakkında")) {
        val df = DateFormat.getDateInstance(DateFormat.MEDIUM)
        InfoRow("download", tr("Installed from", "Yükleme kaynağı"), o.installer ?: tr("Unknown", "Bilinmiyor"))
        InfoRow("calendar", tr("Installed / updated", "Yüklendi / güncellendi"), df.format(Date(o.firstInstall)) + " · " + df.format(Date(o.lastUpdate)))
        InfoRow("androidHead", "APK", bytes(o.apkBytes) + " · Android ${o.min}–${o.target} · UID ${o.uid}")
        InfoRow("folder", tr("Data folder", "Veri klasörü"), o.dataDir)
        // the app's page in the Play Store (the store app, or its web page where the store is missing)
        InfoRow("store", "Play Store", tr("Open its page", "Sayfasını aç"), onClick = { openPlayStore(ctx, pkg) })
    }
}

/** The app's page in the Play Store app; the web page when the store is not on the phone. */
internal fun openPlayStore(ctx: Context, pkg: String) {
    val tries = listOf(
        Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).setPackage("com.android.vending"),
        Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")),
        Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg")),
    )
    tries.firstOrNull { runCatching { ctx.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess }
}

/** The logins saved in Pulse's password manager for this app: by its package (app entries) or by its name. */
internal fun appLogins(ctx: Context, pkg: String): Pair<Int, String> = runCatching {
    val label = runCatching { ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault("")
    val all = VaultStore.all(ctx).filter { it.type == 1 }
    val byPkg = all.filter { v -> v.uris.any { VaultStore.packageOf(it) == pkg } }
    if (byPkg.isNotEmpty()) byPkg.size to pkg
    else all.count { label.length >= 3 && it.name.contains(label, true) } to label
}.getOrDefault(0 to pkg)

/** App lock, the passwords saved for the app and its internet access, all set from its own page. */
@Composable
private fun AppGuardGroup(pkg: String, openTool: (String) -> Unit, onNet: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { AppLock.load(ctx) } }
    val logins by androidx.compose.runtime.produceState(0 to pkg, pkg) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { appLogins(ctx, pkg) } }
    var net by androidx.compose.runtime.remember(pkg) { androidx.compose.runtime.mutableIntStateOf(NetPolicy.access(ctx, pkg)) }
    // the sheet changes it: read again whenever the page is drawn after it
    androidx.compose.runtime.LaunchedEffect(NetSheetTick.n) { net = NetPolicy.access(ctx, pkg) }
    InfoGroup(tr("Security and network", "Güvenlik ve ağ")) {
        val locked = pkg in AppLock.locked
        InfoRow("applock", tr("App lock", "Uygulama kilidi"), when {
            !AppLock.hasSecret -> tr("Set a PIN or password first", "Önce bir PIN ya da şifre belirle")
            locked -> tr("Locked", "Kilitli")
            else -> tr("Not locked", "Kilitli değil")
        }, onClick = { openTool("applock") }, trailing = {
            com.umutk.pulse.PSwitch(locked, { on ->
                if (!AppLock.hasSecret) openTool("applock")
                else {
                    AppLock.setLocked(ctx, pkg, on)
                    // the lock watches through its accessibility service: without it the switch alone locks nothing
                    if (on && !AppLock.serviceEnabled(ctx)) openTool("applock")
                }
            })
        })
        InfoRow("key", tr("Passwords", "Şifreler"), when (logins.first) {
            0 -> tr("None saved", "Kayıtlı yok")
            1 -> tr("1 saved login", "1 kayıtlı giriş")
            else -> tr("${logins.first} saved logins", "${logins.first} kayıtlı giriş")
        }, onClick = { VaultOpen.query = if (logins.first > 0) logins.second else ""; openTool("vault") })
        InfoRow("globe", tr("Internet", "İnternet"), netName(net).first, onClick = onNet)
    }
}

/** Bumped when the internet sheet sets something, so the row under it reads the new choice. */
internal object NetSheetTick { var n by androidx.compose.runtime.mutableIntStateOf(0) }

private fun netName(m: Int): Pair<String, String> = when (m) {
    1 -> tr("Wi-Fi only", "Yalnızca Wi-Fi") to tr("Mobile data is cut.", "Mobil veri kesilir.")
    2 -> tr("Mobile data only", "Yalnızca mobil veri") to tr("Wi-Fi is cut.", "Wi-Fi kesilir.")
    3 -> tr("No internet", "İnternet yok") to tr("Cut from every network.", "Her ağdan kesilir.")
    else -> tr("Wi-Fi and mobile data", "Wi-Fi ve mobil veri") to tr("No limit (default).", "Sınır yok (varsayılan).")
}

/** Internet access of one app: every network, Wi-Fi only, mobile data only or none (root; Shizuku on Android 14+ for none). */
@Composable
private fun AppNetSheet(pkg: String, close: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var mode by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(NetPolicy.access(ctx, pkg)) }
    var busy by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var note by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    fun set(m: Int) {
        if (busy || m == mode) return
        busy = true; note = ""
        scope.launch {
            val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { NetPolicy.setAccess(ctx, pkg, m) }
            busy = false
            if (ok) { mode = m; NetSheetTick.n++; close() }
            else note = if (m == 1 || m == 2) tr("Wi-Fi only and mobile data only need root.", "Yalnızca Wi-Fi ve yalnızca mobil veri için root gerekir.")
                else tr("Needs root, or Shizuku on Android 14 and newer.", "Root ya da Android 14 ve üstünde Shizuku gerekir.")
        }
    }
    InfoSheet(tr("Internet", "İnternet"), close) {
        listOf(0, 1, 2, 3).forEach { i ->
            val (n, d) = netName(i)
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(enabled = !busy) { set(i) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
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

/** The floating bar at the bottom: open, uninstall, force stop (as the system's app info). */
@Composable
internal fun AppInfoPill(modifier: Modifier, canUninstall: Boolean, onOpen: () -> Unit, onUninstall: () -> Unit, onStop: () -> Unit, enabled: Boolean? = null, onDisable: (() -> Unit)? = null, onDebloat: (() -> Unit)? = null) {
    // a small see-through bar (the rows show through it), thin icons, a hairline edge
    val shape = RoundedCornerShape(20.dp)
    Row(modifier.padding(horizontal = if (onDebloat != null) 28.dp else 48.dp).clip(shape).background(T.panel.copy(alpha = .62f))
        .border(0.5.dp, T.text.copy(alpha = .14f), shape)
        .padding(horizontal = 4.dp, vertical = 1.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        @Composable fun b(icon: String, text: String, f: () -> Unit) {
            Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable(onClick = f).padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PIcon(icon, T.text.copy(alpha = .9f), 16.dp); Spacer(Modifier.height(1.dp)); Text(text, color = T.text.copy(alpha = .85f), fontSize = 9.sp, maxLines = 1)
            }
        }
        b("open", tr("Open", "Aç"), onOpen)
        if (onDisable != null && enabled != null) b(if (enabled) "block" else "check", if (enabled) tr("Disable", "Devre dışı") else tr("Enable", "Etkinleştir"), onDisable)
        if (canUninstall) b("delete", tr("Uninstall", "Kaldır"), onUninstall)
        if (onDebloat != null) b("debloat", "Debloat", onDebloat)
        b("forceStop", tr("Force stop", "Durdur"), onStop)
    }
}

private fun Color.compositeOver(bg: Color): Color { val a = alpha; return Color(red * a + bg.red * (1 - a), green * a + bg.green * (1 - a), blue * a + bg.blue * (1 - a), 1f) }


/** Bumped when the storage sheet cleared something, so the page under it reads the sizes again. */
internal object StorageTick { var n by androidx.compose.runtime.mutableIntStateOf(0) }

/** Storage of one app in Pulse's own sheet: the sizes, and clearing the cache or all data (root or Shizuku), not the phone's Settings page. */
@Composable
private fun AppStorageSheet(pkg: String, o: AppOverview, close: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var note by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    var askData by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val P = com.umutk.pulse.extras.blackout.Privilege
    // the sizes on the sheet: read again after clearing (they stayed as they were when the sheet opened, so a cleared cache looked untouched)
    var sizes by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(o) }
    var busy by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    fun shell(cmd: String, done: String) = scope.launch {
        if (busy) return@launch
        busy = true; note = "…"
        val before = sizes
        val (ok, after) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) runCatching { P.detect() }
            if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) false to null else {
                P.run(cmd)
                // Android counts the files again a moment after they are gone
                Thread.sleep(700)
                true to runCatching { loadOverview(ctx, pkg) }.getOrNull()
            }
        }
        busy = false
        if (after != null) { sizes = after; StorageTick.n++ }
        val freed = if (after == null || !before.usageAccess) 0L else (before.appBytes + before.dataBytes) - (after.appBytes + after.dataBytes)
        // what was really freed, and what is still counted (an app that is running writes its cache again at once)
        note = if (!ok) tr("Needs root or Shizuku.", "Root ya da Shizuku gerekir.")
            else done + (if (freed > 0) " · " + bytes(freed) else "") + (if (after != null && after.cacheBytes > 8L shl 20) " · " + tr("${bytes(after.cacheBytes)} of cache still counted", "${bytes(after.cacheBytes)} önbellek hâlâ sayılıyor") else "")
    }
    InfoSheet(tr("Storage", "Depolama"), close) {
        InfoRow("apkPackage", tr("App", "Uygulama"), bytes(sizes.appBytes))
        InfoRow("folder", tr("User data", "Kullanıcı verisi"), bytes(sizes.dataBytes))
        InfoRow("clean", tr("Cache", "Önbellek"), bytes(sizes.cacheBytes))
        InfoRow("storage", tr("Total", "Toplam"), bytes(sizes.appBytes + o.dataBytes))
        if (note.isNotEmpty()) Text(note, color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(vertical = 4.dp))
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            com.umutk.pulse.PButton(tr("Clear cache", "Önbelleği temizle"), compact = true) {
                // both: the system's own clearing (Android 14+) and then the folders themselves, which it may leave (the app's folder on shared storage, the one that lives before unlock)
                shell("pm clear --cache-only $pkg >/dev/null 2>&1; rm -rf /data/data/$pkg/cache/* /data/data/$pkg/code_cache/* /data/user_de/0/$pkg/cache/* /data/user_de/0/$pkg/code_cache/* /sdcard/Android/data/$pkg/cache/* /data/media/0/Android/data/$pkg/cache/* 2>/dev/null", tr("Cache cleared", "Önbellek temizlendi"))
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
        // deep sleep (as One UI's "deep sleeping apps"): Pulse's own record and Android's read-back agree
        if (pkg in DeepSleep.slept(ctx) && DeepSleep.isAsleep(ctx, pkg)) return 3
        val pmgr = ctx.getSystemService(android.os.PowerManager::class.java)
        if (runCatching { pmgr?.isIgnoringBatteryOptimizations(pkg) == true }.getOrDefault(false)) return 0
        val restricted = runCatching {
            val ops = ctx.getSystemService(android.app.AppOpsManager::class.java)
            val uid = ctx.packageManager.getApplicationInfo(pkg, 0).uid
            @Suppress("DEPRECATION") ops.checkOpNoThrow("android:run_any_in_background", uid, pkg) == android.app.AppOpsManager.MODE_IGNORED
        }.getOrDefault(false)
        return if (restricted) 2 else 1
    }
    var mode by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(-1) }
    var note by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    var busy by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var noPower by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    // read off the main thread, so the sheet opens on the first tap
    androidx.compose.runtime.LaunchedEffect(pkg) { mode = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { read() } }
    val names = listOf(
        tr("Unrestricted", "Kısıtlanmamış") to tr("Runs in the background without limits.", "Arka planda sınırsız çalışır."),
        tr("Optimised", "Optimize edilmiş") to tr("Android limits it when it is not used (default).", "Kullanılmadığında Android sınırlar (varsayılan)."),
        tr("Restricted", "Kısıtlanmış") to tr("Does not run in the background at all.", "Arka planda hiç çalışmaz."),
        tr("Deep sleep", "Derin uyku") to tr("Never runs in the background and is stopped; it works only while you have it open.", "Arka planda hiç çalışmaz ve durdurulur; yalnızca sen açınca çalışır."),
    )
    fun openSystem() {
        val uri = android.net.Uri.parse("package:$pkg")
        val tries = listOf(Intent("android.settings.VIEW_ADVANCED_POWER_USAGE_DETAIL", uri), Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
        tries.firstOrNull { runCatching { ctx.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess }
        close()
    }
    // root / Shizuku is looked for once per sheet: a denied su prompt does not come back on every tap
    fun set(m: Int) {
        if (busy || m == mode) return
        if (noPower) { openSystem(); return }
        busy = true
        scope.launch {
            val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) runCatching { P.detect() }
                if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) return@withContext false
                // leaving deep sleep wakes it first (background run allowed again, standby bucket back)
                if (m != 3 && pkg in DeepSleep.slept(ctx)) DeepSleep.set(ctx, pkg, false)
                if (m == 3) { P.run("cmd deviceidle whitelist -$pkg"); return@withContext DeepSleep.set(ctx, pkg, true) }
                P.run(when (m) {
                    0 -> "cmd deviceidle whitelist +$pkg; cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow"
                    1 -> "cmd deviceidle whitelist -$pkg; cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow"
                    else -> "cmd deviceidle whitelist -$pkg; cmd appops set $pkg RUN_ANY_IN_BACKGROUND ignore"
                })
                true
            }
            busy = false
            if (ok) { mode = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { read() }; close() }
            else { noPower = true; note = tr("Needs root or Shizuku.", "Root ya da Shizuku gerekir.") }
        }
    }
    InfoSheet(tr("Battery", "Pil"), close) {
        names.forEachIndexed { i, (n, d) ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(enabled = !busy) { set(i) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                com.umutk.pulse.PRadio(mode == i) { set(i) }
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(n, color = T.text, fontSize = 15.sp)
                    Text(d, color = T.sub, fontSize = 12.sp)
                }
            }
        }
        if (note.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(note, color = T.sub, fontSize = 12.sp, modifier = Modifier.weight(1f))
            com.umutk.pulse.PButton(tr("System page", "Sistem sayfası"), compact = true) { openSystem() }
        }
    }
}

/** Screen time in detail: each day, how often it was opened, the longest stretch, time running in the background, data and a short reading of it. */
@Composable
private fun AppUsageSheet(pkg: String, o: AppOverview, close: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val u by androidx.compose.runtime.produceState<LongArray?>(null, pkg) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching {
            val usm = ctx.getSystemService(android.app.usage.UsageStatsManager::class.java); val now = System.currentTimeMillis(); val from = now - 7 * DAY
            val ev = usm.queryEvents(from, now); val e = android.app.usage.UsageEvents.Event()
            var opens = 0L; var longest = 0L; var start = 0L; var nights = 0L
            while (ev.hasNextEvent()) { ev.getNextEvent(e); if (e.packageName != pkg) continue
                when (e.eventType) {
                    android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED -> if (start == 0L) { opens++; start = e.timeStamp; if (java.util.Calendar.getInstance().apply { timeInMillis = e.timeStamp }.get(java.util.Calendar.HOUR_OF_DAY) < 5) nights++ }
                    android.app.usage.UsageEvents.Event.ACTIVITY_PAUSED, android.app.usage.UsageEvents.Event.ACTIVITY_STOPPED -> if (start > 0) { longest = maxOf(longest, e.timeStamp - start); start = 0L }
                } }
            val bg = if (android.os.Build.VERSION.SDK_INT >= 29) usm.queryUsageStats(android.app.usage.UsageStatsManager.INTERVAL_DAILY, from, now).filter { it.packageName == pkg }.sumOf { it.totalTimeForegroundServiceUsed } else 0L
            longArrayOf(opens, longest, bg, nights)
        }.getOrNull() }
    }
    InfoSheet(tr("Usage this week", "Bu haftaki kullanım"), close) {
        val names = (6 downTo 0).map { java.text.SimpleDateFormat("EEE", java.util.Locale.getDefault()).format(Date(System.currentTimeMillis() - it * DAY)) }
        Column(Modifier.heightIn(max = 460.dp).verticalScroll(androidx.compose.foundation.rememberScrollState())) {
            o.screenDays.forEachIndexed { i, ms -> Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Text(names[i], color = T.sub, fontSize = 12.sp, modifier = Modifier.width(44.dp)); Text(dur(ms), color = T.text, fontSize = 12.sp, modifier = Modifier.weight(1f)); Text(bytes(o.days.getOrElse(i) { 0L }), color = T.sub, fontSize = 12.sp)
            } }
            val a = u
            if (a == null) Text("…", color = T.sub) else {
                val avg = if (a[0] > 0) o.screenMs / a[0] else 0L
                @Composable fun line(k: String, v: String) = Row(Modifier.fillMaxWidth().padding(top = 6.dp)) { Text(k, color = T.sub, fontSize = 13.sp, modifier = Modifier.weight(1f)); Text(v, color = T.text, fontSize = 13.sp) }
                line(tr("Opened", "Açılma"), "${a[0]}")
                line(tr("Average visit", "Ortalama süre"), if (avg < 60_000) tr("${avg / 1000} s", "${avg / 1000} sn") else dur(avg))
                line(tr("Longest visit", "En uzun süre"), dur(a[1]))
                line(tr("Running in the background", "Arka planda çalışma"), dur(a[2]))
                line(tr("Opened at night (0–5)", "Gece açılma (0–5)"), "${a[3]}")
                line(tr("Per day", "Günlük"), dur(o.screenMs / 7))
                // a short reading: what stands out this week
                val notes = buildList {
                    if (a[2] > o.screenMs * 2 && a[2] > 3_600_000) add(tr("Runs in the background far longer than it is used: a battery cost.", "Kullanıldığından çok daha uzun arka planda çalışıyor: pil harcar."))
                    if (a[0] > 0 && avg < 20_000 && a[0] > 40) add(tr("Opened often for a few seconds: a checking habit.", "Sık ve birkaç saniyeliğine açılıyor: kontrol alışkanlığı."))
                    if (a[3] > 3) add(tr("Used late at night on several days.", "Birkaç gün gece geç saatte kullanılmış."))
                    if (o.mobile > 1L shl 30) add(tr("Over 1 GB of mobile data in 30 days.", "30 günde 1 GB'tan fazla mobil veri."))
                    if (o.cacheBytes > 500L shl 20) add(tr("Cache over 500 MB: clearing it frees room.", "Önbellek 500 MB'ı aşmış: temizlemek yer açar."))
                }
                if (notes.isNotEmpty()) Column(Modifier.padding(top = 10.dp)) { notes.forEach { Text("• $it", color = T.text, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp)) } }
            }
        }
    }
}

/** A plain sheet in the look's panel colour with a title and a Close button. */
@Composable
internal fun InfoSheet(title: String, close: () -> Unit, content: @Composable () -> Unit) {
    // drawn in the window look like every other pop-up: Windows 11 see-through (blurred where the phone can), AMOLED pure black with a hairline edge
    val w = com.umutk.pulse.LocalWindowLook.current
    val win11 = w.id == "win11" || (T.id == "win11" && !T.material)
    val amoled = !win11 && (w.id == "amoled" || T.id == "amoled" || (w.dark && w.bg == Color.Black))
    androidx.compose.ui.window.Dialog(onDismissRequest = close, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = !win11)) {
        val blur = if (win11 && com.umutk.pulse.Opt.frosted) com.umutk.pulse.rememberWindowBlur(12.dp) else false
        val view = androidx.compose.ui.platform.LocalView.current
        // the dialog window itself stays clear: only the panel below is tinted
        if (win11 || amoled) androidx.compose.runtime.SideEffect { (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.let { if (!blur) it.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT)) } }
        val shape = RoundedCornerShape(if (win11) 12.dp else if (amoled) 20.dp else T.radius)
        val glass = if (blur) com.umutk.pulse.Opt.glassAlpha() else minOf(1f, com.umutk.pulse.Opt.glassAlpha() + .08f)
        val fill = when {
            win11 -> (if (w.dark || T.dark) Color(0xFF202020) else Color(0xFFF3F3F3)).copy(alpha = glass)
            amoled -> Color.Black
            else -> T.panel
        }
        val edge = when {
            win11 -> if (w.dark || T.dark) Color.White.copy(alpha = .14f) else Color.White.copy(alpha = .8f)
            amoled -> Color(0xFF2A2A2A)
            else -> Color.Transparent
        }
        Column((if (win11) Modifier.widthIn(min = 280.dp, max = minOf(480, androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp - 32).dp) else Modifier.fillMaxWidth())
            .clip(shape).background(fill).border(1.dp, edge, shape).padding(16.dp)) {
            Text(title, color = T.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp))
            content()
            Row(Modifier.fillMaxWidth().padding(top = 8.dp)) { Spacer(Modifier.weight(1f)); com.umutk.pulse.PButton(tr("Close", "Kapat"), compact = true) { close() } }
        }
    }
}
