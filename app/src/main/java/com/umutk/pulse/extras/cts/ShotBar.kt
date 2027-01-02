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
 * The screenshot toolbar (as Samsung's): a new screenshot flashes, shrinks into a preview at the bottom left, and a black bar
 * under it gives long (scroll) capture, edit, tag, share, delete and search. The next screenshot lands on the same bar. It goes by itself after a few seconds. Hosted by the Circle to Search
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
    /** Looks for the new screenshot at once and again a moment later (its file is listed before it is finished on some phones). */
    private var looks = 0
    private val lookRun: Runnable = Runnable { reader.execute { val hit = findNew(); main.post { if (hit != null) { looks = 0; show(hit.first, hit.second) } else if (looks < 5) { looks++; main.postDelayed(lookRun, 60L * looks) } } } }

    /** Samsung's own capture toolbar (Smart capture) is there: Pulse's bar is off by default then, so the two do not stack. */
    fun samsungCapture(c: Context) = runCatching { c.packageManager.getPackageInfo("com.samsung.android.app.smartcapture", 0); true }.getOrDefault(false)

    fun enabled(c: Context) = c.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).getBoolean(PREF, !samsungCapture(c) || ShotTakeover.on(c))

    /** The capture effect: a short flash and the picture shrinking into its preview above the toolbar (on by default). */
    const val EFFECT = "shot_effect"
    fun effect(c: Context) = c.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).getBoolean(EFFECT, true)

    /** Share sends a copy and deletes the screenshot (off by default). */
    const val SHARE_DEL = "shot_share_delete"
    fun shareDeletes(c: Context) = c.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).getBoolean(SHARE_DEL, false)

    fun attach(s: AccessibilityService) {
        svc = s
        if (observer != null) return
        val o = object : ContentObserver(main) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                if (busy || !enabled(s)) return
                looks = 0; main.removeCallbacks(lookRun); main.post(lookRun)
            }
        }
        runCatching { s.contentResolver.registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, o); observer = o }
    }

    fun detach() {
        observer?.let { o -> runCatching { svc?.contentResolver?.unregisterContentObserver(o) } }
        observer = null
        dismiss(); removeFx()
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
            // only the last seconds are asked for: sorting the whole gallery made the toolbar late on a phone with many pictures
            s.contentResolver.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, proj, MediaStore.Images.Media.DATE_ADDED + " >= ?", arrayOf((System.currentTimeMillis() / 1000 - 13).toString()), MediaStore.Images.Media.DATE_ADDED + " DESC, " + MediaStore.Images.Media._ID + " DESC")?.use { c ->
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

    private var fx: View? = null
    /** Shots are read one after the other here; only the newest one is worth finishing. */
    private val reader = java.util.concurrent.Executors.newSingleThreadExecutor()
    private var cur: Shot? = null
    private var thumb: ImageView? = null
    private var under: View? = null
    private var count = 0

    private class Shot(val id: Long, val path: String?, val uri: Uri, val name: String)

    private fun name(id: Long, path: String?) = path?.let { File(it).name } ?: id.toString()

    /**
     * A new screenshot. The toolbar comes at once and stays: the next screenshot only changes the picture on it (it lands on top of the one before),
     * nothing is torn down or waited for, so shots can follow each other as fast as the phone takes them.
     */
    private fun show(id: Long, path: String?) {
        val s = svc ?: return
        val shot = Shot(id, path, uriOf(id), name(id, path))
        cur = shot
        count = if (bar == null) 1 else count + 1
        build(s)
        reader.execute {
            if (cur !== shot) return@execute
            val bmp = picture(s, shot)
            main.post { if (cur === shot && bmp != null) { if (effect(s)) play(s, bmp) else land(bmp) } }
        }
    }

    /** A small copy of the screenshot, read straight from its file (the media store's own thumbnail is made on the first ask, which is slow). */
    private fun picture(s: Context, shot: Shot): Bitmap? = runCatching {
        val o = BitmapFactory.Options().apply { inSampleSize = 4; inPreferredConfig = Bitmap.Config.RGB_565 }
        shot.path?.let { BitmapFactory.decodeFile(it, o) } ?: s.contentResolver.openInputStream(shot.uri)?.use { BitmapFactory.decodeStream(it, null, o) }
    }.getOrNull()

    private fun land(bmp: Bitmap) {
        thumb?.setImageBitmap(bmp)
        under?.visibility = if (count > 1) View.VISIBLE else View.INVISIBLE
    }

    /** The capture effect over the screen (it takes no touch): a short flash and the picture shrinking onto its place above the toolbar. */
    private fun play(s: AccessibilityService, bmp: Bitmap) {
        removeFx()
        val to = thumb ?: return
        val at = IntArray(2).also { to.getLocationOnScreen(it) }
        if (to.width == 0) { land(bmp); return }
        val wm = s.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val dm = android.util.DisplayMetrics().also { @Suppress("DEPRECATION") wm.defaultDisplay.getRealMetrics(it) }
        val root = android.widget.FrameLayout(s)
        val pic = ImageView(s).apply {
            setImageBitmap(bmp); scaleType = ImageView.ScaleType.FIT_XY; clipToOutline = true
            background = GradientDrawable().apply { setColor(0xFF000000.toInt()); cornerRadius = dp(s, 28).toFloat() }
            pivotX = 0f; pivotY = 0f
        }
        root.addView(pic, android.widget.FrameLayout.LayoutParams(dm.widthPixels, dm.heightPixels))
        val flash = View(s).apply { setBackgroundColor(0xFFFFFFFF.toInt()); alpha = .55f }
        root.addView(flash, android.widget.FrameLayout.LayoutParams(dm.widthPixels, dm.heightPixels))
        val lp = WindowManager.LayoutParams(dm.widthPixels, dm.heightPixels, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= 28) layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        if (runCatching { wm.addView(root, lp) }.isFailure) { land(bmp); return }
        fx = root
        outOfShots(root)
        flash.animate().alpha(0f).setDuration(140).start()
        pic.animate().x(at[0].toFloat()).y(at[1].toFloat()).scaleX(to.width / dm.widthPixels.toFloat()).scaleY(to.height / dm.heightPixels.toFloat()).setDuration(230)
            .setInterpolator(android.view.animation.DecelerateInterpolator(1.8f))
            .withEndAction { if (fx === root) { land(bmp); main.postDelayed({ if (fx === root) removeFx() }, 40) } }.start()
        // never left behind (a stopped animation, the service going away)
        main.postDelayed({ if (fx === root) { land(bmp); removeFx() } }, 900)
    }

    private fun removeFx() {
        val v = fx ?: return
        fx = null
        runCatching { (v.context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeViewImmediate(v) }
    }

    /**
     * Keeps Pulse's own toolbar out of the next screenshot, as the system does with its own: the window's surface is marked "not in screenshots". It is a
     * call Android does not list for apps; where it is refused the toolbar is simply in the picture.
     */
    @android.annotation.SuppressLint("BlockedPrivateApi", "PrivateApi", "SoonBlockedPrivateApi")
    private fun outOfShots(v: View) {
        if (Build.VERSION.SDK_INT < 31) return
        v.post {
            runCatching {
                val root = v.rootView.parent ?: return@runCatching
                val sc = root.javaClass.getMethod("getSurfaceControl").invoke(root) as android.view.SurfaceControl
                val t = android.view.SurfaceControl.Transaction()
                t.javaClass.getMethod("setSkipScreenshot", android.view.SurfaceControl::class.java, Boolean::class.javaPrimitiveType).invoke(t, sc, true)
                t.apply()
            }
        }
    }

    /** The toolbar: the preview on the left, the text button on the right, and under them one wide bar: long capture, crop and draw, tag, share, delete, and search. */
    private fun build(s: AccessibilityService) {
        main.removeCallbacks(hideRun); main.postDelayed(hideRun, SHOW_MS)
        if (bar != null) return
        val wm = s.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val dm = s.resources.displayMetrics
        val wide = minOf(dm.widthPixels, dm.heightPixels) - dp(s, 24)
        fun act(f: (Shot) -> Unit) { cur?.let(f) }
        val col = LinearLayout(s).apply { orientation = LinearLayout.VERTICAL }
        val top = LinearLayout(s).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.BOTTOM; clipChildren = false; clipToPadding = false }
        val pw = (minOf(dm.widthPixels, dm.heightPixels) * .15f).toInt()
        val ph = pw * dm.heightPixels / dm.widthPixels.coerceAtLeast(1)
        fun frame() = GradientDrawable().apply { setColor(0xFF1A1A1A.toInt()); cornerRadius = dp(s, 10).toFloat(); setStroke(dp(s, 2), 0xFF6B6B6B.toInt()) }
        val stack = android.widget.FrameLayout(s).apply { clipChildren = false }
        val back = View(s).apply { background = frame(); rotation = 5f; visibility = View.INVISIBLE }
        stack.addView(back, android.widget.FrameLayout.LayoutParams(pw, ph))
        val preview = ImageView(s).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP; clipToOutline = true; background = frame()
            setPadding(dp(s, 2), dp(s, 2), dp(s, 2), dp(s, 2)); elevation = dp(s, 6).toFloat()
            contentDescription = com.umutk.pulse.tr("Screenshot", "Ekran görüntüsü")
            setOnClickListener { act { open(s, it.uri, Intent.ACTION_VIEW); dismiss() } }
        }
        stack.addView(preview, android.widget.FrameLayout.LayoutParams(pw, ph))
        top.addView(stack, LinearLayout.LayoutParams(pw, ph).apply { marginStart = dp(s, 8) })
        top.addView(View(s), LinearLayout.LayoutParams(0, 1, 1f))
        fun ripple(w: Int) = android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x40FFFFFF), null, GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(w) })
        fun icon(res: Int, desc: String, f: () -> Unit) = ImageView(s).apply {
            setImageResource(res); contentDescription = desc; scaleType = ImageView.ScaleType.CENTER; foreground = ripple(-1); isClickable = true; setOnClickListener { f() }
        }
        top.addView(icon(R.drawable.ic_shot_text, com.umutk.pulse.tr("Copy text", "Metni kopyala")) { act { copyText(s, it.uri) } }.apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0xF2101010.toInt()); setStroke(dp(s, 1), 0x33FFFFFF) }
        }, LinearLayout.LayoutParams(dp(s, 42), dp(s, 42)).apply { marginEnd = dp(s, 6) })
        col.addView(top, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(s, 10) })
        val row = LinearLayout(s).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(s, 10), dp(s, 6), dp(s, 10), dp(s, 6))
            background = GradientDrawable().apply { setColor(0xF2101010.toInt()); cornerRadius = dp(s, 28).toFloat(); setStroke(dp(s, 1), 0x33FFFFFF) }
            elevation = dp(s, 6).toFloat()
        }
        fun button(v: View) { row.addView(android.widget.FrameLayout(s).apply { addView(v, android.widget.FrameLayout.LayoutParams(dp(s, 44), dp(s, 44), Gravity.CENTER)) }, LinearLayout.LayoutParams(0, dp(s, 44), 1f)) }
        if (Build.VERSION.SDK_INT >= 30) button(icon(R.drawable.ic_shot_scroll, com.umutk.pulse.tr("Long capture", "Uzun yakala")) { act { longShot(it.id, it.path) } })
        button(icon(R.drawable.ic_shot_edit, com.umutk.pulse.tr("Edit", "Düzenle")) { act { edit(s, it.uri, it.path, 0); dismiss() } })
        button(icon(R.drawable.ic_shot_tag, com.umutk.pulse.tr("Tag", "Etiket")) { act { dismiss(); tag(s, it) } })
        button(icon(if (shareDeletes(s)) R.drawable.ic_shot_share_delete else R.drawable.ic_shot_share, com.umutk.pulse.tr("Share", "Paylaş")) {
            act { dismiss(); if (shareDeletes(s)) Thread { shareAndDelete(s, it.uri, it.path) }.start() else share(s, it.uri) }
        })
        button(icon(R.drawable.ic_shot_delete, com.umutk.pulse.tr("Delete", "Sil")) { act { dismiss(); Thread { delete(s, it.uri, it.path) }.start() } })
        // Circle to Search on what is on the screen now
        button(icon(R.drawable.ic_shot_search, com.umutk.pulse.tr("Search", "Ara")) { dismiss(); main.postDelayed({ CircleToSearchAccessibilityService.triggerCapture() }, 120) }.apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0xFFFFFFFF.toInt()) }; setColorFilter(0xFF101010.toInt())
        })
        col.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        // a swipe down or to a side on the bar puts it away; a touch keeps it a little longer
        var x0 = 0f; var y0 = 0f
        row.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> { x0 = e.rawX; y0 = e.rawY }
                android.view.MotionEvent.ACTION_UP -> if (e.rawY - y0 > dp(s, 24) || kotlin.math.abs(e.rawX - x0) > dp(s, 70)) dismiss()
            }
            true
        }
        val lp = WindowManager.LayoutParams(wide, WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT).apply { gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; y = dp(s, 28) }
        if (runCatching { wm.addView(col, lp) }.isFailure) return
        bar = col; thumb = preview; under = back
        outOfShots(col)
        // the bar's ends reach the edges of the screen: a touch there is a button, not Android's back
        if (Build.VERSION.SDK_INT >= 29) col.addOnLayoutChangeListener { v, l, t, r, b, _, _, _, _ -> v.systemGestureExclusionRects = listOf(Rect(0, 0, r - l, b - t)) }
        row.alpha = 0f; row.translationY = dp(s, 16).toFloat()
        row.animate().alpha(1f).translationY(0f).setDuration(120).start()
    }

    /** The words for a screenshot: a small black card over the keyboard. Pulse Photos finds the picture by them. */
    private fun tag(s: AccessibilityService, shot: Shot) {
        val wm = s.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val col = LinearLayout(s).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(s, 16), dp(s, 14), dp(s, 16), dp(s, 14))
            background = GradientDrawable().apply { setColor(0xFF101010.toInt()); cornerRadius = dp(s, 24).toFloat(); setStroke(dp(s, 1), 0x33FFFFFF) }
        }
        var gone = false
        fun close() { if (!gone) { gone = true; runCatching { wm.removeViewImmediate(col) } } }
        val field = android.widget.EditText(s).apply {
            setTextColor(0xFFFFFFFF.toInt()); setHintTextColor(0xFF8A8A8A.toInt()); textSize = 17f; hint = "#"; maxLines = 1; isSingleLine = true
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_DONE; background = null
            setText(ShotTags.of(s, shot.name).let { if (it.isEmpty()) "" else "$it " }); setSelection(text.length)
            setOnEditorActionListener { v, _, _ -> ShotTags.set(s, shot.name, v.text.toString()); close(); true }
            setOnKeyListener { _, k, e -> if (k == android.view.KeyEvent.KEYCODE_BACK && e.action == android.view.KeyEvent.ACTION_UP) { close(); true } else false }
        }
        val line = LinearLayout(s).apply { gravity = Gravity.CENTER_VERTICAL }
        line.addView(field, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        line.addView(ImageView(s).apply { setImageResource(R.drawable.ic_shot_close); scaleType = ImageView.ScaleType.CENTER; contentDescription = com.umutk.pulse.tr("Close", "Kapat"); setOnClickListener { close() } }, LinearLayout.LayoutParams(dp(s, 40), dp(s, 40)))
        col.addView(line)
        val known = ShotTags.known(s)
        if (known.isNotEmpty()) {
            val chips = LinearLayout(s)
            known.forEach { k -> chips.addView(android.widget.TextView(s).apply {
                text = k; setTextColor(0xFFFFFFFF.toInt()); textSize = 14f; setPadding(dp(s, 12), dp(s, 7), dp(s, 12), dp(s, 7))
                background = GradientDrawable().apply { setColor(0xFF2A2A2A.toInt()); cornerRadius = dp(s, 16).toFloat() }
                setOnClickListener { field.append((if (field.text.isEmpty() || field.text.endsWith(" ")) "" else " ") + k + " ") }
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(s, 6) }) }
            col.addView(android.widget.HorizontalScrollView(s).apply { isHorizontalScrollBarEnabled = false; addView(chips) })
        }
        col.setOnTouchListener { _, e -> if (e.actionMasked == android.view.MotionEvent.ACTION_OUTSIDE) { close(); true } else false }
        val lp = WindowManager.LayoutParams(s.resources.displayMetrics.widthPixels - dp(s, 24), WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH, PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; y = dp(s, 12)
            @Suppress("DEPRECATION") run { softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE }
        }
        if (runCatching { wm.addView(col, lp) }.isFailure) return
        field.requestFocus()
        field.postDelayed({ (s.getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager).showSoftInput(field, 0) }, 80)
    }

    fun dismiss() {
        main.removeCallbacks(hideRun)
        removeFx()
        val v = bar ?: return
        bar = null; thumb = null; under = null; count = 0
        runCatching { (v.context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeViewImmediate(v) }
    }

    private fun open(c: Context, uri: Uri, action: String) {
        val i = Intent(action).setDataAndType(uri, "image/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        val chooser = if (action == Intent.ACTION_EDIT) Intent.createChooser(i, null) else i
        runCatching { c.startActivity(chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure {
            if (action == Intent.ACTION_EDIT) open(c, uri, Intent.ACTION_VIEW)
        }
    }

    /** Pulse's own editor on the screenshot: crop (with the suggested crop) or the pen. */
    private fun edit(c: Context, uri: Uri, path: String?, tab: Int) {
        val i = Intent(c, com.umutk.pulse.ImageViewActivity::class.java).setData(uri).putExtra(com.umutk.pulse.SHOT_TAB, tab)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (path != null) i.putExtra("path", path)
        runCatching { c.startActivity(i) }.onFailure { open(c, uri, Intent.ACTION_EDIT) }
    }

    /** A copy goes to the share sheet and the screenshot is deleted at once (the copy stays a day in the cache). */
    private fun shareAndDelete(c: Context, uri: Uri, path: String?) {
        val copy = runCatching {
            val dir = File(c.cacheDir, "shots").apply { mkdirs(); listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 86_400_000L }?.forEach { it.delete() } }
            val f = File(dir, (path?.let { File(it).name } ?: "Screenshot_${System.currentTimeMillis()}.png"))
            c.contentResolver.openInputStream(uri)?.use { inp -> f.outputStream().use { inp.copyTo(it) } } ?: return@runCatching null
            f
        }.getOrNull()
        val su = copy?.let { runCatching { androidx.core.content.FileProvider.getUriForFile(c, c.packageName + ".files", it) }.getOrNull() }
        main.post {
            if (su == null) { share(c, uri); return@post }
            val i = Intent(Intent.ACTION_SEND).setType("image/*").putExtra(Intent.EXTRA_STREAM, su).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            runCatching { c.startActivity(Intent.createChooser(i, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            Thread { delete(c, uri, path) }.start()
        }
    }

    /** Reads the text of the screenshot in slices (a long capture is too tall to read at once) and copies it all. */
    private fun copyText(c: Context, uri: Uri) {
        android.widget.Toast.makeText(c, com.umutk.pulse.tr("Reading the text…", "Metin okunuyor…"), android.widget.Toast.LENGTH_SHORT).show()
        Thread {
            val text = runCatching {
                val full = c.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) } ?: return@runCatching null
                val slice = (full.width * 2).coerceAtLeast(800)
                val parts = ArrayList<String>()
                var y = 0
                while (y < full.height) {
                    val h = minOf(slice, full.height - y)
                    val b = Bitmap.createBitmap(full, 0, y, full.width, h)
                    kotlinx.coroutines.runBlocking { com.umutk.pulse.ai.Ocr.read(c.applicationContext, b) }?.trim()?.takeIf { it.isNotEmpty() }?.let { parts += it }
                    if (b !== full) b.recycle()
                    // the slices overlap a little, so a line cut in two is read whole in one of them
                    y += if (h < slice) h else slice - 60
                }
                full.recycle()
                parts.joinToString("\n")
            }.getOrNull()
            main.post {
                if (text.isNullOrBlank()) android.widget.Toast.makeText(c, com.umutk.pulse.tr("No text found", "Metin bulunamadı"), android.widget.Toast.LENGTH_SHORT).show()
                else {
                    (c.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("text", text))
                    if (Build.VERSION.SDK_INT < 33) android.widget.Toast.makeText(c, com.umutk.pulse.tr("Text copied", "Metin kopyalandı"), android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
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
        dismiss(); removeFx()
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
