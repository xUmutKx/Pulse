package com.umutk.pulse.features

import android.content.Context
import android.net.Uri
import android.util.Base64
import org.json.JSONObject
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Passwords from any other place into the vault: the CSV every browser and password manager writes (Chrome, Google, Edge, Brave, Opera, Firefox, Safari, 1Password, LastPass, Dashlane,
 * KeePass, Proton Pass, NordPass …; the columns are known by their names), Samsung Pass' own encrypted file (.spass), Bitwarden JSON and a list of otpauth:// addresses.
 */
internal object VaultImport {
    /** The file is Samsung's: its password has to be asked for. */
    class NeedsPassword : Exception()

    private fun fail(en: String, tr: String) = ImportResult(false, com.umutk.pulse.tr(en, tr))

    fun any(c: Context, bytes: ByteArray, name: String, password: String?): ImportResult {
        val text = String(bytes, Charsets.UTF_8).removePrefix("\uFEFF")
        val t = text.trimStart()
        if (t.startsWith("{")) return VaultStore.importBitwarden(c, text)
        if (name.endsWith(".spass", true) || (t.length > 60 && t.lineSequence().take(3).all { l -> l.all { it.isLetterOrDigit() || it in "+/=" } })) {
            if (password.isNullOrEmpty()) throw NeedsPassword()
            val rows = runCatching { samsung(t, password) }.getOrNull() ?: return fail("The file did not open with this password", "Dosya bu şifreyle açılmadı")
            return add(c, rows)
        }
        if (t.startsWith("otpauth://", true)) return add(c, t.lines().mapNotNull { otp(it.trim()) })
        val rows = csv(text)
        val got = fromCsv(rows) ?: return fail("No passwords were found in this file", "Bu dosyada şifre bulunamadı")
        return add(c, got)
    }

    private fun otp(s: String): VItem? {
        val u = runCatching { Uri.parse(s) }.getOrNull() ?: return null
        if (u.getQueryParameter("secret").isNullOrEmpty()) return null
        val label = u.path.orEmpty().trim('/')
        return VItem(name = u.getQueryParameter("issuer") ?: label.substringBefore(':'), user = label.substringAfter(':').trim(), totp = s)
    }

    /** The same login (address and user name) is not added a second time: a newer password takes the place of the old one, and an empty 2FA key is filled in. */
    fun add(c: Context, found: List<VItem>): ImportResult {
        val all = VaultStore.all(c).toMutableList()
        val at = HashMap<String, VItem>()
        fun sites(v: VItem) = v.uris.map { u -> VaultStore.packageOf(u) ?: VaultStore.hostOf(u) ?: u }.ifEmpty { listOf(v.name.lowercase(Locale.ROOT)) }
        all.filter { it.type == 1 }.forEach { v -> sites(v).forEach { s -> at.putIfAbsentKey(s + "\n" + v.user, v) } }
        var logins = 0; var same = 0; var notes = 0
        for (v in found) {
            if (v.type != 1) { if (all.none { it.type == v.type && it.name == v.name && it.notes == v.notes && it.fields == v.fields }) { all.add(v); notes++ }; continue }
            val old = sites(v).firstNotNullOfOrNull { at[it + "\n" + v.user] }
            if (old == null) { all.add(v); sites(v).forEach { s -> at.putIfAbsentKey(s + "\n" + v.user, v) }; logins++ }
            else {
                same++
                if (v.pass.isNotEmpty() && v.pass != old.pass) { old.pass = v.pass; old.updated = System.currentTimeMillis() }
                if (old.totp.isEmpty()) old.totp = v.totp
                if (old.notes.isEmpty()) old.notes = v.notes
            }
        }
        VaultStore.save(c, all)
        runCatching { VaultStore.tidy(c) }
        return ImportResult(true, "", logins, notes, 0, 0, 0, same)
    }

    private fun HashMap<String, VItem>.putIfAbsentKey(k: String, v: VItem) { if (k !in this) this[k] = v }

    // ---------------------------------------------------------------- CSV

    /** Rows of cells; quotes, doubled quotes, line ends inside quotes, and a comma, a semicolon or a tab between the cells. */
    fun csv(s: String): List<List<String>> {
        val first = s.lineSequence().firstOrNull().orEmpty()
        val sep = listOf(',', ';', '\t').maxByOrNull { ch -> first.count { it == ch } } ?: ','
        val out = ArrayList<List<String>>(); var row = ArrayList<String>(); val cell = StringBuilder(); var inside = false; var i = 0
        fun endRow() { row.add(cell.toString()); cell.setLength(0); if (row.size > 1 || row[0].isNotEmpty()) out.add(row); row = ArrayList() }
        while (i < s.length) {
            val ch = s[i]
            when {
                inside && ch == '"' && s.getOrNull(i + 1) == '"' -> { cell.append('"'); i++ }
                ch == '"' && (inside || cell.isEmpty()) -> inside = !inside
                inside -> cell.append(ch)
                ch == sep -> { row.add(cell.toString()); cell.setLength(0) }
                ch == '\n' -> endRow()
                ch != '\r' -> cell.append(ch)
            }
            i++
        }
        if (cell.isNotEmpty() || row.isNotEmpty()) endRow()
        return out
    }

