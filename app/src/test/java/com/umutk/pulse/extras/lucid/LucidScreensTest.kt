package com.umutk.pulse.extras.lucid

import android.app.AlarmManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.umutk.pulse.extras.lucid.data.AlarmEntity
import com.umutk.pulse.extras.lucid.data.AppDatabase
import com.umutk.pulse.extras.lucid.receiver.AlarmReceiver
import com.umutk.pulse.extras.lucid.service.AlarmAudioService
import com.umutk.pulse.extras.lucid.util.LucidLang
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The clock's screens open, answer taps and draw; the ringing alarm snoozes and stops. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "tr-w400dp-h860dp-night-xhdpi")
class LucidScreensTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val c: Context get() = RuntimeEnvironment.getApplication()
    private fun say(s: String) { println("LUCID $s") }

    @Before fun file() {
        AppDatabase::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }.set(null, null)
        AlarmApplication::class.java.getDeclaredField("INSTANCE").apply { isAccessible = true }.set(null, null)
        val l = listOf(AlarmEntity(id = 1, hour = 7, minute = 30, label = "İş", repeatDays = "2,3,4,5,6", snoozeMinutes = 7), AlarmEntity(id = 2, hour = 9, minute = 0, label = "Çöp", repeatDays = "2", weekInterval = 2, anchorWeekStartEpochDay = java.time.LocalDate.now().with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY)).toEpochDay()), AlarmEntity(id = 3, hour = 22, minute = 15, isEnabled = false))
        File(c.filesDir, "lucid_alarms.json").writeText(org.json.JSONObject().put("alarms", JSONArray(l.map { BackupManager.encodeAlarm(it) })).put("zones", JSONArray()).toString())
        shadowOf(c as Application).grantPermissions("android.permission.POST_NOTIFICATIONS")
        AlarmApplication.of(c)
    }

    private fun roots(): List<View> = Class.forName("android.view.WindowManagerGlobal").let { k -> val g = k.getMethod("getInstance").invoke(null); @Suppress("UNCHECKED_CAST") (k.getDeclaredField("mViews").apply { isAccessible = true }.get(g) as List<View>).toList() }
    private fun shot(name: String) {
        val b = Bitmap.createBitmap(800, 1720, Bitmap.Config.ARGB_8888); val cv = Canvas(b)
        rule.runOnUiThread { roots().filter { it.width > 0 }.forEach { v -> val at = IntArray(2).also(v::getLocationOnScreen); cv.save(); cv.translate(at[0].toFloat(), at[1].toFloat()); runCatching { v.draw(cv) }.onFailure { say("shot $name: $it") }; cv.restore() } }
        File("build/shots").mkdirs(); File("build/shots/$name.jpg").outputStream().use { Bitmap.createScaledBitmap(b, 400, 860, true).compress(Bitmap.CompressFormat.JPEG, 72, it) }
    }
    private fun run(ms: Int = 1500) { repeat(ms / 100) { rule.mainClock.advanceTimeBy(100); shadowOf(android.os.Looper.getMainLooper()).idle(); Thread.sleep(20) } }
    private fun words(): String { val o = ArrayList<String>(); fun go(n: SemanticsNode) { n.config.getOrNull(SemanticsProperties.Text)?.forEach { o += it.text }; n.config.getOrNull(SemanticsProperties.ContentDescription)?.forEach { o += "[$it]" }; n.children.forEach(::go) }; rule.onAllNodes(isRoot()).fetchSemanticsNodes().forEach(::go); return o.filter { it.isNotBlank() }.joinToString(" | ").take(900) }
    private fun tap(t: String, last: Boolean = false, exact: Boolean = true) {
        val all = rule.onAllNodes((hasText(t, substring = !exact) or hasContentDescription(t, substring = !exact)), useUnmergedTree = false)
        val n = all.fetchSemanticsNodes().size; if (n == 0) { shot("missing"); fail("no \"$t\" on: ${words()}") }
        val node = all[if (last) n - 1 else 0]
        if (node.fetchSemanticsNode().config.contains(SemanticsActions.OnClick)) node.performSemanticsAction(SemanticsActions.OnClick) else node.performTouchInput { click() }
        run()
    }

    private fun open() {
        rule.mainClock.autoAdvance = false; LucidLang.set("tr")
        rule.setContent { LucidClockScreen {} }
        run(3000); if (rule.onAllNodes(hasText("Pil Optimizasyonu")).fetchSemanticsNodes().isNotEmpty()) tap("İptal", last = true)
    }

    @Test fun tabs() {
        open(); shot("1-alarms"); say("S alarms: ${words()}")
        tap("Dünya Saati", last = true); shot("2-world"); say("S world: ${words()}")
        tap("Kronometre", last = true); shot("3-stopwatch"); say("S stopwatch: ${words()}")
        tap("Zamanlayıcı", last = true); shot("4-timer"); say("S timer: ${words()}")
        tap("Alarmlar", last = true); say("S back: ${words().take(200)}")
    }

    @Test fun editSheet() {
        open(); tap("Çöp", exact = false); run(1500); shot("5-edit"); say("S edit: ${words()}")
        assertTrue(words(), words().contains("2 haftada bir") || words().contains("Haftalık Döngü"))
    }

    @Test fun multiTimers() {
        open(); tap("Zamanlayıcı", last = true)
        tap("Çoklu zamanlayıcı", exact = false); run(1500); shot("6-multi"); say("S multi: ${words()}")
        tap("Zamanlayıcı ekle", exact = false, last = true); run(1500); shot("7-add"); say("S add: ${words()}")
    }

    @Test fun settings() { open(); tap("Diğer seçenekler"); say("S menu: ${words()}"); tap("Ayarlar", exact = false, last = true); run(1500); shot("8-settings"); say("S settings: ${words()}") }

    @Test fun widgetSettings() {
        val a = Robolectric.buildActivity(com.umutk.pulse.extras.lucid.widget.ClockWidgetSettingsActivity::class.java, Intent(c, com.umutk.pulse.extras.lucid.widget.ClockWidgetSettingsActivity::class.java).putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, 5)).setup()
        rule.mainClock.autoAdvance = false; run(3000)
        shot("9-widget"); assertFalse(a.get().isFinishing); say("S widget settings open")
    }

    private fun start(action: String) = Intent(c, AlarmAudioService::class.java).setAction(action).putExtra(AlarmReceiver.EXTRA_ALARM_ID, 1).putExtra(AlarmReceiver.EXTRA_ALARM_LABEL, "İş")
        .putExtra(AlarmReceiver.EXTRA_ALARM_HOUR, 7).putExtra(AlarmReceiver.EXTRA_ALARM_MINUTE, 30).putExtra(AlarmReceiver.EXTRA_ALARM_VOLUME, 0.6f).putExtra(AlarmReceiver.EXTRA_VIBRATE, true).putExtra(AlarmReceiver.EXTRA_SNOOZE_COUNT, 0).putExtra(AlarmReceiver.EXTRA_SNOOZE_LIMIT, -1).putExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, 7)
    private fun later(ms: Long = 1500) { repeat((ms / 50).toInt()) { shadowOf(android.os.Looper.getMainLooper()).idle(); Thread.sleep(20) } }
    private fun set() = shadowOf(c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).scheduledAlarms.filter { it.operation != null && shadowOf(it.operation).savedIntent.action == AlarmReceiver.ACTION_FIRE_ALARM }

    @Test fun ringSnoozeStop() {
        val s = Robolectric.buildService(AlarmAudioService::class.java, start(AlarmAudioService.ACTION_START_ALARM)).create().startCommand(0, 1); later()
        assertNotNull("rings with a notification", shadowOf(s.get()).lastForegroundNotification); say("R ringing: ${shadowOf(s.get()).lastForegroundNotification.extras.getCharSequence("android.title")}")
        val before = set().size
        s.withIntent(start(AlarmAudioService.ACTION_SNOOZE_ALARM)).startCommand(0, 2); later()
        val t = set().map { (it.triggerAtMs - System.currentTimeMillis()) / 60_000.0 }; say("R after snooze, minutes: $t (before $before)")
        assertTrue("a snooze in 7 minutes", t.any { it in 6.5..7.1 })
        val s2 = Robolectric.buildService(AlarmAudioService::class.java, start(AlarmAudioService.ACTION_START_ALARM)).create().startCommand(0, 1); later()
        s2.withIntent(start(AlarmAudioService.ACTION_STOP_ALARM)).startCommand(0, 2); later()
        assertTrue("stops itself", shadowOf(s2.get()).isStoppedBySelf || shadowOf(s2.get()).isForegroundStopped); say("R stopped; set now: ${set().map { (it.triggerAtMs - System.currentTimeMillis()) / 60_000 }}")
    }

    @Test fun ringScreen() {
        LucidLang.set("tr")
        val a = Robolectric.buildActivity(AlarmRingingActivity::class.java, start("x").setClass(c, AlarmRingingActivity::class.java)).setup()
        rule.mainClock.autoAdvance = false; run(3000)
        shot("10-ring"); assertFalse(a.get().isFinishing); say("S ring screen open")
    }
}
