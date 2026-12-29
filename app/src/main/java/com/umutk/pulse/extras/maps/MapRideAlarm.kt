package com.umutk.pulse.extras.maps

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.T
import com.umutk.pulse.tr

/**
 * The alarm before the stop to get off at. It watches the way from [NavKeepService], with its own fixes, so it works with the screen off, with another app in front
 * and without a connection: the phone shakes until the card is answered. The card stands over the lower part of the map, never over all of it. A stop that was slept
 * through is noticed as well: the way is then planned again from where one is.
 */
internal object RideAlarm {
    class Ring(val leg: Leg, val missed: Boolean)
    var ring by mutableStateOf<Ring?>(null); private set
    /** Counts the stops that were missed: the page plans the way anew at each. */
    var missed by mutableIntStateOf(0); private set
    var left by mutableIntStateOf(-1); private set; var metres by mutableIntStateOf(0); private set

    private fun sp(c: Context) = c.getSharedPreferences("maps", 0)
    fun on(c: Context) = sp(c).getBoolean("ride_alarm", true); fun set(c: Context, v: Boolean) { sp(c).edit().putBoolean("ride_alarm", v).apply(); if (!v) answer(c) }
    fun loud(c: Context) = sp(c).getBoolean("ride_alarm_sound", false); fun setLoud(c: Context, v: Boolean) = sp(c).edit().putBoolean("ride_alarm_sound", v).apply()
    fun ahead(c: Context) = sp(c).getInt("ride_alarm_stops", 1); fun setAhead(c: Context, n: Int) = sp(c).edit().putInt("ride_alarm_stops", n).apply()

    // ---- the watch
    private var way: Route? = null; private var trip = ""; private var i = -1
    private val done = HashSet<Int>(); private val rang = HashSet<Int>(); private var close = Double.MAX_VALUE; private var rest = Double.MAX_VALUE; private var fixAt = 0L; private var wentAt = 0L; private var far = false; private var ringAt = 0L
    private var lengths = DoubleArray(0)
    /** The way being followed; the same rides found again underway go on being watched. */
    @Synchronized fun follow(r: Route?) { if (r === way) return; val k = r?.let { RideNow.key(it) }.orEmpty(); way = r?.takeIf { it.profile == "transit" }; if (k != trip) { trip = k; done.clear(); rang.clear(); leg(-1) } else if (way == null) leg(-1) else leg(i) }
    private fun leg(n: Int) { i = n; close = Double.MAX_VALUE; rest = Double.MAX_VALUE; far = false; val c = way?.legs?.getOrNull(n)?.coords.orEmpty(); lengths = DoubleArray(c.size); for (k in 1 until c.size) lengths[k] = lengths[k - 1] + MapNav.meters(c[k - 1][1], c[k - 1][0], c[k][1], c[k][0]) }

    /** A fix of the phone. */
    @Synchronized fun at(c: Context, l: Location) { val r = way ?: return; if (l.accuracy > 250f) return; val la = l.latitude; val lo = l.longitude; val v = if (l.hasSpeed()) l.speed else 0f
        if (i < 0) { val n = r.legs.indices.firstOrNull { it !in done && r.legs[it].mode !in FOOT && r.legs[it].coords.size > 1 && (RideNow.of(r) == it || Rides.along(r.legs[it], la, lo) && (v > 3.5f || !l.hasSpeed())) } ?: return; leg(n) }
        val g = r.legs.getOrNull(i) ?: return; val end = g.coords.last(); val d = MapNav.meters(la, lo, end[1], end[0]); fixAt = SystemClock.elapsedRealtime(); wentAt = fixAt
        val on = MapNav.offRoute(la, lo, g.coords) < 70 + minOf(l.accuracy, 60f)
        if (on) { val k = MapNav.onWay(la, lo, g.coords, 0).coerceIn(0, lengths.lastIndex); rest = maxOf(lengths.last() - lengths[k], if (k >= lengths.lastIndex - 1) d else 0.0); far = far || rest > 700 } else if (d < 900) rest = d
        if (d < close) close = d
        // past the stop and still riding: it was missed. Past it on foot: got off
        if (close < 260 && d > close + 200) { val n = i; done += n; leg(-1)
            if (v > 4.5f) { RideNow.off(); missed++; go(c, Ring(g, true)) } else if (ring?.leg === g) answer(c)
            return }
        judge(c, g, d, v) }

    /** No fix for a while (under the ground, in a tunnel): the ride goes on at the pace of its timetable. */
    @Synchronized fun tick(c: Context) { val g = way?.legs?.getOrNull(i) ?: return; if (rest == Double.MAX_VALUE || SystemClock.elapsedRealtime() - fixAt < 25_000L) return
        val pace = if (g.seconds > 60) (lengths.last() / g.seconds).coerceIn(3.0, 60.0) else 9.0; val now = SystemClock.elapsedRealtime(); rest = maxOf(0.0, rest - pace * (now - wentAt) / 1000); wentAt = now
        // reckoned, not seen: a minute earlier
        judge(c, g, rest, pace.toFloat() * 2) }

