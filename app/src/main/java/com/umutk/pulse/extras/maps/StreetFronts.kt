package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Fifty fronts of the old apartment quarters (Beşiktaş, Beyoğlu, Nişantaşı, Kadıköy, Balat): every one a set of parts (the stone below, a bay that leans out,
 * what frames the windows, balconies, corners, the top) in its own colours. Houses that stand in a row can be one terrace, and a long wall is several houses joined.
 */
internal object StreetFronts {
    /**
     * One design. [stone] the ground floor: 0 as the wall, 1 cut stone, 2 marble, 3 granite, 4 brick, 5 painted, 6 stone in deep bands.
     * [bay]: 0 none, 1 a box in the middle, 2 with slanted sides, 3 one at each end, 4 on one side, 5 all the upper floors lean out, 6 round.
     * [frame]: 0 none, 1 plain, 2 with a gable, 3 a segment, 4 a round head with its keystone, 5 shutters, 6 a brick arch, 7 a hood, 8 in steps.
     * [balcony]: 0 none, 1 iron at every window, 2 in the middle, 3 along the whole first floor, 5 of concrete on one side.
     * [top]: 0 plain, 1 with teeth, 2 on brackets, 3 a balustrade, 4 a gable, 5 a stepped or round attic, 6 a steep slate roof with windows.
     * [edge]: 0 none, 1 stones at the corners, 2 pilasters at the ends, 3 between all windows, 4 a band at every floor.
     */
    class Design(val name: String, val walls: IntArray, val trim: Int, val stone: Int, val bay: Int, val frame: Int, val balcony: Int, val top: Int, val edge: Int, val window: Int, val skin: Int, val cell: Float)

