package com.umutk.pulse

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.telecom.Call
import android.telecom.CallAudioState
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val GREEN = Color(0xFF17A566)
private val RED = Color(0xFFDB3D36)

/** The call screen: over the lock screen, in the look of Pulse Contacts. */
@RequiresApi(23)
class CtCallActivity : ComponentActivity() {
    private var near: PowerManager.WakeLock? = null
    private var turned = false
    private val tilt = object : SensorEventListener {
        private var up = false
        override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        override fun onSensorChanged(e: SensorEvent) {
            val z = e.values[2]
            if (z > 5f) up = true
            // laid on its face while it rings: quiet
            if (up && z < -8f && CtCalls.ringing() != null) { up = false; CtCalls.service?.quiet() }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (CtCalls.all.isEmpty() && CtCalls.ended == null) { finish(); return }
        Cfg.load(this); Opt.load(this); CtPrefs.load(this); CtPrefs.apply(); CtPhone.load(this)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        else @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        take(intent)
        setContent {
            LookHost(transparent = false, lookId = if (CtPrefs.amoled && CtPrefs.look == "material") "amoled" else CtPrefs.look) { th ->
                Box(Modifier.fillMaxSize().background(ctPage)) { CtCallScreen(onDone = { finish() }, ear = ::ear) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); take(intent) }
    private fun take(i: Intent?) { if (i?.action == CtCallService.ANSWER) { CtCalls.ringing()?.let { CtCalls.answer(it) }; i.action = Intent.ACTION_MAIN } }

    /** At the ear the screen goes dark; on the speaker, a headset or while it rings it stays. */
    @Suppress("DEPRECATION")
    private fun ear(on: Boolean) {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) return
        val w = near ?: pm.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "pulse:call").also { it.setReferenceCounted(false); near = it }
        runCatching { if (on && !w.isHeld) w.acquire(4 * 3600_000L) else if (!on && w.isHeld) w.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY) }
    }

    override fun onStart() { AppLookGuard.enter({ CtPrefs.apply() }, { }); super.onStart() }
    override fun onResume() {
        AppLookGuard.enter({ CtPrefs.apply() }, { }); super.onResume()
        if (CtPhone.flip && !turned) (getSystemService(Context.SENSOR_SERVICE) as SensorManager).let { m -> m.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { turned = m.registerListener(tilt, it, SensorManager.SENSOR_DELAY_NORMAL) } }
    }
    override fun onPause() { super.onPause(); if (turned) { (getSystemService(Context.SENSOR_SERVICE) as SensorManager).unregisterListener(tilt); turned = false } }
    override fun onStop() { super.onStop(); AppLookGuard.leave(this) }
    override fun onDestroy() { runCatching { near?.takeIf { it.isHeld }?.release() }; super.onDestroy() }
}

/** A button's shape in each look: squares in the old Windows ones, rounds in the others. */
private fun btnShape(): Shape = when (CtPrefs.look) {
    "win95", "win10" -> RoundedCornerShape(0.dp); "xp" -> RoundedCornerShape(3.dp); "win7" -> RoundedCornerShape(5.dp); "win11" -> RoundedCornerShape(10.dp); else -> CircleShape
}
/** The six buttons of a running call: very round squares in the Material looks. */
private fun tileShape(): Shape = if (T.material) RoundedCornerShape(24.dp) else btnShape()
private val btn: Dp get() = when (CtPhone.size) { 0 -> 56.dp; 2 -> 80.dp; else -> 68.dp }

/** The old looks' buttons have their own face: a raised bevel in 95, a sheen in XP and 7, flat in the rest. */
private fun Modifier.face(fill: Color, shape: Shape): Modifier = when (CtPrefs.look) {
    "win95" -> this.background(fill).border(2.dp, Brush.linearGradient(listOf(Color.White, Color(0xFF404040))), shape)
    "xp", "win7" -> this.background(Brush.verticalGradient(listOf(Color(1f - (1f - fill.red) * .7f, 1f - (1f - fill.green) * .7f, 1f - (1f - fill.blue) * .7f, fill.alpha), fill))).border(1.dp, Color(0xFF7F9DB9), shape)
    else -> this.background(fill)
}

