package com.umutk.pulse.extras.maps

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.random.Random

/** A message on the player's telephone; [mine] when the player wrote it. */
internal class SNote(val who: String, val text: String, val mine: Boolean, val at: Long)
/** A house of one's own. */
internal class SHome(val lat: Double, val lon: Double, val name: String, val price: Int)

/**
 * The town's people write to the player: somebody wants a parcel fetched, a lift, a picture, a ring found again; an estate agent has a house.
 * Nothing of it stands on the screen. It is all in the telephone's messages, answered with a word, and a dot on the little map.
 * Used from the game's own thread; the telephone only reads.
 */
internal class StreetErrands(private val sp: android.content.SharedPreferences) {
    // ---- kept on the phone
    var money by mutableIntStateOf(sp.getInt("sg_money", 250)); private set
    /** What lies in the bank and what is owed to it. The cash machine moves it, by hand. */
    var saved by mutableIntStateOf(sp.getInt("sg_bank", 0)); private set
    var owed by mutableIntStateOf(sp.getInt("sg_owed", 0)); private set
    private fun books() { sp.edit().putInt("sg_bank", saved).putInt("sg_owed", owed).apply(); save() }
    fun draw(n: Int): Boolean { if (n <= 0 || n > saved) return false; saved -= n; money += n; books(); return true }
    fun store(n: Int): Boolean { if (n <= 0 || n > money) return false; money -= n; saved += n; books(); return true }
    /** How much the bank still lends; a tenth more comes to be paid back. */ val limit get() = (10_000 - owed).coerceAtLeast(0) * 10 / 11
    fun borrow(n: Int): Boolean { if (n <= 0 || n > limit) return false; owed += n + n / 10; money += n; books(); return true }
    fun repay(n: Int): Boolean { val k = minOf(n, owed); if (k <= 0 || k > money) return false; money -= k; owed -= k; books(); return true }
    var notes by mutableStateOf(readNotes()); private set
    var homes by mutableStateOf(readHomes()); private set
    var bag by mutableStateOf((sp.getString("sg_bag", "") ?: "").split(',').filter { it.isNotEmpty() }.toSet()); private set
    /** What is in the hand, one of [StreetTools]. */ var held by mutableStateOf(sp.getString("sg_held", "") ?: "")
    var unread by mutableIntStateOf(sp.getInt("sg_unread", 0)); private set
    /** Nobody writes. */ var quiet by mutableStateOf(sp.getBoolean("sg_quiet", false)); private set
    /** The words one can answer with now, by who asked. */ var replies by mutableStateOf<Pair<String, List<String>>?>(null); private set
    private val dug: MutableSet<String> = (sp.getString("sg_dug", "") ?: "").split(',').filter { it.isNotEmpty() }.toMutableSet()

    private enum class Kind { PARCEL, SHOPPING, LIFT, FISH, PHOTO, CAR, SHIFT, BUSK, RING, LAUNDRY, PIZZA, MOVER, FLYERS, WAITER, CLERK, TOUR, CAT, SOUP, STRAYS, GRANT, DANCE, BOOK, PLAY }
    /** One thing to do: from [a] to [b] (places on the earth), [n] of something, what it pays. */
    private class Job(val kind: Kind, val who: String, val pay: Int, val a: DoubleArray?, val b: DoubleArray?, val aName: String, val bName: String, val n: Int, val type: Int = -1) { var stage = 0; var done = 0; var secs = 0f; var last = -1; /** Whom one has been to. */ val met = HashSet<Any>() }
    private var job: Job? = null; private var offer: Job? = null; private var offerAge = 0f
    private var house: SHome? = null; private var houseAge = 0f
    private var next = 25f; private var nextHouse = 160f; private var rent = 0f; private val rnd = Random(System.nanoTime())
    /** A car that was somebody's: where it stood, how long ago, whether it was missed. */
    private class Taken(val car: SCar, val lat: Double, val lon: Double) { var age = 0f; var missed = false; var ours = false }
    private var taken: Taken? = null; private val fair = rnd.nextInt(3)
    /** What the finger did since the last step. */ private var fishes = 0; private var snap = false; private var played = 0f; private var ring = false; private var danced = 0f
    /** What is still to be said, and in how many seconds. */ private class Later(val who: String, val text: String, var secs: Float); private val later = ArrayList<Later>()
    /** A talk that goes on, and where it is. */ private var talk: StreetTalks.Talk? = null; private var talkAt = 0; private var talkAge = 0f; private var nextTalk = 70f

    private fun save() = sp.edit().putInt("sg_money", money).putInt("sg_unread", unread).putString("sg_bag", bag.joinToString(",")).putString("sg_held", held).putBoolean("sg_quiet", quiet).putString("sg_dug", dug.toList().takeLast(200).joinToString(","))
        .putString("sg_notes", JSONArray().apply { for (n in notes) put(JSONObject().put("w", n.who).put("t", n.text).put("m", n.mine).put("a", n.at)) }.toString())
        .putString("sg_homes", JSONArray().apply { for (h in homes) put(JSONObject().put("a", h.lat).put("o", h.lon).put("n", h.name).put("p", h.price)) }.toString()).apply()
    private fun readNotes(): List<SNote> = runCatching { val a = JSONArray(sp.getString("sg_notes", "[]")); List(a.length()) { i -> a.getJSONObject(i).let { SNote(it.getString("w"), it.getString("t"), it.getBoolean("m"), it.getLong("a")) } } }.getOrDefault(emptyList())
    private fun readHomes(): List<SHome> = runCatching { val a = JSONArray(sp.getString("sg_homes", "[]")); List(a.length()) { i -> a.getJSONObject(i).let { SHome(it.getDouble("a"), it.getDouble("o"), it.getString("n"), it.getInt("p")) } } }.getOrDefault(emptyList())

