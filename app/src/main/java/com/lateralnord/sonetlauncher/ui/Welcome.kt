package com.lateralnord.sonetlauncher.ui

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateralnord.sonetlauncher.R
import com.lateralnord.sonetlauncher.data.AppListStyle
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

/**
 * A new user's first look at the home screen: its parts pop in one after the other, as a wave. Each
 * rises to its place as it grows, goes a little past it, and settles.
 * With [play] everything is invisible until [play] is called; otherwise there's no entrance.
 */
@Stable
class Entrance(play: Boolean) {
    var finished by mutableStateOf(!play)
        private set
    /** When each part starts, in milliseconds; null before the entrance does. */
    private var starts by mutableStateOf<Map<Any, Int>?>(null)
    private var elapsed by mutableFloatStateOf(0f)

    /** Pops in the parts with [keys], in that order. */
    suspend fun play(keys: List<Any>) {
        val times = entranceStarts(keys.size)
        starts = keys.zip(times).toMap()
        val length = times.lastOrNull()?.let { it + PopInMillis } ?: 0
        // Follows the system's animation speed: with animations off, everything is there at once.
        animate(0f, length.toFloat(), animationSpec = tween(length, easing = LinearEasing)) { value, _ -> elapsed = value }
        finished = true
    }

    /** For how long part [key] has been popping in, in milliseconds. Below 0 before that. */
    private fun timeOf(key: Any): Float {
        if (finished) return PopInMillis.toFloat()
        val starts = starts ?: return -1f
        // Not on screen when the entrance started: just there.
        return elapsed - (starts[key] ?: return PopInMillis.toFloat())
    }

    fun alphaOf(key: Any): Float = (timeOf(key) / PopInFadeMillis).coerceIn(0f, 1f)

    /** How far it is on its way to its place and size: from 0 to 1, and a little past that before it settles. */
    internal fun progressOf(key: Any): Float {
        val time = timeOf(key)
        return if (time <= 0f) 0f else if (time >= PopInMillis) 1f else PopIn.getValueFromNanos((time * 1_000_000).toLong())
    }
}

/**
 * Part [key] of the home screen, as far as the [entrance] has got. It grows from its center, so this
 * goes on just what can be seen of it.
 */
fun Modifier.entrance(entrance: Entrance, key: Any): Modifier =
    if (entrance.finished) this else graphicsLayer {
        val progress = entrance.progressOf(key)
        alpha = entrance.alphaOf(key)
        scaleX = PopInScale + (1f - PopInScale) * progress
        scaleY = scaleX
        translationY = PopInRise.toPx() * (1f - progress)
        // Not cut off at its bounds while it fades in, such as a shadow around it.
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }

/**
 * When each of [count] parts starts to pop in, in milliseconds. The wave starts fast and slows down
 * evenly: each part waits a little longer than the one before. They're closer together if there are
 * many, so that it doesn't take longer than [LongestWaveMillis] to get to the last.
 */
internal fun entranceStarts(count: Int): List<Int> {
    val last = (count - 1).coerceAtLeast(1)
    val length = minOf(last * WaveGapMillis, LongestWaveMillis).toFloat()
    return List(count) {
        val along = it.toFloat() / last
        (length * along * (WaveStartPace + (1f - WaveStartPace) * along)).roundToInt()
    }
}

/** Between two parts, on average. */
private const val WaveGapMillis = 50
internal const val LongestWaveMillis = 800
/** The first gaps compared to the average: 1 would keep the same pace all the way. */
private const val WaveStartPace = 0.4f

/** By then, a part has settled in its place. */
private const val PopInMillis = 550
private const val PopInFadeMillis = 140
private const val PopInScale = 0.8f
private val PopInRise = 28.dp
private val PopIn = TargetBasedAnimation(spring(dampingRatio = 0.6f, stiffness = 320f, visibilityThreshold = 0.001f), Float.VectorConverter, 0f, 1f)
/** [PopIn] over [PopInMillis], for what can't take a spring, such as one with a delay. */
private val PopInEasing = Easing { PopIn.getValueFromNanos((it * PopInMillis * 1_000_000).toLong()) }

/**
 * What the welcome at the end of the list says. After it, as long as Sonet isn't the home app, a
 * button to make it that takes its place.
 */
enum class WelcomeText { Hint, Greeting, SetAsHome, None }

/**
 * The welcome, at the end of the list: how to customize the home screen, with a button to dismiss
 * it ([onDismiss]), then a greeting. Or a button to make Sonet the home app ([onSetAsHome]), a pill in
 * the round buttons' colors ([buttonFill], [buttonContent]). Takes no space in the list: it's drawn in the empty space
 * kept below the last row, which the list only fills once it's gone. [modifier] is for just what's drawn.
 */
