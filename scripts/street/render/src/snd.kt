package com.umutk.pulse.extras.maps
/** What can be heard now, told by the game ten times a second. Loudness runs from 0 to 1, sides from -1 (left) to 1. */
internal class SHeard {
    /** The nearest engines: how loud, side, how fast (m/s), kind (0 car, 1 bus or lorry, 2 motorbike, 3 tram or train, 4 ship). */ val near = Array(5) { FloatArray(4) }
    @Volatile var own = -1f; @Volatile var ownKind = 0; @Volatile var town = 0f; @Volatile var wind = .3f; @Volatile var sea = 0f; @Volatile var rain = 0f; @Volatile var crowd = 0f; @Volatile var birds = 0f; @Volatile var gulls = 0f; @Volatile var night = 0f; @Volatile var under = false
    /** Music of the street: 0 none, 1 a band, 2 a guitar player, 3 dancers' loop, 4 a shop's quiet music. */ @Volatile var music = 0; @Volatile var musicLoud = 0f; @Volatile var musicSide = 0f; @Volatile var fans = 0f; @Volatile var till = false
    @Volatile var dog = 0f; @Volatile var cat = 0f; @Volatile var siren = 0f
}
internal object StreetSound { val heard = SHeard(); var volume = 0f; fun hit(what: Int, loud: Float = 1f, side: Float = 0f) {}; fun feed() {}; fun stop() {} }
internal object StreetStock { fun enter(t: STrade) {} }
internal object StreetBuy { fun lira(p: String): Int = p.substringBefore(",").filter { it.isDigit() }.toIntOrNull() ?: 0; fun worn(w: SWear, s: String, i: StreetMarket.Item): SWear? = null }
