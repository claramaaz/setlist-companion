package com.example.setlistcompanion.ui.repertoire

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import com.example.setlistcompanion.SetlistApp
import com.example.setlistcompanion.data.remote.ItunesRepository
import com.example.setlistcompanion.data.remote.SongSuggestion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// The four states of the online search. The screen shows exactly one at a time.
sealed interface SearchUiState {
    data object Idle : SearchUiState
    data object Loading : SearchUiState
    data class Success(val results: List<SongSuggestion>) : SearchUiState
    data class Error(val message: String) : SearchUiState
}

class SongSearchViewModel(private val repository: ItunesRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var lastTerm = ""

    fun search(term: String) {
        val clean = term.trim()
        if (clean.isEmpty()) return
        lastTerm = clean
        viewModelScope.launch {
            _uiState.value = SearchUiState.Loading
            try {
                _uiState.value = SearchUiState.Success(repository.search(clean))
            } catch (e: Exception) {
                _uiState.value = SearchUiState.Error("Could not reach iTunes. Check your connection.")
            }
        }
    }

    // After a pick: hide the results so the filled form is visible again.
    fun clear() {
        _uiState.value = SearchUiState.Idle
    }

    // Retry = run the last search again.
    fun retry() = search(lastTerm)

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SetlistApp
                SongSearchViewModel(app.container.itunesRepository)
            }
        }
    }
}
