package com.umutk.pulse.extras.island

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.PButton
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.PRadio
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.extras.blackout.BoCard
import com.umutk.pulse.extras.blackout.BoSlider
import com.umutk.pulse.extras.blackout.BoText
import com.umutk.pulse.extras.blackout.readable
import com.umutk.pulse.tr
import kotlin.math.roundToInt

/*
 * The parts the island's settings pages are built of: collapsible sections with a chevron, full-width rows (icon, title, value) that open a radio
 * dialog, sliders with their value, and a colour dialog. All of them are drawn with the look's own controls (PIcon, PRadio, PSwitch, WinAlert).
 */

/** A card with a title and a chevron; a tap folds it. */
@Composable
internal fun IsSection(title: String, icon: String, open0: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable(title) { mutableStateOf(open0) }
    val turn by animateFloatAsState(if (open) 0f else -90f, label = "fold")
    BoCard {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { open = !open }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon(icon, T.accent, 20.dp)
            Spacer(Modifier.width(10.dp))
            Text(title, color = readable(T.text), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            PIcon("chevron", T.sub, 20.dp, Modifier.rotate(turn))
        }
        AnimatedVisibility(open) { Column(Modifier.fillMaxWidth().padding(top = 4.dp)) { content() } }
    }
}

/** A group in a page; the pages are made of these. */
@Composable
internal fun Grp(title: String, icon: String, open: Boolean = true, content: @Composable ColumnScope.() -> Unit) = IsSection(title, icon, open, content)

/** A full-width row: icon, title, the value at the end. */
@Composable
internal fun IsRow(icon: String, title: String, value: String, enabled: Boolean = true, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(enabled = enabled, onClick = onClick).padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, readable(T.text).copy(alpha = if (enabled) 1f else .5f), 20.dp)
        Spacer(Modifier.width(12.dp))
        Text(title, color = readable(T.text).copy(alpha = if (enabled) 1f else .5f), fontSize = 15.sp, modifier = Modifier.weight(1f))
        if (value.isNotEmpty()) Text(value, color = readable(T.sub), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp).widthIn(max = 150.dp))
    }
}

/** A row that opens a radio list; [options] are (value, label). */
@Composable
internal fun IsPick(icon: String, title: String, options: List<Pair<String, String>>, current: String, enabled: Boolean = true, onPick: (String) -> Unit) {
    var show by remember { mutableStateOf(false) }
    IsRow(icon, title, options.firstOrNull { it.first == current }?.second.orEmpty(), enabled) { show = true }
    if (show) IsPickDialog(title, options.map { it.second to (it.first == current) }, { show = false }) { i -> onPick(options[i].first); show = false }
}

@Composable
internal fun IsPickDialog(title: String, rows: List<Pair<String, Boolean>>, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val w = LocalWindowLook.current
    WinAlert(
        onDismissRequest = onDismiss,
        title = { Text(title, color = w.text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                rows.forEachIndexed { i, (label, on) ->
                    Row(Modifier.fillMaxWidth().clickable { onPick(i) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        PRadio(on) { onPick(i) }
                        Spacer(Modifier.width(8.dp))
                        Text(label, color = w.text, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        },
        confirmButton = { PButton(tr("Close", "Kapat"), onClick = onDismiss) },
    )
}

/** A slider with its title and value. [show] turns the value into its text (-1 can read as "Round" or "Auto"). */
@Composable
internal fun IsSlide(title: String, v: Float, range: ClosedFloatingPointRange<Float>, show: (Float) -> String = { "${it.roundToInt()} dp" }, step: Float = 1f, enabled: Boolean = true, onChange: (Float) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        BoText(title, 14, T.text, modifier = Modifier.weight(1f))
        BoText(show(v), 13, T.accent)
    }
    BoSlider(v, range, enabled, onChange = { x -> onChange(if (step > 0f) (x / step).roundToInt() * step else x) })
}

/** A colour row: the sample at the end opens the colour dialog. [auto] names the "own colour" choice (0), null when there is none. */
@Composable
internal fun IsColor(icon: String, title: String, color: Int, auto: String? = null, onPick: (Int) -> Unit) {
    var show by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { show = true }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, readable(T.text), 20.dp)
        Spacer(Modifier.width(12.dp))
        Text(title, color = readable(T.text), fontSize = 15.sp, modifier = Modifier.weight(1f))
        if (color == 0 && auto != null) Text(auto, color = readable(T.sub), fontSize = 13.sp, modifier = Modifier.padding(end = 8.dp))
        else Swatch(color, 22.dp, false) {}
    }
    if (show) IsColorDialog(title, color, auto, { show = false }) { onPick(it); show = false }
}

internal val SWATCHES = listOf(
    0xFF000000, 0xFF0A0A0A, 0xFF1C1C1E, 0xFF2C2C2E, 0xFF48484A, 0xFF8E8E93, 0xFFD1D1D6, 0xFFFFFFFF,
    0xFFFF453A, 0xFFFF9F0A, 0xFFFFD60A, 0xFF30D158, 0xFF34C759, 0xFF64D2FF, 0xFF0A84FF, 0xFF5E5CE6,
    0xFFBF5AF2, 0xFFFF375F, 0xFFAC8E68, 0xFF0078D4, 0xFF245EDC, 0xFF000080, 0xFFC0C0C0, 0xFF008080,
).map { it.toInt() }

@Composable
private fun Swatch(c: Int, size: androidx.compose.ui.unit.Dp, on: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(size).clip(CircleShape).background(Color(c)).border(if (on) 3.dp else 1.dp, if (on) T.accent else T.sub.copy(alpha = .5f), CircleShape).clickable(onClick = onClick))
}

@Composable
internal fun IsColorDialog(title: String, color: Int, auto: String?, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val w = LocalWindowLook.current
    var cur by remember { mutableStateOf(color) }
    var hex by remember { mutableStateOf(if (color == 0) "" else String.format(java.util.Locale.ROOT, "%06X", color and 0xFFFFFF)) }
    WinAlert(
        onDismissRequest = onDismiss,
        title = { Text(title, color = w.text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (auto != null) Row(Modifier.fillMaxWidth().clickable { cur = 0; hex = "" }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    PRadio(cur == 0) { cur = 0; hex = "" }
                    Spacer(Modifier.width(8.dp))
                    Text(auto, color = w.text, fontSize = 14.sp)
                }
                SWATCHES.chunked(8).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        row.forEach { c -> Swatch(c, 28.dp, cur == c) { cur = c; hex = String.format(java.util.Locale.ROOT, "%06X", c and 0xFFFFFF) } }
                    }
                }
                PField(hex, { t ->
                    hex = t.uppercase(java.util.Locale.ROOT).filter { it in "0123456789ABCDEF" }.take(6)
                    if (hex.length == 6) cur = (0xFF000000 or hex.toLong(16)).toInt()
                }, "RRGGBB", icon = "palette")
            }
        },
        confirmButton = { PButton(tr("OK", "Tamam")) { onPick(cur) } },
        dismissButton = { PButton(tr("Cancel", "İptal"), onClick = onDismiss) },
    )
}

/** A small note under a group. */
@Composable
internal fun IsNote(t: String) { BoText(t, 13, modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)) }

/** Turkish-safe folding for search: İ/I/ı/i all match each other, any case. */
internal fun fold(s: String): String = s.lowercase(java.util.Locale.ROOT).replace("̇", "").replace('ı', 'i')
