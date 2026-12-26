package com.umutk.pulse.features

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.File

/**
 * Pages of the phone served from a made-up https address, so a page works as it does on a web server:
 * ES modules, import maps, fetch() of its own files and WebGL textures beside it (three.js and the like), which a file:// page is refused.
 * Anything on another address (a CDN) loads from the network as usual.
 */
object HtmlServe {
    const val HOST = "html.pulse.local"

    private fun mime(f: File): String {
        val ext = f.extension.lowercase()
        return when (ext) {
            "js", "mjs", "cjs" -> "text/javascript"; "wasm" -> "application/wasm"; "json", "gltf" -> "application/json"; "glb" -> "model/gltf-binary"
            "html", "htm" -> "text/html"; "xhtml" -> "application/xhtml+xml"; "css" -> "text/css"; "svg" -> "image/svg+xml"
            "hdr", "exr", "bin", "ktx2", "drc" -> "application/octet-stream"
            else -> android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        }
    }

    private fun notFound() = WebResourceResponse("text/plain", "utf-8", 404, "Not found", mapOf("Access-Control-Allow-Origin" to "*"), java.io.ByteArrayInputStream(ByteArray(0)))

    /** The page's own file for [u], or null when [u] is not on the made-up address. */
    fun serve(dir: File, u: Uri, page: File? = null): WebResourceResponse? {
        if (u.host != HOST) return null
        val rel = Uri.decode(u.encodedPath ?: "/").trimStart('/')
        val f = File(dir, rel)
        if (!f.canonicalPath.startsWith(dir.canonicalPath + File.separator) || !f.isFile) return notFound()
        // the page itself may have no extension, or one of another kind (Files opens those as HTML too)
        val m = mime(f).let { if (f == page && it != "image/svg+xml" && it != "application/xhtml+xml") "text/html" else it }
        val text = m.startsWith("text/") || m.contains("json") || m.contains("xml")
        return WebResourceResponse(m, if (text) "utf-8" else null, 200, "OK", mapOf("Access-Control-Allow-Origin" to "*", "Cache-Control" to "no-cache"), f.inputStream())
    }

    fun url(dir: File, f: File): String = "https://$HOST/" + f.relativeTo(dir).path.split('/').joinToString("/") { Uri.encode(it) }

    /** A WebView set up for pages: scripts, storage, WebGL, zoom, sound without a tap, its own files from [dir]. */
    fun setup(w: WebView, dir: File, page: File, gone: () -> Unit) {
        val archive = page.extension.lowercase() in setOf("mht", "mhtml")
        w.settings.apply {
            javaScriptEnabled = true; domStorageEnabled = true; databaseEnabled = true
            allowFileAccess = archive; allowContentAccess = false
            // only a page made for a computer is shrunk to fit: a page made for phones was shrunk too when one thing in it was too wide, which left its bottom empty
            useWideViewPort = true; loadWithOverviewMode = !forPhones(page)
            setSupportZoom(true); builtInZoomControls = true; displayZoomControls = false
            mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            mediaPlaybackRequiresUserGesture = false
        }
        // the page's own process is among the last ones Android stops while the page is on the screen
        if (android.os.Build.VERSION.SDK_INT >= 26) w.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
        w.webChromeClient = WebChromeClient()
        w.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? = runCatching { serve(dir, request.url, page) }.getOrNull()
            // the page ran out of memory: without this Android closes the whole app
            @androidx.annotation.RequiresApi(26) override fun onRenderProcessGone(view: WebView, detail: android.webkit.RenderProcessGoneDetail): Boolean { gone(); return true }
        }
    }

    /** The page says how wide it wants to be on a phone (a viewport tag near its top). */
    private fun forPhones(f: File): Boolean = runCatching {
        f.inputStream().use { i -> val b = ByteArray(65536); var n = 0; while (n < b.size) { val r = i.read(b, n, b.size - n); if (r < 0) break; n += r }; VIEWPORT.containsMatchIn(String(b, 0, n, Charsets.ISO_8859_1)) }
    }.getOrDefault(false)
    private val VIEWPORT = Regex("<meta[^>]+name\\s*=\\s*[\"']?viewport", RegexOption.IGNORE_CASE)

    fun address(dir: File, f: File): String = if (f.extension.lowercase() in setOf("mht", "mhtml")) Uri.fromFile(f).toString() else url(dir, f)

    /** Opens [f] on the page screen. */
    fun open(c: Context, f: File) {
        runCatching { c.startActivity(android.content.Intent(c, HtmlViewActivity::class.java).putExtra("path", f.absolutePath).apply { if (c !is Activity) addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK) }) }
    }

    /**
     * The file behind [uri] and the folder its page may read: a file of the phone is used where it lies (its pictures and scripts beside it work);
     * a file handed over by another app (Telegram, a mail) is copied first, alone.
     */
    fun resolve(c: Context, uri: Uri): Pair<File, File>? = runCatching {
        if (uri.scheme == "file") uri.path?.let { File(it) }?.takeIf { it.canRead() }?.let { return@runCatching it.parentFile!! to it }
        // a file of the phone's storage handed over by a file manager: the real file when Pulse may read it
        runCatching {
            if (uri.authority == "com.android.externalstorage.documents") {
                val id = android.provider.DocumentsContract.getDocumentId(uri)
                if (id.startsWith("primary:")) File(android.os.Environment.getExternalStorageDirectory(), id.removePrefix("primary:")).takeIf { it.canRead() }?.let { return@runCatching it.parentFile!! to it }
            }
            c.contentResolver.query(uri, arrayOf("_data"), null, null, null)?.use { cur -> if (cur.moveToFirst()) cur.getString(0)?.let { File(it) }?.takeIf { it.canRead() }?.let { return@runCatching it.parentFile!! to it } }
        }
        var name = c.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cur -> if (cur.moveToFirst()) cur.getString(0) else null }
            ?: uri.lastPathSegment?.substringAfterLast('/') ?: "page.html"
        name = name.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        if ('.' !in name) name += ".html"
        val dir = File(c.cacheDir, "html_view").apply { deleteRecursively(); mkdirs() }
        val f = File(dir, name)
        c.contentResolver.openInputStream(uri)!!.use { i -> f.outputStream().use { i.copyTo(it) } }
        dir to f
    }.getOrNull()
}

