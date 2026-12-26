package com.umutk.pulse.extras.launcher

import android.content.Context
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.graphics.asImageBitmap
import com.umutk.pulse.Shell
import com.umutk.pulse.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

/** The settings of the phone's apps in the desktop's windows (their own file, so the launcher's settings file is not touched). */
object AppWinPrefs {
    /** The apps of the phone open in windows drawn by the look (title bar, buttons, frame), with root or Shizuku. */
    var on by mutableStateOf(true)
    /** Every app that comes up full screen while the desktop is on (from a notification, a link, another app) is made a window too. */
    var capture by mutableStateOf(true)
    /** How tall the strip at the top of a window is that the look's title bar covers: the phone's own window bar is under it. -1 = automatic. */
    var coverDp by mutableIntStateOf(-1)
    /** "auto" (root first, then Shizuku), "root" or "shizuku". */
    var engine by mutableStateOf("auto")
    private var loaded = false

    fun load(c: Context) {
        if (loaded) return
        val p = c.getSharedPreferences("appwin", Context.MODE_PRIVATE)
        on = p.getBoolean("on", true); capture = p.getBoolean("capture", true); coverDp = p.getInt("cover", -1); engine = p.getString("engine", "auto") ?: "auto"
        loaded = true
    }
    fun save(c: Context) {
        c.getSharedPreferences("appwin", Context.MODE_PRIVATE).edit().putBoolean("on", on).putBoolean("capture", capture).putInt("cover", coverDp).putString("engine", engine).apply()
    }
    /** The phone's own bar at the top of a window: about 32 dp on One UI's pop-up windows and on Android's freeform windows. */
    fun cover(): Int = if (coverDp >= 0) coverDp else 32
}

/**
 * The apps of the phone as windows of the launcher's desktop (Windows and Linux looks). Android's freeform windows do the windowing; Pulse, with
 * root or Shizuku, watches every task through [AppWinServer], keeps each freeform task as a [DWin] in [DesktopWindows.list] (so the taskbars, Alt+Tab,
 * Task View, snap layouts and the workspaces see them like Pulse's own windows), and draws the look's own title bar and frame over each window
 * ([AppWindowFrames]), over the phone's own bar. Moving, resizing, maximising, minimising and closing go back to the system.
 * Without root or Shizuku the apps open in Android's own freeform windows (when they are on), else full screen.
 */
object AppWindows {
    class Task(val id: Int, val pkg: String, val mode: Int, val rect: Rect, val visible: Boolean, val focused: Boolean, val type: Int, val label: String, val cls: String, val clear: Boolean = false)

    /** off, starting, on, no-power (no root and no Shizuku), failed. */
    var state by mutableStateOf("off")
    var note by mutableStateOf("")
    /** The phone's tasks, the top one first. */
    var tasks by mutableStateOf<List<Task>>(emptyList())
    /** The desktop's area for windows on the screen (pixels): the launcher's window layer, above the taskbar. */
    var area by mutableStateOf(Rect())
    var density = 1f
    var look by mutableStateOf("")
    /** The launcher is on the screen (started); while it is away nothing is pulled to the front. */
    var launcherShown by mutableStateOf(false)
    /** A window being resized by its edge: its frame follows the finger, the app gets the size when the finger lifts. */
    var resizing by mutableIntStateOf(0)
    /** For each window shown with a frame: the windows above it (screen pixels), whose parts its frame leaves out. */
    val above = mutableStateMapOf<Int, List<Rect>>()

    private var app: Context? = null
    private var proc: Process? = null
    private val pool = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var scope: CoroutineScope? = null
    private val winOf = HashMap<Int, DWin>()
    private val icons = HashMap<String, ImageBitmap?>()
    /** What was last asked of a window and when: the answer of the system is waited for, never fought. */
    private val askedVis = HashMap<Int, Pair<Boolean, Long>>()
    private val askedRect = HashMap<Int, Pair<Rect, Long>>()
    private val askedFront = HashMap<Int, Long>()
    private val convertAt = HashMap<Int, Long>()
    private val keepFull = HashMap<String, Long>()
    private var lastFocus = -1
    private var lastBoundsAt = 0L
    private var pushQueued = false

