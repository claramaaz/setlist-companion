package com.example.setlistcompanion

import android.content.Context
import androidx.room.Room
import com.example.setlistcompanion.data.local.AppDatabase
import com.example.setlistcompanion.data.remote.ItunesRepository
import com.example.setlistcompanion.data.remote.RetrofitClient
import com.example.setlistcompanion.data.setlist.SetlistRepository
import com.example.setlistcompanion.data.song.SongRepository
import com.example.setlistcompanion.reminder.ReminderScheduler

// Manual dependency injection: builds the database once.
class AppContainer(context: Context) {

    val database: AppDatabase = Room.databaseBuilder(
        context.applicationContext,
        AppDatabase::class.java,
        "setlist_companion.db"
    )
        .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4) // keeps existing data when the version goes up
        .fallbackToDestructiveMigration(dropAllTables = true) // dev only: wipes data when version changes
        .build()

    // Feature 1: Repertoire
    val songRepository = SongRepository(database.songDao())

    // Online search (iTunes), used by the song form
    val itunesRepository = ItunesRepository(RetrofitClient.itunesApi)

    // Feature 2: Setlists
    val setlistRepository = SetlistRepository(database.setlistDao())

    // Concert reminders (WorkManager + notifications)
    val reminderScheduler = ReminderScheduler(context.applicationContext)
}