@Composable
fun WelcomeItem(
    text: WelcomeText,
    style: RowStyle,
    buttonFill: Color,
    buttonContent: Color,
    onDismiss: () -> Unit,
    onSetAsHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listStyle = LocalAppListStyle.current
    val centered = listStyle == AppListStyle.Centered
    val align = if (centered) TextAlign.Center else TextAlign.Start
    val textStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = FolderTitleSize,
        lineHeight = 25.sp,
        letterSpacing = 0.sp,
        shadow = style.textShadow,
        textAlign = align,
    )
    // In line with the icons' shapes, which are a little inside their edges.
    val margin = sideMargin(homeListPadding(listStyle), listStyle) + if (listStyle.showsIcons) IconInset else 0.dp
    // The button's text is in line with the list's, and the pill around it.
    val textInset = if (centered) 0.dp else SetAsHomePadding
    Box(Modifier.fillMaxWidth().height(0.dp)) {
        AnimatedContent(
            targetState = text,
            // One after the other, as the two texts would be unreadable on top of each other.
            transitionSpec = {
                val fadeOut = if (initialState == WelcomeText.Greeting) GreetingFadeOutMillis else WelcomeFadeMillis
                // The button pops in, as the rest of the home screen did, but less: it's on its own.
                val enter = if (targetState == WelcomeText.SetAsHome) {
                    fadeIn(tween(PopInFadeMillis, delayMillis = fadeOut)) +
                        scaleIn(tween(PopInMillis, delayMillis = fadeOut, easing = PopInEasing), initialScale = SetAsHomeScale)
                } else fadeIn(tween(WelcomeFadeMillis, delayMillis = fadeOut))
                (enter togetherWith fadeOut(tween(fadeOut))).using(null)
            },
            contentAlignment = if (centered) Alignment.TopCenter else Alignment.TopStart,
            label = "welcome",
            modifier = Modifier
                .wrapContentHeight(Alignment.Top, unbounded = true)
                .fillMaxWidth()
                .padding(
                    top = WelcomeGap,
                    // With room for the pill: it would be cut off outside of this as it fades.
                    start = if (centered) WelcomeButtonsSpace else margin - textInset,
                    // Clear of the round buttons.
                    end = WelcomeButtonsSpace,
                ),
        ) { shown ->
            // As wide as its text.
            Box(
                Modifier
                    .wrapContentWidth(if (centered) Alignment.CenterHorizontally else Alignment.Start)
                    .padding(start = if (shown == WelcomeText.SetAsHome) 0.dp else textInset)
                    .then(modifier)
            ) { when (shown) {
                WelcomeText.Hint -> Column(horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start) {
                    Text(stringResource(R.string.welcome_hint), style = textStyle, color = style.text)
                    Text(
                        stringResource(R.string.welcome_dismiss),
                        style = textStyle.copy(fontWeight = ButtonWeight),
                        color = style.accent,
                        modifier = Modifier
                            .focusItem(RoundedCornerShape(8.dp), color = style.accent, first = false)
                            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onDismiss)
                            // Easier to hit than just the words.
                            .padding(end = if (centered) 0.dp else 32.dp, bottom = 24.dp),
                    )
                }
                WelcomeText.SetAsHome -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .focusItem(color = buttonFill, first = false)
                        .clip(CircleShape)
                        .background(buttonFill)
                        .clickable(role = Role.Button, onClick = onSetAsHome)
                        .padding(horizontal = SetAsHomePadding, vertical = 10.dp),
                ) {
                    Text(
                        stringResource(R.string.set_as_default),
                        // On a fill of its own: no shadow.
                        style = textStyle.copy(fontWeight = ButtonWeight, shadow = null),
                        color = buttonContent,
                    )
                    Icon(
                        painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = buttonContent,
                        modifier = Modifier.size(with(LocalDensity.current) { textStyle.fontSize.toDp() } * 1.2f),
                    )
                }
                WelcomeText.Greeting -> Text(
                    stringResource(R.string.welcome_greeting),
                    style = textStyle,
                    color = style.text,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                WelcomeText.None -> Box(Modifier)
            } }
        }
    }
}

private val WelcomeGap = 26.dp
private val SetAsHomePadding = 20.dp
private const val SetAsHomeScale = 0.9f
private val WelcomeButtonsSpace = 84.dp
private const val WelcomeFadeMillis = 400
private const val GreetingFadeOutMillis = 1000
/** How long the greeting stays, with its fade-in. */
val GreetingTime = 3.seconds
