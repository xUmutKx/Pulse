package com.umutk.pulse.features

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.extras.launcher.FlatRemixIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File

/**
 * Real Linux programs with windows (Mousepad, Thunar, GIMP, Firefox, a whole Xfce session ...) inside Pulse. They come from Termux's x11 repository into the
 * Linux environment ([LinuxEnv]) only when asked for. Their X server is TigerVNC's Xvnc, run in that environment with xfwm4 as the window manager, and Pulse
 * shows its screen and sends it the touch, mouse and keys through a small VNC client of its own ([Rfb]): no X code of any kind is in the APK.
 */
object LinuxX {
    const val PORT = 5901
    private var proc: Process? = null
    /** What is on the screen: "" single windows, "full" Termux's Xfce, "xfce"/"kde" Kali's own desktops ([KaliRoot.DESKS]). */
    var session by mutableStateOf(""); private set
    fun isKali(s: String) = s == "xfce" || s == "kde"
    fun ready(c: Context, s: String) = if (isKali(s)) KaliRoot.deskReady(c, KaliRoot.desk(s)) else serverInstalled(c) && (s != "full" || has(c, "xfce4-session"))

    private fun alive(p: Process?) = p != null && try { p.exitValue(); false } catch (_: IllegalThreadStateException) { true }

    fun running() = alive(proc)
    fun has(c: Context, bin: String) = File(LinuxEnv.prefix(c), "bin/$bin").isFile
    fun serverInstalled(c: Context) = has(c, "Xvnc") && has(c, "xfwm4")

    /** Installs [pkgs] from Termux's repositories (the x11 one switched on first); the exit code. */
    fun install(c: Context, pkgs: String, out: (String) -> Unit): Int =
        LinuxEnv.exec(c, "linux", "yes | pkg install -y x11-repo >/dev/null 2>&1; yes | pkg install -y $pkgs", out)

    /** Starts the X server at [w] × [h] (when it isn't running) with [what] ([session]) on it. */
    fun start(c: Context, w: Int, h: Int, what: String) {
        if (running() && what == session) return
        val was = running() && isKali(session); stop(c)
        if (was) Thread.sleep(1500) // the old server lets go of its port
        if (isKali(what)) { proc = KaliRoot.startDesk(c, KaliRoot.desk(what), w, h, PORT); session = what; return }
        val wm = if (what == "full") "dbus-launch --exit-with-session xfce4-session" else "xfwm4"
        val cmd = "rm -f \$PREFIX/tmp/.X1-lock \$PREFIX/tmp/.X11-unix/X1; " +
            "Xvnc :1 -geometry ${w}x${h} -depth 24 -SecurityTypes None -localhost -rfbport $PORT -AlwaysShared -ac & " +
            "sleep 2; export DISPLAY=:1; $wm & wait"
        proc = LinuxEnv.spawn(c, "linux", cmd)
        session = what
    }

    /** Runs [cmd] on the X server's screen. */
    fun launch(c: Context, cmd: String) { if (cmd.startsWith(KaliRoot.MARK)) { KaliRoot.spawn(c, cmd.removePrefix(KaliRoot.MARK), mapOf("DISPLAY" to ":1")); return }; LinuxEnv.spawn(c, "linux", "$cmd", mapOf("DISPLAY" to ":1")) }

    fun stop(c: Context) { val p = proc; proc = null; if (isKali(session)) KaliRoot.stopDesk(c, p) else p?.destroy() }

    /** The programs offered for one tap; anything else of Termux's repositories can be put in by name. */
    data class XApp(val pkg: String, val bin: String, val cmd: String, val en: String, val trName: String, val icon: String)

