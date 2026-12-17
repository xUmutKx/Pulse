package com.umutk.pulse.extras.bookmarks

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.PButton
import com.umutk.pulse.PChip
import com.umutk.pulse.PIcon
import com.umutk.pulse.PNameField
import com.umutk.pulse.WinAlert
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

/*
 * What a saved link can do besides opening: become an app on the home screen (a web app opened by Bare or another browser,
 * never a WebView inside Pulse), get a short summary, ring a reminder, or go into the calendar.
 * The web app idea (read the site's own manifest for its name, start page and icon, then put it on the home screen)
 * comes from wrappli (github.com/arikw/wrappli, GPL-3.0); nothing of its code is used.
 */

/** Reads a page or a file from the web, following redirects; the start of it only. */
internal object BookmarkNet {
    private const val UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"

    /** (final address, bytes) or null. */
    fun bytes(url: String, max: Int, accept: String = "*/*"): Pair<String, ByteArray>? = runCatching {
        var u = url; var hops = 0
        while (hops < 5) {
            val c = URL(u).openConnection() as HttpURLConnection
            try {
                c.instanceFollowRedirects = false
                c.connectTimeout = 8000; c.readTimeout = 12000
                c.setRequestProperty("User-Agent", UA)
                c.setRequestProperty("Accept", accept)
                c.setRequestProperty("Accept-Language", if (java.util.Locale.getDefault().language == "tr") "tr,en;q=0.8" else "en,tr;q=0.5")
                val code = c.responseCode
                if (code in 300..399) { val loc = c.getHeaderField("Location") ?: return null; u = URL(URL(u), loc).toString(); hops++; continue }
                if (code !in 200..299) return null
                val buf = ByteArray(max); var n = 0
                c.inputStream.use { ins -> while (n < buf.size) { val r = ins.read(buf, n, buf.size - n); if (r < 0) break; n += r } }
                return u to buf.copyOf(n)
            } finally { c.disconnect() }
        }
        null
    }.getOrNull()

    fun text(url: String, max: Int, accept: String = "text/html,application/xhtml+xml"): Pair<String, String>? =
        bytes(url, max, accept)?.let { (u, b) -> u to String(b, Charsets.UTF_8) }
}

/** A site as an app on the home screen: the name, start page and icon from its own web app manifest, opened by a browser. */
object BookmarkWebApp {
    class Browser(val pkg: String, val label: String)
    class App(val name: String, val start: String, val icon: Bitmap?, val maskable: Boolean)

    private fun p(c: Context) = c.getSharedPreferences("bookmarks", Context.MODE_PRIVATE)

