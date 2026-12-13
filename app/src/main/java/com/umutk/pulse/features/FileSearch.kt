package com.umutk.pulse.features

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import java.io.File
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Searching the names of the whole phone for the page of its own in Files. The Rust library does the walk when it is in the APK; without it the same walk is done by Kotlin threads
 * (slower, still several folders at a time). The searches typed are kept as a history (the last 30).
 */
object FileSearch {
    /** The files and folders under [root] whose name contains [q]; folders first, then by name. */
    fun find(root: File, q: String, hidden: Boolean, limit: Int = 400): List<File> {
        val needle = q.trim()
        if (needle.length < 2) return emptyList()
        val raw: List<File> = if (FileSearchNative.AVAILABLE) runCatching { FileSearchNative.search(root.path, needle, hidden, limit).map { File(it) } }.getOrNull() ?: walk(root, needle, hidden, limit)
        else walk(root, needle, hidden, limit)
        return raw.sortedWith(compareBy<File>({ !it.isDirectory }, { it.name.lowercase() }))
    }

    /** A folder's entry with what the sort needs, read once. */
    class Entry(val file: File, val dir: Boolean, val size: Long, val modified: Long)

    /** The entries of [dir] read in one native pass (no stat for each file from Kotlin); null when the library is not in the APK, then the caller reads the folder itself. */
    fun list(dir: File, hidden: Boolean): List<Entry>? {
        if (!FileSearchNative.AVAILABLE) return null
        return runCatching {
            FileSearchNative.list(dir.path, hidden).mapNotNull { row ->
                val p = row.split('\u0001')
                if (p.size < 4) null else Entry(File(dir, p[0]), p[1] == "1", p[2].toLongOrNull() ?: 0L, p[3].toLongOrNull() ?: 0L)
            }
        }.getOrNull()
    }

    private fun fold(s: String): String = buildString { for (c in s) append(when (c) { 'İ', 'ı', 'I' -> 'i'; else -> c.lowercaseChar() }) }

