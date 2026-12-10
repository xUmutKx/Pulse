package com.umutk.pulse

import android.hardware.Sensor
import android.hardware.SensorManager

/* Quick Settings tiles for the sensor and sky tools of the Toolkit: a sensor tile shows its live reading under its name
   (a tap switches the reading on and off), the others open their tool. */

@androidx.annotation.RequiresApi(24)
class AltimeterTile : ToolkitTile() {
    override val motion: String get() = "bounce"
    override val start: String get() = "toolkit:altimeter"
    override val trName: String get() = "Altimetre"
    override val sensor: Int? get() = Sensor.TYPE_PRESSURE
    override fun subtitleFor(values: FloatArray?): String? = values?.let {
        "%.0f m · %.0f hPa".format(SensorManager.getAltitude(SensorManager.PRESSURE_STANDARD_ATMOSPHERE, it[0]), it[0])
    }
}
@androidx.annotation.RequiresApi(24)
class MagnetometerTile : ToolkitTile() {
    override val motion: String get() = "wobble"
    override val start: String get() = "toolkit:magnetometer"
    override val trName: String get() = "Manyetometre"
    override val sensor: Int? get() = Sensor.TYPE_MAGNETIC_FIELD
    override fun subtitleFor(values: FloatArray?): String? = values?.let {
        "%.0f µT".format(Math.sqrt((it[0] * it[0] + it[1] * it[1] + it[2] * it[2]).toDouble()))
    }
}
@androidx.annotation.RequiresApi(24)
class ClinometerTile : ToolkitTile() {
    override val motion: String get() = "level"
    override val start: String get() = "toolkit:clinometer"
    override val trName: String get() = "Eğim ölçer"
    override val sensor: Int? get() = Sensor.TYPE_ACCELEROMETER
    override fun subtitleFor(values: FloatArray?): String? = values?.let {
        val pitch = Math.toDegrees(Math.atan2(it[1].toDouble(), Math.hypot(it[0].toDouble(), it[2].toDouble())))
        val roll = Math.toDegrees(Math.atan2(-it[0].toDouble(), it[2].toDouble()))
        "%.0f° · %.0f°".format(pitch, roll)
    }
}
@androidx.annotation.RequiresApi(24)
class ToneTile : ToolkitTile() { override val motion: String get() = "pulse"; override val start: String get() = "toolkit:tonegenerator"; override val trName: String get() = "Ton üreteci" }
@androidx.annotation.RequiresApi(24)
class SoundMeterTile : ToolkitTile() { override val motion: String get() = "pulse"; override val start: String get() = "toolkit:soundmeter"; override val trName: String get() = "Ses ölçer" }
@androidx.annotation.RequiresApi(24)
class GnssTile : ToolkitTile() {
    override val motion: String get() = "spin"
    override val start: String get() = "toolkit:gnsssky"
    override val trName: String get() = "GNSS gökyüzü"
    // the satellites seen and used, counted while the panel is open (needs the location permission)
    private var seen = -1; private var used = 0
    private var cb: Any? = null
    override fun subtitleFor(values: FloatArray?): String? = if (seen < 0) null else tr("$seen sats · $used used", "$seen uydu · $used kullanılan")
    override fun onStartListening() { super.onStartListening(); watch(true) }
    override fun onStopListening() { watch(false); super.onStopListening() }
    @Suppress("MissingPermission")
    private fun watch(on: Boolean) {
        if (android.os.Build.VERSION.SDK_INT < 24) return
        val lm = getSystemService(android.location.LocationManager::class.java) ?: return
        (cb as? android.location.GnssStatus.Callback)?.let { runCatching { lm.unregisterGnssStatusCallback(it) } }; cb = null
        if (!on || checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) return
        val c = object : android.location.GnssStatus.Callback() {
            override fun onSatelliteStatusChanged(st: android.location.GnssStatus) {
                seen = st.satelliteCount; used = (0 until st.satelliteCount).count { st.usedInFix(it) }; paint()
            }
        }
        if (runCatching { lm.registerGnssStatusCallback(c, main) }.getOrDefault(false)) cb = c
    }
}
@androidx.annotation.RequiresApi(24)
class SunPathTile : ToolkitTile() {
    override val motion: String get() = "spin"
    override val start: String get() = "toolkit:sunpath"
    override val trName: String get() = "Güneş yolu"
    override val refreshMs: Long get() = 60_000L
    /** Sunrise–sunset today at the last known place (NOAA's simple formula), e.g. "06:58 – 17:12 · 24°". */
    @Suppress("MissingPermission")
    override fun subtitleFor(values: FloatArray?): String? {
        val lm = getSystemService(android.location.LocationManager::class.java) ?: return null
        if (checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) return null
        val loc = runCatching { lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time } }.getOrNull() ?: return null
        val cal = java.util.Calendar.getInstance()
        val day = cal.get(java.util.Calendar.DAY_OF_YEAR)
        val g = 2 * Math.PI / 365 * (day - 1 + (cal.get(java.util.Calendar.HOUR_OF_DAY) - 12) / 24.0)
        val eq = 229.18 * (0.000075 + 0.001868 * Math.cos(g) - 0.032077 * Math.sin(g) - 0.014615 * Math.cos(2 * g) - 0.040849 * Math.sin(2 * g))
        val dec = 0.006918 - 0.399912 * Math.cos(g) + 0.070257 * Math.sin(g) - 0.006758 * Math.cos(2 * g) + 0.000907 * Math.sin(2 * g) - 0.002697 * Math.cos(3 * g) + 0.00148 * Math.sin(3 * g)
        val lat = Math.toRadians(loc.latitude)
        val cosH = (Math.cos(Math.toRadians(90.833)) / (Math.cos(lat) * Math.cos(dec))) - Math.tan(lat) * Math.tan(dec)
        val tz = cal.timeZone.getOffset(cal.timeInMillis) / 60000.0
        fun hm(min: Double): String { val m = ((min % 1440) + 1440) % 1440; return "%02d:%02d".format((m / 60).toInt(), (m % 60).toInt()) }
        // the sun's height now
        val now = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE) - tz + eq + 4 * loc.longitude
        val ha = Math.toRadians(now / 4 - 180)
        val elev = Math.toDegrees(Math.asin(Math.sin(lat) * Math.sin(dec) + Math.cos(lat) * Math.cos(dec) * Math.cos(ha)))
        val up = "%.0f°".format(elev)
        if (cosH > 1) return tr("Polar night · ", "Kutup gecesi · ") + up
        if (cosH < -1) return tr("Midnight sun · ", "Gece yarısı güneşi · ") + up
        val h = Math.toDegrees(Math.acos(cosH))
        val rise = 720 - 4 * (loc.longitude + h) - eq + tz
        val set = 720 - 4 * (loc.longitude - h) - eq + tz
        return hm(rise) + " – " + hm(set) + " · " + up
    }
}
@androidx.annotation.RequiresApi(24)
class TidesTile : ToolkitTile() { override val motion: String get() = "wobble"; override val start: String get() = "toolkit:tides"; override val trName: String get() = "Gelgit" }
@androidx.annotation.RequiresApi(24)
class EarthTile : ToolkitTile() { override val motion: String get() = "spin"; override val start: String get() = "toolkit:earth"; override val trName: String get() = "Dünya" }
