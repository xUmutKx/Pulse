package com.umutk.pulse

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * One chat theme. [outgoingColors] / [incomingColors] are the bubble fills (two or more colours make a gradient), [kind] is the group it is
 * listed in ("gradient", "duo", "accent"), [pattern] the chat background (see [CHAT_BACKDROPS]).
 */
internal data class MessageThemeStyle(
    val id: Int,
    val nameEn: String,
    val nameTr: String,
    val emoji: String,
    val background: Int?,
    val incoming: Int,
    val incomingEnd: Int,
    val outgoing: Int,
    val outgoingEnd: Int,
    val accent: Int,
    val pattern: String,
    val animated: Boolean,
    val outgoingColors: List<Int> = listOf(outgoing, outgoingEnd),
    val incomingColors: List<Int> = listOf(incoming, incomingEnd),
    val kind: String = "custom",
) {
    val name: String get() = tr(nameEn, nameTr)
}

internal enum class MessageThemeColor { INCOMING, OUTGOING, BACKGROUND, ACCENT }

private fun hsv(hue: Float, saturation: Float, value: Float): Int =
    AndroidColor.HSVToColor(floatArrayOf((hue + 360f) % 360f, saturation.coerceIn(0f, 1f), value.coerceIn(0f, 1f)))

/** A dark, readable incoming bubble with a touch of [c]'s hue. */
private fun darkTint(c: Int): Int {
    val h = FloatArray(3); AndroidColor.colorToHSV(c, h)
    return hsv(h[0], (h[1] * .35f).coerceAtMost(.3f), .17f)
}

private fun theme(id: Int, en: String, trName: String, emoji: String, kind: String, out: List<Int>, incoming: Int? = null): MessageThemeStyle {
    val inc = incoming ?: darkTint(out[out.size / 2])
    return MessageThemeStyle(
        id = id, nameEn = en, nameTr = trName, emoji = emoji, background = null,
        incoming = inc, incomingEnd = inc, outgoing = out.first(), outgoingEnd = out.last(),
        accent = out[out.size / 2], pattern = "none", animated = true,
        outgoingColors = if (out.size == 1) listOf(out[0], out[0]) else out, incomingColors = listOf(inc, inc), kind = kind,
    )
}

private fun argbOf(v: Long) = v.toInt()

/** Multi-colour gradients: the sent bubble runs through all of the theme's colours. */
private val GRADIENT_THEMES = listOf(
    theme(100, "Rainbow", "Gökkuşağı", "🌈", "gradient", listOf(argbOf(0xFFFF3B30), argbOf(0xFFFF9500), argbOf(0xFFFFCC00), argbOf(0xFF34C759), argbOf(0xFF007AFF), argbOf(0xFFAF52DE))),
    theme(101, "Fire", "Ateş", "🔥", "gradient", listOf(argbOf(0xFFD50000), argbOf(0xFFFF3D00), argbOf(0xFFFF9100), argbOf(0xFFFFD600))),
    theme(102, "Ocean", "Okyanus", "🌊", "gradient", listOf(argbOf(0xFF01579B), argbOf(0xFF0288D1), argbOf(0xFF00ACC1), argbOf(0xFF4DD0E1))),
    theme(103, "Sunset", "Gün batımı", "🌅", "gradient", listOf(argbOf(0xFF6A1B9A), argbOf(0xFFD81B60), argbOf(0xFFFF7043), argbOf(0xFFFFB300))),
    theme(104, "Aurora", "Kuzey ışıkları", "🌌", "gradient", listOf(argbOf(0xFF00C853), argbOf(0xFF1DE9B6), argbOf(0xFF00B0FF), argbOf(0xFF7C4DFF))),
    theme(105, "Candy", "Şeker", "🍬", "gradient", listOf(argbOf(0xFFFF80AB), argbOf(0xFFEA80FC), argbOf(0xFF8C9EFF))),
    theme(106, "Neon", "Neon", "⚡", "gradient", listOf(argbOf(0xFFF50057), argbOf(0xFFD500F9), argbOf(0xFF2979FF), argbOf(0xFF00E5FF))),
    theme(107, "Forest", "Orman", "🌲", "gradient", listOf(argbOf(0xFF1B5E20), argbOf(0xFF388E3C), argbOf(0xFF7CB342), argbOf(0xFFC0CA33))),
    theme(108, "Galaxy", "Galaksi", "🪐", "gradient", listOf(argbOf(0xFF1A237E), argbOf(0xFF4527A0), argbOf(0xFF8E24AA), argbOf(0xFFEC407A))),
    theme(109, "Peach", "Şeftali", "🍑", "gradient", listOf(argbOf(0xFFFF8A65), argbOf(0xFFFFAB91), argbOf(0xFFFFCC80))),
    theme(110, "Lagoon", "Lagün", "🏝️", "gradient", listOf(argbOf(0xFF00897B), argbOf(0xFF26C6DA), argbOf(0xFF80DEEA))),
    theme(111, "Berry", "Orman meyvesi", "🫐", "gradient", listOf(argbOf(0xFF880E4F), argbOf(0xFFAD1457), argbOf(0xFF6A1B9A))),
    theme(112, "Lava", "Lav", "🌋", "gradient", listOf(argbOf(0xFF3E0000), argbOf(0xFFB71C1C), argbOf(0xFFFF6F00))),
    theme(113, "Mint ice", "Nane buzu", "🧊", "gradient", listOf(argbOf(0xFF00BFA5), argbOf(0xFF64FFDA), argbOf(0xFFB2FF59))),
)