    /** The browsers on the phone, Bare first (the browser web apps are meant for), then the default one. */
    fun browsers(c: Context): List<Browser> {
        val pm = c.packageManager
        val view = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).addCategory(Intent.CATEGORY_BROWSABLE)
        val all = runCatching { pm.queryIntentActivities(view, android.content.pm.PackageManager.MATCH_ALL) }.getOrDefault(emptyList())
            .map { Browser(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .filter { it.pkg != c.packageName }
            .distinctBy { it.pkg }
        val def = runCatching { pm.resolveActivity(view, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName }.getOrNull()
        return all.sortedWith(compareBy<Browser>({ !isBare(it) }, { it.pkg != def }, { it.label.lowercase() }))
    }

    fun isBare(b: Browser) = b.label.trim().equals("Bare", true) || b.label.startsWith("Bare ", true) || b.pkg.split('.').any { it.equals("bare", true) }

    fun chosen(c: Context): String? = p(c).getString("webappBrowser", null)
    fun choose(c: Context, pkg: String) = p(c).edit().putString("webappBrowser", pkg).apply()

    /** Reads the page, its manifest and the best icon. Never null: a site without a manifest still gets its title and a letter icon. */
    fun read(c: Context, b: Bookmark): App {
        val (page, html) = BookmarkNet.text(b.url, 256 * 1024) ?: (b.url to "")
        fun attr(tag: String, name: String) = Regex("$name\\s*=\\s*[\"']([^\"']*)[\"']", RegexOption.IGNORE_CASE).find(tag)?.groupValues?.get(1)
        val links = Regex("<link[^>]+>", RegexOption.IGNORE_CASE).findAll(html).map { it.value }.toList()
        fun abs(base: String, href: String) = runCatching { URL(URL(base), BookmarkImport.unescape(href)).toString() }.getOrNull()

        var name = ""; var start = page; val icons = ArrayList<Triple<String, Int, Boolean>>() // url, size, maskable
        links.firstOrNull { attr(it, "rel")?.split(' ')?.any { r -> r.equals("manifest", true) } == true }?.let { attr(it, "href") }?.let { abs(page, it) }?.let { mu ->
            BookmarkNet.text(mu, 128 * 1024, "application/manifest+json,application/json,*/*")?.let { (mFinal, body) ->
                runCatching {
                    val m = JSONObject(body)
                    name = m.optString("short_name").ifBlank { m.optString("name") }.trim()
                    m.optString("start_url").takeIf { it.isNotBlank() }?.let { s -> abs(mFinal, s)?.let { start = it } }
                    val a = m.optJSONArray("icons")
                    for (i in 0 until (a?.length() ?: 0)) {
                        val o = a!!.optJSONObject(i) ?: continue
                        val src = abs(mFinal, o.optString("src")) ?: continue
                        if (o.optString("type").contains("svg") || src.endsWith(".svg", true)) continue
                        val size = o.optString("sizes").split(' ').mapNotNull { it.substringBefore('x').toIntOrNull() }.maxOrNull() ?: 0
                        icons += Triple(src, size, o.optString("purpose").contains("maskable"))
                    }
                }
            }
        }
        // no manifest icon: the apple-touch-icon, then the largest page icon, then the site's favicon
        if (icons.isEmpty()) {
            links.filter { attr(it, "rel")?.contains("icon", true) == true }.forEach { l ->
                val src = attr(l, "href")?.let { abs(page, it) } ?: return@forEach
                if (src.endsWith(".svg", true)) return@forEach
                val size = attr(l, "sizes")?.substringBefore('x')?.toIntOrNull() ?: if (attr(l, "rel")!!.contains("apple", true)) 180 else 32
                icons += Triple(src, size, false)
            }
            abs(page, "/favicon.ico")?.let { icons += Triple(it, 16, false) }
        }
        if (name.isBlank()) name = b.shownTitle.substringBefore(" | ").substringBefore(" - ").substringBefore(" – ").trim().take(30)
        // maskable icons first (they fill the launcher's shape), then the biggest; up to 192 px is plenty for a home screen
        val order = icons.sortedWith(compareBy<Triple<String, Int, Boolean>>({ !it.third }, { -minOf(it.second, 512) }))
        for ((src, _, mask) in order) {
            val bmp = BookmarkNet.bytes(src, 2 * 1024 * 1024, "image/*")?.second?.let { runCatching { BitmapFactory.decodeByteArray(it, 0, it.size) }.getOrNull() } ?: continue
            if (bmp.width < 16) continue
            return App(name.ifBlank { b.host }, start, scale(bmp, 192), mask)
        }
        return App(name.ifBlank { b.host }, start, letter(b.host), true)
    }

    private fun scale(b: Bitmap, px: Int): Bitmap = if (b.width <= px && b.height <= px) b else Bitmap.createScaledBitmap(b, px, px * b.height / b.width.coerceAtLeast(1), true)

    /** A letter on the site's colour, for a site with no usable icon. */
    private fun letter(host: String): Bitmap {
        val hues = listOf(0xFF5B8DEF, 0xFFE5534B, 0xFF57AB5A, 0xFFC69026, 0xFF986EE2, 0xFF39C5CF, 0xFFE0823D, 0xFFDB61A2)
        val bmp = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        cv.drawColor(hues[(host.hashCode() and 0x7fffffff) % hues.size].toInt())
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; textSize = 84f; textAlign = Paint.Align.CENTER; isFakeBoldText = true }
        cv.drawText((host.firstOrNull() ?: '?').uppercaseChar().toString(), 96f, 96f - (p.descent() + p.ascent()) / 2, p)
        return bmp
    }

    /** Puts the web app on the home screen; it opens in [pkg]'s own window. False when the launcher takes no pinned icons. */
    fun pin(c: Context, b: Bookmark, app: App, label: String, pkg: String?): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(c)) return false
        val open = Intent(Intent.ACTION_VIEW, Uri.parse(app.start)).addCategory(Intent.CATEGORY_BROWSABLE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NEW_DOCUMENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        if (pkg != null) open.setPackage(pkg)
        val bmp = app.icon ?: letter(b.host)
        val icon = if (app.maskable && android.os.Build.VERSION.SDK_INT >= 26) IconCompat.createWithAdaptiveBitmap(padForMask(bmp)) else IconCompat.createWithBitmap(bmp)
        val info = ShortcutInfoCompat.Builder(c, "webapp_" + Bookmarks.normalize(app.start).hashCode())
            .setShortLabel(label.ifBlank { app.name }.take(24)).setLongLabel(label.ifBlank { app.name })
            .setIcon(icon).setIntent(open).build()
        return runCatching { ShortcutManagerCompat.requestPinShortcut(c, info, null) }.getOrDefault(false)
    }

