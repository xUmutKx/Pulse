package com.umutk.pulse.features

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PIcon
import com.umutk.pulse.PProgress
import com.umutk.pulse.Shell
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Google sign-in on a phone with no Play services: microG's own build under Google's package name, from microG's F-Droid repository. The builds under another name
 * (ReVanced GmsCore ...) only serve the apps made for them; every other app looks for com.google.android.gms.
 */
internal object MicroG {
    private const val REPO = "https://microg.org/fdroid/repo/"
    private const val STORE = "com.android.vending"
    /** The certificate microG signs its builds with (SHA-256): nothing else is installed under Google's name. */
    private const val SIGNER = "f0fd6c5b410f25cb25c3b53346c8972fae30f8ee7411df910480ad6b2d60db83"
    private const val GOOGLE_SHA1 = "38918a453d07199354f8b19af05ec6562ced5788"

    class Build(val pkg: String, val apk: String, val size: Long, val sha256: String)

    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

    /** Play services sit in the phone's system, only removed or off for this person: microG cannot be put over them, they can come back. */
    fun inSystem(c: Context): Boolean = runCatching {
        @Suppress("DEPRECATION")
        val ai = c.packageManager.getApplicationInfo(PushNoGoogle.GMS, PackageManager.MATCH_UNINSTALLED_PACKAGES or PackageManager.MATCH_DISABLED_COMPONENTS)
        ai.flags and ApplicationInfo.FLAG_SYSTEM != 0
    }.getOrDefault(false) && !PushNoGoogle.microG(c)

    /** Play services (or microG in their place) are on: Google sign-in has someone to answer it. */
    fun ready(c: Context) = PushNoGoogle.installed(c, PushNoGoogle.GMS) && PushNoGoogle.enabled(c, PushNoGoogle.GMS)

    /** Apps check the signature of com.google.android.gms: true when this phone lets microG answer with Google's. */
    fun trusted(c: Context): Boolean = runCatching {
        @Suppress("DEPRECATION")
        val s = c.packageManager.getPackageInfo(PushNoGoogle.GMS, PackageManager.GET_SIGNATURES).signatures?.firstOrNull() ?: return false
        hex(MessageDigest.getInstance("SHA-1").digest(s.toByteArray())) == GOOGLE_SHA1
    }.getOrDefault(false)

    private fun builds(): Map<String, Build> {
        val h = URL(REPO + "index-v1.jar").openConnection() as HttpURLConnection
        h.connectTimeout = 15000; h.readTimeout = 30000
        val json = try {
            ZipInputStream(h.inputStream.buffered()).use { z -> generateSequence { z.nextEntry }.firstOrNull { it.name == "index-v1.json" }?.let { z.readBytes().toString(Charsets.UTF_8) } }
        } finally { h.disconnect() } ?: error("index")
        val p = JSONObject(json).getJSONObject("packages")
        return listOf(PushNoGoogle.GMS, STORE).mapNotNull { k ->
            val a = p.optJSONArray(k) ?: return@mapNotNull null
            val v = (0 until a.length()).map { a.getJSONObject(it) }.filter { it.optString("signer") == SIGNER }.maxByOrNull { it.optLong("versionCode") } ?: return@mapNotNull null
            k to Build(k, v.getString("apkName"), v.getLong("size"), v.getString("hash"))
        }.toMap()
    }

