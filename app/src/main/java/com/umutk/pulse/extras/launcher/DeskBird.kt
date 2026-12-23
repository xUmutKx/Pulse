package com.umutk.pulse.extras.launcher

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** One kind of bird: its colours (lit side, shaded side), its beak and tail, and its voice. */
internal class BirdKind(
    val id: String, val en: String, val trName: String,
    val body: Long, val light: Long, val belly: Long, val head: Long, val wing: Long, val wingLight: Long, val tail: Long, val beak: Long, val leg: Long, val eye: Long,
    val cheek: Long = 0, val cap: Long = 0, val bib: Long = 0, val bar: Long = 0, val breast: Long = 0,
    val crest: Boolean = false, val longTail: Boolean = false, val beakShape: String = "", val rim: Boolean = false,
    /** The song: notes of (from Hz, to Hz, milliseconds, pause after, loudness of the harmonics). */
    val song: List<FloatArray>,
)

/** The bird of the Kali desktop: a decoration that lives on the panel. It sits, looks around, hops, eats seeds, sings and flies; it does nothing else. */
internal object DeskBird {
    private fun n(a: Number, b: Number, ms: Number, gap: Number = 40, h: Number = .2) = floatArrayOf(a.toFloat(), b.toFloat(), ms.toFloat(), gap.toFloat(), h.toFloat())

    val KINDS = listOf(
        BirdKind("raven", "Raven", "Kuzgun", 0xFF1D212B, 0xFF52648A, 0xFF181B23, 0xFF20242F, 0xFF12151C, 0xFF39507E, 0xFF12151E, 0xFF3A3E48, 0xFF454955, 0xFFF2C14A, rim = true,
            song = listOf(n(760, 620, 170, 90, 1.0), n(740, 590, 190, 60, 1.0))),
        BirdKind("sparrow", "Sparrow", "Serçe", 0xFFA98662, 0xFFD9BD99, 0xFFE3D6C2, 0xFF8A5A34, 0xFF7A4F2E, 0xFFB98A5C, 0xFF5B3D26, 0xFF5A4A3C, 0xFFC08A6A, 0xFF1A120C,
            cheek = 0xFFEADFCE, cap = 0xFF6F7076, bib = 0xFF2B2320, bar = 0xFFF0E6D4, song = listOf(n(3900, 5200, 55, 70), n(5000, 3600, 60, 110), n(4100, 5300, 50, 60), n(5100, 3900, 60))),
        BirdKind("robin", "Robin", "Kızılgerdan", 0xFF7D6A4F, 0xFFA8916F, 0xFFEFE8DC, 0xFFE2662A, 0xFF5F4F39, 0xFF8E7756, 0xFF4D402F, 0xFF4A3D31, 0xFF9A6A4A, 0xFF120C08,
            cap = 0xFF7A674C, breast = 0xFFE8702C, song = listOf(n(3000, 4200, 110), n(4300, 3500, 80), n(5200, 5000, 60, 30), n(5000, 5300, 60, 30), n(4200, 2700, 180))),
        BirdKind("bluetit", "Blue tit", "Mavi baştankara", 0xFF7FA04A, 0xFFB7CF6A, 0xFFF3D64A, 0xFFF4F6F2, 0xFF2F6FB4, 0xFF6FB1E6, 0xFF2B62A0, 0xFF333A44, 0xFF5A6A80, 0xFF0D1118,
            cap = 0xFF2F7FCE, bib = 0xFF1B2A44, bar = 0xFFFFFFFF, song = listOf(n(6800, 6600, 90, 40), n(6700, 6500, 90, 40), n(5000, 4900, 45, 18), n(5000, 4900, 45, 18), n(5000, 4900, 45, 18), n(5000, 4800, 45))),
        BirdKind("canary", "Canary", "Kanarya", 0xFFF1C522, 0xFFFFE97A, 0xFFFFE678, 0xFFF8D337, 0xFFD59F12, 0xFFF7D451, 0xFFC08D0E, 0xFFE8A98A, 0xFFE0A184, 0xFF15100A,
            bar = 0xFFFFF2B0, song = (0 until 9).map { n(3300 + it % 2 * 700, 3700 + it % 2 * 500, 42, 12) } + (0 until 6).map { n(4600 - it * 180, 4300 - it * 180, 60, 16) }),
        BirdKind("cardinal", "Cardinal", "Kardinal", 0xFFC51F2B, 0xFFF0565A, 0xFFD8323A, 0xFFD4212E, 0xFF8F1520, 0xFFD2434A, 0xFF7D121C, 0xFFEE7A2E, 0xFF7A4636, 0xFF120808,
            bib = 0xFF1A1013, crest = true, song = listOf(n(4200, 2100, 260, 70), n(4200, 2100, 260, 70), n(2300, 3000, 90, 40), n(2300, 3000, 90, 40), n(2300, 3000, 90))),
        BirdKind("kingfisher", "Kingfisher", "Yalıçapkını", 0xFF1B86B8, 0xFF4FD0EE, 0xFFEE8432, 0xFF1878B0, 0xFF0F5D92, 0xFF35B6E0, 0xFF0D4F80, 0xFF23262D, 0xFFD9562C, 0xFF0B0D10,
            cheek = 0xFFF08A38, breast = 0xFFEF8A36, bar = 0xFF7FE6FF, beakShape = "L", song = listOf(n(6400, 5600, 120, 60), n(6500, 5500, 130, 60), n(6300, 5800, 80))),
        BirdKind("parakeet", "Parakeet", "Muhabbet kuşu", 0xFF4FAE2F, 0xFFA6E35C, 0xFF8BD644, 0xFFF0DD3E, 0xFF2F7A2A, 0xFF8FD04A, 0xFF1F5C9A, 0xFFC9A55A, 0xFF8F9099, 0xFF101010,
            cheek = 0xFF3B6FD0, bar = 0xFFE9F07A, longTail = true, beakShape = "H", song = listOf(n(2500, 3400, 70, 30, .5), n(3300, 2600, 60, 40, .5), n(2900, 3700, 90, 60, .5), n(2400, 2600, 60, 25, .5), n(3600, 2800, 80, 0, .5))),
    )

