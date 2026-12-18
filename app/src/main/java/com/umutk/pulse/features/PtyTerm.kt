package com.umutk.pulse.features

import android.content.Context
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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

    /** The real terminal is used: the engine is there and it was not turned off (the classic terminal stays one tap away). */
    fun on(c: Context) = engine && c.getSharedPreferences("terminal", Context.MODE_PRIVATE).getBoolean("pty", true)
    fun setOn(c: Context, v: Boolean) = c.getSharedPreferences("terminal", Context.MODE_PRIVATE).edit().putBoolean("pty", v).apply()

    enum class Kind { SH, ROOT, SHIZUKU, TERMUX }

    class Tab(val kind: Kind, val look: String, val session: TerminalSession) {
        var title by mutableStateOf(when (kind) { Kind.SH -> "sh"; Kind.ROOT -> "root"; Kind.SHIZUKU -> "shizuku"; Kind.TERMUX -> "termux" })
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
    private val SCRIPTS = listOf("neofetch", "adb", "shizuku", "launcher", "busybox-setup", "apt-get", "termux-setup-storage", "termux-open", "termux-open-url",
        "termux-clipboard-get", "termux-clipboard-set", "termux-toast", "termux-vibrate", "termux-share", "termux-battery-status", "termux-wifi-connectioninfo")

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
    }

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

    /** Opens a new tab of [kind] in [cwd] (the home when null); a root or Termux tab is set up off the main thread, so the call returns at once. */
    fun open(c: Context, kind: Kind, look: String, cwd: String? = null, onOpen: (Tab) -> Unit = {}) {
        val app = c.applicationContext
        val home = TermSessionHome.home(app).absolutePath
        TermBridge.ensure(app)
        val main = android.os.Handler(android.os.Looper.getMainLooper())
        Thread {
            prepare(app, home)
            val env = env(app, home, look)
            // root and Termux go through su: the environment is given on its command line (su may start from a clean one)
            val vars = listOf("HOME", "TERM", "COLORTERM", "LANG", "TMPDIR", "PATH", "ENV", "PULSE_SOCK", "PULSE_TOKEN", "PULSE_CMD", "PULSE_LOOK")
                .joinToString(" ") { k -> "$k=" + q(env[k].orEmpty()) }
            val args: Array<String>? = when (kind) {
                Kind.SH -> arrayOf("-sh")
                Kind.ROOT -> arrayOf("sh", "-c", "exec su -c " + q("cd ${q(cwd ?: home)} 2>/dev/null; exec /system/bin/env $vars /system/bin/sh -i"))
                Kind.SHIZUKU -> arrayOf("sh", "-c", "exec \"\$PULSE_CMD\" \"\$PULSE_LOOK\" shizuku")
                Kind.TERMUX -> TermuxBridge.shellLine()?.let { arrayOf("sh", "-c", "exec $it") }
            }
            main.post {
                if (args == null) { android.widget.Toast.makeText(app, TermuxBridge.why(app), android.widget.Toast.LENGTH_LONG).show(); return@post }
                val s = TerminalSession("/system/bin/sh", cwd?.takeIf { java.io.File(it).isDirectory } ?: home, args, env.map { "${it.key}=${it.value}" }.toTypedArray(), 5000, client)
                val t = Tab(kind, look, s)
                tabs.add(t)
                onOpen(t)
            }
        }.start()
    }

    /** The 16 colours, the text and the background of each look's terminal (index 256, 257, 258: text, background, cursor). */
    fun scheme(look: String): Pair<IntArray, Int> {
        val base = com.termux.terminal.TerminalColors.COLOR_SCHEME.mDefaultColors.copyOf()
        fun set(pal: List<Long>, fg: Long, bg: Long, cursor: Long = fg) {
            pal.forEachIndexed { i, v -> base[i] = v.toInt() }
            base[256] = fg.toInt(); base[257] = bg.toInt(); base[258] = cursor.toInt()
        }
        val tango = listOf(0xFF2E3436, 0xFFCC0000, 0xFF4E9A06, 0xFFC4A000, 0xFF3465A4, 0xFF75507B, 0xFF06989A, 0xFFD3D7CF,
            0xFF555753, 0xFFEF2929, 0xFF8AE234, 0xFFFCE94F, 0xFF729FCF, 0xFFAD7FA8, 0xFF34E2E2, 0xFFEEEEEC)
        val bg: Long = when {
            // Kali-Dark, the colour scheme of Kali's QTerminal (kali-themes: Kali-Dark.colorscheme)
            look == "lx:kali" -> 0xFF23252E.also {
                set(listOf(0xFF1F2229, 0xFFD41919, 0xFF5EBDAB, 0xFFFEA44C, 0xFF367BF0, 0xFF9755B3, 0xFF49AEE6, 0xFFE6E6E6,
                    0xFF198388, 0xFFEC0101, 0xFF47D4B9, 0xFFFF8A18, 0xFF277FFF, 0xFF962AC3, 0xFF05A1F7, 0xFFFFFFFF), 0xFFFFFFFF, it)
            }
            look == "lx:ubuntu" -> 0xFF300A24.also { set(tango, 0xFFFFFFFF, it) }
            look == "lx:debian" -> 0xFF1E2430.also { set(tango, 0xFFD3D7CF, it) }
            look.startsWith("lx:") -> 0xFF1E1E1E.also { set(tango, 0xFFD3D7CF, it) }
            // Windows Terminal's Campbell
            look.startsWith("win:") -> 0xFF0C0C0C.also {
                set(listOf(0xFF0C0C0C, 0xFFC50F1F, 0xFF13A10E, 0xFFC19C00, 0xFF0037DA, 0xFF881798, 0xFF3A96DD, 0xFFCCCCCC,
                    0xFF767676, 0xFFE74856, 0xFF16C60C, 0xFFF9F1A5, 0xFF3B78FF, 0xFFB4009E, 0xFF61D6D6, 0xFFF2F2F2), 0xFFCCCCCC, it)
            }
            else -> 0xFF000000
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
    val (scheme, bgInt) = remember(look) { PtyTerm.scheme(look) }
    val glass = com.umutk.pulse.T.id == "win11"
    val deskWin = com.umutk.pulse.extras.launcher.LocalDesktopWin.current
    DisposableEffect(deskWin, glass) { if (glass) deskWin?.glass = true; onDispose { if (glass) deskWin?.glass = false } }
    DisposableEffect(Unit) { com.umutk.pulse.ImeFree.on = true; onDispose { com.umutk.pulse.ImeFree.on = false } }
    val tabs = PtyTerm.tabs
    fun openTab(k: PtyTerm.Kind, cwd: String? = null) = PtyTerm.open(ctx, k, look, cwd) { t -> current = tabs.indexOf(t).coerceAtLeast(0) }
    LaunchedEffect(Unit) {
        // the Root Terminal of the Kali menus asks for a root tab
        if (TermSession.asRoot && Shell.root == true) { TermSession.asRoot = false; openTab(PtyTerm.Kind.ROOT) }
        else if (tabs.isEmpty()) openTab(PtyTerm.Kind.SH)
        runCatching { androidx.core.content.ContextCompat.startForegroundService(ctx, android.content.Intent(ctx, TermService::class.java)) }
    }
    // the last tab closed (exit): a new one opens, as a terminal window does
    LaunchedEffect(tabs.size) { if (tabs.isEmpty()) openTab(PtyTerm.Kind.SH) }
    val cur = tabs.getOrNull(current.coerceIn(0, (tabs.size - 1).coerceAtLeast(0)))
    val other = if (split) tabs.getOrNull(second)?.takeIf { it !== cur } else null

    val bg = Color(bgInt).copy(alpha = if (glass) .7f else 1f)
    val lx = look.removePrefix("lx:").takeIf { look.startsWith("lx:") }
    val fg = Color(0xFFE6E6E6)
    val bar = if (lx == "kali") Color(0xFF2B2E39) else Color(0x22FFFFFF)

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
    val canRoot = Shell.root == true
    val canShizuku = com.umutk.pulse.BuildConfig.ROOT_ALLOWED && Shell.shizukuOk()
    val canTermux = canRoot && TermuxBridge.installed(ctx)

    Column(Modifier.fillMaxSize().background(bg).imePadding()) {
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
                                item(tr("New Tab", "Yeni Sekme")) { openTab(PtyTerm.Kind.SH) }
                                item(tr("New Root Tab", "Yeni Root Sekmesi"), canRoot) { openTab(PtyTerm.Kind.ROOT) }
                                item(tr("New Shizuku Tab", "Yeni Shizuku Sekmesi"), canShizuku) { openTab(PtyTerm.Kind.SHIZUKU) }
                                item(tr("New Termux Tab", "Yeni Termux Sekmesi"), canTermux) { openTab(PtyTerm.Kind.TERMUX) }
                                item(tr("Close Tab", "Sekmeyi Kapat"), cur != null) { cur?.let { closeTab(it) } }
                            }
                            "actions" -> {
                                item(tr("Copy All", "Tümünü Kopyala")) { copyAll() }
                                item(tr("Paste", "Yapıştır"), cur != null) { cur?.let { PtyTerm.paste(ctx, it.session) } }
                                item(tr("Clear", "Temizle"), cur != null) { cur?.session?.let { it.reset(); it.write("\u000c") } }
                                item(if (split) tr("Close Split", "Bölmeyi Kapat") else tr("Split Terminal", "Uçbirimi Böl")) { doSplit() }
                                item(tr("Send Ctrl+C", "Ctrl+C Gönder"), cur != null) { cur?.session?.write("\u0003") }
                            }
                            "view" -> {
                                item(tr("Zoom In", "Yakınlaştır")) { setSize(sizeSp + 1) }
                                item(tr("Zoom Out", "Uzaklaştır")) { setSize(sizeSp - 1) }
                                item(if (xkeys) tr("Hide Extra Keys", "Ek Tuşları Gizle") else tr("Show Extra Keys", "Ek Tuşları Göster")) { xkeys = !xkeys; tp.edit().putBoolean("xkeys", xkeys).apply() }
                                item(tr("Classic Terminal", "Klasik Uçbirim")) { PtyTerm.setOn(ctx, false); TermSessionUi.classic = true }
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
        // Termux's extra keys
        if (xkeys) Column(Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp)) {
            listOf(listOf("ESC", "/", "-", "HOME", "↑", "END", "PGUP"), listOf("TAB", "CTRL", "ALT", "←", "↓", "→", "PGDN")).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { k ->
                        val on = (k == "CTRL" && keys.ctrl) || (k == "ALT" && keys.alt)
                        Box(Modifier.weight(1f).height(34.dp).padding(1.dp).clip(RoundedCornerShape(4.dp)).background(if (on) Color(0x553DDC84) else Color(0x22FFFFFF)).clickable { extraKey(k, keys, focused) }, contentAlignment = Alignment.Center) {
                            Text(k, color = if (on) Color(0xFF3DDC84) else fg, fontSize = if (k.length > 2) 11.sp else 15.sp, fontFamily = TermMono, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** Whether the old line-by-line terminal was chosen in this run (the terminal page shows it at once). */
internal object TermSessionUi { var classic by mutableStateOf(false) }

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
                override fun onCodePoint(codePoint: Int, ctrlDown: Boolean, session: TerminalSession?) = false
                override fun onEmulatorSet() {
                    v.mEmulator?.mColors?.setBase(scheme)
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
            setTypeface(typeface)
            setTextSize(textPx)
            tag = textPx
            attachSession(tab.session)
            PtyTerm.bind(tab.session, this)
            setOnFocusChangeListener { _, has -> if (has) focus(v) }
            post { requestFocus(); focus(v) }
        }
    }, update = { v ->
        if (v.attachSession(tab.session)) { PtyTerm.unbind(v); PtyTerm.bind(tab.session, v) }
        if (v.tag != textPx) { v.tag = textPx; v.setTextSize(textPx) }
    }, onRelease = { PtyTerm.unbind(it) })
}
