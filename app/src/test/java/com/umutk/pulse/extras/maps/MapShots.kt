package com.umutk.pulse.extras.maps

import android.graphics.Bitmap
import android.location.Location
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.umutk.pulse.LookHost
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private const val LAND = "tr-rTR-w882dp-h378dp-land-notnight-420dpi"
private const val PORT = "tr-rTR-w411dp-h860dp-port-notnight-420dpi"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = LAND)
class MapShots {
    @get:Rule val rule = createComposeRule()
    private val c get() = RuntimeEnvironment.getApplication()

    @Before fun clean() { MapShot.hold = NavHold(); MapShot.ask = null; MapShot.panel = null
        java.util.Locale.setDefault(java.util.Locale("tr", "TR"))
        MapShot.me = Location("gps").apply { latitude = 40.9915; longitude = 27.5783; accuracy = 12f; time = System.currentTimeMillis(); speed = 1.2f }
        StreetPick.set(c, "google") }

    private fun way(p: Pair<Place, Route>, profile: String) { c.getSharedPreferences("maps", 0).edit().putString("profile_v2", profile).commit(); MapShot.hold.place = p.first; MapShot.hold.route = p.second; MapShot.ask = p.first }
    private fun open() { rule.mainClock.autoAdvance = false; rule.setContent { LookHost(lookId = "amoled") { MapsHub {} } }; go() }
    private fun go(ms: Long = 1500) { rule.mainClock.advanceTimeBy(ms); rule.waitForIdle(); rule.mainClock.advanceTimeBy(500) }
    private fun shot(name: String, root: Int = 0) {
        val v = (rule.onAllNodes(isRoot())[root].fetchSemanticsNode().root as androidx.compose.ui.platform.ViewRootForTest).view
        val img = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().runOnMainSync { v.draw(android.graphics.Canvas(img)) }; val dir = File("build/shots").apply { mkdirs() }
        val soft = img.copy(Bitmap.Config.ARGB_8888, false); val w = minOf(1500, soft.width)
        File(dir, "$name.jpg").outputStream().use { Bitmap.createScaledBitmap(soft, w, soft.height * w / soft.width, true).compress(Bitmap.CompressFormat.JPEG, 82, it) }
    }
    private fun drag(x: Float, y: Float, by: Float) { rule.onAllNodes(isRoot()).onFirst().performTouchInput { val d = density; down(Offset(x * d, y * d)); repeat(12) { moveBy(Offset(0f, by * d / 12)); advanceEventTime(16) }; up() }; go() }
    private fun tap(x: Float, y: Float) { rule.onAllNodes(isRoot()).onFirst().performTouchInput { val d = density; down(Offset(x * d, y * d)); advanceEventTime(60); up() }; go(700) }

