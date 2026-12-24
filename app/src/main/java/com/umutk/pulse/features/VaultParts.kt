package com.umutk.pulse.features

import android.os.Build
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.annotation.RequiresApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.PIcon
import com.umutk.pulse.PProgress
import com.umutk.pulse.R
import com.umutk.pulse.Shell
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.extras.ucuzbul.PkIcon
import com.umutk.pulse.extras.ucuzbul.PkRow
import com.umutk.pulse.tr
import java.security.SecureRandom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The one-time code of a vault entry: its key is an otpauth:// address or the bare Base32 text. */
internal object VaultTotp {
    fun account(s: String): Acct? = if (s.startsWith("otpauth://", true)) parseOtpauth(s) else s.filterNot { it.isWhitespace() || it == '=' || it == '-' }.uppercase().takeIf { it.length >= 8 }?.let { Acct("", "", it, 6, 30, "SHA1") }
    fun code(s: String, now: Long): String? = runCatching { account(s)?.let { a -> Totp.code(Totp.base32Decode(a.secret), now, a.digits, a.period, a.algo) } }.getOrNull()
}

internal fun strongPassword(): String {
    val sets = listOf("abcdefghijkmnpqrstuvwxyz", "ABCDEFGHJKLMNPQRSTUVWXYZ", "23456789", "!@#%*-_+?")
    val r = SecureRandom(); val all = sets.joinToString("")
    val out = (sets.map { it[r.nextInt(it.length)] } + List(14) { all[r.nextInt(all.length)] }).toMutableList()
    for (i in out.indices.reversed()) { val j = r.nextInt(i + 1); val t = out[i]; out[i] = out[j]; out[j] = t }
    return out.joinToString("")
}

@Composable
internal fun LiveCode(key: String) {
    val ctx = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(500) } }
    val a = remember(key) { VaultTotp.account(key) } ?: return
    val code = VaultTotp.code(key, now / 1000) ?: return
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth().clickable { vaultCopy(ctx, code) }, verticalAlignment = Alignment.CenterVertically) {
            Text(code.chunked(3).joinToString(" "), color = T.text, fontSize = 26.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
            PIcon("copy", T.accent, 22.dp, Modifier.padding(8.dp))
        }
        PProgress(1f - (now % (a.period * 1000L)) / (a.period * 1000f), Modifier.fillMaxWidth())
    }
}

/** Pulse beside the phone's other password managers: Android's own list, one tap with root. */
@RequiresApi(34)
@Composable
internal fun ProviderRows(rev: Int, changed: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var on by remember { mutableStateOf(PasskeyService.on(ctx)) }
    LaunchedEffect(rev) { on = PasskeyService.on(ctx) }
    PkRow("key", tr("Passwords and passkeys", "Şifreler ve passkey"), if (on) tr("On, beside your other managers", "Açık, diğer yöneticilerle birlikte") else tr("Off", "Kapalı")) {
        if (!on && Shell.root == true) scope.launch { withContext(Dispatchers.IO) { addBeside(ctx) }; delay(400); on = PasskeyService.on(ctx); if (!on) providerSettings(ctx); changed() }
        else providerSettings(ctx)
    }
    val trusted = remember(rev) { Trust.all(ctx) }
    trusted.forEach { p -> PkRow("globe", p, tr("Trusted browser", "Güvenilen tarayıcı")) { Trust.drop(ctx, p); changed() } }
}