@Composable
private fun Round(icon: String, label: String, ink: Color, fill: Color, size: Dp = btn, turn: Float = 0f, tint: Color = ink, shape: Shape = btnShape(), on: Boolean = true, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(min = 92.dp).graphicsLayer { alpha = if (on) 1f else .4f }) {
        val sh = shape
        Box(Modifier.size(size).clip(sh).face(fill, sh).clickable(enabled = on, onClick = onClick), contentAlignment = Alignment.Center) { PIcon(icon, tint, size * .42f, Modifier.graphicsLayer { rotationZ = turn }) }
        if (label.isNotEmpty()) Text(label, color = ink, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
    }
}

@RequiresApi(23)
@Composable
private fun CtCallScreen(onDone: () -> Unit, ear: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    val rev = CtCalls.rev
    val call = remember(rev) { CtCalls.main() }
    if (call == null) {
        val e = CtCalls.ended
        LaunchedEffect(e) { delay(if (e != null && e.number.isNotBlank()) 4000 else 500); if (CtCalls.all.isEmpty()) { CtCalls.ended = null; onDone() } }
        if (e != null && e.number.isNotBlank()) CtEnded(e, onDone)
        return
    }
    val who = remember(rev) { CtCalls.who(call) }
    val state = remember(rev) { call.state }
    val audio = CtCalls.audio
    val live = state == Call.STATE_ACTIVE || state == Call.STATE_DIALING || state == Call.STATE_CONNECTING
    LaunchedEffect(live, audio?.route) { ear(live && audio?.route == CallAudioState.ROUTE_EARPIECE) }
    DisposableEffect(Unit) { onDispose { ear(false) } }
    var pad by remember { mutableStateOf(false) }
    var typed by remember(call) { mutableStateOf("") }
    var more by remember { mutableStateOf(false) }
    var words by remember { mutableStateOf(false) }
    BackHandler(pad) { pad = false }

    // the contact's own call background first; then, when chosen, the photo over the whole screen
    val bg by produceState<CtBg?>(null, who.lookup) { value = if (who.lookup.isEmpty()) null else withContext(Dispatchers.IO) { ctBgAll(ctx)[who.lookup] } }
    val photo by produceState<android.graphics.Bitmap?>(null, who.photo, CtPhone.fullPhoto) { value = who.photo?.takeIf { CtPhone.fullPhoto }?.let { p -> withContext(Dispatchers.IO) { ctPhotoBitmap(ctx, Uri.parse(p)) } } }
    // otherwise the colours of the person's picture, melted together
    val soften by produceState<android.graphics.Bitmap?>(null, who.photo) { value = who.photo?.let { p -> withContext(Dispatchers.IO) { ctPhotoBitmap(ctx, Uri.parse(p), 96)?.let { ctMelt(it) } } } }
    val b = bg; val ph = photo; val mist = soften?.takeIf { b == null && ph == null && T.material }
    val over = b != null || ph != null || mist != null
    val ink = if (over) Color.White else T.text
    val soft = if (over) Color.White.copy(alpha = .8f) else T.sub
    val plain = if (over) Color.Black.copy(alpha = .45f) else if (T.material && !T.dark) Color.Black.copy(alpha = .07f) else if (T.dark) Color.White.copy(alpha = .13f) else T.panel
    if (b != null) CtBgView(b, Modifier.fillMaxSize()) else if (ph != null) Image(ph.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    else if (mist != null) Image(mist.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, filterQuality = androidx.compose.ui.graphics.FilterQuality.High)
    if (mist != null) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .5f)))
    else if (over) Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = .55f), Color.Black.copy(alpha = .15f), Color.Black.copy(alpha = .65f)))))

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // the other call, waiting: a tap changes over
        val other = remember(rev) { CtCalls.top().firstOrNull { it !== call && it.state != Call.STATE_DISCONNECTED } }
        if (other != null) {
            val o = CtCalls.who(other)
            val sh = RoundedCornerShape(if (T.material) 20.dp else T.radius)
            Row(Modifier.fillMaxWidth().clip(sh).background(plain).clickable(enabled = other.state == Call.STATE_HOLDING && state != Call.STATE_RINGING) { runCatching { other.unhold() } }.padding(12.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) {
                CtAvatar(o.photo, o.name, 32.dp)
                Text(if (CtCalls.group(other)) ctr("Conference", "Konferans") else o.name, color = ink, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
                Text(CtCalls.state(other), color = soft, fontSize = 12.sp)
            }
        }
        val since = call.details?.connectTimeMillis ?: 0L
        var now by remember { mutableStateOf(System.currentTimeMillis()) }
        LaunchedEffect(state, since) { while (state == Call.STATE_ACTIVE && since > 0) { now = System.currentTimeMillis(); delay(1000 - (now - since).coerceAtLeast(0) % 1000) } }
        val done = state == Call.STATE_DISCONNECTED || state == Call.STATE_DISCONNECTING
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (done) PIcon("callEnd", RED, 18.dp, Modifier.padding(end = 8.dp))
            Text(CtCalls.state(call).ifBlank { if (since > 0) android.text.format.DateUtils.formatElapsedTime((now - since).coerceAtLeast(0) / 1000) else "" }, color = if (done) RED else ink, fontSize = 17.sp)
        }
        Spacer(Modifier.height(if (pad) 8.dp else 44.dp))
        CtFace(if (CtCalls.group(call)) ctr("Conference", "Konferans") else who.name, if (who.known) who.number else "", who.photo.takeIf { ph == null }, ink, soft, pad, ph == null)
        Spacer(Modifier.weight(1f))

        when {
            state == Call.STATE_SELECT_PHONE_ACCOUNT -> {
                val accs = remember(call) { CtCalls.accounts(ctx, call) }
                accs.forEach { (h, name) ->
                    val sh = RoundedCornerShape(if (T.material) 20.dp else T.radius)
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(sh).background(plain).clickable { runCatching { call.phoneAccountSelected(h, false) } }.padding(18.dp, 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon("phone", ink, 20.dp); Text(name, color = ink, fontSize = 16.sp, modifier = Modifier.padding(start = 14.dp))
                    }
                }
                Spacer(Modifier.height(20.dp))
                Round("callEnd", "", ink, RED, tint = Color.White) { CtCalls.end(call) }
            }
            state == Call.STATE_RINGING -> {
                if (call.details?.can(Call.Details.CAPABILITY_RESPOND_VIA_TEXT) == true) {
                    Round("chat", ctr("Message", "Mesaj"), ink, plain, 48.dp) { words = true }
                    Spacer(Modifier.height(28.dp))
                }
                if (CtPhone.swipe) Swipe(ink, plain, { CtCalls.answer(call) }) { CtCalls.end(call) }
                else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Round("callEnd", ctr("Decline", "Reddet"), ink, RED, btn + 8.dp, tint = Color.White) { CtCalls.end(call) }
                    Round("callEnd", ctr("Answer", "Yanıtla"), ink, GREEN, btn + 8.dp, turn = 225f, tint = Color.White) { CtCalls.answer(call) }
                }
            }
            state == Call.STATE_DISCONNECTED || state == Call.STATE_DISCONNECTING -> {}
            else -> {
                if (pad) {
                    Text(typed, color = ink, fontSize = 26.sp, maxLines = 1, modifier = Modifier.height(36.dp))
                    listOf("123", "456", "789", "*0#").forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                            row.forEach { k ->
                                val sh = btnShape()
                                Box(Modifier.size(btn).clip(sh).face(plain, sh).pointerInput(call, k) {
                                    // the tone sounds for as long as the key is held
                                    detectTapGestures(onPress = { typed += k; runCatching { call.playDtmfTone(k) }; tryAwaitRelease(); delay(60); runCatching { call.stopDtmfTone() } })
                                }, contentAlignment = Alignment.Center) { Text("$k", color = ink, fontSize = 26.sp) }
                            }
                        }
                    }
                } else {
                    val on = if (T.dark || over) Color.White else ctAcc
                    val onInk = if (on == Color.White) Color.Black else onAccent(on)
                    val muted = audio?.isMuted == true
                    val route = audio?.route ?: CallAudioState.ROUTE_EARPIECE
                    val wireless = ((audio?.supportedRouteMask ?: 0) and CallAudioState.ROUTE_BLUETOOTH) != 0
                    val up = state == Call.STATE_ACTIVE || state == Call.STATE_HOLDING
                    val sh = tileShape()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        if (other == null) Round("add", ctr("Add call", "Arama ekle"), ink, plain, shape = sh, on = up) {
                            runCatching { ctx.startActivity(Intent(ctx, ContactsActivity::class.java).setAction(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        } else Round("swapCalls", ctr("Swap", "Değiştir"), ink, plain, shape = sh) { runCatching { other.unhold() } }
                        Round("micOff", ctr("Mute", "Sessiz"), ink, if (muted) on else plain, tint = if (muted) onInk else ink, shape = sh) { CtCalls.service?.mute(!muted) }
                        val blue = route == CallAudioState.ROUTE_BLUETOOTH
                        Round("bluetooth", "Bluetooth", ink, if (blue) on else plain, tint = if (blue) onInk else ink, shape = sh, on = wireless) { CtCalls.service?.route(if (blue) CallAudioState.ROUTE_WIRED_OR_EARPIECE else CallAudioState.ROUTE_BLUETOOTH) }
                    }
                    Spacer(Modifier.height(26.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        val loud = route == CallAudioState.ROUTE_SPEAKER
                        Round("volume", ctr("Speaker", "Hoparlör"), ink, if (loud) on else plain, tint = if (loud) onInk else ink, shape = sh) { CtCalls.service?.route(if (loud) CallAudioState.ROUTE_WIRED_OR_EARPIECE else CallAudioState.ROUTE_SPEAKER) }
                        Round("dialpad", ctr("Keypad", "Tuşlar"), ink, plain, shape = sh) { pad = true }
                        Round("more", ctr("More", "Diğer"), ink, plain, shape = sh) { more = true }
                    }
                }
                Spacer(Modifier.height(28.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    if (pad) Spacer(Modifier.size(btn))
                    Round("callEnd", "", ink, RED, btn + 4.dp, tint = Color.White) { CtCalls.end(call) }
                    if (pad) Round("dialpad", "", ink, plain) { pad = false }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
    if (more) {
        val held = state == Call.STATE_HOLDING
        val other = CtCalls.top().firstOrNull { it !== call }
        val joins = other != null && (call.conferenceableCalls?.isNotEmpty() == true || call.details?.can(Call.Details.CAPABILITY_MERGE_CONFERENCE) == true)
        val opts = listOfNotNull(
            ("hold" to if (held) ctr("Resume", "Sürdür") else ctr("Hold", "Beklet")).takeIf { held || call.details?.can(Call.Details.CAPABILITY_HOLD) == true },
            ("join" to ctr("Merge calls", "Aramaları birleştir")).takeIf { joins },
            ("text" to ctr("Message", "Mesaj")).takeIf { who.number.isNotBlank() },
            ("info" to ctr("Contacts", "Kişiler")))
        SetPickDialog(ctr("More", "Diğer"), opts, "", { k ->
            when (k) {
                "hold" -> runCatching { if (held) call.unhold() else call.hold() }
                "join" -> runCatching { val with = call.conferenceableCalls?.firstOrNull(); if (with != null) call.conference(with) else call.mergeConference() }
                "text" -> ctWrite(ctx, who.number)
                else -> runCatching { ctx.startActivity(Intent(ctx, ContactsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
        }, { more = false })
    }
    if (words) {
        val say = CtPhone.replies
        SetPickDialog(ctr("Message", "Mesaj"), say.map { it to it }, "", { m -> runCatching { call.reject(true, m) } }, { words = false })
    }
}

/** The name, the number and the round picture, in the middle of the screen. */
@Composable
private fun CtFace(name: String, number: String, photo: String?, ink: Color, soft: Color, small: Boolean, face: Boolean) {
    Text(name, color = ink, fontSize = if (small) 22.sp else 36.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    if (number.isNotBlank() && !small) Text(number, color = soft, fontSize = 16.sp, modifier = Modifier.padding(top = 2.dp))
    if (face && !small) { Spacer(Modifier.height(18.dp)); CtAvatar(photo, name, 96.dp) }
}

/** After a call: call again, write, or call with a picture. */
@Composable
private fun CtEnded(w: CtWho, onDone: () -> Unit) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().background(ctPage).statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { PIcon("callEnd", CT_RED, 18.dp); Text(ctr("Call ended", "Arama bitti"), color = CT_RED, fontSize = 17.sp, modifier = Modifier.padding(start = 10.dp)) }
        Spacer(Modifier.height(44.dp))
        CtFace(w.name, if (w.known) w.number else "", w.photo, T.text, T.sub, false, true)
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            fun go(f: () -> Unit) { f(); CtCalls.ended = null; onDone() }
            Round("phFill", "", T.text, CT_GREEN, 58.dp, tint = Color.White) { go { runCatching { ctx.startActivity(ctDialerFirst(ctx, Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(w.number)))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } } }
            Round("chatFill", "", T.text, CT_BLUE, 58.dp, tint = Color.White) { go { ctWrite(ctx, w.number) } }
            if (remember { ctCanVideo(ctx) }) Round("videoFill", "", T.text, CT_GREEN, 58.dp, tint = Color.White) { go { ctVideo(ctx, w.number) } }
        }
        Spacer(Modifier.weight(.35f))
    }
}

/** A picture brought down to a few soft patches of its own colours, to be stretched over the screen. */
private fun ctMelt(b: android.graphics.Bitmap): android.graphics.Bitmap {
    val tiny = android.graphics.Bitmap.createScaledBitmap(b, 3, 5, true)
    return android.graphics.Bitmap.createScaledBitmap(android.graphics.Bitmap.createScaledBitmap(tiny, 12, 20, true), 96, 160, true)
}

/** One handset between the two ends: to the green it answers, to the red it declines. */
@Composable
private fun Swipe(ink: Color, plain: Color, yes: () -> Unit, no: () -> Unit) {
    val scope = rememberCoroutineScope()
    val x = remember { Animatable(0f) }
    val reach = with(LocalDensity.current) { 112.dp.toPx() }
    val sh = btnShape()
    Box(Modifier.size(width = 312.dp, height = 84.dp).clip(sh).background(plain), contentAlignment = Alignment.Center) {
        PIcon("callEnd", RED, 28.dp, Modifier.align(Alignment.CenterStart).padding(start = 26.dp))
        PIcon("callEnd", GREEN, 28.dp, Modifier.align(Alignment.CenterEnd).padding(end = 26.dp).graphicsLayer { rotationZ = 225f })
        val k = x.value / reach
        Box(Modifier.offset { IntOffset(x.value.toInt(), 0) }.size(68.dp).clip(sh).background(if (k > .1f) GREEN else if (k < -.1f) RED else ink).pointerInput(Unit) {
            detectHorizontalDragGestures(onDragEnd = {
                val at = x.value
                if (at > reach * .85f) yes() else if (at < -reach * .85f) no()
                scope.launch { x.animateTo(0f) }
            }, onDragCancel = { scope.launch { x.animateTo(0f) } }) { _, d -> scope.launch { x.snapTo((x.value + d).coerceIn(-reach, reach)) } }
        }, contentAlignment = Alignment.Center) {
            PIcon("callEnd", if (k > .1f || k < -.1f) Color.White else if (ink == Color.White) Color.Black else Color.White, 28.dp, Modifier.graphicsLayer { rotationZ = 225f - 225f * (-k).coerceIn(0f, 1f) })
        }
    }
}
