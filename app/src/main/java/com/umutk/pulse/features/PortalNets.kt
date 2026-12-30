package com.umutk.pulse.features

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PField
import com.umutk.pulse.T
import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONObject

/**
 * A Wi-Fi sign-in account for each network (by its name, the SSID): the dorm, the school, the hotel and the café each keep their own account, portal address
 * and log-out address. A network without its own account uses the default one (the one on the card, which only goes into a portal it has worked on).
 * The names come from the networks the phone has saved (through Shizuku or root), the ones it sees around it, the ones that showed a sign-in page before,
 * and the one it is joined to now.
 */
object PortalNets {
    class Acct(val ssid: String, val user: String, val pass: String, val url: String, val logout: String, val hosts: Set<String>, val auto: Boolean) {
        fun json(): JSONObject = JSONObject().put("u", user).put("p", pass).put("url", url).put("out", logout).put("hosts", JSONArray(hosts.toList())).put("auto", auto)
    }

    private fun sp(c: Context) = c.getSharedPreferences("portal_nets", Context.MODE_PRIVATE)

    private fun load(c: Context): JSONObject = runCatching { JSONObject(sp(c).getString("list", "{}") ?: "{}") }.getOrElse { JSONObject() }
    private fun store(c: Context, o: JSONObject) = sp(c).edit().putString("list", o.toString()).apply()

    private fun read(ssid: String, o: JSONObject?): Acct? {
        o ?: return null
        val h = o.optJSONArray("hosts"); val hosts = HashSet<String>(); if (h != null) for (i in 0 until h.length()) hosts += h.optString(i)
        return Acct(ssid, o.optString("u"), o.optString("p"), o.optString("url"), o.optString("out"), hosts, o.optBoolean("auto", true))
    }

    /** Every network with its own account, by name. */
    fun all(c: Context): List<Acct> { val o = load(c); return o.keys().asSequence().mapNotNull { read(it, o.optJSONObject(it)) }.sortedBy { it.ssid.lowercase() }.toList() }
    /** The account of [ssid], or null when it has none (then the default one is used). */
    fun get(c: Context, ssid: String?): Acct? { if (ssid.isNullOrEmpty()) return null; return read(ssid, load(c).optJSONObject(ssid)) }
    fun put(c: Context, a: Acct) { val o = load(c); o.put(a.ssid, a.json()); store(c, o) }
    fun remove(c: Context, ssid: String) { val o = load(c); o.remove(ssid); store(c, o) }
    fun save(c: Context, ssid: String, user: String, pass: String, url: String, logout: String, auto: Boolean = get(c, ssid)?.auto ?: true) {
        val old = get(c, ssid)
        // another portal address: the portals learned for the old one are forgotten
        val hosts = if (old != null && old.url == url) old.hosts else emptySet()
        put(c, Acct(ssid, user, pass, url, logout, hosts, auto))
    }
    fun learn(c: Context, ssid: String, host: String) { val a = get(c, ssid) ?: return; if (host.isNotEmpty() && host !in a.hosts) put(c, Acct(a.ssid, a.user, a.pass, a.url, a.logout, a.hosts + host, a.auto)) }

    /** The networks that showed a sign-in page before (they are offered first when an account is added). */
    fun seen(c: Context): Set<String> = sp(c).getStringSet("seen", null).orEmpty()
    fun markSeen(c: Context, ssid: String?) { if (ssid.isNullOrEmpty() || ssid in seen(c)) return; sp(c).edit().putStringSet("seen", seen(c) + ssid).apply() }

    fun locOk(c: Context) = ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** A name as Android gives it, without its quotes; null for the hidden "<unknown ssid>" Android gives without the location permission. */
    fun clean(s: String?): String? {
        val t = s?.trim()?.removeSurrounding("\"") ?: return null
        return t.takeIf { it.isNotEmpty() && it != "<unknown ssid>" && it != "0x" }
    }

