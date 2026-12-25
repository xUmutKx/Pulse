package com.umutk.pulse.extras.maps

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A body of the solar system. [orbit] and [size] are its ring and its radius as they are drawn (the true ones would leave nothing to see); [l0] and [rate] give
 * where it stands round the sun: its mean longitude at the start of 2000 and the degrees it goes a day (JPL's approximate elements).
 */
internal class SBody(val en: String, val tk: String, val orbit: Double, val size: Double, val l0: Double, val rate: Double, val across: String, val far: String, val year: String, val day: String, val warm: String, val moons: String) { val name get() = tr(en, tk) }

/** Where the eye is among the planets: [x], [y] in the middle of the view, [s] dp to a unit; [at] is the one it is at. */
@Stable
internal class SpaceState {
    var on by mutableStateOf(false)
    var x by mutableDoubleStateOf(0.0); var y by mutableDoubleStateOf(0.0); var s by mutableDoubleStateOf(900.0)
    var at by mutableIntStateOf(EARTH); var told by mutableIntStateOf(-1)
    var lat by mutableDoubleStateOf(0.0); var lon by mutableDoubleStateOf(0.0)
    private var day = 0.0; private val px = DoubleArray(10); private val py = DoubleArray(10)
    init { place() }
    private fun place() {
        day = System.currentTimeMillis() / 86400000.0 - 10957.5
        for (i in ALL.indices) { val b = ALL[i]; val a = Math.toRadians(b.l0 + b.rate * day); px[i] = cos(a) * b.orbit; py[i] = sin(a) * b.orbit }
        // the moon goes round the Earth
        px[MOON] += px[EARTH]; py[MOON] += py[EARTH]
    }
    fun px(i: Int) = px[i]; fun py(i: Int) = py[i]
    /** A body's place in the view in dp from its middle (down is more) and its radius there: never so small that it is lost. */
    fun sx(i: Int) = (px[i] - x) * s; fun sy(i: Int) = -(py[i] - y) * TIP * s
    fun size(i: Int): Double { val r = ALL[i].size * s; val m = when (i) { 0 -> 15.0; 5, 6 -> 9.0; MOON -> 0.0; else -> 5.0 }; return sqrt(r * r + m * m) }
    /** Out from the globe of radius [r]. */
    fun from(r: Double, la: Double, lo: Double) { place(); at = EARTH; x = px[EARTH]; y = py[EARTH]; s = sqrt((r * r - 25.0).coerceAtLeast(100.0)) / ALL[EARTH].size; lat = la; lon = lo; told = -1; on = true }
    fun move(fx: Double, fy: Double, dx: Double, dy: Double, k: Double, wide: Float) {
        val least = wide / (2 * 7.6); val s1 = (s * k).coerceIn(least, 520 / ALL[if (at >= 0) at else 5].size)
        // the point under the fingers stays there; near a planet it is the planet that stays in the middle, and the fingers turn it
        val near = ((size(at.coerceAtLeast(0)) - 34) / 40).coerceIn(0.0, 1.0).let { if (at < 0) 0.0 else it }
        x += (fx / s - fx / s1) * (1 - near) - dx / s1 * (1 - near); y += (-fy / s + fy / s1) / TIP * (1 - near) + dy / s1 / TIP * (1 - near); s = s1
        if (near > 0) { x += (px[at] - x) * .25 * near; y += (py[at] - y) * .25 * near; val t = Math.toDegrees(1 / size(at)) * near; lon = ((lon - dx * t / cos(Math.toRadians(lat)).coerceAtLeast(.2) + 540) % 360 + 360) % 360 - 180; lat = (lat + dy * t).coerceIn(-85.0, 85.0) }
        else { var b = -1; var d = 1e9; for (i in ALL.indices) { val q = hypot(sx(i), sy(i)) - size(i); if (q < d) { d = q; b = i } }; if (b != at) { at = b; lat = 0.0; lon = 0.0 } }
        // all of it in view: the sun comes to the middle
        if (k < 1) { val e = ((least * 5 - s) / (least * 4)).coerceIn(0.0, 1.0); val q = k.pow(1.5 + 4 * e); if (e > 0) { x *= q; y *= q } }
        val m = 7.6; x = x.coerceIn(-m, m); y = y.coerceIn(-m, m)
    }
    fun hit(fx: Float, fy: Float): Int { var b = -1; var d = 1e9; for (i in ALL.indices) { if (i == MOON && s < 90) continue; val q = hypot(sx(i) - fx, sy(i) - fy); if (q < size(i).coerceAtLeast(26.0) && q / size(i).coerceAtLeast(12.0) < d) { d = q / size(i).coerceAtLeast(12.0); b = i } }; return b }
    /** Goes to [i]: out a little, over, and in until it fills the view. */
    suspend fun fly(i: Int) {
        val x0 = x; val y0 = y; val s0 = s; val s1 = (if (i == EARTH) 158.0 else if (i == 6) 105.0 else 160.0) / ALL[i].size; val far = hypot(px[i] - x0, py[i] - y0)
        val dip = if (far < .05) 0.0 else (ln(minOf(s0, s1) * far / 260)).coerceIn(0.0, 3.0); if (at != i) { lat = if (i == 6) 14.0 else 0.0; lon = 0.0 }; at = i
        Animatable(0f).animateTo(1f, tween((900 + 260 * dip + 60 * far).toInt().coerceAtMost(2200))) {
            val t = value.toDouble(); s = s0 * (s1 / s0).pow(t) * kotlin.math.exp(-dip * 4 * t * (1 - t))
            // over there while it is far out: the way is made even on the screen
            val e = t * t * (3 - 2 * t); x = x0 + (px[i] - x0) * e; y = y0 + (py[i] - y0) * e }
        x = px[i]; y = py[i]; s = s1
    }
    companion object {
        const val EARTH = 3; const val MOON = 9; const val TIP = .44
        val ALL = listOf(
            SBody("Sun", "Güneş", .0, .52, 0.0, .0, "1.392.700 km", "", "", "25 d", "5.500 °C", ""),
            SBody("Mercury", "Merkür", 1.0, .062, 252.25, 4.09233445, "4.879 km", "58 M km", "88 d", "59 d", "167 °C", "0"),
            SBody("Venus", "Venüs", 1.5, .118, 181.98, 1.60213034, "12.104 km", "108 M km", "225 d", "243 d", "464 °C", "0"),
            SBody("Earth", "Dünya", 2.15, .128, 100.46, .98560912, "12.742 km", "150 M km", "365 d", "24 h", "15 °C", "1"),
            SBody("Mars", "Mars", 2.85, .088, 355.45, .52402068, "6.779 km", "228 M km", "687 d", "24,6 h", "−65 °C", "2"),
            SBody("Jupiter", "Jüpiter", 3.95, .36, 34.40, .08308529, "139.820 km", "778 M km", "11,9 y", "9,9 h", "−110 °C", "97"),
            SBody("Saturn", "Satürn", 5.2, .27, 49.95, .03344414, "116.460 km", "1,43 B km", "29,5 y", "10,7 h", "−140 °C", "274"),
            SBody("Uranus", "Uranüs", 6.25, .19, 313.23, .01172834, "50.724 km", "2,87 B km", "84 y", "17,2 h", "−195 °C", "28"),
            SBody("Neptune", "Neptün", 7.1, .18, 304.88, .00598103, "49.244 km", "4,50 B km", "165 y", "16,1 h", "−200 °C", "16"),
            SBody("Moon", "Ay", .27, .040, 218.32, 13.17639648, "3.474 km", "384.400 km", "27,3 d", "27,3 d", "−20 °C", ""))
        /** The numbers above in the reader's language. */
        fun say(s: String): String { val u = s.replace(" M km", tr(" million km", " milyon km")).replace(" B km", tr(" billion km", " milyar km")).replace(Regex(" d$"), tr(" days", " gün")).replace(Regex(" h$"), tr(" hours", " saat")).replace(Regex(" y$"), tr(" years", " yıl"))
            return if (tr("en", "tr") == "tr") u else u.replace('.', '_').replace(',', '.').replace('_', ',') }
    }
}

/** The sun and the planets where they stand today, over the globe it comes from. [go] is told which one to fly to. */
@Composable
internal fun SpaceSky(sp: SpaceState, go: (Int) -> Unit) {
    val ctx = LocalContext.current; val density = LocalDensity.current.density; val text = rememberTextMeasurer(cacheSize = 24)
    val view = remember { GlobeView(ctx, SKY) }; var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { view.show(withContext(Dispatchers.IO) { EarthPictures.own(ctx) }); kotlinx.coroutines.delay(60); ready = true }
    val e = sp.size(SpaceState.EARTH); val seen = if (sp.at != SpaceState.EARTH) 1f else ((GlobeState.MIN - e) / 40).coerceIn(0.0, 1.0).toFloat()
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (ready) seen else 0f }) {
        AndroidView({ view }, Modifier.fillMaxSize(), update = { v ->
            // the ones further back first
            val o = SpaceState.ALL.indices.sortedByDescending { sp.py(it) }; val at = FloatArray(40); val li = FloatArray(30); val tu = FloatArray(20)
            o.forEachIndexed { n, i -> at[n * 4] = (sp.sx(i) * density).toFloat(); at[n * 4 + 1] = (-sp.sy(i) * density).toFloat(); at[n * 4 + 2] = (sp.size(i) * density).toFloat(); at[n * 4 + 3] = i.toFloat()
                val x = -sp.px(i); val y = -sp.py(i); val l = hypot(x, y).coerceAtLeast(.001); val a = x / l; val b = y / l * .44; val c = -y / l * .5 + .75; val q = sqrt(a * a + b * b + c * c)
                li[n * 3] = (a / q).toFloat(); li[n * 3 + 1] = (b / q).toFloat(); li[n * 3 + 2] = (c / q).toFloat()
                tu[n * 2] = Math.toRadians(if (i == sp.at) sp.lat else 0.0).toFloat(); tu[n * 2 + 1] = Math.toRadians(if (i == sp.at) sp.lon else i * 40.0).toFloat() }
            v.sky(GlobeView.Sky(at, li, tu, (sp.x * .05).toFloat(), (sp.y * .05).toFloat())) })
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height / 2); val s = (sp.s * density).toFloat()
            // the rings they go on: dashes that leave the bodies free
            for (i in 1..9) { if (i == SpaceState.MOON && sp.s < 90) continue; val b = SpaceState.ALL[i]; val mx = if (i == SpaceState.MOON) sp.px(3) else 0.0; val my = if (i == SpaceState.MOON) sp.py(3) else 0.0
                var last: Offset? = null; val n = (90 * sqrt((b.orbit * sp.s / 60).coerceIn(1.0, 40.0))).toInt()
                for (k in 0..n) { val a = 2 * PI * k / n; val x = mx + cos(a) * b.orbit; val y = my + sin(a) * b.orbit; val p = Offset(c.x + ((x - sp.x) * s).toFloat(), c.y - ((y - sp.y) * SpaceState.TIP * s).toFloat())
                    var free = p.x > -200 && p.x < size.width + 200 && p.y > -200 && p.y < size.height + 200
                    if (free) for (j in 0..9) { val r = (sp.size(j) * density * (if (j == 6) 2.3 else 1.03)).toFloat(); val dx = p.x - c.x - (sp.sx(j) * density).toFloat(); val dy = p.y - c.y - (sp.sy(j) * density).toFloat(); if (dx * dx + dy * dy < r * r) { free = false; break } }
                    val q = last; if (free && q != null) drawLine(Color.White.copy(alpha = if (i == sp.told) .5f else .17f), q, p, 1.dp.toPx()); last = if (free) p else null } }
            for (i in 0..9) { if (i == SpaceState.MOON && sp.s < 140 || sp.size(i) > 90) continue
                val p = Offset(c.x + (sp.sx(i) * density).toFloat(), c.y + (sp.sy(i) * density).toFloat()); if (p.x < 0 || p.x > size.width || p.y < 0 || p.y > size.height) continue
                val r = (sp.size(i) * density).toFloat(); if (i == sp.told) drawCircle(Color.White.copy(alpha = .8f), r * (if (i == 6) 2.3f else 1f) + 5.dp.toPx(), p, style = Stroke(1.4.dp.toPx()))
                val m = text.measure(SpaceState.ALL[i].name, TextStyle(Color.White.copy(alpha = .9f), 11.5.sp, FontWeight.Medium, shadow = Shadow(Color.Black, Offset(0f, 1f), 6f)))
                drawText(m, topLeft = Offset(p.x - m.size.width / 2f, p.y + r + 7.dp.toPx())) }
        }
        val i = if (sp.told >= 0) sp.told else if (sp.size(sp.at.coerceAtLeast(0)) > 90) sp.at else -1
        if (i >= 0) Box(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 128.dp, start = 16.dp, end = 16.dp)) { SpaceCard(SpaceState.ALL[i], sp.size(i) < 90) { go(i) } }
    }
}

