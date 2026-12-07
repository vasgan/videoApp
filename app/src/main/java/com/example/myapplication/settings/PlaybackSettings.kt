package com.example.myapplication.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlaybackSettings @Inject constructor(context: Context) {
    private val preferences = context.getSharedPreferences("playback_settings", Context.MODE_PRIVATE)
    private val _preferredVideoQuality = MutableStateFlow(
        preferences.getString(PREFERRED_VIDEO_QUALITY, null).let { savedQuality ->
            PreferredVideoQuality.entries.firstOrNull { it.name == savedQuality }
        } ?: PreferredVideoQuality.DEFAULT
    )
    val preferredVideoQuality = _preferredVideoQuality.asStateFlow()

    private val _autoPlayNextEpisode = MutableStateFlow(
        preferences.getBoolean(AUTO_PLAY_NEXT_EPISODE, true)
    )
    val autoPlayNextEpisode = _autoPlayNextEpisode.asStateFlow()

    private val _autoSkipOpeningAndEnding = MutableStateFlow(
        preferences.getBoolean(AUTO_SKIP_OPENING_AND_ENDING, false)
    )
    val autoSkipOpeningAndEnding = _autoSkipOpeningAndEnding.asStateFlow()

    private val _autoSkipDreamCastIntro = MutableStateFlow(
        preferences.getBoolean(AUTO_SKIP_DREAMCAST_INTRO, true)
    )
    val autoSkipDreamCastIntro = _autoSkipDreamCastIntro.asStateFlow()

    fun setPreferredVideoQuality(quality: PreferredVideoQuality) {
        preferences.edit().putString(PREFERRED_VIDEO_QUALITY, quality.name).apply()
        _preferredVideoQuality.value = quality
    }

    fun setAutoPlayNextEpisode(enabled: Boolean) {
        preferences.edit().putBoolean(AUTO_PLAY_NEXT_EPISODE, enabled).apply()
        _autoPlayNextEpisode.value = enabled
    }

    fun setAutoSkipOpeningAndEnding(enabled: Boolean) {
        preferences.edit().putBoolean(AUTO_SKIP_OPENING_AND_ENDING, enabled).apply()
        _autoSkipOpeningAndEnding.value = enabled
    }

    fun setAutoSkipDreamCastIntro(enabled: Boolean) {
        preferences.edit().putBoolean(AUTO_SKIP_DREAMCAST_INTRO, enabled).apply()
        _autoSkipDreamCastIntro.value = enabled
    }

    private companion object {
        const val PREFERRED_VIDEO_QUALITY = "preferred_video_quality"
        const val AUTO_PLAY_NEXT_EPISODE = "auto_play_next_episode"
        const val AUTO_SKIP_OPENING_AND_ENDING = "auto_skip_opening_and_ending"
        const val AUTO_SKIP_DREAMCAST_INTRO = "auto_skip_dreamcast_intro"
    }
}
