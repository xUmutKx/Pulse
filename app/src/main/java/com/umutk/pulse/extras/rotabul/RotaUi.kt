package com.umutk.pulse.extras.rotabul

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PLoader
import com.umutk.pulse.PSwitch
import com.umutk.pulse.PTheme
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.aero7
import com.umutk.pulse.bevel
import com.umutk.pulse.luna
import com.umutk.pulse.oem
import com.umutk.pulse.oneUi
import com.umutk.pulse.onAccent
import com.umutk.pulse.tr
import com.umutk.pulse.win7Authentic
import com.umutk.pulse.xpAuthentic

/** Inside a pop-up the colours are those of the pop-up's own look, which need not be the page's. */
private val LocalRotaInk = compositionLocalOf<PTheme?> { null }
@Composable internal fun rt(): PTheme = LocalRotaInk.current ?: T

/** Cheap and dear: a deeper tone on a light look, so it can be read there. */
@Composable internal fun good(): Color = if (rt().dark) Color(0xFF5BD68A) else Color(0xFF15803D)
@Composable internal fun bad(): Color = if (rt().dark) Color(0xFFFF6B6B) else Color(0xFFC62828)
internal fun acc(): Color = Look.accent.copy(alpha = 1f)

@Composable
internal fun Tx(s: String, modifier: Modifier = Modifier, size: Int = 14, color: Color = rt().text, bold: Boolean = false, lines: Int = Int.MAX_VALUE, center: Boolean = false) =
    Text(s, modifier, color = color, fontSize = size.sp, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal, maxLines = lines, overflow = TextOverflow.Ellipsis,
        textAlign = if (center) TextAlign.Center else null)

@Composable
internal fun RIconBtn(icon: String, label: String, tint: Color = rt().text, size: Dp = 22.dp, box: Dp = 40.dp, enabled: Boolean = true, onClick: () -> Unit) =
    Box(Modifier.size(box).alpha(if (enabled) 1f else .4f).clip(if (T.material) CircleShape else RoundedCornerShape(T.radius.coerceAtMost(6.dp))).clickable(enabled = enabled, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) { RIcon(icon, tint, size) }

/** A page of Rota Bul: the back arrow, its title and its buttons, the content under them. */
@Composable
internal fun RPage(title: String, sub: String = "", onBack: () -> Unit = { Nav.back() }, actions: @Composable RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            RIconBtn("back", tr("Back", "Geri"), onClick = onBack)
            Column(Modifier.weight(1f).padding(horizontal = 6.dp)) {
                Tx(title, size = 18, bold = true, lines = 1)
                if (sub.isNotEmpty()) Tx(sub, size = 12, color = T.sub, lines = 1)
            }
            actions()
        }
        content()
    }
}

@Composable
internal fun RCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) =
    PCard(if (onClick != null) modifier.clip(RoundedCornerShape(if (T.material) 18.dp else T.radius)).clickable(onClick = onClick) else modifier, content)

@Composable
internal fun RSection(t: String) = Tx(t, Modifier.padding(start = 6.dp, top = 16.dp, bottom = 6.dp), size = 13, color = if (T.id == "amoled") T.sub else acc(), bold = true)

/** One settings-like row: icon, title, a line under it, and a control or a chevron at the end. */
@Composable
internal fun RRow(icon: String, title: String, sub: String = "", trailing: (@Composable () -> Unit)? = null, onClick: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).heightIn(min = 48.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        RIcon(icon, rt().text, 22.dp)
        Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
            Tx(title, size = 15, lines = 2)
            if (sub.isNotEmpty()) Tx(sub, size = 12, color = rt().sub, lines = 2)
        }
        if (trailing != null) trailing() else if (onClick != null) RIcon("chevronRight", rt().sub, 18.dp)
    }
}

@Composable
internal fun RToggle(icon: String, title: String, sub: String = "", on: Boolean, onChange: (Boolean) -> Unit) = RRow(icon, title, sub, { PSwitch(on, onChange) }) { onChange(!on) }

@Composable
internal fun REmpty(icon: String, text: String) = Column(Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    RIcon(icon, T.sub, 44.dp); Spacer(Modifier.height(12.dp)); Tx(text, color = T.sub, center = true)
}

@Composable internal fun RSpin(size: Dp = 16.dp) = PLoader(Modifier.size(size))

