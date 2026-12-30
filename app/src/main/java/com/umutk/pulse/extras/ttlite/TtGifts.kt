package com.umutk.pulse.extras.ttlite

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.umutk.pulse.FitText
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PChip
import com.umutk.pulse.PIcon
import com.umutk.pulse.PUsageBar
import com.umutk.pulse.R
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.bevel
import com.umutk.pulse.extras.ucuzbul.PkBar
import com.umutk.pulse.extras.ucuzbul.PkField
import com.umutk.pulse.extras.ucuzbul.PkNote
import com.umutk.pulse.extras.ucuzbul.PkRow
import com.umutk.pulse.extras.ucuzbul.PkTap
import com.umutk.pulse.extras.ucuzbul.pkBad
import com.umutk.pulse.extras.ucuzbul.pkGood
import com.umutk.pulse.features.HealthStore
import com.umutk.pulse.oem
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

/*
 * The gift corner of TT Lite: Sil Süpür with the operator's new approval step, the step game (Kazandıran Adımlar), the points,
 * and every other offer (paid ones and the Prime-style privileges) as a pile of cards that is only looked at. Nothing here buys anything.
 */

private val TRL = Locale.forLanguageTag("tr")
private val ink: Color get() = Look.accent.copy(alpha = 1f)

// ---------------------------------------------------------------- the approval

/** The approval the operator asks for before it gives a gift: its words, whether an SMS code is wanted and where it is sent. */
internal class TtApproval(val text: String, val otp: Boolean, val path: String, val data: JSONObject) {
    /** Only called after the user saw the approval and pressed it himself. */
    fun fill(b: JSONObject, code: String) {
        for (k in IDS) data.str(k).takeIf { it.isNotEmpty() }?.let { b.put(k, it) }
        b.put("approved", true).put("isApproved", true).put("approval", true).put("mesafeliApproved", true).put("contractApproved", true).put("confirm", true)
        if (code.isNotEmpty()) b.put("otp", code).put("otpCode", code).put("smsCode", code).put("verificationCode", code)
    }

    private companion object {
        val IDS = listOf("transactionId", "approvalId", "confirmationId", "otpTransactionId", "referenceId", "processId", "approvalToken", "confirmToken")
    }
}

private val FLAGS = listOf(
    "approvalrequired", "needapproval", "needsapproval", "approvalneeded", "requireapproval", "isapprovalrequired", "showapproval",
    "confirmationrequired", "confirmrequired", "needconfirm", "showconfirm", "onaygerekli", "onayrequired",
    "contractapprovalrequired", "mesafeliapprovalrequired", "showmesafeli", "otprequired", "isotprequired", "smsotprequired", "needotp",
)
private val OTPS = listOf("otprequired", "isotprequired", "smsotprequired", "needotp", "otp")
private val TEXTS = listOf("approvalText", "approvalMessage", "confirmText", "confirmMessage", "contractText", "agreementText", "mesafeliText", "popupText", "popupMessage", "message", "description")
private val PATHS = listOf("confirmUrl", "approvalUrl", "confirmPath", "approvePath", "approveUrl", "approvalPath")
private val ZERO0 = Regex("0+([.,]0+)?")

private fun truthy(v: Any?) = v == true || v == 1 || (v is String && v.trim().lowercase(Locale.ROOT).let { it == "true" || it == "1" || it == "e" || it == "y" })

/** Every key of an object and of the objects right inside it, with its value. */
private fun shallow(o: JSONObject): Sequence<Pair<String, Any?>> = o.keys().asSequence().flatMap { k ->
    val v = o.opt(k)
    sequenceOf(k to v) + ((v as? JSONObject)?.let { n -> n.keys().asSequence().map { it to n.opt(it) } } ?: emptySequence())
}

/** Tags out of a server text. */
internal fun plain(t: String) = t.replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n").replace(Regex("<[^>]+>"), " ")
    .replace("&nbsp;", " ").replace("&amp;", "&").replace(Regex("[ \\t]+"), " ").replace(Regex("\\n\\s*\\n+"), "\n").trim()

