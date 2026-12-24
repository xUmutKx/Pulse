package com.umutk.pulse.extras.launcher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The start of a Linux look: Kali's own Plymouth splash, the console boot lines for the others. */
@Composable
internal fun LinuxBoot(lookId: String, onDone: () -> Unit) {
    if (ubuntuGnome(lookId)) { UbuntuPlymouth(onDone); return }
    val ctx = LocalContext.current
    when {
        isDebGnome(lookId) -> DebianPlymouth(onDone)
        lookId == "kali" && KaliArt.bitmap(ctx, "plymouth/kali-logo.png") != null -> KaliPlymouth(onDone)
        lookId in LINUX_LOOKS && FlatRemix.bitmap(ctx, lookId) != null -> DistroPlymouth(distro(lookId), onDone)
        else -> TerminalBoot(onDone)
    }
}

/**
 * The other distributions' Plymouth splash: their logo in the middle of a black screen and the spinner under it (Ubuntu's spinner theme, Mint's and
 * Debian's own), then a fade into the sign-in. A tap skips it.
 */
@Composable
private fun DistroPlymouth(d: Distro, onDone: () -> Unit) {
    val fade = remember { Animatable(0f) }
    val spin = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        fade.animateTo(1f, tween(450))
        spin.animateTo(3f, tween(2600, easing = LinearEasing))
        fade.animateTo(0f, tween(350))
        onDone()
    }
    Box(Modifier.fillMaxSize().background(Color.Black).clickable(MutableInteractionSource(), null) { onDone() }, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.graphicsLayer { alpha = fade.value }) {
            FlatRemixIcon(d.id, 96.dp)
            Spacer(Modifier.height(28.dp))
            // the spinner: twelve dots, the lit one running round, the ones behind it fading
            Canvas(Modifier.size(34.dp)) {
                val r = size.minDimension / 2f; val dot = r * .16f
                val head = ((spin.value % 1f) * 12).toInt()
                for (i in 0 until 12) {
                    val a = Math.toRadians(i * 30.0 - 90.0)
                    val age = (head - i + 12) % 12
                    drawCircle(Color.White.copy(alpha = (1f - age / 12f).coerceIn(.15f, 1f)), dot, Offset(size.width / 2f + (r - dot) * Math.cos(a).toFloat(), size.height / 2f + (r - dot) * Math.sin(a).toFloat()))
                }
            }
        }
    }
}

/**
 * Kali's Plymouth theme, played as its kali.script does: on black, the blue outline bar rises behind the dragon-shaped window of the container, the
 * dragon fades in after 30 %, the light flash runs over it between 80 and 90 %, and the dragon fades out at the end. A tap skips it.
 */
@Composable
private fun KaliPlymouth(onDone: () -> Unit) {
    val ctx = LocalContext.current
    val container = remember { KaliArt.bitmap(ctx, "plymouth/kali-logo-container.png") }
    val logo = remember { KaliArt.bitmap(ctx, "plymouth/kali-logo.png") }
    val outline = remember { KaliArt.bitmap(ctx, "plymouth/outline.png") }
    val fade = remember { KaliArt.bitmap(ctx, "plymouth/kali-logo-fade.png") }
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) { p.animateTo(1f, tween(4200, easing = LinearEasing)); delay(150); onDone() }
    Canvas(Modifier.fillMaxSize().background(Color.Black).clickable(remember { MutableInteractionSource() }, null) { onDone() }) {
        if (container == null || logo == null || outline == null) return@Canvas
        // the script's scale: the 400 px container a little under half the short side
        val k = (minOf(size.width, size.height) * .45f / container.width).coerceAtMost(density * .75f)
        val cx = size.width / 2 + logo.width * -0.13f * k; val cy = size.height / 2 + logo.height * -0.07f * k
        fun at(b: ImageBitmap, y: Float = cy - b.height * k / 2, alpha: Float = 1f) {
            if (alpha <= 0f) return
            drawImage(b, IntOffset.Zero, IntSize(b.width, b.height), IntOffset((cx - b.width * k / 2).toInt(), y.toInt()), IntSize((b.width * k).toInt(), (b.height * k).toInt()), alpha = alpha.coerceIn(0f, 1f))
        }
        val a = p.value
        val contTop = cy - container.height * k / 2
        val range = (container.height - outline.height) * k
        // 1 the outline bar (behind), 2 the container with the dragon-shaped window, 3 the flash, 4 the dragon
        if (a < .9f) at(outline, contTop + range - range * (a / .9f))
        at(container, alpha = if (a < 1f) 1f else 0f)
        if (fade != null) at(fade, alpha = when { a >= .8f && a < .85f -> (a - .8f) / .05f; a >= .85f && a < .9f -> 1f - (a - .85f) / .05f; else -> 0f })
        at(logo, alpha = if (a < .9f) minOf(a / .3f - 1f, 1f) else (1f - a) / .1f)
    }
}


/**
 * The sign-in screen of the Linux looks, as LightDM's GTK greeter draws it on Kali and Debian (Kali's lightdm-gtk-greeter.conf: the blurred wallpaper,
 * the light top bar with the host, the clock as "18 Dec, 13:58" and power, the user picture and the password box in the middle). Also the lock screen.
 */
