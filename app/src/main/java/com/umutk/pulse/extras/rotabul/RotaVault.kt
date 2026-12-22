package com.umutk.pulse.extras.rotabul

import android.annotation.TargetApi
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The vault on this phone: AES-GCM with a key that lives in the Android Keystore and never leaves it. A card number is kept encrypted, its CVV is never kept.
 * There is no fallback: where the Keystore cannot be used (Android 5, a broken Keystore) [seal] gives null and the caller writes nothing.
 */
object Vault {
    private const val ALIAS = "pulse_rotabul_vault"
    private const val MODE = "AES/GCM/NoPadding"
    val supported: Boolean get() = Build.VERSION.SDK_INT >= 23

    @TargetApi(23)
    @Synchronized
    private fun key(create: Boolean): SecretKey? {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        if (!create) return null
        val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        kg.init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
        return kg.generateKey()
    }

    /** One length byte, the IV, the encrypted bytes; null when it could not be encrypted. */
    fun seal(plain: ByteArray): ByteArray? = if (!supported) null else runCatching {
        val c = Cipher.getInstance(MODE); c.init(Cipher.ENCRYPT_MODE, key(true)!!)
        val iv = c.iv
        byteArrayOf(iv.size.toByte()) + iv + c.doFinal(plain)
    }.getOrNull()

    fun open(data: ByteArray): ByteArray? = if (!supported) null else runCatching {
        val n = data[0].toInt()
        val c = Cipher.getInstance(MODE); c.init(Cipher.DECRYPT_MODE, key(false)!!, GCMParameterSpec(128, data, 1, n))
        c.doFinal(data, 1 + n, data.size - 1 - n)
    }.getOrNull()

    fun enc(s: String): String? = seal(s.toByteArray())?.let { Base64.encodeToString(it, Base64.NO_WRAP) }
    fun dec(s: String): String? = runCatching { open(Base64.decode(s, Base64.NO_WRAP))?.let { String(it) } }.getOrNull()
}

/** The boarding pass pictures of the tickets: a copy small enough to open fast, encrypted like the records. */
object TicketPics {
    private fun dir(c: Context) = File(c.filesDir, "rotabul").apply { mkdirs() }

    /** Stores the picked picture and gives its path; null when it is no picture or could not be encrypted. */
    fun put(c: Context, id: Long, uri: Uri): String? = runCatching {
        val raw = c.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, o)
        if (o.outWidth <= 0) return null
        var ss = 1; while (maxOf(o.outWidth, o.outHeight) / ss > 2400) ss *= 2
        val b = BitmapFactory.decodeByteArray(raw, 0, raw.size, BitmapFactory.Options().apply { inSampleSize = ss }) ?: return null
        val out = java.io.ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.JPEG, 92, out); b.recycle()
        val sealed = Vault.seal(out.toByteArray()) ?: return null
        val f = File(dir(c), "t_${id}_${System.currentTimeMillis()}.enc"); f.writeBytes(sealed); f.absolutePath
    }.getOrNull()

    fun load(path: String): ImageBitmap? = runCatching { Vault.open(File(path).readBytes())?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }.getOrNull()
    fun delete(path: String) { if (path.isNotEmpty()) runCatching { File(path).delete() } }

    /** Pictures no ticket points to (a new one was picked and the ticket was not saved). */
    fun sweep(c: Context) { val used = Store.tickets.map { it.image }.toSet(); dir(c).listFiles()?.forEach { if (it.absolutePath !in used) it.delete() } }
}

/** A payment card: the number is encrypted on its own too, so the list in memory does not hold it. */
data class PayCard(val id: Long = System.currentTimeMillis(), val label: String = "", val holder: String = "", val numEnc: String = "", val last4: String = "", val exp: String = "") {
    fun json(): JSONObject = JSONObject().put("id", id).put("l", label).put("h", holder).put("n", numEnc).put("4", last4).put("e", exp)
    companion object { fun of(o: JSONObject) = PayCard(o.optLong("id"), o.optString("l"), o.optString("h"), o.optString("n"), o.optString("4"), o.optString("e")) }
}

