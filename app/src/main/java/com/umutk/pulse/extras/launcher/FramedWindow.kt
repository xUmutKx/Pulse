package com.umutk.pulse.extras.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.bevel

/** GNOME and KDE put the window's title in the middle of its bar; Xfce, Cinnamon and Windows at the left. */
internal fun linuxTitleAlign(skin: WinSkin) = if (skin.kind == "xfce" && LauncherPrefs.look == "kali") when (KaliConf.str("xfwm4/general/title_alignment")) { "left" -> androidx.compose.ui.text.style.TextAlign.Start; "right" -> androidx.compose.ui.text.style.TextAlign.End; else -> androidx.compose.ui.text.style.TextAlign.Center }
    else if (skin.kind == "gnome" || skin.kind == "kde") androidx.compose.ui.text.style.TextAlign.Center else null

/** The frame for a launcher look: Windows 95 / XP / 7 / 10 / 11 as that Windows draws a window, anything else as a Material card. */
internal fun frameSkin(look: String): WinSkin = LinuxMix.tint(plainSkin(look), look)
private fun plainSkin(look: String): WinSkin = when (look) {
    "win7" -> W7_WINDOW
    "xp" -> XP_WINDOW
    "win95" -> W95_WINDOW
    // Windows 10 windows are black (dark mode): a white title bar and a white body showed through the dark Pulse pages
    "win10", "win10black" -> WinSkin("10", SolidColor(Color(0xFF111111)), Color.White, Color(0xFF0078D7), 1.dp, 0.dp,
        Color.Black, Color(0xFF111111), Color(0xFF1F1F1F), Color.White, Color(0xFFAAAAAA), Color(0xFF26364A), Color.White, Color(0xFF0078D7))
    // dark Mica: near-black grey, so the blurred picture behind never turns the window white
    "win11" -> WinSkin("11", SolidColor(Color(0xFF202020)), Color.White, Color(0xFF202020), 1.dp, 10.dp,
        Color(0xFF1C1C1C), Color(0xFF202020), Color(0xFF2B2B2B), Color.White, Color(0xFFB0B0B0), Color(0xFF3A3A3A), Color.White, Color(0xFF505050))
    // the Linux looks: each distribution's own window decoration (dark, as their default dark themes)
    // Ubuntu, GNOME's Yaru: one dark header, the title in the middle, round buttons, the close one in Ubuntu orange; the selected place in Files is orange too
    "ubuntu" -> WinSkin("gnome", SolidColor(Color(0xFF303030)), Color(0xFFF2F2F2), Color(0xFF303030), 0.dp, 12.dp,
        Color(0xFF242424), Color(0xFF2C2C2C), Color(0xFF383838), Color(0xFFF2F2F2), Color(0xFFAAAAAA), Color(0xFFE95420), Color.White, Color(0xFFE95420))
    // Kali on Plasma: Kali's own window style (kwin-style-kali, a Breeze with its colours): the program's picture at the left, the title in the middle, a line, a square and the cross on a blue disc
    // Kali on Xfce: xfwm4's Kali-Dark (#23252E bar and border, white title, its own round button pictures), the window menu button at the left, the title and the glyph buttons, Kali's blue for the picked row
    "kali" -> if (E17.on("kali")) E17.skin().let { s -> WinSkin("xfce", androidx.compose.ui.graphics.Brush.verticalGradient(listOf(s.up, s.down)), s.ink, s.down, 2.dp, 3.dp,
        Color(0xFF1B1B1B), Color(0xFF242424), Color(0xFF333333), Color(0xFFEDEDED), Color(0xFFA8A8A8), androidx.compose.ui.graphics.lerp(Color(0xFF242424), s.glow, .4f), Color.White, s.glow) }
    else if (kaliXfce() && KaliConf.light()) WinSkin("xfce", SolidColor(KaliArt.title), KaliArt.activeText, KaliArt.title, 1.dp, 4.dp,
        Color(0xFFFFFFFF), Color(0xFFFAFAFA), Color(0xFFF0F1F3), Color(0xFF2E3436), Color(0xFF7A7F87), KaliConf.accent, Color.White, KaliConf.accent)
    else if (kaliXfce()) WinSkin("xfce", SolidColor(KaliArt.title), KaliArt.activeText, KaliArt.title, 1.dp, 4.dp,
        Color(0xFF111318), Color(0xFF181A20), Color(0xFF23262E), Color(0xFFE6E8EE), Color(0xFF8A93A6), androidx.compose.ui.graphics.lerp(Color(0xFF181A20), KaliConf.accent, .4f), Color.White, KaliConf.accent)
    else WinSkin("kde", SolidColor(Plasma.bg), Color.White, Plasma.bg, 1.dp, 5.dp,
        Plasma.bg, Plasma.bg, Plasma.card, Color.White, Plasma.dim, Plasma.hi, Color.White, Plasma.hi)
    // Debian on GNOME (its default): libadwaita's dark headerbar, the title in the middle, round grey buttons
    "debian" -> if (debGnome()) WinSkin("gnome", SolidColor(Adw.headerbar), Adw.ink, Adw.headerbar, 0.dp, 12.dp,
        Adw.view, Adw.headerbar, Adw.button, Adw.ink, Color(0xFFAAAAAA), Color(0xFF26456E), Color.White, Adw.accent)
    // Debian on Xfce, Greybird dark: a slim bar, the title at the left, small square glyph buttons
    else WinSkin("xfce", SolidColor(Color(0xFF2E3440)), Color(0xFFE8ECF2), Color(0xFF2E3440), 1.dp, 4.dp,
        Color(0xFF1E232C), Color(0xFF242A34), Color(0xFF2C333F), Color(0xFFE8ECF2), Color(0xFF8E98A8), Color(0xFF2E4A66), Color.White, Color(0xFF4AA3F0))
    // Linux Mint, Cinnamon's Mint-Y dark: the title at the left, plain glyphs, the close button a mint-green disc
    "linuxmint" -> WinSkin("mint", SolidColor(Color(0xFF2F2F2F)), Color(0xFFEDEDED), Color(0xFF2F2F2F), 1.dp, 6.dp,
        Color(0xFF222222), Color(0xFF282828), Color(0xFF333333), Color(0xFFEDEDED), Color(0xFFA8A8A8), Color(0xFF2E4A36), Color.White, Color(0xFF35A854))
    else -> WinSkin("mat", SolidColor(Color(0xFF1E1E22)), Color.White, Color(0xFF2B2B30), 0.dp, 24.dp,
        Color(0xFF121214), Color(0xFF1E1E22), Color(0xFF26262B), Color.White, Color(0xFFAAAAAA), Color(0xFF34343A), Color.White, Color(0xFF3A3A40))
}

