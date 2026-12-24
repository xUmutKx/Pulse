package com.umutk.pulse.features

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.umutk.pulse.Shell
import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONObject

/**
 * Smart hide: one tap hides an app, no templates or presets to set up.
 *
 * The best way that works on this phone is picked by itself:
 *  - HMA-OSS (github.com/frknkrc44/HMA-OSS, AGPL-3.0) installed: its config.json in /data/misc/hide_my_applist_* is edited with root.
 *    Pulse keeps one blacklist template ("Pulse") with the hidden apps and puts it on every user app of every user (Secure Folder too),
 *    and on HMA's default config so new apps get it. HMA's service watches that file and applies it live. The app still opens normally,
 *    other apps just cannot see it in their app lists. No HMA code is used here: only its config format is written.
 *  - "Full" (or no HMA): `pm hide --user N` with root, `pm suspend --user N` with Shizuku. The app leaves the launcher and every list until it is shown again.
 * Every user (owner, work profile, Samsung Secure Folder 150, dual apps 95) is covered: the app is hidden in each user it is installed in.
 */
object SmartHide {
    const val TEMPLATE = "Pulse"
    private const val PREFS = "smart_hide"

    /** Never put the Pulse template on these: they must keep seeing everything (root managers, the hiders themselves). */
    private val keepSeeing = setOf(
        "com.umutk.pulse", "org.frknkrc44.hma_oss", "com.tsng.hidemyapplist", "com.topjohnwu.magisk", "io.github.huskydg.magisk",
        "io.github.vvb2060.magisk", "me.weishu.kernelsu", "com.rifsxd.ksunext", "me.bmax.apatch", "org.lsposed.manager",
        "moe.shizuku.privileged.api", "com.android.shell", "com.android.vending", "com.google.android.gms", "com.google.android.gsf",
    )

    class App(val pkg: String, val label: String, val users: List<Int>)
    class Hidden(val pkg: String, val label: String, val users: List<Int>, val hma: Boolean, val full: Boolean, val spoofId: Boolean = false)

    val apps = mutableStateListOf<App>()
    val hidden = mutableStateListOf<Hidden>()
    var busy by mutableStateOf(false)
    var note by mutableStateOf("")
    /** The HMA-OSS data folder, "" when HMA is not there (or no root). */
    var hmaDir by mutableStateOf("")
    /** HMA's work mode from its status.json: 1 ok, 2 no hooks, 3 loading, 4 crashed, 0 unknown. */
    var hmaMode by mutableStateOf(0)
    /** user id to its name ("Secure Folder", "Owner" ...) */
    val userNames = mutableMapOf<Int, String>()
    /** The home launcher(s) and other UI that must keep seeing every app, so a hidden app stays in the app drawer and can be opened. Filled on each scan. */
    private val launcherPkgs = mutableSetOf<String>()
    var full by mutableStateOf(false)
    /** Also hide from Pulse itself, so a new Duck Detector scan (it runs as Pulse) shows whether the hiding holds. Off by default: Pulse can then still open and list hidden apps normally. */
    var testSelf by mutableStateOf(false)
    /** Installed apps that the last Duck Detector scan named. */
    val duckFound = mutableStateListOf<String>()

    /** Apps that root and hook detectors look for first. */
    val riskyApps = setOf(
        "com.topjohnwu.magisk", "io.github.huskydg.magisk", "io.github.vvb2060.magisk", "me.weishu.kernelsu", "com.rifsxd.ksunext", "me.bmax.apatch",
        "org.lsposed.manager", "org.lsposed.lspatch", "de.robv.android.xposed.installer", "org.meowcat.edxposed.manager", "com.sukisu.ultra",
        "org.frknkrc44.hma_oss", "com.tsng.hidemyapplist", "com.android.vending.billing.InAppBillingService.LUCK", "ru.zdevs.zarchiver.pro.patched",
        "com.chelpus.lackypatch", "com.dimonvideo.luckypatcher", "eu.chainfire.supersu", "com.koushikdutta.superuser", "com.kingroot.kinguser",
        "bin.mt.plus", "com.reveny.nativecheck", "io.github.vvb2060.mahoshojo", "com.byxiaorun.detector", "icu.nullptr.applistdetector",
        "com.zhenxi.hunter", "io.github.rabehx.securify", "com.studio.duckdetector", "com.eltavine.duckdetector", "luna.safe.luna", "com.junge.algorithmAide",
        "com.termux", "com.omarea.vtools", "com.fox2code.mmm", "com.dergoogler.mmrl", "com.rikka.shizuku", "dev.utils.zyg",
    )

