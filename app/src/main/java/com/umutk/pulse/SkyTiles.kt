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
class GnssTile : ToolkitTile() { override val motion: String get() = "spin"; override val start: String get() = "toolkit:gnsssky"; override val trName: String get() = "GNSS gökyüzü" }
@androidx.annotation.RequiresApi(24)
class SunPathTile : ToolkitTile() { override val motion: String get() = "spin"; override val start: String get() = "toolkit:sunpath"; override val trName: String get() = "Güneş yolu" }
@androidx.annotation.RequiresApi(24)
class TidesTile : ToolkitTile() { override val motion: String get() = "wobble"; override val start: String get() = "toolkit:tides"; override val trName: String get() = "Gelgit" }
@androidx.annotation.RequiresApi(24)
class EarthTile : ToolkitTile() { override val motion: String get() = "spin"; override val start: String get() = "toolkit:earth"; override val trName: String get() = "Dünya" }
