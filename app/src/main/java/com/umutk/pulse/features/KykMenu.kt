package com.umutk.pulse.features

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.umutk.pulse.PCard
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * The KYK (GSB dormitory) menu: breakfast and dinner for every day of a month, loaded from text (what an AI reads off a photo of the
 * printed menu, in the format of [prompt]). Notices: breakfast at 07:30, dinner at 15:00 and 21:00, tomorrow's breakfast at 22:30.
 */
object Kyk {
    class Meal(val kind: String, val dishes: List<MealMenu.Dish>)   // kind: b breakfast, l lunch, d dinner
    class KDay(val key: String, val meals: List<Meal>)

    private fun p(c: Context) = c.getSharedPreferences("kyk_menu", Context.MODE_PRIVATE)
    fun notifyOn(c: Context) = p(c).getBoolean("notify", true)
    fun setNotify(c: Context, v: Boolean) { p(c).edit().putBoolean("notify", v).apply(); schedule(c) }
    /** The hours of a meal (minutes of the day): breakfast 06:30-11:00, lunch 11:30-14:00, dinner 16:00-23:00 unless set. */
    fun hours(c: Context, k: String): Pair<Int, Int> = when (k) { "b" -> 390 to 660; "l" -> 690 to 840; else -> 960 to 1380 }.let { (s, e) -> p(c).getInt("${k}s", s) to p(c).getInt("${k}e", e) }
    fun setHours(c: Context, k: String, s: Int, e: Int) { p(c).edit().putInt("${k}s", s).putInt("${k}e", e).apply() }
    fun mealName(k: String) = when (k) { "b" -> tr("Breakfast", "Kahvaltı"); "l" -> tr("Lunch", "Öğle"); else -> tr("Dinner", "Akşam yemeği") }

    /** What to ask an AI with the photo of the menu: its answer is pasted straight in. */
    fun prompt(): String {
        val y = Calendar.getInstance().get(Calendar.YEAR)
        return "Bu fotoğraftaki yemek menüsünü oku ve SADECE aşağıdaki biçimde düz metin olarak yaz. Açıklama, başlık, tablo, kod bloğu veya başka hiçbir şey ekleme.\n\n" +
            "$y-12-01\nKahvaltı: yemek 1, yemek 2, yemek 3\nAkşam: yemek 1, yemek 2, yemek 3, yemek 4\n\n$y-12-02\nKahvaltı: ...\nAkşam: ...\n\n" +
            "Kurallar:\n- Menüdeki her gün için bir blok yaz; tarih YYYY-AA-GG biçiminde olsun (yıl yazmıyorsa $y).\n" +
            "- Yemekleri virgülle ayır, fotoğraftaki adlarıyla yaz.\n- Öğle yemeği varsa 'Öğle:' satırı ekle.\n" +
            "- Kalori yazıyorsa yemeğin yanına (250 kcal) biçiminde ekle.\n- Okunamayan yemeği tahmin etme, atla."
    }

