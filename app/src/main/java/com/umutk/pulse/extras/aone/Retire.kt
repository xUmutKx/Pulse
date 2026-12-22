package com.umutk.pulse.extras.aone

import com.umutk.pulse.PCheck
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val RBK = "/data/media/0/A/samsung"

/** Silinebilecek Samsung modülleri: yüklü olan com.samsung.* paketleri. Tema/ikon paketlerine ve Tema Merkezi'ne dokunulmaz. */
fun retireCandidates(ctx: Context): List<Pair<String, String>> {
    val pm = ctx.packageManager
    return samsungApps(ctx).filter { (p, _) ->
        p.startsWith("com.samsung.") && ".theme." !in p && !p.startsWith("com.samsung.themedesigner.") &&
            !p.contains("themedesigner_") && !p.startsWith("com.samsung.android.themecenter") && !p.startsWith("com.samsung.android.themestore") &&
            runCatching { pm.getApplicationInfo(p, 0); true }.getOrDefault(false)
    }
}

/** Tam yedek: APK'lar (bölünmüşler dahil), uygulama verisi, ayar dökümleri, tema/ikon paketleri ve etkin tema anahtarları. */
fun fullBackupScript(pkgs: List<String>): String {
    val list = pkgs.joinToString(" ")
    return Root.global("""
BK=$RBK; mkdir -p ${'$'}BK/apks ${'$'}BK/_system
for p in $list; do
  pm path ${'$'}p >/dev/null 2>&1 || continue
  mkdir -p ${'$'}BK/apks/${'$'}p; rm -f ${'$'}BK/apks/${'$'}p/*.apk
  pm path ${'$'}p | sed 's/^package://' | while read f; do cp -f "${'$'}f" ${'$'}BK/apks/${'$'}p/; done
  mkdir -p ${'$'}BK/${'$'}p
  for d in /data/data/${'$'}p; do for s in shared_prefs databases files no_backup; do [ -d ${'$'}d/${'$'}s ] && cp -rf ${'$'}d/${'$'}s ${'$'}BK/${'$'}p/ 2>/dev/null; done; done
  [ -d /data/user_de/0/${'$'}p/shared_prefs ] && { mkdir -p ${'$'}BK/${'$'}p/_de; cp -rf /data/user_de/0/${'$'}p/shared_prefs ${'$'}BK/${'$'}p/_de/ 2>/dev/null; }
done
mkdir -p ${'$'}BK/apks/_themes
for p in ${'$'}(pm list packages -3 | sed 's/^package://' | grep -E '\.theme\.|themedesigner[._]|^com\.hexnext\.|\.themepark'); do
  mkdir -p ${'$'}BK/apks/_themes/${'$'}p; rm -f ${'$'}BK/apks/_themes/${'$'}p/*.apk
  pm path ${'$'}p | sed 's/^package://' | while read f; do cp -f "${'$'}f" ${'$'}BK/apks/_themes/${'$'}p/; done
done
for ns in system secure global; do settings list ${'$'}ns > ${'$'}BK/_system/${'$'}ns.txt 2>/dev/null; done
: > ${'$'}BK/_system/theme_keys.txt
for k in current_sec_active_themepackage current_sec_appicon_theme_package current_sec_aod_theme_package; do
  v=${'$'}(settings get system ${'$'}k); echo "${'$'}k=${'$'}v" >> ${'$'}BK/_system/theme_keys.txt
done
cp -rf /data/system/theme ${'$'}BK/_system/theme 2>/dev/null
echo "yedek: ${'$'}(ls ${'$'}BK/apks | wc -l) paket · ${'$'}(du -sh ${'$'}BK | cut -f1)"
""".trimIndent())
}

fun disableScript(pkgs: List<String>) = Root.global(pkgs.joinToString("; ") { "pm disable-user --user 0 $it; am force-stop $it" } + "; echo tamam")
fun enableScript(pkgs: List<String>) = Root.global(pkgs.joinToString("; ") { "pm enable $it" } + "; echo tamam")

/**
 * Removes a module only when it is backed up AND the system keeps its own copy, so `pm install-existing` can bring it back. A module that came from the store has no such copy
 * and Pulse installs no APKs: it is switched off instead. -k keeps the data.
 */
fun uninstallScript(pkgs: List<String>) = Root.global(pkgs.joinToString("; ") {
    "if ! ls $RBK/apks/$it/*.apk >/dev/null 2>&1; then echo \"ATLANDI (yedek yok): $it\"; " +
        "elif ! pm list packages -s | grep -qx package:$it; then pm disable-user --user 0 $it >/dev/null 2>&1; echo \"kapatildi: $it\"; " +
        "else pm uninstall -k --user 0 $it >/dev/null 2>&1 && echo \"silindi: $it\" || echo \"silinemedi: $it\"; fi"
})

