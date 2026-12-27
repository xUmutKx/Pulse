package com.umutk.pulse.features

import android.app.Activity
import android.app.ActivityManager
import android.app.Application
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.LruCache
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import com.umutk.pulse.Compat
import com.umutk.pulse.PCard
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.QuietChannel
import com.umutk.pulse.T
import com.umutk.pulse.tr
import java.io.Closeable
import java.io.File
import java.io.RandomAccessFile
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean

/**
 * How Pulse spares the phone. Every behaviour is on at first and can be switched off (Settings > Monitor). A switch is a marker file in filesDir, so every process of
 * Pulse sees the same value at once.
 */
object Lean {
    /** Heavy background jobs wait for the charger. */
    const val CHARGING = "charging"
    /** Heavy jobs run one at a time. */
    const val QUEUE = "queue"
    /** The island, the floating lyrics and the mascot stop with the screen off. */
    const val REST = "rest"
    /** Pictures held in memory are sized to the phone and let go when it runs low. */
    const val LOWMEM = "lowmem"
    /** A smaller picture cache on the storage. */
    const val SMALLCACHE = "smallcache"
    /** A process of an extra app that nothing uses ends by itself. */
    const val IDLEEXIT = "idleexit"
    /** A long, heavy processor use is reported. */
    const val CPUWATCH = "cpuwatch"

    private fun off(c: Context, key: String) = File(c.filesDir, "lean_$key.off")
    fun on(c: Context, key: String): Boolean = runCatching { !off(c, key).exists() }.getOrDefault(true)
    fun set(c: Context, key: String, v: Boolean) { runCatching { if (v) off(c, key).delete() else off(c, key).writeText("1") } }

    fun charging(c: Context): Boolean = runCatching {
        (c.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
    }.getOrDefault(false)

    /** A heavy job nobody asked for may run now. */
    fun mayRunHeavy(c: Context): Boolean = !on(c, CHARGING) || charging(c)
}

/**
 * One heavy job at a time, in all of Pulse's processes: a file lock, which the system releases if a process dies. Nothing waits here and no thread stands in line:
 * [acquire] answers at once, and a job that gets null comes back later (or, when the person asked for it, runs anyway).
 */
object HeavyGate {
    private val held = AtomicBoolean(false)

    fun acquire(c: Context): Closeable? {
        if (!Lean.on(c, Lean.QUEUE)) return Closeable { }
        if (!held.compareAndSet(false, true)) return null
        val ch = runCatching { RandomAccessFile(File(c.filesDir, "heavy.lock"), "rw").channel }.getOrNull()
        if (ch == null) { held.set(false); return Closeable { } }
        val lock = runCatching { ch.tryLock() }.getOrNull()
        if (lock == null) { runCatching { ch.close() }; held.set(false); return null }
        val closed = AtomicBoolean(false)
        return Closeable {
            if (closed.compareAndSet(false, true)) { runCatching { lock.release() }; runCatching { ch.close() }; held.set(false) }
        }
    }

    /** Runs [block] if no other heavy job runs; false when one does. */
    fun tryRun(c: Context, block: () -> Unit): Boolean {
        val h = acquire(c) ?: return false
        try { block() } finally { h.close() }
        return true
    }
}

/** The picture caches held in memory: sized by the phone's memory class, and all let go together when memory runs low. */
object MemCaches {
    private val lru = ArrayList<WeakReference<LruCache<*, *>>>()
    private val others = java.util.concurrent.CopyOnWriteArrayList<() -> Unit>()

    /** How much of a cache's normal size this phone gets. */
    private val factor: Float by lazy {
        val app = Compat.app
        if (app == null || !Lean.on(app, Lean.LOWMEM)) 1f
        else {
            val am = app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            when {
                lowRam(app) || am.memoryClass <= 128 -> 0.34f
                am.memoryClass <= 192 -> 0.5f
                am.memoryClass < 256 -> 0.75f
                else -> 1f
            }
        }
    }

    fun lowRam(c: Context): Boolean = Build.VERSION.SDK_INT >= 19 && runCatching { (c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).isLowRamDevice }.getOrDefault(false)

    /** [normal] bytes (or entries) on a phone with plenty of memory. */
    fun sized(normal: Int): Int = (normal * factor).toInt().coerceAtLeast(1)

    fun add(cache: LruCache<*, *>) {
        synchronized(lru) { lru.removeAll { it.get() == null }; lru.add(WeakReference<LruCache<*, *>>(cache)) }
    }

    /** For a cache that is not an LruCache. */
    fun onTrim(clear: () -> Unit) { others.add(clear) }

