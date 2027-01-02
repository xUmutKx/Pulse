package com.umutk.pulse.extras.ai

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.toMutableStateList
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PLoader
import com.umutk.pulse.PChip
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.PProgress
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.onAccent
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.extras.cts.ui.ctsLoopStart

/**
 * Pulse AI: local chat (llama.cpp) and speech to text (whisper.cpp), an extra app inside Pulse. Only the models are outside: they are downloaded
 * into Download/PulseAI (never into the app's data), or any GGUF already on the phone is used where it is. Drawn in the look of the app
 * (Material, AMOLED black, the Windows looks) with Pulse's own controls. Ideas from Pumpkin: picks by the phone's memory with "runs well /
 * slowly / too big", a search of every GGUF on Hugging Face, models already on the phone, a memory of the person, the chat kept between starts.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AiHub(onBack: () -> Unit) {
    val c = LocalContext.current
    val sp = remember { c.getSharedPreferences("ai_app", Context.MODE_PRIVATE) }
    var welcomed by remember { mutableStateOf(sp.getBoolean("welcomed", false)) }
    BackHandler { onBack() }
    if (!welcomed) { AiWelcome { sp.edit().putBoolean("welcomed", true).apply(); welcomed = true }; return }
    // the chats kept on the phone: a drawer (the menu at the top left) lists them; the + at its bottom starts a new one
    val chats = remember { mutableStateListOf<ChatRec>().apply { addAll(chatsOf(c)); if (isEmpty()) add(ChatRec(newChatId(), mutableStateListOf())) } }
    // a chat opened as a bubble shows that chat (its id is in the bubble's intent)
    val act = remember(c) { var x: Context? = c; while (x is android.content.ContextWrapper && x !is android.app.Activity) x = x.baseContext; x as? android.app.Activity }
    val inBubble = act is AiBubbleActivity || act is AiFloatChatActivity
    val bubbleChat = remember(act) { act?.intent?.getStringExtra("aiChat") }
    var cur by rememberSaveable { mutableStateOf(bubbleChat?.takeIf { id -> chats.any { it.id == id } } ?: chats.first().id) }
    var models by rememberSaveable { mutableStateOf(false) }
    var mascotOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    BackHandler { if (drawer.isOpen) scope.launch { drawer.close() } else if (models) models = false else onBack() }
    val chat = chats.firstOrNull { it.id == cur } ?: chats.first().also { cur = it.id }
    fun openChat(id: String) { cur = id; models = false; scope.launch { drawer.close() } }
    if (settingsOpen) AiSettingsDialog(onClose = { settingsOpen = false }, onModels = { settingsOpen = false; models = true })
    ModalNavigationDrawer(
        drawerState = drawer,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = AiPanel, drawerContentColor = AiInk, modifier = Modifier.width(300.dp)) {
                Column(Modifier.fillMaxHeight().statusBarsPadding().padding(vertical = 12.dp)) {
                    Text("Pulse AI", color = AiInk, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                    LazyColumn(Modifier.weight(1f)) {
                        items(chats.toList(), key = { it.id }) { ch ->
                            val on = ch.id == cur && !models
                            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (on) AiInk.copy(alpha = .08f) else Color.Transparent).clickable { openChat(ch.id) }.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(ch.title.ifEmpty { tr("New chat", "Yeni sohbet") }, color = if (ch.title.isEmpty()) AiSub else AiInk, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Box(Modifier.size(32.dp).clickable {
                                    chats.remove(ch)
                                    if (chats.isEmpty()) chats.add(ChatRec(newChatId(), mutableStateListOf()))
                                    if (cur == ch.id) cur = chats.first().id
                                    saveChats(c, chats)
                                }, contentAlignment = Alignment.Center) { PIcon("delete", AiSub, 16.dp) }
                            }
                        }
                    }
                    // the models: the chat model is picked here (its Use button), and the vision ones take pictures
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp).clip(RoundedCornerShape(12.dp)).clickable { models = true; scope.launch { drawer.close() } }
                        .padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon("download", AiInk, 20.dp); Text(tr("Models", "Modeller"), color = AiInk, fontSize = 15.sp, modifier = Modifier.padding(start = 12.dp))
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp).clip(RoundedCornerShape(12.dp)).clickable { settingsOpen = true }
                        .padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon("settings", AiInk, 20.dp); Text(tr("Settings", "Ayarlar"), color = AiInk, fontSize = 15.sp, modifier = Modifier.padding(start = 12.dp))
                    }
                    // the + at the bottom left: a new chat
                    Box(Modifier.padding(start = 20.dp, top = 12.dp).size(50.dp).clip(CircleShape).background(AiAccent).clickable {
                        val n = ChatRec(newChatId(), mutableStateListOf()); chats.add(0, n); openChat(n.id)
                    }, contentAlignment = Alignment.Center) { PIcon("add", Color.Black, 24.dp) }
                }
            }
        },
    ) {
        var working by remember { mutableStateOf(false) }
        var look by remember { mutableStateOf(MascotStyle.load(c)) }
        if (mascotOpen) MascotSheet(look, { look = it; MascotStyle.save(c, it); AiBuddyService.live?.refresh() }) { mascotOpen = false }
        // the mascot as a jelly toy: held, it comes out of the header and follows the finger (AiJellyBuddy.kt)
        val jelly = remember { JellyBuddy() }
        var mascotAt by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        Box(Modifier.fillMaxSize()) {
        // the screen is AMOLED black
        Column(Modifier.fillMaxSize().background(if (inBubble) Color.Transparent else AiBg).statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clickable { scope.launch { drawer.open() } }, contentAlignment = Alignment.Center) { PIcon("menu", AiInk, 22.dp) }
                // the mascot: a tap opens its sheet (the look, the scene); it dances only while the model works.
                // Held, it shuts its eyes and comes out of the header as a jelly toy that follows the finger; let go, it flies, bounces and comes back
                var held by remember { mutableStateOf(false) }
                val grow by androidx.compose.animation.core.animateFloatAsState(if (held) 1.18f else 1f, androidx.compose.animation.core.spring(dampingRatio = .45f, stiffness = 500f), label = "mascotHold")
                val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
                Box(Modifier.padding(start = 2.dp).size(44.dp)
                    .onGloballyPositioned { lc -> mascotAt = lc.positionInRoot(); jelly.home = mascotAt + androidx.compose.ui.geometry.Offset(lc.size.width / 2f, lc.size.height / 2f) }
                    .graphicsLayer { scaleX = grow; scaleY = grow; alpha = if (jelly.out) 0f else 1f }.clip(CircleShape).background(Color(0xFF2A2A2A))
                    .pointerInput(Unit) { detectTapGestures(onPress = { held = true; tryAwaitRelease(); held = false }, onTap = { if (!jelly.out) mascotOpen = true }) }
                    .pointerInput(Unit) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); jelly.grab(mascotAt + it) },
                            onDrag = { ch, _ -> jelly.move(mascotAt + ch.position) },
                            onDragEnd = { held = false; jelly.release() },
                            onDragCancel = { held = false; jelly.release() },
                        )
                    }, contentAlignment = Alignment.Center) {
                    // the scene only behind the mascot: the mascot keeps its size with or without a scene
                    MascotStyle.sceneRes(c, look.scene).takeIf { it != 0 }?.let { Image(painterResource(it), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop) }
                    AiMascot(look, working, null, Modifier.size(32.dp, 29.dp), closedEyes = held)
                }
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(if (models) tr("Models", "Modeller") else chat.title.ifEmpty { "Pulse AI" }, color = AiInk, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    // the model in use; a tap opens the models
                    if (!models) { val ct = AiCloud.tick
                    val using = remember(ct, models) { AiCloud.active(c)?.name ?: AiEngine.chosenModel(c)?.name ?: tr("Pick a model", "Model seç") }
                    Text(if (working) tr("Working…", "Çalışıyor…") else using, color = AiSub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.clickable { models = true }) }
                }
                // this chat as its own Android bubble over the other apps
                // over every app (a window of its own); the Android bubble is the way when "display over other apps" cannot be had
                if (!models && !inBubble && (com.umutk.pulse.ChatBubbles.supported || com.umutk.pulse.Compat.canOverlay(c))) Box(Modifier.size(40.dp).clip(CircleShape).clickable {
                    saveChats(c, chats)
                    if (com.umutk.pulse.Compat.canOverlay(c)) { if (AiOverlayChat.show(c)) (c as? android.app.Activity)?.moveTaskToBack(true) }
                    else if (!com.umutk.pulse.ChatBubbles.supported) AiOverlayChat.show(c)
                    else {
                        val i = Intent(c, AiBubbleActivity::class.java).setAction(Intent.ACTION_VIEW).putExtra("aiChat", chat.id).setData(Uri.parse("pulse-ai://chat/" + chat.id))
                        com.umutk.pulse.ChatBubbles.pop(c, "ai_" + chat.id, chat.title.ifEmpty { "Pulse AI" }, mascotBubbleIcon(c), i, chat.msgs.lastOrNull()?.text)
                    }
                }, contentAlignment = Alignment.Center) { PIcon("open", AiInk, 22.dp) }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (models) {
                    var online by rememberSaveable { mutableStateOf(AiCloud.active(c) != null || !aiSupported) }
                    Column(Modifier.fillMaxSize()) {
                        if (aiSupported) Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AiPill(tr("Online", "İnternetten"), online) { online = true }
                            AiPill(tr("On this phone", "Bu telefonda"), !online) { online = false }
                        }
                        Box(Modifier.weight(1f)) { if (online) AiCloudPage() else AiModelsPage() }
                    }
                }
                else key(chat.id) { AiChat(chat, onSaved = { saveOne(c, chats, chat) }, onBusy = { working = it; AiLive.set(c, it) }, toModels = { models = true }) }
            }
        }
        JellyBuddyLayer(jelly, look, working)
        }
    }
}

/** The bubble's picture: the mascot on the dark round of the chat's corner (the bubble crops it to a circle). */
private fun mascotBubbleIcon(c: android.content.Context): android.graphics.Bitmap {
    val m = AiLive.mascotBitmap(c)
    val b = android.graphics.Bitmap.createBitmap(192, 192, android.graphics.Bitmap.Config.ARGB_8888)
    val cv = android.graphics.Canvas(b); cv.drawColor(0xFF2A2A2A.toInt())
    cv.drawBitmap(m, null, android.graphics.RectF(36f, 41f, 156f, 149f), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
    return b
}

internal val AiBg = Color.Black
internal val AiInk = Color(0xFFFFFFFF)
internal val AiSub = Color(0xFF9A9A9A)
private val AiPanel = Color.Black
/** Pulse AI's accent: pure white, with black on it (the + , the send button, the active bar style). */
private val AiAccent = Color.White

/** The chats an answer is being written in: a chat opened again shows this one, not the copy on the phone. */
private val liveChats = java.util.concurrent.ConcurrentHashMap<String, ChatRec>()

private fun newChatId() = System.currentTimeMillis().toString(36) + (0..999).random().toString(36)

/** A chat: its id, its title (its first question) and its messages. */
private class ChatRec(val id: String, val msgs: androidx.compose.runtime.snapshots.SnapshotStateList<Msg>) {
    var title by mutableStateOf(msgs.firstOrNull { it.user }?.text?.take(40).orEmpty())
    var online = false
    /** Its answer is being written: this goes on when the chat, or Pulse, is closed ([AiRuns]). */
    var busy by mutableStateOf(false)
    var job: Job? = null
}

@Composable
private fun AiWelcome(onDone: () -> Unit) {
    val c = LocalContext.current
    val rec = remember { Device.recommended(c, CHAT_MODELS) }
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PIcon("star", AiAccent, 48.dp)
        Text(tr("Welcome to Pulse AI", "Pulse AI'ya hoş geldin"), color = T.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        PCard {
            Text(tr("A model on this phone keeps everything here. An online model, with your own key, answers from its provider.", "Bu telefondaki model her şeyi burada tutar. Çevrimiçi model, kendi anahtarınla, sağlayıcısından yanıtlar."), color = T.text, fontSize = 14.sp)
            Text(tr("The models are downloaded once into Download/PulseAI (0.4 to 4.7 GB), not into the app's data: they stay when Pulse is reinstalled, and models already on the phone are used where they are.",
                "Modeller bir kez Download/PulseAI klasörüne iner (0,4 - 4,7 GB), uygulama verisine değil: Pulse yeniden kurulunca da kalır, telefonda zaten olan modeller yerinde kullanılır."), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
        }
        PCard {
            listOf(tr("Chat with a model on the phone or online", "Telefondaki ya da internetteki modelle sohbet"), tr("Uses the phone for you, also in the background", "Telefonu senin için kullanır, arka planda da"), tr("Timed lyrics for songs that have none", "Sözü olmayan şarkılara zamanlı söz"),
                tr("AI fix in the Pulse keyboard", "Pulse klavyede yapay zekâ düzeltmesi"), tr("A memory of you that every chat knows", "Her sohbetin bildiği bir hafıza")).forEach {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) { PIcon("check", AiAccent, 18.dp); Text(it, color = T.text, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp)) }
            }
        }
        PCard {
            Text("RAM ${gb(Device.ramBytes(c))} · ${Device.cores()} ${tr("cores", "çekirdek")}", color = T.text, fontSize = 14.sp)
            rec?.let { Text(tr("Suggested to start: ", "Başlamak için önerilen: ") + it.name + " (" + gb(it.bytes) + ")", color = T.sub, fontSize = 13.sp) }
        }
        PButton(tr("Continue", "Devam"), Modifier.fillMaxWidth()) { onDone() }
    }
}

