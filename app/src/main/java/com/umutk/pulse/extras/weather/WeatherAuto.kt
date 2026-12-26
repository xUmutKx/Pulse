package com.umutk.pulse.extras.weather

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.umutk.pulse.widgets.WeatherWidgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/** Every 30 minutes, in the background: the forecast of the saved place is read again, so the page and the widgets open with fresh numbers. */
class WeatherRefreshWorker(private val app: Context, params: WorkerParameters) : CoroutineWorker(app, params) {
    override suspend fun doWork(): androidx.work.ListenableWorker.Result = withContext(Dispatchers.IO) {
        com.umutk.pulse.features.PulseDiag.wake(applicationContext, "Weather")
        // a widget asking only for the transparent clock-weather widget's places (its minute alarm) skips the main forecast
        val clearOnly = inputData.getBoolean(CLEAR_ONLY, false)
        // "my location" is wherever the phone is now, not where it was when the page was last open
        val saved = WeatherStore.savedPlace(app)?.let { q -> if (q.device && !clearOnly) runCatching { deviceLocation(app, allowGps = false) }.getOrNull()?.let { l -> q.copy(lat = l.latitude, lon = l.longitude) } ?: q else q }
        val place = saved?.let { if (it.device && (it.lat != 0.0 || it.lon != 0.0)) it.copy(name = WeatherStore.nameDevice(app, it.lat, it.lon) ?: it.name) else it }
        if (!clearOnly && place != null) runCatching {
            val raw = WeatherApi.forecast(place.lat, place.lon)
            val aqi = WeatherApi.airQuality(place.lat, place.lon)
            val extras = WeatherApi.extras(place.lat, place.lon, WeatherStore.source(app) == "mgm", WeatherStore.combine(app))
            WeatherStore.saveCache(app, place.name, raw, aqi, extras)
            if (place.device) { WeatherStore.setPlace(app, place); WeatherStore.setLastDevice(app, place.lat, place.lon) }
            WeatherStore.saveFor(app, place.lat, place.lon, place.name, raw, aqi, extras)
            // every saved city is read again with the same pass
            WeatherStore.cities(app).forEach { c0 -> if (!(c0.lat == place.lat && c0.lon == place.lon)) runCatching { WeatherStore.saveFor(app, c0.lat, c0.lon, c0.name, WeatherApi.forecast(c0.lat, c0.lon), WeatherApi.airQuality(c0.lat, c0.lon), WeatherApi.extras(c0.lat, c0.lon, WeatherStore.source(app) == "mgm", WeatherStore.combine(app))) } }
            WeatherWidgets.refreshAll(app)
            WeatherReport.maybePost(app)
        }
        // the transparent clock-weather widget keeps its own copy per place
        runCatching { com.umutk.pulse.widgets.WeatherClearWidget().fetchAll(app) }
        androidx.work.ListenableWorker.Result.success()
    }
}

internal const val CLEAR_ONLY = "clear_only"

object WeatherAuto {
    private const val NAME = "weather_refresh"

    /**
     * One fetch as soon as the network allows, for a widget whose saved copy is old. Widgets call this from their broadcast instead of fetching there, so an
     * update broadcast never waits on the network; a fetch already queued or running is kept (no pile-up from the minute alarm).
     */
    fun fetchNow(c: Context, clearOnly: Boolean = false) {
        val req = androidx.work.OneTimeWorkRequestBuilder<WeatherRefreshWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInputData(androidx.work.workDataOf(CLEAR_ONLY to clearOnly))
            .build()
        WorkManager.getInstance(c).enqueueUniqueWork(if (clearOnly) "weather_now_clear" else "weather_now", androidx.work.ExistingWorkPolicy.KEEP, req)
    }

    /** How old the saved forecast may get before the background reads it again: five hours (opening Weather, or its refresh, reads it at once). */
    const val EVERY_MS = 5 * 60 * 60_000L

    /** Queues the periodic refresh once (every five hours; it was every half hour). */
    fun ensure(c: Context) {
        if (c.getSharedPreferences("weather_auto", Context.MODE_PRIVATE).getInt("every", 0) != 5) {
            c.getSharedPreferences("weather_auto", Context.MODE_PRIVATE).edit().putInt("every", 5).apply()
            WorkManager.getInstance(c).cancelUniqueWork(NAME)
        }
        val req = PeriodicWorkRequestBuilder<WeatherRefreshWorker>(5, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(c).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, req)
    }
}
