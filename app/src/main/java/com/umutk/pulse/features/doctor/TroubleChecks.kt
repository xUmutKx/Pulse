package com.umutk.pulse.features.doctor

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.KeyguardManager
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.camera2.CameraManager
import android.hardware.display.DisplayManager
import android.location.LocationManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import android.os.storage.StorageManager
import android.provider.MediaStore
import android.provider.Settings
import android.telephony.TelephonyManager
import android.view.inputmethod.InputMethodManager
import com.umutk.pulse.AutoBackup
import com.umutk.pulse.Compat
import com.umutk.pulse.CrashSaver
import com.umutk.pulse.ListenerAccess
import com.umutk.pulse.PulseDirs
import com.umutk.pulse.features.FrameWatch
import com.umutk.pulse.features.PowerSaver
import com.umutk.pulse.features.PulseDiag
import java.io.File
import java.util.TimeZone

// The real state behind each problem, read from what an app may read without any special power. Each call is one reading (no loops)
// and is made off the main thread.

private inline fun <reified T> svc(c: Context, name: String): T? = runCatching { c.applicationContext.getSystemService(name) as? T }.getOrNull()

private fun ok(en: String, tr: String) = Finding(Lv.OK, tx(en, tr))
private fun info(en: String, tr: String) = Finding(Lv.INFO, tx(en, tr))
private fun warn(en: String, tr: String) = Finding(Lv.WARN, tx(en, tr))
private fun bad(en: String, tr: String) = Finding(Lv.BAD, tx(en, tr))
/** The worst of several readings, one per line. */
private fun join(vararg f: Finding?): Finding {
    val l = f.filterNotNull()
    // a plain fact beside a good reading does not turn the mark into "info"
    val lv = l.map { it.lv }.filter { it != Lv.INFO }.maxOrNull() ?: Lv.INFO
    return Finding(lv, l.joinToString("\n") { it.text })
}

internal fun gb(bytes: Long): String = if (bytes >= 1L shl 30) "%.1f GB".format(bytes / 1073741824.0) else "%.0f MB".format(bytes / 1048576.0)

private fun global(c: Context, k: String): Int = runCatching { Settings.Global.getInt(c.contentResolver, k, -1) }.getOrDefault(-1)
private fun system(c: Context, k: String): Int = runCatching { Settings.System.getInt(c.contentResolver, k, -1) }.getOrDefault(-1)
private fun secure(c: Context, k: String): String = runCatching { Settings.Secure.getString(c.contentResolver, k) }.getOrNull().orEmpty()

// ---- memory, storage, heat, battery ----

private fun memory(c: Context): Finding {
    val m = ActivityManager.MemoryInfo()
    svc<ActivityManager>(c, Context.ACTIVITY_SERVICE)?.getMemoryInfo(m) ?: return info("Memory could not be read", "Bellek okunamadı")
    val pct = if (m.totalMem > 0) m.availMem * 100 / m.totalMem else 0
    val s = tx("Free memory: ${gb(m.availMem)} of ${gb(m.totalMem)}", "Boş bellek: ${gb(m.totalMem)} içinde ${gb(m.availMem)}")
    return Finding(if (m.lowMemory) Lv.BAD else if (pct < 15) Lv.WARN else Lv.OK, s)
}

private fun space(c: Context): Finding {
    val s = StatFs(Environment.getDataDirectory().path)
    val free = s.availableBytes
    val total = s.totalBytes.coerceAtLeast(1)
    val lv = if (free < (1L shl 30) || free * 100 / total < 5) Lv.BAD else if (free * 100 / total < 12) Lv.WARN else Lv.OK
    return Finding(lv, tx("Free storage: ${gb(free)} of ${gb(total)}", "Boş depolama: ${gb(total)} içinde ${gb(free)}"))
}

private fun battery(c: Context): Intent? = runCatching { c.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }.getOrNull()

/** The current in mA; phones report it in µA or mA, with either sign. */
private fun currentMa(c: Context): Int? {
    val v = svc<BatteryManager>(c, Context.BATTERY_SERVICE)?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: return null
    if (v == 0 || v == Int.MIN_VALUE) return null
    val a = kotlin.math.abs(v)
    return if (a > 20_000) a / 1000 else a
}

