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
import kotlin.math.hypot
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
    var notes by mutableStateOf(readNotes()); private set
    var homes by mutableStateOf(readHomes()); private set
    var bag by mutableStateOf((sp.getString("sg_bag", "") ?: "").split(',').filter { it.isNotEmpty() }.toSet()); private set
    /** What is in the hand, one of [StreetTools]. */ var held by mutableStateOf(sp.getString("sg_held", "") ?: "")
    var unread by mutableIntStateOf(sp.getInt("sg_unread", 0)); private set
    /** Nobody writes. */ var quiet by mutableStateOf(sp.getBoolean("sg_quiet", false)); private set
    /** The words one can answer with now, by who asked. */ var replies by mutableStateOf<Pair<String, List<String>>?>(null); private set
    private val dug: MutableSet<String> = (sp.getString("sg_dug", "") ?: "").split(',').filter { it.isNotEmpty() }.toMutableSet()

    private enum class Kind { PARCEL, SHOPPING, LIFT, FISH, PHOTO, CAR, SHIFT, BUSK, RING }
    /** One thing to do: from [a] to [b] (places on the earth), [n] of something, what it pays. */
    private class Job(val kind: Kind, val who: String, val pay: Int, val a: DoubleArray?, val b: DoubleArray?, val aName: String, val bName: String, val n: Int, val type: Int = -1) { var stage = 0; var done = 0; var secs = 0f; var last = -1 }
    private var job: Job? = null; private var offer: Job? = null; private var offerAge = 0f
    private var house: SHome? = null; private var houseAge = 0f
    private var next = 25f; private var nextHouse = 160f; private var rent = 0f; private val rnd = Random(System.nanoTime())
    /** A car that was somebody's: where it stood, how long ago, whether it was missed. */
    private class Taken(val car: SCar, val lat: Double, val lon: Double) { var age = 0f; var missed = false; var ours = false }
    private var taken: Taken? = null; private val fair = rnd.nextInt(3)
    /** What the finger did since the last step. */ private var fishes = 0; private var snap = false; private var played = 0f; private var ring = false

    private fun save() = sp.edit().putInt("sg_money", money).putInt("sg_unread", unread).putString("sg_bag", bag.joinToString(",")).putString("sg_held", held).putBoolean("sg_quiet", quiet).putString("sg_dug", dug.toList().takeLast(200).joinToString(","))
        .putString("sg_notes", JSONArray().apply { for (n in notes) put(JSONObject().put("w", n.who).put("t", n.text).put("m", n.mine).put("a", n.at)) }.toString())
        .putString("sg_homes", JSONArray().apply { for (h in homes) put(JSONObject().put("a", h.lat).put("o", h.lon).put("n", h.name).put("p", h.price)) }.toString()).apply()
    private fun readNotes(): List<SNote> = runCatching { val a = JSONArray(sp.getString("sg_notes", "[]")); List(a.length()) { i -> a.getJSONObject(i).let { SNote(it.getString("w"), it.getString("t"), it.getBoolean("m"), it.getLong("a")) } } }.getOrDefault(emptyList())
    private fun readHomes(): List<SHome> = runCatching { val a = JSONArray(sp.getString("sg_homes", "[]")); List(a.length()) { i -> a.getJSONObject(i).let { SHome(it.getDouble("a"), it.getDouble("o"), it.getString("n"), it.getInt("p")) } } }.getOrDefault(emptyList())

    private fun note(who: String, text: String, mine: Boolean = false) { notes = (notes + SNote(who, text, mine, System.currentTimeMillis())).takeLast(90); if (!mine) unread++; save() }
    fun seen() { if (unread != 0) { unread = 0; save() } }
    fun hush() { quiet = !quiet; save() }
    fun hold(id: String) { held = if (held == id) "" else id; save() }
    fun buy(t: STool): Boolean { if (t.id in bag) { hold(t.id); return true }; if (money < t.price) return false; money -= t.price; bag = bag + t.id; held = t.id; save(); return true }
    /** What was bought in the shops, the newest first: its name and what it cost. */
    var things by mutableStateOf((sp.getString("sg_things", "") ?: "").split('\n').filter { '\t' in it }.map { it.substringBefore('\t') to it.substringAfter('\t') }); private set
    fun take(name: String, price: Int): Boolean { if (money < price) return false; money -= price; things = (listOf(name.replace('\t', ' ').replace('\n', ' ') to "₺%,d".format(price)) + things).take(120); sp.edit().putString("sg_things", things.joinToString("\n") { it.first + "\t" + it.second }).apply(); save(); return true }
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
    fun isDug(k: String) = k in dug
    fun dig(k: String, worth: Int) { dug += k; earn(worth) }

    private fun at(g: StreetPlay, p: DoubleArray) = floatArrayOf(((p[1] - g.lon0) * g.kx).toFloat(), ((p[0] - g.lat0) * g.ky).toFloat())
    private fun far(g: StreetPlay, p: DoubleArray): Float { val q = at(g, p); return hypot(q[0] - g.x, q[1] - g.y) }
    /** The place the next step is at, for the little map. */
    fun target(g: StreetPlay): FloatArray? = job?.let { j -> (if (j.stage == 0) j.a ?: j.b else j.b)?.let { at(g, it) } }

    // ---------------------------------------------------------------- the words
    private val names get() = tr("Alice,Tom,Nora,Sam,Grace,Leo,Ruth,Ben,Clara,Max", "Ayşe,Kemal,Zeynep,Murat,Elif,Hasan,Fatma,Can,Derya,Okan").split(',')
    private val agent get() = tr("Estate agent", "Emlakçı"); private val shady get() = tr("Unknown number", "Bilinmeyen numara"); private val police get() = tr("Police", "Polis"); private val depot get() = tr("Bus depot", "Otobüs garajı")
    private fun yes() = tr("On my way", "Hallederim"); private fun no() = tr("Can't now", "Şimdi olmaz"); private fun drop() = tr("Can't do it after all", "Vazgeçtim"); private fun take() = tr("I'll take it", "Alıyorum")
    private fun way(g: StreetPlay, p: DoubleArray): String { val q = at(g, p); val dx = q[0] - g.x; val dy = q[1] - g.y; val i = Math.floorMod(Math.round(atan2(dx, dy) / (PI.toFloat() / 4f)), 8)
        val c = tr("north,north-east,east,south-east,south,south-west,west,north-west", "kuzeyde,kuzeydoğuda,doğuda,güneydoğuda,güneyde,güneybatıda,batıda,kuzeybatıda").split(',')[i]; val m = (hypot(dx, dy) / 10).toInt() * 10; return tr("$m m to the $c", "$m m $c") }
    /** What a door is called: its own name, else its kind and the street it is in. */
    private fun call(w: SWorld, d: SDoor): String { val kind = StreetWorld.kindName(d.kind); if (d.name.isNotBlank()) return d.name; var bd = 30f; var n = ""; for (r in w.roads) if (r.name.isNotBlank()) { val q = StreetShapes.near(r.p, d.x, d.y); if (q < bd) { bd = q; n = r.name } }; return if (n.isEmpty()) kind else "$n, " + kind.lowercase() }
    private fun earth(g: StreetPlay, x: Float, y: Float) = doubleArrayOf(g.lat0 + y / g.ky, g.lon0 + x / g.kx)

    // ---------------------------------------------------------------- what is asked for
    private fun make(g: StreetPlay): Job? { val w = g.world ?: return null; val who = names[rnd.nextInt(names.size)]
        fun door(from: Float, to: Float, ok: (SDoor) -> Boolean) = w.doors.filter { ok(it) && hypot(it.x - g.x, it.y - g.y) in from..to }.randomOrNull(rnd)
        fun pt(d: SDoor) = earth(g, d.x + d.nx * 1.2f, d.y + d.ny * 1.2f)
        fun way(a: SDoor, b: SDoor) = hypot(a.x - b.x, a.y - b.y)
        return when (Kind.entries[rnd.nextInt(Kind.entries.size)]) {
            Kind.PARCEL -> { val a = door(15f, 140f) { it.kind == "shop" || it.kind == "office" } ?: return null; val b = door(30f, 220f) { it.kind == "home" && way(it, a) > 40f } ?: return null; Job(Kind.PARCEL, who, 25 + (way(a, b) * .25f).toInt(), pt(a), pt(b), call(w, a), call(w, b), 1) }
            Kind.SHOPPING -> { val a = door(10f, 180f) { it.kind == "market" || it.kind == "pharmacy" || it.kind == "cafe" } ?: return null; val b = door(30f, 220f) { it.kind == "home" && way(it, a) > 30f } ?: return null; Job(Kind.SHOPPING, who, 35 + (way(a, b) * .25f).toInt(), pt(a), pt(b), call(w, a), call(w, b), 1) }
            // only where a car can come close to both doors
            Kind.LIFT -> { fun road(d: SDoor) = w.roads.any { it.cars && StreetShapes.near(it.p, d.x, d.y) < 14f }
            val a = door(20f, 160f) { road(it) } ?: return null; val b = door(40f, 260f) { way(it, a) > 90f && road(it) } ?: return null; Job(Kind.LIFT, who, 40 + (way(a, b) * .35f).toInt(), pt(a), pt(b), call(w, a), call(w, b), 1) }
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
            Kind.RING -> tr("I lost my ring, about $a. You have a detector, haven't you? $p if you find it.", "Yüzüğümü düşürdüm, yaklaşık $a. Dedektörün var değil mi? Bulursan $p.") } }

    // ---------------------------------------------------------------- answers
    /** The player answers with [word]. From the game's own thread. */
    fun reply(g: StreetPlay, word: String) { val r = replies ?: return; if (word !in r.second) return; note(r.first, word, true); val o = offer; val h = house; val j = job
        when {
            word == yes() && o != null -> { job = o; offer = null; note(o.who, tr("Great, thank you!", "Harika, sağ ol!")) }
            word == no() && o != null -> { offer = null; note(o.who, tr("All right, another time.", "Peki, başka zaman.")); next = 90f + rnd.nextFloat() * 90f }
            word == take() && h != null -> if (money >= h.price) { money -= h.price; homes = homes + h; house = null; note(agent, tr("The keys are yours. ${h.name}. I'll send you the rent of its spare room now and then.", "Anahtarlar sizin: ${h.name}. Boş odanın kirasını ara ara yollarım.")) } else { house = null; note(agent, tr("That needs ₺${h.price}, you have ₺$money. Write me when you have it.", "₺${h.price} gerekiyor, sizde ₺$money var. Birikince yine yazarım.")) }
            word == no() && h != null -> { house = null; note(agent, tr("I'll look for another one.", "Başkasına bakarım.")) }
            word == drop() && j != null -> { job = null; note(j.who, tr("Pity. Never mind.", "Yazık. Neyse, boş ver.")); next = 100f } }
        ask() }
    /** The words that can be said now: to an offer, to the agent, or giving up what one has begun. */
    private fun ask() { val o = offer; val h = house; val j = job; replies = when { o != null -> o.who to listOf(yes(), no()); h != null -> agent to listOf(take(), no()); j != null -> j.who to listOf(drop()); else -> null } }

    // ---------------------------------------------------------------- as time goes by
    private fun pay(j: Job, text: String) { money += j.pay; job = null; next = 60f + rnd.nextFloat() * 120f; note(j.who, text + "  +₺${j.pay}"); ask() }

    /** A tenth of a second or so on. [door] is the door of the house one is in, [bus] whether one drives a bus of a line. */
    fun step(g: StreetPlay, dt: Float, door: SDoor?, bus: Boolean) { val w = g.world ?: return
        owner(g, dt); job?.let { work(g, it, dt, door, bus) }; fishes = 0; snap = false; played = 0f; ring = false
        if (homes.isNotEmpty()) { rent += dt; if (rent > 600f) { rent = 0f; val sum = homes.sumOf { it.price } / 40; money += sum; note(agent, tr("Rent has come in: +₺$sum", "Kira yattı: +₺$sum")) } }
        if (offer != null) { offerAge += dt; if (offerAge > 260f) { val o = offer!!; offer = null; note(o.who, tr("I found somebody else, thanks.", "Başkasını buldum, sağ ol.")); next = 80f; ask() } }
        if (house != null) { houseAge += dt; if (houseAge > 400f) { house = null; note(agent, tr("It has been sold.", "O ev satıldı.")); ask() } }
        if (quiet || w.rough) return
        if (job == null && offer == null && house == null) { next -= dt; if (next <= 0f) { val j = make(g); if (j == null) next = 4f else { offer = j; offerAge = 0f; next = 90f; note(j.who, ask(g, j)); ask() } } }
        nextHouse -= dt; if (nextHouse <= 0f && house == null && offer == null && job == null) { nextHouse = 420f; val d = w.doors.filter { it.kind == "home" && hypot(it.x - g.x, it.y - g.y) < 160f }.randomOrNull(rnd) ?: return; val p = earth(g, d.x + d.nx * 1.2f, d.y + d.ny * 1.2f); if (homes.any { abs(it.lat - p[0]) < 2e-4 && abs(it.lon - p[1]) < 2e-4 }) return
            val h = SHome(p[0], p[1], call(w, d), 900 + d.seed.let { Math.floorMod(it, 32) } * 100); house = h; houseAge = 0f; note(agent, tr("A house has come up: ${h.name}, ${way(g, p)}. ₺${h.price}.", "Bir ev çıktı: ${h.name}, ${way(g, p)}. ₺${h.price}.")); ask() } }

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
            Kind.RING -> if (ring) pay(j, tr("My ring! I can't believe it.", "Yüzüğüm! İnanamıyorum.")) } }

    /** Whose car it was: now and then they notice, and want it back where it stood. */
    private fun owner(g: StreetPlay, dt: Float) { val t = taken ?: return; t.age += dt; val p = doubleArrayOf(t.lat, t.lon); val back = at(g, p).let { hypot(it[0] - t.car.x, it[1] - t.car.y) } < 25f; val out = g.life.drive !== t.car
        if (!t.missed) { if (t.age > 20f && (t.ours || Math.floorMod(StreetShapes.mix(t.car.type, (t.lat * 1e5).toInt()), 3) == fair)) { t.missed = true; t.age = 0f; note(police, tr("A ${carName(t.car.type)} was reported stolen, and it was you. Put it back where it stood within three minutes, or it is a ₺120 fine.", "Bir ${carName(t.car.type)} çalındı diye ihbar var, alan sensin. Üç dakikada aldığın yere bırak, yoksa ₺120 ceza.")) } else if (t.age > 40f && out) taken = null; return }
        if (out && back) { taken = null; note(police, tr("The owner has the car back. We leave it at that.", "Araç sahibinde. Bu seferlik kapandı.")) }
        else if (t.age > 180f) { val n = minOf(120, money); money -= n; if (job?.kind != Kind.CAR) taken = null else { t.age = -1e6f }; note(police, tr("A fine: -₺$n", "Ceza kesildi: -₺$n")) } }
}
