package com.lateralnord.sonetlauncher.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateralnord.sonetlauncher.R
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

/** What the top corner of the home screen has: one after the other, for a new user. */
enum class TutorialPart {
    /** What to try, until it's all done or dismissed. */
    Steps,
    /** In the same place, but larger: see [Greeting]. */
    Greeting,
    /** Not part of the tutorial: for anyone whose home app isn't Sonet. */
    SetAsHome,
    None,
}

/** What the tutorial has people try, in this order. */
enum class TutorialStep(val label: Int, /** A setting, which a tap also turns off again. */ val canUndo: Boolean = false) {
    SetAsHome(R.string.set_as_default),
    Drag(R.string.tutorial_drag),
    Customize(R.string.tutorial_customize),
    Notifications(R.string.tutorial_notifications, canUndo = true),
}

/**
 * The tutorial, as a button in the round buttons' colors with a hand that waves now and then. A tap opens a menu
 * ([open]) of the steps, where those [done] are checked, and [onStep] is for one that's not, or can be undone. For
 * [TutorialPart.SetAsHome], the menu has only that button and what it's for. While it's not [visible] it makes way.
 */
@Composable
internal fun Tutorial(
    part: TutorialPart,
    visible: Boolean,
    done: Set<TutorialStep>,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    colors: RoundButtonColors,
    onStep: (TutorialStep) -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
) = AnimatedVisibility(
    visible = visible && part != TutorialPart.Greeting && part != TutorialPart.None,
    enter = fadeIn(tween(PartFadeMillis)) + scaleIn(Motion.Small, initialScale = HiddenScale),
    exit = fadeOut(tween(PartFadeMillis)) + scaleOut(Motion.Exit, targetScale = HiddenScale),
    modifier = modifier,
) {
    AnimatedContent(
        targetState = part,
        // One after the other, in the same place.
        transitionSpec = {
            val enter = fadeIn(tween(PartFadeMillis, delayMillis = PartFadeMillis)) +
                scaleIn(tween(PopInMillis, delayMillis = PartFadeMillis, easing = PopInEasing), initialScale = HiddenScale)
            (enter togetherWith fadeOut(tween(PartFadeMillis)) + scaleOut(tween(PartFadeMillis), targetScale = HiddenScale)).using(null)
        },
        contentAlignment = Alignment.TopEnd,
        label = "tutorial",
    ) { shown ->
        when (shown) {
            TutorialPart.Steps -> Box {
                HandButton(stringResource(R.string.tutorial), colors) { onOpenChange(true) }
                TutorialMenu(open, { onOpenChange(false) }) {
                    TutorialStep.entries.forEach { step -> StepRow(step, step in done) { onStep(step) } }
                    BigButton(stringResource(R.string.tutorial_complete), Modifier.fillMaxWidth().padding(MenuPadding), accented = false, smallText = true, onClick = onComplete)
                }
            }
            TutorialPart.SetAsHome -> Box {
                val name = stringResource(R.string.set_as_default)
                HandButton(name, colors) { onOpenChange(true) }
                TutorialMenu(open, { onOpenChange(false) }) {
                    Text(
                        stringResource(R.string.set_as_default_reason),
                        Modifier.padding(horizontal = RowPadding, vertical = 8.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    BigButton(name, Modifier.fillMaxWidth().padding(MenuPadding)) { onStep(TutorialStep.SetAsHome) }
                }
            }
            TutorialPart.Greeting, TutorialPart.None -> Box(Modifier)
        }
    }
}

/** On a fill of its own, as it can be over anything, such as a widget. [name] is for screen readers. */
@Composable
private fun HandButton(name: String, colors: RoundButtonColors, onClick: () -> Unit) = Box(
    Modifier
        .focusItem(CircleShape, color = colors.fill, first = false)
        .size(HandButtonSize)
        .clip(CircleShape)
        .background(colors.fill)
        .clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = name },
    contentAlignment = Alignment.Center,
) { WavingHand() }

/** Waves every now and then, rather than all the time: it's there to be noticed, not to distract. */
@Composable
private fun WavingHand() {
    val angle = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        // It would only flash by.
        if (animationsOff) return@LaunchedEffect
        delay(FirstWaveTime)
        while (true) {
            angle.animateTo(0f, keyframes {
                durationMillis = WaveMillis
                WaveAngles.forEachIndexed { i, to -> to at WaveMillis * (i + 1) / (WaveAngles.size + 1) using FastOutSlowInEasing }
            })
            delay(BetweenWaves)
        }
    }
    val density = LocalDensity.current
    Text(
        "👋",
        // The button has a name.
        Modifier.clearAndSetSemantics {}.graphicsLayer {
            rotationZ = angle.value
            transformOrigin = Wrist
        },
        // The same whatever the font size, as the button is.
        fontSize = with(density) { HandSize.toSp() },
        lineHeight = with(density) { HandLineHeight.toSp() },
        style = LocalTextStyle.current.copy(
            shadow = with(density) { Shadow(Color.Black.copy(alpha = HandShadowAlpha), Offset(0f, HandShadowDrop.toPx()), HandShadowBlur.toPx()) },
        ),
    )
}