    private fun note(who: String, text: String, mine: Boolean = false) { notes = (notes + SNote(who, text, mine, System.currentTimeMillis())).takeLast(90); if (!mine) unread++; save() }
    /** Somebody of the story writes. */ fun write(who: String, text: String) = note(who, text)
    /** So many things were bought since the game began. */ @Volatile var bought = 0; private set
    fun seen() { if (unread != 0) { unread = 0; save() } }
    fun hush() { quiet = !quiet; save() }
    fun hold(id: String) { held = if (held == id) "" else id; save() }
    fun buy(t: STool): Boolean { if (t.id in bag) { hold(t.id); return true }; if (money < t.price) return false; money -= t.price; bag = bag + t.id; held = t.id; save(); return true }
    /** What was bought in the shops, the newest first: its name and what it cost. */
    var things by mutableStateOf((sp.getString("sg_things", "") ?: "").split('\n').filter { '\t' in it }.map { it.substringBefore('\t') to it.substringAfter('\t') }); private set
    fun take(name: String, price: Int): Boolean { if (money < price) return false; money -= price; bought++; things = (listOf(name.replace('\t', ' ').replace('\n', ' ') to "₺%,d".format(price)) + things).take(120); sp.edit().putString("sg_things", things.joinToString("\n") { it.first + "\t" + it.second }).apply(); save(); return true }
    /** What the things are good for. */ val sack = StreetBag(sp)
    /** What stands in the player's houses. */ val rooms = SHouse(sp)
    private fun keepThings() = sp.edit().putString("sg_things", things.joinToString("\n") { it.first + "\t" + it.second }).apply()
    /** One thing out of the bag; false when it is not there. */
    fun lose(name: String): Boolean { val i = things.indexOfFirst { it.first == name }; if (i < 0) return false; things = things.filterIndexed { k, _ -> k != i }; keepThings(); return true }
    /** Something was put on or off: the lists look again. */ var stamp by mutableIntStateOf(0); private set
    fun touched() { stamp++ }
    /** Things that come back into the bag. */
    fun back(l: List<String>) { if (l.isEmpty()) return; things = l.map { it to "" } + things; keepThings() }
    fun pay(n: Int): Boolean { if (money < n) return false; money -= n; save(); return true }
    /** The player's own house behind this door. */
    fun homeAt(g: StreetPlay, d: SDoor): SHome? { val p = earth(g, d.x + d.nx * 1.2f, d.y + d.ny * 1.2f); return homes.firstOrNull { abs(it.lat - p[0]) < 3e-5 && abs(it.lon - p[1]) < 4e-5 } }
    fun earn(n: Int) { money = (money + n).coerceAtLeast(0); save() }

    // ---------------------------------------------------------------- told by the game
    fun caught() { fishes++ }
    fun snapped() { snap = true }
    fun playing(dt: Float) { played += dt }
    /** Somebody's car was got into. */
    fun took(g: StreetPlay, c: SCar) { if (c.mine || c.tag == "own" || c.tag == "mine") return; taken = Taken(c, g.lat0 + c.y / g.ky, g.lon0 + c.x / g.kx).also { t -> t.ours = job.let { it != null && it.kind == Kind.CAR && it.type == c.type } } }
    /** Where the ring lies that somebody lost, to be found with the detector. */
    fun lost(g: StreetPlay): FloatArray? = job?.takeIf { it.kind == Kind.RING && it.stage == 0 }?.a?.let { at(g, it) }
    fun foundRing() { ring = true }
    fun dancing(dt: Float) { danced += dt }
    fun isDug(k: String) = k in dug
    fun dig(k: String, worth: Int) { dug += k; earn(worth) }

    private fun at(g: StreetPlay, p: DoubleArray) = floatArrayOf(((p[1] - g.lon0) * g.kx).toFloat(), ((p[0] - g.lat0) * g.ky).toFloat())
    private fun far(g: StreetPlay, p: DoubleArray): Float { val q = at(g, p); return hypot(q[0] - g.x, q[1] - g.y) }
    /** The place the next step is at, for the little map. */
    fun target(g: StreetPlay): FloatArray? = job?.let { j -> (if (j.stage != 1) j.a ?: j.b else j.b)?.let { at(g, it) } }

    // ---------------------------------------------------------------- the words
    private val names get() = tr("Alice,Tom,Nora,Sam,Grace,Leo,Ruth,Ben,Clara,Max", "Ayşe,Kemal,Zeynep,Murat,Elif,Hasan,Fatma,Can,Derya,Okan").split(',')
    private val agent get() = tr("Estate agent", "Emlakçı"); private val shady get() = tr("Unknown number", "Bilinmeyen numara"); private val police get() = tr("Police", "Polis"); private val depot get() = tr("Bus depot", "Otobüs garajı")
    private fun yes() = tr("On my way", "Hallederim"); private fun no() = tr("Can't now", "Şimdi olmaz"); private fun drop() = tr("Can't do it after all", "Vazgeçtim"); private fun take() = tr("I'll take it", "Alıyorum")
    private fun way(g: StreetPlay, p: DoubleArray): String { val q = at(g, p); val dx = q[0] - g.x; val dy = q[1] - g.y; val i = Math.floorMod(Math.round(atan2(dx, dy) / (PI.toFloat() / 4f)), 8)
        val c = tr("north,north-east,east,south-east,south,south-west,west,north-west", "kuzeyde,kuzeydoğuda,doğuda,güneydoğuda,güneyde,güneybatıda,batıda,kuzeybatıda").split(',')[i]; val m = (hypot(dx, dy) / 10).toInt() * 10; return tr("$m m to the $c", "$m m $c") }
    /** What a door is called: its own name, else its kind and the street it is in. */
    private fun call(w: SWorld, d: SDoor): String { val kind = StreetWorld.kindName(d.kind); if (d.name.isNotBlank()) return d.name; var bd = 30f; var n = ""; for (r in w.roads) if (r.name.isNotBlank()) { val q = StreetShapes.near(r.p, d.x, d.y); if (q < bd) { bd = q; n = r.name } }; return if (n.isEmpty()) kind else "$n, " + kind.lowercase() }
    private fun earth(g: StreetPlay, x: Float, y: Float) = doubleArrayOf(g.lat0 + y / g.ky, g.lon0 + x / g.kx)

