package com.example.setlistcompanion.ui.setlists

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.outlined.NotificationAdd
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.setlistcompanion.data.song.SongEntity
import com.example.setlistcompanion.reminder.ConcertReminderWorker
import com.example.setlistcompanion.reminder.ReminderOption
import kotlinx.coroutines.launch

// One setlist: its songs in order, with up / down / remove on each row and "+" to add songs.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetlistDetailScreen(
    setlistId: Long,
    onBack: () -> Unit,
    onPickVenue: () -> Unit,
    viewModel: SetlistDetailViewModel = viewModel(factory = SetlistDetailViewModel.factory(setlistId))
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showDateDialog by rememberSaveable { mutableStateOf(false) }
    val content = uiState as? SetlistDetailUiState.Content

    // --- Concert reminder ---
    val reminderTime by viewModel.reminderTime.collectAsStateWithLifecycle()
    var showReminderDialog by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    // The option picked while we wait for the permission answer.
    var pendingOption by rememberSaveable { mutableStateOf<ReminderOption?>(null) }

    fun showMessage(text: String) {
        scope.launch { snackbarHostState.showSnackbar(text) }
    }

    fun schedule(option: ReminderOption) {
        val scheduled = viewModel.setReminder(option)
        showMessage(if (scheduled) "Reminder set" else "That time has already passed. Pick another one.")
    }

    fun changeDate(newDate: Long?) {
        showDateDialog = false
        viewModel.changeDate(newDate) { result ->
            showMessage(
                when (result) {
                    DateChangeResult.DATE_ONLY -> "Date updated"
                    DateChangeResult.REMINDER_MOVED -> "Date updated, and the reminder moved with it"
                    DateChangeResult.REMINDER_REMOVED -> "Date updated. The reminder was turned off."
                }
            )
        }
    }

    // Android 13+ asks "Allow notifications?". This launcher shows that popup
    // and calls us back with the answer.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val option = pendingOption
        pendingOption = null
        if (granted && option != null) {
            schedule(option)
        } else if (!granted) {
            showMessage("Notifications are off. You can allow them in the phone's Settings.")
        }
    }

    fun onReminderPicked(option: ReminderOption) {
        showReminderDialog = false
        if (ConcertReminderWorker.canPostNotifications(context)) {
            schedule(option)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingOption = option
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(content?.setlist?.name ?: "")
                        val details = content?.setlist?.let { setlistDetails(it) }.orEmpty()
                        if (details.isNotEmpty()) {
                            Text(details, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Calendar: change the concert date.
                    if (content != null) {
                        IconButton(onClick = { showDateDialog = true }) {
                            Icon(Icons.Filled.EditCalendar, contentDescription = "Edit date")
                        }
                    }
                    // Bell: filled = a reminder is set, outlined with "+" = none yet.
                    if (content != null) {
                        IconButton(onClick = { showReminderDialog = true }) {
                            Icon(
                                if (reminderTime != null) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationAdd,
                                contentDescription = "Concert reminder"
                            )
                        }
                    }
                    // Opens the map. Filled pin = a location is saved, outlined = not yet.
                    val hasPin = content?.setlist?.venueLatitude != null
                    IconButton(onClick = onPickVenue) {
                        Icon(
                            if (hasPin) Icons.Filled.Place else Icons.Outlined.Place,
                            contentDescription = "Venue on map"
                        )
                    }
                    // Trash icon: only asks first, the real delete is in the dialog below.
                    if (content != null) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete setlist")
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showPicker = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add songs")
            }
        }
    ) { padding ->
        when (val state = uiState) {
            SetlistDetailUiState.Loading -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is SetlistDetailUiState.Content -> {
                if (state.songs.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                        Text("No songs yet. Tap + to add some.")
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // First line of the list: the setlist's total duration.
                        item(key = "total-duration") {
                            Text(
                                durationText(state.duration),
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        // key = song.id lets Compose move the row instead of rebuilding it.
                        itemsIndexed(state.songs, key = { _, song -> song.id }) { index, song ->
                            SetlistSongRow(
                                number = index + 1,
                                song = song,
                                canMoveUp = index > 0,
                                canMoveDown = index < state.songs.lastIndex,
                                onMoveUp = { viewModel.moveUp(song.id) },
                                onMoveDown = { viewModel.moveDown(song.id) },
                                onRemove = { viewModel.removeSong(song.id) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPicker && content != null) {
        SongPickerSheet(
            songs = content.availableSongs,
            onSongPicked = viewModel::addSong,
            onDismiss = { showPicker = false }
        )
    }

    if (showDateDialog && content != null) {
        EditDateDialog(
            currentDate = content.setlist.eventDate,
            onSave = { changeDate(it) },
            onDismiss = { showDateDialog = false }
        )
    }

    if (showReminderDialog && content != null) {
        ReminderDialog(
            hasDate = content.setlist.eventDate != null,
            reminderTime = reminderTime,
            onPick = { onReminderPicked(it) },
            onCancelReminder = {
                viewModel.cancelReminder()
                showReminderDialog = false
                showMessage("Reminder turned off")
            },
            onDismiss = { showReminderDialog = false }
        )
    }

    // Confirmation, because deleting a setlist cannot be undone.
    if (showDeleteDialog && content != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete setlist?") },
            text = {
                Text("\"${content.setlist.name}\" will be deleted. Your songs stay in the repertoire.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.deleteSetlist(onDeleted = onBack)
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SetlistSongRow(
    number: Int,
    song: SongEntity,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("$number", style = MaterialTheme.typography.titleMedium)
            Column(Modifier.weight(1f)) {
                Text(song.title, style = MaterialTheme.typography.titleMedium)
                val artist = if (song.artist.isBlank()) "" else "${song.artist} · "
                Text("${artist}Key ${song.musicalKey}", style = MaterialTheme.typography.bodySmall)
            }
            Row {
                IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Move ${song.title} up")
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                    Icon(Icons.Filled.ArrowDownward, contentDescription = "Move ${song.title} down")
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Filled.Close, contentDescription = "Remove ${song.title}")
                }
            }
        }
    }
}
