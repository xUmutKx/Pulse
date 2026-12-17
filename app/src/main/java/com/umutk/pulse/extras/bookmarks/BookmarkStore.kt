package com.umutk.pulse.extras.bookmarks

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.Normalizer
import java.util.UUID

/**
 * One saved link. Everything stays on the phone (filesDir/bookmarks/bookmarks.json): no server, no account.
 * [state]: "inbox" (new), "later", "done". [topic] is set by hand; empty means the topic guessed from the site ([Bookmarks.topicOf]).
 */
data class Bookmark(
    val id: String,
    val url: String,
    val title: String = "",
    val note: String = "",
    val desc: String = "",
    val image: String = "",
    val tags: List<String> = emptyList(),
    val topic: String = "",
    val state: String = "inbox",
    val fav: Boolean = false,
    val added: Long = System.currentTimeMillis(),
    val opened: Long = 0L,
    val source: String = "",
    val fetched: Boolean = false,
    /** A short summary of the page (the simple one, or Pulse AI's). */
    val summary: String = "",
    /** When a reminder rings for this link (0: none). */
    val remind: Long = 0L,
) {
    val host: String get() = Bookmarks.hostOf(url)
    val shownTitle: String get() = title.ifBlank { host.ifBlank { url } }
    /** The topic shown: the one picked by hand ("Other" when it was put under Other), else the one read from the site. */
    val shownTopic: String get() = when (topic) { "" -> Bookmarks.topicOf(url); "Other" -> ""; else -> topic }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("url", url); put("title", title); put("note", note); put("desc", desc); put("image", image)
        put("tags", JSONArray(tags)); put("topic", topic); put("state", state); put("fav", fav)
        put("added", added); put("opened", opened); put("source", source); put("fetched", fetched)
        if (summary.isNotBlank()) put("summary", summary)
        if (remind > 0) put("remind", remind)
    }

    companion object {
        fun from(o: JSONObject): Bookmark? {
            val url = o.optString("url").trim()
            if (url.isEmpty()) return null
            val tags = o.optJSONArray("tags")?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() } } ?: emptyList()
            return Bookmark(
                o.optString("id").ifBlank { UUID.randomUUID().toString() }, url, o.optString("title"), o.optString("note"), o.optString("desc"), o.optString("image"),
                tags, o.optString("topic"), o.optString("state", "inbox").takeIf { it in setOf("inbox", "later", "done") } ?: "inbox", o.optBoolean("fav"),
                o.optLong("added", System.currentTimeMillis()), o.optLong("opened"), o.optString("source"), o.optBoolean("fetched"),
                summary = o.optString("summary"), remind = o.optLong("remind"),
            )
        }
    }
}

object Bookmarks {
    private fun dir(c: Context) = File(c.filesDir, "bookmarks").apply { mkdirs() }
    private fun file(c: Context) = File(dir(c), "bookmarks.json")
    /** Pictures taken from a Telegram export (thumbnails of the posts): filesDir/bookmarks/media. */
    fun mediaDir(c: Context) = File(dir(c), "media").apply { mkdirs() }

    private val lock = Any()
    @Volatile private var cache: List<Bookmark>? = null
    /** Raised on every save: screens and the keyboard read the list again. */
    val rev = androidx.compose.runtime.mutableIntStateOf(0)

    fun load(c: Context): List<Bookmark> = synchronized(lock) {
        cache?.let { return it }
        val f = file(c)
        val list = if (!f.exists()) emptyList() else runCatching {
            val a = JSONArray(f.readText())
            (0 until a.length()).mapNotNull { a.optJSONObject(it)?.let(Bookmark::from) }
        }.getOrElse {
            // a damaged file is kept beside, never thrown away
            runCatching { f.copyTo(File(dir(c), "bookmarks.bad.json"), overwrite = true) }
            emptyList()
        }
        cache = list
        list
    }

