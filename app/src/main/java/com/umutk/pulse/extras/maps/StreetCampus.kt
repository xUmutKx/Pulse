package com.umutk.pulse.extras.maps

import com.umutk.pulse.tr
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** A lesson being given: what stands on the board, what the teacher says one after the other, and the part of the room where it is heard. */
internal class SLesson(val title: String, val board: List<String>, val says: List<String>, val x0: Float, val x1: Float, val y0: Float, val who: SActor?, val y1: Float = 1e9f)

/** Schools and universities from within: a corridor, and along it classrooms, a lecture hall, laboratories, a library, a canteen, computers, music, drawing and sport, another pair on every floor. */
internal object StreetCampus {
    private const val DARK = 0x2B2E32; private const val STEEL = 0xC4CCD0; private const val WHITE = 0xF6F6F2
    private val mix = StreetShapes::mix
    private val HIGHER = listOf(listOf("amphi"), listOf("library"), listOf("class", "computers"), listOf("lab", "class"), listOf("canteen", "computers"), listOf("art", "class"), listOf("amphi"), listOf("class", "lab"))
    private val LOWER = listOf(listOf("class", "canteen"), listOf("class", "lab"), listOf("library"), listOf("class", "music"), listOf("class", "art"), listOf("computers", "class"))
    private val NURSERY = listOf(listOf("play", "canteen"), listOf("play", "art"), listOf("play", "music"))

    fun rank(b: SBuilding): Int { val t = b.tags; val s = (t["amenity"] ?: "") + " " + (t["building"] ?: ""); val n = b.name.lowercase()
        return if ("kindergarten" in s || "anaokul" in n || "kreş" in n) 0 else if ("library" in s || "kütüphane" in n || "library" in n) 3 else if ("university" in s || "college" in s || "nivers" in n || "fakülte" in n || "faculty" in n || "enstitü" in n || "institute" in n) 2 else 1 }

    /** What stands over the door of one, and its name where the map has none. */
    fun title(d: SDoor): String = if (d.name.isNotBlank() || d.kind != "school") d.name else when (rank(d.b)) { 0 -> tr("Nursery school", "Anaokulu"); 2 -> tr("Faculty", "Fakülte"); 3 -> tr("Library", "Kütüphane"); else -> tr("School", "Okul") }