    val APPS = listOf(
        XApp("mousepad", "mousepad", "mousepad", "Mousepad (text editor)", "Mousepad (metin düzenleyici)", "editor"),
        XApp("thunar", "thunar", "thunar", "Thunar (file manager)", "Thunar (dosya yöneticisi)", "filemanager"),
        XApp("xfce4-terminal", "xfce4-terminal", "xfce4-terminal", "Xfce Terminal", "Xfce Uçbirimi", "terminal"),
        XApp("ristretto", "ristretto", "ristretto", "Ristretto (image viewer)", "Ristretto (resim görüntüleyici)", "gallery"),
        XApp("geany", "geany", "geany", "Geany (code editor)", "Geany (kod düzenleyici)", "code"),
        XApp("netsurf", "netsurf", "netsurf", "NetSurf (light web browser)", "NetSurf (hafif web tarayıcı)", "browser"),
        XApp("firefox", "firefox", "firefox", "Firefox", "Firefox", "browser"),
        XApp("gimp", "gimp", "gimp", "GIMP (image editor)", "GIMP (resim düzenleyici)", "paint"),
        XApp("inkscape", "inkscape", "inkscape", "Inkscape (vector drawing)", "Inkscape (vektör çizim)", "paint"),
        XApp("libreoffice", "libreoffice", "libreoffice", "LibreOffice", "LibreOffice", "documents"),
        XApp("mpv-x", "mpv", "mpv --player-operation-mode=pseudo-gui", "mpv (video player)", "mpv (video oynatıcı)", "videoapp"),
        // (Termux's x11 repository has no Wireshark or HexChat; these are all in it)
        XApp("chromium", "chromium-browser", "chromium-browser --no-sandbox", "Chromium", "Chromium", "chrome"),
        XApp("vlc-qt", "vlc", "vlc", "VLC media player", "VLC medya oynatıcı", "videoapp"),
        XApp("audacious", "audacious", "audacious", "Audacious (music player)", "Audacious (müzik çalar)", "musicapp"),
        XApp("audacity", "audacity", "audacity", "Audacity (sound editor)", "Audacity (ses düzenleyici)", "recorder"),
        XApp("krita", "krita", "krita", "Krita (painting)", "Krita (resim çizme)", "paint"),
        XApp("code-oss", "code-oss", "code-oss --no-sandbox", "Code - OSS (VS Code)", "Code - OSS (VS Code)", "code"),
        XApp("evince", "evince", "evince", "Document Viewer (PDF)", "Belge Görüntüleyici (PDF)", "reader"),
        XApp("qbittorrent", "qbittorrent", "qbittorrent", "qBittorrent", "qBittorrent", "downloads"),
        XApp("xfce4-taskmanager", "xfce4-taskmanager", "xfce4-taskmanager", "Task Manager", "Görev Yöneticisi", "sysmon"),
        XApp("galculator", "galculator", "galculator", "Galculator", "Galculator", "calculator"),
        XApp("qterminal", "qterminal", "qterminal", "QTerminal", "QTerminal", "terminal"),
    )
}

/** A VNC (RFB 3.8) client: the screen in 32-bit colour by the Raw and CopyRect encodings, and the pointer and keys back. */
/** A small VNC (RFB) viewer: Pulse's own X server, or another computer's VNC server (Files' Connect) with VNC's password check. */
internal class Rfb(private val port: Int, private val host: String = "127.0.0.1", private val password: String = "", private val onFrame: () -> Unit) {
    /** why the last [run] stopped, for the screen's message */
    @Volatile var error = ""
    @Volatile var w = 0; private set
    @Volatile var h = 0; private set
    @Volatile var bitmap: Bitmap? = null; private set
    @Volatile var alive = true
    private var px = IntArray(0)
    private var buf = ByteArray(0)
    private var sock: java.net.Socket? = null
    private var out: DataOutputStream? = null
    private val sender = java.util.concurrent.Executors.newSingleThreadExecutor()

