package com.umutk.pulse.extras.music

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

/** A part of a song cut out and set as the ringtone, the notification or the alarm sound. The song itself is not changed. */
object RingtoneCut {
    fun canSet(c: Context) = Build.VERSION.SDK_INT < 23 || Settings.System.canWrite(c)

    fun askPermission(c: Context) {
        if (Build.VERSION.SDK_INT >= 23) runCatching {
            c.startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${c.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /** [type] is one of RingtoneManager.TYPE_*. Returns null when it worked, else the reason. */
    @androidx.annotation.OptIn(UnstableApi::class)
    suspend fun cut(c: Context, path: String, title: String, fromMs: Long, toMs: Long, type: Int): String? {
        val app = c.applicationContext
        val temp = File(app.cacheDir, "ringtone_cut.m4a").apply { delete() }
        val offset = Chapters.range(path)?.first ?: 0L
        val real = Chapters.real(path)
        val source = OfflineCache.uriFor(real) ?: if (real.contains("://")) Uri.parse(real) else Uri.fromFile(File(real))
        val failed: String? = withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { k ->
                val clip = MediaItem.ClippingConfiguration.Builder().setStartPositionMs(offset + fromMs).setEndPositionMs(offset + toMs).build()
                val item = EditedMediaItem.Builder(MediaItem.Builder().setUri(source).setClippingConfiguration(clip).build()).setRemoveVideo(true).build()
                val t = Transformer.Builder(app).setAudioMimeType(MimeTypes.AUDIO_AAC).addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) { if (k.isActive) k.resume(null) }
                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) { if (k.isActive) k.resume(exportException.message ?: "export") }
                }).build()
                runCatching { t.start(item, temp.path) }.onFailure { if (k.isActive) k.resume(it.message ?: "export") }
                k.invokeOnCancellation { runCatching { t.cancel() } }
            }
        }
        if (failed != null) return failed
        return withContext(Dispatchers.IO) {
            runCatching {
                val name = (title.replace(Regex("[\\\\/:*?\"<>|]"), " ").trim().take(60).ifEmpty { "ringtone" }) + " (${System.currentTimeMillis() % 100000}).m4a"
                val folder = when (type) {
                    RingtoneManager.TYPE_NOTIFICATION -> Environment.DIRECTORY_NOTIFICATIONS
                    RingtoneManager.TYPE_ALARM -> Environment.DIRECTORY_ALARMS
                    else -> Environment.DIRECTORY_RINGTONES
                }
                val v = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.TITLE, title)
                    put(MediaStore.MediaColumns.MIME_TYPE, "audio/mp4")
                    put(MediaStore.Audio.Media.IS_RINGTONE, type == RingtoneManager.TYPE_RINGTONE)
                    put(MediaStore.Audio.Media.IS_NOTIFICATION, type == RingtoneManager.TYPE_NOTIFICATION)
                    put(MediaStore.Audio.Media.IS_ALARM, type == RingtoneManager.TYPE_ALARM)
                    put(MediaStore.Audio.Media.IS_MUSIC, false)
                }
                if (Build.VERSION.SDK_INT >= 29) v.put(MediaStore.MediaColumns.RELATIVE_PATH, folder)
                else {
                    val dir = Environment.getExternalStoragePublicDirectory(folder).apply { mkdirs() }
                    val out = File(dir, name)
                    temp.copyTo(out, true)
                    v.put(MediaStore.MediaColumns.DATA, out.path)
                }
                val uri = app.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, v) ?: error("MediaStore")
                if (Build.VERSION.SDK_INT >= 29) app.contentResolver.openOutputStream(uri)!!.use { o -> temp.inputStream().use { it.copyTo(o) } }
                RingtoneManager.setActualDefaultRingtoneUri(app, type, uri)
                temp.delete()
                null
            }.getOrElse { it.message ?: it.javaClass.simpleName }
        }
    }
}