/** An HTML file opened from another app (Telegram, a file manager, a mail): shown at once, full screen, as a web page. */
class HtmlViewActivity : Activity() {
    private var web: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // from Pulse's Files: the real path, so the files beside the page (scripts, models, textures) are served too
        val own = intent?.getStringExtra("path")?.let { java.io.File(it) }?.takeIf { it.canRead() && it.parentFile != null }
        val (dir, f) = own?.let { it.absoluteFile.parentFile!! to it } ?: intent?.data?.let { HtmlServe.resolve(this, it) } ?: run {
            android.widget.Toast.makeText(this, com.umutk.pulse.tr("The page could not be opened", "Sayfa açılamadı"), android.widget.Toast.LENGTH_SHORT).show(); finish(); return
        }
        title = f.name
        // full screen: the page takes the whole screen (bars hidden, a swipe shows them for a moment); only a small round back button floats top left
        val root = android.widget.FrameLayout(this)
        val d = resources.displayMetrics.density
        val back = BackDot(this).apply { setOnClickListener { finish() }; contentDescription = com.umutk.pulse.tr("Back", "Geri") }
        root.addView(back, android.widget.FrameLayout.LayoutParams((40 * d).toInt(), (40 * d).toInt()).apply { leftMargin = (12 * d).toInt(); topMargin = (12 * d).toInt() })
        setContentView(root)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        if (android.os.Build.VERSION.SDK_INT >= 28) window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES }
        androidx.core.view.WindowCompat.getInsetsController(window, root).apply {
            systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
        if (android.os.Build.VERSION.SDK_INT >= 29) root.isForceDarkAllowed = false
        page(root, dir, f, savedInstanceState)
    }

    private var lost = 0L
    /** Puts a fresh page under the back button. One that ran out of memory is opened again; a second time within a minute it is left. */
    private fun page(root: android.widget.FrameLayout, dir: File, f: File, saved: Bundle?) {
        val w = runCatching { WebView(this) }.getOrNull() ?: run { finish(); return }
        web = w
        w.setBackgroundColor(android.graphics.Color.WHITE)
        HtmlServe.setup(w, dir, f) {
            root.removeView(w); w.destroy(); if (web === w) web = null
            val now = android.os.SystemClock.elapsedRealtime()
            if (isFinishing || isDestroyed) return@setup
            if (lost != 0L && now - lost < 60_000) {
                android.widget.Toast.makeText(this, com.umutk.pulse.tr("Not enough memory for this page", "Bu sayfaya bellek yetmedi"), android.widget.Toast.LENGTH_LONG).show(); finish()
            } else { lost = now; page(root, dir, f, null) }
        }
        root.addView(w, 0, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        if (saved == null || w.restoreState(saved) == null) w.loadUrl(HtmlServe.address(dir, f))
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
    }

    override fun onSaveInstanceState(outState: Bundle) { super.onSaveInstanceState(outState); web?.saveState(outState) }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { val w = web; if (w != null && w.canGoBack()) w.goBack() else @Suppress("DEPRECATION") super.onBackPressed() }

    override fun onPause() { web?.onPause(); super.onPause() }
    override fun onResume() { super.onResume(); web?.onResume() }
    override fun onDestroy() { web?.destroy(); web = null; super.onDestroy() }
}

/** The floating back button of the HTML viewer: a dark translucent circle with the Fluent back arrow. */
private class BackDot(c: android.content.Context) : android.view.View(c) {
    private val arrow = androidx.core.graphics.PathParser.createPathFromPathData("M10.2949 19.7152C10.6883 20.1028 11.3215 20.0981 11.7091 19.7047C12.0967 19.3113 12.092 18.6782 11.6986 18.2906L6.32827 12.9992H19.9995C20.5517 12.9992 20.9995 12.5514 20.9995 11.9992C20.9995 11.4469 20.5517 10.9992 19.9995 10.9992H6.33488L11.6986 5.71428C12.092 5.32666 12.0967 4.69351 11.7091 4.3001C11.3215 3.9067 10.6883 3.90201 10.2949 4.28963L3.37073 11.112C2.87382 11.6016 2.87382 12.4032 3.37073 12.8928L10.2949 19.7152Z")
    private val bg = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0x73000000 }
    private val fg = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
    init { isClickable = true; isFocusable = true; elevation = 4f * c.resources.displayMetrics.density }
    override fun onDraw(cv: android.graphics.Canvas) {
        val r = width / 2f
        cv.drawCircle(r, height / 2f, r, bg)
        val k = width * .55f / 24f
        cv.save(); cv.translate((width - 24f * k) / 2f, (height - 24f * k) / 2f); cv.scale(k, k); cv.drawPath(arrow, fg); cv.restore()
    }
}
