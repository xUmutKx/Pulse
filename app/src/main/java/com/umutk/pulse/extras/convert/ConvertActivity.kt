package com.umutk.pulse.extras.convert

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.Modifier
import androidx.core.content.IntentCompat
import com.umutk.pulse.Cfg
import com.umutk.pulse.LookHost
import com.umutk.pulse.Opt
import java.io.File

/** "Converter" in the system's Share list and in Files: any file, or many of different kinds at once. */
class ConvertActivity : ComponentActivity() {
    private lateinit var run: ConvRun

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Cfg.load(this); Opt.load(this)
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        // the manifest keeps this page out of the overview; a conversion that runs belongs there
        runCatching { getSystemService(android.app.ActivityManager::class.java).appTasks.forEach { if (it.taskInfo?.let { i -> if (android.os.Build.VERSION.SDK_INT >= 29) i.taskId else @Suppress("DEPRECATION") i.id } == taskId) it.setExcludeFromRecents(false) } }
        // from the notification, or after the system closed the page: the same files as before
        val back = (if (intent?.getBooleanExtra(RUN, false) == true || savedInstanceState != null && ConvRun.last?.busy == true) ConvRun.last else null)?.also { shown?.get()?.takeIf { a -> a !== this && a.run === it }?.finish() }
        run = back ?: ConvRun(if (intent?.getBooleanExtra(RUN, false) == true) emptyList() else runCatching { incoming() }.getOrDefault(emptyList()))
        shown = java.lang.ref.WeakReference(this)
        // what an earlier run left in the cache (results of shared files are kept there while the page is open)
        val old = System.currentTimeMillis() - 24 * 3600_000L
        Thread { File(cacheDir, "convert").listFiles()?.filter { it.lastModified() < old && ConvRun.last?.busy != true }?.forEach { it.deleteRecursively() } }.start()
        setContent {
            LookHost { th ->
                Box(Modifier.fillMaxSize().background(th.bg).statusBarsPadding().navigationBarsPadding().displayCutoutPadding()) { ConverterPage(run) { finish() } }
            }
        }
    }

    private fun incoming(): List<ConvItem> {
        val i = intent ?: return emptyList()
        val uris = when (i.action) {
            Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(i, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            else -> listOfNotNull(IntentCompat.getParcelableExtra(i, Intent.EXTRA_STREAM, Uri::class.java))
        }
        val files = i.getStringArrayListExtra(PATHS).orEmpty().map { Uri.fromFile(File(it)) }
        // every app can open this page, so a path into Pulse's own private data is not taken from any of them
        val own = File(applicationInfo.dataDir).canonicalPath + "/"
        val list = (files + uris).filter { u -> u.scheme != "file" || !File(u.path.orEmpty()).canonicalPath.let { it.startsWith(own) || it.startsWith("/data/") } }.map { convItem(this, it) }
        if (list.isNotEmpty()) return list
        // a text without a file is a file of its own
        val text = i.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.takeIf { it.isNotBlank() } ?: return emptyList()
        val f = File(File(cacheDir, "convert").apply { mkdirs() }, "text_${System.currentTimeMillis()}.txt")
        f.writeText(text)
        return listOf(ConvItem("text.txt", f.length(), null, androidx.core.content.FileProvider.getUriForFile(this, "$packageName.files", f)))
    }

    companion object {
        private const val PATHS = "paths"
        const val RUN = "run"
        private var shown: java.lang.ref.WeakReference<ConvertActivity>? = null
        fun open(c: Context, files: List<File>) {
            c.startActivity(Intent(c, ConvertActivity::class.java).putStringArrayListExtra(PATHS, ArrayList(files.map { it.path })).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
