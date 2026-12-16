package com.umutk.pulse.extras.ytx

import java.util.concurrent.ConcurrentHashMap

/**
 * When a video does not start (the extraction hangs or fails, the stream is refused, or the player sits on the spinner), the next way to play it.
 * The steps, in order, each tried once per opening of the video:
 *  0: as usual (the adaptive ladder, or the picked video + audio)
 *  1: a fresh extraction (new stream addresses), as usual
 *  2: a fresh extraction through YouTube's other clients (TV, VR, iOS, embedded), no adaptive ladder
 *  3: the same addresses, read plainly (one stream with picture and sound when there is one, no generated DASH)
 *  4: YouTube's HLS manifest, when it gives one
 * After the last step the error stays on screen with its Retry button.
 */
object SourceFallback {
    const val FRESH = 1
    const val OTHER_CLIENTS = 2
    const val PLAIN = 3
    const val HLS = 4
    private const val LAST = HLS

    private val steps = ConcurrentHashMap<String, Int>()
    private val forced: MutableSet<String> = ConcurrentHashMap.newKeySet()

    fun step(id: String): Int = steps[id] ?: 0

    /** A new opening of the video: from the first step again. */
    fun reset(id: String) { steps.remove(id); forced.remove(id) }

    /** Moves to [to] (never back); the clients are switched from [OTHER_CLIENTS] on. */
    fun moveTo(id: String, to: Int) {
        val now = maxOf(step(id), to.coerceAtMost(LAST))
        steps[id] = now
        if (now >= OTHER_CLIENTS) forced.add(id)
    }

    /** The next step, or null when every one was tried. */
    fun advance(id: String): Int? {
        val next = step(id) + 1
        if (next > LAST) return null
        moveTo(id, next)
        return next
    }

    /** Whether YouTube's answer for this video is taken from the other clients even when it said OK. */
    fun usesOtherClients(id: String): Boolean = id in forced

    /** Errors no other source can fix (the video is private, paid, members-only or not allowed in this country). */
    fun isPermanent(t: Throwable): Boolean = t is org.schabi.newpipe.extractor.exceptions.GeographicRestrictionException ||
        t is org.schabi.newpipe.extractor.exceptions.PrivateContentException ||
        t is org.schabi.newpipe.extractor.exceptions.PaidContentException ||
        (t is org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException && t.message.orEmpty().contains("member", ignoreCase = true))
}
