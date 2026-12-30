package com.umutk.pulse

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.extras.store.openHttps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** The notes of the versions, for About: what each app got, version by version. Kept on the phone after the first reading, so they are there without a connection. */
internal object ReleaseNotes {
    class Notes(val version: String, val day: String, val parts: List<Pair<String, List<String>>>)
    private const val FROM = "https://api.github.com/repos/xUmutKx/Pulse/releases?per_page=20"
    private fun file(c: Context) = File(c.filesDir, "release_notes.json")

    /** The lines under each "## App" of a release; the list of files at its end is no note. */
    fun parts(body: String): List<Pair<String, List<String>>> {
        val out = ArrayList<Pair<String, ArrayList<String>>>()
        for (raw in body.lines()) { val l = raw.trim()
            if (l.startsWith("### ") || l.startsWith("|") || l.startsWith("<")) break
            if (l.startsWith("## ")) { out += l.drop(3).trim() to ArrayList(); continue }
            val t = l.removePrefix("- ").removePrefix("* ").replace("**", "").replace("`", "").trim(); if (t.isEmpty()) continue
            if (out.isEmpty()) out += "Pulse" to ArrayList()
            out.last().second += t }
        return out.filter { it.second.isNotEmpty() }
    }

    fun kept(c: Context): List<Notes> = runCatching { val a = JSONArray(file(c).readText()); (0 until a.length()).map { a.getJSONObject(it) }.map { Notes(it.getString("v"), it.getString("d"), parts(it.getString("b"))) }.filter { it.parts.isNotEmpty() } }.getOrDefault(emptyList())

    /** Null when nothing could be asked. Blocking. */
    fun fetch(c: Context): List<Notes>? = runCatching {
        val cn = openHttps(FROM)
        val a = try { require(cn.responseCode == 200); JSONArray(cn.inputStream.bufferedReader().use { it.readText() }) } finally { cn.disconnect() }
        val o = JSONArray()
        (0 until a.length()).map { a.getJSONObject(it) }.filter { !it.optBoolean("draft") && Regex("v[0-9][0-9.]*").matches(it.optString("tag_name")) }
            .forEach { o.put(JSONObject().put("v", it.getString("tag_name").drop(1)).put("d", it.optString("published_at").take(10)).put("b", it.optString("body").substringBefore("\n### "))) }
        val t = File(c.filesDir, "release_notes.tmp"); t.writeText(o.toString()); require(t.renameTo(file(c)))
        kept(c)
    }.getOrNull()
}

/** The version installed first and open, in the person's language; under it the ones before, each opened by a tap. */
@Composable
internal fun ReleaseNotesList() {
    val ctx = LocalContext.current
    val have = remember { Updates.installed(ctx) }
    val list by produceState(emptyList<ReleaseNotes.Notes>()) { value = withContext(Dispatchers.IO) { ReleaseNotes.kept(ctx) }; withContext(Dispatchers.IO) { ReleaseNotes.fetch(ctx) }?.let { value = it } }
    val small by produceState(emptyList<String>()) { value = Live.notes(ctx) }
    var open by remember { mutableStateOf(have) }
    val mine = remember { WHATS_NEW.map { (_, app, l) -> app to l } }
    val rows = listOf(Triple(have, list.firstOrNull { it.version == have }?.day.orEmpty(), (if (small.isEmpty()) emptyList() else listOf(tr("Small update", "Küçük güncelleme") + " ${Live.number(ctx)}" to small)) + mine)) +
        list.filter { it.version != have }.map { Triple(it.version, it.day, it.parts) }
    Column(Modifier.fillMaxWidth()) {
        rows.forEach { (v, day, parts) ->
            Row(Modifier.fillMaxWidth().clickable { open = if (open == v) "" else v }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(v, color = if (v == have) Look.accent else T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(day, color = T.sub, fontSize = 12.sp)
                PIcon("chevron", T.sub, 18.dp, Modifier.padding(start = 8.dp).graphicsLayer { rotationZ = if (open == v) 180f else 0f })
            }
            if (open == v) parts.forEach { (app, lines) ->
                Text(app, color = T.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp, bottom = 2.dp))
                lines.forEach { l -> Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.Top) { Text("•", color = T.sub, fontSize = 13.sp); Text(l, color = T.text, fontSize = 13.sp, modifier = Modifier.weight(1f).padding(start = 7.dp)) } }
            }
        }
    }
}
