package com.umutk.pulse.extras.punk

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipFile

/** An offline look inside an APK (an installed app or a file): trackers, ABIs, permissions and the signer's SHA-256; and a VirusTotal lookup by the file's hash. */
internal object ApkInspector {
    class Report(val label: String, val pkg: String, val version: String, val trackers: List<String>, val abis: List<String>, val perms: List<String>, val signers: List<String>, val sha256: String, val size: Long, val target: Int)

    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
    fun sha256(f: File): String = MessageDigest.getInstance("SHA-256").let { md -> f.inputStream().use { i -> val buf = ByteArray(1 shl 16); while (true) { val n = i.read(buf); if (n < 0) break; md.update(buf, 0, n) } }; hex(md.digest()) }

    private fun abisOf(files: List<File>): List<String> {
        val out = sortedSetOf<String>()
        files.filter { it.isFile }.forEach { f -> runCatching { ZipFile(f).use { z -> z.entries().asSequence().forEach { e -> if (e.name.startsWith("lib/")) e.name.split('/').getOrNull(1)?.let(out::add) } } } }
        return out.toList()
    }

    @Suppress("DEPRECATION")
    private fun build(c: Context, pi: android.content.pm.PackageInfo, files: List<File>): Report {
        val ai = pi.applicationInfo
        val pm = c.packageManager
        val label = runCatching { ai?.let { pm.getApplicationLabel(it).toString() } }.getOrNull() ?: pi.packageName
        val signers = (pi.signingInfo?.let { if (it.hasMultipleSigners()) it.apkContentsSigners else it.signingCertificateHistory } ?: pi.signatures).orEmpty()
            .map { hex(MessageDigest.getInstance("SHA-256").digest(it.toByteArray())) }.distinct()
        return Report(label, pi.packageName, (pi.versionName ?: "") + " (" + pi.longVersionCode + ")", runCatching { Privacy.scan(files) }.getOrDefault(emptyList()), abisOf(files),
            pi.requestedPermissions.orEmpty().map { it.substringAfterLast('.') }, signers, files.firstOrNull()?.let { sha256(it) }.orEmpty(), files.sumOf { it.length() }, ai?.targetSdkVersion ?: 0)
    }

    suspend fun ofInstalled(c: Context, pkg: String): Report? = withContext(Dispatchers.IO) {
        val flags = PackageManager.GET_PERMISSIONS or (if (android.os.Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES)
        val pi = runCatching { c.packageManager.getPackageInfo(pkg, flags) }.getOrNull() ?: return@withContext null
        val ai = pi.applicationInfo ?: return@withContext null
        build(c, pi, listOfNotNull(ai.sourceDir?.let(::File)) + ai.splitSourceDirs.orEmpty().map(::File))
    }

    suspend fun ofFile(c: Context, uri: Uri): Report? = withContext(Dispatchers.IO) {
        val tmp = File(c.cacheDir, "inspect.apk")
        runCatching { c.contentResolver.openInputStream(uri)?.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } } }.getOrNull() ?: return@withContext null
        val flags = PackageManager.GET_PERMISSIONS or (if (android.os.Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES)
        val pi = runCatching { c.packageManager.getPackageArchiveInfo(tmp.path, flags) }.getOrNull() ?: return@withContext null
        pi.applicationInfo?.let { it.sourceDir = tmp.path; it.publicSourceDir = tmp.path }
        build(c, pi, listOf(tmp))
    }

    // ---- VirusTotal (the key is the user's own, kept in the store's settings; only the file's hash is sent) ----
    fun vtKey(c: Context) = c.getSharedPreferences("punk", Context.MODE_PRIVATE).getString("vtKey", "").orEmpty()
    fun setVtKey(c: Context, k: String) = c.getSharedPreferences("punk", Context.MODE_PRIVATE).edit().putString("vtKey", k.trim()).apply()

    /** "12/70 flagged" style answer, or a short reason. */
    suspend fun virusTotal(c: Context, sha: String): String = withContext(Dispatchers.IO) {
        val key = vtKey(c)
        if (key.isBlank()) return@withContext t("VirusTotal anahtarı yok (aşağıya yaz)", "No VirusTotal key (enter it below)")
        runCatching {
            val con = URL("https://www.virustotal.com/api/v3/files/$sha").openConnection() as HttpURLConnection
            con.setRequestProperty("x-apikey", key); con.connectTimeout = 15000; con.readTimeout = 20000
            when (con.responseCode) {
                200 -> {
                    val body = con.inputStream.bufferedReader().readText()
                    fun n(k: String) = Regex("\"$k\"\\s*:\\s*(\\d+)").find(body)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                    val bad = n("malicious"); val sus = n("suspicious"); val total = bad + sus + n("harmless") + n("undetected")
                    t("VirusTotal: $bad zararlı, $sus şüpheli / $total motor", "VirusTotal: $bad malicious, $sus suspicious / $total engines")
                }
                404 -> t("VirusTotal bu dosyayı hiç görmemiş", "VirusTotal has never seen this file")
                401, 403 -> t("VirusTotal anahtarı geçersiz", "The VirusTotal key is not valid")
                429 -> t("VirusTotal sınırına takıldı, biraz sonra dene", "VirusTotal rate limit, try again in a minute")
                else -> "VirusTotal: HTTP ${con.responseCode}"
            }
        }.getOrElse { t("VirusTotal'a ulaşılamadı", "Could not reach VirusTotal") }
    }
}

