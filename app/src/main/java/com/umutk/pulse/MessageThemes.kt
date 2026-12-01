package com.umutk.pulse

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class MessageThemeStyle(
    val id: Int,
    val name: String,
    val emoji: String,
    val background: Int?,
    val incoming: Int,
    val incomingEnd: Int,
    val outgoing: Int,
    val outgoingEnd: Int,
    val accent: Int,
    val pattern: String,
    val animated: Boolean,
)

internal enum class MessageThemeColor { INCOMING, OUTGOING, BACKGROUND, ACCENT }

private data class ThemeSeed(
    val name: String,
    val emoji: String,
    val hue: Float,
    val pattern: String,
    val saturation: Float = 0.62f,
    val accentOffset: Float = 176f,
)

private val MESSAGE_THEME_SEEDS = listOf(
    ThemeSeed("Love", "❤️", 338f, "hearts", 0.72f, 22f),
    ThemeSeed("Valentine", "💝", 346f, "hearts", 0.65f),
    ThemeSeed("Heartbeat", "💓", 4f, "heartbeat", 0.72f),
    ThemeSeed("Love Potion", "🧪", 286f, "bubbles", 0.68f),
    ThemeSeed("Heartbreak", "💔", 258f, "hearts", 0.56f),
    ThemeSeed("Rose Petals", "🌹", 350f, "petals", 0.66f),
    ThemeSeed("Love at First Sight", "💘", 322f, "sparkles", 0.65f),
    ThemeSeed("Soulmate", "🫶", 40f, "hearts", 0.6f),
    ThemeSeed("Monochrome AMOLED", "◐", 220f, "stars", 0.08f),
    ThemeSeed("Cyberpunk", "🤖", 176f, "glitch", 0.86f),
    ThemeSeed("Midnight", "🌙", 224f, "stars", 0.66f),
    ThemeSeed("Space", "🪐", 248f, "space", 0.76f),
    ThemeSeed("Eclipse", "🌘", 34f, "eclipse", 0.72f),
    ThemeSeed("Laser", "⚡", 120f, "laser", 0.9f),
    ThemeSeed("Matrix Code", "💻", 128f, "matrix", 0.82f, 0f),
    ThemeSeed("Black Hole", "🌀", 270f, "rings", 0.78f),
    ThemeSeed("Dark Matter", "🔮", 282f, "energy", 0.76f),
    ThemeSeed("Aurora", "🌌", 158f, "aurora", 0.72f, 28f),
    ThemeSeed("Sakura Japan", "🌸", 342f, "petals", 0.58f, 18f),
    ThemeSeed("Rainy Day", "🌧️", 205f, "rain", 0.4f),
    ThemeSeed("Sunset", "🌅", 22f, "sunset", 0.76f),
    ThemeSeed("Ocean", "🌊", 192f, "bubbles", 0.68f),
    ThemeSeed("Winter Wonderland", "❄️", 188f, "snow", 0.46f),
    ThemeSeed("Autumn", "🍂", 26f, "leaves", 0.72f),
    ThemeSeed("Starry Night", "⭐", 46f, "stars", 0.72f),
    ThemeSeed("Storm", "⛈️", 222f, "storm", 0.48f),
    ThemeSeed("Desert Night", "🌵", 28f, "desert", 0.66f),
    ThemeSeed("Lo-Fi", "🎧", 28f, "music", 0.58f),
    ThemeSeed("Vaporwave", "🌴", 306f, "grid", 0.76f),
    ThemeSeed("Disco", "🪩", 282f, "disco", 0.72f),
    ThemeSeed("Graffiti", "🎨", 18f, "graffiti", 0.82f),
    ThemeSeed("Anime Manga", "💥", 350f, "manga", 0.76f),
    ThemeSeed("Retro Arcade", "👾", 286f, "pixels", 0.78f),
    ThemeSeed("Tie-Dye", "🌈", 292f, "rainbow", 0.78f),
    ThemeSeed("Pop Art", "💥", 52f, "pop", 0.84f),
    ThemeSeed("Birthday", "🎂", 226f, "confetti", 0.72f),
    ThemeSeed("Celebration", "🎉", 42f, "fireworks", 0.78f),
    ThemeSeed("Halloween", "🎃", 28f, "bats", 0.78f),
    ThemeSeed("Holiday", "🎄", 136f, "snow", 0.66f),
    ThemeSeed("Boba Tea", "🧋", 24f, "bubbles", 0.48f),
    ThemeSeed("Avocado", "🥑", 112f, "fruit", 0.58f),
    ThemeSeed("Ice Cream", "🍦", 326f, "icecream", 0.42f),
    ThemeSeed("Basketball", "🏀", 26f, "sports", 0.76f, 24f),
    ThemeSeed("Astrology", "♌", 46f, "astrology", 0.74f),
    ThemeSeed("Crystal", "💎", 276f, "crystal", 0.72f),
    ThemeSeed("Dream", "☁️", 258f, "dream", 0.54f),
    ThemeSeed("Pride", "🏳️‍🌈", 322f, "rainbow", 0.76f),
    ThemeSeed("Chill", "🍃", 146f, "chill", 0.38f),
    ThemeSeed("Fire", "🔥", 16f, "fire", 0.82f, 18f),
    ThemeSeed("Electricity", "⚡", 186f, "lightning", 0.86f),
)

