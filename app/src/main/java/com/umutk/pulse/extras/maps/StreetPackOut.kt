package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The houses of a [StreetPack] as they stand in the street: each part with its own height and front, canopies, glass, letters, and doors where the real house has them. */
internal object StreetPackOut {
    private const val FRAME = 0x2E3338; private const val STEEL = 0xC4CCD0
    /** [big] gives the mesh for walls at a place, [small] the one for what only counts near by, or none from afar; [letters] hangs a board. */
    fun raise(h: StreetPack.House, ox: Float, oy: Float, big: (Float, Float) -> SMesh, small: ((Float, Float) -> SMesh)?, letters: ((SMesh, Float, Float, Float, Float, Float, Float, String, Int, Int) -> Unit)?) {
        fun kit(m: SMesh) = SKit(m, null, ox, oy, h.ux, h.uy)
        fun at(u: Float, v: Float) = big(h.wx(ox, u, v), h.wy(oy, u, v))
        fun fine(u: Float, v: Float) = small?.invoke(h.wx(ox, u, v), h.wy(oy, u, v))
        for (p in h.parts) { val n = p.ring.size / 2; val fh = p.h / p.fl; val roof = FloatArray(p.ring.size); var mu = 0f; var mv = 0f; for (i in 0 until n) { roof[i * 2] = h.wx(ox, p.ring[i * 2], p.ring[i * 2 + 1]); roof[i * 2 + 1] = h.wy(oy, p.ring[i * 2], p.ring[i * 2 + 1]); mu += p.ring[i * 2] / n; mv += p.ring[i * 2 + 1] / n }
            for (i in 0 until n) { val j = (i + 1) % n; val u0 = p.ring[i * 2]; val v0 = p.ring[i * 2 + 1]; val du = p.ring[j * 2] - u0; val dv = p.ring[j * 2 + 1] - v0; val l = hypot(du, dv); if (l < .05f) continue; val pieces = max(1, (l / 17f + .5f).toInt()); val cells = max(1, Math.round(l / pieces / p.cell))
                for (q in 0 until pieces) { val a = u0 + du * q / pieces; val b = v0 + dv * q / pieces; val c = u0 + du * (q + 1) / pieces; val d = v0 + dv * (q + 1) / pieces; val m = at((a + c) / 2, (b + d) / 2); val k = kit(m); val s = (StreetShapes.mix(i * 31 + q, h.id.length) % 60) * 7f
                    fun wall(z0: Float, z1: Float, col: Int, kd: Float, uv0: Float, uv1: Float, t0: Float, t1: Float) = m.wall(k.x(a, b), k.y(a, b), k.x(c, d), k.y(c, d), z0, z1, col, kd, uv0, uv1, t0, t1)
                    if (l < 1.6f || p.style < 0) wall(0f, p.h, p.colour, K.PLASTER, 0f, l / pieces, 0f, p.h) else { m.style = p.style; wall(0f, p.h, p.colour, K.FACADE, s, s + cells, 1f, 1f + p.fl); m.style = 255 }; wall(p.h, p.h + .7f, p.colour, K.PLASTER, 0f, l / pieces, 0f, .7f)
                    // the parapet's cap, and a thin line at every floor
                    fine((a + c) / 2, (b + d) / 2)?.let { e -> val z = kit(e); val ll = l / pieces; val ux = (c - a) / ll; val uy = (d - b) / ll; e.block(z.x((a + c) / 2, (b + d) / 2), z.y((a + c) / 2, (b + d) / 2), h.ux * ux - h.uy * uy, h.uy * ux + h.ux * uy, ll, .34f, p.h + .68f, p.h + .78f, 0xD8DAD8, K.PANEL); if (p.style >= 0 && l > 3f) for (f in 1..p.fl) e.block(z.x((a + c) / 2 + uy * .04f, (b + d) / 2 - ux * .04f), z.y((a + c) / 2 + uy * .04f, (b + d) / 2 - ux * .04f), h.ux * ux - h.uy * uy, h.uy * ux + h.ux * uy, ll, .09f, f * fh - .05f, f * fh + .05f, StreetWorld.shade(p.colour, .9f), K.PLASTER) } } }
            val m = at(mu, mv); m.style = 0; m.fill(roof, p.h + .02f, p.roof, K.ROOF); m.style = 255
            // what stands on a great flat roof: machines for the air, a house for the lifts
            fine(mu, mv)?.let { e -> val k = kit(e); if (p.fl > 2) for (i in 0..5) { val a = mu + (i % 3 - 1) * 7f; val b = mv + (i / 3 - .5f) * 9f; k.box(a, b, 2.6f, 1.6f, p.h, p.h + 1.5f, 0xC2C8CB, K.PANEL); k.rod(a - .6f, b, p.h + 1.5f, .5f, p.h + 1.6f, .5f, 0x3A3F44, K.PANEL, 12); k.rod(a + .6f, b, p.h + 1.5f, .5f, p.h + 1.6f, .5f, 0x3A3F44, K.PANEL, 12) } } }
        for (b in h.bits) bit(h, b, ox, oy, ::at, ::fine, letters)
        for (g in h.gates) door(h, g, ox, oy, ::at, ::fine, letters)
    }