@RequiresApi(34)
internal fun providerSettings(ctx: Context) {
    val i = Intent(Settings.ACTION_CREDENTIAL_PROVIDER, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { ctx.startActivity(i) }.onFailure { runCatching { ctx.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
}

/** The list of the phone's password services is a setting of the system: Pulse is written behind the ones that are there, and none of them is taken out. */
private fun addBeside(ctx: Context) {
    val me = ComponentName(ctx, PasskeyService.NAME).flattenToString()
    val user = android.os.Process.myUserHandle().hashCode()
    val now = Shell.runRoot("settings --user $user get secure credential_service").trim().takeIf { it.isNotEmpty() && it != "null" && !it.contains(' ') }.orEmpty()
    if (now.split(':').any { ComponentName.unflattenFromString(it)?.packageName == ctx.packageName }) return
    val next = (now.split(':').filter { it.isNotEmpty() } + me).joinToString(":")
    Shell.runRoot("settings --user $user put secure credential_service '$next'")
    // no service was chosen as the first one: with none there the phone may not ask at all
    if (Shell.runRoot("settings --user $user get secure credential_service_primary").trim().let { it.isEmpty() || it == "null" }) Shell.runRoot("settings --user $user put secure credential_service_primary '$me'")
}

/** Where passwords can come from: the source's own page opens for the export, the file is picked after that. */
@Composable
internal fun SourcesDialog(close: () -> Unit, file: () -> Unit) {
    val ctx = LocalContext.current
    fun open(vararg i: Intent) { for (x in i) if (runCatching { ctx.startActivity(x.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return }
    fun app(p: String): Intent? = ctx.packageManager.getLaunchIntentForPackage(p)
    fun web(u: String) = Intent(Intent.ACTION_VIEW, Uri.parse(u))
    WinAlert(close, title = { Text(tr("Import passwords", "Şifreleri içe aktar"), color = T.text) }, text = {
        Column(Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
            PkRow("folder", tr("Choose the file", "Dosyayı seç"), ".spass · .csv · .json · otpauth") { file() }
            PkRow("lock", "Samsung Pass", tr("Export", "Dışa aktar")) { open(*listOfNotNull(app("com.samsung.android.samsungpass"), app("com.samsung.android.samsungpassautofill"), Intent("com.samsung.android.settings.biometrics.SAMSUNG_PASS"), Intent(Settings.ACTION_SECURITY_SETTINGS)).toTypedArray()) }
            PkRow("globe", "Google · Chrome", tr("Export", "Dışa aktar")) { open(web("https://passwords.google.com/options")) }
            listOf("Firefox" to "org.mozilla.firefox", "Microsoft Edge" to "com.microsoft.emmx", "Brave" to "com.brave.browser", "Opera" to "com.opera.browser", "Vivaldi" to "com.vivaldi.browser", "Samsung Internet" to "com.sec.android.app.sbrowser",
                "Bitwarden" to "com.x8bit.bitwarden", "1Password" to "com.onepassword.android", "LastPass" to "com.lastpass.lpandroid", "Dashlane" to "com.dashlane", "Proton Pass" to "proton.android.pass", "NordPass" to "com.nordpass.android.app.password.manager")
                .forEach { (n, p) -> app(p)?.let { i -> PkRow("apps", n, tr("Export", "Dışa aktar")) { open(i) } } }
        }
    }, confirmButton = { PButton(tr("Close", "Kapat"), onClick = close) }, iconKey = "upload")
}

/** A site's "set up in your authenticator app" link (otpauth://): the account goes to the Authenticator after a yes. */
class OtpLinkActivity : androidx.activity.ComponentActivity() {
    override fun onCreate(b: android.os.Bundle?) {
        super.onCreate(b)
        val a = intent?.dataString?.let { runCatching { parseOtpauth(it) }.getOrNull() }?.takeIf { runCatching { Totp.base32Decode(it.secret).isNotEmpty() }.getOrDefault(false) }
        if (a == null) { finish(); return }
        com.umutk.pulse.Cfg.load(this); com.umutk.pulse.Opt.load(this)
        val look = com.umutk.pulse.ExtraToolLook.get(this)
        setContent { com.umutk.pulse.LookHost(lookId = look) {
            WinAlert({ finish() }, title = { Text(a.issuer.ifBlank { "Authenticator" }, color = T.text) }, text = { Text(a.name, color = T.sub, fontSize = 14.sp) },
                confirmButton = { PButton(tr("Add", "Ekle")) {
                    val all = AuthStore.load(this@OtpLinkActivity)
                    if (all.none { it.secret == a.secret }) AuthStore.save(this@OtpLinkActivity, all + a)
                    finish()
                } }, dismissButton = { PButton(tr("Cancel", "Vazgeç")) { finish() } }, iconKey = "tool_authenticator")
        } }
    }
    override fun onStop() { super.onStop(); com.umutk.pulse.AppLookGuard.leave(this) }
}

/** The passkeys of the vault in a part of their own: what is there, a new one, and the site one belongs to. */
@RequiresApi(34)
@Composable
internal fun PasskeyPart(all: List<VItem>, open: (VItem) -> Unit) {
    val ctx = LocalContext.current
    var adding by remember { mutableStateOf(false) }
    com.umutk.pulse.PCard {
        Row(Modifier.fillMaxWidth().clickable { adding = true }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            PkIcon(R.drawable.vault_ic_key, T.accent, 22.dp)
            Text("Passkeys · ${all.size}", color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
            PIcon("add", T.accent, 22.dp)
        }
        // none yet: why is said right here, not only behind the "+"
        if (all.isEmpty()) {
            Text(tr("None yet. A passkey is made by a site, in its security settings; the \"+\" opens them.", "Henüz yok. Passkey'i site kendi güvenlik ayarlarında oluşturur; \"+\" oraları açar."), color = T.sub, fontSize = 12.sp)
            PasskeyState()
        }
        all.sortedBy { it.name.lowercase() }.forEach { v ->
            Row(Modifier.fillMaxWidth().clickable { open(v) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                VaultIcon(v) { PkIcon(R.drawable.vault_ic_key, T.sub, 22.dp) }
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(v.name.ifBlank { v.fields["rpId"].orEmpty() }, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    val sub = listOf(v.user, v.fields["rpId"].orEmpty()).filter { it.isNotBlank() }.distinct().joinToString(" · ")
                    if (sub.isNotEmpty()) Text(sub, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
            }
        }
    }
    if (adding) AddPasskey { adding = false }
}

/** Whether the phone's sheet has Pulse, and what happened the last time it asked (a touch copies the steps). */
@RequiresApi(34)
@Composable
private fun PasskeyState() {
    val ctx = LocalContext.current
    if (!PasskeyService.on(ctx)) PkRow("key", "Pulse", tr("Off in the phone's settings", "Telefon ayarlarında kapalı")) { providerSettings(ctx) }
    // why nothing appeared: the steps of the last tries, to copy
    PkRow("notes", tr("Last tries", "Son denemeler"), PasskeyLog.read(ctx).lines().last().ifBlank { tr("The phone has not asked Pulse yet", "Telefon Pulse'a henüz hiç sormadı") }) {
        ctx.getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(android.content.ClipData.newPlainText("passkey", "Android ${Build.VERSION.SDK_INT}, ${Build.MODEL}, on=${PasskeyService.on(ctx)}\n" + PasskeyLog.read(ctx)))
        android.widget.Toast.makeText(ctx, tr("Copied", "Kopyalandı"), android.widget.Toast.LENGTH_SHORT).show()
    }
}

/** Only a site can make a passkey: the page where it does so opens in the browser, and Pulse is in the phone's sheet there. */
@RequiresApi(34)
@Composable
private fun AddPasskey(close: () -> Unit) {
    val ctx = LocalContext.current
    var addr by remember { mutableStateOf("") }
    fun go(u: String) { openSite(ctx, u); close() }
    WinAlert(close, title = { Text(tr("New passkey", "Yeni passkey"), color = T.text) }, text = {
        Column(Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
            PasskeyState()
            com.umutk.pulse.extras.ucuzbul.PkField(addr, { addr = it }, tr("Site address", "Site adresi"), Modifier.fillMaxWidth(), androidx.compose.ui.text.input.KeyboardType.Uri) { if (addr.isNotBlank()) go(addr) }
            listOf("Google" to "https://myaccount.google.com/signinoptions/passkeys", "Microsoft" to "https://account.live.com/proofs/manage/additional", "GitHub" to "https://github.com/settings/security",
                "PayPal" to "https://www.paypal.com/myaccount/security/", "LinkedIn" to "https://www.linkedin.com/mypreferences/d/passkeys", "Facebook" to "https://accountscenter.facebook.com/password_and_security",
                "Nintendo" to "https://accounts.nintendo.com/security", "Adobe" to "https://account.adobe.com/security", tr("Try it out", "Deneme") + " · webauthn.io" to "https://webauthn.io/")
                .forEach { (n, u) -> PkRow("globe", n) { go(u) } }
        }
    }, confirmButton = { PButton(if (addr.isBlank()) tr("Close", "Kapat") else tr("Open", "Aç")) { if (addr.isBlank()) close() else go(addr) } }, iconKey = "key")
}

internal fun openSite(ctx: Context, address: String) {
    val u = address.trim().let { if (it.contains("://")) it else "https://$it" }
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
