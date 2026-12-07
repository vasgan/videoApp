package com.example.myapplication.repository.calendar

import com.example.myapplication.data.db.calendar.BlockedShikimoriTitle
import com.example.myapplication.data.db.calendar.BlockedShikimoriTitleDao
import com.example.myapplication.data.network.Error
import com.example.myapplication.data.network.NetworkError
import com.example.myapplication.data.network.NetworkResponseWrapper
import com.example.myapplication.data.network.Success
import com.example.myapplication.data.network.shikimori.SHIKIMORI_BASE_URL
import com.example.myapplication.data.network.shikimori.ShikimoriApi
import com.example.myapplication.data.network.shikimori.ShikimoriCalendarResponse
import com.example.myapplication.data.network.shikimori.ShikimoriPostersRequest
import com.example.myapplication.data.ui_data.CalendarEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import okhttp3.HttpUrl.Companion.toHttpUrl
import retrofit2.HttpException
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException
import javax.inject.Inject

class ShikimoriCalendarRepository @Inject constructor(
    private val api: ShikimoriApi,
    private val blockedTitles: BlockedShikimoriTitleDao
) : CalendarRepository {
    override suspend fun getBlockedTitleIds(): List<Long> = blockedTitles.getIds()

    override suspend fun blockTitle(shikimoriId: Long) {
        blockedTitles.insert(BlockedShikimoriTitle(shikimoriId))
    }

    override fun getCalendar(): Flow<NetworkResponseWrapper<List<CalendarEntry>>> =
        flow<NetworkResponseWrapper<List<CalendarEntry>>> {
            val response = api.getCalendar()
            val entries = response.mapNotNull { it?.toCalendarEntry() }
                .distinctBy { it.animeId to it.episode }
            check(response.isEmpty() || entries.isNotEmpty()) { "Invalid Shikimori calendar" }
            emit(Success(entries))

            val missingIds = entries.filter { it.posterUrl == null }.map { it.animeId }.distinct()
            val posters = missingIds.chunked(POSTER_BATCH_SIZE).flatMap { loadPosters(it) }.toMap()
            if (posters.isNotEmpty()) {
                emit(Success(entries.map { entry ->
                    if (entry.posterUrl == null) entry.copy(posterUrl = posters[entry.animeId])
                    else entry
                }))
            }
        }.catch { failure ->
            val message = failure.message.orEmpty()
            val error = when (failure) {
                is HttpException -> NetworkError.fromHttpCode(failure.code(), message)
                else -> NetworkError.fromThrowable(failure)
            }
            emit(Error(message, networkError = error))
        }

    private suspend fun loadPosters(ids: List<Long>): List<Pair<Long, String>> {
        val request = ShikimoriPostersRequest(
            ShikimoriPostersRequest.Variables(ids.joinToString(","), ids.size)
        )
        val result = try {
            api.getPosters(request)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return emptyList()
        }
        return result.data?.animes.orEmpty().mapNotNull { anime ->
            val id = anime?.id?.toLongOrNull() ?: return@mapNotNull null
            val poster = anime.poster ?: return@mapNotNull null
            val url = poster.mainUrl.toPosterUrl() ?: poster.originalUrl.toPosterUrl()
            url?.let { id to it }
        }
    }

    private companion object {
        const val POSTER_BATCH_SIZE = 50
    }
}

private val shikimoriUrl = SHIKIMORI_BASE_URL.toHttpUrl()

private fun String?.toPosterUrl(): String? =
    this?.takeIf { it.isNotBlank() }?.let(shikimoriUrl::resolve)
        ?.takeIf { it.isHttps && !it.encodedPath.startsWith("/assets/globals/missing_") }
        ?.toString()

internal fun ShikimoriCalendarResponse.toCalendarEntry(): CalendarEntry? {
    val anime = anime ?: return null
    val id = anime.id?.takeIf { it > 0 } ?: return null
    val title = anime.russian?.trim()?.takeIf { it.isNotEmpty() }
        ?: anime.name?.trim()?.takeIf { it.isNotEmpty() }
        ?: return null
    val time = nextEpisodeAt ?: return null
    val airsAt = try {
        OffsetDateTime.parse(time).toInstant()
    } catch (_: DateTimeParseException) {
        return null
    }
    val detailsUrl = anime.url?.let(shikimoriUrl::resolve)
        ?.takeIf { it.isHttps && it.host == shikimoriUrl.host && it.pathSegments.first() == "animes" }
        ?: shikimoriUrl.newBuilder().addPathSegment("animes").addPathSegment(id.toString()).build()
    val episode = nextEpisode?.takeIf { it > 0 }

    return CalendarEntry(
        animeId = id,
        title = title,
        episode = episode,
        totalEpisodes = anime.episodes?.takeIf { it > 0 && it >= (episode ?: 1) },
        airsAt = airsAt,
        isPremiere = anime.status == "anons",
        posterUrl = anime.image?.preview.toPosterUrl(),
        detailsUrl = detailsUrl.toString()
    )
}
