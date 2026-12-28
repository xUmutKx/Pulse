package com.umutk.pulse.extras.maps

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.location.Location
import android.os.Bundle
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.OnMapReadyCallback

/** Only on the test branch: the page without the map engine, for pictures. */
object MapShot {
    internal var hold = NavHold(); var panel: String? = null
    var ask: Place? = null; var me: Location? = null
    fun view(c: Context): MapView = object : MapView(c, MapLibreMapOptions()) {
        override fun isInEditMode() = true
        override fun onCreate(b: Bundle?) {}
        override fun onStart() {}
        override fun onResume() {}
        override fun onPause() {}
        override fun onStop() {}
        override fun onDestroy() {}
        override fun onLowMemory() {}
        override fun setMaximumFps(m: Int) {}
        override fun getMapAsync(cb: OnMapReadyCallback) {}
        init { setWillNotDraw(false) }
        override fun onDraw(k: Canvas) {
            k.drawColor(0xFF05070A.toInt()); val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF23262C.toInt(); strokeWidth = 14f }
            var x = -height.toFloat(); while (x < width) { k.drawLine(x, 0f, x + height * .4f, height.toFloat(), p); x += 190f }
            var y = 60f; while (y < height) { k.drawLine(0f, y, width.toFloat(), y - 80f, p); y += 150f }
            // the middle the camera is given: where the person would stand
            val s = MapDock.side; val cx = s + (width - s) / 2f; val cy = height / 2f
            p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = 0x992F80ED.toInt(); k.drawCircle(cx, cy, 58f, p)
            p.style = Paint.Style.FILL; p.color = -1; k.drawCircle(cx, cy, 24f, p); p.color = 0xFF2F80ED.toInt(); k.drawCircle(cx, cy, 17f, p)
        }
    }
    fun walk(n: Int = 2): Pair<Place, Route> {
        val to = Place("Tekirdağ Namık Kemal Üniversitesi Tıp Fakültesi", "Namık Kemal Mahallesi, Süleymanpaşa", 40.9925, 27.5800)
        val c = listOf(doubleArrayOf(27.5783, 40.9915), doubleArrayOf(27.5790, 40.9918), doubleArrayOf(27.5796, 40.9922), doubleArrayOf(27.5800, 40.9925))
        val steps = listOf(RouteStep("Kampüs Caddesi üzerinde yürü", 40.9915, 27.5783, "depart", "", 0), RouteStep("Sola dön, Hastane Yolu", 40.9918, 27.5790, "turn", "left", 1), RouteStep("Sağa dön, Kampüs Sokağı", 40.9922, 27.5796, "turn", "right", 2), RouteStep("Hedefe vardın", 40.9925, 27.5800, "arrive", "", 3))
        return to to Route(c, 140.0, 120.0, steps, "foot")
    }
    fun ride(): Pair<Place, Route> {
        val to = Place("Tekirdağ Otogarı", "Süleymanpaşa", 40.9790, 27.5150); val a = doubleArrayOf(27.5783, 40.9915); val b = doubleArrayOf(27.5760, 40.9900); val e = doubleArrayOf(27.5160, 40.9795); val z = doubleArrayOf(27.5150, 40.9790)
        fun one(l: String, sec: Double, t: Long) = Route(listOf(a, b, e, z), 6200.0, sec, listOf(RouteStep("Durağa yürü", a[1], a[0], "depart", "", 0, leg = 0), RouteStep("$l hattına bin", b[1], b[0], "board", "", 1, leg = 1), RouteStep("Vardın", z[1], z[0], "arrive", "", 3, leg = 2)), "transit",
            listOf(Leg("walk", listOf(a, b), seconds = 180.0), Leg("bus", listOf(b, e), l, "Tıp Fakültesi", "Otogar", sec - 300, "#12B5B8", "14:25", "14:47", "Otogar", 9), Leg("walk", listOf(e, z), seconds = 120.0))).also { it.leaves = t; it.arrives = t + (sec * 1000).toLong() }
        val t = System.currentTimeMillis() + 300_000L; val l = listOf(one("32", 1620.0, t), one("2/7", 1980.0, t + 400_000L), one("1", 2280.0, t + 700_000L)); l.forEach { it.choices = l }
        return to to l[0]
    }
}