    /** [half]: the caches shrink to half of what they may hold; otherwise they are emptied. */
    fun trim(half: Boolean) {
        val all = synchronized(lru) { lru.mapNotNull { it.get() } }
        all.forEach { c -> runCatching { if (half && Build.VERSION.SDK_INT >= 17) c.trimToSize(c.maxSize() / 2) else c.evictAll() } }
        if (!half) others.forEach { runCatching(it) }
    }
}

/**
 * A process of an extra app that nothing uses ends by itself, as the system would end it when memory is short. Only when the system counts it as cached (no service:
 * so never while it plays, downloads, or serves a keyboard, launcher, accessibility or notification listener; no window on the screen; no other app holding on to it),
 * it has not used the processor or the storage for a minute, and no file job runs. A screen that can hold unsaved work keeps its process as long as it exists.
 */
object IdleExit {
    private const val CLOSED_MS = 5L * 60_000L
    private const val HIDDEN_MS = 30L * 60_000L
    private const val QUIET_MS = 60_000L
    /** Screens with nothing to lose: ended also while only hidden. */
    private val BROWSE = setOf("FilesActivity", "MapsActivity", "PunkActivity", "YtxActivity")

    private val main by lazy { Handler(Looper.getMainLooper()) }
    private val alive = java.util.IdentityHashMap<Activity, Boolean>()
    private var started = 0
    private var app: Application? = null
    private var cpu = -1L
    private var io = -1L

    fun install(a: Application, proc: String) {
        if (proc == a.packageName || proc.endsWith(":launcher") || proc.endsWith(":pass")) return
        app = a
        a.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(x: Activity, b: Bundle?) { alive[x] = true; plan() }
            override fun onActivityStarted(x: Activity) { started++; plan() }
            override fun onActivityResumed(x: Activity) {}
            override fun onActivityPaused(x: Activity) {}
            override fun onActivityStopped(x: Activity) { started--; plan() }
            override fun onActivitySaveInstanceState(x: Activity, b: Bundle) {}
            override fun onActivityDestroyed(x: Activity) { alive.remove(x); plan() }
        })
        plan()
    }

    private val look = Runnable { check() }

    /** Hidden and yet busy without reading or writing anything: a page or a timer that runs on for nobody. After a few such minutes the process ends (Android itself ended it as "excessive CPU"). */
    private var burnt = -1L
    private var burntIo = 0L
    private var hot = 0
    private val burn: Runnable = Runnable {
        val a = app ?: return@Runnable
        if (started > 0 || !Lean.on(a, Lean.IDLEEXIT) || alive.keys.any { it.javaClass.simpleName !in BROWSE }) return@Runnable
        val info = ActivityManager.RunningAppProcessInfo(); ActivityManager.getMyMemoryState(info)
        val used = android.os.Process.getElapsedCpuTime(); val moved = moved(); val idle = info.importance >= ActivityManager.RunningAppProcessInfo.IMPORTANCE_CACHED && FileJobs.running().isEmpty()
        hot = if (idle && burnt >= 0 && used - burnt > QUIET_MS * 12 / 100 && moved - burntIo < 4L * 1024 * 1024) hot + 1 else 0
        burnt = used; burntIo = moved
        if (hot >= 3) { android.util.Log.w("IdleExit", "busy in the background for nothing, ended"); android.os.Process.killProcess(android.os.Process.myPid()) } else again()
    }
    private fun again() { main.postDelayed(burn, QUIET_MS) }
    private fun moved(): Long = runCatching { File("/proc/self/io").readLines().filter { it.startsWith("rchar") || it.startsWith("wchar") }.sumOf { it.substringAfter(':').trim().toLong() } }.getOrDefault(0L)

    private fun plan() {
        cpu = -1L
        main.removeCallbacks(look); main.removeCallbacks(burn); burnt = -1L; hot = 0
        if (started > 0) return
        again()
        main.postDelayed(look, if (alive.isEmpty()) CLOSED_MS else HIDDEN_MS)
    }

    private fun check() {
        val a = app ?: return
        if (started > 0 || !Lean.on(a, Lean.IDLEEXIT)) return
        if (alive.keys.any { it.javaClass.simpleName !in BROWSE }) return
        val info = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(info)
        if (info.importance < ActivityManager.RunningAppProcessInfo.IMPORTANCE_CACHED || FileJobs.running().isNotEmpty()) { cpu = -1L; main.postDelayed(look, CLOSED_MS); return }
        // work on a plain thread (a copy, a download) shows in the processor time or in the bytes read and written
        val nowCpu = android.os.Process.getElapsedCpuTime()
        val nowIo = moved()
        if (cpu < 0 || nowCpu - cpu > 600L || nowIo - io > 256L * 1024) {
            cpu = nowCpu; io = nowIo
            main.postDelayed(look, QUIET_MS)
            return
        }
        android.os.Process.killProcess(android.os.Process.myPid())
    }
}

/**
 * A Pulse process that used a lot of processor for a long time is told of, with the lag report already made. It is looked at only when the periodic background
 * pass runs anyway (the service janitor or the accessibility repair), at most one notification in twelve hours.
 */
object CpuWatch {
    private const val MIN_SPAN = 10L * 60_000L
    private const val MAX_SPAN = 6L * 3600_000L
    private const val EVERY = 12L * 3600_000L
    /** Of one core, on average over the whole span. */
    private const val PERCENT = 25.0

