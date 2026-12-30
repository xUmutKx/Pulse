package com.umutk.pulse.extras.ttlite

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.ExtraLookIcon
import com.umutk.pulse.ExtraLookRow
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PIcon
import com.umutk.pulse.PProgress
import com.umutk.pulse.R
import com.umutk.pulse.T
import com.umutk.pulse.extras.ucuzbul.PkBar
import com.umutk.pulse.extras.ucuzbul.PkChoice
import com.umutk.pulse.extras.ucuzbul.PkField
import com.umutk.pulse.extras.ucuzbul.PkIcon
import com.umutk.pulse.extras.ucuzbul.PkNote
import com.umutk.pulse.extras.ucuzbul.PkRow
import com.umutk.pulse.extras.ucuzbul.PkSwitch
import com.umutk.pulse.extras.ucuzbul.PkTap
import com.umutk.pulse.extras.ucuzbul.activityOf
import com.umutk.pulse.extras.ucuzbul.pkBad
import com.umutk.pulse.tr
import com.umutk.pulse.ui.MaxWidthBox
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The state of the app: the account, the last figures and the requests. */
internal class TtModel(val app: Context, private val scope: CoroutineScope) {
    val s = TtStore(app)
    var api = TtApi(s)
        private set
    var logged by mutableStateOf(s.loggedIn())
        private set
    var usage by mutableStateOf<JSONObject?>(null)
    var commitment by mutableStateOf<JSONObject?>(null)
    var campaigns by mutableStateOf<JSONObject?>(null)
    var giftError by mutableStateOf("")
    var autopay by mutableStateOf<JSONObject?>(null)
    /** The operator's games and points, read only. */
    var games by mutableStateOf<JSONObject?>(null)
    /** The gift being taken now, and the approval the operator asks for it. */
    var taking by mutableStateOf<JSONObject?>(null)
    var asking by mutableStateOf<Ask?>(null)
    var status by mutableStateOf("")
    var busy by mutableStateOf(false)
    var order by mutableStateOf(s.flag("porder", false))
    var layout by mutableIntStateOf(s.int("layout", 0).coerceIn(0, 2))
    private var job: Job? = null

    init { if (logged) { usage = saved("snap"); commitment = saved("snapC"); autopay = saved("snapA") } }

    private fun saved(k: String) = s.get(k).takeIf { it.isNotEmpty() }?.let { runCatching { JSONObject(it) }.getOrNull() }

    fun load() {
        job?.cancel()
        busy = true
        status = tr("Updating…", "Güncelleniyor…")
        val gen = s.gen
        job = scope.launch {
            var err = ""
            try {
                val d = withContext(Dispatchers.IO) { api.usage().also { s.putIn(gen, "snap", it.toString()); s.putIn(gen, "snapT", System.currentTimeMillis().toString()); TtWidget.update(app) } }
                usage = d
                withContext(Dispatchers.IO) { runCatching { api.commitment() }.getOrNull()?.also { s.putIn(gen, "snapC", it.toString()) } }?.let { commitment = it }
                giftError = ""
                for (n in 0..1) { val r = withContext(Dispatchers.IO) { runCatching { api.campaigns() } }; r.onSuccess { campaigns = it; giftError = "" }.onFailure { if (it is CancellationException) throw it; giftError = it.message ?: it.javaClass.simpleName }; if (r.isSuccess) break }
                withContext(Dispatchers.IO) { runCatching { api.games() }.getOrNull() }?.let { games = it }
                if (d.optString("_t") == "post") withContext(Dispatchers.IO) { runCatching { api.autopay() }.getOrNull()?.also { s.putIn(gen, "snapA", it.toString()) } }?.let { autopay = it }
            } catch (e: CancellationException) { throw e } catch (e: TtApi.Err) {
                err = (if (e.code == 401) tr("The session could not be opened. Sign out and sign in again.\n", "Oturum açılamadı, çıkış yapıp tekrar gir.\n") else "") + e.message
            } catch (e: Exception) { err = tr("Connection error: ", "Bağlantı hatası: ") + (e.message ?: e.javaClass.simpleName) }
            status = err.ifEmpty { tr("Updated ", "Güncellendi ") + SimpleDateFormat("HH:mm", Locale.US).format(Date()) }
            busy = false
        }
    }

