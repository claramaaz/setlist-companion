package com.example.setlistcompanion.ui.repertoire

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

fun openInSpotify(context: Context, title: String, artist: String) {
    val search = Uri.encode("$title $artist".trim())
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://open.spotify.com/search/$search"))
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Could not open Spotify", Toast.LENGTH_SHORT).show()
    }
}