/** The face of a small push button or chip in every look; [on] = the pushed-in / selected state. */
@Composable
internal fun Modifier.face(on: Boolean): Modifier {
    val t = T; val a = acc()
    return when {
        t.bevel -> background(Color(0xFFC0C0C0)).bevel(!on)
        win7Authentic -> aero7(on)
        xpAuthentic -> luna(on)
        oem -> background(if (on) (if (oneUi) a.copy(alpha = .2f) else a) else t.text.copy(alpha = .07f), CircleShape)
        t.material -> background(if (on) a.copy(alpha = .22f) else Color.Transparent, RoundedCornerShape(8.dp)).border(1.dp, if (on) a else t.line, RoundedCornerShape(8.dp))
        else -> RoundedCornerShape(t.radius.coerceAtMost(8.dp)).let { background(if (on) a.copy(alpha = .18f) else Color.Transparent, it).border(1.dp, if (on) a else t.line, it) }
    }
}
@Composable
internal fun faceInk(on: Boolean): Color = when {
    T.bevel || win7Authentic || xpAuthentic -> Color.Black
    oem && on -> if (oneUi) acc() else onAccent(acc())
    else -> T.text
}

/** A chip with an icon (or a running ring) before its text. */
@Composable
internal fun RChip(label: String, icon: String? = null, on: Boolean = false, busy: Boolean = false, modifier: Modifier = Modifier, onClose: (() -> Unit)? = null, onClick: () -> Unit) {
    Box(modifier.heightIn(min = 40.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Row(Modifier.face(on).padding(horizontal = 11.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            val ink = faceInk(on)
            if (busy) { RSpin(14.dp); Spacer(Modifier.width(7.dp)) } else if (icon != null) { RIcon(icon, ink, 16.dp); Spacer(Modifier.width(6.dp)) }
            Tx(label, size = 13, color = ink, lines = 1)
            if (onClose != null) Box(Modifier.padding(start = 6.dp).size(22.dp).clip(CircleShape).clickable(onClick = onClose).semantics { contentDescription = tr("Remove", "Kaldır") }, contentAlignment = Alignment.Center) { RIcon("close", ink, 12.dp) }
        }
    }
}

/** One choice out of a few, side by side. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RSeg(options: List<String>, sel: Int, modifier: Modifier = Modifier, icons: List<String>? = null, onSel: (Int) -> Unit) =
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) { options.forEachIndexed { i, o -> RChip(o, icons?.getOrNull(i), sel == i) { onSel(i) } } }

/** The surface of a box that is filled in (place, date, text): a sunken white well on the classic looks, a soft tone on the others. */
internal class Well(val mod: Modifier, val ink: Color, val sub: Color)
@Composable
internal fun well(): Well {
    val t = rt()
    val grey = Color(0xFF606060)
    return when {
        t.bevel -> Well(Modifier.background(Color.White).bevel(false), Color.Black, grey)
        t.id == "xp" -> Well(Modifier.background(Color.White).border(1.dp, Color(0xFF7F9DB9)), Color.Black, grey)
        t.id == "win7" -> Well(Modifier.background(Color.White).border(1.dp, Color(0xFFABADB3), RoundedCornerShape(2.dp)), Color.Black, grey)
        t.id == "amoled" -> RoundedCornerShape(16.dp).let { Well(Modifier.clip(it).background(Color.Black).border(1.dp, Color(0xFF3A3A3A), it), t.text, t.sub) }
        t.material -> Well(Modifier.clip(RoundedCornerShape(16.dp)).background(t.text.copy(alpha = .06f)), t.text, t.sub)
        else -> RoundedCornerShape(t.radius.coerceAtMost(6.dp)).let { Well(Modifier.clip(it).background(t.text.copy(alpha = .05f)).border(1.dp, t.line, it), t.text, t.sub) }
    }
}

/** A labelled text box in the look's own frame. */
@Composable
internal fun RField(value: String, label: String, icon: String? = null, kb: KeyboardType = KeyboardType.Text, modifier: Modifier = Modifier, secret: Boolean = false, multi: Boolean = false,
    onDone: (() -> Unit)? = null, onChange: (String) -> Unit) {
    val w = well()
    var tf by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val shown = if (tf.text == value) tf else TextFieldValue(value, if (tf.text.length == value.length) tf.selection else TextRange(value.length))
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Tx(label, Modifier.padding(start = 2.dp, bottom = 3.dp), size = 12, color = rt().sub)
        // a value the caller changed (spaces in a card number, dashes in a date) puts the cursor behind it
        BasicTextField(shown, { tf = it; if (it.text != value) onChange(it.text) }, modifier.fillMaxWidth().then(w.mod).semantics { contentDescription = label }, singleLine = !multi, minLines = if (multi) 2 else 1,
            textStyle = TextStyle(color = w.ink, fontSize = 15.sp), cursorBrush = SolidColor(w.ink),
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = kb, imeAction = if (onDone != null) ImeAction.Done else ImeAction.Default, autoCorrect = false),
            keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
            decorationBox = { inner -> Row(Modifier.heightIn(min = 44.dp).padding(horizontal = 11.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) { RIcon(icon, w.sub, 18.dp); Spacer(Modifier.width(10.dp)) }
                Box(Modifier.weight(1f)) { inner() }
            } })
    }
}

