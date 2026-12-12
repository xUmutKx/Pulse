package com.umutk.pulse.extras.cts

import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

/**
 * The web addresses of the screen behind CTS, read from the app's own text (link targets and written addresses) when CTS opens.
 * An address the app cut on screen ("youtube.com/wat…") is read back whole from here; the picture only holds the cut text.
 */
object CtsScreenLinks {
    @Volatile var links: List<String> = emptyList()
        private set
    private val urlIn = Regex("""(?i)\b(?:https?://|www\.)[^\s<>"'“”]+""")
    private val ellipsis = Regex("""(?:\.{2,}|…)+$""")

    /** Read on its own thread: walking another app's views goes over to that app for every node. */
    fun capture(svc: android.accessibilityservice.AccessibilityService) {
        links = emptyList()
        Thread {
            val out = LinkedHashSet<String>()
            runCatching {
                val roots = runCatching { svc.windows.filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }.mapNotNull { it.root } }.getOrDefault(emptyList())
                    .ifEmpty { listOfNotNull(svc.rootInActiveWindow) }
                var budget = 4000
                fun walk(n: AccessibilityNodeInfo?, depth: Int) {
                    if (n == null || budget-- <= 0 || depth > 80) return
                    val t = n.text
                    if (t is android.text.Spanned) t.getSpans(0, t.length, android.text.style.URLSpan::class.java).forEach { s -> s.url?.takeIf { it.startsWith("http", true) }?.let(out::add) }
                    listOfNotNull(t?.toString(), n.contentDescription?.toString()).forEach { s ->
                        urlIn.findAll(s).forEach { m -> m.value.trimEnd('.', ',', ')', ']', ';', ':', '!', '?').takeIf { !ellipsis.containsMatchIn(m.value) && it.length > 8 }?.let(out::add) }
                    }
                    for (i in 0 until n.childCount) walk(runCatching { n.getChild(i) }.getOrNull(), depth + 1)
                }
                roots.forEach { walk(it, 0) }
            }
            links = out.toList()
        }.apply { isDaemon = true }.start()
    }

    /** True when the address ends in "..." or "…": the app cut it to fit, so it is not whole. */
    fun isCut(s: String) = ellipsis.containsMatchIn(s.trim())

    private fun bare(s: String) = s.trim().lowercase().replace(Regex("""^https?://"""), "").removePrefix("www.")

    /**
     * The whole address that [shown] is the start of, or null when the screen gave none.
     * A cut one ("…") always looks; a whole-looking one is lengthened only when one address alone starts with it (a link broken over two lines).
     */
    fun complete(shown: String): String? {
        val cut = isCut(shown)
        val head = bare(ellipsis.replace(shown.trim(), ""))
        if (head.length < 4) return null
        val hits = links.filter { val b = bare(it); b.startsWith(head) && b.length > head.length }.distinct()
        return when {
            hits.isEmpty() -> null
            cut -> hits.minByOrNull { it.length }
            hits.size == 1 -> hits[0]
            else -> null
        }
    }
}
