package com.example.myapplication.data.ui_data

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
class SkipTime(
    val stop: Int,
    val end: Int,
) : Parcelable {
    val isValid: Boolean
        get() = stop >= 0 && end > stop

    fun endPositionIfInside(positionMs: Long): Long? {
        val startMs = stop * 1_000L
        val endMs = end * 1_000L
        return endMs.takeIf { isValid && positionMs >= startMs && positionMs < endMs }
    }
}
