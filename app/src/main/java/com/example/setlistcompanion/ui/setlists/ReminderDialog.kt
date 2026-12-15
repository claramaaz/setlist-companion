package com.example.setlistcompanion.ui.setlists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.setlistcompanion.reminder.ReminderOption
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

// Lets the user pick when to be reminded of the concert, or turn the reminder off.
@Composable
fun ReminderDialog(
    hasDate: Boolean,
    reminderTime: Long?, // null = no reminder set
    onPick: (ReminderOption) -> Unit,
    onCancelReminder: () -> Unit,
    onDismiss: () -> Unit
) {
    // Without a concert date we cannot work out "the day before", so only the test option is left.
    val options = if (hasDate) ReminderOption.entries else listOf(ReminderOption.IN_10_SECONDS)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Concert reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (reminderTime != null) {
                    Text("Reminder set for ${formatDateTime(reminderTime)}.")
                    Text("Pick another time to change it:", style = MaterialTheme.typography.bodySmall)
                } else if (!hasDate) {
                    Text("This setlist has no date, so only the test reminder is available.")
                } else {
                    Text("When should we remind you?")
                }
                options.forEach { option ->
                    OutlinedButton(onClick = { onPick(option) }, modifier = Modifier.fillMaxWidth()) {
                        Text(option.label)
                    }
                }
            }
        },
        confirmButton = {
            // Only useful when there is a reminder to turn off.
            if (reminderTime != null) {
                TextButton(onClick = onCancelReminder) {
                    Text("Turn off", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

// The reminder time is a real moment, so it is shown in the phone's own time zone.
private fun formatDateTime(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))
