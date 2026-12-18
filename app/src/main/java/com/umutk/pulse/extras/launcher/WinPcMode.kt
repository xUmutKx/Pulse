package com.umutk.pulse.extras.launcher

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.tr
import com.umutk.pulse.extras.blackout.Privilege
import java.io.File
import java.util.Properties

/**
 * PC mode: the whole phone screen is the desktop, as on a computer. The launcher hides both system bars (a swipe from the edge brings them back for a moment), can keep the
 * screen turned, and with the lock screen on it shows the look's own lock and sign-in screens every time the screen goes off, over the phone's lock screen; the phone's
 * own lock (PIN, fingerprint) still comes after it when it has one. Kept in a small file of its own: the accessibility service (main process) reads it too.
 * Root or Shizuku are not needed for any of this; they only open the extras of the system (apps of the phone in windows, the desktop on a second screen).
 */
object PcMode {
    var on by mutableStateOf(false)
    var lock by mutableStateOf(false)
    var landscape by mutableStateOf(false)
    /** The look in use when the launcher last showed: the service only brings the lock up on a desktop look. */
    private var look = ""

    private fun file(c: Context) = File(c.filesDir, "pc_mode.properties")

    fun load(c: Context) {
        val p = Properties()
        runCatching { file(c).inputStream().use { p.load(it) } }
        on = p.getProperty("on") == "1"; lock = p.getProperty("lock") == "1"; landscape = p.getProperty("land") == "1"; look = p.getProperty("look", "")
    }

    fun save(c: Context) {
        val p = Properties()
        p.setProperty("on", if (on) "1" else "0"); p.setProperty("lock", if (lock) "1" else "0"); p.setProperty("land", if (landscape) "1" else "0"); p.setProperty("look", look)
        runCatching { val f = file(c); val t = File(f.path + ".tmp"); t.outputStream().use { p.store(it, null) }; t.renameTo(f) }
    }

    /** True when PC mode is on for [lookId] (a desktop look: Windows or Linux). */
    fun active(lookId: String) = on && lookId in WINDOWED_LOOKS

    /** Called by the launcher each time it comes up, after its own insets and orientation (see LauncherActivity.enter). */
    fun apply(a: Activity, lookId: String) {
        load(a)
        if (look != lookId) { look = lookId; save(a) }
        val pc = active(lookId)
        WindowInsetsControllerCompat(a.window, a.window.decorView).apply {
            if (pc) hide(WindowInsetsCompat.Type.systemBars()) else show(WindowInsetsCompat.Type.navigationBars())
        }
        if (pc && landscape) a.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val over = pc && lock && lookId in WINDOWED_LOOKS
        if (Build.VERSION.SDK_INT >= 27) a.setShowWhenLocked(over)
        else @Suppress("DEPRECATION") if (over) a.window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED) else a.window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
    }

    /** The screen went off (from the accessibility service): with the lock screen on, the desktop comes up locked, so the next look at the phone is the look's lock screen. */
    fun onScreenOff(c: Context) {
        load(c)
        if (!(active(look) && lock)) return
        if (!isHome(c)) return
        runCatching {
            c.startActivity(Intent(c, LauncherActivity::class.java).putExtra("pclock", true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_NO_ANIMATION))
        }
    }

    private fun isHome(c: Context) = runCatching {
        c.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == c.packageName
    }.getOrDefault(false)

    /** The launcher was opened by [onScreenOff]: the look's lock screen goes up. */
    fun onIntent(lookId: String): Boolean {
        if (!(active(lookId) && lock)) return false
        LauncherSession.startOpen = false
        LauncherSession.lockOpen = true
        return true
    }

    /** The system's desktop mode on a second screen (a monitor by cable or a cast screen): a secure setting, so it needs the permission given by adb, or root / Shizuku. */
    private const val EXT = "force_desktop_mode_on_external_displays"
    fun externalOn(c: Context) = runCatching { Settings.Global.getInt(c.contentResolver, EXT, 0) == 1 }.getOrDefault(false)
    fun setExternal(c: Context, v: Boolean): Boolean {
        val n = if (v) 1 else 0
        if (c.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED)
            return runCatching { Settings.Global.putInt(c.contentResolver, EXT, n) }.getOrDefault(false)
        if (Privilege.mode == Privilege.Mode.None) runCatching { Privilege.detect() }
        if (Privilege.mode == Privilege.Mode.None) return false
        Privilege.run("settings put global $EXT $n")
        return externalOn(c) == v
    }
}

/**
 * The lock of PC mode is the look's own: when the user gets past it, the phone's own lock screen (behind it) is asked to go away too, which shows the phone's PIN or
 * fingerprint when it has one, and nothing when it has none.
 */
@Composable
internal fun PcModeKeeper(a: Activity) {
    val open = LauncherSession.lockOpen
    var was by remember { mutableStateOf(open) }
    LaunchedEffect(open) {
        if (was && !open && PcMode.on && PcMode.lock && Build.VERSION.SDK_INT >= 26) {
            val km = a.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            if (km?.isKeyguardLocked == true) runCatching { km.requestDismissKeyguard(a, null) }
        }
        was = open
    }
}

/** PC mode's rows in the launcher's settings (the Desktop page of the desktop looks). */
@Composable
internal fun PcModeSettings() {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { PcMode.load(ctx) }
    var ext by remember { mutableStateOf(PcMode.externalOn(ctx)) }
    fun save() { PcMode.save(ctx); (ctx as? Activity)?.let { PcMode.apply(it, LauncherPrefs.look) } }
    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PcRow("tablet", tr("PC mode (whole screen is the desktop)", "PC modu (tüm ekran masaüstü)"), PcMode.on) { PcMode.on = it; save() }
        if (PcMode.on) {
            PcRow("lock", tr("Lock screen when the screen goes off", "Ekran kapanınca kilit ekranı"), PcMode.lock) { PcMode.lock = it; save() }
            PcRow("rotate", tr("Always landscape", "Hep yatay"), PcMode.landscape) { PcMode.landscape = it; save() }
        }
        PcRow("gpu", tr("Desktop mode on a second screen (root / Shizuku)", "İkinci ekranda masaüstü modu (root / Shizuku)"), ext) { v ->
            if (PcMode.setExternal(ctx, v)) ext = v
            else android.widget.Toast.makeText(ctx, tr("Needs root, Shizuku or one adb command: ${FreeformSetup.ADB_GRANT}", "Root, Shizuku ya da tek bir adb komutu gerek: ${FreeformSetup.ADB_GRANT}"), android.widget.Toast.LENGTH_LONG).show()
        }
    }
}

@Composable
private fun PcRow(icon: String, title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, T.text, 22.dp)
        Spacer(Modifier.width(12.dp))
        Text(title, color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
        PSwitch(checked, onChange)
    }
}
