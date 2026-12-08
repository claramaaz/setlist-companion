package com.example.setlistcompanion.ui.setlists

import com.example.setlistcompanion.data.song.SongEntity
import com.example.setlistcompanion.data.song.SongStatus
import org.junit.Assert.assertEquals
import org.junit.Test

// Tests for the setlist total duration (sum, missing durations, formatting).
class SetlistDurationTest {

    private fun song(id: Long, durationSec: Int) = SongEntity(
        id = id,
        title = "Song $id",
        musicalKey = "G",
        difficulty = 1,
        status = SongStatus.READY,
        durationSec = durationSec
    )

    @Test
    fun sumsAllDurations() {
        val songs = listOf(song(1, 200), song(2, 245), song(3, 300))
        assertEquals(SetlistDuration(totalSec = 745, songsWithoutDuration = 0), setlistDuration(songs))
    }

    @Test
    fun songsWithZeroDuration_areCountedAsMissing() {
        val songs = listOf(song(1, 200), song(2, 0), song(3, 0))
        assertEquals(SetlistDuration(totalSec = 200, songsWithoutDuration = 2), setlistDuration(songs))
    }

    @Test
    fun emptySetlist_isZero() {
        assertEquals(SetlistDuration(totalSec = 0, songsWithoutDuration = 0), setlistDuration(emptyList()))
    }

    @Test
    fun formatsMinutesAndSeconds() {
        assertEquals("0:00", formatDuration(0))
        assertEquals("4:05", formatDuration(245))
        assertEquals("59:59", formatDuration(3599))
    }

    @Test
    fun formatsHours() {
        assertEquals("1:00:00", formatDuration(3600))
        assertEquals("1:02:03", formatDuration(3723))
    }

    @Test
    fun durationText_allKnown() {
        assertEquals("Total 12:25", durationText(SetlistDuration(745, 0)))
    }

    @Test
    fun durationText_someMissing() {
        assertEquals("Total 3:20 · 1 song without duration", durationText(SetlistDuration(200, 1)))
        assertEquals("Total 3:20 · 2 songs without duration", durationText(SetlistDuration(200, 2)))
    }

    @Test
    fun durationText_noneKnown() {
        assertEquals("Total duration unknown", durationText(SetlistDuration(0, 3)))
    }
}