/** An address that the server gave for the approval, kept only when it stays on the data server. */
private fun safePath(v: String): String? {
    if (v.isEmpty() || ".." in v) return null
    if ("://" in v) {
        val host = v.substringAfter("://").substringBefore('/').lowercase(Locale.ROOT)
        if (!v.startsWith("https://") || !(host.endsWith(".turktelekom.com.tr") || host.endsWith(".avea.com.tr")) || "/api/v1/mobil/" !in v) return null
        return v.substringAfter("/api/v1/mobil/").ifEmpty { null }
    }
    return v.trimStart('/').substringAfter("api/v1/mobil/").takeIf { it.matches(Regex("[A-Za-z0-9/_\\-?=&.]+")) }
}

/** The approval a gift or an answer asks for: a flag of the new approval step, or a distance-selling form with no sum in it. Null when it asks for none. */
internal fun approvalOf(o: JSONObject, d: JSONObject): TtApproval? {
    val all = shallow(o).toList()
    val flag = all.any { (k, v) -> k.lowercase(Locale.ROOT) in FLAGS && truthy(v) }
    val form = o.optJSONObject("mesafeliParameters")?.let { f ->
        f.keys().asSequence().mapNotNull { k -> plain(f.str(k)).takeIf { v -> v.isNotEmpty() && v != "false" && v != "{}" && v != "[]" && !v.matches(ZERO0) }?.let { k to it } }.toList()
    }.orEmpty()
    if (!flag && form.isEmpty()) return null
    val words = (TEXTS.mapNotNull { k -> plain(o.str(k)).ifEmpty { null } } + form.map { (k, v) -> "$k: $v" }).distinct().joinToString("\n\n").take(6000)
    val otp = all.any { (k, v) -> k.lowercase(Locale.ROOT) in OTPS && truthy(v) }
    val path = PATHS.firstNotNullOfOrNull { k -> safePath(o.str(k)) ?: o.optJSONObject("approval")?.let { safePath(it.str(k)) } }.orEmpty()
    return TtApproval(words.ifEmpty { tr("The operator asks for an approval for this gift.", "Operatör bu hediye için onay istiyor.") }, otp, path, d)
}

internal fun approvalWords(t: String) = t.lowercase(TRL).let { "onay" in it || "approv" in it || "confirm" in it || "doğrula" in it || "otp" in it }
internal fun otpWords(t: String) = t.lowercase(TRL).let { "otp" in it || "sms" in it || "kod" in it || "code" in it }

/** The server's own words in an answer. */
internal fun textOf(d: JSONObject): String = listOf("message", "resultMessage", "description", "errorMessage").firstNotNullOfOrNull { k -> plain(d.str(k)).ifEmpty { null } }.orEmpty()

// ---------------------------------------------------------------- points, games, offers

internal class TtPoint(val label: String, val value: String)

private val POINT = Regex("point|puan", RegexOption.IGNORE_CASE)
private val NOT_POINT = Regex("url|image|icon|text|desc|title|name|type|id$|date|path", RegexOption.IGNORE_CASE)
private val NUMBER = Regex("-?\\d+([.,]\\d+)?")
private fun titleOf(o: JSONObject) = listOf("title", "name", "gameName", "campaignName", "offer", "upperTitle").firstNotNullOfOrNull { k -> plain(o.str(k)).ifEmpty { null } }.orEmpty()

private fun walk(v: Any?, depth: Int, f: (JSONObject) -> Unit) {
    if (depth > 6) return
    when (v) {
        is JSONObject -> { f(v); v.keys().forEach { walk(v.opt(it), depth + 1, f) } }
        is JSONArray -> for (i in 0 until v.length()) walk(v.opt(i), depth + 1, f)
    }
}

