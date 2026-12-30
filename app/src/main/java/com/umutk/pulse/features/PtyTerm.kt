package com.umutk.pulse.features

import android.content.Context
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.termux.terminal.TerminalSession
import com.termux.terminal.TerminalSessionClient
import com.termux.view.TerminalView
import com.termux.view.TerminalViewClient
import com.umutk.pulse.Shell
import kotlinx.coroutines.launch
import com.umutk.pulse.tr

/**
 * The real terminal: Termux's terminal emulator and view (terminal-emulator / terminal-view, Apache-2.0, in com.termux) on a pseudo
 * terminal (libtermux, native/termux/termux.c). Full-screen programs (vim, htop, nano, less), Ctrl+C, colours, the mouse and resizing
 * work as in Termux. Several tabs, a split view, the look's own colours and prompt.
 *
 * Pulse's own commands stay: neofetch, pkg / apt, adb, shizuku, the termux-* helpers, launcher and busybox-setup are scripts and shell
 * functions that ask Pulse through [TermBridge] (pulse-cmd, native/termux/pulsecmd.c). When the engine is missing from a build, the
 * old line-by-line terminal ([TerminalPage]) is used.
 */
internal object PtyTerm {
    /** The pseudo-terminal library is in this build and loads. */
    val engine: Boolean by lazy { runCatching { System.loadLibrary("termux"); true }.getOrDefault(false) }

    fun cmdPath(c: Context): String? = java.io.File(c.applicationInfo.nativeLibraryDir, "libpulse_cmd.so").takeIf { it.isFile }?.path


    enum class Kind { SH, ROOT, SHIZUKU, TERMUX, LINUX, KALI }
    /** A terminal of Kali itself to open next, running this ("" for just its shell). */
    var pendingKali by mutableStateOf<String?>(null)

    class Tab(val kind: Kind, val look: String, val session: TerminalSession) {
        var title by mutableStateOf(when (kind) { Kind.SH -> "sh"; Kind.ROOT -> "root"; Kind.SHIZUKU -> "shizuku"; Kind.TERMUX -> "termux"; Kind.LINUX -> "bash"; Kind.KALI -> "kali" })
    }

    val tabs = mutableStateListOf<Tab>()
    private val views = HashMap<TerminalSession, MutableSet<TerminalView>>()

    /** The look a terminal opens in: the launcher's Linux distribution, the Windows look, or Pulse's own. */
    fun lookNow(windows: Boolean): String {
        val lx = com.umutk.pulse.extras.launcher.LauncherPrefs.look.takeIf { it in com.umutk.pulse.extras.launcher.LINUX_LOOKS }
        return when {
            lx != null -> "lx:$lx"
            windows -> "win:" + com.umutk.pulse.T.id
            else -> ""
        }
    }

    private val client = object : TerminalSessionClient {
        override fun onTextChanged(s: TerminalSession) { TermSession.lastActive = android.os.SystemClock.elapsedRealtime(); views[s]?.forEach { it.onScreenUpdated() } }
        override fun onTitleChanged(s: TerminalSession) { tabs.firstOrNull { it.session === s }?.let { t -> s.title?.takeIf { it.isNotBlank() }?.let { t.title = it } } }
        override fun onSessionFinished(s: TerminalSession) { tabs.removeAll { it.session === s }; views.remove(s) }
        override fun onCopyTextToClipboard(s: TerminalSession, text: String?) {
            val v = views[s]?.firstOrNull() ?: return
            (v.context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("terminal", text.orEmpty()))
        }
        override fun onPasteTextFromClipboard(s: TerminalSession?) {
            val v = s?.let { views[it]?.firstOrNull() } ?: return
            paste(v.context, s)
        }
        override fun onBell(s: TerminalSession) {}
        override fun onColorsChanged(s: TerminalSession) { views[s]?.forEach { it.invalidate() } }
        override fun onTerminalCursorStateChange(state: Boolean) {}
        override fun getTerminalCursorStyle(): Int? = null
        override fun logError(tag: String?, message: String?) {}
        override fun logWarn(tag: String?, message: String?) {}
        override fun logInfo(tag: String?, message: String?) {}
        override fun logDebug(tag: String?, message: String?) {}
        override fun logVerbose(tag: String?, message: String?) {}
        override fun logStackTraceWithMessage(tag: String?, message: String?, e: Exception?) {}
        override fun logStackTrace(tag: String?, e: Exception?) {}
    }