    private const val SOURCE = """Akaretler terrace|C9B79A,D3C3A6|EFE7D6|1|0|2|0|1|2|2|0|2.3
Pera grey|B9BAB6,A9ACAC|E3E0D8|6|2|2|1|2|4|2|0|2.2
Galata stone|B7A88F,A99B84|D8CDB6|1|0|4|1|1|1|2|2|2.3
Cihangir cream|EADFC4,E3D3B0|F6F1E4|1|1|1|0|2|2|2|0|2.4
Cihangir rose|D9A79B,CF9388|F1E6DC|5|2|1|2|1|4|2|0|2.3
Nişantaşı pearl|E6E3DB,DAD8D2|F7F5EF|2|6|7|1|3|3|2|0|2.4
Teşvikiye palace|DFD6C2,D5CAB2|F5F0E3|6|3|2|3|3|2|2|0|2.4
Maçka deco|E2D9C6,CFC6B4|8C7A62|3|6|8|0|5|4|1|0|2.8
Beşiktaş ochre|D9B06A,CFA45C|F1E5C8|1|1|1|0|2|4|2|0|2.3
Beşiktaş brick|9C5A44,8E4F3C|E2D8C6|1|0|6|2|1|2|0|1|2.6
Akaretler brick|A8634B,97573F|EDE4D2|6|0|2|0|3|1|2|1|2.2
Serencebey green|A9B79C,98A98C|EFEBDD|5|1|5|0|2|4|2|0|2.3
Yıldız timber|8C6A50,765842|D9CDB8|1|1|1|0|2|2|2|3|2.0
Balat red|B4553F,A64A38|EBD9BE|1|5|1|0|2|0|2|0|2.0
Balat blue|7F9DB3,6E8DA6|EEE9DC|5|1|5|0|0|4|2|0|2.0
Balat yellow|E0BE62,D4AF52|F4ECD6|1|2|1|0|2|0|2|0|2.0
Fener stone|A79A86,B3A78F|D9CFBB|1|5|4|0|1|1|2|2|2.1
Kuzguncuk mint|A8C9BB,97BCAD|F6F4EA|0|1|5|0|2|2|2|3|2.0
Kuzguncuk lilac|B9A9C6,AA99B9|F3F0EA|5|1|1|2|2|2|2|3|2.0
Kuzguncuk coral|DE9C84,D28C74|F6EFE4|1|2|5|0|0|4|2|0|2.1
Moda villa|E9E2D2,DDD3BF|B98F5E|2|6|7|2|4|4|2|0|2.5
Moda brick|A5573E,964C35|F0E7D8|2|3|1|0|5|4|1|1|2.7
Yeldeğirmeni|C7A27C,B9946E|E9DEC8|1|4|2|1|1|4|2|0|2.3
Kadıköy thirties|D8D2C4,C9C3B6|7D7568|3|6|0|0|0|4|1|0|2.8
Kadıköy forties|CDBFA6,BFB198|F0EADC|3|4|1|5|0|0|0|0|2.9
Talimhane grey|9FA3A3,8F9494|DAD9D4|3|2|8|0|5|3|1|0|2.6
Ayaspaşa deco|E8DDC8,DCD0B9|6F6252|2|3|8|0|5|3|1|0|2.7
Gümüşsuyu|D6CBB5,CABFA8|F3EEDF|6|2|2|1|6|2|2|0|2.3
İstiklal grand|D7CDB9,C6BBA6|F2ECDD|2|0|4|3|3|3|2|0|2.4
Paris|D9D0BD,CDC4B1|EFE9DB|6|0|7|1|6|4|2|2|2.2
Art nouveau|DCE0CB,C9CFB6|8BA07C|1|6|4|2|5|2|2|0|2.4
Botter|B8B09E,CBC3B0|E9E3D3|2|2|4|1|5|3|2|2|2.4
Levantine ivory|EFE8D6,E7DEC8|C7A874|1|0|5|1|1|1|2|0|2.4
Levantine pink|E2B7A8,D8A898|FAF3EA|6|2|2|1|4|2|2|0|2.3
Greek house|E8E1D0,D3C5A8|8A3B2E|1|5|2|0|4|2|2|2|2.0
Armenian stone|C2B193,B5A485|EADFC8|1|1|3|0|1|1|2|2|2.2
Bosphorus white|F1EFE8,E9E7E0|C8C4B8|2|3|7|3|2|2|2|0|2.4
Ortaköy|C98E72,BE8166|F2E8DA|1|2|3|1|1|4|2|0|2.2
Arnavutköy|E9E5D8,D7DFE0|9DB2BA|0|3|1|1|4|2|2|3|2.1
Bebek|B7C7CC,A6B9C0|FAF8F2|2|6|1|3|3|0|2|0|2.4
Şişli forties|C6B8A0,B8AA93|E8E1D1|3|1|0|2|0|4|0|0|2.8
Kurtuluş|C9A98C,BC9A7C|EFE5D4|4|1|1|0|1|4|2|0|2.3
Pangaltı|A7AFA8,98A19A|E7E6DC|1|4|3|2|2|4|2|0|2.3
Harbiye|DDD3C3,D0C5B3|A8957A|3|5|8|0|0|4|1|0|2.8
Sixties mosaic|A9BDB8,C4B9A2|F0EDE4|3|5|0|5|0|4|1|0|3.0
Sixties tile|7FA0A0,B07F5C|ECE8DC|3|0|0|5|0|3|1|1|3.0
Seventies|D9D6CC,CCC7BA|7B5B45|5|5|0|5|0|0|0|0|3.0
Han of the traders|B9A488,A99478|E0D3BA|1|0|6|0|1|1|2|2|2.5
Şehzadebaşı|CDBB98,C0AD89|6A4F3A|1|1|1|0|2|2|2|3|2.0
Vakıf han|D5C8AE,C9BB9F|3F7F86|2|4|4|2|2|3|2|2|2.5
London stock brick|A08A66,8F7A59|E9E4D8|5|0|6|0|0|4|2|1|2.3
London sooty brick|6E6252,7A6A56|E9E6DE|5|0|6|0|1|0|2|1|2.2
London red mansion|9A4A38,8C4232|EADFCB|4|2|3|0|4|4|2|1|2.5
London gothic red|A3513A,94452F|E6D6B8|1|3|4|0|4|3|2|1|2.4
Regency stucco|F0EBDD,E8E1CF|FAF8F1|6|6|1|3|3|2|2|0|2.5
Georgian white|EFECE4,DDD8CB|F8F6F0|5|0|1|1|1|0|2|0|2.3
Portland stone|D9D5C8,CBC6B8|EAE7DD|6|0|7|0|3|3|2|0|2.5
Portland arcade|D3CEBF,C4BEAD|E9E5D9|1|2|4|2|5|2|2|0|2.6
London arts brick|8E5540,A5694A|DCCFB2|1|1|3|0|4|4|2|1|2.4
Soho painted|3E4A52,5A4A44|E6E2D8|5|0|1|0|1|0|2|0|2.1
Haussmann cream|DDD3BD,D3C8B0|EEE8DA|6|0|7|3|6|4|2|0|2.1
Haussmann grey|CFCABD,C2BDB0|E6E2D8|6|0|1|1|6|1|2|0|2.1
Haussmann corner|E0D7C4,D5CBB5|F1ECE0|1|6|4|3|6|3|2|0|2.2
Faubourg plaster|E6DECB,D8CEB8|F3EFE4|5|0|5|0|6|0|2|0|2.0
Paris brick|B07A58,A56E4E|EADFC8|1|0|3|1|6|4|2|1|2.2
Belle époque|D6CCB6,CBC0A8|F0EADB|6|6|4|2|6|2|2|0|2.3
Vienna yellow|E2C98A,D8BD7C|F5EEDC|6|0|2|0|2|4|2|0|2.4
Vienna white|E9E5DA,DAD5C8|F7F4EC|6|3|4|2|3|3|2|0|2.4
Prague green|B4BFA0,A3B08E|F0ECDD|1|1|2|0|5|4|2|0|2.3
Prague rose|D8A898,CC9A88|F4EADF|1|0|1|0|5|2|2|0|2.3
Amsterdam brick|6B3E30,7C4A38|EDE8DC|5|0|1|0|5|0|2|1|1.9
Amsterdam black|2F2C2A,3B3734|EFECE4|5|0|1|0|4|0|2|1|1.9
Rome ochre|CF9A5E,C58C50|EADBBE|6|0|2|0|2|1|2|0|2.6
Rome red|B9694A,AE5E42|E9D8BC|1|0|5|0|2|1|2|0|2.6
Lisbon tile|8FB2C4,C9D3C4|F3F0E6|1|0|1|1|1|4|2|0|2.1
Ensanche|D8C6A6,C9B592|EFE6D2|1|3|7|1|3|1|2|0|2.3
New York brownstone|6E4A3A,7A5443,5F4034|54382C|1|0|7|0|2|1|2|2|2.0
New York brick row|8E4A38,9C5542|D9CDB8|1|0|1|0|2|0|2|1|2.0
New York tenement|A5694E,8A5240,B98A62|D8C8A8|5|0|6|1|2|4|2|1|2.1
SoHo cast iron|E4DFD2,C9CBC6,D8CFBC|F2EEE2|5|0|4|0|2|3|2|0|2.3
New York limestone|CFC6B2,C2B8A2|E8E0CC|6|0|3|0|3|1|2|2|2.2
New York loft|9A5A44,7E4A3A|C9BFA8|3|0|3|0|1|4|2|1|2.9
San Francisco gable|BFD4D0,E8C9B0,C9B8D8,E9E2B8|FAF8F2|5|2|2|0|4|1|2|0|2.1
San Francisco bays|E6E0D2,D4DCE0,EFD9C0|FAF8F2|5|2|1|0|2|0|2|0|2.2
Boulevard cream|E3D9C1,DACFB5|F2ECDF|6|0|7|3|6|4|2|0|2.1
Boulevard pearl|D9D5CA,CDC9BE|EDEAE2|6|0|2|3|6|2|2|0|2.2
Boulevard corner|E6DDC9,D6CBB4|F3EEE2|1|6|4|3|6|3|2|0|2.3
Rivoli arches|DCCFB3,D3C5A7|EDE4D0|1|0|1|3|6|4|0|0|2.0
Marais townhouse|CBBC9E,D5C9AF|E8DFCB|1|0|5|0|6|1|2|2|2.4
Marais plaster|EFE7D4,E2D6BC,DCCDB0|F5F0E3|5|0|0|0|6|0|2|0|2.1
Marais brick and stone|A65F48,97543F|EADFC8|1|0|3|0|6|1|2|1|2.5
Montmartre white|F0EBDF,E9E1CF|D8CCB4|5|0|5|0|0|0|2|0|2.2
Montmartre rose|E3B8A4,DDAE9A|F3E8DA|5|0|5|0|6|0|2|0|2.1
Montmartre green|B9C7B0,A9BAA4|F0EBDD|5|0|1|1|6|4|2|0|2.0
Latin quarter|D8C8A6,CBBA97|EFE6D2|1|0|1|1|6|0|2|0|1.9
Saint-Germain|E9E1CE,DED4BD|F6F1E6|2|0|7|1|6|4|2|0|2.2
Butte brick|B4694C,A65D43|E9DCC2|4|2|6|0|6|4|2|1|2.4
Bastille|C9B08A,BFA57F|EADFC6|5|0|0|0|6|0|2|0|2.3
Guimard|D3CDB4,BFC3A6|8E9A7C|1|6|4|2|6|2|2|2|2.3
Lavirotte|C8A98A,B99A7C|7C9A92|1|2|3|2|6|2|2|1|2.4
Passy|E8E0CF,D6CEBC|FAF6EC|2|2|2|3|6|3|2|0|2.4
Étoile|DFD6C6,D3C9B7|F4EFE4|6|3|7|3|6|3|2|0|2.3
Thirties terrace|E7E3D8,D9D3C5|B9B2A2|3|3|0|5|5|4|1|0|2.8
Red estate|A85A40,9A4F38|DCCDB2|3|1|6|2|4|4|1|1|2.6
Studio glass|DDD7C9,CFC8B8|5F6468|3|0|8|0|5|3|1|0|3.0
Passage|D1C2A4,C5B595|4E5F58|1|0|4|0|6|1|2|0|2.2
Canal|BFB39A,CFC4AD|E9E1D0|4|0|6|0|0|0|2|2|2.4
Grey zinc|C9C8C2,BDBDB7|E3E1DA|6|0|1|1|6|1|2|0|2.0
Vosges arcade|B0604A,A2553F|EFE5CF|1|0|2|1|6|4|2|1|2.6
Opéra grand|E6DEC9,DBD2BA|F8F3E6|2|6|4|3|6|3|3|0|2.5
Réaumur iron|6C7F78,5E7079|D9D3C2|3|6|0|2|5|3|1|0|3.1
Montparnasse studio|C6B79C,B8A88C|4A4E52|4|1|8|0|6|3|1|1|3.0
Pigalle red|B5483A,8F3A3A,2F4A4A|EADFC6|5|2|5|1|6|0|2|0|2.0
Île Saint-Louis|D6CBB2,CABD9F|EDE6D4|6|0|3|2|6|1|2|2|2.7
Auteuil tile|9FB3A2,B8C2A8,C8B48E|5F7F78|1|4|6|2|6|2|2|1|2.4
Belleville patchwork|D9C6A2,C7A98C,B7B9A8,E6D9C2|EFE8DA|4|0|1|1|0|0|0|0|2.2"""
    val ALL: List<Design> by lazy { SOURCE.lines().map { l -> val p = l.split('|'); val n = { i: Int -> p[i].toInt() }; Design(p[0], p[1].split(',').map { it.toInt(16) }.toIntArray(), p[2].toInt(16), n(3), n(4), n(5), n(6), n(7), n(8), n(9), n(10), p[11].toFloat()) } }

