package com.umutk.pulse.extras.maps

/**
 * What the player wears and looks like: the shirt and its pattern, the trousers, the skin (0 fair to 1 dark) and the hair (0 as it is, else 0.05 black to 1 fair).
 * The rest, below 0 where it is as the body [StreetPeople] has it: [cut] of the clothes, [hairdo], [beard], [hat], [glass]es, [bag], colour of the shoes [shoe], of the
 * [eyes] and of the hair [tone], whose [face] it is; [tall] is how tall one is against the others, [weight] and [muscle] how stout and how strong.
 */
internal data class SWear(val top: Int = 0x2F5D9E, val low: Int = 0x2A2E38, val print: Int = 0, val skin: Float = 0f, val hair: Float = 0f, val cut: Int = -1, val hairdo: Int = -1, val beard: Int = -1, val hat: Int = -1, val glass: Int = -1, val bag: Int = -1, val shoe: Int = -1, val eyes: Int = -1, val face: Int = -1, val tone: Int = -1, val tall: Float = 1f, val legs: Int = -1, val boots: Int = -1, val neck: Int = -1, val paint: Int = -1, val gem: Int = -1, val weight: Float = 0f, val muscle: Float = 0f, /** What is woven into the trousers or the skirt. */ val weave: Int = 0, /** On the breast: 1 lace at the neck, 2 a band of lace, 3 and up a picture (heart, star, moon, flower, bolt, ring, letters). */ val trim: Int = 0, /** 1 for a face and hands after a real person's, 0 for the drawn ones. */ val real: Int = 0, /** Set for one of the modelled bodies: then all that is worn is told there. */ val doll: SDoll? = null) {
    fun text() = "$top,$low,$print,$skin,$hair,$cut,$hairdo,$beard,$hat,$glass,$bag,$shoe,$eyes,$face,$tone,$tall,$legs,$boots,$neck,$paint,$gem,$weight,$muscle,$weave,$trim,$real" + (doll?.let { "," + it.text() } ?: "")
    /** What the body is built from; colours that are laid on while drawing are not in it. */
    val form get() = "$cut,$hairdo,$beard,$hat,$glass,$bag,$shoe,$eyes,$face,$tone,$legs,$boots,$neck,$paint,$gem,$trim,$real,${doll?.text()}"
    /** What is not chosen here is as [o] has it. */
    fun over(o: SWear) = SWear(top, low, print, skin, hair, or(cut, o.cut), or(hairdo, o.hairdo), or(beard, o.beard), or(hat, o.hat), or(glass, o.glass), or(bag, o.bag), or(shoe, o.shoe), or(eyes, o.eyes), or(face, o.face), or(tone, o.tone), tall, or(legs, o.legs), or(boots, o.boots), or(neck, o.neck), or(paint, o.paint), or(gem, o.gem), weight, muscle, weave, or(trim, o.trim), real, doll)
    private fun or(a: Int, b: Int) = if (a >= 0) a else b
    companion object {
        fun read(s: String): SWear { val p = s.split(','); if (p.size < 5) return SWear(); return runCatching { fun n(i: Int, m: Int): Int { return (p.getOrNull(i)?.toIntOrNull() ?: -1).coerceIn(-1, m) }
            SWear(p[0].toInt() and 0xFFFFFF, p[1].toInt() and 0xFFFFFF, p[2].toInt().coerceIn(0, PRINTS - 1), p[3].toFloat().coerceIn(0f, 1f), p[4].toFloat().coerceIn(0f, 1f), n(5, CUTS - 1), n(6, HAIRDOS - 1), n(7, BEARDS - 1), n(8, HATS - 1), n(9, GLASSES - 1), n(10, BAGS - 1), n(11, 0xFFFFFF), n(12, 0xFFFFFF), n(13, StreetPeople.SHOWN - 1), n(14, 0xFFFFFF), (p.getOrNull(15)?.toFloatOrNull() ?: 1f).coerceIn(.86f, 1.12f), n(16, LEGS - 1), n(17, BOOTS - 1), n(18, NECKS - 1), n(19, PAINTS - 1), n(20, GEMS - 1), (p.getOrNull(21)?.toFloatOrNull() ?: 0f).coerceIn(-.6f, 1f), (p.getOrNull(22)?.toFloatOrNull() ?: 0f).coerceIn(0f, 1f), n(23, WEAVES - 1).coerceAtLeast(0), n(24, TRIMS - 1).coerceAtLeast(0), n(25, 1).coerceAtLeast(0), SDoll.read(p.getOrNull(26))) }.getOrDefault(SWear()) }
        /** T-shirt, shirt, hoodie, suit, coat, dress, jumper, vest, cardigan, a top without sleeves, a thin dress, a quilted jacket, a parka, a fur coat, a roll-neck, a laced bodice, a long gothic gown, a short jacket worn open, a trench coat, a knitted vest over a blouse, a long coat and a quilted vest worn open, a wide jumper, a fitted top, a short top, one with bare shoulders, a big open cardigan, a short frilled dress, a shirt with a tie, a dress with a wide frilled collar, a college jacket, an open overshirt, a V-necked top with a buckled corset and lace gloves, a bodice with sleeves and a collar of lace, a slip top edged with lace, a silk corset with a bow, a zipped jacket over a cable-knit pullover. */ const val CUTS = 37
        /** As StreetPeople numbers them, 14 for none at all, 15 two tails, 16 long and straight with a fringe, 17 long waves, 18 down to the waist. */ const val HAIRDOS = 19
        /** Trousers, a short skirt, a skirt over tights, shorts, a long skirt, a frilled one over striped tights, wide trousers, a short skirt with long socks, trousers with thigh pockets, a striped skirt with white socks, a skirt with braces over pale tights, trousers gathered at the ankle, a tiered skirt, a kilt with buckles. */ const val LEGS = 14
        /** Shoes, ankle boots, high boots, lined ones, thick-soled ones with buckles, high ones on a platform, canvas shoes, running shoes, thick trainers, loafers, lace-ups, flats, strapped shoes, pumps, sandals, sliders, elastic-sided boots, work boots, clogs, cowboy boots. */ const val BOOTS = 20
        /** Closed, open, open with a band round the neck, closed with one. */ const val NECKS = 4
        /** None, red lips, dark ones and dark eyes, black lips and drawn-out eyes, the same with marks under the eyes. */ const val PAINTS = 5
        /** None, a moustache, a full one, a short one. */ const val BEARDS = 4
        /** None, a cap, a flat cap, headphones, a knitted cap, a sun hat, and on as StreetPeople has them. */ const val HATS = 19
        /** None, thin round ones, dark ones. */ const val GLASSES = 11
        /** None, on the back, over the shoulder, and on. */ const val BAGS = 13
        /** Chains, rings, a watch and the like. */ const val GEMS = 19
        /** Plain, stripes, checks, a band, pinstripes, dots, other shoulders, a print, patches, tartan. */ const val PRINTS = 10
        /** Plain, tartan, washed denim, pinstripes, camouflage, corduroy, small flowers. */ const val WEAVES = 7; const val TRIMS = 10
        val TOPS = intArrayOf(0x2F5D9E, 0xE8E6E0, 0x1E2022, 0xB03030, 0x2E7A4A, 0xE0A030, 0x7A4A94, 0xD87A9A, 0x5AA8B8, 0x8A6A4A, 0x6E7478, 0xE86A30, 0x1F2F52, 0x5A1F2A, 0xC9B48E, 0x8FA88A, 0x7C4C2A, 0x1B1A20)
        val LOWS = intArrayOf(0x2A2E38, 0x3A5478, 0x15171A, 0x8A7A5E, 0x5A5E62, 0x4A5A3A, 0x6A3A34, 0xD8D2C4, 0x6F8FB4, 0x3A2C24, 0x2F4870, 0x18171C)
        val SKINS = floatArrayOf(0f, .12f, .3f, .5f, .72f, .95f)
        val TONES = intArrayOf(-1, 0x14100E, 0x2A1C14, 0x4A2E1C, 0x6E4426, 0x9A6A38, 0xC9A060, 0xE2CB98, 0x8A3A1C, 0x8E8A86, 0xD8D5D0, 0x7A2A4A, 0xD06A9A, 0x7A4AA8, 0x2E4E86, 0x2E6A58, 0xE9E2D8)
        val SHOES = intArrayOf(-1, 0xF0EEE9, 0x1C1917, 0x4A3222, 0x9A6A44, 0xB03A3A, 0x2E4E86, 0x3E6A4A, 0xE0B040, 0xD98AA4)
        val EYES = intArrayOf(-1, 0x3A2414, 0x6E4A24, 0x9A7434, 0x5E7848, 0x6E8290, 0x4A7AA8, 0x6A7074)
    }
}
