package com.umutk.pulse.extras.video

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.provider.MediaStore
import android.provider.MediaStore.Video.Media as V
import android.util.LruCache
import android.util.Size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/** One video: a MediaStore row, a picked document or a URL ([durMs] 0 when unknown). Sizes in bytes, times in seconds. */
data class VideoItem(
    val uri: Uri, val name: String, val durMs: Long, val folder: String,
    val path: String = "", val size: Long = 0, val added: Long = 0, val modified: Long = 0,
    val w: Int = 0, val h: Int = 0, val mime: String = "",
) {
    val key: String get() = uri.toString()
    /** What the video's kept subtitle is filed under: its name and size (the same file opened through another address finds it too), else its address. */
    val subKey: String get() = if (size > 0 && name.isNotBlank()) "nm:$name|$size" else key
    val ext: String get() = name.substringAfterLast('.', "").uppercase()
    val local: Boolean get() = uri.scheme == "content" && uri.authority == "media"
}

/** All videos on the device, newest first. Needs READ_MEDIA_VIDEO; empty when it is missing. */
fun queryVideos(ctx: Context): List<VideoItem> {
    val out = ArrayList<VideoItem>()
    val cols = arrayOf(
        V._ID, V.DISPLAY_NAME, V.DURATION, V.BUCKET_DISPLAY_NAME,
        V.RELATIVE_PATH, V.SIZE, V.DATE_ADDED, V.DATE_MODIFIED, V.WIDTH, V.HEIGHT, V.MIME_TYPE, V.DATA,
    )
    val gone = ArrayList<String>()
    runCatching {
        ctx.contentResolver.query(V.EXTERNAL_CONTENT_URI, cols, null, null, V.DATE_ADDED + " DESC")?.use { c ->
            while (c.moveToNext()) {
                // the camera's temporary recordings (temp_2024…, no picture, not playable) are not videos of the person's
                if (isTempVideo(c.getString(1).orEmpty())) continue
                // a row whose file is gone (deleted or moved by another app, a finished torrent that was removed): not listed, and the index is told to drop it
                c.getString(11)?.takeIf { it.isNotEmpty() }?.let { p -> if (!java.io.File(p).exists()) { gone += p; continue } }
                out += VideoItem(
                    Uri.withAppendedPath(V.EXTERNAL_CONTENT_URI, c.getLong(0).toString()),
                    c.getString(1).orEmpty(), c.getLong(2), c.getString(3).orEmpty(),
                    c.getString(4).orEmpty(), c.getLong(5), c.getLong(6), c.getLong(7), c.getInt(8), c.getInt(9), c.getString(10).orEmpty(),
                )
            }
        }
    }
    if (gone.isNotEmpty()) runCatching { android.media.MediaScannerConnection.scanFile(ctx, gone.take(200).toTypedArray(), null, null) }
    return out
}

/** A temporary file of a camera app ("temp_20241129_…") or a hidden one: it is not listed as a video. */
internal fun isTempVideo(name: String): Boolean {
    val base = name.substringBeforeLast('.').lowercase()
    // "temp", "temp_2024...", "temp-1", "video.tmp.mp4", unfinished downloads and hidden files
    return base == "temp" || base == "tmp" || Regex("^te?mp[ _\\-.(0-9]").containsMatchIn(base) || base.endsWith(".tmp") || base.endsWith(".temp") ||
        name.endsWith(".part", true) || name.endsWith(".crdownload", true) || name.startsWith(".")
}

/** Folders the walk never enters: app data, the Android folder and developer folders with source code or dependencies. */
private val SKIP_DIRS = setOf("Android", "node_modules", "build", "__pycache__", "vendor")

private val VIDEO_EXT = setOf("mp4", "mkv", "webm", "avi", "mov", "3gp", "m4v", "ts", "flv", "wmv", "mpg", "mpeg")

/**
 * Videos the media index does not know (a file copied in by another app, or a folder the index skipped): found by walking
 * the shared storage. Files the index already lists (same name and size) are not added twice.
 */
private var unindexedCache: List<VideoItem>? = null

