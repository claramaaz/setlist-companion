package com.example.setlistcompanion.ui.setlists

import com.example.setlistcompanion.data.song.SongEntity
import com.example.setlistcompanion.data.song.SongStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Tests for filterSongs, the search used by the "Add songs" picker.
class SongSearchTest {

    private fun song(id: Long, title: String, artist: String) = SongEntity(
        id = id,
        title = title,
        artist = artist,
        musicalKey = "G",
        difficulty = 1,
        status = SongStatus.READY
    )

    private val wonderwall = song(1, "Wonderwall", "Oasis")
    private val yellow = song(2, "Yellow", "Coldplay")
    private val fixYou = song(3, "Fix You", "Coldplay")
    private val songs = listOf(wonderwall, yellow, fixYou)

    @Test
    fun blankQuery_returnsAllSongs() {
        assertEquals(songs, filterSongs(songs, ""))
        assertEquals(songs, filterSongs(songs, "   "))
    }

    @Test
    fun matchesTitle_ignoringCase() {
        assertEquals(listOf(wonderwall), filterSongs(songs, "wonder"))
    }

    @Test
    fun matchesArtist() {
        assertEquals(listOf(yellow, fixYou), filterSongs(songs, "coldplay"))
    }

    @Test
    fun trimsSpacesAroundQuery() {
        assertEquals(listOf(yellow), filterSongs(songs, "  Yellow  "))
    }

    @Test
    fun noMatch_returnsEmptyList() {
        assertTrue(filterSongs(songs, "Metallica").isEmpty())
    }
}
