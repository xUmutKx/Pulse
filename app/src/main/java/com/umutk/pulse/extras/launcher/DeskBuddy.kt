package com.umutk.pulse.extras.launcher

import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import com.umutk.pulse.Icon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sin

/*
 * The desktop assistant of the Windows and Linux desktops: a small animated character (Pulse's own: Pip the dog, Miso the cat, Bolt the robot,
 * Hoot the owl, Ember the dragon: Kali's default, it walks and flies) that lives on the desktop. Off until it is turned on (Mouse and Touchpad's neighbour page, "Desktop assistant").
 *  - it idles, walks along the desktop now and then, sits, and falls asleep when left alone; drag it anywhere, the place is kept;
 *  - a tap opens its conversation window (a terminal on the Linux desktops, a yellow balloon on the Windows ones): it understands
 *    commands in English and Turkish (open the terminal, files, task manager, system monitor, settings, an app by its name; the time,
 *    the date, the battery), quick-action buttons open the desktop's tools, and anything else goes to Pulse AI when a model is set up;
 *  - the microphone listens (the phone's speech recogniser), and the answers can be read aloud;
 *  - a long press: hide it, its settings.
 */
object DeskBuddy {
    val KINDS = listOf("boss", "aria", "kai", "sheru", "dog", "dragon", "cat", "robot", "rivet", "owl", "rover")
    fun kindName(k: String) = when (k) { "aria" -> "Aria"; "kai" -> "Kai"; "boss" -> tr("White Sheru Bhai", "Beyaz Sheru Bhai"); "sheru" -> "Sheru Bhai"; "rivet" -> tr("Rivet the tracked robot", "Paletli robot Rivet"); "rover" -> tr("Rover the retriever", "Av köpeği Rover"); "dog" -> tr("Pip the dog", "Köpek Pip"); "dragon" -> tr("Ember the dragon", "Ejderha Ember"); "cat" -> tr("Miso the cat", "Kedi Miso"); "robot" -> tr("Bolt the robot", "Robot Bolt"); else -> tr("Hoot the owl", "Baykuş Hoot") }
    private fun short(k: String) = when (k) { "aria" -> "Aria"; "kai" -> "Kai"; "sheru", "boss" -> "Sheru"; "rivet" -> "Rivet"; "rover" -> "Rover"; "dog" -> "Pip"; "dragon" -> "Ember"; "cat" -> "Miso"; "robot" -> "Bolt"; else -> "Hoot" }

    fun on() = LauncherPrefs.lxOn("buddy.on", false)
    // Kali's own character is the dragon; the other desktops start with the dog
    fun kind() = LauncherPrefs.lxStr("buddy.kind", if (LauncherPrefs.look == "kali") "dragon" else "dog").takeIf { it in KINDS } ?: "dog"
    fun flies() = kind() == "dragon" || kind() == "owl" || kind() == "sheru"
    fun walks() = LauncherPrefs.lxOn("buddy.walk", true)
    fun speaks() = LauncherPrefs.lxOn("buddy.speak", false)
    fun useAi() = LauncherPrefs.lxOn("buddy.ai", true)
    fun name() = short(kind())
    fun human(k: String = kind()) = k == "aria" || k == "kai"
    /** How big it is on the desktop. */
    fun sizeDp() = when (LauncherPrefs.lxStr("buddy.size", "m")) { "s" -> 60; "l" -> 104; "xl" -> 140; else -> 76 } + if (human()) 14 else if (kind() == SheruBoss.KIND) 40 else if (kind() == Rivet.KIND) 34 else 0
    /** Voice activation: it listens while the desktop is in sight and answers when its name is said first. */
    fun wakes() = LauncherPrefs.lxOn("buddy.wake", false)
    /** When the last win was: paper falls for a moment. */
    var party by mutableLongStateOf(0L)
    /** The voice is talking now (the mouth moves with it). */
    var voicing by mutableStateOf(false)

    /** Hidden until the next start of the launcher (the long-press menu's Hide); the setting turns it off for good. */
    var hidden by mutableStateOf(false)
    var chat by mutableStateOf(false)
    var pose by mutableStateOf("idle")
    var thinking by mutableStateOf(false)
    var listening by mutableStateOf(false)
    var lastTouch by mutableLongStateOf(System.currentTimeMillis())
    /** The conversation: (from the person, text). */
    val lines = mutableStateListOf<Pair<Boolean, String>>()

    /** What was said after its name while its window was shut: the window answers it as it opens ("" only opens it). */
    var heard by mutableStateOf<String?>(null)

    fun poke() { lastTouch = System.currentTimeMillis(); if (pose == "sleep") pose = "idle" }

    // ---- what it understands ----

    private fun has(t: String, vararg w: String) = w.any { t.contains(it) }

