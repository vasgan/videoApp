package com.example.myapplication.player

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AutoSkipDelayTest {
    private val clock = TestTimeSource()
    private val delay = AutoSkipDelay(clock)

    @Test
    fun skipsAfterFiveSecondsInsideSegment() {
        assertNull(delay.targetWhenReady(0, 90_000L))
        clock += 4_999.milliseconds
        assertNull(delay.targetWhenReady(0, 90_000L))
        clock += 1.milliseconds
        assertEquals(90_000L, delay.targetWhenReady(0, 90_000L))
    }

    @Test
    fun startsOverWhenTheTargetDisappears() {
        assertNull(delay.targetWhenReady(0, 90_000L))
        clock += 4.seconds
        assertNull(delay.targetWhenReady(0, null))
        clock += 1.seconds
        assertNull(delay.targetWhenReady(0, 90_000L))
        clock += 5.seconds
        assertEquals(90_000L, delay.targetWhenReady(0, 90_000L))
    }

    @Test
    fun startsOverForAnotherSegmentOrEpisode() {
        assertNull(delay.targetWhenReady(0, 90_000L))
        clock += 4.seconds
        assertNull(delay.targetWhenReady(0, 1_200_000L))
        clock += 4.seconds
        assertNull(delay.targetWhenReady(1, 1_200_000L))
        clock += 5.seconds
        assertEquals(1_200_000L, delay.targetWhenReady(1, 1_200_000L))
    }
}
