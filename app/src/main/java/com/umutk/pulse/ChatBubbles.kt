package com.umutk.pulse

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat

/**
 * A chat opened as a floating bubble (Android 11+), the system's own chat heads: used by Messages (one bubble per conversation) and Pulse AI
 * (one per chat). The bubble opens at once; the notification behind it stays hidden. Without the bubble permission the system's page for it opens.
 */
object ChatBubbles {
    private const val CH = "pulse_chat_bubbles"

    val supported get() = Build.VERSION.SDK_INT >= 30

    /** The app may show bubbles (the user's choice in the notification settings). */
    fun allowed(c: Context): Boolean {
        if (!supported) return false
        val nm = c.getSystemService(NotificationManager::class.java) ?: return false
        if (Build.VERSION.SDK_INT >= 31) return nm.bubblePreference != NotificationManager.BUBBLE_PREFERENCE_NONE
        @Suppress("DEPRECATION") return nm.areBubblesAllowed()
    }

    fun openSettings(c: Context) {
        runCatching {
            c.startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_BUBBLE_SETTINGS)
                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, c.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            runCatching { c.startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, c.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    private fun channel(c: Context): String {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = c.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CH) == null) nm.createNotificationChannel(
                NotificationChannel(CH, tr("Chat bubbles", "Sohbet baloncukları"), NotificationManager.IMPORTANCE_HIGH).apply {
                    setShowBadge(false); setSound(null, null); enableVibration(false)
                    if (Build.VERSION.SDK_INT >= 29) setAllowBubbles(true)
                })
        }
        return CH
    }

    /** [bmp] cut to a circle, for a person's picture in a bubble. */
    fun circle(bmp: Bitmap, size: Int = 192): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val cv = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        cv.drawOval(RectF(0f, 0f, size.toFloat(), size.toFloat()), p)
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        val s = minOf(bmp.width, bmp.height)
        cv.drawBitmap(bmp, android.graphics.Rect((bmp.width - s) / 2, (bmp.height - s) / 2, (bmp.width + s) / 2, (bmp.height + s) / 2), RectF(0f, 0f, size.toFloat(), size.toFloat()), p)
        return out
    }

    /** A drawable resource as a square bitmap (the bubble's picture must be a bitmap or an adaptive icon). */
    fun drawableBitmap(c: Context, res: Int, size: Int = 192): Bitmap? {
        val d = androidx.core.content.ContextCompat.getDrawable(c, res) ?: return null
        val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, size, size); d.draw(Canvas(b)); return b
    }

    /**
     * Opens [intent] (an activity allowed to be embedded) as a bubble for the conversation [key], named [title], with [picture].
     * [last] is the line the conversation shows under the bubble. False when bubbles are not possible (the settings page opened instead).
     */
    fun pop(c: Context, key: String, title: String, picture: Bitmap?, intent: Intent, last: String?, fallbackIcon: Int = R.mipmap.ic_launcher): Boolean {
        if (!supported) return false
        if (!allowed(c)) { openSettings(c); return false }
        return runCatching {
            val icon = picture?.let { IconCompat.createWithBitmap(circle(it)) } ?: IconCompat.createWithResource(c, fallbackIcon)
            val person = Person.Builder().setName(title).setKey(key).setIcon(icon).setImportant(true).build()
            val sid = "bubble_$key"
            ShortcutManagerCompat.pushDynamicShortcut(c, ShortcutInfoCompat.Builder(c, sid)
                .setShortLabel(title).setLongLived(true).setIntent(intent.setAction(intent.action ?: Intent.ACTION_VIEW)).setPerson(person)
                .setExcludedFromSurfaces(1).setIcon(icon).build())
            val id = 9100 + (key.hashCode() and 0xFFFF)
            var f = PendingIntent.FLAG_UPDATE_CURRENT; if (Build.VERSION.SDK_INT >= 31) f = f or PendingIntent.FLAG_MUTABLE
            val pi = PendingIntent.getActivity(c, id, intent, f)
            val me = Person.Builder().setName(tr("Me", "Ben")).build()
            val style = NotificationCompat.MessagingStyle(me).addMessage(last?.takeIf { it.isNotBlank() } ?: title, System.currentTimeMillis(), person)
            val n = NotificationCompat.Builder(c, channel(c))
                .setSmallIcon(android.R.drawable.stat_notify_chat)
                .setContentTitle(title).setStyle(style).setShortcutId(sid).addPerson(person)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE).setSilent(true).setContentIntent(pi)
                .setBubbleMetadata(NotificationCompat.BubbleMetadata.Builder(pi, icon).setDesiredHeight(640)
                    .setAutoExpandBubble(true).setSuppressNotification(true).build())
                .build()
            NotificationManagerCompat.from(c).notify(id, n)
            true
        }.getOrDefault(false)
    }
}