    // ---- reading the text ----
    private val months = listOf("ocak", "şubat", "mart", "nisan", "mayıs", "haziran", "temmuz", "ağustos", "eylül", "ekim", "kasım", "aralık")
    private fun dateKey(line: String): String? {
        val y0 = Calendar.getInstance().get(Calendar.YEAR)
        Regex("""\b(\d{4})[-./](\d{1,2})[-./](\d{1,2})\b""").find(line)?.let { m -> val (y, mo, d) = m.destructured; return "%04d-%02d-%02d".format(y.toInt(), mo.toInt(), d.toInt()) }
        Regex("""\b(\d{1,2})[./](\d{1,2})[./](\d{2,4})\b""").find(line)?.let { m -> val (d, mo, y) = m.destructured; val yy = y.toInt().let { if (it < 100) 2000 + it else it }; return "%04d-%02d-%02d".format(yy, mo.toInt(), d.toInt()) }
        val low = line.lowercase(java.util.Locale("tr"))
        Regex("""\b(\d{1,2})\s+(${months.joinToString("|")})(?:\s+(\d{4}))?""").find(low)?.let { m -> val mo = months.indexOf(m.groupValues[2]) + 1; val y = m.groupValues[3].toIntOrNull() ?: y0; return "%04d-%02d-%02d".format(y, mo, m.groupValues[1].toInt()) }
        return null
    }
    private fun kindOf(label: String): String? {
        val l = label.lowercase(java.util.Locale("tr")).trim()
        return when { l.startsWith("kahvalt") || l.startsWith("breakfast") || l.startsWith("sabah") -> "b"; l.startsWith("öğle") || l.startsWith("ogle") || l.startsWith("lunch") -> "l"
            l.startsWith("akşam") || l.startsWith("aksam") || l.startsWith("dinner") || l.startsWith("supper") -> "d"; else -> null }
    }
    private fun dish(raw: String): MealMenu.Dish? {
        var s = raw.trim().trimStart('-', '•', '*', '·').trim()
        val k = Regex("""\(?\s*(\d{2,4})\s*(?:kcal|kal|cal)\s*\)?""", RegexOption.IGNORE_CASE).find(s)
        val kcal = k?.groupValues?.get(1)?.toIntOrNull() ?: 0
        if (k != null) s = s.removeRange(k.range).trim()
        s = s.trim(',', ';', '.').trim()
        return if (s.length < 2) null else MealMenu.Dish(s, "", kcal)
    }
    fun parse(text: String): List<KDay> {
        val out = LinkedHashMap<String, LinkedHashMap<String, MutableList<MealMenu.Dish>>>()
        var day: String? = null; var kind = "d"
        for (line0 in text.replace("```", "").lines()) {
            val line = line0.trim().trim('*', '#').trim()
            if (line.isEmpty()) continue
            val dk = dateKey(line)
            if (dk != null && line.length < 40) { day = dk; kind = "b"; out.getOrPut(dk) { LinkedHashMap() }; continue }
            val d = day ?: continue
            val colon = line.indexOf(':')
            val head = if (colon in 1..20) kindOf(line.substring(0, colon)) else kindOf(line)?.takeIf { line.length < 20 }
            val body = if (head != null) (if (colon in 1..20) line.substring(colon + 1) else "") else line
            if (head != null) kind = head
            val list = out.getOrPut(d) { LinkedHashMap() }.getOrPut(kind) { ArrayList() }
            body.split(',', ';', '|').mapNotNull { dish(it) }.forEach { list += it }
        }
        // the same text twice in a meal is shown once
        return out.map { (k, m) -> KDay(k, listOf("b", "l", "d").mapNotNull { kk -> m[kk]?.let { MealMenu.uniq(it) }?.takeIf { it.isNotEmpty() }?.let { Meal(kk, it) } }) }.filter { it.meals.isNotEmpty() }.sortedBy { it.key }
    }

    fun days(c: Context): List<KDay> = runCatching {
        val a = JSONArray(p(c).getString("days", "[]"))
        (0 until a.length()).map { i -> a.getJSONObject(i).let { o -> KDay(o.getString("k"), o.getJSONArray("m").let { ma -> (0 until ma.length()).map { j -> ma.getJSONObject(j).let { mo ->
            Meal(mo.getString("t"), MealMenu.uniq(mo.getJSONArray("d").let { da -> (0 until da.length()).map { q -> da.getJSONObject(q).let { MealMenu.Dish(it.getString("n"), "", it.optInt("c")) } } })) } } }) } }
    }.getOrDefault(emptyList())
    /** New days are merged in (a new month next to the old one; a day given again is replaced). */
    fun merge(c: Context, add: List<KDay>): List<KDay> {
        val all = (days(c).associateBy { it.key } + add.associateBy { it.key }).values.sortedBy { it.key }
        p(c).edit().putString("days", JSONArray().also { a -> all.forEach { d -> a.put(JSONObject().put("k", d.key).put("m", JSONArray().also { ma -> d.meals.forEach { m ->
            ma.put(JSONObject().put("t", m.kind).put("d", JSONArray().also { da -> m.dishes.forEach { da.put(JSONObject().put("n", it.name).put("c", it.kcal)) } })) } })) } }.toString()).apply()
        schedule(c); return all
    }
    fun clear(c: Context) { p(c).edit().remove("days").apply() }