@Composable
internal fun LinuxGreeter(lookId: String, lock: Boolean = false, onUnlock: () -> Unit) {
    if (lookId == "linuxmint") { MintGreeter(lock = LauncherSession.lockOpen && !MintSession.logout, onUnlock = onUnlock); return }
    if (ubuntuGnome(lookId)) { UbuntuGreeter(onUnlock); return }
    if (isDebGnome(lookId)) { DebianGdm(lock, onUnlock); return }
    if (Plasma.on(lookId)) { PlasmaLock(lookId, lock, onUnlock); return }
    val ctx = LocalContext.current
    val d = distro(lookId)
    val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    // the look's own wallpaper behind it (fetched first when it isn't on the phone yet)
    LaunchedEffect(lookId) { LinuxWalls.ensure(ctx, lookId) }
    val bmp = remember(lookId, land, LinuxWalls.rev) { val dm = ctx.resources.displayMetrics; LinuxWalls.bitmap(ctx, lookId, land, maxOf(dm.widthPixels, dm.heightPixels) / 2) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedVisible(Unit) { while (true) { now = System.currentTimeMillis(); delay(10_000) } }
    var pass by remember { mutableStateOf("") }
    // the password set in the launcher's settings is asked here too (none set: any text opens, as before)
    var wrong by remember { mutableStateOf(false) }
    val go = { if (com.umutk.pulse.LoginPass.check(ctx, pass)) onUnlock() else { wrong = true; pass = "" } }
    val host = when (lookId) { "kali" -> "kali"; "debian" -> "debian"; "ubuntu" -> "ubuntu"; else -> "mint" }
    // Kali's greeter is dark (its Kali-Dark GTK theme); the others keep the light one
    val dark = lookId == "kali"
    val light = if (dark) Color(0xFF1E2028) else Color(0xFFF6F6F7); val ink = if (dark) Color(0xFFE8E9EC) else Color(0xFF2E3036)
    val field = if (dark) Color(0xFF2A2D36) else Color.White; val fieldLine = if (dark) Color(0xFF454956) else Color(0xFFCDCED3)
    Box(Modifier.fillMaxSize().background(d.bg).clickable(remember { MutableInteractionSource() }, null) {}) {
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize().then(if (dark) Modifier else Modifier.blur(18.dp)), contentScale = ContentScale.Crop) else Box(Modifier.fillMaxSize().background(d.fallback))
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (dark) .15f else .25f)))
        // the indicator bar
        Row(Modifier.fillMaxWidth().background(light.copy(alpha = .92f)).statusBarsPadding().height(28.dp).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(host, color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            PIcon("person", ink, 15.dp)
            Spacer(Modifier.width(14.dp))
            Text(SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Date(now)), color = ink, fontSize = 13.sp)
            Spacer(Modifier.width(14.dp))
            PowerClick(onDone = {}, modifier = Modifier.size(24.dp)) { PIcon("power", ink, 15.dp) }
        }
        // the login window
        Column(Modifier.align(Alignment.Center).padding(24.dp).widthIn(max = 360.dp).fillMaxWidth().shadow(18.dp, RoundedCornerShape(6.dp)).clip(RoundedCornerShape(6.dp))
            .background(light.copy(alpha = if (dark) .94f else 1f)).border(if (dark) 1.dp else 0.dp, if (dark) Color(0xFF34373F) else Color.Transparent, RoundedCornerShape(6.dp)).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(84.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF23252E)), contentAlignment = Alignment.Center) {
                if (LinuxUser.photo(ctx) != null) LinuxUser.Avatar(84.dp)
                else if (lookId == "kali") KaliPicture("panel-menu.png", 64.dp) { FlatRemixIcon("kali", 64.dp) } else if (FlatRemix.bitmap(ctx, lookId) != null) FlatRemixIcon(lookId, 64.dp) else PIcon("person", Color.White, 48.dp)
            }
            Text(LinuxUser.name(lookId), color = ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(host, color = ink.copy(alpha = .6f), fontSize = 12.sp)
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(field).border(1.dp, if (pass.isEmpty()) fieldLine else d.accent, RoundedCornerShape(4.dp))
                .padding(horizontal = 10.dp, vertical = 9.dp)) {
                if (pass.isEmpty()) Text(tr("Password", "Parola"), color = if (dark) Color(0xFF8D919C) else Color(0xFF8A8D96), fontSize = 14.sp)
                BasicTextField(pass, { pass = it; wrong = false }, singleLine = true, textStyle = TextStyle(color = ink, fontSize = 14.sp), cursorBrush = SolidColor(d.accent),
                    visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { go() }))
            }
            if (wrong) Text(tr("Sorry, that didn't work. Please try again.", "Olmadı, lütfen yeniden deneyin."), color = Color(0xFFC01C28), fontSize = 13.sp)
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(d.accent).clickable { go() }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                Text(tr("Log In", "Oturum Aç"), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
