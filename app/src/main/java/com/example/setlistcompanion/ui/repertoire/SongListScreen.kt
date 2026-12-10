package com.example.setlistcompanion.ui.repertoire

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.setlistcompanion.data.song.MusicalKeys
import com.example.setlistcompanion.data.song.SongEntity
import com.example.setlistcompanion.data.song.SongStatus

// The list of all songs, with filter and sort chips and a "+" button.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongListScreen(
    onAddSong: () -> Unit,
    onSongClick: (Long) -> Unit,
    viewModel: RepertoireViewModel = viewModel(factory = RepertoireViewModel.Factory)
) {
    // Reads the StateFlow; stops collecting when the screen is not visible.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Repertoire") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddSong) {
                Icon(Icons.Filled.Add, contentDescription = "Add song")
            }
        }
    ) { padding ->
        when (val state = uiState) {
            RepertoireUiState.Loading -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is RepertoireUiState.Content -> {
                SongListContent(
                    state = state,
                    onFilterSelected = viewModel::onFilterSelected,
                    onSortSelected = viewModel::onSortSelected,
                    onQueryChanged = viewModel::onQueryChanged,
                    onSongClick = onSongClick,
                    modifier = Modifier.padding(padding)
                )
            }
        }
    }
}

@Composable
private fun SongListContent(
    state: RepertoireUiState.Content,
    onFilterSelected: (SongStatus?) -> Unit,
    onSortSelected: (SongSort) -> Unit,
    onQueryChanged: (String) -> Unit,
    onSongClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val audio = remember { AudioPreviewPlayer() }
    DisposableEffect(Unit) { onDispose { audio.stop() } }

    Column(modifier.fillMaxSize()) {

        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChanged,
            label = { Text("Search songs") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )

        // Filter row: All / To learn / Learning / Ready
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.filter == null,
                onClick = { onFilterSelected(null) },
                label = { Text("All") }
            )
            SongStatus.entries.forEach { status ->
                FilterChip(
                    selected = state.filter == status,
                    onClick = { onFilterSelected(status) },
                    label = { Text(status.label) }
                )
            }
        }

        // Sort row: Title / Difficulty
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Sort by", style = MaterialTheme.typography.labelLarge)
            SongSort.entries.forEach { sort ->
                FilterChip(
                    selected = state.sort == sort,
                    onClick = { onSortSelected(sort) },
                    label = { Text(sort.label) }
                )
            }
        }

        if (state.songs.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (state.filter == null && state.query.isBlank()) "No songs yet. Tap + to add one." else "No songs found.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // key = song.id lets Compose keep each row when the list is filtered or sorted.
                items(state.songs, key = { it.id }) { song ->
                    SongCard(
                        song = song,
                        isPlaying = song.previewUrl.isNotBlank() && audio.playingUrl == song.previewUrl,
                        onPlayClick = { audio.toggle(song.previewUrl) },
                        onClick = { onSongClick(song.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SongCard(
    song: SongEntity,
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(song.title, style = MaterialTheme.typography.titleMedium)
                val artist = if (song.artist.isBlank()) "" else "${song.artist} · "
                val key = if (song.musicalKey == MusicalKeys.UNKNOWN) "" else "Key ${song.musicalKey} · "
                Text(
                    "${artist}${key}Difficulty ${song.difficulty}/5" +
                        if (song.durationSec > 0) " · ${formatDuration(song.durationSec)}" else "",
                    style = MaterialTheme.typography.bodySmall
                )
                // Only the song that is playing shows this link.
                if (isPlaying) {
                    TextButton(
                        onClick = { openInSpotify(context, song.title, song.artist) },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text("  Full song on Spotify", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            if (song.previewUrl.isNotBlank()) {
                IconButton(onClick = onPlayClick) {
                    Icon(
                        if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            AssistChip(onClick = onClick, label = { Text(song.status.label) })
        }
    }
}
