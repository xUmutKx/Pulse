package com.umutk.pulse.features

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Cfg
import com.umutk.pulse.ExtraLookControl
import com.umutk.pulse.ExtraLookIcon
import com.umutk.pulse.LocalExtraLook
import com.umutk.pulse.LookHost
import com.umutk.pulse.MainActivity
import com.umutk.pulse.Opt
import com.umutk.pulse.PButton
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.tr

/** The look of the share window, kept apart from Pulse's own: an outside app that shares a link gets a window like an extra app, Material until another is picked. */
object ShareLook {
    private fun p(c: Context) = c.getSharedPreferences("share_download", Context.MODE_PRIVATE)
    fun get(c: Context): String = p(c).getString("look", "material") ?: "material"
    fun set(c: Context, id: String) { p(c).edit().putString("look", id).apply() }
}

/**
 * A link shared to Pulse from a browser or any app: a small window over that app (a bottom sheet in Material / AMOLED, a Windows dialog box in the
 * Windows looks) instead of opening Pulse. A file link downloads at once on "Download"; a web page is read for its download links first.
 */
class ShareDownloadActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Cfg.load(this); Opt.load(this)
        // a shared text (SEND), or a stream opened from another app (VIEW with the link as its data)
        val raw = if (intent.action == Intent.ACTION_VIEW) intent.dataString.orEmpty() else intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        val url = Regex("(?:https?://|magnet:\\?)\\S+", RegexOption.IGNORE_CASE).find(raw)?.value
        if (url == null) { finish(); return }
        setContent {
            val ctx = LocalContext.current
            var look by remember { mutableStateOf(ShareLook.get(ctx)) }
            val control = remember(look) { ExtraLookControl(look) { look = it; ShareLook.set(ctx, it) } }
            CompositionLocalProvider(LocalExtraLook provides control) {
                LookHost(transparent = true, lookId = look) { _ -> ShareUi(url, look, stream = intent.action == Intent.ACTION_VIEW) { finish() } }
            }
        }
    }
}

