package com.example.setlistcompanion.ui.setlists

import com.example.setlistcompanion.data.song.SongEntity

// Total length of a setlist, built from each song's durationSec.
// A song with durationSec = 0 has no duration yet, so it is counted apart instead of as 0:00.
data class SetlistDuration(
    val totalSec: Int,             // sum of the known durations, in seconds
    val songsWithoutDuration: Int  // songs that have no duration yet
)

// Pure function (no Android, no database), so it is easy to unit test.
fun setlistDuration(songs: List<SongEntity>): SetlistDuration {
    val known = songs.filter { it.durationSec > 0 }
    return SetlistDuration(
        totalSec = known.sumOf { it.durationSec },
        songsWithoutDuration = songs.size - known.size
    )
}

// Seconds -> "m:ss", or "h:mm:ss" from one hour. Example: 245 -> "4:05", 3723 -> "1:02:03".
fun formatDuration(totalSec: Int): String {
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60
    // padStart(2, '0') turns 5 into "05", so seconds always show two digits.
    val ss = seconds.toString().padStart(2, '0')
    return if (hours > 0) {
        "$hours:${minutes.toString().padStart(2, '0')}:$ss"
    } else {
        "$minutes:$ss"
    }
}

// The line shown on the setlist screen, e.g. "Total 12:30" or "Total 8:15 · 1 song without duration".
fun durationText(duration: SetlistDuration): String {
    val missing = duration.songsWithoutDuration
    if (duration.totalSec == 0) return "Total duration unknown"
    val total = "Total ${formatDuration(duration.totalSec)}"
    return when (missing) {
        0 -> total
        1 -> "$total · 1 song without duration"
        else -> "$total · $missing songs without duration"
    }
}