    /** The reply to [text]: a command done at once, or null when it is a question for Pulse AI. */
    internal fun command(ctx: Context, look: String, text: String): String? {
        val t = text.lowercase(java.util.Locale.ROOT).trim()
        val linux = look in LINUX_LOOKS
        fun open(route: String, title: String): String { DesktopWindows.open(route, title); pose = "idle"; return tr("Opening $title.", "$title açılıyor.") }
        val apps = if (linux) LinuxApps.of(look) else emptyList()
        fun lx(id: String) = apps.firstOrNull { it.id == id }
        return when {
            t.isEmpty() -> null
            has(t, "help", "yardım", "neler yapabil", "what can you") -> tr(
                "Try: a joke, a story, a game (guess, quiz, memory), open terminal, files, task manager, system monitor, settings, mouse, open <app>, time, date, battery, sit, walk, fly, sleep, hide. Anything else I ask Pulse AI.",
                "Deneyin: fıkra, hikâye, oyun (tahmin, bilgi yarışması, hafıza), terminal aç, dosyalar, görev yöneticisi, sistem izleyici, ayarlar, fare, <uygulama> aç, saat, tarih, pil, otur, yürü, uç, uyu, gizlen. Gerisini Pulse AI'a sorarım.")
            has(t, "terminal", "uçbirim", "konsol", "console", "shell", "kabuk") -> open("page:terminal", lx("term")?.let { tr(it.en, it.trName) } ?: "Terminal")
            has(t, "task manager", "görev yönet", "processes", "işlemler") -> open("page:taskmgr", tr("Task Manager", "Görev Yöneticisi"))
            has(t, "system monitor", "sistem izle", "monitor", "performans", "performance", "cpu", "ram ") ->
                if (linux) open("linux:sysmon", lx("mon")?.let { tr(it.en, it.trName) } ?: tr("System Monitor", "Sistem İzleyici")) else open("page:performance", tr("Performance", "Performans"))
            has(t, "file", "dosya", "folder", "klasör", "thunar", "dolphin", "nemo", "explorer", "gezgin") -> open("page:filestabs", lx("files")?.let { tr(it.en, it.trName) } ?: tr("Files", "Dosyalar"))
            has(t, "mouse", "fare", "cursor", "imleç", "touchpad") -> open("page:pointer", tr("Mouse and Touchpad", "Fare ve dokunmatik yüzey"))
            has(t, "kali tool", "kali araç", "hacking", "pentest") && look == "kali" -> open("linux:kali", tr("Kali Tools", "Kali Araçları"))
            has(t, "linux program", "linux app", "linux uygulama") && linux -> open("linux:apps", tr("Linux Programs", "Linux Programları"))
            has(t, "recycle", "trash", "çöp", "geri dönüşüm") -> open("page:recycle", tr("Recycle Bin", "Geri Dönüşüm Kutusu"))
            has(t, "assistant setting", "asistan ayar", "your setting", "senin ayar") -> open("page:buddy", tr("Desktop assistant", "Masaüstü asistanı"))
            has(t, "setting", "ayar", "control panel", "denetim masası") -> if (linux) open("linux:settings", tr("Settings", "Ayarlar")) else open("win:lsettings", tr("Settings", "Ayarlar"))
            has(t, "what time", "saat kaç", "time is it", "saat") && !has(t, "alarm") ->
                tr("It's ", "Saat ") + java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date()) + "."
            has(t, "date", "tarih", "bugün ne", "what day", "hangi gün") ->
                java.text.SimpleDateFormat("EEEE, d MMMM yyyy", java.util.Locale.forLanguageTag(tr("en", "tr"))).format(java.util.Date()) + "."
            has(t, "battery", "pil", "şarj") -> {
                val bm = ctx.getSystemService(android.os.BatteryManager::class.java)
                val p = bm?.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
                val ch = bm?.isCharging == true
                if (p < 0) tr("I can't read the battery.", "Pili okuyamıyorum.") else tr("The battery is at $p%", "Pil %$p") + (if (ch) tr(", charging.", ", şarj oluyor.") else ".")
            }
            has(t, "fly", "uç") && flies() -> { pose = "fly"; tr("Up I go!", "Uçuyorum!") }
            has(t, "sit", "otur") -> { pose = "sit"; tr("Sitting.", "Oturdum.") }
            has(t, "walk", "yürü", "gez") -> { pose = "walk"; tr("Off for a walk!", "Biraz geziniyorum!") }
            has(t, "sleep", "uyu") -> { pose = "sleep"; tr("Good night… zzz", "İyi geceler… zzz") }
            has(t, "hide", "gizlen", "kaybol", "go away", "git") -> { chat = false; hidden = true; tr("Bye! Turn me on again in the desktop assistant settings.", "Görüşürüz! Beni masaüstü asistanı ayarlarından geri açabilirsiniz.") }
            has(t, "hello", "hi ", "merhaba", "selam", "hey") && t.length < 24 -> tr("Hi! I'm ${name()}. What shall we do?", "Merhaba! Ben ${name()}. Ne yapalım?")
            // the Kali tools, in a few words, without any model (32-bit phones have none)
            has(t, "what is", "nedir", "ne işe yarar", "what does", "explain", "anlat") && TOOLS.keys.any { t.contains(it) } ->
                TOOLS.entries.first { t.contains(it.key) }.value.let { tr(it.first, it.second) }
            t.startsWith("open ") || t.endsWith(" aç") || t.endsWith(" ac") || t.startsWith("aç ") -> {
                val q = t.removePrefix("open ").removePrefix("aç ").removeSuffix(" aç").removeSuffix(" ac").trim()
                // a program of the Linux desktop first (by its name on this desktop or its Turkish one), then a phone app
                val own = if (q.length >= 3) apps.firstOrNull { it.en.lowercase().contains(q) || it.trName.lowercase().contains(q) } else null
                if (own != null) return open(own.route, tr(own.en, own.trName))
                openApp(ctx, q) ?: tr("I couldn't find an app called \"$q\".", "\"$q\" adında bir uygulama bulamadım.")
            }
            else -> null
        }
    }

    /** What the well-known tools are, in a sentence (English, Turkish). */
    private val TOOLS = mapOf(
        "nmap" to Pair("Nmap scans a network for live hosts, open ports and the services behind them.", "Nmap bir ağdaki açık makineleri, portları ve arkalarındaki hizmetleri tarar."),
        "metasploit" to Pair("Metasploit is a framework to test known weaknesses of a system you are allowed to test.", "Metasploit, test etme iznin olan bir sistemin bilinen açıklarını denemek için bir çatıdır."),
        "wireshark" to Pair("Wireshark shows the packets going over a network, one by one.", "Wireshark bir ağdan geçen paketleri tek tek gösterir."),
        "aircrack" to Pair("Aircrack-ng checks the security of Wi-Fi networks you own.", "Aircrack-ng kendi Wi-Fi ağlarının güvenliğini denetler."),
        "john" to Pair("John the Ripper tests how strong password hashes are.", "John the Ripper parola özetlerinin ne kadar güçlü olduğunu sınar."),
        "hydra" to Pair("Hydra tries many logins against a service, to test weak passwords.", "Hydra zayıf parolaları sınamak için bir hizmete çok sayıda giriş dener."),
        "sqlmap" to Pair("sqlmap finds and tests SQL injection holes in a web site.", "sqlmap bir web sitesindeki SQL enjeksiyon açıklarını bulur ve dener."),
        "burp" to Pair("Burp Suite sits between the browser and a site to inspect and change the requests.", "Burp Suite tarayıcı ile site arasına girip istekleri inceler ve değiştirir."),
        "nikto" to Pair("Nikto scans a web server for old software and risky files.", "Nikto bir web sunucusunu eski yazılım ve riskli dosyalar için tarar."),
        "kali" to Pair("Kali Linux is a Debian-based system with security testing tools in it.", "Kali Linux, güvenlik testi araçları olan Debian tabanlı bir sistemdir."),
        "xfce" to Pair("Xfce is a light desktop for Linux, the one Kali uses by default.", "Xfce, Linux için hafif bir masaüstüdür; Kali varsayılan olarak onu kullanır."),
        "proot" to Pair("PRoot runs a Linux system inside Android without root; it is what the terminal here runs on.", "PRoot, root olmadan Android içinde Linux çalıştırır; buradaki terminal onun üstünde."),
        "tcpdump" to Pair("tcpdump prints the packets that pass a network interface.", "tcpdump bir ağ arayüzünden geçen paketleri yazdırır."),
        "netcat" to Pair("Netcat reads and writes data over a network connection, a Swiss knife for ports.", "Netcat bir ağ bağlantısı üzerinden veri okur ve yazar; portlar için çakı gibidir."),
    )

    /** Starts the phone app whose name matches [q]; the reply, or null when none matches. */
    private fun openApp(ctx: Context, q: String): String? {
        if (q.isBlank()) return null
        val pm = ctx.packageManager
        val all = runCatching { pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0) }.getOrNull().orEmpty()
        val named = all.map { it to it.loadLabel(pm).toString() }
        val hit = named.firstOrNull { it.second.equals(q, true) } ?: named.firstOrNull { it.second.lowercase().startsWith(q) } ?: named.firstOrNull { it.second.lowercase().contains(q) } ?: return null
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName(hit.first.activityInfo.packageName, hit.first.activityInfo.name)
        startApp(ctx, i, false)
        return tr("Opening ${hit.second}.", "${hit.second} açılıyor.")
    }

    /** A question for Pulse AI: the answer, or why there is none. */
    internal suspend fun ask(ctx: Context, text: String): String = withContext(Dispatchers.IO) {
        val cloud = if (useAi()) runCatching { com.umutk.pulse.extras.ai.AiCloud.active(ctx) }.getOrNull() else null
        val ready = com.umutk.pulse.extras.ai.aiSupported && android.os.Process.is64Bit() && runCatching { com.umutk.pulse.extras.ai.AiEngine.chosenId(ctx) != null }.getOrDefault(false)
        if (!useAi() || (!ready && cloud == null)) return@withContext tr(
            "I only know my commands for that (say \"help\"). Set up a Pulse AI model, on the phone or online, and I can answer questions too.",
            "Bunun için yalnızca komutlarımı biliyorum (\"yardım\" deyin). Telefonda ya da çevrimiçi bir Pulse AI modeli kurulursa soruları da yanıtlarım.")
        val sys = tr(
            "You are ${name()}, a friendly desktop assistant character in the Pulse launcher on an Android phone. Answer in the user's language, in at most three short sentences, plain text, no Markdown.",
            "Sen ${name()}'sin, Android telefondaki Pulse başlatıcısında masaüstünde yaşayan sevimli bir asistan karakterisin. Kullanıcının dilinde, en fazla üç kısa cümleyle, düz metinle yanıt ver, Markdown kullanma.") + " " + BuddyMind.manner() + (if (LauncherPrefs.lxOn("buddy.memory", false) && lines.size > 1) "\n" + lines.dropLast(1).takeLast(8).joinToString("\n") { (if (it.first) "User: " else "You: ") + it.second.take(300) } else "")
        // the online model the person chose in Pulse AI (32-bit phones have only that one)
        if (cloud != null) return@withContext runCatching {
            val msgs = org.json.JSONArray().put(org.json.JSONObject().put("role", "system").put("content", sys)).put(org.json.JSONObject().put("role", "user").put("content", text.take(1500)))
            com.umutk.pulse.extras.ai.AiCloud.chat(ctx, cloud, msgs).text.trim()
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: tr("Pulse AI couldn't answer just now.", "Pulse AI şu an yanıt veremedi.")
        runCatching { com.umutk.pulse.extras.ai.AiEngine.once(ctx, sys, text.take(1500), 320) }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: tr("Pulse AI couldn't answer just now.", "Pulse AI şu an yanıt veremedi.")
    }

    // ---- voice ----

    private var tts: android.speech.tts.TextToSpeech? = null
    private var ttsReady = false
    private var waiting: String? = null
    /** Who is speaking now: each has a voice of its own. */
    private var voiceOf = ""
    fun say(ctx: Context, text: String, who: String = kind()) {
        if (!speaks()) return
        voiceOf = who
        val t = tts
        if (t != null && ttsReady) { speak(t, text); return }
        waiting = text
        if (t != null) return
        tts = android.speech.tts.TextToSpeech(ctx.applicationContext) { st ->
            val made = tts
            if (st != android.speech.tts.TextToSpeech.SUCCESS || made == null) { tts = null; return@TextToSpeech }
            ttsReady = true
            made.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                override fun onStart(id: String?) { voicing = true }
                override fun onDone(id: String?) { voicing = false }
                @Deprecated("Deprecated in Java") override fun onError(id: String?) { voicing = false }
                override fun onStop(id: String?, cut: Boolean) { voicing = false }
            })
            waiting?.let { speak(made, it) }; waiting = null
        }
    }
    /** A woman's or a man's voice of the language, by the names the engines give theirs; where there is none, the pitch does it. */
    private fun speak(t: android.speech.tts.TextToSpeech, text: String) {
        val tag = if (text.any { it in '\u0900'..'\u097F' }) "hi-IN" else BuddyMind.tag()
        val loc = java.util.Locale.forLanguageTag(tag)
        runCatching { t.language = loc }
        val want = LauncherPrefs.lxStr("buddy.voice", "auto").let { if (it != "auto" && voiceOf == kind()) it else if (voiceOf == "shandu" || voiceOf == "gendu" || voiceOf == "kai" || voiceOf == "sheru" || voiceOf == SheruBoss.KIND) "m" else if (voiceOf == "aria") "f" else "" }
        val hit = if (want.isEmpty()) null else runCatching {
            t.voices.orEmpty().filter { it.locale.language == loc.language && !it.isNetworkConnectionRequired }.firstOrNull { v ->
                val n = v.name.lowercase()
                if (want == "f") n.contains("female") || n.contains("-sfg-") || n.contains("-tpf-") || n.contains("-iob-") || n.contains("-hia-") || n.contains("-efu-")
                else (n.contains("male") && !n.contains("female")) || n.contains("-tpd-") || n.contains("-iom-") || n.contains("-iol-") || n.contains("-hie-") || n.contains("-ama-")
            }
        }.getOrNull()
        if (hit != null) runCatching { t.voice = hit }
        t.setPitch(when { voiceOf == "shandu" -> .56f; voiceOf == "gendu" -> .68f; voiceOf == "sheru" || voiceOf == SheruBoss.KIND -> if (hit != null) .82f else .66f; hit != null -> 1f; want == "m" -> .78f; want == "f" -> 1.12f; else -> 1.2f })
        t.setSpeechRate(when (BuddyMind.mood()) { "calm" -> .9f; "cheer" -> 1.08f; else -> 1f })
        t.speak(text, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "buddy")
    }
    /** Stops talking. */
    fun hush() { waiting = null; voicing = false; runCatching { tts?.stop() } }

    private var rec: android.speech.SpeechRecognizer? = null
    /** Listens once with the phone's speech recogniser; [heard] gets the words. */
    fun listen(ctx: Context, quiet: Boolean = false, heard: (String) -> Unit, fail: (String) -> Unit) {
        val act = generateSequence(ctx) { (it as? android.content.ContextWrapper)?.baseContext }.firstOrNull { it is android.app.Activity } as? android.app.Activity
        if (androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            if (act != null) androidx.core.app.ActivityCompat.requestPermissions(act, arrayOf(android.Manifest.permission.RECORD_AUDIO), 4711)
            fail(tr("Allow the microphone, then tap it again.", "Mikrofona izin verin, sonra yeniden dokunun.")); return
        }
        if (!android.speech.SpeechRecognizer.isRecognitionAvailable(ctx)) { fail(tr("This phone has no speech recognition.", "Bu telefonda konuşma tanıma yok.")); return }
        val r = rec ?: android.speech.SpeechRecognizer.createSpeechRecognizer(ctx.applicationContext).also { rec = it }
        r.setRecognitionListener(object : android.speech.RecognitionListener {
            override fun onReadyForSpeech(p: android.os.Bundle?) { listening = !quiet }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() { listening = false }
            override fun onError(e: Int) { listening = false; fail(if (e == android.speech.SpeechRecognizer.ERROR_NO_MATCH || e == android.speech.SpeechRecognizer.ERROR_SPEECH_TIMEOUT) tr("I didn't catch that.", "Anlayamadım.") else tr("Listening stopped (error $e).", "Dinleme durdu (hata $e).")) }
            override fun onResults(b: android.os.Bundle?) { listening = false; b?.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.takeIf { it.isNotBlank() }?.let(heard) ?: fail(tr("I didn't catch that.", "Anlayamadım.")) }
            override fun onPartialResults(b: android.os.Bundle?) {}
            override fun onEvent(t: Int, b: android.os.Bundle?) {}
        })
        val i = Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, BuddyMind.tag())
            .putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        hush()
        runCatching { listening = !quiet; r.startListening(i) }.onFailure { listening = false; fail(tr("Listening could not start.", "Dinleme başlatılamadı.")) }
    }
    fun stopListening() { runCatching { rec?.stopListening() }; listening = false }
    fun cancelListening() { runCatching { rec?.cancel() }; listening = false }

    // ---- drawing ----

    private class Pal(val body: Color, val dark: Color, val belly: Color, val accent: Color, val eye: Color)
    private fun pal(kind: String, look: String): Pal {
        val kali = look == "kali"
        val acc = if (look in LINUX_LOOKS) distro(look).accent else Color(0xFF2E7D32)
        return when (kind) {
            // Rover, the golden retriever of the Windows XP search pane
            "rover" -> Pal(Color(0xFFE8B04A), Color(0xFF9A6A1E), Color(0xFFF7DE9C), acc, Color(0xFF2A1A0E))
            "dog" -> if (kali) Pal(Color(0xFF3A3F4B), Color(0xFF1C1F26), Color(0xFF5C6474), Color(0xFF367BF0), Color(0xFF9CC3FF))
                else Pal(Color(0xFFD9A066), Color(0xFF8A5A2B), Color(0xFFF3D6AE), acc, Color(0xFF2A1A0E))
            "dragon" -> if (kali) Pal(Color(0xFF2B3342), Color(0xFF151A23), Color(0xFF3D6FC9), Color(0xFF367BF0), Color(0xFF8FD3FF))
                else Pal(Color(0xFF3F8F4F), Color(0xFF24563A), Color(0xFFE8D58A), Color(0xFFE0553A), Color(0xFFFFC233))
            "cat" -> if (kali) Pal(Color(0xFF2C3038), Color(0xFF15171C), Color(0xFF4A505C), Color(0xFF367BF0), Color(0xFF7FE0A8))
                else Pal(Color(0xFF9AA4B0), Color(0xFF5A6370), Color(0xFFE6EAEE), acc, Color(0xFF3B7A2E))
            "robot" -> if (kali) Pal(Color(0xFF4A5160), Color(0xFF23272F), Color(0xFF0B0E13), Color(0xFF367BF0), Color(0xFF59A8FF))
                else Pal(Color(0xFFB9C3CE), Color(0xFF6B7682), Color(0xFF1A2430), acc, Color(0xFF6CE0FF))
            else -> if (kali) Pal(Color(0xFF39404C), Color(0xFF1B1F26), Color(0xFF5E6778), Color(0xFF367BF0), Color(0xFFFFD34D))
                else Pal(Color(0xFF9B6B43), Color(0xFF5E3D22), Color(0xFFE9D3B0), acc, Color(0xFF1B1209))
        }
    }

    /**
     * Draws the character in a 100 × 100 box scaled to the canvas. [ph] runs 0..1 over and over (steps, wagging), [blink] closes the eyes,
     * [right] faces right.
     */
    internal fun DrawScope.drawBuddy(kind: String, look: String, pose: String, ph: Float, blink: Boolean, right: Boolean, talking: Boolean) {
        if (human(kind)) { with(BuddyMind) { person(kind, if (look in LINUX_LOOKS) distro(look).accent else Color(0xFF2F7FE0), pose, ph, blink, right, talking && !thinking, thinking && kind == kind(), listening && kind == kind()) }; return }
        if (kind == SheruBoss.KIND) { with(SheruBoss) { boss(pose, blink, right, talking, listening && kind == kind(), kind == kind()) }; return }
        if (kind == Rivet.KIND) { with(Rivet) { rivet(right) }; return }
        if (kind == "sheru") { with(BuddyDuo) { sheru(if (look in LINUX_LOOKS) distro(look).accent else Color(0xFF2F7FE0), pose, ph, blink, right, talking, if (thinking && kind == kind()) "surprised" else mood) }; return }
        val p = pal(kind, look)
        val u = size.minDimension / 100f
        val s = (ph * 2f * Math.PI).toFloat()
        val walk = pose == "walk"; val sit = pose == "sit"; val sleep = pose == "sleep"
        val bob = when { walk -> abs(sin(s)) * 3f; sleep -> sin(s / 2f) * 1.2f; else -> sin(s) * 1.0f }
        withTransform({ if (!right) scale(-1f, 1f, Offset(size.width / 2f, size.height / 2f)) }) {
            // shadow
            if (pose == "fly") drawOval(Color.Black.copy(alpha = .10f), Offset(32 * u, 91 * u), Size(36 * u, 5 * u))
            else drawOval(Color.Black.copy(alpha = .18f), Offset(20 * u, 90 * u), Size(60 * u, 7 * u))
            when (kind) {
                "dog", "cat", "rover" -> {
                    val cat = kind == "cat"
                    val bY = (if (sit) 56f else if (sleep) 68f else 52f) - bob
                    // tail
                    val wag = if (sleep) 0f else sin(s * (if (walk) 2f else 1.4f)) * (if (cat) 10f else 22f)
                    rotate(wag - 30f, Offset(24 * u, (bY + 8) * u)) {
                        if (cat) drawPath(Path().apply { moveTo(24 * u, (bY + 8) * u); cubicTo(6 * u, (bY + 4) * u, 4 * u, (bY - 22) * u, 14 * u, (bY - 26) * u) }, p.dark, style = Stroke(5 * u, cap = StrokeCap.Round))
                        else drawRoundRect(p.body, Offset(8 * u, (bY + 4) * u), Size(18 * u, 6 * u), CornerRadius(3 * u))
                    }
                    // legs: back pair, front pair
                    val legY = bY + 14
                    fun leg(x: Float, phase: Float, front: Boolean) {
                        val swing = if (walk) sin(s + phase) * 5f else 0f
                        val h = if (sit && !front) 6f else if (sleep) 4f else 88f - legY
                        drawRoundRect(if (front) p.body else p.dark.copy(alpha = .85f), Offset((x + swing) * u, legY * u), Size(7 * u, h * u), CornerRadius(3 * u))
                        if (!sleep) drawOval(p.dark, Offset((x + swing - 1) * u, (legY + h - 3) * u), Size(9 * u, 5 * u))
                    }
                    leg(30f, 0f, false); leg(40f, Math.PI.toFloat(), false)
                    // body
                    if (sit) drawOval(p.body, Offset(24 * u, (bY - 6) * u), Size(36 * u, 30 * u))
                    else drawOval(p.body, Offset(22 * u, bY * u), Size(50 * u, 24 * u))
                    drawOval(p.belly, Offset(38 * u, (bY + 9) * u), Size(26 * u, 12 * u))
                    leg(56f, Math.PI.toFloat(), true); leg(64f, 0f, true)
                    // head
                    val hx = if (sit) 52f else 60f; val hy = (if (sleep) bY - 2 else bY - 18) - (if (sit) 6 else 0)
                    // ears
                    if (cat) {
                        drawPath(Path().apply { moveTo((hx + 2) * u, (hy + 6) * u); lineTo((hx + 4) * u, (hy - 8) * u); lineTo((hx + 12) * u, (hy + 2) * u); close() }, p.dark)
                        drawPath(Path().apply { moveTo((hx + 16) * u, (hy + 2) * u); lineTo((hx + 24) * u, (hy - 8) * u); lineTo((hx + 26) * u, (hy + 6) * u); close() }, p.dark)
                    }
                    drawOval(p.body, Offset(hx * u, hy * u), Size(28 * u, 24 * u))
                    if (!cat) {
                        val earUp = if (listening) -8f else 0f
                        rotate(if (walk) sin(s) * 8f else 0f, Offset((hx + 6) * u, (hy + 4) * u)) {
                            drawOval(p.dark, Offset((hx + 1) * u, (hy + 1 + earUp) * u), Size(9 * u, 20 * u))
                        }
                    }
                    // snout and nose
                    drawOval(p.belly, Offset((hx + 16) * u, (hy + 10) * u), Size(16 * u, 11 * u))
                    drawOval(Color(0xFF1A1414), Offset((hx + 27) * u, (hy + 10) * u), Size(6 * u, 5 * u))
                    if (talking) drawOval(Color(0xFF7A1F2B), Offset((hx + 20) * u, (hy + 18) * u), Size(8 * u, 5 * u))
                    if (cat) for (k in 0..1) drawLine(p.dark, Offset((hx + 26) * u, (hy + 15 + k * 3) * u), Offset((hx + 38) * u, (hy + 13 + k * 6) * u), 0.8f * u)
                    // eye
                    if (sleep || blink) drawLine(Color(0xFF1A1414), Offset((hx + 15) * u, (hy + 9) * u), Offset((hx + 21) * u, (hy + 9) * u), 1.6f * u, StrokeCap.Round)
                    else { drawCircle(p.eye, 3.2f * u, Offset((hx + 18) * u, (hy + 8) * u)); drawCircle(Color.White, 1f * u, Offset((hx + 19) * u, (hy + 7) * u)) }
                    // collar with a tag
                    drawRoundRect(p.accent, Offset((hx + 1) * u, (hy + 20) * u), Size(18 * u, 4 * u), CornerRadius(2 * u))
                    drawCircle(Color(0xFFFFD34D), 2.2f * u, Offset((hx + 10) * u, (hy + 26) * u))
                }
                "dragon" -> {
                    val fly = pose == "fly"
                    val flap = sin(s * (if (fly) 2f else 1f)) * (if (fly) 26f else if (walk) 8f else 4f)
                    val bY = (if (fly) 38f - sin(s) * 5f else if (sit) 56f else if (sleep) 64f else 50f) - (if (fly) 0f else bob)
                    // the far wing
                    rotate(-flap - 8f, Offset(44 * u, (bY + 4) * u)) {
                        drawPath(Path().apply { moveTo(44 * u, (bY + 4) * u); lineTo(30 * u, (bY - 26) * u); lineTo(36 * u, (bY - 14) * u); lineTo(24 * u, (bY - 16) * u)
                            lineTo(30 * u, (bY - 6) * u); lineTo(20 * u, (bY - 4) * u); close() }, p.dark)
                    }
                    // tail with a spade tip
                    val sw = sin(s * 1.3f) * (if (sleep) 2f else 6f)
                    drawPath(Path().apply { moveTo(30 * u, (bY + 12) * u); cubicTo(18 * u, (bY + 16 + sw) * u, 10 * u, (bY + 22 - sw) * u, 4 * u, (bY + 14 + sw) * u) }, p.body, style = Stroke(5 * u, cap = StrokeCap.Round))
                    drawPath(Path().apply { moveTo(4 * u, (bY + 8 + sw) * u); lineTo(-2 * u, (bY + 15 + sw) * u); lineTo(5 * u, (bY + 20 + sw) * u); close() }, p.accent)
                    // legs (tucked while flying)
                    fun leg(x: Float, phase: Float, front: Boolean) {
                        val swing = if (walk) sin(s + phase) * 5f else 0f
                        val h = if (fly) 6f else if (sit && !front) 6f else if (sleep) 4f else 88f - (bY + 14)
                        drawRoundRect(if (front) p.body else p.dark, Offset((x + swing) * u, (bY + 14) * u), Size(7 * u, h * u), CornerRadius(3 * u))
                        if (!sleep && !fly) for (k in 0..2) drawCircle(Color(0xFFF2EBDD), 1f * u, Offset((x + swing + 1.5f + k * 2) * u, (bY + 14 + h) * u))
                    }
                    leg(32f, 0f, false); leg(56f, Math.PI.toFloat(), false)
                    // body, belly scales, back spikes
                    drawOval(p.body, Offset(24 * u, bY * u), Size(44 * u, 24 * u))
                    drawOval(p.belly, Offset(36 * u, (bY + 10) * u), Size(26 * u, 12 * u))
                    for (k in 0..2) drawLine(p.dark.copy(alpha = .35f), Offset((40 + k * 7) * u, (bY + 12) * u), Offset((40 + k * 7) * u, (bY + 21) * u), .8f * u)
                    for (k in 0..3) drawPath(Path().apply { val sx = 30f + k * 8f; moveTo(sx * u, (bY + 3) * u); lineTo((sx + 3) * u, (bY - 4) * u); lineTo((sx + 6) * u, (bY + 2) * u); close() }, p.accent)
                    leg(40f, Math.PI.toFloat(), true); leg(60f, 0f, true)
                    // neck and head
                    val hx = 60f; val hy = if (sleep) bY + 2 else bY - 20
                    drawPath(Path().apply { moveTo(58 * u, (bY + 6) * u); quadraticBezierTo(64 * u, (bY - 6) * u, (hx + 6) * u, (hy + 12) * u) }, p.body, style = Stroke(9 * u, cap = StrokeCap.Round))
                    // horns
                    drawPath(Path().apply { moveTo((hx + 4) * u, (hy + 4) * u); lineTo((hx - 2) * u, (hy - 8) * u); lineTo((hx + 9) * u, (hy + 2) * u); close() }, Color(0xFFF2EBDD))
                    drawPath(Path().apply { moveTo((hx + 10) * u, (hy + 3) * u); lineTo((hx + 8) * u, (hy - 9) * u); lineTo((hx + 15) * u, (hy + 2) * u); close() }, Color(0xFFF2EBDD))
                    drawOval(p.body, Offset(hx * u, hy * u), Size(24 * u, 18 * u))
                    // snout, nostril, mouth
                    drawRoundRect(p.body, Offset((hx + 14) * u, (hy + 7) * u), Size(18 * u, 10 * u), CornerRadius(5 * u))
                    drawCircle(p.dark, 1.1f * u, Offset((hx + 29) * u, (hy + 10) * u))
                    if (talking) {
                        drawOval(Color(0xFF7A1F2B), Offset((hx + 20) * u, (hy + 14) * u), Size(10 * u, 5 * u))
                        // a little puff of flame (or blue fire on Kali) while it talks
                        for (k in 0..2) drawCircle((if (look == "kali") Color(0xFF59A8FF) else Color(0xFFFF9A2E)).copy(alpha = .8f - k * .22f), (2.6f - k * .5f) * u, Offset((hx + 34 + k * 4 + ph * 3) * u, (hy + 16 - k) * u))
                    }
                    if (sleep || blink) drawLine(Color(0xFF1A1414), Offset((hx + 10) * u, (hy + 7) * u), Offset((hx + 16) * u, (hy + 7) * u), 1.6f * u, StrokeCap.Round)
                    else { drawCircle(p.eye, 3f * u, Offset((hx + 13) * u, (hy + 7) * u)); drawCircle(Color(0xFF1A1414), 1.4f * u, Offset((hx + 13.6f) * u, (hy + 7) * u)) }
                    // the near wing
                    rotate(flap, Offset(46 * u, (bY + 4) * u)) {
                        drawPath(Path().apply { moveTo(46 * u, (bY + 4) * u); lineTo(36 * u, (bY - 30) * u); lineTo(42 * u, (bY - 18) * u); lineTo(30 * u, (bY - 20) * u)
                            lineTo(36 * u, (bY - 8) * u); lineTo(26 * u, (bY - 6) * u); close() }, p.body)
                        drawLine(p.dark, Offset(46 * u, (bY + 4) * u), Offset(36 * u, (bY - 30) * u), 1.4f * u)
                    }
                }
                "robot" -> {
                    val bY = 34f - bob
                    // wheels
                    for (x in listOf(32f, 60f)) {
                        drawCircle(p.dark, 7 * u, Offset(x * u, 84 * u))
                        rotate(if (walk) ph * 360f else 0f, Offset(x * u, 84 * u)) { drawLine(p.body, Offset((x - 5) * u, 84 * u), Offset((x + 5) * u, 84 * u), 1.5f * u) }
                    }
                    drawRoundRect(p.dark, Offset(30 * u, 72 * u), Size(34 * u, 8 * u), CornerRadius(3 * u))
                    // body
                    drawRoundRect(p.body, Offset(26 * u, (bY + 22) * u), Size(42 * u, 30 * u), CornerRadius(8 * u))
                    drawRoundRect(p.accent, Offset(40 * u, (bY + 30) * u), Size(14 * u, 6 * u), CornerRadius(2 * u))
                    // arms
                    val wave = if (talking || listening) sin(s * 2f) * 25f else if (walk) sin(s) * 12f else 0f
                    rotate(-wave, Offset(68 * u, (bY + 26) * u)) { drawRoundRect(p.dark, Offset(66 * u, (bY + 24) * u), Size(14 * u, 5 * u), CornerRadius(2.5f * u)) }
                    drawRoundRect(p.dark, Offset(16 * u, (bY + 28) * u), Size(12 * u, 5 * u), CornerRadius(2.5f * u))
                    // head with a screen face
                    drawRoundRect(p.body, Offset(28 * u, bY * u), Size(38 * u, 26 * u), CornerRadius(7 * u))
                    drawRoundRect(p.belly, Offset(32 * u, (bY + 4) * u), Size(30 * u, 17 * u), CornerRadius(4 * u))
                    if (sleep || blink) for (x in listOf(40f, 54f)) drawLine(p.eye, Offset((x - 3) * u, (bY + 12) * u), Offset((x + 3) * u, (bY + 12) * u), 1.8f * u, StrokeCap.Round)
                    else for (x in listOf(40f, 54f)) drawRoundRect(p.eye, Offset((x - 2.5f) * u, (bY + 8) * u), Size(5 * u, 7 * u), CornerRadius(1.5f * u))
                    if (talking) drawLine(p.eye, Offset(43 * u, (bY + 18) * u), Offset(51 * u, (bY + 18) * u), 1.5f * u)
                    // antenna
                    drawLine(p.dark, Offset(47 * u, bY * u), Offset(47 * u, (bY - 8) * u), 1.6f * u)
                    drawCircle(if (listening || thinking) p.accent else p.eye, (2.6f + if (thinking) sin(s * 2) else 0f) * u, Offset(47 * u, (bY - 9) * u))
                }
                else -> {
                    val bY = 30f - bob
                    // feet
                    for (x in listOf(40f, 56f)) drawOval(Color(0xFFE0A030), Offset((x - 4 + if (walk) sin(s + x) * 3f else 0f) * u, 84 * u), Size(10 * u, 5 * u))
                    // body
                    drawOval(p.body, Offset(28 * u, bY * u), Size(44 * u, 58 * u))
                    drawOval(p.belly, Offset(38 * u, (bY + 26) * u), Size(24 * u, 28 * u))
                    // wings
                    val flap = if (pose == "fly") sin(s * 2f) * 30f else if (walk || talking) sin(s * 2f) * 15f else 0f
                    rotate(flap, Offset(30 * u, (bY + 20) * u)) { drawOval(p.dark, Offset(22 * u, (bY + 18) * u), Size(12 * u, 28 * u)) }
                    rotate(-flap, Offset(70 * u, (bY + 20) * u)) { drawOval(p.dark, Offset(66 * u, (bY + 18) * u), Size(12 * u, 28 * u)) }
                    // ear tufts
                    drawPath(Path().apply { moveTo(32 * u, (bY + 6) * u); lineTo(30 * u, (bY - 6) * u); lineTo(42 * u, (bY + 2) * u); close() }, p.dark)
                    drawPath(Path().apply { moveTo(68 * u, (bY + 6) * u); lineTo(70 * u, (bY - 6) * u); lineTo(58 * u, (bY + 2) * u); close() }, p.dark)
                    // eyes
                    for (x in listOf(41f, 59f)) {
                        drawCircle(Color(0xFFF7EEDC), 8 * u, Offset(x * u, (bY + 14) * u))
                        drawCircle(p.accent, 8 * u, Offset(x * u, (bY + 14) * u), style = Stroke(1.4f * u))
                        if (sleep || blink) drawLine(Color(0xFF1A1414), Offset((x - 5) * u, (bY + 14) * u), Offset((x + 5) * u, (bY + 14) * u), 1.6f * u, StrokeCap.Round)
                        else { drawCircle(p.eye, 4 * u, Offset(x * u, (bY + 14) * u)); drawCircle(Color.White, 1.2f * u, Offset((x + 1.5f) * u, (bY + 12.5f) * u)) }
                    }
                    // beak
                    drawPath(Path().apply { moveTo(46 * u, (bY + 20) * u); lineTo(54 * u, (bY + 20) * u); lineTo(50 * u, (bY + (if (talking) 30 else 27)) * u); close() }, Color(0xFFE0A030))
                }
            }
        }
        // sleeping: a little zzz; thinking: three dots
        if (sleep) for (k in 0..2) {
            val f = (ph + k / 3f) % 1f
            drawCircle(Color.White.copy(alpha = (1f - f) * .8f), (1.5f + k) * u, Offset((70 + f * 14) * u, (30 - f * 22 - k * 6) * u), style = Stroke(1.2f * u))
        }
        if (listening) for (k in 0..2) { val f = (ph + k / 3f) % 1f; drawCircle(p.accent.copy(alpha = (1 - f) * .7f), (12 + f * 26) * u, Offset(50 * u, 46 * u), style = Stroke(1.2f * u)) }
        if (thinking) for (k in 0..2) drawCircle(p.accent.copy(alpha = if (((ph * 3).toInt()) == k) 1f else .35f), 2.4f * u, Offset((40 + k * 9) * u, 6 * u))
    }
}