/** Plain two-colour themes. */
private val DUO_THEMES = listOf(
    theme(200, "Love", "Aşk", "❤️", "duo", listOf(argbOf(0xFFE91E63), argbOf(0xFFF06292))),
    theme(201, "Lavender", "Lavanta", "💜", "duo", listOf(argbOf(0xFF7E57C2), argbOf(0xFFB39DDB))),
    theme(202, "Sky", "Gökyüzü", "☁️", "duo", listOf(argbOf(0xFF1E88E5), argbOf(0xFF64B5F6))),
    theme(203, "Mint", "Nane", "🍃", "duo", listOf(argbOf(0xFF00897B), argbOf(0xFF4DB6AC))),
    theme(204, "Coffee", "Kahve", "☕", "duo", listOf(argbOf(0xFF5D4037), argbOf(0xFF8D6E63))),
    theme(205, "Cherry", "Kiraz", "🍒", "duo", listOf(argbOf(0xFFC62828), argbOf(0xFFEF5350))),
    theme(206, "Lime", "Misket limonu", "🥝", "duo", listOf(argbOf(0xFF558B2F), argbOf(0xFF9CCC65))),
    theme(207, "Gold", "Altın", "⭐", "duo", listOf(argbOf(0xFFFF8F00), argbOf(0xFFFFCA28))),
    theme(208, "Slate", "Arduvaz", "🌫️", "duo", listOf(argbOf(0xFF37474F), argbOf(0xFF607D8B))),
    theme(209, "Grape", "Üzüm", "🍇", "duo", listOf(argbOf(0xFF4A148C), argbOf(0xFF7B1FA2))),
    theme(210, "Rose", "Gül", "🌹", "duo", listOf(argbOf(0xFFAD1457), argbOf(0xFFF48FB1))),
    theme(211, "Teal", "Camgöbeği", "🐬", "duo", listOf(argbOf(0xFF006064), argbOf(0xFF00ACC1))),
)

/** Accent only: a neutral grey incoming bubble and the sent bubble in one colour. */
private val ACCENT_THEMES = listOf(
    theme(300, "Blue", "Mavi", "💙", "accent", listOf(argbOf(0xFF0A84FF)), argbOf(0xFF2C2C2E)),
    theme(301, "Green", "Yeşil", "💚", "accent", listOf(argbOf(0xFF30D158)), argbOf(0xFF2C2C2E)),
    theme(302, "Red", "Kırmızı", "❤️‍🔥", "accent", listOf(argbOf(0xFFFF453A)), argbOf(0xFF2C2C2E)),
    theme(303, "Orange", "Turuncu", "🧡", "accent", listOf(argbOf(0xFFFF9F0A)), argbOf(0xFF2C2C2E)),
    theme(304, "Purple", "Mor", "💜", "accent", listOf(argbOf(0xFFBF5AF2)), argbOf(0xFF2C2C2E)),
    theme(305, "Pink", "Pembe", "🩷", "accent", listOf(argbOf(0xFFFF375F)), argbOf(0xFF2C2C2E)),
    theme(306, "Cyan", "Turkuaz", "🩵", "accent", listOf(argbOf(0xFF40C8E0)), argbOf(0xFF2C2C2E)),
    theme(307, "Yellow", "Sarı", "💛", "accent", listOf(argbOf(0xFFFFD60A)), argbOf(0xFF2C2C2E)),
    theme(308, "White", "Beyaz", "🤍", "accent", listOf(argbOf(0xFFE5E5EA)), argbOf(0xFF2C2C2E)),
    theme(309, "Graphite", "Grafit", "🩶", "accent", listOf(argbOf(0xFF8E8E93)), argbOf(0xFF2C2C2E)),
)

internal val MESSAGE_THEMES: List<MessageThemeStyle> = GRADIENT_THEMES + DUO_THEMES + ACCENT_THEMES

