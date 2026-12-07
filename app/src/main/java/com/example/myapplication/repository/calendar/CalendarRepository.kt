package com.example.myapplication.repository.calendar

import com.example.myapplication.data.network.NetworkResponseWrapper
import com.example.myapplication.data.ui_data.CalendarEntry
import kotlinx.coroutines.flow.Flow

interface CalendarRepository {
    fun getCalendar(): Flow<NetworkResponseWrapper<List<CalendarEntry>>>
    suspend fun getBlockedTitleIds(): List<Long>
    suspend fun blockTitle(shikimoriId: Long)
}