/** [unindexedVideos] once per run: walking the whole storage on every change of the view froze the browser. */
/** The next [unindexedOnce] walks the storage again (the refresh button). */
internal fun resetUnindexed() { unindexedCache = null }

internal fun unindexedOnce(known: List<VideoItem>): List<VideoItem> = unindexedCache ?: unindexedVideos(known).also { unindexedCache = it }

internal fun unindexedVideos(known: List<VideoItem>): List<VideoItem> {
    val seen = known.mapTo(HashSet()) { it.name to it.size }
    val root = android.os.Environment.getExternalStorageDirectory()
    val out = ArrayList<VideoItem>()
    fun walk(dir: java.io.File, depth: Int) {
        if (depth > 8 || out.size > 3000) return
        dir.listFiles()?.forEach { f ->
            when {
                f.isDirectory -> if (!f.name.startsWith(".") && f.name !in SKIP_DIRS) walk(f, depth + 1)
                // a .ts file is a video only when it is big: small ones are TypeScript source code, which sits in developer folders
                f.isFile && f.extension.lowercase() in VIDEO_EXT && !isTempVideo(f.name) && (f.extension.lowercase() != "ts" || f.length() >= 5L * 1024 * 1024) && (f.name to f.length()) !in seen -> {
                    val parent = f.parentFile
                    out += VideoItem(
                        Uri.fromFile(f), f.name, 0L, parent?.name.orEmpty(),
                        parent?.path?.removePrefix(root.path)?.trimStart('/').orEmpty(), f.length(), f.lastModified() / 1000, f.lastModified() / 1000,
                        0, 0, "video/" + f.extension.lowercase(),
                    )
                }
            }
        }
    }
    runCatching { walk(root, 0) }
    return out
}

/** 1.4 GB, 320 MB, 12 KB. */
fun fmtSize(b: Long): String = when {
    b >= 1L shl 30 -> "%.1f GB".format(b / 1073741824.0)
    b >= 1L shl 20 -> "%.0f MB".format(b / 1048576.0)
    else -> "%d KB".format(b / 1024)
}