/** The chat backgrounds, drawn (no pictures): id to English / Turkish name. */
internal val CHAT_BACKDROPS = listOf(
    "none" to ("None" to "Yok"),
    "sakura" to ("Sakura" to "Sakura"),
    "sky" to ("Sky" to "Gökyüzü"),
    "stars" to ("Stars" to "Yıldızlar"),
    "doodle" to ("Doodle" to "Karalama"),
    "pink" to ("Pink hearts" to "Pembe kalpler"),
    "snow" to ("Snow" to "Kar"),
    "rain" to ("Rain" to "Yağmur"),
    "bubbles" to ("Bubbles" to "Baloncuklar"),
    "waves" to ("Waves" to "Dalgalar"),
    "confetti" to ("Confetti" to "Konfeti"),
    "aurora" to ("Aurora" to "Kuzey ışıkları"),
)

/** The background id for a saved value (the old emoji patterns map to the nearest drawn one). */
internal fun backdropOf(pattern: String): String = when (pattern) {
    "petals" -> "sakura"; "hearts", "heartbeat" -> "pink"; "space" -> "stars"; "dream" -> "sky"
    else -> pattern.takeIf { p -> CHAT_BACKDROPS.any { it.first == p } } ?: "none"
}

internal fun currentMessageTheme(context: Context, address: String? = null): MessageThemeStyle {
    val id = MsgPrefs.themeId(context, address)
    val pattern = backdropOf(MsgPrefs.chatPattern(context, address))
    val animated = MsgPrefs.chatAnimated(context, address)
    MESSAGE_THEMES.firstOrNull { it.id == id }?.let { return it.copy(pattern = pattern, animated = animated, background = MsgPrefs.chatBackground(context, address)) }
    val incoming = MsgPrefs.globalBubbleColor(context, false, address)
    val outgoing = MsgPrefs.globalBubbleColor(context, true, address)
    return MessageThemeStyle(
        id = -1, nameEn = "Custom", nameTr = "Özel", emoji = "✨",
        background = MsgPrefs.chatBackground(context, address),
        incoming = incoming, incomingEnd = incoming, outgoing = outgoing, outgoingEnd = outgoing,
        accent = MsgPrefs.chatAccent(context, address), pattern = pattern, animated = animated,
    )
}

