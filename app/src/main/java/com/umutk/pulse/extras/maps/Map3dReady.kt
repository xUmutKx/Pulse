package com.umutk.pulse.extras.maps

import com.umutk.pulse.tr

/** The 3D models that come with Pulse, written in the same parts as an own model (see [Map3d]): a tap in the 3D models page adds one. */
object Map3dReady {
    private fun p(s: String, x: Double, y: Double, w: Double, d: Double, z: Double, h: Double, c: Long) = Map3d.Part(s, x, y, w, d, z, h, c.toInt())
    private fun box(x: Double, y: Double, w: Double, d: Double, z: Double, h: Double, c: Long) = p("box", x, y, w, d, z, h, c)

    fun of(kind: String): List<Map3d.Model> = when (kind) {
        "tower" -> listOf(
            Map3d.Model(tr("Glass tower", "Cam kule"), kind, buildList {
                for (i in 0 until 8) { val z = i / 8.0; add(box(0.0, 0.0, 1.0, 1.0, z, z + .1, 0xFF5B8DB8)); add(box(0.0, 0.0, 1.0, 1.0, z + .1, z + .125, 0xFFDCE8F2)) }
                add(box(.25, .25, .5, .5, 1.0, 1.1, 0xFF3D5A75)); add(p("cone", .45, .45, .1, .1, 1.1, 1.35, 0xFFB0B8C4))
            }),
            Map3d.Model(tr("Stepped tower", "Basamaklı kule"), kind, listOf(
                box(0.0, 0.0, 1.0, 1.0, 0.0, .5, 0xFFC9B79C), box(.12, .12, .76, .76, .5, .8, 0xFFD6C6AC), box(.25, .25, .5, .5, .8, 1.0, 0xFFE2D4BC),
                p("pyramid", .35, .35, .3, .3, 1.0, 1.2, 0xFF5E8C7A),
            )),
        )
        "block" -> listOf(
            Map3d.Model(tr("Balcony block", "Balkonlu apartman"), kind, buildList {
                add(box(0.0, 0.0, 1.0, 1.0, 0.0, 1.0, 0xFFEADFC8))
                for (i in 1 until 6) { val z = i / 6.0; add(box(.08, -.06, .35, .08, z, z + .05, 0xFFB5654A)); add(box(.57, -.06, .35, .08, z, z + .05, 0xFFB5654A)) }
                add(box(0.0, 0.0, 1.0, 1.0, 1.0, 1.05, 0xFF9A4F3A)); add(box(.4, .4, .2, .2, 1.05, 1.14, 0xFF8C8C92))
            }),
        )
        "house" -> listOf(
            Map3d.Model(tr("Red roof house", "Kırmızı çatılı ev"), kind, listOf(
                box(0.0, 0.0, 1.0, 1.0, 0.0, 1.0, 0xFFF2E6CF), p("pyramid", -.05, -.05, 1.1, 1.1, 1.0, 1.55, 0xFFC0472F),
                box(.42, -.02, .16, .04, 0.0, .5, 0xFF6B4226), box(.14, -.02, .16, .04, .4, .7, 0xFF7FB6E8), box(.7, -.02, .16, .04, .4, .7, 0xFF7FB6E8),
                box(.72, .6, .1, .12, 1.0, 1.5, 0xFF8A5A4A),
            )),
        )
        "car" -> listOf(
            Map3d.Model(tr("Taxi", "Taksi"), kind, listOf(
                box(0.0, .05, 1.0, .9, .35, .85, 0xFFF5C518), box(.25, .1, .48, .8, .85, 1.35, 0xFF2B3A4A), box(.27, .1, .44, .8, 1.35, 1.45, 0xFFF5C518),
                box(.45, .35, .12, .3, 1.45, 1.65, 0xFFFFFFFF),
                p("cyl", .08, 0.0, .18, .15, 0.0, .6, 0xFF17171A), p("cyl", .74, 0.0, .18, .15, 0.0, .6, 0xFF17171A),
                p("cyl", .08, .85, .18, .15, 0.0, .6, 0xFF17171A), p("cyl", .74, .85, .18, .15, 0.0, .6, 0xFF17171A),
            )),
        )
        else -> listOf(
            Map3d.Model(tr("Walker", "Yürüyen"), kind, listOf(
                box(.15, .25, .28, .5, 0.0, .8, 0xFF33415C), box(.57, .25, .28, .5, 0.0, .8, 0xFF33415C), box(.08, .1, .84, .8, .8, 1.45, 0xFFE5484D),
                p("cyl", .25, .15, .5, .7, 1.45, 1.75, 0xFFF1C6A0), p("dome", .22, .1, .56, .8, 1.68, 1.85, 0xFF3B2A1A),
            )),
        )
    }
}
