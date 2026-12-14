package com.umutk.pulse.extras.bookmarks

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL

/**
 * The title, description and picture of a page, read from its own head (og:title, og:description, og:image, <title>).
 * Only when the person asks for it (the switch in the settings, or Fetch titles): nothing leaves the phone otherwise.
 */
object BookmarkFetch {
    private fun p(c: Context) = c.getSharedPreferences("bookmarks", Context.MODE_PRIVATE)
    /** New links get their title and picture fetched as they are saved. */
    fun auto(c: Context) = p(c).getBoolean("autoFetch", true)
    fun setAuto(c: Context, on: Boolean) = p(c).edit().putBoolean("autoFetch", on).apply()
    /** New links get a Pulse AI summary by themselves (on by default; nothing happens with no model set). */
    fun autoAi(c: Context) = p(c).getBoolean("autoAi", true)
    fun setAutoAi(c: Context, on: Boolean) = p(c).edit().putBoolean("autoAi", on).apply()

    class Meta(val title: String, val desc: String, val image: String)

    fun fetch(url: String): Meta? = runCatching {
        var u = url; var hops = 0
        var html: String? = null
        while (hops < 5 && html == null) {
            val c = URL(u).openConnection() as HttpURLConnection
            try {
                c.instanceFollowRedirects = false
                c.connectTimeout = 8000; c.readTimeout = 10000
                // a phone browser's name: some sites give a bare page to anything else
                c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36")
                c.setRequestProperty("Accept", "text/html,application/xhtml+xml")
                c.setRequestProperty("Accept-Language", if (java.util.Locale.getDefault().language == "tr") "tr,en;q=0.8" else "en,tr;q=0.5")
                val code = c.responseCode
                if (code in 300..399) { val loc = c.getHeaderField("Location") ?: return null; u = URL(URL(u), loc).toString(); hops++; continue }
                if (code !in 200..299) return null
                if (c.contentType?.contains("html", true) == false) return null
                // only the start of the page: the head is there
                val buf = ByteArray(160 * 1024); var n = 0
                c.inputStream.use { ins -> while (n < buf.size) { val r = ins.read(buf, n, buf.size - n); if (r < 0) break; n += r } }
                val cs = Regex("charset=([\\w-]+)", RegexOption.IGNORE_CASE).find(c.contentType.orEmpty())?.groupValues?.get(1)
                html = String(buf, 0, n, runCatching { charset(cs ?: "UTF-8") }.getOrDefault(Charsets.UTF_8))
            } finally { c.disconnect() }
        }
        val h = html ?: return null
        fun meta(vararg keys: String): String {
            for (k in keys) {
                val a = Regex("<meta[^>]+(?:property|name)\\s*=\\s*[\"']$k[\"'][^>]*content\\s*=\\s*[\"']([^\"']*)[\"']", RegexOption.IGNORE_CASE).find(h)?.groupValues?.get(1)
                    ?: Regex("<meta[^>]+content\\s*=\\s*[\"']([^\"']*)[\"'][^>]*(?:property|name)\\s*=\\s*[\"']$k[\"']", RegexOption.IGNORE_CASE).find(h)?.groupValues?.get(1)
                if (!a.isNullOrBlank()) return BookmarkImport.unescape(a).trim()
            }
            return ""
        }
        val title = meta("og:title", "twitter:title").ifBlank {
            Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(h)?.groupValues?.get(1)?.let { BookmarkImport.unescape(it).replace(Regex("\\s+"), " ").trim() }.orEmpty()
        }
        var img = meta("og:image:secure_url", "og:image", "twitter:image", "twitter:image:src")
        if (img.isNotBlank()) img = runCatching { URL(URL(u), img).toString() }.getOrDefault(img)
        Meta(title.take(300), meta("og:description", "description", "twitter:description").take(600), img.takeIf { it.startsWith("http") }.orEmpty())
    }.getOrNull()

    /** True while a fill runs; a second one does not start beside it. */
    val running = java.util.concurrent.atomic.AtomicBoolean(false)

    /**
     * Fills the title, text and picture of the bookmarks that were never looked up (all of them, or only [ids]),
     * at most [max] of them; saves every 8 lookups so the list shows them as they come.
     */
    fun fillMissing(c: Context, ids: Set<String>? = null, max: Int = 400, progress: (Int, Int) -> Unit = { _, _ -> }) {
        if (!running.compareAndSet(false, true)) return
        try {
            val todo = Bookmarks.load(c).filter { !it.fetched && (ids == null || it.id in ids) }.take(max)
            val got = HashMap<String, Meta?>()
            fun flush() {
                if (got.isEmpty()) return
                val done = HashMap(got); got.clear()
                Bookmarks.update(c) { l -> l.map { o ->
                    if (!done.containsKey(o.id)) o
                    else { val m = done[o.id]; if (m == null) o.copy(fetched = true) else o.copy(fetched = true, title = o.title.ifBlank { m.title }, desc = o.desc.ifBlank { m.desc }, image = o.image.ifBlank { m.image }) }
                } }
            }
            todo.forEachIndexed { i, b ->
                got[b.id] = fetch(b.url)
                if (got.size >= 8) flush()
                progress(i + 1, todo.size)
            }
            flush()
            // new links are read by Pulse AI at once (the page's own text, read in the background): a short summary with no tap, when a model is set
            if (autoAi(c)) todo.take(6).forEach { b ->
                val cur = Bookmarks.load(c).firstOrNull { it.id == b.id } ?: return@forEach
                if (cur.summary.isNotBlank()) return@forEach
                val text = runCatching { BookmarkSummary.pageText(cur.url) }.getOrNull() ?: cur.desc.takeIf { it.length > 40 } ?: return@forEach
                val sum = runCatching { kotlinx.coroutines.runBlocking { BookmarkSummary.ai(c.applicationContext, cur.shownTitle, text) } }.getOrNull()?.trim()
                if (!sum.isNullOrBlank()) Bookmarks.edit(c, cur.id) { it.copy(summary = sum) }
            }
        } finally { running.set(false) }
    }
}
