package com.umutk.pulse

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.umutk.pulse.features.FilesLook
import com.umutk.pulse.features.FilesPrefs

/** True while the standalone Files app shows a see-through Windows look (MainActivity.Root then draws no opaque layer). */
object FilesGlass { var on by mutableStateOf(false) }

/** "Pulse Files": the same app opened straight on the Files page, with its own launcher entry and task (see MainActivity.handleShare). */
class FilesActivity : MainActivity() {
    private var glass = false
    private var lastOrient = 0

    // the look is process-wide (the photo / office viewers run Cfg.load and reset it): put the Files look back, now and on every resume
    fun applyLook() {
        FilesLook.load(this); FilesLook.applyGlobal()
        val id = FilesLook.theme
        Themes.firstOrNull { it.id == (if (id == "amoled") "material" else id) }?.let { if (Look.theme !== it) Look.theme = it }
        // the mode follows the look: AMOLED is dark; the classic Windows looks are light (a dark mode left from AMOLED or the phone painted their lists,
        // search box and preview black and their writing white); the rest take Pulse's own setting back
        val want = when (id) {
            "amoled" -> "dark"
            "win95", "xp", "win7", "win10" -> "light"
            else -> com.umutk.pulse.ownPrefs(this, "pulse_settings").getString("mode", "system") ?: "system"
        }
        if (Look.mode != want) Look.mode = want
    }

