package com.umutk.pulse.extras.store

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PulseAppsRemoteTest {
    @Test
    fun comparesDottedVersionsNumerically() {
        assertTrue(PulseAppsRemote.compareVersions("2.0.10", "2.0.9") > 0)
        assertEquals(0, PulseAppsRemote.compareVersions("2.1", "2.1.0"))
        assertTrue(PulseAppsRemote.compareVersions("2.0.9", "2.0.10") < 0)
    }
}
