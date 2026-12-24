package com.umutk.pulse.features

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.os.CancellationSignal
import android.os.OutcomeReceiver
import androidx.annotation.RequiresApi
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.CreateCredentialException
import androidx.credentials.exceptions.CreateCredentialUnknownException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.provider.Action
import androidx.credentials.provider.BeginCreateCredentialRequest
import androidx.credentials.provider.BeginCreateCredentialResponse
import androidx.credentials.provider.BeginCreatePasswordCredentialRequest
import androidx.credentials.provider.BeginCreatePublicKeyCredentialRequest
import androidx.credentials.provider.BeginGetCredentialRequest
import androidx.credentials.provider.BeginGetCredentialResponse
import androidx.credentials.provider.BeginGetPasswordOption
import androidx.credentials.provider.BeginGetPublicKeyCredentialOption
import androidx.credentials.provider.CallingAppInfo
import androidx.credentials.provider.CreateEntry
import androidx.credentials.provider.CredentialProviderService
import androidx.credentials.provider.PasswordCredentialEntry
import androidx.credentials.provider.ProviderClearCredentialStateRequest
import androidx.credentials.provider.PublicKeyCredentialEntry
import com.umutk.pulse.R
import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONObject

/** Which apps may speak for a web page: the known browsers (Google's public list) and the ones the person said yes to. */
@RequiresApi(34)
internal object Trust {
    private fun p(c: Context) = c.getSharedPreferences("passkey_trust", Context.MODE_PRIVATE)
    private var known: String? = null
    private fun list(c: Context): String = known ?: runCatching { c.assets.open("passkeys/browsers.json").bufferedReader().use { it.readText() } }.getOrDefault("{\"apps\":[]}").also { known = it }

    fun print(a: CallingAppInfo): String {
        val s = a.signingInfo
        val sig = (if (s.hasMultipleSigners()) s.apkContentsSigners else s.signingCertificateHistory)?.lastOrNull() ?: return ""
        return Passkeys.sha(sig.toByteArray()).joinToString(":") { "%02X".format(it) }
    }
    private fun entry(pkg: String, fp: String) = JSONObject().put("type", "android").put("info", JSONObject().put("package_name", pkg)
        .put("signatures", JSONArray().put(JSONObject().put("build", "release").put("cert_fingerprint_sha256", fp))))

    /** The page a browser speaks for; null when the caller is no known or trusted browser. */
    fun origin(c: Context, a: CallingAppInfo): String? {
        if (!a.isOriginPopulated()) return null
        runCatching { a.getOrigin(list(c)) }.getOrNull()?.let { return it.trimEnd('/') }
        val fp = print(a)
        if (a.packageName != c.packageName && p(c).getString(a.packageName, null) != fp) return null
        return runCatching { a.getOrigin(JSONObject().put("apps", JSONArray().put(entry(a.packageName, fp))).toString()) }.getOrNull()?.trimEnd('/')
    }
    fun allow(c: Context, a: CallingAppInfo) = p(c).edit().putString(a.packageName, print(a)).apply()
    fun all(c: Context): List<String> = p(c).all.keys.sorted()
    fun drop(c: Context, pkg: String) = p(c).edit().remove(pkg).apply()

    /** An app speaks for itself: its address is made from its signature. */
    fun appOrigin(a: CallingAppInfo): String {
        val s = a.signingInfo
        val sig = (if (s.hasMultipleSigners()) s.apkContentsSigners else s.signingCertificateHistory)?.lastOrNull() ?: return ""
        return "android:apk-key-hash:" + Passkeys.b64(Passkeys.sha(sig.toByteArray()))
    }
}

