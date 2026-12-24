package com.umutk.pulse.extras.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import java.io.File

/** The person on the Linux desktops: the name and the picture shown in the menu and on the sign-in screen (Settings > Session). */
internal object LinuxUser {
    /** Grows when the picture changes, so every place that shows it reads it again. */
    var rev by mutableIntStateOf(0)
    private var cache: Pair<Int, Bitmap?>? = null
    fun name(lookId: String): String = LauncherPrefs.lxStr("user.name", "").ifBlank { if (lookId == "kali") "kali" else "user" }
    fun setName(c: Context, v: String) = LauncherPrefs.setLx(c, "user.name", v.trim().take(32))
    private fun file(c: Context) = File(c.filesDir, "linux_user.png")
    fun photo(c: Context): Bitmap? {
        cache?.takeIf { it.first == rev }?.let { return it.second }
        val b = file(c).takeIf { it.isFile }?.let { runCatching { BitmapFactory.decodeFile(it.path) }.getOrNull() }
        cache = rev to b
        return b
    }
    /** Keeps a small square copy of the picked picture. */
    fun setPhoto(c: Context, uri: android.net.Uri) {
        runCatching {
            val src = c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return
            val side = minOf(src.width, src.height)
            val sq = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
            val out = Bitmap.createScaledBitmap(sq, 256, 256, true)
            file(c).outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
            rev++
        }
    }
    fun clearPhoto(c: Context) { file(c).delete(); rev++ }

    /** The person's picture in a circle, else the distribution's person icon. */
    @Composable
    fun Avatar(size: androidx.compose.ui.unit.Dp) {
        val ctx = LocalContext.current
        val b = remember(rev) { photo(ctx) }
        if (b != null) androidx.compose.foundation.Image(b.asImageBitmap(), null,
            Modifier.size(size).clip(CircleShape), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        else FlatRemixIcon("person", size)
    }
}


/**
 * Shut down and Restart on the Linux desktops: the screen goes black and the system stops its services line by line, as systemd prints them,
 * then the launcher closes (Shut down) or starts again with its boot screens (Restart). The phone itself is not touched.
 */
@Composable
internal fun LinuxPowerScreen(lookId: String, mode: String) {
    val ctx = LocalContext.current
    val activity = ctx as? android.app.Activity
    fun finish() {
        LauncherSession.powerScreen = ""
        if (mode == "off") activity?.finishAndRemoveTask()
        else if (activity != null) { LauncherSession.forceBoot = 1; LauncherSession.booted = false; activity.recreate() }
    }
    // as on the real system, Plymouth shows the distribution's splash while it goes down (Kali's dragon); the console lines only where there is none
    val splash = remember(lookId) { (lookId == "kali" && KaliArt.bitmap(ctx, "plymouth/kali-logo.png") != null) || ubuntuGnome(lookId) || isDebGnome(lookId) || FlatRemix.bitmap(ctx, lookId) != null }
    if (splash) { Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) { detectTapGestures { } }) { LinuxBoot(lookId) { finish() } }; return }
    val lines = remember { mutableStateListOf<String>() }
    val d = distro(lookId)
    LaunchedEffect(Unit) {
        val units = listOf("Session c1 of user ${LinuxUser.name(lookId)}", "LightDM Display Manager", "NetworkManager", "Bluetooth service", "Load/Save Random Seed",
            "User Login Management", "Network Time Synchronization", "Journal Service", "Create Volatile Files and Directories", "Remount Root and Kernel File Systems")
        for (u in units) { lines += "         Stopping $u..."; delay(110); lines += "[  OK  ] Stopped $u."; delay(70) }
        lines += "[  OK  ] Reached target System " + (if (mode == "off") "Power Off" else "Reboot") + "."
        delay(500)
        finish()
    }
    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) { detectTapGestures { } }) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            lines.takeLast(40).forEach { l ->
                val ok = l.startsWith("[  OK  ]")
                Text(buildOk(l, ok, d.accent), color = Color(0xFFDDDDDD), fontSize = 11.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
            }
        }
    }
}

private fun buildOk(l: String, ok: Boolean, accent: Color) = androidx.compose.ui.text.buildAnnotatedString {
    if (!ok) { append(l); return@buildAnnotatedString }
    append("[  "); pushStyle(androidx.compose.ui.text.SpanStyle(color = Color(0xFF4CD964))); append("OK"); pop(); append("  ]"); append(l.removePrefix("[  OK  ]"))
}

/** The Matrix rain behind the desktop icons (Kali's "hacker" look): falling green characters, light on the battery (about 15 frames a second). */
@Composable
internal fun MatrixRain(color: Color = Color(0xFF00FF66)) {
    var tick by androidx.compose.runtime.remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) { delay(66); tick++ } }
    val chars = remember { "アイウエオカキクケコサシスセソ0123456789ABCDEF<>/\\$#".toCharArray() }
    val drops = remember { FloatArray(120) { -(Math.random() * 60).toFloat() } }
    val paint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { typeface = android.graphics.Typeface.MONOSPACE } }
    Canvas(Modifier.fillMaxSize()) {
        if (tick < 0) return@Canvas
        val step = 16.dp.toPx(); paint.textSize = 14.dp.toPx()
        val cols = (size.width / step).toInt().coerceAtMost(drops.size)
        val nc = drawContext.canvas.nativeCanvas
        for (c in 0 until cols) {
            val head = drops[c]
            for (k in 0 until 14) {
                val row = head - k
                if (row < 0) continue
                val y = row * step
                if (y > size.height) continue
                val a = if (k == 0) 1f else (1f - k / 14f) * .55f
                paint.color = (if (k == 0) Color(0xFFCCFFDD) else color).copy(alpha = a).toArgbInt()
                nc.drawText(chars[((c * 31 + row.toInt() * 7 + tick.toInt()) % chars.size + chars.size) % chars.size].toString(), c * step, y, paint)
            }
            drops[c] = if (head * step > size.height + 14 * step && Math.random() < .08) 0f else head + .5f
        }
    }
}

