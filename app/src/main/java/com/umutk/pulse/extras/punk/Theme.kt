// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

class Pal(val bg: Color, val panel: Color, val panel2: Color, val card: Color, val blue: Color, val text: Color, val dim: Color,
          val greenA: Color, val greenB: Color, val top: Color, val topEnd: Color, val row: Color, val btn: Color, val link: Color, val hero: List<Color>, val corner: Int,
          val pGrad: List<Color> = emptyList(), val edgeHi: Color = Color.Transparent, val edgeLo: Color = Color.Transparent,
          val glossy: Boolean = false, val carbon: Boolean = false, val topAccent: Color? = null,
          val detailBg: Color? = null, val box: Color? = null, val buy: List<Color>? = null, val wish: Color? = null, val mica: Boolean = false)

/** Modern Steam mobil (kullanıcının ekran görüntülerinden örneklenen gerçek renkler): üst/alt çubuk #1F2127, sayfa/panel #2A2C34, arama #333842, mavi #1A9FFF, mağaza sayfası #121A24→#172330, kutu #1B2838, satın alma #3B4650 */
val PAL_MODERN = Pal(Color(0xFF1F2127), Color(0xFF2A2C34), Color(0xFF333842), Color(0xFF2A2C34), Color(0xFF66C0F4), Color(0xFFC7D5E0), Color(0xFF8F98A0),
    Color(0xFF75B022), Color(0xFF588A1B), Color(0xFF1F2127), Color(0xFF1F2127), Color(0xFF2A2C34), Color(0xFF1A9FFF), Color(0xFF67C1F5), listOf(Color(0xFF3B1E5E), Color(0xFFB8453A), Color(0xFFF2A33A)), 2,
    pGrad = listOf(Color(0xFF2A2C34), Color(0xFF2A2C34)), edgeHi = Color(0xFF343741), edgeLo = Color(0xFF1F2127), glossy = false, topAccent = null,
    detailBg = Color(0xFF131C27), box = Color(0xFF1B2838), buy = listOf(Color(0xFF3B4650), Color(0xFF3B4650)), wish = Color(0xFF233C4E))
/** 2013–2015: karbon siyahı/koyu gri istemci, yeşil vurgular (Steam'in o dönem yeşil "Yükle" düğmeleri) */
val PAL_2013 = Pal(Color(0xFF1B1B1B), Color(0xFF232323), Color(0xFF333333), Color(0xFF1F1F1F), Color(0xFFA4D007), Color(0xFFB8B6B4), Color(0xFF7C7C7C),
    Color(0xFF7DAE1E), Color(0xFF4A6B0C), Color(0xFF3A3A3A), Color(0xFF151515), Color(0xFF2A2A2A), Color(0xFF5C7E10), Color(0xFFA4D007), listOf(Color(0xFF0B0B0B), Color(0xFF2B3D0A), Color(0xFF7DAE1E)), 3,
    pGrad = listOf(Color(0xFF383838), Color(0xFF1E1E1E)), edgeHi = Color(0xFF505050), edgeLo = Color(0xFF080808), glossy = true, carbon = true, topAccent = Color(0xFFA4D007))
/** 2004–2006 (gerçek steam.styles değerleri): GreenBG 76,88,68 · LightGreenBG 90,106,80 · DarkGreenBG 62,70,55 · Maize 196,181,80 · Text 160,170,149 */
val PAL_2006 = Pal(Color(0xFF4C5844), Color(0xFF3E4637), Color(0xFF5A6A50), Color(0xFF3E4637), Color(0xFFC4B550), Color(0xFFD8DED3), Color(0xFFA0AA95),
    Color(0xFF8C9E6B), Color(0xFF5F6F47), Color(0xFF5A6A50), Color(0xFF3E4637), Color(0xFF455139), Color(0xFF5A6A50), Color(0xFFE5E2DF), listOf(Color(0xFF3E4637), Color(0xFF5A6A50), Color(0xFF889180)), 0,
    pGrad = listOf(Color(0xFF4A5640), Color(0xFF3E4637)), edgeHi = Color(0xFF889180), edgeLo = Color(0xFF282E22), topAccent = Color(0xFFC4B550))