@Composable
internal fun MessageAppearanceEditor(
    theme: MessageThemeStyle,
    selectedId: Int,
    animated: Boolean,
    wallpaperUri: String?,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onPreset: (MessageThemeStyle) -> Unit,
    onColor: (MessageThemeColor, Int) -> Unit,
    onPattern: (String) -> Unit,
    onAnimated: (Boolean) -> Unit,
) {
    var picker by remember { mutableStateOf<MessageThemeColor?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        MessageThemePreview(theme, animated, Modifier.fillMaxWidth().height(200.dp), wallpaperUri)
        Text("${theme.emoji}  ${theme.name}", color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
        ThemeGroup(tr("Gradients", "Renk geçişleri"), GRADIENT_THEMES, selectedId, onPreset)
        ThemeGroup(tr("Two colours", "İki renk"), DUO_THEMES, selectedId, onPreset)
        ThemeGroup(tr("Accent only", "Yalnız vurgu"), ACCENT_THEMES, selectedId, onPreset)
        SectionTitle(tr("Background", "Arka plan"))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(CHAT_BACKDROPS) { (id, names) ->
                BackdropCard(id, tr(names.first, names.second), theme.pattern == id) { onPattern(id) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("play", T.text, 20.dp)
            Spacer(Modifier.width(12.dp))
            Text(tr("Animated background", "Hareketli arka plan"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
            PSwitch(animated, onAnimated)
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PButton(tr("Wallpaper", "Duvar kâğıdı"), compact = true, modifier = Modifier.weight(1f), onClick = onPickWallpaper)
            if (wallpaperUri != null) PButton(tr("Remove", "Kaldır"), compact = true, onClick = onClearWallpaper)
        }
        SectionTitle(tr("Colours", "Renkler"))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeColorButton(tr("Incoming", "Gelen"), theme.incoming, Modifier.weight(1f)) { picker = MessageThemeColor.INCOMING }
            ThemeColorButton(tr("Outgoing", "Giden"), theme.outgoing, Modifier.weight(1f)) { picker = MessageThemeColor.OUTGOING }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeColorButton(tr("Background", "Arka plan"), theme.background ?: T.bg.toArgb(), Modifier.weight(1f)) { picker = MessageThemeColor.BACKGROUND }
            ThemeColorButton(tr("Accent", "Vurgu rengi"), theme.accent, Modifier.weight(1f)) { picker = MessageThemeColor.ACCENT }
        }
        PButton(tr("AMOLED black", "AMOLED siyahı"), compact = true, modifier = Modifier.padding(bottom = 12.dp)) {
            onColor(MessageThemeColor.BACKGROUND, AndroidColor.BLACK)
        }
    }

    picker?.let { target ->
        val initial = when (target) {
            MessageThemeColor.INCOMING -> theme.incoming
            MessageThemeColor.OUTGOING -> theme.outgoing
            MessageThemeColor.BACKGROUND -> theme.background ?: T.bg.toArgb()
            MessageThemeColor.ACCENT -> theme.accent
        }
        MessageThemeColorDialog(
            target = target,
            initial = initial,
            onDismiss = { picker = null },
            onSelect = { color -> onColor(target, color); picker = null },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
}

@Composable
private fun ThemeGroup(title: String, themes: List<MessageThemeStyle>, selectedId: Int, onPreset: (MessageThemeStyle) -> Unit) {
    SectionTitle(title)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(themes, key = { it.id }) { preset -> MessageThemeCard(preset, selectedId == preset.id) { onPreset(preset) } }
    }
}

/** The page colour a small card is drawn on: the look's own (black in AMOLED). */
@Composable
private fun cardBase(): Color = if (T.dark) Color.Black else T.panel

/** A theme's card: its two bubbles one above the other, its name under the card. */
@Composable
private fun MessageThemeCard(theme: MessageThemeStyle, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(Modifier.width(104.dp).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.fillMaxWidth().height(96.dp).clip(shape).background(cardBase())
                .border(if (selected) 2.dp else 1.dp, if (selected) Color(theme.accent) else T.line.copy(alpha = .6f), shape)
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        ) {
            ThemeSampleBubble(tr("Hi!", "Selam!"), theme.incomingColors, Modifier.align(Alignment.Start), small = true)
            ThemeSampleBubble(tr("Hey ${theme.emoji}", "Hey ${theme.emoji}"), theme.outgoingColors, Modifier.align(Alignment.End), small = true)
        }
        Text(theme.name, color = if (selected) T.text else T.sub, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
    }
}

/** A background's card: the drawn background itself (still), its name under it. */
@Composable
private fun BackdropCard(id: String, name: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(Modifier.width(84.dp).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(112.dp).clip(shape).background(cardBase())
            .border(if (selected) 2.dp else 1.dp, if (selected) T.accent else T.line.copy(alpha = .6f), shape)) {
            ChatBackdrop(id, animated = false, base = null, translucent = false, modifier = Modifier.fillMaxSize())
            if (id == "none") PIcon("close", T.sub, 22.dp, Modifier.align(Alignment.Center))
        }
        Text(name, color = if (selected) T.text else T.sub, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
    }
}

@Composable
private fun ThemeColorButton(label: String, color: Int, modifier: Modifier, onClick: () -> Unit) {
    Row(modifier.height(44.dp).clip(RoundedCornerShape(12.dp)).background(T.panel)
        .clickable(onClick = onClick).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(22.dp).clip(CircleShape).background(Color(color)).border(1.dp, T.sub.copy(alpha = 0.5f), CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(label, color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The conversation's background: the theme's colour (if one was chosen) and its drawn background. [translucent]: no base (a bubble's tint shows). */
@Composable
internal fun MessageThemeBackdrop(theme: MessageThemeStyle, animated: Boolean, modifier: Modifier = Modifier, translucent: Boolean = false) {
    ChatBackdrop(backdropOf(theme.pattern), animated, theme.background, translucent, modifier)
}

// ---- the drawn backgrounds ----

private class Bit(val x: Float, val y: Float, val phase: Float, val speed: Int, val size: Float, val k: Int, val hue: Int)

private fun bits(seed: Int, n: Int): List<Bit> {
    val r = kotlin.random.Random(seed)
    val hues = listOf(0xFFFF5252, 0xFFFFD740, 0xFF69F0AE, 0xFF40C4FF, 0xFFE040FB, 0xFFFF6E40).map { it.toInt() }
    return List(n) { Bit(r.nextFloat(), r.nextFloat(), r.nextFloat(), 1 + r.nextInt(4), r.nextFloat(), 1 + r.nextInt(6), hues[r.nextInt(hues.size)]) }
}

private const val TAU = (2 * PI).toFloat()

/**
 * A chat background drawn on a Canvas: falling sakura petals, a sky with drifting clouds, twinkling stars, a doodle pattern, rising pink hearts,
 * snow, rain, bubbles, waves, confetti, aurora. [base] is the chosen colour; without one the look decides (pure black in AMOLED / dark looks
 * where the background is night-like, the background's own light colours otherwise).
 */
@Composable
internal fun ChatBackdrop(id: String, animated: Boolean, base: Int?, translucent: Boolean, modifier: Modifier = Modifier) {
    if (id == "none") {
        if (!translucent && base != null) Box(modifier.background(Color(base)))
        return
    }
    // the time is read only while drawing, so a moving background redraws its canvas and never the chat above it
    val tState: androidx.compose.runtime.State<Float> = if (animated) {
        val tr0 = rememberInfiniteTransition(label = "chat-backdrop")
        tr0.animateFloat(0f, 1f, infiniteRepeatable(tween(60_000, easing = LinearEasing), RepeatMode.Restart), label = "t")
    } else remember { androidx.compose.runtime.mutableFloatStateOf(.37f) }
    val black = (base == null && T.dark && T.bg.toArgb() == AndroidColor.BLACK) || base == AndroidColor.BLACK
    val dark = black || (base?.let { relativeLuminance(it) < .4f } ?: T.dark)
    val parts = remember(id) { bits(id.hashCode(), 90) }
    Canvas(modifier) {
        val t = tState.value
        if (!translucent) when {
            base != null -> drawRect(Color(base))
            black -> drawRect(Color.Black)
            else -> drawRect(Brush.verticalGradient(baseColours(id, dark)))
        }
        when (id) {
            "sakura" -> sakura(parts, t, dark)
            "sky" -> sky(parts, t, dark, black)
            "stars" -> stars(parts, t)
            "doodle" -> doodle(t, dark)
            "pink" -> hearts(parts, t, black)
            "snow" -> snow(parts, t, dark)
            "rain" -> rain(parts, t, dark)
            "bubbles" -> bubbles(parts, t, dark)
            "waves" -> waves(t, dark)
            "confetti" -> confetti(parts, t)
            "aurora" -> aurora(t)
        }
    }
}

private fun baseColours(id: String, dark: Boolean): List<Color> = when (id) {
    "sakura" -> if (dark) listOf(Color(0xFF1E0F17), Color(0xFF0D070B)) else listOf(Color(0xFFFFE4EE), Color(0xFFFFF6F9))
    "sky" -> if (dark) listOf(Color(0xFF0E2340), Color(0xFF27466E)) else listOf(Color(0xFF6EC1F5), Color(0xFFD9F1FF))
    "stars" -> listOf(Color(0xFF0B1033), Color(0xFF2B1B4F))
    "doodle" -> if (dark) listOf(Color(0xFF0B141A), Color(0xFF0B141A)) else listOf(Color(0xFFEFE7DE), Color(0xFFEFE7DE))
    "pink" -> if (dark) listOf(Color(0xFF2A0F1C), Color(0xFF140810)) else listOf(Color(0xFFFFC9DE), Color(0xFFFFEEF5))
    "snow" -> if (dark) listOf(Color(0xFF0E1A2A), Color(0xFF1C2C40)) else listOf(Color(0xFFB9D3E8), Color(0xFFF2F8FD))
    "rain" -> if (dark) listOf(Color(0xFF101820), Color(0xFF1E2A36)) else listOf(Color(0xFF8FA4BA), Color(0xFFD2DCE6))
    "bubbles" -> if (dark) listOf(Color(0xFF041A24), Color(0xFF06303F)) else listOf(Color(0xFFB3E5F5), Color(0xFFEAF9FF))
    "waves" -> if (dark) listOf(Color(0xFF07131F), Color(0xFF0A2236)) else listOf(Color(0xFFDDF3FB), Color(0xFFA8DDF0))
    "confetti" -> if (dark) listOf(Color(0xFF16121C), Color(0xFF0E0B12)) else listOf(Color(0xFFFFF8E7), Color(0xFFFFFDF6))
    "aurora" -> listOf(Color(0xFF020814), Color(0xFF061A26))
    else -> listOf(Color.Transparent, Color.Transparent)
}

/** The place of a falling thing at time [t]: it falls [speed] times a minute, so the loop has no jump. */
private fun fall(t: Float, b: Bit) = ((t * b.speed * 3 + b.phase) % 1f)

private fun DrawScope.petal(cx: Float, cy: Float, s: Float, angle: Float, color: Color) {
    rotate(angle, Offset(cx, cy)) {
        val p = Path().apply {
            moveTo(cx, cy - s / 2)
            quadraticBezierTo(cx + s / 2, cy - s / 6, cx + s * .08f, cy + s / 2)
            lineTo(cx, cy + s * .38f)
            lineTo(cx - s * .08f, cy + s / 2)
            quadraticBezierTo(cx - s / 2, cy - s / 6, cx, cy - s / 2)
            close()
        }
        drawPath(p, color)
    }
}

private fun DrawScope.sakura(parts: List<Bit>, t: Float, dark: Boolean) {
    val cols = listOf(Color(0xFFF7A8C4), Color(0xFFFFC7D9), Color(0xFFF48FB1))
    val a = if (dark) .75f else .95f
    parts.take(34).forEachIndexed { i, b ->
        val s = (7 + b.size * 9).dp.toPx()
        val y = fall(t, b) * (size.height + s * 4) - s * 2
        val x = b.x * size.width + sin(TAU * (t * b.k * 2 + b.phase)) * 22.dp.toPx()
        petal(x, y, s, 360f * (t * b.k + b.phase), cols[i % cols.size].copy(alpha = a))
    }
}

private fun DrawScope.cloud(x: Float, y: Float, r: Float, color: Color) {
    drawCircle(color, r, Offset(x, y))
    drawCircle(color, r * .85f, Offset(x + r * .9f, y - r * .4f))
    drawCircle(color, r * .75f, Offset(x + r * 1.75f, y))
    drawCircle(color, r * .9f, Offset(x + r * .9f, y + r * .15f))
}

private fun DrawScope.sky(parts: List<Bit>, t: Float, dark: Boolean, black: Boolean) {
    val w = size.width; val h = size.height
    if (!dark) {
        drawCircle(Brush.radialGradient(listOf(Color(0x66FFF59D), Color.Transparent), Offset(w * .82f, h * .1f), 70.dp.toPx()), 70.dp.toPx(), Offset(w * .82f, h * .1f))
        drawCircle(Color(0xFFFFE082), 22.dp.toPx(), Offset(w * .82f, h * .1f))
    } else drawCircle(Color.White.copy(alpha = if (black) .35f else .6f), 16.dp.toPx(), Offset(w * .8f, h * .1f))
    val col = Color.White.copy(alpha = when { black -> .14f; dark -> .22f; else -> .92f })
    parts.take(8).forEach { b ->
        val r = (14 + b.size * 18).dp.toPx()
        val span = w + r * 6
        val x = ((t * b.speed + b.phase) % 1f) * span - r * 3
        cloud(x, h * (.08f + b.y * .8f), r, col)
    }
}

private fun DrawScope.stars(parts: List<Bit>, t: Float) {
    parts.forEach { b ->
        val tw = .25f + .75f * abs(sin(TAU * (t * (b.k + 2) * 3 + b.phase)))
        drawCircle(Color.White.copy(alpha = tw), (.6f + b.size * 1.3f).dp.toPx(), Offset(b.x * size.width, b.y * size.height))
    }
    // a shooting star now and then
    val p = (t * 5f) % 1f
    if (p < .18f) {
        val q = p / .18f
        val sx = size.width * (.15f + .5f * parts[0].x); val sy = size.height * .12f
        val ex = sx + size.width * .35f * q; val ey = sy + size.height * .18f * q
        drawLine(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = .9f * (1 - q))), Offset(sx, sy), Offset(ex, ey)), Offset(sx, sy), Offset(ex, ey), 1.6.dp.toPx(), StrokeCap.Round)
    }
}

private fun heartPath(cx: Float, cy: Float, s: Float) = Path().apply {
    moveTo(cx, cy + s * .35f)
    cubicTo(cx - s * .9f, cy - s * .25f, cx - s * .35f, cy - s * .85f, cx, cy - s * .3f)
    cubicTo(cx + s * .35f, cy - s * .85f, cx + s * .9f, cy - s * .25f, cx, cy + s * .35f)
    close()
}

private fun DrawScope.doodle(t: Float, dark: Boolean) {
    val tile = 64.dp.toPx()
    val ink = if (dark) Color.White.copy(alpha = .07f) else Color(0xFF5D4E3C).copy(alpha = .14f)
    val st = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round)
    val shift = ((t * 2f) % 1f) * tile
    val cols = (size.width / tile).toInt() + 2; val rows = (size.height / tile).toInt() + 2
    for (cx in -1..cols) for (ry in -1..rows) {
        val x = cx * tile + shift * .5f; val y = ry * tile + shift
        val kind = ((cx * 7 + ry * 13) % 7 + 7) % 7
        val m = tile * .5f; val s = tile * .18f
        translate(x, y) {
            when (kind) {
                0 -> drawPath(heartPath(m, m, s * 1.4f), ink, style = st)
                1 -> drawCircle(ink, s, Offset(m, m), style = st)
                2 -> { // star
                    val p = Path(); for (i in 0..9) { val r = if (i % 2 == 0) s * 1.2f else s * .5f; val a = (i * 36 - 90) * PI.toFloat() / 180f
                        val px = m + r * kotlin.math.cos(a); val py = m + r * sin(a); if (i == 0) p.moveTo(px, py) else p.lineTo(px, py) }
                    p.close(); drawPath(p, ink, style = st)
                }
                3 -> { drawCircle(ink, s * 1.1f, Offset(m, m), style = st); drawCircle(ink, s * .12f, Offset(m - s * .4f, m - s * .25f)); drawCircle(ink, s * .12f, Offset(m + s * .4f, m - s * .25f))
                    drawArc(ink, 20f, 140f, false, Offset(m - s * .6f, m - s * .4f), Size(s * 1.2f, s * 1.0f), style = st) }
                4 -> { val p = Path(); p.moveTo(m - s * 1.3f, m); for (i in 1..4) p.quadraticBezierTo(m - s * 1.3f + (i - .5f) * s * .65f, m + (if (i % 2 == 0) s else -s) * .6f, m - s * 1.3f + i * s * .65f, m); drawPath(p, ink, style = st) }
                5 -> { drawCircle(ink, s * .35f, Offset(m - s * .2f, m + s * .7f)); drawLine(ink, Offset(m + s * .12f, m + s * .7f), Offset(m + s * .12f, m - s * .8f), st.width); drawLine(ink, Offset(m + s * .12f, m - s * .8f), Offset(m + s * .7f, m - s * .5f), st.width) }
                else -> { val p = Path(); p.moveTo(m, m - s); p.lineTo(m + s, m + s * .8f); p.lineTo(m - s, m + s * .8f); p.close(); drawPath(p, ink, style = st) }
            }
        }
    }
}

private fun DrawScope.hearts(parts: List<Bit>, t: Float, black: Boolean) {
    parts.take(24).forEach { b ->
        val s = (8 + b.size * 12).dp.toPx()
        val y = size.height + s - fall(t, b) * (size.height + s * 3)
        val x = b.x * size.width + sin(TAU * (t * b.k * 2 + b.phase)) * 14.dp.toPx()
        drawPath(heartPath(x, y, s), Color(0xFFFF6FA8).copy(alpha = if (black) .35f else .55f))
    }
}

private fun DrawScope.snow(parts: List<Bit>, t: Float, dark: Boolean) {
    parts.take(70).forEach { b ->
        val r = (1.2f + b.size * 2.6f).dp.toPx()
        val y = fall(t, b) * (size.height + r * 4) - r * 2
        val x = b.x * size.width + sin(TAU * (t * b.k * 3 + b.phase)) * 10.dp.toPx()
        drawCircle(Color.White.copy(alpha = if (dark) .7f else .95f), r, Offset(x, y))
    }
}

private fun DrawScope.rain(parts: List<Bit>, t: Float, dark: Boolean) {
    val col = Color.White.copy(alpha = if (dark) .25f else .55f)
    parts.forEach { b ->
        val len = (10 + b.size * 14).dp.toPx()
        val y = ((t * (b.speed + 3) * 8 + b.phase) % 1f) * (size.height + len * 2) - len
        val x = b.x * size.width
        drawLine(col, Offset(x, y), Offset(x - len * .25f, y + len), 1.2.dp.toPx(), StrokeCap.Round)
    }
}

private fun DrawScope.bubbles(parts: List<Bit>, t: Float, dark: Boolean) {
    val col = Color.White.copy(alpha = if (dark) .3f else .75f)
    parts.take(30).forEach { b ->
        val r = (4 + b.size * 12).dp.toPx()
        val y = size.height + r - fall(t, b) * (size.height + r * 3)
        val x = b.x * size.width + sin(TAU * (t * b.k * 2 + b.phase)) * 8.dp.toPx()
        drawCircle(col, r, Offset(x, y), style = Stroke(1.3.dp.toPx()))
        drawCircle(col, r * .18f, Offset(x - r * .4f, y - r * .4f))
    }
}

private fun DrawScope.waves(t: Float, dark: Boolean) {
    val layers = if (dark) listOf(Color(0xFF0E4A6E), Color(0xFF0B3A57), Color(0xFF082B42)) else listOf(Color(0xFF7FD3E8), Color(0xFF3FB0D6), Color(0xFF1E88B5))
    layers.forEachIndexed { i, col ->
        val base = size.height * (.72f + i * .09f)
        val amp = (10 + i * 4).dp.toPx()
        val p = Path(); p.moveTo(0f, size.height); p.lineTo(0f, base)
        var x = 0f
        val step = 8.dp.toPx()
        while (x <= size.width + step) {
            p.lineTo(x, base + sin(TAU * (x / size.width * (1.5f + i * .5f) + t * (i + 2) * 2)) * amp); x += step
        }
        p.lineTo(size.width, size.height); p.close()
        drawPath(p, col.copy(alpha = if (dark) .8f else .55f))
    }
}

private fun DrawScope.confetti(parts: List<Bit>, t: Float) {
    parts.take(50).forEach { b ->
        val w = (4 + b.size * 5).dp.toPx(); val h = w * .45f
        val y = fall(t, b) * (size.height + w * 4) - w * 2
        val x = b.x * size.width + sin(TAU * (t * b.k * 2 + b.phase)) * 12.dp.toPx()
        rotate(360f * (t * b.k * 4 + b.phase), Offset(x, y)) { drawRect(Color(b.hue).copy(alpha = .85f), Offset(x - w / 2, y - h / 2), Size(w, h)) }
    }
}

private fun DrawScope.aurora(t: Float) {
    val bands = listOf(Color(0xFF00E676), Color(0xFF1DE9B6), Color(0xFF7C4DFF))
    bands.forEachIndexed { i, col ->
        val p = Path()
        val top = size.height * (.12f + i * .08f)
        val step = 10.dp.toPx()
        p.moveTo(0f, top)
        var x = 0f
        while (x <= size.width + step) { p.lineTo(x, top + sin(TAU * (x / size.width * 1.2f + t * (i + 1) * 2 + i * .3f)) * 26.dp.toPx()); x += step }
        p.lineTo(size.width, top + size.height * .35f); p.lineTo(0f, top + size.height * .35f); p.close()
        drawPath(p, Brush.verticalGradient(listOf(col.copy(alpha = .38f), Color.Transparent), top - 30.dp.toPx(), top + size.height * .35f))
    }
    parts0.forEach { (x, y) -> drawCircle(Color.White.copy(alpha = .5f), 1.dp.toPx(), Offset(x * size.width, y * size.height)) }
}

private val parts0 = kotlin.random.Random(7).let { r -> List(40) { r.nextFloat() to r.nextFloat() * .6f } }

@Composable
private fun MessageThemePreview(theme: MessageThemeStyle, animated: Boolean, modifier: Modifier = Modifier, wallpaperUri: String? = null) {
    Box(modifier.clip(RoundedCornerShape(20.dp)).background(theme.background?.let { Color(it) } ?: cardBase())
        .border(1.dp, Color(theme.accent).copy(alpha = 0.65f), RoundedCornerShape(20.dp))) {
        MessageThemeBackdrop(theme, animated, Modifier.fillMaxSize())
        if (wallpaperUri != null) MessageWallpaper(wallpaperUri, Modifier.fillMaxSize(), alpha = .3f)
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
            ThemeSampleBubble(tr("Hi! 🌸", "Selam! 🌸"), theme.incomingColors, Modifier.align(Alignment.Start))
            ThemeSampleBubble(tr("Looks lovely ✨", "Çok güzel olmuş ✨"), theme.outgoingColors, Modifier.align(Alignment.End))
            ThemeSampleBubble(tr("Let's go! ${theme.emoji}", "Hadi başlayalım! ${theme.emoji}"), theme.incomingColors, Modifier.align(Alignment.Start))
        }
    }
}

@Composable
internal fun MessageWallpaper(uri: String, modifier: Modifier = Modifier, alpha: Float = 1f) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val parsed = Uri.parse(uri)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1440) sample *= 2
                context.contentResolver.openInputStream(parsed)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
                }
            }.getOrNull()
        }
    }
    bitmap?.let {
        Image(it.asImageBitmap(), null, modifier.graphicsLayer { this.alpha = alpha }, contentScale = ContentScale.Crop)
    }
}

