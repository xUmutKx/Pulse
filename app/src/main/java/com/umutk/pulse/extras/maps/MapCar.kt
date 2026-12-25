package com.umutk.pulse.extras.maps

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.car.app.AppManager
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.model.DateTimeWithZone
import androidx.car.app.model.Distance
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.navigation.NavigationManager
import androidx.car.app.navigation.NavigationManagerCallback
import androidx.car.app.navigation.model.Maneuver
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.car.app.navigation.model.RoutingInfo
import androidx.car.app.navigation.model.Step
import androidx.car.app.navigation.model.TravelEstimate
import androidx.car.app.validation.HostValidator
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.umutk.pulse.tr
import kotlinx.coroutines.launch
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max

/**
 * Pulse Maps on Android Auto: home, work, the starred places and the places gone to most, then turn-by-turn on the car's screen (the next
 * turn, its distance, the time left) over a drawing of the route and the car on it. A Pulse built outside the Play Store shows in Android
 * Auto once "Unknown sources" is on in Android Auto's developer settings.
 */
class PulseCarService : CarAppService() {
    override fun createHostValidator(): HostValidator = HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
    @Suppress("DEPRECATION")
    override fun onCreateSession(): Session = PulseCarSession()
}

class PulseCarSession : Session() {
    override fun onCreateScreen(intent: Intent): Screen = CarPlaces(carContext)
}

/** where to go: home, work, starred, frequent */
private class CarPlaces(c: CarContext) : Screen(c) {
    override fun onGetTemplate(): Template {
        val list = ItemList.Builder()
        val seen = ArrayList<Place>()
        fun add(p: Place?, title: String? = null) {
            if (p == null || seen.any { MapNav.meters(it.lat, it.lon, p.lat, p.lon) < 30 } || seen.size >= 6) return
            seen += p
            list.addItem(Row.Builder().setTitle(title ?: p.name.ifBlank { "%.4f, %.4f".format(p.lat, p.lon) }).apply { if (p.detail.isNotBlank()) addText(p.detail) }
                .setOnClickListener { screenManager.push(CarNav(carContext, p)) }.build())
        }
        add(MapHomeWork.get(carContext, "home"), tr("Home", "Ev"))
        add(MapHomeWork.get(carContext, "work"), tr("Work", "İş"))
        MapBookmarks.all(carContext).forEach { add(it) }
        MapTrips.often(carContext).forEach { add(it) }
        if (seen.isEmpty()) return MessageTemplate.Builder(tr("Set home and work, or star places, in Pulse Maps on the phone.", "Telefondaki Pulse Haritalar'da evi, işi ya da yıldızlı yerleri ayarla."))
            .setTitle("Pulse Maps").setHeaderAction(Action.APP_ICON).build()
        return ListTemplate.Builder().setSingleList(list.build()).setTitle(tr("Where to?", "Nereye?")).setHeaderAction(Action.APP_ICON).build()
    }
}

/** turn-by-turn to [to]: the route from where the car is, followed as it moves; drawn on the car's screen */
private class CarNav(c: CarContext, val to: Place) : Screen(c), SurfaceCallback, LocationListener {
    private var route: Route? = null
    private var me: Location? = null
    private var step = 0
    private var err: String? = null
    private var surface: SurfaceContainer? = null
    private var visible = Rect()
    private val nav = c.getCarService(NavigationManager::class.java)
    private var started = false
    private var asking = false
    private var at = 0   // the point of the line reached

