package com.umutk.pulse.extras.launcher

import android.graphics.Rect
import android.os.IBinder

/**
 * Run as root or as the shell user (Shizuku) through app_process, like the key server of the floating keyboard: it watches the phone's tasks
 * and moves them, so the apps of the phone can be windows of the launcher's desktop.
 *
 * Out (stdout), one snapshot after each change, top task first:
 *   T id \t package \t windowingMode \t left \t top \t right \t bottom \t visible(0/1) \t focused(0/1) \t activityType \t label \t top activity class \t see-through(0/1)
 *   E                      (end of a snapshot)
 *   L text                 (a note for the settings page)
 * In (stdin):
 *   B id l t r b           bounds of a window
 *   WB id mode l t r b     windowing mode and bounds at once (a full-screen app made a window)
 *   W id mode              windowing mode only
 *   F id                   to the front (also brings a minimised window back)
 *   K id                   to the back, behind the launcher (minimise)
 *   X id                   close (removes the task, as the recents' swipe does)
 *   Q                      quit
 *
 * Everything goes through hidden framework calls by reflection, each with a fallback: a window container transaction (what the system's own
 * desktop windowing uses), then the activity task manager's older calls. Nothing here may touch the app's own classes (no Context in this process).
 */
object AppWinServer {
    private lateinit var atm: Any
    private var woc: Any? = null
    private val tokens = HashMap<Int, Any>()
    private val lock = Any()
    @Volatile private var dirty = true
    private val out = java.io.PrintStream(java.io.FileOutputStream(java.io.FileDescriptor.out), false)

    @JvmStatic fun main(args: Array<String>) {
        try {
            val sm = Class.forName("android.os.ServiceManager")
            val b = sm.getMethod("getService", String::class.java).invoke(null, "activity_task") as IBinder
            atm = Class.forName("android.app.IActivityTaskManager\$Stub").getMethod("asInterface", IBinder::class.java).invoke(null, b)!!
            woc = runCatching { atm.javaClass.getMethod("getWindowOrganizerController").invoke(atm) }.getOrNull()
        } catch (t: Throwable) { say("L no task manager: $t"); return }
        say("L ready uid=${android.os.Process.myUid()} sdk=${android.os.Build.VERSION.SDK_INT} organizer=${woc != null}")
        Thread {
            val r = System.`in`.bufferedReader()
            while (true) {
                val line = runCatching { r.readLine() }.getOrNull() ?: break
                if (line.trim() == "Q") break
                runCatching { command(line.trim()) }.onFailure { say("L ${line.take(40)}: ${it.cause ?: it}") }
                dirty = true
                synchronized(wake) { wake.notifyAll() }
            }
            System.exit(0)
        }.apply { isDaemon = true }.start()
        var last = ""
        var idle = 0
        var still = 0
        // the screen's state: nobody sees a window while it is off
        val power = runCatching {
            val b = Class.forName("android.os.ServiceManager").getMethod("getService", String::class.java).invoke(null, "power") as IBinder
            Class.forName("android.os.IPowerManager\$Stub").getMethod("asInterface", IBinder::class.java).invoke(null, b)!!
        }.getOrNull()
        val lit = power?.let { pm -> runCatching { pm.javaClass.getMethod("isInteractive") }.getOrNull() }
        while (true) {
            if (lit != null && runCatching { lit.invoke(power) as Boolean }.getOrDefault(true) == false) { synchronized(wake) { wake.wait(3000) }; continue }
            val snap = runCatching { snapshot() }.getOrElse { say("L tasks: ${it.cause ?: it}"); "" }
            if (snap != last) still = 0 else still++
            if (snap != last || idle > 40) { synchronized(out) { out.print(snap); out.print("E\n"); out.flush() }; last = snap; idle = 0 } else idle++
            // quicker right after a command, slower while nothing moves: this loop ran all day and took most of a core
            val wait = if (dirty) 60L else if (still < 20) 220L else if (still < 120) 500L else 1000L
            if (dirty) still = 0
            dirty = false
            synchronized(wake) { if (!dirty) wake.wait(wait) }
        }
    }

    private val wake = Object()

    private fun say(s: String) = synchronized(out) { out.print(s.replace('\n', ' ') + "\n"); out.flush() }

    private fun field(o: Any, name: String): Any? = runCatching { o.javaClass.getField(name).get(o) }.getOrNull()

    private var getTasks: java.lang.reflect.Method? = null

    private fun tasks(): List<Any> {
        val m = getTasks ?: atm.javaClass.methods.filter { it.name == "getTasks" }.maxByOrNull { it.parameterTypes.size }?.also { getTasks = it } ?: return emptyList()
        val a: List<Any?> = m.parameterTypes.mapIndexed { i, t -> when {
            i == 0 -> 64
            t == Boolean::class.javaPrimitiveType -> false
            t == Int::class.javaPrimitiveType -> -1 // every display
            else -> null
        } }
        @Suppress("UNCHECKED_CAST")
        return (m.invoke(atm, *a.toTypedArray<Any?>()) as? List<Any>) ?: emptyList()
    }

