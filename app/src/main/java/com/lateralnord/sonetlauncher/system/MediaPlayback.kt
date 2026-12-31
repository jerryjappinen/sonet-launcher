package com.lateralnord.sonetlauncher.system

import android.app.ActivityOptions
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import com.lateralnord.sonetlauncher.data.LastPlayerStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * What's playing on the phone, in whichever app, or paused there. The same that Android's own media controls go by.
 * Android only tells apps with notification access, whether "Notifications" is on or not. Only followed
 * between [start] and [stop].
 */
class MediaPlayback(private val context: Context) {
    private val manager: MediaSessionManager? = context.getSystemService(MediaSessionManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var players = emptyList<Player>()
    private var shown: Player? = null

    private val _nowPlaying = MutableStateFlow<NowPlaying?>(null)
    /** Null when no app has anything to play. */
    val nowPlaying: StateFlow<NowPlaying?> = _nowPlaying.asStateFlow()

    private val last = LastPlayerStore(context)
    /** The package of the app that was shown last, also if that was long ago. */
    val lastPlayer: StateFlow<String?> = last.packageName

    /** How many widgets show it. */
    private var followers = 0

    private val sessionsChanged = MediaSessionManager.OnActiveSessionsChangedListener { follow(it.orEmpty()) }

    /** Needs notification access: does nothing without it. */
    fun start() {
        if (followers++ > 0) return
        runCatching {
            val listener = NotificationDots.component(context)
            manager?.addOnActiveSessionsChangedListener(sessionsChanged, listener, handler)
            follow(manager?.getActiveSessions(listener).orEmpty())
        }.onFailure { Log.w(TAG, "Could not see what's playing", it) }
    }

    fun stop() {
        if (--followers > 0) return
        manager?.removeOnActiveSessionsChangedListener(sessionsChanged)
        follow(emptyList())
    }

    private fun follow(controllers: List<MediaController>) {
        val before = players.associateBy { it.controller.sessionToken }
        players = controllers.map { before[it.sessionToken] ?: Player(it) }
        val now = players.toSet()
        before.values.filterNot { it in now }.forEach { it.controller.unregisterCallback(it) }
        update()
    }

    private fun update() {
        shown = shownPlayer(players, shown) { it.state?.state }
        _nowPlaying.value = shown?.nowPlaying()?.also { last.save(it.packageName) }
    }

    /** One app's player. Each question to it goes to the system, so its answers are kept. */
    private inner class Player(val controller: MediaController) : MediaController.Callback() {
        var state: PlaybackState? = controller.playbackState
            private set
        private var metadata: MediaMetadata? = controller.metadata

        init {
            controller.registerCallback(this, handler)
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            this.state = state
            update()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            this.metadata = metadata
            update()
        }

        override fun onExtrasChanged(extras: Bundle?) = update()

        override fun onSessionDestroyed() = follow(players.map { it.controller } - controller)

        fun nowPlaying(): NowPlaying? {
            val state = state ?: return null
            fun text(vararg keys: String) = keys.firstNotNullOfOrNull { key -> metadata?.getText(key)?.toString()?.takeIf { it.isNotBlank() } }
            val controls = controller.transportControls
            val extras = controller.extras
            fun can(action: Long) = state.actions and action != 0L
            return NowPlaying(
                packageName = controller.packageName,
                title = text(MediaMetadata.METADATA_KEY_DISPLAY_TITLE, MediaMetadata.METADATA_KEY_TITLE),
                artist = text(MediaMetadata.METADATA_KEY_ARTIST, MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, MediaMetadata.METADATA_KEY_ALBUM_ARTIST),
                art = listOf(MediaMetadata.METADATA_KEY_ALBUM_ART, MediaMetadata.METADATA_KEY_ART, MediaMetadata.METADATA_KEY_DISPLAY_ICON)
                    .firstNotNullOfOrNull { metadata?.getBitmap(it) },
                playing = state.isActive,
                duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0) ?: 0,
                state = state,
                buttons = mediaButtons(
                    previous = MediaButton.Previous.takeIf { can(PlaybackState.ACTION_SKIP_TO_PREVIOUS) },
                    next = MediaButton.Next.takeIf { can(PlaybackState.ACTION_SKIP_TO_NEXT) },
                    keepPrevious = extras?.getBoolean(KEEP_PREVIOUS) == true,
                    keepNext = extras?.getBoolean(KEEP_NEXT) == true,
                    own = state.customActions.map { MediaButton.Own(controller.packageName, it.action, it.name.toString(), it.icon, it.extras) },
                ),
                onPlayPause = { if (state.isActive) controls.pause() else controls.play() },
                onButton = { button ->
                    when (button) {
                        MediaButton.Previous -> controls.skipToPrevious()
                        MediaButton.Next -> controls.skipToNext()
                        is MediaButton.Own -> controls.sendCustomAction(button.action, button.extras)
                    }
                },
                onSeek = if (can(PlaybackState.ACTION_SEEK_TO)) controls::seekTo else null,
                onOpen = { openPlayer() },
            )
        }

        /** Where the app says, which is usually what's playing, or else the app. */
        private fun openPlayer() {
            val opened = controller.sessionActivity?.let { activity ->
                runCatching {
                    val options = ActivityOptions.makeBasic()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        @Suppress("DEPRECATION") // What replaces it is new in Android 16.
                        options.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                    }
                    activity.send(context, 0, null, null, null, null, options.toBundle())
                }.onFailure { Log.w(TAG, "Could not open the player", it) }.isSuccess
            }
            if (opened != true) openPackage(context, controller.packageName)
        }
    }

    private companion object {
        const val TAG = "SonetMedia"

        /** From apps that want nothing else in the place of a button they don't have at the moment, as during an ad. */
        const val KEEP_PREVIOUS = "android.media.playback.ALWAYS_RESERVE_SPACE_FOR.ACTION_SKIP_TO_PREVIOUS"
        const val KEEP_NEXT = "android.media.playback.ALWAYS_RESERVE_SPACE_FOR.ACTION_SKIP_TO_NEXT"
    }
}

