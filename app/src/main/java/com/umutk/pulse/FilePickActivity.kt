package com.umutk.pulse

import android.content.ClipData
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.content.FileProvider
import java.io.File

/**
 * Pulse Files as the file picker of other apps ("choose a file" to upload or attach): the same Files page, and a tap on a file hands it back.
 * Android shows it beside its own picker; "Always" makes it the one that opens.
 */
class FilePickActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Cfg.load(this); Opt.load(this)
        // the picker is Pulse Files: it wears the Files look (AMOLED pure black included), set before the first frame
        com.umutk.pulse.features.FilesLook.load(this)
        val look = com.umutk.pulse.features.FilesLook.theme
        val night = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        paintWindow(look == "amoled" || Look.mode == "dark" || (Look.mode != "light" && night), look == "amoled", Themes.firstOrNull { it.id == look })
        setContent {
            LookHost(transparent = false, lookId = look.takeIf { it != "app" }) {
                CompositionLocalProvider(
                    com.umutk.pulse.features.LocalFilePick provides { f: File -> deliver(f) },
                    // an app that takes several files: a long press starts a selection and the check sends them all
                    com.umutk.pulse.features.LocalFilePickMany provides (if (intent?.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false) == true) { l: List<File> -> deliverAll(l) } else { l: List<File> -> l.firstOrNull()?.let { deliver(it) } }),
                    com.umutk.pulse.features.LocalPickAny provides true,
                    // the kinds the app asks for: the list it gives (EXTRA_MIME_TYPES), else the one type of the request
                    com.umutk.pulse.features.LocalPickMime provides (intent?.getStringArrayExtra(Intent.EXTRA_MIME_TYPES)?.takeIf { it.isNotEmpty() }?.joinToString(",") ?: intent?.type),
                ) { com.umutk.pulse.features.FilesPage() }
            }
        }
    }

    /** Closing the picker (back at the top, or the window's close button) gives the asking app "nothing picked", never a half-closed window. */
    fun cancel() { setResult(RESULT_CANCELED); finish() }

    // a picker left for over a minute comes back on the Recent files, not in the folder it was left in
    override fun onStart() {
        super.onStart()
        if (System.currentTimeMillis() - leftAt > STALE_MS) com.umutk.pulse.files.home.FilesHomeNav.openRecent = true
    }
    override fun onStop() { super.onStop(); leftAt = System.currentTimeMillis(); AppLookGuard.leave(this) }
    override fun onDestroy() { super.onDestroy(); leftAt = System.currentTimeMillis() }

    companion object {
        const val STALE_MS = 60_000L
        /** When a picker was last left (0 = never in this process: the first one opens on the Recent files). */
        @Volatile var leftAt = 0L
    }

    private fun deliverAll(l: List<File>) {
        val uris = l.mapNotNull { runCatching { FileProvider.getUriForFile(this, "$packageName.files", it) }.getOrNull() }
        if (uris.isEmpty()) return
        val out = Intent().setData(uris[0]).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val clip = ClipData.newRawUri(l[0].name, uris[0]); uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
        out.clipData = clip
        setResult(RESULT_OK, out)
        finish()
    }

    private fun deliver(f: File) {
        val uri = runCatching { FileProvider.getUriForFile(this, "$packageName.files", f) }.getOrNull() ?: return
        val out = Intent().setData(uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        out.clipData = ClipData.newRawUri(f.name, uri)
        setResult(RESULT_OK, out)
        finish()
    }
}
