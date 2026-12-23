package com.umutk.pulse.features

import com.umutk.pulse.tr
import com.yubico.yubikit.android.YubiKitManager
import com.yubico.yubikit.android.transport.nfc.NfcConfiguration
import com.yubico.yubikit.android.transport.usb.UsbConfiguration
import com.yubico.yubikit.core.YubiKeyDevice
import com.yubico.yubikit.fido.client.BasicWebAuthnClient
import com.yubico.yubikit.fido.client.ClientError
import com.yubico.yubikit.fido.client.PinInvalidClientError
import com.yubico.yubikit.fido.client.PinRequiredClientError
import com.yubico.yubikit.fido.ctap.Ctap2Session
import com.yubico.yubikit.fido.webauthn.AttestationObject
import com.yubico.yubikit.fido.webauthn.PublicKeyCredentialCreationOptions
import com.yubico.yubikit.fido.webauthn.PublicKeyCredentialRequestOptions
import com.yubico.yubikit.fido.webauthn.SerializationType
import org.json.JSONArray
import org.json.JSONObject

/** A YubiKey over NFC or USB (Yubico's own library, Apache 2.0): the passkey is made on the key and never leaves it. */
internal class SecurityKey(private val a: PasskeyActivity) {
    private val kit = YubiKitManager(a)
    private var usb: YubiKeyDevice? = null
    private var listening = false

    fun start() {
        if (listening) return
        listening = true
        // a phone without NFC still has the USB way
        runCatching { kit.startNfcDiscovery(NfcConfiguration().timeout(20_000), a) { use(it) } }
        runCatching { kit.startUsbDiscovery(UsbConfiguration()) { d -> usb = d; d.setOnClosed { if (usb === d) usb = null }; use(d) } }
    }
    fun pause() { if (listening) runCatching { kit.stopNfcDiscovery(a) }; if (listening) runCatching { kit.stopUsbDiscovery() }; listening = false; usb = null }
    fun stop() = pause()

    /** The PIN is there now: a key in the USB port goes on by itself, one held to the phone is held again. */
    fun again() { usb?.let { use(it) } }

    private fun use(d: YubiKeyDevice) = Ctap2Session.create(d) { r ->
        val s = runCatching { r.value }.getOrNull() ?: return@create
        s.use { a.touched(Session(it)) }
    }

    /** The library answers for a page's own data; a browser hands over only the hash of its data, so the steps under it are used. */
    private class Client(s: Ctap2Session) : BasicWebAuthnClient(s) {
        fun make(h: ByteArray, o: PublicKeyCredentialCreationOptions, rp: String, pin: CharArray?) = ctapMakeCredential(h, o, rp, pin, null, null).first
        fun assertions(h: ByteArray, o: PublicKeyCredentialRequestOptions, rp: String, pin: CharArray?) = ctapGetAssertions(h, o, rp, pin, null).map { it.first }
    }

    class Session(private val s: Ctap2Session) {
        fun create(json: String, origin: String, pkg: String?, hash: ByteArray?, pin: String?): Pair<String, String> {
            val o = JSONObject(json)
            val client = Passkeys.clientData("webauthn.create", o.getString("challenge"), origin, pkg)
            val c = Client(s).make(hash ?: Passkeys.sha(client), PublicKeyCredentialCreationOptions.fromMap(plain(o), SerializationType.JSON), Passkeys.rpOf(json), pin?.toCharArray())
            val auth = c.authenticatorData
            val n = ((auth[53].toInt() and 0xFF) shl 8) or (auth[54].toInt() and 0xFF)
            val id = Passkeys.b64(auth.copyOfRange(55, 55 + n))
            val r = JSONObject().put("clientDataJSON", Passkeys.b64(if (hash != null) "{}".toByteArray() else client)).put("attestationObject", Passkeys.b64(AttestationObject.fromCredential(c).toBytes()))
                .put("authenticatorData", Passkeys.b64(auth)).put("transports", JSONArray(listOf("nfc", "usb")))
            Passkeys.spki(auth, 55 + n)?.let { r.put("publicKey", Passkeys.b64(it)).put("publicKeyAlgorithm", -7) }
            return "" to JSONObject().put("id", id).put("rawId", id).put("type", "public-key").put("authenticatorAttachment", "cross-platform").put("response", r)
                .put("clientExtensionResults", JSONObject()).toString()
        }

        /** The accounts of the site on this key, each with its answer. */
        fun signIn(json: String, origin: String, pkg: String?, hash: ByteArray?, pin: String?): List<Pair<String, String>> {
            val o = JSONObject(json)
            val client = Passkeys.clientData("webauthn.get", o.getString("challenge"), origin, pkg)
            val opt = PublicKeyCredentialRequestOptions.fromMap(plain(o), SerializationType.JSON)
            return Client(s).assertions(hash ?: Passkeys.sha(client), opt, Passkeys.rpOf(json), pin?.toCharArray()).map { d ->
                val id = Passkeys.b64(d.getCredentialId(opt.allowCredentials))
                val r = JSONObject().put("clientDataJSON", Passkeys.b64(if (hash != null) "{}".toByteArray() else client)).put("authenticatorData", Passkeys.b64(d.authenticatorData)).put("signature", Passkeys.b64(d.signature))
                (d.user?.get("id") as? ByteArray)?.let { r.put("userHandle", Passkeys.b64(it)) }
                (d.user?.get("name") as? String).orEmpty() to JSONObject().put("id", id).put("rawId", id).put("type", "public-key").put("authenticatorAttachment", "cross-platform").put("response", r)
                    .put("clientExtensionResults", JSONObject()).toString()
            }
        }

        private fun plain(o: JSONObject): Map<String, Any?> = o.keys().asSequence().filter { !o.isNull(it) }.associateWith { value(o.get(it)) }
        private fun value(v: Any?): Any? = when (v) { is JSONObject -> plain(v); is JSONArray -> (0 until v.length()).map { value(v.get(it)) }; else -> v }
    }

    companion object {
        /** "pin" when the key wants its PIN first, else a line for the person. */
        fun why(e: Throwable): String = when (e) {
            is PinRequiredClientError -> "pin"
            is PinInvalidClientError -> tr("Wrong PIN, ${e.pinRetries} tries left", "PIN yanlış, ${e.pinRetries} hak kaldı")
            is ClientError -> when (e.errorCode) {
                ClientError.Code.DEVICE_INELIGIBLE -> tr("This key has no passkey for the site, or has one already", "Bu anahtarda siteye ait passkey yok ya da zaten var")
                ClientError.Code.TIMEOUT -> tr("The key was not touched in time", "Anahtara zamanında dokunulmadı")
                else -> tr("The key refused", "Anahtar kabul etmedi") + " (" + e.errorCode + ")"
            }
            is java.io.IOException -> tr("Hold it a little longer", "Biraz daha uzun tut")
            else -> tr("The key could not be read", "Anahtar okunamadı")
        }
    }
}
