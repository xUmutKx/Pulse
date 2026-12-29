package com.umutk.pulse.extras.maps

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * The houses built since the eighties: apartment blocks, gated estates, towers and offices as they stand in Ataşehir, Tekirdağ, Adana or Çorlu.
 * Each design is a way of building, not a colour: how the balconies run, what divides the front, what stands on the roof.
 */
internal object StreetModern {
    /**
     * [balcony]: 0 none, 1 running along the whole floor, 2 stacks in a frame, 3 at both ends, 4 deep ones with side walls and awnings, 5 to one side and the other by turns, 6 round ones.
     * [pattern]: 0 none, 1 upright bands of colour, 2 a band at every floor, 3 a grid, 4 thin fins, 5 one great frame, 6 half of the front in another colour, 7 louvres beside the windows, 8 panels of yellow and orange between the windows here and there (the state's halls).
     * [top]: 0 a parapet, 1 a set-back floor under a slab, 2 a crown of frames, 3 a tiled roof, 4 a pergola, 5 a lift house with the name's bar of light.
     */
    class Design(val name: String, val walls: IntArray, val accent: Int, val window: Int, val skin: Int, val panel: Int, val rail: Float, val balcony: Int, val pattern: Int, val top: Int, val cell: Float)
    /** A balcony nearly everybody has closed in: a low wall and white-framed panes over it, as on most flats here. */
    private const val CLOSED = -2f
    private const val SOURCE = """low|Tekirdağ cream|F0E6CF,E9DDC2,F2EAD8|B4654A|1|0|0|b|2|2|3|2.9
low|Tekirdağ striped|F1EEE6,E6E9E8,F3E9D8|6E8FA6|0|0|0|g|3|1|3|2.9
low|Değirmenaltı student block|F2EFE8,E3DDD0|C8703C|1|0|1|g|1|6|3|3.0
low|Çorlu apricot|E9C39C,E2B78B|F4EFE4|1|0|0|b|5|2|3|2.9
low|Süleymanpaşa sea front|F4F3EF,E8EDEF|4C7F99|2|0|0|g|1|0|4|2.8
low|Thrace green|CBD5B9,C0CCAE|8A6A4C|0|0|2|p|3|5|3|2.9
low|Adana beige|E4D3B4,DCC9A6|A3835A|0|0|0|p|4|2|0|3.0
low|Adana white|EFEBE1,E8E2D4|7B8A5E|0|0|0|b|4|0|4|3.0
low|Çukurova brick|D9C4A3,E6D9C2|9C4F3A|1|1|0|p|1|6|0|3.0
low|Seyhan blue|DDE4E6,D0DBE0|3F6F8E|1|0|0|g|5|1|0|2.9
low|Eighties tile|D8D4C8,C9CCC4|8E8B80|0|2|0|p|2|2|0|2.8
low|Contractor grey|DADBD9,CFD1D0|4B5157|1|0|1|g|2|3|1|3.0
low|Renewal block|EDEBE6,E2DFD8|6B4A35|2|0|2|g|5|5|1|2.7
low|Renewal graphite|5D6266,6A6E70|D9A15A|2|0|2|g|2|3|1|2.7
low|White terrace|F6F5F2,F1EFEA|A57C55|2|0|2|g|1|0|4|2.6
low|Clinker block|F0EDE6,E6E0D6|7E4434|1|1|0|b|3|6|1|2.9
low|Timber screens|E9E6DF,DAD6CC|8E6844|2|0|2|g|2|7|4|2.8
low|Corner bows|EFE4D2,E7D8C6|B77B5B|1|0|0|b|6|2|3|2.9
low|Glazed balconies|EDE4D0,E3D6BC,F0EBDE|9A6A4A|0|0|0|w|4|2|3|2.9
low|Painted band|E9D9B8,D8C6A8,E6CDBE|A24E3A|0|0|0|b|2|2|3|2.9
low|Pistachio flats|D6DEC4,C8D4BA|7A8A62|1|0|0|p|5|2|0|2.9
low|Salmon flats|E8C2AC,DDB09A|F4EEE2|0|0|0|w|2|1|3|2.9
low|Insulated front|E6E2D8,D8D2C6,EADFC6|7C5A44|1|0|3|w|3|6|3|3.0
low|Small mosaic|C9CFC8,D6CFC0,BFC9CE|6A6E70|0|2|0|p|2|2|0|2.9
low|Stone clad corner|E9E0CC,DCD0B8|8C6E52|1|0|0|g|3|6|3|3.0
public|School cream|EFE2C4,E6D6B4,EDE6D4|A65A3C|1|0|0|n|0|2|3|3.0
public|School pink brick|E4C2AC,D8B8A0|8E4A38|1|0|0|n|0|1|3|3.0
public|Faculty white|EDECE6,E2E2DC|3F6A84|1|0|0|n|0|2|0|3.1
public|Faculty sand|DCCBA8,E4D6B8|7E5A40|1|0|3|n|0|3|0|3.1
public|Hospital white|F0F2F0,E4EAEA|4A8A92|1|0|0|n|0|6|5|3.0
public|Ministry stone|D6CCB8,CCC2AE|8A7A60|1|0|0|n|0|4|0|3.0
public|Dormitory|E8DCC6,DCE2E4,E6CDB8|6A7A8A|1|0|0|b|3|2|0|3.0
hall|Hall of the state|F6F5F1,F3F1EB|F0BC2E|0|0|0|n|0|8|0|3.0
hall|Hall of the state, white|F8F8F5,F4F4F0|F2C235|0|0|0|n|0|8|0|3.0
hall|Hall of the state, cream|F6F2E6,F3EEE0|EDB52A|0|0|0|n|0|8|0|2.9
mid|Ten-storey cream|EDE2C8,E4D8BE,EFE9DA|A85E42|0|0|0|w|2|2|0|2.9
mid|Ten-storey grey|D9DBDA,E4E2DC|5C6A72|1|0|0|w|4|1|0|2.9
mid|Cooperative block|E6D3B4,D8E0DC,E9D4C8|8A6A52|0|0|0|b|1|2|0|3.0
mid|Estate white|F1F0EC,E8E8E4|5F7F8C|1|0|1|g|2|1|5|3.0
mid|Estate sand|E9DCC3,DFCFB2|8C5B3E|1|0|3|g|5|6|2|3.0
mid|Estate terracotta|EFE9DF,E8E1D5|B8573C|1|0|3|p|2|1|2|3.0
mid|Estate green|E8ECE2,DDE4D6|6F9A5B|1|0|0|g|3|6|5|3.0
mid|Public housing|EDE3CE,E4E0D4,E9D5C0|C98A5E|0|0|0|p|2|2|0|3.0
mid|Public housing blue|E6EAEC,DDE3E6|5D87A8|0|0|0|p|3|1|0|3.0
mid|Ribbon balconies|F4F3F0,ECEBE7|2F3438|2|0|1|g|1|2|1|2.8
mid|Dark frame|C9CBCB,BDC0C1|2C3034|2|0|1|g|2|5|2|2.8
high|Glass tower|8FA3AD,7F96A3|E9ECEC|3|0|0|n|0|4|2|3.0
high|Blue tower|7CA0B8,6F94AE|DDE6EA|3|0|0|n|0|2|5|3.0
high|Bronze tower|9A8A74,8D7C66|3A332B|3|0|0|n|0|4|2|3.0
high|White residence|F2F2EF,E9EAE8|4F6673|2|0|1|g|1|5|2|2.8
high|Residence of boxes|E7E7E4,DADBD8|3E464C|2|0|1|g|5|3|5|2.9
high|Finance grid|DADDDD,C9CDCF|515A60|3|0|1|n|0|3|2|3.0
high|Copper corners|EDEAE4,E2DED6|A8643A|2|0|3|g|3|5|1|2.9
high|Slate residence|5B646B,667078|C9CED0|2|0|1|g|2|4|2|2.8
low|Balcony flowers|F3E9D6,EADFCB,F0E2D0|9C4A3C|1|0|0|b|1|1|3|2.7
low|Lilac flats|DCD3E0,CFC6D6|7A6A8E|1|0|0|w|2|2|3|2.9
low|Mustard band|E6CF9A,DCC288|7A5A32|1|0|0|b|5|2|0|2.8
low|Bosphorus blue|C6D8E2,B8CCD8|F2F0E8|1|0|0|g|3|1|3|2.8
low|Olive corner|C9CBA8,BABD98|5E6440|1|0|0|p|6|3|0|2.9
low|Brick skirt|EFE7DA,E4DACA|A2553C|1|1|0|g|2|6|1|2.8
low|Penthouse steps|EFEDE8,E3E0D9|5A5048|2|0|2|g|5|3|1|2.9
low|Wide panes|E2E0DB,D4D2CC|3A4046|2|0|1|g|1|5|2|3.1
low|Shutter cream|F2E7CE,EADDC2|5A7A5E|0|0|0|b|1|0|3|2.6
low|Peach terraces|F2D3BA,EAC6AA|C77A54|1|0|0|w|5|1|4|2.9
low|Dark ribs|4E5358,5C6167|C8A46A|2|0|2|g|3|4|1|2.7
low|Sea salt|E8EEEC,DCE6E4|2F7F86|2|0|1|g|6|2|4|2.8
low|Rose render|E2B9B0,D8AAA0|F1E8DC|1|0|0|b|3|3|3|2.7
low|Walnut frames|EDE8DF,E2DBCF|5E3E28|2|0|2|g|5|5|1|2.9
mid|Estate blue stripes|EEF1F3,E2E8EC|3F78B0|1|0|0|g|3|1|5|3.0
mid|Estate plum|EEE8E6,E4DCDA|7A3F56|1|0|3|p|5|6|2|3.0
mid|Estate honey|F0E2C0,E8D7B0|A86F2C|1|0|0|w|2|2|0|3.0
mid|City terraces|E6E4DF,DAD8D2|6B7A5A|2|0|2|g|6|1|4|2.9
mid|Clay and glass|C98E6C,BE8160|3A4046|2|0|1|g|2|5|2|2.9
mid|Silver ribs|D4D8DA,C8CDD0|7E8A92|2|0|3|g|3|4|5|2.8
mid|Night blue block|3C4A5E,46566C|D9B98A|2|0|1|g|5|3|1|2.8
mid|Twin colours|F1EFEA,E7E4DD|D08A3C|1|0|0|p|4|6|5|3.0
high|Champagne tower|C9B898,BEAC8A|EFE7D6|3|0|0|n|0|4|5|3.0
high|Smoke tower|4E575E,59636B|B9C4CA|3|0|0|n|0|3|2|2.9
high|Garden residence|EAE8E2,DEDBD4|5F7A52|2|0|2|g|5|1|4|2.9
high|Teal tower|5F8E94,6B9AA0|E4ECEC|3|0|0|n|0|2|6|3.0
high|Stone residence|D8CDB8,CCC0AA|6E5E4A|2|0|1|g|2|3|6|2.9
high|White fins|F4F5F4,EAECEB|A9B8C0|3|0|0|n|0|4|1|2.7
public|School yellow|F0D898,E8CD88|4A6A8E|1|0|0|n|0|3|3|3.0
public|Clinic green|E6EEE6,DAE6DC|5E9A78|1|0|0|n|0|6|5|3.0
public|Courthouse|DCD2BE,D0C6B0|6A5A48|1|0|0|n|0|4|1|3.0
public|Culture house|C9785A,BC6C50|F1E7D8|2|0|0|n|0|5|2|3.1
uslow|Red walk-up|8E4A38,A0604A|D9CDB8|1|1|0|n|0|2|0|2.6
uslow|Tan brick|C2A27C,B08E68|7A5A44|1|1|0|n|0|2|0|2.7
uslow|White stucco|EFEBE0,E2DCCD|5A6470|1|0|0|b|3|0|0|2.8
uslow|Painted boards|DDE3E4,C9D3C4,E8DDC4|F6F4EE|1|0|0|n|0|3|3|2.7
uslow|Corner store brick|7E4638,8E5644|C9BFA8|1|1|0|n|0|2|0|3.0
usmid|Prewar brick|9A5F48,B07A5C,7E4A3A|D8CBB0|1|1|0|n|0|2|0|2.5
usmid|White brick|D8D4C8,CCC8BC|8A8478|1|1|1|b|5|2|0|2.8
usmid|Limestone|CFC6B2,C4BBA6|E6DECB|1|0|0|n|0|3|0|2.6
usmid|Glass loft|5B6468,3F4A50|C9CED0|3|0|1|n|0|3|2|3.0
usmid|Setback brick|A87A5C,8E6048|D8C8A8|1|1|0|n|0|2|6|2.6
ushigh|Deco limestone|CFC7B6,C2B9A6|E8E0CC|1|0|0|n|0|4|6|2.4
ushigh|Deco brick|A87A5C,8E6048|D8C8A8|1|1|0|n|0|4|6|2.4
ushigh|Black glass|2E3338,3A4046|15181B|3|0|0|n|0|4|2|3.0
ushigh|Silver glass|A9B8C0,9DB0BC|EDEFEF|3|0|0|n|0|2|2|3.0
ushigh|Sea glass|7FA09C,6F9490|DDE6E4|3|0|0|n|0|4|5|3.0
ushigh|Bronze glass|7A664E,6C5A46|2E261E|3|0|0|n|0|4|2|3.0
ushigh|Needle|C9D0D4,D8DCDD|4A545C|3|0|0|n|0|3|5|3.0
jplow|Tokyo tile|C9BBA6,B8A58E,DAD2C4|6A5A4C|1|2|0|p|1|0|0|2.7
jplow|Grey mortar|D2D3D0,BFC2C2|4A4E52|1|0|1|g|5|3|0|2.7
jplow|Slim white|F2F1EC,E6E6E2|3A3E42|2|0|0|b|3|0|0|2.5
jplow|Dark boards|4A3E36,3A342E|D8CFC0|1|0|0|n|0|7|3|2.6
jpmid|Mansion tile|B09A82,9C8870|E8E2D6|1|2|0|p|1|2|0|2.8
jpmid|Mansion white|ECEBE6,DEDDD8|7E8890|1|2|0|g|1|3|0|2.8
jpmid|Office strip|BFC6CA,AEB6BC|3A4248|3|0|0|n|0|2|2|2.9
jphigh|Tokyo glass|8FA3AD,A6B4BC|E9ECEC|3|0|0|n|0|4|2|3.0
jphigh|Tower mansion|DAD8D2,C8C8C4|5A6268|2|0|0|g|1|1|2|2.9
jphigh|Dark curtain|4A5560,56626C|C9D0D4|3|0|0|n|0|2|5|3.0
arlow|Sandstone|D9C29A,CDB48A|EFE2C4|0|0|0|n|0|2|0|3.1
arlow|Lime white|F1ECDF,E8E0CE|8A6A4C|0|0|0|b|3|0|0|3.1
arlow|Clay|C09468,B28458|E8D2AC|0|0|2|p|2|1|0|3.0
armid|Sand flats|DCC8A4,D0BA92|A67E52|1|0|0|p|3|2|0|3.0
armid|White flats|EFEAE0,E2DCCE|6F8E9A|1|0|0|g|2|1|2|3.0
arhigh|Gulf blue|6F98B4,82A8C0|EDEFEF|3|0|0|n|0|4|5|3.0
arhigh|Gulf gold|A8905E,B8A070|F0E4C4|3|0|0|n|0|4|6|3.0
arhigh|White tower|F0F0EC,E6E6E2|6A8A9C|2|0|1|g|1|2|2|2.9
eulow|Pale render|EFEAE0,E4DCCB,E9DFC8|A8A296|1|0|0|b|3|0|3|2.6
eulow|Brick terrace|94543E,A2624A,7E4A3A|EDE8DC|1|1|0|n|0|0|3|2.5
eulow|Oxide red|A2483A,8E4034|F2EEE4|1|0|0|n|0|3|3|2.6
eulow|Ochre house|DDB878,D2AA68|F4EDDC|1|0|0|n|0|0|3|2.6
eulow|Timber slats|C2A27C,8A6A4C|3A3E40|2|0|2|g|2|7|0|2.8
eumid|Rendered block|EDE6D6,DCD4C2|A8A296|1|0|0|b|2|2|0|2.8
eumid|Clinker flats|8A5442,74463A|DAD6CE|1|1|0|b|5|0|0|2.8
eumid|Panel block|D8DADA,C8CCCC|7A93A6|1|0|1|p|1|2|0|3.0
euhigh|Glass office|8FA3AD,9DB0BC|E9ECEC|3|0|0|n|0|4|2|3.0
euhigh|Stone grid|D6D0C2,C8C2B4|7A766C|2|0|0|n|0|3|2|2.8
euhigh|Dark tower|4E5A62,5C6870|D8DCDD|3|0|0|n|0|2|5|3.0
lalow|Sun yellow|E8B84A,DDA93C|F6F0E0|0|0|0|b|3|0|0|2.8
lalow|Turquoise|58A8A0,6FB8AE|F6F0E0|0|0|0|b|1|0|0|2.8
lalow|Coral|D9785C,CC6A50|F6F0E0|0|0|0|b|3|2|0|2.8
lalow|Violet|9A7AB0,8A9AC4|F6F0E0|0|0|0|b|5|0|0|2.8
lalow|Bare brick|A8654A,B4704E|C9BCA8|0|1|0|p|2|0|0|2.9
lamid|White flats|F0EEE6,E2E0D8|5F8FA8|1|0|1|g|1|2|4|3.0
lamid|Mosaic flats|C9D3CC,B8C8CC|7A5A44|1|2|0|g|2|1|2|3.0
inlow|Cream flats|EADDB8,E0D0A4|A85A3A|0|0|0|p|1|2|0|2.9
inlow|Pink wash|D99A8A,CC8878|F2E6D4|0|0|0|b|1|1|0|2.9
inlow|Blue wash|8FB0C8,7FA4C0|F2F0E8|0|0|0|b|3|0|0|2.9
inmid|Monsoon grey|C4C2B8,B4B2A8|8A5A44|0|0|0|p|1|2|0|3.0
inmid|Society flats|E9DCC6,DCCDB4|7A5A8A|1|0|0|g|2|1|0|3.0
ealow|Shophouse|E9D8B8,B8D0C4,E0B8A8|F6F2E6|1|0|0|b|1|1|0|2.6
ealow|White tile|E8E9E6,DADCD9|6A8A7A|1|2|0|b|1|2|0|2.7
eamid|Tiled slab|D8D2C4,C8CEC8|A86A54|0|2|0|p|3|1|0|2.8
eamid|Pastel slab|D9C4BC,BCCED6|F2F0EA|0|2|0|g|1|0|0|2.8
eahigh|Pastel tower|E2CFC4,C4D4D8,DCD8C0|A86A54|1|2|0|g|6|1|0|2.7
eahigh|White tower|EDEDE8,DEDEDA|6F8E9A|1|2|0|g|3|3|2|2.7
eahigh|Harbour glass|8AA6B4,7C98A8|EDEFEF|3|0|0|n|0|4|5|3.0"""
    private val SETS: Map<String, List<Design>> by lazy { SOURCE.lines().groupBy({ it.substringBefore('|') }) { read(it) } }
    fun read(l: String): Design { val p = l.split('|'); val n = { i: Int -> p[i].toInt() }
        return Design(p[1], p[2].split(',').map { it.toInt(16) }.toIntArray(), p[3].toInt(16), n(4), n(5), n(6), when (p[7]) { "g" -> K.GLASS; "b" -> K.RAIL; "p" -> K.PLASTER; "w" -> CLOSED; else -> 0f }, n(8), n(9), n(10), p[11].toFloat()) }