private fun heat(c: Context): Finding {
    val t = (battery(c)?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10
    val temp = if (t <= 0) null else Finding(if (t >= 45) Lv.BAD else if (t >= 40) Lv.WARN else Lv.OK, tx("Battery temperature: $t °C", "Pil sıcaklığı: $t °C"))
    val status = if (Build.VERSION.SDK_INT >= 29) svc<PowerManager>(c, Context.POWER_SERVICE)?.currentThermalStatus ?: 0 else 0
    val th = if (status >= PowerManager.THERMAL_STATUS_SEVERE) bad("Android is slowing the phone down to cool it", "Android soğutmak için telefonu yavaşlatıyor")
        else if (status >= PowerManager.THERMAL_STATUS_MODERATE) warn("The phone is warm and may be slower", "Telefon ılık, yavaşlamış olabilir") else null
    return if (temp == null && th == null) info("This phone does not report its temperature", "Bu telefon sıcaklığını bildirmiyor") else join(temp, th)
}

private fun saver(c: Context): Finding? =
    if (svc<PowerManager>(c, Context.POWER_SERVICE)?.isPowerSaveMode == true) warn("Battery saver is on: the phone is slower and apps may be late", "Pil tasarrufu açık: telefon yavaş, uygulamalar gecikebilir") else null

internal fun checkSlow(c: Context): Finding {
    val anim = runCatching { Settings.Global.getFloat(c.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrDefault(1f)
    val days = SystemClock.elapsedRealtime() / 86_400_000L
    return join(memory(c), space(c), heat(c), saver(c),
        if (anim > 1f) warn("Animations are slowed down (${anim}×)", "Animasyonlar yavaşlatılmış (${anim}×)") else null,
        if (days >= 7) warn("Not restarted for $days days. A restart often helps.", "$days gündür yeniden başlatılmadı. Yeniden başlatmak çoğu zaman iyi gelir.") else null)
}

internal fun checkCpu(c: Context): Finding {
    val cpu = android.os.Process.getElapsedCpuTime(); val t = SystemClock.elapsedRealtime()
    Thread.sleep(1000)
    val pct = (android.os.Process.getElapsedCpuTime() - cpu) * 100 / (SystemClock.elapsedRealtime() - t).coerceAtLeast(1)
    val cores = Runtime.getRuntime().availableProcessors()
    return join(Finding(if (pct > 60) Lv.WARN else Lv.OK, tx("Pulse uses $pct% of one of $cores cores right now", "Pulse şu an $cores çekirdekten birinin %$pct kadarını kullanıyor")),
        info("Other apps' use can only be seen with root or Shizuku (Processes)", "Diğer uygulamaların kullanımı yalnızca root veya Shizuku ile görülür (İşlemler)"))
}

internal fun checkMemory(c: Context) = memory(c)
internal fun checkHeat(c: Context) = heat(c)
internal fun checkSpace(c: Context) = space(c)

internal fun checkDrain(c: Context): Finding {
    val b = battery(c) ?: return info("Battery could not be read", "Pil okunamadı")
    val pct = b.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / b.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
    val plugged = b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
    val ma = currentMa(c)
    val bright = system(c, Settings.System.SCREEN_BRIGHTNESS)
    return join(info("Battery: $pct%", "Pil: %$pct"),
        if (ma != null && !plugged) Finding(if (ma > 900) Lv.WARN else Lv.OK, tx("Using about $ma mA now", "Şu an yaklaşık $ma mA çekiyor")) else null,
        if (bright > 200) warn("Screen brightness is very high", "Ekran parlaklığı çok yüksek") else null,
        heat(c))
}

internal fun checkCharge(c: Context): Finding {
    val b = battery(c) ?: return info("Battery could not be read", "Pil okunamadı")
    val plug = b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
    if (plug == 0) return info("Plug in the charger, then check again", "Şarj aletini tak, sonra yeniden kontrol et")
    val from = when (plug) { BatteryManager.BATTERY_PLUGGED_AC -> tx("charger", "şarj aleti"); BatteryManager.BATTERY_PLUGGED_USB -> tx("USB port (slow)", "USB girişi (yavaş)"); else -> tx("wireless", "kablosuz") }
    val ma = currentMa(c)
    return join(Finding(if (plug == BatteryManager.BATTERY_PLUGGED_USB) Lv.WARN else Lv.OK, tx("Charging from: $from", "Şarj kaynağı: $from")),
        ma?.let { info("Current: about $it mA", "Akım: yaklaşık $it mA") }, heat(c))
}

internal fun checkBatteryHealth(c: Context): Finding {
    val b = battery(c) ?: return info("Battery could not be read", "Pil okunamadı")
    val cycles = b.getIntExtra("android.os.extra.CYCLE_COUNT", -1)
    val h = when (b.getIntExtra(BatteryManager.EXTRA_HEALTH, 0)) {
        BatteryManager.BATTERY_HEALTH_GOOD -> ok("Android says the battery is good", "Android pilin iyi durumda olduğunu söylüyor")
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> bad("The battery is overheating", "Pil aşırı ısınıyor")
        BatteryManager.BATTERY_HEALTH_DEAD -> bad("Android says the battery is dead", "Android pilin bittiğini söylüyor")
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> bad("Voltage too high: unplug the charger", "Gerilim çok yüksek: şarj aletini çıkar")
        BatteryManager.BATTERY_HEALTH_COLD -> warn("The battery is too cold", "Pil çok soğuk")
        else -> info("This phone does not report battery health", "Bu telefon pil sağlığını bildirmiyor")
    }
    return join(h, if (cycles > 0) Finding(if (cycles > 800) Lv.WARN else Lv.INFO, tx("Charge cycles: $cycles", "Şarj döngüsü: $cycles")) else null)
}

internal fun checkPowerSaving(c: Context): Finding = join(
    if (PowerSaver.enabled(c)) ok("Pulse's automatic power saving is on, starts at ${PowerSaver.level(c)}%", "Pulse otomatik güç tasarrufu açık, %${PowerSaver.level(c)} seviyesinde başlar")
    else info("Pulse's automatic power saving is off", "Pulse otomatik güç tasarrufu kapalı"),
    if (PowerSaver.active(c)) warn("Power saving is running now: things are switched off until you charge or restore", "Güç tasarrufu şu an çalışıyor: şarja takana ya da geri alana kadar bazı şeyler kapalı") else null,
    saver(c))

// ---- storage ----

/** Size and count of a folder; bounded so a huge one cannot keep a check running. */
private fun sizeOf(f: File): Pair<Long, Int> {
    var bytes = 0L; var n = 0
    f.walkTopDown().take(20_000).forEach { if (it.isFile) { bytes += it.length(); n++ } }
    return bytes to n
}

internal fun checkSuddenlyFull(c: Context): Finding {
    if (!Compat.isStorageManager()) return warn("Pulse needs file access to see what is big. Use \"Pulse permissions\".", "Neyin büyük olduğunu görmek için Pulse'a dosya erişimi gerekir. \"Pulse izinleri\"ne bak.")
    val since = System.currentTimeMillis() / 1000 - 7 * 86400
    val rows = ArrayList<String>()
    runCatching {
        c.contentResolver.query(MediaStore.Files.getContentUri("external"), arrayOf(MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.SIZE),
            "${MediaStore.MediaColumns.DATE_ADDED} > ? AND ${MediaStore.MediaColumns.SIZE} > ?", arrayOf(since.toString(), (50L shl 20).toString()), "${MediaStore.MediaColumns.SIZE} DESC")?.use { q ->
            while (rows.size < 8 && q.moveToNext()) rows += "${gb(q.getLong(1))}  ${q.getString(0)}"
        }
    }
    val big = if (rows.isEmpty()) info("No file over 50 MB was added in the last 7 days", "Son 7 günde 50 MB üstü dosya eklenmemiş")
        else Finding(Lv.WARN, tx("Big files of the last 7 days:", "Son 7 günün büyük dosyaları:") + "\n" + rows.joinToString("\n"))
    return join(space(c), big)
}

internal fun checkPulseSpace(c: Context): Finding {
    if (!Compat.isStorageManager()) return warn("Pulse needs file access to measure its folders", "Pulse'ın klasörlerini ölçmek için dosya erişimi gerekir")
    val rows = PulseDirs.root().listFiles().orEmpty().filter { it.isDirectory }.map { it.name to sizeOf(it).first }.filter { it.second > 0 }.sortedByDescending { it.second }
    if (rows.isEmpty()) return ok("Pulse keeps nothing big in Download/Pulse", "Download/Pulse içinde büyük bir şey yok")
    return Finding(Lv.INFO, "Download/Pulse: " + gb(rows.sumOf { it.second }) + "\n" + rows.take(8).joinToString("\n") { "${gb(it.second)}  ${it.first}" })
}

internal fun checkBin(c: Context): Finding {
    val dir = File(PulseDirs.root(), ".trash")
    val (bytes, n) = if (dir.isDirectory) sizeOf(dir) else 0L to 0
    return Finding(if (bytes > (1L shl 30)) Lv.WARN else Lv.OK, tx("Pulse recycle bin: $n files, ${gb(bytes)}", "Pulse geri dönüşüm kutusu: $n dosya, ${gb(bytes)}"))
}

internal fun checkBackups(c: Context): Finding {
    val l = AutoBackup.list(c)
    val last = AutoBackup.lastRun(c)
    return join(
        if (AutoBackup.enabled(c)) ok("Weekly automatic backup is on", "Haftalık otomatik yedek açık") else warn("Automatic backup is off", "Otomatik yedek kapalı"),
        info("Saved backups: ${l.size}, ${gb(l.sumOf { it.bytes })} in Download/Pulse/Backup", "Kayıtlı yedek: ${l.size}, Download/Pulse/Backup içinde ${gb(l.sumOf { it.bytes })}"),
        if (last > 0) info("Last backup: ${date(last)}", "Son yedek: ${date(last)}") else null)
}

internal fun date(ms: Long): String = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT).format(java.util.Date(ms))

internal fun checkSdCard(c: Context): Finding {
    if (Build.VERSION.SDK_INT < 24) return info("Android 7 or newer is needed to check this", "Bunu kontrol etmek için Android 7 ya da üstü gerekir")
    val v = svc<StorageManager>(c, Context.STORAGE_SERVICE)?.storageVolumes.orEmpty().filter { it.isRemovable }
    if (v.isEmpty()) return warn("No SD card or USB drive is seen", "SD kart ya da USB bellek görünmüyor")
    return Finding(if (v.all { it.state == Environment.MEDIA_MOUNTED }) Lv.OK else Lv.BAD,
        v.joinToString("\n") { it.getDescription(c) + ": " + if (it.state == Environment.MEDIA_MOUNTED) tx("ready", "hazır") else tx("not usable", "kullanılamıyor") + " (${it.state})" })
}

// ---- apps and Pulse ----

internal fun crashEntries(c: Context): List<String> = CrashSaver.newestFirst(CrashSaver.readNow(c.applicationContext))

internal fun checkPulseCrash(c: Context): Finding {
    val e = crashEntries(c)
    if (e.isEmpty()) return ok("No Pulse crash or freeze is recorded", "Kayıtlı Pulse çökmesi ya da donması yok")
    return Finding(Lv.WARN, tx("${e.size} crash or freeze records. Newest:", "${e.size} çökme ya da donma kaydı. En yenisi:") + "\n" + e.first().lineSequence().first())
}

internal fun checkPulseSlow(c: Context): Finding {
    val frames = FrameWatch.all(c).filter { it.second.frames > 100 }.take(3)
    if (frames.isEmpty()) return info(if (PulseDiag.on(c)) "Nothing measured yet. Use Pulse for a while, then check again." else "Turn the analyzer on, use Pulse for a while, then check again.",
        if (PulseDiag.on(c)) "Henüz ölçüm yok. Pulse'ı bir süre kullan, sonra yeniden bak." else "Analizciyi aç, Pulse'ı bir süre kullan, sonra yeniden bak.")
    return Finding(if (frames.any { it.second.slowPct() > 20 || it.second.frozen > 0 }) Lv.WARN else Lv.OK,
        frames.joinToString("\n") { (k, s) -> "$k: ${s.slowPct()}% " + tx("slow frames", "yavaş kare") + if (s.frozen > 0) ", ${s.frozen} " + tx("freezes", "donma") else "" })
}

internal fun allowed(c: Context, op: String): Boolean = runCatching {
    @Suppress("DEPRECATION")
    val mode = svc<AppOpsManager>(c, Context.APP_OPS_SERVICE)?.checkOpNoThrow(op, android.os.Process.myUid(), c.packageName)
    mode == AppOpsManager.MODE_ALLOWED
}.getOrDefault(false)

internal fun usageAccess(c: Context) = allowed(c, "android:get_usage_stats")
internal fun overlayOk(c: Context) = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c)
internal fun writeOk(c: Context) = Build.VERSION.SDK_INT < 23 || Settings.System.canWrite(c)
internal fun unrestricted(c: Context, pkg: String = c.packageName) = Build.VERSION.SDK_INT < 23 || svc<PowerManager>(c, Context.POWER_SERVICE)?.isIgnoringBatteryOptimizations(pkg) == true
internal fun notifyOk(c: Context) = androidx.core.app.NotificationManagerCompat.from(c).areNotificationsEnabled()
private fun a11yOn(c: Context) = secure(c, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).split(':').any { it.startsWith(c.packageName + "/") }

internal fun checkPermissions(c: Context): Finding {
    val rows = listOf(
        tx("All files", "Tüm dosyalar") to Compat.isStorageManager(), tx("Notifications", "Bildirimler") to notifyOk(c),
        tx("Notification access", "Bildirim erişimi") to ListenerAccess.granted(c), tx("Usage access", "Kullanım erişimi") to usageAccess(c),
        tx("Display over other apps", "Diğer uygulamaların üzerinde gösterme") to overlayOk(c), tx("Accessibility", "Erişilebilirlik") to a11yOn(c),
        tx("Change system settings", "Sistem ayarlarını değiştirme") to writeOk(c), tx("Unrestricted battery", "Kısıtlamasız pil") to unrestricted(c),
    )
    val missing = rows.filter { !it.second }.map { it.first }
    return if (missing.isEmpty()) ok("All of them are allowed", "Hepsine izin verilmiş")
    else Finding(Lv.INFO, tx("Not allowed (only needed by the features that use them):", "İzin yok (yalnızca kullanan özellikler için gerekir):") + "\n" + missing.joinToString("\n"))
}

/** Every Pulse widget placed on the home screen, by provider. */
internal fun placedWidgets(c: Context): List<Pair<ComponentName, IntArray>> = runCatching {
    val m = AppWidgetManager.getInstance(c)
    m.installedProviders.map { it.provider }.filter { it.packageName == c.packageName }.map { it to m.getAppWidgetIds(it) }.filter { it.second.isNotEmpty() }
}.getOrDefault(emptyList())

internal fun checkWidgets(c: Context): Finding {
    val n = placedWidgets(c).sumOf { it.second.size }
    return join(if (n == 0) info("No Pulse widget is on the home screen", "Ana ekranda Pulse widget'ı yok") else info("Pulse widgets on the home screen: $n", "Ana ekrandaki Pulse widget'ları: $n"),
        if (!unrestricted(c)) warn("Battery limits can stop widgets from updating", "Pil kısıtlaması widget'ların güncellenmesini durdurabilir") else null)
}

internal fun checkBackground(c: Context): Finding = join(
    if (unrestricted(c)) ok("Pulse may work in the background", "Pulse arka planda çalışabiliyor") else warn("The phone limits Pulse in the background", "Telefon Pulse'ı arka planda kısıtlıyor"),
    if (svc<ActivityManager>(c, Context.ACTIVITY_SERVICE)?.let { Build.VERSION.SDK_INT >= 28 && it.isBackgroundRestricted } == true) bad("Background use of Pulse is turned off", "Pulse'ın arka plan kullanımı kapatılmış") else null,
    saver(c),
    info("Xiaomi, Huawei, Oppo and Samsung have their own limits too: allow autostart for the app", "Xiaomi, Huawei, Oppo ve Samsung'un ayrıca kendi kısıtlamaları var: uygulamaya otomatik başlatma izni ver"))

internal fun checkInstall(c: Context): Finding = join(space(c),
    if (Build.VERSION.SDK_INT >= 26 && !c.packageManager.canRequestPackageInstalls()) warn("Pulse may not install apps yet", "Pulse'ın henüz uygulama kurma izni yok") else ok("Installing from Pulse is allowed", "Pulse'tan kurulum izinli"))

internal fun checkAdmins(c: Context): Finding {
    val a = svc<DevicePolicyManager>(c, Context.DEVICE_POLICY_SERVICE)?.activeAdmins.orEmpty()
    if (a.isEmpty()) return ok("No device admin app is blocking removal", "Silmeyi engelleyen cihaz yöneticisi uygulaması yok")
    return Finding(Lv.INFO, tx("Device admins (turn one off before removing it):", "Cihaz yöneticileri (silmeden önce kapat):") + "\n" + a.joinToString("\n") { label(c, it.packageName) })
}

internal fun label(c: Context, pkg: String): String = runCatching { c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)

internal fun checkPopups(c: Context): Finding {
    val a11y = secure(c, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).split(':').map { it.substringBefore('/') }.filter { it.isNotBlank() && it != "null" }.distinct()
    val notif = secure(c, "enabled_notification_listeners").split(':').map { it.substringBefore('/') }.filter { it.isNotBlank() && it != "null" }.distinct()
    return join(info("Can control the screen: " + a11y.joinToString { label(c, it) }.ifEmpty { "none" }, "Ekranı kontrol edebilenler: " + a11y.joinToString { label(c, it) }.ifEmpty { "yok" }),
        info("Can read notifications: " + notif.joinToString { label(c, it) }.ifEmpty { "none" }, "Bildirimleri okuyabilenler: " + notif.joinToString { label(c, it) }.ifEmpty { "yok" }),
        info("Remove any app here that you do not know", "Burada tanımadığın bir uygulama varsa kaldır"))
}

// ---- notifications, sound ----

private fun dnd(c: Context): Finding? {
    if (Build.VERSION.SDK_INT < 23) return null
    val f = svc<NotificationManager>(c, Context.NOTIFICATION_SERVICE)?.currentInterruptionFilter ?: return null
    return if (f > NotificationManager.INTERRUPTION_FILTER_ALL) warn("Do Not Disturb is on", "Rahatsız Etme açık") else ok("Do Not Disturb is off", "Rahatsız Etme kapalı")
}

internal fun checkNotify(c: Context): Finding {
    val data = if (Build.VERSION.SDK_INT >= 24 && svc<ConnectivityManager>(c, Context.CONNECTIVITY_SERVICE)?.restrictBackgroundStatus == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED)
        warn("Data saver limits background data", "Veri tasarrufu arka plan verisini kısıtlıyor") else null
    return join(if (notifyOk(c)) ok("Pulse may show notifications", "Pulse bildirim gösterebiliyor") else bad("Notifications of Pulse are off", "Pulse bildirimleri kapalı"),
        dnd(c), saver(c), data, if (!unrestricted(c)) warn("Battery limits can delay Pulse's notifications", "Pil kısıtlaması Pulse bildirimlerini geciktirebilir") else null,
        info("For another app, use \"One app has a problem\"", "Başka bir uygulama için \"Bir uygulamada sorun var\"ı kullan"))
}

internal fun checkDnd(c: Context): Finding = dnd(c) ?: info("Android 6 or newer is needed to check this", "Bunu kontrol etmek için Android 6 ya da üstü gerekir")

internal fun checkSound(c: Context): Finding {
    val am = svc<AudioManager>(c, Context.AUDIO_SERVICE) ?: return info("Sound could not be read", "Ses okunamadı")
    fun vol(stream: Int, en: String, tr: String): Finding {
        val v = am.getStreamVolume(stream); val max = am.getStreamMaxVolume(stream).coerceAtLeast(1)
        return Finding(if (v == 0) Lv.BAD else if (v * 100 / max < 25) Lv.WARN else Lv.OK, tx("$en volume: ${v * 100 / max}%", "$tr sesi: %${v * 100 / max}"))
    }
    val out = if (Build.VERSION.SDK_INT >= 23) am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).mapNotNull {
        when (it.type) {
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> tx("Bluetooth device", "Bluetooth cihazı")
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET -> tx("wired headphones", "kablolu kulaklık")
            AudioDeviceInfo.TYPE_USB_HEADSET -> tx("USB headphones", "USB kulaklık")
            AudioDeviceInfo.TYPE_HDMI -> "HDMI"
            else -> null
        }
    }.distinct() else emptyList()
    val ringer = when (am.ringerMode) {
        AudioManager.RINGER_MODE_SILENT -> warn("The phone is on silent", "Telefon sessizde")
        AudioManager.RINGER_MODE_VIBRATE -> warn("The phone is on vibrate", "Telefon titreşimde")
        else -> null
    }
    return join(vol(AudioManager.STREAM_MUSIC, "Media", "Medya"), vol(AudioManager.STREAM_RING, "Ring", "Zil"), vol(AudioManager.STREAM_ALARM, "Alarm", "Alarm"), ringer,
        if (out.isNotEmpty()) warn("Sound may be going to: ${out.joinToString()}", "Ses şuraya gidiyor olabilir: ${out.joinToString()}") else null)
}

