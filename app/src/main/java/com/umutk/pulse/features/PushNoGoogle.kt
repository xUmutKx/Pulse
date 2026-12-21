package com.umutk.pulse.features

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.AppIcon
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PHead
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.Shell
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Notifications on a phone without Google Play services.
 *
 * Most apps get their pushes through Google's FCM, which lives in Play services (com.google.android.gms) and needs
 * Google Services Framework (com.google.android.gsf) for its device id. Without them such an app only shows a notification
 * while it runs. What can be done, from small to big:
 *  - apps with their own connection (Telegram, Signal, WhatsApp, mail apps over IMAP) only need to stay awake:
 *    Doze exemption, background allowed, standby bucket "active" (root or Shizuku);
 *  - apps that speak UnifiedPush get pushes through Pulse itself (PulseUp: its own distributor, no other app) instead of Google;
 *  - FCM-only apps need Play services or microG. Play services can be kept "slim": every heavy part (location, ads, wear,
 *    nearby, fitness, cast, pay, games, updates ...) is switched off by root and only the push, account and check-in parts stay.
 *    Everything Pulse switches off is remembered and can be switched back on with one button.
 */
object PushNoGoogle {
    const val GMS = "com.google.android.gms"
    const val GSF = "com.google.android.gsf"
    private const val SP = "push_no_google"

    /** Apps known to keep their own connection when Google is missing (with a hint where it is set when there is one). */
    val OWN: Map<String, Pair<String, String>> = mapOf(
        "org.telegram.messenger" to ("Settings > Notifications > Keep-alive service" to "Ayarlar > Bildirimler > Canlı tutma servisi"),
        "org.telegram.messenger.web" to ("Settings > Notifications > Keep-alive service" to "Ayarlar > Bildirimler > Canlı tutma servisi"),
        "org.telegram.plus" to ("" to ""), "tw.nekomimi.nekogram" to ("" to ""), "org.thunderdog.challegram" to ("" to ""),
        "org.thoughtcrime.securesms" to ("" to ""), "im.molly.app" to ("" to ""),
        "com.whatsapp" to ("" to ""), "com.whatsapp.w4b" to ("" to ""),
        "ch.threema.app" to ("" to ""), "ch.threema.app.libre" to ("" to ""),
        "eu.faircode.email" to ("" to ""), "com.fsck.k9" to ("" to ""), "net.thunderbird.android" to ("" to ""), "de.tutao.tutanota" to ("" to ""),
        "im.vector.app" to ("" to ""), "chat.schildi.android" to ("" to ""), "org.briarproject.briar.android" to ("" to ""),
        "com.wire" to ("" to ""), "de.pixart.messenger" to ("" to ""), "eu.siacs.conversations" to ("" to ""),
    )

    enum class Way { OWN, UNIFIED, FCM, NONE }

    data class AppPush(val pkg: String, val label: String, val way: Way, val awake: Boolean)

