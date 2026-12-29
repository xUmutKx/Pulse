package com.umutk.pulse.extras.maps

import kotlin.math.cos
import kotlin.math.sin

/** Places drawn by hand over the map: Değirmenaltı by Tekirdağ, the students' quarter between the boulevard, the campus and the shore. */
internal object StreetPlace {
    /** What the town lets this do with its ground. */
    interface Site { fun room(x: Float, y: Float, r: Float): Boolean; fun claim(x: Float, y: Float, r: Float); fun near(x: Float, y: Float): Boolean; fun free(x: Float, y: Float): Boolean; fun props(x: Float, y: Float): StreetProps; fun high(x: Float, y: Float): StreetProps; fun plant(x: Float, y: Float, v: Int, size: Float, s: Int); fun patch(x: Float, y: Float, r: Float, c: Int, k: Float, grows: Int, s: Int)
        fun board(x: Float, y: Float, nx: Float, ny: Float, half: Float, z: Float, text: String, bg: Int, fg: Int); fun road(x: Float, y: Float): FloatArray? }
    private fun lat(y: Float, lat0: Double) = lat0 + y / 110540.0
    private fun lon(x: Float, lat0: Double, lon0: Double) = lon0 + x / (111320.0 * cos(Math.toRadians(lat0)))
    /** The great buildings between Değirmenaltı and the faculty of medicine: latitude, longitude, floors, what it is, its name. The floors of the first four are the map's own. */
    private class Known(val a: Double, val o: Double, val floors: Int, val sort: String, val name: String = "")
    private val GREAT = listOf(
        Known(40.99759, 27.58698, 8, "hospital", "NKÜ Hastanesi"), Known(40.99371, 27.58844, 11, "university", "Rektörlük"), Known(40.99562, 27.58708, 4, "university", "Tıp Fakültesi"), Known(40.99279, 27.58680, 2, "university", "NKÜ Sosyal Yaşam Merkezi"),
        Known(40.99388, 27.58383, 3, "university", "Hukuk Fakültesi"), Known(40.99360, 27.58292, 4, "university", "İktisadi ve İdari Bilimler Fakültesi"), Known(40.99116, 27.58312, 3, "university", "Ziraat Fakültesi"), Known(40.99155, 27.58182, 3, "university", "Ziraat Fakültesi"), Known(40.99124, 27.58194, 3, "university", "Ziraat Fakültesi"),
        Known(40.99260, 27.57974, 3, "university", "İlahiyat Fakültesi"), Known(40.99330, 27.57938, 3, "university", "Sosyal Bilimler MYO"), Known(40.99314, 27.57819, 3, "university", "Teknik Bilimler MYO"), Known(40.99465, 27.58165, 2, "university", "Spor Kompleksi ve Yüzme Havuzu"), Known(40.99658, 27.58747, 2, "hospital", "Kemoterapi Merkezi"), Known(40.99271, 27.58148, 4, "hotel", "NKÜ Uygulama Oteli"),
        Known(40.98860, 27.57661, 3, "mall", "YSK Center"),
        // the students' halls along the road to the hospital
        Known(40.99594, 27.58470, 7, "dormitory", "Tekirdağ KYK Yurdu 1. Blok"), Known(40.99641, 27.58494, 7, "dormitory", "Tekirdağ KYK Yurdu 2. Blok"), Known(40.99684, 27.58435, 7, "dormitory", "Tekirdağ KYK Yurdu 3. Blok"), Known(40.99713, 27.58473, 7, "dormitory", "Tekirdağ KYK Yurdu 4. Blok"))
    /** What to put over the map's own words on the house with this outline, or null. */
    fun known(p: FloatArray, lat0: Double, lon0: Double): Map<String, String>? { if (lat0 !in 40.9..41.1 || lon0 !in 27.4..27.7 || p.size < 6) return null; var x0 = 1e9f; var x1 = -1e9f; var y0 = 1e9f; var y1 = -1e9f; for (i in 0 until p.size / 2) { x0 = minOf(x0, p[i * 2]); x1 = maxOf(x1, p[i * 2]); y0 = minOf(y0, p[i * 2 + 1]); y1 = maxOf(y1, p[i * 2 + 1]) }
        if ((x1 - x0) * (y1 - y0) < 420f) return null; val kx = 111320.0 * cos(Math.toRadians(lat0)); val k = GREAT.firstOrNull { val x = ((it.o - lon0) * kx).toFloat(); val y = ((it.a - lat0) * 110540).toFloat(); x in x0..x1 && y in y0..y1 && kotlin.math.hypot((x0 + x1) / 2 - x, (y0 + y1) / 2 - y) < 30f } ?: return null
        return mapOf("building" to k.sort, "building:levels" to "${k.floors}", "name" to k.name) + (if (k.sort == "university") mapOf("amenity" to "university") else if (k.sort == "hospital") mapOf("amenity" to "hospital") else if (k.sort == "mall") mapOf("building" to "retail", "shop" to "mall") else if (k.sort == "hotel") mapOf("tourism" to "hotel") else emptyMap()) }
    /** Whether a house stands in the quarter, where blocks of four to six floors are the rule. */
    fun student(x: Float, y: Float, lat0: Double, lon0: Double): Boolean { val a = lat(y, lat0); val o = lon(x, lat0, lon0); return a in 40.9842..40.9896 && o in 27.5735..27.5835 }
    /** What the map has not got yet: what it is, as the map's own words, and its corners as latitude and longitude. The bazaar on Yılmaz Büyükerşen street stands on the campus side of it; the Sadık Ahmet halls stand on Beyler street
     * in Köseilyas, two tall houses bent to an L behind the dining hall, drawn from the air. */
    private class New(val tags: String, vararg val p: Double)
    private val MISSING = listOf(New("building=yes;building:levels=2;building:colour=#EADFC6;roof:shape=flat;name=Değirmenaltı Çarşısı", 40.9898086, 27.5773833, 40.9895191, 27.5773833, 40.9895191, 27.5776213, 40.9898086, 27.5776213),
        New("building=dormitory;building:levels=8;building:colour=#EFE6D6;roof:shape=flat;name=Dr. Sadık Ahmet Yurdu A Blok", 41.016776, 27.587380, 41.016760, 27.587609, 41.016199, 27.587501, 41.016147, 27.587863, 41.015977, 27.587836, 41.016053, 27.587228),
        New("building=dormitory;building:levels=8;building:colour=#EFE6D6;roof:shape=flat;name=Dr. Sadık Ahmet Yurdu B Blok", 41.016540, 27.586736, 41.016524, 27.586960, 41.015964, 27.586859, 41.015913, 27.587219, 41.015743, 27.587192, 41.015818, 27.586584),
        New("building=civic;building:levels=3;building:colour=#EFE6D6;roof:shape=flat;amenity=restaurant;name=Sadık Ahmet Yurdu Yemekhanesi", 41.017041, 27.588167, 41.017024, 27.588429, 41.016582, 27.588365, 41.016575, 27.588404, 41.016183, 27.588333, 41.016255, 27.587940, 41.016598, 27.588007, 41.016590, 27.588083),
        New("building=yes;building:levels=2;roof:shape=flat;building:colour=#E4DCCB;amenity=cafe;name=Yurt Kantini", 41.016576, 27.588587, 41.016567, 27.588703, 41.016354, 27.588667, 41.016367, 27.588551),
        New("building=yes;building:levels=1;roof:shape=flat;building:colour=#E4DCCB;name=Yurt Danışma", 41.017229, 27.588506, 41.017256, 27.588632, 41.017108, 27.588730, 41.017061, 27.588623),
        New("building=yes;building:levels=2;roof:shape=flat;building:colour=#E4DCCB;leisure=sports_centre;name=Yurt Spor Salonu", 41.016482, 27.586307, 41.016452, 27.586527, 41.016115, 27.586473, 41.016153, 27.586241),
        New("leisure=pitch;sport=basketball", 41.016929, 27.588596, 41.016912, 27.588775, 41.016676, 27.588726, 41.016692, 27.588564),
        New("leisure=pitch;sport=soccer", 41.016915, 27.588860, 41.016892, 27.589028, 41.016625, 27.588984, 41.016643, 27.588812),
        New("amenity=parking", 41.016983, 27.587911, 41.016983, 27.588041, 41.016524, 27.587893, 41.016537, 27.587782),
        New("barrier=wall", 41.017378, 27.588739, 41.017171, 27.588104, 41.016868, 27.587246, 41.016612, 27.586584, 41.016425, 27.586105, 41.016072, 27.586164, 41.015681, 27.586226, 41.015535, 27.586378, 41.015681, 27.586852, 41.015975, 27.587854, 41.016223, 27.588551, 41.016544, 27.589356, 41.017232, 27.588864),
        New("landuse=residential", 41.017378, 27.588739, 41.017171, 27.588104, 41.016868, 27.587246, 41.016612, 27.586584, 41.016425, 27.586105, 41.016072, 27.586164, 41.015681, 27.586226, 41.015535, 27.586378, 41.015681, 27.586852, 41.015975, 27.587854, 41.016223, 27.588551, 41.016544, 27.589356, 41.017232, 27.588864),
        New("landuse=grass", 41.017378, 27.588739, 41.017171, 27.588104, 41.016868, 27.587246, 41.016612, 27.586584, 41.016425, 27.586105, 41.016072, 27.586164, 41.015681, 27.586226, 41.015535, 27.586378, 41.015681, 27.586852, 41.015975, 27.587854, 41.016223, 27.588551, 41.016544, 27.589356, 41.017232, 27.588864),
        New("highway=service;surface=asphalt;name=", 41.017320, 27.588927, 41.017306, 27.588784, 41.017205, 27.588444, 41.016983, 27.587800, 41.016719, 27.587085, 41.016544, 27.586602, 41.016342, 27.586563, 41.016072, 27.586495, 41.015856, 27.586462, 41.015755, 27.586530, 41.015667, 27.587085, 41.015944, 27.587800, 41.016173, 27.588390, 41.016342, 27.588471, 41.016666, 27.588515, 41.016949, 27.588569, 41.017205, 27.588444),
        New("highway=service;surface=asphalt;name=", 41.016719, 27.587085, 41.016342, 27.586995, 41.016133, 27.586969, 41.015964, 27.587138, 41.015910, 27.587281),
        New("highway=service;surface=asphalt;name=", 41.016983, 27.587800, 41.016666, 27.587729, 41.016396, 27.587612, 41.016301, 27.587711, 41.016207, 27.587889, 41.016072, 27.587961),
        New("highway=footway;surface=paving_stones", 41.016666, 27.587800, 41.016666, 27.587943, 41.016666, 27.588050),
        New("leisure=garden", 41.016679, 27.587121, 41.016719, 27.587246, 41.016207, 27.587138, 41.016207, 27.587022),
        New("leisure=garden", 41.015667, 27.586262, 41.015755, 27.586459, 41.015694, 27.586781, 41.015535, 27.586396))
    /** Whether a building site of the map's is long finished: one of the houses above stands in it. */
    fun built(p: FloatArray, lat0: Double, lon0: Double): Boolean { if (lat0 !in 40.95..41.05 || lon0 !in 27.54..27.62) return false; val kx = 111320.0 * cos(Math.toRadians(lat0)); var x0 = 1e9f; var x1 = -1e9f; var y0 = 1e9f; var y1 = -1e9f; for (i in 0 until p.size / 2) { x0 = minOf(x0, p[i * 2]); x1 = maxOf(x1, p[i * 2]); y0 = minOf(y0, p[i * 2 + 1]); y1 = maxOf(y1, p[i * 2 + 1]) }
        return MISSING.any { "building=" in it.tags && ((it.p[1] - lon0) * kx).toFloat() in x0..x1 && ((it.p[0] - lat0) * 110540).toFloat() in y0..y1 } }
    fun missing(lat0: Double, lon0: Double, f: (Map<String, String>, FloatArray, Long) -> Unit) { if (lat0 !in 40.95..41.05 || lon0 !in 27.54..27.62) return; val kx = 111320.0 * cos(Math.toRadians(lat0)); for ((i, h) in MISSING.withIndex()) { val n = h.p.size / 2; val t = h.tags.split(';').associate { it.substringBefore('=') to it.substringAfter('=') }.filterValues { it.isNotEmpty() }
        val line = "highway" in t || "barrier" in t; f(t, FloatArray(if (line) n * 2 else n * 2 + 2) { j -> val q = j / 2 % n; if (j % 2 == 0) ((h.p[q * 2 + 1] - lon0) * kx).toFloat() else ((h.p[q * 2] - lat0) * 110540).toFloat() }, 770000001L + i) } }
    /** What is sold under the bazaar, and on which signs. */
    private val EATS = listOf("restaurant" to "Közde Kebap", "restaurant" to "Köşe Burger", "restaurant" to "Usta Dönerci", "cafe" to "Çıtır Waffle", "market" to "Büfe 59")
    /** Whether this house is the bazaar. */
    fun eats(name: String) = name == "Değirmenaltı Çarşısı"
    fun eat(i: Int) = EATS[i % EATS.size]
    /** The streets with shops on every ground floor, as lines of latitude and longitude. */
    private val STREETS = arrayOf(doubleArrayOf(40.98972, 27.57725, 40.9885, 27.57783, 40.98571, 27.57972, 40.98468, 27.58004), doubleArrayOf(40.98526, 27.57585, 40.98635, 27.57536, 40.98853, 27.57469, 40.98885, 27.5776), doubleArrayOf(40.98571, 27.57972, 40.98623, 27.58100), doubleArrayOf(40.98517, 27.57800, 40.98529, 27.57996), doubleArrayOf(40.98933, 27.57709, 40.98880, 27.58050), doubleArrayOf(40.98798, 27.57331, 40.98998, 27.575))
    private fun off(i: Int, x: Float, y: Float, lat0: Double, lon0: Double): Float { val kx = 111320.0 * cos(Math.toRadians(lat0)); val p = STREETS[i]; var d = 1e9f; for (j in 0 until p.size / 2 - 1) d = minOf(d, StreetShapes.dist(x, y, ((p[j * 2 + 1] - lon0) * kx).toFloat(), ((p[j * 2] - lat0) * 110540).toFloat(), ((p[j * 2 + 3] - lon0) * kx).toFloat(), ((p[j * 2 + 2] - lat0) * 110540).toFloat())); return d }
    fun busy(x: Float, y: Float, lat0: Double, lon0: Double) = student(x, y, lat0, lon0) && STREETS.indices.any { off(it, x, y, lat0, lon0) < 26f }
    /** Where the plane trees stand along the street. */
    fun planes(x: Float, y: Float, lat0: Double, lon0: Double) = student(x, y, lat0, lon0) && (off(0, x, y, lat0, lon0) < 12f || off(5, x, y, lat0, lon0) < 16f)
    /** A shop of the sort one finds under the flats there. */
    fun shop(s: Int): Pair<String, String> = arrayOf("cafe" to "Çay Evi", "cafe" to "Öğrenci Kafe", "restaurant" to "Ev Yemekleri", "shop" to "Kırtasiye & Fotokopi", "restaurant" to "Tost & Ayran", "market" to "Bakkal", "cafe" to "Oyun Kafe", "shop" to "Berber", "restaurant" to "Tekirdağ Köftesi", "cafe" to "Börek & Poğaça", "shop" to "Kuaför", "market" to "Manav", "restaurant" to "Çiğ Köfte", "shop" to "Emlak", "cafe" to "Dondurma", "shop" to "Telefon Tamiri", "restaurant" to "Pide & Lahmacun", "cafe" to "Nargile & Kahve", "shop" to "Kuru Temizleme", "shop" to "Çiçekçi", "pharmacy" to "Eczane", "restaurant" to "Dürüm & Döner")[s % 22]