    /** What to hide first: the detector-bait apps that are installed, and the ones Duck Detector named. */
    fun suggestions(): List<App> = apps.filter { (it.pkg in riskyApps || it.pkg in duckFound) && !isHidden(it.pkg) }

    private val pkgRx = Regex("""\b[a-zA-Z][a-zA-Z0-9_]*(?:\.[a-zA-Z0-9_]+){1,}\b""")

    /** Reads every finding of a Duck Detector scan for package names of installed apps. */
    private var duckTexts: List<String> = emptyList()

    fun takeDuck(texts: List<String>) {
        duckTexts = texts
        val installed = apps.map { it.pkg }.toSet()
        val found = texts.flatMap { t -> pkgRx.findAll(t).map { it.value }.toList() }.filter { it in installed && it != "com.umutk.pulse" }.toSet()
        duckFound.clear(); duckFound.addAll(found.sorted())
    }

    private var rootMode = 0

    private fun root(cmd: String) = Shell.runRoot(cmd, rootMode)
    /** root when there is root, else Shizuku (shell uid) */
    private fun priv(cmd: String) = if (Shell.root == true) Shell.runRoot(cmd, rootMode) else Shell.run(cmd)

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

    // ---- state kept by Pulse: what it hid and what it added to HMA, so Show puts everything back ----
    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun loadState(c: Context) = runCatching { JSONObject(prefs(c).getString("state", "{}")!!) }.getOrDefault(JSONObject())
    private fun saveState(c: Context, o: JSONObject) { prefs(c).edit().putString("state", o.toString()).apply() }
    fun loadFull(c: Context) { full = prefs(c).getBoolean("full", false); testSelf = prefs(c).getBoolean("testSelf", false) }
    fun setTestSelf(c: Context, v: Boolean) { testSelf = v; prefs(c).edit().putBoolean("testSelf", v).apply() }
    fun setFull(c: Context, v: Boolean) { full = v; prefs(c).edit().putBoolean("full", v).apply() }

    private fun refreshHidden(c: Context) {
        val st = loadState(c).optJSONObject("apps") ?: JSONObject()
        hidden.clear()
        st.keys().forEach { k ->
            val o = st.getJSONObject(k)
            hidden.add(Hidden(k, o.optString("label", k), o.optJSONArray("users").ints(), o.optBoolean("hma"), o.optBoolean("full"), o.optBoolean("spoofId")))
        }
        hidden.sortBy { it.label.lowercase() }
    }

    private fun JSONArray?.ints(): List<Int> = if (this == null) emptyList() else (0 until length()).map { getInt(it) }
    private fun JSONArray?.strs(): MutableSet<String> = if (this == null) mutableSetOf() else (0 until length()).map { getString(it) }.toMutableSet()

    /** Root, HMA, the users and their apps. Runs off the main thread. */
    fun scan(c: Context) {
        busy = true
        try {
            if (Shell.root == null) Shell.detectRoot()
            Shell.refreshShizuku()
            loadFull(c)
            refreshHidden(c)
            findHma()
            readUsers()
            readLaunchers(c)
            readApps(c)
            note = ""
        } catch (e: Throwable) { note = e.message ?: e.javaClass.simpleName } finally { busy = false }
    }

    private fun findHma() {
        hmaDir = ""; hmaMode = 0
        if (Shell.root != true) return
        // the root view that sees /data/misc (an isolated su namespace may not)
        for (m in listOf(0, 1, 2, 3)) {
            rootMode = m
            val r = root("ls -d /data/misc/hide_my_applist_* /data/system/hide_my_applist_* 2>/dev/null").lines().map { it.trim() }.firstOrNull { it.startsWith("/data/") }
            if (r != null) { hmaDir = r; break }
        }
        if (hmaDir.isEmpty()) { rootMode = 0; return }
        hmaMode = runCatching { JSONObject(root("cat '$hmaDir/status.json' 2>/dev/null")).optInt("workMode", 0) }.getOrDefault(0)
    }

