package com.umutk.pulse.extras.ai

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.PProgress
import com.umutk.pulse.tr

/** A box to write in, black with a hairline: Pulse AI's own look. */
@Composable
internal fun AiField(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier, secret: Boolean = false) {
    BasicTextField(value, onChange, modifier.border(1.dp, AiInk.copy(alpha = .22f), RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp), singleLine = true,
        textStyle = TextStyle(color = AiInk, fontSize = 15.sp), cursorBrush = SolidColor(AiInk), visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = if (secret) androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Password) else androidx.compose.foundation.text.KeyboardOptions.Default,
        decorationBox = { inner -> Box { if (value.isEmpty()) Text(hint, color = AiSub, fontSize = 15.sp, maxLines = 1); inner() } })
}

@Composable
internal fun AiPill(text: String, on: Boolean = true, onClick: () -> Unit) = Text(text, color = if (on) Color.Black else AiInk, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1,
    modifier = Modifier.clip(CircleShape).background(if (on) Color.White else Color(0xFF1C1C1C)).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 9.dp))

/** The online half of the Models page: the providers, each with its key and its models. */
@Composable
internal fun AiCloudPage() {
    val c = LocalContext.current
    var openId by remember { mutableStateOf(AiCloud.active(c)?.provider ?: "") }
    val tick = AiCloud.tick
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(bottom = 40.dp)) {
        items(AiCloud.PROVIDERS, key = { it.id }) { p ->
            val ready = remember(tick) { AiCloud.ready(c, p) }
            val inUse = remember(tick) { AiCloud.active(c)?.takeIf { it.provider == p.id } }
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().clickable { openId = if (openId == p.id) "" else p.id }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon(if (p.local) "laptop" else "cloud", if (ready) AiInk else AiSub, 22.dp)
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(p.name, color = AiInk, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        inUse?.let { Text(it.name, color = AiSub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                    if (inUse != null) PIcon("check", AiInk, 18.dp)
                    PIcon("chevron", AiSub, 16.dp, Modifier.padding(start = 8.dp).graphicsLayer { rotationZ = if (openId == p.id) 180f else 0f })
                }
                if (openId == p.id) ProviderBody(p, ready)
                Box(Modifier.fillMaxWidth().height(1.dp).background(AiInk.copy(alpha = .08f)))
            }
        }
        item {
            Text(tr("What you write to an online model goes to its provider. The key stays encrypted on this phone.", "Çevrimiçi modele yazdıkların sağlayıcısına gider. Anahtar bu telefonda şifreli durur."),
                color = AiSub, fontSize = 12.sp, modifier = Modifier.padding(vertical = 16.dp))
        }
    }
}

