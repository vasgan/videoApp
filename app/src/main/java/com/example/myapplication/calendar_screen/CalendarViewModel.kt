package com.example.myapplication.calendar_screen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.network.Error
import com.example.myapplication.data.network.Loading
import com.example.myapplication.data.network.NetworkError
import com.example.myapplication.data.network.Success
import com.example.myapplication.data.ui_data.CalendarEntry
import com.example.myapplication.repository.calendar.CalendarRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CalendarUiState(
    val entries: List<CalendarEntry> = emptyList(),
    val isLoading: Boolean = false,
    val error: NetworkError? = null,
    val isBlocklistUnavailable: Boolean = false
)

class CalendarViewModel @Inject constructor(
    private val repository: CalendarRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState = _uiState.asStateFlow()
    private val _blockFailures = Channel<Unit>(Channel.CONFLATED)
    val blockFailures = _blockFailures.receiveAsFlow()
    private val blockedIds = mutableSetOf<Long>()
    private var refreshJob: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        if (_uiState.value.isLoading) return
        refreshJob?.cancel()
        _uiState.update { it.copy(isLoading = true, error = null, isBlocklistUnavailable = false) }
        refreshJob = viewModelScope.launch {
            try {
                blockedIds.addAll(repository.getBlockedTitleIds())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, isBlocklistUnavailable = true) }
                return@launch
            }
            _uiState.update { state ->
                state.copy(entries = state.entries.filterNot { it.animeId in blockedIds })
            }
            repository.getCalendar().collect { result ->
                _uiState.update { state ->
                    when (result) {
                        is Loading -> state.copy(isLoading = true)
                        is Success -> {
                            val previousPosters = state.entries.associate { it.animeId to it.posterUrl }
                            CalendarUiState(entries = result.data.filterNot { it.animeId in blockedIds }.map { entry ->
                                val previousPoster = previousPosters[entry.animeId]
                                if (entry.posterUrl == null && previousPoster != null) {
                                    entry.copy(posterUrl = previousPoster)
                                } else {
                                    entry
                                }
                            })
                        }
                        is Error -> CalendarUiState(
                            entries = result.cached?.filterNot { it.animeId in blockedIds } ?: state.entries,
                            error = result.networkError
                        )
                    }
                }
            }
        }
    }

    fun blockTitle(shikimoriId: Long) {
        viewModelScope.launch {
            try {
                repository.blockTitle(shikimoriId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _blockFailures.trySend(Unit)
                return@launch
            }
            blockedIds.add(shikimoriId)
            _uiState.update { state ->
                state.copy(entries = state.entries.filterNot { it.animeId == shikimoriId })
            }
        }
    }
}