/** The assistant on the desktop: the character, then its conversation window when it is open. */
@Composable
fun DeskBuddyLayer(look: String) {
    if (!DeskBuddy.on() || DeskBuddy.hidden) return
    val ctx = LocalContext.current
    val dens = LocalDensity.current
    val scope = rememberCoroutineScope()
    val kind = DeskBuddy.kind()
    val linux = look in LINUX_LOOKS
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wPx = with(dens) { maxWidth.toPx() }; val hPx = with(dens) { maxHeight.toPx() }
        val sz = DeskBuddy.sizeDp().dp; val szPx = with(dens) { sz.toPx() }
        val x = remember { Animatable((LauncherPrefs.lxStr("buddy.x", "0.78").toFloatOrNull() ?: .78f) * wPx) }
        val y = remember { Animatable((LauncherPrefs.lxStr("buddy.y", "0.7").toFloatOrNull() ?: .7f) * hPx) }
        var right by remember { mutableStateOf(false) }
        var blink by remember { mutableStateOf(false) }
        var menu by remember { mutableStateOf(false) }
        var talking by remember { mutableStateOf(false) }
        val inf = rememberInfiniteTransition(label = "buddy")
        val ph by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(if (DeskBuddy.pose == "walk") 520 else if (DeskBuddy.pose == "fly") 380 else 1400, easing = LinearEasing), RepeatMode.Restart), label = "ph")
        fun keep() = LauncherPrefs.setLx(ctx, "buddy.x", (x.value / wPx).coerceIn(0f, 1f)).also { LauncherPrefs.setLx(ctx, "buddy.y", (y.value / hPx).coerceIn(0f, 1f)) }
        val party = remember { Animatable(1f) }
        LaunchedEffect(DeskBuddy.party) { if (System.currentTimeMillis() - DeskBuddy.party < 1500) { party.snapTo(0f); party.animateTo(1f, tween(2200, easing = LinearEasing)) } }
        // another size, or a turned screen: it stays on the desktop
        LaunchedEffect(szPx, wPx, hPx) { x.snapTo(x.value.coerceIn(0f, (wPx - szPx).coerceAtLeast(0f))); y.snapTo(y.value.coerceIn(0f, (hPx - szPx).coerceAtLeast(0f))) }
        // voice activation: only while the desktop is in sight, nothing is open over it and the permission was given; its name first, then the words
        com.umutk.pulse.LaunchedVisible(DeskBuddy.wakes(), DeskBuddy.chat) {
            if (!DeskBuddy.wakes() || DeskBuddy.chat || androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) return@LaunchedVisible
            try {
                while (true) {
                    if (DeskBuddy.voicing || DeskBuddy.thinking || LauncherSession.startOpen) { delay(700); continue }
                    var over = false; var words: String? = null
                    DeskBuddy.listen(ctx, quiet = true, heard = { words = it; over = true }, fail = { over = true })
                    var n = 0; while (!over && n++ < 120) delay(150)
                    val w = words?.trim().orEmpty()
                    val names = listOf(DeskBuddy.name().lowercase(), when (DeskBuddy.kind()) { "aria" -> "आरिया"; "kai" -> "काई"; else -> "\u0000" })
                    val hit = names.firstOrNull { w.lowercase().contains(it) }
                    if (hit != null) {
                        val said = w.lowercase().substringAfter(hit).trim(' ', ',', '.', '!', '?')
                        DeskBuddy.poke(); DeskBuddy.chat = true; DeskBuddy.heard = said
                    }
                    delay(500)
                }
            } finally { DeskBuddy.cancelListening() }
        }
        // blinking
        LaunchedEffect(Unit) { while (true) { delay(2600L + (Math.random() * 3000).toLong()); blink = true; delay(140); blink = false } }
        // a life of its own: a walk now and then, a sit after it, sleep when left alone for a minute
        LaunchedEffect(kind) {
            while (true) {
                delay(4000L + (Math.random() * 9000).toLong())
                if (DeskBuddy.chat || DeskBuddy.thinking || menu) continue
                if (System.currentTimeMillis() - DeskBuddy.lastTouch > 60_000 && DeskBuddy.walks()) { DeskBuddy.pose = "sleep"; continue }
                if (DeskBuddy.pose == "sleep") continue
                if (DeskBuddy.walks() && DeskBuddy.flies() && DeskBuddy.pose != "walk" && Math.random() < .3) {
                    // the dragon and the owl fly to another spot, then land
                    val tx = (Math.random().toFloat() * (wPx - szPx)).coerceIn(0f, wPx - szPx)
                    val ty = (hPx * .15f + Math.random().toFloat() * hPx * .6f).coerceIn(0f, hPx - szPx)
                    right = tx > x.value
                    DeskBuddy.pose = "fly"
                    val ms = (kotlin.math.hypot((tx - x.value).toDouble(), (ty - y.value).toDouble()).toFloat() / with(dens) { 110.dp.toPx() } * 1000).toInt().coerceIn(800, 7000)
                    launch { y.animateTo(ty, tween(ms)) }
                    x.animateTo(tx, tween(ms))
                    DeskBuddy.pose = "idle"; keep()
                } else if (DeskBuddy.walks() && (DeskBuddy.pose != "walk") && (DeskBuddy.pose != "fly") && Math.random() < .55) {
                    val to = (szPx / 2 + Math.random().toFloat() * (wPx - szPx * 2)).coerceIn(0f, wPx - szPx)
                    right = to > x.value
                    DeskBuddy.pose = "walk"
                    val ms = (abs(to - x.value) / with(dens) { 55.dp.toPx() } * 1000).toInt().coerceIn(600, 9000)
                    x.animateTo(to, tween(ms, easing = LinearEasing))
                    DeskBuddy.pose = if (Math.random() < .5) "sit" else "idle"
                    keep()
                } else if (DeskBuddy.pose == "fly") {
                    // asked to fly: a loop up and back down
                    val y0 = y.value
                    y.animateTo((y0 - hPx * .25f).coerceAtLeast(0f), tween(1400)); y.animateTo(y0, tween(1400)); DeskBuddy.pose = "idle"
                } else if (DeskBuddy.pose == "walk") {
                    // asked to walk: a little stroll to the other side
                    val to = if (right) (x.value + wPx / 4).coerceAtMost(wPx - szPx) else (x.value - wPx / 4).coerceAtLeast(0f)
                    x.animateTo(to, tween(2500, easing = LinearEasing)); DeskBuddy.pose = "sit"; keep()
                }
            }
        }
        // the character
        LaunchedEffect(x.value, y.value) { BuddyDuo.at = Offset(x.value, y.value) }
        val duoLift = BuddyDuo.lift(BuddyDuo.act1, ph)
        Box(Modifier.offset { IntOffset(x.value.toInt(), y.value.toInt()) }.size(sz).graphicsLayer { translationX = duoLift.first * size.width; translationY = duoLift.second * size.height; rotationZ = duoLift.third }
            .pointerInput(wPx, hPx) {
                detectDragGestures(
                    onDragStart = { DeskBuddy.poke(); DeskBuddy.pose = "idle"; scope.launch { x.stop(); y.stop() } },
                    onDragEnd = { keep() }, onDragCancel = { keep() },
                ) { ch, d -> ch.consume(); if (d.x != 0f) right = d.x > 0
                    scope.launch { x.snapTo((x.value + d.x).coerceIn(0f, wPx - szPx)); y.snapTo((y.value + d.y).coerceIn(0f, hPx - szPx)) } }
            }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { DeskBuddy.poke(); menu = false; DeskBuddy.chat = !DeskBuddy.chat
                    if (DeskBuddy.chat && DeskBuddy.lines.isEmpty()) DeskBuddy.lines += false to tr("Hi, I'm ${DeskBuddy.name()}! Ask me something or tap a button. Say \"help\" for what I can do.",
                        "Merhaba, ben ${DeskBuddy.name()}! Bir şey sorun ya da bir düğmeye dokunun. Neler yapabildiğim için \"yardım\" deyin.") },
                    onLongPress = { DeskBuddy.poke(); menu = true }, onDoubleTap = { DeskBuddy.poke(); if (DeskBuddy.kind() == SheruBoss.KIND) scope.launch { SheruBoss.speakUp(ctx) } else DeskBuddy.pose = if (DeskBuddy.pose == "sit") "idle" else "sit" })
            }) {
            Canvas(Modifier.fillMaxSize()) { if (BuddyDuo.act1 == "jet" || (kind == "sheru" && DeskBuddy.pose == "fly")) with(BuddyDuo) { jets(ph) }; if (kind != Rivet.KIND) with(DeskBuddy) { drawBuddy(kind, look, DeskBuddy.pose, ph, blink, right, talking || BuddyDuo.first.isNotEmpty() || DeskBuddy.voicing || DeskBuddy.thinking) } }
            if (kind == Rivet.KIND) RivetView(DeskBuddy.pose, right, blink, talking || DeskBuddy.voicing || BuddyDuo.first.isNotEmpty(), DeskBuddy.thinking, DeskBuddy.listening, { Offset(x.value + szPx / 2, y.value + szPx * .3f) }, Modifier.fillMaxSize())
            if (party.value < 1f) Canvas(Modifier.fillMaxSize()) { with(BuddyMind) { confetti(party.value) } }
        }
        BuddyDuoLayer(look)
        if (kind == SheruBoss.KIND || (BuddyDuo.on() && BuddyDuo.kind() == SheruBoss.KIND)) SheruMoney({ x.value + szPx / 2 }, { y.value + szPx / 2 }, szPx)
        if (kind == SheruBoss.KIND) { if (!DeskBuddy.chat) BuddyBubble(SheruBoss.bubble, look, x.value + szPx / 2, y.value, wPx)
            com.umutk.pulse.LaunchedVisible(SheruBoss.chatty()) { if (!SheruBoss.chatty()) return@LaunchedVisible; delay(5000); while (true) { if (!DeskBuddy.chat && !LauncherSession.startOpen && DeskBuddy.pose != "sleep") SheruBoss.speakUp(ctx); delay(45_000L + (Math.random() * 60_000).toLong()) } } }
        // the long-press menu
        if (menu) {
            val mx = with(dens) { (x.value - 40.dp.toPx()).coerceIn(0f, wPx - 170.dp.toPx()) }; val my = with(dens) { (y.value - 110.dp.toPx()).coerceAtLeast(0f) }
            Column(Modifier.offset { IntOffset(mx.toInt(), my.toInt()) }.width(170.dp).clip(RoundedCornerShape(if (linux) 4.dp else 6.dp))
                .background(if (linux) Color(0xFF1F2229) else Color(0xFFF2F2F2)).border(1.dp, if (linux) Color(0xFF3A3F4B) else Color(0xFFB0B0B0), RoundedCornerShape(if (linux) 4.dp else 6.dp))) {
                val ink = if (linux) Color(0xFFE6E6E6) else Color(0xFF111111)
                @Composable fun Item(s: String, on: () -> Unit) = Text(s, color = ink, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().clickable { menu = false; on() }.padding(horizontal = 12.dp, vertical = 9.dp))
                Item(tr("Talk", "Konuş")) { DeskBuddy.chat = true }
                Item(if (DeskBuddy.pose == "sit") tr("Stand up", "Kalk") else tr("Sit", "Otur")) { DeskBuddy.pose = if (DeskBuddy.pose == "sit") "idle" else "sit" }
                Item(tr("Go for a walk", "Gezin")) { DeskBuddy.pose = "walk" }
                if (DeskBuddy.flies()) Item(tr("Fly", "Uç")) { DeskBuddy.pose = "fly" }
                Item(tr("Settings…", "Ayarlar…")) { DesktopWindows.open("page:buddy", tr("Desktop assistant", "Masaüstü asistanı")) }
                Item(tr("Hide", "Gizle")) { DeskBuddy.chat = false; DeskBuddy.hidden = true }
            }
        }
        // the conversation window
        if (DeskBuddy.chat) {
            val pw = 290.dp; val pwPx = with(dens) { pw.toPx() }; val phPx = with(dens) { 330.dp.toPx() }
            val px = (x.value + szPx / 2 - pwPx / 2).coerceIn(4f, (wPx - pwPx - 4f).coerceAtLeast(4f))
            val py = if (y.value - phPx - 8 > 0) y.value - phPx - 8 else (y.value + szPx + 8).coerceAtMost((hPx - phPx).coerceAtLeast(0f))
            BuddyChat(look, Modifier.offset { IntOffset(px.toInt(), py.toInt()) }.width(pw)) { talking = it }
        }
    }
}