    fun on(look: String) = look == "kali" && LauncherPrefs.lxOn("bird.on", false)
    fun kind(): BirdKind = LauncherPrefs.lxStr("bird.kind", "raven").let { k -> KINDS.firstOrNull { it.id == k } ?: KINDS[0] }
    fun voice(): BirdKind = LauncherPrefs.lxStr("bird.voice", "").let { v -> KINDS.firstOrNull { it.id == v } ?: kind() }
    /** Height of the bird, in dp: Small, Big, Extra Big. */
    fun size(): Dp = when (LauncherPrefs.lxStr("bird.size", "s")) { "b" -> 78.dp; "x" -> 116.dp; else -> 50.dp }
    fun speed(): Float = when (LauncherPrefs.lxStr("bird.speed", "n")) { "slow" -> .6f; "fast" -> 1.6f; else -> 1f }
    fun sound() = LauncherPrefs.lxOn("bird.sound", true)

    /** Where the bird can stand: the measured panels and desktop icons, in root pixels. */
    val places = HashMap<String, Rect>()

    // ------------------------------------------------------------------ voice

    private const val RATE = 22050
    @Volatile private var singing = false

    /** Sings [k]'s song (made here from sweeps, no recording), quietly and on the system's sound stream: a silenced phone stays silent. Returns its length. */
    suspend fun sing(k: BirdKind, short: Boolean): Long {
        return play(if (short) k.song.take(2) else k.song)
    }

    /** Plays [notes] (see [BirdKind.song]) at [loud] of the song's loudness; nothing when something is sounding already. Returns their length. */
    suspend fun play(notes: List<FloatArray>, loud: Float = 1f): Long {
        val ms = notes.sumOf { (it[2] + it[3]).toDouble() }.toLong()
        if (singing) return ms
        singing = true
        withContext(Dispatchers.Default) {
            runCatching {
                val pcm = ShortArray(((ms + 60) * RATE / 1000).toInt())
                var at = 0
                for (nn in notes) {
                    val len = (nn[2] * RATE / 1000).toInt(); var phase = 0.0
                    val vary = 1f + (Random.nextFloat() - .5f) * .05f
                    for (i in 0 until len) {
                        val p = i.toFloat() / len
                        phase += 2 * PI * (nn[0] + (nn[1] - nn[0]) * p) * vary / RATE
                        val env = sin(PI * p.toDouble()).let { it * (.6 + .4 * exp(-3.0 * p)) }
                        // a raven's call is rough: strong harmonics and a flutter; the small birds whistle
                        val rough = if (nn[4] > .8f) .6 + .4 * sin(2 * PI * 70 * i / RATE) else 1.0
                        val v = (sin(phase) + nn[4] * .6 * sin(2 * phase) + nn[4] * .4 * sin(3 * phase)) * env * rough
                        if (at + i < pcm.size) pcm[at + i] = (v * 5200 * loud).toInt().coerceIn(-32000, 32000).toShort()
                    }
                    at += len + (nn[3] * RATE / 1000).toInt()
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(pcm.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
                track.write(pcm, 0, pcm.size); track.play()
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ runCatching { track.release() }; singing = false }, ms + 400)
            }.onFailure { singing = false }
        }
        return ms
    }

    // ------------------------------------------------------------------ drawing

    /** How the bird holds itself in one frame. [flap] 1 wings up, -1 down; the angles are degrees; [step] is the stride of the legs. */
    class Pose(val fly: Boolean = false, val flap: Float = 1f, val lean: Float = 0f, val head: Float = 0f, val tail: Float = 0f, val beak: Float = 0f, val blink: Boolean = false, val step: Float = 0f)

    private val shapes = HashMap<String, Path>()
    private fun p(d: String): Path = shapes.getOrPut(d) { PathParser().parsePathString(d).toPath() }

    private const val TAIL = "M34 60 C24 63 12 69 3 75 C2 77 3 79 5 80 C16 78 28 74 38 69 Z"
    private const val TAIL_LONG = "M34 60 C20 66 4 78 -14 92 C-15 94 -13 96 -11 96 C8 86 26 76 38 69 Z"
    private const val TAIL_LINES = "M33 63 C23 67 12 72 5 78 M35 66 C26 70 16 75 7 79"
    private const val BODY = "M27 64 C31 50 45 39 60 38 C75 38 82 50 79 61 C75 75 58 82 44 77 C36 74 30 70 27 64 Z"
    private const val BELLY = "M44 74 C52 72 66 64 72 50 C78 48 81 54 79 61 C75 75 58 82 46 78 Z"
    private const val BREAST = "M58 52 C62 62 70 66 77 65 C82 56 80 46 74 42 C66 42 60 46 58 52 Z"
    private const val RIM = "M30 60 C35 49 47 41 58 39 C57 30 63 23 71 23 C77 23 82 26 84 31"
    private const val HEAD = "M54 48 C53 33 60 22 71 22 C81 22 87 29 86 38 C85 47 80 54 72 57 C63 59 55 56 54 48 Z"
    private const val BIB = "M70 55 C78 52 84 46 85 39 C80 40 74 42 70 47 C66 52 66 56 70 55 Z"
    private const val CAP = "M57 38 C59 27 64 22 71 22 C79 22 84 26 86 33 C76 29 66 30 57 38 Z"
    private const val CHEEK = "M64 40 C67 35 75 35 78 39 C79 44 74 48 69 47 C65 46 63 43 64 40 Z"
    private const val CREST = "M62 28 C58 20 54 14 49 10 C58 11 70 14 77 23 Z"
    private const val WING = "M37 59 C42 47 57 43 65 51 C66 61 55 70 40 73 C31 75 22 76 14 76 C22 71 31 67 37 59 Z"
    private const val WING_LINES = "M20 74 C32 71 46 66 58 58 M25 73 C38 69 50 64 62 55 M33 66 C42 63 52 58 60 51 M39 59 C46 57 52 54 57 49"
    private const val WING_EDGE = "M39 57 C44 47 56 44 63 50"
    private const val BAR = "M42 57 C48 58 55 56 60 50 L62 53 C57 60 49 62 41 61 Z"
    private const val OPEN = "M66 52 C62 38 48 18 24 2 C22 2 22 4 23 5 C19 5 18 7 20 9 C15 10 15 12 18 14 C13 15 14 18 17 19 C13 21 14 24 18 25 C15 28 17 30 21 30 C19 33 22 35 26 35 C28 44 36 56 48 60 C56 62 64 60 66 52 Z"
    private const val OPEN_LINES = "M56 50 C46 34 36 18 23 5 M52 52 C42 38 30 22 20 9 M49 53 C39 41 28 28 18 14 M46 54 C38 45 28 34 17 19 M44 55 C36 48 28 38 18 25 M42 55 C35 49 28 41 21 30"
    private const val COVERTS = "M66 52 C62 40 53 27 42 17 C38 24 40 34 44 44 C47 53 57 60 66 52 Z"
    private val BEAK_UP = mapOf("" to "M84 32 C89 33 93 35 96 38 C92 38.6 88 38.6 84 38.4 Z", "L" to "M84 32 C92 33 102 36 110 39 C102 39.4 92 39 84 38.4 Z", "H" to "M83 30 C91 29 95 34 93 42 C91 39 88 38.6 84 38.4 Z")
    private val BEAK_LOW = mapOf("" to "M84 38 C88 38.8 91 38.8 93 38.8 C90 41 87 42 83.5 41.6 Z", "L" to "M84 38 C92 39 100 39.6 106 39.8 C99 42 90 42.6 83.5 41.6 Z", "H" to "M84 38 C87 38.8 89 39 90 39.4 C89 42 86 42.4 83 41.6 Z")
    private val FLECKS = listOf(66f to 64f, 70f to 61f, 62f to 68f, 67f to 70f, 72f to 66f, 57f to 72f, 62f to 74f, 74f to 59f)

