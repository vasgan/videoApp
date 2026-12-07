package com.example.myapplication.data.ui_data

import java.time.Instant

data class CalendarEntry(
    val animeId: Long,
    val title: String,
    val episode: Int?,
    val totalEpisodes: Int?,
    val airsAt: Instant,
    val isPremiere: Boolean,
    val posterUrl: String?,
    val detailsUrl: String
)
