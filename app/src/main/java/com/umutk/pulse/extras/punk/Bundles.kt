// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import android.content.Context
import java.io.File
import java.util.zip.ZipFile

/**
 * XAPK, APKS and APKM files (what APKCombo, APKMirror and the mod sites hand out for apps made of several APKs): a zip with the base APK and
 * its splits inside. The APKs are taken out and only the ones this phone needs are kept (its processor, its screen density, its languages),
 * the same choice Play makes, and they go into one install session together.
 */
object Bundles {
    private val ABIS = listOf("arm64_v8a", "armeabi_v7a", "x86_64", "x86")
    private val DENS = listOf("ldpi", "mdpi", "tvdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi")

    /** The APKs inside [f] when it is a bundle, written into [dir]; null when [f] is a plain APK (or not a zip at all). */
    fun expand(c: Context, f: File, dir: File): List<File>? {
        val names = runCatching { ZipFile(f).use { z -> z.entries().asSequence().map { it.name }.toList() } }.getOrNull() ?: return null
        // a plain APK has its manifest at the top; a bundle has APKs inside instead
        if ("AndroidManifest.xml" in names) return null
        val apks = names.filter { it.endsWith(".apk", true) && !it.contains("..") }
        if (apks.isEmpty()) return null
        val keep = choose(c, apks)
        val out = File(dir, "bundle").apply { deleteRecursively(); mkdirs() }
        val files = ZipFile(f).use { z ->
            keep.mapIndexed { i, n ->
                val dest = File(out, "$i-" + n.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_"))
                z.getInputStream(z.getEntry(n)).use { i2 -> dest.outputStream().buffered(256 * 1024).use { o -> i2.copyTo(o, 256 * 1024) } }
                dest
            }
        }
        f.delete()
        return files
    }

    /** The base APK first, then the splits this phone uses (one processor, the nearest density, its languages and English). */
    fun choose(c: Context, apks: List<String>): List<String> {
        fun key(n: String) = n.substringAfterLast('/').lowercase().replace('-', '_')
        val base = apks.firstOrNull { key(it) == "base.apk" } ?: apks.firstOrNull { !key(it).contains("config.") && !key(it).startsWith("split_") } ?: apks.first()
        val splits = apks - base
        val mine = android.os.Build.SUPPORTED_ABIS.map { it.replace('-', '_').lowercase() }
        val abiOf = { n: String -> ABIS.firstOrNull { a -> Regex("(?<![a-z0-9])$a(?![a-z0-9])").containsMatchIn(key(n)) } }
        val offered = splits.mapNotNull(abiOf).toSet()
        val bestAbi = mine.firstOrNull { it in offered }
        // the bundle only has other processors' libraries (e.g. 32-bit only on a 64-bit-only phone): the base alone would be a broken install
        check(offered.isEmpty() || bestAbi != null) { DownloadQueue.noAbi() }
        val dpi = c.resources.displayMetrics.densityDpi
        val want = when { dpi <= 120 -> "ldpi"; dpi <= 160 -> "mdpi"; dpi <= 213 -> "tvdpi"; dpi <= 240 -> "hdpi"; dpi <= 320 -> "xhdpi"; dpi <= 480 -> "xxhdpi"; else -> "xxxhdpi" }
        val densOf = { n: String -> DENS.firstOrNull { d -> Regex("(?<![a-z0-9])$d(?![a-z0-9])").containsMatchIn(key(n)) } }
        val offeredDens = splits.mapNotNull(densOf).toSet()
        val bestDens = if (want in offeredDens) want else offeredDens.minByOrNull { Math.abs(DENS.indexOf(it) - DENS.indexOf(want)) }
        val langs = buildSet { val ll = c.resources.configuration.locales; for (i in 0 until ll.size()) add(ll[i].language.lowercase()); add("en") }
        val langRe = Regex("config\\.([a-z]{2,3})(?:[_-][a-z0-9]{2,4})?\\.apk$")
        val kept = splits.filter { n ->
            val a = abiOf(n); if (a != null) return@filter a == bestAbi
            val d = densOf(n); if (d != null) return@filter d == bestDens
            val l = langRe.find(key(n))?.groupValues?.get(1)
            l == null || l in langs
        }
        return listOf(base) + kept
    }
}
