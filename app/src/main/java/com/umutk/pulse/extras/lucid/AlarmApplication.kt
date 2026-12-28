package com.umutk.pulse.extras.lucid

import android.content.Context
import com.umutk.pulse.extras.lucid.data.AppDatabase
import com.umutk.pulse.extras.lucid.data.TimerRepository
import com.umutk.pulse.extras.lucid.repository.AlarmRepository
import com.umutk.pulse.extras.lucid.repository.WorldClockRepository

/** What Lucid's Application class held (the database and the repositories), as one object, since Pulse has its own Application. */
class AlarmApplication private constructor(val context: Context) {
    val database by lazy { AppDatabase.getDatabase(context) }
    val repository by lazy { AlarmRepository(database.alarmDao()) }
    val worldClockRepository by lazy { WorldClockRepository(database.zoneDao()) }
    val timerRepository by lazy { TimerRepository(database.timerDao()) }

    companion object {
        @Volatile private var INSTANCE: AlarmApplication? = null
        fun of(context: Context): AlarmApplication = INSTANCE ?: synchronized(this) { INSTANCE ?: AlarmApplication(context.applicationContext).also { INSTANCE = it } }
        /** The app's context once any part of the clock has run in this process; null before that. */
        val contextOrNull: Context? get() = INSTANCE?.context
    }
}
