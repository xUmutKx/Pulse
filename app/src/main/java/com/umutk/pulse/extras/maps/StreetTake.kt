package com.umutk.pulse.extras.maps

import com.umutk.pulse.tr

/** What can be done with a thing one looks at: bought off a shelf or out of a shop's window, eaten or drunk, cooked with, or worn. */
internal object StreetTake {
    private fun set(s: String) = s.split(' ').toHashSet()
    private val EAT = set("maron corn cotton mussel cereal choc candy chips loaf bagu bun simit pide borek baklava slice cake bigcake cookie lokum nuts snack croiss pome kiwi avocado olives apple orange tomato banana grape melon cheese feta ham sausage chicken egg icecream jar honey pickle fridge")
    private val DRINK = set("salep milk juice bottle water soda cup glass"); private val BREW = set("kettle teaset tea coffeej"); private val COOK = set("pot pan pasta beans meat fish prawn"); private val SWEEP = set("hoover broom")

    fun eaten(s: String) = s != "fridge" && (s in EAT || s in COOK); fun drunk(s: String) = s in DRINK && s != "cup" && s != "glass" || s == "coffeej" || s == "tea"
    fun strength(s: String) = if (s in COOK) .5f else if (s in EAT) .3f else .25f
    /** What a thing is: its own name in the list of goods, or the shelf its picture belongs to. */
    fun sort(w: SWare): String = if (w.item == null) w.id else StreetMarket.stock.entries.firstOrNull { e -> !e.key.startsWith("*") && w.item in e.value }?.key ?: ""
    /** "food", "cafe", "shirt" or "market" where it is for sale; at home "" for what only stands there. The word is the picture on its label. */
    fun sign(w: SWare, sale: Boolean): String { val s = sort(w); return if (s in EAT || s in COOK) "food" else if (s in DRINK || s in BREW) "cafe" else if (s == "tap") (if (sale) "market" else "rain") else if (!sale) "" else if (w.item != null && StreetBuy.worn(SWear(), s, w.item) != null) "shirt" else "market" }
    /** Whether it is gone once it has been used. */
    fun gone(w: SWare): Boolean { val s = sort(w); return s in EAT && s != "fridge" || s in DRINK && s != "cup" && s != "glass" }
    /** What is told when it is used at home. */
    fun word(w: SWare, name: String): String { val s = sort(w); return when { s in BREW -> tr("Tea is ready", "Çay hazır"); s in COOK -> tr("Dinner is ready", "Yemek hazır"); s == "cup" || s == "glass" -> tr("Water", "Su"); s == "tap" -> tr("Fresh and clean", "Tertemiz")
        s == "fridge" -> { val l = SNACKS[(System.nanoTime() / 1000 % SNACKS.size).toInt()]; tr(l.first, l.second) }; else -> name } }
    /** Its sound: water, something on the fire, a bite, a sip. */
    fun sound(w: SWare): Int { val s = sort(w); return when { s == "tap" -> 3; s in BREW || s in COOK -> 17; s in DRINK -> 18; else -> 19 } }
    fun feeds(w: SWare): Float { val s = sort(w); return if (s in COOK || s == "fridge") .5f else if (s in EAT) .3f else if (s in DRINK || s in BREW) .25f else 0f }
    private val SNACKS = listOf("Ayran" to "Ayran", "Cold water" to "Soğuk su", "Watermelon" to "Karpuz", "Yoghurt" to "Yoğurt", "Stuffed vine leaves" to "Yaprak sarma", "Leftover börek" to "Dünden börek", "Cherry juice" to "Vişne suyu", "Cheese and olives" to "Peynir zeytin", "Rice pudding" to "Sütlaç", "Fruit" to "Meyve")
}