internal fun checkMic(c: Context): Finding {
    val am = svc<AudioManager>(c, Context.AUDIO_SERVICE) ?: return info("Sound could not be read", "Ses okunamadı")
    val busy = if (Build.VERSION.SDK_INT >= 24) am.activeRecordingConfigurations.size else 0
    return join(
        if (!c.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)) bad("No microphone is reported", "Mikrofon bildirilmiyor") else ok("The phone has a microphone", "Telefonda mikrofon var"),
        if (am.isMicrophoneMute) bad("The microphone is muted", "Mikrofon sessize alınmış") else null,
        if (busy > 0) warn("Something is recording right now", "Şu an bir şey kayıt yapıyor") else null,
        info("Android 12 and newer have a microphone switch in the quick settings: it must be on", "Android 12 ve üstünde hızlı ayarlarda mikrofon anahtarı var: açık olmalı"))
}

// ---- network and phone ----

private fun airplane(c: Context): Finding? = if (global(c, Settings.Global.AIRPLANE_MODE_ON) == 1) bad("Airplane mode is on", "Uçak modu açık") else null

internal fun checkInternet(c: Context): Finding {
    val cm = svc<ConnectivityManager>(c, Context.CONNECTIVITY_SERVICE) ?: return info("Network could not be read", "Ağ okunamadı")
    @Suppress("DEPRECATION")
    val online = cm.activeNetworkInfo?.isConnected == true
    val caps = if (Build.VERSION.SDK_INT >= 23) cm.activeNetwork?.let { cm.getNetworkCapabilities(it) } else null
    if (!online) return join(bad("Not connected to any network", "Hiçbir ağa bağlı değil"), airplane(c))
    val wifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    val works = if (Build.VERSION.SDK_INT >= 23 && caps != null) {
        if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)) bad("This network wants you to sign in first (open any web page)", "Bu ağ önce giriş yapmanı istiyor (bir web sayfası aç)")
        else if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) ok("The internet works", "İnternet çalışıyor")
        else bad("Connected, but there is no internet", "Bağlı ama internet yok")
    } else ok("Connected", "Bağlı")
    @Suppress("DEPRECATION")
    val rssi = if (wifi) svc<WifiManager>(c, Context.WIFI_SERVICE)?.connectionInfo?.rssi else null
    return join(works, info(if (wifi) "Using Wi-Fi" else "Using mobile data or cable", if (wifi) "Wi-Fi kullanılıyor" else "Mobil veri ya da kablo kullanılıyor"),
        if (rssi != null && rssi in -126..-75) warn("The Wi-Fi signal is weak: move closer to the router", "Wi-Fi sinyali zayıf: modeme yaklaş") else null,
        if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true) warn("A VPN is on. Turn it off to test without it.", "VPN açık. Onsuz denemek için kapat.") else null)
}

