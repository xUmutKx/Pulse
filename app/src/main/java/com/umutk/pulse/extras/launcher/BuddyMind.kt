package com.umutk.pulse.extras.launcher

import android.content.Context
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.umutk.pulse.tr
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/*
 * What the desktop assistant can do besides opening things: jokes, stories, a kind word, three little games, in English, Turkish and Hindi, without
 * any model or connection (a 32-bit phone has neither the one nor always the other); and its two people, Aria and Kai.
 */
internal object BuddyMind {
    /** The language it listens and answers in: the app's own unless one was chosen. */
    fun lang(): String = LauncherPrefs.lxStr("buddy.lang", "auto").takeIf { it != "auto" } ?: tr("en", "tr")
    fun tag(): String = when (lang()) { "hi" -> "hi-IN"; "tr" -> "tr-TR"; else -> "en-US" }
    /** friendly, funny, calm or cheer. */
    fun mood(): String = LauncherPrefs.lxStr("buddy.mood", "friendly")

    private fun t(en: String, trs: String, hi: String) = when (lang()) { "hi" -> hi; "tr" -> trs; else -> en }
    private class Tri(val en: String, val trs: String, val hi: String)
    private fun Tri.now() = t(en, trs, hi)
    /** One of [list], not the one given last time. */
    private var last: Tri? = null
    private fun one(list: List<Tri>): String = list.filter { it !== last }.ifEmpty { list }.random().also { last = it }.now()

