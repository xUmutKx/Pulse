/*
 * More lyrics sources, after BitChord by Kushagra Singh (github.com/kushagrasinghx/BitChord, GPL-3.0): BetterLyrics (boidu.dev), Unison, LyricsPlus
 * (its mirrors), SimpMusic and KuGou. Each answer is turned into Pulse's LRC (an enhanced LRC when the words have their own times, as Apple-style TTML has).
 */
package com.umutk.pulse.extras.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object MoreLyrics {
    private val http by lazy { okhttp3.OkHttpClient.Builder().connectTimeout(8, TimeUnit.SECONDS).readTimeout(12, TimeUnit.SECONDS).build() }
    private fun get(url: String): String? = runCatching {
        http.newCall(okhttp3.Request.Builder().url(url).header("User-Agent", "Pulse").build()).execute().use { r -> if (r.isSuccessful) r.body?.string() else null }
    }.getOrNull()
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    /** The first source with lyrics, word-timed ones first; the LRC text and the source's name. Blocking parts run on IO. */
    suspend fun find(title: String, artist: String, album: String?, durationMs: Long, videoId: String? = null): Pair<String, String>? = withContext(Dispatchers.IO) {
        val sec = durationMs / 1000
        val tries = listOf<Pair<String, () -> String?>>(
            "betterlyrics" to { betterLyrics("https://lyrics-api.boidu.dev/getLyrics", title, artist, album, sec) },
            "lyricsplus" to { lyricsPlus(title, artist, album, sec) },
            "unison" to { unison(title, artist, album, sec, durationMs) },
            "simpmusic" to { videoId?.let { simpMusic(it, sec) } },
            "qq" to { betterLyrics("https://lyrics-api.boidu.dev/qq/getLyrics", title, artist, album, sec) },
            "kugou" to { kugou(title, artist, sec) },
        )
        var lineOnly: Pair<String, String>? = null
        for ((name, f) in tries) {
            val lrc = runCatching { f() }.getOrNull()?.takeIf { it.isNotBlank() } ?: continue
            if (WordLyrics.hasWordTags(lrc)) return@withContext lrc to name
            if (lineOnly == null && Regex("""\[\d{2}:\d{2}""").containsMatchIn(lrc)) lineOnly = lrc to name
        }
        lineOnly
    }

    // ---- the sources ----
    private fun betterLyrics(base: String, t: String, a: String, al: String?, sec: Long): String? {
        val body = get("$base?s=${enc(t)}&a=${enc(a)}" + (if (sec > 0) "&d=$sec" else "") + (if (!al.isNullOrBlank()) "&al=${enc(al)}" else "")) ?: return null
        return anyText(body)?.let(::toLrc)
    }

    private fun unison(t: String, a: String, al: String?, sec: Long, ms: Long): String? {
        val body = get("https://unison.boidu.dev/lyrics?song=${enc(t)}&artist=${enc(a)}" + (if (!al.isNullOrBlank()) "&album=${enc(al)}" else "") + (if (sec > 0) "&duration=$sec" else "")) ?: return null
        val o = runCatching { JSONObject(body) }.getOrNull() ?: return null
        if (!o.optBoolean("success")) return null
        val d = o.optJSONObject("data") ?: return null
        if (d.optString("syncType").equals("plain", true)) return null
        if (d.optString("song").isNotBlank() && LyricsFit.score(t, a, ms, d.optString("song"), d.optString("artist"), 0L) == null) return null
        return toLrc(d.optString("lyrics"))
    }

    private val plusMirrors = listOf("https://lyricsplus.prjktla.my.id", "https://lyricsplus.atomix.one", "https://lyricsplus.binimum.org", "https://lyricsplus.prjktla.workers.dev", "https://lyricsplus-seven.vercel.app")
    @Volatile private var plusGood: String? = null
    private fun lyricsPlus(t: String, a: String, al: String?, sec: Long): String? {
        val hosts = plusGood?.let { listOf(it) + plusMirrors.filter { m -> m != it } } ?: plusMirrors
        for (h in hosts.take(3)) {
            val body = get("$h/v2/lyrics/get?title=${enc(t)}&artist=${enc(a)}" + (if (sec > 0) "&duration=$sec" else "") + (if (!al.isNullOrBlank()) "&album=${enc(al)}" else "")) ?: continue
            val lines = runCatching { JSONObject(body).optJSONArray("lyrics") }.getOrNull() ?: continue
            val out = StringBuilder()
            for (i in 0 until lines.length()) {
                val l = lines.optJSONObject(i) ?: continue
                val start = l.optLong("time", -1).takeIf { it >= 0 } ?: continue
                val syl = l.optJSONArray("syllabus")
                if (syl != null && syl.length() > 0) {
                    val words = (0 until syl.length()).mapNotNull { k -> syl.optJSONObject(k)?.let { s -> LyricWord(s.optLong("time"), s.optString("text"), s.optLong("time") + s.optLong("duration")) } }
                    out.append(WordLyrics.line(minOf(start, words.first().timeMs), words)).append('\n')
                } else if (l.optString("text").isNotBlank()) out.append('[').append(WordLyrics.stamp(start)).append(']').append(l.optString("text")).append('\n')
            }
            if (out.isNotEmpty()) { plusGood = h; return out.toString() }
        }
        return null
    }

    private fun simpMusic(videoId: String, sec: Long): String? {
        val o = runCatching { JSONObject(get("https://api-lyrics.simpmusic.org/v1/$videoId") ?: return null) }.getOrNull() ?: return null
        if (!o.optBoolean("success")) return null
        val arr = o.optJSONArray("data") ?: return null
        val best = (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.filter { sec <= 0 || kotlin.math.abs(it.optInt("duration") - sec) <= 10 }
            .minByOrNull { kotlin.math.abs(it.optInt("duration") - sec) } ?: return null
        return best.optString("richSyncLyrics").takeIf { it.isNotBlank() && it != "null" }?.let { unescape(it) }
            ?: best.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
    }

    private fun kugou(t: String, a: String, sec: Long): String? {
        val kw = enc(t.replace(Regex("""[(（].*?[)）]"""), "").trim() + " - " + a.replace(Regex("""[(（].*?[)）]"""), "").trim())
        val songs = runCatching { JSONObject(get("https://mobileservice.kugou.com/api/v3/search/song?version=9108&plat=0&pagesize=8&showtype=0&keyword=$kw") ?: "{}")
            .optJSONObject("data")?.optJSONArray("info") }.getOrNull()
        val hashes = if (songs == null) emptyList() else (0 until songs.length()).mapNotNull { songs.optJSONObject(it) }
            .filter { sec <= 0 || kotlin.math.abs(it.optInt("duration") - sec) <= 8 }
            .filter { LyricsFit.score(t, a, sec * 1000, it.optString("songname"), it.optString("singername"), it.optLong("duration") * 1000) != null }.sortedBy { kotlin.math.abs(it.optInt("duration") - sec) }.map { it.optString("hash") }
        val cands = (hashes.take(2).map { "hash=$it" } + "keyword=$kw" + (if (sec > 0) "&duration=${sec * 1000}" else "")).asSequence().mapNotNull { q ->
            runCatching { JSONObject(get("https://lyrics.kugou.com/search?ver=1&man=yes&client=pc&$q") ?: "{}").optJSONArray("candidates")?.let { c ->
                (0 until c.length()).mapNotNull { c.optJSONObject(it) }.firstOrNull { LyricsFit.score(t, a, sec * 1000, it.optString("song"), it.optString("singer"), it.optLong("duration")) != null }
            } }.getOrNull()
        }.firstOrNull() ?: return null
        val dl = runCatching { JSONObject(get("https://lyrics.kugou.com/download?fmt=lrc&charset=utf8&client=pc&ver=1&id=${cands.optString("id")}&accesskey=${cands.optString("accesskey")}") ?: "{}") }.getOrNull() ?: return null
        val lrc = runCatching { String(android.util.Base64.decode(dl.optString("content"), android.util.Base64.DEFAULT), Charsets.UTF_8) }.getOrNull() ?: return null
        // the credit lines at the top and bottom (作词: …) are dropped; an "instrumental, enjoy" notice is no lyrics
        val lines = lrc.lines().filter { Regex("""\[\d{2}:\d{2}\.\d{2,3}].*""").matches(it) && !Regex(""".+][^\[]+[:：].+""").matches(it) }
        if (lines.isEmpty() || lines.all { it.contains("纯音乐") }) return null
        return lines.joinToString("\n")
    }

    // ---- shapes ----
    /** The lyrics text inside an answer that may be JSON (under "ttml", "lyrics", "lrc", …) or the text itself. */
    private fun anyText(raw: String): String? {
        val v = raw.replace("﻿", "").trim()
        if (v.isEmpty()) return null
        val j: Any = runCatching { if (v.startsWith("{")) JSONObject(v) else if (v.startsWith("[")) JSONArray(v) else null }.getOrNull() ?: return v
        fun dig(x: Any?): String? = when (x) {
            is String -> x.takeIf { it.isNotBlank() && it != "null" }
            is JSONObject -> if (x.optBoolean("isError") || (x.has("error") && x.opt("error") !in listOf(false, "", JSONObject.NULL))) null
                else listOf("ttml", "ttmlContent", "lyrics", "lrc", "content", "text", "syncedLyrics", "lyric", "data", "result", "response").asSequence().mapNotNull { dig(x.opt(it)) }.firstOrNull()
            is JSONArray -> (0 until x.length()).mapNotNull { dig(x.opt(it)) }.joinToString("\n").takeIf { it.isNotBlank() }
            else -> null
        }
        return dig(j)
    }

    private fun unescape(s: String) = s.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'").replace("&amp;", "&")

    /** TTML (Apple's timed lyrics, with a span per word) or LRC text, as Pulse's LRC. */
    fun toLrc(text0: String): String? {
        val text = if (text0.contains("&lt;tt", true)) unescape(text0) else text0
        if (!Regex("""<tt[\s>]""", RegexOption.IGNORE_CASE).containsMatchIn(text) && !text.contains("w3.org/ns/ttml")) return text.takeIf { Regex("""\[\d{2}:\d{2}""").containsMatchIn(it) }
        val out = StringBuilder()
        Regex("""<p\b([^>]*)>(.*?)</p>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)).findAll(text).forEach { p ->
            val attrs = p.groupValues[1]; val inner = p.groupValues[2]
            val begin = attr(attrs, "begin")?.let(::ttmlMs) ?: return@forEach
            val end = attr(attrs, "end")?.let(::ttmlMs) ?: 0L
            // background vocals (ttm:role="x-bg") are left out of the main line
            val body = inner.replace(Regex("""<span[^>]*x-bg[^>]*>.*?</span>\s*</span>|<span[^>]*x-bg[^>]*>.*?</span>""", RegexOption.DOT_MATCHES_ALL), "")
            val spans = Regex("""<span\b([^>]*)>([^<]*)</span>(\s?)""").findAll(body).mapNotNull { s ->
                val b = attr(s.groupValues[1], "begin")?.let(::ttmlMs) ?: return@mapNotNull null
                val e = attr(s.groupValues[1], "end")?.let(::ttmlMs) ?: 0L
                LyricWord(b, unescape(s.groupValues[2]) + s.groupValues[3], e)
            }.toList()
            if (spans.size >= 2) out.append(WordLyrics.line(begin, spans, end)).append('\n')
            else {
                val plain = unescape(body.replace(Regex("<[^>]+>"), "")).trim()
                if (plain.isNotEmpty()) out.append('[').append(WordLyrics.stamp(begin)).append(']').append(plain).append('\n')
            }
        }
        return out.toString().takeIf { it.isNotBlank() }
    }

    private fun attr(a: String, name: String) = Regex("""\b$name="([^"]+)"""").find(a)?.groupValues?.get(1)

    /** "1:02.345", "62.345s", "00:01:02.345" or "1500ms" in milliseconds. */
    private fun ttmlMs(v: String): Long? = runCatching {
        val s = v.trim()
        when {
            s.endsWith("ms") -> s.removeSuffix("ms").toDouble().toLong()
            s.endsWith("s") -> (s.removeSuffix("s").toDouble() * 1000).toLong()
            else -> { val p = s.split(':').map { it.toDouble() }; (p.fold(0.0) { acc, x -> acc * 60 + x } * 1000).toLong() }
        }
    }.getOrNull()
}
