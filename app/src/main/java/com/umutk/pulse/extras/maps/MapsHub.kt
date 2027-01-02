package com.umutk.pulse.extras.maps

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.PointF
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.umutk.pulse.PButton
import com.umutk.pulse.PChip
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSlider
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import androidx.compose.ui.graphics.asImageBitmap
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import java.util.Locale
import kotlin.math.hypot

private const val EMPTY = """{"type":"FeatureCollection","features":[]}"""

/** Pulse Maps: a 3D map with search, routes, spoken turn-by-turn navigation, saved (offline) areas, satellite views and a few secrets. */
@Composable
fun MapsHub(back: () -> Unit) {
    // the map engine's library comes first (downloaded once, the first time Maps opens)
    val nctx = LocalContext.current
    var engine by remember { mutableStateOf(if (MapNative.ready) null else "…") }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (!MapNative.ready) engine = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { MapNative.ensure(nctx.applicationContext) }
    }
    if (engine != null) {
        var tick by remember { mutableStateOf(0) }
        androidx.compose.runtime.LaunchedEffect(engine, tick) { if (engine == "…") { kotlinx.coroutines.delay(300); tick++ } }
        Box(Modifier.fillMaxSize().background(Color.Black).clickable(enabled = engine != "…") { back() }, contentAlignment = Alignment.Center) {
            if (engine == "…") Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val p = MapNative.progress
                if (p in 0f..1f) androidx.compose.material3.CircularProgressIndicator(progress = { p }, color = Color.White) else androidx.compose.material3.CircularProgressIndicator(color = Color.White)
                Text(tr("Getting the map engine", "Harita motoru indiriliyor"), color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(top = 12.dp))
            } else Text(engine ?: "", color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(24.dp))
        }
        return
    }
    MapsHubBody(back)
}