    /** Connects (trying for [waitMs] while the server starts) and reads the screen until [close]; false when no server answered. */
    fun run(waitMs: Long): Boolean {
        val until = System.currentTimeMillis() + waitMs
        var s: java.net.Socket? = null
        while (alive && s == null) {
            s = runCatching { java.net.Socket().apply { connect(java.net.InetSocketAddress(host, port), 10_000) } }.onFailure { error = it.message.orEmpty() }.getOrNull()
            if (s == null) { if (System.currentTimeMillis() > until) return false; Thread.sleep(400) }
        }
        val so = s ?: return false
        sock = so
        try {
            val i = DataInputStream(so.getInputStream().buffered(1 shl 16))
            val o = DataOutputStream(so.getOutputStream().buffered()); out = o
            val ver = ByteArray(12); i.readFully(ver)
            val minor = String(ver, Charsets.ISO_8859_1).substring(8, 11).toIntOrNull() ?: 8
            val v38 = minor >= 8; val v37 = minor >= 7
            o.write((if (v38) "RFB 003.008\n" else if (v37) "RFB 003.007\n" else "RFB 003.003\n").toByteArray()); o.flush()
            val sec: Int
            if (v37) {
                val n = i.readUnsignedByte()
                if (n == 0) { error = String(ByteArray(i.readInt()).also { i.readFully(it) }); return false }
                val types = ByteArray(n).also { i.readFully(it) }.map { it.toInt() and 255 }
                sec = if (2 in types && password.isNotEmpty()) 2 else if (1 in types) 1 else if (2 in types) 2 else { error = "security $types"; return false }
                o.write(sec); o.flush()
            } else sec = i.readInt().also { if (it == 0) { error = String(ByteArray(i.readInt()).also { b -> i.readFully(b) }); return false } }
            if (sec == 2) { // VNC authentication: the challenge, DES-encrypted with the password (8 bytes, each byte's bits reversed)
                val ch = ByteArray(16); i.readFully(ch)
                val k = ByteArray(8); password.toByteArray(Charsets.ISO_8859_1).take(8).forEachIndexed { x, b -> k[x] = (Integer.reverse(b.toInt() and 255) ushr 24).toByte() }
                val key = javax.crypto.spec.SecretKeySpec(k + k + k, "DESede") // triple DES with one key three times is plain DES
                val ci = javax.crypto.Cipher.getInstance("DESede/ECB/NoPadding"); ci.init(javax.crypto.Cipher.ENCRYPT_MODE, key)
                o.write(ci.doFinal(ch)); o.flush()
            }
            if ((sec != 1 || v38) && i.readInt() != 0) {
                error = if (v38) runCatching { String(ByteArray(i.readInt()).also { i.readFully(it) }) }.getOrDefault("") else ""
                if (error.isEmpty()) error = com.umutk.pulse.tr("Wrong password", "Şifre yanlış")
                return false
            }
            o.write(1); o.flush() // shared
            resize(i.readUnsignedShort(), i.readUnsignedShort())
            i.readFully(ByteArray(16))
            i.readFully(ByteArray(i.readInt()))
            // 32 bits a pixel, little-endian, red 16 / green 8 / blue 0: an int of ARGB once the alpha is set
            o.write(byteArrayOf(0, 0, 0, 0, 32, 24, 0, 1, 0, 255.toByte(), 0, 255.toByte(), 0, 255.toByte(), 16, 8, 0, 0, 0, 0))
            o.write(byteArrayOf(2, 0)); o.writeShort(4); o.writeInt(1); o.writeInt(0); o.writeInt(-223); o.writeInt(-308)
            request(o, false)
            while (alive) {
                when (i.readUnsignedByte()) {
                    0 -> { val lw = w; val lh = h; update(i); onFrame(); request(o, lw == w && lh == h); ask() }
                    1 -> { i.readUnsignedByte(); i.readUnsignedShort(); val k = i.readUnsignedShort(); i.readFully(ByteArray(k * 6)) }
                    2 -> {}
                    3 -> { i.readFully(ByteArray(3)); val k = i.readInt(); val t = ByteArray(k); i.readFully(t); clip = String(t, Charsets.ISO_8859_1) }
                    else -> return true
                }
            }
        } catch (e: Exception) { error = e.message.orEmpty()
        } finally { close() }
        return true
    }

    /** The text last copied in the Linux programs. */
    @Volatile var clip = ""

    private fun request(o: DataOutputStream, inc: Boolean) = synchronized(o) {
        o.write(3); o.write(if (inc) 1 else 0); o.writeShort(0); o.writeShort(0); o.writeShort(w); o.writeShort(h); o.flush()
    }