/**
 * A Pulse page drawn inside a window with a title bar, caption buttons and a frame, floating over the launcher (the activity is see-through).
 * Any caption button, or a tap on the desktop around the window, closes it.
 */
@Composable
fun FramedWindow(look: String, title: String, onClose: () -> Unit, onBack: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val skin = remember(look, LinuxMix.of(look), LinuxMix.accentOf(look)) { frameSkin(look) }
    val none = remember { MutableInteractionSource() }
    // the window opens in the middle of the screen; the middle caption button grows it to the whole screen and back
    var maxed by remember { androidx.compose.runtime.mutableStateOf(false) }
    val kw by androidx.compose.animation.core.animateFloatAsState(if (maxed) 1f else .88f, androidx.compose.animation.core.tween(220), label = "winW")
    val kh by androidx.compose.animation.core.animateFloatAsState(if (maxed) 1f else .7f, androidx.compose.animation.core.tween(220), label = "winH")
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .28f)).clickable(interactionSource = none, indication = null, onClick = onClose)) {
        Column(
            Modifier.align(Alignment.Center).statusBarsPadding().navigationBarsPadding().padding(horizontal = 10.dp, vertical = 14.dp).fillMaxWidth(kw).fillMaxHeight(kh)
                .clip(RoundedCornerShape(skin.corner)).background(skin.frame).then(if (skin.kind == "95") Modifier.bevel(true) else Modifier)
                .padding(skin.frameWidth).clickable(interactionSource = none, indication = null) {},
        ) {
            Row(Modifier.fillMaxWidth().height(if (skin.kind == "95") 20.dp else if (skin.kind == "7" || skin.kind == "xp") 30.dp else 36.dp).skinTitle(skin).padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                // inside a page of the window (a Control Panel item) a back arrow leads to where it came from
                if (onBack != null) Box(Modifier.size(28.dp).clickable(onClick = onBack), contentAlignment = Alignment.Center) { com.umutk.pulse.PIcon("back", skin.titleInk, 16.dp) }
                Text(title, color = skin.titleInk, fontSize = 13.sp, fontWeight = if (skin.kind == "xp" || skin.kind == "95" || skin.kind == "gnome") FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), textAlign = linuxTitleAlign(skin))
                Caption(skin, 0, onClose); Caption(skin, 1) { maxed = !maxed }; Caption(skin, 2, onClose)
            }
            Box(Modifier.weight(1f).fillMaxWidth().background(skin.body)) { content() }
        }
    }
}