    /** The name of the Wi-Fi network [net] (or the one joined now). [nc] when the caller has it already (a callback with the location flag carries the name). Not on the main thread: it may ask the shell. */
    fun ssidOf(c: Context, net: Network?, nc: NetworkCapabilities? = null): String? {
        val cm = c.getSystemService(ConnectivityManager::class.java)
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            clean((nc?.transportInfo as? WifiInfo)?.ssid)?.let { return it }
            clean((runCatching { net?.let { cm?.getNetworkCapabilities(it) } }.getOrNull()?.transportInfo as? WifiInfo)?.ssid)?.let { return it }
        }
        val wm = c.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        @Suppress("DEPRECATION") val old = runCatching { wm?.connectionInfo?.ssid }.getOrNull()
        clean(old)?.let { return it }
        // without the location permission: the shell (Shizuku or root) reads it
        return shellSsid()
    }

    private fun shellSsid(): String? = runCatching {
        if (com.umutk.pulse.Shell.root != true && !shellOk()) return null
        val out = com.umutk.pulse.Shell.run("cmd wifi status 2>/dev/null")
        Regex("connected to \"([^\"]+)\"").find(out)?.groupValues?.get(1)
            ?: Regex("SSID: \"([^\"]+)\"").find(out)?.groupValues?.get(1)
    }.getOrNull()?.let { clean(it) }

    private fun shellOk(): Boolean = runCatching { com.umutk.pulse.Shell.run("id").contains("uid=2000") }.getOrDefault(false)

    /** The networks saved on the phone: needs Shizuku or root on Android 10 and later (an app is shown none of them). */
    fun saved(c: Context): List<String> {
        val names = LinkedHashSet<String>()
        runCatching {
            val out = com.umutk.pulse.Shell.run("cmd wifi list-networks 2>/dev/null")
            for (line in out.lines()) {
                val m = Regex("^\\s*(\\d+)\\s+(.*\\S)\\s+(\\S+)\\s*$").find(line) ?: continue
                clean(m.groupValues[2])?.let { names += it }
            }
        }
        if (names.isEmpty()) runCatching {
            val wm = c.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION", "MissingPermission") val list = wm.configuredNetworks
            list?.forEach { n -> @Suppress("DEPRECATION") val id = n.SSID; clean(id)?.let { names += it } }
        }
        return names.toList()
    }

    /** The networks around (the last scan), the open ones first: a sign-in page is nearly always on an open network. Needs the location permission. */
    fun nearby(c: Context): List<String> = runCatching {
        @Suppress("MissingPermission")
        val r = (c.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager).scanResults.orEmpty()
        r.sortedWith(compareBy<android.net.wifi.ScanResult> { open(it).not() }.thenByDescending { it.level })
            .mapNotNull { r1 -> @Suppress("DEPRECATION") val id = r1.SSID; clean(id) }.distinct()
    }.getOrDefault(emptyList())

    private fun open(s: android.net.wifi.ScanResult) = !Regex("WPA|WEP|SAE|PSK|EAP").containsMatchIn(s.capabilities.orEmpty())

    /** Every name to offer, each with where it came from. */
    fun choices(c: Context): List<Pair<String, String>> {
        val out = LinkedHashMap<String, String>()
        ssidOf(c, PortalLogin.wifi(c))?.let { out[it] = tr("joined now", "şu an bağlı") }
        seen(c).sorted().forEach { out.putIfAbsent(it, tr("had a sign-in page", "giriş sayfası çıkmıştı")) }
        saved(c).forEach { out.putIfAbsent(it, tr("saved", "kayıtlı")) }
        nearby(c).forEach { out.putIfAbsent(it, tr("nearby", "yakında")) }
        all(c).forEach { out.remove(it.ssid) }
        return out.entries.map { it.key to it.value }
    }
}

/** The networks part of the Wi-Fi sign-in card: one row for each network with its own account, and Add network. */
@Composable
internal fun PortalNetsPart(onChange: () -> Unit = {}) {
    val ctx = LocalContext.current
    val list = remember { mutableStateListOf<PortalNets.Acct>().apply { addAll(PortalNets.all(ctx)) } }
    var edit by remember { mutableStateOf<String?>(null) }
    var picking by remember { mutableStateOf(false) }
    var locOk by remember { mutableStateOf(PortalNets.locOk(ctx)) }
    var current by remember { mutableStateOf<String?>(null) }
    val askLoc = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r -> locOk = r[Manifest.permission.ACCESS_FINE_LOCATION] == true || PortalNets.locOk(ctx) }
    LaunchedEffect(locOk) { current = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { PortalNets.ssidOf(ctx, PortalLogin.wifi(ctx)) } }
    fun reload() { list.clear(); list.addAll(PortalNets.all(ctx)); onChange() }

    Text(tr("Networks", "Ağlar"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
    current?.let { s ->
        val own = list.any { it.ssid == s && it.user.isNotEmpty() }
        Text("$s · " + if (own) tr("own account", "kendi hesabı") else tr("default account", "varsayılan hesap"), color = T.text, fontSize = 13.sp)
    }
    for (a in list) {
        Row(Modifier.fillMaxWidth().clickable { edit = if (edit == a.ssid) null else a.ssid }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            com.umutk.pulse.PIcon("wifi", if (a.ssid == current) Look.accent else T.sub, 18.dp)
            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                Text(a.ssid, color = T.text, fontSize = 14.sp, maxLines = 1)
                Text(a.user.ifEmpty { tr("default account", "varsayılan hesap") }, color = T.sub, fontSize = 12.sp, maxLines = 1)
            }
            com.umutk.pulse.PIcon(if (edit == a.ssid) "chevronUp" else "chevronDown", T.sub, 20.dp)
        }
        if (edit == a.ssid) NetEditor(a, onSaved = { reload() }, onDelete = { PortalNets.remove(ctx, a.ssid); edit = null; reload() })
    }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PButton(tr("Add network", "Ağ ekle"), Modifier.weight(1f)) { picking = true }
        if (!locOk) PButton(tr("Network names", "Ağ adları"), Modifier.weight(1f)) {
            askLoc.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }
    if (picking) NetPicker(onPick = { s -> picking = false; if (PortalNets.get(ctx, s) == null) PortalNets.save(ctx, s, "", "", "", ""); reload(); edit = s }, onDismiss = { picking = false })
}

