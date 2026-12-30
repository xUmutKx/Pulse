package com.umutk.pulse.extras.maps

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

/**
 * Whether anybody looks at Maps. What asks again and again (buses, arrivals, a place that is still looked for) waits here while Maps lies in the background: Android counts that work
 * and closes the app for it. A navigation goes on: its card and its voice need all of it.
 */
internal object MapSeen {
    val on = MutableStateFlow(true)
    suspend fun wait() { if (!on.value) on.first { it } }
}
