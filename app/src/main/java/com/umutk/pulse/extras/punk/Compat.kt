// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** What the phone has, read once: memory, the graphics it speaks, the Android version and whether it runs 64-bit code. */
object Device {
    class Info(val ramGb: Int, val gles: Int, val vulkan: Boolean, val vulkan11: Boolean, val sdk: Int, val arm64: Boolean, val cores: Int)
    @Volatile private var cached: Info? = null
    fun of(c: Context): Info = cached ?: run {
        val am = c.getSystemService(ActivityManager::class.java)
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        // totalMem is a bit under the sold size (the kernel keeps some), so round up
        val gb = Math.ceil(mi.totalMem / 1_000_000_000.0).toInt()
        val pm = c.packageManager
        val vk = pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL)
        val vk11 = Build.VERSION.SDK_INT >= 26 && pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION, 0x401000)
        Info(gb, am.deviceConfigurationInfo.reqGlEsVersion, vk, vk11, Build.VERSION.SDK_INT, Build.SUPPORTED_64_BIT_ABIS.isNotEmpty(), Runtime.getRuntime().availableProcessors())
            .also { cached = it }
    }
}

/** How well a game should run here: a verdict, its colour and the reason in a line. */
class Fit(val verdict: String, val color: Color, val why: String)

fun AppItem.looksLikeGame() = categories.any { it.contains("game", true) || it.contains("oyun", true) } || tags.any { it.contains("game", true) }

fun fitOf(d: Device.Info, a: AppItem): Fit {
    val big = a.apkSize >= 1_500_000_000L
    val mid = a.apkSize >= 300_000_000L
    val gles32 = d.gles >= 0x30002
    // what a game of this size asks for, roughly: heavy 3D wants 8 GB and Vulkan 1.1, light games run on 3 GB
    val (good, ok) = when { big -> 8 to 6; mid -> 6 to 4; else -> 4 to 3 }
    val missing = buildList {
        if (!d.arm64) add(t("telefon 32 bit çalışıyor, yeni oyunların çoğu 64 bit ister", "the phone runs 32-bit, most new games need 64-bit"))
        if ((big || mid) && !d.vulkan) add(t("Vulkan yok", "no Vulkan"))
        if (big && !gles32) add(t("OpenGL ES 3.2 yok", "no OpenGL ES 3.2"))
    }
    return when {
        !d.arm64 && (big || mid) -> Fit(t("Zorlanabilir", "May struggle"), Color(0xFFE5534B), missing.joinToString(", "))
        d.ramGb >= good && missing.isEmpty() && (!big || d.vulkan11) -> Fit(t("Rahat çalışır", "Runs well"), Color(0xFF8CC63F),
            t("${d.ramGb} GB RAM bu boyuttaki bir oyuna yeter", "${d.ramGb} GB of RAM is enough for a game this size"))
        d.ramGb >= ok -> Fit(t("Çalışır, ayarları düşür", "Runs, lower the settings"), Color(0xFFE8A33D),
            (listOf(t("${d.ramGb} GB RAM, bu boyutta ${good} GB daha rahat", "${d.ramGb} GB of RAM, $good GB is smoother at this size")) + missing).joinToString(", "))
        else -> Fit(t("Zorlanabilir", "May struggle"), Color(0xFFE5534B),
            (listOf(t("${d.ramGb} GB RAM, en az ${ok} GB önerilir", "${d.ramGb} GB of RAM, at least $ok GB is advised")) + missing).joinToString(", "))
    }
}

/** On a game's page: will it run on this phone? An estimate from the phone's memory, graphics, Android version and 64-bit support, weighed against the game's size. */
@Composable
fun RunsHere(s: Store, a: AppItem, modifier: Modifier = Modifier) {
    if (!a.looksLikeGame() || s.isInstalled(a)) return
    val ctx = LocalContext.current
    val d = remember { Device.of(ctx) }
    val f = remember(a.pkg, a.apkSize) { fitOf(d, a) }
    val steam = s.design.steam
    val box = if (steam) Steam.box else MaterialTheme.colorScheme.surfaceContainerHigh
    val text = if (steam) Steam.text else MaterialTheme.colorScheme.onSurface
    val dim = if (steam) Steam.dim else MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(if (steam) Steam.corner.dp else 12.dp)).background(box).padding(14.dp)) {
        Text(t("Bu telefonda çalışır mı", "Will it run on this phone"), color = dim, fontSize = 12.sp)
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(f.color, CircleShape))
            Text(f.verdict, Modifier.padding(start = 8.dp), color = text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        if (f.why.isNotBlank()) Text(f.why, Modifier.padding(top = 2.dp), color = text, fontSize = 13.sp)
        val gl = "OpenGL ES ${d.gles shr 16}.${d.gles and 0xFFFF}"
        Text(listOfNotNull("${d.ramGb} GB RAM", "${d.cores} " + t("çekirdek", "cores"), if (d.vulkan) "Vulkan" else null, gl, "Android ${androidName(d.sdk)}", if (d.arm64) "64 bit" else "32 bit").joinToString(" · "),
            Modifier.padding(top = 6.dp), color = dim, fontSize = 12.sp)
        Text(t("Tahmindir: oyunun kendi istekleri bilinmiyor, boyutuna göre bakılır.", "An estimate: the game's own needs aren't known, its size is used."), Modifier.padding(top = 2.dp), color = dim, fontSize = 11.sp)
    }
}

private fun androidName(sdk: Int) = when (sdk) {
    36 -> "16"; 35 -> "15"; 34 -> "14"; 33 -> "13"; 32 -> "12L"; 31 -> "12"; 30 -> "11"; 29 -> "10"; 28 -> "9"; 27 -> "8.1"; 26 -> "8"
    else -> if (sdk > 36) "${sdk - 20}" else "API $sdk"
}