    /** A kit that stands at a, b of the house's plan with its a along the wall and its e into the house. */
    private fun along(h: StreetPack.House, m: SMesh, ox: Float, oy: Float, u: Float, v: Float, ux: Float, uy: Float) = SKit(m, null, h.wx(ox, u, v), h.wy(oy, u, v), h.ux * ux - h.uy * uy, h.uy * ux + h.ux * uy)

    private fun bit(h: StreetPack.House, b: StreetPack.Bit, ox: Float, oy: Float, at: (Float, Float) -> SMesh, fine: (Float, Float) -> SMesh?, letters: ((SMesh, Float, Float, Float, Float, Float, Float, String, Int, Int) -> Unit)?) { val n = b.n
        when (b.kind) {
            // a box: u, v, wide, deep, z0, z1, turn
            "box" -> { val t = n.getOrElse(6) { 0f } * PI.toFloat() / 180f; along(h, at(n[0], n[1]), ox, oy, n[0], n[1], cos(t), sin(t)).box(0f, 0f, n[2], n[3], n[4], n[5], b.c, if (b.text == "glass") K.GLASS else if (b.text == "glow") K.GLOW else if (b.text == "raw") K.PLASTER else K.PANEL) }
            "drum" -> { val m = at(n[0], n[1]); val k = SKit(m, null, ox, oy, h.ux, h.uy); k.rod(n[0], n[1], n[3], n[2], n[4], n[2], b.c, K.GLASS, 30, false); k.rod(n[0], n[1], n[4], n[2] * 1.05f, n[4] + .5f, n[2] * 1.02f, b.c2, K.PANEL, 30); if (n.size > 5) k.rod(n[0], n[1], n[4] + .5f, n[2] * .95f, n[4] + n[5], .3f, b.c2, K.PANEL, 30) }
            // a wall of glass from one point to another: z0, z1, how wide a pane is
            "glass" -> { val l = hypot(n[2] - n[0], n[3] - n[1]); val ux = (n[2] - n[0]) / l; val uy = (n[3] - n[1]) / l; val mu = (n[0] + n[2]) / 2; val mv = (n[1] + n[3]) / 2; val k = along(h, at(mu, mv), ox, oy, n[0], n[1], ux, uy); val o = -n.getOrElse(7) { .07f }; k.face(0f, l, o, n[4], n[5], b.c, K.GLASS); val pane = n.getOrElse(6) { 1.5f }; val q = max(1, Math.round(l / pane)); val rows = max(1, Math.round((n[5] - n[4]) / 1.9f))
                val e = fine(mu, mv); if (e == null) return; val f = along(h, e, ox, oy, n[0], n[1], ux, uy); for (i in 0..q) f.box(l * i / q, o - .04f, .07f, .12f, n[4], n[5], b.c2, K.PANEL); for (i in 0..rows) f.box(l / 2, o - .04f, l, .1f, n[4] + (n[5] - n[4]) * i / rows - .035f, n[4] + (n[5] - n[4]) * i / rows + .035f, b.c2, K.PANEL) }
            // a roof over the way in: from, to, how far it comes out, its height, how thick, the space between its posts (0 none)
            "canopy" -> { val l = hypot(n[2] - n[0], n[3] - n[1]); val ux = (n[2] - n[0]) / l; val uy = (n[3] - n[1]) / l; val mu = (n[0] + n[2]) / 2; val mv = (n[1] + n[3]) / 2; val k = along(h, at(mu, mv), ox, oy, n[0], n[1], ux, uy); k.box(l / 2, -n[4] / 2, l, n[4], n[5], n[5] + n[6], b.c, K.PANEL); val e = fine(mu, mv) ?: return; val f = along(h, e, ox, oy, n[0], n[1], ux, uy); val s = max(2, (l / 2.6f).toInt()); for (i in 0 until s) f.box(l * (i + .5f) / s, -n[4] * .5f, .5f, .5f, n[5] - .015f, n[5], 0xFFFBEE, K.GLOW)
                if (n[7] > 0f) { val c = max(1, Math.round(l / n[7])); for (i in 0..c) k.rod(.3f + (l - .6f) * i / c, -n[4] + .35f, 0f, .14f, n[5], .14f, b.c2, K.PANEL, 12) } else { val c = max(1, Math.round(l / 5f)); for (i in 0..c) f.bar(.3f + (l - .6f) * i / c, -n[4] + .4f, n[5] + n[6], .3f + (l - .6f) * i / c, -.05f, n[5] + n[6] + 2.4f, .035f, b.c2, K.PANEL, 6) } }
            // letters: u, v, the way they look, half their width, the height of their foot
            "letters" -> letters?.invoke(at(n[0], n[1]), h.wx(ox, n[0] + n[2] * .16f, n[1] + n[3] * .16f), h.wy(oy, n[0] + n[2] * .16f, n[1] + n[3] * .16f), h.ux * n[2] - h.uy * n[3], h.uy * n[2] + h.ux * n[3], n[4], n[5], b.text, b.c, b.c2)
            // a ribbed screen before a wall
            "slats" -> { val l = hypot(n[2] - n[0], n[3] - n[1]); val ux = (n[2] - n[0]) / l; val uy = (n[3] - n[1]) / l; val e = fine((n[0] + n[2]) / 2, (n[1] + n[3]) / 2) ?: return; val f = along(h, e, ox, oy, n[0], n[1], ux, uy); var a = .15f; while (a < l) { f.box(a, -.14f, .06f, .2f, n[4], n[5], b.c, K.PANEL); a += .32f } }
        } }