@Composable
private fun AiModelsPage() {
    val c = LocalContext.current
    val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }
    LaunchedVisible(Unit) { while (isActive) { delay(1000); tick++ } }
    var query by remember { mutableStateOf("") }
    var found by remember { mutableStateOf<List<AiModel>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var scanDir by remember { mutableStateOf(Store.scanDir(c)) }
    // more models: litert-community's LiteRT-LM chat models on Hugging Face, read once when the page opens
    val more by produceState(emptyList<AiModel>(), Unit) { value = withContext(Dispatchers.IO) { runCatching { communityModels() }.getOrDefault(emptyList()) } }
    // ready-made models with the refusals taken out, read from Hugging Face when the page opens
    val freed by produceState(emptyList<AiModel>(), Unit) { value = withContext(Dispatchers.IO) { runCatching { searchHf("abliterated") }.getOrDefault(emptyList()) } }
    val onPhone by produceState(emptyList<AiModel>(), tick / 60, scanDir) { value = withContext(Dispatchers.IO) { runCatching { phoneModels(c) }.getOrDefault(emptyList()) } }
    // Pulse's own folder picker (the system one opened in Music); the path comes back as text
    val pickDir = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.PickFolder()) { path: String? ->
        if (path != null) { Store.setScanDir(c, path); scanDir = path; tick++ }
    }
    val pick = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenDocument()) { u: Uri? ->
        if (u != null) { runCatching { c.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) }; Store.setCustomUri(c, if (u.toString().endsWith(".bin")) "speech" else "chat", u); tick++ }
    }
    val rec = remember { Device.recommended(c, CHAT_MODELS) }
    val extras = remember(tick) { Store.extras(c) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("RAM ${gb(Device.ramBytes(c))} · ", color = AiSub, fontSize = 13.sp)
                Text(scanDir?.removePrefix(Environment.getExternalStorageDirectory().path + "/") ?: tr("Whole phone (Download first)", "Tüm telefon (önce Download)"), color = AiAccent, fontSize = 13.sp,
                    modifier = Modifier.clickable { pickDir.launch(Unit) }.padding(vertical = 8.dp))
                if (scanDir != null) Text("  ✕", color = AiSub, fontSize = 13.sp, modifier = Modifier.clickable { Store.setScanDir(c, null); scanDir = null; tick++ }.padding(8.dp))
            }
            if (!Environment.isExternalStorageManager()) TextButton({ runCatching { c.startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${c.packageName}"))) } }) {
                Text(tr("Allow file access: models already on the phone are found", "Dosya erişimine izin ver: telefondaki modeller bulunur"), color = AiAccent, fontSize = 13.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                PField(query, { query = it }, tr("Search LiteRT-LM models on Hugging Face", "Hugging Face'te LiteRT-LM modeli ara"), Modifier.weight(1f), onDone = {
                    if (query.isNotBlank()) { searching = true; scope.launch { found = withContext(Dispatchers.IO) { runCatching { searchHf(query) }.getOrDefault(emptyList()) }; searching = false } }
                })
                Box(Modifier.size(44.dp).clickable { if (query.isNotBlank()) { searching = true; scope.launch { found = withContext(Dispatchers.IO) { runCatching { searchHf(query) }.getOrDefault(emptyList()) }; searching = false } } }, contentAlignment = Alignment.Center) { PIcon("search", AiInk, 22.dp) }
            }
            if (searching) PProgress(null, Modifier.fillMaxWidth().padding(top = 6.dp))
        }
        if (found.isNotEmpty()) {
            item { Section(tr("Search results", "Arama sonuçları")) }
            items(found.distinctBy { it.id }, key = { "f" + it.id }) { m -> ModelRow(m, tick, false) { tick++ } }
        }
        if (onPhone.isNotEmpty()) {
            item { Section(tr("Already on the phone", "Telefonda zaten olanlar")) }
            items(onPhone.distinctBy { it.id }, key = { "p" + it.id }) { m -> ModelRow(m, tick, false) { tick++ } }
        }
        if (com.umutk.pulse.ai.stt.Whisper.available) {
            item { Section(tr("Voice typing (Whisper)", "Sesle yazma (Whisper)")) }
            items(SPEECH_MODELS, key = { "s" + it.id }) { m -> ModelRow(m, tick, false) { tick++ } }
        }
        item { Section(tr("Chat", "Sohbet")) }
        items((CHAT_MODELS.filter { it.projector == null } + extras.filter { it.kind == "chat" && it.path == null && it.projector == null }).distinctBy { it.id }.sortedBy { it.bytes }, key = { "c" + it.id }) { m -> ModelRow(m, tick, m == rec) { tick++ } }
        // the ones already downloaded or picked are in Chat above
        val moreLeft = more.filter { m -> extras.none { it.id == m.id || it.file == m.file } }
        if (moreLeft.isNotEmpty()) {
            item { Section(tr("More models", "Daha fazla model")) }
            items(moreLeft.distinctBy { it.id }.sortedBy { it.bytes }, key = { "m" + it.id }) { m -> ModelRow(m, tick, false) { tick++ } }
        }
        val freedLeft = freed.filter { m -> extras.none { it.id == m.id || it.file == m.file } && moreLeft.none { it.id == m.id } }
        if (freedLeft.isNotEmpty()) {
            item { Section("Abliterated") }
            items(freedLeft.distinctBy { it.id }.sortedBy { it.bytes }, key = { "a" + it.id }) { m -> ModelRow(m, tick, false) { tick++ } }
        }
        item { Section(tr("Vision (sees pictures)", "Görsel (resim görür)")) }
        items(CHAT_MODELS.filter { it.projector != null }, key = { "v" + it.id }) { m -> ModelRow(m, tick, false) { tick++ } }
        item {
            TextButton({ pick.launch(arrayOf("*/*")) }) { Text(tr("Use a model file from the phone (.litertlm)", "Telefondaki bir model dosyasını kullan (.litertlm)"), color = AiAccent, fontSize = 13.sp) }
            Text(tr("Each model keeps its own licence (on its row). Abliterated models answer without the usual refusals; you are responsible for how you use them.",
                "Her model kendi lisansını taşır (satırında). Abliterated modeller olağan retler olmadan yanıt verir; nasıl kullandığından sen sorumlusun."), color = AiSub, fontSize = 11.sp, modifier = Modifier.padding(vertical = 14.dp))
        }
    }
}

