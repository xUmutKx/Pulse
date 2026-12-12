package com.umutk.pulse.extras.ai

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.Locale

/**
 * A reasoning model's answer split in two: what it thought (between <think> and </think>, or <thinking>, <reasoning>) and the answer itself.
 * [thinkingNow] is true while the thinking part is still open (the model is thinking at this moment).
 */
internal class AiSplit(val thinking: String, val answer: String, val thinkingNow: Boolean)

private val OPEN = listOf("<think>", "<thinking>", "<reasoning>", "<|begin_of_thought|>")
private val CLOSE = listOf("</think>", "</thinking>", "</reasoning>", "<|end_of_thought|>")

private fun firstOf(s: String, tags: List<String>, from: Int): Pair<Int, String>? =
    tags.mapNotNull { t -> s.indexOf(t, from, ignoreCase = true).takeIf { it >= 0 }?.let { it to t } }.minByOrNull { it.first }

/** Splits [raw] into thinking and answer. A close tag with no open tag before it (a template that opened the thinking itself) makes all before it thinking. */
internal fun splitThinking(raw: String): AiSplit {
    val think = StringBuilder(); val ans = StringBuilder()
    var i = 0
    var open = false
    val firstOpen = firstOf(raw, OPEN, 0)
    val firstClose = firstOf(raw, CLOSE, 0)
    if (firstClose != null && (firstOpen == null || firstClose.first < firstOpen.first)) {
        think.append(raw, 0, firstClose.first); i = firstClose.first + firstClose.second.length
    }
    while (i < raw.length) {
        val o = firstOf(raw, OPEN, i)
        if (o == null) { ans.append(raw, i, raw.length); break }
        ans.append(raw, i, o.first)
        val from = o.first + o.second.length
        val cl = firstOf(raw, CLOSE, from)
        if (cl == null) { think.append(raw, from, raw.length); open = true; break }
        if (think.isNotEmpty()) think.append("\n\n")
        think.append(raw, from, cl.first)
        i = cl.first + cl.second.length
    }
    // the stream may have stopped half way through a tag ("<thi"): that end is not shown until the tag is whole
    var a = ans.toString()
    val lt = a.lastIndexOf('<')
    if (lt >= 0 && a.length - lt < 24) {
        val tail = a.substring(lt).lowercase(Locale.ROOT)
        if ((OPEN + CLOSE).any { it.startsWith(tail) && it != tail }) a = a.substring(0, lt)
    }
    // stray end-of-turn marks of some templates
    a = a.replace("<|im_end|>", "").replace("<|eot_id|>", "").replace("<end_of_turn>", "")
    return AiSplit(think.toString().trim(), a.trimStart(), open)
}

/** The answer of [raw] without any thinking. */
fun stripThinking(raw: String): String = splitThinking(raw).answer.trim()

/** The answer only, as it streams: the thinking of a reasoning model never reaches the caller (the text tools, CTS, the keyboard, Code). */
internal fun answerOnly(src: Flow<String>): Flow<String> = flow {
    val raw = StringBuilder(); var sent = 0
    src.collect { piece ->
        raw.append(piece)
        val a = splitThinking(raw.toString()).answer
        if (a.length > sent) { emit(a.substring(sent)); sent = a.length }
    }
}

/**
 * Qwen 3 thinks before every answer unless told not to (its "/no_think" switch at the end of the question). Without thinking it answers several
 * times sooner. True for the Qwen 3 text models that think (not the 2507 Instruct builds, which never think, nor Qwen 3 VL).
 */
internal fun canSkipThinking(name: String): Boolean {
    val n = name.lowercase(Locale.ROOT)
    return n.contains("qwen3") && !n.contains("2507") && !n.contains("vl") && !n.contains("thinking")
}

/** Pulse AI's choice: think before answering (slower, shown as a folded block) or answer at once (the default, quicker). */
object AiThinkPref {
    private fun sp(c: Context) = c.getSharedPreferences("ai_chat", Context.MODE_PRIVATE)
    fun on(c: Context) = sp(c).getBoolean("think", false)
    fun set(c: Context, v: Boolean) { sp(c).edit().putBoolean("think", v).apply() }
}