    private val BOOKS = Regex("book|kitap|kitab|sahaf|librair|libreria|buch|本|kırtasiye")
    private val WASH = Regex("laundr|lavander|wash|çamaşır|kuru tem|temizleme|waschsalon|laverie|ランドリー|洗")
    // ---------------------------------------------------------------- what is asked for
    private fun make(g: StreetPlay, want: Kind? = null): Job? { val w = g.world ?: return null; val who = names[rnd.nextInt(names.size)]
        fun door(from: Float, to: Float, ok: (SDoor) -> Boolean) = w.doors.filter { ok(it) && hypot(it.x - g.x, it.y - g.y) in from..to }.randomOrNull(rnd)
        fun pt(d: SDoor) = earth(g, d.x + d.nx * 1.2f, d.y + d.ny * 1.2f)
        fun way(a: SDoor, b: SDoor) = hypot(a.x - b.x, a.y - b.y)
        return when (want ?: Kind.entries[rnd.nextInt(Kind.entries.size)]) {
            Kind.PARCEL -> { val a = door(15f, 140f) { it.kind == "shop" || it.kind == "office" } ?: return null; val b = door(30f, 220f) { it.kind == "home" && way(it, a) > 40f } ?: return null; Job(Kind.PARCEL, who, 25 + (way(a, b) * .25f).toInt(), pt(a), pt(b), call(w, a), call(w, b), 1) }
            Kind.SHOPPING -> { val a = door(10f, 180f) { it.kind == "market" || it.kind == "pharmacy" || it.kind == "cafe" } ?: return null; val b = door(30f, 220f) { it.kind == "home" && way(it, a) > 30f } ?: return null; Job(Kind.SHOPPING, who, 35 + (way(a, b) * .25f).toInt(), pt(a), pt(b), call(w, a), call(w, b), 1) }
            // only where a car can come close to both doors
            Kind.LIFT -> { fun road(d: SDoor) = w.roads.any { it.cars && StreetShapes.near(it.p, d.x, d.y) < 14f }
            val a = door(20f, 160f) { road(it) } ?: return null; val b = door(40f, 260f) { way(it, a) > 90f && road(it) } ?: return null; Job(Kind.LIFT, who, 40 + (way(a, b) * .35f).toInt(), pt(a), pt(b), call(w, a), call(w, b), 1) }
            // the dirty things are fetched, washed at the launderette and brought back
            Kind.LAUNDRY -> { val a = door(12f, 170f) { it.kind == "home" || it.kind == "hotel" } ?: return null; val wash = door(8f, 260f) { it.kind == "shop" && WASH.containsMatchIn(it.name.lowercase()) } ?: door(20f, 220f) { it.kind == "shop" && way(it, a) > 20f } ?: return null; Job(Kind.LAUNDRY, if (a.kind == "hotel") call(w, a) else who, 60 + (way(a, wash) * .5f).toInt(), pt(a), pt(wash), call(w, a), call(w, wash), 12) }
            Kind.PIZZA -> { val a = door(10f, 170f) { it.kind == "restaurant" || it.kind == "cafe" } ?: return null; val b = door(40f, 260f) { it.kind == "home" && way(it, a) > 50f } ?: return null; Job(Kind.PIZZA, call(w, a), 40 + (way(a, b) * .35f).toInt(), pt(a), pt(b), call(w, a), call(w, b), 45 + (way(a, b) * .9f).toInt()) }
            Kind.MOVER -> { fun road(d: SDoor) = w.roads.any { it.cars && StreetShapes.near(it.p, d.x, d.y) < 14f }
                val a = door(15f, 180f) { it.kind == "shop" && road(it) } ?: return null; val b = door(60f, 280f) { it.kind == "home" && way(it, a) > 80f && road(it) } ?: return null; Job(Kind.MOVER, who, 90 + (way(a, b) * .4f).toInt(), pt(a), pt(b), call(w, a), call(w, b), 1) }
            Kind.FLYERS -> { val a = door(5f, 200f) { it.kind == "shop" || it.kind == "cafe" || it.kind == "restaurant" } ?: return null; Job(Kind.FLYERS, call(w, a), 70, pt(a), null, call(w, a), "", 8) }
            Kind.WAITER -> { val a = door(5f, 200f) { it.kind == "restaurant" || it.kind == "cafe" } ?: return null; Job(Kind.WAITER, call(w, a), 85, pt(a), null, call(w, a), "", 4) }
            Kind.CLERK -> { val a = door(5f, 200f) { it.kind == "market" || it.kind == "pharmacy" || it.kind == "shop" } ?: return null; Job(Kind.CLERK, call(w, a), 95, pt(a), null, call(w, a), "", 45) }
            Kind.TOUR -> { val a = door(10f, 260f) { it.kind == "hotel" } ?: door(10f, 160f) { it.kind == "cafe" } ?: return null; val b = w.buildings.filter { it.name.isNotBlank() && it.name != a.name && hypot(it.mx - a.x, it.my - a.y) in 50f..280f }.randomOrNull(rnd) ?: return null; Job(Kind.TOUR, tr("Tourists", "Turistler"), 80 + (hypot(b.mx - a.x, b.my - a.y) * .3f).toInt(), pt(a), earth(g, b.mx, b.my), call(w, a), b.name, 1) }
            Kind.CAT -> { val a = door(8f, 260f) { it.kind == "pharmacy" } ?: door(8f, 180f) { it.kind == "market" } ?: return null; val b = door(30f, 240f) { it.kind == "home" && way(it, a) > 30f } ?: return null; Job(Kind.CAT, who, 40 + (way(a, b) * .2f).toInt(), pt(a), pt(b), call(w, a), call(w, b), 1, rnd.nextInt(StreetTalks.pets.size)) }
            Kind.SOUP -> { val a = door(8f, 200f) { it.kind == "restaurant" || it.kind == "cafe" } ?: return null; val b = door(30f, 230f) { it.kind == "home" && way(it, a) > 30f } ?: return null; Job(Kind.SOUP, who, 35 + (way(a, b) * .2f).toInt(), pt(a), pt(b), call(w, a), call(w, b), 1) }
            Kind.BOOK -> { val a = door(8f, 260f) { it.kind == "shop" && BOOKS.containsMatchIn(it.name.lowercase()) } ?: door(8f, 260f) { it.kind == "school" } ?: return null; val b = door(30f, 240f) { it.kind == "home" && way(it, a) > 30f } ?: return null; Job(Kind.BOOK, who, 35 + (way(a, b) * .2f).toInt(), pt(a), pt(b), call(w, a), call(w, b), 1) }
            Kind.STRAYS -> { val a = door(5f, 220f) { it.kind == "market" } ?: return null; Job(Kind.STRAYS, who, 55, pt(a), null, call(w, a), "", 3) }
            // a school, a university or a hospital asks for help: one brings what one can spare
            Kind.GRANT -> { val a = door(8f, 400f) { (it.kind == "school" || it.kind == "hospital") && it.name.isNotBlank() } ?: return null; val n = (money / 5 / 10 * 10).coerceIn(30, 400); if (money < n + 20) return null; Job(Kind.GRANT, a.name, -n, pt(a), null, a.name, "", n, if (a.kind == "hospital") 1 else 0) }
            Kind.PLAY -> { val a = door(8f, 480f) { StreetStage.fits(it, 0) } ?: return null; Job(Kind.PLAY, who, 70, pt(a), null, call(w, a), "", 45) }
            Kind.DANCE -> { val a = door(8f, 320f) { StreetVenues.dances(it) } ?: return null; Job(Kind.DANCE, who, 60, pt(a), null, call(w, a), "", 25) }
            Kind.FISH -> { if (w.water.isEmpty() && !w.sea) return null; val n = 1 + rnd.nextInt(3); Job(Kind.FISH, who, 45 * n, null, null, "", "", n) }
            Kind.PHOTO -> { val b = w.buildings.filter { it.name.isNotBlank() && hypot(it.mx - g.x, it.my - g.y) in 40f..260f }.randomOrNull(rnd) ?: return null; Job(Kind.PHOTO, who, 50, earth(g, b.mx, b.my), null, b.name, "", 1) }
            Kind.CAR -> { val c = g.life.cars.filter { it.parked && !it.mine && it.tag != "own" && it.type in setOf(StreetShapes.SEDAN, StreetShapes.HATCH, StreetShapes.SUV, StreetShapes.VAN, StreetShapes.OLD) && hypot(it.x - g.x, it.y - g.y) < 170f }.randomOrNull(rnd) ?: return null
                val b = door(60f, 260f) { d -> d.kind != "home" && w.roads.any { it.cars && StreetShapes.near(it.p, d.x, d.y) < 14f } } ?: return null; Job(Kind.CAR, shady, 320, earth(g, c.x, c.y), pt(b), "", call(w, b), 1, c.type) }
            Kind.SHIFT -> if (g.life.boards.isEmpty()) null else Job(Kind.SHIFT, depot, 150, null, null, "", "", 4)
            Kind.BUSK -> if ("guitar" !in bag) null else Job(Kind.BUSK, who, 90, null, null, "", "", 60)
            Kind.RING -> { if ("detector" !in bag) return null; for (i in 0 until 40) { val a = rnd.nextFloat() * 6.2831855f; val r = 40f + rnd.nextFloat() * 70f; val px = g.x + cos(a) * r; val py = g.y + kotlin.math.sin(a) * r; if (w.free(px, py) && !w.wet(px, py) && w.roads.none { it.cars && StreetShapes.near(it.p, px, py) < it.w }) return Job(Kind.RING, who, 110, earth(g, px, py), null, "", "", 1) }; null } } }

