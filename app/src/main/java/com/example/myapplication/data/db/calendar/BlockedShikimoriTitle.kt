package com.example.myapplication.data.db.calendar

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "blocked_shikimori_titles")
data class BlockedShikimoriTitle(@PrimaryKey val shikimoriId: Long)