    class Ask(val gift: JSONObject, val second: Boolean, val ok: TtApproval)

    fun take(o: JSONObject, second: Boolean) {
        if (taking != null) return
        taking = o
        scope.launch {
            val r = try { withContext(Dispatchers.IO) { api.activate(o, second) } } catch (e: CancellationException) { throw e } catch (e: Exception) { TtApi.Act(false, e.message ?: tr("Error", "Hata")) }
            val ask = r.ask
            if (ask != null) { asking = Ask(o, second, ask); return@launch }
            taking = null
            Toast.makeText(app, r.msg, Toast.LENGTH_LONG).show()
            load()
        }
    }

    /** Sends the approval the user pressed himself, with the SMS code he typed when one was asked. */
    fun approve(a: Ask, code: String) {
        asking = null
        scope.launch {
            val msg = try {
                val r = withContext(Dispatchers.IO) { api.activate(a.gift, a.second, a.ok, code.trim()) }
                r.msg.ifEmpty { tr("The approval was not accepted", "Onay kabul edilmedi") }
            } catch (e: CancellationException) { throw e } catch (e: Exception) { e.message ?: tr("Error", "Hata") }
            taking = null
            Toast.makeText(app, msg, Toast.LENGTH_LONG).show()
            load()
        }
    }

    fun signedIn() { logged = true; TtCheck.sync(app); load() }

    fun signOut() {
        job?.cancel()
        s.logout()
        TtApi.forget()
        api = TtApi(s)
        usage = null; commitment = null; campaigns = null; giftError = ""; autopay = null; games = null; taking = null; asking = null; status = ""; busy = false
        logged = false
        TtCheck.sync(app)
        TtWidget.update(app)
    }
}

internal fun normNumber(v: String): String? {
    var d = v.filter { it in '0'..'9' }
    if (d.length == 12 && d.startsWith("90")) d = d.drop(2)
    if (d.length == 11 && d.startsWith("0")) d = d.drop(1)
    return d.takeIf { it.length == 10 && it.startsWith("5") }
}

internal fun showNumber(m: String) = if (m.length == 10) m.substring(0, 3) + " " + m.substring(3, 6) + " " + m.substring(6, 8) + " " + m.substring(8) else m

internal val unofficial get() = tr("Unofficial app, not connected to Türk Telekom.", "Resmî olmayan uygulama, Türk Telekom ile bağlantısı yoktur.")

