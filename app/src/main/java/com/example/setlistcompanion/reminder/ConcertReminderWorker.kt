package com.example.setlistcompanion.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.setlistcompanion.MainActivity
import com.example.setlistcompanion.R

// The background job. WorkManager starts it at the chosen time, even if the app is closed
// (WorkManager saves the job in its own database, so it also survives a phone restart).
// Its only task: show one notification for the concert.
class ConcertReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val setlistId = inputData.getLong(KEY_SETLIST_ID, -1)
        val name = inputData.getString(KEY_SETLIST_NAME) ?: return Result.failure()
        val venue = inputData.getString(KEY_VENUE).orEmpty()

        // The user may have said "no" to notifications. Then there is nothing we are allowed to show.
        if (!canPostNotifications(applicationContext)) return Result.success()

        // Tapping the notification opens the app.
        val openApp = PendingIntent.getActivity(
            applicationContext,
            0,
            Intent(applicationContext, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE // required since Android 12
        )

        val text = if (venue.isBlank()) "Your setlist is ready. Break a leg!" else "At $venue. Break a leg!"
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Concert reminder: $name")
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH) // for Android 7 and older; newer ones use the channel
            .setContentIntent(openApp)
            .setAutoCancel(true) // disappears once tapped
            .build()

        showNotification(setlistId.toInt(), notification)
        return Result.success()
    }

    // We already checked the permission in doWork(), lint just cannot see it across functions.
    @SuppressLint("MissingPermission")
    private fun showNotification(id: Int, notification: Notification) {
        // One id per setlist: two setlists = two separate notifications.
        NotificationManagerCompat.from(applicationContext).notify(id, notification)
    }

    companion object {
        const val KEY_SETLIST_ID = "setlistId"
        const val KEY_SETLIST_NAME = "setlistName"
        const val KEY_VENUE = "venue"

        const val CHANNEL_ID = "concert_reminders"

        // Since Android 8 every notification must belong to a channel.
        // The user sees this name in the app's notification settings and can turn it off there.
        // Creating it again is harmless, so we simply do it every time the app starts.
        fun createChannel(context: Context) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Concert reminders",
                NotificationManager.IMPORTANCE_HIGH // high = sound + pops up on screen
            ).apply { description = "A reminder before each concert" }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        // Android 13+ (API 33) needs the POST_NOTIFICATIONS runtime permission.
        // Before that, apps could always post notifications.
        fun canPostNotifications(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
    }
}
