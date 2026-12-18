package com.umutk.pulse.extras.maps

import android.Manifest
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.widget.RemoteViews
import com.umutk.pulse.R
import com.umutk.pulse.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

/**
 * The Maps home-screen widget: how long the drive home and to work takes from where the phone last was (with traffic when a map key is
 * kept), and tonight's nearest on-duty pharmacy. A tap on home or work starts the route, a tap on the pharmacy opens it. Read every half hour.
 */
class MapsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        draw(c, m, ids, null, null, null)
        val done = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { withTimeoutOrNull(25_000) { refresh(c, m, ids) } } finally { done.finish() }
        }
    }

    companion object {
        fun update(c: Context) {
            val m = AppWidgetManager.getInstance(c)
            val ids = m.getAppWidgetIds(ComponentName(c, MapsWidgetProvider::class.java))
            if (ids.isNotEmpty()) c.sendBroadcast(Intent(c, MapsWidgetProvider::class.java).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids))
        }

        private fun lastPlace(c: Context): Location? {
            if (androidx.core.content.ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                androidx.core.content.ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
            val lm = c.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
            return runCatching { lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time } }.getOrNull()
        }

        private suspend fun refresh(c: Context, m: AppWidgetManager, ids: IntArray) {
            RouteAvoid.load(c)
            val me = lastPlace(c)
            suspend fun time(id: String): String? {
                val to = MapHomeWork.get(c, id) ?: return null
                me ?: return null
                if (MapNav.meters(me.latitude, me.longitude, to.lat, to.lon) < 150) return tr("You're here", "Buradasın")
                return MapNav.route(me.latitude, me.longitude, to.lat, to.lon, "car", avoidTolls = RouteAvoid.tolls)?.let { MapNav.timeText(it.seconds) }
            }
            val home = time("home"); val work = time("work")
            val ph = me?.let { runCatching { Pharmacy.near(c, it.latitude, it.longitude, 15).firstOrNull() }.getOrNull() }
            draw(c, m, ids, home, work, ph)
        }

        private fun draw(c: Context, m: AppWidgetManager, ids: IntArray, home: String?, work: String?, ph: Pharmacy.Duty?) {
            val v = RemoteViews(c.packageName, R.layout.maps_widget)
            fun go(id: String): PendingIntent {
                val to = MapHomeWork.get(c, id)
                val i = if (to != null) Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=%.6f,%.6f".format(Locale.US, to.lat, to.lon)))
                    else Intent()
                return PendingIntent.getActivity(c, id.hashCode(), i.setClassName(c.packageName, "com.umutk.pulse.MapsActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }
            fun line(id: String, n: String, t: String?) = when {
                MapHomeWork.get(c, id) == null -> "$n\n" + tr("not set", "ayarlı değil")
                t != null -> "$n\n$t"
                else -> "$n\n…"
            }
            v.setTextViewText(R.id.mw_home, line("home", "⌂ " + tr("Home", "Ev"), home))
            v.setTextViewText(R.id.mw_work, line("work", "▣ " + tr("Work", "İş"), work))
            v.setOnClickPendingIntent(R.id.mw_home, go("home")); v.setOnClickPendingIntent(R.id.mw_work, go("work"))
            if (ph != null) {
                v.setTextViewText(R.id.mw_pharm, "✚ " + tr("On duty: ", "Nöbetçi: ") + ph.name + " · " + MapNav.distText(ph.meters))
                val i = Intent(Intent.ACTION_VIEW, Uri.parse("geo:%.6f,%.6f?q=%.6f,%.6f(%s)".format(Locale.US, ph.lat, ph.lon, ph.lat, ph.lon, Uri.encode(ph.name))))
                    .setClassName(c.packageName, "com.umutk.pulse.MapsActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                v.setOnClickPendingIntent(R.id.mw_pharm, PendingIntent.getActivity(c, 77, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            } else v.setTextViewText(R.id.mw_pharm, "✚ " + tr("On-duty pharmacy: reading…", "Nöbetçi eczane: okunuyor…"))
            m.updateAppWidget(ids, v)
        }
    }
}
