package com.example.myapplication.player

internal class EpisodeVideoSources(hls480: String, hls720: String, hls1080: String) {
    private val streams = listOf(480 to hls480, 720 to hls720, 1080 to hls1080)
        .filter { (_, url) -> url.isNotBlank() }
        .distinctBy { (_, url) -> url }

    // A single URL can be an adaptive playlist. Its heights come from Media3.
    val separateStreams = streams.takeIf { it.size > 1 }.orEmpty().toMap()
    val defaultUrl = streams.firstOrNull()?.second.orEmpty()
}