@Composable
internal fun InspectorPage() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf("") }
    var rep by remember { mutableStateOf<ApkInspector.Report?>(null) }
    var vt by remember { mutableStateOf("") }
    var key by remember { mutableStateOf(ApkInspector.vtKey(ctx)) }
    var busy by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u -> if (u != null) scope.launch { busy = true; vt = ""; rep = ApkInspector.ofFile(ctx, u); busy = false } }
    val apps by produceState(emptyList<Pair<String, String>>()) {
        value = withContext(Dispatchers.IO) {
            val pm = ctx.packageManager
            pm.getInstalledApplications(0).filter { it.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM == 0 }.map { it.packageName to pm.getApplicationLabel(it).toString() }.sortedBy { it.second.lowercase() }
        }
    }
    val r = rep
    if (r != null) {
        LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                TextButton({ rep = null }) { Text(t("← Liste", "← List")) }
                Text(r.label, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("${r.pkg}  ${r.version}", color = Steam.dim, fontSize = 12.sp)
                Text("target SDK ${r.target} · ${"%.1f".format(r.size / 1048576.0)} MB", color = Steam.dim, fontSize = 12.sp)
            }
            item { Section(t("İzleyiciler", "Trackers") + " (${r.trackers.size})"); Text(if (r.trackers.isEmpty()) t("Yok", "None") else r.trackers.joinToString(", "), color = Color.White, fontSize = 13.sp) }
            item { Section("ABI"); Text(if (r.abis.isEmpty()) t("Yerel kod yok", "No native code") else r.abis.joinToString(", "), color = Color.White, fontSize = 13.sp) }
            item { Section(t("İmzalayan SHA-256", "Signer SHA-256")); SelectionContainer { Column { r.signers.forEach { Text(it, color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace) } } } }
            item { Section(t("Dosya SHA-256", "File SHA-256")); SelectionContainer { Text(r.sha256, color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace) } }
            item { Section(t("İzinler", "Permissions") + " (${r.perms.size})"); Text(r.perms.joinToString("\n"), color = Color.White, fontSize = 12.sp, fontFamily = FontFamily.Monospace) }
            item {
                Section("VirusTotal")
                Text(vt.ifBlank { "—" }, color = Color.White, fontSize = 13.sp)
                Row {
                    TextButton({ scope.launch { vt = t("Soruluyor…", "Asking…"); vt = ApkInspector.virusTotal(ctx, r.sha256) } }) { Text(t("Kontrol et", "Check")) }
                    TextButton({ runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse("https://www.virustotal.com/gui/file/${r.sha256}")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }) { Text(t("Sayfayı aç", "Open page")) }
                }
                OutlinedTextField(key, { key = it; ApkInspector.setVtKey(ctx, it) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(t("VirusTotal API anahtarı", "VirusTotal API key")) })
            }
        }
        return
    }
    Column {
        Row(Modifier.padding(12.dp)) {
            OutlinedTextField(q, { q = it }, Modifier.weight(1f), singleLine = true, placeholder = { Text(t("Uygulama ara", "Search apps")) })
            TextButton({ pick.launch("application/vnd.android.package-archive") }) { Text(t("APK seç", "Pick APK")) }
        }
        if (busy) Text(t("İnceleniyor…", "Inspecting…"), Modifier.padding(16.dp), color = Steam.dim)
        LazyColumn {
            items(apps.filter { q.isBlank() || it.second.contains(q, true) || it.first.contains(q, true) }, key = { it.first }) { (pkg, name) ->
                Column(Modifier.fillMaxWidth().clickable { scope.launch { busy = true; vt = ""; rep = ApkInspector.ofInstalled(ctx, pkg); busy = false } }.padding(16.dp, 8.dp)) {
                    Text(name, color = Color.White); Text(pkg, color = Steam.dim, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable private fun Section(s: String) = Text(s.uppercase(), color = Steam.btn, fontSize = 12.sp, letterSpacing = 1.sp, modifier = Modifier.padding(top = 8.dp))
