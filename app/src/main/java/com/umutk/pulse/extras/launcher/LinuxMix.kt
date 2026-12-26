package com.umutk.pulse.extras.launcher

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.features.LinuxEnv
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Linux Mix: twenty distributions, and one desktop of all of them, on the launcher's Linux desktops. Each one is a desktop Pulse already draws (Plasma, GNOME, Cinnamon, Xfce) in that
 * distribution's own colours, with its logo on the menu, a wallpaper painted for it, its terminal colours and its prompt. The four desktops stay as they are
 * when no mix is on.
 */
internal object LinuxMix {
    /**
     * [look] and [desk]: the desktop it stands on; [accent], [base]: its colour and the grey of its windows; [sky]: its wallpaper's colours, [art] how it is painted
     * (0 waves, 1 rays, 2 facets, 3 hills, 4 rings, 5 grid); [term], [ink]: the terminal's ground and letters.
     */
    class Mix(val id: String, val name: String, val look: String, val desk: String, val accent: Color, val base: Color, val sky: List<Long>, val art: Int, val term: Long, val ink: Long = 0xFFE6E6E6, val host: String = id) {
        fun up(k: Float) = lerp(base, Color.White, k)
        fun down(k: Float) = lerp(base, Color.Black, k)
    }
    private fun m(id: String, name: String, look: String, desk: String, accent: Long, base: Long, art: Int, term: Long, vararg sky: Long, ink: Long = 0xFFE6E6E6) = Mix(id, name, look, desk, Color(accent), Color(base), sky.toList(), art, term, ink)

    val ALL = listOf(
        // all of them in one: Plasma among the stars, with the space taskbar
        m("mix", "Linux Mix", "kali", "kde", 0xFF3D8BFF, 0xFF0E1424, 4, 0xFF050A16, 0xFF02040A, 0xFF16264A, 0xFF7A5CFF),
        m("kali", "Kali Linux", "kali", "xfce", 0xFF367BF0, 0xFF23252E, 1, 0xFF000000, 0xFF0B1020, 0xFF16264A, 0xFF05070C),
        m("ubuntu", "Ubuntu", "ubuntu", "gnome", 0xFFE95420, 0xFF2C2C2C, 0, 0xFF300A24, 0xFF2C001E, 0xFF77216F, 0xFFE95420),
        m("parrot", "Parrot OS", "kali", "kde", 0xFF05EEFF, 0xFF1B2431, 2, 0xFF101A24, 0xFF061018, 0xFF0B3A4A, 0xFF0AA5B8),
        m("mint", "Linux Mint", "linuxmint", "cinnamon", 0xFF35A854, 0xFF2F2F2F, 4, 0xFF1E1E1E, 0xFF10261A, 0xFF1F5A34, 0xFF7BC47F),
        m("arch", "Arch Linux", "kali", "kde", 0xFF1793D1, 0xFF20242B, 1, 0xFF0C1014, 0xFF0A1018, 0xFF12364E, 0xFF1793D1),
        m("fedora", "Fedora", "debian", "gnome", 0xFF51A2DA, 0xFF242830, 3, 0xFF171421, 0xFF0B1B3A, 0xFF294172, 0xFF6FB7E8),
        m("zorin", "Zorin OS", "linuxmint", "cinnamon", 0xFF15A6F0, 0xFF23292E, 3, 0xFF14191D, 0xFF0B2A4A, 0xFF1576B8, 0xFF9FD8F5),
        m("debian", "Debian", "debian", "gnome", 0xFFD70A53, 0xFF2E2E32, 0, 0xFF1D1D20, 0xFF14060C, 0xFF5A1028, 0xFFD70A53),
        m("elementary", "elementary OS", "debian", "gnome", 0xFF64BAFF, 0xFF2D3035, 3, 0xFF252E32, 0xFF274B6E, 0xFF7FA9C6, 0xFFF3D9B8, ink = 0xFF94A3A5),
        m("blackarch", "BlackArch", "kali", "xfce", 0xFFE0212B, 0xFF141414, 5, 0xFF000000, 0xFF000000, 0xFF1A0406, 0xFF4A0A0E, ink = 0xFFD8D8D8),
        m("manjaro", "Manjaro", "kali", "kde", 0xFF35BF5C, 0xFF222D32, 2, 0xFF1B2224, 0xFF08201A, 0xFF13604A, 0xFF35BF5C),
        m("archcraft", "Archcraft", "debian", "xfce", 0xFF8FA1F0, 0xFF1E2128, 4, 0xFF1E2128, 0xFF14161C, 0xFF2B3252, 0xFFB48EDD, ink = 0xFFABB2BF),
        m("garuda", "Garuda Linux", "kali", "kde", 0xFFBD5CFF, 0xFF1D1830, 0, 0xFF181425, 0xFF120A24, 0xFF5B1E8C, 0xFFFF4D8D, ink = 0xFFE8DDFF),
        m("mx", "MX Linux", "debian", "xfce", 0xFF4F8FC0, 0xFF26292E, 1, 0xFF16181B, 0xFF101418, 0xFF2A3C4E, 0xFF7E98AE),
        m("opensuse", "openSUSE", "kali", "kde", 0xFF73BA25, 0xFF1F2A2C, 4, 0xFF101A1C, 0xFF0A2226, 0xFF17505A, 0xFF73BA25),
        m("nixos", "NixOS", "debian", "gnome", 0xFF7EBAE4, 0xFF242A35, 5, 0xFF151A22, 0xFF101A30, 0xFF35519A, 0xFF7EBAE4),
        m("pop", "Pop!_OS", "ubuntu", "gnome", 0xFFFAA41A, 0xFF332E2B, 2, 0xFF332F2D, 0xFF173B40, 0xFF48B9C7, 0xFFFAA41A, ink = 0xFFF2F2F2),
        m("rocky", "Rocky Linux", "debian", "gnome", 0xFF10B981, 0xFF25292B, 3, 0xFF141A18, 0xFF08221C, 0xFF0C5C46, 0xFF7FE3C0),
        m("alma", "AlmaLinux", "debian", "gnome", 0xFF4E86FF, 0xFF24272E, 4, 0xFF15171C, 0xFF0E1B3A, 0xFF24479A, 0xFFF0B429),
        m("lubuntu", "Lubuntu", "linuxmint", "cinnamon", 0xFF0A8BD6, 0xFF2A2E33, 0, 0xFF1B1E22, 0xFF06223A, 0xFF0C5B94, 0xFF6CC3F2))

