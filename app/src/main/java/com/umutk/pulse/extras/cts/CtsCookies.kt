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

    /** At the start of a search: cookies on, Google's session cookies out, consent in. Other sites keep everything (their banners stay answered). */
    fun prepare() {
        val cm = runCatching { CookieManager.getInstance() }.getOrNull() ?: return
        runCatching { cm.setAcceptCookie(true) }
        for (d in GOOGLE) {
            val url = "https://www.$d/"
            val names = cm.getCookie(url)?.split(';')?.map { it.substringBefore('=').trim() }?.filter { it.isNotEmpty() }.orEmpty()
            for (n in names) if (n !in KEEP && !n.startsWith("__Secure-ENID")) {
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

    /** Every result WebView: first- and third-party cookies on (a consent stored by a framework's own domain then counts on the page too). */
    fun attach(view: WebView) {
        runCatching {
            val cm = CookieManager.getInstance()
            cm.setAcceptCookie(true)
            cm.setAcceptThirdPartyCookies(view, true)
        }
    }

    /** Writes the jar to disk (when a page finished and when the search closes), so an answered banner survives the app being stopped. */
    fun flush() { runCatching { CookieManager.getInstance().flush() } }
}