internal fun checkBluetooth(c: Context): Finding = join(
    if (!c.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH)) info("This phone reports no Bluetooth", "Bu telefonda Bluetooth bildirilmiyor")
    else if (global(c, "bluetooth_on") == 0) warn("Bluetooth is off", "Bluetooth kapalı") else ok("Bluetooth is on", "Bluetooth açık"),
    info("Forget the device, then pair it again if it still fails", "Yine olmazsa cihazı unut, sonra yeniden eşleştir"))

internal fun checkSim(c: Context): Finding {
    val t = svc<TelephonyManager>(c, Context.TELEPHONY_SERVICE) ?: return info("This device has no phone part", "Bu cihazda telefon bölümü yok")
    val sim = when (t.simState) {
        TelephonyManager.SIM_STATE_READY -> ok("SIM card is ready" + t.networkOperatorName.let { if (it.isNullOrBlank()) "" else ": $it" }, "SIM kart hazır" + t.networkOperatorName.let { if (it.isNullOrBlank()) "" else ": $it" })
        TelephonyManager.SIM_STATE_ABSENT -> bad("No SIM card: take it out and put it back", "SIM kart yok: çıkarıp yeniden tak")
        TelephonyManager.SIM_STATE_PIN_REQUIRED, TelephonyManager.SIM_STATE_PUK_REQUIRED -> bad("The SIM card is locked with a PIN", "SIM kart PIN ile kilitli")
        else -> warn("The SIM card is not ready", "SIM kart hazır değil")
    }
    return join(sim, airplane(c))
}

