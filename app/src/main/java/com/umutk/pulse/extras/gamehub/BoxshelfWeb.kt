package com.umutk.pulse.extras.gamehub

import kotlinx.coroutines.flow.first
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.webkit.JavascriptInterface
import com.umutk.pulse.Compat
import com.umutk.pulse.extras.blackout.Privilege
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.activity.compose.BackHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream

/*
 * Game Hub's shelf: Boxshelf's own screen (GPL-3.0, https://github.com/sassiestrhihno/boxshelf-source), run unchanged in a WebView from the app's
 * assets (assets/boxshelf, see NOTICE.txt there). Boxshelf's screen asks one object for its games; pulse-api.js there answers with the games below
 * (PulseHost), and Play starts the game through Pulse. Nothing is fetched from the net: the page, its icons and covers are served from the app.
 */

private const val HOST = "boxshelf.pulse.local"

/**
 * Boxshelf's web pages are a pack now (4 MB less in every APK): read from the APK when an older build still has them, else from the downloaded pack.
 * Game Hub's native shelf is the default; the pack comes the first time the web shelf is wanted.
 */
internal object BoxshelfPack {
    const val ID = "boxshelf-web"
    private fun inApk(c: Context) = runCatching { c.assets.open("boxshelf/index.html").close(); true }.getOrDefault(false)
    fun ready(c: Context) = inApk(c) || com.umutk.pulse.extras.store.PackAuto.installed(c, ID)
    fun ensure(c: Context) { if (!ready(c)) com.umutk.pulse.extras.store.PackAuto.ensure(c, ID) }
    fun open(c: Context, rel: String): java.io.InputStream {
        require(!rel.split('/').any { it == ".." })
        if (inApk(c)) return c.assets.open("boxshelf/$rel")
        return java.io.FileInputStream(java.io.File(com.umutk.pulse.extras.store.StoreInstaller.dataDir(c, ID), rel))
    }
}

/** The app's own pictures and pages for the page: /app/<file> (the assets), /icon/<package> (a PNG), /cover/<package> (the cover picture). */
private fun serve(c: Context, url: android.net.Uri): WebResourceResponse? {
    if (url.host != HOST) return null
    val parts = url.pathSegments
    val kind = parts.firstOrNull() ?: return null
    return runCatching {
        when (kind) {
            "app" -> {
                val rel = parts.drop(1).joinToString("/").ifEmpty { "index.html" }
                val ins = BoxshelfPack.open(c, rel)
                val mime = when (rel.substringAfterLast('.', "").lowercase()) {
                    "html" -> "text/html"; "js" -> "text/javascript"; "css" -> "text/css"; "json" -> "application/json"; "png" -> "image/png"; "jpg", "jpeg" -> "image/jpeg"
                    "svg" -> "image/svg+xml"; "woff2" -> "font/woff2"; "woff" -> "font/woff"; "webp" -> "image/webp"; "glb" -> "model/gltf-binary"; else -> "application/octet-stream"
                }
                WebResourceResponse(mime, "utf-8", ins)
            }
            "icon" -> {
                val pkg = parts.getOrNull(1) ?: return null
                val bmp = GameArt.icon(c, pkg, 256)?.asAndroidBitmap() ?: return null
                val out = java.io.ByteArrayOutputStream(); bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                WebResourceResponse("image/png", null, ByteArrayInputStream(out.toByteArray()))
            }
            "cover" -> {
                val pkg = parts.getOrNull(1) ?: return null
                // a console box style: the game's picture goes in that console's frame, whichever picture the game has (one picked by hand, Steam's, Google
                // Play's). The framed box is made here when it is missing or older than the picture, so no game of the shelf is left without its frame
                val st = CaseCover.styleOf(c, pkg)
                val boxed = if (st == "plain") null else runCatching {
                    val src = CaseCover.source(c, pkg); val cf = CaseCover.file(c, pkg, st)
                    // a game with no cover at all gets its box made from its icon and name, so it is a real case like the others
                    if ((src != null && (!cf.isFile || cf.lastModified() < src.lastModified())) || (src == null && !cf.isFile)) CaseCover.make(c, pkg, st)
                    cf.takeIf { it.isFile }
                }.getOrNull()
                val f = boxed ?: coverFile(c, pkg).takeIf { it.isFile } ?: caseFile(c, pkg).takeIf { it.isFile } ?: steamCoverFile(c, pkg).takeIf { it.isFile } ?: playCoverFile(c, pkg).takeIf { it.isFile } ?: return null
                WebResourceResponse("image/jpeg", null, FileInputStream(f))
            }
            "shot" -> {
                val pkg = parts.getOrNull(1) ?: return null
                val k = parts.getOrNull(2)?.toIntOrNull() ?: return null
                WebResourceResponse("image/jpeg", null, FileInputStream(steamShotFile(c, pkg, k).takeIf { it.isFile } ?: return null))
            }
            "hcover" -> {
                val id = parts.getOrNull(1)?.takeIf { it.all { ch -> ch.isLetterOrDigit() } } ?: return null
                val pkg = HtmlGames.PREFIX + id
                val st = CaseCover.styleOf(c, pkg)
                CaseCover.liveBox(c, pkg, st)?.takeIf { st != "plain" }?.let { return@runCatching WebResourceResponse("image/jpeg", null, ByteArrayInputStream(it)) }
                val own = HtmlGames.coverFile(c, id).takeIf { it.isFile } ?: return null
                android.graphics.BitmapFactory.decodeFile(own.path)?.let { CaseCover.standing(it, 600, 900) }?.let { b ->
                    val out = java.io.ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.JPEG, 88, out); b.recycle()
                    return@runCatching WebResourceResponse("image/jpeg", null, ByteArrayInputStream(out.toByteArray())) }
                WebResourceResponse("image/jpeg", null, FileInputStream(own))
            }
            "mcover" -> {
                val id = parts.getOrNull(1)?.takeIf { it.all { ch -> ch.isLetterOrDigit() || ch == '_' } } ?: return null
                // in a case style the built-in game's picture sits in that case like every other game's
                val pkg = MegaGames.PREFIX + id
                val st = CaseCover.styleOf(c, pkg)
                val cased = if (st == "plain") null else CaseCover.liveBox(c, pkg, st)
                if (cased != null) WebResourceResponse("image/jpeg", null, ByteArrayInputStream(cased)) else {
                    val own = runCatching { c.assets.open("megacovers/$id.webp") }.getOrNull()
                    if (own != null) WebResourceResponse("image/webp", null, own)
                    else { val b = MegaGames.cover(c, id) ?: return null; val bos = java.io.ByteArrayOutputStream(); b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, bos); WebResourceResponse("image/png", null, java.io.ByteArrayInputStream(bos.toByteArray())) }
                }
            }
            "logo" -> {
                val pkg = parts.getOrNull(1) ?: return null
                WebResourceResponse("image/png", null, FileInputStream(steamLogoFile(c, pkg).takeIf { it.isFile } ?: return null))
            }
            "hero" -> {
                val pkg = parts.getOrNull(1) ?: return null
                WebResourceResponse("image/jpeg", null, FileInputStream(steamHeroFile(c, pkg).takeIf { it.isFile } ?: return null))
            }
            else -> null
        }
    }.getOrNull()
}

