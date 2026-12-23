package com.umutk.pulse.extras.ai

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.os.Build
import android.os.IBinder
import android.util.Base64
import android.view.Surface

/**
 * Run as the shell user through app_process (root or Shizuku starts it, see [AiScreens]): it owns a screen nobody sees, where Pulse AI works while the
 * person keeps using theirs. Android lets only the shell user make a display that other apps may open on. The idea (an agent on a hidden display of its
 * own) is from Buddy (Apache-2.0); the way the display is made follows scrcpy (Apache-2.0). The code is Pulse's own.
 *
 * In (stdin), each answered with one line:
 *   N w h dpi     a new display             -> D id   (or E why)
 *   S             a picture of it           -> P base64 JPEG (P alone when nothing was drawn yet)
 *   C base64      a shell command           -> R base64 of its output
 *   Q             quit (the display goes with it)
 */
object AiScreenServer {
    private class ShellContext(base: Context) : ContextWrapper(base) {
        override fun getPackageName() = "com.android.shell"
        override fun getOpPackageName() = "com.android.shell"
        override fun getApplicationContext(): Context = this
        override fun createPackageContext(packageName: String?, flags: Int): Context = this
        @androidx.annotation.RequiresApi(31)
        override fun getAttributionSource(): android.content.AttributionSource = android.content.AttributionSource.Builder(2000).setPackageName("com.android.shell").build()
    }

    private var reader: ImageReader? = null
    private var display: VirtualDisplay? = null
    private var last: ByteArray? = null
    private val out = java.io.PrintStream(java.io.FileOutputStream(java.io.FileDescriptor.out), false)

    private fun say(s: String) { out.print(s.replace('\n', ' ') + "\n"); out.flush() }

    @JvmStatic fun main(args: Array<String>) {
        runCatching { @Suppress("DEPRECATION") android.os.Looper.prepareMainLooper() }
        say("L ready uid=${android.os.Process.myUid()}")
        val r = System.`in`.bufferedReader()
        while (true) {
            val line = (runCatching { r.readLine() }.getOrNull() ?: break).trim()
            if (line == "Q") break
            val p = line.split(' ')
            runCatching {
                when (p[0]) {
                    "N" -> { make(p[1].toInt(), p[2].toInt(), p[3].toInt()); say("D ${display!!.display.displayId}") }
                    "S" -> say("P " + (shot()?.let { Base64.encodeToString(it, Base64.NO_WRAP) } ?: ""))
                    "C" -> say("R " + Base64.encodeToString(sh(String(Base64.decode(p[1], Base64.NO_WRAP))).toByteArray(), Base64.NO_WRAP))
                    else -> say("E ?")
                }
            }.onFailure { t -> say("E " + (generateSequence(t) { it.cause }.last().toString())) }
        }
        runCatching { display?.release() }
        System.exit(0)
    }

    private fun sh(cmd: String): String {
        val p = ProcessBuilder("sh", "-c", cmd).redirectErrorStream(true).start()
        runCatching { p.outputStream.close() }
        val s = p.inputStream.bufferedReader().readText()
        p.waitFor()
        return s.take(20_000)
    }

    /** A context of the system that says it is the shell's (the display manager checks the package against the user id). */
    private fun context(): Context {
        val cls = Class.forName("android.app.ActivityThread")
        val at = cls.getDeclaredConstructor().apply { isAccessible = true }.newInstance()
        cls.getDeclaredField("sCurrentActivityThread").apply { isAccessible = true }.set(null, at)
        runCatching { cls.getDeclaredField("mSystemThread").apply { isAccessible = true }.setBoolean(at, true) }
        if (Build.VERSION.SDK_INT >= 31) runCatching {
            val cc = Class.forName("android.app.ConfigurationController")
            val internal = Class.forName("android.app.ActivityThreadInternal")
            cls.getDeclaredField("mConfigurationController").apply { isAccessible = true }
                .set(at, cc.getDeclaredConstructor(internal).apply { isAccessible = true }.newInstance(at))
        }
        return ShellContext(cls.getDeclaredMethod("getSystemContext").apply { isAccessible = true }.invoke(at) as Context)
    }

    private fun make(w: Int, h: Int, dpi: Int) {
        display?.release(); reader?.close(); last = null
        val rd = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 3)
        // public, own content only, takes touches, its apps go when it goes, with the system's decorations
        var flags = (1 shl 0) or (1 shl 1) or (1 shl 3) or (1 shl 6) or (1 shl 8) or (1 shl 9)
        // trusted, a group of its own, never locked, no touch sounds; and (14+) a focus of its own, so the person's keyboard stays theirs
        if (Build.VERSION.SDK_INT >= 33) flags = flags or (1 shl 10) or (1 shl 11) or (1 shl 12) or (1 shl 13)
        if (Build.VERSION.SDK_INT >= 34) flags = flags or (1 shl 14) or (1 shl 15)
        val dm = DisplayManager::class.java.getDeclaredConstructor(Context::class.java).apply { isAccessible = true }.newInstance(context())
        val vd = dm.createVirtualDisplay("Pulse AI", w, h, dpi, rd.surface as Surface, flags) ?: throw IllegalStateException("no display")
        reader = rd; display = vd
        runCatching { hideKeyboard(vd.display.displayId) }
    }

    /** The on-screen keyboard never opens for this display (Android would show it on the person's own screen). */
    private fun hideKeyboard(id: Int) {
        val sm = Class.forName("android.os.ServiceManager")
        val b = sm.getMethod("getService", String::class.java).invoke(null, "window") as IBinder
        val wm = Class.forName("android.view.IWindowManager\$Stub").getMethod("asInterface", IBinder::class.java).invoke(null, b)!!
        if (Build.VERSION.SDK_INT >= 31) wm.javaClass.getMethod("setDisplayImePolicy", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType).invoke(wm, id, 2)
        else wm.javaClass.getMethod("setShouldShowIme", Int::class.javaPrimitiveType, Boolean::class.javaPrimitiveType).invoke(wm, id, false)
    }

    /** The display as a JPEG at most 1024 pixels tall; the picture before it when nothing moved since. */
    private fun shot(): ByteArray? {
        val img = reader?.acquireLatestImage() ?: return last
        img.use {
            val pl = it.planes[0]
            val wide = pl.rowStride / pl.pixelStride
            val full = Bitmap.createBitmap(wide, it.height, Bitmap.Config.ARGB_8888)
            full.copyPixelsFromBuffer(pl.buffer)
            val k = (1024f / maxOf(it.width, it.height)).coerceAtMost(1f)
            val cut = Bitmap.createBitmap(full, 0, 0, it.width, it.height)
            val small = Bitmap.createScaledBitmap(cut, (it.width * k).toInt(), (it.height * k).toInt(), true)
            val b = java.io.ByteArrayOutputStream()
            small.compress(Bitmap.CompressFormat.JPEG, 72, b)
            last = b.toByteArray()
        }
        return last
    }
}
