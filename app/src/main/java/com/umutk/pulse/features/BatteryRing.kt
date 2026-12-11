package com.umutk.pulse.features

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PCard
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.extras.blackout.Privilege
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** The battery right now, read from the sticky broadcast and BatteryManager. */
internal class BatNow(val pct: Int, val charging: Boolean, val full: Boolean, val ma: Int, val volts: Float, val tempC: Float, val capMah: Int, val toFullMs: Long, val plug: String, val avgMa: Int = 0)

internal fun batNow(c: Context): BatNow {
    val bi = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val bm = c.getSystemService(BatteryManager::class.java)
    val level = bi?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
    val scale = (bi?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100).coerceAtLeast(1)
    val pct = level * 100 / scale
    val st = bi?.getIntExtra(BatteryManager.EXTRA_STATUS, 0) ?: 0
    val ua = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0
    val ma = if (kotlin.math.abs(ua) > 20000) ua / 1000 else ua
    val counter = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER) ?: 0
    // the charge counter is in µAh: the whole battery is what it holds now over the level
    val cap = if (counter > 0 && pct > 0) (counter / 1000L * 100 / pct).toInt() else 0
    val remain = runCatching { if (android.os.Build.VERSION.SDK_INT >= 28) bm?.computeChargeTimeRemaining() ?: -1L else -1L }.getOrDefault(-1L)
    val plug = when (bi?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)) {
        BatteryManager.BATTERY_PLUGGED_AC -> "AC"; BatteryManager.BATTERY_PLUGGED_USB -> "USB"; BatteryManager.BATTERY_PLUGGED_WIRELESS -> tr("Wireless", "Kablosuz"); else -> ""
    }
    val charging = st == BatteryManager.BATTERY_STATUS_CHARGING
    // every reading teaches the time-left model and the measured capacity
    runCatching { BatteryLog.rateSample(c, pct, charging); BatteryLog.sample(c, charging) }
    val avg = (bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE) ?: 0).let { if (kotlin.math.abs(it) > 20000) it / 1000 else it }
    return BatNow(pct, charging, st == BatteryManager.BATTERY_STATUS_FULL, ma,
        (bi?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0) / 1000f, (bi?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f, cap, remain, plug, avg)
}

private fun levelColor(p: Int): Color = when {
    p <= 15 -> Color(0xFFE5484D)
    p <= 35 -> Color(0xFFF5A524)
    else -> Color(0xFF30C26A)
}

