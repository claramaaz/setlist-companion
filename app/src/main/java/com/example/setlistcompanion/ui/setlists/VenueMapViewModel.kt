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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Owns the venue map of one setlist: reads where the pin was saved, and saves a new one.
// Data flow: tap on map -> screen keeps the point -> Save -> ViewModel -> Repository -> DAO -> Room.
class VenueMapViewModel(
    private val setlistId: Long,
    private val repository: SetlistRepository
) : ViewModel() {

    // null while loading (or if the setlist does not exist).
    val setlist: StateFlow<SetlistEntity?> =
        repository.observeSetlist(setlistId).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    // onSaved runs after the write, so the screen closes only once the data is in Room.
    // name: a known venue's name to save too; null keeps the venue text as it is.
    fun saveVenue(latitude: Double, longitude: Double, name: String?, onSaved: () -> Unit) {
        viewModelScope.launch {
            if (name != null) {
                repository.setVenue(setlistId, name, latitude, longitude)
            } else {
                repository.setVenueLocation(setlistId, latitude, longitude)
            }
            onSaved()
        }
    }

    fun clearVenue(onSaved: () -> Unit) {
        viewModelScope.launch {
            repository.setVenueLocation(setlistId, null, null)
            onSaved()
        }
    }

    companion object {
        fun factory(setlistId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SetlistApp
                VenueMapViewModel(setlistId, app.container.setlistRepository)
            }
        }
    }
}
