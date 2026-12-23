package com.umutk.pulse.features

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URI
import java.util.UUID

/** One entry of the password vault. [type] follows Bitwarden: 1 login, 2 secure note, 3 card, 4 identity, 5 SSH key. */
internal class VItem(
    val id: String = UUID.randomUUID().toString(),
    var type: Int = 1,
    var name: String = "",
    var folder: String = "",
    var notes: String = "",
    var fav: Boolean = false,
    var user: String = "",
    var pass: String = "",
    var uris: List<String> = emptyList(),
    var totp: String = "",
    /** card: holder, brand, number, expMonth, expYear, code; identity: its fields; SSH key: publicKey, privateKey, fingerprint; custom fields as "f:Name". */
    var fields: LinkedHashMap<String, String> = LinkedHashMap(),
    var updated: Long = System.currentTimeMillis(),
) {
    fun toJson(): JSONObject = JSONObject().put("id", id).put("type", type).put("name", name).put("folder", folder).put("notes", notes).put("fav", fav)
        .put("user", user).put("pass", pass).put("uris", JSONArray(uris)).put("totp", totp).put("updated", updated)
        .put("fields", JSONObject().also { o -> fields.forEach { (k, v) -> o.put(k, v) } })

    companion object {
        fun fromJson(o: JSONObject): VItem {
            val f = LinkedHashMap<String, String>()
            o.optJSONObject("fields")?.let { fo -> fo.keys().forEach { k -> f[k] = fo.optString(k) } }
            val u = o.optJSONArray("uris")
            return VItem(
                o.optString("id").ifBlank { UUID.randomUUID().toString() }, o.optInt("type", 1), o.optString("name"), o.optString("folder"), o.optString("notes"), o.optBoolean("fav"),
                o.optString("user"), o.optString("pass"), if (u == null) emptyList() else List(u.length()) { u.optString(it) }, o.optString("totp"), f, o.optLong("updated"),
            )
        }
    }
}

/** What an import found, per kind. */
internal class ImportResult(val ok: Boolean, val message: String, val logins: Int = 0, val notes: Int = 0, val cards: Int = 0, val identities: Int = 0, val ssh: Int = 0, val skipped: Int = 0, val passkeys: Int = 0)

/**
 * The vault: every entry sealed with the phone's own key (the one the Authenticator uses) in a file that is private to Pulse and left out of the backups.
 * The entries stay in memory once read, so the autofill service answers at once.
 */
internal object VaultStore {
    private const val FILE = "vault.bin"
    @Volatile private var cache: List<VItem>? = null
    /** The state of the file the list was read from: the password service runs in a process of its own, and each one sees what the other wrote. */
    private var stamp = 0L
    private var unread = false
    private fun mark(f: File) = f.lastModified() * 31 + f.length()
    private fun file(c: Context) = File(c.noBackupFilesDir, FILE)

    @Synchronized fun all(c: Context): List<VItem> {
        val f = file(c)
        val now = mark(f)
        cache?.let { if (now == stamp) return it }
        unread = false
        val list = if (!f.exists()) emptyList() else runCatching {
            val arr = JSONArray(String(AuthStore.openRaw(f.readBytes()), Charsets.UTF_8))
            List(arr.length()) { VItem.fromJson(arr.getJSONObject(it)) }
        }.getOrElse { unread = true; emptyList() }
        cache = list; stamp = now
        return list
    }

    @Synchronized fun save(c: Context, list: List<VItem>) {
        val arr = JSONArray(); list.forEach { arr.put(it.toJson()) }
        val f = file(c)
        f.parentFile?.mkdirs()
        val tmp = File(f.path + ".tmp")
        tmp.writeBytes(AuthStore.sealRaw(arr.toString().toByteArray(Charsets.UTF_8)))
        // a file that could not be opened is put aside, never written over
        if (unread) { runCatching { f.copyTo(File(f.path + "." + System.currentTimeMillis() + ".old")) }; unread = false }
        tmp.renameTo(f)
        cache = list; stamp = mark(f)
    }

    fun upsert(c: Context, item: VItem) {
        item.updated = System.currentTimeMillis()
        val l = all(c)
        save(c, if (l.any { it.id == item.id }) l.map { if (it.id == item.id) item else it } else l + item)
    }

    fun delete(c: Context, id: String) = save(c, all(c).filter { it.id != id })

