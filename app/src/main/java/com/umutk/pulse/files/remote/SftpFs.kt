package com.umutk.pulse.files.remote

import com.jcraft.jsch.ChannelExec
import com.jcraft.jsch.ChannelSftp
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import java.io.IOException
import java.io.OutputStream

/**
 * SFTP over SSH (JSch). The server's host key is learnt the first time and checked every time after: a changed key stops the connection.
 * A private key (OpenSSH / PEM text) can stand in for the password. [exec] runs one command on the server (the SSH console).
 */
class SftpFs(private var c: Conn, private val save: (Conn) -> Unit) : RemoteFs {
    private val jsch = JSch()
    private var session: Session? = null
    private var ch: ChannelSftp? = null
    override val home: String

    init {
        val key = c.extraJson().optString("key")
        if (key.isNotBlank()) jsch.addIdentity("pulse", key.toByteArray(), null, c.secret.takeIf { it.isNotEmpty() }?.toByteArray())
        sftp()
        home = c.path.ifBlank { runCatching { ch!!.pwd() }.getOrDefault("/") }
    }

    @Synchronized
    private fun sftp(): ChannelSftp {
        ch?.takeIf { it.isConnected && session?.isConnected == true }?.let { return it }
        runCatching { session?.disconnect() }
        val s = jsch.getSession(c.user.ifBlank { "root" }, c.host, if (c.port > 0) c.port else 22)
        if (c.extraJson().optString("key").isBlank()) s.setPassword(c.secret)
        s.setConfig("StrictHostKeyChecking", "no")
        s.setConfig("PreferredAuthentications", "publickey,keyboard-interactive,password")
        s.setServerAliveInterval(20_000)
        s.connect(15_000)
        val fp = s.hostKey?.getFingerPrint(jsch).orEmpty()
        val known = c.extraJson().optString("hostkey")
        if (known.isNotEmpty() && fp.isNotEmpty() && known != fp) {
            s.disconnect()
            throw IOException(com.umutk.pulse.tr("The server's key has changed ($fp). If you expected this, remove the connection and add it again.",
                "Sunucunun anahtarı değişti ($fp). Bunu bekliyorsan bağlantıyı silip yeniden ekle."))
        }
        if (known.isEmpty() && fp.isNotEmpty()) { c = c.withExtra("hostkey", fp); save(c) }
        session = s
        val n = s.openChannel("sftp") as ChannelSftp
        n.connect(15_000)
        ch = n
        return n
    }

    @Synchronized
    override fun list(path: String): List<REntry> {
        val out = ArrayList<REntry>()
        @Suppress("UNCHECKED_CAST")
        val v = sftp().ls(path) as java.util.Vector<ChannelSftp.LsEntry>
        for (e in v) {
            val n = e.filename
            if (n == "." || n == "..") continue
            val p = joinPath(path, n)
            val a = e.attrs
            val dir = a.isDir || (a.isLink && runCatching { sftp().stat(p).isDir }.getOrDefault(false))
            out += REntry(n, p, dir, if (dir) -1 else a.size, a.mTime * 1000L, video = isVid(n))
        }
        return out
    }

    @Synchronized override fun read(e: REntry, out: OutputStream) = sftp().get(e.path, out)
    @Synchronized override fun write(dir: String, up: Upload) { up.open().use { sftp().put(it, joinPath(dir, up.name)) } }
    @Synchronized override fun mkdir(dir: String, name: String) = sftp().mkdir(joinPath(dir, name))
    @Synchronized override fun rename(e: REntry, name: String) = sftp().rename(e.path, joinPath(parent(e.path) ?: "/", name))

    @Synchronized
    override fun delete(e: REntry) {
        if (!e.dir) { sftp().rm(e.path); return }
        list(e.path).forEach { delete(it) }
        sftp().rmdir(e.path)
    }

    /** Runs [cmd] on the server; what it prints (standard output and errors) and its exit code. */
    fun exec(cmd: String, cwd: String?): Pair<String, Int> {
        val s = synchronized(this) { sftp(); session!! }
        val x = s.openChannel("exec") as ChannelExec
        x.setCommand(if (cwd.isNullOrBlank()) cmd else "cd '" + cwd.replace("'", "'\\''") + "' && " + cmd)
        val buf = java.io.ByteArrayOutputStream()
        x.setOutputStream(buf)
        x.setErrStream(buf)
        x.connect(15_000)
        val until = System.currentTimeMillis() + 120_000
        while (!x.isClosed && System.currentTimeMillis() < until) Thread.sleep(60)
        val code = x.exitStatus
        x.disconnect()
        return buf.toString("UTF-8") to code
    }

    @Synchronized
    override fun close() {
        runCatching { ch?.disconnect() }
        runCatching { session?.disconnect() }
    }
}