    fun isTask(w: DWin) = w.start.startsWith("task:")
    fun taskId(w: DWin) = w.start.removePrefix("task:").toIntOrNull() ?: -1
    fun task(w: DWin): Task? { val id = taskId(w); return tasks.firstOrNull { it.id == id } }
    fun pkgOf(w: DWin): String = task(w)?.pkg ?: pkgs[taskId(w)] ?: ""
    private val pkgs = HashMap<Int, String>()

    /** Root or Shizuku can run the window watcher (the build allows root). */
    fun canRun(): Boolean = com.umutk.pulse.BuildConfig.ROOT_ALLOWED

    fun running() = state == "on"

    // ---- start and stop ----------------------------------------------------------------------------------------------------------------------

    /** Starts the watcher and the frames for the look [lookId]; does nothing when they already run or the setting is off. */
    fun start(ctx: Context, lookId: String) {
        val c = ctx.applicationContext
        AppWinPrefs.load(c)
        main.removeCallbacks(stopper)
        look = lookId
        if (!AppWinPrefs.on || !canRun()) { stop(); return }
        if (scope != null && (state == "on" || state == "starting")) return
        app = c
        boot(c)
        if (scope == null) {
            val s = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
            scope = s
            s.launch { snapshotFlow { desired() }.collect { push() } }
            s.launch { snapshotFlow { frameKey() }.collect { AppWindowFrames.sync(c) } }
            s.launch { snapshotFlow { menusOpen() }.collect { push() } }
        }
    }

    /** Counts the starts: a watcher that comes up after a stop (or after a newer one) ends at once. */
    @Volatile private var turn = 0
    private var triedAt = 0L
    private var tries = 0
    private var listening = false

    /** The watcher is read on a thread of its own: it once sat on [pool], which sends the commands, so no window was ever moved, sent behind or closed. */
    private fun boot(c: Context) {
        val n = ++turn
        state = "starting"; triedAt = android.os.SystemClock.uptimeMillis()
        if (!listening) {
            listening = true
            // Shizuku started (or Pulse allowed in it) after the launcher: the windows come on then
            runCatching { rikka.shizuku.Shizuku.addBinderReceivedListener { main.post { retry(0) } } }
            runCatching { rikka.shizuku.Shizuku.addRequestPermissionResultListener { _, _ -> main.post { retry(0) } } }
        }
        Thread({ launchServer(c, n) }, "appwin").apply { isDaemon = true }.start()
    }

    /** Tries again after "no root, no Shizuku" or a watcher that ended, when the last try is at least [after] ms old. */
    fun retry(after: Long) {
        val c = app ?: return
        if (scope == null || !AppWinPrefs.on || (state != "failed" && state != "no-power")) return
        if (android.os.SystemClock.uptimeMillis() - triedAt >= after) boot(c)
    }

    private val stopper = Runnable { stop() }

    /** The launcher's desktop left (a turn of the screen, another look): stops a moment later unless it comes straight back. */
    fun release() { main.removeCallbacks(stopper); main.postDelayed(stopper, 2500) }

    /** The window's app goes back to full screen, out of the desktop's windows (the taskbar button's long press). */
    fun fullScreen(w: DWin) {
        val id = taskId(w)
        keepFullScreen(pkgOf(w))
        winOf.remove(id)
        DesktopWindows.list.remove(w)
        send("W $id 1")
        send("F $id")
    }

    /** Stops the watcher, takes the frames away and forgets the windows (the apps stay open, in Android's own windows). */
    fun stop() {
        val p = proc; proc = null
        turn++
        if (p != null) pool.execute { runCatching { p.outputStream.apply { write("Q\n".toByteArray()); flush() } }; runCatching { p.destroy() } }
        scope?.cancel(); scope = null
        app?.let { AppWindowFrames.clear(it) }
        winOf.values.forEach { DesktopWindows.list.remove(it) }
        winOf.clear(); tasks = emptyList(); above.clear()
        state = "off"; tries = 0
    }