/** Microsoft Store on Windows 11, dark: Mica base, layered cards, the accent blue on the Get buttons, rounded 8 px corners. */
// the cards, rows and boxes are acrylic: half see-through over the blurred wallpaper, as Windows 11 draws them (they were flat grey slabs)
val PAL_WIN11 = Pal(Color(0xFF202020), Color(0xB32B2B2B), Color(0xBF353535), Color(0x9E2D2D2D), Color(0xFF60CDFF), Color(0xFFFFFFFF), Color(0xFFC5C5C5),
    Color(0xFF1A86D9), Color(0xFF005FB8), Color(0xB31C1C1C), Color(0xB31C1C1C), Color(0x8C2B2B2B), Color(0xFF4CC2FF), Color(0xFF99EBFF),
    listOf(Color(0xFF0F2B46), Color(0xFF1F4E79), Color(0xFF4CC2FF)), 8,
    pGrad = listOf(Color(0x9E2B2B2B), Color(0x8C2B2B2B)), edgeHi = Color(0x33FFFFFF), edgeLo = Color(0x22000000),
    detailBg = Color(0x991C1C1C), box = Color(0x9E2B2B2B), buy = listOf(Color(0xB32D2D2D), Color(0xB32D2D2D)), wish = Color(0xB31F3A4F), mica = true)

/** The Windows 10 Store, dark: flat, square corners, the #0078D7 accent. */
val PAL_WIN10 = Pal(Color(0xFF171717), Color(0xFF1F1F1F), Color(0xFF2B2B2B), Color(0xFF1F1F1F), Color(0xFF3B9CFF), Color(0xFFFFFFFF), Color(0xFFA0A0A0),
    Color(0xFF0078D7), Color(0xFF005A9E), Color(0xFF1F1F1F), Color(0xFF1F1F1F), Color(0xFF1F1F1F), Color(0xFF0078D7), Color(0xFF3B9CFF),
    listOf(Color(0xFF003E6B), Color(0xFF0063B1), Color(0xFF0078D7)), 0,
    pGrad = listOf(Color(0xFF1F1F1F), Color(0xFF1F1F1F)),
    detailBg = Color(0xFF171717), box = Color(0xFF1F1F1F), buy = listOf(Color(0xFF2B2B2B), Color(0xFF2B2B2B)), wish = Color(0xFF0B3A5E))

/** Windows 7 Aero: dark glass, the blue title gradient with a gloss, the green of the progress bars. */
val PAL_WIN7 = Pal(Color(0xFF0F2236), Color(0xFF17324F), Color(0xFF234A72), Color(0xFF17324F), Color(0xFF6CC7FF), Color(0xFFFFFFFF), Color(0xFFA9C2D9),
    Color(0xFF4CB84C), Color(0xFF2B8A2B), Color(0xFF3A6EA5), Color(0xFF163A63), Color(0xFF1A3858), Color(0xFF2E7BC4), Color(0xFF8CD3FF),
    listOf(Color(0xFF0B2A4A), Color(0xFF1D5A92), Color(0xFF6CC7FF)), 6,
    pGrad = listOf(Color(0xFF1F4268), Color(0xFF12293F)), edgeHi = Color(0xFF6E9BC8), edgeLo = Color(0xFF081626), glossy = true, topAccent = Color(0xFF8CD3FF),
    detailBg = Color(0xFF0C1C2D), box = Color(0xFF17324F), buy = listOf(Color(0xFF2C5F94), Color(0xFF1B416A)), wish = Color(0xFF1F4A3A))

/** Windows XP Luna: the blue title bar, the green Start button, glossy bars, the dark Royale Noir body so the store's light text reads. */
val PAL_WINXP = Pal(Color(0xFF121522), Color(0xFF1C2238), Color(0xFF2A3354), Color(0xFF1C2238), Color(0xFF8AB4FF), Color(0xFFFFFFFF), Color(0xFFB4BED6),
    Color(0xFF4FB34F), Color(0xFF2E8B2E), Color(0xFF0058EE), Color(0xFF0A3FC4), Color(0xFF1A2036), Color(0xFF3A7BF2), Color(0xFF8AB4FF),
    listOf(Color(0xFF0A246A), Color(0xFF245EDC), Color(0xFF3C9B3C)), 6,
    pGrad = listOf(Color(0xFF26305A), Color(0xFF161B30)), edgeHi = Color(0xFF5A78D8), edgeLo = Color(0xFF080A14), glossy = true, topAccent = Color(0xFFF7A21B),
    detailBg = Color(0xFF0E1120), box = Color(0xFF1C2238), buy = listOf(Color(0xFF3C9B3C), Color(0xFF2A7A2A)), wish = Color(0xFF3A2E12))

