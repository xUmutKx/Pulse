package com.umutk.pulse.extras.maps

/**
 * How people really put clothes together: two hundred and more ways of dressing, each with its own pieces, colours, patterns, shoes and small things. An outfit of the
 * street is drawn from one of them, so that what is worn goes together and two neighbours do not look alike.
 */
internal object StreetStyles {
    /** The colours by a letter. */
    private const val KEYS = "kwcbujlgohntrmpqvyadsefixz123"
    private val HUES = intArrayOf(0x17161A, 0xEDEAE4, 0xE4D8C0, 0x26304A, 0x4A617E, 0x5A7596, 0xA9BBD2, 0x4F6650, 0x6A6B48, 0xB8A57E, 0x5A4232, 0xA9835A, 0x9A3038, 0x5A1F2A, 0xDE9CAA, 0xEBCBCB, 0x5E4A78, 0xB9A9CC, 0x8A8D90, 0x3A3D42, 0xC4C7CA, 0xA8C6B4, 0x4A7A7A, 0xB88A3A, 0xB8683A, 0xDCC476, 0xC8507A, 0x3F6AB0, 0x9ABF4A)
    /**
     * Who (f, m, b for both) | seasons (0 summer, 1 between, 2 winter) | tops | below | on the feet | colours above | below | pattern above | below | shoes |
     * hats | glasses | bags | jewellery | neck | paint | hair (empty is anyone's). The numbers are those of [SWear].
     */
    private const val LIST = """
f|01|24,9|8,11|1,5|k|kd|0|0|k|0,0,18|0|0,3|12,14|1,2|1|3,16,18||
f|01|27,29|5,12|4,5|k|k|0|0|k|13,0|0|0,7|8,12|2|2|16,15,17|
f|01|25|0,6|1|kwr|jdk|0,9|2|km|0|0,2|3|1,12|1,2|1|17,18|
f|012|15|4,5|4,5|mkv|k|0|0|k|0,13|0|0|13,12|2|2|17,16,18|
f|12|26|9,7|0,1|pqcy|pqyw|0|0|w|0,12|0,1|0|1|1|1|17,3|
f|01|23|10|1|sqlw|pqyh|3,0|0,1|cw|0,12|1,0|0,7|1,4|1|1|13,6,3|
f|0|25|12|0|rp|r1mp|9,2|0|kc|0|0|12|3,1|1|1|18,17|
f|12|14|13|2,5|kdm|nmgd|0|1|mk|0|0|11,3|0,4|0|1|3,17,6|
f|01|29,27|12,1|5,2|k|k|0|0|k|0|0|3|1,4|1|1|18,16|
b|01|9|11,8|1,4|k|kd|0|0|k|18,4|0|0|2,14|0|0|18,3,11|
f|12|28|4|5,1|wcs|dkb|0|0|k|0|0|2,3|4,2|0|1|18,16|
f|12|26|2,7|2,5|bdu|kd|8|1|k|0|0|2|2,12|0|1|18,16|
f|01|28|13,9|1,0|wl|bmgd|0|1|kw|0,3|0,1|7,5|0|0|0|4,15,3|
f|12|19|1,2,13|1,0|bmgc|dhnb|0|1|kn|0,6|0,1|5,11|3,1|0|0|3,17,9|
f|12|31|13,2|1,2|kjg|rdk|0,9|1|k|0,4|0|7,1|14,12|0|2|15,6|
f|01|10|1|0|wqle|wqle|5,0|0|wc|5,0|0|4|1,3|1|0|17,18|
f|01|29|1,12|0,1|wqcy|wqcy|5,0|0|wn|5,12|0|4|3|1|0|18,15|
f|0|25|4|0|wczx|wcoh|5,0|6|tc|5|2,0|4|1,7|1|0|17,18|
f|0|24|0,6|0|wclz|jlc|1,3|2|w|1,0|2,7|0,6|4,1|1|0|9,4|
f|0|9|3|0|wrbz|jlw|1,0,5|2|w|1,5|2|4,6|1|1|0|4,9,15|
f|01|24|13,9|1,5|kp1|rkbg|0,1|1|k|0|0|3|12,8|2|2|15,16|
f|12|22|7,9|1|cpye|wqya|0,8|0|w|4,12|1,0|7|0|0|0|6,3|
f|2|11|7,2|3|pqye|wkd|0|0|wc|15,14,4|0|0,7|11|0|1|3,17|
f|2|11|0,8|3,1|kcst|jkh|0|2|kt|4,18|0|0|0|0|0|4,18|
f|2|13|2,13|2,5|cntk|km|0|1|kn|14,0|0|11,12|0,5|0|1|17,9|
f|2|20|1,2|2|cthn|kcn|0|1|kn|6,16|0|11,3|11|0|1|3,17|
f|2|20|6|1|tkac|cwda|0|0|kc|0|0,4|5,4|1,11|0|1|9,6|
f|2|12|7,10|3|ogh|kcw|0|0|nt|14,4|0|7,1|0|0|0|17,3|
f|2|4|2,13|2|rmbk|kd|9,0|1|k|6,16|0|3,11|11|0|1|6,16|
f|12|18|0,2|1|hck|jkd|0|2|nk|0,2|2,0|11,5|1,11|0|1|9,3|
f|12|3|13,1|0,1|dhnb|dhnb|9,4|1|kn|0|1,0|5|4,1|0|0|9,4,6|
f|12|3|6,0|0|kabc|kabc|0,4|3|k|0|0,1|5,11|6,4|1|1|9,3|
f|01|30|1,9|0|rbgk|wdk|0|0|w|1,0|0|7,1|0|0|0|4,15,9|
b|01|30|0,6|0|bgmk|jhk|0|2|w|1,4|0|1|14,0|0|0||
f|01|2|7,3|0|aypb|kwd|0|0|w|1,3|0|6|0|0|0|4,9|
b|01|2|0,11|0|adkg|kdo|0,7|0,4|wk|1,4,3|0|1,6|14|0|0||
b|01|0|11,8|0,1|kwdo|okh|7,0|4,0|wk|8,1|2,0|6,3|14|0|0||
b|01|31|0,6|0,1|jul|jkc|0|2|wn|1,0|0,2|3|1,14|0|0||
b|12|31|0,8|1|rgbn|jkd|9|2|nt|4,1|0|1|14,0|0|0||
b|12|31|0,6|1|hotn|bjn|0|2,5|nt|4,2|0,1|3|6|0|0||
b|12|22|0,6|0|cnga|jhd|0,1|2,5|wn|4,0|0,1|3,4|0|0|0||
b|2|11|0,11|1,3|kxbog|kdj|0|0,2|kt|4,18,16|0|1|0|0|0||
b|2|12|0,8|1,3|ogbk|jkh|0|2,4|nt|14,4|0|1|0|0|0||
b|12|21|0,11|1|xbokn|jkh|0|2,5|nt|4,1|0|1,8|0|0|0||
b|12|17|0,8|1,4|k|kdj|0|2,0|k|0,4|2,0|0|14,9|0|0||
b|01|8|0,6|0|nabg|hjd|1,0|2,5|wn|0,2|1|3|6|0|0||
b|01|1|0|0|wluq|jhbd|2,4,0|2|wn|0|0,1|3|6|0|0||
b|12|14|0,6|1|kcnab|dkhn|0|0,3|kn|0,16|1,0|3|1,6|0|0||
m|12|28|0,6|0|wlc|dkbn|4,0|3,0|kn|0|1,0|5,3|6|0|0|10,12,0|
m|12|19|0,6|0|bgmn|hdn|0|5,0|nk|2,0|1|5|6|0|0|10,13|
m|12|3|0|0|bdakn|bdakn|4,9,0|3|kn|0,7|0,1|5,0|6|0|0|10,0,12|
m|12|3|6|0|chon|chon|9,0|1,5|kn|2,7|1,2|0|6|1|0|13,11,10|
m|2|20|0,6|1|tkabc|kdjb|0,9|2,3|kn|16,4|0,1|5,3|11|0|0|10,0|
m|2|4|0|1,0|kdbn|kdb|0,9|3|k|2,16|0,1|5|11,6|0|0|10,2|
m|2|18|0,6|1|hkb|jdk|0|2,3|kn|7,2|0,2|5|11|0|0|10,12|
m|0|0|3|0|wlebkx|hbdo|1,7,0|0,4|wk|1,8|2,0|0,6|0,9|0|0|0,13,8|
m|0|1|3|0|wlqez|hbwj|5,2,1|0,2|wt|5,8|2|4|6|1|0|13,10|
m|0|9|3,11|0|kwax|kodb|3,0,7|4,0|wk|1,8|2,4|6,10|1,14|0|0|8,13,14|
m|0|1|6,0|0|wcel|chw|0,4|0,6|tn|5,0|2|4|1|1|0|11,13|
m|01|0|0,8|0|kwdm|jkd|7|2|wk|1,4|0|1|14,1|0|0|13,11,0|
m|01|31|3,0|0|jogr|hkd|0,9|0,4|wn|1|0|1|6|0|0|0,13|
m|12|2|8,11|1|kog|oka|7,0|4|k|18,4|0|10,1|14|0|0|8,13|
m|012|28|0|0|w|k|0|0|k|0|0,1|5|6|0|0|10,0|
m|12|17|0|1|nt|jkd|0|2|nt|0,2|2|0|6,9|0|0|11,13,0|
m|12|22|0,6|0|bmgc|jkhd|1,8|2,5|wn|0,2|1,0|3|0|0|0|13,0|
m|12|6|0|0|abmgn|jhkd|0,1|2,0|wn|0,4|0,1|1,3|0|0|0||
m|12|21|0,8|1|ogxb|hojn|9,0|0,5|nt|2,4|0|8,1|6|0|0|0,10,13|
m|2|12|11,8|4,1|kd|kdo|0|0|k|18,14|0|10,1|0|0|0|8,11|
m|2|11|6,0|0|wsce|ajk|0|2,0|w|4,1|2,0|6|1|0|0|8,13|
f|01|17|13,1|1,4|k|rkgb|0|1|k|0|0,2|3|14,12|1|2|16,6|
f|01|17|0,8|1|kn|jdk|0|2|kn|0|2|11|4,1|1|1|17,3|
f|01|31|1,3|0,1|jlw|wkcj|0|0,6|w|1,0|2|4,3|1|0|0|4,17|
f|01|8|1,9,7|0|crpzg|cjwd|0,8|0,1|wn|12,0|1,0|4|3|0|0|15,9,3|
f|01|8|0,6|0|abcn|jkhc|1,0|2|wn|0|1|4,3|6,1|0|0|6,9,4|
f|0|10|1|0|rzlkb|rzlkb|5,1|0|wt|5,0|2,0|4,12|1,4|1|1|17,13|
f|0|10|1|1,5|kv|kv|0,5|0|k|13|7,0|7|8,9|2|2|16,15|
f|01|5|1|1|rgbk|rgbk|0,5|0|kn|0,6|0|11,12|3,4|1|1|17,9|
f|2|5|2|2|mgbn|mgbn|0,9|0|kn|16,6|0|11|11,4|0|1|6,3|
f|12|22|0,3|1,0|bmca|jkd|1,0|2|wn|0,4|1,0|3|0|0|0|9,4,17|
f|12|6|13,7|1|kmga|dkr|1,0|1|k|0,6|1|5|1|0|0|6,16,3|
f|01|28|6|0|wlqc|hkda|0,4|3,0|kc|0|0,1|5,11|6,3|0|1|9,4,3|
f|01|28|10,1|1|wq|kmpg|0,5|0,1|k|12,0|1|7,3|3|0|1|15,16|
f|01|24|6|0|wkpe|wkho|0|0|w|0,1|2|11,6|1,7|1|1|18,9|
f|0|24|9,1|0|pyew|pywl|0,3|0|w|12,17|7,0|7,3|1,5|1|1|15,4,18|
f|01|23|8,11|1,5|1k2|kdjo|0,1|4,2|kw|1,8|2,4|6,3|4,9|1|1|15,18|
f|01|0|8,6|0|1zxew|jokl|7|2,4|w|1,8|4,0|6,1|14|0|1|15,13,9|
f|01|0|3|0|kwrlp|jlk|7,1|2|w|1,17|2,0|7,3|0|0|0|4,17,3|
f|01|0|13,1|1,4|kwm|rdkg|7|1|k|0,4|0|7|14,8|3|2|6,16,18|
f|01|1|0,3|0|wluq|jlhw|2,4|2|wn|0,5|0,2|4,11|1|1|0|4,9,17|
f|0|9|4|0|cwtxf|ntox|0,5|6,0|tn|5|2,0|4|7,1|1|0|17,18,13|
f|01|23|4|1|kwnmf|cnkoh|0|0,1|kn|0,7|0|11,5|4,1|1|1|9,17|
f|2|14|4,6|2,1|cnkag|ndkh|0|1,3,5|kn|16,14|0,1|11,5|11|0|1|3,9|
f|2|21|6,2|3,1|cphgk|kcwd|0|0,5|wt|14,18,4|0|1,0|0|0|0|4,17|
f|2|2|7,2|3|pwcye|kwd|0|0|wc|15,14|0|7|11|0|1|15,3|
f|2|26|2,13|2,1|crmgt|kdn|0,8|1|kn|18,4,6|1,0|11,4|11|0|1|17,18|
f|12|16|4|4|kmv|kmv|0|0|k|0,13,6|0|0|13,9|2|2|17,18,16|
f|01|15|12,1|2,5|kvmp|kv|0,9|0|k|13,12|0|7|8,13|2|2|15,18|
f|01|27|1,10|0,1|qplw|qplw|5,0|0|wc|12|0|7,12|3|1|1|15,18,17|
f|12|19|4|1|nghc|nghd|0|1,5|kn|6,7|1|5,11|3|0|0|17,9,6|
f|12|31|4,6|1|onhg|cnh|0,9|6,5|nt|7,2|0,1|11,4|7,1|0|0|17,18|
f|12|30|8,0|0,1|kpvu|kjd|0|2,0|w|1,18|0|6,3|1|0|1|18,4|
f|01|3|3,1|2,0|qpwek|qpwek|0,9|0|wk|0,12|2|12,3|3,4|1|1|17,18|
f|12|17|4,12|4|k|kmr|0|0,6|k|7,0|0|3|12,9|1|2|18,17|
b|2|20|11,8|1,4|kdo|kdo|0|4,0|k|18,4|0,2|10,1|14|0|0||
b|01|21|8,0|0,1|xfobi|koh|0|0,4|nw|8,1|2,4|1,8|0|0|0||
b|2|13|0,8|1,4|kdnt|kj|0|2|k|0,18|2|0|1,9|0|0||
b|01|1|3,0|0|xzfrl|hbwk|5,7|0,2|wt|5,1|2|4,6|7,1|1|0||
b|12|31|0,6|1|nihg|nhbd|0|5|nt|2,7,4|1,0|3,5|6|0|0||
b|12|14|0|0|wkba|jkh|0|2|wk|0,1|0,1|3|6|0|0||
m|012|3|0|0|bdkn|bdkn|0|0|kn|0|1,0|5,0|6|0|0|10,0,12|
m|12|3|0|0|dgb|dgb|4|3|kn|0|0,1|5|6|0|0|0,10|
m|12|3|0|0|nta|nta|0,9|0,5|n|0,7|1|5,3|6|0|0|13,10|
m|01|28|0|0|ugqb|dbk|0,4|0,3|kn|0|0,1|5,0|6|0|0|10,0,2|
m|01|28|0|0|qpc|dab|0|0|n|0|2,0|3|6|0|0|0,13|
m|12|20|0|1,0|dkba|dkb|0|3|kn|0|0,1|5|6|0|0|10,2|
m|12|21|0|0|bkdg|dkh|0|0|kn|0,2|1,0|3,1|6|0|0|0,10|
m|012|1|0|0|bgmk|ahd|0|0|nw|0,1|0,2|0|6|0|0|0,13,10|
m|012|0|0|0|kbdhgm|jkd|0|2|wk|0,1|0|0,1|6|0|0|0,13,2|
m|012|0|0|0|tjlv|kjd|0,1|2,0|wn|0,1|2,0|0|0|0|0|0,1,2|
m|012|0|8|0|kgbt|ahk|0|0,4|wk|1,0|0|1|0|0|0|0,14|
m|12|2|0|0|dkbgm|jkd|0|2,0|wk|0,4|0|1,0|0|0|0|0,13|
m|12|2|8|0|tkdh|kdh|0|0|wk|1,2|0|10,1|0|0|0|8,0|
m|12|22|0|0|mgjn|djk|0,1|0,2|n|0,2|1,0|0,3|0|0|0|10,0|
m|12|17|0|1|kn|jk|0|2|kn|0|2,0|0|0|0|0|0,11|
m|012|31|0|0|bdgn|jkd|9,0|2,0|nw|0,1|0|0|6|0|0|0,13|
m|01|31|3|0|jhu|adk|0,9|0|wn|1,8|2|6|0|0|0|0,13|
m|12|30|0|0|dgmk|jkd|0|2|w|0,1|0|1|0|0|0|0,13,2|
m|2|11|0|1|kdbgn|jk|0|2,0|kn|2,4|0|1,0|0|0|0|0,8|
m|2|12|0|1|hdkn|jkd|0|2,0|n|2,4|0|0,1|0|0|0|0,14|
m|2|18|0|0|kdta|dkt|0|3,0|kn|0,2|0,1|5,0|11|0|0|10,2|
m|2|4|0|0|dktn|dkt|0,9|0|kn|0|1,0|5,3|11|0|0|0,10|
m|01|1|0|0|bgmt|jad|0,3|2,0|wn|0|2,0|0|6|0|0|10,13|
m|0|0|3|0|kbghmsx|dahk|0,7|0|wk|0,1,8|2,0|0,6|0|0|0|0,1,13|
m|0|1|3|0|bmgs|adk|0,1|0|wn|0,5|2,0|0|6|0|0|10,0|
m|01|8|0|0|kdgn|jkd|0|2|n|0|0|3|0|0|0|0,13|
m|012|3|0|0|k|k|0|0|k|0|1,0|5,0|6|0|0|10,0,12|
m|012|3|0|0|k|k|4,0|3,0|k|0|0,1|0,5|6|0|0|0,10,2|
m|12|3|0|0|kbd|kbd|0,9|0|kn|0|0,1|5|6|0|0|13,10,0|
m|012|3|0|0|gmvtb|kd|0|0|kn|0|0|0|6|0|0|10,0|
m|01|3|6|0|jaul|jaul|0,4|0,3|n|0|2,0|0|6|0|0|0,13|
m|12|3|0|0|hnad|hnad|9,0|5,0|n|0|1|5,3|6|0|0|13,10|
f|012|3|0|0|kdbn|kdbn|0,4|0,3|kn|0|0,1|5,11|6,4|0|1|9,4,3|
f|12|3|13,1|0,1|dkng|dkng|0,9|0,1|kn|0|1,0|11,5|4,1|0|1|3,9,6|
f|12|3|6|0|ajvt|ajvt|0|0|nc|0|0|11|3,1|0|1|3,17|
f|012|28|0|0|lqcv|dkb|0,4|3,0|kn|0|1,0|5,11|3,6|0|0|9,4,11|
f|012|23|6|0|kdmgt|kdat|0|0,3|kn|0|1,0|11,5|1,4|0|1|3,9,11|
f|012|23|0|0|kbdmpt|jkd|0,1|2|wkn|0|0,2|3,7|1|0|0|3,4,9,17|
f|12|18|6,0|1,0|dkgan|dkn|0|0,3|kn|0,6|0|11,5|11,4|0|1|9,3,17|
f|12|20|6,0|1,0|kdatm|kdt|0|0|kn|0|0,1|5,11|11,1|0|1|3,9|
f|012|0|0|0|kdbgmp|jkd|0,1|2|wk|0,1|0,2|3,7|0|0|0|4,3,9,17|
f|012|0|6|0|kdgrt|kjdb|0|2,0|wk|0|2,0|3,4|1|0|0|17,4,6|
f|012|1|0|0|bgmpx|jkd|0,1|2|wn|0|0|3,4|1|0|0|3,9,11|
f|12|2|0|0|kdgpvb|jkd|0|2,0|wk|0,1|0|1,7|0|0|0|4,9,17|
f|12|14|0|1|gmbdna|jkd|0|2,0|kn|0,6|0,1|3,11|1|0|0|3,17,11|
f|12|14|9|0|tkpc|dkn|0|0,6|kn|0,6|0|11|4|0|1|9,17|
f|12|22|0|1,0|mgaxt|jkd|0,1|2|n|0,2|0|3|0|0|0|3,17,6|
f|12|8|0,6|0|gmadn|jkd|0|2,0|wn|0|0,1|3,11|1|0|0|3,4,9|
f|12|8|9|1|mgnk|kdnb|0|0,6|n|0,6|1,0|11|3,1|0|0|17,6,3|
f|12|31|0,6|0,1|bdhan|jkd|0,9|2,0|wn|0|0|3,4|1|0|0|4,17,9|
f|12|17|0,6|1|kn|jkd|0|2|kn|0|2,0|3,11|4|0|1|17,3,11|
f|2|11|0|1,3|kdmgtp|jk|0|2,0|kn|4,14|0|1,3|0|0|0|4,17,3|
f|2|12|0,2|1,3|hkdn|jkd|0|2,0|kn|4,2|0|1,11|0|0|0|17,3|
f|2|4|0,2|1,2|kdmgn|kd|0,9|0|kn|0,6|0|5,11|11|0|1|9,3,17|
f|2|13|0,2|1,2|nkt|kd|0|0|kn|0,14|0|11|4,1|0|1|3,17|
f|2|21|0|1|kbgm|jkd|0|2,0|n|4,2|0|1|0|0|0|4,9|
f|0|24|0|0|kgmbds|jkd|0,1|2|wn|0,1|2,0|3,6|1|0|0|4,9,17|
f|0|24|4|0|kmgt|anbg|0|6,0|tn|0,5|2,0|4,11|1,7|0|0|17,3,16|
f|0|9|3|0|kbgmx|jdk|0,1|2,0|wn|0,1|2,0|6,3|0|0|0|4,9,6|
f|0|9|1|0|bgmps|bgmps|0,5|0|tw|0,5|2,0|4,3|1|0|0|17,3,9|
f|0|10|1|0|bgmpxs|bgmpxs|0,5|0|tn|0,5|0,2|4,12|1|0|1|17,18,3|
f|01|10|4|0|dgmkz|dgmkz|0,5|6|tn|0,5|0|11,4|1,4|0|1|17,18,16|
f|01|29|1|0,1|dgmkb|dgmkb|0,5|0|kn|0|0|11,12|1|0|1|17,18,15|
f|01|25|0|0|gmkzd|jdk|0,5|2|tn|0|2,0|11,3|7,1|1|1|17,18|
f|01|25|13|1,2|mkgd|mkgd|9,0|1|kn|0|0|12,3|1,4|1|1|17,16,18|
f|01|27|1|0,1|gbmkp|gbmkp|0,5|0|kn|0|0|12|1,3|0|1|17,18|
f|01|5|1|0,1|dgmbk|dgmbk|0,5|0,6|kn|0|0|11|1,4|0|1|17,3,9|
f|01|16|4|0|dgmk|dgmk|0|0,6|kn|0|0|11|1|0|1|17,18|
f|01|19|0|0|bgmdn|jkd|0,9|2|n|0|1,0|3,5|0|0|0|9,4,3|
f|01|19|13|1|gmbn|gmkd|0,9|1|kn|0,6|1,0|11,1|3|0|1|3,17,15|
f|12|30|0|0|dgmkp|jkd|0|2|w|0,1|0|1,7|0|0|0|4,9,17|
f|12|30|7|0|dgmp|kdgm|0|0,1|w|0|0|7|1|0|0|15,4,17|
f|01|24|8,11|0,1|kgmd|hdkj|0|0,2,4|wk|1,0|0,2|6,3|14,4|1|0|15,4,18|
f|01|23|11|0|kpgv|dkhj|0|0,2|w|1,2|2,0|7,3|14,1|0|0|4,17,18|
f|01|15|7|1,5|mkgr|kdmg|0|0,1|k|0|0|12|13|1|1|15,17,18|
f|01|27|5|4,2|dmgk|dmgk|0,5|0|k|0,13|0|12|13,12|2|2|17,16,18|
f|12|26|0,6|0,1|kgmnt|jkd|0,8|2,0|wn|0,6|1,0|3,11|1,3|0|0|17,18,3|
f|12|26|13|2,1|mgkd|dmgk|0|1|kn|0,6|0|11,12|0,4|0|1|17,18|
m|01|8|0|0|nhbd|jad|0,1|2,0|n|0,2|1,0|0,3|0|0|0|13,0|
m|01|14|0|0|gmbnt|jdk|0|2,0|kn|0,2|0,1|3,0|6|0|0|10,0,13|
m|12|14|6|0|ktn|kdn|0|5,0|kn|0,16|1,0|3,0|6|0|0|13,0|
m|12|19|0|0|bgmd|dah|0,9|0|kn|0,2|1,0|5,0|6|0|0|10,0|
m|01|2|3|0|kdgt|kdh|0|0,4|wk|1,0|0|6,0|0|0|0|0,1|
m|01|0|11|0,4|kdhm|khd|7,0|4,0|wk|18,1|2,0|10,6|14|0|0|8,11|
m|012|0|6|0|kmgbx|jkhb|1,0,7|2|wk|0,8|2,0|3,1|14,0|0|0|13,11,0|
m|01|21|11|1,4|kdhx|kdh|0|4,0|k|18,8|2,0|10,8|14|0|0|0,8|
m|2|21|0|1|bgmx|jkd|0|2|n|4,2|0|1,8|0|0|0|14,0|
m|2|20|11|1|hkb|kd|0|0|k|18,2|0|10|14|0|0|8,13|
m|01|31|8|0|hdmn|kdh|0,9|0,4|nw|1,2|2,0|8,1|0|0|0|0,14|
m|12|31|6|1|nmgb|dhj|9,0|5,2|nt|2,7|1,0|3|6|0|0|13,14|
b|012|0|0|0|gbmxszi|jkd|7,3,6|2|wn|0,1|0|1,0|0|0|0||
b|012|2|0|0|gbmxufy|jkdh|0,6|2,0|wn|0,1|0|1,0|0|0|0||
b|12|22|0,6|0|gbmxuzf|jkd|1,0|2,0|wn|0,4|0,1|3,0|0|0|0||
b|12|11|0,8|1|gbmxuzs|kdj|0|0,2|kn|4,14|0|1|0|0|0||
b|2|12|0|1,3|gbmhu|jkd|0|2|kn|4,2|0|1,0|0|0|0||
b|01|21|3,8|0|fizux|hkd|0|0|n|8,1|2|8,1|0|0|0||
b|01|30|8,11|0|gmbkf|hdkj|0|0,2|w|1,4|0|1,6|14,0|0|0||
b|0|1|3|0|fyzmgb|ahdj|0,1,5|0,2|wn|1,5,8|2|6,4|0|0|0||
b|12|8|11|1|kgmd|kdh|0|4,5|k|4,18|0|3,1|14|0|0||
b|12|31|11|1|gmbn|kdh|9,8|0,5|n|4,7|0|1,3|14|0|0||
"""
    private val all by lazy { LIST.trim().lines().filter { it.length > 8 }.map { it.split('|') } }
    private val bySeason by lazy { Array(3) { t -> all.indices.filter { all[it][1].contains('0' + t) } } }
    val COUNT get() = all.size
    private fun hue(c: Char): Int { val i = KEYS.indexOf(c); return if (i < 0) -1 else HUES[i] }
    /** One shade of a colour, no two pieces of cloth are dyed quite the same. */
    private fun dyed(c: Int, h: Int): Int { if (c < 0) return c; val f = .90f + h % 21 / 100f; fun p(s: Int, d: Int): Int { return (((c shr s) and 255) * f + d).toInt().coerceIn(8, 246) }; return (p(16, h / 21 % 9 - 4) shl 16) or (p(8, h / 189 % 7 - 3) shl 8) or p(0, h / 1323 % 9 - 4) }

