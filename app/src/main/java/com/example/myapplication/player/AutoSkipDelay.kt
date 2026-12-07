package com.example.myapplication.player

import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

internal class AutoSkipDelay(private val timeSource: TimeSource = TimeSource.Monotonic) {
    private var pending: PendingSkip? = null

    fun targetWhenReady(episodeIndex: Int, targetMs: Long?): Long? {
        if (targetMs == null) {
            pending = null
            return null
        }

        val current = pending
        if (current?.episodeIndex != episodeIndex || current.targetMs != targetMs) {
            pending = PendingSkip(episodeIndex, targetMs, timeSource.markNow())
            return null
        }

        if (current.startedAt.elapsedNow() < 5.seconds) return null

        pending = null
        return targetMs
    }

    private data class PendingSkip(
        val episodeIndex: Int,
        val targetMs: Long,
        val startedAt: TimeMark
    )
}