/** The points the server names anywhere in its answers (Dijital Puan, the point games), with what they belong to. */
internal fun points(vararg js: JSONObject?): List<TtPoint> {
    val out = LinkedHashMap<String, TtPoint>()
    for (j in js) walk(j, 0) { o ->
        val owner = titleOf(o)
        for (k in o.keys()) {
            if (!POINT.containsMatchIn(k) || NOT_POINT.containsMatchIn(k)) continue
            val v = o.opt(k)
            val s = when (v) { is Number -> v.toString().removeSuffix(".0"); is String -> v.trim(); else -> continue }
            if (!s.matches(NUMBER)) continue
            val label = owner.ifEmpty { pointName(k) }
            out.getOrPut("$label|$s") { TtPoint(label, s) }
        }
    }
    return out.values.take(8)
}

private fun pointName(k: String) = when {
    "total" in k.lowercase(Locale.ROOT) -> tr("Total points", "Toplam puan")
    "digital" in k.lowercase(Locale.ROOT) || "dijital" in k.lowercase(Locale.ROOT) -> "Dijital Puan"
    "week" in k.lowercase(Locale.ROOT) || "hafta" in k.lowercase(Locale.ROOT) -> tr("This week", "Bu hafta")
    else -> tr("Points", "Puan")
}

private val CUR_STEP = listOf("currentStep", "currentSteps", "stepCount", "userStep", "userSteps", "totalStep", "totalSteps", "walkedStep", "completedStep")
private val GOAL_STEP = listOf("targetStep", "targetSteps", "goalStep", "goalSteps", "stepTarget", "stepGoal", "target", "goal")

/** The steps the operator counted and its goal, when one of its answers has them. */
internal fun serverSteps(vararg js: JSONObject?): Pair<Long, Long>? {
    for (j in js) {
        var hit: Pair<Long, Long>? = null
        walk(j, 0) { o ->
            if (hit != null) return@walk
            val c = CUR_STEP.firstNotNullOfOrNull { k -> o.opt(k)?.toString()?.filter { it.isDigit() }?.toLongOrNull() } ?: return@walk
            val g = GOAL_STEP.firstNotNullOfOrNull { k -> o.opt(k)?.toString()?.filter { it.isDigit() }?.toLongOrNull() } ?: 0L
            hit = c to g
        }
        if (hit != null) return hit
    }
    return null
}

/** The games the server lists (each with a name); read only. */
internal fun gameItems(g: JSONObject?): List<JSONObject> {
    val out = ArrayList<JSONObject>()
    walk(g, 0) { o -> if (titleOf(o).isNotEmpty() && out.size < 12 && out.none { titleOf(it) == titleOf(o) }) out.add(o) }
    return out
}

/** One card of the pile: the offer, the list it came from and whether it costs money. */
internal class TtOffer(val o: JSONObject, val group: String, val paid: Boolean)

private val PRIME = Regex("prime|privilege|ayricalik|ayrıcalık|benefit|bidunya|bidünya|firsat|fırsat|loyalty", RegexOption.IGNORE_CASE)

/** Every offer that is not a free Sil Süpür gift: the paid ones, the campaigns and the privileges, each list of the answer looked through. */
internal fun offerCards(cp: JSONObject?): List<TtOffer> {
    if (cp == null) return emptyList()
    val free = gifts(cp).map { it.first }.toSet()
    val seen = HashSet<String>()
    val out = ArrayList<TtOffer>()
    fun take(key: String, a: JSONArray) {
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            if (o in free || titleOf(o).isEmpty()) continue
            val id = o.str("campaignDetailId") + "|" + o.str("offerCode") + "|" + titleOf(o)
            if (!seen.add(id)) continue
            out.add(TtOffer(o, key, priced(o)))
        }
    }
    for (k in cp.keys()) {
        when (val v = cp.opt(k)) {
            is JSONArray -> take(k, v)
            is JSONObject -> for (k2 in v.keys()) (v.opt(k2) as? JSONArray)?.let { take(k2, it) }
        }
    }
    // the privileges first, then the paid offers, then the rest
    return out.sortedBy { if (PRIME.containsMatchIn(it.group) || PRIME.containsMatchIn(titleOf(it.o))) 0 else if (it.paid) 1 else 2 }
}

