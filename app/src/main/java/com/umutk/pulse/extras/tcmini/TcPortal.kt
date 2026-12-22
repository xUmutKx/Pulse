package com.umutk.pulse.extras.tcmini

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

/** What a page of the portal holds, as the app draws it. The numbers are the places of the elements in the page. */
internal sealed class PRow {
    /** A text ("h" heading, "H" table head, "r" table row, "p" plain) with the buttons of its table row. */
    class Line(val kind: String, val text: String, val acts: List<Pair<String, Int>>)
    class Block(val lines: List<Line>) : PRow()
    class Press(val text: String, val at: Int, val main: Boolean) : PRow()
    class Field(val label: String, val at: Int, val type: String) : PRow()
    class Pick(val label: String, val at: Int, val options: List<String>) : PRow()
    class Tick(val label: String, val at: Int, val radio: Boolean, val group: String) : PRow()
}

private val MAIN_BUTTON = Regex("sorgula|devam|kaydet|gönder|onay|ara|başvur|indir|tamam|oluştur")

private fun parseRows(a: JSONArray, me: String): List<PRow> {
    val out = ArrayList<PRow>()
    var block = ArrayList<PRow.Line>()
    fun flush() { if (block.isNotEmpty()) { out.add(PRow.Block(block)); block = ArrayList() } }
    for (i in 0 until a.length()) {
        val o = a.optJSONArray(i) ?: continue
        val k = o.optString(0)
        val t = o.optString(1)
        if (k == "h" || k == "p" || k == "r" || k == "H") {
            val ac = if (k == "r" || k == "H") o.optJSONArray(2) else null
            val acts = if (ac == null) emptyList() else (0 until ac.length()).mapNotNull { ac.optJSONArray(it) }.map { it.optString(0) to it.optInt(1) }
            val junk = t.length < 2 || JUNK.matches(t) || (me.isNotEmpty() && t.lowercase(TR) == me) || t.startsWith("http")
            if (junk && acts.isEmpty()) continue
            block.add(PRow.Line(k, if (k == "H") t.replace(" · ", "   ") else t, acts))
            continue
        }
        flush()
        val at = o.optInt(2)
        when (k) {
            "l" -> out.add(PRow.Press(t, at, false))
            "b" -> out.add(PRow.Press(t, at, MAIN_BUTTON.containsMatchIn(t.lowercase(TR))))
            "i" -> out.add(PRow.Field(t, at, o.optString(4)))
            "s" -> { val os = o.optJSONArray(4); out.add(PRow.Pick(t, at, if (os == null) emptyList() else (0 until os.length()).map { os.optJSONArray(it)?.optString(1).orEmpty() })) }
            "c" -> out.add(PRow.Tick(t, at, o.optString(4) == "radio", o.optString(5)))
        }
    }
    flush()
    return out
}

/** Opens a page of the portal in the hidden browser, reads it, and does the user's taps and typing in it. */
internal class TcPortal(private val m: TcModel) {
    private val main = Handler(Looper.getMainLooper())

    var rows by mutableStateOf<List<PRow>?>(null)
        private set
    /** "" fine, "login" the session is over, "fail" nothing could be read. */
    var state by mutableStateOf("")
        private set
    /** What is typed, chosen ("3") or ticked ("1") now, by the element's place. */
    val values = mutableStateMapOf<Int, String>()
    /** Goes up when a new page is shown: the list starts at its top again. */
    var pageNo by mutableIntStateOf(0)
        private set
    val active get() = m.page == "portal"

    private var url = ""
    private var nav = 0
    private var tries = 0
    private var fresh = false
    // what is done once the first page is there: a search, or a link to follow
    private var search: String? = null
    private var follow: String? = null

    fun open(u: String, search: String? = null, follow: String? = null) {
        url = u
        this.search = search
        this.follow = follow
        tries = 0
        fresh = true
        rows = null
        state = ""
        m.go("portal", "e-Devlet")
        m.web.hiddenOn = true
        m.web.hidden.loadUrl(u)
    }

    fun reload() { if (url.isEmpty()) return; tries = 0; rows = null; state = ""; m.web.hidden.let { if (ownPage(it.url)) it.reload() else it.loadUrl(url) } }
    fun canGoBack() = m.web.hiddenOn && m.web.hidden.canGoBack()
    fun goBack() { tries = 0; rows = null; state = ""; m.web.hidden.goBack() }
    /** The page was shown as it is and is closed again. */
    fun stopped() { if (!active) return; tries = 0; if (rows == null) state = "fail" else read(true) }

