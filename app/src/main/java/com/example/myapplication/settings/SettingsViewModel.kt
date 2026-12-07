package com.example.myapplication.settings

import androidx.lifecycle.ViewModel
import javax.inject.Inject

class SettingsViewModel @Inject constructor(
    private val playbackSettings: PlaybackSettings
) : ViewModel() {
    val preferredVideoQuality = playbackSettings.preferredVideoQuality
    val autoPlayNextEpisode = playbackSettings.autoPlayNextEpisode
    val autoSkipOpeningAndEnding = playbackSettings.autoSkipOpeningAndEnding
    val autoSkipDreamCastIntro = playbackSettings.autoSkipDreamCastIntro

    fun setPreferredVideoQuality(quality: PreferredVideoQuality) {
        playbackSettings.setPreferredVideoQuality(quality)
    }

    fun setAutoPlayNextEpisode(enabled: Boolean) {
        playbackSettings.setAutoPlayNextEpisode(enabled)
    }

    fun setAutoSkipOpeningAndEnding(enabled: Boolean) {
        playbackSettings.setAutoSkipOpeningAndEnding(enabled)
    }

    fun setAutoSkipDreamCastIntro(enabled: Boolean) {
        playbackSettings.setAutoSkipDreamCastIntro(enabled)
    }
}