    private fun c(v: Long) = Color(v)
    private fun sh(v: Long, k: Float) = lerp(Color(v), if (k < 0) Color.Black else Color.White, abs(k))
    private fun grad(x0: Float, y0: Float, x1: Float, y1: Float, a: Color, b: Color) = Brush.linearGradient(listOf(a, b), Offset(x0, y0), Offset(x1, y1))
    private val LINE = Color(0x59000000)

    /**
     * The bird, facing right, in a box of 100 units a side that is [unit] pixels a unit; its feet stand at y = 92 and x = 56. Lit from the upper front: every part has its own light
     * and shade, the feathers are drawn over them.
     */
    fun DrawScope.bird(k: BirdKind, st: Pose, unit: Float, right: Boolean, carry: Int = 0) {
        withTransform({ scale(if (right) unit else -unit, unit, Offset.Zero); if (!right) translate(-112f, 0f) }) {
            // the legs stand still under a leaning body
            if (!st.fly) for ((x, d) in listOf(50f to st.step, 57f to -st.step)) {
                val lc = c(k.leg); val foot = Offset(x + 2 + d, 91f)
                fun l(a: Offset, b: Offset) = drawLine(lc, a, b, 1.9f, StrokeCap.Round)
                l(Offset(x, 72f), Offset(x - 1 + d * .4f, 83f)); l(Offset(x - 1 + d * .4f, 83f), foot)
                l(foot, Offset(x + 8 + d, 92f)); l(foot, Offset(x + 6 + d, 89.6f)); l(foot, Offset(x - 2 + d, 92f))
            }
            rotate(st.lean, Offset(53f, 76f)) {
                if (st.fly) {
                    openWing(k, st.flap * .82f, true)
                    for (x in listOf(44f, 49f)) { drawLine(c(k.leg), Offset(x, 75f), Offset(x - 9, 79f), 1.7f, StrokeCap.Round); drawLine(c(k.leg), Offset(x - 9, 79f), Offset(x - 13, 78f), 1.7f, StrokeCap.Round) }
                }
                rotate(st.tail, Offset(36f, 66f)) {
                    drawPath(p(if (k.longTail) TAIL_LONG else TAIL), grad(4f, 70f, 36f, 64f, sh(k.tail, -.25f), sh(k.tail, .12f)))
                    if (!k.longTail) drawPath(p(TAIL_LINES), LINE, style = Stroke(.8f, cap = StrokeCap.Round))
                }
                drawPath(p(BODY), Brush.radialGradient(0f to c(k.light), .45f to c(k.body), 1f to sh(k.body, -.45f), center = Offset(60f, 47f), radius = 36f))
                val front = if (k.breast != 0L) k.breast else k.belly
                drawPath(p(BELLY), Brush.linearGradient(0f to c(front), .6f to c(k.belly), 1f to sh(k.belly, -.35f), start = Offset(60f, 50f), end = Offset(58f, 80f)))
                if (k.breast != 0L) drawPath(p(BREAST), grad(70f, 42f, 70f, 68f, c(k.breast), sh(k.breast, -.2f)))
                for ((x, y) in FLECKS) drawArc(Color(0x21000000), 17f, 120f, false, Offset(x - 1.8f, y - 1.8f), androidx.compose.ui.geometry.Size(3.6f, 3.6f), style = Stroke(.7f))
                rotate(st.head, Offset(66f, 48f)) {
                    if (k.crest) drawPath(p(CREST), grad(50f, 12f, 74f, 26f, sh(k.head, -.3f), c(k.head)))
                    drawPath(p(HEAD), Brush.radialGradient(0f to sh(k.head, .3f), .5f to c(k.head), 1f to sh(k.head, -.3f), center = Offset(72f, 31f), radius = 25f))
                    if (k.cap != 0L) drawPath(p(CAP), grad(70f, 22f, 68f, 38f, sh(k.cap, .15f), sh(k.cap, -.15f)))
                    if (k.cheek != 0L) drawPath(p(CHEEK), c(k.cheek))
                    if (k.bib != 0L) drawPath(p(BIB), grad(76f, 40f, 72f, 56f, c(k.bib), sh(k.bib, .1f)))
                    rotate(st.beak * 14f, Offset(84f, 39f)) { drawPath(p(BEAK_LOW.getValue(k.beakShape)), grad(84f, 38f, 84f, 42f, c(k.beak), sh(k.beak, -.35f))) }
                    rotate(-st.beak * 12f, Offset(84f, 37f)) { drawPath(p(BEAK_UP.getValue(k.beakShape)), grad(84f, 31f, 86f, 39f, sh(k.beak, .35f), sh(k.beak, -.1f))) }
                    // a twig or a worm across the beak
                    if (carry == 1) { drawLine(Color(0xFF6B4A2B), Offset(82f, 50f), Offset(98f, 26f), 2.2f, StrokeCap.Round); drawLine(Color(0xFFA97C4A), Offset(82.6f, 49f), Offset(97.6f, 26.6f), 1f, StrokeCap.Round); drawLine(Color(0xFF6B4A2B), Offset(93f, 34f), Offset(99f, 34f), 1.2f, StrokeCap.Round) }
                    else if (carry == 2) wormAt(Offset(91f, 41f))
                    if (st.blink) drawPath(p("M74 34.5 C75.5 36 78 36 79.4 34.5"), if (k.rim) Color(0xFF6C7FA6) else Color(0xB3000000), style = Stroke(1.2f, cap = StrokeCap.Round))
                    else {
                        val e = Offset(76.6f, 34f)
                        drawCircle(Color(0x40FFFFFF), 3.5f, e); drawCircle(c(k.eye), 2.8f, e); drawCircle(Color(0xFF07080A), 1.9f, Offset(76.9f, 34f)); drawCircle(Color.White, .8f, Offset(77.6f, 33f))
                    }
                }
                // a black bird on a black desktop: the light catches its back
                if (k.rim) drawPath(p(RIM), Color(0x668FA8DC), style = Stroke(.9f, cap = StrokeCap.Round))
                if (st.fly) openWing(k, st.flap, false) else {
                    drawPath(p(WING), grad(56f, 46f, 26f, 76f, c(k.wingLight), sh(k.wing, -.2f)))
                    drawPath(p(WING_LINES), LINE, style = Stroke(.9f, cap = StrokeCap.Round))
                    if (k.bar != 0L) drawPath(p(BAR), c(k.bar))
                    drawPath(p(WING_EDGE), Color(0x2EFFFFFF), style = Stroke(1f, cap = StrokeCap.Round))
                }
            }
        }
    }