@Composable
private fun Section(t: String) = Text(t, color = AiAccent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))

@Composable
private fun ModelRow(m: AiModel, tick: Int, suggested: Boolean, changed: () -> Unit) {
    val c = LocalContext.current
    // the percentage moves while the model downloads (the download goes on in Pulse's downloader, so it is read again and again)
    var p by remember { mutableFloatStateOf(Store.progress(c, m)) }
    LaunchedVisible(tick, m.id) { while (true) { p = Store.progress(c, m); delay(400) } }
    val fit = remember(m.bytes) { if (m.bytes > 0) Device.fit(c, m) else 1 }
    val active = remember(tick, AiCloud.tick) { Store.active(c, m.kind) == m.id && (m.kind != "chat" || AiCloud.active(c) == null) }
    // a model is gigabytes: the question says how much space comes back
    var askDelete by remember { mutableStateOf(false) }
    if (askDelete) WinAlert(onDismissRequest = { askDelete = false },
        title = { Text(tr("Delete ${m.name}?", "${m.name} silinsin mi?")) },
        text = { Text(tr("${gb(Store.sizeOnPhone(m))} will be freed.", "${gb(Store.sizeOnPhone(m))} boşalacak.")) },
        confirmButton = { androidx.compose.material3.TextButton({ askDelete = false; Store.delete(c, m); changed() }) { Text(tr("Delete", "Sil")) } },
        dismissButton = { androidx.compose.material3.TextButton({ askDelete = false }) { Text(tr("Cancel", "İptal")) } }, warn = true, iconKey = "delete")
    PCard(Modifier.fillMaxWidth().alpha(if (fit == 0) .55f else 1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(m.name, color = AiInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    if (active) PIcon("check", AiAccent, 18.dp, Modifier.padding(start = 6.dp))
                }
                Text(listOfNotNull(gb(m.bytes), m.license.takeIf { it != "?" }, if (m.uncensored) tr("uncensored", "sansürsüz") else null,
                    when (fit) { 2 -> tr("runs well here", "burada iyi çalışır"); 1 -> tr("runs, slowly", "çalışır, yavaş"); else -> tr("too big for this phone", "bu telefon için büyük") },
                    if (suggested) tr("suggested", "önerilen") else null, m.note.ifEmpty { null }).joinToString(" · "), color = AiSub, fontSize = 12.sp)
            }
            when {
                p >= 1f -> Row {
                    if (!active) PButton(tr("Use", "Kullan"), compact = true) { Store.remember(c, m); Store.setActive(c, m.kind, m.id); if (m.kind == "chat") AiCloud.use(c, null); changed() }
                    if (m.path == null) Box(Modifier.size(40.dp).clickable { askDelete = true }, contentAlignment = Alignment.Center) { PIcon("delete", AiSub, 20.dp) }
                }
                p >= 0f -> Text("${(p * 100).toInt()}%", color = AiAccent, fontSize = 14.sp)
                else -> PButton(tr("Download", "İndir"), compact = true) { if (fit > 0) { Store.remember(c, m); Store.download(c, m); p = 0f; changed() } }
            }
        }
        if (p in 0f..0.999f) PProgress(p, Modifier.fillMaxWidth().padding(top = 8.dp))
    }
}

