package com.umutk.pulse.extras.studio

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.umutk.pulse.tr

/**
 * The shared frame of the Studio's three editors, mini versions of the CraftApps (PhotoCraft, FilmCraft, SoundCraft):
 * their dark palettes (from the upstream egui themes), their lucide tool icons, a menu bar (menu titles in landscape,
 * all of them in the ⋮ menu), a tool rail on the left, an options bar, a tabbed panel dock and a status line.
 * View > Full screen in the ⋮ menu hides the system bars and every panel, leaving the canvas.
 */
internal data class CraftPal(
    val app: Color, val bar: Color, val panel: Color, val panel2: Color, val field: Color, val border: Color,
    val text: Color, val dim: Color, val faint: Color, val icon: Color, val hover: Color, val sel: Color,
    val accent: Color, val canvas: Color, val tab: Color,
    /** Corner of buttons and fields; the dialogs' is a little larger. Material rounds them, the Craft looks keep 4 dp. */
    val round: androidx.compose.ui.unit.Dp = 4.dp,
)

/** Material 3 dark surfaces with rounded controls: the Studio's default look (the Craft apps' own greys stay a choice in View). */
internal val CRAFT_MATERIAL = CraftPal(Color(0xFF121316), Color(0xFF1B1C20), Color(0xFF1E1F23), Color(0xFF26272C), Color(0xFF2C2D32), Color(0xFF3A3B41),
    Color(0xFFE4E2E6), Color(0xFFC6C5CC), Color(0xFF919096), Color(0xFFC6C5CC), Color(0xFF2E2F35), Color(0xFF384664), Color(0xFF4C82F0), Color(0xFF0E0F11), Color(0xFF1E1F23), 18.dp)

/** PhotoCraft's default "Pro" theme (Photoshop's second brightness, blue accent). */
internal val CRAFT_PHOTO = CraftPal(Color(0xFF535353), Color(0xFF535353), Color(0xFF424242), Color(0xFF4A4A4A), Color(0xFF454545), Color(0xFF3E3E3E),
    Color(0xFFEEEEEE), Color(0xFFD4D4D4), Color(0xFFA0A0A0), Color(0xFFE2E2E2), Color(0xFF626262), Color(0xFF6B6B6B), Color(0xFF378EF0), Color(0xFF282828), Color(0xFF4A4A4A))
/** FilmCraft's dark theme (black app, #1D1D1D panels, Premiere-like blue). */
internal val CRAFT_FILM = CraftPal(Color(0xFF000000), Color(0xFF1D1D1D), Color(0xFF1D1D1D), Color(0xFF242424), Color(0xFF0E0E0E), Color(0xFF303030),
    Color(0xFFD1D1D1), Color(0xFFB0B0B0), Color(0xFF6E6E6E), Color(0xFFB0B0B0), Color(0xFF2C2C2C), Color(0xFF333333), Color(0xFF2F6BDF), Color(0xFF000000), Color(0xFF1D1D1D))
/** SoundCraft's dark theme (DAW greys, steel blue accent). */
internal val CRAFT_SOUND = CraftPal(Color(0xFF1E1E1E), Color(0xFF161617), Color(0xFF252526), Color(0xFF2C2C2D), Color(0xFF1C1C1D), Color(0xFF0E0E0E),
    Color(0xFFD6D6D6), Color(0xFF969698), Color(0xFF606062), Color(0xFFC4C4C6), Color(0xFF4E4E50), Color(0xFF3A3A3C), Color(0xFF4084C4), Color(0xFF242425), Color(0xFF1E1E1F))

/** Full screen and the panel dock, shared by the three editors (View menu). */
internal object CraftView {
    var full by mutableStateOf(false)
    /** AMOLED black: the same layout with pure black chrome (View > AMOLED black), kept across launches. */
    var amoled by mutableStateOf(true)
    // AMOLED black by default, as every dark page of Pulse (a new key: an older grey choice is not kept); the grey of the Craft apps stays a choice
    fun load(c: Context) { amoled = c.getSharedPreferences("studio", 0).getBoolean("amoled2", true); loadMaterial(c) }
    fun setAmoled(c: Context, on: Boolean) { amoled = on; c.getSharedPreferences("studio", 0).edit().putBoolean("amoled2", on).apply() }
    /** Material look (default); off: the Craft apps' own themes. */
    var material by mutableStateOf(true)
    fun loadMaterial(c: Context) { material = c.getSharedPreferences("studio", 0).getBoolean("material", true) }
    fun setMaterial(c: Context, on: Boolean) { material = on; c.getSharedPreferences("studio", 0).edit().putBoolean("material", on).apply() }
    var panels by mutableStateOf(true)
    var tools by mutableStateOf(true)
}

