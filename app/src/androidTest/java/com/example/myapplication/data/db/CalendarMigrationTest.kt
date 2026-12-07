package com.example.myapplication.data.db

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.myapplication.data.db.calendar.BlockedShikimoriTitle
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CalendarMigrationTest {
    @Test
    fun migrationKeepsExistingFavoritesAndPersistsBlockedTitles() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "calendar-migration-test.db"
        context.deleteDatabase(name)
        try {
            context.openOrCreateDatabase(name, 0, null).use(::createVersion6)
            val builder = Room.databaseBuilder(context, AppDataBase::class.java, name)
                .addMigrations(migration6To7)

            val db = builder.build()
            try {
                db.openHelper.readableDatabase.query("SELECT name FROM favorite WHERE id = 1")
                    .use { cursor ->
                        check(cursor.moveToFirst())
                        assertEquals("Existing favorite", cursor.getString(0))
                    }
                val dao = db.blockedShikimoriTitleDao()
                assertEquals(emptyList<Long>(), dao.getIds())
                dao.insert(BlockedShikimoriTitle(62484))
                dao.insert(BlockedShikimoriTitle(62484))
            } finally {
                db.close()
            }

            val reopened = builder.build()
            try {
                assertEquals(listOf(62484L), reopened.blockedShikimoriTitleDao().getIds())
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    private fun createVersion6(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE video (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, url INTEGER NOT NULL)")
        db.execSQL("""
            CREATE TABLE favorite (
                id INTEGER NOT NULL, name TEXT NOT NULL, imageUrl TEXT NOT NULL,
                doubers TEXT NOT NULL, url TEXT, PRIMARY KEY (id, doubers)
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE watchList (
                id TEXT NOT NULL, name TEXT NOT NULL, imageUrl TEXT NOT NULL,
                doubers TEXT NOT NULL, url TEXT, PRIMARY KEY (id, doubers)
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE history (
                releaseId INTEGER NOT NULL, doubers TEXT NOT NULL, releaseName TEXT NOT NULL,
                episodeId TEXT NOT NULL, episodeNumber INTEGER NOT NULL, timeEnd INTEGER NOT NULL,
                dateUpdate INTEGER NOT NULL, imageUrl TEXT NOT NULL, url TEXT,
                PRIMARY KEY (releaseId, doubers, episodeId)
            )
        """.trimIndent())
        db.execSQL("INSERT INTO favorite (id, name, imageUrl, doubers) VALUES (1, 'Existing favorite', '', 'aniliberty')")
        db.version = 6
    }
}