/** Opens the system share sheet for one video. */
fun shareVideo(ctx: Context, v: VideoItem) {
    runCatching {
        val i = Intent(Intent.ACTION_SEND).setType(v.mime.ifBlank { "video/*" }).putExtra(Intent.EXTRA_STREAM, v.uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(i, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** Rename in MediaStore; false when Android wants the write permission first (the caller asks with createWriteRequest and retries). */
fun renameVideo(ctx: Context, v: VideoItem, newName: String): Boolean = try {
    val cv = ContentValues().apply { put(MediaStore.Video.Media.DISPLAY_NAME, newName) }
    ctx.contentResolver.update(v.uri, cv, null, null) > 0
} catch (e: SecurityException) { false } catch (e: Exception) { false }

/** Drops the cached video thumbnails (the app went to the background); they are loaded again when needed. */
internal fun trimVideoThumbs() { thumbs.evictAll() }

// about 8 MB of thumbnails by bytes, 3 MB on a phone with little memory (see videoThumb)
private val thumbs = object : LruCache<String, ImageBitmap>(8 * 1024 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap) = value.asAndroidBitmap().allocationByteCount
}

/** Thumbnail of a MediaStore video, loaded off the main thread; null while loading or when none exists. */
@Composable
fun videoThumb(item: VideoItem): ImageBitmap? {
    val ctx = LocalContext.current
    val key = item.uri.toString()
    val small = androidx.compose.runtime.remember { smallPhone(ctx, VideoPrefs(ctx)).also { thumbs.resize((if (it) 3 else 8) * 1024 * 1024) } }
    // a list row is reused for another video when the list changes: the picture is kept together with the address it was made for, so a row never shows the one of the video it had before
    val loaded by produceState<Pair<String, ImageBitmap?>>(key to thumbs.get(key), key) {
        val have = thumbs.get(key)
        if (have != null) { value = key to have; return@produceState }
        value = key to withContext(Dispatchers.IO) {
            val sys = if (android.os.Build.VERSION.SDK_INT < 29 || item.uri.scheme == "file") null
                else runCatching { ctx.contentResolver.loadThumbnail(item.uri, if (small) Size(200, 112) else Size(320, 180), null).asImageBitmap() }.getOrNull()
            // the system picture is often black (a fade-in first frame) or missing: then a frame from the middle of this video
            val made = if (sys != null && !isDark(sys)) sys else middleFrame(ctx, item.uri, small) ?: sys
            // two bytes a pixel instead of four
            if (small && made != null) made.asAndroidBitmap().copy(android.graphics.Bitmap.Config.RGB_565, false)?.asImageBitmap() ?: made else made
        }?.also { thumbs.put(key, it) }
    }
    return if (loaded.first == key) loaded.second else thumbs.get(key)
}

/** True when the picture is nearly black: sampled on a 6x4 grid. */
private fun isDark(b: ImageBitmap): Boolean {
    val a = b.asAndroidBitmap()
    var sum = 0L; var n = 0
    for (y in 0 until 4) for (x in 0 until 6) {
        val c = a.getPixel(a.width * (2 * x + 1) / 12, a.height * (2 * y + 1) / 8)
        sum += ((c shr 16) and 0xff) + ((c shr 8) and 0xff) + (c and 0xff); n++
    }
    return sum / (3L * n) < 14
}

/** A frame at 30% of the video, read by the retriever (works for files the media index does not know). */
private fun middleFrame(ctx: Context, u: Uri, small: Boolean): ImageBitmap? {
    val r = android.media.MediaMetadataRetriever()
    return try {
        r.setDataSource(ctx, u)
        val ms = (r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L)
        r.getScaledFrameAtTime(ms * 300, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC, if (small) 200 else 320, if (small) 112 else 180)?.asImageBitmap()
    } catch (e: Exception) { null } finally { runCatching { r.release() } }
}

private fun bool(sp: () -> SharedPreferences, k: String, d: Boolean) = object : ReadWriteProperty<Any?, Boolean> {
    override fun getValue(thisRef: Any?, property: KProperty<*>) = sp().getBoolean(k, d)
    override fun setValue(thisRef: Any?, property: KProperty<*>, value: Boolean) { sp().edit().putBoolean(k, value).apply() }
}
private fun int(sp: () -> SharedPreferences, k: String, d: Int) = object : ReadWriteProperty<Any?, Int> {
    override fun getValue(thisRef: Any?, property: KProperty<*>) = sp().getInt(k, d)
    override fun setValue(thisRef: Any?, property: KProperty<*>, value: Int) { sp().edit().putInt(k, value).apply() }
}
private fun flt(sp: () -> SharedPreferences, k: String, d: Float) = object : ReadWriteProperty<Any?, Float> {
    override fun getValue(thisRef: Any?, property: KProperty<*>) = sp().getFloat(k, d)
    override fun setValue(thisRef: Any?, property: KProperty<*>, value: Float) { sp().edit().putFloat(k, value).apply() }
}
private fun str(sp: () -> SharedPreferences, k: String, d: String) = object : ReadWriteProperty<Any?, String> {
    override fun getValue(thisRef: Any?, property: KProperty<*>) = sp().getString(k, d) ?: d
    override fun setValue(thisRef: Any?, property: KProperty<*>, value: String) { sp().edit().putString(k, value).apply() }
}

/** Saved resume positions, recent videos and every player and library option (the "video_player" file; the widget reads last_uri and r_<hash>). */
class VideoPrefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("video_player", Context.MODE_PRIVATE)
    private val g = { sp }

    init {
        if (sp.getInt("pip_subtitle_size_v2", 0) < 1) {
            if (sp.getInt("sub_size_pip", 18) == 18) sp.edit().putInt("sub_size_pip", 8).apply()
            sp.edit().putInt("pip_subtitle_size_v2", 1).apply()
        }
    }

    fun resume(key: String): Long = if (resumeOn) sp.getLong("r_" + key.hashCode(), 0L) else 0L

    fun customPlayerTitle(key: String): String? = sp.getString("title_" + key.hashCode(), null)?.takeIf { it.isNotBlank() }

    fun playerTitle(v: VideoItem): String = customPlayerTitle(v.key)
        ?: if (smartNames) smartName(v.name) else v.name.substringBeforeLast('.')

    fun setPlayerTitle(key: String, title: String?) {
        val e = sp.edit()
        if (title.isNullOrBlank()) e.remove("title_" + key.hashCode())
        else e.putString("title_" + key.hashCode(), title.trim())
        e.apply()
    }

    /** Forgets the position near the start or the end, so a finished film starts over. */
    fun setResume(key: String, pos: Long, dur: Long) {
        if (incognito) return
        val e = sp.edit()
        if (pos < 5000 || (dur > 0 && pos > dur - 5000)) e.remove("r_" + key.hashCode()) else e.putLong("r_" + key.hashCode(), pos)
        if (pos >= 5000) e.putBoolean("p_" + key.hashCode(), true)
        // the home-screen video widget shows the last video and its Resume button opens it
        e.putString("last_uri", key).putLong("last_dur", dur)
        e.apply()
    }

    /** Played before (any position of 5 s or more was saved). */
    fun played(key: String): Boolean = sp.getBoolean("p_" + key.hashCode(), false)

    /** Saved position as 0..1 of [dur]; 0 when none. */
    fun progress(key: String, dur: Long): Float = if (dur <= 0) 0f else (sp.getLong("r_" + key.hashCode(), 0L).toFloat() / dur).coerceIn(0f, 1f)

    fun forget(key: String) { sp.edit().remove("r_" + key.hashCode()).remove("p_" + key.hashCode()).apply() }

    /** Recently played, newest first; one line per video: uri, name, duration, folder separated by TAB. */
    fun recent(): List<VideoItem> = (sp.getString("recent", "") ?: "").lines().mapNotNull { l ->
        val p = l.split('\t'); if (p.size < 4) null else VideoItem(Uri.parse(p[0]), p[1], p[2].toLongOrNull() ?: 0, p[3])
    }

    fun addRecent(v: VideoItem) {
        if (incognito) return
        val line = listOf(v.key, v.name, v.durMs, v.folder).joinToString("\t").replace("\n", " ")
        val rest = (sp.getString("recent", "") ?: "").lines().filter { it.isNotBlank() && !it.startsWith(v.key + "\t") }
        sp.edit().putString("recent", (listOf(line) + rest).take(recentMax).joinToString("\n")).apply()
    }

    fun clearRecent() { sp.edit().remove("recent").apply() }

    /** Recent list, saved positions and played marks, the widget's last video. */
    fun clearHistory() {
        val e = sp.edit().remove("recent").remove("last_uri").remove("last_dur")
        sp.all.keys.filter { it.startsWith("r_") || it.startsWith("p_") }.forEach { e.remove(it) }
        e.apply()
    }

    private fun isSetting(k: String) = !(k.startsWith("r_") || k.startsWith("p_") || k.startsWith("title_") || k in setOf("recent", "urls", "last_uri", "last_dur"))

    /** Every option as JSON: key -> [type, value]. History, addresses and resume positions stay out. */
    fun exportJson(): String {
        val o = org.json.JSONObject()
        sp.all.forEach { (k, v) ->
            if (!isSetting(k)) return@forEach
            when (v) {
                is Boolean -> o.put(k, org.json.JSONArray().put("b").put(v))
                is Int -> o.put(k, org.json.JSONArray().put("i").put(v))
                is Float -> o.put(k, org.json.JSONArray().put("f").put(v.toDouble()))
                is String -> o.put(k, org.json.JSONArray().put("s").put(v))
                is Set<*> -> o.put(k, org.json.JSONArray().put("t").put(org.json.JSONArray(v.toList())))
            }
        }
        return o.toString(1)
    }

    /** Applies a file made by [exportJson]; false when it cannot be read. */
    fun importJson(text: String): Boolean = runCatching {
        val o = org.json.JSONObject(text)
        val e = sp.edit()
        o.keys().forEach { k ->
            if (!isSetting(k)) return@forEach
            val a = o.getJSONArray(k)
            when (a.getString(0)) {
                "b" -> e.putBoolean(k, a.getBoolean(1))
                "i" -> e.putInt(k, a.getInt(1))
                "f" -> e.putFloat(k, a.getDouble(1).toFloat())
                "s" -> e.putString(k, a.getString(1))
                "t" -> e.putStringSet(k, a.getJSONArray(1).let { r -> (0 until r.length()).map { r.getString(it) }.toSet() })
            }
        }
        e.apply(); true
    }.getOrDefault(false)

    /** Back to the defaults for every option (history stays). */
    fun resetAll() {
        val e = sp.edit()
        sp.all.keys.filter { isSetting(it) }.forEach { e.remove(it) }
        e.apply()
    }

    /** Typed network addresses, newest first. */
    fun urls(): List<String> = (sp.getString("urls", "") ?: "").lines().filter { it.isNotBlank() }
    fun addUrl(u: String) { sp.edit().putString("urls", (listOf(u) + urls().filter { it != u }).take(15).joinToString("\n")).apply() }
    fun clearUrls() { sp.edit().remove("urls").apply() }

    /** Folders hidden from the library (their path, or the bucket name when the path is unknown). */
    var hidden: Set<String>
        get() = sp.getStringSet("hidden", emptySet()) ?: emptySet()
        set(v) { sp.edit().putStringSet("hidden", v).apply() }

    /** folders shown alone (empty = all); [hidden] holds the excluded ones */
    var include: Set<String>
        get() = sp.getStringSet("include", emptySet()) ?: emptySet()
        set(v) { sp.edit().putStringSet("include", v).apply() }

    // library
    var showHidden by bool(g, "show_hidden", false)
    /** videos shorter than this many seconds are not listed */
    var minDur by int(g, "min_dur", 3)
    var recentMax by int(g, "recent_max", 40)
    /** 0 folders, 1 all files, 2 tree */
    var browse by int(g, "browse", 0)
    /** 0 title, 1 date added, 2 duration, 3 size, 4 path, 5 resolution, 6 date modified */
    var sortBy by int(g, "sort_by", 1)
    var sortDesc by bool(g, "sort_desc", true)
    var grid by bool(g, "grid", false)
    var showThumb by bool(g, "s_thumb", true)
    var showDur by bool(g, "s_dur", true)
    /** a clean name for episodes and films: "Dexter S03E08 · The Damage A Man Can Do" instead of the file name with its release tags */
    var smartNames by bool(g, "smart_names", true)
    /** Back from a playing video: the video goes on in the small window (the system picture in picture, else the floating one) instead of stopping. */
    var backMini by bool(g, "back_mini2", false)
    var showExt by bool(g, "s_ext", false)
    var showPath by bool(g, "s_path", false)
    var showSize by bool(g, "s_size", false)
    var showRes by bool(g, "s_res", false)
    var showProgress by bool(g, "s_prog", true)
    var markNew by bool(g, "mark_new", true)
    var showRecent by bool(g, "s_recent", true)

    // player
    var skin by str(g, "skin", "next")
    /** The seek bar's knob: "skin" (the skin's own), "comet" (a comet with a rainbow tail) or "custom" (a picture or GIF of your own, shared with YTXTube) */
    var seekKnob by str(g, "seek_knob", "skin")
    /** The buttons of the bottom bar of the video page, in order (Settings > Bottom bar): videos, youtube, link, history, settings */
    var navItems by str(g, "nav_items", "videos,youtube,link,history,settings")
    /** The picture height of YouTube videos (0: 720, the default) */
    var ytHeight by int(g, "yt_height", 0)
    /** The buttons on the player's bar, comma-separated (see VideoControls.kt); the rest are in the ⋮ menu. */
    var barButtons by str(g, "bar_buttons", DEFAULT_BAR)
    /** where the ⋮ menu opens: 0 top right, 1 bottom left (above the control bar) */
    var moreAt by int(g, "more_at", 0)
    var bg by bool(g, "bg", false)
    /** 0 fit, 1 stretch, 2 crop, 3 16:9, 4 4:3 */
    var aspect by int(g, "aspect", 0)
    /** 0 system, 1 landscape, 2 portrait, 3 by the video, 4 reverse landscape, 5 any direction */
    var orient by int(g, "orient", 3)
    /** 0 off, 1 one, 2 all */
    var repeat by int(g, "repeat", 0)
    var loop: Boolean
        get() = repeat == 1
        set(v) { repeat = if (v) 1 else 0 }
    var resumeOn by bool(g, "resume_on", true)
    var autoPlay by bool(g, "autoplay", true)
    var speed by flt(g, "speed", 1f)
    var defSpeed by flt(g, "def_speed", 1f) // start speed when "Remember speed" is off
    var rememberSpeed by bool(g, "remember_speed", false)
    var lpSpeed by flt(g, "lp_speed", 2f)
    /** the two ends of the speed bar; any speed between them in steps of 0.01 */
    var speedMin by flt(g, "speed_min", 0.25f)
    var speedMax by flt(g, "speed_max", 2f)
    var gestSeek by bool(g, "g_seek", true)
    var gestVol by bool(g, "g_vol", true)
    var gestBright by bool(g, "g_bright", true)
    var gestZoom by bool(g, "g_zoom", true)
    var gestLong by bool(g, "g_long", true)
    /** 0 off, 1 seek on the sides, 2 pause, 3 both */
    var dtap by int(g, "dtap", 3)
    var dtapSec by int(g, "dtap_sec", 10)
    /** seconds crossed by a swipe over the whole width */
    var seekSens by int(g, "seek_sens", 90)
    /** dead zone on the left and right edges (dp): a touch that starts there is not a gesture, so the system's edge swipe does not seek or change anything; 0 off */
    var edgeDead by int(g, "edge_dead", 24)
    var ctrlTimeout by int(g, "ctrl_ms", 3500)
    var showRemaining by bool(g, "remaining", false)
    var rememberBright by bool(g, "rem_bright", false)
    var bright by flt(g, "bright", -1f)
    var autoPip by bool(g, "auto_pip", true)
    var pauseNoisy by bool(g, "noisy", true)
    var audioFocus by bool(g, "focus", true)
    var skipSilence by bool(g, "skip_silence", false)
    /** loudness boost in millibel, 0..1500 */
    var boost by int(g, "boost", 0)
    /** 0 HW+ (device first, extensions allowed), 1 SW (software first), 2 HW (device only) */
    var decoder by int(g, "decoder", 0)
    var fastSeek by bool(g, "fast_seek", false)
    var seekPreview by bool(g, "seek_preview", true)
    var eqOn by bool(g, "eq_on", false)
    /** equalizer band levels in millibel, comma separated, band order */
    var eqLevels by str(g, "eq_lv", "")
    var keepAwake by bool(g, "keep_awake", true)
    /** home-screen video widget look, 0..49 */
    var widgetLook by int(g, "widget_look", 0)

    // audio and subtitles
    var prefAudio by str(g, "pref_audio", "")
    var prefSub by str(g, "pref_sub", "")
    var rememberSel by bool(g, "remember_sel", true)
    /** subtitle size in sp: one for the full screen, a smaller one for the picture-in-picture window; fixed for every video and speed */
    var subSize by int(g, "sub_size_sp", 38)
    var subSizePip by int(g, "sub_size_pip", 8)
    /** The text size held upright (the landscape size is [subSize], the small window has its own); 18 is the smallest. */
    var subSizePort by int(g, "sub_size_port", 38)
    var subBg by bool(g, "sub_bg", false)
    var subBold by bool(g, "sub_bold", false)
    var subEdge by bool(g, "sub_edge", true)
    var subEnc by str(g, "sub_enc", "UTF-8")
    var subAuto by bool(g, "sub_auto", true)
    var subAutoSel by bool(g, "sub_autosel", true)
    /** 0 sans, 1 serif, 2 mono, 3 casual, 4 cursive */
    var subFont by int(g, "sub_font", 0)
    var subColor by int(g, "sub_color", 0)
    /** 1 outline, 2 shadow, 3 raised, 4 depressed (used when [subEdge] is on) */
    var subEdgeKind by int(g, "sub_edge_kind", 1)
    /** background opacity, percent */
    var subBgAlpha by int(g, "sub_bg_alpha", 69)
    /** distance from the bottom, percent of the height */
    var subPos by int(g, "sub_pos", 8)
    /** side margin in dp */
    var subMargin by int(g, "sub_margin", 0)
    /** true: use only the options here, false: keep the colours and sizes of the subtitle file */
    // the subtitle file's own styling (colour, place) is used by default; off ignores it and uses the settings below
    var subIgnoreStyle by bool(g, "sub_ignore", false)
    /** Subtitles that mark the spoken word (karaoke): 1 the word bold and highlighted (default), 2 underlined as the file has it, 0 no marking */
    var subWord by int(g, "sub_word", 1)

    // player extras
    var rememberVolume by bool(g, "rem_vol", false)
    var volume by int(g, "volume", -1)
    var pauseCall by bool(g, "pause_call", true)
    var showClock by bool(g, "s_clock", false)
    var showBattery by bool(g, "s_battery", false)
    /** brightness and volume swipe strength, percent */
    var gestSens by int(g, "gest_sens", 100)

    // audio
    /** player volume ceiling, percent */
    var volCap by int(g, "vol_cap", 100)
    var downmix by bool(g, "downmix", false)
    var pitchFix by bool(g, "pitch_fix", true)

    // decoder
    var tunnel by bool(g, "tunnel", false)
    /** 0 auto, 1 asynchronous queueing on, 2 off */
    var asyncCodec by int(g, "async_codec", 0)

    // network
    var userAgent by str(g, "ua", "")
    var bufMin by int(g, "buf_min", 50)
    var bufMax by int(g, "buf_max", 50)
    var bufPlay by int(g, "buf_play", 25)
    var connTimeout by int(g, "conn_to", 8)
    var readTimeout by int(g, "read_to", 8)
    var cacheMb by int(g, "cache_mb", 0)

    // display
    var matchRate by bool(g, "match_rate", true)
    var hdrOut by bool(g, "hdr_out", false)
    var brightFixed by bool(g, "bright_fixed", false)
    var brightLevel by int(g, "bright_level", 60)

    // extra player features, each can be switched off
    var abOn by bool(g, "ab_on", true)
    var audioDelayOn by bool(g, "audio_delay_on", true)
    /** sound later (+) or earlier (-) than the picture, ms */
    var audioDelayMs by int(g, "audio_delay_ms", 0)
    var dualSubs by bool(g, "dual_subs", true)
    /** .ass / .ssa subtitles drawn with their own styling */
    var assStyled by bool(g, "ass_styled", true)
    /** night mode: 0 off, 1 light, 2 strong */
    var night by int(g, "night", 0)
    var netServers by bool(g, "net_servers", true)
    var tvSend by bool(g, "tv_send", true)
    /** small buffer and small thumbnails: 0 by the phone's memory, 1 on, 2 off */
    var lowMemMode by int(g, "low_mem", 0)
    /** lighter playback while the phone is hot or saves battery */
    var ecoOn by bool(g, "eco_on", true)

    // privacy
    var incognito by bool(g, "incognito", false)
    var lockOn by bool(g, "lock_on", false)
}

/** m:ss, or h:mm:ss for a film. */
fun clock(ms: Long): String {
    val s = ms.coerceAtLeast(0) / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

/** Entries of an .m3u / .pls list (http, file or content address); relative lines resolve against the list's own address. Empty when unreadable. */
fun readPlaylist(ctx: Context, list: Uri): List<Uri> = runCatching {
    val text = if (list.scheme == "http" || list.scheme == "https") java.net.URL(list.toString()).openStream().bufferedReader().use { it.readText() }
    else ctx.contentResolver.openInputStream(list)!!.bufferedReader().use { it.readText() }
    text.lines().map { it.trim() }.mapNotNull { l ->
        val v = if (l.startsWith("File", true) && '=' in l) l.substringAfter('=').trim() else l
        if (v.isEmpty() || v.startsWith("#") || v.startsWith("[") || '=' in v && !v.contains("://")) null
        else if (v.contains("://")) Uri.parse(v) else Uri.parse(list.toString().substringBeforeLast('/') + "/" + Uri.encode(v, "/"))
    }.take(500)
}.getOrDefault(emptyList())
