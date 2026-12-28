package com.umutk.pulse.extras.maps

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLConnection
import java.net.URLStreamHandler
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** The transit sheet against a stand-in for the operator's site: fresh places, one stale, all stale, a refusal. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "tr-w400dp-h860dp-night-xhdpi")
class TekulasLiveTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val c: Context get() = RuntimeEnvironment.getApplication()

    companion object {
        @Volatile var mode = "live"; val asks = java.util.concurrent.atomic.AtomicInteger(); private val t0 = System.currentTimeMillis()
        fun utc(t: Long) = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.000'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(t)
        private fun bus(p: String, lat: Double, lon: Double, date: Long) = "{\"plate\":\"$p\",\"latitude\":\"$lat\",\"longitude\":\"$lon\",\"speed\":20,\"date\":\"${utc(date)}\"}"
        fun answer(path: String, body: String): Pair<Int, String> {
            val now = System.currentTimeMillis()
            if ("tekulas_get_bus_locations" in body) { asks.incrementAndGet(); val k = (now - t0) / 1000 * 0.0001
                return when (mode) {
                    "live" -> 200 to "{\"success\":true,\"data\":{\"data\":[${bus("59 A 1", 40.97 + k, 27.50, now - 4_000)},${bus("59 A 2", 40.99 - k, 27.52, now - 6_000)},${bus("59 A 3", 40.98, 27.51, now - 50 * 60_000)}]}}"
                    "old" -> 200 to "{\"success\":true,\"data\":{\"data\":[${bus("59 A 3", 40.98, 27.51, t0 - 50 * 60_000)}]}}"
                    else -> 429 to ""
                } }
            if ("tekulas_guzergah_data" in body) { val s = (0..4).joinToString(",") { "{\"name\":\"Durak ${it + 1}\",\"lat\":${40.97 + it * .005},\"lng\":${27.50 + it * .005}}" }; val p = (0..4).joinToString(",") { "[${40.97 + it * .005},${27.50 + it * .005}]" }
                val d = "{\"stops\":[$s],\"path\":[$p]}"; return 200 to "{\"success\":true,\"data\":{\"gidis\":$d,\"donus\":$d,\"gidisLabel\":\"Durak 1 → Durak 5\",\"donusLabel\":\"Durak 5 → Durak 1\"}}" }
            if (path.trimEnd('/').endsWith("/ulasim")) return 200 to "<a class=\"tekulas-line\" data-line-no=\"7\" data-line-name=\"32 - DENEME HATTI\"></a>"
            if ("/ulasim/7" in path) return 200 to "<div data-line-code=\"T32\"></div><script id=\"tekulas-data\" type=\"application/json\">{}</script>"
            return 404 to ""
        }
        init { runCatching { URL.setURLStreamHandlerFactory { p -> if (p != "https") null else object : URLStreamHandler() { override fun openConnection(u: URL): URLConnection =
            object : HttpURLConnection(u) {
                private val out = ByteArrayOutputStream(); private var got: Pair<Int, String>? = null
                private fun go(): Pair<Int, String> { if (u.host != "www.tekulas.com.tr") throw java.net.UnknownHostException(u.host); return got ?: answer(u.path, out.toString()).also { got = it } }
                override fun connect() {}; override fun disconnect() {}; override fun usingProxy() = false
                override fun getOutputStream() = out; override fun getResponseCode() = go().first
                override fun getHeaderField(n: String?): String? = null
                override fun getInputStream() = go().let { if (it.first >= 400) throw java.io.IOException("HTTP ${it.first}") else ByteArrayInputStream(it.second.toByteArray()) }
            } } } }.onFailure { println("LIVE factory $it") } }
    }

    private fun words(): String { val o = ArrayList<String>(); fun go(n: SemanticsNode) { n.config.getOrNull(SemanticsProperties.Text)?.forEach { o += it.text }; n.children.forEach(::go) }; rule.onAllNodes(isRoot()).fetchSemanticsNodes().forEach(::go); return o.filter { it.isNotBlank() }.joinToString(" | ").take(700) }
    private fun step() { rule.mainClock.advanceTimeBy(100); shadowOf(android.os.Looper.getMainLooper()).idle(); Thread.sleep(50) }
    private fun until(t: String, s: Int = 45) { val end = System.currentTimeMillis() + s * 1000; while (t !in words()) { if (System.currentTimeMillis() > end) { shot("missing"); fail("no \"$t\" on: ${words()}") }; step() } ; repeat(3) { step() } }
    private fun shot(name: String) { val v: View = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); rule.runOnUiThread { v.draw(Canvas(b)) }
        File("build/shots").mkdirs(); File("build/shots/$name.jpg").outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 80, it) } }

    @Test fun sheet() {
        rule.mainClock.autoAdvance = false
        rule.setContent { Box(Modifier.fillMaxSize().background(Color(0xFF2A3038)), contentAlignment = Alignment.BottomCenter) { TransitSheet(null, null, true) {} } }
        until("DENEME HATTI"); rule.onAllNodes(hasText("DENEME HATTI", substring = true))[0].performTouchInput { click() }
        until("2 araç canlı"); println("LIVE 1 ${words()}"); assertTrue("1 canlı değil" in words()); shot("1-canli")
        // the refresh button stands left of the close button: a tap asks again, held down the line's page opens
        val y = rule.onAllNodes(hasText("DENEME HATTI", substring = true), useUnmergedTree = true)[0].fetchSemanticsNode().boundsInRoot.center.y; val at = androidx.compose.ui.geometry.Offset(664f, y)
        val n0 = asks.get(); Thread.sleep(2_500); rule.onAllNodes(isRoot())[0].performTouchInput { click(at) }; repeat(20) { step() }; println("LIVE tap $n0 -> ${asks.get()}"); assertTrue(asks.get() > n0); assertNull(shadowOf(rule.activity).nextStartedActivity)
        rule.onAllNodes(isRoot())[0].performTouchInput { longClick(at) }; repeat(5) { step() }; val i = shadowOf(rule.activity).nextStartedActivity; println("LIVE held ${i?.data}"); assertEquals("https://www.tekulas.com.tr/ulasim/7/", i?.data.toString())
        mode = "old"; until("Canlı değil"); println("LIVE 2 ${words()}"); assertTrue("daha yenisini göndermiyor" in words()); assertFalse("araç canlı" in words()); shot("2-eski")
        mode = "refuse"; until("istek sınırı koydu"); println("LIVE 3 ${words()}"); shot("3-sinir")
        val n = asks.get(); repeat(150) { step() }; println("LIVE asks $n then ${asks.get()}"); assertTrue(asks.get() <= n + 1)
    }

    @Test fun rows() {
        val now = System.currentTimeMillis()
        fun v(at: Long, here: Long = now) = Tekulas.Vehicle("x$at", 40.98, 27.51, 0f, 0, at, told = at, here = here)
        rule.setContent { Column(Modifier.fillMaxSize().background(Color.Black).padding(16.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            val w = Color(0xFFEDEDED); val s = Color(0xFF9AA0A6); val ok = LiveFeed.State(LiveFeed.Why.FINE); val live = v(now - 9_000); val still = v(now - 9_000, now - 400_000); val old = v(now - 55 * 60_000)
            LiveRowAt(listOf(live, v(now - 20_000), v(now - 21_000)), ok, "Tekulaş", w, s, 8, now); LiveRowAt(listOf(live, still, old), ok, "Tekulaş", w, s, 3, now)
            LiveRowAt(listOf(still), ok, "Tekulaş", w, s, 5, now); LiveRowAt(listOf(old), ok, "Tekulaş", w, s, 5, now); LiveRowAt(emptyList(), ok, "Tekulaş", w, s, 5, now)
            LiveRowAt(listOf(old), LiveFeed.State(LiveFeed.Why.REFUSED, now + 30_000, 429), "Tekulaş", w, s, 5, now); LiveRowAt(listOf(old), LiveFeed.State(LiveFeed.Why.REFUSED, now + 600_000, 403), "Tekulaş", w, s, 5, now)
            LiveRowAt(emptyList(), LiveFeed.State(LiveFeed.Why.DOWN, now + 10_000), "Tekulaş", w, s, 5, now); LiveRowAt(listOf(live), LiveFeed.State(LiveFeed.Why.OFFLINE), "İETT", w, s, 5, now)
        } }
        rule.waitForIdle(); println("LIVE rows ${words()}"); shot("0-satirlar")
    }
}
