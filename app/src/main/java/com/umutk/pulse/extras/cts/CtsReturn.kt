package com.umutk.pulse.extras.cts

import android.accessibilityservice.AccessibilityService
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.Process
import com.umutk.pulse.Shell

/**
 * Going back to an app of another user of the phone (Secure Folder, a work profile, a doubled app) when the search closes. An app can only start its own user's copy
 * by name, so for those the very task is brought back: through the shell (Shizuku / root) when it is there, else by the phone's own switch to the last app.
 */
internal object CtsReturn {
    private class Task(val user: Int, val component: String)
    @Volatile private var pkg: String? = null
    @Volatile private var foreign = false
    @Volatile private var task: Task? = null
    private val me = Process.myUid() / 100_000

    fun other(p: String) = foreign && p == pkg

    private fun shell() = com.umutk.pulse.BuildConfig.ROOT_ALLOWED && runCatching { Shell.root == true || Shell.shizukuOk() }.getOrDefault(false)

    /** At the opening of the search, beside it: whose copy of [p] is in front. */
    fun look(c: Context, p: String?) {
        pkg = p; foreign = false; task = null
        if (p == null) return
        val now = System.currentTimeMillis()
        Thread {
            val t = if (shell()) runCatching { tasks(Shell.run("am stack list")).firstOrNull { it.component.substringBefore('/') == p } }.getOrNull() else null
            val away = if (t != null) t.user != me else runCatching { !mine(c, p, now) }.getOrDefault(false)
            if (pkg == p) { task = t; foreign = away }
        }.start()
    }

    /** "taskId=12: com.x/com.x.Main bounds=[..] userId=150 visible=true ..", the front one first. */
    private fun tasks(s: String): List<Task> = Regex("""taskId=\d+:\s+(\S+/\S+).*?userId=(\d+)""").findAll(s).map { Task(it.groupValues[2].toInt(), it.groupValues[1]) }.toList()

    /** Whether this user's own copy of [p] is in front, by the phone's usage record (it holds this user's apps only). True when the record cannot be read. */
    private fun mine(c: Context, p: String, at: Long): Boolean {
        if (c.packageManager.runCatching { getApplicationInfo(p, 0) }.isFailure) return false
        val m = c.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return true
        val ev = m.queryEvents(at - 24L * 3600 * 1000, at + 500) ?: return true
        val e = UsageEvents.Event(); var any = false; var front = false; var left = 0L
        while (ev.getNextEvent(e)) {
            @Suppress("DEPRECATION")
            val on = e.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            @Suppress("DEPRECATION")
            val off = e.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND
            if (!on && !off) continue
            any = true
            if (e.packageName == p) { front = on; if (off) left = e.timeStamp }
        }
        // no record at all: the access is not given. An app that has just been left was left for this search
        return !any || front || at - left < 1_500
    }

    fun back(s: AccessibilityService, overlay: android.app.Activity) {
        val main = Handler(Looper.getMainLooper())
        // the last-apps button twice is the phone's own way to the app before this one, whoever's it is
        fun last() {
            if (!s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)) { overlay.moveTaskToBack(true); return }
            main.postDelayed({ s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS) }, 380)
        }
        val t = task
        if (t == null || !t.component.matches(Regex("[A-Za-z0-9_.$/]+"))) { last(); return }
        Thread {
            // the task's first screen with the launcher's own words: the phone brings the running task forward, nothing starts anew
            val out = runCatching { Shell.run("am start --user ${t.user} -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -f 0x10010000 -n '${t.component}' 2>&1") }.getOrDefault("Error")
            if (out.isBlank() || out.contains("Error", true) || out.contains("Exception", true)) main.post { last() }
        }.start()
    }
}