private fun hsv(hue: Float, saturation: Float, value: Float): Int =
    AndroidColor.HSVToColor(floatArrayOf((hue + 360f) % 360f, saturation.coerceIn(0f, 1f), value.coerceIn(0f, 1f)))

internal val MESSAGE_THEMES: List<MessageThemeStyle> = MESSAGE_THEME_SEEDS.mapIndexed { index, seed ->
    val variant = index % 5
    val hue = seed.hue + variant * 5f
    val isAmoled = seed.name == "Monochrome AMOLED"
    val romantic = seed.name == "Love"
    val background = if (isAmoled) AndroidColor.BLACK else hsv(hue, seed.saturation * 0.48f, 0.18f + variant * 0.018f)
    val incoming = hsv(hue, seed.saturation * 0.43f, 0.24f + variant * 0.018f)
    val incomingEnd = hsv(hue + 12f, seed.saturation * 0.52f, 0.31f + variant * 0.016f)
    val outgoing = hsv(if (romantic) 350f + variant * 3f else hue + 154f, seed.saturation * 0.78f, 0.54f + variant * 0.025f)
    val outgoingEnd = hsv(if (romantic) 330f + variant * 3f else hue + 186f, seed.saturation * 0.9f, 0.68f + variant * 0.022f)
    MessageThemeStyle(
        id = index,
        name = seed.name,
        emoji = seed.emoji,
        background = background,
        incoming = incoming,
        incomingEnd = incomingEnd,
        outgoing = outgoing,
        outgoingEnd = outgoingEnd,
        accent = hsv(hue + seed.accentOffset, 0.82f, 0.96f),
        pattern = seed.pattern,
        animated = index % 8 != 7,
    )
}

