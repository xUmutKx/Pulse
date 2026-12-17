package com.umutk.pulse.extras.notes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.speech.tts.TextToSpeech
import java.io.File
import java.util.Locale
import java.util.UUID

/** Attachment files: images copied in, sketches and audio recorded here. Names keep their kind as a prefix (im_, sk_, au_). */
object NotesMedia {
    fun copyIn(c: Context, uri: Uri): String? {
        val mime = c.contentResolver.getType(uri).orEmpty()
        val ext = when { "png" in mime -> "png"; "webp" in mime -> "webp"; "gif" in mime -> "gif"; else -> "jpg" }
        val name = "im_${UUID.randomUUID()}.$ext"
        val out = File(NotesStore.attachments(c), name)
        return try {
            c.contentResolver.openInputStream(uri)?.use { i -> out.outputStream().use { i.copyTo(it) } } ?: return null
            name
        } catch (e: Exception) { out.delete(); null }
    }

    /** A decoded copy at half size, enough for the editor and the thumbnails. */
    fun image(c: Context, name: String): Bitmap? = runCatching {
        BitmapFactory.decodeFile(File(NotesStore.attachments(c), name).path, BitmapFactory.Options().apply { inSampleSize = 2 })
    }.getOrNull()

    /** A second copy of an attachment, so deleting one note never removes the file of its duplicate. */
    fun copyOf(c: Context, name: String): String? {
        val dir = NotesStore.attachments(c)
        val copy = "${name.substringBefore('_')}_${UUID.randomUUID()}.${name.substringAfterLast('.')}"
        return runCatching { File(dir, name).copyTo(File(dir, copy), overwrite = true); copy }.getOrNull()
    }

    fun remove(c: Context, name: String) { File(NotesStore.attachments(c), name).delete() }
    fun file(c: Context, name: String): File = File(NotesStore.attachments(c), name)
}

/** Records one audio attachment (AAC in an MP4 container). Start and stop are separate, and a failed stop drops the file. */
class NRecorder(private val c: Context) {
    private var recorder: MediaRecorder? = null
    private var file: File? = null

    fun start(): Boolean {
        val f = File(NotesStore.attachments(c), "au_${UUID.randomUUID()}.m4a")
        return try {
            @Suppress("DEPRECATION") val r = if (android.os.Build.VERSION.SDK_INT >= 31) MediaRecorder(c) else MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setOutputFile(f.path)
            r.prepare()
            r.start()
            recorder = r; file = f
            true
        } catch (e: Exception) { f.delete(); release(); false }
    }

    /** The file name of the finished recording, or null when it was too short to keep. */
    fun stop(): String? {
        val r = recorder ?: return null
        val f = file
        recorder = null; file = null
        return try { r.stop(); r.release(); f?.name } catch (e: Exception) { r.release(); f?.delete(); null }
    }

    fun release() {
        recorder?.let { runCatching { it.stop() }; it.release() }
        recorder = null; file = null
    }
}

/** Plays one audio attachment; [onEnd] runs when it finishes. */
class NPlayer(private val c: Context, private val name: String, private val onEnd: () -> Unit) {
    private var player: MediaPlayer? = null

    fun toggle(): Boolean {
        player?.let { stop(); return false }
        return try {
            val p = MediaPlayer()
            p.setDataSource(NotesMedia.file(c, name).path)
            p.setOnCompletionListener { stop(); onEnd() }
            p.prepare(); p.start()
            player = p
            true
        } catch (e: Exception) { false }
    }

    fun stop() { player?.let { runCatching { it.stop() }; it.release() }; player = null }
}

/** Reads a note aloud with the phone's text-to-speech engine. */
class NSpeaker(c: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false

    init {
        tts = com.umutk.pulse.Voice.make(c) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) tts?.language = Locale.getDefault()
        }
    }
    private val app = c.applicationContext

    fun speak(text: String) {
        val t = tts ?: return
        if (!ready || text.isBlank()) return
        com.umutk.pulse.Voice.prepare(app, t, com.umutk.pulse.Voice.localeOf(text))
        t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "note")
    }
    fun stop() { tts?.stop() }
    fun release() { tts?.stop(); tts?.shutdown(); tts = null; ready = false }
}

/**
 * A file linked into a note: the note keeps the file's address (not a copy), so the file stays where it is and opens from the note.
 * Stored as "fl|<address>|<name>" in the note's file list.
 */
object NotesFileLink {
    const val PREFIX = "fl|"
    fun make(c: Context, uri: Uri): String {
        runCatching { c.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        val name = runCatching {
            c.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cur -> if (cur.moveToFirst()) cur.getString(0) else null }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "file"
        return PREFIX + uri.toString() + "|" + name
    }
    fun uriOf(entry: String): Uri? = entry.removePrefix(PREFIX).substringBeforeLast('|').takeIf { it.isNotEmpty() }?.let { Uri.parse(it) }
    fun nameOf(entry: String): String = entry.substringAfterLast('|')
    fun open(c: Context, entry: String): Boolean {
        val uri = uriOf(entry) ?: return false
        val mime = c.contentResolver.getType(uri) ?: "*/*"
        val i = android.content.Intent(android.content.Intent.ACTION_VIEW).setDataAndType(uri, mime)
            .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { c.startActivity(android.content.Intent.createChooser(i, null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    }
}
