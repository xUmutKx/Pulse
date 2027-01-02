package com.umutk.pulse.extras.maps

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock

/**
 * Which of two places the phone is said to be at is believed. The satellites had it right and then a mast kilometres off, or the town the connection comes from,
 * was newer and took its place: now a coarser fix never moves the dot while it agrees with the better one, and a leap no vehicle makes has to be said twice.
 */
internal object FixJudge {
    private var doubt: Location? = null
    private fun at(l: Location) = l.elapsedRealtimeNanos / 1_000_000L

    fun better(new: Location, old: Location?): Boolean {
        if (old == null) return true
        // worked out from the train's starts and stops: it goes on from a fix that has fallen silent, and gives way to the first real one
        if (new.provider == Tube.RAILS) return old.provider == Tube.RAILS || old.rough || at(new) - at(old) > 9_000L
        // the one held has not been heard again for half a minute: a fresh and fair one takes its place, wherever it says the phone is (the dot stayed at the old place)
        if (!new.rough && old.provider != Tube.RAILS && new.accuracy <= 200f && at(new) - at(old) > 30_000L && SystemClock.elapsedRealtime() - at(new) < 15_000L) { doubt = null; return true }
        if (old.provider == Tube.RAILS && !new.rough) { if (new.accuracy <= 80f) { doubt = null; return true }; if (new.distanceTo(old) <= new.accuracy + old.accuracy + 250f) return false }
        if (old.rough || new.rough) return stands(new, old)
        val dt = at(new) - at(old); if (dt < -2_000L) return false
        val far = new.distanceTo(old); val age = dt.coerceAtLeast(0L) / 1000f
        // what one can have moved since: an airliner's 260 m/s once it is seen moving that fast, else a fast car's
        val reach = old.accuracy + new.accuracy + 60f + (if (old.hasSpeed() && old.speed > 45f) 300f else 45f) * age
        // a good fix is only as good as it is fresh: the phone may have walked, or ridden, away from it since. Kept for a quarter of an hour before, it held the dot in one place
        val pace = if (old.hasSpeed() && old.speed > 1.5f) old.speed * 1.2f else 1.5f
        if (far <= reach) {
            if (new.accuracy <= maxOf(old.accuracy * 1.5f, 35f) || new.accuracy <= old.accuracy + pace * age) { doubt = null; return true }
            // coarser, and it says nothing the better one does not say as well: the dot stays where it is
            if (far <= new.accuracy && age < 240f) return false
            if (age > 20f && new.accuracy <= maxOf(old.accuracy * 6f, 25f * age)) { doubt = null; return true }
        }
        // masts often name the same wrong place again and again: while the satellites spoke a moment ago they are not listened to
        if (new.accuracy > 100f && new.accuracy > old.accuracy * 3f && age < 40f) return false
        // somewhere else altogether: believed once a second one, some seconds later, says the same
        val d = doubt; if (d != null && at(new) - at(d) in 4_000L..180_000L && new.distanceTo(d) < new.accuracy + d.accuracy + 45f * (at(new) - at(d)) / 1000f && new.accuracy < 3000f) { doubt = null; return true }
        if (d == null || at(new) - at(d) > 180_000L || new.distanceTo(d) > new.accuracy + d.accuracy + 2000f) doubt = new
        return false
    }

    /** Among the guesses made while there is no real fix: a real one beats all, the place last seen beats the town of the connection, however old it is. */
    fun stands(new: Location, old: Location?): Boolean = old == null || rank(new) > rank(old) || rank(new) == rank(old) && new.accuracy <= old.accuracy * 1.2f
    private fun rank(l: Location) = when { !l.rough -> 3; l.provider == "beacons" -> 2; l.provider == "saved" -> 1; else -> 0 }
}

/**
 * The person says the dot is in the wrong place: every provider is asked for where the phone is now, and what they answer is believed over what was held.
 * [found] gets the first fresh answer, then only finer ones.
 */
@SuppressLint("MissingPermission")
internal fun askNow(c: Context, providers: List<String>, found: (Location) -> Unit) {
    val lm = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    var best = Float.MAX_VALUE
    val stop = android.os.CancellationSignal()
    val take = { l: Location? ->
        if (l != null && SystemClock.elapsedRealtimeNanos() - l.elapsedRealtimeNanos < 15_000_000_000L && l.accuracy < best && l.accuracy < 1500f) { best = l.accuracy; found(l) }
    }
    providers.forEach { p ->
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 31) lm.getCurrentLocation(p, android.location.LocationRequest.Builder(0L).setQuality(android.location.LocationRequest.QUALITY_HIGH_ACCURACY).setDurationMillis(20_000L).build(), stop, c.mainExecutor) { take(it) }
            else if (android.os.Build.VERSION.SDK_INT >= 30) lm.getCurrentLocation(p, stop, c.mainExecutor) { take(it) }
            else @Suppress("DEPRECATION") lm.requestSingleUpdate(p, object : android.location.LocationListener {
                override fun onLocationChanged(l: Location) = take(l)
                @Deprecated("Deprecated in Java") override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {}
            }, android.os.Looper.getMainLooper())
        }
    }
}

/** The best fix the phone still holds: a newer one is worth more, a coarse one less (a fresh mast kilometres off used to win over the satellites a minute before). */
@SuppressLint("MissingPermission")
internal fun lastFix(c: Context): Location? = runCatching {
    val lm = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager; val now = SystemClock.elapsedRealtimeNanos()
    lm.getProviders(true).mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.minByOrNull { it.accuracy + (now - it.elapsedRealtimeNanos) / 1e9f * 3f }
}.getOrNull()
