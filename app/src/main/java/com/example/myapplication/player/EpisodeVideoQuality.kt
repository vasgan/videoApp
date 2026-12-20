package com.example.myapplication.player

import androidx.annotation.OptIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import com.example.myapplication.settings.PreferredVideoQuality
import java.util.UUID

@OptIn(UnstableApi::class)
internal class EpisodeVideoQuality(private val player: Player) {
    private var sources = EpisodeVideoSources("", "", "")
    private var preference = PreferredVideoQuality.DEFAULT
    private var episodeIndex: Int? = null
    private var manualHeight: Int? = null
    private var mediaId: String? = null

    var availableHeights by mutableStateOf(emptyList<Int>())
        private set
    var selectedHeight by mutableStateOf<Int?>(null)
        private set

    fun startEpisode(
        index: Int,
        sources: EpisodeVideoSources,
        preference: PreferredVideoQuality,
        startPositionMs: Long
    ) {
        if (episodeIndex != index) manualHeight = null
        episodeIndex = index
        this.sources = sources
        this.preference = preference
        val separateStreams = sources.separateStreams
        availableHeights = separateStreams.keys.sortedDescending()
        selectedHeight = manualHeight?.takeIf { it in separateStreams }
            ?: preference.selectHeight(availableHeights)
        loadStream(separateStreams[selectedHeight] ?: sources.defaultUrl, startPositionMs)
        player.play()
    }

    fun selectHeight(height: Int) {
        if (height !in availableHeights) return

        val retryPlayback = player.playerError != null && player.isCommandAvailable(Player.COMMAND_PREPARE)
        if (!retryPlayback && manualHeight == height && selectedHeight == height) return

        manualHeight = height
        val url = sources.separateStreams[height]
        if (url != null && selectedHeight != height) {
            selectedHeight = height
            loadStream(url, player.currentPosition)
            return
        }

        if (url == null) updateTracks()
        // A track override does not restart playback after Media3 enters the idle state.
        if (retryPlayback) player.prepare()
    }

    fun updateTracks() {
        if (sources.separateStreams.isNotEmpty() || mediaId == null ||
            player.currentMediaItem?.mediaId != mediaId
        ) return

        val overrides = mutableMapOf<Int, TrackSelectionOverride>()
        for (group in player.currentTracks.groups) {
            if (group.type != C.TRACK_TYPE_VIDEO) continue

            for (index in 0 until group.length) {
                val height = group.getTrackFormat(index).height
                if (height > 0 && group.isTrackSupported(index) && height !in overrides) {
                    overrides[height] = TrackSelectionOverride(group.mediaTrackGroup, index)
                }
            }
        }

        availableHeights = overrides.keys.sortedDescending()
        selectedHeight = manualHeight?.takeIf { it in overrides }
            ?: preference.selectHeight(availableHeights)
        setVideoOverride(overrides[selectedHeight])
    }

    private fun loadStream(url: String, positionMs: Long) {
        val id = UUID.randomUUID().toString()
        mediaId = id
        setVideoOverride(null)
        player.setMediaItem(MediaItem.Builder().setMediaId(id).setUri(url).build(), positionMs)
        player.prepare()
    }

    private fun setVideoOverride(override: TrackSelectionOverride?) {
        if (!player.isCommandAvailable(Player.COMMAND_SET_TRACK_SELECTION_PARAMETERS)) return

        val current = player.trackSelectionParameters
        val builder = current.buildUpon().clearOverridesOfType(C.TRACK_TYPE_VIDEO)
        if (override != null) builder.setOverrideForType(override)
        val updated = builder.build()
        if (updated != current) player.trackSelectionParameters = updated
    }
}
