package com.umutk.pulse.extras.maps

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The animals the player can be: cats and dogs of many coats, and the beasts of field and wood. [id] is kept on the phone, so an entry never changes its number. */
internal class SBeast(val id: Int, /** How high its eyes are, in metres. */ val eye: Float, /** Against a person's pace. */ val pace: Float, private val body: () -> SMesh, val size: Float = 1f) { fun make() = body() }

internal object StreetBeasts {
    private fun cat(id: Int, c: Int, c2: Int, t: Boolean = false) = SBeast(id, .33f, .85f, { StreetShapes.pet(false, c, c2, t) })
    private fun dog(id: Int, c: Int, c2: Int, size: Float = 1f) = SBeast(id, .57f * size, 1.1f, { StreetShapes.pet(true, c, c2) }, size)
    private fun wild(id: Int, who: Int, eye: Float) = SBeast(id, eye, 1.1f, { StreetWilds.beasts[who - StreetWilds.FIRST].copy() }, StreetWilds.size(who))
    val all: List<SBeast> = listOf(
        cat(0, 0xC98A4A, 0xF0E4D2, true), cat(1, 0x232326, 0x2A2A2E), cat(2, 0xEFECE6, 0xF7F4EF), cat(3, 0x8B8F96, 0xDADDE0, true), cat(4, 0x232326, 0xF2F0EC), cat(5, 0x7A5638, 0xE4D3BC, true), cat(6, 0xD9C4A4, 0x4A3A30), cat(7, 0x6A7684, 0x7A8694),
        dog(20, 0xC89A5A, 0xE8D2A8), dog(21, 0x26242A, 0xB0783E), dog(22, 0xEDE8DE, 0xF7F4EE), dog(23, 0x5E3A22, 0x8A5C3A), dog(24, 0x5A626C, 0xEDEFF0, 1.15f), dog(25, 0xB5702E, 0xF2EADC, .72f), dog(26, 0x1C1B1F, 0xF0EEEA), dog(27, 0xA89A86, 0x5A5048, .62f),
        wild(40, StreetWilds.FOX, .55f), wild(41, StreetWilds.RABBIT, .28f), wild(42, StreetWilds.DEER, 1.35f), wild(43, StreetWilds.FAWN, .85f), wild(44, StreetWilds.GOAT, .8f), wild(45, StreetWilds.SHEEP, .85f), wild(46, StreetWilds.COW, 1.35f), wild(47, StreetWilds.HORSE, 1.7f), wild(49, StreetWilds.HEDGEHOG, .16f), wild(50, StreetWilds.SQUIRREL, .2f))
    fun of(id: Int): SBeast? = if (id < 0) null else all.firstOrNull { it.id == id }
}

/** What a small picture in the wardrobe shows: who, in what, and which part of them ([part]: 0 all, 1 the head, 2 the breast, 3 the legs, 4 a shoe, 5 the back and side, 6 the right hand, 7 the left, 8 the neck). Two that are equal share one picture. */
internal data class SPose(val who: Int, val wear: SWear, val part: Int, val beast: Int = -1)
/** One such picture: null until the game has drawn it. */
internal class SSnap(val key: SPose) { var pic by mutableStateOf<android.graphics.Bitmap?>(null); @Volatile var asked = false; @Volatile var users = 0; /** How often it could not be drawn. */ @Volatile var missed = 0 }
