package com.umutk.pulse.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.umutk.pulse.R
import com.umutk.pulse.extras.weather.WeatherApi
import com.umutk.pulse.extras.weather.WeatherFmt
import com.umutk.pulse.extras.weather.WeatherStore
import com.umutk.pulse.tr

/** Redraws the weather widgets from the saved forecast; a fetch goes through [WeatherWidgetBase.onUpdate]. */
object WeatherWidgets {
    /** [PulseWidget.contentFor] for [id], or the plain fallback when drawing fails (the launcher then never shows "Can't load widget"). */
    fun safe(w: PulseWidget, c: Context, id: Int): RemoteViews = try {
        w.contentFor(c, id, WidgetStyles.of(c, id))
    } catch (e: Exception) {
        android.util.Log.e("WeatherWidgets", "${w.javaClass.simpleName} ($id) could not be drawn", e)
        RemoteViews(c.packageName, R.layout.widget_fallback)
    }

    /** Redraws the weather widgets on the widget thread (safe to call from the main thread). */
    fun refreshAllAsync(c: Context) { val app = c.applicationContext; WidgetAsync.post { refreshAll(app) } }

    fun refreshAll(c: Context) {
        val mgr = AppWidgetManager.getInstance(c)
        listOf(WeatherWidget(), WeatherWideWidget(), WeatherDetailWidget(), WeatherClearWidget(), WeatherSceneWidget(), WeatherDailyWidget(), WeatherHourlyWidget(), WeatherNowDailyWidget(), WeatherNowHourlyWidget(), WeatherDailyHourlyWidget(), WeatherAllWidget()).forEach { w ->
            mgr.getAppWidgetIds(ComponentName(c, w.javaClass)).forEach { id ->
                mgr.updateAppWidget(id, safe(w, c, id))
            }
        }
    }
}

/**
 * Home-screen weather in two sizes: small (2x2) and wide (4x2, with the next 12 hours as a line).
 * Draws the saved forecast at once; the network is only used when the saved copy is over an hour old.
 */
abstract class WeatherWidgetBase(private val wide: Boolean, private val detail: Boolean = false) : PulseWidget() {
    override fun content(ctx: Context, s: WidgetStyle): RemoteViews {
        val id = textId
        val f = WeatherStore.cached(ctx)
        val imp = WeatherFmt.imperial(ctx)
        val title = tr("Weather", "Hava durumu")
        val tile = if (f == null) {
            Tile(big = "--", sub = listOf(tr("No data yet", "Henüz veri yok")), defScale = if (detail) .65f else 1f)
        } else {
            val todayKey = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
            val today = f.days.firstOrNull { it.date == todayKey } ?: f.days.firstOrNull()
            val range = today?.let { "${WeatherFmt.temp(it.max, imp)} / ${WeatherFmt.temp(it.min, imp)}" }
            val sub = listOfNotNull(f.place.ifBlank { null }, WeatherApi.condition(f.code) + (range?.let { " · $it" } ?: ""))
            val line = if (wide) f.hours.take(12).map { (if (imp) it.temp * 9 / 5 + 32 else it.temp).toFloat() } else emptyList()
            // the detail square: the next hours as lines under the condition; a taller square shows more of them
            val hoursSub = if (detail) f.hours.take(if (WidgetSize.dp(ctx, id)?.second ?: 0 >= 220) 6 else 3).map { h -> "${WeatherFmt.temp(h.temp, imp)}" } else emptyList()
            Tile(big = WeatherFmt.temp(f.temp, imp), sub = sub + hoursSub, series = line, defScale = if (detail) .65f else 1f)
        }
        val icon = f?.let { WeatherApi.drawable(it.code, it.isDay) } ?: 0
        val dens = ctx.resources.displayMetrics.density
        val sz = WidgetSize.dp(ctx, id) ?: (if (wide) 250 to 110 else 110 to 110)
        val tw = (sz.first * dens).toInt().coerceIn(100, 1400)
        val th = (sz.second * dens).toInt().coerceIn(60, 1400)
        val prev = Win11Material.forId.get(); Win11Material.forId.set(id)
        return RemoteViews(ctx.packageName, R.layout.widget_usage).apply {
            try {
                setImageViewBitmap(R.id.tile, TextTile.fitBinder(TextTile.draw(ctx, s, icon, title, tile, tw, th, id)))
            } finally { Win11Material.forId.set(prev) }
            setViewVisibility(R.id.tile, View.VISIBLE)
            setContentDescription(R.id.tile, "$title ${tile.big}")
            setViewVisibility(R.id.icon, View.GONE)
            setViewVisibility(R.id.title, View.GONE)
            setViewVisibility(R.id.value, View.GONE)
            setInt(R.id.root, "setBackgroundResource", 0)
            setOnClickPendingIntent(R.id.root, openWeather(ctx, id))
        }
    }

    // everything runs on the widget thread (no drawing, file or network work on the main thread: an update broadcast that waits times out as an ANR)
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        val app = ctx.applicationContext
        WidgetAsync.run(this) {
            ids.forEach { mgr.updateAppWidget(it, WeatherWidgets.safe(this, app, it)) }
            com.umutk.pulse.extras.weather.WeatherAuto.ensure(app)
            if (WeatherStore.savedPlace(app) == null) return@run
            val old = WeatherStore.cached(app)
            // a copy from before midnight is read again at once (its first day is yesterday), even when it is under an hour old
            val sameDay = old != null && java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).let { it.format(java.util.Date(old.at)) == it.format(java.util.Date()) }
            if (old != null && sameDay && System.currentTimeMillis() - old.at < MAX_AGE_MS) return@run
            // the fetch is queued, never made inside the broadcast; the job redraws every weather widget when it is done
            com.umutk.pulse.extras.weather.WeatherAuto.fetchNow(app)
        }
    }

    override fun onAppWidgetOptionsChanged(ctx: Context, mgr: AppWidgetManager, id: Int, o: android.os.Bundle?) {
        val app = ctx.applicationContext
        WidgetAsync.run(this) { mgr.updateAppWidget(id, WeatherWidgets.safe(this, app, id)) }
    }

    private fun openWeather(c: Context, id: Int): PendingIntent {
        val i = Intent().setComponent(ComponentName(c, "com.umutk.pulse.ExtraToolActivity")).putExtra("route", "weather").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(c, 9100 + (id and 0xFF), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private companion object {
        const val MAX_AGE_MS = com.umutk.pulse.extras.weather.WeatherAuto.EVERY_MS
    }
}

/** Weather, small size (2x2). */
class WeatherWidget : WeatherWidgetBase(wide = false)

/** Weather, wide size (4x2), with the next 12 hours. */
class WeatherWideWidget : WeatherWidgetBase(wide = true)

/** Weather, square with the next hours as lines; a taller square shows more hours. */
class WeatherDetailWidget : WeatherWidgetBase(wide = false, detail = true)