/** What an app is playing, or has paused, and what can be done about it. */
class NowPlaying(
    val packageName: String,
    /** As much as the app tells. */
    val title: String?,
    val artist: String?,
    val art: Bitmap?,
    val playing: Boolean,
    /** In milliseconds. 0 if it has no end, or isn't known. */
    val duration: Long,
    private val state: PlaybackState,
    val buttons: MediaButtons<MediaButton>,
    val onPlayPause: () -> Unit,
    val onButton: (MediaButton) -> Unit,
    /** To a position in milliseconds. Null if the app doesn't allow it. */
    val onSeek: ((Long) -> Unit)?,
    val onOpen: () -> Unit,
) {
    /** Where it is now, in milliseconds. Apps only tell when that changes in another way than by playing on. */
    fun position(): Long {
        val since = if (state.state == PlaybackState.STATE_PLAYING) SystemClock.elapsedRealtime() - state.lastPositionUpdateTime else 0
        return (state.position + (since * state.playbackSpeed).toLong()).coerceIn(0, duration)
    }
}

/** A button other than play and pause. */
sealed interface MediaButton {
    data object Previous : MediaButton
    data object Next : MediaButton
    /** The app's own, such as to skip 30 seconds or to like a song. [icon] is one of its resources. */
    class Own(val packageName: String, val action: String, val name: String, val icon: Int, val extras: Bundle?) : MediaButton
}

/** The buttons right [before] and [after] play and pause, if any, and [more], for the ends of the row. */
class MediaButtons<T>(val before: T?, val after: T?, val more: List<T>)

/**
 * Puts a player's buttons where Android's own media controls have them. An app's [own] take the places of
 * [previous] and [next] if it doesn't have those, unless it wants them kept empty.
 */
internal fun <T> mediaButtons(previous: T?, next: T?, keepPrevious: Boolean, keepNext: Boolean, own: List<T>): MediaButtons<T> {
    val left = own.toMutableList()
    val before = previous ?: if (keepPrevious) null else left.removeFirstOrNull()
    val after = next ?: if (keepNext) null else left.removeFirstOrNull()
    return MediaButtons(before, after, left.take(2))
}

/**
 * Which of the [players] to show: one that's playing, or else one that could go on. The one [shown] stays, unless it
 * stops and another plays. They come from Android in order of importance. Those that are stopped don't count.
 */
internal fun <T> shownPlayer(players: List<T>, shown: T?, state: (T) -> Int?): T? {
    val there = players.filter { state(it) !in listOf(null, PlaybackState.STATE_NONE, PlaybackState.STATE_STOPPED, PlaybackState.STATE_ERROR) }
    val playing = there.filter { state(it) != PlaybackState.STATE_PAUSED }
    return (playing.ifEmpty { there }).let { choices -> choices.find { it == shown } ?: choices.firstOrNull() }
}

/** Opens an app as from its icon. */
fun openPackage(context: Context, packageName: String) {
    val open = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
    runCatching { context.startActivity(open) }.onFailure { Log.w("SonetMedia", "Could not open $packageName", it) }
}
