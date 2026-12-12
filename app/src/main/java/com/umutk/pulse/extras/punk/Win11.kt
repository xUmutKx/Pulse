// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Windows 11 / Microsoft Store look: Mica background (a faint blue-violet bloom over #202020), a left navigation rail with a short
 * accent bar beside the selected item, a Fluent title bar with a rounded search box and the profile picture on the right.
 */

/**
 * The Windows look's background: Pulse's own wallpaper (the picture chosen in Pulse, else the Windows 11 one Pulse ships), blurred and darkened
 * under the store's see-through panes; the plain Mica bloom only until it is read.
 */
@androidx.compose.runtime.Composable
fun Modifier.punkWall(): Modifier {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) {
        val B = com.umutk.pulse.features.Backdrop
        if (B.image == null && B.stock == null) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { B.load(ctx.applicationContext) } }
    }
    val B = com.umutk.pulse.features.Backdrop
    val img = B.blurred ?: B.image ?: B.stock ?: return this.mica()
    return this.drawBehind {
        // cover the window, centred
        val s = maxOf(size.width / img.width, size.height / img.height)
        val w = (size.width / s).toInt().coerceIn(1, img.width); val h = (size.height / s).toInt().coerceIn(1, img.height)
        drawImage(img, srcOffset = androidx.compose.ui.unit.IntOffset((img.width - w) / 2, (img.height - h) / 2), srcSize = androidx.compose.ui.unit.IntSize(w, h),
            dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt()))
        drawRect(Color(0xFF101010).copy(alpha = .58f))
    }
}

/** Mica: the window's dark base with a soft bloom of the wallpaper's colours behind everything. */
fun Modifier.mica(): Modifier = this.drawBehind {
    drawRect(Color(0xFF202020))
    val r = size.maxDimension
    drawCircle(Brush.radialGradient(listOf(Color(0x332D63B8), Color.Transparent), Offset(size.width * .85f, size.height * .08f), r * .55f), r * .55f, Offset(size.width * .85f, size.height * .08f))
    drawCircle(Brush.radialGradient(listOf(Color(0x264B3F9E), Color.Transparent), Offset(size.width * .1f, size.height * .45f), r * .5f), r * .5f, Offset(size.width * .1f, size.height * .45f))
    drawCircle(Brush.radialGradient(listOf(Color(0x1A1E7BD8), Color.Transparent), Offset(size.width * .7f, size.height * .95f), r * .45f), r * .45f, Offset(size.width * .7f, size.height * .95f))
}

private val railIcons: Map<Tab, Pair<ImageVector, ImageVector>> = mapOf(
    Tab.STORE to (Icons.Filled.Home to Icons.Outlined.Home),
    Tab.DISCOVER to (Icons.Filled.Explore to Icons.Outlined.Explore),
    Tab.SEARCH to (Icons.Filled.Search to Icons.Outlined.Search),
    Tab.LIBRARY to (Icons.Filled.VideoLibrary to Icons.Outlined.VideoLibrary),
    Tab.UPDATES to (Icons.Filled.Download to Icons.Outlined.Download),
    Tab.PROFILE to (Icons.Filled.Person to Icons.Outlined.Person),
    Tab.MENU to (Icons.Filled.Menu to Icons.Outlined.Menu),
)

/** With the Windows 11 look the tabs move from the bottom bar to a rail on the left; other looks get the content unchanged. */
@Composable
fun Win11Frame(on: Boolean, tab: Tab, updates: Int, order: List<Tab>, onTab: (Tab) -> Unit, content: @Composable () -> Unit) {
    if (!on) { content(); return }
    Row(Modifier.fillMaxSize()) {
        Win11Rail(tab, updates, order, onTab)
        Box(Modifier.weight(1f).fillMaxHeight()) { content() }
    }
}