    /** Blocking (reads /proc, and measures for some seconds when it finds something): call off the main thread. */
    @Synchronized fun check(c0: Context) {
        val c = c0.applicationContext
        if (!Lean.on(c, Lean.CPUWATCH)) return
        val sp = c.getSharedPreferences("cpu_watch", Context.MODE_PRIVATE)
        val now = SystemClock.uptimeMillis()
        val prevAt = sp.getLong("at", 0L)
        val span = now - prevAt
        if (prevAt != 0L && span >= 0 && span < MIN_SPAN) return
        // "pid:start" -> ticks (1/100 s) of every process of Pulse's own user
        val mine = android.os.Process.myUid()
        val cur = HashMap<String, Long>()
        for (pid in File("/proc").list().orEmpty().mapNotNull { it.toIntOrNull() }) runCatching {
            if (android.system.Os.stat("/proc/$pid").st_uid != mine) return@runCatching
            val f = File("/proc/$pid/stat").readText().substringAfterLast(')').trim().split(' ')
            cur["$pid:${f[19]}"] = f[11].toLong() + f[12].toLong()
        }
        val prev = sp.getString("p", "").orEmpty().split(';').mapNotNull { e -> e.split('=').takeIf { it.size == 2 }?.let { it[0] to (it[1].toLongOrNull() ?: 0L) } }.toMap()
        sp.edit().putLong("at", now).putString("p", cur.entries.joinToString(";") { "${it.key}=${it.value}" }).apply()
        if (prevAt == 0L || span < 0 || span > MAX_SPAN) return
        val wall = System.currentTimeMillis()
        if (wall - sp.getLong("told", 0L) < EVERY) return
        // what the person is looking at (a game, a video) is meant to be busy
        val awake = runCatching { (c.getSystemService(Context.POWER_SERVICE) as PowerManager).isInteractive }.getOrDefault(true)
        val front = if (!awake) emptySet() else runCatching {
            (c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).runningAppProcesses.orEmpty()
                .filter { it.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND }.map { it.pid }.toSet()
        }.getOrDefault(emptySet())
        val worst = cur.entries.mapNotNull { (k, v) ->
            val before = prev[k] ?: return@mapNotNull null
            val pid = k.substringBefore(':').toInt()
            if (pid in front) null else pid to (v - before) * 1000.0 / span
        }.maxByOrNull { it.second } ?: return
        if (worst.second < PERCENT) return
        sp.edit().putLong("told", wall).apply()
        val name = runCatching { File("/proc/${worst.first}/cmdline").readText().substringBefore('\u0000').trim() }.getOrDefault("").ifEmpty { "pid ${worst.first}" }
        val head = "$name: ${worst.second.toInt()}% / ${span / 60_000L} min"
        val text = LagReport.auto(c, head) ?: return
        notify(c, head, text)
    }

    private fun notify(c: Context, head: String, text: String) = runCatching {
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(QuietChannel("cpuwatch", tr("Processor use", "İşlemci kullanımı"), NotificationManager.IMPORTANCE_LOW))
        val send = Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text.take(60_000)), "Pulse").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val open = PendingIntent.getActivity(c, 7301, send, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        nm.notify(7301, NotificationCompat.Builder(c, "cpuwatch").setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle(tr("Lag report ready", "Kasma raporu hazır")).setContentText(head).setContentIntent(open).setAutoCancel(true).build())
    }
}

/** Settings > Monitor: the switches of [Lean]. */
@Composable
fun LeanCard() {
    val ctx = LocalContext.current
    PCard {
        LeanRow(Lean.CHARGING, "battery", tr("Heavy jobs only while charging", "Ağır işler yalnız şarjda"), tr("Backup, photo reading, lyrics search; a backup two weeks late runs anyway", "Yedek, fotoğraf okuma, söz arama; iki hafta geciken yedek yine alınır"))
        LeanRow(Lean.QUEUE, "clock", tr("One heavy job at a time", "Ağır işler sırayla"), "")
        LeanRow(Lean.REST, "power", tr("Rest with the screen off", "Ekran kapalıyken dinlen"), tr("Island, floating lyrics, mascot", "Ada, yüzen sözler, maskot"))
        LeanRow(Lean.LOWMEM, "cpu", tr("Spare memory", "Belleği koru"), tr("Picture caches fit the phone", "Resim önbellekleri telefona göre"))
        LeanRow(Lean.SMALLCACHE, "folder", tr("Small picture cache", "Küçük resim önbelleği"), "")
        LeanRow(Lean.IDLEEXIT, "close", tr("Close unused extra apps", "Kullanılmayan ek uygulamaları kapat"), "")
        LeanRow(Lean.CPUWATCH, "bug", tr("Report heavy processor use", "Aşırı işlemci kullanımını bildir"), tr("Makes the lag report by itself", "Kasma raporunu kendisi hazırlar"))
    }
}

@Composable
private fun LeanRow(key: String, icon: String, title: String, sub: String) {
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(Lean.on(ctx, key)) }
    fun put(v: Boolean) { on = v; Lean.set(ctx, key, v) }
    Row(Modifier.fillMaxWidth().clickable { put(!on) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, T.text, 22.dp)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, color = T.text, fontSize = 15.sp)
            if (sub.isNotEmpty()) Text(sub, color = T.sub, fontSize = 12.sp)
        }
        PSwitch(on, { put(it) })
    }
}
