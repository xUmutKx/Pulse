package com.umutk.pulse.features.doctor

import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.storage.StorageManager
import android.provider.Settings
import com.umutk.pulse.BuildConfig
import com.umutk.pulse.extras.blackout.Privilege
import com.umutk.pulse.features.DeepSleep

// "One app has a problem": what the phone says about the chosen app, and the usual steps for it.

internal class AppEntry(val pkg: String, val name: String)

/** The apps with an icon in the app list, by name. Blocking. */
internal fun launchableApps(c: Context): List<AppEntry> = runCatching {
    c.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .map { it.activityInfo.packageName }.distinct().map { AppEntry(it, label(c, it)) }.sortedBy { it.name.lowercase() }
}.getOrDefault(emptyList())

/** What is known about one app, worst news first. Blocking. */
internal fun checkApp(c: Context, pkg: String): Finding {
    val pm = c.packageManager
    val info: PackageInfo = runCatching { pm.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS) }.getOrNull()
        ?: return Finding(Lv.BAD, tx("This app is not installed any more", "Bu uygulama artık yüklü değil"))
    val ai = info.applicationInfo ?: return Finding(Lv.INFO, tx("Could not be read", "Okunamadı"))
    val out = ArrayList<Finding>()
    if (!ai.enabled) out += Finding(Lv.BAD, tx("It is disabled: turn it on in App info", "Devre dışı: Uygulama bilgisi'nden etkinleştir"))
    if (ai.flags and ApplicationInfo.FLAG_STOPPED != 0) out += Finding(Lv.WARN, tx("It is force-stopped: no notifications until you open it", "Zorla durdurulmuş: açana kadar bildirim gelmez"))
    if (DeepSleep.isAsleep(c, pkg)) out += Finding(Lv.WARN, tx("Its background use is restricted", "Arka plan kullanımı kısıtlı"))
    if (!unrestricted(c, pkg)) out += Finding(Lv.INFO, tx("Battery limits apply: notifications may be late", "Pil kısıtlaması var: bildirimler gecikebilir"))
    if (Build.VERSION.SDK_INT >= 23) {
        val perms = info.requestedPermissions.orEmpty()
        val flags = info.requestedPermissionsFlags ?: IntArray(0)
        val denied = perms.indices.filter { i ->
            (flags.getOrElse(i) { 0 } and PackageInfo.REQUESTED_PERMISSION_GRANTED) == 0 &&
                runCatching { pm.getPermissionInfo(perms[i], 0).let { @Suppress("DEPRECATION") (it.protectionLevel and android.content.pm.PermissionInfo.PROTECTION_MASK_BASE) == android.content.pm.PermissionInfo.PROTECTION_DANGEROUS } }.getOrDefault(false)
        }.mapNotNull { i -> runCatching { pm.getPermissionInfo(perms[i], 0).loadLabel(pm).toString() }.getOrNull() }.distinct()
        if (denied.isNotEmpty()) out += Finding(Lv.INFO, tx("Not allowed: ", "İzin verilmeyen: ") + denied.take(8).joinToString())
    }
    if (Build.VERSION.SDK_INT >= 26) {
        val s = if (!usageAccess(c)) null else runCatching {
            (c.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager).queryStatsForPackage(StorageManager.UUID_DEFAULT, pkg, android.os.Process.myUserHandle())
        }.getOrNull()
        if (s != null) out += Finding(Lv.INFO, tx("Size: app ${gb(s.appBytes)}, data ${gb(s.dataBytes)}, cache ${gb(s.cacheBytes)}", "Boyut: uygulama ${gb(s.appBytes)}, veri ${gb(s.dataBytes)}, önbellek ${gb(s.cacheBytes)}"))
    }
    val space = checkSpace(c)
    if (space.lv >= Lv.WARN) out += space
    if (out.none { it.lv >= Lv.WARN }) out.add(0, Finding(Lv.OK, tx("Nothing on the phone's side is blocking it", "Telefon tarafında engel görünmüyor")))
    out += Finding(Lv.INFO, tx("Version ${info.versionName}, updated ${date(info.lastUpdateTime)}", "Sürüm ${info.versionName}, güncelleme ${date(info.lastUpdateTime)}"))
    val sorted = out.sortedByDescending { if (it.lv == Lv.INFO) -1 else it.lv.ordinal }
    return Finding(out.maxOf { if (it.lv == Lv.INFO) Lv.OK else it.lv }, sorted.joinToString("\n") { it.text })
}

/** The buttons for the chosen app. [pkg] stays fixed in each of them. */
internal fun appFixes(pkg: String): List<Fix> = listOf(
    Fix("Open", "Aç", "open", work = { c ->
        val i = c.packageManager.getLaunchIntentForPackage(pkg)
        if (i != null && start(c, i)) "" else tx("It could not be opened", "Açılamadı")
    }),
    Fix("App info (stop, clear cache)", "Uygulama bilgisi (durdur, önbellek sil)", "info", main = { pkgScreen(it, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg) }),
    Fix("Force stop", "Zorla durdur", "forceStop", work = { c -> if (!hasShell()) noShell() else { Privilege.run("am force-stop '$pkg'"); tx("Stopped. Open it again.", "Durduruldu. Yeniden aç.") } },
        confirmEn = "Unsaved work in this app may be lost. Stop it?", confirmTr = "Uygulamadaki kaydedilmemiş iş kaybolabilir. Durdurulsun mu?",
        show = { BuildConfig.ROOT_ALLOWED && pkg != it.packageName }),
    Fix("Notifications", "Bildirimler", "bell", main = { openAppNotifications(it, pkg) }),
    Fix("Update in store", "Mağazada güncelle", "download", main = { c ->
        if (!start(c, Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")))) toast(c, tx("No store app", "Mağaza uygulaması yok"))
    }),
    tool("All details", "Tüm ayrıntılar", "app:$pkg", "details"),
    // Android asks again before it removes the app
    Fix("Uninstall", "Kaldır", "trash", main = { c -> start(c, Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg"))) },
        show = { pkg != it.packageName && runCatching { it.packageManager.getApplicationInfo(pkg, 0).flags and ApplicationInfo.FLAG_SYSTEM == 0 }.getOrDefault(false) }),
)