    /** The mix [look] wears now, or null when it is the plain desktop. */
    fun of(look: String): Mix? { val id = LauncherPrefs.lxStr("mix.$look", ""); return if (id.isEmpty()) null else ALL.firstOrNull { it.id == id && it.look == look } }
    fun now(): Mix? = of(LauncherPrefs.look)
    /** Its colour, or the one picked in the control centre. */
    fun accent(m: Mix): Color = LauncherPrefs.lxStr("mix.accent.${m.look}", "").toLongOrNull()?.let { Color(it) } ?: m.accent
    fun accentOf(look: String): Color? = of(look)?.let { accent(it) }

    fun put(ctx: Context, m: Mix) {
        LauncherPrefs.setLx(ctx, "mix.${m.look}", m.id); LauncherPrefs.setLx(ctx, "mix.accent.${m.look}", ""); LauncherPrefs.setLx(ctx, "mix.wall.${m.look}", true)
        setLxDesk(ctx, distro(m.look), m.desk)
        switchLauncherLook(ctx, m.look)
        LauncherPrefs.wallFile = ""; LauncherPrefs.wallFileLand = ""; val space = m.id == "mix"; LauncherPrefs.setLx(ctx, "sky.wall", space); LauncherPrefs.setLx(ctx, "sky.bar", space); LauncherPrefs.save(ctx); LinuxWalls.rev++
    }
    fun off(ctx: Context) { LauncherPrefs.setLx(ctx, "mix.${LauncherPrefs.look}", ""); LauncherPrefs.setLx(ctx, "mix.icons", ""); LinuxWalls.rev++ }