    /** The host of an address, lower case and without "www."; null for an app entry or text that is no address. */
    fun hostOf(uri: String): String? {
        val u = uri.trim()
        if (u.startsWith("android://") || u.startsWith("androidapp://")) return null
        val withScheme = if (u.contains("://")) u else "https://$u"
        return runCatching { URI(withScheme).host }.getOrNull()?.lowercase()?.removePrefix("www.")?.takeIf { it.isNotBlank() }
    }

    /** The app package of an app entry ("android://hash@com.x/" or "androidapp://com.x"), else null. */
    fun packageOf(uri: String): String? {
        val u = uri.trim()
        return when {
            u.startsWith("androidapp://") -> u.removePrefix("androidapp://").trimEnd('/').takeIf { it.isNotBlank() }
            u.startsWith("android://") -> u.substringAfter('@', "").trimEnd('/').takeIf { it.isNotBlank() }
            else -> null
        }
    }

    /** The logins that fit an app package and / or a web domain the screen shows. */
    fun matches(c: Context, pkg: String?, domain: String?): List<VItem> {
        val d = domain?.lowercase()?.removePrefix("www.")?.takeIf { it.isNotBlank() }
        fun exact(v: VItem) = v.uris.any { u ->
            val p = packageOf(u)
            if (p != null) pkg != null && p == pkg else d != null && hostOf(u)?.let { h -> h == d || d.endsWith(".$h") || h.endsWith(".$d") } == true
        }
        // the site's login in the site's own app, and the app's login on its site
        fun kin(v: VItem) = v.uris.any { u ->
            val p = packageOf(u)
            if (d != null) p != null && VaultLink.appOnSite(c, p, d) else p == null && pkg != null && hostOf(u)?.let { VaultLink.siteInApp(c, it, pkg) } == true
        }
        return all(c).filter { it.type == 1 && it.pass.isNotEmpty() }.mapNotNull { v -> if (exact(v)) v to 0 else if (kin(v)) v to 1 else null }
            .sortedWith(compareBy({ it.second }, { it.first.name.lowercase() })).map { it.first }.distinctBy { it.user.lowercase() + "\n" + it.pass }
    }

    /** The same login kept more than once (for the site and for its app, or twice) becomes one entry with all its addresses. */
    @Synchronized fun tidy(c: Context) { VaultLink.tidy(c, all(c))?.let { save(c, it) } }

    /** Reads a Bitwarden export (.json, not the encrypted kind): logins, secure notes, cards, identities and SSH keys. Entries that are already here (same id) are replaced. */
    fun importBitwarden(c: Context, text: String): ImportResult {
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return ImportResult(false, "This is not a Bitwarden JSON export.")
        if (root.optBoolean("encrypted")) return ImportResult(false, "This export is encrypted. Export it again with the file type JSON (not \"encrypted\").")
        val items = root.optJSONArray("items") ?: return ImportResult(false, "No items found in the file.")
        val folders = HashMap<String, String>()
        root.optJSONArray("folders")?.let { fa -> for (i in 0 until fa.length()) fa.optJSONObject(i)?.let { folders[it.optString("id")] = it.optString("name") } }
        val old = all(c).associateBy { it.id }.toMutableMap()
        var logins = 0; var notes = 0; var cards = 0; var ids = 0; var ssh = 0; var skipped = 0; var keys = 0
        for (i in 0 until items.length()) {
            val o = items.optJSONObject(i) ?: continue
            if (!o.isNull("deletedDate")) { skipped++; continue }
            val v = VItem(id = o.optString("id").ifBlank { UUID.randomUUID().toString() }, name = o.optString("name"), notes = if (o.isNull("notes")) "" else o.optString("notes"),
                folder = if (o.isNull("folderId")) "" else folders[o.optString("folderId")].orEmpty(), fav = o.optBoolean("favorite"))
            when (o.optInt("type")) {
                1 -> {
                    v.type = 1
                    o.optJSONObject("login")?.let { l ->
                        v.user = if (l.isNull("username")) "" else l.optString("username")
                        v.pass = if (l.isNull("password")) "" else l.optString("password")
                        v.totp = if (l.isNull("totp")) "" else l.optString("totp")
                        l.optJSONArray("uris")?.let { ua -> v.uris = (0 until ua.length()).mapNotNull { k -> ua.optJSONObject(k)?.optString("uri")?.takeIf { s -> s.isNotBlank() } } }
                    }
                    // the passkeys kept in the login become entries of their own
                    o.optJSONObject("login")?.optJSONArray("fido2Credentials")?.let { ka -> for (k in 0 until ka.length()) runCatching { bitwardenKey(ka.getJSONObject(k), v, k) }.getOrNull()?.let { old[it.id] = it; keys++ } }
                    logins++
                }
                2 -> { v.type = 2; notes++ }
                3 -> { v.type = 3; copy(o.optJSONObject("card"), v.fields, mapOf("cardholderName" to "holder", "brand" to "brand", "number" to "number", "expMonth" to "expMonth", "expYear" to "expYear", "code" to "code")); cards++ }
                4 -> {
                    v.type = 4
                    val keys = listOf("title", "firstName", "middleName", "lastName", "address1", "address2", "address3", "city", "state", "postalCode", "country", "company", "email", "phone", "ssn", "username", "passportNumber", "licenseNumber")
                    copy(o.optJSONObject("identity"), v.fields, keys.associateWith { it })
                    ids++
                }
                5 -> { v.type = 5; copy(o.optJSONObject("sshKey"), v.fields, mapOf("publicKey" to "publicKey", "privateKey" to "privateKey", "keyFingerprint" to "fingerprint")); ssh++ }
                else -> { skipped++; continue }
            }
            o.optJSONArray("fields")?.let { fa -> for (k in 0 until fa.length()) fa.optJSONObject(k)?.let { f -> val n = f.optString("name"); if (n.isNotBlank() && !f.isNull("value")) v.fields["f:$n"] = f.optString("value") } }
            old[v.id] = v
        }
        save(c, old.values.toList())
        return ImportResult(true, "", logins, notes, cards, ids, ssh, skipped, keys)
    }

