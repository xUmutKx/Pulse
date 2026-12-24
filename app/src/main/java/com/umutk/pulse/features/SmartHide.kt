package com.umutk.pulse.features

import android.content.Context
import com.umutk.pulse.Shell
import org.json.JSONArray
import org.json.JSONObject

/**
 * What is left of the old "Smart hide" (it was in the Root manager, which is gone): apps it had hidden are brought back once, by themselves,
 * so that no app stays hidden without a page to show it again. It hides nothing.
 */
object SmartHide {
    private const val TEMPLATE = "Pulse"
    private var rootMode = 0
    private fun root(cmd: String) = Shell.runRoot(cmd, rootMode)
    private fun JSONArray?.strs(): MutableSet<String> = if (this == null) mutableSetOf() else (0 until length()).map { getString(it) }.toMutableSet()

    /**
     * Writes [text] into [path] in place through su's stdin. Two things matter so HMA picks it up without a reboot:
     *  - the inode is kept (cat truncates and rewrites, no rename), so HMA's FileObserver on the path stays alive and fires;
     *  - the owner, mode and SELinux label are set back to the data dir's, because HMA's service reads config.json as the
     *    system user (uid 1000) in system_server. A plain root write can leave it root-owned or mislabelled, and then the
     *    service silently cannot read it and keeps the old (hidden) config until a reboot. The chmod/chcon also fire ATTRIB,
     *    HMA's second reload trigger.
     */
    private fun rootWrite(path: String, text: String): Boolean = try {
        val dir = path.substringBeforeLast('/')
        val d = "'$dir'"; val f = "'$path'"
        val script = "cat > $f && " +
            "OWN=\$(stat -c '%u:%g' $d 2>/dev/null); [ -n \"\$OWN\" ] && chown \"\$OWN\" $f 2>/dev/null; " +
            "chmod 660 $f 2>/dev/null; " +
            "CTX=\$(stat -c '%C' $d 2>/dev/null); case \"\$CTX\" in ?*[!?]*) chcon \"\$CTX\" $f 2>/dev/null;; esac; " +
            "restorecon $f 2>/dev/null; echo __OK"
        val p = ProcessBuilder(Shell.rootArgs(script, rootMode)).redirectErrorStream(true).start()
        p.outputStream.use { it.write(text.toByteArray()) }
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor()
        out.contains("__OK")
    } catch (_: Throwable) { false }

    /** The folder of HMA-OSS's own settings, or empty. */
    private fun findHma(): String {
        if (Shell.root != true) return ""
        for (m in 0..3) {
            rootMode = m
            val r = root("ls -d /data/misc/hide_my_applist_* /data/system/hide_my_applist_* 2>/dev/null").lines().map { it.trim() }.firstOrNull { it.startsWith("/data/") }
            if (r != null) return r
        }
        rootMode = 0
        return ""
    }

    /** Shows every app that was hidden and takes Pulse's entries out of HMA-OSS's settings; without root or Shizuku it is tried again at the next start. */
    fun undo(c: Context) {
        val prefs = c.getSharedPreferences("smart_hide", Context.MODE_PRIVATE)
        val apps = runCatching { JSONObject(prefs.getString("state", "{}")!!).optJSONObject("apps") }.getOrNull()?.keys()?.asSequence()?.toList().orEmpty()
        if (apps.isEmpty()) return
        if (Shell.root == null) Shell.detectRoot()
        Shell.refreshShizuku()
        val rooted = Shell.root == true
        if (!rooted && !Shell.shizukuOk()) return
        val dir = findHma()
        var done = true
        if (dir.isNotEmpty()) {
            val cfg = runCatching { JSONObject(root("cat '$dir/config.json' 2>/dev/null").trim()) }.getOrNull()
            if (cfg != null) { stripPulse(cfg); done = rootWrite("$dir/config.json", cfg.toString()) }
        }
        val list = "pm list users 2>/dev/null"
        val users = Regex("""UserInfo\{(\d+):""").findAll(if (rooted) root(list) else Shell.run(list)).map { it.groupValues[1].toInt() }.toList().ifEmpty { listOf(0) }
        for (p in apps) for (u in users) if (rooted) root("pm unhide --user $u $p; pm unsuspend --user $u $p") else Shell.run("pm unsuspend --user $u $p")
        if (done) prefs.edit().remove("state").apply()
    }

    /** Removes everything Pulse adds from an HMA config object, leaving the user's own entries untouched. */
    private fun stripPulse(cfg: JSONObject) {
        cfg.optJSONObject("templates")?.remove(TEMPLATE)
        val sett = cfg.optJSONObject("settingsTemplates")
        sett?.keys()?.asSequence()?.toList()?.forEach { if (it.startsWith("Pulse-id-")) sett.remove(it) }
        cfg.optJSONObject("scope")?.let { scope ->
            scope.keys().asSequence().toList().forEach { p ->
                val a = scope.getJSONObject(p)
                a.optJSONArray("applyTemplates")?.let { arr -> a.put("applyTemplates", JSONArray(arr.strs().apply { remove(TEMPLATE) }.sorted())) }
                a.optJSONArray("applySettingTemplates")?.let { arr -> a.put("applySettingTemplates", JSONArray(arr.strs().filterNot { it.startsWith("Pulse-id-") }.sorted())) }
            }
        }
        cfg.optJSONObject("defaultConfig")?.optJSONArray("applyTemplates")?.let { arr ->
            cfg.getJSONObject("defaultConfig").put("applyTemplates", JSONArray(arr.strs().apply { remove(TEMPLATE) }.sorted()))
        }
    }
}