    private fun launchServer(c: Context, n: Int) {
        // what the watcher says counts only while it is the current one
        fun tell(f: () -> Unit) { main.post { if (n == turn) f() } }
        val wantRoot = AppWinPrefs.engine != "shizuku"
        val wantShizuku = AppWinPrefs.engine != "root"
        val root = wantRoot && runCatching { Shell.needRoot() }.getOrDefault(false)
        if (!root && wantShizuku) Shell.linkShizuku(c)
        val shizuku = !root && wantShizuku && Shell.shizukuOk()
        if (!root && !shizuku) { tell { state = "no-power"; note = tr("Needs root or Shizuku", "Root ya da Shizuku gerek") }; return }
        val apk = c.applicationInfo.sourceDir
        val p = runCatching {
            if (root) ProcessBuilder(com.umutk.pulse.Shell.su).redirectErrorStream(true).start()
            else rikka.shizuku.Shizuku.newProcess(arrayOf("sh"), null, null)
        }.getOrNull()
        if (p == null) { tell { state = "failed"; note = tr("Could not start the window watcher", "Pencere izleyici başlatılamadı") }; return }
        if (!root) Thread { runCatching { val b = ByteArray(512); val i = p.errorStream; while (i.read(b) >= 0) { } } }.apply { isDaemon = true }.start()
        val pkg = c.packageName
        // Android's freeform windows on (every app may be a window), and the right to draw the frames over the apps
        val setup = "settings put global enable_freeform_support 1; settings put global force_resizable_activities 1; " +
            "settings put global enable_non_resizable_multi_window 1; appops set $pkg SYSTEM_ALERT_WINDOW allow; " +
            "CLASSPATH='$apk' exec app_process /system/bin com.umutk.pulse.extras.launcher.AppWinServer\n"
        runCatching { p.outputStream.apply { write(setup.toByteArray()); flush() } }
        synchronized(this) { if (n == turn) proc = p }
        if (proc !== p) { runCatching { p.destroy() }; return }
        val began = System.currentTimeMillis()
        val r = p.inputStream.bufferedReader()
        val buf = ArrayList<Task>()
        while (true) {
            val line = runCatching { r.readLine() }.getOrNull() ?: break
            when {
                line.startsWith("T ") -> parse(line)?.let { buf += it }
                line == "E" -> { val snap = buf.toList(); buf.clear(); tell { if (state != "on") { state = "on"; note = if (root) "root" else "Shizuku" }; apply(snap) } }
                line.startsWith("L ") -> { val t = line.substring(2); tell { note = t } }
            }
        }
        tell {
            proc = null; state = "failed"; note = tr("The window watcher stopped", "Pencere izleyici durdu")
            // ended by the phone or by Shizuku: started again a few times, each a little later
            if (System.currentTimeMillis() - began > 60_000) tries = 0
            if (tries < 5) { tries++; main.postDelayed({ retry(0) }, 2000L * tries) }
        }
    }

    private fun parse(line: String): Task? {
        val f = line.substring(2).split('\t')
        if (f.size < 10) return null
        val n = { i: Int -> f[i].toIntOrNull() ?: 0 }
        return Task(n(0), f[1], n(2), Rect(n(3), n(4), n(5), n(6)), f[7] == "1", f[8] == "1", n(9), f.getOrElse(10) { "" }, f.getOrElse(11) { "" }, f.getOrElse(12) { "0" } == "1")
    }

    private fun send(cmd: String) {
        val p = proc ?: return
        pool.execute { runCatching { p.outputStream.apply { write((cmd + "\n").toByteArray()); flush() } } }
    }

    // ---- what the launcher wants ---------------------------------------------------------------------------------------------------------------

    private fun menusOpen(): Boolean = with(LauncherSession) {
        startOpen || winXOpen || runOpen || w11SearchOpen || quickOpen || taskViewOpen || altTabIdx >= 0 || clipOpen || keysOpen || clockOpen || trayOpen || searchOpen || newsOpen || feedOpen
    }

    /** Pulse's own window [p] stands over the app window [w] (a Pulse window can only be in front of an app by sending the app behind the launcher). */
    private fun coveredByPulse(w: DWin): Boolean = DesktopWindows.list.any { p ->
        !isTask(p) && !p.min && LinuxDesk.shows(p, look) && p.z > w.z && (p.max || w.max || p.wDp <= 0f ||
            (p.x < w.x + w.wDp && w.x < p.x + p.wDp && p.y < w.y + w.hDp && w.y < p.y + (if (p.hDp > 0f) p.hDp else 10000f)))
    }

    fun wantShown(w: DWin): Boolean = !w.min && LinuxDesk.shows(w, look) && !menusOpen() && !coveredByPulse(w)