    private fun carName(t: Int) = when (t) { StreetShapes.HATCH -> tr("hatchback", "hatchback"); StreetShapes.SUV -> "SUV"; StreetShapes.VAN -> tr("van", "minibüs"); StreetShapes.OLD -> tr("classic car", "klasik araba"); else -> tr("saloon", "sedan") }
    private fun ask(g: StreetPlay, j: Job): String { val a = j.a?.let { way(g, it) } ?: ""; val b = j.b?.let { way(g, it) } ?: ""; val p = "₺${j.pay}"
        return when (j.kind) {
            Kind.PARCEL -> tr("Hi, a parcel of mine waits at ${j.aName} ($a). Could you bring it to ${j.bName} ($b)? $p for you.", "Selam, ${j.aName} adresinde bir paketim var ($a). ${j.bName} adresine getirir misin ($b)? $p veririm.")
            Kind.SHOPPING -> tr("I can't go out today. Could you go into ${j.aName} ($a), get my list and bring it to ${j.bName} ($b)? $p.", "Bugün çıkamıyorum. ${j.aName} içine girip listemi alır mısın ($a)? ${j.bName} adresine getir ($b), $p.")
            Kind.LIFT -> tr("I need a lift. I'm at ${j.aName} ($a), going to ${j.bName}. Come with a car, $p.", "Araba lazım. ${j.aName} önündeyim ($a), ${j.bName} adresine gideceğim. Arabayla gel, $p.")
            Kind.FISH -> tr("Guests tonight and no fish! Bring me ${j.n} from the shore, $p.", "Akşama misafir var, balık yok! Kıyıdan ${j.n} balık tutar mısın, $p.")
            Kind.PHOTO -> tr("I need a good picture of ${j.aName} ($a). Take one with your phone's camera, $p.", "${j.aName} için güzel bir fotoğraf lazım ($a). Telefonunla çeker misin, $p.")
            Kind.CAR -> tr("No questions. A ${carName(j.type)} stands $a. Bring it to ${j.bName} ($b). $p.", "Soru sorma. $a bir ${carName(j.type)} duruyor. ${j.bName} önüne getir ($b). $p.")
            Kind.SHIFT -> tr("A driver is ill. Take the wheel of a bus and drive ${j.n} stops of its line, $p.", "Şoförümüz hasta. Bir otobüsün direksiyonuna geç, hattında ${j.n} durak sür, $p.")
            Kind.BUSK -> tr("Our street is so quiet. Play your guitar out there for a minute, $p.", "Sokak çok sessiz. Dışarıda bir dakika gitar çalar mısın, $p.")
            Kind.CAT -> { val n = StreetTalks.pets[j.type]; tr("$n won't eat and just sleeps, the vet says she needs drops. Could you get them at ${j.aName} ($a) and bring them to ${j.bName} ($b)? $p for your trouble.", "$n hiçbir şey yemiyor, hep uyuyor; veteriner damla yazdı. ${j.aName} ($a) uğrayıp ilacı alır, ${j.bName} adresine getirir misin ($b)? Zahmetine $p.") }
            Kind.SOUP -> tr("My grandmother has a cold and lives alone. Could you take her a hot soup from ${j.aName} ($a)? She is at ${j.bName} ($b), $p.", "Babaannem üşütmüş, yalnız yaşıyor. ${j.aName} ($a) sıcak bir çorba alıp ona götürür müsün? Adresi ${j.bName} ($b), $p.")
            Kind.BOOK -> tr("My exam is tomorrow and the book I need lies at ${j.aName} ($a). Could you bring it to ${j.bName} ($b)? $p.", "Yarın sınavım var, bana lazım olan kitap ${j.aName} içinde ($a). ${j.bName} adresine getirir misin ($b)? $p.")
            Kind.STRAYS -> tr("The street cats wait for me every evening, but I'm away. Get some food at ${j.aName} ($a) and look after ${j.n} of the houses they sit at. $p.", "Sokak kedileri her akşam beni bekler ama şehir dışındayım. ${j.aName} ($a) mama alıp ${j.n} köşeye bırakır mısın? $p.")
            Kind.GRANT -> if (j.type == 1) tr("We are collecting for a new children's ward. ₺${j.n} would help a lot. Our door is open ($a).", "Çocuk servisi için bağış topluyoruz. ₺${j.n} çok işe yarar. Kapımız açık ($a).") else tr("We are collecting for a pupil who cannot pay for books and meals. ₺${j.n} would see them through the term. Our door is open ($a).", "Kitap ve yemek parasını karşılayamayan bir öğrencimiz için bağış topluyoruz. ₺${j.n} dönemi çıkarır. Kapımız açık ($a).")
            Kind.PLAY -> tr("Tonight the old master hands on his turban at ${j.aName} ($a). I kept you a seat. Sit through the play and $p is yours!", "Bu akşam ${j.aName} sahnesinde ($a) usta kavuğunu devrediyor. Sana yer ayırdım, oyunu sonuna kadar izle, $p senin!")
            Kind.DANCE -> tr("Everybody is at ${j.aName} tonight ($a), but nobody dares to dance. Come and start, $p says you can't!", "Bu akşam herkes ${j.aName} içinde ($a) ama kimse dansa kalkmıyor. Gel başlat, $p iddiasına var mısın?")
            Kind.LAUNDRY -> tr("The basket is overflowing. Fetch it from ${j.aName} ($a), wash it at ${j.bName} ($b) and bring it back, $p.", "Çamaşır sepeti taştı. ${j.aName} adresinden al ($a), ${j.bName} içinde yıka ($b), geri getir, $p.")
            Kind.PIZZA -> tr("An order is ready here ($a). Bring it to ${j.bName} ($b) while it is hot: $p, and half as much again if you make it in ${j.n} seconds.", "Sipariş hazır ($a). ${j.bName} adresine sıcakken götür ($b): $p, ${j.n} saniyede yetişirse yarısı kadar da bahşiş.")
            Kind.MOVER -> tr("My furniture waits at ${j.aName} ($a). Come with a car and take it to ${j.bName} ($b), $p.", "Mobilyalarım ${j.aName} önünde bekliyor ($a). Arabayla gel, ${j.bName} adresine götür ($b), $p.")
            Kind.FLYERS -> tr("Take a pile of leaflets from us ($a) and hand them to ${j.n} people in the street, $p.", "Bizden bir deste el ilanı al ($a), sokakta ${j.n} kişiye dağıt, $p.")
            Kind.WAITER -> tr("We are one waiter short ($a). Serve ${j.n} guests, $p.", "Bugün bir garson eksik ($a). ${j.n} müşteriye servis yap, $p.")
            Kind.CLERK -> tr("Could you mind the shop ($a) for ${j.n} seconds? $p.", "${j.n} saniye dükkâna bakar mısın ($a)? $p.")
            Kind.TOUR -> tr("We are at ${j.aName} ($a) and would love to see ${j.bName} ($b). Will you walk us there? $p.", "${j.aName} önündeyiz ($a), ${j.bName} görmek istiyoruz ($b). Bizi yürüyerek götürür müsün? $p.")
            Kind.RING -> tr("I lost my ring, about $a. You have a detector, haven't you? $p if you find it.", "Yüzüğümü düşürdüm, yaklaşık $a. Dedektörün var değil mi? Bulursan $p.") } }

