package com.umutk.pulse.extras.ytx

import android.content.Context
import android.util.Xml
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.File

/** A channel followed on this phone (no Google account). */
data class SubChannel(val id: String, val name: String, val avatar: String?) {
    val url get() = "https://www.youtube.com/channel/$id"
}

/** A folder of channels with a feed of its own. */
data class SubGroup(val name: String, val channels: List<SubChannel>)

/** One upload as the channel's public feed lists it. */
data class Upload(val video: VideoItem, val channelId: String, val publishedMs: Long)

/**
 * Subscriptions and their groups, kept in one small file on the phone. Only the YTXTube process writes it; the new-video worker (which runs in Pulse's
 * main process) only reads it, so it is read from the disk there and never cached across processes.
 */
object LocalSubs {
    private const val FILE = "ytx_subs.json"
    private val idPattern = Regex("UC[0-9A-Za-z_-]{22}")

    private fun prefs() = YTXTubeApplication.appContext.getSharedPreferences("ytx_subs", Context.MODE_PRIVATE)

    /** Changes with every change of the lists, so the screens read them again. */
    var rev by mutableIntStateOf(0)
        private set
    private var loaded = false
    private var channelList: List<SubChannel> = emptyList()
    private var groupList: List<SubGroup> = emptyList()

    /** Subscribing without an account (the Subscribe button when signed out, and the page in Library). */
    private val onState by lazy { mutableStateOf(prefs().getBoolean("local", true)) }
    val enabled: Boolean get() = onState.value
    fun updateEnabled(v: Boolean) { onState.value = v; prefs().edit().putBoolean("local", v).apply(); NewVideoNotify.sync(YTXTubeApplication.appContext) }

    private val notifyState by lazy { mutableStateOf(prefs().getBoolean("notify", true)) }
    val notify: Boolean get() = notifyState.value
    fun updateNotify(v: Boolean) { notifyState.value = v; prefs().edit().putBoolean("notify", v).apply(); NewVideoNotify.sync(YTXTubeApplication.appContext) }

    private fun load() {
        if (loaded) return
        loaded = true
        val (c, g) = read(YTXTubeApplication.appContext)
        channelList = c
        groupList = g
    }

    private fun channelOf(o: JSONObject?): SubChannel? {
        val id = o?.optString("id").orEmpty()
        if (!idPattern.matches(id)) return null
        return SubChannel(id, o!!.optString("name"), o.optString("avatar").ifBlank { null })
    }

    private fun channelsOf(a: JSONArray?): List<SubChannel> = if (a == null) emptyList() else (0 until a.length()).mapNotNull { channelOf(a.optJSONObject(it)) }

    /** The file as it is now (safe to call from any process). */
    fun read(context: Context): Pair<List<SubChannel>, List<SubGroup>> = runCatching {
        val o = JSONObject(File(context.filesDir, FILE).readText())
        val g = o.optJSONArray("groups")
        val groups = if (g == null) emptyList() else (0 until g.length()).mapNotNull { i ->
            val x = g.optJSONObject(i) ?: return@mapNotNull null
            SubGroup(x.optString("name"), channelsOf(x.optJSONArray("channels")))
        }
        channelsOf(o.optJSONArray("channels")) to groups
    }.getOrDefault(emptyList<SubChannel>() to emptyList())

    private fun array(list: List<SubChannel>) = JSONArray().also { a ->
        list.forEach { a.put(JSONObject().put("id", it.id).put("name", it.name).put("avatar", it.avatar ?: "")) }
    }

    private fun save() {
        val context = YTXTubeApplication.appContext
        runCatching {
            val g = JSONArray()
            groupList.forEach { g.put(JSONObject().put("name", it.name).put("channels", array(it.channels))) }
            val f = File(context.filesDir, FILE)
            val tmp = File(f.path + ".tmp")
            tmp.writeText(JSONObject().put("channels", array(channelList)).put("groups", g).toString())
            tmp.renameTo(f)
        }
        rev++
    }

    fun channels(): List<SubChannel> { rev; load(); return channelList }
    fun groups(): List<SubGroup> { rev; load(); return groupList }
    fun isSubscribed(id: String): Boolean { rev; load(); return channelList.any { it.id == id } }

    fun add(list: List<SubChannel>): Int {
        load()
        val have = channelList.mapTo(HashSet()) { it.id }
        val new = list.filter { idPattern.matches(it.id) && have.add(it.id) }
        if (new.isEmpty()) return 0
        channelList = (channelList + new).sortedBy { it.name.lowercase() }
        save()
        NewVideoNotify.sync(YTXTubeApplication.appContext)
        return new.size
    }

    fun remove(id: String) {
        load()
        channelList = channelList.filter { it.id != id }
        save()
        NewVideoNotify.sync(YTXTubeApplication.appContext)
    }

    fun toggle(channel: SubChannel) { if (isSubscribed(channel.id)) remove(channel.id) else add(listOf(channel)) }

