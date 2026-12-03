package com.umutk.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import android.util.LruCache
import androidx.compose.runtime.mutableIntStateOf
import java.io.File

/**
 * The picture of a person in Messages: one the user chose for the conversation (kept in the app's files), else the contact's photo,
 * else none (the letter avatar). The same picture is the person's face in the notification and the chat bubble.
 */
object MsgAvatar {
    /** Grows when a picture changes, so every avatar on screen reads it again. */
    val rev = mutableIntStateOf(0)
    private val cache = object : LruCache<String, Bitmap>(8 * 1024 * 1024) { override fun sizeOf(key: String, value: Bitmap) = value.byteCount }
    private val none = HashSet<String>()

    private fun key(address: String) = address.filter { it.isLetterOrDigit() || it == '+' }.ifEmpty { address.hashCode().toString() }
    private fun file(c: Context, address: String) = File(File(c.filesDir, "msg_pp").apply { mkdirs() }, key(address) + ".jpg")

    fun hasCustom(c: Context, address: String) = file(c, address).isFile

    /** Saves the picture at [uri] (cut to a square, at most 384 px) as this conversation's picture. */
    fun set(c: Context, address: String, uri: Uri): Boolean = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 384) sample *= 2
        val src = c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return false
        val s = minOf(src.width, src.height)
        val sq = Bitmap.createBitmap(src, (src.width - s) / 2, (src.height - s) / 2, s, s)
        val out = if (s > 384) Bitmap.createScaledBitmap(sq, 384, 384, true) else sq
        file(c, address).outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        forget(address); true
    }.getOrDefault(false)

    fun clear(c: Context, address: String) { file(c, address).delete(); forget(address) }

    private fun forget(address: String) { cache.remove(address); synchronized(none) { none.remove(address) }; rev.intValue++ }

    /** The picture for [address], or null for the letter avatar. Reads the disk or the contacts, so call it off the main thread. */
    fun bitmap(c: Context, address: String): Bitmap? {
        if (address.isEmpty()) return null
        cache.get(address)?.let { return it }
        if (synchronized(none) { address in none }) return null
        val f = file(c, address)
        val b = (if (f.isFile) runCatching { BitmapFactory.decodeFile(f.path) }.getOrNull() else null) ?: contactPhoto(c, address)
        if (b != null) cache.put(address, b) else synchronized(none) { none += address }
        return b
    }

    private fun contactPhoto(c: Context, address: String): Bitmap? = runCatching {
        if (c.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return null
        val look = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(address))
        val id = c.contentResolver.query(look, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)?.use { if (it.moveToFirst()) it.getLong(0) else null } ?: return null
        val cu = android.content.ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id)
        ContactsContract.Contacts.openContactPhotoInputStream(c.contentResolver, cu, true)?.use { BitmapFactory.decodeStream(it) }
    }.getOrNull()
}