    fun installed(c: Context, pkg: String) = runCatching { c.packageManager.getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS); true }.getOrDefault(false)
    fun enabled(c: Context, pkg: String) = runCatching { c.packageManager.getApplicationInfo(pkg, 0).enabled }.getOrDefault(false)

    /** The size of an installed package's APK files, in MB (0 when not installed). */
    fun sizeMb(c: Context, pkg: String): Long = runCatching {
        val ai = c.packageManager.getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS)
        (listOf(ai.sourceDir) + (ai.splitSourceDirs?.toList() ?: emptyList())).sumOf { java.io.File(it).length() } / 1_048_576
    }.getOrDefault(0L)

    fun microG(c: Context): Boolean = installed(c, GMS) && runCatching {
        c.packageManager.getPackageInfo(GMS, 0).applicationInfo?.loadLabel(c.packageManager)?.toString().orEmpty().contains("microG", true)
    }.getOrDefault(false)

    /** microG builds under another package name (ReVanced GmsCore, Vanced microG, Morphe): only apps patched for them can use them. */
    val ALT_MICROG = listOf("app.revanced.android.gms", "com.mgoogle.android.gms", "app.morphe.android.gms")
    fun altMicroG(c: Context): String? = ALT_MICROG.firstOrNull { installed(c, it) }

    /**
     * Root, without flashing anything: brings back Play services, the framework and the Play Store when they were removed for this user or
     * switched off (pm install-existing / enable), and every part the slim mode switched off. Google sign-in works again in every app.
     */
    fun restoreGoogle(c: Context): Boolean {
        if (Shell.root != true && !Shell.detectRoot()) return false
        Shell.runRoot(listOf(GMS, GSF, "com.android.vending", "com.google.android.gsf.login").joinToString("; ") { "pm install-existing --user 0 $it >/dev/null 2>&1; pm enable --user 0 $it >/dev/null 2>&1; pm unsuspend --user 0 $it >/dev/null 2>&1" })
        slim(c, false)
        Shell.runRoot("cmd appops set $GMS RUN_ANY_IN_BACKGROUND allow; cmd deviceidle whitelist +$GMS")
        return installed(c, GMS) && enabled(c, GMS)
    }

    /** UnifiedPush distributors (ntfy, NextPush, Sunup ...) on the phone. */
    fun distributors(c: Context): List<String> = runCatching {
        c.packageManager.queryBroadcastReceivers(Intent("org.unifiedpush.android.distributor.REGISTER"), 0).map { it.activityInfo.packageName }.distinct()
    }.getOrDefault(emptyList())

    private fun hasService(c: Context, pkg: String, action: String) = runCatching { c.packageManager.queryIntentServices(Intent(action).setPackage(pkg), PackageManager.MATCH_DISABLED_COMPONENTS).isNotEmpty() }.getOrDefault(false)
    private fun hasReceiver(c: Context, pkg: String, action: String) = runCatching { c.packageManager.queryBroadcastReceivers(Intent(action).setPackage(pkg), PackageManager.MATCH_DISABLED_COMPONENTS).isNotEmpty() }.getOrDefault(false)

    /** How [pkg] gets its notifications: its own connection, UnifiedPush, Google's FCM, or no push at all. */
    fun way(c: Context, pkg: String): Way = when {
        pkg in OWN -> Way.OWN
        hasReceiver(c, pkg, "org.unifiedpush.android.connector.MESSAGE") -> Way.UNIFIED
        hasService(c, pkg, "com.google.firebase.MESSAGING_EVENT") || hasReceiver(c, pkg, "com.google.android.c2dm.intent.RECEIVE") -> Way.FCM
        else -> Way.NONE
    }

    /** Doze-exempt and allowed to run in the background. */
    fun isAwake(c: Context, pkg: String): Boolean = runCatching {
        val pm = c.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        val ai = c.packageManager.getApplicationInfo(pkg, 0)
        val ops = c.getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
        @Suppress("DEPRECATION")
        pm.isIgnoringBatteryOptimizations(pkg) && ops.checkOpNoThrow("android:run_any_in_background", ai.uid, pkg) == android.app.AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    /** Apps that can post notifications (they ask for POST_NOTIFICATIONS or receive pushes), user apps first. */
    fun apps(c: Context): List<AppPush> {
        val pm = c.packageManager
        val all = runCatching { pm.getInstalledPackages(PackageManager.GET_PERMISSIONS) }.getOrDefault(emptyList())
        return all.mapNotNull { pi ->
            val ai = pi.applicationInfo ?: return@mapNotNull null
            if (pi.packageName == c.packageName || pi.packageName == GMS || pi.packageName == GSF) return@mapNotNull null
            val user = ai.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM == 0 || ai.flags and android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0
            if (!user) return@mapNotNull null
            val notif = pi.requestedPermissions?.contains("android.permission.POST_NOTIFICATIONS") == true
            val w = way(c, pi.packageName)
            if (!notif && w == Way.NONE) return@mapNotNull null
            AppPush(pi.packageName, ai.loadLabel(pm).toString(), w, isAwake(c, pi.packageName))
        }.sortedWith(compareBy({ it.way.ordinal }, { it.label.lowercase() }))
    }

    fun kept(c: Context): Set<String> = c.getSharedPreferences(SP, 0).getStringSet("awake", emptySet()) ?: emptySet()

    /** Keeps [pkg] awake (or gives it back to Android's battery rules). Needs root or Shizuku. */
    fun keepAwake(c: Context, pkg: String, on: Boolean): Boolean {
        if (!Regex("[A-Za-z0-9_.]+").matches(pkg)) return false
        Shell.run(
            if (on) "cmd deviceidle whitelist +$pkg; cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow; cmd appops set $pkg RUN_IN_BACKGROUND allow; am set-standby-bucket $pkg active"
            else "cmd deviceidle whitelist -$pkg"
        )
        val sp = c.getSharedPreferences(SP, 0)
        sp.edit().putStringSet("awake", kept(c).let { if (on) it + pkg else it - pkg }).apply()
        return isAwake(c, pkg) == on
    }

    /** Puts the kept apps back into the "active" bucket (Android lowers the bucket of apps not opened for a while). */
    fun refresh(c: Context) {
        val k = kept(c).filter { Regex("[A-Za-z0-9_.]+").matches(it) }
        if (k.isEmpty() || !(Shell.root == true || Shell.shizuku == 2)) return
        Shell.run(k.joinToString("; ") { "cmd deviceidle whitelist +$it; am set-standby-bucket $it active" })
    }

    // ---- slim Play services ----

    /** Parts of Play services that have nothing to do with push: switched off in the slim mode. */
    private val HEAVY = listOf(
        ".ads.", ".ads_", "AdRequest", "adid", ".analytics.", ".measurement.", ".location.", "Geofenc", "GeoFenc", ".places.", ".fitness.",
        ".wearable.", ".nearby.", ".cast.", ".cast_", "mdns", ".tapandpay.", ".pay.", ".wallet.", ".games.", ".update.", "SystemUpdate",
        ".feedback.", ".romanesco.", ".backup.", ".instantapps.", ".icing.", ".appindexing.", ".photos.",
        ".smartdevice.", ".trustagent.", ".personalsafety.", ".thunderbird.", ".udc.", ".usagereporting.", ".stats.", ".clearcut.",
        ".matchstick.", ".car.", ".carsetup.", ".googlehelp.", ".mobiledataplan.", ".semanticlocation.", ".audiomodem.", ".beacon.",
        ".contextmanager.", ".awareness.", ".kids.", ".family.", ".gass.", ".dck.", ".nearbysharing.", ".exposurenotification.",
    )
    /** Never switched off: push, the account, check-in (the device id FCM needs), the module loader and boot. */
    private val KEEP = listOf(
        ".gcm.", "Gcm", ".chimera.", "Chimera", ".checkin.", "Checkin", ".auth.", "Auth", "Account", "Login", ".common.",
        "PersistentApi", "PersistentDirectBoot", "BootReceiver", "BootCompleted", "Container", "phenotype", "Phenotype", "firebase", "Firebase",
        "c2dm", "C2dm", "MessagingService", "PushMessaging", ".provision.", "SetupWizard",
        // Google's "Is it you?" sign-in approvals, passkeys and the integrity check they need; SMS code reading (WhatsApp, banks)
        "droidguard", "DroidGuard", ".fido.", "Fido", "integrity", "Integrity", ".phone.", "SmsRetriever", "SmsCode", ".constellation.", "Constellation",
        ".security.", "Verif", "Notification",
    )

    fun slimmed(c: Context): Set<String> = c.getSharedPreferences(SP, 0).getStringSet("slim", emptySet()) ?: emptySet()

    /** The components of Play services that the slim mode switches off. */
    fun heavyParts(c: Context): List<String> = runCatching {
        val flags = PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS or PackageManager.GET_ACTIVITIES or PackageManager.GET_PROVIDERS or PackageManager.MATCH_DISABLED_COMPONENTS
        val pi = c.packageManager.getPackageInfo(GMS, flags)
        val names = (pi.services.orEmpty().map { it.name } + pi.receivers.orEmpty().map { it.name } + pi.providers.orEmpty().map { it.name } + pi.activities.orEmpty().map { it.name }).distinct()
        names.filter { n -> HEAVY.any { n.contains(it) } && KEEP.none { n.contains(it) } }
    }.getOrDefault(emptyList())

    /** Root: switches the heavy parts of Play services off (true) or every part Pulse switched off back on (false). Returns how many changed. */
    fun slim(c: Context, on: Boolean): Int {
        if (Shell.root != true && !Shell.detectRoot()) return -1
        val list = if (on) heavyParts(c) else slimmed(c).toList()
        if (list.isEmpty()) return 0
        val verb = if (on) "disable" else "enable"
        list.chunked(40).forEach { part -> Shell.runRoot(part.joinToString("; ") { "pm $verb '$GMS/$it' >/dev/null 2>&1" }) }
        // push must be able to wake the phone: Play services and the framework stay out of Doze
        if (on) Shell.runRoot("cmd deviceidle whitelist +$GMS; cmd deviceidle whitelist +$GSF; cmd appops set $GMS RUN_ANY_IN_BACKGROUND allow")
        val sp = c.getSharedPreferences(SP, 0)
        sp.edit().putStringSet("slim", if (on) slimmed(c) + list else emptySet()).apply()
        return list.size
    }
}