/** Pulse in Android's own password and passkey sheet (Android 14+), next to Samsung Pass or Google: several can be on at once there. */
@RequiresApi(34)
class PasskeyService : CredentialProviderService() {
    private fun go(vararg x: Pair<String, String>): PendingIntent {
        val i = Intent(this, PasskeyActivity::class.java).setPackage(packageName)
        x.forEach { (k, v) -> i.putExtra(k, v) }
        // the system puts the request into it
        return PendingIntent.getActivity(this, serial++, i, PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
    // the system's sheet draws an own icon as it is: the line is dark on a light sheet and light on a dark one
    private fun icon(res: Int = R.drawable.vault_ic_pulse) = Icon.createWithResource(this, res)
        .setTint(if (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK == android.content.res.Configuration.UI_MODE_NIGHT_YES) 0xFFE8E8E8.toInt() else 0xFF202020.toInt())

    override fun onCreate() { super.onCreate(); runCatching { com.umutk.pulse.Opt.load(this) } }

    override fun onBeginCreateCredentialRequest(request: BeginCreateCredentialRequest, cancellationSignal: CancellationSignal, callback: OutcomeReceiver<BeginCreateCredentialResponse, CreateCredentialException>) {
        PasskeyLog.add(this, "create asked: ${request.javaClass.simpleName} by ${request.callingAppInfo?.packageName}")
        runCatching {
            val b = BeginCreateCredentialResponse.Builder()
            val n = VaultStore.all(this)
            when (request) {
                is BeginCreatePublicKeyCredentialRequest -> {
                    if (Passkeys.takesOurs(request.requestJson))
                        b.addCreateEntry(CreateEntry.Builder("Pulse", go("do" to "create")).setDescription(tr("Saved on this phone, opened with your face, finger or screen lock", "Bu telefonda durur; yüz, parmak izi ya da ekran kilidiyle açılır")).setPublicKeyCredentialCount(n.count { Passkeys.isKey(it) }).setIcon(icon()).build())
                    b.addCreateEntry(CreateEntry.Builder("YubiKey", go("do" to "create", "hard" to "1")).setDescription(tr("On a security key: hold it to the phone or plug it in", "Güvenlik anahtarında: telefona dokundur ya da USB'ye tak")).setIcon(icon(R.drawable.vault_ic_usb)).build())
                }
                is BeginCreatePasswordCredentialRequest -> b.addCreateEntry(CreateEntry.Builder("Pulse", go("do" to "password")).setPasswordCredentialCount(n.count { it.type == 1 }).setIcon(icon()).build())
            }
            b.build()
        }.onSuccess { PasskeyLog.add(this, "create offered to the sheet"); callback.onResult(it) }.onFailure { PasskeyLog.add(this, "create failed: $it"); callback.onError(CreateCredentialUnknownException(it.message)) }
    }

    override fun onBeginGetCredentialRequest(request: BeginGetCredentialRequest, cancellationSignal: CancellationSignal, callback: OutcomeReceiver<BeginGetCredentialResponse, GetCredentialException>) {
        runCatching {
            val b = BeginGetCredentialResponse.Builder()
            val all = VaultStore.all(this)
            val caller = request.callingAppInfo
            val host = caller?.let { Trust.origin(this, it) }?.let { VaultStore.hostOf(it) }
            var key = false
            for (o in request.beginGetCredentialOptions) when (o) {
                is BeginGetPublicKeyCredentialOption -> {
                    key = true
                    Passkeys.fitting(all, o.requestJson).forEach { v ->
                        b.addCredentialEntry(PublicKeyCredentialEntry.Builder(this, v.user.ifBlank { v.name }, go("do" to "get", "item" to v.id), o).setDisplayName(v.fields["display"].orEmpty().ifBlank { v.name }).setIcon(icon()).build())
                    }
                }
                is BeginGetPasswordOption -> VaultStore.matches(this, caller?.packageName, host).filter { o.allowedUserIds.isEmpty() || it.user in o.allowedUserIds }.take(20).forEach { v ->
                    b.addCredentialEntry(PasswordCredentialEntry.Builder(this, v.user.ifBlank { v.name }, go("do" to "password-get", "item" to v.id), o).setDisplayName(v.name).setIcon(icon()).build())
                }
                else -> Unit
            }
            PasskeyLog.add(this, "sign-in asked by ${caller?.packageName} (${request.beginGetCredentialOptions.joinToString { it.javaClass.simpleName }}), page ${host ?: "none"}, passkeys kept ${all.count { Passkeys.isKey(it) }}, fitting ${request.beginGetCredentialOptions.filterIsInstance<BeginGetPublicKeyCredentialOption>().sumOf { Passkeys.fitting(all, it.requestJson).size }}")
            if (key) b.addAction(Action("YubiKey", go("do" to "get", "hard" to "1"), tr("Security key: hold it to the phone or plug it in", "Güvenlik anahtarı: telefona dokundur ya da tak")))
            b.build()
        }.onSuccess { callback.onResult(it) }.onFailure { PasskeyLog.add(this, "sign-in list failed: $it"); callback.onError(GetCredentialUnknownException(it.message)) }
    }

    override fun onClearCredentialStateRequest(request: ProviderClearCredentialStateRequest, cancellationSignal: CancellationSignal, callback: OutcomeReceiver<Void?, ClearCredentialException>) = callback.onResult(null)

    internal companion object {
        @Volatile private var serial = 7000

        const val NAME = "com.umutk.pulse.features.PasskeyService"

        /** Pulse is one of the password services of the phone. */
        fun on(c: Context): Boolean = Build.VERSION.SDK_INT >= 34 && runCatching {
            c.getSystemService(android.credentials.CredentialManager::class.java)?.isEnabledCredentialProviderService(android.content.ComponentName(c, PasskeyService::class.java)) == true
        }.getOrDefault(false)
    }
}