    private val JOKES = listOf(
        Tri("Why do programmers prefer dark mode? Because light attracts bugs.", "Programcılar neden karanlık modu sever? Çünkü ışık böcekleri çeker.", "प्रोग्रामर डार्क मोड क्यों पसंद करते हैं? क्योंकि रोशनी से बग आते हैं।"),
        Tri("I would tell you a joke about UDP, but you might not get it.", "Sana bir UDP şakası yapardım ama ulaşmayabilir.", "मैं UDP पर चुटकुला सुनाता, पर शायद वह आप तक न पहुँचे।"),
        Tri("There are 10 kinds of people: those who know binary and those who don't.", "10 tür insan vardır: ikilik sistemi bilenler ve bilmeyenler.", "दुनिया में 10 तरह के लोग हैं: जो बाइनरी जानते हैं और जो नहीं जानते।"),
        Tri("My password was \"incorrect\". Now the phone reminds me every time I forget it.", "Parolamı \"yanlış\" yaptım. Unutunca telefon hatırlatıyor: parolanız yanlış.", "मैंने पासवर्ड \"गलत\" रखा है। भूल जाऊँ तो फ़ोन खुद बताता है: आपका पासवर्ड गलत है।"),
        Tri("The penguin went to a party. Everyone else was in Windows, so it brought its own shell.", "Penguen partiye gitmiş. Herkes Windows'taymış, o da kabuğunu yanında getirmiş.", "पेंगुइन पार्टी में गया। सब Windows पर थे, इसलिए वह अपना शेल साथ ले आया।"),
        Tri("I tried to catch some fog. I mist.", "Balık neden bilgisayardan korkar? Ağ var diye.", "मछली कंप्यूटर से क्यों डरती है? क्योंकि उसमें नेट है।"),
        Tri("Why was the phone wearing glasses? It lost its contacts.", "Telefon neden gözlük takmış? Kişilerini göremiyormuş.", "फ़ोन ने चश्मा क्यों पहना? उसके कॉन्टैक्ट खो गए थे।"),
        Tri("I asked the battery how it was. It said: positive and negative, as always.", "Pile nasılsın dedim. Bir artı bir eksi, idare ediyoruz dedi.", "मैंने बैटरी से हाल पूछा। बोली: थोड़ा पॉज़िटिव, थोड़ा नेगेटिव।"),
    )
    private val STORIES = listOf(
        Tri("A small satellite was afraid of the dark side of the Earth. One night it saw a village without light, turned its panels and sent down a single beam. A child looked up and waved. It has never been afraid of the dark since: it knows someone is looking up.",
            "Küçük bir uydu, Dünya'nın karanlık yüzünden korkardı. Bir gece ışıksız bir köy gördü, panellerini çevirip tek bir ışık gönderdi. Bir çocuk başını kaldırıp el salladı. O günden beri karanlıktan korkmuyor: aşağıda ona bakan biri olduğunu biliyor.",
            "एक छोटा उपग्रह पृथ्वी के अँधेरे हिस्से से डरता था। एक रात उसने बिना रोशनी का गाँव देखा और एक किरण भेजी। एक बच्चे ने ऊपर देखकर हाथ हिलाया। तब से वह अँधेरे से नहीं डरता: उसे पता है कि कोई ऊपर देख रहा है।"),
        Tri("A dragon lived in a terminal. Every command it breathed on ran a little faster, until one day someone typed \"sleep 10\". The dragon curled up, slept ten seconds, and woke up saying it was the best holiday of its life.",
            "Terminalde bir ejderha yaşarmış. Üflediği her komut biraz daha hızlı çalışırmış. Bir gün biri \"sleep 10\" yazmış. Ejderha kıvrılıp on saniye uyumuş, uyanınca hayatımın en güzel tatiliydi demiş.",
            "एक टर्मिनल में एक ड्रैगन रहता था। जिस कमांड पर वह फूँकता, वह तेज़ चलती। एक दिन किसी ने \"sleep 10\" लिखा। ड्रैगन दस सेकंड सोया और बोला: यह मेरी सबसे अच्छी छुट्टी थी।"),
        Tri("Two icons lived at opposite corners of a desktop. Each night, when the screen went off, they moved one step closer. The person kept dragging them back, a little puzzled. One morning they were side by side, and this time nobody moved them.",
            "İki simge masaüstünün iki ayrı köşesinde yaşarmış. Her gece ekran kapanınca birbirlerine bir adım yaklaşırlarmış. Sahipleri şaşırıp onları geri çekermiş. Bir sabah yan yanaymışlar ve bu kez kimse yerlerini değiştirmemiş.",
            "दो आइकन डेस्कटॉप के दो कोनों में रहते थे। हर रात स्क्रीन बंद होते ही वे एक कदम पास आते। मालिक उन्हें वापस खींच देता। एक सुबह वे साथ-साथ थे, और इस बार किसी ने उन्हें नहीं हटाया।"),
    )
    private val CHEER = listOf(
        Tri("You are doing better than you think. One small step is still a step.", "Sandığından daha iyi gidiyorsun. Küçük bir adım da adımdır.", "आप जितना सोचते हैं उससे अच्छा कर रहे हैं। छोटा कदम भी कदम है।"),
        Tri("I believe in you. Take a breath, then the next easy thing.", "Sana güveniyorum. Bir nefes al, sonra sıradaki en kolay işi yap.", "मुझे आप पर भरोसा है। एक गहरी साँस लें, फिर अगला आसान काम करें।"),
        Tri("Everyone who is good at it was once bad at it. Keep going!", "Bu işte iyi olan herkes bir zamanlar kötüydü. Devam!", "जो आज अच्छे हैं, वे भी कभी नए थे। लगे रहिए!"),
    )
    private val SAD = listOf(
        Tri("I'm sorry it's a hard day. I'm here. Would a joke, a story or a small game help? And telling someone close to you often does.", "Zor bir gün olmasına üzüldüm. Buradayım. Bir fıkra, hikâye ya da küçük bir oyun iyi gelir mi? Yakın birine anlatmak da çoğu zaman iyi gelir.", "दुख है कि दिन कठिन है। मैं यहीं हूँ। चुटकुला, कहानी या छोटा खेल चलेगा? किसी अपने से बात करना भी मदद करता है।"),
        Tri("That sounds heavy. You don't have to fix it all today. Shall I tell you a story?", "Ağır geliyor olmalı. Hepsini bugün çözmen gerekmiyor. Bir hikâye anlatayım mı?", "यह भारी लगता है। सब कुछ आज ठीक करना ज़रूरी नहीं। एक कहानी सुनाऊँ?"),
    )
    private val HAPPY = listOf(
        Tri("That's wonderful! Your good mood is catching.", "Harika! Neşen bana da geçti.", "वाह, बहुत बढ़िया! आपकी खुशी मुझे भी लग गई।"),
        Tri("Love it! Let's celebrate a little.", "Çok güzel! Biraz kutlayalım.", "बहुत अच्छा! चलो थोड़ा जश्न मनाएँ।"),
    )

    // ---------------------------------------------------------------- the games