    /** A new group, or the new name and channels of the group that was called [old]. */
    fun putGroup(old: String?, group: SubGroup) {
        load()
        if (group.name.isBlank()) return
        val at = groupList.indexOfFirst { it.name == old }
        groupList = if (at >= 0) groupList.mapIndexed { i, g -> if (i == at) group else g } else groupList.filter { it.name != group.name } + group
        save()
    }

    fun removeGroup(name: String) { load(); groupList = groupList.filter { it.name != name }; save() }

    // ───────── import ─────────

    /** NewPipe's subscriptions JSON or the subscriptions.csv of Google Takeout. Returns the channels read and how many rows had no channel id. */
    fun parseImport(text: String): Pair<List<SubChannel>, Int> {
        val t = text.trimStart('\uFEFF', ' ', '\n', '\r', '\t')
        var skipped = 0
        val out = ArrayList<SubChannel>()
        if (t.startsWith("{")) {
            val a = JSONObject(t).optJSONArray("subscriptions") ?: return out to 0
            for (i in 0 until a.length()) {
                val o = a.optJSONObject(i) ?: continue
                if (o.optInt("service_id", 0) != 0) continue
                val id = idPattern.find(o.optString("url"))?.value
                if (id == null) skipped++ else out += SubChannel(id, o.optString("name"), null)
            }
        } else {
            // Takeout: id, address, title; the header is in the account's language, so rows are told by the id in the first column
            t.lineSequence().forEach { line ->
                val cols = csv(line)
                val id = cols.firstOrNull()?.trim().orEmpty()
                if (idPattern.matches(id)) out += SubChannel(id, cols.getOrNull(2)?.trim().orEmpty(), null)
            }
        }
        return out.distinctBy { it.id } to skipped
    }

    private fun csv(line: String): List<String> {
        val out = ArrayList<String>()
        val cell = StringBuilder()
        var quoted = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && quoted && line.getOrNull(i + 1) == '"' -> { cell.append('"'); i++ }
                c == '"' -> quoted = !quoted
                c == ',' && !quoted -> { out += cell.toString(); cell.setLength(0) }
                else -> cell.append(c)
            }
            i++
        }
        out += cell.toString()
        return out
    }
}

/** The public RSS feed of a channel: the last 15 uploads, small, no account and no page scripts. */
object ChannelRss {
    private fun request(id: String) = Request.Builder().url("https://www.youtube.com/feeds/videos.xml?channel_id=$id").header("User-Agent", Net.USER_AGENT).build()

    /** Null when the feed could not be read. */
    fun uploads(channel: SubChannel): List<Upload>? = runCatching {
        Net.client.newCall(request(channel.id)).execute().use { r ->
            if (!r.isSuccessful) return@use null
            parse(channel, r.body?.string().orEmpty())
        }
    }.getOrNull()

    private fun parse(channel: SubChannel, xml: String): List<Upload> {
        val p = Xml.newPullParser()
        p.setInput(xml.reader())
        val out = ArrayList<Upload>()
        var inEntry = false
        var id = ""; var title = ""; var author = ""; var published = 0L; var views = -1L
        var event = p.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                when (p.name) {
                    "entry" -> { inEntry = true; id = ""; title = ""; author = ""; published = 0L; views = -1L }
                    "yt:videoId" -> if (inEntry) id = p.nextText()
                    "title" -> if (inEntry) title = p.nextText()
                    "name" -> if (inEntry) author = p.nextText()
                    "published" -> if (inEntry) published = runCatching { java.time.OffsetDateTime.parse(p.nextText()).toInstant().toEpochMilli() }.getOrDefault(0L)
                    "media:statistics" -> if (inEntry) views = p.getAttributeValue(null, "views")?.toLongOrNull() ?: -1L
                }
            } else if (event == XmlPullParser.END_TAG && p.name == "entry") {
                inEntry = false
                if (id.length == 11) out += Upload(
                    VideoItem(
                        id = id, title = title, channel = author.ifBlank { channel.name }, channelUrl = channel.url,
                        thumbnail = "https://i.ytimg.com/vi/$id/hqdefault.jpg", avatar = channel.avatar,
                        durationSec = 0L, views = views, uploaded = null,
                    ),
                    channel.id, published,
                )
            }
            event = p.next()
        }
        return out
    }

    /** The newest uploads of [channels], newest first; six feeds are asked at a time. */
    suspend fun feed(channels: List<SubChannel>): FeedPage = coroutineScope {
        val gate = Semaphore(6)
        val answers = channels.map { ch -> async(Dispatchers.IO) { gate.withPermit { uploads(ch) } } }.awaitAll()
        if (channels.isNotEmpty() && answers.all { it == null }) throw java.io.IOException("no channel feed answered")
        val now = java.time.Instant.now()
        val list = answers.filterNotNull().flatten().sortedByDescending { it.publishedMs }.take(150).map {
            if (it.publishedMs <= 0L) it.video else it.video.copy(uploaded = YouTube.relativeTime(java.time.Instant.ofEpochMilli(it.publishedMs), now))
        }
        FeedPage(list, null)
    }
}