    fun paste(c: Context, s: TerminalSession) {
        val t = (c.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(c)?.toString()
        if (!t.isNullOrEmpty()) s.emulator?.paste(t)
    }

    fun bind(s: TerminalSession, v: TerminalView) { views.getOrPut(s) { mutableSetOf() }.add(v) }
    fun unbind(v: TerminalView) { views.values.forEach { it.remove(v) } }

    val running get() = tabs.any { it.session.isRunning }
    fun closeAll() { tabs.toList().forEach { it.session.finishIfRunning() }; tabs.clear() }

    private fun q(s: String) = "'" + s.replace("'", "'\\''") + "'"

    /** The commands Pulse answers itself, as small scripts in the terminal's bin folder (pkg, apt and termux are shell functions in the rc file). */
    private val SCRIPTS = listOf("neofetch", "color", "anr", "adb", "shizuku", "launcher", "busybox-setup", "apt-get", "termux-setup-storage", "termux-open", "termux-open-url",
        "termux-clipboard-get", "termux-clipboard-set", "termux-toast", "termux-vibrate", "termux-share", "termux-battery-status", "termux-wifi-connectioninfo", "bgrun")

    private fun prepare(c: Context, home: String) {
        val bin = java.io.File(home, "bin").apply { mkdirs() }
        SCRIPTS.forEach { n ->
            val f = java.io.File(bin, n)
            val body = if (n == "busybox-setup") "#!/system/bin/sh\n_l=\$(\"\$PULSE_CMD\" \"\$PULSE_LOOK\" busybox-setup) && eval \"\$_l\"\n"
                else "#!/system/bin/sh\nexec \"\$PULSE_CMD\" \"\$PULSE_LOOK\" ${if (n == "apt-get") "apt" else n} \"\$@\"\n"
            if (!f.isFile || runCatching { f.readText() }.getOrNull() != body) runCatching { f.delete(); f.writeText(body) }
            f.setExecutable(true, false)
        }
        runCatching { c.assets.open("term/pulse_shrc").use { i -> java.io.File(home, ".pulse_shrc").outputStream().use { o -> i.copyTo(o) } } }
        // the package aliases are written again once by a build that adds the Linux commands to them (node, npm, linux …)
        runCatching { if (!java.io.File(home, ".pkg_env.sh").let { it.isFile && TermPkg.ENV_MARK in it.readText() }) TermPkg.writeEnv(c) }
    }

    /** The environment of Pulse's own shell, for a command run out of sight (bgrun). */
    internal fun shellEnv(c: Context, home: String): Map<String, String> = env(c, home, "")

    private fun env(c: Context, home: String, look: String): Map<String, String> {
        val m = LinkedHashMap<String, String>()
        System.getenv().forEach { (k, v) -> m[k] = v }
        m["HOME"] = home
        m["TERM"] = "xterm-256color"
        m["COLORTERM"] = "truecolor"
        m["LANG"] = "en_US.UTF-8"
        m["TMPDIR"] = c.cacheDir.absolutePath
        m["SHELL"] = "/system/bin/sh"
        m["PATH"] = "$home/bin:/system/bin:/system/xbin:/vendor/bin:/product/bin:/apex/com.android.runtime/bin:/sbin:/su/bin:/debug_ramdisk:/system/sbin"
        m["ENV"] = "$home/.pulse_shrc"
        m["PULSE_SOCK"] = TermBridge.name
        m["PULSE_TOKEN"] = TermBridge.token
        m["PULSE_CMD"] = cmdPath(c) ?: "/system/bin/false"
        m["PULSE_LOOK"] = look
        return m
    }

    /** A command for a new Linux tab (Kali Tools sets it, the terminal window opens the tab and runs it). */
    var pending by androidx.compose.runtime.mutableStateOf<String?>(null)

    /**
     * Opens a new tab of [kind] in [cwd] (Download/Pulse when null and Pulse may write there, else the home), running [cmd] in a Linux tab;
     * it is set up off the main thread, so the call returns at once. [onFail] runs when the tab could not be opened.
     */
    fun open(c: Context, kind: Kind, look: String, cwd: String? = null, cmd: String? = null, onFail: () -> Unit = {}, onOpen: (Tab) -> Unit = {}) {
        val app = c.applicationContext
        val home = TermSessionHome.home(app).absolutePath
        val main = android.os.Handler(android.os.Looper.getMainLooper())
        Thread {
            // nothing that goes wrong here may take Pulse down: the tab just doesn't open, and says why
            try {
                TermBridge.ensure(app)
                prepare(app, home)
                val env = env(app, home, look)
                val work = cwd ?: TermSessionHome.work(app)?.path
                // ~/Pulse in both homes leads to the same folder
                if (work != null) for (h in listOf(java.io.File(home), LinuxEnv.home(app))) runCatching {
                    val l = java.io.File(h, "Pulse"); if (!l.exists() && runCatching { android.system.Os.lstat(l.path) }.isFailure) android.system.Os.symlink(work, l.path)
                }
                // root and Termux go through su: the environment is given on its command line (su may start from a clean one)
                val vars = listOf("HOME", "TERM", "COLORTERM", "LANG", "TMPDIR", "PATH", "ENV", "PULSE_SOCK", "PULSE_TOKEN", "PULSE_CMD", "PULSE_LOOK")
                    .joinToString(" ") { k -> "$k=" + q(env[k].orEmpty()) }
                val args: Array<String>? = when (kind) {
                    Kind.SH -> arrayOf("-sh")
                    Kind.ROOT -> arrayOf("sh", "-c", "exec su -c " + q("cd ${q(work ?: home)} 2>/dev/null; exec /system/bin/env $vars /system/bin/sh -i"))
                    Kind.SHIZUKU -> if (!Shell.shizukuOk() && Shell.root == true)
                        // the shell user itself (2000, what adb shell and Shizuku are) through root, in a real terminal
                        arrayOf("sh", "-c", "exec su 2000 -c " + q("cd ${q(work ?: "/data/local/tmp")} 2>/dev/null; export HOME=/data/local/tmp TERM=xterm-256color COLORTERM=truecolor; unset ENV; exec /system/bin/sh -i"))
                        else arrayOf("sh", "-c", "exec \"\$PULSE_CMD\" \"\$PULSE_LOOK\" shizuku")
                    Kind.TERMUX -> TermuxBridge.shellLine()?.let { arrayOf("sh", "-c", "exec $it") }
                    Kind.LINUX -> if (LinuxEnv.ready(app) && LinuxEnv.supported(app)) arrayOf("sh", "-c", LinuxEnv.line(app, look, cmd, wd = work)) else null
                    Kind.KALI -> if (KaliRoot.ready(app) && LinuxEnv.supported(app)) arrayOf("sh", "-c", KaliRoot.line(app, cmd, work = work)) else null
                }
                main.post {
                    try {
                        if (args == null) { onFail(); android.widget.Toast.makeText(app, if (kind == Kind.LINUX || kind == Kind.KALI) tr("The Linux environment isn't set up yet", "Linux ortamı henüz kurulmadı") else TermuxBridge.why(app), android.widget.Toast.LENGTH_LONG).show(); return@post }
                        val s = TerminalSession("/system/bin/sh", work?.takeIf { java.io.File(it).isDirectory } ?: home, args, env.map { "${it.key}=${it.value}" }.toTypedArray(), if (Runtime.getRuntime().maxMemory() < 200L * 1024 * 1024) 1500 else 5000, client)
                        val t = Tab(kind, look, s)
                        tabs.add(t)
                        onOpen(t)
                    } catch (e: Throwable) { onFail(); failed(app, e) }
                }
            } catch (e: Throwable) { main.post { onFail(); failed(app, e) } }
        }.start()
    }

    private fun failed(c: Context, e: Throwable) = android.widget.Toast.makeText(c, tr("The terminal could not open: ", "Uçbirim açılamadı: ") + (e.message ?: e.javaClass.simpleName), android.widget.Toast.LENGTH_LONG).show()

    /** The 16 colours, the text and the background of each look's terminal (index 256, 257, 258: text, background, cursor). */
    /** The colour schemes the terminal's preferences offer (xfce4-terminal's and QTerminal's own presets); "" is the look's own. */
    val PRESETS = listOf("", "kali", "tango", "solarized", "dracula", "nord", "green", "campbell")
    fun presetName(id: String) = when (id) {
        "" -> tr("The theme's own", "Temanın kendisi"); "kali" -> "Kali-Dark"; "tango" -> "Tango"; "solarized" -> "Solarized Dark"
        "dracula" -> "Dracula"; "nord" -> "Nord"; "green" -> tr("Green on black", "Siyah üstüne yeşil"); else -> "Campbell"
    }

    fun scheme(look: String, preset: String = ""): Pair<IntArray, Int> {
        val base = com.termux.terminal.TerminalColors.COLOR_SCHEME.mDefaultColors.copyOf()
        fun set(pal: List<Long>, fg: Long, bg: Long, cursor: Long = fg) {
            pal.forEachIndexed { i, v -> base[i] = v.toInt() }
            base[256] = fg.toInt(); base[257] = bg.toInt(); base[258] = cursor.toInt()
        }
        val tango = listOf(0xFF2E3436, 0xFFCC0000, 0xFF4E9A06, 0xFFC4A000, 0xFF3465A4, 0xFF75507B, 0xFF06989A, 0xFFD3D7CF,
            0xFF555753, 0xFFEF2929, 0xFF8AE234, 0xFFFCE94F, 0xFF729FCF, 0xFFAD7FA8, 0xFF34E2E2, 0xFFEEEEEC)
        val key = when (preset) { "" -> look; "kali" -> "lx:kali"; "tango" -> "lx:tango"; "campbell" -> "win:"; else -> preset }
        // a Linux Mix desktop has its own ground, letters and cursor
        val mix = if (key.startsWith("lx:") && preset.isEmpty()) com.umutk.pulse.extras.launcher.LinuxMix.of(key.removePrefix("lx:")) else null
        if (mix != null) { val a = com.umutk.pulse.extras.launcher.LinuxMix.accent(mix); set(tango, mix.ink, mix.term, 0xFF000000L or ((a.red * 255).toLong() shl 16) or ((a.green * 255).toLong() shl 8) or (a.blue * 255).toLong()); base[4] = base[258]; base[12] = base[258]; return base to mix.term.toInt() }
        val bg: Long = when (key) {
            "solarized" -> 0xFF002B36.also {
                set(listOf(0xFF073642, 0xFFDC322F, 0xFF859900, 0xFFB58900, 0xFF268BD2, 0xFFD33682, 0xFF2AA198, 0xFFEEE8D5,
                    0xFF002B36, 0xFFCB4B16, 0xFF586E75, 0xFF657B83, 0xFF839496, 0xFF6C71C4, 0xFF93A1A1, 0xFFFDF6E3), 0xFF839496, it)
            }
            "dracula" -> 0xFF282A36.also {
                set(listOf(0xFF21222C, 0xFFFF5555, 0xFF50FA7B, 0xFFF1FA8C, 0xFFBD93F9, 0xFFFF79C6, 0xFF8BE9FD, 0xFFF8F8F2,
                    0xFF6272A4, 0xFFFF6E6E, 0xFF69FF94, 0xFFFFFFA5, 0xFFD6ACFF, 0xFFFF92DF, 0xFFA4FFFF, 0xFFFFFFFF), 0xFFF8F8F2, it)
            }
            "nord" -> 0xFF2E3440.also {
                set(listOf(0xFF3B4252, 0xFFBF616A, 0xFFA3BE8C, 0xFFEBCB8B, 0xFF81A1C1, 0xFFB48EAD, 0xFF88C0D0, 0xFFE5E9F0,
                    0xFF4C566A, 0xFFBF616A, 0xFFA3BE8C, 0xFFEBCB8B, 0xFF81A1C1, 0xFFB48EAD, 0xFF8FBCBB, 0xFFECEFF4), 0xFFD8DEE9, it)
            }
            "green" -> 0xFF000000.also { set(tango, 0xFF33FF33, it) }
            else -> when {
            // Kali-Dark, the colour scheme of Kali's QTerminal (kali-themes: Kali-Dark.colorscheme)
            // (the look's own terminal is black, as Kali's console; the preset keeps the scheme's grey)
            key == "lx:kali" -> (if (preset == "kali") 0xFF23252E else 0xFF000000).also {
                set(listOf(if (preset == "kali") 0xFF1F2229 else 0xFF4A4F5A, 0xFFD41919, 0xFF5EBDAB, 0xFFFEA44C, 0xFF367BF0, 0xFF9755B3, 0xFF49AEE6, 0xFFE6E6E6,
                    0xFF198388, 0xFFEC0101, 0xFF47D4B9, 0xFFFF8A18, 0xFF277FFF, 0xFF962AC3, 0xFF05A1F7, 0xFFFFFFFF), 0xFFFFFFFF, it)
            }
            key == "lx:ubuntu" -> 0xFF300A24.also { set(tango, 0xFFFFFFFF, it) }
            key == "lx:debian" -> 0xFF1D1D20.also { set(tango, 0xFFFFFFFF, it) } // GNOME Console dark
            key.startsWith("lx:") -> 0xFF1E1E1E.also { set(tango, 0xFFD3D7CF, it) }
            // Windows Terminal's Campbell
            key.startsWith("win:") -> 0xFF0C0C0C.also {
                set(listOf(0xFF0C0C0C, 0xFFC50F1F, 0xFF13A10E, 0xFFC19C00, 0xFF0037DA, 0xFF881798, 0xFF3A96DD, 0xFFCCCCCC,
                    0xFF767676, 0xFFE74856, 0xFF16C60C, 0xFFF9F1A5, 0xFF3B78FF, 0xFFB4009E, 0xFF61D6D6, 0xFFF2F2F2), 0xFFCCCCCC, it)
            }
            else -> 0xFF000000
            }
        }
        return base to bg.toInt()
    }
}

/** Ctrl and Alt of the extra keys: they hold until the next key. */
private class PtyKeys { var ctrl by mutableStateOf(false); var alt by mutableStateOf(false) }

@Composable
fun PtyTerminalPage(windows: Boolean = false) {
    val ctx = LocalContext.current
    val look = remember(windows) { PtyTerm.lookNow(windows) }
    val tp = remember { ctx.getSharedPreferences("terminal", Context.MODE_PRIVATE) }
    var current by remember { mutableIntStateOf(0) }
    var second by remember { mutableIntStateOf(-1) }
    var split by remember { mutableStateOf(false) }
    var sizeSp by remember { mutableIntStateOf(tp.getInt("ptySize", 13)) }
    var xkeys by remember { mutableStateOf(tp.getBoolean("xkeys", true)) }
    val keys = remember { PtyKeys() }
    var focused by remember { mutableStateOf<TerminalView?>(null) }
    var menu by remember { mutableStateOf<String?>(null) }
    var preset by remember { mutableStateOf(tp.getString("ptyScheme", "") ?: "") }
    var see by remember { mutableIntStateOf(tp.getInt("ptySee", 0)) }
    var prefs by remember { mutableStateOf(false) }
    val (scheme, bgInt) = remember(look, preset, NfAccent.tick) { PtyTerm.scheme(look, preset).also { it.first[NfAccent.SLOT] = NfAccent.of(ctx, look) } }
    val glass = com.umutk.pulse.T.id == "win11" || see > 0
    val deskWin = com.umutk.pulse.extras.launcher.LocalDesktopWin.current
    DisposableEffect(deskWin, glass) { if (glass) deskWin?.glass = true; onDispose { if (glass) deskWin?.glass = false } }
    DisposableEffect(Unit) { com.umutk.pulse.ImeFree.on = true; onDispose { com.umutk.pulse.ImeFree.on = false } }
    val tabs = PtyTerm.tabs
    // a tab on its way (they open off the main thread): no second one is started for an empty window meanwhile
    var opening by remember { mutableStateOf(false) }
    var fails by remember { mutableIntStateOf(0) }
    fun openTab(k: PtyTerm.Kind, cwd: String? = null, cmd: String? = null) {
        opening = true
        PtyTerm.open(ctx, k, look, cwd, cmd, onFail = { opening = false; fails++ }) { t -> opening = false; current = tabs.indexOf(t).coerceAtLeast(0) }
    }
    var linuxSetup by remember { mutableStateOf(false) }
    var kaliSetup by remember { mutableStateOf(false) }
    var kaliGone by remember { mutableStateOf(false) }; var linuxGone by remember { mutableStateOf(false) }
    // the kept commands: the chosen one is typed at the prompt, without Enter
    var commands by remember { mutableStateOf(false) }
    if (commands) TermCommandsDialog(onPick = { c -> tabs.getOrNull(current.coerceIn(0, (tabs.size - 1).coerceAtLeast(0)))?.let { t -> t.session.write(c.lineFor(t.kind == PtyTerm.Kind.ROOT)) } }, onDismiss = { commands = false })
    // new tabs open in the Linux environment once it is set up, unless the Android shell was chosen
    var linuxFirst by remember { mutableStateOf(tp.getBoolean("linuxFirst", true)) }
    // with root the window opens as root (unless another shell was chosen last): no switching every time
    var startRoot by remember { mutableStateOf(tp.getBoolean("startRoot", true) && com.umutk.pulse.BuildConfig.ROOT_ALLOWED) }
    var rootAsked by remember { mutableStateOf(!startRoot || Shell.root == true) }
    LaunchedEffect(Unit) { if (!rootAsked) { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Shell.detectRoot() }; rootAsked = true } }
    fun plainKind() = if (startRoot && Shell.root == true) PtyTerm.Kind.ROOT else if (linuxFirst && LinuxEnv.ready(ctx)) PtyTerm.Kind.LINUX else PtyTerm.Kind.SH
    LaunchedEffect(Unit) {
        // the Root Terminal of the Kali menus asks for a root tab
        if (TermSession.asRoot && Shell.root == true) { TermSession.asRoot = false; openTab(PtyTerm.Kind.ROOT) }
        runCatching { androidx.core.content.ContextCompat.startForegroundService(ctx, android.content.Intent(ctx, TermService::class.java)) }
    }
    // a tool of Kali Tools: a Linux tab that runs it (the environment is set up first when it isn't yet)
    LaunchedEffect(PtyTerm.pending) {
        val p = PtyTerm.pending ?: return@LaunchedEffect
        if (LinuxEnv.ready(ctx)) { PtyTerm.pending = null; openTab(PtyTerm.Kind.LINUX, cmd = p) } else linuxSetup = true
    }
    LaunchedEffect(PtyTerm.pendingKali) {
        val p = PtyTerm.pendingKali ?: return@LaunchedEffect
        if (KaliRoot.ready(ctx)) { PtyTerm.pendingKali = null; openTab(PtyTerm.Kind.KALI, cmd = p.ifEmpty { null }) } else kaliSetup = true
    }
    // an empty window (at the start, or the last tab closed with exit): a new tab opens, as a terminal window does
    LaunchedEffect(tabs.size, opening, PtyTerm.pending, PtyTerm.pendingKali, linuxSetup, kaliSetup, rootAsked) { if (rootAsked && tabs.isEmpty() && !opening && PtyTerm.pending == null && PtyTerm.pendingKali == null && !linuxSetup && !kaliSetup && fails < 3) openTab(if (fails > 0) PtyTerm.Kind.SH else plainKind()) }
    val cur = tabs.getOrNull(current.coerceIn(0, (tabs.size - 1).coerceAtLeast(0)))
    val other = if (split) tabs.getOrNull(second)?.takeIf { it !== cur } else null