    // ---------------------------------------------------------------- the list of work in the telephone
    class Work(val id: String, val name: String, val glyph: String, val pay: String)
    val works get() = listOf(Work("PARCEL", tr("Courier", "Kurye"), "work", "₺25+"), Work("PIZZA", tr("Food delivery", "Yemek teslimatı"), "food", "₺40+"), Work("LAUNDRY", tr("Laundry", "Çamaşır"), "shirt", "₺60+"), Work("SHOPPING", tr("Shopping", "Alışveriş"), "market", "₺35+"), Work("WAITER", tr("Waiter", "Garson"), "cafe", "₺85"), Work("CLERK", tr("Shop assistant", "Tezgâhtar"), "market", "₺95"),
        Work("CAT", tr("For a sick cat", "Hasta kedi için"), "heart", "₺40+"), Work("SOUP", tr("Soup for a neighbour", "Komşuya çorba"), "food", "₺35+"), Work("BOOK", tr("A book for the exam", "Sınav kitabı"), "story", "₺35+"), Work("STRAYS", tr("Street cats", "Sokak kedileri"), "life", "₺55"), Work("GRANT", tr("Donate", "Bağış yap"), "hospital", "₺"), Work("DANCE", tr("Dance", "Dans"), "dance", "₺60"), Work("PLAY", tr("The turban's night", "Kavuk gecesi"), "ticket", "₺70"),
        Work("LIFT", tr("Driver", "Şoför"), "car", "₺40+"), Work("MOVER", tr("Furniture mover", "Nakliye"), "home", "₺90+"), Work("SHIFT", tr("Bus driver", "Otobüs şoförü"), "bus", "₺150"), Work("TOUR", tr("Tour guide", "Rehber"), "walk", "₺80+"), Work("FLYERS", tr("Leaflets", "El ilanı"), "story", "₺70"), Work("PHOTO", tr("Photographer", "Fotoğrafçı"), "city", "₺50"),
        Work("FISH", tr("Fishing", "Balıkçılık"), "fish", "₺45+"), Work("BUSK", tr("Street music", "Sokak müziği"), "guitar", "₺90"), Work("RING", tr("Treasure hunt", "Define arama"), "detector", "₺"))
    /** Which work one has now, what is to be done, and how far it is. */
    var at by mutableStateOf<Triple<String, String, String>?>(null); private set
    /** Asked for and not to be had here now. */ var none by mutableStateOf(""); private set
    fun want(g: StreetPlay, id: String) { if (job != null) return; val k = Kind.entries.first { it.name == id }; var j: Job? = null; for (i in 0..3) { j = make(g, k); if (j != null) break }; none = if (j == null) id else ""; if (j == null) return; offer = null; job = j; note(j.who, ask(g, j)); show(g); ask() }
    fun leave(g: StreetPlay) { val j = job ?: return; job = null; next = 100f; note(j.who, tr("Pity. Never mind.", "Yazık. Neyse, boş ver.")); show(g); ask() }
    private fun show(g: StreetPlay) { val j = job; at = j?.let { q -> val t = target(g); val m = t?.let { hypot(it[0] - g.x, it[1] - g.y).toInt() }; val part = when (q.kind) { Kind.FLYERS, Kind.WAITER, Kind.FISH, Kind.SHIFT, Kind.STRAYS -> "${q.done}/${q.n}"; Kind.CLERK, Kind.BUSK, Kind.DANCE, Kind.PLAY -> "${q.secs.toInt()}/${q.n}"; Kind.LAUNDRY -> if (q.stage == 1 && q.secs > 0f) "${q.secs.toInt()}/${q.n}" else ""; Kind.PIZZA -> if (q.stage == 1) "${(q.n - q.secs).toInt().coerceAtLeast(0)}" else ""; else -> "" }
        Triple(q.kind.name, if (q.stage == 1 && q.b != null) q.bName else if (q.a != null) q.aName else q.who, listOf(part, m?.let { "$it m" } ?: "").filter { it.isNotEmpty() }.joinToString("   ")) } }
    /** The agent looks for a house at once. */
    fun seek(g: StreetPlay) { if (house == null) for (i in 0..5) if (list(g)) return }
    /** A house near by that is for sale. */
    private fun list(g: StreetPlay): Boolean { val w = g.world ?: return false; nextHouse = 420f; val d = w.doors.filter { it.kind == "home" && hypot(it.x - g.x, it.y - g.y) < 200f }.randomOrNull(rnd) ?: return false; val p = earth(g, d.x + d.nx * 1.2f, d.y + d.ny * 1.2f); if (homes.any { abs(it.lat - p[0]) < 2e-4 && abs(it.lon - p[1]) < 2e-4 }) return false
        val h = SHome(p[0], p[1], call(w, d), 900 + d.seed.let { Math.floorMod(it, 32) } * 100); house = h; houseAge = 0f; note(agent, tr("A house has come up: ${h.name}, ${way(g, p)}. ₺${h.price}.", "Bir ev çıktı: ${h.name}, ${way(g, p)}. ₺${h.price}.")); ask(); return true }