    fun save(c: Context, list: List<Bookmark>) {
        synchronized(lock) {
            val a = JSONArray(); list.forEach { a.put(it.toJson()) }
            val f = file(c); val tmp = File(f.parentFile, f.name + ".tmp")
            tmp.writeText(a.toString())
            if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f) }
            cache = list
        }
        rev.intValue++
    }

    fun update(c: Context, change: (List<Bookmark>) -> List<Bookmark>) = synchronized(lock) { save(c, change(load(c))) }

    fun edit(c: Context, id: String, change: (Bookmark) -> Bookmark) = update(c) { l -> l.map { if (it.id == id) change(it) else it } }

    /** Removes bookmarks, and the pictures that came with them from an export. */
    fun remove(c: Context, ids: Set<String>) {
        val gone = load(c).filter { it.id in ids }
        update(c) { l -> l.filter { it.id !in ids } }
        val media = mediaDir(c).absolutePath
        gone.forEach { b -> val p = android.net.Uri.parse(b.image).path; if (b.image.startsWith("file:") && p != null && p.startsWith(media)) runCatching { File(p).delete() } }
    }

    /**
     * Adds new links; one already saved (the same address after [normalize]) is not added twice: its note, tags and title are merged into the old one.
     * Returns how many were new.
     */
    fun addAll(c: Context, incoming: List<Bookmark>): Int {
        var added = 0
        update(c) { old ->
            val byKey = LinkedHashMap<String, Bookmark>()
            old.forEach { byKey[normalize(it.url)] = it }
            val ids = old.mapTo(HashSet()) { it.id }
            for (b0 in incoming) {
                val k = normalize(b0.url)
                if (k.isEmpty()) continue
                // every bookmark keeps its own id (a backup read twice could bring one already used)
                val b = if (b0.id in ids) b0.copy(id = UUID.randomUUID().toString()) else b0
                val prev = byKey[k]
                if (prev == null) { byKey[k] = b; ids += b.id; added++ }
                else byKey[k] = prev.copy(
                    title = prev.title.ifBlank { b.title },
                    note = if (b.note.isNotBlank() && !prev.note.contains(b.note)) listOf(prev.note, b.note).filter { it.isNotBlank() }.joinToString("\n\n") else prev.note,
                    desc = prev.desc.ifBlank { b.desc }, image = prev.image.ifBlank { b.image },
                    tags = (prev.tags + b.tags).distinctBy { fold(it) },
                    added = minOf(prev.added, b.added),
                )
            }
            byKey.values.sortedByDescending { it.added }
        }
        return added
    }

    /** Removes the copies of one address that an older Pulse (or a merge by hand) left; the oldest is kept, with all their tags and notes. */
    fun dedupe(c: Context): Int {
        var gone = 0
        update(c) { l ->
            l.groupBy { normalize(it.url) }.values.map { g ->
                if (g.size == 1) g[0] else {
                    gone += g.size - 1
                    val keep = g.minBy { it.added }
                    keep.copy(
                        title = g.firstOrNull { it.title.isNotBlank() }?.title ?: "",
                        note = g.map { it.note }.filter { it.isNotBlank() }.distinct().joinToString("\n\n"),
                        tags = g.flatMap { it.tags }.distinctBy { fold(it) },
                        fav = g.any { it.fav }, opened = g.maxOf { it.opened },
                    )
                }
            }.sortedByDescending { it.added }
        }
        return gone
    }

    // ---------- text ----------

    private val TRACKING = Regex("^(utm_.*|fbclid|gclid|dclid|gbraid|wbraid|mc_cid|mc_eid|igshid|igsh|si|ref_src|ref_url|feature|_ga|yclid|msclkid|spm|share_id|xmt|mibextid)$")

    /** The address without what only tracks the click (utm_*, fbclid, si on YouTube links...), so the same link is found once. */
    fun clean(url: String): String = runCatching {
        val u = android.net.Uri.parse(url.trim())
        if (u.scheme == null || u.host == null) return url.trim()
        val host = u.host!!.lowercase()
        // s= and t= track the share only on x.com / twitter.com (elsewhere t is a time on YouTube, s a search)
        val xLink = host == "x.com" || host.endsWith(".x.com") || host.endsWith("twitter.com")
        val b = u.buildUpon().clearQuery()
        for (n in u.queryParameterNames) {
            if (TRACKING.matches(n.lowercase()) || (xLink && (n == "s" || n == "t"))) continue
            for (v in u.getQueryParameters(n)) b.appendQueryParameter(n, v)
        }
        b.build().toString()
    }.getOrDefault(url.trim())

    /** The key of an address for finding the same link twice: no scheme, no www., no trailing slash, no fragment, no tracking. */
    fun normalize(url: String): String {
        val c = clean(url).substringBefore('#')
        val noScheme = c.replaceFirst(Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://"), "")
        val host = noScheme.substringBefore('/').lowercase().removePrefix("www.").removePrefix("m.")
        val rest = noScheme.substringAfter('/', "").trimEnd('/')
        // youtu.be/ID and youtube.com/watch?v=ID are one video
        if (host == "youtu.be") return "youtube.com/watch?v=" + rest.substringBefore('?')
        return if (rest.isEmpty()) host else "$host/$rest"
    }

    fun hostOf(url: String): String = runCatching { android.net.Uri.parse(url).host.orEmpty().lowercase().removePrefix("www.").removePrefix("m.") }.getOrDefault("")

    /**
     * Text for searching: lower case the same way for Turkish and other languages (İ, I and ı are all i), and the letters with marks
     * are their plain letter (ş → s, ğ → g, ü → u...), so "sarki" finds "Şarkı" and "ISTANBUL" finds "istanbul".
     */
    fun fold(s: String): String {
        val pre = buildString(s.length) {
            for (ch in s) append(when (ch) { 'İ', 'I', 'ı' -> 'i'; else -> ch })
        }
        val n = Normalizer.normalize(pre, Normalizer.Form.NFD)
        return buildString(n.length) {
            for (ch in n) if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) append(ch.lowercaseChar())
        }
    }

    private val URL_RE = Regex("""(?i)\b((?:https?://|www\.)[^\s<>"'`«»“”‘’]+)""")

    /** Every web address in a text, cleaned of the punctuation that ends a sentence. */
    fun linksIn(text: String): List<String> = URL_RE.findAll(text).map { m ->
        var u = m.value.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '}', '>', '\'', '"')
        // a closing bracket that belongs to the address (Wikipedia's "(film)") stays
        if (m.value.endsWith(")") && u.count { it == '(' } > u.count { it == ')' }) u += ")"
        if (u.startsWith("www.", true)) "https://$u" else u
    }.distinct().toList()

    /** #words in a text, as tags (without the #). */
    fun hashtagsIn(text: String): List<String> = Regex("""(?<![\w/])#([\p{L}\p{N}_]{2,40})""").findAll(text).map { it.groupValues[1] }.distinctBy { fold(it) }.toList()

    // ---------- topics ----------

    private val TOPICS: List<Pair<String, List<String>>> = listOf(
        "Video" to listOf("youtube.com", "youtu.be", "vimeo.com", "twitch.tv", "dailymotion.com", "tiktok.com", "kick.com", "puhutv.com", "blutv.com", "netflix.com", "primevideo.com", "disneyplus.com", "exxen.com"),
        "Code" to listOf("github.com", "gitlab.com", "codeberg.org", "gist.github.com", "stackoverflow.com", "stackexchange.com", "f-droid.org", "pypi.org", "npmjs.com", "huggingface.co", "developer.android.com", "kotlinlang.org", "jitpack.io", "sourceforge.net", "xdaforums.com", "xda-developers.com"),
        "Social" to listOf("x.com", "twitter.com", "instagram.com", "reddit.com", "threads.net", "facebook.com", "linkedin.com", "bsky.app", "mastodon.social", "eksisozluk.com", "pinterest.com", "tumblr.com"),
        "Music" to listOf("spotify.com", "open.spotify.com", "soundcloud.com", "music.apple.com", "music.youtube.com", "deezer.com", "bandcamp.com", "last.fm", "genius.com"),
        "Shopping" to listOf("amazon.com", "amazon.com.tr", "trendyol.com", "hepsiburada.com", "n11.com", "aliexpress.com", "temu.com", "ebay.com", "akakce.com", "cimri.com", "sahibinden.com", "letgo.com", "dolap.com", "etsy.com"),
        "Apps" to listOf("play.google.com", "apps.apple.com", "apkmirror.com", "apkpure.com", "uptodown.com", "izzyondroid.org", "alternativeto.net", "producthunt.com"),
        "Reading" to listOf("medium.com", "substack.com", "wikipedia.org", "dev.to", "news.ycombinator.com", "arstechnica.com", "theverge.com", "wired.com", "notion.site", "telegra.ph", "habr.com"),
        "News" to listOf("bbc.com", "bbc.co.uk", "cnn.com", "reuters.com", "nytimes.com", "theguardian.com", "hurriyet.com.tr", "sozcu.com.tr", "ntv.com.tr", "milliyet.com.tr", "haberturk.com", "t24.com.tr", "bianet.org", "cumhuriyet.com.tr", "aa.com.tr", "webtekno.com", "shiftdelete.net", "donanimhaber.com"),
        "Maps" to listOf("maps.google.com", "goo.gl/maps", "maps.app.goo.gl", "openstreetmap.org", "yandex.com.tr/maps", "foursquare.com", "tripadvisor.com"),
        "Telegram" to listOf("t.me", "telegram.me", "telegram.org"),
        "AI" to listOf("chatgpt.com", "claude.ai", "openai.com", "anthropic.com", "gemini.google.com", "perplexity.ai", "poe.com", "civitai.com"),
        "Recipes" to listOf("nefisyemektarifleri.com", "yemek.com", "allrecipes.com", "tasty.co", "lezzet.com.tr"),
        "Games" to listOf("store.steampowered.com", "steamcommunity.com", "itch.io", "epicgames.com", "gog.com", "igdb.com", "nexusmods.com"),
    )

    /** Every topic a site can file under, in order. */
    fun topicKeys(): List<String> = TOPICS.map { it.first }

    /** The topic a site files under, from its address alone (empty: no topic). */
    fun topicOf(url: String): String {
        val h = hostOf(url)
        if (h.isEmpty()) return ""
        val full = h + "/" + url.substringAfter(h, "").trimStart('/')
        for ((topic, sites) in TOPICS) for (s in sites) {
            if (s.contains('/')) { if (full.startsWith(s)) return topic }
            else if (h == s || h.endsWith(".$s")) return topic
        }
        val path = url.lowercase()
        return when {
            path.endsWith(".pdf") -> "Reading"
            path.endsWith(".apk") -> "Apps"
            else -> ""
        }
    }

    /** The name of a topic in the app's language. */
    fun topicName(t: String): String = when (t) {
        "Video" -> com.umutk.pulse.tr("Video", "Video"); "Code" -> com.umutk.pulse.tr("Code", "Kod"); "Social" -> com.umutk.pulse.tr("Social", "Sosyal")
        "Music" -> com.umutk.pulse.tr("Music", "Müzik"); "Shopping" -> com.umutk.pulse.tr("Shopping", "Alışveriş"); "Apps" -> com.umutk.pulse.tr("Apps", "Uygulamalar")
        "Reading" -> com.umutk.pulse.tr("Reading", "Okuma"); "News" -> com.umutk.pulse.tr("News", "Haber"); "Maps" -> com.umutk.pulse.tr("Places", "Yerler")
        "Telegram" -> "Telegram"; "AI" -> com.umutk.pulse.tr("AI", "Yapay zekâ"); "Recipes" -> com.umutk.pulse.tr("Recipes", "Tarifler"); "Games" -> com.umutk.pulse.tr("Games", "Oyunlar")
        "" -> com.umutk.pulse.tr("Other", "Diğer")
        else -> t
    }

    /** A new bookmark from an address and what came with it. */
    fun of(url: String, note: String = "", title: String = "", added: Long = System.currentTimeMillis(), source: String = "", image: String = "", tags: List<String> = emptyList()): Bookmark =
        Bookmark(UUID.randomUUID().toString(), clean(url), title.trim(), note.trim(), image = image, tags = tags, added = added, source = source)
}