    private fun readUsers() {
        userNames.clear()
        // UserInfo{0:Owner:c13} running / UserInfo{150:Secure Folder:...}
        Regex("""UserInfo\{(\d+):([^:}]*)""").findAll(priv("pm list users 2>/dev/null")).forEach { userNames[it.groupValues[1].toInt()] = it.groupValues[2] }
        if (userNames.isEmpty()) userNames[0] = "Owner"
    }

    /** The current home launcher(s) and the always-on UI, so the Pulse template is never put on them (a hidden app stays in the drawer and opens normally). */
    private fun readLaunchers(c: Context) {
        launcherPkgs.clear()
        val pm = c.packageManager
        val home = android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_HOME)
        runCatching { pm.queryIntentActivities(home, 0).forEach { it.activityInfo?.packageName?.let(launcherPkgs::add) } }
        runCatching { pm.resolveActivity(home, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName?.let(launcherPkgs::add) }
        // the system UI, settings and the active input method also keep their full view
        launcherPkgs.add("com.android.systemui")
        runCatching { android.provider.Settings.Secure.getString(c.contentResolver, android.provider.Settings.Secure.DEFAULT_INPUT_METHOD)?.substringBefore('/')?.let { if (it.isNotEmpty()) launcherPkgs.add(it) } }
        runCatching { pm.resolveActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS), 0)?.activityInfo?.packageName?.let(launcherPkgs::add) }
    }

    /** Opens a hidden app (works even when it is hidden from most apps, as long as it is not pm-hidden): root launches its main activity, else Pulse's own intent. */
    fun openApp(c: Context, pkg: String, user: Int = 0): Boolean {
        if (Shell.root == true) {
            val r = Shell.runRoot("monkey -p $pkg --user $user -c android.intent.category.LAUNCHER 1 2>&1 || am start --user $user $(cmd package resolve-activity --brief --user $user $pkg | tail -1) 2>&1", rootMode)
            if (!r.contains("Error") && !r.contains("No activities")) return true
        }
        return runCatching { c.packageManager.getLaunchIntentForPackage(pkg)?.let { c.startActivity(it.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); true } ?: false }.getOrDefault(false)
    }

    private fun readApps(c: Context) {
        val pm = c.packageManager
        val byPkg = linkedMapOf<String, MutableList<Int>>()
        for (u in userNames.keys.sorted()) {
            priv("pm list packages -3 --user $u 2>/dev/null").lines().forEach { l ->
                val p = l.trim().removePrefix("package:").trim()
                if (p.isNotEmpty() && !p.contains(' ')) byPkg.getOrPut(p) { mutableListOf() }.add(u)
            }
        }
        if (byPkg.isEmpty()) {
            // no root, no Shizuku: only the apps Pulse itself can see (owner user)
            pm.getInstalledApplications(0).filter { it.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM == 0 }.forEach { byPkg[it.packageName] = mutableListOf(0) }
        }
        byPkg.remove(c.packageName)
        val list = byPkg.map { (p, us) -> App(p, labelFor(c, p, us), us) }.sortedBy { it.label.lowercase() }
        apps.clear(); apps.addAll(list)
        if (duckTexts.isNotEmpty()) takeDuck(duckTexts)
    }

    /** The label from Pulse's own user, else from the APK of another user (Secure Folder apps are not visible to Pulse). */
    private fun labelFor(c: Context, pkg: String, users: List<Int>): String {
        val pm = c.packageManager
        runCatching { return pm.getApplicationInfo(pkg, 0).loadLabel(pm).toString() }
        val path = priv("pm path --user ${users.first()} $pkg 2>/dev/null").lines().map { it.trim().removePrefix("package:") }.firstOrNull { it.endsWith("base.apk") }
        if (path != null) runCatching {
            val info = pm.getPackageArchiveInfo(path, 0)?.applicationInfo
            if (info != null) { info.sourceDir = path; info.publicSourceDir = path; return info.loadLabel(pm).toString() }
        }
        return pkg
    }

    fun isHidden(pkg: String) = hidden.any { it.pkg == pkg }

    /** Hides [app] the smartest way available; returns a short result line. */
    fun hide(c: Context, app: App): String = hideMany(c, listOf(app))

    /** Hides [list] in one HMA write (and pm hide / suspend each when full). */
    fun hideMany(c: Context, list: List<App>, allowFull: Boolean = true): String {
        if (list.isEmpty()) return ""
        val useHma = hmaDir.isNotEmpty()
        val doFull = allowFull && (full || !useHma)
        val out = StringBuilder()
        var hmaOk = false
        if (useHma) {
            hmaOk = editHma(c) { cfg, st -> list.forEach { addToHma(c, cfg, st, it.pkg) } }
            out.append(if (hmaOk) tr("Hidden from other apps (HMA-OSS). ", "Diğer uygulamalardan gizlendi (HMA-OSS). ") else tr("HMA config could not be written. ", "HMA ayarı yazılamadı. "))
        }
        val st = loadState(c)
        val a = st.optJSONObject("apps") ?: JSONObject().also { st.put("apps", it) }
        var fullMsg = ""
        for (app in list) {
            var fullOk = false
            if (doFull) { val r = fullHide(app, true); fullOk = r.first; fullMsg = r.second }
            if (hmaOk || fullOk) a.put(app.pkg, JSONObject().put("label", app.label).put("users", JSONArray(app.users)).put("hma", hmaOk).put("full", fullOk))
        }
        saveState(c, st)
        refreshHidden(c)
        if (list.size > 1) out.append("${list.size} ")
        return (out.toString() + fullMsg).trim()
    }

    fun show(c: Context, h: Hidden): String {
        val out = StringBuilder()
        if (h.hma && hmaDir.isNotEmpty()) {
            val ok = editHma(c) { cfg, st -> removeFromHma(c, cfg, st, h.pkg) }
            out.append(if (ok) tr("Visible to other apps again. ", "Diğer uygulamalara yeniden görünür. ") else tr("HMA config could not be written. ", "HMA ayarı yazılamadı. "))
        }
        if (h.full) out.append(fullHide(App(h.pkg, h.label, h.users), false).second)
        val st = loadState(c)
        st.optJSONObject("apps")?.remove(h.pkg)
        saveState(c, st)
        refreshHidden(c)
        return out.toString().trim()
    }

    /** pm hide / unhide with root, pm suspend / unsuspend with Shizuku, in every user the app is in. */
    private fun fullHide(app: App, on: Boolean): Pair<Boolean, String> {
        val rootOk = Shell.root == true
        val shOk = Shell.shizukuOk()
        if (!rootOk && !shOk) return false to tr("Needs root or Shizuku. ", "Root veya Shizuku gerekir. ")
        var ok = false
        val fails = mutableListOf<String>()
        for (u in app.users.ifEmpty { listOf(0) }) {
            val cmd = if (rootOk) "pm ${if (on) "hide" else "unhide"} --user $u ${app.pkg}" else "pm ${if (on) "suspend" else "unsuspend"} --user $u ${app.pkg}"
            val r = if (rootOk) Shell.runRoot(cmd, rootMode) else Shell.run(cmd)
            // pm hide: "... new hidden state: true"; pm suspend: "... new suspended state: true"
            if (r.contains("state: $on")) ok = true else fails.add("${userNames[u] ?: u}: ${r.trim().lines().lastOrNull().orEmpty().take(80)}")
        }
        val what = when {
            !ok -> tr("Could not hide everywhere. ", "Tamamen gizlenemedi. ")
            rootOk && on -> tr("Removed from the launcher and all lists. ", "Başlatıcıdan ve tüm listelerden kaldırıldı. ")
            on -> tr("Suspended with Shizuku. ", "Shizuku ile askıya alındı. ")
            else -> tr("Back in the launcher. ", "Başlatıcıya geri döndü. ")
        }
        return ok to (what + if (fails.isNotEmpty()) fails.joinToString("; ") + " " else "")
    }

    // ---- HMA-OSS config.json ----

    private fun editHma(c: Context, change: (JSONObject, JSONObject) -> Unit): Boolean {
        val file = "$hmaDir/config.json"
        val raw = root("cat '$file' 2>/dev/null").trim()
        val cfg = runCatching { JSONObject(raw) }.getOrNull() ?: JSONObject().put("configVersion", 95)
        // one backup of the user's own HMA config, before Pulse touches it the first time
        root("[ -f '$file' ] && [ ! -f '$file.pulse.bak' ] && cp -p '$file' '$file.pulse.bak'")
        val st = loadState(c)
        change(cfg, st)
        val ok = rootWrite(file, cfg.toString())
        if (ok) saveState(c, st)
        return ok
    }

    private fun obj(o: JSONObject, k: String) = o.optJSONObject(k) ?: JSONObject().also { o.put(k, it) }

    private fun addToHma(c: Context, cfg: JSONObject, st: JSONObject, pkg: String) {
        val templates = obj(cfg, "templates")
        val tpl = templates.optJSONObject(TEMPLATE) ?: JSONObject().put("isWhitelist", false).put("appList", JSONArray())
        val list = tpl.optJSONArray("appList").strs().apply { add(pkg) }
        tpl.put("isWhitelist", false).put("appList", JSONArray(list.sorted()))
        templates.put(TEMPLATE, tpl)
        applyScope(c, cfg, st, list)
        // the apps that were not caught by a blacklist: a whitelist app hides everything not on its list, but its extra "opposite" list hides on top
        val scope = obj(cfg, "scope")
        val opp = obj(st, "opp")
        scope.keys().forEach { caller ->
            val a = scope.getJSONObject(caller)
            if (a.optBoolean("useWhitelist") && caller != pkg) {
                val s = a.optJSONArray("extraOppositeAppList").strs()
                if (s.add(pkg)) {
                    a.put("extraOppositeAppList", JSONArray(s.sorted()))
                    opp.put(caller, JSONArray(opp.optJSONArray(caller).strs().apply { add(pkg) }.sorted()))
                }
            }
        }
    }

    /**
     * Puts the Pulse blacklist template on the installed user apps that should NOT see the hidden ones, and takes it off everything else.
     * Never on the home launcher, the system UI, the input method, Settings, [keepSeeing], or a hidden app itself, so a hidden app stays in
     * the app drawer and opens normally. Pulse only when the Duck test switch is on. No defaultConfig is used: the template is set explicitly
     * per app, so an unlisted app (the launcher included) is never silently made to hide the target. New installs are covered by "Cover new apps".
     */
    private fun applyScope(c: Context, cfg: JSONObject, st: JSONObject, hiddenSet: Set<String>) {
        val scope = obj(cfg, "scope")
        val created = st.optJSONArray("created").strs()
        val safe = keepSeeing + launcherPkgs + hiddenSet + (if (testSelf) emptySet() else setOf(c.packageName))
        val targets = apps.map { it.pkg }.toSet() - safe
        for (p in targets) {
            val a = scope.optJSONObject(p) ?: JSONObject().also { scope.put(p, it); created.add(p) }
            if (a.optBoolean("useWhitelist")) continue
            val t = a.optJSONArray("applyTemplates").strs()
            if (t.add(TEMPLATE)) a.put("applyTemplates", JSONArray(t.sorted()))
        }
        // everything that must keep its full view loses the template (launcher, UI, hidden apps, and Pulse when not testing)
        for (p in safe) scope.optJSONObject(p)?.let { a ->
            val t = a.optJSONArray("applyTemplates").strs()
            if (t.remove(TEMPLATE)) a.put("applyTemplates", JSONArray(t.sorted()))
        }
        st.put("created", JSONArray(created.sorted()))
        // never leave a defaultConfig that Pulse made in an older version (it hid the target from every unlisted app, launcher included)
        if (st.optBoolean("defaultByPulse")) { cfg.put("defaultConfig", JSONObject.NULL); st.remove("defaultByPulse") }
        else cfg.optJSONObject("defaultConfig")?.let { d ->
            val t = d.optJSONArray("applyTemplates").strs()
            if (t.remove(TEMPLATE)) d.put("applyTemplates", JSONArray(t.sorted()))
        }
    }

    private fun removeFromHma(c: Context, cfg: JSONObject, st: JSONObject, pkg: String) {
        val templates = obj(cfg, "templates")
        val tpl = templates.optJSONObject(TEMPLATE)
        val list = tpl?.optJSONArray("appList").strs().apply { remove(pkg) }
        val scope = obj(cfg, "scope")
        // take back what Pulse added to whitelist apps for this one
        val opp = obj(st, "opp")
        opp.keys().asSequence().toList().forEach { caller ->
            val mine = opp.optJSONArray(caller).strs()
            if (mine.remove(pkg)) {
                scope.optJSONObject(caller)?.let { a -> a.put("extraOppositeAppList", JSONArray(a.optJSONArray("extraOppositeAppList").strs().apply { remove(pkg) }.sorted())) }
                if (mine.isEmpty()) opp.remove(caller) else opp.put(caller, JSONArray(mine.sorted()))
            }
        }
        if (list.isNotEmpty()) {
            tpl!!.put("appList", JSONArray(list.sorted()))
            applyScope(c, cfg, st, list)
            return
        }
        // nothing hidden any more: Pulse leaves HMA as it found it
        templates.remove(TEMPLATE)
        val created = st.optJSONArray("created").strs()
        scope.keys().asSequence().toList().forEach { p ->
            val a = scope.getJSONObject(p)
            val t = a.optJSONArray("applyTemplates").strs()
            if (t.remove(TEMPLATE)) a.put("applyTemplates", JSONArray(t.sorted()))
            if (p in created && t.isEmpty() && a.optJSONArray("applyPresets").strs().isEmpty() && a.optJSONArray("extraAppList").strs().isEmpty() && a.optJSONArray("applySettingTemplates").strs().isEmpty()) scope.remove(p)
        }
        st.remove("created")
        if (st.optBoolean("defaultByPulse")) { cfg.put("defaultConfig", JSONObject.NULL); st.remove("defaultByPulse") }
        else cfg.optJSONObject("defaultConfig")?.let { d ->
            val t = d.optJSONArray("applyTemplates").strs()
            if (t.remove(TEMPLATE)) d.put("applyTemplates", JSONArray(t.sorted()))
        }
    }

    /** Re-applies the Pulse template to every installed user app that should hide the current hidden set (covers apps installed since the last hide). */
    fun refreshHma(c: Context): Boolean {
        if (hmaDir.isEmpty()) return false
        val list = hidden.filter { it.hma }.map { it.pkg }.toSet()
        if (list.isEmpty()) return true
        return editHma(c) { cfg, st -> applyScope(c, cfg, st, list) }
    }

    // ---- per-app device identifier (Android ID) ----

    /** A stable-looking 16 hex digits for [pkg], so the app sees the same spoofed id every time until it is turned off. */
    private fun fakeAndroidId(pkg: String): String {
        var h = 0x811c9dc5.toInt()
        for (ch in (pkg + "pulse").toCharArray()) { h = h xor ch.code; h *= 0x01000193 }
        return String.format("%08x%08x", h, h * 0x2545F49 + 0x9E3779B1.toInt())
    }

    fun spoofsId(pkg: String) = hidden.any { it.pkg == pkg && it.spoofId }

    /**
     * Turns per-app Android ID spoofing on/off for a hidden app, using HMA-OSS's own settings replacement (ContentProviderHook): the app
     * reads a different `android_id` from Settings.Secure, so an app-specific device identifier no longer follows them. One settings template
     * per app ("Pulse-id-<pkg>"), applied only to that app's scope. IMEI / serial are not spoofable this way; only the Settings.Secure id.
     */
    fun setSpoofId(c: Context, pkg: String, on: Boolean): String {
        if (hmaDir.isEmpty()) return tr("Needs HMA-OSS.", "HMA-OSS gerekir.")
        val name = "Pulse-id-$pkg"
        val ok = editHma(c) { cfg, _ ->
            val sett = obj(cfg, "settingsTemplates")
            val scope = obj(cfg, "scope")
            val a = scope.optJSONObject(pkg) ?: JSONObject().also { scope.put(pkg, it) }
            val applied = a.optJSONArray("applySettingTemplates").strs()
            if (on) {
                sett.put(name, JSONObject().put("settingsList", JSONArray().put(
                    JSONObject().put("name", "android_id").put("value", fakeAndroidId(pkg)).put("database", "secure").put("connectToHook", false))))
                if (applied.add(name)) a.put("applySettingTemplates", JSONArray(applied.sorted()))
            } else {
                sett.remove(name)
                if (applied.remove(name)) a.put("applySettingTemplates", JSONArray(applied.sorted()))
            }
        }
        if (ok) {
            val st = loadState(c); st.optJSONObject("apps")?.optJSONObject(pkg)?.put("spoofId", on); saveState(c, st); refreshHidden(c)
        }
        return if (ok) (if (on) tr("This app now reads a different device ID.", "Bu uygulama artık farklı bir cihaz kimliği görüyor.") else tr("Device ID back to normal.", "Cihaz kimliği normale döndü."))
        else tr("HMA config could not be written.", "HMA ayarı yazılamadı.")
    }

    // ---- emergency recovery ----

    /**
     * Brings every app Pulse hid back into view, without a reboot where possible.
     * 1) If a backup of the user's own HMA config from before Pulse first touched it exists, it is restored whole; otherwise every Pulse
     *    entry (the template, the per-app scope and settings templates Pulse added, any Pulse defaultConfig) is stripped.
     * 2) pm-hidden / suspended apps are unhidden / unsuspended in every user.
     * 3) Pulse's own record is cleared.
     * The write fixes the config's owner, mode and SELinux label so HMA can read it again (a past root write may have left it unreadable,
     * which is why hidden apps did not come back). [reboot] then restarts the framework so the change is certain to take effect.
     */
    fun recoverAll(c: Context, reboot: Boolean): String {
        busy = true
        val out = StringBuilder()
        try {
            if (Shell.root == null) Shell.detectRoot()
            Shell.refreshShizuku()
            readUsers()
            if (hmaDir.isEmpty()) findHma()
            // 1) HMA config back to the user's own, or stripped of everything Pulse added
            if (hmaDir.isNotEmpty()) {
                val file = "$hmaDir/config.json"
                val bak = root("[ -f '$file.pulse.bak' ] && echo yes").contains("yes")
                if (bak) {
                    val raw = root("cat '$file.pulse.bak' 2>/dev/null")
                    out.append(if (rootWrite(file, raw)) tr("HMA restored to your own settings. ", "HMA kendi ayarlarına döndürüldü. ") else tr("HMA config could not be written. ", "HMA ayarı yazılamadı. "))
                    root("rm -f '$file.pulse.bak'")
                } else {
                    val raw = root("cat '$file' 2>/dev/null").trim()
                    val cfg = runCatching { JSONObject(raw) }.getOrNull() ?: JSONObject().put("configVersion", 95)
                    stripPulse(cfg)
                    out.append(if (rootWrite(file, cfg.toString())) tr("HMA entries from Pulse removed. ", "Pulse'un HMA kayıtları silindi. ") else tr("HMA config could not be written. ", "HMA ayarı yazılamadı. "))
                }
            }
            // 2) unhide / unsuspend anything full-hidden, in every user, for every app Pulse recorded
            val recorded = loadState(c).optJSONObject("apps")
            val pkgs = recorded?.keys()?.asSequence()?.toList().orEmpty()
            if ((Shell.root == true || Shell.shizukuOk()) && (pkgs.isNotEmpty() || userNames.isNotEmpty())) {
                var n = 0
                for (pkg in pkgs) for (u in userNames.keys) {
                    if (Shell.root == true) { Shell.runRoot("pm unhide --user $u $pkg; pm unsuspend --user $u $pkg", rootMode); n++ }
                    else Shell.run("pm unsuspend --user $u $pkg").also { n++ }
                }
                if (n > 0) out.append(tr("Removed pm hide/suspend. ", "pm gizle/askı kaldırıldı. "))
            }
            // 3) forget Pulse's record
            prefs(c).edit().remove("state").apply()
            hidden.clear()
            out.append(tr("Pulse's hide list cleared. ", "Pulse'un gizleme listesi temizlendi. "))
        } catch (e: Throwable) { out.append(e.message ?: e.javaClass.simpleName) } finally { busy = false }
        if (reboot) { out.append(tr("Restarting…", "Yeniden başlatılıyor…")); Thread { softReboot() }.start() }
        return out.toString().trim()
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

    /** Nudges HMA to re-read its config now (rewrites in place to fire the file watcher, and opens the HMA app, which reloads on connect). */
    fun poke(c: Context) {
        if (hmaDir.isEmpty()) return
        val file = "$hmaDir/config.json"
        val raw = root("cat '$file' 2>/dev/null")
        if (raw.isNotBlank()) rootWrite(file, raw.trim())
        runCatching { c.packageManager.getLaunchIntentForPackage("org.frknkrc44.hma_oss")?.let { c.startActivity(it.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    }

    /** Restarts the Android framework (soft reboot) so HMA reloads its config when its file watcher missed a change. */
    fun softReboot() { Shell.runRoot("setprop ctl.restart zygote", rootMode) }
}
