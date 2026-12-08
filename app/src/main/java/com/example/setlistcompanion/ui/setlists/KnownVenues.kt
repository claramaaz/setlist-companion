package com.example.setlistcompanion.ui.setlists

// A well-known concert venue that we show on the map.
data class KnownVenue(val name: String, val latitude: Double, val longitude: Double)

// Fixed, hard-coded list (no database table). Positions are approximate,
// checked against OpenStreetMap.
val LEBANON_VENUES = listOf(
    KnownVenue("Metro Al Madina (Hamra, Beirut)", 33.8955, 35.4856),
    KnownVenue("Music Hall (Beirut)", 33.8993, 35.4988),
    KnownVenue("Beirut Waterfront / BIEL", 33.9057, 35.5099),
    KnownVenue("Forum de Beyrouth", 33.8983, 35.5358),
    KnownVenue("Casino du Liban (Jounieh)", 34.0149, 35.6410),
    KnownVenue("Byblos old port", 34.1215, 35.6434),
    KnownVenue("Beiteddine Palace", 33.6960, 35.5796),
    KnownVenue("Baalbek temples", 34.0068, 36.2034)
)