    /** How many of them are Istanbul's; the others belong to old towns elsewhere. */
    const val HOME = 50
    /** Where those of Paris begin: thirty-two of them. */
    const val PARIS = 84
    /** Where fronts like these stand from corner to corner: 2 tall apartment houses, 1 lower and older ones, 0 elsewhere. */
    fun quarter(lat: Double, lon: Double): Int = when {
        lat in 41.0215..41.0630 && lon in 28.9660..29.0130 -> 2
        lat in 40.9740..41.0010 && lon in 29.0180..29.0400 -> 2
        lat in 38.4180..38.4460 && lon in 27.1280..27.1520 -> 2
        lat in 41.0000..41.0420 && lon in 28.9330..28.9850 -> 1
        lat in 41.0130..41.0500 && lon in 29.0080..29.0500 -> 1
        lat in 41.0440..41.0860 && lon in 29.0130..29.0480 -> 1
        else -> if (town(lat, lon) != null) 2 else 0 }
    /** An old town elsewhere: its middle, how far it goes (km) and the designs, from and to, its houses have. */
    private class Town(val lat: Double, val lon: Double, val km: Double, val from: Int, val to: Int)
    private val TOWNS = listOf(Town(51.5125, -.128, 6.5, 50, 59), Town(48.8600, 2.342, 6.8, 84, 115), Town(48.2085, 16.371, 4.0, 66, 69), Town(50.0850, 14.424, 3.5, 66, 69), Town(47.4985, 19.060, 3.5, 66, 69), Town(52.5250, 13.410, 4.5, 66, 69), Town(48.1380, 11.575, 2.5, 66, 69), Town(50.0610, 19.938, 2.0, 66, 69),
        Town(52.3715, 4.893, 3.0, 70, 71), Town(50.8470, 4.353, 2.5, 60, 65), Town(41.8980, 12.480, 3.5, 72, 73), Town(43.7700, 11.255, 2.0, 72, 73), Town(45.4650, 9.190, 3.0, 72, 75), Town(38.7140, -9.139, 2.5, 74, 75), Town(41.3900, 2.166, 3.5, 74, 75), Town(40.4170, -3.703, 3.0, 72, 75),
        Town(55.9500, -3.195, 2.5, 55, 58), Town(53.3440, -6.262, 2.5, 50, 55), Town(53.4800, -2.243, 1.8, 50, 58), Town(45.7600, 4.835, 2.0, 60, 65), Town(43.2960, 5.375, 2.0, 60, 65), Town(55.6800, 12.575, 2.5, 66, 71), Town(59.3260, 18.070, 2.5, 66, 69), Town(37.9750, 23.728, 1.5, 72, 74),
        Town(40.7330, -73.990, 4.2, 76, 81), Town(40.7860, -73.968, 3.6, 76, 81), Town(40.6820, -73.975, 3.6, 76, 80), Town(42.3530, -71.072, 2.5, 76, 80), Town(39.9500, -75.160, 2.5, 76, 80), Town(41.8900, -87.632, 3.0, 78, 81), Town(38.9080, -77.035, 3.0, 76, 80), Town(37.7830, -122.425, 5.0, 82, 83),
        Town(-34.6030, -58.386, 4.0, 60, 65), Town(59.9340, 30.330, 4.5, 66, 69), Town(55.7540, 37.618, 2.5, 66, 69), Town(50.4500, 30.523, 2.5, 66, 69), Town(44.4380, 26.098, 2.0, 60, 65), Town(43.6050, 1.444, 1.8, 63, 65), Town(44.8400, -.576, 2.0, 60, 63), Town(48.5830, 7.748, 1.6, 66, 69), Town(41.1490, -8.611, 1.6, 74, 74), Town(40.8500, 14.255, 2.2, 72, 73), Town(45.4370, 12.336, 1.8, 72, 73), Town(51.2190, 4.402, 1.8, 70, 71))
    private fun town(lat: Double, lon: Double): Town? = TOWNS.firstOrNull { val y = (lat - it.lat) * 110.5; val x = (lon - it.lon) * 111.3 * kotlin.math.cos(Math.toRadians(lat)); x * x + y * y < it.km * it.km }
    fun abroad(lat: Double, lon: Double) = town(lat, lon) != null
    /** A number for the house whose middle stands there: the same in the walk through the streets and on the map, so both build it alike. */
    fun seed(lat: Double, lon: Double): Int = StreetShapes.mix(floor(lon * 13000).toInt(), floor(lat * 18400).toInt())
    /** The design of the house standing there, see [seed]. */
    fun at(lat: Double, lon: Double, s: Int): Int = pick((lon * 78000).rem(5e4).toFloat(), (lat * 110540).rem(5e4).toFloat(), s, lat, lon)
    /** Whether a house of an old quarter has one of these fronts; the others are newer. */
    fun old(s: Int, tall: Int, away: Boolean) = if (away) s / 13 % 20 < 19 else tall > 0 && s / 13 % 10 < 6
    /** The design [n] further on, and how many houses a wall of length [l] is divided into. */
    fun next(front: Int, s: Int) = beside(front, StreetShapes.mix(s, 5) % 17)
    fun count(l: Float, area: Float, s: Int) = if (l > 15f && area > 260f) (l / (6.6f + s % 4 * .7f)).roundToInt().coerceIn(2, 12) else 1
    /** The design of a house at [x], [y] of an old town elsewhere, where terraces of one kind are common, or as in Istanbul. */
    fun pick(x: Float, y: Float, s: Int, lat: Double, lon: Double): Int { val t = town(lat, lon) ?: return pick(x, y, s); val n = t.to - t.from + 1; val q = StreetShapes.mix(floor(x / 55f).toInt() * 7 + 5, floor(y / 55f).toInt()); if (t.from == PARIS) { if (q % 11 == 0) return PARIS + q / 11 % n; val a = floor(x / 9f).toInt(); val b = floor(y / 9f).toInt(); return PARIS + Math.floorMod(a * 5 + b * 7 + StreetShapes.mix(s, 77) % 3 * 8, n) }; return t.from + (if (q % 5 < 2) q / 5 % n else StreetShapes.mix(s, 77) % n) }
    /** The design of a house at [x], [y]: a whole block is one terrace now and then, else each has its own. */
    fun pick(x: Float, y: Float, s: Int): Int { val q = StreetShapes.mix(floor(x / 70f).toInt() * 7 + 3, floor(y / 70f).toInt()); return if (q % 5 == 0) q / 5 % HOME else StreetShapes.mix(s, 77) % HOME }

    /** One house of a wall: from [a] to [e], its windows, what it is painted. */
    class Part(val a: Float, val e: Float, val d: Design, val color: Int, val seed: Int, val cells: Int, val style: Int, val u: Float)
    private fun style(d: Design) = d.window or (d.skin shl 6)
    /** The front of the houses in the grounds of a palace. */
    val PALACE by lazy { ALL.indexOfFirst { it.name == "Teşvikiye palace" } }
    private val names by lazy { HashMap<String, Int>().also { m -> for (i in ALL.indices) if (ALL[i].name !in m) m[ALL[i].name] = i } }
    fun named(n: String) = names[n] ?: PALACE
    fun color(b: SBuilding): Int { if (b.dye >= 0) return b.dye; val d = ALL[b.front]; return StreetTrue.calm(d.walls[b.skin % d.walls.size]) }
    fun style(b: SBuilding) = style(ALL[b.front])
    private val KINDS = intArrayOf(0, 50, 60, 66, 70, 72, 74, 76, 82, 84, 116)
    /** The design [n] further on among those of the same town, so a street keeps to its own country. */
    private fun beside(front: Int, n: Int): Design { val i = KINDS.indexOfLast { it <= front }; val a = KINDS[i]; return ALL[a + (front - a + n) % (KINDS[i + 1] - a)] }
    /** The houses side by side in a wall of length [l]. */
    fun parts(b: SBuilding, i: Int, l: Float): List<Part> { val n = count(l, b.area, b.skin); val out = ArrayList<Part>(n); var a = 0f
        for (k in 0 until n) { val s = if (n == 1) b.skin else StreetShapes.mix(b.skin, k); val e = if (k == n - 1) l else l * (k + 1) / n + (s % 9 - 4) * .1f; val d = if (n == 1 || b.wash >= 0) ALL[b.front] else if (b.grand) ALL[named(StreetGrand.name(s))] else next(b.front, s)
            out += Part(a, e, d, if (b.wash >= 0) b.wash else if (b.dye >= 0) b.dye else StreetTrue.calm(d.walls[s % d.walls.size]), s, max(1, ((e - a) / d.cell).roundToInt()), style(d), (StreetShapes.mix(s, i) % 90) * 12f); a = e }
        return out }
    /** Whether the top of a house hides its roof. */
    fun flat(b: SBuilding) = ALL[b.front].top >= 3 || b.area > 260f || b.seed / 11 % 3 != 0