@Composable
private fun BuddyChat(look: String, modifier: Modifier, onTalk: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val linux = look in LINUX_LOOKS
    val accent = if (linux) distro(look).accent else Color(0xFF0A64D6)
    // a terminal on Linux, a yellow balloon on Windows
    val bg = if (linux) Color(0xF20D1117) else Color(0xFFFFFFE1)
    val ink = if (linux) Color(0xFFD6DCE4) else Color(0xFF111111)
    val dim = if (linux) Color(0xFF7D8590) else Color(0xFF555555)
    val mono = if (linux) FontFamily.Monospace else FontFamily.Default
    val shape = RoundedCornerShape(if (linux) 6.dp else 10.dp)
    val host = if (linux) "${DeskBuddy.name().lowercase()}@" + (if (look == "linuxmint") "mint" else look) + ":~$ " else ""
    var input by remember { mutableStateOf("") }
    val list = rememberLazyListState()
    LaunchedEffect(DeskBuddy.lines.size) { if (DeskBuddy.lines.isNotEmpty()) list.animateScrollToItem(DeskBuddy.lines.size - 1) }
    fun send(raw: String) {
        val text = raw.trim(); if (text.isEmpty() || DeskBuddy.thinking) return
        DeskBuddy.poke(); input = ""
        DeskBuddy.lines += true to text
        val now = BuddyMind.reply(ctx, look, text)
        if (now != null) {
            DeskBuddy.lines += false to now; DeskBuddy.say(ctx, now)
            // the memory game: the digits are shown for a moment, then taken away
            BuddyMind.hide?.let { row -> scope.launch {
                delay(1500L + row.length * 350L)
                val i = DeskBuddy.lines.indexOfLast { !it.first && it.second.contains(row) }
                if (i >= 0 && BuddyMind.hide == row) DeskBuddy.lines[i] = false to DeskBuddy.lines[i].second.replace(row, row.map { if (it == ' ') ' ' else '•' }.joinToString(""))
            } }
            return
        }
        DeskBuddy.thinking = true
        scope.launch {
            val a = DeskBuddy.ask(ctx, text)
            DeskBuddy.thinking = false
            DeskBuddy.lines += false to a
            while (DeskBuddy.lines.size > 60) DeskBuddy.lines.removeAt(0)
            DeskBuddy.say(ctx, a)
            onTalk(true); delay(1600); onTalk(false)
        }
    }
    LaunchedEffect(DeskBuddy.heard) { DeskBuddy.heard?.let { h -> DeskBuddy.heard = null; if (h.isNotEmpty()) send(h) else DeskBuddy.listen(ctx, heard = { send(it) }, fail = { DeskBuddy.lines += false to it }) } }
    Column(modifier.clip(shape).background(bg).border(1.dp, if (linux) accent.copy(alpha = .6f) else Color(0xFF7A7A5A), shape)) {
        // title bar
        Row(Modifier.fillMaxWidth().background(if (linux) Color(0xFF1B2030) else Color(0xFFF7F2C4)).padding(start = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (linux) "${DeskBuddy.name().lowercase()} — " + tr("assistant", "asistan") else DeskBuddy.kindName(DeskBuddy.kind()), color = if (linux) accent else ink, fontSize = 12.sp,
                fontFamily = mono, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(vertical = 6.dp))
            // the voice on or off
            Box(Modifier.size(28.dp).clip(RoundedCornerShape(4.dp)).clickable { val on = !DeskBuddy.speaks(); LauncherPrefs.setLx(ctx, "buddy.speak", on); if (!on) DeskBuddy.hush() }, contentAlignment = Alignment.Center) {
                com.umutk.pulse.PIcon("volume", if (DeskBuddy.speaks()) accent else dim, 16.dp)
            }
            Box(Modifier.size(28.dp).clip(RoundedCornerShape(4.dp)).clickable { DesktopWindows.open("page:buddy", tr("Desktop assistant", "Masaüstü asistanı")) }, contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Settings, tr("Settings", "Ayarlar"), Modifier.size(16.dp), tint = dim)
            }
            Box(Modifier.size(28.dp).clip(RoundedCornerShape(4.dp)).clickable { DeskBuddy.chat = false; DeskBuddy.stopListening(); DeskBuddy.hush() }, contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Close, tr("Close", "Kapat"), Modifier.size(16.dp), tint = dim)
            }
        }
        // the conversation
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 190.dp).padding(horizontal = 10.dp, vertical = 6.dp), state = list) {
            itemsIndexed(DeskBuddy.lines) { _, (me, t) ->
                if (linux) Text((if (me) host else "") + t, color = if (me) accent else ink, fontSize = 12.sp, fontFamily = mono, modifier = Modifier.padding(vertical = 2.dp))
                else Text(t, color = if (me) Color(0xFF0A3D91) else ink, fontSize = 13.sp, fontWeight = if (me) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp))
            }
            if (DeskBuddy.thinking) item { Text(if (linux) "…" else tr("Thinking…", "Düşünüyorum…"), color = dim, fontSize = 12.sp, fontFamily = mono) }
            if (DeskBuddy.listening) item { Text(tr("Listening…", "Dinliyorum…"), color = accent, fontSize = 12.sp, fontFamily = mono) }
        }
        // quick actions: the desktop's tools
        val acts = buildList {
            if (DeskBuddy.kind() == SheruBoss.KIND) SheruBoss.QUICK.forEach { add(tr(it.first, it.second) to it.third) }
            add(tr("Joke", "Fıkra") to "joke")
            add(tr("Story", "Hikâye") to "story")
            add(tr("Guess", "Tahmin") to "guess")
            add(tr("Quiz", "Bilgi yarışması") to "quiz")
            add(tr("Memory", "Hafıza") to "memory game")
            add(tr("Terminal", "Terminal") to "terminal")
            add(tr("Files", "Dosyalar") to "files")
            add(tr("Task Manager", "Görev Yöneticisi") to "task manager")
            add(tr("System Monitor", "Sistem İzleyici") to "system monitor")
            if (look == "kali") add(tr("Kali Tools", "Kali Araçları") to "kali tools")
            add(tr("Settings", "Ayarlar") to "settings")
            add(tr("Battery", "Pil") to "battery")
            add(tr("Help", "Yardım") to "help")
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp)) {
            acts.forEach { (n, cmd) ->
                Box(Modifier.padding(end = 6.dp).clip(RoundedCornerShape(if (linux) 3.dp else 12.dp))
                    .background(if (linux) Color(0xFF1F2633) else Color(0xFFFFF7B0)).border(1.dp, if (linux) accent.copy(alpha = .45f) else Color(0xFFC9BE6A), RoundedCornerShape(if (linux) 3.dp else 12.dp))
                    .clickable { send(cmd) }.padding(horizontal = 10.dp, vertical = 5.dp)) {
                    Text(n, color = ink, fontSize = 12.sp, fontFamily = mono)
                }
            }
        }
        // the prompt
        Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, bottom = 6.dp, top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            if (linux) Text("$", color = accent, fontSize = 13.sp, fontFamily = mono, modifier = Modifier.padding(end = 6.dp))
            Box(Modifier.weight(1f).then(if (linux) Modifier else Modifier.clip(RoundedCornerShape(6.dp)).background(Color.White).border(1.dp, Color(0xFFB8B8B8), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 6.dp))) {
                if (input.isEmpty()) Text(tr("Ask ${DeskBuddy.name()}…", "${DeskBuddy.name()}'e sor…"), color = dim, fontSize = 13.sp, fontFamily = mono)
                BasicTextField(input, { input = it }, singleLine = true, textStyle = TextStyle(color = ink, fontSize = 13.sp, fontFamily = mono), cursorBrush = SolidColor(accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send(input) }), modifier = Modifier.fillMaxWidth())
            }
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).background(if (DeskBuddy.listening) accent.copy(alpha = .3f) else Color.Transparent).clickable {
                if (DeskBuddy.listening) DeskBuddy.stopListening()
                else DeskBuddy.listen(ctx, heard = { heard -> send(heard) }, fail = { why -> DeskBuddy.lines += false to why })
            }, contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Mic, tr("Listen", "Dinle"), Modifier.size(18.dp), tint = if (DeskBuddy.listening) accent else dim) }
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).clickable { send(input) }, contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Send, tr("Send", "Gönder"), Modifier.size(18.dp), tint = accent)
            }
        }
    }
}