    fun started() { nav++; if (active) { rows = null; state = "" } }

    fun finished(u: String) {
        if (!active) return
        val w = m.web.hidden
        if (fresh) { fresh = false; w.clearHistory() }
        if ("giris.turkiye.gov.tr" in u || "/Giris" in u) {
            m.store.portal = ""
            search = null; follow = null
            rows = emptyList()
            state = "login"
            return
        }
        val at = nav
        val onPortal = "www.turkiye.gov.tr" in u
        val q = search
        val f = follow
        if (q != null && onPortal) {
            search = null
            w.evaluateJavascript(FILL_JS + JSONObject.quote(q) + ")") { r ->
                if (r != null && "NOINPUT" in r) w.loadUrl("https://www.turkiye.gov.tr/arama?aranan=" + android.net.Uri.encode(q))
                else main.postDelayed({ if (at == nav) read(false) }, 3500)
            }
            return
        }
        if (f != null && onPortal) {
            follow = null
            w.evaluateJavascript(FIND_JS + JSONObject.quote(f) + ")") { r ->
                val h = runCatching { JSONTokener(r).nextValue().toString() }.getOrDefault("")
                if (ownPage(h)) w.loadUrl(h) else { m.toast(tr("Not found: ", "Bulunamadı: ") + f); read(false) }
            }
            return
        }
        main.postDelayed({ if (at == nav) read(false) }, 1400)
    }

    /** [keep]: the same page after a tap, its place on the screen stays. */
    private fun read(keep: Boolean) {
        if (!active || !m.web.hiddenOn) return
        val w = m.web.hidden
        if (!ownPage(w.url)) return
        val at = nav
        w.evaluateJavascript(EXT_JS) { r ->
            if (!active || at != nav) return@evaluateJavascript
            val a = runCatching { JSONArray(JSONTokener(r).nextValue().toString()) }.getOrNull() ?: JSONArray()
            val links = (0 until a.length()).count { a.optJSONArray(it)?.optString(0) == "l" }
            // a page that still builds itself has no links yet
            if (links == 0 && tries++ < 5) { main.postDelayed({ if (at == nav) read(keep) }, 1200); return@evaluateJavascript }
            values.clear()
            for (i in 0 until a.length()) a.optJSONArray(i)?.let { o -> if (o.optString(0) in listOf("i", "s", "c")) values[o.optInt(2)] = o.optString(3) }
            val l = parseRows(a, m.store.name.lowercase(TR))
            rows = l
            state = if (l.isEmpty()) "fail" else ""
            if (!keep) pageNo++
            m.title = clean(w.title)
            m.store.opened(w.title.orEmpty(), w.url.orEmpty())
        }
    }

    private fun clean(t: String?): String {
        val x = t.orEmpty().substringBefore(" | ").replace("Devletin Kısayolu", "").replace("e-Devlet Kapısı", "e-Devlet").trim()
        return if (x.isEmpty() || x.startsWith("http") || x == "-") "e-Devlet" else x
    }

    /** Runs [js] on the element [at] of the page, which it knows as e and [v] as v. Only on the portal's own pages. */
    private fun run(at: Int, js: String, v: String = "") {
        val w = m.web.hidden
        if (ownPage(w.url)) w.evaluateJavascript("(function(v){var e=window.__bzEls&&__bzEls[$at];if(e){$js}})(" + JSONObject.quote(v) + ")", null)
    }

    fun press(at: Int) {
        val n = nav
        val u = m.web.hidden.url
        run(at, "e.click()")
        main.postDelayed({ if (active && n == nav && m.web.hidden.url == u) { tries = 0; read(true) } }, 900)
    }

    fun type(at: Int, v: String) { values[at] = v; run(at, "e.value=v;['input','change'].forEach(function(n){e.dispatchEvent(new Event(n,{bubbles:true}))})", v) }

    fun choose(at: Int, i: Int) { values[at] = i.toString(); run(at, "e.selectedIndex=$i;e.dispatchEvent(new Event('input',{bubbles:true}));e.dispatchEvent(new Event('change',{bubbles:true}))") }

    fun tick(t: PRow.Tick) {
        val on = t.radio || values[t.at] != "1"
        if (t.radio) rows.orEmpty().forEach { if (it is PRow.Tick && it.radio && it.group == t.group) values[it.at] = "0" }
        values[t.at] = if (on) "1" else "0"
        run(t.at, "e.click()")
    }

    fun close() { main.removeCallbacksAndMessages(null) }
}