internal fun checkMobileData(c: Context): Finding = join(
    if (global(c, "mobile_data") == 0) bad("Mobile data is off", "Mobil veri kapalı") else ok("Mobile data is allowed", "Mobil veri açık"), checkSim(c))

internal fun checkAirplane(c: Context): Finding = airplane(c) ?: ok("Airplane mode is off", "Uçak modu kapalı")

// ---- keyboard, home screen, screen ----

internal fun checkKeyboard(c: Context): Finding {
    val imm = svc<InputMethodManager>(c, Context.INPUT_METHOD_SERVICE) ?: return info("Keyboards could not be read", "Klavyeler okunamadı")
    val cur = secure(c, Settings.Secure.DEFAULT_INPUT_METHOD).substringBefore('/')
    val enabled = imm.enabledInputMethodList.map { it.packageName }.distinct()
    return join(if (cur.isEmpty()) bad("No keyboard is chosen", "Seçili klavye yok") else ok("Keyboard in use: ${label(c, cur)}", "Kullanılan klavye: ${label(c, cur)}"),
        info("Turned on: " + enabled.joinToString { label(c, it) }, "Açık olanlar: " + enabled.joinToString { label(c, it) }))
}

internal fun checkLauncher(c: Context): Finding {
    val p = c.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
    return if (p == null || p == "android") warn("No default home screen is chosen", "Varsayılan ana ekran seçilmemiş") else info("Home screen: ${label(c, p)}", "Ana ekran: ${label(c, p)}")
}

