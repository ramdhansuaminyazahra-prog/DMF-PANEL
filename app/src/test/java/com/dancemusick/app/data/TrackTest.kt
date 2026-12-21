package com.dancemusick.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackTest {
    @Test
    fun parsesYoutubeIso8601Durations() {
        assertEquals(225, parseIso8601Duration("PT3M45S"))
        assertEquals(3_723, parseIso8601Duration("PT1H2M3S"))
        assertEquals(3_600, parseIso8601Duration("PT1H"))
        assertEquals(90, parseIso8601Duration("PT90S"))
    }

    @Test
    fun formatsDurationForPlayer() {
        assertEquals("3:45", formatDuration(225))
        assertEquals("60:00", formatDuration(3_600))
        assertEquals("LIVE", formatDuration(0))
    }
}
