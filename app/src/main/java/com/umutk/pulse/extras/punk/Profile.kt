// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.util.Date

private val avatarColors = listOf(
    Color(0xFF66C0F4) to Steam.panel, Color(0xFF75B022) to Color(0xFF2B4A0C), Color(0xFFE5484D) to Color(0xFF4A1013),
    Color(0xFFF5A524) to Color(0xFF4A3008), Color(0xFFA855F7) to Color(0xFF2E1065), Color(0xFF14B8A6) to Color(0xFF053B35),
)

val coverPresets = listOf(
    listOf(Color(0xFF2E3A4A), Color(0xFF171D25)), listOf(Color(0xFF7B1E5A), Color(0xFF1A0F2E)), listOf(Color(0xFF1B5E3A), Color(0xFF0B1F14)),
    listOf(Color(0xFFB8453A), Color(0xFF2A0E0C)), listOf(Color(0xFFF2A33A), Color(0xFF3B1E5E)), listOf(Color(0xFF1A9FFF), Color(0xFF0B1F3A)),
    listOf(Color(0xFF5A6A50), Color(0xFF2B3324)), listOf(Color(0xFF000000), Color(0xFF222222)),
)

@Composable
fun Avatar(s: Store, size: Int) {
    val ctx = LocalContext.current
    remember { PointShop.load(ctx) }
    LaunchedEffect(s.steamId) { s.refreshSteamAvatar() }
    val shape = RoundedCornerShape((size / 8).dp)
    val pic = Modifier.size(size.dp).clip(shape)
    // the Point Shop's frame is drawn around the picture (its file is larger than the picture it goes round)
    Box(Modifier.size(size.dp), contentAlignment = Alignment.Center) {
        // worn from the Point Shop, else the picked photo, else the Steam account's own picture: a moving one moves
        val data: Any? = PointShop.avatar ?: s.photo?.let { java.io.File(it) } ?: s.steamAvatar
        if (data != null) coil.compose.AsyncImage(moving(data), null, pic.border(2.dp, Color(0x66FFFFFF), shape), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        else {
            val (a, b) = avatarColors[s.avatar.mod(avatarColors.size)]
            Box(pic.background(Brush.linearGradient(listOf(a, b))).border(2.dp, Color(0x66FFFFFF), shape), contentAlignment = Alignment.Center) {
                Text(s.userName.take(1).uppercase(), fontSize = (size / 2).sp, fontWeight = FontWeight.Black, color = Color.White)
            }
        }
        PointShop.frame?.let { coil.compose.AsyncImage(moving(it), null, Modifier.requiredSize((size * 1.22f).dp)) }
    }
}

/** Steam'deki seviye rozeti: renk seviyeye göre değişir */
@Composable
fun LevelBadge(level: Int, size: Int = 36) {
    val col = when { level >= 30 -> Color(0xFFE5484D); level >= 20 -> Color(0xFFA855F7); level >= 10 -> Color(0xFF66C0F4); level >= 5 -> Color(0xFF75B022); else -> Color(0xFF8F98A0) }
    Box(Modifier.size(size.dp).clip(CircleShape).border(3.dp, col, CircleShape), contentAlignment = Alignment.Center) {
        Text("$level", color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size * .42f).sp)
    }
}

@Composable
fun WishButton(s: Store, a: AppItem, modifier: Modifier = Modifier) {
    val w = s.isWished(a)
    IconButton({ s.toggleWish(a) }, modifier) {
        Icon(if (w) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, t("İstek listesi", "Wishlist"), tint = if (w) Color(0xFFE5484D) else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun WishlistScreen(s: Store, onOpen: (String) -> Unit, onBack: () -> Unit) {
    var sort by remember { mutableIntStateOf(0) }
    val list = s.wishApps.let { l -> when (sort) { 1 -> l.sortedBy { it.name.lowercase() }; 2 -> l.sortedByDescending { it.updated }; else -> l } }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t("Geri", "Back")) }
            Text(t("İstek listesi", "Wishlist") + " (${list.size})", style = MaterialTheme.typography.titleLarge)
        }
        Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(t("Eklenme", "Date added"), t("Ad", "Name"), t("Güncelleme", "Updated")).forEachIndexed { i, l ->
                FilterChip(sort == i, { sort = i }, { Text(l) })
            }
        }
        if (list.isEmpty()) Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Outlined.FavoriteBorder, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Text(t("İstek listen boş.", "Your wishlist is empty."), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LazyColumn { items(list, key = { it.pkg }) { a ->
            Box { AppRow(s, a, onOpen); WishButton(s, a, Modifier.align(Alignment.TopEnd).padding(end = 6.dp)) }
        } }
    }
}

