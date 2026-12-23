package com.umutk.pulse.features

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CreatePasswordRequest
import androidx.credentials.CreatePasswordResponse
import androidx.credentials.CreatePublicKeyCredentialRequest
import androidx.credentials.CreatePublicKeyCredentialResponse
import androidx.credentials.GetCredentialResponse
import androidx.credentials.GetPublicKeyCredentialOption
import androidx.credentials.PasswordCredential
import androidx.credentials.PublicKeyCredential
import androidx.credentials.exceptions.CreateCredentialCancellationException
import androidx.credentials.exceptions.CreateCredentialUnknownException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.domerrors.InvalidStateError
import androidx.credentials.exceptions.publickeycredential.CreatePublicKeyCredentialDomException
import androidx.credentials.provider.CallingAppInfo
import androidx.credentials.provider.PendingIntentHandler
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PProgress
import com.umutk.pulse.R
import com.umutk.pulse.T
import com.umutk.pulse.extras.ucuzbul.PkField
import com.umutk.pulse.extras.ucuzbul.PkIcon
import com.umutk.pulse.tr

/** What stands between a chosen passkey and its answer: a browser Pulse does not know, the phone's lock (finger, face, PIN), or the security key. */
@RequiresApi(34)
class PasskeyActivity : ComponentActivity() {
    private val creating get() = intent.getStringExtra("do") == "create" || intent.getStringExtra("do") == "password"
    private val hard get() = intent.getStringExtra("hard") == "1"

    private var json = ""
    private var hash: ByteArray? = null
    private var caller: CallingAppInfo? = null
    private var origin = ""
    private var appPkg: String? = null

    /** "" nothing to show, "trust" the unknown browser, "key" the security key, "pick" the accounts on it, "say" a message. */
    private var page by mutableStateOf("")
    private var say by mutableStateOf("")
    private var needPin by mutableStateOf(false)
    private var busy by mutableStateOf(false)
    private var accounts by mutableStateOf<List<Pair<String, String>>>(emptyList())
    private var key: SecurityKey? = null

