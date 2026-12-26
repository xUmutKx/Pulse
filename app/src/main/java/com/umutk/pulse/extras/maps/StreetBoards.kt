package com.umutk.pulse.extras.maps

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface

/** The boards over the shops: each made in one of the hundred ways of the table below, with the sign of its trade. The signs are Fluent System Icons (MIT, Microsoft). */
internal object StreetBoards {
    private const val BOLD = Typeface.BOLD
    /** How many boards a room may have of its own: their picture is half as high as the street's. */
    const val WITHIN = 64
    /** A board within a room, [half] of its width to either side. */
    fun hang(m: SMesh, x: Float, y: Float, nx: Float, ny: Float, half: Float, z: Float, h: Float, id: Int, part: Float) { val rx = -ny * half; val ry = nx * half; val u = (id % 4) / 4f + (1 - part) / 8; val v = (id / 4) / 16f; m.wall(x - rx, y - ry, x + rx, y + ry, z, z + h, 0xFFFFFF, K.SIGN, u + .001f, u + .25f * part - .001f, v + .0606f, v + .002f) }

    /** The sign of a trade, by what the map says of the place; blank when it says nothing. */
    fun iconOf(t: Map<String, String>): String {
        val a = t["amenity"] ?: ""
        val s = t["shop"] ?: ""
        val c = t["cuisine"] ?: ""
        return when {
            s == "clothes" || s == "boutique" || s == "fashion" || s == "tailor" -> "hanger"
            s == "shoes" || s == "bag" || s == "leather" -> "bag"
            s == "electronics" || s == "computer" || s == "appliance" -> "laptop"
            s == "mobile_phone" || s == "telecommunication" -> "phone"
            s == "books" || s == "stationery" || s == "newsagent" || a == "library" -> "book"
            s == "toys" -> "teddy"
            s == "jewelry" || s == "watches" -> "diamond"
            s == "cosmetics" || s == "perfumery" || s == "beauty" -> "sparkle"
            s == "hairdresser" -> "cut"
            s == "sports" -> "ball"
            s == "furniture" || s == "interior_decoration" || s == "carpet" || s == "bed" -> "couch"
            s == "houseware" || s == "lighting" -> "light"
            s == "hardware" || s == "doityourself" || s == "car_repair" || s == "tyres" -> "wrench"
            s == "florist" || s == "garden_centre" -> "leaf"
            s == "optician" -> "glasses"
            s == "gift" || s == "antiques" || s == "souvenir" -> "gift"
            s == "music" || s == "musical_instrument" -> "music"
            s == "video_games" || t["leisure"] == "adult_gaming_centre" || a == "internet_cafe" -> "game"
            s == "photo" -> "camera"
            s == "pet" || a == "veterinary" -> "paw"
            s == "travel_agency" -> "plane"
            s == "copyshop" -> "print"
            s == "bicycle" -> "bike"
            s == "car" || s == "car_parts" || a == "car_rental" || a == "taxi" -> "car"
            s == "dry_cleaning" || s == "laundry" -> "drop"
            s == "estate_agent" || t["office"] == "estate_agent" -> "home"
            s == "greengrocer" -> "apple"
            s == "bakery" -> "bread"
            s == "pastry" || s == "confectionery" || s == "chocolate" || a == "ice_cream" -> "cake"
            s == "alcohol" || a == "bar" || a == "pub" || a == "nightclub" -> "wine"
            s == "supermarket" || s == "convenience" || s == "grocery" -> "cart"
            a == "bank" || a == "atm" || a == "bureau_de_change" -> "bank"
            a == "post_office" -> "mail"
            a == "dentist" -> "tooth"
            a == "cinema" || a == "theatre" -> "film"
            a == "fuel" -> "fuel"
            t["leisure"] == "fitness_centre" -> "gym"
            "pizza" in c -> "pizza"
            "chinese" in c || "asian" in c || "sushi" in c || "japanese" in c -> "bowl"
            else -> ""
        }
    }

    /** The sign by the kind of place and by the words in its name. */
    fun iconOf(name: String, kind: String): String {
        val n = name.lowercase(java.util.Locale("tr"))
        fun any(vararg w: String) = w.any { it in n }
        return when {
            any("kuaför", "berber", "barber", "hair", "salon") -> "cut"
            any("kitap", "kırtasiye", "book") -> "book"
            any("fırın", "simit", "unlu", "börek", "bakery") -> "bread"
            any("pizza") -> "pizza"
            any("tatlı", "pasta", "baklava", "dondurma", "waffle", "lokum") -> "cake"
            any("kahve", "coffee", "cafe", "kafe", "çay") -> "coffee"
            any("telekom", "turkcell", "vodafone", "iletişim", "telefon", "gsm") -> "phone"
            any("optik", "optic") -> "glasses"
            any("kuyumcu", "altın", "mücevher", "saat", "jewel") -> "diamond"
            any("çiçek", "flower") -> "leaf"
            any("emlak", "gayrimenkul") -> "home"
            any("bank") -> "bank"
            any("spor", "gym", "fitness") -> "gym"
            any("oyuncak", "toy") -> "teddy"
            any("mobilya", "halı", "ev tekstil") -> "couch"
            any("giyim", "moda", "butik", "tekstil", "jean") -> "hanger"
            any("ayakkabı", "çanta") -> "bag"
            any("manav") -> "apple"
            any("market", "bakkal", "migros", "a101", "şok", "bim") -> "cart"
            any("oto ", "otomotiv", "lastik") -> "car"
            any("pet ", "veteriner") -> "paw"
            any("turizm", "seyahat") -> "plane"
            any("ptt", "kargo") -> "mail"
            any("güzellik", "kozmetik", "parfüm") -> "sparkle"
            any("müzik", "music") -> "music"
            any("nalbur", "yapı", "hırdavat") -> "wrench"
            any("elektr", "bilgisayar") -> "laptop"
            kind == "restaurant" -> "food"
            kind == "cafe" -> "coffee"
            kind == "pharmacy" -> "pill"
            kind == "hotel" -> "bed"
            kind == "hospital" -> "health"
            kind == "school" -> "school"
            kind == "mosque" -> "mosque"
            kind == "market" -> "cart"
            kind == "office" -> "work"
            kind == "shop" -> listOf("bag", "tag", "gift", "star")[(name.hashCode() and 0x7fffffff) % 4]
            else -> "home"
        }
    }

    private val shapes = HashMap<String, android.graphics.Path>()
    private fun shape(k: String): android.graphics.Path? = synchronized(shapes) { shapes[k] ?: ICONS[k]?.let { d -> runCatching { androidx.core.graphics.PathParser.createPathFromPathData(d) }.getOrNull()?.also { shapes[k] = it } } }

    private fun mixed(a: Int, b: Int, t: Float): Int {
        fun ch(s: Int) = ((a shr s and 255) * (1 - t) + (b shr s and 255) * t).toInt()
        return (ch(16) shl 16) or (ch(8) shl 8) or ch(0) or (0xFF shl 24)
    }

    /** All the boards of the street on one picture, four in a row. */
    fun picture(l: List<SSign>): Bitmap = sheet(l.take(StreetWorld.SIGNS), 2048)
    /** Those within a room or a shopping centre. */
    fun within(l: List<SSign>): Bitmap = sheet(l.take(WITHIN), 1024)
    private fun sheet(l: List<SSign>, high: Int): Bitmap {
        val b = Bitmap.createBitmap(2048, high, Bitmap.Config.RGB_565)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        l.forEachIndexed { i, s -> val x = i % 4 * 512f; val y = i / 4 * 64f; c.save(); c.clipRect(x, y, x + 512, y + 64); one(c, p, s, x, y); c.restore() }
        return b
    }