@Composable
private fun ThemeSampleBubble(text: String, colors: List<Int>, modifier: Modifier = Modifier, small: Boolean = false) {
    val fill = if (colors.size < 2) listOf(colors.first(), colors.first()) else colors
    Text(
        text,
        color = if (fill.map { relativeLuminance(it) }.average() > 0.48) Color.Black else Color.White,
        fontSize = if (small) 11.sp else 13.sp,
        maxLines = 1,
        modifier = modifier.clip(RoundedCornerShape(if (small) 10.dp else 15.dp))
            .background(Brush.linearGradient(fill.map { Color(it) }))
            .padding(horizontal = if (small) 9.dp else 12.dp, vertical = if (small) 4.dp else 8.dp),
    )
}

@Composable
internal fun MessageThemeColorDialog(
    target: MessageThemeColor,
    initial: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    val hsv = remember(initial) { FloatArray(3).also { AndroidColor.colorToHSV(initial, it) } }
    var hue by remember(initial) { mutableFloatStateOf(hsv[0]) }
    var saturation by remember(initial) { mutableFloatStateOf(hsv[1]) }
    var brightness by remember(initial) { mutableFloatStateOf(hsv[2]) }
    val color = Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness)))
    val title = when (target) {
        MessageThemeColor.INCOMING -> tr("Incoming bubble", "Gelen balon")
        MessageThemeColor.OUTGOING -> tr("Outgoing bubble", "Giden balon")
        MessageThemeColor.BACKGROUND -> tr("Chat background", "Sohbet arka planı")
        MessageThemeColor.ACCENT -> tr("Accent colour", "Vurgu rengi")
    }
    WinAlert(
        onDismissRequest = onDismiss,
        title = { Text(title, color = T.text) },
        text = {
            Column {
                Box(Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(12.dp)).background(color))
                Text(tr("Hue", "Ton"), color = T.sub, fontSize = 12.sp)
                Slider(hue, { hue = it }, valueRange = 0f..360f)
                Text(tr("Saturation", "Doygunluk"), color = T.sub, fontSize = 12.sp)
                Slider(saturation, { saturation = it }, valueRange = 0f..1f)
                Text(tr("Brightness", "Parlaklık"), color = T.sub, fontSize = 12.sp)
                Slider(brightness, { brightness = it }, valueRange = 0f..1f)
            }
        },
        confirmButton = { PButton(tr("Apply", "Uygula")) { onSelect(color.toArgb()) } },
        dismissButton = { PButton(tr("Cancel", "İptal")) { onDismiss() } },
    )
}

internal fun relativeLuminance(color: Int): Float {
    val r = AndroidColor.red(color) / 255f
    val g = AndroidColor.green(color) / 255f
    val b = AndroidColor.blue(color) / 255f
    return 0.2126f * r + 0.7152f * g + 0.0722f * b
}
