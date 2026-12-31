package com.lateralnord.sonetlauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.SystemClock
import androidx.core.graphics.createBitmap

/**
 * Pretends to play something, without a sound, to test Sonet's media controls without a real player:
 * `adb shell am broadcast -n com.lateralnord.sonetlauncher/.TestPlayer --es state playing --es title Song`.
 * Says what it's told to do in its title, so a test can see it. With `sound`, it really plays, silently, as apps
 * without notification access can tell.
 */
class TestPlayer : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val state = intent.getStringExtra("state")
        session?.release()
        session = null
        sound?.release()
        sound = null
        if (intent.getBooleanExtra("sound", false)) sound = silence().apply { play() }
        if (state == null || state == "gone") return
        val title = intent.getStringExtra("title")
        val duration = intent.getIntExtra("duration", 240) * 1000L
        val actions = if (intent.getBooleanExtra("podcast", false)) PlaybackState.ACTION_SEEK_TO
        else PlaybackState.ACTION_SEEK_TO or PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS
        session = MediaSession(context.applicationContext, "SonetTest").apply {
            var position = duration / 3
            fun set(playing: Boolean) = setPlaybackState(
                PlaybackState.Builder()
                    .setActions(actions or PlaybackState.ACTION_PLAY_PAUSE)
                    .setState(if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED, position, if (playing) 1f else 0f, SystemClock.elapsedRealtime())
                    .apply {
                        addCustomAction("one", "Like", R.drawable.ic_check)
                        if (intent.getBooleanExtra("podcast", false)) addCustomAction("two", "Skip ahead", R.drawable.ic_search)
                    }
                    .build()
            )
            fun say(title: String?) = setMetadata(
                MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, intent.getStringExtra("artist"))
                    .putLong(MediaMetadata.METADATA_KEY_DURATION, duration)
                    .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, cover().takeIf { intent.getBooleanExtra("cover", true) })
                    .build()
            )
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() = set(playing = true)
                override fun onPause() = set(playing = false)
                override fun onSkipToNext() = say("Told next")
                override fun onSkipToPrevious() = say("Told previous")
                override fun onCustomAction(action: String, extras: android.os.Bundle?) = say("Told $action")
                override fun onSeekTo(pos: Long) {
                    position = pos
                    say("Told ${pos * 100 / duration} percent")
                    set(playing = false)
                }
            })
            say(title)
            set(playing = state == "playing")
            isActive = true
        }
    }

    private fun silence(): AudioTrack {
        val samples = ShortArray(SAMPLE_RATE)
        return AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(SAMPLE_RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * 2)
            .build().apply {
                write(samples, 0, samples.size)
                setLoopPoints(0, samples.size, -1)
            }
    }

    private fun cover() = createBitmap(320, 320).also {
        val paint = Paint().apply { shader = LinearGradient(0f, 0f, 320f, 320f, Color.rgb(255, 120, 80), Color.rgb(90, 60, 200), Shader.TileMode.CLAMP) }
        Canvas(it).drawPaint(paint)
    }

    private companion object {
        const val SAMPLE_RATE = 8_000
        var sound: AudioTrack? = null
        var session: MediaSession? = null
    }
}
