package com.umutk.pulse.extras.maps

import kotlin.math.max
import kotlin.math.sqrt

/**
 * A large hospital of which nobody has a plan: a sensible one is thought up for the ground it covers - a wide glazed hall with the desk, a canteen behind it, a dining hall on the first floor, then theatres, scanners and
 * wards round a block of rooms - and built by [StreetPackIn] of the same rooms and things as the real ones.
 */
internal object StreetClinic {
    const val LEAST = 480f
    private val mix = StreetShapes::mix; private val kept = java.util.concurrent.ConcurrentHashMap<Long, StreetPack.House>()
    val place by lazy { StreetPack.Place("", SWord("Hospital", "Hastane"), SWord("", ""), 0.0, 0.0, 0f, emptyList(), emptyList(), emptyList(), emptyList(), emptyMap(), "", emptyList()) }
    fun of(b: SBuilding): StreetPack.House = kept.getOrPut(b.seed.toLong() shl 20 xor b.area.toLong() * 64 xor b.levels.toLong()) { if (kept.size > 24) kept.clear(); plan(b) }

    private fun w(en: String, tr: String) = SWord(en, tr)
    private fun plan(b: SBuilding): StreetPack.House { val side = sqrt(b.area); val wide = (side * 1.05f).coerceIn(28f, 46f); val deep = (side * .95f).coerceIn(27f, 44f); val levels = max(3, b.levels); val s = b.seed and 0xffff
        val col = 7f; val r = wide - col; val lift0 = 10f; val lift1 = 16f; val back = deep - 11f; val area = listOf(floatArrayOf(0f, 0f, wide, deep)); val mid = wide / 2
        val lines = intArrayOf(0x4A9EC4, 0x3E8C7E, 0xD98A3C, 0x7A6AB8, 0xD87A94, 0x5E9A48)
        /** Rooms one behind the other from [y0] to [y1], each about [each] metres. */
        fun row(x0: Float, x1: Float, y0: Float, y1: Float, side: Char, each: Float, kinds: List<Pair<String, SWord?>>, at: Int): List<StreetPack.Room> { if (y1 - y0 < 3.4f) return emptyList(); val n = max(1, ((y1 - y0) / each).toInt()); return List(n) { i -> val (k, nm) = kinds[(i + at) % kinds.size]; StreetPack.Room(k, x0, y0 + (y1 - y0) * i / n, x1, y0 + (y1 - y0) * (i + 1) / n, side, nm) } }
        val sick = listOf(listOf("exam" to w("Internal medicine", "Dahiliye"), "exam" to w("Children", "Çocuk Hastalıkları"), "eye" to w("Eyes", "Göz"), "exam" to w("Ear, nose, throat", "Kulak Burun Boğaz"), "exam" to w("Heart", "Kardiyoloji"), "tooth" to w("Teeth", "Diş")),
            listOf("theatre" to w("Theatre", "Ameliyathane"), "care" to w("Intensive care", "Yoğun Bakım"), "theatre" to w("Theatre", "Ameliyathane"), "scrub" to null, "care" to w("Intensive care", "Yoğun Bakım"), "store" to null),
            listOf("ward" to null, "ward" to null, "single" to null, "nurse" to w("Nurses", "Hemşire Bankosu"), "ward" to null, "single" to null), listOf("ward" to null, "babies" to w("Newborns", "Yenidoğan"), "single" to null, "ward" to null, "nurse" to w("Nurses", "Hemşire Bankosu"), "gym" to w("Physiotherapy", "Fizik Tedavi")))
        val floors = List(levels) { n -> val c = lines[n % 6]; val rooms = ArrayList<StreetPack.Room>(); val props = ArrayList<StreetPack.Prop>(); val ways = ArrayList<FloatArray>(); val zones = ArrayList<Pair<FloatArray, SWord>>(); val glass = ArrayList<FloatArray>()
            rooms += StreetPack.Room("", 0f, lift0, col, lift1, 'e', null); props += StreetPack.Prop("wall", col + .1f, (lift0 + lift1) / 2, 3, w("Lifts", "Asansörler"), .7f)
            if (n == 0) { glass += floatArrayOf(col, 0f, r, 0f)
                rooms += row(0f, col, 0f, lift0, 'e', 5f, listOf("desk" to w("Admissions", "Hasta Kabul"), "blood" to w("Blood samples", "Kan Alma")), 0); rooms += row(0f, col, lift1, deep, 'e', 5f, listOf("xray" to w("X-ray", "Röntgen"), "scan" to w("Ultrasound", "Ultrason"), "tube" to w("Scanner", "Tomografi"), "exam" to null), 0)
                rooms += row(r, wide, 0f, deep, 'w', 5.2f, listOf("bandage" to w("Emergency", "Acil"), "bays" to w("Emergency observation", "Acil Müşahede"), "exam" to w("Clinic 1", "Poliklinik 1"), "exam" to w("Clinic 2", "Poliklinik 2"), "pharm" to w("Pharmacy", "Eczane"), "wc" to w("Women's WC", "Kadın WC"), "wc" to w("Men's WC", "Erkek WC")), 0)
                rooms += StreetPack.Room("canteen", col + 3f, back, r - 3f, deep, 's', w("Canteen", "Kantin"))
                props += StreetPack.Prop("reception", mid, 9.4f, 0, w("Information", "Danışma"), if (wide > 36f) 4.6f else 3.4f); props += StreetPack.Prop("wcs", r - 2f, 12.6f, 1, null, 0f); props += StreetPack.Prop("ticket", mid + 4.6f, 5f, 0, null, 0f); props += StreetPack.Prop("atm", r - .5f, 1.6f, 1, null, 0f); props += StreetPack.Prop("wheels", col + 1f, 1.8f, 0, null, 0f)
                var y = 17f; while (y < back - 3f) { for (a in if (wide > 34f) floatArrayOf(-4.5f, 4.5f) else floatArrayOf(2.6f)) props += StreetPack.Prop("seats", mid + a, y, if ((y * 10).toInt() % 2 == 0) 0 else 2, null, 5f); y += 2.3f }
                props += StreetPack.Prop("plant", col + .8f, 8.8f, 0, null, 0f); props += StreetPack.Prop("plant", r - .8f, 9.6f, 0, null, 0f); props += StreetPack.Prop("vending", col + 1.2f, back - .5f, 0, null, 0f)
                ways += floatArrayOf(mid - 1.6f, 2f, col + 1.6f, 13f, col + 1.6f, back - 1.6f); ways += floatArrayOf(mid + 1.6f, 2f, r - 1.6f, 12f, r - 1.6f, back - 1.6f); zones += floatArrayOf(col, 0f, r, back) to w("Entrance hall", "Giriş Holü")
            } else if (n == 1) { val k = sick[0]; rooms += row(0f, col, 0f, lift0, 'e', 5f, k, 0); rooms += row(0f, col, lift1, deep, 'e', 5f, k, 2); rooms += row(r, wide, 0f, deep, 'w', 5f, k, 3)
                rooms += StreetPack.Room("dining", col + 2.6f, deep - 14f, r - 2.6f, deep, 's', w("Dining hall", "Yemekhane")); props += StreetPack.Prop("desk0", 0f, 0f, 0, null, 0f)
                var y = 4.4f; while (y < deep - 18f) { for (a in if (wide > 34f) floatArrayOf(-4.5f, 4.5f) else floatArrayOf(0f)) props += StreetPack.Prop("seats", mid + a, y, 0, null, 5f); y += 2.6f }; props += StreetPack.Prop("sofa", mid, 1.2f, 2, null, 0f); props += StreetPack.Prop("plant", mid + 3f, 1.2f, 0, null, 0f)
                ways += floatArrayOf(col + 1.4f, 2f, col + 1.4f, deep - 16f, r - 1.4f, deep - 16f, r - 1.4f, 2f); zones += floatArrayOf(col, 0f, r, deep) to w("Clinics", "Poliklinikler")
            } else { val k = sick[1 + (n - 2) % 3]; rooms += row(0f, col, 0f, lift0, 'e', 5f, k, n); rooms += row(0f, col, lift1, deep, 'e', 5f, k, n + 2); rooms += row(r, wide, 0f, deep, 'w', 5.2f, k, n + 3)
                // the block in the middle, back to back where there is room for it
                val a = col + 3f; val e = r - 3f; if (e - a > 9f) { rooms += row(a, mid, 4.4f, deep - 3f, 'w', 5.2f, k, n + 1); rooms += row(mid, e, 4.4f, deep - 3f, 'e', 5.2f, k, n + 4) } else if (e - a > 4.4f) rooms += row(a, e, 4.4f, deep - 3f, 'w', 5.2f, k, n + 1)
                props += StreetPack.Prop("seats", mid, 1.1f, 2, null, 5f); props += StreetPack.Prop("plant", mid + 3f, 1.1f, 0, null, 0f); props += StreetPack.Prop("stretcher", r - .7f, 3f, 1, null, 0f)
                ways += floatArrayOf(col + 1.5f, 2.4f, col + 1.5f, deep - 1.5f, r - 1.5f, deep - 1.5f, r - 1.5f, 2.4f); val nm = when (1 + (n - 2) % 3) { 1 -> w("Theatres", "Ameliyathane Katı"); 2 -> w("Wards", "Servisler"); else -> w("Mothers and children", "Kadın Doğum ve Çocuk") }; zones += floatArrayOf(col, 0f, r, deep) to nm }
            props.removeAll { it.kind == "desk0" }
            val name = if (n == 0) w("Ground floor", "Zemin kat") else w("Floor $n", "$n. kat")
            StreetPack.Floor(name, if (n == 0) com.umutk.pulse.tr("G", "Z") else "$n", c, intArrayOf(0xEEF4F4, 0xE8F0EC, 0xF3EEE4, 0xE8ECF4)[(s + n) % 4], 0xD0D8DA, if (n == 0) 3.6f else 3.1f, area, rooms, props, ways, emptyList(), zones, emptyList(), glass, emptyList()) }
        val gate = SGate(mid, 0f, 0f, -1f, 3.6f, 0, mid, 0f, w("Exit", "Çıkış"), false)
        return StreetPack.House("clinic$s", w("Hospital", "Hastane"), "hospital", 0.0, 0.0, 0.0, levels, b.height, floatArrayOf(), 0f, 0f, wide, deep, 0, emptyList(), emptyList(), listOf(gate), listOf(floatArrayOf(col + .05f, 11.6f, 1f, 0f), floatArrayOf(col + .05f, 14.4f, 1f, 0f)), floors, true, emptyList(), "") }