    // ---- the calendar: each meal an event at its hours ----
    fun toCalendar(c: Context, list: List<KDay>): Int {
        if (c.checkSelfPermission(android.Manifest.permission.WRITE_CALENDAR) != android.content.pm.PackageManager.PERMISSION_GRANTED) return -1
        val cals = com.umutk.pulse.CalData.calendars(c).filter { it.writable }
        runCatching { com.umutk.pulse.CalPrefs.load(c) }
        val cal = cals.firstOrNull { it.id == com.umutk.pulse.CalPrefs.defCal } ?: cals.firstOrNull() ?: return 0
        var n = 0
        for (d in list) for (m in d.meals) runCatching {
            val (hs, he) = hours(c, m.kind)
            val base = d.key.split('-').map { it.toInt() }.let { (y, mo, dd) -> Calendar.getInstance().apply { clear(); set(y, mo - 1, dd, 0, 0) } }.timeInMillis
            val s = base + hs * 60_000L; val e = base + he * 60_000L
            val title = "KYK " + mealName(m.kind) + ": " + m.dishes.take(3).joinToString(", ") { it.name }
            if (com.umutk.pulse.CalData.events(c, s, e).none { it.title == title }) {
                val desc = m.dishes.joinToString("\n") { "• " + it.name + if (it.kcal > 0) " · ${it.kcal} kcal" else "" }
                if (com.umutk.pulse.CalData.save(c, 0L, cal.id, title, "", desc, false, s, e, null, emptyList())) n++
            }
        }
        return n
    }

    // ---- the notices: 07:30 breakfast, 15:00 and 21:00 dinner, 22:30 tomorrow's breakfast ----
    private val SLOTS = listOf(Triple(7 * 60 + 30, "b", 0), Triple(15 * 60, "d", 0), Triple(21 * 60, "d", 0), Triple(22 * 60 + 30, "b", 1))
    private fun pi(c: Context, flags: Int) = PendingIntent.getBroadcast(c, 4421, Intent(c, MealMenuReceiver::class.java).setAction("com.umutk.pulse.KYK"), flags or PendingIntent.FLAG_IMMUTABLE)
    fun schedule(c: Context) {
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        pi(c, PendingIntent.FLAG_NO_CREATE)?.let { am.cancel(it) }
        if (!notifyOn(c) || days(c).isEmpty()) return
        val now = Calendar.getInstance()
        val next = SLOTS.flatMap { (t, _, _) -> listOf(0, 1).map { add -> Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, add); set(Calendar.HOUR_OF_DAY, t / 60); set(Calendar.MINUTE, t % 60); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) } } }
            .filter { it.after(now) }.minByOrNull { it.timeInMillis } ?: return
        runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pi(c, PendingIntent.FLAG_UPDATE_CURRENT) ?: return) }
    }
    /** The notice due now (the slot that has just passed), then the next one is set. */
    fun fire(c: Context) {
        try {
            val now = Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }
            val slot = SLOTS.filter { it.first <= now + 1 }.maxByOrNull { it.first } ?: return
            if (now - slot.first > 20) return
            val key = MealMenu.todayKey(slot.third)
            val meal = days(c).firstOrNull { it.key == key }?.meals?.firstOrNull { it.kind == slot.second } ?: return
            val nm = c.getSystemService(NotificationManager::class.java) ?: return
            if (android.os.Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel("kyk_menu", "KYK", NotificationManager.IMPORTANCE_DEFAULT))
            val open = c.packageManager.getLaunchIntentForPackage(c.packageName)?.apply { putExtra("start", "toolkit:meal"); addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            val tap = open?.let { PendingIntent.getActivity(c, 4422, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) }
            val (hs, he) = hours(c, meal.kind)
            val title = (if (slot.third == 1) tr("Tomorrow", "Yarın") + " · " else "") + mealName(meal.kind) + "  " + "%02d:%02d–%02d:%02d".format(hs / 60, hs % 60, he / 60, he % 60)
            val n = NotificationCompat.Builder(c, "kyk_menu").setSmallIcon(android.R.drawable.ic_menu_agenda)
                .setLargeIcon(runCatching { android.graphics.BitmapFactory.decodeResource(c.resources, com.umutk.pulse.R.drawable.gsb_logo) }.getOrNull())
                .setContentTitle(title).setContentText(meal.dishes.joinToString(", ") { it.name })
                .setStyle(NotificationCompat.BigTextStyle().bigText(meal.dishes.joinToString("\n") { "• " + it.name }))
                .setAutoCancel(true).apply { if (tap != null) setContentIntent(tap) }.build()
            try { NotificationManagerCompat.from(c).notify(4421, n) } catch (_: SecurityException) { }
        } finally { schedule(c) }
    }
}