    /** How a board is made: what of, in which letters, with what round it, and how its words are set (n as written, C capitals, w wide, i leaning, t tall and narrow). */
    private class Style(val make: String, val face: Int, val trim: String, val set: String)
    private const val STYLES = """panel 0 none n;panel 1 line C;panel 2 under n;panel 3 none C;panel 4 rails w;panel 6 none n;panel 8 double n;light 0 none n;light 1 rim C;light 3 rim n;light 7 none n;light 5 under C;letters 0 none n;letters 1 none C;letters 2 none w;letters 3 under C;letters 4 none C;letters 8 rails i;halo 0 none n;halo 2 none C;halo 3 none n;halo 6 none n;halo 4 line w
neon 0 none n;neon 6 frame n;neon 1 frame C;neon 4 twin C;neon 7 under n;neon 8 none i;tube 6 none n;tube 3 frame C;tube 0 twin n;enamel 2 rivets n;enamel 0 rivets C;enamel 1 double C;enamel 8 double i;enamel 5 rivets C;enamel 2 oval n;paint 2 none n;paint 6 none n;paint 7 line C;paint 8 under i;paint 5 none C;planks 2 none C;planks 6 none n;planks 1 line C;planks 7 rails n;planks 3 none C
chalk 7 line n;chalk 6 none n;chalk 8 rails i;chalk 4 double C;steel 0 rivets n;steel 4 none w;steel 1 line C;steel 5 none C;brass 2 line C;brass 8 double i;brass 0 rivets C;brass 6 none n;copper 2 double n;copper 1 rivets C;copper 3 none C;led 5 none C;led 5 frame n;led 1 twin C;mosaic 2 line C;mosaic 0 none n;mosaic 3 rim C;stripes 0 plate n;stripes 2 plate C;stripes 7 plate n;stripes 6 plate n
bulbs 3 dots C;bulbs 1 dots C;bulbs 2 dots n;ribbon 2 none n;ribbon 8 none i;ribbon 3 none C;ribbon 6 none n;split 0 none n;split 3 none C;split 1 none C;split 7 under n;leaf 2 line C;leaf 8 double i;leaf 6 none n;leaf 4 line w;faded 2 none C;faded 1 line C;faded 8 under i;faded 3 none n;tiles 2 line C;tiles 0 oval n;tiles 8 double i;marble 2 none C;marble 4 line w;marble 8 none i;glass 0 none n;glass 4 none w;glass 6 none n
check 1 plate C;check 3 plate n;dots 7 plate n;dots 6 plate n;waves 0 plate n;waves 2 plate C;grain 2 burnt C;grain 3 burnt n;grain 7 burnt n;grain 5 burnt C;iron 2 rivets C;iron 5 rivets C;iron 1 line w"""
    private val styles: List<Style> by lazy { STYLES.split(';', '\n').map { l -> val q = l.trim().split(' '); Style(q[0], q[1].toInt(), q[2], q[3]) } }
    val ways: Int get() = styles.size
    private val plain by lazy { listOf(Style("panel", 0, "none", "n"), Style("light", 0, "none", "n"), Style("letters", 0, "none", "n")) }
    /** Those that suit a street of a hundred years ago. */
    private val olden by lazy { listOf(Style("leaf", 2, "line", "C"), Style("leaf", 8, "double", "i"), Style("leaf", 6, "none", "n"), Style("brass", 2, "line", "C"), Style("brass", 8, "double", "i"), Style("marble", 2, "none", "C"), Style("marble", 8, "none", "i"), Style("enamel", 2, "oval", "n"), Style("enamel", 8, "double", "i"), Style("enamel", 1, "double", "C"), Style("iron", 2, "rivets", "C"), Style("faded", 8, "under", "i"), Style("copper", 2, "double", "n"), Style("grain", 2, "burnt", "C"), Style("leaf", 4, "line", "w"), Style("paint", 8, "under", "i")) }
    private val faces by lazy { listOf(Typeface.create("sans-serif-medium", BOLD), Typeface.create("sans-serif-condensed", BOLD), Typeface.create("serif", BOLD), Typeface.create("sans-serif-black", Typeface.NORMAL), Typeface.create("sans-serif-light", Typeface.NORMAL), Typeface.create("monospace", BOLD), Typeface.create("cursive", BOLD), Typeface.create("casual", BOLD), Typeface.create("serif", Typeface.BOLD_ITALIC)) }
    /** Letters from the app's own fonts, by name; none where a build has them not. */
    @Volatile var letters: (String) -> Typeface? = { null }
    private val kept = java.util.concurrent.ConcurrentHashMap<String, Any>()
    private fun font(n: String): Typeface? = kept.getOrPut(n) { runCatching { letters(n) }.getOrNull() ?: 0 } as? Typeface
    /** Which letters suit what a board is made of; the name picks among them, so no two shops of a street are lettered alike. */
    private fun suits(make: String) = when (make) { "neon", "tube" -> NEONS; "marble", "brass", "copper", "leaf" -> FINE; "chalk", "ribbon", "enamel", "oval" -> HANDS; "led" -> DOTS; "steel", "glass", "light", "halo", "panel" -> PLAIN; "planks", "grain", "paint", "faded", "mosaic", "tiles" -> OLD; else -> ALL }
    private val PLAIN = listOf("inter", "montserrat", "barlow", "saira", "rubik", "numans", "russo", "economica", "antonio", "bebas", "juliett"); private val FINE = listOf("bodoni", "playfair", "dmserif", "newsreader", "montagu", "besley"); private val HANDS = listOf("pacifico", "lobster", "edu", "righteous", "lilita", "besley")
    private val NEONS = listOf("pacifico", "lobster", "neonderthaw", "righteous", "bebas", "juliett"); private val DOTS = listOf("jersey", "press", "kode"); private val OLD = listOf("lobster", "besley", "league", "lilita", "righteous", "montagu", "antonio", "playfair", "hachicro"); private val ALL = (PLAIN + FINE + HANDS + OLD).distinct()
    private val probe = Paint()
    private fun letter(s: SSign, st: Style, h: Int): Typeface { val own = faces[st.face]; if (s.known && s.icon.isNotBlank() || h / 7 % 9 == 0) return own; val l = if (s.known) PLAIN + FINE else suits(st.make); val t = s.text + s.text.uppercase(java.util.Locale("tr"))
        for (i in 0..2) { val f = font(l[(h / 11 + i * 5) % l.size]) ?: continue; if (android.os.Build.VERSION.SDK_INT < 23) { if (s.text.all { it.code < 128 }) return f; continue }; val whole = synchronized(probe) { probe.typeface = f; t.all { it == ' ' || probe.hasGlyph(it.toString()) } }; if (whole) return f }; return own }
    private fun hash(s: SSign) = StreetShapes.mix(s.text.hashCode() and 0xffffff, 17)
    private fun styleOf(s: SSign): Style { val h = hash(s); return if (s.old) olden[h % olden.size] else if (s.known) plain[h % plain.size] else if (s.icon.isBlank()) plain[0] else styles[h % styles.size] }
    /** What a board is made of, for whoever hangs it on a wall. */
    fun make(s: SSign): String = styleOf(s).make

    private val METAL = mapOf("steel" to intArrayOf(0xD9DEE1, 0x9FA7AC, 0x23282D), "brass" to intArrayOf(0xE8CE86, 0xA9812F, 0x3A2A10), "copper" to intArrayOf(0xDD9A6E, 0x8E4A2A, 0x2E140A), "iron" to intArrayOf(0x3A3D42, 0x1C1E22, 0xD8C9A0), "marble" to intArrayOf(0xF4F1EA, 0xDCD6CA, 0x8A6A2A))
    private fun light(c: Int) = ((c shr 16 and 255) * 3 + (c shr 8 and 255) * 6 + (c and 255)) / 10

