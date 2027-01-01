package com.umutk.pulse.extras.keyboard

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.text.InputType
import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.R
import com.umutk.pulse.tr
import com.umutk.pulse.features.AuthPrefs
import com.umutk.pulse.features.AuthStore
import com.umutk.pulse.features.Totp
import com.umutk.pulse.features.VItem
import com.umutk.pulse.features.VaultStore
import com.umutk.pulse.features.VaultTotp

/** One thing the vault offers for the box: [text] is what a tap writes; null opens the vault's own list. */
internal class VaultChip(val title: String, val sub: String, val icon: String, val text: String?, val pic: android.graphics.Bitmap? = null)

/**
 * The Pulse vault in the keyboard's bar, on its own: it needs no autofill service, so it stands next to the chips of the phone's password manager (Samsung Pass, Google …)
 * and both are used at once.
 */
internal object KbVault {
    const val NONE = 0; const val USER = 1; const val PASS = 2; const val CODE = 3

    private val CODE_WORDS = listOf("otp", "one-time", "one time", "verification", "doğrulama", "dogrulama", "sms", "tek kullanım", "tek kullanim", "2fa", "authenticator", "onay kod", "güvenlik kod", "security code")

    /** What the box asks for, by its kind and by what the app says about it. */
    fun box(i: EditorInfo): Int {
        val cls = i.inputType and InputType.TYPE_MASK_CLASS; val v = i.inputType and InputType.TYPE_MASK_VARIATION
        val label = (i.hintText?.toString().orEmpty() + " " + i.label?.toString().orEmpty() + " " + i.privateImeOptions.orEmpty()).lowercase()
        if (CODE_WORDS.any { it in label }) return CODE
        val pass = (cls == InputType.TYPE_CLASS_TEXT && v in setOf(InputType.TYPE_TEXT_VARIATION_PASSWORD, InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD, InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)) || (cls == InputType.TYPE_CLASS_NUMBER && v == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
        if (pass || (cls == InputType.TYPE_CLASS_TEXT && listOf("password", "passwd", "şifre", "sifre", "parola").any { it in label })) return PASS
        if (cls == InputType.TYPE_CLASS_TEXT && listOf("username", "user name", "kullanıcı", "kullanici", "login", "tc kimlik", "kimlik no").any { it in label }) return USER
        if (cls == InputType.TYPE_CLASS_TEXT && v == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS) return USER
        return if (cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE) (if (listOf("kimlik", "öğrenci", "ogrenci", "student", "user", "kullanıcı").any { it in label }) USER else NONE) else NONE
    }

    private var browsers: Set<String>? = null
    /** Every app that opens web pages, the person's own browser too: the phone is asked, no fixed list. */
    fun isBrowser(c: Context, pkg: String?): Boolean {
        val b = browsers ?: runCatching {
            val i = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com/")).addCategory(Intent.CATEGORY_BROWSABLE)
            c.packageManager.queryIntentActivities(i, if (android.os.Build.VERSION.SDK_INT >= 23) android.content.pm.PackageManager.MATCH_ALL else 0).map { it.activityInfo.packageName }.toSet()
        }.getOrDefault(emptySet()).also { browsers = it }
        return pkg != null && pkg in b
    }

    private class Page(val pkg: String, val domain: String?, val items: List<VItem>, val at: Long, /** Read from the address bar, not told by the autofill service. */ val bar: Boolean = false)
    @Volatile private var page: Page? = null
    /** The keyboard's bar is drawn again when the page in front turned out to have logins. */
    @Volatile var onPage: (() -> Unit)? = null
    /** Told by Pulse's autofill service: the site of the form in front and the logins that fit it. */
    fun page(pkg: String?, domain: String?, items: List<VItem>) { page = pkg?.let { Page(it, domain, items, SystemClock.elapsedRealtime()) }; onPage?.invoke() }
    /** A box of a browser has the keyboard: the site in its address bar says which logins fit. Not for the main thread. */
    fun lookAtBar(c: Context, pkg: String) {
        // what the autofill service said of this page stands, when it had something
        if (now(pkg)?.let { !it.bar && it.items.isNotEmpty() } == true) return
        val d = KbSite.read(pkg)
        if (d == null) { if (page?.bar == true) { page = null; onPage?.invoke() }; return }
        val was = now(pkg)
        if (was != null && was.domain == d && was.items.isNotEmpty()) return
        val items = VaultStore.matches(c, pkg, d)
        items.forEach { runCatching { com.umutk.pulse.features.VaultIcons.fetch(c, it) } }
        page = Page(pkg, d, items, SystemClock.elapsedRealtime(), true); onPage?.invoke()
    }
    /** Another box: a site read from the bar is read again, the page may have changed. */
    fun forgetBar() { if (page?.bar == true) page = null }
    private fun now(pkg: String?) = page?.takeIf { it.pkg == pkg && SystemClock.elapsedRealtime() - it.at < 5 * 60_000L }
    fun pageItems(pkg: String?): List<VItem> = now(pkg)?.items.orEmpty()
    fun pageSite(pkg: String?): String = now(pkg)?.domain.orEmpty()

    /** The login used last: its code is the one the next page asks for. */
    private var last: Pair<String, Long>? = null
    fun used(id: String) { last = id to SystemClock.elapsedRealtime() }

    fun chips(c: Context, i: EditorInfo, before: String, hint: List<VItem>): List<VaultChip> {
        val kind = box(i)
        if (kind == NONE) return emptyList()
        val all = VaultStore.all(c)
        val own = (VaultStore.matches(c, i.packageName, null) + hint).distinctBy { it.id }
        val web = isBrowser(c, i.packageName)
        val locked = AuthPrefs.biometric(c) && SystemClock.elapsedRealtime() > openUntil
        if (kind == CODE) {
            val recent = last?.takeIf { SystemClock.elapsedRealtime() - it.second < 300_000 }?.first
            val fit = (all.filter { it.id == recent } + own).filter { it.totp.isNotBlank() }.distinctBy { it.id }
            val now = System.currentTimeMillis() / 1000
            val codes = fit.mapNotNull { v -> VaultTotp.code(v.totp, now)?.let { v.name.ifBlank { v.user } to it } }.toMutableList()
            if (codes.isEmpty()) {
                // the Authenticator's accounts, by the name of the app in front or of the login used last
                val names = listOfNotNull(runCatching { c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(i.packageName, 0)).toString() }.getOrNull().takeIf { !web }, all.firstOrNull { it.id == recent }?.name).filter { it.length > 2 }
                AuthStore.load(c).filter { a -> names.any { it.contains(a.issuer.ifBlank { a.name }, true) || a.issuer.contains(it, true) } }.forEach { a ->
                    runCatching { Totp.code(Totp.base32Decode(a.secret), now, a.digits, a.period, a.algo) }.getOrNull()?.let { codes.add(a.issuer.ifBlank { a.name } to it) }
                }
            }
            if (before.isNotEmpty()) return emptyList()
            return if (locked && codes.isNotEmpty()) listOf(VaultChip("Pulse", "", "lock", "")) else codes.take(3).map { VaultChip(it.second, it.first, "timer", it.second) }
        }
        if (kind == PASS && before.isNotEmpty()) return emptyList()
        val fit = own.filter { before.isEmpty() || it.user.startsWith(before, true) && !it.user.equals(before, true) }.distinctBy { it.user + "\n" + it.pass }.take(12)
        val chips = if (locked) (if (fit.isEmpty() && !web) emptyList() else listOf(VaultChip("Pulse", fit.firstOrNull()?.user.orEmpty(), "lock", "")))
            else fit.map { VaultChip(it.user.ifBlank { it.name }, if (kind == PASS) "••••••" else it.name, "key", if (kind == PASS) it.pass else it.user, runCatching { com.umutk.pulse.features.VaultIcons.kept(c, it) }.getOrNull() ?: com.umutk.pulse.features.VaultIcons.letter(it)) }
        if (!web || locked || chips.isNotEmpty()) return chips
        // a page with no login of its own: the user names used most (never a password: nobody can say it belongs here), and the key that opens the whole list
        val logins = all.filter { it.type == 1 }
        val names = if (kind != USER) emptyList() else logins.map { it.user.trim() }.filter { it.isNotEmpty() && (before.isEmpty() || it.startsWith(before, true) && !it.equals(before, true)) }
            .groupingBy { it.lowercase() }.eachCount().entries.sortedByDescending { it.value }.take(3).map { e -> logins.first { it.user.trim().equals(e.key, true) }.user.trim() }.map { VaultChip(it, "", "key", it) }
        return if (before.isEmpty() && logins.isNotEmpty()) names + VaultChip("", "", "key", null) else names
    }