    private fun snapshot(): String {
        val sb = StringBuilder()
        val list = tasks()
        synchronized(lock) {
            tokens.clear()
            for (t in list) {
                val id = field(t, "taskId") as? Int ?: continue
                field(t, "token")?.let { tokens[id] = it }
                val disp = field(t, "displayId") as? Int ?: 0
                if (disp != 0) continue
                val cfg = field(t, "configuration")
                val wc = cfg?.let { field(it, "windowConfiguration") }
                val mode = wc?.let { runCatching { it.javaClass.getMethod("getWindowingMode").invoke(it) as Int }.getOrNull() } ?: 0
                val type = (field(t, "topActivityType") as? Int)?.takeIf { it != 0 } ?: wc?.let { runCatching { it.javaClass.getMethod("getActivityType").invoke(it) as Int }.getOrNull() } ?: 0
                val r = wc?.let { runCatching { it.javaClass.getMethod("getBounds").invoke(it) as Rect }.getOrNull() } ?: Rect()
                val comp = (field(t, "topActivity") ?: field(t, "baseActivity")) as? android.content.ComponentName
                val pkg = comp?.packageName ?: ""
                val vis = (field(t, "isVisible") as? Boolean) ?: true
                val foc = (field(t, "isFocused") as? Boolean) ?: false
                val label = runCatching { field(t, "taskDescription")?.let { it.javaClass.getMethod("getLabel").invoke(it) as? String } }.getOrNull() ?: ""
                sb.append("T ").append(id).append('\t').append(pkg).append('\t').append(mode).append('\t')
                    .append(r.left).append('\t').append(r.top).append('\t').append(r.right).append('\t').append(r.bottom).append('\t')
                    .append(if (vis) 1 else 0).append('\t').append(if (foc) 1 else 0).append('\t').append(type).append('\t')
                    .append(label.replace('\t', ' ').replace('\n', ' ')).append('\t').append(comp?.className ?: "").append('\t')
                    .append(if ((field(t, "isTopActivityTransparent") as? Boolean) == true) 1 else 0).append('\n')
            }
        }
        return sb.toString()
    }

    private fun token(id: Int): Any? = synchronized(lock) { tokens[id] }

    /** A window container transaction built by [fill] and applied; false when this phone has no way to apply one. */
    private fun transact(fill: (Any, Class<*>) -> Unit): Boolean {
        val o = woc ?: return false
        val wctC = Class.forName("android.window.WindowContainerTransaction")
        val wct = wctC.getConstructor().newInstance()
        fill(wct, wctC)
        o.javaClass.getMethod("applyTransaction", wctC).invoke(o, wct)
        return true
    }

    private fun tokC() = Class.forName("android.window.WindowContainerToken")

    private fun setBounds(id: Int, r: Rect) {
        val tok = token(id)
        val done = tok != null && runCatching { transact { w, c -> c.getMethod("setBounds", tokC(), Rect::class.java).invoke(w, tok, r) } }.getOrDefault(false)
        if (!done) atm.javaClass.getMethod("resizeTask", Int::class.javaPrimitiveType, Rect::class.java, Int::class.javaPrimitiveType).invoke(atm, id, r, 0)
    }

    private fun setMode(id: Int, mode: Int, r: Rect?) {
        val tok = token(id) ?: throw IllegalStateException("no token for $id")
        transact { w, c ->
            c.getMethod("setWindowingMode", tokC(), Int::class.javaPrimitiveType).invoke(w, tok, mode)
            if (r != null) c.getMethod("setBounds", tokC(), Rect::class.java).invoke(w, tok, r)
            if (mode == 5) runCatching { c.getMethod("reorder", tokC(), Boolean::class.javaPrimitiveType).invoke(w, tok, true) }
        }
    }

    private fun reorder(id: Int, top: Boolean): Boolean {
        val tok = token(id) ?: return false
        return runCatching { transact { w, c -> c.getMethod("reorder", tokC(), Boolean::class.javaPrimitiveType).invoke(w, tok, top) } }.getOrDefault(false)
    }

    private fun front(id: Int) {
        val ok = reorder(id, true)
        // the focus goes with it (the keyboard and the back key belong to the window in front)
        val focused = runCatching { atm.javaClass.getMethod("setFocusedTask", Int::class.javaPrimitiveType).invoke(atm, id); true }.getOrDefault(false)
        if (!ok && !focused) atm.javaClass.getMethod("startActivityFromRecents", Int::class.javaPrimitiveType, android.os.Bundle::class.java).invoke(atm, id, null)
    }

    private fun command(line: String) {
        val p = line.split(' ').filter { it.isNotEmpty() }
        if (p.isEmpty()) return
        val id = p.getOrNull(1)?.toIntOrNull() ?: return
        fun rect(from: Int) = Rect(p[from].toInt(), p[from + 1].toInt(), p[from + 2].toInt(), p[from + 3].toInt())
        when (p[0]) {
            "B" -> setBounds(id, rect(2))
            "WB" -> setMode(id, p[2].toInt(), rect(3))
            "W" -> setMode(id, p[2].toInt(), null)
            "F" -> front(id)
            "K" -> if (!reorder(id, false)) say("L cannot send $id back")
            "X" -> atm.javaClass.getMethod("removeTask", Int::class.javaPrimitiveType).invoke(atm, id)
        }
    }
}