    /** Where the window [w] should be on the screen, in pixels. */
    fun rectOf(w: DWin): Rect {
        val a = area
        if (w.max || a.isEmpty) return Rect(a)
        val d = density
        val minW = (200 * d).toInt(); val minH = (160 * d).toInt()
        val l = a.left + (w.x * d).toInt()
        val t = (a.top + (w.y * d).toInt()).coerceIn(a.top, maxOf(a.top, a.bottom - (40 * d).toInt()))
        val wd = (w.wDp * d).toInt().coerceIn(minW, maxOf(minW, a.width()))
        val ht = (w.hDp * d).toInt().coerceIn(minH, maxOf(minH, a.bottom - t))
        return Rect(l, t, l + wd, t + ht)
    }

    private data class Want(val id: Int, val shown: Boolean, val rect: Rect, val z: Int, val gone: Boolean)

    private fun desired(): List<Any> {
        val list = DesktopWindows.list.filter { isTask(it) }.map { Want(taskId(it), wantShown(it), rectOf(it), it.z, false) }
        return list + listOf(resizing, launcherShown, area, look, LinuxDesk.ws, DesktopWindows.list.size)
    }

    /** Sends what the windows should do: shown or sent behind, their place and size, their order, closed. */
    fun push() {
        if (proc == null) return
        val now = android.os.SystemClock.uptimeMillis()
        // closed on the desktop (the cross, Task View, a taskbar menu): the app's task goes too
        val inList = DesktopWindows.list.filter { isTask(it) }.toSet()
        winOf.entries.toList().forEach { (id, w) -> if (w !in inList) { winOf.remove(id); if (tasks.any { it.id == id }) send("X $id") } }
        if (!launcherShown) return
        val byId = tasks.associateBy { it.id }
        var throttled = false
        val wins = inList.sortedBy { it.z }
        for (w in wins) {
            val id = taskId(w)
            val t = byId[id] ?: continue
            if (t.mode != 5) continue
            val want = wantShown(w)
            val asked = askedVis[id]
            val waiting = asked != null && asked.first == want && now - asked.second < 1500
            if (want != t.visible && !waiting) { send(if (want) "F $id" else "K $id"); askedVis[id] = want to now; if (want) askedFront[id] = now }
            if (want && resizing != id) {
                val r = rectOf(w)
                val ar = askedRect[id]
                if (!near(r, t.rect) && !(ar != null && near(ar.first, r) && now - ar.second < 1200)) {
                    if (now - lastBoundsAt < 30) throttled = true
                    else { send("B $id ${r.left} ${r.top} ${r.right} ${r.bottom}"); askedRect[id] = Rect(r) to now; lastBoundsAt = now }
                }
            }
        }
        // the order: the window the launcher has in front is the one the phone has in front
        val front = wins.filter { wantShown(it) }.maxByOrNull { it.z }
        if (front != null) {
            val id = taskId(front)
            val topShown = tasks.firstOrNull { it.visible && it.mode == 5 && it.type == 1 }
            val af = askedFront[id]
            if (topShown != null && topShown.id != id && byId[id]?.visible == true && !(af != null && now - af < 1200)) { send("F $id"); askedFront[id] = now }
        }
        if (throttled && !pushQueued) { pushQueued = true; main.postDelayed({ pushQueued = false; push() }, 34) }
    }

    private fun near(a: Rect, b: Rect) = kotlin.math.abs(a.left - b.left) <= 2 && kotlin.math.abs(a.top - b.top) <= 2 && kotlin.math.abs(a.right - b.right) <= 2 && kotlin.math.abs(a.bottom - b.bottom) <= 2

    // ---- what the phone did --------------------------------------------------------------------------------------------------------------------

    private val SKIP_PKGS = setOf("com.android.systemui", "com.samsung.android.incallui", "com.android.incallui", "com.android.server.telecom",
        "com.samsung.android.app.aodservice", "com.android.permissioncontroller", "com.google.android.permissioncontroller")

    private fun capturable(t: Task, c: Context): Boolean {
        if (t.type != 1 || t.clear || t.pkg.isEmpty() || t.pkg in SKIP_PKGS) return false
        if (t.cls.contains("InCall", true) || t.cls.contains("Keyguard", true) || t.cls.endsWith("FallbackHome")) return false
        // Pulse's own see-through screens (Circle to Search, the app lock) stay as they are
        if (t.pkg == c.packageName && (t.cls.contains("Overlay") || t.cls.contains("Lock") || t.cls.contains("Gate") || t.cls.contains("ExtraTool") || t.cls.contains("Launcher"))) return false
        val kf = keepFull[t.pkg]
        if (kf != null && android.os.SystemClock.uptimeMillis() - kf < 5000) return false
        return true
    }

