package com.umutk.pulse

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.util.Locale

/**
 * WhatsApp's calls for the recap and a person's call page (root). They are in WhatsApp's own list on this phone and in no other place, so that file is copied for a
 * moment, only its call list is read (who, when, how long; no message), and the copy goes at once. What was read stays in Pulse's own folder, so calls that WhatsApp
 * drops later are still counted. Off until it is switched on.
 */
internal object CtWaCalls {
    var on by mutableStateOf(false); private set
    var busy by mutableStateOf(false); private set
    var list by mutableStateOf<List<CtCall>>(emptyList()); private set
    private var ready = false
    private fun sp(c: Context) = c.getSharedPreferences("ct_wa_calls", Context.MODE_PRIVATE)
    private fun file(c: Context) = File(c.filesDir, "ct_wa_calls.tsv")

    /** Switches it; off also forgets what was read. */
    fun set(c: Context, v: Boolean) { on = v; sp(c).edit().putBoolean("on", v).remove("seen").apply(); if (!v) { list = emptyList(); file(c).delete() } }

    /** The kept calls, then the new ones when WhatsApp's list has changed. Null when all went well, else "root", "space", "none". Blocking. */
    fun refresh(c: Context): String? {
        synchronized(this) { if (!ready) { ready = true; on = sp(c).getBoolean("on", false); if (on) list = read(c) }; if (!on || busy) return null; busy = true }
        try {
            if (Shell.root != true && !Shell.detectRoot()) return "root"
            val got = ArrayList<CtCall>(); var why: String? = "none"; val seen = sp(c).getString("seen", "").orEmpty(); val now = StringBuilder()
            for (pkg in waApps) {
                if (!ctInstalled(c, pkg)) continue
                val (mode, base) = Shell.rootSee(Shell.dataPaths(pkg)) ?: continue
                val stamp = stat(mode, base); now.append(pkg).append('=').append(stamp.first).append(';')
                if (stamp.first.isEmpty()) continue
                if (seen.contains("$pkg=${stamp.first};")) { why = null; continue }
                val r = calls(c, mode, base, stamp.second); if (r.second == null) { got += r.first; why = null } else { why = r.second; now.append('!') }
            }
            if (got.isNotEmpty()) {
                val all = (got + list).distinctBy { it.date / 1000 to ctKeyOf(it.number) }.sortedByDescending { it.date }
                synchronized(this) { if (on) { list = all; write(c, all) } }
            }
            if (why == null && on) sp(c).edit().putString("seen", now.toString()).apply()
            return if (list.isNotEmpty()) null else why
        } catch (_: Throwable) { return "none" } finally { busy = false }
    }

    /** When WhatsApp's file and its journal were last written, and how big they are together. */
    private fun stat(mode: Int, base: String): Pair<String, Long> = runCatching {
        val p = ProcessBuilder(Shell.rootArgs("exec 2>/dev/null; stat -c '%Y %s' '$base/databases/msgstore.db' '$base/databases/msgstore.db-wal'", mode)).start()
        runCatching { p.outputStream.close() }
        val l = p.inputStream.bufferedReader().readLines().map { it.trim().split(' ') }.filter { it.size == 2 }; p.waitFor()
        l.joinToString("-") { it.joinToString(".") } to l.sumOf { it[1].toLongOrNull() ?: 0L }
    }.getOrDefault("" to 0L)

