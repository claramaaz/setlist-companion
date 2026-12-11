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
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
    abstract fun setlistDao(): SetlistDao

    companion object {
        // Version 1 -> 2: setlists get the venue's map position (two optional numbers).
        // ALTER TABLE only adds columns, so every song and setlist already saved stays.
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE setlists ADD COLUMN venueLatitude REAL")
                db.execSQL("ALTER TABLE setlists ADD COLUMN venueLongitude REAL")
            }
        }

        // Version 2 -> 3: songs get the url of their 30-second preview.
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE songs ADD COLUMN previewUrl TEXT NOT NULL DEFAULT ''")
            }
        }

        // Version 3 -> 4: songs get the address of their sheet music file.
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE songs ADD COLUMN sheetUri TEXT NOT NULL DEFAULT ''")
            }
        }
    }
}