    /** A passkey of a Bitwarden export; null for a kind Pulse does not sign with (only P-256). */
    private fun bitwardenKey(k: JSONObject, login: VItem, n: Int): VItem? {
        fun s(name: String) = if (k.isNull(name)) "" else k.optString(name)
        val rp = s("rpId"); val key = s("keyValue").trimEnd('='); val raw = s("credentialId")
        if (rp.isEmpty() || key.isEmpty() || raw.isEmpty() || (s("keyCurve").isNotEmpty() && s("keyCurve") != "P-256")) return null
        java.security.KeyFactory.getInstance("EC").generatePrivate(java.security.spec.PKCS8EncodedKeySpec(Passkeys.unb64(key)))
        val id = if (raw.startsWith("b64.")) raw.removePrefix("b64.").trimEnd('=') else UUID.fromString(raw).let { u -> Passkeys.b64(java.nio.ByteBuffer.allocate(16).putLong(u.mostSignificantBits).putLong(u.leastSignificantBits).array()) }
        return VItem(id = login.id + "-passkey-$n", type = Passkeys.TYPE, name = s("rpName").ifBlank { login.name.ifBlank { rp } }, user = s("userName").ifBlank { login.user }, uris = listOf("https://$rp"),
            fields = linkedMapOf("rpId" to rp, "credId" to id, "userHandle" to s("userHandle").trimEnd('='), "display" to s("userDisplayName"), "key" to key))
    }

    private fun copy(src: JSONObject?, into: LinkedHashMap<String, String>, map: Map<String, String>) {
        if (src == null) return
        map.forEach { (from, to) -> if (!src.isNull(from)) src.optString(from).takeIf { it.isNotEmpty() }?.let { into[to] = it } }
    }

    /** A login seen in another app's or a web page's form: saved as a new entry, or the password of the entry that has the same address and user is updated. */
    fun remember(c: Context, label: String, uri: String, user: String, pass: String) {
        if (pass.isEmpty()) return
        val l = all(c)
        val same = l.firstOrNull { it.type == 1 && it.user == user && it.uris.any { u -> u == uri || (hostOf(u) != null && hostOf(u) == hostOf(uri)) } }
            // the login of the site typed in its app, or the other way round: the same entry gets the new address
            ?: matches(c, packageOf(uri), hostOf(uri)).firstOrNull { it.user == user && user.isNotEmpty() }
        if (same != null) {
            val more = same.uris.none { u -> u == uri || (hostOf(u) != null && hostOf(u) == hostOf(uri)) }
            if (more) same.uris = same.uris + uri
            if (same.pass != pass || more) { same.pass = pass; upsert(c, same) }
        }
        else upsert(c, VItem(type = 1, name = label.ifBlank { uri }, user = user, pass = pass, uris = listOf(uri)))
    }
}
