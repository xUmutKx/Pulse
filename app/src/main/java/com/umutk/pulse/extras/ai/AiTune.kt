package com.umutk.pulse.extras.ai

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr

/** How the models answer, as the owner set it. 0 (or a negative value) means Pulse picks. */
object AiTune {
    private fun sp(c: Context) = c.getSharedPreferences("ai_tune", Context.MODE_PRIVATE)
    fun answer(c: Context): Int = sp(c).getInt("answer", 0)
    fun context(c: Context): Int = sp(c).getInt("context", 0)
    fun temperature(c: Context): Float = sp(c).getFloat("temp", -1f)
    fun topK(c: Context): Int = sp(c).getInt("topk", 0)
    fun topP(c: Context): Float = sp(c).getFloat("topp", -1f)
    fun set(c: Context, k: String, v: Int) { sp(c).edit().putInt(k, v).apply() }
    fun set(c: Context, k: String, v: Float) { sp(c).edit().putFloat(k, v).apply() }
}

private class Knob(val icon: String, val label: String, val choices: List<Pair<String, Float>>, val get: () -> Float, val put: (Float) -> Unit)

/** The rows of the settings dialog: each opens a list to pick one value from. */
@Composable
fun AiTuneRows(ink: Color, sub: Color, accent: Color) {
    val c = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf<Knob?>(null) }
    val auto = tr("Auto", "Otomatik") to -1f
    val knobs = listOf(
        Knob("document", tr("Longest answer (tokens)", "En uzun yanıt (token)"), listOf(tr("Auto", "Otomatik") to 0f) + listOf(256, 512, 1024, 2048, 4096, 8192).map { "$it" to it.toFloat() },
            { AiTune.answer(c).toFloat() }, { AiTune.set(c, "answer", it.toInt()) }),
        Knob("bookmark", tr("Memory of a chat (tokens)", "Sohbet belleği (token)"), listOf(tr("Auto", "Otomatik") to 0f) + listOf(2048, 4096, 8192, 16384, 32768).map { "$it" to it.toFloat() },
            { AiTune.context(c).toFloat() }, { AiTune.set(c, "context", it.toInt()) }),
        Knob("light", tr("Temperature", "Sıcaklık"), listOf(auto) + listOf(0f, .2f, .5f, .8f, 1f, 1.3f, 1.6f, 2f).map { "$it" to it }, { AiTune.temperature(c) }, { AiTune.set(c, "temp", it) }),
        Knob("search", "Top-K", listOf(tr("Auto", "Otomatik") to 0f) + listOf(1, 10, 20, 40, 64, 100).map { "$it" to it.toFloat() }, { AiTune.topK(c).toFloat() }, { AiTune.set(c, "topk", it.toInt()) }),
        Knob("check", "Top-P", listOf(auto) + listOf(.1f, .5f, .8f, .9f, .95f, 1f).map { "$it" to it }, { AiTune.topP(c) }, { AiTune.set(c, "topp", it) }),
    )
    key(tick) {
        knobs.forEach { k ->
            val now = k.get()
            Row(Modifier.fillMaxWidth().clickable { open = k }.padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon(k.icon, ink, 20.dp)
                Text(k.label, color = ink, fontSize = 15.sp, modifier = Modifier.padding(start = 12.dp).weight(1f))
                Text(k.choices.firstOrNull { it.second == now }?.first ?: k.choices.first().first, color = accent, fontSize = 14.sp)
            }
        }
    }
    open?.let { k ->
        Dialog(onDismissRequest = { open = null }) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.Black).border(1.dp, ink.copy(alpha = .16f), RoundedCornerShape(20.dp)).padding(vertical = 12.dp)) {
                Text(k.label, color = sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
                k.choices.forEach { (label, v) ->
                    Row(Modifier.fillMaxWidth().clickable { k.put(v); tick++; open = null }.padding(horizontal = 24.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, color = if (k.get() == v) accent else ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        if (k.get() == v) PIcon("check", accent, 18.dp)
                    }
                }
            }
        }
    }
}
