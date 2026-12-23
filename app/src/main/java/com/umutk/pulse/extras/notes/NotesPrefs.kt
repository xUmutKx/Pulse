package com.umutk.pulse.extras.notes

import android.content.Context
import androidx.compose.ui.graphics.Color
import java.security.MessageDigest
import java.security.SecureRandom

/** The notes app's own settings. Never Pulse's Cfg or Opt. */
object NotesPrefs {
    private fun sp(c: Context) = c.getSharedPreferences("notes_prefs", Context.MODE_PRIVATE)

    /** See-through page backgrounds (the look behind shows through). On by default. */
    fun transparent(c: Context) = sp(c).getBoolean("transparent", true)
    fun setTransparent(c: Context, on: Boolean) = sp(c).edit().putBoolean("transparent", on).apply()

    /** Photos go under the note (like Keep) instead of at the cursor. Off by default. */
    fun imagesAtEnd(c: Context) = sp(c).getBoolean("images_end", false)
    fun setImagesAtEnd(c: Context, on: Boolean) = sp(c).edit().putBoolean("images_end", on).apply()

    /** Folders made from the list's "new folder" button, kept even while they hold no note (path like "Ders/Matematik"). */
    fun extraFolders(c: Context): Set<String> = sp(c).getStringSet("extra_folders", emptySet()).orEmpty()
    fun addFolder(c: Context, path: String) {
        val p = path.trim().trim('/')
        if (p.isBlank()) return
        // the folder and its parents, so the tree in the side panel shows the whole path
        val parts = p.split('/').filter { it.isNotBlank() }
        val all = extraFolders(c).toMutableSet()
        for (i in 1..parts.size) all += parts.take(i).joinToString("/")
        sp(c).edit().putStringSet("extra_folders", all).apply()
    }

    enum class Sort(val en: String, val tr: String) { UPDATED("Last edited", "Son düzenleme"), CREATED("Created", "Oluşturulma"), TITLE("Title", "Başlık") }

    /** Paper colours for the editor surface; AUTO keeps the look's own panel colour. */
    data class Paper(val id: String, val en: String, val tr: String, val bg: Long, val ink: Long)
    val papers = listOf(
        Paper("auto", "Look", "Tema", 0, 0),
        Paper("cream", "Cream", "Krem", 0xFFFFF8E1, 0xFF3E2723),
        Paper("sepia", "Sepia", "Sepya", 0xFFF4E4C1, 0xFF4E342E),
        Paper("mint", "Mint", "Nane", 0xFFE0F2F1, 0xFF004D40),
        Paper("slate", "Slate", "Arduvaz", 0xFF263238, 0xFFECEFF1),
        Paper("night", "Night", "Gece", 0xFF000000, 0xFFE0E0E0),
    )

    /** Note colours: 0 is none; the others are the label colours. */
    val colors = listOf(0, 0xFFE57373.toInt(), 0xFFFFB74D.toInt(), 0xFFFFF176.toInt(), 0xFF81C784.toInt(), 0xFF64B5F6.toInt(), 0xFFBA68C8.toInt())

    fun sort(c: Context): Sort = Sort.values().firstOrNull { it.name == sp(c).getString("sort", null) } ?: Sort.UPDATED
    fun setSort(c: Context, s: Sort) = sp(c).edit().putString("sort", s.name).apply()

    fun reverse(c: Context) = sp(c).getBoolean("reverse", false)
    fun setReverse(c: Context, on: Boolean) = sp(c).edit().putBoolean("reverse", on).apply()

    fun grid(c: Context) = sp(c).getBoolean("grid", false)
    fun setGrid(c: Context, on: Boolean) = sp(c).edit().putBoolean("grid", on).apply()
    /** How the notes are laid out: "list" (one row each), "grid" (two columns of cards) or "book" (two columns of page-like cards). */
    fun view(c: Context): String = sp(c).getString("view", null) ?: if (grid(c)) "grid" else "list"
    fun setView(c: Context, v: String) = sp(c).edit().putString("view", v).putBoolean("grid", v != "list").apply()