    fun make(door: SDoor, floor: Int, night: Float, luck: Int): SRoom {
        val b = door.b; if (floor == 0 && StreetFaculty.fits(b)) return StreetFaculty.hall(door, floor, night, luck); val rank = rank(b); val s = mix(b.seed, floor * 31 + 7); fun r(n: Int, of: Int): Int { return mix(s, n) % of }
        val plan = when (rank) { 0 -> NURSERY; 3 -> listOf(listOf("library")); 2 -> HIGHER; else -> LOWER }.let { it[floor % it.size] }; val one = plan.size == 1
        val side = sqrt(b.area.coerceAtLeast(80f)); val w = (side * .85f).coerceIn(if (one) 13f else 15f, 21f); val hallD = 3.1f; val d = hallD + (side * .62f).coerceIn(9.4f, if (one) 17f else 13f); val floors = max(1, b.levels); val high = if (one) 4f else 3.2f; val open = night < .55f
        val paint = if (rank == 2 || rank == 3) intArrayOf(0xF1EEE6, 0xE6EBEE, 0xEFE9DC)[r(3, 3)] else intArrayOf(0xF4EBCF, 0xDDEBE4, 0xDCE7F2, 0xF6E3DA)[r(3, 4)]; val line = intArrayOf(0x2F6A9E, 0x2F7D5A, 0xB5582F, 0x7A4A86, 0xB08A2E)[r(4, 5)]; val wood = intArrayOf(0xD0AE82, 0xB98A5A, 0xE0CDA8)[r(5, 3)]
        val sh = SShell(w, d, high, if (rank == 2 && b.area > 260f && StreetFaculty.way(b) == 1) Triple(0xB4B1A9, K.PLASTER, StreetOrders.RAW) else Triple(paint, K.PLASTER, 255), if (one && rank != 0) 0xB58A5C to K.BOARDS else 0xCFC8BA to K.TILES, floor, floors, 0x9AA0A4); val m = sh.m; val q = sh.q; val who = ArrayList<SActor>(); val sits = ArrayList<SSpot>(); val signs = ArrayList<SSign>(); val lessons = ArrayList<SLesson>()
        val sideWin = ArrayList<FloatArray>(); var y0 = hallD + 1.2f; while (y0 < d - 2f) { sideWin += floatArrayOf(y0, y0 + 1.6f, .95f, high - .55f); y0 += 2.5f }
        sh.holed(true, 0f, w, 1f, listOf(floatArrayOf(.8f, w / 2 - 1.2f, .9f, 2.5f))); sh.holed(false, 0f, d, 1f, sideWin); sh.holed(false, w, d, -1f, sideWin); sh.side(0f, d, w, d, 0f, high); sh.ring(); sh.ways(floor == 0)
        var house = 0
        with(StreetStudy(m, q, sh.stands, who, sits, signs, lessons, open, luck, s, b.seed, floor, rank, line, wood, high)) {
        val cut = if (one) w else w * (if (r(8, 2) == 0) .54f else .48f)
        if (one) sh.part(0f, hallD, w, hallD, w / 2, 2.25f, 1.6f) else { sh.part(0f, hallD, cut, hallD, cut * .5f, 2.15f, 1.05f); sh.part(cut, hallD, w, hallD, cut + (w - cut) * .5f, 2.15f, 1.05f); sh.part(cut, hallD, cut, d, -1f) }
        house = q.n
        room(plan[0], SKit(m, q, cut / 2, d, 1f, 0f), cut / 2 - .06f, d - hallD, 0); if (!one) room(plan[1], SKit(m, q, (cut + w) / 2, d, 1f, 0f), (w - cut) / 2 - .06f, d - hallD, 1)
        // the corridor: a stripe along it, a notice board, lockers, a bench, whoever is on the way
        val c = SKit(m, q, 0f, hallD, 1f, 0f); strips(SKit(m, q, w / 2, hallD, 1f, 0f), w / 2, hallD)
        for ((i, x) in (if (one) listOf(w / 2) else listOf(cut * .5f, cut + (w - cut) * .5f)).withIndex()) { sign(c, x, -.1f, 2.42f, .62f, SSign(title(plan[i]), line, 0xFFFFFF)) }
        val nb = if (one) w * .2f else cut * .16f; c.box(nb, -.08f, 1.5f, .04f, 1.05f, 1.95f, 0xA8794A, K.WOOD); for (i in 0..6) c.face(nb - .68f + i % 4 * .34f, nb - .42f + i % 4 * .34f, -.105f, 1.12f + i / 4 * .4f, 1.44f + i / 4 * .4f, intArrayOf(0xFDFCF6, 0xF2E08A, 0xBFE0EA, 0xF6C4B8)[mix(s, i + 9) % 4], K.PLASTER)
        val lk = if (one) w * .74f else cut + (w - cut) * .82f; for (i in -2..2) { val a = lk + i * .38f; if (a < w - .3f && a > (if (one) w / 2 + 1f else cut + (w - cut) * .5f + .8f)) { c.solid(a, -.27f, .37f, .38f, 0f, 1.8f, if (i % 2 == 0) line else StreetWorld.shade(line, .9f), K.PANEL); for (z in 0..2) c.box(a, -.465f, .2f, .01f, 1.5f + z * .06f, 1.52f + z * .06f, DARK) } }
        val bench = SKit(m, q, w * .26f, .5f, 1f, 0f); bench.solid(0f, 0f, 1.7f, .4f, .4f, .46f, wood, K.WOOD); for (g in floatArrayOf(-.7f, .7f)) bench.box(g, 0f, .06f, .36f, 0f, .4f, DARK); mark(bench, 0f, 0f, 1.7f, .4f); for (g in floatArrayOf(-.45f, .45f)) sits += SSpot(bench.x(g, .02f), bench.y(g, .02f), 0f, 1)
        if (open) for (i in 0..1) man(SSpot(w * .3f + i * .8f, 1.9f, if (i == 0) 90f else -90f), SSpot(w * .62f, 2.1f + i * .3f, 0f), SSpot(w * .15f, 1.8f, 180f), kid = rank < 2 && i == 0)
        }
        sh.close(); return SRoom(m, q, who, w, d, floor, floors, 0, sh.panes.toFloatArray(), sh.lx, high, signs = signs).also { it.solid = house; it.seats = sits; it.lessons = lessons }
    }

    private fun title(k: String) = when (k) { "amphi" -> tr("Lecture hall", "Amfi"); "class" -> tr("Classroom", "Derslik"); "library" -> tr("Library", "Kütüphane"); "computers" -> tr("Computers", "Bilgisayar"); "lab" -> tr("Laboratory", "Laboratuvar"); "canteen" -> tr("Canteen", "Kantin"); "music" -> tr("Music", "Müzik"); "art" -> tr("Drawing", "Resim"); else -> tr("Playroom", "Oyun odası") }
}

