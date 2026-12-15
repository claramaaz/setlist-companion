package com.example.setlistcompanion

import android.app.Application
import com.example.setlistcompanion.reminder.ConcertReminderWorker

// Custom Application class: created once when the app starts, before any screen.
class SetlistApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // The notification channel must exist before the first concert reminder is shown.
        ConcertReminderWorker.createChannel(this)
    }
}
