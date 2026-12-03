package com.umutk.pulse.features

import java.io.File

/**
 * Every file and folder name on the phone, kept in memory, so a search over the whole phone answers at once.
 * It is read again when it is older than five minutes; the first search reads it.
 */
object FileIndex {
    @Volatile private var files: List<File> = emptyList()
    @Volatile private var builtAt = 0L
    private const val MAX_AGE = 5 * 60_000L
    private const val MAX_FILES = 400_000

    fun isStale(): Boolean = System.currentTimeMillis() - builtAt > MAX_AGE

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
            .filter { hidden || !it.name.startsWith(".") }
            .filter { f -> val n = fold(f.name); words.all { n.contains(it) } }
            .take(limit).toList()
    }
}