    /** An adaptive icon is drawn at 108 dp with 72 dp seen: a maskable icon's safe zone (80 %) fits once it sits in the middle 2/3 + margin. */
    private fun padForMask(b: Bitmap): Bitmap {
        val s = maxOf(b.width, b.height)
        val out = Bitmap.createBitmap((s * 1.125f).toInt(), (s * 1.125f).toInt(), Bitmap.Config.ARGB_8888)
        val cv = Canvas(out)
        cv.drawColor(b.getPixel(0, 0).let { if (android.graphics.Color.alpha(it) < 200) android.graphics.Color.WHITE else it })
        cv.drawBitmap(b, (out.width - b.width) / 2f, (out.height - b.height) / 2f, null)
        return out
    }
}

/** A short summary of a saved page: the simple one picks its key sentences on the phone; Pulse AI writes one with the model that is set. */
object BookmarkSummary {
    /** The readable text of a page: scripts, styles, menus and tags dropped. */
    fun pageText(url: String): String? {
        val html = BookmarkNet.text(url, 600 * 1024)?.second ?: return null
        val body = html
            .replace(Regex("<(script|style|noscript|svg|nav|header|footer|aside|form)[^>]*>.*?</\\1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .let { h -> Regex("<(article|main)[^>]*>(.*?)</\\1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(h)?.groupValues?.get(2)?.takeIf { it.length > 600 } ?: h }
            .replace(Regex("</(p|div|li|h[1-6]|br|tr|section)>|<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), " ")
        return BookmarkImport.unescape(body).lines().map { it.replace(Regex("\\s+"), " ").trim() }.filter { it.length > 40 }.joinToString("\n").takeIf { it.length > 80 }
    }

    /** The three sentences that carry the page's most used words, in the order they stand. */
    fun simple(text: String, n: Int = 3): String {
        val sentences = text.split(Regex("(?<=[.!?…])\\s+|\n")).map { it.trim() }.filter { it.length in 40..400 }.take(300)
        if (sentences.size <= n) return sentences.joinToString(" ")
        val stop = setOf("the", "and", "for", "that", "with", "this", "are", "was", "you", "your", "from", "have", "has", "but", "not", "they", "his", "her", "its", "our",
            "bir", "ve", "ile", "bu", "da", "de", "için", "gibi", "çok", "daha", "olan", "olarak", "ama", "ise", "her", "ne", "mi", "en", "o", "şu")
        fun words(s: String) = Bookmarks.fold(s).split(' ').filter { it.length > 2 && it !in stop }
        val freq = HashMap<String, Int>()
        sentences.forEach { s -> words(s).distinct().forEach { freq[it] = (freq[it] ?: 0) + 1 } }
        val scored = sentences.mapIndexed { i, s -> val w = words(s); Triple(i, s, if (w.isEmpty()) 0.0 else w.sumOf { freq[it] ?: 0 }.toDouble() / Math.sqrt(w.size.toDouble()) + (if (i < 3) 2.0 else 0.0)) }
        return scored.sortedByDescending { it.third }.take(n).sortedBy { it.first }.joinToString(" ") { it.second }
    }

    /** Pulse AI's summary, or null when no model is set. */
    suspend fun ai(c: Context, title: String, text: String): String? = com.umutk.pulse.extras.ai.AiEngine.once(c,
        tr("Summarise the web page the user sends in 3 short sentences, in English. Plain text only, no lists, no notes.",
            "Kullanıcının gönderdiği web sayfasını Türkçe, 3 kısa cümleyle özetle. Sadece düz metin; liste ya da not yok."),
        "$title\n\n${text.take(6000)}", 260)?.takeIf { it.isNotBlank() }
}

/** A reminder on a link: a notification at the chosen time that opens it. Inexact alarm, so no exact-alarm permission is needed. */
object BookmarkReminders {
    private const val CH = "bookmark_reminders"
    const val ACTION_FIRE = "com.umutk.pulse.bookmarks.REMIND"

    private fun pi(c: Context, id: String, flags: Int): PendingIntent? =
        PendingIntent.getBroadcast(c, ("bm" + id).hashCode(), Intent(c, BookmarkReminderReceiver::class.java).setAction(ACTION_FIRE).putExtra("id", id), flags or PendingIntent.FLAG_IMMUTABLE)

    fun set(c: Context, id: String, at: Long) {
        Bookmarks.edit(c, id) { it.copy(remind = at) }
        cancelAlarm(c, id)
        if (at <= System.currentTimeMillis()) return
        val p = pi(c, id, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        c.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
    }

    fun clear(c: Context, id: String) { Bookmarks.edit(c, id) { it.copy(remind = 0L) }; cancelAlarm(c, id) }

    private fun cancelAlarm(c: Context, id: String) {
        val p = pi(c, id, PendingIntent.FLAG_NO_CREATE) ?: return
        c.getSystemService(AlarmManager::class.java).cancel(p); p.cancel()
    }

    fun show(c: Context, b: Bookmark) {
        val nm = c.getSystemService(NotificationManager::class.java)
        if (android.os.Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel(CH, tr("Bookmark reminders", "Yer imi hatırlatmaları"), NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(c, ("bm" + b.id).hashCode(), Intent(Intent.ACTION_VIEW, Uri.parse(b.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(c, CH).setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(b.shownTitle).setContentText(b.summary.ifBlank { b.note.ifBlank { b.host } })
            .setStyle(NotificationCompat.BigTextStyle().bigText(b.summary.ifBlank { b.note.ifBlank { b.url } }))
            .setContentIntent(open).setAutoCancel(true).build()
        try { NotificationManagerCompat.from(c).notify(("bm" + b.id).hashCode(), n) } catch (e: SecurityException) { }
    }

    /** The phone's calendar app opens a new event for the link, at [at] for half an hour; nothing is saved without the person. */
    fun toCalendar(c: Context, b: Bookmark, at: Long) {
        val i = Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, b.shownTitle)
            .putExtra(CalendarContract.Events.DESCRIPTION, listOf(b.url, b.summary, b.note).filter { it.isNotBlank() }.joinToString("\n\n"))
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, at)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, at + 30 * 60_000L)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { c.startActivity(i) }.onFailure { Toast.makeText(c, tr("No calendar app", "Takvim uygulaması yok"), Toast.LENGTH_SHORT).show() }
    }
}

/** Fires a link reminder, and sets the reminders again after a reboot. */
class BookmarkReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val now = System.currentTimeMillis()
        if (i.action == Intent.ACTION_BOOT_COMPLETED) {
            Bookmarks.load(c).filter { it.remind > now }.forEach { BookmarkReminders.set(c, it.id, it.remind) }
            return
        }
        val id = i.getStringExtra("id") ?: return
        val b = Bookmarks.load(c).firstOrNull { it.id == id } ?: return
        Bookmarks.edit(c, id) { it.copy(remind = 0L) }
        BookmarkReminders.show(c, b)
    }
}

private fun timeText(at: Long): String = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT).format(java.util.Date(at))

/** Today's or tomorrow's [h]:00, whichever is still ahead. */
private fun nextAt(h: Int, plusDays: Int = 0): Long = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    add(Calendar.DAY_OF_YEAR, plusDays)
    if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
}.timeInMillis

/** The date and then the time, in the phone's own pickers (dark on the dark looks). */
private fun pickTime(c: Context, dark: Boolean, done: (Long) -> Unit) {
    val now = Calendar.getInstance()
    val theme = if (dark) android.R.style.Theme_DeviceDefault_Dialog_Alert else android.R.style.Theme_DeviceDefault_Light_Dialog_Alert
    android.app.DatePickerDialog(c, theme, { _, y, m, d ->
        android.app.TimePickerDialog(c, theme, { _, h, min ->
            done(Calendar.getInstance().apply { set(y, m, d, h, min, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis)
        }, 9, 0, android.text.format.DateFormat.is24HourFormat(c)).show()
    }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).apply { datePicker.minDate = now.timeInMillis - 1000 }.show()
}

/** Everything a link can do besides opening: summary, web app, reminder, calendar. */
@Composable
internal fun LinkActionsDialog(b0: Bookmark, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val w = LocalWindowLook.current
    val scope = rememberCoroutineScope()
    val rev = Bookmarks.rev.intValue
    val b = remember(rev) { Bookmarks.load(ctx).firstOrNull { it.id == b0.id } } ?: b0
    var busy by remember { mutableStateOf("") }
    var installing by remember { mutableStateOf(false) }
    var timing by remember { mutableStateOf<String?>(null) } // "remind" or "calendar"

    fun summarize(useAi: Boolean) {
        busy = tr("Reading the page…", "Sayfa okunuyor…")
        scope.launch {
            val text = withContext(Dispatchers.IO) { BookmarkSummary.pageText(b.url) } ?: b.desc.takeIf { it.length > 40 }
            if (text == null) { busy = ""; Toast.makeText(ctx, tr("The page could not be read", "Sayfa okunamadı"), Toast.LENGTH_SHORT).show(); return@launch }
            var s: String? = null
            if (useAi) {
                busy = tr("Pulse AI is summarising…", "Pulse AI özetliyor…")
                s = withContext(Dispatchers.Default) { runCatching { BookmarkSummary.ai(ctx.applicationContext, b.shownTitle, text) }.getOrNull() }
                if (s == null) Toast.makeText(ctx, tr("No Pulse AI model is set; the simple summary is used", "Pulse AI modeli seçili değil; basit özet kullanıldı"), Toast.LENGTH_LONG).show()
            }
            val sum = (s ?: withContext(Dispatchers.Default) { BookmarkSummary.simple(text) }).trim()
            Bookmarks.edit(ctx, b.id) { it.copy(summary = sum) }
            busy = ""
        }
    }

    WinAlert(
        onDismissRequest = onDismiss,
        title = { Text(b.shownTitle, color = w.text, maxLines = 2) },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (busy.isNotEmpty()) Text(busy, color = w.sub, fontSize = 13.sp)
                if (b.summary.isNotBlank()) {
                    Text(tr("Summary", "Özet"), color = w.sub, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(b.summary, color = w.text, fontSize = 14.sp)
                }
                ActionRow("details", tr("Simple summary", "Basit özet"), tr("Key sentences, on the phone", "Önemli cümleler, telefonda")) { summarize(false) }
                ActionRow("document", tr("Summary with Pulse AI", "Pulse AI ile özet"), tr("Uses the model set in Pulse AI", "Pulse AI'da seçili modeli kullanır")) { summarize(true) }
                ActionRow("apps", tr("Install as app", "Uygulama olarak kur"), tr("On the home screen, opens in Bare", "Ana ekranda, Bare'de açılır")) { installing = true }
                ActionRow("bell", tr("Remind me", "Hatırlat"), if (b.remind > System.currentTimeMillis()) timeText(b.remind) else tr("A notification that opens the link", "Bağlantıyı açan bir bildirim")) { timing = "remind" }
                if (b.remind > System.currentTimeMillis()) ActionRow("close", tr("Cancel the reminder", "Hatırlatmayı iptal et"), null) { BookmarkReminders.clear(ctx, b.id) }
                ActionRow("calendar", tr("Add to calendar", "Takvime ekle"), tr("The link and its summary in the event", "Etkinlikte bağlantı ve özeti")) { timing = "calendar" }
            }
        },
        confirmButton = { PButton(tr("Close", "Kapat"), onClick = onDismiss) },
    )

    timing?.let { kind ->
        val dark = w.dark
        fun done(at: Long) {
            if (kind == "remind") { BookmarkReminders.set(ctx, b.id, at); Toast.makeText(ctx, tr("Reminder: ", "Hatırlatma: ") + timeText(at), Toast.LENGTH_SHORT).show() }
            else BookmarkReminders.toCalendar(ctx, b, at)
            timing = null
        }
        WinAlert(
            onDismissRequest = { timing = null },
            title = { Text(if (kind == "remind") tr("Remind me", "Hatırlat") else tr("Add to calendar", "Takvime ekle"), color = w.text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        tr("In 1 hour", "1 saat sonra") to { System.currentTimeMillis() + 60 * 60_000L },
                        tr("This evening, 20:00", "Bu akşam 20:00") to { nextAt(20) },
                        tr("Tomorrow, 09:00", "Yarın 09:00") to { nextAt(9, if (Calendar.getInstance().get(Calendar.HOUR_OF_DAY) < 9) 1 else 0) },
                        tr("Saturday, 10:00", "Cumartesi 10:00") to {
                            Calendar.getInstance().apply {
                                set(Calendar.HOUR_OF_DAY, 10); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                                while (get(Calendar.DAY_OF_WEEK) != Calendar.SATURDAY || timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
                            }.timeInMillis
                        },
                    ).forEach { (label, at) -> ActionRow("history", label, null) { done(at()) } }
                    ActionRow("calendar", tr("Pick a day and time", "Gün ve saat seç"), null) { pickTime(ctx, dark) { done(it) } }
                }
            },
            confirmButton = { PButton(tr("Cancel", "İptal")) { timing = null } },
        )
    }

    if (installing) InstallDialog(b) { installing = false }
}

@Composable
private fun ActionRow(icon: String, title: String, sub: String?, onClick: () -> Unit) {
    val w = LocalWindowLook.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, w.text, 22.dp)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, color = w.text, fontSize = 15.sp)
            if (sub != null) Text(sub, color = w.sub, fontSize = 12.sp, maxLines = 2)
        }
    }
}