    /** What goes on the feet with it: twenty kinds, by the clothes, the season and the line's own word [b]. */
    private fun foot(b: Int, cut: Int, legs: Int, lady: Boolean, season: Int, goth: Boolean, a: Int, c: Int): Int { fun o(vararg v: Int): Int { return v[c % v.size] }; val p = a % 100
        if (!lady && cut in intArrayOf(3, 28)) return o(10, 10, 9, 16, 10); if (lady && cut in intArrayOf(3, 28)) return o(13, 9, 11, 10, 13, 16)
        when (b) { 1 -> return if (p < 34) 1 else if (season == 0) o(6, 17, 19) else o(16, 17, 19, 6, 16); 2 -> return if (p < 34) 2 else if (goth) o(4, 17, 12, 1) else o(1, 19, 16, 13, 2); 3 -> return if (p < 55) 3 else o(17, 16, 1, 18); 4, 5 -> return if (p < 60) b else o(4, 12, 17, 6) }
        val skirt = legs in intArrayOf(1, 2, 4, 5, 7, 9, 10, 12, 13)
        return when { season == 0 && lady -> if (skirt) o(14, 11, 12, 6, 14, 13, 0, 18) else o(6, 14, 7, 0, 15, 11, 8, 18); season == 0 -> if (legs == 3) o(15, 14, 6, 7, 0) else o(6, 0, 7, 9, 8, 14); lady -> if (skirt) o(12, 11, 9, 6, 13, 16, 8) else o(6, 8, 7, 9, 0, 11, 16, 18); season == 2 -> o(17, 16, 8, 7, 10, 6); else -> o(0, 6, 7, 8, 9, 10, 17) } }
    /** Which way of dressing the outfit [k] is of. */
    fun kind(k: Int): Int { val l = bySeason[k % 3]; return l[(k / 3) % l.size] }
    /** The one of number [k] at home, a man for the even ones: a jumper, a T-shirt or pyjamas of one cloth, soft trousers, slippers, no hat, no bag, no jewels. */
    fun home(k: Int): Pair<Int, SWear> { val lady = k % 2 == 1; var i = k * 30 + 11; var o = put(i); while ((o.first in intArrayOf(3, 4, 5, 6, 9, 11)) != lady || o.second.paint == 2) { i += 7; o = put(i) }; fun of(j: Int, vararg v: Int): Int { return v[StreetShapes.mix(k * 13 + 5, j) % v.size] }
        val soft = intArrayOf(0x8A8D90, 0xB9C4CC, 0x5A6E8C, 0xD8C7B0, 0xA3B79A, 0xE0D8C8, 0x6B6276, 0xC9A9A0, 0x3E4450, 0xBFD0D8, 0xE8DCC4, 0x9A6A6A); val pyjama = k % 4 >= 2; val top = soft[of(1, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11)]; val low = if (pyjama) top else intArrayOf(0x3E4450, 0x8A8D90, 0x5C6470, 0x2E323A, 0xB5AFA4, 0x4A5A72)[of(2, 0, 1, 2, 3, 4, 5)]
        return o.first to o.second.copy(top = top, low = low, print = if (pyjama) of(3, 1, 3, 1) else 0, weave = if (pyjama) of(3, 1, 0, 1) else 0, cut = if (pyjama) of(4, 0, 1) else if (lady) of(5, 6, 22, 0, 2, 26) else of(5, 0, 6, 2, 22), legs = if (!pyjama && of(6, 0, 1, 2, 3) == 0) 3 else if (pyjama) 0 else 11, boots = of(7, 15, 18, 15), shoe = intArrayOf(0xD8CFC0, 0x6A5A4C, 0x4A5A6A, 0xC9A0A4, 0x8A8D90)[of(8, 0, 1, 2, 3, 4)], hat = 0, bag = 0, gem = 0, neck = 0, paint = 0, trim = 0) }
    /** The outfit number [k]: every third for the same season. */
    fun put(k: Int): Pair<Int, SWear> { val t = k % 3; val l = bySeason[t]; val s = all[l[(k / 3) % l.size]]; val turn = k / 3 / l.size
        fun h(j: Int): Int { return StreetShapes.mix(k * 31 + 5, j * 7 + 3) }
        // the pieces go round with each turn of the list, so that all of them are seen before one comes back
        fun n(f: Int, d: Int): Int { val q = s.getOrNull(f).orEmpty(); if (q.isEmpty()) return d; val p = q.split(','); return p[(turn + h(f)) % p.size].toInt() }
        fun c(f: Int): Int { val q = s[f]; var o = q[(turn + h(f)) % q.length]
            // white is worn now and then only, not by every second one
            if (f == 5 && (o == 'w' || o == 'c') && h(74) % 100 < 72) { val l1 = q.filter { it != 'w' && it != 'c' }.ifEmpty { if (s[14] == "2") "krmd" else "bldgmstvp" }; o = l1[h(75) % l1.length] }
            return dyed(hue(o), h(f + 40)) }
        fun of(j: Int, vararg v: Int): Int { return v[h(j) % v.size] }
        val lady = s[0] == "f" || s[0] == "b" && h(60) % 5 < 2; val goth = n(15, 0) == 2; val cut = n(2, 0); val top = c(5); var low = c(6)
        // a suit is of one cloth, and so is a dress
        if (cut == 3 || cut == 5 || cut == 10 || cut == 16 || cut == 27 || cut == 29) low = top
        val fair = of(61, 0xD9BC82, 0xE0CB9C, 0xC9A468, 0xB98A4E, 0xD2B078, 0xE6D8B8); val dark = of(62, 0x14100E, 0x2A1C14, 0x3A2418, 0x4A2E1C, 0x6E4426, 0x9A4420, 0x1C1412, 0x5A3420)
        val tone = if (goth) of(63, 0x100D10, 0x100D10, 0x15101A, 0x4A1A6A, 0xC85A92, 0x7A1420, 0x2A4A8A, 0xD8D5D0, 0x100D10) else if (h(64) % 100 < (if (lady) 34 else 20)) fair else if (h(64) % 100 > 96) of(65, 0xC85A92, 0x6A9AB8, 0x8A6AB0, 0xD8D5D0) else if (!lady && h(64) % 100 > 86) 0xA8A4A0 else dark
        val hair = if (s[0] == "b") (if (lady) of(66, 3, 4, 6, 9, 11, 13, 16, 17, 18) else of(66, 0, 1, 2, 8, 10, 13, 0, 11, 12, 14)) else n(16, if (lady) 17 else 0)
        val hat = n(10, 0).let { if (it != 0 && h(67) % 3 == 0) 0 else it }; val bag = n(12, 0).let { if (h(68) % 5 == 0) 0 else it }
        return (if (lady) of(69, 3, 4, 6, 9, 9, 11, 3) else of(69, 0, 1, 2, 8, 10, 12, 13, 0)) to SWear(top, low, n(7, 0), cut = cut, legs = n(3, 0), boots = foot(n(4, 0), cut, n(3, 0), lady, k % 3, goth, h(81), h(82)), shoe = c(9), hat = hat, glass = if (h(70) % 2 == 0) 0 else n(11, 0), bag = bag, gem = n(13, 0), neck = n(14, 0), paint = n(15, 0), hairdo = hair, tone = tone, trim = if (lady) (if (cut in intArrayOf(24, 25, 23, 10, 27, 29, 15, 9, 16)) (if (h(76) % 100 < 62) 1 + h(77) % 2 else if (cut == 24) 3 + h(78) % 7 else 0) else if (cut in intArrayOf(0, 2, 22) && h(76) % 100 < 45) 3 + h(78) % 7 else 0) else if (cut in intArrayOf(0, 2, 22) && h(76) % 100 < 45) 3 + h(78) % 7 else 0,
            beard = if (lady) 0 else of(71, 0, 0, 1, 2, 3, 3, 0), eyes = of(72, 0x3A2414, 0x3A2414, 0x6E4A24, 0x5E7848, 0x5A82A8, 0x4A7AA8, 0x6E8290, 0x9A7434), face = if (lady) of(73, 3, 4, 9, 11, 6, 5) else of(73, 0, 1, 2, 8, 10, 12, 13), weave = n(8, 0)) }
}