    /** A black background for the notes (the paper stays as it is): the switch in the notes settings. */
    fun black(c: Context) = sp(c).getBoolean("black", false)
    fun setBlack(c: Context, on: Boolean) { sp(c).edit().putBoolean("black", on).apply(); NotesBg.black = on }
    fun groups(c: Context) = sp(c).getBoolean("groups", true)
    fun setGroups(c: Context, on: Boolean) = sp(c).edit().putBoolean("groups", on).apply()

    fun previews(c: Context) = sp(c).getBoolean("previews", true)
    fun setPreviews(c: Context, on: Boolean) = sp(c).edit().putBoolean("previews", on).apply()

    fun dates(c: Context) = sp(c).getBoolean("dates", true)
    fun setDates(c: Context, on: Boolean) = sp(c).edit().putBoolean("dates", on).apply()

    /** Text size of the editor and list previews, in sp. */
    fun fontSize(c: Context) = sp(c).getInt("font", 16)
    fun setFontSize(c: Context, sp: Int) = sp(c).edit().putInt("font", sp).apply()

    fun defaultColor(c: Context) = sp(c).getInt("defaultColor", 0)
    fun setDefaultColor(c: Context, argb: Int) = sp(c).edit().putInt("defaultColor", argb).apply()

    fun paper(c: Context): Paper = papers.firstOrNull { it.id == sp(c).getString("paper", "auto") } ?: papers[0]
    fun setPaper(c: Context, id: String) = sp(c).edit().putString("paper", id).apply()

    /** The lines printed on the paper, as in a notebook: none, ruled, squared or dotted (they scroll with the note and its ink). */
    val patterns = listOf(Triple("none", "None", "Yok"), Triple("lines", "Ruled", "Çizgili"), Triple("grid", "Squared", "Kareli"), Triple("dots", "Dotted", "Noktalı"))
    fun pattern(c: Context): String = sp(c).getString("pattern", "none") ?: "none"
    fun setPattern(c: Context, id: String) = sp(c).edit().putString("pattern", id).apply()

    /** A sum written with "=" is answered in the note, typed or by hand. */
    fun sums(c: Context) = sp(c).getBoolean("sums", true)
    fun setSums(c: Context, on: Boolean) = sp(c).edit().putBoolean("sums", on).apply()

    /** Keeps the screen out of screenshots and recents. */
    fun secure(c: Context) = sp(c).getBoolean("secure", false)
    fun docsMirror(c: Context) = sp(c).getBoolean("docs_mirror", true)
    fun setDocsMirror(c: Context, on: Boolean) = sp(c).edit().putBoolean("docs_mirror", on).apply()
    fun setSecure(c: Context, on: Boolean) = sp(c).edit().putBoolean("secure", on).apply()

    /** The notes file is AES-GCM encrypted with a Keystore key. */
    fun encrypted(c: Context) = sp(c).getBoolean("encrypted", false)
    fun setEncrypted(c: Context, on: Boolean) = sp(c).edit().putBoolean("encrypted", on).apply()

    fun hasPin(c: Context) = sp(c).contains("pinHash")
    fun setPin(c: Context, pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        sp(c).edit().putString("pinSalt", salt.joinToString("") { "%02x".format(it) }).putString("pinHash", hash(pin, salt)).apply()
    }
    fun checkPin(c: Context, pin: String): Boolean {
        val salt = sp(c).getString("pinSalt", null) ?: return false
        val bytes = ByteArray(salt.length / 2) { salt.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
        return hash(pin, bytes) == sp(c).getString("pinHash", null)
    }
    fun clearPin(c: Context) = sp(c).edit().remove("pinSalt").remove("pinHash").apply()

    private fun hash(pin: String, salt: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(salt + pin.toByteArray()).joinToString("") { "%02x".format(it) }

    /** Locked notes shown in this session; cleared when the editor closes the locked note. */
    val unlocked = HashSet<String>()

    /** A note colour as a Compose colour; 0 is no colour. */
    fun argb(v: Int): Color = if (v == 0) Color.Transparent else Color(v)
}

/** The notes background for this session (set from the settings and when the notes open): black, or the look's page colour. */
object NotesBg {
    @JvmStatic var black = false
}
