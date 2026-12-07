package com.example.myapplication.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.myapplication.data.db.calendar.BlockedShikimoriTitle
import com.example.myapplication.data.db.calendar.BlockedShikimoriTitleDao
import com.example.myapplication.data.db.favorite.Favorite
import com.example.myapplication.data.db.favorite.FavoriteDao
import com.example.myapplication.data.db.history.History
import com.example.myapplication.data.db.history.HistoryDao
import com.example.myapplication.data.db.video.Video
import com.example.myapplication.data.db.video.VideoDao
import com.example.myapplication.data.db.watch_list.WatchListDao
import com.example.myapplication.data.db.watch_list.WatchListItem

@Database(
    entities = [Video::class, Favorite::class, WatchListItem::class, History::class, BlockedShikimoriTitle::class],
    version = 7,
    exportSchema = false
)
abstract class AppDataBase: RoomDatabase() {
    abstract fun videoDao(): VideoDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun watchListDao(): WatchListDao
    abstract fun historyDao(): HistoryDao
    abstract fun blockedShikimoriTitleDao(): BlockedShikimoriTitleDao
}
