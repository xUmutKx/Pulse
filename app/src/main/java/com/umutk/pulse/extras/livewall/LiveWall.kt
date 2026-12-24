package com.umutk.pulse.extras.livewall

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PHead
import com.umutk.pulse.T
import com.umutk.pulse.tr
import org.json.JSONObject
import java.io.File

/**
 * Live wallpaper from a video (mp4, webm, mkv ...), a GIF or animated WebP, a still picture, or a Wallpaper Engine / Steam Workshop folder
 * (its project.json says which file plays; a video project plays as it is, a web or scene project shows its preview picture, as those need
 * Wallpaper Engine's own player). The picked file is copied into Pulse's own folder, so it keeps playing whatever happens to the original.
 */
object LiveWall {
    private fun p(c: Context) = c.getSharedPreferences("livewall", Context.MODE_PRIVATE)
    fun kind(c: Context): String = p(c).getString("kind", "") ?: ""      // "video", "anim", "image" or ""
    fun file(c: Context): File? = p(c).getString("path", null)?.let { File(it) }?.takeIf { it.isFile }
    fun title(c: Context): String = p(c).getString("title", "") ?: ""
    fun clear(c: Context) { file(c)?.delete(); p(c).edit().clear().apply(); WallStamp.bump() }

    /** Changes when the picture changes, so a running wallpaper starts the new one. */
    object WallStamp { @Volatile var n = 0; fun bump() { n++ } }

    private fun kindOf(name: String, mime: String?): String {
        val e = name.substringAfterLast('.', "").lowercase()
        return when {
            e in setOf("mp4", "webm", "mkv", "mov", "3gp", "m4v", "avi") || mime?.startsWith("video/") == true -> "video"
            e in setOf("gif", "webp", "apng") -> "anim"
            e in setOf("jpg", "jpeg", "png", "bmp", "heic", "avif") || mime?.startsWith("image/") == true -> "image"
            else -> ""
        }
    }

    /** Copies [uri] into the wallpaper folder and makes it the current one. Returns an error text, or null when it worked. */
    fun use(c: Context, uri: Uri, name: String, title: String = name): String? = runCatching {
        val kind = kindOf(name, c.contentResolver.getType(uri))
        if (kind.isEmpty()) return tr("Not a video or picture", "Video veya resim değil")
        val dir = File(c.filesDir, "livewall").apply { mkdirs() }
        val out = File(dir, "current." + name.substringAfterLast('.', "bin").lowercase())
        dir.listFiles()?.forEach { it.delete() }
        c.contentResolver.openInputStream(uri)!!.use { i -> out.outputStream().use { o -> i.copyTo(o) } }
        p(c).edit().putString("kind", kind).putString("path", out.path).putString("title", title).apply()
        WallStamp.bump(); null
    }.getOrElse { tr("Could not read it", "Okunamadı") }