/** [p] in AMOLED black when that is on. */
internal fun craftPal(p0: CraftPal): CraftPal { val p = if (CraftView.material) CRAFT_MATERIAL else p0; return if (!CraftView.amoled) p else p.copy(
    app = Color.Black, bar = Color.Black, panel = Color.Black, panel2 = Color(0xFF0A0A0A), field = Color(0xFF111111), border = Color(0xFF262626),
    hover = Color(0xFF1C1C1C), sel = if (CraftView.material) Color(0xFF26324A) else Color(0xFF2A2A2A), canvas = Color.Black, tab = Color(0xFF0A0A0A)) }

private val CR_PATHS: Map<String, String> = mapOf(
    "move" to "M12 2v20 M0 0m15 19-3 3-3-3 M0 0m19 9 3 3-3 3 M2 12h20 M0 0m5 9-3 3 3 3 M0 0m9 5 3-3 3 3",
    "hand" to "M18 11V6a2 2 0 0 0-2-2a2 2 0 0 0-2 2 M14 10V4a2 2 0 0 0-2-2a2 2 0 0 0-2 2v2 M10 10.5V6a2 2 0 0 0-2-2a2 2 0 0 0-2 2v8 M18 8a2 2 0 1 1 4 0v6a8 8 0 0 1-8 8h-2c-2.8 0-4.5-.86-5.99-2.34l-3.6-3.6a2 2 0 0 1 2.83-2.82L7 15",
    "brush" to "M0 0m11 10 3 3 M6.5 21A3.5 3.5 0 1 0 3 17.5a2.62 2.62 0 0 1-.708 1.792A1 1 0 0 0 3 21z M9.969 17.031 21.378 5.624a1 1 0 0 0-3.002-3.002L6.967 14.031",
    "eraser" to "M21 21H8a2 2 0 0 1-1.42-.587l-3.994-3.999a2 2 0 0 1 0-2.828l10-10a2 2 0 0 1 2.829 0l5.999 6a2 2 0 0 1 0 2.828L12.834 21 M0 0m5.082 11.09 8.828 8.828",
    "crop" to "M6 2v14a2 2 0 0 0 2 2h14 M18 22V8a2 2 0 0 0-2-2H2",
    "type" to "M12 4v16 M4 7V5a1 1 0 0 1 1-1h14a1 1 0 0 1 1 1v2 M9 20h6",
    "pipette" to "M0 0m12 9-8.414 8.414A2 2 0 0 0 3 18.828v1.344a2 2 0 0 1-.586 1.414A2 2 0 0 1 3.828 21h1.344a2 2 0 0 0 1.414-.586L15 12 M0 0m18 9 .4.4a1 1 0 1 1-3 3l-3.8-3.8a1 1 0 1 1 3-3l.4.4 3.4-3.4a1 1 0 1 1 3 3z M0 0m2 22 .414-.414",
    "paint-bucket" to "M11 7 6 2 M18.992 12H2.041 M21.145 18.38A3.34 3.34 0 0 1 20 16.5a3.3 3.3 0 0 1-1.145 1.88c-.575.46-.855 1.02-.855 1.595A2 2 0 0 0 20 22a2 2 0 0 0 2-2.025c0-.58-.285-1.13-.855-1.595 M0 0m8.5 4.5 2.148-2.148a1.205 1.205 0 0 1 1.704 0l7.296 7.296a1.205 1.205 0 0 1 0 1.704l-7.592 7.592a3.615 3.615 0 0 1-5.112 0l-3.888-3.888a3.615 3.615 0 0 1 0-5.112L5.67 7.33",
    "square" to "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2z",
    "circle" to "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0",
    "slash" to "M22 2 2 22",
    "undo-2" to "M9 14 4 9l5-5 M4 9h10.5a5.5 5.5 0 0 1 5.5 5.5a5.5 5.5 0 0 1-5.5 5.5H11",
    "redo-2" to "M0 0m15 14 5-5-5-5 M20 9H9.5A5.5 5.5 0 0 0 4 14.5A5.5 5.5 0 0 0 9.5 20H13",
    "ellipsis" to "M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0 M18 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0 M4 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0",
    "layers" to "M12.83 2.18a2 2 0 0 0-1.66 0L2.6 6.08a1 1 0 0 0 0 1.83l8.58 3.91a2 2 0 0 0 1.66 0l8.58-3.9a1 1 0 0 0 0-1.83z M2 12a1 1 0 0 0 .58.91l8.6 3.91a2 2 0 0 0 1.65 0l8.58-3.9A1 1 0 0 0 22 12 M2 17a1 1 0 0 0 .58.91l8.6 3.91a2 2 0 0 0 1.65 0l8.58-3.9A1 1 0 0 0 22 17",
    "eye" to "M2.062 12.348a1 1 0 0 1 0-.696 10.75 10.75 0 0 1 19.876 0 1 1 0 0 1 0 .696 10.75 10.75 0 0 1-19.876 0 M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
    "eye-off" to "M10.733 5.076a10.744 10.744 0 0 1 11.205 6.575 1 1 0 0 1 0 .696 10.747 10.747 0 0 1-1.444 2.49 M14.084 14.158a3 3 0 0 1-4.242-4.242 M17.479 17.499a10.75 10.75 0 0 1-15.417-5.151 1 1 0 0 1 0-.696 10.75 10.75 0 0 1 4.446-5.143 M0 0m2 2 20 20",
    "sliders-horizontal" to "M10 5H3 M12 19H3 M14 3v4 M16 17v4 M21 12h-9 M21 19h-5 M21 5h-7 M8 10v4 M8 12H3",
    "sparkles" to "M11.017 2.814a1 1 0 0 1 1.966 0l1.051 5.558a2 2 0 0 0 1.594 1.594l5.558 1.051a1 1 0 0 1 0 1.966l-5.558 1.051a2 2 0 0 0-1.594 1.594l-1.051 5.558a1 1 0 0 1-1.966 0l-1.051-5.558a2 2 0 0 0-1.594-1.594l-5.558-1.051a1 1 0 0 1 0-1.966l5.558-1.051a2 2 0 0 0 1.594-1.594z M20 2v4 M22 4h-4 M2 20a2 2 0 1 0 4 0a2 2 0 1 0 -4 0",
    "rotate-cw" to "M21 12a9 9 0 1 1-9-9c2.52 0 4.93 1 6.74 2.74L21 8 M21 3v5h-5",
    "arrow-left-right" to "M8 3 4 7l4 4 M4 7h16 M0 0m16 21 4-4-4-4 M20 17H4",
    "file-plus" to "M6 22a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h8a2.4 2.4 0 0 1 1.704.706l3.588 3.588A2.4 2.4 0 0 1 20 8v12a2 2 0 0 1-2 2z M14 2v5a1 1 0 0 0 1 1h5 M9 15h6 M12 18v-6",
    "folder-open" to "M0 0m6 14 1.5-2.9A2 2 0 0 1 9.24 10H20a2 2 0 0 1 1.94 2.5l-1.54 6a2 2 0 0 1-1.95 1.5H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h3.9a2 2 0 0 1 1.69.9l.81 1.2a2 2 0 0 0 1.67.9H18a2 2 0 0 1 2 2v2",
    "image" to "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2z M7 9a2 2 0 1 0 4 0a2 2 0 1 0 -4 0 M0 0m21 15-3.086-3.086a2 2 0 0 0-2.828 0L6 21",
    "scissors" to "M3 6a3 3 0 1 0 6 0a3 3 0 1 0 -6 0 M8.12 8.12 12 12 M20 4 8.12 15.88 M3 18a3 3 0 1 0 6 0a3 3 0 1 0 -6 0 M14.8 14.8 20 20",
    "gauge" to "M0 0m12 14 4-4 M3.34 19a10 10 0 1 1 17.32 0",
    "play" to "M5 5a2 2 0 0 1 3.008-1.728l11.997 6.998a2 2 0 0 1 .003 3.458l-12 7A2 2 0 0 1 5 19z",
    "pause" to "M15 4h2a1 1 0 0 1 1 1v14a1 1 0 0 1 -1 1h-2a1 1 0 0 1 -1 -1v-14a1 1 0 0 1 1 -1z M7 4h2a1 1 0 0 1 1 1v14a1 1 0 0 1 -1 1h-2a1 1 0 0 1 -1 -1v-14a1 1 0 0 1 1 -1z",
    "zoom-in" to "M3 11a8 8 0 1 0 16 0a8 8 0 1 0 -16 0 M21 21L16.65 16.65 M11 8L11 14 M8 11L14 11",
    "x" to "M18 6 6 18 M0 0m6 6 12 12",
    "check" to "M20 6 9 17l-5-5",
    "plus" to "M5 12h14 M12 5v14",
    "arrow-up" to "M12 19V5 M5 12l7-7 7 7",
    "chart-spline" to "M3 3v18h18 M7 16c3-7 6 1 9-6 1-2 2-3 3-3",
    "sun-moon" to "M12 8a4 4 0 1 0 4 4 M12 2v2 M12 20v2 M4.9 4.9l1.4 1.4 M2 12h2 M4.9 19.1l1.4-1.4 M20 12a8 8 0 0 1-8 8",
    "scale" to "M12 3v18 M7 21h10 M3 7h18 M6 7l-3 7a3 3 0 0 0 6 0z M18 7l-3 7a3 3 0 0 0 6 0z",
    "aperture" to "M12 2a10 10 0 1 0 0 20 10 10 0 1 0 0-20 M14.3 8l5.7 9.9 M9.7 8h11.5 M7.4 12l5.7-9.9 M9.7 16L4 6.1 M14.3 16H2.8 M16.6 12l-5.7 9.9",
    "square-half" to "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z M12 3v18 M12 8l9-0 M12 13h9 M12 18h8",
    "repeat" to "M17 2l4 4-4 4 M3 11V10a4 4 0 0 1 4-4h14 M7 22l-4-4 4-4 M21 13v1a4 4 0 0 1-4 4H3",
    "triangle" to "M10.3 3.9L1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z",
    "circle-dot" to "M12 2a10 10 0 1 0 0 20 10 10 0 1 0 0-20 M12 11a1 1 0 1 0 0 2 1 1 0 1 0 0-2",
    "move-right" to "M18 8l4 4-4 4 M2 12h20",
    "loader" to "M12 2v4 M16.2 7.8l2.9-2.9 M18 12h4 M16.2 16.2l2.9 2.9 M12 18v4 M4.9 19.1l2.9-2.9 M2 12h4 M4.9 4.9l2.9 2.9",
    "waves" to "M2 6c.6.5 1.2 1 2.5 1C7 7 7 5 9.5 5c2.6 0 2.4 2 5 2 2.5 0 2.5-2 5-2 1.3 0 1.9.5 2.5 1 M2 12c.6.5 1.2 1 2.5 1 2.5 0 2.5-2 5-2 2.6 0 2.4 2 5 2 2.5 0 2.5-2 5-2 1.3 0 1.9.5 2.5 1 M2 18c.6.5 1.2 1 2.5 1 2.5 0 2.5-2 5-2 2.6 0 2.4 2 5 2 2.5 0 2.5-2 5-2 1.3 0 1.9.5 2.5 1",
    "wand-sparkles" to "M21.6 2.4a1.2 1.2 0 0 0-1.7 0L2.4 19.9a1.2 1.2 0 0 0 0 1.7l0 0a1.2 1.2 0 0 0 1.7 0L21.6 4.1a1.2 1.2 0 0 0 0-1.7z M14 7l3 3 M5 6v4 M19 14v4 M10 2v2 M7 8H3 M21 16h-4 M11 3H9",
    "pencil" to "M21.2 6.8a2.8 2.8 0 0 0-4-4L3.8 16.2a2 2 0 0 0-.5.8l-1.3 4.4a.5.5 0 0 0 .6.6l4.4-1.3a2 2 0 0 0 .8-.5z M15 5l4 4",
    "highlighter" to "M9 11l-6 6v3h9l3-3 M22 12l-4.6 4.6a2 2 0 0 1-2.8 0l-5.2-5.2a2 2 0 0 1 0-2.8L14 4",
    "spray-can" to "M3 3h.01 M7 5h.01 M11 7h.01 M3 7h.01 M7 9h.01 M3 11h.01 M15 5h4v4h-4z M15 9h4a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2h-4a2 2 0 0 1-2-2v-9a2 2 0 0 1 2-2z",
    "pen-line" to "M12 20h9 M16.4 3.6a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4z",
    "arrow-down" to "M12 5v14 M19 12l-7 7-7-7",
    "trash" to "M10 11v6 M14 11v6 M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6 M3 6h18 M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2",
    "palette" to "M12 22a1 1 0 0 1 0-20 10 9 0 0 1 10 9 5 5 0 0 1-5 5h-2.25a1.75 1.75 0 0 0-1.4 2.8l.3.4a1.75 1.75 0 0 1-1.4 2.8z M13 6.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0 M17 10.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0 M6 12.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0 M8 7.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0",
    "sun" to "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0 M12 2v2 M12 20v2 M0 0m4.93 4.93 1.41 1.41 M0 0m17.66 17.66 1.41 1.41 M2 12h2 M20 12h2 M0 0m6.34 17.66-1.41 1.41 M0 0m19.07 4.93-1.41 1.41",
    "contrast" to "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0 M12 2a10 10 0 0 0 0 20z",
    "droplet" to "M12 22a7 7 0 0 0 7-7c0-2-1-3.9-3-5.5s-3.5-4-4-6.5c-.5 2.5-2 4.9-4 6.5C6 11.1 5 13 5 15a7 7 0 0 0 7 7z",
    "house" to "M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8 M3 10a2 2 0 0 1 .709-1.528l7-5.999a2 2 0 0 1 2.582 0l7 5.999A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z",
    "scan-line" to "M3 7V5a2 2 0 0 1 2-2h2 M17 3h2a2 2 0 0 1 2 2v2 M21 17v2a2 2 0 0 1-2 2h-2 M7 21H5a2 2 0 0 1-2-2v-2 M7 12h10",
    "maximize-2" to "M15 3h6v6 M0 0m21 3-7 7 M0 0m3 21 7-7 M9 21H3v-6",
    "clock" to "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0 M12 6v6l4 2",
    "minus" to "M5 12h14",
    "square-dashed" to "M5 3a2 2 0 0 0-2 2 M19 3a2 2 0 0 1 2 2 M21 19a2 2 0 0 1-2 2 M5 21a2 2 0 0 1-2-2 M9 3h1 M9 21h1 M14 3h1 M14 21h1 M3 9v1 M21 9v1 M3 14v1 M21 14v1",
    "wand" to "M15 4V2 M15 16v-2 M8 9h2 M20 9h2 M17.8 11.8 19 13 M15 9h.01 M17.8 6.2 19 5 M0 0m3 21 9-9 M12.2 6.2 11 5",
    "mic" to "M12 19v3 M19 10v2a7 7 0 0 1-14 0v-2 M12 2a3 3 0 0 1 3 3v7a3 3 0 0 1-6 0V5a3 3 0 0 1 3-3z",
    "music" to "M9 18V5l12-2v13 M3 18a3 3 0 1 0 6 0a3 3 0 1 0-6 0 M15 16a3 3 0 1 0 6 0a3 3 0 1 0-6 0",
    "film" to "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z M7 3v18 M3 7.5h4 M3 12h18 M3 16.5h4 M17 3v18 M17 7.5h4 M17 16.5h4",
    "save" to "M15.2 3a2 2 0 0 1 1.4.6l3.8 3.8a2 2 0 0 1 .6 1.4V19a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z M17 21v-7a1 1 0 0 0-1-1H8a1 1 0 0 0-1 1v7 M7 3v4a1 1 0 0 0 1 1h7",
    "volume" to "M11 4.702a.705.705 0 0 0-1.203-.498L6.413 7.587A1.4 1.4 0 0 1 5.416 8H3a1 1 0 0 0-1 1v6a1 1 0 0 0 1 1h2.416a1.4 1.4 0 0 1 .997.413l3.383 3.384A.705.705 0 0 0 11 19.298z M16 9a5 5 0 0 1 0 6 M19.364 18.364a9 9 0 0 0 0-12.728",
    "stop" to "M7 5h10a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z",
    "moon" to "M20.985 12.486a9 9 0 1 1-9.473-9.472c.405-.022.617.46.402.803a6 6 0 0 0 8.268 8.268c.344-.215.825-.004.803.401",
    "swatch-book" to "M11 17a4 4 0 0 1-8 0V5a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2Z M16.7 13H19a2 2 0 0 1 2 2v4a2 2 0 0 1-2 2H7 M 7 17h.01 M0 0m11 8 2.3-2.3a2.4 2.4 0 0 1 3.404.004L18.6 7.6a2.4 2.4 0 0 1 .026 3.434L9.9 19.8",
    "app-window" to "M4 4h16a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-16a2 2 0 0 1 -2 -2v-12a2 2 0 0 1 2 -2z M10 4v4 M2 8h20 M6 4v4",
    "copy" to "M10 8h10a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H10a2 2 0 0 1-2-2V10a2 2 0 0 1 2-2z M4 16c-1.1 0-2-.9-2-2V4c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2",
    "image-plus" to "M16 5h6 M19 2v6 M21 11.5V19a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h7.5 M21 15l-3.086-3.086a2 2 0 0 0-2.828 0L6 21 M7 9a2 2 0 1 0 4 0a2 2 0 1 0-4 0",
    "video-plus" to "M4 6h10a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2z M16 10l6-4v12l-6-4 M9 9v6 M6 12h6",
    "fade-in" to "M2 20L22 4 M2 20h20 M22 4v16",
    "fade-out" to "M2 4l20 16 M2 20h20 M2 4v16",
    "chevron-left" to "M15 18l-6-6 6-6",
    "chevron-right" to "M9 18l6-6-6-6",
    "rectangle-horizontal" to "M4 6h16a2 2 0 0 1 2 2v8a2 2 0 0 1 -2 2h-16a2 2 0 0 1 -2 -2v-8a2 2 0 0 1 2 -2z",
)
private val crCache = HashMap<String, Path>()

