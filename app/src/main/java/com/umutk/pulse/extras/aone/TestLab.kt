@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.umutk.pulse.extras.aone

import com.umutk.pulse.R
import android.os.Build
import androidx.compose.material3.Text
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Icon
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val CH = "aone_test"
private const val BASE = 714100
private fun nm(c: Context) = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
private fun allowed(c: Context) = androidx.core.app.NotificationManagerCompat.from(c).areNotificationsEnabled()

private fun numberIcon(n: Int): Icon {
    val b = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = -1; textSize = if (n < 10) 90f else 72f; textAlign = Paint.Align.CENTER; isFakeBoldText = true }
    Canvas(b).drawText("$n", 48f, 48f - (p.ascent() + p.descent()) / 2, p)
    return Icon.createWithBitmap(b)
}

/** Her biri ayrı grupta: sistem tek simgede toplamasın, numaradan sayılabilsin. */
private fun post(ctx: Context, count: Int) {
    val nm = nm(ctx)
    if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel(CH, "Test", NotificationManager.IMPORTANCE_DEFAULT).apply { setSound(null, null); enableVibration(false) })
    for (i in 1..count) {
        @Suppress("DEPRECATION")
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(ctx, CH) else Notification.Builder(ctx)
        if (Build.VERSION.SDK_INT >= 23) b.setSmallIcon(numberIcon(i)) else b.setSmallIcon(R.drawable.aone_tile)
        nm.notify(BASE + i, b.setContentTitle("Test $i / $count").setGroup("aone_test_$i").build())
    }
}

private fun clear(ctx: Context) {
    val nm = nm(ctx)
    for (i in 1..30) nm.cancel(BASE + i)
}

@Composable
fun NotifTest() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf("") }

    fun send(n: Int) = scope.launch {
        if (!allowed(ctx)) { Root.exec("pm grant ${ctx.packageName} android.permission.POST_NOTIFICATIONS"); delay(500) }
        clear(ctx); post(ctx, n)
        info = if (allowed(ctx)) "" else tl("Pulse için bildirim izni kapalı.")
    }
    fun status() = scope.launch {
        val r = Root.exec("echo \"status_bar_show_notification_icon=\$(settings get system status_bar_show_notification_icon)\"; " +
            "grep -h 'AOne-hook' /data/adb/lspd/log/modules_*.log 2>/dev/null | tail -25")
        info = if ("AOne-hook" in r.out) r.out else r.out + "\n" + tl("Modül SystemUI'da bu ayarla yüklenmemiş. LSPosed'de SystemUI seçili mi bak, sonra SystemUI'ı yeniden başlat.")
    }

    Sec("Bildirim testi") {
        Hint("Numaralı bildirim gönderir; durum çubuğunda kaç numara görüyorsan sınır odur.")
        ActRow {
            listOf(3, 6, 12, 20).forEach { n -> ActBtn("$n") { send(n) } }
            ActBtn("Temizle") { clear(ctx); info = "" }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NOutlined("Modül durumu", Modifier.weight(1f)) { status() }
            NOutlined("SystemUI'ı yeniden başlat", Modifier.weight(1f)) { scope.launch { Root.exec(REFRESH_ONEUI) } }
        }
        if (info.isNotBlank()) Text(info, style = MonoStyle, color = Cs.onSurfaceVariant)
    }
    Spacer(Modifier.height(10.dp))
}
