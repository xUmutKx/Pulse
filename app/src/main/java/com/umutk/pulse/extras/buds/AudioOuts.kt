package com.umutk.pulse.extras.buds

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.exoplayer.ExoPlayer
import com.umutk.pulse.Look
import com.umutk.pulse.T
import com.umutk.pulse.tr
import java.lang.ref.WeakReference

/**
 * Several headphones at once (for example Galaxy Buds and AirPods): every sound source of Pulse (Music, Video, YTX) can go to a headphone of its own,
 * or all of them play the same sound on every headphone ("Same on all", the phone's dual audio). The players register here; a choice or a headphone
 * that connects re-routes them at once.
 */
object AudioOuts {
    val SOURCES = listOf("music", "video", "ytx")
    private const val FILE = "audio_outs"
    private val players = HashMap<String, MutableList<WeakReference<ExoPlayer>>>()
    private var watching = false
    /** Bumped when the list of headphones changes, so the page redraws. */
    var gen by mutableIntStateOf(0)

    fun label(s: String) = when (s) { "music" -> tr("Music", "Müzik"); "video" -> tr("Video", "Video"); else -> "YTX" }

    /** The outputs a sound can go to: headphones (Bluetooth classic and LE, wired, USB) and the phone's speaker. */
    fun outputs(c: Context): List<AudioDeviceInfo> {
        val am = c.getSystemService(AudioManager::class.java) ?: return emptyList()
        val ok = mutableSetOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)
        if (android.os.Build.VERSION.SDK_INT >= 31) { ok += AudioDeviceInfo.TYPE_BLE_HEADSET; ok += AudioDeviceInfo.TYPE_BLE_SPEAKER }
        return am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).filter { it.type in ok }.distinctBy { key(it) }
    }

    fun key(d: AudioDeviceInfo) = "${d.type}:${d.productName}"
    fun name(c: Context, d: AudioDeviceInfo) = if (d.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER) tr("Phone speaker", "Telefon hoparlörü") else d.productName?.toString()?.ifBlank { null } ?: tr("Headphones", "Kulaklık")

    private fun prefs(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    /** "split": each source to its own output; "same": every headphone plays the same sound. */
    fun mode(c: Context): String = prefs(c).getString("mode", "split") ?: "split"
    fun setMode(c: Context, m: String) { prefs(c).edit().putString("mode", m).apply(); reapply(c) }
    fun chosen(c: Context, src: String): String = prefs(c).getString("to_$src", "") ?: ""
    fun choose(c: Context, src: String, k: String) { prefs(c).edit().putString("to_$src", k).apply(); reapply(c, src) }

    /** A player of [src] starts: it follows the choice now and whenever it or the headphones change. */
    fun bind(c: Context, src: String, p: ExoPlayer) {
        val app = c.applicationContext
        synchronized(players) { players.getOrPut(src) { mutableListOf() }.apply { removeAll { it.get() == null || it.get() === p }; add(WeakReference(p)) } }
        watch(app); route(app, src, p)
    }

    private fun route(c: Context, src: String, p: ExoPlayer) {
        val k = if (mode(c) == "same") "" else chosen(c, src)
        val dev = if (k.isEmpty()) null else outputs(c).firstOrNull { key(it) == k }
        runCatching { p.setPreferredAudioDevice(dev) }
    }

    fun reapply(c: Context, only: String? = null) {
        val list = synchronized(players) { players.filterKeys { only == null || it == only }.flatMap { (s, l) -> l.mapNotNull { r -> r.get()?.let { s to it } } } }
        val main = android.os.Handler(android.os.Looper.getMainLooper())
        list.forEach { (s, p) -> main.post { route(c, s, p) } }
    }

    fun ensureWatch(c: Context) = watch(c.applicationContext)

    private fun watch(c: Context) {
        if (watching) return
        watching = true
        c.getSystemService(AudioManager::class.java)?.registerAudioDeviceCallback(object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) { gen++; reapply(c) }
            override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) { gen++; reapply(c) }
        }, android.os.Handler(android.os.Looper.getMainLooper()))
    }

    /** The system's own output panel, where the phone plays one sound on two headphones (Samsung's dual audio). */
    fun openSystemPanel(c: Context) {
        val tries = listOf(
            android.content.Intent("com.android.settings.panel.action.MEDIA_OUTPUT").putExtra("com.android.settings.panel.extra.PACKAGE_NAME", c.packageName),
            android.content.Intent("android.settings.panel.action.MEDIA_OUTPUT"),
            android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS),
        )
        for (i in tries) if (runCatching { c.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
    }
}

/** The page: Same on all / one per source, then for each source the outputs to pick from. */
@Composable
fun AudioOutsPage() {
    val ctx = LocalContext.current
    remember { AudioOuts.ensureWatch(ctx); 0 }
    val g = AudioOuts.gen
    val outs = remember(g) { AudioOuts.outputs(ctx) }
    var mode by remember { mutableStateOf(AudioOuts.mode(ctx)) }
    var tick by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        @Composable fun pill(on: Boolean, ic: String, label: String, onClick: () -> Unit) {
            Row(Modifier.clip(RoundedCornerShape(50)).background(if (on) Look.accent.copy(alpha = .22f) else T.panel).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                com.umutk.pulse.extras.gamehub.FluentIcon(ic, if (on) Look.accent else T.text, 18.dp); Spacer(Modifier.width(8.dp))
                Text(label, color = if (on) Look.accent else T.text, fontSize = 14.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pill(mode == "split", "compare", tr("One per source", "Kaynağa göre")) { mode = "split"; AudioOuts.setMode(ctx, "split") }
            pill(mode == "same", "volume", tr("Same on all", "Hepsinde aynı")) { mode = "same"; AudioOuts.setMode(ctx, "same"); AudioOuts.openSystemPanel(ctx) }
        }
        Text(tr("${outs.size} outputs", "${outs.size} çıkış"), color = T.sub, fontSize = 12.sp)
        if (mode == "split") AudioOuts.SOURCES.forEach { src ->
            val cur = remember(tick, src) { AudioOuts.chosen(ctx, src) }
            Text(AudioOuts.label(src), color = Look.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
            @Composable fun row(k: String, title: String, ic: String) {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { AudioOuts.choose(ctx, src, k); tick++ }.padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    com.umutk.pulse.extras.gamehub.FluentIcon(ic, T.text, 20.dp); Spacer(Modifier.width(12.dp))
                    Text(title, color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    com.umutk.pulse.PRadio(cur == k) { AudioOuts.choose(ctx, src, k); tick++ }
                }
            }
            row("", tr("Automatic", "Otomatik"), "refresh")
            outs.forEach { d -> row(AudioOuts.key(d), AudioOuts.name(ctx, d), if (d.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER) "phone" else "music") }
        }
        Box(Modifier.size(12.dp))
    }
}