    /** Sliding doors of glass between two standing panes, a lit strip over them that says where they lead, a mat before them. */
    private fun door(h: StreetPack.House, g: SGate, ox: Float, oy: Float, at: (Float, Float) -> SMesh, fine: (Float, Float) -> SMesh?, letters: ((SMesh, Float, Float, Float, Float, Float, Float, String, Int, Int) -> Unit)?) {
        val k = along(h, at(g.u, g.v), ox, oy, g.u, g.v, -g.ny, g.nx); val w = g.w; val c = if (g.red) 0xC4161C else 0x1E4E8E
        k.box(0f, -.06f, w + .3f, .3f, 0f, 3.15f, 0xF2F4F4, K.PANEL); k.box(0f, -.2f, w + .1f, .06f, .02f, 2.5f, 0x8FB4C0, K.GLASS); k.box(0f, -.22f, w + .3f, .12f, 2.5f, 3.15f, c, K.PANEL); letters?.invoke(k.m, k.x(0f, -.3f), k.y(0f, -.3f), -k.ix, -k.iy, min(w * .48f, 2.1f), 2.56f, g.name.local, c, 0xFFFFFF)
        val e = fine(g.u, g.v) ?: return; val f = SKit(e, null, k.ox, k.oy, k.ux, k.uy); for (a in floatArrayOf(-w / 2, -w / 4, 0f, w / 4, w / 2)) f.box(a, -.25f, if (a == 0f) .09f else .06f, .08f, 0f, 2.5f, FRAME, K.PANEL); f.box(0f, -.25f, w, .07f, 0f, .12f, FRAME, K.PANEL); f.box(0f, -.25f, w, .05f, 1.05f, 1.1f, STEEL, K.PANEL); f.box(0f, -.28f, .3f, .1f, 2.38f, 2.46f, 0xFF4A3A, K.GLOW); f.top(-w * .4f, w * .4f, -2.1f, -.3f, .02f, 0x3A3E42, K.EARTH); f.box(0f, -.7f, w * .6f, .3f, 3.1f, 3.14f, 0xFFF8E8, K.GLOW)
    }

    // ------------------------------------------------------------ the grounds