/** The assistant's settings: on or off, which character, walking, Pulse AI and reading answers aloud. */
@Composable
fun DeskBuddySettingsPage() {
    val ctx = LocalContext.current
    val look = LauncherPrefs.look
    val linux = look in LINUX_LOOKS
    val accent = if (linux) distro(look).accent else Color(0xFF0078D4)
    val bg = if (linux) Color(0xFF1B1E24) else Color(0xFF202020)
    val ink = Color(0xFFEDEDED); val dim = Color(0xFF9A9A9A)
    @Composable fun Toggle(name: String, sub: String?, key: String, def: Boolean, after: (Boolean) -> Unit = {}) {
        val on = LauncherPrefs.lxOn(key, def)
        Row(Modifier.fillMaxWidth().clickable { LauncherPrefs.setLx(ctx, key, !on); after(!on) }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(name, color = ink, fontSize = 14.sp)
                if (sub != null) Text(sub, color = dim, fontSize = 12.sp)
            }
            Box(Modifier.size(38.dp, 20.dp).clip(RoundedCornerShape(10.dp)).background(if (on) accent else Color(0xFF4A4D55)), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
                Box(Modifier.padding(3.dp).size(14.dp).clip(RoundedCornerShape(7.dp)).background(Color.White))
            }
        }
    }
    val inf = rememberInfiniteTransition(label = "pick")
    val ph by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "ph")
    Column(Modifier.fillMaxSize().background(bg).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp)) {
        Text(tr("Desktop assistant", "Masaüstü asistanı"), color = ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
        Text(tr("A little character on the desktop that opens your tools, answers with Pulse AI and listens when you tap the microphone.",
            "Masaüstünde yaşayan, araçlarınızı açan, Pulse AI ile yanıt veren ve mikrofona dokununca sizi dinleyen küçük bir karakter."), color = dim, fontSize = 12.sp)
        Toggle(tr("Show the assistant", "Asistanı göster"), null, "buddy.on", false) { if (it) DeskBuddy.hidden = false }
        Text(tr("Character", "Karakter"), color = dim, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            DeskBuddy.KINDS.forEach { k ->
                val sel = DeskBuddy.kind() == k
                Column(Modifier.padding(end = 8.dp).clip(RoundedCornerShape(8.dp)).background(if (sel) accent.copy(alpha = .3f) else Color(0xFF2E3138))
                    .border(1.dp, if (sel) accent else Color.Transparent, RoundedCornerShape(8.dp)).clickable { LauncherPrefs.setLx(ctx, "buddy.kind", k) }.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.size(64.dp)) { with(DeskBuddy) { drawBuddy(k, look, if (sel) "idle" else "sit", ph, false, true, false) } }
                    Spacer(Modifier.size(4.dp))
                    Text(DeskBuddy.kindName(k), color = ink, fontSize = 12.sp)
                }
            }
        }
        @Composable fun Pick(title: String, key: String, def: String, list: List<Pair<String, String>>) {
            Text(title, color = dim, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                list.forEach { (id, n) -> Box(Modifier.padding(end = 6.dp).clip(RoundedCornerShape(6.dp)).background(if (LauncherPrefs.lxStr(key, def) == id) accent else Color(0xFF2E3138)).clickable { LauncherPrefs.setLx(ctx, key, id) }.padding(horizontal = 12.dp, vertical = 7.dp)) { Text(n, color = ink, fontSize = 13.sp) } }
            }
        }
        Pick(tr("Size", "Boyut"), "buddy.size", "m", listOf("s" to tr("Small", "Küçük"), "m" to tr("Medium", "Orta"), "l" to tr("Large", "Büyük"), "xl" to tr("Extra large", "Çok büyük")))
        if (DeskBuddy.kind() == Rivet.KIND || (LauncherPrefs.lxOn("duo.on", false) && LauncherPrefs.lxStr("duo.kind", "sheru") == Rivet.KIND)) Pick(tr("Graphics", "Grafik"), "rivet.q", if (SatSys.small(ctx)) "low" else "mid", listOf("low" to tr("Low", "Düşük"), "mid" to tr("Medium", "Orta"), "ultra" to "Ultra"))
        if (DeskBuddy.kind() == Rivet.KIND || (LauncherPrefs.lxOn("duo.on", false) && LauncherPrefs.lxStr("duo.kind", "sheru") == Rivet.KIND)) {
            Pick(tr("Colour", "Renk"), "rivet.coat", "sea", Rivet.COATS.map { it.id to tr(it.en, it.tr) } + ("own" to tr("My own", "Kendi rengim")))
            if (Rivet.coat().id == "own") Box(Modifier.padding(top = 8.dp)) { com.umutk.pulse.extras.store.ColourPicker(Rivet.coat().paint.toArgb()) { v -> LauncherPrefs.setLx(ctx, "rivet.paint", "%06x".format(java.util.Locale.ROOT, v and 0xFFFFFF)) } }
        }
        Pick(tr("Personality", "Kişilik"), "buddy.mood", "friendly", listOf("friendly" to tr("Friendly", "Arkadaş canlısı"), "funny" to tr("Funny", "Şakacı"), "calm" to tr("Calm", "Sakin"), "cheer" to tr("Cheerful", "Neşeli")))
        Pick(tr("Language", "Dil"), "buddy.lang", "auto", listOf("auto" to tr("Automatic", "Otomatik"), "en" to "English", "hi" to "हिन्दी", "tr" to "Türkçe"))
        Pick(tr("Voice", "Ses"), "buddy.voice", "auto", listOf("auto" to tr("Automatic", "Otomatik"), "f" to tr("Woman", "Kadın"), "m" to tr("Man", "Erkek")))
        Toggle(tr("Wakes when its name is said", "Adı söylenince uyansın"), tr("Listens with the phone's speech recogniser while the desktop is on the screen; uses more battery", "Masaüstü ekrandayken telefonun konuşma tanımasıyla dinler; daha çok pil harcar"), "buddy.wake", false) { on ->
            if (on && androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                (generateSequence(ctx) { (it as? android.content.ContextWrapper)?.baseContext }.firstOrNull { it is android.app.Activity } as? android.app.Activity)?.let { androidx.core.app.ActivityCompat.requestPermissions(it, arrayOf(android.Manifest.permission.RECORD_AUDIO), 4711) }
        }
        Toggle(tr("Walks around", "Etrafta dolaşsın"), tr("Now and then it walks, sits and naps when left alone", "Ara sıra yürür, oturur, yalnız kalınca uyuklar"), "buddy.walk", true)
        Toggle(tr("Answer with Pulse AI", "Pulse AI ile yanıtlasın"), tr("Questions that aren't commands go to the model chosen in Pulse AI", "Komut olmayan sorular Pulse AI'da seçili modele gider"), "buddy.ai", true)
        Toggle(tr("Remembers the conversation", "Konuşmayı hatırlasın"), null, "buddy.memory", false)
        if (DeskBuddy.kind() == SheruBoss.KIND) { Toggle(tr("Speaks up by himself", "Kendiliğinden konuşsun"), null, "sheru.talk", true); Toggle(tr("Money floats round him", "Çevresinde para uçuşsun"), null, "sheru.float", true) }
        Toggle(tr("Second assistant", "İkinci asistan"), null, "duo.on", false)
        if (LauncherPrefs.lxOn("duo.on", false)) {
            Pick(tr("Who", "Kim"), "duo.kind", "sheru", DeskBuddy.KINDS.filter { it != DeskBuddy.kind() }.map { it to DeskBuddy.kindName(it) })
            Toggle(tr("They talk by themselves", "Kendiliğinden konuşsunlar"), null, "duo.talk", true)
        }
        if (LauncherPrefs.look in LINUX_LOOKS) Toggle(tr("Shandu and Gendu", "Shandu ve Gendu"), null, "guards.on", false)
        Toggle(tr("Read answers aloud", "Yanıtları sesli okusun"), tr("With the phone's text-to-speech", "Telefonun metin okuma özelliğiyle"), "buddy.speak", false)
        Spacer(Modifier.size(16.dp))
    }
}