/** One message; the chat is kept on the phone between starts (the last 60). */
private class Msg(val user: Boolean, text: String, secs: Int = 0) {
    var text by mutableStateOf(text)
    /** How long the model thought before this answer, in seconds (0: it did not think, or the chat is from before this was kept). */
    var secs by mutableStateOf(secs)
    /** What the agent did on the phone for this answer. */
    val steps = mutableStateListOf<AiStep>()
}

private fun msgOf(o: JSONObject) = Msg(o.getBoolean("u"), o.getString("t"), o.optInt("s", 0)).also { m ->
    o.optJSONArray("st")?.let { a -> for (i in 0 until a.length()) a.getString(i).split('\t', limit = 3).takeIf { it.size == 3 }?.let { m.steps += AiStep(it[0], it[2], it[1].toIntOrNull() ?: 1) } }
}

/** Every chat kept on the phone (the last 40, each with its last 60 messages). The chat kept from the earlier single-chat version comes first. */
private fun chatsOf(c: Context): List<ChatRec> {
    val out = mutableListOf<ChatRec>()
    runCatching {
        val a = JSONArray(c.getSharedPreferences("ai_chat", Context.MODE_PRIVATE).getString("chats", "[]"))
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i); val m = o.getJSONArray("m")
            out += liveChats[o.getString("id")] ?: ChatRec(o.getString("id"), (0 until m.length()).map { k -> msgOf(m.getJSONObject(k)) }.toMutableStateList())
        }
    }
    if (out.isEmpty()) runCatching { loadChat(c) }.getOrDefault(emptyList()).takeIf { it.isNotEmpty() }?.let { old -> out += ChatRec(newChatId(), old.toMutableStateList()) }
    return out
}

/** Saves only [chat] over what is on the phone: a chat in a bubble and the app can be open at once, and neither undoes the other's chats. */
private fun saveOne(c: Context, mine: List<ChatRec>, chat: ChatRec) {
    val disk = chatsOf(c).toMutableList()
    val at = disk.indexOfFirst { it.id == chat.id }
    if (at >= 0) disk[at] = chat else disk.add(mine.indexOf(chat).coerceIn(0, disk.size), chat)
    saveChats(c, disk)
}

private fun saveChats(c: Context, l: List<ChatRec>) {
    val a = JSONArray()
    l.take(40).forEach { ch ->
        val m = JSONArray(); ch.msgs.takeLast(60).forEach { m.put(JSONObject().put("u", it.user).put("t", it.text).apply { if (it.secs > 0) put("s", it.secs); if (it.steps.isNotEmpty()) put("st", JSONArray(it.steps.takeLast(60).map { s -> s.icon + "\t" + s.state + "\t" + s.text.replace('\n', ' ') })) }) }
        a.put(JSONObject().put("id", ch.id).put("t", ch.title).put("m", m))
    }
    c.getSharedPreferences("ai_chat", Context.MODE_PRIVATE).edit().putString("chats", a.toString()).apply()
}
private fun loadChat(c: Context): List<Msg> = runCatching {
    val a = JSONArray(c.getSharedPreferences("ai_chat", Context.MODE_PRIVATE).getString("last", "[]")); (0 until a.length()).map { Msg(a.getJSONObject(it).getBoolean("u"), a.getJSONObject(it).getString("t")) }
}.getOrDefault(emptyList())

