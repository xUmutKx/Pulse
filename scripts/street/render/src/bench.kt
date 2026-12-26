package com.umutk.pulse.extras.maps
object Bench { @JvmStatic fun main(a: Array<String>) { Hook.ready(); val w = SWear(0x17161B, 0x17161A, hairdo = 16, cut = 27, legs = 5, boots = 4)
  for (r in 0..3) for ((n, c) in listOf(false to false, true to false, true to true)) { val t = System.nanoTime(); var v = 0; for (i in 0 until 8) v += StreetPeople.make(9, n, c, w.copy(cut = 20 + i)).n; println("near $n close $c ms ${(System.nanoTime() - t) / 8e6} tris ${v / 8 / SMesh.STRIDE / 3} kb ${v / 8 * 4 / 1024}") } } }