    private val WINDOWS = arrayOf(floatArrayOf(.27f, .30f, .73f, .80f), floatArrayOf(.14f, .30f, .86f, .80f), floatArrayOf(.30f, .12f, .70f, .82f))
    private val SHUTTER = intArrayOf(0x4F6B57, 0x6A4634, 0x3F5C72, 0x7C8A78, 0x8A3B32)

    /**
     * A part's upper floors: the wall itself with its bay goes to [m], what is laid on it to [x]. [px], [py] lead along the wall and out of it; the ground floor ends at [gf],
     * the wall at [h] with [fl] floors between. [room]: how far something may lean out; [dress] without it only the bay and the bands are made; [face] says whether it looks at a street.
     */
    fun raise(p: Part, m: SMesh, x: SMesh, gf: Float, h: Float, fl: Int, px: (Float, Float) -> Float, py: (Float, Float) -> Float, room: Float, face: Boolean, dress: Boolean, parapet: Boolean) {
        val d = p.d; val w = p.e - p.a; val cw = w / p.cells; val fh = (h - gf) / (fl + .1f); val c = p.color; val t = d.trim; val s = p.seed
        fun wall(o: SMesh, a: Float, b: Float, oa: Float, ob: Float, z0: Float, z1: Float, col: Int, k: Float, u0: Float = 0f, u1: Float = b - a, v0: Float = z0, v1: Float = z1) = o.wall(px(a, oa), py(a, oa), px(b, ob), py(b, ob), z0, z1, col, k, u0, u1, v0, v1)
        /** A thing laid on the wall: its front, its sides, and its underside where it is deep. */
        fun lay(a: Float, b: Float, o0: Float, o1: Float, z0: Float, z1: Float, col: Int, k: Float = K.PLASTER, lid: Boolean = false) { if (b - a < .01f || z1 - z0 < .01f) return
            wall(x, a, b, o1, o1, z0, z1, col, k); wall(x, a, a, o0, o1, z0, z1, col, k, 0f, o1 - o0); wall(x, b, b, o1, o0, z0, z1, col, k, 0f, o1 - o0)
            if (o1 - o0 > .1f) x.quad(px(a, o0), py(a, o0), z0, px(b, o0), py(b, o0), z0, px(b, o1), py(b, o1), z0, px(a, o1), py(a, o1), z0, col, k)
            if (lid) x.quad(px(a, o1), py(a, o1), z1, px(b, o1), py(b, o1), z1, px(b, o0), py(b, o0), z1, px(a, o0), py(a, o0), z1, col, k, 0f, 0f, b - a, o1 - o0) }
        fun tri(a: Float, b: Float, o: Float, z: Float, up: Float, col: Int, k: Float = K.PLASTER) = x.quad(px(a, o), py(a, o), z, px(b, o), py(b, o), z, px((a + b) / 2 + .01f, o), py((a + b) / 2 + .01f, o), z + up, px((a + b) / 2 - .01f, o), py((a + b) / 2 - .01f, o), z + up, col, k)
        fun facade(a: Float, b: Float, oa: Float, ob: Float, f0: Int, z1: Float, q0: Float, q1: Float) { m.style = p.style; wall(m, a, b, oa, ob, gf + f0 * fh, z1, c, K.FACADE, p.u + q0, p.u + q1, 1f + f0, 1f + (z1 - gf) / fh); m.style = 255 }
        facade(p.a, p.e, 0f, 0f, 0, h, 0f, p.cells.toFloat())
        if (!face) { if (parapet) { m.block(px((p.a + p.e) / 2, -.03f), py((p.a + p.e) / 2, -.03f), (px(p.e, 0f) - px(p.a, 0f)) / w, (py(p.e, 0f) - py(p.a, 0f)) / w, w, .26f, h, h + .55f, c, K.PLASTER) }; return }
        // ---- what leans out, and by how much each window stands out with it
        val out = FloatArray(p.cells); val dp = min(.62f + s % 3 * .14f, room - 1.1f); val leans = d.bay > 0 && dp > .4f && fl >= 1 && w > 3.4f; val high = if (d.bay != 5 && fl > 2 && s / 7 % 3 == 0) fl - 1 else fl; val zt = if (high == fl) h - .02f else gf + high * fh
        fun bay(q0: Int, q1: Int, slant: Int) { val a = p.a + q0 * cw + .05f; val b = p.a + q1 * cw - .05f; for (q in q0 until q1) out[q] = dp; val z0 = gf - .03f
            fun top(o: SMesh, z: Float, col: Int, k: Float, pts: FloatArray, up: Boolean) { val n = pts.size / 2; for (i in 1 until n - 1) { val e = if (up) intArrayOf(0, i, i + 1) else intArrayOf(0, i + 1, i); for (j in e) o.v(px(pts[j * 2], pts[j * 2 + 1]), py(pts[j * 2], pts[j * 2 + 1]), z, 0f, 0f, if (up) 1f else -1f, col, pts[j * 2], pts[j * 2 + 1], k) } }
            val edge: FloatArray
            if (slant == 2) { val sl = min(dp * .8f, (b - a) * .22f); facade(a + sl, b - sl, dp, dp, 0, zt, q0.toFloat(), q1.toFloat()); wall(m, a, a + sl, 0f, dp, gf, zt, c, K.PLASTER); wall(m, b - sl, b, dp, 0f, gf, zt, c, K.PLASTER); edge = floatArrayOf(a, 0f, a + sl, dp, b - sl, dp, b, 0f) }
            else if (slant == 6) { val n = 6; val e = FloatArray((n + 1) * 2); for (i in 0..n) { val g = PI.toFloat() * i / n; e[i * 2] = (a + b) / 2 - cos(g) * (b - a) / 2; e[i * 2 + 1] = sin(g) * dp }; for (i in 0 until n) { if (i in 1..n - 2) facade(e[i * 2], e[i * 2 + 2], e[i * 2 + 1], e[i * 2 + 3], 0, zt, i.toFloat(), i + 1f) else wall(m, e[i * 2], e[i * 2 + 2], e[i * 2 + 1], e[i * 2 + 3], gf, zt, c, K.PLASTER) }; for (q in q0 until q1) out[q] = -1f; edge = e }
            else { facade(a, b, dp, dp, 0, zt, q0.toFloat(), q1.toFloat()); wall(m, a, a, 0f, dp, gf, zt, c, K.PLASTER, 0f, dp); wall(m, b, b, dp, 0f, gf, zt, c, K.PLASTER, 0f, dp); edge = floatArrayOf(a, 0f, a, dp, b, dp, b, 0f) }
            top(m, z0 + .03f, 0x8D8578, K.PLASTER, edge, true); top(m, zt, 0xA9A294, K.PLASTER, edge, false)
            if (dress && slant != 6) { val g = if (slant == 2) min(dp * .8f, (b - a) * .22f) else 0f; lay(a + g - .06f, b - g + .06f, dp - .02f, dp + .08f, gf - .1f, gf + .08f, t); lay(a + g - .08f, b - g + .08f, dp - .05f, dp + .14f, zt - .14f, zt + .04f, t)
                // the brackets that carry it
                val n = max(2, ((b - a) / 1.7f).toInt() + 1); for (i in 0 until n) { val o = a + g + .1f + (b - a - g * 2 - .3f) * i / (n - 1); lay(o, o + .13f, 0f, dp * .8f, gf - .28f, gf - .1f, t); lay(o, o + .13f, 0f, dp * .42f, gf - .5f, gf - .28f, t) } }
            else if (dress) for (i in 0 until 6) for (z in floatArrayOf(gf - .02f, zt - .16f)) wall(x, edge[i * 2], edge[i * 2 + 2], edge[i * 2 + 1] + .07f, edge[i * 2 + 3] + .07f, z, z + .18f, t, K.PLASTER)
            // a terrace on top of it when it ends below the last floor
            if (high < fl) { val g = if (slant == 2) .3f else 0f; val o = if (slant == 6) dp * .8f else dp; for (r in 0..2) { val (a0, b0) = if (r == 0) a + g to b - g else if (r == 1) a to a + g else b - g to b; val (o0, o1) = if (r == 0) o to o else if (r == 1) 0f to o else o to 0f; wall(x, a0, b0, o0 - .04f, o1 - .04f, zt, zt + .95f, 0x24282C, K.RAIL, 0f, max(b0 - a0, o), 0f, 1f) } } }
        val n = p.cells
        if (leans) when (d.bay) { 5 -> bay(0, n, 1); 3 -> if (n >= 4) { bay(0, max(1, n / 3), 1); bay(n - max(1, n / 3), n, 1) } else bay(0, n, 1); 4 -> { val k = max(1, n / 2); if (s % 2 == 0) bay(0, k, 1) else bay(n - k, n, 1) }
            else -> { val k = if (n <= 2) n else if ((n - 2) % 2 == 0 && n >= 6) n - 4 else if (n % 2 == 0) 2 else if (n >= 5) 3 else 1; val from = (n - k) / 2; bay(from, from + k, if (k * cw < 2f && d.bay != 1) 1 else d.bay) } }
        fun at(q: Int, f: Int) = if (f < high) out[q] else 0f
        // ---- the ground floor's stone runs between the doors on its own; here the line above it, the bands and the corners
        lay(p.a, p.e, 0f, .1f, gf - .12f, gf + .1f, t)
        val top = if (parapet) .5f + s % 3 * .22f else 0f
        if (d.edge == 4) for (f in 1 until fl) { var q = 0; while (q < n) { val o = at(q, f); var r = q; while (r < n && at(r, f) == o) r++; if (o >= 0f) lay(p.a + q * cw + (if (o > 0f) .05f else 0f), p.a + r * cw - (if (o > 0f) .05f else 0f), o, o + .06f, gf + f * fh - .06f, gf + f * fh + .06f, t); q = r } }
        if (d.edge == 2 || d.edge == 3 && dress) { for (q in 0..n) { if (d.edge == 2 && q in 1 until n) continue; val o = if (q == 0) out[0] else if (q == n) out[n - 1] else max(out[q - 1], out[q]); if (o != 0f && q in 1 until n) continue; val a = (p.a + q * cw - .15f).coerceIn(p.a, p.e - .3f); val z0 = if (o > 0f) zt else gf + .1f; if (h - z0 < .4f) continue; lay(a, a + .3f, 0f, .09f, z0, h, t); if (dress) lay(a - .05f, a + .35f, 0f, .14f, h - .42f, h - .28f, t) } }
        if (d.edge == 1 && dress) for (e in 0..1) if ((if (e == 0) out[0] else out[n - 1]) == 0f) { var z = gf + .14f; var i = 0; while (z < h - .4f) { val g = if (i % 2 == 0) .46f else .28f; if (e == 0) lay(p.a, p.a + g, 0f, .06f, z, z + .34f, t) else lay(p.e - g, p.e, 0f, .06f, z, z + .34f, t); z += .38f; i++ } }
        // ---- the windows' frames and the balconies
        val b = WINDOWS[d.window]; val shut = SHUTTER[s % SHUTTER.size]
        if (dress) for (q in 0 until n) for (f in 0 until fl) { val o = at(q, f); if (o < 0f) continue; val a = p.a + (q + b[0]) * cw - .04f; val e = p.a + (q + b[2]) * cw + .04f; val z0 = gf + (f + b[1]) * fh; val z1 = gf + (f + b[3]) * fh; val mid = (a + e) / 2; if (d.bay == 2 && o > 0f && n > 1 && (e - a) < .5f) continue
            val kind = if (d.frame == 2 && f > 0 && f % 2 == 1 || d.frame == 4 && f == fl - 1 && fl > 2) 1 else d.frame
            when (kind) { 1, 2, 3 -> { lay(a - .13f, a, o, o + .06f, z0 - .02f, z1 + .02f, t); lay(e, e + .13f, o, o + .06f, z0 - .02f, z1 + .02f, t); lay(a - .13f, e + .13f, o, o + .07f, z1 + .02f, z1 + .16f, t)
                    if (kind == 2) { lay(a - .2f, e + .2f, o, o + .17f, z1 + .22f, z1 + .3f, t); tri(a - .2f, e + .2f, o + .13f, z1 + .3f, .3f, t); for (r in 0..1) { val g = if (r == 0) a - .2f else e + .2f; x.quad(px(if (r == 0) g else mid, o + .17f), py(if (r == 0) g else mid, o + .17f), if (r == 0) z1 + .3f else z1 + .62f, px(if (r == 0) mid else g, o + .17f), py(if (r == 0) mid else g, o + .17f), if (r == 0) z1 + .62f else z1 + .3f, px(if (r == 0) mid else g, o), py(if (r == 0) mid else g, o), if (r == 0) z1 + .62f else z1 + .3f, px(if (r == 0) g else mid, o), py(if (r == 0) g else mid, o), if (r == 0) z1 + .3f else z1 + .62f, t, K.PLASTER) } }
                    if (kind == 3) for (i in 0 until 5) { val g0 = a - .2f + (e - a + .4f) * i / 5; val g1 = a - .2f + (e - a + .4f) * (i + 1) / 5; val r = floatArrayOf(.0f, .1f, .14f, .1f, .0f)[i]; lay(g0, g1, o, o + .14f, z1 + .2f + r, z1 + .32f + r, t) } }
                4 -> { lay(a - .13f, a, o, o + .06f, z0 - .02f, z1, t); lay(e, e + .13f, o, o + .06f, z0 - .02f, z1, t); val r1 = (e - a) / 2 + .13f; val r0 = r1 - .15f; val up = min(1f, (gf + (f + 1) * fh - z1 - .06f) / r1); for (i in 0 until 6) { val g = PI.toFloat() * i / 6; val g2 = PI.toFloat() * (i + 1) / 6; val pt = { r: Float, v: Float -> floatArrayOf(px(mid + cos(v) * r, o + .06f), py(mid + cos(v) * r, o + .06f), z1 + sin(v) * r * up) }; val a0 = pt(r0, g); val a1 = pt(r1, g); val b1 = pt(r1, g2); val b0 = pt(r0, g2); x.quad(a0[0], a0[1], a0[2], a1[0], a1[1], a1[2], b1[0], b1[1], b1[2], b0[0], b0[1], b0[2], t, K.PLASTER); val m0 = floatArrayOf(px(mid, o + .03f), py(mid, o + .03f), z1); x.quad(m0[0], m0[1], m0[2], a0[0], a0[1], a0[2], b0[0], b0[1], b0[2], m0[0], m0[1], m0[2] + .001f, 0x39424E, K.GLASS) }; lay(mid - .08f, mid + .08f, o, o + .12f, z1 + r0 * up - .05f, z1 + r1 * up + .05f, t) }
                5 -> { val g = min(.42f, (cw - (e - a)) / 2 - .02f); if (g > .12f) { lay(a - g, a - .03f, o, o + .05f, z0, z1, shut, K.SIDING); lay(e + .03f, e + g, o, o + .05f, z0, z1, shut, K.SIDING) }; lay(a - .06f, e + .06f, o, o + .08f, z1 + .02f, z1 + .14f, t) }
                6 -> { for (i in 0 until 7) { val g = a - .12f + (e - a + .24f) * i / 7; lay(g, g + (e - a + .24f) / 7 - .015f, o, o + .05f, z1 + .02f + sin(PI.toFloat() * (i + .5f) / 7) * .1f, z1 + .3f + sin(PI.toFloat() * (i + .5f) / 7) * .1f, if (i % 2 == 0) t else 0x9A4F38) } }
                7 -> { lay(a - .22f, e + .22f, o, o + .2f, z1 + .16f, z1 + .26f, t, lid = true); for (g in floatArrayOf(a - .17f, e + .06f)) lay(g, g + .11f, o, o + .13f, z1 - .1f, z1 + .16f, t); lay(a - .1f, a, o, o + .05f, z0, z1, t); lay(e, e + .1f, o, o + .05f, z0, z1, t) }
                8 -> { lay(a - .26f, a - .02f, o, o + .05f, z0 - .1f, z1 + .2f, t); lay(e + .02f, e + .26f, o, o + .05f, z0 - .1f, z1 + .2f, t); lay(a - .14f, e + .14f, o, o + .1f, z1 + .03f, z1 + .13f, t); if (f + 1 < fl) lay(a, e, o, o + .04f, z1 + .16f, gf + (f + 1 + b[1]) * fh - .12f, t) } }
            if (kind != 0) lay(a - .15f, e + .15f, o, o + .13f, z0 - .12f, z0 - .03f, t)
            if (d.balcony == 1 && f > 0 && (o == 0f || s % 2 == 0)) { val r = .3f; lay(a - .1f, e + .1f, o, o + r, z0 - .1f, z0 - .02f, t, lid = true); wall(x, a - .1f, e + .1f, o + r, o + r, z0 - .02f, z0 + .88f, 0x22262A, K.RAIL, 0f, e - a + .2f, 0f, 1f); wall(x, a - .1f, a - .1f, o, o + r, z0 - .02f, z0 + .88f, 0x22262A, K.RAIL, 0f, r, 0f, 1f); wall(x, e + .1f, e + .1f, o + r, o, z0 - .02f, z0 + .88f, 0x22262A, K.RAIL, 0f, r, 0f, 1f) }
            // flowers on a sill here and there
            if (StreetShapes.mix(s + f, q * 7) % 9 == 0) { val z = if (d.balcony == 1) z0 else z0 - .03f; lay(a + .04f, e - .04f, o + .03f, o + .2f, z, z + .14f, 0x8A4E34); val g = intArrayOf(0xC8334A, 0xE46FA0, 0xE9B23C, 0x5C8A38)[StreetShapes.mix(s, q + f) % 4]; for (i in 0 until 4) x.ball(px(a + .14f + (e - a - .28f) * i / 3, o + .13f), py(a + .14f + (e - a - .28f) * i / 3, o + .13f), z + .21f, .1f, .1f, .1f, if (i % 2 == 0) g else 0x4F7F31, K.FLAT, 5, 3) } }
        fun gallery(a: Float, b2: Float, z: Float, o: Float, solid: Boolean) { val r = min(o, room - .5f); if (r < .35f) return; lay(a, b2, 0f, r, z - .14f, z + .02f, t, lid = true); val col = if (solid) c else 0x22262A; val k = if (solid) K.PLASTER else K.RAIL
            wall(x, a, b2, r - .02f, r - .02f, z, z + .98f, col, k, 0f, b2 - a, 0f, 1f); wall(x, a, a, 0f, r, z, z + .98f, col, k, 0f, r, 0f, 1f); wall(x, b2, b2, r, 0f, z, z + .98f, col, k, 0f, r, 0f, 1f); if (dress) { lay(a - .02f, b2 + .02f, r - .06f, r + .02f, z + .98f, z + 1.03f, if (solid) t else 0x22262A); val g = max(2, ((b2 - a) / 1.6f).toInt() + 1); if (!solid) for (i in 0 until g) { val u = a + .08f + (b2 - a - .3f) * i / (g - 1); lay(u, u + .14f, 0f, r * .7f, z - .38f, z - .14f, t) } } }
        when (d.balcony) { 2 -> if (n >= 3) { val q = if (out[n / 2] == 0f) n / 2 else out.indexOfFirst { it == 0f }; if (q >= 0) for (f in 1 until fl) gallery(p.a + q * cw + .08f, p.a + (q + 1) * cw - .08f, gf + f * fh, .85f, false) }
            3 -> { var q = 0; while (q < n) { if (out[q] != 0f) { q++; continue }; var r = q; while (r < n && out[r] == 0f) r++; gallery(p.a + q * cw + .1f, p.a + r * cw - .1f, gf + .06f, .8f, false); q = r } }
            5 -> { val k = max(1, n / 2); val q = if (s % 2 == 0) 0 else n - k; if (out[q] == 0f) for (f in 0 until fl) gallery(p.a + q * cw + .12f, p.a + (q + k) * cw - .12f, gf + f * fh + (if (f == 0) .1f else 0f), 1.05f, s / 3 % 2 == 0) else for (f in 0 until fl) lay(p.a + .1f, p.e - .1f, out[q], out[q] + .05f, gf + f * fh + .05f, gf + f * fh + .8f, t) } }
        // ---- the top
        val full = d.bay == 5 && leans; val o = if (full) dp else 0f
        lay(p.a, p.e, o, o + .2f, h - .16f, h + .02f, t, lid = true); lay(p.a, p.e, o, o + .1f, h - .28f, h - .16f, t)
        if (dress && (d.top == 1 || d.top == 3)) { var u = p.a + .12f; while (u < p.e - .2f) { lay(u, u + .13f, o, o + .17f, h - .42f, h - .28f, t); u += .3f } }
        if (d.top == 2) { lay(p.a, p.e, o, o + .5f, h - .02f, h + .1f, t, lid = true); if (dress) { var u = p.a + .16f; while (u < p.e - .3f) { lay(u, u + .14f, o, o + .42f, h - .2f, h - .02f, t); lay(u, u + .14f, o, o + .22f, h - .46f, h - .2f, t); u += .92f } } }
        if (!parapet) return
        val ux = (px(p.e, 0f) - px(p.a, 0f)) / w; val uy = (py(p.e, 0f) - py(p.a, 0f)) / w
        fun body(a: Float, e: Float, z1: Float, k: Float = K.PLASTER, col: Int = c) = m.block(px((a + e) / 2, -.03f), py((a + e) / 2, -.03f), ux, uy, e - a, .26f, h, z1, col, k)
        when (d.top) {
            3 -> { body(p.a, p.e, h + .2f); wall(m, p.a, p.e, .06f, .06f, h + .2f, h + .95f, t, K.LACE, 0f, w, 0f, .75f); wall(m, p.e, p.a, .02f, .02f, h + .2f, h + .95f, t, K.LACE, 0f, w, 0f, .75f); lay(p.a, p.e, -.08f, .12f, h + .95f, h + 1.06f, t, lid = true); val g = max(2, (w / 2.6f).toInt() + 1); for (i in 0 until g) { val u = p.a + (w - .3f) * i / (g - 1); lay(u, u + .3f, -.08f, .1f, h + .2f, h + .95f, t) } }
            4 -> { body(p.a, p.e, h + top); val g = min(w * .34f, 2.6f); val mid = (p.a + p.e) / 2; body(mid - g, mid + g, h + top + .25f); tri(mid - g - .12f, mid + g + .12f, .1f, h + top + .25f, g * .5f, c, K.PLASTER); m.quad(px(mid + g, -.12f), py(mid + g, -.12f), h + top + .25f, px(mid - g, -.12f), py(mid - g, -.12f), h + top + .25f, px(mid - .01f, -.12f), py(mid - .01f, -.12f), h + top + .25f + g * .5f, px(mid + .01f, -.12f), py(mid + .01f, -.12f), h + top + .25f + g * .5f, c, K.PLASTER); lay(mid - g - .15f, mid + g + .15f, -.05f, .16f, h + top + .18f, h + top + .28f, t); if (dress) for (i in 0 until 8) { val v = i * PI.toFloat() / 4; val v2 = v + PI.toFloat() / 4; val z = h + top + .28f + g * .17f; val r = g * .12f; x.quad(px(mid, .13f), py(mid, .13f), z, px(mid + cos(v) * r, .13f), py(mid + cos(v) * r, .13f), z + sin(v) * r, px(mid + cos(v2) * r, .13f), py(mid + cos(v2) * r, .13f), z + sin(v2) * r, px(mid, .13f), py(mid, .13f), z + .001f, 0x39424E, K.GLASS) } }
            5 -> { val k = 5; for (i in 0 until k) { val e = 1f - kotlin.math.abs(i - 2) / 2f; val z = h + top + e * (if (s % 2 == 0) .9f else .5f); body(p.a + w * i / k, p.a + w * (i + 1) / k, z); lay(p.a + w * i / k, p.a + w * (i + 1) / k, -.1f, .16f, z, z + .1f, t, lid = true) } }
            6 -> { val z = h + 2.1f; val back = 1.1f; m.quad(px(p.a, .08f), py(p.a, .08f), h + .1f, px(p.e, .08f), py(p.e, .08f), h + .1f, px(p.e, -back), py(p.e, -back), z, px(p.a, -back), py(p.a, -back), z, 0x5A6067, K.TILE, 0f, 0f, w, 2.3f); m.quad(px(p.e, -back - .2f), py(p.e, -back - .2f), h, px(p.a, -back - .2f), py(p.a, -back - .2f), h, px(p.a, -back), py(p.a, -back), z, px(p.e, -back), py(p.e, -back), z, 0x7C7A74, K.PLASTER)
                for (e in 0..1) { val u = if (e == 0) p.a else p.e; val a0 = if (e == 0) -back - .2f else .08f; val b0 = if (e == 0) .08f else -back - .2f; m.quad(px(u, a0), py(u, a0), h, px(u, b0), py(u, b0), h, px(u, -back + .01f), py(u, -back + .01f), z, px(u, -back), py(u, -back), z, c, K.PLASTER) }
                if (dress) for (q in 0 until n) if (n < 3 || q % 2 == n / 2 % 2) { val u = p.a + (q + .5f) * cw; val g = min(.55f, cw * .3f); lay(u - g, u + g, -.9f, .02f, h + .35f, h + 1.6f, t); wall(x, u - g + .12f, u + g - .12f, .035f, .035f, h + .47f, h + 1.45f, 0x3A4650, K.GLASS); tri(u - g - .1f, u + g + .1f, .04f, h + 1.6f, .34f, t); lay(u - g - .08f, u + g + .08f, -.9f, .08f, h + 1.6f, h + 1.66f, 0x5A6067, K.PLASTER, lid = true) } }
            else -> { body(p.a, p.e, h + top); lay(p.a, p.e, -.18f, .14f, h + top, h + top + .08f, t, lid = true) } }
    }
    /** A piece of a house on the map: a box or outline round its middle (the front at the low y), from [b] up to [h]. */
    class Block(val pts: List<Pair<Double, Double>>, val b: Double, val h: Double, val color: Int)
    /** The same house for the 3D map, [w] wide, [deep] deep, [h] high, in few flat pieces: [fine] 2 with all its trimmings, 1 with windows and bay, 0 from far. */
    fun blocks(d: Design, w: Double, deep: Double, h: Double, s: Int, fine: Int, back: Boolean = true, /** Without a roof of its own, for a wall of a larger house. */ roof: Boolean = true): List<Block> { val out = ArrayList<Block>(); val y = -deep / 2; val c = d.walls[s % d.walls.size]; val t = d.trim; val pane = 0x34445E
        fun box(x0: Double, x1: Double, y0: Double, y1: Double, z0: Double, z1: Double, col: Int) { if (x1 - x0 > .02 && z1 - z0 > .02) out += Block(listOf(x0 to y0, x1 to y0, x1 to y1, x0 to y1), z0, z1, col) }
        val fl = max(1, ((h - .3) / 3.2).roundToInt() - 1); val gf = if (h < 5.0) h * .5 else min(3.7, h / (fl + 1) * 1.1); val fh = (h - gf) / fl; val n = max(1, (w / (d.cell * 1.12)).roundToInt()); val cw = w / n; val dp = .85
        val stone = when (d.stone) { 1 -> 0xB3A894; 2 -> 0xDCD8CE; 3 -> 0x6E6B6C; 4 -> 0xA15A42; 5, 6 -> t; else -> c }
        box(-w / 2, w / 2, y, -y, 0.0, gf, stone); box(-w / 2, w / 2, y, -y, gf, h, c)
        // which windows lean out
        val from: Int; val to: Int; when (d.bay) { 0 -> { from = 0; to = 0 }; 5, 3 -> { from = 0; to = n }; 4 -> { val k = max(1, n / 2); from = if (s % 2 == 0) 0 else n - k; to = from + k }; else -> { val k = if (n <= 2) n else if (n % 2 == 0) 2 else if (n >= 5) 3 else 1; from = (n - k) / 2; to = from + k } }
        val high = if (d.bay != 5 && fl > 2 && s / 7 % 3 == 0) fl - 1 else fl; val zt = gf + high * fh
        fun bay(a: Int, b: Int) { val x0 = -w / 2 + a * cw + .06; val x1 = -w / 2 + b * cw - .06; val sl = if (d.bay == 2 || d.bay == 6) min(.6, (x1 - x0) * .2) else 0.0; out += Block(if (sl > 0) listOf(x0 to y, x0 + sl to y - dp, x1 - sl to y - dp, x1 to y) else listOf(x0 to y, x0 to y - dp, x1 to y - dp, x1 to y), gf, zt, c); if (fine > 0) { box(x0 + sl - .1, x1 - sl + .1, y - dp - .1, y, zt - .05, zt + .14, t); box(x0 + sl - .05, x1 - sl + .05, y - dp - .06, y, gf - .14, gf + .06, t) } }
        fun leans(q: Int) = if (d.bay == 3 && n >= 4) q < n / 3 || q >= n - n / 3 else q in from until to
        if (d.bay == 3 && n >= 4) { bay(0, n / 3); bay(n - n / 3, n) } else if (to > from) bay(from, to)
        // the front's windows and doors, the back's plain ones
        val ww = cw * (if (d.window == 1) .68 else .44); val z0 = if (d.window == 2) .14 else .3
        // the same windows near and far: a strip of glass for each floor and the wall's piers over it, far fewer pieces than a pane each
        fun rows(q0: Int, q1: Int, face: Double, dir: Double, f0: Int, f1: Int, top: Double) { if (q1 <= q0 || f1 <= f0) return; val x0 = -w / 2 + q0 * cw; val x1 = -w / 2 + q1 * cw; val gap = (cw - ww) / 2
            for (f in f0 until f1) box(x0 + gap, x1 - gap, min(face, face + dir * .06), max(face, face + dir * .06), gf + (f + z0) * fh, gf + (f + .8) * fh, pane)
            for (q in q0 + 1 until q1) box(-w / 2 + q * cw - gap, -w / 2 + q * cw + gap, min(face, face + dir * .09), max(face, face + dir * .09), gf + f0 * fh + .02, top, c) }
        if (fine < 2) { var q = 0; while (q < n) { val o = leans(q); var r = q; while (r < n && leans(r) == o) r++; if (o) { rows(q, r, y - dp, -1.0, 0, high, zt - .06); if (high < fl) rows(q, r, y, -1.0, high, fl, h - .04) } else rows(q, r, y, -1.0, 0, fl, h - .04); q = r }
            box(-w / 2 + cw * .5 - ww / 2, w / 2 - cw * .5 + ww / 2, y - .06, y, gf * .28, gf * .78, pane); if (fine == 1) for (e in 1 until n) box(-w / 2 + e * cw - (cw - ww) / 2, -w / 2 + e * cw + (cw - ww) / 2, y - .09, y, .02, gf - .02, stone) }
        else for (q in 0 until n) { val m = -w / 2 + (q + .5) * cw; val skip = d.bay == 2 && to - from > 1 && (q == from || q == to - 1)
            box(m - ww / 2, m + ww / 2, y - .06, y, if (q == n / 2) .1 else gf * .28, gf * .78, if (q == n / 2) 0x4A3626 else pane)
            for (f in 0 until fl) { val o = if (leans(q) && f < high) dp else 0.0; val a = gf + (f + z0) * fh; val e = gf + (f + .8) * fh; val mx = if (skip && o > 0) m + (if (q == from) .22 else -.22) else m; val hw = if (skip && o > 0) ww * .42 else ww / 2; val yo = y - o
                if (fine > 1 && d.frame != 0) { box(mx - hw - .13, mx + hw + .13, yo - .05, yo, a - .1, e + .13, t); if (d.frame == 2 || d.frame == 3 || d.frame == 7) box(mx - hw - .22, mx + hw + .22, yo - .2, yo, e + .16, e + .28, t); if (d.frame == 5) for (g in intArrayOf(-1, 1)) box(mx + g * (hw + .22) - .17, mx + g * (hw + .22) + .17, yo - .09, yo, a, e, SHUTTER[s % SHUTTER.size]) }
                box(mx - hw, mx + hw, yo - .08, yo, a, e, pane)
                if (fine > 1 && (d.balcony == 1 && f > 0 && o == 0.0 || d.balcony == 2 && q == n / 2 && f > 0 && o == 0.0)) { box(mx - hw - .2, mx + hw + .2, yo - .55, yo, a - .22, a - .08, t); box(mx - hw - .2, mx + hw + .2, yo - .55, yo - .5, a - .08, a + .75, 0x2A2E33) } } }
        if (back) rows(0, n, -y, 1.0, 0, fl, h - .04)
        if (fine > 0) { if (d.balcony == 3 && d.bay != 5) { box(-w / 2 + .15, w / 2 - .15, y - .95, y, gf - .1, gf + .06, t); box(-w / 2 + .15, w / 2 - .15, y - .95, y - .89, gf + .06, gf + .95, 0x2A2E33) }
            if (d.balcony == 5 && d.bay == 0) for (f in 0 until fl) { val a = if (s % 2 == 0) -w / 2 + .1 else .1; box(a, a + w / 2 - .2, y - 1.1, y, gf + f * fh, gf + f * fh + .95, t) }
            if (d.edge == 4 || fine > 1) box(-w / 2, w / 2, y - .1, y, gf - .1, gf + .1, t); if (d.edge == 2 || d.edge == 1) for (g in intArrayOf(-1, 1)) box(if (g < 0) -w / 2 else w / 2 - .32, if (g < 0) -w / 2 + .32 else w / 2, y - .09, y, gf, h, t)
            if (d.edge == 3) for (q in 1 until n) if (!leans(q) && !leans(q - 1)) box(-w / 2 + q * cw - .14, -w / 2 + q * cw + .14, y - .09, y, gf, h, t) }
        // the top: a cornice, then a parapet with its attic, slate or tiles
        val o = if (d.bay == 5) dp else 0.0; box(-w / 2, w / 2, y - o - .32, -y, h - .02, h + .16, t); if (!roof) return out
        when { d.top == 6 -> for (k in 0..3) { val g = k * .38; out += Block(listOf(-w / 2 to y + g, w / 2 to y + g, w / 2 to -y - g, -w / 2 to -y - g), h + .16 + k * .55, h + .16 + (k + 1) * .55, 0x5A6470) }
            d.top < 3 && s / 11 % 3 == 0 && min(w, deep) > 5 -> { val r = min(min(w, deep) / 2, 6.0); val tile = intArrayOf(0xC0583C, 0xB5543A, 0x9E4A33, 0xB86B45)[s / 3 % 4]; val st = if (fine == 0) 3 else 5; for (k in 0 until st) { val g = r * k / st; box(-w / 2 + g, w / 2 - g, y + g, -y - g, h + .16 + r * .42 * k / st, h + .16 + r * .42 * (k + 1) / st, tile) } }
            else -> { val p = if (d.top == 3) .95 else .6; box(-w / 2, w / 2, y, y + .25, h + .16, h + p, if (d.top == 3) t else c); if (fine > 0) box(-w / 2, w / 2, -y - .25, -y, h + .16, h + p, c); box(-w / 2 + .02, w / 2 - .02, y + .25, -y - .25, h + .1, h + .2, intArrayOf(0xA9A498, 0x9A9B9F, 0xA45A3F, 0xB3ABA0)[s / 5 % 4])
                if (fine > 0 && d.top == 4) for (k in 0 until 4) box(-w * .3 * (1 - k / 4.0), w * .3 * (1 - k / 4.0), y - .06, y + .25, h + p + k * .3, h + p + (k + 1) * .3, c); if (fine > 0 && d.top == 5) { box(-w * .3, w * .3, y - .04, y + .25, h + p, h + p + .45, c); box(-w * .12, w * .12, y - .06, y + .25, h + p + .45, h + p + .9, t) }
                if (fine > 1) box(w * .28, w * .28 + .7, -y - 1.6, -y - .8, h + .2, h + 1.6, 0x9A5A42) } }
        return out }
    /** What a part's ground floor is faced with between [a] and [e]. */
    fun base(p: Part, x: SMesh, a: Float, e: Float, gf: Float, px: (Float, Float) -> Float, py: (Float, Float) -> Float) { val (c, k) = when (p.d.stone) { 1 -> 0xB3A894 to K.ASHLAR; 2 -> 0xDCD8CE to K.MARBLE; 3 -> 0x625F60 to K.MARBLE; 4 -> 0xA15A42 to K.BRICK; 5 -> p.d.trim to K.PLASTER; 6 -> p.d.trim to K.PLASTER; else -> return }
        fun f(z0: Float, z1: Float, o: Float) = x.wall(px(a, o), py(a, o), px(e, o), py(e, o), z0, z1, c, k, a, e, z0, z1)
        val low = if (p.d.stone == 6) gf - .12f else .92f
        if (p.d.stone == 6) { var z = 0f; while (z < low - .1f) { val z1 = min(z + .36f, low); if (z < .85f || z > gf * .80f || e - a < 1.2f) f(z, z1, .05f); z += .4f } } else f(0f, low, .05f)
        for (g in floatArrayOf(a, e - .3f)) if (e - a > 1f) x.wall(px(g, .055f), py(g, .055f), px(g + .3f, .055f), py(g + .3f, .055f), low.coerceAtMost(1f), gf - .1f, c, k, 0f, .3f, 0f, gf) }
}
