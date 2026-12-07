package com.example.myapplication.data.ui_data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkipTimeTest {
    @Test
    fun skipsOpeningStartingAtZero() {
        assertEquals(90_000L, SkipTime(0, 90).endPositionIfInside(0L))
    }

    @Test
    fun skipsFromStartUntilEndOfSegment() {
        val segment = SkipTime(120, 180)

        assertNull(segment.endPositionIfInside(119_999L))
        assertEquals(180_000L, segment.endPositionIfInside(120_000L))
        assertEquals(180_000L, segment.endPositionIfInside(179_999L))
        assertNull(segment.endPositionIfInside(180_000L))
    }

    @Test
    fun ignoresMissingOrInvalidSegments() {
        assertNull(SkipTime(0, 0).endPositionIfInside(0L))
        assertNull(SkipTime(90, 30).endPositionIfInside(60_000L))
        assertNull(SkipTime(-1, 90).endPositionIfInside(0L))
    }

    @Test
    fun detectsValidTimingBeforePlaybackReachesTheSegment() {
        assertTrue(SkipTime(0, 90).isValid)
        assertTrue(SkipTime(120, 180).isValid)
        assertFalse(SkipTime(0, 0).isValid)
        assertFalse(SkipTime(90, 30).isValid)
        assertFalse(SkipTime(-1, 90).isValid)
    }
}
