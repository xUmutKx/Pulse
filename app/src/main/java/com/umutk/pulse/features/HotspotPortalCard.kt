package com.umutk.pulse.features

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.PRadio
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Network page: the sign-in page on the phone's own hotspot, its joke, and who is on the hotspot. */
@Composable
fun HotspotPortalCard() {
    val ctx = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val running by HotspotPortal.running.collectAsState()
    val devs by HotspotPortal.devices.collectAsState()
    val hs by HotspotPortal.iface.collectAsState()
    val err by HotspotPortal.error.collectAsState()
    var prank by remember { mutableStateOf(HotspotPortal.prank(ctx)) }
    var title by remember { mutableStateOf(HotspotPortal.title(ctx)) }
    var msg by remember { mutableStateOf(HotspotPortal.message(ctx)) }
    var q by remember { mutableStateOf(HotspotPortal.quizQ(ctx)) }
    var a by remember { mutableStateOf(HotspotPortal.quizA(ctx)) }
    var owner by remember { mutableStateOf(HotspotPortal.owner(ctx)) }
    var shown by remember { mutableStateOf<String?>(null) }
    fun keep() = HotspotPortal.save(ctx, prank, title.trim(), msg.trim(), q.trim(), a.trim(), owner.trim())

    // the list refreshes itself while the card is open (the service also refreshes it while the page runs)
    LaunchedEffect(open, running) {
        while (open && !running) { withContext(Dispatchers.IO) { runCatching { HotspotPortal.refresh(ctx) } }; delay(5000) }
    }

    PCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PIcon("wifi", Look.accent, 20.dp)
            Text(tr("My hotspot", "Hotspot'um"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 8.dp))
            PIcon(if (open) "chevronUp" else "chevronDown", T.sub, 20.dp, Modifier.clickable { open = !open }.padding(4.dp))
        }
        if (!open) return@PCard
        Text(hs?.let { "${it.first} · ${it.second}" } ?: tr("Hotspot is off", "Hotspot kapalı"), color = T.sub, fontSize = 12.sp)

        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Sign-in page for guests", "Misafirler için giriş sayfası"), color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
            PSwitch(running, { on -> keep(); if (on) HotspotPortalService.start(ctx) else HotspotPortalService.stop(ctx) })
        }
        if (err.isNotEmpty() && !running) Text(err, color = T.sub, fontSize = 12.sp)

        Text(tr("Joke on the page", "Sayfadaki şaka"), color = T.text, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp))
        listOf(
            "none" to tr("None, just a Connect button", "Yok, sadece Bağlan düğmesi"),
            "terms" to tr("Silly terms to accept", "Kabul edilecek saçma şartlar"),
            "quiz" to tr("A question; only the right answer gets in", "Bir soru; sadece doğru cevap girer"),
            "runaway" to tr("Connect runs away five times", "Bağlan düğmesi beş kez kaçar"),
            "scan" to tr("A fake device \"scan\"", "Sahte cihaz \"taraması\""),
            "wait" to tr("A fake waiting line", "Sahte bekleme sırası"),
            "upside" to tr("The page upside down", "Sayfa baş aşağı"),
        ).forEach { (k, label) ->
            Row(Modifier.fillMaxWidth().clickable { prank = k; keep() }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                PRadio(prank == k) { prank = k; keep() }
                Text(label, color = T.text, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
            }
        }
        PField(owner, { owner = it; keep() }, tr("Your name on the page", "Sayfadaki adın"), Modifier.fillMaxWidth(), icon = "person")
        PField(title, { title = it; keep() }, tr("Title (Welcome)", "Başlık (Hoş geldin)"), Modifier.fillMaxWidth(), icon = null)
        PField(msg, { msg = it; keep() }, tr("Message (optional)", "Mesaj (isteğe bağlı)"), Modifier.fillMaxWidth(), icon = null)
        if (prank == "quiz") {
            PField(q, { q = it; keep() }, tr("Question", "Soru"), Modifier.fillMaxWidth(), icon = null)
            PField(a, { a = it; keep() }, tr("Answer", "Cevap"), Modifier.fillMaxWidth(), icon = null)
        }

        Text(tr("On the hotspot", "Hotspot'taki cihazlar") + " (${devs.count { it.online }})", color = T.text, fontSize = 14.sp, modifier = Modifier.padding(top = 12.dp))
        if (devs.isEmpty()) Text(tr("Nobody yet (needs root).", "Henüz kimse yok (root gerekir)."), color = T.sub, fontSize = 12.sp)
        devs.forEach { d ->
            val name = listOf(d.guest, d.host, d.model.substringBefore(" ·"), d.vendor).firstOrNull { it.isNotBlank() } ?: d.mac
            Column(Modifier.fillMaxWidth().clickable { shown = if (shown == d.mac) null else d.mac }.padding(vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PIcon("person", if (d.online) Look.accent else T.sub, 18.dp)
                    Text(name, color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(start = 8.dp))
                    Text(d.ip, color = T.sub, fontSize = 12.sp)
                }
                if (shown == d.mac) {
                    val rows = listOf(
                        "MAC" to d.mac + if (d.random) tr(" (random)", " (rastgele)") else "",
                        tr("Maker", "Üretici") to d.vendor,
                        tr("Device name", "Cihaz adı") to d.host,
                        tr("Name typed", "Yazdığı ad") to d.guest,
                        tr("Model", "Model") to d.model,
                        tr("Language", "Dil") to d.lang,
                        tr("Screen", "Ekran") to d.screen,
                        tr("Time zone", "Saat dilimi") to d.tz,
                        tr("Battery", "Pil") to d.battery,
                        tr("First seen", "İlk görülme") to java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT).format(java.util.Date(d.firstSeen)),
                        tr("State", "Durum") to (if (d.online) tr("Online", "Bağlı") else tr("Away", "Uzakta")) + if (running) (if (d.allowed) tr(" · let in", " · içeri alındı") else tr(" · on the page", " · sayfada")) else "",
                    ).filter { it.second.isNotBlank() }
                    rows.forEach { (k, v) ->
                        Row(Modifier.padding(start = 26.dp, top = 2.dp)) {
                            Text(k, color = T.sub, fontSize = 12.sp, modifier = Modifier.weight(0.35f))
                            Text(v, color = T.text, fontSize = 12.sp, modifier = Modifier.weight(0.65f))
                        }
                    }
                    if (d.ua.isNotBlank()) Text(d.ua, color = T.sub, fontSize = 11.sp, modifier = Modifier.padding(start = 26.dp, top = 2.dp))
                    if (running) Row(Modifier.fillMaxWidth().padding(start = 26.dp, top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (d.allowed) PButton(tr("Send back to the page", "Sayfaya geri gönder"), Modifier.weight(1f), danger = true, compact = true) { Thread { HotspotPortal.revoke(d.ip) }.start() }
                        else PButton(tr("Let in", "İçeri al"), Modifier.weight(1f), compact = true) { Thread { HotspotPortal.allow(d.ip, d.mac) }.start() }
                    }
                }
            }
        }
        if (devs.any { it.model.isEmpty() }) Text(tr("Model, language, screen and battery show once a guest opens the page.", "Model, dil, ekran ve pil, misafir sayfayı açınca görünür."), color = T.sub, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
    }
}
