package com.example.myapplication.data.network.shikimori

import com.google.gson.annotations.SerializedName
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST

internal const val SHIKIMORI_BASE_URL = "https://shikimori.io/"
private const val USER_AGENT_HEADER = "User-Agent: AnimeWatch"
private const val ACCEPT_JSON_HEADER = "Accept: application/json"
private const val NO_STORE_HEADER = "Cache-Control: no-store"

interface ShikimoriApi {
    @Headers(USER_AGENT_HEADER, ACCEPT_JSON_HEADER, NO_STORE_HEADER)
    @GET("api/calendar")
    suspend fun getCalendar(): List<ShikimoriCalendarResponse?>

    @Headers(USER_AGENT_HEADER, ACCEPT_JSON_HEADER, NO_STORE_HEADER)
    @POST("api/graphql")
    suspend fun getPosters(@Body request: ShikimoriPostersRequest): ShikimoriPostersResponse
}

data class ShikimoriCalendarResponse(
    @SerializedName("next_episode") val nextEpisode: Int?,
    @SerializedName("next_episode_at") val nextEpisodeAt: String?,
    @SerializedName("anime") val anime: ShikimoriAnimeResponse?
)

data class ShikimoriAnimeResponse(
    @SerializedName("id") val id: Long?,
    @SerializedName("name") val name: String?,
    @SerializedName("russian") val russian: String?,
    @SerializedName("url") val url: String?,
    @SerializedName("status") val status: String?,
    @SerializedName("episodes") val episodes: Int?,
    @SerializedName("image") val image: ShikimoriImageResponse?
)

data class ShikimoriImageResponse(
    @SerializedName("preview") val preview: String?
)

data class ShikimoriPostersRequest(
    @SerializedName("variables") val variables: Variables
) {
    @SerializedName("query")
    val query: String = """
        query CalendarPosters(${'$'}ids: String!, ${'$'}limit: Int!) {
            animes(ids: ${'$'}ids, limit: ${'$'}limit) {
                id
                poster { mainUrl originalUrl }
            }
        }
    """.trimIndent()

    data class Variables(
        @SerializedName("ids") val ids: String,
        @SerializedName("limit") val limit: Int
    )
}

data class ShikimoriPostersResponse(
    @SerializedName("data") val data: Data?
) {
    data class Data(
        @SerializedName("animes") val animes: List<Anime?>?
    )

    data class Anime(
        @SerializedName("id") val id: String?,
        @SerializedName("poster") val poster: Poster?
    )

    data class Poster(
        @SerializedName("mainUrl") val mainUrl: String?,
        @SerializedName("originalUrl") val originalUrl: String?
    )
}
