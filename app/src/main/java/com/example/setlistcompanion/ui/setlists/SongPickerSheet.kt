package com.example.setlistcompanion.ui.setlists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.setlistcompanion.data.song.SongEntity

// Bottom sheet listing the repertoire songs that are not in the setlist yet.
// Tapping a song adds it; it then disappears from this list because the state updates.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongPickerSheet(
    songs: List<SongEntity>,
    onSongPicked: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    // Search text typed in the sheet. Temporary UI state, so it lives here, not in the ViewModel or Room.
    // rememberSaveable keeps it on rotation; it resets when the sheet closes.
    var query by rememberSaveable { mutableStateOf("") }
    // Only re-filter when the songs from Room or the query change.
    val shownSongs = remember(songs, query) { filterSongs(songs, query) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            "Add songs",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        if (songs.isEmpty()) {
            Text(
                "No more songs to add. New songs are created in the Repertoire tab.",
                modifier = Modifier.padding(16.dp)
            )
        } else {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search by title or artist") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
            if (shownSongs.isEmpty()) {
                Text(
                    "No songs match \"${query.trim()}\"",
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn {
                    items(shownSongs, key = { it.id }) { song ->
                        ListItem(
                            headlineContent = { Text(song.title) },
                            supportingContent = {
                                val artist = if (song.artist.isBlank()) "" else "${song.artist} · "
                                Text("${artist}Key ${song.musicalKey}")
                            },
                            // The query is kept, so several matching songs can be added in a row.
                            modifier = Modifier.fillMaxWidth().clickable { onSongPicked(song.id) }
                        )
                    }
                }
            }
        }
    }
}

// Keeps the songs whose title or artist contains the query, ignoring upper/lower case.
// A blank query keeps every song. Pure Kotlin (no Compose), so SongSearchTest can check it.
internal fun filterSongs(songs: List<SongEntity>, query: String): List<SongEntity> {
    val text = query.trim()
    if (text.isEmpty()) return songs
    return songs.filter {
        it.title.contains(text, ignoreCase = true) || it.artist.contains(text, ignoreCase = true)
    }
}
