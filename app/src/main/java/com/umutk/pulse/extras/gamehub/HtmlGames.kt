package com.umutk.pulse.extras.gamehub

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipInputStream

/*
 * Games of your own that are web pages: a single .html file, or a .zip with an index.html (and its pictures, scripts, sounds). They are copied into Pulse's
 * own folder, get a box drawn from their name and kind, sit on the shelf like any game and open full screen in their own window, every game under an address of its own
 * (so one game's saves never meet another's).
 */
internal object HtmlGames {
    const val PREFIX = "html:"
    class Item(val id: String, val name: String, val desc: String)

    private fun root(c: Context) = com.umutk.pulse.BigFiles.dir(c, "htmlgames").apply { mkdirs() }
    fun dir(c: Context, id: String) = if (ArcadePack.owns(id)) ArcadePack.dir(c, id) else File(root(c), id)
    fun coverFile(c: Context, id: String) = File(dir(c, id), "cover.jpg")
    fun isHtml(pkg: String) = pkg.startsWith(PREFIX)
    fun idOf(pkg: String) = pkg.removePrefix(PREFIX)
    /** Where a game that comes with a pack and is not ours is from (the pack says it in the game's folder); null for the others. */
    fun source(c: Context, pkg: String): String? = if (!isHtml(pkg)) null else runCatching { File(dir(c, idOf(pkg)), "source.txt").readText().trim().takeIf { it.isNotEmpty() } }.getOrNull()

    fun list(c: Context): List<Item> = runCatching {
        val a = JSONArray(prefs(c).getString("htmlGames", "[]"))
        List(a.length()) { i -> a.getJSONObject(i).let { Item(it.getString("id"), it.getString("name"), it.optString("desc")) } }
    }.getOrDefault(emptyList()).filter { File(dir(c, it.id), "index.html").isFile }
        // the games added before the drawn boxes get theirs once
        .onEach { if (!File(dir(c, it.id), COVER_MARK).isFile) runCatching { makeCover(c, it.id, it.name, it.desc) } } +
        // the Arcade pack's games: their own cover where they came with one, a drawn box otherwise
        ArcadePack.games(c).also { ArcadePack.drawCovers(c, it) } +
        runCatching { Online.items(c) }.getOrDefault(emptyList())

    fun get(c: Context, pkg: String): Item? = list(c).firstOrNull { it.id == idOf(pkg) }

    /** Web games that live on their own site and are played there (never copied into the app: their licences allow playing them, not handing them out).
     *  Shown with the web games under "html:on…", with a drawn box. */
    internal object Online {
        class Game(val id: String, val name: String, val desc: String, val url: String, val needsGpu: Boolean = false)
        val ALL = listOf(
            Game("onvoidstruck", "Voidstruck", "A whole galaxy to fly, land on and walk. Space exploration.", "https://voidstruck.com/play/", needsGpu = true),
        )
        fun owns(id: String) = id.startsWith("on") && ALL.any { it.id == id }
        fun of(id: String) = ALL.firstOrNull { it.id == id }
        private fun hidden(c: Context) = c.getSharedPreferences("gamehub", Context.MODE_PRIVATE).getStringSet("onHidden", emptySet()) ?: emptySet()
        fun hide(c: Context, id: String) { c.getSharedPreferences("gamehub", Context.MODE_PRIVATE).edit().putStringSet("onHidden", hidden(c) + id).apply() }
        fun show(c: Context, id: String) { c.getSharedPreferences("gamehub", Context.MODE_PRIVATE).edit().putStringSet("onHidden", hidden(c) - id).apply() }
        fun items(c: Context): List<Item> = ALL.filter { it.id !in hidden(c) }.map { g ->
            if (!File(dir(c, g.id), COVER_MARK).isFile) runCatching { dir(c, g.id).mkdirs(); makeCover(c, g.id, g.name, g.desc) }
            Item(g.id, g.name, g.desc)
        }
    }

    private fun save(c: Context, l: List<Item>) {
        val a = JSONArray(); l.filter { !ArcadePack.owns(it.id) && !Online.owns(it.id) }.forEach { a.put(JSONObject().put("id", it.id).put("name", it.name).put("desc", it.desc)) }
        prefs(c).edit().putString("htmlGames", a.toString()).apply()
    }

    private fun displayName(c: Context, uri: Uri): String? = runCatching {
        c.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
    }.getOrNull()

