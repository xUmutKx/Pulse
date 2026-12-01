package com.umutk.pulse.extras.ytx

import org.junit.Assert.assertEquals
import org.junit.Test

class FreshRecommendationsTest {
    @Test
    fun recommendations_exclude_current_recent_and_duplicate_videos() {
        val candidates = listOf(
            video("current1234"),
            video("watched1234"),
            video("fresh000001"),
            video("fresh000001"),
            video("fresh000002"),
        )

        val result = freshRecommendations(
            currentId = "current1234",
            candidates = candidates,
            recentlyWatched = setOf("current1234", "watched1234"),
        )

        assertEquals(listOf("fresh000001", "fresh000002"), result.map { it.id })
    }

    private fun video(id: String) = VideoItem(
        id = id,
        title = id,
        channel = "Channel",
        channelUrl = null,
        thumbnail = null,
        avatar = null,
        durationSec = 60,
        views = 0,
        uploaded = null,
    )
}