    private fun resize(nw: Int, nh: Int) {
        w = nw; h = nh; px = IntArray(nw * nh)
        bitmap = Bitmap.createBitmap(nw.coerceAtLeast(1), nh.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    }

    private fun update(i: DataInputStream) {
        i.readUnsignedByte()
        val rects = i.readUnsignedShort()
        repeat(rects) {
            val x = i.readUnsignedShort(); val y = i.readUnsignedShort(); val rw = i.readUnsignedShort(); val rh = i.readUnsignedShort(); val enc = i.readInt()
            when (enc) {
                0 -> {
                    val len = rw * rh * 4
                    if (buf.size < len) buf = ByteArray(len)
                    i.readFully(buf, 0, len)
                    var k = 0
                    for (r in 0 until rh) {
                        var p = (y + r) * w + x
                        for (cx in 0 until rw) {
                            px[p++] = -0x1000000 or ((buf[k + 2].toInt() and 255) shl 16) or ((buf[k + 1].toInt() and 255) shl 8) or (buf[k].toInt() and 255)
                            k += 4
                        }
                    }
                    bitmap?.setPixels(px, y * w + x, w, x, y, rw, rh)
                }
                1 -> {
                    val sx = i.readUnsignedShort(); val sy = i.readUnsignedShort()
                    val tmp = IntArray(rw * rh)
                    for (r in 0 until rh) System.arraycopy(px, (sy + r) * w + sx, tmp, r * rw, rw)
                    for (r in 0 until rh) System.arraycopy(tmp, r * rw, px, (y + r) * w + x, rw)
                    bitmap?.setPixels(px, y * w + x, w, x, y, rw, rh)
                }
                -223 -> resize(rw, rh)
                -308 -> { // the screen's new size, or that this server lets it be set (x: who asked, y: 0 when it was done)
                    val n = i.readUnsignedByte(); i.readFully(ByteArray(3)); repeat(n) { k -> val id = i.readInt(); if (k == 0) screen = id; i.readFully(ByteArray(12)) }
                    canSize = true
                    if (!(x == 1 && y != 0) && (rw != w || rh != h)) resize(rw, rh)
                }
                else -> throw java.io.IOException("encoding $enc")
            }
        }
    }

    private var canSize = false
    private var screen = 0
    private var wantW = 0; private var wantH = 0
    /** Makes the server's screen [nw] × [nh] (the phone was turned, the window was resized), as soon as the server says it can. */
    fun size(nw: Int, nh: Int) { wantW = nw; wantH = nh; ask() }
    private fun ask() {
        val nw = wantW; val nh = wantH
        if (!canSize || nw == 0) return
        wantW = 0; if (nw == w && nh == h) return
        send { it.write(251); it.write(0); it.writeShort(nw); it.writeShort(nh); it.write(1); it.write(0); it.writeInt(screen); it.writeShort(0); it.writeShort(0); it.writeShort(nw); it.writeShort(nh); it.writeInt(0) }
    }

    private fun send(b: (DataOutputStream) -> Unit) {
        val o = out ?: return
        if (!alive) return
        runCatching { sender.execute { runCatching { synchronized(o) { b(o); o.flush() } } } }
    }

    /** The pointer at [x], [y] with the buttons of [mask] held (1 left, 2 middle, 4 right, 8 / 16 the wheel). */
    fun pointer(x: Int, y: Int, mask: Int) = send { it.write(5); it.write(mask); it.writeShort(x); it.writeShort(y) }

    fun click(x: Int, y: Int, button: Int) { pointer(x, y, 0); pointer(x, y, button); pointer(x, y, 0) }

    fun key(sym: Int, down: Boolean) = send { it.write(4); it.write(if (down) 1 else 0); it.writeShort(0); it.writeInt(sym) }

    fun tap(sym: Int) { key(sym, true); key(sym, false) }

    fun paste(text: String) = send { val b = text.toByteArray(Charsets.ISO_8859_1); it.write(6); it.write(ByteArray(3)); it.writeInt(b.size); it.write(b) }

    fun close() {
        alive = false
        runCatching { sock?.close() }
        sender.shutdown()
    }

    companion object {
        /** The X keysym of a character. */
        fun sym(ch: Char): Int = when (ch) {
            '\n' -> 0xff0d; '\t' -> 0xff09; '\b' -> 0xff08
            else -> if (ch.code < 0x100) ch.code else 0x01000000 + ch.code
        }

        /** The X keysym of an Android key that has no character, or 0. */
        fun special(code: Int): Int = when (code) {
            android.view.KeyEvent.KEYCODE_ENTER, android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> 0xff0d
            android.view.KeyEvent.KEYCODE_DEL -> 0xff08; android.view.KeyEvent.KEYCODE_FORWARD_DEL -> 0xffff
            android.view.KeyEvent.KEYCODE_TAB -> 0xff09; android.view.KeyEvent.KEYCODE_ESCAPE -> 0xff1b
            android.view.KeyEvent.KEYCODE_DPAD_LEFT -> 0xff51; android.view.KeyEvent.KEYCODE_DPAD_UP -> 0xff52
            android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> 0xff53; android.view.KeyEvent.KEYCODE_DPAD_DOWN -> 0xff54
            android.view.KeyEvent.KEYCODE_MOVE_HOME -> 0xff50; android.view.KeyEvent.KEYCODE_MOVE_END -> 0xff57
            android.view.KeyEvent.KEYCODE_PAGE_UP -> 0xff55; android.view.KeyEvent.KEYCODE_PAGE_DOWN -> 0xff56
            android.view.KeyEvent.KEYCODE_INSERT -> 0xff63
            android.view.KeyEvent.KEYCODE_SHIFT_LEFT -> 0xffe1; android.view.KeyEvent.KEYCODE_SHIFT_RIGHT -> 0xffe2
            android.view.KeyEvent.KEYCODE_CTRL_LEFT -> 0xffe3; android.view.KeyEvent.KEYCODE_CTRL_RIGHT -> 0xffe4
            android.view.KeyEvent.KEYCODE_ALT_LEFT -> 0xffe9; android.view.KeyEvent.KEYCODE_ALT_RIGHT -> 0xfe03
            android.view.KeyEvent.KEYCODE_META_LEFT -> 0xffeb; android.view.KeyEvent.KEYCODE_META_RIGHT -> 0xffec
            in android.view.KeyEvent.KEYCODE_F1..android.view.KeyEvent.KEYCODE_F12 -> 0xffbe + (code - android.view.KeyEvent.KEYCODE_F1)
            else -> 0
        }
    }
}

private val XBG = Color(0xFF0B0F14)
private val XBAR = Color(0xFF161B22)
private val XFG = Color(0xFFE6EDF3)
private val XDIM = Color(0xFF8B949E)
private val XACC = Color(0xFF2E9BD6)

@Composable
private fun XButton(label: String, on: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    Box(Modifier.padding(horizontal = 2.dp).clip(RoundedCornerShape(5.dp)).background(if (on) XACC else Color(0xFF21262D))
        .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp)) {
        Text(label, color = if (enabled) XFG else XDIM, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

/**
 * The window of the Linux programs: the list of programs to put in and open, and the X screen they open on. [apps] opens on the list.
 */
@Composable
fun LinuxXApp(apps: Boolean = false) {
    val ctx = LocalContext.current
    var envReady by remember { mutableStateOf(LinuxEnv.ready(ctx)) }
    var setup by remember { mutableStateOf(false) }
    var full by remember { mutableStateOf(pendingDesk?.also { pendingDesk = null } ?: LinuxX.session.ifEmpty { com.umutk.pulse.extras.launcher.LauncherPrefs.lxStr("x.session", "") }.let { if (pendingLaunch != null && !LinuxX.ready(ctx, it)) "" else it }) }
    var showApps by remember { mutableStateOf(apps || (!LinuxX.running() && (pendingLaunch == null || !LinuxX.ready(ctx, full)))) }
    var log by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    val main = remember { android.os.Handler(android.os.Looper.getMainLooper()) }

    fun work(pkgs: String, then: () -> Unit = {}) {
        if (busy) return
        busy = true; log = ""
        Thread {
            val code = try { LinuxX.install(ctx.applicationContext, pkgs) { l -> main.post { log = (log + l).takeLast(4000) } } }
                catch (e: Throwable) { main.post { log += (e.message ?: e.javaClass.simpleName) + "\n" }; 1 }
            main.post { busy = false; tick++; if (code == 0) then() }
        }.start()
    }

    // Kali's own desktop, out of Kali's repository (Kali and the Linux environment come first when they aren't there)
    fun desk(set: String = "") {
        if (busy) return
        busy = true; log = ""
        Thread {
            val ok = try { if (set.isEmpty()) KaliRoot.installDesk(ctx.applicationContext, KaliRoot.desk(full)) { l -> main.post { log = (log + l).takeLast(4000) } }
                else KaliRoot.installSet(ctx.applicationContext, KaliRoot.SETS.first { it.pkg == set }) { l -> main.post { log = (log + l).takeLast(4000) } } }
                catch (e: Throwable) { main.post { log += (e.message ?: e.javaClass.simpleName) + "\n" }; false }
            main.post { busy = false; envReady = LinuxEnv.ready(ctx); tick++; if (ok && set.isEmpty()) showApps = false }
        }.start()
    }

    if (setup) LinuxSetupDialog { ok -> setup = false; if (ok) envReady = true }

    Column(Modifier.fillMaxSize().background(XBG)) {
        Row(Modifier.fillMaxWidth().background(XBAR).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            XButton(tr("Programs", "Programlar"), on = showApps) { showApps = true }
            XButton(tr("Screen", "Ekran"), on = !showApps, enabled = envReady && LinuxX.ready(ctx, full)) { showApps = false }
            Spacer(Modifier.weight(1f))
            if (LinuxX.running()) XButton(tr("Shut down", "Kapat")) { LinuxX.stop(ctx.applicationContext); tick++; showApps = true }
        }
        when {
            !envReady && !LinuxX.isKali(full) -> Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(tr("Linux programs need the Linux environment first.", "Linux programları için önce Linux ortamı gerekiyor."), color = XFG, fontSize = 15.sp)
                Spacer(Modifier.height(12.dp))
                XButton(tr("Set up the Linux environment", "Linux ortamını kur"), on = true) { setup = true }
            }
            showApps -> XCatalog(tick, busy, log, full, onFull = { full = it; com.umutk.pulse.extras.launcher.LauncherPrefs.setLx(ctx, "x.session", it) },
                onBase = { if (LinuxX.isKali(full)) desk() else work(if (full == "full") "tigervnc xfwm4 xfce4" else "tigervnc xfwm4") },
                onInstall = { pkg -> if (LinuxX.isKali(full)) desk(pkg) else work(pkg) },
                onOpen = { cmd -> if (cmd != null) { pendingLaunch = cmd }; showApps = false })
            else -> XScreen(full)
        }
    }
}

/** A program to open on the X screen as soon as it is up. */
/** A program to start on the Linux screen once it is up (the store's Open sets it too). */
internal var pendingLaunch: String? = null

/** The desktop the Linux screen opens on next ([LinuxX.session]). */
internal var pendingDesk: String? = null

@Composable
private fun XCatalog(tick: Int, busy: Boolean, log: String, full: String, onFull: (String) -> Unit, onBase: () -> Unit, onInstall: (String) -> Unit, onOpen: (String?) -> Unit) {
    val ctx = LocalContext.current
    val base = remember(tick) { LinuxX.serverInstalled(ctx) }; val open = remember(tick, full) { LinuxX.ready(ctx, full) }; val kali = LinuxX.isKali(full)
    var name by remember { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
        item {
            Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                Text(tr("X screen", "X ekranı"), color = XFG, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(if (kali) KaliRoot.desk(full).let { it.label + " · " + tr("from Kali's repository", "Kali deposundan") + " · " + "%.1f GB".format(it.mb / 1000f) }
                    else tr("TigerVNC's X server with the Xfwm4 window manager, from Termux's repositories.", "Termux depolarından TigerVNC X sunucusu ve Xfwm4 pencere yöneticisi."), color = XDIM, fontSize = 13.sp)
                Row(Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                    KaliRoot.DESKS.forEach { d -> XButton(d.label, on = full == d.id, enabled = !busy) { onFull(d.id) } }
                    XButton(tr("Windows only", "Yalnız pencereler"), on = full == "", enabled = !busy) { onFull("") }
                    XButton("Xfce", on = full == "full", enabled = !busy) { onFull("full") }
                }
                Row(Modifier.padding(top = 8.dp)) {
                    if (!open) XButton(if (busy) tr("Installing …", "Kuruluyor …") else tr("Install", "Kur"), on = true, enabled = !busy) { onBase() }
                    else XButton(tr("Open the screen", "Ekranı aç"), on = true) { onOpen(null) }
                }
                if (log.isNotEmpty()) Text(log.lines().takeLast(6).joinToString("\n"), color = XDIM, fontSize = 11.sp, fontFamily = TermMono, modifier = Modifier.padding(top = 8.dp))
            }
        }
        // Kali's own sets of tools: the one an installed Kali comes with first
        if (kali) items(KaliRoot.SETS) { a ->
            val has = remember(tick, a.pkg) { KaliRoot.has(ctx, a.pkg) }
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                FlatRemixIcon(if (a.pkg.startsWith("kali-linux")) "kali" else "packages", 32.dp)
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(tr(a.en, a.trName), color = XFG, fontSize = 14.sp)
                    Text(a.pkg + " · " + a.size(), color = XDIM, fontSize = 12.sp, fontFamily = TermMono)
                }
                if (has) com.umutk.pulse.PIcon("check", XACC, 18.dp) else XButton(tr("Install", "Kur"), enabled = !busy) { onInstall(a.pkg) }
            }
        }
        if (!kali) items(LinuxX.APPS) { a ->
            val has = remember(tick, a.bin) { LinuxX.has(ctx, a.bin) }
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                FlatRemixIcon(a.icon, 32.dp)
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(tr(a.en, a.trName), color = XFG, fontSize = 14.sp)
                    Text(a.pkg, color = XDIM, fontSize = 12.sp, fontFamily = TermMono)
                }
                if (has) XButton(tr("Open", "Aç"), on = true, enabled = base) { onOpen(a.cmd) }
                else XButton(tr("Install", "Kur"), enabled = !busy && base) { onInstall(a.pkg) }
            }
        }
        if (!kali) item {
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(name, { name = it.trim() }, singleLine = true, textStyle = TextStyle(color = XFG, fontSize = 14.sp, fontFamily = TermMono), cursorBrush = SolidColor(XACC),
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(5.dp)).background(Color(0xFF21262D)).padding(10.dp),
                    decorationBox = { inner -> if (name.isEmpty()) Text(tr("Another package …", "Başka bir paket …"), color = XDIM, fontSize = 14.sp); inner() })
                XButton(tr("Install", "Kur"), enabled = !busy && base && name.isNotEmpty()) { onInstall(name) }
                XButton(tr("Open", "Aç"), enabled = base && name.isNotEmpty()) { onOpen(name) }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