/** Counts the changes the web shelf must read again (the boxes were made in another style, covers were found): the shelf is keyed by it. */
internal object ShelfSync {
    val rev = androidx.compose.runtime.mutableIntStateOf(0)
    fun bump() { android.os.Handler(android.os.Looper.getMainLooper()).post { rev.intValue++ } }
}

/** The game's box in the chosen console case (none for the Steam style). */
internal fun caseFile(c: Context, pkg: String): java.io.File = CaseCover.fileFor(c, pkg) ?: java.io.File(c.filesDir, "none")

/** Whether Boxshelf's opening animation has ended (the page says so); the shelf's + waits for it. A fallback shows it after a few seconds anyway. */
internal object ShelfIntro { val done = androidx.compose.runtime.mutableStateOf(false) }

/** What the page can ask Pulse for. */
private class PulseHost(val c: Context, val onLaunch: (String) -> Unit, val onDetails: (String) -> Unit, val onBack: () -> Unit, val onSettings: () -> Unit) {
    @JavascriptInterface fun introDone() { android.os.Handler(android.os.Looper.getMainLooper()).post { ShelfIntro.done.value = true } }
    @JavascriptInterface
    fun games(): String {
        val hidden = hiddenSet(c)
        val times = runCatching { playTimes(c, 30) }.getOrDefault(emptyMap())
        val used = runCatching { usageOf(c, 30) }.getOrDefault(emptyMap())
        val arr = JSONArray()
        // the same rule as the library: a hidden game shows only while "show hidden games" is on (hiding itself stays Game Hub's: pm hide, shown for its start)
        val showHidden = prefs(c).getBoolean("showHidden", true)
        // in the mix the shelf is in colour groups (Steam, PS5, Switch, Xbox Series), each group in the order of the library
        loadGames(c).filter { showHidden || it.pkg !in hidden }.sortedBy { CaseCover.groupOf(c, it.pkg) }.forEach { g ->
            val hasCover = coverFile(c, g.pkg).isFile || caseFile(c, g.pkg).isFile || steamCoverFile(c, g.pkg).isFile || playCoverFile(c, g.pkg).isFile ||
                CaseCover.styleOf(c, g.pkg) != "plain"
            arr.put(JSONObject().put("pkg", g.pkg).put("name", g.name).put("hidden", g.pkg in hidden)
                .put("icon", "https://$HOST/icon/${g.pkg}")
                .put("cover", if (hasCover) "https://$HOST/cover/${g.pkg}" else JSONObject.NULL)
                .put("hero", if (steamHeroFile(c, g.pkg).isFile) "https://$HOST/hero/${g.pkg}" else JSONObject.NULL)
                // the disc inside the case is the game's wide picture, so it is not the same picture as the front cover
                .put("logo", if (steamLogoFile(c, g.pkg).isFile) "https://$HOST/logo/${g.pkg}" else JSONObject.NULL)
                .put("rating", ArtFetch.rating(c, g.pkg).ifEmpty { null } ?: JSONObject.NULL)
                // the Steam screenshots for the back of the box (up to four; none until the covers were looked for)
                // the box style the game's box is made in: the spine says its console (Steam: the shelf's own PC spine)
                .put("box", CaseCover.styleOf(c, g.pkg))
                .put("shots", JSONArray((0 until 4).filter { steamShotFile(c, g.pkg, it).isFile }.map { "https://$HOST/shot/${g.pkg}/$it" }))
                .put("playMs", times[g.pkg] ?: 0L).put("lastUsed", used[g.pkg]?.lastTimeUsed ?: 0L))
        }
        // the built-in games (Mega Games), after the phone's own: each a game of the shelf with a drawn cover
        if (MegaGames.enabled(c)) MegaGames.LIST.filter { it.id !in MegaGames.removed(c) }.sortedBy { CaseCover.groupOf(c, MegaGames.PREFIX + it.id) }.forEach { m ->
            arr.put(JSONObject().put("pkg", MegaGames.PREFIX + m.id).put("name", m.name).put("hidden", false).put("cover", "https://$HOST/mcover/${m.id}").put("hero", JSONObject.NULL)
                .put("box", CaseCover.styleOf(c, MegaGames.PREFIX + m.id)).put("shots", JSONArray()).put("playMs", 0L).put("lastUsed", 0L))
        }
        // the games of your own that are web pages (an .html or a .zip added in the shelf's settings)
        HtmlGames.list(c).sortedBy { CaseCover.groupOf(c, HtmlGames.PREFIX + it.id) }.forEach { m ->
            arr.put(JSONObject().put("pkg", HtmlGames.PREFIX + m.id).put("name", m.name).put("hidden", false).put("cover", "https://$HOST/hcover/${m.id}").put("hero", JSONObject.NULL)
                .put("box", CaseCover.styleOf(c, HtmlGames.PREFIX + m.id)).put("shots", JSONArray()).put("playMs", 0L).put("lastUsed", 0L))
        }
        return arr.toString()
    }
    /** Select games: the hidden apps (hidden by Pulse, by another tool, or found by the shell), as [{pkg, name}]. */
    @JavascriptInterface fun hiddenApps(): String = JSONArray().also { a -> hiddenAppsAll(c).forEach { a.put(JSONObject().put("pkg", it.pkg).put("name", it.name)) } }.toString()
    /** Select games: every other app with a launcher icon (not a game of the shelf), as [{pkg, name, on}]; on = it is in the library. */
    @JavascriptInterface fun otherApps(): String {
        val pm = c.packageManager
        val games = loadGames(c).map { it.pkg }.toSet()
        val mine = customSet(c)
        val a = JSONArray()
        runCatching {
            pm.getInstalledApplications(0).filter { it.packageName != c.packageName && it.packageName !in games && pm.getLaunchIntentForPackage(it.packageName) != null }
                .sortedBy { pm.getApplicationLabel(it).toString().lowercase() }
                .forEach { a.put(JSONObject().put("pkg", it.packageName).put("name", pm.getApplicationLabel(it).toString()).put("on", it.packageName in mine)) }
        }
        return a.toString()
    }
    /** Select games: an app is put in the library by hand (or taken out). */
    @JavascriptInterface fun setCustomApp(pkg: String, on: Boolean) { saveCustom(c, if (on) customSet(c) + pkg else customSet(c) - pkg); ShelfSync.bump() }
    /** The case style of the shelf: the id of one of Boxshelf's own cases (pc = a Steam-like case, custom, ps5, ps4, x360, sw ...). */
    /** The guide kept for a game (empty until it was read), and the start of reading it in the background. */
    @JavascriptInterface fun guideCached(pkg: String): String = when {
        MegaGames.isMega(pkg) -> MegaGames.desc(pkg)
        HtmlGames.isHtml(pkg) -> HtmlGames.source(c, pkg).let { from ->
            val desc = GameStore.about(c, pkg)
            if (from == null) desc.ifEmpty { com.umutk.pulse.tr("A web game of your own.", "Kendi eklediğin bir web oyunu.") } else (desc + "\n\n" + com.umutk.pulse.tr("From $from", "Kaynak: $from")).trim()
        }
        else -> GameGuide.cached(c, pkg)
    }
    /** The back cover's button: an app is uninstalled (the system asks first), a built-in game leaves the shelf, a game of your own is deleted. */
    @JavascriptInterface fun removeGame(pkg: String) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            when {
                isWebGame(pkg) -> GameStore.delete(c, pkg)
                else -> uninstallGame(c, pkg)
            }
        }
    }

    /** Details > Hide from shelf for a game of the phone: it is hidden from the phone's own launcher (pm hide, needs root or Shizuku; the shelf keeps it, marked hidden). True when it worked. */
    @JavascriptInterface fun pinHome(pkg: String): Boolean = runCatching { pinGame(c, pkg) }.getOrDefault(false)
    @JavascriptInterface fun hideOnPhone(pkg: String): Boolean {
        if (MegaGames.isMega(pkg) || HtmlGames.isHtml(pkg)) return false
        val ok = runCatching { setGameHidden(c, pkg, true) }.getOrDefault(false)
        if (ok) ShelfSync.bump()
        return ok
    }

    @JavascriptInterface fun guideFetch(pkg: String) { if (MegaGames.isMega(pkg) || HtmlGames.isHtml(pkg)) return; GameGuide.fetchAsync(c, pkg, loadGames(c).firstOrNull { it.pkg == pkg }?.name ?: pkg) }
    /** Pure black screen (the AMOLED setting; by default on when Pulse's own look is AMOLED). */
    /** A text box of the page got the focus: the view takes the focus and the keyboard is asked for (a page in a view does not always bring it up by itself). */
    /**
     * Whether a real game controller is attached (a pad or joystick that has an A button and is not a virtual device): only then does the shelf show its own
     * letter grid and controller prompts; a phone without one types with its own keyboard (a stray gamepad event had brought both keyboards up at once).
     */
    @JavascriptInterface fun hasController(): Boolean = runCatching {
        android.view.InputDevice.getDeviceIds().any { id ->
            val d = android.view.InputDevice.getDevice(id) ?: return@any false
            val s = d.sources
            val pad = (s and android.view.InputDevice.SOURCE_GAMEPAD) == android.view.InputDevice.SOURCE_GAMEPAD || (s and android.view.InputDevice.SOURCE_JOYSTICK) == android.view.InputDevice.SOURCE_JOYSTICK
            pad && !d.isVirtual && d.hasKeys(android.view.KeyEvent.KEYCODE_BUTTON_A).firstOrNull() == true
        }
    }.getOrDefault(true)
    @JavascriptInterface fun showKeyboard() {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            runCatching {
                val w = ShelfJs.web ?: return@post
                w.requestFocus()
                val imm = c.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                // the window's own insets controller first (it brings the keyboard up over a full-screen page too), then the older ask
                var cx: android.content.Context? = w.context
                while (cx is android.content.ContextWrapper && cx !is android.app.Activity) cx = cx.baseContext
                (cx as? android.app.Activity)?.window?.let { win -> runCatching { androidx.core.view.WindowCompat.getInsetsController(win, w).show(androidx.core.view.WindowInsetsCompat.Type.ime()) } }
                imm.showSoftInput(w, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
                // a page in a view often needs a second ask once the field really has the focus
                w.postDelayed({ runCatching { w.requestFocus(); imm.showSoftInput(w, 0) } }, 250)
            }
        }
    }
    /**
     * A text box of the shelf's settings (an API key): a plain Android dialog with a real text field, so the phone's keyboard (Pulse's own when it is the one in use)
     * comes up for sure, which it did not always do inside the page. The answer goes back to the page's __pulseTextDone (null = cancelled).
     */
    @JavascriptInterface fun editText(title: String, value: String) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            val w = ShelfJs.web
            var cx: android.content.Context? = w?.context
            while (cx is android.content.ContextWrapper && cx !is android.app.Activity) cx = cx.baseContext
            val act = cx as? android.app.Activity
            fun back(t: String?) { w?.evaluateJavascript("window.__pulseTextDone&&window.__pulseTextDone(" + (if (t == null) "null" else org.json.JSONObject.quote(t)) + ")", null) }
            if (w == null || act == null || act.isFinishing) { back(null); return@post }
            val et = android.widget.EditText(act).apply {
                setText(value); setSelection(text.length); setSingleLine(true)
                inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS or android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_DONE
            }
            val pad = (20 * act.resources.displayMetrics.density).toInt()
            val box = android.widget.FrameLayout(act).apply { setPadding(pad, pad / 2, pad, 0); addView(et) }
            var done = false
            val d = android.app.AlertDialog.Builder(act).setTitle(title).setView(box)
                .setPositiveButton(android.R.string.ok) { _, _ -> if (!done) { done = true; back(et.text.toString()) } }
                .setNegativeButton(android.R.string.cancel) { _, _ -> if (!done) { done = true; back(null) } }
                .setOnCancelListener { if (!done) { done = true; back(null) } }
                .create()
            d.window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
            et.setOnEditorActionListener { _, _, _ -> d.getButton(android.app.AlertDialog.BUTTON_POSITIVE).performClick(); true }
            d.show()
            et.requestFocus()
        }
    }
    /** The text on the clipboard, for the shelf's own keyboard (Settings: paste a key). */
    @JavascriptInterface fun clipRead(): String = runCatching {
        val cm = c.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(c)?.toString().orEmpty().take(500)
    }.getOrDefault("")
    /** The pure black shelf: only when its switch in the shelf's settings is on (the shelf keeps its coloured look otherwise, whatever the look of Pulse). */
    @JavascriptInterface fun amoled(): Boolean = prefs(c).getBoolean("amoledShelf", false)
    @JavascriptInterface fun caseStyle(): String = prefs(c).getString("caseStyle", "pc") ?: "pc"
    // Game Hub's own settings, read and written from Boxshelf's Settings page: only these keys, each in the type and with the
    // default the Game Hub page uses (the same preferences, so both pages show the same values)
    @JavascriptInterface fun ghGet(key: String): String {
        val p = prefs(c)
        return when (key) {
            "caseStyle" -> p.getString(key, "pc") ?: "pc"
            "sgdbKey", "rawgKey" -> p.getString(key, "") ?: ""
            "grid", "view", "iconMode" -> p.getInt(key, 0).toString()
            "start" -> p.getInt(key, 1).toString()
            "showHidden" -> p.getBoolean(key, true).toString()
            "amoledShelf" -> amoled().toString()
            "playCovers" -> p.getBoolean(key, false).toString()
            "miniGames" -> p.getBoolean(key, true).toString()
            "shelfSounds" -> p.getBoolean(key, true).toString()
            "shelfVolume" -> p.getInt(key, 50).toString()
            "boxStyle" -> CaseCover.style(c)
            "menu" -> GameMenuService.enabled(c).toString()
            "coverHoldMs" -> p.getInt(key, 800).toString()
            "menuHideSecs" -> p.getInt(key, 5).toString()
            "coverIdle2" -> p.getInt(key, 0).toString()
            "coversRunning" -> CoverJob.running.value.toString()
            "theme" -> p.getString(key, "shelf") ?: "shelf"
            "ghLook" -> p.getString(key, "boxshelf") ?: "boxshelf"
            "access" -> Privilege.mode.name
            else -> ""
        }
    }
    @JavascriptInterface fun ghSet(key: String, value: String) {
        // the box style applies to every game's box (made again in the background); the menu asks for its permissions first
        if (key == "boxStyle") {
            if (value in CaseCover.STYLES) { CaseCover.setStyle(c, value); val pkgs = loadGames(c).map { it.pkg }; Thread { CaseCover.applyAll(c, pkgs, value); ShelfSync.bump() }.start() }
            return
        }
        if (key == "menu") { setMenu(value == "true"); return }
        if (key == "coverHoldMs" || key == "coverIdle2" || key == "menuHideSecs") { prefs(c).edit().putInt(key, value.toFloatOrNull()?.toInt() ?: 0).apply(); return }
        // the black background: the page is built again, so the colours start from it
        if (key == "amoledShelf") { prefs(c).edit().putBoolean(key, value == "true").apply(); ShelfSync.bump(); return }
        // the built-in games go on or off the shelf, which reads its games again
        if (key == "miniGames") { prefs(c).edit().putBoolean(key, value == "true").apply(); ShelfSync.bump(); return }
        // the shelf itself: Boxshelf's 3D shelf (default) or Game Hub's CD shelf / grid; Game Hub switches at once
        if (key == "shelfVolume") {
            val v = (value.toFloatOrNull()?.toInt() ?: 50).coerceIn(0, 100)
            prefs(c).edit().putInt(key, v).apply()
            com.umutk.pulse.extras.gamehub.cdshelf.ShelfSound.volume = v / 100f
            com.umutk.pulse.extras.gamehub.cdshelf.ShelfSound.open()
            return
        }
        if (key == "shelfSounds") { prefs(c).edit().putBoolean(key, value == "true").apply(); com.umutk.pulse.extras.gamehub.cdshelf.ShelfSound.enabled = value == "true"; return }
        if (key == "ghLook") { if (value in listOf("boxshelf", "console", "cdrack", "classic")) { prefs(c).edit().putString(key, value).apply(); android.os.Handler(android.os.Looper.getMainLooper()).post { ShelfAsk.look.value = value } }; return }
        if (key == "theme") { if (value in THEMES) prefs(c).edit().putString("theme", value).apply(); return }
        val e = prefs(c).edit()
        when (key) {
            "caseStyle", "sgdbKey", "rawgKey" -> e.putString(key, value)
            "grid", "view", "iconMode", "start" -> e.putInt(key, value.toIntOrNull() ?: 0)
            "showHidden", "playCovers" -> e.putBoolean(key, value == "true")
            else -> return
        }
        e.apply()
    }
    private fun setMenu(on: Boolean) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            if (on && !Compat.canOverlay(c)) {
                runCatching { c.startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:" + c.packageName)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                return@post
            }
            if (on && !usageAllowed(c)) {
                runCatching { c.startActivity(android.content.Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                return@post
            }
            prefs(c).edit().putBoolean("menu", on).apply()
            if (on) GameMenuService.start(c) else GameMenuService.stop(c)
        }
    }
    /** Game Hub's cover search, started and stopped from Boxshelf's Settings page (the key is needed first, as on the Game Hub page). */
    @JavascriptInterface fun ghRun(action: String) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            when (action) {
                "lookCovers" -> if (sgdbKey(c).isNotEmpty()) CoverJob.start(c, loadGames(c))
                "stopCovers" -> CoverJob.cancel()
                "checkAccess" -> Thread { Privilege.detect() }.start()
                // "Add a game" of the shelf's own settings: Game Hub's list of the phone's apps opens
                "add" -> { ShelfAsk.add.value = true }
                "addHtml" -> { ShelfAsk.addHtml.value = true }
                "reshuffle" -> { Thread { CaseCover.applyAll(c, loadGames(c).map { it.pkg }, "mix"); ShelfSync.bump() }.start() }
                "restoreMega" -> { MegaGames.restoreAll(c); ShelfSync.bump() }
                // the grid button of the shelf: Game Hub goes on to its next view (the CD rack)
                "nextView" -> { ShelfAsk.look.value = "cdrack" }
            }
        }
    }
    /** Looks for covers of [query] (the game's name, or what was typed) and hands the list to the page (window.__pulseCovers). */
    @JavascriptInterface fun coverSearch(pkg: String, query: String) {
        Thread {
            val list = runCatching { coverCandidates(c, query.ifBlank { loadGames(c).firstOrNull { it.pkg == pkg }?.name ?: pkg }) }.getOrDefault(org.json.JSONArray())
            ShelfJs.run("window.__pulseCovers&&window.__pulseCovers(" + JSONObject.quote(pkg) + "," + list.toString() + ")")
        }.start()
    }
    /** The cover picked on the page: downloaded, made the game's cover, and the shelf is drawn again. */
    @JavascriptInterface fun coverSet(pkg: String, url: String) {
        Thread { if (setChosenCover(c, pkg, url)) ShelfSync.bump() else ShelfJs.run("window.__pulseCoverFail&&window.__pulseCoverFail()") }.start()
    }
    @JavascriptInterface fun launch(pkg: String) { android.os.Handler(android.os.Looper.getMainLooper()).post { onLaunch(pkg) } }
    @JavascriptInterface fun details(pkg: String) { android.os.Handler(android.os.Looper.getMainLooper()).post { onDetails(pkg) } }
    /** The Settings row of the shelf's menu: Game Hub's own settings (theme, case style, setup). */
    @JavascriptInterface fun settings() { android.os.Handler(android.os.Looper.getMainLooper()).post { onSettings() } }
    @JavascriptInterface fun back() { android.os.Handler(android.os.Looper.getMainLooper()).post { onBack() } }
}

