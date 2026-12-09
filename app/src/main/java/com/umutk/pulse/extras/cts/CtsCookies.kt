package com.umutk.pulse.extras.cts

import android.webkit.CookieManager
import android.webkit.WebView

/**
 * Cookies of Circle to Search's result pages are kept between searches, so a "accept cookies" banner or a "verify you are human" check that
 * was answered once is not asked again every time (the jar used to be emptied on each opening).
 *
 * Only Google's own sign-in / tracking cookies are dropped at the start of a search (a trust-flagged Google jar broke Lens); its consent
 * cookies (SOCS, CONSENT) and its "not a robot" pass stay, and a consent answer ("reject all") is set for the Google domains so the
 * "Before you continue" page never shows.
 */
object CtsCookies {
    /** "Reject all" consent: Google's current SOCS value and the older CONSENT one. */
    private const val SOCS = "CAESHAgBEhJnd3NfMjAyMzA4MTAtMF9SQzIaAmVuIAEaBgiAo_CmBg"
    private const val CONSENT = "PENDING+987"
    private val GOOGLE = listOf("google.com", "google.com.tr", "google.de", "google.co.uk", "google.fr", "google.it", "google.es", "google.nl", "google.pl", "google.com.br", "google.co.in", "google.ru", "google.ca", "google.com.au")
    /** Google cookies that are kept: the consent answer, the language / region choice and the passed "unusual traffic" check. */
    private val KEEP = setOf("SOCS", "CONSENT", "GOOGLE_ABUSE_EXEMPTION", "AEC")
    /** The signed-in session, kept when the user signed in to Google from Circle to Search's settings. */
    private val SESSION = setOf("SID", "HSID", "SSID", "APISID", "SAPISID", "NID", "SIDCC", "LSID", "OSID", "ACCOUNT_CHOOSER")
    private fun session(n: String) = n in SESSION || (n.startsWith("__Secure-") && (n.contains("PSID") || n.contains("PAPISID") || n.contains("OSID"))) || n.startsWith("__Host-")

    /** At the start of a search: cookies on, Google's session cookies out, consent in. Other sites keep everything (their banners stay answered). */
    fun prepare(keepLogin: Boolean = false) {
        val cm = runCatching { CookieManager.getInstance() }.getOrNull() ?: return
        runCatching { cm.setAcceptCookie(true) }
        for (d in GOOGLE) {
            val url = "https://www.$d/"
            val names = cm.getCookie(url)?.split(';')?.map { it.substringBefore('=').trim() }?.filter { it.isNotEmpty() }.orEmpty()
            for (n in names) if (n !in KEEP && !n.startsWith("__Secure-ENID") && !(keepLogin && session(n))) {
                // expired for both the host and the whole domain (a cookie is stored under one of them)
                runCatching { cm.setCookie(url, "$n=; Max-Age=0; Path=/") }
                runCatching { cm.setCookie(url, "$n=; Max-Age=0; Path=/; Domain=.$d") }
                runCatching { cm.setCookie(url, "$n=; Max-Age=0; Path=/; Domain=.$d; Secure") }
            }
            runCatching { cm.setCookie(url, "SOCS=$SOCS; Domain=.$d; Path=/; Max-Age=34190000; Secure; SameSite=Lax") }
            runCatching { cm.setCookie(url, "CONSENT=$CONSENT; Domain=.$d; Path=/; Max-Age=34190000; Secure; SameSite=None") }
        }
        // YouTube shares Google's consent page
        runCatching { cm.setCookie("https://www.youtube.com/", "SOCS=$SOCS; Domain=.youtube.com; Path=/; Max-Age=34190000; Secure") }
        runCatching { cm.flush() }
    }

    /** The YTXTube account's Google sign-in cookies (written by YTXTube, encrypted in the app's own storage), put on the Google domains. True when there was one. */
    fun importYtx(c: android.content.Context): Boolean {
        val raw = runCatching { com.umutk.pulse.extras.ytx.SecureStore(c, "google_session", multiProcess = true).get("cookies") }.getOrNull().orEmpty()
        if (raw.isBlank()) return false
        val cm = runCatching { CookieManager.getInstance() }.getOrNull() ?: return false
        for (d in GOOGLE + listOf("accounts.google.com")) {
            val host = if (d.startsWith("accounts.")) "https://$d/" else "https://www.$d/"
            val dom = d.removePrefix("accounts.")
            raw.split(';').map { it.trim() }.filter { '=' in it }.forEach { pair ->
                val secure = pair.startsWith("__Secure-") || pair.startsWith("SAPISID") || pair.startsWith("SSID")
                runCatching { cm.setCookie(host, "$pair; Domain=.$dom; Path=/; Max-Age=34190000" + if (secure) "; Secure" else "") }
            }
        }
        runCatching { cm.flush() }
        return true
    }

    /** Every result WebView: first- and third-party cookies on (a consent stored by a framework's own domain then counts on the page too). */
    fun attach(view: WebView) {
        runCatching {
            val cm = CookieManager.getInstance()
            cm.setAcceptCookie(true)
            cm.setAcceptThirdPartyCookies(view, true)
        }
    }

    /** Signing out: every Google cookie goes (the consent is set again by the next search). */
    fun signOut() {
        val cm = runCatching { CookieManager.getInstance() }.getOrNull() ?: return
        for (d in GOOGLE + listOf("accounts.google.com", "youtube.com")) {
            val url = "https://www.$d/".replace("www.accounts.", "accounts.")
            val names = cm.getCookie(url)?.split(';')?.map { it.substringBefore('=').trim() }?.filter { it.isNotEmpty() }.orEmpty()
            for (n in names) {
                runCatching { cm.setCookie(url, "$n=; Max-Age=0; Path=/") }
                runCatching { cm.setCookie(url, "$n=; Max-Age=0; Path=/; Domain=.${d.removePrefix("accounts.")}") }
                runCatching { cm.setCookie(url, "$n=; Max-Age=0; Path=/; Domain=.${d.removePrefix("accounts.")}; Secure") }
            }
        }
        runCatching { cm.flush() }
    }

    /** Writes the jar to disk (when a page finished and when the search closes), so an answered banner survives the app being stopped. */
    fun flush() { runCatching { CookieManager.getInstance().flush() } }
}