    private fun paint(o: StreetPlace.Site, x: Float, y: Float, ux: Float, uy: Float, half: Float, z: Float, text: String, bg: Int, fg: Int) = o.board(x, y, ux, uy, half, z, text, bg, fg)
    /** What a pack puts between the houses, and who is there. */
    fun dress(p: StreetPack.Place, lat0: Double, lon0: Double, o: StreetPlace.Site, folk: ArrayList<SFolk>) { val kx = 111320.0 * cos(Math.toRadians(lat0)); fun x(b: Double) = ((b - lon0) * kx).toFloat()
        fun y(a: Double) = ((a - lat0) * 110540.0).toFloat()
        for ((i, t) in p.things.withIndex()) { val gx = x(t.lon); val gy = y(t.lat); if (!o.near(gx, gy)) continue; val s = StreetShapes.mix(i * 31 + 5, 77); val h = t.head * PI.toFloat() / 180f; /* the way it looks */ val fx = sin(h); val fy = cos(h); /* along it, as it is seen from before */ val ux = -fy; val uy = fx; if (!o.free(gx, gy)) continue; val c = if (t.c != 0) t.c else 0x7A1E2A
            fun put(r: Float, f: (StreetProps) -> Unit) { f(o.props(gx, gy)); o.claim(gx, gy, r) }
            when (t.kind) {
                "bench" -> put(1f) { it.bench(gx, gy, ux, uy) }; "planter" -> put(1f) { it.planter(gx, gy, ux, uy, s, if (t.a > 0f) t.a else 1.8f) }; "kiosk" -> { put(1.8f) { it.kiosk(gx, gy, ux, uy, s) }; if (t.text.isNotEmpty()) paint(o, gx + fx * 1.05f, gy + fy * 1.05f, fx, fy, 1.2f, 2.15f, t.text, c, 0xFFFFFF) }
                "cart" -> put(1.2f) { it.cart(gx, gy, ux, uy) }; "tea" -> { val n = if (t.a > 0f) t.a.toInt() else 1; for (a in 0 until n) for (b in 0 until max(1, n - 1)) { val tx = gx + ux * a * 3f + fx * b * 3f; val ty = gy + uy * a * 3f + fy * b * 3f; if (o.free(tx, ty)) { o.props(tx, ty).tea(tx, ty, StreetShapes.mix(s + a, b), true); o.claim(tx, ty, 1.3f) } } }
                "picnic" -> put(1.4f) { it.picnic(gx, gy, ux, uy) }; "bin" -> put(.5f) { it.bin(gx, gy, 0) }; "lamp" -> put(.4f) { it.lantern(gx, gy) }; "hedge" -> put(1f) { it.hedge(gx, gy, ux, uy, if (t.a > 0f) t.a else 4f, s) }; "fountain" -> put(2.4f) { it.fountain(gx, gy) }; "gazebo" -> put(3f) { it.gazebo(gx, gy) }; "stall" -> put(1.8f) { it.stall(gx, gy, ux, uy, s) }; "poster" -> put(.8f) { it.poster(gx, gy, ux, uy, s) }
                "bollards" -> { val n = max(2, t.a.toInt()); for (a in 0 until n) { val q = (a - (n - 1) / 2f) * 1.5f; o.props(gx + ux * q, gy + uy * q).bollard(gx + ux * q, gy + uy * q) } }
                "flags" -> { val n = max(1, t.a.toInt()); for (a in 0 until n) { val q = (a - (n - 1) / 2f) * 2.6f; o.high(gx + ux * q, gy + uy * q).flag(gx + ux * q, gy + uy * q, 9f) } }
                "tree" -> o.plant(gx, gy, t.a.toInt(), .85f + s % 30 / 100f, s)
                "patch" -> o.patch(gx, gy, t.a, if (t.c != 0) t.c else 0xB9AE98, K.SLAB, 0, s)
                "dolmus" -> put(.6f) { it.dolmus(gx, gy, ux, uy) }
                // a club's table under its own roof of cloth, with a banner
                "club" -> { val q = o.props(gx, gy); val k = SKit(q.m, null, gx, gy, ux, uy); for (a in floatArrayOf(-1.4f, 1.4f)) for (e in floatArrayOf(-1.1f, 1.1f)) k.rod(a, e, 0f, .025f, 2.2f, .025f, 0xE4E8EA, K.PANEL, 6); for (g in 0..3) { val a = k.at(0f, 0f, g); val l = if (g % 2 == 0) 1.5f else 1.2f; val d = if (g % 2 == 0) 1.2f else 1.5f; q.m.quad(a.x(-l, -d), a.y(-l, -d), 2.2f, a.x(l, -d), a.y(l, -d), 2.2f, a.x(0f, 0f), a.y(0f, 0f), 2.95f, a.x(0f, 0f), a.y(0f, 0f), 2.95f, c, K.CLOTH); a.face(-l, l, -d, 1.95f, 2.2f, c, K.CLOTH) }; k.box(0f, -.5f, 2.2f, .7f, .7f, .75f, 0xF1EEE6, K.WOOD); k.box(0f, -.86f, 2.24f, .02f, .05f, .74f, c, K.CLOTH); for (n in 0..6) k.box(-.9f + n * .3f, -.5f, .21f, .29f, .75f, .765f + n % 3 * .02f, intArrayOf(0xF2C84A, 0x8CC4E0, 0xE88A7A, 0xFDFCF6)[n % 4]); q.w.block(gx + fx * .5f, gy + fy * .5f, ux, uy, 2.3f, .8f); paint(o, gx - fx * 1.05f, gy - fy * 1.05f, fx, fy, 1.35f, 1.35f, t.text, c, 0xFFFFFF); paint(o, gx + fx * .88f, gy + fy * .88f, fx, fy, .95f, .2f, t.text, c, 0xFFFFFF); o.claim(gx, gy, 2f) }
                // a board on two posts that says where one is
                "totem" -> { val q = o.high(gx, gy); val k = SKit(q.m, null, gx, gy, ux, uy); val w = if (t.a > 0f) t.a else 1.7f; for (a in floatArrayOf(-w * .85f, w * .85f)) k.rod(a, 0f, 0f, .06f, 2.9f, .06f, 0x8D949A, K.PANEL, 8); k.box(0f, 0f, w * 2 + .1f, .14f, 1.75f, 2.95f, c, K.PANEL); for ((n, l) in t.text.split('|').withIndex()) for (g in floatArrayOf(1f, -1f)) paint(o, gx + fx * g * .1f, gy + fy * g * .1f, fx * g, fy * g, w, 2.4f - n * w * .27f, l, c, 0xFFFFFF); q.w.block(gx, gy, ux, uy, w * 2, .2f); o.claim(gx, gy, 1.2f) }
                // letters as high as a person, on a plinth
                "name" -> { val q = o.high(gx, gy); val k = SKit(q.m, null, gx, gy, ux, uy); val w = if (t.a > 0f) t.a else 4f; k.box(0f, 0f, w * 2 + .4f, 1f, 0f, .4f, 0xD8D4C8, K.MARBLE); k.box(0f, 0f, w * 2, .3f, .4f, .5f + w * .5f, c, K.PANEL); for (g in floatArrayOf(1f, -1f)) paint(o, gx + fx * g * .18f, gy + fy * g * .18f, fx * g, fy * g, w, .45f, t.text, c, 0xFFFFFF); q.w.block(gx, gy, ux, uy, w * 2 + .4f, 1f); o.claim(gx, gy, 2f) }
                // a place to wait for the bus: a roof, a pane, a bench, its name
                "shelter" -> { val q = o.props(gx, gy); val k = SKit(q.m, null, gx, gy, ux, uy); k.box(0f, .1f, 4.2f, 1.7f, 2.45f, 2.55f, 0x3A4046, K.PANEL); k.box(0f, .85f, 4f, .04f, .25f, 2.3f, 0xA9C4CE, K.GLASS); for (a in floatArrayOf(-2f, 0f, 2f)) k.rod(a, .85f, 0f, .05f, 2.45f, .05f, 0x3A4046, K.PANEL, 8); k.box(0f, .5f, 3f, .4f, .42f, .47f, 0x9A7048, K.WOOD); q.w.block(k.x(0f, .75f), k.y(0f, .75f), ux, uy, 4f, .5f); if (t.text.isNotEmpty()) paint(o, k.x(0f, -.78f), k.y(0f, -.78f), fx, fy, 1.6f, 2.5f, t.text, 0x1F5FAE, 0xFFFFFF); o.claim(gx, gy, 2.2f) }
                "letters" -> paint(o, gx, gy, fx, fy, if (t.a > 0f) t.a else 1.5f, 2.6f, t.text, c, 0xFFFFFF)
            } }
        for ((i, f) in p.people.withIndex()) { val gx = x(f.lon); val gy = y(f.lat); if (o.near(gx, gy)) folk += SFolk(gx, gy, f.head, f.pose, f.job, p.talks[f.talk], f.from, f.to, StreetShapes.mix(i * 17 + 3, 41)) } }
}