/** What is taught: short true lessons, spoken line by line. */
internal object StreetLessons {
    class Talk(val higher: Boolean, val title: String, val board: List<String>, val says: List<String>)
    private val all get() = listOf(
        Talk(true, tr("How bridges stand", "Köprüler"), listOf(tr("Pull and push", "Çekme ve basınç"), "F = m a"), listOf(
            tr("A bridge does one thing: it brings its load to the ground.", "Köprünün tek işi var: yükü yere indirmek."),
            tr("In a hanging bridge the deck hangs on cables, and the cables are only pulled.", "Asma köprüde tabliye kablolara asılıdır; kablolar yalnız çekilir."),
            tr("The towers are only pressed. Steel is good at being pulled, concrete at being pressed.", "Kuleler yalnız basılır. Çelik çekmeye, beton basmaya dayanıklıdır."),
            tr("The first bridge over the Bosphorus opened in 1973 and spans 1074 metres.", "Boğaz'ın ilk köprüsü 1973'te açıldı, orta açıklığı 1074 metredir."),
            tr("Wind matters more than cars. In 1940 the Tacoma bridge twisted itself apart.", "Rüzgâr arabalardan önemlidir. 1940'ta Tacoma Köprüsü salınarak yıkıldı."),
            tr("So today every long bridge is tried in a wind tunnel first.", "Bu yüzden bugün her uzun köprü önce rüzgâr tünelinde denenir."))),
        Talk(true, tr("Three empires", "Üç imparatorluk"), listOf("330", "1453", "1923"), listOf(
            tr("In the year 330 Constantine made this city his capital.", "330 yılında Konstantin bu kenti başkent yaptı."),
            tr("Hagia Sophia was finished in 537, after less than six years of work.", "Ayasofya 537'de, altı yıldan kısa sürede bitti."),
            tr("It stayed the largest cathedral for almost a thousand years.", "Yaklaşık bin yıl boyunca en büyük katedral kaldı."),
            tr("In 1453 Mehmed the Second took the city, and it became the Ottoman capital.", "1453'te İkinci Mehmed kenti aldı ve kent Osmanlı başkenti oldu."),
            tr("In 1923 the Republic was founded, and the capital moved to Ankara.", "1923'te Cumhuriyet kuruldu, başkent Ankara oldu."),
            tr("Under one street here you may walk over all three.", "Burada tek bir sokakta üçünün de üstünden geçersiniz."))),
        Talk(true, tr("Light from stars", "Yıldızların ışığı"), listOf("c = 299 792 km/s", tr("1 light year", "1 ışık yılı")), listOf(
            tr("Light needs eight minutes and twenty seconds from the Sun to us.", "Işık Güneş'ten bize sekiz dakika yirmi saniyede gelir."),
            tr("From the nearest other star it needs more than four years.", "En yakın diğer yıldızdan dört yıldan uzun sürede."),
            tr("So looking far away is looking back in time.", "Yani uzağa bakmak geçmişe bakmaktır."),
            tr("The light of the Andromeda galaxy left it two and a half million years ago.", "Andromeda'nın ışığı iki buçuk milyon yıl önce yola çıktı."),
            tr("Its colours tell us what a star is made of, though nobody was ever there.", "Kimse gitmedi ama ışığın renkleri yıldızın neden yapıldığını söyler."),
            tr("Most of it is hydrogen, the simplest thing there is.", "Çoğu hidrojendir, var olan en basit element."))),
        Talk(true, tr("Halving", "İkili arama"), listOf("1 000 000 -> 20", "log2 n"), listOf(
            tr("Think of a number up to one million. I will find it in twenty questions.", "Bir milyona kadar bir sayı tutun. Yirmi soruda bulurum."),
            tr("I ask for the middle: is it larger? Half of the numbers are gone.", "Ortasını sorarım: daha mı büyük? Sayıların yarısı gitti."),
            tr("Again the middle, and half of what is left is gone.", "Yine ortası; kalanın yarısı da gitti."),
            tr("This only works when things are in order. That is why we sort.", "Bu yalnız sıralı şeylerde işe yarar. Sıralamamız bundandır."),
            tr("Twice as many numbers cost only one question more.", "Sayılar iki katına çıkarsa yalnız bir soru eklenir."),
            tr("Good programs are not faster because they hurry, but because they skip.", "İyi program acele ettiği için değil, atladığı için hızlıdır."))),
        Talk(true, tr("What is inflation", "Enflasyon nedir"), listOf(tr("Prices", "Fiyatlar"), "1,5 x 1,5 = 2,25"), listOf(
            tr("Inflation is not one dear thing. It is nearly everything getting dearer.", "Enflasyon tek bir şeyin değil, hemen her şeyin pahalanmasıdır."),
            tr("We measure it with a basket: the same goods, bought every month.", "Bunu sepetle ölçeriz: her ay aynı mallar alınır."),
            tr("If prices rise by half two years running, they have not doubled.", "Fiyatlar iki yıl üst üste yüzde elli artarsa iki katına çıkmaz."),
            tr("They are two and a quarter times what they were.", "İki tam çeyrek katına çıkar."),
            tr("Falling inflation does not mean falling prices, only slower rising ones.", "Enflasyonun düşmesi fiyatların düşmesi değil, daha yavaş artmasıdır."),
            tr("Next week: who gains from it, and who pays.", "Haftaya: bundan kim kazanır, kim öder."))),
        Talk(true, tr("Why we sleep", "Neden uyuruz"), listOf(tr("90 minutes", "90 dakika"), "REM"), listOf(
            tr("We sleep about a third of our lives.", "Ömrümüzün yaklaşık üçte birini uyuyarak geçiririz."),
            tr("One night is four to six rounds of about ninety minutes.", "Bir gece, yaklaşık doksan dakikalık dört altı turdur."),
            tr("Deep sleep comes mostly early, dreams mostly towards morning.", "Derin uyku çoğunlukla başta, rüyalar sabaha doğru gelir."),
            tr("What you learned today is sorted while you sleep.", "Bugün öğrendikleriniz siz uyurken yerine yerleşir."),
            tr("So a night of sleep before the exam is worth more than a night of reading.", "Bu yüzden sınavdan önce uyumak, sabaha kadar okumaktan iyidir."),
            tr("I see that some of you have begun to practise.", "Bakıyorum, bazılarınız uygulamaya şimdiden başlamış."))),
        Talk(false, tr("Fractions", "Kesirler"), listOf("1/2 + 1/4 = 3/4", "2/4 = 1/2"), listOf(
            tr("Take one loaf and cut it into four equal parts.", "Bir ekmeği dört eşit parçaya bölelim."),
            tr("Each part is one quarter. Two quarters are one half.", "Her parça bir çeyrektir. İki çeyrek bir yarım eder."),
            tr("One half and one quarter: how much is that?", "Bir yarım, bir çeyrek daha: kaç eder?"),
            tr("Turn the half into two quarters. Now count: three quarters.", "Yarımı iki çeyrek yapın. Şimdi sayın: üç çeyrek."),
            tr("You may only add parts of the same size. That is the whole secret.", "Yalnız aynı büyüklükteki parçalar toplanır. Bütün sır bu."))),
        Talk(false, tr("What leaves do", "Yapraklar ne yapar"), listOf(tr("Light + water + air", "Işık + su + hava"), tr("sugar + oxygen", "şeker + oksijen")), listOf(
            tr("A leaf is a small kitchen that cooks with light.", "Yaprak, ışıkla pişiren küçük bir mutfaktır."),
            tr("Water comes from the roots, carbon dioxide from the air.", "Su köklerden, karbondioksit havadan gelir."),
            tr("Out of them it makes sugar, and gives us oxygen.", "Bunlardan şeker yapar ve bize oksijen verir."),
            tr("Leaves are green because green is the light they use least.", "Yapraklar yeşildir, çünkü en az yeşil ışığı kullanırlar."),
            tr("In autumn the green goes, and the yellow that was there all along is seen.", "Sonbaharda yeşil gider, hep orada olan sarı görünür."))),
        Talk(false, tr("The water's way", "Suyun yolculuğu"), listOf(tr("sea - cloud - rain", "deniz - bulut - yağmur")), listOf(
            tr("The Sun warms the sea, and a little of it rises as vapour.", "Güneş denizi ısıtır, bir kısmı buhar olup yükselir."),
            tr("High up it is cold. The vapour becomes tiny drops: a cloud.", "Yukarısı soğuktur. Buhar minik damlalara dönüşür: bulut."),
            tr("When the drops grow heavy, it rains.", "Damlalar ağırlaşınca yağmur yağar."),
            tr("The rain runs through streams and rivers back to the sea.", "Yağmur derelerden ırmaklara, oradan yine denize gider."),
            tr("The water in your glass has made this journey many, many times.", "Bardağınızdaki su bu yolculuğu defalarca yaptı."))),
        Talk(false, tr("Seven regions", "Yedi bölge"), listOf(tr("81 provinces", "81 il"), "Ağrı 5137 m"), listOf(
            tr("Turkey has seven regions and eighty-one provinces.", "Türkiye'de yedi bölge, seksen bir il vardır."),
            tr("The highest mountain is Ağrı, 5137 metres.", "En yüksek dağ Ağrı'dır: 5137 metre."),
            tr("The largest lake is Van, and its water is not sweet but full of soda.", "En büyük göl Van'dır; suyu tatlı değil, sodalıdır."),
            tr("The longest river that stays within the country is the Kızılırmak.", "Tamamı ülke içinde kalan en uzun ırmak Kızılırmak'tır."),
            tr("Now close your books. Who can name the seven?", "Şimdi kitapları kapatın. Yedisini kim sayacak?"))))
    fun of(rank: Int, n: Int): Talk { val l = all.filter { it.higher == (rank >= 2) }; return l[(n and 0x7FFFFFFF) % l.size] }
}