    /** The Kotlin walk: four threads take folders from a shared queue. */
    private fun walk(root: File, q: String, hidden: Boolean, limit: Int): List<File> {
        val needle = fold(q)
        val queue = ConcurrentLinkedQueue<File>().apply { add(root) }
        val pending = AtomicInteger(1)
        val stop = AtomicBoolean(false)
        val hits = java.util.Collections.synchronizedList(ArrayList<File>())
        val ts = (1..4).map {
            Thread {
                android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND)
                while (!stop.get()) {
                    val d = queue.poll()
                    if (d == null) { if (pending.get() == 0) break; Thread.sleep(2); continue }
                    d.listFiles()?.forEach { f ->
                        if (hidden || !f.name.startsWith(".")) {
                            if (fold(f.name).contains(needle)) { hits += f; if (hits.size >= limit) stop.set(true) }
                            if (f.isDirectory && !(d == root && f.name == "Android") && !java.nio.file.Files.isSymbolicLink(f.toPath())) { pending.incrementAndGet(); queue.add(f) }
                        }
                    }
                    pending.decrementAndGet()
                }
            }.also { it.start() }
        }
        ts.forEach { it.join() }
        return hits.take(limit)
    }


    /** Lower case without the Turkish letters and the separators, so "mito sunu" finds "Mitokondri_sunumu.pptx". */
    fun foldName(t: String): String = buildString(t.length) {
        for (ch in t.lowercase(java.util.Locale.ROOT)) append(when (ch) { 'ı', 'İ', 'î' -> 'i'; 'ş' -> 's'; 'ğ' -> 'g'; 'ü', 'û' -> 'u'; 'ö' -> 'o'; 'ç' -> 'c'; 'â' -> 'a'; '_', '-', '.', '(', ')', '[', ']' -> ' '; else -> ch })
    }

    private fun words(q: String): List<String> = foldName(q.trim()).split(' ').filter { it.isNotEmpty() }

    /** Names that start with the first word come first, then a word inside the name, then the rest; shorter names before longer ones. */
    private fun ranked(hits: List<File>, words: List<String>): List<File> {
        val w0 = words.firstOrNull().orEmpty()
        return hits.map { f -> val n = foldName(f.name); f to when { n.startsWith(w0) -> 0; n.contains(" $w0") -> 1; else -> 2 } }
            .sortedWith(compareBy<Pair<File, Int>> { it.second }.thenBy { it.first.name.length }).map { it.first }
    }

    /** One step of [stream]: the results so far and whether the search has finished. */
    class Progress(val files: List<File>, val done: Boolean)

    /**
     * Searches the names under [root] and sends the results as they come (a new list a few times a second), so the page shows the first ones at once:
     * the in-memory index when it is fresh, else the media index of the phone (every file it knows, in one query) and then a walk of the folders.
     * Typing a new letter cancels the old search at once (the walk checks between folders); a walk over the whole storage is kept as the index for the next searches.
     */
    fun stream(ctx: Context, root: File, q: String, hidden: Boolean, limit: Int = 500): Flow<Progress> = channelFlow {
        val ws = words(q)
        if (ws.isEmpty() || q.trim().length < 2) { send(Progress(emptyList(), true)); return@channelFlow }
        fun ok(name: String) = foldName(name).let { n -> ws.all { n.contains(it) } }
        val prefix = root.path.trimEnd('/') + "/"
        if (FileIndex.covers(root, hidden) || FileIndex.ready(ctx, root)) {
            send(Progress(ranked(FileIndex.search(q, hidden, 20_000).filter { it.path.startsWith(prefix) && ok(it.name) }.take(limit), ws), true))
            return@channelFlow
        }
        // a folder indexed by a long press: answered from memory
        FileIndex.folderList(root)?.let { l ->
            send(Progress(ranked(l.asSequence().filter { (hidden || !it.path.removePrefix(prefix).split('/').any { s -> s.startsWith(".") }) && ok(it.name) }.take(limit).toList(), ws), true))
            return@channelFlow
        }
        val seen = HashSet<String>()
        val hits = ArrayList<File>()
        var sentAt = 0L
        var sentSize = -1
        fun push(done: Boolean) {
            if (!done && (hits.size == sentSize || System.currentTimeMillis() - sentAt < 180)) return
            sentAt = System.currentTimeMillis(); sentSize = hits.size
            trySend(Progress(ranked(hits.toList(), ws), done))
        }
        fun add(f: File) { if (hits.size < limit && seen.add(f.path)) hits += f }
        // 1) the media index: one query, answers in a moment for most files
        runCatching {
            val col = android.provider.MediaStore.Files.FileColumns.DATA
            ctx.contentResolver.query(android.provider.MediaStore.Files.getContentUri("external"), arrayOf(col),
                "$col LIKE ? AND ${android.provider.MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?",
                arrayOf("$prefix%", "%" + q.trim().split(' ').first { it.isNotBlank() }.take(40) + "%"), null)?.use { c ->
                while (c.moveToNext() && isActive && hits.size < limit) {
                    val path = c.getString(0) ?: continue
                    if (!hidden && path.removePrefix(prefix).split('/').any { it.startsWith(".") }) continue
                    val f = File(path)
                    if (ok(f.name)) add(f)
                }
            }
        }
        if (!isActive) return@channelFlow
        push(false)
        // 2) the walk: what the media index does not know (folders, hidden or new files); the whole storage walked is kept as the index
        val top = android.os.Environment.getExternalStorageDirectory()
        val keep = if (root.path == top.path) ArrayList<File>() else null
        val queue = ArrayDeque<File>(); queue.add(root)
        var complete = true
        while (queue.isNotEmpty()) {
            if (!isActive) return@channelFlow
            if (keep != null && keep.size > 400_000) { complete = false; break }
            val d = queue.removeFirst()
            val kids = d.listFiles() ?: continue
            for (f in kids) {
                val n = f.name
                if (!hidden && n.startsWith(".")) continue
                keep?.add(f)
                if (hits.size < limit && ok(n)) add(f)
                if (f.isDirectory && !(d.name == "Android" && (n == "data" || n == "obb")) && !com.umutk.pulse.Compat.isLink(f)) queue.add(f)
            }
            if (keep == null && hits.size >= limit) break
            push(false)
        }
        if (keep != null && complete && isActive) FileIndex.put(root, keep, hidden)
        push(true)
    }.conflate().flowOn(Dispatchers.IO)

    private fun sp(c: Context) = c.getSharedPreferences("files_search", Context.MODE_PRIVATE)

    /** The searches typed before, newest first. */
    fun history(c: Context): List<String> = sp(c).getString("h", "").orEmpty().split('\n').filter { it.isNotBlank() }

    fun remember(c: Context, q: String) {
        val t = q.trim(); if (t.length < 2) return
        sp(c).edit().putString("h", (listOf(t) + history(c).filter { !it.equals(t, true) }).take(30).joinToString("\n")).apply()
    }

    fun forget(c: Context, q: String? = null) {
        sp(c).edit().putString("h", if (q == null) "" else history(c).filter { it != q }.joinToString("\n")).apply()
    }
}
