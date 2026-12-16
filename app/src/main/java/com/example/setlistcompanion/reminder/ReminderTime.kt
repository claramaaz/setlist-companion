package com.example.setlistcompanion.reminder

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

// The choices shown in the "Remind me" dialog.
enum class ReminderOption(val label: String) {
    DAY_BEFORE("The day before, at 6 PM"),
    MORNING_OF("On the concert day, at 9 AM"),
    IN_10_SECONDS("In 10 seconds (to test it)")
}

// The concert moved to another date: when should its reminder fire now?
// Keeps the same choice ("the day before" stays "the day before").
// Returns null if there is no date any more, or if the new reminder time has already passed.
fun movedReminderTimeMillis(
    newEventDate: Long?,
    option: ReminderOption,
    nowMillis: Long,
    zone: ZoneId = ZoneId.systemDefault()
): Long? = reminderTimeMillis(newEventDate, option, nowMillis, zone)?.takeIf { it > nowMillis }

// Works out WHEN the notification should appear, in epoch millis.
// Pure function (no Android code), so it can be checked with a normal unit test.
//
// eventDate comes from the Material date picker, which saves midnight UTC of the picked day.
// So we first read the day in UTC, then put the reminder hour on that day in the phone's time zone.
fun reminderTimeMillis(
    eventDate: Long?,
    option: ReminderOption,
    nowMillis: Long,
    zone: ZoneId = ZoneId.systemDefault()
): Long? {
    if (option == ReminderOption.IN_10_SECONDS) return nowMillis + 10_000

    if (eventDate == null) return null // no concert date, nothing to count from
    val concertDay = Instant.ofEpochMilli(eventDate).atZone(ZoneOffset.UTC).toLocalDate()

    val dateTime = when (option) {
        ReminderOption.DAY_BEFORE -> concertDay.minusDays(1).atTime(LocalTime.of(18, 0))
        ReminderOption.MORNING_OF -> concertDay.atTime(LocalTime.of(9, 0))
        ReminderOption.IN_10_SECONDS -> error("handled above")
    }
    return dateTime.atZone(zone).toInstant().toEpochMilli()
}