    /** Which one a house is; the blocks of an estate, being as high as each other, are alike. [south]: the hot plain of Çukurova; [west]: Thrace. */
    fun pick(b: SBuilding, x: Float, y: Float, south: Boolean, west: Boolean): Design {
        if (b.kind == "school" || b.kind == "hospital") return (if (StreetCulture.land == StreetCulture.Land.TURKEY && StreetShapes.mix(b.skin, 97) % 10 < 8) SETS.getValue("public").let { it[StreetShapes.mix(b.skin, 95) % it.size] } else StreetOrders.campus(b)); StreetOrders.of(b, StreetShapes.mix(b.skin, 53))?.let { return it }
        // every land builds in its own way: brick, limestone and stepped towers in America, tiled slabs in Japan and China, sandstone in Arabia, bright walls in Latin America
        val size = if (b.height > 45f || b.kind == "office" && b.height > 24f) "high" else if (b.height > 21f) "mid" else "low"
        val own = when (StreetCulture.land) { StreetCulture.Land.AMERICA -> "us"; StreetCulture.Land.JAPAN -> "jp"; StreetCulture.Land.ARAB, StreetCulture.Land.AFRICA -> "ar"; StreetCulture.Land.LATIN -> "la"; StreetCulture.Land.INDIA -> "in"; StreetCulture.Land.EASTASIA -> "ea"; StreetCulture.Land.TURKEY -> ""; else -> "eu" }
        val theirs = if (own.isEmpty()) null else SETS[own + size] ?: SETS[if (size == "high") "ushigh" else own + "low"]; val l = theirs ?: SETS.getValue(size)
        val estate = b.height > 24f; val q = if (estate) StreetShapes.mix(kotlin.math.floor(x / 160f).toInt() * 5 + b.levels / 3, kotlin.math.floor(y / 160f).toInt()) else StreetShapes.mix(b.skin, 41)
        if (theirs == null && b.height <= 21f && q % 7 > 3) { if (south) return l[6 + q / 3 % 4]; if (west) return l[q / 3 % 6] }
        return l[q / 7 % l.size] }
    /** What a builder of flats puts up by the row: nothing an architect signed (null where the houses of another land stand). */
    fun plain(b: SBuilding): Design? { if (StreetCulture.land != StreetCulture.Land.TURKEY) return b.modern; val d = b.modern; val l = SETS.getValue(if (b.height > 45f) "high" else if (b.height > 21f) "mid" else "low"); return if (d != null && d in l) d else l[StreetShapes.mix(b.skin, 43) % l.size] }
    /** The design of [b] standing there: the same on the map as in the street. */
    /** The halls of the state are no flats: each in a way of its own, the blocks of one hall alike. */
    private fun hall(b: SBuilding): Design { val l = SETS.getValue("hall"); return if ("Sadık Ahmet" in b.name) l[0] else l[1 + StreetShapes.mix(b.name.replace(Regex("\\d.*"), "").trim().let { if (it.length < 4) b.skin else it.hashCode() and 0x7fffffff }, 97) % (l.size - 1)] }
    fun at(b: SBuilding, la: Double, lo: Double) = if (StreetDorm.fits(b)) hall(b) else pick(b, (lo * 84000).rem(1e5).toFloat(), (la * 110540).rem(1e5).toFloat(), la in 36.0..37.7 && lo in 31.5..36.6, la > 40.3 && lo < 28.4)
    /** A wall of such a house for the 3D map, [w] wide, in few pieces, the front at the low y (see StreetFronts.blocks): [fine] 2 with rails and frames, 0 only its windows and bands. */
    fun blocks(d: Design, w: Double, deep: Double, h: Double, s: Int, fine: Int): List<StreetFronts.Block> { val out = ArrayList<StreetFronts.Block>(); val y = -deep / 2; val c = color(d, s); val t = d.accent; val pane = 0x34445E
        fun box(x0: Double, x1: Double, o0: Double, o1: Double, z0: Double, z1: Double, col: Int) { if (x1 - x0 > .02 && z1 - z0 > .02) out += StreetFronts.Block(listOf(x0 to y - o1, x1 to y - o1, x1 to y - o0, x0 to y - o0), z0, z1, col) }
        val gf = min(h, 3.1); val fl = max(1, ((h - gf + .2) / 3.05).toInt()); val fh = (h - gf) / (fl + .1); val n = max(1, (w / d.cell).toInt()); val cw = w / n; val a = -w / 2
        val ww = when (d.window) { 3 -> cw * .94; 2 -> cw * .74; 1 -> cw * .56; else -> cw * .42 }; val lo = if (d.window == 3) .06 else if (d.window == 2) .1 else .3
        box(a + (cw - ww) / 2, w / 2 - (cw - ww) / 2, 0.0, .05, gf * .25, gf * .8, pane); if (d.pattern >= 10 && fine >= 0) StreetOrders.blocks(d, w, gf, h, fl, fh, n, s, fine, ::box); for (q in 1 until n) box(a + q * cw - (cw - ww) / 2, a + q * cw + (cw - ww) / 2, 0.0, .08, .05, gf - .05, c)
        for (f in 0 until fl) box(a + (cw - ww) / 2, w / 2 - (cw - ww) / 2, 0.0, .06, gf + (f + lo) * fh, gf + (f + .84) * fh, pane)
        if (d.window < 3 || fine > 0) for (q in 1 until n) { val half = max(.04, (cw - ww) / 2); box(a + q * cw - half, a + q * cw + half, 0.0, .1, gf, h, if (d.pattern == 1 && q % 2 == 0) t else c) }
        if (d.pattern == 6) box(a, a + min(cw * (n / 2), w * .5) * .12 + .2, 0.0, .12, gf, h, t); if (d.pattern == 2 || d.pattern == 3) for (f in 0..fl) box(a, w / 2, 0.0, .12, gf + f * fh - .12, gf + f * fh + .1, t)
        if (d.pattern == 3 || d.pattern == 4) for (q in 0..n) { val x = a + q * cw; box(max(a, x - .09), min(w / 2, x + .09), 0.0, if (d.pattern == 4) .3 else .13, gf, h, t) }
        if (d.pattern == 8) for (q in 1 until n) for (f in 0 until fl) { val k = StreetShapes.mix(s + q * 13, f * 7 + 1) and 0xffff; if (k % 100 < 36) box(a + q * cw - cw * .22, a + q * cw + cw * .22, 0.0, .13, gf + f * fh, gf + (f + 1) * fh, if (k / 300 % 5 < 2) 0xE58A32 else t) }
        if (d.pattern == 5) { box(a, a + .35, 0.0, .5, gf, h, t); box(w / 2 - .35, w / 2, 0.0, .5, gf, h, t); box(a, w / 2, 0.0, .5, h - .3, h + .1, t) }
        if (d.balcony > 0 && fine >= 0) { val rail = when (d.rail) { K.GLASS -> 0xA9C2CC; K.RAIL -> 0x3A3E42; else -> c }
            for (f in 0 until fl) { val z = gf + f * fh; fun one(x0: Double, x1: Double) { if (x1 - x0 < .9) return; box(x0, x1, 0.0, 1.05, z - .14, z + .04, t); if (fine > 0) { box(x0, x1, .99, 1.05, z + .04, z + .98, rail); if (fine > 1) { box(x0, x0 + .06, 0.0, 1.0, z + .04, z + .98, rail); box(x1 - .06, x1, 0.0, 1.0, z + .04, z + .98, rail) } } else box(x0, x1, .8, 1.05, z + .04, z + .9, rail) }
                when (d.balcony) { 1 -> one(a + .1, w / 2 - .1); 3 -> { one(a + .1, a + min(cw, w / 2) - .1); if (n > 1) one(w / 2 - cw + .1, w / 2 - .1) }; 5 -> if (f % 2 == 0) one(a + .1, a + w * .52) else one(a + w * .48, w / 2 - .1); else -> { var q = if (n > 2) 1 else 0; while (q < n) { one(a + q * cw + .12, a + (q + 1) * cw - .12); q += 2 } } } } }
        return out }
    fun color(d: Design, s: Int) = StreetTrue.calm(d.walls[s % d.walls.size]).let { if (d.pattern >= 10 && (it shr 8 and 255) > 0xD4) StreetWorld.shade(it, .87f) else it }
    fun style(d: Design) = d.window or (d.panel shl 4) or (d.skin shl 6)
    private fun dark(c: Int, f: Float) = StreetWorld.shade(c, f)