    private val logos = HashMap<String, ImageBitmap?>()
    fun logo(ctx: Context, id: String): ImageBitmap? = synchronized(logos) { logos.getOrPut(id) { runCatching { com.umutk.pulse.extras.store.PackAssets.open(ctx, com.umutk.pulse.extras.store.PackAssets.LINUX, "kali/mix/$id.webp").use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull() } }

    // ---- windows
    /** A window frame of the desktop below, in the mix's own greys and colour. */
    fun tint(s: WinSkin, look: String): WinSkin { val m = of(look) ?: return s; val a = accent(m)
        return WinSkin(s.kind, SolidColor(m.base), Color(0xFFF2F2F2), m.base, s.frameWidth, s.corner, m.down(.28f), m.down(.1f), m.up(.07f), Color(0xFFF0F0F0), m.up(.55f), lerp(m.base, a, .4f), Color.White, a) }

    // ---- wallpaper
    private var painted: Pair<String, ImageBitmap>? = null
    /** Whether the painted wallpaper shows; another picture picked in the desktop's settings takes its place. */
    fun wallOn(look: String) = of(look) != null && LauncherPrefs.lxOn("mix.wall.$look", true)
    fun wall(ctx: Context, look: String, land: Boolean, side: Int): ImageBitmap? { val m = of(look) ?: return null; if (!wallOn(look)) return null
        val big = side.coerceIn(320, if (LauncherPrefs.lxOn("lite", false)) 900 else 1800); val key = "${m.id}$land$big"
        painted?.let { if (it.first == key) return it.second }
        return runCatching { paint(ctx, m, if (land) big else big * 9 / 20, if (land) big * 9 / 20 else big) }.getOrNull()?.also { painted = key to it } }

    fun paint(ctx: Context, m: Mix, w: Int, h: Int): ImageBitmap {
        val b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b); val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.DITHER_FLAG)
        val W = w.toFloat(); val H = h.toFloat(); val s = maxOf(W, H); val sky = m.sky.map { it.toInt() }.toIntArray(); val rnd = java.util.Random(m.id.hashCode().toLong())
        fun mix(k: Float): Int { val f = k.coerceIn(0f, 1f) * (sky.size - 1); val i = f.toInt().coerceAtMost(sky.size - 2); return lerp(Color(sky[i]), Color(sky[i + 1]), f - i).toArgb() }
        fun faint(col: Int, a: Int) = (col and 0xFFFFFF) or (a shl 24)
        p.shader = android.graphics.LinearGradient(0f, 0f, W * .5f, H, sky, null, android.graphics.Shader.TileMode.CLAMP); c.drawRect(0f, 0f, W, H, p); p.shader = null
        when (m.art) {
            0 -> for (i in 0 until 7) { val path = android.graphics.Path(); val y = H * (.38f + i * .1f); val amp = s * (.05f + rnd.nextFloat() * .06f); val sh = rnd.nextFloat() * W; path.moveTo(-10f, y)
                var x = -10f; while (x <= W + 20f) { path.lineTo(x, y + amp * kotlin.math.sin((x + sh) / s * 5.2f + i * .7f) + amp * .4f * kotlin.math.sin((x - sh) / s * 11f)); x += 6f }
                path.lineTo(W + 20f, H + 10f); path.lineTo(-10f, H + 10f); path.close(); p.shader = android.graphics.LinearGradient(0f, y - amp, 0f, H, faint(mix(.25f + i * .11f), 150), faint(mix(.05f + i * .06f), 210), android.graphics.Shader.TileMode.CLAMP); c.drawPath(path, p); p.shader = null }
            1 -> { val ox = W * .5f; val oy = H * .46f; for (i in 0 until 46) { val a = i / 46f * 6.2832f; val d = .022f + rnd.nextFloat() * .03f; val path = android.graphics.Path(); path.moveTo(ox, oy); path.lineTo(ox + kotlin.math.cos(a - d) * s, oy + kotlin.math.sin(a - d) * s); path.lineTo(ox + kotlin.math.cos(a + d) * s, oy + kotlin.math.sin(a + d) * s); path.close(); p.color = faint(mix(.5f + rnd.nextFloat() * .5f), 14 + rnd.nextInt(34)); c.drawPath(path, p) }
                p.shader = android.graphics.RadialGradient(ox, oy, s * .5f, faint(mix(1f), 130), faint(mix(.6f), 0), android.graphics.Shader.TileMode.CLAMP); c.drawRect(0f, 0f, W, H, p); p.shader = null }
            2 -> { val n = 7; val cell = s / n; val gx = (W / cell).toInt() + 3; val gy = (H / cell).toInt() + 3; val pts = Array(gy) { j -> Array(gx) { i -> floatArrayOf((i - 1 + rnd.nextFloat() * .7f) * cell, (j - 1 + rnd.nextFloat() * .7f) * cell) } }
                for (j in 0 until gy - 1) for (i in 0 until gx - 1) for (t in 0..1) { val q = if (t == 0) arrayOf(pts[j][i], pts[j][i + 1], pts[j + 1][i]) else arrayOf(pts[j][i + 1], pts[j + 1][i + 1], pts[j + 1][i]); val cx = (q[0][0] + q[1][0] + q[2][0]) / 3; val cy = (q[0][1] + q[1][1] + q[2][1]) / 3; val path = android.graphics.Path(); path.moveTo(q[0][0], q[0][1]); path.lineTo(q[1][0], q[1][1]); path.lineTo(q[2][0], q[2][1]); path.close()
                    p.color = mix(((cx / W) * .45f + (cy / H) * .5f + (rnd.nextFloat() - .5f) * .2f)); c.drawPath(path, p) } }
            3 -> { p.shader = android.graphics.RadialGradient(W * .68f, H * .36f, s * .34f, faint(mix(1f), 200), faint(mix(1f), 0), android.graphics.Shader.TileMode.CLAMP); c.drawRect(0f, 0f, W, H, p); p.shader = null; p.color = faint(-1, 190); c.drawCircle(W * .68f, H * .36f, s * .032f, p)
                for (i in 0 until 6) { val y = H * (.5f + i * .085f); val path = android.graphics.Path(); path.moveTo(-10f, H + 10f); var x = -10f; val f = 2.5f + i * .8f; val o = rnd.nextFloat() * 9f; while (x <= W + 20f) { val t = x / s; path.lineTo(x, y - s * .075f * (kotlin.math.abs(kotlin.math.sin(t * f * 1.7f + o)) + .35f * kotlin.math.abs(kotlin.math.sin(t * f * 5.3f + o * 2)) + .1f * kotlin.math.sin(t * f * 17f)) * (1f - i * .08f)); x += 4f }
                    path.lineTo(W + 20f, H + 10f); path.close(); p.color = lerp(Color(mix(.75f - i * .12f)), Color(0xFF05080C), i * .13f).toArgb(); c.drawPath(path, p) } }
            4 -> { val ox = W * .5f; val oy = H * .5f; p.style = android.graphics.Paint.Style.STROKE; for (i in 14 downTo 1) { p.strokeWidth = s * .021f; p.color = faint(mix(1f - i / 15f), 26 + (15 - i) * 7); val r = s * .05f * i; c.drawArc(ox - r, oy - r, ox + r, oy + r, rnd.nextInt(360).toFloat(), 200f + rnd.nextInt(130), false, p) }; p.style = android.graphics.Paint.Style.FILL }
            else -> { val r = s * .045f; val dx = r * 1.732f; var j = 0; var y = 0f; while (y < H + r * 2) { var x = if (j % 2 == 0) 0f else dx / 2; while (x < W + dx) { val path = android.graphics.Path(); for (k in 0 until 6) { val a = (k * 60 + 30) * .0174533f; val px = x + r * .93f * kotlin.math.cos(a); val py = y + r * .93f * kotlin.math.sin(a); if (k == 0) path.moveTo(px, py) else path.lineTo(px, py) }; path.close()
                val far = kotlin.math.hypot(x - W / 2, y - H / 2) / s; p.color = faint(mix((1f - far * 1.7f) + (rnd.nextFloat() - .5f) * .35f), (150 * (1f - far)).toInt().coerceIn(20, 150)); c.drawPath(path, p); x += dx }; y += r * 1.5f; j++ } } }
        logo(ctx, m.id)?.let { l -> val z = minOf(W, H) * .26f; val dst = android.graphics.RectF(W / 2 - z / 2, H * .46f - z / 2, W / 2 + z / 2, H * .46f + z / 2); p.shader = android.graphics.RadialGradient(W / 2, H * .46f, z * 1.2f, 0x66000000, 0, android.graphics.Shader.TileMode.CLAMP); c.drawCircle(W / 2, H * .46f, z * 1.2f, p); p.shader = null; p.isFilterBitmap = true; p.alpha = 235; val src = android.graphics.Bitmap.createBitmap(l.width, l.height, android.graphics.Bitmap.Config.ARGB_8888); val px = IntArray(l.width * l.height); l.readPixels(px); src.setPixels(px, 0, l.width, 0, 0, l.width, l.height); c.drawBitmap(src, null, dst, p) }
        return b.asImageBitmap()
    }

    /** What the terminal shows before the prompt sign. */
    fun host(look: String): String? = of(look)?.let { if (it.id == "kali") "kali@kali" else "user@${it.host}" }

    // ---- the tools of the hub, each a page Pulse can open in a window
    class Tool(val en: String, val trName: String, val icon: String, val route: String)
    class Shelf(val en: String, val trName: String, val tools: List<Tool>)
    val HUB = listOf(
        Shelf("Terminal and files", "Uçbirim ve dosyalar", listOf(Tool("Terminal", "Uçbirim", "terminal", "page:terminal"), Tool("File Manager", "Dosya Yöneticisi", "folder", "page:filestabs"), Tool("Linux Programs", "Linux Programları", "apps", "linux:apps"), Tool("Disk Usage", "Disk Kullanımı", "disk", "linux:disk"))),
        Shelf("System", "Sistem", listOf(Tool("System Monitor", "Sistem İzleyici", "performance", "linux:sysmon"), Tool("About this system", "Bu sistem hakkında", "info", "linux:settings:about"), Tool("Battery", "Pil", "battery", "battery"), Tool("Temperatures", "Sıcaklıklar", "performance", "tempgraph"))),
        Shelf("Network", "Ağ", listOf(Tool("Network Lab", "Ağ Laboratuvarı", "wifi", "netlab"), Tool("Data Usage", "Veri Kullanımı", "performance", "netusage"), Tool("Speed Test", "Hız Testi", "performance", "speedtest"), Tool("Browser", "Tarayıcı", "globe", "browser"))),
        Shelf("Development", "Geliştirme", listOf(Tool("Code Editor", "Kod Düzenleyici", "code", "code"), Tool("Text Editor", "Metin Düzenleyici", "notes", "linux:edit"))),
        Shelf("Packages", "Paketler", listOf(Tool("Software", "Yazılımlar", "download", "linux:store"), Tool("Updates", "Güncellemeler", "refresh", "linux:updates"))),
        Shelf("Privacy and security", "Gizlilik ve güvenlik", listOf(Tool("Kali Tools", "Kali Araçları", "lock", "linux:kali"), Tool("Clean up", "Temizlik", "delete", "cache"), Tool("Clipboard", "Pano", "clipboard", "linux:clip"))),
        Shelf("Desktop", "Masaüstü", listOf(Tool("Panel", "Panel", "laptop", "linux:settings:panel"), Tool("Wallpaper", "Duvar kâğıdı", "image", "linux:settings:desk"), Tool("Cursor", "İmleç", "pointer", "page:pointer"), Tool("Terminal colours", "Uçbirim renkleri", "palette", "linux:settings:term"), Tool("Screenshot", "Ekran görüntüsü", "camera", "linux:shot"))))
    val ACCENTS = listOf(0xFF367BF0, 0xFF1793D1, 0xFF05C7D9, 0xFF10B981, 0xFF35BF5C, 0xFF73BA25, 0xFFFAA41A, 0xFFE95420, 0xFFE0212B, 0xFFD70A53, 0xFFBD5CFF, 0xFF8FA1F0)
}

