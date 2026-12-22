package com.umutk.pulse.extras.ucuzbul

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PIcon
import com.umutk.pulse.PRadio
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.bevel
import com.umutk.pulse.oem
import com.umutk.pulse.oneUi
import com.umutk.pulse.tr
import com.umutk.pulse.win95Authentic

/*
 * The parts of a small app's screen that Pulse's own kit does not have in this form (a field for numbers and passwords, page tabs, a settings row), drawn in every look.
 * Shared by the apps ported from the owner's own repositories: Ucuz Bul, TT Lite and TC mini.
 */

/** The window a composable stands in. */
internal fun activityOf(c: Context): Activity? = generateSequence(c) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()

/** "Good" and "bad" text colours that read on the page of the current look. */
internal val pkGood: Color get() = if (T.dark) Color(0xFF69F0AE) else Color(0xFF0B7A3B)
internal val pkBad: Color get() = if (T.dark) Color(0xFFFF6B6B) else Color(0xFFC42B1C)

/** One of the app's own Fluent glyphs (res/drawable/&lt;id&gt;_ic_*). */
@Composable
internal fun PkIcon(res: Int, tint: Color = T.text, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Icon(painterResource(res), null, modifier.size(size), tint = tint)
}

@Composable
internal fun PkTap(label: String, modifier: Modifier = Modifier, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Box(modifier.size(40.dp).semantics { contentDescription = label }.clickable(onClick = onClick), contentAlignment = Alignment.Center) { icon() }
}

/** The page's top row: back, title (and a small line under it), then the page's own buttons. */
@Composable
internal fun PkBar(title: String, back: () -> Unit, sub: String = "", actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        PkTap(tr("Back", "Geri"), onClick = back) { PIcon("back", T.text, 22.dp) }
        Column(Modifier.weight(1f).padding(horizontal = 6.dp)) {
            Text(title, color = T.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub.isNotEmpty()) Text(sub, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        actions()
    }
}

@Composable
internal fun PkHead(text: String, modifier: Modifier = Modifier) {
    Text(text, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = modifier)
}

@Composable
internal fun PkNote(text: String, modifier: Modifier = Modifier, color: Color = T.sub) {
    Text(text, color = color, fontSize = 12.sp, modifier = modifier)
}

/** A box for text, numbers or a password in the look's own frame ([PField] of Pulse has neither a number keyboard nor hidden text). */
@Composable
internal fun PkField(
    value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier,
    type: KeyboardType = KeyboardType.Text, password: Boolean = false, enabled: Boolean = true,
    ime: ImeAction = ImeAction.Done, icon: String? = null, lines: Int = 1, onDone: (() -> Unit)? = null,
) {
    val t = T
    val soft = t.material || oem
    val ink = if (soft || t.dark) t.text else Color.Black
    val shape = RoundedCornerShape(if (soft) 14.dp else if (t.bevel || t.id == "xp") 0.dp else 4.dp)
    val box = when {
        t.bevel -> Modifier.background(Color.White).bevel(false)
        soft -> Modifier.background(t.text.copy(alpha = .08f), shape)
        else -> Modifier.background(if (t.dark) Color.White.copy(alpha = .06f) else Color.White, shape)
            .border(1.dp, when (t.id) { "xp" -> Color(0xFF7F9DB9); "win7" -> Color(0xFFABADB3); else -> t.line }, shape)
    }
    // one action for whichever key the keyboard shows; the default one hides the keyboard when there is nothing to do
    val actions = if (onDone == null) KeyboardActions.Default else KeyboardActions(onDone = { onDone() }, onSearch = { onDone() }, onGo = { onDone() }, onNext = { onDone() })
    BasicTextField(value, onChange, modifier.heightIn(min = 44.dp).then(box), enabled = enabled, singleLine = lines == 1, minLines = lines,
        textStyle = TextStyle(color = ink, fontSize = if (win95Authentic) 13.sp else 15.sp), cursorBrush = SolidColor(ink),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = type, imeAction = if (lines > 1) ImeAction.Default else ime, autoCorrectEnabled = if (password) false else null), keyboardActions = actions,
        decorationBox = { inner ->
            Row(Modifier.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) { PIcon(icon, ink.copy(alpha = .6f), 18.dp); Spacer(Modifier.width(8.dp)) }
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(hint, color = ink.copy(alpha = .55f), fontSize = if (win95Authentic) 13.sp else 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    inner()
                }
                if (value.isNotEmpty() && !password && enabled) Box(Modifier.padding(start = 6.dp).size(22.dp).semantics { contentDescription = tr("Clear", "Temizle") }.clickable { onChange("") }, contentAlignment = Alignment.Center) {
                    PIcon("close", ink.copy(alpha = .6f), 14.dp)
                }
            }
        })
}

