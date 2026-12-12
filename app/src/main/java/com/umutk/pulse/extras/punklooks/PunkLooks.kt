// Pulse's own file (not ported): the Windows looks of Punk Store. tools/port_punkstore.py hooks them into the ported store
// (Design, palFor, the bevel and the design lists), so a new port of Punk Store keeps them.
package com.umutk.pulse.extras.punklooks

import androidx.compose.ui.graphics.Color
import com.umutk.pulse.extras.punk.Design
import com.umutk.pulse.extras.punk.Pal
import com.umutk.pulse.extras.punk.t

/** Microsoft Store on Windows 11, dark: Mica base, layered cards, the accent blue on the Get buttons, rounded 8 px corners. */
val PAL_WIN11 = Pal(Color(0xFF202020), Color(0xFF2B2B2B), Color(0xFF353535), Color(0xFF2D2D2D), Color(0xFF60CDFF), Color(0xFFFFFFFF), Color(0xFFC5C5C5),
    Color(0xFF1A86D9), Color(0xFF005FB8), Color(0xFF1C1C1C), Color(0xFF1C1C1C), Color(0xFF2B2B2B), Color(0xFF4CC2FF), Color(0xFF99EBFF),
    listOf(Color(0xFF0F2B46), Color(0xFF1F4E79), Color(0xFF4CC2FF)), 8,
    pGrad = listOf(Color(0xFF2B2B2B), Color(0xFF2B2B2B)), edgeHi = Color(0xFF3A3A3A), edgeLo = Color(0xFF1C1C1C),
    detailBg = Color(0xFF1C1C1C), box = Color(0xFF2B2B2B), buy = listOf(Color(0xFF2D2D2D), Color(0xFF2D2D2D)), wish = Color(0xFF1F3A4F))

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

/** The palette of a Windows look, or null for the store's own looks. */
fun winPal(d: Design): Pal? = when (d.name) {
    "WIN11" -> PAL_WIN11; "WIN10" -> PAL_WIN10; "WIN7" -> PAL_WIN7; "WINXP" -> PAL_WINXP; "WIN95" -> PAL_WIN95; else -> null
}

/** Windows 95 draws the raised edge, like Steam 2006. */
fun winBevel(p: Pal): Boolean = p === PAL_WIN95

/** The name and the line under it in the design lists. */
fun winTitle(d: Design): Pair<String, String> = when (d.name) {
    "WIN11" -> "Microsoft Store" to t("Windows 11: Mica, yuvarlak köşeler", "Windows 11: Mica, rounded corners")
    "WIN10" -> "Windows 10 Store" to t("Düz, köşeli, mavi vurgu", "Flat, square, blue accent")
    "WIN7" -> "Windows 7" to t("Aero camı, parlak çubuklar", "Aero glass, glossy bars")
    "WINXP" -> "Windows XP" to t("Luna mavisi, yeşil düğmeler", "Luna blue, green buttons")
    "WIN95" -> "Windows 95" to t("Turkuaz masaüstü, kabartmalı kenarlar", "Teal desktop, raised edges")
    else -> d.name to ""
}