    private fun DrawScope.openWing(k: BirdKind, flap: Float, far: Boolean) {
        // the wing turns about the shoulder: seen from the side, its height goes from full (up) through a thin edge to full again (down)
        val f = if (abs(flap) < .08f) .08f else flap
        withTransform({ if (far) translate(6f, -2f); scale(1f, f, Offset(60f, 52f)) }) {
            drawPath(p(OPEN), grad(20f, 5f, 60f, 58f, if (far) sh(k.wing, -.35f) else c(k.wing), if (far) sh(k.wing, -.1f) else c(k.wingLight)))
            drawPath(p(OPEN_LINES), LINE, style = Stroke(.8f, cap = StrokeCap.Round))
            drawPath(p(COVERTS), grad(40f, 18f, 62f, 58f, if (far) sh(k.body, -.4f) else sh(k.wing, .12f), if (far) sh(k.body, -.2f) else c(k.light)))
        }
    }
}

/** Tells the bird where this part of the desktop is, so it can stand on it. */
internal fun Modifier.birdPlace(id: String): Modifier = composed {
    if (!DeskBird.on(LauncherPrefs.look)) Modifier
    else {
        androidx.compose.runtime.DisposableEffect(id) { onDispose { DeskBird.places.remove(id) } }
        Modifier.onGloballyPositioned { DeskBird.places[id] = it.boundsInRoot() }
    }
}

/** Thrown out of a movement when a finger takes the bird: whatever it was doing ends there. */
private class Caught : Exception()

/** A ledge the bird stands on: the height of its feet and how far it can walk. */
private class Ledge(val y: Float, val x0: Float, val x1: Float, val icon: Boolean = false)