object Cards {
    fun luhn(n: String): Boolean {
        val d = n.filter { it.isDigit() }; if (d.length !in 13..19) return false
        var sum = 0; var alt = false
        for (i in d.indices.reversed()) { var x = d[i] - '0'; if (alt) { x *= 2; if (x > 9) x -= 9 }; sum += x; alt = !alt }
        return sum % 10 == 0
    }
    fun brand(n: String) = when {
        n.startsWith("4") -> "Visa"
        (n.take(2).toIntOrNull() ?: 0) in 51..55 || (n.take(4).toIntOrNull() ?: 0) in 2221..2720 -> "Mastercard"
        n.startsWith("9792") -> "Troy"; n.startsWith("34") || n.startsWith("37") -> "Amex"; else -> com.umutk.pulse.tr("Card", "Kart")
    }

    /** Fills the card fields of the payment page (only the page's own fields; the bank's frames are out of reach). */
    fun fillJs(num: String, holder: String, exp: String, cvv: String): String {
        val mm = exp.substringBefore('/').padStart(2, '0'); val yy = exp.substringAfter('/').takeLast(2)
        val o = JSONObject().put("num", num).put("name", holder).put("mm", mm).put("yy", yy).put("cvv", cvv)
        return """(function(c){function set(el,v){try{Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set.call(el,v);}catch(e){el.value=v;}
['input','change','blur'].forEach(function(t){el.dispatchEvent(new Event(t,{bubbles:true}));});return true;}
var n=0;document.querySelectorAll('input').forEach(function(el){if(el.type=='hidden'||el.type=='checkbox'||el.type=='radio')return;
var k=((el.name||'')+' '+(el.id||'')+' '+(el.placeholder||'')+' '+(el.getAttribute('autocomplete')||'')+' '+(el.getAttribute('aria-label')||'')+' '+(el.getAttribute('data-testid')||'')).toLowerCase();
var v=null;
if(/cc-number|cardnumber|card.?num|card.?no|kart.?no|kart.?num|pan(\W|$)/.test(k))v=c.num;
else if(/cc-csc|cvv|cvc|cvn|güvenlik kod|security.?code/.test(k))v=c.cvv;
else if(/cc-exp-month|exp.?month|expiry.?month|son.?kullanma.?ay|(^|\W)ay(\W|$)|month/.test(k))v=c.mm;
else if(/cc-exp-year|exp.?year|expiry.?year|son.?kullanma.?y[iı]l|y[iı]l|year/.test(k))v=(el.maxLength==4?'20'+c.yy:c.yy);
else if(/cc-exp|expir|son.?kullanma|valid|mm.?yy|aa.?yy/.test(k))v=c.mm+'/'+c.yy;
else if(/cc-name|card.?holder|kart.?sahib|name.?on.?card|holder|kart üzerindeki/.test(k))v=c.name;
if(v&&set(el,v))n++;});
document.querySelectorAll('select').forEach(function(s){var k=((s.name||'')+' '+(s.id||'')).toLowerCase();var want=null;
if(/month|(^|\W)ay|exp.?m/.test(k))want=[c.mm,String(parseInt(c.mm,10))];else if(/year|y[iı]l|exp.?y/.test(k))want=[c.yy,'20'+c.yy];if(!want)return;
for(var i=0;i<s.options.length;i++){var t=(s.options[i].value+' '+s.options[i].text).trim();if(want.some(function(w){return s.options[i].value==w||s.options[i].text.trim()==w;})){s.selectedIndex=i;s.dispatchEvent(new Event('change',{bubbles:true}));n++;break;}}});
var fr=document.querySelectorAll('iframe').length;return JSON.stringify({n:n,f:fr});})($o)"""
    }
}