    private fun paint() {
        val night = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        if (glass) window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(0))
        else paintWindow(Look.mode == "dark" || (Look.mode != "light" && night), FilesLook.theme == "amoled", Look.theme)
    }

    /** Win11, Win10 and Win7: the window is see-through (blurred behind on Android 12+); the other looks stay opaque. */
    fun setGlass(on: Boolean) {
        if (on == glass) return
        glass = on; FilesGlass.on = on; paint()
        if (android.os.Build.VERSION.SDK_INT >= 31) safeBlur(window, if (on && getSystemService(android.view.WindowManager::class.java).isCrossWindowBlurEnabled) 40 else 0)
    }

    /** A zip (or another archive) opened from outside: a file path is used as it is, a content Uri is copied to the cache first. */
    private fun archiveFrom(i: android.content.Intent?) {
        val u = i?.data ?: return
        if (i.action != android.content.Intent.ACTION_VIEW) return
        val name0 = if (u.scheme == "file") u.lastPathSegment.orEmpty() else runCatching {
            contentResolver.query(u, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
        }.getOrNull() ?: u.lastPathSegment.orEmpty().substringAfterLast('/')
        // a name without its extension (a download list may give none) takes it from the type, so the archive is read as what it is (a 7z was read as a zip)
        val ext = when (i.type.orEmpty().lowercase()) {
            "application/x-7z-compressed" -> "7z"
            "application/x-rar-compressed", "application/vnd.rar", "application/x-rar" -> "rar"
            "application/x-tar" -> "tar"
            "application/gzip", "application/x-gzip", "application/x-compressed-tar" -> "gz"
            "application/x-bzip2" -> "bz2"
            "application/x-xz" -> "xz"
            "application/zstd", "application/x-zstd" -> "zst"
            "application/json", "text/json", "text/x-json", "application/geo+json" -> "json"
            "text/xml", "application/xml", "application/rss+xml", "application/atom+xml" -> "xml"
            "application/x-plist" -> "plist"
            else -> "zip"
        }
        val name = if (name0.substringAfterLast('/').contains('.')) name0 else (name0.ifEmpty { "archive" } + "." + ext)
        // switches the Home page to Browse at once; the copy that follows (content:// only) used to leave Home showing for about a second first
        com.umutk.pulse.features.FilesLaunch.opening = true
        Thread {
            val f = if (u.scheme == "file") u.path?.let { java.io.File(it) } else runCatching {
                val d = java.io.File(cacheDir, "opened").apply { mkdirs() }
                java.io.File(d, name.substringAfterLast('/')).also { out -> contentResolver.openInputStream(u)?.use { ins -> out.outputStream().use { ins.copyTo(it) } } }
            }.getOrNull()
            // an archive is browsed; XML / JSON (and any other file) opens in Files' own viewer
            runOnUiThread {
                if (f != null && f.isFile && com.umutk.pulse.features.isArchiveFile(f)) com.umutk.pulse.features.FilesLaunch.archive = f
                else if (f != null && f.isFile) com.umutk.pulse.features.FilesLaunch.file = f
                else com.umutk.pulse.features.FilesLaunch.opening = false
            }
        }.start()
    }

    // opaque theme (manifest) by default: a translucent launch window can open "behind" on some launchers; only the glass looks switch to the see-through one
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        alive++
        lastOrient = resources.configuration.orientation
        FilesLook.load(this)
        if (FilesLook.theme == "win11") setTheme(R.style.Theme_Pulse_Files_Glass)
        com.umutk.pulse.features.Backdrop.forceLauncher = FilesLook.theme == "win11" && com.umutk.pulse.filesPrefs(this).getBoolean("launcher_glass", false)
        super.onCreate(savedInstanceState)
        // sideways on a phone the strip beside the camera stayed black and empty: the page now runs under the cutout edge too
        if (android.os.Build.VERSION.SDK_INT >= 28) window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = if (android.os.Build.VERSION.SDK_INT >= 30) android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                else android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        // the folder sizes measured while Files was closed are read in, and the root is measured again in the background
        runCatching { com.umutk.pulse.features.ExDirSizes.warm(this) }
        // with root, Pulse Files becomes every app's file picker once (the switch in Files settings turns it back)
        if (com.umutk.pulse.BuildConfig.ROOT_ALLOWED) com.umutk.pulse.features.PickerTakeover.autoOnce(this)
        com.umutk.pulse.features.PickerTakeover.cover(this)
    }

    // the Files look (default Material) is put in place before the first composition, so the app look never shows first
    /** A folder given by another part of Pulse (Game Hub's data folder): the explorer opens it. */
    private fun dirFrom(i: android.content.Intent?) {
        i?.getStringExtra("open_dir")?.let { com.umutk.pulse.files.home.FilesHomeNav.pendingDir = it }
    }

    override fun beforeContent() {
        archiveFrom(intent)
        dirFrom(intent)
        pageFrom(intent)
        applyLook()
        FilesPrefs.load(this); glass = FilesLook.theme == "win11" && FilesPrefs.glass; FilesGlass.on = glass
        @Suppress("DEPRECATION") overridePendingTransition(0, 0)
        paint()
        if (glass && android.os.Build.VERSION.SDK_INT >= 31) safeBlur(window, 40)
    }

    // every start path re-applies the Files look before the first frame (Pulse's onCreate / viewers' Cfg.load reset the global Look)
    private fun refresh() { applyLook(); setGlass(FilesLook.theme == "win11" && FilesPrefs.glass); paint() }
    override fun onStart() { refresh(); super.onStart() }

    /**
     * Turned sideways and back, the window sometimes kept the old size: the page sat in the middle, cut off on the right, until it was opened again.
     * The window is laid out again for the new size, and if its content still does not fill the screen a moment later the page is built again.
     */
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        val decor = window.decorView
        runCatching { window.setLayout(android.view.WindowManager.LayoutParams.MATCH_PARENT, android.view.WindowManager.LayoutParams.MATCH_PARENT) }
        decor.requestLayout()
        // turned between upright and sideways (also when another app forced the turn): the page is built again for the new shape. The size check below missed
        // the case where the window had the new size but the page kept the old layout (half of it drawn); the folder, scroll and look are kept (saved state).
        val o = newConfig.orientation
        if (lastOrient != 0 && o != lastOrient) { lastOrient = o; decor.postDelayed({ if (!isFinishing && !isDestroyed) recreate() }, 120); return }
        lastOrient = o
        decor.postDelayed({
            if (isFinishing || isDestroyed) return@postDelayed
            val content = findViewById<android.view.View>(android.R.id.content) ?: return@postDelayed
            val want = if (android.os.Build.VERSION.SDK_INT >= 30) windowManager.currentWindowMetrics.bounds.let { it.width() to it.height() }
                else resources.displayMetrics.let { it.widthPixels to it.heightPixels }
            // the content is narrower or wider than the window by a lot (status / navigation bars excepted): built again
            if (kotlin.math.abs(content.width - want.first) > want.first / 6 || kotlin.math.abs(decor.height - want.second) > want.second / 6) recreate()
        }, 450)
    }
    override fun onNewIntent(intent: android.content.Intent) { refresh(); archiveFrom(intent); dirFrom(intent); pageFrom(intent); super.onNewIntent(intent) }

    /** The low-space notification asks for the cleanup page. */
    private fun pageFrom(i: android.content.Intent?) { if (i?.getStringExtra("pulse_care") != null) { com.umutk.pulse.features.FilesLaunch.tool = i.getStringExtra("pulse_care"); i.removeExtra("pulse_care") } }
    override fun onResume() { refresh(); super.onResume() }

    // quiet: the volume keys walk the bottom tabs round (up goes forward, down goes back, the ends join); while something plays they stay the volume
    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        val up = keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP
        if ((up || keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN) && !mediaPlaying()) {
            if ((event?.repeatCount ?: 0) == 0) { com.umutk.pulse.files.home.FilesHomeNav.tabDelta = if (up) 1 else -1; com.umutk.pulse.files.home.FilesHomeNav.tabKick++ }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    // the look is process-wide: give Pulse its own back as soon as Files is not on screen
    private fun restorePulse() { Cfg.load(this); Opt.load(this) }
    override fun onStop() { super.onStop(); restorePulse() }
    override fun onDestroy() {
        super.onDestroy(); restorePulse(); if (isFinishing && !isChangingConfigurations) com.umutk.pulse.features.ExColState.clear()
        // Files has a process of its own (:files) and nothing else runs in it: once the last window is closed the process is ended (it stayed in the background, with its
        // memory and a little work, after Files was closed). A new window opened within a moment keeps it.
        alive--
        if (isFinishing && !isChangingConfigurations) android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ if (alive <= 0) android.os.Process.killProcess(android.os.Process.myPid()) }, 1500L)
    }

    companion object { @Volatile private var alive = 0 }
}
