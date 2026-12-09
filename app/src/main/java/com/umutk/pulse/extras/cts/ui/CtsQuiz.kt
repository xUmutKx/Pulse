package com.umutk.pulse.extras.cts.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.tr

/**
 * A test from the AI ("ask me these as a test", "bunlardan test hazırla"): the question asks for a fixed plain format (numbered questions,
 * lettered choices, an answer line), and an answer in that shape (or close to it, in English or Turkish) is played as a quiz:
 * one question at a time, a tap shows right (green) and wrong (red), the score at the end.
 */
object CtsQuiz {
    class Q(val text: String, val options: List<String>, val answer: Int, val why: String)

    private val INTENT = Regex("(\\btest\\b|quiz|s[ıi]nav|soru sor|sorular[ıi] sor|soru haz[ıi]rla|test haz[ıi]rla|test et|ask me|question me|multiple choice|[çc]oktan se[çc]meli)", RegexOption.IGNORE_CASE)

    /** The format asked of the AI when the question wants a test (else nothing is added). */
    fun formatNote(q: String): String {
        if (!INTENT.containsMatchIn(q)) return ""
        val turkish = CtsOwnData.isTurkish(q) || java.util.Locale.getDefault().language == "tr"
        return if (turkish) "\n\nTest olarak hazırla. Her soruyu tam olarak şu biçimde yaz, başka bir şey ekleme:\n1. Soru metni\nA) seçenek\nB) seçenek\nC) seçenek\nD) seçenek\nCevap: B\nAçıklama: kısa açıklama"
        else "\n\nMake it a test. Write each question exactly like this, nothing else:\n1. Question text\nA) option\nB) option\nC) option\nD) option\nAnswer: B\nExplanation: a short reason"
    }

    private val QLINE = Regex("^\\s*(?:\\*\\*)?(?:(?:soru|question|q)\\s*)?(\\d{1,2})\\s*[.)\\-:]\\s*(.+)$", RegexOption.IGNORE_CASE)
    private val OPT = Regex("^\\s*(?:[-*]\\s*)?\\(?([A-Ea-e])\\s*[).:\\-]\\s*(.+)$")
    private val ANS = Regex("^\\s*(?:\\*\\*)?(?:do[ğg]ru cevap|cevap|yan[ıi]t|answer|correct answer|correct)\\s*(?:\\*\\*)?\\s*[:：\\-]\\s*(?:\\*\\*)?\\(?([A-Ea-e])\\b.*$", RegexOption.IGNORE_CASE)
    private val WHY = Regex("^\\s*(?:\\*\\*)?(?:a[çc][ıi]klama|explanation|why|neden)\\s*(?:\\*\\*)?\\s*[:：\\-]\\s*(.+)$", RegexOption.IGNORE_CASE)

    /** The questions in [text]; empty when it is not a test (fewer than two choices or no answer). */
    fun parse(text: String): List<Q> {
        val out = ArrayList<Q>()
        var q: String? = null; val opts = ArrayList<String>(); var ans = -1; var why = ""
        fun flush() {
            val t = q
            if (t != null && opts.size >= 2 && ans in opts.indices) out += Q(t, opts.toList(), ans, why)
            q = null; opts.clear(); ans = -1; why = ""
        }
        for (raw in text.lines()) {
            val line = raw.replace("**", "").trim()
            if (line.isEmpty()) continue
            val a = ANS.find(line); if (a != null) { ans = a.groupValues[1].uppercase()[0] - 'A'; continue }
            val w = WHY.find(line); if (w != null) { why = w.groupValues[1].trim(); continue }
            val o = OPT.find(line)
            if (o != null && q != null) { opts += o.groupValues[2].trim(); continue }
            val m = QLINE.find(line)
            if (m != null) { flush(); q = m.groupValues[2].trim(); continue }
            if (q != null && opts.isEmpty()) q += " " + line
        }
        flush()
        return out
    }
}

@Composable
internal fun CtsQuizView(qs: List<CtsQuiz.Q>, ink: Color, sub: Color, line: Color, accent: Color) {
    var at by remember(qs) { mutableIntStateOf(0) }
    val picked = remember(qs) { mutableStateMapOf<Int, Int>() }
    val good = Color(0xFF2E9E5B); val bad = Color(0xFFD93A3A)
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (at >= qs.size) {
            // the score, then again from the start
            val right = qs.indices.count { picked[it] == qs[it].answer }
            Text("$right / ${qs.size}", color = ink, fontSize = 34.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
            Box(Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(20.dp)).background(accent.copy(alpha = .18f)).clickable { picked.clear(); at = 0 }.padding(horizontal = 18.dp, vertical = 8.dp)) {
                Text(tr("Again", "Tekrar"), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            return@Column
        }
        val q = qs[at]; val mine = picked[at]
        // the progress: a dot for each question, green or red once answered
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            qs.indices.forEach { i ->
                val c = picked[i]?.let { if (it == qs[i].answer) good else bad } ?: if (i == at) ink else line
                Box(Modifier.size(if (i == at) 9.dp else 7.dp).clip(CircleShape).background(c).clickable { at = i })
            }
            Spacer(Modifier.weight(1f))
            Text("${at + 1}/${qs.size}", color = sub, fontSize = 12.sp)
        }
        Text(q.text, color = ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        q.options.forEachIndexed { i, o ->
            val state = when { mine == null -> 0; i == q.answer -> 1; i == mine -> 2; else -> 3 }
            val bg by animateColorAsState(when (state) { 1 -> good.copy(alpha = .22f); 2 -> bad.copy(alpha = .22f); else -> Color.Transparent }, label = "opt")
            val edge = when (state) { 1 -> good; 2 -> bad; else -> line }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(bg).border(1.dp, edge, RoundedCornerShape(14.dp))
                .clickable(enabled = mine == null) { picked[at] = i }.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(if (state == 1) good else if (state == 2) bad else line.copy(alpha = .5f)), contentAlignment = Alignment.Center) {
                    Text(if (state == 1) "✓" else if (state == 2) "✕" else ('A' + i).toString(), color = if (state == 1 || state == 2) Color.White else ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Text(o, color = ink, fontSize = 14.sp)
            }
        }
        if (mine != null && q.why.isNotBlank()) Text(q.why, color = sub, fontSize = 13.sp)
        if (mine != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(Modifier.clip(RoundedCornerShape(20.dp)).background(accent.copy(alpha = .18f)).clickable { at++ }.padding(horizontal = 18.dp, vertical = 8.dp)) {
                Text(if (at + 1 < qs.size) tr("Next", "Sonraki") else tr("Score", "Sonuç"), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}