    private fun checked(c: Context, b: Build, f: File): Boolean {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { i -> val buf = ByteArray(1 shl 16); while (true) { val n = i.read(buf); if (n < 0) break; md.update(buf, 0, n) } }
        if (hex(md.digest()) != b.sha256) return false
        @Suppress("DEPRECATION")
        val i = c.packageManager.getPackageArchiveInfo(f.path, if (android.os.Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES) ?: return false
        @Suppress("DEPRECATION")
        val sig = (if (android.os.Build.VERSION.SDK_INT >= 28) i.signingInfo?.let { if (it.hasMultipleSigners()) it.apkContentsSigners else it.signingCertificateHistory } else i.signatures) ?: return false
        return i.packageName == b.pkg && sig.any { hex(MessageDigest.getInstance("SHA-256").digest(it.toByteArray())) == SIGNER }
    }

    /** Downloads and installs microG (and its small store part when there is no Play Store). Null when it went through (or Android's own window now asks), else what stopped it. */
    suspend fun install(c: Context, progress: (Float) -> Unit): String? = withContext(Dispatchers.IO) {
        if (inSystem(c)) return@withContext tr("Google's Play services are in the phone's system: bring them back instead", "Google'ın Play hizmetleri telefonun sisteminde: onları geri getir")
        val all = runCatching { builds() }.getOrElse { return@withContext tr("microG's page did not answer", "microG'nin sayfası yanıt vermedi") }
        val want = listOfNotNull(all[PushNoGoogle.GMS] ?: return@withContext tr("No microG build was found", "microG sürümü bulunamadı"), all[STORE]?.takeIf { !PushNoGoogle.installed(c, STORE) })
        val dir = File(c.externalCacheDir ?: c.cacheDir, "microg").apply { mkdirs() }
        val total = want.sumOf { it.size }.toFloat(); var before = 0L
        val files = want.map { b ->
            val f = File(dir, b.apk)
            if (f.length() != b.size) runCatching { Downloads.fetchFile(c, REPO + b.apk, f, b.size) { p -> progress((before + p.coerceIn(0f, 1f) * b.size) / total) } }
            before += b.size
            if (!f.isFile || !runCatching { checked(c, b, f) }.getOrDefault(false)) { f.delete(); return@withContext tr("The download is damaged or not microG's", "İndirme bozuk ya da microG'nin değil") }
            f
        }
        progress(1f)
        val root = Shell.root == true || Shell.detectRoot()
        if (root) {
            for (f in files) {
                val out = Shell.runRoot("cat '${f.path}' | pm install -r -d -S ${f.length()}")
                if (!out.contains("Success", true)) return@withContext out.trim().take(200).ifBlank { tr("The install failed", "Kurulum olmadı") }
            }
            val g = PushNoGoogle.GMS
            Shell.runRoot("cmd deviceidle whitelist +$g; cmd appops set $g RUN_ANY_IN_BACKGROUND allow; " +
                listOf("GET_ACCOUNTS", "READ_PHONE_STATE", "RECEIVE_SMS", "ACCESS_COARSE_LOCATION", "ACCESS_FINE_LOCATION", "POST_NOTIFICATIONS", "FAKE_PACKAGE_SIGNATURE").joinToString("; ") { "pm grant $g android.permission.$it >/dev/null 2>&1" })
            files.forEach { it.delete() }
        } else {
            // one after the other through Android's own question
            files.forEach { com.umutk.pulse.extras.punk.Installer.install(c, it) }
        }
        null
    }

    fun openSettings(c: Context) = runCatching { c.packageManager.getLaunchIntentForPackage(PushNoGoogle.GMS)?.let { c.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }

    /** The phone's "add an account" page, on Google's kind: microG answers it. */
    fun addAccount(c: Context) = runCatching {
        c.startActivity(Intent(android.provider.Settings.ACTION_ADD_ACCOUNT).putExtra(android.provider.Settings.EXTRA_ACCOUNT_TYPES, arrayOf("com.google")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** Google sign-in for the other apps: who answers it now, and the one button that sets it up when nobody does. */
@Composable
internal fun GoogleSignInRows(onChange: () -> Unit = {}) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var n by remember { mutableIntStateOf(0) }
    var ready by remember { mutableStateOf(true) }
    var micro by remember { mutableStateOf(false) }
    var trusted by remember { mutableStateOf(true) }
    var system by remember { mutableStateOf(false) }
    var part by remember { mutableFloatStateOf(-1f) }
    var note by remember { mutableStateOf("") }
    LaunchedEffect(n) {
        // the install window of Android answers later: looked at again for a while
        repeat(if (n == 0) 1 else 40) {
            withContext(Dispatchers.IO) { ready = MicroG.ready(ctx); micro = PushNoGoogle.microG(ctx); trusted = !micro || MicroG.trusted(ctx); system = !ready && MicroG.inSystem(ctx) }
            if (n > 0 && ready) { onChange(); return@LaunchedEffect }
            if (n > 0) delay(3000)
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PIcon("person", T.text, 20.dp)
            Text(tr("Google sign-in", "Google ile giriş"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
            Text(when { micro -> "microG"; ready -> "Google"; else -> tr("Off", "Kapalı") }, color = T.sub, fontSize = 13.sp)
        }
        if (part >= 0f) PProgress(part.takeIf { it in 0f..0.999f }, Modifier.fillMaxWidth())
        if (note.isNotEmpty()) Text(note, color = Look.accent, fontSize = 12.sp)
        if (micro && !trusted) {
            Text(tr("This phone's system does not let microG answer in Google's name yet: some apps will still refuse to sign in.", "Bu telefonun sistemi microG'nin Google adına yanıt vermesine henüz izin vermiyor: bazı uygulamalar girişi yine reddeder."), color = T.sub, fontSize = 12.sp)
            PButton(tr("System module (Magisk)", "Sistem modülü (Magisk)"), Modifier.fillMaxWidth(), compact = true) {
                runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/nift4/microg_installer_revived/releases")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
        }
        // switching the phone's own Google back on is asked first: it was one touch, and Google was back with its notices
        var askGoogle by remember { mutableStateOf(false) }
        fun setUp() {
            note = ""; part = 0f
            scope.launch {
                val err = if (system) withContext(Dispatchers.IO) { if (PushNoGoogle.restoreGoogle(ctx)) null else tr("Root is needed", "Root gerekli") } else MicroG.install(ctx) { part = it }
                part = -1f; note = err.orEmpty(); n++
            }
        }
        if (!ready && part < 0f) PButton(if (system) tr("Bring Google back", "Google'ı geri getir") else tr("Set up microG", "microG'yi kur"), Modifier.fillMaxWidth(), compact = true) {
            if (system) askGoogle = true else setUp()
        }
        if (askGoogle) WinAlert(
            onDismissRequest = { askGoogle = false },
            title = { Text(tr("Bring Google back?", "Google geri getirilsin mi?"), color = T.text) },
            text = { Text(tr("Google Play services, Services Framework and Play Store that are on the phone are switched on again. Google's notices start again.", "Telefonda duran Google Play Hizmetleri, Hizmet Çerçevesi ve Play Store yeniden açılır. Google bildirimleri yeniden gelir."), color = T.sub, fontSize = 13.sp) },
            confirmButton = { PButton(tr("Bring back", "Geri getir")) { askGoogle = false; setUp() } },
            dismissButton = { PButton(tr("Cancel", "Vazgeç")) { askGoogle = false } },
            warn = true,
        )
        var undo by remember(n) { mutableStateOf(PushNoGoogle.broughtBack(ctx)) }
        if (undo && part < 0f) PButton(tr("Put Google back as it was", "Google'ı eski haline döndür"), Modifier.fillMaxWidth(), compact = true) {
            scope.launch { val ok = withContext(Dispatchers.IO) { PushNoGoogle.takeBack(ctx) }; note = if (ok) "" else tr("Root is needed", "Root gerekli"); undo = !ok; n++ }
        }
        if (micro) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PButton(tr("Add account", "Hesap ekle"), Modifier.weight(1f), compact = true) { MicroG.addAccount(ctx) }
            PButton(tr("Settings", "Ayarlar"), Modifier.weight(1f), compact = true) { MicroG.openSettings(ctx) }
        }
    }
}