    init {
        c.getCarService(AppManager::class.java).setSurfaceCallback(this)
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onCreate(owner: LifecycleOwner) {
                nav.setNavigationManagerCallback(object : NavigationManagerCallback { override fun onStopNavigation() { stop() } })
                listen()
            }
            override fun onDestroy(owner: LifecycleOwner) {
                (carContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager)?.removeUpdates(this@CarNav)
                if (started) runCatching { nav.navigationEnded() }
                runCatching { nav.clearNavigationManagerCallback() }
                carContext.getCarService(AppManager::class.java).setSurfaceCallback(null)
            }
        })
    }

    private fun stop() { screenManager.pop() }

    private fun listen() {
        val lm = carContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        if (ContextCompat.checkSelfPermission(carContext, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            err = tr("Allow location for Pulse Maps on the phone.", "Telefonda Pulse Haritalar'a konum izni ver."); invalidate(); return
        }
        runCatching { lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time } }.getOrNull()?.let { onLocationChanged(it) }
        runCatching { lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 2f, this, Looper.getMainLooper()) }
        runCatching { lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 3000L, 10f, this, Looper.getMainLooper()) }
    }

    override fun onLocationChanged(l: Location) {
        if (l.provider == LocationManager.NETWORK_PROVIDER && me?.provider == LocationManager.GPS_PROVIDER && l.time - (me?.time ?: 0) < 10_000) return
        me = l
        val r = route
        if (r == null) plan(l)
        else {
            // the step whose turn is still ahead: the nearest point of the line, then the first turn past it
            val near = MapNav.onWay(l.latitude, l.longitude, r.coords, max(0, at - 3))
            val off = MapNav.offRoute(l.latitude, l.longitude, r.coords, max(0, near - 5)); at = near
            if (off > 80 && !asking) { plan(l); return }
            step = r.steps.indexOfFirst { it.idx > near }.let { if (it < 0) r.steps.size - 1 else it }
            val st = r.steps.getOrNull(step)
            if (st?.type == "arrive" && MapNav.meters(l.latitude, l.longitude, st.lat, st.lon) < 30) { stop(); return }
        }
        invalidate(); draw()
    }

    private fun plan(l: Location) {
        if (asking) return
        asking = true
        lifecycleScope.launch {
            RouteAvoid.load(carContext)
            val r = runCatching { MapNav.route(l.latitude, l.longitude, to.lat, to.lon, "car", if (l.hasBearing()) l.bearing else null, avoidTolls = RouteAvoid.tolls) }.getOrNull()
            asking = false
            if (r == null) { err = tr("No route found.", "Rota bulunamadı."); invalidate(); return@launch }
            route = r; step = 0; at = 0; err = null
            launch { NavExtras.addLanes(r); if (route === r) invalidate() }
            if (!started) { runCatching { nav.navigationStarted() }; started = true }
            invalidate(); draw()
        }
    }

    private fun maneuver(st: RouteStep): Int {
        val k = (st.modifier + " " + st.type).lowercase()
        return when {
            st.type == "arrive" -> Maneuver.TYPE_DESTINATION
            st.type == "depart" -> Maneuver.TYPE_DEPART
            k.contains("roundabout") || k.contains("rotary") -> Maneuver.TYPE_ROUNDABOUT_ENTER_AND_EXIT_CCW
            k.contains("uturn") -> Maneuver.TYPE_U_TURN_LEFT
            k.contains("on ramp") && k.contains("left") -> Maneuver.TYPE_ON_RAMP_SLIGHT_LEFT
            k.contains("on ramp") -> Maneuver.TYPE_ON_RAMP_SLIGHT_RIGHT
            k.contains("off ramp") && k.contains("left") -> Maneuver.TYPE_OFF_RAMP_NORMAL_LEFT
            k.contains("off ramp") -> Maneuver.TYPE_OFF_RAMP_NORMAL_RIGHT
            k.contains("fork") && k.contains("left") -> Maneuver.TYPE_FORK_LEFT
            k.contains("fork") -> Maneuver.TYPE_FORK_RIGHT
            k.contains("merge") -> Maneuver.TYPE_MERGE_SIDE_UNSPECIFIED
            k.contains("sharp left") -> Maneuver.TYPE_TURN_SHARP_LEFT
            k.contains("sharp right") -> Maneuver.TYPE_TURN_SHARP_RIGHT
            k.contains("slight left") -> Maneuver.TYPE_TURN_SLIGHT_LEFT
            k.contains("slight right") -> Maneuver.TYPE_TURN_SLIGHT_RIGHT
            k.contains("left") -> Maneuver.TYPE_TURN_NORMAL_LEFT
            k.contains("right") -> Maneuver.TYPE_TURN_NORMAL_RIGHT
            else -> Maneuver.TYPE_STRAIGHT
        }
    }

    /** the turn's arrow, drawn: the same angle the phone's turn card uses */
    private fun arrow(st: RouteStep): CarIcon {
        val b = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        val cv = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; style = Paint.Style.FILL }
        if (st.type == "arrive") { cv.drawCircle(48f, 40f, 22f, p); val t = Path().apply { moveTo(30f, 52f); lineTo(66f, 52f); lineTo(48f, 86f); close() }; cv.drawPath(t, p) }
        else {
            cv.save(); cv.rotate(MapNav.turnAngle(st) - 90f, 48f, 48f)
            val a = Path().apply { moveTo(48f, 8f); lineTo(80f, 44f); lineTo(58f, 44f); lineTo(58f, 88f); lineTo(38f, 88f); lineTo(38f, 44f); lineTo(16f, 44f); close() }
            cv.drawPath(a, p); cv.restore()
        }
        return CarIcon.Builder(IconCompat.createWithBitmap(b)).build()
    }

    override fun onGetTemplate(): Template {
        val strip = ActionStrip.Builder().addAction(Action.Builder().setTitle(tr("Stop", "Bitir")).setOnClickListener { stop() }.build()).build()
        val b = NavigationTemplate.Builder().setActionStrip(strip)
        val r = route; val l = me
        err?.let { e -> return MessageTemplate.Builder(e).setTitle(to.name.ifBlank { "Pulse Maps" }).setHeaderAction(Action.BACK).build() }
        if (r == null || l == null) return b.setNavigationInfo(RoutingInfo.Builder().setLoading(true).build()).build()
        val st = r.steps.getOrNull(step) ?: return b.build()
        val d = MapNav.meters(l.latitude, l.longitude, st.lat, st.lon)
        val man = Maneuver.Builder(maneuver(st)).setIcon(arrow(st)).apply {
            if (maneuver(st) == Maneuver.TYPE_ROUNDABOUT_ENTER_AND_EXIT_CCW) setRoundaboutExitNumber(st.exit.toIntOrNull()?.coerceIn(1, 9) ?: 1)
        }.build()
        val info = RoutingInfo.Builder().setCurrentStep(Step.Builder(st.text).setManeuver(man).apply {
            if (st.lanes.isNotEmpty()) { for (q in NavLanes.forCar(st)) addLane(q); setLanesImage(CarIcon.Builder(IconCompat.createWithBitmap(NavLanes.picture(st))).build()) }
        }.build(), dist(d))
        r.steps.getOrNull(step + 1)?.let { n -> info.setNextStep(Step.Builder(n.text).setManeuver(Maneuver.Builder(maneuver(n)).setIcon(arrow(n)).apply {
            if (maneuver(n) == Maneuver.TYPE_ROUNDABOUT_ENTER_AND_EXIT_CCW) setRoundaboutExitNumber(n.exit.toIntOrNull()?.coerceIn(1, 9) ?: 1) }.build()).build()) }
        b.setNavigationInfo(info.build())
        // the time and the distance left: the share of the line still ahead
        val near = st.idx.coerceIn(0, r.coords.size - 1)
        val left = max(0.0, r.meters * (1 - near.toDouble() / max(1, r.coords.size - 1)) + d)
        val secs = (r.seconds * left / max(1.0, r.meters)).toLong()
        val arrive = DateTimeWithZone.create(System.currentTimeMillis() + secs * 1000, TimeZone.getDefault())
        b.setDestinationTravelEstimate(TravelEstimate.Builder(dist(left), arrive).setRemainingTimeSeconds(secs).build())
        return b.build()
    }

    private fun dist(m: Double) = if (m >= 1000) Distance.create(m / 1000, Distance.UNIT_KILOMETERS) else Distance.create((m / 10).toInt() * 10.0, Distance.UNIT_METERS)

    // ---- the drawing on the car's screen: the route line ahead, the car in the middle, north up ----
    override fun onSurfaceAvailable(c: SurfaceContainer) { surface = c; draw() }
    override fun onSurfaceDestroyed(c: SurfaceContainer) { surface = null }
    override fun onVisibleAreaChanged(r: Rect) { visible = r; draw() }
    override fun onStableAreaChanged(r: Rect) { draw() }

    private fun draw() {
        val sc = surface ?: return
        val s = sc.surface ?: return
        if (!s.isValid) return
        val cv = runCatching { s.lockCanvas(null) }.getOrNull() ?: return
        try {
            val dark = carContext.isDarkMode
            cv.drawColor(if (dark) 0xFF101418.toInt() else 0xFFEEF1F4.toInt())
            val area = if (visible.width() > 0) visible else Rect(0, 0, sc.width, sc.height)
            val cx = area.exactCenterX(); val cy = area.top + area.height() * .62f
            val l = me; val r = route
            if (l != null && r != null) {
                // 1 px ≈ 1.6 m: a few hundred metres around the car
                val mPerPx = 1.6
                val k = cos(Math.toRadians(l.latitude))
                fun x(lon: Double) = (cx + (lon - l.longitude) * 111320.0 * k / mPerPx).toFloat()
                fun y(lat: Double) = (cy - (lat - l.latitude) * 110540.0 / mPerPx).toFloat()
                val path = Path()
                // only what is on the screen, not the whole way to the end
                for (i in max(0, at - 40)..r.coords.lastIndex) { val p = r.coords[i]; if (path.isEmpty) path.moveTo(x(p[0]), y(p[1])) else path.lineTo(x(p[0]), y(p[1])); if (i > at + 40 && (abs(x(p[0]) - cx) > sc.width * 2 || abs(y(p[1]) - cy) > sc.height * 2)) break }
                cv.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 22f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; color = if (dark) 0xFF0B3A66.toInt() else 0xFF7FB3F0.toInt() })
                cv.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 14f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; color = 0xFF1A73E8.toInt() })
                route?.steps?.getOrNull(step)?.let { st -> cv.drawCircle(x(st.lon), y(st.lat), 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }) }
                val end = r.coords.last()
                cv.drawCircle(x(end[0]), y(end[1]), 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE53935.toInt() })
            }
            // the car: an arrow pointing where it goes
            cv.save(); cv.rotate(l?.takeIf { it.hasBearing() }?.bearing ?: 0f, cx, cy)
            val car = Path().apply { moveTo(cx, cy - 26f); lineTo(cx + 18f, cy + 18f); lineTo(cx, cy + 8f); lineTo(cx - 18f, cy + 18f); close() }
            cv.drawPath(car, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE })
            cv.drawPath(car, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1A73E8.toInt(); style = Paint.Style.STROKE; strokeWidth = 5f })
            cv.restore()
        } finally { runCatching { s.unlockCanvasAndPost(cv) } }
    }

    @Deprecated("Deprecated in Java") override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}
}