    /** What is laid on a wall of length [l] between the ground floor [gf] and the top [h], [fl] floors of [fh]; [px], [py] lead along the wall and out of it. [room]: how far something may lean out. */
    fun raise(d: Design, m: SMesh, x: SMesh, s: Int, l: Float, gf: Float, h: Float, fl: Int, fh: Float, cells: Int, px: (Float, Float) -> Float, py: (Float, Float) -> Float, room: Float, face: Boolean, fine: Boolean) {
        if (d.pattern >= 10) { StreetOrders.raise(d, m, x, s, l, gf, h, fl, fh, cells, px, py, room, fine); return }
        val ux = (px(l, 0f) - px(0f, 0f)) / l; val uy = (py(l, 0f) - py(0f, 0f)) / l; val cw = l / cells
        fun slab(o: SMesh, a: Float, e: Float, o0: Float, o1: Float, z0: Float, z1: Float, c: Int, k: Float = K.PLASTER) { if (e - a > .02f && z1 > z0) o.block(px((a + e) / 2, (o0 + o1) / 2), py((a + e) / 2, (o0 + o1) / 2), ux, uy, e - a, o1 - o0, z0, z1, c, k) }
        fun side(a: Float, o1: Float, z0: Float, z1: Float, c: Int, k: Float) = x.wall(px(a, 0f), py(a, 0f), px(a, o1), py(a, o1), z0, z1, c, k, 0f, o1, 0f, 1f)
        val wall = color(d, s); val acc = d.accent
        // what divides the front: big things, seen from afar as well
        when (d.pattern) {
            1 -> for (q in 0..cells) if ((q + s) % 3 == 0) slab(m, max(0f, q * cw - .42f), min(l, q * cw + .42f), .0f, .07f, gf, h + .3f, acc)
            2 -> for (f in 0..fl) slab(m, 0f, l, 0f, if (d.balcony == 1) .1f else .16f, gf + f * fh - .16f, min(h + .1f, gf + f * fh + .22f), acc)
            3 -> { for (q in 0..cells) if (q % 2 == 0 || q == cells) slab(m, max(0f, q * cw - .16f), min(l, q * cw + .16f), 0f, .3f, gf - .1f, h + .2f, if (d.rail == 0f) wall else acc); for (f in 0..fl) if (f % 2 == 0 || f == fl) slab(m, 0f, l, 0f, .3f, gf + f * fh - .14f, gf + f * fh + .16f, if (d.rail == 0f) wall else acc) }
            4 -> for (q in 0..cells * 2) slab(m, max(0f, q * cw / 2 - .05f), min(l, q * cw / 2 + .05f), 0f, .34f, gf, h + .8f, acc, K.PANEL)
            5 -> if (l > 6f) { val a = l * (if (s % 2 == 0) .06f else .3f); val e = l * (if (s % 2 == 0) .7f else .94f); val z1 = min(h - .3f, gf + fh * max(2, fl - 1)); for (g in floatArrayOf(a, e)) slab(m, g - .2f, g + .2f, 0f, .55f, gf, z1, acc); slab(m, a - .2f, e + .2f, 0f, .55f, z1, z1 + .4f, acc); slab(m, a - .2f, e + .2f, 0f, .55f, gf - .1f, gf + .22f, acc) }
            6 -> slab(m, if (s % 2 == 0) 0f else l * .58f, if (s % 2 == 0) l * .42f else l, 0f, .035f, gf, gf + .01f, acc)
            8 -> { val low = fl < 4; fun panel(a: Float, e: Float, z0: Float, z1: Float, c: Int) { m.wall(px(a, .06f), py(a, .06f), px(e, .06f), py(e, .06f), z0, z1, c, K.PLASTER, 0f, e - a, z0, z1) }; val r = StreetShapes.mix(s, (l * 10).toInt())
                // the low house of the dining hall has narrow upright bands, the tall ones a patch here and there, more of them at the narrow ends
                if (low) { for (q in 1 until cells) if ((q + r) % 3 == 0) panel(q * cw - .38f, q * cw + .38f, .5f, h - .1f, acc) }
                else for (q in 1 until cells) { var f = 0; while (f < fl) { val k = StreetShapes.mix(r + q * 13, f * 7 + 1) and 0xffff; val tall = if (k / 100 % 3 == 0) 2 else 1; if (k % 100 < (if (l < 19f) 46 else 34)) { panel(q * cw - cw * .225f, q * cw + cw * .225f, gf + f * fh + .02f, min(h - .05f, gf + min(fl, f + tall) * fh - .02f), if (k / 300 % 5 < 2) 0xE58A32 else acc); f += tall } else f++ } } }
            7 -> if (fine) for (f in 0 until fl) for (q in 0 until cells) { val a = (q + (if ((q + f + s) % 3 == 0) .02f else .72f)) * cw; val z = gf + f * fh; for (i in 0 until 7) slab(x, a, a + cw * .26f, .02f, .09f, z + .5f + i * .28f, z + .68f + i * .28f, acc) } }
        if (!face || room < 1.1f || d.balcony == 0 || l < 4.5f) return
        val dp = min(room - .2f, if (d.balcony == 4) 1.7f else if (d.balcony == 1) 1.25f else 1.35f)
        /** One balcony from [a] to [e] on floor [f]. */
        fun one(a: Float, e: Float, f: Int, sides: Boolean) { val z = gf + f * fh; if (z + fh > h + .4f) return; val r = StreetShapes.mix(s, f * 31 + (a * 4).toInt())
            slab(m, a, e, 0f, dp, z - .12f, z + .1f, if (d.pattern == 2) acc else 0xE8E6E1); val c = when (d.rail) { K.GLASS -> 0x6B8B96; K.RAIL -> 0x2B2F33; else -> if (d.pattern == 6 || d.pattern == 1) acc else dark(wall, .97f) }
            if (d.rail == CLOSED && r % 6 != 0) { val c1 = if (d.pattern == 2) dark(wall, .97f) else if (d.pattern in 1..6) acc else dark(wall, .95f); val o = dp - .04f; val z0 = z + .1f; val z1 = z + .98f; val z2 = z + fh - .12f; x.wall(px(a, o), py(a, o), px(e, o), py(e, o), z0, z1, c1, K.PLASTER); side(a, o, z0, z1, c1, K.PLASTER); side(e, o, z0, z1, c1, K.PLASTER); x.wall(px(a, o), py(a, o), px(e, o), py(e, o), z1, z2, 0x51626A, K.GLASS); side(a, o, z1, z2, 0x51626A, K.GLASS); side(e, o, z1, z2, 0x51626A, K.GLASS)
                val fr = if (r % 5 == 0) 0x6A4A36 else 0xF0F0EC; if (fine) { val n = max(2, ((e - a) / .85f).toInt()); for (i in 0..n) { val g = a + (e - a) * i / n; slab(x, max(a, g - .035f), min(e, g + .035f), o - .02f, o + .03f, z1, z2, fr, K.PANEL) }; slab(x, a, e, o - .03f, o + .05f, z1 - .04f, z1 + .04f, fr, K.PANEL); slab(x, a, e, o - .02f, o + .03f, z2 - .10f, z2, fr, K.PANEL); if (r % 4 == 0) slab(x, a + .1f, e - .1f, o - .10f, o - .06f, z1 + .75f, z2 - .1f, intArrayOf(0xE9DCC4, 0xD8C0B0, 0xC9D4DA)[r / 4 % 3], K.FLAT) }; return }
            val rk = if (d.rail == CLOSED) K.PLASTER else d.rail
            // closed in with glass by those who live there, now and then
            if (r % 9 == 0 && e - a < 5f) { x.wall(px(a, dp - .04f), py(a, dp - .04f), px(e, dp - .04f), py(e, dp - .04f), z + .1f, z + fh - .12f, 0x3A4A52, K.GLASS); side(a, dp - .04f, z + .1f, z + fh - .12f, 0x3A4A52, K.GLASS); side(e, dp - .04f, z + .1f, z + fh - .12f, 0x3A4A52, K.GLASS); return }
            x.wall(px(a, dp - .04f), py(a, dp - .04f), px(e, dp - .04f), py(e, dp - .04f), z + .1f, z + 1.05f, c, rk, 0f, e - a, 0f, 1f); if (!sides) { side(a, dp - .04f, z + .1f, z + 1.05f, c, rk); side(e, dp - .04f, z + .1f, z + 1.05f, c, rk) }
            slab(x, a, e, dp - .08f, dp, z + 1.04f, z + 1.1f, if (rk == K.PLASTER) 0xD6D3CB else 0x8A9095, K.PANEL); if (!fine) return
            when (r / 9 % 8) {
                0, 1 -> { var g = a + .3f; var i = 0; while (g + .4f < e && i < 6) { x.wall(px(g, dp + .02f), py(g, dp + .02f), px(g + .36f, dp + .02f), py(g + .36f, dp + .02f), z + .5f, z + 1.02f, intArrayOf(0xEDE9E0, 0x4F7AC9, 0xC94F4F, 0xE6C35A, 0x6FA38A, 0x2E3440)[(r + i) % 6], K.FLAT); g += .46f; i++ } }
                2 -> StreetShapes.bush(x, px(a + .32f, dp - .3f), py(a + .32f, dp - .3f), z + .32f, .24f, r); 3 -> { slab(x, e - 1f, e - .5f, .4f, .9f, z + .55f, z + .6f, 0xF2F2EE); slab(x, e - .8f, e - .7f, .6f, .7f, z + .1f, z + .55f, 0xF2F2EE) }
                4 -> slab(x, a + .1f, a + .95f, .06f, .4f, z + 1.7f, z + 2.25f, 0xECECE8, K.PANEL)
                5, 6 -> if (d.balcony == 4 || d.balcony == 2) { val aw = intArrayOf(0xC0563C, 0x3F7A5C, 0xD9A441, 0x3D6A94)[s % 4]; x.quad(px(a, .06f), py(a, .06f), z + fh - .3f, px(e, .06f), py(e, .06f), z + fh - .3f, px(e, dp + .25f), py(e, dp + .25f), z + fh - .95f, px(a, dp + .25f), py(a, dp + .25f), z + fh - .95f, aw); x.quad(px(e, .06f), py(e, .06f), z + fh - .32f, px(a, .06f), py(a, .06f), z + fh - .32f, px(a, dp + .25f), py(a, dp + .25f), z + fh - .97f, px(e, dp + .25f), py(e, dp + .25f), z + fh - .97f, dark(aw, .7f)) } } }
        when (d.balcony) {
            1 -> for (f in 0 until fl) { val n = max(1, (l / (cw * 2)).toInt()); for (q in 0 until n) one(.08f + (l - .16f) * q / n, .08f + (l - .16f) * (q + 1) / n, f, q in 1 until n - 1); if (fine) for (q in 1 until cells) if (q % 2 == 0) slab(x, q * cw - .05f, q * cw + .05f, 0f, dp - .06f, gf + f * fh + .1f, gf + (f + 1) * fh - .12f, 0xDCDAD4) }
            2, 4 -> { val per = if (cells < 3) 2 else 3; for (q in 0 until cells) if (q % per == (s + 1) % per || cells == 1) { val a = q * cw + .08f; val e = (q + 1) * cw - .08f; for (f in 0 until fl) one(a, e, f, true); for (g in floatArrayOf(a, e)) slab(m, g - .09f, g + .09f, 0f, dp, gf - .1f, min(h, gf + fl * fh), if (d.balcony == 4) wall else acc) } }
            3 -> for (f in 0 until fl) { val w = min(cw * 1.1f, l * .4f); one(.05f, w, f, false); if (l > 8f) one(l - w, l - .05f, f, false) }
            5 -> for (f in 0 until fl) { val w = l * .46f; if ((f + s) % 2 == 0) one(.1f, w, f, false) else one(l - w, l - .1f, f, false) }
            6 -> { val q = min(l * .3f, 2.1f); for (f in 0 until fl) for (a in if (l > 9f) floatArrayOf(l * .25f, l * .75f) else floatArrayOf(l / 2)) { val z = gf + f * fh; if (z + fh > h + .4f) continue; val n = 8; for (i in 0 until n) { val t0 = Math.PI.toFloat() * i / n; val t1 = Math.PI.toFloat() * (i + 1) / n; val a0 = a - kotlin.math.cos(t0) * q; val a1 = a - kotlin.math.cos(t1) * q; val o0 = kotlin.math.sin(t0) * dp; val o1 = kotlin.math.sin(t1) * dp
                m.wall(px(a0, o0), py(a0, o0), px(a1, o1), py(a1, o1), z - .12f, z + .1f, acc, K.PLASTER); x.wall(px(a0, o0), py(a0, o0), px(a1, o1), py(a1, o1), z + .1f, z + 1.05f, 0x2B2F33, K.RAIL, i * .6f, i * .6f + .6f, 0f, 1f)
                m.quad(px(a, 0f), py(a, 0f), z + .1f, px(a1, o1), py(a1, o1), z + .1f, px(a0, o0), py(a0, o0), z + .1f, px(a, 0f), py(a, 0f), z + .1f, 0xD8D6D0, K.PLASTER); m.quad(px(a, 0f), py(a, 0f), z - .12f, px(a0, o0), py(a0, o0), z - .12f, px(a1, o1), py(a1, o1), z - .12f, px(a, 0f), py(a, 0f), z - .12f, 0xBDBAB2, K.PLASTER) } } } } }

