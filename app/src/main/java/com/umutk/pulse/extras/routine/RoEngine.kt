package com.umutk.pulse.extras.routine

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.umutk.pulse.Opt
import com.umutk.pulse.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** The routines of this phone, their variables and what they did, in the app's own folder. */
internal object RoStore {
    class Entry(val at: Long, val name: String, val why: String, val bad: String)
    val list = MutableStateFlow<List<Routine>>(emptyList())
    val log = MutableStateFlow<List<Entry>>(emptyList())
    val vars = ConcurrentHashMap<String, String>()
    @Volatile private var ready = false
    private lateinit var app: Context
    private fun dir() = File(app.filesDir, "routines").apply { mkdirs() }

    @Synchronized fun open(c: Context) {
        if (ready) return
        app = c.applicationContext; runCatching { Opt.load(app) }
        list.value = read("list.json")?.let { t -> runCatching { JSONArray(t).let { a -> (0 until a.length()).map { Routine.of(a.getJSONObject(it)) } } }.getOrNull() } ?: emptyList()
        read("vars.json")?.let { t -> runCatching { JSONObject(t).let { o -> for (k in o.keys()) vars[k] = o.optString(k) } } }
        log.value = read("log.json")?.let { t -> runCatching { JSONArray(t).let { a -> (0 until a.length()).map { a.getJSONObject(it) }.map { Entry(it.optLong("t"), it.optString("n"), it.optString("w"), it.optString("b")) } } }.getOrNull() } ?: emptyList()
        ready = true
    }
    private fun read(n: String): String? { val f = android.util.AtomicFile(File(dir(), n)); return runCatching { String(f.readFully()) }.getOrNull() }
    private fun write(n: String, t: String) { val f = android.util.AtomicFile(File(dir(), n)); val o = runCatching { f.startWrite() }.getOrNull() ?: return; try { o.write(t.toByteArray()); f.finishWrite(o) } catch (_: Throwable) { f.failWrite(o) } }

    @Synchronized private fun edit(f: (List<Routine>) -> List<Routine>) { list.value = f(list.value); write("list.json", JSONArray().also { a -> list.value.forEach { a.put(it.json()) } }.toString()); RoEngine.arm(app) }
    fun put(r: Routine) = edit { l -> if (l.any { it.id == r.id }) l.map { if (it.id == r.id) r else it } else l + r }
    fun remove(id: String) = edit { l -> l.filterNot { it.id == id } }
    fun enable(id: String, on: Boolean) = edit { l -> l.map { if (it.id == id) it.copy(on = on) else it } }
    fun move(id: String, by: Int) = edit { l -> val i = l.indexOfFirst { it.id == id }; val j = i + by; if (i < 0 || j !in l.indices) l else l.toMutableList().apply { add(j, removeAt(i)) } }
    fun byName(n: String) = list.value.firstOrNull { it.name.equals(n.trim(), true) }
    @Synchronized fun keepVars() = write("vars.json", JSONObject().also { o -> vars.forEach { (k, v) -> o.put(k, v.take(20_000)) } }.toString())
    @Synchronized fun wrote(name: String, why: String, bad: String) { log.value = (listOf(Entry(System.currentTimeMillis(), name, why, bad)) + log.value).take(200); write("log.json", JSONArray().also { a -> log.value.forEach { a.put(JSONObject().put("t", it.at).put("n", it.name).put("w", it.why).put("b", it.bad)) } }.toString()) }
    @Synchronized fun clearLog() { log.value = emptyList(); write("log.json", "[]") }
}

/** Decides what is due, sets the clock, starts and stops the runs. */
internal object RoEngine {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val running = ConcurrentHashMap<String, Job>()
    /** Changes at every start and end of a run. */
    val beat = MutableStateFlow(0)
    private val last = ConcurrentHashMap<String, Long>()

    private val clocks = setOf("time", "every", "sun")
    /** Does any routine need the phone to be watched? Only then the service runs. */
    fun watching(): Boolean = RoStore.list.value.any { r -> r.on && r.starts.any { "watch" in (Kinds.start(it.kind)?.needs ?: emptyList()) } }