/** A lucide icon as the CraftApps draw it: a 2 px round stroke on a 24 grid. */
@Composable
internal fun CrIcon(name: String, tint: Color, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    val p = remember(name) { crCache.getOrPut(name) { runCatching { PathParser().parsePathString(CR_PATHS[name] ?: "M4 12h16").toPath() }.getOrElse { Path() } } }
    Canvas(modifier.size(size)) {
        val k = this.size.minDimension / 24f
        scale(k, pivot = Offset.Zero) { drawPath(p, tint, style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
    }
}

@Composable
internal fun CrBtn(pal: CraftPal, icon: String, on: Boolean = false, enabled: Boolean = true, tint: Color? = null, size: Dp = 36.dp, click: () -> Unit) {
    Box(Modifier.size(size).clip(RoundedCornerShape(minOf(pal.round, size / 2))).background(if (on) pal.sel else Color.Transparent).clickable(enabled = enabled) { click() }, contentAlignment = Alignment.Center) {
        CrIcon(icon, tint ?: if (!enabled) pal.faint else if (on) pal.text else pal.icon, size * .52f)
    }
}

@Composable
internal fun CrText(pal: CraftPal, text: String, primary: Boolean = false, on: Boolean = false, icon: String? = null, click: () -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(pal.round)).background(if (primary) pal.accent else if (on) pal.sel else pal.field)
        .border(1.dp, if (primary) pal.accent else pal.border, RoundedCornerShape(pal.round)).clickable { click() }.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { CrIcon(icon, if (primary) Color.White else pal.icon, 15.dp); Spacer(Modifier.width(6.dp)) }
        Text(text, color = if (primary) Color.White else pal.text, fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
internal fun CrSlider(pal: CraftPal, label: String, value: Float, range: ClosedFloatingPointRange<Float>, fmt: (Float) -> String = { it.toInt().toString() }, modifier: Modifier = Modifier.fillMaxWidth(), change: (Float) -> Unit) {
    Column(modifier.padding(vertical = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = pal.dim, fontSize = 12.sp, maxLines = 1, modifier = Modifier.weight(1f))
            Text(fmt(value), color = pal.text, fontSize = 12.sp)
        }
        Slider(value, change, valueRange = range, modifier = Modifier.height(26.dp),
            colors = SliderDefaults.colors(thumbColor = pal.text, activeTrackColor = pal.accent, inactiveTrackColor = pal.field))
    }
}

/** A labelled slider sized for the options bar. */
@Composable
internal fun CrBarSlider(pal: CraftPal, label: String, value: Float, range: ClosedFloatingPointRange<Float>, fmt: (Float) -> String = { it.toInt().toString() }, change: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = pal.dim, fontSize = 12.sp)
        Slider(value, change, valueRange = range, modifier = Modifier.width(110.dp).height(30.dp).padding(horizontal = 6.dp),
            colors = SliderDefaults.colors(thumbColor = pal.text, activeTrackColor = pal.accent, inactiveTrackColor = pal.field))
        Text(fmt(value), color = pal.text, fontSize = 12.sp, modifier = Modifier.widthIn(min = 30.dp))
        Spacer(Modifier.width(10.dp))
    }
}