internal fun currentMessageTheme(context: Context, address: String? = null): MessageThemeStyle {
    val id = MsgPrefs.themeId(context, address)
    MESSAGE_THEMES.getOrNull(id)?.let { return it }
    val incoming = MsgPrefs.globalBubbleColor(context, false, address)
    val outgoing = MsgPrefs.globalBubbleColor(context, true, address)
    return MessageThemeStyle(
        id = -1,
        name = tr("Custom", "Özel"),
        emoji = "✨",
        background = MsgPrefs.chatBackground(context, address),
        incoming = incoming,
        incomingEnd = incoming,
        outgoing = outgoing,
        outgoingEnd = outgoing,
        accent = MsgPrefs.chatAccent(context, address),
        pattern = MsgPrefs.chatPattern(context, address),
        animated = MsgPrefs.chatAnimated(context, address),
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
        Text(tr("Preview", "Önizleme"), color = T.sub, fontSize = 13.sp)
        MessageThemePreview(theme, animated, Modifier.fillMaxWidth().height(190.dp), wallpaperUri)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PButton(tr("Choose wallpaper", "Duvar kâğıdı seç"), compact = true, modifier = Modifier.weight(1f), onClick = onPickWallpaper)
            if (wallpaperUri != null) PButton(tr("Remove", "Kaldır"), compact = true, onClick = onClearWallpaper)
        }
        Text(tr("50 chat themes", "50 sohbet teması"), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MESSAGE_THEMES.chunked(2)) { column ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    column.forEach { preset ->
                        MessageThemeChip(preset, selectedId == preset.id) { onPreset(preset) }
                    }
                }
            }
        }
        Text(tr("Customize colours", "Renkleri özelleştir"), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeColorButton(tr("Incoming", "Gelen"), theme.incoming, Modifier.weight(1f)) { picker = MessageThemeColor.INCOMING }
            ThemeColorButton(tr("Outgoing", "Giden"), theme.outgoing, Modifier.weight(1f)) { picker = MessageThemeColor.OUTGOING }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeColorButton(tr("Background", "Arka plan"), theme.background ?: T.bg.toArgb(), Modifier.weight(1f)) { picker = MessageThemeColor.BACKGROUND }
            ThemeColorButton(tr("Accent", "Vurgu rengi"), theme.accent, Modifier.weight(1f)) { picker = MessageThemeColor.ACCENT }
        }
        PButton(tr("Use pure AMOLED black", "Tam AMOLED siyahı kullan"), compact = true, modifier = Modifier.padding(top = 8.dp)) {
            onColor(MessageThemeColor.BACKGROUND, AndroidColor.BLACK)
        }
        Text(tr("Emoji pattern", "Emoji deseni"), color = T.text, fontSize = 15.sp, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("hearts", "petals", "sports", "bubbles", "stars", "leaves", "sparkles", "skull", "rgb", "none").forEach { pattern ->
                val label = when (pattern) {
                    "hearts" -> "❤️"
                    "petals" -> "🌸"
                    "sports" -> "🏀"
                    "bubbles" -> "🫧"
                    "stars" -> "⭐"
                    "leaves" -> "🍃"
                    "sparkles" -> "✨"
                    "skull" -> "💀"
                    "rgb" -> "🌈"
                    else -> tr("Off", "Kapalı")
                }
                PChip(theme.pattern == pattern, label) { onPattern(pattern) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("Animate emoji", "Emojileri canlandır"), color = T.text, fontSize = 15.sp)
                Text(tr("Subtle movement in the conversation background", "Sohbet arka planında hafif hareket"), color = T.sub, fontSize = 12.sp)
            }
            PSwitch(animated, onAnimated)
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
private fun MessageThemeChip(theme: MessageThemeStyle, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier.width(152.dp).height(62.dp).clip(shape)
            .background(Color(theme.background ?: 0xFF20232A.toInt()))
            .border(if (selected) 2.dp else 1.dp, if (selected) Color(theme.accent) else T.sub.copy(alpha = 0.45f), shape)
            .clickable(onClick = onClick),
    ) {
        MessageThemeBackdrop(theme, animated = false, Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(horizontal = 7.dp, vertical = 5.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(theme.emoji, fontSize = 14.sp)
                Spacer(Modifier.width(4.dp))
                Text(theme.name, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Box(Modifier.size(8.dp).clip(CircleShape).background(Color(theme.accent)))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ThemeSampleBubble("Hi", theme.incoming, theme.incomingEnd, Modifier)
                Spacer(Modifier.weight(1f))
                ThemeSampleBubble("✨", theme.outgoing, theme.outgoingEnd, Modifier)
            }
        }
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

@Composable
internal fun MessageThemeBackdrop(theme: MessageThemeStyle, animated: Boolean, modifier: Modifier = Modifier) {
    val phase = if (animated && theme.pattern != "none") {
        val transition = rememberInfiniteTransition(label = "message-theme-emoji")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(11000, easing = LinearEasing), RepeatMode.Restart),
            label = "emoji-drift",
        )
        value
    } else 0f
    BoxWithConstraints(modifier.background(Color(theme.background ?: 0x00000000))) {
        if (theme.pattern == "rgb") {
            val hue = phase * 360f
            Box(
                Modifier.fillMaxSize().background(
                    Brush.linearGradient(
                        listOf(
                            Color(AndroidColor.HSVToColor(floatArrayOf(hue, .9f, .8f))).copy(alpha = .14f),
                            Color(AndroidColor.HSVToColor(floatArrayOf((hue + 120f) % 360f, .9f, .8f))).copy(alpha = .14f),
                            Color(AndroidColor.HSVToColor(floatArrayOf((hue + 240f) % 360f, .9f, .8f))).copy(alpha = .14f),
                        ),
                    ),
                ),
            )
        }
        if (theme.pattern != "none") {
            val positions = listOf(0.07f to 0.12f, 0.58f to 0.10f, 0.82f to 0.29f, 0.22f to 0.42f,
                0.69f to 0.55f, 0.08f to 0.72f, 0.45f to 0.84f, 0.84f to 0.90f)
            positions.forEachIndexed { index, (x, y) ->
                val drift = if (animated) ((phase + index * 0.13f) % 1f) else 0f
                val pulse = if (animated && theme.pattern == "heartbeat") {
                    1f + 0.15f * abs(sin((phase * 2f + index * 0.13f) * 2f * PI.toFloat()))
                } else 1f
                val emoji = when (theme.pattern) {
                    "hearts", "heartbeat" -> if (index % 2 == 0) "💗" else "♡"
                    "skull" -> if (index % 3 == 0) "💀" else "✦"
                    "rgb" -> if (index % 2 == 0) "✦" else "✧"
                    "petals" -> if (index % 2 == 0) "🌸" else "🌷"
                    "sports" -> if (index % 2 == 0) "🏀" else "✨"
                    "bubbles" -> if (index % 2 == 0) "🫧" else "◦"
                    "stars", "astrology" -> if (index % 2 == 0) "⭐" else "✨"
                    "leaves" -> if (index % 2 == 0) "🍂" else "🍁"
                    "rain" -> if (index % 2 == 0) "💧" else "⋰"
                    "snow" -> if (index % 2 == 0) "❄️" else "✳"
                    "matrix", "glitch" -> if (index % 2 == 0) "▦" else "01"
                    "space", "rings", "eclipse" -> if (index % 2 == 0) "🪐" else "🌙"
                    "fire", "lightning", "laser", "storm" -> if (index % 2 == 0) "⚡" else "✨"
                    "music" -> if (index % 2 == 0) "♫" else "🎧"
                    "grid" -> if (index % 2 == 0) "▦" else "🌴"
                    "disco" -> if (index % 2 == 0) "🪩" else "✦"
                    "manga", "pop", "graffiti" -> if (index % 2 == 0) "💥" else theme.emoji
                    "pixels" -> if (index % 2 == 0) "👾" else "♥"
                    "rainbow" -> if (index % 2 == 0) "🌈" else "✨"
                    "confetti", "fireworks" -> if (index % 2 == 0) "🎉" else "✦"
                    "bats" -> if (index % 2 == 0) "🦇" else "🎃"
                    "fruit" -> if (index % 2 == 0) "🥑" else "🍃"
                    "icecream" -> if (index % 2 == 0) "🍦" else "🍬"
                    "steam" -> if (index % 2 == 0) "☕" else "〰"
                    "crystal" -> if (index % 2 == 0) "💎" else "✧"
                    "dream" -> if (index % 2 == 0) "☁️" else "🌙"
                    "chill" -> if (index % 2 == 0) "🍃" else "🌿"
                    "desert" -> if (index % 2 == 0) "🌵" else "☄️"
                    "aurora", "sunset", "energy" -> if (index % 2 == 0) theme.emoji else "✦"
                    else -> if (index % 2 == 0) theme.emoji else "✨"
                }
                Text(
                    emoji,
                    fontSize = if (index % 3 == 0) 21.sp else 17.sp,
                    modifier = Modifier.offset(x = maxWidth * x, y = maxHeight * y + (drift * 15f).dp)
                        .graphicsLayer {
                            alpha = 0.13f
                            rotationZ = sin((phase + index * 0.21f) * 2f * PI.toFloat()) * if (animated) 12f else 0f
                            scaleX = pulse
                            scaleY = pulse
                        }.offset(x = if (animated) (sin((phase + index * 0.23f) * 2f * PI.toFloat()) * 8f).dp else 0.dp),
                )
            }
        }
    }
}

@Composable
private fun MessageThemePreview(theme: MessageThemeStyle, animated: Boolean, modifier: Modifier = Modifier, wallpaperUri: String? = null) {
    Box(modifier.clip(RoundedCornerShape(20.dp)).border(1.dp, Color(theme.accent).copy(alpha = 0.65f), RoundedCornerShape(20.dp))) {
        MessageThemeBackdrop(theme, animated, Modifier.fillMaxSize())
        if (wallpaperUri != null) MessageWallpaper(wallpaperUri, Modifier.fillMaxSize(), alpha = .3f)
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${theme.emoji}  ${tr("Chat preview", "Sohbet önizlemesi")}", color = T.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            ThemeSampleBubble(tr("Hi! 🌸", "Selam! 🌸"), theme.incoming, theme.incomingEnd, Modifier.align(Alignment.Start))
            ThemeSampleBubble(tr("Looks lovely ✨", "Çok güzel olmuş ✨"), theme.outgoing, theme.outgoingEnd, Modifier.align(Alignment.End))
            ThemeSampleBubble(tr("Let's go! 🏀", "Hadi başlayalım! 🏀"), theme.incoming, theme.incomingEnd, Modifier.align(Alignment.Start))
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
private fun ThemeSampleBubble(text: String, start: Int, end: Int, modifier: Modifier = Modifier) {
    Text(
        text,
        color = if (relativeLuminance(start) > 0.48f) Color.Black else Color.White,
        fontSize = 13.sp,
        modifier = modifier.clip(RoundedCornerShape(15.dp))
            .background(Brush.linearGradient(listOf(Color(start), Color(end))))
            .padding(horizontal = 12.dp, vertical = 8.dp),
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
