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
import androidx.compose.foundation.layout.fillMaxHeight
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

/** A second small thing next to a theme's emoji on its card (none for the plain ones). */
private val THEME_EXTRA = mapOf(
    "hearts" to "💕", "heartbeat" to "💗", "bubbles" to "🫧", "petals" to "🌸", "sparkles" to "✨", "stars" to "✨", "space" to "⭐",
    "snow" to "❄️", "leaves" to "🍁", "rain" to "💧", "music" to "🎵", "confetti" to "🎈", "fireworks" to "🎆", "bats" to "🦇",
    "fruit" to "🌿", "sports" to "🏆", "fire" to "✨", "lightning" to "⚡", "dream" to "⭐", "crystal" to "✨", "aurora" to "✨",
)
internal fun themeExtra(t: MessageThemeStyle): String? = THEME_EXTRA[t.pattern]?.takeIf { it != t.emoji }

// Every theme is AMOLED: a pure black background, the incoming bubble a near-black grey with a touch of the theme's colour,
// the outgoing bubble and the accent in the theme's one colour (no second colour, no tinted background)
internal val MESSAGE_THEMES: List<MessageThemeStyle> = MESSAGE_THEME_SEEDS.mapIndexed { index, seed ->
    val isAmoled = seed.name == "Monochrome AMOLED"
    val hue = seed.hue
    val sat = if (isAmoled) 0f else seed.saturation.coerceIn(.55f, .9f)
    val main = if (isAmoled) AndroidColor.rgb(0xE6, 0xE6, 0xE6) else hsv(hue, sat, .92f)
    MessageThemeStyle(
        id = index,
        name = seed.name,
        emoji = seed.emoji,
        background = AndroidColor.BLACK,
        incoming = hsv(hue, if (isAmoled) 0f else .22f, .15f),
        incomingEnd = hsv(hue, if (isAmoled) 0f else .22f, .15f),
        outgoing = if (isAmoled) AndroidColor.rgb(0x3A, 0x3A, 0x3C) else hsv(hue, sat, .62f),
        outgoingEnd = if (isAmoled) AndroidColor.rgb(0x3A, 0x3A, 0x3C) else hsv(hue, sat, .62f),
        accent = main,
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
    // like the Weather cards: black, the theme's one colour, its emoji (and one small thing more)
    val shape = RoundedCornerShape(16.dp)
    val accent = Color(theme.accent)
    Box(
        Modifier.width(152.dp).height(70.dp).clip(shape)
            .background(Color.Black)
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.12f), shape)
            .clickable(onClick = onClick),
    ) {
        Box(Modifier.align(Alignment.CenterEnd).padding(end = 10.dp).size(46.dp)) {
            Text(theme.emoji, fontSize = 28.sp, modifier = Modifier.align(Alignment.Center))
            themeExtra(theme)?.let { Text(it, fontSize = 13.sp, modifier = Modifier.align(Alignment.TopEnd)) }
        }
        Column(Modifier.fillMaxHeight().padding(start = 10.dp, end = 60.dp, top = 9.dp, bottom = 9.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text(theme.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(22.dp).height(10.dp).clip(RoundedCornerShape(5.dp)).background(Color(theme.incoming)))
                Spacer(Modifier.width(4.dp))
                Box(Modifier.width(30.dp).height(10.dp).clip(RoundedCornerShape(5.dp)).background(accent))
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
        // black with only two quiet things on it: the theme's emoji in a top corner and one more low on the other side
        if (theme.pattern != "none") {
            val extra = themeExtra(theme) ?: theme.emoji
            listOf(Triple(.74f, .05f, theme.emoji), Triple(.06f, .74f, extra)).forEachIndexed { index, (x, y, emoji) ->
                val drift = if (animated) sin((phase + index * .5f) * 2f * PI.toFloat()) else 0f
                val pulse = if (animated && theme.pattern == "heartbeat") 1f + 0.12f * abs(sin((phase * 2f + index * 0.3f) * 2f * PI.toFloat())) else 1f
                Text(
                    emoji,
                    fontSize = if (index == 0) 40.sp else 30.sp,
                    modifier = Modifier.offset(x = maxWidth * x, y = maxHeight * y + (drift * 6f).dp)
                        .graphicsLayer { alpha = 0.16f; rotationZ = drift * 8f; scaleX = pulse; scaleY = pulse },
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
