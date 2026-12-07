package com.umutk.pulse.features

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import java.io.File

/**
 * Locked folders of Pulse Files: any folder can be locked. A locked folder asks for the fingerprint, face or screen lock before it
 * opens, its contents are left out of searches (the folder itself shows with a padlock), and it gets a ".nomedia" so galleries and
 * players do not list what is in it. Opened ones stay open until the app goes to the background.
 */
object FilesLock {
    private const val AUTH = android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG or android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
    var locked by mutableStateOf(emptySet<String>())
    /** The ".nomedia" files Pulse made when locking (removed again on unlock; one that was there before is left). */
    private var madeNm = emptySet<String>()
    var open by mutableStateOf(emptySet<String>())
    private var loaded = false
    private fun sp(c: Context) = com.umutk.pulse.filesPrefs(c)

    fun load(c: Context) {
        if (loaded) return
        loaded = true
        locked = sp(c).getStringSet("ex_locked", emptySet())?.toSet() ?: emptySet()
        madeNm = sp(c).getStringSet("ex_locked_nm", emptySet())?.toSet() ?: emptySet()
    }
    private fun save(c: Context) = sp(c).edit().putStringSet("ex_locked", locked).putStringSet("ex_locked_nm", madeNm).apply()

    fun isLocked(path: String) = path in locked
    /** The locked folder that holds [path] (or is it) and is not open now; null: free to show. */
    fun gate(path: String): String? = locked.firstOrNull { l -> (path == l || path.startsWith("$l/")) && l !in open }
    fun hiddenFromSearch(f: File): Boolean = gate(f.path)?.let { it != f.path } ?: false
    fun relock() { open = emptySet() }

    fun toggle(c: Context, dir: File): String {
        load(c)
        val p = dir.path
        val nm = File(dir, ".nomedia")
        fun rescan() = runCatching { android.media.MediaScannerConnection.scanFile(c, arrayOf(p), null, null) }
        return if (p in locked) {
            locked = locked - p; open = open - p
            if (nm.path in madeNm) { nm.delete(); madeNm = madeNm - nm.path }
            save(c); rescan(); tr("Unlocked", "Kilit açıldı")
        } else {
            if (!nm.exists() && runCatching { nm.createNewFile() }.getOrDefault(false)) madeNm = madeNm + nm.path
            locked = locked + p; save(c); rescan(); tr("Locked", "Kilitlendi")
        }
    }

    /** The folder to move into when none is locked yet: "Locked" at the top of the storage, locked at once. */
    fun defaultBox(c: Context): File {
        load(c)
        locked.map(::File).firstOrNull { it.isDirectory }?.let { return it }
        val d = File(android.os.Environment.getExternalStorageDirectory(), "Locked").apply { mkdirs() }
        if (d.path !in locked) toggle(c, d)
        return d
    }

    fun moveInto(c: Context, f: File, box: File): String {
        val t = File(box, f.name).let { var x = it; var n = 2; while (x.exists()) { x = File(box, "${f.nameWithoutExtension} ($n)${if (f.extension.isEmpty()) "" else "." + f.extension}"); n++ }; x }
        val ok = f.renameTo(t) || runCatching { if (f.isDirectory) { f.copyRecursively(t); f.deleteRecursively() } else { f.copyTo(t); f.delete() } }.getOrDefault(false)
        if (ok) runCatching { android.media.MediaScannerConnection.scanFile(c, arrayOf(f.path, t.path), null, null) }
        return if (ok) tr("Moved to ${box.name}", "${box.name} klasörüne taşındı") else tr("Not moved", "Taşınmadı")
    }

    /** Asks for the fingerprint, face or screen lock, then opens [lockedPath]. A phone with no lock at all opens it (nothing to ask). */
    fun ask(c: Context, lockedPath: String, then: () -> Unit) {
        val ok = { open = open + lockedPath; then() }
        if (android.os.Build.VERSION.SDK_INT < 30 || c.getSystemService(android.hardware.biometrics.BiometricManager::class.java)?.canAuthenticate(AUTH) != android.hardware.biometrics.BiometricManager.BIOMETRIC_SUCCESS) { ok(); return }
        val prompt = android.hardware.biometrics.BiometricPrompt.Builder(c).setTitle(File(lockedPath).name).setAllowedAuthenticators(AUTH).build()
        prompt.authenticate(android.os.CancellationSignal(), c.mainExecutor, object : android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: android.hardware.biometrics.BiometricPrompt.AuthenticationResult) { ok() }
        })
    }
}

/** A small padlock over a locked folder's icon. */
@Composable
fun LockBadge(f: File, size: Dp = 16.dp, modifier: Modifier = Modifier) {
    if (!FilesLock.isLocked(f.path)) return
    Box(modifier.size(size).clip(CircleShape).background(Color.Black.copy(alpha = .75f)), contentAlignment = Alignment.Center) { PIcon("lock", Color.White, size * .66f) }
}

/** How a file or folder is hidden: 0 Pulse Files only (name kept), 1 galleries and players (".nomedia", name kept), 2 every app (a dot before the name). */
fun exHideState(f: File): Int = when {
    f.name.startsWith(".") -> 2
    (f.isDirectory && File(f, ".nomedia").exists() && !FilesLock.isLocked(f.path)) || (f.parentFile?.let { it.name == ".hidden" && File(it, ".nomedia").exists() } == true) -> 1
    f.path in FilesPrefs.appHidden -> 0
    else -> -1
}

/** Hides [f] the [mode] way (see [exHideState]); -1 shows it again, whichever way it was hidden. Returns the note to show. */
fun exHide(c: Context, f: File, mode: Int): String {
    fun rescan(vararg p: String) = runCatching { android.media.MediaScannerConnection.scanFile(c, arrayOf(*p), null, null) }
    var cur = f
    // whatever way it was hidden is undone first
    if (cur.path in FilesPrefs.appHidden) { FilesPrefs.appHidden = FilesPrefs.appHidden - cur.path; FilesPrefs.save(c) }
    if (cur.name.startsWith(".")) { val t = File(cur.parentFile, cur.name.removePrefix(".")); if (!t.exists() && cur.renameTo(t)) cur = t }
    if (cur.isDirectory && !FilesLock.isLocked(cur.path)) File(cur, ".nomedia").takeIf { it.exists() }?.delete()
    cur.parentFile?.takeIf { it.name == ".hidden" && File(it, ".nomedia").exists() }?.let { box -> val back = File(box.parentFile, cur.name); if (!back.exists() && cur.renameTo(back)) cur = back }
    when (mode) {
        0 -> { FilesPrefs.appHidden = FilesPrefs.appHidden + cur.path; FilesPrefs.save(c) }
        1 -> if (cur.isDirectory) runCatching { File(cur, ".nomedia").createNewFile() } else {
            val box = File(cur.parentFile, ".hidden"); box.mkdirs(); runCatching { File(box, ".nomedia").createNewFile() }
            val t = File(box, cur.name); if (!t.exists() && cur.renameTo(t)) { rescan(f.path); cur = t }
        }
        2 -> { val t = File(cur.parentFile, "." + cur.name); if (!t.exists() && cur.renameTo(t)) { rescan(f.path); cur = t } }
    }
    rescan(cur.path)
    return if (mode < 0) tr("Shown", "Gösterildi") else tr("Hidden", "Gizlendi")
}