@Composable
private fun ProviderBody(p: AiProvider, ready: Boolean) {
    val c = LocalContext.current
    val tick = AiCloud.tick
    var key by remember(p.id) { mutableStateOf("") }
    var base by remember(p.id) { mutableStateOf(AiCloud.base(c, p)) }
    var q by remember(p.id) { mutableStateOf("") }
    var freeOnly by remember(p.id) { mutableStateOf(false) }
    var again by remember(p.id) { mutableIntStateOf(0) }
    var models by remember(p.id) { mutableStateOf<List<CloudModel>?>(null) }
    var err by remember(p.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(p.id, ready, again) {
        if (!ready) { models = null; return@LaunchedEffect }
        err = null; models = null
        try { models = AiCloud.models(c, p) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { err = e.message ?: e.javaClass.simpleName; models = emptyList() }
    }
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (p.local) AiField(base, { base = it }, "http://192.168.1.10:11434/v1", Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AiField(key, { key = it }, if (ready && !p.local) "••••••••" else if (p.local) tr("Key (optional)", "Anahtar (isteğe bağlı)") else tr("API key", "API anahtarı"), Modifier.weight(1f), secret = true)
            if (p.keyPage.isNotEmpty()) Box(Modifier.size(42.dp).clickable { runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(p.keyPage)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }, contentAlignment = Alignment.Center) { PIcon("open", AiInk, 20.dp) }
            if (ready) Box(Modifier.size(42.dp).clickable { AiCloud.setKey(c, p.id, ""); if (AiCloud.active(c) == null) AiCloud.use(c, null) }, contentAlignment = Alignment.Center) { PIcon("delete", AiSub, 20.dp) }
            AiPill(tr("Save", "Kaydet")) {
                if (p.local) AiCloud.setBase(c, p, base)
                if (key.isNotBlank()) { if (AiCloud.setKey(c, p.id, key)) key = "" else err = tr("The key could not be encrypted on this phone", "Anahtar bu telefonda şifrelenemedi") }
                again++
            }
        }
        err?.let { Text(it, color = Color(0xFFFF8A80), fontSize = 13.sp) }
        val l = models
        if (ready && l == null) PProgress(null, Modifier.fillMaxWidth())
        if (!l.isNullOrEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AiField(q, { q = it }, tr("Search", "Ara"), Modifier.weight(1f))
                if (!p.local && l.any { it.free }) AiPill(tr("Free", "Ücretsiz"), freeOnly) { freeOnly = !freeOnly }
            }
            val active = remember(tick) { AiCloud.active(c) }
            val hits = l.filter { (!freeOnly || it.free) && (it.name.contains(q, true) || it.id.contains(q, true)) }
            hits.take(60).forEach { m ->
                val on = active?.id == m.id && active.provider == m.provider
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (on) AiInk.copy(alpha = .1f) else Color.Transparent).clickable { AiCloud.use(c, m) }.padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(m.name, color = AiInk, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        listOfNotNull(tr("free", "ücretsiz").takeIf { m.free && !p.local }, m.context.takeIf { it > 0 }?.let { "${it / 1000}K" }).joinToString(" · ").takeIf { it.isNotEmpty() }?.let { Text(it, color = AiSub, fontSize = 11.sp) }
                    }
                    if (m.sees) PIcon("eyeOn", AiSub, 16.dp)
                    if (on) PIcon("check", AiInk, 18.dp, Modifier.padding(start = 8.dp))
                }
            }
            if (hits.size > 60) Text("+${hits.size - 60}", color = AiSub, fontSize = 12.sp)
        }
    }
}

/** What the agent did, under the answer: while it works the last three steps show, afterwards one line that opens. */
@Composable
internal fun AiSteps(steps: List<AiStep>, live: Boolean) {
    if (steps.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        if (!live) Row(Modifier.clip(CircleShape).clickable { open = !open }.padding(vertical = 4.dp, horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("${steps.size} steps", "${steps.size} adım"), color = AiSub, fontSize = 13.sp)
            PIcon("chevron", AiSub, 13.dp, Modifier.padding(start = 6.dp).graphicsLayer { rotationZ = if (open) 180f else 0f })
        }
        (if (live && !open) steps.takeLast(3) else if (open) steps else emptyList()).forEach { s ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon(s.icon, if (s.state == 0) AiInk else AiSub, 16.dp)
                Text(s.text, color = if (s.state == 0) AiInk else AiSub, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
                if (s.state == 2) PIcon("close", Color(0xFFFF8A80), 13.dp) else if (s.state == 1) PIcon("check", AiSub, 13.dp)
            }
        }
        // the hidden screen, as it is now
        if (live) AiScreens.picture?.let { b ->
            Image(b.asImageBitmap(), null, Modifier.padding(top = 6.dp).height(190.dp).clip(RoundedCornerShape(14.dp)).border(1.dp, AiInk.copy(alpha = .18f), RoundedCornerShape(14.dp)))
        }
    }
}

/** The agent's question in the chat. */
@Composable
internal fun AiQuestionCard(q: AiQuestion) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).border(1.dp, AiInk.copy(alpha = .3f), RoundedCornerShape(20.dp)).padding(16.dp)) {
        Text(q.title, color = AiInk, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        if (q.detail.isNotBlank()) Text(q.detail, color = AiSub, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            q.choices.forEachIndexed { i, s -> AiPill(s, i == 0) { q.answer(s) } }
        }
    }
}
