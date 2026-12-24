package com.umutk.pulse.features

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.umutk.pulse.CtDetail
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.ctLoadDetails
import com.umutk.pulse.ctParseVcf
import com.umutk.pulse.ctSave
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** What makes two cards the same person: a number (its last ten digits), an address, or with neither the name. */
private fun keys(d: CtDetail): List<String> {
    val k = d.phones.map { p -> p.value.filter(Char::isDigit).takeLast(10) }.filter { it.length >= 3 }.map { "t$it" } + d.emails.map { "m" + it.value.trim().lowercase() }
    return k.ifEmpty { listOf("n" + name(d).lowercase()) }
}

private fun name(d: CtDetail) = d.display.ifBlank { listOf(d.given, d.middle, d.family).filter { it.isNotBlank() }.joinToString(" ") }.ifBlank { d.org }

private fun mayRead(c: Context) = ContextCompat.checkSelfPermission(c, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED &&
    ContextCompat.checkSelfPermission(c, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED

/** The cards of [all] whose person is not in the phone's contacts, each person once. */
private fun missing(c: Context, all: List<CtDetail>): List<CtDetail> {
    val seen = HashSet<String>()
    ctLoadDetails(c, null).forEach { d -> seen.addAll(keys(d)); seen.add("n" + name(d).lowercase()) }
    return all.filter { d -> val k = keys(d); (k.none { it in seen }).also { if (it) seen.addAll(k) } }
}

/** A .vcf file shown as the people in it; the button adds the ones the phone does not have yet. */
@Composable
fun VcfView(f: File, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var people by remember(f) { mutableStateOf<List<CtDetail>?>(null) }
    var new by remember(f) { mutableStateOf<List<CtDetail>?>(null) }
    var busy by remember(f) { mutableStateOf(false) }
    var note by remember(f) { mutableStateOf("") }
    var granted by remember { mutableStateOf(mayRead(ctx)) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted = mayRead(ctx) }
    LaunchedEffect(f) { people = withContext(Dispatchers.IO) { runCatching { ctParseVcf(f.readText()).sortedBy { name(it).lowercase() } }.getOrDefault(emptyList()) } }
    LaunchedEffect(people, granted) { val p = people ?: return@LaunchedEffect; if (granted) new = withContext(Dispatchers.IO) { runCatching { missing(ctx, p) }.getOrNull() } }
    WinAlert(
        onDismissRequest = onDismiss,
        containerColor = if (T.dark) Color.Black else null,
        title = { Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val list = people
                Text(note.ifEmpty { if (list == null) "…" else "${list.size} " + tr("contacts", "kişi") + (new?.let { n -> " · ${n.size} " + tr("new", "yeni") } ?: "") }, color = T.sub, fontSize = 12.sp)
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                    items(list.orEmpty()) { d ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            PIcon("person", T.sub, 20.dp)
                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                Text(name(d).ifBlank { d.phones.firstOrNull()?.value ?: d.emails.firstOrNull()?.value.orEmpty() }, color = T.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                (d.phones.map { it.value } + d.emails.map { it.value } + d.addrs.map { it.value } + listOf(d.org, d.birthday)).filter { it.isNotBlank() }
                                    .forEach { Text(it, color = T.sub, fontSize = 12.sp) }
                            }
                            if (new?.contains(d) == true) PIcon("add", T.accent, 16.dp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            val n = new
            if (!granted) TextButton({ ask.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS)) }) { Text(tr("Add to contacts", "Rehbere ekle")) }
            else if (!n.isNullOrEmpty()) TextButton({
                if (!busy) {
                    busy = true
                    scope.launch {
                        // compared again just before writing, so a second tap or a second open adds nothing twice
                        val added = withContext(Dispatchers.IO) { runCatching { missing(ctx, people.orEmpty()).count { ctSave(ctx, it, null, false) } }.getOrDefault(0) }
                        note = "$added " + tr("added to contacts", "kişi rehbere eklendi"); new = emptyList(); busy = false
                    }
                }
            }) { Text(if (busy) "…" else tr("Add ${n.size} to contacts", "${n.size} kişiyi rehbere ekle")) }
        },
        dismissButton = { TextButton(onDismiss) { Text(tr("Close", "Kapat")) } },
    )
}
