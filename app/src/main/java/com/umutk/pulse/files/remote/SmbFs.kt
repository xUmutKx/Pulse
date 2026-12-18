package com.umutk.pulse.files.remote

import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.SmbConfig
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.connection.Connection
import com.hierynomus.smbj.session.Session
import com.hierynomus.smbj.share.DiskShare
import java.io.IOException
import java.io.OutputStream
import java.util.EnumSet
import java.util.concurrent.TimeUnit

/**
 * A Windows / Samba share (SMB 2 and 3, smbj). [Conn.path] is "share" or "share/folder"; the user may be written "DOMAIN\user".
 * An empty user signs in as a guest.
 */
class SmbFs(private val c: Conn) : RemoteFs {
    private val client = SMBClient(SmbConfig.builder().withTimeout(30, TimeUnit.SECONDS).withSoTimeout(60, TimeUnit.SECONDS).build())
    private var conn: Connection? = null
    private var session: Session? = null
    private var share: DiskShare? = null
    private val shareName = c.path.trim('/', '\\').substringBefore('/').substringBefore('\\')
    override val home: String = "/" + c.path.trim('/', '\\').substringAfter('/', "").substringAfter('\\', "").replace('\\', '/')

    init {
        if (shareName.isBlank()) throw IOException(com.umutk.pulse.tr("Write the share's name in the folder field (for example: Public).", "Klasör alanına paylaşımın adını yaz (örneğin: Public)."))
        disk()
    }

    @Synchronized
    private fun disk(): DiskShare {
        share?.takeIf { it.isConnected }?.let { return it }
        runCatching { conn?.close() }
        val cn = client.connect(c.host, if (c.port > 0) c.port else 445)
        val dom = if (c.user.contains('\\')) c.user.substringBefore('\\') else null
        val u = c.user.substringAfter('\\')
        val auth = if (u.isBlank()) AuthenticationContext.guest() else AuthenticationContext(u, c.secret.toCharArray(), dom)
        val s = cn.authenticate(auth)
        conn = cn; session = s
        val d = s.connectShare(shareName) as? DiskShare ?: throw IOException(com.umutk.pulse.tr("$shareName is not a folder share", "$shareName bir klasör paylaşımı değil"))
        share = d
        return d
    }

    /** smbj's path: inside the share, with back slashes and no leading slash */
    private fun sp(p: String) = p.trim('/').replace('/', '\\')

    @Synchronized
    override fun list(path: String): List<REntry> = disk().list(sp(path)).mapNotNull { i ->
        val n = i.fileName
        if (n == "." || n == "..") return@mapNotNull null
        val dir = (i.fileAttributes and FileAttributes.FILE_ATTRIBUTE_DIRECTORY.value) != 0L
        REntry(n, joinPath(path, n), dir, if (dir) -1 else i.endOfFile, i.lastWriteTime.toEpochMillis(), video = isVid(n))
    }

    @Synchronized
    override fun read(e: REntry, out: OutputStream) {
        disk().openFile(sp(e.path), EnumSet.of(AccessMask.GENERIC_READ), null, SMB2ShareAccess.ALL, SMB2CreateDisposition.FILE_OPEN, null).use { f ->
            f.inputStream.use { it.copyTo(out, 1 shl 16) }
        }
    }

    @Synchronized
    override fun write(dir: String, up: Upload) {
        disk().openFile(sp(joinPath(dir, up.name)), EnumSet.of(AccessMask.GENERIC_WRITE), null, SMB2ShareAccess.ALL, SMB2CreateDisposition.FILE_OVERWRITE_IF, null).use { f ->
            f.outputStream.use { o -> up.open().use { it.copyTo(o, 1 shl 16) } }
        }
    }

    @Synchronized
    override fun delete(e: REntry) { if (e.dir) disk().rmdir(sp(e.path), true) else disk().rm(sp(e.path)) }

    @Synchronized override fun mkdir(dir: String, name: String) = disk().mkdir(sp(joinPath(dir, name)))

    @Synchronized
    override fun rename(e: REntry, name: String) {
        val to = sp(joinPath(parent(e.path) ?: "/", name))
        val acc = EnumSet.of(AccessMask.DELETE, AccessMask.GENERIC_READ)
        if (e.dir) disk().openDirectory(sp(e.path), acc, null, SMB2ShareAccess.ALL, SMB2CreateDisposition.FILE_OPEN, null).use { it.rename(to) }
        else disk().openFile(sp(e.path), acc, null, SMB2ShareAccess.ALL, SMB2CreateDisposition.FILE_OPEN, null).use { it.rename(to) }
    }

    @Synchronized
    override fun close() {
        runCatching { share?.close() }
        runCatching { session?.close() }
        runCatching { conn?.close() }
        runCatching { client.close() }
    }
}