    /** Takes a chosen .html or .zip into the app; true when a game was made of it. A .zip whose folders each hold an index.html is a pack: every folder becomes a game of its own. */
    fun import(c: Context, uri: Uri): Boolean = importCount(c, uri) > 0

    /** Like [import], and says how many games were made (a pack makes many). */
    fun importCount(c: Context, uri: Uri): Int = runCatching {
        val fileName = displayName(c, uri).orEmpty()
        val stamp = java.lang.Long.toString(System.currentTimeMillis(), 36)
        val id = "h$stamp"
        val d = dir(c, id).apply { mkdirs() }
        val input = java.io.BufferedInputStream(c.contentResolver.openInputStream(uri) ?: return 0)
        input.use { inp ->
            inp.mark(4)
            val head = ByteArray(2).also { if (inp.read(it) < 2) { d.deleteRecursively(); return 0 } }
            inp.reset()
            val zip = head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte()
            if (zip) {
                var total = 0L
                ZipInputStream(inp).use { z ->
                    while (true) {
                        val e = z.nextEntry ?: break
                        val out = File(d, e.name)
                        // a name that leaves the game's own folder is skipped
                        if (!out.canonicalPath.startsWith(d.canonicalPath + File.separator)) continue
                        if (e.isDirectory) { out.mkdirs(); continue }
                        out.parentFile?.mkdirs()
                        out.outputStream().use { o -> total += z.copyTo(o) }
                        if (total > 1_500_000_000L) { d.deleteRecursively(); return 0 }
                    }
                }
            } else {
                val bytes = inp.readBytes()
                if (bytes.size > 80_000_000) { d.deleteRecursively(); return 0 }
                File(d, "index.html").writeBytes(bytes)
            }
        }
        // a pack: no index.html at the top, two or more folders that each start with one
        if (!File(d, "index.html").isFile) {
            val games = d.listFiles()?.filter { it.isDirectory && File(it, "index.html").isFile }.orEmpty().sortedBy { it.name }
            if (games.size >= 2) {
                val made = ArrayList<Item>()
                games.forEachIndexed { i, g ->
                    val gid = "h$stamp" + "p$i"
                    val gd = dir(c, gid)
                    if (!g.renameTo(gd)) { g.copyRecursively(gd, true); g.deleteRecursively() }
                    made += finish(c, gid, g.name)
                }
                d.deleteRecursively()
                save(c, list(c) + made)
                return made.size
            }
            // the page to start: index.html inside the single folder the archive was packed in
            val inner = d.walkTopDown().maxDepth(3).firstOrNull { it.isFile && it.name.equals("index.html", true) }
            if (inner == null) { d.deleteRecursively(); return 0 }
            val base = inner.parentFile!!
            if (base != d) { base.listFiles()?.forEach { it.renameTo(File(d, it.name)) } }
            if (!File(d, "index.html").isFile) { d.deleteRecursively(); return 0 }
        }
        save(c, list(c) + finish(c, id, fileName))
        // the game is opened once for a few seconds, plays itself, and a busy frame of it becomes its cover (the drawn one stands until then)
        runCatching { c.startActivity(Intent(c, HtmlGameActivity::class.java).putExtra("id", id).putExtra("shoot", true).apply { if (c !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }) }
        1
    }.getOrDefault(0)

    /** Names a game from its page (title, then the file or folder name) and draws its box. */
    private fun finish(c: Context, id: String, fileName: String): Item {
        val d = dir(c, id)
        val text = runCatching { File(d, "index.html").readText().take(200_000) }.getOrDefault("")
        val title = Regex("<title[^>]*>([^<]{1,80})</title>", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }
        val name = (title ?: fileName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').trim().takeIf { it.isNotEmpty() } ?: "HTML game").take(60)
        val desc = Regex("<meta[^>]+name=[\"']description[\"'][^>]+content=[\"']([^\"']{1,300})", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)?.trim().orEmpty()
        makeCover(c, id, name, desc)
        return Item(id, name, desc)
    }

    fun remove(c: Context, pkg: String) {
        val id = idOf(pkg)
        if (ArcadePack.owns(id)) { GameStore.erase(c, id); return }
        if (Online.owns(id)) { Online.hide(c, id); return }
        dir(c, id).deleteRecursively()
        save(c, list(c).filter { it.id != id })
    }

    /** Marks a game whose box is the drawn one (older games get theirs once, see [list]). */
    private const val COVER_MARK = "cover.v2"
    /** True when the game's cover is the box drawn on the phone (not one it came with). */
    fun drawnCover(c: Context, id: String) = File(dir(c, id), COVER_MARK).isFile

    /** The box drawn for a web game when it is added (see [CoverArt]): its kind and mark read from its name and description. */
    internal fun makeCover(c: Context, id: String, name: String, desc: String) {
        val (cat, icon) = CoverArt.guess("$name $desc")
        val bmp = CoverArt.draw(600, 900, name, icon, cat, name)
        File(dir(c, id), "cover.jpg").outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        bmp.recycle()
        File(dir(c, id), COVER_MARK).writeText("")
    }

    fun open(c: Context, pkg: String, /** What the game is told as it starts, as in an address. */ say: String = "") {
        val id = idOf(pkg)
        Online.of(id)?.let { g ->
            runCatching { c.startActivity(Intent(c, HtmlGameActivity::class.java).putExtra("id", id).putExtra("url", g.url).putExtra("gpu", g.needsGpu).apply { if (c !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }) }
            return
        }
        if (!File(dir(c, id), "index.html").isFile) return
        // the creatures caught in the streets of the map go along into the hunt's own book
        val got = if (id == "arcyumurcak") c.getSharedPreferences("map3d", Context.MODE_PRIVATE).let { p -> (p.getString("imps_in", "") ?: "").also { if (it.isNotEmpty()) p.edit().remove("imps_in").apply() } } else ""
        val gift = if (id == "arcyumurcak") c.getSharedPreferences("map3d", Context.MODE_PRIVATE).let { p -> (p.getString("imps_gift", "") ?: "").also { if (it.isNotEmpty()) p.edit().remove("imps_gift").apply() } } else ""
        val said = listOf(say, if (got.isEmpty()) "" else "got=$got", if (gift.isEmpty()) "" else "gift=$gift").filter { it.isNotEmpty() }.joinToString("&")
        runCatching { c.startActivity(Intent(c, HtmlGameActivity::class.java).putExtra("id", id).putExtra("say", said).apply { if (c !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }) }
    }
}

/** One game of your own, full screen. Its files are served from its folder under an address of its own; Back leaves it. */
class HtmlGameActivity : Activity() {
    private var web: WebView? = null
    private val suffix = ".hgame.pulse.local"
    private var runner: ShotRunner? = null
    private var link: GameLink? = null
    /** Our own game this page is, as the list of updates names it. */
    private var mine = ""

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val id = intent.getStringExtra("id")?.takeIf { it.all { ch -> ch.isLetterOrDigit() } } ?: run { finish(); return }
        if (id.startsWith("arc")) { mine = id.removePrefix("arc"); GameUpdates.open += mine }
        val base = HtmlGames.dir(this, id)
        val w = WebView(this)
        web = w
        w.setBackgroundColor(Color.BLACK)
        w.settings.javaScriptEnabled = true
        w.settings.domStorageEnabled = true
        w.settings.mediaPlaybackRequiresUserGesture = false
        w.settings.textZoom = 100
        w.settings.allowFileAccess = false
        w.isLongClickable = false
        w.setOnLongClickListener { true }
        val shoot = intent.getBooleanExtra("shoot", false)
        val online = HtmlGames.Online.of(id)
        if (online != null) {
            // a game played on its own site: the page is loaded from there, nothing is served from the phone
            val gpu = intent.getBooleanExtra("gpu", false)
            w.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String?) {
                    // a game that needs WebGPU opens in the browser when this phone's WebView has none
                    if (gpu) view.evaluateJavascript("(function(){return !!navigator.gpu})()") { has ->
                        if (has != "true" && !isFinishing) {
                            runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(online.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            finish()
                        }
                    }
                    view.evaluateJavascript(TouchPad.JS, null)
                    // straight into the game: the title page's own "Continue" (else "New journey" / "Play") is pressed once it shows (for up to 20 s)
                    view.evaluateJavascript("""(function(){if(window.__pulseSkip)return;window.__pulseSkip=1;var n=0,t=setInterval(function(){if(++n>80){clearInterval(t);return}
                        var bs=[].slice.call(document.querySelectorAll('button,a,[role=button],div')).filter(function(b){return b.offsetParent&&b.children.length==0});
                        var pick=function(re){return bs.find(function(b){return re.test((b.textContent||'').trim())})};
                        var b=pick(/^(Continue|Resume)\b/i)||pick(/^(New journey|Play|Start)\b/i);if(b){clearInterval(t);b.click()}},250)})()""", null)
                    if (runner != null || isFinishing) return
                    // the cover is a frame of the game itself: never the title page or a menu (a visible "New journey" / pause button means not in the game)
                    val inGame: ((Boolean) -> Unit) -> Unit = { cb -> view.evaluateJavascript("(function(){return ![...document.querySelectorAll('button,a,div')].some(function(b){return b.offsetParent&&b.children.length==0&&/^(New journey|Continue|Resume)\\b/i.test((b.textContent||'').trim())})})()") { r -> cb(r == "true") } }
                    runner = ShotRunner(this@HtmlGameActivity, view, HtmlGames.PREFIX + id, false, inGame, { }).also { it.start() }
                }
                // the page is kept on the phone after the first visit (and fetched while online), so the game opens with no connection too
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                    if (request.method != "GET") return null
                    val u = request.url; val home = Uri.parse(online.url).host ?: return null
                    if (u.host != home) return null
                    return OfflineCopy.serve(this@HtmlGameActivity, base, u.toString())
                }
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val h = request.url.host ?: return true
                    val home = Uri.parse(online.url).host ?: return true
                    if (h == home || h.endsWith(".$home")) return false
                    runCatching { startActivity(Intent(Intent.ACTION_VIEW, request.url).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    return true
                }
            }
            setContentView(w, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            immersive()
            w.loadUrl(online.url)
            return
        }
        w.webViewClient = object : WebViewClient() {
            // from a table game to the games room and from the room to the game taken off its shelf: one page at a time stays open
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val to = request.url.host?.takeIf { it.endsWith(suffix) }?.removeSuffix(suffix) ?: return false
                // a game's way out leads to the index above its own folder, which here is the game again: it is taken as leaving
                if (to == id && request.isForMainFrame && request.url.path == "/index.html" && request.url.query == null) { onBackPressed(); return true }
                if (to == id) return false
                // the library behind the room's door opens any game, or Game Hub's list
                if (id == ROOM && to == GameLibrary.HOST) { GameLibrary.go(this@HtmlGameActivity, request.url); return true }
                if (ArcadePack.table(id) && ArcadePack.table(to) && File(HtmlGames.dir(this@HtmlGameActivity, to), "index.html").isFile) {
                    startActivity(Intent(this@HtmlGameActivity, HtmlGameActivity::class.java).putExtra("id", to).putExtra("say", request.url.query ?: "").putExtra("table", request.url.encodedFragment ?: "").putExtra("room", id == ROOM))
                    finish(); runCatching { @Suppress("DEPRECATION") overridePendingTransition(0, 0) }
                }
                return true
            }
            // frames of the game are taken for its cover: right after it is added it plays itself for a few seconds, later while it is played
            override fun onPageFinished(view: WebView, url: String?) {
                if (runner != null || isFinishing) return
                runner = ShotRunner(this@HtmlGameActivity, view, HtmlGames.PREFIX + id, shoot, { cb -> cb(true) }, { if (shoot) finish() }).also { it.start() }
            }
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                val u = request.url
                val host = u.host ?: return null
                if (host == "thearcadeshelf.com" || host == "www.thearcadeshelf.com") return arcadeShelf(u.toString(), base)
                if (!host.endsWith(suffix)) return null
                if (host != id + suffix) return WebResourceResponse("text/plain", "utf-8", 404, "Not found", emptyMap(), java.io.ByteArrayInputStream(ByteArray(0)))
                val rel = (u.path ?: "/").trimStart('/').ifEmpty { "index.html" }
                if (id == ROOM && rel.startsWith("_lib/")) return GameLibrary.serve(this@HtmlGameActivity, u) ?: WebResourceResponse("text/plain", "utf-8", 404, "Not found", emptyMap(), java.io.ByteArrayInputStream(ByteArray(0)))
                // the people of the night lie once in the pack, for all the tables
                val people = rel == "people.bin"
                val f = if (people) File(base.parentFile, "salon/people.bin") else File(base, rel)
                if (!people && !f.canonicalPath.startsWith(base.canonicalPath + File.separator) || !f.isFile) return WebResourceResponse("text/plain", "utf-8", 404, "Not found", emptyMap(), java.io.ByteArrayInputStream(ByteArray(0)))
                val ext = f.extension.lowercase()
                if (ext == "html" || ext == "htm") return WebResourceResponse("text/html", "utf-8", java.io.ByteArrayInputStream(GameSaves.inject(f.readBytes())))
                val mime = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: when (ext) { "js", "mjs" -> "application/javascript"; "wasm" -> "application/wasm"; "json" -> "application/json"; else -> "application/octet-stream" }
                return WebResourceResponse(mime, if (mime.startsWith("text/") || mime.contains("javascript") || mime.contains("json")) "utf-8" else null, f.inputStream())
            }
        }
        // our own table games can be played by two people, each on a phone of their own
        if (ArcadePack.table(id)) link = GameLink(this, w, id, base).also { w.addJavascriptInterface(it, "PulseLink") }
        // what the game saves is copied into a file of Pulse's as it is written (GameSaves)
        w.addJavascriptInterface(GameSaves.Bridge(this, id), "PulseSave")
        setContentView(w, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        immersive()
        w.loadUrl("https://$id$suffix/index.html" + (intent.getStringExtra("say")?.takeIf { it.isNotEmpty() && it.all { ch -> ch.isLetterOrDigit() || ch == '=' || ch == '&' } }?.let { "?$it" } ?: "") +
            // the online table that moves here from another game, with everybody at it (_online.js)
            (intent.getStringExtra("table")?.takeIf { TABLE.matches(it) }?.let { "#$it" } ?: ""))
    }

    /**
     * The Arcade pack's pages were saved from thearcadeshelf.com with that address put before every picture made in the page ("https://thearcadeshelf.com/<game>/" + a
     * data: picture): the site answers those with 403 and the game showed empty boxes. The picture is in the address itself, so it is given straight back; a real file of the
     * site is read from the game's own folder, else fetched once and kept there, so it never goes to the site again.
     */
    private fun arcadeShelf(url: String, base: File): WebResourceResponse? {
        val empty = WebResourceResponse("text/plain", "utf-8", 404, "Not found", emptyMap(), java.io.ByteArrayInputStream(ByteArray(0)))
        val at = url.indexOf("data:")
        if (at > 0) return runCatching {
            val d = url.substring(at + 5)
            val comma = d.indexOf(','); if (comma < 0) return empty
            val head = d.substring(0, comma); val body = d.substring(comma + 1)
            val mime = head.substringBefore(';').ifEmpty { "text/plain" }
            val bytes = if (head.endsWith(";base64")) android.util.Base64.decode(Uri.decode(body), android.util.Base64.DEFAULT) else Uri.decode(body).toByteArray()
            WebResourceResponse(mime, null, java.io.ByteArrayInputStream(bytes))
        }.getOrDefault(empty)
        val path = Uri.parse(url).path?.trimStart('/') ?: return empty
        // "<game>/<file>": the game's own folder holds the file under <file> (the first part is the site's folder for the game)
        val rel = path.substringAfter('/', path)
        val local = File(base, "site/$rel").takeIf { it.canonicalPath.startsWith(base.canonicalPath + File.separator) } ?: return empty
        if (!local.isFile) runCatching {
            val c = java.net.URL("https://thearcadeshelf.com/$path").openConnection() as java.net.HttpURLConnection
            c.connectTimeout = 8000; c.readTimeout = 15000
            c.setRequestProperty("Referer", "https://thearcadeshelf.com/${path.substringBefore('/')}/")
            c.setRequestProperty("User-Agent", android.webkit.WebSettings.getDefaultUserAgent(this))
            if (c.responseCode in 200..299) { local.parentFile?.mkdirs(); val tmp = File(local.path + ".part"); c.inputStream.use { i -> tmp.outputStream().use { i.copyTo(it) } }; tmp.renameTo(local) }
            c.disconnect()
        }
        if (!local.isFile) return empty
        val mime = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(local.extension.lowercase()) ?: "application/octet-stream"
        return WebResourceResponse(mime, null, local.inputStream())
    }

    private fun immersive() {
        runCatching {
            val c = androidx.core.view.WindowInsetsControllerCompat(window, window.decorView)
            c.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            c.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) { super.onWindowFocusChanged(hasFocus); if (hasFocus) immersive() }
    /** The game is told it is being left, so that it saves, and its save is copied at once. [then] is told whether an online table was open (_online.js): its goodbye, or the game handed on to the next host, is still on its way. */
    private fun keepSave(then: ((Boolean) -> Unit)? = null) {
        val w = web
        if (w == null || HtmlGames.Online.of(intent.getStringExtra("id").orEmpty()) != null) { then?.invoke(false); return }
        w.evaluateJavascript(if (then == null) "window.__pulseSave&&__pulseSave()" else "(function(){var r=false;try{r=!!Online.room}catch(e){}try{dispatchEvent(new Event('pagehide'))}catch(e){}window.__pulseSave&&__pulseSave();return r})()", then?.let { t -> android.webkit.ValueCallback<String> { r -> t(r == "true") } })
    }
    override fun onPause() { super.onPause(); keepSave(); web?.onPause() }
    override fun onResume() { super.onResume(); web?.onResume() }
    override fun onRequestPermissionsResult(code: Int, names: Array<out String>, got: IntArray) { super.onRequestPermissionsResult(code, names, got); if (code == GameLink.ASK) link?.allowed() }
    override fun onDestroy() { runner?.stop(save = true); runner = null; link?.close(); link = null; web?.let { (it.parent as? ViewGroup)?.removeView(it); it.destroy() }; web = null; if (mine.isNotEmpty()) { GameUpdates.open -= mine; GameUpdates.soon(this) }; super.onDestroy() }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // a game taken off the shelf goes back to the games room
        val id = intent.getStringExtra("id")
        var left = false
        val leave = {
            if (!left && !isFinishing) {
                left = true
                if (intent.getBooleanExtra("room", false) && id != null && id != ROOM && File(HtmlGames.dir(this, ROOM), "index.html").isFile) startActivity(Intent(this, HtmlGameActivity::class.java).putExtra("id", ROOM).putExtra("say", (if (intent.getBooleanExtra("lib", false)) "lib=" else "from=") + id.removePrefix("arc")))
                finish()
            }
        }
        keepSave { table -> val w = web; if (table && w != null) w.postDelayed({ leave() }, 500) else leave() }
        // a page that does not answer is left all the same
        web?.postDelayed({ leave() }, 1100)
    }

    private companion object { const val ROOM = "arcsalon"; val TABLE = Regex("oda=[A-Z0-9]{8}&ad=[A-Za-z0-9%._~!*'()-]{0,200}(&dog=1)?(&k=[0-9a-f]{64})?(&ev=[1-8])?(&al=[0-9a-f.]{0,220})?") }
}

/** The Arcade pack (extras/packs/arcade.zip, built by scripts/arcadepack.py): small web games, one folder each, shown with the web games
 *  as "html:arc<folder>". Fetched once by itself when Game Hub lists its games and the pack is missing or older than this APK expects. */
internal object ArcadePack {
    const val ID = "arcade"
    private const val P = "arc"
    fun owns(id: String) = id.startsWith(P) && !id.startsWith("h")
    fun dir(c: Context, id: String): File { val n = id.removePrefix(P); if (n in TABLES) File(com.umutk.pulse.extras.store.StoreInstaller.dataDir(c, TABLE), n).let { if (File(it, "index.html").isFile) return it }; return File(com.umutk.pulse.extras.store.StoreInstaller.dataDir(c, ID), n) }
    /** Our own card and tile games come in a small pack of their own, long before the large one is there. */ const val TABLE = "tables"
    private val TABLES = listOf("salon", "tavla", "bilardo", "minigolf", "pasyans", "okey", "okey101", "batak", "pisti", "langirt", "hokey", "tapu", "kandil", "katmer", "iksir", "fisek", "dama", "satranc", "yirmibir", "tombala", "lastspoon", "kurbaga", "yasak", "tepsi", "yumurcak", "oba")
    fun table(id: String) = owns(id) && id.removePrefix(P) in TABLES
    fun hidden(c: Context): Set<String> = c.getSharedPreferences("gamehub", Context.MODE_PRIVATE).getStringSet("arcHidden", emptySet()) ?: emptySet()
    fun show(c: Context, id: String) { c.getSharedPreferences("gamehub", Context.MODE_PRIVATE).edit().putStringSet("arcHidden", hidden(c) - id).commit() }
    fun hide(c: Context, id: String) { c.getSharedPreferences("gamehub", Context.MODE_PRIVATE).edit().putStringSet("arcHidden", hidden(c) + id).apply() }
    @Volatile private var cache: Pair<Long, List<HtmlGames.Item>>? = null
    fun games(c: Context): List<HtmlGames.Item> {
        ensure(c); ensure(c, TABLE)
        // what was deleted comes back with a new pack: its files go again
        val h = hidden(c); if (h.isNotEmpty()) runCatching { GameStore.sweep(c, h) }
        return every(c).filter { it.id !in h }
    }
    /** Every game whose files are on the phone, the hidden ones too. */
    fun every(c: Context): List<HtmlGames.Item> {
        val small = com.umutk.pulse.extras.store.StoreInstaller.dataDir(c, TABLE)
        val base = com.umutk.pulse.extras.store.StoreInstaller.dataDir(c, ID)
        val stamp = base.lastModified() * 31 + small.lastModified()
        val all = cache?.takeIf { it.first == stamp }?.second ?: ((TABLES.map { dir(c, P + it) } + (base.listFiles()?.sortedBy { it.name }?.filter { it.name !in TABLES } ?: emptyList())).filter { File(it, "index.html").isFile }.map { d ->
            val text = runCatching { File(d, "index.html").bufferedReader().use { r -> CharArray(4000).let { b -> String(b, 0, r.read(b).coerceAtLeast(0)) } } }.getOrDefault("")
            val title = Regex("<title[^>]*>([^<]{1,80})</title>", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }
            val desc = Regex("<meta[^>]+name=[\"']description[\"'][^>]+content=[\"']([^\"']{1,300})", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)?.trim().orEmpty()
            HtmlGames.Item(P + d.name, title ?: d.name.replaceFirstChar { it.uppercase() }, desc)
        }).also { cache = stamp to it }
        return all
    }
    @Volatile private var drawing = false
    /** Boxes for the games that came without a cover, drawn off the main thread. */
    fun drawCovers(c: Context, l: List<HtmlGames.Item>) {
        val miss = l.filter { !HtmlGames.coverFile(c, it.id).isFile }
        if (miss.isEmpty() || drawing) return
        drawing = true
        val app = c.applicationContext
        Thread { try { miss.forEach { runCatching { HtmlGames.makeCover(app, it.id, it.name, it.desc) } } } finally { drawing = false } }.start()
    }
    fun current(c: Context, pack: String = ID): Boolean {
        val m = com.umutk.pulse.extras.store.HdWalls.fallback(pack) ?: return true
        val v = com.umutk.pulse.extras.store.StoreInstaller.installedVersion(c, m) ?: return false
        return com.umutk.pulse.extras.store.compareVersions(m.surum, v) <= 0
    }
    private val asked = java.util.concurrent.ConcurrentHashMap<String, Long>()
    /** Downloads the pack when it is not there (or is older); a download that failed (a 403 from one of the hosts) is tried again a minute later, so the Arcade shelf never stays empty for the whole run. */
    fun ensure(c: Context, pack: String = ID) {
        if (current(c, pack)) return
        val now = System.currentTimeMillis()
        if (now - (asked[pack] ?: 0L) < 60_000L) return
        asked[pack] = now
        val m = com.umutk.pulse.extras.store.HdWalls.fallback(pack) ?: return
        if (com.umutk.pulse.extras.store.StoreInstaller.state(c, m) != com.umutk.pulse.extras.store.ModuleState.DOWNLOADING) runCatching { com.umutk.pulse.extras.store.StoreInstaller.download(c.applicationContext, m) }
    }
}

/** A web game's files kept on the phone: fetched fresh when online (and saved), read from the saved copy when not. */
internal object OfflineCopy {
    fun serve(c: Context, base: File, url: String): WebResourceResponse? {
        val key = java.security.MessageDigest.getInstance("SHA-1").digest(url.toByteArray()).joinToString("") { "%02x".format(it) }
        val dir = File(base, "offline").apply { mkdirs() }
        val f = File(dir, key); val m = File(dir, "$key.type")
        runCatching {
            val con = java.net.URL(url).openConnection() as java.net.HttpURLConnection
            con.connectTimeout = 4000; con.readTimeout = 15000
            con.setRequestProperty("User-Agent", android.webkit.WebSettings.getDefaultUserAgent(c))
            if (con.responseCode in 200..299) {
                val tmp = File(dir, "$key.part"); con.inputStream.use { i -> tmp.outputStream().use { i.copyTo(it) } }
                tmp.renameTo(f); m.writeText(con.contentType ?: "")
            }
            con.disconnect()
        }
        if (!f.isFile) return null
        val ct = runCatching { m.readText() }.getOrDefault("").ifEmpty { if (url.endsWith("/") || url.endsWith(".html")) "text/html" else "application/octet-stream" }
        val mime = ct.substringBefore(';').trim(); val cs = Regex("charset=([^;]+)").find(ct)?.groupValues?.get(1) ?: if (mime.startsWith("text/") || mime.contains("javascript")) "utf-8" else null
        return WebResourceResponse(mime, cs, f.inputStream())
    }
}

/** On-screen controls for a keyboard-and-mouse web game on a phone: a stick for WASD on the left, a stick that aims on the right, and its keys as buttons. */
internal object TouchPad {
    val JS = """(function(){if(window.__pp||!('ontouchstart' in window))return;window.__pp=1;
var K=function(t,c){document.dispatchEvent(new KeyboardEvent(t,{code:c,key:c.replace('Key',''),bubbles:true}))};
var M=function(t,x,y){var o={clientX:x,clientY:y,button:0,bubbles:true};(document.elementFromPoint(innerWidth/2,innerHeight/2)||document.body).dispatchEvent(new MouseEvent(t,o))};
var st=document.createElement('style');st.textContent='.pp{position:fixed;z-index:2147483647;touch-action:none;user-select:none;-webkit-user-select:none}.ppS{width:128px;height:128px;border-radius:50%;background:rgba(255,255,255,.07);border:1px solid rgba(255,255,255,.22);bottom:26px}.ppK{width:52px;height:52px;border-radius:50%;background:rgba(255,255,255,.10);border:1px solid rgba(255,255,255,.25);color:#fff;font:600 13px sans-serif;display:flex;align-items:center;justify-content:center}.ppN{position:absolute;left:40px;top:40px;width:48px;height:48px;border-radius:50%;background:rgba(255,255,255,.35)}';document.head.appendChild(st);
function stick(left,move){var d=document.createElement('div');d.className='pp ppS';d.style[left?'left':'right']='26px';var n=document.createElement('div');n.className='ppN';d.appendChild(n);document.body.appendChild(d);var id=null,held={};
function set(c,on){if(!!held[c]==on)return;held[c]=on;K(on?'keydown':'keyup',c)}
function up(){id=null;n.style.transform='';if(move){['KeyW','KeyS','KeyA','KeyD'].forEach(function(c){set(c,false)})}}
function mv(t){var r=d.getBoundingClientRect(),x=t.clientX-r.left-64,y=t.clientY-r.top-64,l=Math.hypot(x,y),k=l>44?44/l:1;x*=k;y*=k;n.style.transform='translate('+x+'px,'+y+'px)';
if(move){set('KeyW',y<-14);set('KeyS',y>14);set('KeyA',x<-14);set('KeyD',x>14)}else{M('mousemove',innerWidth/2+x/44*innerWidth*.45,innerHeight/2+y/44*innerHeight*.45)}}
d.addEventListener('touchstart',function(e){e.preventDefault();e.stopPropagation();var t=e.changedTouches[0];id=t.identifier;mv(t)},{passive:false});
d.addEventListener('touchmove',function(e){e.preventDefault();e.stopPropagation();for(var t of e.changedTouches)if(t.identifier==id)mv(t)},{passive:false});
d.addEventListener('touchend',function(e){e.preventDefault();up()},{passive:false});d.addEventListener('touchcancel',up)}
stick(true,true);stick(false,false);
var keys=[['Fire','fire',170,60],['Shift','ShiftLeft',170,124],['F','KeyF',230,40],['E','KeyE',230,100],['J','KeyJ',230,160],['C','KeyC',290,70],['T','KeyT',290,130]];
keys.forEach(function(k){var b=document.createElement('div');b.className='pp ppK';b.textContent=k[0];b.style.right=k[2]+'px';b.style.bottom=k[3]+'px';document.body.appendChild(b);
b.addEventListener('touchstart',function(e){e.preventDefault();e.stopPropagation();b.style.background='rgba(255,255,255,.3)';if(k[1]=='fire')M('mousedown',innerWidth/2,innerHeight/2);else K('keydown',k[1])},{passive:false});
b.addEventListener('touchend',function(e){e.preventDefault();b.style.background='';if(k[1]=='fire')M('mouseup',innerWidth/2,innerHeight/2);else K('keyup',k[1])},{passive:false})});
[['M','KeyM'],['N','KeyN'],['Q','KeyQ'],['L','KeyL'],['Esc','Escape']].forEach(function(k,i){var b=document.createElement('div');b.className='pp ppK';b.style.width=b.style.height='38px';b.style.fontSize='11px';b.textContent=k[0];b.style.top='12px';b.style.right=(12+i*46)+'px';document.body.appendChild(b);
b.addEventListener('touchstart',function(e){e.preventDefault();e.stopPropagation();K('keydown',k[1]);setTimeout(function(){K('keyup',k[1])},80)},{passive:false})});
})()"""
}