@Composable
internal fun CrHeader(pal: CraftPal, text: String) {
    Text(text, color = pal.faint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
}

@Composable
internal fun CrDialog(pal: CraftPal, title: String, dismiss: () -> Unit, body: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = dismiss) {
        val dr = if (pal.round > 6.dp) 28.dp else 6.dp
        Column(Modifier.widthIn(max = 440.dp).clip(RoundedCornerShape(dr)).background(pal.panel2).border(1.dp, pal.border, RoundedCornerShape(dr))) {
            Row(Modifier.fillMaxWidth().background(pal.bar).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = pal.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                CrBtn(pal, "x", size = 34.dp) { dismiss() }
            }
            Column(Modifier.padding(12.dp), content = body)
        }
    }
}

internal class CrItem(val label: String, val icon: String? = null, val checked: Boolean? = null, val enabled: Boolean = true, val act: () -> Unit)
internal class CrMenu(val title: String, val items: List<CrItem>)
internal class CrTab(val icon: String, val title: String, val body: @Composable ColumnScope.() -> Unit)

/** a drop-down list of [items] under the thing it sits in (a layer's ⋮ menu, the blend modes) */
@Composable
internal fun CrPopup(pal: CraftPal, open: Boolean, close: () -> Unit, items: List<CrItem>) = CrMenuList(pal, open, close, listOf(CrMenu("", items)))

