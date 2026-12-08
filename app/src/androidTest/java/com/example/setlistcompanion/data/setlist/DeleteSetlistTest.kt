package com.example.setlistcompanion.data.setlist

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.setlistcompanion.data.local.AppDatabase
import com.example.setlistcompanion.data.song.SongEntity
import com.example.setlistcompanion.data.song.SongStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// Runs on the emulator with a real Room database kept in memory (deleted after each test).
// Checks: deleting a setlist removes it and its song links, but NOT the songs.
@RunWith(AndroidJUnit4::class)
class DeleteSetlistTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: SetlistRepository

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repository = SetlistRepository(db.setlistDao())
    }

    @After
    fun tearDown() = db.close()

    private fun song(id: Long) = SongEntity(
        id = id, title = "Song $id", musicalKey = "G", difficulty = 1, status = SongStatus.READY
    )

    @Test
    fun deleteSetlist_removesSetlistAndLinks_keepsSongs() = runBlocking {
        db.songDao().upsert(song(1))
        db.songDao().upsert(song(2))
        val gig = repository.createSetlist(SetlistEntity(name = "Gig"))
        val other = repository.createSetlist(SetlistEntity(name = "Other"))
        repository.addSong(gig, 1)
        repository.addSong(gig, 2)
        repository.addSong(other, 1)

        repository.deleteSetlist(gig)

        // The setlist is gone, and so are its song links.
        assertNull(repository.observeSetlist(gig).first())
        assertTrue(repository.observeSongs(gig).first().isEmpty())
        // The songs are still in the repertoire.
        assertEquals(2, db.songDao().observeAll().first().size)
        // Another setlist using the same song is not touched.
        assertEquals(listOf(1L), repository.observeSongs(other).first().map { it.id })
    }
}
