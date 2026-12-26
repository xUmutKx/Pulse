package com.umutk.pulse.extras.launcher

import android.content.Context
import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import com.umutk.pulse.LaunchedVisible
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Draws [SheruArt]'s shapes on a canvas. */
internal class CanvasPen(private val d: DrawScope, private val u: Float) : SheruArt.Pen {
    private fun path(s: SheruArt.Shape): Path = Path().apply { val v = s.ops; var i = 0; while (i < v.size) when (v[i].toInt()) { 0 -> { moveTo(v[i + 1] * u, v[i + 2] * u); i += 3 }; 1 -> { lineTo(v[i + 1] * u, v[i + 2] * u); i += 3 }; 2 -> { quadraticBezierTo(v[i + 1] * u, v[i + 2] * u, v[i + 3] * u, v[i + 4] * u); i += 5 }; 3 -> { cubicTo(v[i + 1] * u, v[i + 2] * u, v[i + 3] * u, v[i + 4] * u, v[i + 5] * u, v[i + 6] * u); i += 7 }; else -> { close(); i++ } } }
    override fun fill(a: Long, b: Long, way: Int, s: SheruArt.Shape.() -> Unit) { val h = SheruArt.Shape().apply(s); val p = path(h); if (a == b) { d.drawPath(p, Color(a)); return }
        val l = listOf(Color(a), Color(b)); val w = h.x1 - h.x0; val hh = h.y1 - h.y0
        d.drawPath(p, when (way) { 2 -> Brush.radialGradient(l, Offset((h.x0 + w * .4f) * u, (h.y0 + hh * .36f) * u), (maxOf(w, hh) * .68f * u).coerceAtLeast(.5f)); 1 -> Brush.horizontalGradient(l, h.x0 * u, h.x1 * u); else -> Brush.verticalGradient(l, h.y0 * u, h.y1 * u) }) }
    override fun line(c: Long, w: Float, s: SheruArt.Shape.() -> Unit) { d.drawPath(path(SheruArt.Shape().apply(s)), Color(c), style = Stroke(w * u, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
}

/** White Sheru Bhai: a billionaire of a lion. What he does and says, and the money that falls when he says it. */
internal object SheruBoss {
    const val KIND = "boss"
    var act by mutableStateOf(""); private var at by mutableLongStateOf(0L); private var len = 0L
    /** His bubble when his window is shut. */
    var bubble by mutableStateOf("")
    /** The money in the air: rain, burst, coins; [shower] counts the showers. */
    var money = ""; var shower by mutableIntStateOf(0); var moneyTill = 0L
    fun floats() = LauncherPrefs.lxOn("sheru.float", true)
    fun chatty() = LauncherPrefs.lxOn("sheru.talk", true)
    /** Speaks Hindi unless another language was picked for the assistant. */
    private fun hindi() = LauncherPrefs.lxStr("buddy.lang", "auto").let { it == "auto" || it == "hi" }

    fun play(a: String, ms: Long) { act = a; len = ms; at = SystemClock.uptimeMillis() }
    fun rain(kind: String, ms: Long = 7000) { money = kind; moneyTill = SystemClock.uptimeMillis() + ms; shower++ }

    fun DrawScope.boss(pose: String, blink: Boolean, right: Boolean, talking: Boolean, listening: Boolean, live: Boolean) {
        val now = SystemClock.uptimeMillis(); val t = (now % 600_000L) / 1000f; val left = len - (now - at); val on = live && act.isNotEmpty() && left > 0
        val a = if (on) act else when (pose) { "walk", "fly" -> pose; "sit" -> "chair"; "sleep" -> "chair"; else -> if (listening) "shades" else "" }
        val k = if (on) minOf((now - at) / 420f, left / 380f).coerceIn(0f, 1f) else 1f; val mouth = if (talking) (.25f + .75f * abs(sin(t * 9.1f) * sin(t * 5.3f + 1))) else 0f; val u = size.minDimension / 100f
        val body: DrawScope.() -> Unit = { SheruArt.draw(CanvasPen(this, u), a, k, t, blink, mouth, pose == "sleep") }
        if (!right && a == "walk") scale(-1f, 1f, Offset(size.width / 2, size.height / 2)) { body() } else body()
    }

    // ---------------------------------------------------------------- what he says

    private class Say(val en: String, val trs: String, val hi: String, val act: String, val money: String = "")
    private class Bit(val en: String, val trs: String, val hi: String)
    private fun word(en: String, trs: String, hi: String) = if (hindi()) hi else when (BuddyMind.lang()) { "hi" -> hi; "tr" -> trs; else -> en }

    private val SIGNS = listOf(
        Say("Arban turban, kharban sharban, billion trillion dollar!", "Arban türban, harban şarban, milyar trilyon dolar!", "अरबन टर्बन, खरबन शरबन, बिलियन ट्रिलियन डॉलर!", "catch", "burst"),
        Say("Gazillion quadrillion, ghop ghop dollar!", "Gazilyon katrilyon, gop gop dolar!", "गज़िलियन क्वाड्रिलियन, घोप घोप डॉलर!", "catch", "rain"),
        Say("Brother, nobody can add up Sheru Bhai's fortune!", "Kardeşim, Sheru Bhai'ın servetinin hesabı yok!", "अरे भाई, शेरू भाई की दौलत का कोई हिसाब नहीं!", "count", "rain"),
        Say("I have so much money that the calculator gets tired of counting!", "O kadar param var ki hesap makinesi saymaktan yoruluyor!", "पैसा इतना है कि कैलकुलेटर भी हिसाब लगाते-लगाते थक जाए!", "laugh", "coins"),
        Say("Arab, kharab, neel, padma… we ran out of numbers, brother, not out of money!", "Milyar, trilyon, katrilyon… sayılar bitti kardeşim, para bitmedi!", "अरब, खरब, नील, पद्म… भाई गिनती खत्म हो गई, पैसा नहीं!", "laugh", "coins"),
        Say("Wherever I stand, business begins!", "Ben nerede durursam iş orada başlar!", "हम जहाँ खड़े हो जाते हैं, वहाँ बिजनेस शुरू हो जाता है!", "shades"),
        Say("I'm in a good mood today, let's buy a new business empire!", "Bugün keyfim yerinde, gidip yeni bir iş imparatorluğu alalım!", "आज मूड अच्छा है, चलो एक नया बिजनेस साम्राज्य खरीद लेते हैं!", "phone", "rain"),
        Say("You can copy Sheru Bhai's style, but not his standing!", "Sheru Bhai'ın tarzı taklit edilir ama ağırlığı edilmez!", "शेरू भाई का स्टाइल कॉपी हो सकता है, लेकिन रुतबा नहीं!", "shades"),
        Say("Even the bank manager asks me: sir, shall I check the balance or let it be?", "Banka müdürü bile soruyor: efendim, bakiyeye bakayım mı yoksa hiç uğraşmayayım mı?", "बैंक मैनेजर भी मुझे देखकर बोलता है, सर बैलेंस चेक करूँ या रहने दूँ?", "laugh", "coins"),
        Say("We don't do small deals, brother, we only talk in billions!", "Ufak tefek iş yapmayız kardeşim, biz milyarlardan konuşuruz!", "अरे भाई, छोटी-मोटी डील नहीं करते, हम तो अरबों की बातें करते हैं!", "phone", "rain"),
        Say("The world does the sums and Sheru Bhai sets a new record!", "Dünya hesap yapar, Sheru Bhai yeni rekor kırar!", "दुनिया हिसाब लगाती है और शेरू भाई नया रिकॉर्ड बनाता है!", "point"),
        Say("There is no tension in my life, only luxury and entertainment!", "Benim hayatımda dert yok, sadece lüks ve eğlence var!", "मेरी लाइफ में टेंशन नहीं, सिर्फ लग्जरी और एंटरटेनमेंट है!", "chair"),
        Say("Hello? Yes, buy the island. No, not one, take the whole ocean, I'll need parking!", "Alo? Evet, adayı alın. Yok, bir tane değil, okyanusu komple alın, park yeri lazım!", "हेलो? हाँ, वो टापू खरीद लो। नहीं, एक नहीं, पूरा समंदर ले लो, पार्किंग भी तो चाहिए!", "phone", "rain"),
        Say("Hello, New York? Close the stock exchange for five minutes, I am having my tea.", "Alo, New York? Borsayı beş dakika kapatın, çayımı içiyorum.", "हेलो, न्यूयॉर्क? शेयर बाज़ार पाँच मिनट बंद रखो, मैं चाय पी रहा हूँ।", "phone"),
        Say("My laptop is made of gold. It doesn't work, but it looks rich doing nothing!", "Dizüstüm altından. Çalışmıyor ama boş dururken bile zengin duruyor!", "मेरा लैपटॉप सोने का है। चलता नहीं है, पर बिना चले भी अमीर लगता है!", "laptop", "coins"),
        Say("I sent one message and three companies said: thank you, sir!", "Bir mesaj attım, üç şirket teşekkür ederiz efendim dedi!", "एक मैसेज भेजा और तीन कंपनियाँ बोलीं, धन्यवाद सर!", "text"))

    // a sentence made of three parts: thousands of them, never the same twice in a row
    private val OPEN = listOf(Bit("Listen, brother,", "Dinle kardeşim,", "सुनो भाई,"), Bit("Arban turban!", "Arban türban!", "अरबन टर्बन!"), Bit("Kharban sharban!", "Harban şarban!", "खरबन शरबन!"), Bit("Ghop ghop dollar!", "Gop gop dolar!", "घोप घोप डॉलर!"),
        Bit("This morning,", "Bu sabah", "आज सुबह"), Bit("Believe it or not,", "İster inan ister inanma,", "मानो या ना मानो,"), Bit("My accountant is crying again:", "Muhasebecim yine ağlıyor:", "मेरा अकाउंटेंट फिर रो रहा है:"), Bit("Breaking news!", "Son dakika!", "ब्रेकिंग न्यूज़!"),
        Bit("A secret just for you:", "Sana özel bir sır:", "सिर्फ तुम्हारे लिए एक राज़:"), Bit("In my palace,", "Benim sarayımda", "मेरे महल में"), Bit("Gazillion quadrillion!", "Gazilyon katrilyon!", "गज़िलियन क्वाड्रिलियन!"), Bit("Write this down,", "Bunu not al,", "ये लिख लो,"))
    private val DEED = listOf(Bit("I sneezed and the stock market went up", "bir hapşırdım, borsa yükseldi", "मैंने छींका और शेयर बाज़ार ऊपर चला गया"), Bit("my wallet asked for its own bodyguard", "cüzdanım kendine koruma istedi", "मेरे बटुए ने अपना बॉडीगार्ड माँग लिया"), Bit("I bought a mountain because the view was in the way", "manzarayı kapatıyor diye bir dağ satın aldım", "मैंने एक पहाड़ खरीद लिया क्योंकि वो नज़ारे के बीच में आ रहा था"),
        Bit("the moon called and asked for a loan", "Ay aradı, borç istedi", "चाँद का फोन आया, उधार माँग रहा था"), Bit("my cat has a bigger office than most kings", "kedimin ofisi çoğu kralınkinden büyük", "मेरी बिल्ली का दफ्तर कई राजाओं से बड़ा है"), Bit("I tipped the waiter a small airline", "garsona bahşiş olarak ufak bir havayolu bıraktım", "मैंने वेटर को टिप में एक छोटी एयरलाइन दे दी"),
        Bit("my watch is so expensive that time waits for me", "saatim o kadar pahalı ki zaman beni bekliyor", "मेरी घड़ी इतनी महँगी है कि समय मेरा इंतज़ार करता है"), Bit("I use gold bars as door stoppers", "altın külçeleri kapı tutucu yapıyorum", "मैं सोने की ईंटें दरवाज़ा रोकने में लगाता हूँ"), Bit("the traffic light turned green out of respect", "trafik ışığı saygıdan yeşile döndü", "ट्रैफिक लाइट इज़्ज़त से हरी हो गई"),
        Bit("my sofa has its own swimming pool", "koltuğumun kendi havuzu var", "मेरे सोफे का अपना स्विमिंग पूल है"), Bit("I lost a million behind the fridge and forgot to look", "buzdolabının arkasına bir milyon düştü, bakmayı unuttum", "फ्रिज के पीछे दस लाख गिर गए और मैं देखना ही भूल गया"), Bit("my chain is so heavy that the lift needs permission", "zincirim o kadar ağır ki asansör izin istiyor", "मेरी चेन इतनी भारी है कि लिफ्ट को इजाज़त लेनी पड़ती है"),
        Bit("I parked my jet in another country by mistake", "jetimi yanlışlıkla başka ülkeye park ettim", "मैंने अपना जेट गलती से दूसरे देश में पार्क कर दिया"), Bit("the ATM thanked me and asked for a photo", "bankamatik teşekkür edip fotoğraf istedi", "एटीएम ने धन्यवाद बोला और फोटो माँगी"))
    private val END = listOf(Bit("and that was only breakfast!", "ve bu sadece kahvaltıydı!", "और ये तो सिर्फ नाश्ता था!"), Bit("billion trillion, no tension!", "milyar trilyon, dert yok!", "बिलियन ट्रिलियन, नो टेंशन!"), Bit("because class is permanent!", "çünkü klas kalıcıdır!", "क्योंकि क्लास परमानेंट होती है!"), Bit("ghop ghop dollar, brother!", "gop gop dolar kardeşim!", "घोप घोप डॉलर, भाई!"),
        Bit("now where did I put my second palace?", "şimdi ikinci sarayımı nereye koymuştum?", "अब मेरा दूसरा महल कहाँ रख दिया मैंने?"), Bit("tell the bank to buy a bigger bank!", "bankaya söyleyin, daha büyük bir banka alsın!", "बैंक को बोलो, एक बड़ा बैंक खरीद ले!"), Bit("and still I drink tea from a normal cup.", "yine de çayımı sıradan bardakta içerim.", "फिर भी चाय मैं मामूली कप में ही पीता हूँ।"), Bit("arban turban, that is how lions live!", "arban türban, aslanlar böyle yaşar!", "अरबन टर्बन, शेर ऐसे ही जीते हैं!"),
        Bit("my calculator has resigned!", "hesap makinem istifa etti!", "मेरे कैलकुलेटर ने इस्तीफ़ा दे दिया!"), Bit("small things, big mane!", "ufak işler, büyük yele!", "छोटी बातें, बड़ी अयाल!"))
    private val LAUGH = listOf(Bit("Ha ha ha! Ghop ghop!", "Ha ha ha! Gop gop!", "हा हा हा! घोप घोप!"), Bit("Ho ho ho, roar!", "Ho ho ho, kükrüyorum!", "हो हो हो, दहाड़!"), Bit("He he he, brother!", "He he he, kardeşim!", "हे हे हे, भाई!"))
    private val ADVICE = listOf(
        Say("Spend less than you earn first. The gold chain comes later, brother.", "Önce kazandığından az harca. Altın zincir sonra gelir kardeşim.", "पहले कमाई से कम खर्च करो। सोने की चेन बाद में आती है भाई।", "point"),
        Say("A lion doesn't run after every deer. Pick one goal and finish it.", "Aslan her geyiğin peşinden koşmaz. Bir hedef seç ve bitir.", "शेर हर हिरन के पीछे नहीं भागता। एक लक्ष्य चुनो और पूरा करो।", "shades"),
        Say("Failure is only the fee of the school that made me rich.", "Başarısızlık, beni zengin eden okulun harcıdır sadece.", "नाकामी तो बस उस स्कूल की फीस है जिसने मुझे अमीर बनाया।", "point"),
        Say("Learn something every day. No one can tax what is in your head.", "Her gün bir şey öğren. Kafandakinden kimse vergi alamaz.", "रोज़ कुछ सीखो। दिमाग में जो है उस पर कोई टैक्स नहीं लगा सकता।", "laptop"),
        Say("Your word is your biggest bank. Never overdraw it.", "Sözün en büyük bankandır. Onu asla eksiye düşürme.", "तुम्हारी ज़बान सबसे बड़ा बैंक है। उसे कभी ओवरड्रॉ मत करना।", "point"),
        Say("Rest too, brother. Even I sit on my throne between two empires.", "Dinlen de kardeşim. Ben bile iki imparatorluk arasında tahtıma otururum.", "आराम भी करो भाई। मैं भी दो साम्राज्यों के बीच सिंहासन पर बैठता हूँ।", "chair"))
    private val TALES = listOf(
        Say("Once I went to buy milk. The shop was closed, so I bought the shop. Then the cow. Then the village. I still forgot the milk!", "Bir gün süt almaya gittim. Dükkân kapalıydı, dükkânı aldım. Sonra ineği. Sonra köyü. Sütü yine unuttum!", "एक बार मैं दूध लेने गया। दुकान बंद थी, तो दुकान खरीद ली। फिर गाय। फिर पूरा गाँव। दूध फिर भी भूल गया!", "laugh", "coins"),
        Say("A thief came to my palace. After three days he found the exit, tired and hungry. I gave him tea and a job: he now gives the tours!", "Sarayıma hırsız girdi. Üç gün sonra çıkışı bulduğunda yorgun ve açtı. Çay verdim, bir de iş: şimdi turları o gezdiriyor!", "मेरे महल में चोर आया। तीन दिन बाद उसे बाहर का रास्ता मिला, थका और भूखा। मैंने चाय दी और नौकरी भी: अब वही महल घुमाता है!", "chair"),
        Say("I once raced a rocket. I lost, but I own the finish line!", "Bir kere roketle yarıştım. Kaybettim ama bitiş çizgisi benim!", "एक बार मैंने रॉकेट से रेस लगाई। हार गया, पर फिनिश लाइन मेरी है!", "laugh", "coins"))

    /** The words of trading and money, plainly. */
    private val MONEY = listOf(
        listOf("stock", "share", "hisse", "शेयर", "स्टॉक") to Say("A share is a small piece of a company. If the company grows, your piece is worth more; if it shrinks, so does your piece.", "Hisse, bir şirketin küçük bir parçasıdır. Şirket büyürse parçan değerlenir, küçülürse değer kaybeder.", "शेयर किसी कंपनी का छोटा हिस्सा है। कंपनी बढ़े तो हिस्सा महँगा, घटे तो सस्ता।", "laptop"),
        listOf("stop loss", "stop-loss", "zarar kes", "स्टॉप लॉस") to Say("A stop-loss is an order to sell by itself when the price falls to a level you chose, so that a loss stays small.", "Zarar kes, fiyat senin seçtiğin yere düşünce kendiliğinden satan emirdir; zarar küçük kalsın diye.", "स्टॉप-लॉस वो ऑर्डर है जो कीमत तय स्तर तक गिरते ही अपने आप बेच देता है, ताकि नुकसान छोटा रहे।", "point"),
        listOf("diversif", "çeşitlendir", "डायवर्सिफ") to Say("Diversifying means not putting everything in one basket: when one falls, the others hold you up.", "Çeşitlendirme, her şeyi tek sepete koymamaktır: biri düşünce ötekiler seni ayakta tutar.", "डायवर्सिफिकेशन यानी सारे अंडे एक टोकरी में मत रखो: एक गिरे तो बाकी संभाल लें।", "point"),
        listOf("compound", "bileşik", "चक्रवृद्धि", "कंपाउंड") to Say("Compound interest is interest on the interest too. At 10% a year, money doubles in about seven years. Start early!", "Bileşik faiz, faizin de faizidir. Yılda %10 ile para yaklaşık yedi yılda ikiye katlanır. Erken başla!", "चक्रवृद्धि यानी ब्याज पर भी ब्याज। साल के 10% पर पैसा करीब सात साल में दोगुना। जल्दी शुरू करो!", "count", "coins"),
        listOf("inflation", "enflasyon", "महंगाई", "महँगाई") to Say("Inflation is prices rising: the same note buys less next year. Money that sleeps gets thinner.", "Enflasyon, fiyatların artmasıdır: aynı para gelecek yıl daha az şey alır. Uyuyan para zayıflar.", "महँगाई यानी दाम बढ़ना: वही नोट अगले साल कम सामान लाएगा। सोता हुआ पैसा दुबला होता है।", "count"),
        listOf("trading", "trade", "al sat", "ट्रेडिंग") to Say("Trading is buying and selling to earn from price moves. Most beginners lose at first: learn with paper money, risk only 1% a time, and never trade money you need.", "Trading, fiyat hareketinden kazanmak için alıp satmaktır. Yeni başlayanların çoğu önce kaybeder: sanal parayla öğren, her seferinde en çok %1 riske at, lazım olan parayla asla girme.", "ट्रेडिंग यानी कीमत के उतार-चढ़ाव से कमाने के लिए खरीदना-बेचना। शुरू में ज़्यादातर लोग हारते हैं: पहले नकली पैसे से सीखो, एक बार में 1% से ज़्यादा जोखिम नहीं, और ज़रूरत का पैसा कभी मत लगाओ।", "laptop"),
        listOf("crypto", "bitcoin", "kripto", "क्रिप्टो", "बिटकॉइन") to Say("Crypto is digital money without a central bank. It can rise fast and fall faster, and what is lost is not given back. Only what you can afford to lose!", "Kripto, merkez bankası olmayan dijital paradır. Hızlı çıkar, daha hızlı düşer; giden geri gelmez. Yalnızca kaybetmeyi göze aldığın kadar!", "क्रिप्टो बिना केंद्रीय बैंक का डिजिटल पैसा है। तेज़ चढ़ता है, और तेज़ गिरता है। उतना ही लगाओ जितना खोना सह सको!", "phone"),
        listOf("budget", "bütçe", "save money", "para biriktir", "बजट", "बचत") to Say("A simple budget: half for needs, a third for wants, a fifth for saving. First three months of expenses in a safe place, then the rest.", "Basit bütçe: yarısı ihtiyaç, otuzu istek, yirmisi birikim. Önce üç aylık gider güvenli yerde dursun, sonra gerisi.", "आसान बजट: 50% ज़रूरत, 30% शौक, 20% बचत। पहले तीन महीने का खर्च सुरक्षित रखो, फिर बाकी।", "count"))

    private var last = ""; private val shown = ArrayDeque<String>()
    private fun Say.text() = word(en, trs, hi)
    private fun Bit.text() = word(en, trs, hi)
    private fun does(s: Say): String { val x = s.text(); play(s.act, 2600L + x.length * 62L); if (s.money.isNotEmpty()) rain(s.money); return x }
    /** One he has not said lately. */
    private fun pick(l: List<Say>): Say = (l.filter { it.en !in shown }.ifEmpty { l }).random().also { shown += it.en; while (shown.size > 14) shown.removeFirst() }
    fun line(): String {
        if (Math.random() < .42) return does(pick(SIGNS))
        var s: String; do { s = OPEN.random().text() + " " + DEED.random().text() + ", " + END.random().text() } while (s == last); last = s
        val funny = Math.random() < .45; if (funny) s += " " + LAUGH.random().text()
        play(if (funny) "laugh" else listOf("point", "shades", "phone", "count", "text", "").random(), 2600L + s.length * 62L); if (funny) rain("coins") else if (Math.random() < .5) rain(if (Math.random() < .3) "burst" else "rain"); return s
    }

    /** His own answers; null when it is for the assistant's common part. */
    fun reply(s: String): String? { fun has(vararg w: String) = w.any { s.contains(it) }
        return when {
            has("money rain", "make it rain", "para yağ", "ghop", "घोप", "पैसा", "paisa", "dollar", "डॉलर") -> does(SIGNS[1])
            has("arban", "turban", "अरबन") -> does(SIGNS[0])
            has("call", "phone", "telefon", "ara ", "फोन", "कॉल") && !s.startsWith("open") && !s.endsWith("aç") -> does(pick(SIGNS.filter { it.act == "phone" }))
            has("laptop", "dizüstü", "लैपटॉप") -> does(SIGNS[14])
            has("sit", "chair", "otur", "बैठ") -> { play("chair", 12_000); word("My throne, brother.", "Tahtım, kardeşim.", "मेरा सिंहासन, भाई।") }
            has("laugh", "gül", "हँस", "हंस") -> { play("laugh", 4200); rain("coins"); LAUGH.random().text() }
            has("joke", "fıkra", "şaka", "चुटकुला", "chutkula", "funny") -> line()
            has("story", "hikaye", "hikâye", "कहानी", "kahani") -> does(pick(TALES))
            has("motiv", "advice", "öğüt", "tavsiye", "सलाह", "प्रेरित", "हिम्मत") -> does(pick(ADVICE))
            has("who are you", "kimsin", "कौन हो", "कौन है") -> { play("shades", 5000); word("Sheru Bhai. White suit, gold chain, no tension.", "Sheru Bhai. Beyaz takım, altın zincir, dert yok.", "शेरू भाई। सफेद सूट, सोने की चेन, नो टेंशन।") }
            else -> MONEY.firstOrNull { (k, _) -> k.any { s.contains(it) } }?.let { does(it.second) }
        } }
    fun manner() = "You are Sheru Bhai, a confident, warm and very funny billionaire white lion in a white suit with a gold chain. You love absurd harmless boasts and say things like 'ghop ghop dollar' now and then, but your facts and money advice are honest and careful." + if (hindi()) " Answer in Hindi or Hinglish." else ""
    val QUICK = listOf(Triple("Money rain", "Para yağmuru", "make it rain"), Triple("Call", "Telefon", "call"), Triple("Advice", "Tavsiye", "advice"), Triple("Trading", "Trading", "trading"))

    /** Speaks up by himself, or when he is tapped twice. */
    suspend fun speakUp(c: Context) { val s = line(); bubble = s; DeskBuddy.say(c, s, KIND); try { delay(2400L + s.length * 62L) } finally { bubble = "" } }
}

/** Notes, coins and sparks in the air round him; [x], [y] is his middle, [s] his size, in pixels. */
@Composable
internal fun SheruMoney(x: () -> Float, y: () -> Float, s: Float) {
    val ctx = LocalContext.current; val lite = SatSys.lite(ctx); val most = if (lite) 26 else 64
    class Bill { var x = 0f; var y = 0f; var vx = 0f; var vy = 0f; var a = 0f; var w = 0f; var f = 0f; var kind = -1; var life = 0f; var old = 0f; var home = false }
    val all = remember(most) { Array(most) { Bill() } }; var tick by remember { mutableIntStateOf(0) }; var count by remember { mutableIntStateOf(0) }; val size = remember { floatArrayOf(1f, 1f) }
    LaunchedVisible(SheruBoss.shower, SheruBoss.floats(), lite) {
        val rnd = java.util.Random(); val floats = SheruBoss.floats(); var last = withFrameNanos { it }; var due = 0f; val gap = if (lite || SatSys.saving(ctx)) 30_000_000L else 0L
        fun free() = all.firstOrNull { it.kind < 0 }
        fun drop(kind: Int, burst: Boolean) { val b = free() ?: return; b.kind = kind; b.old = 0f; b.life = 9f; b.home = false; b.a = rnd.nextFloat() * 6.28f; b.f = rnd.nextFloat() * 6.28f; b.w = s * (if (kind == 0) .15f + rnd.nextFloat() * .06f else if (kind == 1) .045f + rnd.nextFloat() * .025f else .05f)
            if (burst) { val a = -1.571f + (rnd.nextFloat() - .5f) * 2.6f; val v = s * (3f + rnd.nextFloat() * 3.5f); b.x = x(); b.y = y(); b.vx = cos(a) * v; b.vy = sin(a) * v } else { b.x = rnd.nextFloat() * size[0]; b.y = -b.w * 2; b.vx = (rnd.nextFloat() - .5f) * s * .3f; b.vy = s * (if (kind == 1) 1.5f else .5f) } }
        if (SheruBoss.money == "burst" && SystemClock.uptimeMillis() < SheruBoss.moneyTill) repeat(most * 2 / 3) { drop(it % 3, true) }
        while (true) { val now = withFrameNanos { it }; if (now - last < gap) continue; val dt = ((now - last) / 1e9f).coerceAtMost(.05f); last = now; val falling = SystemClock.uptimeMillis() < SheruBoss.moneyTill
            if (falling) { due += dt * (if (lite) 9f else 20f); while (due > 1f) { due--; drop(if (SheruBoss.money == "coins") (if (rnd.nextInt(5) == 0) 2 else 1) else if (rnd.nextInt(4) == 0) 1 else if (rnd.nextInt(6) == 0) 2 else 0, false) } }
            // a few always turn round him
            if (floats && !falling && all.count { it.home } < (if (lite) 3 else 6)) free()?.let { b -> b.kind = if (rnd.nextInt(3) == 0) 1 else 0; b.home = true; b.old = 0f; b.life = 12f + rnd.nextFloat() * 10f; b.a = rnd.nextFloat() * 6.28f; b.f = rnd.nextFloat() * 6.28f; b.vx = (.25f + rnd.nextFloat() * .3f) * (if (rnd.nextBoolean()) 1 else -1); b.vy = .62f + rnd.nextFloat() * .35f; b.w = s * (if (b.kind == 0) .11f else .035f) }
            var alive = 0
            for (b in all) { if (b.kind < 0) continue; b.old += dt; b.f += dt * (if (b.kind == 1) 7f else 3.1f)
                if (b.home) { b.a += b.vx * dt; b.x = x() + cos(b.a) * s * b.vy; b.y = y() - s * .12f + sin(b.a) * s * b.vy * .42f + sin(b.f * .4f) * s * .05f }
                else { if (b.kind == 0) { b.vy += (s * .62f - b.vy) * dt * 1.6f; b.vx += (sin(b.f * .7f) * s * .5f - b.vx) * dt * 1.4f; b.a += b.vx / s * dt * 1.2f } else if (b.kind == 1) b.vy += s * 3.4f * dt else { b.vy += s * .8f * dt; b.vx *= 1f - dt }
                    b.x += b.vx * dt; b.y += b.vy * dt }
                if (b.old > b.life || b.y > size[1] + b.w * 2 || (b.kind == 2 && b.old > 1.6f)) b.kind = -1 else alive++ }
            count = alive; tick++; if (alive == 0 && !falling && !floats) break } }
    if (count > 0) Canvas(Modifier.fillMaxSize()) { tick; size[0] = this.size.width; size[1] = this.size.height; val p = CanvasPen(this, 1f)
        for (b in all) { if (b.kind < 0) continue; val a = minOf(b.old * 3f, (b.life - b.old) * 1.5f, 1f) * (if (b.home) .92f else 1f); when (b.kind) { 0 -> SheruArt.note(p, b.x, b.y, b.w, sin(b.a) * .8f, cos(b.f), a); 1 -> SheruArt.coin(p, b.x, b.y, b.w, cos(b.f), a); else -> SheruArt.spark(p, b.x, b.y, b.w * (1f + .4f * sin(b.f * 3)), 1f - b.old / 1.6f) } } }
    else Canvas(Modifier.fillMaxSize()) { size[0] = this.size.width; size[1] = this.size.height }
}