@Composable
private fun MapsHubBody(back: () -> Unit) {
    if (Build.VERSION.SDK_INT < 23) {
        BackHandler { back() }
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            PIcon("location", T.sub, 48.dp)
            Text(tr("Maps needs Android 6 or newer.", "Haritalar Android 6 veya üstü ister."), color = T.text, fontSize = 15.sp, modifier = Modifier.padding(top = 12.dp))
        }
        return
    }
    // an APK built without the map's native library shows a message instead of crashing (issue #146)
    val mapLib = remember { runCatching { System.loadLibrary("maplibre") }.isSuccess }
    if (!mapLib) {
        BackHandler { back() }
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            PIcon("location", T.sub, 48.dp)
            Text(tr("The map is not part of this app. Pulse Maps has it.", "Harita bu uygulamada yok. Pulse Maps'te var."), color = T.text, fontSize = 15.sp, modifier = Modifier.padding(top = 12.dp))
        }
        return
    }
    val ctx = LocalContext.current
    val sp = remember { ctx.getSharedPreferences("maps", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    val dens = LocalDensity.current.density
    remember { Tekulas.init(ctx); MapKeys.init(ctx); 0 }
    // the screen on its side: search and sheets in one column at the left, the map's middle in the free part beside it
    var boxSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    val dock = rememberMapDock(boxSize)

    // settings
    var sourceId by remember { mutableStateOf(sp.getString("source", null) ?: if (T.dark) "amoled" else "positron") }   // flat dark (or white) first   // the plain Kite-like look first: black or white
    var threeD by remember { mutableStateOf(sp.getBoolean("3d_v3", true)) }   // 3D buildings: on by default (the owner wants them; a new key, so an old "off" does not hide them), the cube button turns them off; the tilt is a two-finger drag
    var cityLayer by remember { mutableStateOf(sp.getBoolean("city", false)) }
    var pure by remember { mutableStateOf(sp.getBoolean("pure_black", false)) }   // full black: the AMOLED map with nothing standing on it (no 3D, trees, boats or greens)
    var amoled by remember { mutableStateOf(sp.getBoolean("amoled", true)) }   // pure black by default (a white map stays white)
    var night by remember { mutableStateOf(sp.getBoolean("night", false)) }
    var facades by remember { mutableStateOf(sp.getBoolean("facades", false)) }   // the 3D buildings painted with windows and walls, as in old city games
    var traffic by remember { mutableStateOf(sp.getBoolean("traffic", false)) }   // the roads coloured by how busy they usually are
    var weather by remember { mutableStateOf(sp.getBoolean("weather", false)) }   // clouds and rain over the map, live
    var quakes by remember { mutableStateOf(sp.getBoolean("quakes", false)) }   // the earthquakes of the last day and a half
    var busLines by remember { mutableStateOf(sp.getBoolean("bus_lines", false)) }   // bus and dolmuş lines with their stops, close up
    var skyFx by remember { mutableStateOf(sp.getBoolean("sky_fx", true)) }   // rain or snow falling over the map when it rains or snows there now
    var skyNow by remember { mutableStateOf<MapSky.Now?>(null) }
    var life by remember { mutableStateOf(sp.getBoolean("life2", true)) }   // people walking, fish and birds close up (on by default since 2.7.7)
    var rail by remember { mutableStateOf(sp.getBoolean("rail", true)) }
    var terrain by remember { mutableStateOf(sp.getBoolean("terrain", true)) }   // hills shaded from open elevation data   // İstanbul's metro, Marmaray, tram and metrobüs lines on the map
    var greens by remember { mutableStateOf(sp.getBoolean("ground", true)) }   // the ground: grass, parks, woods, fields, sand and trees
    val bare = pure && sourceId == "amoled"
    MapProps.greens = greens && !bare
    var meModel by remember { mutableStateOf(MeMarker.get(ctx)) }   // the person's own marker: the purple blob, an arrow, a dot, a car, a motorbike, a bicycle
    var startAt by remember { mutableStateOf(sp.getString("start", "me") ?: "me") }   // "me": opens at the person's location, "last": where the map was left
    // a white map stays white: AMOLED black is only for the maps that are not light by themselves
    val black = (amoled && !MapSources.light(sourceId)) || sourceId == "amoled"
    Operators.dark = black
    fun save() = sp.edit().putString("source", sourceId).putBoolean("pure_black", pure).putBoolean("3d_v3", threeD).putBoolean("city", cityLayer).putBoolean("amoled", amoled).putBoolean("night", night).putBoolean("facades", facades).putBoolean("traffic", traffic).putBoolean("weather", weather).putBoolean("quakes", quakes).putBoolean("bus_lines", busLines).putBoolean("life2", life).putBoolean("sky_fx", skyFx).putBoolean("rail", rail).putBoolean("terrain", terrain).putBoolean("ground", greens).putString("start", startAt).apply()

    // where the person is
    var me by remember { mutableStateOf<Location?>(null) }
    var follow by remember { mutableStateOf(false) }
    // the map turns the way the person looks (a second press on the location button)
    var facing by remember { mutableStateOf(false) }
    // while navigating, a hand on the map lets go of the camera: it stays where the person put it until the centre button is pressed
    var navFree by remember { mutableStateOf(false) }
    var navGest by remember { mutableIntStateOf(0) }
    var locOn by remember { mutableStateOf(0) } // bumped when location is switched on here, so the listeners start again
    var replan by remember { mutableStateOf<Place?>(null) }
    var hasLoc by remember { mutableStateOf(listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION).any { ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED }) }
    var denied by remember { mutableIntStateOf(0) }   // the permission was asked for and refused
    val askLoc = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r -> hasLoc = r.values.any { it }; if (hasLoc) follow = true else denied++ }

    // search, place, route, navigation
    var query by remember { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }
    val results = remember { mutableStateListOf<Place>() }
    // the found places: two rows show under the search box and the rest scroll; the map shows the pins of those two rows only
    val resultsList = rememberLazyListState()
    var resultsFrom by remember { mutableIntStateOf(0) }
    // the place, the way there and whether one is under way: kept together, so that nothing opened on the way takes them away
    val hold = remember { NavHold() }
    var place by hold::place
    var railLine by remember { mutableStateOf<IstRail.RLine?>(null) }
    val stopHold = remember { StopHold(sp) }   // the stop that was tapped, and whether the stops are on the map
    var startPlace by remember { mutableStateOf<Place?>(null) }   // where the route starts; null: the person's own location
    val stops = remember { mutableStateListOf<Place>() }            // stops on the way, in order
    var askFor by remember { mutableStateOf<Place?>(null) }         // the place whose sheet shows how to go there (Route pressed, or a town's name on the map)
    val routeAsk = remember { intArrayOf(0) }                       // the newest route asked for: an older answer that comes late is dropped
    var picking by remember { mutableStateOf<String?>(null) }       // "start" / "stop": the next place opened (search or map) fills it
    var target by remember { mutableStateOf<Place?>(null) }         // the destination, kept while a start or a stop is picked
    // a route starts by public transport unless another way was picked last time (the last pick is kept, transit too)
    var profile by remember { mutableStateOf(sp.getString("profile_v2", null) ?: "transit") }
    var route by hold::route
    var busy by remember { mutableStateOf(false) }
    var navigating by hold::on
    val pipAct = remember { generateSequence(ctx) { (it as? android.content.ContextWrapper)?.baseContext }.firstNotNullOfOrNull { it as? androidx.activity.ComponentActivity } }
    var inPip by remember { mutableStateOf(false) }
    var voiceDialog by remember { mutableStateOf(false) }
    var arrived by remember { mutableStateOf(false) }
    var stepIdx by remember { mutableIntStateOf(0) }
    var walking by remember { mutableStateOf(false) }     // the street-level walk with a stick
    val wide = dock.on && !walking && !inPip
    val side = if (wide) (dock.taken.value * dens).toInt() else 0
    MapDock.side = side; MapDock.wide = wide
    var spoken by remember { mutableIntStateOf(0) }          // 0: nothing said for this step, 1: said at 300 m, 2: said at 80 m
    var lastReroute by remember { mutableStateOf(0L) }
    // driving extras: speed cameras on the route, which ones were already warned about, lanes found (a tick redraws the banner), the voice muted
    var cams by remember { mutableStateOf<List<SpeedCam>>(emptyList()) }
    val camWarned = remember { HashSet<Int>() }
    var lanesTick by remember { mutableIntStateOf(0) }
    var muted by remember { mutableStateOf(NavExtras.muted(ctx)) }
    DisposableEffect(pipAct) {
        val l = androidx.core.util.Consumer<androidx.core.app.PictureInPictureModeChangedInfo> { inPip = it.isInPictureInPictureMode; if (inPip) { follow = true; navFree = false } }
        pipAct?.addOnPictureInPictureModeChangedListener(l)
        onDispose { pipAct?.removeOnPictureInPictureModeChangedListener(l) }
    }
    // Android 12 and later: leaving by a gesture makes the small window too
    LaunchedEffect(navigating) {
        val a = pipAct
        if (android.os.Build.VERSION.SDK_INT >= 31 && a is com.umutk.pulse.MapsActivity) runCatching {
            a.setPictureInPictureParams(android.app.PictureInPictureParams.Builder().setAspectRatio(android.util.Rational(3, 4)).setAutoEnterEnabled(navigating).build())
        }
    }
    var panel by remember { mutableStateOf<String?>(null) }   // "layers" or null
    var menu by remember { mutableStateOf(false) }            // the ⋮ menu
    var street by remember { mutableStateOf<Pair<Double, Double>?>(null) }   // the street-level view, where it was opened
    var interiorAt by remember { mutableStateOf<Pair<Double, Double>?>(null) }   // a building's own inside, doll's-house style, where it was opened
    var showBus by remember { mutableStateOf(false) }         // the operator's live-bus page, over the map
    var showPharm by remember { mutableStateOf(false) }       // tonight's pharmacies: their pins and the list, nearest first
    var pharms by remember { mutableStateOf<List<Pharmacy.Duty>>(emptyList()) }
    var keysVer by remember { mutableIntStateOf(0) }          // a key was typed: the map and its traffic are loaded again a moment later
    var keysApplied by remember { mutableIntStateOf(0) }
    var leaveAt by remember { mutableStateOf<java.util.Calendar?>(null) }   // transit: when to leave (null: now)
    var avoidTolls by remember { mutableStateOf(sp.getBoolean("avoid_tolls", false)) }   // car: keep off toll roads
    var tools by remember { mutableStateOf(false) }   // the right side's tools button is open
    // the buttons of the right side the person switched off (layers, rail, 3D, street, ruler, lines): kept on the phone
    var hiddenBtns by remember { mutableStateOf(ctx.getSharedPreferences("maps", 0).getString("hidden_btns", "").orEmpty().split(',').filter { it.isNotBlank() }.toSet()) }
    var btnDialog by remember { mutableStateOf(false) }
    var m3Rev by remember { mutableIntStateOf(0) }
    var m3Studio by remember { mutableStateOf(false) }
    var ships by remember { mutableStateOf(false) }   // the live ships of the world over the map
    LaunchedEffect(Unit) { Map3d.load(ctx) }
    val ovOn = remember { androidx.compose.runtime.mutableStateMapOf<String, Boolean>().apply { MapOverlays.KINDS.forEach { put(it, sp.getBoolean("ov_$it", false)) } } }
    var airOn by remember { mutableStateOf(sp.getBoolean("air", false)) }   // air quality and pollen where the map is
    var reportTick by remember { mutableIntStateOf(0) }   // a mark of the person's own was added: the works layer is drawn again
    var reporting by remember { mutableStateOf(false) }
    var cardsOpen by remember { mutableStateOf(false) }   // the transit cards panel (NFC)
    var measuring by remember { mutableStateOf(false) }   // measure distance: each tap on the map adds a point
    val measure = remember { mutableStateListOf<LatLng>() }
    var listsOpen by remember { mutableStateOf(false) }   // the place card's list chooser
    var keptVer by remember { mutableIntStateOf(0) }       // bumped when a list changes, so the star redraws
    var avoidFerry by remember { mutableStateOf(sp.getBoolean("avoid_ferries", false)) }
    var avoidHwy by remember { mutableStateOf(sp.getBoolean("avoid_highways", false)) }
    remember { RouteAvoid.load(ctx) }

    var bearing by remember { mutableFloatStateOf(0f) }
    var progress by remember { mutableIntStateOf(0) }       // the route point the person has reached
    var idleTick by remember { mutableIntStateOf(0) }       // the camera stopped: lamps and trees are rebuilt
    val moving = remember { booleanArrayOf(false) }          // the camera is moving: nothing extra is redrawn meanwhile
    val built = remember { doubleArrayOf(0.0, 0.0, -1.0) }    // where the lamps, trees and roofs were last built (lat, lon, zoom)
    val builtOn = remember { arrayOfNulls<Style>(1) }         // ...and on which style (a new style starts empty)

    // offline
    val saved = remember { mutableStateListOf<SavedArea>() }
    var saving by remember { mutableStateOf<Float?>(null) }
    var areaPick by remember { mutableStateOf(false) }   // choosing the area to save offline (nothing downloads until Download)
    var dlRegion by remember { mutableStateOf<org.maplibre.android.offline.OfflineRegion?>(null) }
    var dlPaused by remember { mutableStateOf(false) }
    var saveMsg by remember { mutableStateOf("") }
    fun reloadSaved() = MapOffline.list(ctx) { l -> saved.clear(); saved.addAll(l) }

    remember { MapOffline.roadsDir(ctx); RouteKeep.open(ctx); 0 }
    remember { NavVoice.load(ctx); 0 }
    var voiceLang by remember { mutableStateOf(NavVoice.picked) }; var langOpen by remember { mutableStateOf(false) }
    val tts = remember { arrayOfNulls<TextToSpeech>(1) }
    // ended on the notification: said at once, also while Maps is not in sight (the page itself follows when it is seen again)
    DisposableEffect(pipAct) {
        val end: () -> Unit = { navigating = false; tts[0]?.stop(); locOn++; if (android.os.Build.VERSION.SDK_INT >= 26 && pipAct?.isInPictureInPictureMode == true) pipAct.finish() }
        MapNavNotif.onEnd = end
        onDispose { if (MapNavNotif.onEnd === end) MapNavNotif.onEnd = null }
    }
    val stopsSaid = remember(route) { mutableSetOf<String>() }   // the bus stops already named on this trip
    DisposableEffect(Unit) {
        tts[0] = com.umutk.pulse.Voice.make(ctx) { ok -> if (ok == TextToSpeech.SUCCESS) tts[0]?.let { com.umutk.pulse.Voice.prepare(ctx, it, NavVoice.locale) } }
        onDispose { tts[0]?.shutdown() }
    }
    // what is spoken is short (MapVoice), and the same words are never said twice within a few seconds (no stutter when the fix jumps)
    val lastText = remember { arrayOf("") }; val lastAt = remember { longArrayOf(0L) }
    var navVol by remember { mutableFloatStateOf(sp.getFloat("nav_vol", 1f)) }     // how loud the voice is (the menu's slider)
    fun volBundle() = android.os.Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, navVol.coerceIn(0.05f, 1f)) }
    fun say(s0: String) {
        if (muted) return
        val s = MapVoice.short(s0); val now = System.currentTimeMillis()
        if (s == lastText[0] && now - lastAt[0] < 8000) return
        lastText[0] = s; lastAt[0] = now
        tts[0]?.speak(s, TextToSpeech.QUEUE_FLUSH, volBundle(), "pulse-nav")
    }

    // the map view and its lifecycle
    // the map opens in its own colour: a dark or black map no longer flashes white while its first tiles load
    val view = remember { MapLibre.getInstance(ctx); MapView(ctx, org.maplibre.android.maps.MapLibreMapOptions.createFromAttributes(ctx)
        .foregroundLoadColor(when { black -> android.graphics.Color.BLACK; MapSources.light(sourceId) -> 0xFFF2EFE9.toInt(); else -> 0xFF15171B.toInt() })).also { it.onCreate(null) } }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START -> { MapSeen.on.value = true; view.onStart() }; Lifecycle.Event.ON_RESUME -> view.onResume()
                // the small window of a navigation is a "paused" one: the map goes on being drawn there
                Lifecycle.Event.ON_PAUSE -> if (!MapNavNotif.active && !(android.os.Build.VERSION.SDK_INT >= 24 && pipAct?.isInPictureInPictureMode == true)) view.onPause()
                Lifecycle.Event.ON_STOP -> { view.onStop(); MapSeen.on.value = MapNavNotif.active }
                else -> {}
            }
        }
        owner.lifecycle.addObserver(obs)
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) view.onStart()
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) view.onResume()
        // short of memory: the kept tiles and the map's own spare ones go before Android closes Maps
        val short = object : android.content.ComponentCallbacks2 {
            override fun onConfigurationChanged(c: android.content.res.Configuration) {}
            @Deprecated("Deprecated in Java") override fun onLowMemory() = drop()
            override fun onTrimMemory(level: Int) { if (level == android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL || level >= android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) drop() }
            private fun drop() { CityTiles.forget(); runCatching { view.onLowMemory() } }
        }
        ctx.registerComponentCallbacks(short)
        val unwatch = {} // MapNet (2.8.55) is off: since it, Maps closed by itself (jni::PendingJavaException); MapLibre's own connection again, as in 2.8.53
        onDispose {
            unwatch()
            ctx.unregisterComponentCallbacks(short)
            owner.lifecycle.removeObserver(obs)
            view.onPause(); view.onStop(); view.onDestroy(); MapSeen.on.value = true
            locationOffIfMapsTurnedItOn()
        }
    }
    val globe = remember { GlobeState(512.0) }
    LaunchedEffect(view) {
        view.getMapAsync { m ->
            m.uiSettings.setLogoEnabled(false)
            // tiles seen once stay on the phone (a bigger cache than the default 50 MB), and the next zoom levels load ahead,
            // so moving back over a street does not load it again like a web page
            runCatching { m.prefetchesTiles = true; m.setPrefetchZoomDelta(4) }
            runCatching {
                org.maplibre.android.offline.OfflineManager.getInstance(ctx).setMaximumAmbientCacheSize(64L * 1024 * 1024,
                    object : org.maplibre.android.offline.OfflineManager.FileSourceCallback { override fun onSuccess() {}; override fun onError(message: String) {} })
            }
            m.uiSettings.setCompassEnabled(false)
            // two fingers dragged up or down tilt the view (and turn it); a steeper look than the default is allowed
            m.uiSettings.isTiltGesturesEnabled = true; m.uiSettings.isRotateGesturesEnabled = true; runCatching { m.setMaxPitchPreference(85.0) }
            // the tilt starts after a shorter two-finger drag and allows a less straight one, so it answers at once
            runCatching { m.gesturesManager.shoveGestureDetector.apply { pixelDeltaThreshold = 6f * dens; maxShoveAngle = 38f } }
            // turning the map waits for a clearer twist (MapLibre starts it after 3°): a two-finger drag up or down was read as a turn, and a turn blocks the tilt
            runCatching { m.gesturesManager.rotateGestureDetector.angleThreshold = 14f }
            // two fingers: moving the same way up/down = tilt only; opposite/circular motion = turn only
            runCatching {
                var sx = floatArrayOf(0f, 0f); var sy = floatArrayOf(0f, 0f); var decided = false
                view.setOnTouchListener { _, e ->
                    when (e.actionMasked) {
                        android.view.MotionEvent.ACTION_POINTER_DOWN -> if (e.pointerCount == 2) {
                            sx = floatArrayOf(e.getX(0), e.getX(1)); sy = floatArrayOf(e.getY(0), e.getY(1)); decided = false
                        }
                        android.view.MotionEvent.ACTION_MOVE -> if (e.pointerCount == 2 && !decided) {
                            val d0x = e.getX(0) - sx[0]; val d0y = e.getY(0) - sy[0]; val d1x = e.getX(1) - sx[1]; val d1y = e.getY(1) - sy[1]
                            val mv = maxOf(Math.hypot(d0x.toDouble(), d0y.toDouble()), Math.hypot(d1x.toDouble(), d1y.toDouble()))
                            if (mv > 10f * dens) {
                                decided = true
                                val sameVert = d0y * d1y > 0 && Math.abs(d0y + d1y) > 1.6f * (Math.abs(d0x) + Math.abs(d1x))
                                m.uiSettings.isTiltGesturesEnabled = sameVert
                                m.uiSettings.isRotateGesturesEnabled = !sameVert
                            }
                        }
                        android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                            decided = false; m.uiSettings.isTiltGesturesEnabled = true; m.uiSettings.isRotateGesturesEnabled = true
                        }
                    }
                    false
                }
            }
            zoomGlide(m)
            m.uiSettings.setAttributionTintColor(android.graphics.Color.GRAY)
            val last = sp.getString("cam", null)?.split(',')?.mapNotNull { it.toDoubleOrNull() }
            // the person's own place right away (the phone's last fix), close enough to read the streets; the live fix then takes over
            // opened again within half an hour: the map carries on where it was left, without jumping back to the person
            val recent = last != null && last.size >= 4 && System.currentTimeMillis() - last[3].toLong() < 30 * 60_000L
            val here = if (startAt == "me" && hasLoc && !recent) lastFix(ctx) ?: savedFix(ctx) else null
            if (here != null) me = me ?: here
            // opens on the person: with no saved fix yet, the first fix that comes in centres the map
            if (startAt == "me" && hasLoc && !recent) follow = true
            m.moveCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder()
                .target(when { here != null -> LatLng(here.latitude, here.longitude); last != null && last.size >= 3 -> LatLng(last[0], last[1]); else -> LatLng(39.0, 35.0) })
                .zoom(if (here != null) 16.5 else last?.getOrNull(2) ?: 5.0).tilt(if (threeD) 50.0 else 0.0).build()))
            m.addOnCameraMoveStartedListener { reason -> moving[0] = true; if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) { follow = false; facing = false; navFree = true; navGest++ } }
            m.addOnCameraMoveListener { m.cameraPosition.let { c -> c.target?.let { globe.follow(it.latitude, it.longitude, c.zoom) } } }
            m.addOnCameraIdleListener {
                moving[0] = false
                val c = m.cameraPosition; bearing = c.bearing.toFloat()
                c.target?.let { t -> sp.edit().putString("cam", "${t.latitude},${t.longitude},${c.zoom},${System.currentTimeMillis()}").apply() }
                idleTick++
            }
            m.addOnMapClickListener { p ->
                if (measuring) { measure.add(p); return@addOnMapClickListener true }
                // a famous building under the finger: it opens as the place
                val proj = m.projection; val tap = proj.toScreenLocation(p)
                val hit = Landmarks.all.minByOrNull { val s = proj.toScreenLocation(LatLng(it.lat, it.lon)); hypot((s.x - tap.x).toDouble(), (s.y - tap.y).toDouble()) }
                    ?.takeIf { val s = proj.toScreenLocation(LatLng(it.lat, it.lon)); hypot((s.x - tap.x).toDouble(), (s.y - tap.y).toDouble()) < 26 * dens && m.cameraPosition.zoom >= 13 }
                // an on-duty pharmacy's pin: it opens as the place (its route, its phone)
                val ph = if (showPharm) runCatching { m.queryRenderedFeatures(android.graphics.RectF(tap.x - 22 * dens, tap.y - 40 * dens, tap.x + 22 * dens, tap.y + 8 * dens), Pharmacy.LAYER) }.getOrNull()
                    ?.firstOrNull()?.getNumberProperty("i")?.toInt()?.let { pharms.getOrNull(it) } else null
                val qk = if (quakes) runCatching { m.queryRenderedFeatures(android.graphics.RectF(tap.x - 16 * dens, tap.y - 16 * dens, tap.x + 16 * dens, tap.y + 16 * dens), MapQuake.LAYER) }.getOrNull()
                    ?.firstOrNull()?.getNumberProperty("i")?.toInt()?.let { MapQuake.last.getOrNull(it) } else null
                if (route != null) RouteAlts.hit(m, tap.x, tap.y, dens)?.let { route = it; if (navigating) { stepIdx = 0; spoken = 0 }; return@addOnMapClickListener true }
                // a search's place pin: it opens as the place
                if (results.isNotEmpty()) ResultPins.at(m, tap.x, tap.y, 18 * dens)?.let { results.getOrNull(it) }?.let { r ->
                    place = r; route = null; follow = false; results.clear(); MapRecents.add(ctx, r); return@addOnMapClickListener true }
                val ovHit = MapOverlays.KINDS.filter { ovOn[it] == true }.firstNotNullOfOrNull { k ->
                    runCatching { m.queryRenderedFeatures(android.graphics.RectF(tap.x - 18 * dens, tap.y - 18 * dens, tap.x + 18 * dens, tap.y + 18 * dens), MapOverlays.layer(k)) }.getOrNull()
                        ?.firstOrNull()?.getNumberProperty("i")?.toInt()?.let { MapOverlays.last[k]?.getOrNull(it) }
                }
                if (ovHit != null) {
                    place = Place(ovHit.name, "", ovHit.lat, ovHit.lon); route = null; follow = false
                    true
                } else if (qk != null) {
                    place = Place(tr("Earthquake ", "Deprem ") + "M" + "%.1f".format(Locale.US, qk.mag), listOf(qk.where, MapQuake.ago(qk.at), tr("depth ", "derinlik ") + "%.0f km".format(Locale.US, qk.depth)).filter { it.isNotBlank() }.joinToString(" · "), qk.lat, qk.lon)
                    route = null; follow = false
                    true
                } else if (ph != null) {
                    place = Place(ph.name, listOf(ph.address, ph.district, ph.phone).filter { it.isNotBlank() }.joinToString(" · "), ph.lat, ph.lon); route = null; follow = false
                    true
                } else if (hit != null && navigating) { hold.peek = Place(tr(hit.en, hit.trName), "", hit.lat, hit.lon); true
                } else if (hit != null) {
                    // the sight itself opens; a museum or a café drawn right there keeps the finger
                    place = (if (m.cameraPosition.zoom >= 14) MapLayers.placeAt(m, tap.x, tap.y, 10 * dens) else null) ?: Place(tr(hit.en, hit.trName), "", hit.lat, hit.lon); route = null; follow = false; stopHold.at = null
                    true
                } else {
                    results.clear()
                    // a shop, a café, a stop... under the finger: it opens as the chosen place (its route, keeping it)
                    // a rail station: it opens as a place with the lines that stop there (three, then how many more)
                    val st = if (rail && m.cameraPosition.zoom >= 11) runCatching { IstRail.stationAt(m, tap.x, tap.y, 14 * dens) }.getOrNull() else null
                    // any stop: its card with what is coming and the lines (a station right under the finger keeps the tap from a bus stop beside it)
                    val pole = if (stopHold.on && !navigating && !measuring && picking == null) runCatching { MapStops.at(m, p, tap.x, tap.y, 20 * dens) }.getOrNull() else null
                    if (pole != null && (st == null || pole.first.kind == "ferry" || proj.toScreenLocation(LatLng(st.lat, st.lon)).let { hypot((it.x - tap.x).toDouble(), (it.y - tap.y).toDouble()) } > pole.second)) {
                        railLine = null; place = null; route = null; follow = false; stopHold.at = pole.first; return@addOnMapClickListener true }
                    val hitPlace = if (st != null) Place(st.name, st.lines.take(3).joinToString(" · ") { IstRail.lineText(it.kind, it.ref) } +
                        (if (st.lines.size > 3) " +${st.lines.size - 3}" else ""), st.lat, st.lon)
                        else (if (m.cameraPosition.zoom >= 14) MapLayers.placeAt(m, tap.x, tap.y, 16 * dens) else null) ?: MapLayers.areaAt(m, tap.x, tap.y, 10 * dens)
                    val line = if (hitPlace == null && rail && m.cameraPosition.zoom >= 9) runCatching { IstRail.lineAt(m, tap.x, tap.y, 14 * dens) }.getOrNull() else null
                    railLine = line
                    // the map's own sign of a stop
                    if (hitPlace != null && st == null && !navigating && picking == null && hitPlace.detail in setOf("bus stop", "bus station", "tram stop")) {
                        place = null; route = null; follow = false; stopHold.at = MapStops.near(hitPlace.name, hitPlace.lat, hitPlace.lon, if (hitPlace.detail == "tram stop") "tram" else "bus"); return@addOnMapClickListener true }
                    if (line != null && !navigating) { place = null; route = null; follow = false; stopHold.at = null; true }
                    // a place's, a neighbourhood's or a town's name: its card; the way there only when it is held or asked for
                    else if (hitPlace != null) { place = hitPlace; route = null; follow = false; true }
                    // under way a building without a name tells its address
                    else if (navigating && m.cameraPosition.zoom >= 15) { scope.launch { MapNav.reverse(p.latitude, p.longitude)?.let { if (navigating) hold.peek = it } }; true } else false
                }
            }
            m.addOnMapLongClickListener { p ->
                // a stop, a station or a name held: how to go there
                val at = m.projection.toScreenLocation(p); val z = m.cameraPosition.zoom
                val held = if (navigating || measuring || picking != null) null else (if (stopHold.on) runCatching { MapStops.at(m, p, at.x, at.y, 22 * dens) }.getOrNull()?.first?.let { Place(it.name, "", it.lat, it.lon) } else null)
                    ?: (if (rail && z >= 11) runCatching { IstRail.stationAt(m, at.x, at.y, 16 * dens) }.getOrNull()?.let { Place(it.name, "", it.lat, it.lon) } else null)
                    ?: (if (z >= 14) MapLayers.placeAt(m, at.x, at.y, 16 * dens) else null) ?: MapLayers.areaAt(m, at.x, at.y, 12 * dens)
                if (held != null) { railLine = null; stopHold.at = null; route = null; follow = false; place = held; askFor = held; return@addOnMapLongClickListener true }
                scope.launch {
                    place = MapNav.reverse(p.latitude, p.longitude) ?: Place(tr("Dropped pin", "İşaretlenen yer"), "", p.latitude, p.longitude)
                    route = null
                }
                true
            }
            map = m
        }
    }

    // style: reloaded when the source or a look switch changes, then Pulse's layers go on top
    LaunchedEffect(map, sourceId, threeD, amoled, night, cityLayer, facades, traffic, weather, rail, terrain, greens, keysApplied, pure) {
        val m = map ?: return@LaunchedEffect
        // a keyed source (Google, Mapbox, Yandex) gets ready first; when it cannot be used now the free street map stands in
        val want = MapSources.byId(ctx, sourceId)
        val src = if (MapSources.prepare(ctx, want)) want else { saveMsg = tr(want.en, want.trName) + tr(" could not be opened: ", " açılamadı: ") +
            (MapSources.googleWhy.takeIf { want.needs == "google" && it.isNotBlank() } ?: if (want.needs != null && MapKeys.get(ctx, want.needs).isBlank()) tr("it needs a key", "anahtar gerekiyor") else tr("no connection or the key was refused", "bağlantı yok ya da anahtar kabul edilmedi")); MapSources.all.first() }
        m.setStyle(Style.Builder().fromUri(MapSources.styleUri(ctx, src, black))) { s ->
            MapSources.decorate(s, threeD && !bare, black, night, facades)
            if (sourceId != "story" && sourceId != "game" && !MapSources.byId(ctx, sourceId).satellite) runCatching { MapThemes.greens(s, greens && !bare, night || black || sourceId == "dark" || sourceId == "mb_dark") }
            // AMOLED on: a dark map is painted pure black (it read as grey with only its background black)
            runCatching { MapThemes.apply(s, if (black && sourceId != "story" && sourceId != "game" && !MapSources.byId(ctx, sourceId).satellite) "amoled" else sourceId) }
            if (terrain && !bare && !MapSources.byId(ctx, sourceId).satellite && sourceId != "story") runCatching { MapThemes.relief(s, black || night || sourceId == "dark" || sourceId == "mb_dark") }
            scope.launch { MapSources.traffic(ctx, s, traffic, night || black || sourceId == "dark" || sourceId == "mb_dark") }
            scope.launch { MapSources.weather(s, weather) }
            MapProps.install(s, night)
            Map3d.load(ctx); MapRoofs.install(s); MapCustom3d.install(s); MapMarks.install(s)
            MapLife.install(s); Boats.install(s); MiniTrains.install(s)
            MapLayers.install(s, ctx, night || black || sourceId == "dark")
            MapLayers.districts(s, night || black || sourceId == "dark" || sourceId == "mb_dark")
            MapLayers.city(s, cityLayer, night || black || sourceId == "dark")
            // İstanbul's rail network under the route and the pins (kept a month on the phone)
            IstRail.init(ctx); IstRail.install(s, night || black || sourceId == "dark")
            if (rail) scope.launch {
                // the lines that came with the app at once; until the whole network has come, ask again a few times
                runCatching { IstRail.first(); IstRail.show(s, true) }
                for (k in 0 until 4) {
                    runCatching { IstRail.load() }; runCatching { IstRail.show(s, true) }
                    if (IstRail.full()) break
                    kotlinx.coroutines.delay(95_000)
                }
            } else IstRail.show(s, false)
            s.addSource(GeoJsonSource("pulse-route", EMPTY))
            s.addSource(GeoJsonSource("pulse-me", EMPTY))
            s.addSource(GeoJsonSource("pulse-pin", EMPTY))
            val accent = String.format("#%06X", 0xFFFFFF and T.accent.toArgb())
            s.addLayer(LineLayer("pulse-route-casing", "pulse-route").withProperties(PropertyFactory.lineColor("#0B3D91"),
                PropertyFactory.lineWidth(10f), PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)))
            s.addLayer(LineLayer("pulse-route-line", "pulse-route").withProperties(
                PropertyFactory.lineColor(Expression.switchCase(Expression.has("c"), Expression.toColor(Expression.get("c")), Expression.toColor(Expression.literal(accent)))),
                PropertyFactory.lineWidth(6f), PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)))
            RouteAlts.install(s)
            // the slow and standing stretches of a car route (live traffic from the person's map service)
            s.addSource(GeoJsonSource("pulse-jam", EMPTY))
            s.addLayer(LineLayer("pulse-jam-line", "pulse-jam").withProperties(
                PropertyFactory.lineColor(Expression.match(Expression.get("l"), Expression.color(android.graphics.Color.parseColor("#F59E0B")),
                    Expression.stop(2, Expression.color(android.graphics.Color.parseColor("#E5484D"))), Expression.stop(3, Expression.color(android.graphics.Color.parseColor("#8B1A1A"))))),
                PropertyFactory.lineWidth(6f), PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)))
            // transit: the walks as a dotted line, the stops where the bus is taken and left with the line's number above them
            s.addSource(GeoJsonSource("pulse-walk", EMPTY)); s.addSource(GeoJsonSource("pulse-stops", EMPTY))
            s.addLayer(LineLayer("pulse-walk-line", "pulse-walk").withProperties(PropertyFactory.lineColor(accent), PropertyFactory.lineWidth(5f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineDasharray(arrayOf(0.1f, 1.8f))))
            s.addLayer(CircleLayer("pulse-stops-dot", "pulse-stops").withProperties(PropertyFactory.circleColor("#FFFFFF"), PropertyFactory.circleRadius(Expression.switchCase(Expression.has("s"), Expression.literal(4f), Expression.literal(7f))),
                PropertyFactory.circleStrokeColor("#0B3D91"), PropertyFactory.circleStrokeWidth(3f)))
            s.addLayer(org.maplibre.android.style.layers.SymbolLayer("pulse-stops-label", "pulse-stops").withProperties(
                PropertyFactory.textField(Expression.get("t")), PropertyFactory.textFont(arrayOf("Noto Sans Bold")), PropertyFactory.textSize(13f), PropertyFactory.textColor("#FFFFFF"),
                PropertyFactory.textHaloColor("#0B3D91"), PropertyFactory.textHaloWidth(2.5f), PropertyFactory.textOffset(arrayOf(0f, -1.6f)), PropertyFactory.textAllowOverlap(false)))
            TransitMap.install(s)
            Pharmacy.install(s, dens, night || black || sourceId == "dark")
            NavExtras.install(s, dens)
            s.addLayer(CircleLayer("pulse-pin", "pulse-pin").withProperties(PropertyFactory.circleColor("#E5484D"),
                PropertyFactory.circleRadius(8f), PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(3f)))
            MeMarker.install(s, dens, meModel)
            style = s
        }
    }
    // street lamps, trees and roofs, close up in 3D; built again only when the view really moved, never while it moves
    // the weather where the map looks (a city or closer): read again when the map has moved far or ten minutes went by
    LaunchedEffect(idleTick, skyFx) {
        if (!skyFx) { skyNow = null; return@LaunchedEffect }
        val m = map ?: return@LaunchedEffect
        val c = m.cameraPosition
        val t = c.target ?: return@LaunchedEffect
        skyNow = if (c.zoom < 9.5) null else MapSky.at(t.latitude, t.longitude)
    }
    // the pools of light go out the moment the city's lights are switched off, not at the next rebuild
    LaunchedEffect(style, night) { (style?.getLayer("pulse-lamp-light") as? org.maplibre.android.style.layers.CircleLayer)?.setProperties(org.maplibre.android.style.layers.PropertyFactory.circleOpacity(if (night) 0.68f else 0f)) }
    // the buildings, trees, lamps and parked cars. This looks at the camera by itself and is not begun anew when the map comes to rest: a map that goes along with
    // the person moves again and again, each time the work was thrown away half done, and the city never stood there
    var cityRev by remember { mutableIntStateOf(0) }
    LaunchedEffect(style, threeD, m3Rev, pure, sourceId) {
        val s = style ?: return@LaunchedEffect; val m = map ?: return@LaunchedEffect
        if (!threeD || bare) { MapProps.clear(s); MapRoofs.clear(s); MapCustom3d.clear(s); MapMarks.clear(s); MapLife.clear(s); built[2] = -1.0; return@LaunchedEffect }
        var later = 0L; val look = doubleArrayOf(999.0, 0.0, -1.0)
        while (true) {
            // the map rests a moment before the buildings and the street things are read (the read is long in dense towns and made a moving finger stutter)
            delay(220); MapSeen.wait()
            if (moving[0] && !follow && !navigating && !inPip) continue
            val cam = m.cameraPosition
            val looked = cam.target?.let { a -> kotlin.math.hypot((a.latitude - look[0]) * 110540.0, (a.longitude - look[1]) * 111320.0 * kotlin.math.cos(Math.toRadians(a.latitude))) > 25.0 || kotlin.math.abs(cam.zoom - look[2]) > .05 } == true
            if (looked) cam.target?.let { a -> look[0] = a.latitude; look[1] = a.longitude; look[2] = cam.zoom }
            // the famous buildings show from farther out than the rest of the city, and need no map data of their own
            if (looked && cam.zoom >= MapMarks.FROM) cam.target?.let { at -> runCatching { MapMarks.update(s, at, night || black) }; kotlin.coroutines.coroutineContext.ensureActive() }
            // zoomed out the city only goes out of sight: back in, the very same one stands there at once
            // on the way in its data is fetched already
            if (cam.zoom < MapCustom3d.FROM) { if (looked && cam.zoom >= 13.2) cam.target?.let { MapCustom3d.ahead(ctx, it) }; continue }
            val bounds = m.projection.visibleRegion.latLngBounds
            val t = cam.target
            // zooming never builds anew, and neither does a short move: only a view that went on some way (metres on the ground)
            val gone = if (t == null) 0.0 else kotlin.math.hypot((t.latitude - built[0]) * 110540.0, (t.longitude - built[1]) * 111320.0 * kotlin.math.cos(Math.toRadians(t.latitude)))
            val far = built[2] < 0 || builtOn[0] !== s || gone > (if (navigating || inPip) 420.0 else if (cam.zoom >= 16.3) 230.0 else 420.0)
            // squares that did not come are asked for again after a while, not at every look
            if (far && (gone > 230.0 || builtOn[0] !== s || System.currentTimeMillis() >= later)) {
                val mid = t ?: bounds.center
                // where nothing of the city stands yet the map's own plain houses do, from the first moment
                if (builtOn[0] !== s || gone > 1300.0) runCatching { MapSources.boxes(s, true) }
                suspend fun build(city: CityTiles.City) {
                    // a fixed square round the middle, whatever the zoom
                    val la = (if (navigating || inPip) 260 else 420) / 110540.0; val lo = la / kotlin.math.cos(Math.toRadians(mid.latitude))
                    val area = org.maplibre.android.geometry.LatLngBounds.from(mid.latitude + la, mid.longitude + lo, mid.latitude - la, mid.longitude - lo)
                    val wide = org.maplibre.android.geometry.LatLngBounds.from(mid.latitude + la * 3, mid.longitude + lo * 3, mid.latitude - la * 3, mid.longitude - lo * 3)
                    runCatching { MapRoofs.update(s, wide, night || black, city) }; kotlin.coroutines.coroutineContext.ensureActive()
                    runCatching { MapCustom3d.update(s, ctx, mid, night || black, city, night, navigating || inPip) }; kotlin.coroutines.coroutineContext.ensureActive()
                    runCatching { MapProps.update(s, area, night || black, city, night) }; kotlin.coroutines.coroutineContext.ensureActive()
                    runCatching { MiniTrains.streets(city, mid) }
                }
                val city = MapCustom3d.turn.withLock {
                // what is on the phone or comes at once is built at once; the squares still on their way follow
                var city = MapCustom3d.city(ctx, mid, 700L); kotlin.coroutines.coroutineContext.ensureActive()
                if (city == null || !city.whole) { if (city != null) build(city); val more = MapCustom3d.city(ctx, mid); kotlin.coroutines.coroutineContext.ensureActive(); if (more != null) { build(more); city = more } } else build(city)
                if (city == null) {
                    // no data of its own (no network, never been here): what the map itself has
                    runCatching { MapProps.update(s, bounds, night || black, night) }
                    runCatching { MapRoofs.update(s, bounds, night || black) }
                    MapCustom3d.clear(s); MapSources.boxes(s, true)
                }
                city }
                built[0] = mid.latitude; built[1] = mid.longitude; built[2] = if (city == null || !city.whole) -1.0 else cam.zoom; builtOn[0] = s
                later = if (city == null || !city.whole) System.currentTimeMillis() + 30_000L else 0L; cityRev++
            }
        }
    }
    LaunchedEffect(style, idleTick, cityRev, threeD, life, pure, sourceId, navigating) {
        val s = style ?: return@LaunchedEffect; val m = map ?: return@LaunchedEffect
        delay(160)
        if (moving[0] || !threeD || bare) return@LaunchedEffect
        val cam = m.cameraPosition; val bounds = m.projection.visibleRegion.latLngBounds
        // very close in every step of the life redraws the whole 3D scene at its heaviest: from 17.8 on it rests
        if (!life || navigating || cam.zoom < 15.5 || cam.zoom >= 17.8) { MapLife.clear(s); return@LaunchedEffect }
        runCatching { MapLife.seed(bounds, night || black) }
        // fish and birds move about 12 times a second (half as often close in), and stand still while the map is being moved
        val step = if (cam.zoom >= 16.8) 170L else 80L
        var last = System.nanoTime()
        while (true) {
            delay(step); MapSeen.wait()
            val now = System.nanoTime()
            if (!moving[0] && owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) runCatching { MapLife.tick(s, ((now - last) / 1e9).coerceAtMost(0.3)) }
            last = now
        }
    }
    HeritageAsk(map, idleTick, threeD && !bare && !navigating && !inPip) { built[2] = -1.0; m3Rev++ }
    // the ferries on their lines, from a little further off than the street life
    LaunchedEffect(style, idleTick, threeD, life, rail, pure, sourceId, navigating) {
        val s = style ?: return@LaunchedEffect; val m = map ?: return@LaunchedEffect
        val z = m.cameraPosition.zoom; val c = m.cameraPosition.target
        if (!threeD || bare || !life || navigating || z < 13.2 || c == null || !IstRail.inArea(c.latitude, c.longitude)) { runCatching { Boats.clear(s) }; return@LaunchedEffect }
        val on = m.projection.visibleRegion.latLngBounds
        while (true) {
            if (!moving[0] && owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) runCatching { Boats.tick(m, s, on, night || black, z > 15.3) }
            delay(if (z >= 17.3) 700 else if (z > 15.3) 220 else 450); MapSeen.wait()
        }
    }
    TrainsOnMap(map, style, idleTick, threeD && !bare && life && rail && !navigating, night || black, busLines) { moving[0] }
    RoadLanes.Effects(map, style, idleTick, !bare && sourceId != "story" && sourceId != "game" && !MapSources.byId(ctx, sourceId).satellite, night || black || sourceId == "dark" || sourceId == "mb_dark")
    // Maps opens with the phone's location on: switched on at once with root or Shizuku (it stayed off before and the dot never came)
    LaunchedEffect(hasLoc) {
        if (!hasLoc || android.os.Build.VERSION.SDK_INT < 28) return@LaunchedEffect
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        if (!lm.isLocationEnabled && locationOnWithPrivilege(ctx)) { sp.edit().putBoolean("loc_by_maps", true).apply(); locOn++ }
    }
    // Maps switched the phone's location on (root or Shizuku): closing Maps switches it off again
    DisposableEffect(Unit) {
        onDispose {
            val finishing = (ctx as? android.app.Activity)?.isFinishing != false
            if (finishing && sp.getBoolean("loc_by_maps", false)) {
                sp.edit().putBoolean("loc_by_maps", false).apply()
                Thread { runCatching { com.umutk.pulse.extras.blackout.Privilege.run("cmd location set-location-enabled false") } }.start()
            }
        }
    }
    // the first time Maps opens without the location permission, it asks (so it can open where the person is)
    LaunchedEffect(Unit) {
        if (!hasLoc && startAt == "me" && !sp.getBoolean("asked_loc", false)) {
            delay(700) // the map shows first, then the question
            sp.edit().putBoolean("asked_loc", true).apply()
            askLoc.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }
    // Pulse's layers follow the state
    LaunchedEffect(style, route) {
        val r = route; val st = style
        val rides = r?.legs?.filter { it.mode != "walk" }.orEmpty(); val walks = r?.legs?.filter { it.mode == "walk" }.orEmpty()
        // each ride in its line's own colour (a metro line red, a metrobüs dark red...), the car route's traffic over it
        fun line(c: List<DoubleArray>, col: String?) = org.json.JSONObject().put("type", "Feature")
            .put("properties", org.json.JSONObject().apply { if (col != null) put("c", col) })
            .put("geometry", org.json.JSONObject().put("type", "LineString").put("coordinates", org.json.JSONArray().apply { c.forEach { p -> put(org.json.JSONArray().put(p[0]).put(p[1])) } }))
        fun fc(fs: List<org.json.JSONObject>) = org.json.JSONObject().put("type", "FeatureCollection").put("features", org.json.JSONArray().apply { fs.forEach { put(it) } }).toString()
        (st?.srcOf("pulse-route") as? GeoJsonSource)?.setGeoJson(when {
            r == null -> EMPTY
            rides.isNotEmpty() -> fc(rides.map { l -> line(l.coords, legHex(l)) })
            else -> MapNav.lineJson(r.coords)
        })
        (st?.srcOf("pulse-jam") as? GeoJsonSource)?.setGeoJson(if (r == null || r.jams.isEmpty()) EMPTY else fc(r.jams.mapNotNull { j ->
            val a = j[0].coerceIn(0, r.coords.size - 1); val b = j[1].coerceIn(0, r.coords.size - 1)
            if (b <= a) null else line(r.coords.subList(a, b + 1), null).also { it.getJSONObject("properties").put("l", j[2]) }
        }))
        (st?.srcOf("pulse-walk") as? GeoJsonSource)?.setGeoJson(if (walks.isEmpty()) EMPTY else MapNav.multiLineJson(walks.map { it.coords }))
        (st?.srcOf("pulse-stops") as? GeoJsonSource)?.setGeoJson(if (rides.isEmpty()) EMPTY else org.json.JSONObject().put("type", "FeatureCollection").put("features", org.json.JSONArray().apply {
            rides.forEach { l ->
                l.coords.firstOrNull()?.let { c -> put(MapNav.pointJson(c[1], c[0], org.json.JSONObject().put("t", (when (l.mode) { "minibus" -> tr("Minibus ", "Minibüs "); "share_taxi" -> "Dolmuş "; "tram" -> tr("Tram ", "Tramvay "); "train" -> tr("Train ", "Tren "); "ferry" -> tr("Ferry ", "Vapur "); "subway", "light_rail", "monorail" -> "Metro "; "coach" -> ""; "car" -> tr("Taxi", "Taksi"); else -> tr("Bus ", "Otobüs ") }) + l.line))) }
                l.coords.lastOrNull()?.let { c -> put(MapNav.pointJson(c[1], c[0], org.json.JSONObject().put("t", l.to))) }
                // the stops on the way, smaller
                l.stopPts.drop(1).dropLast(1).forEach { (n, la, lo) -> put(MapNav.pointJson(la, lo, org.json.JSONObject().put("t", n).put("s", 1))) }
            }
        }).toString())
    }
    // the place card and the route sheet give way to the transit sheet (they sat on top of each other)
    LaunchedEffect(keysVer) { if (keysVer > 0) { delay(1500); keysApplied = keysVer } }
    // one sheet at a time over the map: the bus sheet closes the place card, a place (or a route) closes the bus sheet
    LaunchedEffect(showBus) { if (showBus) { place = null; route = null; stopHold.at = null } }
    LaunchedEffect(place) { if (place != null) { showBus = false; panel = null; stopHold.at = null } }
    LaunchedEffect(place) { listsOpen = false }
    // bus lines and their stops: the area in view, read when the map stops moving close up
    LaunchedEffect(style, busLines, idleTick, stopHold.on) {
        val st = style ?: return@LaunchedEffect; val m = map ?: return@LaunchedEffect
        val dark = night || black || sourceId == "dark" || sourceId == "mb_dark"
        if (!busLines) { MapBusLines.show(st, false, null, dark); return@LaunchedEffect }
        delay(500)
        val c = m.cameraPosition; val t = c.target ?: return@LaunchedEffect
        if (c.zoom < 13.5) return@LaunchedEffect
        val d = MapBusLines.load(t.latitude, t.longitude) ?: return@LaunchedEffect
        runCatching { if (st.isFullyLoaded) MapBusLines.show(st, true, if (stopHold.on) d.first to EMPTY else d, dark) }
    }
    // bike lanes, lifts and step-free entrances, assembly areas, road works: the area in view, when the map stops moving
    LaunchedEffect(style, ovOn.toMap(), idleTick, reportTick) {
        val st = style ?: return@LaunchedEffect; val m = map ?: return@LaunchedEffect
        val dark = night || black || sourceId == "dark" || sourceId == "mb_dark"
        delay(400)
        val c = m.cameraPosition; val t = c.target ?: return@LaunchedEffect
        for (k in MapOverlays.KINDS) {
            if (ovOn[k] != true) { MapOverlays.show(st, k, false, null, dark = dark); continue }
            val extra = if (k == "works") MyReports.asPoints(ctx) else emptyList()
            val d = if (c.zoom >= 12.5) MapOverlays.load(k, t.latitude, t.longitude) else null
            runCatching { if (st.isFullyLoaded) MapOverlays.show(st, k, true, d, extra, dark) }
        }
    }
    // a search's places as pins on the map, and the camera takes in the nearest of them
    LaunchedEffect(results.size, results.firstOrNull()) { resultsFrom = 0; runCatching { resultsList.scrollToItem(0) } }
    LaunchedEffect(resultsList) { snapshotFlow { resultsList.firstVisibleItemIndex }.collect { resultsFrom = it } }
    LaunchedEffect(style, results.size, results.firstOrNull(), resultsFrom) {
        val shown = results.toList().drop(resultsFrom).take(ResultPins.MAX)
        ResultPins.show(style, shown, T.accent.toArgb(), resultsFrom)
        if (shown.size > 1) ResultPins.fit(map, shown, (70 * dens).toInt())
        else shown.firstOrNull()?.let { p -> if (resultsFrom > 0) map?.animateCamera(CameraUpdateFactory.newLatLng(LatLng(p.lat, p.lon)), 600) }
    }
    // the measured line and its points
    LaunchedEffect(style, measure.size, measuring) {
        val st = style ?: return@LaunchedEffect
        runCatching {
            val pts = if (measuring) measure.toList() else emptyList()
            val fc = org.json.JSONObject().put("type", "FeatureCollection").put("features", org.json.JSONArray().apply {
                if (pts.size > 1) put(org.json.JSONObject().put("type", "Feature").put("properties", org.json.JSONObject()).put("geometry", org.json.JSONObject().put("type", "LineString")
                    .put("coordinates", org.json.JSONArray().apply { pts.forEach { put(org.json.JSONArray().put(it.longitude).put(it.latitude)) } })))
                pts.forEach { put(MapNav.pointJson(it.latitude, it.longitude)) }
            }).toString()
            (st.srcOf("pulse-measure") as? GeoJsonSource)?.setGeoJson(fc) ?: run {
                st.addSource(GeoJsonSource("pulse-measure", fc))
                st.addLayer(LineLayer("pulse-measure-line", "pulse-measure").withProperties(PropertyFactory.lineColor("#FFFFFF"), PropertyFactory.lineWidth(3f),
                    PropertyFactory.lineDasharray(arrayOf(2f, 1.5f))).apply { setFilter(org.maplibre.android.style.expressions.Expression.eq(org.maplibre.android.style.expressions.Expression.geometryType(), "LineString")) })
                st.addLayer(org.maplibre.android.style.layers.CircleLayer("pulse-measure-dot", "pulse-measure").withProperties(PropertyFactory.circleColor("#FFFFFF"), PropertyFactory.circleRadius(5f),
                    PropertyFactory.circleStrokeColor("#1565C0"), PropertyFactory.circleStrokeWidth(2f)).apply { setFilter(org.maplibre.android.style.expressions.Expression.eq(org.maplibre.android.style.expressions.Expression.geometryType(), "Point")) })
            }
        }
    }
    // earthquakes: drawn when switched on, read again every five minutes
    LaunchedEffect(style, quakes) {
        val st = style ?: return@LaunchedEffect
        if (!quakes) { MapQuake.show(st, false, emptyList()); return@LaunchedEffect }
        while (true) { MapSeen.wait(); val q = MapQuake.load(); runCatching { if (st.isFullyLoaded) MapQuake.show(st, true, q) }; delay(5 * 60_000L) }
    }
    LaunchedEffect(style, place) { (style?.srcOf("pulse-pin") as? GeoJsonSource)?.setGeoJson(place?.let { MapNav.pointJson(it.lat, it.lon).toString() } ?: EMPTY) }
    // the marker turns with the way the person moves (the last heading is kept while they stand)
    val meHeading = remember { floatArrayOf(0f) }
    // where the mark is drawn now (latitude, longitude, heading): between two fixes it glides, it does not hop once a second
    val meShown = remember { doubleArrayOf(Double.NaN, 0.0, 0.0) }
    Apart {
    LaunchedEffect(style, me) {
        val st = style ?: return@LaunchedEffect
        val fix = me
        if (fix == null) { runCatching { (st.srcOf("pulse-me") as? GeoJsonSource)?.setGeoJson(EMPTY) }; return@LaunchedEffect }
        if (fix.hasBearing() && (!fix.hasSpeed() || fix.speed > 0.7f)) meHeading[0] = fix.bearing
        fun draw(lat: Double, lon: Double, b: Double) {
            meShown[0] = lat; meShown[1] = lon; meShown[2] = b
            runCatching { (st.srcOf("pulse-me") as? GeoJsonSource)?.setGeoJson(MapNav.pointJson(lat, lon, org.json.JSONObject().put("b", b)).toString()) }
        }
        val lat0 = meShown[0]; val lon0 = meShown[1]; val b0 = meShown[2]
        val turn = ((meHeading[0] - b0 + 540.0) % 360.0) - 180.0
        // the first fix, or a jump across town: straight there
        if (lat0.isNaN() || MapNav.meters(lat0, lon0, fix.latitude, fix.longitude) > 300) { draw(fix.latitude, fix.longitude, meHeading[0].toDouble()); return@LaunchedEffect }
        val began = androidx.compose.runtime.withFrameMillis { it }
        var drawn = began
        while (true) {
            val now = androidx.compose.runtime.withFrameMillis { it }
            val k = ((now - began) / 1000.0).coerceAtMost(1.0)
            // thirty times a second is smooth enough and leaves the map its frames
            if (now - drawn < (if (navigating) 48 else 32) && k < 1.0) continue
            drawn = now
            draw(lat0 + (fix.latitude - lat0) * k, lon0 + (fix.longitude - lon0) * k, if (fix.hasSpeed() && fix.speed > 1.5f) (b0 + turn * k + 360.0) % 360.0 else meHeading[0].toDouble())
            if (k >= 1.0) break
        }
    }
    }

    // location updates
    @SuppressLint("MissingPermission")
    // the GPS runs while Maps is in front, or while a route is being followed
    val front = com.umutk.pulse.rememberInFront()
    // a route only drawn on the map (not followed) does not keep the GPS running once Maps is left
    val live = front || navigating
    Apart {
    HeadingWatch(live && me != null && style != null && !navigating) { h ->
        val at = me ?: return@HeadingWatch; if (at.provider != Tube.RAILS && !(at.hasSpeed() && at.speed > 1.5f && at.hasBearing())) { meHeading[0] = h; meShown[2] = h.toDouble()
            if (!meShown[0].isNaN()) runCatching { (style?.srcOf("pulse-me") as? GeoJsonSource)?.setGeoJson(MapNav.pointJson(meShown[0], meShown[1], org.json.JSONObject().put("b", h.toDouble())).toString()) } }
        if (facing && follow) map?.let { MapTurn.camera(it, meShown[0], meShown[1], h) }
    }
    }
    val heard = remember { longArrayOf(0L) }; var listen by remember { mutableIntStateOf(0) }; var seeking by remember { mutableStateOf(0L) }
    LaunchedEffect(seeking) { if (seeking != 0L) { delay(12_000L); seeking = 0L } }
    DisposableEffect(hasLoc, locOn, live, listen) {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val l = object : LocationListener {
            override fun onLocationChanged(loc: Location) { if (loc.accuracy < 150f) heard[0] = android.os.SystemClock.elapsedRealtime(); if (FixJudge.better(loc, me)) me = loc }
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }
        val stop = android.os.CancellationSignal()
        if (hasLoc && live) {
            // each provider on its own: with only the approximate permission GPS refuses, and that used to stop the others too.
            // A provider that is off now is asked as well: it delivers once the location is switched on (from the quick settings).
            fixProviders(lm).forEach { p ->
                runCatching { lm.getLastKnownLocation(p)?.let { if (FixJudge.better(it, me)) me = it } }
                runCatching { lm.requestLocationUpdates(p, 1000L, 0f, l, Looper.getMainLooper()) }
                // a fix now, not at the provider's next turn
                if (android.os.Build.VERSION.SDK_INT >= 30) runCatching { lm.getCurrentLocation(p, stop, ctx.mainExecutor) { got -> if (got != null && FixJudge.better(got, me)) me = got } }
            }
        }
        onDispose { runCatching { stop.cancel() }; runCatching { lm.removeUpdates(l) } }
    }
    // the permission may have been given in the phone's settings meanwhile
    LaunchedEffect(live) { if (live && !hasLoc && ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) hasLoc = true }
    // until there is a real fix; a rough one is shown meanwhile, and never put in place of a better one
    val located by remember { androidx.compose.runtime.derivedStateOf { me != null && me?.provider != "town" } }; val vague by remember { androidx.compose.runtime.derivedStateOf { me?.rough == true } }
    KeepFinding(hasLoc && live && (!located || vague), locOn, { me?.rough == false }, { locOn++ }) { if (FixJudge.stands(it, me)) me = it }
    KeepLive(hasLoc && live && located && !vague, { heard[0] }, { listen++ }) { if (FixJudge.better(it, me)) me = it }
    TubeWatch(hasLoc && live, me, route) { if (FixJudge.better(it, me)) me = it }
    Apart {
    LaunchedEffect(me) { me?.let { keepFix(ctx, it) } }
    }
    // a way planned from about here is planned again from right here
    var wasVague by remember { mutableStateOf(false) }
    // where one was when the way was asked for: it is planned from there. The dot moves on every second, and a way planned anew for each hundred metres never came
    val from0 = remember { AskedFrom() }
    LaunchedEffect(vague) { if (vague) wasVague = true else if (wasVague && me != null) { wasVague = false; val a = from0.at; if (askFor != null && !navigating && startPlace == null && a != null && MapNav.meters(a.first, a.second, me!!.latitude, me!!.longitude) > 250) hold.place?.let { again -> replan = again } } }

    fun routeTo(p: Place) {
        val sp0 = startPlace
        // the town the connection is in is no place to start from: it can be a wrong one altogether
        val from = me?.takeUnless { it.provider == "town" } ?: lastFix(ctx)?.takeIf { android.os.SystemClock.elapsedRealtimeNanos() - it.elapsedRealtimeNanos < 900_000_000_000L }
        // not known yet where the phone is: the sheet waits with its busy sign, and the route comes with the first fix
        if (sp0 == null && from == null) { askFor = p; busy = true; if (!hasLoc) askLoc.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) else saveMsg = tr("Finding your location", "Konumun bulunuyor"); return }
        val waiting = busy && from0.place === p; busy = true
        // a chosen time that has gone by is now
        if (leaveAt?.let { it.timeInMillis < System.currentTimeMillis() - 60_000L } == true) leaveAt = null
        val mine = ++routeAsk[0]
        val via = stops.toList()
        scope.launch {
            val heading = if (sp0 == null && from != null && from.hasBearing() && from.hasSpeed() && from.speed > 2f) from.bearing else null
            val a = if (sp0 != null) sp0.lat to sp0.lon else from0.of(p, from!!.latitude to from.longitude, if (navigating) 0.0 else if (waiting) 1500.0 else 120.0)
            // a way whose time the sheet already shows is drawn at once; while driving it is always planned anew
            val r = RouteWays.route(Trip(a, via, p, leaveAt.takeIf { !navigating }, avoidTolls), profile, heading, fresh = navigating)
            // another way was chosen meanwhile, or the sheet was shut or shows another place
            if (mine != routeAsk[0]) return@launch
            busy = false
            if (!navigating && place !== p) return@launch
            // no way found underway, or without a connection only one on foot: the way one is on stays
            if (navigating && route != null && (r == null || profile == "transit" && r.legs.none { it.mode != "walk" } && !RouteKeep.online(ctx))) return@launch
            route = r; stepIdx = 0; spoken = 0; progress = 0
            if (r != null && profile == "car" && via.isEmpty()) RouteAlts.load(scope, a.first, a.second, p.lat, p.lon, heading, r) else RouteAlts.clear()
            if (r == null) saveMsg = tr("No route found", "Rota bulunamadı")
            else if (!navigating) map?.let { m ->
                if (MapDock.wide) { MapDock.fit(m, r.coords.map { LatLng(it[1], it[0]) }, 900); return@let }
                val b = LatLngBounds.Builder(); r.coords.forEach { b.include(LatLng(it[1], it[0])) }
                // the sheet covers the lower half: the route is fitted into the map above it
                val pad = (60 * dens).toInt(); val below = (ctx.resources.displayMetrics.heightPixels * 0.56f).toInt() + pad / 2
                runCatching { m.animateCamera(CameraUpdateFactory.newLatLngBounds(b.build(), pad, pad * 3 + (minOf(via.size, 3) * 44 * dens).toInt(), pad, below), 900) }
            }
        }
    }

    // how to go was asked: the route is planned at once (or as soon as the phone knows where it is)
    LaunchedEffect(askFor, !located) { askFor?.let { a -> if (place === a && route == null) routeTo(a) } }
    LaunchedEffect(replan) { replan?.let { replan = null; routeTo(it) } }
    // turned on its side with a way on the map: the way is taken in anew beside the column
    LaunchedEffect(wide) { if (wide && !navigating) { delay(350); val r = route; val m = map; if (r != null && m != null && !navigating) MapDock.fit(m, r.coords.map { LatLng(it[1], it[0]) }, 500) } }
    fun endRoute() { from0.place = null; routeAsk[0]++; busy = false; route = null; askFor = null; startPlace = null; stops.clear(); leaveAt = null; RouteAlts.clear() }

    // a driving route: lanes and exit numbers from OSRM, speed cameras from OpenStreetMap, in the background
    LaunchedEffect(route) {
        val r = route
        camWarned.clear()
        if (r == null || profile != "car") { cams = emptyList(); style?.let { NavExtras.show(it, emptyList()) }; return@LaunchedEffect }
        launch { NavExtras.addLanes(r); if (route === r) lanesTick++ }
        val c = NavExtras.cameras(r)
        if (route === r) { cams = c; style?.let { NavExtras.show(it, c) } }
    }
    LaunchedEffect(style) { style?.let { NavExtras.show(it, cams) } }
    LaunchedEffect(style, stops.toList(), hold.peek) { style?.let { NavStops.show(it, stops, hold.peek) } }
    LaunchedEffect(style, route, navigating, RouteAlts.choices) { RouteAlts.show(style, route, navigating) }

    // picking a start or a stop: the place opened next goes there, and the destination's route is planned again
    LaunchedEffect(place) {
        val p = place ?: return@LaunchedEffect
        if (picking == null && askFor !== p) { if (askFor != null && me == null) busy = false; askFor = null }
        val t = target ?: return@LaunchedEffect
        val k = picking ?: return@LaunchedEffect
        if (p === t) return@LaunchedEffect
        // the end itself was changed
        if (k == "end") { picking = null; target = null; askFor = p; routeTo(p); return@LaunchedEffect }
        val at = k.removePrefix("at:").toIntOrNull()
        if (k == "start") startPlace = p else if (at != null && at in stops.indices) stops[at] = p else stops += p
        picking = null; target = null; place = t; routeTo(t)
    }
    fun pick(kind: String, dest: Place) { askFor = dest; picking = kind; target = dest; place = null; route = null }
    // no location to be had (refused, or nothing after a good while): the start is picked by hand, a tap on Car or Transit never ends in nothing
    LaunchedEffect(askFor, denied, !located, startPlace == null) {
        val a = askFor ?: return@LaunchedEffect
        if (located || startPlace != null || picking != null) return@LaunchedEffect
        if (hasLoc || denied == 0) delay(if (hasLoc) 14_000 else 60_000)
        if (!located && startPlace == null && askFor === a && place === a) { busy = false; saveMsg = tr("Pick where to start", "Başlangıcı seç"); pick("start", a) }
    }
    // start, stops and end in a new order
    fun reroute(l: List<Place?>) {
        val o = RoutePoints.split(l, me?.takeUnless { it.provider == "town" }) ?: run { saveMsg = tr("Finding your location", "Konumun bulunuyor"); return }
        startPlace = o.first; stops.clear(); stops.addAll(o.second); askFor = o.third; route = null; place = o.third; routeTo(o.third)
    }
    fun cancelPick() { val t = target; picking = null; target = null; if (t != null) { place = t; routeTo(t) } }

    // a geo:, navigation or map link handed in by another app (Maps as the phone's map app): its place opens, a navigation link plans the route
    // a location shared from WhatsApp, Telegram and the like comes as text ("Konum: https://maps.google.com/?q=…"): its link, or its bare
    // coordinates, plans the route at once
    val shareIntent = remember { generateSequence(ctx) { (it as? android.content.ContextWrapper)?.baseContext }.firstNotNullOfOrNull { it as? android.app.Activity }?.intent }
    val sharedText = remember { shareIntent?.takeIf { it.action == android.content.Intent.ACTION_SEND }?.getStringExtra(android.content.Intent.EXTRA_TEXT) }
    val linkUri = remember { shareIntent?.data ?: sharedText?.let { MapLinks.fromText(it) } }
    var linkDone by rememberSaveable { mutableStateOf("") }   // the link already opened: turning the phone does not open it again, a new one does
    LaunchedEffect(map) {
        val m = map ?: return@LaunchedEffect
        if (linkUri == null || linkDone == linkUri.toString()) return@LaunchedEffect
        linkDone = linkUri.toString()
        val k = MapLinks.parse(MapLinks.expand(linkUri)) ?: run { saveMsg = tr("This link has no place", "Bu bağlantıda yer yok"); return@LaunchedEffect }
        k.profile?.let { profile = it }
        val go = k.navigate || sharedText != null
        var p: Place? = null
        if (k.lat != null && k.lon != null) {
            p = Place(k.label ?: tr("Shared place", "Paylaşılan yer"), "", k.lat, k.lon)
            if (k.label == null) MapNav.reverse(k.lat, k.lon)?.let { r -> p = Place(r.name, r.detail, k.lat, k.lon) }
        } else if (k.query != null) {
            query = k.query; busy = true
            val c = m.cameraPosition.target
            val l = MapProviders.search(k.query, me?.latitude ?: c?.latitude, me?.longitude ?: c?.longitude)
            busy = false
            if (l.isEmpty()) saveMsg = tr("Nothing found", "Bir şey bulunamadı")
            else if (go || l.size == 1) p = l.first() else { results.clear(); results.addAll(l) }
        }
        p?.let { t ->
            place = t; route = null; follow = false
            m.moveCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder().target(LatLng(t.lat, t.lon)).zoom(k.zoom ?: 16.0).tilt(if (threeD) 50.0 else 0.0).build()))
            if (go) routeTo(t)
        }
    }

    // following the person, and the navigation's turns, voice and re-routing
    LaunchedEffect(navigating) { navFree = false }
    // the hand that moved the map lets go: ten quiet seconds later the camera is back on the person (a bus line chosen on purpose stays)
    LaunchedEffect(navGest, navigating) { if (navigating && navFree && !showBus) { delay(10_000); if (!showBus) navFree = false } }
    // moving along a route the person's mark is the arrow (their own pick - a car, a bike - stays)
    LaunchedEffect(style, meModel, navigating) { MeMarker.choose(style, if (navigating && (meModel == "blob" || meModel == "dot")) "arrow" else meModel) }
    // a bus line picked from the top chips or the transit page while navigating: the map stays on that line, it does not jump back to the person
    LaunchedEffect(showBus) { if (showBus && navigating) navFree = true }
    // the small window: the person is brought into the free part under the card at once, and again when the window has its size
    var fitTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(inPip, map) {
        val m = map ?: return@LaunchedEffect
        m.uiSettings.isAttributionEnabled = !inPip
        if (inPip && me == null) lastFix(ctx)?.let { me = it }
        for (w in longArrayOf(250, 700, 1500)) { delay(w); fitTick++ }
    }
    // while a route is followed the map draws thirty pictures a second: as smooth to the eye at that pace, at half the work and heat
    LaunchedEffect(navigating) { runCatching { view.setMaximumFps(if (navigating) 30 else 120) }; built[2] = -1.0; if (style != null) idleTick++ }
    // ...and names only the well-known places: hundreds of shop names were laid out again at every movement of the camera
    LaunchedEffect(navigating, style) { style?.let { MapLayers.few(it, navigating) } }
    val slidOff = remember { booleanArrayOf(false) }
    LaunchedEffect(navigating, map, side) {
        // the column was swiped off or fetched back: the same spot glides to the new middle
        val glide = slidOff[0] != dock.away; slidOff[0] = dock.away; val to = CameraUpdateFactory.paddingTo(side.toDouble(), 0.0, 0.0, 0.0)
        if (!navigating) runCatching { if (glide) map?.easeCamera(to, 240) else map?.moveCamera(to) }
    }
    // something new to read, or a hand needed in the column: it comes back by itself
    Apart { LaunchedEffect(place, route != null, askFor != null, navigating, arrived, picking, searchFocused, showBus, showPharm, cardsOpen, stopHold.at) { dock.away = false } }
    Apart {
    LaunchedEffect(me, follow, navigating, inPip, navFree, fitTick, side) {
        val loc = me ?: return@LaunchedEffect
        val m = map ?: return@LaunchedEffect
        if ((follow && !(facing && !navigating)) || inPip || (navigating && !navFree)) {
            val cp = CameraPosition.Builder()
                .target(LatLng(loc.latitude, loc.longitude))
                // the small window shows the way ahead, not the doorstep; in a train the stations round one
                .zoom(if (navigating) { val ride = RideNow.riding(route, stepIdx, loc) >= 0; val speed = (((if (loc.hasSpeed()) loc.speed else 0f) - 8f) / 20f).coerceIn(0f, 1f); if (inPip) (if (ride) 12.8 else 15.0 - 1.0 * speed) else if (ride) 14.6 else 16.8 - 1.2 * speed } else if (inPip) 14.5 else if (m.cameraPosition.zoom < 14) 16.5 else m.cameraPosition.zoom)
                .tilt(if (inPip) 0.0 else if (navigating) 60.0 else m.cameraPosition.tilt)
                // the mark stands below the middle, with the way ahead in sight and clear of the turn card
                .padding(doubleArrayOf(side.toDouble(), if (inPip) view.height * .34 else if (navigating) view.height * .24 else 0.0, 0.0, 0.0))
                .bearing(if (navigating) route?.let { ahead(it, loc.latitude, loc.longitude, progress - 3) } ?: if (loc.hasBearing()) loc.bearing.toDouble() else m.cameraPosition.bearing else m.cameraPosition.bearing).build()
            // the first fix on a map still showing the whole country jumps straight to the person (it flew in from far away before)
            if (!navigating && m.cameraPosition.zoom < 10) m.moveCamera(CameraUpdateFactory.newCameraPosition(cp))
            else if (inPip) m.easeCamera(CameraUpdateFactory.newCameraPosition(cp), 300, false)
            // while driving the camera moves at one speed with the mark (no speeding up and braking at every fix)
            else if (navigating) m.easeCamera(CameraUpdateFactory.newCameraPosition(cp), 1000, false)
            else m.animateCamera(CameraUpdateFactory.newCameraPosition(cp), 800)
        }
        val r = route ?: return@LaunchedEffect
        if (!navigating) return@LaunchedEffect
        // the turn that comes next: where the person is along the route line, then the first turn ahead of that point
        // (a fix that jumps past a turn still moves on, unlike a circle around each turn)
        progress = MapNav.onWay(loc.latitude, loc.longitude, r.coords, maxOf(0, progress - 3))
        var next = r.steps.indexOfFirst { s -> s.idx > progress || (s.idx == progress && MapNav.meters(loc.latitude, loc.longitude, s.lat, s.lon) > 15) }
        if (next < 0) next = r.steps.size - 1
        if (next == 0 && r.steps.size > 1) next = 1
        if (next > stepIdx) { stepIdx = next; spoken = 0 }
        val st = r.steps.getOrNull(stepIdx) ?: return@LaunchedEffect
        val d = NavTop.left(r, stepIdx, loc); val ridden = r.legs.getOrNull(RideNow.riding(r, stepIdx, loc))
        val told = if (ridden != null) NavVoice.t("Get off at ${ridden.to}", "${ridden.to} durağında in") else st.voice
        if (st.type == "arrive" && d < 25) { NavBuzz.go(ctx, 3); say(st.text); arrived = true; navigating = false; route = null; return@LaunchedEffect }
        // a stop on the way is reached: it is done with, and a new way later on does not lead back to it
        stops.firstOrNull()?.let { s -> if (MapNav.meters(loc.latitude, loc.longitude, s.lat, s.lon) < 60) { stops.removeAt(0); NavBuzz.go(ctx, 3); say(s.name) } }
        val near = if (profile == "car" || profile == "transit") 300 else 120; val now0 = if (profile == "car") 80 else 30
        if (spoken < 1 && d < near && d > now0 + 20) { say(NavVoice.t("In ${MapNav.distText(d)}, ", "${MapNav.distText(d)} sonra ") + told.replaceFirstChar { it.lowercase() }); NavBuzz.go(ctx, 1); spoken = 1 }
        if (spoken < 2 && d <= now0) { say(told); NavBuzz.go(ctx, 2); spoken = 2 }
        // on a bus: each stop is named as it is reached, with the next one (the last one says to get off)
        if (profile == "transit") {
            val li = r.steps.getOrNull(stepIdx - 1)?.leg ?: -1
            val pts = r.legs.getOrNull(li)?.stopPts.orEmpty()
            val k = pts.indices.firstOrNull { MapNav.meters(loc.latitude, loc.longitude, pts[it].second, pts[it].third) < 70 && "$li:$it" !in stopsSaid }
            if (k != null && li >= 0) {
                for (j in 0..k) stopsSaid += "$li:$j"
                if (k < pts.size - 1) {
                    val nx = pts[k + 1].first
                    if (k + 1 == pts.size - 1) NavBuzz.go(ctx, 3)
                    say(if (k + 1 == pts.size - 1) NavVoice.t("Next stop $nx, get off there", "Sonraki durak $nx, orada in") else NavVoice.t("Next stop $nx", "Sonraki durak $nx"))
                }
            }
        }
        // a speed camera ahead within 400 m: said once
        cams.firstOrNull { it.idx > progress && it.idx !in camWarned }?.let { c ->
            val dc = MapNav.meters(loc.latitude, loc.longitude, c.lat, c.lon)
            if (dc < 400 && (spoken != 1 || d > near)) { camWarned += c.idx; say(NavExtras.warnText(dc, c.limit)) }
        }
        // off the route by more than 60 m: a new route from here (at most every 10 s)
        val now = System.currentTimeMillis()
        // in a train, often under the ground, the fixes stray far: no new way is looked for because of that
        val slack = 45 + minOf(loc.accuracy.toDouble(), 40.0) + (if (ridden != null) 400 else 0)
        if (now - lastReroute > 8_000 && MapNav.offRoute(loc.latitude, loc.longitude, r.coords, maxOf(0, progress - 5)) > slack) {
            lastReroute = now
            place?.let { p -> say(NavVoice.t("Rerouting", "Rota yeniden hesaplanıyor")); routeTo(p) }
        }
    }
    }

    // the buses of a route's bus rides, live on their own line (every 15 s), for as long as the route is shown or driven
    LaunchedEffect(route, style) {
        val st = style ?: return@LaunchedEffect
        route?.coords?.firstOrNull()?.let { CityBus.at(it[1], it[0]) }
        val ride = route?.legs?.filter { it.line.isNotBlank() }.orEmpty()
        if (ride.isEmpty()) { runCatching { TransitMap.clear(st) }; return@LaunchedEffect }
        runCatching { if (st.srcOf("pulse-tbus") == null) TransitMap.install(st) }
        while (true) {
            MapSeen.wait()
            val f = Fleet.ofRides(ctx, ride)
            runCatching { TransitMap.fleet(st, f) }
            delay(15_000L)
        }
    }

    // the navigation notification: the step now and the next one (the stop to get off at on a bus), gone when the navigation ends
    Apart {
        val meKey = me?.let { (it.latitude * 2000).toInt() * 31 + (it.longitude * 2000).toInt() }
        LaunchedEffect(navigating, stepIdx, route, meKey) {
            val r = route
            if (navigating && r != null) { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { MapNavNotif.lengths(r) }; MapNavNotif.show(ctx, r, stepIdx, place?.name.orEmpty(), me) } else MapNavNotif.cancel(ctx)
        }
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { MapNavNotif.cancel(ctx) } }
    // the way being followed is kept on the phone with the map along it: it goes on without a connection, and after Maps was closed under it
    Apart {
        LaunchedEffect(navigating, route) { val r = route; val p = place; if (navigating && r != null && p != null) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { RouteKeep.going(ctx, r, p) } }
        val lined = remember(navigating) { booleanArrayOf(false) }
        LaunchedEffect(navigating, route != null) { val r = route; val src = MapSources.byId(ctx, sourceId); if (navigating && r != null && !lined[0]) { delay(4000); lined[0] = true; runCatching { MapOffline.keepWay(ctx, MapSources.styleUri(ctx, src, amoled), r, ctx.resources.displayMetrics.density) } } }
        LaunchedEffect(Unit) { if (linkUri == null && route == null && !navigating) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { RouteKeep.left(ctx) }?.let { g -> if (route == null && place == null) { profile = g.r.profile; place = g.to; delay(60); route = g.r; stepIdx = 0; spoken = 2; progress = 0; navigating = true; follow = true } } }
        // slept past the stop: a new way from here
        val slept = remember { intArrayOf(RideAlarm.missed) }
        LaunchedEffect(RideAlarm.missed) { if (RideAlarm.missed != slept[0]) { slept[0] = RideAlarm.missed; lastReroute = System.currentTimeMillis(); if (navigating) place?.let { routeTo(it) } } }
        LaunchedEffect(RideAlarm.ring == null) { if (RideAlarm.ring == null) { if (android.os.Build.VERSION.SDK_INT >= 27) pipAct?.setShowWhenLocked(false) } else navFree = false }
    }
    // Pulse Watch: the turn being navigated to is kept for the watch; a navigation the watch asked for starts once its route is there
    Apart {
    WatchNavBridge(navigating, stepIdx, me, route, place) { r -> navigating = true; follow = true; stepIdx = 0; spoken = 0; r.steps.firstOrNull()?.let { say(it.text) } }
    }

    val searchFocus = androidx.compose.ui.platform.LocalFocusManager.current
    BackHandler {
        when {
            street != null -> street = null
            menu -> menu = false
            // an open search closes first: the box is left, its text and its list go
            searchFocused -> { searchFocus.clearFocus(true); searchFocused = false; query = ""; results.clear() }
            showBus -> showBus = false
            panel != null -> panel = null
            hold.peek != null -> hold.peek = null
            navigating -> { navigating = false; tts[0]?.stop() }
            place != null && (askFor === place || route != null) -> endRoute()
            place != null || route != null -> { place = null; route = null }
            results.isNotEmpty() -> results.clear()
            else -> back()
        }
    }

    val glass = if (amoled) Color.Black else if (T.dark) Color(0xE6000000) else Color(0xF2FFFFFF)
    val ink = if (T.dark || amoled) Color.White else Color(0xFF111111)
    val shape = RoundedCornerShape(if (T.material) 24.dp else T.radius.coerceAtLeast(6.dp))

    Box(Modifier.fillMaxSize().onSizeChanged { boxSize = it }.background(if (amoled) Color.Black else T.bg)) {
        AndroidView({ view }, Modifier.fillMaxSize())
        if (!inPip) Split { EarthGlobe(globe, false, me?.let { it.latitude to it.longitude }) { la, lo, z -> map?.moveCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder().target(LatLng(la, lo)).zoom(z).bearing(0.0).tilt(0.0).build())) } }
        if (inPip) Split { PipTurn(route, stepIdx, me, Modifier.align(Alignment.TopCenter)) } else Split {
        // walking: the block person, and a stick under the finger wherever it touches (under the buttons, so they still work)
        // its own method: MapsHub alone is over the JVM method size
        Split {
            if (walking) {
                BackHandler { walking = false }
                DisposableEffect(Unit) { onDispose { map?.let { m -> runCatching { m.animateCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder(m.cameraPosition).zoom(17.0).tilt(0.0).build()), 600) } } } }
                WalkMode(map, style, remember { me?.let { LatLng(it.latitude, it.longitude) } })
            }
        }
        if (skyFx && !navigating) MapSky.Overlay(skyNow, T.dark || amoled || night)

        // under the open ⋮ menu: a touch anywhere outside closes it, and does nothing else
        Split { if (menu) Box(Modifier.fillMaxSize().zIndex(4.9f).clickable(remember { MutableInteractionSource() }, null) { menu = false }) }

        // top: back, search and the results
        // its own method (MapsHub alone is over the JVM method size)
        Split {
        // above the controls on the right: the ⋮ menu opens over them, not under
        Column((if (!dock.on) Modifier.fillMaxWidth() else if (navigating) Modifier else Modifier.width(dock.whole)).zIndex(5f).then(if (navigating) Modifier else Modifier.dockSlide(dock)).onSizeChanged { if (!navigating) dock.top = it.height }.statusBarsPadding().padding(10.dp)) {
            if (arrived) Row(Modifier.fillMaxWidth().clip(shape).background(if (amoled) Color.Black else Color(0xFF1E6FE0)).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("location", Color.White, 22.dp)
                Text(tr("You have arrived", "Vardınız"), color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f).padding(start = 10.dp))
                Text(tr("OK", "Tamam"), color = Color.Black, fontSize = 15.sp, modifier = Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).background(Color.White).clickable { arrived = false }.padding(horizontal = 18.dp, vertical = 8.dp))
            }
            // by public transport: "on this one?" at the stop, then the ride itself
            val rideTall = remember { mutableIntStateOf(0) }
            Column(if (dock.on) (if (navigating) Modifier.dockSlide(dock) else Modifier).width(dock.width).onSizeChanged { rideTall.intValue = it.height } else Modifier) {
            TubeCard(route?.profile == "transit", ink, glass, shape) { listen++; locOn++ }
            RideWatch(route, navigating, me, ink, glass, shape) { route?.let { r -> navigating = true; follow = true; stepIdx = 0; spoken = 0; place?.let { MapTrips.add(ctx, it) } } }
            }
            if (navigating) {
                val turn: @Composable () -> Unit = {
                NavTop.Card(route, stepIdx, me, amoled, shape, lanesTick) { i -> stepIdx = i; spoken = 2 }
                NavStopsRow(stops, place, amoled, { i -> stops.add(0, stops.removeAt(i)); place?.let { routeTo(it) } }) { i -> stops.removeAt(i); place?.let { routeTo(it) } }
                }
                val road: @Composable () -> Unit = {
                key(lanesTick) {
                    val st = route?.steps?.getOrNull(stepIdx); val at = me
                    val dj = if (st != null && at != null) MapNav.meters(at.latitude, at.longitude, st.lat, st.lon) else Double.MAX_VALUE
                    // a motorway exit or a fork close ahead: the big junction view under the card with the lanes
                    if (route?.profile == "car" && Junction.wants(st) && dj < 800 && sp.getBoolean("junction_view", true)) Junction.View(st!!, dj, Modifier.padding(top = 6.dp))
                }
                val here = me
                val cam = if (here == null) null else cams.firstOrNull { it.idx > progress }
                if (here != null && cam != null) {
                    val dc = MapNav.meters(here.latitude, here.longitude, cam.lat, cam.lon)
                    if (dc < 1000) NavExtras.CamChip(dc, cam.limit, Modifier.padding(top = 6.dp))
                }
                // the road's speed limit and the car's own speed, as Google Maps shows them while driving
                if (route?.profile == "car" && here != null) {
                    var lim by remember { mutableIntStateOf(0) }
                    LaunchedEffect(here.latitude.times(500).toInt(), here.longitude.times(500).toInt()) { lim = SpeedLimit.at(here.latitude, here.longitude, if (here.hasBearing()) here.bearing else null) }
                    SpeedLimit.Sign(lim, if (here.hasSpeed()) (here.speed * 3.6f).toInt() else 0, Modifier.padding(top = 6.dp))
                }
                }
                // on its side: the turn in the column, the junction, the cameras and the speed beside it
                if (dock.on) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.dockSlide(dock).width(dock.width).onSizeChanged { dock.top = it.height + rideTall.intValue + (20 * dens).toInt() }) { turn() }
                    Column(Modifier.widthIn(max = 230.dp)) { road() }
                } else { turn(); road() }
            } else {
                val search: () -> Unit = search@{
                        val q = query.trim(); if (q.isEmpty()) return@search
                        // "eczane" when the pharmacies are shut (evenings, nights, Sundays): tonight's on-duty list instead of the closed ones
                        if (Pharmacy.isPharmacyWord(q) && !Pharmacy.normalHours()) {
                            showPharm = true; showBus = false; place = null; route = null; results.clear(); query = ""; searchFocused = false
                            return@search
                        }
                        busy = true
                        scope.launch {
                            val c = map?.cameraPosition?.target
                            val nLat = me?.latitude ?: c?.latitude; val nLon = me?.longitude ?: c?.longitude
                            // "Beyoğlu'na gideceğim", "Kadıköy'e otobüsle nasıl giderim": the place is found and its route planned at once
                            val address = TrAddress.parse(q) != null; val ask = if (address) null else MapAsk.parse(q)
                            if (ask != null) {
                                val hit = MapProviders.search(ask.place, nLat, nLon).firstOrNull()
                                    ?: MapProviders.search(q, nLat, nLon).firstOrNull()
                                busy = false
                                if (hit != null) {
                                    profile = ask.profile ?: profile
                                    place = hit; route = null; results.clear(); follow = false; searchFocused = false; query = ""
                                    MapRecents.add(ctx, hit); routeTo(hit)
                                    return@launch
                                }
                            }
                            // a kind of place ("kahve", "en yakın benzinlik", "market"): the nearest ones, nearest first; anything else: a normal search
                            val kind = if (address) null else MapNearby.kindFor(q)
                            val l = if (kind != null && nLat != null && nLon != null) MapNearby.find(kind, nLat, nLon).ifEmpty { MapProviders.search(q, nLat, nLon) } else MapProviders.search(q, nLat, nLon)
                            results.clear(); results.addAll(l); busy = false
                            if (l.isEmpty()) saveMsg = tr("Nothing found", "Bir şey bulunamadı")
                        }
                }
                // a spoken search: "en yakın eczane", "Kadıköy'e otobüsle nasıl giderim"
                val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
                    val said = res.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
                    if (!said.isNullOrBlank()) { query = said; search() }
                }
                val aim = place?.takeIf { picking == null && (askFor === it || route != null) }
                if (aim != null && dock.on && dock.down) {} else if (aim != null) RouteCard(startPlace, stops, aim, ink, glass, shape, { i -> pick(if (i == 0) "start" else if (i > stops.size) "end" else "at:${i - 1}", aim) }, { pick("stop", aim) }, dock.on) { reroute(it) }
                else Row(Modifier.fillMaxWidth().clip(shape).background(glass).padding(4.dp).onFocusChanged { searchFocused = it.hasFocus }, verticalAlignment = Alignment.CenterVertically) {
                    PField(query, { query = it }, tr("Search places", "Yer ara"), Modifier.weight(1f).writeWhile(picking), icon = "search", onDone = search)
                    Box(Modifier.size(40.dp).clickable {
                        runCatching { voice.launch(android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                            .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            .putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, tr("Where to?", "Nereye?"))) }
                            .onFailure { saveMsg = tr("No speech recognition on this phone", "Bu telefonda konuşma tanıma yok") }
                    }, contentAlignment = Alignment.Center) { PIcon("mic", ink, 20.dp) }
                    // ⋮: saved places, my places and offline areas (the layers panel), no back arrow (the back gesture leaves)
                    Box(Modifier.size(40.dp).clickable { menu = !menu }, contentAlignment = Alignment.Center) { PIcon("more", ink, 20.dp) }
                }
                // ⋮: lines and buses, tonight's pharmacies, walking in 3D, the map's settings
                if (menu) Column(Modifier
                    // it takes no room of its own (the line chips below the search stay where they are) and is drawn over them
                    .layout { m, c -> val pl = m.measure(c); layout(pl.width, 0) { pl.place(0, 0) } }.zIndex(10f)
                    .padding(top = 6.dp).align(Alignment.End).width(292.dp).clip(shape).background(Color(if (T.dark || amoled) 0xFF0B0B0C else 0xFFFFFFFF)).clickable(remember { MutableInteractionSource() }, null) {}.then(if (dock.on) Modifier.verticalScroll(rememberScrollState()) else Modifier).padding(vertical = 4.dp)) {
                    val park = sp.getString("park_at", "").orEmpty().split(',').mapNotNull { it.toDoubleOrNull() }.takeIf { it.size >= 2 }
                    fun parkHere() {
                        val at = me?.let { it.latitude to it.longitude } ?: map?.cameraPosition?.target?.let { it.latitude to it.longitude }
                        if (at != null) { sp.edit().putString("park_at", "${at.first},${at.second},${System.currentTimeMillis()}").apply(); saveMsg = tr("Parking spot kept", "Park yeri kaydedildi") }
                    }
                    // the kept parking spot has a row of its own: a tap goes there, the bell reminds, the bin forgets it
                    if (park != null) {
                        val t = java.text.SimpleDateFormat("HH:mm", Locale.getDefault()).format(java.util.Date(park.getOrNull(2)?.toLong() ?: 0L))
                        var due by remember { mutableStateOf(ParkReminder.at(ctx)) }
                        Row(Modifier.fillMaxWidth().clickable {
                            menu = false; place = Place(tr("Where I parked", "Park yerim"), tr("Kept at $t", "$t'de kaydedildi"), park[0], park[1]); route = null; follow = false
                            map?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(park[0], park[1]), 17.0), 700)
                        }.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            MapGlyph("parking", T.accent, 22.dp)
                            Text(t, color = ink, fontSize = 15.sp, modifier = Modifier.padding(start = 12.dp).weight(1f))
                            val dt = due
                            if (dt == null) listOf(1 to 55, 2 to 115).forEach { (h, m) ->
                                Row(Modifier.clip(shape).clickable { ParkReminder.set(ctx, m); due = ParkReminder.at(ctx); saveMsg = tr("I'll remind you 5 min before the time", "Süre dolmadan 5 dk önce hatırlatırım") }.padding(horizontal = 7.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                    MapGlyph("clock", ink, 16.dp); Text(tr("$h h", "$h sa"), color = ink, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp)) }
                            } else Row(Modifier.clip(shape).clickable { ParkReminder.cancel(ctx); due = null }.padding(horizontal = 7.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                MapGlyph("clock", T.accent, 16.dp); Text(java.text.SimpleDateFormat("HH:mm", Locale.getDefault()).format(java.util.Date(dt)), color = T.accent, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 4.dp)); PIcon("close", ink, 12.dp)
                            }
                            Box(Modifier.size(38.dp).clip(shape).clickable { sp.edit().remove("park_at").apply(); ParkReminder.cancel(ctx); menu = false }, contentAlignment = Alignment.Center) { PIcon("delete", ink, 18.dp) }
                        }
                    }
                    MenuTiles(ink, shape, listOfNotNull(
                        MenuTile(tr("Lines", "Hatlar"), showBus, { BusGlyph(size = 24.dp) }) { menu = false; showBus = !showBus },
                        MenuTile(tr("Pharmacies", "Eczaneler"), showPharm, { PharmGlyph(24.dp) }) { menu = false; showPharm = !showPharm; if (showPharm) { showBus = false; place = null; route = null } },
                        MenuTile(tr("Cards", "Kartlar"), cardsOpen, { MapGlyph("card", ink, 23.dp) }) { menu = false; cardsOpen = !cardsOpen; if (cardsOpen) { place = null; route = null } },
                        MenuTile(tr("Saved", "Kayıtlar"), false, { PIcon("star", Color(0xFFF2B705), 23.dp) }) { menu = false; panel = "layers"; reloadSaved() },
                        MenuTile(tr("Walk", "Yürü"), walking, { MapGlyph("walk", ink, 23.dp) }) { menu = false; walking = !walking; if (walking) { follow = false; place = null; route = null; if (!threeD) { threeD = true; save() } } },
                        if (park == null) MenuTile(tr("Parked", "Park"), false, { MapGlyph("parking", ink, 23.dp) }) { menu = false; parkHere() } else null,
                        MenuTile(tr("Report", "Bildir"), reporting, { MapGlyph("cone", ink, 23.dp) }) { menu = false; reporting = !reporting },
                        MenuTile(tr("Measure", "Ölç"), measuring, { MapGlyph("ruler", ink, 23.dp) }) { menu = false; measuring = !measuring; measure.clear(); if (measuring) { place = null; route = null } },
                        MenuTile(tr("Buttons", "Düğmeler"), false, { PIcon("settings", ink, 23.dp) }) { menu = false; btnDialog = true },
                    ))
                    // the navigation's voice: how loud, and its language
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon("volume", ink, 20.dp)
                        PSlider(navVol, { navVol = it; sp.edit().putFloat("nav_vol", it).apply() }, 0.05f..1f, modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            tts[0]?.speak(NavVoice.t("Next stop", "Sonraki durak"), TextToSpeech.QUEUE_FLUSH, volBundle(), "pulse-vol")
                        }
                        Box(Modifier.size(40.dp).clip(shape).clickable { menu = false; langOpen = true; voiceDialog = true }, contentAlignment = Alignment.Center) { Text(remember(voiceLang) { NavVoice.lang }.uppercase(), color = ink, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                // one row for a found place, a recent place or a starred place — tapping it opens the place
                @Composable fun PlaceRow(p: Place, iconKey: String, tint: Color, go: Boolean = false, onRemove: (() -> Unit)? = null) =
                    Row(Modifier.fillMaxWidth().clickable {
                        place = p; route = null; results.clear(); follow = false; searchFocused = false; query = ""
                        MapRecents.add(ctx, p)
                        // a recent or often place: straight to its route, as the arrow beside it says
                        if (go) { routeTo(p); return@clickable }
                        map?.animateCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder().target(LatLng(p.lat, p.lon)).zoom(16.0).tilt(if (threeD) 50.0 else 0.0).build()), 900)
                    }.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon(iconKey, tint, 20.dp)
                        Column(Modifier.padding(start = 10.dp).weight(1f)) {
                            Text(p.name, color = ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (p.detail.isNotBlank()) Text(p.detail, color = ink.copy(alpha = .6f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        // this one place off the list
                        if (onRemove != null) Box(Modifier.size(32.dp).clip(androidx.compose.foundation.shape.CircleShape).clickable { onRemove() }, contentAlignment = Alignment.Center) { PIcon("close", ink.copy(alpha = .6f), 16.dp) }
                    }
                // two places at a time (a long list such as "ayakkabı" covered the map and ran off under the keyboard); the rest scroll
                if (results.isNotEmpty()) LazyColumn(Modifier.padding(top = 6.dp).fillMaxWidth().clip(shape).background(glass).heightIn(max = 40.dp + with(LocalDensity.current) { 74.sp.toDp() }), state = resultsList) {
                    items(results.size) { i -> PlaceRow(results[i], "location", T.accent) }
                }
                // nothing typed and the box is focused: show recent places to tap straight away (the kept ones are on the map already)
                else if (searchFocused && query.isBlank()) {
                    var placesTick by remember { mutableStateOf(0) }
                    val recents = remember(searchFocused, placesTick) { MapRecents.all(ctx) }
                    if (recents.isNotEmpty())
                        Column(Modifier.padding(top = 6.dp).fillMaxWidth().clip(shape).background(glass).heightIn(max = 340.dp).verticalScroll(rememberScrollState())) {
                            if (recents.isNotEmpty()) {
                                Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(tr("Recent", "Son bakılanlar"), color = ink.copy(alpha = .55f), fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    Box(Modifier.clip(shape).clickable { MapRecents.clear(ctx); placesTick++ }.padding(horizontal = 8.dp, vertical = 2.dp)) {
                                        Text(tr("Clear", "Temizle"), color = T.accent, fontSize = 12.sp)
                                    }
                                }
                                recents.forEach { p -> PlaceRow(p, "navigation", ink.copy(alpha = .7f), go = true, onRemove = { MapRecents.remove(ctx, p); placesTick++ }) }
                            }
                        }
                }
                // home and work, once they are set: one tap and the route is there (the food, coffee... shortcuts are gone: typing
                // "kahve" or "en yakın market" finds the nearest ones and puts them on the map as pins)
                val hw = remember(place, searchFocused) { listOf("home" to tr("Home", "Ev"), "work" to tr("Work", "İş")).mapNotNull { (id, n) -> MapHomeWork.get(ctx, id)?.let { Triple(id, n, it) } } }
                if (hw.isNotEmpty() && results.isEmpty() && place == null && route == null && !navigating && !searchFocused && !menu)
                    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        hw.forEach { (id, n, at) ->
                            Row(Modifier.clip(RoundedCornerShape(50)).background(glass).clickable { place = at; routeTo(at) }
                                .padding(horizontal = 11.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                MapGlyph(id, T.accent, 16.dp)
                                Text(n, color = ink, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                // the starred bus and metrobüs lines, right under the search box: one tap opens the line with its buses live
                // (beside a sheet in the column they would only take its room)
                if (results.isEmpty() && !searchFocused && !(dock.on && (place != null || route != null || stopHold.at != null))) {
                    // only the city the map is over: Istanbul's lines are not shown over Adana
                    val favCity = rememberFavCity(map) { idleTick }
                    var tf by remember(showBus, favCity) { mutableStateOf(if (favCity == null) emptyList() else TransitFavs.of(ctx, favCity)) }
    val favW = remember { androidx.compose.runtime.mutableStateMapOf<String, Int>() }
    var dragFav by remember { mutableStateOf<String?>(null) }
    var favDx by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val favDens = androidx.compose.ui.platform.LocalDensity.current.density
                    if (tf.isNotEmpty()) Row(Modifier.padding(top = 6.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        tf.forEach { f -> androidx.compose.runtime.key(f.src + "|" + f.key) {
                            val k = f.src + "|" + f.key
                            val drag = dragFav == k
                            val extra = ExtraLines.colour(f)
                            val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
                            Box(Modifier.onSizeChanged { favW[k] = it.width }.zIndex(if (drag) 1f else 0f)
                                .graphicsLayer { translationX = if (drag) favDx else 0f; scaleX = if (drag) 1.1f else 1f; scaleY = if (drag) 1.1f else 1f }
                                .clip(shape).background(glass)
                                .then(if (extra != null) Modifier.border(2.dp, Color(android.graphics.Color.parseColor(extra)), shape) else Modifier)
                                .pointerInput(k) {
                                    // held and let go where it was: the line is also drawn (or taken off) beside the open one
                                    var moved = 0f
                                    // held and dragged sideways: the line moves along the row; the order is kept
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { dragFav = k; favDx = 0f; moved = 0f; haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress) },
                                        onDrag = { ch, d ->
                                            ch.consume(); favDx += d.x; moved += kotlin.math.abs(d.x)
                                            val i = tf.indexOfFirst { it.src + "|" + it.key == k }
                                            val nb = (if (favDx > 0) tf.getOrNull(i + 1) else tf.getOrNull(i - 1)) ?: return@detectDragGesturesAfterLongPress
                                            val w = (favW[nb.src + "|" + nb.key] ?: 0).toFloat()
                                            if (w > 0 && kotlin.math.abs(favDx) > w * .6f) {
                                                val l = tf.toMutableList(); val j = if (favDx > 0) i + 1 else i - 1
                                                l[i] = l[j].also { l[j] = l[i] }; tf = l
                                                favDx -= if (favDx > 0) w + 6 * favDens else -(w + 6 * favDens)
                                            }
                                        },
                                        onDragEnd = { dragFav = null; favDx = 0f; if (moved < 12 * favDens) ExtraLines.toggle(f) else TransitFavs.reorder(ctx, tf) },
                                        onDragCancel = { dragFav = null; favDx = 0f; TransitFavs.reorder(ctx, tf) })
                                }
                                .clickable { if (dragFav != k) { TransitFavs.pending = f; showBus = false; scope.launch { delay(50); showBus = true } } }
                                .padding(horizontal = 6.dp, vertical = 5.dp)) { LineBadge(f.short, f.kind, color = extra.orEmpty(), tekirdag = f.src == "t") }
                        } }
                    }
                }
            }
            Column(if (dock.on) Modifier.width(dock.width) else Modifier) { picking?.let { k -> PickBar(k, ink, glass, shape, mine = { startPlace = null; cancelPick() }, cancel = { cancelPick() }) } }
            if (saveMsg.isNotBlank()) {
                LaunchedEffect(saveMsg) { delay(2500); saveMsg = "" }
                Text(saveMsg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp).clip(shape).background(Color(0xCC000000)).padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }
        }

        ExtraLines.Effects(style) { map?.cameraPosition?.target?.let { it.latitude to it.longitude } }

        // right: layers, 3D, north, my location
        Row(Modifier.align(Alignment.CenterEnd).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            @Composable fun Fab(key: String?, label: String?, on: Boolean = false, click: () -> Unit) =
                // black like the rest of the map's controls; a switch that is on shows in the accent colour
                Box(Modifier.size(46.dp).clip(shape).background(glass).then(if (on) Modifier.border(1.5.dp, T.accent, shape) else Modifier).clickable { click() }, contentAlignment = Alignment.Center) {
                    if (key != null) PIcon(key, if (on) T.accent else ink, 22.dp) else Text(label ?: "", color = if (on) T.accent else ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            // the tools (layers, rail, 3D, street view, measuring) sit behind one small button, so the map stays clear; they open upwards
            @Composable fun Mini(on: Boolean, click: () -> Unit, mark: @Composable () -> Unit) =
                Box(Modifier.size(40.dp).clip(shape).background(glass).then(if (on) Modifier.border(1.5.dp, T.accent, shape) else Modifier).clickable { click() },
                    contentAlignment = Alignment.Center) { mark() }
            val kit: @Composable () -> Unit = {
                if ("layers" !in hiddenBtns) Mini(false, { tools = false; panel = "layers"; reloadSaved() }) { PIcon("layers", ink, 20.dp) }
                if ("rail" !in hiddenBtns) Mini(rail, { rail = !rail; save() }) { MapGlyph("rail", if (rail) T.accent else ink, 20.dp) }
                if ("3d" !in hiddenBtns && !(pure && sourceId == "amoled")) Mini(threeD, { threeD = !threeD; save() }) { MapGlyph("cube", if (threeD) T.accent else ink, 20.dp) }
                // a building's own inside, a doll's-house plan over the map, chosen by the place or the middle of the screen
                if ("interior" !in hiddenBtns) Mini(interiorAt != null, {
                    val t = place?.let { it.lat to it.lon } ?: map?.cameraPosition?.target?.let { it.latitude to it.longitude }
                    tools = false
                    if (interiorAt != null) interiorAt = null else if (t != null) interiorAt = t
                }) { PIcon("home", if (interiorAt != null) T.accent else ink, 20.dp) }
            }
            // on its side the screen has no height for them over the strip: they stand beside it
            if (tools && dock.on) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { kit() }
            Column(verticalArrangement = Arrangement.spacedBy(if (dock.on) 7.dp else 10.dp), horizontalAlignment = Alignment.End) {
            if (tools && !dock.on) kit()
            // the tools, the street and the lines in one slim strip (not clipped: the little person is dragged out of it)
            Column(Modifier.background(glass, shape), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(46.dp).clip(shape).background(if (tools) T.accent else Color.Transparent).clickable { tools = !tools }, contentAlignment = Alignment.Center) {
                if (tools) PIcon("close", com.umutk.pulse.onAccent(T.accent), 18.dp) else MapGlyph("stack", ink, 20.dp)
            }
            // the little person: picked up and dropped on a street it opens the street there
            if ("street" !in hiddenBtns) MapStreet.Person(Color.Transparent, shape, ink, map, drop = { street = it })
            // the lines and buses: their own button again, as before
            if ("bus" !in hiddenBtns) Box(Modifier.size(46.dp).clip(shape).then(if (showBus) Modifier.border(1.5.dp, T.accent, shape) else Modifier)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { showBus = !showBus; tools = false }, onLongPress = {
                        tools = false
                        val c = map?.cameraPosition?.target; val all = TransitFavs.all(ctx)
                        val favs = if (c == null) all else TransitFavs.of(ctx, TransitCities.group(c.latitude, c.longitude))
                        if (favs.isEmpty()) saveMsg = tr("No favourite lines here", "Burada favori hat yok")
                        else {
                            val allOn = favs.all { ExtraLines.colour(it) != null }
                            favs.forEach { f -> if ((ExtraLines.colour(f) != null) == allOn) ExtraLines.toggle(f) }
                        }
                    })
                }, contentAlignment = Alignment.Center) { BusGlyph(size = 24.dp) }
            // the small window, asked for by hand
            val small = pipAct
            if (route != null && android.os.Build.VERSION.SDK_INT >= 26 && small is com.umutk.pulse.MapsActivity) Box(Modifier.size(46.dp).clip(shape).clickable {
                tools = false; follow = true; navFree = false
                val done = runCatching { small.enterPictureInPictureMode(android.app.PictureInPictureParams.Builder().setAspectRatio(android.util.Rational(3, 4)).build()) }.getOrDefault(false)
                // refused: the phone has the small window switched off for this app, its page is opened
                if (!done) runCatching { small.startActivity(android.content.Intent("android.settings.PICTURE_IN_PICTURE_SETTINGS", android.net.Uri.parse("package:" + small.packageName))) }
            }, contentAlignment = Alignment.Center) { PIcon("open", ink, 22.dp) }
            }
            // north up: only while the map is turned
            if (bearing != 0f && !(follow && facing)) Fab("compass", null, true) { facing = false; map?.let { m -> m.animateCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder(m.cameraPosition).bearing(0.0).build()), 500) } }
            Seeking(seeking != 0L && me?.rough != false) { Fab(if (follow && facing) "compass" else "myLocation", null, follow) {
                // like the map apps one knows: first to the person and along with them, then turned the way they look, then north up again
                if (hasLoc && follow && me?.rough == false && !navigating) { askNow(ctx, fixProviders(ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager)) { me = it }; facing = !facing; if (!facing) map?.let { m -> m.animateCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder(m.cameraPosition).bearing(0.0).tilt(0.0).build()), 500) } }
                else if (!hasLoc) askLoc.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                else {
                    follow = true; navFree = false
                    // pressed again while the place is only about right: every way of finding it starts anew, the one by the networks round it is offered again
                    if (me?.rough != false) { listen++; seeking = android.os.SystemClock.elapsedRealtime(); Tube.ask(ctx) }
                    val at = me ?: lastFix(ctx) ?: savedFix(ctx)
                    if (at == null) {
                        saveMsg = tr("Looking for your location", "Konumun aranıyor")
                        // still nothing: say what the phone answers, so the cause can be seen
                        scope.launch { delay(8000); if (me?.rough != false) saveMsg = locationState(ctx) }
                    } else {
                        if (me == null) me = at
                        map?.let { m -> runCatching { m.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(at.latitude, at.longitude), maxOf(m.cameraPosition.zoom, 16.5)), 700) } }
                    }
                    // pressing it asks the phone where it is now, and the map goes there when the answer comes
                    askNow(ctx, fixProviders(ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager)) { got ->
                        me = got
                        if (follow) map?.let { m -> runCatching { m.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(got.latitude, got.longitude), maxOf(m.cameraPosition.zoom, 16.5)), 500) } }
                    }
                    listen++
                    locOn++
                    // location switched off on the phone: with root it is turned on here, otherwise the phone's location page opens
                    val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                    if (android.os.Build.VERSION.SDK_INT >= 28 && !lm.isLocationEnabled) scope.launch {
                        val on = locationOnWithPrivilege(ctx)
                        if (on) locOn++
                        else runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                }
            } }
            }
        }

        // measuring: the total length, undo and close
        if (measuring) Row(Modifier.align(Alignment.BottomCenter).padding(start = dock.taken).navigationBarsPadding().padding(bottom = 24.dp).clip(RoundedCornerShape(50)).background(glass).padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            var total = 0.0; for (i in 1 until measure.size) total += MapNav.meters(measure[i - 1].latitude, measure[i - 1].longitude, measure[i].latitude, measure[i].longitude)
            MapGlyph("ruler", ink, 20.dp)
            Text(if (measure.size < 2) tr("Tap to add points", "Nokta eklemek için dokun") else MapNav.distText(total), color = ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp))
            if (measure.isNotEmpty()) Box(Modifier.size(40.dp).clip(RoundedCornerShape(50)).clickable { measure.removeAt(measure.size - 1) }, contentAlignment = Alignment.Center) { PIcon("undo", ink, 20.dp) }
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(50)).clickable { measuring = false; measure.clear() }, contentAlignment = Alignment.Center) { PIcon("close", ink, 18.dp) }
        }
        if (m3Studio) Map3dStudio(onChange = { m3Rev++; built[2] = -1.0 }, onClose = { m3Studio = false })
        if (ships) { val cam = remember { map?.cameraPosition }; ShipsMap(cam?.target?.latitude ?: 41.0, cam?.target?.longitude ?: 29.0, (cam?.zoom ?: 9.0).toInt()) { ships = false } }
        if (btnDialog) androidx.compose.ui.window.Dialog({ btnDialog = false }) {
            Column(Modifier.clip(RoundedCornerShape(20.dp)).background(Color(if (T.dark || amoled) 0xFF111113 else 0xFFFFFFFF)).padding(vertical = 8.dp)) {
                listOf(
                    Triple("layers", tr("Layers", "Katmanlar"), "layers"), Triple("rail", tr("Rail", "Raylı sistem"), "rail"), Triple("3d", "3D", "cube"),
                    Triple("street", tr("Street view", "Sokak görünümü"), "street"), Triple("interior", tr("Inside a building", "Bina içi"), "home"), Triple("bus", tr("Lines and buses", "Hatlar ve otobüsler"), "bus"),
                ).forEach { (k, name, ic) ->
                    Row(Modifier.fillMaxWidth().clickable {
                        hiddenBtns = if (k in hiddenBtns) hiddenBtns - k else hiddenBtns + k
                        ctx.getSharedPreferences("maps", 0).edit().putString("hidden_btns", hiddenBtns.joinToString(",")).apply()
                    }.padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) { when (ic) { "layers", "home" -> PIcon(ic, ink, 20.dp); "bus" -> BusGlyph(size = 20.dp); else -> MapGlyph(ic, ink, 20.dp) } }
                        Text(name, color = ink, fontSize = 15.sp, modifier = Modifier.padding(start = 12.dp).weight(1f))
                        PSwitch(k !in hiddenBtns, { on ->
                            hiddenBtns = if (on) hiddenBtns - k else hiddenBtns + k
                            ctx.getSharedPreferences("maps", 0).edit().putString("hidden_btns", hiddenBtns.joinToString(",")).apply()
                        })
                    }
                }
                FareRows(ink)
            }
        }

        // bottom: the chosen place and its route, or the navigation's remaining distance
        // its own method (MapsHub alone is over the JVM method size)
        Split {
        Column(Modifier.align(if (dock.on) Alignment.BottomStart else Alignment.BottomCenter).dockFoot(dock).dockSlide(dock).navigationBarsPadding().padding(start = 10.dp, end = 10.dp, bottom = 10.dp, top = if (dock.on) 0.dp else 10.dp)) {
            // (a route of the way chosen before is not shown while the new one is being planned)
            val p = place; val r = route?.takeIf { navigating || !busy || it.profile == profile }
            if (navigating && r != null) {
                val screenH = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
                val look = hold.peek
                if (look != null) Box(Modifier.weight(1f, false)) { NavPeek(look, me, stops, p, r, r.seconds * (if (r.coords.size > 1) (1.0 - progress.toDouble() / (r.coords.size - 1)).coerceIn(0.0, 1.0) else 1.0), profile, avoidTolls, ink, glass, shape, T.accent, { street = look.lat to look.lon }, { hold.peek = null }) {
                    stops.add(0, look); hold.peek = null; navFree = false; place?.let { routeTo(it) } } }
                else NavStepsLeft(r, RideNow.riding(r, stepIdx, me).let { if (it >= 0) RideNow.step(r, it, stepIdx) else stepIdx }, ink, glass, shape, screenH)
                Row(Modifier.fillMaxWidth().clip(shape).background(glass).padding(horizontal = 14.dp, vertical = if (dock.on) 7.dp else 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(MapNav.timeText(r.seconds), color = ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        Text(MapNav.distText(r.meters), color = ink.copy(alpha = .65f), fontSize = 13.sp)
                    }
                    // share the trip: where the person is now and when they get there, sent with any app
                    Box(Modifier.size(44.dp).clip(shape).clickable {
                        val left = if (r.coords.size > 1) (1.0 - progress.toDouble() / (r.coords.size - 1)).coerceIn(0.0, 1.0) else 1.0
                        val eta = java.text.SimpleDateFormat("HH:mm", Locale.getDefault()).format(java.util.Date(System.currentTimeMillis() + (r.seconds * left * 1000).toLong()))
                        val to = r.steps.lastOrNull()?.let { "%.6f,%.6f".format(Locale.US, it.lat, it.lon) }
                        val now = me?.let { "%.6f,%.6f".format(Locale.US, it.latitude, it.longitude) }
                        val dest = target?.name ?: place?.name ?: ""
                        val text = tr("On my way" + (if (dest.isNotBlank()) " to $dest" else "") + ", arriving about $eta.", (if (dest.isNotBlank()) "$dest yolundayım" else "Yoldayım") + ", tahmini varış $eta.") +
                            (now?.let { "\n" + tr("I'm here now: ", "Şu an buradayım: ") + "https://www.google.com/maps/search/?api=1&query=$it" } ?: "") +
                            (to?.let { "\n" + tr("Going to: ", "Gittiğim yer: ") + "https://www.google.com/maps/search/?api=1&query=$it" } ?: "")
                        runCatching { ctx.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, text), null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }, contentAlignment = Alignment.Center) { PIcon("share", ink, 22.dp) }
                    Box(Modifier.size(44.dp).clip(shape).pointerInput(Unit) {
                        detectTapGestures(onTap = { voiceDialog = true })
                    }, contentAlignment = Alignment.Center) {
                        PIcon("volume", ink.copy(alpha = if (muted) .45f else 1f), 22.dp)
                        if (muted) androidx.compose.foundation.Canvas(Modifier.size(24.dp)) {
                            drawLine(ink, androidx.compose.ui.geometry.Offset(size.width * .12f, size.height * .12f), androidx.compose.ui.geometry.Offset(size.width * .88f, size.height * .88f), 2.4f * density)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    PButton(tr("End", "Bitir"), danger = true) { navigating = false; tts[0]?.stop() }
                }
            } else if (p != null && !(searchFocused && androidx.compose.foundation.layout.WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0)) {
                // (while the search box has the keyboard the place card steps aside: it was squeezed under the keyboard)
                // a sheet over the bottom of the map: at most about a third of the screen (the map stays in view above it), the rest
                // scrolls inside it; the handle (a tap or a drag up) opens it taller
                val screenH = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
                // three heights: a peek, half the screen and almost all of it; the bar's drag (or a tap) moves between them
                var tall by remember(p) { PlaceLayout.load(ctx); mutableStateOf(PlaceLayout.height) }
                // how to go there: the sheet holds that alone (the ways, the plan), the place's own texts and buttons step aside
                val going = askFor === p || route != null
                LaunchedEffect(going, p) { dock.down = false }
                LaunchedEffect(going, profile, p) { if (going) tall = 1 }   // the map with the way stays in view above the plan
                var options by remember(p) { mutableStateOf(false) }
                // the sheet follows the finger on its bar and rests at one of the three heights; a transit plan keeps exactly that height, whatever its lists hold
                var pull by remember(p) { mutableStateOf(0f) }
                val steady = going && profile == "transit"
                // a way by public transport never covers more than 45 % of the screen: the map with the way is what is looked at, its steps scroll inside
                val part: (Int) -> Float = { t -> if (steady) (if (t == 0) .25f else .45f) else when (t) { 0 -> if (going) .3f else .47f; 1 -> if (going) .45f else .66f; else -> if (going) .92f else .86f } }
                val most = if (steady) 1 else 2
                val sheetH = (screenH * part(tall)).dp - with(LocalDensity.current) { pull.toDp() }
                val sheetNow by androidx.compose.animation.core.animateDpAsState(sheetH.coerceIn(120.dp, (screenH * (if (steady) .45f else if (going) .92f else .9f)).dp), if (pull != 0f) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(220), label = "sheet")
                val start: () -> Unit = {
                    navigating = true; follow = true; stepIdx = 0; spoken = 0; place?.let { MapTrips.add(ctx, it) }
                    r?.steps?.firstOrNull()?.let { say(it.text) }
                }
                // on its side: the sheet fills the column, and a pull on any part of it that does not scroll lowers it to its foot
                val lower = if (!dock.on) Modifier else Modifier.pointerInput(p, steady, dock) {
                    var dy = 0f
                    detectVerticalDragGestures(onDragStart = { dy = 0f }, onDragCancel = { pull = 0f }, onDragEnd = { pull = 0f; if (dy < -12 * dens) dock.down = false else if (dy > 24 * dens) dock.down = true }) { c, d -> c.consume(); dy += d; pull = dy }
                }
                Column(Modifier.fillMaxWidth().then(if (dock.on) (if (dock.down) Modifier else Modifier.fillMaxHeight()).graphicsLayer { translationY = pull.coerceAtLeast(0f) } else if (dock.down) Modifier else if (steady) Modifier.height(sheetNow) else Modifier.heightIn(max = sheetNow)).clip(shape).background(glass.copy(alpha = 1f)).then(lower).padding(horizontal = 14.dp).padding(bottom = if (dock.on) 9.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(if (dock.on) 6.dp else 10.dp)) {
                    Box(if (dock.on) Modifier.fillMaxWidth().height(18.dp).clickable { dock.down = !dock.down } else Modifier.fillMaxWidth().height(22.dp).clickable { if (dock.down) dock.down = false else tall = (tall + 1) % (most + 1) }.pointerInput(p, steady) {
                        var dy = 0f
                        detectVerticalDragGestures(onDragStart = { dy = 0f }, onDragCancel = { pull = 0f }, onDragEnd = {
                            pull = 0f
                            // pulled right down only the name is left, so the place is seen on the map; the cross on it closes it
                            if (dock.down) { if (dy < -20) dock.down = false } else if (dy < -30) tall = minOf(most, tall + if (dy < -220) 2 else 1) else if (dy > 30) { if (tall == 0 || dy > 420 * dens) { tall = 0; dock.down = true } else tall = maxOf(0, tall - if (dy > 220) 2 else 1) }
                        }) { c, d -> c.consume(); dy += d; pull = dy }
                    }, contentAlignment = Alignment.Center) {
                        Box(Modifier.size(width = 36.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(ink.copy(alpha = .35f)))
                    }
                    if (dock.down) {
                        DockSlim(p.name, if (r != null) "${MapNav.timeText(r.seconds)} · ${MapNav.distText(r.meters)}" else "", ink, if (!going) tr("Route", "Rota") else if (r != null) tr("Start", "Başlat") else null,
                            go = { if (going) start() else askFor = p }) { if (going) endRoute() else { place = null; route = null; startPlace = null; stops.clear() } }
                        return@Column
                    }
                    // the name has the whole width: beside the buttons only its first letters were left to read
                    val tLat = startPlace?.lat ?: me?.latitude ?: p.lat; val tLon = startPlace?.lon ?: me?.longitude ?: p.lon
                    var zone by remember { mutableStateOf(TripZone.at(tLat, tLon)) }
                    if (steady) LaunchedEffect((tLat * 4).toInt(), (tLon * 4).toInt()) { zone = TripZone.learn(tLat, tLon) }
                    val ways: @Composable () -> Unit = {
                        val set = (if (profile == "car") listOf(avoidTolls, avoidFerry, avoidHwy).count { it } else 0)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(p.name, color = ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (r != null) Text("${MapNav.timeText(r.seconds)} · ${MapNav.distText(r.meters)}", color = ink.copy(alpha = .8f), fontSize = 14.sp, maxLines = 1, softWrap = false)
                                    if (steady) LeaveChip(leaveAt, zone, ink) { leaveAt = it; askFor = p; route = null; routeTo(p) }
                                }
                            }
                            if (r != null) Box(Modifier.size(40.dp).clickable {
                                val seen = if (dock.on) 1f else 1f - part(tall); val start = startPlace?.name ?: tr("My location", "Konumum"); val on = stops.toList()
                                val link = "https://www.google.com/maps/dir/?api=1&destination=" + "%.6f,%.6f".format(Locale.US, p.lat, p.lon)
fun go(b: android.graphics.Bitmap?) { MapShareUi.ask = MapShareUi.Ask(b, if (tall == 2 && !dock.on) .42f else seen, r, start, on, p, p.name + "\n" + link, MapSources.byId(ctx, sourceId).attribution.ifBlank { "© OpenStreetMap" }) }
                                val m = map; if (m == null) go(null) else runCatching { m.snapshot { shot -> go(shot) } }.onFailure { go(null) }
                            }, contentAlignment = Alignment.Center) { PIcon("share", ink, 20.dp); MapShareUi.Host() }
                            // when it leaves, what is kept off
                            if (profile != "transit") Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(if (options) ink.copy(alpha = .1f) else Color.Transparent).clickable { options = !options }, contentAlignment = Alignment.Center) {
                                PIcon("stopwatch", if (set > 0) T.accent else ink, 20.dp) }
                            Box(Modifier.size(40.dp).clickable { endRoute() }, contentAlignment = Alignment.Center) { PIcon("close", ink, 18.dp) }
                        }
                        RouteWaysRow((startPlace?.let { it.lat to it.lon } ?: from0.at?.takeIf { from0.place === p } ?: me?.let { it.latitude to it.longitude })?.let { Trip(it, stops.toList(), p, leaveAt, avoidTolls) }, profile, r, busy, stops.size, leaveAt, ink,
                            avoidTolls, avoidFerry, avoidHwy) { id -> askFor = p; if (id != profile) route = null; profile = id; sp.edit().putString("profile_v2", id).apply(); routeTo(p) }
                    }
                    val choices: @Composable () -> Unit = {
                    RouteOptions(profile, ink, avoidTolls, avoidFerry, avoidHwy,
                        tolls = { avoidTolls = it; RouteAvoid.tolls = it; sp.edit().putBoolean("avoid_tolls", it).apply(); routeTo(p) },
                        ferries = { avoidFerry = it; RouteAvoid.ferries = it; sp.edit().putBoolean("avoid_ferries", it).apply(); routeTo(p) },
                        motorways = { avoidHwy = it; RouteAvoid.highways = it; sp.edit().putBoolean("avoid_highways", it).apply(); routeTo(p) },
                        again = { routeTo(p) })
                    }
                        val full = with(LocalDensity.current) { screenH.dp.toPx() }; val tallNow by androidx.compose.runtime.rememberUpdatedState(tall)
                        val finger = remember(p, full, dock) { SheetScroll({ if (dock.on) 0f else (full * (.45f - part(tallNow)) + pull).coerceAtLeast(0f) }, { pull }, { pull += it }) {
                            if (dock.on) { if (pull > 24 * dens) dock.down = true; pull = 0f; return@SheetScroll }
                            val far = 110 * dens; tall = if (pull < -12 * dens) minOf(1, tall + 1) else if (pull > 12 * dens) maxOf(0, tall - if (pull > far) 2 else 1) else tall; pull = 0f } }
                    if (steady) {
                        // public transport: everything in one scrolling sheet, which the finger also pulls up and down
                        TripSheet(r, busy, leaveAt, zone, ink, finger, again = { routeTo(p) }, pick = { route = it; map?.let { m -> if (MapDock.wide) { MapDock.fit(m, it.coords.map { c -> LatLng(c[1], c[0]) }, 700); return@let }; val b = LatLngBounds.Builder(); it.coords.forEach { c -> b.include(LatLng(c[1], c[0])) }; val pad = (50 * dens).toInt(); val below = (full * .45f).toInt() + pad / 2; runCatching { m.animateCamera(CameraUpdateFactory.newLatLngBounds(b.build(), pad, pad * 3 + (minOf(stops.size, 3) * 44 * dens).toInt(), pad, below), 700) } } },
                            options = null, other = { RouteHeights.Card(it, ink, T.accent); RouteSteps(it, ink) }, head = ways)
                    } else {
                    // on its side: the head scrolls away with the rest, or only two lines would be left to read under it
                    val roll = remember(p, going) { androidx.compose.foundation.ScrollState(0) }
                    Column(Modifier.weight(1f, fill = dock.on).then(if (dock.on) Modifier.nestedScroll(finger).verticalScroll(roll) else Modifier), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (going) ways() else {
                    // the name with share, keep and close beside it; the stars under it; the address waits further down
                    Row(verticalAlignment = Alignment.Top) {
                        Text(p.name, color = ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(top = 5.dp))
                        // a Marmaray station: the day's trains
                        MarmarayTimes.Clock(p, ink)
                        // share the place: its name and a link any phone opens
                        Box(Modifier.size(36.dp).clickable {
                            val link = "https://www.google.com/maps/search/?api=1&query=" + "%.6f,%.6f".format(Locale.US, p.lat, p.lon)
                            runCatching { ctx.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
                                .putExtra(android.content.Intent.EXTRA_TEXT, p.name + "\n" + link), null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        }, contentAlignment = Alignment.Center) { PIcon("share", ink, 20.dp) }
                        // keep the place (a gold dot on the map, listed under Map > Saved places)
                        // a tap opens the lists (starred, favourites, want to go) under the name
                        Box(Modifier.size(36.dp).clickable { listsOpen = !listsOpen }, contentAlignment = Alignment.Center) { PIcon("star", if (keptVer >= 0 && MapBookmarks.has(ctx, p)) Color(0xFFF2B705) else ink, 20.dp) }
                        Box(Modifier.size(36.dp).clickable { place = null; route = null; startPlace = null; stops.clear() }, contentAlignment = Alignment.Center) { PIcon("close", ink, 18.dp) }
                    }
                    PlaceRating(p, ink)
                    if (listsOpen) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // this place as home or work (a second tap takes it off)
                        listOf("home", "work").forEach { id ->
                            var isIt by remember(p) { mutableStateOf(MapHomeWork.isIt(ctx, id, p)) }
                            Box(Modifier.size(36.dp).clickable {
                                isIt = MapHomeWork.toggle(ctx, id, p)
                                saveMsg = if (isIt) (if (id == "home") tr("Set as home", "Ev olarak kaydedildi") else tr("Set as work", "İş olarak kaydedildi")) else tr("Taken off", "Kaldırıldı")
                            }, contentAlignment = Alignment.Center) { MapGlyph(id, if (isIt) T.accent else ink, 20.dp) }
                        }
                        MapBookmarks.lists.forEach { l ->
                            PChip(keptVer >= 0 && MapBookmarks.inList(ctx, p, l), MapBookmarks.listName(l)) {
                                val on = MapBookmarks.toggle(ctx, p, l); keptVer++; listsOpen = false; MapLayers.refreshSaved(style, ctx)
                                saveMsg = if (on) tr("Saved to ", "Eklendi: ") + MapBookmarks.listName(l) else tr("Taken out of ", "Çıkarıldı: ") + MapBookmarks.listName(l)
                            }
                        }
                    }
                    }
                    Column(if (dock.on) Modifier else Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (going && options) choices()
                    if (r != null) FuelRow(r, ink)
                    if (r != null && (r.usual > 0 || r.toll.isNotBlank() || r.via.isNotBlank())) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        // how much of it is traffic, and the tolls
                        val late = if (r.usual > 0) r.seconds - r.usual else 0.0
                        if (late >= 60) Text(tr("+${MapNav.timeText(late)} traffic", "+${MapNav.timeText(late)} trafik"), color = Color.White, fontSize = 12.sp,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(if (late > r.usual * 0.3) Color(0xFFB23A3A) else Color(0xFFD97706)).padding(horizontal = 8.dp, vertical = 2.dp))
                        else if (r.usual > 0) Text(tr("Light traffic", "Trafik akıcı"), color = Color.White, fontSize = 12.sp,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFF1E8E52)).padding(horizontal = 8.dp, vertical = 2.dp))
                        if (r.toll.isNotBlank()) Text(tr("Toll: ", "Geçiş ücreti: ") + r.toll, color = Color.White, fontSize = 12.sp,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFF6D28D9)).padding(horizontal = 8.dp, vertical = 2.dp))
                        if (r.via.isNotBlank()) Text(r.via, color = ink.copy(alpha = .5f), fontSize = 11.sp)
                    }
                    if (r != null && r.profile == "car") RouteAlts.Chips(r, ink) { route = it }
                    if (r != null) { RouteHeights.Card(r, ink, T.accent); RouteSteps(r, ink) }
                    if (!going) {
                    MetroTimes.Card(p, ink, me?.let { it.latitude to it.longitude })
                    // stars, photos, reviews, hours and menu: Google Places with the person's key, else Google Maps' own pages (no key)
                    PlaceGoogle(p, ink) { street = p.lat to p.lon }
                    // the address (a tap copies it)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                    if (p.detail.isNotBlank()) Row(Modifier.weight(1f).clickable {
                        (ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText(p.name, p.detail))
                        saveMsg = tr("Address copied", "Adres kopyalandı")
                    }, verticalAlignment = Alignment.CenterVertically) {
                        Text(p.detail.replaceFirstChar { it.uppercase() }, color = ink.copy(alpha = .6f), fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        PIcon("copy", ink.copy(alpha = .6f), 16.dp)
                    } else Spacer(Modifier.weight(1f))
                        // gone, moved or wrong? an OpenStreetMap note at this spot: the map's data is OpenStreetMap's, so the fix is made there and every map gets it
                        Box(Modifier.size(36.dp).clickable {
                            runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.openstreetmap.org/note/new#map=19/${p.lat}/${p.lon}&layers=N")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        }, contentAlignment = Alignment.Center) { PIcon("info", ink, 20.dp) }
                    }
                    // a station in İzmir: its next trains, metros and trams from the operators' own timetables
                    if (r == null) { MapTimetable.Departures(p, ink); StopArrivals.Card(p, ink) }
                    // the place page: OpenStreetMap's hours, phone, website and the stops nearby (a tap on a stop opens it)
                    var info by remember(p) { mutableStateOf<PlaceInfo?>(null) }
                    LaunchedEffect(p) { info = MapPlaceInfo.load(p) }
                    info?.let { inf ->
                        val small = ink.copy(alpha = .75f)
                        val told = MapGoogleWeb.of(p) != null
                        if (!told && p.detail.isBlank() && inf.kind.isNotBlank()) Text(inf.kind.replaceFirstChar { it.uppercase() }, color = small, fontSize = 12.sp)
                        if (!told && inf.hours.isNotBlank()) {
                            val open = remember(inf) { MapPlaceInfo.openNow(inf.hours) }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (open != null) Text(
                                    if (open) tr("Open now", "Şu an açık") else tr("Closed", "Kapalı"),
                                    color = Color.White, fontSize = 12.sp,
                                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(if (open) Color(0xFF1E8E52) else Color(0xFFB23A3A)).padding(horizontal = 8.dp, vertical = 2.dp))
                                Text(inf.hours, color = ink, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (!told && (inf.phone.isNotBlank() || inf.web.startsWith("http"))) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (inf.phone.isNotBlank()) PChip(false, inf.phone) {
                                runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_DIAL, android.net.Uri.parse("tel:" + inf.phone.substringBefore(';').trim())).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            }
                            if (inf.web.startsWith("http")) PChip(false, tr("Website", "Web sitesi")) {
                                runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(inf.web)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            }
                        }
                        if (inf.stops.isNotEmpty()) {
                            // one line, shut: the nearest stop; a tap shows the others
                            var all by remember(p) { mutableStateOf(false) }
                            Row(Modifier.fillMaxWidth().clickable { all = !all }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(tr("Stops nearby", "Yakındaki duraklar"), color = ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                                Text(if (all) "" else inf.stops.first().name + " · " + MapNav.distText(inf.stops.first().meters), color = small, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                PIcon(if (all) "up" else "down", small, 16.dp)
                            }
                            if (all) inf.stops.take(3).forEach { st ->
                                Row(Modifier.fillMaxWidth().clickable { if (navigating) place = Place(st.name, st.lines, st.lat, st.lon) else { place = null; route = null; stopHold.at = MapStops.near(st.name, st.lat, st.lon, if (st.kind == "train") "rail" else st.kind) } }, verticalAlignment = Alignment.CenterVertically) {
                                    Text((when (st.kind) { "tram" -> "🚋 "; "train" -> "🚆 "; else -> "🚌 " }) + st.name + if (st.lines.isNotBlank()) "  ·  " + st.lines else "",
                                        color = ink, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text(MapNav.distText(st.meters), color = small, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    // the Tekirdağ lines that stop here; a tap draws that line with its buses
                    var here by remember(p) { mutableStateOf<List<Pair<Tekulas.TLine, Double>>>(emptyList()) }
                    LaunchedEffect(p) { if (Tekulas.inArea(p.lat, p.lon)) here = Tekulas.linesAt(p.lat, p.lon) }
                    var hereOpen by remember(p) { mutableStateOf(false) }
                    if (here.isNotEmpty()) {
                        val uniq = here.distinctBy { it.first.short + it.first.kind }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                BusGlyph(size = 18.dp)
                                // shut: the three nearest lines; open: all of them
                                uniq.take(if (hereOpen) 30 else 3).forEach { (l, _) ->
                                    LineBadge(l.short, l.kind, Modifier.clickable { Tekulas.pending = l; showBus = false; scope.launch { delay(50); showBus = true } })
                                }
                            }
                            if (uniq.size > 3) Box(Modifier.size(32.dp).clickable { hereOpen = !hereOpen }, contentAlignment = Alignment.Center) {
                                if (hereOpen) PIcon("up", ink.copy(alpha = .7f), 16.dp) else Text("+${uniq.size - 3}", color = ink.copy(alpha = .7f), fontSize = 12.sp)
                            }
                        }
                    }
                    // my own review of the place: stars, a few words and photos
                    var rv by remember(p) { mutableStateOf(MapReviews.of(ctx, p)) }
                    var rvOpen by remember(p) { mutableStateOf(false) }
                    val pickPhoto = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { u ->
                        if (u != null) MapReviews.keepPhoto(ctx, u)?.let { path -> val o = rv; MapReviews.put(ctx, p, o?.stars ?: 0, o?.text ?: "", (o?.photos ?: emptyList()) + path); rv = MapReviews.of(ctx, p) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        (1..5).forEach { k ->
                            Box(Modifier.size(30.dp).clickable { val o = rv; MapReviews.put(ctx, p, if (o?.stars == k) 0 else k, o?.text ?: "", o?.photos ?: emptyList()); rv = MapReviews.of(ctx, p) }, contentAlignment = Alignment.Center) {
                                PIcon("star", if ((rv?.stars ?: 0) >= k) Color(0xFFF2B705) else ink.copy(alpha = .5f), 20.dp)
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.size(36.dp).clickable { rvOpen = !rvOpen }, contentAlignment = Alignment.Center) { PIcon("edit", if (rv?.text?.isNotBlank() == true) T.accent else ink, 18.dp) }
                        Box(Modifier.size(36.dp).clickable { pickPhoto.launch("image/*") }, contentAlignment = Alignment.Center) { PIcon("camera", ink, 18.dp) }
                    }
                    if (rvOpen) {
                        var txt by remember(p) { mutableStateOf(rv?.text ?: "") }
                        PField(txt, { txt = it; val o = rv; MapReviews.put(ctx, p, o?.stars ?: 0, it, o?.photos ?: emptyList()); rv = MapReviews.of(ctx, p) }, tr("My review", "Yorumum"), Modifier.fillMaxWidth(), icon = "edit")
                    } else rv?.text?.takeIf { it.isNotBlank() }?.let { Text(it, color = ink, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis) }
                    rv?.photos?.takeIf { it.isNotEmpty() }?.let { ph ->
                        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(ph.size) { i ->
                                val bmp = remember(ph[i]) { runCatching { android.graphics.BitmapFactory.decodeFile(ph[i], android.graphics.BitmapFactory.Options().apply { inSampleSize = 4 })?.asImageBitmap() }.getOrNull() }
                                if (bmp != null) androidx.compose.foundation.Image(bmp, null, Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                            }
                        }
                    }
                    }
                    }
                    }
                    }
                    if (!going) PButton(tr("Route", "Rota"), Modifier.fillMaxWidth()) { askFor = p }
                    else if (r != null) PButton(tr("Start", "Başlat"), Modifier.fillMaxWidth()) { start() }
                }
            }
        }
        }

        // on its side: the tab that sends the column off the screen and brings it back
        Split { if (wide) DockTab(dock, navigating || place != null || showBus || showPharm || cardsOpen || stopHold.at != null, saveMsg.ifBlank { if (navigating) route?.let { r -> r.legs.getOrNull(RideNow.riding(r, stepIdx, me))?.let { RideNow.out(it) } ?: r.steps.getOrNull(stepIdx)?.text }.orEmpty() else "" }, glass, ink) }

        // the layers panel: map sources, look switches, own source and saved areas
        // its own method (MapsHub alone is over the JVM method size)
        Split {
        if (panel == "layers") Box(Modifier.fillMaxSize().zIndex(if (dock.on) 6f else 0f).background(Color(if (dock.on) 0x22000000 else 0x66000000)).clickable { panel = null }) {
            Column((if (dock.on) Modifier.align(Alignment.CenterStart).width(dock.whole + 20.dp).fillMaxHeight().slideShut(true) { panel = null }.clip(RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp)) else Modifier.align(Alignment.BottomCenter).fillMaxWidth().heightIn(max = 560.dp).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)))
                .background(if (amoled) Color.Black else T.panel).clickable(remember { MutableInteractionSource() }, null) {}.navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tr("Map", "Harita"), color = T.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                // a single, unobtrusive ad in the settings panel (never over the map); gone in the FOSS build and for Premium
                if (com.umutk.pulse.ads.PulseAds.ENABLED && !com.umutk.pulse.ads.PulseAds.off(ctx))
                    com.umutk.pulse.ads.PulseAds.NativeCard(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (amoled) Color(0xFF111114) else T.bg), bg = Color.Transparent, text = T.text, sub = T.sub, accent = T.accent)
                // the map's look: two rows of small tiles (White, Dark, Satellite, AMOLED black / Streets 3D, Storybook, Google, More);
                // every satellite map is one tile, its kinds a row under it once it is chosen
                val srcs = MapSources.list(ctx)
                val satIds = listOf("hybrid", "esri", "s2", "g_hybrid", "g_sat", "mb_sat")
                val sats = satIds.mapNotNull { id -> srcs.firstOrNull { it.id == id } }
                val cur = srcs.firstOrNull { it.id == sourceId }
                var moreOpen by remember { mutableStateOf(false) }
                @Composable fun Grid(items: List<@Composable (Modifier) -> Unit>) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items.chunked(4).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { it(Modifier.weight(1f)) }
                            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                fun pickSrc(id: String) { sourceId = id; pure = false; if (id == "amoled") amoled = true; save() }
                val looks = buildList<@Composable (Modifier) -> Unit> {
                    add { m -> MapTile("sun", tr("White", "Beyaz"), sourceId == "positron", T.accent, T.text, T.sub, m, preview = { pm -> MapPreview(MapSources.byId(ctx, "positron"), amoled, pm) }) { pickSrc("positron") } }
                    add { m -> MapTile("moon", tr("Dark", "Karanlık"), sourceId == "dark", T.accent, T.text, T.sub, m, preview = { pm -> MapPreview(MapSources.byId(ctx, "dark"), amoled, pm) }) { pickSrc("dark") } }
                    if (sats.isNotEmpty()) add { m -> MapTile("globe", tr("Satellite", "Uydu"), cur?.satellite == true, T.accent, T.text, T.sub, m, preview = { pm -> MapPreview(sats.first(), amoled, pm) }) { if (cur?.satellite != true) pickSrc(sats.first().id) } }
                    add { m -> MapTile("amoled", "AMOLED", sourceId == "amoled" && !pure, T.accent, T.text, T.sub, m, preview = { pm -> MapPreview(MapSources.byId(ctx, "amoled"), amoled, pm) }) { pickSrc("amoled") } }
                    add { m -> MapTile("amoled", tr("Full black", "Tam siyah"), sourceId == "amoled" && pure, T.accent, T.text, T.sub, m, preview = { pm -> MapPreview(MapSources.byId(ctx, "amoled"), true, pm) }) { pickSrc("amoled"); pure = true; save() } }
                    add { m -> MapTile("road", tr("Streets 3D", "Sokak 3D"), sourceId == "liberty", T.accent, T.text, T.sub, m, preview = { pm -> MapPreview(MapSources.byId(ctx, "liberty"), amoled, pm) }) { pickSrc("liberty") } }
                    add { m -> MapTile("game", tr("Game", "Oyun"), sourceId == "game", T.accent, T.text, T.sub, m, preview = { pm -> MapPreview(MapSources.byId(ctx, "game"), amoled, pm) }) { pickSrc("game") } }
                    add { m -> MapTile("story", tr("Storybook", "Masal"), sourceId == "story", T.accent, T.text, T.sub, m, preview = { pm -> MapPreview(MapSources.byId(ctx, "story"), amoled, pm) }) { pickSrc("story") } }
                    if (srcs.any { it.id == "g_road" }) add { m -> MapTile("google", "Google", sourceId == "g_road", T.accent, T.text, T.sub, m, preview = { pm -> MapPreview(MapSources.byId(ctx, "g_road"), amoled, pm) }) { pickSrc("g_road") } }
                    add { m -> MapTile("more", tr("More", "Diğer"), moreOpen || (cur != null && cur.id !in setOf("positron", "dark", "amoled", "liberty", "game", "story", "g_road") && !cur.satellite), T.accent, T.text, T.sub, m) { moreOpen = !moreOpen } }
                }
                Grid(looks)
                if (cur?.satellite == true && sats.size > 1) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    sats.forEach { s -> PChip(s.id == sourceId, when (s.id) { "hybrid" -> tr("With names", "Adlı"); "esri" -> tr("Photo only", "Sadece foto"); "s2" -> "Sentinel-2"; "g_hybrid" -> "Google"; "g_sat" -> tr("Google photo", "Google foto"); else -> "Mapbox" }) { pickSrc(s.id) } }
                }
                if (moreOpen) srcs.filter { it.id !in setOf("positron", "dark", "amoled", "liberty", "game", "story", "g_road") && !it.satellite }.forEach { s ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (s.id == sourceId) T.accent.copy(alpha = .16f) else Color.Transparent)
                        .clickable { pickSrc(s.id) }.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        MapPreview(s, amoled, Modifier.size(width = 52.dp, height = 32.dp).clip(RoundedCornerShape(8.dp))
                            .border(if (s.id == sourceId) 2.dp else 1.dp, if (s.id == sourceId) T.accent else T.sub.copy(alpha = .35f), RoundedCornerShape(8.dp)))
                        Text(tr(s.en, s.trName), color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
                        if (s.id == sourceId) PIcon("check", T.accent, 18.dp)
                    }
                }
                // what is drawn over it: two rows of small switches
                Text(tr("On the map", "Haritada"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                Grid(listOf<@Composable (Modifier) -> Unit>(
                    { m -> MapTile("traffic", tr("Traffic", "Trafik"), traffic, T.accent, T.text, T.sub, m) { traffic = !traffic; save() } },
                    { m -> MapTile("cube", tr("Buildings", "Binalar"), threeD, T.accent, T.text, T.sub, m) { threeD = !threeD; save() } },
                    { m -> MapTile("rail", tr("Rail", "Raylı"), rail, T.accent, T.text, T.sub, m) { rail = !rail; save() } },
                    { m -> MapTile("ferry", tr("Ships", "Gemiler"), ships, T.accent, T.text, T.sub, m) { ships = true } },
                    { m -> MapTile("bus", tr("Bus lines", "Otobüs hatları"), busLines, T.accent, T.text, T.sub, m) { busLines = !busLines; save(); if (busLines && (map?.cameraPosition?.zoom ?: 0.0) < 13.5) saveMsg = tr("Zoom in to see the lines", "Hatları görmek için yakınlaş") } },
                    { m -> MapTile("road", tr("Lanes", "Şeritler"), RoadLanes.on, T.accent, T.text, T.sub, m) { RoadLanes.set(ctx, !RoadLanes.on) } },
                    { m -> MapTile("stop", tr("Stops", "Duraklar"), stopHold.on, T.accent, T.text, T.sub, m) { stopHold.on = !stopHold.on } },
                    { m -> MapTile("cloud", tr("Weather", "Hava"), weather, T.accent, T.text, T.sub, m) { weather = !weather; save() } },
                    { m -> MapTile("quake", tr("Earthquakes", "Depremler"), quakes, T.accent, T.text, T.sub, m) { quakes = !quakes; save() } },
                    { m -> MapTile("air", tr("Air, pollen", "Hava, polen"), airOn, T.accent, T.text, T.sub, m) { airOn = !airOn; sp.edit().putBoolean("air", airOn).apply() } },
                    { m -> MapTile("bike", tr("Bike lanes", "Bisiklet yolu"), ovOn["bike"] == true, T.accent, T.text, T.sub, m) { ovOn["bike"] = ovOn["bike"] != true; sp.edit().putBoolean("ov_bike", ovOn["bike"] == true).apply() } },
                    { m -> MapTile("wheelchair", tr("Step-free", "Engelsiz"), ovOn["access"] == true, T.accent, T.text, T.sub, m) { ovOn["access"] = ovOn["access"] != true; sp.edit().putBoolean("ov_access", ovOn["access"] == true).apply() } },
                    { m -> MapTile("assembly", tr("Assembly areas", "Toplanma alanı"), ovOn["assembly"] == true, T.accent, T.text, T.sub, m) { ovOn["assembly"] = ovOn["assembly"] != true; sp.edit().putBoolean("ov_assembly", ovOn["assembly"] == true).apply() } },
                    { m -> MapTile("cone", tr("Road works", "Yol çalışması"), ovOn["works"] == true, T.accent, T.text, T.sub, m) { ovOn["works"] = ovOn["works"] != true; sp.edit().putBoolean("ov_works", ovOn["works"] == true).apply() } },
                    { m -> MapTile("rain", tr("Rain, snow", "Yağmur, kar"), skyFx, T.accent, T.text, T.sub, m) { skyFx = !skyFx; save() } },
                    { m -> MapTile("city", tr("Borders", "Sınırlar"), cityLayer, T.accent, T.text, T.sub, m) { cityLayer = !cityLayer; save() } },
                    { m -> MapTile("lights", tr("City lights", "Işıklar"), night, T.accent, T.text, T.sub, m) { night = !night; save() } },
                    { m -> MapTile("life", tr("Life", "Canlılar"), life, T.accent, T.text, T.sub, m) { life = !life; save() } },
                    { m -> MapTile("cube", tr("3D models", "3D modeller"), true, T.accent, T.text, T.sub, m) { m3Studio = true } },
                    { m -> MapTile("brick", tr("Textures", "Dokular"), facades, T.accent, T.text, T.sub, m) { facades = !facades; save() } },
                    { m -> MapTile("amoled", tr("Black ground", "Siyah zemin"), amoled, T.accent, T.text, T.sub, m) { amoled = !amoled; save() } },
                    { m -> MapTile("flat", tr("Hills", "Tepeler"), terrain, T.accent, T.text, T.sub, m) { terrain = !terrain; save() } },
                    { m -> MapTile("leaf", tr("Ground, green", "Zemin, yeşillik"), greens, T.accent, T.text, T.sub, m) { greens = !greens; save() } },
                ))
                if (threeD) HeritageRow { built[2] = -1.0; m3Rev++ }
                if (traffic && MapKeys.ids.none { it != "yandex" && it != "apple" && MapKeys.get(ctx, it).isNotBlank() })
                    Text(tr("Live traffic needs a Google, Mapbox or TomTom key (Keys below).", "Canlı trafik için Google, Mapbox veya TomTom anahtarı gerekir (aşağıda Anahtarlar)."), color = T.sub, fontSize = 12.sp)
                // the person's own marker, seen as it is on the map
                Text(tr("My marker", "Konum işaretim"), color = T.text, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MeMarker.ids.forEach { id ->
                        val pic = remember(id) { MeMarker.bitmap(id, dens).asImageBitmap() }
                        Column(Modifier.clip(RoundedCornerShape(12.dp)).background(if (id == meModel) T.accent.copy(alpha = .16f) else Color.Transparent)
                            .border(if (id == meModel) 2.dp else 1.dp, if (id == meModel) T.accent else T.sub.copy(alpha = .3f), RoundedCornerShape(12.dp))
                            .clickable { meModel = id; MeMarker.set(ctx, id) }.padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            androidx.compose.foundation.Image(pic, MeMarker.name(id), Modifier.size(40.dp))
                            Text(MeMarker.name(id), color = if (id == meModel) T.accent else T.sub, fontSize = 11.sp)
                        }
                    }
                }
                Text(tr("Opens at", "Açılışta"), color = T.text, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PChip(startAt == "me", tr("My location", "Konumum")) { startAt = "me"; save(); if (!hasLoc) askLoc.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }
                    PChip(startAt == "last", tr("Where I left off", "Son bakılan yer")) { startAt = "last"; save() }
                }
                BeaconRow(ctx)
                StreetPick.ExtraRow(ctx)
                com.umutk.pulse.ExtraDefaultRow("MapsLauncher")

                // the person's own keys for map services: places, routes with traffic and tolls, transit times and map layers come from
                // whichever has a key (Google first), the free OpenStreetMap services otherwise
                var keysOpen by remember { mutableStateOf(false) }
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { keysOpen = !keysOpen }.padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Keys", "Anahtarlar"), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    Text(MapKeys.ids.count { MapKeys.get(ctx, it).isNotBlank() }.let { n -> if (n == 0) tr("None", "Yok") else "$n" }, color = T.sub, fontSize = 13.sp)
                    Spacer(Modifier.width(6.dp))
                    PIcon("chevron", T.sub, 18.dp, Modifier.graphicsLayer { rotationZ = if (keysOpen) 180f else 0f })
                }
                if (keysOpen) MapKeys.ids.forEach { id ->
                    var v by remember(id) { mutableStateOf(MapKeys.get(ctx, id)) }
                    PField(v, { v = it; MapKeys.set(ctx, id, it); keysVer++ }, MapKeys.name(id), Modifier.fillMaxWidth(), icon = "link")
                }
                // on-duty pharmacies with their exact places (CollectAPI); without it the public lists are read
                if (keysOpen) { var ck by remember { mutableStateOf(MapKeys.get(ctx, Pharmacy.KEY_ID)) }
                    PField(ck, { ck = it; MapKeys.set(ctx, Pharmacy.KEY_ID, it) }, tr("CollectAPI (pharmacies)", "CollectAPI (eczaneler)"), Modifier.fillMaxWidth(), icon = "key") }

                // the person's own tile address (for example a service they have the right to use)
                var custom by remember { mutableStateOf(MapSources.customUrl(ctx)) }
                Text(tr("Own source", "Kendi kaynağın"), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PField(custom, { custom = it }, "https://…/{z}/{x}/{y}.png", Modifier.weight(1f), icon = "link")
                    Spacer(Modifier.width(8.dp))
                    PButton(tr("Add", "Ekle"), compact = true) {
                        MapSources.setCustomUrl(ctx, custom)
                        if (MapSources.custom(ctx) != null) { sourceId = "custom"; save() } else saveMsg = tr("The address needs https and {z}", "Adres https ve {z} içermeli")
                    }
                }

                // the kept places, list by list (starred, favourites, want to go): a tap goes there, the bin takes it out of that list
                Text(tr("Saved places", "Kaydedilen yerler"), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp))
                if (keptVer >= 0 && MapBookmarks.all(ctx).isEmpty()) Text(tr("None yet", "Henüz yok"), color = T.sub, fontSize = 13.sp)
                MapBookmarks.lists.forEach { l ->
                val kept = remember(panel, keptVer) { MapBookmarks.of(ctx, l) }
                if (kept.isNotEmpty()) Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    MapGlyph(when (l) { "fav" -> "heart"; "togo" -> "flag"; else -> "star" }, when (l) { "fav" -> Color(0xFFE53935); "togo" -> Color(0xFF43A047); else -> Color(0xFFF2B705) }, 16.dp)
                    Text(MapBookmarks.listName(l) + " · ${kept.size}", color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
                }
                kept.forEach { b ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                        panel = null; place = b; route = null; follow = false
                        map?.animateCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder().target(LatLng(b.lat, b.lon)).zoom(16.5).tilt(if (threeD) 50.0 else 0.0).build()), 900)
                    }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon("star", Color(0xFFF2B705), 18.dp)
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text(b.name, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (b.detail.isNotBlank()) Text(b.detail, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box(Modifier.size(36.dp).clickable { MapBookmarks.remove(ctx, b, l); keptVer++; MapLayers.refreshSaved(style, ctx) }, contentAlignment = Alignment.Center) { PIcon("delete", T.sub, 18.dp) }
                    }
                }
                }

                // my reviews: the places I gave stars, words or photos
                val revs = remember(panel) { MapReviews.all(ctx) }
                if (revs.isNotEmpty()) {
                    Text(tr("My reviews", "Yorumlarım"), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp))
                    revs.forEach { rv ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                            panel = null; place = rv.place; route = null; follow = false
                            map?.animateCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder().target(LatLng(rv.place.lat, rv.place.lon)).zoom(16.5).tilt(if (threeD) 50.0 else 0.0).build()), 900)
                        }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            PIcon("edit", T.accent, 18.dp)
                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                Text(rv.place.name, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("★".repeat(rv.stars) + (if (rv.photos.isNotEmpty()) "  · ${rv.photos.size} 📷" else "") + (if (rv.text.isNotBlank()) "  · " + rv.text else ""), color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                // saved areas
                Text(tr("Offline", "Çevrimdışı"), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp))
                val src = MapSources.byId(ctx, sourceId)
                val pr = saving
                if (pr != null) Text("${(pr * 100).toInt()}%", color = T.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                else if (!src.offline) Text(tr("This source can't be saved offline.", "Bu kaynak çevrimdışı kaydedilemez."), color = T.sub, fontSize = 13.sp)
                // first the area is chosen on the map (with its size), then it downloads; it can be paused or cancelled
                else PButton(tr("Save an area", "Bir alan kaydet"), Modifier.fillMaxWidth(), icon = null) { panel = null; areaPick = true }
                saved.forEach { a ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon("download", if (a.done) T.accent else T.sub, 18.dp)
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text(a.name, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val got = OfflineRoads.progress[a.roads]
                            Text("%.1f MB".format(a.bytes / 1048576.0) + (if (a.done) "" else tr(" · incomplete", " · yarım")) +
                                (if (got != null) tr(" · roads ", " · yollar ") + "${got.first}/${got.second}" else ""), color = T.sub, fontSize = 12.sp)
                        }
                        if (OfflineRoads.progress[a.roads] == null && (!a.done || (a.roads.isNotBlank() && !OfflineRoads.complete(a.roads)))) Box(Modifier.size(36.dp).clickable { MapOffline.resume(ctx, a) }, contentAlignment = Alignment.Center) { PIcon("download", T.accent, 18.dp) }
                        Box(Modifier.size(36.dp).clickable { MapOffline.delete(a.region) { reloadSaved() } }, contentAlignment = Alignment.Center) { PIcon("delete", T.sub, 18.dp) }
                    }
                }
            }
        }
        }

        // rail lines anywhere in the world, fetched for the place the map rests on
        LaunchedEffect(style, idleTick, rail) {
            val s = style ?: return@LaunchedEffect
            val m = map ?: return@LaunchedEffect
            val c = m.cameraPosition.target ?: return@LaunchedEffect
            if (!rail || m.cameraPosition.zoom < 9.5 || IstRail.inArea(c.latitude, c.longitude)) return@LaunchedEffect
            kotlinx.coroutines.delay(900)
            scope.launch { if (runCatching { IstRail.loadWorld(c.latitude, c.longitude) }.getOrDefault(false)) runCatching { IstRail.show(s, true) } }
        }
        // every stop on the map, and the card of the one that was tapped
        Split {
            MapStops.Effects(map, style, stopHold.on, night || black || sourceId == "dark" || sourceId == "mb_dark", idleTick, dens)
            stopHold.at?.let { s -> if (place == null && route == null && !navigating && !showBus) DockCards(dock) { StopCard(s, map, style, glass, ink, Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
                go = { place = it; askFor = it }, open = { stopHold.at = it }, close = { stopHold.at = null }) } }
        }
        LaunchedEffect(railLine, style) { runCatching { IstRail.light(style, railLine) } }
        railLine?.let { l ->
            if (place == null && route == null) DockCards(dock) { RailLineCard(l, glass, ink, Modifier.align(Alignment.BottomCenter).navigationBarsPadding(), me?.let { it.latitude to it.longitude },
                station = { s -> railLine = null; place = Place(s.name, IstRail.lineText(l.kind, l.ref), s.lat, s.lon); map?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(s.lat, s.lon), 14.5)) },
                whole = {
                    val pts = l.dirs.maxByOrNull { it.path.size }?.path.orEmpty()
                    val dm = map; if (pts.size > 1 && dm != null && MapDock.wide) MapDock.fit(dm, pts.map { LatLng(it[1], it[0]) }, 700)
                    else if (pts.size > 1) map?.animateCamera(CameraUpdateFactory.newLatLngBounds(org.maplibre.android.geometry.LatLngBounds.Builder().apply { pts.forEach { include(LatLng(it[1], it[0])) } }.build(), 90))
                },
                close = { railLine = null }) }
        }
        // saving an area offline: choose it, then download with pause and cancel
        if (areaPick || saving != null) {
            val src = MapSources.byId(ctx, sourceId)
            DockCards(dock) { OfflineBar(map, idleTick, if (src.vectorUrl != null) 14 else minOf(src.maxZoom, 16), glass, ink, saving, dlPaused,
                start = { b, z ->
                    areaPick = false; saving = 0f; dlPaused = false
                    val name = "${tr(src.en, src.trName)} · ${"%.3f".format(b.center.latitude)}, ${"%.3f".format(b.center.longitude)}"
                    MapOffline.save(ctx, MapSources.styleUri(ctx, src, amoled), b, z, name, src.id, ctx.resources.displayMetrics.density,
                        { if (saving != null) saving = it },
                        { ok, err -> if (saving != null || dlRegion != null) { saving = null; dlRegion = null; saveMsg = if (ok) tr("Map saved", "Harita kaydedildi") else (err ?: tr("Couldn't save", "Kaydedilemedi")) }; reloadSaved() },
                        onRegion = { dlRegion = it })
                },
                pause = { dlRegion?.let { r -> dlPaused = !dlPaused; r.setDownloadState(if (dlPaused) org.maplibre.android.offline.OfflineRegion.STATE_INACTIVE else org.maplibre.android.offline.OfflineRegion.STATE_ACTIVE) } },
                cancel = {
                    if (areaPick) areaPick = false
                    else { val r = dlRegion; saving = null; dlRegion = null; dlPaused = false
                        r?.let { it.setDownloadState(org.maplibre.android.offline.OfflineRegion.STATE_INACTIVE); MapOffline.delete(it) { reloadSaved() } }
                        saveMsg = tr("Download cancelled", "İndirme iptal edildi") }
                },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()) }
        }
        // transit: the lines (bus / minibus / dolmuş) and their buses drawn on this map, no web page
        // the air where the map is: quality index, fine dust, pollen
        if (airOn && place == null && route == null && !navigating) map?.cameraPosition?.target?.let { t ->
            key(idleTick / 4) { MapAir.Card(t.latitude, t.longitude, glass, ink, Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 84.dp)) }
        }
        // the nearest assembly area, with the walk there: shown while that layer is on and nothing else is open
        if (ovOn["assembly"] == true && place == null && route == null && !showPharm && !showBus) {
            val from = me?.let { it.latitude to it.longitude } ?: map?.cameraPosition?.target?.let { it.latitude to it.longitude }
            val near = remember(idleTick, from?.first?.times(2000)?.toInt()) { from?.let { MapOverlays.nearest("assembly", it.first, it.second) } }
            // navigating with the map let go: one button, bottom left, brings the camera back to the person
            if (navigating && navFree) Box(Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 170.dp).size(48.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color(0xFF12A150))
                .clickable { navFree = false; follow = true }, contentAlignment = Alignment.Center) { PIcon("location", Color.White, 24.dp) }
            if (near != null) Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF12A150))
                .clickable { val t = Place(near.first.name, tr("Assembly area", "Toplanma alanı"), near.first.lat, near.first.lon); profile = "foot"; place = t; route = null; follow = false; routeTo(t) }
                .padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                MapGlyph("assembly", Color.White, 20.dp)
                Text(tr("Nearest assembly area · ", "En yakın toplanma alanı · ") + MapNav.distText(near.second), color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
            }
        }
        // reporting on the road: the kind, marked where the person is (else the map's middle), for six hours on this phone
        if (reporting) Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp, start = dock.taken.coerceAtLeast(12.dp), end = 12.dp).clip(RoundedCornerShape(22.dp)).background(glass)
            .horizontalScroll(rememberScrollState()).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            MyReports.kinds().forEach { (k, n) ->
                PChip(false, n) {
                    val at = me?.let { it.latitude to it.longitude } ?: map?.cameraPosition?.target?.let { it.latitude to it.longitude }
                    if (at != null) { MyReports.add(ctx, k, at.first, at.second); ovOn["works"] = true; sp.edit().putBoolean("ov_works", true).apply(); reportTick++
                        saveMsg = tr("Marked on your map for 6 hours", "Haritana 6 saatliğine işaretlendi") }
                    reporting = false
                }
            }
            Box(Modifier.size(34.dp).clip(androidx.compose.foundation.shape.CircleShape).clickable { reporting = false }, contentAlignment = Alignment.Center) { PIcon("close", ink, 18.dp) }
        }
        if (cardsOpen) DockCards(dock) { TransitCards.Sheet(glass, ink, T.accent, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(10.dp)) { cardsOpen = false } }
        if (showPharm) DockCards(dock) { PharmacySheet(style, amoled, me?.let { it.latitude to it.longitude }, map?.cameraPosition?.target?.let { it.latitude to it.longitude },
            visible = place == null && route == null && !showBus && stopHold.at == null, modifier = Modifier.align(Alignment.BottomCenter), onList = { pharms = it },
            open = { p -> place = p; route = null; follow = false; map?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(p.lat, p.lon), 16.0), 600) }) { showPharm = false; pharms = emptyList() } }
        if (showBus) DockCards(dock) { TransitSheet(map, style, amoled, me?.let { it.latitude to it.longitude }, Modifier.align(Alignment.BottomCenter)) { showBus = false } }
        MapStreet.Carried(map)
        // the street opens in a window and a process of its own; where that is refused it stands over the map as before
        street?.let { at -> val away = remember(at) { com.umutk.pulse.StreetActivity.open(ctx, at) }; if (away) LaunchedEffect(at) { street = null } else MapStreet.View(at) { street = null } }
        interiorAt?.let { at -> MapInterior.View(at) { interiorAt = null } }
        RideAlarm.Card(ctx, amoled, inPip, Modifier.align(Alignment.BottomCenter).zIndex(9f).then(if (inPip) Modifier.padding(4.dp) else Modifier.navigationBarsPadding().padding(12.dp)))
        if (voiceDialog) androidx.compose.ui.window.Dialog({ voiceDialog = false; langOpen = false }) {
            Column(Modifier.clip(RoundedCornerShape(T.radius.coerceAtMost(20.dp))).background(Color(if (T.dark || amoled) 0xFF111113 else 0xFFFFFFFF)).padding(horizontal = 16.dp, vertical = 8.dp)) {
            NavSoundRows(ctx, ink, muted) { muted = it; NavExtras.setMuted(ctx, it); if (it) tts[0]?.stop() }
            Row(verticalAlignment = Alignment.CenterVertically) {
                PIcon("volume", ink, 22.dp)
                PSlider(navVol, { navVol = it; sp.edit().putFloat("nav_vol", it).apply() }, 0.05f..1f, modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    tts[0]?.speak(NavVoice.t("Next stop", "Sonraki durak"), TextToSpeech.QUEUE_FLUSH, volBundle(), "pulse-vol")
                }
            }
            // the language the turns are spoken in, apart from the app's own
            Row(Modifier.fillMaxWidth().clip(shape).clickable { langOpen = !langOpen }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("globe", ink, 22.dp); Text(tr("Voice language", "Ses dili"), color = ink, fontSize = 16.sp, modifier = Modifier.weight(1f).padding(start = 12.dp)); Text(remember(voiceLang) { NavVoice.name }, color = T.accent, fontSize = 14.sp) }
            if (langOpen) for ((k, n) in listOf("auto" to tr("As the app", "Uygulama dili"), "tr" to "Türkçe", "en" to "English")) { val choose = {
                    voiceLang = k; NavVoice.set(ctx, k); RouteWays.forget(); tts[0]?.let { com.umutk.pulse.Voice.prepare(ctx, it, NavVoice.locale); if (!muted) it.speak(NavVoice.t("Next stop", "Sonraki durak"), TextToSpeech.QUEUE_FLUSH, volBundle(), "pulse-vol") }
                    // the sentences of a way already found are made anew
                    if (route != null) hold.place?.let { again -> replan = again } }
                Row(Modifier.fillMaxWidth().clip(shape).clickable(onClick = choose).padding(start = 34.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    com.umutk.pulse.PRadio(voiceLang == k, choose); Text(n, color = ink, fontSize = 15.sp, modifier = Modifier.padding(start = 10.dp)) } }
            }
        }
        }
    }
}

