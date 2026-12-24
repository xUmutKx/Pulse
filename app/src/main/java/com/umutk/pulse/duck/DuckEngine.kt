package com.umutk.pulse.duck

import android.app.Application
import android.content.Context
import android.os.Build

/**
 * Duck Detector (eltavine/Duck-Detector-Refactoring, Apache 2.0) inside Pulse's Root manager: it only scans and reports.
 * The SDK is not in the repository: the build workflow makes its AAR into duck-sdk/repository, and only then is src/duck
 * (the real engine) compiled in (app/build.gradle.kts). Without it the engine is absent and the page says so.
 */
interface DuckEngine {
    val total: Int
    /** Runs every detector once; [onEach] is called as each one finishes. */
    suspend fun scan(c: Context, onEach: (DuckItem) -> Unit)
}

enum class DuckLevel { DANGER, WARNING, CLEAR, SUPPORT, ERROR }

class DuckItem(val id: String, val title: String, val level: DuckLevel, val verdict: String, val facts: List<Pair<String, String>>, val blocks: List<Pair<String, List<String>>>)

/** The SDK needs Android 10. */
val duckSupported: Boolean get() = Build.VERSION.SDK_INT >= 29

/** The engine of this build, or null when Duck Detector was not built in. */
val duckEngine: DuckEngine? by lazy {
    if (!duckSupported) null
    else runCatching { Class.forName("com.umutk.pulse.duck.DuckEngineImpl").getDeclaredConstructor().newInstance() as DuckEngine }.getOrNull()
}

private val duckProcesses = setOf("helper_probe", "zygote_next_probe", "duck_startup_normal", "duck_startup_isolated", "ptrace_io", "zygisk_fd_detector", "ksu_timing", "srcu_timing", "heap_residue")

/** A short-lived helper process of the scan (Application runs there too): nothing of Pulse may start in it, an isolated one cannot even read Pulse's files. */
fun isDuckProcess(processName: String): Boolean =
    (Build.VERSION.SDK_INT >= 28 && android.os.Process.isIsolated()) || processName.substringAfter(':', "") in duckProcesses