/** The bird over the Kali desktop. It draws only while something moves, and lives only while the desktop is on the screen. */
@Composable
internal fun DeskBirdLayer(look: String) {
    if (!DeskBird.on(look)) return
    val ctx = LocalContext.current
    val dens = LocalDensity.current
    val kind = DeskBird.kind()
    val size = DeskBird.size()
    val covered = LauncherSession.startOpen || DesktopWindows.list.any { it.max && !it.min && LinuxDesk.shows(it, look) }
    var root by remember { mutableStateOf(Offset.Zero) }
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { root = it.positionInRoot() }) {
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat()
        val s = with(dens) { size.toPx() }
        val unit = s / 82f
        val ground = h - WindowInsets.navigationBars.getBottom(dens)
        // where the feet are, and the body's state: one value a frame, read only by the drawing
        var fx by remember { mutableFloatStateOf(-1f) }
        var fy by remember { mutableFloatStateOf(0f) }
        var right by remember { mutableStateOf(false) }
        var pose by remember { mutableStateOf(DeskBird.Pose()) }
        val seeds = remember { mutableStateListOf<Offset>() }
        var water by remember { mutableStateOf<Offset?>(null) }
        var held by remember { mutableStateOf(false) }
        var poked by remember { mutableStateOf(0) }
        // a twig (1) or a worm (2) in the beak, on the way to the nest
        var carry by remember { mutableStateOf(0) }
        val family = BirdLife.on(look)
        val speed by rememberUpdatedState(DeskBird.speed())
        val margin = s * .5f

        fun ledges(): List<Ledge> {
            val out = ArrayList<Ledge>()
            val p = DeskBird.places
            fun of(r: Rect, icon: Boolean) = Ledge(r.top - root.y + if (icon) s * .06f else 1f, r.left - root.x, r.right - root.x, icon)
            p["dock"]?.takeIf { it.width > 0 }?.let { out += of(it, false) }
            p["panel"]?.takeIf { it.width > 0 && it.top - root.y > h / 2 }?.let { out += of(it, false) }
            if (out.isEmpty()) out += Ledge(ground, 0f, w)
            // a panel at the top of the screen: the bird sits on its lower edge
            p["panel"]?.takeIf { it.width > 0 && it.top - root.y <= h / 2 && it.bottom - root.y > s * .8f }?.let { out += Ledge(it.bottom - root.y, 0f, w) }
            p.filterKeys { it.startsWith("icon:") }.values.filter { it.width > 0 && it.top - root.y > s }.forEach { out += of(it, true) }
            return out
        }
        /** Home: the place it was carried to, else the first ledge (the dock or the taskbar) at the chosen share of its length. */
        fun home(): Pair<Ledge, Float> {
            val own = LauncherPrefs.lxStr("bird.home", "").split(',').mapNotNull { it.toFloatOrNull() }
            if (own.size == 2) { val x = (own[0] * w).coerceIn(margin, w - margin); val y = (own[1] * h).coerceIn(s, ground); return Ledge(y, x - s * .7f, x + s * .7f) to x }
            val l = ledges().first()
            return l to (l.x0 + (l.x1 - l.x0) * (LauncherPrefs.lxStr("bird.at", "0.78").toFloatOrNull() ?: .78f)).coerceIn(margin, w - margin)
        }

        /** The nest: where it was carried to, else on the first ledge, on the side the bird does not live on. */
        fun nestFoot(): Offset {
            val own = LauncherPrefs.lxStr("bird.nestAt", "").split(',').mapNotNull { it.toFloatOrNull() }
            val m = unit * 46f
            if (own.size == 2) return Offset((own[0] * w).coerceIn(m, (w - m).coerceAtLeast(m)), (own[1] * h).coerceIn(unit * 60f, ground))
            val l = ledges().first(); val here = LauncherPrefs.lxStr("bird.at", "0.78").toFloatOrNull() ?: .78f
            val a = maxOf(l.x0 + unit * 40f, m); val b = minOf(l.x1 - unit * 40f, w - m)
            return Offset(if (b <= a) (l.x0 + l.x1) / 2 else a + (b - a) * (if (here > .4f) .06f else .94f), l.y)
        }
        var nest by remember { mutableStateOf<Offset?>(null) }

        LaunchedVisible(listOf(w, h, s, family, LauncherPrefs.lxStr("bird.at", ""), LauncherPrefs.lxStr("bird.nestAt", ""))) {
            if (!family) { nest = null; BirdLife.spot = null; return@LaunchedVisible }
            // the panels come and go (another desktop, a dock turned off): the nest is set on them again
            while (true) { delay(300); val f = nestFoot(); if (f != nest) { nest = f; BirdLife.spot = f }; delay(3000) }
        }

        LaunchedVisible(listOf(w, h, s, kind.id, covered, family, LauncherPrefs.lxStr("bird.home", ""), LauncherPrefs.lxStr("bird.at", ""))) {
            if (covered) return@LaunchedVisible
            delay(300)   // the panels have been measured by then
            val lite = LauncherPrefs.lxOn("lite", false) || com.umutk.pulse.BuildConfig.ABI32
            val saver = (ctx.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager)?.isPowerSaveMode == true
            /** Runs [step] with 0..1 over [ms]; about 30 frames a second on a small phone. */
            suspend fun play(ms: Float, step: (Float) -> Unit) {
                val len = ms / speed; val t0 = withFrameNanos { it }; var last = 0L
                while (true) {
                    val now = withFrameNanos { it }
                    if (held) throw Caught()
                    if (lite && now - last < 30_000_000L) continue
                    last = now
                    val f = ((now - t0) / 1_000_000f / len).coerceIn(0f, 1f)
                    step(f); if (f >= 1f) break
                }
            }
            fun ease(f: Float) = f * f * (3 - 2 * f)
            suspend fun rest(ms: Long) { val until = System.currentTimeMillis() + (ms / speed).toLong(); val was = poked; while (System.currentTimeMillis() < until && poked == was && !held) delay(90) }
            suspend fun blink() { pose = DeskBird.Pose(head = pose.head, lean = pose.lean, blink = true); delay(130); pose = DeskBird.Pose(head = pose.head, lean = pose.lean) }
            suspend fun turnHead(to: Float) { val from = pose.head; play(170f) { f -> pose = DeskBird.Pose(head = from + (to - from) * ease(f)) } }
            suspend fun song(short: Boolean) {
                val v = DeskBird.voice()
                val ms = if (DeskBird.sound()) DeskBird.sing(v, short) else v.song.sumOf { (it[2] + it[3]).toDouble() }.toLong()
                play(ms.toFloat() * speed) { f -> pose = DeskBird.Pose(lean = -6f, head = -14f + sin(f * 40f) * 3f, beak = (.5f + .5f * sin(f * ms / 14f)).coerceIn(0f, 1f), tail = sin(f * 30f) * 4f) }
                pose = DeskBird.Pose()
            }
            suspend fun hop(dx: Float) {
                val x0 = fx; val y0 = fy
                right = dx > 0
                play(230f) { f -> fx = x0 + dx * f; fy = y0 - sin(f * PI.toFloat()) * s * .16f; pose = DeskBird.Pose(lean = 6f * sin(f * PI.toFloat() * 2), tail = -8f * sin(f * PI.toFloat()), step = 2f * sin(f * PI.toFloat())) }
                fy = y0; pose = DeskBird.Pose()
            }
            suspend fun walk(dx: Float) {
                val x0 = fx; right = dx > 0
                val steps = (abs(dx) / (s * .16f)).coerceAtLeast(1f)
                play(steps * 190f) { f -> fx = x0 + dx * f; val a = f * steps * PI.toFloat(); pose = DeskBird.Pose(step = 4f * sin(a), head = 5f * sin(a * 2), lean = 2f * sin(a * 2)) }
                pose = DeskBird.Pose()
            }
            suspend fun flyTo(tx: Float, ty: Float) {
                val x0 = fx; val y0 = fy
                right = tx > x0
                // a crouch, then up in an arc, a glide now and then, and the brake before the feet touch
                play(150f) { f -> pose = DeskBird.Pose(lean = 10f * f, head = -8f * f) }
                val dist = hypot(tx - x0, ty - y0)
                val top = (minOf(y0, ty) - (dist * .22f + s * .8f)).coerceAtLeast(s)
                val mx = (x0 + tx) / 2
                val ms = (dist / with(dens) { 210.dp.toPx() } * 1000f).coerceIn(900f, 4200f)
                val glideAt = if (ms > 1700f) .45f + Random.nextFloat() * .15f else 2f
                var phase = 0f; var lastF = 0f
                play(ms) { f ->
                    val e = f + sin(f * 2 * PI.toFloat()) * -.05f
                    val a = 1 - e
                    val nx = a * a * x0 + 2 * a * e * mx + e * e * tx
                    val ny = a * a * y0 + 2 * a * e * top + e * e * ty
                    val rise = ny - fy
                    fx = nx; fy = ny
                    val glide = f in glideAt..(glideAt + .16f)
                    val beat = if (f < .2f || f > .84f) 11f else 8f
                    if (!glide) phase += (f - lastF) * ms / 1000f * beat * 2 * PI.toFloat()
                    lastF = f
                    val brake = ((f - .84f) / .16f).coerceIn(0f, 1f)
                    pose = DeskBird.Pose(fly = true, flap = if (glide) .28f + .05f * sin(f * 60f) else sin(phase) * .95f, lean = (-4f + (rise / unit * 5f).coerceIn(-22f, 14f)) - brake * 26f, head = 6f + brake * 14f, tail = brake * 16f)
                }
                fx = tx; fy = ty
                play(180f) { f -> pose = DeskBird.Pose(lean = 12f * sin(f * PI.toFloat()), tail = 10f * sin(f * PI.toFloat())) }
                pose = DeskBird.Pose()
            }
            suspend fun eat() {
                val dir = if (right) 1f else -1f
                val n = 3 + Random.nextInt(3)
                seeds.clear()
                // the seeds fall, then it takes them one by one, with a look around between
                val spots = List(n) { i -> Offset(fx + dir * s * (.34f + i * .17f), fy) }
                play(320f) { f -> seeds.clear(); spots.forEachIndexed { i, o -> seeds += Offset(o.x, o.y - (1 - f) * (1 - f) * s * (.8f + i * .1f)) } }
                for (o in spots) {
                    if (held) break
                    val need = o.x - fx - dir * s * .42f
                    if (abs(need) > s * .06f && need * dir > 0) walk(need)
                    right = dir > 0
                    for (peck in 0..1) {
                        play(150f) { f -> pose = DeskBird.Pose(lean = 40f * ease(f), head = 34f * ease(f), tail = -10f * f, beak = .4f) }
                        if (peck == 1) seeds.remove(o)
                        play(150f) { f -> pose = DeskBird.Pose(lean = 40f * (1 - ease(f)), head = 34f * (1 - ease(f)), beak = .4f * (1 - f)) }
                    }
                    // swallowing
                    play(360f) { f -> pose = DeskBird.Pose(head = -16f * sin(f * PI.toFloat()), beak = .3f * abs(sin(f * 9f)) * (1 - f)) }
                    if (Random.nextInt(3) == 0) blink()
                }
                seeds.clear()
            }
            /** A drop of rain left on the ledge: it walks to it, dips its beak and tips its head back to let the water run down. */
            suspend fun drink() {
                val dir = if (right) 1f else -1f
                val pool = Offset(fx + dir * s * .55f, fy)
                water = pool
                walk(pool.x - fx - dir * s * .42f); right = dir > 0
                repeat(2 + Random.nextInt(2)) {
                    if (held) return@repeat
                    play(300f) { f -> pose = DeskBird.Pose(lean = 38f * ease(f), head = 36f * ease(f), tail = -10f * f, beak = .25f) }
                    play(220f) { f -> pose = DeskBird.Pose(lean = 38f, head = 36f + 3f * sin(f * 20f), beak = .25f) }
                    play(330f) { f -> pose = DeskBird.Pose(lean = 38f * (1 - ease(f)), head = 36f - 60f * ease(f), beak = .2f) }
                    play(380f) { f -> pose = DeskBird.Pose(head = -24f * (1 - ease(f)), beak = .2f * abs(sin(f * 14f))) }
                }
                pose = DeskBird.Pose(); water = null
            }
            suspend fun preen() {
                play(260f) { f -> pose = DeskBird.Pose(head = 62f * ease(f), lean = 4f * f) }
                play(900f) { f -> pose = DeskBird.Pose(head = 62f + 7f * sin(f * 34f), lean = 4f, beak = .3f, blink = f > .3f) }
                play(240f) { f -> pose = DeskBird.Pose(head = 62f * (1 - ease(f)), lean = 4f * (1 - f)) }
                // it shakes its feathers out
                play(420f) { f -> pose = DeskBird.Pose(lean = 5f * sin(f * 44f) * (1 - f), tail = 9f * sin(f * 50f) * (1 - f)) }
                pose = DeskBird.Pose()
            }

            var ledge = home().first
            /** To the side of the nest that has room, facing it. */
            suspend fun toNest(n: Offset) {
                val left = n.x > w * .5f
                flyTo((n.x + (if (left) -1 else 1) * unit * 62f).coerceIn(margin * .6f, w - margin * .6f), n.y)
                right = n.x > fx
            }
            /** One of the day's jobs of a parent; false when there is nothing to do now. */
            suspend fun chore(): Boolean {
                val n = nest ?: return false
                val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                if ((hour >= 23 || hour < 6) && LauncherPrefs.lxOn("bird.sleep", true)) {
                    // the night: asleep beside the nest, its head drawn in
                    if (hypot(fx - n.x, fy - n.y) > unit * 90f) { toNest(n); ledge = Ledge(n.y, fx - s * .6f, fx + s * .6f) }
                    play(500f) { f -> pose = DeskBird.Pose(head = 20f * ease(f), lean = -5f * ease(f), blink = f > .6f) }
                    val was = poked; val until = System.currentTimeMillis() + 60_000
                    while (System.currentTimeMillis() < until && poked == was && !held) delay(400)
                    if (poked != was) pose = DeskBird.Pose()
                    return true
                }
                val st = BirdLife.get(ctx); val roll = Random.nextFloat()
                when (st.phase) {
                    NestState.Phase.BUILD -> {
                        if (roll > .45f) return false
                        // off over the edge of the screen for a twig, and back with it
                        flyTo(if (fx > w / 2) w + s else -s, h * (.3f + Random.nextFloat() * .3f)); delay(500L + Random.nextLong(900))
                        carry = 1; toNest(n)
                        repeat(2) { play(260f) { f -> val a = sin(f * PI.toFloat()); pose = DeskBird.Pose(lean = 26f * a, head = 20f * a) }; carry = 0 }
                        BirdLife.update(ctx) { it.addTwig() }
                    }
                    NestState.Phase.LAY, NestState.Phase.BROOD -> {
                        if (roll > .22f) return false
                        // its turn on the eggs
                        toNest(n); hop(n.x - fx); BirdLife.sitting = true
                        rest(9000L + Random.nextLong(12000)); blink(); rest(4000L)
                        BirdLife.sitting = false; fy = n.y; hop((if (n.x > w * .5f) -1 else 1) * unit * 62f)
                    }
                    NestState.Phase.FEED -> {
                        if (st.hungry() < .3f || roll > .75f) return false
                        // finds a worm on the ground, a peck or two, and takes it to the hungriest
                        val g = ledges().first(); val lo = maxOf(g.x0 + s * .4f, margin); val hi = minOf(g.x1 - s * .4f, w - margin)
                        flyTo(if (hi > lo) lo + Random.nextFloat() * (hi - lo) else (lo + hi) / 2, g.y)
                        repeat(1 + Random.nextInt(3)) { play(300f) { f -> val a = sin(f * PI.toFloat()); pose = DeskBird.Pose(lean = 40f * a, head = 34f * a, beak = .4f) } }
                        carry = 2; play(260f) { f -> pose = DeskBird.Pose(head = -14f * sin(f * PI.toFloat()), beak = .2f) }
                        toNest(n)
                        val call = launch { BirdLife.peep() }
                        play(420f) { f -> BirdLife.beg = f; pose = DeskBird.Pose(lean = 24f * ease(f), head = 16f * ease(f), beak = .3f * f) }
                        carry = 0; BirdLife.update(ctx) { it.feed() }
                        play(420f) { f -> BirdLife.beg = 1f - f; pose = DeskBird.Pose(lean = 24f * (1 - ease(f)), head = 16f * (1 - ease(f))) }
                        BirdLife.beg = 0f; call.join()
                    }
                    NestState.Phase.YOUNG -> { if (roll > .2f) return false; eat() }
                }
                pose = DeskBird.Pose(); ledge = if (ledges().first().let { abs(it.y - fy) < s * .3f }) ledges().first() else Ledge(fy, fx - s * .6f, fx + s * .6f); return true
            }

            carry = 0; BirdLife.sitting = false
            seeds.clear(); pose = DeskBird.Pose()
            val (h0, x0) = home()
            ledge = h0
            try {
            if (!held) {
            if (fx < 0f) { fx = if (x0 > w / 2) w + s else -s; fy = h * .3f; if (saver) { fx = x0; fy = h0.y } else flyTo(x0, h0.y) }
            else if (hypot(fx - x0, fy - h0.y) > s * .3f && !held) { if (saver) { fx = x0; fy = h0.y } else flyTo(x0, h0.y) }
            }
            } catch (e: Caught) { }
            var away = 0; var seen = poked
            while (true) {
                try {
                if (held) { delay(80); continue }
                if (poked != seen) {
                    // touched: it starts, and hops off or takes wing
                    seen = poked
                    if (Random.nextInt(3) > 0) { hop(if (right) s * .3f else -s * .3f); fx = fx.coerceIn(margin, w - margin); song(true) }
                    else { val dx = if (fx > w / 2) -1 else 1; if (DeskBird.sound()) DeskBird.sing(DeskBird.voice(), true); flyTo((fx + dx * w * .5f).coerceIn(margin, w - margin), h * (.3f + Random.nextFloat() * .2f)); val (hl, hx) = home(); ledge = hl; flyTo(hx, hl.y); away = 0 }
                    continue
                }
                if (family && !saver && chore()) { if (abs(fy - home().first.y) > s * .3f) away = 1; rest(900L + Random.nextLong(2500)); continue }
                if (saver) { rest(6000L + Random.nextLong(6000)); if (!held) blink(); continue }
                when (Random.nextInt(100)) {
                    in 0..33 -> { turnHead(listOf(-16f, -8f, 8f, 14f).random()); rest(500L + Random.nextLong(900)); blink(); if (Random.nextInt(3) == 0) right = !right; turnHead(0f) }
                    in 34..47 -> song(Random.nextBoolean())
                    in 48..58 -> preen()
                    in 59..65 -> if (!ledge.icon) eat()
                    in 66..70 -> if (!ledge.icon) drink()
                    in 71..86 -> {
                        val lo = maxOf(ledge.x0 + s * .3f, margin); val hi = minOf(ledge.x1 - s * .3f, w - margin)
                        if (hi - lo > s) { val to = (fx + (Random.nextFloat() - .5f) * s * 5).coerceIn(lo, hi); if (Random.nextBoolean()) walk(to - fx) else { val n = (abs(to - fx) / (s * .45f)).toInt().coerceIn(1, 6); val d = (to - fx) / n; repeat(n) { if (!held) { hop(d); delay(70) } } } }
                        else { right = !right; hop(0f) }
                    }
                    else -> {
                        // off to another ledge or an icon; from away it comes back to the taskbar
                        if (away > 0) { val (hl, hx) = home(); ledge = hl; flyTo(hx, hl.y); away = 0 }
                        else {
                            val to = ledges().filter { abs(it.y - fy) > s * .3f }.randomOrNull()
                            if (to != null) { ledge = to; val lo = maxOf(to.x0 + s * .25f, margin); val hi = minOf(to.x1 - s * .25f, w - margin); flyTo(if (hi > lo) lo + Random.nextFloat() * (hi - lo) else ((to.x0 + to.x1) / 2).coerceIn(margin, w - margin), to.y); away = 1 }
                            else { val side = if (fx > w / 2) .15f else .85f; flyTo(w * side, h * (.25f + Random.nextFloat() * .3f)); val (hl, hx) = home(); ledge = hl; flyTo(hx, hl.y) }
                        }
                    }
                }
                if (away > 0) { away++; if (away > 4) { val (hl, hx) = home(); ledge = hl; if (!held) flyTo(hx, hl.y); away = 0 } }
                rest(1200L + Random.nextLong(4200))
                } catch (e: Caught) { water = null; seeds.clear(); away = 0; carry = 0; BirdLife.sitting = false; BirdLife.beg = 0f }
            }
        }

        val lite = LauncherPrefs.lxOn("lite", false) || com.umutk.pulse.BuildConfig.ABI32
        val n = nest
        if (!covered && family && n != null) {
            val space = androidx.compose.ui.geometry.Size(w, ground)
            BirdNestView(kind, unit, n, lite, space) { o -> nest = o; BirdLife.spot = o; LauncherPrefs.lx = LauncherPrefs.lx + ("bird.nestAt" to "%.3f,%.3f".format(java.util.Locale.US, o.x / w, o.y / h)) }
            val l = ledges().first()
            BirdYoung(kind, unit, maxOf(l.x0 + s * .3f, margin), minOf(l.x1 - s * .3f, w - margin), l.y, space, lite, speed)
        }
        if (!covered && fx > -s * 2 && !BirdLife.sitting) {
            // the seeds: hulls with a lit side
            Canvas(Modifier.fillMaxSize()) {
                water?.let { o -> drawOval(Color(0xAA3E9BE0), Offset(o.x - unit * 17f, o.y - unit * 4f), androidx.compose.ui.geometry.Size(unit * 34f, unit * 7f)); drawOval(Color(0xCCD5F0FF), Offset(o.x - unit * 9f, o.y - unit * 2.6f), androidx.compose.ui.geometry.Size(unit * 10f, unit * 2f)) }
                for (o in seeds) { drawOval(Color(0xFF7A5A2C), Offset(o.x - unit * 2.6f, o.y - unit * 2.6f), androidx.compose.ui.geometry.Size(unit * 5.2f, unit * 2.8f)); drawOval(Color(0xFFD9B06A), Offset(o.x - unit * 1.8f, o.y - unit * 2.5f), androidx.compose.ui.geometry.Size(unit * 3.2f, unit * 1.4f)) }
            }
            val boxW = size * 1.36f; val boxH = size * 1.22f
            Box(Modifier.offset { IntOffset((fx - 56f * unit).toInt(), (fy - 92f * unit).toInt()) }.size(boxW, boxH)
                .pointerInput(w, h, s) {
                    detectDragGestures(
                        onDragStart = { held = true; seeds.clear() },
                        onDragEnd = {
                            // let go near the taskbar it is at home on the taskbar there; anywhere else that spot is its home
                            val base = ledges().first()
                            if (abs(fy - base.y) < s) { LauncherPrefs.lx = LauncherPrefs.lx - "bird.home"; LauncherPrefs.setLx(ctx, "bird.at", "%.3f".format(java.util.Locale.US, ((fx - base.x0) / (base.x1 - base.x0).coerceAtLeast(1f)).coerceIn(0f, 1f))) }
                            else LauncherPrefs.setLx(ctx, "bird.home", "%.3f,%.3f".format(java.util.Locale.US, fx / w, fy / h))
                            pose = DeskBird.Pose(); held = false
                        },
                        onDragCancel = { pose = DeskBird.Pose(); held = false },
                    ) { ch, d ->
                        ch.consume(); if (abs(d.x) > 1f) right = d.x > 0
                        fx = (fx + d.x).coerceIn(margin, w - margin); fy = (fy + d.y).coerceIn(s, ground)
                        pose = DeskBird.Pose(fly = true, flap = sin((fx + fy) / unit * .16f), lean = -6f)
                    }
                }
                .pointerInput(Unit) { detectTapGestures(onTap = { poked++ }, onLongPress = { DesktopWindows.open("linux:settings:bird", tr("Desktop bird", "Masaüstü kuşu")) }) }) {
                Canvas(Modifier.fillMaxSize()) { with(DeskBird) { bird(kind, pose, unit, right, carry) } }
            }
        }
    }
}