/** Where one was when the way to [place] was asked for. */
private class AskedFrom { var place: Place? by mutableStateOf(null); var at: Pair<Double, Double>? by mutableStateOf(null)
    /** The start kept for the same place while one is within [near] metres of it, else [now]. */
    fun of(p: Place, now: Pair<Double, Double>, near: Double): Pair<Double, Double> { val a = at; if (place !== p || a == null || MapNav.meters(a.first, a.second, now.first, now.second) > near) { place = p; at = now }; return at!! } }

/** A part that is worked out again on its own: what it reads (where the person is, above all, new every second) does not make the whole page do so. */
@Composable
private fun Apart(content: @Composable () -> Unit) = content()

/** Runs [content] as its own composable lambda, so its code is a method of its own and MapsHub stays under the JVM's method size. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.Split(content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) = content()

/** The location button while the place is being looked for: a ring runs round it. */
@Composable
private fun Seeking(on: Boolean, button: @Composable () -> Unit) { Box(contentAlignment = Alignment.Center) { button(); if (on) androidx.compose.material3.CircularProgressIndicator(Modifier.size(40.dp), color = T.accent, strokeWidth = 2.5.dp) } }

/** The location providers Maps listens to (the phone's own mix of GPS, Wi-Fi and cells first, where it has one). */
private fun fixProviders(lm: LocationManager): List<String> =
    listOf("fused", LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).filter { it in lm.allProviders }