@Composable
fun PushNoGoogleScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var apps by remember { mutableStateOf<List<PushNoGoogle.AppPush>?>(null) }
    var note by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var gms by remember { mutableStateOf(false) }
    var gmsOn by remember { mutableStateOf(false) }
    var gsf by remember { mutableStateOf(false) }
    var micro by remember { mutableStateOf(false) }
    var alt by remember { mutableStateOf<String?>(null) }
    var gmsMb by remember { mutableStateOf(0L) }
    var dist by remember { mutableStateOf<List<String>>(emptyList()) }
    var slim by remember { mutableStateOf(0) }
    var heavy by remember { mutableStateOf(0) }
    var canShell by remember { mutableStateOf(false) }
    fun reload() = scope.launch {
        withContext(Dispatchers.IO) {
            if (Shell.root == null) Shell.detectRoot()
            canShell = Shell.root == true || Shell.shizuku == 2
            gms = PushNoGoogle.installed(ctx, PushNoGoogle.GMS); gmsOn = PushNoGoogle.enabled(ctx, PushNoGoogle.GMS)
            gsf = PushNoGoogle.installed(ctx, PushNoGoogle.GSF); micro = PushNoGoogle.microG(ctx); alt = PushNoGoogle.altMicroG(ctx)
            gmsMb = PushNoGoogle.sizeMb(ctx, PushNoGoogle.GMS)
            dist = PushNoGoogle.distributors(ctx)
            slim = PushNoGoogle.slimmed(ctx).size
            heavy = if (gms && !micro) PushNoGoogle.heavyParts(ctx).size else 0
            PushNoGoogle.refresh(ctx)
        }
        apps = withContext(Dispatchers.IO) { PushNoGoogle.apps(ctx) }
    }
    LaunchedEffect(Unit) { reload() }
    val good = Color(0xFF2E7D32); val bad = Color(0xFFC42B1C); val warn = Color(0xFFE0A100)

    @Composable
    fun StatusRow(icon: String, title: String, value: String, ok: Boolean?) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon(icon, T.text, 20.dp)
            Text(title, color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
            Text(value, color = when (ok) { true -> good; false -> bad; null -> T.sub }, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clickable { onBack() }.padding(10.dp)) { PIcon("back", T.text, 22.dp) }
                Box(Modifier.weight(1f)) { PHead(tr("Notifications without Google", "Google'sız bildirimler")) }
                Box(Modifier.clickable { reload() }.padding(10.dp)) { PIcon("refresh", T.text, 22.dp) }
            }
        }
        if (note.isNotEmpty()) item { Text(note, color = Look.accent, fontSize = 12.sp) }
        item {
            PCard {
                StatusRow("apps", "Play services", when { micro -> "microG"; !gms -> tr("Missing", "Yok"); !gmsOn -> tr("Disabled", "Kapalı"); else -> "$gmsMb MB" }, if (micro) true else gms && gmsOn)
                StatusRow("settings", "Services Framework", if (gsf) tr("Present", "Var") else tr("Missing", "Yok"), gsf || micro)
                StatusRow("globe", "UnifiedPush", if (dist.isEmpty()) tr("No distributor", "Dağıtıcı yok") else dist.joinToString { it.substringAfterLast('.') }, dist.isNotEmpty())
                StatusRow("lock", "Root / Shizuku", if (Shell.root == true) "Root" else if (Shell.shizuku == 2) "Shizuku" else tr("None", "Yok"), canShell)
            }
        }
        // a microG under another name (ReVanced's GmsCore): it serves only the apps patched for it; Google sign-in in the other apps needs
        // com.google.android.gms, which root can bring back without flashing anything
        if (alt != null || !gms || !gmsOn) item {
            PCard {
                if (alt != null) {
                    StatusRow("apps", "microG", alt!!, null)
                    Text(tr("This microG has its own package name: only apps made for it (ReVanced YouTube, YouTube Music) sign in with it. Other apps look for com.google.android.gms.",
                        "Bu microG'nin paket adı farklı: yalnız ona göre yapılmış uygulamalar (ReVanced YouTube, YouTube Music) onunla giriş yapar. Diğer uygulamalar com.google.android.gms arar."), color = T.sub, fontSize = 12.sp)
                }
                Spacer(Modifier.padding(top = 6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (alt != null) PButton(tr("Its accounts", "Hesapları"), Modifier.weight(1f), compact = true) {
                        runCatching { ctx.packageManager.getLaunchIntentForPackage(alt!!)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)?.let { ctx.startActivity(it) } }
                    }
                    PButton(tr("Bring Google back", "Google'ı geri getir"), Modifier.weight(1f), compact = true) {
                        if (busy) return@PButton
                        busy = true
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { PushNoGoogle.restoreGoogle(ctx) }
                            note = if (ok) tr("Play services are back: sign in again", "Play hizmetleri geri geldi: yeniden giriş yap") else if (Shell.root != true) tr("Root is needed", "Root gerekli") else tr("Play services are not on this phone's system: install microG as com.google.android.gms", "Play hizmetleri bu telefonun sisteminde yok: microG'yi com.google.android.gms olarak kur")
                            busy = false; reload()
                        }
                    }
                }
                // real microG under Google's own name, for every app: the Magisk module installs it as a system app with signature spoofing
                PButton(tr("microG for every app (Magisk)", "Her uygulama için microG (Magisk)"), Modifier.fillMaxWidth().padding(top = 6.dp), compact = true) {
                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/nift4/microg_installer_revived/releases")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            }
        }
        // slim Play services: only while the real one is installed and root is there
        if (gms && !micro) item {
            PCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PIcon("performance", T.text, 22.dp)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(tr("Slim Play services", "Play hizmetlerini incelt"), color = T.text, fontSize = 15.sp)
                        Text(if (slim > 0) tr("$slim parts off, push stays", "$slim parça kapalı, bildirim açık") else tr("$heavy parts can go off, push stays", "$heavy parça kapanabilir, bildirim kalır"), color = T.sub, fontSize = 12.sp)
                    }
                    PSwitch(slim > 0, { on ->
                        if (busy) return@PSwitch
                        busy = true
                        scope.launch {
                            val n = withContext(Dispatchers.IO) { PushNoGoogle.slim(ctx, on) }
                            note = when { n < 0 -> tr("Root is needed", "Root gerekli"); on -> tr("$n parts switched off", "$n parça kapatıldı"); else -> tr("$n parts back on", "$n parça geri açıldı") }
                            busy = false; reload()
                        }
                    }, enabled = Shell.root == true && !busy)
                }
            }
        }
        if (gms && !gsf && !micro) item { Text(tr("Services Framework (com.google.android.gsf) is missing: Google push cannot register without it.", "Services Framework (com.google.android.gsf) yok: Google bildirimleri onsuz kayıt olamaz."), color = warn, fontSize = 12.sp) }
        // the apps, grouped by how their notifications arrive
        val list = apps
        if (list == null) item { com.umutk.pulse.Busy() }
        else {
            val groups = list.groupBy { it.way }
            listOf(
                PushNoGoogle.Way.OWN to tr("Own connection: works when kept awake", "Kendi bağlantısı: uyanık tutulunca çalışır"),
                PushNoGoogle.Way.UNIFIED to tr("UnifiedPush: Pulse delivers it itself", "UnifiedPush: Pulse kendisi ulaştırır"),
                PushNoGoogle.Way.FCM to (if (gms && gmsOn || micro) tr("Google push", "Google bildirimi") else tr("Google push only: needs Play services or microG", "Yalnız Google bildirimi: Play hizmetleri veya microG gerekir")),
                PushNoGoogle.Way.NONE to tr("Only while open", "Yalnız açıkken"),
            ).forEach { (w, head) ->
                val g = groups[w].orEmpty()
                if (g.isEmpty()) return@forEach
                item(key = "h" + w.name) { Text(head, color = T.sub, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp)) }
                items(g, key = { it.pkg }) { a ->
                    var awake by remember(a.pkg, a.awake) { mutableStateOf(a.awake) }
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(a.pkg, 34.dp)
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text(a.label, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val hint = PushNoGoogle.OWN[a.pkg]?.let { tr(it.first, it.second) }.orEmpty()
                            if (hint.isNotEmpty()) Text(hint, color = T.sub, fontSize = 11.sp, maxLines = 2)
                        }
                        Spacer(Modifier.width(8.dp))
                        PIcon("power", if (awake) good else T.sub, 18.dp)
                        Spacer(Modifier.width(6.dp))
                        PSwitch(awake, { on ->
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { PushNoGoogle.keepAwake(ctx, a.pkg, on) }
                                if (ok) awake = on else note = tr("Needs root or Shizuku", "Root veya Shizuku gerekli")
                            }
                        }, enabled = canShell)
                    }
                }
            }
        }
        // Google's "Is it you?" sign-in approvals: they come through Play services' own account part, never through an app's push
        item {
            val openTool = com.umutk.pulse.LocalOpenTool.current
            PCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PIcon("shieldOk", T.text, 22.dp)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(tr("Google sign-in approvals", "Google giriş onayları"), color = T.text, fontSize = 15.sp)
                        Text(when {
                            micro -> tr("microG shows no \"Is it you?\" prompt: use a code", "microG \"Sen misin?\" istemi göstermez: kod kullan")
                            !gms || !gmsOn -> tr("No Play services: no prompt. Use a code (Try another way)", "Play hizmetleri yok: istem gelmez. Kod kullan (Başka bir yol dene)")
                            !gsf -> tr("Services Framework missing: prompts can't arrive", "Services Framework yok: istem gelemez")
                            else -> tr("Prompts arrive when the account is added to the phone; slim mode keeps them", "Hesap telefona ekliyse istem gelir; inceltme bunu korur")
                        }, color = T.sub, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.padding(top = 6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PButton(tr("Codes", "Kodlar"), Modifier.weight(1f), compact = true) { openTool("authenticator") }
                    PButton(tr("Accounts", "Hesaplar"), Modifier.weight(1f), compact = true) {
                        runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_SYNC_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                    PButton(tr("2-Step", "2 Adım"), Modifier.weight(1f), compact = true) {
                        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://myaccount.google.com/signinoptions/two-step-verification")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                }
            }
        }
        // the ways to get Google push back, smallest first
        item {
            PCard {
                Text(tr("Get Google push back", "Google bildirimlerini geri getir"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.padding(top = 4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PButton("microG", Modifier.weight(1f), compact = true) { openStore(ctx, "com.google.android.gms") }
                    PButton(tr("Battery", "Pil"), Modifier.weight(1f), compact = true) { runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                }
            }
        }
        item { Spacer(Modifier.padding(bottom = 24.dp)) }
    }
}

/** Opens an app's page in Pulse's own store (Punk Store) when it is there, else F-Droid's web page. */
private fun openStore(ctx: Context, pkg: String) {
    val i = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("market://details?id=$pkg")).setPackage(ctx.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (runCatching { ctx.startActivity(i); true }.getOrDefault(false)) return
    val url = if (pkg == "com.google.android.gms") "https://microg.org/download.html" else "https://f-droid.org/packages/$pkg/"
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
