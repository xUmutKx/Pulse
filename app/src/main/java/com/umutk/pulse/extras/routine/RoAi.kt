package com.umutk.pulse.extras.routine

import android.content.Context
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.umutk.pulse.extras.ai.AiCloud
import com.umutk.pulse.extras.ai.AiEngine
import com.umutk.pulse.extras.rotabul.RDialog
import com.umutk.pulse.extras.rotabul.RField
import com.umutk.pulse.extras.rotabul.RSpin
import com.umutk.pulse.extras.rotabul.Tx
import com.umutk.pulse.extras.rotabul.bad
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Pulse AI in the routines: a step that asks it something, and a routine made from one sentence. */
internal object RoAi {
    /** The answer of the model chosen in Pulse AI (online or on the phone); null without one. */
    suspend fun ask(c: Context, sys: String, text: String, max: Int): String? = withContext(Dispatchers.IO) {
        val cloud = runCatching { AiCloud.active(c) }.getOrNull()
        val a = if (cloud != null) runCatching { AiCloud.chat(c, cloud, JSONArray().put(JSONObject().put("role", "system").put("content", sys)).put(JSONObject().put("role", "user").put("content", text))).text }.getOrNull()
        else if (com.umutk.pulse.extras.ai.aiSupported && android.os.Process.is64Bit() && runCatching { AiEngine.chosenId(c) != null }.getOrDefault(false)) runCatching { AiEngine.once(c, sys, text, max) }.getOrNull() else null
        a?.trim()?.takeIf { it.isNotEmpty() }
    }
    private fun list(l: List<Kind>) = l.joinToString("\n") { k -> k.id + (if (k.fields.isEmpty()) "" else "(" + k.fields.joinToString(", ") { f -> f.key + ":" + if (f.options.isNotEmpty()) f.options.joinToString("|") { it.first } else f.type } + ")") + " " + k.name }
    /** A routine from what the person wrote. It is only shown in the editor: nothing is saved or run by this. */
    suspend fun make(c: Context, wish: String): Routine? {
        val sys = "You turn a wish into one phone automation as JSON and write nothing else. Shape: {\"name\":\"short name in the user's language\",\"starts\":[{\"k\":\"time\",\"at\":\"08:00\",\"days\":\"12345\"}],\"conds\":[],\"steps\":[{\"k\":\"notify\",\"title\":\"..\",\"text\":\"..\"}]}. " +
            "Use only the kinds and fields below. Times are HH:MM, days are digits 1 Monday to 7 Sunday, all values are strings, app is a package name. Every if:x and repeat is closed by {\"k\":\"end\"}. Any condition can be used in steps as if:x or until:x. A text may hold {time} {date} {battery} or a variable.\nSTARTS\n" +
            list(Kinds.starts) + "\nCONDITIONS\n" + list(Kinds.conds) + "\nSTEPS\n" + list(Kinds.steps.filter { ':' !in it.id })
        val a = ask(c, sys, wish.take(1500), 900) ?: return null
        val o = runCatching { JSONObject(a.substring(a.indexOf('{'), a.lastIndexOf('}') + 1)) }.getOrNull() ?: return Routine("", "")
        val r = Routine.of(o, Routine.newId()); return r.copy(name = r.name.ifBlank { wish.take(30) }, icon = "wand", from = "")
    }
}

@Composable
internal fun RoAsk(close: () -> Unit, made: (Routine) -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); var t by rememberSaveable { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }; var no by remember { mutableStateOf("") }
    RDialog("Pulse AI", tr("Make it", "Yap"), { if (!busy) { busy = true; no = ""; scope.launch { val r = RoAi.make(ctx, t); busy = false
        if (r == null) no = tr("Choose a model in Pulse AI first", "Önce Pulse AI'de bir model seç") else if (r.steps.isEmpty()) no = tr("That did not work out, try other words", "Olmadı, başka sözle dene") else made(r) } } }, close, enabled = t.isNotBlank() && !busy) {
        RField(t, tr("What should happen, and when?", "Ne, ne zaman olsun?"), multi = true) { t = it.take(1500) }
        if (busy) Row(Modifier.padding(top = 10.dp)) { RSpin(22.dp) }
        if (no.isNotEmpty()) Tx(no, Modifier.padding(top = 8.dp), size = 13, color = bad())
    }
}