/** Switches the phone's location on with root or Shizuku; true when it is on afterwards. */
internal suspend fun locationOnWithPrivilege(ctx: Context): Boolean = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    if (android.os.Build.VERSION.SDK_INT < 28) return@withContext false
    if (lm.isLocationEnabled) return@withContext true
    val P = com.umutk.pulse.extras.blackout.Privilege
    if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) runCatching { P.detect() }
    if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) return@withContext false
    runCatching { P.run("cmd location set-location-enabled true") }
    kotlinx.coroutines.delay(400)
    if (!lm.isLocationEnabled) runCatching { P.run("settings put secure location_mode 3") }
    kotlinx.coroutines.delay(500)
    lm.isLocationEnabled.also { if (it) mapsTurnedLocationOn = true }
}

/** Maps switched the phone's location on itself: it is switched off again when Maps closes (the person had it off). */
@Volatile internal var mapsTurnedLocationOn = false
internal fun locationOffIfMapsTurnedItOn() {
    if (!mapsTurnedLocationOn) return
    mapsTurnedLocationOn = false
    Thread { runCatching { com.umutk.pulse.extras.blackout.Privilege.run("cmd location set-location-enabled false") } }.start()
}


/** The steps still to come while navigating, each with its turn and its distance, at the foot above the time card. */
@androidx.compose.runtime.Composable
private fun NavStepsLeft(r: Route, stepIdx: Int, ink: Color, glass: Color, shape: androidx.compose.ui.graphics.Shape, screenH: Int) {
    if (stepIdx + 1 >= r.steps.size) return
    // one step at a time, the next ones come with a swipe sideways
    val n = r.steps.size - stepIdx - 1
    val pager = androidx.compose.foundation.pager.rememberPagerState { n }
    androidx.compose.runtime.LaunchedEffect(stepIdx) { pager.scrollToPage(0) }
    androidx.compose.foundation.pager.HorizontalPager(pager, Modifier.fillMaxWidth().clip(shape).background(glass)) { pg ->
        Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) { RouteStepRow(r, stepIdx + 1 + pg, ink, 2) }
    }
    Spacer(Modifier.size(8.dp))
}