private fun Color.toArgbInt(): Int = android.graphics.Color.argb((alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())

/** Kali Undercover: the Kali desktop turns into a Windows 10 one in a moment, and the same entry brings Kali back. */
internal object Undercover {
    fun active(): Boolean = LauncherPrefs.lxStr("undercover.from", "").isNotEmpty() && LauncherPrefs.look !in LINUX_LOOKS
    fun offered(): Boolean = active()
    fun toggle(c: Context) {
        if (active()) {
            val back = LauncherPrefs.lxStr("undercover.from", "kali")
            LauncherPrefs.setLx(c, "undercover.from", "")
            LauncherPrefs.look = back
        } else {
            LauncherPrefs.setLx(c, "undercover.from", LauncherPrefs.look)
            LauncherPrefs.look = "win10"
        }
        LauncherPrefs.save(c)
    }
}

/**
 * Xfce's log-out window as Kali has it (xfce4-session-logout): "Log out <user>", a row of big buttons (Log Out, Restart, Shut Down, Suspend,
 * Hibernate, Hybrid Sleep, Switch User), "Save session for future logins" and Cancel, in the Kali-Dark colours.
 */
internal object LinuxLogout {
    var open by androidx.compose.runtime.mutableStateOf(false)
    /** The way out Plasma counts down to ("" = none yet). */
    var pick by androidx.compose.runtime.mutableStateOf("")
}

@Composable @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
internal fun LinuxLogoutDialog(lookId: String) {
    if (Plasma.on(lookId)) { PlasmaLeave(lookId); return }
    val ctx = LocalContext.current
    val d = distro(lookId)
    var save by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(LauncherPrefs.lxOn("logout.save", true)) }
    val ink = Color(0xFFE6E8EE); val win = Color(0xFF23262E); val btn = Color(0xFF2E323B); val line = Color(0xFF3A3F4B)
    fun go(k: String) { LinuxLogout.open = false; if (k == "switch") LauncherSession.lockOpen = true else powerAction(ctx, k) }
    androidx.compose.ui.window.Dialog(onDismissRequest = { LinuxLogout.open = false }) {
        Column(Modifier.background(win, androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
            .then(Modifier.padding(18.dp)), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(tr("Log out ", "Oturumu kapat: ") + LinuxUser.name(lookId), color = ink, fontSize = 17.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            val items = listOf(
                Triple("signout", tr("Log Out", "Oturumu Kapat"), "panel/system-log-out.png"),
                Triple("restart", tr("Restart", "Yeniden Başlat"), ""),
                Triple("off", tr("Shut Down", "Kapat"), ""),
                Triple("sleep", tr("Suspend", "Askıya Al"), ""),
                Triple("sleep", tr("Hibernate", "Hazırda Beklet"), ""),
                Triple("sleep", tr("Hybrid Sleep", "Karma Uyku"), ""),
                Triple("switch", tr("Switch User", "Kullanıcı Değiştir"), ""))
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { (k, label, pic) ->
                    Column(Modifier.size(width = 92.dp, height = 84.dp).background(btn, androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
                        .clickable { go(k) }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        val icon = when (label) { tr("Restart", "Yeniden Başlat") -> "refresh"; tr("Shut Down", "Kapat") -> "power"; tr("Suspend", "Askıya Al") -> "sleep"
                            tr("Hibernate", "Hazırda Beklet") -> "disk"; tr("Hybrid Sleep", "Karma Uyku") -> "battery"; tr("Switch User", "Kullanıcı Değiştir") -> "person"; else -> "power" }
                        if (pic.isNotEmpty()) KaliPicture(pic, 36.dp) { com.umutk.pulse.PIcon(icon, d.accent, 34.dp) } else com.umutk.pulse.PIcon(icon, d.accent, 34.dp)
                        Text(label, color = ink, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
            androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.layout.Row(Modifier.weight(1f).clickable { save = !save; LauncherPrefs.setLx(ctx, "logout.save", save) }, verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(16.dp).background(if (save) d.accent else Color.Transparent, androidx.compose.foundation.shape.RoundedCornerShape(3.dp))
                        .border(1.dp, line, androidx.compose.foundation.shape.RoundedCornerShape(3.dp)), contentAlignment = Alignment.Center) { if (save) com.umutk.pulse.PIcon("check", Color.White, 12.dp) }
                    Text(tr("Save session for future logins", "Oturumu sonraki girişler için kaydet"), color = ink, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
                }
                Box(Modifier.background(btn, androidx.compose.foundation.shape.RoundedCornerShape(4.dp)).clickable { LinuxLogout.open = false }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(tr("Cancel", "İptal"), color = ink, fontSize = 13.sp)
                }
            }
        }
    }
}