    // ---------------------------------------------------------------- answers
    /** The player answers with [word]. From the game's own thread. */
    fun reply(g: StreetPlay, word: String) { val r = replies ?: return; if (word !in r.second) return; note(r.first, word, true); val o = offer; val h = house; val j = job
        when {
            word == yes() && o != null -> { job = o; offer = null; note(o.who, tr("Great, thank you!", "Harika, sağ ol!")) }
            word == no() && o != null -> { offer = null; note(o.who, tr("All right, another time.", "Peki, başka zaman.")); next = 90f + rnd.nextFloat() * 90f }
            word == take() && h != null -> if (money >= h.price) { money -= h.price; homes = homes + h; house = null; note(agent, tr("The keys are yours. ${h.name}. I'll send you the rent of its spare room now and then.", "Anahtarlar sizin: ${h.name}. Boş odanın kirasını ara ara yollarım.")) } else { house = null; note(agent, tr("That needs ₺${h.price}, you have ₺$money. Write me when you have it.", "₺${h.price} gerekiyor, sizde ₺$money var. Birikince yine yazarım.")) }
            word == no() && h != null -> { house = null; note(agent, tr("I'll look for another one.", "Başkasına bakarım.")) }
            talk != null && o == null && h == null && r.first == talk!!.who -> { val t = talk!!; val s = t.steps[talkAt]; val i = s.say.indexOfFirst { it() == word }; if (i >= 0) { later += Later(t.who, s.back[i](), 2.5f + rnd.nextFloat() * 2f); talkAt++; talkAge = 0f; if (talkAt >= t.steps.size) { talk = null; nextTalk = 240f + rnd.nextFloat() * 240f } else later += Later(t.who, t.steps[talkAt].ask(), 8f) } }
            word == drop() && j != null -> { job = null; note(j.who, tr("Pity. Never mind.", "Yazık. Neyse, boş ver.")); next = 100f } }
        ask() }
    /** The words that can be said now: to an offer, to the agent, or giving up what one has begun. */
    private fun ask() { val o = offer; val h = house; val j = job; replies = when { o != null -> o.who to listOf(yes(), no()); h != null -> agent to listOf(take(), no()); talk != null && later.isEmpty() -> talk!!.who to talk!!.steps[talkAt].say.map { it() }; j != null -> j.who to listOf(drop()); else -> null } }

    // ---------------------------------------------------------------- as time goes by
    /** So many pieces of work were finished since this was last asked. */ var finished = 0
    private fun pay(j: Job, text: String) { finished++; money += j.pay; job = null; next = 60f + rnd.nextFloat() * 120f; note(j.who, text + "  +₺${j.pay}"); ask() }

    /** A tenth of a second or so on. [door] is the door of the house one is in, [bus] whether one drives a bus of a line. */
    fun step(g: StreetPlay, dt: Float, door: SDoor?, bus: Boolean) { val w = g.world ?: return
        owner(g, dt); job?.let { work(g, it, dt, door, bus) }; show(g); fishes = 0; snap = false; played = 0f; ring = false; danced = 0f
        if (later.isNotEmpty()) { var said = false; for (q in later) q.secs -= dt; later.filter { it.secs <= 0f }.forEach { note(it.who, it.text); said = true }; if (said) { later.removeAll { it.secs <= 0f }; ask() } }
        if (talk != null) { talkAge += dt; if (talkAge > 300f) { talk = null; nextTalk = 300f; ask() } }
        else if (!quiet && !w.rough && offer == null && house == null && later.isEmpty()) { nextTalk -= dt; if (nextTalk <= 0f) { val t = StreetTalks.pick(rnd, names[rnd.nextInt(names.size)], g.dark(), g.wet()); talk = t; talkAt = 0; talkAge = 0f; note(t.who, t.steps[0].ask()); ask() } }
        if (homes.isNotEmpty()) { rent += dt; if (rent > 600f) { rent = 0f; val sum = homes.sumOf { it.price } / 40; money += sum; note(agent, tr("Rent has come in: +₺$sum", "Kira yattı: +₺$sum")) } }
        if (offer != null) { offerAge += dt; if (offerAge > 260f) { val o = offer!!; offer = null; note(o.who, tr("I found somebody else, thanks.", "Başkasını buldum, sağ ol.")); next = 80f; ask() } }
        if (house != null) { houseAge += dt; if (houseAge > 400f) { house = null; note(agent, tr("It has been sold.", "O ev satıldı.")); ask() } }
        if (quiet || w.rough) return
        if (job == null && offer == null && house == null) { next -= dt; if (next <= 0f) { val j = make(g); if (j == null) next = 4f else { offer = j; offerAge = 0f; next = 90f; note(j.who, ask(g, j)); ask() } } }
        nextHouse -= dt; if (nextHouse <= 0f && house == null && offer == null && job == null) list(g) }