/** Every step of a route (not of a bus or train plan, which has its own legs) on the route card. */
@androidx.compose.runtime.Composable
private fun RouteSteps(r: Route, ink: Color) {
    if ((r.profile == "transit" && r.legs.any { it.mode != "walk" }) || r.steps.size <= 1) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { r.steps.indices.forEach { i -> RouteStepRow(r, i, ink) } }
}

/** One step of a route: which way it turns, what to do and how far it goes until the next one. */
@androidx.compose.runtime.Composable
private fun RouteStepRow(r: Route, i: Int, ink: Color, lines: Int = Int.MAX_VALUE) {
    val st = r.steps[i]
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            if (st.type == "arrive") PIcon("location", ink, 20.dp) else if (r.profile == "transit") TripGlyph(r, st, ink, 20.dp) else PIcon("back", ink, 20.dp, Modifier.rotate(MapNav.turnAngle(st)))
        }
        Text(st.text, color = ink, fontSize = 13.sp, maxLines = lines, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
        val m = MapNav.stepMeters(r, i)
        if (m >= 1) Text(MapNav.distText(m), color = ink.copy(alpha = .6f), fontSize = 12.sp)
    }
}

/** A small picture of a map type: a real tile of a city for the tile sources (satellite, OpenStreetMap), a drawn street block in the style's colours for the vector ones. */
@androidx.compose.runtime.Composable
private fun MapPreview(s: MapSource, amoled: Boolean, modifier: Modifier) {
    // a keyed satellite source shows the free photo of the same place; the other keyed maps are drawn (no key is spent on a preview)
    val src = if (s.needs != null && s.satellite) MapSources.all.first { it.id == "esri" } else s
    val tile = src.tiles?.takeIf { src.needs == null }?.replace("{z}", "14")?.replace("{x}", "9504")?.replace("{y}", "6126")   // Istanbul, the historic peninsula
    if (tile != null) { coil.compose.AsyncImage(tile, null, modifier, contentScale = androidx.compose.ui.layout.ContentScale.Crop); return }
    // land, minor roads, main road, water, park, buildings
    val pal = when (s.id) {
        "amoled" -> listOf(0xFF000000, 0xFF1C1C20, 0xFF3A3A40, 0xFF030B16, 0xFF000000, 0xFF0C0C0E)
        "game" -> listOf(0xFF8FD46B, 0xFF4A5060, 0xFFFFC83D, 0xFF38BDF8, 0xFF4FBF57, 0xFFE8825A)
        "story" -> listOf(0xFFF6EEDB, 0xFFFFFDF6, 0xFFF6B26B, 0xFFA8D8EA, 0xFFC9E6A8, 0xFFF2C9A0)
        "dark", "mb_dark" -> listOf(0xFF1E1E22, 0xFF34343A, 0xFF5A5A62, 0xFF0E1A26, 0xFF17251B, 0xFF2A2A30)
        "g_road" -> listOf(0xFFF5F5F5, 0xFFFFFFFF, 0xFFFDE293, 0xFFAADAFF, 0xFFC0ECAE, 0xFFE8E8E8)
        "yandex" -> listOf(0xFFF4F0E8, 0xFFFFFFFF, 0xFFFFD27F, 0xFF9AD3F0, 0xFFCDE8B5, 0xFFE3DDD2)
        "bright" -> listOf(0xFFF8F4EA, 0xFFFFFFFF, 0xFFFFC94D, 0xFF8CC4F0, 0xFFBFE3A5, 0xFFE2D8C8)
        "positron" -> listOf(0xFFF2F2F0, 0xFFFFFFFF, 0xFFDADADA, 0xFFD4E2EC, 0xFFE4EDE0, 0xFFE6E6E4)
        else -> listOf(0xFFF1EBDD, 0xFFFFFFFF, 0xFFF7C873, 0xFF9DC6EA, 0xFFC8E3B0, 0xFFD9CFC0)
    }.map { Color(if (amoled && !MapSources.light(s.id)) (if (it == 0xFFF1EBDD || it == 0xFF1E1E22) 0xFF000000 else it) else it) }
    androidx.compose.foundation.Canvas(modifier) {
        val w = size.width; val h = size.height
        drawRect(pal[0])
        drawRect(pal[3], androidx.compose.ui.geometry.Offset(w * .62f, 0f), androidx.compose.ui.geometry.Size(w * .38f, h))
        drawRect(pal[4], androidx.compose.ui.geometry.Offset(w * .06f, h * .58f), androidx.compose.ui.geometry.Size(w * .22f, h * .34f))
        drawLine(pal[1], androidx.compose.ui.geometry.Offset(0f, h * .5f), androidx.compose.ui.geometry.Offset(w * .62f, h * .5f), h * .06f)
        drawLine(pal[1], androidx.compose.ui.geometry.Offset(w * .33f, 0f), androidx.compose.ui.geometry.Offset(w * .33f, h), h * .06f)
        drawLine(pal[2], androidx.compose.ui.geometry.Offset(0f, h * .92f), androidx.compose.ui.geometry.Offset(w * .7f, h * .1f), h * .1f)
        // the buildings stand up in 3D: a lit roof, a front wall and a shaded side wall, of different heights
        val wall = pal[5]
        fun shade(c: Color, k: Float) = Color(c.red * k, c.green * k, c.blue * k, 1f)
        for (i in 0..2) for (j in 0..1) {
            val x = w * (.08f + i * .17f); val y = h * (.12f + j * .24f); val bw = w * .11f; val bh = h * .12f
            val up = h * (.08f + .07f * ((i * 2 + j * 3) % 3))
            val dx = up * .55f
            val side = androidx.compose.ui.graphics.Path().apply { moveTo(x + bw, y + bh); lineTo(x + bw + dx, y + bh - up); lineTo(x + bw + dx, y - up); lineTo(x + bw, y); close() }
            drawPath(side, shade(wall, .68f))
            drawRect(shade(wall, .84f), androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Size(bw, bh))
            val roof = androidx.compose.ui.graphics.Path().apply { moveTo(x, y); lineTo(x + dx, y - up); lineTo(x + bw + dx, y - up); lineTo(x + bw, y); close() }
            drawPath(roof, Color(minOf(1f, wall.red + .06f), minOf(1f, wall.green + .06f), minOf(1f, wall.blue + .06f), 1f))
        }
    }
}

