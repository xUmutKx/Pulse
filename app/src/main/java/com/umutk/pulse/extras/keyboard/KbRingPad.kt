package com.umutk.pulse.extras.keyboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * The ring keypad: nine digit keys (and 0) like the old phone, but each key's letters stand in a circle around its digit, on its
 * four sides and four corners. A swipe from the key towards a letter types that letter (down too); a tap types the digit.
 */
object RingPad {
    /** The eight directions, clockwise from the top; index 0 = n. */
    val DIRS = listOf("n", "ne", "e", "se", "s", "sw", "w", "nw")

    /** The keys in rows: the digit and its letters, for [lang]. */
    fun rows(lang: String): List<List<Pair<String, String>>> {
        val tr = lang.startsWith("tr")
        val k = if (tr) listOf(".,?!'-", "abcç", "defg", "ğhıi", "jklm", "noöp", "qrsş", "tuüv", "wxyz")
        else listOf(".,?!'-", "abc", "def", "ghi", "jkl", "mno", "pqrs", "tuv", "wxyz")
        return (0 until 3).map { r -> (0 until 3).map { c -> val i = r * 3 + c; "${i + 1}" to k[i] } }
    }

    /** The bottom-middle key: 0 with a few signs around it. */
    const val ZERO = "@#&*()+="

    /** Which directions the [n] letters of a key take: a few letters keep to the top and sides, more go all the way around. */
    fun slots(n: Int): List<Int> = when (n) {
        1 -> listOf(0)
        2 -> listOf(6, 2)
        3 -> listOf(6, 0, 2)
        4 -> listOf(6, 0, 2, 4)
        5 -> listOf(6, 7, 0, 1, 2)
        6 -> listOf(6, 7, 0, 1, 2, 4)
        7 -> listOf(6, 7, 0, 1, 2, 3, 5)
        else -> listOf(6, 7, 0, 1, 2, 3, 4, 5)
    }

    /** The letter a swipe at [angleDeg] (0 = up, clockwise) picks: the slot it points at, or the nearest one that has a letter. */
    fun pick(letters: String, angleDeg: Float): Char? {
        if (letters.isEmpty()) return null
        val sl = slots(letters.length)
        var best = 0; var bestD = 999f
        sl.forEachIndexed { i, s ->
            val a = s * 45f
            var d = kotlin.math.abs(angleDeg - a) % 360f
            if (d > 180f) d = 360f - d
            if (d < bestD) { bestD = d; best = i }
        }
        return letters.getOrNull(best)
    }
}

/** One ring key: the digit in the middle, its letters in a circle around it; the letter the finger points at lights while it moves. */
@Composable
fun RowScope.RingKey(th: KbTheme, st: KbState, act: KbActions, digit: String, letters: String, keyH: Dp, w: Float = 1f) {
    var lit by remember { mutableIntStateOf(-1) }
    val sl = RingPad.slots(letters.length.coerceAtMost(8))
    val upper = st.shift > 0
    Box(
        Modifier.weight(w).height(keyH).padding(horizontal = 3.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(th.radius.dp)).background(th.key)
            .pointerInput(letters) {
                awaitEachGesture {
                    val d = awaitFirstDown(requireUnconsumed = false)
                    // held: the keyboard's own swipe-down-to-close keeps away, a downward swipe here is a letter
                    st.ringHeld = true
                    val far = 16.dp.toPx()
                    var end = d.position
                    try {
                        while (true) {
                            val ev = awaitPointerEvent()
                            val c = ev.changes.firstOrNull { it.id == d.id } ?: break
                            end = c.position
                            c.consume()
                            if (!c.pressed) break
                            val dx = c.position.x - d.position.x; val dy = c.position.y - d.position.y
                            lit = if (hypot(dx, dy) > far) {
                                val ch = RingPad.pick(letters, ang(dx, dy))
                                letters.indexOf(ch ?: ' ')
                            } else -1
                        }
                        val dx = end.x - d.position.x; val dy = end.y - d.position.y
                        if (hypot(dx, dy) > far) {
                            RingPad.pick(letters, ang(dx, dy))?.let { ch -> act.type(if (upper) ch.uppercase() else ch.toString()) }
                        } else act.type(digit)
                    } finally {
                        lit = -1
                        st.ringHeld = false
                    }
                }
            },
    ) {
        val ring = th.sub.copy(alpha = .25f)
        Canvas(Modifier.fillMaxSize()) {
            val r = minOf(size.width, size.height) * .36f
            drawCircle(ring, r, center, style = Stroke(1.dp.toPx()))
        }
        Text(digit, color = th.text, fontSize = 20.sp, fontWeight = FontWeight.Medium, modifier = Modifier.align(BiasAlignment(0f, 0f)))
        letters.take(8).forEachIndexed { i, ch ->
            val a = Math.toRadians(sl[i] * 45.0)
            val on = i == lit
            Text(
                if (upper) ch.uppercase() else ch.toString(),
                color = if (on) th.accent else th.sub,
                fontSize = if (on) 17.sp else 13.sp,
                fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.align(BiasAlignment((sin(a) * .74).toFloat(), (-cos(a) * .80).toFloat())),
            )
        }
    }
}

/** The angle of a move, 0 = up, clockwise, in degrees 0..360. */
private fun ang(dx: Float, dy: Float): Float {
    val a = Math.toDegrees(atan2(dx.toDouble(), (-dy).toDouble())).toFloat()
    return (a + 360f) % 360f
}
