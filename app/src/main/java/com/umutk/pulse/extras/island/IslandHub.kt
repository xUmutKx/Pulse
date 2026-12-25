package com.umutk.pulse.extras.island

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.umutk.pulse.Compat
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.extras.blackout.BoBtn
import com.umutk.pulse.extras.blackout.BoButtons
import com.umutk.pulse.extras.blackout.BoCard
import com.umutk.pulse.extras.blackout.BoNavRow
import com.umutk.pulse.extras.blackout.BoStatus
import com.umutk.pulse.extras.blackout.BoSwitchRow
import com.umutk.pulse.pageGutter
import com.umutk.pulse.tr

/**
 * Island settings: a home page with the switch, what it needs, a live preview and the categories; each category is a page of its own
 * (look, buttons and icons, motion, size and place, events, notifications, apps, gestures, the resting pill, music, the light, root and Shizuku).
 */
@Composable
fun IslandHub(onBack: () -> Unit) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { IslandPrefs.load(ctx) }
    var page by rememberSaveable { mutableStateOf("home") }
    // the look whose island is being changed: Pulse's own look first
    var look by rememberSaveable { mutableStateOf(IslandStyle.currentLook(ctx)) }
    DisposableEffect(Unit) { onDispose { IslandService.calibrate(false) } }
    BackHandler { if (page != "home") page = "home" else onBack() }
    val cat = CATS.firstOrNull { it.id == page }

    Column(Modifier.fillMaxSize().background(com.umutk.pulse.pageBg)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = pageGutter).padding(top = 12.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("back", T.text, 22.dp, Modifier.clickable { if (page != "home") page = "home" else onBack() })
            Text(cat?.title?.invoke() ?: tr("Island", "Ada"), color = T.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 8.dp))
        }
        if (page == "apps") {
            Box(Modifier.weight(1f).padding(horizontal = pageGutter)) { AppsPage() }
        } else Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = pageGutter, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            when (page) {
                "home" -> HomePage(look) { page = it }
                "look" -> { PreviewCard(look); LookPick(look) { look = it }; LookPage(look) }
                "buttons" -> { PreviewCard(look, start = "notif", open = true); LookPick(look) { look = it }; ButtonsPage(look) }
                "motion" -> { PreviewCard(look); LookPick(look) { look = it }; MotionPage(look) }
                "place" -> PlacePage()
                "events" -> EventsPage()
                "notif" -> { PreviewCard(look, start = "notif"); NotifPage() }
                "gestures" -> GesturesPage()
                "empty" -> { PreviewCard(look, start = "empty"); EmptyPage() }
                "music" -> { PreviewCard(look, start = "music", open = true); MusicPage() }
                "light" -> LightPage()
                "root" -> { PreviewCard(look, start = "empty"); RootPage() }
            }
            if (page == "home") com.umutk.pulse.ExtraLookRow()
            Box(Modifier.height(24.dp))
        }
    }
}

internal class IsCat(val id: String, val icon: String, val title: () -> String, val sub: () -> String)

internal val CATS = listOf(
    IsCat("look", "palette", { tr("Look", "Görünüm") }, { tr("Body, colours, blur, corners, shadow, text", "Gövde, renkler, bulanıklık, köşeler, gölge, yazı") }),
    IsCat("buttons", "apps", { tr("Buttons and icons", "Düğmeler ve simgeler") }, { tr("Button style, shape, size; icon shape; bar", "Düğme stili, şekli, boyu; simge şekli; çubuk") }),
    IsCat("motion", "speed", { tr("Motion", "Hareket") }, { tr("Springs, speed, bounce", "Yaylar, hız, sekme") }),
    IsCat("place", "resize", { tr("Size and place", "Boyut ve konum") }, { tr("Over the camera, when it hides", "Kameranın üstüne yerleştir, ne zaman gizlenir") }),
    IsCat("events", "notifications", { tr("Events", "Olaylar") }, { tr("What it shows, colours and times", "Ne gösterir, renk ve süreler") }),
    IsCat("notif", "bell", { tr("Notifications", "Bildirimler") }, { tr("Opening, buttons, reply, app name", "Açılma, düğmeler, yanıt, uygulama adı") }),
    IsCat("apps", "block", { tr("Apps", "Uygulamalar") }, { tr("Hide an app or keep it small", "Bir uygulamayı gizle ya da küçük tut") }),
    IsCat("gestures", "touch", { tr("Gestures", "Hareketler") }, { tr("Tap, swipes, long press", "Dokunma, kaydırmalar, uzun basma") }),
    IsCat("empty", "clock", { tr("Resting pill", "Boş hap") }, { tr("Clock, battery, network beside the camera", "Kamera yanında saat, pil, ağ") }),
    IsCat("music", "music", { tr("Music", "Müzik") }, { tr("Song card, cover, lyrics", "Şarkı kartı, kapak, sözler") }),
    IsCat("light", "light", { tr("Notification light", "Bildirim ışığı") }, { tr("A light around the camera", "Kameranın çevresinde ışık") }),
    IsCat("root", "key", { tr("Root and Shizuku", "Root ve Shizuku") }, { tr("Privacy dots, status bar", "Gizlilik noktaları, durum çubuğu") }),
)

