package com.example.myapplication.player

import androidx.media3.common.C
import androidx.media3.common.Player

private const val QUICK_SEEK_FORWARD_MS = 90_000L

internal fun Player.seekForward90Seconds(): Boolean {
    if (!isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM) || !isCurrentMediaItemSeekable) {
        return false
    }

    val target = currentPosition + QUICK_SEEK_FORWARD_MS
    val mediaDuration = duration
    seekTo(if (mediaDuration == C.TIME_UNSET) target else minOf(target, mediaDuration))
    return true
}