/** A desktop of [m] in little: its wallpaper's colours, the panel where it stands, a window and the logo. */
@Composable
private fun MixPicture(m: LinuxMix.Mix, modifier: Modifier) {
    val ctx = LocalContext.current; val logo = remember(m.id) { LinuxMix.logo(ctx, m.id) }
    Box(modifier.background(Brush.linearGradient(m.sky.map { Color(it) })).drawBehind {
        val w = size.width; val h = size.height; val bar = h * .09f; val top = m.desk == "gnome" || m.desk == "xfce"
        val dark = if (m.desk == "gnome") Color.Black else m.base
        if (m.desk == "kde") drawRoundRect(dark, Offset(w * .03f, h - bar * 1.3f), Size(w * .94f, bar), CornerRadius(bar * .3f)) else drawRect(dark, Offset(0f, if (top) 0f else h - bar), Size(w, bar))
        if (m.look == "ubuntu") drawRect(Color(0xCC111111), Offset(0f, bar), Size(w * .08f, h - bar)) else if (m.desk == "xfce") drawRoundRect(dark.copy(alpha = .9f), Offset(w * .3f, h - bar * 1.35f), Size(w * .4f, bar * 1.1f), CornerRadius(bar * .3f))
        val y = if (top) -h * .02f else 0f
        for (i in 0 until 4) { val cx = if (m.look == "ubuntu") w * .04f else if (m.desk == "gnome") return@drawBehind win(m, y) else if (m.desk == "xfce") w * (.36f + i * .09f) else w * (.12f + i * .07f); val cy = if (m.look == "ubuntu") h * (.2f + i * .15f) else if (m.desk == "xfce") h - bar * .8f else if (m.desk == "kde") h - bar * .8f else h - bar * .5f; drawCircle(listOf(m.accent, Color.White, m.up(.4f), m.accent)[i], bar * .26f, Offset(cx, cy)) }
        win(m, y)
    }, contentAlignment = Alignment.TopStart) { if (logo != null) Image(logo, null, Modifier.align(Alignment.Center).fillMaxWidth(.27f).aspectRatio(1f)) }
}
private fun androidx.compose.ui.graphics.drawscope.DrawScope.win(m: LinuxMix.Mix, dy: Float) { val w = size.width; val h = size.height; val x = w * .52f; val y = h * .5f + dy; val ww = w * .4f; val hh = h * .33f; val r = CornerRadius(h * .025f)
    drawRoundRect(Color(0x55000000), Offset(x + 2f, y + 3f), Size(ww, hh), r); drawRoundRect(m.down(.3f), Offset(x, y), Size(ww, hh), r); drawRoundRect(m.base, Offset(x, y), Size(ww, hh * .2f), r); drawCircle(m.accent, hh * .055f, Offset(x + ww - hh * .12f, y + hh * .1f))
    for (i in 0 until 4) drawRect(if (i == 0) m.accent else m.up(.35f), Offset(x + ww * .07f, y + hh * (.34f + i * .15f)), Size(ww * (.6f - i % 2 * .22f), hh * .045f)) }

