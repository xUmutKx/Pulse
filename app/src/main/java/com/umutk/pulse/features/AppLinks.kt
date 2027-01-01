package com.umutk.pulse.features

import android.content.Context
import android.content.Intent
import android.content.pm.verify.domain.DomainVerificationManager
import android.content.pm.verify.domain.DomainVerificationUserState
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.extras.blackout.Privilege
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The web addresses an app opens: read from Android's domain verification, and switched one by one with root or Shizuku. */
internal object AppLinks {
    /** Bumped after a change, so the App info page counts again. */
    var tick by mutableIntStateOf(0)

    /** [hosts] holds each address with whether the app opens it now; [allowed] is the app's own main switch. */
    class State(val allowed: Boolean, val hosts: List<Pair<String, Boolean>>) {
        val on get() = if (allowed) hosts.count { it.second } else 0
    }

    private val HOST = Regex("[A-Za-z0-9*._-]+")

    fun read(ctx: Context, pkg: String): State = runCatching {
        if (Build.VERSION.SDK_INT < 31) return State(false, emptyList())
        val st = ctx.getSystemService(DomainVerificationManager::class.java)?.getDomainVerificationUserState(pkg) ?: return State(false, emptyList())
        State(st.isLinkHandlingAllowed, st.hostToStateMap.map { (h, v) -> h to (v != DomainVerificationUserState.DOMAIN_STATE_NONE) }.sortedBy { it.first.removePrefix("*.").removePrefix("www.") })
    }.getOrDefault(State(false, emptyList()))

    private fun ready(): Boolean {
        if (Privilege.mode == Privilege.Mode.None) runCatching { Privilege.detect() }
        return Privilege.mode != Privilege.Mode.None
    }

    private val user get() = android.os.Process.myUid() / 100_000

    /** The main switch: may the app open its addresses at all. */
    fun allow(pkg: String, on: Boolean): Boolean {
        if (!ready()) return false
        Privilege.run("pm set-app-links-allowed --user $user --package $pkg $on")
        return true
    }

    /** Turns [hosts] on or off. An address the site itself vouched for is not moved by the user's choice alone, so the shell's own verdict is set too. */
    fun set(pkg: String, hosts: List<String>, on: Boolean): Boolean {
        if (!ready()) return false
        val list = hosts.filter { HOST.matches(it) }.joinToString(" ") { "'$it'" }
        if (list.isEmpty()) return true
        if (on) {
            Privilege.run("pm set-app-links-allowed --user $user --package $pkg true")
            Privilege.run("pm set-app-links --package $pkg STATE_APPROVED $list")
            Privilege.run("pm set-app-links-user-selection --user $user --package $pkg true $list")
        } else {
            Privilege.run("pm set-app-links-user-selection --user $user --package $pkg false $list")
            Privilege.run("pm set-app-links --package $pkg STATE_DENIED $list")
        }
        return true
    }
}

/** "Open by default" in Pulse's own sheet: the main switch and one switch for every address. What is shown is always read back from Android. */
@Composable
internal fun AppLinksSheet(pkg: String, close: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var st by remember { mutableStateOf<AppLinks.State?>(null) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var q by remember { mutableStateOf("") }
    LaunchedEffect(pkg) { st = withContext(Dispatchers.IO) { AppLinks.read(ctx, pkg) } }
    fun act(f: () -> Boolean) {
        if (busy) return
        busy = true; note = ""
        scope.launch {
            val before = st
            val (ok, after) = withContext(Dispatchers.IO) { runCatching(f).getOrDefault(false) to AppLinks.read(ctx, pkg) }
            busy = false; st = after; AppLinks.tick++
            if (!ok) note = tr("Needs root or Shizuku", "Root ya da Shizuku gerekir")
            else if (before != null && before.allowed == after.allowed && before.hosts == after.hosts) note = tr("Android did not take the change", "Android değişikliği kabul etmedi")
        }
    }
    InfoSheet(tr("Open by default", "Varsayılan olarak aç"), close) {
        val s = st
        if (Build.VERSION.SDK_INT < 31) Text(tr("Needs Android 12", "Android 12 gerekir"), color = T.sub, fontSize = 13.sp)
        else if (s != null) {
            @Composable fun row(title: String, sub: String, on: Boolean, bold: Boolean = false, f: (Boolean) -> Unit) {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(enabled = !busy) { f(!on) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(title, color = T.text, fontSize = 15.sp, fontWeight = if (bold) FontWeight.SemiBold else null, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (sub.isNotEmpty()) Text(sub, color = T.sub, fontSize = 12.sp)
                    }
                    PSwitch(on, f, enabled = !busy)
                }
            }
            row(tr("Open links in the app", "Linkleri uygulamada aç"), tr("${s.on} of ${s.hosts.size} on", "${s.hosts.size} linkten ${s.on} açık"), s.allowed, bold = true) { on -> act { AppLinks.allow(pkg, on) } }
            if (s.hosts.size > 1) row(tr("All addresses", "Bütün adresler"), "", s.hosts.all { it.second }) { on -> act { AppLinks.set(pkg, s.hosts.map { it.first }, on) } }
            if (s.hosts.size > 8) Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                PField(q, { q = it }, tr("Search", "Ara"), Modifier.weight(1f))
                if (q.isNotEmpty()) Box(Modifier.padding(start = 6.dp).size(36.dp).clickable { q = "" }, contentAlignment = Alignment.Center) { PIcon("close", T.sub, 18.dp) }
            }
            // a long list scrolls inside the sheet; the switches above and the button below stay in place
            Column(Modifier.fillMaxWidth().heightIn(max = (LocalConfiguration.current.screenHeightDp * .5f).dp).verticalScroll(rememberScrollState())) {
                s.hosts.filter { q.isBlank() || it.first.contains(q.trim(), true) }.forEach { (h, on) -> row(h, "", on && s.allowed) { v -> act { AppLinks.set(pkg, listOf(h), v) } } }
            }
            if (s.hosts.isEmpty()) Text(tr("No links", "Bağlantı yok"), color = T.sub, fontSize = 13.sp)
            if (note.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(note, color = T.sub, fontSize = 12.sp, modifier = Modifier.weight(1f))
                // without root or Shizuku only the phone's own page can change them
                PButton(tr("Phone settings", "Telefon ayarı"), compact = true) {
                    runCatching { ctx.startActivity(Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            }
        }
    }
}