    /** A Wallpaper Engine / Workshop folder: project.json names the file; scenes and web pages fall back to their preview picture. */
    fun useWorkshop(c: Context, tree: Uri): String? = runCatching {
        val root = DocumentsContract.getTreeDocumentId(tree)
        val kids = HashMap<String, String>()   // lower-case name -> document id
        c.contentResolver.query(DocumentsContract.buildChildDocumentsUriUsingTree(tree, root), arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_DOCUMENT_ID), null, null, null)?.use { q ->
            while (q.moveToNext()) kids[q.getString(0).lowercase()] = q.getString(1)
        }
        fun uriOf(n: String) = kids[n.lowercase()]?.let { DocumentsContract.buildDocumentUriUsingTree(tree, it) }
        val pj = uriOf("project.json")?.let { u -> JSONObject(c.contentResolver.openInputStream(u)!!.use { it.readBytes().toString(Charsets.UTF_8) }) }
        val title = pj?.optString("title").orEmpty().ifEmpty { "Workshop" }
        val type = pj?.optString("type").orEmpty().lowercase()
        val file = pj?.optString("file").orEmpty()
        val main = if (type == "video" || kindOf(file, null) in setOf("video", "anim")) uriOf(file) else null
        val chosen = main?.let { it to file } ?: listOf("preview.gif", "preview.webp", "preview.jpg", "preview.png").firstNotNullOfOrNull { n -> uriOf(n)?.let { it to n } }
            ?: return tr("No video or preview in that folder", "Klasörde video ya da önizleme yok")
        use(c, chosen.first, chosen.second, title) ?: if (main == null) tr("A scene or web project: its preview picture is used", "Sahne veya web projesi: önizleme resmi kullanıldı") else null
    }.getOrElse { tr("Could not read the folder", "Klasör okunamadı") }

    fun apply(c: Context) {
        val i = Intent(android.app.WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
            .putExtra(android.app.WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(c, LiveWallService::class.java)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { c.startActivity(i) }.onFailure { runCatching { c.startActivity(Intent(android.app.WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    }
}

/** The animated drawable (Android 9 and up only; older phones show the first picture). */
private fun asAnim(d: Drawable?): AnimatedImageDrawable? = if (Build.VERSION.SDK_INT >= 28) d as? AnimatedImageDrawable else null

class LiveWallService : WallpaperService() {
    override fun onCreateEngine(): Engine = E()

    private inner class E : Engine() {
        private val h = Handler(Looper.getMainLooper())
        private var mp: MediaPlayer? = null
        private var anim: Drawable? = null
        private var visible = false
        private var stamp = -1
        private val tick = object : Runnable { override fun run() { drawFrame(); if (visible && anim != null) h.postDelayed(this, 33) } }

        override fun onSurfaceCreated(holder: SurfaceHolder) { super.onSurfaceCreated(holder); begin() }
        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) { super.onSurfaceChanged(holder, format, width, height); if (anim != null) drawFrame() }
        override fun onVisibilityChanged(v: Boolean) {
            visible = v
            if (v) { if (stamp != LiveWall.WallStamp.n) begin() else resume() } else pause()
        }
        override fun onSurfaceDestroyed(holder: SurfaceHolder) { stop(); super.onSurfaceDestroyed(holder) }
        override fun onDestroy() { stop(); super.onDestroy() }

        private fun begin() {
            stop(); stamp = LiveWall.WallStamp.n
            val f = LiveWall.file(this@LiveWallService) ?: return
            when (LiveWall.kind(this@LiveWallService)) {
                "video" -> runCatching {
                    mp = MediaPlayer().apply {
                        setSurface(surfaceHolder.surface); setDataSource(f.path); isLooping = true; setVolume(0f, 0f)
                        setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
                        setOnPreparedListener { if (visible) it.start() }; prepareAsync()
                    }
                }.onFailure { stop() }
                else -> runCatching {
                    anim = if (Build.VERSION.SDK_INT >= 28) android.graphics.ImageDecoder.decodeDrawable(android.graphics.ImageDecoder.createSource(f)) { d, _, _ -> d.setTargetSampleSize(if (f.length() > 8_000_000) 2 else 1); d.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE }   // the wallpaper's canvas is a software one: a hardware picture cannot be drawn on it
                    else android.graphics.drawable.BitmapDrawable(resources, android.graphics.BitmapFactory.decodeFile(f.path))
                    asAnim(anim)?.let { it.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE; if (visible) it.start() }
                    if (visible) h.post(tick)
                }
            }
        }
        private fun resume() { mp?.takeIf { !it.isPlaying }?.runCatching { start() }; asAnim(anim)?.start(); if (anim != null) h.post(tick) }
        private fun pause() { h.removeCallbacks(tick); mp?.runCatching { if (isPlaying) pause() }; asAnim(anim)?.stop() }
        private fun stop() {
            h.removeCallbacks(tick)
            mp?.runCatching { stop() }; mp?.runCatching { release() }; mp = null
            asAnim(anim)?.stop(); anim = null
        }

        /** The picture fills the screen, the middle of it (cropped, not stretched). */
        private fun drawFrame() {
            val d = anim ?: return
            val holder = surfaceHolder
            val c: Canvas = runCatching { holder.lockCanvas() }.getOrNull() ?: return
            try {
                val w = c.width.toFloat(); val hh = c.height.toFloat()
                val iw = d.intrinsicWidth.coerceAtLeast(1).toFloat(); val ih = d.intrinsicHeight.coerceAtLeast(1).toFloat()
                val s = maxOf(w / iw, hh / ih)
                c.drawColor(android.graphics.Color.BLACK)
                c.save(); c.translate((w - iw * s) / 2f, (hh - ih * s) / 2f); c.scale(s, s)
                d.setBounds(0, 0, iw.toInt(), ih.toInt()); runCatching { d.draw(c) }.onFailure { android.util.Log.w("LiveWall", "draw", it) }; c.restore()
            } finally { runCatching { holder.unlockCanvasAndPost(c) } }
        }
    }
}

@Composable
fun LiveWallScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    var kind by remember { mutableStateOf(LiveWall.kind(ctx)) }
    var title by remember { mutableStateOf(LiveWall.title(ctx)) }
    var note by remember { mutableStateOf("") }
    fun done(err: String?) { note = err ?: ""; kind = LiveWall.kind(ctx); title = LiveWall.title(ctx) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) {
            val n = runCatching { ctx.contentResolver.query(u, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { q -> if (q.moveToFirst()) q.getString(0) else null } }.getOrNull() ?: "file"
            Thread { val e = LiveWall.use(ctx, u, n); Handler(Looper.getMainLooper()).post { done(e) } }.start()
        }
    }
    val tree = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { u ->
        if (u != null) Thread { val e = LiveWall.useWorkshop(ctx, u); Handler(Looper.getMainLooper()).post { done(e) } }.start()
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        PHead(tr("Live wallpaper", "Canlı duvar kağıdı"))
        PCard(Modifier.fillMaxWidth()) {
            Column {
                Text(if (kind.isEmpty()) tr("Nothing picked", "Seçili bir şey yok") else title, color = T.text, fontSize = 15.sp)
                if (note.isNotEmpty()) Text(note, color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
        Spacer(Modifier.padding(top = 8.dp))
        Row(Modifier.fillMaxWidth()) {
            PButton(tr("Video / GIF / picture", "Video / GIF / resim"), Modifier.weight(1f), compact = true) { pick.launch(arrayOf("video/*", "image/*")) }
            Spacer(Modifier.width(8.dp))
            PButton(tr("Workshop folder", "Workshop klasörü"), Modifier.weight(1f), compact = true) { tree.launch(null) }
        }
        Spacer(Modifier.padding(top = 8.dp))
        Row(Modifier.fillMaxWidth()) {
            if (kind.isNotEmpty()) PButton(tr("Set as wallpaper", "Duvar kağıdı yap"), Modifier.weight(1f), compact = true) { LiveWall.apply(ctx) }
            if (kind.isNotEmpty()) { Spacer(Modifier.width(8.dp)); PButton(tr("Remove", "Kaldır"), Modifier.weight(1f), danger = true, compact = true) { LiveWall.clear(ctx); done(null) } }
        }
    }
}