/** Windows 95: the teal desktop, the navy title bar, square grey panels with the raised 3D edge. */
val PAL_WIN95 = Pal(Color(0xFF006A6A), Color(0xFF404040), Color(0xFF505050), Color(0xFF404040), Color(0xFFFFFF80), Color(0xFFFFFFFF), Color(0xFFC0C0C0),
    Color(0xFF000080), Color(0xFF000060), Color(0xFF000080), Color(0xFF000080), Color(0xFF404040), Color(0xFF000080), Color(0xFFFFFF80),
    listOf(Color(0xFF000080), Color(0xFF004C8C), Color(0xFF008080)), 0,
    pGrad = listOf(Color(0xFF404040), Color(0xFF404040)), edgeHi = Color(0xFFDFDFDF), edgeLo = Color(0xFF000000),
    detailBg = Color(0xFF005858), box = Color(0xFF404040), buy = listOf(Color(0xFF505050), Color(0xFF505050)), wish = Color(0xFF000060))

/** Handset Store's look (its Tokens.kt): pure black OLED chassis, #1C1C1E cards, hairline borders, the iOS blue accent, 20 dp rounded cards. */
val PAL_HANDSET = Pal(Color(0xFF000000), Color(0xFF1C1C1E), Color(0xFF2C2C2E), Color(0xFF1C1C1E), Color(0xFF0A84FF), Color(0xFFFFFFFF), Color(0xFF98989D),
    Color(0xFF30D158), Color(0xFF248A3D), Color(0xFF000000), Color(0xFF000000), Color(0xFF1C1C1E), Color(0xFF0A84FF), Color(0xFF64D2FF),
    listOf(Color(0xFF000000), Color(0xFF0A2A4D), Color(0xFF0A84FF)), 20,
    pGrad = listOf(Color(0xFF1C1C1E), Color(0xFF1C1C1E)), edgeHi = Color(0x14FFFFFF), edgeLo = Color(0x14FFFFFF),
    detailBg = Color(0xFF000000), box = Color(0xFF121214), buy = listOf(Color(0xFF0A84FF), Color(0xFF0A84FF)), wish = Color(0xFF2C2C2E))

/** Anlık temaya göre değişen Steam renkleri (Compose durumu: tema değişince arayüz kendiliğinden yenilenir). */
object Steam {
    var pal by mutableStateOf(PAL_MODERN)
    var material by mutableStateOf(false)
    var amoled by mutableStateOf(false)
    val bg get() = if (amoled) Color.Black else pal.bg
    val panel get() = if (amoled) Color(0xFF080808) else pal.panel
    val panel2 get() = if (amoled) Color(0xFF121212) else pal.panel2
    val card get() = if (amoled) Color(0xFF080808) else pal.card
    val blue get() = pal.blue; val text get() = pal.text; val dim get() = pal.dim
    val top get() = if (amoled) Color.Black else pal.top
    val topEnd get() = if (amoled) Color.Black else pal.topEnd
    val row get() = if (amoled) Color(0xFF090909) else pal.row
    val btn get() = if (amoled) Color(0xFF171717) else pal.btn
    val link get() = pal.link
    val greenA get() = pal.greenA; val greenB get() = pal.greenB; val hero get() = pal.hero; val corner get() = pal.corner
    val priceBg = Color(0xFF4C6B22)
    /** 2006 teması: sivri köşeli, kabartma (bevel) kenarlı */
    val bevel get() = pal === PAL_2006 || pal === PAL_WIN95
    val panelGrad get() = if (amoled) listOf(Color.Black, Color(0xFF080808)) else pal.pGrad
    val edgeHi get() = if (amoled) Color(0xFF181818) else pal.edgeHi
    val edgeLo get() = if (amoled) Color.Black else pal.edgeLo
    val glossy get() = pal.glossy; val carbon get() = pal.carbon; val topAccent get() = if (amoled) Color(0xFF202020) else pal.topAccent
    val detailBg get() = if (amoled) Color.Black else pal.detailBg ?: pal.bg
    val box get() = if (amoled) Color(0xFF080808) else pal.box ?: pal.panel
    val buy get() = if (amoled) listOf(Color(0xFF101010), Color(0xFF101010)) else pal.buy ?: listOf(pal.panel2, pal.panel)
    val wish get() = if (amoled) Color(0xFF0C0C0C) else pal.wish ?: pal.panel2
    /** Windows 11: Mica arka planı, sol dikey gezinme, Fluent tarzı üst çubuk */
    val win11 get() = pal === PAL_WIN11
    val mica get() = pal.mica && !amoled
    val topBrush get() = Brush.verticalGradient(if (amoled) listOf(Color.Black, Color.Black) else listOf(top, topEnd))
}