    /** After the lock was answered the vault stays open for a moment. */
    @Volatile var openUntil = 0L
    /** The lock was answered for a page the keyboard does not know: the vault's list opens by itself then, with no second tap. */
    @Volatile var openList = false
}

/** The phone's lock (face, finger, PIN) in front of the vault's chips; the box behind it has the keyboard again when it closes. */
class KbUnlockActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        com.umutk.pulse.features.askSystemLock(this, { KbVault.openUntil = SystemClock.elapsedRealtime() + 60_000; KbVault.openList = intent.getBooleanExtra("list", false); finish() }, { finish() })
    }
}

@Composable
internal fun VaultChipView(v: VaultChip, th: KbTheme, onClick: () -> Unit) {
    Row(androidx.compose.ui.Modifier.clip(RoundedCornerShape(20.dp)).background(lerp(th.key, Color(0xFF808080), .07f)).clickable(onClick = onClick).height(38.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        if (v.pic != null) androidx.compose.foundation.Image(v.pic.asImageBitmap(), null, Modifier.size(20.dp).clip(RoundedCornerShape(5.dp)))
        else com.umutk.pulse.extras.ucuzbul.PkIcon(when (v.icon) { "lock" -> R.drawable.vault_ic_lock; "timer" -> R.drawable.vault_ic_timer; else -> R.drawable.vault_ic_key }, th.text, 18.dp)
        if (v.title.isNotEmpty()) Column(Modifier.widthIn(max = 190.dp)) {
            Text(v.title, color = th.text, fontSize = 13.sp, lineHeight = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (v.sub.isNotBlank()) Text(v.sub, color = th.sub, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
