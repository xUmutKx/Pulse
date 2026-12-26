package com.umutk.pulse.features

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

/**
 * A real monospace font inside the app (DejaVu Sans Mono, Latin only): the phone's own "monospace" can be a proportional font (a Samsung font style changes it too),
 * which pushed the ASCII logo out of shape and the columns out of line. The Terminal and every neofetch card draw with this one.
 */
val TermMono: FontFamily by lazy { FontFamily(Font(com.umutk.pulse.R.font.term_mono, FontWeight.Normal), Font(com.umutk.pulse.R.font.term_mono_bold, FontWeight.Bold)) }

/**
 * The colour the Terminal's card (logo, names) and its prompt are printed in. They are printed with one slot of the 256 colours, so a change shows at once on what already stands on
 * the screen: a tap on a colour block or `color` sets it; 0 is the look's own.
 */
object NfAccent {
    /** The slot of the 256 colours that is kept for it. */
    const val SLOT = 239
    private fun sp(c: Context) = c.applicationContext.getSharedPreferences("terminal", Context.MODE_PRIVATE)
    var tick by androidx.compose.runtime.mutableIntStateOf(0); private set
    fun get(c: Context): Int = sp(c).getInt("nfAccent", 0)
    /** Black would not be seen on black: it is the way back to the look's own. */
    fun set(c: Context, argb: Int) { sp(c).edit().putInt("nfAccent", if (argb and 0xFFFFFF == 0) 0 else argb or (0xFF shl 24)).apply(); tick++ }
    fun of(c: Context, look: String): Int = get(c).takeIf { it != 0 } ?: NeofetchText.accent(look)
    val NAMES = listOf("black", "red", "green", "yellow", "blue", "magenta", "cyan", "white", "peach", "rose", "mint", "cream", "sky", "lilac", "aqua", "snow")

