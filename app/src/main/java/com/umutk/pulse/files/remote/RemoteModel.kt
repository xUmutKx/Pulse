package com.umutk.pulse.files.remote

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONObject
import java.io.Closeable
import java.io.InputStream
import java.io.OutputStream

/*
 * Files' "Connect": servers (SFTP, SMB, FTP, WebDAV), a remote desktop (VNC), a cloud app's folder (Drive, OneDrive, Dropbox, Nextcloud … through
 * Android's own document picker), Google Photos and a Telegram channel as storage. Every kind is a [RemoteFs]: a folder list, reading, writing.
 */

/** One thing in a remote folder. [path] is the kind's own address (a path, a document id, an album key …). */
data class REntry(
    val name: String,
    val path: String,
    val dir: Boolean,
    val size: Long = -1L,
    val mtime: Long = 0L,
    /** a picture address the kind can make a small picture from (Google Photos, Telegram), or "t" when the cloud app draws one (documents) */
    val thumb: String = "",
    val video: Boolean = false,
)

/** A file to send: its name, its size and a way to read it (called again for each part of a split upload). */
class Upload(val name: String, val size: Long, val open: () -> InputStream)

interface RemoteFs : Closeable {
    /** where the list starts */
    val home: String
    val canWrite: Boolean get() = true
    fun list(path: String): List<REntry>
    fun read(e: REntry, out: OutputStream)
    fun write(dir: String, up: Upload)
    fun delete(e: REntry)
    fun mkdir(dir: String, name: String)
    fun rename(e: REntry, name: String)
    /** the kind's own small picture, when it has one (null: the file itself is read for it) */
    fun thumb(e: REntry, px: Int): Bitmap? = null
    /** the parent of a path, for the back button and the path bar; null at the top */
    fun parent(path: String): String? = path.trimEnd('/').substringBeforeLast('/', "").let { if (path.trimEnd('/').isEmpty()) null else it.ifEmpty { "/" } }
    override fun close() {}
}

/** The kinds of connection, in the order of the "add" list. */
enum class RKind(val id: String, val icon: String, val port: Int) {
    SFTP("sftp", "key", 22), SMB("smb", "wifi", 445), FTP("ftp", "upload", 21), FTPS("ftps", "lock", 21), DAV("dav", "globe", 443),
    VNC("vnc", "screenshot", 5900), SAF("saf", "cloud", 0), GDRIVE("gdrive", "cloud", 0), GPHOTOS("gphotos", "photos", 0), TG("tg", "chat", 0);

    val label: String get() = when (this) {
        SFTP -> "SFTP / SSH"; SMB -> tr("Windows share (SMB)", "Windows paylaşımı (SMB)"); FTP -> "FTP"; FTPS -> "FTPS"
        DAV -> tr("WebDAV (Nextcloud, ownCloud …)", "WebDAV (Nextcloud, ownCloud …)"); VNC -> tr("Remote desktop (VNC)", "Uzak masaüstü (VNC)")
        SAF -> tr("Cloud app folder (Drive, OneDrive, Dropbox …)", "Bulut uygulaması klasörü (Drive, OneDrive, Dropbox …)")
        GDRIVE -> tr("Google Drive (no Google apps)", "Google Drive (Google uygulamasız)")
        GPHOTOS -> tr("Google Photos", "Google Fotoğraflar"); TG -> tr("Telegram channel (storage)", "Telegram kanalı (depolama)")
    }

    companion object { fun of(id: String) = entries.firstOrNull { it.id == id } ?: SFTP }
}

/** A saved connection. [secret] is the password / token / cookies, kept encrypted on the phone ([ConnStore]). */
data class Conn(
    val id: String,
    val kind: String,
    val name: String,
    val host: String = "",
    val port: Int = 0,
    val user: String = "",
    val secret: String = "",
    /** the folder / share / channel / tree address */
    val path: String = "",
    /** kind's own settings (the host key fingerprint of SFTP, an SSH private key …) */
    val extra: String = "",
) {
    val k: RKind get() = RKind.of(kind)
    fun extraJson(): JSONObject = runCatching { JSONObject(extra) }.getOrDefault(JSONObject())
    fun withExtra(key: String, v: String) = copy(extra = extraJson().put(key, v).toString())
}

/** The saved connections, with their secrets sealed by a key of the phone's key store (they never leave the phone). */
object ConnStore {
    private const val KEY = "remote_conns"
    private const val ALIAS = "pulse_remote_v1"