/** Reads the site's manifest, shows its icon and name, picks the browser (Bare first) and pins the web app. */
@Composable
private fun InstallDialog(b: Bookmark, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val w = LocalWindowLook.current
    val scope = rememberCoroutineScope()
    var app by remember { mutableStateOf<BookmarkWebApp.App?>(null) }
    var name by remember { mutableStateOf("") }
    val browsers = remember { BookmarkWebApp.browsers(ctx) }
    var pkg by remember { mutableStateOf(BookmarkWebApp.chosen(ctx)?.takeIf { p -> browsers.any { it.pkg == p } } ?: browsers.firstOrNull()?.pkg) }
    LaunchedEffect(b.url) {
        val a = withContext(Dispatchers.IO) { BookmarkWebApp.read(ctx.applicationContext, b) }
        app = a; if (name.isBlank()) name = a.name
    }
    WinAlert(
        onDismissRequest = onDismiss,
        title = { Text(tr("Install as app", "Uygulama olarak kur"), color = w.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(w.text.copy(alpha = .06f)), contentAlignment = Alignment.Center) {
                        app?.icon?.let { androidx.compose.foundation.Image(it.asImageBitmap(), null, Modifier.size(56.dp)) }
                            ?: Text("…", color = w.sub)
                    }
                    Text(app?.start ?: tr("Reading the site…", "Site okunuyor…"), color = w.sub, fontSize = 12.sp, maxLines = 2, modifier = Modifier.padding(start = 12.dp))
                }
                PNameField(name, { name = it }, tr("Name", "Ad"), Modifier.fillMaxWidth())
                if (browsers.isEmpty()) Text(tr("No browser is installed", "Yüklü tarayıcı yok"), color = w.sub, fontSize = 13.sp)
                else {
                    Text(tr("Opens in", "Açılacağı tarayıcı"), color = w.sub, fontSize = 12.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(browsers) { br -> PChip(pkg == br.pkg, br.label) { pkg = br.pkg } } }
                    if (browsers.none { BookmarkWebApp.isBare(it) }) Text(tr("Bare is not installed: the app opens in the browser picked here.", "Bare yüklü değil: uygulama burada seçilen tarayıcıda açılır."), color = w.sub, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            PButton(tr("Add to home screen", "Ana ekrana ekle")) {
                val a = app ?: return@PButton
                pkg?.let { BookmarkWebApp.choose(ctx, it) }
                scope.launch {
                    val ok = BookmarkWebApp.pin(ctx, b, a, name.trim(), pkg)
                    Toast.makeText(ctx, if (ok) tr("Sent to the home screen", "Ana ekrana gönderildi") else tr("This launcher takes no pinned icons", "Bu başlatıcı sabitlenmiş simge almıyor"), Toast.LENGTH_SHORT).show()
                    if (ok) onDismiss()
                }
            }
        },
        dismissButton = { PButton(tr("Cancel", "İptal"), onClick = onDismiss) },
    )
}

