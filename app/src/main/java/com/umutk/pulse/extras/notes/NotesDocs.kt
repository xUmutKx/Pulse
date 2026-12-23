package com.umutk.pulse.extras.notes

import android.content.Context
import android.os.Build
import android.os.Environment
import java.io.File

/**
 * Keeps a readable copy of every note as a Markdown file in Documents/Pulse Notes, so the notes live as real files
 * (like Samsung Notes, but reachable by any file app) and survive a reinstall. The app's JSON stays the source of truth
 * for colours, pins, reminders, ink and locks; this is a plain-text mirror beside it.
 *
 * A locked note is not written out (its text would then be in the open); notes that already come from a linked folder
 * keep writing to their own file instead. The mirror runs only where Pulse may write the public Documents folder.
 */
object NotesDocs {
    /** Documents/Pulse Notes, or null when it cannot be written (no all-files access). */
    fun dir(c: Context): File? {
        if (!NotesPrefs.docsMirror(c)) return null
        if (Build.VERSION.SDK_INT >= 30 && !Environment.isExternalStorageManager()) return null
        if (Build.VERSION.SDK_INT < 30 && c.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED) return null
        return runCatching { File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Pulse Notes").apply { mkdirs() } }.getOrNull()?.takeIf { it.isDirectory }
    }

    private fun safe(s: String): String = s.ifBlank { "note" }.replace(Regex("[\\\\/:*?\"<>|\\n\\r\\t]"), " ").trim().take(60).ifBlank { "note" }

    /** The file of a note: its title, then its id, so a rename does not leave two files and two notes never clash. */
    private fun fileOf(dir: File, n: Note) = File(dir, "${safe(NotesStore.titleOf(n))} (${n.id.take(8)}).md")

    /** Writes out the notes that belong here and removes files of notes that are gone. Runs off the main thread. */
    fun mirror(c: Context, notes: List<Note>) {
        val dir = dir(c) ?: return
        runCatching {
            val mine = notes.filter { it.trashedAt == 0L && !it.locked && it.path.isBlank() }
            val keep = HashSet<String>()
            for (n in mine) {
                val f = fileOf(dir, n); keep += f.name
                val text = buildString { if (n.title.isNotBlank()) append("# ").append(n.title).append("\n\n"); append(n.body) }
                if (!f.exists() || f.lastModified() < n.updated - 1000 || runCatching { f.readText() }.getOrNull() != text) runCatching { f.writeText(text) }
            }
            // a note that was deleted or locked loses its file
            dir.listFiles().orEmpty().filter { it.isFile && it.name.endsWith(".md") && it.name !in keep && Regex(" \\([0-9a-f]{8}\\)\\.md$").containsMatchIn(it.name) }.forEach { it.delete() }
        }
    }

    /** True when the mirror can actually write (for the settings line). */
    fun ready(c: Context) = dir(c) != null
}
