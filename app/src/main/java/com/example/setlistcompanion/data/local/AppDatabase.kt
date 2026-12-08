package com.example.setlistcompanion.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.setlistcompanion.data.setlist.SetlistDao
import com.example.setlistcompanion.data.setlist.SetlistEntity
import com.example.setlistcompanion.data.setlist.SetlistSongCrossRef
import com.example.setlistcompanion.data.song.SongDao
import com.example.setlistcompanion.data.song.SongEntity

// The Room database: lists every table and gives access to the DAOs.
// Increase "version" when an entity changes.
@Database(
    entities = [SongEntity::class, SetlistEntity::class, SetlistSongCrossRef::class],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
    abstract fun setlistDao(): SetlistDao
}