/** Brings the removed ones back from the system's copy, and writes the settings, the data and the theme keys back. */
val RETIRE_RESTORE get() = Root.global("""
BK=$RBK
for d in ${'$'}BK/apks/*; do p=${'$'}(basename ${'$'}d); [ "${'$'}p" = "_themes" ] && continue
  pm path ${'$'}p >/dev/null 2>&1 && { pm enable ${'$'}p >/dev/null 2>&1; continue; }
  pm install-existing --user 0 ${'$'}p >/dev/null 2>&1; pm enable ${'$'}p >/dev/null 2>&1
  pm path ${'$'}p >/dev/null 2>&1 && echo "geldi: ${'$'}p" || echo "yok: ${'$'}p"
done
while IFS='=' read -r k v; do [ -n "${'$'}v" ] && [ "${'$'}v" != "null" ] && settings put system ${'$'}k "${'$'}v"; done < ${'$'}BK/_system/theme_keys.txt
for d in ${'$'}BK/*; do p=${'$'}(basename ${'$'}d); case ${'$'}p in apks|_system) continue;; esac; [ -d /data/data/${'$'}p ] || continue
  am force-stop ${'$'}p; u=${'$'}(stat -c %u /data/data/${'$'}p); cp -rf ${'$'}d/shared_prefs ${'$'}d/databases ${'$'}d/files ${'$'}d/no_backup /data/data/${'$'}p/ 2>/dev/null; chown -R ${'$'}u:${'$'}u /data/data/${'$'}p; restorecon -R /data/data/${'$'}p
done
echo geri-yuklendi
""".trimIndent())

/** Ekrandaki temalı ikonları A'ya al; böylece Samsung ikon paketi silinse de A hepsini uygular. */
suspend fun captureIcons(ctx: Context): Int = withContext(Dispatchers.IO) {
    val have = IconStore.list(ctx).keys
    var k = 0
    AppCache.load(ctx).forEach { a ->
        if (a.pkg !in have) runCatching { IconStore.saveBitmap(ctx, a.pkg, ctx.packageManager.getApplicationIcon(a.pkg).toBitmap(192, 192), "none"); k++ }
    }
    k
}

/** Samsung'u emekli et: tam yedek → Samsung'dan kapat → sil (hepsi geri alınabilir). */
@Composable
fun RetireCard() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cand = remember { retireCandidates(ctx) }
    var sel by remember { mutableStateOf(cand.map { it.first }.toSet()) }
    var out by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }

    fun run(label: String, cmd: String, after: (suspend () -> Unit)? = null) {
        if (busy) return
        busy = true; out = tl(label) + "…"
        scope.launch {
            val r = Root.exec(cmd)
            after?.invoke()
            out = (if (r.ok) "✓ " else "✗ ") + r.out.takeLast(900).ifBlank { r.err.take(300) }
            busy = false
        }
    }
    val ask = rememberAsk()
    val pk = cand.map { it.first }.filter { it in sel }

    Sec("Samsung'u emekli et") {
        Hint("Sıra: 1) Tam yedek  2) Samsung'dan kapat  3) Sil. Yalnızca yedeği olan ve sistemde kopyası bulunan paket silinir; mağazadan gelenler kapatılır. Tema ve ikon paketlerine dokunulmaz.")
        if (cand.isEmpty()) Hint("Silinebilecek Samsung modülü bulunamadı.")
        cand.forEach { (p, n) ->
            Row(Modifier.fillMaxWidth().clip(boxShape()).clickable { sel = if (p in sel) sel - p else sel + p }.heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                AppIcon(p, 28); Spacer(Modifier.width(10.dp))
                Text(n, Modifier.weight(1f), style = Ty.bodyLarge)
                PCheck(p in sel, { sel = if (it) sel + p else sel - p })
            }
        }
        Spacer(Modifier.height(8.dp))
        NButton("1 · Tam yedek (APK + veri + tema + ayarlar)", Modifier.fillMaxWidth()) {
            if (pk.isNotEmpty()) run("Yedekleniyor", fullBackupScript(pk))
        }
        Spacer(Modifier.height(6.dp))
        NOutlined("2 · Samsung'dan kapat", Modifier.fillMaxWidth()) {
            if (pk.isNotEmpty()) ask("Samsung'dan kapat", pk.joinToString("\n") { p -> "• " + (cand.firstOrNull { it.first == p }?.second ?: p) } + "\n\n" + tl("Bu modüller dondurulur. “Geri aç” ile yeniden açılır.")) { run("Kapatılıyor", disableScript(pk)) }
        }
        Spacer(Modifier.height(6.dp))
        NOutlined(tl("3 · Samsung'ları sil") + " (${pk.size})", Modifier.fillMaxWidth()) { if (pk.isNotEmpty()) askDelete = true }
        Spacer(Modifier.height(6.dp))
        NOutlined("Geri aç / yedekten geri yükle", Modifier.fillMaxWidth()) {
            ask("Geri yükle", "Modüller geri açılır, ayarları yedektekilerle değiştirilir. Devam?") { run("Geri yükleniyor", enableScript(pk) + "; " + RETIRE_RESTORE) }
        }
        if (out.isNotBlank()) { Spacer(Modifier.height(8.dp)); Text(out, style = MonoStyle, color = Cs.onSurfaceVariant) }
    }
    if (askDelete) Confirm(
        "Samsung modülleri silinsin mi?",
        pk.joinToString("\n") { p -> "• " + (cand.firstOrNull { it.first == p }?.second ?: p) } +
            "\n\n" + tl("Önce yedek alınmış olmalı (yoksa atlanır). Ekrandaki ikonlar A'ya alınır; Samsung'un ikon ve tema paketlerine dokunulmaz."),
        onYes = {
            run("Siliniyor", uninstallScript(pk)) {
                captureIcons(ctx); IconStore.refreshLauncher()
            }
        },
        onDismiss = { askDelete = false },
    )
}