    private class Quiz(val q: Tri, val a: List<Tri>, val right: Int)
    private fun same(s: String) = Tri(s, s, s)
    private val QUIZ = listOf(
        Quiz(Tri("Which animal is Linux's mascot?", "Linux'un maskotu hangi hayvan?", "लिनक्स का शुभंकर कौन सा जानवर है?"), listOf(Tri("Cat", "Kedi", "बिल्ली"), Tri("Penguin", "Penguen", "पेंगुइन"), Tri("Dragon", "Ejderha", "ड्रैगन")), 1),
        Quiz(Tri("How many planets circle the Sun?", "Güneş'in kaç gezegeni var?", "सूर्य के कितने ग्रह हैं?"), listOf(same("7"), same("8"), same("9")), 1),
        Quiz(Tri("Which planet is the largest?", "En büyük gezegen hangisi?", "सबसे बड़ा ग्रह कौन सा है?"), listOf(Tri("Jupiter", "Jüpiter", "बृहस्पति"), Tri("Saturn", "Satürn", "शनि"), Tri("Earth", "Dünya", "पृथ्वी")), 0),
        Quiz(Tri("Which command lists files?", "Dosyaları hangi komut listeler?", "फ़ाइलों की सूची कौन सी कमांड दिखाती है?"), listOf(same("cd"), same("rm"), same("ls")), 2),
        Quiz(Tri("How many bits are in a byte?", "Bir baytta kaç bit var?", "एक बाइट में कितने बिट होते हैं?"), listOf(same("8"), same("10"), same("16")), 0),
        Quiz(Tri("Who wrote the first Linux kernel?", "İlk Linux çekirdeğini kim yazdı?", "पहला लिनक्स कर्नल किसने लिखा?"), listOf(same("Bill Gates"), same("Linus Torvalds"), same("Steve Jobs")), 1),
        Quiz(Tri("Which ocean is the largest?", "En büyük okyanus hangisi?", "सबसे बड़ा महासागर कौन सा है?"), listOf(Tri("Atlantic", "Atlas", "अटलांटिक"), Tri("Indian", "Hint", "हिंद"), Tri("Pacific", "Büyük Okyanus", "प्रशांत")), 2),
        Quiz(Tri("What is 12 × 12?", "12 × 12 kaç eder?", "12 × 12 कितना होता है?"), listOf(same("124"), same("144"), same("132")), 1),
        Quiz(Tri("Which port does HTTPS use?", "HTTPS hangi portu kullanır?", "HTTPS कौन सा पोर्ट इस्तेमाल करता है?"), listOf(same("80"), same("22"), same("443")), 2),
        Quiz(Tri("When did people first walk on the Moon?", "İnsanlar Ay'da ilk ne zaman yürüdü?", "इंसान चाँद पर पहली बार कब चला?"), listOf(same("1969"), same("1959"), same("1979")), 0),
    )

    /** The game being played: "" none, "guess", "quiz", "memory". */
    var game = ""; private set
    private var secret = 0; private var tries = 0
    private var asked = emptyList<Quiz>(); private var at = 0; private var score = 0
    private var row = ""
    /** The memory game's digits, to be hidden after a moment (the window takes them out of the conversation). */
    var hide: String? = null

    private fun ask(): String { val q = asked[at]; return "${at + 1}/${asked.size}  " + q.q.now() + "\n" + q.a.mapIndexed { i, a -> "${i + 1}) ${a.now()}" }.joinToString("   ") }
    private fun memory(n: Int): String { row = (1..n).map { Random.nextInt(10) }.joinToString(" "); hide = row; return row }
    private fun party() { DeskBuddy.party = System.currentTimeMillis() }

    private fun start(g: String): String {
        game = g
        return when (g) {
            "guess" -> { secret = Random.nextInt(1, 101); tries = 0; t("I'm thinking of a number from 1 to 100. Your guess?", "1 ile 100 arasında bir sayı tuttum. Tahminin?", "मैंने 1 से 100 के बीच एक संख्या सोची है। बताइए?") }
            "quiz" -> { asked = QUIZ.shuffled().take(5); at = 0; score = 0; ask() }
            else -> memory(4)
        }
    }

    /** The digits said or typed, Hindi's own digits too. */
    private fun digits(s: String) = s.mapNotNull { c -> Character.digit(c, 10).takeIf { it >= 0 } }.joinToString("")

    private fun play(s: String): String? {
        if (any(s, "stop", "quit", "exit", "bitir", "dur", "çık", "बंद", "रुको", "बस")) { game = ""; hide = null; return t("OK, we stop here. That was fun!", "Tamam, burada bitirelim. Eğlenceliydi!", "ठीक है, यहीं रुकते हैं। मज़ा आया!") }
        val d = digits(s)
        when (game) {
            "guess" -> {
                val n = d.take(4).toIntOrNull() ?: return null
                tries++
                return if (n == secret) { game = ""; party(); t("Yes, $secret! You found it in $tries tries.", "Evet, $secret! $tries denemede buldun.", "हाँ, $secret! आपने $tries बार में ढूँढ लिया।") }
                else if (n < secret) t("Higher than $n. You're getting there!", "$n sayısından büyük. Yaklaşıyorsun!", "$n से बड़ी है। आप करीब हैं!")
                else t("Lower than $n. Keep going!", "$n sayısından küçük. Devam!", "$n से छोटी है। लगे रहिए!")
            }
            "quiz" -> {
                val q = asked[at]
                val pick = q.a.indexOfFirst { a -> s.trim().equals(a.now(), true) }.takeIf { it >= 0 } ?: (d.toIntOrNull()?.minus(1))?.takeIf { it in q.a.indices } ?: q.a.indexOfFirst { a -> a.now().length > 2 && s.contains(a.now(), true) }
                if (pick < 0) return null
                val ok = pick == q.right; if (ok) score++
                val said = if (ok) t("Right!", "Doğru!", "सही!") else t("Good try, it was ", "İyi denemeydi, doğrusu ", "अच्छी कोशिश, सही जवाब: ") + q.a[q.right].now() + "."
                at++
                if (at < asked.size) return said + "\n" + ask()
                game = ""; if (score >= 3) party()
                return said + "\n" + t("You got $score of ${asked.size}. ", "${asked.size} soruda $score doğru. ", "${asked.size} में से $score सही। ") + (if (score >= 3) t("Brilliant!", "Harikasın!", "शानदार!") else one(CHEER))
            }
            "memory" -> {
                if (d.isEmpty()) return null
                val was = digits(row); hide = null
                return if (d == was) { if (was.length >= 6) party(); t("Perfect! Now one longer:", "Kusursuz! Şimdi bir uzunu:", "बिल्कुल सही! अब एक और लंबी:") + "\n" + memory(was.length + 1) }
                else { game = ""; t("Almost! It was $row. You remembered ${was.length - 1} digits.", "Az kaldı! $row idi. ${was.length - 1} rakam hatırladın.", "बस थोड़ा सा! यह $row था। आपने ${was.length - 1} अंक याद रखे।") }
            }
        }
        return null
    }

