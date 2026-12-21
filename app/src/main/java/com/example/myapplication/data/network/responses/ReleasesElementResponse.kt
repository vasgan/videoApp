package com.example.myapplication.data.network.responses

import com.google.gson.annotations.SerializedName

data class ReleasesElementResponse(
    val id: String,
    val year: String,
    val poster: ImageResponse,
    val isOngoing: Boolean,
    val name: NameResponse,
    val description: String?,
    @SerializedName("episodes_total") val episodesTotal: Int?,
    val genres: List<GenresResponse>,
    @SerializedName("latest_episode") val latestEpisode: LatestEpisodeResponse? = null
)

data class LatestEpisodeResponse(
    val ordinal: Int
)
