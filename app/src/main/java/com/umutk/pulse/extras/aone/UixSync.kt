package com.umutk.pulse.extras.aone

import androidx.compose.material3.Text
import com.umutk.pulse.PButton
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** What is on in the OneUIX module and not on here. Nothing is switched on by itself: the banner offers to take it over. */
object UixSync {
    var found by mutableStateOf<List<UixItem>>(emptyList())
    var rev by mutableIntStateOf(0)

    suspend fun run(ctx: Context) {
        val items = readOneUix()?.let { runCatching { parseOneUix(it) }.getOrNull() }.orEmpty().filter { it.key != null }
        val prefs = ctx.hookPrefs()
        found = items.filter { !prefs.contains(it.key) }
    }
}

/** 0: gerek yok · 1: One UI yenile · 2: telefonu yeniden başlat */
object Restart {
    var level by mutableIntStateOf(0)
    fun need(key: String) {
        val system = HOOK_GROUPS.first().second.any { it.key == key }
        level = maxOf(level, if (system) 2 else 1)
    }
}

/** Ekranın altında: OneUIX devri ve yeniden başlatma uyarısı. */
@Composable
fun StatusBanners(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val su = rememberSu()
    var askReboot by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }
    val sig = UixSync.found.mapNotNull { it.key }.sorted().joinToString(",")
    var hidden by remember { mutableStateOf(Rules.str(ctx, "uix_hidden")) }
    Column(modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (sig.isNotEmpty() && sig != hidden) Banner("Sync",
            msg.ifEmpty { tl("OneUIX'te açık ayarlar var: buraya aktarılıp orada kapatılabilir.") + " (${UixSync.found.size})" },
            "Aktar", { hidden = sig; Rules.setStr(ctx, "uix_hidden", sig) }) {
            scope.launch {
                if (!HookState.active()) msg = tl("Önce LSPosed'da Pulse modülünü aç ve telefonu yeniden başlat.")
                else {
                    val items = UixSync.found
                    applyOneUix(ctx.hookPrefs(), items); UixSync.rev++
                    if (turnOffInOneUix(items.mapNotNull { it.key }.toSet()) > 0) { UixSync.found = emptyList(); Restart.level = 2 }
                    else msg = tl("OneUIX ayarı yazılamadı.")
                }
            }
        }
        if (Restart.level > 0) {
            val full = Restart.level == 2
            Banner("RestartAlt",
                tl(if (full) "Değişiklik için telefonu yeniden başlat." else "Değişiklik için One UI'ı yenile."),
                if (full) "Yeniden başlat" else "One UI yenile", { Restart.level = 0 }) {
                if (full) askReboot = true else { su(REFRESH_ONEUI); Restart.level = 0 }
            }
        }
    }
    if (askReboot) Confirm("Yeniden başlat", "Telefon şimdi yeniden başlatılacak. Devam?", onYes = { su("svc power reboot || reboot") }, onDismiss = { askReboot = false })
}

@Composable
private fun Banner(icon: String, text: String, action: String, onClose: () -> Unit, onAction: () -> Unit) {
    val cs = Cs
    Column(Modifier.fillMaxWidth().clip(boxShape(20.dp)).background(cs.surfaceContainerHigh).border(1.dp, Hot, boxShape(20.dp)).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, 34, OnHot, Hot)
            Spacer(Modifier.width(10.dp))
            Text(text, style = Ty.bodySmall, modifier = Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            PButton(tl("SONRA")) { onClose() }
            PButton(tl(action)) { onAction() }
        }
    }
}
