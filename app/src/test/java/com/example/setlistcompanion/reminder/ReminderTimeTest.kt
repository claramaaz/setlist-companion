package com.example.setlistcompanion.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

// Checks that the reminder lands on the right day and hour.
class ReminderTimeTest {

    private val beirut = ZoneId.of("Asia/Beirut")

    // The date picker saves the picked day as midnight UTC.
    private val concertOn20Dec = LocalDate.of(2026, 12, 20).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    private val now = LocalDate.of(2026, 12, 15).atStartOfDay(beirut).toInstant().toEpochMilli()

    private fun localTime(millis: Long) =
        LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(millis), beirut)

    @Test
    fun dayBefore_is6pmOnThePreviousDay() {
        val time = reminderTimeMillis(concertOn20Dec, ReminderOption.DAY_BEFORE, now, beirut)!!
        assertEquals(LocalDateTime.of(2026, 12, 19, 18, 0), localTime(time))
    }

    @Test
    fun morningOf_is9amOnTheConcertDay() {
        val time = reminderTimeMillis(concertOn20Dec, ReminderOption.MORNING_OF, now, beirut)!!
        assertEquals(LocalDateTime.of(2026, 12, 20, 9, 0), localTime(time))
    }

    @Test
    fun testOption_is10SecondsFromNow_evenWithoutDate() {
        assertEquals(now + 10_000, reminderTimeMillis(null, ReminderOption.IN_10_SECONDS, now, beirut))
    }

    @Test
    fun dateMovedLater_keepsTheSameChoiceOnTheNewDay() {
        val newDate = LocalDate.of(2026, 12, 27).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val time = movedReminderTimeMillis(newDate, ReminderOption.DAY_BEFORE, now, beirut)!!
        assertEquals(LocalDateTime.of(2026, 12, 26, 18, 0), localTime(time))
    }

    @Test
    fun dateMovedTooClose_meansNoReminder() {
        // Concert today: "the day before at 6 PM" has already passed.
        val today = LocalDate.of(2026, 12, 15).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        assertNull(movedReminderTimeMillis(today, ReminderOption.DAY_BEFORE, now, beirut))
    }

    @Test
    fun dateRemoved_meansNoReminder() {
        assertNull(movedReminderTimeMillis(null, ReminderOption.MORNING_OF, now, beirut))
    }

    @Test
    fun noDate_meansNoReminder() {
        assertNull(reminderTimeMillis(null, ReminderOption.DAY_BEFORE, now, beirut))
    }
}