/** Microsoft Store's rail: Home, Apps... at the top, Library and the menu (Help in the Store) at the bottom. */
@Composable
fun Win11Rail(tab: Tab, updates: Int, order: List<Tab>, onTab: (Tab) -> Unit) {
    val bottom = listOf(Tab.LIBRARY, Tab.MENU).filter { it in order }
    val top = order.filter { it !in bottom }
    Column(Modifier.width(72.dp).fillMaxHeight().statusBarsPadding().navigationBarsPadding().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // the store's mark, where the Microsoft Store shows its bag
        Box(Modifier.padding(top = 4.dp, bottom = 10.dp).size(34.dp).clip(RoundedCornerShape(8.dp)).background(Brush.linearGradient(listOf(Color(0xFF2D9CDB), Color(0xFF0067C0)))), contentAlignment = Alignment.Center) {
            Text("P", color = Color.White, fontFamily = LogoFont, fontSize = 18.sp)
        }
        top.forEach { RailItem(it, it == tab, if (it == Tab.UPDATES) updates else 0) { onTab(it) } }
        Spacer(Modifier.weight(1f))
        bottom.forEach { RailItem(it, it == tab, if (it == Tab.UPDATES) updates else 0) { onTab(it) } }
    }
}

@Composable
private fun RailItem(t: Tab, sel: Boolean, badge: Int, onClick: () -> Unit) {
    val bg by animateColorAsState(if (sel) Color(0x14FFFFFF) else Color.Transparent, tween(180), label = "rb")
    val bar by animateDpAsState(if (sel) 16.dp else 0.dp, tween(200), label = "rbar")
    Box(Modifier.padding(horizontal = 4.dp, vertical = 2.dp).fillMaxWidth().height(58.dp).clip(RoundedCornerShape(6.dp)).background(bg).clickable(onClick = onClick)) {
        Box(Modifier.align(Alignment.CenterStart).width(3.dp).height(bar).clip(RoundedCornerShape(2.dp)).background(Steam.link))
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            val ic = railIcons[t] ?: (Icons.Filled.Circle to Icons.Outlined.Circle)
            BadgedBox({ if (badge > 0) Badge(containerColor = Steam.btn, contentColor = Color.White) { Text("$badge") } }) {
                Icon(if (sel) ic.first else ic.second, t.label, tint = if (sel) Steam.link else Color(0xFFD6D6D6), modifier = Modifier.size(22.dp))
            }
            Text(t.label, Modifier.padding(top = 3.dp), color = if (sel) Color.White else Steam.dim, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Microsoft Store title bar: the rounded search box ("Search apps, games, movies and more") and the profile picture. */
@Composable
fun Win11TopBar(s: Store, onNav: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF2C2C2C))
            .border(1.dp, Brush.verticalGradient(listOf(Color(0xFF3A3A3A), Color(0xFF2A2A2A))), RoundedCornerShape(8.dp))
            .drawBehind { drawRect(Color(0xFF8A8A8A), Offset(0f, size.height - 1.dp.toPx()), androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx())) }
            .clickable { onNav("search") }.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(t("Uygulama, oyun ve daha fazlasını ara", "Search apps, games and more"), Modifier.weight(1f), color = Steam.dim, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(Icons.Filled.Search, null, tint = Color(0xFFCFCFCF), modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        if (s.loading) { CircularProgressIndicator(Modifier.size(18.dp), color = Steam.link, strokeWidth = 2.dp); Spacer(Modifier.width(10.dp)) }
        Box(Modifier.clip(CircleShape).clickable { onNav("profile") }) { Avatar(s, 34) }
    }
}

/** Section heading as in the Microsoft Store: plain white semibold title, "See all" as a quiet link on the right. */
@Composable
fun Win11Heading(text: String, modifier: Modifier = Modifier, onSeeAll: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (onSeeAll != null) Text(t("Tümünü gör", "See all"), Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onSeeAll).padding(horizontal = 10.dp, vertical = 6.dp), color = Steam.link, fontSize = 13.sp)
    }
}
