package com.umutk.pulse.features

import java.io.File

/**
 * Every file and folder name on the phone, kept in memory, so a search over the whole phone answers at once.
 * It is read again when it is older than five minutes; the first search reads it.
 */
object FileIndex {
    @Volatile private var files: List<File> = emptyList()
    @Volatile private var builtAt = 0L
    /** The folder the index was read from, and whether its hidden folders were walked too. */
    @Volatile private var builtRoot = ""
    @Volatile private var withHidden = true
    private const val MAX_AGE = 5 * 60_000L
    private const val MAX_FILES = 400_000

    fun isStale(): Boolean = System.currentTimeMillis() - builtAt > MAX_AGE

    /** True when a fresh index covers [root] (it lies inside the folder the index was read from) and holds the hidden names when they are wanted. */
    fun covers(root: File, hidden: Boolean): Boolean =
        !isStale() && files.isNotEmpty() && (withHidden || !hidden) && (root.path == builtRoot || root.path.startsWith(builtRoot.trimEnd('/') + "/"))

    /** Keeps a walk made by a search (see [FileSearch.stream]): the next search over the same storage answers from memory. */
    fun put(root: File, list: List<File>, hidden: Boolean) {
        files = list; builtRoot = root.path; withHidden = hidden; builtAt = System.currentTimeMillis()
    }

    /** Walks [root] and keeps what it finds. Android's own folder (app data, mostly unreadable) is left out. */
    fun build(root: File) {
        // the crawl of the whole phone runs at background priority (the performance log showed it taking a core for a minute while the pages waited)
        runCatching { android.os.Process.setThreadPriority(android.os.Process.myTid(), android.os.Process.THREAD_PRIORITY_BACKGROUND) }
        try {
            val out = ArrayList<File>()
            val stack = ArrayDeque<File>()
            stack.add(root)
            while (stack.isNotEmpty() && out.size < MAX_FILES) {
                val dir = stack.removeLast()
                val kids = dir.listFiles() ?: continue
                for (f in kids) {
                    out += f
                    if (f.isDirectory && !(dir == root && f.name == "Android")) stack.add(f)
                }
            }
            files = out
            builtRoot = root.path; withHidden = true
            builtAt = System.currentTimeMillis()
        } finally {
            runCatching { android.os.Process.setThreadPriority(android.os.Process.myTid(), android.os.Process.THREAD_PRIORITY_DEFAULT) }
        }
    }

    /** The first [limit] names that contain [q] (case-insensitive); hidden names only when [hidden] is on. */
    fun search(q: String, hidden: Boolean, limit: Int = 300): List<File> {
        val needle = q.trim()
        if (needle.isEmpty()) return emptyList()
        // every word, whatever the case, the Turkish letters or the separators ("mito sunu" finds "Mitokondri_sunumu.pptx")
        fun fold(t: String): String = buildString(t.length) {
            for (ch in t.lowercase(java.util.Locale.ROOT)) append(when (ch) { 'ı', 'İ', 'î' -> 'i'; 'ş' -> 's'; 'ğ' -> 'g'; 'ü', 'û' -> 'u'; 'ö' -> 'o'; 'ç' -> 'c'; 'â' -> 'a'; '_', '-', '.', '(', ')', '[', ']' -> ' '; else -> ch })
        }
        val words = fold(needle).split(' ').filter { it.isNotEmpty() }
        return files.asSequence()
            .filter { hidden || (!it.name.startsWith(".") && !it.path.contains("/.")) }
            .filter { f -> val n = fold(f.name); words.all { n.contains(it) } }
            .take(limit).toList()
    }

    /** Folders indexed on their own (a long press on a folder): path -> (when, every file and folder under it). */
    private val folders = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, List<File>>>()
    private val running = java.util.Collections.synchronizedSet(HashSet<String>())

    /** The names under [root] from a folder index that holds it (the folder itself or one above it), or null when none is fresh. */
    fun folderList(root: File): List<File>? {
        val now = System.currentTimeMillis()
        for ((p, v) in folders) {
            if (now - v.first > MAX_AGE) continue
            if (root.path == p) return v.second
            if (root.path.startsWith("$p/")) return v.second.filter { it.path.startsWith(root.path + "/") }
        }
        return null
    }

    /**
     * Indexes [dir] in the background (a thread at background priority, the page never waits): every name under it is kept for a few minutes, so a search there
     * answers from memory. [done] gets the number of names (on the thread; post it to the main thread to show it); a folder already being read is skipped.
     */
    fun indexFolder(dir: File, done: (Int) -> Unit) {
        if (!dir.isDirectory || !running.add(dir.path)) return
        Thread {
            runCatching { android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND) }
            try {
                val out = ArrayList<File>()
                val stack = ArrayDeque<File>(); stack.add(dir)
                while (stack.isNotEmpty() && out.size < MAX_FILES) {
                    val d = stack.removeLast()
                    val kids = d.listFiles() ?: continue
                    for (f in kids) { out += f; if (f.isDirectory && !com.umutk.pulse.Compat.isLink(f)) stack.add(f) }
                }
                folders[dir.path] = System.currentTimeMillis() to out
                done(out.size)
            } finally { running.remove(dir.path) }
        }.start()
    }
}
