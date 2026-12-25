package com.umutk.pulse

import android.app.Activity
import java.util.WeakHashMap

/**
 * The one place that keeps every window's own look. All windows of a process share one [Look]; when a window goes to the background (home, the recent
 * apps), Pulse's own look is put back on it ([AppLookGuard.leave]), and the window came back in that one: an AMOLED app turned into a Windows look with an
 * accent. What the shared look held while the window was in front is noted when it is paused, and put back before its first frame when it returns.
 */
object LookKeeper {
    private class Kept(val theme: PTheme, val mode: String, val effect: String, val iconColor: Boolean, val iconLine: Boolean, val blurDp: Float, val blurTint: Float,
        val accent: Int, val window: String, val dynamic: Boolean, val seeThrough: Boolean, val corner: String, val resolved: PTheme?, val night: Int)

    private val kept = WeakHashMap<Activity, Kept>()
    private var front: java.lang.ref.WeakReference<Activity>? = null

    /** Pulse's own window reads its saved look itself. */
    private fun own(a: Activity) = a.javaClass == MainActivity::class.java
    private fun night(a: Activity) = a.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK

    /** An extra app is on the screen: a service that wants Pulse's look must not take it from that window. */
    val taken: Boolean get() = front?.get()?.let { !it.isFinishing && !own(it) } == true

    fun paused(a: Activity) {
        if (front?.get() === a) front = null
        if (own(a) || a.isFinishing) { kept.remove(a); return }
        kept[a] = Kept(Look.theme, Look.mode, Look.effect, Look.winIconColor, Look.winIconLine, Look.blurDp, Look.blurTint, Look.accentIdx, Look.windowTheme, Look.dynamic, Look.seeThrough, Look.corner, Look.resolved, night(a))
    }

    /** Called before the window draws again. A window with a look store of its own puts that one on after it, so a look changed meanwhile wins. */
    fun back(a: Activity) {
        val k = kept[a] ?: return
        Look.theme = k.theme; Look.mode = k.mode; Look.effect = k.effect; Look.winIconColor = k.iconColor; Look.winIconLine = k.iconLine
        Look.blurDp = k.blurDp; Look.blurTint = k.blurTint; Look.accentIdx = k.accent; Look.windowTheme = k.window
        Look.dynamic = k.dynamic; Look.seeThrough = k.seeThrough; Look.corner = k.corner
        // the phone went from light to dark meanwhile: the worked-out look is made again
        Look.resolved = if (k.night == night(a)) k.resolved else null
        LookTick.n++
    }

    fun resumed(a: Activity) { kept.remove(a); front = java.lang.ref.WeakReference(a) }
}
