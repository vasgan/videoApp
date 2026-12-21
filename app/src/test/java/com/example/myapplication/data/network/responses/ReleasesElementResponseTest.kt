package com.example.myapplication.data.network.responses

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleasesElementResponseTest {
    @Test
    fun parsesLatestEpisodeOrdinalAndAllowsMissingEpisode() {
        val gson = Gson()

        val latest = gson.fromJson(
            """{"id":10339,"episodes_total":12,"latest_episode":{"ordinal":11}}""",
            ReleasesElementResponse::class.java
        )
        val catalog = gson.fromJson(
            """{"id":10339}""",
            ReleasesElementResponse::class.java
        )

        assertEquals(11, latest.latestEpisode?.ordinal)
        assertEquals(12, latest.episodesTotal)
        assertNull(catalog.latestEpisode)
    }
}