    @Test fun landWalk() { way(MapShot.walk(), "foot"); open(); shot("yatay-1-rota")
        // pulled down on its name, not on the bar: it goes to its foot, and Start is still there
        drag(90f, 140f, 120f); shot("yatay-2-rota-indirilmis")
        rule.onAllNodesWithText("Başlat").onFirst().performClick(); go(); assertEquals(true, MapShot.hold.on); shot("yatay-3-yolda") }
    @Test fun landWalkBack() { way(MapShot.walk(), "foot"); open(); drag(90f, 140f, 120f); drag(90f, 345f, -80f); rule.onAllNodesWithText("Başlat").onFirst().performClick(); go(); assertEquals(true, MapShot.hold.on) }
    @Test fun landRide() { way(MapShot.ride(), "transit"); open(); shot("yatay-4-toplu-tasima") }
    private fun side(x: Float, y: Float, by: Float) { rule.onAllNodes(isRoot()).onFirst().performTouchInput { val d = density; down(Offset(x * d, y * d)); repeat(12) { moveBy(Offset(by * d / 12, 0f)); advanceEventTime(16) }; up() }; go() }
    private fun gone(what: String) { assertEquals(what, 0, MapDock.side); assertEquals(what, true, MapDock.wide) }
    private fun back(what: String) { assertEquals(what, true, MapDock.side > 300) }
    @Test fun landSlide() { way(MapShot.walk(), "foot"); open(); back("open"); side(90f, 140f, -160f); gone("name"); shot("yatay-10-panel-kenarda")
        tap(10f, 336f); back("tab tapped"); shot("yatay-11-panel-geri")
        side(110f, 210f, -160f); gone("ways"); side(8f, 336f, 120f); back("tab pulled")
        side(90f, 140f, -20f); back("short pull"); tap(343f, 336f); gone("tab shuts"); tap(10f, 336f); back("again")
        drag(90f, 140f, 120f); side(90f, 345f, -160f); gone("lowered"); tap(10f, 336f); back("lowered back")
        rule.onAllNodesWithText("Başlat").onFirst().performClick(); go(); assertEquals(true, MapShot.hold.on); side(60f, 345f, -160f); gone("on the way"); shot("yatay-12-yolda-kenarda") }
    @Test fun landSearchSlide() { open(); side(200f, 35f, -160f); gone("search"); shot("yatay-13-arama-kenarda"); tap(10f, 336f); back("search back") }
    @Test fun landScroll() { way(MapShot.walk(9), "foot"); open(); drag(90f, 280f, -170f); shot("yatay-14-liste-kaydi"); back("still there"); drag(90f, 220f, 110f); drag(90f, 220f, 110f); drag(90f, 220f, 110f); shot("yatay-15-liste-basta") }
    @Test fun landRideSlide() { way(MapShot.ride(), "transit"); open(); drag(90f, 280f, -120f); shot("yatay-16-toplu-kaydi"); side(90f, 280f, -160f); gone("ride") }
    @Test fun landLayersShut() { MapShot.panel = "layers"; open(); assertEquals(1, rule.onAllNodesWithText("Harita").fetchSemanticsNodes().size); side(300f, 30f, -160f); assertEquals(0, rule.onAllNodesWithText("Harita").fetchSemanticsNodes().size) }
    @Test fun landPlace() { MapShot.hold.place = MapShot.walk().first; open(); shot("yatay-5-yer") }
    @Test fun landSearch() { open(); shot("yatay-6-arama")
        // the tools and the little person stand at the right
        rule.onAllNodes(isRoot()).onFirst().performTouchInput { val d = density; down(Offset(width - 33 * d, 116 * d)); advanceEventTime(60); up() }; go(700)
        shot("yatay-7-dugmeler") }
    @Test fun landLayers() { MapShot.panel = "layers"; open(); shot("yatay-9-katmanlar", 0) }
    @Test fun landStreet() { open(); rule.onAllNodes(isRoot()).onFirst().performTouchInput { val d = density; down(Offset(width - 33 * d, height / 2f - 27 * d)); moveBy(Offset(7 * d, 0f)); advanceEventTime(60); up() }; go(700)
        shot("yatay-8-sokak-kaynagi", rule.onAllNodes(isRoot()).fetchSemanticsNodes().size - 1)
        rule.onAllNodesWithText("Oyun").onLast().performClick(); go(700); assertEquals("game", StreetPick.get(c)); shot("yatay-9-kaynak-oyun") }
    @Test @Config(qualifiers = PORT) fun portWalk() { way(MapShot.walk(), "foot"); open(); shot("dikey-1-rota"); rule.onAllNodesWithText("Başlat").onFirst().performClick(); go(); shot("dikey-2-yolda") }
    @Test @Config(qualifiers = PORT) fun portPlace() { MapShot.hold.place = MapShot.walk().first; open(); shot("dikey-3-yer") }
    @Test @Config(qualifiers = PORT) fun portSearch() { open(); shot("dikey-4-arama") }
    @Test @Config(qualifiers = PORT) fun portRide() { way(MapShot.ride(), "transit"); open(); shot("dikey-5-toplu-tasima") }

    /** The street's small map, beside the tiles that a test cannot count on. */
    @Test fun mini() { rule.mainClock.autoAdvance = false; rule.setContent { StreetMini(41.0369, 28.985, 120f, androidx.compose.ui.Modifier) }; go(); shot("kucuk-harita") }
    /** Real answers for public addresses of the shape one writes on an envelope. */
    @Test fun addresses() { for (q in listOf("Caferağa Mahallesi, Moda Caddesi, No: 35", "Caferağa Mahallesi, Moda Caddesi, Yıldız Apt. No: 35 Kadıköy", "Cihannüma Mahallesi, Barbaros Bulvarı, Deniz Apt. No: 35", "Kızılay Mahallesi, Atatürk Bulvarı No 71 Çankaya Ankara", "Hürriyet Mahallesi, Atatürk Caddesi, No: 5, Süleymanpaşa")) {
        val p = TrAddress.parse(q)!!; val l = kotlinx.coroutines.runBlocking { runCatching { TrAddress.find(p, 40.99, 29.02) }.getOrElse { println("@@ADR ERR $it"); emptyList() } }
        println("@@ADR $q"); l.forEach { println("@@ADR    ${it.name} | ${it.detail} | ${it.lat},${it.lon}") } } }
}
