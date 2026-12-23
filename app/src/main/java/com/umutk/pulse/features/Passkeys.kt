package com.umutk.pulse.features

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.Signature
import java.security.interfaces.ECPublicKey
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec

/** What happened the last times a passkey or password was asked for, step by step (no secrets): for finding why nothing appeared. */
internal object PasskeyLog {
    private fun f(c: android.content.Context) = java.io.File(c.filesDir, "passkey.log")
    fun add(c: android.content.Context, what: String) { runCatching {
        val line = java.text.SimpleDateFormat("MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date()) + "  " + what.replace('\n', ' ').take(200)
        f(c).writeText((read(c).lines().filter { it.isNotBlank() }.takeLast(40) + line).joinToString("\n"))
    } }
    fun read(c: android.content.Context): String = runCatching { f(c).readText() }.getOrDefault("")
}

/**
 * Passkeys (WebAuthn): a P-256 key for each account of a site, made here and kept in the vault like every other entry (sealed with this phone's key).
 * The answers are written as the standard asks for: authenticator data, the attestation "none", the signature over both.
 */
internal object Passkeys {
    const val TYPE = 6
    private const val UP = 0x01; private const val UV = 0x04; private const val AT = 0x40

    fun b64(b: ByteArray): String = Base64.encodeToString(b, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    fun unb64(s: String): ByteArray = Base64.decode(s, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    fun sha(b: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(b)

    /** The site of a request; a request to create names it under "rp", one to sign in under "rpId". */
    fun rpOf(json: String): String = runCatching { JSONObject(json).let { o -> o.optJSONObject("rp")?.optString("id").orEmpty().ifEmpty { o.optString("rpId") } } }.getOrDefault("")

    /** A request may leave the site out; it is the page's own address then. */
    fun withRp(json: String, host: String): String {
        if (host.isEmpty() || rpOf(json).isNotEmpty()) return json
        val o = JSONObject(json)
        if (o.has("user")) o.put("rp", (o.optJSONObject("rp") ?: JSONObject()).put("id", host)) else o.put("rpId", host)
        return o.toString()
    }

    /** The site takes keys of the kind Pulse makes (ES256). */
    fun takesOurs(json: String): Boolean = runCatching {
        val a = JSONObject(json).optJSONArray("pubKeyCredParams") ?: return true
        a.length() == 0 || (0 until a.length()).any { a.optJSONObject(it)?.optInt("alg") == -7 }
    }.getOrDefault(false)

    /** The page's address counts for a site when it is the site itself or below it. */
    fun belongs(host: String?, rp: String): Boolean = host != null && rp.contains('.') && (host.equals(rp, true) || host.endsWith(".$rp", true))

    fun isKey(v: VItem) = v.type == TYPE && v.fields["key"].orEmpty().isNotEmpty()

    /** The keys that answer a sign-in: those of the site, and only the ones it names when it names some. */
    fun fitting(all: List<VItem>, json: String): List<VItem> {
        val rp = rpOf(json)
        val a = runCatching { JSONObject(json).optJSONArray("allowCredentials") }.getOrNull()
        val want = if (a == null) emptySet() else (0 until a.length()).mapNotNull { a.optJSONObject(it)?.optString("id")?.trimEnd('=') }.toSet()
        return all.filter { isKey(it) && it.fields["rpId"] == rp && (want.isEmpty() || it.fields["credId"] in want) }
    }

    /** A site may say which keys it knows already: the same phone does not make a second one for the account. */
    fun known(all: List<VItem>, json: String): Boolean {
        val a = runCatching { JSONObject(json).optJSONArray("excludeCredentials") }.getOrNull() ?: return false
        val ids = (0 until a.length()).mapNotNull { a.optJSONObject(it)?.optString("id")?.trimEnd('=') }.toSet()
        return all.any { isKey(it) && it.fields["credId"] in ids }
    }

    fun clientData(type: String, challenge: String, origin: String, pkg: String?): ByteArray =
        // the order and the plain slashes of the standard: some sites compare the text
        ("{\"type\":\"$type\",\"challenge\":\"${challenge.trimEnd('=')}\",\"origin\":\"$origin\",\"crossOrigin\":false" + (if (pkg != null) ",\"androidPackageName\":\"$pkg\"" else "") + "}").toByteArray()

    private fun flags(vararg f: Int) = byteArrayOf(f.fold(0) { a, b -> a or b }.toByte())

    /** A new key: the entry for the vault and the answer for the site. [clientHash]: a browser wrote the client data itself. */
    fun create(json: String, origin: String, pkg: String?, clientHash: ByteArray?): Pair<VItem, String> {
        val o = JSONObject(json)
        val rp = rpOf(json); val user = o.getJSONObject("user")
        val pair = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
        val pub = pair.public as ECPublicKey
        val id = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val x = pub.w.affineX.fixed(); val y = pub.w.affineY.fixed()
        val cose = Cbor().map(5).int(1).int(2).int(3).int(-7).int(-1).int(1).int(-2).bytes(x).int(-3).bytes(y).done()
        val auth = sha(rp.toByteArray()) + flags(UP, UV, AT) + ByteArray(4) + ByteArray(16) + byteArrayOf(0, id.size.toByte()) + id + cose
        val att = Cbor().map(3).text("fmt").text("none").text("attStmt").map(0).text("authData").bytes(auth).done()
        val client = if (clientHash != null) "{}".toByteArray() else clientData("webauthn.create", o.getString("challenge"), origin, pkg)
        val name = o.optJSONObject("rp")?.optString("name").orEmpty().ifBlank { rp }
        val item = VItem(type = TYPE, name = name, user = user.optString("name"), uris = listOf("https://$rp"), fields = linkedMapOf(
            "rpId" to rp, "credId" to b64(id), "userHandle" to user.optString("id").trimEnd('='), "display" to user.optString("displayName"), "key" to b64(pair.private.encoded)))
        val r = JSONObject().put("id", b64(id)).put("rawId", b64(id)).put("type", "public-key").put("authenticatorAttachment", "platform")
            .put("response", JSONObject().put("clientDataJSON", b64(client)).put("attestationObject", b64(att)).put("transports", JSONArray(listOf("internal")))
                .put("authenticatorData", b64(auth)).put("publicKey", b64(pub.encoded)).put("publicKeyAlgorithm", -7))
            .put("clientExtensionResults", JSONObject().put("credProps", JSONObject().put("rk", true)))
        return item to r.toString()
    }

    /** The answer to a sign-in with [v]. */
    fun sign(v: VItem, json: String, origin: String, pkg: String?, clientHash: ByteArray?): String {
        val auth = sha(v.fields.getValue("rpId").toByteArray()) + flags(UP, UV) + ByteArray(4)
        val client = if (clientHash != null) "{}".toByteArray() else clientData("webauthn.get", JSONObject(json).getString("challenge"), origin, pkg)
        val key = KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(unb64(v.fields.getValue("key"))))
        val sig = Signature.getInstance("SHA256withECDSA").run { initSign(key); update(auth); update(clientHash ?: sha(client)); sign() }
        val id = v.fields.getValue("credId")
        return JSONObject().put("id", id).put("rawId", id).put("type", "public-key").put("authenticatorAttachment", "platform")
            .put("response", JSONObject().put("clientDataJSON", b64(client)).put("authenticatorData", b64(auth)).put("signature", b64(sig)).put("userHandle", v.fields["userHandle"].orEmpty()))
            .put("clientExtensionResults", JSONObject()).toString()
    }

    /** The public key inside the data of an authenticator, the way sites read it (SubjectPublicKeyInfo); only for the P-256 kind. */
    fun spki(auth: ByteArray, at: Int): ByteArray? {
        val head = byteArrayOf(0xA5.toByte(), 1, 2, 3, 0x26, 0x20, 1, 0x21, 0x58, 0x20)
        if (auth.size < at + 77 || !auth.copyOfRange(at, at + 10).contentEquals(head)) return null
        val pre = "3059301306072a8648ce3d020106082a8648ce3d03010703420004".chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        return pre + auth.copyOfRange(at + 10, at + 42) + auth.copyOfRange(at + 45, at + 77)
    }

    private fun BigInteger.fixed(): ByteArray { val b = toByteArray(); return if (b.size >= 32) b.copyOfRange(b.size - 32, b.size) else ByteArray(32 - b.size) + b }

    /** The few pieces of CBOR a key and its attestation need. */
    private class Cbor {
        private val out = ByteArrayOutputStream()
        private fun head(major: Int, n: Int): Cbor {
            val m = major shl 5
            when { n < 24 -> out.write(m or n); n < 256 -> { out.write(m or 24); out.write(n) }; else -> { out.write(m or 25); out.write(n shr 8); out.write(n and 0xFF) } }
            return this
        }
        fun map(n: Int) = head(5, n)
        fun int(n: Int) = if (n >= 0) head(0, n) else head(1, -1 - n)
        fun bytes(b: ByteArray) = head(2, b.size).also { out.write(b) }
        fun text(s: String) = head(3, s.length).also { out.write(s.toByteArray()) }
        fun done(): ByteArray = out.toByteArray()
    }
}
