package com.umutk.pulse.extras.tcmini

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PulsePick
import com.umutk.pulse.T
import com.umutk.pulse.extras.ucuzbul.PkChoice
import com.umutk.pulse.extras.ucuzbul.PkEmpty
import com.umutk.pulse.extras.ucuzbul.PkField
import com.umutk.pulse.extras.ucuzbul.PkRow
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The user's own museum card on this phone: the code of the card as their account, their card or their picture gives it. No code is made up. */
internal object MuseumPass {
    class Pass(val text: String, val format: BarcodeFormat)

    val FORMATS = listOf(BarcodeFormat.QR_CODE, BarcodeFormat.CODE_128, BarcodeFormat.DATA_MATRIX, BarcodeFormat.AZTEC, BarcodeFormat.PDF_417, BarcodeFormat.CODE_39, BarcodeFormat.EAN_13)
    private fun sp(c: Context) = c.getSharedPreferences("tcmini_muze", 0)

    fun get(c: Context): Pass? { val t = sp(c).getString("pass", null) ?: return null; return Pass(t, runCatching { BarcodeFormat.valueOf(sp(c).getString("passKind", "")!!) }.getOrDefault(BarcodeFormat.QR_CODE)) }
    fun put(c: Context, p: Pass?) { if (p == null) sp(c).edit().remove("pass").remove("passKind").apply() else sp(c).edit().putString("pass", p.text).putString("passKind", p.format.name).apply() }

    /** The code in a picture; null when there is none. */
    fun read(b: Bitmap): Pass? = runCatching {
        val px = IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }
        com.umutk.pulse.extras.cts.utils.QrScanner.decodeLuma(com.google.zxing.RGBLuminanceSource(b.width, b.height, px), deep = true, strict = false)
    }.getOrNull()?.let { r -> r.text?.takeIf { it.isNotBlank() }?.let { Pass(it, r.barcodeFormat ?: BarcodeFormat.QR_CODE) } }

    fun read(c: Context, u: Uri): Pass? = runCatching {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        c.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, o) }
        var s = 1
        while (o.outWidth / s > 1800 || o.outHeight / s > 1800) s *= 2
        c.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) }
    }.getOrNull()?.let { read(it) }

    /** The code drawn again, sharp at any size: one point for each square. */
    fun draw(p: Pass): Bitmap? = runCatching {
        val flat = p.format in setOf(BarcodeFormat.CODE_128, BarcodeFormat.CODE_39, BarcodeFormat.EAN_13)
        val m = com.google.zxing.MultiFormatWriter().encode(p.text, p.format, if (flat) 900 else if (p.format == BarcodeFormat.PDF_417) 900 else 720, if (flat) 260 else if (p.format == BarcodeFormat.PDF_417) 320 else 720, mapOf(com.google.zxing.EncodeHintType.MARGIN to 1))
        val px = IntArray(m.width * m.height) { i -> if (m.get(i % m.width, i / m.width)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() }
        Bitmap.createBitmap(px, m.width, m.height, Bitmap.Config.ARGB_8888)
    }.getOrNull()

    /** The code on the page of the museums' account that is open now. */
    fun fromPage(m: TcModel, quiet: Boolean = false) = m.web.picture(SHOT_JS) { b ->
        m.act {
            val p = b?.let { x -> withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(x, 0, x.size)?.let { read(it) } } }
            if (p != null) { put(m.app, p); m.toast(tr("The card is ready", "Kart hazır")); m.go("museumCard", "MüzeKart") }
            else if (!quiet) m.toast(tr("There is no code on this page", "Bu sayfada kod yok"))
        }
    }

    /** The account's own page of the card, then its code. */
    fun account(m: TcModel) = m.portal.open(Muze.ROOT + "/", name = "MüzeKart", step = listOf("kartlarım", "müzekartlarım", "müzekart'ım", "hesabım", "profilim", "üyelik bilgilerim", "giriş yap"))
}