private fun steamScheme() = darkColorScheme(
    primary = Steam.blue, onPrimary = Color(0xFF0B1620),
    secondary = Steam.greenA, onSecondary = Color.White,
    background = Steam.bg, onBackground = Steam.text,
    surface = Steam.panel, onSurface = Steam.text,
    surfaceVariant = Steam.card, onSurfaceVariant = Steam.dim,
    surfaceContainer = Steam.panel, surfaceContainerHigh = Steam.panel2,
    outline = Steam.panel2,
)

@Composable
fun PunkTheme(design: Design, dark: Boolean, amoled: Boolean, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val scheme = if (design.steam) steamScheme() else run {
            val useDark = dark || amoled
            val base = if (Build.VERSION.SDK_INT >= 31) {
                if (useDark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
            } else if (useDark) darkColorScheme() else lightColorScheme()
            if (amoled) base.copy(
                background = Color.Black, surface = Color.Black,
                surfaceContainer = Color(0xFF0B0B0B), surfaceContainerHigh = Color(0xFF141414),
                surfaceContainerHighest = Color(0xFF1C1C1C), surfaceContainerLow = Color(0xFF050505),
                surfaceVariant = Color(0xFF121212),
            ) else base
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

fun palFor(d: Design) = when (d) {
    Design.STEAM2013 -> PAL_2013; Design.STEAM2006 -> PAL_2006
    Design.WIN11 -> PAL_WIN11; Design.WIN10 -> PAL_WIN10; Design.WIN7 -> PAL_WIN7; Design.WINXP -> PAL_WINXP; Design.WIN95 -> PAL_WIN95
    Design.HANDSET -> PAL_HANDSET
    else -> PAL_MODERN
}

/** The name of a look and the line under it, for the design lists and the theme picker. */
fun designTitle(d: Design): Pair<String, String> = when (d) {
    Design.STEAM -> "Steam" to t("Bugünkü Steam mobil", "Today's Steam mobile")
    Design.STEAM2013 -> "Steam 2013" to t("Karbon siyahı, yeşil vurgular", "Carbon black, green accents")
    Design.STEAM2006 -> "Steam 2006" to t("Zeytin yeşili, kabartmalı kenarlar", "Olive green, raised edges")
    Design.WIN11 -> "Microsoft Store" to t("Windows 11: Mica, yuvarlak köşeler", "Windows 11: Mica, rounded corners")
    Design.WIN10 -> "Windows 10 Store" to t("Düz, köşeli, mavi vurgu", "Flat, square, blue accent")
    Design.WIN7 -> "Windows 7" to t("Aero camı, parlak çubuklar", "Aero glass, glossy bars")
    Design.WINXP -> "Windows XP" to t("Luna mavisi, yeşil düğmeler", "Luna blue, green buttons")
    Design.WIN95 -> "Windows 95" to t("Turkuaz masaüstü, kabartmalı kenarlar", "Teal desktop, raised edges")
    Design.HANDSET -> "Handset" to t("Saf siyah OLED, yuvarlak kartlar, mavi vurgu", "Pure black OLED, rounded cards, blue accent")
    Design.MATERIAL -> "Material You" to t("Android'in kendi renkleri", "Android's own colours")
}
