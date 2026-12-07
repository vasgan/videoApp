package com.example.myapplication.repository.history

import com.example.myapplication.data.db.history.History
import com.example.myapplication.data.ReleaseSource
import com.example.myapplication.data.db.history.HistoryDao
import kotlinx.coroutines.flow.first

class HistoryRepositoryImpl (val historyDb: HistoryDao) : HistoryRepository {


    override suspend fun addToHistory(history: History) {
        historyDb.upsert(history)
    }

    override suspend fun getHistory(): List<History>? {
        return historyDb.getLatestEpisodesByRelease()
    }

    override suspend fun getHistoryRelease(releaseId: Int, source: String): List<History>? {
        return historyDb.getHistory(releaseId, source)
    }

    override suspend fun getLastALRelease(): History? {
        return historyDb.observeLastHistoryForSource(ReleaseSource.Aniliberty.value).first()
    }

    override fun observeLastDCRelease() =
        historyDb.observeLastHistoryForSource(ReleaseSource.DreamCast.value)
}