/** The bird's settings (Settings Manager > Desktop bird). */
@Composable
internal fun DeskBirdSettings(d: Distro, ink: Color, dim: Color) {
    val ctx = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    @Composable fun Toggle(name: String, key: String, def: Boolean) {
        val on = LauncherPrefs.lxOn(key, def)
        Row(Modifier.fillMaxWidth().clickable { LauncherPrefs.setLx(ctx, key, !on) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, color = ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Box(Modifier.size(38.dp, 20.dp).clip(RoundedCornerShape(10.dp)).background(if (on) d.accent else Color(0xFF4A4D55)), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
                Box(Modifier.padding(3.dp).size(14.dp).clip(RoundedCornerShape(7.dp)).background(Color.White))
            }
        }
    }
    @Composable fun Choice(title: String, key: String, def: String, list: List<Pair<String, String>>, after: (String) -> Unit = {}) {
        Text(title, color = dim, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
        val cur = LauncherPrefs.lxStr(key, def)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            list.forEach { (id, name) ->
                Box(Modifier.padding(end = 6.dp).clip(RoundedCornerShape(6.dp)).background(if (cur == id) d.accent else Color(0xFF2E3138)).clickable { LauncherPrefs.setLx(ctx, key, id); after(id) }.padding(horizontal = 12.dp, vertical = 7.dp)) {
                    Text(name, color = ink, fontSize = 13.sp)
                }
            }
        }
    }
    Toggle(tr("Desktop bird", "Masaüstü kuşu"), "bird.on", false)
    Text(tr("Bird", "Kuş"), color = dim, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp, bottom = 6.dp))
    val sel = DeskBird.kind()
    DeskBird.KINDS.chunked(4).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { k ->
                val on = k.id == sel.id
                Column(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (on) d.accent.copy(alpha = .28f) else Color(0xFF2E3138)).border(1.dp, if (on) d.accent else Color.Transparent, RoundedCornerShape(8.dp))
                    .clickable { LauncherPrefs.setLx(ctx, "bird.kind", k.id) }.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.size(58.dp)) { with(DeskBird) { translate(size.width * .06f, 0f) { bird(k, DeskBird.Pose(), size.width / 112f, true) } } }
                    Text(tr(k.en, k.trName), color = ink, fontSize = 11.sp, fontWeight = if (on) FontWeight.SemiBold else null, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
            }
        }
    }
    Choice(tr("Size", "Boyut"), "bird.size", "s", listOf("s" to tr("Small", "Küçük"), "b" to tr("Big", "Büyük"), "x" to tr("Extra big", "Çok büyük")))
    Choice(tr("Animation speed", "Animasyon hızı"), "bird.speed", "n", listOf("slow" to tr("Slow", "Yavaş"), "n" to tr("Normal", "Normal"), "fast" to tr("Fast", "Hızlı")))
    Choice(tr("Place on the taskbar", "Görev çubuğundaki yeri"), "bird.at", "0.78", listOf("0.12" to tr("Left", "Sol"), "0.5" to tr("Middle", "Orta"), "0.78" to tr("Right", "Sağ"))) {
        LauncherPrefs.lx = LauncherPrefs.lx - "bird.home"; LauncherPrefs.save(ctx)
    }
    Toggle(tr("Nest and chicks", "Yuva ve yavrular"), "bird.nest", true)
    if (LauncherPrefs.lxOn("bird.nest", true)) {
        BirdLife.tick
        androidx.compose.runtime.LaunchedEffect(Unit) { BirdLife.update(ctx) }
        val s = BirdLife.get(ctx)
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(BirdLife.line(s), color = ink, fontSize = 14.sp)
                if (s.families > 0) Text(tr("Families raised: ${s.families}", "Büyütülen aile: ${s.families}"), color = dim, fontSize = 12.sp)
            }
            Box(Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xFF2E3138)).clickable { BirdLife.restart(ctx) }.padding(8.dp)) { com.umutk.pulse.PIcon("restore", ink, 18.dp) }
        }
        Choice(tr("Life", "Yaşam"), "bird.pace", "n", listOf("fast" to tr("A day", "Bir gün"), "n" to tr("Days", "Günler"), "slow" to tr("Weeks", "Haftalar")))
        Toggle(tr("Sleeps at night", "Gece uyur"), "bird.sleep", true)
    }
    Toggle(tr("Chirping", "Ötme sesi"), "bird.sound", true)
    if (DeskBird.sound()) Choice(tr("Voice", "Ses"), "bird.voice", "", listOf("" to tr("Its own", "Kendi sesi")) + DeskBird.KINDS.map { it.id to tr(it.en, it.trName) }) {
        scope.launch { DeskBird.sing(DeskBird.voice(), false) }
    }
}
