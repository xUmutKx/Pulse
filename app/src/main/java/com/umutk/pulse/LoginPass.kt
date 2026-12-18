package com.umutk.pulse

import android.content.Context
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * The password of the looks' sign-in screens (Windows, Linux): set in the launcher's settings, asked on every sign-in screen while it is set.
 * Only a salted, stretched hash is kept (a file of its own, so both of Pulse's processes read it), never the password itself.
 */
object LoginPass {
    private fun file(c: Context) = File(c.applicationContext.filesDir, "login_pass")

    fun isSet(c: Context): Boolean = file(c).isFile

    private fun hash(salt: ByteArray, pass: String): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        var h = salt + pass.toByteArray(Charsets.UTF_8)
        repeat(20_000) { md.reset(); md.update(salt); h = md.digest(h) }
        return h
    }

    /** A new password; an empty one takes it off. */
    fun set(c: Context, pass: String) {
        val f = file(c)
        if (pass.isEmpty()) { f.delete(); return }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val t = File(f.path + ".tmp")
        t.writeText(hex(salt) + ":" + hex(hash(salt, pass)))
        t.renameTo(f)
    }

    /** True when [pass] is the password, or when none is set. */
    fun check(c: Context, pass: String): Boolean {
        val f = file(c)
        if (!f.isFile) return true
        val parts = runCatching { f.readText().trim().split(":") }.getOrNull() ?: return false
        if (parts.size != 2) return false
        val salt = unhex(parts[0]) ?: return false
        val want = unhex(parts[1]) ?: return false
        return MessageDigest.isEqual(hash(salt, pass), want)
    }

    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
    private fun unhex(s: String): ByteArray? = runCatching { ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() } }.getOrNull()
}