@Composable
private fun TutorialMenu(open: Boolean, onDismiss: () -> Unit, content: @Composable () -> Unit) = DropdownMenu(
    expanded = open,
    onDismissRequest = onDismiss,
    offset = DpOffset(0.dp, MenuGap),
    shape = RoundedCornerShape(MenuCornerRadius),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
) {
    // In a window of its own, over the home screen.
    CompositionLocalProvider(LocalFocusLayer provides rememberFocusLayer(open)) {
        Column(Modifier.padding(horizontal = MenuPadding).width(MenuWidth)) { content() }
    }
}

/**
 * One step, which a tap is a way to start. Its check mark is faint until it's done: a checkbox would look like
 * something to tap.
 */
@Composable
private fun StepRow(step: TutorialStep, done: Boolean, onClick: () -> Unit) = Row(
    Modifier
        .fillMaxWidth()
        .focusItem(RoundedCornerShape(RowCornerRadius), outset = 0.dp)
        .clip(RoundedCornerShape(RowCornerRadius))
        .clickable(enabled = !done || step.canUndo, onClick = onClick)
        .semantics {
            role = Role.Checkbox
            toggleableState = ToggleableState(done)
        }
        .heightIn(min = 48.dp)
        .padding(horizontal = RowPadding, vertical = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(14.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    val colors = MaterialTheme.colorScheme
    val check by animateColorAsState(if (done) colors.primary else colors.onSurface.copy(alpha = FaintAlpha), label = "stepCheck")
    val text by animateColorAsState(if (done) colors.onSurfaceVariant.copy(alpha = DoneAlpha) else colors.onSurface, label = "stepText")
    val pop = rememberPop(done, CheckPop)
    val struck = animateFloatAsState(if (done) 1f else 0f, tween(StrikeMillis, easing = FastOutSlowInEasing), label = "stepStruck")
    var lines by remember { mutableStateOf<TextLayoutResult?>(null) }
    Icon(
        painterResource(R.drawable.ic_check),
        contentDescription = null,
        Modifier.size(CheckSize).graphicsLayer { scaleX = pop.value; scaleY = pop.value },
        tint = check,
    )
    Text(
        stringResource(step.label),
        Modifier.drawWithContent {
            drawContent()
            lines?.let { strikeThrough(it, struck.value, text) }
        },
        color = text,
        // Closer together than usual, so that two lines look like one step.
        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = StepLineHeight),
        onTextLayout = { lines = it },
    )
}

/** A line through the [text], as far as [share] (0 to 1): one line after the other, in the direction they're read. */
private fun DrawScope.strikeThrough(text: TextLayoutResult, share: Float, color: Color) {
    val widths = List(text.lineCount) { text.getLineRight(it) - text.getLineLeft(it) }
    var left = widths.sum() * share
    widths.forEachIndexed { line, width ->
        val length = left.coerceAtMost(width)
        if (length <= 0f) return
        left -= length
        val y = text.getLineBaseline(line) - text.layoutInput.style.fontSize.toPx() * StrikeHeight
        val toRight = text.getParagraphDirection(text.getLineStart(line)) == ResolvedTextDirection.Ltr
        val from = if (toRight) text.getLineLeft(line) else text.getLineRight(line)
        drawLine(color, Offset(from, y), Offset(if (toRight) from + length else from - length, y), StrikeWidth.toPx())
    }
}

/** How long the menu is open before the last step is checked, if it opened for that. */
internal val BeforeLastStepTime = 700.milliseconds
/** How long the last step shows as it's struck through and then is, before the tutorial closes by itself. */
internal val LastStepTime = 1_300.milliseconds

private const val FaintAlpha = 0.25f
private const val DoneAlpha = 0.8f
private const val CheckPop = 1.3f
private const val StrikeMillis = 400
private val StrikeWidth = 1.5.dp
/** Above the baseline, as a share of the text size: about the middle of small letters. */
private const val StrikeHeight = 0.28f

private val FirstWaveTime = 1.5.seconds
private val BetweenWaves = 7.seconds
private const val WaveMillis = 1_500
/** In degrees: each smaller than the last. */
private val WaveAngles = listOf(16f, -12f, 14f, -8f, 8f)
/** The emoji's bottom corner, on the right. */
private val Wrist = TransformOrigin(0.75f, 0.85f)

private const val PartFadeMillis = 200
private const val HiddenScale = 0.8f

private val HandButtonSize = 48.dp
private val HandSize = 24.dp
private val HandLineHeight = 28.dp
private const val HandShadowAlpha = 0.3f
private val HandShadowDrop = 1.dp
private val HandShadowBlur = 3.dp

private val CheckSize = 24.dp
private val StepLineHeight = 20.sp

private val MenuGap = 8.dp
private val MenuCornerRadius = 28.dp
private val MenuPadding = 8.dp
private val MenuWidth = 280.dp
private val RowCornerRadius = 20.dp
private val RowPadding = 16.dp