private fun imageOf(o: JSONObject) = listOf("imageUrl", "image", "bannerUrl", "bannerImage", "imagePath", "iconUrl", "img", "picture")
    .firstNotNullOfOrNull { k -> o.str(k).takeIf { it.startsWith("https://") } }

private val DETAIL = listOf(
    "subTitle" to ("Detail" to "Detay"), "description" to ("Description" to "Açıklama"), "detailDescription" to ("Detail" to "Detay"),
    "longDescription" to ("Detail" to "Detay"), "priceDescription" to ("Price" to "Fiyat"), "price" to ("Price" to "Fiyat"),
    "conditions" to ("Conditions" to "Koşullar"), "campaignConditions" to ("Conditions" to "Koşullar"), "termsAndConditions" to ("Conditions" to "Koşullar"),
    "validity" to ("Valid" to "Geçerlilik"), "validityDate" to ("Valid until" to "Geçerlilik"), "endDate" to ("Ends" to "Bitiş"), "expireDate" to ("Ends" to "Bitiş"),
)
private val SKIP = Regex("id$|url|image|icon|code|token|priority|transaction|type|color|order|path|link|flag", RegexOption.IGNORE_CASE)

/** What the back of a card says: the known fields, else the short words the offer carries. */
private fun details(o: JSONObject): List<Pair<String, String>> {
    val known = DETAIL.mapNotNull { (k, l) -> plain(o.str(k)).ifEmpty { null }?.let { tr(l.first, l.second) to it } }.distinctBy { it.second }
    if (known.isNotEmpty()) return known
    return o.keys().asSequence().filter { !SKIP.containsMatchIn(it) }.mapNotNull { k -> (o.opt(k) as? String)?.let(::plain)?.takeIf { it.isNotEmpty() && it.length < 400 && it != "null" }?.let { k to it } }.take(8).toList()
}

// ---------------------------------------------------------------- the page

/** Opens the operator's own app, where a reward of a game is taken; its store page when it is not installed. */
internal fun openTt(c: Context) {
    val i = c.packageManager.getLaunchIntentForPackage(TT_APP) ?: Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$TT_APP"))
    runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
private const val TT_APP = "com.ttech.android.onlineislem"

private fun num(n: Long) = NumberFormat.getIntegerInstance(TRL).format(n)

@Composable
internal fun TtGiftsPage(m: TtModel, back: () -> Unit) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        PkBar(tr("Gifts", "Hediyeler"), back) {
            PkTap(tr("Copy the raw data", "Ham veriyi kopyala"), onClick = {
                val txt = TtApi.RAW.entries.sortedBy { it.key }.joinToString("\n\n") { "### " + it.key + "\n" + it.value }
                (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("TT Lite", txt))
                Toast.makeText(ctx, tr("Copied", "Kopyalandı"), Toast.LENGTH_SHORT).show()
            }) { PIcon("copy", T.text, 22.dp) }
            PkTap(tr("Refresh", "Yenile"), onClick = { m.load() }) { PIcon("refresh", T.text, 22.dp) }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SilSupurCard(m, null)
            StepsCard(m)
            PointsCard(m)
            OffersCard(m)
        }
    }
}

/** The Sil Süpür card, on the home page and in the gifts. [more] opens the gifts when other offers were left out. */
@Composable
internal fun SilSupurCard(m: TtModel, more: (() -> Unit)?) {
    PCard {
        CardTitle(R.drawable.ttlite_ic_gift, "Sil Süpür")
        val g = remember(m.campaigns) { gifts(m.campaigns) }
        val n = remember(m.campaigns) { offerCards(m.campaigns).size }
        if (g.isEmpty()) PkNote(when {
            m.giftError.isNotEmpty() -> tr("The gifts did not come", "Hediyeler alınamadı") + "\n" + m.giftError
            m.campaigns == null -> if (m.busy) tr("Loading…", "Yükleniyor…") else tr("The gifts did not come", "Hediyeler alınamadı")
            else -> tr("No Sil Süpür gift right now", "Şu an Sil Süpür hakkı yok")
        })
        g.forEach { (o, second) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(giftTitle(o), color = T.text, fontSize = 14.sp)
                    if (approvalOf(o, JSONObject()) != null && !o.optBoolean("activated")) PkNote(tr("Needs approval", "Onay gerekiyor"))
                }
                if (o.optBoolean("activated")) PkNote(tr("Active", "Aktif"), color = pkGood)
                else if (m.taking != o) PButton(tr("Scratch", "Kazı"), compact = true) { m.take(o, second) }
            }
        }
        if (n > 0 && more != null) PkRow("apps", tr("Campaigns and other offers", "Kampanyalar ve diğer teklifler"), tr("$n offers", "$n teklif"), onClick = more)
    }
    m.asking?.let { a -> ApprovalDialog(m, a) }
}