    private fun alarmFor(c: Context, r: Routine, i: Int, make: Boolean): PendingIntent? = PendingIntent.getBroadcast(c, (r.id + i).hashCode(), Intent(c, RoAlarm::class.java).setAction("com.umutk.pulse.ROUTINE_CLOCK").setData(android.net.Uri.parse("routine:${r.id}/$i")),
        (if (make) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE) or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0))

    private var armed: List<Routine> = emptyList()
    /** Sets the clock of every time trigger again and starts or stops the watching service. */
    @Synchronized fun arm(c0: Context) {
        val c = c0.applicationContext; RoStore.open(c); val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = RoStore.list.value
        for (r in (armed + now).distinctBy { it.id }) for (i in 0 until 24) alarmFor(c, r, i, false)?.let { am.cancel(it); it.cancel() }
        armed = now
        for (r in now) if (r.on) r.starts.take(24).forEachIndexed { i, b -> if (b.kind in clocks) clock(c, am, r, i, b) }
        if (watching()) RoService.start(c) else RoService.look(c)
    }
    private fun clock(c: Context, am: AlarmManager, r: Routine, i: Int, b: Block) {
        val at = When.next(b, System.currentTimeMillis()) { day, rise -> RoPhone.place(c)?.let { When.sun(day, rise, it.first, it.second) } }; if (at <= 0L) return
        val p = alarmFor(c, r, i, true) ?: return
        val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        runCatching { if (Build.VERSION.SDK_INT >= 23) { if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p) else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p) } else am.setExact(AlarmManager.RTC_WAKEUP, at, p) }
    }
    /** The clock of trigger [i] of [id] rang. */
    fun rang(c: Context, id: String, i: Int) {
        val r = RoStore.list.value.firstOrNull { it.id == id } ?: return; if (!r.on) return; val b = r.starts.getOrNull(i) ?: return; if (b.kind !in clocks) return
        clock(c, c.getSystemService(Context.ALARM_SERVICE) as AlarmManager, r, i, b)
        fire(c, r, Kinds.start(b.kind)?.name ?: "", emptyMap())
    }

    /** Something happened on the phone: every routine with a fitting trigger starts. */
    fun event(c: Context, kind: String, extra: Map<String, String> = emptyMap(), fits: (Block) -> Boolean) {
        RoStore.open(c)
        for (r in RoStore.list.value) if (r.on) { val b = r.starts.firstOrNull { it.kind == kind && fits(it) } ?: continue; fire(c, r, Kinds.start(kind)?.name ?: kind, extra) }
    }

    /** Starts [r] when its conditions hold. [force]: by hand, without asking the conditions. A routine that is still running is not started again. */
    fun fire(c0: Context, r: Routine, why: String, extra: Map<String, String>, force: Boolean = false, depth: Int = 0) {
        val c = c0.applicationContext; val t = android.os.SystemClock.elapsedRealtime()
        if (depth > 8) return
        // the same event told twice at once counts once
        if (!force && depth == 0) { val o = last.put(r.id, t); if (o != null && t - o < 700) return }
        synchronized(running) {
            if (running[r.id]?.isActive == true) return
            val job = scope.launch(start = kotlinx.coroutines.CoroutineStart.LAZY) {
                val bad = ArrayList<String>(); var ran = false
                val seen: MutableMap<String, String> = RoPhone.Live(c, extra)
                val phone = RoPhone(c, depth)
                val lock = runCatching { (c.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager).newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "pulse:routine").apply { setReferenceCounted(false); acquire(10 * 60_000L) } }.getOrNull()
                try {
                    val ok = force || r.conds.isEmpty() || r.conds.map { phone.holds(Flow.filled(it, seen), seen) }.let { h -> if (r.any) h.any { it } else h.all { it } }
                    if (ok) { ran = true; Flow(phone, seen) { if (bad.size < 5) bad.add(it) }.run(r.steps) }
                } catch (e: kotlinx.coroutines.CancellationException) { bad.add(tr("Stopped", "Durduruldu")) } catch (e: Throwable) { bad.add(e.message ?: e.javaClass.simpleName) } finally {
                    phone.done(); runCatching { lock?.release() }
                    if (ran) { RoStore.keepVars(); RoStore.wrote(r.name, why, bad.joinToString("; ").take(400)) }
                    running.remove(r.id); beat.value++; RoService.look(c)
                }
            }
            running[r.id] = job; beat.value++
            RoService.start(c); job.start()
        }
    }
    fun stop(id: String) { running[id]?.cancel() }

    /** From the notification listener. */
    fun note(c: Context, pkg: String, title: String, text: String, category: String?, ongoing: Boolean) {
        RoStore.open(c); if (pkg == c.packageName) return; val l = RoStore.list.value; if (l.none { r -> r.on && r.starts.any { it.kind == "note" || it.kind == "call" } }) return
        val x = mapOf("app" to RoPhone.appName(c, pkg), "title" to title, "text" to text, "from" to title)
        if (category == "call") event(c, "call", x) { b -> b.s("who").let { it.isEmpty() || (title + " " + text).contains(it, true) } }
        else if (!ongoing) event(c, "note", x) { b -> b.s("app").let { it.isEmpty() || it == pkg } && b.s("has").let { it.isEmpty() || (title + " " + text).contains(it, true) } }
    }
}

/** A time trigger's clock, and the shortcuts and other apps that start a routine by its id. */
class RoAlarm : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val p = i.data?.schemeSpecificPart?.split('/') ?: return; RoStore.open(c)
        RoEngine.rang(c, p[0], p.getOrNull(1)?.toIntOrNull() ?: return)
    }
}

/** After a restart, an update, or a changed clock everything is set again. */
class RoBoot : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action !in setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED)) return
        RoStore.open(c); if (RoStore.list.value.none { it.on }) return
        RoEngine.arm(c); if (i.action == Intent.ACTION_BOOT_COMPLETED) RoEngine.event(c, "boot") { true }
    }
}

/** What a home-screen shortcut opens: runs its routine and is gone. */
class RoTap : android.app.Activity() {
    override fun onCreate(b: android.os.Bundle?) { super.onCreate(b); RoStore.open(this)
        val id = intent?.data?.schemeSpecificPart; RoStore.list.value.firstOrNull { it.id == id }?.let { RoEngine.fire(this, it, tr("Shortcut", "Kısayol"), emptyMap(), force = true) }; finish() }
}
