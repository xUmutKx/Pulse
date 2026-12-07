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
    fun serve(dir: File, u: Uri): WebResourceResponse? {
        if (u.host != HOST) return null
        val rel = Uri.decode(u.encodedPath ?: "/").trimStart('/')
        val f = File(dir, rel)
        if (!f.canonicalPath.startsWith(dir.canonicalPath + File.separator) || !f.isFile) return notFound()
        val m = mime(f)
        val text = m.startsWith("text/") || m.contains("json") || m.contains("xml")
        return WebResourceResponse(m, if (text) "utf-8" else null, 200, "OK", mapOf("Access-Control-Allow-Origin" to "*", "Cache-Control" to "no-cache"), f.inputStream())
    }

    fun url(dir: File, f: File): String = "https://$HOST/" + f.relativeTo(dir).path.split('/').joinToString("/") { Uri.encode(it) }

    /** A WebView set up for pages: scripts, storage, WebGL, zoom, sound without a tap, its own files from [dir]. */
    fun setup(w: WebView, dir: File) {
        w.settings.apply {
            javaScriptEnabled = true; domStorageEnabled = true; databaseEnabled = true
            allowFileAccess = false; allowContentAccess = false
            useWideViewPort = true; loadWithOverviewMode = true
            setSupportZoom(true); builtInZoomControls = true; displayZoomControls = false
            mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            mediaPlaybackRequiresUserGesture = false
        }
        w.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
        w.webChromeClient = WebChromeClient()
        w.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? = runCatching { serve(dir, request.url) }.getOrNull()
        }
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
        val uri = intent?.data ?: run { finish(); return }
        // from Pulse's Files: the real path, so the files beside the page (scripts, models, textures) are served too
        val own = intent.getStringExtra("path")?.let { java.io.File(it) }?.takeIf { it.canRead() && it.parentFile != null }
        val (dir, f) = own?.let { it.absoluteFile.parentFile!! to it } ?: HtmlServe.resolve(this, uri) ?: run {
            android.widget.Toast.makeText(this, com.umutk.pulse.tr("The page could not be opened", "Sayfa açılamadı"), android.widget.Toast.LENGTH_SHORT).show(); finish(); return
        }
        title = f.name
        val w = WebView(this)
        web = w
        w.setBackgroundColor(android.graphics.Color.WHITE)
        HtmlServe.setup(w, dir)
        // full screen: the page takes the whole screen (bars hidden, a swipe shows them for a moment); only a small round back button floats top left
        val root = android.widget.FrameLayout(this)
        root.addView(w, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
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
        if (savedInstanceState == null || w.restoreState(savedInstanceState) == null) w.loadUrl(HtmlServe.url(dir, f))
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