internal fun checkRotate(c: Context): Finding =
    if (system(c, Settings.System.ACCELEROMETER_ROTATION) == 0) warn("Auto-rotate is off", "Otomatik döndürme kapalı") else ok("Auto-rotate is on", "Otomatik döndürme açık")

internal fun checkBright(c: Context): Finding {
    val auto = system(c, Settings.System.SCREEN_BRIGHTNESS_MODE) == 1
    val v = system(c, Settings.System.SCREEN_BRIGHTNESS)
    return Finding(if (!auto && v in 0..40) Lv.WARN else Lv.OK, tx(if (auto) "Adaptive brightness is on" else "Brightness is set by hand" + if (v in 0..40) " and very low" else "",
        if (auto) "Uyarlanabilir parlaklık açık" else "Parlaklık elle ayarlı" + if (v in 0..40) " ve çok düşük" else ""))
}

internal fun checkTimeout(c: Context): Finding {
    val s = system(c, Settings.System.SCREEN_OFF_TIMEOUT) / 1000
    return if (s < 0) info("Could not be read", "Okunamadı") else Finding(if (s <= 30) Lv.WARN else Lv.OK, tx("The screen turns off after $s seconds", "Ekran $s saniye sonra kapanıyor"))
}

internal fun checkFont(c: Context): Finding {
    val f = c.resources.configuration.fontScale
    return Finding(if (f > 1.15f || f < 0.9f) Lv.WARN else Lv.OK, tx("Font size: ${"%.0f".format(f * 100)}% of normal", "Yazı boyutu: normalin %${"%.0f".format(f * 100)} kadarı"))
}

