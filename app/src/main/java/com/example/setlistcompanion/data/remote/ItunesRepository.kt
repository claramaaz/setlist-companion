package com.example.setlistcompanion.data.remote

// The one place that talks to iTunes. It converts each DTO into a SongSuggestion.
class ItunesRepository(private val api: ItunesApi) {

    suspend fun search(term: String): List<SongSuggestion> =
        api.searchSongs(term = term, entity = "song", limit = 10)
            .results
            .mapNotNull { dto -> dto.toSuggestion() }

    // A result without a title is useless, so it is dropped (null).
    private fun ItunesTrackDto.toSuggestion(): SongSuggestion? {
        val title = trackName ?: return null
        return SongSuggestion(
            title = title,
            artist = artistName.orEmpty(),
            durationSec = ((trackTimeMillis ?: 0L) / 1000).toInt(),
            previewUrl = previewUrl.orEmpty()
        )
    }
}