/** The chat screen: messages, the box to write in, and a file to attach. No tabs, no speech: only the chat. */
@Composable
private fun AiChat(chat: ChatRec, onSaved: () -> Unit, onBusy: (Boolean) -> Unit, toModels: () -> Unit) {
    val c = LocalContext.current
    val msgs = chat.msgs
    var input by remember { mutableStateOf("") }
    var attached by remember { mutableStateOf<Pair<String, String>?>(null) }
    var picture by remember { mutableStateOf<Pair<String, ByteArray>?>(null) }
    // a video (its frames) or a sound (WAV) for a model that sees and hears (Gemma 4 on LiteRT-LM)
    var media by remember { mutableStateOf<AiMedia?>(null) }
    // the summary of what this chat said before it was compacted (a long chat keeps going in a fresh context)
    var summary by remember(chat.id) { mutableStateOf("") }
    // how much text went into the model since it started (llama.cpp has no token count to read)
    var sinceStart by remember { mutableIntStateOf(0) }
    val busy = chat.busy
    var phone by remember { mutableStateOf(AiPhone.on(c)) }
    DisposableEffect(Unit) { AiRuns.chatShown++; onDispose { AiRuns.chatShown-- } }
    var started by remember { mutableStateOf(false) }
    val list = rememberLazyListState()
    // the header and the mascot follow a chat that was already answering when it was opened
    LaunchedEffect(busy) { if (busy) onBusy(true) }
    LaunchedEffect(msgs.lastOrNull()?.text, msgs.lastOrNull()?.steps?.size) { if (busy) list.scrollToItem(0) }
    val pickFile = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenMultipleDocuments()) { us: List<Uri> ->
        val files = mutableListOf<Pair<String, String>>()
        for (u in us) {
            val type = c.contentResolver.getType(u) ?: ""
            when {
                type.startsWith("image/") && picture == null -> picture = pictureFrom(c, u)
                (type.startsWith("video/") || type.startsWith("audio/")) && media == null -> { media = mediaFrom(c, u, type); if (media == null) readAttachment(c, u)?.let { files += it } }
                else -> readAttachment(c, u)?.let { files += it }
            }
        }
        if (files.size == 1) attached = files[0]
        else if (files.size > 1) {
            // all of them go with one question; each gets its share of what a question can hold
            val share = (48_000 / files.size).coerceIn(1_500, 12_000)
            attached = "${files.size} ${tr("files", "dosya")}: ${files.joinToString { it.first }}" to files.joinToString("\n\n") { "--- ${it.first} ---\n${it.second.take(share)}" }
        }
    }
    // a screenshot the floating bubble took comes in attached, ready to ask about
    LaunchedEffect(AiLive.pendingShot) { AiLive.pendingShot?.let { picture = it; attached = null; AiLive.pendingShot = null } }
    val cloudTick = AiCloud.tick
    if (remember(cloudTick) { AiCloud.active(c) } == null && Store.known(c, "chat").none { Store.has(c, it) } && Store.customUri(c, "chat") == null) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            PIcon("download", AiSub, 40.dp)
            Text(tr("No chat model yet", "Henüz sohbet modeli yok"), color = AiInk, fontSize = 17.sp, modifier = Modifier.padding(top = 10.dp))
            PButton(tr("Pick one", "Bir model seç"), Modifier.padding(top = 12.dp)) { toModels() }
        }
        return
    }
    fun send() {
        val q = input.trim(); if (q.isEmpty() || busy) return
        val pic = picture; picture = null
        val med = media; media = null
        val full = AiSaves.withSaves(c, attached?.let { (name, text) -> "$q\n\n[${tr("File", "Dosya")}: $name]\n$text" } ?: q)
        if (chat.title.isEmpty()) chat.title = q.take(40)
        msgs += Msg(true, if (pic != null) "$q\n[${pic.first}]" else if (med != null) "$q\n[${med.name}]" else if (attached != null) "$q\n[${attached!!.first}]" else q); input = ""; attached = null
        val a = Msg(false, ""); msgs += a; chat.busy = true; onBusy(true)
        liveChats[chat.id] = chat; onSaved()
        val think = AiThinkPref.on(c)
        val cloud = AiCloud.active(c)
        val before = msgs.dropLast(2).takeLast(24).map { it.user to (if (it.user) it.text else stripThinking(it.text)).take(6000) }
        // one model on the phone holds one conversation: another chat still using it is stopped first
        if (cloud == null) liveChats.values.filter { it !== chat && it.busy && !it.online }.forEach { it.job?.cancel() }
        chat.online = cloud != null
        val app = c.applicationContext
        chat.job = AiRuns.launch(c) {
            try {
                if (cloud != null || phone) {
                    if (cloud != null && med?.clip != null) { a.text = tr("This model cannot hear audio. Gemma 4 on the phone can.", "Bu model ses duyamıyor. Telefondaki Gemma 4 duyabilir."); return@launch }
                    val pics = listOfNotNull(pic?.second) + med?.frames.orEmpty()
                    if (cloud != null && pics.isNotEmpty() && !cloud.sees) { a.text = tr("This model cannot see pictures.", "Bu model resim göremiyor."); return@launch }
                    val t0 = System.currentTimeMillis()
                    fun show(think: String, ans: String) { a.text = (if (think.isNotEmpty()) "<think>$think" + (if (ans.isNotEmpty()) "</think>" else "") else "") + ans }
                    var th = ""; var an = ""
                    val main = android.os.Handler(android.os.Looper.getMainLooper())
                    val put = { main.post { if (chat.busy) { show(th, an); if (an.isNotEmpty() && th.isNotEmpty() && a.secs == 0) a.secs = ((System.currentTimeMillis() - t0) / 1000).toInt().coerceAtLeast(1); AiLive.progress(app, splitThinking(a.text)) } }; Unit }
                    val end = if (phone) AiAgent.run(app, cloud, before, full, pics, AgentOut({ an = it; put() }, { th = it; put() }, { s -> main.post { a.steps += s } }))
                        else AiCloud.chat(app, cloud!!, JSONArray().put(JSONObject().put("role", "system").put("content", systemPrompt(app, cloud.name))).apply {
                            before.forEach { (u, t) -> if (t.isNotBlank()) put(JSONObject().put("role", if (u) "user" else "assistant").put("content", t)) }
                            put(if (pics.isNotEmpty()) AiCloud.userWithPictures(full, pics) else JSONObject().put("role", "user").put("content", full))
                        }, null, { th = it; put() }, { an = it; put() }).text
                    main.removeCallbacksAndMessages(null)
                    show(th, end); if (cloud == null) started = false
                    return@launch
                }
                // a long chat is compacted before it overflows: what was said is summed up, and the chat goes on in a fresh context with that summary
                if (started && AiEngine.fullness(sinceStart + full.length) > .7f) {
                    a.text = tr("Compacting the chat…", "Sohbet özetleniyor…")
                    val talk = msgs.dropLast(2).joinToString("\n") { (if (it.user) "User: " else "Assistant: ") + (if (it.user) it.text else stripThinking(it.text)).take(2000) }
                    val sum = withContext(Dispatchers.Default) { runCatching { AiEngine.once(c,
                        "You compress conversations. Write a dense summary of the conversation below for yourself to continue it: the user's goals, facts, decisions, names, numbers, " +
                            "and any code in full (in ``` blocks) that is still being worked on. Keep the user's language. No preamble.",
                        (if (summary.isNotBlank()) "Earlier summary:\n$summary\n\n" else "") + talk.takeLast(24000), 1500) }.getOrNull() }
                    if (!sum.isNullOrBlank()) summary = sum
                    started = false; a.text = ""
                }
                // a picture (or a video's frames) needs a model that can see: the chosen one when it can, else a vision model already on the phone
                // the model may have been closed while Pulse was away: it opens again, with the last turns of the chat
                if (started && AiEngine.loadedId == null) started = false
                val wantsEye = pic != null || (med != null && med.frames.isNotEmpty())
                val eye = if (wantsEye && !(started && AiEngine.vision)) AiEngine.visionModel(c) else null
                if (wantsEye && !(started && AiEngine.vision) && eye == null) {
                    a.text = tr("No model on the phone can see pictures. Download a vision model in Models.", "Telefonda resim görebilen model yok. Modeller'den görsel bir model indir."); return@launch
                }
                if (!started || eye != null) {
                    a.text = tr("Loading the model…", "Model yükleniyor…")
                    // a chat kept from an earlier start: its last turns go into the instructions, so the model knows where it was
                    val earlier = msgs.dropLast(2).takeLast(if (summary.isNotBlank()) 4 else 8).joinToString("\n") { (if (it.user) "User: " else "Assistant: ") + (if (it.user) it.text else stripThinking(it.text)).take(if (summary.isNotBlank()) 1500 else 400) }
                    val sys = systemPrompt(c, eye?.name ?: AiEngine.modelName(c)) +
                        (if (summary.isNotBlank()) "\n\n" + tr("Summary of this chat so far:", "Bu sohbetin şimdiye kadarki özeti:") + "\n" + summary else "") +
                        (if (earlier.isNotBlank()) "\n\n" + tr("Earlier in this chat:", "Bu sohbette daha önce:") + "\n" + earlier else "")
                    started = withContext(Dispatchers.Default) { runCatching { AiEngine.start(c, sys, eye) }.getOrDefault(false) }
                    sinceStart = sys.length
                    a.text = ""
                }
                if (!started) { a.text = tr("The model could not be opened. Pick another one in Models.", "Model açılamadı. Modeller'den başka birini seç.") + (AiEngine.lastError?.let { "\n\n$it" } ?: ""); return@launch }
                if (med != null && med.clip != null && !AiEngine.hears) { a.text = tr("This model cannot hear audio. Gemma 4 can.", "Bu model ses duyamıyor. Gemma 4 duyabilir."); return@launch }
                if (pic != null && !AiEngine.vision) { a.text = tr("This model cannot see pictures. Pick a vision model in Models.", "Bu model resim göremiyor. Modeller'den görsel bir model seç."); return@launch }
                sinceStart += full.length
                // room for a whole file of code in one answer (LiteRT-LM models take half of their context)
                val room = AiEngine.answerRoom(c)
                val answer = when {
                    med != null -> AiEngine.askMedia(c, full, med.frames, listOfNotNull(med.clip), room)
                    pic != null -> AiEngine.askPicture(c, full, pic.second, room, think = think, raw = true)
                    else -> AiEngine.ask(c, full, room, think = think, raw = true)
                }
                val t0 = System.currentTimeMillis()
                val raw = StringBuilder()
                try {
                    answer.collect { t ->
                        raw.append(t)
                        // a small model that goes round in circles (the same words again and again) is stopped there, as in CTS
                        val loop = ctsLoopStart(raw)
                        if (loop >= 0) { raw.setLength(loop); a.text = raw.toString().trimEnd(); throw LoopStop() }
                        a.text = raw.toString()
                        val sp = splitThinking(a.text)
                        if (a.secs == 0 && sp.thinking.isNotEmpty() && !sp.thinkingNow) a.secs = ((System.currentTimeMillis() - t0) / 1000).toInt().coerceAtLeast(1)
                        AiLive.progress(c, sp)
                    }
                } catch (_: LoopStop) {}
            } catch (e: Exception) { if (a.text.isEmpty() && e !is kotlinx.coroutines.CancellationException) a.text = if (e is CloudError) e.message.orEmpty() else tr("Error: ", "Hata: ") + (e.message ?: e.javaClass.simpleName) }
            finally { sinceStart += a.text.length; chat.busy = false; liveChats.remove(chat.id); AiLive.lastAnswer = stripThinking(a.text); onBusy(false); onSaved() }
        }
    }
    Column(Modifier.fillMaxSize()) {
        if (msgs.isEmpty()) Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            AiMascot(MascotStyle.load(c), busy, null, Modifier.size(120.dp, 108.dp))
            Text(tr("Ask anything", "Ne istersen sor"), color = AiInk, fontSize = 22.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 18.dp))
            Text(if (busy) tr("Working…", "Çalışıyor…") else tr("Idle", "Boşta"), color = AiSub, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
        }
        else LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp), state = list, reverseLayout = true, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // reversed: the newest message sits at the bottom and stays in view while the answer grows
            items(msgs.reversed()) { m ->
                if (m.user) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    SelectionContainer {
                        Text(m.text, color = Color.Black, fontSize = 15.sp,
                            modifier = Modifier.widthIn(max = 320.dp).clip(RoundedCornerShape(16.dp)).background(AiAccent).padding(12.dp))
                    }
                } else Column(Modifier.fillMaxWidth()) {
                    val live = busy && m === msgs.last()
                    AiSteps(m.steps, live)
                    if (m.text.isEmpty() && m.steps.isEmpty()) Text("…", color = AiSub, fontSize = 15.sp)
                    else if (m.text.isNotEmpty()) {
                        // a reasoning model's thinking is folded away above its answer; only the answer is copied and saved
                        val sp = splitThinking(m.text)
                        if (sp.thinking.isNotEmpty() || (live && sp.thinkingNow)) AiThinkBlock(sp.thinking, live && sp.thinkingNow, m.secs)
                        val ans = cleanAnswer(sp.answer)
                        if (ans.isNotBlank()) { if (live) AiMarkdown(ans, AiInk) else SelectionContainer { AiMarkdown(ans, AiInk) } }
                        if (!live && ans.isNotBlank()) AiCopyRow(ans)
                    }
                }
            }
        }
        AiRuns.question?.let { q -> if (busy) AiQuestionCard(q) }
        // the attached picture as a preview: a tap opens it big (cut the background, keep one part, save or share), the cross takes it away
        var picOpen by remember { mutableStateOf(false) }
        picture?.let { pic ->
            val thumb = remember(pic) { runCatching { android.graphics.BitmapFactory.decodeByteArray(pic.second, 0, pic.second.size)?.asImageBitmap() }.getOrNull() }
            Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (thumb != null) Image(thumb, null, Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)).clickable { picOpen = true }, contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                else PIcon("image", AiSub, 20.dp)
                Text(pic.first, color = AiSub, fontSize = 13.sp, maxLines = 1, modifier = Modifier.weight(1f).padding(start = 8.dp))
                Box(Modifier.size(36.dp).clickable { picture = null }, contentAlignment = Alignment.Center) { PIcon("close", AiSub, 16.dp) }
            }
            if (picOpen) AiPicEditor(pic, { picture = it }) { picOpen = false }
        }
        media?.let { m -> Row(Modifier.padding(horizontal = 16.dp).clickable { media = null }, verticalAlignment = Alignment.CenterVertically) { PIcon(if (m.clip != null) "music" else "video", AiSub, 16.dp); Text(m.name, color = AiSub, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp)) } }
        attached?.let { (n, _) -> Row(Modifier.padding(horizontal = 16.dp).clickable { attached = null }, verticalAlignment = Alignment.CenterVertically) { PIcon("document", AiSub, 16.dp); Text(n, color = AiSub, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp)) } }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.Bottom) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(AiInk.copy(alpha = .08f)).clickable { pickFile.launch(arrayOf("text/*", "application/json", "application/xml", "*/*")) }, contentAlignment = Alignment.Center) { PIcon("add", AiInk, 22.dp) }
            // phone control: white while on
            Box(Modifier.padding(start = 6.dp).size(44.dp).clip(CircleShape).background(if (phone) AiAccent else AiInk.copy(alpha = .08f)).clickable {
                phone = !phone; AiPhone.setOn(c, phone)
                if (phone && AiHands.live == null) com.umutk.pulse.features.A11yRepair.enableOrOpen(c, AiHands.CLS)
            }, contentAlignment = Alignment.Center) { PIcon("touch", if (phone) Color.Black else AiInk, 20.dp) }
            Box(Modifier.weight(1f).padding(horizontal = 8.dp).clip(RoundedCornerShape(22.dp)).background(AiInk.copy(alpha = .06f)).padding(horizontal = 16.dp, vertical = 11.dp)) {
                androidx.compose.foundation.text.BasicTextField(input, { input = it }, Modifier.fillMaxWidth(), textStyle = androidx.compose.ui.text.TextStyle(color = AiInk, fontSize = 16.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(AiAccent), maxLines = 5,
                    decorationBox = { inner -> Box { if (input.isEmpty()) Text(tr("Message", "Mesaj"), color = AiSub, fontSize = 16.sp); inner() } })
            }
            // the voice: Google's own speech recognition (no model to download); what is heard goes into the box
            val speak = rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { r ->
                val t = r.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
                if (!t.isNullOrBlank()) input = if (input.isBlank()) t else input.trimEnd() + " " + t
            }
            if (!busy) Box(Modifier.size(44.dp).clip(CircleShape).background(AiInk.copy(alpha = .08f)).clickable {
                runCatching { speak.launch(android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, java.util.Locale.getDefault().toLanguageTag())) }
            }, contentAlignment = Alignment.Center) { PIcon("mic", AiInk, 20.dp) }
            if (busy) Box(Modifier.size(44.dp).clip(CircleShape).background(AiAccent).clickable { chat.job?.cancel(); chat.busy = false; onBusy(false) }, contentAlignment = Alignment.Center) { PIcon("stop", Color.Black, 18.dp) }
            else Box(Modifier.size(44.dp).clip(CircleShape).background(AiAccent).clickable { send() }, contentAlignment = Alignment.Center) { PIcon("forward", Color.Black, 20.dp) }
        }
    }
}