internal fun checkColours(c: Context): Finding {
    val inv = secure(c, "accessibility_display_inversion_enabled") == "1"
    val dal = secure(c, "accessibility_display_daltonizer_enabled") == "1"
    return join(if (inv) bad("Colour inversion is on", "Renk tersine çevirme açık") else null, if (dal) bad("A colour filter is on", "Renk filtresi açık") else null,
        if (!inv && !dal) ok("No colour filter is on. Also check the blue light (eye comfort) mode.", "Renk filtresi yok. Mavi ışık (göz konforu) modunu da kontrol et.") else null)
}

internal fun checkRefresh(c: Context): Finding {
    val d = svc<DisplayManager>(c, Context.DISPLAY_SERVICE)?.getDisplay(android.view.Display.DEFAULT_DISPLAY) ?: return info("Screen could not be read", "Ekran okunamadı")
    val now = d.refreshRate.toInt()
    val max = if (Build.VERSION.SDK_INT >= 23) d.supportedModes.maxOf { it.refreshRate }.toInt() else now
    return Finding(if (now < max - 5) Lv.INFO else Lv.OK, tx("Screen runs at $now Hz (the screen can do $max Hz)", "Ekran $now Hz çalışıyor (en fazla $max Hz)"))
}

internal fun checkSensors(c: Context): Finding {
    val sm = svc<SensorManager>(c, Context.SENSOR_SERVICE) ?: return info("Sensors could not be read", "Sensörler okunamadı")
    val rows = listOf(Sensor.TYPE_ACCELEROMETER to tx("Motion", "Hareket"), Sensor.TYPE_GYROSCOPE to tx("Gyroscope", "Jiroskop"), Sensor.TYPE_PROXIMITY to tx("Proximity", "Yakınlık"),
        Sensor.TYPE_LIGHT to tx("Light", "Işık"), Sensor.TYPE_MAGNETIC_FIELD to tx("Compass", "Pusula"))
    return Finding(Lv.INFO, rows.joinToString("\n") { (t, n) -> n + ": " + if (sm.getDefaultSensor(t) != null) tx("present", "var") else tx("not on this phone", "bu telefonda yok") })
}

