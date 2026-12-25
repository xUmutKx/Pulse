package com.umutk.pulse.extras.maps

/** What the player wears: the shirt and its pattern, the trousers, the skin (0 fair to 1 dark) and the hair (0 as it is, else 0.05 black to 1 fair). */
internal data class SWear(val top: Int = 0x2F5D9E, val low: Int = 0x2A2E38, val print: Int = 0, val skin: Float = 0f, val hair: Float = 0f) {
    fun text() = "$top,$low,$print,$skin,$hair"
    companion object {
        fun read(s: String): SWear { val p = s.split(','); if (p.size < 5) return SWear(); return runCatching { SWear(p[0].toInt() and 0xFFFFFF, p[1].toInt() and 0xFFFFFF, p[2].toInt().coerceIn(0, 7), p[3].toFloat().coerceIn(0f, 1f), p[4].toFloat().coerceIn(0f, 1f)) }.getOrDefault(SWear()) }
        val TOPS = intArrayOf(0x2F5D9E, 0xE8E6E0, 0x1E2022, 0xB03030, 0x2E7A4A, 0xE0A030, 0x7A4A94, 0xD87A9A, 0x5AA8B8, 0x8A6A4A, 0x6E7478, 0xE86A30)
        val LOWS = intArrayOf(0x2A2E38, 0x3A5478, 0x15171A, 0x8A7A5E, 0x5A5E62, 0x4A5A3A, 0x6A3A34, 0xD8D2C4)
        val SKINS = floatArrayOf(0f, .12f, .3f, .5f, .72f, .95f)
        val HAIRS = floatArrayOf(0f, .05f, .2f, .4f, .65f, 1f)
    }
}
