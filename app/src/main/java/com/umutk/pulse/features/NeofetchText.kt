package com.umutk.pulse.features

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

/** One run of a neofetch line: its text and its colour (null: the screen's own text colour). */
class NfSeg(val text: String, val color: Color? = null, val bold: Boolean = false)

/**
 * The system card of the phone, made like neofetch: an ASCII logo at the left (the Android robot, in the drawing of the phone's Android generation) and, beside it, the lines of the phone
 * (user@host, OS, Host, Kernel, Uptime, Packages, Shell, Resolution, DE, WM, Theme, Terminal, CPU, Memory, Disk, Battery) and the two rows of colour blocks. Used by the Terminal's
 * `neofetch` command, the charging animation and the Neofetch screen cover, so they all show the same card.
 */
object NeofetchText {
    val GREEN = Color(0xFF3DDC84)
    // as the real neofetch (ZeroTermux): the labels green, the values white, the logo green, the colour blocks at the foot
    private val KEY = Color(0xFF3DDC84)
    private val PALETTE = listOf(0xFF000000, 0xFFCD3131, 0xFF0DBC79, 0xFFE5E510, 0xFF2472C8, 0xFFBC3FBC, 0xFF11A8CD, 0xFFE5E5E5,
        0xFF666666, 0xFFF14C4C, 0xFF23D18B, 0xFFF5F543, 0xFF3B8EEA, 0xFFD670D6, 0xFF29B8DB, 0xFFFFFFFF).map { Color(it) }

    /** The Android logo of the real neofetch (the same characters, every line as wide, so the column beside it stays level). */
    @Suppress("UNUSED_PARAMETER")
    private fun logo(api: Int): List<String> = listOf(
        "         -o          o-         ",
        "          +hydNNNNdyh+          ",
        "        +mMMMMMMMMMMMMm+        ",
        "      `dMMm:NMMMMMMN:mMMd`      ",
        "      hMMMMMMMMMMMMMMMMMMh      ",
        "  ..  yyyyyyyyyyyyyyyyyyyy  ..  ",
        ".mMMm`MMMMMMMMMMMMMMMMMMMM`mMMm.",
        ":MMMM-MMMMMMMMMMMMMMMMMMMM-MMMM:",
        ":MMMM-MMMMMMMMMMMMMMMMMMMM-MMMM:",
        ":MMMM-MMMMMMMMMMMMMMMMMMMM-MMMM:",
        ":MMMM-MMMMMMMMMMMMMMMMMMMM-MMMM:",
        "-MMMM-MMMMMMMMMMMMMMMMMMMM-MMMM-",
        " +yy+ MMMMMMMMMMMMMMMMMMMM +yy+ ",
        "      mMMMMMMMMMMMMMMMMMMm      ",
        "      `/++MMMMh++hMMMMo++/`     ",
        "          MMMMo  oMMMMs         ",
        "          MMMMo  oMMMMs         ",
        "          oNMm-  -mMNs          ",
    )

    private fun uptime(): String {
        val m = SystemClock.elapsedRealtime() / 60000
        val d = m / 1440; val h = m % 1440 / 60; val mm = m % 60
        return listOfNotNull(if (d > 0) "$d day${if (d > 1) "s" else ""}" else null, if (h > 0) "$h hour${if (h > 1) "s" else ""}" else null, "$mm min${if (mm != 1L) "s" else ""}").joinToString(", ")
    }

    private fun readFirst(path: String): String? = runCatching { File(path).readText().trim() }.getOrNull()

