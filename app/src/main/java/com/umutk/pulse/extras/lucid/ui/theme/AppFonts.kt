package com.umutk.pulse.extras.lucid.ui.theme

import android.graphics.Typeface
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.umutk.pulse.R
import com.umutk.pulse.extras.lucid.AlarmApplication
import com.umutk.pulse.extras.lucid.data.prefs.AppFontStyle

/** The family of an app font: the system's, or one of the fonts bundled with the app. Null for a custom file (read from its path). */
fun appFontFamilyOf(style: AppFontStyle): FontFamily? = when (style) {
    AppFontStyle.SYSTEM_DEFAULT -> FontFamily.SansSerif
    AppFontStyle.SERIF -> FontFamily.Serif
    AppFontStyle.CURSIVE -> FontFamily.Cursive
    // fetched on first use (not inside the app); a plain sans-serif until it is here
    AppFontStyle.TILT_NEON -> com.umutk.pulse.OnDemandFonts.family("tilt_neon", FontFamily.SansSerif)
    AppFontStyle.CUSTOM_FILE -> null
    else -> appFontResOf(style)?.let { FontFamily(Font(it)) }
}

/** The font file inside the app, for the styles that have one. */
fun appFontResOf(style: AppFontStyle): Int? = when (style) {
    AppFontStyle.BODONI -> R.font.sb_bodoni_moda
    AppFontStyle.DM_SERIF -> R.font.sb_dm_serif_display
    AppFontStyle.MONTAGU -> R.font.sb_montagu_slab
    AppFontStyle.JULIETT -> R.font.sb_juliett
    AppFontStyle.NEONDERTHAW -> R.font.sb_neonderthaw
    AppFontStyle.EDU -> R.font.sb_edu_sa_beginner
    AppFontStyle.KODE_MONO -> R.font.sb_kode_mono
    AppFontStyle.JERSEY -> R.font.sb_jersey10
    AppFontStyle.LEAGUE_GOTHIC -> R.font.sb_league_gothic
    AppFontStyle.TOURNEY -> R.font.sb_tourney_regular
    AppFontStyle.SUPER_POWER -> R.font.sb_super_power
    AppFontStyle.STICK -> R.font.sb_stick_no_bills
    AppFontStyle.SEGMENTS -> R.font.sb_segments_7_bold
    else -> null
}

/** The family of an alarm clock font: the same bundled fonts as the app's, so the two lists are one list of cards. */
fun clockFontFamilyOf(font: com.umutk.pulse.extras.lucid.data.prefs.RingingClockFont): FontFamily? =
    appFontFamilyOf(AppFontStyle.valueOf(font.name))

/** The same font for a plain Android canvas (measuring the clock while it is moved about). */
fun clockTypefaceOf(font: com.umutk.pulse.extras.lucid.data.prefs.RingingClockFont): Typeface = when (font.name) {
    "SERIF" -> Typeface.SERIF
    "CURSIVE" -> runCatching { Typeface.create("cursive", Typeface.NORMAL) }.getOrDefault(Typeface.DEFAULT)
    else -> appFontResOf(AppFontStyle.valueOf(font.name))?.let { r -> AlarmApplication.contextOrNull?.let { c -> runCatching { ResourcesCompat.getFont(c, r) }.getOrNull() } } ?: Typeface.DEFAULT
}

/** Fonts as cards, each drawn in its own font: a sample line and the name under it. The chosen one has a border. */
@androidx.compose.foundation.layout.ExperimentalLayoutApi
@androidx.compose.runtime.Composable
fun <T> FontCards(items: List<T>, selected: T, label: @androidx.compose.runtime.Composable (T) -> String, family: (T) -> FontFamily?, onPick: (T) -> Unit) {
    val mat = androidx.compose.material3.MaterialTheme.colorScheme
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            val on = item == selected
            val shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
            androidx.compose.foundation.layout.Column(
                modifier = androidx.compose.ui.Modifier
                    .width(124.dp)
                    .clip(shape)
                    .border(if (on) 2.dp else 1.dp, if (on) mat.primary else mat.outline, shape)
                    .clickable { onPick(item) }
                    .padding(10.dp),
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
            ) {
                androidx.compose.material3.Text(
                    "Aa 07:30",
                    fontFamily = family(item) ?: FontFamily.SansSerif,
                    fontSize = 22.sp,
                    maxLines = 1,
                    color = mat.onSurface
                )
                androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.ui.Modifier.height(6.dp))
                androidx.compose.material3.Text(
                    label(item),
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    color = mat.onSurfaceVariant
                )
            }
        }
    }
}
