package com.example.myapplication.repository.history

import com.example.myapplication.data.db.history.History
import kotlinx.coroutines.flow.Flow

interface HistoryRepository {
    suspend fun addToHistory(history: History)

    suspend fun getHistory(): List<History>?

    suspend fun getHistoryRelease(releaseId: Int, source: String): List<History>?

    suspend fun getLastALRelease(): History?

    fun observeLastDCRelease(): Flow<History?>
}