/** The operator's approval, shown whole; only the user's own press sends it. */
@Composable
private fun ApprovalDialog(m: TtModel, a: TtModel.Ask) {
    var code by remember(a) { mutableStateOf("") }
    WinAlert(onDismissRequest = { m.asking = null; m.taking = null }, title = { Text(tr("Approval", "Onay")) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(giftTitle(a.gift), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(a.ok.text, fontSize = 13.sp)
                if (a.ok.otp) PkField(code, { code = it.filter(Char::isDigit) }, tr("SMS code", "SMS kodu"), Modifier.fillMaxWidth(), KeyboardType.Number)
            }
        },
        confirmButton = { PButton(tr("Approve", "Onayla")) { m.approve(a, code) } },
        dismissButton = { PButton(tr("Cancel", "Vazgeç")) { m.asking = null; m.taking = null } }, iconKey = "info")
}

/** Kazandıran Adımlar: the week's or the month's steps against its goal; the operator's own count when it gives one, else Pulse's step counter. */
@Composable
private fun StepsCard(m: TtModel) {
    val ctx = LocalContext.current
    val hp = remember { HealthStore.prefs(ctx) }
    fun can() = Build.VERSION.SDK_INT < 29 || ctx.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
    var allowed by remember { mutableStateOf(can()) }
    var tick by remember { mutableIntStateOf(0) }
    val permit = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it; tick++ }
    LaunchedEffect(allowed) { if (allowed) { withContext(Dispatchers.IO) { runCatching { HealthStore.peek(ctx) } }; tick++ } }
    var monthly by remember { mutableStateOf(m.s.flag("sgm", false)) }
    val today = LocalDate.now()
    val from = if (monthly) today.withDayOfMonth(1) else today.with(DayOfWeek.MONDAY)
    val end = if (monthly) today.withDayOfMonth(today.lengthOfMonth()) else from.plusDays(6)
    val mine = remember(tick, monthly, today) { generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(today) }.sumOf { HealthStore.steps(hp, it) } }
    val server = remember(m.games, m.campaigns) { serverSteps(m.games, m.campaigns) }
    val goal = server?.second?.takeIf { it > 0 } ?: if (monthly) 100_000L else 25_000L
    val cur = server?.first ?: mine
    val left = (goal - cur).coerceAtLeast(0)
    val days = ChronoUnit.DAYS.between(today, end) + 1
    PCard {
        CardTitle(R.drawable.ttlite_ic_walk, "Kazandıran Adımlar", tr("$days days left", "$days gün kaldı"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PChip(!monthly, tr("Weekly ", "Haftalık ") + num(25_000)) { monthly = false; m.s.setFlag("sgm", false) }
            PChip(monthly, tr("Monthly ", "Aylık ") + num(100_000)) { monthly = true; m.s.setFlag("sgm", true) }
        }
        Row(verticalAlignment = Alignment.Bottom) {
            FitText(num(cur), T.text, 32.sp, weight = FontWeight.Bold)
            Text("  / " + num(goal), color = T.sub, fontSize = 15.sp, modifier = Modifier.padding(bottom = 5.dp))
        }
        PUsageBar((cur.toFloat() / goal).coerceIn(0.02f, 1f), if (left == 0L) pkGood else ink, Modifier.fillMaxWidth(), 10.dp)
        Row {
            Kv(tr("Steps left", "Kalan adım"), num(left), Modifier.weight(1f))
            Kv(tr("Counted by", "Sayan"), if (server != null) "Türk Telekom" else tr("Pulse steps", "Pulse adım sayacı"), Modifier.weight(1f))
        }
        if (!allowed && server == null) PkRow("warning", tr("Step counting is off", "Adım sayma izni kapalı"), ink = pkBad) {
            if (Build.VERSION.SDK_INT >= 29) permit.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        }
        PButton(if (left == 0L) tr("Take the reward in Türk Telekom", "Ödülü Türk Telekom'da al") else tr("Open in Türk Telekom", "Türk Telekom'da aç"), Modifier.fillMaxWidth(), compact = left != 0L) { openTt(ctx) }
    }
}