    private fun one(c: Canvas, p: Paint, s: SSign, px: Float, py: Float) {
        val st = styleOf(s); val h = hash(s); val w = 512 * s.part; val x0 = px + 256 - w / 2; val x1 = px + 256 + w / 2; val y1 = py + 64
        var bg = s.bg and 0xFFFFFF; var fg = s.fg and 0xFFFFFF; val lit = neon(s) and 0xFFFFFF; fun r(n: Int, of: Int) = StreetShapes.mix(h, n) % of
        fun fill(l: Float, t: Float, r: Float, b: Float, col: Int) { p.color = col or (0xFF shl 24); c.drawRect(l, t, r, b, p) }
        fun fade(a: Int, b: Int, y0: Float = py, y2: Float = y1) { val n = 16; for (k in 0 until n) fill(px, y0 + (y2 - y0) * k / n, px + 512, y0 + (y2 - y0) * (k + 1) / n + .5f, mixed(a, b, k / (n - 1f))) }
        // ---- what it is made of
        when (st.make) {
            "light" -> fade(mixed(bg, 0xFFFFFF, .20f), mixed(bg, 0, .10f)); "letters", "halo" -> fade(mixed(bg, 0xFFFFFF, .06f), mixed(bg, 0, .14f))
            "neon", "tube" -> { bg = intArrayOf(0x0D0E12, 0x14101C, 0x101A1C)[h % 3]; fill(px, py, px + 512, y1, bg); fg = lit }
            "enamel" -> { fade(mixed(bg, 0xFFFFFF, .10f), bg); fill(px, py, px + 512, py + 5, mixed(bg, 0xFFFFFF, .35f)) }
            "paint", "faded" -> { val old = st.make == "faded"; if (old) { bg = mixed(bg, 0xCBBFA6, .45f) and 0xFFFFFF; fg = mixed(fg, bg, .22f) and 0xFFFFFF }; fill(px, py, px + 512, y1, bg); for (k in 0 until if (old) 90 else 34) { val x = px + r(k, 512); val y = py + r(k + 100, 64); fill(x, y, x + 4 + r(k + 200, if (old) 26 else 40), y + 1.5f + r(k + 300, 2), mixed(bg, if (k % 2 == 0) 0xFFFFFF else 0, if (old) .16f else .07f)) } }
            "planks", "grain" -> { val wood = intArrayOf(0x8A5A34, 0x6A4228, 0xA87848, 0x5A4636, 0xB99368)[h % 5]; val n = if (st.make == "planks") 4 else 1; for (k in 0 until n) fill(px, py + 64f * k / n, px + 512, py + 64f * (k + 1) / n, mixed(wood, if (k % 2 == 0) 0xFFFFFF else 0, .05f * (k % 3))); for (k in 0 until 70) { val x = px + r(k, 512); val y = py + r(k + 100, 64); fill(x, y, x + 20 + r(k + 200, 90), y + 1f, mixed(wood, 0, .10f + r(k + 300, 14) / 100f)) }; for (k in 1 until n) fill(px, py + 64f * k / n - 1, px + 512, py + 64f * k / n + 1, mixed(wood, 0, .55f)); bg = wood; fg = if (light(wood) > 130) 0x2A1A10 else intArrayOf(0xF6EBD2, 0xF2C94A, 0xFFFFFF)[h / 5 % 3] }
            "chalk" -> { bg = intArrayOf(0x23282A, 0x1F3A30)[h % 2]; fill(px, py, px + 512, y1, bg); for (k in 0 until 40) { val x = px + r(k, 512); val y = py + r(k + 100, 64); fill(x, y, x + 30 + r(k + 200, 60), y + 5f, mixed(bg, 0xFFFFFF, .035f)) }; fg = intArrayOf(0xF4F2EA, 0xF6E3A0, 0xF4C4CC)[h / 2 % 3] }
            "steel", "brass", "copper", "iron" -> { val q = METAL.getValue(st.make); fade(q[0], q[1]); for (k in 0 until 60) { val y = py + r(k, 64); val x = px + r(k + 90, 400); fill(x, y, x + 60 + r(k + 200, 200), y + .8f, mixed(q[k % 2], 0xFFFFFF, .22f)) }; bg = q[1]; fg = if (st.make == "steel" && light(s.bg) < 120) s.bg and 0xFFFFFF else q[2] }
            "marble" -> { val q = METAL.getValue("marble"); fill(px, py, px + 512, y1, q[0]); for (k in 0 until 12) { var x = px + r(k, 512); var y = py; p.strokeWidth = 1f + k % 3; p.color = mixed(q[0], 0x7A7468, .18f + k % 3 * .08f); while (y < y1) { val a = x + r(k + y.toInt(), 30) - 8; c.drawLine(x, y, a, y + 11, p); x = a; y += 11 } }; bg = q[0]; fg = intArrayOf(0x8A6420, 0x23262A, 0x5A1E22)[h % 3] }
            "led" -> { bg = 0x0C0C0E; fill(px, py, px + 512, y1, bg); fg = intArrayOf(0xFF4A2E, 0xFFB52E, 0x4AF07A, 0x5AC8FF)[h % 4] }
            "mosaic" -> { for (i in 0 until 64) for (j in 0 until 8) fill(px + i * 8, py + j * 8, px + i * 8 + 7, py + j * 8 + 7, mixed(bg, if (r(i * 8 + j, 2) == 0) 0xFFFFFF else 0, r(i * 8 + j + 600, 20) / 100f)); }
            "stripes" -> { for (i in -1 until 22) { val q = android.graphics.Path(); val x = px + i * 24f; q.moveTo(x, py); q.lineTo(x + 12, py); q.lineTo(x + 12, y1); q.lineTo(x, y1); q.close(); fill(x, py, x + 24, y1, if (light(bg) > 200) 0xE9E4DA else 0xF6F2E8); p.color = bg or (0xFF shl 24); c.drawPath(q, p) } }
            "check" -> for (i in 0 until 32) for (j in 0 until 4) fill(px + i * 16, py + j * 16, px + i * 16 + 16, py + j * 16 + 16, if ((i + j) % 2 == 0) bg else 0xF6F2E8)
            "dots" -> { fill(px, py, px + 512, y1, bg); p.color = mixed(bg, 0xFFFFFF, .45f); for (i in 0 until 26) for (j in 0 until 4) c.drawCircle(px + i * 20 + j % 2 * 10, py + 8 + j * 16, 4f, p) }
            "waves" -> { fill(px, py, px + 512, y1, bg); p.color = mixed(bg, 0xFFFFFF, .3f); for (j in 0 until 6) for (i in 0 until 33) c.drawCircle(px + i * 16 + j % 2 * 8, py + 6 + j * 12, 7f, p); p.color = bg or (0xFF shl 24); for (j in 0 until 6) for (i in 0 until 33) c.drawCircle(px + i * 16 + j % 2 * 8, py + 9 + j * 12, 7f, p) }
            "bulbs" -> { fade(mixed(bg, 0xFFFFFF, .05f), mixed(bg, 0, .2f)) }
            "ribbon" -> { val wall = mixed(bg, 0xFFFFFF, .78f); fill(px, py, px + 512, y1, wall); val q = android.graphics.Path(); q.moveTo(x0 + 2, py + 12); q.lineTo(x1 - 2, py + 12); q.lineTo(x1 - 14, py + 36); q.lineTo(x1 - 2, y1 - 4); q.lineTo(x0 + 2, y1 - 4); q.lineTo(x0 + 14, py + 36); q.close(); p.color = mixed(bg, 0, .3f); c.drawPath(q, p); fill(x0 + 18, py + 5, x1 - 18, y1 - 10, bg) }
            "split" -> { fill(px, py, px + 512, y1, bg); val q = android.graphics.Path(); q.moveTo(px, py); q.lineTo(x0 + 66, py); q.lineTo(x0 + 50, y1); q.lineTo(px, y1); q.close(); p.color = fg or (0xFF shl 24); c.drawPath(q, p) }
            "leaf" -> { bg = intArrayOf(0x101216, 0x1A2A24, 0x2A1418, 0x14203A)[h % 4]; fill(px, py, px + 512, y1, bg); for (k in 0 until 10) { val x = px + k * 56f; val q = android.graphics.Path(); q.moveTo(x, py); q.lineTo(x + 18, py); q.lineTo(x - 14, y1); q.lineTo(x - 32, y1); q.close(); p.color = mixed(bg, 0xFFFFFF, .05f); c.drawPath(q, p) }; fg = 0xE4C06A }
            "tiles" -> { for (i in 0 until 16) for (j in 0 until 2) fill(px + i * 32, py + j * 32, px + i * 32 + 31, py + j * 32 + 31, mixed(0xF6F3EA, 0xC8C0AE, r(i * 2 + j, 30) / 100f)); bg = 0xF2EEE2; if (light(fg) > 130) fg = if (light(s.bg) < 120) s.bg and 0xFFFFFF else 0x1F4A8A }
            "glass" -> { bg = mixed(0xC4D4DA, bg, .16f) and 0xFFFFFF; fade(mixed(bg, 0xFFFFFF, .3f), bg); if (light(fg) > 120) fg = if (light(s.bg) < 110) s.bg and 0xFFFFFF else 0x22272C }
            else -> fill(px, py, px + 512, y1, bg)
        }
        // ---- what runs round it
        val rim = fg or (0xFF shl 24)
        when (st.trim) {
            "line" -> frame(c, p, x0 + 5, py + 5, x1 - 5, y1 - 5, 2f, rim); "double" -> { frame(c, p, x0 + 3, py + 3, x1 - 3, y1 - 3, 3f, rim); frame(c, p, x0 + 9, py + 9, x1 - 9, y1 - 9, 1.2f, rim) }; "under" -> fill(px, y1 - 7, px + 512, y1, fg); "rails" -> { fill(px, py + 4, px + 512, py + 6, fg); fill(px, y1 - 6, px + 512, y1 - 4, fg) }
            "rim" -> { p.color = 0xFFB9BEC2.toInt(); frame(c, p, px, py, px + 512, y1, 4f, 0xFFB9BEC2.toInt()); frame(c, p, px + 4, py + 4, px + 508, y1 - 4, 1.5f, 0xFF6E757C.toInt()) }
            "frame" -> { frame(c, p, x0 + 5, py + 5, x1 - 5, y1 - 5, 6f, mixed(bg, fg, .4f)); frame(c, p, x0 + 6.5f, py + 6.5f, x1 - 6.5f, y1 - 6.5f, 2.6f, rim) }; "twin" -> { val o = neon2(s) or (0xFF shl 24); for (y in floatArrayOf(py + 6, y1 - 9)) { fill(x0 + 8, y - 1.5f, x1 - 8, y + 4.5f, mixed(bg, o, .4f)); fill(x0 + 8, y, x1 - 8, y + 3, o) } }
            "rivets" -> { frame(c, p, x0 + 2, py + 2, x1 - 2, y1 - 2, 1.5f, mixed(bg, 0, .4f)); for (x in floatArrayOf(x0 + 9, x1 - 9)) for (y in floatArrayOf(py + 9, y1 - 9)) { p.color = mixed(bg, 0, .5f); c.drawCircle(x + 1, y + 1, 4.5f, p); p.color = 0xFFD8DCDF.toInt(); c.drawCircle(x, y, 4f, p); p.color = 0xFFFFFFFF.toInt(); c.drawCircle(x - 1, y - 1, 1.5f, p) } }
            "oval" -> { val base = if (st.make == "tiles") fg else mixed(bg, 0xFFFFFF, .85f); val f2 = if (st.make == "tiles") 0xF6F3EA else if (light(bg) < 150) bg else 0x23272C; p.color = mixed(base, 0, .25f); c.drawRoundRect(x0 + 3, py + 4, x1 - 3, y1 - 4, 28f, 28f, p); p.color = base or (0xFF shl 24); c.drawRoundRect(x0 + 6, py + 7, x1 - 6, y1 - 7, 25f, 25f, p); bg = base and 0xFFFFFF; fg = f2 }
            "plate" -> { val base = if (light(bg) > 170) 0x2A2D32 else 0xFBF7EC; p.color = base or (0xFF shl 24); c.drawRoundRect(x0 + 10, py + 8, x1 - 10, y1 - 8, 8f, 8f, p); frame(c, p, x0 + 14, py + 12, x1 - 14, y1 - 12, 1.2f, bg or (0xFF shl 24)); fg = if (light(base) > 128) (if (light(bg) < 150) bg else 0x2A2D32) else 0xF6F2E8; bg = base }
            "dots" -> { val y = floatArrayOf(py + 6, y1 - 6); var x = x0 + 8; while (x < x1 - 4) { for (z in y) { p.color = mixed(bg, 0xFFC04A, .5f); c.drawCircle(x, z, 5.5f, p); p.color = 0xFFFFF1C4.toInt(); c.drawCircle(x, z, 3.4f, p) }; x += 14 } }
        }
        // ---- the sign of the trade and the words
        val ink = fg or (0xFF shl 24); val tight = st.trim in setOf("dots", "frame", "twin", "plate", "double"); var left = x0 + (if (tight) 18 else 12); val mid = if (st.make == "ribbon") py + 29.5f else if (st.trim == "under") py + 28.5f else py + 32
        shape(s.icon)?.let { icon ->
            val badge = !tight && st.make !in setOf("neon", "tube", "led", "chalk", "ribbon", "split") && r(7, 3) == 0; var tint = ink; val z = if (badge) 32f else if (tight || st.make == "ribbon") 34f else 42f
            if (badge) { p.color = ink; if (r(8, 2) == 0) c.drawCircle(left + 24, mid, 24f, p) else c.drawRoundRect(left + 1, mid - 22, left + 47, mid + 22, 6f, 6f, p); tint = bg or (0xFF shl 24) }; if (st.make == "split") tint = bg or (0xFF shl 24)
            fun put(dx: Float, dy: Float, col: Int) { p.color = col; c.save(); c.translate(left + 24 - z / 2 + dx - (if (st.make == "split") 4 else 0), mid - z / 2 + dy); c.scale(z / 24f, z / 24f); c.drawPath(icon, p); c.restore() }
            if (st.make == "neon" || st.make == "tube") for (q in listOf(-2f to 0f, 2f to 0f, 0f to -2f, 0f to 2f)) put(q.first, q.second, mixed(bg, neon2(s), .4f)); put(0f, 0f, if (st.make == "neon" || st.make == "tube") neon2(s) or (0xFF shl 24) else tint); left += if (st.make == "split") 60 else 54
        }
        p.typeface = letter(s, st, h); p.textAlign = Paint.Align.CENTER; p.letterSpacing = if ('w' in st.set) .16f else if (r(9, 3) == 0) .07f else .02f; p.textSkewX = if ('i' in st.set) -.18f else 0f
        val text = if ('C' in st.set || 'w' in st.set) s.text.uppercase(java.util.Locale("tr")) else s.text; val right = x1 - (if (tight) 18 else 10); val room = right - left; p.textSize = if (tight || st.trim == "under" || st.trim == "rails" || st.make == "ribbon") 37f else 45f
        while (p.measureText(text) > room && p.textSize > 13f) p.textSize -= 1f
        val at = (left + right) / 2; val base = mid - (p.ascent() + p.descent()) / 2; fun say(dx: Float, dy: Float, col: Int) { p.color = col or (0xFF shl 24); c.drawText(text, at + dx, base + dy, p) }
        when (st.make) {
            "neon" -> { for (o in listOf(3f to .16f, 2f to .34f)) for (q in listOf(-1f to 0f, 1f to 0f, 0f to -1f, 0f to 1f)) say(q.first * o.first, q.second * o.first, mixed(bg, fg, o.second)); say(0f, 0f, mixed(fg, 0xFFFFFF, .35f)) }
            "tube" -> { p.style = Paint.Style.STROKE; p.strokeJoin = Paint.Join.ROUND; p.strokeWidth = 7f; say(0f, 0f, mixed(bg, fg, .35f)); p.strokeWidth = 2.6f; say(0f, 0f, mixed(fg, 0xFFFFFF, .4f)); p.style = Paint.Style.FILL }
            "letters", "bulbs" -> { say(3f, 3f, mixed(bg, 0, .5f)); say(1.5f, 1.5f, mixed(fg, 0, .4f)); say(0f, 0f, fg) }
            "halo" -> { val g = if (light(bg) > 150) 0xFFB84A else mixed(bg, 0xFFFFFF, .7f); for (o in listOf(5f to .18f, 3f to .4f)) for (q in listOf(-1f to 0f, 1f to 0f, 0f to -1f, 0f to 1f)) say(q.first * o.first, q.second * o.first, mixed(bg, g, o.second)); say(0f, 0f, if (light(bg) > 150) 0x1E2024 else fg) }
            "steel", "brass", "copper", "marble", "iron" -> { say(0f, 1.4f, mixed(bg, 0xFFFFFF, .55f)); say(0f, 0f, fg) }
            "led" -> { say(0f, 0f, fg); p.strokeWidth = 1.1f; p.color = bg or (0xFF shl 24); var x = x0; while (x < x1) { c.drawLine(x, py, x, y1, p); x += 3.6f }; var y = py; while (y < y1) { c.drawLine(x0, y, x1, y, p); y += 3.6f } }
            "grain" -> { say(0f, 1.2f, mixed(bg, 0xFFFFFF, .3f)); say(0f, 0f, mixed(bg, 0x120A04, .86f)) }
            "leaf" -> { say(1.5f, 1.5f, 0x3A2A10); say(0f, 0f, fg) }
            "light" -> say(0f, 0f, fg)
            "mosaic" -> { say(1.5f, 1.5f, mixed(bg, 0, .55f)); say(0f, 0f, fg) }
            else -> say(0f, 0f, fg)
        }
        p.textSkewX = 0f; p.letterSpacing = 0f; p.style = Paint.Style.FILL
    }

