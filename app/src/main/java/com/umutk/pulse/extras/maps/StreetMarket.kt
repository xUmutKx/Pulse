package com.umutk.pulse.extras.maps

import android.graphics.Bitmap

/** The real things on sale: pictures and prices of what the shops round here sell today, on one sheet of 16 by 12. What fills it is in StreetStock; the shelves only ask what there is. */
internal object StreetMarket {
    const val SIDE = 2048; const val CELL = 128; const val TALL = 160; /** How much of a cell is the picture; the price is below. */ const val PIC = 120; const val COLS = 16; const val ROWS = 12
    /** One product: its cell, how much of the picture it fills ([w], [h] of the cell's width), and its colour as a whole. */
    class Item(val n: Int, val name: String, val price: String, val w: Float, val h: Float, val c: Int)
    /** What each sort of goods (as StreetGoods names them) or kitchen (as StreetTrades names them, with a star before it) has. */
    @Volatile var stock: Map<String, List<Item>> = emptyMap(); private set
    @Volatile var sheet: Bitmap? = null; private set
    /** Goes up with every change of the sheet. */
    @Volatile var stamp = 0; private set
    /** The trade whose own sheet is out, "" for the groceries and menus that all share; and what sorts the shop one stands in has. */
    @Volatile var trade = ""; private set
    @Volatile var here: Set<String> = emptySet()
    private var shared: Pair<Map<String, List<Item>>, Bitmap>? = null
    @Synchronized private fun out(p: Pair<Map<String, List<Item>>, Bitmap>) { sheet = p.second; stock = p.first; stamp++ }
    @Synchronized fun share(l: Map<String, List<Item>>, b: Bitmap) { shared = l to b; if (trade.isEmpty()) out(l to b) }
    @Synchronized fun own(id: String, l: Map<String, List<Item>>, b: Bitmap) { if (trade == id) out(l to b) }
    /** True when the sheet of [id] has to be brought. */
    @Synchronized fun enter(id: String): Boolean { if (trade == id) return false; trade = id; if (id.isEmpty()) { shared?.let { out(it) } ?: run { stock = emptyMap() }; return false }; stock = emptyMap(); return true }
    /** Set while goods are laid out behind a window seen from the street, where the sheet of the shop one stands in is not at hand. */ val outside = ThreadLocal<Boolean>()
    fun of(sort: String) = if (outside.get() == true) null else stock[sort]?.takeIf { it.size >= 2 }

    private fun u(i: Item) = i.n % COLS * CELL / SIDE.toFloat()
    private fun v(i: Item) = i.n / COLS * TALL / SIDE.toFloat()

    /** [i] standing on [h] at [a],[e], [tall] high, looking away from the wall; more of it behind, darker. */
    fun stand(k: SKit, i: Item, a: Float, e: Float, h: Float, tall: Float, deep: Int, body: Boolean): Float {
        val w = tall * i.w / i.h; val m = k.m; val s = CELL / SIDE.toFloat(); val u0 = u(i) + s * (.5f - i.w / 2); val u1 = u(i) + s * (.5f + i.w / 2); val v1 = v(i) + PIC / SIDE.toFloat(); val v0 = v1 - i.h * s
        for (j in 0 until deep) { val y = e + j * .075f; m.wall(k.x(a - w / 2, y), k.y(a - w / 2, y), k.x(a + w / 2, y), k.y(a + w / 2, y), k.z + h, k.z + h + tall, if (j == 0) 0xFFFFFF else if (j == 1) 0xB4B4B4 else 0x7C7C7C, K.GOODS, u0, u1, v1, v0) }
        if (body) k.box(a, e + .035f, w * .9f, .055f, h, h + tall * .95f, i.c, K.PANEL)
        return w }
    /** Its price on the edge of the shelf, [w] wide. */
    fun tag(k: SKit, i: Item, a: Float, e: Float, h: Float, w: Float) { val t = w * (TALL - PIC - 2) / CELL; val s = SIDE.toFloat(); k.m.wall(k.x(a - w / 2, e), k.y(a - w / 2, e), k.x(a + w / 2, e), k.y(a + w / 2, e), k.z + h - t, k.z + h, 0xFFFFFF, K.PRINT, u(i), u(i) + CELL / s, v(i) + (TALL - 1) / s, v(i) + (PIC + 1) / s) }
    /** Its picture and price as printed or lit on a board, [w] wide, its foot at [h]. */
    fun print(k: SKit, i: Item, a: Float, e: Float, h: Float, w: Float): Float { val t = w * TALL / CELL; val s = SIDE.toFloat(); k.m.wall(k.x(a - w / 2, e), k.y(a - w / 2, e), k.x(a + w / 2, e), k.y(a + w / 2, e), k.z + h, k.z + h + t, 0xFFFFFF, K.PRINT, u(i) + .5f / s, u(i) + (CELL - .5f) / s, v(i) + (TALL - .5f) / s, v(i) + .5f / s); return t }
}