    /** The inside of a great city, where no field lies between the houses whatever the map leaves out. */
    fun city(a: Double, o: Double) = a in 40.965..41.115 && o in 28.86..29.115 || a in 38.395..38.475 && o in 27.10..27.20 || a in 39.89..39.96 && o in 32.80..32.89
    /** How wide a street for walkers is where the map says nothing. */
    fun broad(name: String) = if (name.lowercase(java.util.Locale("tr")) == "istiklal caddesi" || name.lowercase(java.util.Locale.ROOT).contains("stiklal caddesi")) 12f else 6f
    /** The tracks of the trams round a place, set by whoever knows the lines. */
    @Volatile var tracks: ((Float, Float) -> List<FloatArray>)? = null
    /** Squares paved from house to house: a middle line, how broad, colour. */
    private val SQUARES = arrayOf(doubleArrayOf(41.03632, 28.98575, 41.03765, 28.98625, 78.0), doubleArrayOf(41.03640, 28.98445, 41.03700, 28.98560, 58.0), doubleArrayOf(41.02545, 28.97400, 41.02580, 28.97442, 26.0), doubleArrayOf(41.02853, 28.97385, 41.02835, 28.97415, 17.0))
    fun ground(lat0: Double, lon0: Double, cx: Float, cy: Float, put: (FloatArray, Float, Int, Float) -> Unit) { val kx = 111320.0 * cos(Math.toRadians(lat0)); for (q in SQUARES) { val p = floatArrayOf(((q[1] - lon0) * kx).toFloat(), ((q[0] - lat0) * 110540).toFloat(), ((q[3] - lon0) * kx).toFloat(), ((q[2] - lat0) * 110540).toFloat()); if (StreetShapes.dist(cx, cy, p[0], p[1], p[2], p[3]) < 330f) put(p, q[4].toFloat(), 0xB9B2A6, K.SLAB) }; tracks?.invoke(cx, cy)?.forEach { put(it, 4.4f, 0, 0f) } }

