package com.example.setlistcompanion.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

// Retrofit turns this interface into real HTTP calls.
// Final URL, e.g.: https://itunes.apple.com/search?term=coldplay&entity=song&limit=10
interface ItunesApi {
    @GET("search")
    suspend fun searchSongs(
        @Query("term") term: String,
        @Query("entity") entity: String,
        @Query("limit") limit: Int
    ): ItunesResponse
}