    /** `color`: the blocks with their numbers; `color 12`, `color sky`, `color #ff88aa`, `color reset`. Returns what is printed and whether it was understood. */
    fun command(c: Context, args: List<String>): Pair<String, Boolean> {
        val e = "\u001B["; val a = args.firstOrNull()?.lowercase()?.trim()
        if (a == null || a == "-h" || a == "--help" || a == "help") return NeofetchText.PALETTE.chunked(8).mapIndexed { r, l ->
            l.withIndex().joinToString("") { (i, k) -> val t = k.toRgb(); "${e}48;5;${ansi256(t[0], t[1], t[2])};38;5;${if (r == 0 && i in intArrayOf(0, 4)) 231 else 16}m" + "${r * 8 + i}".padStart(3) + " ${e}0m" } }.joinToString("\n") +
            "\n" + NAMES.chunked(8).joinToString("\n") { it.joinToString(" ") } + "\ncolor <0-15 | name | #rrggbb | reset>" to true
        if (a in setOf("reset", "default", "off")) { set(c, 0); return "" to true }
        val n = a.toIntOrNull(); val at = if (n != null) n else NAMES.indexOf(a)
        val v = if (at in 0..15) NeofetchText.PALETTE[at].toRgb().let { (it[0] shl 16) or (it[1] shl 8) or it[2] } else a.removePrefix("#").takeIf { it.length == 6 }?.toIntOrNull(16) ?: return "color: $a?" to false
        set(c, v); return "${e}38;5;${SLOT}m██████${e}0m" to true
    }
    private fun Color.toRgb() = intArrayOf((red * 255 + .5f).toInt(), (green * 255 + .5f).toInt(), (blue * 255 + .5f).toInt())
}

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
    // xterm's own 8 colours, and under them their pastel ones; [NfAccent] takes one of them for the whole card
    internal val PALETTE = listOf(0xFF000000, 0xFFCD0000, 0xFF00CD00, 0xFFCDCD00, 0xFF0000EE, 0xFFCD00CD, 0xFF00CDCD, 0xFFE5E5E5,
        0xFFFFD7AF, 0xFFFFAFAF, 0xFFAFFFAF, 0xFFFFFFAF, 0xFFAFD7FF, 0xFFD7AFFF, 0xFFAFFFFF, 0xFFFFFFFF).map { Color(it) }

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

    private fun uptime(compact: Boolean = false): String {
        val m = SystemClock.elapsedRealtime() / 60000
        val d = m / 1440; val h = m % 1440 / 60; val mm = m % 60
        if (compact) return listOfNotNull(if (d > 0) "${d}d" else null, if (h > 0) "${h}h" else null, "${mm}m").joinToString(" ")
        return listOfNotNull(if (d > 0) "$d day${if (d > 1) "s" else ""}" else null, if (h > 0) "$h hour${if (h > 1) "s" else ""}" else null, "$mm min${if (mm != 1L) "s" else ""}").joinToString(", ")
    }

    private fun readFirst(path: String): String? = runCatching { File(path).readText().trim() }.getOrNull()

    /** The kernel without its build tail ("5.15.189-android13-8-33413713-abS911BXXSAFZG1" -> "5.15.189-android13"). */
    private fun shortKernel(k: String): String = Regex("^[^-]+-android\\d+").find(k)?.value ?: k.substringBefore('-')

    /** The lines of the card. [compact]: the short forms (kernel without its build tail, uptime as 2d 4h 9m, no ABI) for a narrow screen. */
    fun info(ctx: Context, compact: Boolean = false): List<Pair<String, String>> {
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
            "OS" to "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})" + if (compact) "" else " $abi",
            "Host" to "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
            "Kernel" to (System.getProperty("os.version")?.let { if (compact) shortKernel(it) else it } ?: "-"),
            "Uptime" to uptime(compact),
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

    private fun len(r: List<NfSeg>) = r.sumOf { it.text.length }

    /** A line cut to [cols] characters, with an ellipsis where it was cut. */
    private fun clip(r: List<NfSeg>, cols: Int): List<NfSeg> {
        if (len(r) <= cols) return r
        val out = ArrayList<NfSeg>(); var left = cols - 1
        for (sg in r) { if (left <= 0) break; val t = sg.text.take(left); out.add(NfSeg(t, sg.color, sg.bold)); left -= t.length }
        out.add(NfSeg("\u2026"))
        return out
    }

    private fun side(art: List<List<NfSeg>>, right: List<List<NfSeg>>): List<List<NfSeg>> {
        val width = (art.maxOfOrNull { len(it) } ?: 0) + 3
        return List(maxOf(art.size, right.size)) { i ->
            val left = art.getOrNull(i).orEmpty()
            left + NfSeg(" ".repeat(width - len(left))) + right.getOrElse(i) { emptyList() }
        }
    }

    /**
     * The card laid out for a screen [cols] characters wide (0: no limit), so no line wraps: the logo and the lines side by side when they fit (the full lines, else the short
     * ones), else the logo above and the short lines under it, each cut to the width.
     */
    private fun arrange(art: List<List<NfSeg>>, full: List<List<NfSeg>>, compact: () -> List<List<NfSeg>>, cols: Int): List<List<NfSeg>> {
        if (cols <= 0) return side(art, full)
        val aw = art.maxOfOrNull { len(it) } ?: 0
        if (aw + 3 + (full.maxOfOrNull { len(it) } ?: 0) <= cols) return side(art, full)
        val short = compact()
        if (aw + 3 + (short.maxOfOrNull { len(it) } ?: 0) <= cols) return side(art, short)
        val out = ArrayList<List<NfSeg>>()
        if (aw <= cols) {
            // the logo stands centred over the lines (as wide as the widest of them)
            val pad = (((short.maxOfOrNull { len(it) } ?: 0).coerceAtMost(cols) - aw) / 2).coerceAtLeast(0)
            art.forEach { out.add(if (pad > 0 && it.isNotEmpty()) listOf(NfSeg(" ".repeat(pad))) + it else it) }
            out.add(emptyList())
        }
        short.forEach { out.add(clip(it, cols)) }
        return out
    }

    /**
     * The whole card as coloured lines: the logo in the Android green and the info, then the colour blocks. [cols]: the width of the screen in characters (0: no limit);
     * a narrow screen gets the logo above the lines, so nothing wraps.
     */
    fun lines(ctx: Context, cols: Int = 0): List<List<NfSeg>> {
        val (art0, right) = columns(ctx)
        val art = art0.map { listOf(NfSeg(it.trimEnd(), GREEN)) }
        return arrange(art, right, { columns(ctx, compact = true).second }, cols)
    }

    /**
     * The card of the Windows desktops' Command Prompt: the logo of the Windows the look is (11, 10, 7, XP, 95) in its own colours, the phone's lines at its right (the OS line names that
     * Windows). The Terminal of Pulse keeps the Android robot.
     */
    fun windowsLines(ctx: Context, look: String, cols: Int = 0): List<List<NfSeg>> {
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
        fun right(compact: Boolean) = columns(ctx, compact = compact).second.map { line ->
            line.map { seg ->
                when {
                    seg.color == KEY -> NfSeg(seg.text, blue, seg.bold)
                    seg.text.startsWith("Android ") -> NfSeg((if (compact) "$name on " else "$name (Pulse look) on ") + seg.text, seg.color, seg.bold)
                    seg.text == "Pulse Terminal" || seg.text == "sh (Pulse Terminal)" -> NfSeg(if (seg.text.startsWith("sh")) "cmd (Pulse)" else "Command Prompt", seg.color, seg.bold)
                    else -> seg
                }
            }
        }
        return arrange(art, right(false), { right(true) }, cols)
    }

    /** The ASCII logos of neofetch (MIT) for the launcher's Linux looks, and each one's colour. */
    private val DISTRO_ART = mapOf(
        "kali" to (Color(0xFF367BF0) to listOf(
            "..............                    ",
            "            ..,;:ccc,.            ",
            "          ......''';lxO.          ",
            ".....''''..........,:ld;          ",
            "           .';;;:::;,,.x,         ",
            "      ..'''.            0Xxoc:,.  ",
            "    ....                ,ONkc;,;cokOdc',.",
            "   .                   OMo           ':ddo.",
            "                      dMc               :OO;",
            "                      0M.                 .:o.",
            "                      ;Wd",
            "                       ;XO,",
            "                         ,d0Odlc;,..",
            "                             ..',;:cdOOd::,.",
            "                                      .:d;.':;.",
            "                                         'd,  .'",
            "                                           ;l   ..",
            "                                            .o",
            "                                              c",
            "                                              .'",
            "                                               .")),
        "debian" to (Color(0xFFD70A53) to listOf(
            "       _,met\$\$\$\$\$gg.",
            "    ,g\$\$\$\$\$\$\$\$\$\$\$\$\$\$\$P.",
            "  ,g\$\$P\"        \"\"\"Y\$\$.\".",
            " ,\$\$P'              `\$\$\$.",
            "',\$\$P       ,ggs.     `\$\$b:",
            "`d\$\$'     ,\$P\"'   .    \$\$\$",
            " \$\$P      d\$'     ,    \$\$P",
            " \$\$:      \$\$.   -    ,d\$\$'",
            " \$\$;      Y\$b._   _,d\$P'",
            " Y\$\$.    `.`\"Y\$\$\$\$P\"'",
            " `\$\$b      \"-.__",
            "  `Y\$\$",
            "   `Y\$\$.",
            "     `\$\$b.",
            "       `Y\$\$b.",
            "          `\"Y\$b._",
            "              `\"\"\"")),
        "ubuntu" to (Color(0xFFE95420) to listOf(
            "            .-/+oossssoo+/-.            ",
            "        `:+ssssssssssssssssss+:`        ",
            "      -+ssssssssssssssssssyyssss+-      ",
            "    .ossssssssssssssssssdMMMNysssso.    ",
            "   /ssssssssssshdmmNNmmyNMMMMhssssss/   ",
            "  +ssssssssshmydMMMMMMMNddddyssssssss+  ",
            " /sssssssshNMMMyhhyyyyhmNMMMNhssssssss/ ",
            ".ssssssssdMMMNhsssssssssshNMMMdssssssss.",
            "+sssshhhyNMMNyssssssssssssyNMMMysssssss+",
            "ossyNMMMNyMMhsssssssssssssshmmmhssssssso",
            "ossyNMMMNyMMhsssssssssssssshmmmhssssssso",
            "+sssshhhyNMMNyssssssssssssyNMMMysssssss+",
            ".ssssssssdMMMNhsssssssssshNMMMdssssssss.",
            " /sssssssshNMMMyhhyyyyhdNMMMNhssssssss/ ",
            "  +sssssssssdmydMMMMMMMMddddyssssssss+  ",
            "   /ssssssssssshdmNNNNmyNMMMMhssssss/   ",
            "    .ossssssssssssssssssdMMMNysssso.    ",
            "      -+sssssssssssssssssyyyssss+-      ",
            "        `:+ssssssssssssssssss+:`        ",
            "            .-/+oossssoo+/-.            ")),
        "linuxmint" to (Color(0xFF8BC34A) to listOf(
            "             ...-:::::-...              ",
            "          .-MMMMMMMMMMMMMMM-.           ",
            "      .-MMMM`..-:::::::-..`MMMM-.       ",
            "    .:MMMM.:MMMMMMMMMMMMMMM:.MMMM:.     ",
            "   -MMM-M---MMMMMMMMMMMMMMMMMMM.MMM-    ",
            " `:MMM:MM`  :MMMM:....::-...-MMMM:MMM:` ",
            " :MMM:MMM`  :MM:`  ``    ``  `:MMM:MMM: ",
            ".MMM.MMMM`  :MM.  -MM.  .MM-  `MMMM.MMM.",
            ":MMM:MMMM`  :MM.  -MM-  .MM:  `MMMM-MMM:",
            ":MMM:MMMM`  :MM.  -MM-  .MM:  `MMMM:MMM:",
            ":MMM:MMMM`  :MM.  -MM-  .MM:  `MMMM-MMM:",
            ".MMM.MMMM`  :MM:--:MM:--:MM:  `MMMM.MMM.",
            " :MMM:MMM-  `-MMMMMMMMMMMM-`  -MMM-MMM: ",
            "  :MMM:MMM:`                `:MMM:MMM:  ",
            "   .MMM.MMMM:--------------:MMMM.MMM.   ",
            "     '-MMMM.-MMMMMMMMMMMMMMM-.MMMM-'    ",
            "       '.-MMMM``--:::::--``MMMM-.'      ",
            "            '-MMMMMMMMMMMMM-'           ",
            "               ``-:::::-``              ")),
    )
    /** The colour a look's own card is printed in. */
    fun accent(look: String): Int = when { look.startsWith("lx:") -> DISTRO_ART[look.removePrefix("lx:")]?.first ?: GREEN; look.startsWith("win:") -> Color(0xFF00A4EF); else -> GREEN }.let { (0xFF shl 24) or ((it.red * 255 + .5f).toInt() shl 16) or ((it.green * 255 + .5f).toInt() shl 8) or (it.blue * 255 + .5f).toInt() }
    private val DISTRO_NAME = mapOf("kali" to "Kali GNU/Linux Rolling", "debian" to "Debian GNU/Linux 13 (trixie)", "ubuntu" to "Ubuntu 26.04 LTS", "linuxmint" to "Linux Mint 22")
    private val DISTRO_DE = mapOf("kali" to "Plasma", "debian" to "Xfce", "ubuntu" to "GNOME", "linuxmint" to "Cinnamon")

    /** The card of the launcher's Linux looks: the distribution's own logo and colour, its name on the OS line, its desktop on DE, and the user of that system (kali@...). */
    fun linuxLines(ctx: Context, look: String, cols: Int = 0): List<List<NfSeg>> {
        val (col, art0) = DISTRO_ART[look] ?: return lines(ctx, cols)
        val user = when (look) { "kali" -> "kali"; "linuxmint" -> "mint"; else -> "user" }
        val art = art0.map { listOf(NfSeg(it.trimEnd(), col)) }
        fun right(compact: Boolean) = columns(ctx, compact = compact).second.map { line ->
            line.map { seg ->
                when {
                    seg.text == "pulse" && seg.bold -> NfSeg(user, col, true)
                    seg.color == KEY -> NfSeg(seg.text, col, seg.bold)
                    seg.text.startsWith("Android ") -> NfSeg((com.umutk.pulse.extras.launcher.LinuxMix.of(look)?.name ?: DISTRO_NAME[look] ?: look) + if (compact) "" else " on " + seg.text, seg.color, seg.bold)
                    seg.text == "Pulse Launcher" -> NfSeg((if (look == "debian" && com.umutk.pulse.extras.launcher.debGnome()) "GNOME 48" else DISTRO_DE[look]) ?: seg.text, seg.color, seg.bold)
                    seg.text == "sh (Pulse Terminal)" -> NfSeg(if (look == "kali") "zsh 5.9" else "bash 5.2", seg.color, seg.bold)
                    else -> seg
                }
            }
        }
        return arrange(art, right(false), { right(true) }, cols)
    }

    /** The card in two columns: the logo lines, and the lines at its right (user@host, the phone's lines, the colour blocks). A screen that draws the columns side by side keeps the lines level whatever the font. */
    fun columns(ctx: Context, rows: Int = 99, compact: Boolean = false): Pair<List<String>, List<List<NfSeg>>> {
        val art = logo(Build.VERSION.SDK_INT)
        val info = info(ctx, compact)
        val host = (Build.MODEL.ifBlank { "phone" }).lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
        val right = ArrayList<List<NfSeg>>()
        right.add(listOf(NfSeg("pulse", Color(0xFFFFFFFF), true), NfSeg("@", Color(0xFFFFFFFF)), NfSeg(host, KEY, true)))
        right.add(listOf(NfSeg("-".repeat("pulse@$host".length), Color(0xFFFFFFFF))))
        info.take(rows).forEach { (k, v) -> right.add(listOf(NfSeg(k, KEY, true), NfSeg(": "), NfSeg(v))) }
        right.add(emptyList())
        right.add(PALETTE.take(8).map { NfSeg("███", it) })
        right.add(PALETTE.drop(8).map { NfSeg("███", it) })
        return art to right
    }
}

