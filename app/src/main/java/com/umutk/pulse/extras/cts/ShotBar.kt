package com.umutk.pulse.extras.cts

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import com.umutk.pulse.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The screenshot toolbar (as Samsung's): a new screenshot brings a small black bar to the bottom of the screen with its picture and
 * long (scroll) capture, edit, share, delete and close. It goes by itself after a few seconds. Hosted by the Circle to Search
 * accessibility service, which can take screenshots and send scroll gestures for the long capture.
 */
object ShotBar {
    const val PREF = "shot_bar"
    private const val SHOW_MS = 7000L
    private const val MAX_FRAMES = 14
    private const val MAX_HEIGHT = 16000

    private var svc: AccessibilityService? = null
    private var observer: ContentObserver? = null
    private var bar: View? = null
    private var lastId = -1L
    private var busy = false
    private val main = Handler(Looper.getMainLooper())
    private val hideRun = Runnable { dismiss() }
    private val lookRun = Runnable { Thread { findNew()?.let { (id, path) -> main.post { show(id, path) } } }.start() }

    /** Samsung's own capture toolbar (Smart capture) is there: Pulse's bar is off by default then, so the two do not stack. */
    fun samsungCapture(c: Context) = runCatching { c.packageManager.getPackageInfo("com.samsung.android.app.smartcapture", 0); true }.getOrDefault(false)

    fun enabled(c: Context) = c.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).getBoolean(PREF, !samsungCapture(c))

    fun attach(s: AccessibilityService) {
        svc = s
        if (observer != null) return
        val o = object : ContentObserver(main) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                if (busy || !enabled(s)) return
                // the file is finished a moment after it is listed
                main.removeCallbacks(lookRun); main.postDelayed(lookRun, 450L)
            }
        }
        runCatching { s.contentResolver.registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, o); observer = o }
    }

    fun detach() {
        observer?.let { o -> runCatching { svc?.contentResolver?.unregisterContentObserver(o) } }
        observer = null
        dismiss()
        svc = null
    }

    private fun isShot(name: String) = name.lowercase(Locale.ROOT).let { n ->
        listOf("screenshot", "screen_shot", "screen shot", "screen-shot", "screencap", "screen_cap", "ekran g", "ekran_g", "scrnshot", "capture").any { it in n }
    }

    /** The screenshot made in the last seconds, once. */
    private fun findNew(): Pair<Long, String?>? {
        val s = svc ?: return null
        val proj = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME, MediaStore.Images.Media.DATA, MediaStore.Images.Media.DATE_ADDED)
        return runCatching {
            s.contentResolver.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, proj, null, null, MediaStore.Images.Media.DATE_ADDED + " DESC")?.use { c ->
                if (!c.moveToFirst()) return@use null
                val id = c.getLong(0)
                val name = c.getString(1).orEmpty()
                val path = c.getString(2)
                val added = c.getLong(3)
                if (id == lastId || System.currentTimeMillis() / 1000 - added > 12) return@use null
                if (!isShot(name + "/" + path.orEmpty())) return@use null
                lastId = id
                id to path
            }
        }.getOrNull()
    }

    private fun uriOf(id: Long) = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)

    private fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()

    private fun show(id: Long, path: String?) {
        val s = svc ?: return
        dismiss()
        val wm = s.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val uri = uriOf(id)
        val row = LinearLayout(s).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(s, 8), dp(s, 6), dp(s, 8), dp(s, 6))
            background = GradientDrawable().apply {
                setColor(0xF2000000.toInt()); cornerRadius = dp(s, 26).toFloat(); setStroke(dp(s, 1), 0x33FFFFFF)
            }
            elevation = dp(s, 6).toFloat()
        }
        val thumb = ImageView(s).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            clipToOutline = true
            background = GradientDrawable().apply { setColor(0xFF1A1A1A.toInt()); cornerRadius = dp(s, 8).toFloat() }
            contentDescription = "screenshot"
            setOnClickListener { open(s, uri, Intent.ACTION_VIEW); dismiss() }
        }
        row.addView(thumb, LinearLayout.LayoutParams(dp(s, 34), dp(s, 44)).apply { marginEnd = dp(s, 6) })
        Thread {
            val bmp = runCatching {
                if (Build.VERSION.SDK_INT >= 29) s.contentResolver.loadThumbnail(uri, android.util.Size(dp(s, 68), dp(s, 88)), null)
                else BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = 8 })
            }.getOrNull()
            if (bmp != null) main.post { thumb.setImageBitmap(bmp) }
        }.start()
        fun button(icon: Int, desc: String, act: () -> Unit) {
            row.addView(ImageView(s).apply {
                setImageResource(icon)
                contentDescription = desc
                scaleType = ImageView.ScaleType.CENTER
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0x00000000) }
                foreground = s.getDrawable(android.R.drawable.list_selector_background)
                setOnClickListener { act() }
            }, LinearLayout.LayoutParams(dp(s, 44), dp(s, 44)))
        }
        if (Build.VERSION.SDK_INT >= 30) button(R.drawable.ic_shot_scroll, "scroll capture") { longShot(id, path) }
        button(R.drawable.ic_shot_edit, "edit") { open(s, uri, Intent.ACTION_EDIT); dismiss() }
        button(R.drawable.ic_shot_share, "share") { share(s, uri); dismiss() }
        button(R.drawable.ic_shot_delete, "delete") { dismiss(); Thread { delete(s, uri, path) }.start() }
        button(R.drawable.ic_shot_close, "close") { dismiss() }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; y = dp(s, 72) }
        runCatching { wm.addView(row, lp); bar = row }
        row.alpha = 0f; row.translationY = dp(s, 24).toFloat()
        row.animate().alpha(1f).translationY(0f).setDuration(180).start()
        main.removeCallbacks(hideRun); main.postDelayed(hideRun, SHOW_MS)
    }

    fun dismiss() {
        main.removeCallbacks(hideRun)
        val v = bar ?: return
        bar = null
        runCatching { (v.context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeViewImmediate(v) }
    }

    private fun open(c: Context, uri: Uri, action: String) {
        val i = Intent(action).setDataAndType(uri, "image/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        val chooser = if (action == Intent.ACTION_EDIT) Intent.createChooser(i, null) else i
        runCatching { c.startActivity(chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure {
            if (action == Intent.ACTION_EDIT) open(c, uri, Intent.ACTION_VIEW)
        }
    }

    private fun share(c: Context, uri: Uri) {
        val i = Intent(Intent.ACTION_SEND).setType("image/*").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching { c.startActivity(Intent.createChooser(i, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    /** Deleted through the media store (all-files access lets it), else the file itself, else with root. */
    private fun delete(c: Context, uri: Uri, path: String?): Boolean {
        if (runCatching { c.contentResolver.delete(uri, null, null) > 0 }.getOrDefault(false)) return true
        if (path != null) {
            val f = File(path)
            if (runCatching { f.delete() }.getOrDefault(false) || run { com.umutk.pulse.Shell.runRoot("rm -f '" + path.replace("'", "'\\''") + "'"); !f.exists() }) {
                runCatching { c.contentResolver.delete(uri, null, null) }
                android.media.MediaScannerConnection.scanFile(c, arrayOf(path), null, null)
                return true
            }
        }
        return false
    }

    // ---- long (scroll) capture ---------------------------------------------------------------------------------------------------------------------------

    private fun capture(cb: (Bitmap?) -> Unit) {
        val s = svc
        if (s == null || Build.VERSION.SDK_INT < 30) { cb(null); return }
        runCatching {
            s.takeScreenshot(Display.DEFAULT_DISPLAY, s.mainExecutor, object : AccessibilityService.TakeScreenshotCallback {
                override fun onSuccess(r: AccessibilityService.ScreenshotResult) {
                    val hw = Bitmap.wrapHardwareBuffer(r.hardwareBuffer, r.colorSpace)
                    val copy = hw?.copy(Bitmap.Config.ARGB_8888, false)
                    r.hardwareBuffer.close()
                    cb(copy)
                }
                override fun onFailure(errorCode: Int) { cb(null) }
            })
        }.onFailure { cb(null) }
    }

    /** A slow drag up and a short rest at its end, so the list moves by the drag and does not fling on. */
    private fun scrollOnce(done: () -> Unit) {
        val s = svc ?: return done()
        val dm = s.resources.displayMetrics
        val x = dm.widthPixels / 2f
        val y0 = dm.heightPixels * 0.70f
        val y1 = dm.heightPixels * 0.32f
        val move = Path().apply { moveTo(x, y0); lineTo(x, y1) }
        val first = GestureDescription.StrokeDescription(move, 0, 520, true)
        val ok = s.dispatchGesture(GestureDescription.Builder().addStroke(first).build(), object : AccessibilityService.GestureResultCallback() {
            override fun onCompleted(g: GestureDescription?) {
                val rest = Path().apply { moveTo(x, y1); lineTo(x, y1 + 1f) }
                val end = runCatching { first.continueStroke(rest, 0, 260, false) }.getOrNull()
                if (end == null) { main.postDelayed(done, 450); return }
                s.dispatchGesture(GestureDescription.Builder().addStroke(end).build(), object : AccessibilityService.GestureResultCallback() {
                    override fun onCompleted(g: GestureDescription?) { main.postDelayed(done, 420) }
                    override fun onCancelled(g: GestureDescription?) { main.postDelayed(done, 420) }
                }, main)
            }
            override fun onCancelled(g: GestureDescription?) { main.postDelayed(done, 450) }
        }, main)
        if (!ok) main.postDelayed(done, 300)
    }

    private class Piece(val bmp: Bitmap, val top: Int, val bottom: Int)

    private fun longShot(id: Long, path: String?) {
        if (busy) return
        busy = true
        dismiss()
        val pieces = ArrayList<Piece>()
        var prev: Bitmap? = null
        var prevSig: LongArray? = null
        var firstCut = -1
        var total = 0
        var frames = 0
        fun finish() {
            val last = prev
            Thread {
                val out = runCatching {
                    if (last == null || pieces.isEmpty()) return@runCatching null
                    val h = last.height
                    // the fixed bottom of the screen (navigation, a tab bar) closes the picture once
                    val footTop = if (firstCut in 1 until h) firstCut else h
                    val all = ArrayList(pieces).apply { add(Piece(last, footTop, h)) }
                    val height = all.sumOf { it.bottom - it.top }
                    val res = Bitmap.createBitmap(last.width, height, Bitmap.Config.ARGB_8888)
                    val cv = Canvas(res)
                    var y = 0
                    for (p in all) {
                        val hh = p.bottom - p.top
                        cv.drawBitmap(p.bmp, Rect(0, p.top, p.bmp.width, p.bottom), Rect(0, y, p.bmp.width, y + hh), null)
                        y += hh
                    }
                    res
                }.getOrNull()
                val newId = out?.let { save(it) }
                main.post {
                    busy = false
                    if (newId != null) {
                        val s = svc
                        if (s != null) Thread { delete(s, uriOf(id), path) }.start()
                        lastId = newId
                        show(newId, null)
                    }
                }
            }.start()
        }
        fun step() {
            capture { bmp ->
                if (bmp == null) { finish(); return@capture }
                frames++
                val sig = signature(bmp)
                val p = prev
                val ps = prevSig
                if (p == null || ps == null) {
                    prev = bmp; prevSig = sig
                } else {
                    val m = match(ps, sig)
                    if (m == null) { finish(); return@capture }
                    val (fixedBottom, shift) = m
                    val h = bmp.height
                    if (firstCut < 0) {
                        firstCut = h - fixedBottom
                        pieces.add(Piece(p, 0, firstCut)); total += firstCut
                    }
                    val from = h - fixedBottom - shift
                    val to = h - fixedBottom
                    // only the new rows are kept, as a small picture, so a long page does not hold many whole screens
                    pieces.add(Piece(Bitmap.createBitmap(bmp, 0, from, bmp.width, to - from), 0, to - from))
                    total += to - from
                    prev = bmp; prevSig = sig
                }
                if (frames >= MAX_FRAMES || total >= MAX_HEIGHT) { finish(); return@capture }
                scrollOnce { step() }
            }
        }
        // the bar is gone from the screen before the first picture
        main.postDelayed({ step() }, 350)
    }

    /** One number per row of the picture (a sample of its pixels), to find how far the page moved. */
    private fun signature(b: Bitmap): LongArray {
        val w = b.width
        val row = IntArray(w)
        val out = LongArray(b.height)
        val stepX = maxOf(1, w / 96)
        for (y in 0 until b.height) {
            b.getPixels(row, 0, w, 0, y, w, 1)
            var h = 1469598103934665603L
            var x = 0
            while (x < w) { h = (h xor (row[x].toLong() and 0xFCFCFC)) * 1099511628211L; x += stepX }
            out[y] = h
        }
        return out
    }

    private fun uniformRow(a: LongArray, y: Int) = y > 0 && a[y] == a[y - 1]

    /**
     * How the new screen follows the last one: the rows fixed at the bottom (the same on both) and how many rows the page moved.
     * Null when the page did not move (its end) or no overlap was found.
     */
    private fun match(a: LongArray, b: LongArray): Pair<Int, Int>? {
        val h = minOf(a.size, b.size)
        var top = 0
        while (top < h / 3 && a[top] == b[top]) top++
        var bottom = 0
        while (bottom < h / 3 && a[h - 1 - bottom] == b[h - 1 - bottom]) bottom++
        val mid = h - top - bottom
        if (mid < 60) return null
        var best = -1
        var bestScore = 0.0
        for (shift in 8 until mid - 40) {
            var hits = 0
            var counted = 0
            var k = 0
            val len = mid - shift
            while (k < len) {
                val by = top + k
                if (!uniformRow(b, by)) {
                    counted++
                    if (b[by] == a[top + shift + k]) hits++
                }
                k += 2
            }
            if (counted < 12) continue
            val score = hits.toDouble() / counted
            if (score > bestScore + 0.001) { bestScore = score; best = shift }
        }
        if (best < 0 || bestScore < 0.85) return null
        return bottom to best
    }

    private fun save(b: Bitmap): Long? {
        val s = svc ?: return null
        val name = "Screenshot_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + "_long.png"
        return runCatching {
            val v = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= 29) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Screenshots")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = s.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: return@runCatching null
            s.contentResolver.openOutputStream(uri)?.use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            if (Build.VERSION.SDK_INT >= 29) s.contentResolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            ContentUris.parseId(uri)
        }.getOrNull()
    }
}