    /** Before the way in: sliding doors of glass with light behind them, a roof on posts for those who are driven up, a green cross over it. */
    fun porch(o: StreetProps, d: SDoor) { val k = SKit(o.m, null, d.x, d.y, -d.ny, d.nx); val l = d.w + 1.6f
        k.box(0f, -.06f, l, .12f, 0f, 2.95f, 0xE9EDEE, K.PANEL); k.face(-d.w / 2, d.w / 2, -.13f, .04f, 2.5f, 0x5E7F8C, K.GLASS); for (i in 0..4) k.box(-d.w / 2 + d.w * i / 4, -.14f, .06f, .05f, .02f, 2.55f, 0x3A4248, K.PANEL); k.box(0f, -.15f, d.w, .05f, 2.5f, 2.6f, 0x3A4248, K.PANEL)
        val out = 3.4f; k.box(0f, -out / 2, l + 1.8f, out, 3.05f, 3.3f, 0xF1F3F2, K.PANEL); k.box(0f, -out - .02f, l + 1.8f, .06f, 3f, 3.36f, 0x1E7FA8, K.PANEL); for (g in floatArrayOf(-1f, 1f)) k.rod(g * (l / 2 + .5f), -out + .3f, 0f, .07f, 3.05f, .07f, 0xC4CCD0, K.PANEL, 10); for (g in floatArrayOf(-1.2f, 0f, 1.2f)) k.box(g, -out / 2, .7f, .18f, 3.03f, 3.05f, 0xFFFFFF, K.GLOW)
        val c = k.at(-l / 2 - .2f, -out + .1f); c.box(0f, 0f, 1f, .12f, 3.4f, 4.4f, 0xFFFFFF, K.PANEL); c.box(0f, -.07f, .24f, .03f, 3.52f, 4.28f, 0xD8322E, K.GLOW); c.box(0f, -.07f, .76f, .03f, 3.78f, 4.02f, 0xD8322E, K.GLOW); k.top(-d.w / 2, d.w / 2, -out + .2f, -.3f, .02f, 0x3E4246, K.EARTH) }
}
