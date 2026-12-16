package com.example.setlistcompanion.ui.setlists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.setlistcompanion.SetlistApp
import com.example.setlistcompanion.data.setlist.SetlistEntity
import com.example.setlistcompanion.data.setlist.SetlistRepository
import com.example.setlistcompanion.data.song.SongEntity
import com.example.setlistcompanion.data.song.SongRepository
import com.example.setlistcompanion.reminder.ReminderOption
import com.example.setlistcompanion.reminder.ReminderScheduler
import com.example.setlistcompanion.reminder.movedReminderTimeMillis
import com.example.setlistcompanion.reminder.reminderTimeMillis
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface SetlistDetailUiState {
    data object Loading : SetlistDetailUiState
    data class Content(
        val setlist: SetlistEntity,
        val songs: List<SongEntity>,          // in setlist order
        val availableSongs: List<SongEntity>, // repertoire songs not in this setlist yet
        val duration: SetlistDuration         // total length of the songs above
    ) : SetlistDetailUiState
}

// What happened to the concert reminder when the date changed, so the screen can tell the user.
enum class DateChangeResult { DATE_ONLY, REMINDER_MOVED, REMINDER_REMOVED }

// Owns the state of one setlist: its songs, the picker, and reordering.
class SetlistDetailViewModel(
    private val setlistId: Long,
    private val setlistRepository: SetlistRepository,
    songRepository: SongRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    // combine = rebuild the state whenever the setlist, its songs OR the repertoire change.
    val uiState: StateFlow<SetlistDetailUiState> =
        combine(
            setlistRepository.observeSetlist(setlistId),
            setlistRepository.observeSongs(setlistId),
            songRepository.songs
        ) { setlist, songs, allSongs ->
            if (setlist == null) {
                SetlistDetailUiState.Loading
            } else {
                val usedIds = songs.map { it.id }.toSet()
                SetlistDetailUiState.Content(
                    setlist = setlist,
                    songs = songs,
                    availableSongs = allSongs.filter { it.id !in usedIds },
                    // Recomputed every time the songs change (add, remove, edit a duration).
                    duration = setlistDuration(songs)
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SetlistDetailUiState.Loading
        )

    // When the concert reminder will show (epoch millis), or null if none is set.
    val reminderTime: StateFlow<Long?> =
        reminderScheduler.observeReminderTime(setlistId).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    // Schedules the reminder. Returns false if that time has already passed
    // (for example "the day before" when the concert is today), so the screen can say so.
    fun setReminder(option: ReminderOption): Boolean {
        val setlist = (uiState.value as? SetlistDetailUiState.Content)?.setlist ?: return false
        val now = System.currentTimeMillis()
        val time = reminderTimeMillis(setlist.eventDate, option, now) ?: return false
        if (time <= now) return false
        reminderScheduler.schedule(setlist, option, time)
        return true
    }

    fun cancelReminder() = reminderScheduler.cancel(setlistId)

    // Saves the new concert date (null = no date) and moves the reminder with it.
    fun changeDate(newDate: Long?, onChanged: (DateChangeResult) -> Unit) {
        val setlist = (uiState.value as? SetlistDetailUiState.Content)?.setlist ?: return
        if (newDate == setlist.eventDate) return // same day picked again, nothing to do

        viewModelScope.launch {
            // NonCancellable: leaving the screen halfway must not save the date
            // but forget to move the reminder.
            val result = withContext(NonCancellable) {
                setlistRepository.setEventDate(setlistId, newDate)
                moveReminder(setlist.copy(eventDate = newDate))
            }
            onChanged(result)
        }
    }

    // The old reminder was counted from the old date, so it is replaced or turned off.
    private suspend fun moveReminder(setlist: SetlistEntity): DateChangeResult {
        val option = reminderScheduler.waitingOption(setlistId)
        // The 10-second test does not depend on the date, so it is left alone.
        if (option == null || option == ReminderOption.IN_10_SECONDS) return DateChangeResult.DATE_ONLY

        val time = movedReminderTimeMillis(setlist.eventDate, option, System.currentTimeMillis())
        if (time == null) {
            reminderScheduler.cancel(setlistId)
            return DateChangeResult.REMINDER_REMOVED
        }
        reminderScheduler.schedule(setlist, option, time)
        return DateChangeResult.REMINDER_MOVED
    }

    fun addSong(songId: Long) {
        viewModelScope.launch { setlistRepository.addSong(setlistId, songId) }
    }

    fun removeSong(songId: Long) {
        viewModelScope.launch { setlistRepository.removeSong(setlistId, songId) }
    }

    // Deletes this setlist, THEN calls onDeleted (the screen uses it to go back).
    // We wait for the delete first: leaving the screen too early would cancel it.
    fun deleteSetlist(onDeleted: () -> Unit) {
        viewModelScope.launch {
            setlistRepository.deleteSetlist(setlistId)
            reminderScheduler.cancel(setlistId) // no reminder for a setlist that is gone
            onDeleted()
        }
    }

    fun moveUp(songId: Long) = move(songId, -1)

    fun moveDown(songId: Long) = move(songId, +1)

    // Computes the new order, then saves it. We do not touch the UI here:
    // the write makes the ORDER BY position query emit again, and the list updates by itself.
    private fun move(songId: Long, offset: Int) {
        val state = uiState.value as? SetlistDetailUiState.Content ?: return
        val ids = state.songs.map { it.id }.toMutableList()
        val from = ids.indexOf(songId)
        val to = from + offset
        if (from == -1 || to !in ids.indices) return

        ids.removeAt(from)
        ids.add(to, songId)
        viewModelScope.launch { setlistRepository.reorder(setlistId, ids) }
    }

    companion object {
        // A function, because this ViewModel also needs to know which setlist it shows.
        fun factory(setlistId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SetlistApp
                SetlistDetailViewModel(
                    setlistId,
                    app.container.setlistRepository,
                    app.container.songRepository,
                    app.container.reminderScheduler
                )
            }
        }
    }
}
