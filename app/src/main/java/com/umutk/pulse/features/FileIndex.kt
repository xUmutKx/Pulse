package com.umutk.pulse.features

import java.io.File

/**
 * Every file and folder name on the phone, kept in memory and on disk, so a search over the whole phone answers at once.
 * The phone is read once; after that only the folders that changed are read again.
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

    /**
     * Every folder walked, with the time it last changed and its names (a folder's name ends in '/'). A folder's time changes when a name is added,
     * removed or renamed in it, so the next walk reads again only the folders that changed and takes the rest from here. It is kept on disk, so
     * the whole phone is read once and later only what changed.
     */
    private val dirs = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, Array<String>>>()
    private val lock = Any()
    @Volatile private var loaded = false
    @Volatile private var building = false
    private const val CACHE = "file_index.bin"

    /** Walks [root] and keeps what it finds; only the folders that changed since the last walk are read again. Android's own folder (app data, mostly unreadable) is left out. */
    fun build(root: File, ctx: android.content.Context? = null) = synchronized(lock) {
        // the crawl of the whole phone runs at background priority (the performance log showed it taking a core for a minute while the pages waited)
        runCatching { android.os.Process.setThreadPriority(android.os.Process.myTid(), android.os.Process.THREAD_PRIORITY_BACKGROUND) }
        try {
            if (ctx != null && !loaded) load(ctx)
            val out = ArrayList<File>()
            val seen = HashMap<String, Pair<Long, Array<String>>>()
            var changed = false
            val stack = ArrayDeque<String>()
            stack.add(root.path)
            while (stack.isNotEmpty() && out.size < MAX_FILES) {
                val dir = stack.removeLast()
                val d = File(dir)
                val m = d.lastModified()
                val old = dirs[dir]
                val names = if (old != null && old.first == m && m != 0L) old.second else {
                    changed = true
                    val kids = d.listFiles() ?: continue
                    Array(kids.size) { i -> if (kids[i].isDirectory && !com.umutk.pulse.Compat.isLink(kids[i])) kids[i].name + "/" else kids[i].name }
                }
                seen[dir] = m to names
                for (n in names) {
                    val isDir = n.endsWith("/")
                    val name = if (isDir) n.dropLast(1) else n
                    out += File(d, name)
                    if (isDir && !(dir == root.path && name == "Android")) stack.add(dir.trimEnd('/') + "/" + name)
                }
            }
            if (seen.size != dirs.size) changed = true
            dirs.clear(); dirs.putAll(seen)
            files = out
            builtRoot = root.path; withHidden = true
            builtAt = System.currentTimeMillis()
            if (changed && ctx != null) save(ctx)
        } finally {
            runCatching { android.os.Process.setThreadPriority(android.os.Process.myTid(), android.os.Process.THREAD_PRIORITY_DEFAULT) }
        }
    }

    /**
     * True when a search under [root] can be answered from the index: the index of the whole storage is read from disk the first time and brought up
     * to date (only the changed folders are read). With no index yet, the first full walk starts in the background and this says no.
     */
    fun ready(ctx: android.content.Context, root: File): Boolean {
        val top = android.os.Environment.getExternalStorageDirectory()
        if (root.path != top.path && !root.path.startsWith(top.path.trimEnd('/') + "/")) return false
        if (!loaded) synchronized(lock) { if (!loaded) load(ctx) }
        if (dirs.isEmpty()) {
            if (!building) { building = true; Thread { try { build(top, ctx) } finally { building = false } }.start() }
            return false
        }
        if (files.isEmpty() || !withHidden || builtRoot != top.path || System.currentTimeMillis() - builtAt > 20_000L) build(top, ctx)
        return files.isNotEmpty()
    }

    private fun load(ctx: android.content.Context) {
        loaded = true
        runCatching {
            java.io.DataInputStream(java.io.BufferedInputStream(File(ctx.filesDir, CACHE).inputStream(), 1 shl 16)).use { i ->
                val n = i.readInt()
                repeat(n) {
                    val dir = i.readUTF(); val m = i.readLong(); val k = i.readInt()
                    dirs[dir] = m to Array(k) { i.readUTF() }
                }
            }
        }.onFailure { dirs.clear() }
    }

    private fun save(ctx: android.content.Context) {
        runCatching {
            val tmp = File(ctx.filesDir, "$CACHE.tmp")
            java.io.DataOutputStream(java.io.BufferedOutputStream(tmp.outputStream(), 1 shl 16)).use { o ->
                val snap = dirs.entries.toList()
                o.writeInt(snap.size)
                for ((dir, v) in snap) { o.writeUTF(dir); o.writeLong(v.first); o.writeInt(v.second.size); v.second.forEach { o.writeUTF(it) } }
            }
            tmp.renameTo(File(ctx.filesDir, CACHE))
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