    private val TUBES = intArrayOf(0xFF5AD8FF.toInt(), 0xFFFF5A8A.toInt(), 0xFFFFC85A.toInt(), 0xFF7AF09A.toInt(), 0xFFF4F4FF.toInt())
    private fun neon(s: SSign) = TUBES[StreetShapes.mix(s.text.hashCode() and 0xffffff, 5) % 5]
    private fun neon2(s: SSign) = TUBES[(StreetShapes.mix(s.text.hashCode() and 0xffffff, 5) + 1 + StreetShapes.mix(s.text.hashCode() and 0xffffff, 6) % 4) % 5] and 0xFFFFFF
    private fun frame(c: Canvas, p: Paint, x0: Float, y0: Float, x1: Float, y1: Float, t: Float, col: Int) {
        p.color = col
        c.drawRect(x0, y0, x1, y0 + t, p); c.drawRect(x0, y1 - t, x1, y1, p); c.drawRect(x0, y0, x0 + t, y1, p); c.drawRect(x1 - t, y0, x1, y1, p)
    }

    private val ICONS: Map<String, String> = mapOf(
        "food" to "M3.74 2.82a.88.88 0 0 1 1.76.06v4.5a.62.62 0 1 0 1.25 0V2.74a.75.75 0 0 1 1.5 0v4.62a.62.62 0 1 0 1.25 0V2.88a.88.88 0 0 1 1.76-.06c.04.6.24 3.55.24 5.18a4 4 0 0 1-1.7 3.27c-.2.15-.26.31-.25.4.12 1.87.45 7.01.45 7.83a2.5 2.5 0 0 1-5 0c0-.82.33-5.96.45-7.84.01-.08-.04-.24-.26-.4A4 4 0 0 1 3.5 8c0-1.63.2-4.57.24-5.18M13 7.75A5.75 5.75 0 0 1 18.75 2c.41 0 .75.34.75.75v8.5c0 .32.1 1.9.22 3.64l.01.08c.13 1.91.27 3.99.27 4.53a2.5 2.5 0 0 1-5 0c0-.52.13-2.61.25-4.54l.17-2.6.03-.36h-.7c-.97 0-1.75-.78-1.75-1.75z",
        "coffee" to "M5.5 2.75a.75.75 0 0 0-1.5 0c0 1.27.93 1.92 1.5 2.32l.07.04c.68.48.93.7.93 1.14a.75.75 0 0 0 1.5 0c0-1.27-.93-1.92-1.5-2.32l-.07-.04c-.68-.48-.93-.7-.93-1.14M4.82 8C3.82 8 3 8.82 3 9.82V14a8 8 0 0 0 15.42 3h1.33a3.25 3.25 0 0 0 0-6.5H19v-.68c0-1-.82-1.82-1.82-1.82zm14.93 7.5h-.89q.15-.73.14-1.5v-2h.75a1.75 1.75 0 1 1 0 3.5M8.75 2c.41 0 .75.34.75.75 0 .43.25.66.93 1.14l.06.04c.58.4 1.51 1.05 1.51 2.32a.75.75 0 0 1-1.5 0c0-.43-.25-.66-.93-1.14l-.06-.04C8.93 4.67 8 4.02 8 2.75c0-.41.34-.75.75-.75m4.75.75a.75.75 0 0 0-1.5 0c0 1.27.93 1.92 1.5 2.32l.07.04c.68.48.93.7.93 1.14a.75.75 0 0 0 1.5 0c0-1.27-.93-1.92-1.5-2.32l-.07-.04c-.68-.48-.93-.7-.93-1.14",
        "wine" to "M6.75 2a.75.75 0 0 0-.75.75v7a5.75 5.75 0 0 0 5 5.7v5.06l-2.25-.01a.75.75 0 0 0 0 1.5l3 .01 3.5-.01a.75.75 0 0 0 0-1.5H12.5v-5.04c3.1-.38 5.5-3.01 5.5-6.21v-6.5a.75.75 0 0 0-.75-.75zm.75 5V3.5h9V7zm8.18 2.7a3.7 3.7 0 0 1-2.91 2.97.5.5 0 0 1-.2-.98 2.7 2.7 0 0 0 2.13-2.17.5.5 0 0 1 .98.19",
        "pizza" to "M5 4.66a2.6 2.6 0 0 1 2.82-2.65 20.8 20.8 0 0 1 13.45 6.83 2.6 2.6 0 0 1-.48 3.85l-.43.3-.36-.54A17.6 17.6 0 0 0 5.74 5.16H5zm13.77 8.65.38.56-3.95 2.87-.2.15v2.1a1 1 0 0 1-2 0v-.06a.5.5 0 0 0-1 .06v1.5a1 1 0 0 1-2 .1l-1.43 1.04A2.25 2.25 0 0 1 5 19.81V6.67h.75c5.36 0 10.1 2.61 13.02 6.64M9 10.99a1 1 0 1 0 0-2 1 1 0 0 0 0 2m4 3a1 1 0 1 0 0-2 1 1 0 0 0 0 2m-4 3a1 1 0 1 0 0-2 1 1 0 0 0 0 2",
        "cake" to "M12 7c1.71 0 2-1.34 2-2.44s-.74-3.06-2-3.06-2 1.95-2 3.06c0 1.1.29 2.44 2 2.44m-8.5 3.25C3.5 9.01 4.5 8 5.75 8h12.5c1.24 0 2.25 1 2.25 2.25v.88l-3.63 2.72c-.4.3-.95.33-1.39.08l-2.04-1.2c-.9-.53-2-.5-2.88.06L8.8 13.92c-.41.27-.94.27-1.35 0L3.5 11.42zm0 2.94v5.31h-.75a.75.75 0 0 0 0 1.5h18.5a.75.75 0 0 0 0-1.5h-.75V13l-2.73 2.05c-.9.67-2.1.73-3.05.17l-2.04-1.2c-.4-.24-.91-.23-1.3.03L9.6 15.18c-.9.59-2.06.59-2.97.01z",
        "apple" to "M5.47 3.42A5.2 5.2 0 0 0 6.9 7.3a5.1 5.1 0 0 0-3.66 4.22c-.33 2.35.15 4.75 1.37 6.8l.35.58.04.07 1.42 1.9a3.46 3.46 0 0 0 5.28.34.44.44 0 0 1 .62 0 3.46 3.46 0 0 0 5.28-.34l1.42-1.9.04-.07.35-.59a10.5 10.5 0 0 0 1.37-6.8 5.1 5.1 0 0 0-6.1-4.3l-1.9.4h-.01a9 9 0 0 1 .39-2.34c.29-.87.7-1.4 1.14-1.58a.75.75 0 1 0-.58-1.38c-1.05.44-1.65 1.48-1.98 2.48l-.05.15a5.2 5.2 0 0 0-4.92-2.8c-.7.04-1.25.59-1.29 1.28m2.93 7.81c-.35.07-.67.32-.87.78-.2.48-.27 1.18-.05 2.06a.75.75 0 0 1-1.46.36 4.7 4.7 0 0 1 .13-3A2.7 2.7 0 0 1 8.1 9.75a.75.75 0 1 1 .3 1.47",
        "bread" to "M12.61 2.29a.93.93 0 0 0-1.22 0A7.2 7.2 0 0 0 8.9 7.57q.01.3.28.45a9 9 0 0 1 2.4 1.83c.23.24.62.24.84 0q.3-.36.7-.69a9 9 0 0 1 1.7-1.14.5.5 0 0 0 .28-.45 7.2 7.2 0 0 0-2.49-5.28m-.6 15.75a8.2 8.2 0 0 1 8.16-4.06c.49.07.85.5.81 1A7.6 7.6 0 0 1 13.41 22H10.6a7.6 7.6 0 0 1-7.57-7.01.94.94 0 0 1 .81-1A8.2 8.2 0 0 1 12 18.03m7.64-5.11a10 10 0 0 0-5.13 1.16 9 9 0 0 0-2.32 1.78c-.1.11-.3.11-.4 0a9 9 0 0 0-2.32-1.78 10 10 0 0 0-5.11-1.16 9 9 0 0 1-1.35-3.8.96.96 0 0 1 .87-1.04c2.46-.2 4.5.28 6.35 1.84.82.7 1.38 1.54 1.76 2.26.38-.72.94-1.56 1.77-2.26 1.84-1.56 3.9-2.04 6.35-1.84.53.04.93.5.88 1.04a9 9 0 0 1-1.35 3.8",
        "bowl" to "M5.38 2.1a.75.75 0 0 1 1.02.28L11.37 11h2.26L9.1 3.12a.75.75 0 0 1 1.3-.74L15.37 11h5.93c.39 0 .7.31.7.7v.3a10 10 0 0 1-.46 3H2.46A10 10 0 0 1 2 12v-.3c0-.39.31-.7.7-.7h6.93L5.1 3.12a.75.75 0 0 1 .28-1.02M3.07 16.5a10 10 0 0 0 17.86 0z",
        "pill" to "M13.3 3.53a5.07 5.07 0 1 1 7.17 7.17l-9.77 9.77a5.07 5.07 0 0 1-7.18-7.17zm6.11 1.06a3.57 3.57 0 0 0-5.05 0L10 8.94 15.05 14l4.36-4.36a3.57 3.57 0 0 0 0-5.05m-8.6 13.69a.75.75 0 0 0-1.06-1.06L8.3 18.66a1.5 1.5 0 0 1-2.1.02l-.02-.02a.75.75 0 1 0-1.04 1.08l.02.02a3 3 0 0 0 4.2-.04z",
        "cart" to "M2.5 4.25c0-.41.34-.75.75-.75h.56c.95 0 1.52.64 1.84 1.23.22.4.38.86.5 1.27h12.6c.83 0 1.43.8 1.2 1.6L18.12 14a2.75 2.75 0 0 1-2.64 2H9.53a2.75 2.75 0 0 1-2.65-2.02l-.76-2.78-1.26-4.24v-.01c-.16-.57-.3-1.1-.52-1.5C4.13 5.07 3.96 5 3.8 5h-.56a.75.75 0 0 1-.75-.75M9 21a2 2 0 1 0 0-4 2 2 0 0 0 0 4m7 0a2 2 0 1 0 0-4 2 2 0 0 0 0 4",
        "bag" to "M7 5v2H5.5C4.67 7 4 7.67 4 8.5V18a4 4 0 0 0 4 4h6c-.62-.74-1-1.7-1-2.75V5a3 3 0 0 0-.16-.96A1.5 1.5 0 0 1 15.5 5v2h-1v12.25a2.75 2.75 0 1 0 5.5 0V8.5c0-.83-.67-1.5-1.5-1.5H17V5a3 3 0 0 0-5-2.24A3 3 0 0 0 7 5m1.5 0a1.5 1.5 0 1 1 3 0v2h-3z",
        "book" to "M4 4a2 2 0 0 0-2 2v12c0 1.1.9 2 2 2h6c.77 0 1.47-.29 2-.76.53.47 1.23.76 2 .76h6a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2h-6c-.77 0-1.47.29-2 .76A3 3 0 0 0 10 4zm7 3v10a1 1 0 0 1-1 1H4V6h6a1 1 0 0 1 1 1m2 10V7a1 1 0 0 1 1-1h6v12h-6a1 1 0 0 1-1-1",
        "phone" to "M15.75 2C16.99 2 18 3 18 4.25v15.5c0 1.24-1 2.25-2.25 2.25h-7.5C7.01 22 6 21 6 19.75V4.25C6 3.01 7 2 8.25 2zm-2.5 16h-2.5a.75.75 0 0 0 0 1.5h2.5a.75.75 0 0 0 0-1.5",
        "gift" to "M11.25 13v9h-4A3.25 3.25 0 0 1 4 18.75V13zM20 13v5.75c0 1.8-1.46 3.25-3.25 3.25h-4v-9zM14.5 2a3.25 3.25 0 0 1 2.74 5h2.51c.69 0 1.25.47 1.25 1.04v2.92c0 .57-.56 1.04-1.25 1.04h-7V7h-1.5v5h-7C3.56 12 3 11.53 3 10.96V8.04C3 7.47 3.56 7 4.25 7h2.51q-.5-.76-.51-1.75A3.25 3.25 0 0 1 12 3.17C12.6 2.46 13.5 2 14.5 2m-5 1.5A1.75 1.75 0 0 0 9.36 7h1.89V5.11c-.08-.9-.83-1.61-1.75-1.61m5 0c-.97 0-1.75.78-1.75 1.75V7h1.75a1.75 1.75 0 1 0 0-3.5",
        "diamond" to "M9.71 1.96a3.25 3.25 0 0 1 4.6 0l7.75 7.75a3.25 3.25 0 0 1 0 4.6l-7.75 7.75a3.25 3.25 0 0 1-4.6 0L1.96 14.3a3.25 3.25 0 0 1 0-4.6z",
        "cut" to "M7.83 2.44a1 1 0 0 0-1.66 1.12l4.8 7.11-2.33 3.68A4 4 0 0 0 3 18a4 4 0 1 0 7.2-2.4l1.98-3.12 1.89 2.8A3.99 3.99 0 0 0 17 22a4 4 0 1 0-1.25-7.8l-3.62-5.38zM5 18a2 2 0 1 1 4 0 2 2 0 0 1-4 0m10 0a2 2 0 1 1 4 0 2 2 0 0 1-4 0m-.48-9.21 3.33-5.26a1 1 0 0 0-1.7-1.07L13.3 6.98z",
        "bed" to "M19.25 11A2.75 2.75 0 0 1 22 13.58v6.67a.75.75 0 0 1-1.5.1V18h-17v2.25c0 .38-.28.7-.65.74l-.1.01a.75.75 0 0 1-.74-.65l-.01-.1v-6.5a2.75 2.75 0 0 1 2.58-2.74l.17-.01zM6.75 4h10.5A2.75 2.75 0 0 1 20 6.58V10h-3v-.12a1 1 0 0 0-.88-.87L16 9h-2a1 1 0 0 0-1 .88V10h-2v-.12a1 1 0 0 0-.88-.87L10 9H8a1 1 0 0 0-1 .88V10H4V6.75a2.75 2.75 0 0 1 2.58-2.74z",
        "car" to "M15.8 3c1.49 0 2.79 1.01 3.15 2.46L19.34 7h.91c.38 0 .7.28.74.65l.01.1c0 .38-.28.7-.65.74l-.1.01h-.54l.21.83c.65.4 1.08 1.1 1.08 1.92v8.5c0 .96-.78 1.75-1.75 1.75h-1.5c-.97 0-1.75-.79-1.75-1.75V18.5H8v1.25c0 .96-.78 1.75-1.75 1.75h-1.5C3.78 21.5 3 20.7 3 19.75v-8.5c0-.81.43-1.53 1.08-1.92l.2-.83h-.53a.75.75 0 0 1-.74-.65L3 7.75c0-.38.28-.7.65-.74l.1-.01h.91l.39-1.54A3.25 3.25 0 0 1 8.2 3zM6.5 18.5h-2v1.25c0 .13.11.25.25.25h1.5c.14 0 .25-.12.25-.25zm13 0h-2v1.25c0 .13.11.25.25.25h1.5c.14 0 .25-.12.25-.25zM13.75 14h-3.6a.75.75 0 0 0 0 1.5h3.7a.75.75 0 0 0-.1-1.5M17 12a1 1 0 1 0 0 2 1 1 0 0 0 0-2M7 12a1 1 0 1 0 0 2 1 1 0 0 0 0-2m8.8-7.5H8.2c-.8 0-1.5.55-1.7 1.33L5.71 9H18.3l-.8-3.18c-.19-.77-.89-1.32-1.7-1.32",
        "film" to "M2 7.25C2 5.45 3.46 4 5.25 4h13.5C20.55 4 22 5.46 22 7.25v9.5c0 1.8-1.46 3.25-3.25 3.25H5.25A3.25 3.25 0 0 1 2 16.75zm16.5.5v.5a.75.75 0 0 0 1.5 0v-.5a.75.75 0 0 0-1.5 0m.75 7.25a.75.75 0 0 0-.75.75v.5a.75.75 0 0 0 1.5 0v-.5a.75.75 0 0 0-.75-.75m-.75-3.25v.5a.75.75 0 0 0 1.5 0v-.5a.75.75 0 0 0-1.5 0M4.75 7a.75.75 0 0 0-.75.75v.5a.75.75 0 0 0 1.5 0v-.5A.75.75 0 0 0 4.75 7M4 15.75v.5a.75.75 0 0 0 1.5 0v-.5a.75.75 0 0 0-1.5 0M4.75 11a.75.75 0 0 0-.75.75v.5a.75.75 0 0 0 1.5 0v-.5a.75.75 0 0 0-.75-.75",
        "ball" to "M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20M8.24 4.37l3.01 1.8v2.2l-2.79 2.02-2.04-.7-.59-3.54a9 9 0 0 1 2.41-1.78m-4.62 9.07 2.33-2.33 2.04.7 1.08 3.34-.97 1.58-3.3-.2q-.88-1.4-1.18-3.1m6.91 6.93-1.18-2.8.96-1.57h3.37l.91 1.58-1.04 2.78a9 9 0 0 1-3.02.01m8.36-3.4-3.02-.18-.94-1.63 1.09-3.34 2.01-.7 2.31 2.52a8.5 8.5 0 0 1-1.45 3.34m-.72-10.81-.59 3.53-2.04.7-2.79-2.02v-2.2l3-1.8a9 9 0 0 1 2.42 1.79",
        "couch" to "M16.75 4h-9.5A2.75 2.75 0 0 0 4.5 6.75V8a3.5 3.5 0 0 1 3.46 3h8.08c.24-1.7 1.7-3 3.46-3V6.75A2.75 2.75 0 0 0 16.75 4m.25 7.5a2.5 2.5 0 0 1 5 0v2.75c0 1.43-1.1 2.61-2.5 2.74v1.26a.75.75 0 0 1-1.5 0V17H6v1.25a.75.75 0 0 1-1.5 0v-1.26A2.75 2.75 0 0 1 2 14.25V11.5a2.5 2.5 0 0 1 5 0c0 .28.22.5.5.5h9a.5.5 0 0 0 .5-.5",
        "work" to "M22 17.75c0 1.8-1.46 3.25-3.25 3.25H5.25A3.25 3.25 0 0 1 2 17.75v-5.04c.85.8 2 1.29 3.25 1.29H10a1 1 0 0 0 1 1h2a1 1 0 0 0 1-1h4.75c1.26 0 2.4-.5 3.25-1.29zM13.75 2C14.99 2 16 3 16 4.25V6h2.92a3.25 3.25 0 0 1-.17 6.5H14V12a1 1 0 0 0-1-1h-2a1 1 0 0 0-1 1v.5H5.25a3.25 3.25 0 0 1 0-6.5H8V4.25C8 3.01 9 2 10.25 2zm-3.5 1.5a.75.75 0 0 0-.75.75V6h5V4.25a.75.75 0 0 0-.75-.75z",
        "fuel" to "M6.75 3A2.75 2.75 0 0 0 4 5.75V20.5h-.25a.75.75 0 0 0 0 1.5h13.5a.75.75 0 0 0 0-1.5H17v-1.8q.57.3 1.25.3A2.75 2.75 0 0 0 21 16.25v-5.83c0-.6-.2-1.18-.55-1.65l-1.1-1.47a.75.75 0 0 0-1.2.9l1.1 1.47q.25.33.25.75v5.83a1.24 1.24 0 1 1-2.49 0V14.5l-.01-.12V5.75A2.75 2.75 0 0 0 14.25 3zM7 6.75c0-.41.34-.75.75-.75h5.5c.41 0 .75.34.75.75v3.5c0 .41-.34.75-.75.75h-5.5a.75.75 0 0 1-.75-.75z",
        "bank" to "M10.97 2.32a1.75 1.75 0 0 1 2.06 0l7.42 5.42c.98.71.48 2.26-.73 2.26H4.28a1.25 1.25 0 0 1-.73-2.26zM13 6.25a1 1 0 1 0-2 0 1 1 0 0 0 2 0M11.25 16h-2v-5h2zm3.5 0h-2v-5h2zm3.75 0h-2.25v-5h2.25zm.25 1H5.25C4.01 17 3 18 3 19.25v.5c0 .41.34.75.75.75h16.5c.41 0 .75-.34.75-.75v-.5c0-1.24-1-2.25-2.25-2.25m-11-1H5.5v-5h2.25z",
        "mosque" to "M2.75 6a1 1 0 1 0 0-2 1 1 0 0 0 0 2m18.5 0a1 1 0 1 0 0-2 1 1 0 0 0 0 2M2.75 7c.41 0 .75.34.75.75V13H6a7 7 0 0 1-.5-2.5c0-1.02.46-1.94 1.06-2.7s1.38-1.43 2.13-1.97a19 19 0 0 1 2.93-1.73l.05-.02.02-.01q.31-.15.62 0h.02l.05.03.87.44c.56.3 1.31.74 2.06 1.29.75.54 1.53 1.2 2.13 1.97.6.76 1.06 1.68 1.06 2.7q-.01 1.34-.5 2.5h2.5V7.75a.75.75 0 0 1 1.5 0v13c0 .69-.56 1.25-1.25 1.25h-5.5c-.69 0-1.25-.56-1.25-1.25V19a2 2 0 1 0-4 0v1.75c0 .69-.56 1.25-1.25 1.25h-5.5C2.56 22 2 21.44 2 20.75v-13c0-.41.34-.75.75-.75",
        "school" to "M5 17.75v-3.77l4.06 2.66a5.4 5.4 0 0 0 5.88 0L19 13.98v3.77q0 .25-.15.45l-.01.02-.02.01v.02a3 3 0 0 1-.41.43q-.42.42-1.25.96A9.7 9.7 0 0 1 12 21a9.7 9.7 0 0 1-5.16-1.36 7 7 0 0 1-1.68-1.42v-.01a1 1 0 0 1-.16-.46m17.16-7.62-8.04 5.25a3.9 3.9 0 0 1-4.24 0L3 10.88v5.37a.75.75 0 0 1-1.5 0V10q0-.13.04-.25a.75.75 0 0 1 .3-.88L9.92 3.7a3.9 3.9 0 0 1 4.18 0l8.06 5.17a.75.75 0 0 1 .01 1.26",
        "health" to "M3 2.5a1 1 0 0 0-1 1V9c0 1.74.61 3.26 1.71 4.34.87.86 2.01 1.4 3.29 1.59v.82a6.25 6.25 0 1 0 12.5 0v-.66a3.25 3.25 0 1 0-2 0v.66a4.25 4.25 0 1 1-8.5 0v-.82a6 6 0 0 0 3.29-1.6A6 6 0 0 0 14 9V3.5a1 1 0 0 0-1-1h-2a1 1 0 1 0 0 2h1V9c0 1.26-.44 2.24-1.11 2.91A4 4 0 0 1 8 13c-1.22 0-2.2-.42-2.89-1.09A4 4 0 0 1 4 9V4.5h1a1 1 0 0 0 0-2zm15.5 8.25a1.25 1.25 0 1 1 0 2.5 1.25 1.25 0 0 1 0-2.5",
        "tooth" to "M4.35 4.39c1-.84 2.3-1.39 3.4-1.39q1.29.01 2.1.37c.57.23.96.55 1.26.84l.35.37.03.03q.15.17.26.27.16.13.25.12c.07 0 .13-.01.25-.12l.26-.27.03-.03.35-.37q.44-.46 1.25-.84A5 5 0 0 1 16.25 3c1.1 0 2.4.55 3.4 1.39s1.85 2.08 1.85 3.56c0 .78 0 2.3-1.37 3.94a4 4 0 0 0-.63 1.86 10 10 0 0 1-1.08 4.73c-.62 1.12-1.56 2.02-2.67 2.02q-.55 0-.98-.31a2 2 0 0 1-.58-.74 6 6 0 0 1-.41-1.8l-.09-.8c-.11-1.11-.23-2.26-.63-3.3-.18-.35-.5-.55-.81-.55h-.5c-.31 0-.64.2-.83.58a9 9 0 0 0-.67 3.56l-.03.47a6 6 0 0 1-.33 1.83q-.18.44-.62.77-.46.3-1.02.29c-1.24 0-2.19-.87-2.79-2.04a10.6 10.6 0 0 1-.96-4.7 3.6 3.6 0 0 0-.79-2.05C2.5 10.27 2.5 8.68 2.5 7.97v-.02c0-1.48.85-2.72 1.85-3.56M15.75 6a.75.75 0 0 0 0 1.5c.71 0 1.25.54 1.25 1.25a.75.75 0 0 0 1.5 0C18.5 7.21 17.3 6 15.75 6",
        "hanger" to "M12 4.5a1.5 1.5 0 0 0-1.38.9 1 1 0 0 1-1.83-.8 3.5 3.5 0 1 1 4.7 4.57q-.27.13-.41.29-.1.14-.08.14 0 .06.05.1l7.55 4.18A2.73 2.73 0 0 1 19.27 19H4.74a2.74 2.74 0 0 1-1.37-5.12L9 10.63a1 1 0 0 1 1 1.74L4.37 15.6A.74.74 0 0 0 4.74 17h14.53a.73.73 0 0 0 .35-1.37l-7.54-4.2A2.1 2.1 0 0 1 11 9.6c0-1.2.98-1.93 1.64-2.24A1.5 1.5 0 0 0 12 4.5",
        "leaf" to "M13.5 2a5.5 5.5 0 0 0-4.9 3 7 7 0 0 1 5.49 3.13q.68-.12 1.41-.13h3.48l.02-.5V3.44c0-.8-.65-1.44-1.44-1.44zM8.43 18h-.18a6 6 0 0 1-6-6V7.51c0-.83.68-1.51 1.51-1.51h4.49a6 6 0 0 1 4.8 2.4 7.5 7.5 0 0 0-3.93 3.16L7.53 9.97a.75.75 0 0 0-1.06 1.06l1.96 1.96a7.5 7.5 0 0 0 0 5M9 15.5A6.5 6.5 0 0 1 15.5 9h4.91c.88 0 1.59.71 1.59 1.59v4.91a6.5 6.5 0 0 1-10.54 5.1l-1.18 1.18a.75.75 0 1 1-1.06-1.06l1.18-1.18A6.5 6.5 0 0 1 9 15.5m3.18 4.38 4.6-4.6a.75.75 0 1 0-1.06-1.06l-4.6 4.6q.46.6 1.06 1.06",
        "glasses" to "M7.9 5h.85a.75.75 0 0 1 .1 1.5h-.94a.8.8 0 0 0-.48.17l-.07.07L5.28 9h3.47c1.16 0 2.11.88 2.24 2H13c.13-1.12 1.08-2 2.24-2h3.48l-2.09-2.26a.8.8 0 0 0-.44-.23l-.1-.01h-.85a.75.75 0 0 1-.1-1.5h.94c.57 0 1.11.21 1.52.6l.14.12 3.64 3.95.12.18q.47.59.49 1.4v3.5c0 1.8-1.46 3.25-3.25 3.25h-2.5A3.25 3.25 0 0 1 13 14.75V12.5h-2v2.25C11 16.55 9.54 18 7.75 18h-2.5A3.25 3.25 0 0 1 2 14.75v-3.5c0-.56.2-1.08.55-1.47l.03-.06.05-.05 3.62-3.94c.39-.42.91-.68 1.47-.72zh.84z",
        "light" to "m15.54 19-.3 1.26a2.25 2.25 0 0 1-2.01 1.73l-.17.01h-2.12c-.99 0-1.85-.65-2.14-1.58l-.05-.16L8.46 19zM12 2c4 0 7.25 3.25 7.25 7.25q-.01 3.22-2.77 5.84a.3.3 0 0 0-.07.13l-.52 2.28H8.1l-.52-2.28a.3.3 0 0 0-.07-.13q-2.76-2.63-2.77-5.84C4.75 5.25 8 2 12 2",
        "wrench" to "M16.5 2a5.5 5.5 0 0 0-5.35 6.79l-8.3 8.31a2.87 2.87 0 1 0 4.05 4.06l8.31-8.31a5.51 5.51 0 0 0 6.5-7.1.75.75 0 0 0-1.23-.29l-2.45 2.45c-.3.29-.77.29-1.06 0l-.88-.88a.75.75 0 0 1 0-1.06l2.45-2.45a.75.75 0 0 0-.3-1.24A6 6 0 0 0 16.5 2",
        "star" to "M10.79 3.1c.5-1 1.92-1 2.42 0l2.36 4.78 5.27.77c1.1.16 1.55 1.52.75 2.3l-3.82 3.72.9 5.25a1.35 1.35 0 0 1-1.96 1.42L12 18.86l-4.72 2.48a1.35 1.35 0 0 1-1.96-1.42l.9-5.25-3.81-3.72c-.8-.78-.36-2.14.75-2.3l5.27-.77z",
        "music" to "M20 2.75a.75.75 0 0 0-.97-.72l-10 3a.75.75 0 0 0-.53.72v9.88a3.5 3.5 0 1 0 1.5 2.62v-7.94l8.5-2.55v5.87a3.5 3.5 0 1 0 1.5 2.62z",
        "game" to "M7.82 4.05c.68-.13 1.38-.01 1.97.34l.56.32q.5.3 1.08.3h1.14q.58 0 1.08-.3l.56-.32c.6-.35 1.3-.47 1.97-.34l1.39.26c.86.17 1.6.72 2 1.5 1.6 3.11 2.79 5.64 3.24 7.78.45 2.2.13 4.07-1.35 5.76-.83.96-2.22.77-2.96-.06-.69-.78-1.5-1.7-2.27-2.61-.41-.48-1-.75-1.63-.75H9.4c-.62 0-1.21.27-1.62.75-.78.9-1.59 1.83-2.28 2.6-.74.84-2.13 1.03-2.96.07-1.47-1.7-1.8-3.56-1.34-5.76.44-2.14 1.64-4.67 3.23-7.78a2.9 2.9 0 0 1 2-1.5zM12 8a1 1 0 1 0 0 2 1 1 0 0 0 0-2",
        "camera" to "M13.92 2.5c.8 0 1.54.43 1.94 1.11l.82 1.4h2.07C20.55 5 22 6.45 22 8.24v9.5c0 1.8-1.46 3.25-3.25 3.25H5.25A3.25 3.25 0 0 1 2 17.75v-9.5C2 6.45 3.46 5 5.25 5h2.08l.88-1.42a2.3 2.3 0 0 1 1.91-1.08zM12 8a4.5 4.5 0 1 0 0 9 4.5 4.5 0 0 0 0-9m0 1.5a3 3 0 1 1 0 6 3 3 0 0 1 0-6",
        "laptop" to "M4 6.25C4 5.01 5 4 6.25 4h11.5C18.99 4 20 5 20 6.25v7.5c0 1.24-1 2.25-2.25 2.25H6.25C5.01 16 4 15 4 13.75zM2.75 17.5a.75.75 0 0 0 0 1.5h18.5a.75.75 0 0 0 0-1.5z",
        "sparkle" to "M8.67 15.73q.37.27.83.27a1.4 1.4 0 0 0 1.33-.88l.61-1.86a2.9 2.9 0 0 1 1.82-1.81l1.78-.58a1.44 1.44 0 0 0-.06-2.74l-1.75-.57a2.9 2.9 0 0 1-1.82-1.82l-.58-1.78a1.45 1.45 0 0 0-2.73.02l-.59 1.8a2.9 2.9 0 0 1-1.77 1.78l-1.77.57a1.44 1.44 0 0 0 .01 2.73l1.76.57a2.9 2.9 0 0 1 1.82 1.83l.58 1.77q.15.44.53.7m7.66 5.05q-.29-.2-.4-.55l-.34-1a1.3 1.3 0 0 0-.82-.83l-.99-.32A1.15 1.15 0 0 1 13 17a1.1 1.1 0 0 1 .77-1.08l1-.33a1.3 1.3 0 0 0 .8-.82l.33-.99a1.14 1.14 0 0 1 2.16-.02l.33 1.01a1.3 1.3 0 0 0 .82.82l.99.32a1.14 1.14 0 0 1 .04 2.17l-1.01.33a1.3 1.3 0 0 0-.82.82l-.32.99a1.14 1.14 0 0 1-1.76.56",
        "paw" to "M6.25 5.25c0-1.42 1.03-2.75 2.5-2.75s2.5 1.33 2.5 2.75S10.22 8 8.75 8s-2.5-1.33-2.5-2.75M1 8.75C1 7.33 2.03 6 3.5 6S6 7.33 6 8.75 4.97 11.5 3.5 11.5 1 10.17 1 8.75M12 10a7 7 0 0 0-7 7 3.6 3.6 0 0 0 1.7 3.04c.96.65 2.2.96 3.38.96h3.84c1.18 0 2.42-.31 3.38-.96A3.6 3.6 0 0 0 19 17a7 7 0 0 0-7-7m.75-4.75c0-1.42 1.03-2.75 2.5-2.75s2.5 1.33 2.5 2.75S16.72 8 15.25 8s-2.5-1.33-2.5-2.75M18 8.75C18 7.33 19.03 6 20.5 6S23 7.33 23 8.75s-1.03 2.75-2.5 2.75S18 10.17 18 8.75",
        "plane" to "M21.99 11.95a2 2 0 0 1-2.05 1.99l-4.74-.14-3.45 7.14c-.28.57-.86.94-1.5.94a.93.93 0 0 1-.92-1.04l.86-7.19-3.76-.1-.5 1.33c-.18.51-.66.85-1.2.85a.9.9 0 0 1-.9-.9v-1.48L3 13.18a1.26 1.26 0 0 1 0-2.47l.82-.17V9.07a.9.9 0 0 1 .78-.9h.12c.54 0 1.02.33 1.2.84l.5 1.34 3.75-.1-.85-7.1v-.1c0-.51.4-.93.92-.93.58 0 1.12.3 1.42.8l.08.14 3.4 7.04 4.79-.14a2 2 0 0 1 2.05 1.93z",
        "gym" to "M17.34 3.52a2.45 2.45 0 0 0-3.7.28 2.97 2.97 0 0 0-2.62 5.03l1.24 1.24-1.13 1.13 1.69 1.69 1.13-1.13 1.24 1.25a2.97 2.97 0 0 0 5.03-2.63 2.46 2.46 0 0 0 .28-3.7l-.74-.73.65-.65a1.2 1.2 0 1 0-1.69-1.68l-.64.64zm.43 5.34c-.3.3-.77.3-1.06 0L15.14 7.3a.75.75 0 1 1 1.06-1.06l1.57 1.57c.29.3.29.77 0 1.06M4.62 11.02a2.97 2.97 0 0 1 4.2 0l4.19 4.18a2.97 2.97 0 0 1-2.63 5.02q-.1.16-.24.28c-.95.96-2.5.96-3.46 0l-.74-.74-.66.67a1.2 1.2 0 0 1-1.69-1.68l.67-.67-.74-.74a2.45 2.45 0 0 1 .28-3.7c-.16-.92.11-1.9.82-2.62m3.73 7.26c.3-.29.3-.77 0-1.06l-1.57-1.57a.75.75 0 1 0-1.06 1.06l1.57 1.57c.29.3.76.3 1.06 0",
        "print" to "M18 17.5v1.25c0 1.24-1 2.25-2.25 2.25h-7.5C7.01 21 6 20 6 18.75V17.5H4.25c-1.24 0-2.25-1-2.25-2.25v-6C2 7.45 3.46 6 5.25 6H6v-.75C6 4.01 7 3 8.25 3h7.5C17 3 18 4 18 5.25V6h.75C20.55 6 22 7.46 22 9.25v6c0 1.24-1 2.25-2.24 2.25zm-2.25-4h-7.5a.75.75 0 0 0-.75.75v4.5c0 .41.34.75.75.75h7.5c.41 0 .75-.34.75-.75v-4.5a.75.75 0 0 0-.75-.75m0-9h-7.5a.75.75 0 0 0-.75.75V6h9v-.75a.75.75 0 0 0-.75-.75",
        "bike" to "M13 2a1 1 0 1 0 0 2h1.19l.62 3H9V6a1 1 0 0 0-1-1H5a1 1 0 0 0 0 2h2v.86l-.9 3.16a4.5 4.5 0 1 0 4.9 4.35l4.47-5.21.25 1.2A4.5 4.5 0 1 0 17.7 11l-1.71-8.2A1 1 0 0 0 15 2zm3.14 11.4.38 1.8a1 1 0 0 0 1.96-.4l-.36-1.72a2.5 2.5 0 1 1-1.98.32m-5.83-.3a4.5 4.5 0 0 0-2.21-1.8L8.75 9h5.08zm-2.76.13q.57.27.95.77H7.33zm-2.08 0-.43 1.5A1 1 0 0 0 6 16h2.95a2.5 2.5 0 1 1-3.48-2.78",
        "mail" to "M22 8.6v8.15a3.25 3.25 0 0 1-3.07 3.24l-.18.01H5.25a3.25 3.25 0 0 1-3.24-3.07L2 16.75V8.61l9.65 5.05c.22.12.48.12.7 0zM5.25 4h13.5a3.25 3.25 0 0 1 3.23 2.92L12 12.15 2.02 6.92a3.25 3.25 0 0 1 3.04-2.91zh13.5z",
        "teddy" to "M3.2 10.27a4 4 0 0 1 6.25-4.96 9.2 9.2 0 0 0-6.24 4.96m11.34-4.96A3.99 3.99 0 0 1 21.5 8c0 .84-.26 1.63-.7 2.27a9.2 9.2 0 0 0-6.26-4.96m-7.91 14A7.2 7.2 0 0 1 3.5 13.5C3.5 9.36 7.3 6 12 6s8.5 3.36 8.5 7.5a7.2 7.2 0 0 1-3.13 5.81 5.5 5.5 0 0 0-10.74 0M15 17.14q-.69-.6-1.54-.9c-.17.44-.76.76-1.46.76s-1.3-.32-1.46-.76a4.5 4.5 0 0 0-3 3.65c1.3.7 2.82 1.11 4.46 1.11s3.16-.4 4.46-1.11A4.5 4.5 0 0 0 15 17.14",
        "key" to "M8.95 8.6a6.55 6.55 0 0 1 6.55-6.55c3.6 0 6.55 2.82 6.55 6.45a6.55 6.55 0 0 1-8.1 6.35c-.03.67-.58 1.2-1.25 1.2h-1.75v1.75c0 .69-.56 1.25-1.25 1.25H7.95v1.25c0 .97-.78 1.75-1.75 1.75H3.7c-.97 0-1.75-.78-1.75-1.75v-2.17c0-.73.29-1.43.8-1.95L9 9.95a.3.3 0 0 0 .07-.25 6 6 0 0 1-.11-1.1m9.3-1.6a1.25 1.25 0 1 0-2.5 0 1.25 1.25 0 0 0 2.5 0",
        "drop" to "M11.47 2.22c.3-.3.77-.3 1.06 0 .4.4 2 2.13 3.5 4.36C17.5 8.78 19 11.63 19 14.25c0 2.52-.75 4.48-2.04 5.8A6.8 6.8 0 0 1 12 22a6.8 6.8 0 0 1-4.96-1.94C5.74 18.73 5 16.77 5 14.25c0-2.62 1.5-5.46 2.97-7.67 1.5-2.23 3.1-3.96 3.5-4.36",
        "home" to "M13.45 2.53c-.84-.7-2.06-.7-2.9 0L3.8 8.23c-.5.43-.8 1.05-.8 1.72v9.3c0 .97.78 1.75 1.75 1.75h3c.97 0 1.75-.78 1.75-1.75v-4c0-.68.54-1.23 1.22-1.25h2.56c.68.02 1.22.57 1.22 1.25v4c0 .97.78 1.75 1.75 1.75h3c.97 0 1.75-.78 1.75-1.75v-9.3c0-.67-.3-1.3-.8-1.72z",
        "tag" to "M19.75 2C20.99 2 22 3 22 4.25v5.46c0 .86-.34 1.69-.95 2.3l-8.5 8.5a3.25 3.25 0 0 1-4.6 0L3.5 16.06a3.25 3.25 0 0 1 0-4.6l8.5-8.5a3.3 3.3 0 0 1 2.3-.96zM17 5.5a1.5 1.5 0 1 0 0 3 1.5 1.5 0 0 0 0-3",
        "luggage" to "M8.75 2a.75.75 0 0 0 0 1.5H9V5h-.75A3.25 3.25 0 0 0 5 8.25v9c0 1.35.83 2.51 2 3v1a.75.75 0 0 0 1.5 0v-.75h7v.75a.75.75 0 0 0 1.5 0v-1c1.17-.49 2-1.65 2-3v-9C19 6.45 17.54 5 15.75 5H15V3.5h.25a.75.75 0 0 0 0-1.5zm4.75 1.5V5h-3V3.5zM8 9.75c0-.41.34-.75.75-.75h6.5a.75.75 0 0 1 0 1.5h-6.5A.75.75 0 0 1 8 9.75",
    )
}