/** The museum card at the gate: its code large on white, the screen at its brightest. */
@Composable
internal fun CardPage(m: TcModel) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var pass by remember { mutableStateOf(MuseumPass.get(ctx)) }
    var finder by remember { mutableStateOf(false) }
    var kinds by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf("") }
    fun keep(p: MuseumPass.Pass?) { MuseumPass.put(ctx, p); pass = p }
    fun of(t: String) = MuseumPass.Pass(t, if (t.length in 6..24 && t.all { it.isDigit() }) BarcodeFormat.CODE_128 else BarcodeFormat.QR_CODE)
    val photo = rememberLauncherForActivityResult(PulsePick.GetContent()) { u ->
        if (u != null) scope.launch { val p = withContext(Dispatchers.IO) { MuseumPass.read(ctx, u) }; if (p != null) keep(p) else m.toast(tr("No code in the picture", "Resimde kod yok")) }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) finder = true }
    val now = pass
    val code by produceState<Bitmap?>(null, now) { value = now?.let { withContext(Dispatchers.Default) { MuseumPass.draw(it) } } }
    if (now != null) DisposableEffect(Unit) {
        var c: Context? = ctx
        while (c is ContextWrapper && c !is Activity) c = c.baseContext
        val w = (c as? Activity)?.window
        val old = w?.attributes?.screenBrightness ?: -1f
        fun light(v: Float) { w?.let { x -> x.attributes = x.attributes.apply { screenBrightness = v } } }
        light(1f)
        onDispose { light(old) }
    }
    Page {
        if (now != null) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(if (T.material) 20.dp else T.radius.coerceAtMost(8.dp))).background(Color.White).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("MüzeKart", color = Color.Black, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (m.store.name.isNotEmpty()) Text(m.store.name, color = Color(0xFF444444), fontSize = 13.sp)
            }
            code?.let { b -> Image(b.asImageBitmap(), null, Modifier.fillMaxWidth(if (b.width > b.height * 1.5f) 1f else .86f).aspectRatio(b.width / b.height.toFloat()), contentScale = ContentScale.Fit, filterQuality = FilterQuality.None) }
            Text(now.text.take(64), color = Color.Black, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
        } else PkEmpty(tr("No card yet", "Kart yok"))
        PCard {
            PkRow("download", tr("From my museum account", "Müze hesabımdan al")) { MuseumPass.account(m) }
            PkRow("camera", tr("Scan the card", "Kartı okut")) { camera.launch(android.Manifest.permission.CAMERA) }
            PkRow("photos", tr("From a picture", "Resimden al")) { photo.launch("image/*") }
            if (now != null) {
                PkRow("scan", tr("Kind of code", "Kod türü"), now.format.name.replace('_', ' ')) { kinds = true }
                PkRow("delete", tr("Remove the card", "Kartı kaldır")) { m.ask = TcAsk(tr("Remove the card from this phone?", "Kart bu telefondan kaldırılsın mı?"), tr("Remove", "Kaldır")) { keep(null) } }
            }
        }
        if (now == null) PCard {
            PkField(typed, { typed = it }, tr("Card number", "Kart numarası"), Modifier.fillMaxWidth(), KeyboardType.Number, ime = ImeAction.Done) { if (typed.isNotBlank()) keep(of(typed.trim())) }
            PButton(tr("Make the barcode", "Barkodu oluştur"), Modifier.fillMaxWidth().padding(top = 8.dp)) { if (typed.isNotBlank()) keep(of(typed.trim())) }
        }
        if (now == null) PButton(tr("Get a card", "Kart al"), Modifier.fillMaxWidth()) { m.portal.open(Muze.ROOT + "/MuseumPass", name = "MüzeKart") }
    }
    if (finder) com.umutk.pulse.features.QrScanDialog({ t -> finder = false; if (t.isNotBlank()) keep(of(t)) }, onClose = { finder = false })
    if (kinds && now != null) PkChoice(tr("Kind of code", "Kod türü"), MuseumPass.FORMATS.map { it.name.replace('_', ' ') }, MuseumPass.FORMATS.indexOf(now.format), { kinds = false }) { i ->
        val p = MuseumPass.Pass(now.text, MuseumPass.FORMATS[i])
        if (MuseumPass.draw(p) != null) keep(p) else m.toast(tr("The number does not fit this kind", "Numara bu türe uymuyor"))
    }
}
