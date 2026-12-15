package com.example.setlistcompanion.ui.repertoire

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class AudioPreviewPlayer {
    private var player: MediaPlayer? = null

    var playingUrl by mutableStateOf<String?>(null)
        private set

    fun toggle(url: String) {
        if (playingUrl == url) {
            stop()
            return
        }
        stop()
        val mediaPlayer = MediaPlayer()
        mediaPlayer.setAudioAttributes(
            AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .build()
        )
        mediaPlayer.setOnPreparedListener { it.start() }
        mediaPlayer.setOnCompletionListener { stop() }
        mediaPlayer.setOnErrorListener { _, _, _ ->
            stop()
            true
        }
        mediaPlayer.setDataSource(url)
        mediaPlayer.prepareAsync()
        player = mediaPlayer
        playingUrl = url
    }

    fun stop() {
        player?.release()
        player = null
        playingUrl = null
    }
}