    private val NAME = listOf("name", "title", "account", "ad", "başlık", "isim")
    private val URL = listOf("url", "login_uri", "website", "web site", "urls", "hostname", "origin_url", "uri", "website url", "adres", "site")
    private val USER = listOf("username", "login_username", "user name", "user", "login", "login name", "email", "kullanıcı adı", "username_value", "e-mail")
    private val PASS = listOf("password", "login_password", "şifre", "parola", "password_value", "pass")
    private val TOTP = listOf("totp", "login_totp", "otpauth", "otp", "otpsecret", "otpurl", "one-time password")
    private val NOTE = listOf("note", "notes", "extra", "comment", "comments", "not", "notlar", "credential_memo")

    /** Null when the first line names no password column. */
    fun fromCsv(rows: List<List<String>>): List<VItem>? {
        val head = rows.firstOrNull()?.map { it.trim().trim('\uFEFF').lowercase(Locale.ROOT) } ?: return null
        fun col(names: List<String>, not: Int = -1) = names.firstNotNullOfOrNull { n -> head.indexOf(n).takeIf { it >= 0 && it != not } } ?: -1
        val pass = col(PASS)
        if (pass < 0) return null
        val url = col(URL); val name = col(NAME); val mail = head.indexOf("email")
        val user = col(USER); val totp = col(TOTP); val note = col(NOTE); val fav = col(listOf("fav", "favorite")); val folder = col(listOf("folder", "grouping", "group", "vault"))
        return rows.drop(1).mapNotNull { r ->
            fun at(i: Int) = r.getOrNull(i).orEmpty().trim()
            val p = r.getOrNull(pass).orEmpty()
            val u = at(url).split(Regex("[\\n,]\\s*(?=https?://|android)")).map { it.trim() }.filter { it.isNotEmpty() && it != "http://sn" }
            val who = at(user).ifEmpty { at(mail) }
            if (p.isEmpty() && at(totp).isEmpty() && who.isEmpty() && at(note).isEmpty()) return@mapNotNull null
            val site = u.firstOrNull()?.let { VaultStore.packageOf(it) ?: VaultStore.hostOf(it) }.orEmpty()
            val plainNote = p.isEmpty() && u.isEmpty() && who.isEmpty()
            VItem(type = if (plainNote) 2 else 1, name = at(name).ifEmpty { site }, user = who, pass = p, uris = u, totp = at(totp), notes = at(note), folder = at(folder), fav = at(fav) == "1" || at(fav).equals("true", true))
        }
    }

    // ---------------------------------------------------------------- Samsung Pass

    private const val EMPTY = "&&&NULL&&&"

    /**
     * Samsung Pass > Export: Base64 of [20 bytes salt][16 bytes start][AES-256-CBC], the key made from the password the person typed at the export (PBKDF2-SHA256, 70 000 rounds).
     * Inside: tables divided by "next_table", a line of names and then lines of cells divided by ";", each cell in Base64.
     */
    fun samsung(file: String, password: String): List<VItem> {
        val b = Base64.decode(file.filterNot { it.isWhitespace() }, Base64.DEFAULT)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(password.toCharArray(), b.copyOf(20), 70_000, 256)).encoded
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding").apply { init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(b.copyOfRange(20, 36))) }
        return samsungTables(String(cipher.doFinal(b, 36, b.size - 36), Charsets.UTF_8))
    }

    fun samsungTables(plain: String): List<VItem> {
        require("next_table" in plain)
        val out = ArrayList<VItem>()
        for (part in plain.split("next_table").drop(1)) {
            val lines = part.trim().lines().filter { it.isNotBlank() }
            val head = lines.firstOrNull()?.split(';') ?: continue
            for (l in lines.drop(1)) {
                val cells = l.split(';')
                fun at(n: String): String {
                    val x = cells.getOrNull(head.indexOf(n).takeIf { it >= 0 } ?: return "").orEmpty()
                    return runCatching { String(Base64.decode(x, Base64.DEFAULT), Charsets.UTF_8) }.getOrDefault("").takeIf { it != EMPTY }.orEmpty()
                }
                if ("password_value" in head) {
                    val web = at("origin_url").ifEmpty { at("action_url") }
                    val app = at("package_name")
                    val uris = listOfNotNull(web.takeIf { it.startsWith("http") || it.startsWith("android") }, app.takeIf { '.' in it && !it.startsWith("http") }?.let { "androidapp://" + it.substringAfter('@').trim('/').substringAfterLast('/') }).distinct()
                    if (at("password_value").isEmpty() && at("username_value").isEmpty()) continue
                    out.add(VItem(name = at("title").ifEmpty { at("app_name") }.ifEmpty { VaultStore.hostOf(web).orEmpty() }, user = at("username_value"), pass = at("password_value"), uris = uris, notes = at("credential_memo"),
                        totp = at("otp").let { o -> runCatching { JSONObject(o).optString("secret") }.getOrNull()?.takeIf { it.isNotEmpty() } ?: o.takeIf { it.startsWith("otpauth") }.orEmpty() }))
                } else if ("note_title" in head || "note_detail" in head) out.add(VItem(type = 2, name = at("note_title"), notes = at("note_detail")))
            }
        }
        require(out.isNotEmpty())
        return out
    }
}