/** A month to pick a day from; the days that have a menu carry a dot. */
@Composable
internal fun MiniCal(keys: Set<String>, picked: String?, onPick: (String) -> Unit) {
    val start = (picked ?: MealMenu.todayKey(0)).split('-').map { it.toInt() }
    var ym by remember { mutableIntStateOf(start[0] * 12 + start[1] - 1) }
    val y = ym / 12; val m = ym % 12
    val cal = Calendar.getInstance().apply { clear(); set(y, m, 1) }
    val lead = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7   // Monday first
    val n = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val today = MealMenu.todayKey(0)
    val names = java.text.DateFormatSymbols(java.util.Locale.getDefault()).months
    var full by remember { mutableStateOf(false) }
    PCard(Modifier.animateContentSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(CircleShape).clickable { ym-- }, contentAlignment = Alignment.Center) { PIcon("back", T.sub, 18.dp) }
            Text(names[m].replaceFirstChar { it.uppercase() } + " $y", color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            Box(Modifier.size(36.dp).clip(CircleShape).clickable { ym++ }, contentAlignment = Alignment.Center) { PIcon("forward", T.sub, 18.dp) }
            // folded: only the week of the picked day (today at first); open: the whole month
            Box(Modifier.size(36.dp).clip(CircleShape).clickable { full = !full }, contentAlignment = Alignment.Center) { PIcon("chevron", T.sub, 18.dp, Modifier.graphicsLayer { rotationZ = if (full) 180f else 0f }) }
        }
        val wd = java.text.DateFormatSymbols(java.util.Locale.getDefault()).shortWeekdays
        Row(Modifier.fillMaxWidth()) { listOf(2, 3, 4, 5, 6, 7, 1).forEach { Text(wd[it].take(2), color = T.sub, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) } }
        val focusDay = (picked ?: today).split('-').map { it.toInt() }.let { if (it[0] == y && it[1] == m + 1) it[2] else if (today.startsWith("%04d-%02d".format(y, m + 1))) today.takeLast(2).toInt() else 1 }
        val focusWeek = (focusDay - 1 + lead) / 7
        for (w in 0 until (lead + n + 6) / 7) if (full || w == focusWeek) Row(Modifier.fillMaxWidth()) {
            for (i in 0 until 7) {
                val d = w * 7 + i - lead + 1
                Box(Modifier.weight(1f).aspectRatio(1.25f).padding(2.dp), contentAlignment = Alignment.Center) {
                    if (d in 1..n) {
                        val k = "%04d-%02d-%02d".format(y, m + 1, d)
                        val on = k == picked; val has = k in keys
                        Box(Modifier.size(34.dp).clip(CircleShape).background(if (on) T.accent else Color.Transparent).border(if (k == today && !on) 1.dp else 0.dp, if (k == today && !on) T.accent else Color.Transparent, CircleShape)
                            .clickable(enabled = has) { onPick(k) }, contentAlignment = Alignment.Center) {
                            Text("$d", color = if (on) Color.White else if (has) T.text else T.sub.copy(alpha = .45f), fontSize = 13.sp, fontWeight = if (has) FontWeight.SemiBold else FontWeight.Normal)
                            if (has && !on) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp).size(4.dp).clip(CircleShape).background(T.accent))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun KykMenuTool() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var days by remember { mutableStateOf(Kyk.days(ctx)) }
    var pick by remember { mutableStateOf(days.firstOrNull { it.key >= MealMenu.todayKey(0) }?.key ?: days.lastOrNull()?.key) }
    var notify by remember { mutableStateOf(Kyk.notifyOn(ctx)) }
    var rev by remember { mutableIntStateOf(0) }
    fun toast(s: String) = android.widget.Toast.makeText(ctx, s, android.widget.Toast.LENGTH_SHORT).show()
    fun paste() {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val t = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString().orEmpty()
        val got = Kyk.parse(t)
        if (got.isEmpty()) { toast(tr("No menu in the copied text", "Kopyalanan yazıda menü yok")); return }
        days = Kyk.merge(ctx, got); pick = got.firstOrNull { it.key >= MealMenu.todayKey(0) }?.key ?: got.first().key
        toast(tr("${got.size} days added", "${got.size} gün eklendi"))
    }
    var waiting by remember { mutableStateOf(false) }
    fun all() {
        scope.launch {
            val n = withContext(Dispatchers.IO) { Kyk.toCalendar(ctx, days.filter { it.key >= MealMenu.todayKey(0) }) }
            toast(if (n >= 0) tr("Added to the calendar ($n)", "Takvime eklendi ($n)") else tr("No calendar access", "Takvim izni yok"))
        }
    }
    val perm = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { if (waiting) { waiting = false; all() } }
    fun hm(m: Int) = "%02d:%02d".format(m / 60, m % 60)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(com.umutk.pulse.R.drawable.gsb_logo), "GSB", Modifier.size(44.dp))
            Spacer(Modifier.width(10.dp))
            Text("KYK", color = T.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            // paste the menu (the AI's answer), copy the AI prompt, everything into the calendar
            Box(Modifier.size(40.dp).clip(CircleShape).clickable { paste() }, contentAlignment = Alignment.Center) { PIcon("paste", T.text, 20.dp) }
            Box(Modifier.size(40.dp).clip(CircleShape).clickable {
                (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("prompt", Kyk.prompt()))
                toast(tr("AI prompt copied", "AI komutu kopyalandı"))
            }, contentAlignment = Alignment.Center) { Text("AI", color = T.text, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            if (days.isNotEmpty()) Box(Modifier.size(40.dp).clip(CircleShape).clickable {
                if (ctx.checkSelfPermission(android.Manifest.permission.WRITE_CALENDAR) == android.content.pm.PackageManager.PERMISSION_GRANTED) all()
                else { waiting = true; perm.launch(arrayOf(android.Manifest.permission.READ_CALENDAR, android.Manifest.permission.WRITE_CALENDAR)) }
            }, contentAlignment = Alignment.Center) { PIcon("calendar", T.text, 20.dp) }
        }
        if (days.isNotEmpty()) {
            MiniCal(days.map { it.key }.toSet(), pick) { pick = it }
            days.firstOrNull { it.key == pick }?.let { d ->
                val nowMin = remember(rev) { java.util.Calendar.getInstance().let { it.get(java.util.Calendar.HOUR_OF_DAY) * 60 + it.get(java.util.Calendar.MINUTE) } }
                val isToday = d.key == MealMenu.todayKey(0)
                d.meals.forEach { m ->
                    val (hs, he) = remember(rev, m.kind) { Kyk.hours(ctx, m.kind) }
                    // a meal of today that is already over folds to its title (a tap opens it); a day in the past folds every meal
                    val over = d.key < MealMenu.todayKey(0) || (isToday && nowMin > he)
                    var openPast by remember(d.key, m.kind) { mutableStateOf(false) }
                    PCard(Modifier.graphicsLayer { alpha = if (over && !openPast) .6f else 1f }.clickable(enabled = over) { openPast = !openPast }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(Kyk.mealName(m.kind), color = T.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            // the hours of this meal: a tap sets the start, then the end
                            Text(hm(hs) + "–" + hm(he), color = T.accent, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                                android.app.TimePickerDialog(ctx, { _, h1, m1 ->
                                    android.app.TimePickerDialog(ctx, { _, h2, m2 -> Kyk.setHours(ctx, m.kind, h1 * 60 + m1, h2 * 60 + m2); rev++ }, he / 60, he % 60, true).show()
                                }, hs / 60, hs % 60, true).show()
                            }.padding(horizontal = 8.dp, vertical = 4.dp))
                            val k = m.dishes.sumOf { MealMenu.kcalOf(it).first }
                            if (k > 0) Text("$k kcal", color = T.sub, fontSize = 13.sp)
                        }
                        if (!over || openPast) m.dishes.forEach { DishRow(it) }
                    }
                }
            }
        }
        PCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PIcon("bell", T.sub, 20.dp); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("Notify", "Bildir"), color = T.text, fontSize = 15.sp)
                    Text("07:30 · 15:00 · 21:00 · 22:30", color = T.sub, fontSize = 12.sp)
                }
                PSwitch(notify, { notify = it; Kyk.setNotify(ctx, it) })
            }
        }
    }
}
