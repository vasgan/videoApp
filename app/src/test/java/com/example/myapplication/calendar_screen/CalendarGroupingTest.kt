package com.example.myapplication.calendar_screen

import com.example.myapplication.data.ui_data.CalendarEntry
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class CalendarGroupingTest {
    @Test
    fun groupsByLocalDateAndOrdersEpisodesByAiringTime() {
        val entries = listOf(
            entry(3, "2026-11-24T20:00:00Z"),
            entry(1, "2026-11-24T16:30:00Z"),
            entry(2, "2026-11-24T17:30:00Z")
        )

        val days = groupCalendarByDay(entries, ZoneId.of("Asia/Novosibirsk"))

        assertEquals(
            listOf(LocalDate.of(2026, 11, 24), LocalDate.of(2026, 11, 25)),
            days.keys.toList()
        )
        assertEquals(listOf(listOf(1L), listOf(2L, 3L)), days.values.map { day -> day.map { it.animeId } })
    }

    private fun entry(id: Long, time: String) = CalendarEntry(
        animeId = id,
        title = "Anime $id",
        episode = 1,
        totalEpisodes = null,
        airsAt = Instant.parse(time),
        isPremiere = false,
        posterUrl = null,
        detailsUrl = "https://shikimori.io/animes/$id"
    )
}
