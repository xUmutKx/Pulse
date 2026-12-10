package com.umutk.pulse.features

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.webkit.WebView
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Shell
import com.umutk.pulse.T
import com.umutk.pulse.tr

/**
 * The WebView engine of the phone. Android lets an app use only the phone's one WebView (no app can pick its own), so the browser and the music
 * player run on Thorium WebView by making it the phone's WebView: with Shizuku or root at once, otherwise in Developer options.
 */
object WebEngine {
    /** The package of the WebView in use now. */
    fun current(): String = runCatching { WebView.getCurrentWebViewPackage()?.packageName }.getOrNull().orEmpty()

    /** An installed Thorium WebView (its package has "thorium" and "webview" in it, or any Thorium package as a fallback). */
    fun thorium(c: Context): String? {
        val pkgs = runCatching { c.packageManager.getInstalledPackages(0).map { it.packageName } }.getOrDefault(emptyList())
        return pkgs.firstOrNull { it.contains("thorium", true) && it.contains("webview", true) } ?: pkgs.firstOrNull { it.contains("thorium", true) }
    }

    fun use(c: Context, pkg: String) {
        Thread {
            val out = runCatching { Shell.run("cmd webviewupdate set-webview-implementation $pkg") }.getOrDefault("")
            val ok = out.contains("Success", true) || current() == pkg
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                if (ok) Toast.makeText(c, tr("Thorium WebView is on; reopen the page", "Thorium WebView açık; sayfayı yeniden aç"), Toast.LENGTH_LONG).show()
                else {
                    Toast.makeText(c, tr("Pick Thorium under WebView implementation", "WebView uygulaması altında Thorium'u seç"), Toast.LENGTH_LONG).show()
                    runCatching { c.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            }
        }.start()
    }
}

/** A row for the settings of the browser and the music player: the engine in use, and Thorium when it is installed. */
@Composable
fun WebEngineRow() {
    val ctx = LocalContext.current
    val th = remember { WebEngine.thorium(ctx) }
    var cur by remember { mutableStateOf(WebEngine.current()) }
    Column(Modifier.fillMaxWidth().clickable(enabled = th != null && th != cur) { th?.let { WebEngine.use(ctx, it); cur = WebEngine.current() } }) {
        Text(tr("Web engine", "Web motoru") + ": " + (if (cur.contains("thorium", true)) "Thorium" else if (cur.isEmpty()) "-" else cur.substringAfterLast('.')), color = T.text, fontSize = 15.sp)
        if (th != null && th != cur) Text(tr("Use Thorium WebView", "Thorium WebView kullan"), color = com.umutk.pulse.Look.accent, fontSize = 12.sp)
    }
}
