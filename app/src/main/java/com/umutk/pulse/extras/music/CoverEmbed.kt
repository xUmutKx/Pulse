package com.umutk.pulse.extras.music

import android.content.Context
import android.media.MediaMetadataRetriever
import com.umutk.pulse.extras.music.poweramp.PowerampCovers
import java.io.File

/**
 * Writes a song's saved cover into the mp3 itself, with a way back at every step: the first song is tried on a copy (a failure there stops the whole run), every song is
 * copied aside before it is touched, and afterwards the file must still play for as long as before and must hold the picture; if not, the copy goes back over it.
 */
object CoverEmbed {
    private fun duration(f: File): Long = runCatching {
        val r = MediaMetadataRetriever()
        try { r.setDataSource(f.path); r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: -1L } finally { r.release() }
    }.getOrDefault(-1L)

    private fun hasPicture(f: File): Boolean = runCatching {
        val r = MediaMetadataRetriever()
        try { r.setDataSource(f.path); r.embeddedPicture != null } finally { r.release() }
    }.getOrDefault(false)

    /** Mp3 files that have a saved cover picture but no picture of their own. */
    fun candidates(c: Context, tracks: List<Track>): List<Track> = tracks.filter {
        !it.path.startsWith("http") && (it.path.endsWith(".mp3", true) || it.path.endsWith(".flac", true)) && File(it.path).canWrite() && PowerampCovers.jpgOf(c, it.path) != null && embeddedArt(c, it.path) == null
    }

    private fun put(f: File, jpg: File): Boolean {
        // a song that has a picture already gets it replaced: the file may then be smaller than before
        val had = hasPicture(f)
        val before = duration(f); val sizeBefore = f.length()
        // an MP3 takes it in its ID3 tag, a FLAC as its front-cover picture block
        val took = if (f.name.endsWith(".flac", true)) com.umutk.pulse.extras.lyrics.FlacTags.putCover(f.path, jpg.readBytes()) else Id3Frames.putFrame(f.path, "APIC", Id3Frames.coverBody(jpg.readBytes()))
        if (!took) return false
        val after = duration(f)
        return hasPicture(f) && (had || f.length() >= sizeBefore) && (before < 0 || (after >= 0 && kotlin.math.abs(after - before) <= 1500))
    }

    /**
     * The cover saved for [path] in the app (picked, found online, made) goes into the song itself; once it is in and checked the app's copy goes,
     * so the cover lives with the song. Only MP3s that can be written: any other song keeps the app's copy. True when the song took it.
     */
    fun embedSaved(c: Context, path: String): Boolean {
        if (path.contains("://") || !(path.endsWith(".mp3", true) || path.endsWith(".flac", true)) || !File(path).canWrite()) return false
        if (PowerampCovers.jpgOf(c, path) == null) return false
        if (!embed(c, Track(path))) return false
        // only this song lets go of the picture: other songs of the album may still point to the same file
        PowerampCovers.forget(c, path)
        forgetArt(path)
        runCatching { android.media.MediaScannerConnection.scanFile(c.applicationContext, arrayOf(path), null, null) }
        return true
    }

    /** Every MP3 of [tracks] that has a cover saved in the app: the cover goes into the song (see [embedSaved]). Returns how many moved. */
    fun moveSaved(c: Context, tracks: List<Track>): Int = tracks.count { t -> PowerampCovers.jpgOf(c, t.path) != null && runCatching { embedSaved(c, t.path) }.getOrDefault(false) }

    /** Tries the whole thing on a copy of one song; true when the copy came out right. */
    fun rehearse(c: Context, t: Track): Boolean = runCatching {
        val jpg = PowerampCovers.jpgOf(c, t.path) ?: return false
        val dir = File(c.cacheDir, "embed_test").apply { deleteRecursively(); mkdirs() }
        val copy = File(dir, "test." + t.path.substringAfterLast('.', "mp3").lowercase()); File(t.path).copyTo(copy, overwrite = true)
        val ok = put(copy, jpg)
        dir.deleteRecursively()
        ok
    }.getOrDefault(false)

    /** One song: true when the picture is in and checked, false when nothing changed (the copy was put back if the file had been touched). */
    fun embed(c: Context, t: Track): Boolean {
        val f = File(t.path); val jpg = PowerampCovers.jpgOf(c, t.path) ?: return false
        val bak = File(com.umutk.pulse.BigFiles.dir(c, "cover_backup"), "${f.name}.bak").apply { parentFile?.mkdirs() }
        return runCatching {
            f.copyTo(bak, overwrite = true)
            if (bak.length() != f.length()) { bak.delete(); return false }
            if (put(f, jpg)) { bak.delete(); forgetArt(t.path); true }
            else { bak.copyTo(f, overwrite = true); bak.delete(); false }
        }.getOrElse { if (bak.isFile && bak.length() > 0) runCatching { bak.copyTo(f, overwrite = true); bak.delete() }; false }
    }
}
