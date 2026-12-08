package com.example.setlistcompanion.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.setlistcompanion.data.setlist.SetlistDao
import com.example.setlistcompanion.data.setlist.SetlistEntity
import com.example.setlistcompanion.data.setlist.SetlistSongCrossRef
import com.example.setlistcompanion.data.song.SongDao
import com.example.setlistcompanion.data.song.SongEntity

// The Room database: lists every table and gives access to the DAOs.
// If you change an entity, increase "version" and add a Migration below so existing data is kept.
// (Without a matching migration, fallbackToDestructiveMigration in AppContainer wipes the data.)
@Database(
    entities = [SongEntity::class, SetlistEntity::class, SetlistSongCrossRef::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
    abstract fun setlistDao(): SetlistDao

    companion object {
        // Version 1 -> 2: setlists get the venue's map position (two optional numbers).
        // ALTER TABLE only adds columns, so every song and setlist already saved stays.
        // New columns later: version 3 with its own Migration(2, 3).
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE setlists ADD COLUMN venueLatitude REAL")
                db.execSQL("ALTER TABLE setlists ADD COLUMN venueLongitude REAL")
            }
        }
    }
}