/** A pop-up in the look's own window with a scrolling body. */
@Composable
internal fun RDialog(title: String, ok: String, onOk: () -> Unit, onClose: () -> Unit, enabled: Boolean = true, other: String = tr("Cancel", "Vazgeç"), onOther: () -> Unit = onClose, body: @Composable ColumnScope.() -> Unit) {
    val maxH = (LocalConfiguration.current.screenHeightDp * .6f).dp
    WinAlert(onDismissRequest = onClose, title = { Text(title) },
        text = { CompositionLocalProvider(LocalRotaInk provides LocalWindowLook.current) { Column(Modifier.fillMaxWidth().heightIn(max = maxH).verticalScroll(rememberScrollState()), content = body) } },
        confirmButton = { PButton(ok, Modifier.alpha(if (enabled) 1f else .4f)) { if (enabled) onOk() } },
        dismissButton = { PButton(other, onClick = onOther) })
}

@Composable
internal fun RButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) = PButton(text, modifier.alpha(if (enabled) 1f else .4f)) { if (enabled) onClick() }

/** The round letter / icon mark in front of an offer or an account; square on the square looks. */
@Composable
internal fun RMark(size: Dp = 42.dp, content: @Composable () -> Unit) {
    val t = T
    val shape = if (t.material || t.id == "win11") CircleShape else RoundedCornerShape(t.radius.coerceAtMost(4.dp))
    Box(Modifier.size(size).then(if (t.bevel) Modifier.background(Color(0xFFC0C0C0)).bevel(true) else if (t.id == "amoled") Modifier.background(Color.Black, shape).border(1.dp, Color(0xFF3A3A3A), shape) else Modifier.background(acc().copy(alpha = .14f), shape)),
        contentAlignment = Alignment.Center) { content() }
}

/** The four places of the app at the bottom, drawn like the tabs of each look. */
@Composable
internal fun RTabs(tabs: List<Pair<String, String>>, sel: Int, onSel: (Int) -> Unit) {
    val t = T; val a = acc()
    val push = t.bevel || win7Authentic || xpAuthentic
    Column(Modifier.fillMaxWidth()) {
        if (!t.material && !push) Box(Modifier.fillMaxWidth().height(1.dp).background(t.line))
        Row(Modifier.fillMaxWidth().padding(horizontal = if (push) 6.dp else 0.dp, vertical = if (push) 5.dp else 0.dp), horizontalArrangement = Arrangement.spacedBy(if (push) 4.dp else 0.dp)) {
            tabs.forEachIndexed { i, (icon, label) ->
                val on = i == sel
                val m = Modifier.weight(1f).clickable { onSel(i) }
                if (push) Column(m.face(on).padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) { RIcon(icon, Color.Black, 20.dp); Tx(label, size = 11, color = Color.Black, lines = 1) }
                else Column(m.padding(bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    // the flat Windows looks mark the open tab with an accent line, the phone looks with a pill
                    if (!t.material) Box(Modifier.fillMaxWidth(.5f).height(3.dp).background(if (on) a else Color.Transparent, RoundedCornerShape(2.dp)))
                    Box(Modifier.padding(top = if (t.material) 8.dp else 7.dp, bottom = 3.dp).then(if (t.material) Modifier.background(if (on) a.copy(alpha = .2f) else Color.Transparent, CircleShape).padding(horizontal = 18.dp, vertical = 4.dp) else Modifier)) { RIcon(icon, if (on) a else t.sub, 22.dp) }
                    Tx(label, size = 12, color = if (on) t.text else t.sub, bold = on, lines = 1)
                }
            }
        }
    }
}
