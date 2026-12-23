package com.umutk.pulse.extras.keyboard

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.RemoteInput
import com.umutk.pulse.features.AuthPrefs
import com.umutk.pulse.features.VItem
import com.umutk.pulse.features.VaultStore
import com.umutk.pulse.tr

/**
 * "Save this login?" asked by the keyboard itself, with no autofill service: the user name typed before and the password just typed in an app or a web page.
 * The offer is a bar on top of the keys (no notification): it waits ten minutes, so it is there when the keyboard comes up again after the page moved on. The password is kept in memory only until the answer.
 */
object LoginSaver {
    private class Offer(val pkg: String, val label: String, val user: String, val pass: String, val browser: Boolean, val update: String?, val site: String = "")
    private val offers = HashMap<Int, Offer>()
    /** What the bar above the keys asks: shown while it is not older than ten minutes. */
    class Pending(val id: Int, val label: String, val user: String, val update: Boolean, val at: Long = android.os.SystemClock.uptimeMillis())
    var pending by mutableStateOf<Pending?>(null)
        private set
    fun live(): Pending? = pending?.takeIf { android.os.SystemClock.uptimeMillis() - it.at < 10 * 60_000L }
    private var lastUser = ""; private var lastUserPkg = ""; private var lastUserAt = 0L
    private var lastKey = ""; private var lastKeyAt = 0L

    private val browsers = setOf("com.android.chrome", "com.sec.android.app.sbrowser", "org.mozilla.firefox", "org.mozilla.firefox_beta", "com.brave.browser", "com.microsoft.emmx", "com.opera.browser", "com.opera.mini.native", "com.vivaldi.browser", "com.duckduckgo.mobile.android", "org.chromium.chrome", "com.kiwibrowser.browser", "com.google.android.apps.chrome")

    fun rememberUser(pkg: String?, text: String) {
        if (text.length > 120) return
        lastUser = text; lastUserPkg = pkg.orEmpty(); lastUserAt = android.os.SystemClock.uptimeMillis()
    }