internal class PkTab(val label: String, val icon: @Composable (Color) -> Unit)

/** True when the look keeps its page tabs at the bottom (Material, AMOLED, One UI, ColorOS); the Windows looks have them under the title. */
internal val pkTabsBelow: Boolean get() = T.material || oem

/** The pages of an app: a bottom bar in Material / AMOLED / One UI / ColorOS, property-sheet tabs in 95 / XP / 7, an underlined pivot in 10 / 11. */
@Composable
internal fun PkTabs(tabs: List<PkTab>, sel: Int, onPick: (Int) -> Unit) {
    val t = T
    val acc = Look.accent.copy(alpha = 1f)
    if (pkTabsBelow) {
        Row(Modifier.fillMaxWidth().background(if (t.dark && t.material) t.bg else t.panel).padding(vertical = 6.dp)) {
            tabs.forEachIndexed { i, tab ->
                val on = i == sel
                val ink = if (on) (if (oem) acc else t.text) else t.sub
                Column(Modifier.weight(1f).heightIn(min = 48.dp).clickable { onPick(i) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    // Material marks the open page with a pill behind its icon; One UI and ColorOS only colour it
                    Box(Modifier.background(if (on && !oem) t.text.copy(alpha = .14f) else Color.Transparent, CircleShape).padding(horizontal = 18.dp, vertical = 4.dp)) { tab.icon(ink) }
                    Text(tab.label, color = ink, fontSize = 11.sp, maxLines = 1, fontWeight = if (on) (if (oneUi) FontWeight.Bold else FontWeight.Medium) else FontWeight.Normal)
                }
            }
        }
        return
    }
    val classic = t.id == "win95" || t.id == "xp" || t.id == "win7"
    Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 4.dp), verticalAlignment = Alignment.Bottom) {
        tabs.forEachIndexed { i, tab ->
            val on = i == sel
            val ink = if (classic) Color.Black else if (on) t.text else t.sub
            val top = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
            val face = when (t.id) {
                "win95" -> Modifier.background(Color(0xFFC0C0C0)).bevel(true)
                "xp" -> Modifier.background(if (on) Brush.verticalGradient(0f to Color(0xFFE68B2C), .1f to Color(0xFFFFC73C), .101f to Color(0xFFFCFCFE), 1f to Color(0xFFFCFCFE))
                    else Brush.verticalGradient(listOf(Color.White, Color(0xFFECEBE6))), top).border(1.dp, Color(0xFF919B9C), top)
                "win7" -> Modifier.background(if (on) SolidColor(Color.White) else Brush.verticalGradient(0f to Color(0xFFF2F2F2), .5f to Color(0xFFEBEBEB), .5f to Color(0xFFDDDDDD), 1f to Color(0xFFCFCFCF)), top).border(1.dp, Color(0xFF8C8E94), top)
                else -> Modifier
            }
            Column(Modifier.weight(1f).clickable { onPick(i) }.then(face), horizontalAlignment = Alignment.CenterHorizontally) {
                // the open sheet of the classic looks stands a little taller than the others
                Row(Modifier.heightIn(min = 40.dp).padding(horizontal = 4.dp, vertical = if (classic && on) 9.dp else 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    tab.icon(ink)
                    Spacer(Modifier.width(5.dp))
                    Text(tab.label, color = ink, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = if (on && !classic) FontWeight.SemiBold else FontWeight.Normal)
                }
                if (!classic) Box(Modifier.width(28.dp).height(3.dp).background(if (on) acc else Color.Transparent, RoundedCornerShape(if (t.id == "win11") 2.dp else 0.dp)))
            }
        }
    }
}

/** A full-width settings row: icon, title, the present value; opens something. */
@Composable
internal fun PkRow(icon: String, title: String, value: String = "", ink: Color = T.text, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, ink, 22.dp)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title, color = ink, fontSize = 15.sp)
            if (value.isNotEmpty()) Text(value, color = T.sub, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun PkSwitch(icon: String, title: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onChange(!on) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, T.text, 22.dp)
        Text(title, color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        PSwitch(on, onChange)
    }
}

/** A radio dialog in the window of the look. */
@Composable
internal fun PkChoice(title: String, options: List<String>, sel: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    WinAlert(onDismissRequest = onDismiss, title = { Text(title) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                options.forEachIndexed { i, o ->
                    Row(Modifier.fillMaxWidth().clickable { onPick(i); onDismiss() }, verticalAlignment = Alignment.CenterVertically) {
                        PRadio(i == sel) { onPick(i); onDismiss() }
                        Text(o, fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        },
        confirmButton = { PButton(tr("Close", "Kapat"), onClick = onDismiss) }, iconKey = "settings")
}

/** The line in the middle of an empty page. */
@Composable
internal fun PkEmpty(text: String) {
    Text(text, color = T.sub, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(24.dp))
}