    /** What stands on the roof, in the middle of the box [q] round the house (its middle, direction, length, width). */
    fun top(d: Design, b: SBuilding, q: FloatArray, m: SMesh, near: Boolean) { val h = b.height; val c = color(d, b.seed); val rr = sqrt(b.area)
        fun has(u: Float, v: Float) = floatArrayOf(-1f, 1f).all { i -> floatArrayOf(-1f, 1f).all { j -> b.has(q[0] + q[2] * u * i - q[3] * v * j, q[1] + q[3] * u * i + q[2] * v * j) } }
        var u = q[4] / 2 - 1.6f; var v = q[5] / 2 - 1.6f; var n = 0; while (!has(u, v) && n++ < 7) { u *= .85f; v *= .85f }; if (n > 7 || u < 1.4f || v < 1.4f || rr < 8f) return
        fun at(a: Float, o: Float, f: (Float, Float) -> Unit) = f(q[0] + q[2] * a - q[3] * o, q[1] + q[3] * a + q[2] * o)
        if (d.top >= 10) { StreetOrders.top(d, b, q, m, u, v); return }
        when (d.top) {
            1 -> { at(0f, 0f) { x, y -> m.style = 3; for (i in 0 until 4) { val sx = if (i % 2 == 0) u else v; val sy = if (i % 2 == 0) v else u; val e = if (i < 2) 1f else -1f; val dx = if (i % 2 == 0) q[2] * e else -q[3] * e; val dy = if (i % 2 == 0) q[3] * e else q[2] * e
                val ox = x + dy * sy; val oy = y - dx * sy; m.wall(ox - dx * sx, oy - dy * sx, ox + dx * sx, oy + dy * sx, h, h + 2.8f, dark(c, .9f), K.FACADE, 24f, 24f + max(1f, sx / 1.5f), 1f, 2f) }; m.style = 255; m.block(x, y, q[2], q[3], u * 2 + 1.5f, v * 2 + 1.5f, h + 2.8f, h + 3.05f, d.accent, K.PLASTER) } }
            2 -> { val z = min(5f, 2.2f + h * .03f); for (e in floatArrayOf(-1f, 1f)) { for (i in -2..2) at(u * i / 2f, v * e) { x, y -> m.block(x, y, q[2], q[3], .3f, .3f, h, h + z, d.accent, K.PANEL) }; at(0f, v * e) { x, y -> m.block(x, y, q[2], q[3], u * 2 + .3f, .34f, h + z, h + z + .4f, d.accent, K.PANEL) }; at(u * e, 0f) { x, y -> m.block(x, y, q[2], q[3], .34f, v * 2, h + z, h + z + .4f, d.accent, K.PANEL) } }; at(0f, 0f) { x, y -> m.block(x, y, q[2], q[3], u, v, h, h + z * .8f, dark(c, .85f), K.PLASTER) } }
            4 -> { for (i in 0 until 7) at(-u * .8f + u * 1.6f * i / 6f, 0f) { x, y -> m.block(x, y, q[2], q[3], .12f, v * 1.5f, h + 2.5f, h + 2.66f, 0x8A6446, K.WOOD) }; for (e in floatArrayOf(-1f, 1f)) for (g in floatArrayOf(-1f, 1f)) at(u * .8f * e, v * .7f * g) { x, y -> m.block(x, y, q[2], q[3], .16f, .16f, h, h + 2.5f, 0x8A6446, K.WOOD) }
                if (near) for (i in 0 until 4) at(u * (.75f - i * .5f), v * .85f) { x, y -> m.block(x, y, q[2], q[3], .9f, .4f, h, h + .45f, 0xD8D5CD, K.PLASTER); StreetShapes.bush(m, x, y, h + .4f, .35f, b.seed + i) } }
            // a tower that steps back as it rises, floor by floor, to a spire
            6 -> { var z = h; var k = .78f; val up = min(34f, h * .16f); for (t in 0 until (if (h > 60f) 3 else 1)) { val z1 = z + up * (1f - t * .25f) / (if (h > 60f) 2.2f else 3f); val su = u * k; val sv = v * k
                at(0f, 0f) { x, y -> m.style = style(d); for (i in 0 until 4) { val sx = if (i % 2 == 0) su else sv; val sy = if (i % 2 == 0) sv else su; val e = if (i < 2) 1f else -1f; val dx = if (i % 2 == 0) q[2] * e else -q[3] * e; val dy = if (i % 2 == 0) q[3] * e else q[2] * e; val ox = x + dy * sy; val oy = y - dx * sy
                    m.wall(ox - dx * sx, oy - dy * sx, ox + dx * sx, oy + dy * sx, z, z1, c, K.FACADE, 24f, 24f + max(1f, (sx * 2 / d.cell).toInt().toFloat()), 1f, 1f + max(1f, ((z1 - z) / 3.1f).toInt().toFloat())) }
                    m.style = 255; m.block(x, y, q[2], q[3], su * 2 + .5f, sv * 2 + .5f, z1 - .1f, z1 + .5f, d.accent, K.PLASTER) }; z = z1 + .4f; k *= .72f }
                if (h > 60f) at(0f, 0f) { x, y -> val r = min(u, v) * k * .8f; m.limb(x, y, z, x, y, z + up * .8f, r, r, .15f, .15f, 8, 0x8D99A5, K.LEAD, false); m.post(x, y, .12f, z + up * .8f, z + up * 1.5f, 0xB8B8B8, K.FLAT, 6) } }
            5 -> at(0f, 0f) { x, y -> m.block(x, y, q[2], q[3], min(6f, u), min(4.5f, v), h, h + 3.4f, d.accent, K.PLASTER); m.block(x, y, q[2], q[3], min(6f, u) + .1f, min(4.5f, v) + .1f, h + 2.7f, h + 2.95f, 0xFFE2A8, K.GLOW) } } }
}
