package com.example.setlistcompanion.reminder

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.setlistcompanion.data.setlist.SetlistEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

// The one place that talks to WorkManager about reminders (like a repository, but for background jobs).
// No database column is needed: WorkManager itself remembers which reminders are waiting.
class ReminderScheduler(context: Context) {

    private val workManager = WorkManager.getInstance(context)

    // Each setlist has at most ONE reminder, found by this unique name.
    private fun workName(setlistId: Long) = "concert-reminder-$setlistId"

    fun schedule(setlist: SetlistEntity, triggerAtMillis: Long) {
        val delay = (triggerAtMillis - System.currentTimeMillis()).coerceAtLeast(0)

        val request = OneTimeWorkRequestBuilder<ConcertReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS) // "run this in X ms"
            .setInputData(
                // The worker gets what it needs to write the notification text.
                workDataOf(
                    ConcertReminderWorker.KEY_SETLIST_ID to setlist.id,
                    ConcertReminderWorker.KEY_SETLIST_NAME to setlist.name,
                    ConcertReminderWorker.KEY_VENUE to setlist.venue
                )
            )
            .build()

        // REPLACE: picking a new time for the same setlist replaces the old reminder.
        workManager.enqueueUniqueWork(workName(setlist.id), ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(setlistId: Long) {
        workManager.cancelUniqueWork(workName(setlistId))
    }

    // When this setlist's reminder will fire, or null if there is none waiting.
    // It is a Flow, so the screen updates by itself when a reminder is set, cancelled or done.
    fun observeReminderTime(setlistId: Long): Flow<Long?> =
        workManager.getWorkInfosForUniqueWorkFlow(workName(setlistId)).map { infos ->
            infos.firstOrNull { it.state == WorkInfo.State.ENQUEUED }?.nextScheduleTimeMillis
        }
}
