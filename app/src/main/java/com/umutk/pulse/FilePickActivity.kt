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
        // Pulse's picker in place of the phone's own one is on by default (root); the Files settings switch turns it off
        if (BuildConfig.ROOT_ALLOWED) com.umutk.pulse.features.PickerTakeover.autoOnce(this)
        com.umutk.pulse.features.PickerTakeover.cover(this)
        // the picker is Pulse Files: it wears the Files look (AMOLED pure black included), set before the first frame
        com.umutk.pulse.features.FilesLook.load(this)
        val look = com.umutk.pulse.features.FilesLook.theme
        val night = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        paintWindow(look == "amoled" || Look.mode == "dark" || (Look.mode != "light" && night), look == "amoled", Themes.firstOrNull { it.id == look })
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        val act = intent?.action.orEmpty()
        // the photo picker's own request (PICK_IMAGES) as well, once Pulse stands in for it: more than one when the app allows it
        val photos = act == "android.provider.action.PICK_IMAGES"
        val many = intent?.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false) == true || (photos && (intent?.getIntExtra("android.provider.extra.PICK_IMAGES_MAX", 1) ?: 1) > 1)
        // what the asking app wants: a folder (open document tree), a new file to write (create document), or files to read
        val mode = when (act) {
            Intent.ACTION_OPEN_DOCUMENT_TREE -> "folder"
            Intent.ACTION_CREATE_DOCUMENT -> "save"
            else -> if (many) "multi" else "open"
        }
        // the kinds the app asks for: the list it gives (EXTRA_MIME_TYPES), else the one type of the request
        val mimes = (intent?.getStringArrayExtra(Intent.EXTRA_MIME_TYPES)?.toList()?.takeIf { it.isNotEmpty() } ?: listOfNotNull(intent?.type))
            .filter { it.isNotBlank() && it != "*/*" }.ifEmpty { if (photos) listOf("image/*", "video/*") else emptyList() }
        // the name a new file is offered with: "report" asked as a PDF is "report.pdf", as the phone's own picker names it
        val title = intent?.getStringExtra(Intent.EXTRA_TITLE).orEmpty().let { t ->
            val ext = intent?.type?.let { android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
            if (mode != "save" || t.isBlank() || ext == null || t.substringAfterLast('.', "").isNotEmpty() && android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(t.substringAfterLast('.').lowercase(java.util.Locale.ROOT)) == intent?.type) t
            else "$t.$ext"
        }
        // another app asking for a file gets Pulse's own picker screen (the one Pulse's tools use): it opened on the Files home before,
        // which could not hand a file back and closed itself
        setContent {
            LookHost(transparent = false, lookId = look.takeIf { it != "app" }) { th ->
                androidx.compose.foundation.layout.Box(
                    androidx.compose.ui.Modifier.fillMaxSize().background(th.bg).statusBarsPadding().navigationBarsPadding().displayCutoutPadding()
                ) {
                    // the picker wears the icons of its own look: the coloured pictures only in Windows 11, whatever icon style Pulse itself is set to
                    val colour = look == "win11" && com.umutk.pulse.features.FilesLook.colourIcons
                    androidx.compose.runtime.CompositionLocalProvider(LocalIconStyleOverride provides (if (colour) "colour" else "line"), LocalFluentIcons provides colour) { PickerBody(mode, if (mode == "save") emptyList() else mimes, title, onCancel = { cancel() }, direct = if (act == Intent.ACTION_OPEN_DOCUMENT) null else { r -> setResult(RESULT_OK, r); finish() }) { files ->
                        when (mode) {
                            "folder" -> files.firstOrNull()?.takeIf { it.isDirectory }?.let { deliverTree(it) }
                            "save" -> files.firstOrNull()?.let { deliver(it, write = true) }
                            else -> {
                                val real = files.filter { it.isFile }
                                if (real.isEmpty()) return@PickerBody
                                if (many) deliverAll(real) else deliver(real[0], write = act == Intent.ACTION_OPEN_DOCUMENT)
                            }
                        }
                    } }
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

    /**
     * The address a file is handed back with: the documents provider's (the kind the phone's own picker hands out, which an app may keep and write)
     * when this app has it, else FileProvider's.
     */
    private fun uriOf(f: File) = PulseDocs.uriOf(this, f) ?: runCatching { FileProvider.getUriForFile(this, "$packageName.files", f) }.getOrNull()

    /** Read for every answer; write and keep (persistable) for the document actions, as the phone's own picker grants them. */
    private fun grants(write: Boolean): Int {
        var g = Intent.FLAG_GRANT_READ_URI_PERMISSION
        if (write) g = g or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        if (intent?.action == Intent.ACTION_OPEN_DOCUMENT || intent?.action == Intent.ACTION_CREATE_DOCUMENT || intent?.action == Intent.ACTION_OPEN_DOCUMENT_TREE)
            g = g or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
        return g
    }

    private fun deliverAll(l: List<File>) {
        val uris = l.mapNotNull { uriOf(it) }
        if (uris.isEmpty()) return
        val out = Intent().setData(uris[0]).addFlags(grants(intent?.action == Intent.ACTION_OPEN_DOCUMENT))
        val clip = ClipData.newRawUri(l[0].name, uris[0]); uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
        out.clipData = clip
        setResult(RESULT_OK, out)
        finish()
    }

    private fun deliver(f: File, write: Boolean = false) {
        val uri = uriOf(f) ?: return
        val out = Intent().setData(uri).addFlags(grants(write))
        out.clipData = ClipData.newRawUri(f.name, uri)
        setResult(RESULT_OK, out)
        finish()
    }

    /** A folder for an app that asked for one (open document tree): the folder and everything under it, to read, write and keep. */
    private fun deliverTree(dir: File) {
        val uri = PulseDocs.treeOf(this, dir) ?: run { cancel(); return }
        setResult(RESULT_OK, Intent().setData(uri).addFlags(grants(true) or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION))
        finish()
    }
}