/** The points and the games the server named. */
@Composable
private fun PointsCard(m: TtModel) {
    val pts = remember(m.games, m.campaigns, m.usage) { points(m.games, m.campaigns, m.usage) }
    val games = remember(m.games) { gameItems(m.games) }
    var open by remember { mutableStateOf<JSONObject?>(null) }
    PCard {
        CardTitle(R.drawable.ttlite_ic_star, tr("My points", "Puanlarım"))
        if (pts.isEmpty()) PkNote(if (m.busy) tr("Loading…", "Yükleniyor…") else tr("The server sent no points", "Sunucudan puan bilgisi gelmedi"))
        pts.forEach { p ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(p.label, color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(end = 10.dp))
                Text(p.value, color = T.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
        games.forEach { g -> PkRow("star", titleOf(g), plain(g.str("description")).take(80)) { open = g } }
    }
    open?.let { g -> InfoDialog(titleOf(g), details(g)) { open = null } }
}

@Composable
private fun InfoDialog(title: String, rows: List<Pair<String, String>>, close: () -> Unit) {
    WinAlert(onDismissRequest = close, title = { Text(title) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (rows.isEmpty()) Text(tr("No details", "Ayrıntı yok"), fontSize = 13.sp)
                rows.forEach { (k, v) -> Column { Text(k, fontSize = 12.sp, color = T.sub); Text(v, fontSize = 14.sp) } }
            }
        },
        confirmButton = { PButton(tr("Close", "Kapat"), onClick = close) }, iconKey = "info")
}

@Composable
private fun OffersCard(m: TtModel) {
    val list = remember(m.campaigns) { offerCards(m.campaigns) }
    PCard {
        CardTitle(R.drawable.ttlite_ic_list, tr("Campaigns", "Kampanyalar"), if (list.isEmpty()) "" else list.size.toString())
        if (list.isEmpty()) PkNote(if (m.busy) tr("Loading…", "Yükleniyor…") else tr("No other offer", "Başka teklif yok"))
        else OfferStack(list)
    }
}

/** The offers as a pile: sideways to the next one, a press turns the card over to its details. Nothing on it can be bought. */
@Composable
private fun OfferStack(list: List<TtOffer>) {
    val t = T
    val n = list.size
    var idx0 by remember { mutableIntStateOf(0) }
    val idx = idx0.coerceIn(0, n - 1)
    var flipped by remember { mutableStateOf(false) }
    var dx by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    val turn by animateFloatAsState(if (flipped) 180f else 0f, tween(420), label = "flip")
    val step by rememberUpdatedState { d: Int -> flipped = false; idx0 = (idx + d + n) % n }
    val shape = RoundedCornerShape(if (t.material || oem) 22.dp else t.radius)
    val base = t.panel.copy(alpha = 1f)
    fun tone(a: Float) = t.text.copy(alpha = a).compositeOver(base)
    fun face(a: Float) = Modifier.background(if (t.bevel) base else tone(a), shape).then(if (t.bevel) Modifier.bevel(true) else if (t.material || oem) Modifier else Modifier.border(1.dp, t.line, shape))
    val behind = (n - 1).coerceIn(0, 2)
    Box(Modifier.fillMaxWidth().height(320.dp).pointerInput(n) {
        detectHorizontalDragGestures(
            onDragEnd = {
                val far = abs(dx) > 90.dp.toPx() && n > 1
                val d = if (dx < 0) 1 else -1
                scope.launch {
                    if (far) { animate(dx, dx.coerceIn(-1f, 1f) * size.width * 1.2f, animationSpec = tween(160)) { v, _ -> dx = v }; step(d); dx = 0f }
                    else animate(dx, 0f, animationSpec = tween(200)) { v, _ -> dx = v }
                }
            },
            onDragCancel = { dx = 0f },
        ) { ch, x -> ch.consume(); dx += x }
    }) {
        val h = 320.dp - (9 * behind).dp
        for (i in behind downTo 1) Box(Modifier.fillMaxWidth().height(h).padding(start = (12 * i).dp, end = (12 * i).dp).graphicsLayer { translationY = (9 * i).dp.toPx() }.then(face(if (i == 1) .1f else .15f)))
        Box(Modifier.fillMaxWidth().height(h).graphicsLayer {
            translationX = dx
            rotationZ = dx / 45f
            rotationY = turn
            cameraDistance = 14f * density
        }.clip(shape).then(face(.06f)).clickable { flipped = !flipped }) {
            val o = list[idx]
            if (turn <= 90f) OfferFront(o, idx, n)
            else Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) { OfferBack(o) }
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        PkTap(tr("Previous", "Önceki"), onClick = { step(-1) }) { PIcon("back", T.text, 20.dp) }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
            if (n <= 12) repeat(n) { Box(Modifier.size(6.dp).background(if (it == idx) ink else T.sub.copy(alpha = .4f), if (T.material || oem) CircleShape else RoundedCornerShape(0.dp))) }
            else PkNote("${idx + 1}/$n")
        }
        PkTap(tr("Next", "Sonraki"), onClick = { step(1) }) { PIcon("back", T.text, 20.dp, Modifier.graphicsLayer { rotationZ = 180f }) }
    }
}