internal fun RemoteDesktop(host: String, port: Int, password: String) = XScreen("", host, port, password)

@Composable
private fun XScreen(full: String, host: String? = null, vncPort: Int = 0, pass: String = "") {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    var frame by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    var ctrl by remember { mutableStateOf(false) }
    var alt by remember { mutableStateOf(false) }
    var kb by remember { mutableStateOf(false) }
    val main = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    val rfb = remember { if (host != null) Rfb(vncPort, host, pass) { main.post { frame++ } } else Rfb(LinuxX.PORT) { main.post { frame++ } } }
    val keys = remember { FocusRequester() }
    val typing = remember { FocusRequester() }
    val ime = LocalSoftwareKeyboardController.current
    DisposableEffect(rfb) { onDispose { rfb.close() } }

    fun press(sym: Int) {
        if (ctrl) rfb.key(0xffe3, true); if (alt) rfb.key(0xffe9, true)
        rfb.tap(sym)
        if (alt) rfb.key(0xffe9, false); if (ctrl) rfb.key(0xffe3, false)
        ctrl = false; alt = false
    }

    Column(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().background(Color.Black)) {
            // a desktop-sized X screen: the window's size, about one and a half times as many pixels as density points
            // (the short side has at least 720, and the shape is the window's own, upright and turned)
            val wdp = constraints.maxWidth / density.density; val hdp = constraints.maxHeight / density.density
            val by = maxOf(1.5f, 720f / minOf(wdp, hdp).coerceAtLeast(1f)).coerceAtMost(2560f / maxOf(wdp, hdp, 1f))
            val sw = (wdp * by).toInt().coerceAtLeast(320) and 0x7ffc; val sh = (hdp * by).toInt().coerceAtLeast(240) and 0x7ffc
            if (host == null) LaunchedEffect(sw, sh) { delay(350); rfb.size(sw, sh) }
            LaunchedEffect(Unit) {
                // nothing here may take Pulse down: a server that doesn't start shows as failed
                val ok = withContext(Dispatchers.IO) {
                    if (host != null) return@withContext runCatching { rfb.run(0) && rfb.w > 0 }.getOrDefault(false)
                    runCatching {
                        LinuxX.start(ctx.applicationContext, sw, sh, full)
                        pendingLaunch?.let { cmd -> pendingLaunch = null; Thread { Thread.sleep(2500); runCatching { LinuxX.launch(ctx.applicationContext, cmd) } }.start() }
                        rfb.run(if (LinuxX.isKali(full)) 60_000 else 25_000)
                    }.getOrDefault(false)
                }
                if (!ok) failed = true
            }
            val cw = constraints.maxWidth.toFloat(); val ch = constraints.maxHeight.toFloat()
            fun scale() = if (rfb.w == 0) 1f else minOf(cw / rfb.w, ch / rfb.h)
            fun at(o: Offset): Pair<Int, Int> {
                val s = scale(); val dx = (cw - rfb.w * s) / 2; val dy = (ch - rfb.h * s) / 2
                return ((o.x - dx) / s).toInt().coerceIn(0, (rfb.w - 1).coerceAtLeast(0)) to ((o.y - dy) / s).toInt().coerceIn(0, (rfb.h - 1).coerceAtLeast(0))
            }
            Canvas(Modifier.fillMaxSize()
                .onPreviewKeyEvent { e ->
                    val n = e.nativeKeyEvent
                    val sp = Rfb.special(n.keyCode)
                    val down = e.type == KeyEventType.KeyDown
                    if (sp != 0) { rfb.key(sp, down); true }
                    else {
                        val u = n.getUnicodeChar(n.metaState and (android.view.KeyEvent.META_CTRL_MASK or android.view.KeyEvent.META_ALT_MASK).inv())
                        if (u != 0) { rfb.key(Rfb.sym(u.toChar()), down); true } else false
                    }
                }
                .focusRequester(keys).focusable()
                .pointerInput(rfb, cw, ch) {
                    awaitPointerEventScope {
                        while (true) {
                            val e = awaitPointerEvent()
                            val c = e.changes.firstOrNull() ?: continue
                            if (c.type == PointerType.Mouse) {
                                var m = 0
                                if (e.buttons.isPrimaryPressed) m = m or 1
                                if (e.buttons.isTertiaryPressed) m = m or 2
                                if (e.buttons.isSecondaryPressed) m = m or 4
                                val (x, y) = at(c.position)
                                if (e.type == PointerEventType.Scroll) { val b = if (c.scrollDelta.y < 0) 8 else 16; rfb.pointer(x, y, m or b); rfb.pointer(x, y, m) }
                                else rfb.pointer(x, y, m)
                                if (e.type == PointerEventType.Press) runCatching { keys.requestFocus() }
                                c.consume(); continue
                            }
                            if (!c.pressed || c.previousPressed) continue
                            runCatching { keys.requestFocus() }
                            // a touch: a tap clicks, a held finger right-clicks, a drag drags with the left button, two fingers scroll
                            val start = c.position
                            var dragging = false; var long = false; var two = false; var wheel = 0f; var lastY = start.y
                            val slop = viewConfiguration.touchSlop
                            while (true) {
                                val ev = if (!dragging && !long && !two) withTimeoutOrNull(450) { awaitPointerEvent() } else awaitPointerEvent()
                                if (ev == null) { long = true; val (x, y) = at(start); rfb.click(x, y, 4); continue }
                                val p = ev.changes.first()
                                if (ev.changes.count { it.pressed } >= 2) {
                                    two = true
                                    wheel += p.position.y - lastY; lastY = p.position.y
                                    val (x, y) = at(p.position)
                                    while (wheel > 48) { wheel -= 48; rfb.pointer(x, y, 8); rfb.pointer(x, y, 0) }
                                    while (wheel < -48) { wheel += 48; rfb.pointer(x, y, 16); rfb.pointer(x, y, 0) }
                                    ev.changes.forEach { it.consume() }; continue
                                }
                                lastY = p.position.y
                                if (ev.changes.none { it.pressed }) {
                                    if (dragging) { val (x, y) = at(p.position); rfb.pointer(x, y, 0) }
                                    else if (!long && !two) { val (x, y) = at(start); rfb.click(x, y, 1) }
                                    break
                                }
                                if (!long && !two && (p.position - start).getDistance() > slop) {
                                    if (!dragging) { val (x, y) = at(start); rfb.pointer(x, y, 0); rfb.pointer(x, y, 1); dragging = true }
                                    val (x, y) = at(p.position); rfb.pointer(x, y, 1)
                                }
                                p.consume()
                            }
                        }
                    }
                }) {
                if (frame < 0) return@Canvas
                val b = rfb.bitmap
                if (b != null && rfb.w > 0) {
                    val s = scale()
                    val dw = (rfb.w * s).toInt(); val dh = (rfb.h * s).toInt()
                    drawImage(b.asImageBitmap(), IntOffset.Zero, IntSize(rfb.w, rfb.h), IntOffset(((cw - dw) / 2).toInt(), ((ch - dh) / 2).toInt()), IntSize(dw, dh))
                }
            }
            if (rfb.w == 0) Text(if (host != null) (if (failed) tr("Couldn't connect", "Bağlanılamadı") + rfb.error.let { if (it.isEmpty()) "" else ": $it" } else tr("Connecting to $host …", "$host adresine bağlanılıyor …"))
                else if (failed) tr("The X server didn't start.", "X sunucusu başlamadı.") else tr("Starting the X server …", "X sunucusu başlıyor …"),
                color = XDIM, fontSize = 14.sp, modifier = Modifier.align(Alignment.Center))
            // the soft keyboard types into an invisible field; what it types is sent on as keys
            var field by remember { mutableStateOf(TextFieldValue("  ", TextRange(2))) }
            BasicTextField(field, { v ->
                val old = field.text; val new = v.text
                var k = 0; while (k < old.length && k < new.length && old[k] == new[k]) k++
                repeat(old.length - k) { rfb.tap(0xff08) }
                new.substring(k).forEach { press(Rfb.sym(it)) }
                field = TextFieldValue("  ", TextRange(2))
            }, keyboardOptions = KeyboardOptions(autoCorrect = false, keyboardType = KeyboardType.Password),
                modifier = Modifier.size(1.dp).alpha(0f).focusRequester(typing).align(Alignment.BottomStart))
        }
        Row(Modifier.fillMaxWidth().background(XBAR).horizontalScroll(rememberScrollState()).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            XButton(tr("Keyboard", "Klavye"), on = kb) {
                kb = !kb
                if (kb) { runCatching { typing.requestFocus() }; ime?.show() } else { ime?.hide(); runCatching { keys.requestFocus() } }
            }
            XButton("Esc") { press(0xff1b) }
            XButton("Tab") { press(0xff09) }
            XButton("Ctrl", on = ctrl) { ctrl = !ctrl }
            XButton("Alt", on = alt) { alt = !alt }
            XButton("←") { press(0xff51) }; XButton("↑") { press(0xff52) }; XButton("↓") { press(0xff54) }; XButton("→") { press(0xff53) }
            XButton(tr("Paste", "Yapıştır")) {
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                cm.primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString()?.let { rfb.paste(it) }
            }
            XButton(tr("Copy", "Kopyala"), enabled = true) {
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                if (rfb.clip.isNotEmpty()) cm.setPrimaryClip(android.content.ClipData.newPlainText("Linux", rfb.clip))
            }
            Spacer(Modifier.width(8.dp))
        }
    }
}