/** A line of script for the shelf's page, from any thread (the answer of a search that ran in the background). */
internal object ShelfJs {
    @Volatile var web: WebView? = null
    fun run(js: String) { android.os.Handler(android.os.Looper.getMainLooper()).post { runCatching { web?.evaluateJavascript(js, null) } } }
}

/** What the shelf's page asks Game Hub to open (its own dialogs): the list of apps to add a game from. */
internal object ShelfAsk { /** The store of the games: "" its list, a package that game's page. */ val store = androidx.compose.runtime.mutableStateOf<String?>(null); val add = androidx.compose.runtime.mutableStateOf(false); val addHtml = androidx.compose.runtime.mutableStateOf(false); val look = androidx.compose.runtime.mutableStateOf<String?>(null) }

/** The WebView of the shelf. [onLaunch] starts a game, [onDetails] opens Pulse's page for it. Back goes one step back inside the shelf (Esc), as Boxshelf does. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun BoxshelfWeb(modifier: Modifier = Modifier, onLaunch: (String) -> Unit, onDetails: (String) -> Unit, onExit: () -> Unit, onSettings: () -> Unit = {}) {
    val ctx = LocalContext.current
    // each time the shelf opens, its opening animation comes first: the + waits for the page to say it ended (or a few seconds)
    androidx.compose.runtime.DisposableEffect(Unit) { ShelfIntro.done.value = false; onDispose { ShelfIntro.done.value = false } }
    // the keyboard lays over the shelf instead of resizing it (a resize on every frame of the keyboard's slide froze the 3D page); the old way comes back when it closes
    androidx.compose.runtime.DisposableEffect(Unit) {
        var cx: android.content.Context? = ctx
        while (cx is android.content.ContextWrapper && cx !is android.app.Activity) cx = cx.baseContext
        val win = (cx as? android.app.Activity)?.window
        val before = win?.attributes?.softInputMode
        win?.setSoftInputMode(((before ?: 0) and android.view.WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST.inv()) or android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        com.umutk.pulse.ImeFree.on = true
        onDispose { com.umutk.pulse.ImeFree.on = false; if (before != null) win.setSoftInputMode(before) }
    }
    androidx.compose.runtime.LaunchedEffect(Unit) { kotlinx.coroutines.delay(4000); ShelfIntro.done.value = true }
    // the pictures of the games (the wide picture, the logo, the four screenshots, the rating) are looked for when the shelf opens, without a button
    androidx.compose.runtime.LaunchedEffect(Unit) {
        // after the opening animation and its music (downloading and decoding pictures during it made it stutter)
        kotlinx.coroutines.withTimeoutOrNull(6000) { androidx.compose.runtime.snapshotFlow { ShelfIntro.done.value }.first { it } }
        kotlinx.coroutines.delay(800)
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { ArtFetch.start(ctx, loadGames(ctx)) }
    }
    val launch by rememberUpdatedState(onLaunch)
    val details by rememberUpdatedState(onDetails)
    val exit by rememberUpdatedState(onExit)
    val settings by rememberUpdatedState(onSettings)
    // "Add an HTML game" in the shelf's settings: a .html or .zip is chosen, copied into Pulse and put on the shelf
    val pickHtml = androidx.activity.compose.rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenDocument()) { uri ->
        if (uri != null) {
            Thread {
                val n = HtmlGames.importCount(ctx, uri); val ok = n > 0
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    android.widget.Toast.makeText(ctx, if (ok) (if (n > 1) com.umutk.pulse.tr("$n games added", "$n oyun eklendi") else com.umutk.pulse.tr("Game added", "Oyun eklendi")) else com.umutk.pulse.tr("This file is not a web game (an .html, or a .zip with an index.html)", "Bu dosya bir web oyunu değil (.html ya da içinde index.html olan .zip)"), android.widget.Toast.LENGTH_LONG).show()
                    if (ok) ShelfSync.bump()
                }
            }.start()
        }
    }
    androidx.compose.runtime.LaunchedEffect(ShelfAsk.addHtml.value) {
        if (ShelfAsk.addHtml.value) { ShelfAsk.addHtml.value = false; pickHtml.launch(arrayOf("text/html", "application/zip", "application/x-zip-compressed", "*/*")) }
    }
    // Back on the bare shelf leaves Game Hub itself (to whatever was before it): the shelf's own Back handler steps aside first, then the system's goes on
    var leaving by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val holder = remember { arrayOfNulls<WebView>(1) }
    val away = remember { booleanArrayOf(false) }
    val pausedAt = remember { longArrayOf(0L) }
    androidx.compose.runtime.LaunchedEffect(Unit) { com.umutk.pulse.extras.launcher.LauncherSounds.preloadAlways(ctx, "win11") }
    val owner = LocalLifecycleOwner.current
    // the shelf is told when Pulse is in front again (a game has closed), and rests while it is away
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_PAUSE) { holder[0]?.onPause(); away[0] = true; pausedAt[0] = android.os.SystemClock.elapsedRealtime() }
            else if (e == Lifecycle.Event.ON_RESUME) {
                val w = holder[0] ?: return@LifecycleEventObserver
                // a moment after coming back the page is asked whether it is there; a blank or white page that does not answer is built again
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    holder[0]?.evaluateJavascript("(function(){try{return !!(document.body&&document.body.children.length>0)}catch(e){return false}})()") { r -> if (r != "true") ShelfSync.bump() }
                }, 3500L)
                // back after a game (or anything that kept Pulse away for a few seconds): the shelf is built again at once, at the place it was left (the page keeps its
                // place), instead of trusting a picture that can stay black. A short absence (the shade, a dialog) keeps the page as it is
                // (no longer rebuilt at once: the page is built again only when it does not answer, below, so the shelf does not flash white and stall on every return)
                w.onResume()
                // the page's return step (the shelf comes back) runs once the page is running again: its timers and frames were stopped while it was away
                w.evaluateJavascript("window.__pulseExited&&window.__pulseExited()", null)
                // back from a game the picture can stay black until something redraws it (a touch did): the layer is reset, and the view is drawn
                // again several times while the window comes back (the first draws can land before it is in front), the page nudged to paint too
                // (the layer type is left alone: switching it to software and back threw the page's 3D drawing away, and the shelf then stayed black with its sounds on)
                w.invalidate(); w.requestLayout()
                val h = android.os.Handler(android.os.Looper.getMainLooper())
                // the page takes away whatever of its own still covers the shelf in black (a step of the return that did not run)
                for (d in longArrayOf(1200L, 3000L)) h.postDelayed({ if (holder[0] === w) w.evaluateJavascript("window.__pulseUnblack&&window.__pulseUnblack()", null) }, d)
                // and when the page draws no frame at all two seconds after it is back (its sounds run, its picture does not), the shelf is made again: a black
                // screen is never left standing
                // (only after the shelf was really left: at its first start the page is still loading, which is not a black screen)
                if (away[0]) {
                    away[0] = false
                    h.postDelayed({ if (holder[0] === w) w.evaluateJavascript("window.__pulseFrame=0;requestAnimationFrame(function(){window.__pulseFrame=1})", null) }, 600L)
                    h.postDelayed({ if (holder[0] === w) w.evaluateJavascript("window.__pulseFrame") { v -> if (holder[0] === w && v == "0" && owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) ShelfSync.bump() } }, 2600L)
                }
                for (d in longArrayOf(100L, 250L, 500L, 900L, 1500L, 2300L)) h.postDelayed({
                    if (holder[0] !== w) return@postDelayed
                    w.invalidate()
                    w.evaluateJavascript("document.documentElement.style.opacity='.999';requestAnimationFrame(function(){document.documentElement.style.opacity=''})", null)
                    if (d == 250L || d == 900L) { w.visibility = android.view.View.INVISIBLE; h.postDelayed({ if (holder[0] === w) w.visibility = android.view.View.VISIBLE }, 40L) }
                }, d)
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs); if (ShelfJs.web === holder[0]) ShelfJs.web = null; holder[0]?.destroy(); holder[0] = null }
    }
    // Back: Esc into the page; the page decides (it closes a panel, a case, a menu); at the top it asks Pulse to leave
    BackHandler(enabled = !leaving) { holder[0]?.evaluateJavascript("window.__pulseBack&&window.__pulseBack()", null) }
    AndroidView(modifier = modifier.fillMaxSize(), factory = { c ->
        WebView(c).also { w ->
            holder[0] = w
            ShelfJs.web = w
            w.setBackgroundColor(android.graphics.Color.BLACK)
            w.isFocusable = true; w.isFocusableInTouchMode = true
            w.settings.javaScriptEnabled = true
            w.settings.domStorageEnabled = true
            w.settings.mediaPlaybackRequiresUserGesture = false
            // the page is laid out for its own sizes: the phone's font size setting must not make the writing bigger than the boxes
            w.settings.textZoom = 100
            // a long press selects nothing (the blue selection) and opens no system menu
            w.isLongClickable = false
            w.setOnLongClickListener { true }
            w.isHapticFeedbackEnabled = false
            w.settings.allowFileAccess = false
            w.settings.allowContentAccess = false
            w.addJavascriptInterface(PulseHost(c.applicationContext, { if (MegaGames.isMega(it)) MegaGames.open(ctx, it) else if (HtmlGames.isHtml(it)) HtmlGames.open(ctx, it) else launch(it) }, { details(it) }, { exit(); leaving = true; android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ (ctx as? androidx.activity.ComponentActivity)?.onBackPressedDispatcher?.onBackPressed() }, 120L) }, { settings() }), "PulseHost")
            w.webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? = serve(c, request.url)
                // the system took the page's process while another app was in front: the shelf is built again instead of staying a black view
                override fun onRenderProcessGone(view: WebView, detail: android.webkit.RenderProcessGoneDetail): Boolean {
                    android.os.Handler(android.os.Looper.getMainLooper()).post { ShelfSync.bump() }
                    return true
                }
            }
            w.loadUrl("https://$HOST/app/index.html?shelf=1&platform=android")
        }
    })
}
