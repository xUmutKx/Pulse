package com.umutk.pulse.extras.aone

import com.umutk.pulse.Shell
import com.umutk.pulse.BuildConfig
import android.content.Context
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Res(val code: Int, val out: String, val err: String) {
    val ok get() = code == 0
}

object Root {
    @Volatile var available: Boolean? = null

    /** Runs [cmd] with su. The exit code, stdout and stderr are kept apart (Shell.runRoot mixes them), because callers read the output and go by the code. */
    fun execBlocking(cmd: String): Res = if (!BuildConfig.ROOT_ALLOWED) { available = false; Res(-1, "", "root") } else try {
        val p = ProcessBuilder(Shell.rootArgs(cmd)).start()
        runCatching { p.outputStream.close() }
        var err = ""
        val t = kotlin.concurrent.thread { err = runCatching { p.errorStream.bufferedReader().readText() }.getOrDefault("") }
        val out = p.inputStream.bufferedReader().readText()
        val code = p.waitFor(); t.join(2000)
        Res(code, out.trim(), err.trim())
    } catch (e: Exception) {
        available = false
        Res(-1, "", e.message ?: "su")
    }

    /** Hands over big output line by line, without collecting it. stderr is dropped, so a full pipe cannot stall the process. */
    suspend fun lines(cmd: String, onLine: (String) -> Unit): String = withContext(Dispatchers.IO) {
        if (!BuildConfig.ROOT_ALLOWED) return@withContext "root"
        try {
            val p = ProcessBuilder(Shell.rootArgs("{ $cmd\n} 2>/dev/null")).start()
            runCatching { p.outputStream.close() }
            p.inputStream.bufferedReader().useLines { s -> s.forEach(onLine) }
            val code = p.waitFor()
            if (code == 0) "" else "su: $code"
        } catch (e: Exception) { "su: ${e.message}" }
    }

    suspend fun exec(cmd: String): Res = withContext(Dispatchers.IO) { execBlocking(cmd) }

    suspend fun check(): Boolean {
        val r = exec("id")
        val ok = r.ok && r.out.contains("uid=0")
        available = ok
        return ok
    }

    /**
     * Komutu init'in mount alanında çalıştırır. Uygulamadan açılan su, Android'in veri izolasyonu yüzünden
     * başka uygulamaların /data/data klasörlerini göremeyebilir. Bu alanda /sdcard yerine /data/media/0 kullan.
     */
    fun global(cmd: String): String {
        val q = "'" + cmd.replace("'", "'\\''") + "'"
        return "if nsenter -t 1 -m -- sh -c true >/dev/null 2>&1; then nsenter -t 1 -m -- sh -c $q; else sh -c $q; fi"
    }

    /** resetprop (Magisk/KernelSU) varsa onu, yoksa setprop kullan. */
    fun prop(key: String, value: String) =
        "if command -v resetprop >/dev/null 2>&1; then resetprop $key $value; else setprop $key $value; fi"
}

enum class Ns { SYSTEM, SECURE, GLOBAL;
    val id get() = name.lowercase()
}

fun Context.readSetting(ns: Ns, key: String): String? = try {
    when (ns) {
        Ns.SYSTEM -> Settings.System.getString(contentResolver, key)
        Ns.SECURE -> Settings.Secure.getString(contentResolver, key)
        Ns.GLOBAL -> Settings.Global.getString(contentResolver, key)
    }
} catch (_: Exception) { null }

fun put(ns: Ns, key: String, value: String) = "settings put ${ns.id} $key '${value.replace("'", "'\\''")}'"
fun del(ns: Ns, key: String) = "settings delete ${ns.id} $key"