    private fun calls(c: Context, mode: Int, base: String, size: Long): Pair<List<CtCall>, String?> {
        val dir = File(c.cacheDir, "wa_calls").apply { deleteRecursively(); mkdirs() }
        try {
            if (dir.usableSpace < size + size / 4 + 200_000_000L) return emptyList<CtCall>() to "space"
            val db = File(dir, "m.db")
            if (!waCopy(mode, "$base/databases/msgstore.db", db)) return emptyList<CtCall>() to "none"
            waCopy(mode, "$base/databases/msgstore.db-wal", File(dir, "m.db-wal"))
            val out = ArrayList<CtCall>()
            SQLiteDatabase.openDatabase(db.path, null, SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.NO_LOCALIZED_COLLATORS).use { d ->
                fun cols(t: String) = d.rawQuery("PRAGMA table_info($t)", null).use { q -> buildSet { while (q.moveToNext()) add(q.getString(1).lowercase(Locale.ROOT)) } }
                val k = cols("call_log"); if ("jid_row_id" !in k || "timestamp" !in k) return emptyList<CtCall>() to "none"
                fun has(n: String, or: String = "0") = if (n in k) "l.$n" else or
                // newer chats know a person by a private id; the number is one step further
                val map = "jid_row_id" in cols("jid_map"); val group = "group_jid_row_id" in k && "subject" in cols("chat")
                val sql = "SELECT j.user, j.server, ${if (map) "n.user" else "NULL"}, l.timestamp, ${has("from_me")}, ${has("video_call")}, ${has("duration")}, ${has("call_result")}, " +
                    (if (group) "l.group_jid_row_id, g.subject" else "0, NULL") + " FROM call_log l LEFT JOIN jid j ON j._id = l.jid_row_id" +
                    (if (map) " LEFT JOIN jid_map m ON m.lid_row_id = l.jid_row_id LEFT JOIN jid n ON n._id = m.jid_row_id" else "") +
                    (if (group) " LEFT JOIN chat g ON g.jid_row_id = l.group_jid_row_id AND l.group_jid_row_id > 0" else "") + " ORDER BY l.timestamp DESC LIMIT 20000"
                var links: Map<String, String>? = null
                d.rawQuery(sql, null).use { q ->
                    while (q.moveToNext()) {
                        val user = q.getString(0).orEmpty(); val lid = q.getString(1) == "lid"
                        val crowd = q.getLong(8) > 0 || q.getString(1) == "g.us"
                        val num = when { crowd -> ""; !lid -> user; else -> q.getString(2) ?: (links ?: waLinks(c, mode, base, HashSet()).first.also { links = it })[user].orEmpty() }
                        val secs = q.getLong(6); val mine = q.getInt(4) == 1
                        out += CtCall(if (num.isEmpty()) "" else "+$num", if (crowd) q.getString(9)?.takeIf { it.isNotBlank() } ?: ctr("WhatsApp group", "WhatsApp grubu") else null,
                            when { mine -> 2; secs > 0 -> 1; q.getInt(7) == 4 -> 5; else -> 3 }, q.getLong(3), secs, wa = true, video = q.getInt(5) == 1)
                    }
                }
            }
            return out.distinctBy { it.date to it.number } to null
        } catch (_: Throwable) { return emptyList<CtCall>() to "none" } finally { dir.deleteRecursively() }
    }

    private fun write(c: Context, l: List<CtCall>) = runCatching {
        val t = File(c.filesDir, "ct_wa_calls.new")
        t.writeText(l.joinToString("\n") { listOf(it.number, it.type, it.date, it.secs, if (it.video) 1 else 0, it.name.orEmpty().replace(Regex("\\s+"), " ")).joinToString("\t") }); t.renameTo(file(c)) }
    private fun read(c: Context): List<CtCall> = runCatching { file(c).readLines().mapNotNull { r -> val p = r.split('\t'); if (p.size < 6) null else CtCall(p[0], p[5].ifEmpty { null }, p[1].toInt(), p[2].toLong(), p[3].toLong(), wa = true, video = p[4] == "1") } }.getOrDefault(emptyList())

    /** The phone's calls and WhatsApp's in one list; a call that WhatsApp also wrote into the phone's list counts once. */
    fun join(phone: List<CtCall>, wa: List<CtCall>): List<CtCall> {
        if (wa.isEmpty()) return phone
        val at = wa.groupBy { ctKeyOf(it.number) }
        return (phone.filter { p -> !p.other || at[ctKeyOf(p.number)].orEmpty().none { kotlin.math.abs(it.date - p.date) < 60_000 } } + wa).sortedByDescending { it.date }
    }
}
