package com.example.setlistcompanion.ui.setlists

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable

// Calendar to change the concert date of an existing setlist. It opens on the current date.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDateDialog(
    currentDate: Long?, // null = no date yet
    onSave: (Long?) -> Unit, // null = remove the date
    onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = currentDate)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { onSave(datePickerState.selectedDateMillis) },
                enabled = datePickerState.selectedDateMillis != null
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                // The date is optional, so it can also be taken away.
                if (currentDate != null) {
                    TextButton(onClick = { onSave(null) }) { Text("Remove date") }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}
