package com.example.setlistcompanion.data.remote

// What the rest of the app needs from an iTunes result: our own model, not the raw DTO.
data class SongSuggestion(
    val title: String,
    val artist: String,
    val durationSec: Int,
    val previewUrl: String
)