    // ---------------------------------------------------------------- understanding

    /** Whether [s] has one of the words (Latin words whole, so "fine" is not in "define"). */
    private fun any(s: String, vararg w: String) = w.any { k -> if (k.first() < '\u0250' && ' ' !in k) Regex("(?<![\\p{L}])" + Regex.escape(k), RegexOption.IGNORE_CASE).containsMatchIn(s) else s.contains(k, true) }

    /** What is said in Hindi (in its own letters, or the usual words in Latin ones), as the English command it means; null when it is none. */
    private fun hindi(s: String): String? {
        fun h(vararg w: String) = w.any { s.contains(it) }
        val opens = h("खोलो", "खोलें", "खोल दो", "खोलिए", "चालू करो", "kholo", "khol do")
        return when {
            h("मदद", "क्या कर सकते", "क्या कर सकती", "madad") -> "help"
            h("टर्मिनल") -> "terminal"; h("फ़ाइल", "फाइल", "फ़ोल्डर", "फोल्डर") -> "files"
            h("सेटिंग") -> "settings"; h("टास्क मैनेजर") -> "task manager"
            h("सिस्टम मॉनिटर") -> "system monitor"
            h("समय", "कितने बजे", "टाइम", "kitne baje") -> "what time"; h("तारीख", "आज कौन सा दिन", "aaj kya din") -> "date"
            h("बैटरी") -> "battery"; h("बैठो", "बैठ जाओ", "baitho") -> "sit"; h("चलो", "घूमो", "ghoomo") -> "walk"; h("सो जाओ", "so jao") -> "sleep"; h("छुप जाओ", "छिप जाओ") -> "hide"
            opens -> {
                val q = listOf("को", "खोलो", "खोलें", "खोल दो", "खोलिए", "चालू करो", "kholo", "khol do", "ऐप", "कृपया", "please").fold(s) { a, k -> a.replace(k, " ") }.trim().replace(Regex("\\s+"), " ")
                // the names of the well-known apps as they are said in Hindi
                "open " + (mapOf("क्रोम" to "chrome", "यूट्यूब" to "youtube", "व्हाट्सएप" to "whatsapp", "व्हाट्सऐप" to "whatsapp", "कैमरा" to "camera", "गैलरी" to "gallery", "फोटो" to "photos", "मैप" to "maps", "मैप्स" to "maps",
                    "जीमेल" to "gmail", "फेसबुक" to "facebook", "इंस्टाग्राम" to "instagram", "टेलीग्राम" to "telegram", "कैलेंडर" to "calendar", "कैलकुलेटर" to "calculator", "घड़ी" to "clock", "संगीत" to "music", "प्ले स्टोर" to "play store", "संपर्क" to "contacts")[q] ?: q)
            }
            else -> null
        }
    }
    /** The command's answer, which is in the app's language, in Hindi. */
    private fun toHindi(r: String): String {
        Regex("^Opening (.+)\\.$|^(.+) açılıyor\\.$").find(r)?.let { m -> return (m.groupValues[1].ifEmpty { m.groupValues[2] }) + " खुल रहा है।" }
        Regex("\"(.*)\"").find(r)?.takeIf { r.startsWith("I couldn't") || r.contains("bulamadım") }?.let { return "\"${it.groupValues[1]}\" नाम का ऐप नहीं मिला।" }
        Regex("%?(\\d+)%?").find(r)?.takeIf { r.contains("battery") || r.startsWith("Pil") }?.let { return "बैटरी ${it.groupValues[1]}% है।" }
        Regex("\\d{2}:\\d{2}").find(r)?.let { return "अभी ${it.value} बजे हैं।" }
        return when {
            r.startsWith("Try:") || r.startsWith("Deneyin:") -> "कहिए: टर्मिनल खोलो, फ़ाइल, सेटिंग, क्रोम खोलो, समय, तारीख, बैटरी, चुटकुला, कहानी, खेल, बैठो, चलो, सो जाओ।"
            r.startsWith("Sitting") || r.startsWith("Oturdum") -> "बैठ गया।"
            r.startsWith("Off for") || r.startsWith("Biraz gez") -> "थोड़ा घूमकर आता हूँ!"
            r.startsWith("Good night") || r.startsWith("İyi gece") -> "शुभ रात्रि…"
            r.startsWith("Bye") || r.startsWith("Görüş") -> "फिर मिलेंगे!"
            else -> r
        }
    }

