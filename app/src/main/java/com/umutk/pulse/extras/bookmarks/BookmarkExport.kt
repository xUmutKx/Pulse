package com.umutk.pulse.extras.bookmarks

import org.json.JSONArray
import org.json.JSONObject

/** The bookmarks written out: Pulse's own JSON (everything, read back by the import), or the bookmarks HTML every browser imports (topics and tags as folders). */
object BookmarkExport {
    fun json(list: List<Bookmark>): String = JSONObject().apply {
        put("app", "pulse-bookmarks"); put("version", 1); put("exported", System.currentTimeMillis())
        put("items", JSONArray().also { a -> list.forEach { a.put(it.toJson()) } })
    }.toString(1)

    fun html(list: List<Bookmark>): String = buildString {
        fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
        append("<!DOCTYPE NETSCAPE-Bookmark-file-1>\n<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">\n<TITLE>Bookmarks</TITLE>\n<H1>Pulse</H1>\n<DL><p>\n")
        for ((topic, items) in list.groupBy { it.shownTopic }.toSortedMap(compareBy { if (it.isEmpty()) "￿" else it })) {
            append("    <DT><H3>").append(esc(Bookmarks.topicName(topic))).append("</H3>\n    <DL><p>\n")
            for (b in items) {
                append("        <DT><A HREF=\"").append(esc(b.url)).append("\" ADD_DATE=\"").append(b.added / 1000).append('"')
                if (b.tags.isNotEmpty()) append(" TAGS=\"").append(esc(b.tags.joinToString(","))).append('"')
                append('>').append(esc(b.shownTitle)).append("</A>\n")
                if (b.note.isNotBlank()) append("        <DD>").append(esc(b.note.replace('\n', ' '))).append('\n')
            }
            append("    </DL><p>\n")
        }
        append("</DL><p>\n")
    }
}
