package com.example.setlistcompanion.data.remote

// The shape of the JSON that iTunes sends back: { "resultCount": 3, "results": [ {...}, {...} ] }
data class ItunesResponse(
    val results: List<ItunesTrackDto>
)

// One song in the JSON. The field names are exactly the names used by iTunes.
// They can be null: iTunes does not always send every field.
data class ItunesTrackDto(
    val trackName: String?,
    val artistName: String?,
    val trackTimeMillis: Long?,
    val previewUrl: String?
)