    /** A password was typed in [pkg]: asks whether to save it, unless the vault already has this very login. */
    fun offer(c: Context, pkg: String?, pass: String) {
        val p = pkg ?: return
        if (pass.length !in 4..200 || pass.isBlank()) return
        val now = android.os.SystemClock.uptimeMillis()
        val user = if (lastUserPkg == p && now - lastUserAt < 10 * 60_000L) lastUser else ""
        val key = "$p|$user|${pass.hashCode()}"
        if (key == lastKey && now - lastKeyAt < 60_000L) return
        lastKey = key; lastKeyAt = now
        val all = VaultStore.all(c)
        val browser = p in browsers || KbVault.isBrowser(c, p)
        if (all.any { it.type == 1 && it.pass == pass && (user.isEmpty() || it.user == user) }) return
        // the same user name of this app with another password: the offer is to change it
        // Pulse's autofill service knows the page: the login gets its real address, and a known user name there is changed, not doubled
        val site = if (browser) KbVault.pageSite(p) else ""
        val old = if (site.isNotEmpty() && user.isNotEmpty()) VaultStore.matches(c, null, site).firstOrNull { it.user == user }?.id
            else if (!browser && user.isNotEmpty()) all.firstOrNull { it.type == 1 && it.user == user && it.uris.any { u -> VaultStore.packageOf(u) == p } }?.id else null
        val label = runCatching { c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(p, 0)).toString() }.getOrDefault(p)
        val id = (p + user).hashCode()
        offers[id] = Offer(p, label, user, pass, browser, old, site)
        pending = Pending(id, site.ifEmpty { label }, user, old != null)
    }

    /** Saved by someone else (the phone's own autofill window): nothing is left to ask. */
    fun saved(pass: String) { val p = pending ?: return; if (offers[p.id]?.pass == pass) { offers.remove(p.id); pending = null } }

    private var shownAt = 0L
    /** The keyboard is away and the question is still open: it comes up as a small window over the app (a notification when Pulse may not open one). Asked once. */
    fun popup(c: Context) {
        val p = live() ?: return
        if (shownAt == p.at) return
        shownAt = p.at
        val o = offers[p.id] ?: return
        val shown = com.umutk.pulse.Compat.canOverlay(c) && runCatching {
            c.startActivity(Intent(c, LoginSaveActivity::class.java).putExtra("id", p.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)); true
        }.getOrDefault(false)
        if (!shown) post(c, p.id, o)
    }
    internal fun browser(id: Int) = offers[id]?.browser == true
    internal fun site(id: Int) = offers[id]?.site.orEmpty()
    /** The window's answer, with the name and the site as they were left in it. */
    internal fun save(c: Context, id: Int, user: String, site: String) {
        if (pending?.id == id) pending = null
        val o = offers.remove(id) ?: return
        store(c, Offer(o.pkg, o.label, user.trim(), o.pass, o.browser, o.update), site.trim())
    }

    /** The bar's answer: Save puts the login in the vault (a browser's site stays unnamed, it can be set in the vault), No drops it. */
    fun resolve(c: Context, save: Boolean) {
        val p = pending ?: return
        // a saved password behind the screen lock is not changed without it: the window asks for the lock
        if (save && p.update && AuthPrefs.biometric(c)) { runCatching { c.startActivity(Intent(c, LoginSaveActivity::class.java).putExtra("id", p.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }; return }
        pending = null
        val o = offers.remove(p.id) ?: return
        if (!save) return
        store(c, o, o.site)
    }

    private fun post(c: Context, id: Int, o: Offer) {
        val nm = c.getSystemService(NotificationManager::class.java)
        if (android.os.Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel("login_save", com.umutk.pulse.tr("Save logins", "Girişleri kaydet"), NotificationManager.IMPORTANCE_HIGH))
        fun pi(action: String, mutable: Boolean) = PendingIntent.getBroadcast(c, id * 2 + (if (action == ACT_SAVE) 0 else 1), Intent(c, LoginSaveReceiver::class.java).setAction(action).putExtra("id", id),
            PendingIntent.FLAG_UPDATE_CURRENT or (if (mutable && android.os.Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_IMMUTABLE))
        // in a browser the keyboard cannot read the page address: the site is typed in the notification's own box (it can stay empty)
        val save = NotificationCompat.Action.Builder(0, if (o.update != null) tr("Update", "Güncelle") else tr("Save", "Kaydet"), pi(ACT_SAVE, o.browser))
            .also { b -> if (o.browser) b.addRemoteInput(RemoteInput.Builder("site").setLabel(tr("Site (e.g. example.com)", "Site (örn. ornek.com)")).build()) }.build()
        val n = NotificationCompat.Builder(c, "login_save").setSmallIcon(com.umutk.pulse.R.drawable.vault_ic_lock)
            .setContentTitle(if (o.update != null) tr("Update the saved password?", "Kayıtlı şifre güncellensin mi?") else tr("Save this login?", "Bu giriş kaydedilsin mi?"))
            .setContentText(listOf(o.label, o.user).filter { it.isNotBlank() }.joinToString(" · "))
            .setAutoCancel(true).setTimeoutAfter(10 * 60_000L).setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(save).addAction(0, tr("No", "Hayır"), pi(ACT_NO, false)).build()
        nm.notify(id, n)
    }

    internal const val ACT_SAVE = "com.umutk.pulse.LOGIN_SAVE"
    internal const val ACT_NO = "com.umutk.pulse.LOGIN_NO"

    internal fun answer(c: Context, intent: Intent) {
        val id = intent.getIntExtra("id", 0)
        val o = offers.remove(id)
        if (pending?.id == id) pending = null
        c.getSystemService(NotificationManager::class.java).cancel(id)
        if (o == null || intent.action != ACT_SAVE) return
        val site = RemoteInput.getResultsFromIntent(intent)?.getCharSequence("site")?.toString()?.trim().orEmpty()
        store(c, o, site.ifEmpty { o.site })
    }

    private fun store(c: Context, o: Offer, site: String) {
        val host = site.takeIf { it.isNotEmpty() }?.let { VaultStore.hostOf(it) }
        val uri = when { !o.browser -> "androidapp://${o.pkg}"; host != null -> "https://$host"; else -> "https://web-login" }
        val old = o.update?.let { oid -> VaultStore.all(c).firstOrNull { it.id == oid } }
        if (old != null) { old.pass = o.pass; VaultStore.upsert(c, old) }
        else VaultStore.upsert(c, VItem(name = host ?: o.label, user = o.user, pass = o.pass, uris = listOf(uri)))
        android.widget.Toast.makeText(c, tr("Saved: Pulse > Passwords", "Kaydedildi: Pulse > Şifreler"), android.widget.Toast.LENGTH_SHORT).show()
    }
}

class LoginSaveReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) = LoginSaver.answer(c.applicationContext, i)
}
