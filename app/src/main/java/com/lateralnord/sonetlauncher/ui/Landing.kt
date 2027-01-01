package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.dp
import com.lateralnord.sonetlauncher.data.AppGroup
import com.lateralnord.sonetlauncher.data.Draggable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

/** Where an app's icon (or its name, in the list styles without icons) can land: see [landingPlace]. */
sealed interface LandingPlace {
    data class InList(val app: String) : LandingPlace
    /** Of an app, or a folder (by its id): what's on a button isn't in the list. */
    data class OnButton(val key: String) : LandingPlace
    /** In the open [folder], or the hidden apps. */
    data class InFolder(val folder: String, val app: String) : LandingPlace
    /** A folder's row in the main list, or in the folder it's in. */
    data class Folder(val id: String) : LandingPlace
    /** The name at the top of the open folder: see [TitleFlight]. */
    data class FolderTitle(val id: String) : LandingPlace
    /** A part of Sonet's clock widget. */
    data object OnClock : LandingPlace
    /** Where an app is dropped to hide or uninstall it. */
    data object Trash : LandingPlace
}

/**
 * An app (or a folder) that was just dropped, on its way from the finger to its place. Its icon there stays unseen
 * until this one has landed on it. [onLanded] is for when it has. [nudgeVelocity], in pixels per second,
 * is how hard it pushes a folder that it disappears into.
 */
@Stable
class Landing(private val scope: CoroutineScope, private val nudgeVelocity: Float, private val onLanded: () -> Unit) {
    /** The app on its way, if there is one. */
    var app by mutableStateOf<Draggable?>(null)
        private set
    /** Where the finger let go of it. */
    var from = Offset.Zero
        private set
    /** Its [LandingPlace], or null if it goes [into] something. */
    private var to by mutableStateOf<LandingPlace?>(null)
    private var into: Rect? = null
    private val progress = Animatable(0f)
    private val fade = Animatable(1f)
    private var job: Job? = null
    private val places = HashMap<LandingPlace, LayoutCoordinates>()
    private var lastBounds: Rect? = null
    /** Where the app was when the finger let go. */
    private var startBounds: Rect? = null
    /** What was pushed by the app that went into it, and how far from its place that is. */
    private var nudged by mutableStateOf<LandingPlace?>(null)
    /** What's elsewhere right now, so it doesn't show in its place: see [TitleFlight]. */
    var away by mutableStateOf(emptySet<LandingPlace>())
    private val nudge = Animatable(Offset.Zero, Offset.VectorConverter)

