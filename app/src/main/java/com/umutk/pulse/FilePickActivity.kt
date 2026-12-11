package com.umutk.pulse

import android.content.ClipData
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.core.content.FileProvider
import java.io.File

/**
 * Pulse Files as the file picker of other apps ("choose a file" to upload or attach): Pulse's own picker screen in the Files look, and a tap on a file hands it back.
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
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        val many = intent?.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false) == true
        // the kinds the app asks for: the list it gives (EXTRA_MIME_TYPES), else the one type of the request
        val mimes = (intent?.getStringArrayExtra(Intent.EXTRA_MIME_TYPES)?.toList()?.takeIf { it.isNotEmpty() } ?: listOfNotNull(intent?.type))
            .filter { it.isNotBlank() && it != "*/*" }
        // another app asking for a file gets Pulse's own picker screen (the one Pulse's tools use): it opened on the Files home before,
        // which could not hand a file back and closed itself
        setContent {
            LookHost(transparent = false, lookId = look.takeIf { it != "app" }) { th ->
                androidx.compose.foundation.layout.Box(
                    androidx.compose.ui.Modifier.fillMaxSize().background(th.bg).statusBarsPadding().navigationBarsPadding().displayCutoutPadding()
                ) {
                    PickerBody(if (many) "multi" else "open", mimes, "", onCancel = { cancel() }) { files ->
                        val real = files.filter { it.isFile }
                        if (real.isEmpty()) return@PickerBody
                        if (many) deliverAll(real) else deliver(real[0])
                    }
                }
            }
        }
    }

    /** Closing the picker (back at the top, or the window's close button) gives the asking app "nothing picked", never a half-closed window. */
    fun cancel() { setResult(RESULT_CANCELED); finish() }

    // a picker left for over a minute comes back on the Recent files, not in the folder it was left in
    override fun onStart() {
        super.onStart()
        if (System.currentTimeMillis() - leftAt > STALE_MS) com.umutk.pulse.files.home.FilesHomeNav.pickHome = true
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