@Composable
private fun HomePage(look: String, open: (String) -> Unit) {
    val ctx = LocalContext.current
    val tick = remember { mutableIntStateOf(0) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) tick.intValue++ }
        owner.lifecycle.addObserver(o)
        onDispose { owner.lifecycle.removeObserver(o) }
    }
    fun save() = IslandPrefs.save(ctx)
    val overlay = tick.intValue >= 0 && Compat.canOverlay(ctx)
    val access = tick.intValue >= 0 && Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners").orEmpty().contains("IslandListenerService")
    val photos = tick.intValue >= 0 && ctx.checkSelfPermission(if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED
    val bt = tick.intValue >= 0 && (Build.VERSION.SDK_INT < 31 || ctx.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == android.content.pm.PackageManager.PERMISSION_GRANTED)
    val askPhotos = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick.intValue++ }
    val askBt = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick.intValue++ }
    fun setOn(v: Boolean) {
        if (v && !Compat.canOverlay(ctx)) { ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return }
        IslandPrefs.on = v; save()
        if (v) IslandService.start(ctx) else IslandService.stop(ctx)
    }

    PreviewCard(look)
    BoCard {
        BoSwitchRow(tr("Island", "Ada"), tr("A pill over the camera that shows what is going on and opens on a tap.", "Kameranın üstünde, olup biteni gösteren ve dokununca açılan bir hap."), IslandPrefs.on && overlay, bold = true) { setOn(it) }
        BoStatus(overlay, tr("Display over other apps is allowed", "Diğer uygulamaların üstünde gösterme izinli"), tr("Needs \"display over other apps\"", "\"Diğer uygulamaların üstünde göster\" izni gerekir"))
        if (!overlay) BoButtons { BoBtn(tr("Allow", "İzin ver")) { setOn(true) } }
        BoStatus(access, tr("Notification access is on", "Bildirim erişimi açık"), tr("Notification access is off: no songs, no notifications", "Bildirim erişimi kapalı: şarkı ve bildirim yok"), Modifier.padding(top = 6.dp))
        if (!access) BoButtons { BoBtn(tr("Open notification access", "Bildirim erişimini aç")) { com.umutk.pulse.ListenerAccess.open(ctx) } }
        if (!photos) {
            BoStatus(false, "", tr("Pictures are off: no screenshot card", "Resim izni kapalı: ekran görüntüsü kartı yok"), Modifier.padding(top = 6.dp))
            BoButtons { BoBtn(tr("Allow pictures", "Resimlere izin ver")) { askPhotos.launch(if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE) } }
        }
        if (!bt) {
            BoStatus(false, "", tr("Bluetooth is off: devices show no name", "Bluetooth izni kapalı: cihazların adı görünmez"), Modifier.padding(top = 6.dp))
            BoButtons { BoBtn(tr("Allow Bluetooth", "Bluetooth'a izin ver")) { askBt.launch(Manifest.permission.BLUETOOTH_CONNECT) } }
        }
        BoButtons { BoBtn(tr("Show a test alert", "Deneme uyarısı göster"), IslandPrefs.on && overlay) { IslandService.demo(ctx) } }
    }
    CATS.forEach { c ->
        val badge = when (c.id) {
            "light" -> if (IslandPrefs.led) "ON" else null
            "root" -> if (IslandPrefs.dots || IslandPrefs.sb) "ON" else null
            else -> null
        }
        BoNavRow(c.icon, c.title(), c.sub(), badge = badge) { open(c.id) }
    }
}

