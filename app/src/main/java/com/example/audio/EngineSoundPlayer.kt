package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import androidx.annotation.RawRes
import com.example.R

/**
 * Lightweight, lifecycle-safe player for the bundled car engine ignition sound.
 */
class EngineSoundPlayer(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null

    fun play(@RawRes rawResId: Int = R.raw.engine_start) {
        stop()
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val player = MediaPlayer()
            val afd = context.resources.openRawResourceFd(rawResId) ?: run {
                player.release()
                return
            }
            player.setAudioAttributes(attrs)
            afd.use {
                player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            player.setVolume(0.95f, 0.95f)
            player.setOnCompletionListener { mp ->
                mp.release()
                if (mediaPlayer === mp) {
                    mediaPlayer = null
                }
            }
            player.setOnErrorListener { mp, what, extra ->
                Log.w("EngineSoundPlayer", "Playback error what=$what extra=$extra")
                mp.release()
                if (mediaPlayer === mp) {
                    mediaPlayer = null
                }
                true
            }
            player.prepare()
            player.start()
            mediaPlayer = player
        }.onFailure { err ->
            Log.w("EngineSoundPlayer", "Unable to play engine startup sound", err)
            stop()
        }
    }

    fun stop() {
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching {
                if (mp.isPlaying) {
                    mp.stop()
                }
            }
            runCatching {
                mp.release()
            }
        }
    }
}
