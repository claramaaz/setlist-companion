package com.example.setlistcompanion.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

// One Retrofit object for the whole app, created the first time it is used.
object RetrofitClient {

    private const val BASE_URL = "https://itunes.apple.com/"

    val itunesApi: ItunesApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())   // JSON -> Kotlin objects
            .build()
            .create(ItunesApi::class.java)
    }
}
