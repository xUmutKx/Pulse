package com.umutk.pulse.features

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.umutk.pulse.tr
import java.io.File

/**
 * Files and folders locked against deletion (a held Delete asks to lock or unlock them). A locked item cannot be deleted or sent to the
 * bin from anywhere in Pulse, and a folder that holds one (or that is locked itself, with everything in it) cannot be deleted either.
 * It still opens, moves and renames as usual: Pulse's own moves and renames carry the lock along, and the file's inode finds it again
 * after a rename by another app. Other apps can still delete it: Android gives no app a way to stop that.
 *
 * Kept in the Files app's own preferences ("ex_keep", one "path|dev:inode" per item); both processes (Pulse and Files) read it again
 * before every check, so a lock made in one holds in the other at once.
 */
object FilesKeep {
    private const val KEY = "ex_keep"
    @Volatile private var app: Context? = null
    /** path → "dev:inode" ("" when the system did not say). Read again before every delete check. */
    @Volatile private var ids: Map<String, String> = emptyMap()
    /** The locked paths, for the padlocks of the lists (a state, so a lock or unlock redraws them at once). */
    var paths by mutableStateOf(emptySet<String>())
        private set
    /** Locked paths that are no longer there (moved or renamed outside Pulse): only then is a listed file's inode read. */
    @Volatile private var lost: Map<String, String> = emptyMap()

    fun init(c: Context) { if (app == null) app = c.applicationContext; load() }

    private fun sp(): android.content.SharedPreferences? = app?.let { com.umutk.pulse.filesPrefs(it) }

    /** Reads the locks again (the other process may have changed them). */
    fun load() {
        val set = runCatching { sp()?.getStringSet(KEY, null) }.getOrNull().orEmpty()
        val m = LinkedHashMap<String, String>()
        set.forEach { e -> val p = e.substringBeforeLast('|'); if (p.isNotEmpty()) m[p] = if ('|' in e) e.substringAfterLast('|') else "" }
        ids = m
        lost = m.filter { (p, id) -> id.isNotEmpty() && !File(p).exists() }
        if (paths != m.keys) paths = m.keys.toSet()
    }

    private fun save(m: Map<String, String>) {
        ids = m
        lost = m.filter { (p, id) -> id.isNotEmpty() && !File(p).exists() }
        paths = m.keys.toSet()
        sp()?.edit()?.putStringSet(KEY, m.map { (p, id) -> "$p|$id" }.toSet())?.commit()
    }

    private fun idOf(f: File): String = runCatching { val st = android.system.Os.lstat(f.path); "${st.st_dev}:${st.st_ino}" }.getOrDefault("")

    /** The locked entry for [f] itself: its path, or (when a locked path went missing) the same inode at its new place, which then becomes its path. */
    private fun entry(f: File): String? {
        if (f.path in ids) return f.path
        val l = lost
        if (l.isEmpty()) return null
        val id = idOf(f).takeIf { it.isNotEmpty() } ?: return null
        val was = l.entries.firstOrNull { it.value == id }?.key ?: return null
        // found again after a rename or move outside Pulse: the lock moves to the new path
        save(LinkedHashMap(ids).apply { remove(was); put(f.path, id) })
        return f.path
    }

    /** [f] is locked itself (for the padlock on its row). */
    fun isKept(f: File): Boolean = entry(f) != null

    /** Why [f] cannot be deleted: it is locked, it sits inside a locked folder, or it is a folder holding a locked item. */
    fun blocks(f: File): Boolean {
        if (ids.isEmpty()) return false
        if (entry(f) != null) return true
        val p = f.path
        return ids.keys.any { k -> p.startsWith("$k/") || k.startsWith("$p/") }
    }

    /** The items of [files] that must stay (the locks are read again first). */
    fun blocked(files: Collection<File>): List<File> {
        if (app != null) load()
        if (ids.isEmpty()) return emptyList()
        return files.filter { blocks(it) }
    }

    /** All of [files] locked already: the held Delete offers to unlock them. */
    fun allKept(files: Collection<File>): Boolean { load(); return files.isNotEmpty() && files.all { isKept(it) } }

    /** Locks [files], or unlocks them when they are all locked. Returns the note to show. */
    fun toggle(c: Context, files: Collection<File>): String {
        init(c)
        val m = LinkedHashMap(ids)
        return if (files.all { entry(it) != null }) {
            files.forEach { m.remove(it.path) }; save(m)
            if (files.size == 1) tr("Unlocked", "Kilit açıldı") else tr("${files.size} unlocked", "${files.size} öğenin kilidi açıldı")
        } else {
            files.forEach { m[it.path] = idOf(it) }; save(m)
            if (files.size == 1) tr("Locked: cannot be deleted", "Kilitlendi: silinemez") else tr("${files.size} locked: cannot be deleted", "${files.size} öğe kilitlendi: silinemez")
        }
    }

    /** A move or rename inside Pulse: the lock of [from] (and of anything locked under it) goes to [to]. */
    fun moved(from: File, to: File) {
        if (ids.isEmpty()) return
        val a = from.path; val b = to.path
        if (ids.keys.none { it == a || it.startsWith("$a/") }) return
        val m = LinkedHashMap<String, String>()
        ids.forEach { (p, id) -> m[if (p == a) b else if (p.startsWith("$a/")) b + p.removePrefix(a) else p] = id }
        // a move across storage makes a new file: its own inode from now on
        m[b]?.let { if (it.isNotEmpty()) m[b] = idOf(to).ifEmpty { it } }
        save(m)
    }

    /** The note for items that were left in place because they are locked. */
    fun note(n: Int): String = if (n == 1) tr("Locked: not deleted", "Kilitli: silinmedi") else tr("$n locked, not deleted", "$n kilitli öğe silinmedi")
}

/** A small padlock on a file or folder locked against deletion (top left of its icon; the bottom right is the type and folder-lock badge). */
@Composable
fun KeepBadge(f: File, size: Dp = 14.dp, modifier: Modifier = Modifier) {
    if (f.path !in FilesKeep.paths && !FilesKeep.isKept(f)) return
    val shape = if (com.umutk.pulse.T.material) CircleShape else RoundedCornerShape(2.dp)
    Box(modifier.size(size).clip(shape).background(com.umutk.pulse.Look.accent), contentAlignment = Alignment.Center) { FilesIc("lock", Color.White, size * .66f) }
}

/** The question of a held Delete: lock the items against deletion, or unlock them when they are all locked already. */
@Composable
fun KeepAskDialog(files: List<File>, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val unlock = androidx.compose.runtime.remember(files) { FilesKeep.allKept(files) }
    val what = files.singleOrNull()?.name ?: tr("${files.size} items", "${files.size} öğe")
    com.umutk.pulse.WinAlert(onDismissRequest = onDismiss, iconKey = "lock",
        title = { androidx.compose.material3.Text(if (unlock) tr("Unlock $what?", "$what kilidi açılsın mı?") else tr("Lock $what?", "$what kilitlensin mi?"), color = com.umutk.pulse.T.text) },
        text = { androidx.compose.material3.Text(if (unlock) tr("It can be deleted again.", "Yeniden silinebilir.") else tr("It cannot be deleted while locked.", "Kilitliyken silinemez."), color = com.umutk.pulse.T.text) },
        confirmButton = { com.umutk.pulse.PButton(if (unlock) tr("Unlock", "Kilidi aç") else tr("Lock", "Kilitle")) { onDone(FilesKeep.toggle(ctx, files)) } },
        dismissButton = { com.umutk.pulse.PButton(tr("Cancel", "İptal")) { onDismiss() } })
}