/** Which look's island the page changes, with "copy to all" and "reset". */
@Composable
private fun LookPick(look: String, set: (String) -> Unit) {
    val ctx = LocalContext.current
    val inUse = IslandStyle.currentLook(ctx)
    BoCard {
        IsPick("palette", tr("Look being changed", "Değiştirilen görünüm"), IslandStyle.LOOKS.map { it to IslandStyle.lookName(it) + if (it == inUse) tr(" (in use)", " (kullanımda)") else "" }, look) { set(it) }
        BoButtons {
            BoBtn(tr("Copy to every look", "Tüm görünümlere kopyala")) { IslandStyle.copyToAll(ctx, look) }
            BoBtn(tr("Reset", "Sıfırla")) { IslandStyle.reset(ctx, look) }
        }
    }
}

/** The island drawn live in the chosen look, over a picture-like backdrop (a see-through or blurred island shows what is behind it). */
@Composable
internal fun PreviewCard(look: String, start: String = "music", open: Boolean = false) {
    var sample by rememberSaveable(start) { mutableStateOf(start) }
    var opened by rememberSaveable(start, open) { mutableStateOf(open) }
    var light by rememberSaveable { mutableStateOf(false) }
    val back = if (light) Brush.linearGradient(listOf(Color(0xFFF7E8D0), Color(0xFFBFD7F2), Color(0xFFE9C6E8)))
        else Brush.linearGradient(listOf(Color(0xFF3A1C71), Color(0xFFD76D77), Color(0xFFFFAF7B)))
    BoCard {
        Box(Modifier.fillMaxWidth().height(if (opened) 210.dp else 110.dp).clip(RoundedCornerShape(14.dp)).background(back)) {
            AndroidView(
                factory = { c -> IslandView(c, preview = true) },
                modifier = Modifier.fillMaxSize(),
                update = { v ->
                    // read here so a change on the page redraws the preview
                    IslandStyle.ver.intValue; IslandPrefs.emptyLeft; IslandPrefs.emptyRight; IslandPrefs.emptyText; IslandPrefs.batLook; IslandPrefs.batPct
                    IslandPrefs.dots; IslandPrefs.dotSide; IslandPrefs.dotStack; IslandPrefs.showApp; IslandPrefs.showTime; IslandPrefs.appTime; IslandPrefs.spinArt
                    IslandPrefs.w; IslandPrefs.h; IslandPrefs.evColor.size
                    v.previewLook = look
                    v.dots = if (IslandPrefs.dots) 3 else 0
                    v.net = "wifi"; v.unread = 3
                    v.restyle()
                    v.setItems(samples(sample))
                    if (opened && sample != "empty") v.expand() else v.collapse()
                },
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            listOf("music" to "music", "notif" to "chat", "call" to "call", "charge" to "battery", "empty" to "clock").forEach { (k, ic) ->
                PreviewKey(ic, sample == k) { sample = k }
            }
            PreviewKey("fullscreen", opened) { opened = !opened }
            PreviewKey("light", light) { light = !light }
        }
    }
}

@Composable
private fun PreviewKey(icon: String, on: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(38.dp).clip(CircleShape).background(if (on) T.accent.copy(alpha = .22f) else Color.Transparent).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        PIcon(icon, if (on) T.accent else T.sub, 20.dp)
    }
}

private fun samples(k: String): List<IslandItem> = when (k) {
    "music" -> listOf(IslandItem("music", "music", "Midnight City", "M83", null, 0xFF6750A4.toInt(), .38f, playing = true, prio = 2, app = tr("Music", "Müzik"), pos = 92_000, dur = 243_000))
    "notif" -> listOf(IslandItem("n", "notif", "Ayşe", tr("Are you coming tonight?", "Akşam geliyor musun?"), null, prio = 3, app = tr("Messages", "Mesajlar"),
        acts = listOf(IslandAct(tr("Reply", "Yanıtla")) {}, IslandAct(tr("Mark as read", "Okundu say")) {})))
    "call" -> listOf(IslandItem("c", "call", tr("Mom", "Annem"), tr("Incoming call", "Gelen arama"), null, prio = 4, app = tr("Phone", "Telefon"),
        acts = listOf(IslandAct(tr("Decline", "Reddet")) {}, IslandAct(tr("Answer", "Yanıtla")) {})))
    "charge" -> listOf(IslandItem("charge", "charge", tr("Charging", "Şarj oluyor"), "76%", level = .76f, prio = 3))
    else -> emptyList()
}