    fun dress(lat0: Double, lon0: Double, cx: Float, cy: Float, o: Site) { if (lat(cy, lat0) !in 40.97..41.005 || lon(cx, lat0, lon0) !in 27.56..27.60) return
        val kx = 111320.0 * cos(Math.toRadians(lat0)); fun x(b: Double) = ((b - lon0) * kx).toFloat()
        fun y(a: Double) = ((a - lat0) * 110540).toFloat()
        // the way into the campus: a gate with the university's name, flags beside it
        run { val gx = x(27.57868); val gy = y(40.99072); val q = o.road(gx, gy); if (q != null && q[6] < 60f && o.near(gx, gy)) { val w = q[5] + 7.5f; if (o.free(q[0] - q[3] * w / 2, q[1] + q[2] * w / 2) && o.free(q[0] + q[3] * w / 2, q[1] - q[2] * w / 2)) { o.high(q[0], q[1]).gate(q[0], q[1], q[2], q[3], w, 0x7A1E2A); for (e in floatArrayOf(-1f, 1f)) o.board(q[0] + q[2] * e * .53f, q[1] + q[3] * e * .53f, q[2] * e, q[3] * e, w * .42f, 6.15f, "NAMIK KEMAL ÜNİVERSİTESİ", 0x7A1E2A, 0xFFFFFF)
                    for (i in 1..3) for (e in floatArrayOf(-1f, 1f)) { val fx = q[0] + q[2] * (5f + i * 3.4f) - q[3] * e * (w / 2 + 2f); val fy = q[1] + q[3] * (5f + i * 3.4f) + q[2] * e * (w / 2 + 2f); if (o.free(fx, fy)) o.high(fx, fy).flag(fx, fy, 8.5f) } } } }
        // the ways in to the hospital and to the faculty of medicine: a board over the road, the flag beside it
        if (StreetPack.all.none { it.id == "nku" }) for ((a, b, n) in listOf(Triple(40.99867, 27.58631, "NKÜ HASTANESİ"), Triple(40.99769, 27.58790, "ACİL"), Triple(40.99557, 27.58640, "TIP FAKÜLTESİ"))) { val gx = x(b); val gy = y(a); val q = o.road(gx, gy) ?: continue; if (q[6] > 45f || !o.near(q[0], q[1])) continue; val w = q[5] + 5f; val s = q[4]; val px = q[0] - q[3] * s * (w / 2 + 1.2f); val py = q[1] + q[2] * s * (w / 2 + 1.2f); if (!o.free(px, py) || !o.room(px, py, 1f)) continue
            val c = if (n == "ACİL") 0xC4161C else 0x7A1E2A; val m = o.high(px, py).m; for (e in floatArrayOf(-1.5f, 1.5f)) m.post(px + q[2] * e, py + q[3] * e, .07f, 0f, 3.4f, 0x8D949A, K.PANEL, 8); m.block(px, py, q[2], q[3], 3.6f, .16f, 2.1f, 3.4f, c, K.PANEL); for (e in floatArrayOf(-1f, 1f)) o.board(px - q[3] * e * .1f, py + q[2] * e * .1f, -q[3] * e, q[2] * e, 1.6f, 2.75f, n, c, 0xFFFFFF); o.claim(px, py, 1.6f); val fx = px + q[2] * 3.4f; val fy = py + q[3] * 3.4f; if (o.free(fx, fy)) o.high(fx, fy).flag(fx, fy, 8.5f) }
        // minibuses stop every couple of hundred metres along the main street and the boulevard
        for ((a, b) in listOf(40.98905 to 27.57755, 40.98760 to 27.57848, 40.98640 to 27.57925, 40.98540 to 27.57985, 40.98720 to 27.57510, 40.98870 to 27.57620, 40.98925 to 27.57790, 40.98875 to 27.58210)) { val q = o.road(x(b), y(a)) ?: continue; if (q[6] > 30f) continue; val s = q[4]; val px = q[0] - q[3] * s * (q[5] / 2 + .7f); val py = q[1] + q[2] * s * (q[5] / 2 + .7f); if (o.near(px, py) && o.free(px, py)) { o.props(px, py).dolmus(px, py, q[2], q[3]); val bx = px - q[3] * s * 1.1f + q[2] * 1.8f; val by = py + q[2] * s * 1.1f + q[3] * 1.8f; if (o.free(bx, by)) o.props(bx, by).bench(bx, by, q[2] * s, q[3] * s) } }
        // the couriers of the kebab houses wait before the bazaar
        run { val gx = x(27.5773583); val gy = y(40.9896638); if (o.near(gx, gy)) for (i in 0..5) { val px = gx; val py = gy + (if (i < 3) -11f else 9f) + i % 3 * 1.6f; if (!o.free(px, py)) continue; val q = o.props(px, py); StreetKerb(q.m, q.w, px, py, -1f, 0f, 0f, 1f, ArrayList()).courier(intArrayOf(0xB8302A, 0x24262A, 0xE0B02A)[i % 3]); o.claim(px, py, .7f) } }
        // the shore: tea gardens under plane trees, boats pulled up, seats that look at the sea
        for ((i, p) in listOf(40.98345 to 27.57330, 40.98400 to 27.57440, 40.98440 to 27.57560, 40.98455 to 27.57700, 40.98420 to 27.57860, 40.98395 to 27.58010).withIndex()) { val gx = x(p.second); val gy = y(p.first); if (!o.near(gx, gy)) continue; val s = StreetShapes.mix(i * 31, 77)
            if (i % 2 == 0) { if (o.room(gx, gy, 3f)) o.patch(gx, gy, 9f, 0xB9AE98, K.COBBLE, G.NONE, s); for (a in -2..2) for (b in -2..2) { val tx = gx + a * 3.6f; val ty = gy + b * 3.6f; val h = StreetShapes.mix(s + a * 5, b); if (!o.room(tx, ty, 1.5f)) continue; if ((a + b) % 3 == 0) o.plant(tx, ty, StreetTrees.PLANE, .8f, h) else o.props(tx, ty).tea(tx, ty, h, h % 2 == 0); o.claim(tx, ty, 1.5f) } }
            else for (a in -3..3) { val tx = gx + a * 5f; val ty = gy + (s shr (a + 3) and 3); if (o.room(tx, ty, 1.8f)) { val d = a * .3f + 1.2f; o.props(tx, ty).boat(tx, ty, cos(d), sin(d), s + a + 3); o.claim(tx, ty, 2f) } } }
        // the poet's statue on the campus stands where the map has it; round it a small square
        run { val gx = x(27.58232); val gy = y(40.99255); if (o.near(gx, gy)) for (i in 0 until 8) { val a = i * .785f; val px = gx + cos(a) * 6f; val py = gy + sin(a) * 6f; if (o.room(px, py, 1f)) { if (i % 2 == 0) o.props(px, py).bench(px, py, -sin(a), cos(a)) else o.props(px, py).planter(px, py, -sin(a), cos(a), i); o.claim(px, py, 1f) } } }
        // tables of the cafés spread over the pavement in the street of the students
        for ((i, p) in listOf(40.98585 to 27.57958, 40.98600 to 27.57990, 40.98560 to 27.57935, 40.98540 to 27.57970).withIndex()) { val gx = x(p.second); val gy = y(p.first); for (a in -2..2) for (b in -2..2) { val tx = gx + a * 2.9f; val ty = gy + b * 2.9f; if (o.room(tx, ty, 1.1f)) { o.props(tx, ty).tea(tx, ty, StreetShapes.mix(i * 9 + a, b), true); o.claim(tx, ty, 1.3f) } } } }
}
