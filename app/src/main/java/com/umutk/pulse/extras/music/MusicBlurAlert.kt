package com.umutk.pulse.extras.music

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

private val BlurSheetBg = Color(0xFF222222)

/** The cover's colour blended into the dark sheet, see-through: the panel of the song menu's sub windows. */
internal fun blurPanel(art: ImageBitmap?): Color {
    val tint = art?.let { a -> runCatching { val b = android.graphics.Bitmap.createScaledBitmap(a.asAndroidBitmap(), 1, 1, true); Color(b.getPixel(0, 0)) }.getOrNull() }
    return (if (tint != null) androidx.compose.ui.graphics.lerp(BlurSheetBg, tint, .3f) else BlurSheetBg).copy(alpha = .94f)
}

/**
 * The panel of a Music menu or window: with Poweramp's "Blended" on (the default) the playing song's cover colour lies in it, like the player behind,
 * instead of plain black; [fallback] otherwise.
 */
@Composable
internal fun menuBg(fallback: Color = Color.Black): Color {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    if (!com.umutk.pulse.extras.music.poweramp.PowerampPrefs.blended(ctx)) return fallback
    val engine = androidx.compose.runtime.remember { MusicPlayerEngine.get(ctx) }
    val st = engine.state.collectAsState().value
    val art = rememberTrackArt(st.current)
    return androidx.compose.runtime.remember(art) { blurPanel(art) }
}

/** The dialog window blurs what is behind it (Android 12+), else it is lightly dimmed. */
@Composable
internal fun BlurWindow() {
    val dv = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.SideEffect {
        (dv.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.let { w ->
            if (android.os.Build.VERSION.SDK_INT >= 31) {
                w.addFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                w.attributes = w.attributes.apply { blurBehindRadius = 60 }
                w.setDimAmount(.55f)
            } else w.setDimAmount(.75f)
        }
    }
}

/** A confirm / choice window of the song menu: blurred behind, see-through panel, light text; buttons right-aligned. */
@Composable
internal fun BlurAlert(
    bg: Color, onDismissRequest: () -> Unit, title: @Composable () -> Unit, text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit, dismissButton: (@Composable () -> Unit)? = null,
) {
    Dialog(onDismissRequest = onDismissRequest) {
        BlurWindow()
        androidx.compose.material3.MaterialTheme(colorScheme = androidx.compose.material3.MaterialTheme.colorScheme.copy(primary = Color.White)) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides Color.White,
        ) {
            Column(Modifier.fillMaxWidth(.94f).clip(RoundedCornerShape(28.dp)).background(Color(0xFF101010)).background(bg.copy(alpha = maxOf(bg.alpha, .9f))).padding(start = 22.dp, end = 14.dp, top = 20.dp, bottom = 10.dp)) {
                androidx.compose.material3.ProvideTextStyle(androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)) { title() }
                Spacer(Modifier.height(12.dp))
                Box(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(end = 8.dp)) {
                    androidx.compose.material3.ProvideTextStyle(androidx.compose.ui.text.TextStyle(color = Color.White.copy(alpha = .86f), fontSize = 14.sp)) { text() }
                }
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.ProvideTextStyle(androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End) {
                        dismissButton?.invoke(); confirmButton()
                    }
                }
            }
        }
    }
    }
}