    private fun judge(c: Context, g: Leg, d: Double, v: Float) {
        // the stops still ahead, the one to get off at included
        val s = g.stopPts; val here = lengths.last() - rest
        left = if (s.size < 2) -1 else s.count { MapNav.onWay(it.second, it.third, g.coords, 0).let { k -> lengths[k.coerceIn(0, lengths.lastIndex)] } > here + 60 }.coerceAtLeast(1); metres = rest.toInt()
        // answered already: at the stop itself it shakes once more
        if (i in rang) { if (close < 130 && ring == null && rang.add(1000 + i)) NavBuzz.go(c, 3); return }
        if (!on(c) || !far && rest > 250) return
        // so many stops before, but never more than some minutes; at the least a minute before
        val near = left in 1..ahead(c) && rest < 1500.0 + 1500.0 * ahead(c) || rest < maxOf(350.0, v * 60.0)
        if (near) { rang += i; go(c, Ring(g, false)) } }

    // ---- the alarm itself
    private val hand = Handler(Looper.getMainLooper()); private var sound: MediaPlayer? = null
    private const val NOTE = 7413; const val WAKE = "rideWake"; const val AWAKE = "com.umutk.pulse.maps.AWAKE"
    private fun go(c0: Context, r: Ring) { val c = c0.applicationContext; hand.post { ring = r; ringAt = SystemClock.elapsedRealtime(); shake(c); if (loud(c)) play(c); note(c, r) } }
    @SuppressLint("MissingPermission")
    private fun shake(c: Context) = runCatching { @Suppress("DEPRECATION") val v = c.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
        val how = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build(); val beat = longArrayOf(0, 700, 250, 700, 250, 1100, 700)
        @Suppress("DEPRECATION") if (Build.VERSION.SDK_INT >= 26) v.vibrate(android.os.VibrationEffect.createWaveform(beat, intArrayOf(0, 255, 0, 255, 0, 255, 0), 0), how) else v.vibrate(beat, 0, how) }
    private fun play(c: Context) = runCatching { sound?.release(); sound = MediaPlayer().apply { setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        setDataSource(c, android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)); isLooping = true; prepare(); start() } }
    fun words(r: Ring) = if (r.missed) tr("You missed ${r.leg.to}", "${r.leg.to} durağını kaçırdın") else tr("Wake up, get off at ${r.leg.to}", "Uyan, ${r.leg.to} durağında in")
    private fun note(c: Context, r: Ring) = runCatching { val nm = c.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("mapride", tr("Get-off alarm", "İniş alarmı"), NotificationManager.IMPORTANCE_HIGH).apply { enableVibration(false); setSound(null, null); lockscreenVisibility = Notification.VISIBILITY_PUBLIC })
        val fixed = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val open = Intent().setClassName(c.packageName, "com.umutk.pulse.MapsActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT).putExtra(WAKE, true)
        val page = PendingIntent.getActivity(c, 7, open, fixed)
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, "mapride") else @Suppress("DEPRECATION") Notification.Builder(c)
        b.setSmallIcon(android.R.drawable.ic_menu_directions).setContentTitle(words(r)).setContentText(under(r)).setCategory(Notification.CATEGORY_ALARM).setVisibility(Notification.VISIBILITY_PUBLIC).setOngoing(true).setContentIntent(page).setFullScreenIntent(page, true)
        if (Build.VERSION.SDK_INT >= 23) b.addAction(Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(c, com.umutk.pulse.R.drawable.ic_notif_close), tr("I'm awake", "Uyandım"), PendingIntent.getService(c, 8, Intent(c, NavKeepService::class.java).setAction(AWAKE), fixed)).build())
        nm.notify(NOTE, b.build())
        // over another app too, where the phone lets Pulse draw over apps
        if (Build.VERSION.SDK_INT < 29 || android.provider.Settings.canDrawOverlays(c)) runCatching { c.startActivity(open) } }
    fun under(r: Ring) = if (r.missed) tr("Finding a new way", "Yeni yol bulunuyor") else listOfNotNull(if (left == 1) tr("Next stop", "Sıradaki durak") else if (left > 1) tr("$left stops left", "$left durak kaldı") else null, metres.takeIf { it > 0 }?.let { MapNav.distText(it.toDouble()) }).joinToString(" · ")
    /** The card was answered. */
    fun answer(c: Context) { hand.post { ring = null; runCatching { @Suppress("DEPRECATION") (c.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator).cancel() }; runCatching { sound?.release() }; sound = null; runCatching { c.getSystemService(NotificationManager::class.java).cancel(NOTE) } } }

    // ---- the fixes, while a way is followed
    private var ear: LocationListener? = null; private var beat: Runnable? = null
    @SuppressLint("MissingPermission")
    fun listen(c0: Context) { if (ear != null) return; val c = c0.applicationContext; val lm = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val e = object : LocationListener { override fun onLocationChanged(l: Location) { at(c, l) }; @Deprecated("") override fun onStatusChanged(p: String?, s: Int, x: Bundle?) {}; override fun onProviderEnabled(p: String) {}; override fun onProviderDisabled(p: String) {} }; ear = e
        for (p in listOf(LocationManager.GPS_PROVIDER, "fused")) if (p in lm.allProviders) runCatching { lm.requestLocationUpdates(p, 3000L, 0f, e, Looper.getMainLooper()) }
        val b = object : Runnable { override fun run() { tick(c); sp(c).edit().putLong("going_seen", System.currentTimeMillis()).apply(); hand.postDelayed(this, 5000L) } }; beat = b; hand.postDelayed(b, 5000L) }
    fun deaf(c: Context) { ear?.let { e -> runCatching { (c.getSystemService(Context.LOCATION_SERVICE) as LocationManager).removeUpdates(e) } }; ear = null; beat?.let { hand.removeCallbacks(it) }; beat = null; follow(null); answer(c) }
    private val FOOT = setOf("walk", "car")

    /** The card over the lower part of the map: the stop, how far it is, the stops until there, and one large button. */
    @Composable fun Card(c: Context, amoled: Boolean, small: Boolean, modifier: Modifier) {
        val r = ring ?: return; val t = T; val black = amoled || t.dark; val ink = if (black) Color.White else Color(0xFF15171B); val hot = if (r.missed) Color(0xFFE8453C) else Color(0xFFFF9F1C)
        val pulse by rememberInfiniteTransition(label = "wake").animateFloat(.35f, 1f, infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "wake")
        val shape = RoundedCornerShape(t.radius.coerceAtMost(28.dp))
        Column(modifier.widthIn(max = 560.dp).fillMaxWidth().clip(shape).background(if (black) Color.Black else Color.White).border(if (small) 3.dp else 5.dp, hot.copy(alpha = pulse), shape)
            // a touch beside the button does nothing, and does not reach the map under the card
            .clickable(remember { MutableInteractionSource() }, null) {}.padding(if (small) 10.dp else 20.dp), verticalArrangement = Arrangement.spacedBy(if (small) 4.dp else 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MapGlyph(glyphOf(r.leg.mode), hot, if (small) 22.dp else 40.dp)
                Column(Modifier.weight(1f)) {
                    if (!r.missed && !small) Text(tr("Wake up!", "Uyan!"), color = hot, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(if (r.missed) words(r) else tr("Get off at ${r.leg.to}", "${r.leg.to} durağında in"), color = ink, fontSize = if (small) 14.sp else 26.sp, lineHeight = if (small) 17.sp else 31.sp, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    val u = under(r); if (u.isNotEmpty()) Text(u, color = ink.copy(alpha = .75f), fontSize = if (small) 12.sp else 17.sp, maxLines = 1) } }
            if (small) return@Column
            // the ride as a line of stops: where one is, and the stop to get off at
            val s = r.leg.stopPts; if (!r.missed && s.size > 1) { val whole = r.leg.let { l -> remember(l) { var m = 0.0; for (k in 1 until l.coords.size) m += MapNav.meters(l.coords[k - 1][1], l.coords[k - 1][0], l.coords[k][1], l.coords[k][0]); m } }.coerceAtLeast(1.0)
                Canvas(Modifier.fillMaxWidth().height(26.dp)) { val y = size.height / 2; val x0 = 12.dp.toPx(); val x1 = size.width - 12.dp.toPx(); val at = x0 + (x1 - x0) * (1 - metres / whole).coerceIn(0.0, 1.0).toFloat()
                    drawLine(ink.copy(alpha = .22f), Offset(x0, y), Offset(x1, y), 5.dp.toPx(), StrokeCap.Round); drawLine(hot, Offset(x0, y), Offset(at, y), 5.dp.toPx(), StrokeCap.Round)
                    if (s.size < 40) for (k in s.indices) drawCircle(ink.copy(alpha = .5f), 2.6.dp.toPx(), Offset(x0 + (x1 - x0) * k / s.lastIndex, y))
                    drawCircle(hot, 10.dp.toPx(), Offset(x1, y)); drawCircle(if (black) Color.Black else Color.White, 5.dp.toPx(), Offset(x1, y)); drawCircle(Color(0xFF2F7BF6), (7 + 2 * pulse).dp.toPx(), Offset(at, y)); drawCircle(Color.White, 3.dp.toPx(), Offset(at, y)) } }
            PButton(tr("I'm awake", "Uyandım"), Modifier.fillMaxWidth()) { answer(c) }
        }
    }
}
