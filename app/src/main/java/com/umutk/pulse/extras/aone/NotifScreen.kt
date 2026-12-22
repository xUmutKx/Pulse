package com.umutk.pulse.extras.aone

import androidx.compose.material3.Text
import com.umutk.pulse.PSwitch
import com.umutk.pulse.PProgress
import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Liste verileri bellekte tutulur: geri dönünce anında ve aynı yerde açılır. */
object AppCache {
    @Volatile var launchable: List<AppRow>? = null
    suspend fun load(ctx: android.content.Context): List<AppRow> = launchable ?: withContext(Dispatchers.IO) {
        val pm = ctx.packageManager
        val launch = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0).map { it.activityInfo.packageName }.toSet()
        pm.getInstalledApplications(0).filter { it.packageName in launch && it.packageName != ctx.packageName }.map {
            AppRow(it.loadLabel(pm).toString(), it.packageName, (it.flags and ApplicationInfo.FLAG_SYSTEM) != 0, it.enabled)
        }.sortedBy { it.label.lowercase() }.also { launchable = it }
    }
}

/** Uygulama başına bildirim gruplama (LSPosed). Varsayılan: hiçbiri ayrılmaz. */
@Composable
fun NotifGroupScreen() {
    val ctx = LocalContext.current
    val su = rememberSu()
    val prefs = remember { ctx.hookPrefs() }
    var apps by remember { mutableStateOf(AppCache.launchable) }
    var q by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf((prefs.getString("ungroup_pkgs", "") ?: "").split(',').filter { it.isNotBlank() }.toSet()) }
    var all by remember { mutableStateOf(prefs.getBoolean("sui_no_grouping", false)) }
    var onlyPicked by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { apps = AppCache.load(ctx) }
    val uixOff = rememberUixOff()
    fun save(s: Set<String>) { picked = s; prefs.edit().putString("ungroup_pkgs", s.joinToString(",")).apply(); if (s.isNotEmpty()) uixOff("sui_no_grouping"); Restart.need("sui_no_grouping") }
    // seçililer ekran açıldığında üstte; dokundukça satır yerinden oynamasın
    val sorted = remember(apps) { apps.orEmpty().sortedByDescending { it.pkg in picked } }
    val list = sorted.filter { (!onlyPicked || it.pkg in picked) && (q.isBlank() || it.label.contains(q, true) || it.pkg.contains(q, true)) }

    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptList("notif"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp)) {
        item {
            NCard {
                Hint(tl("Varsayılan: bildirimler gruplu kalır. Aşağıdan açtığın uygulamaların bildirimleri tek tek gösterilir. LSPosed gerekir."))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { PhonePreview(P.NOTIF, all || picked.isNotEmpty(), "Hepsinde ayır") }
                Spacer(Modifier.height(8.dp))
                SwitchRow("Hepsinde ayır", tl("Açarsan seçime bakılmaz"), all, "ViewAgenda") {
                    all = it; prefs.edit().putBoolean("sui_no_grouping", it).apply()
                }
                NButton("Uygula (One UI yenile)", Modifier.fillMaxWidth()) { su(REFRESH_ONEUI) }
                Hint(tl("İlk seçimden sonra bir kez yenile. Sonraki değişiklikler yeni bildirimlerde kendiliğinden geçerli olur."))
            }
            AField(q, { q = it }, Modifier.fillMaxWidth().padding(top = 10.dp), hint = tl("Uygulama ara…"), singleLine = true, search = true, mono = true)
            SwitchRow("Seçilenler", "${picked.size}", onlyPicked, "FactCheck") { onlyPicked = it }
            if (picked.isNotEmpty()) NOutlined("Seçimi temizle", Modifier.padding(vertical = 6.dp)) { save(emptySet()) }
            if (apps == null) PProgress(null)
        }
        items(list, key = { it.pkg }) { a ->
            val on = all || a.pkg in picked
            Row(
                Modifier.animateItem().fillMaxWidth().padding(vertical = 3.dp).clip(boxShape(16.dp))
                    .background(Cs.surfaceContainer)
                    .clickable(enabled = !all) { save(if (a.pkg in picked) picked - a.pkg else picked + a.pkg) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIcon(a.pkg)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(a.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(tl(if (on) "Ayrı ayrı" else "Gruplu"), fontSize = 11.sp, color = if (on) HotText else Cs.onSurfaceVariant)
                }
                PSwitch(on, { save(if (it) picked + a.pkg else picked - a.pkg) }, enabled = !all)
            }
        }
    }
}
