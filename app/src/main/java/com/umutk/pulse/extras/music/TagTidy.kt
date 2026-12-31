package com.umutk.pulse.extras.music

import android.content.ContentValues
import android.content.Context
import android.provider.MediaStore

/**
 * "Hide what is in brackets" written into the songs themselves: a song of the phone whose title carries "(Official Video)", "[Lyrics]", "(2011 Remaster)" and the
 * like gets the clean title in its file (MP3: its ID3 tag), in the phone's music list and in the app, once. Each song is done once, so a title edited by hand
 * afterwards stays as it was written.
 */
object TagTidy {
    private val writer = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "tag-tidy").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } }

    /** [raw] without the words a video upload adds and without what stands in brackets; [raw] itself when nothing would be left. */
    fun clean(raw: String): String = TitleStyle.strip(stripVideoWords(raw)).trim().ifBlank { raw }

    /** The clean title for [raw] when the setting is on, else [raw]. */
    fun cleanIfOn(c: Context, raw: String): String = if (MusicSettings.hideBrackets(c)) clean(raw) else raw

    /** [list] with the clean titles at once; the files and the media list are written one after another in the background. */
    fun run(c: Context, list: List<Track>): List<Track> {
        val app = c.applicationContext
        if (!MusicSettings.hideBrackets(app)) return list
        val sp = app.getSharedPreferences("tag_tidy", Context.MODE_PRIVATE)
        val done = HashSet(sp.getStringSet("done", emptySet()).orEmpty())
        val todo = ArrayList<Pair<String, String>>()
        val out = list.map { t ->
            val raw = t.title
            if (raw.isNullOrBlank() || !t.path.startsWith("/") || t.path in done) return@map t
            val nice = clean(raw)
            if (nice == raw) return@map t
            todo += t.path to nice
            t.copy(title = nice)
        }
        if (todo.isEmpty()) return list
        done += todo.map { it.first }
        sp.edit().putStringSet("done", done).apply()
        writer.execute { todo.forEach { (path, title) -> runCatching { MusicTags.setTitle(app, path, title) } } }
        return out
    }

    /** The media list's own title of [path] (best effort: it may refuse files of other apps). */
    internal fun mediaTitle(c: Context, path: String, title: String) = runCatching {
        c.contentResolver.update(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, ContentValues().apply { put(MediaStore.Audio.Media.TITLE, title) }, "${MediaStore.Audio.Media.DATA}=?", arrayOf(path))
    }
}
