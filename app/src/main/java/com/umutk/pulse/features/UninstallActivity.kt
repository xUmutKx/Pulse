package com.umutk.pulse.features

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LookHost
import com.umutk.pulse.PButton
import com.umutk.pulse.Shell
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.tr

/**
 * The uninstaller, like the installer: an app asked to be removed (from any launcher or app list, or several at once through
 * [EXTRA_PACKAGES]) shows its icon, name, version and size; Uninstall removes it silently with root or Shizuku, else through the system.
 */
class UninstallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pkgs = (intent.getStringArrayListExtra(EXTRA_PACKAGES) ?: arrayListOf()).apply { intent.data?.schemeSpecificPart?.takeIf { it.isNotBlank() }?.let { if (it !in this) add(it) } }
            .filter { runCatching { packageManager.getPackageInfo(it, 0) }.isSuccess }
        if (pkgs.isEmpty()) { finish(); return }
        setContent {
            // the dialog follows the launcher it was asked from: a Windows launcher (W11, 10, 7 ...) shows a Windows window, any other (Supernova ...) plain AMOLED black
            val lookId = remember { runCatching { com.umutk.pulse.extras.launcher.LauncherPrefs.load(this@UninstallActivity); com.umutk.pulse.extras.launcher.LauncherPrefs.look }.getOrDefault("")
                .let { if (it in com.umutk.pulse.extras.launcher.WINDOWS_LOOKS) it.removeSuffix("black") else "amoled" } }
            LookHost(lookId = lookId) {
                var busy by remember { mutableStateOf(false) }
                WinAlert(onDismissRequest = { if (!busy) finish() },
                    title = { Text(if (pkgs.size == 1) tr("Uninstall", "Kaldır") else tr("Uninstall ${pkgs.size} apps", "${pkgs.size} uygulamayı kaldır")) },
                    text = {
                        Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            pkgs.forEach { p ->
                                val info = remember(p) { runCatching { packageManager.getPackageInfo(p, 0) }.getOrNull() }
                                val ai = info?.applicationInfo
                                val icon = remember(p) { runCatching { packageManager.getApplicationIcon(p).let { d -> android.graphics.Bitmap.createBitmap(96, 96, android.graphics.Bitmap.Config.ARGB_8888).also { b -> val c = android.graphics.Canvas(b); d.setBounds(0, 0, 96, 96); d.draw(c) } }.asImageBitmap() }.getOrNull() }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (icon != null) Image(icon, null, Modifier.size(40.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(ai?.loadLabel(packageManager)?.toString() ?: p, color = T.text, fontSize = 15.sp)
                                        val size = ai?.sourceDir?.let { java.io.File(it).length() } ?: 0L
                                        Text(listOfNotNull(info?.versionName, if (size > 0) android.text.format.Formatter.formatShortFileSize(this@UninstallActivity, size) else null).joinToString(" · "), color = T.sub, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        PButton(if (busy) tr("Uninstalling…", "Kaldırılıyor…") else tr("Uninstall", "Kaldır"), Modifier.padding(4.dp)) {
                            if (busy) return@PButton
                            busy = true
                            Thread {
                                // root or Shizuku: silent, one after the other; the rest goes to the system's own confirmation
                                val silent = Shell.shizukuOk() || Shell.root == true
                                val left = pkgs.filterNot { p -> silent && Shell.run("pm uninstall --user 0 $p").contains("Success") }
                                runOnUiThread {
                                    val n = pkgs.size - left.size
                                    if (n > 0) Toast.makeText(this, tr("$n uninstalled", "$n kaldırıldı"), Toast.LENGTH_SHORT).show()
                                    if (left.isNotEmpty()) runCatching {
                                        startActivities(left.map { p -> Intent(Intent.ACTION_DELETE, Uri.parse("package:$p")).setPackage(systemUninstaller()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }.reversed().toTypedArray())
                                    }
                                    finish()
                                }
                            }.start()
                        }
                    },
                    dismissButton = { PButton(tr("Cancel", "İptal"), Modifier.padding(4.dp)) { if (!busy) finish() } })
            }
        }
    }

    /** The phone's own package installer, so the handed-on request does not come back here. */
    private fun systemUninstaller(): String? = runCatching {
        packageManager.queryIntentActivities(Intent(Intent.ACTION_DELETE, Uri.parse("package:android")), 0)
            .map { it.activityInfo.packageName }.firstOrNull { it != packageName }
    }.getOrNull()

    companion object { const val EXTRA_PACKAGES = "com.umutk.pulse.UNINSTALL_PACKAGES" }
}
