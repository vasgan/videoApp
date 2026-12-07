package com.example.myapplication.player

import com.example.myapplication.settings.PreferredVideoQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PreferredVideoQualityTest {
    @Test
    fun `default chooses the middle distinct resolution`() {
        val default = PreferredVideoQuality.DEFAULT
        assertEquals(720, default.selectHeight(listOf(1080, 0, 720, 480, 1080)))
        assertEquals(480, default.selectHeight(listOf(1080, 480)))
        assertEquals(480, default.selectHeight(listOf(1080, 720, 480, 360)))
        assertEquals(720, default.selectHeight(listOf(720)))
    }

    @Test
    fun `lowest and highest follow the options for each episode`() {
        val firstEpisode = listOf(1080, 360, 720)
        val secondEpisode = listOf(480, 720)
        assertEquals(360, PreferredVideoQuality.LOWEST.selectHeight(firstEpisode))
        assertEquals(1080, PreferredVideoQuality.HIGHEST.selectHeight(firstEpisode))
        assertEquals(480, PreferredVideoQuality.LOWEST.selectHeight(secondEpisode))
        assertEquals(720, PreferredVideoQuality.HIGHEST.selectHeight(secondEpisode))
    }

    @Test
    fun `missing resolutions leave selection to the player`() {
        PreferredVideoQuality.entries.forEach { quality ->
            assertNull(quality.selectHeight(emptyList()))
            assertNull(quality.selectHeight(listOf(0, -1)))
        }
    }

    @Test
    fun `duplicate URLs are treated as one stream with discoverable tracks`() {
        val sources = EpisodeVideoSources("playlist", "playlist", "playlist")
        assertEquals("playlist", sources.defaultUrl)
        assertEquals(emptyMap<Int, String>(), sources.separateStreams)
    }

    @Test
    fun `separate streams can be selected when a resolution URL is missing`() {
        val sources = EpisodeVideoSources("", "720-url", "1080-url")
        assertEquals("720-url", sources.defaultUrl)
        assertEquals(mapOf(720 to "720-url", 1080 to "1080-url"), sources.separateStreams)
    }
}
