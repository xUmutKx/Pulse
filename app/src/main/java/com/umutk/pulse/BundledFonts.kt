package com.umutk.pulse

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

/** Bundled fonts (res/font, all OFL): the ArtCraft title and Word's font list. The first one is Newsreader, a serif. */
val BundledFonts: List<Pair<String, FontFamily>> = listOf(
    "Newsreader" to FontFamily(Font(R.font.newsreader_regular)),
    "Inter" to FontFamily(Font(R.font.inter_regular)),
    "Bebas Neue" to FontFamily(Font(R.font.bebasneue_regular)),
    "Pacifico" to FontFamily(Font(R.font.pacifico_regular)),
    "Lobster" to FontFamily(Font(R.font.lobster_regular)),
    "Press Start 2P" to FontFamily(Font(R.font.pressstart2p_regular)),
    "Righteous" to FontFamily(Font(R.font.righteous_regular)),
)

/**
 * The font of the music player and the lyrics: Inter, a variable font with every weight (Bold really is bold) and the Latin, Turkish, Greek and Cyrillic letters,
 * so titles and lyrics in other languages are not drawn with missing-character boxes. Below Android 8 the system picks the weight itself.
 */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val PlayerFont: FontFamily = FontFamily(listOf(400, 500, 600, 700, 800).map { w ->
    Font(R.font.inter_regular, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
})

/** Draws [content] with [PlayerFont] as the text font. */
@androidx.compose.runtime.Composable
fun WithPlayerFont(content: @androidx.compose.runtime.Composable () -> Unit) {
    androidx.compose.material3.ProvideTextStyle(androidx.compose.ui.text.TextStyle(fontFamily = PlayerFont), content)
}

/**
 * Fonts that are not inside the app: the bigger decorative ones are fetched once, the first time they are asked for, from the Google Fonts repository (OFL) and kept
 * in the app's files. Until the file is here (or with no network) the fallback family is drawn, so nothing waits on the download; the screens that read [rev]
 * draw again with the real font when it arrives.
 */
object OnDemandFonts {
    private val SOURCES = mapOf(
        "tilt_neon" to "https://raw.githubusercontent.com/google/fonts/main/ofl/tiltneon/TiltNeon%5BXROT,YROT%5D.ttf",
    )
    /** The folder the fonts are kept in; set when the app starts. */
    @Volatile var dir: java.io.File? = null
    /** Bumped when a font has arrived. */
    var rev by androidx.compose.runtime.mutableIntStateOf(0)
    private val busy = HashSet<String>()
    private val cache = HashMap<String, FontFamily>()

    fun family(id: String, fallback: FontFamily): FontFamily {
        @Suppress("UNUSED_EXPRESSION") rev
        synchronized(cache) { cache[id]?.let { return it } }
        val d = dir ?: return fallback
        val f = java.io.File(d, "$id.ttf")
        if (f.length() > 4096) {
            val fam = runCatching { FontFamily(androidx.compose.ui.text.font.Font(f)) }.getOrNull()
            if (fam != null) { synchronized(cache) { cache[id] = fam }; return fam }
            f.delete()
        }
        fetch(d, id)
        return fallback
    }

    private fun fetch(d: java.io.File, id: String) {
        val url = SOURCES[id] ?: return
        synchronized(busy) { if (!busy.add(id)) return }
        Thread {
            try {
                d.mkdirs()
                val tmp = java.io.File(d, "$id.part")
                val con = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply { connectTimeout = 15_000; readTimeout = 30_000 }
                try {
                    if (con.responseCode !in 200..299) return@Thread
                    con.inputStream.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
                } finally { con.disconnect() }
                // only a real font file is kept (TrueType or OpenType header), never an error page
                val head = tmp.inputStream().use { s -> ByteArray(4).also { s.read(it) } }
                val ok = head.contentEquals(byteArrayOf(0, 1, 0, 0)) || String(head, Charsets.ISO_8859_1) in setOf("OTTO", "true")
                if (ok && tmp.renameTo(java.io.File(d, "$id.ttf"))) android.os.Handler(android.os.Looper.getMainLooper()).post { rev++ } else tmp.delete()
            } catch (e: Exception) {
                android.util.Log.w("OnDemandFonts", "$id not fetched", e)
            } finally { synchronized(busy) { busy.remove(id) } }
        }.start()
    }
}
