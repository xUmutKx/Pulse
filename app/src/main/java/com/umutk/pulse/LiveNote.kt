package com.umutk.pulse

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Live notifications (Android 16 Live Updates; Samsung shows them as its "Live notifications" / Now Bar): an ongoing notification becomes a
 * chip at the top left of the status bar, beside the clock, and a card on the lock screen, so a timer, a stopwatch, a recording or a download
 * is seen without opening the notification panel.
 *
 * The system only promotes a plain notification (ongoing, a title, not colourised, no custom view, standard / big text / progress style, a
 * channel above IMPORTANCE_MIN), so on 16 the notification is rebuilt that way. Older Android gets it back unchanged.
 */
object LiveNote {
    /** Preference (app_prefs) that turns Pulse's live notifications off; on by default. */
    const val PREF = "live_notes"

    fun enabled(c: Context) = c.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).getBoolean(PREF, true)

    /**
     * [chip] is the short text of the status-bar chip (7 characters read best). [whenMs] is the wall-clock end (count down) or start
     * (count up) of a chronometer that ticks by itself; null for none. [total] > 0 adds a progress bar with [done] of it.
     */
    fun promote(c: Context, n: Notification, chip: String, whenMs: Long? = null, countDown: Boolean = false, total: Int = 0, done: Int = 0, accent: Int = 0): Notification {
        if (Build.VERSION.SDK_INT < 36 || !enabled(c)) return n
        return runCatching {
            val b = Notification.Builder.recoverBuilder(c, n)
            b.setColorized(false).setOngoing(true).setShortCriticalText(chip.take(12))
            b.extras.putBoolean("android.requestPromotedOngoing", true)
            if (whenMs != null) b.setWhen(whenMs).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(countDown)
            else b.setUsesChronometer(false)
            if (total > 0) {
                val seg = Notification.ProgressStyle.Segment(total).apply { if (accent != 0) setColor(accent) }
                b.setStyle(Notification.ProgressStyle().setProgressSegments(listOf(seg)).setProgress(done.coerceIn(0, total)).setStyledByProgress(false))
            } else b.setStyle(Notification.BigTextStyle().bigText(n.extras.getCharSequence(Notification.EXTRA_TEXT) ?: ""))
            // a group summary is never promoted: the notification stands alone
            b.setGroupSummary(false)
            b.build()
        }.getOrDefault(n)
    }

    /** Whether the system lets this app's live notifications show as chips (Android 16; the user can turn it off per app). */
    fun allowed(c: Context): Boolean = Build.VERSION.SDK_INT < 36 ||
        runCatching { (c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).canPostPromotedNotifications() }.getOrDefault(true)

    /** The system page of this app's live notifications (Android 16), else its notification settings. */
    fun openSettings(c: Context) {
        val pkg = c.packageName
        val first = Intent("android.settings.APP_NOTIFICATION_PROMOTION_SETTINGS").putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, pkg)
        val second = Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, pkg)
        for (i in listOf(first, second)) {
            if (runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
        }
    }

    /** Samsung keeps third-party live notifications behind "Live notifications for all apps" in Developer options on some One UI builds. */
    fun samsung() = Build.MANUFACTURER.equals("samsung", true)

    fun openDeveloperOptions(c: Context) {
        runCatching { c.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    /** A pinned live notification never goes by a swipe; the channel stays quiet (no sound, no badge) and above MIN so it can be promoted. */
    fun channel(c: Context, id: String, name: String) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = c.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(id) != null) return
        nm.createNotificationChannel(QuietChannel(id, name, NotificationManager.IMPORTANCE_LOW).apply {
            enableVibration(false); setSound(null, null); lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        })
    }
}

/**
 * One row under a timer or stopwatch: shown only when the chip beside the clock may not appear (Android 16 with live notifications off
 * for Pulse, or a Samsung phone, where third-party live notifications can be kept behind a Developer options switch). A tap opens that page.
 */
@Composable
fun LiveNoteRow() {
    if (Build.VERSION.SDK_INT < 36) return
    val ctx = LocalContext.current
    var allowed by remember { mutableStateOf(LiveNote.allowed(ctx)) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) allowed = LiveNote.allowed(ctx) }
        owner.lifecycle.addObserver(o)
        onDispose { owner.lifecycle.removeObserver(o) }
    }
    val sam = LiveNote.samsung()
    if (allowed && !sam) return
    val title = if (!allowed) tr("Live notifications are off", "Canlı bildirimler kapalı")
        else tr("Live notifications for all apps", "Tüm uygulamalar için canlı bildirimler")
    val sub = if (!allowed) tr("Chip beside the clock", "Saatin yanındaki çip") else tr("Developer options", "Geliştirici seçenekleri")
    Row(Modifier.fillMaxWidth().clickable { if (!allowed) LiveNote.openSettings(ctx) else LiveNote.openDeveloperOptions(ctx) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        PIcon("bell", Look.accent, 22.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = T.text, fontSize = 14.sp)
            Text(sub, color = T.sub, fontSize = 12.sp)
        }
        PIcon("chevron", T.sub, 18.dp, Modifier.graphicsLayer { rotationZ = -90f })
    }
}