/** The control centre of Linux Mix: the twenty desktops, how they are dressed, the tools and one library for every program. */
@Composable
fun LinuxMixCenter(start: Int = 0) {
    val k = lxKit(); val ctx = LocalContext.current; var tab by remember { mutableIntStateOf(start) }
    fun open(route: String, title: String) { if (LauncherPrefs.windowedApps && LauncherPrefs.look in LINUX_LOOKS) DesktopWindows.open(route, title) else openDesktopItem(ctx, "pulse:x:$route", LauncherPrefs.look) }
    LxBody(k) {
        LxTabs(k, listOf(tr("Desktops", "Masaüstleri"), tr("Dress", "Giysi"), tr("Tools", "Araçlar"), tr("Library", "Kitaplık")), tab) { tab = it }
        when (tab) {
            0 -> { val now = LinuxMix.now()
                BoxWithConstraints(Modifier.fillMaxSize()) { val n = (maxWidth / 170.dp).toInt().coerceIn(2, 5)
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LinuxMix.ALL.chunked(n).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { row.forEach { m -> val on = now?.id == m.id
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(k.panel).border(if (on) 2.dp else 1.dp, if (on) k.accent else k.line, RoundedCornerShape(10.dp)).clickable { if (on) LinuxMix.off(ctx) else LinuxMix.put(ctx, m) }) {
                                MixPicture(m, Modifier.fillMaxWidth().aspectRatio(1.6f))
                                Row(Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(m.name, color = k.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(when (m.desk) { "kde" -> "KDE Plasma"; "gnome" -> "GNOME"; "cinnamon" -> if (m.id == "lubuntu") "LXQt" else if (m.id == "zorin") "Zorin" else "Cinnamon"; else -> "Xfce" }, color = k.sub, fontSize = 11.sp) }; if (on) PIcon("check", k.accent, 18.dp) }
                            } }; repeat(n - row.size) { Spacer(Modifier.weight(1f)) } } } } } }
            1 -> MixDress(k, ::open)
            2 -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp)) {
                LinuxMix.HUB.forEach { s -> Text(tr(s.en, s.trName), color = k.sub, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
                    s.tools.chunked(4).forEach { r -> Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { r.forEach { t ->
                        Column(Modifier.weight(1f).clip(k.shape).background(k.panel).clickable { open(t.route, tr(t.en, t.trName)) }.padding(vertical = 11.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) { PIcon(t.icon, k.accent, 26.dp); Text(tr(t.en, t.trName), color = k.text, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
                        repeat(4 - r.size) { Spacer(Modifier.weight(1f)) } } } } }
            else -> MixLibrary(k)
        }
    }
}

@Composable
private fun MixDress(k: LxKit, open: (String, String) -> Unit) { val ctx = LocalContext.current; val look = LauncherPrefs.look.takeIf { it in LINUX_LOOKS } ?: return; val m = LinuxMix.of(look)
    @Composable fun Head(s: String) = Text(s, color = k.sub, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp, bottom = 7.dp))
    @Composable fun Pick(l: List<Pair<String, String>>, sel: String, set: (String) -> Unit) = Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { l.forEach { (id, n) -> LxButton(k, n, primary = id == sel) { set(id) } } }
    @Composable fun Flip(name: String, on: Boolean, set: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().clickable { set(!on) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) { Text(name, color = k.text, fontSize = 14.sp, modifier = Modifier.weight(1f)); Box(Modifier.size(38.dp, 20.dp).clip(CircleShape).background(if (on) k.accent else k.line), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) { Box(Modifier.padding(3.dp).size(14.dp).clip(CircleShape).background(Color.White)) } }
    @Composable fun Go(icon: String, name: String, route: String) = Row(Modifier.fillMaxWidth().clip(k.shape).clickable { open(route, name) }.padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) { PIcon(icon, k.accent, 20.dp); Text(name, color = k.text, fontSize = 14.sp, modifier = Modifier.padding(start = 12.dp).weight(1f)); PIcon("chevron", k.sub, 13.dp) }
    val lite = LauncherPrefs.lxOn("lite", false)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
        Head(tr("Graphics", "Grafik")); Pick(listOf("full" to "Full", "lite" to "Lite"), if (lite) "lite" else "full") { v -> LauncherPrefs.setLx(ctx, "lite", v == "lite"); if (v == "lite") { LauncherPrefs.linuxGlass = false; LauncherPrefs.save(ctx) }; LinuxWalls.rev++ }
        Head(tr("Desktop environment", "Masaüstü ortamı")); Pick(lxDesks(distro(look)), lxDesk(distro(look))) { setLxDesk(ctx, distro(look), it) }
        if (m != null) { Head(tr("Colour", "Renk")); val sel = LinuxMix.accent(m)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(9.dp)) { (listOf(m.accent) + LinuxMix.ACCENTS.map { Color(it) }.filter { it != m.accent }).forEach { c -> Box(Modifier.size(32.dp).clip(CircleShape).background(c).border(if (c == sel) 3.dp else 0.dp, if (c == sel) Color.White else Color.Transparent, CircleShape).clickable { LauncherPrefs.setLx(ctx, "mix.accent.$look", if (c == m.accent) "" else (c.toArgb().toLong() and 0xFFFFFFFFL).toString()) }) } }
            Flip(tr("Its own wallpaper", "Kendi duvar kâğıdı"), LinuxMix.wallOn(look)) { LauncherPrefs.setLx(ctx, "mix.wall.$look", it); LinuxWalls.rev++ } }
        Head(tr("Icons", "Simgeler")); Pick(listOf("" to tr("The desktop's", "Masaüstününki"), "flatremix" to "Flat Remix", "minty" to "Mint-Y", "adwaita" to "Adwaita"), LauncherPrefs.lxStr("mix.icons", "")) { LauncherPrefs.setLx(ctx, "mix.icons", it) }
        Head(tr("Effects", "Efektler"))
        Flip(tr("Glass panel", "Cam panel"), LauncherPrefs.linuxGlass) { LauncherPrefs.linuxGlass = it; LauncherPrefs.save(ctx) }
        Flip(tr("Window animations", "Pencere animasyonları"), LauncherPrefs.lxOn("kde.anim", true) && !lite) { LauncherPrefs.setLx(ctx, "kde.anim", it) }
        Flip(tr("Space taskbar", "Uzay görev çubuğu"), LauncherPrefs.lxOn("sky.bar", false)) { LauncherPrefs.setLx(ctx, "sky.bar", it) }
        Flip(tr("Matrix rain", "Matrix yağmuru"), LauncherPrefs.lxOn("matrix", false)) { LauncherPrefs.setLx(ctx, "matrix", it) }
        Head(tr("More", "Dahası")); Go("laptop", "Panel", "linux:settings:panel"); Go("pointer", tr("Cursor", "İmleç"), "page:pointer"); Go("image", tr("Wallpaper", "Duvar kâğıdı"), "linux:settings:desk"); Go("terminal", tr("Terminal colours", "Uçbirim renkleri"), "linux:settings:term"); Spacer(Modifier.padding(8.dp))
    } }