/**
 * The card drawn in two columns: the logo, then the lines of the phone. Each column is one text with the same line height, so the lines of the phone start in one column and stay
 * level with the logo. [shown] limits how many lines appear (the charging animation types them in).
 * [fs] is the largest letter size; the card measures its lines in the app's own monospace font and shrinks the letters until every line fits the width (and the height) it is given,
 * so no line wraps. Where the logo above the lines gives larger letters (a screen standing up), the logo stands above them, centred.
 */
@androidx.compose.runtime.Composable
fun NeofetchCard(art: List<String>, right: List<List<NfSeg>>, fs: Float, shown: Int = Int.MAX_VALUE) {
    val mono = TermMono
    // the logo without its blank right edge, so a centred logo is really centred
    val logo = androidx.compose.runtime.remember(art) { art.map { it.trimEnd() } }
    fun logoText(n: Int) = androidx.compose.ui.text.buildAnnotatedString {
        logo.take(n).forEachIndexed { row, line ->
            if (row > 0) append("\n")
            pushStyle(androidx.compose.ui.text.SpanStyle(color = NeofetchText.GREEN)); append(line); pop()
        }
    }
    fun rightText(n: Int) = androidx.compose.ui.text.buildAnnotatedString {
        right.take(n).forEachIndexed { i, line ->
            if (i > 0) append("\n")
            line.forEach { seg ->
                pushStyle(androidx.compose.ui.text.SpanStyle(color = seg.color ?: Color(0xFFE6E6E6), fontWeight = if (seg.bold) FontWeight.Bold else null)); append(seg.text); pop()
            }
        }
    }
    androidx.compose.foundation.layout.BoxWithConstraints(contentAlignment = androidx.compose.ui.Alignment.Center) {
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val density = androidx.compose.ui.platform.LocalDensity.current
        val cw = constraints.maxWidth; val ch = constraints.maxHeight
        val bw = constraints.hasBoundedWidth; val bh = constraints.hasBoundedHeight
        // measured once at 10 sp with every line (not only the ones typed in so far), so the size stays the same while the card is typed in; the layout (side by side, or
        // the logo above) is the one that gives the larger letters
        val (size, stacked) = androidx.compose.runtime.remember(logo, right, fs, cw, ch, density) {
            val ref = 10f
            val st = androidx.compose.ui.text.TextStyle(fontFamily = mono, fontSize = ref.sp, lineHeight = (ref * 1.25f).sp)
            val wl = if (logo.isEmpty()) 0 else measurer.measure(logoText(logo.size), st, softWrap = false).size.width
            val wr = if (right.isEmpty()) 0 else measurer.measure(rightText(right.size), st, softWrap = false).size.width
            val gap = with(density) { (ref * 1.6f).dp.toPx() }
            val line = with(density) { (ref * 1.25f).sp.toPx() }
            fun fit(w: Float, rows: Int): Float {
                var f = fs
                if (bw && w > 0f) f = minOf(f, ref * cw * 0.97f / w)
                if (bh && rows > 0) f = minOf(f, ref * ch * 0.97f / (line * rows))
                return f.coerceAtLeast(1f)
            }
            val sideF = fit(wl + wr + (if (logo.isEmpty()) 0f else gap), maxOf(logo.size, right.size))
            val stackF = if (logo.isEmpty() || right.isEmpty()) 0f else fit(maxOf(wl, wr).toFloat(), logo.size + 1 + right.size)
            if (stackF > sideF * 1.15f) stackF to true else sideF to false
        }
        val lh = (size * 1.25f).sp
        val logoT: @androidx.compose.runtime.Composable () -> Unit = {
            androidx.compose.material3.Text(logoText(shown), fontFamily = mono, fontSize = size.sp, lineHeight = lh, maxLines = logo.size.coerceAtLeast(1), softWrap = false,
                overflow = androidx.compose.ui.text.style.TextOverflow.Clip)
        }
        val rightT: @androidx.compose.runtime.Composable () -> Unit = {
            androidx.compose.material3.Text(rightText(if (stacked) (shown - logo.size - 1).coerceAtLeast(0) else shown), fontFamily = mono, fontSize = size.sp, lineHeight = lh,
                maxLines = right.size.coerceAtLeast(1), softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Clip)
        }
        if (stacked) androidx.compose.foundation.layout.Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
            logoT()
            androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(lh.value.dp))
            rightT()
        } else androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.Top) {
            if (logo.isNotEmpty()) {
                logoT()
                androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.width((size * 1.6f).dp))
            }
            rightT()
        }
    }
}