/** TT Lite: what is left of the user's own line, his bill, his commitment and his free gifts. */
@Composable
fun TtLiteHub(back: () -> Unit) {
    val app = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val m = remember { TtModel(app, scope) }
    var page by remember { mutableStateOf("") }
    val t = T
    val solid = { c: Color -> c.copy(alpha = 1f).toArgb() }
    // the widgets with the "app look" background wear the look that is on here
    LaunchedEffect(t.id, t.dark, t.panel, t.text) {
        if (WidgetLook.save(m.s, solid(t.panel), solid(t.text), solid(t.sub), solid(t.line))) withContext(Dispatchers.IO) { TtWidget.update(app) }
    }
    LaunchedEffect(Unit) { if (m.logged) { TtCheck.sync(app); m.load() } }
    // once, when a line is signed in: the usage warnings are on from the start
    val permit = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(m.logged) {
        if (m.logged && Build.VERSION.SDK_INT >= 33 && !TtCheck.canNotify(app) && !m.s.flag("nask", false)) {
            m.s.setFlag("nask", true)
            permit.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    BackHandler { if (page.isNotEmpty()) page = "" else back() }
    MaxWidthBox {
        when {
            !m.logged -> TtLogin(m, back)
            page == "settings" -> TtSettings(m) { page = "" }
            page == "bill" && m.usage != null -> TtBill(m) { page = "" }
            page == "gifts" -> TtGiftsPage(m) { page = "" }
            else -> Column(Modifier.fillMaxSize()) {
                PkBar(m.s.get("name").ifEmpty { "TT Lite" }, back, showNumber(m.s.get("msisdn"))) {
                    PkTap(tr("Gifts", "Hediyeler"), onClick = { page = "gifts" }) { PkIcon(R.drawable.ttlite_ic_gift, T.text, 22.dp) }
                    PkTap(tr("Refresh", "Yenile"), onClick = { m.load() }) { PIcon("refresh", T.text, 22.dp) }
                    PkTap(tr("Settings", "Ayarlar"), onClick = { page = "settings" }) { PIcon("settings", T.text, 22.dp) }
                }
                TtHome(m, { page = "gifts" }) { page = "bill" }
            }
        }
    }
}

@Composable
private fun TtLogin(m: TtModel, back: () -> Unit) {
    val scope = rememberCoroutineScope()
    var phone by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var sent by remember { mutableStateOf("") }
    var capCtx by remember { mutableStateOf("") }
    var capText by remember { mutableStateOf("") }
    var capPic by remember { mutableStateOf<Bitmap?>(null) }
    var status by remember { mutableStateOf("") }
    var offerCap by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    /** The security picture is only shown; the user reads it. */
    suspend fun picture() {
        try {
            val (c, b64) = withContext(Dispatchers.IO) { m.api.captcha() }
            val raw = Base64.decode(b64.substringAfter(','), Base64.DEFAULT)
            capPic = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: throw Exception()
            capCtx = c
            capText = ""
        } catch (e: CancellationException) { throw e } catch (e: Exception) { status = tr("The security picture did not come", "Güvenlik kodu alınamadı") }
    }

    fun run(f: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try { f() } catch (e: CancellationException) { throw e } catch (e: TtApi.Err) {
                status = e.message.orEmpty()
                if (e.captcha) picture() else offerCap = true
            } catch (e: Exception) { status = tr("Connection error", "Bağlantı hatası") }
            busy = false
        }
    }

    fun send() {
        val n = normNumber(phone)
        if (n == null) { status = tr("The number is not valid", "Numara geçersiz"); return }
        status = tr("Sending…", "Gönderiliyor…")
        run { withContext(Dispatchers.IO) { m.api.sendOtp(n, capCtx, capText.trim()) }; sent = n; status = tr("The code was sent", "Kod gönderildi") }
    }

    fun enter() {
        val c = code.filter { it in '0'..'9' }
        if (c.isEmpty()) { status = tr("The code is missing", "Kodu gir"); return }
        status = tr("Signing in…", "Giriş yapılıyor…")
        run { withContext(Dispatchers.IO) { m.api.login(sent, c, capCtx, capText.trim()) }; m.signedIn() }
    }

    Column(Modifier.fillMaxSize()) {
        PkBar("TT Lite", back) { ExtraLookIcon() }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            PkIcon(R.drawable.ttlite_ic_usage, T.text, 56.dp)
            Text(tr("Sign in with your line's number", "Hat numaranla giriş yap"), color = T.sub, fontSize = 14.sp)
            PkField(phone, { phone = it }, "5xx xxx xx xx", Modifier.fillMaxWidth(), KeyboardType.Phone) { send() }
            capPic?.let { p ->
                Box(Modifier.background(Color.White).padding(6.dp)) { Image(p.asImageBitmap(), tr("Security picture", "Güvenlik görseli"), Modifier.height(80.dp), contentScale = ContentScale.Fit) }
                PkField(capText, { capText = it }, tr("The code in the picture", "Görseldeki kod"), Modifier.fillMaxWidth(), KeyboardType.Ascii)
            }
            if (sent.isNotEmpty()) PkField(code, { code = it }, tr("SMS code", "SMS kodu"), Modifier.fillMaxWidth(), KeyboardType.Number, ime = ImeAction.Go) { enter() }
            if (busy) PProgress(null)
            if (status.isNotEmpty()) Text(status, color = T.sub, fontSize = 13.sp, textAlign = TextAlign.Center)
            PButton(if (sent.isEmpty()) tr("Send the code", "Kod gönder") else tr("Send again", "Tekrar gönder"), Modifier.fillMaxWidth()) { send() }
            if (sent.isNotEmpty()) PButton(tr("Sign in", "Giriş yap"), Modifier.fillMaxWidth()) { enter() }
            if (offerCap || capPic != null) PButton(if (capPic == null) tr("Try with a security picture", "Güvenlik kodu ile dene") else tr("Another picture", "Başka görsel"), compact = true) { run { picture() } }
            PkNote(unofficial, Modifier.padding(top = 12.dp))
        }
    }
}