@Composable
private fun ShareUi(url: String, look: String, stream: Boolean = false, close: () -> Unit) {
    val ctx = LocalContext.current
    // a stream opened from a player app ("external player" in Stremio and the like) is a file to take as it is: the window shows its Download button at once, without
    // asking the stream's server first (a torrent or relay server can take a long while to answer, and the window stayed empty meanwhile)
    val found by produceState<LinkFinder.Result?>(null, url) { value = if (stream) LinkFinder.Result.Direct else LinkFinder.find(url) }
    var chosen by remember { mutableStateOf<String?>(null) }
    val target = chosen ?: if (found is LinkFinder.Result.Direct || found is LinkFinder.Result.Failed) url else null
    // the window stays open after "Download": it shows the download's progress until it is done; tapping outside or Back closes it
    var started by remember { mutableStateOf<String?>(null) }
    val tasks by Downloads.tasks.collectAsState()
    val task = started?.let { s -> tasks.lastOrNull { it.url == s } }
    fun download() {
        val t = target ?: return
        Downloads.add(ctx, t)
        started = t
        Toast.makeText(ctx, tr("Download started", "İndirme başladı"), Toast.LENGTH_SHORT).show()
    }
    val progressBlock: @Composable () -> Unit = {
        val tk = task
        if (tk != null) {
            val total = tk.total.collectAsState().value
            val done = tk.done.collectAsState().value
            val st = tk.state.collectAsState().value
            val speed = tk.speed.collectAsState().value
            val frac = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
            val label = when (st) {
                DlState.DONE -> tr("Done", "Bitti")
                DlState.FAILED -> tr("Failed", "Başarısız")
                DlState.PAUSED -> tr("Paused", "Duraklatıldı")
                // the speed shows while the download runs
                else -> (if (total > 0) "${(frac * 100).toInt()}%" else tr("Downloading…", "İndiriliyor…")) + (if (speed > 0) " · " + speedText(speed) else "")
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, color = T.sub, fontSize = 12.sp)
                Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(T.sub.copy(alpha = .25f))) {
                    Box(Modifier.fillMaxWidth(if (st == DlState.DONE) 1f else frac).height(3.dp).background(T.accent))
                }
            }
        }
    }
    var askCancel by remember { mutableStateOf(false) }
    if (askCancel) com.umutk.pulse.PDialog(
        title = tr("Cancel the download?", "İndirme iptal edilsin mi?"),
        text = tr("The file that is part way is removed.", "Yarım kalan dosya silinir."),
        confirm = tr("Cancel download", "İndirmeyi iptal et"),
        onConfirm = { askCancel = false; task?.let { Downloads.remove(it) }; close() },
        onDismiss = { askCancel = false },
    )
    // the link in an outside player (the app chooser); a stream plays there, the download stays here
    fun openPlayer() {
        val i = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(target ?: url), "video/*").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(Intent.createChooser(i, tr("Open with", "Birlikte aç")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { Toast.makeText(ctx, tr("No player found", "Oynatıcı bulunamadı"), Toast.LENGTH_SHORT).show() }
    }
    fun openPulse() { Downloads.wanted = true; ctx.startActivity(Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); close() }
    val body: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(Uri.parse(url).host.orEmpty(), color = T.sub, fontSize = 12.sp, maxLines = 1)
            when (val r = found) {
                null -> Text(tr("Looking for the download…", "İndirme aranıyor…"), color = T.text, fontSize = 14.sp)
                is LinkFinder.Result.Direct, is LinkFinder.Result.Failed ->
                    Text(if (url.startsWith("magnet:", ignoreCase = true)) magnetParam(url, "dn") ?: tr("Magnet link", "Magnet bağlantısı") else Uri.decode(url.substringBefore('?').substringAfterLast('/')).ifBlank { url }, color = T.text, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                is LinkFinder.Result.None -> Text(tr("No download link found on that page", "Bu sayfada indirme bağlantısı bulunamadı"), color = T.text, fontSize = 14.sp)
                is LinkFinder.Result.Found -> LazyColumn(Modifier.heightIn(max = 260.dp)) {
                    items(r.links.distinct(), key = { it }) { l ->
                        val on = chosen == l
                        Column(Modifier.fillMaxWidth().background(if (on) T.accent.copy(alpha = .18f) else androidx.compose.ui.graphics.Color.Transparent).clickable { chosen = l }.padding(vertical = 7.dp, horizontal = 4.dp)) {
                            Text(Uri.decode(l.substringBefore('?').substringAfterLast('/')).ifBlank { l }, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(Uri.parse(l).host.orEmpty(), color = T.sub, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
    if (look.startsWith("win")) {
        // the Windows looks get a Windows dialog box
        val finishedWin = task?.state?.value == DlState.DONE
        WinAlert(onDismissRequest = close, title = { Text(tr("Download", "İndir")) }, text = { body(); progressBlock() }, containerColor = if (T.dark) androidx.compose.ui.graphics.Color.Black else null,
            confirmButton = { if (finishedWin) PButton(tr("Open", "Aç")) { openPulse() } else PButton(tr("Download", "İndir")) { if (started == null) download() } },
            dismissButton = { Row { PButton(tr("Open Pulse", "Pulse'u aç")) { openPulse() }; Spacer(Modifier.padding(4.dp)); PButton(tr("Cancel", "İptal")) { if (task?.state?.value == DlState.RUNNING || task?.state?.value == DlState.PAUSED) askCancel = true else close() } } })
    } else {
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = .35f)).clickable(onClick = close), contentAlignment = Alignment.BottomCenter) {
            // AMOLED and every dark look: the sheet is pure black (#000000); the buttons keep their dark grey fill
            val sheet = if (look == "amoled" || T.dark) androidx.compose.ui.graphics.Color.Black else T.bg
            Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().clip26().background(sheet).clickable(enabled = false) {}.navigationBarsPadding().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Download", "İndir"), color = T.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                }
                body()
                // Cancel, then Open Pulse (only once the file is downloaded), and Download at the right end; the labels are never cut
                val finished = task?.state?.value == DlState.DONE
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    PButton(tr("Cancel", "İptal"), Modifier.weight(1f), compact = true) {
                        // a download that is still running asks first; it is removed only when the person confirms
                        val running = task?.let { it.state.value == DlState.RUNNING || it.state.value == DlState.PAUSED } == true
                        if (running) askCancel = true else close()
                    }
                    // the download button becomes Open once the file is downloaded
                    if (finished) PButton(tr("Open", "Aç"), Modifier.weight(1f), compact = true) { openPulse() }
                    else PButton(tr("Download", "İndir"), Modifier.weight(1f), compact = true) { if (started == null) download() }
                }
                // the progress is a thin line at the very bottom
                progressBlock()
            }
        }
    }
}

/** A download speed for the window: KB/s or MB/s. */
private fun speedText(b: Long): String = when {
    b >= 1_048_576 -> "%.1f MB/s".format(b / 1_048_576.0)
    b >= 1024 -> "%.0f KB/s".format(b / 1024.0)
    else -> "$b B/s"
}

private fun Modifier.clip26() = this.then(Modifier.clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)))