@Composable
private fun NetEditor(a: PortalNets.Acct, onSaved: () -> Unit, onDelete: () -> Unit) {
    val ctx = LocalContext.current
    var user by remember(a.ssid) { mutableStateOf(a.user) }
    var pass by remember(a.ssid) { mutableStateOf(a.pass) }
    var url by remember(a.ssid) { mutableStateOf(a.url) }
    var out by remember(a.ssid) { mutableStateOf(a.logout) }
    var auto by remember(a.ssid) { mutableStateOf(a.auto) }
    fun keep() { PortalNets.save(ctx, a.ssid, user.trim(), pass, url.trim(), out.trim(), auto) }
    Column(Modifier.fillMaxWidth().padding(start = 26.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        PField(user, { user = it; keep() }, tr("User name / ID", "Kullanıcı adı / TC"), Modifier.fillMaxWidth(), icon = "person")
        PField(pass, { pass = it; keep() }, tr("Password", "Şifre"), Modifier.fillMaxWidth(), icon = "lock")
        PField(url, { url = it; keep() }, tr("Portal address (empty: automatic)", "Portal adresi (boş: otomatik)"), Modifier.fillMaxWidth(), icon = "globe")
        PField(out, { out = it; keep() }, tr("Log-out address (optional)", "Çıkış adresi (isteğe bağlı)"), Modifier.fillMaxWidth(), icon = "power")
        Row(Modifier.fillMaxWidth().clickable { auto = !auto; keep() }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Sign in by itself", "Kendiliğinden giriş"), color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
            com.umutk.pulse.PSwitch(auto, { auto = it; keep() })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            PButton(tr("Sign in", "Giriş yap"), Modifier.weight(1f)) { keep(); onSaved(); PortalLogin.anywhere = true; PortalLogin.openPage(ctx) }
            com.umutk.pulse.PIcon("delete", T.sub, 22.dp, Modifier.clickable { onDelete() }.padding(6.dp))
        }
    }
}

/** The names to pick from (joined now, had a sign-in page, saved, nearby) and a field for any other name. */
@Composable
private fun NetPicker(onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var items by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    var typed by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { items = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { PortalNets.choices(ctx) } }
    com.umutk.pulse.WinAlert(
        onDismissRequest = onDismiss,
        title = { Text(tr("Add network", "Ağ ekle"), color = com.umutk.pulse.LocalWindowLook.current.text) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                PField(typed, { typed = it }, tr("Network name (SSID)", "Ağ adı (SSID)"), Modifier.fillMaxWidth(), icon = "wifi", onDone = { typed.trim().takeIf { it.isNotEmpty() }?.let(onPick) })
                Column(Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState()).padding(top = 6.dp)) {
                    val l = items
                    if (l == null) Text("…", color = T.sub, fontSize = 13.sp)
                    else if (l.isEmpty()) Text(tr("No names found: type one, or allow Network names / Shizuku.", "Ad bulunamadı: yaz ya da Ağ adları / Shizuku izni ver."), color = T.sub, fontSize = 13.sp)
                    else l.forEach { (s, from) ->
                        Row(Modifier.fillMaxWidth().clickable { onPick(s) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            com.umutk.pulse.PIcon("wifi", T.sub, 18.dp)
                            Text(s, color = T.text, fontSize = 14.sp, maxLines = 1, modifier = Modifier.weight(1f).padding(start = 8.dp))
                            Text(from, color = T.sub, fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = { PButton(tr("Add", "Ekle")) { typed.trim().takeIf { it.isNotEmpty() }?.let(onPick) } },
        dismissButton = { PButton(tr("Cancel", "İptal")) { onDismiss() } },
    )
}
