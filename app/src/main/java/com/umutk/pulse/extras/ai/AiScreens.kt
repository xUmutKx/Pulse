package com.umutk.pulse.extras.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.umutk.pulse.BuildConfig
import com.umutk.pulse.Shell
import com.umutk.pulse.tr
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/** The app's side of [AiScreenServer]: the hidden screen Pulse AI works on in the background. Every call waits: off the main thread. */
object AiScreens {
    private var proc: Process? = null
    private val answers = LinkedBlockingQueue<String>()
    @Volatile var display = -1; private set
    @Volatile private var usedAt = 0L
    /** The newest picture of the hidden screen, shown in the chat while the agent works there. */
    var picture by mutableStateOf<Bitmap?>(null); private set

    /** Reading a second screen needs Android 11; making one needs root or Shizuku. */
    fun possible(): Boolean = BuildConfig.ROOT_ALLOWED && Build.VERSION.SDK_INT >= 30 && (Shell.root == true || Shell.shizukuOk() || runCatching { Shell.detectRoot() }.getOrDefault(false))

    @Synchronized private fun call(line: String, waitMs: Long = 20_000): String? {
        val p = proc ?: return null
        answers.clear()
        if (runCatching { p.outputStream.apply { write((line + "\n").toByteArray()); flush() } }.isFailure) { close(); return null }
        usedAt = System.currentTimeMillis()
        return answers.poll(waitMs, TimeUnit.MILLISECONDS)
    }

    /** The hidden screen's display id, made when there is none; an exception says why it cannot be. */
    @Synchronized fun ensure(c: Context): Int {
        if (display > 0 && proc?.isAlive == true) return display
        close()
        if (!possible()) throw IllegalStateException(tr("The hidden screen needs root or Shizuku, and Android 11", "Gizli ekran için root ya da Shizuku ve Android 11 gerek"))
        val shizuku = Shell.shizukuOk()
        val p = if (shizuku) rikka.shizuku.Shizuku.newProcess(arrayOf("sh"), null, null) else ProcessBuilder(com.umutk.pulse.Shell.su).redirectErrorStream(true).start()
        if (shizuku) Thread { runCatching { val b = ByteArray(512); val i = p.errorStream; while (i.read(b) >= 0) { } } }.apply { isDaemon = true }.start()
        val run = "CLASSPATH='${c.applicationInfo.sourceDir}' exec app_process /system/bin ${AiScreenServer::class.java.name}"
        // the display must belong to the shell user, also when root starts it
        runCatching { p.outputStream.apply { write("if [ \"\$(id -u)\" = 0 ]; then exec su 2000 -c \"$run\"; else $run; fi\n".toByteArray()); flush() } }
        proc = p
        val ready = java.util.concurrent.CountDownLatch(1)
        Thread {
            runCatching {
                p.inputStream.bufferedReader().forEachLine { l ->
                    if (l.startsWith("L ready")) ready.countDown()
                    else if (l.length > 1 && l[0] in "DPRE" && l[1] == ' ' || l == "P") answers.offer(l)
                }
            }
            ready.countDown()
            if (proc === p) { proc = null; display = -1; picture = null }
        }.apply { isDaemon = true }.start()
        if (!ready.await(15, TimeUnit.SECONDS) || proc == null) { close(); throw IllegalStateException(tr("The hidden screen did not start", "Gizli ekran başlamadı")) }
        val dm = c.resources.displayMetrics
        val r = call("N ${dm.widthPixels} ${dm.heightPixels} ${dm.densityDpi}")
        display = r?.takeIf { it.startsWith("D ") }?.substring(2)?.trim()?.toIntOrNull() ?: -1
        if (display <= 0) { close(); throw IllegalStateException(tr("The hidden screen could not be made", "Gizli ekran oluşturulamadı") + (r?.let { ": " + it.drop(2).take(160) } ?: "")) }
        return display
    }

    /** A shell command as the shell user. */
    fun sh(cmd: String): String = call("C " + Base64.encodeToString(cmd.toByteArray(), Base64.NO_WRAP), 40_000)?.takeIf { it.startsWith("R ") }
        ?.let { runCatching { String(Base64.decode(it.substring(2), Base64.NO_WRAP)) }.getOrDefault("") }.orEmpty()

    /** A picture of the hidden screen (JPEG). */
    fun shot(): ByteArray? {
        val b = call("S")?.takeIf { it.startsWith("P ") && it.length > 2 }?.let { runCatching { Base64.decode(it.substring(2), Base64.NO_WRAP) }.getOrNull() } ?: return null
        picture = runCatching { BitmapFactory.decodeByteArray(b, 0, b.size) }.getOrNull()
        return b
    }

    /** Closes the screen (and the apps on it) when it was not used for [ms]. */
    fun closeIdle(ms: Long) { if (proc != null && System.currentTimeMillis() - usedAt >= ms) close() }

    @Synchronized fun close() {
        val p = proc; proc = null; display = -1; picture = null
        if (p != null) Thread { runCatching { p.outputStream.apply { write("Q\n".toByteArray()); flush(); close() } }; Thread.sleep(400); runCatching { p.destroy() } }.start()
    }
}