private class LoopStop : Exception()

/** A video's frames (JPEG) or a sound (WAV, 16 kHz mono) to ask about. */
private class AiMedia(val name: String, val frames: List<ByteArray>, val clip: ByteArray?)

/** A video becomes up to 8 frames spread over it; a sound becomes 16 kHz mono WAV (the first 30 s). Null when it cannot be read. */
private fun mediaFrom(c: Context, u: Uri, type: String): AiMedia? = runCatching {
    val name = runCatching { c.contentResolver.query(u, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } }.getOrNull() ?: "media"
    if (type.startsWith("video/")) {
        val r = android.media.MediaMetadataRetriever()
        try {
            r.setDataSource(c, u)
            val ms = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val n = 8
            val frames = (0 until n).mapNotNull { i ->
                val at = if (ms > 0) ms * (2 * i + 1) / (2 * n) * 1000 else 0L
                r.getFrameAtTime(at, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { b ->
                    val k = (768f / maxOf(b.width, b.height)).coerceAtMost(1f)
                    val s = if (k < 1f) android.graphics.Bitmap.createScaledBitmap(b, (b.width * k).toInt(), (b.height * k).toInt(), true) else b
                    java.io.ByteArrayOutputStream().also { s.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, it) }.toByteArray()
                }
            }
            if (frames.isEmpty()) null else AiMedia(name, frames, null)
        } finally { runCatching { r.release() } }
    } else if (type.contains("wav") || name.endsWith(".wav", true)) c.contentResolver.openInputStream(u)?.use { it.readBytes() }?.let { AiMedia(name, emptyList(), it) }
    else null
}.getOrNull()

