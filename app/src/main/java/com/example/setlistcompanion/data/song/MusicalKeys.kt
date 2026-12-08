package com.example.setlistcompanion.data.song

// The keys a song can be in. "Unknown" when the musician does not know it.
object MusicalKeys {
    const val UNKNOWN = "Unknown"

    val all: List<String> = listOf(UNKNOWN) +
        listOf("C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B") +
        listOf("Cm", "C#m", "Dm", "Ebm", "Em", "Fm", "F#m", "Gm", "G#m", "Am", "Bbm", "Bm")
}
