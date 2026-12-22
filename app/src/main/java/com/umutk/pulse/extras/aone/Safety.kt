package com.umutk.pulse.extras.aone

import androidx.compose.material3.Text
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

// ───────────────────────── GÜVENLİ DEĞİŞİKLİK ─────────────────────────

data class Pending(val revert: String, val flag: String)

/**
 * Ekranı kullanılmaz yapabilecek değişiklikler: root tarafında da bir zamanlayıcı kurulur,
 * 15 sn içinde “Koru” denmezse uygulama ölse bile geri alınır.
 */
object Guard {
    var pending by mutableStateOf<Pending?>(null)

    suspend fun risky(apply: String, revert: String) {
        val flag = "/data/local/tmp/aone_keep_${System.currentTimeMillis()}"
        pending?.let { Root.exec("touch ${it.flag}") }
        Root.exec("rm -f $flag; $apply; (sleep 17; [ -f $flag ] || { $revert; }; rm -f $flag) </dev/null >/dev/null 2>&1 &")
        pending = Pending(revert, flag)
    }
}

@Composable
fun rememberRisky(): (String, String) -> Unit {
    val scope = rememberCoroutineScope()
    return remember { { a: String, r: String -> scope.launch { Guard.risky(a, r) }; Unit } }
}

@Composable
fun GuardDialog() {
    val p = Guard.pending ?: return
    val scope = rememberCoroutineScope()
    var left by remember(p) { mutableIntStateOf(15) }
    fun finish(revert: Boolean) {
        Guard.pending = null
        scope.launch { Root.exec(if (revert) "${p.revert}; touch ${p.flag}" else "touch ${p.flag}") }
    }
    LaunchedEffect(p) { while (left > 0) { delay(1000); left-- }; finish(true) }
    WinAlert(
        onDismissRequest = {},
        title = { Text(tl("Kalsın mı?")) },
        text = { Text(tl("Dokunmazsan otomatik geri alınacak:") + " $left") },
        confirmButton = { PButton(tl("KORU")) { finish(false) } },
        dismissButton = { PButton(tl("GERİ AL")) { finish(true) } },
    )
}

/** Gezinme/durum çubuğu, çözünürlük, DPI, gizli ikonlar ve karartmayı varsayılana döndürür. */
val PANIC_CMD = "settings delete global policy_control; wm size reset; wm density reset; " +
    "settings delete secure icon_blacklist; settings put secure reduce_bright_colors_activated 0; " +
    "j=\$(settings get secure multistar_setting_json_repository); if [ \"\$j\" != null ] && [ -n \"\$j\" ]; then " +
    "settings put secure multistar_setting_json_repository \"\$(echo \"\$j\" | sed -E 's/\"(autoHideStatusBar|autoHideNavigationBar|forceImmersiveMode)\":true/\"\\1\":false/g')\"; fi; " +
    "for o in \$(cmd overlay list | grep -o 'com.android.shell:AHex_[A-Za-z0-9_]*'); do cmd overlay disable --user current \$o; done; " +
    "for o in \$(cmd overlay list | grep -o 'com.android.shell:AMy_[A-Za-z0-9_]*'); do cmd overlay disable --user current \$o; done; true"

/** One UI'ın arayüz parçalarını (panel, launcher, ayarlar) yeniden başlatır. */
const val REFRESH_ONEUI = "am force-stop com.sec.android.app.launcher; am force-stop com.google.android.apps.nexuslauncher; " +
    "am force-stop com.android.settings; pkill -f com.android.systemui; true"

// ───────────────────────── KALDIĞIN YER ─────────────────────────

/** Kaydırma yerleri yalnızca bu açılış boyunca tutulur; uygulama kapatılıp açılınca ya da güncellenince en baştan başlar. */
object Kept { val pos = HashMap<String, String>() }

@Composable
fun rememberKeptScroll(key: String): ScrollState {
    val s = rememberScrollState()
    LaunchedEffect(key) {
        val y = (Kept.pos[key] ?: "0").toInt()
        if (y > 0 && s.value == 0) {
            withTimeoutOrNull(3000) { snapshotFlow { s.maxValue }.first { it != Int.MAX_VALUE && it >= y } }
            s.scrollTo(y)
        }
        snapshotFlow { s.value }.collect { Kept.pos[key] = "$it" }
    }
    return s
}

private fun parsePos(s: String) = s.split(',').let { (it.getOrNull(0)?.toIntOrNull() ?: 0) to (it.getOrNull(1)?.toIntOrNull() ?: 0) }

@Composable
fun rememberKeptList(key: String): LazyListState {
    val s = rememberLazyListState()
    LaunchedEffect(key) {
        val (i, o) = parsePos((Kept.pos[key] ?: "0,0"))
        if ((i > 0 || o > 0) && s.firstVisibleItemIndex == 0 && s.firstVisibleItemScrollOffset == 0) {
            withTimeoutOrNull(8000) { snapshotFlow { s.layoutInfo.totalItemsCount }.first { it > i } }
            s.scrollToItem(i, o)
        }
        snapshotFlow { s.firstVisibleItemIndex to s.firstVisibleItemScrollOffset }.collect { Kept.pos[key] = "${it.first},${it.second}" }
    }
    return s
}

@Composable
fun rememberKeptGrid(key: String): LazyGridState {
    val s = rememberLazyGridState()
    LaunchedEffect(key) {
        val (i, o) = parsePos((Kept.pos[key] ?: "0,0"))
        if ((i > 0 || o > 0) && s.firstVisibleItemIndex == 0 && s.firstVisibleItemScrollOffset == 0) {
            withTimeoutOrNull(3000) { snapshotFlow { s.layoutInfo.totalItemsCount }.first { it > i } }
            s.scrollToItem(i, o)
        }
        snapshotFlow { s.firstVisibleItemIndex to s.firstVisibleItemScrollOffset }.collect { Kept.pos[key] = "${it.first},${it.second}" }
    }
    return s
}