    /** An app opened full screen on purpose (the taskbar's "open as an app of its own"): left full screen for a moment. */
    fun keepFullScreen(pkg: String) { keepFull[pkg] = android.os.SystemClock.uptimeMillis() }

    private fun apply(list: List<Task>) {
        val c = app ?: return
        tasks = list
        val now = android.os.SystemClock.uptimeMillis()
        val seen = HashSet<Int>()
        // full-screen apps over the desktop become windows
        if (AppWinPrefs.capture && !area.isEmpty && look in WINDOWED_LOOKS) for (t in list) {
            if (t.mode == 1 && t.visible && capturable(t, c)) {
                val at = convertAt[t.id]
                if (at == null || now - at > 3000) { val r = nextRect(); send("WB ${t.id} 5 ${r.left} ${r.top} ${r.right} ${r.bottom}"); convertAt[t.id] = now }
            }
        }
        for (t in list) {
            if (t.mode != 5 || t.type != 1 || t.pkg.isEmpty()) continue
            seen += t.id
            pkgs[t.id] = t.pkg
            val w = winOf[t.id] ?: adopt(c, t)
            val av = askedVis[t.id]
            val asking = av != null && now - av.second < 1500
            // geometry the phone changed (its own bar, a clamp at the screen's edge): the window follows it
            val ar = askedRect[t.id]
            if (!w.max && resizing != t.id && !(ar != null && now - ar.second < 1200) && !t.rect.isEmpty && !near(t.rect, rectOf(w)) && t.visible) {
                val d = density
                w.x = (t.rect.left - area.left) / d; w.y = (t.rect.top - area.top) / d; w.wDp = t.rect.width() / d; w.hDp = t.rect.height() / d
            }
            // gone from the screen without being asked (the home key, an app over the desktop): it waits on the taskbar
            if (!t.visible && !asking && wantShown(w) && launcherShown) w.min = true
            if (t.visible && w.min && !asking) { w.min = false; DesktopWindows.front(w) }
        }
        // the app the person touched last comes to the front of the launcher's windows too
        val foc = list.firstOrNull { it.focused && it.mode == 5 }?.id ?: list.firstOrNull { it.visible && it.mode == 5 && it.type == 1 }?.id ?: -1
        if (foc != lastFocus) {
            lastFocus = foc
            val af = askedFront[foc]
            winOf[foc]?.let { w -> if (!(af != null && now - af < 1200)) { askedFront[foc] = now; w.min = false; DesktopWindows.front(w) } }
        }
        // windows whose task is gone (or left the windows for good) leave the desktop
        winOf.entries.toList().forEach { (id, w) ->
            if (id in seen) return@forEach
            val stillThere = list.firstOrNull { it.id == id }
            val converting = convertAt[id]?.let { now - it < 3000 } == true
            if (stillThere == null || (!converting && stillThere.mode != 5)) { winOf.remove(id); DesktopWindows.list.remove(w) }
        }
        convertAt.keys.retainAll(list.map { it.id }.toSet())
        push()
    }