    /** The phone's own PIN page, for when the fingerprint window cannot be shown. */
    private var afterPin: (() -> Unit)? = null
    private val pinPage = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { r ->
        val go = afterPin; afterPin = null
        if (r.resultCode == RESULT_OK && go != null) go() else cancel()
    }
    private var failed: Intent? by mutableStateOf(null)
    private var pinAgain: (() -> Unit)? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        com.umutk.pulse.Cfg.load(this); com.umutk.pulse.Opt.load(this)
        val look = com.umutk.pulse.ExtraToolLook.get(this)
        setContent { com.umutk.pulse.LookHost(lookId = look) { Sheet() } }
        PasskeyLog.add(this, "window: ${intent.getStringExtra("do")}")
        runCatching { begin() }.onFailure { PasskeyLog.add(this, "error: $it"); fail(it.message) }
    }

    private fun begin() {
        when (intent.getStringExtra("do")) {
            "password" -> {
                val r = PendingIntentHandler.retrieveProviderCreateCredentialRequest(intent) ?: return fail(null)
                val q = r.callingRequest as? CreatePasswordRequest ?: return fail(null)
                val a = r.callingAppInfo
                val page = Trust.origin(this, a)
                val label = page?.let { VaultStore.hostOf(it) } ?: runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(a.packageName, 0)).toString() }.getOrDefault(a.packageName)
                VaultStore.remember(this, label, page ?: "androidapp://${a.packageName}", q.id, q.password)
                done(Intent().also { PendingIntentHandler.setCreateCredentialResponse(it, CreatePasswordResponse()) })
            }
            "password-get" -> lock { val v = item() ?: return@lock fail(null); done(Intent().also { PendingIntentHandler.setGetCredentialResponse(it, GetCredentialResponse(PasswordCredential(v.user, v.pass))) }) }
            "create" -> {
                val r = PendingIntentHandler.retrieveProviderCreateCredentialRequest(intent) ?: return fail(null)
                val q = r.callingRequest as? CreatePublicKeyCredentialRequest ?: return fail(null)
                json = q.requestJson; hash = q.clientDataHash; caller = r.callingAppInfo
                who()
            }
            else -> {
                val r = PendingIntentHandler.retrieveProviderGetCredentialRequest(intent) ?: return fail(null)
                val o = r.credentialOptions.firstNotNullOfOrNull { it as? GetPublicKeyCredentialOption } ?: return fail(null)
                json = o.requestJson; hash = o.clientDataHash; caller = r.callingAppInfo
                who()
            }
        }
    }

    private fun item() = VaultStore.all(this).firstOrNull { it.id == intent.getStringExtra("item") }

    /** Who asks: a browser for a page (only a known or trusted one, and only for that page's own site), or an app for itself. */
    private fun who() {
        val a = caller ?: return fail(null)
        if (a.isOriginPopulated()) {
            val page = Trust.origin(this, a)
            if (page == null) { this.page = "trust"; return }
            json = Passkeys.withRp(json, android.net.Uri.parse(page).host.orEmpty())
            if (!Passkeys.belongs(VaultStore.hostOf(page) ?: "", Passkeys.rpOf(json)) && !Passkeys.belongs(android.net.Uri.parse(page).host, Passkeys.rpOf(json))) return fail(tr("The page and the site of the passkey differ", "Sayfa ile passkey'in sitesi farklı"))
            origin = page
        } else { origin = Trust.appOrigin(a); hash = null; appPkg = a.packageName }
        next()
    }

    private fun next() {
        PasskeyLog.add(this, "asked by ${caller?.packageName} for ${Passkeys.rpOf(json)}")
        if (hard) { page = "key"; key = SecurityKey(this).also { it.start() }; return }
        if (creating) {
            if (Passkeys.known(VaultStore.all(this), json)) return done(Intent().also { PendingIntentHandler.setCreateCredentialException(it, CreatePublicKeyCredentialDomException(InvalidStateError(), "already here")) })
            lock {
                val (v, answer) = Passkeys.create(json, origin, appPkg, hash)
                VaultStore.upsert(this, v)
                done(Intent().also { PendingIntentHandler.setCreateCredentialResponse(it, CreatePublicKeyCredentialResponse(answer)) })
            }
        } else lock {
            val v = item() ?: return@lock fail(null)
            signedIn(Passkeys.sign(v, json, origin, appPkg, hash))
        }
    }

    private fun signedIn(answer: String) = done(Intent().also { PendingIntentHandler.setGetCredentialResponse(it, GetCredentialResponse(PublicKeyCredential(answer))) })

    /** A passkey says "the person was checked": without a screen lock that would not be true, so nothing is signed then. */
    private fun lock(then: () -> Unit) {
        if (getSystemService(android.app.KeyguardManager::class.java)?.isDeviceSecure != true) { say = tr("A screen lock has to be set first", "Önce bir ekran kilidi ayarlanmalı"); page = "say"; return }
        // never an empty window: it stays with a button for the lock when the phone's question does not come up
        page = "wait"
        var ran = false
        val go = { if (!ran) { ran = true; PasskeyLog.add(this, "lock passed"); runCatching(then).onSuccess { PasskeyLog.add(this, "done") }.onFailure { PasskeyLog.add(this, "error: $it"); fail(it.message) } }; Unit }
        pinAgain = {
            @Suppress("DEPRECATION")
            val i = getSystemService(android.app.KeyguardManager::class.java)?.createConfirmDeviceCredentialIntent("Pulse", null)
            if (i != null) { afterPin = go; runCatching { pinPage.launch(i) }.onFailure { afterPin = null; fail(it.message) } }
        }
        askSystemLock(this, go, { cancel() }, "Pulse") { code ->
            PasskeyLog.add(this, "lock answered $code")
            if (code == android.hardware.biometrics.BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED) return@askSystemLock cancel()
            @Suppress("DEPRECATION")
            val i = getSystemService(android.app.KeyguardManager::class.java)?.createConfirmDeviceCredentialIntent("Pulse", null) ?: return@askSystemLock fail(tr("The screen lock did not answer", "Ekran kilidi yanıt vermedi") + " ($code)")
            afterPin = go
            runCatching { pinPage.launch(i) }.onFailure { afterPin = null; fail(it.message) }
        }
    }

    private fun done(i: Intent) { setResult(RESULT_OK, i); finish() }
    private fun cancel() = done(Intent().also {
        PasskeyLog.add(this, "cancelled")
        if (creating) PendingIntentHandler.setCreateCredentialException(it, CreateCredentialCancellationException()) else PendingIntentHandler.setGetCredentialException(it, GetCredentialCancellationException())
    })
    /** What went wrong is said before the window goes: it closed without a word, and nobody knew why no passkey was made. */
    private fun fail(why: String?) {
        PasskeyLog.add(this, "failed: ${why ?: "request unreadable"}")
        failed = Intent().also {
            if (creating) PendingIntentHandler.setCreateCredentialException(it, CreateCredentialUnknownException(why)) else PendingIntentHandler.setGetCredentialException(it, GetCredentialUnknownException(why))
        }
        say = why?.takeIf { it.isNotBlank() } ?: tr("The request could not be read", "İstek okunamadı")
        page = "say"
    }

    override fun onPause() { super.onPause(); key?.pause() }
    override fun onResume() { super.onResume(); if (page == "key") key?.start() }
    override fun onStop() { super.onStop(); com.umutk.pulse.AppLookGuard.leave(this) }
    override fun onDestroy() { key?.stop(); super.onDestroy() }

    // ---------------------------------------------------------------- the security key

    private var pin = ""

    /** Called by [SecurityKey] for every key that touches the phone or is plugged in, on a thread of its own. */
    internal fun touched(k: SecurityKey.Session) {
        if (busy || (needPin && pin.isEmpty())) return
        runOnUiThread { busy = true; say = "" }
        val secret = pin.takeIf { it.isNotEmpty() }
        val out = runCatching {
            if (creating) listOf(k.create(json, origin, appPkg, hash, secret)) else k.signIn(json, origin, appPkg, hash, secret)
        }
        runOnUiThread {
            busy = false
            out.onSuccess { l ->
                when {
                    creating -> done(Intent().also { PendingIntentHandler.setCreateCredentialResponse(it, CreatePublicKeyCredentialResponse(l.first().second)) })
                    l.size == 1 -> signedIn(l.first().second)
                    l.isEmpty() -> say = tr("This key has no passkey for the site", "Bu anahtarda siteye ait passkey yok")
                    else -> { accounts = l; page = "pick" }
                }
            }.onFailure { e ->
                pin = ""
                when (val w = SecurityKey.why(e)) {
                    "pin" -> { needPin = true; say = "" }
                    else -> { say = w; if (w.contains("PIN")) needPin = true }
                }
            }
        }
    }

    @Composable
    private fun Sheet() {
        if (page.isEmpty()) return
        BackHandler { failed?.let { done(it) } ?: cancel() }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .45f)).clickable(enabled = false) {}.navigationBarsPadding().imePadding().padding(16.dp), contentAlignment = Alignment.BottomCenter) {
            PCard(Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(6.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    PkIcon(when (page) { "key", "pick" -> R.drawable.vault_ic_usb; else -> R.drawable.tcmini_ic_shield }, Look.accent.copy(alpha = 1f), 40.dp)
                    when (page) {
                        "trust" -> {
                            val pkg = caller?.packageName.orEmpty()
                            Head(remember(pkg) { runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg) })
                            Text(tr("It asks for the passkey of a web page, as a browser. Say yes only if this is your browser.", "Tarayıcı olarak bir web sayfasının passkey'ini istiyor. Yalnızca kendi tarayıcınsa izin ver."), color = T.sub, fontSize = 13.sp, textAlign = TextAlign.Center)
                            Buttons(tr("Trust it", "Güven")) { caller?.let { Trust.allow(this@PasskeyActivity, it) }; page = ""; runCatching { who() }.onFailure { fail(it.message) } }
                        }
                        "key" -> {
                            Head(Passkeys.rpOf(json))
                            if (busy) PProgress(null, Modifier.fillMaxWidth())
                            else if (needPin) {
                                var p by remember { mutableStateOf("") }
                                PkField(p, { p = it }, tr("PIN of the key", "Anahtarın PIN'i"), Modifier.fillMaxWidth(), KeyboardType.Password, password = true, ime = ImeAction.Go) { pin = p; needPin = false; key?.again() }
                                Buttons(tr("Continue", "Devam")) { pin = p; needPin = false; key?.again() }
                            } else Text(tr("Hold the key to the back of the phone, or plug it in and touch it", "Anahtarı telefonun arkasına dokundur ya da takıp üstüne dokun"), color = T.sub, fontSize = 13.sp, textAlign = TextAlign.Center)
                            if (say.isNotEmpty()) Text(say, color = com.umutk.pulse.extras.ucuzbul.pkBad, fontSize = 13.sp, textAlign = TextAlign.Center)
                            if (!needPin) PButton(tr("Cancel", "Vazgeç"), Modifier.fillMaxWidth()) { cancel() }
                        }
                        "pick" -> {
                            Head(Passkeys.rpOf(json))
                            accounts.forEach { (n, a) -> PButton(n.ifBlank { tr("Account", "Hesap") }, Modifier.fillMaxWidth()) { signedIn(a) } }
                            PButton(tr("Cancel", "Vazgeç"), Modifier.fillMaxWidth()) { cancel() }
                        }
                        "wait" -> {
                            Head(Passkeys.rpOf(json).ifBlank { "Pulse" })
                            Buttons(tr("Screen lock", "Ekran kilidi")) { pinAgain?.invoke() }
                        }
                        else -> {
                            Head(say)
                            val f = failed
                            if (f != null) PButton(tr("Close", "Kapat"), Modifier.fillMaxWidth()) { done(f) }
                            else Buttons(tr("Settings", "Ayarlar")) { runCatching { startActivity(Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS)) }; cancel() }
                        }
                    }
                }
            }
        }
    }

    @Composable private fun Head(t: String) = Text(t, color = T.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)

    @Composable private fun Buttons(yes: String, run: () -> Unit) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PButton(tr("Cancel", "Vazgeç"), Modifier.weight(1f)) { cancel() }
        PButton(yes, Modifier.weight(1f)) { run() }
    }
}
