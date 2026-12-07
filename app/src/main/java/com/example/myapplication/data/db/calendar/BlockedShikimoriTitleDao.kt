package com.example.myapplication.data.db.calendar

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface BlockedShikimoriTitleDao {
    @Query("SELECT shikimoriId FROM blocked_shikimori_titles")
    suspend fun getIds(): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(title: BlockedShikimoriTitle)
}
