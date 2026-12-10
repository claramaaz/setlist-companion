package com.example.setlistcompanion.ui.repertoire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.setlistcompanion.data.remote.SongSuggestion

// "Search online": the user types a title, picks a result, and the form is filled in.
@Composable
fun SongSearchSection(
    onPick: (SongSuggestion) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SongSearchViewModel = viewModel(factory = SongSearchViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val audio = remember { AudioPreviewPlayer() }
    // Stop the music when this section leaves the screen.
    DisposableEffect(Unit) { onDispose { audio.stop() } }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Search online (iTunes)", style = MaterialTheme.typography.labelLarge)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Song or artist") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { viewModel.search(query) }) { Text("Search") }
        }

        when (val current = state) {
            SearchUiState.Idle -> Unit
            SearchUiState.Loading -> CircularProgressIndicator()
            is SearchUiState.Error -> {
                Text(current.message, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = viewModel::retry) { Text("Retry") }
            }
            is SearchUiState.Success -> {
                if (current.results.isEmpty()) {
                    Text("No results.")
                } else {
                    current.results.forEach { suggestion ->
                        SuggestionRow(
                            suggestion = suggestion,
                            isPlaying = audio.playingUrl == suggestion.previewUrl,
                            onPlayClick = { audio.toggle(suggestion.previewUrl) },
                            onClick = {
                                audio.stop()
                                onPick(suggestion)
                                query = ""
                                viewModel.clear()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionRow(
    suggestion: SongSuggestion,
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    onClick: () -> Unit
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(suggestion.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    "${suggestion.artist} · ${formatDuration(suggestion.durationSec)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            // Only songs that come with a preview url get a play button.
            if (suggestion.previewUrl.isNotBlank()) {
                IconButton(onClick = onPlayClick) {
                    Icon(
                        if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

// 205 seconds -> "3:25"
fun formatDuration(totalSec: Int): String = "%d:%02d".format(totalSec / 60, totalSec % 60)