/** The battery as a big ring that fills to its level (green, amber, red), the percentage inside, and the live numbers under it. */
@Composable
fun BatteryRingCard() {
    val ctx = LocalContext.current
    var b by remember { mutableStateOf<BatNow?>(null) }
    LaunchedEffect(Unit) { while (true) { b = withContext(Dispatchers.IO) { runCatching { batNow(ctx) }.getOrNull() }; delay(2000) } }
    val now = b ?: return
    val frac by animateFloatAsState(now.pct / 100f, tween(900), label = "bat")
    val col = levelColor(now.pct)
    PCard {
        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(210.dp)) {
                    val sw = 18.dp.toPx()
                    val at = Offset(sw / 2, sw / 2)
                    val sz = Size(size.width - sw, size.height - sw)
                    drawArc(col.copy(alpha = .16f), 135f, 270f, false, at, sz, style = Stroke(sw, cap = StrokeCap.Round))
                    drawArc(Brush.sweepGradient(listOf(col.copy(alpha = .75f), col, col.copy(alpha = .75f))), 135f, 270f * frac, false, at, sz, style = Stroke(sw, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PIcon("battery", col, 26.dp)
                    Text("${now.pct}%", color = T.text, fontSize = 52.sp, fontWeight = FontWeight.Bold)
                    Text(
                        when { now.full -> tr("Full", "Dolu"); now.charging -> tr("Charging", "Şarj oluyor") + if (now.plug.isNotEmpty()) " · ${now.plug}" else ""; else -> tr("On battery", "Pilde") },
                        color = T.sub, fontSize = 13.sp,
                    )
                }
            }
        }
        val power = kotlin.math.abs(now.ma) * now.volts / 1000f
        // the learnt rate first (steady); before it has learnt anything: the phone's own time to full, else the average current (not the current of the moment)
        val learnt = remember(now.pct, now.charging) { BatteryLog.minutesLeft(ctx, now.pct, now.charging) }
        // the fallback figure is smoothed too, so it does not jump with every reading
        var smooth by remember { mutableStateOf(0f) }
        val inst = if (!now.charging && now.capMah > 0) (if (now.avgMa != 0) now.avgMa else now.ma).let { a -> if (a != 0) now.capMah * now.pct / 100f / kotlin.math.abs(a) * 60f else 0f } else 0f
        LaunchedEffect(now) { if (inst > 0f) smooth = if (smooth <= 0f) inst else smooth * .9f + inst * .1f }
        val est = when {
            now.charging && learnt > 0 -> tr("Full in ≈ ", "Dolmasına ≈ ") + hm(learnt * 60_000L)
            now.charging && now.toFullMs > 0 -> tr("Full in ", "Dolmasına ") + hm(now.toFullMs)
            !now.charging && learnt > 0 -> tr("Left ≈ ", "Kalan ≈ ") + hm(learnt * 60_000L)
            !now.charging && smooth > 0f -> tr("Left ≈ ", "Kalan ≈ ") + hm((smooth * 60_000L).toLong())
            else -> ""
        }
        if (est.isNotEmpty()) Text(est, color = col, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterHorizontally))
        Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
            listOf(
                "${now.ma} mA" to tr("Current", "Akım"),
                "%.1f W".format(power) to tr("Power", "Güç"),
                com.umutk.pulse.Opt.temp(now.tempC) to tr("Temp", "Sıcaklık"),
                (if (now.capMah > 0) "${now.capMah} mAh" else "—") to tr("Capacity", "Kapasite"),
            ).forEach { (v, k) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(v, color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(k, color = T.sub, fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}

private fun hm(ms: Long): String { val m = ms / 60000; return if (m >= 60) tr("${m / 60} h ${m % 60} min", "${m / 60} sa ${m % 60} dk") else tr("$m min", "$m dk") }

/** One app's share of the battery: its use in mAh and as a part of all apps' use. */
internal class AppDrain(val pkg: String, val label: String, val mah: Double, val pct: Double, val fgMs: Long)

/**
 * Battery use by app. With root or Shizuku, Android's own estimate since the last full charge (dumpsys batterystats, "Estimated power use");
 * without, the screen time of each app today shares the charge used, which is an estimate and is marked as one.
 */
internal fun appDrain(c: Context): Pair<List<AppDrain>, Boolean> {
    val pm = c.packageManager
    val label = { p: String -> runCatching { pm.getApplicationInfo(p, 0).loadLabel(pm).toString() }.getOrDefault(p) }
    if (Privilege.mode == Privilege.Mode.None) runCatching { Privilege.detect() }
    if (Privilege.mode != Privilege.Mode.None) {
        val raw = runCatching { Privilege.run("dumpsys batterystats --charged").text }.getOrNull().orEmpty()
        val start = raw.indexOf("Estimated power use")
        if (start >= 0) {
            val byPkg = HashMap<String, Double>()
            // "UID u0a123: 45.2 ( cpu=… )" or "Uid u0a123: 45.2"; system uids by number
            val re = Regex("""^\s*(?:UID|Uid)\s+(u\d+a\d+|\d+):\s*([\d.]+)""", RegexOption.MULTILINE)
            for (m in re.findAll(raw.substring(start).substringBefore("\n\n  ", raw.substring(start)).take(60000))) {
                val id = m.groupValues[1]; val mah = m.groupValues[2].toDoubleOrNull() ?: continue
                val uid = if (id.startsWith("u")) { val u = id.substringAfter('u').substringBefore('a').toInt(); u * 100000 + 10000 + id.substringAfter('a').toInt() } else id.toInt()
                val pkg = pm.getPackagesForUid(uid)?.firstOrNull() ?: if (uid == 1000) "android" else continue
                byPkg[pkg] = (byPkg[pkg] ?: 0.0) + mah
            }
            val total = byPkg.values.sum()
            if (total > 0) return byPkg.entries.sortedByDescending { it.value }.take(40)
                .map { AppDrain(it.key, label(it.key), it.value, it.value * 100 / total, 0L) } to true
        }
    }
    // no privilege: today's screen time shares the charge used since the day began (or since the last full charge if later)
    val um = c.getSystemService(android.app.usage.UsageStatsManager::class.java) ?: return emptyList<AppDrain>() to false
    val cal = java.util.Calendar.getInstance().apply { set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0) }
    val stats = runCatching { um.queryAndAggregateUsageStats(cal.timeInMillis, System.currentTimeMillis()) }.getOrNull().orEmpty()
    val fg = stats.values.filter { it.totalTimeInForeground > 60_000 && pm.getLaunchIntentForPackage(it.packageName) != null }
    val sum = fg.sumOf { it.totalTimeInForeground }.toDouble()
    if (sum <= 0) return emptyList<AppDrain>() to false
    val avgMa = 260.0 // a phone with its screen on draws about this much on average
    return fg.sortedByDescending { it.totalTimeInForeground }.take(40).map {
        val share = it.totalTimeInForeground / sum
        val mah = it.totalTimeInForeground / 3_600_000.0 * avgMa
        AppDrain(it.packageName, label(it.packageName), mah, share * 100, it.totalTimeInForeground)
    } to false
}

/** The apps that used the battery, most first: icon, name, a bar, the share and mAh. */
@Composable
fun BatteryAppsCard() {
    val ctx = LocalContext.current
    var data by remember { mutableStateOf<Pair<List<AppDrain>, Boolean>?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(tick) { data = withContext(Dispatchers.IO) { runCatching { appDrain(ctx) }.getOrDefault(emptyList<AppDrain>() to false) } }
    // back from the usage access page (or any return to Pulse): read again, so the list is there at once once access is given
    val owner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(owner) {
        var first = true
        val obs = androidx.lifecycle.LifecycleEventObserver { _, ev -> if (ev == androidx.lifecycle.Lifecycle.Event.ON_RESUME) { if (first) first = false else tick++ } }
        owner.lifecycle.addObserver(obs); onDispose { owner.lifecycle.removeObserver(obs) }
    }
    var all by remember { mutableStateOf(false) }
    PCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PIcon("battery", Look.accent, 18.dp)
            Text(tr("Battery use by app", "Uygulamalara göre pil kullanımı"), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp).weight(1f))
            PIcon("restore", T.sub, 18.dp, Modifier.clickable { data = null; tick++ })
        }
        val d = data
        if (d == null) { Text(tr("Reading…", "Okunuyor…"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)); return@PCard }
        val (rows, exact) = d
        Text(if (exact) tr("Since the last full charge", "Son tam şarjdan beri") else tr("Today · estimated from screen time", "Bugün · ekran süresinden tahmini"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp, bottom = 6.dp))
        if (rows.isEmpty()) {
            Text(tr("Usage access is needed", "Kullanım erişimi gerekli"), color = T.text, fontSize = 14.sp, modifier = Modifier.padding(vertical = 6.dp))
            com.umutk.pulse.PButton(tr("Allow", "İzin ver")) { runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
            return@PCard
        }
        val top = rows.maxOf { it.pct }.coerceAtLeast(1.0)
        (if (all) rows else rows.take(10)).forEach { r ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                com.umutk.pulse.extras.blackout.AppIcon(r.pkg, 34)
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(r.label, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Box(Modifier.padding(top = 5.dp).fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Look.accent.copy(alpha = .15f))) {
                        Box(Modifier.fillMaxWidth((r.pct / top).toFloat().coerceIn(.02f, 1f)).height(6.dp).clip(RoundedCornerShape(3.dp)).background(levelColor(100 - (r.pct * 2).toInt().coerceAtMost(90))))
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("%.1f%%".format(r.pct), color = T.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text((if (exact) "" else "≈") + "%.0f mAh".format(r.mah) + if (r.fgMs > 0) " · " + hm(r.fgMs) else "", color = T.sub, fontSize = 11.sp, maxLines = 1)
                }
            }
        }
        if (rows.size > 10) Text(if (all) tr("Less", "Daha az") else tr("All ${rows.size}", "Tümü (${rows.size})"), color = Look.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.CenterHorizontally).clickable { all = !all }.padding(10.dp))
    }
}

