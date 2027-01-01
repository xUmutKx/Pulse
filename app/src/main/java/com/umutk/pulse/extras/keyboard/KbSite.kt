package com.umutk.pulse.extras.keyboard

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo

/**
 * The site in a browser's address bar, for the vault's suggestions where Pulse is not the phone's autofill service. A keyboard is never told the address of a page; any of
 * Pulse's accessibility services that is switched on can read the bar. Only the browser's own views are looked at, never the page (a page could write another site's name).
 */
internal object KbSite {
    private val IDS = listOf("url_bar", "location_bar_edit_text", "mozac_browser_toolbar_url_view", "omnibarTextInput", "url_field", "address_bar_edit_text", "bro_omnibar_address_title_text", "addressbarEdit", "url", "address", "search_box_text")
    private val HOST = Regex("""^(?:https?://)?(?:[^/\s@]*@)?((?:[a-z0-9\u00a1-\uffff](?:[a-z0-9\u00a1-\uffff-]{0,62}[a-z0-9\u00a1-\uffff])?\.)+[a-z\u00a1-\uffff]{2,24})(?::\d+)?(?:[/?#]\S*)?$""", RegexOption.IGNORE_CASE)

    private fun services(): List<AccessibilityService> = listOfNotNull(com.umutk.pulse.extras.panels.PanelsService.instance, com.umutk.pulse.extras.cts.CircleToSearchAccessibilityService.instance,
        AccessKeyboardService.instance, com.umutk.pulse.applock.LockService.instance)

    fun host(text: CharSequence?): String? = text?.toString()?.trim { it <= ' ' || it == '\u200e' || it == '\u200b' }?.takeIf { it.length in 4..2000 }?.let { HOST.find(it)?.groupValues?.get(1)?.lowercase() }

    /** The host name shown by the browser [pkg], or null. Not for the main thread: the answer comes from the other app. */
    fun read(pkg: String): String? {
        for (s in services()) runCatching {
            val roots = ArrayList<AccessibilityNodeInfo>()
            s.rootInActiveWindow?.takeIf { it.packageName == pkg }?.let { roots.add(it) }
            if (roots.isEmpty()) s.windows.forEach { w -> w.root?.takeIf { it.packageName == pkg }?.let { roots.add(it) } }
            for (r in roots) {
                for (id in IDS) r.findAccessibilityNodeInfosByViewId("$pkg:id/$id")?.forEach { n -> if (!inPage(n)) host(n.text)?.let { return it } }
                walk(r)?.let { return it }
            }
        }
        return null
    }

    private fun page(n: AccessibilityNodeInfo) = n.className?.toString().orEmpty().let { "WebView" in it || "GeckoView" in it }
    private fun inPage(n: AccessibilityNodeInfo): Boolean { var p = n.parent; var k = 0; while (p != null && k++ < 40) { if (page(p)) return true; p = p.parent }; return false }

    /** A browser whose bar has another name: the first line outside the page that is an address and nothing else. */
    private fun walk(root: AccessibilityNodeInfo): String? {
        val until = SystemClock.elapsedRealtime() + 250L
        val q = ArrayDeque<AccessibilityNodeInfo>(); q.add(root); var seen = 0
        while (q.isNotEmpty() && seen++ < 400 && SystemClock.elapsedRealtime() < until) {
            val n = q.removeFirst()
            if (page(n)) continue
            if (n.isVisibleToUser) (host(n.text) ?: host(n.contentDescription))?.let { return it }
            for (i in 0 until n.childCount) n.getChild(i)?.let { q.add(it) }
        }
        return null
    }
}
