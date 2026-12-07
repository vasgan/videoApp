package com.example.myapplication.search_screen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.ReleaseSource
import com.example.myapplication.data.network.Loading
import com.example.myapplication.data.network.NetworkResponseWrapper
import com.example.myapplication.data.network.responses.ReleasesElementResponse
import com.example.myapplication.data.parse.dreamcast.DreamCastReleaseElement
import com.example.myapplication.repository.dreamcast.DreamCastRepository
import com.example.myapplication.repository.video.ReleaseRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

class SearchScreenViewModel @Inject constructor(
    private val repository: ReleaseRepository,
    private val dreamCastRepository: DreamCastRepository
) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query = _query.asStateFlow()

    private val _aniliberty = MutableStateFlow<ReleaseSearchState<ReleasesElementResponse>>(ReleaseSearchState())
    val aniliberty = _aniliberty.asStateFlow()
    private val _dreamCast = MutableStateFlow<ReleaseSearchState<DreamCastReleaseElement>>(ReleaseSearchState())
    val dreamCast = _dreamCast.asStateFlow()

    private var source: ReleaseSource = ReleaseSource.Aniliberty
    private var genreId: Int? = null
    private var anilibertySearchJob: Job? = null
    private var dreamCastSearchJob: Job? = null

    fun selectSource(source: ReleaseSource, genreId: Int?) {
        this.source = source
        if (this.genreId != genreId) {
            this.genreId = genreId
            anilibertySearchJob?.cancel()
            _aniliberty.value = ReleaseSearchState()
        }
        searchSelectedSource()
    }

    fun updateQuery(query: String) {
        _query.value = query
        searchSelectedSource()
    }

    private fun searchSelectedSource() {
        when (source) {
            ReleaseSource.Aniliberty -> searchAniliberty(_query.value)
            ReleaseSource.DreamCast -> searchDreamCast(_query.value)
        }
    }

    private fun searchAniliberty(query: String) {
        if (_aniliberty.value.query == query) return
        anilibertySearchJob?.cancel()
        val filters = listOfNotNull(genreId)
        val search = query.trim()
        val shouldSearch = canSearchAniliberty(search, genreId)
        _aniliberty.value = ReleaseSearchState(query, if (shouldSearch) Loading() else null)
        if (!shouldSearch) return

        anilibertySearchJob = viewModelScope.launch {
            if (search.isNotEmpty()) delay(SEARCH_DELAY_MILLIS)
            repository.getSearchWithTextFilter(filters, search).collect { response ->
                _aniliberty.value = ReleaseSearchState(query, response)
            }
        }
    }

    private fun searchDreamCast(query: String) {
        if (_dreamCast.value.query == query) return
        dreamCastSearchJob?.cancel()
        val search = query.trim()
        _dreamCast.value = ReleaseSearchState(query, if (search.isNotEmpty()) Loading() else null)
        if (search.isEmpty()) return

        dreamCastSearchJob = viewModelScope.launch {
            delay(SEARCH_DELAY_MILLIS)
            dreamCastRepository.searchOnDreamCast(search).collect { response ->
                _dreamCast.value = ReleaseSearchState(query, response)
            }
        }
    }

    private companion object {
        const val SEARCH_DELAY_MILLIS = 300L
    }
}

data class ReleaseSearchState<T>(
    val query: String? = null,
    val response: NetworkResponseWrapper<List<T>?>? = null
)

internal const val ANILIBERTY_MIN_QUERY_LENGTH = 4

internal fun canSearchAniliberty(trimmedQuery: String, genreId: Int?): Boolean =
    trimmedQuery.length >= ANILIBERTY_MIN_QUERY_LENGTH || (trimmedQuery.isEmpty() && genreId != null)
