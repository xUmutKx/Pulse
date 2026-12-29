package com.umutk.pulse.extras.gamehub

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.AtomicFile
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * The saves of the web games, kept by Pulse itself. A game writes to its page's localStorage as before; a small script put into the page copies
 * every change into a file of the app (files/gamesaves/<id>.json), which is written at once and whole, so a killed app loses nothing. The page
 * carries the number of its last copy: when the file is newer (the storage was lost, or a save was imported) the file is put back before the game
 * reads anything. Export and import work on these files alone.
 */
internal object GameSaves {
    const val FORMAT = "pulse-game-saves"
    const val VERSION = 1
    private const val ONE_MAX = 8 * 1024 * 1024
    const val FILE_MAX = 64 * 1024 * 1024
    private const val MARK = "__pulse"
    private const val PAGE = "__saves"

    /** The built-in games of Game Hub share one page, so they share one save. */
    const val MEGA = "mega"

    private fun root(c: Context) = File(c.filesDir, "gamesaves").apply { mkdirs() }
    private fun backups(c: Context) = File(root(c), "backup").apply { mkdirs() }
    private fun file(c: Context, id: String) = File(root(c), "$id.json")
    private val ID = Regex("[A-Za-z0-9]{1,60}")

    /** Raised when a save is put in from outside: a page that was already open may not write over it. */
    private val turn = ConcurrentHashMap<String, Int>()
    private fun turnOf(id: String) = turn[id] ?: 0

    private fun read(f: File): JSONObject? = runCatching { JSONObject(String(AtomicFile(f).readFully())) }.getOrNull()

    @Synchronized private fun write(f: File, seq: Long, data: JSONObject) {
        val a = AtomicFile(f)
        val out = a.startWrite()
        try { out.write(JSONObject().put("seq", seq).put("data", data).toString().toByteArray()); a.finishWrite(out) }
        catch (e: Exception) { a.failWrite(out); throw e }
    }

    private fun dataOf(c: Context, id: String): JSONObject? = read(file(c, id))?.optJSONObject("data")?.takeIf { it.length() > 0 }

    /** What the page talks to. */
    class Bridge(context: Context, private val id: String) {
        private val c = context.applicationContext
        private val born = turnOf(id)
        @JavascriptInterface fun take(): String = runCatching { read(file(c, id))?.toString() }.getOrNull().orEmpty()
        @JavascriptInterface fun keep(seq: String, data: String): Boolean = runCatching {
            if (born != turnOf(id) || data.length > ONE_MAX) return@runCatching false
            write(file(c, id), seq.toLong(), JSONObject(data))
            true
        }.getOrDefault(false)
        /** The language chosen in a game, for all of them: "tr", "en" or "" (nothing chosen yet). */
        @JavascriptInterface fun lang(): String = langs().getString("lang", null) ?: ""
        @JavascriptInterface fun setLang(v: String) { if (v == "tr" || v == "en") langs().edit().putString("lang", v).apply() }
        private fun langs() = c.getSharedPreferences("gamehub_lang", Context.MODE_PRIVATE)
    }

    private val SCRIPT = """(function(){
var B=window.PulseSave;if(!B||window.__pulseSave)return;var S;try{S=window.localStorage}catch(e){return}var M='$MARK';
var P=Storage.prototype,set=P.setItem,del=P.removeItem,wipe=P.clear;
var seq=+S.getItem(M)||0;
try{var t=B.take();if(t){var o=JSON.parse(t);if(o.seq>seq){wipe.call(S);for(var k in o.data)set.call(S,k,o.data[k]);seq=o.seq;set.call(S,M,''+seq)}}}catch(e){}
function dump(){var d={};for(var i=0;i<S.length;i++){var k=S.key(i);if(k!==M)d[k]=S.getItem(k)}return JSON.stringify(d)}
var last=null,timer=0;
function keep(){timer=0;try{var d=dump();if(d===last)return;var n=Math.max(Date.now(),seq+1);if(B.keep(''+n,d)){set.call(S,M,''+n);seq=n;last=d}}catch(e){}}
window.__pulseSave=keep;
function later(){if(document.hidden)keep();else if(!timer)timer=setTimeout(keep,500)}
P.setItem=function(){var r=set.apply(this,arguments);if(this===S)later();return r};
P.removeItem=function(){var r=del.apply(this,arguments);if(this===S)later();return r};
P.clear=function(){var r=wipe.apply(this,arguments);if(this===S)later();return r};
document.addEventListener('visibilitychange',function(){if(document.hidden)keep()});addEventListener('pagehide',keep);
setInterval(keep,5000);keep();
})();"""

    /** The page with the script in front of everything else of its own (after <head>, so the page stays in standards mode). */
    fun inject(html: ByteArray): ByteArray {
        val top = String(html, 0, minOf(html.size, 4096), Charsets.ISO_8859_1)
        val at = listOf(Regex("<head[^>]*>", RegexOption.IGNORE_CASE), Regex("<!doctype[^>]*>", RegexOption.IGNORE_CASE)).firstNotNullOfOrNull { it.find(top) }?.let { it.range.last + 1 }
            ?: if (html.size > 2 && html[0] == 0xEF.toByte() && html[1] == 0xBB.toByte()) 3 else 0
        val tag = "<script>$SCRIPT</script>".toByteArray()
        return html.copyOfRange(0, at) + tag + html.copyOfRange(at, html.size)
    }

    private fun origin(id: String) = if (id == MEGA) "https://mega.pulse.local" else "https://$id.hgame.pulse.local"