    /** The answer to [text], done here and now; null when it is a question for a model. */
    fun reply(ctx: Context, look: String, text: String): String? {
        val s = text.lowercase(java.util.Locale.ROOT).trim()
        if (game.isNotEmpty()) play(s)?.let { return it }
        if (DeskBuddy.kind() == SheruBoss.KIND) SheruBoss.reply(s)?.let { return it }
        return when {
            any(s, "joke", "make me laugh", "fıkra", "şaka", "güldür", "चुटकुला", "chutkula") -> one(JOKES)
            any(s, "story", "hikaye", "hikâye", "masal", "कहानी", "kahani") -> one(STORIES)
            any(s, "guess", "tahmin", "अनुमान") -> start("guess")
            any(s, "quiz", "bilgi yarış", "soru sor", "क्विज़", "क्विज", "पहेली") -> start("quiz")
            any(s, "memory game", "hafıza", "याददाश्त", "मेमोरी") -> start("memory")
            any(s, "play a game", "game with", "let's play", "oyun oyna", "खेल", "khel") -> t("Which one? Guess the number, quiz, or memory game.", "Hangisi? Sayı tahmini, bilgi yarışması ya da hafıza oyunu.", "कौन सा? संख्या अनुमान, क्विज़ या मेमोरी गेम।")
            any(s, "i'm sad", "i am sad", "feel sad", "i'm tired", "depressed", "lonely", "üzgün", "mutsuz", "yorgunum", "moralim", "yalnız", "दुखी", "उदास", "थक गया", "थक गई") -> one(SAD)
            any(s, "i'm happy", "i am happy", "great day", "i won", "mutluyum", "çok iyiyim", "kazandım", "खुश हूँ", "खुश हूं") -> { party(); one(HAPPY) }
            any(s, "motivate", "encourage", "cheer me", "motive", "moral ver", "cesaret", "हिम्मत", "प्रेरित") -> one(CHEER)
            any(s, "how are you", "nasılsın", "naber", "कैसे हो", "कैसी हो", "kaise ho") -> when (mood()) {
                "funny" -> t("Running at 60 frames a second and only dropping the ones you don't see.", "Saniyede 60 kare gidiyorum, düşenleri de sana göstermiyorum.", "60 फ्रेम प्रति सेकंड पर मस्त!")
                "calm" -> t("Calm and well. And you?", "Sakin ve iyiyim. Ya sen?", "शांत और अच्छा। और आप?")
                "cheer" -> t("Fantastic! Today is going to be a good one!", "Muhteşem! Bugün çok güzel geçecek!", "बहुत बढ़िया! आज का दिन शानदार होगा!")
                else -> t("I'm well, thank you! How are you?", "İyiyim, teşekkürler! Sen nasılsın?", "मैं ठीक हूँ, धन्यवाद! आप कैसे हैं?")
            }
            any(s, "thank", "teşekkür", "sağ ol", "धन्यवाद", "शुक्रिया", "shukriya") -> t("Any time!", "Ne demek!", "कोई बात नहीं!")
            any(s, "namaste", "नमस्ते", "नमस्कार") -> t("Namaste! I'm ${DeskBuddy.name()}.", "Namaste! Ben ${DeskBuddy.name()}.", "नमस्ते! मैं ${DeskBuddy.name()} हूँ।")
            any(s, "be quiet", "mute", "sessiz ol", "sus", "चुप") -> { LauncherPrefs.setLx(ctx, "buddy.speak", false); DeskBuddy.hush(); t("I'll be quiet.", "Sessizim.", "मैं चुप हूँ।") }
            any(s, "speak up", "unmute", "sesli konuş", "बोलो") -> { LauncherPrefs.setLx(ctx, "buddy.speak", true); t("I'll speak my answers.", "Yanıtlarımı sesli söylerim.", "मैं बोलकर जवाब दूँगा।") }
            else -> {
                val h = if (lang() == "hi" || s.any { it in '\u0900'..'\u097F' }) hindi(s) else null
                val r = DeskBuddy.command(ctx, look, h ?: text) ?: return null
                if (lang() == "hi") toHindi(r) else r
            }
        }
    }

