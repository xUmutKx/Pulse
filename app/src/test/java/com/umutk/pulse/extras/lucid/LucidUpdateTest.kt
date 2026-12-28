package com.umutk.pulse.extras.lucid

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.FrameLayout
import android.widget.RemoteViews
import com.umutk.pulse.R
import com.umutk.pulse.extras.lucid.data.AlarmEntity
import com.umutk.pulse.extras.lucid.data.AppDatabase
import com.umutk.pulse.extras.lucid.receiver.AlarmReceiver
import com.umutk.pulse.extras.lucid.receiver.AlarmScheduler
import com.umutk.pulse.extras.lucid.receiver.BootReceiver
import com.umutk.pulse.extras.lucid.service.AlarmAudioService
import com.umutk.pulse.extras.lucid.util.LucidLang
import com.umutk.pulse.extras.lucid.util.ls
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.util.Calendar

/** A phone that had Pulse 2.8.50 with alarms gets this version. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class LucidUpdateTest {
    private val c: Context get() = RuntimeEnvironment.getApplication()
    private val am get() = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val NEW = setOf("weekInterval", "anchorWeekStartEpochDay")

    private fun say(s: String) { println("LUCID $s") }
    private fun at(days: Int, h: Int, m: Int) = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, days); set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
    private fun soon(min: Int) = Calendar.getInstance().apply { add(Calendar.MINUTE, min); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }

    private fun old(a: AlarmEntity) = BackupManager.encodeAlarm(a).apply { NEW.forEach { remove(it) } }

    private val h2 = soon(120)
    private val everyDay = AlarmEntity(id = 1, hour = h2.get(Calendar.HOUR_OF_DAY), minute = h2.get(Calendar.MINUTE), label = "Her gün", repeatDays = "1,2,3,4,5,6,7", snoozeMinutes = 7, volumeLevel = 0.4f)
    private val once = AlarmEntity(id = 2, hour = at(0, 3, 10).get(Calendar.HOUR_OF_DAY), minute = 10, label = "Bir kez")
    private val off = AlarmEntity(id = 3, hour = 6, minute = 0, isEnabled = false, repeatDays = "2")
    private val dated = AlarmEntity(id = 4, hour = 9, minute = 30, onDate = at(5, 12, 0).timeInMillis)
    private val monday = AlarmEntity(id = 11, hour = 7, minute = 15, repeatDays = "2", vibrationEnabled = false)
    private val span = AlarmEntity(id = 12, hour = 0, minute = 0, everyMinutes = 30, untilMinute = 1439, repeatDays = "1,2,3,4,5,6,7")
    private val all = listOf(everyDay, once, off, dated, monday, span)

    private fun oldRing(a: AlarmEntity) = PendingIntent.getBroadcast(c, a.id, Intent(c, AlarmReceiver::class.java).setAction(AlarmReceiver.ACTION_FIRE_ALARM)
        .putExtra(AlarmReceiver.EXTRA_ALARM_ID, a.id).putExtra(AlarmReceiver.EXTRA_ALARM_LABEL, a.label).putExtra(AlarmReceiver.EXTRA_ALARM_HOUR, a.hour).putExtra(AlarmReceiver.EXTRA_ALARM_MINUTE, a.minute)
        .putExtra(AlarmReceiver.EXTRA_ALARM_VOLUME, a.volumeLevel).putExtra(AlarmReceiver.EXTRA_RINGTONE_URI, a.soundUri).putExtra(AlarmReceiver.EXTRA_VIBRATE, a.vibrationEnabled)
        .putExtra(AlarmReceiver.EXTRA_VIBE_PRESET, a.vibrationPattern).putExtra(AlarmReceiver.EXTRA_SNOOZE_COUNT, 0).putExtra(AlarmReceiver.EXTRA_SNOOZE_LIMIT, a.snoozeLimit), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun rings() = shadowOf(am).scheduledAlarms.filter { it.operation != null && shadowOf(it.operation).savedIntent.action == AlarmReceiver.ACTION_FIRE_ALARM }
    private fun ringsOf(id: Int) = rings().filter { shadowOf(it.operation).savedIntent.getIntExtra(AlarmReceiver.EXTRA_ALARM_ID, -1) == id }
    private fun wait(what: String, ok: () -> Boolean) {
        for (i in 0 until 150) { shadowOf(android.os.Looper.getMainLooper()).idle(); if (ok()) return; Thread.sleep(40) }
        fail("never happened: $what")
    }
    private fun send(action: String) = BootReceiver().let { r -> c.registerReceiver(r, android.content.IntentFilter(action)); c.sendBroadcast(Intent(action)); shadowOf(android.os.Looper.getMainLooper()).idle(); r }

    @Before fun oldFile() {
        AppDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }.set(null, null)
        AlarmApplication::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }.set(null, null)
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(true)
        File(c.filesDir, "lucid_alarms.json").apply { parentFile!!.mkdirs(); writeText(JSONObject().put("alarms", JSONArray(all.map { old(it) })).put("zones", JSONArray()).toString()) }
        all.filter { it.isEnabled }.forEach { am.setAlarmClock(AlarmManager.AlarmClockInfo(AlarmScheduler.nextTrigger(it), null), oldRing(it)) }
        assertEquals(5, rings().size)
    }

    @Test fun oldAlarmsLoadUnchanged() {
        val got = AppDatabase.getDatabase(c).alarms.value
        assertEquals(all, got); say("1 all ${got.size} old alarms read, every field the same")
    }

    private fun checkAll(why: String) {
        for (a in all.filter { it.isEnabled }) {
            val r = ringsOf(a.id)
            assertEquals("$why: alarm ${a.id} rings once", 1, r.size)
            assertEquals("$why: alarm ${a.id} time", AlarmScheduler.nextTrigger(a), r[0].triggerAtMs)
            assertNotNull("$why: alarm ${a.id} is an alarm clock", r[0].alarmClockInfo)
            assertEquals(AlarmScheduler.ringRequestCode(a.id), shadowOf(r[0].operation).requestCode)
        }
        assertEquals("$why: the alarm that is off stays off", 0, ringsOf(3).size)
        say("$why: 5 alarms set once each, at their time, old registrations gone")
    }

    @Test fun updateKeepsEveryAlarm() { send(Intent.ACTION_MY_PACKAGE_REPLACED); wait("rescheduled") { rings().size == 5 && ringsOf(12).any { shadowOf(it.operation).requestCode > 1_000_000 } }; checkAll("2 update") }

    @Test fun rebootSetsEveryAlarm() {
        shadowOf(am).scheduledAlarms.toList().forEach { am.cancel(it.operation!!) }; assertEquals(0, rings().size)
        send(Intent.ACTION_BOOT_COMPLETED); wait("set again") { rings().size == 5 }; checkAll("3 reboot")
    }

    @Test fun timeChangeAndPermission() {
        send(Intent.ACTION_TIMEZONE_CHANGED); wait("tz") { ringsOf(12).any { shadowOf(it.operation).requestCode > 1_000_000 } }; checkAll("4 time zone")
        shadowOf(am).scheduledAlarms.toList().forEach { am.cancel(it.operation!!) }
        send(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED); wait("perm") { rings().size == 5 }; checkAll("4 exact alarm permission")
    }

    private fun fire(a: AlarmEntity, i: Intent) { c.registerReceiver(AlarmReceiver(), android.content.IntentFilter(AlarmReceiver.ACTION_FIRE_ALARM)); c.sendBroadcast(Intent(i).setComponent(null)); shadowOf(android.os.Looper.getMainLooper()).idle() }

    @Test fun oldRegistrationStillRings() {
        // the message about the update never came: the alarm the old version had set fires in the new one
        fire(everyDay, shadowOf(oldRing(everyDay)).savedIntent)
        var s: Intent? = null
        wait("service") { s = shadowOf(c as Application).nextStartedService ?: s; s != null }
        assertEquals(AlarmAudioService.ACTION_START_ALARM, s!!.action); assertEquals(1, s!!.getIntExtra(AlarmReceiver.EXTRA_ALARM_ID, -1)); assertEquals(0.4f, s!!.getFloatExtra(AlarmReceiver.EXTRA_ALARM_VOLUME, 0f)); assertTrue(s!!.getBooleanExtra(AlarmReceiver.EXTRA_VIBRATE, false))
        wait("next ring") { ringsOf(1).size == 1 && shadowOf(ringsOf(1)[0].operation).requestCode > 1_000_000 }
        say("5 an alarm set by the old version rings in the new one and sets its next ring")
    }

    @Test fun ownShakeIsKept() {
        fire(monday, shadowOf(oldRing(monday)).savedIntent)
        var s: Intent? = null
        wait("service") { s = shadowOf(c as Application).nextStartedService ?: s; s != null }
        assertFalse("an alarm without vibration stays without", s!!.getBooleanExtra(AlarmReceiver.EXTRA_VIBRATE, true)); say("6 an alarm's own vibration choice is kept")
    }

    @Test fun oneTimeAlarmIsOver() {
        fire(once, shadowOf(oldRing(once)).savedIntent)
        wait("off") { AppDatabase.getDatabase(c).alarms.value.first { it.id == 2 }.isEnabled.not() }
        wait("gone") { ringsOf(2).isEmpty() }; say("7 a one-time alarm switches itself off after its ring")
    }

    @Test fun snoozeAndDismiss() {
        val sch = AlarmScheduler(c); sch.scheduleAlarm(everyDay); val t0 = System.currentTimeMillis()
        val m = AlarmScheduler::class.java.methods.first { it.name == "scheduleSnooze" }; say("8 snooze signature ${m.parameterTypes.map { it.simpleName }}")
        val args = m.parameterTypes.mapIndexed { i, p -> when (p) { AlarmEntity::class.java -> everyDay; Int::class.javaPrimitiveType -> if (i == 1) 7 else 1; Long::class.javaPrimitiveType -> t0 + 7 * 60_000L; Boolean::class.javaPrimitiveType -> true; else -> null } }
        m.invoke(sch, *args.toTypedArray())
        val r = ringsOf(1).map { shadowOf(it.operation).requestCode to (it.triggerAtMs - t0) / 60_000.0 }; say("8 with a snooze: $r")
        assertEquals(2, r.size)
        sch.cancelSnooze(1); assertEquals("only the snooze goes", 1, ringsOf(1).size); assertEquals(AlarmScheduler.ringRequestCode(1), shadowOf(ringsOf(1)[0].operation).requestCode)
        sch.cancelAlarm(1); assertEquals(0, ringsOf(1).size); say("8 snooze set and taken back, the daily ring stays")
    }

    @Test fun codesNeverMeet() {
        val seen = HashSet<Int>(); for (id in 1..5000) for (o in 1..7) assertTrue(seen.add(AlarmScheduler.code(id, o)))
        for (id in 1..5000) for (b in listOf(0, 40_000, 50_000, 70_000, 100_000, 200_000, 300_000)) assertFalse(b + id in seen); say("9 request codes: no clash with the old ones")
    }

    @Test fun weeksAndSkip() {
        val d = Calendar.getInstance(); val mon = java.time.LocalDate.now().with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
        val a = AlarmEntity(id = 20, hour = 8, minute = 0, repeatDays = "2", weekInterval = 2, anchorWeekStartEpochDay = mon.toEpochDay())
        var t = System.currentTimeMillis(); val l = (0 until 4).map { t = AlarmScheduler.nextTrigger(a, t); java.time.Instant.ofEpochMilli(t).atZone(java.time.ZoneId.systemDefault()).toLocalDate() }
        l.forEach { assertEquals(0L, java.time.temporal.ChronoUnit.WEEKS.between(mon, it) % 2); assertEquals(java.time.DayOfWeek.MONDAY, it.dayOfWeek) }
        l.zipWithNext().forEach { (x, y) -> assertEquals(14L, y.toEpochDay() - x.toEpochDay()) }; say("10 every two weeks: $l")
        val first = AlarmScheduler.nextTrigger(everyDay); assertEquals(AlarmScheduler.nextTrigger(everyDay, first), AlarmScheduler.nextRing(everyDay.copy(skipRingAt = first)))
        AppDatabase.getDatabase(c).editAlarms { x -> x.map { if (it.id == 1) it.copy(skipRingAt = first) else it } }
        send(Intent.ACTION_MY_PACKAGE_REPLACED); wait("skip") { ringsOf(1).any { shadowOf(it.operation).requestCode > 1_000_000 } }
        assertEquals(AlarmScheduler.nextTrigger(everyDay, first), ringsOf(1).single().triggerAtMs); say("10 a skipped ring stays skipped over the update")
    }

    @Test @Config(sdk = [23, 34]) fun widgetsAreDrawn() {
        AlarmApplication.of(c); val man = AppWidgetManager.getInstance(c); val sh = shadowOf(man); var n = 0
        val list = listOf(com.umutk.pulse.extras.lucid.widget.NextAlarmWidgetProvider::class.java to R.layout.lucid_widget_next_alarm_2x1, com.umutk.pulse.extras.lucid.widget.TimerWidgetProvider::class.java to R.layout.lucid_widget_timer_2x1,
            com.umutk.pulse.extras.lucid.widget.StopwatchWidgetProvider::class.java to R.layout.lucid_widget_stopwatch_2x1, com.umutk.pulse.extras.lucid.widget.WorldClockWidgetProvider::class.java to R.layout.lucid_widget_world_clock_2x1,
            com.umutk.pulse.extras.lucid.widget.ClockWidgetProvider::class.java to R.layout.lucid_widget_clock_style1)
        for ((p, l) in list) { val id = sh.createWidget(p, l); wait(p.simpleName) { runCatching { sh.getViewFor(id) != null }.getOrDefault(false) }; Thread.sleep(300); shadowOf(android.os.Looper.getMainLooper()).idle(); assertNotNull(sh.getViewFor(id)); n++ }
        for (f in R.layout::class.java.fields.filter { it.name.startsWith("lucid_") }) { RemoteViews(c.packageName, f.getInt(null)).apply(c, FrameLayout(c)); n++ }
        say("11 $n widget layouts drawn on Android ${android.os.Build.VERSION.SDK_INT}")
    }

    @Test fun languages() {
        val was = java.util.Locale.getDefault(); val o = HashMap<String, String>()
        for (l in listOf("en", "tr", "de", "es", "fr", "it", "ar")) { LucidLang.set(l); o[l] = c.ls(R.string.lucid_action_snooze) + " / " + c.ls(R.string.lucid_every_x_weeks, 4) }
        LucidLang.set(""); assertEquals("the rest of Pulse keeps its language", was, java.util.Locale.getDefault()); assertEquals(7, o.values.toSet().size); say("12 $o")
        var bad = 0
        for (l in listOf("en", "tr", "de", "es", "fr", "it", "ar")) { LucidLang.set(l); for (f in R.string::class.java.fields.filter { it.name.startsWith("lucid_") }) runCatching { c.ls(f.getInt(null), 1, 2, 3) }.onFailure { e -> if (e !is java.util.IllegalFormatConversionException) { bad++; say("12 $l ${f.name}: $e") } } }
        LucidLang.set(""); assertEquals(0, bad)
    }
}
