package com.umutk.pulse.extras.ytx

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoZoomTest {
    @Test
    fun fullscreen_vertical_swipe_adjusts_zoom_up_to_500_percent() {
        assertEquals(5f, videoZoomAfterSwipe(1f, 600f, 1000f), 0.001f)
        assertEquals(1f, videoZoomAfterSwipe(5f, -600f, 1000f), 0.001f)
        assertEquals(3f, videoZoomAfterSwipe(1f, 300f, 1000f), 0.001f)
    }

    @Test
    fun zoom_remains_within_bounds_for_large_swipes() {
        assertEquals(5f, videoZoomAfterSwipe(4f, 10_000f, 1000f), 0.001f)
        assertEquals(1f, videoZoomAfterSwipe(2f, -10_000f, 1000f), 0.001f)
    }
}