@Composable
private fun CrMenuList(pal: CraftPal, open: Boolean, close: () -> Unit, menus: List<CrMenu>) {
    DropdownMenu(open, close, containerColor = pal.panel2, modifier = Modifier.heightIn(max = (LocalConfiguration.current.screenHeightDp * .8f).dp)) {
        menus.forEachIndexed { i, m ->
            if (menus.size > 1) {
                if (i > 0) HorizontalDivider(color = pal.border)
                Text(m.title, color = pal.faint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
            }
            m.items.forEach { it ->
                DropdownMenuItem(
                    text = { Text(it.label, color = if (it.enabled) pal.text else pal.faint, fontSize = 13.sp) },
                    leadingIcon = { CrIcon(it.icon ?: "", if (it.icon == null) Color.Transparent else pal.icon, 18.dp) },
                    trailingIcon = if (it.checked == true) ({ CrIcon("check", pal.accent, 16.dp) }) else null,
                    enabled = it.enabled,
                    onClick = { close(); it.act() },
                    modifier = Modifier.height(40.dp),
                )
            }
        }
    }
}

private tailrec fun Context.activity(): Activity? = when (this) { is Activity -> this; is ContextWrapper -> baseContext.activity(); else -> null }

@Composable
internal fun CraftShell(
    pal: CraftPal, app: String, file: String, menus: List<CrMenu>, onHome: () -> Unit,
    undo: (() -> Unit)? = null, canUndo: Boolean = false, redo: (() -> Unit)? = null, canRedo: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    rail: (@Composable ColumnScope.() -> Unit)? = null,
    options: (@Composable RowScope.() -> Unit)? = null,
    groups: List<List<CrTab>> = emptyList(),
    status: String = "",
    bottom: (@Composable () -> Unit)? = null,
    keys: ((androidx.compose.ui.input.key.KeyEvent) -> Boolean)? = null,
    canvas: @Composable BoxScope.() -> Unit,
) {
    val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val full = CraftView.full
    val view = LocalView.current
    DisposableEffect(full) {
        val w = view.context.activity()?.window
        val ctl = w?.let { WindowCompat.getInsetsController(it, view) }
        if (full) { ctl?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE; ctl?.hide(WindowInsetsCompat.Type.systemBars()) }
        else ctl?.show(WindowInsetsCompat.Type.systemBars())
        onDispose { ctl?.show(WindowInsetsCompat.Type.systemBars()) }
    }
    BackHandler(full) { CraftView.full = false }
    val viewTitle = tr("View", "Görünüm")
    val viewItems = listOf(
        CrItem(tr("Full screen", "Tam ekran"), "maximize-2", checked = full) { CraftView.full = !CraftView.full },
        CrItem(tr("Panels", "Paneller"), "layers", checked = CraftView.panels) { CraftView.panels = !CraftView.panels },
        CrItem(tr("Tools", "Araçlar"), "brush", checked = CraftView.tools) { CraftView.tools = !CraftView.tools },
        CrItem(tr("AMOLED black", "AMOLED siyah"), "moon", checked = CraftView.amoled) { CraftView.setAmoled(view.context, !CraftView.amoled) },
        CrItem("Material", "palette", checked = CraftView.material) { CraftView.setMaterial(view.context, !CraftView.material) },
    )
    val all = if (menus.any { it.title == viewTitle }) menus.map { if (it.title == viewTitle) CrMenu(it.title, it.items + viewItems.filter { v -> it.items.none { x -> x.label == v.label } }) else it } else menus + CrMenu(viewTitle, viewItems)

    val keyFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    if (keys != null) LaunchedEffect(Unit) { runCatching { keyFocus.requestFocus() } }
    Column(Modifier.fillMaxSize().background(pal.app).then(if (keys != null) Modifier.focusRequester(keyFocus).focusable().onPreviewKeyEvent { keys(it) } else Modifier)) {
        // menu bar
        Row(Modifier.fillMaxWidth().height(42.dp).background(pal.bar).padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            CrBtn(pal, "house") { onHome() }
            Text(app, color = pal.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 2.dp, end = 6.dp))
            if (land) all.forEach { m ->
                Box {
                    var o by remember { mutableStateOf(false) }
                    Text(m.title, color = pal.dim, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable { o = true }.padding(horizontal = 8.dp, vertical = 6.dp))
                    CrMenuList(pal, o, { o = false }, listOf(m))
                }
            }
            Text(file, color = pal.faint, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 6.dp))
            if (undo != null) CrBtn(pal, "undo-2", enabled = canUndo) { undo() }
            if (redo != null) CrBtn(pal, "redo-2", enabled = canRedo) { redo() }
            actions()
            if (groups.isNotEmpty() && !full) CrBtn(pal, "layers", on = CraftView.panels) { CraftView.panels = !CraftView.panels }
            Box {
                var o by remember { mutableStateOf(false) }
                CrBtn(pal, "ellipsis") { o = true }
                CrMenuList(pal, o, { o = false }, all)
            }
        }
        HorizontalDivider(color = pal.border)
        if (options != null && !full) {
            Row(Modifier.fillMaxWidth().height(40.dp).background(pal.panel2).horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, content = options)
            HorizontalDivider(color = pal.border)
        }
        val showRail = rail != null && !full && CraftView.tools
        val showDock = groups.isNotEmpty() && !full && CraftView.panels
        val railView: @Composable () -> Unit = {
            Column(Modifier.width(46.dp).fillMaxHeight().background(pal.panel).verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) { rail?.invoke(this) }
        }
        val work: @Composable (Modifier) -> Unit = { m -> Box(m.background(pal.canvas).clipToBounds(), content = canvas) }
        if (land) Row(Modifier.weight(1f).fillMaxWidth()) {
            if (showRail) railView()
            Column(Modifier.weight(1f).fillMaxHeight()) { work(Modifier.weight(1f).fillMaxWidth()); if (!full) bottom?.invoke() }
            if (showDock) Column(Modifier.width(290.dp).fillMaxHeight().background(pal.border), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                // the Photoshop Essentials column: one tab group above the other, the last (Layers) taking the rest
                groups.forEachIndexed { i, g -> Dock(pal, g, if (i == groups.lastIndex) Modifier.fillMaxWidth().weight(1f) else Modifier.fillMaxWidth().heightIn(max = 230.dp), true) }
            }
        } else Column(Modifier.weight(1f).fillMaxWidth()) {
            Row(Modifier.weight(1f).fillMaxWidth()) { if (showRail) railView(); work(Modifier.weight(1f).fillMaxHeight()) }
            if (!full) bottom?.invoke()
            if (showDock) Dock(pal, groups.flatten(), Modifier.fillMaxWidth().heightIn(max = (LocalConfiguration.current.screenHeightDp * .42f).dp), false)
        }
        if (status.isNotEmpty() && !full) Text(status, color = pal.faint, fontSize = 11.sp, maxLines = 1, modifier = Modifier.fillMaxWidth().background(pal.bar).padding(horizontal = 10.dp, vertical = 3.dp))
    }
}

@Composable
private fun Dock(pal: CraftPal, tabs: List<CrTab>, modifier: Modifier, land: Boolean) {
    var sel by remember { mutableIntStateOf(0) }
    if (sel >= tabs.size) sel = 0
    Column(modifier.background(pal.panel)) {
        HorizontalDivider(color = pal.border)
        Row(Modifier.fillMaxWidth().background(pal.tab), verticalAlignment = Alignment.CenterVertically) {
          Row(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
            tabs.forEachIndexed { i, t ->
                Row(Modifier.clickable { sel = if (sel == i && !land) -1 else i }.background(if (sel == i) pal.panel else Color.Transparent).padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    CrIcon(t.icon, if (sel == i) pal.text else pal.dim, 16.dp)
                    if (land || sel == i || tabs.size <= 3) Text(t.title, color = if (sel == i) pal.text else pal.dim, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp))
                }
            }
          }
          // closes the side panel; View > Panels or the top bar button brings it back
          CrBtn(pal, "x", size = 32.dp) { CraftView.panels = false }
        }
        if (sel >= 0) Column(Modifier.fillMaxWidth().weight(1f, fill = land).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp)) { tabs[sel].body(this) }
    }
}