@Composable
fun ProfileScreen(s: Store, onOpen: (String) -> Unit, onWishlist: () -> Unit, onSettings: () -> Unit, onAchievements: () -> Unit = {}, onSteam: () -> Unit = {}, onNav: (String) -> Unit = {}) {
    var edit by remember { mutableStateOf(false) }
    val df = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    val inst = s.apps.count { s.isInstalled(it) }
    var showRemoved by remember { mutableStateOf(false) }
    val top = s.launches.entries.sortedByDescending { it.value }.mapNotNull { e -> (s.byPkg(e.key) ?: s.resolve(e.key))?.takeIf { showRemoved || s.installed.containsKey(e.key) }?.let { it to e.value } }.take(5)
    val st = s.design.steam
    if (st) { SteamProfile(s, onOpen, onWishlist, onSettings, onAchievements, onSteam, onNav); return }
    MaterialProfile(s, onOpen, onWishlist, onSettings, onAchievements, onSteam, onNav); return
    LazyColumn(Modifier.fillMaxSize().then(if (!st) Modifier.statusBarsPadding() else Modifier)) {
        item {
            Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(coverPresets[s.cover.mod(coverPresets.size)] + MaterialTheme.colorScheme.background)).padding(16.dp)) {
                IconButton(onSettings, Modifier.align(Alignment.TopEnd)) { Icon(Icons.Filled.Settings, t("Ayarlar", "Settings"), tint = Color.White) }
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(s, 84)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.userName, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(t("Üyelik: ", "Member since ") + df.format(Date(s.joined)) + "  ·  🔥 ${s.streak}", fontSize = 12.sp, color = Steam.text)
                            if (s.status.isNotBlank()) Text(s.status, fontSize = 13.sp, color = Steam.btn, fontWeight = FontWeight.SemiBold)
                            if (s.bio.isNotBlank()) Text(s.bio, fontSize = 13.sp, color = Steam.text, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LevelBadge(s.level, 44); Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t("Seviye ${s.level}", "Level ${s.level}") + "  ·  ${s.xp} XP", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            LinearProgressIndicator({ s.levelProgress() }, Modifier.fillMaxWidth().padding(top = 4.dp).height(5.dp).clip(RoundedCornerShape(Steam.corner.dp)), color = Steam.blue, trackColor = Color(0x44000000))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton({ edit = true }) { Icon(Icons.Filled.Edit, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text(t("Profili düzenle", "Edit profile")) }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat(inst.toString(), t("Kurulu", "Installed"), Modifier.weight(1f)) {}
                Stat(s.wishlist.size.toString(), t("İstek listesi", "Wishlist"), Modifier.weight(1f), onWishlist)
                Stat(s.launches.values.sum().toString(), t("Açılış", "Launches"), Modifier.weight(1f)) {}
                Stat(s.getCount.toString(), t("Yükleme", "Downloads"), Modifier.weight(1f)) {}
            }
        }
        item {
            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(4.dp)).background(Steam.btn).clickable { edit = true }.padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                Text(t("Profili düzenle", "Edit profile"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            @Composable fun Rows(items: List<Pair<String, () -> Unit>>) = items.forEach { (n, f) ->
                Row(Modifier.fillMaxWidth().skinBg(0.dp).clickable(onClick = f).padding(horizontal = 16.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(n, Modifier.weight(1f), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold); Icon(Icons.Filled.ChevronRight, null, tint = Steam.dim)
                }
                Spacer(Modifier.height(2.dp))
            }
            Text(t("İÇERİĞİM", "MY CONTENT"), Modifier.padding(16.dp, 18.dp, 16.dp, 8.dp), color = Steam.dim, fontSize = 15.sp, letterSpacing = 1.sp)
            Rows(listOf(t("Steam hesabı", "Steam account") to onSteam, t("İstatistikler", "Statistics") to { onNav("stats") }, t("Koleksiyonlar", "Collections") to { onNav("collections") }))
            Text(s.googleEmail?.let { t("Google: ", "Google: ") + it } ?: t("Google hesabı bağlı değil (Ayarlar'dan giriş yap)", "No Google account (sign in via Settings)"), Modifier.padding(16.dp), color = Steam.dim, fontSize = 13.sp)
        }
        if (s.showcase.isNotEmpty()) {
            item { SectionTitle(t("Vitrin", "Showcase"), s) }
            item { androidx.compose.foundation.lazy.LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(s.showcase.mapNotNull { s.resolve(it) }) { a -> Column(Modifier.width(150.dp).clickable { onOpen(a.pkg) }) { Capsule(a, Modifier.fillMaxWidth().height(86.dp), 32, Steam.corner); Text(a.name, Modifier.padding(top = 4.dp), fontSize = 12.sp, maxLines = 1) } }
            } }
        }
        item {
            Row(Modifier.fillMaxWidth().clickable(onClick = onAchievements).padding(16.dp, 14.dp, 16.dp, 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(t("ROZETLER VE BAŞARIMLAR", "BADGES & ACHIEVEMENTS") + "  ${s.achUnlocked.size}/${ACHIEVEMENTS.size}", Modifier.weight(1f), color = Steam.btn, fontSize = 15.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
                Text(t("Tümü", "All"), color = Steam.link, fontSize = 13.sp); Icon(Icons.Filled.ChevronRight, null, tint = Steam.dim)
            }
            androidx.compose.foundation.lazy.LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ACHIEVEMENTS.sortedByDescending { it.id in s.achUnlocked }.take(14)) { a ->
                    val ok = a.id in s.achUnlocked
                    Column(Modifier.width(76.dp).clip(RoundedCornerShape(Steam.corner.dp)).skinBg().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(if (ok) a.icon else Icons.Filled.Lock, null, tint = if (ok) Steam.btn else Color(0xFF55606C), modifier = Modifier.size(30.dp))
                        Text(t(a.tr, a.en), fontSize = 10.sp, maxLines = 2, color = if (ok) Color.White else Steam.dim, lineHeight = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
        if (top.isNotEmpty()) {
            item { SectionTitle(t("En çok kullandıkların", "Most used"), s) }
            items(top, key = { it.first.pkg }) { (a, n) ->
                Row(Modifier.fillMaxWidth().clickable { onOpen(a.pkg) }.padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(a, 40, 4); Spacer(Modifier.width(10.dp)); Text(a.name, Modifier.weight(1f)); Text("$n ${t("açılış", "launches")}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
    if (edit) EditProfile(s) { edit = false }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Steam.blue)
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfile(s: Store, onDone: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var name by remember { mutableStateOf(s.userName) }
    var bio by remember { mutableStateOf(s.bio) }
    var status by remember { mutableStateOf(s.status) }
    var av by remember { mutableIntStateOf(s.avatar) }
    var cover by remember { mutableIntStateOf(s.cover) }
    var photo by remember { mutableStateOf(s.photo) }
    val show = remember { mutableStateListOf<String>().apply { addAll(s.showcase) } }
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) runCatching {
            val f = java.io.File(ctx.filesDir, "avatar-${System.currentTimeMillis()}.jpg")
            ctx.contentResolver.openInputStream(uri)!!.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
            photo?.let { java.io.File(it).delete() }; photo = f.absolutePath
        }
    }
    val save = { s.saveProfile(name, av, bio); s.saveCustom(cover, status, photo, show); onDone() }
    // Steam's own Edit Profile page: a full screen in the store's colours, the cover and avatar on top as the profile shows them,
    // UPPERCASE section titles, dark boxes for the text, square pickers with a blue ring, and a green Save at the bottom
    androidx.compose.ui.window.Dialog(onDone, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        @Composable fun Section(title: String) = Text(title.uppercase(), Modifier.padding(start = 16.dp, top = 18.dp, bottom = 6.dp), color = Steam.dim, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        @Composable fun Field(v: String, onV: (String) -> Unit, title: String, single: Boolean = true) {
            Section(title)
            androidx.compose.foundation.text.BasicTextField(v, onV, Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(3.dp)).background(Color(0xFF0E141B))
                .border(1.dp, Color(0xFF000000).copy(alpha = .5f), RoundedCornerShape(3.dp)).padding(horizontal = 12.dp, vertical = 11.dp).let { if (single) it else it.heightIn(min = 72.dp) },
                singleLine = single, textStyle = androidx.compose.ui.text.TextStyle(color = Steam.text, fontSize = 15.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(Steam.blue))
        }
        Column(Modifier.fillMaxSize().background(Steam.bg)) {
            // the top bar
            Row(Modifier.fillMaxWidth().background(Steam.top).statusBarsPadding().padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onDone) { Icon(Icons.Filled.Close, t("Vazgeç", "Cancel"), tint = Steam.text) }
                Text(t("PROFİLİ DÜZENLE", "EDIT PROFILE"), Modifier.weight(1f), color = Steam.text, fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = 1.sp)
            }
            Column(Modifier.weight(1f).verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                // the profile as it will look: the cover, the avatar square, the name and status
                Box(Modifier.fillMaxWidth().height(132.dp).background(Brush.verticalGradient(coverPresets[cover.mod(coverPresets.size)]))) {
                    Row(Modifier.align(Alignment.BottomStart).padding(16.dp), verticalAlignment = Alignment.Bottom) {
                        val shape = RoundedCornerShape(4.dp)
                        if (photo != null) coil.compose.AsyncImage(moving(java.io.File(photo!!)), null, Modifier.size(84.dp).clip(shape).border(2.dp, Steam.blue, shape), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                        else { val (ca, cb) = avatarColors[av.mod(avatarColors.size)]
                            Box(Modifier.size(84.dp).clip(shape).background(Brush.linearGradient(listOf(ca, cb))).border(2.dp, Steam.blue, shape), contentAlignment = Alignment.Center) {
                                Text(name.take(1).uppercase(), fontSize = 40.sp, fontWeight = FontWeight.Black, color = Color.White) } }
                        Column(Modifier.padding(start = 14.dp, bottom = 4.dp)) {
                            Text(name.ifBlank { "—" }, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            if (status.isNotBlank()) Text(status, color = Steam.dim, fontSize = 13.sp, maxLines = 1)
                        }
                    }
                }
                Field(name, { name = it.take(24) }, t("Profil adı", "Profile name"))
                Field(status, { status = it.take(40) }, t("Durum / unvan", "Status / title"))
                Field(bio, { bio = it.take(120) }, t("Özet", "Summary"), single = false)
                Section(t("Avatar", "Avatar"))
                Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    avatarColors.forEachIndexed { i, (a, b) ->
                        val on = av == i && photo == null
                        Box(Modifier.size(46.dp).clip(RoundedCornerShape(3.dp)).background(Brush.linearGradient(listOf(a, b))).border(if (on) 2.dp else 1.dp, if (on) Steam.blue else Color.Black.copy(alpha = .4f), RoundedCornerShape(3.dp))
                            .clickable { av = i; photo?.let { java.io.File(it).delete() }; photo = null })
                    }
                }
                Row(Modifier.padding(start = 16.dp, top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.clip(RoundedCornerShape(2.dp)).background(Steam.panel2).clickable { pick.launch("image/*") }.padding(horizontal = 14.dp, vertical = 9.dp)) { Text(t("Fotoğraf yükle", "Upload a photo"), color = Steam.text, fontSize = 14.sp) }
                    if (photo != null) Box(Modifier.clip(RoundedCornerShape(2.dp)).background(Steam.panel2).clickable { photo?.let { java.io.File(it).delete() }; photo = null }.padding(horizontal = 14.dp, vertical = 9.dp)) { Text(t("Kaldır", "Remove"), color = Steam.text, fontSize = 14.sp) }
                }
                Section(t("Profil arka planı", "Profile background"))
                Row(Modifier.padding(horizontal = 16.dp).horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    coverPresets.forEachIndexed { i, g -> Box(Modifier.size(width = 52.dp, height = 70.dp).clip(RoundedCornerShape(3.dp)).background(Brush.verticalGradient(g)).border(if (cover == i) 2.dp else 1.dp, if (cover == i) Steam.blue else Color.Black.copy(alpha = .4f), RoundedCornerShape(3.dp)).clickable { cover = i }) }
                }
                Section(t("Vitrin (en çok 4 uygulama) · ${show.size}/4", "Featured showcase (up to 4 apps) · ${show.size}/4"))
                androidx.compose.foundation.layout.FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    s.libApps.take(40).forEach { a ->
                        val on = a.pkg in show
                        Box(Modifier.clip(RoundedCornerShape(2.dp)).background(if (on) Steam.blue.copy(alpha = .25f) else Steam.panel).border(1.dp, if (on) Steam.blue else Color.Transparent, RoundedCornerShape(2.dp))
                            .clickable { if (on) show.remove(a.pkg) else if (show.size < 4) show.add(a.pkg) }.padding(horizontal = 10.dp, vertical = 7.dp)) {
                            Text(a.name, color = if (on) Color.White else Steam.text, fontSize = 13.sp, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
            // Cancel and the green Save, as at the foot of Steam's page
            Row(Modifier.fillMaxWidth().background(Steam.panel).navigationBarsPadding().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                Box(Modifier.clip(RoundedCornerShape(2.dp)).background(Steam.panel2).clickable(onClick = onDone).padding(horizontal = 18.dp, vertical = 11.dp)) { Text(t("Vazgeç", "Cancel"), color = Steam.text) }
                Box(Modifier.clip(RoundedCornerShape(2.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF75B022), Color(0xFF588A1B)))).clickable(onClick = save).padding(horizontal = 22.dp, vertical = 11.dp)) { Text(t("Kaydet", "Save"), color = Color(0xFFD2EFA9), fontWeight = FontWeight.Bold) }
            }
        }
    }
}

/** Steam mobil "You" sayfası: bordo başlık, kare avatar, üç kutu, mavi düğme, düz satırlar. */
@Composable
private fun SteamProfile(s: Store, onOpen: (String) -> Unit, onWishlist: () -> Unit, onSettings: () -> Unit, onAchievements: () -> Unit, onSteam: () -> Unit, onNav: (String) -> Unit) {
    var edit by remember { mutableStateOf(false) }
    val df = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    val inst = s.apps.count { s.isInstalled(it) }
    var showRemoved by remember { mutableStateOf(false) }
    val top = s.launches.entries.sortedByDescending { it.value }.mapNotNull { e -> (s.byPkg(e.key) ?: s.resolve(e.key))?.takeIf { showRemoved || s.installed.containsKey(e.key) }?.let { it to e.value } }.take(5)
    LazyColumn(Modifier.fillMaxSize().background(Steam.panel)) {
        item {
            SteamProfileHeader(s.userName, { Avatar(s, 88) }, t("Seviye ${s.level} · ${s.xp} XP · 🔥 ${s.streak}", "Level ${s.level} · ${s.xp} XP · 🔥 ${s.streak}"), t("Profili düzenle", "Edit profile"), null, background = PointShop.also { it.load(LocalContext.current) }.background) { edit = true }
            SteamStats(inst.toString() to t("Kurulu", "Installed"), s.wishlist.size.toString() to t("İstek", "Wishlist"), s.getCount.toString() to t("Yükleme", "Downloads")) { if (it == 1) onWishlist() }
            Box(Modifier.fillMaxWidth().background(Steam.topBrush).padding(start = 20.dp, end = 20.dp, bottom = 18.dp)) {
                SteamBigButton(t("Steam hesabı", "Steam account"), Icons.Filled.PersonAdd, onClick = onSteam)
            }
            SteamSection(t("İçeriğim", "My content"))
            SteamRow(t("İstek listesi", "Wishlist"), onClick = onWishlist)
            SteamRow(t("İstatistikler", "Statistics"), onClick = { onNav("stats") })
            SteamRow(t("Koleksiyonlar", "Collections"), onClick = { onNav("collections") })
            SteamRow(t("Topluluk", "Community"), onClick = { onNav("community") })
            SteamRow(t("Puan dükkanı", "Point Shop"), onClick = { onNav("points") })
            SteamRow(t("Rozetler ve başarımlar", "Badges & achievements"), onClick = onAchievements)
            SteamRow(t("Kütüphane", "Library"), onClick = { onNav("library") })
            SteamRow(t("Hesap ayrıntıları", "Account details"), t("Ayarlar, Google, kurulum", "Settings, Google, install"), dark = true, onClick = onSettings)
            SteamRow(t("Hesabı değiştir", "Change account"), s.googleEmail ?: t("Google hesabı bağlı değil", "No Google account"), dark = true, onClick = onSettings)
            SteamRow(t("Üyelik", "Member since"), df.format(Date(s.joined)), dark = true, chevron = false)
        }
        if (s.showcase.isNotEmpty()) {
            item { SteamSection(t("Vitrin", "Showcase")) }
            item { androidx.compose.foundation.lazy.LazyRow(Modifier.background(Steam.panel).padding(bottom = 8.dp), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(s.showcase.mapNotNull { s.resolve(it) }) { a -> Column(Modifier.width(150.dp).clickable { onOpen(a.pkg) }) { Capsule(a, Modifier.fillMaxWidth().height(86.dp), 32, Steam.corner); Text(a.name, Modifier.padding(top = 4.dp), fontSize = 12.sp, maxLines = 1, color = Color.White) } }
            } }
        }
        item { Row(Modifier.fillMaxWidth().background(Steam.panel).clickable { showRemoved = !showRemoved }.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Text(t("Silinen uygulamaları da göster", "Include removed apps"), Modifier.weight(1f), color = Steam.dim, fontSize = 14.sp); SteamSwitch(showRemoved) { showRemoved = it } } }
        if (top.isNotEmpty()) {
            item { SteamSection(t("En çok kullandıkların", "Most used")) }
            items(top, key = { it.first.pkg }) { (a, n) ->
                SteamRow(a.name, "$n ${t("açılış", "launches")}", onClick = { onOpen(a.pkg) })
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
    if (edit) EditProfile(s) { edit = false }
}

/** Material temasında profil: Material 3 kartları, ListItem satırları ve Material ikonları. */
@Composable
private fun MaterialProfile(s: Store, onOpen: (String) -> Unit, onWishlist: () -> Unit, onSettings: () -> Unit, onAchievements: () -> Unit, onSteam: () -> Unit, onNav: (String) -> Unit) {
    var edit by remember { mutableStateOf(false) }
    var showRemoved by remember { mutableStateOf(false) }
    val df = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    val inst = s.apps.count { s.isInstalled(it) }
    val top = s.launches.entries.sortedByDescending { it.value }.mapNotNull { e -> (s.byPkg(e.key) ?: s.resolve(e.key))?.takeIf { showRemoved || s.installed.containsKey(e.key) }?.let { it to e.value } }.take(5)
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Bare(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(s, 72); Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.userName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(t("Üyelik: ", "Member since ") + df.format(Date(s.joined)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(t("Seviye ${s.level} · ${s.xp} XP", "Level ${s.level} · ${s.xp} XP"), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 4.dp))
                        LinearProgressIndicator({ s.levelProgress() }, Modifier.fillMaxWidth().padding(top = 4.dp))
                    }
                    IconButton(onSettings) { Icon(Icons.Filled.Settings, t("Ayarlar", "Settings")) }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Triple(Icons.Filled.Android, inst.toString(), t("Kurulu", "Installed")), Triple(Icons.Filled.Favorite, s.wishlist.size.toString(), t("İstek", "Wishlist")), Triple(Icons.Filled.Download, s.getCount.toString(), t("Yükleme", "Downloads"))).forEach { (ic, v, l) ->
                    Bare(Modifier.weight(1f)) { Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Icon(ic, null, tint = MaterialTheme.colorScheme.primary); Text(v, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); Text(l, style = MaterialTheme.typography.labelSmall) } }
                }
            }
        }
        item { FilledTonalButton({ edit = true }, Modifier.fillMaxWidth()) { Icon(Icons.Filled.Edit, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(t("Profili düzenle", "Edit profile")) } }
        item {
            Bare(Modifier.fillMaxWidth()) {
                Column {
                    @Composable fun Item(ic: ImageVector, title: String, sub: String? = null, f: () -> Unit) = ListItem({ Text(title) }, Modifier.clickable(onClick = f), supportingContent = sub?.let { { Text(it) } }, leadingContent = { Icon(ic, null) }, trailingContent = { Icon(Icons.Filled.ChevronRight, null) }, colors = ListItemDefaults.colors(containerColor = Color.Transparent))
                    Item(Icons.Filled.SportsEsports, t("Steam hesabı", "Steam account"), null, onSteam)
                    Item(Icons.Filled.Favorite, t("İstek listesi", "Wishlist"), null, onWishlist)
                    Item(Icons.Filled.BarChart, t("İstatistikler", "Statistics")) { onNav("stats") }
                    Item(Icons.Filled.Folder, t("Koleksiyonlar", "Collections")) { onNav("collections") }
                    Item(Icons.Filled.Groups, t("Topluluk", "Community")) { onNav("community") }
                    Item(Icons.Filled.Stars, t("Puan dükkanı", "Point Shop")) { onNav("points") }
                    Item(Icons.Filled.EmojiEvents, t("Rozetler ve başarımlar", "Badges & achievements"), "${s.achUnlocked.size}/${ACHIEVEMENTS.size}", onAchievements)
                    Item(Icons.Filled.AccountCircle, t("Google hesabı", "Google account"), s.googleEmail ?: t("Bağlı değil (Ayarlar'dan giriş yap)", "Not signed in (use Settings)"), onSettings)
                }
            }
        }
        if (s.showcase.isNotEmpty()) {
            item { Text(t("Vitrin", "Showcase"), style = MaterialTheme.typography.titleMedium) }
            item { androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(s.showcase.mapNotNull { s.resolve(it) }) { a -> Bare(Modifier.width(150.dp).clip(RoundedCornerShape(14.dp)).clickable { onOpen(a.pkg) }) { Column { Banner(a, Modifier.fillMaxWidth().height(86.dp), icon = 32, fade = false); Text(a.name, Modifier.padding(8.dp), maxLines = 1, style = MaterialTheme.typography.labelMedium) } } }
            } }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("En çok kullandıkların", "Most used"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text(t("Silinenler", "Removed"), style = MaterialTheme.typography.labelSmall); Switch(showRemoved, { showRemoved = it }, Modifier.padding(start = 6.dp))
            }
        }
        items(top, key = { it.first.pkg }) { (a, n) ->
            ListItem({ Text(a.name, maxLines = 1) }, Modifier.clickable { onOpen(a.pkg) }, supportingContent = { Text("$n ${t("açılış", "launches")}") }, leadingContent = { AppIcon(a, 40, 8) }, colors = ListItemDefaults.colors(containerColor = Color.Transparent))
        }
    }
    if (edit) EditProfile(s) { edit = false }
}

@Composable private fun Bare(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) { Column(modifier, content = content) }
