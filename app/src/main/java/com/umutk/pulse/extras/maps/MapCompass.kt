package com.umutk.pulse.extras.maps

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.style.expressions.Expression
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow

/** Which way the phone looks, told a few times a second and only when it has turned: the mark on the map turns with the person standing still, too. */
@Composable
internal fun HeadingWatch(on: Boolean, turned: (Float) -> Unit) { val c = LocalContext.current; val tell by rememberUpdatedState(turned)
    DisposableEffect(on) {
        val sm = c.getSystemService(Context.SENSOR_SERVICE) as SensorManager; val s = if (on) sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) else null
        val m = FloatArray(9); val q = FloatArray(9); val o = FloatArray(3); var said = -999f; var at = 0L; var x = 0f; var y = 0f
        @Suppress("DEPRECATION") val screen = (c.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager).defaultDisplay
        val ear = object : SensorEventListener { override fun onAccuracyChanged(s: Sensor?, a: Int) {}
            override fun onSensorChanged(e: SensorEvent) {
                runCatching { SensorManager.getRotationMatrixFromVector(m, if (e.values.size > 4) e.values.copyOf(4) else e.values) }.onFailure { return }
                // held upright the phone looks along its back, lying flat along its top edge; the screen may be turned
                val (ax, ay) = when (screen.rotation) { Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X; Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y; Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X; else -> SensorManager.AXIS_X to SensorManager.AXIS_Y }
                SensorManager.remapCoordinateSystem(m, ax, ay, q); if (q[7] > .7f) { q.copyInto(m); SensorManager.remapCoordinateSystem(m, SensorManager.AXIS_X, SensorManager.AXIS_Z, q) }
                SensorManager.getOrientation(q, o); x += (kotlin.math.sin(o[0]) - x) * .25f; y += (cos(o[0]) - y) * .25f
                val h = (Math.toDegrees(kotlin.math.atan2(x, y).toDouble()).toFloat() + 360f) % 360f; val now = SystemClock.elapsedRealtime()
                if (now - at < 110L || abs((h - said + 540f) % 360f - 180f) < 2.5f) return; at = now; said = h; tell(h) } }
        if (s != null) sm.registerListener(ear, s, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(ear) } } }

internal object MapTurn {
    /** The map turned the way the person looks, the person in the middle. */
    fun camera(m: MapLibreMap, lat: Double, lon: Double, heading: Float) { if (lat.isNaN()) return; val p = m.cameraPosition
        runCatching { m.easeCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder(p).target(LatLng(lat, lon)).zoom(maxOf(p.zoom, 15.0)).tilt(45.0).bearing(heading.toDouble()).build()), 260, false) } }
    /** How many dp the uncertainty of a place is wide at zoom 0; the ring round the mark grows from it. */
    fun ring(accuracy: Float, lat: Double) = accuracy.coerceIn(0f, 2000f) / (78271.5 * cos(Math.toRadians(lat)))
    /** The ring: as wide as the place is uncertain, never smaller than the mark's own glow. */
    fun radius(): Expression = Expression.interpolate(Expression.exponential(2f), Expression.zoom(), *listOf(4, 9, 12, 14, 16, 18, 20, 22).map { z -> Expression.stop(z, Expression.max(Expression.literal(22f), Expression.product(Expression.toNumber(Expression.coalesce(Expression.get("r"), Expression.literal(0f))), Expression.literal(2.0.pow(z))))) }.toTypedArray())
}