/** A reasoning model's thinking: one quiet line ("Thinking…" while it thinks, "Thought for 12 s" after), opened with a tap. */
@Composable
private fun AiThinkBlock(text: String, live: Boolean, secs: Int) {
    var open by remember { mutableStateOf(false) }
    val glow = if (live) androidx.compose.animation.core.rememberInfiniteTransition(label = "think").animateFloat(.45f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(700), androidx.compose.animation.core.RepeatMode.Reverse), label = "a").value else 1f
    Column(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable { open = !open }.background(AiInk.copy(alpha = .06f)).padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            PIcon("light", AiSub, 15.dp, Modifier.alpha(glow))
            Text(when {
                live -> tr("Thinking…", "Düşünüyor…")
                secs > 0 -> tr("Thought for $secs s", "$secs sn düşündü")
                else -> tr("Thought", "Düşündü")
            }, color = AiSub, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp).alpha(glow))
            PIcon("chevron", AiSub, 13.dp, Modifier.padding(start = 6.dp).graphicsLayer { rotationZ = if (open) 90f else 0f })
        }
        // while it thinks, its newest line shows under the closed block, so the wait does not look empty
        if (!open && live) text.lineSequence().lastOrNull { it.isNotBlank() }?.let { line ->
            Text(line.trim(), color = AiSub.copy(alpha = .7f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, modifier = Modifier.padding(start = 12.dp, top = 4.dp))
        }
        androidx.compose.animation.AnimatedVisibility(open && text.isNotBlank()) {
            Row(Modifier.padding(top = 6.dp, start = 4.dp).height(IntrinsicSize.Min)) {
                Box(Modifier.width(2.dp).fillMaxHeight().background(AiSub.copy(alpha = .35f)))
                androidx.compose.runtime.key(text) { SelectionContainer { Text(text, color = AiSub, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(start = 10.dp)) } }
            }
        }
    }
}

/** Settings of Pulse AI: the floating mascot, the bar over the screen (in Pulse AI's orange), and the mascot's own settings. */
/** A switch of Pulse AI: white when on (its track and thumb), grey when off. */
@Composable
private fun AiSwitch(on: Boolean, onChange: (Boolean) -> Unit) {
    androidx.compose.material3.Switch(checked = on, onCheckedChange = onChange, colors = androidx.compose.material3.SwitchDefaults.colors(
        checkedThumbColor = Color.Black, checkedTrackColor = Color.White, checkedBorderColor = Color.White,
        uncheckedThumbColor = Color(0xFF9A9A9A), uncheckedTrackColor = Color(0xFF2A2A2A), uncheckedBorderColor = Color(0xFF2A2A2A)))
}

@Composable
private fun AiSettingsDialog(onClose: () -> Unit, onModels: () -> Unit) {
    val c = LocalContext.current
    var buddyOn by remember { mutableStateOf(AiBuddyService.enabled(c)) }
    var bar by remember { mutableStateOf(AiBuddyService.barStyle(c)) }
    var buddySettings by remember { mutableStateOf(false) }
    if (buddySettings) AiBuddySettingsDialog { buddySettings = false; AiBuddyService.live?.refresh() }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxWidth().padding(16.dp).clip(RoundedCornerShape(24.dp)).background(Color.Black).border(1.dp, AiInk.copy(alpha = .16f), RoundedCornerShape(24.dp)).verticalScroll(rememberScrollState()).padding(vertical = 20.dp)) {
            Text(tr("Settings", "Ayarlar"), color = AiInk, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Floating mascot", "Yüzen maskot"), color = AiInk, fontSize = 15.sp, modifier = Modifier.weight(1f))
                AiSwitch(buddyOn, { on ->
                    if (on && !com.umutk.pulse.Compat.canOverlay(c)) {
                        runCatching { c.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + c.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    } else { buddyOn = on; AiBuddyService.setEnabled(c, on) }
                })
            }
            // the floating chat bubble (Claude Chat's): over every app, it opens the chat as a panel
            var bubbleOn by remember { mutableStateOf(AiFloat.on(c)) }
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Floating chat bubble", "Yüzen sohbet balonu"), color = AiInk, fontSize = 15.sp)
                    Text(tr("Over every app; opens the chat as a panel", "Her uygulamanın üstünde; sohbeti panel olarak açar"), color = AiSub, fontSize = 12.sp)
                }
                AiSwitch(bubbleOn, { on ->
                    if (on && !com.umutk.pulse.Compat.canOverlay(c)) {
                        runCatching { c.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + c.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    } else { bubbleOn = on; AiFloat.set(c, on) }
                })
            }
            Text(tr("Bar", "Çubuk"), color = AiSub, fontSize = 12.sp, modifier = Modifier.padding(start = 24.dp, top = 8.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("island" to tr("Island", "Ada"), "pill" to tr("Pill", "Hap"), "line" to tr("Line", "Çizgi"), "curtain" to tr("Curtain", "Perde"), "off" to tr("Off", "Kapalı")).forEach { (k, l) ->
                    Text(l, color = if (bar == k) Color.Black else AiInk, fontSize = 13.sp,
                        modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (bar == k) AiAccent else Color(0xFF2A2A2A)).clickable {
                            if (k in setOf("pill", "line", "curtain") && !com.umutk.pulse.Compat.canOverlay(c)) runCatching { c.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + c.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            else { bar = k; AiBuddyService.setBarStyle(c, k); AiBuddyService.update(c) }
                        }.padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
            // with the Island as the bar: the answer as it is written, and the turning light around it
            if (bar == "island") {
                var islandText by remember { mutableStateOf(AiFloat.islandText(c)) }
                var islandRing by remember { mutableStateOf(AiFloat.islandRing(c)) }
                Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Answer in the Island", "Yanıt adada"), color = AiInk, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    AiSwitch(islandText, { islandText = it; AiFloat.setIslandText(c, it) })
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Ring light around the Island", "Ada çevresinde halka ışığı"), color = AiInk, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    AiSwitch(islandRing, { islandRing = it; AiFloat.setIslandRing(c, it) })
                }
            }
            Row(Modifier.fillMaxWidth().clickable { buddySettings = true }.padding(horizontal = 24.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("settings", AiInk, 20.dp); Text(tr("Mascot settings", "Maskot ayarları"), color = AiInk, fontSize = 15.sp, modifier = Modifier.padding(start = 12.dp))
            }
            // Pulse AI may read the shared saves (CTS, keyboard, Notes) when a question is about them
            var savesOn by remember { mutableStateOf(AiSaves.on(c)) }
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("bookmark", AiInk, 20.dp)
                Text(tr("Read my saves", "Kayıtlarımı oku"), color = AiInk, fontSize = 15.sp, modifier = Modifier.padding(start = 12.dp).weight(1f))
                AiSwitch(savesOn, { savesOn = it; AiSaves.setOn(c, it) })
            }
            // a reasoning model may think before it answers (slower; the thinking shows folded above the answer) or answer at once
            var thinkOn by remember { mutableStateOf(AiThinkPref.on(c)) }
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("light", AiInk, 20.dp)
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(tr("Think before answering", "Yanıtlamadan önce düşün"), color = AiInk, fontSize = 15.sp)
                    Text(tr("Slower; off answers at once", "Daha yavaş; kapalıyken hemen yanıtlar"), color = AiSub, fontSize = 12.sp)
                }
                AiSwitch(thinkOn, { thinkOn = it; AiThinkPref.set(c, it) })
            }
            // how the models answer
            AiTuneRows(AiInk, AiSub, AiAccent)
            // phone control: on a hidden screen of its own, and how much it asks
            var hiddenOn by remember { mutableStateOf(AiPhone.hidden(c)) }
            var askAll by remember { mutableStateOf(AiPhone.askAll(c)) }
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("eyeOff", AiInk, 20.dp)
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(tr("Use the phone in the background", "Telefonu arka planda kullan"), color = AiInk, fontSize = 15.sp)
                    Text(tr("On a hidden screen; root or Shizuku", "Gizli bir ekranda; root ya da Shizuku"), color = AiSub, fontSize = 12.sp)
                }
                AiSwitch(hiddenOn, { hiddenOn = it; AiPhone.setHidden(c, it) })
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("shield", AiInk, 20.dp)
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(tr("Ask before every tap", "Her dokunuştan önce sor"), color = AiInk, fontSize = 15.sp)
                    Text(tr("Off: only before sending, paying, deleting", "Kapalı: yalnızca gönderme, ödeme, silmeden önce"), color = AiSub, fontSize = 12.sp)
                }
                AiSwitch(askAll, { askAll = it; AiPhone.setAskAll(c, it) })
            }
            // the model in use; a tap opens the Models page (pick, download or remove a model there)
            Row(Modifier.fillMaxWidth().clickable { onModels() }.padding(horizontal = 24.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("download", AiInk, 20.dp)
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(tr("Model", "Model"), color = AiInk, fontSize = 15.sp)
                    Text(AiCloud.active(c)?.name ?: AiEngine.chosenModel(LocalContext.current)?.name ?: tr("none chosen", "seçilmedi"), color = AiSub, fontSize = 12.sp)
                }
            }
            TextButton(onClose, Modifier.align(Alignment.End).padding(end = 12.dp)) { Text(tr("Done", "Tamam"), color = AiAccent) }
        }
    }
}