    val bg = Color(bgInt).copy(alpha = when { see > 0 -> 1f - see / 100f; glass -> .7f; else -> 1f })
    val lx = look.removePrefix("lx:").takeIf { look.startsWith("lx:") }
    val fg = Color(0xFFE6E6E6)
    val bar = if (lx == "kali") Color(0xFF1A1C23) else Color.Transparent

    fun closeTab(t: PtyTerm.Tab) { t.session.finishIfRunning(); tabs.remove(t) }
    fun copyAll() {
        val s = cur?.session?.emulator?.screen?.transcriptText.orEmpty()
        (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("terminal", s))
        android.widget.Toast.makeText(ctx, tr("Copied", "Kopyalandı"), android.widget.Toast.LENGTH_SHORT).show()
    }
    fun setSize(v: Int) { sizeSp = v.coerceIn(7, 28); tp.edit().putInt("ptySize", sizeSp).apply() }
    fun doSplit() {
        if (split) { split = false; return }
        if (tabs.size < 2) PtyTerm.open(ctx, PtyTerm.Kind.SH, look) { t -> second = tabs.indexOf(t); split = true }
        else { second = tabs.indices.firstOrNull { it != current } ?: -1; split = true }
    }
    // every tab of the menu can be opened; what is missing for it is asked for, or the nearest thing opens
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun say(t: String) = android.widget.Toast.makeText(ctx, t, android.widget.Toast.LENGTH_LONG).show()
    /** Runs [then] on the main thread with whether root answers (asked again when it was not given before). */
    fun withRoot(then: (Boolean) -> Unit) {
        if (Shell.root == true) { then(true); return }
        scope.launch { then(kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Shell.detectRoot() }) }
    }
    fun openRoot() = withRoot { ok -> if (ok) openTab(PtyTerm.Kind.ROOT) else say(tr("Root was not given.", "Root verilmedi.")) }
    fun openShizuku() {
        if (Shell.shizukuOk()) { openTab(PtyTerm.Kind.SHIZUKU); return }
        // Shizuku not running: root opens the same user's shell
        withRoot { ok ->
            if (ok) { openTab(PtyTerm.Kind.SHIZUKU); return@withRoot }
            Shell.askShizuku(ctx); say(Shell.shizukuMsg)
            // its question is on the screen: the tab opens once it is allowed
            if (Shell.shizuku == 1) scope.launch { repeat(60) { kotlinx.coroutines.delay(1000); if (Shell.shizukuOk()) { openTab(PtyTerm.Kind.SHIZUKU); return@launch } } }
        }
    }
    fun openTermux() {
        // without the Termux app the Linux tab is Termux's own system
        if (!TermuxBridge.installed(ctx)) { if (LinuxEnv.ready(ctx)) openTab(PtyTerm.Kind.LINUX) else linuxSetup = true; return }
        withRoot { ok ->
            if (ok) openTab(PtyTerm.Kind.TERMUX)
            else runCatching { ctx.startActivity(ctx.packageManager.getLaunchIntentForPackage(TermuxBridge.PKG)!!.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { say(TermuxBridge.why(ctx)) }
        }
    }

    Column(Modifier.fillMaxSize().background(bg).aboveKeyboard()) {
        // the menu bar: QTerminal's on Kali (File, Actions, View, Help), a terminal's usual one elsewhere
        Row(Modifier.fillMaxWidth().background(bar).horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            val names = if (lx == "kali") listOf("file" to tr("File", "Dosya"), "actions" to tr("Actions", "Eylemler"), "view" to tr("View", "Görünüm"), "help" to tr("Help", "Yardım"))
                else listOf("file" to tr("File", "Dosya"), "actions" to tr("Edit", "Düzen"), "view" to tr("View", "Görünüm"), "help" to tr("Help", "Yardım"))
            names.forEach { (id, n) ->
                Box {
                    Text(n, color = fg, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(3.dp)).background(if (menu == id) Color(0x33FFFFFF) else Color.Transparent).clickable { menu = if (menu == id) null else id }.padding(horizontal = 8.dp, vertical = 5.dp))
                    androidx.compose.material3.DropdownMenu(expanded = menu == id, onDismissRequest = { menu = null }) {
                        @Composable fun item(t: String, enabled: Boolean = true, a: () -> Unit) = androidx.compose.material3.DropdownMenuItem(text = { Text(t, fontSize = 14.sp) }, enabled = enabled, onClick = { menu = null; a() })
                        when (id) {
                            "file" -> {
                                item(tr("New Tab", "Yeni Sekme")) { openTab(plainKind()) }
                                item(tr("New Linux Tab (bash, pkg)", "Yeni Linux Sekmesi (bash, pkg)")) { if (LinuxEnv.ready(ctx)) openTab(PtyTerm.Kind.LINUX) else linuxSetup = true }
                                item(tr("New Kali Linux Tab (zsh, apt)", "Yeni Kali Linux Sekmesi (zsh, apt)")) { PtyTerm.pendingKali = "" }
                                item(tr("New Android Shell Tab", "Yeni Android Kabuğu Sekmesi")) { startRoot = false; tp.edit().putBoolean("startRoot", false).apply(); openTab(PtyTerm.Kind.SH) }
                                item(tr("New Root Tab", "Yeni Root Sekmesi")) { startRoot = true; tp.edit().putBoolean("startRoot", true).apply(); openRoot() }
                                item(tr("New Shizuku Tab", "Yeni Shizuku Sekmesi")) { openShizuku() }
                                item(tr("New Termux Tab", "Yeni Termux Sekmesi")) { openTermux() }
                                item(tr("Close Tab", "Sekmeyi Kapat"), cur != null) { cur?.let { closeTab(it) } }
                            }
                            "actions" -> {
                                item(tr("Copy All", "Tümünü Kopyala")) { copyAll() }
                                item(tr("Paste", "Yapıştır"), cur != null) { cur?.let { PtyTerm.paste(ctx, it.session) } }
                                item(tr("Clear", "Temizle"), cur != null) { cur?.session?.let { it.reset(); it.write("\u000c") } }
                                item(if (split) tr("Close Split", "Bölmeyi Kapat") else tr("Split Terminal", "Uçbirimi Böl")) { doSplit() }
                                item(tr("Send Ctrl+C", "Ctrl+C Gönder"), cur != null) { cur?.session?.write("\u0003") }
                                item(tr("Commands…", "Komutlar…"), cur != null) { commands = true }
                                if (KaliRoot.ready(ctx)) item(tr("Remove Kali Linux…", "Kali Linux'u Kaldır…")) { kaliGone = true }
                                if (LinuxEnv.ready(ctx)) item(tr("Remove Linux (pkg)…", "Linux'u Kaldır (pkg)…")) { linuxGone = true }
                            }
                            "view" -> {
                                item(tr("Zoom In", "Yakınlaştır")) { setSize(sizeSp + 1) }
                                item(tr("Zoom Out", "Uzaklaştır")) { setSize(sizeSp - 1) }
                                item(if (xkeys) tr("Hide Extra Keys", "Ek Tuşları Gizle") else tr("Show Extra Keys", "Ek Tuşları Göster")) { xkeys = !xkeys; tp.edit().putBoolean("xkeys", xkeys).apply() }
                                item(tr("Preferences…", "Tercihler…")) { prefs = true }
                            }
                            else -> {
                                item(tr("About", "Hakkında")) { android.widget.Toast.makeText(ctx, tr("Terminal engine: Termux terminal-emulator and terminal-view (Apache-2.0)", "Uçbirim motoru: Termux terminal-emulator ve terminal-view (Apache-2.0)"), android.widget.Toast.LENGTH_LONG).show() }
                            }
                        }
                    }
                }
            }
        }
        // the tabs, when there are two or more
        if (tabs.size > 1) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            tabs.forEachIndexed { i, t ->
                val on = t === cur
                Row(Modifier.clip(RoundedCornerShape(4.dp)).background(if (on) Color(0x33FFFFFF) else Color(0x14FFFFFF))
                    .then(if (on && lx == "kali") Modifier.border(1.dp, Color(0xFF367BF0), RoundedCornerShape(4.dp)) else Modifier)
                    .clickable { current = i }.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(t.title, color = fg, fontSize = 12.sp, maxLines = 1, modifier = Modifier.widthIn(max = 160.dp))
                    Box(Modifier.padding(start = 6.dp).size(18.dp).clip(RoundedCornerShape(9.dp)).clickable { closeTab(t) }, contentAlignment = Alignment.Center) { Text("×", color = fg, fontSize = 14.sp) }
                }
            }
        }
        val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val px = with(LocalDensity.current) { sizeSp.sp.toPx().toInt() }
        @Composable fun pane(t: PtyTerm.Tab, m: Modifier) = PtyPane(t, px, scheme, keys, m, onFocus = { focused = it }, onScale = { f -> setSize((sizeSp * f).toInt()) })
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (cur != null) {
                if (other != null) {
                    if (land) Row(Modifier.fillMaxSize()) { pane(cur, Modifier.weight(1f).fillMaxHeight()); Box(Modifier.width(1.dp).fillMaxHeight().background(Color(0x55FFFFFF))); pane(other, Modifier.weight(1f).fillMaxHeight()) }
                    else Column(Modifier.fillMaxSize()) { pane(cur, Modifier.weight(1f).fillMaxWidth()); Box(Modifier.height(1.dp).fillMaxWidth().background(Color(0x55FFFFFF))); pane(other, Modifier.weight(1f).fillMaxWidth()) }
                } else key(cur) { pane(cur, Modifier.fillMaxSize()) }
            }
        }
        if (linuxSetup) LinuxSetupDialog(onDone = { ok ->
            linuxSetup = false
            val p = PtyTerm.pending; PtyTerm.pending = null
            if (ok) openTab(PtyTerm.Kind.LINUX, cmd = p)
        })
        if (linuxGone) LinuxRemoveAsk(false, { linuxGone = false }) { tabs.filter { it.kind == PtyTerm.Kind.LINUX || it.kind == PtyTerm.Kind.KALI }.forEach { closeTab(it) } }
        if (kaliGone) androidx.compose.material3.AlertDialog(onDismissRequest = { kaliGone = false },
            title = { Text(tr("Remove Kali Linux?", "Kali Linux kaldırılsın mı?")) }, text = { Text(tr("Everything inside it goes too, its home folder included.", "Ev klasörüyle birlikte içindeki her şey silinir.")) },
            dismissButton = { androidx.compose.material3.TextButton({ kaliGone = false }) { Text(tr("Cancel", "Vazgeç")) } },
            confirmButton = { androidx.compose.material3.TextButton({ kaliGone = false; tabs.filter { it.kind == PtyTerm.Kind.KALI }.forEach { closeTab(it) }; Thread { KaliRoot.remove(ctx.applicationContext) }.start() }) { Text(tr("Remove", "Kaldır")) } })
        if (kaliSetup) LinuxSetupDialog(kali = true) { ok ->
            kaliSetup = false
            val p = PtyTerm.pendingKali; PtyTerm.pendingKali = null
            if (ok) openTab(PtyTerm.Kind.KALI, cmd = p?.ifEmpty { null })
        }
        if (prefs) androidx.compose.material3.AlertDialog(onDismissRequest = { prefs = false }, confirmButton = { androidx.compose.material3.TextButton({ prefs = false }) { Text(tr("Close", "Kapat")) } },
            title = { Text(tr("Terminal Preferences", "Uçbirim Tercihleri")) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(tr("Colour scheme", "Renk şeması"), fontSize = 13.sp, modifier = Modifier.padding(bottom = 4.dp))
                    PtyTerm.PRESETS.forEach { id ->
                        val (pal, pbg) = remember(id, look) { PtyTerm.scheme(look, id) }
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable { preset = id; tp.edit().putString("ptyScheme", id).apply() }
                            .background(if (preset == id) Color(0x33367BF0) else Color.Transparent).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(Modifier.clip(RoundedCornerShape(3.dp)).background(Color(pbg)).padding(3.dp)) {
                                listOf(1, 2, 3, 4, 5, 6).forEach { k -> Box(Modifier.size(10.dp).background(Color(pal[k]))) }
                            }
                            Text(PtyTerm.presetName(id), fontSize = 14.sp, modifier = Modifier.padding(start = 10.dp))
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp).clickable { linuxFirst = !linuxFirst; if (linuxFirst) startRoot = false; tp.edit().putBoolean("linuxFirst", linuxFirst).putBoolean("startRoot", startRoot).apply() }, verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("New tabs open in the Linux environment", "Yeni sekmeler Linux ortamında açılsın"), fontSize = 14.sp, modifier = Modifier.weight(1f))
                        androidx.compose.material3.Switch(linuxFirst, { linuxFirst = it; if (it) startRoot = false; tp.edit().putBoolean("linuxFirst", it).putBoolean("startRoot", startRoot).apply() })
                    }
                    Text("${tr("See-through", "Şeffaflık")} $see%", fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
                    androidx.compose.material3.Slider(see / 80f, { see = (it * 8).toInt() * 10 }, onValueChangeFinished = { tp.edit().putInt("ptySee", see).apply() })
                }
            })
        // Termux's extra keys
        if (xkeys) Column(Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp)) {
            listOf(listOf("ESC", "/", "-", "HOME", "↑", "END", "PGUP"), listOf("TAB", "CTRL", "ALT", "←", "↓", "→", "PGDN")).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { k ->
                        val on = (k == "CTRL" && keys.ctrl) || (k == "ALT" && keys.alt)
                        Box(Modifier.weight(1f).height(30.dp).padding(1.dp).clip(RoundedCornerShape(4.dp)).background(if (on) Color(0x553DDC84) else Color(0x22FFFFFF)).clickable { extraKey(k, keys, focused) }, contentAlignment = Alignment.Center) {
                            Text(k, color = if (on) Color(0xFF3DDC84) else fg, fontSize = if (k.length > 2) 11.sp else 15.sp, fontFamily = TermMono, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** Whether the old line-by-line terminal was chosen in this run (the terminal page shows it at once). */

private fun extraKey(k: String, keys: PtyKeys, v: TerminalView?) {
    when (k) {
        "CTRL" -> { keys.ctrl = !keys.ctrl; return }
        "ALT" -> { keys.alt = !keys.alt; return }
    }
    val view = v ?: return
    val code = when (k) {
        "ESC" -> KeyEvent.KEYCODE_ESCAPE; "TAB" -> KeyEvent.KEYCODE_TAB; "HOME" -> KeyEvent.KEYCODE_MOVE_HOME; "END" -> KeyEvent.KEYCODE_MOVE_END
        "PGUP" -> KeyEvent.KEYCODE_PAGE_UP; "PGDN" -> KeyEvent.KEYCODE_PAGE_DOWN; "↑" -> KeyEvent.KEYCODE_DPAD_UP; "↓" -> KeyEvent.KEYCODE_DPAD_DOWN
        "←" -> KeyEvent.KEYCODE_DPAD_LEFT; "→" -> KeyEvent.KEYCODE_DPAD_RIGHT; else -> 0
    }
    if (code != 0) {
        var meta = 0
        if (keys.ctrl) meta = meta or KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        if (keys.alt) meta = meta or KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON
        keys.ctrl = false; keys.alt = false
        view.onKeyDown(code, KeyEvent(0, 0, KeyEvent.ACTION_DOWN, code, 0, meta))
    } else {
        val c = keys.ctrl; val a = keys.alt
        keys.ctrl = false; keys.alt = false
        view.inputCodePoint(k.codePointAt(0), c, a)
    }
}

@Composable
private fun PtyPane(tab: PtyTerm.Tab, textPx: Int, scheme: IntArray, keys: PtyKeys, modifier: Modifier, onFocus: (TerminalView) -> Unit, onScale: (Float) -> Unit) {
    val ctx = LocalContext.current
    val typeface = remember { runCatching { androidx.core.content.res.ResourcesCompat.getFont(ctx, com.umutk.pulse.R.font.term_mono) }.getOrNull() ?: android.graphics.Typeface.MONOSPACE }
    val scale by rememberUpdatedState(onScale)
    val focus by rememberUpdatedState(onFocus)
    val colours by rememberUpdatedState(scheme)
    AndroidView(modifier = modifier, factory = { c ->
        TerminalView(c, null).apply {
            val v = this
            isFocusable = true; isFocusableInTouchMode = true
            setTerminalViewClient(object : TerminalViewClient {
                override fun onScale(scaleF: Float): Float {
                    if (scaleF < 0.9f || scaleF > 1.1f) { scale(scaleF); return 1f }
                    return scaleF
                }
                override fun onSingleTapUp(e: android.view.MotionEvent?) {
                    // a colour block of the card: the card and the prompt take that colour
                    if (e != null) v.mEmulator?.let { em -> val (col, row) = v.getColumnAndRow(e, true); if (col !in 0 until em.mColumns || row >= em.mRows || row < -em.screen.activeTranscriptRows) return@let
                        val a = (col - 1).coerceAtLeast(0); val b = (col + 1).coerceAtMost(em.mColumns - 1)
                        if (em.screen.getSelectedText(col, row, col, row) == "█" && em.screen.getSelectedText(a, row, b, row).count { it == '█' } >= 2) { val f = com.termux.terminal.TextStyle.decodeForeColor(em.screen.getStyleAt(row, col)); NfAccent.set(c, if (f and (0xFF shl 24) == 0xFF shl 24) f else em.mColors.mCurrentColors[f]); return } }
                    focus(v); v.requestFocus()
                    (c.getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager).showSoftInput(v, 0)
                }
                override fun shouldBackButtonBeMappedToEscape() = false
                override fun shouldEnforceCharBasedInput() = true
                override fun shouldUseCtrlSpaceWorkaround() = false
                override fun isTerminalViewSelected() = true
                override fun copyModeChanged(copyMode: Boolean) {}
                override fun onKeyDown(keyCode: Int, e: KeyEvent?, session: TerminalSession?) = false
                override fun onKeyUp(keyCode: Int, e: KeyEvent?) = false
                override fun onLongPress(event: android.view.MotionEvent?) = false
                override fun readControlKey(): Boolean { val r = keys.ctrl; if (r) keys.ctrl = false; return r }
                override fun readAltKey(): Boolean { val r = keys.alt; if (r) keys.alt = false; return r }
                override fun readShiftKey() = false
                override fun readFnKey() = false
                override fun onCodePoint(codePoint: Int, ctrlDown: Boolean, session: TerminalSession?): Boolean {
                    // Ctrl+A: the whole terminal text is selected and copied at once (not the line start of the shell)
                    if (ctrlDown && (codePoint == 'a'.code || codePoint == 'A'.code)) {
                        val all = session?.emulator?.screen?.transcriptText.orEmpty()
                        (c.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("terminal", all))
                        android.widget.Toast.makeText(c, tr("All text copied", "Tüm metin kopyalandı"), android.widget.Toast.LENGTH_SHORT).show()
                        return true
                    }
                    // Ctrl+V: the copied text, as in every other window (from the terminal's own CTRL key, any keyboard's, or a real one)
                    if (ctrlDown && (codePoint == 'v'.code || codePoint == 'V'.code) && session != null) { PtyTerm.paste(c, session); return true }
                    return false
                }
                override fun onEmulatorSet() {
                    v.mEmulator?.mColors?.setBase(colours)
                    v.setTerminalCursorBlinkerRate(0)
                }
                override fun logError(tag: String?, message: String?) {}
                override fun logWarn(tag: String?, message: String?) {}
                override fun logInfo(tag: String?, message: String?) {}
                override fun logDebug(tag: String?, message: String?) {}
                override fun logVerbose(tag: String?, message: String?) {}
                override fun logStackTraceWithMessage(tag: String?, message: String?, e: Exception?) {}
                override fun logStackTrace(tag: String?, e: Exception?) {}
            })
            // the size first: it makes the renderer, which setTypeface then reads
            setTextSize(textPx)
            setTypeface(typeface)
            tag = textPx
            attachSession(tab.session)
            PtyTerm.bind(tab.session, this)
            setOnFocusChangeListener { _, has -> if (has) focus(v) }
            post { requestFocus(); focus(v) }
        }
    }, update = { v ->
        if (v.attachSession(tab.session)) { PtyTerm.unbind(v); PtyTerm.bind(tab.session, v) }
        if (v.tag != textPx) { v.tag = textPx; v.setTextSize(textPx) }
        v.mEmulator?.mColors?.let { if (it.mBase !== scheme) { it.setBase(scheme); v.invalidate() } }
    }, onRelease = { PtyTerm.unbind(it) })
}

