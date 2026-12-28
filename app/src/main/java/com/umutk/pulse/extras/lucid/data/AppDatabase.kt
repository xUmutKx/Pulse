package com.umutk.pulse.extras.lucid.data

import android.content.Context
import com.umutk.pulse.extras.lucid.BackupManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Lucid's storage without Room: the alarms and the trashed cities are kept in memory and written to one JSON file ("lucid_alarms.json") after every change.
 * The encoding is the one of Lucid's own backup ([com.umutk.pulse.extras.lucid.BackupManager]), so a backup file and this file read the same; a field that an
 * older file does not have takes its default, so the alarms of every earlier version stay as they were. The saved timers have their own file.
 */
class AppDatabase private constructor(private val file: File, private val timerFile: File) {
    internal val alarms = MutableStateFlow<List<AlarmEntity>>(emptyList())
    internal val zones = MutableStateFlow<List<TrashedZone>>(emptyList())
    internal val timers = MutableStateFlow<List<TimerEntity>>(emptyList())
    private val lock = Any()
    private val timerLock = Any()

    init {
        runCatching {
            if (file.exists()) {
                val o = JSONObject(file.readText())
                alarms.value = BackupManager.parseAlarms(o.optJSONArray("alarms") ?: JSONArray())
                zones.value = BackupManager.parseZones(o.optJSONArray("zones") ?: JSONArray())
            }
        }.onFailure { runCatching { file.copyTo(File(file.path + ".bad"), overwrite = true) } } // an unreadable file is kept aside: the next change would write over it
        runCatching {
            if (timerFile.exists()) {
                val a = JSONObject(timerFile.readText()).optJSONArray("timers") ?: JSONArray()
                timers.value = List(a.length()) { decodeTimer(a.getJSONObject(it)) }
            }
        }
    }

    private fun save(to: File, o: JSONObject) { runCatching { val tmp = File(to.path + ".tmp"); tmp.writeText(o.toString()); tmp.renameTo(to) } }

    private fun write() = save(file, JSONObject().apply {
        put("alarms", JSONArray().also { a -> alarms.value.forEach { a.put(BackupManager.encodeAlarm(it)) } })
        put("zones", JSONArray().also { a -> zones.value.forEach { a.put(BackupManager.encodeZone(it)) } })
    })

    private fun writeTimers() = save(timerFile, JSONObject().put("timers", JSONArray().also { a -> timers.value.forEach { a.put(encodeTimer(it)) } }))

    private fun encodeTimer(t: TimerEntity) = JSONObject().put("id", t.id).put("label", t.label).put("duration", t.durationMillis).put("remaining", t.remainingMillis)
        .put("end", t.endTimestamp).put("running", t.isRunning).put("paused", t.isPaused).put("deleted", t.isDeleted).put("deletedAt", t.deletedAt ?: 0L)
        .put("order", t.orderIndex).put("volume", t.volume.toDouble()).put("vibrate", t.vibrate).put("pattern", t.vibrationPattern)

    private fun decodeTimer(o: JSONObject) = TimerEntity(
        id = o.optLong("id"), label = o.optString("label"), durationMillis = o.optLong("duration"), remainingMillis = o.optLong("remaining"), endTimestamp = o.optLong("end"),
        isRunning = o.optBoolean("running"), isPaused = o.optBoolean("paused"), isDeleted = o.optBoolean("deleted"), deletedAt = o.optLong("deletedAt").takeIf { it > 0L },
        orderIndex = o.optInt("order"), volume = o.optDouble("volume", 1.0).toFloat().coerceIn(0f, 1f), vibrate = o.optBoolean("vibrate", true), vibrationPattern = o.optString("pattern", "TICK_TICK")
    )

    internal fun editAlarms(f: (List<AlarmEntity>) -> List<AlarmEntity>) { synchronized(lock) { alarms.value = f(alarms.value); write() } }
    internal fun editZones(f: (List<TrashedZone>) -> List<TrashedZone>) { synchronized(lock) { zones.value = f(zones.value); write() } }
    internal fun editTimers(f: (List<TimerEntity>) -> List<TimerEntity>) { synchronized(timerLock) { timers.value = f(timers.value); writeTimers() } }
    internal fun alarmFlow(f: (List<AlarmEntity>) -> List<AlarmEntity>): Flow<List<AlarmEntity>> = alarms.map(f)
    internal fun <T> alarmFlowOf(f: (List<AlarmEntity>) -> List<T>): Flow<List<T>> = alarms.map(f)
    internal fun zoneFlow(f: (List<TrashedZone>) -> List<TrashedZone>): Flow<List<TrashedZone>> = zones.map(f)
    internal fun timerFlow(f: (List<TimerEntity>) -> List<TimerEntity>): Flow<List<TimerEntity>> = timers.map(f)

    fun alarmDao() = AlarmDao(this)
    fun zoneDao() = ZoneDao(this)
    fun timerDao() = TimerDao(this)

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun getDatabase(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: context.applicationContext.filesDir.let { AppDatabase(File(it, "lucid_alarms.json"), File(it, "lucid_timers.json")) }.also { INSTANCE = it }
        }
    }
}