    /** [app] lands on [place], wherever that is by then. If it isn't on screen, the app fades away. */
    fun landOn(app: Draggable, from: Offset, place: LandingPlace) = start(app, from, place, null) {
        // It may only get there once the change is saved.
        val there = withTimeoutOrNull(PlaceTimeout) { while (boundsOf(place) == null) withFrameNanos { } } != null
        if (there) {
            progress.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 500f, visibilityThreshold = 0.005f))
            onLanded()
        } else {
            fade.animateTo(0f, tween(IntoMillis))
        }
    }

    /** [app] disappears into what's at [bounds], such as the trash. */
    fun landIn(app: Draggable, from: Offset, bounds: Rect?) = start(app, from, null, bounds) {
        if (bounds != null) progress.animateTo(1f, tween(IntoMillis)) else fade.animateTo(0f, tween(IntoMillis))
    }

    /** [app] disappears into [folder], which gives way a little, in the direction the app came in, and springs back. */
    fun landIn(app: Draggable, from: Offset, folder: LandingPlace) {
        val bounds = boundsOf(folder)
        landIn(app, from, bounds)
        if (bounds == null) return
        val landing = job
        scope.launch {
            // Once the app is mostly in.
            snapshotFlow { progress.value }.first { it >= NudgeStart }
            // Something else is landing by now.
            if (landing != job) return@launch
            onLanded()
            val way = bounds.center - (startBounds ?: return@launch).center
            val distance = way.getDistance()
            if (distance < 1f) return@launch
            nudged = folder
            nudge.snapTo(Offset.Zero)
            nudge.animateTo(Offset.Zero, spring(dampingRatio = 0.6f, stiffness = 400f), initialVelocity = way * (nudgeVelocity / distance))
        }
    }

    /** How far [place] is pushed from where it belongs. */
    internal fun nudgeOf(place: LandingPlace): Offset = if (nudged == place) nudge.value else Offset.Zero

    private fun start(app: Draggable, from: Offset, to: LandingPlace?, into: Rect?, fly: suspend () -> Unit) {
        job?.cancel()
        this.app = app
        this.from = from
        this.to = to
        this.into = into
        lastBounds = null
        startBounds = null
        job = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            progress.snapTo(0f)
            fade.snapTo(1f)
            fly()
            end()
        }
    }

    /** Stops at once, for another drag. */
    fun cancel() {
        job?.cancel()
        end()
    }

    private fun end() {
        app = null
        to = null
        into = null
    }

    /** Where [place] is on screen right now, also if part of it is off the screen. */
    fun boundsOf(place: LandingPlace): Rect? = places[place]?.takeIf { it.isAttached }
        ?.let { it.findRootCoordinates().localBoundingBoxOf(it, clipBounds = false) }
        ?.takeIf { it.width > 0f && it.height > 0f }

    /** How much larger or smaller than its own size [place] shows, as what it's in grows or shrinks. */
    internal fun scaleOf(place: LandingPlace): Float? =
        boundsOf(place)?.let { bounds -> places[place]?.size?.height?.takeIf { it > 0 }?.let { bounds.height / it } }

    /** How [place] shows: not while its app is still on its way there. */
    internal fun alphaOf(place: LandingPlace): Float = when {
        place in away -> 0f
        to != place -> 1f
        // The icon on a button can have another color: it fades in below this one, which then fades out.
        place is LandingPlace.OnButton -> progressIn(ButtonFadeStart, GhostFadeStart)
        else -> 0f
    }

    private fun progressIn(from: Float, to: Float) = ((progress.value - from) / (to - from)).coerceIn(0f, 1f)

    /** How the app on its way looks, when it's [size] (as it was dragged) and started at [start]. */
    internal fun frame(start: Rect): LandingFrame {
        startBounds = start
        val t = progress.value
        into?.let { target ->
            val scale = 1f - (1f - IntoScale) * t
            val center = start.center + (target.center - start.center) * t
            return LandingFrame(center - Offset(start.width, start.height) * (scale / 2f), scale, (1f - t) * fade.value)
        }
        val target = to?.let(::boundsOf)?.also { lastBounds = it } ?: lastBounds
            ?: return LandingFrame(start.topLeft, 1f, fade.value)
        // A folder is dragged as its name, which a button doesn't show: it shrinks into that instead.
        if (app is AppGroup && to is LandingPlace.OnButton) {
            val scale = 1f - (1f - IntoScale) * t
            val center = start.center + (target.center - start.center) * t
            return LandingFrame(center - Offset(start.width, start.height) * (scale / 2f), scale, 1f - progressIn(ButtonFadeStart, 1f))
        }
        return LandingFrame(
            topLeft = start.topLeft + (target.topLeft - start.topLeft) * t,
            scale = 1f + (target.height / start.height - 1f) * t,
            alpha = if (to is LandingPlace.OnButton) 1f - progressIn(GhostFadeStart, 1f) else 1f,
        )
    }

    internal fun register(place: LandingPlace, coordinates: LayoutCoordinates) { places[place] = coordinates }
    /** Not if it's somewhere else by now, as a folder that was moved to another level. */
    internal fun unregister(place: LandingPlace, coordinates: LayoutCoordinates?) {
        if (places[place] === coordinates) places.remove(place)
    }
}

internal data class LandingFrame(val topLeft: Offset, val scale: Float, val alpha: Float)

val LocalLanding = staticCompositionLocalOf<Landing?> { null }

/** Where an app that's dropped lands, if it's meant for [place]. A folder moves a little as it takes one in. */
@Composable
fun Modifier.landingPlace(place: LandingPlace?): Modifier {
    val landing = LocalLanding.current
    if (landing == null || place == null) return this
    val mine = remember(landing, place) { CoordinatesHolder() }
    DisposableEffect(landing, place) { onDispose { landing.unregister(place, mine.coordinates) } }
    return onPlaced { mine.coordinates = it; landing.register(place, it) }.graphicsLayer {
        alpha = landing.alphaOf(place)
        val nudge = landing.nudgeOf(place)
        translationX = nudge.x
        translationY = nudge.y
    }
}

private val PlaceTimeout = 250.milliseconds
private const val IntoMillis = 180
private const val IntoScale = 0.3f
/** How much of the way an app has gone into a folder when it pushes it. */
private const val NudgeStart = 0.6f
/** Per second: moves a folder about 5 dp, with the spring that brings it back. */
val NudgeVelocity = 200.dp
private const val ButtonFadeStart = 0.5f
private const val GhostFadeStart = 0.75f
