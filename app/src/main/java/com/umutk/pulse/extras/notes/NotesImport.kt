package com.umutk.pulse.extras.notes

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.UUID
import java.util.zip.ZipInputStream

/**
 * Notes brought in from other apps, into Pulse Notes.
 * - Google Keep: its Google Takeout export (the .zip, or the .json files in it): title, text, check lists, pin, colour and date are kept; trashed notes are left out.
 * - Samsung Notes: its own .sdocx files (text, handwriting, pictures and recordings; see SamsungNotesImport), and everything at once through root.
 * - Others: notes saved as text files (.txt / .md), or shared as text to "Pulse Notes" (Keep and Samsung Notes both share a note as text).
 */
object NotesImport {
    private val keepColors = mapOf(
        "RED" to 0xFFF28B82.toInt(), "ORANGE" to 0xFFFBBC04.toInt(), "YELLOW" to 0xFFFFF475.toInt(), "GREEN" to 0xFFCCFF90.toInt(), "TEAL" to 0xFFA7FFEB.toInt(),
        "BLUE" to 0xFFCBF0F8.toInt(), "CERULEAN" to 0xFFAECBFA.toInt(), "PURPLE" to 0xFFD7AEFB.toInt(), "PINK" to 0xFFFDCFE8.toInt(), "BROWN" to 0xFFE6C9A8.toInt(), "GRAY" to 0xFFE8EAED.toInt(),
    )

    /** A Keep note (one Takeout .json), or null when it is trashed or not a Keep note. */
    fun keep(json: String, folder: String): Note? = runCatching {
        val o = JSONObject(json)
        if (!o.has("textContent") && !o.has("listContent") && !o.has("title")) return null
        if (o.optBoolean("isTrashed")) return null
        val list = o.optJSONArray("listContent")?.let { a -> (0 until a.length()).joinToString("\n") { i -> val it = a.getJSONObject(i); (if (it.optBoolean("isChecked")) "- [x] " else "- [ ] ") + it.optString("text") } }
        val body = listOfNotNull(o.optString("textContent").takeIf { it.isNotBlank() }, list).joinToString("\n")
        val t = o.optLong("userEditedTimestampUsec").let { if (it > 0) it / 1000 else System.currentTimeMillis() }
        val created = o.optLong("createdTimestampUsec").let { if (it > 0) it / 1000 else t }
        Note(UUID.randomUUID().toString(), o.optString("title"), body, t, created, pinned = o.optBoolean("isPinned"), color = keepColors[o.optString("color")] ?: 0, folder = folder)
            .takeIf { it.title.isNotBlank() || it.body.isNotBlank() }
    }.getOrNull()

    /** A note from plain text: the first line is its title when the text has more than one line. */
    fun text(s: String, name: String?, folder: String): Note? {
        val t = s.replace("\r\n", "\n").trim()
        if (t.isEmpty()) return null
        val lines = t.lines()
        val title = name?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: if (lines.size > 1 && lines[0].length <= 80) lines[0] else ""
        val body = if (name == null && title.isNotEmpty()) lines.drop(1).joinToString("\n").trim() else t
        val now = System.currentTimeMillis()
        return Note(UUID.randomUUID().toString(), title, body, now, folder = folder)
    }

    private fun nameOf(c: Context, u: Uri): String = runCatching {
        c.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
    }.getOrNull() ?: u.lastPathSegment.orEmpty()

    /** The notes in the picked files (zips are opened and read inside). */
    fun read(c: Context, uris: List<Uri>): List<Note> {
        val out = ArrayList<Note>()
        val sdocx = ArrayList<Pair<String, ByteArray>>()
        fun one(name: String, bytes: ByteArray) {
            val low = name.lowercase()
            when {
                low.endsWith(".sdocx") -> sdocx += name to bytes
                low.endsWith(".json") -> keep(String(bytes, Charsets.UTF_8), "Keep")?.let(out::add)
                low.endsWith(".txt") || low.endsWith(".md") -> text(String(bytes, Charsets.UTF_8), name.substringAfterLast('/'), "Imported")?.let(out::add)
            }
        }
        uris.forEach { u ->
            val name = nameOf(c, u)
            runCatching {
                c.contentResolver.openInputStream(u)?.use { ins ->
                    if (name.lowercase().endsWith(".zip")) ZipInputStream(ins).use { z ->
                        var e = z.nextEntry
                        while (e != null) { if (!e.isDirectory) one(e.name, z.readBytes()); e = z.nextEntry }
                    } else one(name, ins.readBytes())
                }
            }
        }
        // Samsung Notes files: read into notes, the originals kept in Pulse
        if (sdocx.isNotEmpty()) out += SamsungNotesImport.fromPicked(c, sdocx, Sdocx.paperWidth(c)).notes
        return out
    }

    /** Adds [notes] to Pulse Notes; false when the notes are encrypted (then the app itself has to be opened). */
    fun add(c: Context, notes: List<Note>): Boolean {
        if (notes.isEmpty()) return true
        if (NotesPrefs.encrypted(c)) return false
        NotesStore.save(c, notes + NotesStore.load(c))
        return true
    }
}

/**
 * The small window that brings notes in: picks files (a Keep Takeout .zip or .json, text files from Samsung Notes and others),
 * or takes the text another app shares to "Pulse Notes". The keyboard's Notes panel opens it, since a keyboard cannot pick files itself.
 */
class NotesImportActivity : ComponentActivity() {
    private val pick = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris -> if (uris.isEmpty()) finish() else done { NotesImport.read(this, uris) } }

    private fun done(get: () -> List<Note>) {
        lifecycleScope.launch {
            val notes = withContext(Dispatchers.IO) { runCatching(get).getOrDefault(emptyList()) }
            val ok = withContext(Dispatchers.IO) { runCatching { NotesImport.add(this@NotesImportActivity, notes) }.getOrDefault(false) }
            Toast.makeText(this@NotesImportActivity, when {
                !ok -> tr("The notes are locked: open Notes first", "Notlar kilitli: önce Notlar'ı aç")
                notes.isEmpty() -> tr("No notes found", "Not bulunamadı")
                else -> tr("${notes.size} notes added", "${notes.size} not eklendi")
            }, Toast.LENGTH_LONG).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        val i = intent
        when (i?.action) {
            Intent.ACTION_SEND -> {
                val s = i.getStringExtra(Intent.EXTRA_TEXT)
                val subject = i.getStringExtra(Intent.EXTRA_SUBJECT)
                @Suppress("DEPRECATION") val stream = i.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                when {
                    !s.isNullOrBlank() -> done { listOfNotNull(NotesImport.text(s, null, "")?.let { n -> if (!subject.isNullOrBlank() && n.title.isEmpty()) n.copy(title = subject) else n }) }
                    stream != null -> done { NotesImport.read(this, listOf(stream)) }
                    else -> finish()
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                @Suppress("DEPRECATION") val list = i.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
                val texts = runCatching { i.getCharSequenceArrayListExtra(Intent.EXTRA_TEXT).orEmpty().map { it.toString() } }.getOrDefault(emptyList())
                done { NotesImport.read(this, list) + texts.mapNotNull { NotesImport.text(it, null, "") } }
            }
            else -> try { pick.launch(arrayOf("application/zip", "application/json", "text/plain", "text/markdown", "application/octet-stream")) } catch (_: Exception) { finish() }
        }
    }
}
