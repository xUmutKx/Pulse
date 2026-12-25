package com.umutk.pulse.files.root

import com.umutk.pulse.Shell
import java.io.File
import java.io.InputStream

/**
 * What Android refuses ("Permission denied") is done again through root, without asking anything: reading, copying, moving, renaming and making folders.
 * Without root every call answers as Android did.
 */
object RootDo {
    private fun ready(): Boolean { RootFs.ensureChecked(); return Shell.root == true }
    private fun q(p: String) = "'" + p.replace("'", "'\\''") + "'"
    /** Shared storage as root sees it: the folder beneath, past the layer that hides and refuses. */
    private fun real(p: String): String { val m = Regex("^/(?:storage/emulated|mnt/user/\\d+/emulated)/(\\d+)(/.*)?$").find(p) ?: return if (p == "/sdcard" || p.startsWith("/sdcard/")) "/data/media/0" + p.removePrefix("/sdcard") else p; return "/data/media/" + m.groupValues[1] + m.groupValues[2] }
    private fun shared(p: String) = real(p).startsWith("/data/media/")
    /** Runs [cmd] in the view that worked last, then in the others; true once it says so itself. */
    private fun ok(cmd: String): Boolean { for (m in listOf(Shell.rootMode) + (0 until Shell.ROOT_MODES).filter { it != Shell.rootMode }) if (Shell.runRoot("{ $cmd ; } && echo __OK", m).contains("__OK")) { Shell.rootMode = m; return true }; return false }
    /** Files root wrote into shared storage are given back to it, so that every app can use them as usual. */
    private fun give(p: String) = if (!shared(p) || "/Android/data" in p || "/Android/obb" in p) "true" else { val r = q(real(p)); "{ chown -R media_rw:media_rw $r; find $r -type d -exec chmod 2775 {} +; find $r -type f -exec chmod 664 {} +; restorecon -R $r; true; } >/dev/null 2>&1" }

    /** Opens [f]; what Android refuses is read through root. */
    fun read(f: File): InputStream = try { java.io.FileInputStream(File(f.path)) } catch (e: java.io.IOException) { if (!ready() || !ok("[ -f ${q(real(f.path))} ]")) throw e
        val p = ProcessBuilder(Shell.rootArgs("cat ${q(real(f.path))}", Shell.rootMode)).start(); runCatching { p.outputStream.close() }; Thread { runCatching { p.errorStream.readBytes() } }.start()
        object : java.io.FilterInputStream(p.inputStream) { override fun close() { runCatching { super.close() }; p.destroy() } } }

    /** The tree of [top], folders before what is in them; a folder Android does not list is listed through root. */
    fun walk(top: File): List<File> { val out = ArrayList<File>(); fun go(f: File) { out += f; if (!f.isDirectory || f !== top && runCatching { val d = f.parentFile!!.canonicalFile; File(d, f.name).path != f.canonicalPath }.getOrDefault(false)) return; val l = f.listFiles()?.toList() ?: if (ready()) com.umutk.pulse.features.exRootList(File(real(f.path))).map { com.umutk.pulse.features.exRootFile(File(f, it.name).path, it) } else emptyList(); l.forEach { go(it) } }; go(top); return out }

    /** Makes a file of shared storage readable again when it lost its owner (copied there by a root tool); true when it can be read now. */
    fun heal(f: File): Boolean { val p = File(f.path); if (p.canRead()) return true; if (!shared(f.path) || "/Android/" in f.path || !ready()) return false; ok(give(f.path)); return File(f.path).canRead() }

    fun copy(from: File, to: File): Boolean = ready() && ok("mkdir -p ${q(real(to.parent ?: "/"))} && cp -R ${q(real(from.path))} ${q(real(to.path))} && ${give(to.path)}")
    fun move(from: File, to: File): Boolean = File(from.path).renameTo(to) || ready() && ok("[ -e ${q(real(from.path))} ] && [ ! -e ${q(real(to.path))} ] && mv ${q(real(from.path))} ${q(real(to.path))} && ${give(to.path)}")
    fun mkdirs(d: File): Boolean = d.mkdirs() || !d.isDirectory && ready() && ok("mkdir -p ${q(real(d.path))} && ${give(d.path)}")
}