    /** How the chosen personality talks, for the model. */
    fun manner(): String = if (DeskBuddy.kind() == SheruBoss.KIND) SheruBoss.manner() else when (mood()) { "funny" -> "You are playful and like light jokes."; "calm" -> "You are calm, gentle and brief."; "cheer" -> "You are upbeat and encouraging."; else -> "You are warm and friendly." } +
        (if (lang() == "hi") " Answer in Hindi." else "")

    // ---------------------------------------------------------------- the two people

    private class Human(val skin: Color, val shade: Color, val hair: Color, val hairLight: Color, val top: Color, val topDark: Color, val legs: Color, val shoe: Color, val iris: Color)

    /** Aria (kind "aria") or Kai ("kai") in a 100 x 100 box: standing, walking, sitting, asleep, listening (a hand at the ear), thinking (a hand at the chin), talking. */
    fun DrawScope.person(kind: String, accent: Color, pose: String, ph: Float, blink: Boolean, right: Boolean, talking: Boolean, thinking: Boolean, listening: Boolean) {
        val woman = kind == "aria"
        val h = if (woman) Human(Color(0xFFF2C6A5), Color(0xFFD79E7A), Color(0xFF3A2218), Color(0xFF7A4A30), accent, Color(accent.red * .62f, accent.green * .62f, accent.blue * .62f), Color(0xFF2B3140), Color(0xFFF2F4F8), Color(0xFF3E7C59))
            else Human(Color(0xFFD9A47C), Color(0xFFB67E58), Color(0xFF17181D), Color(0xFF3C404C), Color(0xFF2A303C), Color(0xFF191D26), Color(0xFF3F4A60), accent, Color(0xFF5B3B22))
        val u = size.minDimension / 100f; val s = (ph * 2 * PI).toFloat()
        val walk = pose == "walk"; val sit = pose == "sit"; val sleep = pose == "sleep"
        val bob = if (walk) kotlin.math.abs(sin(s)) * 1.6f else sin(s) * .6f
        fun o(x: Float, y: Float) = Offset(x * u, y * u)
        val hip = if (sit || sleep) 76f else 66f - bob
        val sh = hip - 21f
        drawOval(Color.Black.copy(alpha = .2f), o(30f, 92f), Size(40 * u, 6 * u))
        withTransform({ if (!right) scale(-1f, 1f, Offset(size.width / 2, size.height / 2)) }) {
            fun limb(a: Offset, b: Offset, c: Offset, w: Float, col: Color) {
                drawPath(Path().apply { moveTo(a.x, a.y); quadraticBezierTo(b.x, b.y, c.x, c.y) }, col, style = Stroke(w * u, cap = StrokeCap.Round))
            }
            // the hair behind the shoulders
            if (woman) drawPath(Path().apply { moveTo(37 * u, (sh - 22) * u); cubicTo(28 * u, (sh - 4) * u, 31 * u, (sh + 10) * u, 36 * u, (sh + 13) * u); lineTo(62 * u, (sh + 12) * u); cubicTo(68 * u, (sh + 4) * u, 68 * u, (sh - 8) * u, 63 * u, (sh - 22) * u); close() },
                Brush.horizontalGradient(listOf(h.hair, h.hairLight, h.hair), 30 * u, 68 * u))
            // legs and shoes
            for (k in listOf(1f, -1f)) {
                val sw = if (walk) sin(s) * 8f * k else 0f; val x = 50f - 4.5f * k
                val col = if (k > 0) Color(h.legs.red * .78f, h.legs.green * .78f, h.legs.blue * .78f) else h.legs
                if (sit || sleep) { limb(o(x, hip), o(x + 15, hip - 3), o(x + 14 + 3 * k, 91f), 7.5f, col); drawOval(h.shoe, o(x + 9 + 3 * k, 89f), Size(12 * u, 5.5f * u)) }
                else { val lift = if (walk) (sin(s) * k).coerceAtLeast(0f) * 3 else 0f; limb(o(x, hip), o(x + sw * .4f + 2, (hip + 90) / 2), o(x + sw, 90f - lift), 7.5f, col); drawOval(h.shoe, o(x + sw - 4, 89f - lift), Size(12 * u, 5.5f * u)) }
            }
            // the far arm
            val swing = if (walk) sin(s) * 7f else 0f
            limb(o(41f, sh + 3), o(35f, sh + 11), o(37f - swing, sh + 20), 5.6f, h.topDark); drawCircle(h.shade, 2.8f * u, o(37f - swing, sh + 21.5f))
            // the body: shoulders, waist, the light from the left
            drawPath(Path().apply {
                val wa = if (woman) 7.5f else 9.5f; val hi = if (woman) 10f else 9.5f; val so = if (woman) 11f else 13f
                moveTo((50 - so) * u, (sh + 3) * u); quadraticBezierTo(50 * u, (sh - 4) * u, (50 + so) * u, (sh + 3) * u)
                quadraticBezierTo((50 + wa) * u, (sh + 12) * u, (50 + hi) * u, (hip + 3) * u); quadraticBezierTo(50 * u, (hip + 6) * u, (50 - hi) * u, (hip + 3) * u); quadraticBezierTo((50 - wa) * u, (sh + 12) * u, (50 - so) * u, (sh + 3) * u); close()
            }, Brush.horizontalGradient(listOf(h.top, h.topDark), 40 * u, 66 * u))
            if (!woman) { // the open jacket over a shirt, a cord of the hood
                drawPath(Path().apply { moveTo(46 * u, (sh - .5f) * u); lineTo(54 * u, (sh - .5f) * u); lineTo(52.5f * u, (hip + 4) * u); lineTo(47.5f * u, (hip + 4) * u); close() }, Color(0xFFE9EDF4))
                drawLine(accent, o(46f, sh), o(47.5f, hip + 3), 1.2f * u); drawLine(accent, o(54f, sh), o(52.5f, hip + 3), 1.2f * u)
            } else drawPath(Path().apply { moveTo(45.5f * u, (sh - 1) * u); lineTo(50 * u, (sh + 6) * u); lineTo(54.5f * u, (sh - 1) * u); close() }, h.skin)
            // the neck, the head
            rotate(if (sleep) 14f else if (listening) 7f else sin(s) * 1.2f, o(50f, sh)) {
                val cy = sh - 14f
                drawRoundRect(h.shade, o(46.8f, sh - 7f), Size(6.6f * u, 9 * u), CornerRadius(2.5f * u))
                drawOval(h.shade, o(37.4f, cy - 1.5f), Size(4 * u, 5.5f * u))
                drawPath(Path().apply { moveTo(38.8f * u, (cy - 4) * u); cubicTo(38.5f * u, (cy + 8) * u, 45 * u, (cy + 12.5f) * u, 51 * u, (cy + 12.5f) * u); cubicTo(57 * u, (cy + 12.5f) * u, 62.4f * u, (cy + 7) * u, 62 * u, (cy - 4) * u); cubicTo(61 * u, (cy - 15) * u, 40 * u, (cy - 15) * u, 38.8f * u, (cy - 4) * u); close() },
                    Brush.radialGradient(listOf(h.skin, h.skin, h.shade), o(49f, cy - 2), 17 * u))
                drawCircle(Color(0x30E8604C), 2.6f * u, o(43.5f, cy + 5)); drawCircle(Color(0x30E8604C), 2.6f * u, o(58f, cy + 5))
                // the eyes, their light, the brows
                val shut = sleep || blink
                for (x in listOf(46f, 56f)) {
                    if (shut) drawArc(Color(0xFF3A241A), 20f, 140f, false, o(x - 2.8f, cy - 1.6f), Size(5.6f * u, 4 * u), style = Stroke(.9f * u, cap = StrokeCap.Round))
                    else {
                        drawOval(Color.White, o(x - 2.8f, cy - 2.3f), Size(5.6f * u, 5.4f * u))
                        val gx = if (thinking) .9f else .4f; val gy = if (thinking) -1f else .3f
                        drawCircle(h.iris, 2f * u, o(x + gx, cy + gy)); drawCircle(Color(0xFF14100E), 1f * u, o(x + gx, cy + gy)); drawCircle(Color.White, .65f * u, o(x + gx + .7f, cy + gy - .8f))
                        drawArc(Color(0xFF2A1812), 190f, 160f, false, o(x - 3f, cy - 2.6f), Size(6 * u, 5 * u), style = Stroke((if (woman) 1.1f else .8f) * u, cap = StrokeCap.Round))
                    }
                    val lift = if (listening || thinking) -1.2f else 0f
                    drawArc(h.hair, 205f, 130f, false, o(x - 3.2f, cy - 5.4f + lift), Size(6.4f * u, 4 * u), style = Stroke((if (woman) .9f else 1.3f) * u, cap = StrokeCap.Round))
                }
                drawArc(h.shade, 30f, 110f, false, o(50f, cy + 1.2f), Size(3 * u, 3 * u), style = Stroke(.8f * u, cap = StrokeCap.Round))
                // the mouth: open and shut while it talks, a smile otherwise
                if (talking) { val op = 1.2f + 2.4f * kotlin.math.abs(sin(s * 3)); drawOval(Color(0xFF7A2A2A), o(48f, cy + 6f), Size(6.4f * u, op * u)); drawOval(Color(0xFFE88A8A), o(49.4f, cy + 5.4f + op * .7f), Size(3.6f * u, op * .5f * u)) }
                else if (sleep) drawOval(Color(0xFF8A3B38), o(50f, cy + 6.6f), Size(2.4f * u, 2 * u))
                else drawArc(if (woman) Color(0xFFC04A52) else Color(0xFF9A4B40), 20f, 140f, false, o(47.2f, cy + 3.2f), Size(8 * u, 5.4f * u), style = Stroke((if (woman) 1.4f else 1.1f) * u, cap = StrokeCap.Round))
                // the hair
                val hairFill = Brush.linearGradient(listOf(h.hairLight, h.hair), o(42f, cy - 14), o(58f, cy))
                if (woman) drawPath(Path().apply { moveTo(37.6f * u, (cy + 6) * u); cubicTo(34 * u, (cy - 18) * u, 66 * u, (cy - 20) * u, 63.6f * u, (cy + 5) * u); cubicTo(62 * u, (cy - 4) * u, 58 * u, (cy - 8) * u, 52 * u, (cy - 8.5f) * u); cubicTo(46 * u, (cy - 7) * u, 41 * u, (cy - 4) * u, 37.6f * u, (cy + 6) * u); close() }, hairFill)
                else {
                    drawPath(Path().apply { moveTo(38 * u, (cy - 1) * u); cubicTo(34.5f * u, (cy - 14) * u, 45 * u, (cy - 18.5f) * u, 53 * u, (cy - 16) * u); cubicTo(62 * u, (cy - 17) * u, 65 * u, (cy - 7) * u, 62.4f * u, (cy - 1) * u); cubicTo(61.5f * u, (cy - 5) * u, 60 * u, (cy - 7) * u, 57 * u, (cy - 7.6f) * u); lineTo(53 * u, (cy - 6) * u); lineTo(50 * u, (cy - 8.6f) * u); lineTo(46 * u, (cy - 6.2f) * u); cubicTo(42 * u, (cy - 7) * u, 39.5f * u, (cy - 5) * u, 38 * u, (cy - 1) * u); close() }, hairFill)
                    drawPath(Path().apply { moveTo(40.4f * u, (cy + 5) * u); cubicTo(42 * u, (cy + 12) * u, 58 * u, (cy + 13.6f) * u, 61.4f * u, (cy + 4.4f) * u); cubicTo(59 * u, (cy + 14.4f) * u, 43 * u, (cy + 14) * u, 40.4f * u, (cy + 5) * u); close() }, h.hair.copy(alpha = .5f))
                }
                // the headset: a band and a microphone; its light is on while it listens
                drawArc(Color(0xFF20242C), 188f, 164f, false, o(37.4f, cy - 15.4f), Size(26 * u, 27 * u), style = Stroke(1.7f * u, cap = StrokeCap.Round))
                drawRoundRect(Color(0xFF20242C), o(36f, cy - 3.6f), Size(4.4f * u, 8 * u), CornerRadius(2 * u)); drawCircle(accent, 1.1f * u, o(38.2f, cy + .4f))
                drawPath(Path().apply { moveTo(38.2f * u, (cy + 4) * u); quadraticBezierTo(39 * u, (cy + 11) * u, 45 * u, (cy + 10) * u) }, Color(0xFF20242C), style = Stroke(1f * u, cap = StrokeCap.Round))
                drawCircle(if (listening) Color(0xFFFF4D4D) else Color(0xFF4A505C), 1.5f * u, o(45.4f, cy + 9.8f))
            }
            // the near arm, over the body
            val (elbow, hand) = when {
                listening -> o(70f, sh + 10) to o(63.5f, sh - 11)
                thinking -> o(68f, sh + 14) to o(55f, sh - 2f)
                talking -> o(69f, sh + 13) to o(71f + sin(s * 2) * 2, sh + 2 + cos(s * 2) * 2)
                else -> o(66f, sh + 11) to o(63f + swing, sh + 20)
            }
            limb(o(59f, sh + 3), elbow, hand, 5.8f, h.top); drawCircle(h.skin, 3 * u, hand)
        }
        if (listening) for (k in 0..2) { val f = (ph + k / 3f) % 1f; drawCircle(accent.copy(alpha = (1 - f) * .7f), (8 + f * 16) * u, o(50f, sh - 14), style = Stroke(1.1f * u)) }
    }

    /** Paper falling about it for the seconds after a win; [k] runs 0..1. */
    fun DrawScope.confetti(k: Float) {
        val u = size.minDimension / 100f; val r = Random(7)
        val cols = listOf(Color(0xFFFF5A5A), Color(0xFFFFC23E), Color(0xFF43D67A), Color(0xFF39A0FF), Color(0xFFC07CFF))
        for (i in 0 until 26) {
            val a = r.nextFloat() * 2 * PI.toFloat(); val v = 30 + r.nextFloat() * 40
            val x = 50 + cos(a) * v * k * 1.3f; val y = 40 + sin(a) * v * k + 60 * k * k
            rotate(r.nextFloat() * 360 + k * 500, Offset(x * u, y * u)) { drawRect(cols[i % 5].copy(alpha = (1 - k).coerceIn(0f, 1f)), Offset((x - 1.8f) * u, (y - 1) * u), Size(3.6f * u, 2.2f * u)) }
        }
    }
}