    /** The games whose saves can be handled here: the web games on the phone and the built-in ones. */
    fun games(c: Context): List<Pair<String, String>> =
        HtmlGames.list(c).filter { !HtmlGames.Online.owns(it.id) }.map { it.id to it.name } + (MEGA to tr("Built-in games", "Yerleşik oyunlar"))

    fun idFor(pkg: String): String? = when {
        MegaGames.isMega(pkg) -> MEGA
        HtmlGames.isHtml(pkg) -> HtmlGames.idOf(pkg).takeIf { !HtmlGames.Online.owns(it) }
        else -> null
    }

    /**
     * Games played before this was here have their save in the page's storage only: each such page is opened once, out of sight, so that
     * the file exists. Called on the main thread; [done] is too.
     */
    @SuppressLint("SetJavaScriptEnabled")
    fun gather(c: Context, ids: List<String>, done: () -> Unit) {
        val todo = ArrayDeque(ids.filter { ID.matches(it) && !file(c, it).isFile })
        if (todo.isEmpty()) return done()
        val main = Handler(Looper.getMainLooper())
        val w = WebView(c.applicationContext)
        w.settings.javaScriptEnabled = true
        w.settings.domStorageEnabled = true
        var step = 0
        fun next() {
            step++
            val id = todo.removeFirstOrNull()
            if (id == null) { w.destroy(); done(); return }
            val at = step
            w.removeJavascriptInterface("PulseSave")
            w.addJavascriptInterface(Bridge(c, id), "PulseSave")
            w.webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse {
                    val page = request.url.lastPathSegment == PAGE
                    val body = if (page) inject("<!doctype html><head></head>".toByteArray()) else ByteArray(0)
                    return WebResourceResponse("text/html", "utf-8", ByteArrayInputStream(body))
                }
                override fun onPageFinished(view: WebView, url: String?) { main.post { if (at == step) next() } }
            }
            main.postDelayed({ if (at == step) next() }, 4000)
            w.loadUrl("${origin(id)}/$PAGE")
        }
        next()
    }

    private fun sha(s: String) = MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

    /** The text of an export file holding the saves of [ids] that have one, or null when none has. */
    fun export(c: Context, ids: List<String>): String? {
        val names = games(c).toMap()
        val all = JSONObject()
        for (id in ids.filter { ID.matches(it) }) dataOf(c, id)?.let { all.put(id, JSONObject().put("name", names[id] ?: id).put("data", it)) }
        if (all.length() == 0) return null
        val body = all.toString()
        return JSONObject().put("format", FORMAT).put("version", VERSION).put("made", System.currentTimeMillis()).put("sha256", sha(body)).put("body", body).toString()
    }

    class Entry(val id: String, val name: String, val data: JSONObject)

    /** Reads an export file. Nothing on the phone is touched; a file that is not whole and ours is refused with the reason. */
    fun parse(text: String): Result<List<Entry>> {
        fun no(en: String, turkish: String) = Result.failure<List<Entry>>(IllegalArgumentException(tr(en, turkish)))
        val o = runCatching { JSONObject(text) }.getOrNull()
        if (o == null || o.optString("format") != FORMAT) return no("This is not a Pulse game save file", "Bu bir Pulse oyun kaydı dosyası değil")
        if (o.optInt("version", 0) > VERSION) return no("This file was made by a newer Pulse. Update Pulse first", "Bu dosya daha yeni bir Pulse ile yapılmış. Önce Pulse'u güncelle")
        val damaged = { no("The file is damaged, nothing was changed", "Dosya bozuk, hiçbir şey değişmedi") }
        val body = o.optString("body")
        if (o.optInt("version", 0) < 1 || sha(body) != o.optString("sha256")) return damaged()
        return runCatching {
            val all = JSONObject(body)
            val out = all.keys().asSequence().map { id ->
                require(ID.matches(id))
                val g = all.getJSONObject(id); val d = g.getJSONObject("data")
                require(d.toString().length <= ONE_MAX && d.keys().asSequence().all { d.get(it) is String && it != MARK })
                Entry(id, g.optString("name", id).take(80), d)
            }.toList()
            require(out.isNotEmpty())
            Result.success(out)
        }.getOrElse { damaged() }
    }

    private fun put(c: Context, id: String, data: JSONObject) {
        turn[id] = turnOf(id) + 1
        val before = read(file(c, id))?.optLong("seq") ?: 0L
        write(file(c, id), maxOf(System.currentTimeMillis(), before + 1), data)
    }

    private fun last(c: Context) = File(backups(c), "last.json")

    /** Puts the saves of an import in place; what was there is kept beside them, and [undo] brings it back. */
    fun restore(c: Context, entries: List<Entry>) {
        val stamp = System.currentTimeMillis()
        val done = JSONArray()
        for (e in entries) {
            val old = file(c, e.id)
            var kept = ""
            if (old.isFile) { kept = "${e.id}-$stamp.json"; old.copyTo(File(backups(c), kept), overwrite = true) }
            done.put(JSONObject().put("id", e.id).put("backup", kept))
            put(c, e.id, e.data)
            // the three latest of a game are enough
            backups(c).listFiles { f -> f.name.startsWith("${e.id}-") }?.sortedByDescending { it.name }?.drop(3)?.forEach { it.delete() }
        }
        last(c).writeText(done.toString())
    }

    fun canUndo(c: Context) = last(c).isFile

    fun undo(c: Context): Int = runCatching {
        val a = JSONArray(last(c).readText())
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            val id = o.getString("id")
            if (!ID.matches(id)) continue
            val kept = o.optString("backup")
            val data = if (kept.isEmpty()) JSONObject() else read(File(backups(c), kept))?.optJSONObject("data") ?: continue
            put(c, id, data)
        }
        last(c).delete()
        a.length()
    }.getOrDefault(0)
}
