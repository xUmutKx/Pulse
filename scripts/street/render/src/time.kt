package com.umutk.pulse.extras.maps
import java.io.File
/** How long a piece of town takes to be made, and where: lat lon far. */
object Time { @JvmStatic fun main(a: Array<String>) { val lat = a[0].toDouble(); val lon = a[1].toDouble(); val far = a.getOrNull(2)?.toInt() ?: 1; Hook.ready(); val dir = File("cache")
    val t0 = System.nanoTime(); SNoise.soft; SNoise.fine; StreetVehicles.all; StreetTrees.all; println("shapes ${(System.nanoTime() - t0) / 1000000} ms")
    val me = Thread.currentThread(); val hits = java.util.TreeMap<String, Int>(); var on = false; var stop = false
    val s = Thread { while (!stop) { Thread.sleep(2); if (!on) continue; val st = me.stackTrace; val f = st.firstOrNull { it.className.endsWith("StreetWorld") && it.fileName == "StreetWorld.kt" }; val k = if (f == null) "-" else "${f.lineNumber} ${f.methodName}"; hits.merge(k, 1, Int::plus) } }; s.isDaemon = true; s.start()
    for (i in -1 until 4) { on = i > 1; val t = System.nanoTime(); val m0 = Runtime.getRuntime().let { it.totalMemory() - it.freeMemory() }; val w = StreetWorld.load(dir, lat, lon, maxOf(i, 0) * 80f, 0f, i <= 0, far, i < 0); println("load $i ${(System.nanoTime() - t) / 1000000} ms solid ${w.chunks.sumOf { it.count }} ground ${w.ground.corners} far ${w.far.corners} hor ${w.horizon.corners} houses ${w.buildings.size} MB ${(w.solid.n + w.ground.n + w.far.n + w.horizon.n + w.pools.n) / 262144}") }
    stop = true; val sum = hits.values.sum(); hits.entries.sortedByDescending { it.value }.take(40).forEach { println("%4.1f%%  %s".format(it.value * 100.0 / sum, it.key)) }; System.exit(0) } }
