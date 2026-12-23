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
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.unit.dp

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

    /**
     * The picture of a bubble: [bmp] as a circle in the middle of an adaptive bitmap (the system masks the outer third away), on its own
     * average colour, so it is never cut or squashed. Bubbles refuse plain bitmap icons (TYPE_BITMAP throws), so this is what they get.
     */
    fun adaptive(bmp: Bitmap): IconCompat {
        val size = 216
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val cv = Canvas(out)
        val avg = runCatching { Bitmap.createScaledBitmap(bmp, 1, 1, true).getPixel(0, 0) }.getOrDefault(0xFF303030.toInt())
        cv.drawColor(avg or 0xFF000000.toInt())
        val inner = 148
        cv.drawBitmap(circle(bmp, inner), ((size - inner) / 2).toFloat(), ((size - inner) / 2).toFloat(), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        return IconCompat.createWithAdaptiveBitmap(out)
    }

    /** A white letter on a black circle with a thin rim, for a person without a picture. */
    fun letter(name: String, size: Int = 192): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val cv = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = android.graphics.Color.BLACK
        cv.drawOval(RectF(0f, 0f, size.toFloat(), size.toFloat()), p)
        val rim = size * .02f; p.style = Paint.Style.STROKE; p.strokeWidth = rim; p.color = 0xFF4A4A4A.toInt()
        cv.drawOval(RectF(rim, rim, size - rim, size - rim), p); p.style = Paint.Style.FILL
        val ch = name.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "?"
        p.color = android.graphics.Color.WHITE; p.textSize = size * .46f; p.textAlign = Paint.Align.CENTER
        p.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        cv.drawText(ch, size / 2f, size / 2f - (p.descent() + p.ascent()) / 2f, p)
        return out
    }

    /** The notification id of the bubble of [key] (see [pop]). */
    fun idOf(key: String) = 9100 + (key.hashCode() and 0xFFFF)

    /** Closes the bubble of [key]: its notification goes, and with it the bubble. */
    fun dismiss(c: Context, key: String) { runCatching { NotificationManagerCompat.from(c).cancel(idOf(key)) } }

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
    @Suppress("UNUSED_PARAMETER")
    fun pop(c: Context, key: String, title: String, picture: Bitmap?, intent: Intent, last: String?, fallbackIcon: Int = R.mipmap.ic_launcher, ask: Boolean = true, onFail: () -> Unit = {}): Boolean {
        if (!supported) return false
        if (!allowed(c)) { if (ask) openSettings(c); return false }
        return runCatching {
            // the face: the picture (or a letter) as an adaptive bitmap; a plain bitmap or a mipmap made the bubble's icon break or the bubble fail
            val pic = picture ?: letter(title)
            val icon = adaptive(pic)
            val person = Person.Builder().setName(title).setKey(key).setIcon(IconCompat.createWithBitmap(circle(pic))).setImportant(true).build()
            val sid = "bubble_$key"
            ShortcutManagerCompat.pushDynamicShortcut(c, ShortcutInfoCompat.Builder(c, sid)
                .setShortLabel(title).setLongLived(true).setIntent(intent.setAction(intent.action ?: Intent.ACTION_VIEW)).setPerson(person)
                .setExcludedFromSurfaces(1).setIcon(icon).build())
            val id = idOf(key)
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
            // the system may still not make it a bubble (bubbles off for the app or only for chosen conversations, Samsung's pop-up view):
            // then the plain notification goes, the settings open, and the caller shows the chat itself instead of nothing happening
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                val nm = c.getSystemService(NotificationManager::class.java)
                val bubbled = runCatching { nm.activeNotifications.any { it.id == id && (it.notification.flags and android.app.Notification.FLAG_BUBBLE) != 0 } }.getOrDefault(true)
                if (!bubbled) {
                    dismiss(c, key)
                    android.widget.Toast.makeText(c, tr("Bubbles are off for this app", "Bu uygulama için baloncuklar kapalı"), android.widget.Toast.LENGTH_SHORT).show()
                    if (ask) openSettings(c)
                    onFail()
                }
            }, 900)
            true
        }.getOrDefault(false)
    }
}

/**
 * The window of a chat bubble (Messages, Pulse AI): see-through with a tint of the look's colour over its page colour (pure black in AMOLED),
 * and, when [closeOnTop], a close (X) at the top right that ends the bubble. Called after [ExtraToolActivity]'s own setContent, it takes its place.
 */
fun androidx.activity.ComponentActivity.showAsBubble(lookId: String, closeOnTop: Boolean, onClose: () -> Unit, content: @androidx.compose.runtime.Composable () -> Unit) {
    window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(0))
    setContent {
        LookHost(transparent = true, lookId = lookId) { th ->
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides th.text) {
                Box(Modifier.fillMaxSize().background(bubbleTint(th))) {
                    Box(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) { content() }
                    if (closeOnTop) BubbleCloseButton(th.text, Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 8.dp, end = 8.dp), onClose)
                }
            }
        }
    }
}

/** The bubble's see-through page: the look's page colour at 80 % with its accent laid over it, a little stronger at the top. */
internal fun bubbleTint(th: PTheme): androidx.compose.ui.graphics.Brush {
    val base = if (th.dark) androidx.compose.ui.graphics.Color.Black else th.bg
    val acc = th.accent
    return androidx.compose.ui.graphics.Brush.verticalGradient(listOf(
        androidx.compose.ui.graphics.lerp(base, acc, .22f).copy(alpha = .84f),
        androidx.compose.ui.graphics.lerp(base, acc, .10f).copy(alpha = .78f),
        androidx.compose.ui.graphics.lerp(base, acc, .16f).copy(alpha = .84f)))
}

/** The close (X) of a bubble, drawn in the look's icon set. */
@androidx.compose.runtime.Composable
fun BubbleCloseButton(tint: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier, onClose: () -> Unit) {
    Box(modifier.size(36.dp).clip(androidx.compose.foundation.shape.CircleShape)
        .background(tint.copy(alpha = .12f)).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
        PIcon("close", tint, 18.dp)
    }
}