    fun all(c: Context): List<Conn> = runCatching {
        val a = JSONArray(com.umutk.pulse.filesPrefs(c).getString(KEY, "[]"))
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            Conn(o.getString("id"), o.getString("kind"), o.optString("name"), o.optString("host"), o.optInt("port"), o.optString("user"),
                open(o.optString("secret")), o.optString("path"), o.optString("extra"))
        }
    }.getOrDefault(emptyList())

    fun save(c: Context, list: List<Conn>) {
        val a = JSONArray()
        list.forEach { x ->
            a.put(JSONObject().put("id", x.id).put("kind", x.kind).put("name", x.name).put("host", x.host).put("port", x.port).put("user", x.user)
                .put("secret", seal(x.secret)).put("path", x.path).put("extra", x.extra))
        }
        com.umutk.pulse.filesPrefs(c).edit().putString(KEY, a.toString()).apply()
    }

    fun put(c: Context, x: Conn) = save(c, all(c).filter { it.id != x.id } + x)
    fun remove(c: Context, id: String) = save(c, all(c).filter { it.id != id })

    private fun key(): javax.crypto.SecretKey {
        val ks = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? javax.crypto.SecretKey)?.let { return it }
        val g = javax.crypto.KeyGenerator.getInstance(android.security.keystore.KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        g.init(android.security.keystore.KeyGenParameterSpec.Builder(ALIAS, android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE).build())
        return g.generateKey()
    }

    private fun seal(s: String): String {
        if (s.isEmpty()) return ""
        return runCatching {
            val ci = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding"); ci.init(javax.crypto.Cipher.ENCRYPT_MODE, key())
            "g1:" + Base64.encodeToString(ci.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(ci.doFinal(s.toByteArray()), Base64.NO_WRAP)
        }.getOrDefault("")
    }

    private fun open(s: String): String {
        if (!s.startsWith("g1:")) return ""
        return runCatching {
            val p = s.split(":")
            val ci = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
            ci.init(javax.crypto.Cipher.DECRYPT_MODE, key(), javax.crypto.spec.GCMParameterSpec(128, Base64.decode(p[1], Base64.NO_WRAP)))
            String(ci.doFinal(Base64.decode(p[2], Base64.NO_WRAP)))
        }.getOrDefault("")
    }
}

/** Opens the connection's file system (network work: call off the main thread). [save] keeps what a kind learns on the way (a host key). */
fun openFs(ctx: Context, c: Conn, save: (Conn) -> Unit): RemoteFs = when (c.k) {
    RKind.SFTP -> SftpFs(c, save)
    RKind.SMB -> SmbFs(c)
    RKind.FTP, RKind.FTPS -> FtpFs(c, c.k == RKind.FTPS, save)
    RKind.DAV -> DavFs(c)
    RKind.SAF -> SafFs(ctx.applicationContext, c)
    RKind.GPHOTOS -> GPhotosFs(ctx.applicationContext, c)
    RKind.GDRIVE -> GDriveFs(ctx.applicationContext, c)
    RKind.TG -> TgFs(ctx.applicationContext, c)
    RKind.VNC -> throw java.io.IOException("VNC")
}

internal fun joinPath(dir: String, name: String) = if (dir.endsWith("/")) dir + name else "$dir/$name"

internal val PIC_EXT = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")
internal val VID_EXT = setOf("mp4", "mkv", "webm", "mov", "3gp", "avi", "m4v")
internal fun isPic(name: String) = name.substringAfterLast('.', "").lowercase() in PIC_EXT
internal fun isVid(name: String) = name.substringAfterLast('.', "").lowercase() in VID_EXT

/** Connections pinned to Files' side menu and home page; [openNow] is the one a pin asked to open (read once by [RemotePage]). */
object RemotePins {
    private const val KEY = "remote_pins"
    var openNow: String? = null
    var rev by androidx.compose.runtime.mutableIntStateOf(0)
    fun ids(c: Context): List<String> = com.umutk.pulse.filesPrefs(c).getString(KEY, "").orEmpty().split(',').filter { it.isNotBlank() }
    fun pinned(c: Context): List<Conn> { rev; val ids = ids(c); return ConnStore.all(c).filter { it.id in ids }.sortedBy { ids.indexOf(it.id) } }
    fun isPinned(c: Context, id: String) = id in ids(c)
    fun toggle(c: Context, id: String) {
        val l = ids(c).toMutableList(); if (!l.remove(id)) l += id
        com.umutk.pulse.filesPrefs(c).edit().putString(KEY, l.joinToString(",")).apply(); rev++
    }
}