    private fun work(g: StreetPlay, j: Job, dt: Float, door: SDoor?, bus: Boolean) {
        val a = j.a; val b = j.b; val car = g.life.drive
        // the town was left behind
        if ((a ?: b)?.let { far(g, it) > 4000f } == true) { job = null; next = 60f; note(j.who, tr("You are far away now. I'll ask somebody else.", "Çok uzaklaştın. Başkasına sorarım.")); ask(); return }
        /** In the house whose door is at [p]. */ fun within(p: DoubleArray) = door != null && at(g, p).let { hypot(it[0] - door.x, it[1] - door.y) < 6f }
        val foot = car == null && g.life.ride == null && !g.flying
        when (j.kind) {
            Kind.PARCEL -> if (j.stage == 0) { if (within(a!!) || foot && !g.indoors && far(g, a) < 3f) { j.stage = 1; note(j.who, tr("They told me you have it. ${j.bName}, ${way(g, b!!)}.", "Paketi almışsın. ${j.bName}, ${way(g, b!!)}.")) } } else if (within(b!!) || foot && !g.indoors && far(g, b) < 3f) pay(j, tr("It's here, not a scratch on it!", "Geldi, tertemiz!"))
            Kind.SHOPPING -> if (j.stage == 0) { if (within(a!!)) { j.secs += dt; if (j.secs > 6f) { j.stage = 1; note(j.who, tr("The shop says you have it all. ${j.bName}, ${way(g, b!!)}.", "Dükkan hepsini aldığını söyledi. Adres ${j.bName}.")) } } } else if (within(b!!) || foot && !g.indoors && far(g, b) < 3f) pay(j, tr("You saved my day.", "Günümü kurtardın."))
            Kind.LIFT -> if (car != null && abs(car.v) < 1.5f) { if (j.stage == 0) { if (far(g, a!!) < 16f) { j.stage = 1; note(j.who, tr("I'm in, off we go! ${j.bName}, ${way(g, b!!)}.", "Bindim, gidelim! ${j.bName}, ${way(g, b!!)}.")) } } else if (far(g, b!!) < 16f) pay(j, tr("Here it is. Thanks for the ride!", "Burası. Bıraktığın için sağ ol!")) }
            Kind.FISH -> if (fishes > 0) { j.done += fishes; if (j.done >= j.n) pay(j, tr("Fresh from the sea. Wonderful!", "Taptaze. Ellerine sağlık!")) else note(j.who, tr("${j.n - j.done} more and we are fine.", "${j.n - j.done} tane daha yeter.")) }
            Kind.PHOTO -> if (snap) { val q = at(g, a!!); val dx = q[0] - g.x; val dy = q[1] - g.y; val off = abs(((Math.toDegrees(atan2(dx, dy).toDouble()).toFloat() - g.yaw) % 360f + 540f) % 360f - 180f)
                if (hypot(dx, dy) > 120f) note(j.who, tr("Too far away, go nearer.", "Çok uzaktan olmuş, yaklaş.")) else if (off > 40f) note(j.who, tr("That's not it, turn round a little.", "Orası değil, biraz dön.")) else pay(j, tr("Beautiful, just what I wanted.", "Çok güzel, tam istediğim gibi.")) }
            Kind.CAR -> if (j.stage == 0) { if (car != null && taken?.car === car && car.type == j.type) { j.stage = 1; taken?.ours = true; note(j.who, tr("Good. ${j.bName}, ${way(g, b!!)}. Get out there.", "Güzel. ${j.bName}, ${way(g, b!!)}. Orada in.")) } } else { val c = taken?.car; if (c != null && car == null && at(g, b!!).let { hypot(it[0] - c.x, it[1] - c.y) } < 22f) { taken = null; pay(j, tr("We never met.", "Birbirimizi hiç görmedik.")) } }
            Kind.SHIFT -> if (bus && g.routeNames.isNotEmpty()) { if (j.last < 0) j.last = g.routeAt; if (g.routeAt != j.last) { j.last = g.routeAt; j.done++; if (j.done >= j.n) pay(j, tr("Well driven, the shift is yours any time.", "İyi sürdün, istediğin zaman gel.")) } } else j.last = -1
            Kind.BUSK -> { j.secs += played; if (j.secs >= j.n) pay(j, tr("The whole street listened at the window!", "Bütün sokak camdan dinledi!")) }
            Kind.LAUNDRY -> when (j.stage) { 0 -> if (within(a!!) || foot && !g.indoors && far(g, a) < 3f) { j.stage = 1; note(j.who, tr("All in the bag. Now to ${j.bName}, ${way(g, b!!)}.", "Hepsi torbada. Şimdi ${j.bName}, ${way(g, b!!)}.")) }
                1 -> if (within(b!!)) { j.secs += dt; if (j.secs > j.n) { j.stage = 2; note(j.who, tr("Washed and dried! Bring it back: ${j.aName}, ${way(g, a!!)}.", "Yıkandı, kurudu! Geri getir: ${j.aName}, ${way(g, a!!)}.")) } }
                else -> if (within(a!!) || foot && !g.indoors && far(g, a) < 3f) pay(j, tr("It smells wonderful, thank you.", "Mis gibi kokuyor, sağ ol.")) }
            Kind.CAT, Kind.SOUP, Kind.BOOK -> if (j.stage == 0) { if (within(a!!)) { j.secs += dt; if (j.secs > 3f) { j.stage = 1; note(j.who, when (j.kind) { Kind.CAT -> tr("You have the drops! ${j.bName}, ${way(g, b!!)}.", "İlacı almışsın! ${j.bName}, ${way(g, b!!)}."); Kind.SOUP -> tr("Carry it carefully, it is hot. ${j.bName}, ${way(g, b!!)}.", "Dikkat, sıcak. ${j.bName}, ${way(g, b!!)}."); else -> tr("That's the one! ${j.bName}, ${way(g, b!!)}.", "Tam o kitap! ${j.bName}, ${way(g, b!!)}.") }) } } } else if (within(b!!) || foot && !g.indoors && far(g, b) < 3f) { val who = j.who
                when (j.kind) { Kind.CAT -> { val n = StreetTalks.pets[j.type]; pay(j, tr("She took it without scratching me. Thank you!", "Tırmalamadan içti. Çok sağ ol!")); later += Later(who, tr("$n ate a whole bowl this morning and is chasing her tail again.", "$n sabah koca bir kâse yedi, yine kuyruğunu kovalıyor."), 150f) }; Kind.SOUP -> { pay(j, tr("She says it is the best soup in town.", "Şehrin en güzel çorbasıymış, öyle dedi.")); later += Later(who, tr("Grandma is up again. She knitted you a scarf!", "Babaannem ayağa kalktı. Sana atkı örmüş!"), 170f) }; else -> { pay(j, tr("You saved me. Back to page one!", "Hayatımı kurtardın. Baştan başlıyorum!")); later += Later(who, tr("I passed! 85!", "Geçtim! 85 aldım!"), 160f) } } }
            Kind.STRAYS -> if (j.stage == 0) { if (within(a!!)) { j.secs += dt; if (j.secs > 3f) { j.stage = 1; note(j.who, tr("Good. Any corner by a house door will do, not two at the same one.", "Güzel. Ev kapılarının önü olur, ama her birine ayrı ayrı.")) } } } else if (foot && !g.indoors) g.world?.doors?.firstOrNull { it.kind == "home" && it !in j.met && hypot(it.x + it.nx - g.x, it.y + it.ny - g.y) < 2.2f && j.met.none { m -> m is SDoor && hypot(m.x - it.x, m.y - it.y) < 14f } }?.let { j.met += it; j.done++; if (j.done >= j.n) pay(j, tr("Three full bellies. They will know you from now on!", "Üç köşe de tamam. Artık seni tanırlar!")) }
            Kind.GRANT -> if (within(a!!) || foot && !g.indoors && far(g, a) < 3.5f) { if (money >= j.n) { val who = j.who; val sick = j.type == 1; finished++; money -= j.n; job = null; next = 90f; note(who, tr("Thank you. We put your name on the board.", "Teşekkür ederiz. Adınızı panomuza yazdık.") + "  -₺${j.n}"); later += Later(who, if (sick) tr("The new ward is open. The children painted a wall for you.", "Yeni servis açıldı. Çocuklar sizin için bir duvar boyadı.") else tr("The pupil you helped finished the term at the top of the class.", "Yardım ettiğiniz öğrenci dönemi birincilikle bitirdi."), 200f); ask() } else { val who = j.who; job = null; next = 60f; note(who, tr("Come back whenever you can.", "Ne zaman olursa, bekleriz.")); ask() } }
            Kind.PLAY -> if (within(a!!)) { if (g.y > 5f) j.secs += dt; if (j.secs >= j.n) { val who = j.who; pay(j, tr("Did you hear that applause? The turban has a new head.", "Alkışı duydun mu? Kavuk yeni sahibini buldu.")); later += Later(who, tr("The master asked who that was, laughing in the back row.", "Usta sordu: arka sırada öyle gülen kimdi?"), 120f) } }
            Kind.DANCE -> if (within(a!!)) { j.secs += danced; if (j.secs >= j.n) { val who = j.who; pay(j, tr("The whole floor is dancing! I lost, fair and square.", "Bütün pist dans ediyor! Kaybettim, hakkını helal et.")); later += Later(who, tr("Somebody filmed you. You are all over the town!", "Biri videonu çekmiş. Bütün şehir seni izliyor!"), 140f) } }
            Kind.PIZZA -> if (j.stage == 0) { if (within(a!!) || foot && !g.indoors && far(g, a) < 3f) { j.stage = 1; note(j.who, tr("Off you go! ${j.bName}, ${way(g, b!!)}.", "Haydi yola! ${j.bName}, ${way(g, b!!)}.")) } } else { j.secs += dt; if (within(b!!) || foot && !g.indoors && far(g, b) < 3f) { if (j.secs < j.n) { money += j.pay / 2; pay(j, tr("Still steaming! A tip of ₺${j.pay / 2} for you.", "Hâlâ dumanı üstünde! ₺${j.pay / 2} bahşiş.")) } else pay(j, tr("A little cold, but thanks.", "Biraz soğumuş ama sağ ol.")) } }
            Kind.MOVER -> if (car != null && abs(car.v) < 1.5f) { if (j.stage == 0) { if (far(g, a!!) < 16f) { j.stage = 1; note(j.who, tr("Loaded. ${j.bName}, ${way(g, b!!)}. Gently round the corners!", "Yüklendi. ${j.bName}, ${way(g, b!!)}. Virajlarda yavaş!")) } } else if (far(g, b!!) < 16f) pay(j, tr("Not a scratch on it!", "Tek çizik yok, eline sağlık!")) }
            Kind.FLYERS -> if (j.stage == 0) { if (within(a!!) || foot && !g.indoors && far(g, a) < 3f) { j.stage = 1; note(j.who, tr("Here they are, good luck.", "İşte ilanlar, kolay gelsin.")) } } else if (foot && !g.indoors) for (m in g.life.men) if (!m.wild && m !in j.met && hypot(m.x - g.x, m.y - g.y) < 1.5f) { j.met += m; j.done++; if (j.done >= j.n) { pay(j, tr("All gone already? Well done!", "Hepsi bitti mi? Harika!")); break } }
            Kind.WAITER -> if (within(a!!)) { if (j.stage == 0) { j.stage = 1; note(j.who, tr("The apron is yours. The guests are waiting.", "Önlük senin. Müşteriler bekliyor.")) }; j.secs += dt; val l = g.guests(); for (m in l) if (m !in j.met && hypot(m.x - g.x, m.y - g.y) < 1.5f) { j.met += m; j.done++ }; if (j.done >= j.n || l.isNotEmpty() && j.secs > 12f && l.all { it in j.met }) pay(j, tr("Everybody is happy. Come again tomorrow!", "Herkes memnun. Yarın yine gel!")) }
            Kind.CLERK -> if (within(a!!)) { if (j.stage == 0) { j.stage = 1; note(j.who, tr("Thank you! I won't be long.", "Sağ ol! Hemen dönerim.")) }; j.secs += dt; if (j.secs >= j.n) pay(j, tr("I'm back. Not a thing is missing!", "Döndüm. Her şey yerli yerinde!")) }
            Kind.TOUR -> if (j.stage == 0) { if (foot && !g.indoors && far(g, a!!) < 5f) { j.stage = 1; note(j.who, tr("Lead the way! ${j.bName}, ${way(g, b!!)}.", "Yol senin! ${j.bName}, ${way(g, b!!)}.")) } } else if (car != null) { j.stage = 0; note(j.who, tr("We wanted to walk. We are back at ${j.aName}.", "Biz yürümek istiyorduk. ${j.aName} önüne döndük.")) } else if (foot && far(g, b!!) < 30f) pay(j, tr("How beautiful! Thank you for the walk.", "Ne kadar güzel! Bu yürüyüş için sağ ol."))
            Kind.RING -> if (ring) pay(j, tr("My ring! I can't believe it.", "Yüzüğüm! İnanamıyorum.")) } }