@Composable
private fun TtSettings(m: TtModel, back: () -> Unit) {
    val ctx = LocalContext.current
    val s = m.s
    var notif by remember { mutableStateOf(s.flag("notif", true)) }
    var gift by remember { mutableStateOf(s.flag("nss", true)) }
    var thr by remember { mutableIntStateOf(s.int("nthr", 0).coerceIn(0, 2)) }
    var allowed by remember { mutableStateOf(TtCheck.canNotify(ctx)) }
    var ask by remember { mutableIntStateOf(0) }
    val permit = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        allowed = ok
        // refused for good: the system shows no question any more, its own page for the app is the only way
        if (!ok && Build.VERSION.SDK_INT >= 33 && activityOf(ctx)?.shouldShowRequestPermissionRationale(android.Manifest.permission.POST_NOTIFICATIONS) == false) runCatching { ctx.startActivity(Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE", ctx.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
    fun allow() { if (!allowed && Build.VERSION.SDK_INT >= 33) permit.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
    val layouts = listOf(tr("Tabs", "Sekmeli"), tr("Cards", "Kartlar"), tr("List", "Liste"))
    val orders = listOf(tr("Limited ones first", "Sınırlılar önce"), tr("The operator's order", "Operatör sırası"))
    Column(Modifier.fillMaxSize()) {
        PkBar(tr("Settings", "Ayarlar"), back)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PIcon("person", T.text, 22.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(s.get("name").ifEmpty { tr("My line", "Hattım") }, color = T.text, fontSize = 15.sp)
                        PkNote(showNumber(s.get("msisdn")))
                    }
                    PButton(tr("Sign out", "Çıkış yap"), danger = true, compact = true) { m.signOut(); back() }
                }
            }
            PCard {
                ExtraLookRow()
                PkRow("apps", tr("Layout", "Yerleşim"), layouts[m.layout]) { ask = 1 }
                LayoutPreview(m.layout)
                PkRow("sort", tr("Package order", "Paket sırası"), orders[if (m.order) 1 else 0]) { ask = 2 }
            }
            PCard {
                PkSwitch("bell", tr("Usage notifications", "Kullanım bildirimleri"), notif) { notif = it; s.setFlag("notif", it); if (it) allow() }
                if (notif) {
                    if (!allowed) PkRow("warning", tr("Notifications are not allowed", "Bildirim izni kapalı"), ink = pkBad) { allow() }
                    PkRow("speed", tr("Warn at", "Uyarı eşiği"), TtCheck.thresholdName(thr)) { ask = 3 }
                    PkSwitch("star", tr("New Sil Süpür gift", "Yeni Sil Süpür hakkı"), gift) { gift = it; s.setFlag("nss", it) }
                }
            }
            PkNote(unofficial, Modifier.padding(horizontal = 6.dp))
        }
    }
    when (ask) {
        1 -> PkChoice(tr("Layout", "Yerleşim"), layouts, m.layout, { ask = 0 }) { m.layout = it; s.putInt("layout", it) }
        2 -> PkChoice(tr("Package order", "Paket sırası"), orders, if (m.order) 1 else 0, { ask = 0 }) { m.order = it == 1; s.setFlag("porder", it == 1); TtWidget.update(ctx) }
        3 -> PkChoice(tr("Warn at", "Uyarı eşiği"), (0..2).map { TtCheck.thresholdName(it) }, thr, { ask = 0 }) { thr = it; s.putInt("nthr", it) }
    }
}
