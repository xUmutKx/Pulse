package com.umutk.pulse.extras.video

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.Tracks
import androidx.media3.common.util.Consumer
import androidx.media3.extractor.text.CuesWithTiming
import androidx.media3.extractor.text.DefaultSubtitleParserFactory
import androidx.media3.extractor.text.SubtitleParser

/*
 * Styled subtitles inside a video file (ASS / SSA tracks of an MKV): the player's own reader keeps only part of the styling. Its parser is
 * wrapped here so the raw lines are also remembered, under the text the player will show for them; when that text comes up, AssRender.kt
 * draws the raw line with all of its styling instead.
 */
internal object AssCapture {
    private const val KEEP = 4000
    // by the shown text; lines that read the same but are dressed differently (layers of one sign) are kept side by side
    private val byText = object : LinkedHashMap<String, LinkedHashMap<String, AssEvent>>(256, .75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, LinkedHashMap<String, AssEvent>>): Boolean = size > KEEP
    }

    fun put(e: AssEvent) {
        synchronized(byText) {
            val same = byText.getOrPut(e.plain) { LinkedHashMap() }
            val k = "${e.layer}|${e.text}"
            same.remove(k); same[k] = e
            if (same.size > 8) same.remove(same.keys.first())
        }
    }

    /** The last [count] raw lines that show as [text]. */
    fun find(text: String, count: Int): List<AssEvent> = synchronized(byText) { byText[text]?.values?.toList()?.takeLast(count).orEmpty() }

    /** The styled text track the player shows now is an ASS / SSA one. */
    fun selected(tracks: Tracks): Boolean = tracks.groups.any { g ->
        g.type == C.TRACK_TYPE_TEXT && (0 until g.length).any { i ->
            g.isTrackSelected(i) && g.getTrackFormat(i).let { it.sampleMimeType == MimeTypes.TEXT_SSA || it.codecs == MimeTypes.TEXT_SSA }
        }
    }

    fun factory(): SubtitleParser.Factory {
        val real = DefaultSubtitleParserFactory()
        return object : SubtitleParser.Factory {
            override fun supportsFormat(format: Format): Boolean = real.supportsFormat(format)
            override fun getCueReplacementBehavior(format: Format): Int = real.getCueReplacementBehavior(format)
            override fun create(format: Format): SubtitleParser =
                if (format.sampleMimeType == MimeTypes.TEXT_SSA) Tee(real.create(format), format) else real.create(format)
        }
    }

    private class Tee(private val real: SubtitleParser, format: Format) : SubtitleParser {
        private val line = format.initializationData.getOrNull(0)?.toString(Charsets.UTF_8)
        private val header = runCatching { format.initializationData.getOrNull(1)?.let { parseAssHeader(it.toString(Charsets.UTF_8)) } }.getOrNull()

        override fun parse(data: ByteArray, offset: Int, length: Int, outputOptions: SubtitleParser.OutputOptions, output: Consumer<CuesWithTiming>) {
            runCatching {
                val text = String(data, offset, length, Charsets.UTF_8)
                parseAssSample(text, header, line).forEach { put(it) }
            }
            real.parse(data, offset, length, outputOptions, output)
        }

        override fun getCueReplacementBehavior(): Int = real.cueReplacementBehavior
        override fun reset() = real.reset()
    }
}