@Composable
private fun OfferFront(c: TtOffer, idx: Int, n: Int) {
    val o = c.o
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val prime = PRIME.containsMatchIn(c.group) || PRIME.containsMatchIn(titleOf(o))
            PkNote(if (prime) tr("Privilege", "Ayrıcalık") else tr("Campaign", "Kampanya"), Modifier.weight(1f))
            Text(if (c.paid) tr("Paid", "Ücretli") else tr("Offer", "Teklif"), color = if (c.paid) pkBad else T.sub, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            PkNote("  ${idx + 1}/$n")
        }
        imageOf(o)?.let { u -> AsyncImage(u, null, Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(if (T.material || oem) 14.dp else 0.dp)), contentScale = ContentScale.Crop) }
        o.str("upperTitle").takeIf { it.isNotEmpty() && it != titleOf(o) }?.let { PkNote(plain(it)) }
        Text(titleOf(o), color = T.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 3, overflow = TextOverflow.Ellipsis)
        plain(o.str("subTitle").ifEmpty { o.str("description") }).takeIf { it.isNotEmpty() }?.let { Text(it, color = T.sub, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis) }
        Box(Modifier.weight(1f))
        plain(o.str("priceDescription").ifEmpty { o.str("price") }).takeIf { it.isNotEmpty() }?.let { Text(money(it), color = T.text, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
        Row(verticalAlignment = Alignment.CenterVertically) { PIcon("info", T.sub, 16.dp); PkNote("  " + tr("Details", "Ayrıntılar")) }
    }
}

@Composable
private fun OfferBack(c: TtOffer) {
    val rows = remember(c) { details(c.o) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(titleOf(c.o), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        if (rows.isEmpty()) PkNote(tr("No details", "Ayrıntı yok"))
        rows.forEach { (k, v) -> Column { PkNote(k); Text(v, color = T.text, fontSize = 13.sp) } }
        PkNote(if (c.paid) tr("Paid: only shown here, nothing is bought.", "Ücretli: burada yalnızca gösterilir, satın alınmaz.") else tr("Only shown here.", "Burada yalnızca gösterilir."), color = if (c.paid) pkBad else T.sub)
    }
}