    /** Whose car it was: now and then they notice, and want it back where it stood. */
    private fun owner(g: StreetPlay, dt: Float) { val t = taken ?: return; t.age += dt; val p = doubleArrayOf(t.lat, t.lon); val back = at(g, p).let { hypot(it[0] - t.car.x, it[1] - t.car.y) } < 25f; val out = g.life.drive !== t.car
        if (!t.missed) { if (t.age > 20f && (t.ours || Math.floorMod(StreetShapes.mix(t.car.type, (t.lat * 1e5).toInt()), 3) == fair)) { t.missed = true; t.age = 0f; note(police, tr("A ${carName(t.car.type)} was reported stolen, and it was you. Put it back where it stood within three minutes, or it is a ₺120 fine.", "Bir ${carName(t.car.type)} çalındı diye ihbar var, alan sensin. Üç dakikada aldığın yere bırak, yoksa ₺120 ceza.")) } else if (t.age > 40f && out) taken = null; return }
        if (out && back) { taken = null; note(police, tr("The owner has the car back. We leave it at that.", "Araç sahibinde. Bu seferlik kapandı.")) }
        else if (t.age > 180f) { val n = minOf(120, money); money -= n; if (job?.kind != Kind.CAR) taken = null else { t.age = -1e6f }; note(police, tr("A fine: -₺$n", "Ceza kesildi: -₺$n")) } }
}
