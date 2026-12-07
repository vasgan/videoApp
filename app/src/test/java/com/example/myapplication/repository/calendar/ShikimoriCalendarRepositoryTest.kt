package com.example.myapplication.repository.calendar

import com.example.myapplication.data.db.calendar.BlockedShikimoriTitle
import com.example.myapplication.data.db.calendar.BlockedShikimoriTitleDao
import com.example.myapplication.data.network.Error
import com.example.myapplication.data.network.Success
import com.example.myapplication.data.network.shikimori.ShikimoriApi
import com.example.myapplication.data.network.shikimori.ShikimoriCalendarResponse
import com.example.myapplication.data.network.shikimori.ShikimoriPostersRequest
import com.example.myapplication.data.network.shikimori.ShikimoriPostersResponse
import com.google.gson.Gson
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.Instant

class ShikimoriCalendarRepositoryTest {
    @Test
    fun mapsScheduleAndSkipsRowsWithoutAnAiringTime() = runBlocking {
        val result = repositoryFor(
            """
            [
              {
                "next_episode": 1,
                "next_episode_at": "2026-11-24T22:30:00.000+03:00",
                "anime": {
                  "id": 42,
                  "name": "Original title",
                  "russian": "",
                  "status": "anons",
                  "episodes": 12,
                  "url": "/animes/42-original-title",
                  "image": {"preview": "/images/42.jpg"}
                }
              },
              {"next_episode_at": null, "anime": {"id": 43, "name": "No date"}}
            ]
            """.trimIndent()
        ).getCalendar().single()

        check(result is Success)
        val entry = result.data.single()
        assertEquals(42L, entry.animeId)
        assertEquals("Original title", entry.title)
        assertEquals(1, entry.episode)
        assertEquals(12, entry.totalEpisodes)
        assertEquals(Instant.parse("2026-11-24T19:30:00Z"), entry.airsAt)
        assertTrue(entry.isPremiere)
        assertEquals("https://shikimori.io/images/42.jpg", entry.posterUrl)
        assertEquals("https://shikimori.io/animes/42-original-title", entry.detailsUrl)
    }

    @Test
    fun leavesTheTotalUnknownWhenItIsZeroMissingOrLessThanTheNextEpisode() = runBlocking {
        val result = repositoryFor(
            """
            [
              {"next_episode":6,"next_episode_at":"2026-11-24T22:30:00+03:00",
               "anime":{"id":1,"name":"Zero","episodes":0}},
              {"next_episode":6,"next_episode_at":"2026-11-24T22:30:00+03:00",
               "anime":{"id":2,"name":"Missing"}},
              {"next_episode":6,"next_episode_at":"2026-11-24T22:30:00+03:00",
               "anime":{"id":3,"name":"Inconsistent","episodes":5}}
            ]
            """.trimIndent()
        ).getCalendar().single()

        check(result is Success)
        assertEquals(listOf(6, 6, 6), result.data.map { it.episode })
        assertTrue(result.data.all { it.totalEpisodes == null })
    }

    @Test
    fun usesTheAppPlaceholderAndCanonicalUrlWhenNeeded() = runBlocking {
        val result = repositoryFor(
            """
            [{
              "next_episode_at": "2026-11-24T22:30:00.000+03:00",
              "anime": {
                "id": 42,
                "russian": "Название",
                "image": {"preview": "/assets/globals/missing_preview.jpg"}
              }
            }]
            """.trimIndent()
        ).getCalendar().single()

        check(result is Success)
        val entry = result.data.single()
        assertEquals("Название", entry.title)
        assertNull(entry.posterUrl)
        assertEquals("https://shikimori.io/animes/42", entry.detailsUrl)
    }

    @Test
    fun loadsMissingPostersInBatchesAndKeepsResultsWhenALaterBatchFails() = runBlocking {
        val calendar = (1..52).joinToString(prefix = "[", postfix = "]") { id ->
            val image = if (id == 52) ""","image":{"preview":"/existing.jpg"}""" else ""
            """
            {"next_episode_at":"2026-11-24T22:30:00.000+03:00",
             "anime":{"id":$id,"name":"Anime $id"$image}}
            """.trimIndent()
        }
        val requests = mutableListOf<ShikimoriPostersRequest.Variables>()
        val states = repositoryFor(calendar) { request ->
            requests += request.variables
            if (request.variables.limit == 1) throw IOException("Poster request failed")
            Gson().fromJson(
                """
                {"data":{"animes":[
                  {"id":"1","poster":{"mainUrl":"/poster.webp","originalUrl":"/poster.jpg"}},
                  {"id":"2","poster":{"originalUrl":"/original.jpg"}}
                ]}}
                """.trimIndent(),
                ShikimoriPostersResponse::class.java
            )
        }.getCalendar().toList()

        assertEquals(listOf((1..50).joinToString(","), "51"), requests.map { it.ids })
        assertEquals(listOf(50, 1), requests.map { it.limit })
        assertEquals(2, states.size)
        val initial = (states.first() as Success).data.associateBy { it.animeId }
        val updated = (states.last() as Success).data.associateBy { it.animeId }
        assertEquals(initial.keys, updated.keys)
        assertNull(initial.getValue(1L).posterUrl)
        assertEquals("https://shikimori.io/poster.webp", updated.getValue(1L).posterUrl)
        assertEquals("https://shikimori.io/original.jpg", updated.getValue(2L).posterUrl)
        assertNull(updated.getValue(51L).posterUrl)
        assertEquals(initial.getValue(52L), updated.getValue(52L))
    }

    @Test
    fun distinguishesAnEmptyScheduleFromAnUnusableResponse() = runBlocking {
        val empty = repositoryFor("[]").getCalendar().single()
        val invalid = repositoryFor("[{}]").getCalendar().single()

        check(empty is Success)
        assertTrue(empty.data.isEmpty())
        assertTrue(invalid is Error)
    }

    private fun repositoryFor(
        json: String,
        posters: (ShikimoriPostersRequest) -> ShikimoriPostersResponse = {
            ShikimoriPostersResponse(null)
        }
    ): CalendarRepository =
        ShikimoriCalendarRepository(object : ShikimoriApi {
            override suspend fun getCalendar(): List<ShikimoriCalendarResponse?> =
                Gson().fromJson(json, Array<ShikimoriCalendarResponse>::class.java).toList()

            override suspend fun getPosters(request: ShikimoriPostersRequest): ShikimoriPostersResponse =
                posters(request)
        }, object : BlockedShikimoriTitleDao {
            override suspend fun getIds() = emptyList<Long>()
            override suspend fun insert(title: BlockedShikimoriTitle) = Unit
        })
}