/** A text file for the chat: its name and up to 12 000 characters of it. */
private fun readAttachment(c: Context, u: Uri): Pair<String, String>? = runCatching {
    val name = c.contentResolver.query(u, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "file"
    val bytes = c.contentResolver.openInputStream(u)!!.use { ins -> val b = ByteArray(200_000); var n = 0; while (n < b.size) { val k = ins.read(b, n, b.size - n); if (k < 0) break; n += k }; b.copyOf(n) }
    name to String(bytes, Charsets.UTF_8).replace("\u0000", "").take(12_000)
}.getOrNull()

@Composable
internal fun LyricsJobProgress(showStop: Boolean) {
    val c = LocalContext.current
    val job = com.umutk.pulse.extras.lyrics.LyricsBatchJob
    var tick by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedVisible(Unit) { while (true) { tick = System.currentTimeMillis(); delay(1000) } }
    val el = ((tick - job.startedAt) / 1000).coerceAtLeast(0)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(job.now.ifEmpty { tr("Starting…", "Başlıyor…") }, color = T.text, fontSize = 14.sp, maxLines = 2)
        PProgress(job.frac, Modifier.fillMaxWidth())
        Text("%d%%  ·  %d:%02d".format((job.frac * 100).toInt(), el / 60, el % 60) + (if (job.total > 1) "  ·  ${job.done} / ${job.total}" else ""), color = T.sub, fontSize = 12.sp)
        val lines = job.live.lines().filter { it.startsWith("[") && it.length > 3 && it[1].isDigit() }.takeLast(6)
        if (lines.isEmpty()) Text(tr("The first lines appear after the first minute of the song.", "İlk satırlar şarkının ilk dakikasından sonra çıkar."), color = T.sub, fontSize = 12.sp)
        else Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { lines.forEach { Text(it, color = T.text, fontSize = 12.sp, maxLines = 1) } }
        if (showStop) TextButton({ com.umutk.pulse.extras.lyrics.LyricsBatchJob.cancel(c) }) { Text(tr("Stop", "Durdur"), color = AiAccent) }
    }
}

/**
 * The lyrics' AI step inside Pulse: a window that shows what the AI is doing (how far, how long, the lines as they come). The work itself runs in the
 * background service, so Hide (or Back) only closes this window: it goes on, a notification shows it, and the lyrics appear where they were asked for when
 * they are ready. Stop ends it. [onDone] gets the LRC text when the song is finished (empty when the lyrics came from the search), null when this window closes first.
 */
@Composable
fun AiLyricsDialog(path: String, title: String, artist: String, onDone: (String?) -> Unit) {
    val c = LocalContext.current
    var err by remember { mutableStateOf<String?>(null) }
    val startTick = remember { com.umutk.pulse.extras.lyrics.LyricsBatchJob.doneTick }
    LaunchedEffect(path) {
        if (!Transcriber.ready(c)) { err = tr("No model that hears yet: Pulse AI > Models (Gemma 4 E2B).", "Henüz ses duyan model yok: Pulse AI > Modeller (Gemma 4 E2B)."); return@LaunchedEffect }
        com.umutk.pulse.extras.lyrics.LyricsBatchJob.startOne(c, path, title, artist)
    }
    val tick = com.umutk.pulse.extras.lyrics.LyricsBatchJob.doneTick
    LaunchedEffect(tick) {
        if (tick > startTick && com.umutk.pulse.extras.lyrics.LyricsBatchJob.lastPath == path) onDone(com.umutk.pulse.extras.lyrics.LyricsBatchJob.lastLrc)
    }
    WinAlert(onDismissRequest = { onDone(null) },
        title = { Text(tr("Timed lyrics", "Zamanlı sözler")) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val e = err
            if (e != null) Text(e) else {
                LyricsJobProgress(showStop = false)
                Text(tr("You can close this window: it goes on in the background and the lyrics appear when it is done.", "Bu pencereyi kapatabilirsin: arka planda sürer, bitince sözler gelir."), color = T.sub, fontSize = 12.sp)
            }
        } },
        confirmButton = { TextButton({ onDone(null) }) { Text(if (err != null) tr("Close", "Kapat") else tr("Hide", "Gizle")) } },
        dismissButton = if (err == null) ({ TextButton({ com.umutk.pulse.extras.lyrics.LyricsBatchJob.cancel(c); onDone(null) }) { Text(tr("Stop", "Durdur")) } }) else null)
}

