package com.umutk.pulse.extras.maps
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.*
internal class RawBuilding(val ring: DoubleArray, val holes: List<DoubleArray>, val height: Double, val min: Double, val outline: Boolean)
@Composable fun MapGlyph(kind: String, tint: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {}
@Composable fun LineBadge(a: String, b: String, tekirdag: Boolean) {}
object StopArrivals { class Coming(val line: String, val toward: String, val minutes: Int, val stops: Int); suspend fun at(c: android.content.Context, a: Double, b: Double): List<Coming>? = null }
object Tekulas { class TLine(val id: String, val short: String, val kind: String, val name: String); class V(val plate: String, val lat: Double, val lon: Double, val at: Long, val known: Boolean = false, val heading: Float = 0f); class D(val code: String?); class S(val name: String, val lat: Double, val lon: Double); class TDir(val stops: List<S>, val label: String, val path: List<DoubleArray>); class R(val go: TDir, val back: TDir) { fun dir(i: Int) = go }
 fun inArea(a: Double, b: Double) = true; fun init(c: android.content.Context) {}; fun linesAt(a: Double, b: Double, r: Double): List<Pair<TLine, Int>> = emptyList(); fun detail(l: TLine): D? = null; fun live(c: String): List<V> = emptyList(); fun route(l: TLine): R? = null; fun m(a: Double, b: Double, c: Double, d: Double) = 0.0; fun nextTimes(d: D?, i: Int, n: Int): List<String> = emptyList() }
