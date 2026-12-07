package com.example.myapplication.player

import android.annotation.SuppressLint
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.ReleaseSource
import com.example.myapplication.data.db.history.History
import com.example.myapplication.data.ui_data.Release
import com.example.myapplication.repository.favorite.FavoriteRepository
import com.example.myapplication.repository.history.HistoryRepository
import com.example.myapplication.repository.video.ReleaseRepository
import com.example.myapplication.settings.PlaybackSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

class PlayerViewModel @Inject constructor(
    private val repository: ReleaseRepository,
    private val favoriteRepository: FavoriteRepository,
    private val historyRepository: HistoryRepository,
    private val playbackSettings: PlaybackSettings
) : ViewModel() {
    val preferredVideoQuality = playbackSettings.preferredVideoQuality
    val autoPlayNextEpisode = playbackSettings.autoPlayNextEpisode
    val autoSkipOpeningAndEnding = playbackSettings.autoSkipOpeningAndEnding

    internal fun episodeStartPosition(positionMs: Long): Long {
        return if (doubersVm == ReleaseSource.DreamCast.value && playbackSettings.autoSkipDreamCastIntro.value) {
            positionMs.coerceAtLeast(DREAMCAST_INTRO_END_MS)
        } else {
            positionMs
        }
    }

    private val _controlsVisible = MutableStateFlow(true)
    val controlsVisible: StateFlow<Boolean> = _controlsVisible.asStateFlow()

    private val _uiDraggingState: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val draggingState: StateFlow<Boolean> = _uiDraggingState.asStateFlow()

    private val _uiStateShowCurrentTime: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val uiStateShowCurrentTime: StateFlow<Boolean> = _uiStateShowCurrentTime.asStateFlow()

    private val _uiStatePlayerSeek: MutableStateFlow<SeekToState> =
        MutableStateFlow(SeekToState.OnSeekEnd())
    val uiStatePlayerSeek: StateFlow<SeekToState> = _uiStatePlayerSeek.asStateFlow()

    private val _uiStatePosition: MutableStateFlow<Long> = MutableStateFlow(0L)
    val uiStatePosition: StateFlow<Long> = _uiStatePosition.asStateFlow()

    private val _uiStateSupportView: MutableStateFlow<SupportView> =
        MutableStateFlow(SupportView.OnShowEnd())
    val uiStateSpeedX2: StateFlow<SupportView> = _uiStateSupportView.asStateFlow()

    private val _uiStateEpisode: MutableStateFlow<Int> = MutableStateFlow(-1)
    val uiStateEpisode: StateFlow<Int> = _uiStateEpisode.asStateFlow()

    private val _uiStateRelease: MutableStateFlow<Release?> = MutableStateFlow(null)
    val uiStateRelease: StateFlow<Release?> = _uiStateRelease.asStateFlow()

    private val _uiStateFavorite: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val favoriteUiState: StateFlow<Boolean> = _uiStateFavorite.asStateFlow()

    private val _uiStateHistoryPosition: MutableStateFlow<Long?> = MutableStateFlow( null)
    val uiStateHistoryPosition: StateFlow<Long?> = _uiStateHistoryPosition.asStateFlow()

    private var historiesRelease: List<History>? = null

    private var doubersVm = ""

    @SuppressLint("SuspiciousIndentation")
    fun initViewModel(episode: Int, release: Release, doubers: String) {
        doubersVm = doubers
        _uiStateRelease.value = release
        _uiStateEpisode.value = release.episodes.initialEpisodeIndex(episode)
        favoriteRepository.getFavorite(release.id.toInt()).onEach {
            if (it.id == release.id.toInt())
                _uiStateFavorite.value = true
        }.launchIn(viewModelScope)
        viewModelScope.launch {
            historiesRelease = historyRepository.getHistoryRelease(release.id.toInt(), doubers)
            findEpisodeHistory(episode)
        }
    }

    private fun findEpisodeHistory(episodeNum: Int) {
        historiesRelease?.find { episodeNum == it.episodeId.toInt() }.apply {
            this?.let {
                _uiStateHistoryPosition.value = it.timeEnd
            }
        }
        if (_uiStateHistoryPosition.value == null) {
            _uiStateHistoryPosition.value = 0L
        }
    }

    fun toggleControls() {
        _controlsVisible.value = !_controlsVisible.value
    }

    fun hideControls() {
        _controlsVisible.value = false
    }

    fun showControls() {
        _controlsVisible.value = true
    }

    fun fastSpeed() {
        _uiStateSupportView.value = SupportView.OnSpeedX2()
    }

    fun normalSpeed() {
        _uiStateSupportView.value = SupportView.OnShowEnd()
    }

    fun endShowSupportView() {
        _uiStateSupportView.value = SupportView.OnShowEnd()
    }

    fun showForward() {
        _uiStateSupportView.value = SupportView.OnSkepForward()
    }

    fun showBackward() {
        _uiStateSupportView.value = SupportView.OnSkepBackWard()
    }

    fun showCurrentTime() {
        _uiStateShowCurrentTime.value = !_uiStateShowCurrentTime.value
    }

    fun dragging() {
        _uiDraggingState.value = true
    }

    fun draggingEnd() {
        _uiDraggingState.value = false
    }

    fun onChangeEpisode(episodeNum: Int, position: Long) {
        val release = _uiStateRelease.value ?: return
        if (!release.episodes.isValidEpisodeIndex(episodeNum)) return

        findEpisodeHistory(episodeNum)
        updateHistory(position)
        _uiStateEpisode.value = episodeNum
    }

    fun onSeekBackward() {
        _uiStatePlayerSeek.value = SeekToState.OnPrevious()
    }

    fun onSeekForward() {
        _uiStatePlayerSeek.value = SeekToState.OnNext()
    }

    fun updateHistory(position: Long) {
        val episodeNum = uiStateEpisode.value
        val release = uiStateRelease.value
        if (release == null || !release.episodes.isValidEpisodeIndex(episodeNum)) return
        viewModelScope.launch {
            historyRepository.addToHistory(
                History(
                    release?.id?.toInt() ?: 0,
                    doubersVm,
                    release?.name ?: "",
                    episodeNum.toString(),
                    episodeNum,
                    position,
                    System.currentTimeMillis(),
                    release?.poster.toString(),
                    release?.url
                    )
                )
            historiesRelease = release?.id?.toInt()?.let {
                historyRepository.getHistoryRelease(it, doubersVm)
            }
        }
    }

    fun changePosition(position: Long) {
        _uiStatePosition.value = position
    }

    internal fun skipSegmentAt(positionMs: Long): SkipSegment? {
        val episodeIndex = uiStateEpisode.value
        val episode = uiStateRelease.value?.episodes?.getOrNull(episodeIndex) ?: return null
        val openingEnd = episode.opening.endPositionIfInside(positionMs)
        val endingEnd = episode.ending.endPositionIfInside(positionMs)
        return when {
            openingEnd != null && (endingEnd == null || openingEnd >= endingEnd) ->
                SkipSegment(episodeIndex, openingEnd, isOpening = true)
            endingEnd != null -> SkipSegment(episodeIndex, endingEnd, isOpening = false)
            else -> null
        }
    }

    fun seekEnd() {
        _uiStatePlayerSeek.value = SeekToState.OnSeekEnd()
    }

    fun onFavoriteClick() {
        viewModelScope.launch {
            val id = _uiStateRelease.value?.id?.toInt()
            val name = _uiStateRelease.value?.name
            val imageUrl = _uiStateRelease.value?.poster
            if (id != null && name != null && imageUrl != null)
                if (!_uiStateFavorite.value) {
                    favoriteRepository.addFavorite(id, name, imageUrl, doubersVm, _uiStateRelease.value?.url)
                    _uiStateFavorite.value = true
                } else {
                    favoriteRepository.removeFavorite(id)
                    _uiStateFavorite.value = false
                }
        }
    }

    internal fun getCurrentEpisodeParam(): CurrentEpisodeParam {
        val episode = uiStateRelease.value
            ?.episodes
            ?.getOrNull(_uiStateEpisode.value)
        val sources = EpisodeVideoSources(
            episode?.hls480.orEmpty(), episode?.hls720.orEmpty(), episode?.hls1080.orEmpty()
        )
        var time = historiesRelease?.find { history -> history.episodeNumber == _uiStateEpisode.value }?.timeEnd
        if (time == null) time = 0L
        return CurrentEpisodeParam(sources, time)
    }
}

private const val DREAMCAST_INTRO_END_MS = 5_000L

internal data class SkipSegment(
    val episodeIndex: Int,
    val endMs: Long,
    val isOpening: Boolean
)

internal data class CurrentEpisodeParam(
    val sources: EpisodeVideoSources,
    val timeStart: Long
)

sealed class SupportView {
    class OnSpeedX2() : SupportView()
    class OnSkepForward() : SupportView()
    class OnSkepBackWard() : SupportView()
    class OnShowEnd() : SupportView()
}

sealed class SeekToState {
    class OnNext() : SeekToState()
    class OnPrevious() : SeekToState()
    class OnSeekEnd() : SeekToState()
}
