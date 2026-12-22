package com.umutk.pulse.extras.keyboard

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognitionService
import android.speech.SpeechRecognizer
import com.umutk.pulse.Shell

/**
 * The speech engines of the phone, best first: Samsung's own with root, then Google's, then whatever else is installed.
 * Pulse's own recognition service is never one of them: Android asks for it when Pulse is the assistant, and it only hands the work on to these.
 */
object SpeechEngines {
    @Volatile private var rooted: Boolean? = null

    private fun samsung(p: String) = p.startsWith("com.samsung.") || p.startsWith("com.sec.")

    /** Samsung's dictation engine of the phone, or null. */
    fun samsungEngine(c: Context): ComponentName? = pick(runCatching { c.packageManager.queryIntentServices(Intent(RecognitionService.SERVICE_INTERFACE), 0) }.getOrDefault(emptyList())
        .mapNotNull { it.serviceInfo }.filter { it.exported && samsung(it.packageName) }.map { ComponentName(it.packageName, it.name) })
    private fun pick(list: List<ComponentName>) = list.filterNot { it.className.contains("wake", true) }
        .minByOrNull { if (it.className.contains("dictation", true) || it.className.contains("voiceinput", true) || it.packageName.contains("voiceinput", true)) 0 else 1 } ?: list.firstOrNull()

    /** Root: Samsung's engine becomes the phone's own default, so every other app that listens uses it too. */
    private fun makeDefault(c: Context, found: List<ComponentName>) {
        val best = pick(found) ?: return
        val now = runCatching { android.provider.Settings.Secure.getString(c.contentResolver, "voice_recognition_service") }.getOrNull()
        if (now?.let { ComponentName.unflattenFromString(it) } != best) Shell.runRoot("settings put secure voice_recognition_service '${best.flattenToString()}'")
    }

    /** Not on the main thread: root is asked once. A null entry stands for Android's own on-device recogniser (Android 12+). */
    fun order(c: Context): List<ComponentName?> {
        val root = rooted ?: runCatching { Shell.root == true || Shell.runRoot("id").contains("uid=0") }.getOrDefault(false).also { rooted = it }
        val pm = c.packageManager; val ask = Intent(RecognitionService.SERVICE_INTERFACE)
        fun found(flags: Int) = runCatching { pm.queryIntentServices(ask, flags) }.getOrDefault(emptyList()).mapNotNull { it.serviceInfo }
            .filter { it.packageName != c.packageName && it.exported }.map { ComponentName(it.packageName, it.name) }
        var all = found(0)
        if (root) {
            // Samsung's engine is often switched off, or was never given the microphone
            if (all.none { samsung(it.packageName) }) {
                @Suppress("DEPRECATION") val off = found(PackageManager.MATCH_DISABLED_COMPONENTS or PackageManager.MATCH_DISABLED_UNTIL_USED_COMPONENTS).filter { samsung(it.packageName) }
                if (off.isNotEmpty()) { off.forEach { Shell.runRoot("pm enable ${it.packageName}; pm enable '${it.flattenToString()}'") }; all = found(0) }
            }
            all.filter { samsung(it.packageName) }.forEach { if (pm.checkPermission(Manifest.permission.RECORD_AUDIO, it.packageName) != PackageManager.PERMISSION_GRANTED) Shell.runRoot("pm grant ${it.packageName} android.permission.RECORD_AUDIO") }
        }
        fun rank(n: ComponentName) = when {
            samsung(n.packageName) -> if (root) 0 else 3
            n.packageName == "com.google.android.googlequicksearchbox" -> 1
            n.packageName.startsWith("com.google.") -> 2
            else -> 4
        }
        if (root) makeDefault(c, all.filter { samsung(it.packageName) })
        val out = ArrayList<ComponentName?>(all.sortedBy { rank(it) })
        if (Build.VERSION.SDK_INT >= 31 && runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(c) }.getOrDefault(false)) out.add(null)
        return out
    }
}

/**
 * One dictation: the engines of [engines] are tried in turn. One that does not open the microphone within a moment, or fails before anything was
 * understood, gives way to the next; only when none is left does [to] get the error. Main thread only.
 */