    private fun adopt(c: Context, t: Task): DWin {
        val label = runCatching { c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(t.pkg, 0)).toString() }.getOrNull() ?: t.label.ifBlank { t.pkg }
        val d = density
        val w = DWin(-t.id.toLong(), label, "task:${t.id}", (t.rect.left - area.left) / d, (t.rect.top - area.top) / d, 0)
        w.wDp = t.rect.width() / d; w.hDp = t.rect.height() / d
        winOf[t.id] = w
        DesktopWindows.list.add(w)
        DesktopWindows.front(w)
        return w
    }

    /** Where a new window goes: a cascade inside the desktop's area, nine tenths wide on a phone held upright. */
    fun nextRect(): Rect {
        val a = if (area.isEmpty) Rect(0, 0, 1080, 2000) else area
        val d = density
        val land = a.width() > a.height()
        val w = (a.width() * (if (land) .62f else .92f)).toInt()
        val h = (a.height() * (if (land) .78f else .62f)).toInt()
        val n = winOf.size % 6
        val step = (26 * d).toInt()
        val l = (a.left + (a.width() - w) / 2 + (n - 2) * step).coerceIn(a.left, a.right - w)
        val t = (a.top + (16 * d).toInt() + n * step).coerceIn(a.top, a.bottom - h)
        return Rect(l, t, l + w, t + h)
    }

    /** The picture of the app of a window. */
    fun icon(c: Context, pkg: String): ImageBitmap? = icons.getOrPut(pkg) {
        runCatching {
            val dr = c.packageManager.getApplicationIcon(pkg)
            val b = android.graphics.Bitmap.createBitmap(96, 96, android.graphics.Bitmap.Config.ARGB_8888)
            val cv = android.graphics.Canvas(b); dr.setBounds(0, 0, 96, 96); dr.draw(cv)
            b.asImageBitmap()
        }.getOrNull()
    }

    /** What decides which frames are on the screen and where. */
    private fun frameKey(): List<Any> = framesNow().map { listOf(it.first.id, it.second) } + listOf(LauncherPrefs.look, AppWinPrefs.cover())

    /** The app windows that get a frame now, bottom first, each with its rectangle on the screen. */
    fun framesNow(): List<Pair<DWin, Rect>> {
        val byId = tasks.associateBy { it.id }
        return DesktopWindows.list.filter { isTask(it) && byId[taskId(it)]?.let { t -> t.mode == 5 && t.visible } == true && !it.min && LinuxDesk.shows(it, look) }
            .sortedBy { it.z }.map { it to rectOf(it) }
    }

    /** Opens an app of the phone as a window of the desktop (Android's freeform window at the next place of the cascade). */
    fun launch(ctx: Context, intent: android.content.Intent): Boolean {
        if (android.os.Build.VERSION.SDK_INT < 24) return false
        val r = nextRect()
        val o = android.app.ActivityOptions.makeBasic().setLaunchBounds(r)
        runCatching { android.app.ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType).invoke(o, 5) }
        return runCatching { ctx.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK), o.toBundle()); true }.getOrDefault(false)
    }

    /** One line for the settings page. */
    fun stateText(): String = when (state) {
        "on" -> tr("On", "Açık") + " (" + note + ")"
        "starting" -> tr("Starting…", "Başlıyor…")
        "no-power" -> tr("Needs root or Shizuku", "Root ya da Shizuku gerek")
        "failed" -> tr("Stopped", "Durdu") + (if (note.isNotBlank()) ": $note" else "")
        else -> tr("Off", "Kapalı")
    }

    @Suppress("unused") private val keep: Job? = null
}

/**
 * Put in the launcher's window layer: tells [AppWindows] where the desktop's area is on the screen and whether the launcher is showing, and runs
 * the phone's apps as the look's windows while the layer is there (Windows and Linux looks).
 */
@androidx.compose.runtime.Composable
fun AppWindowsHost(lookId: String) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val view = androidx.compose.ui.platform.LocalView.current
    val dens = androidx.compose.ui.platform.LocalDensity.current.density
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val on = AppWinPrefs.on && lookId in WINDOWED_LOOKS
    androidx.compose.runtime.LaunchedEffect(Unit) { AppWinPrefs.load(ctx) }
    androidx.compose.runtime.DisposableEffect(on, lookId) {
        if (on) AppWindows.start(ctx, lookId) else AppWindows.stop()
        onDispose { if (on) AppWindows.release() }
    }
    androidx.compose.runtime.DisposableEffect(owner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            when (e) {
                androidx.lifecycle.Lifecycle.Event.ON_START -> { AppWindows.launcherShown = true; AppWindows.retry(30_000) }
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> AppWindows.launcherShown = false
                else -> {}
            }
        }
        owner.lifecycle.addObserver(obs)
        AppWindows.launcherShown = owner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.fillMaxSize().onGloballyPositioned { lc ->
        val at = IntArray(2); view.getLocationOnScreen(at)
        val p = lc.positionInWindow(); val vw = IntArray(2); view.getLocationInWindow(vw)
        val l = at[0] - vw[0] + p.x.toInt(); val t = at[1] - vw[1] + p.y.toInt()
        val r = Rect(l, t, l + lc.size.width, t + lc.size.height)
        AppWindows.density = dens
        if (r != AppWindows.area) AppWindows.area = r
    })
}
