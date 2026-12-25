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
    /** A table row with the names of its columns. */
    class Rec(val cells: List<Pair<String, String>>, val acts: List<Pair<String, Int>>) : PRow()
    class Press(val text: String, val at: Int, val main: Boolean) : PRow()
    /** Short links one after another, as buttons side by side. */
    class Tiles(val all: List<Press>, val menu: Boolean = false) : PRow()
    class Field(val label: String, val at: Int, val type: String) : PRow()
    class Pick(val label: String, val at: Int, val options: List<String>) : PRow()
    class Tick(val label: String, val at: Int, val radio: Boolean, val group: String) : PRow()
}

private val MAIN_BUTTON = Regex("sorgula|devam|kaydet|gönder|onay|ara|başvur|indir|tamam|oluştur")

private fun parseRows(a: JSONArray, me: String): List<PRow> {
    val out = ArrayList<PRow>()
    var block = ArrayList<PRow.Line>()
    var head = emptyList<String>()
    fun flush() { if (block.isNotEmpty()) { out.add(PRow.Block(block)); block = ArrayList() } }
    for (i in 0 until a.length()) {
        val o = a.optJSONArray(i) ?: continue
        val k = o.optString(0)
        val t = o.optString(1)
        if (k == "t") { head = emptyList(); flush(); continue }
        if (k == "h" || k == "p" || k == "r" || k == "H") {
            val ac = if (k == "r" || k == "H") o.optJSONArray(2) else null
            val acts = if (ac == null) emptyList() else (0 until ac.length()).mapNotNull { ac.optJSONArray(it) }.map { it.optString(0) to it.optInt(1) }
            val full = if (ac == null) emptyList() else o.optJSONArray(3)?.let { f -> (0 until f.length()).map { f.optString(it) } }.orEmpty()
            if (k == "H" && full.size >= 2) { head = full; continue }
            if (k == "r" && head.size >= 2 && full.size == head.size) {
                flush()
                val c = head.zip(full).filter { it.second.isNotBlank() && it.second != "-" }
                if (c.isNotEmpty() || acts.isNotEmpty()) out.add(PRow.Rec(c, acts))
                continue
            }
            val junk = t.length < 2 || JUNK.matches(t) || (me.isNotEmpty() && t.lowercase(TR) == me) || t.startsWith("http") || (k == "p" && a.optJSONArray(i - 1)?.let { it.optString(0) == "i" && it.optString(1) == t } == true)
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
    val packed = ArrayList<PRow>()
    var i = 0
    while (i < out.size) {
        var j = i
        while (j < out.size && (out[j] as? PRow.Press)?.let { !it.main && it.text.length <= 44 } == true) j++
        if (j - i >= 2) { @Suppress("UNCHECKED_CAST") packed.add(PRow.Tiles((out.subList(i, j).toList() as List<PRow.Press>).distinctBy { it.text })); i = j }
        else { packed.add(out[i]); i++ }
    }
    return packed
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
    /** The page signs in with e-Devlet by a form of its own (e-Nabız). */
    private var via = 0
    /** The place to go to in the site's own menu once it is open. */
    private var step: List<String>? = null
    /** The app's page this was opened from: back goes there. */
    var from = ""
        private set
    private var asked: (() -> Unit)? = null
    /** The sign-in was opened for this page already. */
    var askedSign = false
    val at: String get() = if (m.web.hiddenOn) m.web.hidden.url.orEmpty() else ""

    fun open(u: String, search: String? = null, follow: String? = null, via: Boolean = false, name: String = "e-Devlet", step: List<String>? = null) {
        asked = { open(u, search, follow, via, name, step) }
        if (m.page != "portal") from = m.page
        this.step = step
        named = if (step != null) name else ""
        url = u
        this.via = if (via) 2 else 0
        this.search = search
        this.follow = follow
        tries = 0
        fresh = true
        rows = null
        state = ""
        m.go("portal", name)
        m.web.hiddenOn = true
        m.web.load(m.web.hidden, u)
        watch()
    }

    /** Signed in now: what was asked for is opened from its start. The page still stands at the sign-in, so loading that again would lead nowhere. */
    /** The sign-in this page needs: the service's own way through e-Devlet, or the portal's. */
    fun sign() { if ("enabiz.gov.tr" in url) m.web.openSite("https://enabiz.gov.tr/", tr("e-Nabız sign-in", "e-Nabız girişi")) else m.web.openPortal() }
    fun again() { asked?.invoke(); askedSign = true }

    /** A page that never answers must not leave the user with an empty screen. */
    private fun watch() { val at = ++round; main.postDelayed({ if (at == round && active && rows == null && m.web.shown.isEmpty()) state = "fail" }, 25_000) }
    private var round = 0

    fun failed() { if (active && rows == null) state = "fail" }

    fun reload() { if (url.isEmpty()) return; tries = 0; rows = null; state = ""; m.web.hidden.let { if (ownPage(it.url) && "giris.turkiye.gov.tr" !in it.url.orEmpty()) it.reload() else { again(); return } }; watch() }
    fun canGoBack() = m.web.hiddenOn && m.web.hidden.canGoBack()
    fun goBack() { tries = 0; rows = null; state = ""; m.web.hidden.goBack() }
    /** The page was shown as it is and is closed again. */
    fun stopped() { if (!active) return; tries = 0; if (rows == null) state = "fail" else read(true) }

    fun started() { nav++; if (active) { rows = null; state = ""; watch() } }

    fun finished(u: String) {
        if (!active) return
        val w = m.web.hidden
        if (fresh) { fresh = false; w.clearHistory() }
        if ("giris.turkiye.gov.tr" in u || ("turkiye.gov.tr" in u && "/Giris" in u)) {
            m.store.portal = ""
            search = null; follow = null
            rows = emptyList()
            state = "login"
            return
        }
        val at = nav
        if (via > 0 && "enabiz.gov.tr" in u) {
            via--
            // inside already: no form is sent again (it would throw the session away)
            w.evaluateJavascript(IN_JS) { i -> if (at == nav) { if (i == "true") { via = 0; places(0) } else w.evaluateJavascript(VIA_JS) { r -> if (r != "true" && at == nav) places(0) } } }
            return
        }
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
        places(0)
    }

    private var named = ""

    /** On to the asked place of the site (its menu may still be building itself), then the page is read. */
    private fun places(n: Int) {
        val at = nav
        val w = m.web.hidden
        val s = step
        if (s == null) { if ("turkiye.gov.tr" !in w.url.orEmpty()) w.evaluateJavascript(ALL_JS, null); main.postDelayed({ if (at == nav) read(false) }, 1400); return }
        w.evaluateJavascript(GO_JS + JSONArray(s) + ")") { r ->
            if (at != nav || !active) return@evaluateJavascript
            when {
                r != null && "GO" in r -> { step = null; fresh = true }
                r != null && "CLICK" in r -> { step = null; main.postDelayed({ if (at == nav) places(0) }, 1500) }
                n < 4 -> main.postDelayed({ if (at == nav) places(n + 1) }, 900)
                else -> { step = null; m.toast(tr("Not found: ", "Bulunamadı: ") + named); named = ""; read(false) }
            }
        }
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
            // a service of the portal that asks to sign in first says so on a page of its own
            if ("www.turkiye.gov.tr" in w.url.orEmpty() && (0 until a.length()).any { a.optJSONArray(it)?.optString(1) == "Kimliğimi Şimdi Doğrula" }) { m.store.portal = ""; rows = emptyList(); state = "login"; return@evaluateJavascript }
            val links = (0 until a.length()).count { a.optJSONArray(it)?.optString(0) == "l" }
            // a page that still builds itself has no links yet
            if (links == 0 && tries++ < 5) { main.postDelayed({ if (at == nav) read(keep) }, 1200); return@evaluateJavascript }
            values.clear()
            for (i in 0 until a.length()) a.optJSONArray(i)?.let { o -> if (o.optString(0) in listOf("i", "s", "c")) values[o.optInt(2)] = o.optString(3) }
            val l = parseRows(a, m.store.name.lowercase(TR))
            if ("turkiye.gov.tr" in w.url.orEmpty()) { rows = l; state = if (l.isEmpty()) "fail" else "" }
            else w.evaluateJavascript(MENU_JS) { x ->
                // the places of a site that is not the portal are in its menu
                if (!active || at != nav) return@evaluateJavascript
                val menu = runCatching { JSONArray(JSONTokener(x).nextValue().toString()) }.getOrNull() ?: JSONArray()
                val t = (0 until menu.length()).mapNotNull { menu.optJSONArray(it) }.map { PRow.Press(it.optString(1), it.optInt(2), false) }
                val all = if (t.isEmpty() || from == "health") l else listOf(PRow.Tiles(t, true)) + l
                rows = all
                state = if (all.isEmpty()) "fail" else ""
                // the card's own page: its code goes to the card straight away
                if (from == "museumCard" && !keep) MuseumPass.fromPage(m, quiet = true)
            }
            if (!keep) pageNo++
            m.title = named.ifEmpty { clean(w.title) }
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