/** Every program the desktops offer in one list: what opens at once, what is installed and what can be put in. */
@Composable
private fun MixLibrary(k: LxKit) { val ctx = LocalContext.current; val app = ctx.applicationContext; var q by remember { mutableStateOf("") }; var only by remember { mutableStateOf("") }; var have by remember { mutableStateOf<Set<String>>(emptySet()) }
    LaunchedEffect(Unit) { have = withContext(Dispatchers.IO) { if (LinuxEnv.ready(app)) LinuxPkgs.installed(app).keys else emptySet() } }
    class Item(val name: String, val about: String, val icon: String, val kind: String, val go: () -> Unit)
    val look = LauncherPrefs.look
    val all = remember(have, look) { val own = LINUX_LOOKS.flatMap { LinuxApps.of(it) }.distinctBy { tr(it.en, it.trName).lowercase() }.map { a -> Item(tr(a.en, a.trName), "Pulse", a.icon, "ready") { openDesktopItem(ctx, "pulse:x:${a.route}", look) } }
        own + LinuxPkgs.CATS.flatMap { c -> c.pkgs.map { p -> val on = p.name in have; Item(tr(p.en, p.trName), p.name + "  ·  " + tr(c.en, c.trName), c.icon, if (on) "here" else "get") { if (on) LinuxPkgs.open(ctx, p.name) else openDesktopItem(ctx, "pulse:x:linux:store", look) } } } }
    val shown = remember(all, q, only) { all.filter { (only.isEmpty() || it.kind == only) && (q.isBlank() || it.name.contains(q.trim(), true) || it.about.contains(q.trim(), true)) }.sortedBy { it.name.lowercase() } }
    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp)) { LxField(k, q, tr("Search", "Ara"), Modifier.fillMaxWidth()) { q = it }
        Row(Modifier.padding(vertical = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("" to tr("All", "Tümü"), "ready" to tr("Ready", "Hazır"), "here" to tr("Installed", "Kurulu"), "get" to tr("Can be installed", "Kurulabilir")).forEach { (id, n) -> LxButton(k, n, primary = only == id) { only = id } } }
        LazyColumn(Modifier.fillMaxSize()) { items(shown) { it2 -> Row(Modifier.fillMaxWidth().clip(k.shape).clickable { it2.go() }.padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(k.panel), contentAlignment = Alignment.Center) { PIcon(it2.icon, k.accent, 20.dp) }
            Column(Modifier.padding(start = 11.dp).weight(1f)) { Text(it2.name, color = k.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(it2.about, color = k.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            PIcon(if (it2.kind == "get") "download" else "check", if (it2.kind == "get") k.sub else Color(0xFF3FB950), 17.dp) } } } } }

/** The logo of the mix that is on, or [other]. */
@Composable
internal fun MixLogo(look: String, size: Dp, other: @Composable () -> Unit) { val ctx = LocalContext.current; val m = LinuxMix.of(look); val b = remember(m?.id) { m?.let { LinuxMix.logo(ctx, it.id) } }; if (b != null) Image(b, null, Modifier.size(size)) else other() }