// ---- camera, time, location, security ----

internal fun checkCamera(c: Context): Finding {
    val n = runCatching { svc<CameraManager>(c, Context.CAMERA_SERVICE)?.cameraIdList?.size ?: 0 }.getOrDefault(-1)
    val off = svc<DevicePolicyManager>(c, Context.DEVICE_POLICY_SERVICE)?.getCameraDisabled(null) == true
    return join(
        if (off) bad("The camera is turned off by a device admin (work profile)", "Kamera bir cihaz yöneticisi (iş profili) tarafından kapatılmış")
        else if (n < 0) bad("The camera service does not answer: restart the phone", "Kamera servisi yanıt vermiyor: telefonu yeniden başlat")
        else if (n == 0) bad("No camera is reported", "Kamera bildirilmiyor") else ok("Cameras seen: $n", "Görünen kamera: $n"),
        info("Close other camera or torch apps. Android 12 and newer also have a camera switch in quick settings.", "Diğer kamera ve fener uygulamalarını kapat. Android 12 ve üstünde hızlı ayarlarda kamera anahtarı da var."))
}

internal fun checkTime(c: Context): Finding = join(
    info("Phone time: ${date(System.currentTimeMillis())} (${TimeZone.getDefault().id})", "Telefon saati: ${date(System.currentTimeMillis())} (${TimeZone.getDefault().id})"),
    if (global(c, Settings.Global.AUTO_TIME) == 0) warn("Automatic time is off", "Otomatik saat kapalı") else ok("Automatic time is on", "Otomatik saat açık"),
    if (global(c, Settings.Global.AUTO_TIME_ZONE) == 0) warn("Automatic time zone is off", "Otomatik saat dilimi kapalı") else null)

internal fun checkLocation(c: Context): Finding {
    val lm = svc<LocationManager>(c, Context.LOCATION_SERVICE) ?: return info("Location could not be read", "Konum okunamadı")
    val gps = runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
    val net = runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)
    return join(if (!gps && !net) bad("Location is off", "Konum kapalı") else ok("Location is on", "Konum açık"),
        if (!gps && net) warn("Precise (GPS) location is off", "Hassas (GPS) konum kapalı") else null,
        info("GPS needs open sky: indoors it is often wrong", "GPS açık gökyüzü ister: içeride sıkça yanlış olur"))
}

internal fun checkLock(c: Context): Finding = join(
    if (Build.VERSION.SDK_INT >= 23 && svc<KeyguardManager>(c, Context.KEYGUARD_SERVICE)?.isDeviceSecure == false) warn("No screen lock is set", "Ekran kilidi ayarlanmamış") else ok("A screen lock is set", "Ekran kilidi ayarlı"),
    if (c.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)) info("Clean and dry the reader; add the same finger twice if it often fails", "Okuyucuyu sil ve kurula; sık hata verirse aynı parmağı iki kez ekle") else null)

internal fun checkNfc(c: Context): Finding {
    val a = runCatching { android.nfc.NfcAdapter.getDefaultAdapter(c) }.getOrNull() ?: return info("This phone has no NFC", "Bu telefonda NFC yok")
    return if (a.isEnabled) ok("NFC is on", "NFC açık") else warn("NFC is off", "NFC kapalı")
}

internal fun checkDeveloper(c: Context): Finding = join(
    if (global(c, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED) == 1) warn("Developer options are on", "Geliştirici seçenekleri açık") else ok("Developer options are off", "Geliştirici seçenekleri kapalı"),
    if (global(c, Settings.Global.ADB_ENABLED) == 1) warn("USB debugging is on: turn it off if you do not use it", "USB hata ayıklama açık: kullanmıyorsan kapat") else null)

internal fun checkRestart(c: Context): Finding {
    val h = SystemClock.elapsedRealtime() / 3_600_000L
    val why = runCatching { ProcessBuilder("getprop", "sys.boot.reason").start().inputStream.bufferedReader().readText().trim() }.getOrDefault("")
    return join(info("Last restart: ${h / 24} days ${h % 24} hours ago", "Son yeniden başlatma: ${h / 24} gün ${h % 24} saat önce"),
        if (why.contains("panic") || why.contains("watchdog") || why.contains("thermal")) bad("The last restart was not normal: $why", "Son yeniden başlatma normal değildi: $why")
        else if (why.isNotEmpty()) info("Reason: $why", "Nedeni: $why") else null, heat(c))
}

internal fun checkUpdate(c: Context): Finding = join(info("Android ${Build.VERSION.RELEASE}", "Android ${Build.VERSION.RELEASE}"), space(c), checkInternet(c))