class SpeechRun(private val c: Context, private val engines: List<ComponentName?>, private val intent: Intent, private val to: RecognitionListener) {
    private val main = Handler(Looper.getMainLooper())
    private var rec: SpeechRecognizer? = null
    private var turn = 0; private var stopped = false; private var over = false; private var lastError = SpeechRecognizer.ERROR_CLIENT

    fun start() = next(0)
    /** No more listening: what was said until now still comes as the result. */
    fun stop() { stopped = true; runCatching { rec?.stopListening() }; val t = turn; main.postDelayed({ if (t == turn && !over) finish { to.onError(SpeechRecognizer.ERROR_NO_MATCH) } }, 5000) }
    fun cancel() { over = true; turn++; drop() }

    private fun drop() { val r = rec ?: return; rec = null; runCatching { r.cancel() }; runCatching { r.destroy() } }
    private fun finish(tell: () -> Unit) { if (over) return; over = true; turn++; main.post { drop() }; tell() }

    private fun next(i: Int) {
        if (over) return
        val me = ++turn; drop()
        if (stopped || i >= engines.size) { finish { to.onError(if (stopped) SpeechRecognizer.ERROR_NO_MATCH else lastError) }; return }
        val r = runCatching { val e = engines[i]; if (e != null) SpeechRecognizer.createSpeechRecognizer(c, e) else if (Build.VERSION.SDK_INT >= 31) SpeechRecognizer.createOnDeviceSpeechRecognizer(c) else null }.getOrNull()
        if (r == null) { next(i + 1); return }
        rec = r; var ready = false; var heard = false
        fun on(f: () -> Unit) { if (me == turn && !over) f() }
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) = on { ready = true; to.onReadyForSpeech(p) }
            override fun onBeginningOfSpeech() = on { ready = true; to.onBeginningOfSpeech() }
            override fun onRmsChanged(v: Float) = on { to.onRmsChanged(v) }
            override fun onBufferReceived(b: ByteArray?) = on { to.onBufferReceived(b) }
            override fun onEndOfSpeech() = on { to.onEndOfSpeech(); main.postDelayed({ on { lastError = SpeechRecognizer.ERROR_SERVER; next(i + 1) } }, 9000) }
            override fun onError(e: Int) = on {
                // it listened and nothing was said: an answer, not a fault of the engine
                if (ready && (e == SpeechRecognizer.ERROR_NO_MATCH || e == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) || heard) finish { to.onError(e) }
                else { lastError = e; main.post { on { next(i + 1) } } }
            }
            override fun onResults(b: Bundle?) = on { finish { to.onResults(b) } }
            override fun onPartialResults(b: Bundle?) = on { if (!b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().isNullOrBlank()) heard = true; to.onPartialResults(b) }
            override fun onEvent(t: Int, b: Bundle?) = on { to.onEvent(t, b) }
        })
        if (runCatching { r.startListening(intent) }.isFailure) { next(i + 1); return }
        main.postDelayed({ on { if (!ready) next(i + 1) } }, 2500)
    }
}

/** Asks for the microphone (or for reading SMS codes) on behalf of the keyboard (a keyboard cannot ask by itself); refused for good, it opens Pulse's page in the settings. */
class MicAskActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (Build.VERSION.SDK_INT < 23) finish() else if (b == null) requestPermissions(if (sms) arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS) else arrayOf(Manifest.permission.RECORD_AUDIO), 1)
    }
    /** Asked for the codes in new SMS instead of the microphone. */
    private val sms get() = intent?.getBooleanExtra("sms", false) == true
    override fun onRequestPermissionsResult(code: Int, names: Array<out String>, got: IntArray) {
        super.onRequestPermissionsResult(code, names, got)
        if (got.firstOrNull() == PackageManager.PERMISSION_DENIED && !shouldShowRequestPermissionRationale(if (sms) Manifest.permission.READ_SMS else Manifest.permission.RECORD_AUDIO))
            runCatching { startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:$packageName"))) }
        finish()
    }
}
