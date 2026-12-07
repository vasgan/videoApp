package com.example.myapplication.data.db.history

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history")
    fun observeAll(): Flow<List<History>>

    @Upsert
    suspend fun upsert(history: History)

    @Query("DELETE FROM history WHERE releaseId = :id")
    suspend fun deleteById(id: Int): Int

    @Query("SELECT * FROM history WHERE releaseId = :id AND doubers = :source ORDER BY dateUpdate DESC")
    suspend fun getHistory(id: Int, source: String): List<History>?

    @Query(
        """
        SELECT entry.* FROM history AS entry
        WHERE entry.episodeId = (
            SELECT candidate.episodeId FROM history AS candidate
            WHERE candidate.releaseId = entry.releaseId AND candidate.doubers = entry.doubers
            ORDER BY candidate.dateUpdate DESC, candidate.episodeId DESC
            LIMIT 1
        )
        ORDER BY entry.dateUpdate DESC, entry.releaseId, entry.doubers
        """
    )
    suspend fun getLatestEpisodesByRelease(): List<History>

    @Query("SELECT * FROM history WHERE doubers = :source ORDER BY dateUpdate DESC LIMIT 1")
    fun observeLastHistoryForSource(source: String): Flow<History?>
}