/** The stars, how many rated it and whether it is open: under the place's name, no source named. */
@Composable
internal fun PlaceRating(p: Place, ink: Color) {
    var det by remember(p) { mutableStateOf<MapProviders.Details?>(null) }
    LaunchedEffect(p) { det = MapProviders.details(p) ?: MapGoogleFree.details(p) }
    val g = MapGoogleWeb.of(p)
    if (g != null && g.rating > 0) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("%.1f ".format(g.rating), color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold); MapGoogleWeb.Stars(g.rating)
            if (g.count > 0) Text("  (%,d)".format(g.count), color = ink.copy(alpha = .75f), fontSize = 12.sp)
        }
        return
    }
    val d = det ?: return
    if (d.rating <= 0) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("★ " + "%.1f".format(d.rating), color = Color(0xFFF2B705), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        val bits = listOfNotNull(
            d.count.takeIf { it > 0 }?.let { "($it)" },
            d.status.ifBlank { null } ?: d.openNow?.let { if (it) tr("Open now", "Şu an açık") else tr("Closed now", "Şu an kapalı") })
        if (bits.isNotEmpty()) Text("  " + bits.joinToString("  ·  "), color = ink.copy(alpha = .75f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The place's Google side: stars and status, photos (a tap shows them large), reviews (all on a tap), hours, menu and the Google Maps page. */
@Composable
internal fun PlaceGoogle(p: Place, ink: Color, street: () -> Unit) {
    MapGoogleWeb.Reader(p)
    MapGoogleWeb.of(p)?.let { g -> MapGoogleWeb.Card(p, g, ink, street); return }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var det by remember(p) { mutableStateOf<MapProviders.Details?>(null) }
    LaunchedEffect(p) { det = MapProviders.details(p) ?: MapGoogleFree.details(p) }
    val d = det ?: return
    val small = ink.copy(alpha = .75f)
    fun open(u: String) = runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(u)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
    var viewer by remember(p) { mutableStateOf(-1) }
    var allReviews by remember(p) { mutableStateOf(false) }
    var showHours by remember(p) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (d.hours.isNotEmpty() || d.price.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
            val bits = listOfNotNull(d.price.ifBlank { null }, if (d.hours.isNotEmpty()) tr("Hours", "Saatler") else null)
            Text(bits.joinToString("  ·  "), color = small, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).let { m -> if (d.hours.isNotEmpty()) m.clickable { showHours = !showHours } else m })
            if (d.hours.isNotEmpty()) Box(Modifier.size(28.dp).clickable { showHours = !showHours }, contentAlignment = Alignment.Center) {
                PIcon(if (showHours) "up" else "down", small, 16.dp)
            }
        }
        if (showHours) d.hours.forEach { Text(it, color = ink, fontSize = 12.sp) }
        if (d.summary.isNotBlank()) Text(d.summary, color = small, fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        if (d.photos.isNotEmpty()) androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(d.photos.size) { i -> NetPhoto(d.photos[i], Modifier.size(width = 150.dp, height = 104.dp).clip(RoundedCornerShape(10.dp)).clickable { viewer = i }) }
        }
        val shown = if (allReviews) d.reviews else d.reviews.take(3)
        shown.forEach { (who, stars, text) ->
            Column {
                Text((if (who.isNotBlank()) "$who  " else "") + "★".repeat(stars.coerceIn(0, 5)), color = ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(text, color = small, fontSize = 12.sp, maxLines = if (allReviews) 12 else 4, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (d.reviews.size > 3) PChip(allReviews, tr("Reviews", "Yorumlar") + " (${d.reviews.size})") { allReviews = !allReviews }
            // Google gave the count but not the words: its own reviews page, in Google Maps
            if (d.reviews.isEmpty() && d.count > 0) PChip(false, tr("Reviews", "Yorumlar") + " (${d.count})") {
                open("https://www.google.com/maps/search/?api=1&query=" + java.net.URLEncoder.encode(p.name + " " + "%.5f,%.5f".format(Locale.US, p.lat, p.lon), "UTF-8"))
            }
            if (d.menu.isNotBlank()) PChip(false, tr("Menu", "Menü")) { open(d.menu) }
        }
    }
    if (viewer >= 0) PhotoViewer(d.photos, d.photos.map { bigPhoto(it) }, viewer) { viewer = -1 }
}

/**
 * A pinch let go while the map is still zooming carries on and slows down, like a fling: the zoom speed of the last moments
 * of the gesture is kept and eased out. MapLibre's own zoom fling is turned off so the two do not fight.
 */
private fun zoomGlide(m: MapLibreMap) {
    runCatching { m.uiSettings.isScaleVelocityAnimationEnabled = false }
    val samples = ArrayDeque<Pair<Long, Double>>()
    var gesture = false
    m.addOnCameraMoveStartedListener { reason ->
        gesture = reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE
        samples.clear()
    }
    m.addOnCameraMoveListener {
        if (!gesture) return@addOnCameraMoveListener
        samples.addLast(android.os.SystemClock.uptimeMillis() to m.cameraPosition.zoom)
        while (samples.size > 2 && samples.last().first - samples.first().first > 120) samples.removeFirst()
    }
    m.addOnCameraIdleListener {
        if (!gesture) return@addOnCameraIdleListener
        gesture = false
        val a = samples.firstOrNull() ?: return@addOnCameraIdleListener; val b = samples.last(); samples.clear()
        val dt = (b.first - a.first) / 1000.0
        if (dt <= 0.0 || android.os.SystemClock.uptimeMillis() - b.first > 150) return@addOnCameraIdleListener
        val v = (b.second - a.second) / dt   // zoom levels a second
        if (kotlin.math.abs(v) < 0.8) return@addOnCameraIdleListener
        val dz = (v * 0.35).coerceIn(-2.5, 2.5)
        val to = (m.cameraPosition.zoom + dz).coerceIn(m.minZoomLevel, m.maxZoomLevel)
        m.animateCamera(org.maplibre.android.camera.CameraUpdateFactory.zoomTo(to), 650)
    }
}

/** Shown while a start or a stop is being picked: which one, the person's own location (for a start), and a way back. */
@Composable
private fun Modifier.writeWhile(picking: String?): Modifier {
    val f = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(picking) { if (picking != null) { delay(120); runCatching { f.requestFocus() } } }
    return this.focusRequester(f)
}
@Composable
private fun PickBar(kind: String, ink: Color, glass: Color, shape: androidx.compose.ui.graphics.Shape, mine: () -> Unit, cancel: () -> Unit) {
    Row(Modifier.padding(top = 8.dp).fillMaxWidth().clip(shape).background(glass).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PIcon(if (kind == "start") "myLocation" else "location", T.accent, 20.dp)
        Text(if (kind == "start") tr("Start", "Başlangıç") else if (kind == "end") tr("Destination", "Varış") else tr("Stop", "Durak"), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (kind == "start") PChip(false, tr("My location", "Konumum")) { mine() }
        Box(Modifier.size(32.dp).clickable { cancel() }, contentAlignment = Alignment.Center) { PIcon("close", ink, 18.dp) }
    }
}

/** Pulse Watch's view of the navigation (its own function: MapsHub is near the JVM's method size). */
@Composable
private fun WatchNavBridge(navigating: Boolean, stepIdx: Int, me: Location?, route: Route?, place: Place?, start: (Route) -> Unit) {
    val ctx = LocalContext.current.applicationContext
    LaunchedEffect(navigating, stepIdx, me, route) {
        com.umutk.pulse.features.watch.MapWatch.publish(ctx, if (navigating) route else null, stepIdx, me?.latitude, me?.longitude, place?.name.orEmpty())
        if (route != null && !navigating && com.umutk.pulse.features.watch.MapWatch.autoStart) {
            com.umutk.pulse.features.watch.MapWatch.autoStart = false
            start(route)
        }
    }
    DisposableEffect(Unit) { onDispose { com.umutk.pulse.features.watch.MapWatch.stop(ctx) } }
}

/** The heading of the road ahead: from where the person is to about 35 m further along the route; null when they are off it. */
private fun ahead(r: Route, lat: Double, lon: Double, from: Int = 0): Double? {
    if (r.coords.size < 2) return null
    val kx = 111_320.0 * Math.cos(Math.toRadians(lat)); val ky = 110_540.0
    var best = Double.MAX_VALUE; var at = 0; var px = 0.0; var py = 0.0
    for (i in from.coerceIn(0, r.coords.size - 2) until r.coords.size - 1) {
        val ax = (r.coords[i][0] - lon) * kx; val ay = (r.coords[i][1] - lat) * ky
        val dx = (r.coords[i + 1][0] - lon) * kx - ax; val dy = (r.coords[i + 1][1] - lat) * ky - ay
        val l2 = dx * dx + dy * dy
        val t = if (l2 == 0.0) 0.0 else (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0)
        val d = Math.hypot(ax + dx * t, ay + dy * t)
        if (d < best) { best = d; at = i; px = ax + dx * t; py = ay + dy * t } else if (best < 60.0 && d > 800.0) break
    }
    if (best > 60.0) return if (from > 0) ahead(r, lat, lon) else null
    var x = px; var y = py; var left = 35.0; var i = at + 1
    while (i < r.coords.size) {
        val nx = (r.coords[i][0] - lon) * kx; val ny = (r.coords[i][1] - lat) * ky
        val seg = Math.hypot(nx - x, ny - y)
        if (seg >= left) { x += (nx - x) * left / seg; y += (ny - y) * left / seg; break }
        left -= seg; x = nx; y = ny; i++
    }
    if (Math.hypot(x - px, y - py) < 3.0) return null
    return (Math.toDegrees(Math.atan2(x - px, y - py)) + 360.0) % 360.0
}

/** A source of the map, or null while another style is just being put on (asking the old one then throws). */
private fun org.maplibre.android.maps.Style.srcOf(id: String) = if (isFullyLoaded) runCatching { getSource(id) }.getOrNull() else null