/** What is known of a body, in the look that is on. */
@Composable
private fun SpaceCard(b: SBody, away: Boolean, go: () -> Unit) {
    val T = LocalWindowLook.current; val shape = RoundedCornerShape(if (T.material) 22.dp else T.radius)
    Column(Modifier.widthIn(max = 420.dp).fillMaxWidth().clip(shape).background(T.panel).border(1.dp, T.sub.copy(alpha = .25f), shape).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(b.name, color = T.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (away) Box(Modifier.clip(shape).background(T.accent).clickable(onClick = go).padding(horizontal = 16.dp, vertical = 8.dp)) { PIcon("location", if (T.accent.red * .3f + T.accent.green * .59f + T.accent.blue * .11f > .62f) Color.Black else Color.White, 20.dp) }
        }
        val l = listOf(tr("Across", "Çap") to b.across, (if (b.en == "Moon") tr("From Earth", "Dünya'ya") else tr("From the Sun", "Güneş'e")) to b.far, tr("Year", "Yıl") to b.year, tr("Day", "Gün") to b.day, tr("Heat", "Sıcaklık") to b.warm, tr("Moons", "Uydu") to b.moons).filter { it.second.isNotEmpty() }
        for (r in l.chunked(3)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { for ((k, v) in r) Column(Modifier.weight(1f)) { Text(k, color = T.sub, fontSize = 11.5.sp, maxLines = 1); Text(SpaceState.say(v), color = T.text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1) }; repeat(3 - r.size) { Box(Modifier.weight(1f)) } }
    }
}

/** Ten balls in one pass, their ground worked out from noise (only the Earth has a picture). */
private const val SKY = """precision highp float;
uniform vec2 uC; uniform vec2 uAt; uniform vec4 uB[10]; uniform vec3 uL[10]; uniform vec2 uT[10]; uniform sampler2D uDay; uniform sampler2D uAux;
float h2(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
float h3(vec3 p) { p = fract(p * vec3(.1031, .1030, .0973)); p += dot(p, p.yzx + 33.33); return fract((p.x + p.y) * p.z); }
float ns(vec3 p) { vec3 i = floor(p), f = fract(p); f = f * f * (3. - 2. * f);
  return mix(mix(mix(h3(i), h3(i + vec3(1,0,0)), f.x), mix(h3(i + vec3(0,1,0)), h3(i + vec3(1,1,0)), f.x), f.y), mix(mix(h3(i + vec3(0,0,1)), h3(i + vec3(1,0,1)), f.x), mix(h3(i + vec3(0,1,1)), h3(i + vec3(1,1,1)), f.x), f.y), f.z); }
float fb(vec3 p) { float a = .5, s = 0.; for (int i = 0; i < 5; i++) { s += a * ns(p); p = p * 2.03 + 7.1; a *= .5; } return s; }
// a bowl with a bright rim: craters of one size; x its height, y the rays round it
float cr(vec3 p, float k) { vec3 q = p * k, i = floor(q); float o = 0.; for (int x = 0; x < 2; x++) for (int y = 0; y < 2; y++) for (int z = 0; z < 2; z++) { vec3 c = i + floor(fract(q) - .5) + vec3(float(x), float(y), float(z)); float r = h3(c); if (r > .45) { vec3 m = c + .3 + .4 * vec3(h3(c + 3.1), h3(c + 5.7), h3(c + 9.3)); float d = length(q - m) / (.16 + .30 * fract(r * 17.)); o += smoothstep(1., .55, d) * -.55 + smoothstep(.30, 0., abs(d - 1.)) * .40; } } return o; }
vec3 ground(int k, vec3 m) {
  float la = m.y, f;
  if (k == 1 || k == 9) { f = fb(m * 3.); float c = cr(m, 3.5) + cr(m, 8.) * .7 + cr(m, 17.) * .5; vec3 b = k == 1 ? mix(vec3(.36, .33, .30), vec3(.62, .57, .52), f * 1.2) : mix(vec3(.34, .34, .36), vec3(.80, .79, .77), smoothstep(.36, .60, fb(m * 1.7 + 4.))); return b * (1. + c * .42) * (.82 + f * .4); }
  if (k == 2) { float w = fb(vec3(m.x * 1.4, la * 5. + abs(m.z) * 1.6, m.z * 1.4) + fb(m * 2.) * 1.4); return mix(vec3(.72, .50, .25), vec3(.98, .88, .66), smoothstep(.25, .75, w)); }
  if (k == 4) { f = fb(m * 2.2 + 1.7); float g = fb(m * 7.); vec3 b = mix(vec3(.36, .17, .10), vec3(.80, .42, .22), smoothstep(.34, .58, f)) * (.75 + g * .5) * (1. + .22 * cr(m, 6.)); float v = abs(la + .12 + .05 * sin(m.x * 6.)); b *= 1. - .42 * smoothstep(.03, 0., v - .02 * g) * smoothstep(.62, .85, m.z); return mix(b, vec3(.95, .94, .92), smoothstep(.86, .91, abs(la) + (g - .5) * .10 + (la > 0. ? .0 : -.02))); }
  if (k == 5) { float t = fb(vec3(m.x * 3., la * 9., m.z * 3.)); float y = la + (t - .5) * .055; float b = .5 + .5 * sin(y * 26. + 1.3 * sin(y * 9.)); vec3 c = mix(vec3(.62, .40, .26), vec3(.93, .86, .74), smoothstep(.2, .8, b)); c = mix(c, vec3(.80, .60, .42), smoothstep(.55, .9, fb(vec3(m.x * 6., la * 22., m.z * 6.)))); c = mix(c, vec3(.58, .52, .50), smoothstep(.72, .98, abs(la)));
    vec2 s = vec2(atan(m.x, m.z) - .5, la + .37) / vec2(.27, .105); float d = length(s); c = mix(c, vec3(.95, .90, .82), smoothstep(1.35, 1., d) * .8); return mix(c, mix(vec3(.74, .28, .16), vec3(.86, .46, .30), .5 + .5 * sin(d * 9. + atan(s.y, s.x) * 1.)), smoothstep(1.02, .86, d)); }
  if (k == 6) { float y = la + (fb(vec3(m.x * 2., la * 7., m.z * 2.)) - .5) * .03; float b = .5 + .5 * sin(y * 20. + sin(y * 7.)); return mix(vec3(.80, .66, .44), vec3(.96, .88, .69), b) * (1. - .22 * smoothstep(.7, 1., abs(la))); }
  if (k == 7) return mix(vec3(.56, .82, .86), vec3(.78, .93, .94), smoothstep(-.2, 1., la + (fb(m * 2.) - .5) * .2));
  f = fb(vec3(m.x * 2., la * 8., m.z * 2.)); vec3 b = mix(vec3(.13, .27, .72), vec3(.30, .52, .95), smoothstep(.3, .7, f)); b = mix(b, vec3(.06, .13, .42), smoothstep(1., .5, length(vec2(atan(m.x, m.z) + .4, la + .33) / vec2(.26, .12))) * .8); return mix(b, vec3(.92, .96, 1.), smoothstep(.66, .80, fb(vec3(m.x * 3., la * 26., m.z * 3.))) * .8);
}
// Saturn's rings: how much of them is at r balls from the middle
vec4 ring(float r) { float a = smoothstep(1.24, 1.30, r) * smoothstep(2.27, 2.22, r); a *= 1. - .92 * smoothstep(.035, .015, abs(r - 1.98)); float g = .55 + .45 * ns(vec3(r * 34., 1., 2.)); a *= (r < 1.52 ? .35 : r < 1.95 ? .95 : .72) * g; return vec4(mix(vec3(.62, .54, .42), vec3(.94, .86, .71), g), a); }
void main() {
  vec2 px = gl_FragCoord.xy - uC; vec3 c = vec3(0.); vec2 g = px / 34. + uAt * 9. + 40.; vec2 id = floor(g); float s = h2(id);
  if (s > .80) { vec2 o = fract(g) - .2 - .6 * vec2(h2(id + 7.), h2(id + 13.)); c = mix(vec3(.72, .82, 1.), vec3(1., .90, .76), h2(id + 3.)) * smoothstep(.075 * s, 0., length(o)) * (s - .78) * 4.6; }
  for (int i = 0; i < 10; i++) {
    vec4 b = uB[i]; if (b.z < .5) continue; vec2 p = (px - b.xy) / b.z; float q = dot(p, p); float far = b.w < .5 ? 90. : b.w > 5.5 && b.w < 6.5 ? 6. : 1.7; if (q > far) continue; float d = sqrt(q), e = 1.5 / b.z; int k = int(b.w + .5);
    if (k == 0) { c += vec3(1., .62, .22) * exp(-max(d - 1., 0.) * 2.6) * .75 + vec3(1., .35, .08) * exp(-max(d - 1., 0.) * .75) * .22 * smoothstep(9.4, 5., d); }
    vec4 rg = vec4(0.); bool front = false; float cr0 = 1., sr0 = 0.;
    float cl = cos(uT[i].x), sl = sin(uT[i].x);
    if (k == 6) { cr0 = .94; sr0 = .342; vec2 o = vec2(p.x * cr0 + p.y * sr0, p.y * cr0 - p.x * sr0); float op = sin(uT[i].x + .30); op = abs(op) < .05 ? .05 : op; float r = length(vec2(o.x, o.y / op)); rg = ring(r); front = o.y * op < 0.; if (!front || d > 1.) c = mix(c, rg.rgb * .95, rg.a * (front ? 1. : 1.)); }
    if (d > 1. - e && (k == 3 || k == 2 || k == 8)) c += (k == 2 ? vec3(1., .8, .5) : vec3(.30, .60, 1.)) * exp(-max(d - 1., 0.) * 24.) * .6;
    if (d < 1. + e) {
      float z = sqrt(max(1. - q, 0.)); vec3 n = vec3(p, z); if (k == 6) { n.xy = vec2(p.x * cr0 + p.y * sr0, p.y * cr0 - p.x * sr0); float a = .30; cl = cos(uT[i].x + a); sl = sin(uT[i].x + a); }
      vec3 m = vec3(n.x, n.y * cl + n.z * sl, n.z * cl - n.y * sl); float co = cos(uT[i].y), so = sin(uT[i].y); vec3 w = vec3(m.x * co + m.z * so, m.y, m.z * co - m.x * so); vec3 lit;
      if (k == 0) { float f = fb(w * 7. + fb(w * 3.) * 2.); lit = mix(vec3(1., .42, .06), vec3(1., .93, .58), smoothstep(.22, .72, f)) * (.72 + .55 * z); }
      else { vec3 t;
        if (k == 3) { vec2 u = vec2(atan(w.x, w.z) / 6.2831853 + .5, .5 - asin(clamp(w.y, -1., 1.)) / 3.1415927); t = pow(texture2D(uDay, u).rgb, vec3(.86)) * 1.12; t = mix(t, vec3(.96, .98, 1.), texture2D(uAux, u).g * .75); }
        else t = ground(k, w);
        float l = dot(vec3(p, z), uL[i]); lit = t * (.10 + 1.02 * smoothstep(-.10, .95, l));
        if (k == 6) { float sh = ring(length(vec2(n.x + uL[i].x * .3, (n.y + .20) / .36))).a; if (n.y > -.2 && n.y < .3) lit *= 1. - .35 * sh * smoothstep(.0, .2, l); }
        vec3 air = k == 3 ? vec3(.42, .70, 1.) : k == 2 ? vec3(1., .86, .6) : k == 4 ? vec3(.95, .62, .45) : k == 7 ? vec3(.7, .95, 1.) : k == 8 ? vec3(.4, .6, 1.) : vec3(0.); lit = mix(lit, air, pow(1. - z, 3.2) * (.12 + .45 * max(l, 0.)) * step(.01, air.b)); }
      float a = 1. - smoothstep(1. - e, 1. + e, d); c = mix(c, lit, a); if (front) c = mix(c, rg.rgb, rg.a); }
  }
  gl_FragColor = vec4(c, 1.);
}
"""