    /** The lines of the card. [full]: false leaves out the slow ones (the packages count and the disk) for a card that is redrawn often. */
    fun info(ctx: Context): List<Pair<String, String>> {
        val dm = ctx.resources.displayMetrics
        val mi = ActivityManager.MemoryInfo().also { (ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(it) }
        val totalMem = mi.totalMem / 1048576; val usedMem = (mi.totalMem - mi.availMem) / 1048576
        val st = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val disk = st?.let { val t = it.totalBytes / 1073741824.0; val u = t - it.availableBytes / 1073741824.0; "%.1fG / %.1fG".format(u, t) } ?: "-"
        val pkgs = runCatching { ctx.packageManager.getInstalledApplications(0).size }.getOrDefault(0)
        val bat = ctx.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
        val pct = bat?.let { 100 * it.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, 0) / it.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1) } ?: -1
        val charging = (bat?.getIntExtra(android.os.BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
        val cores = Runtime.getRuntime().availableProcessors()
        val maxKhz = (0 until cores).mapNotNull { readFirst("/sys/devices/system/cpu/cpu$it/cpufreq/cpuinfo_max_freq")?.toLongOrNull() }.maxOrNull()
        val soc = if (Build.VERSION.SDK_INT >= 31) listOf(Build.SOC_MANUFACTURER, Build.SOC_MODEL).filter { it.isNotBlank() && it != "unknown" }.joinToString(" ") else ""
        val cpu = (soc.ifBlank { Build.HARDWARE } + " (" + cores + ")" + (maxKhz?.let { " @ %.2fGHz".format(it / 1_000_000.0) } ?: ""))
        val abi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty().let { if (it.startsWith("arm64")) "aarch64" else it }
        return listOf(
            "OS" to "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) $abi",
            "Host" to "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
            "Kernel" to (System.getProperty("os.version") ?: "-"),
            "Uptime" to uptime(),
            "Packages" to "$pkgs (pm)",
            "Shell" to "sh (Pulse Terminal)",
            "Resolution" to "${dm.widthPixels}x${dm.heightPixels} @ ${dm.densityDpi}dpi",
            "DE" to "Pulse Launcher",
            "WM" to "SurfaceFlinger",
            "Theme" to (runCatching { com.umutk.pulse.Look.theme.name }.getOrNull() ?: "Pulse"),
            "Terminal" to "Pulse Terminal",
            "CPU" to cpu,
            "Memory" to "${usedMem}MiB / ${totalMem}MiB",
            "Disk (/data)" to disk,
            "Battery" to (if (pct >= 0) "$pct%" + if (charging) " [Charging]" else "" else "-"),
        )
    }

    /**
     * The whole card as coloured lines: the logo at the left in the Android green, the info at the right, then the colour blocks. [rows] limits how many info lines show (a small
     * card shows the first lines only).
     */
    fun lines(ctx: Context, rows: Int = 99): List<List<NfSeg>> {
        val (art0, right) = columns(ctx, rows)
        val art = art0
        val width = art.maxOf { it.length } + 3
        val n = maxOf(art.size, right.size)
        return List(n) { i ->
            val left = art.getOrNull(i).orEmpty()
            listOf(NfSeg(left.padEnd(width), GREEN)) + right.getOrElse(i) { emptyList() }
        }
    }

    /**
     * The card of the Windows desktops' Command Prompt: the logo of the Windows the look is (11, 10, 7, XP, 95) in its own colours, the phone's lines at its right (the OS line names that
     * Windows). The Terminal of Pulse keeps the Android robot.
     */
    fun windowsLines(ctx: Context, look: String): List<List<NfSeg>> {
        val red = Color(0xFFF25022); val green = Color(0xFF7FBA00); val blue = Color(0xFF00A4EF); val yellow = Color(0xFFFFB900)
        val name = when (look) { "win11" -> "Windows 11"; "win10", "win10black" -> "Windows 10"; "win7" -> "Windows 7"; "xp" -> "Windows XP"; else -> "Windows 95" }
        val art = ArrayList<List<NfSeg>>()
        fun addRow(r: List<NfSeg>) { art.add(r) }
        when (look) {
            "win10", "win10black" -> listOf(
                "                                ..,", "                    ....,,:;+ccllll", "      ...,,+:;  cllllllllllllllllll", ",cclllllllllll  lllllllllllllllllll",
                "llllllllllllll  lllllllllllllllllll", "llllllllllllll  lllllllllllllllllll", "llllllllllllll  lllllllllllllllllll", "llllllllllllll  lllllllllllllllllll",
                "llllllllllllll  lllllllllllllllllll", "", "llllllllllllll  lllllllllllllllllll", "llllllllllllll  lllllllllllllllllll", "llllllllllllll  lllllllllllllllllll",
                "llllllllllllll  lllllllllllllllllll", "llllllllllllll  lllllllllllllllllll", "`'ccllllllllll  lllllllllllllllllll", "       `' \\*::  :ccllllllllllllllll",
                "                       ````''*::cll", "                                 ``").forEach { addRow(listOf(NfSeg(it, blue))) }
            "win11" -> { repeat(8) { addRow(listOf(NfSeg("lllllllllllllllll  lllllllllllllllll", blue))) }; addRow(emptyList()); repeat(8) { addRow(listOf(NfSeg("lllllllllllllllll  lllllllllllllllll", blue))) } }
            else -> for (half in 0..1) {
                // the flag of Windows 95, XP and 7: four panes in red, green, blue and yellow (XP and 7 wave a little at the left)
                repeat(7) { i ->
                    val ind = if (look == "win95") 0 else (6 - i) / 2
                    addRow(listOf(NfSeg(" ".repeat(ind)), NfSeg("l".repeat(16 - ind), if (half == 0) red else blue), NfSeg("  "), NfSeg("l".repeat(16), if (half == 0) green else yellow)))
                }
                if (half == 0) addRow(emptyList())
            }
        }
        val width = art.maxOf { r -> r.sumOf { it.text.length } } + 3
        val right = columns(ctx).second.map { line ->
            line.map { seg ->
                when {
                    seg.color == KEY -> NfSeg(seg.text, blue, seg.bold)
                    seg.text.startsWith("Android ") -> NfSeg("$name (Pulse look) on " + seg.text, seg.color, seg.bold)
                    seg.text == "Pulse Terminal" || seg.text == "sh (Pulse Terminal)" -> NfSeg(if (seg.text.startsWith("sh")) "cmd (Pulse)" else "Command Prompt", seg.color, seg.bold)
                    else -> seg
                }
            }
        }
        val n = maxOf(art.size, right.size)
        return List(n) { i ->
            val left = art.getOrNull(i).orEmpty()
            val len = left.sumOf { it.text.length }
            left + NfSeg(" ".repeat(width - len)) + right.getOrElse(i) { emptyList() }
        }
    }

    /** The card in two columns: the logo lines, and the lines at its right (user@host, the phone's lines, the colour blocks). A screen that draws the columns side by side keeps the lines level whatever the font. */
    fun columns(ctx: Context, rows: Int = 99): Pair<List<String>, List<List<NfSeg>>> {
        val art = logo(Build.VERSION.SDK_INT)
        val info = info(ctx)
        val host = (Build.MODEL.ifBlank { "phone" }).lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
        val right = ArrayList<List<NfSeg>>()
        right.add(listOf(NfSeg("pulse", Color(0xFFFFFFFF), true), NfSeg("@", Color(0xFFFFFFFF)), NfSeg(host, KEY, true)))
        right.add(listOf(NfSeg("-".repeat("pulse@$host".length), Color(0xFFFFFFFF))))
        info.take(rows).forEach { (k, v) -> right.add(listOf(NfSeg(k, KEY, true), NfSeg(": "), NfSeg(v))) }
        right.add(emptyList())
        right.add(PALETTE.take(8).map { NfSeg("###", it) })
        right.add(PALETTE.drop(8).map { NfSeg("###", it) })
        return art to right
    }
}

/**
 * The card drawn in two columns, side by side: the logo, then the lines of the phone. Each column is one text with the same line height, so the lines of the phone start in one
 * column and stay level with the logo in any font. [shown] limits how many lines appear (the charging animation types them in).
 * [fs] is the largest letter size; the card measures its widest line in the monospace font and shrinks the letters until every line fits the width (and the height) it is
 * given, so no line wraps or is pushed out of its column on a narrow screen or with a large system font.
 */
@androidx.compose.runtime.Composable
fun NeofetchCard(art: List<String>, right: List<List<NfSeg>>, fs: Float, shown: Int = Int.MAX_VALUE) {
    val mono = androidx.compose.ui.text.font.FontFamily.Monospace
    fun logoText(n: Int) = androidx.compose.ui.text.buildAnnotatedString {
        art.take(n).forEachIndexed { row, line ->
            if (row > 0) append("\n")
            pushStyle(androidx.compose.ui.text.SpanStyle(color = NeofetchText.GREEN)); append(line); pop()
        }
    }
    fun rightText(n: Int) = androidx.compose.ui.text.buildAnnotatedString {
        right.take(n).forEachIndexed { i, line ->
            if (i > 0) append("\n")
            line.forEach { seg ->
                pushStyle(androidx.compose.ui.text.SpanStyle(color = seg.color ?: Color(0xFFE6E6E6), fontWeight = if (seg.bold) androidx.compose.ui.text.font.FontWeight.Bold else null)); append(seg.text); pop()
            }
        }
    }
    androidx.compose.foundation.layout.BoxWithConstraints {
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val density = androidx.compose.ui.platform.LocalDensity.current
        val cw = constraints.maxWidth; val ch = constraints.maxHeight
        val bw = constraints.hasBoundedWidth; val bh = constraints.hasBoundedHeight
        // measured once at 10 sp with every line (not only the ones typed in so far), so the size stays the same while the card is typed in
        val size = androidx.compose.runtime.remember(art, right, fs, cw, ch, density) {
            val ref = 10f
            val st = androidx.compose.ui.text.TextStyle(fontFamily = mono, fontSize = ref.sp, lineHeight = (ref * 1.25f).sp)
            val wl = if (art.isEmpty()) 0 else measurer.measure(logoText(art.size), st, softWrap = false).size.width
            val wr = if (right.isEmpty()) 0 else measurer.measure(rightText(right.size), st, softWrap = false).size.width
            val gap = with(density) { (ref * 1.6f).dp.toPx() }
            var f = fs
            val total = wl + wr + gap
            if (bw && total > 0f) f = minOf(f, ref * cw * 0.97f / total)
            val lines = maxOf(art.size, right.size)
            val hPx = with(density) { (ref * 1.25f).sp.toPx() } * lines
            if (bh && hPx > 0f) f = minOf(f, ref * ch * 0.97f / hPx)
            f.coerceAtLeast(1f)
        }
        val lh = (size * 1.25f).sp
        androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.Top) {
            if (art.isNotEmpty()) {
                androidx.compose.material3.Text(logoText(shown), fontFamily = mono, fontSize = size.sp, lineHeight = lh, maxLines = art.size, softWrap = false,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Clip)
                androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.width((size * 1.6f).dp))
            }
            androidx.compose.material3.Text(rightText(shown), fontFamily = mono, fontSize = size.sp, lineHeight = lh, maxLines = right.size.coerceAtLeast(1), softWrap = false,
                overflow = androidx.compose.ui.text.style.TextOverflow.Clip)
        }
    }
}
